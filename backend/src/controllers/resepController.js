const resep = require('../services/resepService');
const users = require('../services/userService');
const { ok } = require('../utils/response');
const wrap = require('../utils/asyncHandler');
const { parseId, parsePaging } = require('../utils/params');

exports.list = wrap(async (req, res) => ok(res, await resep.list(req.user, { q: req.query.q, ...parsePaging(req.query) })));
exports.get = wrap(async (req, res) => ok(res, await resep.getById(req.user, parseId(req.params.id))));
exports.create = wrap(async (req, res) => ok(res, await resep.create(req.user, req.body || {}), 'Resep tersimpan', 201));
exports.update = wrap(async (req, res) => ok(res, await resep.update(req.user, parseId(req.params.id), req.body || {}), 'Resep diperbarui'));
exports.verify = wrap(async (req, res) => ok(res, await resep.verify(req.user, parseId(req.params.id)), 'Resep diverifikasi'));
exports.remove = wrap(async (req, res) => {
  await resep.remove(req.user, parseId(req.params.id));
  ok(res, null, 'Resep dihapus');
});
exports.customers = wrap(async (req, res) => ok(res, await users.listCustomers(req.query.q)));