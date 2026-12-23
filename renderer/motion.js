(() => {
  const GROUPS = ['.seg', '.subnav', '.ip-tabs', '.st-cats', '.set-nav', '.cs-seg'];
  const GROUP_SEL = GROUPS.join(',');
  const EASE = 'cubic-bezier(.2, .8, .2, 1)';
  const WAIT = 1500;
  const calm = matchMedia('(prefers-reduced-motion: reduce)');
  const still = () => calm.matches || document.hidden;

  function poll(check) {
    const end = performance.now() + WAIT;
    const step = () => { if (!check() && performance.now() < end) requestAnimationFrame(step); };
    requestAnimationFrame(step);
  }

  function boxIn(group, btn) {
    const g = group.getBoundingClientRect(), b = btn.getBoundingClientRect();
    const k = group.offsetWidth ? g.width / group.offsetWidth : 1;
    const l = (b.left - g.left) / k + group.scrollLeft, t = (b.top - g.top) / k + group.scrollTop;
    return { l, t, r: l + b.width / k, b: t + b.height / k };
  }

  function pillBox(group, btn) {
    const box = boxIn(group, btn);
    const cs = getComputedStyle(btn, '::before');
    const n = (v) => parseFloat(v) || 0;
    return { l: box.l + n(cs.left), t: box.t + n(cs.top), r: box.r - n(cs.right), b: box.b - n(cs.bottom) };
  }

  const activeOf = (group) => [...group.children].find((c) => c.tagName === 'BUTTON' && c.classList.contains('on'));

  let glideSeq = 0;
  function glide(target) {
    const group = target.closest(GROUP_SEL);
    const btn = group && target.closest('button');
    const old = btn && btn.parentElement === group && activeOf(group);
    if (!old || old === btn) return;
    const seq = ++glideSeq;
    const from = pillBox(group, old);
    const oldIx = [...group.children].indexOf(old);
    const count = group.children.length;
    const sel = group.id ? '#' + CSS.escape(group.id) : GROUPS.find((s) => group.matches(s));
    const at = [...document.querySelectorAll(sel)].indexOf(group);
    poll(() => {
      if (seq !== glideSeq) return true;
      const now = group.isConnected ? group : document.querySelectorAll(sel)[at];
      const on = now && now.children.length === count && activeOf(now);
      if (!on || [...now.children].indexOf(on) === oldIx) return false;
      const to = boxIn(now, on);
      const px = (v) => v.toFixed(1) + 'px';
      on.animate([
        { left: px(from.l - to.l), top: px(from.t - to.t), right: px(to.r - from.r), bottom: px(to.b - from.b) },
        { left: '0px', top: '0px', right: '0px', bottom: '0px' },
      ], { duration: 240, easing: EASE, pseudoElement: '::before' });
      return true;
    });
  }

  const keyOf = (sw) => JSON.stringify(Object.entries(sw.dataset).sort());
  const twins = (key) => [...document.querySelectorAll('.sw')].filter((n) => keyOf(n) === key);
  function flip(target) {
    const sw = target.closest('.sw');
    if (!sw) return;
    const was = sw.classList.contains('on');
    const key = keyOf(sw);
    const at = twins(key).indexOf(sw);
    const knob = getComputedStyle(sw, '::after').transform;
    let turned = 0;
    poll(() => {
      if (sw.isConnected) {
        if (!turned && sw.classList.contains('on') !== was) turned = performance.now();
        return turned && performance.now() - turned > 220;
      }
      const now = twins(key)[at];
      if (!now) return false;
      if (now.classList.contains('on') === was) return false;
      const opts = { duration: 200, easing: EASE };
      now.animate([{ transform: knob }, {}], { ...opts, pseudoElement: '::after' });
      now.animate([{ opacity: was ? 1 : 0 }, {}], { ...opts, pseudoElement: '::before' });
      return true;
    });
  }

  document.addEventListener('click', (e) => {
    if (still() || !(e.target instanceof Element)) return;
    glide(e.target);
    flip(e.target);
  }, true);

  function clearGhosts() {
    const list = document.querySelectorAll('.modal-ghost');
    list.forEach((n) => n.remove());
    return list.length;
  }

  function leaveModal(modal) {
    const dialog = modal.classList.contains('open') && modal.querySelector(':scope > .dialog');
    if (!dialog || still()) return;
    clearGhosts();
    const cs = getComputedStyle(modal);
    const ghost = document.createElement('div');
    ghost.className = 'modal-ghost';
    ghost.setAttribute('aria-hidden', 'true');
    ghost.inert = true;
    ghost.style.backgroundColor = cs.backgroundColor;
    ghost.style.backdropFilter = cs.backdropFilter;
    const scrolled = [dialog, ...dialog.querySelectorAll('*')].filter((n) => n.scrollTop || n.scrollLeft).map((n) => [n, n.scrollTop, n.scrollLeft]);
    dialog.querySelectorAll('video, audio').forEach((n) => n.pause());
    dialog.querySelectorAll('[id]').forEach((n) => n.removeAttribute('id'));
    ghost.append(dialog);
    modal.before(ghost);
    for (const [n, top, left] of scrolled) { n.style.scrollBehavior = 'auto'; n.scrollTop = top; n.scrollLeft = left; }
    setTimeout(() => ghost.remove(), 150);
  }

  function leaveMenu(menu) {
    if (!menu) return;
    if (still()) { menu.remove(); return; }
    menu.removeAttribute('id');
    menu.inert = true;
    menu.classList.add('menu-ghost');
    setTimeout(() => menu.remove(), 100);
  }

  window.Motion = { leaveModal, leaveMenu, clearGhosts };
})();
