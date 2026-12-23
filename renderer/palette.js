(() => {
  const RECENT = 'aurora-palette-recent';
  const P = { root: null, items: [], shown: [], at: 0, worlds: [], seq: 0, back: null };
  const norm = (s) => String(s || '').toLowerCase().replace(/ß/g, 'ss').normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  const recent = () => { try { const l = JSON.parse(lsGet(RECENT) || '[]'); return Array.isArray(l) ? l : []; } catch { return []; } };

  async function start(profileId, data = {}) {
    if (gameOf(profileId).state !== 'idle') { toast(Tx('Dieses Profil läuft bereits.'), 'info'); return; }
    if (cur()?.id !== profileId) { await api('profile:select', profileId); await reload(); }
    await go('home', true);
    actions.play({ dataset: data });
  }

  async function showSetting(tab, title) {
    SET.tab = tab;
    await go('settings', true);
    const row = $$('#setbody .srow').find((r) => $('.si b', r)?.textContent.trim() === title);
    if (!row) return;
    row.scrollIntoView({ block: 'center' });
    row.classList.add('pal-hit');
    setTimeout(() => row.classList.remove('pal-hit'), 1700);
  }

  function settings() {
    const out = [];
    for (const [tab, label, ic] of SET_TABS) {
      out.push({ id: 'set:' + tab, group: Tx('Einstellungen'), icon: ic, title: label, sub: 'Setup', run: () => { SET.tab = tab; go('settings', true); } });
      const t = document.createElement('template');
      t.innerHTML = setSection(tab);
      for (const row of t.content.querySelectorAll('.srow')) {
        const title = row.querySelector('.si b')?.textContent.trim();
        if (title) out.push({ id: `set:${tab}:${title}`, group: Tx('Einstellungen'), icon: ic, title, sub: label, words: row.querySelector('.si > span')?.textContent, run: () => showSetting(tab, title) });
      }
    }
    return out;
  }

  function build() {
    const out = [];
    for (const p of S.profiles) {
      out.push({ id: 'play:' + p.id, group: Tx('Spielen'), icon: 'play', title: p.name, sub: pLabel(p), words: Tx('Spielen starten Profil'), rank: 6, run: () => start(p.id) });
    }
    for (const g of navGroups()) for (const [view, label] of g.views) {
      out.push({ id: 'view:' + view, group: Tx('Seiten'), icon: ICON[g.icon] ? g.icon : 'home', title: label, sub: g.label === label ? '' : g.label, rank: 5, run: () => go(view, true) });
    }
    for (const w of P.worlds) out.push({ id: `world:${w.pid}:${w.name}`, group: Tx('Welten'), icon: 'globe', title: w.name, sub: w.profile, rank: 3, run: () => start(w.pid, { world: w.name }) });
    for (const s of S.servers || []) {
      if (cur()) out.push({ id: 'server:' + s.address, group: Tx('Server'), icon: 'server', title: s.name, sub: s.address, rank: 3, run: () => start(cur().id, { addr: s.address }) });
    }
    for (const f of S.hub?.friends || []) out.push({ id: 'friend:' + f.name, group: Tx('Freunde'), icon: 'chat', title: f.name, sub: Tx('Chat öffnen'), rank: 2, run: () => openChat(f.name) });
    for (const p of S.profiles) out.push({ id: 'open:' + p.id, group: Tx('Profile'), icon: 'layers', title: p.name, sub: Tx('Mods, Packs und Welten verwalten'), run: () => actions['open-instance']({ dataset: { id: p.id } }) });
    out.push(
      { id: 'do:new', group: Tx('Aktionen'), icon: 'plus', title: Tx('Neues Profil'), run: () => profileDialog() },
      { id: 'do:home', group: Tx('Aktionen'), icon: 'edit', title: Tx('Startseite anpassen'), run: () => actions['home-edit']() },
      ...(cur() ? [{ id: 'do:time', group: Tx('Aktionen'), icon: 'history', title: Tx('Zeitmaschine'), sub: cur().name, run: () => instOpen(cur().id, 'time') }, { id: 'do:find', group: Tx('Aktionen'), icon: 'search', title: Tx('Fehler-Mod finden'), sub: cur().name, words: Tx('Absturz Crash Mod Konflikt'), run: () => window.ModFinder.open(cur().id) }] : []),
      { id: 'do:data', group: Tx('Aktionen'), icon: 'folder', title: Tx('Datenordner öffnen'), run: () => api('open-path') },
      { id: 'do:console', group: Tx('Aktionen'), icon: 'terminal', title: Tx('Konsole öffnen'), run: () => window.ConsoleSheet.open() },
    );
    return out.concat(settings()).map((it) => ({ ...it, nt: norm(it.title), nx: norm(`${it.title} ${it.sub || ''} ${it.words || ''} ${it.group}`) }));
  }

  function score(it, words, used) {
    let n = it.rank || 0;
    for (const w of words) {
      const i = it.nt.indexOf(w);
      if (it.nt === w) n += 130;
      else if (i === 0) n += 100;
      else if (i > 0 && !/[a-z0-9]/.test(it.nt[i - 1])) n += 70;
      else if (i > 0) n += 40;
      else if (it.nx.includes(w)) n += 12;
      else return 0;
    }
    const r = used.indexOf(it.id);
    return n + (r >= 0 ? 14 - r : 0);
  }

  function find(q) {
    const words = norm(q).split(/\s+/).filter(Boolean);
    const used = recent();
    if (!words.length) {
      const last = used.map((id) => P.items.find((it) => it.id === id)).filter(Boolean).slice(0, 4).map((it) => ({ ...it, group: Tx('Zuletzt benutzt') }));
      const ids = new Set(last.map((it) => it.id));
      const rest = P.items.filter((it) => !ids.has(it.id));
      return [...last, ...rest.filter((it) => it.id.startsWith('play:')).slice(0, 4), ...rest.filter((it) => it.id.startsWith('view:'))];
    }
    const hits = P.items.map((it) => ({ it, n: score(it, words, used) })).filter((x) => x.n > 0).sort((a, b) => b.n - a.n).slice(0, 14);
    const groups = new Map();
    for (const { it } of hits) { if (!groups.has(it.group)) groups.set(it.group, []); groups.get(it.group).push(it); }
    const out = [...groups.values()].flat();
    if (cur()) out.push({ id: 'mods', once: true, group: 'Modrinth', icon: 'puzzle', title: q.trim(), sub: Tx('Mods danach durchsuchen'), run: () => { M.type = 'mod'; M.tab = 'discover'; M.cat = ''; M.q = q.trim(); go('mods', true); } });
    return out;
  }

  function mark(scroll) {
    const rows = $$('.pal-it', P.root);
    rows.forEach((r, i) => { r.classList.toggle('on', i === P.at); r.setAttribute('aria-selected', i === P.at); });
    $('input', P.root).setAttribute('aria-activedescendant', rows[P.at]?.id || '');
    if (scroll) { if (P.at === 0) $('.pal-list', P.root).scrollTop = 0; else rows[P.at]?.scrollIntoView({ block: 'nearest' }); }
  }

  function draw(keep) {
    const id = keep && P.shown[P.at]?.id;
    P.shown = find($('input', P.root).value);
    P.at = Math.max(0, id ? P.shown.findIndex((it) => it.id === id) : 0);
    let group = null;
    $('.pal-list', P.root).innerHTML = P.shown.map((it, i) => {
      const head = it.group !== group ? `<h6>${esc(it.group)}</h6>` : '';
      group = it.group;
      return `${head}<div class="pal-it" role="option" id="pal-${i}" data-i="${i}">${icon(it.icon, 18)}<div><b>${esc(it.title)}</b>${it.sub ? `<span>${esc(it.sub)}</span>` : ''}</div><kbd>Enter</kbd></div>`;
    }).join('') || `<div class="pal-no">${Tx('Nichts gefunden')}</div>`;
    mark(true);
  }

  function close() {
    if (!P.root) return;
    P.seq++;
    const back = P.back;
    window.Motion.leaveMenu(P.root);
    P.root = null;
    P.back = null;
    if (back?.isConnected) back.focus({ preventScroll: true });
  }

  function run(i) {
    const it = P.shown[i];
    if (!it) return;
    close();
    if (!it.once) lsSet(RECENT, JSON.stringify([it.id, ...recent().filter((x) => x !== it.id)].slice(0, 8)));
    guard(async () => it.run());
  }

  async function loadWorlds() {
    const seq = P.seq;
    const lists = await Promise.all(S.profiles.map(async (p) => (await api('worlds:names', p.id).catch(() => [])).slice(0, 12).map((w) => ({ name: w.name, pid: p.id, profile: p.name }))));
    if (seq !== P.seq || !P.root) return;
    P.worlds = lists.flat();
    P.items = build();
    draw(true);
  }

  const ready = () => S.settings && !document.getElementById('splash') && !$('#modal').classList.contains('open') && !window.ShotEdit?.isOpen();

  function open() {
    if (P.root || !ready()) return;
    P.seq++;
    P.back = document.activeElement;
    P.items = build();
    const root = document.createElement('div');
    root.className = 'pal';
    root.innerHTML = `<div class="pal-box" role="dialog" aria-modal="true" aria-label="${Tx('Schnellsuche')}"><div class="pal-in">${icon('search', 19)}<input type="text" role="combobox" aria-expanded="true" aria-controls="pal-list" spellcheck="false" placeholder="${Tx('Profil, Welt, Server, Seite oder Einstellung …')}"><kbd>Esc</kbd></div><div class="pal-list" id="pal-list" role="listbox"></div></div>`;
    P.root = root;
    document.body.append(root);
    const input = $('input', root);
    input.addEventListener('input', () => draw(false));
    root.addEventListener('mousedown', (e) => { if (e.target === root) close(); else if (e.target !== input) e.preventDefault(); });
    root.addEventListener('mousemove', (e) => { const r = e.target.closest('.pal-it'); if (r && +r.dataset.i !== P.at) { P.at = +r.dataset.i; mark(false); } });
    root.addEventListener('click', (e) => { const r = e.target.closest('.pal-it'); if (r) run(+r.dataset.i); });
    draw(false);
    input.focus();
    loadWorlds();
  }

  addEventListener('keydown', (e) => {
    const mod = (e.ctrlKey || e.metaKey) && !e.altKey && !e.shiftKey;
    if (mod && e.key.toLowerCase() === 'k') { e.preventDefault(); if (P.root) close(); else open(); return; }
    if (P.root) {
      const n = P.shown.length;
      if (e.key === 'Escape') close();
      else if (e.key === 'ArrowDown' && n) { P.at = (P.at + 1) % n; mark(true); }
      else if (e.key === 'ArrowUp' && n) { P.at = (P.at + n - 1) % n; mark(true); }
      else if (e.key === 'Enter' && !e.isComposing) run(P.at);
      else if (e.key !== 'Tab') return;
      e.preventDefault();
      e.stopPropagation();
      return;
    }
    if (mod && /^[1-9]$/.test(e.key) && ready()) {
      const g = navGroups()[+e.key - 1];
      if (g) { e.preventDefault(); actions.navg({ dataset: { id: g.id } }); }
    }
  }, true);

  const btn = document.createElement('button');
  btn.className = 'pal-btn';
  btn.title = Tx('Schnellsuche');
  btn.innerHTML = `${icon('search', 14)}<span>${Tx('Suchen')}</span><kbd>${/Mac/.test(navigator.platform) ? '⌘ K' : Tx('Strg K')}</kbd>`;
  btn.addEventListener('click', open);
  $('.titlebar').after(btn);

  window.Palette = { open, close, start };
})();
