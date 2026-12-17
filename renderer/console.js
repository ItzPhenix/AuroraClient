(() => {
  const $ = (s) => document.querySelector(s);
  const MAX = 6000;
  const lines = [];
  const C = { filter: 'all', q: '', follow: true, state: 'idle', since: 0, profile: null, pending: [] };
  const glass = new URLSearchParams(location.search).get('glass') === '1';
  if (glass) document.documentElement.classList.add('glass');

  const cls = (l) => (/\b(ERROR|FATAL|Exception)\b|^\s+at |^Caused by|^[\w.$]+(Exception|Error)\b/.test(l) ? 'e' : /\bWARN\b/.test(l) ? 'w' : l.startsWith('[Aurora]') || l.startsWith('────') ? 'a' : '');
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const TIME = /^\[(\d\d:\d\d:\d\d)\] \[([^\]]*?)\/(INFO|WARN|ERROR|DEBUG|FATAL)\]:? ?/;

  function render(l) {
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

  function add(list) {
    const box = $('#c-log');
    const frag = document.createDocumentFragment();
    for (const l of list) {
      const el = render(l);
      el.hidden = !visible(el, l);
      lines.push({ l, el });
      frag.appendChild(el);
    }
    box.appendChild(frag);
    while (lines.length > MAX) lines.shift().el.remove();
    count();
    if (C.follow) box.scrollTop = box.scrollHeight;
  }
  function refilter() {
    for (const x of lines) x.el.hidden = !visible(x.el, x.l);
    count();
    if (C.follow) $('#c-log').scrollTop = $('#c-log').scrollHeight;
  }
  function count() {
    const e = lines.filter((x) => x.el.dataset.c === 'e').length;
    const w = lines.filter((x) => x.el.dataset.c === 'w').length;
    $('#c-count').textContent = Tx`${lines.length} Zeilen · ${w} Warnungen · ${e} Fehler`;
  }
  function flush() {
    if (C.pending.length) { add(C.pending); C.pending = []; }
    requestAnimationFrame(flush);
  }

  function setState(st) {
    C.state = st;
    const el = $('#c-state');
    el.className = 'state ' + st;
    el.querySelector('span').textContent = { installing: Tx('Startet'), running: Tx('Läuft'), idle: Tx('Beendet') }[st] || st;
    $('#c-stop').hidden = st !== 'running';
    if (st === 'running' && !C.since) C.since = Date.now();
    if (st !== 'installing') $('#c-prog').classList.remove('on');
  }
  function tick() {
    if (C.since && C.state === 'running') {
      const s = Math.floor((Date.now() - C.since) / 1000);
      $('#c-time').textContent = Tx`Läuft seit ${Math.floor(s / 3600) ? Math.floor(s / 3600) + ':' : ''}${String(Math.floor(s / 60) % 60).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
    } else if (C.state === 'idle') $('#c-time').textContent = '';
  }

  function labels() {
    $('#c-q').placeholder = Tx('Ausgabe durchsuchen …');
    const f = { all: Tx('Alles'), w: Tx('Warnungen'), e: Tx('Fehler'), a: 'Aurora' };
    for (const b of document.querySelectorAll('#c-filter button')) b.textContent = f[b.dataset.f];
    $('#c-follow').title = Tx('Automatisch mitscrollen');
    $('#c-copy').title = Tx('Alles kopieren');
    $('#c-folder').title = Tx('Log-Ordner öffnen');
    $('#c-stop').textContent = Tx('Spiel beenden');
  }

  async function init() {
    labels();
    const d = await window.aurora.invoke('console:init');
    C.profile = d.profile;
    $('#c-name').textContent = d.profile?.name || 'Aurora';
    $('#c-sub').textContent = d.profile ? `${d.profile.loader} ${d.profile.mc}` : '';
    document.title = Tx`Konsole · ${d.profile?.name || 'Aurora'}`;
    if (d.profile?.color) document.documentElement.style.setProperty('--c', d.profile.color);
    C.since = d.since || 0;
    setState(d.state || 'installing');
    add(d.logs || []);
    window.aurora.on('log', (l) => C.pending.push(l));
    window.aurora.on('game-state', (g) => setState(g.state));
    window.aurora.on('progress', (p) => {
      if (C.state !== 'installing') return;
      $('#c-prog').classList.add('on');
      $('#c-stage').textContent = p.stage || '';
      const pct = p.total ? Math.round((p.done / p.total) * 100) : 0;
      $('#c-pct').textContent = p.total > 1 ? pct + '%' : '';
      $('#c-fill').style.width = (p.total ? pct : 100) + '%';
    });
    window.aurora.on('console-reset', (d2) => { lines.splice(0).forEach((x) => x.el.remove()); C.since = 0; if (d2?.profile) { $('#c-name').textContent = d2.profile.name; $('#c-sub').textContent = `${d2.profile.loader} ${d2.profile.mc}`; } count(); });
    requestAnimationFrame(flush);
    setInterval(tick, 1000);
  }

  $('#c-q').addEventListener('input', (e) => { C.q = e.target.value.trim().toLowerCase(); refilter(); });
  $('#c-filter').addEventListener('click', (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    C.filter = b.dataset.f;
    for (const x of document.querySelectorAll('#c-filter button')) x.classList.toggle('on', x === b);
    refilter();
  });
  $('#c-follow').classList.add('on');
  $('#c-follow').addEventListener('click', () => { C.follow = !C.follow; $('#c-follow').classList.toggle('on', C.follow); if (C.follow) $('#c-log').scrollTop = $('#c-log').scrollHeight; });
  $('#c-log').addEventListener('wheel', (e) => { if (e.deltaY < 0 && C.follow) { C.follow = false; $('#c-follow').classList.remove('on'); } });
  $('#c-log').addEventListener('scroll', () => { const b = $('#c-log'); if (!C.follow && b.scrollTop + b.clientHeight >= b.scrollHeight - 4) { C.follow = true; $('#c-follow').classList.add('on'); } });
  $('#c-copy').addEventListener('click', async () => {
    const txt = lines.filter((x) => !x.el.hidden).map((x) => x.l).join('\n');
    try { await navigator.clipboard.writeText(txt); } catch { window.aurora.invoke('console:copy', txt).catch(() => {}); }
    $('#c-copy').classList.add('done'); setTimeout(() => $('#c-copy').classList.remove('done'), 900);
  });
  $('#c-folder').addEventListener('click', () => window.aurora.invoke('console:folder').catch(() => {}));
  $('#c-stop').addEventListener('click', () => window.aurora.invoke('game:stop').catch(() => {}));
  init();
})();
