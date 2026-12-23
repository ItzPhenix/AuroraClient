(() => {
  ICON.crop = '<path d="M6 2v14a2 2 0 002 2h14"/><path d="M2 6h14a2 2 0 012 2v14"/>';
  ICON.cursor = '<path d="M5 3l14 8-6 2-2 6z"/>';
  ICON.text = '<path d="M5 6V4h14v2M12 4v16M9 20h6"/>';
  ICON.arrow = '<path d="M5 19L19 5M10 5h9v9"/>';
  ICON.square = '<rect x="4" y="5" width="16" height="14" rx="2"/>';
  ICON.pen = '<path d="M3 17c3-6 5-9 7-8s-3 8 0 9 4-6 6-6 1 4 5 3"/>';
  ICON.pixel = '<rect x="4" y="4" width="16" height="16" rx="2"/><path d="M4 12h16M12 4v16M8 4v4H4M16 20v-4h4"/>';
  ICON.sliders = '<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>';
  ICON.undo = '<path d="M9 14L4 9l5-5"/><path d="M4 9h10a6 6 0 010 12h-3"/>';
  ICON.redo = '<path d="M15 14l5-5-5-5"/><path d="M20 9H10a6 6 0 000 12h3"/>';

  const COLS = ['#ffffff', '#ef4444', '#facc15', '#34d399', '#22d3ee', '#8b5cf6', '#f472b6', '#111827'];
  const LOOKS = {
    none: {},
    vivid: { css: 'saturate(1.4) contrast(1.07)' },
    warm: { css: 'saturate(1.1)', tint: ['#ff9a3c', 'soft-light', 0.42] },
    cold: { css: 'saturate(.95) contrast(1.04)', tint: ['#3b82f6', 'soft-light', 0.42] },
    cinema: { css: 'contrast(1.14) saturate(.82)', tint: ['#0e7490', 'soft-light', 0.3], dark: 0.55 },
    mono: { css: 'grayscale(1) contrast(1.1)' },
    faded: { css: 'contrast(.84) brightness(1.08) saturate(.78)' },
    night: { css: 'brightness(.7) saturate(.85)', tint: ['#1e3a8a', 'soft-light', 0.6], dark: 0.35 },
  };
  const lookNames = () => ({ none: Tx('Original'), vivid: Tx('Lebendig'), warm: Tx('Warm'), cold: Tx('Kalt'), cinema: Tx('Kino'), mono: Tx('Schwarzweiß'), faded: Tx('Verblasst'), night: Tx('Nacht') });
  const tools = () => [['select', 'cursor', Tx('Auswählen')], ['crop', 'crop', Tx('Zuschneiden')], ['look', 'sliders', Tx('Filter')], ['text', 'text', Tx('Text')], ['arrow', 'arrow', Tx('Pfeil')], ['rect', 'square', Tx('Rahmen')], ['pen', 'pen', Tx('Stift')], ['pix', 'pixel', Tx('Verpixeln')]];
  const RATIOS = { free: 0, '16:9': 16 / 9, '4:3': 4 / 3, '1:1': 1, '9:16': 9 / 16 };
  const DRAW = ['arrow', 'rect', 'pix', 'pen', 'text'];
  const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
  const copy = (o) => JSON.parse(JSON.stringify(o));
  let E = null;

  const unit = () => Math.max(E.W, E.H) / 1000;
  const lineOf = (o) => o.s * 0.55 * unit();
  const fontOf = (o) => `700 ${(o.s * 5 * unit()).toFixed(2)}px "Segoe UI Variable Text", "Segoe UI", system-ui, sans-serif`;

  function applyLook(ctx, src, w, h, d) {
    const l = LOOKS[d.look] || {};
    ctx.save();
    ctx.filter = `${l.css || ''} brightness(${d.adj.b / 100}) contrast(${d.adj.c / 100}) saturate(${d.adj.s / 100})`.trim();
    ctx.drawImage(src, 0, 0, w, h);
    ctx.filter = 'none';
    if (l.tint) {
      ctx.globalCompositeOperation = l.tint[1];
      ctx.globalAlpha = l.tint[2];
      ctx.fillStyle = l.tint[0];
      ctx.fillRect(0, 0, w, h);
      ctx.globalCompositeOperation = 'source-over';
      ctx.globalAlpha = 1;
    }
    if (l.dark) {
      const g = ctx.createRadialGradient(w / 2, h / 2, Math.min(w, h) * 0.35, w / 2, h / 2, Math.hypot(w, h) / 2);
      g.addColorStop(0, 'rgba(0,0,0,0)');
      g.addColorStop(1, `rgba(0,0,0,${l.dark})`);
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, w, h);
    }
    ctx.restore();
  }

  function base() {
    const key = JSON.stringify([E.d.look, E.d.adj]);
    if (E.baseKey !== key) {
      E.baseKey = key;
      const ctx = E.base.getContext('2d');
      ctx.clearRect(0, 0, E.W, E.H);
      applyLook(ctx, E.img, E.W, E.H, E.d);
    }
    return E.base;
  }

  const boxOf = (o) => ({ x: Math.min(o.a[0], o.b[0]), y: Math.min(o.a[1], o.b[1]), w: Math.abs(o.a[0] - o.b[0]), h: Math.abs(o.a[1] - o.b[1]) });
  function textBox(o) {
    const ctx = E.meter;
    ctx.font = fontOf(o);
    const lines = String(o.text || ' ').split('\n');
    const lh = o.s * 6 * unit();
    return { x: o.a[0], y: o.a[1], w: Math.max(...lines.map((l) => ctx.measureText(l || ' ').width)), h: lh * lines.length, lh, lines };
  }

  function drawObj(ctx, o) {
    ctx.save();
    ctx.strokeStyle = ctx.fillStyle = o.c;
    ctx.lineWidth = lineOf(o);
    ctx.lineCap = ctx.lineJoin = 'round';
    if (o.t === 'pix') {
      const full = boxOf(o);
      const x = clamp(Math.round(full.x), 0, E.W), y = clamp(Math.round(full.y), 0, E.H);
      const w = clamp(Math.round(full.x + full.w), 0, E.W) - x, h = clamp(Math.round(full.y + full.h), 0, E.H) - y;
      if (w > 0 && h > 0) {
        const n = Math.max(6, o.s * 2.4 * unit());
        const cw = Math.max(1, Math.round(w / n)), ch = Math.max(1, Math.round(h / n));
        const t = E.tmp;
        t.width = cw;
        t.height = ch;
        const tc = t.getContext('2d');
        tc.imageSmoothingQuality = 'high';
        tc.drawImage(base(), x, y, w, h, 0, 0, cw, ch);
        ctx.imageSmoothingEnabled = false;
        ctx.drawImage(t, 0, 0, cw, ch, x, y, w, h);
      }
    } else if (o.t === 'rect') {
      const r = boxOf(o);
      ctx.beginPath();
      ctx.roundRect(r.x, r.y, r.w, r.h, Math.min(lineOf(o) * 1.5, r.w / 2, r.h / 2));
      ctx.stroke();
    } else if (o.t === 'pen') {
      ctx.beginPath();
      o.p.forEach(([x, y], i) => { if (!i) ctx.moveTo(x, y); else { const [px, py] = o.p[i - 1]; ctx.quadraticCurveTo(px, py, (px + x) / 2, (py + y) / 2); } });
      const end = o.p[o.p.length - 1];
      ctx.lineTo(end[0], end[1]);
      ctx.stroke();
    } else if (o.t === 'arrow') {
      const dx = o.b[0] - o.a[0], dy = o.b[1] - o.a[1], len = Math.hypot(dx, dy) || 1;
      const ux = dx / len, uy = dy / len, head = Math.min(lineOf(o) * 4.2, len);
      const bx = o.b[0] - ux * head, by = o.b[1] - uy * head;
      ctx.beginPath();
      ctx.moveTo(o.a[0], o.a[1]);
      ctx.lineTo(bx + ux * head * 0.3, by + uy * head * 0.3);
      ctx.stroke();
      ctx.lineWidth = lineOf(o) * 0.5;
      ctx.beginPath();
      ctx.moveTo(o.b[0], o.b[1]);
      ctx.lineTo(bx - uy * head * 0.55, by + ux * head * 0.55);
      ctx.lineTo(bx + uy * head * 0.55, by - ux * head * 0.55);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    } else if (o.t === 'text') {
      const r = textBox(o);
      ctx.font = fontOf(o);
      ctx.textBaseline = 'middle';
      ctx.strokeStyle = o.c === '#111827' ? 'rgba(255,255,255,.85)' : 'rgba(5,7,16,.8)';
      ctx.lineWidth = o.s * 0.8 * unit();
      r.lines.forEach((l, i) => { const y = r.y + r.lh * (i + 0.5); ctx.strokeText(l, r.x, y); ctx.fillText(l, r.x, y); });
    }
    ctx.restore();
  }

  const objBox = (o) => {
    if (o.t === 'text') return textBox(o);
    if (o.t !== 'pen') return boxOf(o);
    const xs = o.p.map((p) => p[0]), ys = o.p.map((p) => p[1]);
    return { x: Math.min(...xs), y: Math.min(...ys), w: Math.max(...xs) - Math.min(...xs), h: Math.max(...ys) - Math.min(...ys) };
  };
  const viewRect = () => (E.tool === 'crop' ? { x: 0, y: 0, w: E.W, h: E.H } : E.d.crop);

  function scene(ctx, v, k) {
    ctx.setTransform(k, 0, 0, k, -v.x * k, -v.y * k);
    ctx.imageSmoothingQuality = 'high';
    ctx.drawImage(base(), 0, 0);
    for (const o of E.d.objs) if (o.t === 'pix') drawObj(ctx, o);
    for (const o of E.d.objs) if (o.t !== 'pix') drawObj(ctx, o);
  }

  function paint() {
    if (!E || E.raf) return;
    E.raf = requestAnimationFrame(() => {
      if (!E) return;
      E.raf = 0;
      const st = $('.sed-stage', E.root), cv = E.cv, v = viewRect();
      const pad = 24, aw = st.clientWidth - pad * 2, ah = st.clientHeight - pad * 2;
      const fit = Math.min(aw / v.w, ah / v.h);
      const dpr = devicePixelRatio || 1;
      const w = Math.max(1, Math.round(v.w * fit)), h = Math.max(1, Math.round(v.h * fit));
      cv.style.width = w + 'px';
      cv.style.height = h + 'px';
      cv.width = Math.round(w * dpr);
      cv.height = Math.round(h * dpr);
      E.k = fit;
      const ctx = cv.getContext('2d');
      const k = cv.width / v.w, px = 1 / fit;
      scene(ctx, v, k);
      if (E.tool === 'crop') {
        const c = E.d.crop;
        ctx.fillStyle = 'rgba(4,6,14,.62)';
        ctx.beginPath();
        ctx.rect(0, 0, E.W, E.H);
        ctx.rect(c.x, c.y, c.w, c.h);
        ctx.fill('evenodd');
        ctx.strokeStyle = 'rgba(255,255,255,.28)';
        ctx.lineWidth = px;
        ctx.beginPath();
        for (const t of [1 / 3, 2 / 3]) { ctx.moveTo(c.x + c.w * t, c.y); ctx.lineTo(c.x + c.w * t, c.y + c.h); ctx.moveTo(c.x, c.y + c.h * t); ctx.lineTo(c.x + c.w, c.y + c.h * t); }
        ctx.stroke();
        ctx.strokeStyle = '#fff';
        ctx.lineWidth = 1.5 * px;
        ctx.strokeRect(c.x, c.y, c.w, c.h);
        ctx.fillStyle = '#fff';
        for (const [hx, hy] of cropHandles(c)) { ctx.beginPath(); ctx.arc(hx, hy, 5.5 * px, 0, 7); ctx.fill(); }
      }
      const o = E.d.objs[E.sel];
      if (o && E.tool !== 'crop') {
        const r = objBox(o), m = 7 * px;
        ctx.strokeStyle = 'rgba(255,255,255,.9)';
        ctx.lineWidth = 1.5 * px;
        ctx.setLineDash([6 * px, 5 * px]);
        ctx.strokeRect(r.x - m, r.y - m, r.w + m * 2, r.h + m * 2);
        ctx.setLineDash([]);
        if (o.b) for (const p of [o.a, o.b]) { ctx.fillStyle = '#fff'; ctx.beginPath(); ctx.arc(p[0], p[1], 6 * px, 0, 7); ctx.fill(); }
      }
    });
  }

  const cropHandles = (c) => [[c.x, c.y], [c.x + c.w / 2, c.y], [c.x + c.w, c.y], [c.x + c.w, c.y + c.h / 2], [c.x + c.w, c.y + c.h], [c.x + c.w / 2, c.y + c.h], [c.x, c.y + c.h], [c.x, c.y + c.h / 2]];
  const HANDLE = [[-1, -1], [0, -1], [1, -1], [1, 0], [1, 1], [0, 1], [-1, 1], [-1, 0]];
  const CURSOR = ['nwse', 'ns', 'nesw', 'ew', 'nwse', 'ns', 'nesw', 'ew'];

  function at(e) {
    const r = E.cv.getBoundingClientRect(), v = viewRect();
    return [v.x + (e.clientX - r.left) / r.width * v.w, v.y + (e.clientY - r.top) / r.height * v.h];
  }
  function segDist(p, a, b) {
    const dx = b[0] - a[0], dy = b[1] - a[1], l = dx * dx + dy * dy;
    const t = l ? clamp(((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / l, 0, 1) : 0;
    return Math.hypot(p[0] - a[0] - t * dx, p[1] - a[1] - t * dy);
  }
  function hit(p, only) {
    const m = 8 / E.k;
    for (let i = E.d.objs.length - 1; i >= 0; i--) {
      const o = E.d.objs[i];
      if (only && o.t !== only) continue;
      const w = lineOf(o) / 2 + m;
      if (o.t === 'arrow') { if (segDist(p, o.a, o.b) < w) return i; continue; }
      if (o.t === 'pen') { if (o.p.some((q, j) => segDist(p, o.p[Math.max(0, j - 1)], q) < w)) return i; continue; }
      const r = objBox(o);
      if (p[0] > r.x - m && p[0] < r.x + r.w + m && p[1] > r.y - m && p[1] < r.y + r.h + m) return i;
    }
    return -1;
  }
  const cropHit = (p) => cropHandles(E.d.crop).findIndex((h) => Math.hypot(h[0] - p[0], h[1] - p[1]) < 14 / E.k);

  function dragCrop(c0, i, dx, dy) {
    const r = RATIOS[E.ratio], min = Math.max(16, 32 / E.k);
    if (i < 0) return { ...c0, x: clamp(c0.x + dx, 0, E.W - c0.w), y: clamp(c0.y + dy, 0, E.H - c0.h) };
    const [hx, hy] = HANDLE[i];
    let l = c0.x, t = c0.y, rr = c0.x + c0.w, b = c0.y + c0.h;
    if (hx < 0) l = clamp(l + dx, 0, rr - min);
    if (hx > 0) rr = clamp(rr + dx, l + min, E.W);
    if (hy < 0) t = clamp(t + dy, 0, b - min);
    if (hy > 0) b = clamp(b + dy, t + min, E.H);
    let w = rr - l, h = b - t;
    if (r) {
      const maxW = hx < 0 ? rr : hx > 0 ? E.W - l : 2 * Math.min(c0.x + c0.w / 2, E.W - c0.x - c0.w / 2);
      const maxH = hy < 0 ? b : hy > 0 ? E.H - t : 2 * Math.min(c0.y + c0.h / 2, E.H - c0.y - c0.h / 2);
      if (!hx) w = h * r; else if (!hy) h = w / r; else if (w / h > r) h = w / r; else w = h * r;
      const f = Math.min(1, maxW / w, maxH / h);
      w *= f;
      h *= f;
      l = hx < 0 ? rr - w : hx > 0 ? l : c0.x + c0.w / 2 - w / 2;
      t = hy < 0 ? b - h : hy > 0 ? t : c0.y + c0.h / 2 - h / 2;
    }
    return { x: l, y: t, w, h };
  }

  function down(e) {
    if (e.button) return;
    const p = at(e);
    const st = { p, moved: false };
    if (E.tool === 'crop') {
      const i = cropHit(p), c = E.d.crop;
      if (i < 0 && !(p[0] > c.x && p[0] < c.x + c.w && p[1] > c.y && p[1] < c.y + c.h)) return;
      st.crop = { ...c };
      st.i = i;
    } else {
      const o = E.d.objs[E.sel];
      const grip = o?.b && E.tool !== 'pen' ? ['a', 'b'].find((k) => Math.hypot(o[k][0] - p[0], o[k][1] - p[1]) < 12 / E.k) : null;
      const i = E.tool === 'select' || E.tool === 'look' ? hit(p) : E.tool === 'text' ? hit(p, 'text') : -1;
      if (grip) { st.grip = grip; st.o = o; } else if (i >= 0) { E.sel = i; st.o = E.d.objs[i]; st.from = copy(st.o); } else if (DRAW.includes(E.tool)) {
        const n = { t: E.tool, c: E.color, s: E.size };
        if (n.t === 'pen') n.p = [p];
        else if (n.t === 'text') { n.a = p; n.text = Tx('Text'); n.a = [p[0], p[1] - n.s * 3 * unit()]; } else { n.a = p; n.b = [...p]; }
        E.d.objs.push(n);
        E.sel = E.d.objs.length - 1;
        st.o = n;
        st.fresh = true;
        st.from = copy(n);
      } else E.sel = -1;
      if (st.o) { E.color = st.o.c; E.size = st.o.s; }
    }
    E.drag = st;
    E.cv.setPointerCapture(e.pointerId);
    panel();
    paint();
  }

  function move(e) {
    const p = at(e), st = E.drag;
    if (!st) {
      let c = 'crosshair';
      if (E.tool === 'crop') { const i = cropHit(p); c = i >= 0 ? CURSOR[i] + '-resize' : 'move'; } else if (E.tool === 'select' || E.tool === 'look') c = hit(p) >= 0 ? 'move' : 'default';
      else if (E.tool === 'text') c = hit(p, 'text') >= 0 ? 'move' : 'text';
      E.cv.style.cursor = c;
      return;
    }
    const dx = p[0] - st.p[0], dy = p[1] - st.p[1];
    if (Math.hypot(dx, dy) * E.k > 3) st.moved = true;
    if (!st.moved) return;
    if (st.crop) E.d.crop = dragCrop(st.crop, st.i, dx, dy);
    else if (st.grip) st.o[st.grip] = p;
    else if (st.fresh && st.o.t === 'pen') st.o.p.push(p);
    else if (st.fresh && st.o.b) st.o.b = p;
    else if (st.o) {
      const s = (q) => [q[0] + dx, q[1] + dy];
      if (st.from.a) st.o.a = s(st.from.a);
      if (st.from.b) st.o.b = s(st.from.b);
      if (st.from.p) st.o.p = st.from.p.map(s);
    }
    paint();
  }

  function up() {
    const st = E.drag;
    E.drag = null;
    if (!st) return;
    if (st.crop) E.d.crop = roundCrop(E.d.crop);
    if (st.fresh && !st.moved && st.o.t !== 'text') { E.d.objs.pop(); E.sel = -1; } else if (st.moved || st.fresh) commit();
    panel();
    paint();
    if (st.o?.t === 'text') { const f = $('#sed-text'); if (f) { f.focus(); if (st.fresh) f.select(); } }
  }

  function roundCrop(c) {
    const w = clamp(Math.round(c.w), 1, E.W), h = clamp(Math.round(c.h), 1, E.H);
    return { x: clamp(Math.round(c.x), 0, E.W - w), y: clamp(Math.round(c.y), 0, E.H - h), w, h };
  }
  function setRatio(id) {
    E.ratio = id;
    const r = RATIOS[id], c = E.d.crop;
    if (r) {
      let w = c.w, h = c.w / r;
      if (h > c.h) { h = c.h; w = h * r; }
      E.d.crop = roundCrop({ x: c.x + (c.w - w) / 2, y: c.y + (c.h - h) / 2, w, h });
      commit();
    }
  }

  function commit() {
    const j = JSON.stringify(E.d);
    if (j === E.hist[E.at]) return;
    E.hist.length = E.at + 1;
    E.hist.push(j);
    if (E.hist.length > 80) E.hist.shift();
    E.at = E.hist.length - 1;
    marks();
  }
  function step(n) {
    const to = E.at + n;
    if (E.drag || to < 0 || to >= E.hist.length) return;
    E.at = to;
    E.d = JSON.parse(E.hist[to]);
    E.sel = -1;
    marks();
    panel();
    paint();
  }
  function remove() {
    if (E.sel < 0) return;
    E.d.objs.splice(E.sel, 1);
    E.sel = -1;
    commit();
    panel();
    paint();
  }
  const dirty = () => E.hist[E.at] !== E.saved;
  function marks() {
    $('#sed-undo').disabled = E.at <= 0;
    $('#sed-redo').disabled = E.at >= E.hist.length - 1;
  }

  const slider = (id, label, v, min, max) => `<label class="sed-sl"><span>${label}<em id="${id}-v">${v}</em></span><input type="range" id="${id}" min="${min}" max="${max}" value="${v}"></label>`;

  function panel() {
    const box = $('.sed-panel', E.root), o = E.d.objs[E.sel];
    $$('.sed-tool', E.root).forEach((b) => { b.classList.toggle('on', b.dataset.t === E.tool); b.setAttribute('aria-pressed', b.dataset.t === E.tool); });
    let h = '';
    if (E.tool === 'crop') {
      const c = E.d.crop;
      h = `<h3>${Tx('Zuschneiden')}</h3><div class="sed-chips">${Object.keys(RATIOS).map((r) => `<button class="chip ${E.ratio === r ? 'on' : ''}" data-ratio="${r}">${r === 'free' ? Tx('Frei') : r}</button>`).join('')}</div>
        <p class="sub">${Math.round(c.w)} × ${Math.round(c.h)}</p>
        <button class="btn sm" id="sed-full">${Tx('Ganzes Bild')}</button>`;
    } else if (E.tool === 'look') {
      const names = lookNames();
      h = `<h3>${Tx('Filter')}</h3><div class="sed-looks">${Object.keys(LOOKS).map((k) => `<button class="${E.d.look === k ? 'on' : ''}" data-look="${k}"><canvas width="116" height="66"></canvas><span>${names[k]}</span></button>`).join('')}</div>
        ${slider('sed-b', Tx('Helligkeit'), E.d.adj.b, 50, 150)}${slider('sed-c', Tx('Kontrast'), E.d.adj.c, 50, 150)}${slider('sed-s', Tx('Sättigung'), E.d.adj.s, 0, 200)}`;
    } else {
      const kind = o?.t || E.tool;
      const label = Object.fromEntries(tools().map(([id, , l]) => [id, l]));
      h = `<h3>${label[kind]}</h3>`;
      if (kind === 'select') h += `<p class="sub">${Tx('Klick auf ein Element, um es zu verschieben, zu ändern oder zu löschen.')}</p>`;
      else {
        if (o?.t === 'text') h += `<textarea id="sed-text" rows="2" maxlength="300" spellcheck="false">${esc(o.text)}</textarea>`;
        else if (kind === 'text') h += `<p class="sub">${Tx('Klick ins Bild, um dort Text einzufügen.')}</p>`;
        else if (!o) h += `<p class="sub">${kind === 'pix' ? Tx('Zieh über Namen oder Koordinaten, die niemand sehen soll.') : Tx('Zieh mit der Maus im Bild.')}</p>`;
        if (kind !== 'pix') h += `<div class="swatches">${COLS.map((c) => `<i data-col="${c}" class="${E.color === c ? 'on' : ''}" style="background:${c}"></i>`).join('')}</div>`;
        h += slider('sed-size', Tx('Größe'), E.size, 3, 30);
        if (o) h += `<button class="btn sm danger" id="sed-del">${icon('trash', 14)} ${Tx('Löschen')}</button>`;
      }
    }
    box.innerHTML = h;
    $$('[data-look]', box).forEach((b) => applyLook($('canvas', b).getContext('2d'), E.thumb, 116, 66, { look: b.dataset.look, adj: { b: 100, c: 100, s: 100 } }));
  }

  function onPanel(e) {
    const el = e.target.closest('button, i[data-col]');
    if (!el) return;
    if (el.dataset.ratio) { setRatio(el.dataset.ratio); panel(); paint(); }
    if (el.id === 'sed-full') { E.ratio = 'free'; E.d.crop = { x: 0, y: 0, w: E.W, h: E.H }; commit(); panel(); paint(); }
    if (el.dataset.look) { E.d.look = el.dataset.look; commit(); $$('[data-look]', E.root).forEach((b) => b.classList.toggle('on', b === el)); paint(); }
    if (el.dataset.col) {
      E.color = el.dataset.col;
      const o = E.d.objs[E.sel];
      if (o) { o.c = E.color; commit(); }
      $$('[data-col]', E.root).forEach((b) => b.classList.toggle('on', b === el));
      paint();
    }
    if (el.id === 'sed-del') remove();
  }
  function onInput(e) {
    const { id, value } = e.target, o = E.d.objs[E.sel];
    if (id === 'sed-text' && o) o.text = value;
    else if (id === 'sed-size') { E.size = +value; if (o) o.s = E.size; } else if (/^sed-[bcs]$/.test(id)) E.d.adj[id.slice(4)] = +value;
    else return;
    const v = $(`#${id}-v`);
    if (v) v.textContent = value;
    paint();
  }

  function pick(tool) {
    if (E.drag) return;
    E.tool = tool;
    if (tool !== 'select') E.sel = -1;
    panel();
    paint();
  }

  async function bytes() {
    const c = E.d.crop, out = document.createElement('canvas');
    out.width = c.w;
    out.height = c.h;
    scene(out.getContext('2d'), c, 1);
    const blob = await new Promise((r) => out.toBlob(r, 'image/png'));
    if (!blob) throw new Error(Tx('Bild konnte nicht erstellt werden'));
    return new Uint8Array(await blob.arrayBuffer());
  }

  async function save(btn) {
    const { pid, name } = E;
    commit();
    btn.disabled = true;
    const made = await guard(async () => api('screens:save', pid, name, await bytes()));
    if (!E) return;
    btn.disabled = false;
    if (!made) return;
    E.saved = E.hist[E.at];
    shut();
    toast(Tx`Gespeichert als ${made}`, 'ok');
    if (S.view === 'gallery' || S.view === 'home') go(S.view);
  }

  function shut() {
    if (!E) return;
    cancelAnimationFrame(E.raf);
    E.ro.disconnect();
    removeEventListener('keydown', keys, true);
    E.img.close();
    window.Motion.leaveMenu(E.root);
    E = null;
  }
  async function leave() {
    if (!E) return;
    commit();
    if (dirty()) {
      openModal(`<h1>${Tx('Änderungen verwerfen?')}</h1><p class="sub">${Tx('Dein Original bleibt in jedem Fall unverändert.')}</p><div class="foot"><button class="btn" id="sed-stay">${Tx('Weiter bearbeiten')}</button><button class="btn danger" id="sed-drop">${Tx('Verwerfen')}</button></div>`);
      $('#sed-stay').onclick = closeModal;
      $('#sed-drop').onclick = () => { closeModal(); shut(); };
      return;
    }
    shut();
  }

  function keys(e) {
    if (!E || $('#modal').classList.contains('open')) return;
    const typing = e.target.matches?.('textarea, input[type=text]');
    const mod = e.ctrlKey || e.metaKey, k = e.key.toLowerCase();
    if (k === 'escape') { if (E.sel >= 0) { commit(); E.sel = -1; panel(); paint(); } else leave(); } else if (mod && k === 's') save($('#sed-save'));
    else if (typing) return;
    else if (mod && k === 'z') step(e.shiftKey ? 1 : -1);
    else if (mod && k === 'y') step(1);
    else if (mod && k === 'c') $('#sed-copy').click();
    else if ((k === 'delete' || k === 'backspace') && E.sel >= 0) remove();
    else return;
    e.preventDefault();
    e.stopPropagation();
  }

  async function open(pid, name) {
    if (E) return;
    const data = await guard(() => api('screens:read', pid, name));
    if (!data || E) return;
    const img = await createImageBitmap(new Blob([data])).catch(() => null);
    if (!img) { toast(Tx('Bild konnte nicht gelesen werden'), 'err'); return; }
    if (E) { img.close(); return; }
    closeModal();
    const W = img.width, H = img.height;
    const root = document.createElement('div');
    root.className = 'sed';
    root.innerHTML = `<div class="sed-box" role="dialog" aria-modal="true" aria-label="${Tx('Screenshot bearbeiten')}">
      <header><div class="sed-tools">${tools().map(([id, ic, l]) => `<button class="sed-tool" data-t="${id}">${icon(ic, 18)}<span>${l}</span></button>`).join('')}</div>
        <div class="sed-acts"><button class="btn sm ghost" id="sed-undo" title="${Tx('Rückgängig')} (${Tx('Strg')}+Z)">${icon('undo', 16)}</button><button class="btn sm ghost" id="sed-redo" title="${Tx('Wiederholen')} (${Tx('Strg')}+Y)">${icon('redo', 16)}</button></div></header>
      <div class="sed-main"><div class="sed-stage"><canvas></canvas></div><aside class="sed-panel"></aside></div>
      <footer><span class="sub">${esc(name)}</span><button class="btn" id="sed-x">${Tx('Schließen')}</button><button class="btn" id="sed-copy">${icon('copy', 15)} ${Tx('Kopieren')}</button><button class="btn pri" id="sed-save">${icon('check', 15)} ${Tx('Als neues Bild speichern')}</button></footer></div>`;
    const canvas = (w, h) => Object.assign(document.createElement('canvas'), { width: w, height: h });
    const thumb = canvas(116, 66), s = Math.max(116 / W, 66 / H);
    const tc = thumb.getContext('2d');
    tc.imageSmoothingQuality = 'high';
    tc.drawImage(img, (116 - W * s) / 2, (66 - H * s) / 2, W * s, H * s);
    E = { pid, name, img, W, H, root, cv: $('canvas', root), base: canvas(W, H), tmp: canvas(1, 1), meter: canvas(1, 1).getContext('2d'), thumb, tool: 'crop', ratio: 'free', color: '#ef4444', size: 10, sel: -1, k: 1, raf: 0, drag: null, d: { crop: { x: 0, y: 0, w: W, h: H }, look: 'none', adj: { b: 100, c: 100, s: 100 }, objs: [] } };
    E.hist = [JSON.stringify(E.d)];
    E.at = 0;
    E.saved = E.hist[0];
    document.body.append(root);
    E.cv.addEventListener('pointerdown', down);
    E.cv.addEventListener('pointermove', move);
    E.cv.addEventListener('pointerup', up);
    E.cv.addEventListener('pointercancel', up);
    $('.sed-tools', root).addEventListener('click', (e) => { const b = e.target.closest('.sed-tool'); if (b) pick(b.dataset.t); });
    const pn = $('.sed-panel', root);
    pn.addEventListener('click', onPanel);
    pn.addEventListener('input', onInput);
    pn.addEventListener('change', commit);
    $('#sed-undo').onclick = () => step(-1);
    $('#sed-redo').onclick = () => step(1);
    $('#sed-x').onclick = leave;
    $('#sed-copy').onclick = () => guard(async () => api('screens:copyData', await bytes()), Tx('Bild in die Zwischenablage kopiert'));
    $('#sed-save').onclick = (e) => save(e.currentTarget);
    E.ro = new ResizeObserver(paint);
    E.ro.observe($('.sed-stage', root));
    addEventListener('keydown', keys, true);
    marks();
    panel();
    paint();
  }

  actions['shot-edit'] = (el) => open(cur().id, el.dataset.name);
  window.ShotEdit = { open, isOpen: () => !!E, state: () => E };
})();
