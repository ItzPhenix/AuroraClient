(() => {
  ICON.clock ||= '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.500 2"/>';
  ICON.gauge ||= '<path d="M4 18a9 9 0 1116 0M12 14l4-5"/>';
  const BLOCKS = {
    skin: { label: Tx('Figur'), icon: 'user', w: 4, h: 7, mw: 3, mh: 4 },
    play: { label: Tx('Spielen'), icon: 'play', w: 8, h: 5, mw: 5, mh: 4, fixed: true },
    stats: { label: Tx('Profil-Werte'), icon: 'gauge', w: 8, h: 2, mw: 2, mh: 2 },
    servers: { label: Tx('Server'), icon: 'server', w: 6, h: 4, mw: 4, mh: 3 },
    friends: { label: Tx('Freunde'), icon: 'users', w: 6, h: 4, mw: 3, mh: 3 },
    worlds: { label: Tx('Letzte Welten'), icon: 'globe', w: 6, h: 4, mw: 3, mh: 3 },
    profiles: { label: Tx('Andere Profile'), icon: 'layers', w: 6, h: 4, mw: 3, mh: 3 },
    time: { label: Tx('Spielzeit der Woche'), icon: 'clock', w: 6, h: 4, mw: 3, mh: 3 },
    shots: { label: Tx('Letzte Screenshots'), icon: 'image', w: 12, h: 4, mw: 3, mh: 3 },
    news: { label: Tx('Neuigkeiten von Mojang'), icon: 'star', w: 12, h: 5, mw: 4, mh: 4 },
  };
  const seed = (list) => list.map(([id, w, h]) => ({ id, w, h }));
  const TEMPLATES = {
    bento: [Tx('Kacheln'), seed([['skin', 4, 7], ['play', 8, 5], ['stats', 8, 2], ['friends', 4, 4], ['servers', 8, 4], ['shots', 12, 4]])],
    hero: [Tx('Bühne'), seed([['skin', 4, 7], ['play', 8, 5], ['stats', 8, 2], ['servers', 6, 4], ['shots', 6, 4], ['news', 12, 5]])],
    minimal: [Tx('Minimal'), seed([['skin', 12, 6], ['play', 12, 4]])],
    all: [Tx('Alles'), seed([['play', 8, 5], ['skin', 4, 7], ['stats', 8, 2], ['worlds', 4, 4], ['friends', 4, 4], ['profiles', 4, 4], ['servers', 7, 4], ['time', 5, 4], ['shots', 12, 4], ['news', 12, 5]])],
  };
  const MAX_H = 12;
  const E = { on: false, undo: [], drag: null };
  const num = (v, lo, hi, d) => (Number.isFinite(+v) ? Math.max(lo, Math.min(hi, Math.round(+v))) : d);

  function clean(list) {
    const out = []; const seen = new Set();
    for (const x of Array.isArray(list) ? list : []) {
      const b = Object.hasOwn(BLOCKS, x?.id) ? BLOCKS[x.id] : null;
      if (!b || seen.has(x.id)) continue;
      seen.add(x.id);
      out.push({ id: x.id, w: num(x.w, b.mw, 12, b.w), h: num(x.h, b.mh, MAX_H, b.h) });
    }
    if (!seen.has('play')) out.unshift({ id: 'play', w: BLOCKS.play.w, h: BLOCKS.play.h });
    return out;
  }
  const template = (id) => TEMPLATES[id][1].map((x) => ({ ...x }));
  const grid = () => clean(S.settings.homeGrid || template('bento'));
  const span = (x) => `--w:${x.w};--ws:${x.w > 6 || x.id === 'skin' ? 12 : 6};--h:${x.h}`;

  const card = (id, body, act = '') => `<div class="hcard hg-card"><h2>${icon(BLOCKS[id].icon, 15)} ${BLOCKS[id].label}${act ? `<span class="hc-act">${act}</span>` : ''}</h2><div class="hg-body">${body}</div></div>`;
  const all = (view) => `<button class="btn sm ghost" data-act="nav" data-id="${view}">${Tx('Alle')}</button>`;
  const wait = () => `<p class="sub">${Tx('Lade …')}</p>`;

  const HTML = {
    skin: (c) => `<div class="hg-stage">${c.skin}<div class="hh-who"><span class="eyebrow">${greet()}</span><b>${c.who}</b></div></div>`,
    play: (c) => `<div class="hero hg-play"><div>${c.title}${c.pills}<div class="row hrow">${c.play}${profileSelect()}</div><div class="row hrow2">${c.join}${c.edit}</div>${c.lfx}</div></div>`,
    stats: (c) => `<div class="hcard hg-card"><div class="hg-stats">${c.stats}</div></div>`,
    servers: (c) => c.servers,
    shots: (c) => c.shots,
    friends: () => card('friends', `<div id="hg-friends">${friends()}</div>`, all('friends')),
    worlds: () => card('worlds', `<div id="hg-worlds">${wait()}</div>`, all('worlds')),
    profiles: () => card('profiles', profiles(), all('profiles')),
    time: () => card('time', `<div id="hg-time">${wait()}</div>`, all('stats')),
    news: () => card('news', '<div class="grid" id="news"><div class="skel"></div><div class="skel"></div></div>'),
  };

  function friends() {
    if (!frReady()) return `<p class="sub">${Tx('Melde dich an, um deine Freunde zu sehen.')}</p>`;
    const list = [...(S.hub?.friends || [])].sort((a, b) => frRank(a) - frRank(b) || a.name.localeCompare(b.name));
    if (!list.length) return `<p class="sub">${Tx('Noch keine Freunde hinzugefügt.')}</p>`;
    return list.slice(0, 20).map((f) => `<div class="hg-row ${f.online ? '' : 'off'}"><div class="fwrap">${frHead(f.name)}<i class="fdot ${f.hosting || f.ingame ? 'play' : f.online ? 'on' : ''}"></i></div><div class="info"><b>${esc(f.name)}</b><span>${friendActivity(f)}</span></div>
      ${f.hosting ? `<button class="btn sm pri" data-act="fr-join" data-name="${esc(f.name)}">${Tx('Beitreten')}</button>` : ''}
      <button class="btn sm fr-icon ${f.unread ? 'pri' : 'ghost'}" data-act="fr-chat" data-name="${esc(f.name)}" title="Chat">${icon('chat', 16)}${f.unread ? `<b class="badge">${f.unread}</b>` : ''}</button></div>`).join('');
  }

  function profiles() {
    const list = S.profiles.filter((p) => p.id !== cur()?.id).sort((a, b) => !!b.pin - !!a.pin || (b.lastPlayed || 0) - (a.lastPlayed || 0));
    if (!list.length) return `<p class="sub">${Tx('Du hast noch kein weiteres Profil.')}</p>`;
    return list.slice(0, 20).map((p) => `<div class="hg-row" style="--c:${p.color}"><div class="ptile">${profGlyph(p, 18)}</div><div class="info"><b>${esc(p.name)}</b><span>${esc(pLabel(p))} · ${ago(p.lastPlayed)}</span></div><button class="btn sm" data-act="hg-start" data-id="${p.id}">${icon('play', 14)} ${Tx('Spielen')}</button></div>`).join('');
  }

  async function worlds() {
    const el = $('#hg-worlds'); if (!el) return;
    const list = await api('worlds:recent', 12).catch(() => []);
    if (!el.isConnected) return;
    const by = new Map(S.profiles.map((p) => [p.id, p]));
    el.innerHTML = list.filter((w) => by.has(w.pid)).map((w) => `<div class="hg-row"><div class="hg-ico">${w.icon ? `<img src="${esc(w.icon)}" alt="">` : icon('globe', 18)}</div><div class="info"><b>${esc(w.name)}</b><span>${esc(by.get(w.pid).name)} · ${ago(w.mtime)}</span></div><button class="btn sm" data-act="hg-start" data-id="${esc(w.pid)}" data-world="${esc(w.name)}">${icon('play', 14)} ${Tx('Spielen')}</button></div>`).join('') || `<p class="sub">${Tx('Noch keine Welten.')}</p>`;
  }

  async function time() {
    const el = $('#hg-time'); if (!el) return;
    const { sessions } = await api('stats:get').catch(() => ({ sessions: [] }));
    if (!el.isConnected) return;
    const days = perDay(sessions); const now = new Date();
    const list = [6, 5, 4, 3, 2, 1, 0].map((k) => { const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - k); return { d, ms: days.get(dayKey(d.getTime())) || 0 }; });
    const max = Math.max(1, ...list.map((x) => x.ms));
    el.innerHTML = `<div class="hg-sum"><b>${dur(list.reduce((a, x) => a + x.ms, 0))}</b><span>${Tx('in den letzten 7 Tagen')}</span></div><div class="hg-bars">${list.map((x) => `<div title="${esc(x.d.toLocaleDateString(Tx.locale, { weekday: 'long' }))}: ${dur(x.ms)}"><u><i style="height:${x.ms ? Math.max(4, (x.ms / max) * 100).toFixed(1) : 0}%"></i></u><span>${esc(x.d.toLocaleDateString(Tx.locale, { weekday: 'short' }))}</span></div>`).join('')}</div>`;
  }

  const overlay = (x) => {
    const b = BLOCKS[x.id];
    return `<div class="hg-ov" tabindex="0" aria-label="${b.label}"><span class="hg-tag">${icon(b.icon, 15)}<b>${b.label}</b><small>${x.w} × ${x.h}</small></span>${b.fixed ? '' : `<button class="hg-x" data-act="hg-hide" data-id="${x.id}" title="${Tx('Ausblenden')}">${icon('x', 15)}</button>`}<i class="hg-size" title="${Tx('Größe ändern')}"></i></div>`;
  };
  const block = (x, c) => `<div class="hg-b hgb-${x.id}" data-b="${x.id}" style="${span(x)}">${HTML[x.id](c)}${E.on ? overlay(x) : ''}</div>`;

  function bar(list) {
    if (!E.on) return `<div class="hg-foot"><button class="btn sm ghost" data-act="home-edit">${icon('edit', 14)} ${Tx('Startseite anpassen')}</button></div>`;
    const off = Object.keys(BLOCKS).filter((id) => !list.some((x) => x.id === id));
    return `<div class="hg-bar card"><div class="hg-add">${off.map((id) => `<button class="btn sm" data-act="hg-show" data-id="${id}">${icon('plus', 14)} ${BLOCKS[id].label}</button>`).join('') || `<span class="sub">${Tx('Alle Bausteine sind zu sehen.')}</span>`}</div>
      <div class="hg-tools"><button class="btn sm ghost" data-act="hg-undo" ${E.undo.length ? '' : 'disabled'}>${Tx('Rückgängig')}</button><button class="btn sm ghost" data-act="hg-templates">${Tx('Vorlagen')}</button><button class="btn sm pri" data-act="hg-done">${icon('check', 14)} ${Tx('Fertig')}</button></div></div>`;
  }

  function render(c) {
    const list = grid();
    return `<div id="updatebox">${updateBanner()}</div><div class="home hg${E.on ? ' edit' : ''}" style="--c:${c.p.color}">${list.map((x) => block(x, c)).join('')}</div>${bar(list)}`;
  }
  function after() { worlds(); time(); }

  const root = () => $('.home.hg');
  const nodes = () => $$('.hg-b', root());
  const read = () => nodes().map((n) => ({ id: n.dataset.b, w: +n.style.getPropertyValue('--w'), h: +n.style.getPropertyValue('--h') }));
  const calm = () => matchMedia('(prefers-reduced-motion: reduce)').matches;

  function flip(change, skip) {
    const from = new Map(nodes().map((n) => [n, n.getBoundingClientRect()]));
    change();
    if (calm()) return;
    for (const n of nodes()) {
      const a = from.get(n); if (!a || n === skip) continue;
      n.getAnimations().forEach((x) => x.id === 'hg' && x.cancel());
      const b = n.getBoundingClientRect(); const dx = a.left - b.left; const dy = a.top - b.top;
      if (Math.abs(dx) + Math.abs(dy) > 1) n.animate([{ transform: `translate(${dx}px,${dy}px)` }, { transform: 'none' }], { duration: 220, easing: 'cubic-bezier(.2,.8,.2,1)', id: 'hg' });
    }
  }

  async function save(list, before) {
    if (before) { E.undo.push(before); if (E.undo.length > 40) E.undo.shift(); }
    S.settings.homeGrid = clean(list); S.settings.homeLayout = 'custom';
    const b = $('.hg-bar'); if (b) b.outerHTML = bar(S.settings.homeGrid);
    await guard(() => api('settings:save', { homeGrid: S.settings.homeGrid, homeLayout: 'custom' }));
  }
  function commit(before) {
    const now = read();
    if (JSON.stringify(now) !== JSON.stringify(before)) save(now, before);
  }
  function resize(n, w, h) {
    const b = BLOCKS[n.dataset.b];
    const x = { w: num(w, b.mw, 12, b.w), h: num(h, b.mh, MAX_H, b.h) };
    if (x.w === +n.style.getPropertyValue('--w') && x.h === +n.style.getPropertyValue('--h')) return;
    flip(() => { n.style.cssText = span(x); $('.hg-tag small', n).textContent = `${x.w} × ${x.h}`; }, n);
  }
  function put(n, target) {
    const list = nodes(); const down = list.indexOf(n) < list.indexOf(target);
    flip(() => root().insertBefore(n, down ? target.nextSibling : target));
  }

  function metrics() {
    const r = root(); const cs = getComputedStyle(r); const gap = parseFloat(cs.columnGap);
    return { col: (r.clientWidth + gap) / 12, row: parseFloat(cs.gridAutoRows.match(/[\d.]+px/)[0]) + parseFloat(cs.rowGap), wide: innerWidth > 1100 };
  }

  function onDown(e) {
    const ov = e.target.closest?.('.hg-ov');
    if (!E.on || !ov || e.button || E.drag || e.target.closest('.hg-x')) return;
    e.preventDefault(); ov.focus({ preventScroll: true });
    const n = ov.parentElement; const r = n.getBoundingClientRect();
    E.drag = { n, before: read(), size: !!e.target.closest('.hg-size'), x: e.clientX, y: e.clientY, sx: e.clientX, sy: e.clientY, dw: r.right - e.clientX, dh: r.bottom - e.clientY, last: null, chip: null, m: metrics(), raf: 0 };
    addEventListener('pointermove', onMove); addEventListener('pointerup', onUp); addEventListener('pointercancel', onCancel); addEventListener('blur', onCancel);
    if (E.drag.size) n.classList.add('sizing');
    E.drag.raf = requestAnimationFrame(scroll);
  }
  function onMove(e) {
    const d = E.drag; if (!d) return;
    d.x = e.clientX; d.y = e.clientY;
    if (!d.size && !d.chip) {
      if (Math.hypot(d.x - d.sx, d.y - d.sy) < 6) return;
      d.chip = document.createElement('div'); d.chip.className = 'hg-chip'; d.chip.innerHTML = $('.hg-tag', d.n).innerHTML;
      document.body.append(d.chip); d.n.classList.add('drag');
    }
    step();
  }
  function step() {
    const d = E.drag; if (!d) return;
    if (d.size) {
      const r = d.n.getBoundingClientRect();
      const h = (d.y + d.dh - r.top + 16) / d.m.row;
      resize(d.n, d.m.wide ? (d.x + d.dw - r.left + 16) / d.m.col : +d.n.style.getPropertyValue('--w'), h);
      return;
    }
    if (!d.chip) return;
    d.chip.style.transform = `translate(${d.x + 12}px,${d.y + 12}px)`;
    const hit = document.elementsFromPoint(d.x, d.y).find((x) => x.classList?.contains('hg-ov'))?.parentElement || null;
    if (hit === d.last) return;
    if (hit?.getAnimations().some((a) => a.id === 'hg' && a.playState === 'running')) return;
    d.last = hit;
    if (hit && hit !== d.n) put(d.n, hit);
  }
  function scroll() {
    const d = E.drag; if (!d) return;
    const v = $('#view'); const r = v.getBoundingClientRect(); const edge = 70;
    const by = d.y < r.top + edge ? d.y - r.top - edge : d.y > r.bottom - edge ? d.y - r.bottom + edge : 0;
    if (by && (d.chip || d.size)) { const t = v.scrollTop; v.scrollTop += by / 6; if (v.scrollTop !== t) step(); } else if (d.chip) step();
    d.raf = requestAnimationFrame(scroll);
  }
  function stop() {
    const d = E.drag; if (!d) return null;
    E.drag = null; cancelAnimationFrame(d.raf); d.chip?.remove(); d.n.classList.remove('drag', 'sizing');
    removeEventListener('pointermove', onMove); removeEventListener('pointerup', onUp); removeEventListener('pointercancel', onCancel); removeEventListener('blur', onCancel);
    return d;
  }
  function onUp() { const d = stop(); if (d && root()) commit(d.before); }
  function onCancel() { const d = stop(); if (d) go('home'); }

  function onKey(e) {
    if (!E.on || S.view !== 'home' || document.querySelector('#modal.open') || document.querySelector('#popmenu')) return;
    if (e.key === 'Escape') { if (E.drag) onCancel(); else actions['hg-done'](); return; }
    const ov = e.target.closest?.('.hg-ov'); if (!ov || e.target !== ov) return;
    const n = ov.parentElement; const before = read();
    const dx = { ArrowLeft: -1, ArrowRight: 1 }[e.key] || 0; const dy = { ArrowUp: -1, ArrowDown: 1 }[e.key] || 0;
    if (dx || dy) {
      e.preventDefault();
      if (e.shiftKey) resize(n, +n.style.getPropertyValue('--w') + dx, +n.style.getPropertyValue('--h') + dy);
      else { const l = nodes(); const t = l[l.indexOf(n) + dx + dy]; if (t) put(n, t); ov.focus(); }
      commit(before);
    } else if (e.key === 'Delete' && !BLOCKS[n.dataset.b].fixed) { e.preventDefault(); actions['hg-hide']({ dataset: { id: n.dataset.b } }); }
  }

  const apply = async (list, before = grid()) => { await save(list, before); await go('home'); };
  Object.assign(actions, {
    'home-edit': async () => {
      if (homeLayout() !== 'custom') await save(S.settings.homeGrid || template(homeLayout()));
      E.on = true; E.undo = [];
      await go('home');
    },
    'hg-done': () => { E.on = false; E.undo = []; go('home'); },
    'hg-hide': (el) => apply(grid().filter((x) => x.id !== el.dataset.id)),
    'hg-show': async (el) => {
      const { id } = el.dataset; const b = BLOCKS[id];
      await apply([...grid(), { id, w: b.w, h: b.h }]);
      $(`.hg-b[data-b="${id}"]`)?.scrollIntoView({ block: 'center', behavior: calm() ? 'auto' : 'smooth' });
    },
    'hg-undo': async () => { const l = E.undo.pop(); if (l) { await save(l); await go('home'); } },
    'hg-templates': (el) => popMenu(el, Object.entries(TEMPLATES).map(([id, [label]]) => ({ act: 'hg-template', icon: 'layers', label, data: { id } }))),
    'hg-template': (el) => apply(template(el.dataset.id)),
    'hg-start': (el) => window.Palette.start(el.dataset.id, el.dataset.world ? { world: el.dataset.world } : {}),
  });
  addEventListener('pointerdown', onDown);
  addEventListener('keydown', onKey);

  window.HomeGrid = {
    render, after,
    leave: () => { E.on = false; E.undo = []; stop(); },
    friends: () => { const el = $('#hg-friends'); if (el) el.innerHTML = friends(); },
    mini: () => `<span class="hl-mini hl-custom">${grid().map((x) => `<i style="${span(x)}"></i>`).join('')}</span>`,
  };
})();
