const router = require('express').Router();
const ctl = require('../controllers/resepController');
const { authenticate, requireRole } = require('../middleware/auth');

router.use(authenticate);
router.get('/', ctl.list); // ADMIN: semua; CUSTOMER: milik sendiri (dijaga di service)
router.get('/:id', ctl.get);
router.post('/', ctl.create); // ADMIN: Terverifikasi; CUSTOMER: ajuan
router.put('/:id', ctl.update);
router.patch('/:id/verifikasi', requireRole('ADMIN'), ctl.verify);
router.delete('/:id', ctl.remove);

module.exports = router;