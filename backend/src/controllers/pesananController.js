const pesanan = require('../services/pesananService');
const { ok } = require('../utils/response');
const wrap = require('../utils/asyncHandler');
const { parseId, parsePaging } = require('../utils/params');

exports.list = wrap(async (req, res) =>
  ok(res, await pesanan.list(req.user, { q: req.query.q, status: req.query.status, ...parsePaging(req.query) })));
exports.get = wrap(async (req, res) => ok(res, await pesanan.getById(req.user, parseId(req.params.id))));
exports.create = wrap(async (req, res) => ok(res, await pesanan.create(req.user, req.body || {}), 'Pesanan dibuat', 201));
exports.update = wrap(async (req, res) =>
  ok(res, await pesanan.update(req.user, parseId(req.params.id), req.body || {}), 'Pesanan diperbarui'));
exports.status = wrap(async (req, res) =>
  ok(res, await pesanan.changeStatus(req.user, parseId(req.params.id), (req.body || {}).status), 'Status diperbarui'));
exports.pembayaran = wrap(async (req, res) =>
  ok(res, await pesanan.setPembayaran(parseId(req.params.id), (req.body || {}).status_pembayaran), 'Pembayaran diperbarui'));
exports.remove = wrap(async (req, res) => {
  await pesanan.remove(req.user, parseId(req.params.id));
  ok(res, null, 'Pesanan dihapus');
});
exports.hargaLensa = wrap(async (_req, res) => ok(res, pesanan.hargaLensa()));