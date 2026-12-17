// Waktu Indonesia Barat (UTC+7) tanpa library tambahan
function wibNow() {
  const iso = new Date(Date.now() + 7 * 3600 * 1000).toISOString();
  return { date: iso.slice(0, 10), time: iso.slice(11, 16) };
}

// 'YYYY-MM-DD' yang benar-benar ada di kalender (menolak 2026-02-30)
function validDate(s) {
  if (!/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(s)) return false;
  const d = new Date(`${s}T00:00:00Z`);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
}

module.exports = { wibNow, validDate };