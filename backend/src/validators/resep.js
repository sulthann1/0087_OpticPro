const STEP_025 = (v) => Math.abs(v * 4 - Math.round(v * 4)) < 1e-9; // kelipatan 0,25

// Angka dari JSON (number) atau string desimal bertitik; selain itu null
function toNumber(v) {
  if (typeof v === 'number') return Number.isFinite(v) ? v : null;
  if (typeof v === 'string' && /^-?[0-9]+(\.[0-9]+)?$/.test(v.trim())) return Number(v.trim());
  return null;
}
const isBlank = (v) => v === undefined || v === null || String(v).trim() === '';

// Tanggal hari ini menurut WIB (UTC+7)
const todayWib = () => new Date(Date.now() + 7 * 3600 * 1000).toISOString().slice(0, 10);

function validDate(s) {
  if (!/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(s)) return false;
  const d = new Date(`${s}T00:00:00Z`);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
}

// REQ-RSP-03
function validateResep(b) {
  const e = {};
  const v = {};

  const tgl = String(b.tanggal_periksa ?? '').trim();
  if (!validDate(tgl)) e.tanggal_periksa = 'Tanggal periksa wajib, format YYYY-MM-DD';
  else if (tgl > todayWib()) e.tanggal_periksa = 'Tanggal periksa tidak boleh melebihi hari ini';
  v.tanggal_periksa = tgl;

  for (const [mata, label] of [['od', 'OD (kanan)'], ['os', 'OS (kiri)']]) {
    for (const f of ['sph', 'cyl']) {
      const key = `${mata}_${f}`;
      const n = toNumber(b[key]);
      if (n === null || n < -20 || n > 20 || !STEP_025(n)) e[key] = `${f.toUpperCase()} ${label} wajib, -20,00 sampai +20,00 kelipatan 0,25`;
      v[key] = n;
    }
    const axisKey = `${mata}_axis`;
    const cyl = v[`${mata}_cyl`];
    if (isBlank(b[axisKey])) {
      if (cyl !== null && cyl !== 0) e[axisKey] = `AXIS ${label} wajib bila CYL tidak 0`;
      v[axisKey] = null;
    } else {
      const a = toNumber(b[axisKey]);
      if (a === null || !Number.isInteger(a) || a < 0 || a > 180) e[axisKey] = `AXIS ${label} harus bilangan bulat 0 sampai 180`;
      else if (cyl === 0) e[axisKey] = `AXIS ${label} harus kosong bila CYL 0`;
      v[axisKey] = a;
    }
  }

  if (isBlank(b.add_value)) v.add_value = null;
  else {
    const a = toNumber(b.add_value);
    if (a === null || a <= 0 || a > 4 || !STEP_025(a)) e.add_value = 'ADD opsional, positif kelipatan 0,25 maksimal 4,00';
    v.add_value = a;
  }

  const pd = toNumber(b.pd);
  if (pd === null || !Number.isInteger(pd) || pd < 40 || pd > 80) e.pd = 'PD wajib, bilangan bulat 40 sampai 80 mm';
  v.pd = pd;

  const catatan = String(b.catatan ?? '').trim();
  if (catatan.length > 500) e.catatan = 'Catatan maksimal 500 karakter';
  v.catatan = catatan || null;

  return { errors: e, value: v };
}

module.exports = { validateResep };