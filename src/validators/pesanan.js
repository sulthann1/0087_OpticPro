const { JENIS_LENSA, COATING } = require('../config/pricing');

const wholePositive = (v) => (/^[0-9]{1,9}$/.test(String(v ?? '').trim()) && Number(v) > 0 ? Number(v) : null);

// REQ-PSN-01
function validatePesanan(b) {
  const e = {};
  const resepId = wholePositive(b.resep_id);
  if (resepId === null) e.resep_id = 'Pilih resep';
  const frameId = wholePositive(b.frame_id);
  if (frameId === null) e.frame_id = 'Pilih frame';
  const jenis = String(b.jenis_lensa ?? '').trim();
  if (!Object.hasOwn(JENIS_LENSA, jenis)) e.jenis_lensa = `Jenis lensa harus salah satu dari: ${Object.keys(JENIS_LENSA).join(', ')}`;
  const coating = String(b.coating ?? '').trim();
  if (!Object.hasOwn(COATING, coating)) e.coating = `Coating harus salah satu dari: ${Object.keys(COATING).join(', ')}`;
  const catatan = String(b.catatan ?? '').trim();
  if (catatan.length > 300) e.catatan = 'Catatan maksimal 300 karakter';
  return { errors: e, value: { resep_id: resepId, frame_id: frameId, jenis_lensa: jenis, coating, catatan: catatan || null } };
}

module.exports = { validatePesanan };