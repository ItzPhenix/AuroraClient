'use strict';
const http = require('http');
const crypto = require('crypto');

let info = null;
let handlers = {};
const extra = {};

function readBody(req) {
  return new Promise((resolve) => {
    let b = '';
    req.on('data', (d) => { b += d; if (b.length > 4096) req.destroy(); });
    req.on('end', () => { try { resolve(JSON.parse(b || '{}')); } catch { resolve({}); } });
  });
}

async function start(refresh, ext = {}) {
  handlers = { refresh, ...ext, ...extra };
  if (info) return info;
  const key = crypto.randomBytes(16).toString('hex');
  const srv = http.createServer(async (req, res) => {
    if (req.headers['x-aurora-key'] !== key) { res.writeHead(403); return res.end(); }
    const reply = (code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); };
    try {
      if (req.method === 'POST' && req.url === '/refresh') return reply(200, await handlers.refresh());
      if (req.method === 'GET' && req.url === '/accounts' && handlers.list) return reply(200, handlers.list());
      if (req.method === 'GET' && req.url === '/discord' && (handlers.discord || extra.discord)) return reply(200, await (handlers.discord || extra.discord)());
      if (req.method === 'POST' && req.url === '/restart' && handlers.restart) return reply(200, await handlers.restart(await readBody(req)));
      if (req.method === 'POST' && req.url === '/switch' && handlers.switchTo) {
        const body = await readBody(req);
        return reply(200, await handlers.switchTo(String(body.id || '')));
      }
      res.writeHead(404);
      res.end();
    } catch (e) {
      reply(500, { error: String(e.message || e) });
    }
  });
  srv.unref();
  await new Promise((r) => srv.listen(0, '127.0.0.1', r));
  info = { port: srv.address().port, key };
  return info;
}

function setExtra(name, fn) { extra[name] = fn; handlers[name] = fn; }

module.exports = { start, setExtra };
