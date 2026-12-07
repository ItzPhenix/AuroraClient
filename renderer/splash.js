
function auroraCinemaSound(ac, out, T = 0) {
  const now = ac.currentTime + T;
  const sr = ac.sampleRate;

  const master = ac.createGain(); master.gain.value = 0.72;
  const shelf = ac.createBiquadFilter(); shelf.type = 'lowshelf'; shelf.frequency.value = 95; shelf.gain.value = 5;
  const comp = ac.createDynamicsCompressor(); comp.threshold.value = -18; comp.knee.value = 10; comp.ratio.value = 4; comp.attack.value = 0.004; comp.release.value = 0.35;
  const lim = ac.createDynamicsCompressor(); lim.threshold.value = -3; lim.knee.value = 0; lim.ratio.value = 20; lim.attack.value = 0.001; lim.release.value = 0.12;
  master.connect(shelf).connect(comp).connect(lim).connect(out);

  const irLen = Math.floor(sr * 3.4);
  const ir = ac.createBuffer(2, irLen, sr);
  for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); for (let i = 0; i < irLen; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / irLen, 2.4); }
  const verb = ac.createConvolver(); verb.buffer = ir;
  const verbOut = ac.createGain(); verbOut.gain.value = 0.45;
  verb.connect(verbOut).connect(master);

  const pp = ac.createGain(); pp.gain.value = 1;
  const split = ac.createChannelSplitter(2); const merge = ac.createChannelMerger(2);
  const dL = ac.createDelay(1); dL.delayTime.value = 0.19; const dR = ac.createDelay(1); dR.delayTime.value = 0.285;
  const fbL = ac.createGain(); fbL.gain.value = 0.42; const fbR = ac.createGain(); fbR.gain.value = 0.42;
  const ppLp = ac.createBiquadFilter(); ppLp.type = 'lowpass'; ppLp.frequency.value = 5200;
  pp.connect(split); split.connect(dL, 0); split.connect(dR, 1);
  dL.connect(fbL).connect(dR); dR.connect(fbR).connect(dL);
  dL.connect(merge, 0, 0); dR.connect(merge, 0, 1);
  const ppOut = ac.createGain(); ppOut.gain.value = 0.5; merge.connect(ppLp).connect(ppOut).connect(master);

  const noise = ac.createBuffer(2, sr * 2, sr);
  for (let c = 0; c < 2; c++) { const d = noise.getChannelData(c); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1; }
  const noiseSrc = (t, dur) => { const n = ac.createBufferSource(); n.buffer = noise; n.loop = true; n.start(t); n.stop(t + dur); return n; };
  const env = (g, t, pts) => { g.gain.value = 0.0001; g.gain.setValueAtTime(0.0001, Math.max(0, t - 0.01)); for (const [dt, v, lin] of pts) (lin ? g.gain.linearRampToValueAtTime(v, t + dt) : g.gain.exponentialRampToValueAtTime(Math.max(v, 0.0001), t + dt)); };
  const route = (node, dry = 1, wet = 0.3, echo = 0) => {
    const d = ac.createGain(); d.gain.value = dry; node.connect(d).connect(master);
    if (wet) { const w = ac.createGain(); w.gain.value = wet; node.connect(w).connect(verb); }
    if (echo) { const e = ac.createGain(); e.gain.value = echo; node.connect(e).connect(pp); }
  };
  const shaper = (amt) => { const ws = ac.createWaveShaper(); const c = new Float32Array(2048); for (let i = 0; i < 2048; i++) { const x = i / 1024 - 1; c[i] = Math.tanh(x * amt) / Math.tanh(amt); } ws.curve = c; ws.oversample = '2x'; return ws; };
  const panned = (node, pan) => { const p = ac.createStereoPanner(); p.pan.value = pan; node.connect(p); return p; };
  const haas = (node, ms = 14) => {
    const sp = ac.createChannelSplitter(2); const mg = ac.createChannelMerger(2); const dl = ac.createDelay(0.05); dl.delayTime.value = ms / 1000;
    node.connect(sp); sp.connect(mg, 0, 0); sp.connect(dl, 1); dl.connect(mg, 0, 1); return mg;
  };

  const HIT = now + 0.82;

  { const n = noiseSrc(now, 0.85); const bp = ac.createBiquadFilter(); bp.type = 'bandpass'; bp.Q.value = 1.3;
    bp.frequency.setValueAtTime(250, now); bp.frequency.exponentialRampToValueAtTime(7500, HIT - 0.02);
    const g = ac.createGain(); env(g, now, [[0.7, 0.22, true], [0.8, 0.0001, true]]); n.connect(bp).connect(g); route(g, 1, 0.3); }

  {
    const chord = [27.5, 41.2, 55, 55, 82.41, 82.41, 110, 110, 138.59, 164.81, 164.81, 220, 277.18, 329.63];
    const bus = ac.createGain();
    const lp = ac.createBiquadFilter(); lp.type = 'lowpass'; lp.Q.value = 0.8;
    lp.frequency.setValueAtTime(220, now); lp.frequency.exponentialRampToValueAtTime(800, HIT); lp.frequency.exponentialRampToValueAtTime(2300, HIT + 1.0);
    lp.frequency.setValueAtTime(2300, now + 3.4); lp.frequency.exponentialRampToValueAtTime(900, now + 4.7);
    const sat = shaper(1.4);
    const vol = ac.createGain(); vol.gain.setValueAtTime(0.0001, now);
    vol.gain.exponentialRampToValueAtTime(0.16, HIT - 0.05); vol.gain.exponentialRampToValueAtTime(0.32, HIT + 0.15);
    vol.gain.exponentialRampToValueAtTime(1.0, HIT + 1.15);
    vol.gain.setValueAtTime(1.0, now + 2.18); vol.gain.linearRampToValueAtTime(0.42, now + 2.3); vol.gain.setValueAtTime(0.42, now + 2.85); vol.gain.linearRampToValueAtTime(0.95, now + 3.3); vol.gain.setValueAtTime(0.95, now + 3.45); vol.gain.exponentialRampToValueAtTime(0.0001, now + 4.8);
    bus.connect(lp).connect(sat).connect(vol);
    route(vol, 0.9, 0.55, 0.08);
    const N = 30;
    for (let i = 0; i < N; i++) {
      const target = chord[i % chord.length];
      const o = ac.createOscillator(); o.type = 'sawtooth';
      o.detune.value = (i % 2 ? 1 : -1) * (5 + Math.random() * 9);
      let f = 110 + Math.random() * 170;
      o.frequency.setValueAtTime(f, now);
      for (let k = 1; k <= 3; k++) { f = Math.max(90, Math.min(300, f * (0.8 + Math.random() * 0.4))); o.frequency.linearRampToValueAtTime(f, now + k * 0.25); }
      o.frequency.setValueAtTime(f, HIT);
      o.frequency.exponentialRampToValueAtTime(target, HIT + 0.9 + Math.random() * 0.25);
      const g = ac.createGain(); g.gain.value = target < 60 ? 0.04 : target < 150 ? 0.038 : 0.05;
      const pan = ac.createStereoPanner();
      const finalPan = target < 60 ? 0 : (i % 2 ? 1 : -1) * Math.min(1, 0.25 + Math.log2(target / 55) * 0.18);
      pan.pan.setValueAtTime(Math.random() * 2 - 1, now);
      const lfo = ac.createOscillator(); lfo.frequency.value = 0.25 + Math.random() * 1.2;
      const lg = ac.createGain(); lg.gain.setValueAtTime(0.9, now); lg.gain.linearRampToValueAtTime(target < 60 ? 0 : 0.22, HIT + 0.9);
      lfo.connect(lg).connect(pan.pan);
      pan.pan.linearRampToValueAtTime(finalPan, HIT + 1.0);
      o.connect(g).connect(pan).connect(bus);
      o.start(now); o.stop(now + 4.8); lfo.start(now); lfo.stop(now + 4.8);
    }
    for (const [f, amp] of [[27.5, 0.5], [55, 0.24]]) {
      const o = ac.createOscillator(); o.type = 'sine'; o.frequency.value = f;
      const g = ac.createGain(); g.gain.setValueAtTime(0.0001, now); g.gain.exponentialRampToValueAtTime(amp * 0.3, HIT);
      g.gain.exponentialRampToValueAtTime(amp, HIT + 1.1); g.gain.setValueAtTime(amp, now + 2.18); g.gain.linearRampToValueAtTime(amp * 0.4, now + 2.3); g.gain.setValueAtTime(amp * 0.4, now + 2.85); g.gain.linearRampToValueAtTime(amp, now + 3.3); g.gain.setValueAtTime(amp, now + 3.45); g.gain.exponentialRampToValueAtTime(0.0001, now + 4.7);
      o.connect(g); route(g, 1, 0.04); o.start(now); o.stop(now + 4.7);
    }
  }

  { const o = ac.createOscillator(); o.type = 'sine'; o.frequency.setValueAtTime(170, HIT); o.frequency.exponentialRampToValueAtTime(46, HIT + 0.11);
    const g = ac.createGain(); env(g, HIT, [[0.004, 1.15, true], [0.45, 0.0001]]); o.connect(g); route(g, 1, 0.05); o.start(HIT); o.stop(HIT + 0.5); }
  { const o = ac.createOscillator(); o.type = 'sine'; o.frequency.setValueAtTime(92, HIT); o.frequency.exponentialRampToValueAtTime(26, HIT + 2.2);
    const sh = shaper(1.8); const g = ac.createGain(); env(g, HIT, [[0.01, 0.95, true], [3.0, 0.0001]]); o.connect(sh).connect(g); route(g, 1, 0.08); o.start(HIT); o.stop(HIT + 3.1); }
  { const o = ac.createOscillator(); o.type = 'triangle'; o.frequency.setValueAtTime(55, HIT + 0.03); o.frequency.exponentialRampToValueAtTime(27.5, HIT + 2.6);
    const g = ac.createGain(); env(g, HIT + 0.03, [[0.05, 0.55, true], [2.8, 0.0001]]); o.connect(g); route(g, 1, 0.05); o.start(HIT); o.stop(HIT + 3); }
  { const n = noiseSrc(HIT, 0.5); const lp = ac.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 4800;
    const g = ac.createGain(); env(g, HIT, [[0.003, 0.9, true], [0.3, 0.0001]]); n.connect(lp).connect(g); route(g, 1, 0.65); }
  for (const [pan, f] of [[-0.7, 2150], [0.7, 2470]]) {
    const n = noiseSrc(HIT, 1.8); const bp = ac.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = f; bp.Q.value = 3.5;
    const g = ac.createGain(); env(g, HIT, [[0.01, 0.32, true], [1.6, 0.0001]]); n.connect(bp).connect(g); route(panned(g, pan), 0.6, 1.1, 0.35);
  }

  for (const [from, to, f0] of [[-1, 1, 5200], [1, -1, 3600]]) {
    const t = HIT + 0.03; const n = noiseSrc(t, 1.05); const bp = ac.createBiquadFilter(); bp.type = 'bandpass'; bp.Q.value = 2.2;
    bp.frequency.setValueAtTime(f0, t); bp.frequency.exponentialRampToValueAtTime(220, t + 1.0);
    const pan = ac.createStereoPanner(); pan.pan.setValueAtTime(from, t); pan.pan.linearRampToValueAtTime(to, t + 1.0);
    const g = ac.createGain(); env(g, t, [[0.12, 0.2, true], [1.0, 0.0001]]); n.connect(bp).connect(pan).connect(g); route(g, 1, 0.3);
  }

  { const t = now + 2.25; const D = 0.9;
    const n = noiseSrc(t, D + 0.2); const bp = ac.createBiquadFilter(); bp.type = 'bandpass'; bp.Q.value = 3.5;
    bp.frequency.setValueAtTime(700, t); bp.frequency.exponentialRampToValueAtTime(9500, t + 0.42); bp.frequency.exponentialRampToValueAtTime(2200, t + D);
    const pan = ac.createStereoPanner(); pan.pan.setValueAtTime(-1, t); pan.pan.linearRampToValueAtTime(1, t + D);
    const g = ac.createGain(); env(g, t, [[0.3, 0.8, true], [D, 0.0001]]); n.connect(bp).connect(g).connect(pan); route(pan, 1, 0.5, 0.3);
    { const m = noiseSrc(t + 0.12, 0.9); const hp = ac.createBiquadFilter(); hp.type = 'highpass'; hp.frequency.value = 5500;
      const mp = ac.createStereoPanner(); mp.pan.setValueAtTime(-0.8, t + 0.12); mp.pan.linearRampToValueAtTime(0.8, t + D);
      const mg = ac.createGain(); env(mg, t + 0.12, [[0.25, 0.32, true], [0.85, 0.0001]]); m.connect(hp).connect(mg).connect(mp); route(mp, 1, 0.6, 0.2); }
    const o = ac.createOscillator(); o.type = 'sine'; o.frequency.setValueAtTime(78, t); o.frequency.exponentialRampToValueAtTime(48, t + 0.7);
    const og = ac.createGain(); env(og, t, [[0.03, 0.45, true], [0.8, 0.0001]]); o.connect(og); route(og, 1, 0.1); o.start(t); o.stop(t + 0.9);
  }

  { const t = now + 3.5; const D = 0.95;
    for (const side of [-1, 1]) {
      const n = noiseSrc(t, D + 0.4); const bp = ac.createBiquadFilter(); bp.type = 'bandpass'; bp.Q.value = 1.2;
      bp.frequency.setValueAtTime(3200, t); bp.frequency.exponentialRampToValueAtTime(320, t + D + 0.3);
      const pan = ac.createStereoPanner(); pan.pan.setValueAtTime(0, t); pan.pan.linearRampToValueAtTime(side, t + D);
      const g = ac.createGain(); env(g, t, [[0.18, 0.26, true], [D + 0.35, 0.0001]]); n.connect(bp).connect(g).connect(pan); route(pan, 1, 0.45);
    }
    const o = ac.createOscillator(); o.type = 'sine'; o.frequency.setValueAtTime(58, t + 0.05); o.frequency.exponentialRampToValueAtTime(36, t + 1.4);
    const g = ac.createGain(); env(g, t + 0.05, [[0.09, 0.5, true], [1.6, 0.0001]]); o.connect(g); route(g, 1, 0.15); o.start(t); o.stop(t + 1.8);
  }

  return master;
}
window.auroraCinemaSound = auroraCinemaSound;

(() => {
  const sp = document.getElementById('splash');
  if (!sp) return;
  const body = document.body;
  const boot = () => { body.classList.add('boot'); setTimeout(() => body.classList.remove('boot'), 2200); };
  let off = false;
  try { off = localStorage.getItem('aurora-splash') === 'off'; } catch {  }
  if (/nosplash/.test(location.search) || off) { sp.remove(); return; }
  const ver = (/[?&]v=([^&]+)/.exec(location.search) || [])[1] || '';
  let seen = '';
  try { seen = localStorage.getItem('aurora-splash-seen') || ''; } catch {  }
  if (ver && seen === ver) {
    sp.classList.add('quick');
    setTimeout(() => sp.classList.add('qout'), 650);
    setTimeout(() => { sp.remove(); boot(); }, 900);
    return;
  }
  try { if (ver) localStorage.setItem('aurora-splash-seen', ver); } catch {  }

  let soundOn = true;
  try { soundOn = localStorage.getItem('aurora-splash-sound') !== 'off'; } catch {  }
  let audio = null; let master = null;
  if (soundOn) {
    try { audio = new AudioContext(); master = auroraCinemaSound(audio, audio.destination, 0.05); } catch { audio = null; }
  }

  const cv = document.getElementById('sp-cv');
  const ctx = cv.getContext('2d');
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  let W = 0; let H = 0;
  const resize = () => { W = innerWidth; H = innerHeight; cv.width = W * dpr; cv.height = H * dpr; ctx.setTransform(dpr, 0, 0, dpr, 0, 0); };
  resize();
  addEventListener('resize', resize);

  const css = getComputedStyle(document.documentElement);
  const hex = (v, d) => { const m = /#?([0-9a-f]{6})/i.exec(v || ''); return m ? [0, 2, 4].map((i) => parseInt(m[1].slice(i, i + 2), 16)) : d; };
  const A1 = hex(css.getPropertyValue('--a1'), [139, 92, 246]);
  const A2 = hex(css.getPropertyValue('--a2'), [34, 211, 238]);
  const rgba = (c, a) => `rgba(${c[0]},${c[1]},${c[2]},${a})`;
  const clamp = (x) => Math.max(0, Math.min(1, x));
  const outExpo = (x) => (x >= 1 ? 1 : 1 - Math.pow(2, -10 * x));
  const smooth = (x) => { x = clamp(x); return x * x * (3 - 2 * x); };

  const stars = Array.from({ length: 220 }, () => {
    const a = Math.random() * Math.PI * 2;
    return { a, d: Math.pow(Math.random(), 0.6), z: 0.25 + Math.random() * 0.75, tw: Math.random() * 6.28 };
  });
  const FLASH = 0.82;
  const TOTAL = 3.5;
  const t0 = performance.now();
  let raf = 0;

  const frame = (now) => {
    const t = (now - t0) / 1000;
    const cx = W / 2; const cy = H * 0.46;
    const R = Math.hypot(W, H) / 2;
    ctx.globalCompositeOperation = 'source-over';
    ctx.fillStyle = '#020309';
    ctx.fillRect(0, 0, W, H);

    ctx.globalCompositeOperation = 'lighter';
    const amb = smooth((t - FLASH) / 1.2) * 0.9;
    if (amb > 0) {
      const blobs = [
        [A1, cx + Math.cos(t * 0.35) * W * 0.28, cy - H * 0.22 + Math.sin(t * 0.5) * 40, R * 0.75, 0.30],
        [A2, cx + Math.cos(t * 0.27 + 2) * W * 0.3, cy + H * 0.05 + Math.sin(t * 0.4 + 1) * 50, R * 0.7, 0.26],
        [[52, 211, 153], cx + Math.cos(t * 0.22 + 4) * W * 0.25, cy - H * 0.35, R * 0.6, 0.16],
      ];
      for (const [c, x, y, r, a] of blobs) {
        const g = ctx.createRadialGradient(x, y, 0, x, y, r);
        g.addColorStop(0, rgba(c, a * amb)); g.addColorStop(1, rgba(c, 0));
        ctx.fillStyle = g; ctx.fillRect(0, 0, W, H);
      }
    }

    const warp = t < FLASH ? 0 : Math.max(0, 1 - (t - FLASH) / 0.75);
    const push = t < FLASH ? 0 : outExpo((t - FLASH) / 0.9);
    for (const s of stars) {
      const base = s.d * R * (0.35 + 0.65 * push) + t * 6 * s.z;
      const x = cx + Math.cos(s.a) * base;
      const y = cy + Math.sin(s.a) * base;
      const vis = t < FLASH ? smooth(t / FLASH) * 0.35 : 0.35 + 0.5 * (0.5 + 0.5 * Math.sin(t * 2.4 + s.tw));
      const col = rgba(s.z > 0.7 ? [255, 255, 255] : (s.a > 3 ? A2 : A1), vis * s.z);
      if (warp > 0.02) {
        const len = warp * 140 * s.z * (0.3 + s.d);
        ctx.strokeStyle = col; ctx.lineWidth = 1.2 * s.z;
        ctx.beginPath(); ctx.moveTo(x, y); ctx.lineTo(x - Math.cos(s.a) * len, y - Math.sin(s.a) * len); ctx.stroke();
      } else {
        ctx.fillStyle = col;
        ctx.fillRect(x, y, 1.6 * s.z, 1.6 * s.z);
      }
    }

    for (const [delay, wdt, alpha, c] of [[0, 2.5, 0.9, A2], [0.12, 1.2, 0.6, A1], [0.28, 1, 0.35, [255, 255, 255]]]) {
      const p = (t - FLASH - delay) / 1.1;
      if (p <= 0 || p >= 1) continue;
      const r = outExpo(p) * R * 1.1;
      ctx.strokeStyle = rgba(c, alpha * (1 - p));
      ctx.lineWidth = wdt * (1 + 3 * (1 - p));
      ctx.shadowColor = rgba(c, 0.9); ctx.shadowBlur = 24;
      ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.stroke();
      ctx.shadowBlur = 0;
    }

    const beam = smooth((t - FLASH) / 0.5) * (0.55 + 0.1 * Math.sin(t * 3));
    if (beam > 0) {
      const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, 260);
      g.addColorStop(0, rgba(A2, 0.35 * beam)); g.addColorStop(0.4, rgba(A1, 0.16 * beam)); g.addColorStop(1, rgba(A1, 0));
      ctx.fillStyle = g; ctx.fillRect(cx - 300, cy - 300, 600, 600);
    }
    if (t < TOTAL + 1.2) raf = requestAnimationFrame(frame);
  };
  raf = requestAnimationFrame(frame);

  let closed = false;
  const close = () => {
    if (closed) return;
    closed = true;
    sp.classList.add('out');
    setTimeout(boot, 250);
    if (audio && master && performance.now() - t0 < TOTAL * 1000 - 100) {
      const n = audio.currentTime; master.gain.cancelScheduledValues(n); master.gain.setValueAtTime(master.gain.value, n); master.gain.linearRampToValueAtTime(0, n + 0.35);
    }
    if (audio) setTimeout(() => audio.close().catch(() => {}), 4000);
    setTimeout(() => { cancelAnimationFrame(raf); removeEventListener('resize', resize); sp.remove(); }, 1100);
  };
  setTimeout(close, TOTAL * 1000);
  const skip = () => { if (performance.now() - t0 > 600) close(); };
  sp.addEventListener('click', skip);
  addEventListener('keydown', skip, { once: true });
})();
