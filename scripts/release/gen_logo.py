import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

SRC = Path(sys.argv[1])
ROOT = Path(__file__).resolve().parents[2]
RUST = ROOT / 'rust'


def flame():
    g = np.asarray(Image.open(SRC).convert('L'), dtype=np.float32)
    a = np.clip((g - 24.0) / (225.0 - 24.0), 0, 1)
    ys, xs = np.where(a > 0.5)
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    side = int(max(x1 - x0, y1 - y0) * 1.16)
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    pad = side // 2
    a = np.pad(a, pad)
    a = a[cy:cy + side, cx:cx + side]
    return a


def rgba(alpha, size):
    h, w = alpha.shape
    img = np.zeros((h, w, 4), dtype=np.uint8)
    img[..., :3] = 255
    img[..., 3] = (alpha * 255).astype(np.uint8)
    return Image.fromarray(img, 'RGBA').resize((size, size), Image.LANCZOS)


def strands(alpha):
    mask = alpha > 0.5
    lab, n = ndimage.label(mask)
    sizes = ndimage.sum(mask, lab, range(1, n + 1))
    order = np.argsort(-sizes)[:3]
    comps = [ndimage.binary_dilation(lab == (i + 1), iterations=3) for i in order]
    comps.sort(key=lambda m: np.where(m)[0].mean())
    out = []
    for m in comps:
        out.append(alpha * m)
    return out


def icon(alpha, size=1024):
    bg = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    grad = np.zeros((size, size, 4), dtype=np.uint8)
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32) / size
    t = np.clip(0.55 * xx + 0.45 * yy, 0, 1)
    c0 = np.array([46, 22, 110], dtype=np.float32)
    c1 = np.array([8, 10, 24], dtype=np.float32)
    for i in range(3):
        grad[..., i] = (c0[i] * (1 - t) + c1[i] * t).astype(np.uint8)
    grad[..., 3] = 255
    tile = Image.fromarray(grad, 'RGBA')
    m = Image.new('L', (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * 0.225), fill=255)
    bg.paste(tile, (0, 0), m)
    glow = rgba(alpha, int(size * 0.64)).filter(ImageFilter.GaussianBlur(size * 0.03))
    tint = Image.new('RGBA', glow.size, (139, 92, 246, 0))
    tint.putalpha(glow.getchannel('A').point(lambda v: int(v * 0.8)))
    mark = rgba(alpha, int(size * 0.64))
    off = ((size - mark.width) // 2, (size - mark.height) // 2)
    bg.alpha_composite(tint, off)
    bg.alpha_composite(mark, off)
    return bg


def save_set(folder, alpha, names=('logo.png', 'logo-256.png', 'logo-64.png', 'logo-32.png')):
    folder.mkdir(parents=True, exist_ok=True)
    for n, s in zip(names, (512, 256, 64, 32)):
        rgba(alpha, s).save(folder / n, optimize=True)


def main():
    alpha = flame()
    parts = strands(alpha)
    for dst in (ROOT / 'renderer' / 'assets', RUST / 'ui' / 'assets'):
        save_set(dst, alpha)
        for i, p in enumerate(parts, 1):
            rgba(p, 512).save(dst / f'logo-s{i}.png', optimize=True)
    ic = icon(alpha)
    ic.save(ROOT / 'build' / 'icon.png', optimize=True)
    ic.resize((256, 256), Image.LANCZOS).save(ROOT / 'build' / 'icon256.png', optimize=True)
    ic.save(ROOT / 'build' / 'icon.ico', sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    (RUST / 'src-tauri' / 'icons').mkdir(parents=True, exist_ok=True)
    ic.save(RUST / 'src-tauri' / 'icons' / 'icon.png', optimize=True)
    ic.save(RUST / 'src-tauri' / 'icons' / 'icon.ico', sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    ic.resize((256, 256), Image.LANCZOS).save(ROOT / 'renderer' / 'assets' / 'logo-icon-256.png', optimize=True)
    print('ok', len(parts))


main()
