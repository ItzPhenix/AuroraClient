(() => {
  const F = { id: null, s: null, open: false, mode: 'start', world: '', gone: false };
  const names = (l) => l.map((m) => `<b>${esc(m.name)}</b>`).join(' + ');
  const api1 = (n, ...a) => guard(() => api(n, F.id, ...a), null);
  const tests = (n) => Math.ceil(Math.log2(Math.max(1, n))) + 3;
  const steps = (s) => `<div class="mf-steps">${s.answers.map((a, i) => `<i class="k-${a}" title="${Tx`Test ${i + 1}`}: ${a === 'ok' ? Tx('lief') : a === 'bad' ? Tx('Fehler') : Tx('übersprungen')}"></i>`).join('')}${s.phase === 'done' ? '' : `<i class="now"></i>${'<i></i>'.repeat(Math.max(0, s.left - 1))}`}</div>`;
  const opt = (v, t, d) => `<button class="mf-opt${F.mode === v ? ' on' : ''}" data-mf="mode" data-v="${v}"><b>${t}</b><span>${d}</span></button>`;
  const btn = (a, l, c = '', ic = '') => `<button class="btn ${c}" data-mf="${a}">${ic ? icon(ic, 15) + ' ' : ''}${l}</button>`;
  const foot = (l) => `<div class="foot">${l.filter(Boolean).join('')}</div>`;

  function setup(s) {
    if (!s.loader || !s.mods) return `<p class="sub">${s.loader ? Tx('In diesem Profil ist keine Mod eingeschaltet.') : Tx('Dieses Profil hat keinen Mod-Loader.')}</p>${foot([btn('close', Tx('Schließen'))])}`;
    return `<p class="sub keep">${Tx('Aurora startet das Spiel mehrmals mit einem Teil deiner Mods, bis die schuldige Mod übrig ist.')}</p>
      <div class="mf-q">${Tx('Wann tritt der Fehler auf?')}</div>
      <div class="mf-opts">${opt('start', Tx('Beim Starten'), Tx('Läuft von allein: Aurora erkennt den Absturz und das Hauptmenü selbst.'))}${opt('play', Tx('Erst im Spiel'), Tx('Du probierst es jedes Mal kurz aus und sagst, ob der Fehler noch da ist.'))}</div>
      ${F.mode === 'play' && s.worlds.length ? `<label class="mf-w">${Tx('Mit Kopie einer Welt testen')}<select id="mf-world"><option value="">${Tx('Ohne Welt')}</option>${s.worlds.map((w) => `<option value="${esc(w)}"${w === F.world ? ' selected' : ''}>${esc(w)}</option>`).join('')}</select></label>` : ''}
      <p class="mf-safe">${icon('check', 16)}<span>${Tx('Getestet wird in einer Kopie. Dein Profil und deine Welten bleiben unverändert.')}</span></p>
      ${foot([`<small class="mf-est">${s.mods === 1 ? Tx('1 Mod') : Tx`${s.mods} Mods, ungefähr ${tests(s.mods)} Starts`}</small>`, btn('close', Tx('Abbrechen')), btn('begin', Tx('Suche starten'), 'pri', 'search')])}`;
  }

  function result(s) {
    const r = s.result; const undo = s.answers.length ? btn('undo', Tx('Letzte Antwort ändern'), 'ghost') : '';
    if (r.kind === 'none' || (r.kind === 'range' && !r.found.length)) {
      const none = r.kind === 'none';
      return `<div class="mf-big">${icon(none ? 'check' : 'search', 30)}<h2>${none ? Tx('Es liegt an keiner Mod') : Tx`Eingegrenzt auf ${r.files.length} Mods`}</h2><p>${none ? Tx('Der Fehler kommt auch ganz ohne Mods. Versuch „Instanz reparieren“ oder eine andere Java-Version.') : Tx('Genauer ging es nicht, weil Tests übersprungen wurden.')}</p></div>
        ${none ? '' : `<div class="mf-list">${r.files.map((m) => `<span>${esc(m.name)}</span>`).join('')}</div>`}
        ${foot([undo, btn('end', Tx('Fertig')), none ? btn('repair', Tx('Instanz reparieren'), 'pri', 'wrench') : ''])}`;
    }
    const also = r.found.flatMap((h) => h.also); const one = r.found.length === 1 ? r.found[0] : null;
    return `<div class="mf-big">${icon('wrench', 30)}<h2>${one ? (one.mods.length > 1 ? Tx('Diese Mods vertragen sich nicht') : Tx('Gefunden')) : Tx`${r.found.length} Fehler gefunden`}</h2>${r.found.map((h) => `<div class="mf-hit">${names(h.mods)}</div>`).join('')}
        <p>${r.confirmed ? Tx('Ohne diese Mod trat der Fehler nicht mehr auf.') : Tx('Der letzte Gegentest war nicht eindeutig. Es ist die wahrscheinlichste Ursache.')}</p></div>
      ${one?.mods.length > 1 ? `<p class="sub keep">${Tx`Ausgeschaltet wird ${esc(one.drop.name)}, die anderen bleiben an.`}</p>` : ''}
      ${also.length ? `<p class="sub keep">${Tx('Diese Mods brauchen sie und werden mit ausgeschaltet:')} ${also.map((m) => esc(m.name)).join(', ')}</p>` : ''}
      ${foot([undo, one?.drop.projectId ? btn('version', Tx('Andere Version wählen')) : '', btn('end', Tx('Nichts ändern')), btn('fix', Tx('Ausschalten'), 'pri', 'power')])}`;
  }

  function test(s) {
    if (s.changed) return `<p class="sub keep">${Tx('Die Mods dieses Profils haben sich seit dem Beginn geändert. Die Suche muss neu beginnen.')}</p>${foot([btn('close', Tx('Schließen')), btn('again', Tx('Neu beginnen'), 'pri')])}`;
    const what = s.test === 'none' ? Tx('Dieser Test läuft ganz ohne Mods.') : s.test === 'check' ? Tx('Gegentest: alle Mods außer der verdächtigen.') : s.test === 'alone' ? Tx('Die verdächtige Mod wird allein getestet.') : Tx`${s.on} von ${s.mods} Mods sind an.`;
    const head = `${steps(s)}<div class="mf-now"><b>${Tx`Test ${s.step}`}</b><span>${what}</span><span class="mf-left">${s.left > 1 ? Tx`noch ungefähr ${s.left}` : Tx('fast fertig')}</span></div>${s.answers.length ? `<button class="mf-undo" data-mf="undo">${icon('refresh', 12)} ${Tx('Letzte Antwort ändern')}</button>` : ''}`;
    const auto = s.mode === 'start';
    const say = [btn('skip', Tx('Weiß nicht'), 'ghost'), btn('bad', Tx('Fehler ist da'), 'danger', 'x'), btn('ok', Tx('Läuft gut'), 'pri', 'check')];
    if (s.phase === 'starting' || s.phase === 'next') return `${head}<div class="mf-st">${spinner()}<div><b>${Tx('Das Spiel startet …')}</b><span id="mf-stage"></span></div></div>${foot([btn('pause', Tx('Anhalten'))])}`;
    if (s.phase === 'running') return `${head}<div class="mf-st">${auto || !s.menu ? spinner() : icon('play', 20)}<div><b>${s.menu ? (auto ? Tx('Hauptmenü erreicht, gleich geht es weiter …') : Tx('Versuch jetzt, den Fehler auszulösen')) : Tx('Das Spiel lädt …')}</b><span>${auto ? Tx('Du musst nichts tun.') : Tx('Stürzt das Spiel ab, merkt Aurora das selbst.')}</span></div></div>${foot([btn('pause', Tx('Anhalten'), 'ghost'), ...say])}`;
    if (s.phase === 'ask') return `${head}<div class="mf-st"><div><b>${Tx('War der Fehler noch da?')}</b><span>${Tx('Das Spiel wurde geschlossen.')}</span></div></div>${foot([btn('go', Tx('Noch mal testen'), 'ghost'), ...say])}`;
    return `${head}${s.phase === 'error' ? `<div class="mf-err"><b>${Tx('Der Test konnte nicht starten')}</b><span>${esc(s.err)}</span></div>` : `<div class="mf-st"><div><b>${Tx('Die Suche ist angehalten')}</b><span>${Tx('Du kannst jederzeit weitermachen.')}</span></div></div>`}${foot([btn('end', Tx('Suche beenden'), 'ghost'), btn('go', Tx('Weiter'), 'pri', 'play')])}`;
  }

  function draw() {
    const s = F.s; if (!s) return;
    const html = `<h1>${icon('search', 20)} ${Tx('Fehler-Mod finden')}<small>${esc(s.name)}</small></h1>${!s.active ? setup(s) : s.phase === 'done' ? result(s) : test(s)}`;
    const box = $('#modal .mf');
    if (box) box.innerHTML = html; else openModal(`<div class="mf">${html}</div>`);
    const w = $('#mf-world'); if (w) w.onchange = () => { F.world = w.value; };
  }
  const shown = () => !!$('#modal .mf');
  async function open(id) {
    const s = await guard(() => api('find:status', id), null);
    if (!s) return;
    if (F.id !== id) { F.mode = 'start'; F.world = ''; }
    F.id = id; F.s = s; draw();
  }
  const set = (s) => { if (s?.id) { F.s = s; if (shown()) draw(); } };
  async function refresh() { closeModal(); await reload(); if (S.view === 'instance') go('instance', true); }

  const DO = {
    close: closeModal,
    mode: (b) => { F.mode = b.dataset.v; draw(); },
    begin: async (b) => {
      if (!account()) return toast(Tx('Du hast noch keinen Account gewählt. Leg zuerst unter „Einstellungen“ einen an.'), 'err');
      b.disabled = true; b.innerHTML = `${spinner()} ${Tx('Moment …')}`;
      F.s = { ...F.s, busy: true };
      const s = await api1('find:begin', { mode: F.mode, world: F.world });
      if (s) set(s); else draw();
    },
    go: async () => set(await api1('find:go')),
    ok: async () => set(await api1('find:answer', 'ok')),
    bad: async () => set(await api1('find:answer', 'bad')),
    skip: async () => set(await api1('find:answer', 'skip')),
    undo: async () => set(await api1('find:undo')),
    pause: async () => set(await api1('find:pause')),
    end: async () => { await api1('find:end'); closeModal(); },
    again: async () => { await api1('find:end'); open(F.id); },
    repair: async () => { await api1('find:end'); closeModal(); repairInstance(F.id); },
    fix: async () => { const n = await api1('find:fix'); if (!n) return; await refresh(); toast(n === 1 ? Tx('1 Mod ausgeschaltet. Starte das Spiel einfach nochmal.') : Tx`${n} Mods ausgeschaltet. Starte das Spiel einfach nochmal.`, 'ok', 6000); },
    version: async () => { const m = F.s.result.found[0].drop; const id = F.id; await api1('find:end'); closeModal(); await instOpen(id, 'mod'); actions['inst-versions']({ dataset: { id: m.projectId, type: 'mod', title: m.name } }); },
  };
  document.addEventListener('click', (e) => { const b = e.target.closest?.('#modal .mf [data-mf]'); if (b && !b.disabled) DO[b.dataset.mf](b); });
  aurora.on('finder', (s) => {
    if (F.id === s.id && shown()) { F.s = s; draw(); } else if (s.show) { F.id = s.id; F.s = s; draw(); }
  });
  aurora.on('progress', (p) => { const t = $('#mf-stage'); if (t && p.profileId === F.id) t.textContent = p.stage || ''; });

  actions['find-mod'] = (el) => open(el.dataset.id);
  function offer(pid) {
    const f = $('#modal .foot'); if (!f || $('#mf-offer')) return;
    const b = document.createElement('button');
    b.className = 'btn tm-offer'; b.id = 'mf-offer';
    b.innerHTML = `${icon('search', 15)}<span>${Tx('Fehler-Mod finden')}<small>${Tx('Aurora testet deine Mods der Reihe nach durch')}</small></span>`;
    b.onclick = () => open(pid);
    f.before(b);
  }
  window.ModFinder = { open, offer };
})();
