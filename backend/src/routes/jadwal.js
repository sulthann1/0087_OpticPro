const router = require('express').Router();
const ctl = require('../controllers/jadwalController');
const { authenticate, requireRole } = require('../middleware/auth');

router.use(authenticate);
router.get('/slots', ctl.slots);
router.get('/', ctl.list); // ADMIN: semua; CUSTOMER: milik sendiri
router.get('/:id', ctl.get);
router.post('/', requireRole('CUSTOMER'), ctl.create);
router.put('/:id', requireRole('CUSTOMER'), ctl.update);
router.patch('/:id/status', ctl.status); // ADMIN: konfirmasi, tolak, selesai; CUSTOMER: hanya batalkan (dijaga di service)
router.delete('/:id', ctl.remove);

module.exports = router;