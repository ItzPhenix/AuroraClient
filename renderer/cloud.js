(() => {
  const C = { st: null, worlds: [], login: false, err: '', busy: null, open: {} };
  const GB = 1073741824;
  const size = (n) => (n >= GB ? (n / GB).toFixed(n >= 100 * GB ? 0 : 1) + ' GB' : n >= 1048576 ? Math.round(n / 1048576) + ' MB' : Math.max(1, Math.round(n / 1024)) + ' KB').replace('.', Tx.lang === 'en' ? '.' : ',');
  const when = (t) => new Date(t).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' });
  const b = (act, label, cls = '', data = '') => `<button class="btn ${cls}" data-act="cloud" data-do="${act}" ${data}>${label}</button>`;

  function intro() {
    return Tx`<div class="head"><div><h1>AuroraCloud</h1><p class="sub">Sichere deine Welten und Launcher-Daten in deinem Aurora Account.</p></div></div>
    <div class="card cl-intro"><div class="cl-ic">${icon('cloud', 40)}</div>
      <div><h2>Mit deinem Aurora Account verbinden</h2>
        <ul><li>Welten und Launcher-Daten sichern, auf Wunsch automatisch nach dem Spielen</li><li>Auf jedem PC wiederherstellen; vorhandene Welten werden dabei nie überschrieben</li><li>Mit Aurora+ bekommst du 10 GB zusätzlichen Cloud-Speicher</li></ul>
        <p class="sub">Das ist freiwillig. Übertragen wird erst etwas, wenn du verbunden bist. Die Sicherungen liegen in deiner AuroraCloud im Ordner „Aurora Client“ und lassen sich auch dort ansehen.</p>
        ${C.err ? `<p class="cl-err">${esc(C.err)}</p>` : ''}
        ${C.login ? Tx`<div class="row"><span class="sub">${spinner()} Warte auf die Anmeldung im Browser …</span>${b('cancelLogin', Tx('Abbrechen'))}</div>` : b('connect', Tx`${icon('cloud', 16)} Verbinden`, 'pri')}
      </div></div>`;
  }
  function meter(st) {
    if (!st.limit) return Tx`<div class="cl-meter"><b>${size(st.used)}</b> <span class="sub">belegt, unbegrenzter Speicher</span></div>`;
    const pct = Math.min(100, (st.used / st.limit) * 100);
    return Tx`<div class="cl-meter"><div class="row" style="justify-content:space-between"><span><b>${size(st.used)}</b> <span class="sub">von ${size(st.limit)} belegt</span></span>${st.bonus ? Tx`<span class="pill acc">+${size(st.bonus)} durch Aurora+</span>` : ''}</div><div class="cl-bar ${pct > 92 ? 'full' : ''}"><i style="width:${Math.max(0.5, pct).toFixed(1)}%"></i></div></div>`;
  }
  function worldsHtml() {
    if (!C.worlds.length) return Tx('<p class="sub">Noch keine Welten auf diesem PC.</p>');
    return C.worlds.map((p) => {
      const n = p.worlds.filter((w) => !w.saved).length; const open = C.open[p.id] ?? C.worlds.length < 3;
      return `<div class="cl-grp"><div class="cl-gh" data-act="cloud" data-do="toggle" data-id="${esc(p.id)}"><b>${esc(p.name)}</b><span class="sub">${esc(p.mc)} · ${n ? Tx`${n} nicht gesichert` : Tx('alles gesichert')}</span></div>${open ? p.worlds.map((w) => Tx`<div class="cl-row"><span class="cl-dot ${w.saved ? 'ok' : ''}" title="${w.saved ? Tx('Gesichert') : Tx('Seit der letzten Sicherung geändert')}"></span><div class="info"><b>${esc(w.name)}</b><span>zuletzt gespielt ${when(w.mtime)}</span></div>${b('world', icon('cloudup', 15) + Tx(' Sichern'), 'sm', `data-pid="${esc(p.id)}" data-name="${esc(w.name)}"`)}${b('shareWorld', icon('send', 15) + Tx(' Teilen'), 'sm ghost', `data-pid="${esc(p.id)}" data-name="${esc(w.name)}"`)}</div>`).join('') : ''}</div>`;
    }).join('');
  }
  function backupsHtml(st) {
    const groups = new Map();
    for (const f of st.files) { if (f.kind === 'profile' || f.kind === 'shot') continue; const k = f.kind === 'data' ? 'data' : `${f.meta.profileName || ''} / ${f.meta.world || f.path}`; if (!groups.has(k)) groups.set(k, []); groups.get(k).push(f); }
    if (!groups.size) return Tx('<p class="sub">Noch keine Sicherungen in der Cloud.</p>');
    return [...groups].map(([k, l]) => `<div class="cl-grp"><div class="cl-gh still">${icon(k === 'data' ? 'settings' : 'globe', 15)} <b>${k === 'data' ? Tx('Launcher-Daten') : esc(l[0].meta.world || k)}</b><span class="sub">${k === 'data' ? '' : esc(`${l[0].meta.profileName || ''} · ${l[0].meta.mc || ''}`)}</span></div>${l.map((f) => Tx`<div class="cl-row"><div class="info"><b>${when(f.created)}</b><span>${size(f.size)}${f.meta.host ? ` · ${esc(f.meta.host)}` : ''}</span></div>${b(f.kind === 'data' ? 'restoreData' : 'restoreWorld', Tx('Wiederherstellen'), 'sm', `data-id="${f.id}"`)}${b('remove', icon('trash', 15), 'sm danger', `data-id="${f.id}" title="${Tx('Löschen')}"`)}</div>`).join('')}</div>`).join('');
  }
  function profilesHtml(st) {
    const cloud = new Map();
    for (const f of st.files.filter((x) => x.kind === 'profile').sort((a, b) => b.created - a.created)) if (!cloud.has(f.meta.profile)) cloud.set(f.meta.profile, f);
    const local = S.profiles.map((p) => { const c = cloud.get(p.id); return Tx`<div class="cl-row"><span class="cl-dot ${c ? 'ok' : ''}" title="${c ? Tx('In der Cloud') : Tx('Noch nicht in der Cloud')}"></span><div class="info"><b>${esc(p.name)}</b><span>${esc(p.mc)} · ${esc(p.loader)}${c ? ' · ' + Tx`hochgeladen ${when(c.created)}` : ''}</span></div>${b('upProfile', icon('cloudup', 15) + Tx(' Hochladen'), 'sm', `data-pid="${esc(p.id)}"`)}</div>`; }).join('');
    const remote = [...cloud.values()].map((f) => { const here = S.profiles.some((p) => p.id === f.meta.profile); return Tx`<div class="cl-row"><div class="info"><b>${esc(f.meta.profileName || f.meta.profile)}</b><span>${esc(f.meta.mc || '')} · ${esc(f.meta.loader || '')} · ${f.meta.mods || 0} Mods · ${when(f.created)}${f.meta.host ? ` · ${esc(f.meta.host)}` : ''}</span></div>${b('getProfile', here ? Tx('Abgleichen') : Tx('Auf diesem PC einrichten'), here ? 'sm' : 'sm pri', `data-id="${f.id}" data-here="${here ? 1 : ''}"`)}${b('remove', icon('trash', 15), 'sm danger', `data-id="${f.id}" title="${Tx('Löschen')}"`)}</div>`; }).join('');
    return Tx`<div class="card" style="margin-top:16px"><div class="row cl-h"><h2>Profile auf allen PCs</h2></div>
      <p class="sub">Lade ein Profil hoch und richte es auf einem anderen PC mit einem Klick genau so ein: Mods in denselben Versionen, Einstellungen, Tastenbelegung, Resource- und Shaderpacks und Serverliste. Mod-Dateien, die es nicht auf Modrinth gibt, kommen nicht mit.</p>
      <div class="grid g2 cl-cols"><div><h3 class="cl-sub">Auf diesem PC</h3>${local || Tx('<p class="sub">Keine Profile.</p>')}</div><div><h3 class="cl-sub">In der Cloud</h3>${remote || Tx('<p class="sub">Noch keine Profile in der Cloud.</p>')}</div></div></div>`;
  }
  function sharingHtml(st) {
    const shots = st.files.filter((f) => f.kind === 'shot').sort((a, b) => b.created - a.created);
    const byId = new Map(st.files.map((f) => [f.id, f]));
    const links = (st.shares || []).map((s) => { const f = byId.get(s.id); const name = f ? (f.kind === 'world' ? f.meta.world : f.meta.name || f.file) : Tx('Gelöschte Datei'); return Tx`<div class="cl-row"><span class="cl-ic2">${icon(f?.kind === 'world' ? 'globe' : 'image', 15)}</span><div class="info"><b>${esc(name)}</b><span>gültig bis ${when(s.until)} · ${s.hits} Aufrufe</span></div>${b('copy', icon('copy', 15) + Tx(' Kopieren'), 'sm', `data-url="${esc(s.url)}"`)}${b('unshare', icon('x', 15), 'sm danger', `data-token="${esc(s.token)}" title="${Tx('Link löschen')}"`)}</div>`; }).join('');
    const sh = shots.slice(0, 30).map((f) => Tx`<div class="cl-row"><span class="cl-ic2">${icon(f.meta.mime?.startsWith('video') ? 'play' : 'image', 15)}</span><div class="info"><b>${esc(f.meta.name || f.file)}</b><span>${esc(f.meta.profileName || '')} · ${size(f.size)} · ${when(f.created)}</span></div>${b('share', icon('send', 15) + Tx(' Link'), 'sm', `data-id="${f.id}"`)}${b('remove', icon('trash', 15), 'sm danger', `data-id="${f.id}" title="${Tx('Löschen')}"`)}</div>`).join('');
    return Tx`<div class="grid g2 cl-cols" style="margin-top:16px">
      <div class="card"><div class="row cl-h"><h2>Geteilte Links (${(st.shares || []).length})</h2></div><p class="sub">Jeder mit dem Link kann die Datei ansehen oder herunterladen, bis er abläuft. Du kannst Links jederzeit löschen.</p>${links || Tx('<p class="sub">Noch keine Links. Teile Screenshots und Clips in der Galerie oder Welten hier oben.</p>')}</div>
      <div><div class="card"><div class="row cl-h"><h2>Geteilte Welt öffnen</h2></div><p class="sub">Ein Freund hat dir einen Link zu seiner Welt geschickt? Füge ihn hier ein.</p>
        <div class="row" style="flex-wrap:nowrap"><input type="text" id="cl-link" placeholder="https://cloud.irgendwas.net/…" style="flex:1">${b('openLink', Tx('Öffnen'), 'pri')}</div></div>
        <div class="card" style="margin-top:16px"><div class="row cl-h"><h2>Galerie in der Cloud (${shots.length})</h2></div>${sh || Tx('<p class="sub">Lade Screenshots in der Galerie hoch oder schalte das automatische Hochladen ein.</p>')}</div></div></div>`;
  }
  const daysSel = (id) => `<select id="${id}"><option value="1">${Tx('1 Tag')}</option><option value="7" selected>${Tx('7 Tage')}</option><option value="30">${Tx('30 Tage')}</option></select>`;
  function main(st) {
    const s = st.settings; const sw = (k, on) => `<div class="sw ${on ? 'on' : ''}" data-act="cloud" data-do="set" data-k="${k}"></div>`;
    return Tx`<div class="head"><div><h1>AuroraCloud</h1><p class="sub keep">Verbunden als <b>${esc(st.account)}</b></p></div><div class="row">${b('web', Tx`${icon('globe', 15)} Im Browser öffnen`)}${b('disconnect', Tx('Trennen'), 'ghost')}</div></div>
    <div class="card">${meter(st)}<div id="cl-busy"></div></div>
    <div class="grid g2 cl-cols">
      <div class="card"><div class="row cl-h"><h2>Welten auf diesem PC</h2>${b('all', Tx`${icon('cloudup', 15)} Alle geänderten sichern`, 'sm pri')}</div>${worldsHtml()}</div>
      <div><div class="card"><div class="row cl-h"><h2>Launcher-Daten</h2>${b('data', Tx`${icon('cloudup', 15)} Jetzt sichern`, 'sm pri')}</div><p class="sub">Profile, Einstellungen, Configs, Mod-Listen, Skins und Cosmetics-Auswahl. Konten und Passwörter sind nie dabei.</p></div>
        <div class="card" style="margin-top:16px"><h2>Automatisch</h2>
          ${srow(Tx('Welten nach dem Spielen sichern'), Tx('Nur Welten, die sich geändert haben.'), sw('autoWorlds', s.autoWorlds))}
          ${srow(Tx('Launcher-Daten täglich sichern'), '', sw('autoData', s.autoData))}
          ${srow(Tx('Neue Screenshots hochladen'), Tx('Nach dem Spielen landen neue Screenshots in der Galerie der Cloud.'), sw('autoShots', s.autoShots))}
          ${srow(Tx('Aufbewahren'), Tx('Je Welt so viele Sicherungen, ältere werden gelöscht.'), `<select id="cl-keep">${[1, 3, 5, 10].map((n) => `<option value="${n}" ${s.keep === n ? 'selected' : ''}>${n}</option>`).join('')}</select>`)}</div></div>
    </div>
    ${profilesHtml(st)}
    ${sharingHtml(st)}
    <div class="card" style="margin-top:16px"><div class="row cl-h"><h2>Sicherungen in der Cloud (${st.files.filter((f) => f.kind === 'world' || f.kind === 'data').length})</h2></div>${backupsHtml(st)}</div>`;
  }
  function busyHtml() {
    const x = C.busy; if (!x) return '';
    return `<div class="cl-busy"><div class="row" style="justify-content:space-between"><span>${spinner()} <b>${esc(x.label)}</b> <span class="sub">${esc(x.stage || '')} ${x.pct ? `${x.pct} %` : ''}</span></span>${b('cancel', Tx('Abbrechen'), 'sm')}</div><div class="cl-bar"><i style="width:${x.pct || 0}%"></i></div></div>`;
  }
  function paintBusy() { const n = $('#cl-busy'); if (n) n.innerHTML = busyHtml(); document.querySelectorAll('.view [data-act="cloud"]').forEach((e) => { if (['world', 'all', 'data', 'restoreWorld', 'restoreData', 'remove', 'disconnect', 'upProfile', 'getProfile', 'shareWorld', 'openLink', 'share'].includes(e.dataset.do)) e.disabled = !!C.busy; }); }

  async function view() {
    if (!isPlus()) return Tx`<div class="empty">${icon('cloud', 44)}<h1>AuroraCloud</h1><p>Die AuroraCloud gibt es nur mit Aurora+. Deine Sicherungen bleiben erhalten; du findest sie auf cloud.irgendwas.net.</p></div>`;
    try {
      C.st = await api('cloud:status'); C.busy = C.st.busy;
      if (!C.st.connected) return intro();
      if (!C.st.plus) return Tx`<div class="empty">${icon('cloud', 44)}<h1>AuroraCloud</h1><p>Die AuroraCloud gibt es nur mit Aurora+.</p></div>`;
      C.worlds = await api('cloud:worlds');
      C.err = '';
      return main(C.st);
    } catch (e) {
      if (!(await api('cloud:status').then((s) => s.connected).catch(() => true))) { C.err = e.message; return intro(); }
      return Tx`<div class="empty">${icon('cloud', 44)}<h1>AuroraCloud</h1><p>${esc(e.message)}</p><br><div class="row" style="justify-content:center">${b('reload', Tx('Erneut versuchen'), 'pri')}${b('disconnect', Tx('Trennen'), 'ghost')}</div></div>`;
    }
  }
  function after() {
    paintBusy();
    const k = $('#cl-keep'); if (k) k.onchange = () => guard(() => api('cloud:settings', { keep: Number(k.value) }));
  }
  const show = () => { if (S.view === 'cloud') go('cloud'); };
  async function job(fn, ok) { const r = await guard(fn); if (r !== undefined) { const t = typeof ok === 'function' ? ok(r) : ok; if (t) toast(t, 'ok'); for (const f of (r?.failed || []).slice(0, 4)) toast(f, 'err', 8000); } show(); return r; }
  const file = (el) => C.st?.files.find((f) => f.id === Number(el.dataset.id));

  const DO = {
    async connect() { C.login = true; C.err = ''; show(); try { await api('cloud:connect'); toast(Tx('Mit der AuroraCloud verbunden'), 'ok'); } catch (e) { C.err = e.message; } C.login = false; show(); },
    cancelLogin: () => api('cloud:cancelLogin'),
    async disconnect() { if (!await confirmDialog(Tx('AuroraCloud trennen?'), Tx('Deine Sicherungen bleiben in der Cloud. Der Zusatzspeicher von Aurora+ gilt, sobald du dich wieder verbindest.'))) return; await guard(() => api('cloud:disconnect')); C.worlds = []; show(); },
    web: () => window.open('https://cloud.irgendwas.net/', '_blank'),
    reload: () => show(),
    cancel: () => api('cloud:cancel'),
    toggle: (el) => { C.open[el.dataset.id] = !(C.open[el.dataset.id] ?? C.worlds.length < 3); show(); },
    world: (el) => job(() => api('cloud:backupWorld', el.dataset.pid, el.dataset.name), Tx('Welt gesichert')),
    all: () => job(() => api('cloud:backupAll'), (r) => (r.count ? Tx`${r.count} ${r.count === 1 ? Tx('Welt') : Tx('Welten')} gesichert` : Tx('Alle Welten sind schon gesichert.'))),
    data: () => job(() => api('cloud:backupData'), Tx('Launcher-Daten gesichert')),
    set: async (el) => { const k = el.dataset.k; const on = !el.classList.contains('on'); el.classList.toggle('on', on); await guard(() => api('cloud:settings', { [k]: on })); },
    async restoreWorld(el) {
      const f = file(el); if (!f) return;
      openModal(Tx`<h1>Welt wiederherstellen</h1><p class="sub">„${esc(f.meta.world)}“ vom ${when(f.created)}. Gibt es die Welt schon, wird sie unter neuem Namen daneben gelegt.</p>
        <div class="field" style="margin-top:14px"><label>In dieses Profil</label><select id="cl-pid">${S.profiles.map((p) => `<option value="${esc(p.id)}" ${p.id === (S.profiles.some((x) => x.id === f.meta.profile) ? f.meta.profile : S.selectedProfile) ? 'selected' : ''}>${esc(p.name)} (${esc(p.mc)})</option>`).join('')}</select></div>
        <div class="foot"><button class="btn" id="cl-x">Abbrechen</button><button class="btn pri" id="cl-y">Wiederherstellen</button></div>`);
      $('#cl-x').onclick = closeModal;
      $('#cl-y').onclick = () => { const pid = $('#cl-pid').value; closeModal(); job(() => api('cloud:restoreWorld', f.id, pid), (r) => Tx`Wiederhergestellt als „${r.name}“`); };
    },
    async restoreData(el) {
      const f = file(el); if (!f) return;
      if (!await confirmDialog(Tx('Launcher-Daten wiederherstellen?'), Tx('Einstellungen und Configs werden auf den Stand der Sicherung gebracht, fehlende Profile angelegt und ihre Mods nachgeladen. Der jetzige Stand wird vorher im Datenordner unter „cloud-sicherung“ abgelegt.'))) return;
      const r = await job(() => api('cloud:restoreData', f.id), (x) => Tx`Wiederhergestellt, ${x.profiles} Profile neu angelegt`);
      if (r) await reload();
    },
    async remove(el) { const f = file(el); if (!f) return; const what = f.kind === 'data' ? Tx('Launcher-Daten') : f.kind === 'profile' ? esc(f.meta.profileName || '') : f.kind === 'shot' ? esc(f.meta.name || f.file) : esc(f.meta.world || ''); if (!await confirmDialog(Tx('Aus der Cloud löschen?'), Tx`${what} vom ${when(f.created)} wird endgültig aus der Cloud gelöscht. Links darauf funktionieren dann nicht mehr.`, { danger: true })) return; await guard(() => api('cloud:remove', f.id), Tx('Gelöscht')); show(); },
    upProfile: (el) => job(() => api('cloud:uploadProfile', el.dataset.pid), Tx('Profil hochgeladen')),
    async getProfile(el) {
      const f = file(el); if (!f) return;
      const here = !!el.dataset.here;
      if (!await confirmDialog(here ? Tx('Profil abgleichen?') : Tx('Profil einrichten?'), here ? Tx`„${esc(f.meta.profileName)}“ wird auf den Stand vom ${when(f.created)} gebracht: Mods, Einstellungen und Packs. Der jetzige Stand wird vorher im Datenordner unter „cloud-sicherung“ abgelegt.` : Tx`„${esc(f.meta.profileName)}“ wird auf diesem PC angelegt und seine Mods werden geladen.`)) return;
      const r = await job(() => api('cloud:restoreProfile', f.id), (x) => (x.fresh ? Tx`„${x.name}“ ist eingerichtet` : Tx`„${x.name}“ ist abgeglichen`));
      if (r) await reload();
    },
    shareWorld(el) {
      const friends = (S.hub?.friends || []).map((f) => f.name);
      openModal(Tx`<h1>Welt teilen</h1><p class="sub">„${esc(el.dataset.name)}“ wird in deine AuroraCloud hochgeladen. Mit dem Link kann sie jeder im Aurora Client öffnen, bis der Link abläuft.</p>
        <div class="field" style="margin-top:14px"><label>Gültig für</label>${daysSel('cl-days')}</div>
        <div class="field"><label>Gleich an einen Freund schicken (optional)</label><select id="cl-to"><option value="">${Tx('Niemandem, nur Link kopieren')}</option>${friends.map((n) => `<option value="${esc(n)}">${esc(n)}</option>`).join('')}</select></div>
        <div class="foot"><button class="btn" id="cl-x">Abbrechen</button><button class="btn pri" id="cl-y">Hochladen und teilen</button></div>`);
      $('#cl-x').onclick = closeModal;
      $('#cl-y').onclick = () => { const days = Number($('#cl-days').value); const to = $('#cl-to').value; closeModal(); job(() => api('cloud:shareWorld', el.dataset.pid, el.dataset.name, days, to), to ? Tx`Link kopiert und an ${to} geschickt` : Tx('Link in die Zwischenablage kopiert')); };
    },
    share(el) {
      const f = file(el); if (!f) return;
      openModal(Tx`<h1>Link erstellen</h1><p class="sub">${esc(f.meta.name || f.file)}</p><div class="field" style="margin-top:14px"><label>Gültig für</label>${daysSel('cl-days')}</div>
        <div class="foot"><button class="btn" id="cl-x">Abbrechen</button><button class="btn pri" id="cl-y">Link erstellen</button></div>`);
      $('#cl-x').onclick = closeModal;
      $('#cl-y').onclick = () => { const days = Number($('#cl-days').value); closeModal(); job(() => api('cloud:share', f.id, days), Tx('Link in die Zwischenablage kopiert')); };
    },
    copy: (el) => { navigator.clipboard.writeText(el.dataset.url).then(() => toast(Tx('Link kopiert'), 'ok')); },
    async unshare(el) { await guard(() => api('cloud:unshare', el.dataset.token)); toast(Tx('Link gelöscht'), 'ok'); show(); },
    async openLink() {
      const url = $('#cl-link')?.value.trim(); if (!url) return;
      const info = await guard(() => api('cloud:sharedInfo', url)); if (!info) return;
      if (info.kind !== 'world') { window.open(url, '_blank'); return; }
      const fit = S.profiles.filter((p) => p.mc === info.mc);
      openModal(Tx`<h1>Geteilte Welt</h1><p class="sub"><b>${esc(info.world)}</b>${info.from ? Tx` von ${esc(info.from)}` : ''} · ${esc(info.mc || '')} ${esc(info.loader || '')} · ${size(info.size)}</p>
        <div class="field" style="margin-top:14px"><label>In dieses Profil</label><select id="cl-pid">${(fit.length ? fit : S.profiles).map((p) => `<option value="${esc(p.id)}">${esc(p.name)} (${esc(p.mc)})</option>`).join('')}</select></div>
        ${fit.length ? '' : Tx`<p class="sub">Du hast kein Profil mit Minecraft ${esc(info.mc || '')}. Die Welt kann in einer anderen Version Fehler haben.</p>`}
        <div class="foot"><button class="btn" id="cl-x">Abbrechen</button><button class="btn pri" id="cl-y">Herunterladen</button></div>`);
      $('#cl-x').onclick = closeModal;
      $('#cl-y').onclick = () => { const pid = $('#cl-pid').value; closeModal(); job(() => api('cloud:importWorld', url, pid), (r) => Tx`Welt „${r.name}“ ist da`); };
    },
  };
  aurora.on('cloud-progress', (x) => { const was = C.busy; C.busy = x; if (S.view !== 'cloud') return; if (!x && was) show(); else paintBusy(); });
  window.AuroraCloud = { view, after, act: (el) => DO[el.dataset.do]?.(el) };
})();
