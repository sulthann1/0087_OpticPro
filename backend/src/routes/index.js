const router = require('express').Router();
const ctl = require('../controllers/authController');
const { authenticate, requireRole } = require('../middleware/auth');
const { ok } = require('../utils/response');
const resepCtl = require('../controllers/resepController');

router.get('/health', (_req, res) => ok(res, { status: 'ok' }, 'OpticPro API berjalan'));

router.post('/auth/register', ctl.register);
router.post('/auth/login', ctl.login);
router.post('/auth/refresh', ctl.refresh);
router.post('/auth/logout', authenticate, ctl.logout);
router.get('/auth/me', authenticate, ctl.me);

router.use('/resep', require('./resep'));
router.get('/customers', authenticate, requireRole('ADMIN'), resepCtl.customers);

// Rute khusus ADMIN untuk menguji 403 (fitur admin lain menyusul)
router.get('/admin/ping', authenticate, requireRole('ADMIN'), (_req, res) => ok(res, { pong: true }));

router.use('/frames', require('./frame'));

router.use('/pesanan', require('./pesanan'));

router.use('/jadwal', require('./jadwal'));

module.exports = router;