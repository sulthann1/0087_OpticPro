const router = require('express').Router();
const ctl = require('../controllers/frameController');
const { authenticate, requireRole } = require('../middleware/auth');
const { uploadFoto } = require('../middleware/upload');

router.use(authenticate);
router.get('/', ctl.list); // semua peran
router.get('/:id', ctl.get);
router.post('/', requireRole('ADMIN'), uploadFoto, ctl.create); // multipart: field teks + berkas "foto"
router.put('/:id', requireRole('ADMIN'), uploadFoto, ctl.update);
router.delete('/:id', requireRole('ADMIN'), ctl.remove);

module.exports = router;