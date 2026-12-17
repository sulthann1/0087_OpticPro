// Uji alur Jadwal Kunjungan. Server harus menyala dan akun demo sudah di-seed.
const pool = require('../src/db/pool');

const BASE = process.env.BASE_URL || 'http://localhost:3000/api';
let pass = 0;
let fail = 0;
const created = [];

async function call(method, path, body, token) {
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  if (body) headers['Content-Type'] = 'application/json';
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  return { status: res.status, json: await res.json() };
}
function check(name, cond) {
  cond ? pass++ : fail++;
  console.log(`${cond ? 'LULUS' : 'GAGAL'}  ${name}`);
}

// ---- SETUP: login lewat API ----
let A;
let B;
let S;
async function init() {
  const login = async (email, password) => (await call('POST', '/auth/login', { email, password })).json.data;
  A = (await login('admin@opticpro.test', process.env.SEED_ADMIN_PASSWORD || 'Admin123')).accessToken;
  B = (await login('budi@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123')).accessToken;
  S = (await login('siti@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123')).accessToken;
}
// ---- AKHIR SETUP ----

const wibNow = () => {
  const iso = new Date(Date.now() + 7 * 3600 * 1000).toISOString();
  return { date: iso.slice(0, 10), time: iso.slice(11, 16) };
};
const plusDays = (n) => new Date(Date.now() + 7 * 3600 * 1000 + n * 86400 * 1000).toISOString().slice(0, 10);
const T = plusDays(30 + Math.floor(Math.random() * 270)); // tanggal uji
const T2 = plusDays(30 + Math.floor(Math.random() * 270) + 301);
const book = async (token, tanggal, jam, extra = {}) => {
  const r = await call('POST', '/jadwal', { tanggal, jam, ...extra }, token);
  if (r.status === 201) created.push(r.json.data.id);
  return r;
};

(async () => {
  await init();
  let r;

  console.log('--- Slot');
  r = await call('GET', `/jadwal/slots?tanggal=${T}`, null, B);
  check('slot sehari: 16 slot 09:00 sampai 16:30, semua tersedia', r.status === 200 && r.json.data.length === 16 && r.json.data[0].jam === '09:00' && r.json.data[15].jam === '16:30' && r.json.data.every((x) => x.tersedia));
  r = await call('GET', '/jadwal/slots?tanggal=2026-02-30', null, B);
  check('tanggal tidak valid pada slot -> 400', r.status === 400);
  r = await call('GET', `/jadwal/slots?tanggal=${plusDays(-3)}`, null, B);
  check('tanggal lampau: semua slot tidak tersedia', r.status === 200 && r.json.data.every((x) => !x.tersedia));
  r = await call('GET', `/jadwal/slots?tanggal=${T}`);
  check('slot tanpa token -> 401', r.status === 401);

  console.log('--- Membuat jadwal');
  r = await book(A, T, '10:00');
  check('admin membuat jadwal -> 403', r.status === 403);
  r = await call('POST', '/jadwal', { tanggal: T, jam: '10:00' });
  check('tanpa token -> 401', r.status === 401);
  r = await book(B, T, '10:00', { keluhan: 'Pandangan kabur' });
  const j1 = r.json.data && r.json.data.id;
  check('customer membuat jadwal -> 201, status Menunggu, data gabungan', r.status === 201 && r.json.data.status === 'Menunggu' && r.json.data.tanggal === T && r.json.data.jam === '10:00' && r.json.data.nama_pelanggan === 'Budi Santoso');
  r = await call('GET', `/jadwal/slots?tanggal=${T}`, null, S);
  check('slot terisi tampil tidak tersedia', r.json.data.find((x) => x.jam === '10:00').tersedia === false && r.json.data.find((x) => x.jam === '10:30').tersedia === true);
  r = await book(S, T, '10:00');
  check('slot yang sama oleh customer lain -> 409', r.status === 409 && r.json.data.errors.jam);
  const bad = [
    ['tanggal masa lalu', { tanggal: plusDays(-1), jam: '10:00' }, 'tanggal'],
    ['tanggal tidak valid', { tanggal: '2026-02-30', jam: '10:00' }, 'tanggal'],
    ['jam di luar jam buka (08:00)', { tanggal: T, jam: '08:00' }, 'jam'],
    ['jam setelah slot terakhir (17:00)', { tanggal: T, jam: '17:00' }, 'jam'],
    ['jam bukan kelipatan 30 menit', { tanggal: T, jam: '10:15' }, 'jam'],
    ['keluhan lebih dari 300 karakter', { tanggal: T, jam: '11:00', keluhan: 'x'.repeat(301) }, 'keluhan'],
  ];
  for (const [nama, body, field] of bad) {
    r = await call('POST', '/jadwal', body, B);
    check(`validasi: ${nama} -> 400 (${field})`, r.status === 400 && r.json.data.errors[field]);
  }
  const now = wibNow();
  if (now.time > '09:00') {
    r = await call('POST', '/jadwal', { tanggal: now.date, jam: '09:00' }, B);
    check('slot hari ini yang sudah lewat -> 400 (jam)', r.status === 400 && r.json.data.errors.jam);
  } else {
    console.log('LEWAT  slot hari ini yang sudah lewat (hanya berlaku setelah 09:00 WIB)');
  }

  console.log('--- Permintaan serentak');
  const burst = await Promise.all(Array.from({ length: 5 }, (_, i) => call('POST', '/jadwal', { tanggal: T2, jam: '14:00' }, i % 2 ? B : S)));
  burst.filter((x) => x.status === 201).forEach((x) => created.push(x.json.data.id));
  check('5 booking serentak pada satu slot: tepat 1 berhasil, 4 ditolak 409', burst.filter((x) => x.status === 201).length === 1 && burst.filter((x) => x.status === 409).length === 4);

  console.log('--- Membaca dan mencari');
  r = await call('GET', '/jadwal', null, B);
  check('customer hanya melihat jadwal miliknya', r.status === 200 && r.json.data.items.length >= 1 && r.json.data.items.every((x) => x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', '/jadwal', null, A);
  check('admin melihat semua jadwal beserta nama pelanggan', r.status === 200 && r.json.data.items.some((x) => x.id === j1 && x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', `/jadwal?tanggal=${T}`, null, A);
  check('filter tanggal', r.json.data.items.length >= 1 && r.json.data.items.every((x) => x.tanggal === T));
  r = await call('GET', '/jadwal?tanggal=bukan-tanggal', null, A);
  check('filter tanggal tidak valid -> 400', r.status === 400);
  r = await call('GET', '/jadwal?q=budi', null, A);
  check('admin mencari dengan nama pelanggan', r.json.data.items.length >= 1 && r.json.data.items.every((x) => x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', '/jadwal?q=siti', null, B);
  check('customer tidak dapat menelusuri jadwal orang lain lewat nama', r.status === 200 && r.json.data.items.length === 0);
  r = await call('GET', `/jadwal?q=${T}`, null, B);
  check('cari berdasarkan tanggal', r.json.data.items.length >= 1 && r.json.data.items.every((x) => x.tanggal === T));
  r = await call('GET', '/jadwal?q=Menunggu&limit=1', null, A);
  check('cari berdasarkan status, dengan limit', r.json.data.limit === 1 && r.json.data.items.length === 1 && r.json.data.items[0].status === 'Menunggu');
  r = await call('GET', '/jadwal?status=Ngawur', null, A);
  check('status filter tidak dikenal -> 400', r.status === 400);
  r = await call('GET', `/jadwal/${j1}`, null, B);
  check('detail oleh pemilik -> 200', r.status === 200 && r.json.data.id === j1);
  r = await call('GET', `/jadwal/${j1}`, null, S);
  check('detail oleh customer lain -> 403', r.status === 403);
  r = await call('GET', `/jadwal/${j1}`, null, A);
  check('detail oleh admin -> 200', r.status === 200);
  r = await call('GET', '/jadwal/999999', null, A);
  check('jadwal tak ada -> 404', r.status === 404);

  console.log('--- Mengubah jadwal');
  r = await book(S, T, '11:00');
  const j2 = r.json.data && r.json.data.id;
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '11:00' }, B);
  check('ubah ke slot yang sudah terisi -> 409', r.status === 409);
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '13:30', keluhan: 'Diubah' }, B);
  check('ubah jam dan keluhan -> 200', r.status === 200 && r.json.data.jam === '13:30' && r.json.data.keluhan === 'Diubah');
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '13:30', keluhan: 'Tanpa perubahan slot' }, B);
  check('menyimpan ulang slot sendiri tidak dianggap bentrok', r.status === 200);
  r = await call('GET', `/jadwal/slots?tanggal=${T}`, null, S);
  check('slot lama dibebaskan setelah dipindah', r.json.data.find((x) => x.jam === '10:00').tersedia === true && r.json.data.find((x) => x.jam === '13:30').tersedia === false);
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '15:00' }, S);
  check('customer lain mengubah jadwal -> 403', r.status === 403);
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '15:00' }, A);
  check('admin mengubah data jadwal -> 403', r.status === 403);
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: plusDays(-2), jam: '15:00' }, B);
  check('ubah ke tanggal lampau -> 400', r.status === 400);

  console.log('--- Alur status');
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Dikonfirmasi' }, B);
  check('customer mengubah status selain batal -> 403', r.status === 403);
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Ngawur' }, A);
  check('status tidak dikenal -> 400', r.status === 400);
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Selesai' }, A);
  check('lompat dari Menunggu ke Selesai -> 409', r.status === 409);
  r = await call('PATCH', `/jadwal/${j2}/status`, { status: 'Dibatalkan' }, A);
  check('admin menolak tanpa alasan -> 400 (catatan_admin)', r.status === 400 && r.json.data.errors.catatan_admin);
  r = await call('PATCH', `/jadwal/${j2}/status`, { status: 'Dibatalkan', catatan_admin: 'Dokter tidak praktik' }, A);
  check('admin menolak dengan alasan -> Dibatalkan + catatan_admin', r.status === 200 && r.json.data.status === 'Dibatalkan' && r.json.data.catatan_admin === 'Dokter tidak praktik');
  r = await book(B, T, '11:00');
  check('slot yang ditolak dapat dipesan lagi', r.status === 201);
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Dikonfirmasi' }, A);
  check('admin: Menunggu -> Dikonfirmasi', r.status === 200 && r.json.data.status === 'Dikonfirmasi');
  r = await call('PUT', `/jadwal/${j1}`, { tanggal: T, jam: '15:00' }, B);
  check('ubah jadwal setelah Dikonfirmasi -> 409', r.status === 409);
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Dibatalkan' }, B);
  check('customer membatalkan jadwal yang sudah Dikonfirmasi -> 409', r.status === 409);
  r = await call('DELETE', `/jadwal/${j1}`, null, B);
  check('hapus jadwal Dikonfirmasi -> 409', r.status === 409);
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Selesai' }, A);
  check('admin: Dikonfirmasi -> Selesai', r.status === 200 && r.json.data.status === 'Selesai');
  r = await call('PATCH', `/jadwal/${j1}/status`, { status: 'Dibatalkan', catatan_admin: 'x' }, A);
  check('mengubah jadwal Selesai -> 409', r.status === 409);
  r = await call('DELETE', `/jadwal/${j1}`, null, A);
  check('hapus jadwal Selesai -> 409', r.status === 409);

  console.log('--- Pembatalan dan penghapusan');
  r = await book(B, T, '16:30');
  const j3 = r.json.data && r.json.data.id;
  r = await call('PATCH', `/jadwal/${j3}/status`, { status: 'Dibatalkan' }, S);
  check('customer lain membatalkan jadwal orang -> 403', r.status === 403);
  r = await call('PATCH', `/jadwal/${j3}/status`, { status: 'Dibatalkan' }, B);
  check('customer membatalkan jadwal Menunggu -> 200', r.status === 200 && r.json.data.status === 'Dibatalkan');
  r = await call('PATCH', `/jadwal/${j3}/status`, { status: 'Dibatalkan' }, B);
  check('membatalkan dua kali -> 409', r.status === 409);
  r = await call('GET', `/jadwal/slots?tanggal=${T}`, null, S);
  check('pembatalan membebaskan slot', r.json.data.find((x) => x.jam === '16:30').tersedia === true);
  r = await call('DELETE', `/jadwal/${j3}`, null, S);
  check('customer lain menghapus jadwal orang -> 403', r.status === 403);
  r = await call('DELETE', `/jadwal/${j3}`, null, B);
  check('hapus jadwal Dibatalkan -> 200', r.status === 200);
  r = await call('GET', `/jadwal/${j3}`, null, A);
  check('jadwal terhapus -> 404', r.status === 404);
  r = await book(B, T, '09:30');
  const j4 = r.json.data && r.json.data.id;
  r = await call('DELETE', `/jadwal/${j4}`, null, B);
  check('hapus jadwal Menunggu -> 200', r.status === 200);

  if (created.length) await pool.query('DELETE FROM jadwal_kunjungan WHERE id = ANY($1)', [created]);
  console.log('');
  console.log(`${pass} lulus, ${fail} gagal`);
  await pool.end();
  process.exit(fail ? 1 : 0);
})().catch(async (e) => {
  console.error('Uji berhenti:', e.message);
  if (created.length) await pool.query('DELETE FROM jadwal_kunjungan WHERE id = ANY($1)', [created]).catch(() => {});
  await pool.end();
  process.exit(1);
});