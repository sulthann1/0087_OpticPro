const HttpError = require('./httpError');

// Id dari URL harus bilangan bulat positif; selain itu dianggap tidak ditemukan
function parseId(value) {
  if (!/^[0-9]{1,9}$/.test(String(value)) || Number(value) < 1) throw new HttpError(404, 'Data tidak ditemukan');
  return Number(value);
}

// ?page=1&limit=20 (limit 1..100)
function parsePaging(query) {
  const page = Math.max(1, parseInt(query.page, 10) || 1);
  const limit = Math.min(100, Math.max(1, parseInt(query.limit, 10) || 20));
  return { page, limit, offset: (page - 1) * limit };
}

// Pencarian ILIKE: karakter khusus LIKE di-escape agar dibaca apa adanya
const likePattern = (q) => `%${String(q || '').trim().replace(/[\\%_]/g, '\\$&')}%`;

module.exports = { parseId, parsePaging, likePattern };