const pool = require('../db/pool');
const { likePattern } = require('../utils/params');

async function listCustomers(q) {
  const r = await pool.query(
    `SELECT id, nama_lengkap, email FROM users
     WHERE role = 'CUSTOMER' AND (nama_lengkap ILIKE $1 OR email ILIKE $1)
     ORDER BY nama_lengkap LIMIT 20`,
    [likePattern(q)]
  );
  return r.rows;
}

module.exports = { listCustomers };