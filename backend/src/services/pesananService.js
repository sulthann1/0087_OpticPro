const pool = require('../db/pool');
const HttpError = require('../utils/httpError');
const { likePattern } = require('../utils/params');
const { validatePesanan } = require('../validators/pesanan');
const pricing = require('../config/pricing');

const STATUS = ['Menunggu Konfirmasi', 'Diproses', 'Siap Diambil', 'Selesai', 'Dibatalkan'];
const PEMBAYARAN = ['Belum Bayar', 'DP', 'Lunas'];
// REQ-PSN-07/08: transisi status yang diizinkan
const NEXT = {
  'Menunggu Konfirmasi': ['Diproses', 'Dibatalkan'],
  Diproses: ['Siap Diambil', 'Dibatalkan'],
  'Siap Diambil': ['Selesai'],
  Selesai: [],
  Dibatalkan: [],
};

const BASE = `
  SELECT p.*, u.nama_lengkap AS nama_pelanggan,
         f.merk AS frame_merk, f.nama_model AS frame_nama_model, f.gambar_url AS frame_gambar_url,
         r.tanggal_periksa AS resep_tanggal, r.od_sph, r.od_cyl, r.od_axis, r.os_sph, r.os_cyl, r.os_axis, r.add_value, r.pd
  FROM pesanan_kacamata p
  JOIN users u ON u.id = p.user_id
  JOIN katalog_frame f ON f.id = p.frame_id
  JOIN resep_lensa r ON r.id = p.resep_id`;

const isAdmin = (user) => user.role === 'ADMIN';

// Menjalankan beberapa query sebagai satu transaksi: semua berhasil atau semuanya dibatalkan
async function withTx(fn) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await fn(client);
    await client.query('COMMIT');
    return result;
  } catch (e) {
    await client.query('ROLLBACK').catch(() => {});
    throw e;
  } finally {
    client.release();
  }
}

async function loadOr404(id, db = pool) {
  const r = await db.query(`${BASE} WHERE p.id = $1`, [id]);
  if (!r.rows[0]) throw new HttpError(404, 'Pesanan tidak ditemukan');
  return r.rows[0];
}

// Mengunci baris pesanan selama transaksi agar dua perubahan bersamaan tidak saling menimpa
async function lockOr404(client, id) {
  const r = await client.query('SELECT * FROM pesanan_kacamata WHERE id = $1 FOR UPDATE', [id]);
  if (!r.rows[0]) throw new HttpError(404, 'Pesanan tidak ditemukan');
  return r.rows[0];
}

const assertOwnerOrAdmin = (user, p) => {
  if (!isAdmin(user) && p.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
};

// Resep harus milik pemesan, sudah Terverifikasi, dan punya ADD bila lensa Bifocal/Progresif
async function checkResep(client, user, value) {
  const rs = await client.query('SELECT * FROM resep_lensa WHERE id = $1 AND user_id = $2', [value.resep_id, user.id]);
  const resep = rs.rows[0];
  if (!resep || resep.status_verifikasi !== 'Terverifikasi') {
    throw new HttpError(400, 'Data tidak valid', { resep_id: 'Pilih resep milik Anda yang sudah terverifikasi' });
  }
  if (['Bifocal', 'Progresif'].includes(value.jenis_lensa) && resep.add_value === null) {
    throw new HttpError(400, 'Data tidak valid', { jenis_lensa: 'Lensa Bifocal atau Progresif membutuhkan nilai ADD pada resep' });
  }
}

// REQ-PSN-05: pengurangan stok atomik; gagal bila stok habis
async function takeStock(client, frameId) {
  const r = await client.query('UPDATE katalog_frame SET stok = stok - 1 WHERE id = $1 AND stok > 0 RETURNING *', [frameId]);
  if (r.rows[0]) return r.rows[0];
  const exists = await client.query('SELECT 1 FROM katalog_frame WHERE id = $1', [frameId]);
  if (!exists.rowCount) throw new HttpError(400, 'Data tidak valid', { frame_id: 'Frame tidak ditemukan' });
  throw new HttpError(409, 'Stok frame habis');
}
const returnStock = (client, frameId) => client.query('UPDATE katalog_frame SET stok = stok + 1 WHERE id = $1', [frameId]);

// REQ-PSN-03: OPT-YYYYMMDD-NNNN (tanggal WIB, nomor urut per hari)
async function nextKode(client) {
  await client.query('SELECT pg_advisory_xact_lock(7301)'); // serialkan pembuatan kode agar tidak kembar
  const tgl = new Date(Date.now() + 7 * 3600 * 1000).toISOString().slice(0, 10).replace(/-/g, '');
  const prefix = `OPT-${tgl}-`;
  const r = await client.query(
    `SELECT coalesce(max(substr(kode_pesanan, ${prefix.length + 1})::int), 0) + 1 AS n
     FROM pesanan_kacamata WHERE kode_pesanan LIKE $1`,
    [`${prefix}%`]
  );
  return prefix + String(r.rows[0].n).padStart(4, '0');
}

async function list(user, { q, status, page, limit, offset }) {
  const params = [];
  const conds = [];
  if (!isAdmin(user)) { params.push(user.id); conds.push(`p.user_id = $${params.length}`); }
  if (q && String(q).trim()) {
    params.push(likePattern(q));
    conds.push(`(p.kode_pesanan ILIKE $${params.length} OR u.nama_lengkap ILIKE $${params.length})`);
  }
  if (status) {
    if (!STATUS.includes(status)) throw new HttpError(400, 'Data tidak valid', { status: 'Status tidak dikenal' });
    params.push(status);
    conds.push(`p.status_pengerjaan = $${params.length}`);
  }
  const where = conds.length ? `WHERE ${conds.join(' AND ')}` : '';
  const total = (
    await pool.query(`SELECT count(*)::int AS n FROM pesanan_kacamata p JOIN users u ON u.id = p.user_id ${where}`, params)
  ).rows[0].n;
  const items = (
    await pool.query(
      `${BASE} ${where} ORDER BY p.id DESC LIMIT $${params.length + 1} OFFSET $${params.length + 2}`,
      [...params, limit, offset]
    )
  ).rows;
  return { items, page, limit, total };
}

async function getById(user, id) {
  const p = await loadOr404(id);
  assertOwnerOrAdmin(user, p);
  return p;
}

async function create(user, body) {
  const { errors, value } = validatePesanan(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  const id = await withTx(async (c) => {
    await checkResep(c, user, value);
    const frame = await takeStock(c, value.frame_id);
    const lensa = pricing.hargaLensa(value.jenis_lensa, value.coating);
    const kode = await nextKode(c);
    const r = await c.query(
      `INSERT INTO pesanan_kacamata (kode_pesanan, user_id, resep_id, frame_id, jenis_lensa, coating,
         harga_frame, harga_lensa, total_harga, catatan)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) RETURNING id`,
      [kode, user.id, value.resep_id, value.frame_id, value.jenis_lensa, value.coating, frame.harga, lensa, frame.harga + lensa, value.catatan]
    );
    return r.rows[0].id;
  });
  return loadOr404(id);
}

// REQ-PSN-10: hanya pemilik, hanya saat Menunggu Konfirmasi; ganti frame menyesuaikan stok dan total
async function update(user, id, body) {
  const { errors, value } = validatePesanan(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  await withTx(async (c) => {
    const p = await lockOr404(c, id);
    if (p.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
    if (p.status_pengerjaan !== 'Menunggu Konfirmasi') throw new HttpError(409, 'Pesanan hanya dapat diubah saat Menunggu Konfirmasi');
    await checkResep(c, user, value);
    let hargaFrame = p.harga_frame;
    if (value.frame_id !== p.frame_id) {
      const frame = await takeStock(c, value.frame_id);
      await returnStock(c, p.frame_id);
      hargaFrame = frame.harga;
    }
    const lensa = pricing.hargaLensa(value.jenis_lensa, value.coating);
    await c.query(
      `UPDATE pesanan_kacamata SET resep_id=$1, frame_id=$2, jenis_lensa=$3, coating=$4, harga_frame=$5, harga_lensa=$6,
         total_harga=$7, catatan=$8 WHERE id=$9`,
      [value.resep_id, value.frame_id, value.jenis_lensa, value.coating, hargaFrame, lensa, hargaFrame + lensa, value.catatan, id]
    );
  });
  return loadOr404(id);
}

// REQ-PSN-07 dan REQ-PSN-08
async function changeStatus(user, id, status) {
  if (!STATUS.includes(status)) throw new HttpError(400, 'Data tidak valid', { status: `Status harus salah satu dari: ${STATUS.join(', ')}` });
  await withTx(async (c) => {
    const p = await lockOr404(c, id);
    assertOwnerOrAdmin(user, p);
    if (!isAdmin(user) && status !== 'Dibatalkan') throw new HttpError(403, 'Pelanggan hanya dapat membatalkan pesanan');
    if (!NEXT[p.status_pengerjaan].includes(status)) {
      throw new HttpError(409, `Status tidak dapat diubah dari ${p.status_pengerjaan} ke ${status}`);
    }
    if (!isAdmin(user) && p.status_pengerjaan !== 'Menunggu Konfirmasi') {
      throw new HttpError(409, 'Pelanggan hanya dapat membatalkan saat Menunggu Konfirmasi');
    }
    if (status === 'Dibatalkan') await returnStock(c, p.frame_id);
    // ::text pada kedua $1 wajib: tanpa itu PostgreSQL menolak tipe parameter yang ganda (error 42P08)
    await c.query(
      `UPDATE pesanan_kacamata SET status_pengerjaan = $1::text,
         tanggal_selesai = CASE WHEN $1::text = 'Selesai' THEN now() ELSE tanggal_selesai END WHERE id = $2`,
      [status, id]
    );
  });
  return loadOr404(id);
}

// REQ-PSN-09 (hanya ADMIN, dijaga di route)
async function setPembayaran(id, status) {
  if (!PEMBAYARAN.includes(status)) throw new HttpError(400, 'Data tidak valid', { status_pembayaran: `Harus salah satu dari: ${PEMBAYARAN.join(', ')}` });
  const p = await loadOr404(id);
  if (p.status_pengerjaan === 'Dibatalkan') throw new HttpError(409, 'Pesanan sudah dibatalkan');
  await pool.query('UPDATE pesanan_kacamata SET status_pembayaran = $1 WHERE id = $2', [status, id]);
  return loadOr404(id);
}

// REQ-PSN-13: hanya Menunggu Konfirmasi atau Dibatalkan; yang masih menunggu mengembalikan stok
async function remove(user, id) {
  await withTx(async (c) => {
    const p = await lockOr404(c, id);
    assertOwnerOrAdmin(user, p);
    if (!['Menunggu Konfirmasi', 'Dibatalkan'].includes(p.status_pengerjaan)) {
      throw new HttpError(409, 'Pesanan hanya dapat dihapus saat Menunggu Konfirmasi atau Dibatalkan');
    }
    if (p.status_pengerjaan === 'Menunggu Konfirmasi') await returnStock(c, p.frame_id);
    await c.query('DELETE FROM pesanan_kacamata WHERE id = $1', [id]);
  });
}

const hargaLensa = () => ({ jenis_lensa: pricing.JENIS_LENSA, coating: pricing.COATING });

module.exports = { list, getById, create, update, changeStatus, setPembayaran, remove, hargaLensa };