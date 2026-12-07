"""Umhaenge ab 0.6.47 (1024x512) samt Elytra-Bildern (192x352). Aufruf: python scripts/release/gen_more_capes.py
crafti08 = persoenliches Cape fuer Crafti_08 (gelb, schwarze 08, Orange)."""
import math, os, random
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
TEX = 'src/main/resources/assets/aurora_boost/textures'
CAPE_OUT = [ROOT / f'mod/{TEX}/cape', ROOT / 'renderer/assets/cosmetics/cape']
ELY_OUT = [ROOT / f'mod/{TEX}/elytra', ROOT / 'renderer/assets/cosmetics/elytra']
S, Q = 16, 4
FW, FH = 10 * S, 16 * S
W, H = FW * Q, FH * Q
EW, EH = 12 * 16 * 2, 22 * 16 * 2


def mix(a, b, t):
    t = max(0.0, min(1.0, t)); return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def hx(s): return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def stops(list_, t):
    t = max(0.0, min(1.0, t))
    for (a, ca), (b, cb) in zip(list_, list_[1:]):
        if t <= b: return mix(ca, cb, (t - a) / max(1e-6, b - a))
    return list_[-1][1]


def vgrad(w, h, st):
    im = Image.new('RGB', (1, h)); px = im.load()
    for y in range(h): px[0, y] = stops(st, y / h)
    return im.resize((w, h))


def add(im, layer, blur=0, k=1.0):
    if blur: layer = layer.filter(ImageFilter.GaussianBlur(blur))
    if k != 1.0: layer = ImageEnhance.Brightness(layer).enhance(k)
    return ImageChops.add(im, layer)


def layer(im): l = Image.new('RGB', im.size); return l, ImageDraw.Draw(l)


def stars(im, seed, n, y1=1.0, big=2.6):
    r = random.Random(seed); l, d = layer(im); w, h = im.size
    for _ in range(n):
        x, y, s, a = r.random() * w, r.random() * h * y1, r.uniform(0.6, big) * w / 640, r.uniform(.35, 1)
        d.ellipse([x - s, y - s, x + s, y + s], fill=(int(255 * a),) * 3)
    return add(add(im, l), l, 3)


def frame(im, outer, inner, w=14):
    d = ImageDraw.Draw(im); W_, H_ = im.size
    d.rectangle([0, 0, W_ - 1, H_ - 1], outline=outer, width=w)
    d.rectangle([w, w, W_ - 1 - w, H_ - 1 - w], outline=inner, width=5)
    return im


def hexes(w, h, r):
    dx, dy = r * math.sqrt(3), r * 1.5
    for j in range(-1, int(h / dy) + 2):
        for i in range(-1, int(w / dx) + 2):
            cx, cy = i * dx + (dx / 2 if j % 2 else 0), j * dy
            yield i, j, cx, cy, [(cx + r * math.cos(math.radians(60 * k + 30)), cy + r * math.sin(math.radians(60 * k + 30))) for k in range(6)]


def crafti08(w, h, cape):
    Y0, Y1, O, K = hx('FFE14D'), hx('F9B800'), hx('FF7A00'), hx('141210')
    im = vgrad(w, h, [(0, Y0), (.55, hx('FFCC1F')), (1, Y1)])
    d = ImageDraw.Draw(im); u = w / 640
    for i, j, cx, cy, p in hexes(w, h, 46 * u):
        d.line(p + [p[0]], fill=mix(Y1, hx('E09A00'), .35), width=max(1, int(3 * u)))
    rnd = random.Random(808)
    for i, j, cx, cy, p in hexes(w, h, 46 * u):
        if rnd.random() < .12: d.polygon(p, fill=mix(Y1, O, rnd.uniform(.25, .7)))
    if not cape:
        for k in range(5):
            y = h * (.14 + k * .2); d.polygon([(0, y), (w, y - h * .1), (w, y - h * .065), (0, y + h * .035)], fill=K)
            d.polygon([(0, y + h * .04), (w, y - h * .06), (w, y - h * .052), (0, y + h * .048)], fill=O)
        return im
    d.polygon([(0, 0), (w, 0), (w, h * .085), (w * .5, h * .15), (0, h * .085)], fill=K)
    d.line([(0, h * .097), (w * .5, h * .162), (w, h * .097)], fill=O, width=int(16 * u), joint='curve')
    y0 = h * .86
    d.rectangle([0, y0, w, h], fill=K)
    for k in range(-2, 9):
        x = k * 92 * u; d.polygon([(x, h), (x + 46 * u, h), (x + 46 * u + (h - y0) * .8, y0), (x + (h - y0) * .8, y0)], fill=O)
    d.rectangle([0, y0 - 16 * u, w, y0], fill=K)
    d.rectangle([0, y0 - 26 * u, w, y0 - 16 * u], fill=O)
    f = ImageFont.truetype('C:/Windows/Fonts/impact.ttf', int(500 * u)); t = '08'
    b = f.getbbox(t); tw, th = b[2] - b[0], b[3] - b[1]
    m = Image.new('L', (w, h), 0); ImageDraw.Draw(m).text(((w - tw) / 2 - b[0], h * .51 - th / 2 - b[1]), t, font=f, fill=255)
    fat = m.filter(ImageFilter.MaxFilter(29))
    sh = Image.new('L', (w, h), 0); sh.paste(fat, (int(8 * u), int(16 * u)))
    im.paste(hx('8A4A00'), (0, 0), sh.filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * .55)))
    im.paste(vgrad(w, h, [(0, hx('FFA23A')), (.5, O), (1, hx('E25500'))]), (0, 0), fat)
    im.paste(vgrad(w, h, [(.0, hx('3A332C')), (.42, K), (1, hx('060504'))]), (0, 0), m)
    edge = ImageChops.subtract(m, ImageChops.offset(m, 0, 7)); im.paste(hx('6B5F52'), (0, 0), edge.point(lambda v: int(v * .75)))
    return frame(im, K, O, 13)


def storm(w, h, cape):
    im = vgrad(w, h, [(0, hx('0B1020')), (.5, hx('24304E')), (1, hx('0E1526'))]); r = random.Random(3); u = w / 640
    for k in range(60):
        l, d = layer(im); x, y, s = r.uniform(-.1, 1.1) * w, r.choice([r.uniform(-.05, .3), r.uniform(.75, 1.05)]) * h, r.uniform(60, 150) * u
        d.ellipse([x - s * 1.4, y - s * .6, x + s * 1.4, y + s * .6], fill=mix((0, 0, 0), hx('3C4C78'), r.uniform(.15, .5))); im = add(im, l, 26 * u)

    def bolt(p, q, n, jit, out):
        if n == 0: out.append(p); return
        m = ((p[0] + q[0]) / 2 + r.uniform(-jit, jit), (p[1] + q[1]) / 2 + r.uniform(-jit, jit) * .4); bolt(p, m, n - 1, jit * .55, out); bolt(m, q, n - 1, jit * .55, out)
    for k in range(1 if cape else 3):
        pts = []; x = w * (.56 if cape else r.uniform(.2, .8)); bolt((x, h * .02), (w * (.42 if cape else r.uniform(.2, .8)), h * .93), 6, 120 * u, pts); pts.append((w * .42, h * .93))
        segs = [(pts, 13)]
        for s in (14, 24, 36, 46):
            b = []; e = (pts[s][0] + r.choice([-1, 1]) * r.uniform(120, 230) * u, pts[s][1] + r.uniform(90, 220) * u); bolt(pts[s], e, 4, 46 * u, b); b.append(e); segs.append((b, 6))
        for bl, c, ww in ((40, hx('3B6BFF'), 3.2), (14, hx('7FA8FF'), 1.6), (3, hx('CFE0FF'), 1.0), (0, (255, 255, 255), .55)):
            l, d = layer(im)
            for p, ww0 in segs: d.line(p, fill=c, width=max(1, int(ww0 * ww * u)), joint='curve')
            im = add(im, l, bl * u)
    l, d = layer(im)
    for _ in range(150): x, y, s = r.random() * w, r.random() * h, r.uniform(14, 40) * u; d.line([(x, y), (x - s * .28, y + s)], fill=(54, 66, 96), width=max(1, int(2 * u)))
    im = add(im, l); return frame(im, hx('1B2747'), hx('8FB4FF')) if cape else im


def honey(w, h, cape):
    im = Image.new('RGB', (w, h), hx('5A2A04')); d = ImageDraw.Draw(im); u = w / 640; r = random.Random(9)
    for i, j, cx, cy, p in hexes(w, h, 66 * u):
        t = cy / h + r.uniform(-.14, .14); c = stops([(0, hx('FFDF73')), (.45, hx('FFB01F')), (1, hx('B85A05'))], t)
        q = [(cx + (x - cx) * .9, cy + (y - cy) * .9) for x, y in p]; d.polygon(q, fill=mix(c, (70, 30, 0), .28))
        d.polygon([(cx + (x - cx) * .78, cy + (y - cy) * .78 + 3 * u) for x, y in p], fill=c)
        d.polygon([(cx + (x - cx) * .5 - 8 * u, cy + (y - cy) * .4 - 12 * u) for x, y in p], fill=mix(c, (255, 250, 210), .42))
    if not cape: return im
    for x0, w0, l0 in ((.0, .24, .2), (.2, .2, .34), (.37, .17, .16), (.5, .22, .27), (.68, .18, .13), (.8, .24, .23)):
        x1, x2, yb = x0 * w, (x0 + w0) * w, l0 * h
        for dx, c in ((6, hx('8A4300')), (0, hx('FFB92E'))): d.rectangle([x1 + dx, -5, x2 + dx, yb], fill=c); d.ellipse([x1 + dx, yb - (x2 - x1) / 2, x2 + dx, yb + (x2 - x1) / 2], fill=c)
        d.rounded_rectangle([x1 + 14 * u, h * .02, x1 + 24 * u, yb], 5 * u, fill=hx('FFE9A8'))
    d.rectangle([0, 0, w, h * .045], fill=hx('FFB92E'))
    cx, cy, s = w * .55, h * .66, 92 * u
    for k in (-1, 1): d.ellipse([cx + k * s * .55 - s * .62, cy - s * 1.5, cx + k * s * .55 + s * .62, cy - s * .2], fill=hx('EAF6FF'), outline=hx('3B2208'), width=int(7 * u))
    d.ellipse([cx - s * 1.25, cy - s * .75, cx + s * 1.25, cy + s * .75], fill=hx('FFCB2E'), outline=hx('2A1604'), width=int(10 * u))
    for k in (-.42, .12, .62): d.rounded_rectangle([cx + k * s - s * .13, cy - s * .7 * math.sqrt(1 - min(.9, k * k)), cx + k * s + s * .13, cy + s * .7 * math.sqrt(1 - min(.9, k * k))], 10 * u, fill=hx('2A1604'))
    for e in (-1.0,): d.ellipse([cx + e * s - 5, cy - s * .28, cx + e * s + 17 * u, cy - s * .28 + 24 * u], fill=hx('2A1604'))
    return frame(im, hx('5A2A04'), hx('FFD978'))


def alpen(w, h, cape):
    im = vgrad(w, h, [(0, hx('2B1B5E')), (.24, hx('A53A7A')), (.46, hx('FF8A4C')), (.6, hx('FFD08A')), (1, hx('FFD08A'))]); u = w / 640
    im = stars(im, 5, 60, .22); l, d = layer(im); d.ellipse([w * .5 - 88 * u, h * .4 - 88 * u, w * .5 + 88 * u, h * .4 + 88 * u], fill=hx('FFE9B0')); im = add(add(im, l), l, 50 * u, .8); d = ImageDraw.Draw(im); r = random.Random(12)

    def ridge(y, amp, c, snow=None, sd=1, step=40):
        rr = random.Random(sd); xs = [i * w / 8 - w * .1 for i in range(11)]; pts = [(x, h * (y - (rr.uniform(.35, 1) * amp if i % 2 else rr.uniform(0, .35) * amp))) for i, x in enumerate(xs)]
        d.polygon([(-w, h)] + pts + [(w * 2, h)], fill=c)
        if snow:
            for i in range(1, len(pts) - 1, 2):
                p, a, b = pts[i], pts[i - 1], pts[i + 1]; k = .42; la, lb = (p[0] + (a[0] - p[0]) * k, p[1] + (a[1] - p[1]) * k), (p[0] + (b[0] - p[0]) * k, p[1] + (b[1] - p[1]) * k)
                d.polygon([p, la, (p[0] - 18 * u, la[1] - 18 * u), (p[0], la[1] + 14 * u), (p[0] + 22 * u, lb[1] - 14 * u), lb], fill=snow)
    ridge(.66, .24, hx('7A3F78'), hx('FFD9C2'), 4); ridge(.71, .15, hx('4C2A66'), None, 6); ridge(.75, .08, hx('2C1B4C'), None, 8)
    ref = ImageOps_flip(im.crop((0, int(h * .5), w, int(h * .755)))).resize((w, h - int(h * .755))); im.paste(Image.blend(ref, Image.new('RGB', ref.size, hx('2C1B4C')), .42), (0, int(h * .755))); d = ImageDraw.Draw(im)
    for k in range(26): y = h * .77 + r.random() * h * .22; x = r.random() * w; L = r.uniform(30, 120) * u; d.line([(x, y), (x + L, y)], fill=mix(hx('FF9E6B'), hx('6A3B73'), r.random()), width=int(3 * u))
    for x in [i * 34 * u for i in range(-1, 21)]:
        if abs(x - w / 2) < w * .17: continue
        hh = r.uniform(90, 200) * u * (.6 + abs(x - w / 2) / w); y = h * .8 + r.uniform(0, 20) * u
        for k in range(4): d.polygon([(x, y - hh + hh * .2 * k), (x + hh * (.1 + .06 * k), y - hh * .62 + hh * .2 * k), (x - hh * (.1 + .06 * k), y - hh * .62 + hh * .2 * k)], fill=hx('160F2E'))
    return frame(im, hx('1C1238'), hx('FFB071')) if cape else im


def ImageOps_flip(im): return im.transpose(Image.FLIP_TOP_BOTTOM)


def koi(w, h, cape):
    im = vgrad(w, h, [(0, hx('0B3B45')), (.5, hx('0E5660')), (1, hx('062A35'))]); u = w / 640; r = random.Random(21)
    l, d = layer(im)
    for cx, cy, n in ((.25, .2, 5), (.8, .55, 6), (.3, .85, 5)):
        for k in range(n): R = (40 + k * 42) * u; d.ellipse([cx * w - R, cy * h - R * .8, cx * w + R, cy * h + R * .8], outline=mix((0, 0, 0), hx('3FB7B0'), .5 - k * .07), width=int(5 * u))
    im = add(im, l, 2); d = ImageDraw.Draw(im)
    for x, y, s in ((.86, .12, 74), (.1, .56, 64), (.84, .9, 84), (.14, .97, 60)):
        d.pieslice([x * w - s * u, y * h - s * u, x * w + s * u, y * h + s * u], 25, 335, fill=hx('1E7A4C')); d.pieslice([x * w - s * u * .84, y * h - s * u * .84, x * w + s * u * .84, y * h + s * u * .84], 28, 332, fill=hx('2FA066'))
        for a in range(40, 330, 36): d.line([(x * w, y * h), (x * w + math.cos(math.radians(a)) * s * u * .8, y * h + math.sin(math.radians(a)) * s * u * .8)], fill=hx('1E7A4C'), width=int(4 * u))
    for x, y in ((.84, .9), (.86, .12)):
        for k in range(8): a = k * math.pi / 4; px, py = x * w + math.cos(a) * 22 * u, y * h + math.sin(a) * 22 * u; d.ellipse([px - 17 * u, py - 17 * u, px + 17 * u, py + 17 * u], fill=mix(hx('FF9CC4'), (255, 255, 255), .2 + .4 * (k % 2)))
        d.ellipse([x * w - 12 * u, y * h - 12 * u, x * w + 12 * u, y * h + 12 * u], fill=hx('FFD45A'))

    def fish(cx, cy, rad, a0, a1, wd, base, spot, sd):
        rr = random.Random(sd); N = 60; P = []
        for k in range(N + 1):
            t = k / N; a = math.radians(a0 + (a1 - a0) * t); P.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad * 1.15, a, wd * (math.sin(min(1, t * 1.15 + .06) * math.pi) ** .62 if t < .83 else .16 + .2 * (1 - t))))
        l_, r_ = [(x + math.cos(a) * v, y + math.sin(a) * v) for x, y, a, v in P], [(x - math.cos(a) * v, y - math.sin(a) * v) for x, y, a, v in P]
        sd_ = Image.new('L', (w, h), 0); ImageDraw.Draw(sd_).polygon([(x + 18 * u, y + 26 * u) for x, y in l_ + r_[::-1]], fill=120); im.paste(hx('03191F'), (0, 0), sd_.filter(ImageFilter.GaussianBlur(10)))
        dd = ImageDraw.Draw(im); sg = 1 if a1 > a0 else -1
        for t, L in ((.3, 1.5), (.58, 1.0)):
            x, y, a, v = P[int(t * N)]
            for s in (-1, 1): b = a + (0 if s > 0 else math.pi); tx, ty = math.cos(b), math.sin(b); fx, fy = -math.sin(a) * sg, math.cos(a) * sg; dd.polygon([(x + tx * v * .8, y + ty * v * .8), (x + tx * v * (1 + L) + fx * v * .9, y + ty * v * (1 + L) + fy * v * .9), (x + tx * v * .7 + fx * v * 1.5, y + ty * v * .7 + fy * v * 1.5)], fill=mix(base, (255, 255, 255), .25))
        x, y, a, v = P[-1]; fx, fy = -math.sin(a) * sg, math.cos(a) * sg
        for s in (-1, 1): dd.polygon([(x, y), (x + fx * wd * 2.6 + math.cos(a) * s * wd * 1.25, y + fy * wd * 2.6 + math.sin(a) * s * wd * 1.25), (x + fx * wd * 1.4, y + fy * wd * 1.4)], fill=mix(base, spot, .45))
        dd.polygon(l_ + r_[::-1], fill=base); m = Image.new('L', (w, h), 0); ImageDraw.Draw(m).polygon(l_ + r_[::-1], fill=255); sp = Image.new('L', (w, h), 0); sp_d = ImageDraw.Draw(sp)
        for _ in range(6): k = rr.randint(4, 50); x, y, a, v = P[k]; R = rr.uniform(.6, 1.2) * wd; o = rr.uniform(-.5, .5) * wd; sp_d.ellipse([x + o - R, y - R * .9, x + o + R, y + R * .9], fill=255)
        im.paste(spot, (0, 0), ImageChops.multiply(m, sp)); dd = ImageDraw.Draw(im); dd.line([(x, y) for x, y, _, _ in P[6:52]], fill=mix(spot, (255, 255, 255), .25), width=int(5 * u))
        x, y, a, v = P[3]
        for s in (-1, 1): dd.ellipse([x + math.cos(a) * s * wd * .42 - 7 * u, y + math.sin(a) * s * wd * .42 - 7 * u, x + math.cos(a) * s * wd * .42 + 7 * u, y + math.sin(a) * s * wd * .42 + 7 * u], fill=hx('1B1010'))
    fish(w * .56, h * .42, 190 * u, 190, 345, 54 * u, hx('FFF6EC'), hx('FF5A1F'), 2); fish(w * .42, h * .62, 190 * u, 10, 165, 50 * u, hx('FFB43A'), hx('E8362A'), 5)
    return frame(im, hx('052028'), hx('FF8A4C')) if cape else im


def synthwave(w, h, cape):
    im = vgrad(w, h, [(0, hx('0E0630')), (.3, hx('3A0E66')), (.56, hx('C0247E')), (.6, hx('FF5FA2')), (.602, hx('120430')), (1, hx('1E0748'))]); u = w / 640; im = stars(im, 8, 110, .4); hor = h * .602
    R, cy = 205 * u, h * .42; sun = vgrad(w, h, [(.2, hx('FFF27A')), (.4, hx('FFB02E')), (.5, hx('FF4D8D')), (.64, hx('C81E9A'))]); m = Image.new('L', (w, h), 0); md = ImageDraw.Draw(m); md.ellipse([w / 2 - R, cy - R, w / 2 + R, cy + R], fill=255)
    y, g = cy - R * .02, 7 * u
    while y < cy + R: md.rectangle([0, y, w, y + g], fill=0); y += 30 * u; g += 2.6 * u
    md.rectangle([0, hor, w, h], fill=0); l = Image.new('RGB', im.size); l.paste(sun, (0, 0), m); im = add(im, l, 46 * u, .55); im.paste(sun, (0, 0), m); d = ImageDraw.Draw(im)
    for pts, c in (([(0, hor), (0, h * .5), (w * .1, h * .455), (w * .18, h * .53), (w * .27, h * .505), (w * .4, hor)], hx('1D0A4A')), ([(w, hor), (w, h * .49), (w * .9, h * .45), (w * .8, h * .53), (w * .72, h * .51), (w * .6, hor)], hx('1D0A4A'))): d.polygon(pts, fill=c); d.line(pts[1:], fill=hx('22E6FF'), width=int(4 * u))
    l, d = layer(im)
    for k in range(-14, 15): d.line([(w / 2 + k * 24 * u, hor), (w / 2 + k * 190 * u, h)], fill=hx('F03CC8'), width=int(5 * u))
    for k in range(13): y = hor + (h - hor) * (k / 12) ** 2.1; d.line([(0, y), (w, y)], fill=hx('F03CC8'), width=max(2, int((2 + k * .5) * u)))
    im = add(add(im, l), l, 9 * u); return frame(im, hx('1D0A4A'), hx('22E6FF')) if cape else im


def scales(w, h, cape):
    im = Image.new('RGB', (w, h), hx('1A0306')); d = ImageDraw.Draw(im); u = w / 640; r = random.Random(31); s = 58 * u
    for j in range(int(h / (s * .72)) + 2, -2, -1):
        for i in range(-1, int(w / (s * 2)) + 3):
            cx, cy = i * s * 2 + (s if j % 2 else 0), j * s * .72 * 1.0; dist = math.hypot((cx - w / 2) / w, (cy - h * .42) / h) * 1.5; c = stops([(0, hx('FFC24A')), (.22, hx('F0651A')), (.5, hx('B01822')), (1, hx('3C0710'))], dist + r.uniform(-.05, .05))
            for k, (q, f) in enumerate(((1.0, .35), (.93, .0), (.72, -.16), (.42, -.34))):
                cc = mix(c, (0, 0, 0), f) if f >= 0 else mix(c, (255, 236, 170), -f); d.polygon([(cx - s * q, cy - s * .1), (cx - s * .93 * q, cy + s * .62 * q), (cx - s * .42 * q, cy + s * 1.12 * q), (cx, cy + s * 1.45 * q), (cx + s * .42 * q, cy + s * 1.12 * q), (cx + s * .93 * q, cy + s * .62 * q), (cx + s * q, cy - s * .1)], fill=cc)
            d.line([(cx, cy + s * .1), (cx, cy + s * 1.2)], fill=mix(c, (255, 240, 190), .3), width=max(1, int(3 * u)))
    if not cape: return im
    cx, cy = w / 2, h * .4; l, dl = layer(im); dl.ellipse([cx - 130 * u, cy - 90 * u, cx + 130 * u, cy + 90 * u], fill=hx('FF8A1F')); im = add(im, l, 50 * u, .8); d = ImageDraw.Draw(im)
    eye = [(cx - 190 * u + 380 * u * t, cy - 96 * u * math.sin(t * math.pi)) for t in [k / 30 for k in range(31)]] + [(cx + 190 * u - 380 * u * t, cy + 96 * u * math.sin(t * math.pi)) for t in [k / 30 for k in range(31)]]
    d.polygon([(cx + (x - cx) * 1.2, cy + (y - cy) * 1.34) for x, y in eye], fill=hx('22040A')); m = Image.new('L', (w, h), 0); ImageDraw.Draw(m).polygon(eye, fill=255); iris = Image.new('RGB', (w, h), hx('7A1A00')); di = ImageDraw.Draw(iris)
    for k in range(60, 0, -1): di.ellipse([cx - 2.6 * k * u, cy - 2.6 * k * u, cx + 2.6 * k * u, cy + 2.6 * k * u], fill=stops([(0, hx('FFF9C4')), (.4, hx('FFC02E')), (.8, hx('E2560A')), (1, hx('7A1A00'))], k / 60))
    for k in range(48): a = k * math.tau / 48; di.line([(cx + math.cos(a) * 36 * u, cy + math.sin(a) * 36 * u), (cx + math.cos(a) * 150 * u, cy + math.sin(a) * 150 * u)], fill=hx('C2470A'), width=max(1, int(2 * u)))
    di.polygon([(cx, cy - 92 * u), (cx + 24 * u, cy), (cx, cy + 92 * u), (cx - 24 * u, cy)], fill=hx('120204')); di.ellipse([cx - 52 * u, cy - 52 * u, cx - 24 * u, cy - 24 * u], fill=(255, 255, 255)); im.paste(iris, (0, 0), m)
    return frame(im, hx('22040A'), hx('FFB02E'))


def eclipse(w, h, cape):
    im = vgrad(w, h, [(0, hx('04030C')), (.5, hx('120A26')), (1, hx('05040E'))]); u = w / 640; im = stars(im, 44, 220, 1.0, 2.4); cx, cy, R = w / 2, h * .42, 168 * u; r = random.Random(17)
    l, d = layer(im)
    for k in range(150):
        a = r.random() * math.tau; L = R * (1.15 + r.random() ** 2.4 * 1.5); s = .018 + r.random() * .03; d.polygon([(cx + math.cos(a - s) * R * .9, cy + math.sin(a - s) * R * .9), (cx + math.cos(a) * L, cy + math.sin(a) * L), (cx + math.cos(a + s) * R * .9, cy + math.sin(a + s) * R * .9)], fill=mix(hx('4A2A7A'), hx('FFB877'), r.random()))
    im = add(add(im, l, 12 * u, .75), l, 44 * u, .8); l, d = layer(im); d.ellipse([cx - R * 1.03, cy - R * 1.03, cx + R * 1.03, cy + R * 1.03], outline=hx('FFE7C2'), width=int(15 * u)); im = add(add(add(im, l, 3), l, 18 * u), l, 46 * u)
    d = ImageDraw.Draw(im); d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=hx('030208')); l, d = layer(im); x, y = cx + R * .72, cy - R * .72
    for s, b in ((46, 24), (24, 8), (13, 2)): d.ellipse([x - s * u, y - s * u, x + s * u, y + s * u], fill=hx('FFF3DC')); im = add(im, l, b * u)
    l, d = layer(im); d.line([(x - 150 * u, y), (x + 150 * u, y)], fill=hx('FFDFAE'), width=int(4 * u)); d.line([(x, y - 150 * u), (x, y + 150 * u)], fill=hx('FFDFAE'), width=int(4 * u)); im = add(im, l, 3)
    if not cape: return im
    d = ImageDraw.Draw(im)
    for k in range(9):
        px, py, s = w * (.14 + k * .09), h * (.86 + .03 * math.sin(k * math.pi / 8)), 20 * u; d.ellipse([px - s, py - s, px + s, py + s], fill=hx('E9DCC4')); o = (k - 4) / 4 * s * 2.1
        if k != 4: d.ellipse([px - s + (o if abs(o) > 1 else 0) + (s * .0), py - s, px + s + o, py + s] if o > 0 else [px - s + o, py - s, px + s + o, py + s], fill=hx('0A0718')) if abs(k - 4) < 4 else d.ellipse([px - s, py - s, px + s, py + s], fill=hx('0A0718'), outline=hx('6B5C8A'), width=int(3 * u))
    return frame(im, hx('0A0718'), hx('FFCF94'))


def holo(w, h, cape):
    r = random.Random(77); u = w / 640; nx, ny = 5, 8; P = {}
    for j in range(ny + 1):
        for i in range(nx + 1): P[i, j] = (w * i / nx + (r.uniform(-.32, .32) * w / nx if 0 < i < nx else 0), h * j / ny + (r.uniform(-.32, .32) * h / ny if 0 < j < ny else 0))
    im = Image.new('RGB', (w, h)); d = ImageDraw.Draw(im); import colorsys
    for j in range(ny):
        for i in range(nx):
            a, b, c, e = P[i, j], P[i + 1, j], P[i + 1, j + 1], P[i, j + 1]
            for tri in (((a, b, c), (a, c, e)) if (i + j) % 2 else ((a, b, e), (b, c, e))):
                cx, cy = sum(p[0] for p in tri) / 3, sum(p[1] for p in tri) / 3; v = (cx / w * .55 + cy / h * .9 + r.uniform(-.1, .1)) % 1; rgb = colorsys.hsv_to_rgb(v, r.uniform(.28, .52), r.uniform(.82, 1)); d.polygon(tri, fill=tuple(int(x * 255) for x in rgb)); d.line(list(tri) + [tri[0]], fill=mix(tuple(int(x * 255) for x in rgb), (255, 255, 255), .6), width=max(1, int(3 * u)))
    l, dl = layer(im)
    for x in (-.15, .28, .7): dl.polygon([(w * x, h), (w * (x + .14), h), (w * (x + .66), 0), (w * (x + .52), 0)], fill=(52, 52, 60))
    im = add(im, l, 16 * u)
    if not cape: return im
    logo = Image.open(ROOT / 'renderer/assets/logo.png').convert('RGBA').resize((int(w * .58),) * 2, Image.LANCZOS); x, y = int(w * .21), int(h * .25); sh = Image.new('L', (w, h), 0); sh.paste(logo.split()[3], (x, y)); im.paste(hx('2A1350'), (0, 0), sh.filter(ImageFilter.GaussianBlur(16)).point(lambda v: int(v * .8))); im.paste(logo, (x, y), logo)
    return frame(im, hx('F6F3FF'), hx('B99CFF'))


MOTIFS = {f.__name__: f for f in (crafti08, storm, honey, alpen, koi, synthwave, scales, eclipse, holo)}


def make(n, f):
    face = f(W, H, True).convert('RGB').resize((FW, FH), Image.LANCZOS)
    im = Image.new('RGBA', (64 * S, 32 * S), (0, 0, 0, 0)); im.paste(face, (S, S)); im.paste(ImageEnhance.Brightness(face).enhance(.6), (12 * S, S)); px, fp = im.load(), face.load()
    for i in range(FW):
        for j in range(S): px[S + i, j] = fp[i, 0] + (255,); px[11 * S + i, j] = fp[i, FH - 1] + (255,)
    for j in range(FH):
        for i in range(S): px[i, S + j] = fp[0, j] + (255,); px[11 * S + i, S + j] = fp[FW - 1, j] + (255,)
    ely = f(EW, EH, False).convert('RGB'); sh = Image.new('L', (EW, EH)); sp = sh.load()
    for j in range(EH):
        for i in range(EW): u, v = i / EW, j / EH; sp[i, j] = int(255 * max(.55, min(1, 1.02 - .3 * u * u - .1 * v)))
    ely = ImageChops.multiply(ely, Image.merge('RGB', (sh, sh, sh))).resize((EW // 2, EH // 2), Image.LANCZOS)
    for o in CAPE_OUT: im.save(o / f'{n}.png', optimize=True)
    for o in ELY_OUT: ely.save(o / f'{n}.png', optimize=True)
    return face, ely


if __name__ == '__main__':
    import sys
    sheet = Image.new('RGB', (len(MOTIFS) * (FW + 10), FH + EH // 2 + 30), (30, 30, 40))
    for i, (n, f) in enumerate(MOTIFS.items()):
        a, b = make(n, f); sheet.paste(a, (i * (FW + 10) + 5, 5)); sheet.paste(b.resize((FW, int(FW * EH / EW))), (i * (FW + 10) + 5, FH + 15))
    if len(sys.argv) > 1: sheet.save(sys.argv[1])
    print('Umhaenge:', len(MOTIFS))
