const fs = require('fs');
const path = require('path');
const readline = require('readline');
const { spawn } = require('child_process');
const { prepare } = require('./test-instance');

const withSodium = process.argv.includes('--sodium');
const TAG = withSodium ? '-sodium' : '';
const OUT = path.join(__dirname, '..', 'test-logs');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const VK = { RSHIFT: [0xa1, 0x36], ESC: [0x1b, 0x01] };

function startInput() {
  const ps = spawn('powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', path.join(__dirname, 'win-input.ps1')], { stdio: ['pipe', 'pipe', 'inherit'] });
  const rl = readline.createInterface({ input: ps.stdout });
  const waiting = [];
  let ready;
  const readyP = new Promise((r) => { ready = r; });
  rl.on('line', (l) => {
    if (l.trim() === 'READY') return ready();
    const w = waiting.shift();
    if (w) w(l.trim());
  });
  const send = (line) => new Promise((resolve, reject) => {
    waiting.push((res) => (res.startsWith('OK') ? resolve(res.slice(2).trim()) : reject(new Error(line + ': ' + res))));
    ps.stdin.write(line + '\n');
  });
  return { ps, send, ready: readyP };
}

(async () => {
  if (process.platform !== 'win32') throw new Error('Der Klicktest nutzt Windows-SendInput und läuft nur unter Windows');
  const { exe, args, gameDir } = await prepare({ withSodium, jvm: ['-Daurora.boost.clicktest=true'] });
  const stateFile = path.join(gameDir, 'clicktest-state.json');
  const cmdFile = path.join(gameDir, 'clicktest-cmd.txt');
  for (const f of [stateFile, cmdFile]) fs.rmSync(f, { force: true });

  fs.mkdirSync(OUT, { recursive: true });
  const logFile = path.join(OUT, `clicktest${TAG}.log`);
  const out = fs.createWriteStream(logFile);
  let logText = '';
  const child = spawn(exe, args, { cwd: gameDir, windowsHide: false });
  console.log('Minecraft gestartet, PID', child.pid);
  const onData = (d) => {
    out.write(d);
    logText += d.toString();
    for (const l of d.toString().split(/\r?\n/)) if (/CLICKTEST|Exception|ERROR|FATAL|Preset angewendet/.test(l)) console.log('  [mc]', l.slice(0, 200));
  };
  child.stdout.on('data', onData);
  child.stderr.on('data', onData);
  let exited = false;
  const exitP = new Promise((r) => child.on('exit', (code) => { exited = true; r(code); }));

  const input = startInput();
  await input.ready;
  const send = input.send;

  const readState = () => { try { return JSON.parse(fs.readFileSync(stateFile, 'utf8')); } catch { return null; } };
  let pendingConfirm = null;
  async function waitFor(pred, what, timeout = 8000, onIdle = null) {
    const end = Date.now() + timeout;
    let s;
    while (Date.now() < end) {
      if (exited) throw new Error('Minecraft beendet während: ' + what);
      s = readState();
      try { if (s && pred(s)) return s; } catch {  }
      if (onIdle) await onIdle();
      await sleep(80);
    }
    throw new Error('Zeitüberschreitung: ' + what);
  }
  let cmdId = 0;
  async function cmd(c, arg = '') {
    const id = String(++cmdId);
    fs.appendFileSync(cmdFile, `${id} ${c} ${arg}\n`);
    return waitFor((s) => s.lastCmd === id, 'Befehl ' + c);
  }
  async function settle(ms = 250) {
    await sleep(ms);
    const t = readState().tick;
    return waitFor((s) => s.tick >= t + 2, 'Tick');
  }
  const shots = [];
  async function shot(name) {
    await cmd('shot', name);
    await sleep(400);
    shots.push(`aurora_click_${name}.png`);
  }

  let rect;
  async function refreshRect() { rect = (await send('rect')).split(' ').map(Number); }
  function px(s, gx, gy) {
    return [Math.round(rect[0] + gx * rect[2] / s.window.guiW), Math.round(rect[1] + gy * rect[3] / s.window.guiH)];
  }
  async function moveGui(gx, gy) {
    const s = readState();
    const [x, y] = px(s, gx, gy);
    await send(`move ${x} ${y}`);
    return waitFor((st) => Math.abs(st.mouseX * st.window.guiW / st.window.w - gx) < 1.5 && Math.abs(st.mouseY * st.window.guiH / st.window.h - gy) < 1.5,
      `Mausposition ${gx.toFixed(1)},${gy.toFixed(1)} kommt an`, 4000);
  }
  async function clickGui(gx, gy, button = 'left') {
    await moveGui(gx, gy);
    await sleep(60);
    await send(button === 'left' ? 'down' : 'rdown');
    await sleep(70);
    await send(button === 'left' ? 'up' : 'rup');
    return settle();
  }
  async function dragGui(from, to, steps = 12) {
    await moveGui(from[0], from[1]);
    await sleep(60);
    await send('down');
    await sleep(80);
    for (let i = 1; i <= steps; i++) {
      const s = readState();
      const [x, y] = px(s, from[0] + (to[0] - from[0]) * i / steps, from[1] + (to[1] - from[1]) * i / steps);
      await send(`move ${x} ${y}`);
      await sleep(35);
    }
    await sleep(150);
    const during = await settle(100);
    await send('up');
    const after = await settle();
    return { during, after };
  }
  async function key(k) {
    await send(`key ${VK[k][0]} ${VK[k][1]}`);
    return settle(300);
  }
  async function focus() {
    for (let i = 0; i < 5; i++) {
      if ((await send('focus')) === '1') return true;
      await sleep(300);
    }
    return false;
  }

  const W = (s, id) => {
    const w = s.aurora.widgets.find((x) => x.id === id);
    if (!w) throw new Error('Widget nicht gefunden: ' + id);
    return w;
  };
  const center = (r) => [r[0] + r[2] / 2, r[1] + r[3] / 2];
  const visible = (s, w) => w.rect[1] >= s.aurora.contentTop && w.rect[1] + w.rect[3] <= s.aurora.contentBottom;
  async function scrollTo(id) {
    let s = readState();
    for (let i = 0; i < 40 && !visible(s, W(s, id)); i++) {
      const w = W(s, id);
      const c = [s.aurora.widgets[0].rect[0] + 4, (s.aurora.contentTop + s.aurora.contentBottom) / 2];
      await moveGui(c[0], c[1]);
      await send(`wheel ${w.rect[1] < s.aurora.contentTop ? 1 : -1}`);
      s = await settle(120);
    }
    return s;
  }
  async function openTab(t) {
    let s = readState();
    if (s.aurora.tab === t) return s;
    await clickGui(...center(s.aurora.tabs[t]));
    return waitFor((st) => st.aurora && st.aurora.tab === t, 'Tab ' + t);
  }

  const results = [];
  async function check(name, fn) {
    try {
      const detail = await fn();
      results.push([name, true, detail || '']);
      console.log('  ✔', name, detail ? '– ' + detail : '');
    } catch (e) {
      results.push([name, false, e.message]);
      console.log('  ✘', name, '–', e.message);
      await cmd('log', 'FEHLGESCHLAGEN ' + name).catch(() => {});
    }
  }
  const expect = (cond, msg) => { if (!cond) throw new Error(msg); };

  try {
    await waitFor((s) => s.screen === 'TitleScreen', 'Hauptmenü', 180000);
    await sleep(3000);
    const hwnd = await send('window ' + child.pid);
    expect(hwnd !== '0', 'kein Fenster für PID ' + child.pid);
    await check('Fenster im Vordergrund', async () => { expect(await focus(), 'SetForegroundWindow fehlgeschlagen'); });
    await refreshRect();
    const s0 = readState();
    console.log('Fenster', rect.join(','), '| MC', JSON.stringify(s0.window));

    await check('Hauptmenü: Rechts-Shift öffnet das Aurora-Menü', async () => {
      await key('RSHIFT');
      await waitFor((s) => s.screen === 'AuroraScreen', 'AuroraScreen offen');
    });
    await openTab('PERFORMANCE').catch(() => {});
    await shot('01_menu_open');

    await check('Tab-Wechsel per Klick (HUD, dann Leistung)', async () => {
      await openTab('HUD');
      await openTab('PERFORMANCE');
    });

    await check('Schalter klicken (autoboost.simulation) ändert Wert und Config', async () => {
      let s = await scrollTo('autoboost.simulation');
      const w = W(s, 'autoboost.simulation');
      const before = s.config.autoBoostSimulation;
      s = await clickGui(...center(w.rect));
      expect(s.config.autoBoostSimulation === !before, `autoBoostSimulation ${before} -> ${s.config.autoBoostSimulation}`);
      expect(W(s, 'autoboost.simulation').value === String(!before), 'Widget-Wert unverändert');
      return `${before} -> ${s.config.autoBoostSimulation}`;
    });

    await check('Schalter zweimal klicken (autoboost) schaltet hin und zurück', async () => {
      let s = await scrollTo('autoboost');
      const before = s.config.autoBoost;
      s = await clickGui(...center(W(s, 'autoboost').rect));
      expect(s.config.autoBoost === !before, 'erster Klick ohne Wirkung');
      await sleep(300);
      s = await clickGui(...center(W(s, 'autoboost').rect));
      expect(s.config.autoBoost === before, 'zweiter Klick ohne Wirkung');
    });

    await check('Slider klicken setzt Wert (autoboost.target ≈ 25 %)', async () => {
      let s = await scrollTo('autoboost.target');
      const r = W(s, 'autoboost.target').rect;
      const x = r[0] + 6 + (r[2] - 12) * 0.25;
      s = await clickGui(x, r[1] + r[3] - 6);
      const v = s.config.autoBoostTargetFps;
      expect(Math.abs(v - (30 + 0.25 * 210)) <= 6, 'Wert ' + v);
      return 'Wert ' + v;
    });

    await check('Slider ziehen über den Rand hinaus und außerhalb loslassen (→ 240)', async () => {
      let s = readState();
      const r = W(s, 'autoboost.target').rect;
      const from = [r[0] + 6 + (r[2] - 12) * 0.25, r[1] + r[3] - 6];
      const { during, after } = await dragGui(from, [r[0] + r[2] + 40, r[1] + r[3] + 30]);
      expect(during.config.autoBoostTargetFps === 240, 'während Ziehen ' + during.config.autoBoostTargetFps);
      expect(after.config.autoBoostTargetFps === 240, 'nach Loslassen ' + after.config.autoBoostTargetFps);
      await moveGui(r[0] + 10, r[1] + r[3] - 6);
      s = await settle();
      expect(s.config.autoBoostTargetFps === 240, 'Wert änderte sich nach Loslassen: ' + s.config.autoBoostTargetFps);
      return 'während ' + during.config.autoBoostTargetFps + ', danach ' + s.config.autoBoostTargetFps;
    });

    await check('Tooltip beim Überfahren (Preset-Knopf)', async () => {
      let s = await scrollTo('preset.BALANCED');
      await moveGui(...center(W(s, 'preset.BALANCED').rect));
      s = await waitFor((st) => st.aurora.tooltip && st.aurora.tooltip.length > 0, 'Tooltip');
      return JSON.stringify(s.aurora.tooltip.slice(0, 50));
    });
    await shot('02_tooltip');

    await check('Preset-Knopf klicken (Max FPS)', async () => {
      const s = readState();
      const n = (logText.match(/Preset angewendet: MAX_FPS/g) || []).length;
      await clickGui(...center(W(s, 'preset.MAX_FPS').rect));
      await waitFor(() => (logText.match(/Preset angewendet: MAX_FPS/g) || []).length > n, 'Log "Preset angewendet: MAX_FPS"');
    });

    await check('Cycle-Knopf: Linksklick vor, Rechtsklick zurück (Wolken)', async () => {
      let s = await scrollTo('clouds');
      const before = s.options.clouds;
      s = await clickGui(...center(W(s, 'clouds').rect));
      const next = s.options.clouds;
      expect(next !== before, 'Linksklick ohne Wirkung (' + before + ')');
      await sleep(300);
      s = await clickGui(...center(W(s, 'clouds').rect), 'right');
      expect(s.options.clouds === before, `Rechtsklick: ${next} -> ${s.options.clouds}, erwartet ${before}`);
      return `${before} -> ${next} -> ${s.options.clouds}`;
    });

    await check('Mausrad scrollt den Inhalt', async () => {
      let s = readState();
      const top = s.aurora.scroll;
      const c = [s.aurora.widgets[0].rect[0] + 4, (s.aurora.contentTop + s.aurora.contentBottom) / 2];
      await moveGui(...c);
      await send('wheel -3');
      s = await settle();
      expect(s.aurora.scroll > top, `scroll ${top} -> ${s.aurora.scroll}`);
      return `scroll ${top} -> ${s.aurora.scroll}`;
    });

    await check('Schalter nach Scrollen (Schatten, ganz unten)', async () => {
      let s = await scrollTo('shadows');
      expect(s.aurora.scroll > 0, 'nicht gescrollt');
      const before = s.options.entityShadows;
      s = await clickGui(...center(W(s, 'shadows').rect));
      expect(s.options.entityShadows === !before, 'Wert unverändert');
      return `scroll=${s.aurora.scroll}, ${before} -> ${s.options.entityShadows}`;
    });
    await shot('03_performance_scrolled');

    let edited, editedOrig;
    await check('HUD-Tab: Knopf "HUD bearbeiten" öffnet den Editor', async () => {
      await openTab('HUD');
      const s = await scrollTo('hud.edit');
      await clickGui(...center(W(s, 'hud.edit').rect));
      await waitFor((st) => st.screen === 'HudEditScreen', 'HudEditScreen');
    });
    await shot('04_hud_editor');

    await check('HUD-Editor: Element ziehen verschiebt es und speichert die Position', async () => {
      let s = readState();
      const el = s.hudEdit.elements.find((e) => e.shown && e.rect);
      expect(el, 'kein sichtbares HUD-Element');
      edited = el.id;
      editedOrig = { cx: el.cx, cy: el.cy, anchor: el.anchor };
      const from = center(el.rect);
      const to = [Math.min(s.window.guiW - 40, from[0] + 90), Math.min(s.window.guiH - 30, from[1] + 60)];
      const { after } = await dragGui(from, to, 15);
      const moved = after.hudEdit.elements.find((e) => e.id === el.id);
      const dx = moved.rect[0] - el.rect[0], dy = moved.rect[1] - el.rect[1];
      expect(Math.abs(dx - (to[0] - from[0])) <= 2 && Math.abs(dy - (to[1] - from[1])) <= 2, `verschoben um ${dx},${dy}, erwartet ${to[0] - from[0]},${to[1] - from[1]}`);
      expect(after.config.hudElements[el.id].x === moved.cx, 'Config nicht aktualisiert');
      return `${el.id}: ${el.rect.slice(0, 2)} -> ${moved.rect.slice(0, 2)} (Anker ${moved.anchor})`;
    });
    await shot('05_hud_dragged');

    let hidden;
    await check('HUD-Editor: Rechtsklick blendet ein Element aus, Linksklick nicht', async () => {
      let s = readState();
      const el = s.hudEdit.elements.find((e) => e.shown && e.rect && e.id !== edited) || s.hudEdit.elements.find((e) => e.shown && e.rect);
      hidden = el.id;
      await clickGui(...center(el.rect), 'right');
      s = await waitFor((st) => st.hudEdit.elements.find((e) => e.id === el.id).enabled === false, 'Element ausgeblendet');
      return el.id;
    });

    await check('HUD-Editor: "Zurücksetzen" stellt Positionen wieder her', async () => {
      let s = readState();
      s = await clickGui(...center(s.hudEdit.reset));
      const e = s.hudEdit.elements.find((x) => x.id === edited);
      expect(e.cx === editedOrig.cx && e.cy === editedOrig.cy && e.anchor === editedOrig.anchor, `${e.anchor} ${e.cx},${e.cy} statt ${editedOrig.anchor} ${editedOrig.cx},${editedOrig.cy}`);
      return `${edited}: ${e.anchor} ${e.cx},${e.cy}`;
    });

    await check('HUD-Editor: "Fertig" kehrt ins Aurora-Menü zurück', async () => {
      const s = readState();
      await clickGui(...center(s.hudEdit.done));
      await waitFor((st) => st.screen === 'AuroraScreen' && st.aurora.tab === 'HUD', 'zurück im HUD-Tab');
    });

    await check('HUD-Tab: Element-Schalter blendet das ausgeblendete Element wieder ein', async () => {
      const id = 'hud.element.' + hidden;
      let s = await scrollTo(id);
      s = await clickGui(...center(W(s, id).rect));
      expect(s.config.hudElements[hidden].enabled === true, 'noch aus');
      return hidden;
    });

    await check('HUD-Tab: Slider ziehen (HUD-Skalierung)', async () => {
      let s = await scrollTo('hud.scale');
      const r = W(s, 'hud.scale').rect;
      const { after } = await dragGui([r[0] + 6 + (r[2] - 12) * (50 / 150), r[1] + r[3] - 6], [r[0] + 6 + (r[2] - 12) * (100 / 150), r[1] + r[3] - 6]);
      expect(Math.abs(after.config.hudScale - 1.5) < 0.051, 'hudScale ' + after.config.hudScale);
      return 'hudScale ' + after.config.hudScale;
    });

    await check('Komfort-Tab: Schalter (Chat-Zeitstempel)', async () => {
      await openTab('COMFORT');
      let s = await scrollTo('timestamps');
      const before = s.config.chatTimestamps;
      s = await clickGui(...center(W(s, 'timestamps').rect));
      expect(s.config.chatTimestamps === !before, 'unverändert');
    });
    await shot('06_comfort');

    await check('Info-Tab: Knopf "HUD bearbeiten", Esc kehrt ins Menü zurück', async () => {
      await openTab('ABOUT');
      const s = await scrollTo('about.hud.edit');
      await clickGui(...center(W(s, 'about.hud.edit').rect));
      await waitFor((st) => st.screen === 'HudEditScreen', 'HudEditScreen');
      await key('ESC');
      await waitFor((st) => st.screen === 'AuroraScreen', 'zurück im Menü');
    });

    await check('Esc schließt das Menü und speichert die Config', async () => {
      await openTab('PERFORMANCE');
      await key('ESC');
      const s = await waitFor((st) => st.screen === 'TitleScreen', 'Hauptmenü');
      const file = JSON.parse(fs.readFileSync(path.join(gameDir, 'config', 'aurora_boost.json'), 'utf8'));
      expect(file.autoBoostSimulation === s.config.autoBoostSimulation && file.autoBoostTargetFps === 240, 'Datei: ' + JSON.stringify({ sim: file.autoBoostSimulation, fps: file.autoBoostTargetFps }));
      return `aurora_boost.json: autoBoostSimulation=${file.autoBoostSimulation}, autoBoostTargetFps=${file.autoBoostTargetFps}`;
    });

    await check('Rechts-Shift öffnet und schließt das Menü', async () => {
      await key('RSHIFT');
      await waitFor((st) => st.screen === 'AuroraScreen', 'geöffnet');
      await sleep(300);
      await key('RSHIFT');
      await waitFor((st) => st.screen === 'TitleScreen', 'geschlossen');
    });

    await check('Testwelt betreten', async () => {
      await cmd('world');
      let lastConfirm = 0;
      await waitFor((st) => {
        if (st.screen === 'ConfirmScreen' && st.buttons && st.buttons.length && Date.now() - lastConfirm > 1500) {
          lastConfirm = Date.now();
          pendingConfirm = st.buttons.find((b) => /proceed|fortfahren|weiter|yes|^ja$/i.test(b.text)) || st.buttons[0];
          console.log('  Bestätige Dialog "' + st.title + '" mit "' + pendingConfirm.text + '"');
        }
        return st.level && st.player && st.screen == null;
      }, 'in der Welt', 180000, async () => {
        if (pendingConfirm) { const b = pendingConfirm; pendingConfirm = null; await clickGui(...center(b.rect)); }
      });
      await sleep(3000);
    });
    await focus();
    await refreshRect();

    await check('Welt: Klick fängt die Maus', async () => {
      let s = readState();
      if (s.screen != null) { await key('ESC'); s = await settle(); }
      if (!s.mouseGrabbed) {
        await clickGui(s.window.guiW / 2, s.window.guiH / 2);
        s = await waitFor((st) => st.mouseGrabbed && st.screen == null, 'Maus gefangen');
      }
      const c = (await send('cursor')).split(' ');
      return `mouseGrabbed=${s.mouseGrabbed}, Zeiger sichtbar=${c[2]}`;
    });
    await shot('07_world');

    await check('Welt: Rechts-Shift öffnet das Menü, gibt die Maus frei, Zeiger sichtbar', async () => {
      await key('RSHIFT');
      const s = await waitFor((st) => st.screen === 'AuroraScreen' && !st.mouseGrabbed, 'Menü offen, Maus frei');
      await sleep(300);
      const c = (await send('cursor')).split(' ');
      expect(c[2] === '1', 'Windows meldet den Zeiger als unsichtbar');
      return `mouseGrabbed=${s.mouseGrabbed}, Zeiger sichtbar=${c[2]}`;
    });

    await check('Welt: Schalter klicken (HUD 1%-Low)', async () => {
      await openTab('HUD');
      let s = await scrollTo('hud.lowfps');
      const before = s.config.hudShowLowFps;
      s = await clickGui(...center(W(s, 'hud.lowfps').rect));
      expect(s.config.hudShowLowFps === !before, 'unverändert');
      return `${before} -> ${s.config.hudShowLowFps}`;
    });

    await check('Welt: Slider ziehen (HUD-Deckkraft → 0 %)', async () => {
      let s = await scrollTo('hud.opacity');
      const r = W(s, 'hud.opacity').rect;
      const { after } = await dragGui(center(r), [r[0] - 50, r[1] + r[3] / 2]);
      expect(after.config.hudBackgroundOpacity === 0, 'Wert ' + after.config.hudBackgroundOpacity);
      return 'Wert ' + after.config.hudBackgroundOpacity;
    });
    await shot('08_world_menu');

    await check('Welt: Esc schließt das Menü und fängt die Maus wieder', async () => {
      await key('ESC');
      await waitFor((st) => st.screen == null, 'Menü zu');
      let s = await settle(300);
      if (!s.mouseGrabbed) {
        await clickGui(s.window.guiW / 2, s.window.guiH / 2);
        s = await waitFor((st) => st.mouseGrabbed, 'Maus gefangen');
      }
      return 'mouseGrabbed=' + s.mouseGrabbed;
    });

    await check('Welt: Rechts-Shift öffnet und schließt das Menü', async () => {
      await key('RSHIFT');
      await waitFor((st) => st.screen === 'AuroraScreen', 'geöffnet');
      await sleep(300);
      await key('RSHIFT');
      await waitFor((st) => st.screen == null, 'geschlossen');
    });
  } catch (e) {
    results.push(['Testablauf', false, e.message]);
    console.log('  ✘ Testablauf abgebrochen –', e.message);
  }

  if (!exited) {
    try { await cmd('quit'); } catch {  }
    const t = setTimeout(() => { if (!exited) { console.log('Minecraft reagiert nicht – beende PID', child.pid); child.kill(); } }, 30000);
    await exitP;
    clearTimeout(t);
  }
  await send('quit').catch(() => {});
  input.ps.kill();
  out.end();

  const latest = path.join(gameDir, 'logs', 'latest.log');
  const log = fs.existsSync(latest) ? fs.readFileSync(latest, 'utf8') : logText;
  fs.writeFileSync(path.join(OUT, `clicktest-latest${TAG}.log`), log);
  const crash = fs.existsSync(path.join(gameDir, 'crash-reports')) && fs.readdirSync(path.join(gameDir, 'crash-reports')).length > 0;
  results.push(['kein Absturz', !crash, '']);
  results.push(['keine Fehler aus Aurora-Code', !/(\tat .*net\.aurora\.boost|CLICKTEST Fehler)/.test(log), '']);

  const shotDir = path.join(gameDir, 'screenshots');
  const copied = [];
  for (const f of shots) {
    const src = path.join(shotDir, f);
    if (fs.existsSync(src)) { const dst = path.join(OUT, (withSodium ? 'sodium_' : '') + f); fs.copyFileSync(src, dst); copied.push(dst); }
  }

  console.log('\n===== Klicktest' + (withSodium ? ' (mit Sodium)' : '') + ' =====');
  let ok = true;
  for (const [name, pass, detail] of results) { console.log(pass ? '  ✔' : '  ✘', name, detail ? '– ' + detail : ''); ok = ok && pass; }
  console.log('Screenshots:\n  ' + copied.join('\n  '));
  console.log('Log:', path.join(OUT, `clicktest-latest${TAG}.log`));
  console.log(ok ? 'CLICKTEST-OK' : 'CLICKTEST-FAIL');
  process.exit(ok ? 0 : 1);
})().catch((e) => { console.error('FEHLER', e); process.exit(1); });
