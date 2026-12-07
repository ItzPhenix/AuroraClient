"""Erzeugt Umhang-Texturen (mit Aurora-Logo) und Badge-Bilder fuer Aurora Boost."""
import json, math, random, os
from PIL import Image, ImageDraw, ImageFilter

ROOT = 'C:/Users/jakob/Projekte/AuroraClient/mod/src/main/resources/assets/aurora_boost/'
CAPE_DIR = ROOT + 'textures/cape/'
os.makedirs(CAPE_DIR, exist_ok=True)

def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

W, H = 10, 16
logo_src = Image.open(ROOT + 'textures/gui/logo.png').convert('RGBA')

def logo_layer(size=8):
    """Scharfes Pixel-Logo: auf die Zielgroesse verkleinern, Alpha hart schneiden, Farben kraeftigen, 1-px-Kontur."""
    from PIL import ImageEnhance
    src = logo_src
    bbox = src.split()[3].point(lambda v: 255 if v > 20 else 0).getbbox()
    src = src.crop(bbox)
    side = max(src.size)
    canvas = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    canvas.paste(src, ((side - src.width) // 2, (side - src.height) // 2))
    big = canvas.resize((size * 8, size * 8), Image.LANCZOS)
    small = big.resize((size, size), Image.BOX)
    rgb = ImageEnhance.Color(small.convert('RGB')).enhance(1.35)
    rgb = ImageEnhance.Contrast(rgb).enhance(1.25)
    a0 = small.split()[3].point(lambda v: 255 if v > 96 else 0)
    lum = small.convert('L').point(lambda v: 255 if v > 70 else 0)
    from PIL import ImageChops as _IC
    a = _IC.multiply(a0, lum)
    out = rgb.convert('RGBA')
    out.putalpha(a)
    pad = Image.new('RGBA', (size + 2, size + 2), (0, 0, 0, 0))
    mask = Image.new('L', (size + 2, size + 2), 0)
    mask.paste(a, (1, 1))
    dil = mask.filter(ImageFilter.MaxFilter(3))
    outline = Image.new('RGBA', (size + 2, size + 2), (10, 8, 24, 235))
    from PIL import ImageChops
    ring = ImageChops.subtract(dil, mask)
    outline.putalpha(ring)
    return out, outline

LOGO, LOGO_SHADOW = logo_layer(10)

def grad(c1, c2, wave=0.0):
    return lambda x, y: mix(c1, c2, y / (H - 1) + wave * math.sin(x * 0.9 + y * 0.3))

def diag(c1, c2, n=4):
    return lambda x, y: c1 if ((x + y) // n) % 2 == 0 else c2

def vstripes(c1, c2, n=2):
    return lambda x, y: c1 if (x // n) % 2 == 0 else c2

def checker(c1, c2, n=2):
    return lambda x, y: c1 if ((x // n) + (y // n)) % 2 == 0 else c2

def split(c1, c2):
    return lambda x, y: c1 if y < H // 2 else c2

def flames(c1, c2, c3):
    rnd = random.Random(7)
    top = [rnd.randint(3, 8) for _ in range(W)]
    def f(x, y):
        edge = H - top[x] - 2 * math.sin(x * 1.3)
        if y > edge + 5: return c1
        if y > edge: return mix(c2, c1, (y - edge) / 5)
        return mix(c3, c2, y / max(1, edge))
    return f

def waves(c1, c2, c3):
    def f(x, y):
        v = (y + 2.2 * math.sin(x * 0.8)) % 6
        return c1 if v < 2 else c2 if v < 4 else c3
    return f

def stars(base1, base2, star, seed=3, n=14):
    rnd = random.Random(seed)
    pts = {(rnd.randint(0, W - 1), rnd.randint(0, H - 1)) for _ in range(n)}
    def f(x, y):
        if (x, y) in pts: return star
        return mix(base1, base2, y / (H - 1) + 0.15 * math.sin(x + y * 0.5))
    return f

def rings(c1, c2):
    def f(x, y):
        d = math.hypot(x - 4.5, y - 7.5)
        return c1 if int(d) % 2 == 0 else c2
    return f

def grid(bg, line, step=4):
    return lambda x, y: line if (x % step == 0 or y % step == 0) else bg

def matrix(bg, fg):
    rnd = random.Random(11)
    cols = [rnd.randint(0, H) for _ in range(W)]
    def f(x, y):
        d = (y - cols[x]) % H
        if d == 0: return (220, 255, 220)
        if d < 5: return mix(fg, bg, d / 5)
        return bg
    return f

def rainbow():
    cols = [hexc(c) for c in ('#ef4444', '#f97316', '#facc15', '#22c55e', '#06b6d4', '#6366f1', '#a855f7', '#ec4899')]
    return lambda x, y: cols[int((y / H) * len(cols)) % len(cols)]

def camo(c1, c2, c3, seed=5):
    rnd = random.Random(seed)
    blobs = [(rnd.randint(0, W), rnd.randint(0, H), rnd.randint(2, 4), rnd.choice((c2, c3))) for _ in range(9)]
    def f(x, y):
        for bx, by, r, c in blobs:
            if math.hypot(x - bx, y - by) < r: return c
        return c1
    return f

CAPES = {
    'aurora':   (grad(hexc('#8b5cf6'), hexc('#22d3ee'), 0.06), hexc('#c4b5fd')),
    'flame':    (flames(hexc('#7f1d1d'), hexc('#ef4444'), hexc('#fde047')), hexc('#fca5a5')),
    'ocean':    (waves(hexc('#0c4a6e'), hexc('#0e7490'), hexc('#7dd3fc')), hexc('#bae6fd')),
    'forest':   (camo(hexc('#14532d'), hexc('#166534'), hexc('#4d7c0f')), hexc('#bef264')),
    'sakura':   (stars(hexc('#be185d'), hexc('#fbcfe8'), (255, 255, 255), 8, 18), hexc('#fce7f3')),
    'gold':     (grad(hexc('#854d0e'), hexc('#fde047'), 0.1), hexc('#fef08a')),
    'void':     (stars(hexc('#05030f'), hexc('#2e1065'), hexc('#c4b5fd'), 21, 16), hexc('#7c3aed')),
    'galaxy':   (stars(hexc('#1e1b4b'), hexc('#7e22ce'), (255, 255, 255), 33, 26), hexc('#e879f9')),
    'rainbow':  (rainbow(), (255, 255, 255)),
    'lava':     (flames(hexc('#450a0a'), hexc('#dc2626'), hexc('#fb923c')), hexc('#fdba74')),
    'frost':    (diag(hexc('#bae6fd'), hexc('#e0f2fe'), 3), hexc('#ffffff')),
    'sunset':   (grad(hexc('#7c3aed'), hexc('#fb923c'), 0.04), hexc('#fed7aa')),
    'matrix':   (matrix(hexc('#02140a'), hexc('#16a34a')), hexc('#86efac')),
    'neon':     (grid(hexc('#0b0b1a'), hexc('#22d3ee'), 4), hexc('#f0abfc')),
    'toxic':    (diag(hexc('#1a2e05'), hexc('#65a30d'), 3), hexc('#d9f99d')),
    'candy':    (diag(hexc('#f472b6'), hexc('#fdf2f8'), 2), hexc('#ffffff')),
    'carbon':   (checker(hexc('#111827'), hexc('#1f2937'), 1), hexc('#9ca3af')),
    'royal':    (vstripes(hexc('#1e3a8a'), hexc('#3b82f6'), 2), hexc('#fde047')),
    'ember':    (grad(hexc('#1c0a00'), hexc('#ea580c'), 0.12), hexc('#fdba74')),
    'midnight': (grad(hexc('#020617'), hexc('#1e40af'), 0.05), hexc('#60a5fa')),
    'cherry':   (split(hexc('#9f1239'), hexc('#e11d48')), hexc('#fecdd3')),
    'emerald':  (rings(hexc('#064e3b'), hexc('#10b981')), hexc('#a7f3d0')),
    'steel':    (vstripes(hexc('#475569'), hexc('#64748b'), 1), hexc('#e2e8f0')),
    'pixel':    (checker(hexc('#7c3aed'), hexc('#22d3ee'), 2), (255, 255, 255)),
}

def make_cape(name, pattern, edge):
    im = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    px = im.load()
    for y in range(H):
        for x in range(W):
            px[1 + x, 1 + y] = pattern(x, y) + (255,)
    for x in range(W):
        for y in (0, H - 1):
            px[1 + x, 1 + y] = mix(px[1 + x, 1 + y][:3], edge, 0.55) + (255,)
    for y in range(H):
        for x in (0, W - 1):
            px[1 + x, 1 + y] = mix(px[1 + x, 1 + y][:3], edge, 0.55) + (255,)
    ox, oy = 1, 3
    im.alpha_composite(LOGO_SHADOW, (ox - 1, oy - 1))
    im.alpha_composite(LOGO, (ox, oy))
    for y in range(H):
        for x in range(W):
            r, g, b, _ = px[1 + x, 1 + y]
            px[12 + x, 1 + y] = (r * 6 // 10, g * 6 // 10, b * 6 // 10, 255)
    for x in range(W):
        px[1 + x, 0] = mix(pattern(x, 0), edge, 0.4) + (255,)
        px[11 + x, 0] = mix(pattern(x, H - 1), edge, 0.4) + (255,)
    for y in range(H):
        px[0, 1 + y] = mix(pattern(0, y), edge, 0.4) + (255,)
        px[11, 1 + y] = mix(pattern(W - 1, y), edge, 0.4) + (255,)
        px[22, 1 + y] = mix(pattern(W - 1, y), edge, 0.4) + (255,)
    im.save(CAPE_DIR + name + '.png')

for n, (pat, edge) in CAPES.items():
    make_cape(n, pat, edge)
print('Umhaenge:', len(CAPES))

sheet = Image.new('RGBA', (len(CAPES) * 14, 20), (30, 30, 40, 255))
for i, n in enumerate(CAPES):
    c = Image.open(CAPE_DIR + n + '.png')
    sheet.alpha_composite(c.crop((1, 1, 11, 17)), (i * 14 + 2, 2))
sheet.resize((sheet.width * 6, sheet.height * 6), Image.NEAREST).save('C:/Users/jakob/AppData/Local/Temp/claude/e761a9f6e2b78f9a/6ac59a2a-2e17-4845-ac3c-e06771af610e/scratchpad/capes_preview.png')

FONT = {
 'A': '010101111101101', 'B': '110101110101110', 'C': '011100100100011', 'D': '110101101101110',
 'E': '111100110100111', 'F': '111100110100100', 'G': '011100101101011', 'H': '101101111101101',
 'I': '111010010010111', 'J': '001001001101010', 'K': '101101110101101', 'L': '100100100100111',
 'M': '101111111101101', 'N': '110101101101101', 'O': '010101101101010', 'P': '110101110100100',
 'Q': '010101101110011', 'R': '110101110101101', 'S': '011100010001110', 'T': '111010010010010',
 'U': '101101101101111', 'V': '101101101010010', 'W': '101101111111101', 'X': '101101010101101',
 'Y': '101101010010010', 'Z': '111001010100111', '0': '111101101101111', '1': '010110010010111',
 '2': '110001010100111', '3': '110001010001110', '4': '101101111001001', '5': '111100110001110',
 '6': '011100111101111', '7': '111001010010010', '8': '111101111101111', '9': '111101111001110', '+': '000010111010000',
}

def text_px(s):
    cols = []
    for ch in s:
        g = FONT[ch]
        cols.append([[int(g[r * 3 + c]) for c in range(3)] for r in range(5)])
    return cols

BADGES = [
    ('pro',      'PRO',     '#8b5cf6', '#4c1d95', '#c4b5fd', '#ffffff'),
    ('legend',   'LEGEND',  '#f59e0b', '#92400e', '#fde68a', '#fffbeb'),
    ('builder',  'BUILDER', '#16a34a', '#14532d', '#86efac', '#f0fdf4'),
    ('pvp',      'PVP',     '#ef4444', '#7f1d1d', '#fca5a5', '#fff1f2'),
    ('dev',      'DEV',     '#06b6d4', '#164e63', '#67e8f9', '#ecfeff'),
    ('vip',      'VIP',     '#eab308', '#713f12', '#fef08a', '#fefce8'),
    ('mvp',      'MVP',     '#3b82f6', '#1e3a8a', '#93c5fd', '#eff6ff'),
    ('king',     'KING',    '#facc15', '#a16207', '#fef9c3', '#422006'),
    ('ninja',    'NINJA',   '#334155', '#0f172a', '#94a3b8', '#f8fafc'),
    ('sniper',   'SNIPER',  '#65a30d', '#1a2e05', '#bef264', '#f7fee7'),
    ('speed',    'SPEED',   '#f97316', '#7c2d12', '#fdba74', '#fff7ed'),
    ('ghost',    'GHOST',   '#a78bfa', '#312e81', '#ddd6fe', '#ffffff'),
    ('elite',    'ELITE',   '#0ea5e9', '#6d28d9', '#c4b5fd', '#ffffff'),
    ('fire',     'FIRE',    '#fb923c', '#b91c1c', '#fecaca', '#ffffff'),
    ('ice',      'ICE',     '#7dd3fc', '#0369a1', '#e0f2fe', '#0c4a6e'),
    ('champ',    'CHAMP',   '#ec4899', '#831843', '#f9a8d4', '#fdf2f8'),
]

CELL_H = 8
CELL_W = 56
sheet = Image.new('RGBA', (CELL_W, CELL_H * len(BADGES)), (0, 0, 0, 0))
preview = Image.new('RGBA', (80, 12 * len(BADGES)), (36, 36, 48, 255))
for i, (bid, txt, top, bot, edge, tcol) in enumerate(BADGES):
    cols = text_px(txt)
    tw = len(cols) * 4 - 1
    w = tw + 7
    img = Image.new('RGBA', (w, CELL_H), (0, 0, 0, 0))
    px = img.load()
    t1, t2, e = hexc(top), hexc(bot), hexc(edge)
    for y in range(CELL_H):
        for x in range(w):
            if (x in (0, w - 1)) and (y in (0, CELL_H - 1)): continue
            px[x, y] = mix(t1, t2, y / (CELL_H - 1)) + (255,)
    for x in range(w):
        for y in (0, CELL_H - 1):
            if 0 < x < w - 1: px[x, y] = mix(px[x, y][:3], e, 0.85 if y == 0 else 0.35) + (255,)
    for y in range(1, CELL_H - 1):
        for x in (0, w - 1):
            px[x, y] = mix(px[x, y][:3], e, 0.6) + (255,)
    for x in range(1, w - 1):
        px[x, 1] = mix(px[x, 1][:3], (255, 255, 255), 0.18) + (255,)
    tc = hexc(tcol)
    lum = 0.3 * tc[0] + 0.59 * tc[1] + 0.11 * tc[2]
    sh = mix(t1, (255, 255, 255), 0.35) if lum < 110 else mix(t2, (0, 0, 0), 0.45)
    x0 = 3
    for ci, g in enumerate(cols):
        for r in range(5):
            for c in range(3):
                if g[r][c]:
                    px[x0 + ci * 4 + c, 1 + r + 1 - 1 + 0] = tc + (255,) if False else px[x0 + ci * 4 + c, 1 + r]
    for ci, g in enumerate(cols):
        for r in range(5):
            for c in range(3):
                if g[r][c]:
                    sx, sy = x0 + ci * 4 + c + 1, 1 + r + 1
                    if sx < w - 1 and sy < CELL_H - 1: px[sx, sy] = sh + (255,)
    for ci, g in enumerate(cols):
        for r in range(5):
            for c in range(3):
                if g[r][c]:
                    px[x0 + ci * 4 + c, 1 + r] = tc + (255,)
    sheet.alpha_composite(img, (0, i * CELL_H))
    preview.alpha_composite(img, (4, i * 12 + 2))

sheet.save(ROOT + 'textures/font/badges.png')
chars = [chr(0xE100 + i) for i in range(len(BADGES))]
font = {'providers': [{'type': 'bitmap', 'file': 'aurora_boost:font/badges.png', 'ascent': 7, 'height': CELL_H, 'chars': chars}]}
os.makedirs(ROOT + 'font', exist_ok=True)
with open(ROOT + 'font/badges.json', 'w', encoding='utf-8') as f:
    json.dump(font, f, ensure_ascii=True, indent=1)
preview.resize((preview.width * 6, preview.height * 6), Image.NEAREST).save('C:/Users/jakob/AppData/Local/Temp/claude/e761a9f6e2b78f9a/6ac59a2a-2e17-4845-ac3c-e06771af610e/scratchpad/badges_preview.png')

meta = {'capes': list(CAPES), 'badges': [b[0] for b in BADGES]}
with open('C:/Users/jakob/AppData/Local/Temp/claude/e761a9f6e2b78f9a/6ac59a2a-2e17-4845-ac3c-e06771af610e/scratchpad/cosmetics_meta.json', 'w') as f:
    json.dump(meta, f)
print('Badges:', len(BADGES))
