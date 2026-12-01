const pool = require('../src/db/pool');

const BASE = process.env.BASE_URL || 'http://localhost:3000/api';
const PNG = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==', 'base64');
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
const login = async (email, password) => (await call('POST', '/auth/login', { email, password })).json.data;
function frameForm(over = {}, withPhoto = false) {
  const f = new FormData();
  const d = { merk: 'Uji', nama_model: 'UJ-1', bahan: 'Plastik', jenis_bingkai: 'Full Rim', warna: 'Hitam', harga: '500000', stok: '3', ...over };
  Object.entries(d).forEach(([k, v]) => f.append(k, v));
  if (withPhoto) f.append('foto', new Blob([PNG], { type: 'image/png' }), 'uji.png');
  return f;
}

(async () => {
  const admin = await login('admin@opticpro.test', process.env.SEED_ADMIN_PASSWORD || 'Admin123');
  const budi = await login('budi@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123');
  const siti = await login('siti@opticpro.test', process.env.SEED_CUSTOMER_PASSWORD || 'Customer123');
  const A = admin.accessToken;
  const B = budi.accessToken;
  const S = siti.accessToken;
  let r;

  console.log('--- Katalog Frame');
  r = await call('GET', '/frames', null, B);
  check('customer melihat daftar frame (200, items, total, limit 20)', r.status === 200 && r.json.data.items.length >= 8 && r.json.data.limit === 20 && r.json.data.total >= 8);
  r = await call('GET', '/frames');
  check('daftar frame tanpa token -> 401', r.status === 401);
  r = await call('GET', '/frames?q=ray', null, B);
  check('pencarian "ray" hanya mengembalikan frame yang cocok', r.status === 200 && r.json.data.items.length > 0 && r.json.data.items.every((x) => /ray/i.test(x.merk + x.nama_model + x.bahan)));
  r = await call('GET', '/frames?q=titanium', null, B);
  check('pencarian berdasarkan bahan', r.json.data.items.length > 0 && r.json.data.items.every((x) => x.bahan === 'Titanium'));
  r = await call('GET', '/frames?page=1&limit=3', null, B);
  check('pagination limit 3', r.json.data.items.length === 3 && r.json.data.total >= 8);
  r = await call('GET', '/frames?q=%25', null, B);
  check('karakter % dalam pencarian tidak jadi wildcard', r.status === 200 && r.json.data.items.length === 0);
  r = await call('POST', '/frames', null, B, frameForm());
  check('customer menambah frame -> 403', r.status === 403);
  r = await call('POST', '/frames', null, A, frameForm({ harga: 'abc', stok: '-1', bahan: 'Kayu', merk: '' }));
  check('frame tidak valid -> 400 + pesan per field', r.status === 400 && r.json.data.errors.harga && r.json.data.errors.stok && r.json.data.errors.bahan && r.json.data.errors.merk);
  r = await call('POST', '/frames', null, A, frameForm());
  const fid = r.json.data && r.json.data.id;
  check('admin menambah frame tanpa foto -> 201, gambar_url null', r.status === 201 && r.json.data.gambar_url === null && r.json.data.harga === 500000);
  r = await call('PUT', `/frames/${fid}`, null, A, frameForm({ stok: '9', warna: 'Merah' }));
  check('admin mengubah frame -> 200', r.status === 200 && r.json.data.stok === 9 && r.json.data.warna === 'Merah');
  r = await call('GET', `/frames/${fid}`, null, B);
  check('detail frame -> 200', r.status === 200 && r.json.data.id === fid);
  r = await call('GET', '/frames/99999', null, B);
  check('frame tak ada -> 404', r.status === 404);
  r = await call('GET', '/frames/abc', null, B);
  check('id bukan angka -> 404', r.status === 404);
  r = await call('PUT', `/frames/${fid}`, null, B, frameForm());
  check('customer mengubah frame -> 403', r.status === 403);

  if (process.env.SMOKE_UPLOAD === '1') {
    r = await call('POST', '/frames', null, A, frameForm({ nama_model: 'UJ-FOTO' }, true));
    const url = r.json.data && r.json.data.gambar_url;
    check('tambah frame dengan foto -> 201, gambar_url terisi', r.status === 201 && typeof url === 'string' && url.startsWith('http'));
    const f2 = frameForm();
    f2.append('foto', new Blob([Buffer.alloc(2 * 1024 * 1024 + 10)], { type: 'image/png' }), 'besar.png');
    r = await call('POST', '/frames', null, A, f2);
    check('foto lebih dari 2 MB -> 400', r.status === 400 && r.json.data.errors.foto);
    const f3 = frameForm();
    f3.append('foto', new Blob(['bukan gambar'], { type: 'text/plain' }), 'x.txt');
    r = await call('POST', '/frames', null, A, f3);
    check('berkas bukan gambar -> 400', r.status === 400 && r.json.data.errors.foto);
    const pid = (await call('GET', '/frames?q=UJ-FOTO', null, A)).json.data.items[0].id;
    r = await call('PUT', `/frames/${pid}`, null, A, frameForm({ nama_model: 'UJ-FOTO', stok: '1' }));
    check('edit tanpa foto baru: foto lama dipertahankan', r.status === 200 && r.json.data.gambar_url === url);
    r = await call('DELETE', `/frames/${pid}`, null, A);
    check('hapus frame berfoto -> 200', r.status === 200);
  }

  // Frame/resep yang dipakai pesanan tidak boleh diubah atau dihapus; pesanan dibuat langsung lewat SQL
  const uid = budi.user.id;
  const resepTerpakai = await call('POST', '/resep', { user_id: uid, tanggal_periksa: '2026-11-20', od_sph: -1, od_cyl: 0, os_sph: -1, os_cyl: 0, pd: 62 }, A);
  const rid = resepTerpakai.json.data.id;
  const ord = await pool.query(
    `INSERT INTO pesanan_kacamata (kode_pesanan, user_id, resep_id, frame_id, jenis_lensa, coating, harga_frame, harga_lensa, total_harga)
     VALUES ($1,$2,$3,$4,'Single Vision','Tanpa',500000,100000,600000) RETURNING id`,
    [`UJI-${Date.now()}`, uid, rid, fid]
  );
  r = await call('DELETE', `/frames/${fid}`, null, A);
  check('hapus frame yang dipakai pesanan -> 409', r.status === 409 && /pesanan/i.test(r.json.message));
  r = await call('PUT', `/resep/${rid}`, { tanggal_periksa: '2026-11-20', od_sph: -2, od_cyl: 0, os_sph: -1, os_cyl: 0, pd: 62 }, A);
  check('ubah resep yang dipakai pesanan -> 409', r.status === 409);
  r = await call('DELETE', `/resep/${rid}`, null, A);
  check('hapus resep yang dipakai pesanan -> 409', r.status === 409);
  await pool.query('DELETE FROM pesanan_kacamata WHERE id = $1', [ord.rows[0].id]);
  r = await call('DELETE', `/frames/${fid}`, null, A);
  check('hapus frame setelah tidak dipakai -> 200', r.status === 200);
  r = await call('GET', `/frames/${fid}`, null, A);
  check('frame yang dihapus -> 404', r.status === 404);
  await call('DELETE', `/resep/${rid}`, null, A);

  console.log('--- Resep Lensa');
  const valid = { tanggal_periksa: '2026-11-15', od_sph: -2.25, od_cyl: -0.75, od_axis: 180, os_sph: -2, os_cyl: -0.5, os_axis: 170, pd: 62, catatan: 'Uji' };
  r = await call('GET', '/customers?q=bud', null, A);
  check('admin mencari pelanggan', r.status === 200 && r.json.data.some((u) => u.email === 'budi@opticpro.test'));
  r = await call('GET', '/customers', null, B);
  check('customer ke /customers -> 403', r.status === 403);
  r = await call('POST', '/resep', { ...valid, user_id: uid }, A);
  const adminResepId = r.json.data && r.json.data.id;
  check('admin membuat resep -> 201, Terverifikasi, pemeriksa admin', r.status === 201 && r.json.data.status_verifikasi === 'Terverifikasi' && r.json.data.diperiksa_oleh === admin.user.id && r.json.data.nama_pelanggan === 'Budi Santoso');
  check('nilai NUMERIC dan DATE bertipe benar', typeof r.json.data.od_sph === 'number' && r.json.data.od_sph === -2.25 && r.json.data.tanggal_periksa === '2026-11-15');
  r = await call('POST', '/resep', valid, A);
  check('admin tanpa user_id -> 400', r.status === 400 && r.json.data.errors.user_id);
  const bad = [
    ['SPH bukan kelipatan 0,25', { od_sph: -2.3 }, 'od_sph'],
    ['SPH di luar rentang', { os_sph: 21 }, 'os_sph'],
    ['CYL tidak 0 tanpa AXIS', { od_axis: null }, 'od_axis'],
    ['CYL 0 tetapi AXIS diisi', { od_cyl: 0, od_axis: 90 }, 'od_axis'],
    ['AXIS di luar 0-180', { os_axis: 181 }, 'os_axis'],
    ['PD di luar 40-80', { pd: 30 }, 'pd'],
    ['ADD tidak valid', { add_value: 5 }, 'add_value'],
    ['tanggal di masa depan', { tanggal_periksa: '2999-01-01' }, 'tanggal_periksa'],
    ['tanggal tidak valid', { tanggal_periksa: '2026-02-30' }, 'tanggal_periksa'],
  ];
  for (const [nama, patch, field] of bad) {
    r = await call('POST', '/resep', { ...valid, ...patch, user_id: uid }, A);
    check(`validasi: ${nama} -> 400 (${field})`, r.status === 400 && r.json.data.errors[field]);
  }
  r = await call('POST', '/resep', { ...valid, user_id: siti.user.id, catatan: 'ajuan' }, B);
  const ajuanId = r.json.data && r.json.data.id;
  check('customer mengajukan resep: milik sendiri, Belum Terverifikasi', r.status === 201 && r.json.data.user_id === uid && r.json.data.status_verifikasi === 'Belum Terverifikasi' && r.json.data.diperiksa_oleh === null);
  r = await call('GET', '/resep', null, B);
  check('customer hanya melihat resep miliknya', r.status === 200 && r.json.data.items.length >= 2 && r.json.data.items.every((x) => x.user_id === uid));
  r = await call('GET', `/resep/${adminResepId}`, null, S);
  check('customer lain membuka resep orang -> 403', r.status === 403);
  r = await call('GET', `/resep/${adminResepId}`, null, B);
  check('pemilik membuka resepnya -> 200', r.status === 200);
  r = await call('GET', '/resep?q=budi', null, A);
  check('admin mencari resep dengan nama pelanggan', r.json.data.items.length >= 2 && r.json.data.items.every((x) => x.nama_pelanggan === 'Budi Santoso'));
  r = await call('GET', '/resep?q=2026-11-15', null, A);
  check('pencarian resep dengan tanggal', r.json.data.items.length >= 1 && r.json.data.items.every((x) => x.tanggal_periksa === '2026-11-15'));
  r = await call('PUT', `/resep/${ajuanId}`, { ...valid, pd: 64 }, B);
  check('customer mengubah ajuan sendiri -> 200', r.status === 200 && r.json.data.pd === 64);
  r = await call('PUT', `/resep/${adminResepId}`, valid, B);
  check('customer mengubah resep terverifikasi -> 403', r.status === 403);
  r = await call('PATCH', `/resep/${ajuanId}/verifikasi`, null, B);
  check('customer memverifikasi -> 403', r.status === 403);
  r = await call('PATCH', `/resep/${ajuanId}/verifikasi`, null, A);
  check('admin memverifikasi ajuan -> Terverifikasi', r.status === 200 && r.json.data.status_verifikasi === 'Terverifikasi' && r.json.data.diperiksa_oleh === admin.user.id);
  r = await call('PATCH', `/resep/${ajuanId}/verifikasi`, null, A);
  check('verifikasi ulang -> 409', r.status === 409);
  r = await call('DELETE', `/resep/${ajuanId}`, null, B);
  check('customer menghapus resep terverifikasi -> 403', r.status === 403);
  r = await call('POST', '/resep', valid, B);
  const hapusId = r.json.data.id;
  r = await call('DELETE', `/resep/${hapusId}`, null, B);
  check('customer menghapus ajuan sendiri -> 200', r.status === 200);
  r = await call('GET', `/resep/${hapusId}`, null, A);
  check('resep yang dihapus -> 404', r.status === 404);
  await call('DELETE', `/resep/${ajuanId}`, null, A);
  await call('DELETE', `/resep/${adminResepId}`, null, A);

  console.log('');
  console.log(`${pass} lulus, ${fail} gagal`);
  await pool.end();
  process.exit(fail ? 1 : 0);
})().catch(async (e) => {
  console.error('Uji berhenti:', e.message);
  await pool.end();
  process.exit(1);
});