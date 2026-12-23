(() => {
  const KEY = 'aurora-liquid';
  const SEL = '.btn, .card, .scard, .hcard, .home .hero, .subnav, .dialog, .pill, .rail .nav, .cs-card, .dd, .ddmenu, .popmenu';
  const NS = 'http://www.w3.org/2000/svg';
  const made = new Map();
  let svg = null;
  let on = false;
  let mo = null;
  let ro = null;
  const tracked = new Set();

  const get = () => { try { return localStorage.getItem(KEY) !== 'off'; } catch { return true; } };

  function host() {
    if (svg) return svg;
    svg = document.createElementNS(NS, 'svg');
    svg.setAttribute('width', '0');
    svg.setAttribute('height', '0');
    svg.setAttribute('aria-hidden', 'true');
    svg.style.position = 'absolute';
    svg.style.pointerEvents = 'none';
    svg.appendChild(document.createElementNS(NS, 'defs'));
    document.body.appendChild(svg);
    return svg;
  }

  function lensMap(w, h, r, bez) {
    const k = 0.5;
    const cw = Math.max(2, Math.round(w * k)), ch = Math.max(2, Math.round(h * k));
    const c = document.createElement('canvas');
    c.width = cw;
    c.height = ch;
    const ctx = c.getContext('2d');
    const img = ctx.createImageData(cw, ch);
    const d = img.data;
    const hw = w / 2, hh = h / 2;
    for (let y = 0; y < ch; y++) {
      for (let x = 0; x < cw; x++) {
        const px = (x + 0.5) / k - hw, py = (y + 0.5) / k - hh;
        const qx = Math.abs(px) - (hw - r), qy = Math.abs(py) - (hh - r);
        const ox = Math.max(qx, 0), oy = Math.max(qy, 0);
        const dist = Math.min(Math.max(qx, qy), 0) + Math.hypot(ox, oy) - r;
        const inside = -dist;
        let nx = 0, ny = 0, m = 0;
        if (inside >= 0 && inside < bez) {
          if (qx > 0 && qy > 0) {
            const l = Math.hypot(ox, oy) || 1;
            nx = Math.sign(px) * ox / l;
            ny = Math.sign(py) * oy / l;
          } else if (qx > qy) nx = Math.sign(px);
          else ny = Math.sign(py);
          const t = 1 - inside / bez;
          m = Math.pow(t, 1.6);
        }
        const i = (y * cw + x) * 4;
        d[i] = 128 - nx * m * 127;
        d[i + 1] = 128 - ny * m * 127;
        d[i + 2] = 128;
        d[i + 3] = 255;
      }
    }
    ctx.putImageData(img, 0, 0);
    return c.toDataURL();
  }

  function filterFor(w, h, r) {
    const key = `${w}x${h}r${r}`;
    if (made.has(key)) return made.get(key);
    const id = 'lg-' + made.size;
    const bez = Math.max(6, Math.min(Math.max(r, 10) * 1.7, Math.min(w, h) * 0.44, 64));
    const scale = Math.max(14, Math.min(96, bez * 1.5));
    const f = document.createElementNS(NS, 'filter');
    f.setAttribute('id', id);
    f.setAttribute('x', '0');
    f.setAttribute('y', '0');
    f.setAttribute('width', String(w));
    f.setAttribute('height', String(h));
    f.setAttribute('filterUnits', 'userSpaceOnUse');
    f.setAttribute('color-interpolation-filters', 'sRGB');
    const href = lensMap(w, h, r, bez);
    const parts = [['r', 1, '1 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 1 0'], ['g', 0.975, '0 0 0 0 0  0 1 0 0 0  0 0 0 0 0  0 0 0 1 0'], ['b', 0.95, '0 0 0 0 0  0 0 0 0 0  0 0 1 0 0  0 0 0 1 0']];
    let html = `<feImage href="${href}" x="0" y="0" width="${w}" height="${h}" preserveAspectRatio="none" result="map"/>`;
    for (const [c, k, mat] of parts) {
      html += `<feDisplacementMap in="SourceGraphic" in2="map" scale="${(scale * k).toFixed(1)}" xChannelSelector="R" yChannelSelector="G" result="d${c}"/>`;
      html += `<feColorMatrix in="d${c}" type="matrix" values="${mat}" result="c${c}"/>`;
    }
    html += '<feBlend in="cr" in2="cg" mode="screen" result="rg"/><feBlend in="rg" in2="cb" mode="screen"/>';
    f.innerHTML = html;
    host().firstChild.appendChild(f);
    made.set(key, id);
    return id;
  }

  function radius(el, w, h) {
    const cs = getComputedStyle(el);
    const v = cs.borderTopLeftRadius;
    let r = parseFloat(v) || 0;
    if (v.endsWith('%')) r = Math.min(w, h) * r / 100;
    return Math.round(Math.min(r, w / 2, h / 2));
  }

  function fit(el) {
    if (!on) return;
    const w = Math.round(el.offsetWidth / 2) * 2, h = Math.round(el.offsetHeight / 2) * 2;
    if (w < 8 || h < 8) return;
    const id = filterFor(w, h, radius(el, w, h));
    el.style.setProperty('--lgf', `url(#${id})`);
  }

  function track(el) {
    if (tracked.has(el)) return;
    tracked.add(el);
    el.classList.add('lgx');
    ro.observe(el);
    fit(el);
  }

  function scan(rootEl) {
    if (!on || !rootEl.querySelectorAll) return;
    if (rootEl.matches && rootEl.matches(SEL)) track(rootEl);
    rootEl.querySelectorAll(SEL).forEach(track);
  }

  function enable() {
    on = true;
    document.documentElement.classList.add('lg');
    ro = ro || new ResizeObserver((list) => { for (const e of list) fit(e.target); });
    mo = mo || new MutationObserver((list) => {
      for (const m of list) {
        m.addedNodes.forEach((n) => { if (n.nodeType === 1) scan(n); });
        m.removedNodes.forEach((n) => {
          if (n.nodeType !== 1) return;
          for (const el of tracked) if (!el.isConnected) { tracked.delete(el); ro.unobserve(el); }
        });
      }
    });
    mo.observe(document.body, { childList: true, subtree: true });
    scan(document.body);
  }

  function disable() {
    on = false;
    document.documentElement.classList.remove('lg');
    if (mo) mo.disconnect();
    for (const el of tracked) { ro.unobserve(el); el.classList.remove('lgx'); el.style.removeProperty('--lgf'); }
    tracked.clear();
  }

  function set(v) {
    try { localStorage.setItem(KEY, v ? 'on' : 'off'); } catch {}
    if (v) enable(); else disable();
  }

  window.LiquidGlass = { enabled: get, set };
  const start = () => { if (get()) enable(); };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start);
  else start();
})();
