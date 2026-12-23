const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { prepare, findJar } = require('./test-instance');
const P = require('../../src/core/paths');
(async () => {
  const [pid = 'standard-4103', world = 'New World'] = process.argv.slice(2);
  const dcJvm = [];
  if (process.env.AURORA_DISCORD) {
    const http = require('http');
    const icon = fs.readFileSync(path.join(__dirname, '..', 'src', 'main', 'resources', 'assets', 'aurora_boost', 'icon.png'));
    let tick = 0;
    const srv = http.createServer((req, res) => {
      if (req.url.startsWith('/avatar')) { res.writeHead(200, { 'Content-Type': 'image/png' }); return res.end(icon); }
      if (req.headers['x-aurora-key'] !== 'dc-test') { res.writeHead(403); return res.end(); }
      if (req.url !== '/discord') { res.writeHead(404); return res.end(); }
      tick++;
      const port = srv.address().port;
      const av = 'http://127.0.0.1:' + port + '/avatar';
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ enabled: true, connected: true, channel: 'Minecraft-Runde', members: [
        { id: '1', name: 'ItzPhenix', avatar: av, mute: false, deaf: false, speaking: true },
        { id: '2', name: 'Crafti_08', avatar: '', mute: false, deaf: false, speaking: tick % 4 < 2 },
        { id: '3', name: 'Nachtfalke', avatar: av, mute: true, deaf: false, speaking: false },
        { id: '4', name: 'Leo', avatar: '', mute: false, deaf: true, speaking: false },
      ] }));
    });
    await new Promise((r) => srv.listen(0, '127.0.0.1', r));
    srv.unref();
    dcJvm.push('-Daurora.authport=' + srv.address().port, '-Daurora.authkey=dc-test');
  }
  const { exe, args, gameDir } = await prepare({ withSodium: process.argv.includes('--sodium'), jvm: dcJvm.concat(['-Daurora.boost.styletest=' + world]).concat(process.env.AURORA_WORLDS ? ['-Daurora.boost.styletest.worlds=' + process.env.AURORA_WORLDS] : []).concat(process.env.AURORA_PRESET ? ['-Daurora.preset=' + process.env.AURORA_PRESET] : []) });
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
  if (process.env.AURORA_ESSENTIAL) {
    fs.rmSync(path.join(gameDir, 'essential'), { recursive: true, force: true });
    fs.cpSync(path.join(P.instance(pid), 'essential'), path.join(gameDir, 'essential'), { recursive: true, filter: (f) => !/screenshot|cosmetic-cache/i.test(path.basename(f)) });
    args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.ess=1');
  }
  if (process.env.AURORA_CONFIG) {
    fs.mkdirSync(path.join(gameDir, 'config'), { recursive: true });
    fs.writeFileSync(path.join(gameDir, 'config', 'aurora_boost.json'), process.env.AURORA_CONFIG);
  }
  if (process.env.AURORA_SHADER) { fs.mkdirSync(path.join(gameDir, 'config'), { recursive: true }); fs.writeFileSync(path.join(gameDir, 'config', 'iris.properties'), ['enableShaders=true', 'shaderPack=' + process.env.AURORA_SHADER, ''].join(String.fromCharCode(10))); }
  fs.writeFileSync(path.join(gameDir, 'options.txt'), 'pauseOnLostFocus:false\nlang:' + (process.env.AURORA_LANG || 'de_de') + '\nguiScale:' + (process.env.AURORA_GUI || '3') + '\ntutorialStep:none\nonboardAccessibility:false\nsoundCategory_master:0.0\n');
  if (process.env.AURORA_SITE) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.site=' + process.env.AURORA_SITE);
  if (process.env.AURORA_SITE_POS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.site.pos=' + process.env.AURORA_SITE_POS);
  if (process.env.AURORA_SITE_CMD) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.site.cmd=' + process.env.AURORA_SITE_CMD);
  if (process.env.AURORA_SITE_TIME) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.site.time=' + process.env.AURORA_SITE_TIME);
  if (process.env.AURORA_STOREICONS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.storeicons=1');
  if (process.env.AURORA_V134) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.v134=1');
  if (process.env.AURORA_LIQUID) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.liquid=1');
  if (process.env.AURORA_MINIMAP) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.minimap=' + process.env.AURORA_MINIMAP);
  if (process.env.AURORA_FEAT) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.feat=1');
  if (process.env.AURORA_DESIGNS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.designs=1');
  if (process.env.AURORA_AURA) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.aura=1');
  if (process.env.AURORA_DROP15) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.drop15=1');
  if (process.env.AURORA_DROP2) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.drop2=' + process.env.AURORA_DROP2);
  if (process.env.AURORA_COS2) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.cos2=1');
  if (process.env.AURORA_HOTLOAD) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.hotload=' + process.env.AURORA_HOTLOAD);
  if (process.env.AURORA_SEM) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.sem=1');
  if (process.env.AURORA_SKY) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.sky=1');
  if (process.env.AURORA_MENUS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.menus=1');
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
  if (process.env.AURORA_FPS) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.fps=' + process.env.AURORA_FPS);
  if (process.env.AURORA_JVM) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, ...process.env.AURORA_JVM.split(' ').filter(Boolean));
  if (process.env.AURORA_SCENERY) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.scenery=' + process.env.AURORA_SCENERY);
  if (process.env.AURORA_SCENES) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.scenes=' + process.env.AURORA_SCENES);
  if (process.env.AURORA_BIOMES) args.splice(args.indexOf('-Daurora.boost.styletest=' + world), 0, '-Daurora.boost.styletest.biomes=' + process.env.AURORA_BIOMES);
  const res = (process.env.AURORA_RES || '1920x1080').split('x');
  args.push('--width', res[0], '--height', res[1]);
  const child = spawn(exe, args, { cwd: gameDir });
  const on = (d) => { for (const l of d.toString().split(/\r?\n/)) if (/STYLETEST|aurora_boost|aurora\.boost|Exception|Failed|HUD-Element/.test(l)) console.log(l.slice(0, 240)); };
  child.stdout.on('data', on); child.stderr.on('data', on);
  const t = setTimeout(() => { console.log('TIMEOUT'); child.kill(); }, 12 * 60000);
  await new Promise((r) => child.on('exit', r));
  clearTimeout(t);
  hub?.kill();
  console.log(path.join(gameDir, 'screenshots'));
})().catch((e) => console.error(e));
