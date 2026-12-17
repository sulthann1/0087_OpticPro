const jadwal = require('../services/jadwalService');
const { ok } = require('../utils/response');
const wrap = require('../utils/asyncHandler');
const { parseId, parsePaging } = require('../utils/params');

exports.slots = wrap(async (req, res) => ok(res, await jadwal.slots(String(req.query.tanggal || ''))));
exports.list = wrap(async (req, res) =>
  ok(res, await jadwal.list(req.user, { q: req.query.q, status: req.query.status, tanggal: req.query.tanggal, ...parsePaging(req.query) })));
exports.get = wrap(async (req, res) => ok(res, await jadwal.getById(req.user, parseId(req.params.id))));
exports.create = wrap(async (req, res) => ok(res, await jadwal.create(req.user, req.body || {}), 'Jadwal dibuat', 201));
exports.update = wrap(async (req, res) =>
  ok(res, await jadwal.update(req.user, parseId(req.params.id), req.body || {}), 'Jadwal diperbarui'));
exports.status = wrap(async (req, res) =>
  ok(res, await jadwal.changeStatus(req.user, parseId(req.params.id), req.body || {}), 'Status diperbarui'));
exports.remove = wrap(async (req, res) => {
  await jadwal.remove(req.user, parseId(req.params.id));
  ok(res, null, 'Jadwal dihapus');
});