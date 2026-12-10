const pool = require('../src/db/pool');

const BASE = process.env.BASE_URL || 'http://localhost:3000/api';
let pass = 0;
let fail = 0;

async function call(method, path, body, token, form) {
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  if (body && !form) headers['Content-Type'] = 'application/json';
  const res = await fetch(BASE + path, { method, headers, body: form || (body ? JSON.stringify(body) : undefined) });
  return { status: res.status, json: await res.json() };
}
function check(name, cond) {
  cond ? pass++ : fail++;
  console.log(`${cond ? 'LULUS' : 'GAGAL'}  ${name}`);
}

// ---- SETUP: login dan pembuatan data uji lewat API ----
let A;
let B;
let S;
let budiId;
let sitiId;
const RESEP = { tanggal_periksa: '2026-11-15', od_sph: -2.25, od_cyl: -0.75, od_axis: 180, os_sph: -2, os_cyl: -0.5, os_axis: 170, pd: 62 };

async function init() {
  const login = async (email, password) => (await call('POST', '/auth/login', { email, password })).json.data;
  const admin = await login('admin@opticpro.test', process.env.SEED_ADMIN_PASSWORD || 'Admin123');
  const budi = await login('budi@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123');
  const siti = await login('siti@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123');
  A = admin.accessToken;
  B = budi.accessToken;
  S = siti.accessToken;
  budiId = budi.user.id;
  sitiId = siti.user.id;
}
async function makeFrame(stok, harga = 500000) {
  const f = new FormData();
  const d = { merk: 'UjiPsn', nama_model: `UJ-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`, bahan: 'Plastik', jenis_bingkai: 'Full Rim', warna: 'Hitam', harga: String(harga), stok: String(stok) };
  Object.entries(d).forEach(([k, v]) => f.append(k, v));
  return (await call('POST', '/frames', null, A, f)).json.data.id;
}
// kind 'verified': dibuat Admin untuk Budi (Terverifikasi); 'pending': diajukan Budi (Belum Terverifikasi)
async function makeResep(kind, add) {
  const body = { ...RESEP, ...(add ? { add_value: add } : {}) };
  if (kind === 'verified') return (await call('POST', '/resep', { ...body, user_id: budiId }, A)).json.data.id;
  return (await call('POST', '/resep', body, B)).json.data.id;
}
const stokOf = async (id) => (await call('GET', `/frames/${id}`, null, A)).json.data.stok;
async function cleanup(frameIds, resepIds) {
  await pool.query('DELETE FROM pesanan_kacamata WHERE frame_id = ANY($1)', [frameIds]);
  for (const id of resepIds) await call('DELETE', `/resep/${id}`, null, A);
  for (const id of frameIds) await call('DELETE', `/frames/${id}`, null, A);
}
// ---- AKHIR SETUP ----

const order = (resepId, frameId, over = {}) => ({ resep_id: resepId, frame_id: frameId, jenis_lensa: 'Single Vision', coating: 'Tanpa', ...over });

(async () => {
  await init();
  let r;
  const fA = await makeFrame(3);
  const fB = await makeFrame(2, 700000);
  const fFull = await makeFrame(2);
  const rOk = await makeResep('verified');
  const rAdd = await makeResep('verified', 1.5);
  const rPending = await makeResep('pending');

  console.log('--- Pembuatan pesanan');
  r = await call('GET', '/pesanan/harga-lensa', null, B);
  check('daftar harga lensa -> 200', r.status === 200 && r.json.data.jenis_lensa['Single Vision'] > 0 && r.json.data.coating.Tanpa === 0);
  r = await call('POST', '/pesanan', order(rOk, fA), A);
  check('admin membuat pesanan -> 403', r.status === 403);
  r = await call('POST', '/pesanan', order(rOk, fA));
  check('tanpa token -> 401', r.status === 401);
  r = await call('POST', '/pesanan', order(rOk, fA), B);
  const o1 = r.json.data && r.json.data.id;
  const kode1 = r.json.data && r.json.data.kode_pesanan;
  check('customer membuat pesanan -> 201, kode OPT-YYYYMMDD-NNNN, status awal', r.status === 201 && /^OPT-[0-9]{8}-[0-9]{4}$/.test(kode1) && r.json.data.status_pengerjaan === 'Menunggu Konfirmasi' && r.json.data.status_pembayaran === 'Belum Bayar');
  check('harga: frame 500000 + lensa 150000 = 650000 (snapshot)', r.json.data.harga_frame === 500000 && r.json.data.harga_lensa === 150000 && r.json.data.total_harga === 650000);
  check('data gabungan: pelanggan, frame, ringkasan resep', r.json.data.nama_pelanggan === 'Budi Santoso' && r.json.data.frame_merk === 'UjiPsn' && r.json.data.od_sph === -2.25);
  check('stok frame berkurang 1 (3 -> 2)', (await stokOf(fA)) === 2);
  r = await call('POST', '/pesanan', order(rOk, fA, { catatan: 'Kedua' }), B);
  const o2 = r.json.data && r.json.data.id;
  check('kode pesanan berurutan', Number(r.json.data.kode_pesanan.slice(-4)) === Number(kode1.slice(-4)) + 1);
  r = await call('POST', '/pesanan', order(rPending, fA), B);
  check('resep belum terverifikasi -> 400 (resep_id)', r.status === 400 && r.json.data.errors.resep_id);
  r = await call('POST', '/pesanan', order(rOk, fA), S);
  check('memakai resep milik orang lain -> 400 (resep_id)', r.status === 400 && r.json.data.errors.resep_id);
  r = await call('POST', '/pesanan', order(rOk, fA, { jenis_lensa: 'Kaca', coating: 'Emas' }), B);
  check('jenis lensa dan coating tidak valid -> 400', r.status === 400 && r.json.data.errors.jenis_lensa && r.json.data.errors.coating);
  r = await call('POST', '/pesanan', order(rOk, fA, { catatan: 'x'.repeat(301) }), B);
  check('catatan lebih dari 300 karakter -> 400', r.status === 400 && r.json.data.errors.catatan);
  r = await call('POST', '/pesanan', order(rOk, 999999), B);
  check('frame tidak ada -> 400 (frame_id)', r.status === 400 && r.json.data.errors.frame_id);
  r = await call('POST', '/pesanan', order(rOk, fA, { jenis_lensa: 'Progresif' }), B);
  check('Progresif tanpa ADD pada resep -> 400 (jenis_lensa)', r.status === 400 && r.json.data.errors.jenis_lensa);
  r = await call('POST', '/pesanan', order(rAdd, fA, { jenis_lensa: 'Progresif', coating: 'Anti-Radiasi' }), B);
  const o3 = r.json.data && r.json.data.id;
  check('Progresif dengan ADD -> 201, lensa 750000 + 100000', r.status === 201 && r.json.data.harga_lensa === 850000 && r.json.data.total_harga === 1350000);
  check('stok setelah tiga pesanan: 3 -> 0', (await stokOf(fA)) === 0);
  r = await call('POST', '/pesanan', order(rOk, fA), B);
  check('stok habis -> 409', r.status === 409 && /stok/i.test(r.json.message));
  check('stok tidak negatif setelah penolakan', (await stokOf(fA)) === 0);

  console.log('--- Stok dan kode pada permintaan bersamaan');
  const burst = await Promise.all(Array.from({ length: 5 }, () => call('POST', '/pesanan', order(rOk, fFull), B)));
  const okBurst = burst.filter((x) => x.status === 201);
  check('5 pesanan serentak untuk stok 2: tepat 2 berhasil, 3 ditolak 409', okBurst.length === 2 && burst.filter((x) => x.status === 409).length === 3);
  check('kode pesanan unik pada permintaan serentak', new Set(okBurst.map((x) => x.json.data.kode_pesanan)).size === okBurst.length);
  check('stok akhir 0, tidak negatif', (await stokOf(fFull)) === 0);

  console.log('--- Membaca dan mencari');
  r = await call('GET', '/pesanan', null, B);
  check('customer hanya melihat pesanan miliknya', r.status === 200 && r.json.data.items.length >= 3 && r.json.data.items.every((x) => x.user_id === budiId));
  r = await call('GET', '/pesanan', null, S);
  check('customer lain tidak melihat pesanan Budi', r.status === 200 && r.json.data.items.every((x) => x.user_id === sitiId));
  r = await call('GET', '/pesanan', null, A);
  check('admin melihat semua pesanan beserta nama pelanggan', r.status === 200 && r.json.data.items.some((x) => x.user_id === budiId && x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', `/pesanan/${o1}`, null, B);
  check('detail oleh pemilik -> 200', r.status === 200 && r.json.data.id === o1);
  r = await call('GET', `/pesanan/${o1}`, null, S);
  check('detail oleh customer lain -> 403', r.status === 403);
  r = await call('GET', `/pesanan/${o1}`, null, A);
  check('detail oleh admin -> 200', r.status === 200);
  r = await call('GET', '/pesanan/999999', null, A);
  check('pesanan tak ada -> 404', r.status === 404);
  r = await call('GET', `/pesanan?q=${encodeURIComponent(kode1)}`, null, A);
  check('cari berdasarkan kode pesanan', r.json.data.items.length === 1 && r.json.data.items[0].id === o1);
  r = await call('GET', '/pesanan?q=budi', null, A);
  check('cari berdasarkan nama pelanggan', r.json.data.items.length >= 3 && r.json.data.items.every((x) => x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', '/pesanan?status=Selesai&limit=1', null, A);
  check('filter status dan limit', r.status === 200 && r.json.data.limit === 1 && r.json.data.items.every((x) => x.status_pengerjaan === 'Selesai'));
  r = await call('GET', '/pesanan?status=Ngawur', null, A);
  check('status filter tidak dikenal -> 400', r.status === 400);

  console.log('--- Mengubah pesanan oleh customer');
  r = await call('PUT', `/pesanan/${o1}`, order(rAdd, fA, { jenis_lensa: 'Bifocal', coating: 'Photochromic' }), B);
  check('ubah jenis lensa dan coating: total dihitung ulang (500000+350000+250000)', r.status === 200 && r.json.data.total_harga === 1100000 && r.json.data.resep_id === rAdd);
  r = await call('PUT', `/pesanan/${o1}`, order(rAdd, fB), B);
  check('ganti frame: harga mengikuti frame baru', r.status === 200 && r.json.data.frame_id === fB && r.json.data.harga_frame === 700000 && r.json.data.total_harga === 700000 + 150000);
  check('ganti frame: stok lama +1, stok baru -1', (await stokOf(fA)) === 1 && (await stokOf(fB)) === 1);
  r = await call('PUT', `/pesanan/${o1}`, order(rOk, fFull), B);
  check('ganti ke frame yang stoknya habis -> 409', r.status === 409);
  check('penolakan tidak mengubah stok maupun data (rollback)', (await stokOf(fB)) === 1 && (await stokOf(fFull)) === 0);
  r = await call('PUT', `/pesanan/${o1}`, order(rOk, fB), A);
  check('admin mengubah data pesanan -> 403', r.status === 403);
  r = await call('PUT', `/pesanan/${o1}`, order(rOk, fB), S);
  check('customer lain mengubah pesanan -> 403', r.status === 403);

  console.log('--- Alur status');
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Diproses' }, B);
  check('customer mengubah status selain batal -> 403', r.status === 403);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Ngawur' }, A);
  check('status tidak dikenal -> 400', r.status === 400);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Selesai' }, A);
  check('lompat dari Menunggu ke Selesai -> 409', r.status === 409);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Diproses' }, A);
  check('admin: Menunggu -> Diproses', r.status === 200 && r.json.data.status_pengerjaan === 'Diproses');
  r = await call('PUT', `/pesanan/${o1}`, order(rOk, fB), B);
  check('ubah pesanan setelah Diproses -> 409', r.status === 409);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Dibatalkan' }, B);
  check('customer membatalkan pesanan yang sudah Diproses -> 409', r.status === 409);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Siap Diambil' }, A);
  check('admin: Diproses -> Siap Diambil', r.status === 200 && r.json.data.status_pengerjaan === 'Siap Diambil');
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Selesai' }, A);
  check('admin: Siap Diambil -> Selesai, tanggal_selesai terisi', r.status === 200 && r.json.data.status_pengerjaan === 'Selesai' && r.json.data.tanggal_selesai !== null);
  r = await call('PATCH', `/pesanan/${o1}/status`, { status: 'Dibatalkan' }, A);
  check('membatalkan pesanan Selesai -> 409', r.status === 409);

  console.log('--- Pembatalan dan stok');
  const stokSebelum = await stokOf(fA);
  r = await call('PATCH', `/pesanan/${o2}/status`, { status: 'Dibatalkan' }, B);
  check('customer membatalkan pesanan Menunggu -> 200', r.status === 200 && r.json.data.status_pengerjaan === 'Dibatalkan');
  check('pembatalan mengembalikan stok +1', (await stokOf(fA)) === stokSebelum + 1);
  r = await call('PATCH', `/pesanan/${o2}/status`, { status: 'Dibatalkan' }, B);
  check('membatalkan dua kali -> 409', r.status === 409);
  check('stok tidak bertambah dua kali', (await stokOf(fA)) === stokSebelum + 1);
  await call('PATCH', `/pesanan/${o3}/status`, { status: 'Diproses' }, A);
  r = await call('PATCH', `/pesanan/${o3}/status`, { status: 'Dibatalkan' }, A);
  check('admin membatalkan pesanan Diproses -> 200 dan stok +1', r.status === 200 && (await stokOf(fA)) === stokSebelum + 2);

  console.log('--- Pembayaran');
  r = await call('PATCH', `/pesanan/${o1}/pembayaran`, { status_pembayaran: 'DP' }, A);
  check('admin mengubah pembayaran ke DP', r.status === 200 && r.json.data.status_pembayaran === 'DP');
  r = await call('PATCH', `/pesanan/${o1}/pembayaran`, { status_pembayaran: 'Lunas' }, A);
  check('admin mengubah pembayaran ke Lunas', r.status === 200 && r.json.data.status_pembayaran === 'Lunas');
  r = await call('PATCH', `/pesanan/${o1}/pembayaran`, { status_pembayaran: 'Lunas' }, B);
  check('customer mengubah pembayaran -> 403', r.status === 403);
  r = await call('PATCH', `/pesanan/${o1}/pembayaran`, { status_pembayaran: 'Cicil' }, A);
  check('nilai pembayaran tidak valid -> 400', r.status === 400);
  r = await call('PATCH', `/pesanan/${o2}/pembayaran`, { status_pembayaran: 'DP' }, A);
  check('pembayaran pesanan Dibatalkan -> 409', r.status === 409);

  console.log('--- Menghapus pesanan');
  r = await call('POST', '/pesanan', order(rOk, fA), B);
  const o4 = r.json.data && r.json.data.id;
  const stokO4 = await stokOf(fA);
  r = await call('DELETE', `/pesanan/${o4}`, null, S);
  check('customer lain menghapus pesanan -> 403', r.status === 403);
  r = await call('DELETE', `/pesanan/${o4}`, null, B);
  check('hapus pesanan Menunggu -> 200', r.status === 200);
  check('menghapus pesanan Menunggu mengembalikan stok', (await stokOf(fA)) === stokO4 + 1);
  r = await call('GET', `/pesanan/${o4}`, null, A);
  check('pesanan terhapus -> 404', r.status === 404);
  r = await call('DELETE', `/pesanan/${o1}`, null, A);
  check('hapus pesanan Selesai -> 409', r.status === 409);
  const stokSetelahBatal = await stokOf(fA);
  r = await call('DELETE', `/pesanan/${o3}`, null, B);
  check('hapus pesanan Dibatalkan -> 200', r.status === 200);
  check('menghapus pesanan Dibatalkan tidak menambah stok lagi', (await stokOf(fA)) === stokSetelahBatal);

  console.log('--- Keterkaitan dengan resep dan frame');
  r = await call('PUT', `/resep/${rAdd}`, { ...RESEP, pd: 60 }, A);
  check('resep yang dipakai pesanan tidak dapat diubah -> 409', r.status === 409);
  r = await call('DELETE', `/frames/${fB}`, null, A);
  check('frame yang dipakai pesanan tidak dapat dihapus -> 409', r.status === 409);

  await cleanup([fA, fB, fFull], [rOk, rAdd, rPending]);
  console.log('');
  console.log(`${pass} lulus, ${fail} gagal`);
  await pool.end();
  process.exit(fail ? 1 : 0);
})().catch(async (e) => {
  console.error('Uji berhenti:', e.message);
  await pool.end();
  process.exit(1);
});