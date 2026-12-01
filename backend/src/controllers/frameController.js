const frames = require('../services/frameService');
const { ok } = require('../utils/response');
const wrap = require('../utils/asyncHandler');
const { parseId, parsePaging } = require('../utils/params');

exports.list = wrap(async (req, res) => ok(res, await frames.list({ q: req.query.q, ...parsePaging(req.query) })));
exports.get = wrap(async (req, res) => ok(res, await frames.getById(parseId(req.params.id))));
exports.create = wrap(async (req, res) => ok(res, await frames.create(req.body || {}, req.file), 'Frame ditambahkan', 201));
exports.update = wrap(async (req, res) => ok(res, await frames.update(parseId(req.params.id), req.body || {}, req.file), 'Frame diperbarui'));
exports.remove = wrap(async (req, res) => {
  await frames.remove(parseId(req.params.id));
  ok(res, null, 'Frame dihapus');
});