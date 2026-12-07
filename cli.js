const fs = require('fs');
const http = require('http');
const path = require('path');
const { spawn } = require('child_process');
const P = require('./src/core/paths');
const API_FILE = path.join(P.root, 'api.json');

const argv = process.argv.slice(2);
const flags = { json: false, detach: false, server: '' };
const pos = [];
for (let i = 0; i < argv.length; i++) {
  const a = argv[i];
  if (a === '--json') flags.json = true;
  else if (a === '--detach' || a === '-d') flags.detach = true;
  else if (a === '--server' || a === '-s') flags.server = argv[++i] || '';
  else if (a === '-h' || a === '--help') pos.unshift('help');
  else pos.push(a);
}
const cmd = (pos[0] || 'help').toLowerCase();

const out = (s = '') => process.stdout.write(s + '\n');
const die = (s, code = 1) => { process.stderr.write(s + '\n'); process.exit(code); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function info() { try { return JSON.parse(fs.readFileSync(API_FILE, 'utf8')); } catch { return {}; } }

function request(method, route, body) {
  const i = info();
  return new Promise((resolve, reject) => {
    if (!i.port || !i.token) return reject(Object.assign(new Error('Aurora Client is not running'), { offline: true }));
    const data = body ? JSON.stringify(body) : null;
    const req = http.request({ host: '127.0.0.1', port: i.port, path: route, method, timeout: 8000, headers: { Authorization: 'Bearer ' + i.token, ...(data ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(data) } : {}) } }, (res) => {
      let raw = ''; res.on('data', (c) => { raw += c; });
      res.on('end', () => {
        let j = {}; try { j = JSON.parse(raw); } catch {  }
        if (res.statusCode >= 400) reject(Object.assign(new Error(j.error || 'HTTP ' + res.statusCode), { status: res.statusCode }));
        else resolve(j);
      });
    });
    req.on('timeout', () => req.destroy(Object.assign(new Error('Aurora Client is not responding'), { offline: true })));
    req.on('error', (e) => reject(e.offline ? e : Object.assign(new Error('Aurora Client is not running'), { offline: true })));
    if (data) req.write(data);
    req.end();
  });
}

async function ensureRunning() {
  try { await request('GET', '/v1/status'); return; } catch (e) { if (!e.offline) throw e; }
  const exe = process.env.AURORA_EXE;
  if (!exe) die('Aurora Client is not running. Start the launcher first.');
  process.stderr.write('Starting Aurora Client ...\n');
  const env = { ...process.env }; delete env.ELECTRON_RUN_AS_NODE;
  spawn(exe, [], { detached: true, stdio: 'ignore', env }).unref();
  for (let i = 0; i < 90; i++) {
    await sleep(500);
    try { await request('GET', '/v1/status'); return; } catch {  }
  }
  die('Aurora Client did not start in time.');
}

const ago = (t) => { if (!t) return 'never'; const d = Math.floor((Date.now() - t) / 60000); return d < 1 ? 'just now' : d < 60 ? d + ' min ago' : d < 2880 ? Math.floor(d / 60) + ' h ago' : Math.floor(d / 1440) + ' d ago'; };
const hours = (ms) => (ms ? (ms / 3600000).toFixed(1) + ' h' : '-');

function table(rows, head) {
  const all = [head, ...rows];
  const w = head.map((_, c) => Math.max(...all.map((r) => String(r[c]).length)));
  all.forEach((r, i) => { out(r.map((v, c) => String(v).padEnd(w[c])).join('  ').trimEnd()); if (!i) out(w.map((n) => '-'.repeat(n)).join('  ')); });
}

function offlineProfiles() {
  try { return (JSON.parse(fs.readFileSync(P.config, 'utf8')).profiles || []).map((p) => ({ id: p.id, name: p.name, mc: p.mc, loader: p.loader, lastPlayed: p.lastPlayed || null, playtime: p.playtime || 0 })); } catch { return []; }
}

async function main() {
  switch (cmd) {
    case 'help': case '?': {
      out('Aurora Client CLI\n');
      out('  aurora list [--json]                         list instances (profiles)');
      out('  aurora launch <instance> [-s host:port] [-d] start an instance (name or id); -d = do not wait');
      out('  aurora status [--json]                       show whether a game is running');
      out('  aurora stop                                  stop the running game');
      out('\nThe launcher is started automatically if it is not running.');
      out('HTTP API: see ' + API_FILE + ' (port + bearer token), routes /v1/profiles, /v1/status, /v1/launch, /v1/stop');
      return;
    }
    case 'list': case 'ls': {
      let list; let st = null;
      try { list = (await request('GET', '/v1/profiles')).profiles; st = await request('GET', '/v1/status'); } catch (e) { if (!e.offline) throw e; list = offlineProfiles(); }
      if (flags.json) return out(JSON.stringify(list, null, 2));
      if (!list.length) return out('No instances.');
      table(list.map((p) => [st && st.running && st.profileId === p.id ? '>' : '', p.id, p.name, p.mc, p.loader, ago(p.lastPlayed), hours(p.playtime)]), ['', 'ID', 'NAME', 'MC', 'LOADER', 'LAST PLAYED', 'PLAYTIME']);
      return;
    }
    case 'status': {
      await ensureRunning();
      const s = await request('GET', '/v1/status');
      if (flags.json) return out(JSON.stringify(s, null, 2));
      out(s.state === 'running' ? `Running: ${s.profileName} (${s.profileId}), since ${ago(s.since)}` : s.state === 'installing' ? `Starting: ${s.profileName || ''} ...` : 'No game running.');
      if (s.error) out('Last error: ' + s.error);
      return;
    }
    case 'launch': case 'start': case 'run': {
      const name = pos.slice(1).join(' ');
      if (!name) die('Usage: aurora launch <instance> [--server host:port]');
      await ensureRunning();
      const r = await request('POST', '/v1/launch', { profile: name, server: flags.server });
      out(`Starting ${r.profileName} (${r.mc}, ${r.loader}) ...`);
      if (flags.detach) return;
      let last = '';
      for (let i = 0; i < 3600; i++) {
        await sleep(1000);
        const s = await request('GET', '/v1/status');
        if (s.state === 'running') return out('Game is running.');
        if (s.state === 'idle') { if (s.error) die('Launch failed: ' + s.error); return out('Game ended.'); }
        if (s.stage && s.stage !== last) { last = s.stage; out('  ' + s.stage); }
      }
      return;
    }
    case 'stop': {
      await request('POST', '/v1/stop');
      out('Stop signal sent.');
      return;
    }
    default: die(`Unknown command "${cmd}". Try: aurora help`);
  }
}

main().catch((e) => die('Error: ' + e.message));
