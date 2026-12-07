const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { prepare } = require('./test-instance');
const P = require('../../src/core/paths');

const SERVER_DIR = process.env.AURORA_MPSERVER;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
(async () => {
  const java = path.join(P.runtime, 'java-runtime-epsilon', 'bin', 'java.exe');
  const srv = spawn(java, ['-Xmx1G', '-jar', 'server.jar', 'nogui'], { cwd: SERVER_DIR });
  let ready = false;
  srv.stdout.on('data', (d) => { const t = d.toString(); if (/Done \(/.test(t)) ready = true; });
  for (let i = 0; i < 120 && !ready; i++) await sleep(1000);
  console.log('Server bereit:', ready);
  const { exe, args, gameDir } = await prepare({ jvm: ['-Daurora.boost.mptest=127.0.0.1:25599'] });
  const out = fs.createWriteStream(path.join(__dirname, '..', 'test-logs', 'mp.log'));
  const child = spawn(exe, args, { cwd: gameDir });
  child.stdout.on('data', (d) => out.write(d)); child.stderr.on('data', (d) => out.write(d));
  await new Promise((r) => child.on('exit', r));
  srv.stdin.write('stop\n'); await sleep(3000); srv.kill();
  console.log('MP-TEST fertig');
})().catch((e) => { console.error('FEHLER', e); process.exit(1); });
