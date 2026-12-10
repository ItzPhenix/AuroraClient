import sys
import os
import numpy as np
from PIL import Image
from scipy import ndimage as nd

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
GUI = os.path.join(ROOT, 'mod', 'src', 'main', 'resources', 'assets', 'aurora_boost', 'textures', 'gui')
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(GUI, 'title_bg.jpg')
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None


def lum(a):
    return a[..., 0] * 0.299 + a[..., 1] * 0.587 + a[..., 2] * 0.114


def sky_mask(img):
    h, w, _ = img.shape
    l = nd.gaussian_filter(lum(img), 1.0)
    g = np.hypot(nd.sobel(l, 0), nd.sobel(l, 1))
    sat = img.max(2) - img.min(2)
    cand = (g < 0.045) & (sat < 0.42)
    cand[int(h * 0.62):] = False
    cand[:, :2] = cand[:, 2:4]
    cand[:, -2:] = cand[:, -4:-2]
    lab, n = nd.label(cand)
    top = set(np.unique(lab[0])) - {0}
    sky = np.isin(lab, list(top))
    holes, hn = nd.label(~sky)
    if hn:
        sizes = nd.sum(np.ones_like(holes), holes, range(1, hn + 1))
        bottom = set(np.unique(holes[-1])) - {0}
        keep = np.zeros(hn + 1, bool)
        for i, s in enumerate(sizes, 1):
            keep[i] = i in bottom
        sky = sky | ~keep[holes]
    pad = np.pad(sky, 4, mode='edge')
    pad = nd.binary_opening(pad, iterations=1)
    pad = nd.binary_closing(pad, iterations=2)
    sky = pad[4:-4, 4:-4]
    holes, hn = nd.label(~sky)
    if hn:
        bottom = set(np.unique(holes[-1])) - {0}
        sky = sky | ~np.isin(holes, list(bottom))
    yy = np.arange(h)[:, None]
    white = (img[..., 2] - img[..., 0] < -0.02) & (lum(img) > 0.6) & (img.max(2) - img.min(2) < 0.16) & (yy < h * 0.42)
    near = nd.binary_dilation(sky, iterations=40)
    sky = sky | (white & near)
    sky = nd.binary_closing(np.pad(sky, 4, mode='edge'), iterations=1)[4:-4, 4:-4]
    holes, hn = nd.label(~sky)
    if hn:
        bottom = set(np.unique(holes[-1])) - {0}
        sky = sky | ~np.isin(holes, list(bottom))
    sky[:3] = sky[3]
    lab, n = nd.label(sky)
    top = set(np.unique(lab[:4])) - {0}
    sky = np.isin(lab, list(top))
    return sky


def fill_rows(arr, valid):
    out = arr.copy()
    h, w = valid.shape
    xs = np.arange(w)
    for y in range(h):
        v = valid[y]
        if v.all() or not v.any():
            continue
        idx = np.where(v)[0]
        for c in range(out.shape[2]):
            out[y, ~v, c] = np.interp(xs[~v], idx, arr[y, idx, c])
    return out


def mirror_fill(arr, valid):
    out = arr.copy()
    h, w = valid.shape
    for y in range(h):
        v = valid[y]
        if v.all() or not v.any():
            continue
        x = 0
        while x < w:
            if v[x]:
                x += 1
                continue
            x1 = x
            while x1 < w and not v[x1]:
                x1 += 1
            n = x1 - x
            for i in range(n):
                if x - 1 - i >= 0 and (i < n // 2 or x1 >= w) and v[x - 1 - i]:
                    out[y, x + i] = out[y, x - 1 - i]
                elif x1 + i < w and v[x1 + i]:
                    out[y, x1 - 1 - i] = out[y, x1 + i]
            x = x1
    return out


def main():
    im = Image.open(SRC).convert('RGB')
    img = np.asarray(im).astype(np.float32) / 255.0
    h, w, _ = img.shape
    sky = sky_mask(img)
    rows = np.where(sky.any(1))[0]
    band = int(min(h, rows.max() + 24)) if len(rows) else int(h * 0.5)
    m = sky.astype(np.float32)
    num = nd.gaussian_filter(img * m[..., None], (70, 70, 0))
    den = nd.gaussian_filter(m, 70)[..., None]
    base = np.where(den > 1e-3, num / np.maximum(den, 1e-3), 0)
    base = fill_rows(base, den[..., 0] > 0.02)
    for y in range(h):
        if not (den[y, :, 0] > 0.02).any():
            base[y] = base[y - 1] if y > 0 else base[y]
    detail = img - base
    a = np.clip(np.abs(detail).max(2) / 0.075, 0, 1)
    a = np.where(sky, a, 0)
    ys = np.arange(h, dtype=np.float32)
    lo, hi = band * 0.62, band * 0.9
    still = np.clip((ys - lo) / (hi - lo), 0, 1)
    still = still * still * (3 - 2 * still)
    a = a * (1 - still)[:, None]
    col = np.where(a[..., None] > 1e-4, base + detail / np.maximum(a[..., None], 1e-4), base)
    col = np.clip(col, 0, 1)
    sky_b = sky[:band]
    prem = np.concatenate([col[:band] * a[:band, :, None], a[:band, :, None]], 2)
    prem = mirror_fill(prem, sky_b)
    f = w // 5
    tw = w - f
    tile = prem[:, f:].copy()
    t = np.linspace(0, 1, f, dtype=np.float32)[None, :, None]
    tile[:, tw - f:] = prem[:, w - f:] * (1 - t) + prem[:, :f] * t
    alpha = tile[..., 3:4]
    rgb = np.where(alpha > 1e-4, tile[..., :3] / np.maximum(alpha, 1e-4), 0)
    clouds = np.concatenate([np.clip(rgb, 0, 1), np.clip(alpha, 0, 1)], 2)
    Image.fromarray((clouds * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(GUI, 'title_clouds.png'), optimize=True)
    bs = Image.fromarray((np.clip(base, 0, 1) * 255 + 0.5).astype(np.uint8), 'RGB').resize((w // 4, h // 4), Image.BICUBIC)
    bs.save(os.path.join(GUI, 'title_sky.png'), optimize=True)
    soft = nd.gaussian_filter(sky.astype(np.float32), 0.7)
    mask = np.where(sky, soft, np.minimum(soft, 1.0)) * (1 - still)[:, None]
    Image.fromarray((np.clip(mask, 0, 1) * 255 + 0.5).astype(np.uint8), 'L').save(os.path.join(GUI, 'title_mask.png'), optimize=True)
    out = os.path.join(ROOT, 'renderer', 'assets', 'bg')
    os.makedirs(out, exist_ok=True)
    bs.save(os.path.join(out, 'winter-sky.jpg'), quality=88)
    Image.fromarray((clouds * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(out, 'winter-clouds.webp'), quality=86, method=6)
    ground = np.concatenate([img, 1 - np.clip(mask, 0, 1)[..., None]], 2)
    Image.fromarray((ground * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(out, 'winter-ground.webp'), quality=88, method=6)
    with open(os.path.join(out, 'winter.js'), 'w', encoding='utf8', newline='\n') as fh:
        fh.write('window.WINTER_BG = { w: %d, h: %d, tile: %d, band: %d };\n' % (w, h, tw, band))
    print('band', band, 'tile', tw, 'sky%', round(float(sky.mean()) * 100, 1))
    if PREVIEW:
        vis = img.copy()
        vis[sky] = vis[sky] * 0.4 + np.array([1, 0, 0.6]) * 0.6
        Image.fromarray((vis * 255).astype(np.uint8)).resize((w // 2, h // 2)).save(PREVIEW)


main()
