require('../src/config/env');
const bcrypt = require('bcryptjs');
const pool = require('../src/db/pool');

const adminPw = process.env.SEED_ADMIN_PASSWORD || 'Admin123';
const custPw = process.env.SEED_CUSTOMER_PASSWORD || 'Customer123';

const users = [
  ['Admin OpticPro', 'admin@opticpro.test', adminPw, '081200000001', 'ADMIN'],
  ['Budi Santoso', 'budi@opticpro.test', custPw, '081200000002', 'CUSTOMER'],
  ['Siti Rahma', 'siti@opticpro.test', custPw, '081200000003', 'CUSTOMER'],
];

(async () => {
  try {
    for (const [nama, email, pw, telp, role] of users) {
      const hash = await bcrypt.hash(pw, 10);
      await pool.query(
        `INSERT INTO users (nama_lengkap, email, password_hash, no_telepon, role)
         VALUES ($1,$2,$3,$4,$5) ON CONFLICT (lower(email)) DO NOTHING`,
        [nama, email, hash, telp, role]
      );
    }
    console.log('Seed akun demo selesai.');

    // Frame contoh (hanya bila katalog masih kosong). Foto dikosongkan; unggah lewat aplikasi.
    const nFrame = (await pool.query('SELECT count(*)::int AS n FROM katalog_frame')).rows[0].n;
    if (nFrame === 0) {
      const frames = [
        ['Ray-Ban', 'RB5154 Clubmaster', 'Plastik', 'Half Rim', 'Hitam Emas', 1450000, 6, 'Model klasik dengan alis tebal.'],
        ['Oakley', 'OX8046 Airdrop', 'Plastik', 'Full Rim', 'Abu Gelap', 1750000, 4, 'Ringan dan kuat untuk aktivitas harian.'],
        ['Lacoste', 'L2810 Slim', 'Metal', 'Full Rim', 'Silver', 1250000, 8, 'Rangka metal tipis.'],
        ['Police', 'VPLA95 Titan', 'Titanium', 'Rimless', 'Gunmetal', 2850000, 3, 'Titanium super ringan tanpa bingkai.'],
        ['Fossil', 'FOS7090 Retro', 'Plastik', 'Full Rim', 'Cokelat Tortoise', 980000, 10, 'Gaya retro bundar.'],
        ['Hummer', 'HM8021 Flex', 'Metal', 'Half Rim', 'Hitam', 650000, 12, 'Engsel fleksibel, ekonomis.'],
        ['Carrera', 'CA6641 Sport', 'Titanium', 'Half Rim', 'Biru Navy', 2450000, 2, 'Ringan, tahan karat.'],
        ['Optic Lab', 'OL100 Basic', 'Plastik', 'Full Rim', 'Transparan', 450000, 15, 'Frame dasar untuk pemakaian sehari-hari.'],
      ];
      for (const f of frames) {
        await pool.query(
          `INSERT INTO katalog_frame (merk, nama_model, bahan, jenis_bingkai, warna, harga, stok, deskripsi)
           VALUES ($1,$2,$3,$4,$5,$6,$7,$8)`,
          f
        );
      }
      console.log('Seed frame selesai.');
    }

    // Dua resep contoh untuk Budi (hanya bila belum ada resep)
    const nResep = (await pool.query('SELECT count(*)::int AS n FROM resep_lensa')).rows[0].n;
    if (nResep === 0) {
      const idOf = async (email) => (await pool.query('SELECT id FROM users WHERE lower(email) = $1', [email])).rows[0].id;
      const admin = await idOf('admin@opticpro.test');
      const budi = await idOf('budi@opticpro.test');
      await pool.query(
        `INSERT INTO resep_lensa (user_id, diperiksa_oleh, tanggal_periksa, od_sph, od_cyl, od_axis, os_sph, os_cyl, os_axis,
           add_value, pd, catatan, status_verifikasi)
         VALUES ($1,$2,'2026-11-10',-2.25,-0.75,180,-2.00,-0.50,170,NULL,62,'Pemeriksaan rutin','Terverifikasi')`,
        [budi, admin]
      );
      await pool.query(
        `INSERT INTO resep_lensa (user_id, tanggal_periksa, od_sph, od_cyl, od_axis, os_sph, os_cyl, os_axis,
           add_value, pd, catatan, status_verifikasi)
         VALUES ($1,'2025-06-01',-1.75,0,NULL,-1.50,0,NULL,NULL,63,'Dari kacamata lama','Belum Terverifikasi')`,
        [budi]
      );
      console.log('Seed resep selesai.');
    }

  } catch (e) {
    console.error('Gagal seed:', e.message);
    process.exitCode = 1;
  } finally {
    await pool.end();
  }
})();