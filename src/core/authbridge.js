'use strict';
const http = require('http');
const crypto = require('crypto');

let info = null;

async function start(refresh) {
  if (info) return info;
  const key = crypto.randomBytes(16).toString('hex');
  const srv = http.createServer(async (req, res) => {
    if (req.method !== 'POST' || req.url !== '/refresh' || req.headers['x-aurora-key'] !== key) { res.writeHead(403); return res.end(); }
    try {
      const r = await refresh();
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify(r));
    } catch (e) {
      res.writeHead(500, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: String(e.message || e) }));
    }
  });
  srv.unref();
  await new Promise((r) => srv.listen(0, '127.0.0.1', r));
  info = { port: srv.address().port, key };
  return info;
}

module.exports = { start };
