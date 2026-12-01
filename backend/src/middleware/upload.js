const multer = require('multer');
const HttpError = require('../utils/httpError');
const { EXT } = require('../services/storageService');

const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 2 * 1024 * 1024, files: 1 },
  fileFilter: (_req, file, cb) =>
    EXT[file.mimetype]
      ? cb(null, true)
      : cb(new HttpError(400, 'Format foto harus JPG, PNG, atau WebP', { foto: 'Format foto harus JPG, PNG, atau WebP' })),
});

const uploadFoto = (req, res, next) =>
  upload.single('foto')(req, res, (err) => {
    if (!err) return next();
    if (err.code === 'LIMIT_FILE_SIZE') return next(new HttpError(400, 'Ukuran foto maksimal 2 MB', { foto: 'Ukuran foto maksimal 2 MB' }));
    if (err instanceof multer.MulterError) return next(new HttpError(400, 'Unggahan tidak valid'));
    next(err);
  });

module.exports = { uploadFoto };