const STEPS = [0.8, 0.9, 1, 1.1, 1.25, 1.5];
const MIN_W = 760, MIN_H = 460;

const clean = (v) => (STEPS.includes(+v) ? +v : 1);
function limit(w, h) { return Math.max(0.8, Math.floor(Math.min(w / MIN_W, h / MIN_H) * 100) / 100); }
function next(v, dir) { return dir ? STEPS[Math.max(0, Math.min(STEPS.length - 1, STEPS.indexOf(clean(v)) + dir))] : 1; }

function attach(win, read, write, emit) {
  let last = 0;
  let symbol = '#e6e8ff';
  const state = () => { const [w, h] = win.getContentSize(); const value = clean(read()); return { value, factor: Math.min(value, limit(w, h)) }; };
  const apply = (force) => {
    if (win.isDestroyed()) return null;
    const s = state();
    if (force || s.factor !== last) {
      last = s.factor;
      win.webContents.setZoomFactor(s.factor);
      if (process.platform !== 'darwin') { try { win.setTitleBarOverlay({ color: '#00000000', symbolColor: symbol, height: Math.round(40 * s.factor) }); } catch {  } }
      emit('ui-scale', s);
    }
    return s;
  };
  win.webContents.on('dom-ready', () => apply(true));
  win.on('resize', () => apply(false));
  win.webContents.on('before-input-event', (e, input) => {
    if (input.type !== 'keyDown' || input.alt || !(input.control || input.meta)) return;
    const dir = { '+': 1, '=': 1, '-': -1, _: -1, 0: 0 }[input.key];
    if (dir === undefined) return;
    e.preventDefault();
    const v = next(read(), dir);
    if (v !== clean(read())) write(v);
    emit('ui-scale', { ...apply(true), key: true });
  });
  const tint = (color) => { if (color === symbol) return; symbol = color; apply(true); };
  return { apply, state, tint };
}

module.exports = { STEPS, attach, clean, limit, next };
