const BAHAN = ['Plastik', 'Metal', 'Titanium'];
const JENIS = ['Full Rim', 'Half Rim', 'Rimless'];
const MAX_INT = 2000000000;

const wholeNumber = (v) => (/^[0-9]{1,10}$/.test(String(v ?? '').trim()) ? Number(String(v).trim()) : null);

function validateFrame(b) {
  const e = {};
  const text = (v) => String(v ?? '').trim();
  const merk = text(b.merk);
  if (!merk || merk.length > 50) e.merk = 'Merk wajib diisi (maks. 50 karakter)';
  const model = text(b.nama_model);
  if (!model || model.length > 100) e.nama_model = 'Nama model wajib diisi (maks. 100 karakter)';
  if (!BAHAN.includes(text(b.bahan))) e.bahan = `Bahan harus salah satu dari: ${BAHAN.join(', ')}`;
  if (!JENIS.includes(text(b.jenis_bingkai))) e.jenis_bingkai = `Jenis bingkai harus salah satu dari: ${JENIS.join(', ')}`;
  const warna = text(b.warna);
  if (!warna || warna.length > 40) e.warna = 'Warna wajib diisi (maks. 40 karakter)';
  const harga = wholeNumber(b.harga);
  if (harga === null || harga < 1 || harga > MAX_INT) e.harga = 'Harga harus bilangan bulat lebih dari 0';
  const stok = wholeNumber(b.stok);
  if (stok === null || stok > MAX_INT) e.stok = 'Stok harus bilangan bulat 0 atau lebih';
  const deskripsi = text(b.deskripsi);
  if (deskripsi.length > 500) e.deskripsi = 'Deskripsi maksimal 500 karakter';
  return {
    errors: e,
    value: { merk, nama_model: model, bahan: text(b.bahan), jenis_bingkai: text(b.jenis_bingkai), warna, harga, stok, deskripsi: deskripsi || null },
  };
}

module.exports = { validateFrame };