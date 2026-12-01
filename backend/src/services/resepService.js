const pool = require('../db/pool');
const HttpError = require('../utils/httpError');
const { likePattern } = require('../utils/params');
const { validateResep } = require('../validators/resep');

const BASE = `
  SELECT r.*, u.nama_lengkap AS nama_pelanggan, a.nama_lengkap AS nama_pemeriksa
  FROM resep_lensa r
  JOIN users u ON u.id = r.user_id
  LEFT JOIN users a ON a.id = r.diperiksa_oleh`;

const isAdmin = (user) => user.role === 'ADMIN';

async function loadOr404(id) {
  const r = await pool.query(`${BASE} WHERE r.id = $1`, [id]);
  if (!r.rows[0]) throw new HttpError(404, 'Resep tidak ditemukan');
  return r.rows[0];
}

// REQ-RSP-10: hanya pemilik dan ADMIN
function assertCanView(user, resep) {
  if (!isAdmin(user) && resep.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
}

// Ubah/hapus oleh CUSTOMER hanya untuk ajuan sendiri yang belum terverifikasi
function assertCanModify(user, resep) {
  if (isAdmin(user)) return;
  if (resep.user_id !== user.id) throw new HttpError(403, 'Anda tidak memiliki akses');
  if (resep.status_verifikasi !== 'Belum Terverifikasi') throw new HttpError(403, 'Resep terverifikasi hanya dapat diubah oleh Admin');
}

async function assertNotUsed(id) {
  const used = await pool.query('SELECT 1 FROM pesanan_kacamata WHERE resep_id = $1 LIMIT 1', [id]);
  if (used.rowCount) throw new HttpError(409, 'Resep sudah dipakai pada pesanan');
}

async function list(user, { q, page, limit, offset }) {
  const params = [];
  const conds = [];
  if (!isAdmin(user)) { params.push(user.id); conds.push(`r.user_id = $${params.length}`); }
  if (q && String(q).trim()) {
    params.push(likePattern(q));
    conds.push(`(u.nama_lengkap ILIKE $${params.length} OR r.tanggal_periksa::text ILIKE $${params.length})`);
  }
  const where = conds.length ? `WHERE ${conds.join(' AND ')}` : '';
  const total = (
    await pool.query(`SELECT count(*)::int AS n FROM resep_lensa r JOIN users u ON u.id = r.user_id ${where}`, params)
  ).rows[0].n;
  const items = (
    await pool.query(
      `${BASE} ${where} ORDER BY r.tanggal_periksa DESC, r.id DESC LIMIT $${params.length + 1} OFFSET $${params.length + 2}`,
      [...params, limit, offset]
    )
  ).rows;
  return { items, page, limit, total };
}

async function getById(user, id) {
  const resep = await loadOr404(id);
  assertCanView(user, resep);
  return resep;
}

// REQ-RSP-01 (ADMIN) dan REQ-RSP-02 (CUSTOMER mengajukan resep lama)
async function create(user, body) {
  const { errors, value } = validateResep(body);
  let ownerId = user.id;
  if (isAdmin(user)) {
    const uid = Number(body.user_id);
    const owner = Number.isInteger(uid)
      ? await pool.query("SELECT id FROM users WHERE id = $1 AND role = 'CUSTOMER'", [uid])
      : { rowCount: 0 };
    if (!owner.rowCount) errors.user_id = 'Pilih pelanggan yang valid';
    ownerId = uid;
  }
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);

  const verified = isAdmin(user);
  const r = await pool.query(
    `INSERT INTO resep_lensa (user_id, diperiksa_oleh, tanggal_periksa, od_sph, od_cyl, od_axis, os_sph, os_cyl, os_axis,
       add_value, pd, catatan, status_verifikasi)
     VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13) RETURNING id`,
    [ownerId, verified ? user.id : null, value.tanggal_periksa, value.od_sph, value.od_cyl, value.od_axis, value.os_sph,
      value.os_cyl, value.os_axis, value.add_value, value.pd, value.catatan, verified ? 'Terverifikasi' : 'Belum Terverifikasi']
  );
  return loadOr404(r.rows[0].id);
}

// REQ-RSP-06
async function update(user, id, body) {
  const resep = await loadOr404(id);
  assertCanModify(user, resep);
  await assertNotUsed(id);
  const { errors, value } = validateResep(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  await pool.query(
    `UPDATE resep_lensa SET tanggal_periksa=$1, od_sph=$2, od_cyl=$3, od_axis=$4, os_sph=$5, os_cyl=$6, os_axis=$7,
       add_value=$8, pd=$9, catatan=$10 WHERE id=$11`,
    [value.tanggal_periksa, value.od_sph, value.od_cyl, value.od_axis, value.os_sph, value.os_cyl, value.os_axis,
      value.add_value, value.pd, value.catatan, id]
  );
  return loadOr404(id);
}

// REQ-RSP-07 (hanya ADMIN, dijaga di route)
async function verify(user, id) {
  const resep = await loadOr404(id);
  if (resep.status_verifikasi === 'Terverifikasi') throw new HttpError(409, 'Resep sudah terverifikasi');
  await pool.query("UPDATE resep_lensa SET status_verifikasi='Terverifikasi', diperiksa_oleh=$1 WHERE id=$2", [user.id, id]);
  return loadOr404(id);
}

// REQ-RSP-08
async function remove(user, id) {
  const resep = await loadOr404(id);
  assertCanModify(user, resep);
  await assertNotUsed(id);
  await pool.query('DELETE FROM resep_lensa WHERE id = $1', [id]);
}

module.exports = { list, getById, create, update, verify, remove };