"""Zwei Marken-Umhaenge (Monster Energy Ultra, Paulaner Spezi) aus den Dosen-Bildern, nur mit der jeweiligen Grafik."""
from PIL import Image, ImageEnhance

ATT = 'C:/Users/jakob/.t3/userdata/attachments/'
OUT = 'C:/Users/jakob/Projekte/AuroraClient/mod/src/main/resources/assets/aurora_boost/textures/cape/'
SCR = 'C:/Users/jakob/AppData/Local/Temp/claude/e761a9f6e2b78f9a/6ac59a2a-2e17-4845-ac3c-e06771af610e/scratchpad/'
S = 16
TW, TH = 64 * S, 32 * S
FW, FH = 10 * S, 16 * S

def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

def frame(face, color, t=6, strength=0.92):
    face = face.copy()
    px = face.load()
    w, h = face.size
    for k in range(t):
        for i in range(w):
            for y in (k, h - 1 - k):
                px[i, y] = mix(px[i, y][:3], color, strength) + (255,)
        for j in range(h):
            for x in (k, w - 1 - k):
                px[x, j] = mix(px[x, j][:3], color, strength) + (255,)
    return face

def make(name, face):
    face = face.convert('RGBA')
    assert face.size == (FW, FH)
    im = Image.new('RGBA', (TW, TH), (0, 0, 0, 0))
    im.paste(face, (1 * S, 1 * S))
    dark = ImageEnhance.Brightness(face).enhance(0.6)
    im.paste(dark, (12 * S, 1 * S))
    px = im.load()
    fp = face.load()
    for i in range(FW):
        c_top, c_bot = fp[i, 0], fp[i, FH - 1]
        for j in range(S):
            px[1 * S + i, j] = c_top
            px[11 * S + i, j] = c_bot
    for j in range(FH):
        c_l, c_r = fp[0, j], fp[FW - 1, j]
        for i in range(S):
            px[i, 1 * S + j] = c_l
            px[11 * S + i, 1 * S + j] = c_r
            px[22 * S + i, 1 * S + j] = c_r
    im.save(OUT + name + '.png', optimize=True)

import math
from PIL import ImageFilter

def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def cut(img):
    """Dose freistellen (Alpha-Bounding-Box)."""
    img = img.convert('RGBA')
    bb = img.split()[3].point(lambda v: 255 if v > 24 else 0).getbbox()
    return img.crop(bb)

def place_can(bg, can, height, top):
    """Ganze Dose mit weichem Schatten auf den Hintergrund setzen (nur etwas groesser als das Aurora-Logo)."""
    scale = height / can.height
    c = can.resize((max(1, int(can.width * scale)), height), Image.LANCZOS)
    x = (FW - c.width) // 2
    sh = Image.new('RGBA', (c.width + 24, c.height + 24), (0, 0, 0, 0))
    m = c.split()[3].point(lambda v: int(v * 0.55))
    blk = Image.new('RGBA', c.size, (0, 0, 0, 255)); blk.putalpha(m)
    sh.paste(blk, (12, 15), blk)
    sh = sh.filter(ImageFilter.GaussianBlur(5))
    bg.alpha_composite(sh, (x - 12, top - 12))
    bg.alpha_composite(c, (x, top))

spezi = cut(Image.open(ATT + '85bffdc5-fb8f-4ab1-8c36-23588e74c6a5-8c0b71f7-5fc2-4b31-99ef-ec2e0fde2bb1.webp'))
bands = [hexc(c) for c in ('#f6b21a', '#ee7a1b', '#e3262e', '#e4228c', '#4e2a86')]
bg = Image.new('RGBA', (FW, FH), (0, 0, 0, 255))
px = bg.load()
for y in range(FH):
    for x in range(FW):
        t = (y / FH) * len(bands) + 0.55 * math.sin(x / FW * math.pi * 2 + y / FH * 3.2)
        i = int(max(0, min(len(bands) - 1, math.floor(t))))
        px[x, y] = bands[i] + (255,)
bg = bg.filter(ImageFilter.GaussianBlur(16))
place_can(bg, spezi, 168, 40)
make('spezi', frame(bg, hexc('#1c2a55')))

mon = cut(Image.open(ATT + '85bffdc5-fb8f-4ab1-8c36-23588e74c6a5-711cee2f-5437-436e-8a19-1d5ce4376d13.png'))
RAMP = [(0.00, (176, 184, 196)), (0.28, (214, 220, 229)), (0.55, (246, 248, 251)), (0.78, (205, 212, 223)), (1.00, (168, 177, 190))]
def ramp(t):
    t = max(0.0, min(1.0, t))
    for (t0, c0), (t1, c1) in zip(RAMP, RAMP[1:]):
        if t <= t1:
            u = (t - t0) / (t1 - t0)
            u = u * u * (3 - 2 * u)
            return mix(c0, c1, u)
    return RAMP[-1][1]
bg = Image.new('RGBA', (FW, FH), (255, 255, 255, 255))
px = bg.load()
for y in range(FH):
    for x in range(FW):
        u, v = x / FW, y / FH
        f = 0.5 + 0.5 * math.sin((u * 1.1 + v * 1.9) * math.pi * 1.6 + math.sin(v * 3.1 + u * 2.0) * 0.9)
        g = 0.5 + 0.5 * math.sin((u * 2.4 - v * 0.7) * math.pi * 1.1 + 1.3)
        t = 0.62 * f + 0.38 * g
        px[x, y] = ramp(t) + (255,)
bg = bg.filter(ImageFilter.GaussianBlur(14))
glow = Image.new('RGBA', (FW, FH), (0, 0, 0, 0))
gp = glow.load()
for y in range(FH):
    for x in range(FW):
        d = math.hypot((x - FW * 0.18) / FW, (y - FH * 0.12) / FH)
        a2 = max(0.0, 1 - d * 2.2)
        gp[x, y] = (255, 255, 255, int(a2 * a2 * 120))
bg.alpha_composite(glow.filter(ImageFilter.GaussianBlur(12)))
vp = bg.load()
for y in range(FH):
    for x in range(FW):
        dx = (x - FW / 2) / (FW / 2); dy = (y - FH / 2) / (FH / 2)
        k = 1.0 - 0.10 * max(0.0, (dx * dx + dy * dy) - 0.3)
        r, g2, b2, _ = vp[x, y]
        vp[x, y] = (int(r * k), int(g2 * k), int(b2 * k), 255)
place_can(bg, mon, 168, 40)
make('monster', frame(bg, hexc('#5b6472')))

sh = Image.new('RGBA', (2 * (FW + 20), FH + 20), (30, 30, 40, 255))
for i, n in enumerate(('monster', 'spezi')):
    c = Image.open(OUT + n + '.png')
    sh.alpha_composite(c.crop((S, S, S + FW, S + FH)), (i * (FW + 20) + 10, 10))
sh.save(SCR + 'brand_check.png')
print('ok')
