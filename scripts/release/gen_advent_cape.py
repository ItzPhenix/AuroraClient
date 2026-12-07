"""Exklusiver Umhang "Advent 2026" (1024x512, wie die Marken-Umhaenge). Aufruf: python scripts/release/gen_advent_cape.py"""
import math, os, random
from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..')).replace('\\', '/')
RES = 'src/main/resources/assets/aurora_boost/textures/'
OUT = [f'{ROOT}/mod/{RES}cape/advent2026.png', f'{ROOT}/mod-1.20.1/{RES}cape/advent2026.png', f'{ROOT}/renderer/assets/cosmetics/cape/advent2026.png']
S, Q = 16, 4
FW, FH = 10 * S, 16 * S
W, H = FW * Q, FH * Q
rnd = random.Random(2026)
mix = lambda a, b, t: tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def glow(im, x, y, r, col, a):
    g = Image.new('RGBA', im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(g)
    for k in range(18, 0, -1):
        d.ellipse([x - r * k / 18, y - r * k / 18, x + r * k / 18, y + r * k / 18], fill=col + (int(a * (1 - k / 18) ** 2),))
    im.alpha_composite(g)


def fir(d, x, y, h, col, snow):
    w = h * .5
    for i in range(5):
        ty, by, hw = y - h + h * .84 * i / 5, y - h + h * .84 * (i + 1.5) / 5, w / 2 * (i + 1.2) / 5.2
        d.polygon([(x, ty), (x + hw, by), (x, by - h * .03), (x - hw, by)], fill=col)
        d.polygon([(x, ty), (x - hw, by), (x - hw * .55, by - h * .02), (x + hw * .12, ty + h * .07)], fill=snow)


def ball(im, x, y, r, col):
    d = ImageDraw.Draw(im)
    for k in range(int(r), 0, -1):
        t = 1 - k / r
        d.ellipse([x - k - r * .22 * t, y - k - r * .25 * t, x + k - r * .22 * t, y + k - r * .25 * t], fill=mix(mix(col, (0, 0, 0), .4), mix(col, (255, 255, 255), .8 * t ** 5), min(1, t * 2)) + (255,))


def face():
    im = Image.new('RGBA', (W, H)); d = ImageDraw.Draw(im)
    for y in range(H):
        t = y / H
        c = mix((92, 8, 24), (30, 14, 52), min(1, t / .5)) if t < .5 else mix((30, 14, 52), (16, 36, 78), (t - .5) / .5)
        d.line([(0, y), (W, y)], fill=c + (255,))
    for _ in range(70):
        x, y, r = rnd.random() * W, rnd.random() * H * .72, rnd.choice([1.6, 2.2, 3.2])
        d.ellipse([x - r, y - r, x + r, y + r], fill=mix((90, 60, 110), (255, 255, 255), rnd.random()) + (255,))
    cx, cy, R = W / 2, H * .36, W * .4
    glow(im, cx, cy, R * 1.12, (244, 194, 77), 120)
    d = ImageDraw.Draw(im); gold = (244, 194, 77, 255)
    for k in range(6):
        a = math.pi / 3 * k + math.pi / 6
        p = lambda r, off=0.0, aa=a: (cx + math.cos(aa + off) * r, cy + math.sin(aa + off) * r)
        d.line([p(0), p(R)], fill=gold, width=13)
        for r0, l in ((.55, .24), (.76, .2)):
            for s in (-1, 1):
                q = p(R * r0); d.line([q, (q[0] + math.cos(a + s * .95) * R * l, q[1] + math.sin(a + s * .95) * R * l)], fill=gold, width=11)
        e = p(R); d.ellipse([e[0] - 13, e[1] - 13, e[0] + 13, e[1] + 13], fill=(255, 232, 165, 255))
    logo = Image.open(f'{ROOT}/renderer/assets/logo.png').convert('RGBA').resize((int(W * .62),) * 2, Image.LANCZOS)
    lx, ly = int(cx - logo.width / 2), int(cy - logo.height / 2 - 6)
    sh = Image.new('RGBA', im.size, (0, 0, 0, 0)); blk = Image.new('RGBA', logo.size, (10, 4, 20, 255)); blk.putalpha(logo.split()[3].point(lambda v: int(v * .85)))
    sh.paste(blk, (lx + 6, ly + 10), blk); im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(12))); im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(4)))
    im.alpha_composite(logo, (lx, ly))
    d = ImageDraw.Draw(im)
    for x in range(-20, W + 40, 64): fir(d, x + rnd.randint(-14, 14), H * .835, rnd.randint(110, 190), (12, 38, 52, 255), (74, 108, 150, 255))
    for x in range(0, W, 1):
        y = H * .825 + 14 * math.sin(x / 95) + 6 * math.sin(x / 37 + 1); d.line([(x, y), (x, H)], fill=(214, 226, 246, 255))
    for y in range(int(H * .80), H):
        a = int(150 * (y - H * .80) / (H * .20))
        d2 = Image.new('RGBA', (W, 1), (120, 150, 205, a)); im.alpha_composite(d2, (0, y))
    d = ImageDraw.Draw(im)
    fir(d, W * .17, H * .875, 250, (17, 92, 52, 255), (232, 240, 255, 255)); fir(d, W * .84, H * .875, 215, (17, 92, 52, 255), (232, 240, 255, 255))
    for x, y, c in ((.14, .80, (239, 68, 68)), (.2, .825, (251, 191, 36)), (.12, .85, (56, 189, 248)), (.215, .858, (244, 114, 182)), (.82, .82, (251, 191, 36)), (.87, .84, (239, 68, 68)), (.8, .857, (56, 189, 248))):
        glow(im, W * x, H * y, 34, c, 190); ball(im, W * x, H * y, 10, c)
    f1, f2 = ImageFont.truetype('C:/Windows/Fonts/georgiab.ttf', 74), ImageFont.truetype('C:/Windows/Fonts/georgiab.ttf', 118)
    for txt, f, y in (('ADVENT', f1, .595), ('2026', f2, .665)):
        m = Image.new('L', im.size, 0); md = ImageDraw.Draw(m); tw = md.textlength(txt, font=f); md.text(((W - tw) / 2, H * y), txt, font=f, fill=255)
        dark = Image.new('RGBA', im.size, (20, 4, 16, 255)); dark.putalpha(m.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(4))); im.alpha_composite(dark)
        g = Image.new('RGBA', im.size); gd = ImageDraw.Draw(g); y0 = H * y + f.size * .2
        for yy in range(H): t = max(0, min(1, (yy - y0) / (f.size * .8))); gd.line([(0, yy), (W, yy)], fill=(mix((255, 246, 205), (244, 180, 50), t * 2) if t < .5 else mix((244, 180, 50), (176, 110, 20), t * 2 - 1)) + (255,))
        g.putalpha(m); im.alpha_composite(g)
    d = ImageDraw.Draw(im); gy = lambda x: 34 + 46 * math.sin(math.pi * ((x / W * 2) % 1))
    for _ in range(5200):
        x = rnd.random() * (W + 40) - 20; a = rnd.random() * 6.283; l = rnd.uniform(16, 34); y = gy(x % W)
        d.line([(x, y), (x + math.cos(a) * l, y + math.sin(a) * l)], fill=rnd.choice([(10, 52, 28), (16, 82, 44), (24, 118, 62), (52, 158, 88)]) + (255,), width=4)
    for i, x in enumerate((.07, .16, .25, .34, .43, .57, .66, .75, .84, .93)):
        c = [(239, 68, 68), (251, 191, 36), (56, 189, 248), (244, 114, 182)][i % 4]; glow(im, W * x, gy(W * x) + 12, 46, c, 200); ball(im, W * x, gy(W * x) + 12, 13, c)
    ball(im, W * .5, 46, 30, (216, 31, 52)); ball(im, 6, 44, 28, (244, 194, 77)); ball(im, W - 6, 44, 28, (244, 194, 77))
    for _ in range(46):
        x, y, r = rnd.random() * W, rnd.uniform(.12, .97) * H, rnd.choice([3, 4, 5]); ImageDraw.Draw(im).ellipse([x - r, y - r, x + r, y + r], fill=(240, 246, 255, 255))
    ImageDraw.Draw(im).rectangle([0, 0, W - 1, H - 1], outline=(244, 194, 77, 255), width=14)
    ImageDraw.Draw(im).rectangle([14, 14, W - 15, H - 15], outline=(122, 68, 12, 255), width=5)
    return im.resize((FW, FH), Image.LANCZOS)


def main():
    f = face(); im = Image.new('RGBA', (64 * S, 32 * S), (0, 0, 0, 0))
    im.paste(f, (S, S)); im.paste(ImageEnhance.Brightness(f).enhance(.6), (12 * S, S))
    px, fp = im.load(), f.load()
    for i in range(FW):
        for j in range(S): px[S + i, j] = fp[i, 0]; px[11 * S + i, j] = fp[i, FH - 1]
    for j in range(FH):
        for i in range(S): px[i, S + j] = fp[0, j]; px[11 * S + i, S + j] = px[22 * S + i, S + j] = fp[FW - 1, j]
    for o in OUT:
        os.makedirs(os.path.dirname(o), exist_ok=True); im.save(o, optimize=True); print(o, os.path.getsize(o) // 1024, 'KB')


main()
