const pool = require('../db/pool');
const HttpError = require('../utils/httpError');
const { likePattern } = require('../utils/params');
const { validateFrame } = require('../validators/frame');
const storage = require('./storageService');

async function list({ q, page, limit, offset }) {
  const params = [];
  let where = '';
  if (q && String(q).trim()) {
    params.push(likePattern(q));
    where = 'WHERE merk ILIKE $1 OR nama_model ILIKE $1 OR bahan ILIKE $1';
  }
  const total = (await pool.query(`SELECT count(*)::int AS n FROM katalog_frame ${where}`, params)).rows[0].n;
  const items = (
    await pool.query(
      `SELECT * FROM katalog_frame ${where} ORDER BY id DESC LIMIT $${params.length + 1} OFFSET $${params.length + 2}`,
      [...params, limit, offset]
    )
  ).rows;
  return { items, page, limit, total };
}

async function getById(id) {
  const r = await pool.query('SELECT * FROM katalog_frame WHERE id = $1', [id]);
  if (!r.rows[0]) throw new HttpError(404, 'Frame tidak ditemukan');
  return r.rows[0];
}

async function create(body, file) {
  const { errors, value } = validateFrame(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  const url = file ? await storage.uploadImage(file) : null;
  try {
    const r = await pool.query(
      `INSERT INTO katalog_frame (merk, nama_model, bahan, jenis_bingkai, warna, harga, stok, gambar_url, deskripsi)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9) RETURNING *`,
      [value.merk, value.nama_model, value.bahan, value.jenis_bingkai, value.warna, value.harga, value.stok, url, value.deskripsi]
    );
    return r.rows[0];
  } catch (e) {
    await storage.deleteImage(url); // jangan meninggalkan foto yatim
    throw e;
  }
}

async function update(id, body, file) {
  const old = await getById(id);
  const { errors, value } = validateFrame(body);
  if (Object.keys(errors).length) throw new HttpError(400, 'Data tidak valid', errors);
  const url = file ? await storage.uploadImage(file) : old.gambar_url; // tanpa foto baru: foto lama dipertahankan
  try {
    const r = await pool.query(
      `UPDATE katalog_frame SET merk=$1, nama_model=$2, bahan=$3, jenis_bingkai=$4, warna=$5, harga=$6, stok=$7,
         gambar_url=$8, deskripsi=$9 WHERE id=$10 RETURNING *`,
      [value.merk, value.nama_model, value.bahan, value.jenis_bingkai, value.warna, value.harga, value.stok, url, value.deskripsi, id]
    );
    if (file) await storage.deleteImage(old.gambar_url);
    return r.rows[0];
  } catch (e) {
    if (file) await storage.deleteImage(url);
    throw e;
  }
}

async function remove(id) {
  const old = await getById(id);
  const used = await pool.query('SELECT 1 FROM pesanan_kacamata WHERE frame_id = $1 LIMIT 1', [id]);
  if (used.rowCount) throw new HttpError(409, 'Frame masih digunakan pada pesanan');
  await pool.query('DELETE FROM katalog_frame WHERE id = $1', [id]);
  await storage.deleteImage(old.gambar_url);
}

module.exports = { list, getById, create, update, remove };