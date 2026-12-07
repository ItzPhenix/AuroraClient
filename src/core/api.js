const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const P = require('./paths');

const FILE = path.join(P.root, 'api.json');
const DEFAULT_PORT = 47615;
let server = null;

function readInfo() { try { return JSON.parse(fs.readFileSync(FILE, 'utf8')); } catch { return {}; } }
function writeInfo(o) { try { fs.writeFileSync(FILE, JSON.stringify(o, null, 2), { mode: 0o600 }); } catch {  } }

function same(a, b) {
  const x = Buffer.from(String(a)); const y = Buffer.from(String(b));
  return x.length === y.length && crypto.timingSafeEqual(x, y);
}

function start(ops, { port } = {}) {
  stop();
  const old = readInfo();
  const token = old.token || crypto.randomBytes(24).toString('hex');
  server = http.createServer(async (req, res) => {
    const send = (code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' }); res.end(JSON.stringify(obj)); };
    try {
      const host = String(req.headers.host || '').replace(/:\d+$/, '');
      if (req.headers.origin || !['127.0.0.1', 'localhost', '[::1]'].includes(host)) return send(403, { error: 'forbidden' });
      const auth = String(req.headers.authorization || '');
      if (!auth.startsWith('Bearer ') || !same(auth.slice(7), token)) return send(401, { error: 'invalid or missing token' });
      const url = new URL(req.url, 'http://127.0.0.1');
      const route = `${req.method} ${url.pathname.replace(/\/+$/, '')}`;
      let body = {};
      if (req.method === 'POST') {
        let raw = ''; for await (const c of req) { raw += c; if (raw.length > 65536) return send(413, { error: 'too large' }); }
        if (raw.trim()) { try { body = JSON.parse(raw); } catch { return send(400, { error: 'invalid JSON' }); } }
      }
      if (route === 'GET /v1/profiles') return send(200, { profiles: ops.profiles() });
      if (route === 'GET /v1/status') return send(200, ops.status());
      if (route === 'POST /v1/launch') return send(202, await ops.launch(String(body.profile || ''), String(body.server || '')));
      if (route === 'POST /v1/stop') { ops.stop(); return send(200, { ok: true }); }
      send(404, { error: 'unknown route' });
    } catch (e) { send(e.status || 400, { error: e.message || String(e) }); }
  });
  const listen = (p, fallback) => {
    server.once('error', (e) => { if (fallback && e.code === 'EADDRINUSE') listen(0, false); else { try { server.close(); } catch {  } server = null; } });
    server.listen(p, '127.0.0.1', () => { writeInfo({ port: server.address().port, token, pid: process.pid, version: 1 }); });
  };
  listen(port || DEFAULT_PORT, true);
}

function stop() {
  if (!server) return;
  try { server.close(); } catch {  }
  server = null;
  const i = readInfo();
  if (i.pid === process.pid) writeInfo({ token: i.token });
}

module.exports = { start, stop, FILE, DEFAULT_PORT };
