(() => {
  const KEY = 'aurora-bg';
  const get = () => { try { return localStorage.getItem(KEY) === 'winter'; } catch { return false; } };
  let root = null;

  function build() {
    const m = window.WINTER_BG || { w: 2560, h: 1440, tile: 2048, band: 677 };
    const el = document.createElement('div');
    el.className = 'wbg';
    el.setAttribute('aria-hidden', 'true');
    const f = m.w - m.tile;
    el.style.setProperty('--wbg-arw', String(m.w / m.h));
    el.style.setProperty('--wbg-arh', String(m.h / m.w));
    el.style.setProperty('--wbg-left', `${((f - m.tile) / m.w) * 100}%`);
    el.style.setProperty('--wbg-width', `${((4 * m.tile) / m.w) * 100}%`);
    el.style.setProperty('--wbg-band', `${(m.band / m.h) * 100}%`);
    el.innerHTML = '<div class="wbg-box"><img class="wbg-sky" src="assets/bg/winter-sky.jpg" alt=""><div class="wbg-clouds"></div><img class="wbg-ground" src="assets/bg/winter-ground.webp" alt=""></div><div class="wbg-shade"></div>';
    const anchor = document.querySelector('.app');
    document.body.insertBefore(el, anchor);
    return el;
  }

  function apply(on) {
    document.documentElement.classList.toggle('wbg-on', on);
    if (on && !root) root = build();
  }

  function set(on) {
    try { localStorage.setItem(KEY, on ? 'winter' : 'off'); } catch {}
    apply(on);
  }

  window.WinterBg = { enabled: get, set };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', () => apply(get()));
  else apply(get());
})();
