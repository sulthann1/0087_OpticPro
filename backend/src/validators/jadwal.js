const { wibNow, validDate } = require('../utils/wib');

// REQ-JDW-01: slot 30 menit, 09:00 sampai 16:30
const SLOT_JAM = [];
for (let h = 9; h <= 16; h++) for (const m of ['00', '30']) SLOT_JAM.push(`${String(h).padStart(2, '0')}:${m}`);

function validateJadwal(b) {
  const e = {};
  const now = wibNow();
  const tanggal = String(b.tanggal ?? '').trim();
  if (!validDate(tanggal)) e.tanggal = 'Tanggal wajib, format YYYY-MM-DD';
  else if (tanggal < now.date) e.tanggal = 'Tanggal tidak boleh di masa lalu';
  const jam = String(b.jam ?? '').trim();
  if (!SLOT_JAM.includes(jam)) e.jam = 'Jam harus salah satu slot 09:00 sampai 16:30 (setiap 30 menit)';
  else if (!e.tanggal && tanggal === now.date && jam <= now.time) e.jam = 'Jam tersebut sudah lewat';
  const keluhan = String(b.keluhan ?? '').trim();
  if (keluhan.length > 300) e.keluhan = 'Keluhan maksimal 300 karakter';
  return { errors: e, value: { tanggal, jam, keluhan: keluhan || null } };
}

module.exports = { SLOT_JAM, validateJadwal };