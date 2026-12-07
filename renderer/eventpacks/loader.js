(() => {
  const ls = {
    get: (k) => { try { return localStorage.getItem(k); } catch { return null; } },
    set: (k, v) => { try { if (v == null) localStorage.removeItem(k); else localStorage.setItem(k, v); } catch {  } },
  };
  const MANIFESTS = window.EVENT_PACK_MANIFESTS || [];
  const impls = {};
  let live = null;

  const enabled = () => ls.get('aurora-eventpacks') !== 'off';
  const isLive = (m) => { const n = Date.now(); return ls.get('aurora-eventpack-force') === m.id || (+new Date(m.start) <= n && n < +new Date(m.end)); };
  const current = () => (enabled() ? MANIFESTS.find(isLive) || null : null);

  function unload() {
    if (!live) return;
    try { impls[live.m.id]?.unmount?.(); } catch (e) { console.warn('Event-Pack unmount', e); }
    document.documentElement.classList.remove('ev-' + live.m.id);
    live.link?.remove(); live.script?.remove();
    delete impls[live.m.id];
    live = null;
  }
  function load(m) {
    document.documentElement.classList.add('ev-' + m.id);
    const link = document.createElement('link'); link.rel = 'stylesheet'; link.href = m.dir + 'pack.css';
    document.head.append(link);
    const script = document.createElement('script'); script.src = m.dir + 'pack.js';
    live = { m, link, script, ready: false };
    script.onload = () => { if (live && live.m === m) { live.ready = true; try { impls[m.id]?.mount?.(); } catch (e) { console.warn('Event-Pack mount', e); } window.EventPacks.onReady?.(m); } };
    document.body.append(script);
    if (m.accent) { document.documentElement.style.setProperty('--a1', m.accent[0]); document.documentElement.style.setProperty('--a2', m.accent[1]); }
    const sub = document.querySelector('.sp-sub'); if (m.splashSub && sub) sub.textContent = m.splashSub;
  }
  function sync() {
    const m = current();
    if ((live?.m || null) === m) return false;
    unload();
    if (m) load(m);
    return true;
  }
  const hook = (name) => (...a) => { if (live?.ready) { try { return impls[live.m.id]?.[name]?.(...a); } catch (e) { console.warn('Event-Pack ' + name, e); } } return undefined; };

  window.EventPacks = {
    manifests: MANIFESTS,
    current,
    available: () => MANIFESTS.find(isLive) || null,
    active: () => live?.m || null,
    accent: () => live?.m.accent || null,
    enabled,
    setEnabled(on) { ls.set('aurora-eventpacks', on ? null : 'off'); const changed = sync(); if (changed) window.EventPacks.onChange?.(); return changed; },
    define(id, impl) { impls[id] = impl; },
    sync,
    afterRender: hook('afterRender'),
    afterSide: hook('afterSide'),
    onCoins: hook('onCoins'),
    act: (el) => hook('act')(el.dataset.ev, el),
    onChange: null,
    onReady: null,
  };
  sync();
  setInterval(() => { if (sync()) window.EventPacks.onChange?.(); }, 60000);
})();
