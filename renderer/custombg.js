(() => {
  let B = { on: false, file: '', url: '', kind: '', name: '', blur: 0, bright: 80, auto: false, accent: null };
  let box = null;
  let media = null;
  let busy = false;
  let peek = 0;

  const calmMotion = matchMedia('(prefers-reduced-motion: reduce)');
  const inSettings = () => S.view === 'settings' && SET.tab === 'look';
  const redraw = () => { if (inSettings()) go('settings'); };

  function look() {
    if (!box) return;
    box.style.setProperty('--cbg-blur', B.blur + 'px');
    box.style.setProperty('--cbg-bright', String(B.bright / 100));
    box.classList.toggle('plain', !B.blur && B.bright === 100);
  }

  function playState() {
    if (media?.tagName !== 'VIDEO') return;
    const stop = document.hidden || calmMotion.matches || anyGame();
    if (stop && !media.paused) media.pause();
    if (!stop && media.paused) media.play().catch(() => {});
  }

  function element(kind, url) {
    const el = document.createElement(kind === 'video' ? 'video' : 'img');
    if (kind === 'video') { el.muted = true; el.loop = true; el.playsInline = true; el.preload = 'auto'; el.disablePictureInPicture = true; }
    else { el.alt = ''; el.decoding = 'async'; }
    el.src = url;
    return el;
  }

  function show() {
    document.documentElement.classList.toggle('cbg-on', B.on);
    window.WinterBg?.hold(B.on);
    if (!B.on) {
      if (media?.tagName === 'VIDEO') { media.pause(); media.removeAttribute('src'); media.load(); }
      box?.querySelector('.cbg-box').replaceChildren();
      media = null;
      return;
    }
    if (!box) {
      box = document.createElement('div');
      box.className = 'cbg';
      box.setAttribute('aria-hidden', 'true');
      box.innerHTML = '<div class="cbg-box"></div><div class="wbg-shade"></div>';
      document.body.insertBefore(box, document.querySelector('.app'));
    }
    look();
    if (media?.dataset.file !== B.file) {
      const old = media;
      media = element(B.kind, B.url);
      media.dataset.file = B.file;
      media.onerror = () => { if (media?.dataset.file === B.file) fail(); };
      if (old?.tagName === 'VIDEO') { old.pause(); old.removeAttribute('src'); old.load(); }
      box.querySelector('.cbg-box').replaceChildren(media);
    }
    playState();
  }

  function fail() {
    B = { ...B, on: false };
    show();
    tint();
    redraw();
    toast(Tx('Dein Hintergrund lässt sich nicht mehr öffnen.'), 'err');
  }

  const tint = () => applyTheme(curTheme());

  async function save(patch) {
    B = await api('bg:set', patch);
    show();
    tint();
    redraw();
  }

  function probe(kind, url) {
    return new Promise((res) => {
      const el = element(kind, url);
      const end = (ok) => { clearTimeout(t); el.onerror = el.onload = el.onloadeddata = null; if (kind === 'video') { el.removeAttribute('src'); el.load(); } res(ok); };
      const t = setTimeout(() => end(false), 15000);
      el.onerror = () => end(false);
      if (kind === 'video') el.onloadeddata = () => end(el.videoWidth > 0);
      else el.onload = () => end(el.naturalWidth > 0);
    });
  }

  async function picture(file, kind) {
    const data = await api('bg:read', file);
    if (!data) return null;
    if (kind === 'image') return { src: await createImageBitmap(new Blob([data])), done() {} };
    const url = URL.createObjectURL(new Blob([data], { type: /\.webm$/.test(file) ? 'video/webm' : 'video/mp4' }));
    const v = document.createElement('video');
    v.muted = true;
    v.preload = 'auto';
    const ready = new Promise((res) => { v.onseeked = () => res(true); v.onerror = () => res(false); setTimeout(() => res(false), 8000); });
    v.onloadeddata = () => { v.currentTime = Math.min(2, (v.duration || 0) / 3) + .01; };
    v.src = url;
    const ok = await ready;
    const done = () => { v.removeAttribute('src'); v.load(); URL.revokeObjectURL(url); };
    if (!ok) { done(); return null; }
    return { src: v, done };
  }

  function hsl(r, g, b) {
    r /= 255; g /= 255; b /= 255;
    const mx = Math.max(r, g, b); const mn = Math.min(r, g, b); const d = mx - mn; const l = (mx + mn) / 2;
    if (!d) return [0, 0, l];
    const h = mx === r ? ((g - b) / d + 6) % 6 : mx === g ? (b - r) / d + 2 : (r - g) / d + 4;
    return [h * 60, d / (1 - Math.abs(2 * l - 1)), l];
  }
  function hex(h, s, l) {
    const f = (n) => { const k = (n + h / 30) % 12; const v = l - s * Math.min(l, 1 - l) * Math.max(-1, Math.min(k - 3, 9 - k, 1)); return Math.round(v * 255).toString(16).padStart(2, '0'); };
    return '#' + f(0) + f(8) + f(4);
  }
  const apart = (a, b) => { const d = Math.abs(a - b) % 360; return Math.min(d, 360 - d); };

  function accentOf(px) {
    const N = 36;
    const bins = Array.from({ length: N }, () => ({ w: 0, x: 0, y: 0, s: 0 }));
    let total = 0;
    for (let i = 0; i < px.length; i += 4) {
      if (px[i + 3] < 128) continue;
      const [h, s, l] = hsl(px[i], px[i + 1], px[i + 2]);
      const w = s * (1 - Math.abs(2 * l - 1)) ** .8;
      total += w;
      if (w < .06) continue;
      const b = bins[Math.floor(h / 360 * N) % N];
      const a = h * Math.PI / 180;
      b.w += w; b.x += Math.cos(a) * w; b.y += Math.sin(a) * w; b.s += s * w;
    }
    if (total / (px.length / 4) < .02) return ['#64748b', '#94a3b8'];
    const near = bins.map((b, i) => [bins[(i + N - 1) % N], b, bins[(i + 1) % N]].reduce((o, c) => ({ w: o.w + c.w, x: o.x + c.x, y: o.y + c.y, s: o.s + c.s }), { w: 0, x: 0, y: 0, s: 0 }));
    const read = (g) => ({ h: (Math.atan2(g.y, g.x) * 180 / Math.PI + 360) % 360, s: g.s / g.w, w: g.w });
    const list = near.filter((g) => g.w > 0).map(read).sort((a, b) => b.w - a.w);
    if (!list.length) return ['#64748b', '#94a3b8'];
    const one = list[0];
    const two = list.find((g) => apart(g.h, one.h) >= 40 && g.w >= one.w * .06) || { h: (one.h + 32) % 360, s: one.s };
    const sat = (s) => Math.min(.88, Math.max(.55, s * 1.15));
    return [hex(one.h, sat(one.s), .6), hex(two.h, sat(two.s), .56)];
  }

  async function findAccent(file, kind) {
    const p = await picture(file, kind);
    if (!p) return null;
    try {
      const c = document.createElement('canvas');
      c.width = c.height = 96;
      const g = c.getContext('2d', { willReadFrequently: true });
      g.drawImage(p.src, 0, 0, 96, 96);
      return accentOf(g.getImageData(0, 0, 96, 96).data);
    } finally { p.done(); }
  }

  async function pick() {
    if (busy) return;
    busy = true;
    try {
      const c = await api('bg:pick');
      if (!c) return;
      if (!(await probe(c.kind, c.url))) {
        await api('bg:drop');
        throw new Error(c.kind === 'video' ? Tx('Dieses Video lässt sich nicht abspielen. Am besten geht MP4 (H.264) oder WebM.') : Tx('Dieses Bild lässt sich nicht öffnen.'));
      }
      const accent = await findAccent(c.file, c.kind).catch(() => null);
      await save({ on: true, file: c.file, name: c.name, accent });
      await api('bg:drop');
      toast(Tx('Hintergrund übernommen'), 'ok');
    } finally { busy = false; }
  }

  const mode = () => (B.on ? 'own' : window.WinterBg?.enabled?.() ? window.WinterBg.scene() : 'plain');
  const SCENE_NAMES = { winter: Tx('Winterdorf'), cherry: Tx('Kirschblüten'), ocean: Tx('Ozean'), nether: Tx('Nether'), end: Tx('End') };
  const slider = (k, min, max, val, unit) => `<span class="row" style="flex-wrap:nowrap"><input type="range" data-cbg="${k}" min="${min}" max="${max}" step="1" value="${val}" style="width:190px"><b class="ramv">${val}${unit}</b></span>`;

  function rows() {
    const m = mode();
    const opts = [...Object.entries(SCENE_NAMES), ['own', Tx('Eigenes Bild oder Video')], ['plain', Tx('Ohne Motiv')]];
    let h = srow(Tx('Hintergrund des Launchers'), `${Tx('Bewegte Szenen aus dem Spiel, ein eigenes Bild oder Video, oder ganz ohne Motiv.')}<span class="row" style="flex-wrap:wrap;gap:6px;margin-top:10px">${opts.map(([id, label]) => `<button class="chip ${m === id ? 'on' : ''}" data-act="bg-mode" data-id="${id}">${label}</button>`).join('')}</span>`, '');
    if (m !== 'own') return h;
    h += srow(Tx('Dein Motiv'), `<span class="cbg-name">${esc(B.name)}</span>`, `<span class="row" style="flex-wrap:nowrap"><button class="btn sm" data-act="bg-pick">${icon('image', 14)} ${Tx('Andere wählen')}</button><button class="btn sm ghost" data-act="bg-remove">${Tx('Entfernen')}</button></span>`);
    h += srow(Tx('Unschärfe'), '', slider('blur', 0, 40, B.blur, ' px'));
    h += srow(Tx('Helligkeit'), '', slider('bright', 30, 120, B.bright, ' %'));
    h += srow(Tx('Akzentfarbe aus dem Hintergrund'), Tx('Knöpfe und Markierungen nehmen die kräftigsten Farben deines Motivs an, statt des Farbthemas.'), `<span class="row" style="flex-wrap:nowrap">${B.accent ? `<i class="cbg-sw" style="background:linear-gradient(120deg,${B.accent[0]},${B.accent[1]})"></i>` : ''}${sswitch('bg-accent', B.auto)}</span>`);
    return h;
  }

  Object.assign(actions, {
    'bg-pick': () => guard(pick),
    'bg-mode': (el) => guard(async () => {
      const id = el.dataset.id;
      if (id === mode()) return;
      if (id === 'own') { if (B.file) await save({ on: true }); else await pick(); return; }
      if (id === 'plain') window.WinterBg?.set(false); else window.WinterBg?.setScene(id);
      if (B.on) await save({ on: false }); else redraw();
    }),
    'bg-remove': () => guard(async () => { await save({ on: false, file: '', name: '', accent: null }); await api('bg:drop'); }),
    'bg-accent': () => guard(async () => {
      if (B.auto) return save({ auto: false });
      const accent = B.accent || await findAccent(B.file, B.kind).catch(() => null);
      if (!accent) throw new Error(Tx('Aus dieser Datei lässt sich keine Farbe lesen.'));
      await save({ auto: true, accent });
    }),
  });

  document.addEventListener('input', (e) => {
    const k = e.target.dataset?.cbg;
    if (!k) return;
    B[k] = +e.target.value;
    e.target.nextElementSibling.textContent = B[k] + (k === 'blur' ? ' px' : ' %');
    look();
    clearTimeout(peek);
    document.documentElement.classList.add('cbg-peek');
    peek = setTimeout(() => document.documentElement.classList.remove('cbg-peek'), 1500);
  });
  document.addEventListener('change', (e) => {
    const k = e.target.dataset?.cbg;
    if (k) guard(() => api('bg:set', { [k]: +e.target.value }));
  });
  document.addEventListener('visibilitychange', playState);
  calmMotion.addEventListener('change', playState);
  aurora.on('game-state', () => setTimeout(playState, 0));

  window.CustomBg = {
    rows,
    mode,
    hasSky: () => !B.on && !!window.WinterBg?.enabled?.() && window.WinterBg.hasSky(),
    state: () => B,
    accent: () => (B.on && B.auto && B.accent) || null,
    release: () => { if (B.on && B.auto) { B.auto = false; api('bg:set', { auto: false }).catch(() => {}); } },
    accentOf,
  };

  api('bg:get').then((b) => { B = b; if (B.on) { show(); tint(); redraw(); } }).catch(() => {});
})();
