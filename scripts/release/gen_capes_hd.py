"""Hochaufloesende Umhaenge (512x256) mit dem ECHTEN Aurora-Logo in voller Aufloesung (64x64, unveraendert)."""
import math, random, os
from PIL import Image, ImageFilter

ROOT = 'C:/Users/jakob/Projekte/AuroraClient/mod/src/main/resources/assets/aurora_boost/'
CAPE_DIR = ROOT + 'textures/cape/'
SCR = 'C:/Users/jakob/AppData/Local/Temp/claude/e761a9f6e2b78f9a/6ac59a2a-2e17-4845-ac3c-e06771af610e/scratchpad/'
S = 8
TW, TH = 64 * S, 32 * S
FW, FH = 10 * S, 16 * S

def hexc(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))

logo = Image.open(ROOT + 'textures/gui/logo.png').convert('RGBA')
assert logo.size == (64, 64)

def grad(c1, c2, wave=0.0):
    return lambda x, y: mix(c1, c2, y / 16 + wave * math.sin(x * 0.9 + y * 0.3))

def diag(c1, c2, n=4.0):
    return lambda x, y: c1 if int(math.floor((x + y) / n)) % 2 == 0 else c2

def vstripes(c1, c2, n=2.0):
    return lambda x, y: c1 if int(math.floor(x / n)) % 2 == 0 else c2

def checker(c1, c2, n=2.0):
    return lambda x, y: c1 if (int(math.floor(x / n)) + int(math.floor(y / n))) % 2 == 0 else c2

def split(c1, c2):
    return lambda x, y: c1 if y < 8 else c2

def flames(c1, c2, c3):
    rnd = random.Random(7)
    top = [rnd.uniform(3, 8) for _ in range(11)]
    def f(x, y):
        i = min(10, int(x)); j = min(10, int(x) + 1)
        t = x - int(x)
        h = top[i] * (1 - t) + top[j] * t
        edge = 16 - h - 1.4 * math.sin(x * 1.3)
        if y > edge + 5: return c1
        if y > edge: return mix(c2, c1, (y - edge) / 5)
        return mix(c3, c2, y / max(1, edge))
    return f

def waves(c1, c2, c3):
    def f(x, y):
        v = (y + 2.2 * math.sin(x * 0.8)) % 6
        return c1 if v < 2 else c2 if v < 4 else c3
    return f

def starry(base1, base2, seed, n):
    rnd = random.Random(seed)
    pts = [(rnd.uniform(0.3, 9.7), rnd.uniform(0.3, 15.7)) for _ in range(n)]
    def f(x, y):
        return mix(base1, base2, y / 16 + 0.15 * math.sin(x + y * 0.5))
    f.stars = pts
    return f

def rings(c1, c2):
    return lambda x, y: c1 if int(math.hypot(x - 5, y - 8)) % 2 == 0 else c2

def grid(bg, line, step=4.0):
    return lambda x, y: line if (x % step < 0.35 or y % step < 0.35) else bg

def matrix(bg, fg):
    rnd = random.Random(11)
    cols = [rnd.uniform(0, 16) for _ in range(11)]
    def f(x, y):
        d = (y - cols[min(10, int(x))]) % 16
        if d < 1: return (220, 255, 220)
        if d < 5: return mix(fg, bg, d / 5)
        return bg
    return f

def rainbow():
    cols = [hexc(c) for c in ('#ef4444', '#f97316', '#facc15', '#22c55e', '#06b6d4', '#6366f1', '#a855f7', '#ec4899')]
    return lambda x, y: cols[int((y / 16) * len(cols)) % len(cols)]

def camo(c1, c2, c3, seed=5):
    rnd = random.Random(seed)
    blobs = [(rnd.uniform(0, 10), rnd.uniform(0, 16), rnd.uniform(2, 4), rnd.choice((c2, c3))) for _ in range(9)]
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
    'sakura':   (starry(hexc('#be185d'), hexc('#fbcfe8'), 8, 24), hexc('#fce7f3')),
    'gold':     (grad(hexc('#854d0e'), hexc('#fde047'), 0.1), hexc('#fef08a')),
    'void':     (starry(hexc('#05030f'), hexc('#2e1065'), 21, 0), hexc('#7c3aed')),
    'galaxy':   (starry(hexc('#1e1b4b'), hexc('#7e22ce'), 33, 0), hexc('#e879f9')),
    'rainbow':  (rainbow(), (255, 255, 255)),
    'lava':     (flames(hexc('#450a0a'), hexc('#dc2626'), hexc('#fb923c')), hexc('#fdba74')),
    'frost':    (diag(hexc('#bae6fd'), hexc('#e0f2fe'), 3), hexc('#ffffff')),
    'sunset':   (grad(hexc('#7c3aed'), hexc('#fb923c'), 0.04), hexc('#fed7aa')),
    'matrix':   (matrix(hexc('#02140a'), hexc('#16a34a')), hexc('#86efac')),
    'neon':     (grid(hexc('#0b0b1a'), hexc('#22d3ee'), 4), hexc('#f0abfc')),
    'toxic':    (diag(hexc('#1a2e05'), hexc('#65a30d'), 3), hexc('#d9f99d')),
    'candy':    (diag(hexc('#f472b6'), hexc('#fdf2f8'), 2), hexc('#ffffff')),
    'carbon':   (checker(hexc('#111827'), hexc('#1f2937'), 0.5), hexc('#9ca3af')),
    'royal':    (vstripes(hexc('#1e3a8a'), hexc('#3b82f6'), 2), hexc('#fde047')),
    'ember':    (grad(hexc('#1c0a00'), hexc('#ea580c'), 0.12), hexc('#fdba74')),
    'midnight': (grad(hexc('#020617'), hexc('#1e40af'), 0.05), hexc('#60a5fa')),
    'cherry':   (split(hexc('#9f1239'), hexc('#e11d48')), hexc('#fecdd3')),
    'emerald':  (rings(hexc('#064e3b'), hexc('#10b981')), hexc('#a7f3d0')),
    'steel':    (vstripes(hexc('#475569'), hexc('#64748b'), 1), hexc('#e2e8f0')),
    'pixel':    (checker(hexc('#7c3aed'), hexc('#22d3ee'), 2), (255, 255, 255)),
}

def fill_region(px, x0, y0, w, h, pattern, dim=1.0):
    for j in range(h):
        for i in range(w):
            c = pattern(i / S, j / S)
            if dim != 1.0:
                c = (int(c[0] * dim), int(c[1] * dim), int(c[2] * dim))
            px[x0 + i, y0 + j] = c + (255,)
    stars = getattr(pattern, 'stars', None)
    if stars:
        for sx, sy in stars:
            cx, cy = int(sx * S), int(sy * S)
            for dy in range(-3, 4):
                for dx in range(-3, 4):
                    if abs(dx) + abs(dy) <= 3 and (dx == 0 or dy == 0 or abs(dx) + abs(dy) <= 1):
                        x, y = x0 + cx + dx, y0 + cy + dy
                        if 0 <= cx + dx < w and 0 <= cy + dy < h:
                            px[x, y] = (255, 255, 255, 255) if dim == 1.0 else (int(255 * dim),) * 3 + (255,)

def border(px, x0, y0, w, h, edge, t=3, strength=0.6):
    for k in range(t):
        for i in range(w):
            for y in (y0 + k, y0 + h - 1 - k):
                px[x0 + i, y] = mix(px[x0 + i, y][:3], edge, strength) + (255,)
        for j in range(h):
            for x in (x0 + k, x0 + w - 1 - k):
                px[x, y0 + j] = mix(px[x, y0 + j][:3], edge, strength) + (255,)

def make(name, pattern, edge):
    im = Image.new('RGBA', (TW, TH), (0, 0, 0, 0))
    px = im.load()
    fill_region(px, 1 * S, 1 * S, FW, FH, pattern)
    border(px, 1 * S, 1 * S, FW, FH, edge)
    fill_region(px, 12 * S, 1 * S, FW, FH, pattern, 0.6)
    for i in range(FW):
        c = mix(pattern(i / S, 0), edge, 0.4)
        for j in range(S): px[1 * S + i, j] = c + (255,)
        c = mix(pattern(i / S, 15.9), edge, 0.4)
        for j in range(S): px[11 * S + i, j] = c + (255,)
    for j in range(FH):
        c = mix(pattern(0, j / S), edge, 0.4)
        for i in range(S): px[i, 1 * S + j] = c + (255,)
        c = mix(pattern(9.9, j / S), edge, 0.4)
        for i in range(S): px[11 * S + i, 1 * S + j] = c + (255,)
        for i in range(S): px[22 * S + i, 1 * S + j] = c + (255,)
    lx, ly = 1 * S + (FW - 64) // 2, 1 * S + 2 * S
    a = logo.split()[3].point(lambda v: min(255, int(v * 0.6)))
    shadow = Image.new('RGBA', (64 + 8, 64 + 8), (0, 0, 0, 0))
    sh = Image.new('RGBA', (64, 64), (6, 4, 18, 255)); sh.putalpha(a)
    shadow.paste(sh, (4, 5), sh)
    shadow = shadow.filter(ImageFilter.GaussianBlur(2))
    im.alpha_composite(shadow, (lx - 4, ly - 4))
    im.alpha_composite(logo, (lx, ly))
    im.save(CAPE_DIR + name + '.png', optimize=True)

os.makedirs(CAPE_DIR, exist_ok=True)
for n, (pat, edge) in CAPES.items():
    make(n, pat, edge)
print('HD-Umhaenge:', len(CAPES))

names = ['aurora', 'galaxy', 'gold', 'neon', 'royal', 'sunset', 'rainbow', 'matrix']
sh = Image.new('RGBA', (len(names) * (FW + 12), FH + 12), (30, 30, 40, 255))
for i, n in enumerate(names):
    sh.alpha_composite(Image.open(CAPE_DIR + n + '.png').crop((S, S, S + FW, S + FH)), (i * (FW + 12) + 6, 6))
sh.save(SCR + 'hd_check.png')
print('Groesse aurora:', os.path.getsize(CAPE_DIR + 'aurora.png') // 1024, 'KB')
