const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { pathToFileURL } = require('url');
const P = require('./paths');
const Tx = require('../../renderer/i18n');

const DIR = path.join(P.root, 'backgrounds');
const IMAGES = ['png', 'jpg', 'jpeg', 'webp', 'gif', 'avif', 'bmp'];
const VIDEOS = ['mp4', 'webm', 'mov', 'm4v', 'mkv'];
const NAME = new RegExp(`^bg-[0-9a-f]{12}\\.(${[...IMAGES, ...VIDEOS].join('|')})$`);
const MAX_IMAGE = 80 * 2 ** 20;
const MAX_VIDEO = 2 ** 30;
const MAX_READ = 400 * 2 ** 20;

const extOf = (f) => path.extname(String(f)).slice(1).toLowerCase();
const kindOf = (f) => (VIDEOS.includes(extOf(f)) ? 'video' : IMAGES.includes(extOf(f)) ? 'image' : '');
const valid = (f) => NAME.test(String(f || ''));
const full = (f) => { if (!valid(f)) throw new Error(Tx('Ungültiger Dateiname')); return path.join(DIR, f); };
const num = (v, min, max, d) => (Number.isFinite(+v) && v !== null && v !== '' ? Math.min(max, Math.max(min, Math.round(+v))) : d);
const colors = (a) => (Array.isArray(a) && a.length === 2 && a.every((c) => /^#[0-9a-f]{6}$/i.test(c)) ? a.map(String) : null);

function clean(b) {
  b = b || {};
  const file = valid(b.file) ? b.file : '';
  return { on: !!b.on && !!file, file, kind: kindOf(file), name: String(b.name || '').slice(0, 200), blur: num(b.blur, 0, 40, 0), bright: num(b.bright, 30, 120, 80), auto: !!b.auto, accent: colors(b.accent) };
}

function view(b) {
  const out = clean(b);
  const found = !!out.file && fs.existsSync(path.join(DIR, out.file));
  if (!found) return { ...out, on: false, file: '', url: '' };
  return { ...out, url: pathToFileURL(path.join(DIR, out.file)).href };
}

async function add(src) {
  const kind = kindOf(src);
  if (!kind) throw new Error(Tx('Dieses Dateiformat geht nicht. Nimm ein Bild (PNG, JPG, WebP, GIF) oder ein Video (MP4, WebM).'));
  const st = await fs.promises.stat(src);
  if (!st.isFile()) throw new Error(Tx('Datei nicht gefunden'));
  if (st.size > (kind === 'video' ? MAX_VIDEO : MAX_IMAGE)) throw new Error(kind === 'video' ? Tx('Das Video ist zu groß (höchstens 1 GB).') : Tx('Das Bild ist zu groß (höchstens 80 MB).'));
  await fs.promises.mkdir(DIR, { recursive: true });
  const file = `bg-${crypto.randomBytes(6).toString('hex')}.${extOf(src)}`;
  await fs.promises.copyFile(src, path.join(DIR, file));
  return { file, kind, name: path.basename(src), url: pathToFileURL(path.join(DIR, file)).href };
}

async function prune(keep) {
  let list = [];
  try { list = await fs.promises.readdir(DIR); } catch { return; }
  for (const f of list) if (valid(f) && f !== keep) { try { await fs.promises.unlink(path.join(DIR, f)); } catch {  } }
}

async function read(file) {
  const f = full(file);
  if ((await fs.promises.stat(f)).size > MAX_READ) return null;
  return fs.promises.readFile(f);
}

module.exports = { IMAGES, VIDEOS, clean, view, add, prune, read };
