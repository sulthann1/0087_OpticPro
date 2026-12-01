const { Pool, types } = require('pg');
const env = require('../config/env');

types.setTypeParser(1082, (v) => v);
types.setTypeParser(1700, (v) => parseFloat(v));

const pool = new Pool({
  connectionString: env.databaseUrl,
  ssl: env.dbSsl ? { rejectUnauthorized: false } : false,
  max: 10,
});

pool.on('error', (err) => console.error('Kesalahan pool PostgreSQL:', err.message));

module.exports = pool;