'use strict';
const http = require('http');
const crypto = require('crypto');

let port = 0;
let ready = null;
const sessions = new Map();
const extra = {};

function readBody(req) {
  return new Promise((resolve) => {
    let b = '';
    req.on('data', (d) => { b += d; if (b.length > 4096) req.destroy(); });
    req.on('end', () => { try { resolve(JSON.parse(b || '{}')); } catch { resolve({}); } });
  });
}

function listen() {
  if (ready) return ready;
  const srv = http.createServer(async (req, res) => {
    const handlers = sessions.get(String(req.headers['x-aurora-key'] || ''));
    if (!handlers) { res.writeHead(403); return res.end(); }
    const reply = (code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); };
    try {
      if (req.method === 'POST' && req.url === '/refresh') return reply(200, await handlers.refresh());
      if (req.method === 'GET' && req.url === '/accounts' && handlers.list) return reply(200, handlers.list());
      if (req.method === 'GET' && req.url === '/discord' && extra.discord) return reply(200, await extra.discord());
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
  ready = new Promise((resolve, reject) => {
    srv.once('error', (e) => { ready = null; reject(e); });
    srv.listen(0, '127.0.0.1', () => { port = srv.address().port; resolve(); });
  });
  return ready;
}

async function start(refresh, ext = {}) {
  await listen();
  const key = crypto.randomBytes(16).toString('hex');
  sessions.set(key, { refresh, ...ext });
  return { port, key };
}

function end(key) { sessions.delete(key); }

function setExtra(name, fn) { extra[name] = fn; }

module.exports = { start, end, setExtra };
