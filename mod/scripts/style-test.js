const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { prepare, findJar } = require('./test-instance');
const P = require('../../src/core/paths');
(async () => {
  const [pid = 'standard-4103', world = 'New World'] = process.argv.slice(2);
  const { exe, args, gameDir } = await prepare({ withSodium: process.argv.includes('--sodium'), jvm: ['-Daurora.boost.styletest=' + world].concat(process.env.AURORA_WORLDS ? ['-Daurora.boost.styletest.worlds=' + process.env.AURORA_WORLDS] : []).concat(process.env.AURORA_PRESET ? ['-Daurora.preset=' + process.env.AURORA_PRESET] : []) });
  if (world !== '-' && world !== '+') fs.cpSync(path.join(P.instance(pid), 'saves', world), path.join(gameDir, 'saves', world), { recursive: true });
  for (const w of (process.env.AURORA_WORLDS || '').split('|').filter(Boolean)) fs.cpSync(path.join(P.instance(pid), 'saves', w), path.join(gameDir, 'saves', w), { recursive: true });
  if (process.env.AURORA_MAPS) fs.cpSync(path.join(P.instance(pid), 'config', 'aurora_map'), path.join(gameDir, 'config', 'aurora_map'), { recursive: true });
  if (process.env.AURORA_WAYPOINTS) { fs.mkdirSync(path.join(gameDir, 'config'), { recursive: true }); fs.writeFileSync(path.join(gameDir, 'config', 'aurora_boost_waypoints.json'), process.env.AURORA_WAYPOINTS); }
  if (process.env.AURORA_PROFILE_MODS) {
    fs.rmSync(path.join(gameDir, 'mods'), { recursive: true, force: true });
    fs.cpSync(path.join(P.instance(pid), 'mods'), path.join(gameDir, 'mods'), { recursive: true, filter: (f) => !/aurora-boost/i.test(path.basename(f)) });
    fs.copyFileSync(findJar(), path.join(gameDir, 'mods', 'aurora-boost-test.jar'));
    console.log('Mods:', fs.readdirSync(path.join(gameDir, 'mods')).join(', '));
  }
  if (process.env.AURORA_CONFIG) {
    fs.mkdirSync(path.join(gameDir, 'config'), { recursive: true });
    fs.writeFileSync(path.join(gameDir, 'config', 'aurora_boost.json'), process.env.AURORA_CONFIG);
  }
  fs.writeFileSync(path.join(gameDir, 'options.txt'), 'pauseOnLostFocus:false\nlang:' + (process.env.AURORA_LANG || 'de_de') + '\nguiScale:3\ntutorialStep:none\nonboardAccessibility:false\nsoundCategory_master:0.0\n');
  if (process.env.AURORA_SITE) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.site=' + process.env.AURORA_SITE);
  if (process.env.AURORA_STOREICONS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.storeicons=1');
  if (process.env.AURORA_V134) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.v134=1');
  if (process.env.AURORA_FEAT) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.feat=1');
  if (process.env.AURORA_DESIGNS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.designs=1');
  if (process.env.AURORA_AURA) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.aura=1');
  if (process.env.AURORA_DROP2) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.drop2=' + process.env.AURORA_DROP2);
  if (process.env.AURORA_COS2) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.cos2=1');
  if (process.env.AURORA_HOTLOAD) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.hotload=' + process.env.AURORA_HOTLOAD);
  if (process.env.AURORA_COS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.cos=1');
  let hub = null;
  if (process.env.AURORA_V132) {
    const data = fs.mkdtempSync(path.join(require('os').tmpdir(), 'aurora-v132-'));
    fs.writeFileSync(path.join(data, 'premium-codes.json'), JSON.stringify({ V132: { days: 7 } }));
    const hubDir = path.join(__dirname, '..', '..', 'hub');
    hub = spawn(process.execPath, ['server.js'], { cwd: hubDir, env: { ...process.env, ALLOW_OFFLINE: 'true', DATA_DIR: data, PORT: '8797', CLOUD_URL: '', CLOUD_KEY: '' }, stdio: 'ignore' });
    await new Promise((r) => setTimeout(r, 1500));
    const WebSocket = require(path.join(hubDir, 'node_modules', 'ws'));
    await new Promise((res, rej) => {
      const ws = new WebSocket('ws://127.0.0.1:8797');
      ws.on('error', rej);
      ws.on('open', () => { ws.send(JSON.stringify({ t: 'hello', name: 'Tester', kind: 'launcher' })); setTimeout(() => ws.send(JSON.stringify({ t: 'code.redeem', code: 'V132' })), 400); setTimeout(() => { ws.close(); res(); }, 1200); });
    });
    args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.v132=1', '-Daurora.hub=ws://127.0.0.1:8797');
  }
  args.push('--width', '1920', '--height', '1080');
  const child = spawn(exe, args, { cwd: gameDir });
  const on = (d) => { for (const l of d.toString().split(/\r?\n/)) if (/STYLETEST|aurora_boost|aurora\.boost|Exception|Failed|HUD-Element/.test(l)) console.log(l.slice(0, 240)); };
  child.stdout.on('data', on); child.stderr.on('data', on);
  const t = setTimeout(() => { console.log('TIMEOUT'); child.kill(); }, 12 * 60000);
  await new Promise((r) => child.on('exit', r));
  clearTimeout(t);
  hub?.kill();
  console.log(path.join(gameDir, 'screenshots'));
})().catch((e) => console.error(e));
