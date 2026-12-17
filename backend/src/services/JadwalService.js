const pool = require('../db/pool');
const HttpError = require('../utils/httpError');
const { likePattern } = require('../utils/params');
const { wibNow, validDate } = require('../utils/wib');
const { SLOT_JAM, validateJadwal } = require('../validators/jadwal');

const STATUS = ['Menunggu', 'Dikonfirmasi', 'Selesai', 'Dibatalkan'];
// REQ-JDW-04
const NEXT = {
  Menunggu: ['Dikonfirmasi', 'Dibatalkan'],
  Dikonfirmasi: ['Selesai', 'Dibatalkan'],
  Selesai: [],
  Dibatalkan: [],
};

const BASE = `
  SELECT j.*, u.nama_lengkap AS nama_pelanggan
  FROM jadwal_kunjungan j
  JOIN users u ON u.id = j.user_id`;

const isAdmin = (user) => user.role === 'ADMIN';

async function loadOr404(id) {
  const r = await pool.query(`${BASE} WHERE j.id = $1`, [id]);
  if (!r.rows[0]) throw new HttpError(404, 'Jadwal tidak ditemukan');
  return r.rows[0];
}

const assertOwnerOrAdmin = (user, j) => {
  if (!isAdmin(user) && j.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
};

// Indeks unik parsial (tanggal, jam) untuk jadwal aktif menjamin satu slot satu jadwal, termasuk pada permintaan serentak
const slotTaken = (e) =>
  e.code === '23505' && new HttpError(409, 'Slot pada tanggal dan jam tersebut sudah terisi', { jam: 'Slot sudah terisi' });

// Daftar slot sehari beserta ketersediaannya (REQ-JDW-03)
async function slots(tanggal) {
  if (!validDate(tanggal)) throw new HttpError(400, 'Data tidak valid', { tanggal: 'Tanggal wajib, format YYYY-MM-DD' });
  const now = wibNow();
  const booked = new Set(
    (
      await pool.query("SELECT jam FROM jadwal_kunjungan WHERE tanggal = $1 AND status IN ('Menunggu','Dikonfirmasi')", [tanggal])
    ).rows.map((r) => r.jam)
  );
  return SLOT_JAM.map((jam) => ({
    jam,
    tersedia: !booked.has(jam) && (tanggal > now.date || (tanggal === now.date && jam > now.time)),
  }));
}

// REQ-JDW-06 dan REQ-JDW-07
async function list(user, { q, status, tanggal, page, limit, offset }) {
  const params = [];
  const conds = [];
  if (!isAdmin(user)) { params.push(user.id); conds.push(`j.user_id = $${params.length}`); }
  if (q && String(q).trim()) {
    params.push(likePattern(q));
    const n = params.length;
    conds.push(
      isAdmin(user)
        ? `(j.tanggal::text ILIKE $${n} OR j.status ILIKE $${n} OR u.nama_lengkap ILIKE $${n})`
        : `(j.tanggal::text ILIKE $${n} OR j.status ILIKE $${n})`
    );
  }
  if (status) {
    if (!STATUS.includes(status)) throw new HttpError(400, 'Data tidak valid', { status: 'Status tidak dikenal' });
    params.push(status);
    conds.push(`j.status = $${params.length}`);
  }
  if (tanggal) {
    if (!validDate(tanggal)) throw new HttpError(400, 'Data tidak valid', { tanggal: 'Format YYYY-MM-DD' });
    params.push(tanggal);
    conds.push(`j.tanggal = $${params.length}`);
  }
  const where = conds.length ? `WHERE ${conds.join(' AND ')}` : '';
  const total = (
    await pool.query(`SELECT count(*)::int AS n FROM jadwal_kunjungan j JOIN users u ON u.id = j.user_id ${where}`, params)
  ).rows[0].n;
  const items = (
    await pool.query(
      `${BASE} ${where} ORDER BY j.tanggal DESC, j.jam ASC LIMIT $${params.length + 1} OFFSET $${params.length + 2}`,
      [...params, limit, offset]
    )
  ).rows;
  return { items, page, limit, total };
}

async function getById(user, id) {
  const j = await loadOr404(id);
  assertOwnerOrAdmin(user, j);
  return j;
}

async function create(user, body) {
  const { errors, value } = validateJadwal(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  try {
    const r = await pool.query(
      'INSERT INTO jadwal_kunjungan (user_id, tanggal, jam, keluhan) VALUES ($1,$2,$3,$4) RETURNING id',
      [user.id, value.tanggal, value.jam, value.keluhan]
    );
    return loadOr404(r.rows[0].id);
  } catch (e) {
    throw slotTaken(e) || e;
  }
}

// REQ-JDW-05: hanya pemilik, hanya saat Menunggu. UPDATE bersyarat menjadikan pemeriksaan status dan perubahan satu langkah
async function update(user, id, body) {
  const { errors, value } = validateJadwal(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  try {
    const r = await pool.query(
      `UPDATE jadwal_kunjungan SET tanggal = $1, jam = $2, keluhan = $3
       WHERE id = $4 AND user_id = $5 AND status = 'Menunggu' RETURNING id`,
      [value.tanggal, value.jam, value.keluhan, id, user.id]
    );
    if (!r.rowCount) {
      const j = await loadOr404(id);
      if (j.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
      throw new HttpError(409, 'Jadwal hanya dapat diubah saat Menunggu');
    }
  } catch (e) {
    throw slotTaken(e) || e;
  }
  return loadOr404(id);
}

// REQ-JDW-04 dan REQ-JDW-05
async function changeStatus(user, id, body) {
  const status = body.status;
  const catatan = String(body.catatan_admin ?? '').trim();
  if (!STATUS.includes(status)) throw new HttpError(400, 'Data tidak valid', { status: `Status harus salah satu dari: ${STATUS.join(', ')}` });
  const j = await loadOr404(id);
  assertOwnerOrAdmin(user, j);
  if (!isAdmin(user)) {
    if (status !== 'Dibatalkan') throw new HttpError(403, 'Pelanggan hanya dapat membatalkan jadwal');
    if (j.status !== 'Menunggu') throw new HttpError(409, 'Pelanggan hanya dapat membatalkan saat Menunggu');
  }
  if (!NEXT[j.status].includes(status)) throw new HttpError(409, `Status tidak dapat diubah dari ${j.status} ke ${status}`);
  if (catatan.length > 300) throw new HttpError(400, 'Data tidak valid', { catatan_admin: 'Catatan maksimal 300 karakter' });
  if (isAdmin(user) && status === 'Dibatalkan' && !catatan) {
    throw new HttpError(400, 'Data tidak valid', { catatan_admin: 'Alasan penolakan atau pembatalan wajib diisi' });
  }
  // AND status = ... : bila status sudah diubah pihak lain di tengah jalan, perubahan ini ditolak
  const r = await pool.query(
    `UPDATE jadwal_kunjungan SET status = $1::text, catatan_admin = COALESCE($2::text, catatan_admin)
     WHERE id = $3 AND status = $4::text RETURNING id`,
    [status, isAdmin(user) && catatan ? catatan : null, id, j.status]
  );
  if (!r.rowCount) throw new HttpError(409, 'Status jadwal sudah berubah, muat ulang');
  return loadOr404(id);
}

// REQ-JDW-08
async function remove(user, id) {
  const j = await loadOr404(id);
  assertOwnerOrAdmin(user, j);
  const r = await pool.query("DELETE FROM jadwal_kunjungan WHERE id = $1 AND status IN ('Menunggu','Dibatalkan') RETURNING id", [id]);
  if (!r.rowCount) throw new HttpError(409, 'Jadwal hanya dapat dihapus saat Menunggu atau Dibatalkan');
}

module.exports = { slots, list, getById, create, update, changeStatus, remove };