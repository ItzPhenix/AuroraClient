(() => {
  ICON.pin ||= '<path d="M9 3h6l-1 6 4 4H6l4-4zM12 13v8"/>';
  ICON.up ||= '<path d="M6 15l6-6 6 6"/>';
  ICON.down ||= '<path d="M6 9l6 6 6-6"/>';
  const SORTS = { own: Tx('Eigene Reihenfolge'), recent: Tx('Zuletzt gespielt'), name: Tx('Name'), time: Tx('Spielzeit') };
  const F = { q: '', drag: null, block: 0 };
  const groups = () => S.settings.profileGroups || [];
  const sort = () => (Object.hasOwn(SORTS, S.settings.profileSort) ? S.settings.profileSort : 'own');
  const inGroup = (p) => (groups().some((g) => g.id === p.group) ? p.group : '');
  const place = (p) => (p.pin ? 'pin' : inGroup(p));

  function sorted(list) {
    const by = { recent: (a, b) => (b.lastPlayed || 0) - (a.lastPlayed || 0), name: (a, b) => a.name.localeCompare(b.name, Tx.locale, { numeric: true }), time: (a, b) => (b.playtime || 0) - (a.playtime || 0) }[sort()];
    return by ? [...list].sort(by) : [...list];
  }
  function sections() {
    const all = sorted(S.profiles); const of = (k) => all.filter((p) => place(p) === k);
    return [{ id: 'pin', name: Tx('Angeheftet'), list: of('pin') }, ...groups().map((g) => ({ ...g, group: true, list: of(g.id) })), { id: '', name: Tx('Ohne Gruppe'), list: of('') }];
  }
  const ordered = () => sections().flatMap((s) => s.list);

  const card = (p) => `<div class="card lift pcard ${p.id === S.selectedProfile ? 'sel' : ''}" style="--c:${p.color}" data-act="open-instance" data-id="${p.id}">
      <button class="pf-pin ${p.pin ? 'on' : ''}" data-act="pf-pin" data-id="${p.id}" aria-pressed="${!!p.pin}" title="${p.pin ? Tx('Loslösen') : Tx('Anheften')}">${icon('pin', 15)}</button>
      <div class="t row"><div class="ptile">${profGlyph(p, 20)}</div><span>${esc(p.name)}</span></div>
      <div class="row"><span class="pill acc">${esc(pLabel(p))}</span><span class="pill">${gb(p.ram)}</span></div>
      <div class="sub">${ago(p.lastPlayed)}</div>
      <div class="acts"><button class="btn sm pri" data-act="card-play" data-id="${p.id}">${icon('play', 14)} ${Tx('Spielen')}</button><button class="btn sm ghost" data-act="card-more" data-id="${p.id}" title="${Tx('Weitere Aktionen')}">⋯</button></div>
    </div>`;

  function body() {
    const words = F.q.toLowerCase().split(/\s+/).filter(Boolean);
    if (words.length) {
      const hit = ordered().filter((p) => { const t = `${p.name} ${pLabel(p)} ${groups().find((g) => g.id === p.group)?.name || ''}`.toLowerCase(); return words.every((w) => t.includes(w)); });
      return hit.length ? `<div class="grid gp">${hit.map(card).join('')}</div>` : `<div class="empty">${icon('search', 40)}<p>${Tx('Kein Profil passt zur Suche.')}</p></div>`;
    }
    const secs = sections(); const plain = !groups().length && !secs[0].list.length;
    return secs.map((s) => {
      if (s.id === 'pin' && !s.list.length) return '';
      if (!s.id && !plain && !s.list.length && !groups().length) return '';
      const head = plain ? '' : `<div class="pf-head">${s.group ? `<button class="pf-tog" data-act="pf-toggle" data-id="${s.id}" aria-expanded="${!s.closed}">${icon('down', 16)}<b>${esc(s.name)}</b><span>${s.list.length}</span></button><button class="btn sm ghost" data-act="pf-group-more" data-id="${s.id}" title="${Tx('Weitere Aktionen')}">⋯</button>` : `<div class="pf-tog">${s.id === 'pin' ? icon('pin', 15) : ''}<b>${s.name}</b><span>${s.list.length}</span></div>`}</div>`;
      return `<section class="pf-sec${s.closed ? ' closed' : ''}" data-sec="${s.id}">${head}<div class="grid gp">${s.closed ? '' : s.list.map(card).join('')}</div><p class="pf-drop">${Tx('Zieh ein Profil hierher.')}</p></section>`;
    }).join('');
  }

  function view() {
    F.q = '';
    return `<div class="head"><div><h1>${Tx('Profile')}</h1></div>
      <div class="row"><button class="btn" data-act="import-open">${icon('download')} ${Tx('Importieren')}</button><button class="btn pri" data-act="new-profile">${icon('plus')} ${Tx('Neues Profil')}</button></div></div>
      ${S.profiles.length > 1 ? `<div class="pf-bar"><div class="search">${icon('search', 16)}<input type="search" id="pf-q" placeholder="${Tx('Profil suchen …')}"></div>
        <select id="pf-sort" data-act="pf-sort">${Object.entries(SORTS).map(([k, l]) => `<option value="${k}" ${sort() === k ? 'selected' : ''}>${l}</option>`).join('')}</select>
        <button class="btn" data-act="pf-group-new">${icon('folder', 16)} ${Tx('Neue Gruppe')}</button></div>` : ''}
      <div id="pf-body">${body()}</div>`;
  }
  function draw() { const el = $('#pf-body'); if (el) el.innerHTML = body(); }

  async function save(patch, okMsg) {
    const r = await guard(async () => { await api('profiles:arrange', patch); return true; }, okMsg);
    await reload(); draw();
    return r;
  }
  const find = (id) => S.profiles.find((p) => p.id === id);

  function askName(title, value = '') {
    return new Promise((res) => {
      openModal(`<h1>${esc(title)}</h1><div class="field"><label>${Tx('Name')}</label><input type="text" id="pf-name" maxlength="40" value="${esc(value)}"></div><div class="foot"><button class="btn" id="pf-no">${Tx('Abbrechen')}</button><button class="btn pri" id="pf-ok">${Tx('Speichern')}</button></div>`);
      const i = $('#pf-name'); const ok = $('#pf-ok');
      const upd = () => { ok.disabled = !i.value.trim(); };
      i.oninput = upd; upd(); i.focus(); i.select();
      const done = (v) => { closeModal(); res(v); };
      ok.onclick = () => done(i.value.trim());
      $('#pf-no').onclick = () => done(null);
      i.onkeydown = (e) => { if (e.key === 'Enter' && i.value.trim()) done(i.value.trim()); };
    });
  }
  async function newGroup(pid) {
    const name = await askName(Tx('Neue Gruppe')); if (!name) return;
    const id = 'g' + Math.random().toString(36).slice(2, 10).padEnd(4, '0');
    await save({ groups: [...groups(), { id, name }], ...(pid ? { place: { [pid]: { group: id, pin: false } } } : {}) });
    $(`.pf-sec[data-sec="${id}"]`)?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }
  const edit = (id, fn) => save({ groups: groups().map((g) => (g.id === id ? fn({ ...g }) : g)) });

  Object.assign(actions, {
    'pf-sort': async (el) => { S.settings.profileSort = el.value; draw(); await guard(() => api('settings:save', { profileSort: el.value })); },
    'pf-pin': (el) => { const p = find(el.dataset.id); if (p) return save({ place: { [p.id]: { pin: !p.pin } } }); },
    'pf-toggle': (el) => edit(el.dataset.id, (g) => ({ ...g, closed: !g.closed })),
    'pf-group-new': (el) => newGroup(el.dataset.pid),
    'pf-group-name': async (el) => { const g = groups().find((x) => x.id === el.dataset.id); const name = g && await askName(Tx('Gruppe umbenennen'), g.name); if (name) await edit(g.id, (x) => ({ ...x, name })); },
    'pf-group-move': (el) => { const l = [...groups()]; const i = l.findIndex((g) => g.id === el.dataset.id); const j = i + +el.dataset.dir; if (i < 0 || !l[j]) return; [l[i], l[j]] = [l[j], l[i]]; return save({ groups: l }); },
    'pf-group-del': (el) => save({ groups: groups().filter((g) => g.id !== el.dataset.id) }, Tx('Gruppe aufgelöst. Die Profile sind noch da.')),
    'pf-group-more': (el) => {
      const { id } = el.dataset; const i = groups().findIndex((g) => g.id === id);
      popMenu(el, [{ act: 'pf-group-name', data: { id }, icon: 'edit', label: Tx('Umbenennen') },
        ...(i > 0 ? [{ act: 'pf-group-move', data: { id, dir: -1 }, icon: 'up', label: Tx('Nach oben') }] : []),
        ...(i < groups().length - 1 ? [{ act: 'pf-group-move', data: { id, dir: 1 }, icon: 'down', label: Tx('Nach unten') }] : []),
        '-', { act: 'pf-group-del', data: { id }, icon: 'x', label: Tx('Gruppe auflösen'), sub: Tx('Profile bleiben erhalten') }]);
    },
    'pf-put': (el) => save({ place: { [el.dataset.pid]: { group: el.dataset.id || '', pin: false } } }),
    'pf-where': (el) => {
      const { id } = el.dataset; const p = find(id); const a = $(`.pcard[data-id="${CSS.escape(id)}"] [data-act="card-more"]`); if (!p || !a) return;
      closePop();
      popMenu(a, [...groups().map((g) => ({ act: 'pf-put', data: { id: g.id, pid: id }, icon: inGroup(p) === g.id ? 'check' : 'folder', label: esc(g.name) })),
        ...(inGroup(p) ? [{ act: 'pf-put', data: { id: '', pid: id }, icon: 'x', label: Tx('Aus der Gruppe nehmen') }] : []),
        ...(groups().length ? ['-'] : []), { act: 'pf-group-new', data: { pid: id }, icon: 'plus', label: Tx('Neue Gruppe') }]);
    },
  });
  const menu = (id) => [{ act: 'pf-pin', data: { id }, icon: 'pin', label: find(id)?.pin ? Tx('Loslösen') : Tx('Anheften') }, { act: 'pf-where', data: { id }, icon: 'folder', label: Tx('In Gruppe verschieben') }, '-'];

  const calm = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
  function flip(change, skip) {
    const list = $$('#pf-body .pcard'); const from = new Map(list.map((n) => [n, n.getBoundingClientRect()]));
    change(); if (calm()) return;
    for (const n of list) {
      if (n === skip) continue;
      n.getAnimations().forEach((x) => x.id === 'pf' && x.cancel());
      const a = from.get(n); const b = n.getBoundingClientRect(); const dx = a.left - b.left; const dy = a.top - b.top;
      if (Math.abs(dx) + Math.abs(dy) > 1) n.animate([{ transform: `translate(${dx}px,${dy}px)` }, { transform: 'none' }], { duration: 200, easing: 'cubic-bezier(.2,.8,.2,1)', id: 'pf' });
    }
  }
  function down(e) {
    const n = e.target.closest?.('#pf-body .pcard');
    if (!n || e.button || F.q.trim() || F.drag || e.target.closest('button')) return;
    F.drag = { n, x: e.clientX, y: e.clientY, sx: e.clientX, sy: e.clientY, on: false, last: null, raf: 0 };
    addEventListener('pointermove', move); addEventListener('pointerup', up); addEventListener('pointercancel', cancel); addEventListener('blur', cancel); addEventListener('keydown', key, true);
  }
  function move(e) {
    const d = F.drag; if (!d) return;
    d.x = e.clientX; d.y = e.clientY;
    if (!d.on) {
      if (Math.hypot(d.x - d.sx, d.y - d.sy) < 7) return;
      if (!d.n.isConnected) { stop(); return; }
      d.on = true; const r = d.n.getBoundingClientRect();
      d.ox = d.sx - r.left; d.oy = d.sy - r.top;
      d.ghost = d.n.cloneNode(true); d.ghost.classList.add('pf-ghost'); d.ghost.removeAttribute('data-act'); d.ghost.style.width = r.width + 'px'; d.ghost.style.height = r.height + 'px';
      document.body.append(d.ghost); d.n.classList.add('pf-hole'); $('#pf-body').classList.add('dragging');
      d.raf = requestAnimationFrame(tick);
    }
    step();
  }
  function step() {
    const d = F.drag; if (!d?.on) return;
    d.ghost.style.transform = `translate(${d.x - d.ox}px,${d.y - d.oy}px) rotate(1.2deg)`;
    const els = document.elementsFromPoint(d.x, d.y).filter((x) => !d.ghost.contains(x));
    const over = els.find((x) => x.classList?.contains('pcard')); const sec = els.find((x) => x.classList?.contains('pf-sec'));
    $$('#pf-body .pf-sec').forEach((s) => s.classList.toggle('over', s === sec && s !== d.n.closest('.pf-sec')));
    if (over?.getAnimations().some((a) => a.id === 'pf' && a.playState === 'running')) return;
    if (over === d.last && over) return;
    d.last = over || null;
    if (over === d.n || !sec) return;
    if (over) {
      const list = [...over.parentElement.children];
      const same = over.parentElement === d.n.parentElement;
      if (same && sort() !== 'own') return;
      const after = same && list.indexOf(d.n) < list.indexOf(over);
      flip(() => over.parentElement.insertBefore(d.n, after ? over.nextSibling : over));
    } else if (sec !== d.n.closest('.pf-sec') && !sec.classList.contains('closed')) flip(() => sec.querySelector('.grid').append(d.n));
    d.sec = sec;
  }
  function tick() {
    const d = F.drag; if (!d?.on) return;
    const v = $('#view'); const r = v.getBoundingClientRect(); const edge = 70;
    const by = d.y < r.top + edge ? d.y - r.top - edge : d.y > r.bottom - edge ? d.y - r.bottom + edge : 0;
    if (by) { const t = v.scrollTop; v.scrollTop += by / 6; if (t !== v.scrollTop) step(); } else step();
    d.raf = requestAnimationFrame(tick);
  }
  function stop() {
    const d = F.drag; if (!d) return null;
    F.drag = null; cancelAnimationFrame(d.raf); d.ghost?.remove(); d.n.classList.remove('pf-hole'); $('#pf-body')?.classList.remove('dragging');
    $$('#pf-body .over').forEach((x) => x.classList.remove('over'));
    removeEventListener('pointermove', move); removeEventListener('pointerup', up); removeEventListener('pointercancel', cancel); removeEventListener('blur', cancel); removeEventListener('keydown', key, true);
    if (d.on) F.block = performance.now() + 60;
    return d;
  }
  async function up(e) {
    const d = F.drag; if (!d) return;
    if (!d.on) { stop(); return; }
    const shut = document.elementsFromPoint(e.clientX, e.clientY).find((x) => x.classList?.contains('pf-sec') && x.classList.contains('closed'));
    stop(); if (!d.n.isConnected) return;
    const p = find(d.n.dataset.id); const to = (shut || d.n.closest('.pf-sec')).dataset.sec; const from = place(p);
    const patch = {};
    if (to !== from) patch.place = { [p.id]: to === 'pin' ? { pin: true } : { pin: false, group: to } };
    if (sort() === 'own') {
      const seen = $$('#pf-body .pcard').map((n) => n.dataset.id); const hidden = S.profiles.filter((x) => !seen.includes(x.id)).map((x) => x.id);
      const order = [...seen, ...hidden];
      if (order.join() !== S.profiles.map((x) => x.id).join()) patch.order = order;
    }
    if (patch.place || patch.order) await save(patch);
  }
  function cancel() { const d = stop(); if (d?.on) draw(); }
  function key(e) { if (e.key === 'Escape' && F.drag?.on) { e.preventDefault(); e.stopPropagation(); cancel(); } }
  addEventListener('pointerdown', down);
  addEventListener('click', (e) => { if (performance.now() < F.block) { F.block = 0; e.stopPropagation(); e.preventDefault(); } }, true);
  addEventListener('input', (e) => { if (e.target.id === 'pf-q') { F.q = e.target.value; draw(); } });

  window.Profiles = { view, ordered, menu, askName };
})();
