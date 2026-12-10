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

        // Dua pesanan contoh untuk Budi (hanya bila belum ada pesanan)
    const nPesanan = (await pool.query('SELECT count(*)::int AS n FROM pesanan_kacamata')).rows[0].n;
    if (nPesanan === 0) {
      const budi = (await pool.query("SELECT id FROM users WHERE lower(email) = 'budi@opticpro.test'")).rows[0].id;
      const resep = (
        await pool.query("SELECT id FROM resep_lensa WHERE user_id = $1 AND status_verifikasi = 'Terverifikasi' ORDER BY id LIMIT 1", [budi])
      ).rows[0];
      const frames = (await pool.query('SELECT id, harga FROM katalog_frame WHERE stok > 0 ORDER BY id LIMIT 2')).rows;
      if (resep && frames.length === 2) {
        const [f1, f2] = frames;
        await pool.query(
          `INSERT INTO pesanan_kacamata (kode_pesanan, user_id, resep_id, frame_id, jenis_lensa, coating,
             harga_frame, harga_lensa, total_harga, catatan, status_pengerjaan, status_pembayaran, created_at)
           VALUES ('OPT-20261201-0001',$1,$2,$3,'Single Vision','Tanpa',$4,150000,$5,'Pesanan contoh','Menunggu Konfirmasi','Belum Bayar','2026-12-01 10:00+07')`,
          [budi, resep.id, f1.id, f1.harga, f1.harga + 150000]
        );
        await pool.query(
          `INSERT INTO pesanan_kacamata (kode_pesanan, user_id, resep_id, frame_id, jenis_lensa, coating,
             harga_frame, harga_lensa, total_harga, status_pengerjaan, status_pembayaran, tanggal_selesai, created_at)
           VALUES ('OPT-20261125-0001',$1,$2,$3,'Single Vision','Anti-Radiasi',$4,250000,$5,'Selesai','Lunas','2026-11-28 15:00+07','2026-11-25 10:00+07')`,
          [budi, resep.id, f2.id, f2.harga, f2.harga + 250000]
        );
        await pool.query('UPDATE katalog_frame SET stok = stok - 1 WHERE id IN ($1, $2)', [f1.id, f2.id]);
        console.log('Seed pesanan selesai.');
      }
    }

  } catch (e) {
    console.error('Gagal seed:', e.message);
    process.exitCode = 1;
  } finally {
    await pool.end();
  }
})();