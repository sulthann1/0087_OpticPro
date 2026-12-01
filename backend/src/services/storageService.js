const crypto = require('crypto');
const env = require('../config/env');
const HttpError = require('../utils/httpError');

const EXT = { 'image/jpeg': 'jpg', 'image/png': 'png', 'image/webp': 'webp' };
const configured = () => env.supabaseUrl && env.supabaseServiceKey;
const authHeaders = () => ({ Authorization: `Bearer ${env.supabaseServiceKey}`, apikey: env.supabaseServiceKey });
const publicPrefix = () => `${env.supabaseUrl}/storage/v1/object/public/${env.storageBucket}/`;

async function uploadImage(file) {
  if (!configured()) throw new HttpError(503, 'Penyimpanan foto belum dikonfigurasi di server');
  const name = `${Date.now()}-${crypto.randomBytes(6).toString('hex')}.${EXT[file.mimetype]}`;
  const res = await fetch(`${env.supabaseUrl}/storage/v1/object/${env.storageBucket}/${name}`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': file.mimetype },
    body: file.buffer,
  });
  if (!res.ok) {
    console.error('Unggah foto gagal:', res.status, await res.text());
    throw new HttpError(502, 'Gagal mengunggah foto');
  }
  return publicPrefix() + name;
}

// Menghapus foto lama (best effort: kegagalan hanya dicatat, tidak menggagalkan request)
async function deleteImage(url) {
  try {
    if (!configured() || !url || !url.startsWith(publicPrefix())) return;
    const name = url.slice(publicPrefix().length);
    await fetch(`${env.supabaseUrl}/storage/v1/object/${env.storageBucket}/${name}`, { method: 'DELETE', headers: authHeaders() });
  } catch (e) {
    console.error('Hapus foto gagal:', e.message);
  }
}

module.exports = { EXT, uploadImage, deleteImage };