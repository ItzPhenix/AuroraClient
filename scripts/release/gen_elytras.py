"""Bilder fuer die Elytren der Umhaenge (192x352, ein Fluegel 12x22 Einheiten): gleiche Muster wie die Umhaenge (gen_capes_hd.py),
aber ohne Logo, dazu passende Motive. Aufruf: python scripts/release/gen_elytras.py (Pillow)"""
import math, os, random
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
OUT = [ROOT / 'mod/src/main/resources/assets/aurora_boost/textures/elytra', ROOT / 'renderer/assets/cosmetics/elytra']
src = (ROOT / 'scripts/release/gen_capes_hd.py').read_text(encoding='utf8')
P = {'math': math, 'random': random, 'os': os}
exec(src[src.index('def hexc'):src.index('logo = Image.open')], P)
exec(src[src.index('# Muster in Basis'):src.index('def fill_region')], P)
hexc, mix, CAPES = P['hexc'], P['mix'], P['CAPES']
S, Q = 16, 2
W, H = 12 * S * Q, 22 * S * Q
K = S * Q


def base(f):
    im = Image.new('RGB', (W, H)); px = im.load()
    for j in range(H):
        for i in range(W):
            px[i, j] = tuple(f(i / W * 9.99, j / H * 15.99))
    return im


def spots(im, pts, col, a=255, blur=0.0):
    """Leuchtpunkte [(x, y, r)] in Einheiten additiv auftragen."""
    l = Image.new('RGB', im.size); d = ImageDraw.Draw(l); c = tuple(int(v * a / 255) for v in col)
    for x, y, r in pts: d.ellipse([(x - r) * K, (y - r) * K, (x + r) * K, (y + r) * K], fill=c)
    if blur: l = l.filter(ImageFilter.GaussianBlur(blur * K))
    return ImageChops.add(im, l)


def lines(im, segs, col, w, a=255, blur=0.0):
    l = Image.new('RGB', im.size); d = ImageDraw.Draw(l); c = tuple(int(v * a / 255) for v in col)
    for s in segs: d.line([(x * K, y * K) for x, y in s], fill=c, width=max(1, int(w * K)), joint='curve')
    if blur: l = l.filter(ImageFilter.GaussianBlur(blur * K))
    return ImageChops.add(im, l)


def scatter(seed, n, r0, r1):
    r = random.Random(seed)
    return [(r.uniform(0, 12), r.uniform(0, 22), r.uniform(r0, r1)) for _ in range(n)]


def flake(x, y, r):
    s = []
    for k in range(6):
        a = k * math.pi / 3
        p = lambda t, o=0.0: (x + math.cos(a + o) * r * t, y + math.sin(a + o) * r * t)
        s += [[p(0), p(1)], [p(0.55), p(0.85, 0.35)], [p(0.55), p(0.85, -0.35)]]
    return s


def flower(im, x, y, r, col, mid):
    d = ImageDraw.Draw(im)
    for k in range(5):
        a = k * math.tau / 5 - 0.3; cx, cy = x + math.cos(a) * r * 0.55, y + math.sin(a) * r * 0.55
        d.ellipse([(cx - r * .48) * K, (cy - r * .48) * K, (cx + r * .48) * K, (cy + r * .48) * K], fill=col)
    d.ellipse([(x - r * .22) * K, (y - r * .22) * K, (x + r * .22) * K, (y + r * .22) * K], fill=mid)


def wave(y, amp, f, ph): return [(x / 8, y + amp * math.sin(x / 8 * f + ph)) for x in range(0, 97, 2)]


def extra(n, im):
    R = random.Random(n)
    if n in ('galaxy', 'void', 'midnight', 'aurora'):
        col = {'galaxy': (216, 110, 255), 'void': (124, 58, 237), 'midnight': (70, 120, 255), 'aurora': (120, 255, 220)}[n]
        im = spots(im, scatter(n, 9, 1.4, 3.2), col, 120, 1.6)
        if n == 'aurora':
            for k in range(5): im = lines(im, [wave(3 + k * 4, 1.5, 0.7, k * 1.4)], (150, 255, 230), 1.3, 110, 0.5)
        im = spots(im, scatter(n + 's', 120, 0.03, 0.09), (255, 255, 255), 230)
        return spots(im, scatter(n + 'b', 12, 0.12, 0.2), (255, 255, 255), 255, 0.08)
    if n == 'sakura':
        for x, y, r in scatter(n, 20, 0.8, 1.5): flower(im, x, y, r, mix((255, 170, 205), (255, 240, 247), R.random()), (214, 60, 120))
    if n == 'cherry':
        for x, y, r in scatter(n, 16, 0.6, 1.1): flower(im, x, y, r, mix((255, 130, 150), (255, 205, 215), R.random()), (120, 10, 40))
    if n == 'forest':
        for x, y, r in scatter(n, 26, 0.8, 1.6): im = lines(im, [[(x, y), (x + r, y + r * 1.3)], [(x + r * .4, y + r * .5), (x + r, y + r * .5)], [(x + r * .4, y + r * .5), (x + r * .3, y + r * 1.2)]], (90, 150, 40), 0.12, 160)
    if n in ('frost', 'advent2026'):
        for x, y, r in scatter(n, 13 if n == 'frost' else 16, 0.5, 1.7): im = lines(im, flake(x, y, r), (255, 255, 255) if n == 'frost' else (255, 214, 120), 0.12, 150)
    if n in ('gold', 'royal'):
        for k in range(6): im = lines(im, [wave(1.5 + k * 3.8, 1.0, 1.05, k * 2.0)], (255, 230, 150), 0.18, 190)
        im = spots(im, scatter(n, 40, 0.05, 0.14), (255, 240, 190), 220)
    if n in ('flame', 'lava', 'ember', 'sunset'): im = spots(spots(im, scatter(n, 12, 0.6, 1.7), (255, 120, 20), 110, 0.9), scatter(n + 'e', 60, 0.04, 0.13), (255, 225, 140), 230)
    if n == 'ocean': im = spots(im, scatter(n, 34, 0.1, 0.4), (120, 200, 220), 110)
    if n == 'neon': im = ImageChops.add(im, im.filter(ImageFilter.GaussianBlur(0.35 * K)))
    if n == 'toxic': im = spots(spots(im, scatter(n, 18, 0.4, 1.0), (120, 255, 30), 120, 0.4), scatter(n + 'b', 30, 0.1, 0.3), (190, 255, 90), 200)
    if n == 'rainbow': im = spots(im, scatter(n, 60, 0.05, 0.15), (255, 255, 255), 200)
    if n == 'emerald': im = lines(im, [[(R.uniform(-2, 14), R.uniform(-2, 24)), (R.uniform(-2, 14), R.uniform(-2, 24))] for _ in range(22)], (120, 255, 200), 0.1, 110)
    if n in ('carbon', 'steel'): im = lines(im, [[(x, -1), (x + 3, 23)] for x in (1.5, 4.5, 7.5, 10)], (90, 110, 130), 0.5, 80, 0.3)
    if n == 'matrix': im = ImageChops.add(im, im.filter(ImageFilter.GaussianBlur(0.4 * K)))
    if n == 'candy': im = spots(im, scatter(n, 34, 0.12, 0.28), (40, 60, 90), 90)
    return im


def special(n):
    if n == 'spezi':
        bands = [hexc(c) for c in ('#f6b21a', '#ee7a1b', '#e3262e', '#e4228c', '#4e2a86')]
        im = base(lambda x, y: bands[int(max(0, min(4, math.floor(y / 16 * 5 + 0.55 * math.sin(x / 10 * math.tau + y * 0.2)))))]).filter(ImageFilter.GaussianBlur(0.9 * K))
        return spots(im, scatter(n, 46, 0.1, 0.42), (255, 235, 190), 70)
    if n == 'monster':
        im = base(lambda x, y: mix((150, 160, 174), (248, 250, 253), 0.5 + 0.5 * math.sin((x * 0.11 + y * 0.12) * math.pi * 1.6 + math.sin(y * 0.2) * 0.9))).filter(ImageFilter.GaussianBlur(0.5 * K))
        R = random.Random(4); segs = []
        for _ in range(16):
            p = (R.uniform(0, 12), R.uniform(0, 22)); s = [p]
            for _ in range(4): p = (p[0] + R.uniform(-1.4, 1.4), p[1] + R.uniform(0.3, 1.8)); s.append(p)
            segs.append(s)
        dark = Image.new('RGB', im.size); d = ImageDraw.Draw(dark)
        for s in segs: d.line([(x * K, y * K) for x, y in s], fill=(150, 130, 120), width=int(0.22 * K))
        return lines(ImageChops.subtract(im, dark), segs, (0, 60, 90), 0.1, 255)
    if n == 'advent2026':
        im = base(lambda x, y: mix((96, 10, 28), (18, 34, 78), min(1, y / 15)))
        im = spots(im, scatter(n + 's', 90, 0.03, 0.1), (255, 245, 225), 220)
        im = extra(n, im); d = ImageDraw.Draw(im)
        d.polygon([(0, H)] + [(x / 8 * K, (19.6 + 0.7 * math.sin(x / 8 * 0.9)) * K) for x in range(0, 98, 2)] + [(W, H)], fill=(232, 241, 252))
        return im
    raise KeyError(n)


def finish(im):
    """Plastischer Verlauf: zur Schulter heller, zur Hinterkante dunkler."""
    sh = Image.new('L', im.size); px = sh.load()
    for j in range(H):
        for i in range(W):
            u, v = i / W, j / H
            px[i, j] = int(255 * max(0.55, min(1, 1.02 - 0.30 * u * u - 0.10 * v)))
    return ImageChops.multiply(im, Image.merge('RGB', (sh, sh, sh))).resize((W // Q, H // Q), Image.LANCZOS)


for o in OUT: o.mkdir(parents=True, exist_ok=True)
total = 0
for n in list(CAPES) + ['monster', 'spezi', 'advent2026']:
    im = finish(special(n) if n in ('monster', 'spezi', 'advent2026') else extra(n, base(CAPES[n][0])))
    for o in OUT: im.save(o / f'{n}.png', optimize=True)
    total += (OUT[0] / f'{n}.png').stat().st_size
print('Elytren:', len(CAPES) + 3, total // 1024, 'KB')
