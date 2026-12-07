const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { prepare, findJar } = require('./test-instance');
const P = require('../../src/core/paths');
const http = require('http');
(async () => {
  let auth = null;
  if (process.env.AURORA_RELOG) {
    const srv = http.createServer((req, res) => { console.log('BRIDGE', req.method, req.url, req.headers['x-aurora-key']); res.writeHead(200); res.end(JSON.stringify({ token: 'NEUES-TOKEN-123', name: 'Tester', uuid: 'x' })); });
    await new Promise((r) => srv.listen(0, '127.0.0.1', r));
    auth = srv.address().port;
  }
  const [pid, world] = process.argv.slice(2);
  const src = P.instance(pid);
  const { exe, args, gameDir } = await prepare({ jvm: ['-Daurora.boost.openworld=' + world].concat(process.env.AURORA_RELOG ? ['-Daurora.boost.relogtest=1', '-Daurora.authport=' + auth, '-Daurora.authkey=geheim'] : []) });
  if (!process.env.AURORA_OWN_MODS) fs.rmSync(path.join(gameDir, 'mods'), { recursive: true, force: true });
  if (!process.env.AURORA_OWN_MODS) fs.cpSync(path.join(src, 'mods'), path.join(gameDir, 'mods'), { recursive: true, filter: (f) => !process.env.AURORA_SKIP_MODS || !new RegExp(process.env.AURORA_SKIP_MODS, 'i').test(path.basename(f)) });
  fs.rmSync(path.join(gameDir, 'saves'), { recursive: true, force: true });
  fs.cpSync(path.join(src, 'saves', world), path.join(gameDir, 'saves', world), { recursive: true });
  for (const f of (process.env.AURORA_NO_OPTIONS ? [] : ['options.txt'])) if (fs.existsSync(path.join(src, f))) fs.copyFileSync(path.join(src, f), path.join(gameDir, f));
  fs.cpSync(path.join(src, 'config'), path.join(gameDir, 'config'), { recursive: true, force: true });
  fs.copyFileSync(findJar(), path.join(gameDir, 'mods', 'aurora-boost-mc26.3.jar'));
  if (process.env.AURORA_RES) args.push('--width', process.env.AURORA_RES.split('x')[0], '--height', process.env.AURORA_RES.split('x')[1]);
  const child = spawn(exe, args, { cwd: gameDir });
  const on = (d) => { for (const l of d.toString().split(/\r?\n/)) if (/WORLDTEST/.test(l)) console.log(l.replace(/.*WORLDTEST/, 'WORLDTEST').slice(0, 200)); };
  child.stdout.on('data', on); child.stderr.on('data', on);
  await new Promise((r) => child.on('exit', r));
})().catch((e) => console.error(e));
