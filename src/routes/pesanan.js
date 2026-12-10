const router = require('express').Router();
const ctl = require('../controllers/pesananController');
const { authenticate, requireRole } = require('../middleware/auth');

router.use(authenticate);
router.get('/harga-lensa', ctl.hargaLensa);
router.get('/', ctl.list); // ADMIN: semua; CUSTOMER: milik sendiri
router.get('/:id', ctl.get);
router.post('/', requireRole('CUSTOMER'), ctl.create);
router.put('/:id', requireRole('CUSTOMER'), ctl.update);
router.patch('/:id/status', ctl.status); // ADMIN: alur status; CUSTOMER: hanya batalkan (dijaga di service)
router.patch('/:id/pembayaran', requireRole('ADMIN'), ctl.pembayaran);
router.delete('/:id', ctl.remove);

module.exports = router;