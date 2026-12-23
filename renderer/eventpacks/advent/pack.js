(() => {
  const EP = window.EventPacks;
  const EVENT = 'advent2026';
  const COLORS = ['#ef4444', '#fbbf24', '#34d399', '#38bdf8', '#f472b6'];
  const SVGNS = 'http://www.w3.org/2000/svg';
  const reduce = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  let layer = null; let snow = null; let raf = 0; let onResize = null; let onVis = null; let wasClaimed = null;

  function bulbSvg(x, y, ang, col, delay, phase) {
    return `<g transform="translate(${x.toFixed(1)} ${y.toFixed(1)}) rotate(${ang.toFixed(1)})" class="evb b${phase}" style="--d:${delay}s">
      <rect x="-2.2" y="-1" width="4.4" height="5" rx="1" fill="#2b3a2f"/>
      <circle cy="12" r="12" fill="url(#evg${col})" class="evg"/>
      <path d="M0 3.5c-4.2 0-5.6 4.6-5.6 7.4 0 3.1 2.5 5.7 5.6 5.7s5.6-2.6 5.6-5.7c0-2.8-1.4-7.4-5.6-7.4z" fill="${COLORS[col]}"/>
      <path d="M-2.4 8.4c.2-1.6 1-2.4 2-2.8" stroke="#fff" stroke-opacity=".75" stroke-width="1.3" fill="none" stroke-linecap="round"/></g>`;
  }
  function buildLights() {
    const x0 = 96; const x1 = Math.max(x0 + 200, window.innerWidth - 142);
    const n = Math.max(2, Math.round((x1 - x0) / 175)); const w = (x1 - x0) / n; const sag = 15; const y0 = 3;
    let wire = `M${x0} ${y0}`; let bulbs = ''; let k = 0;
    for (let i = 0; i < n; i++) {
      if (i) bulbs += pendant(x0 + i * w, y0, i);
      const a = x0 + i * w; const b = a + w; const cx = (a + b) / 2; const cy = y0 + sag * 2;
      wire += ` Q${cx.toFixed(1)} ${cy} ${b.toFixed(1)} ${y0}`;
      const m = 4;
      for (let j = 0; j < m; j++) {
        const t = (j + 0.5) / m; const u = 1 - t;
        const x = u * u * a + 2 * u * t * cx + t * t * b; const y = u * u * y0 + 2 * u * t * cy + t * t * y0;
        const dx = 2 * u * (cx - a) + 2 * t * (b - cx); const dy = 2 * u * (cy - y0) + 2 * t * (y0 - cy);
        bulbs += bulbSvg(x, y, Math.atan2(dy, dx) * 57.3 * 0.55, k % COLORS.length, ((k * 0.37) % 2.2).toFixed(2), k % 3);
        k++;
      }
    }
    const defs = COLORS.map((c, i) => `<radialGradient id="evg${i}"><stop offset="0" stop-color="${c}" stop-opacity=".55"/><stop offset="1" stop-color="${c}" stop-opacity="0"/></radialGradient>`).join('');
    return `<svg class="ev-lights" width="${window.innerWidth}" height="62" viewBox="0 0 ${window.innerWidth} 62"><defs>${defs}</defs><path d="${wire}" fill="none" stroke="#1d2a22" stroke-width="2.4" stroke-linecap="round"/>${bulbs}</svg>`;
  }

  const PARTS = [
    ['caps', Tx('Schnee auf Karten'), 10], ['hat', Tx('Mütze am Logo'), 10], ['snowfall', Tx('Schneefall'), 20], ['lights', Tx('Lichterketten'), 30],
    ['candy', Tx('Zuckerstangen-Look'), 40], ['garland', Tx('Girlande'), 45], ['land', Tx('Winterlandschaft'), 55], ['tree', Tx('Weihnachtsbaum'), 65],
    ['sprigs', Tx('Tannen-Gestecke'), 75], ['pendants', Tx('Anhänger'), 85], ['sleigh', Tx('Schlitten'), 95],
  ];
  const FROM = { lights: '2026-12-24T00:00:00' };
  const ready = (id) => { if (!FROM[id]) return true; try { if (localStorage.getItem('aurora-ev-' + id) === 'on') return true; } catch {  } return Date.now() >= +new Date(FROM[id]); };
  let readyState = ''; let readyIv = 0;
  function checkReady() {
    const s = PARTS.filter(([id]) => ready(id)).map(([id]) => id).join(); if (s === readyState) return;
    const first = !readyState; readyState = s; if (first) return;
    document.querySelectorAll('[data-evdeko]').forEach((n) => n.replaceChildren());
    dkApply(); drawBanner();
  }
  const DK_KEY = 'aurora-ev-deko';
  const dkDefault = () => ({ level: 100, parts: Object.fromEntries(PARTS.map(([id]) => [id, true])) });
  const DK = dkDefault();
  try { const s = JSON.parse(localStorage.getItem(DK_KEY)); if (s && Number.isFinite(s.level)) { DK.level = Math.max(0, Math.min(100, s.level)); for (const [id] of PARTS) if (typeof s.parts?.[id] === 'boolean') DK.parts[id] = s.parts[id]; } } catch {  }
  const on = (id) => DK.parts[id] && ready(id);
  let dkTimer = 0;
  function dkClasses() { for (const [id] of PARTS) document.documentElement.classList.toggle('evoff-' + id, !on(id)); }
  function dkApply() {
    try { localStorage.setItem(DK_KEY, JSON.stringify(DK)); } catch {  }
    dkClasses();
    document.querySelectorAll('.ev-dk').forEach(dkSync);
    clearTimeout(dkTimer);
    dkTimer = setTimeout(() => {
      if (!layer) return;
      snow?._size?.(); placeCaps();
      document.querySelectorAll('.ev-cap').forEach((el) => { const host = el.parentElement.id === 'modal' ? el.parentElement.querySelector('.dialog') : el.parentElement; if (host) paintCap(el, host, +el.dataset.seed); });
    }, 110);
  }
  function dkLevel(v) {
    for (const [id, , at] of PARTS) if ((at <= v) !== (at <= DK.level)) DK.parts[id] = at <= v;
    DK.level = v; dkApply();
  }
  const dkWord = (v) => (v === 0 ? Tx('Keine Deko') : v < 30 ? Tx('Dezent') : v < 60 ? Tx('Gemütlich') : v < 90 ? Tx('Festlich') : Tx('Volle Pracht'));
  function dkSync(box) {
    const r = box.querySelector('input'); if (+r.value !== DK.level) r.value = DK.level;
    box.querySelector('.ev-dk-val').textContent = `${dkWord(DK.level)} · ${DK.level} %`;
    box.querySelectorAll('[data-part]').forEach((b) => { b.classList.toggle('on', on(b.dataset.part)); b.setAttribute('aria-pressed', on(b.dataset.part)); });
    box.querySelectorAll('.ev-pv-fl i').forEach((f, i) => { f.style.display = i < Math.round(DK.level * 0.36) ? '' : 'none'; });
  }
  function dkPreview(box) {
    const w = box.clientWidth; if (w < 80) return;
    const rand = rng(5); const fl = Array.from({ length: 36 }, () => { const s = 1.5 + rand() * 2.5; return `<i style="left:${f1(rand() * 100)}%;width:${f1(s)}px;height:${f1(s)}px;opacity:${(0.4 + rand() * 0.5).toFixed(2)};animation-duration:${f1(4 + rand() * 5)}s;animation-delay:${f1(-rand() * 9)}s"></i>`; }).join('');
    const pend = [0.28, 0.5, 0.72].map((p, i) => pendant(w * p, 0, i + 1)).join('');
    box.innerHTML = Tx`<div class="ev-pv-bg">${forest(w, 210, 33, { b1: 52, b2: 24, tree: w - 52, treeY: 8, treeH: 108 })}</div>
      <div class="ev-sleigh">${SLEIGH}</div><div class="ev-pv-top"></div><div class="ev-pv-top b"></div><svg class="ev-pv-pend" width="${w}" height="50">${pend}</svg>
      <div class="ev-pv-rail"><span class="ev-logo"><img class="logo-mark" src="assets/logo.png" alt="">${HAT}</span><b class="on"></b><b></b><b></b><b></b></div><div class="ev-pv-wire"></div><div class="ev-pv-wire b"></div>
      <div class="ev-pv-main"><div class="ev-pv-hero"><div class="ev-garland"></div><strong>Aurora Standard</strong><span class="btn pri play">Spielen</span></div>
      <div class="ev-pv-row"><div class="ev-pv-card" data-seed="1"><u></u><u></u></div><div class="ev-pv-card" data-seed="2"><u></u><u></u></div></div></div>
      <div class="ev-pv-fl">${fl}</div>`;
    box.querySelectorAll('.ev-pv-card').forEach((c) => { const el = newCap(+c.dataset.seed); c.prepend(el); paintCap(el, c, +c.dataset.seed); });
  }
  function fillDeko() {
    document.querySelectorAll('[data-evdeko]').forEach((box) => {
      if (box.firstChild) return;
      box.classList.add('ev-dk');
      box.innerHTML = Tx`<div class="ev-pv" aria-hidden="true"></div>
        <div class="ev-dk-h"><b>Menge der Deko</b><span class="ev-dk-val"></span></div>
        <div class="ev-dk-r"><span>Wenig</span><input type="range" min="0" max="100" step="5" value="${DK.level}" aria-label="Menge der Deko"><span>Viel</span></div>
        <div class="ev-dk-parts">${PARTS.filter(([id]) => ready(id)).map(([id, name]) => `<button type="button" data-part="${id}">${icon('check', 12)}${name}</button>`).join('')}<button type="button" class="rs" data-reset>${icon('refresh', 12)}Standard</button></div>`;
      box.querySelector('input').addEventListener('input', (e) => dkLevel(+e.target.value));
      box.addEventListener('click', (e) => {
        const b = e.target.closest('button'); if (!b) return;
        if (b.dataset.part) DK.parts[b.dataset.part] = !DK.parts[b.dataset.part]; else Object.assign(DK, dkDefault());
        dkApply();
      });
      dkPreview(box.querySelector('.ev-pv')); dkSync(box);
      capRo.observe(box.querySelector('.ev-pv'));
    });
  }
  function dkResize() { document.querySelectorAll('.ev-pv').forEach((p) => { const w = String(p.clientWidth); if (p.dataset.w !== w) { p.dataset.w = w; dkPreview(p); dkSync(p.parentElement); } }); }

  function startSnow() {
    snow = document.createElement('canvas'); snow.id = 'ev-snow'; layer.append(snow);
    const g = snow.getContext('2d'); let W = 0; let H = 0; let flakes = [];
    const size = () => {
      W = snow.width = window.innerWidth; H = snow.height = window.innerHeight;
      const n = Math.round(Math.max(45, Math.min(130, Math.round((W * H) / 15000))) * (0.15 + 0.85 * DK.level / 100));
      flakes = Array.from({ length: n }, () => mk(true));
    };
    const mk = (anyY) => { const r = 0.9 + Math.random() * 2.3; return { x: Math.random() * W, y: anyY ? Math.random() * H : -8, r, vy: 16 + r * 12 + Math.random() * 10, ph: Math.random() * 6.28, amp: 8 + Math.random() * 18, a: 0.35 + Math.random() * 0.5 }; };
    size();
    let last = performance.now(); let acc = 0;
    const tick = (t) => {
      raf = requestAnimationFrame(tick);
      acc += t - last; const dt = Math.min(0.1, (t - last) / 1000); last = t;
      if (acc < 30 || !on('snowfall')) return; acc = 0;
      g.clearRect(0, 0, W, H);
      for (const f of flakes) {
        f.y += f.vy * dt * 2; f.ph += dt * 1.1;
        const x = f.x + Math.sin(f.ph) * f.amp;
        if (f.y > H + 6) { Object.assign(f, mk(false)); }
        g.fillStyle = `rgba(255,255,255,${f.a})`; g.beginPath(); g.arc(x, f.y, f.r, 0, 6.2832); g.fill();
      }
    };
    if (reduce()) { g.fillStyle = 'rgba(255,255,255,.6)'; flakes.forEach((f) => { g.beginPath(); g.arc(f.x, f.y, f.r, 0, 6.2832); g.fill(); }); return; }
    raf = requestAnimationFrame((t) => { last = t; tick(t); });
    onVis = () => { cancelAnimationFrame(raf); if (!document.hidden && !reduce()) raf = requestAnimationFrame((t) => { last = t; tick(t); }); };
    document.addEventListener('visibilitychange', onVis);
    snow._size = size;
  }

  const HAT = `<svg class="ev-hat" viewBox="0 0 64 56" aria-hidden="true"><defs>
    <linearGradient id="evh1" x1="0" x2="1"><stop offset="0" stop-color="#f0485a"/><stop offset=".45" stop-color="#d81f34"/><stop offset="1" stop-color="#8f1020"/></linearGradient>
    <linearGradient id="evh2" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#eef3fc"/><stop offset="1" stop-color="#b9c7e2"/></linearGradient>
    <radialGradient id="evh3" cx=".38" cy=".32" r=".75"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#eaf0fb"/><stop offset="1" stop-color="#a9b9d8"/></radialGradient></defs>
    <path d="M11 43C13 28 20 10 32 5c9-3.500 20 3 25 17-5-5-9-6.500-13-6.500 4 7 8 17 9 27.500z" fill="url(#evh1)"/>
    <path d="M44 15.500c-3.500-.5-6 .5-8 3 4-.5 7 1 10 5-.3-3-1-5.500-2-8z" fill="#7d0d1b" opacity=".55"/>
    <path d="M17 36c2-11 7-21 14-25.500" fill="none" stroke="#fff" stroke-opacity=".28" stroke-width="2.600" stroke-linecap="round"/>
    <circle cx="57" cy="25" r="6" fill="url(#evh3)"/>
    <path d="M9 40c3-2 5-1 7-2 3-1.500 5 0 8-.8s5-.7 8-.2 5-1 8 .2 5-.4 8 .8 5 .4 7 2c4 2.500 4 8.500 0 10.500-3 1.600-5 .4-8 1.400s-5-.2-8 .6-5 0-7 .2-5 .4-8-.4-5 .4-8-.6-5 .2-7-1.200c-4-2-4-8 0-10.500z" fill="url(#evh2)"/></svg>`;

  const CAP_HOSTS = '.card:not(.mrow):not(.cos-quest):not(.cos-card):not(.cos-fit):not(.plus-perk), .scard, .hstat, .set-nav';
  const CAP_UP = 30; const CAP_DOWN = 40; const CAP_SIDE = 12;
  const capCache = new Map(); let capMo = null; let capRo = null;
  const rng = (s) => () => { s = (s + 0x6d2b79f5) | 0; let t = Math.imul(s ^ (s >>> 15), 1 | s); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  const smooth = (t) => { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); };
  function noise1(rand) {
    const v = Array.from({ length: 256 }, () => rand() * 2 - 1);
    return (x) => { const i = Math.floor(x); const f = smooth(x - i); return v[i & 255] * (1 - f) + v[(i + 1) & 255] * f; };
  }
  function blur(src, W, H, r, passes = 2) {
    let a = Float32Array.from(src); let b = new Float32Array(W * H); const n = 2 * r + 1;
    for (let p = 0; p < passes; p++) {
      for (let y = 0; y < H; y++) { let s = 0; const o = y * W; for (let x = -r; x <= r; x++) s += a[o + Math.max(0, Math.min(W - 1, x))]; for (let x = 0; x < W; x++) { b[o + x] = s / n; s += a[o + Math.min(W - 1, x + r + 1)] - a[o + Math.max(0, x - r)]; } }
      for (let x = 0; x < W; x++) { let s = 0; for (let y = -r; y <= r; y++) s += b[Math.max(0, Math.min(H - 1, y)) * W + x]; for (let y = 0; y < H; y++) { a[y * W + x] = s / n; s += b[Math.min(H - 1, y + r + 1) * W + x] - b[Math.max(0, y - r) * W + x]; } }
    }
    return a;
  }
  function shade(W, H, top, bot, k, rand, shadow) {
    const m = new Float32Array(W * H);
    for (let x = 0; x < W; x++) {
      if (bot[x] <= top[x]) continue;
      for (let y = Math.max(0, Math.floor(top[x])); y < Math.min(H, Math.ceil(bot[x])); y++) m[y * W + x] = Math.max(0, Math.min(1, Math.min(y + 1, bot[x]) - Math.max(y, top[x])));
    }
    const soft = blur(m, W, H, Math.max(1, Math.round(1.6 * k)));
    const wide = blur(m, W, H, Math.max(2, Math.round(4.2 * k)));
    const sh = shadow ? blur(m, W, H, Math.max(1, Math.round(2.6 * k))) : null;
    const raw = Float32Array.from(m, () => rand() - 0.5);
    const lump = blur(raw, W, H, Math.max(1, Math.round(2 * k)));
    const fine = blur(raw, W, H, Math.max(1, Math.round(0.5 * k)), 1);
    const z = new Float32Array(W * H);
    for (let i = 0; i < z.length; i++) z[i] = (soft[i] * 3.2 + wide[i] * 10 + lump[i] * 2.6 + fine[i] * 0.4) * k;
    const img = new ImageData(W, H); const d = img.data; const oy = Math.round(4 * k);
    const mix = (a, b, t) => a + (b - a) * t;
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      const i = y * W + x; const o = i * 4; const a = m[i];
      const s = sh && y >= oy ? sh[i - oy * W] * 0.5 : 0;
      if (a <= 0 && s <= 0.004) continue;
      let r = 4; let g = 8; let b = 24;
      if (a > 0) {
        const nx = (z[y * W + Math.max(0, x - 1)] - z[y * W + Math.min(W - 1, x + 1)]) * 0.5;
        const ny = (z[Math.max(0, y - 1) * W + x] - z[Math.min(H - 1, y + 1) * W + x]) * 0.5;
        const l = 1 / Math.sqrt(nx * nx + ny * ny + 1);
        const lit = Math.max(0, (-nx * 0.30 - ny * 0.66 + 0.69) * l);
        const t = smooth((lit - 0.08) / 0.84);
        const under = Math.max(0, ny * l);
        r = mix(138, 252, t) + under * 16; g = mix(160, 253, t) + under * 18; b = mix(202, 255, t) + under * 18;
        const q = t * t; r = mix(r, Math.min(255, r * 1.01), q);
        const gr = fine[i] * 14; r += gr; g += gr; b += gr * 0.7;
        if (a > 0.9 && t > 0.55 && rand() < 0.006) { r = 255; g = 255; b = 255; }
      }
      const A = a + s * (1 - a);
      d[o] = (r * a + 4 * s * (1 - a)) / A; d[o + 1] = (g * a + 8 * s * (1 - a)) / A; d[o + 2] = (b * a + 24 * s * (1 - a)) / A; d[o + 3] = A * 255;
    }
    const c = document.createElement('canvas'); c.width = W; c.height = H; c.getContext('2d').putImageData(img, 0, 0);
    return c;
  }
  const dpr = () => Math.min(2, Math.max(1, window.devicePixelRatio || 1));
  function cached(key, make) {
    let c = capCache.get(key);
    if (c) capCache.delete(key); else c = make();
    capCache.set(key, c);
    if (capCache.size > 48) capCache.delete(capCache.keys().next().value);
    return c;
  }
  function capBitmap(w, rad, seed, big) {
    const k = dpr();
    const amt = 0.45 + 0.55 * DK.level / 100;
    return cached(`c${w}/${rad}/${seed}/${big}/${k}/${DK.level}`, () => {
      const rand = rng(seed * 7919 + w * 31 + 5); const nA = noise1(rand); const nB = noise1(rand); const nC = noise1(rand);
      const W = Math.round((w + 2 * CAP_SIDE) * k); const H = Math.round((CAP_UP + CAP_DOWN) * k);
      const peak = ((big ? 13 : 11) + rand() * 3) * amt; const lean = rand() * 2 - 1;
      const lobes = [];
      for (let x = -10; x < w + 10;) { const r = 13 + rand() * 30; lobes.push([x + r * 0.8, r, 4 + rand() * rand() * 11]); x += r * (0.95 + rand() * 0.5); }
      for (let i = 0, n = Math.round(w / 190 + rand()); i < n; i++) lobes.push([24 + rand() * Math.max(1, w - 48), 9 + rand() * 6, 9 + rand() * 5]);
      const top = new Float32Array(W); const bot = new Float32Array(W);
      for (let px = 0; px < W; px++) {
        const x = (px + 0.5) / k - CAP_SIDE;
        const e = Math.min(x + 1.5, w + 1.5 - x);
        if (e <= 0) continue;
        const cx = Math.max(0, Math.min(rad, Math.min(x, w - x)));
        const edge = Math.min(rad * 0.52, rad - Math.sqrt(Math.max(0, rad * rad - (rad - cx) ** 2)));
        const round = e < 9 ? Math.sqrt(1 - (1 - e / 9) ** 2) : 1;
        const env = 0.36 + 0.64 * smooth(e / 58);
        const hump = peak * (0.62 + 0.24 * nA(x / 74) + 0.15 * nB(x / 27) + 0.2 * lean * (x / w - 0.5)) + 0.8 * nC(x / 9);
        let sag = 0;
        for (const [lx, lr, ld] of lobes) { const u = (x - lx) / lr; if (u > -1 && u < 1) { const v = ld * (1 - u * u) ** 0.9; sag = sag + v - (sag * v) / (sag + v + 0.01) * 1.0; } }
        const hang = (2.5 + sag * amt * (0.45 + 0.55 * env)) * smooth((e + 1) / 26);
        const mid = edge - 1;
        top[px] = (CAP_UP + mid - (2 + hump * env) * round) * k;
        bot[px] = (CAP_UP + mid + Math.min(22, hang + 1) * round) * k;
      }
      const c = shade(W, H, top, bot, k, rand, true); c._top = top; c._bot = bot; return c;
    });
  }
  function driftBitmap(w, h) {
    const k = dpr();
    return cached(`d${w}/${h}/${k}`, () => {
      const rand = rng(w + 77); const nA = noise1(rand); const nB = noise1(rand);
      const W = Math.round(w * k); const H = Math.round(h * k); const top = new Float32Array(W); const bot = new Float32Array(W).fill(H + 40 * k);
      for (let px = 0; px < W; px++) { const x = px / k; const side = Math.max(smooth(1 - x / 240), smooth(1 - (w - x) / 330)); top[px] = (h - (14 + 5 * nA(x / 130) + 2.5 * nB(x / 44) + side * 17)) * k; }
      return shade(W, H, top, bot, k, rand, false);
    });
  }
  function paintCap(el, host, seed) {
    const w = Math.round(host.offsetWidth); if (w < 60) return;
    const key = `${w}/${dpr()}/${DK.level}`; if (el.dataset.k === key) return; el.dataset.k = key;
    const bmp = capBitmap(w, Math.min(28, parseFloat(getComputedStyle(host).borderTopLeftRadius) || 0), seed, host.classList.contains('dialog'));
    const cv = el.querySelector('canvas'); cv.width = bmp.width; cv.height = bmp.height; cv.getContext('2d').drawImage(bmp, 0, 0);
    decorateCap(el, host, w, bmp, seed);
  }
  function newCap(seed) {
    const el = document.createElement('div'); el.className = 'ev-cap'; el.dataset.seed = seed; el.setAttribute('aria-hidden', 'true');
    const rand = rng(seed * 131 + 9); let tw = '';
    for (let i = 0; i < 5; i++) tw += `<i style="left:${(8 + i * 18 + rand() * 12).toFixed(1)}%;top:${(CAP_UP - 5 + rand() * 7).toFixed(1)}px;animation-delay:${(-rand() * 6).toFixed(2)}s"></i>`;
    el.innerHTML = `<canvas></canvas>${tw}`;
    return el;
  }
  function placeCaps() {
    if (!layer) return;
    fillDeko();
    if (!on('caps') && !on('lights') && !on('sprigs')) { document.querySelectorAll('.ev-cap').forEach((n) => { if (!n.closest('.ev-pv')) n.remove(); }); return; }
    document.querySelectorAll('#view, #modal').forEach((rootEl) => rootEl.querySelectorAll(CAP_HOSTS).forEach((host, i) => {
      if (host.closest('.dialog, .ev-pv') || host.parentElement.closest('.scard')) return;
      if (host.querySelector(':scope > .ev-cap')) return;
      const el = newCap((i % 7) + 1); host.prepend(el); paintCap(el, host, +el.dataset.seed); capRo.observe(host);
    }));
    const dlg = document.querySelector('#modal > .dialog'); let dc = document.querySelector('#modal > .ev-cap');
    const want = dlg && !dlg.matches(':has(.chat), :has(.lightbox), :has(.lb-stage)');
    if (!want) { dc?.remove(); return; }
    if (!dc) { dc = newCap(8); dlg.after(dc); capRo.observe(dlg); }
    placeDialogCap(dlg, dc);
  }
  function placeDialogCap(dlg, dc) {
    dc.style.cssText = `left:${dlg.offsetLeft - CAP_SIDE}px;top:${dlg.offsetTop - CAP_UP}px;width:${dlg.offsetWidth + 2 * CAP_SIDE}px;transform-origin:50% ${dlg.offsetHeight / 2 + CAP_UP}px`;
    paintCap(dc, dlg, 8);
  }
  function paintDrift() {
    const el = document.querySelector('.ev-drift'); const w = el?.offsetWidth; if (!w || el.dataset.k === w + '/' + dpr()) return;
    el.dataset.k = w + '/' + dpr();
    const bmp = driftBitmap(w, 52); const cv = el.querySelector('canvas'); cv.width = bmp.width; cv.height = bmp.height; cv.getContext('2d').drawImage(bmp, 0, 0);
  }
  function startCaps() {
    let tm = 0;
    capRo = new ResizeObserver(() => {
      const dlg = document.querySelector('#modal > .dialog'); const dc = document.querySelector('#modal > .ev-cap');
      if (dlg && dc) placeDialogCap(dlg, dc);
      clearTimeout(tm); tm = setTimeout(() => { if (!layer) return; document.querySelectorAll('#view .ev-cap, #modal .dialog .ev-cap').forEach((el) => paintCap(el, el.parentElement, +el.dataset.seed)); paintDrift(); paintHeroScene(); dkResize(); }, 90);
    });
    capMo = new MutationObserver(placeCaps);
    for (const id of ['view', 'modal']) capMo.observe(document.getElementById(id), { childList: true, subtree: true });
    placeCaps();
  }
  function stopCaps() { capMo?.disconnect(); capRo?.disconnect(); capMo = capRo = null; capCache.clear(); document.querySelectorAll('.ev-cap').forEach((n) => n.remove()); }

  const svgUrl = (s) => `url("data:image/svg+xml;utf8,${encodeURIComponent(s)}")`;
  const f1 = (n) => n.toFixed(1);
  const bulb = (x, y, ang, c, s = 1) => `<g transform="translate(${f1(x)} ${f1(y)}) rotate(${f1(ang)}) scale(${s})"><rect x="-1.600" y="-.8" width="3.200" height="3.400" rx=".8" fill="#24382c"/><path d="M0 2.400c-2.900 0-3.800 3-3.800 4.900 0 2.200 1.700 3.900 3.800 3.900s3.800-1.700 3.800-3.900c0-1.900-.9-4.900-3.800-4.900z" fill="${c}"/><ellipse cx="-1.200" cy="5.800" rx=".9" ry="1.700" fill="#fff" opacity=".75"/></g>`;
  const DEFS = `<svg width="0" height="0" style="position:absolute"><defs>
    ${COLORS.map((c, i) => `<radialGradient id="evw${i}"><stop offset="0" stop-color="${c}" stop-opacity=".85"/><stop offset=".35" stop-color="${c}" stop-opacity=".38"/><stop offset="1" stop-color="${c}" stop-opacity="0"/></radialGradient>`).join('')}
    <radialGradient id="evbr" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#ff8a8f"/><stop offset=".35" stop-color="#d81f34"/><stop offset="1" stop-color="#6d0716"/></radialGradient>
    <radialGradient id="evbg" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#fff3c4"/><stop offset=".35" stop-color="#f4c24d"/><stop offset="1" stop-color="#8a5a0a"/></radialGradient>
    <radialGradient id="evbb" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#d6f1ff"/><stop offset=".35" stop-color="#38a5e8"/><stop offset="1" stop-color="#0b3a66"/></radialGradient>
    <radialGradient id="evwarm"><stop offset="0" stop-color="#ffcf70" stop-opacity=".7"/><stop offset="1" stop-color="#ffcf70" stop-opacity="0"/></radialGradient>
    <radialGradient id="evmoon"><stop offset="0" stop-color="#dfe9ff" stop-opacity=".34"/><stop offset="1" stop-color="#dfe9ff" stop-opacity="0"/></radialGradient></defs></svg>`;

  function twig(rand, x0, y0, ang, len, bend) {
    const cols = ['#0d3a20', '#14532d', '#1b7a41', '#2f9a58', '#1a6638']; let back = ''; let front = ''; let x = x0; let y = y0; let a = ang;
    const n = Math.round(len / 1.5); const pts = [[x, y]];
    for (let i = 0; i < n; i++) {
      const t = i / n; a += bend / n; x += Math.cos(a) * 1.5; y += Math.sin(a) * 1.5; pts.push([x, y]);
      const l = (1 - t * 0.62) * len * 0.23 + 2;
      for (const sd of [-1, 1]) { const na = a + sd * (0.62 + rand() * 0.4); const L = l * (0.75 + rand() * 0.4); const s = `<path d="M${f1(x)} ${f1(y)}L${f1(x + Math.cos(na) * L)} ${f1(y + Math.sin(na) * L)}" stroke="${cols[Math.floor(rand() * 5)]}"/>`; if (rand() < 0.5) back += s; else front += s; }
    }
    return `${back}<path d="M${pts.map((p) => f1(p[0]) + ' ' + f1(p[1])).join('L')}" stroke="#4a2f1b" stroke-width="1.500" fill="none"/>${front}`;
  }
  let sprigHtml = '';
  function sprig() {
    if (sprigHtml) return sprigHtml;
    const r = rng(4); const ball = (x, y, s, g) => `<circle cx="${x}" cy="${y}" r="${s}" fill="url(#${g})"/><ellipse cx="${x - s * 0.35}" cy="${y - s * 0.4}" rx="${s * 0.24}" ry="${s * 0.16}" fill="#fff" opacity=".8"/>`;
    return (sprigHtml = `<svg class="ev-sprig" viewBox="0 0 104 74" width="104" height="74"><g stroke-width="1.250" stroke-linecap="round">${twig(r, 68, 33, 2.75, 48, -0.35)}${twig(r, 70, 33, 2.15, 34, 0.1)}${twig(r, 70, 30, 3.5, 34, -0.5)}${twig(r, 72, 34, 1.35, 32, 0.15)}${twig(r, 74, 32, 0.45, 26, 0.5)}${twig(r, 72, 29, -0.65, 21, 0.4)}</g>
      <g fill="#fff" opacity=".85"><circle cx="38" cy="36" r="1.500"/><circle cx="50" cy="24" r="1.300"/><circle cx="58" cy="44" r="1.200"/><circle cx="82" cy="42" r="1.200"/><circle cx="78" cy="20" r="1.300"/></g>
      ${ball(59, 37, 6.5, 'evbg')}${ball(77, 43, 5.5, 'evbr')}<g>${ball(84, 30, 2.8, 'evbr')}${ball(88, 34, 2.4, 'evbr')}${ball(54, 26, 2.6, 'evbr')}${ball(50, 29, 2.2, 'evbr')}</g>
      <path d="M69 32c-3 8-5 13-9 18l5-.5 1.500 4.500c3-6 4.500-13 4.500-21zM71 32c1 9 3 14 6 19l-4.500 0-2 3.500c-2-6-2-14-1-22z" fill="#a3142a"/>
      <path d="M70 30c-5-8-15-10-17-5s7 10 17 6zM70 30c4-8 14-11 17-6s-7 10-17 7z" fill="#d81f34"/><path d="M69 30c-4-4-9-6-12-4 3 3 7 5 12 4zM71 30c3-4 8-6 12-5-3 4-7 6-12 5z" fill="#8f1020" opacity=".7"/><circle cx="70" cy="30.500" r="3.800" fill="url(#evbr)"/></svg>`);
  }
  function capLights(w, bmp, seed, end) {
    const k = dpr(); const rand = rng(seed * 53 + w); const at = (x) => { const i = Math.max(0, Math.min(bmp.width - 1, Math.round(x * k))); return [bmp._top[i] / k, bmp._bot[i] / k]; };
    const x0 = CAP_SIDE + 20; const x1 = CAP_SIDE + w - end; const n = Math.max(2, Math.round((x1 - x0) / (34 + (100 - DK.level) * 0.5))); const st = (x1 - x0) / n;
    const yAt = (x) => { const [t, b] = at(x); return t + (b - t) * (0.5 + 0.16 * Math.sin(x / 19 + seed)); };
    let wire = ''; for (let x = x0 - 6; x <= x1 + 6; x += 5) wire += `${wire ? 'L' : 'M'}${f1(x)} ${f1(yAt(x))}`;
    const g = ['', '']; const glow = ['', ''];
    for (let i = 0; i <= n; i++) {
      const x = x0 + i * st; const y = yAt(x); const c = (i + seed) % COLORS.length; const ang = (rand() - 0.5) * 56;
      const bx = x - Math.sin(ang / 57.3) * 6; const by = y + Math.cos(ang / 57.3) * 6;
      glow[i % 2] += `<circle cx="${f1(bx)}" cy="${f1(by)}" r="17" fill="url(#evw${c})"/>`; g[i % 2] += bulb(x, y, ang, COLORS[c], 0.92);
    }
    const W = w + 2 * CAP_SIDE; const H = CAP_UP + CAP_DOWN; const open = (c) => `<svg class="${c}" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">`;
    return `${open('ev-cl ev-cg a')}${glow[0]}</svg>${open('ev-cl ev-cg b')}${glow[1]}</svg>${open('ev-cl')}<path d="${wire}" fill="none" stroke="#16321f" stroke-width="1.700" stroke-linejoin="round"/><path d="${wire}" fill="none" stroke="#3d6b4c" stroke-width=".6" transform="translate(0 -.5)"/>${g[0]}${g[1]}</svg>`;
  }
  function decorateCap(el, host, w, bmp, seed) {
    el.querySelectorAll('.ev-cl, .ev-sprig').forEach((n) => n.remove());
    const dlg = host.classList.contains('dialog');
    const withSprig = w > (host.classList.contains('ev-pv-card') ? 120 : 200) && (dlg || seed % 3 === 1);
    el.insertAdjacentHTML('beforeend', capLights(w, bmp, seed, withSprig ? 64 : 22) + (withSprig ? sprig() : ''));
  }

  function fir(x, y, h, col, snowCol, rand) {
    const w = h * (0.42 + rand() * 0.1); let d = ''; let sn = ''; const n = 5;
    for (let i = 0; i < n; i++) {
      const ty = y - h + (h * 0.86 * i) / n; const by = y - h + (h * 0.86 * (i + 1.45)) / n; const hw = (w / 2) * ((i + 1.15) / (n + 0.15)); const j = (rand() - 0.5) * 3;
      d += `M${f1(x)} ${f1(ty)}Q${f1(x + hw * 0.4)} ${f1(by - 5)} ${f1(x + hw)} ${f1(by + j)}Q${f1(x)} ${f1(by - h * 0.035)} ${f1(x - hw)} ${f1(by - j)}Q${f1(x - hw * 0.4)} ${f1(by - 5)} ${f1(x)} ${f1(ty)}Z`;
      sn += `M${f1(x)} ${f1(ty + 1)}Q${f1(x - hw * 0.4)} ${f1(by - 6)} ${f1(x - hw)} ${f1(by - j)}Q${f1(x - hw * 0.35)} ${f1(by - h * 0.06)} ${f1(x + hw * 0.1)} ${f1(ty + h * 0.07)}Z`;
    }
    return `<rect x="${f1(x - h * 0.025)}" y="${f1(y - h * 0.16)}" width="${f1(h * 0.05)}" height="${f1(h * 0.17)}" fill="#1a1410"/><path d="${d}" fill="${col}"/><path d="${sn}" fill="${snowCol}"/>`;
  }
  function xmasTree(x, y, h) {
    const rand = rng(21); const s = h / 150; let body = ''; let deco = ''; const g = ['', ''];
    for (let i = 4; i >= 0; i--) {
      const ty = -146 + i * 23; const by = ty + 38 + i * 5; const hw = 15 + i * 11; let edge = `M0 ${ty}Q${hw * 0.35} ${by - 14} ${hw} ${by}`; const z = 7;
      for (let q = 0; q < z; q++) { const xa = hw - (2 * hw * (q + 0.5)) / z; const xb = hw - (2 * hw * (q + 1)) / z; edge += `Q${f1(xa)} ${f1(by + 9)} ${f1(xb)} ${f1(by + (q === z - 1 ? 0 : 1.5))}`; }
      body += `<path d="${edge}Q${-hw * 0.35} ${by - 14} 0 ${ty}Z" fill="${['#1f8a4c', '#1a7a42', '#17703c', '#136134', '#0f522b'][i]}"/><path d="M0 ${ty}Q${-hw * 0.35} ${by - 14} ${-hw} ${by}L${-hw * 0.45} ${by + 2}Q${-hw * 0.2} ${by - 16} 0 ${ty}Z" fill="#fff" opacity=".08"/>`;
      deco += `<path d="M${f1(-hw * 0.72)} ${by - 8}Q${f1(hw * 0.1)} ${by + 9} ${f1(hw * 0.7)} ${by - 9}" fill="none" stroke="#f4c24d" stroke-width="1.700" opacity=".85"/>`;
      for (let q = 0; q < 2 + i; q++) { const bx = -hw * 0.66 + (hw * 1.32 * (q + 0.5)) / (2 + i); const yy = by - 4 + rand() * 4; if ((q + i) % 2) deco += `<circle cx="${f1(bx)}" cy="${f1(yy)}" r="3.600" fill="url(#${['evbr', 'evbg', 'evbb'][(q + i) % 3]})"/>`; const c = (q * 2 + i) % COLORS.length; const lx = bx + 5; const ly = yy - 11; g[(q + i) % 2] += `<circle cx="${f1(lx)}" cy="${f1(ly)}" r="8" fill="url(#evw${c})"/><circle cx="${f1(lx)}" cy="${f1(ly)}" r="2" fill="${COLORS[c]}"/><circle cx="${f1(lx - 0.5)}" cy="${f1(ly - 0.6)}" r=".8" fill="#fff"/>`; }
    }
    const gift = (gx, w2, h2, c, r2) => `<rect x="${gx}" y="${-h2}" width="${w2}" height="${h2}" rx="1.500" fill="${c}"/><rect x="${gx + w2 / 2 - 2}" y="${-h2}" width="4" height="${h2}" fill="${r2}"/><path d="M${gx + w2 / 2} ${-h2}c-7-8-11-1 0 0c7-8 11-1 0 0z" fill="${r2}"/>`;
    const star = Array.from({ length: 10 }, (_, i) => { const a = -Math.PI / 2 + (i * Math.PI) / 5; const r2 = i % 2 ? 4 : 10; return `${f1(Math.cos(a) * r2)} ${f1(-146 + Math.sin(a) * r2)}`; }).join('L');
    return `<g class="evp-tree" transform="translate(${f1(x)} ${f1(y)}) scale(${s.toFixed(3)})"><ellipse cx="0" cy="-60" rx="105" ry="100" fill="url(#evwarm)" opacity=".28"/><rect x="-6" y="-16" width="12" height="16" fill="#4a2f1b"/>${body}${deco}<g class="ev-blink">${g[0]}</g><g class="ev-blink b">${g[1]}</g><circle cx="0" cy="-146" r="26" fill="url(#evwarm)"/><path d="M${star}Z" fill="#ffe08a" stroke="#f4c24d"/>${gift(-58, 26, 20, '#b91c1c', '#f4c24d')}${gift(26, 22, 24, '#1d4ed8', '#e2e8f0')}${gift(-28, 18, 14, '#f4c24d', '#b91c1c')}</g>`;
  }
  const cabin = (x, y, s) => `<g transform="translate(${f1(x)} ${f1(y)}) scale(${s})"><ellipse cx="30" cy="-10" rx="80" ry="52" fill="url(#evwarm)" opacity=".5"/><rect x="0" y="-32" width="62" height="34" fill="#2b1c16"/><path d="M0-24h62M0-16h62M0-8h62" stroke="#1b110d" stroke-width="1.300"/><rect x="44" y="-66" width="9" height="22" fill="#33241d"/><path d="M42-67h13v4H42z" fill="#e8f0ff"/><path d="M-9-29 31-61 71-29z" fill="#3a2219"/><path d="M-11-27C-4-32 16-52 31-66 46-52 66-32 73-27c-4 4-7 1-10-1-4 3-8 0-12-3-6 3-9-1-20-12-9 10-14 15-20 11-4 4-8 6-12 4-3 2-7 4-10 1z" fill="#e8f0ff"/><rect x="8" y="-22" width="15" height="13" fill="#ffd27a"/><path d="M15.500-22v13M8-15.500h15" stroke="#2b1c16" stroke-width="1.600"/><rect x="36" y="-24" width="14" height="26" rx="1" fill="#4a2a1a"/><circle cx="43" cy="-15" r="4" fill="none" stroke="#1f8a4c" stroke-width="2.600"/><circle cx="43" cy="-11" r="1.300" fill="#d81f34"/></g>`;
  function forest(W, H, seed, o) {
    const rand = rng(seed); const nA = noise1(rand); const hill = (x, b, a, l) => H - b - a * nA(x / l);
    const row = (b, a, l, gap, hMin, hVar, col, sn, gnd) => {
      let trees = ''; for (let x = -10; x < W + 20; x += gap * (0.45 + rand() * 1.1)) { const h = hMin + rand() * hVar; if (rand() < 0.86) trees += fir(x, hill(x, b, a, l) + 4, h, col, sn, rand); }
      let p = `M0 ${H}`; for (let x = 0; x <= W + 20; x += 20) p += `L${x} ${f1(hill(x, b, a, l))}`;
      return `${trees}<path d="${p}L${W + 20} ${H}Z" fill="${gnd}"/>`;
    };
    let stars = ''; if (o.sky) for (let i = 0; i < 46; i++) stars += `<circle cx="${f1(rand() * W)}" cy="${f1(rand() * H * 0.6)}" r="${(0.5 + rand() * 0.8).toFixed(2)}" fill="#e6eeff" opacity="${(0.25 + rand() * 0.55).toFixed(2)}"/>`;
    const moon = o.sky ? `<circle cx="${f1(W * 0.6)}" cy="92" r="105" fill="url(#evmoon)"/><circle cx="${f1(W * 0.6)}" cy="92" r="27" fill="#e9effc"/><g fill="#c3cfe6" opacity=".7"><circle cx="${f1(W * 0.6 - 8)}" cy="86" r="5.500"/><circle cx="${f1(W * 0.6 + 9)}" cy="98" r="4"/><circle cx="${f1(W * 0.6 + 6)}" cy="79" r="2.600"/></g>` : '';
    return `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}"><g class="evp-land">${stars}${moon}${row(o.b1, 16, 190, 26, 34, 44, '#15233f', '#2c4066', '#16243f')}${o.cabin ? cabin(o.cabin, hill(o.cabin, o.b2, 12, 150) + 5, 0.9) : ''}${row(o.b2, 12, 150, 62, 48, 62, '#0c1a2c', '#4d638c', '#22365a')}</g>${o.tree ? xmasTree(o.tree, H - o.treeY, o.treeH) : ''}</svg>`;
  }
  const SLEIGH = (() => {
    const deer = (x) => `<g transform="translate(${x} 0)"><path d="M0 20c1-5 6-6 12-6 3 0 5-2 6-7l3-2 4 3-3 3c-1 5-2 8-5 10l3 8-2 .5-4-7-7-.5-4 8-2-.5 2-8z"/><path d="M19 6c-1-3-3-3-3-6M18 3l-3-1M21 5c1-3 0-3 2-5M21.500 3l3-1" fill="none" stroke="#3a4d78" stroke-width="1"/></g>`;
    return `<svg viewBox="0 0 190 44" width="190" height="44"><g fill="#3a4d78">${deer(150)}${deer(116)}${deer(82)}<path d="M8 12c4 0 5 4 6 8h18c5 0 4-9 9-9 3 0 3 4 1 9-2 6-5 9-11 9H18c-6 0-9-6-10-17z"/><path d="M10 34c8 3 28 3 38-2 2-1 3-4 1-5M18 29v6M34 29v6" fill="none" stroke="#3a4d78" stroke-width="1.600"/><circle cx="25" cy="9" r="3.600"/><path d="M19 20c0-6 3-9 6-9s7 3 7 9zM22 7c1-5 6-6 8-2l2 2-2 1zM10 20c-3-9 8-12 10-4z"/></g><path d="M40 16Q60 22 84 18M84 18L170 14" fill="none" stroke="#3a4d78" stroke-width=".8"/><circle cx="176.500" cy="6.500" r="1.800" fill="#ff3b3b"/><circle cx="176.500" cy="6.500" r="5" fill="#ff3b3b" opacity=".35"/></svg>`;
  })();
  function paintHeroScene() {
    const hero = document.querySelector('#view .hero'); if (!hero) return;
    let el = hero.querySelector('.ev-scene'); if (!el) { el = document.createElement('div'); el.className = 'ev-scene'; el.setAttribute('aria-hidden', 'true'); hero.prepend(el); }
    const w = hero.clientWidth; if (!w || el.dataset.k === String(w)) return; el.dataset.k = String(w);
    el.innerHTML = `${forest(w, 380, 12, { sky: true, b1: 62, b2: 40, tree: w > 760 ? w - 46 : 0, treeY: 26, treeH: 128 })}<div class="ev-sleigh">${SLEIGH}</div>`;
  }
  let land = null;
  function paintLand() {
    if (!land) { land = document.createElement('div'); land.id = 'ev-land'; land.setAttribute('aria-hidden', 'true'); document.querySelector('.noise')?.before(land); }
    const w = window.innerWidth; if (land.dataset.k === String(w)) return; land.dataset.k = String(w);
    land.innerHTML = forest(w, 230, 33, { b1: 74, b2: 34, cabin: w * 0.36, tree: w - 150, treeY: 22, treeH: 165 });
  }
  function patterns() {
    const svg = (w, h, s) => svgUrl(`<svg xmlns="${SVGNS}" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}"><defs>${COLORS.map((c, i) => `<radialGradient id="g${i}"><stop offset="0" stop-color="${c}" stop-opacity=".7"/><stop offset="1" stop-color="${c}" stop-opacity="0"/></radialGradient>`).join('')}<radialGradient id="r" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#ff8a8f"/><stop offset=".35" stop-color="#d81f34"/><stop offset="1" stop-color="#6d0716"/></radialGradient><radialGradient id="o" cx=".36" cy=".3" r=".8"><stop offset="0" stop-color="#fff3c4"/><stop offset=".35" stop-color="#f4c24d"/><stop offset="1" stop-color="#8a5a0a"/></radialGradient></defs>${s}</svg>`);
    const lamp = (x, y, a, c, s) => `<circle cx="${f1(x - Math.sin(a / 57.3) * 7 * s)}" cy="${f1(y + Math.cos(a / 57.3) * 7 * s)}" r="${13 * s}" fill="url(#g${c})"/>${bulb(x, y, a, COLORS[c], s)}`;
    const rand = rng(8); const cols = ['#0d3a20', '#14532d', '#1b7a41', '#2f9a58', '#1a6638'];
    const gy = (x) => 7 + 20 * 4 * (x / 170) * (1 - x / 170); let gar = '';
    for (let i = 0; i < 640; i++) { const x = rand() * 170; const a = rand() * 6.283; const l = 6 + rand() * 5; for (const o of [-170, 0, 170]) if (x + o > -14 && x + o < 184) gar += `<path d="M${f1(x + o)} ${f1(gy(x))}l${f1(Math.cos(a) * l)} ${f1(Math.sin(a) * l)}" stroke="${cols[Math.floor(i / 128)]}" stroke-width="1.300" stroke-linecap="round"/>`; }
    const orb = (x, y, r, g) => `<circle cx="${x}" cy="${y}" r="${r}" fill="url(#${g})"/>`;
    gar += orb(0, 10, 7, 'o') + orb(170, 10, 7, 'o') + orb(85, 34, 7, 'r') + orb(62, 25, 3, 'r') + orb(112, 27, 3, 'r');
    const gA = [[26, 0], [104, 2], [142, 3]].map(([x, c]) => lamp(x, gy(x) - 1, (x % 40) - 20, c, 0.8)).join(''); const gB = [[46, 1], [68, 3], [124, 4], [154, 0]].map(([x, c]) => lamp(x, gy(x), (x % 50) - 25, c, 0.8)).join('');
    const wx = (y) => 9 + 3.5 * Math.sin((y / 140) * 6.283 * 2); let rw = ''; for (let y = 0; y <= 140; y += 4) rw += `${y ? 'L' : 'M'}${f1(wx(y))} ${y}`;
    const rl = (ys, o) => ys.map((y, i) => lamp(wx(y), y, (i + o) % 2 ? 62 : -62, (i * 2 + o) % 5, 0.72)).join('');
    const sy = (x) => 2 + 9 * 4 * ((x % 120) / 120) * (1 - (x % 120) / 120);
    const sw = `<path d="M0 2Q60 20 120 2M120 2Q180 20 240 2" fill="none" stroke="#16321f" stroke-width="1.600"/>`; const sl = (xs, o) => xs.map((x, i) => lamp(x, sy(x), 0, (i * 2 + o) % 5, 0.66)).join('');
    const root = document.documentElement.style;
    root.setProperty('--ev-garland', svg(170, 56, gar)); root.setProperty('--ev-garA', svg(170, 56, gA)); root.setProperty('--ev-garB', svg(170, 56, gB));
    root.setProperty('--ev-railA', svg(26, 140, `<g transform="translate(4 0)"><path d="${rw}" fill="none" stroke="#1d3a28" stroke-width="1.700"/>${rl([14, 70, 126], 0)}</g>`)); root.setProperty('--ev-railB', svg(26, 140, `<g transform="translate(4 0)">${rl([42, 98], 1)}</g>`));
    root.setProperty('--ev-swagA', svg(240, 24, sw + sl([15, 75, 135, 195], 0))); root.setProperty('--ev-swagB', svg(240, 24, sl([45, 105, 165, 225], 1)));
  }
  const PATTERN_VARS = ['--ev-garland', '--ev-garA', '--ev-garB', '--ev-railA', '--ev-railB', '--ev-swagA', '--ev-swagB'];
  function pendant(x, y, i) {
    const t = [
      `<path d="M0 0v13" stroke="#8a7a4a"/><rect x="-2" y="12" width="4" height="3" fill="#f4c24d"/><circle cy="22" r="8" fill="url(#evbr)"/><path d="M-7.700 20q7.700 4 15.400 0M-7.700 24q7.700 4 15.400 0" stroke="#ffd98a" stroke-width="1.200" fill="none"/><ellipse cx="-3" cy="18.500" rx="2" ry="1.300" fill="#fff" opacity=".8"/>`,
      `<path d="M0 0v11" stroke="#8a7a4a"/><path d="M0 10l2.600 6.200 6.700.5-5.100 4.400 1.600 6.500L0 24.100l-5.800 3.500 1.600-6.500-5.100-4.400 6.700-.5z" fill="url(#evbg)" stroke="#fff3c4" stroke-width=".6"/>`,
      `<path d="M0 0v10" stroke="#8a7a4a"/><g fill="none" stroke-linecap="round"><path d="M-4.500 19v-3.500a4.500 4.500 0 019 0V31" stroke="#f8fafc" stroke-width="4.400"/><path d="M-4.500 19v-3.500a4.500 4.500 0 019 0V31" stroke="#d81f34" stroke-width="4.400" stroke-dasharray="3 5" stroke-linecap="butt"/></g>`,
      `<path d="M0 0v12" stroke="#8a7a4a"/><rect x="-2" y="11" width="4" height="3" fill="#f4c24d"/><circle cy="21" r="7.500" fill="url(#evbb)"/><path d="M0 16v10M-4.300 18.500l8.600 5M4.300 18.500l-8.600 5" stroke="#eaf6ff" stroke-width="1.100"/>`,
    ][i % 4];
    return `<g transform="translate(${f1(x)} ${y})"><g class="ev-pend" style="--d:${(-i * 0.9).toFixed(1)}s">${t}</g></g>`;
  }

  function adventCount(now = new Date()) {
    const y = now.getFullYear(); const xmas = new Date(y, 11, 24);
    const fourth = new Date(y, 11, 24 - xmas.getDay());
    const days = Math.floor((new Date(now.getFullYear(), now.getMonth(), now.getDate()) - fourth) / 86400000);
    const n = 4 + Math.floor(days / 7);
    return Math.max(1, Math.min(4, n));
  }
  function wreath(lit) {
    const cx = 75; const cy = 92; const rx = 62; const ry = 20;
    const xs = [26, 54, 96, 124];
    const candles = xs.map((x, i) => {
      const top = cy - ry * Math.sqrt(Math.max(0, 1 - ((x - cx) / rx) ** 2));
      const h = 34; const on = i < lit; const y = top - h + 4;
      return `<g class="evc">
        <rect x="${x - 5}" y="${y}" width="10" height="${h}" rx="2.5" fill="url(#evcandle)"/>
        <rect x="${x - 5}" y="${y}" width="10" height="4" rx="2" fill="#fff" fill-opacity=".5"/>
        <path d="M${x} ${y - 1}v-3" stroke="#3b2f2f" stroke-width="1.4" stroke-linecap="round"/>
        ${on ? `<g transform="translate(${x} ${y - 3})"><g class="evf" style="--d:${i * 0.4}s"><circle r="15" cy="-8" fill="url(#evglow)"/><path d="M0 0C4.5-4 4-10 0-17-4-10-4.500-4 0 0z" fill="url(#evflame)"/><path d="M0-1C1.800-3.500 1.600-6.500 0-9-1.600-6.500-1.800-3.500 0-1z" fill="#fff7d6"/></g></g>` : ''}</g>`;
    }).join('');
    const berries = [20, 70, 110, 160, 200, 250, 290, 335].map((d) => { const a = d * Math.PI / 180; return `<circle cx="${(cx + (rx + 1) * Math.cos(a)).toFixed(1)}" cy="${(cy + (ry + 1) * Math.sin(a)).toFixed(1)}" r="3.2" fill="#dc2626"/>`; }).join('');
    return `<svg viewBox="0 0 150 118" width="150" height="118" class="ev-wreath"><defs>
      <linearGradient id="evcandle" x1="0" x2="1"><stop offset="0" stop-color="#fde7d4"/><stop offset=".55" stop-color="#fff7ed"/><stop offset="1" stop-color="#e8c9ac"/></linearGradient>
      <radialGradient id="evglow"><stop offset="0" stop-color="#ffd166" stop-opacity=".75"/><stop offset="1" stop-color="#ffd166" stop-opacity="0"/></radialGradient>
      <linearGradient id="evflame" x1="0" y1="1" x2="0" y2="0"><stop offset="0" stop-color="#f97316"/><stop offset="1" stop-color="#fde047"/></linearGradient></defs>
      <ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="none" stroke="#0f3d22" stroke-width="17"/>
      <ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="none" stroke="#15803d" stroke-width="12" stroke-dasharray="3 4"/>
      <ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="none" stroke="#4ade80" stroke-width="3" stroke-dasharray="1 8" opacity=".75"/>
      ${berries}${candles}
      <path d="M${cx - 12} ${cy + ry + 6}l12-6 12 6-12 4z" fill="#dc2626"/><circle cx="${cx}" cy="${cy + ry + 4}" r="3.2" fill="#b91c1c"/></svg>`;
  }

  const myEvent = () => ((typeof COSM !== 'undefined' ? COSM.eco?.events : null) || []).find((e) => e.id === EVENT) || null;
  function bannerHtml() {
    const ev = myEvent(); const eco = typeof COSM !== 'undefined' ? COSM.eco : null;
    const lit = adventCount();
    const ord = Tx.lang === 'en' ? ['', '1st', '2nd', '3rd', '4th'][lit] : ['', '1.', '2.', '3.', '4.'][lit];
    const reward = ev?.coins ?? 1000;
    let act;
    if (!eco) act = Tx`<button class="btn pri evb-btn" disabled>${icon('refresh', 15)} Hub nicht verbunden</button><span class="sub">Melde dich beim Hub an, um dein Geschenk abzuholen.</span>`;
    else if (!ev) act = Tx`<button class="btn pri evb-btn" disabled>${spinner()} Wird vorbereitet …</button>`;
    else if (ev.claimed) act = Tx`<span class="evb-done">${icon('check', 16)} Geschenk abgeholt</span><button class="btn evb-btn" data-act="ev-act" data-ev="shop">${icon('star', 15)} Zu den Cosmetics</button>`;
    else if (!ev.active) act = Tx`<button class="btn pri evb-btn" disabled>Startet bald</button>`;
    else act = Tx`<button class="btn pri evb-btn evb-claim" data-act="ev-act" data-ev="claim">${coinIcon(16)} ${fmtCoins(reward)} Coins abholen</button>`;
    return Tx`<i class="evb-swag"></i><div class="evb-wr">${wreath(lit)}</div>
      <div class="evb-txt"><span class="evb-kicker">${ord} Advent · Event bis ${new Date(EP.active()?.end || Date.now()).toLocaleDateString(Tx.locale, { day: 'numeric', month: 'long' })}</span>
        <h3>Frohe Adventszeit!</h3>
        <p>Zum Advent schenkt dir Aurora <b>${fmtCoins(reward)} AuroraCoins</b>. Der Launcher hat sich fein gemacht: ${on('lights') ? Tx('Lichterketten, Schnee') : Tx('Schnee, Tannengrün')} und Festtagsfarben gibt es, solange das Event läuft.${COSM.eco?.owned?.includes('cape:advent2026') ? '' : Tx(' Dazu gibt es das exklusive <b>Advent-2026-Cape</b>: Den Code bekommst du auf unserem <a class="dc-link" data-act="discord-join">Discord-Server</a>.')}</p></div>
      <div class="evb-act">${act}${calBtn()}</div>`;
  }
  function calBtn() {
    const C = window.AdventCalendar; if (!C?.available()) return '';
    const n = C.count();
    return `<button class="btn evb-btn evb-cal ${n ? 'has' : ''}" data-act="nav" data-id="calendar">${icon('calendar', 16)} ${n ? (C.todayOpen() ? Tx('Heutiges Türchen öffnen') : Tx('Türchen öffnen')) : Tx('Adventskalender')}</button>`;
  }
  function drawBanner() {
    const el = document.getElementById('ev-banner'); if (!el) return;
    el.innerHTML = bannerHtml();
    const c = myEvent()?.claimed ?? null;
    if (wasClaimed === false && c === true) burst(el.querySelector('.evb-act'));
    if (c !== null) wasClaimed = c;
  }
  function burst(host) {
    if (!host || reduce()) return;
    const r = host.getBoundingClientRect(); const ox = r.left + r.width / 2; const oy = r.top + r.height / 2;
    const cols = ['#f4c24d', '#fff', '#ef4444', '#34d399', '#38bdf8'];
    for (let i = 0; i < 46; i++) {
      const d = document.createElement('i'); d.className = 'ev-spark';
      const ang = Math.random() * 6.283; const dist = 60 + Math.random() * 190;
      d.style.cssText = `left:${ox}px;top:${oy}px;background:${cols[i % cols.length]};width:${4 + Math.random() * 5}px;height:${4 + Math.random() * 5}px`;
      layer.append(d);
      const a = d.animate([{ transform: 'translate(0,0) scale(1)', opacity: 1 }, { transform: `translate(${Math.cos(ang) * dist}px,${Math.sin(ang) * dist + 70}px) scale(.2)`, opacity: 0 }], { duration: 900 + Math.random() * 700, easing: 'cubic-bezier(.15,.8,.3,1)' });
      a.onfinish = () => d.remove();
    }
  }

  function mount() {
    readyState = ''; checkReady(); readyIv = setInterval(checkReady, 30000);
    dkClasses();
    patterns();
    layer = document.createElement('div'); layer.id = 'ev-layer';
    layer.innerHTML = DEFS + buildLights();
    document.body.append(layer);
    paintLand();
    startSnow();
    startCaps();
    let tm = 0;
    onResize = () => { clearTimeout(tm); tm = setTimeout(() => { if (!layer) return; const old = layer.querySelector('.ev-lights'); if (old) old.outerHTML = buildLights(); snow?._size?.(); paintLand(); }, 150); };
    window.addEventListener('resize', onResize);
    try {
      if (!localStorage.getItem('aurora-ev-advent-seen')) { localStorage.setItem('aurora-ev-advent-seen', '1'); toast(Tx('Das Advent-Event ist gestartet! Hol dir auf der Startseite deine 1.000 AuroraCoins.'), 'ok', 9000); }
    } catch {  }
  }
  function unmount() {
    cancelAnimationFrame(raf); raf = 0;
    stopCaps();
    if (onResize) window.removeEventListener('resize', onResize);
    if (onVis) document.removeEventListener('visibilitychange', onVis);
    PARTS.forEach(([id]) => document.documentElement.classList.remove('evoff-' + id));
    document.querySelectorAll('[data-evdeko]').forEach((n) => { n.replaceChildren(); n.classList.remove('ev-dk'); });
    clearTimeout(dkTimer); clearInterval(readyIv);
    layer?.remove(); layer = null; snow = null; onResize = null; onVis = null;
    PATTERN_VARS.forEach((v) => document.documentElement.style.removeProperty(v));
    land?.remove(); land = null;
    document.getElementById('ev-banner')?.remove();
    document.querySelectorAll('.ev-garland, .ev-drift, .ev-scene, .ev-logo').forEach((n) => {
      if (n.classList.contains('ev-logo')) { const img = n.querySelector('.logo-mark'); if (img) n.replaceWith(img); else n.remove(); } else n.remove();
    });
  }
  function afterSide() {
    const img = document.querySelector('#side .logo-mark');
    if (img && !img.parentElement.classList.contains('ev-logo')) {
      const w = document.createElement('div'); w.className = 'ev-logo';
      img.replaceWith(w); w.append(img); w.insertAdjacentHTML('beforeend', HAT);
    }
  }
  function afterRender(view) {
    if (view !== 'home') return;
    const v = document.querySelector('#view .view'); if (!v) return;
    if (!document.getElementById('ev-banner')) {
      const b = document.createElement('div'); b.id = 'ev-banner'; b.className = 'ev-banner';
      const ub = document.getElementById('updatebox'); if (ub) ub.after(b); else v.prepend(b);
    }
    drawBanner();
    if (!COSM.eco) api('coins:refresh').then((m) => { if (m) { COSM.eco = m; drawBanner(); } }).catch(() => {});
    const hero = v.querySelector('.hero');
    if (hero && !hero.querySelector('.ev-garland')) {
      hero.insertAdjacentHTML('afterbegin', '<div class="ev-garland"></div>');
      hero.insertAdjacentHTML('beforeend', '<div class="ev-drift"><canvas></canvas></div>');
      paintDrift();
    }
    paintHeroScene();
  }
  async function act(name) {
    if (name === 'claim') { await guard(() => api('coins:claim', 'ev:' + EVENT)); }
    else if (name === 'shop') go('cosmetics');
  }
  EP.define('advent', { mount, unmount, afterSide, afterRender, onCoins: drawBanner, act });
})();
