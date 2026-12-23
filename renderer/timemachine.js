(() => {
  ICON.history ||= '<path d="M3 12a9 9 0 109-9 9 9 0 00-7 3.300M3 3v4h4M12 7.500V12l3 2"/>';
  const WHY = {
    install: [Tx('Vor dem Installieren'), 'plus'], import: [Tx('Vor dem Hinzufügen von Dateien'), 'plus'], remove: [Tx('Vor dem Entfernen'), 'trash'], toggle: [Tx('Vor dem Ein- oder Ausschalten'), 'power'],
    update: [Tx('Vor dem Aktualisieren'), 'download'], version: [Tx('Vor dem Versionswechsel'), 'layers'], boost: [Tx('Vor dem Installieren von Aurora Boost'), 'bolt'], preset: [Tx('Vor dem Leistungs-Preset'), 'bolt'],
    fix: [Tx('Vor der Reparatur durch den Crash-Doktor'), 'wrench'], coop: [Tx('Vor dem Koop-Abgleich'), 'users'], settings: [Tx('Vor dem Übernehmen von Einstellungen'), 'settings'], edit: [Tx('Vor dem Wechsel von Version oder Loader'), 'edit'],
    repair: [Tx('Vor der Reparatur'), 'wrench'], launch: [Tx('Vor dem Spielstart'), 'play'], play: [Tx('Nach dem Spielen'), 'play'], restore: [Tx('Vor dem Zurücksetzen'), 'history'], manual: [Tx('Von dir gesichert'), 'check'],
  };
  const T = { data: null, more: false };
  const SHOW = 12;
  const loader = (l) => LOADERS[l] || l;
  const when = (t) => { const d = new Date(t); const day = new Date(); const y = new Date(day.getFullYear(), day.getMonth(), day.getDate() - 1); const h = d.toLocaleTimeString(Tx.locale, { timeStyle: 'short' }); return d.toDateString() === day.toDateString() ? Tx`Heute, ${h}` : d.toDateString() === y.toDateString() ? Tx`Gestern, ${h}` : d.toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' }); };
  const SIGN = { add: '+', remove: '−', update: '⇄', on: '●', off: '○' };
  const word = (x) => ({ add: Tx('neu'), remove: Tx('entfernt'), update: Tx('andere Version'), on: Tx('eingeschaltet'), off: Tx('ausgeschaltet') }[x.k]);
  const chip = (x) => `<span class="tm-c k-${x.k}" title="${word(x)}"><i>${SIGN[x.k]}</i>${esc(x.t)}${x.k === 'update' && x.v && x.v !== x.from ? `<small>${esc(x.from ? `${x.from} → ${x.v}` : x.v)}</small>` : ''}</span>`;
  function changes(d, max = 6) {
    const out = [];
    if (d.version) out.push(`<span class="tm-c k-update"><i>⇄</i>${esc(`${loader(d.version.from[1])} ${d.version.from[0]}`)}<small>→ ${esc(`${loader(d.version.to[1])} ${d.version.to[0]}`)}</small></span>`);
    out.push(...d.items.slice(0, max).map(chip));
    if (d.items.length > max) out.push(`<span class="tm-c">${Tx`und ${d.items.length - max} weitere`}</span>`);
    return out.join('');
  }

  const row = (s, i) => {
    const [why, ic] = WHY[s.reason] || WHY.manual; const chg = changes(s.diff);
    return `<div class="tm-row${s.current ? ' cur' : ''}"><div class="tm-dot">${icon(s.keep ? 'star' : ic, 15)}</div>
      <div class="tm-main"><div class="tm-t"><b>${s.name ? esc(s.name) : why + (s.detail ? `: ${esc(s.detail)}` : '')}</b>${s.ok ? `<i class="ip-tag good">${Tx('Lief')}</i>` : ''}${s.current ? `<i class="ip-tag">${Tx('Wie jetzt')}</i>` : ''}</div>
        <span class="tm-s">${when(s.time)} · ${esc(`${loader(s.loader)} ${s.mc}`)} · ${s.mods === 1 ? Tx('1 Mod') : Tx`${s.mods} Mods`}</span>
        ${chg ? `<div class="tm-d"><small>${i ? Tx('Danach geändert') : Tx('Seitdem geändert')}</small>${chg}</div>` : ''}</div>
      <div class="tm-a">${s.current ? '' : `<button class="btn sm" data-act="tm-back" data-id="${s.id}">${icon('history', 14)} ${Tx('Zurück hierher')}</button>`}<button class="btn sm ghost" data-act="tm-more" data-id="${s.id}" title="${Tx('Weitere Aktionen')}">⋯</button></div></div>`;
  };

  async function render(body, p, fresh = true) {
    if (fresh) {
      if (!$('.tm-list', body)) body.innerHTML = '<div class="skel"></div>';
      try { T.data = await api('time:list', p.id); } catch (e) { body.innerHTML = `<div class="ip-empty"><p>${esc(e.message)}</p></div>`; return; }
      if (INST.tab !== 'time' || INST.id !== p.id || !body.isConnected) return;
      INST.nTime = T.data.snaps.length; instRefreshHead();
    }
    const { snaps, size } = T.data; const on = S.settings.timeMachine !== false; const list = T.more ? snaps : snaps.slice(0, SHOW);
    body.innerHTML = `<div class="ip-tools"><span class="sub tm-lead">${Tx('Aurora sichert den Stand dieses Profils, bevor sich etwas ändert. Welten bleiben immer unberührt.')}</span>
      <div class="ip-tools-r"><button class="btn pri" data-act="tm-save">${icon('plus', 15)} ${Tx('Jetzt sichern')}</button></div></div>
      ${on ? '' : `<div class="tm-off">${Tx('Automatisches Sichern ist ausgeschaltet.')} <button class="btn sm" data-act="set-time">${Tx('Einschalten')}</button></div>`}
      ${snaps.length ? `<div class="tm-list">${list.map(row).join('')}</div>${snaps.length > list.length ? `<button class="btn ghost tm-all" data-act="tm-all">${Tx`${snaps.length - list.length} ältere zeigen`}</button>` : ''}
        <p class="ip-hint">${size > 1048576 ? Tx`Zusätzlich belegter Speicher: ${fmtBytes(size)}. Die 25 neuesten Stände bleiben, benannte immer.` : Tx('Die 25 neuesten Stände bleiben, benannte immer.')}</p>`
        : `<div class="ip-empty">${icon('history', 40)}<b>${Tx('Noch kein Stand gesichert')}</b><p>${Tx('Der erste entsteht von selbst, sobald du Mods änderst oder spielst.')}</p></div>`}`;
  }
  const refresh = () => { const b = $('#ibody'); const p = instProfile(); return b && p && INST.tab === 'time' ? render(b, p) : null; };

  async function ask(pid, sid) {
    const s = await guard(() => api('time:preview', pid, sid)); if (!s) return;
    const d = s.diff; const groups = [['add', Tx('Kommt zurück')], ['remove', Tx('Wird entfernt')], ['update', Tx('Andere Version')], ['on', Tx('Wird eingeschaltet')], ['off', Tx('Wird ausgeschaltet')]].map(([k, l]) => [l, d.items.filter((x) => x.k === k)]).filter(([, l]) => l.length);
    openModal(`<h1>${icon('history', 20)} ${Tx('Zurück zu diesem Stand?')}</h1><p class="sub keep">${s.name ? `${esc(s.name)} · ` : ''}${when(s.time)} · ${esc(`${loader(s.loader)} ${s.mc}`)}</p>
      <div class="tm-prev">${d.version ? `<div><small>${Tx('Version')}</small>${changes({ ...d, items: [] })}</div>` : ''}${groups.map(([l, x]) => `<div><small>${l} (${x.length})</small>${x.map(chip).join('')}</div>`).join('') || (d.version ? '' : `<p class="sub keep">${Tx('Mods und Packs sind gleich, nur Einstellungen können sich unterscheiden.')}</p>`)}</div>
      <label class="tm-opt"><input type="checkbox" id="tm-cfg" checked><span><b>${Tx('Einstellungen der Mods')}</b><small>${d.config ? (d.config === 1 ? Tx('1 Datei ist anders') : Tx`${d.config} Dateien sind anders`) : Tx('Unverändert')}</small></span></label>
      <label class="tm-opt"><input type="checkbox" id="tm-opt"><span><b>${Tx('Spieleinstellungen')}</b><small>${d.options ? Tx('Grafik, Tastenbelegung, Lautstärke') : Tx('Unverändert')}</small></span></label>
      <p class="sub keep">${Tx('Der jetzige Stand wird vorher gesichert. Welten bleiben unberührt.')}</p>
      <div class="foot"><button class="btn" id="tm-no">${Tx('Abbrechen')}</button><button class="btn pri" id="tm-yes">${Tx('Zurück hierher')}</button></div>`);
    $('#tm-no').onclick = closeModal;
    let force = false;
    $('#tm-yes').onclick = async () => {
      const b = $('#tm-yes'); const opts = { config: $('#tm-cfg').checked, options: $('#tm-opt').checked, force };
      b.disabled = true; b.innerHTML = `${spinner()} ${Tx('Moment …')}`;
      const r = await guard(() => api('time:restore', pid, sid, opts));
      if (!r) { b.disabled = false; b.textContent = Tx('Zurück hierher'); return; }
      if (r.missing.length) {
        force = true; b.disabled = false; b.textContent = Tx('Ohne diese Dateien fortfahren');
        $('.tm-prev').insertAdjacentHTML('beforeend', `<div class="tm-miss"><b>${Tx('Diese Dateien gibt es nicht mehr:')}</b> ${esc(r.missing.join(', '))}</div>`);
        return;
      }
      closeModal(); await reload();
      toast(Tx('Das Profil ist wieder auf dem gewählten Stand.'), 'ok');
      if (S.view === 'instance' && INST.id === pid) { INST.updates = {}; await go('instance'); }
    };
  }

  async function offer(pid) {
    const g = await api('time:lastGood', pid).catch(() => null); const foot = $('#modal.open .foot');
    if (!g || !foot || !$('#doc-x') || DOC.pid !== pid) return;
    foot.insertAdjacentHTML('beforebegin', `<button class="btn tm-offer" id="tm-good">${icon('history', 16)}<span>${Tx('Zurück zum letzten Stand, der lief')}<small>${when(g.time)}</small></span></button>`);
    $('#tm-good').onclick = () => ask(pid, g.id);
  }

  const find = (id) => T.data?.snaps.find((s) => s.id === id);
  Object.assign(actions, {
    'tm-back': (el) => ask(INST.id, el.dataset.id),
    'tm-save': async () => { const name = await window.Profiles.askName(Tx('Stand sichern'), when(Date.now())); if (!name) return; await guard(() => api('time:save', INST.id, name), Tx('Stand gesichert')); refresh(); },
    'tm-all': () => { T.more = true; render($('#ibody'), instProfile(), false); },
    'tm-more': (el) => { const s = find(el.dataset.id); if (!s) return; const data = { id: s.id };
      popMenu(el, [{ act: 'tm-name', data, icon: 'edit', label: s.name ? Tx('Umbenennen') : Tx('Benennen und behalten') }, ...(s.keep ? [{ act: 'tm-free', data, icon: 'x', label: Tx('Nicht mehr dauerhaft behalten') }] : []), '-', { act: 'tm-del', data, icon: 'trash', label: Tx('Löschen') }]); },
    'tm-name': async (el) => { const s = find(el.dataset.id); const name = s && await window.Profiles.askName(Tx('Stand benennen'), s.name || ''); if (name) { await guard(() => api('time:name', INST.id, s.id, name)); refresh(); } },
    'tm-free': async (el) => { await guard(() => api('time:name', INST.id, el.dataset.id, '')); refresh(); },
    'tm-del': async (el) => { if (!(await confirmDialog(Tx('Diesen Stand löschen?'), Tx('Das Profil selbst ändert sich dadurch nicht.'), { danger: true }))) return; await guard(() => api('time:remove', INST.id, el.dataset.id)); refresh(); },
    'set-time': async () => { await api('settings:save', { timeMachine: S.settings.timeMachine === false }); await reload(); if (S.view === 'settings') go('settings'); else render($('#ibody'), instProfile(), false); },
  });
  window.TimeMachine = { render: (b, p) => { T.more = false; return render(b, p); }, offer };
})();
