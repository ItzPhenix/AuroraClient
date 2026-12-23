(() => {
  const MAX = 6000;
  const C = { open: false, lines: [], filter: 'all', q: '', follow: true, state: 'idle', since: 0, profile: null, pending: [], timer: 0 };
  const q = (s) => document.querySelector(s);
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const cls = (l) => (/\b(ERROR|FATAL|Exception)\b|^\s+at |^Caused by|^[\w.$]+(Exception|Error)\b/.test(l) ? 'e' : /\bWARN\b/.test(l) ? 'w' : l.startsWith('[Aurora]') || l.startsWith('────') ? 'a' : '');
  const TIME = /^\[(\d\d:\d\d:\d\d)\] \[([^\]]*?)\/(INFO|WARN|ERROR|DEBUG|FATAL)\]:? ?/;
  const SVG = {
    search: '<svg viewBox="0 0 24 24" width="15" height="15"><circle cx="11" cy="11" r="7" fill="none" stroke="currentColor" stroke-width="2"/><path d="m20 20-3.5-3.5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>',
    down: '<svg viewBox="0 0 24 24" width="16" height="16"><path d="M12 5v14m0 0-6-6m6 6 6-6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    copy: '<svg viewBox="0 0 24 24" width="16" height="16"><rect x="9" y="9" width="11" height="11" rx="2.5" fill="none" stroke="currentColor" stroke-width="2"/><path d="M5 15V6a2 2 0 0 1 2-2h8" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>',
    folder: '<svg viewBox="0 0 24 24" width="16" height="16"><path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/></svg>',
    doc: '<svg viewBox="0 0 24 24" width="16" height="16"><path d="M14.7 6.3a4 4 0 0 0-5.4 5.4L4 17v3h3l5.3-5.3a4 4 0 0 0 5.4-5.4l-2.5 2.5-2.5-2.5Z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/></svg>',
    x: '<svg viewBox="0 0 24 24" width="16" height="16"><path d="M6 6l12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>',
  };

  function row(l) {
    const c = cls(l);
    const m = TIME.exec(l);
    let body = l;
    let head = '';
    if (m) {
      body = l.slice(m[0].length);
      head = `<span class="t">${m[1]}</span><span class="th">${esc(m[2].length > 22 ? m[2].slice(0, 21) + '…' : m[2])}</span>`;
    }
    const el = document.createElement('div');
    el.className = 'l ' + c;
    el.dataset.c = c;
    el.innerHTML = head + `<span class="m">${esc(body)}</span>`;
    return el;
  }
  const visible = (el, text) => (C.filter === 'all' || el.dataset.c === C.filter) && (!C.q || text.toLowerCase().includes(C.q));
  const box = () => (C.open ? q('#cs-log') : null);

  function add(list) {
    const b = box();
    if (!b) return;
    const frag = document.createDocumentFragment();
    for (const l of list) {
      const el = row(l);
      el.hidden = !visible(el, l);
      C.lines.push({ l, el });
      frag.appendChild(el);
    }
    b.appendChild(frag);
    while (C.lines.length > MAX) C.lines.shift().el.remove();
    count();
    if (C.follow) b.scrollTop = b.scrollHeight;
  }
  function refilter() {
    for (const x of C.lines) x.el.hidden = !visible(x.el, x.l);
    count();
    const b = box();
    if (b && C.follow) b.scrollTop = b.scrollHeight;
  }
  function count() {
    if (!C.open) return;
    const e = C.lines.filter((x) => x.el.dataset.c === 'e').length;
    const w = C.lines.filter((x) => x.el.dataset.c === 'w').length;
    q('#cs-n').textContent = Tx.locale ? C.lines.length.toLocaleString(Tx.locale) : C.lines.length;
    q('#cs-w').textContent = w;
    q('#cs-e').textContent = e;
  }
  function flush() {
    if (!C.open) return;
    if (C.pending.length) { add(C.pending); C.pending = []; }
    requestAnimationFrame(flush);
  }
  function setState(st) {
    C.state = st;
    if (st === 'running' && !C.since) C.since = Date.now();
    if (!C.open) return;
    const el = q('#cs-state');
    el.className = 'cs-state ' + st;
    el.querySelector('span').textContent = { installing: Tx('Startet'), running: Tx('Läuft'), idle: Tx('Beendet') }[st] || st;
    q('#cs-stop').hidden = st !== 'running';
    if (st !== 'installing') q('#cs-prog').classList.remove('on');
    tick();
  }
  function tick() {
    if (!C.open) return;
    const el = q('#cs-time');
    if (C.since && C.state === 'running') {
      const s = Math.floor((Date.now() - C.since) / 1000);
      el.textContent = `${Math.floor(s / 3600) ? Math.floor(s / 3600) + ':' : ''}${String(Math.floor(s / 60) % 60).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
    } else el.textContent = '–';
  }
  function progress(p) {
    if (!C.open || C.state !== 'installing') return;
    q('#cs-prog').classList.add('on');
    q('#cs-stage').textContent = p.stage || '';
    const pct = p.total ? Math.round((p.done / p.total) * 100) : 0;
    q('#cs-pct').textContent = p.total > 1 ? pct + '%' : '';
    q('#cs-fill').style.width = (p.total ? pct : 100) + '%';
  }

  function html(d) {
    const p = d.profile || {};
    const f = { all: Tx('Alles'), w: Tx('Warnungen'), e: Tx('Fehler'), a: 'Aurora' };
    return `<div class="cs" style="--c:${esc(p.color || '#8b5cf6')}">
      <aside class="cs-side cs-card">
        <div class="cs-prof"><span class="cs-tile">${esc((p.name || 'A').slice(0, 1).toUpperCase())}</span><div><b>${esc(p.name || 'Aurora')}</b><span>${esc(p.loader ? `${p.loader} ${p.mc}` : '')}</span></div></div>
        <div class="cs-prog" id="cs-prog"><div class="cs-pt"><b id="cs-stage"></b><span id="cs-pct"></span></div><div class="cs-bar"><i id="cs-fill"></i></div></div>
        <div class="cs-stats">
          <div><span>${Tx('Laufzeit')}</span><b id="cs-time">–</b></div>
          <div><span>${Tx('Zeilen')}</span><b id="cs-n">0</b></div>
          <div class="w"><span>${Tx('Warnungen')}</span><b id="cs-w">0</b></div>
          <div class="e"><span>${Tx('Fehler')}</span><b id="cs-e">0</b></div>
        </div>
        <div class="cs-acts">
          <button class="cs-btn" id="cs-copy">${SVG.copy}<span>${Tx('Alles kopieren')}</span></button>
          <button class="cs-btn" id="cs-folder">${SVG.folder}<span>${Tx('Log-Ordner öffnen')}</span></button>
          <button class="cs-btn" id="cs-doc">${SVG.doc}<span>${Tx('Crash-Doktor')}</span></button>
        </div>
        <span class="cs-grow"></span>
        <button class="cs-stop" id="cs-stop"><span>${Tx('Spiel beenden')}</span></button>
      </aside>
      <section class="cs-main cs-card">
        <div class="cs-head">
          <h1>${Tx('Konsole')}</h1><div class="cs-state" id="cs-state"><i></i><span></span></div>
          <div class="cs-search">${SVG.search}<input id="cs-q" type="search" spellcheck="false" placeholder="${esc(Tx('Ausgabe durchsuchen …'))}"></div>
          <div class="cs-seg" id="cs-filter">${Object.entries(f).map(([k, v]) => `<button data-f="${k}"${k === C.filter ? ' class="on"' : ''}>${esc(v)}</button>`).join('')}</div>
          <button class="cs-tb on" id="cs-follow" title="${esc(Tx('Automatisch mitscrollen'))}">${SVG.down}</button>
          <button class="cs-tb" id="cs-x" title="${esc(Tx('Schließen'))}">${SVG.x}</button>
        </div>
        <div class="cs-log" id="cs-log"></div>
      </section>
    </div>`;
  }

  function bind() {
    q('#cs-q').addEventListener('input', (e) => { C.q = e.target.value.trim().toLowerCase(); refilter(); });
    q('#cs-filter').addEventListener('click', (e) => {
      const b = e.target.closest('button');
      if (!b) return;
      C.filter = b.dataset.f;
      for (const x of document.querySelectorAll('#cs-filter button')) x.classList.toggle('on', x === b);
      refilter();
    });
    const fol = q('#cs-follow');
    const lg = q('#cs-log');
    fol.addEventListener('click', () => { C.follow = !C.follow; fol.classList.toggle('on', C.follow); if (C.follow) lg.scrollTop = lg.scrollHeight; });
    lg.addEventListener('wheel', (e) => { if (e.deltaY < 0 && C.follow) { C.follow = false; fol.classList.remove('on'); } });
    lg.addEventListener('scroll', () => { if (!C.follow && lg.scrollTop + lg.clientHeight >= lg.scrollHeight - 4) { C.follow = true; fol.classList.add('on'); } });
    q('#cs-copy').addEventListener('click', async () => {
      const txt = C.lines.filter((x) => !x.el.hidden).map((x) => x.l).join(String.fromCharCode(10));
      try { await navigator.clipboard.writeText(txt); } catch { window.aurora.invoke('console:copy', txt).catch(() => {}); }
      q('#cs-copy').classList.add('done'); setTimeout(() => q('#cs-copy')?.classList.remove('done'), 900);
    });
    q('#cs-folder').addEventListener('click', () => window.aurora.invoke('console:folder').catch(() => {}));
    q('#cs-doc').addEventListener('click', () => { close(); if (typeof actions !== 'undefined' && actions['crash-doc']) actions['crash-doc'](); });
    q('#cs-stop').addEventListener('click', (e) => { const stop = () => window.aurora.invoke('game:stop').catch(() => {}); if (typeof armStop === 'function') armStop(e.currentTarget, stop); else stop(); });
    q('#cs-x').addEventListener('click', close);
  }

  function watchClose() {
    const m = q('#modal');
    const obs = new MutationObserver(() => {
      if (!q('#cs-log')) { obs.disconnect(); C.open = false; clearInterval(C.timer); C.lines = []; }
    });
    obs.observe(m, { childList: true, subtree: false });
    const obs2 = new MutationObserver(() => { if (!m.classList.contains('open')) { obs2.disconnect(); C.open = false; clearInterval(C.timer); C.lines = []; } });
    obs2.observe(m, { attributes: true, attributeFilter: ['class'] });
  }

  async function open() {
    let d;
    try { d = await window.aurora.invoke('console:init'); } catch { d = { logs: [], state: 'idle', since: 0, profile: null }; }
    const m = q('#modal');
    m.innerHTML = `<div class="dialog sheet cs-sheet">${html(d)}</div>`;
    m.classList.add('open');
    C.open = true;
    C.lines = [];
    C.pending = [];
    C.follow = true;
    C.profile = d.profile;
    C.since = d.since || 0;
    bind();
    setState(d.state || 'idle');
    add(d.logs || []);
    clearInterval(C.timer);
    C.timer = setInterval(tick, 1000);
    requestAnimationFrame(flush);
    watchClose();
  }
  function close() {
    C.open = false;
    clearInterval(C.timer);
    const m = q('#modal');
    if (m && q('#cs-log')) { window.Motion.leaveModal(m); m.classList.remove('open'); m.innerHTML = ''; }
  }

  window.aurora.on('log', (l) => { if (C.open) C.pending.push(l); });
  window.aurora.on('game-state', (g) => setState(g.state));
  window.aurora.on('progress', progress);
  window.aurora.on('console-reset', (d) => {
    C.since = 0;
    if (C.open) { C.lines.splice(0).forEach((x) => x.el.remove()); count(); }
    if (d?.show) open();
  });
  window.ConsoleSheet = { open, close, isOpen: () => C.open };
})();
