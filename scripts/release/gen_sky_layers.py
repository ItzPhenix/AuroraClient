import sys
import os
import json
import numpy as np
from PIL import Image
from scipy import ndimage as nd

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'renderer', 'assets', 'bg', 'sky')
MOD = os.path.join(ROOT, 'mod', 'src', 'main', 'resources', 'assets', 'aurora_boost', 'textures', 'gui', 'sky')
PHASES = ['night', 'dusk', 'gold', 'day']
W = np.array([0.299, 0.587, 0.114], np.float32)
ROWS = 96


def load(path):
    return np.asarray(Image.open(path).convert('RGB')).astype(np.float32) / 255.0


def grad(a, s=1.2, med=0):
    l = a @ W
    if med:
        l = nd.median_filter(l, med)
    l = nd.gaussian_filter(l, s)
    return np.hypot(nd.sobel(l, 0), nd.sobel(l, 1))


def demed(a, k=5):
    return np.stack([nd.median_filter(a[..., c], k) for c in range(3)], -1)


def rough_sky(imgs):
    g = np.maximum.reduce([grad(imgs['day']), grad(imgs['gold']), grad(imgs['night'], 1.5, 7), grad(imgs['dusk'], 1.5, 7)])
    cand = g < 0.08
    bad, nb = nd.label(~cand)
    if nb:
        sizes = nd.sum(np.ones_like(bad), bad, range(1, nb + 1))
        small = np.zeros(nb + 1, bool)
        small[1:] = sizes < 400
        cand = cand | small[bad]
    h, w = cand.shape
    first = np.argmin(cand, axis=0)
    first[cand.all(0)] = h
    return first


def sky_ref(a, first, core):
    h, w, _ = a.shape
    m = core.astype(np.float32)
    num = nd.gaussian_filter(a * m[..., None], (30, 30, 0))
    den = nd.gaussian_filter(m, 30)[..., None]
    r = num / np.maximum(den, 1e-4)
    lim = np.clip(first - 14, 0, h - 1)
    out = r.copy()
    for x in range(w):
        out[lim[x]:, x] = r[lim[x], x]
    return out


def main():
    args = dict(a.split('=', 1) for a in sys.argv[1:])
    imgs = {p: load(args[p]) for p in ('day', 'gold', 'dusk')}
    nights = [load(f) for f in args['night'].split(',')]
    imgs['night'] = np.median(np.stack(nights), 0) if len(nights) > 1 else nights[0]
    h, w, _ = imgs['day'].shape
    first = rough_sky(imgs)
    rows = np.arange(h)[:, None]
    sky0 = rows < first[None, :]
    core = nd.binary_erosion(sky0, iterations=10)
    clean = {p: (demed(imgs[p]) if p in ('night', 'dusk') else imgs[p]) for p in PHASES}
    refs = {p: sky_ref(clean[p], first, core) for p in PHASES}
    D = np.zeros((h, w), np.float32)
    for p in PHASES:
        D = np.maximum(D, np.abs(clean[p] - refs[p]).max(2))
    edge = np.zeros(w, int)
    for x in range(w):
        y = max(0, first[x] - 14)
        while y < h and D[y, x] < 0.06:
            y += 1
        edge[x] = y
    sky = rows < edge[None, :]
    band = nd.binary_dilation(sky, iterations=5) & ~sky
    soft = np.clip((D - 0.035) / (0.16 - 0.035), 0, 1)
    alpha = np.where(sky, 0.0, 1.0).astype(np.float32)
    alpha = np.where(band, np.maximum(soft, 0.0), alpha)
    band2 = nd.binary_dilation(sky, iterations=2) & ~sky
    alpha = np.where(band2, np.minimum(alpha, nd.gaussian_filter(alpha, 0.6)), alpha)
    alpha = np.clip(alpha, 0, 1)
    solid = alpha > 0.995
    idx = nd.distance_transform_edt(~solid, return_distances=False, return_indices=True)
    horizon = int(edge.max())
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(MOD, exist_ok=True)
    a3 = np.maximum(alpha, 1e-3)[..., None]
    for p in PHASES:
        img = imgs[p]
        fg = (img - (1 - alpha[..., None]) * refs[p]) / a3
        fg = np.where(alpha[..., None] > 0.02, np.clip(fg, 0, 1), img)
        fg = np.where(solid[..., None], img, fg)
        fill = fg[idx[0], idx[1]]
        fg = np.where((alpha < 0.02)[..., None], fill, fg)
        rgba = np.concatenate([fg, alpha[..., None]], 2)
        Image.fromarray((rgba * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, f'ground-{p}.webp'), quality=90, method=6)
        Image.fromarray((fg * 255 + 0.5).astype(np.uint8), 'RGB').save(os.path.join(MOD, f'ground_{p}.jpg'), quality=92, subsampling=0)
    Image.fromarray((alpha * 255 + 0.5).astype(np.uint8), 'L').save(os.path.join(MOD, 'mask.png'), optimize=True)
    n = imgs['night']
    lum = n @ W
    warm = (n[..., 0] - n[..., 2] > 0.12) & (lum > 0.32) & (n[..., 0] > 0.42) & (alpha > 0.5)
    lab, nl = nd.label(warm)
    if nl:
        sizes = nd.sum(np.ones_like(lab), lab, range(1, nl + 1))
        keep = np.zeros(nl + 1, bool)
        keep[1:] = sizes >= 3
        warm = keep[lab]
    src = n * warm[..., None]
    glow = nd.gaussian_filter(src, (5, 5, 0)) * 1.9 + nd.gaussian_filter(src, (22, 22, 0)) * 3.2 + nd.gaussian_filter(src, (60, 60, 0)) * 3.0
    tint = np.array([1.0, 0.62, 0.3], np.float32)
    gl = np.clip(glow.max(2, keepdims=True) * tint, 0, 1)
    small = Image.fromarray((gl * 255 + 0.5).astype(np.uint8), 'RGB').resize((w // 2, h // 2), Image.BILINEAR)
    small.save(os.path.join(OUT, 'lights.webp'), quality=88, method=6)
    small.save(os.path.join(MOD, 'lights.jpg'), quality=90)
    grads = {}
    for p in PHASES:
        cols = []
        for third in range(3):
            x0, x1 = third * w // 3, (third + 1) * w // 3
            col = []
            for i in range(ROWS):
                y = min(horizon - 1, int(i * horizon / (ROWS - 1)))
                yy = slice(max(0, y - 3), y + 4)
                m = sky[yy, x0:x1]
                if m.sum() < 20:
                    col.append(col[-1] if col else [0.5, 0.6, 0.7])
                    continue
                v = clean[p][yy, x0:x1][m]
                col.append(np.median(v, 0).tolist())
            arr = np.array(col, np.float32)
            arr = nd.gaussian_filter1d(arr, 1.2, axis=0)
            cols.append([[round(float(c), 4) for c in r] for r in arr])
        grads[p] = cols
    meta = {'w': w, 'h': h, 'horizon': round(horizon / h, 4), 'rows': ROWS, 'phases': PHASES, 'grad': grads}
    with open(os.path.join(OUT, 'sky.js'), 'w', encoding='utf8', newline='\n') as f:
        f.write('window.AURORA_SKY = ' + json.dumps(meta, separators=(',', ':')) + ';\n')
    with open(os.path.join(MOD, 'sky.json'), 'w', encoding='utf8', newline='\n') as f:
        json.dump(meta, f, separators=(',', ':'))
    print('horizon', horizon, round(horizon / h, 4), 'sky%', round(float(sky.mean()) * 100, 1), 'lights px', int(warm.sum()))
    if 'preview' in args:
        bg = np.zeros_like(imgs['day']) + np.array([1, 0, 0.6], np.float32)
        for p in PHASES:
            fg = np.asarray(Image.open(os.path.join(OUT, f'ground-{p}.webp'))).astype(np.float32) / 255
            comp = fg[..., :3] * fg[..., 3:] + bg * (1 - fg[..., 3:])
            Image.fromarray((comp * 255).astype(np.uint8)).save(os.path.join(args['preview'], f'comp_{p}.png'))


main()
