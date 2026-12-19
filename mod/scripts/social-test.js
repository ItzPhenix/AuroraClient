const fs = require('fs');
const path = require('path');
const net = require('net');
const os = require('os');
const { spawn } = require('child_process');
const { prepare } = require('./test-instance');

const ROOT = path.join(__dirname, '..', '..');
process.env.DATA_DIR = path.join(os.tmpdir(), 'aurora-hub-social-' + Date.now());
const { server } = require(path.join(ROOT, 'hub', 'server.js'));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function varint(n) { const b = []; do { let x = n & 0x7f; n >>>= 7; if (n) x |= 0x80; b.push(x); } while (n); return Buffer.from(b); }
function statusPing(port) {
  return new Promise((resolve, reject) => {
    const s = net.connect(port, '127.0.0.1');
    let buf = Buffer.alloc(0);
    const host = Buffer.from('127.0.0.1');
    const hs = Buffer.concat([varint(0), varint(776), varint(host.length), host, Buffer.from([port >> 8, port & 255]), varint(1)]);
    s.write(Buffer.concat([varint(hs.length), hs, varint(1), varint(0)]));
    s.on('data', (d) => {
      buf = Buffer.concat([buf, d]);
      try {
        let i = 0; let len = 0; let sh = 0;
        while (true) { const b = buf[i++]; len |= (b & 0x7f) << sh; if (!(b & 0x80)) break; sh += 7; }
        if (buf.length < i + len) return;
        let j = i; while (buf[j++] & 0x80);
        let sl = 0; sh = 0; while (true) { const b = buf[j++]; sl |= (b & 0x7f) << sh; if (!(b & 0x80)) break; sh += 7; }
        const json = buf.subarray(j, j + sl).toString('utf8');
        s.destroy();
        resolve(JSON.parse(json));
      } catch (e) { if (!(e instanceof RangeError)) {  } }
    });
    s.on('error', reject);
    setTimeout(() => reject(new Error('Ping-Timeout')), 15000);
  });
}

(async () => {
  await new Promise((r) => server.listen(0, '127.0.0.1', r));
  const hubUrl = 'ws://127.0.0.1:' + server.address().port;
  console.log('Lokaler Hub', hubUrl);
  process.env.AURORA_HUB = hubUrl;
  const Hub = require(path.join(ROOT, 'src', 'core', 'hub.js'));

  const { exe, args, gameDir } = await prepare({ jvm: ['-Daurora.boost.socialtest=true', '-Daurora.boost.shots=true', ...(process.env.AURORA_FBTEST ? ['-Daurora.boost.fbtest=true'] : []), ...(process.env.AURORA_SKIN ? ['-Daurora.skin=' + process.env.AURORA_SKIN, '-Daurora.skinModel=classic'] : []), '-Daurora.hub=' + hubUrl, '-Dmixin.debug.export=true'] });
  fs.rmSync(path.join(gameDir, 'social-done'), { force: true });
  fs.rmSync(path.join(gameDir, 'join-go'), { force: true });
  const outDir = path.join(__dirname, '..', 'test-logs');
  fs.mkdirSync(outDir, { recursive: true });
  const out = fs.createWriteStream(path.join(outDir, 'social.log'));
  const child = spawn(exe, args, { cwd: gameDir });
  let exited = false;
  const onData = (d) => { out.write(d); for (const l of d.toString().split(/\r?\n/)) if (/SOCIALTEST|Exception|FATAL/.test(l) && !/authlib|Realms|Yggdrasil/i.test(l)) console.log('  [mc]', l.slice(0, 200)); };
  child.stdout.on('data', onData); child.stderr.on('data', onData);
  child.on('exit', () => { exited = true; });

  const checks = [];
  const check = (n, ok) => { checks.push([n, !!ok]); console.log(ok ? '  ✔' : '  ✘', n); };
  try {
    Hub.start({ name: 'Friend_Test', type: 'offline' }, null);
    for (let i = 0; i < 120 && !exited; i++) {
      const h = await fetch('http://127.0.0.1:' + server.address().port + '/health').then((r) => r.json());
      if (h.online >= 2) break;
      await sleep(2000);
    }
    check('Launcher-Hub verbunden', Hub.status === 'online');
    Hub.friend('add', 'Tester');
    let f;
    for (let i = 0; i < 90; i++) {
      f = Hub.data.friends.find((x) => x.name === 'Tester');
      if (f && f.hosting) break;
      await sleep(2000);
    }
    check('Freundschaft angenommen (Mod)', !!f);
    check('Mod meldet geöffnete Welt', f && f.hosting && f.hosting.world);
    const { address, port } = await Hub.join('Tester');
    check('lokaler Eingang geöffnet ' + address, port > 0);
    let status = null;
    try { status = await statusPing(port); } catch (e) { console.log('Ping-Fehler', e.message); }
    check('Minecraft-Server antwortet durch den Tunnel (' + (status && status.version && status.version.name) + ')', status && status.version);
    try { status = await statusPing(port); } catch { status = null; }
    check('zweite Verbindung durch den Tunnel', status && status.version);
    const WS = require(path.join(ROOT, 'hub', 'node_modules', 'ws'));
    const fake = new WS(hubUrl);
    let started = false; let guestBytes = 0; let guestHello = false;
    fake.on('open', () => { fake.send(JSON.stringify({ t: 'hello', name: 'Host_Fake', kind: 'mod', version: 't' })); });
    fake.on('message', (d, isBin) => {
      if (isBin) { guestBytes += d.length; if (d.includes(Buffer.from('127.0.0.1'))) guestHello = true; return; }
      const m = JSON.parse(d.toString());
      if (m.t === 'welcome') fake.send(JSON.stringify({ t: 'friend.add', name: 'Tester' }));
      if (m.t === 'state' && !started && (m.friends || []).some((x) => x.name === 'Tester')) {
        started = true; fake.send(JSON.stringify({ t: 'host.start', world: 'FakeWelt', max: 8, allow: ['Tester'] }));
        setTimeout(() => fake.send(JSON.stringify({ t: 'dm.send', to: 'Tester', text: 'Hey! Kommst du auf meine Welt?' })), 500);
        setTimeout(() => fake.send(JSON.stringify({ t: 'dm.send', to: 'Tester', text: 'Ich habe gerade ein neues Haus gebaut.' })), 900);
      }
    });
    for (let i = 0; i < 60 && !started; i++) await sleep(1000);
    check('simulierter Freund ist verbunden und hostet', started);
    await sleep(3000);
    fs.writeFileSync(path.join(gameDir, 'join-go'), 'x');
    for (let i = 0; i < 90 && !guestHello; i++) await sleep(1000);
    check('Beitritt aus dem Spiel: Verbindung kommt beim Host an (' + guestBytes + ' Bytes)', guestHello);
    fake.close();
  } catch (e) { console.log('FEHLER', e); check('Testablauf', false); }
  fs.writeFileSync(path.join(gameDir, 'social-done'), 'x');
  for (let i = 0; i < 60 && !exited; i++) await sleep(1000);
  if (!exited) child.kill();
  Hub.stop();
  await sleep(500);
  const log = fs.existsSync(path.join(gameDir, 'logs', 'latest.log')) ? fs.readFileSync(path.join(gameDir, 'logs', 'latest.log'), 'utf8') : '';
  fs.writeFileSync(path.join(outDir, 'latest-social.log'), log);
  check('Direktnachricht im Mod angekommen', /SOCIALTEST chat Host_Fake: \[.*Kommst du auf meine Welt/.test(log));
  check('Hub online im Mod', /SOCIALTEST hub online/.test(log));
  check('Badge: Logo-Zeichen mit aurora-Schrift', /SOCIALTEST badge: text=' Tester' siblings=\d font=\S*aurora/.test(log) || /SOCIALTEST badge:.*aurora/.test(log));
  check('ohne Haken kein Öffnen', /auswahl leer: .*aktiv=false/.test(log));
  check('Welt geöffnet', /startHosting -> null hosting=true published=true/.test(log));
  check('Hosting danach beendet', /hosting nach stop=false/.test(log));
  check('Test komplett', /SOCIALTEST DONE/.test(log));
  check('keine Mixin-Fehler', !/(Mixin apply.*failed|InvalidMixinException|InjectionError|Critical injection failure)/i.test(log));
  check('kein Aurora-Code in Stacktraces', !/(\tat .*net\.aurora\.boost|SOCIALTEST FAIL)/.test(log));
  const ok = checks.every(([, p]) => p);
  console.log(ok ? 'SOCIAL-OK' : 'SOCIAL-FAIL');
  process.exit(ok ? 0 : 1);
})().catch((e) => { console.error('FEHLER', e); process.exit(1); });
