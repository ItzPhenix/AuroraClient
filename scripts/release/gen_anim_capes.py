"""Animierte Umhaenge ab 0.6.48 / Boost 1.29: cape/<id>.png (erstes Bild, fuer Symbole und Elytra-Formen), cape/<id>_anim.png
(N Bilder im Umhang-Format 64x32 untereinander) und cape_anim.json ({id: [Bilder, Bilder je Sekunde]}).
Elytra-Bild (192x352) aus dem ersten Bild. Jede Animation laeuft nahtlos im Kreis (t von 0 bis 1).
Aufruf: python scripts/release/gen_anim_capes.py [Vorschau.png]"""
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
TEX = 'src/main/resources/assets/aurora_boost/textures'
CAPE_OUT = [ROOT / f'mod/{TEX}/cape', ROOT / 'renderer/assets/cosmetics/cape']
ELY_OUT = [ROOT / f'mod/{TEX}/elytra', ROOT / 'renderer/assets/cosmetics/elytra']
META_OUT = [ROOT / 'mod/src/main/resources/assets/aurora_boost/cape_anim.json', ROOT / 'renderer/assets/cosmetics/cape_anim.json']
S = 8
FW, FH = 10 * S, 16 * S
SS = 2
W, H = FW * SS, FH * SS
N, FPS = 12, 8
TAU = math.tau
Y, X = np.mgrid[0:H, 0:W].astype(np.float32)
X /= W
Y /= H


def hx(s):
    return np.array([int(s[i:i + 2], 16) / 255 for i in (0, 2, 4)], np.float32)


def ramp(v, stops):
    """Farbverlauf: v (Feld 0..1) -> RGB anhand [(pos, 'RRGGBB'), ...]."""
    v = np.clip(v, 0, 1)
    out = np.zeros(v.shape + (3,), np.float32)
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        m = (v >= a) & (v <= b)
        k = ((v - a) / max(1e-6, b - a))[..., None]
        out = np.where(m[..., None], hx(ca) * (1 - k) + hx(cb) * k, out)
    return out


def waves(t, seed, n=6, f=(2, 6), speed=(1, 2)):
    """Glattes Wolkenfeld 0..1, im Kreis laufend (ganzzahlige Zeitfrequenzen)."""
    r = random.Random(seed)
    v = np.zeros((H, W), np.float32)
    for _ in range(n):
        fx, fy = r.uniform(*f), r.uniform(*f)
        k = r.choice([-1, 1]) * r.randint(*speed)
        v += np.sin(TAU * (fx * X + r.random()) + TAU * k * t + np.sin(TAU * fy * Y + r.random()) * 1.6) / n
    return 0.5 + 0.5 * v * 1.6


def glow(img, radius, k=1.0):
    pil = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8))
    return np.asarray(pil.filter(ImageFilter.GaussianBlur(radius)), np.float32) / 255 * k


def stars(t, seed, n, size=1.4, twinkle=True, col='FFFFFF'):
    r = random.Random(seed)
    layer = np.zeros((H, W, 3), np.float32)
    c = hx(col)
    for _ in range(n):
        x, y, s, ph = r.random() * W, r.random() * H, r.uniform(0.5, size) * SS, r.random()
        a = (0.55 + 0.45 * math.sin(TAU * (t * r.choice([1, 2]) + ph))) if twinkle else 1
        d2 = (X * W - x) ** 2 + (Y * H - y) ** 2
        layer += np.exp(-d2 / (2 * s * s))[..., None] * c * a
    return layer


def frame(img, outer, inner, w=3):
    w *= SS
    img = img.copy()
    img[:w, :], img[-w:, :], img[:, :w], img[:, -w:] = hx(outer), hx(outer), hx(outer), hx(outer)
    img[w:w + SS, w:-w], img[-w - SS:-w, w:-w], img[w:-w, w:w + SS], img[w:-w, -w - SS:-w] = hx(inner), hx(inner), hx(inner), hx(inner)
    return img


def polar():
    cx, cy = 0.5, 0.42
    dx, dy = (X - cx) * W / H, Y - cy
    return np.hypot(dx, dy), np.arctan2(dy, dx)


def celestial(t):
    r, a = polar()
    bg = ramp(Y, [(0, '1A1440'), (0.55, '3B2A12'), (1, '0E0A1E')])
    rays = (0.5 + 0.5 * np.cos(a * 12 + TAU * t)) ** 6 * np.exp(-r * 2.2)
    rays2 = (0.5 + 0.5 * np.cos(a * 7 - TAU * t)) ** 8 * np.exp(-r * 1.6) * 0.6
    img = bg + (rays + rays2)[..., None] * hx('FFE29A')
    star = np.clip(1 - (np.abs(np.cos(a * 4)) ** 0.3 * r * 7 + r * 3), 0, 1)
    img += star[..., None] * hx('FFFFFF') * (0.85 + 0.15 * math.sin(TAU * t))
    img += glow(np.exp(-r * 9)[..., None] * hx('FFF3C4'), 8 * SS, 1.4)
    ring = np.exp(-((r - 0.24) / 0.01) ** 2) * (0.6 + 0.4 * np.cos(a * 16 - TAU * t * 2))
    img += ring[..., None] * hx('F7D774')
    img += stars(t, 3, 40, 1.2, True, 'FFF7D6') * 0.9
    feathers = np.zeros((H, W), np.float32)
    rr = random.Random(9)
    for k in range(8):
        x0, ph = rr.random(), rr.random()
        y = (ph + t) % 1.0
        x = x0 + 0.04 * math.sin(TAU * (t * 2 + ph))
        feathers += np.exp(-(((X - x) * W / 5) ** 2 + ((Y - y) * H / 11) ** 2))
    img += feathers[..., None] * hx('FFF1C1') * 0.9
    return frame(img, '2A1E08', 'F7D774')


def abyss(t):
    r, a = polar()
    sp = np.sin(a * 3 + np.log(r + 0.02) * 7 - TAU * t) * 0.5 + 0.5
    v = sp ** 3 * np.clip(r * 3.5, 0, 1) * np.exp(-r * 1.4)
    img = ramp(Y, [(0, '05020A'), (1, '12051F')])
    img += v[..., None] * hx('A855F7') * 1.2 + (sp ** 10 * np.exp(-r * 2))[..., None] * hx('F0ABFC')
    hole = np.clip((r - 0.06) / 0.05, 0, 1)
    img *= hole[..., None]
    img += glow((np.exp(-((r - 0.1) / 0.015) ** 2))[..., None] * hx('E879F9'), 3 * SS, 1.6)
    img += stars(t, 21, 25, 1.0, True, 'C4B5FD') * 0.6 * hole[..., None]
    eyes = np.zeros((H, W), np.float32)
    rr = random.Random(5)
    for k in range(5):
        x, y, ph = rr.uniform(0.15, 0.85), rr.uniform(0.7, 0.95), k / 5
        o = max(0.0, math.sin(TAU * (t + ph))) ** 0.3
        for s in (-1, 1):
            eyes += np.exp(-(((X - x - s * 0.04) * W / 2.2) ** 2 + ((Y - y) * H / (1.2 * o + 0.05)) ** 2))
    img += eyes[..., None] * hx('F0ABFC')
    return frame(img, '0A0414', 'A855F7')


def solar(t):
    v = waves(t, 7, 8, (1.5, 5), (1, 2))
    v2 = waves(t, 8, 6, (4, 9), (1, 3))
    heat = np.clip(v * 0.7 + v2 * 0.45 - 0.1, 0, 1)
    img = ramp(heat, [(0, '3B0A02'), (0.35, 'B91C1C'), (0.6, 'F97316'), (0.82, 'FDE047'), (1, 'FFFBEB')])
    cells = (0.5 + 0.5 * np.sin(X * 34 + np.sin(Y * 21 + TAU * t) * 2) * np.sin(Y * 29 - np.cos(X * 17 - TAU * t) * 2)) ** 4
    img *= (0.8 + 0.35 * cells)[..., None]
    img *= 0.55
    r, a = polar()
    R = 0.2 + 0.012 * np.sin(a * 9 + TAU * t * 2)
    disc = np.clip((R - r) / 0.015, 0, 1)
    surf = ramp(np.clip(heat * 0.5 + 0.5 - r * 1.2, 0, 1), [(0, 'F97316'), (0.5, 'FDE047'), (1, 'FFFBEB')])
    img = img * (1 - disc[..., None]) + surf * disc[..., None]
    corona = np.exp(-np.clip(r - R, 0, None) * 9) * (0.7 + 0.3 * np.sin(a * 14 - TAU * t)) * (1 - disc)
    img += corona[..., None] * hx('FDBA74')
    img += glow(np.clip(heat - 0.8, 0, 1)[..., None] * hx('FFE29A') * 4, 6 * SS, 0.6)
    return frame(img, '2A0A02', 'FBBF24')


def borealis(t):
    img = ramp(Y, [(0, '020617'), (0.6, '0B1E3F'), (1, '0F2A2E')])
    img += stars(t, 31, 45, 1.1, True) * 0.7
    curtain = np.zeros((H, W, 3), np.float32)
    for k, (col, base, amp) in enumerate((('34D399', 0.32, 0.08), ('22D3EE', 0.42, 0.06), ('A78BFA', 0.24, 0.07))):
        top = base + amp * np.sin(TAU * (X * 1.3 + k * 0.3) + TAU * t) + 0.03 * np.sin(TAU * (X * 4 - t * 2 + k))
        d = Y - top
        streak = (0.5 + 0.5 * np.sin(TAU * (X * 26 + k * 0.17) + TAU * t * (1 + k % 2))) ** 3
        curtain += (np.exp(-np.clip(d, 0, None) * 11) * np.clip(1 + d * 60, 0, 1) * (0.25 + 0.75 * streak))[..., None] * hx(col) * 0.6
    img += glow(curtain, 1 * SS, 1.0) + glow(curtain, 8 * SS, 0.45)
    hills = Y > 0.86 + 0.04 * np.sin(X * 9) + 0.02 * np.sin(X * 23)
    img = np.where(hills[..., None], hx('030712'), img)
    return frame(img, '030712', '34D399')


def nebula(t):
    v = waves(t, 41, 7, (1, 3.5), (1, 1))
    u = waves(t, 42, 7, (1.5, 4), (1, 1))
    img = ramp(Y, [(0, '05030F'), (1, '0A0520')])
    img += (np.clip(v - 0.35, 0, 1) ** 1.5)[..., None] * hx('EC4899') * 1.4
    img += (np.clip(u - 0.4, 0, 1) ** 1.5)[..., None] * hx('6366F1') * 1.6
    img += (np.clip(v * u - 0.35, 0, 1) ** 2)[..., None] * hx('22D3EE') * 3
    img = glow(img, 2 * SS) * 0.6 + img * 0.6
    img += stars(t, 43, 60, 1.3, True) * 0.9
    r, a = polar()
    img += glow(np.exp(-r * 30)[..., None] * hx('FFFFFF'), 3 * SS, 1.5)
    return frame(img, '0A0520', 'C084FC')


def starfall(t):
    img = ramp(Y, [(0, '030314'), (0.7, '1E1B4B'), (1, '4C1D95')])
    img += stars(t, 51, 50, 1.0, True) * 0.6
    rr = random.Random(52)
    trail = np.zeros((H, W), np.float32)
    for k in range(7):
        ph = rr.random()
        p = (t + ph) % 1.0
        x0, y0 = rr.uniform(0.2, 1.3), rr.uniform(-0.3, 0.3)
        x, y = x0 - p * 1.3, y0 + p * 1.5
        L = 0.25
        along = ((X - x) * -0.65 + (Y - y) * 0.76)
        across = ((X - x) * 0.76 + (Y - y) * 0.65)
        m = (along < 0) & (along > -L)
        trail += np.where(m, np.exp(-(across * W / 1.3) ** 2) * (1 + along / L) ** 2, 0)
        trail += np.exp(-(((X - x) * W / 2) ** 2 + ((Y - y) * H / 2) ** 2)) * 2
    img += glow(trail[..., None] * hx('FDE68A'), 1 * SS, 1.2) + glow(trail[..., None] * hx('F0ABFC'), 5 * SS, 0.7)
    img = np.where((Y > 0.9 + 0.03 * np.sin(X * 11))[..., None], hx('0B0620'), img)
    return frame(img, '0B0620', 'FDE68A')


def thunder(t):
    v = waves(t, 61, 7, (1, 4), (1, 1))
    img = ramp(v, [(0, '0B1020'), (0.5, '1E293B'), (1, '475569')])
    flash = max(0.0, math.cos(TAU * (t - 0.3))) ** 30 + 0.6 * max(0.0, math.cos(TAU * (t - 0.42))) ** 60
    img *= 1 + flash * 1.2
    bolt = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(bolt)
    rr = random.Random(int(t * 3) + 60)
    if flash > 0.05:
        x, y = W * rr.uniform(0.3, 0.7), 0
        while y < H * 0.95:
            nx, ny = x + rr.uniform(-12, 12) * SS, y + rr.uniform(6, 14) * SS
            d.line([(x, y), (nx, ny)], fill=255, width=2 * SS)
            if rr.random() < 0.25:
                d.line([(nx, ny), (nx + rr.uniform(-20, 20) * SS, ny + rr.uniform(8, 20) * SS)], fill=160, width=SS)
            x, y = nx, ny
    b = np.asarray(bolt, np.float32)[..., None] / 255 * min(1.0, flash * 1.5)
    img += b * hx('E0F2FE') + glow(b * hx('93C5FD'), 6 * SS, 2.0)
    rain = (0.5 + 0.5 * np.sin(TAU * (X * 40 + (Y * 6 - t * 4)))) ** 30 * 0.25
    img += rain[..., None] * hx('93C5FD')
    return frame(img, '0B1020', '93C5FD')


def cascade(t):
    rock = ramp(waves(0, 71, 6, (3, 9), (0, 0)), [(0, '1C1917'), (1, '44403C')])
    water = (np.abs(X - 0.5) < 0.3 + 0.03 * np.sin(Y * 20))
    flow = waves(0, 72, 5, (6, 14), (0, 0))
    streak = 0.5 + 0.5 * np.sin(TAU * (X * 18 + np.sin(TAU * (Y * 1.5 - t)) * 0.2)) * np.sin(TAU * (Y * 3 - t * 2) + flow * 4)
    wc = ramp(streak, [(0, '0369A1'), (0.6, '38BDF8'), (1, 'F0F9FF')])
    img = np.where(water[..., None], wc, rock)
    foam = (Y > 0.82) * water * (0.5 + 0.5 * np.sin(TAU * (X * 9 + t) + Y * 40))
    img += glow(foam[..., None] * hx('FFFFFF'), 1.5 * SS, 1.2)
    moss = (np.abs(np.abs(X - 0.5) - 0.3) < 0.04) * (0.5 + 0.5 * np.sin(Y * 60))
    img = np.where((moss > 0.6)[..., None], hx('3F6212'), img)
    return frame(img, '1C1917', '38BDF8')


def circuit(t):
    img = ramp(Y, [(0, '021208'), (1, '04210F')])
    rr = random.Random(81)
    paths = []
    for k in range(14):
        x, y = rr.randint(1, 9), rr.randint(1, 15)
        pts = [(x, y)]
        for _ in range(rr.randint(3, 6)):
            if rr.random() < 0.5: x = max(1, min(9, x + rr.choice([-3, -2, 2, 3])))
            else: y = max(1, min(15, y + rr.choice([-4, -3, 3, 4])))
            pts.append((x, y))
        paths.append(pts)
    base = Image.new('RGB', (W, H))
    pulse = Image.new('RGB', (W, H))
    db, dp = ImageDraw.Draw(base), ImageDraw.Draw(pulse)
    u = W / 10
    for i, pts in enumerate(paths):
        P = [(x * u, y * u) for x, y in pts]
        db.line(P, fill=(22, 101, 52), width=int(1.2 * SS))
        for p in (P[0], P[-1]): db.ellipse([p[0] - 2 * SS, p[1] - 2 * SS, p[0] + 2 * SS, p[1] + 2 * SS], fill=(250, 204, 21))
        P = [p for k, p in enumerate(P) if k == 0 or p != P[k - 1]]
        seg = [math.dist(a, b) for a, b in zip(P, P[1:])]
        L = sum(seg)
        if L <= 0: continue
        pos = ((t + i / len(paths)) % 1.0) * L
        for a, b, s in zip(P, P[1:], seg):
            if pos <= s:
                q = (a[0] + (b[0] - a[0]) * pos / s, a[1] + (b[1] - a[1]) * pos / s)
                dp.ellipse([q[0] - 2.5 * SS, q[1] - 2.5 * SS, q[0] + 2.5 * SS, q[1] + 2.5 * SS], fill=(134, 239, 172))
                break
            pos -= s
    for k in range(3):
        x, y = rr.uniform(0.2, 0.7) * W, rr.uniform(0.2, 0.8) * H
        db.rectangle([x, y, x + 14 * SS, y + 9 * SS], fill=(17, 24, 39), outline=(75, 85, 99))
    b = np.asarray(base, np.float32) / 255
    p = np.asarray(pulse, np.float32) / 255
    img += b + p + glow(p, 3 * SS, 1.8)
    return frame(img, '052E16', '4ADE80')


def glitch(t):
    k = int(t * N)
    img = ramp(Y, [(0, '1E0A3C'), (0.5, '7C3AED'), (1, 'DB2777')])
    grid = ((np.abs(np.sin(X * 40)) < 0.06) | (np.abs(np.sin((Y + t * 0.25) * 60)) < 0.05)) * (Y > 0.55)
    img += grid[..., None] * hx('F0ABFC') * 0.6
    logo = Image.open(ROOT / 'renderer/assets/logo.png').convert('RGBA').resize((int(W * 0.7),) * 2, Image.LANCZOS)
    L = Image.new('RGBA', (W, H))
    L.paste(logo, (int(W * 0.15), int(H * 0.18)), logo)
    la = np.asarray(L, np.float32) / 255
    rr = random.Random(k * 7 + 3)
    off = rr.choice([0, 0, 2, 4, -3]) * SS
    for ch, sh in ((0, off), (1, 0), (2, -off)):
        img[..., ch] = img[..., ch] * (1 - la[..., 3]) + np.roll(la[..., ch], sh, axis=1) * la[..., 3]
    for _ in range(rr.randint(2, 6)):
        y0, h = rr.randint(0, H - 8), rr.randint(2, 12) * SS
        img[y0:y0 + h] = np.roll(img[y0:y0 + h], rr.randint(-14, 14) * SS, axis=1)
    scan = 0.92 + 0.08 * np.sin(Y * H * math.pi / SS)
    img *= scan[..., None]
    return frame(img, '12051F', '22D3EE')


def blossom(t):
    img = ramp(Y, [(0, '2A0A1E'), (0.6, '4A1033'), (1, '1A0612')])
    br = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(br)
    pts = [(-5, H * 0.25), (W * 0.3, H * 0.2), (W * 0.55, H * 0.28), (W * 0.8, H * 0.18), (W + 5, H * 0.22)]
    d.line(pts, fill=255, width=4 * SS)
    d.line([(W * 0.3, H * 0.2), (W * 0.42, H * 0.08)], fill=255, width=2 * SS)
    d.line([(W * 0.55, H * 0.28), (W * 0.62, H * 0.4)], fill=255, width=2 * SS)
    b = np.asarray(br, np.float32)[..., None] / 255
    img = img * (1 - b) + b * hx('1A0B05')
    rr = random.Random(91)
    for k in range(18):
        x, y = rr.uniform(0, 1), 0.2 + rr.uniform(-0.08, 0.12)
        img += np.exp(-(((X - x) * W / 4) ** 2 + ((Y - y) * H / 4) ** 2))[..., None] * hx('F9A8D4') * 0.9
    pet = np.zeros((H, W), np.float32)
    for k in range(16):
        x0, ph, sp = rr.random(), rr.random(), rr.choice([1, 1, 2])
        y = (ph + t * sp) % 1.0
        x = x0 + 0.06 * math.sin(TAU * (t * sp * 2 + ph))
        ang = TAU * (t * sp + ph)
        dx, dy = (X - x) * W, (Y - y) * H
        u = dx * math.cos(ang) + dy * math.sin(ang)
        v = -dx * math.sin(ang) + dy * math.cos(ang)
        pet += np.exp(-((u / (2.2 * SS)) ** 2 + (v / (1.2 * SS)) ** 2))
    img += pet[..., None] * hx('FBCFE8')
    img += glow(pet[..., None] * hx('F472B6'), 3 * SS, 0.4)
    return frame(img, '2A0A1E', 'F9A8D4')


def lavalamp(t):
    f = np.zeros((H, W), np.float32)
    rr = random.Random(101)
    for k in range(7):
        x0, ph, r = rr.uniform(0.25, 0.75), rr.random(), rr.uniform(0.07, 0.12)
        y = 1.15 - ((t + ph) % 1.0) * 1.3
        x = x0 + 0.08 * math.sin(TAU * (t + ph))
        f += r * r / (((X - x) * W / H) ** 2 + (Y - y) ** 2 + 1e-4)
    f += 0.3 * np.clip(Y - 0.85, 0, 1) * 20
    blob = np.clip((f - 1.0) * 3, 0, 1)
    bg = ramp(Y, [(0, '1E0533'), (1, '581C87')])
    lava = ramp(Y, [(0, 'FDE047'), (0.5, 'FB923C'), (1, 'EF4444')])
    img = bg * (1 - blob[..., None]) + lava * blob[..., None]
    edge = np.clip(1 - np.abs(f - 1.0) * 4, 0, 1)
    img += glow(edge[..., None] * hx('FDBA74'), 2 * SS, 0.6)
    glass = np.exp(-((X - 0.2) * 14) ** 2) * 0.12
    img += glass[..., None]
    return frame(img, '1E0533', 'FB923C')


def tempest(t):
    """Sturmgott: dunkle Wolkenspirale, Auge mit Blitz-Rune, Blitze an den Raendern."""
    cx, cy = 0.5, 0.42
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy) + 1e-4
    a = np.arctan2(dy, dx)
    sw = 0.5 + 0.5 * np.sin(a * 3 - r * 26 + TAU * t * 2 + waves(t, 201, 4, (2, 5), (1, 1)) * 3)
    img = ramp(sw * np.clip(1.2 - r * 1.4, 0, 1), [(0, '020617'), (0.45, '1E293B'), (0.8, '1E3A8A'), (1, '60A5FA')])
    eye = np.exp(-(r / 0.07) ** 2)
    img += eye[..., None] * hx('E0F2FE') * (0.8 + 0.2 * math.sin(TAU * t * 2))
    rune = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(rune)
    pts = [(0.52, 0.30), (0.44, 0.43), (0.53, 0.43), (0.46, 0.56)]
    d.line([(x * W, y * H) for x, y in pts], fill=255, width=3 * SS)
    rn = np.asarray(rune, np.float32)[..., None] / 255
    img = img * (1 - rn) + rn * hx('FFFFFF') + glow(rn * hx('38BDF8'), 4 * SS, 1.6)
    flash = max(0.0, math.cos(TAU * (t - 0.6))) ** 24
    rr = random.Random(int(t * 4) + 9)
    if flash > 0.05:
        b = Image.new('L', (W, H), 0)
        d = ImageDraw.Draw(b)
        for side in (0.1, 0.9):
            x, y = W * side, 0
            while y < H:
                nx, ny = x + rr.uniform(-8, 8) * SS, y + rr.uniform(6, 12) * SS
                d.line([(x, y), (nx, ny)], fill=255, width=2 * SS)
                x, y = nx, ny
        bb = np.asarray(b, np.float32)[..., None] / 255 * flash
        img += bb * hx('E0F2FE') + glow(bb * hx('93C5FD'), 5 * SS, 2.0)
    return frame(img, '0F172A', '93C5FD')


def shogun(t):
    """Shogun: rote Sonne vor Lackschwarz, Kirschblueten wehen quer, goldene Wellenlinien."""
    img = ramp(Y, [(0, '1C0A0A'), (0.6, '2A0B0B'), (1, '0C0A09')])
    sun = np.sqrt(((X - 0.5) * W / H) ** 2 + (Y - 0.36) ** 2)
    img = np.where((sun < 0.17)[..., None], ramp(Y, [(0.2, 'EF4444'), (0.5, 'B91C1C')]), img)
    img += glow(((sun < 0.17) * 1.0)[..., None] * hx('DC2626'), 6 * SS, 0.6)
    for k, y0 in enumerate((0.7, 0.79, 0.88)):
        yy = y0 + 0.018 * np.sin(TAU * (X * 4 + k * 0.3 - t))
        line = np.exp(-((Y - yy) * H / (0.9 * SS)) ** 2)
        img += line[..., None] * hx('D4A017') * 0.9
    rr = random.Random(301)
    pet = np.zeros((H, W), np.float32)
    for k in range(18):
        y0, ph, sp = rr.random(), rr.random(), rr.choice([1, 2])
        x = (ph + t * sp) % 1.0
        y = y0 + 0.05 * math.sin(TAU * (t * 2 + ph))
        ang = TAU * (t * sp + ph)
        ddx, ddy = (X - x) * W, (Y - y) * H
        u = ddx * math.cos(ang) + ddy * math.sin(ang)
        v = -ddx * math.sin(ang) + ddy * math.cos(ang)
        pet += np.exp(-((u / (2.4 * SS)) ** 2 + (v / (1.3 * SS)) ** 2))
    img += pet[..., None] * hx('FBCFE8')
    return frame(img, '450A0A', 'D4A017')


def hyperspace(t):
    """Lichtgeschwindigkeit: Sternstreifen schiessen aus der Mitte."""
    cx, cy = 0.5, 0.45
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy) + 1e-4
    a = np.arctan2(dy, dx)
    img = ramp(np.clip(r * 1.6, 0, 1), [(0, 'E0E7FF'), (0.15, '4338CA'), (0.5, '1E1B4B'), (1, '020617')])
    rr = random.Random(401)
    streak = np.zeros((H, W), np.float32)
    for k in range(70):
        ang, ph, w = rr.uniform(-math.pi, math.pi), rr.random(), rr.uniform(0.006, 0.014)
        da = np.abs((a - ang + math.pi) % TAU - math.pi)
        pos = (ph + t * rr.choice([1, 2])) % 1.0
        head = pos * 1.1
        seg = np.clip(1 - np.abs(r - head * 0.8) / (0.05 + 0.25 * pos), 0, 1) * (r < head * 0.8 + 0.02)
        streak += np.exp(-(da / w) ** 2) * seg * (0.4 + pos)
    img += np.clip(streak, 0, 1.5)[..., None] * hx('C7D2FE')
    img += glow(np.clip(streak, 0, 1)[..., None] * hx('818CF8'), 3 * SS, 0.8)
    return frame(img, '1E1B4B', 'A5B4FC')


def inferno(t):
    """Inferno: aufsteigende Flammenzungen und Funken."""
    v = waves(t, 501, 7, (2, 6), (1, 3))
    rise = np.clip((Y * 1.25) + (v - 0.5) * 0.7 - 0.15 + 0.05 * np.sin(TAU * (X * 6 + t * 2)), 0, 1)
    img = ramp(rise, [(0, '0C0A09'), (0.35, '7F1D1D'), (0.6, 'EA580C'), (0.82, 'FBBF24'), (1, 'FFFBEB')])
    rr = random.Random(502)
    sp = np.zeros((H, W), np.float32)
    for k in range(26):
        x0, ph, s = rr.random(), rr.random(), rr.choice([1, 2])
        y = 1.0 - ((ph + t * s) % 1.0)
        x = x0 + 0.03 * math.sin(TAU * (t * 2 + ph))
        sp += np.exp(-(((X - x) * W / (1.0 * SS)) ** 2 + ((Y - y) * H / (1.0 * SS)) ** 2))
    img += sp[..., None] * hx('FDE68A') + glow(sp[..., None] * hx('F97316'), 3 * SS, 0.8)
    return frame(img, '450A0A', 'F97316')


def koipond(t):
    """Koiteich: zwei Kois ziehen Kreise, Seerosen und Lichtreflexe."""
    caust = waves(t, 601, 6, (4, 9), (1, 2))
    img = ramp(caust, [(0, '082F49'), (0.6, '0E7490'), (1, '67E8F9')])
    for k, ph in enumerate((0.0, 0.5)):
        ang = TAU * (t + ph)
        body = np.zeros((H, W), np.float32)
        for j in range(14):
            aj = ang - j * 0.09
            fx, fy = 0.5 + 0.27 * math.cos(aj), 0.45 + 0.22 * math.sin(aj)
            rad = max(1.2, 7.0 - j * 0.45) * SS
            body = np.maximum(body, np.exp(-(((X - fx) * W) ** 2 + ((Y - fy) * H) ** 2) / (2 * rad * rad)))
        spots = waves(0, 610 + k, 4, (3, 6), (0, 0)) > (0.55 if k == 0 else 0.62)
        base, spot = (hx('F97316'), hx('FFFFFF')) if k == 0 else (hx('FFFFFF'), hx('DC2626'))
        c = np.where(spots[..., None], spot, base)
        m = np.clip(body * 2.2 - 0.7, 0, 1)[..., None]
        img = img * (1 - m * 0.95) + c * m * 0.95 + glow(m * hx('FED7AA'), 2 * SS, 0.15)
    for (lx, ly) in ((0.22, 0.78), (0.78, 0.2), (0.7, 0.84)):
        pad = np.sqrt(((X - lx) * W / H) ** 2 + (Y - ly) ** 2) < 0.07
        notch = np.abs(np.arctan2(Y - ly, X - lx) - 0.5) < 0.35
        m = (pad & ~notch)[..., None]
        img = np.where(m, hx('15803D'), img)
        img += (np.exp(-(((X - lx) * W / (2 * SS)) ** 2 + ((Y - ly) * H / (2 * SS)) ** 2)))[..., None] * hx('F9A8D4')
    return frame(img, '082F49', '67E8F9')


def prism(t):
    """Prisma: drehende Regenbogenfacetten mit Glanz."""
    cx, cy = 0.5, 0.45
    a = np.arctan2(Y - cy, (X - cx) * W / H)
    r = np.sqrt(((X - cx) * W / H) ** 2 + (Y - cy) ** 2)
    facet = np.floor((a / TAU + t) * 12) / 12
    hue = (facet + r * 0.8) % 1.0
    k = hue[..., None] * 6
    rgb = np.clip(np.concatenate([np.abs(k - 3) - 1, 2 - np.abs(k - 2), 2 - np.abs(k - 4)], axis=-1), 0, 1)
    img = rgb * 0.75 + 0.15
    edge = np.abs(((a / TAU + t) * 12) % 1.0 - 0.5) > 0.47
    img += edge[..., None] * 0.5
    shine = np.exp(-((X + Y - 2.2 * ((t * 2) % 1.0) + 0.2) * 6) ** 2) * 0.6
    img += shine[..., None]
    img *= (0.55 + 0.45 * np.clip(1.4 - r * 1.6, 0, 1))[..., None]
    return frame(img, '1E1B4B', 'FFFFFF')


def frostking(t):
    """Frostkoenig (Drop 3): Nachthimmel mit gruenem Polarlicht, Eiskrone, dichter Schneefall."""
    v = waves(t, 701, 5, (1, 3), (1, 1))
    img = ramp(Y, [(0, '020617'), (0.6, '0C1E3E'), (1, '1E3A5F')])
    band = np.exp(-((Y - 0.25 - 0.08 * np.sin(TAU * (X * 1.5 + t)) ) / 0.09) ** 2) * (0.4 + 0.6 * v)
    img += band[..., None] * hx('34D399') * 0.7 + glow(band[..., None] * hx('22D3EE'), 4 * SS, 0.4)
    crown = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(crown)
    cx, cy, w2 = W * 0.5, H * 0.58, W * 0.26
    pts = [(cx - w2, cy + 20 * SS), (cx - w2, cy - 6 * SS), (cx - w2 * 0.5, cy + 4 * SS), (cx, cy - 22 * SS), (cx + w2 * 0.5, cy + 4 * SS), (cx + w2, cy - 6 * SS), (cx + w2, cy + 20 * SS)]
    d.polygon(pts, fill=255)
    cr = np.asarray(crown, np.float32)[..., None] / 255
    ice = ramp(Y * 2 - 0.6, [(0, 'F0F9FF'), (0.5, '7DD3FC'), (1, '0EA5E9')])
    img = img * (1 - cr) + ice * cr + glow(cr * hx('BAE6FD'), 5 * SS, 0.5 + 0.2 * math.sin(TAU * t))
    snow = stars(0, 702, 1, 1.0, False) * 0
    rr = random.Random(703)
    for k in range(60):
        x0, ph, sp, s = rr.random(), rr.random(), rr.choice([1, 2]), rr.uniform(0.6, 1.5) * SS
        y = (ph + t * sp) % 1.0
        x = (x0 + 0.03 * math.sin(TAU * (t * 2 + ph))) % 1.0
        snow += np.exp(-(((X - x) * W) ** 2 + ((Y - y) * H) ** 2) / (2 * s * s))[..., None]
    img += snow * hx('FFFFFF')
    return frame(img, '0C1E3E', 'BAE6FD')



def cosmos(t):
    """Kosmos (Drop 4): drehende Spiralgalaxie, Sternenfeld, Sternschnuppe."""
    cx, cy = 0.5, 0.45
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy) + 1e-4
    a = np.arctan2(dy, dx)
    arms = 0.5 + 0.5 * np.cos(2 * (a - TAU * t) - r * 22)
    core = np.exp(-(r / 0.06) ** 2)
    v = np.clip(arms * np.exp(-r * 4.5) * 1.4 + core, 0, 1)
    img = ramp(v, [(0, '030014'), (0.3, '3B0764'), (0.6, 'C026D3'), (0.85, 'FBCFE8'), (1, 'FFFBEB')])
    img += stars(t, 801, 70, 1.3)
    s = (t * 2) % 1.0
    tail = np.exp(-(((X - (0.9 - 0.8 * s)) * W - (Y - (0.1 + 0.3 * s)) * H * 0.0) ** 2) / (2 * (1.2 * SS) ** 2)) * 0
    sx, sy = 0.95 - 0.9 * s, 0.05 + 0.35 * s
    for k in range(14):
        img += np.exp(-(((X - (sx + 0.02 * k)) * W) ** 2 + ((Y - (sy - 0.008 * k)) * H) ** 2) / (2 * (1.3 * SS) ** 2))[..., None] * hx('E0F2FE') * (1 - k / 14)
    return frame(img, '1E1B4B', 'F0ABFC')



def dragonfire(t):
    """Drachenfeuer (Drop 5): Drachenauge im Feuersturm, Schuppenmuster, Glut."""
    scale = (0.5 + 0.5 * np.sin(X * 40 + np.floor(Y * 24) * 1.7)) * (0.5 + 0.5 * np.sin(Y * 48))
    base = ramp(scale * 0.6 + 0.2 * waves(t, 901, 4, (2, 4), (1, 1)), [(0, '0C0404'), (0.5, '2A0808'), (1, '5A1010')])
    v = waves(t, 902, 6, (2, 6), (1, 3))
    fire = np.clip(Y * 1.4 + (v - 0.5) * 0.8 - 0.55, 0, 1)
    img = base * (1 - fire[..., None]) + ramp(fire, [(0, '7F1D1D'), (0.5, 'F97316'), (1, 'FDE047')]) * fire[..., None]
    ex, ey = (X - 0.5) * W / H, Y - 0.38
    eye = (ex / 0.2) ** 2 + (ey / 0.11) ** 2 < 1
    slit = np.abs(ex) < 0.018 + 0.012 * math.sin(TAU * t)
    img = np.where(eye[..., None], ramp(np.clip(1 - np.sqrt((ex / 0.2) ** 2 + (ey / 0.11) ** 2), 0, 1), [(0, 'B45309'), (0.6, 'FDE047'), (1, 'FFFBEB')]), img)
    img = np.where((eye & slit)[..., None], hx('0C0404'), img)
    img += glow((eye * 1.0)[..., None] * hx('F97316'), 6 * SS, 0.6)
    return frame(img, '1C0505', 'F97316')



def deepsea(t):
    """Tiefsee (Drop 6): Lichtstrahlen von oben, Kaustik, aufsteigende Blasen, leuchtende Qualle."""
    caust = waves(t, 1001, 6, (5, 10), (1, 2))
    img = ramp(Y + 0.25 * caust - 0.1, [(0, '0E7490'), (0.4, '0C4A6E'), (0.8, '082F49'), (1, '020617')])
    rays = np.clip(np.sin(TAU * (X * 3 + Y * 0.6 + 0.05 * math.sin(TAU * t))) * 0.5 + 0.5, 0, 1) ** 6 * np.clip(1 - Y * 1.3, 0, 1)
    img += rays[..., None] * hx('A5F3FC') * 0.35
    jx, jy = 0.5 + 0.05 * math.sin(TAU * t), 0.5 - 0.04 * math.sin(TAU * t * 2)
    bell = np.clip(1 - (((X - jx) * W / H / 0.16) ** 2 + ((Y - jy) / 0.08) ** 2), 0, 1) * (Y < jy + 0.02)
    img += glow(bell[..., None] * hx('F0ABFC'), 3 * SS, 1.2) + bell[..., None] * hx('FBCFE8') * 0.6
    for k in range(5):
        xx = jx - 0.09 + k * 0.045
        tent = np.exp(-((X - xx - 0.015 * np.sin(Y * 30 + TAU * t + k)) * W / (0.8 * SS)) ** 2) * (Y > jy) * (Y < jy + 0.22)
        img += tent[..., None] * hx('F5D0FE') * 0.8
    rr = random.Random(1002)
    for k in range(20):
        x0, ph, r = rr.random(), rr.random(), rr.uniform(0.8, 2.2) * SS
        y = 1.05 - ((ph + t) % 1.0) * 1.1
        d2 = ((X - x0) * W) ** 2 + ((Y - y) * H) ** 2
        img += (np.abs(np.sqrt(d2) - r) < 0.6 * SS)[..., None] * hx('E0F2FE') * 0.7
    return frame(img, '082F49', '5EEAD4')



def chrono(t):
    """Chronos (Drop 7): grosses Ziffernblatt mit laufenden Zeigern, Zahnraeder, Messingrahmen."""
    img = ramp(Y, [(0, '1C1917'), (1, '292524')])
    cx, cy = 0.5, 0.42
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy)
    a = np.arctan2(dy, dx)
    for gx, gy, R, n, sp in ((0.18, 0.82, 0.12, 10, 1), (0.82, 0.8, 0.1, 8, -2), (0.8, 0.12, 0.07, 6, 3), (0.2, 0.1, 0.08, 7, -1)):
        gdx, gdy = (X - gx) * W / H, Y - gy
        gr = np.sqrt(gdx * gdx + gdy * gdy)
        ga = np.arctan2(gdy, gdx) + TAU * t * sp / n
        tooth = R + 0.018 * (np.cos(ga * n) > 0)
        m = (gr < tooth) & (gr > R * 0.35)
        img = np.where(m[..., None], ramp(gr / R, [(0, '78350F'), (1, 'D97706')]), img)
    face = r < 0.3
    img = np.where(face[..., None], ramp(r / 0.3, [(0, 'FFFBEB'), (0.8, 'FEF3C7'), (1, 'D6B370')]), img)
    ringm = (r > 0.3) & (r < 0.335)
    img = np.where(ringm[..., None], ramp((np.sin(a * 30) + 1) / 2, [(0, 'B45309'), (1, 'FDE68A')]), img)
    for k in range(12):
        ang = TAU * k / 12
        tick = (np.abs(np.sin(a - ang)) * r < 0.006) & (np.cos(a - ang) > 0) & (r > 0.24) & (r < 0.29)
        img = np.where(tick[..., None], hx('1C1917'), img)
    for ang, L, w in ((TAU * t - math.pi / 2, 0.26, 0.006), (TAU * t / 12 - math.pi / 2 + 1.2, 0.17, 0.011)):
        hand = (np.abs(np.sin(a - ang)) * r < w) & (np.cos(a - ang) > 0) & (r < L)
        img = np.where(hand[..., None], hx('1C1917'), img)
    img += glow((face * 1.0)[..., None] * hx('FDE68A'), 5 * SS, 0.25)
    return frame(img, '78350F', 'F59E0B')



def grove(t):
    """Hain (Drop 8): Wald bei Daemmerung, Lichtstrahlen, Gluehwuermchen, fallende Blaetter."""
    img = ramp(Y, [(0, '052E16'), (0.5, '14532D'), (1, '052E16')])
    for k, (x0, w) in enumerate(((0.12, 0.07), (0.38, 0.05), (0.66, 0.08), (0.9, 0.05))):
        trunk = np.abs(X - x0 - 0.01 * np.sin(Y * 8 + k)) < w / 2
        img = np.where(trunk[..., None], ramp(Y, [(0, '1C1917'), (1, '3F2A14')]), img)
    canopy = waves(0, 1101, 5, (4, 8), (0, 0))
    can = (Y < 0.28 + 0.08 * canopy) * 1.0
    img = img * (1 - can[..., None]) + ramp(canopy, [(0, '14532D'), (1, '4ADE80')]) * can[..., None]
    rays = np.clip(np.sin(TAU * (X * 2.5 - Y * 0.5)) * 0.5 + 0.5, 0, 1) ** 8 * np.clip(Y - 0.2, 0, 1) * (1 - can)
    img += rays[..., None] * hx('FEF9C3') * (0.25 + 0.1 * math.sin(TAU * t))
    rr = random.Random(1102)
    ff = np.zeros((H, W), np.float32)
    for k in range(14):
        x0, y0, ph = rr.random(), rr.uniform(0.35, 0.95), rr.random()
        x = x0 + 0.04 * math.sin(TAU * (t + ph))
        y = y0 + 0.03 * math.cos(TAU * (t * 2 + ph))
        a = 0.5 + 0.5 * math.sin(TAU * (t * 2 + ph))
        ff += np.exp(-(((X - x) * W) ** 2 + ((Y - y) * H) ** 2) / (2 * (1.1 * SS) ** 2)) * a
    img += ff[..., None] * hx('FEF08A') + glow(ff[..., None] * hx('FDE047'), 4 * SS, 0.8)
    lf = np.zeros((H, W), np.float32)
    for k in range(8):
        x0, ph = rr.random(), rr.random()
        y = (ph + t) % 1.0
        x = x0 + 0.05 * math.sin(TAU * (t * 2 + ph))
        lf += np.exp(-((((X - x) * W) / (2.2 * SS)) ** 2 + (((Y - y) * H) / (1.2 * SS)) ** 2))
    img = img * (1 - np.clip(lf, 0, 1)[..., None]) + np.clip(lf, 0, 1)[..., None] * hx('FB923C')
    return frame(img, '14532D', '4ADE80')



def sugarland(t):
    """Zuckerreich (Drop 9): Pastell-Verlauf, schwebende Zuckerwatte-Wolken, Streusel, drehender Lutscher."""
    img = ramp(Y + 0.1 * np.sin(TAU * (X + t)), [(0, 'FBCFE8'), (0.5, 'C4B5FD'), (1, 'A5F3FC')])
    cl = waves(t, 1201, 5, (2, 4), (1, 1))
    cloud = np.clip((cl - 0.6) * 4, 0, 1) * (Y > 0.65)
    img = img * (1 - cloud[..., None]) + cloud[..., None] * hx('FFFFFF')
    cx, cy = 0.5, 0.38
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy)
    a = np.arctan2(dy, dx)
    sw = (np.sin(a * 1 + r * 40 - TAU * t) > 0)
    disc = r < 0.2
    img = np.where(disc[..., None], np.where(sw[..., None], hx('F472B6'), hx('FFFFFF')), img)
    stick = (np.abs(X - cx) < 0.012) & (Y > cy + 0.2) & (Y < 0.95)
    img = np.where(stick[..., None], hx('FFFFFF'), img)
    rr = random.Random(1202)
    cols = ['F472B6', '22D3EE', 'FACC15', '4ADE80', 'A78BFA']
    for k in range(40):
        x0, ph, c = rr.random(), rr.random(), cols[k % 5]
        y = (ph + t) % 1.0
        sp = np.exp(-((((X - x0) * W) / (1.6 * SS)) ** 2 + (((Y - y) * H) / (0.7 * SS)) ** 2))
        img = img * (1 - sp[..., None]) + sp[..., None] * hx(c)
    return frame(img, 'F9A8D4', 'FFFFFF')



def pharaoh(t):
    """Pharao (Drop 10): Sonnenscheibe ueber Pyramiden, Hieroglyphen-Band, Sandwehen."""
    img = ramp(Y, [(0, '1E3A8A'), (0.45, 'F59E0B'), (0.7, 'FDE68A'), (1, 'CA8A04')])
    sun = np.sqrt(((X - 0.5) * W / H) ** 2 + (Y - 0.28) ** 2)
    img += glow(((sun < 0.1) * 1.0)[..., None] * hx('FEF9C3'), 6 * SS, 0.8 + 0.2 * math.sin(TAU * t))
    img = np.where((sun < 0.1)[..., None], hx('FEF3C7'), img)
    for cx, w, h in ((0.3, 0.32, 0.3), (0.72, 0.26, 0.24)):
        pyr = (Y > 0.78 - h) & (np.abs(X - cx) < (Y - (0.78 - h)) / h * w)
        shade_l = X < cx
        img = np.where(pyr[..., None], np.where(shade_l[..., None], hx('B45309'), hx('D97706')), img)
    band = (Y > 0.82) & (Y < 0.9)
    img = np.where(band[..., None], hx('1E3A8A'), img)
    gly = band & (np.abs(((X * 10 + t) % 1.0) - 0.5) < 0.18) & (np.abs(Y - 0.86) < 0.025)
    img = np.where(gly[..., None], hx('FACC15'), img)
    sand = np.clip(np.sin(TAU * (X * 4 - t * 2) + Y * 30) * 0.5 + 0.5, 0, 1) ** 8 * (Y > 0.9)
    img += sand[..., None] * hx('FEF3C7') * 0.5
    return frame(img, '78350F', 'FACC15')



def shadowclan(t):
    """Schattenklan (Drop 11): Vollmond hinter Bambus, Ninja-Silhouette, ziehende Wolken."""
    img = ramp(Y, [(0, '0B0B18'), (0.6, '1E1B4B'), (1, '312E81')])
    moon = np.sqrt(((X - 0.55) * W / H) ** 2 + (Y - 0.3) ** 2)
    img = np.where((moon < 0.2)[..., None], ramp(moon / 0.2, [(0, 'F5F3FF'), (1, 'DDD6FE')]), img)
    img += glow(((moon < 0.2) * 1.0)[..., None] * hx('C4B5FD'), 6 * SS, 0.5)
    cl = waves(t, 1301, 4, (2, 4), (1, 1))
    cloud = np.clip((cl - 0.62) * 5, 0, 1) * (np.abs(Y - 0.35) < 0.12)
    img = img * (1 - 0.7 * cloud[..., None]) + cloud[..., None] * hx('4C1D95') * 0.7
    for x0 in (0.08, 0.2, 0.86):
        stalk = np.abs(X - x0 - 0.01 * np.sin(Y * 6 + TAU * t)) < 0.018
        img = np.where(stalk[..., None], hx('052E16'), img)
        nodes = stalk & (np.abs((Y * 8) % 1.0 - 0.5) < 0.04)
        img = np.where(nodes[..., None], hx('14532D'), img)
    sil = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(sil)
    cx, cy = W * 0.55, H * 0.42
    d.ellipse([cx - 9 * SS, cy - 30 * SS, cx + 9 * SS, cy - 12 * SS], fill=255)
    d.polygon([(cx - 12 * SS, cy - 12 * SS), (cx + 12 * SS, cy - 12 * SS), (cx + 18 * SS, cy + 34 * SS), (cx - 18 * SS, cy + 34 * SS)], fill=255)
    d.line([(cx + 8 * SS, cy - 14 * SS), (cx + 30 * SS, cy - 40 * SS)], fill=255, width=2 * SS)
    s = np.asarray(sil, np.float32)[..., None] / 255
    img = img * (1 - s) + s * hx('020617')
    eye = np.exp(-(((X - 0.565) * W) ** 2 + ((Y - 0.42 + 21 * SS / H) * H) ** 2) / (2 * (0.9 * SS) ** 2))
    img += eye[..., None] * hx('C084FC') * (0.6 + 0.4 * math.sin(TAU * t * 2))
    return frame(img, '1E1B4B', 'A78BFA')



def rainbowsky(t):
    """Regenbogenhimmel (Drop 12): Pastellhimmel, Regenbogen, ziehende Wolken, funkelnde Sterne."""
    img = ramp(Y, [(0, 'C4B5FD'), (0.5, 'FBCFE8'), (1, 'A5F3FC')])
    cx, cy = 0.5, 0.75
    r = np.sqrt(((X - cx) * W / H) ** 2 + (Y - cy) ** 2)
    band = (r > 0.32) & (r < 0.5) & (Y < cy)
    k = np.clip((r - 0.32) / 0.18, 0, 1)
    img = np.where(band[..., None], ramp(1 - k, [(0, 'F87171'), (0.2, 'FB923C'), (0.4, 'FACC15'), (0.6, '4ADE80'), (0.8, '60A5FA'), (1, 'C084FC')]) * 0.9 + img * 0.1, img)
    cl = np.zeros((H, W), np.float32)
    rr = random.Random(1401)
    for j in range(5):
        x0, y0, sp = rr.random(), rr.uniform(0.1, 0.95), rr.choice([1, -1])
        x = (x0 + sp * t) % 1.2 - 0.1
        for dx, dy, rad in ((0, 0, 0.07), (-0.06, 0.02, 0.05), (0.06, 0.02, 0.05)):
            cl = np.maximum(cl, np.clip(1 - (((X - x - dx) * W / H) ** 2 + (Y - y0 - dy) ** 2) / rad ** 2, 0, 1))
    img = img * (1 - np.clip(cl * 3, 0, 1)[..., None]) + np.clip(cl * 3, 0, 1)[..., None] * hx('FFFFFF')
    img += stars(t, 1402, 25, 1.2, True, 'FFFFFF') * 0.8
    return frame(img, 'F9A8D4', 'FFFFFF')



def bloodmoon(t):
    """Blutmond (Drop 13): roter Mond, Schloss-Silhouette, Fledermausschwarm, Nebel."""
    img = ramp(Y, [(0, '0C0A09'), (0.5, '1C0306'), (1, '4C0519')])
    moon = np.sqrt(((X - 0.5) * W / H) ** 2 + (Y - 0.3) ** 2)
    img = np.where((moon < 0.19)[..., None], ramp(moon / 0.19 + 0.15 * waves(0, 1501, 3, (3, 6), (0, 0)), [(0, 'FDA4AF'), (0.5, 'E11D48'), (1, '881337')]), img)
    img += glow(((moon < 0.19) * 1.0)[..., None] * hx('E11D48'), 8 * SS, 0.7)
    cas = Image.new('L', (W, H), 0)
    d = ImageDraw.Draw(cas)
    base = H * 0.78
    for x0, w, h in ((0.15, 0.1, 0.22), (0.3, 0.16, 0.14), (0.5, 0.12, 0.3), (0.68, 0.16, 0.16), (0.85, 0.1, 0.24)):
        d.rectangle([W * (x0 - w / 2), base - H * h, W * (x0 + w / 2), H], fill=255)
        d.polygon([(W * (x0 - w / 2 - 0.01), base - H * h), (W * x0, base - H * (h + 0.08)), (W * (x0 + w / 2 + 0.01), base - H * h)], fill=255)
    c = np.asarray(cas, np.float32)[..., None] / 255
    img = img * (1 - c) + c * hx('050505')
    rr = random.Random(1502)
    for k in range(9):
        ph, y0 = rr.random(), rr.uniform(0.15, 0.6)
        x = (ph + t) % 1.2 - 0.1
        y = y0 + 0.03 * math.sin(TAU * (t * 3 + ph))
        flap = 0.5 + 0.5 * math.sin(TAU * (t * 6 + ph))
        bat = (np.abs(X - x) < 0.035) & (np.abs(Y - y - (np.abs(X - x) * (0.6 - flap)) ) < 0.008 + 0.006 * (np.abs(X - x) < 0.01))
        img = np.where(bat[..., None], hx('050505'), img)
    fog = np.clip(waves(t, 1503, 4, (2, 4), (1, 1)) - 0.4, 0, 1) * (Y > 0.7) * 0.5
    img += fog[..., None] * hx('9F1239')
    return frame(img, '4C0519', 'E11D48')



def reactor(t):
    """Reaktor (Drop 14): pulsierender Energiekern, rotierende Ringsegmente, Schaltkreis-Linien."""
    img = ramp(Y, [(0, '0B1220'), (1, '111827')])
    grid = ((np.abs(np.sin(X * 26)) < 0.05) | (np.abs(np.sin(Y * 40)) < 0.04)) * 1.0
    img += grid[..., None] * hx('164E63') * 0.6
    cx, cy = 0.5, 0.45
    dx, dy = (X - cx) * W / H, Y - cy
    r = np.sqrt(dx * dx + dy * dy)
    a = np.arctan2(dy, dx)
    pulse = 0.5 + 0.5 * math.sin(TAU * t * 2)
    core = np.exp(-(r / (0.07 + 0.015 * pulse)) ** 2)
    img += core[..., None] * hx('E0F2FE') + glow(core[..., None] * hx('22D3EE'), 6 * SS, 1.2)
    for R, n, sp, w in ((0.16, 6, 1, 0.02), (0.24, 8, -1, 0.015), (0.31, 12, 2, 0.01)):
        seg = (np.abs(r - R) < w) & (np.cos((a + TAU * t * sp / n) * n) > 0.2)
        img = np.where(seg[..., None], hx('67E8F9'), img)
    trace = np.zeros((H, W), np.float32)
    rr = random.Random(1601)
    for k in range(6):
        y0 = rr.uniform(0.05, 0.95)
        head = (t + k / 6) % 1.0
        trace += (np.abs(Y - y0) < 0.006) * np.clip(1 - np.abs(X - head) * 8, 0, 1)
    img += trace[..., None] * hx('A5F3FC')
    return frame(img, '1F2937', '22D3EE')



def _mask(draw):
    im = Image.new('L', (W * 2, H * 2), 0)
    draw(ImageDraw.Draw(im), W * 2, H * 2)
    return np.asarray(im.resize((W, H), Image.LANCZOS), np.float32) / 255


def _over(img, m, col):
    m = np.clip(m, 0, 1)[..., None]
    return img * (1 - m) + m * (col if isinstance(col, np.ndarray) else hx(col))


def soulking(t):
    img = ramp(Y, [(0, '030A0C'), (0.55, '06221F'), (1, '0B3B36')])
    fire = np.zeros((H, W), np.float32)
    for f, sp, a, ph in ((3, 1, 0.5, 0.1), (5, 2, 0.32, 0.4), (9, 3, 0.2, 0.7)):
        fire += a * np.sin(TAU * (X * f + ph) + 1.6 * np.sin(TAU * (Y * 1.5 + t * sp + ph)) + TAU * t * sp)
    h = np.clip((Y - 0.72 + 0.13 * fire) / 0.28, 0, 1)
    img = _over(img, h ** 1.1, ramp(h, [(0, '0F766E'), (0.45, '2DD4BF'), (0.8, 'CCFBF1'), (1, 'FFFFFF')]))
    bobv = 0.012 * math.sin(TAU * t)

    def P(x, y, w, hh): return (x * w, (y + bobv) * hh)

    def sk(d, w, hh):
        d.ellipse([*P(0.24, 0.235, w, hh), *P(0.76, 0.535, w, hh)], fill=255)
        d.rounded_rectangle([*P(0.34, 0.45, w, hh), *P(0.66, 0.605, w, hh)], int(0.04 * w), fill=255)

    def holes(d, w, hh):
        for s in (-1, 1):
            cx = 0.5 + s * 0.118
            d.ellipse([*P(cx - 0.085, 0.375, w, hh), *P(cx + 0.085, 0.475, w, hh)], fill=255)
        d.polygon([P(0.5, 0.468, w, hh), P(0.462, 0.515, w, hh), P(0.538, 0.515, w, hh)], fill=255)
        for k in range(6): d.line([P(0.375 + k * 0.05, 0.545, w, hh), P(0.375 + k * 0.05, 0.6, w, hh)], fill=255, width=max(1, int(0.012 * w)))
        d.line([P(0.35, 0.572, w, hh), P(0.65, 0.572, w, hh)], fill=255, width=max(1, int(0.01 * w)))

    def cr(d, w, hh):
        d.polygon([P(x, y, w, hh) for x, y in ((0.24, 0.29), (0.2, 0.13), (0.32, 0.205), (0.36, 0.07), (0.44, 0.19), (0.5, 0.035), (0.56, 0.19), (0.64, 0.07), (0.68, 0.205), (0.8, 0.13), (0.76, 0.29), (0.5, 0.255))], fill=255)
    S0, HO, C0 = _mask(sk), _mask(holes), _mask(cr)
    img += glow(np.clip(S0 + C0, 0, 1)[..., None] * hx('14B8A6'), 9 * SS, 0.85)
    img = _over(img, S0, ramp(np.clip((Y - 0.23) / 0.38 + 0.5 * np.abs(X - 0.44), 0, 1), [(0, 'FBF7E8'), (0.6, 'D3C8A8'), (1, '7E7357')]))
    img = _over(img, HO, '04090A')
    img = _over(img, C0, ramp(np.clip((Y - 0.03) / 0.26, 0, 1), [(0, 'E6FFFA'), (0.4, '5EAFA8'), (1, '17383B')]))
    eye = np.zeros((H, W), np.float32)
    for s in (-1, 1): eye += np.exp(-(((X - 0.5 - s * 0.118) / 0.034) ** 2 + ((Y - 0.428 - bobv) / 0.02) ** 2))
    img += eye[..., None] * hx('99F6E4') * (1 + 0.25 * math.sin(TAU * t * 2)) + glow(eye[..., None] * hx('2DD4BF'), 4 * SS, 1.3)
    rr = random.Random(1701)
    for k in range(16):
        x0, ph, r0 = rr.uniform(0.06, 0.94), rr.random(), rr.uniform(0.006, 0.014)
        u = (ph + t) % 1
        y = 0.95 - 0.9 * u
        x = x0 + 0.03 * math.sin(TAU * (2 * t + ph))
        img += (np.exp(-(((X - x) / r0) ** 2 + ((Y - y) / (r0 * 1.1)) ** 2)) * math.sin(math.pi * u))[..., None] * hx('A7F3E4')
    return frame(img, '0B2B2A', '2DD4BF')


def moonlight(t):
    hz = 0.6
    img = ramp(Y / hz, [(0, '080B24'), (0.6, '1E2560'), (1, '5B66B8')])
    img += stars(t, 1711, 60, 1.1, True, 'EEF2FF') * (Y < hz)[..., None]
    asp = W / H
    r = np.sqrt(((X - 0.5) * asp) ** 2 + (Y - 0.27) ** 2)
    R = 0.155
    disc = np.clip((R - r) * H / 2, 0, 1)
    crat = 0.5 * waves(0, 1712, 5, (3, 9), (0, 0)) + 0.5 * waves(0, 1713, 4, (8, 15), (0, 0))
    img += (np.exp(-np.clip(r - R, 0, 9) * 11) * (0.42 + 0.05 * math.sin(TAU * t)))[..., None] * hx('C7D2FE')
    img = _over(img, disc, ramp(np.clip(crat * 1.05 - 0.1 + 0.35 * (r / R) ** 3, 0, 1), [(0, 'FFFFFF'), (0.5, 'FFF6D8'), (1, 'C9B98A')]))
    for k, (y0, sp, a) in enumerate(((0.36, 1, 0.75), (0.2, -1, 0.5), (0.47, 1, 0.65))):
        cl = np.zeros((H, W), np.float32)
        x0 = (0.2 + 0.33 * k + sp * t) % 1
        for dx in (-1, 0, 1):
            for j in range(5): cl = np.maximum(cl, np.exp(-(((X - x0 - dx - (j - 2) * 0.09) / 0.085) ** 2 + ((Y - y0 - 0.008 * (j % 2)) / 0.013) ** 2)))
        img = _over(img, cl * a, 'A5B0E8')

    def hills(d, w, hh):
        d.polygon([(0, hz * hh)] + [(x / 40 * w, (hz - 0.035 - 0.028 * math.sin(x * 0.33) - 0.016 * math.sin(x * 0.9 + 1)) * hh) for x in range(41)] + [(w, hz * hh)], fill=255)
    img = _over(img, _mask(hills), '0B0F2E')
    sea = Y > hz
    d = np.clip((Y - hz) / (1 - hz), 0, 1)
    water = ramp(d, [(0, '48539F'), (0.35, '1B2258'), (1, '070A22')])
    img = np.where(sea[..., None], water, img)
    wob = 0.03 * d * np.sin(TAU * (Y * 26 / (0.5 + d) - t * 2)) + 0.016 * np.sin(TAU * (Y * 47 + t * 3))
    width = 0.1 + 0.1 * d
    glit = np.clip(1 - np.abs(X - 0.5 + wob) / width, 0, 1) ** 0.7 * (0.45 + 0.55 * np.sin(TAU * (Y * 44 / (0.6 + d) - t * 2) + 3 * np.sin(X * 22)))
    img += (np.clip(glit, 0, 1) * sea * (1 - 0.45 * d))[..., None] * hx('FFF3CC') * 0.95
    img += ((np.sin(TAU * (Y * 60 / (0.6 + d) - t) + 5 * np.sin(X * 14 + TAU * t)) > 0.93) * sea * 0.16)[..., None] * hx('A5B4FC')
    return frame(img, '141A45', 'E0E7FF')


def _blade(d, w, hh, cx, y0, y1, bw, tilt=0.0):
    def p(u, v): return ((cx + v + tilt * (u - 0.5)) * w, (y0 + (y1 - y0) * u) * hh)
    return p


def bladestorm(t):
    asp = W / H
    img = ramp(Y, [(0, '1A0509'), (0.5, '4A0A16'), (1, '14060A')])
    r, a = np.sqrt(((X - 0.5) * asp) ** 2 + (Y - 0.45) ** 2), np.arctan2(Y - 0.45, (X - 0.5) * asp)
    img += ((0.5 + 0.5 * np.cos(a * 14 + TAU * t)) ** 3 * np.exp(-r * 4.5))[..., None] * hx('F59E0B') * 0.55
    ringm = np.exp(-((r - 0.27) / 0.006) ** 2) + np.exp(-((r - 0.235) / 0.004) ** 2) * 0.7
    ringm += (np.abs(r - 0.2525) < 0.013) * (np.cos(a * 18 - TAU * t) > 0.55) * 0.75
    img += ringm[..., None] * hx('FBBF24') + glow(ringm[..., None] * hx('F59E0B'), 4 * SS, 0.8)

    def sw(cx, cy, L, ang, bw):
        ca, sa = math.cos(ang), math.sin(ang)

        def q(u, v, w, hh): return ((cx + (u * ca - v * sa) / asp) * w, (cy + u * sa + v * ca) * hh)
        def left(d, w, hh): d.polygon([q(u, v, w, hh) for u, v in ((-L * 0.42, 0), (-L * 0.42, bw), (L * 0.42, bw * 0.8), (L * 0.55, 0))], fill=255)
        def right(d, w, hh): d.polygon([q(u, v, w, hh) for u, v in ((-L * 0.42, 0), (-L * 0.42, -bw), (L * 0.42, -bw * 0.8), (L * 0.55, 0))], fill=255)
        def gold(d, w, hh):
            d.polygon([q(u, v, w, hh) for u, v in ((-L * 0.42, bw * 2.9), (-L * 0.455, bw * 2.9), (-L * 0.475, 0), (-L * 0.455, -bw * 2.9), (-L * 0.42, -bw * 2.9), (-L * 0.435, 0))], fill=255)
            x, y = q(-L * 0.625, 0, w, hh)
            k = bw * 0.95 * hh
            d.ellipse([x - k, y - k, x + k, y + k], fill=255)
        def grip(d, w, hh): d.polygon([q(u, v, w, hh) for u, v in ((-L * 0.45, bw * 0.45), (-L * 0.6, bw * 0.4), (-L * 0.6, -bw * 0.4), (-L * 0.45, -bw * 0.45))], fill=255)
        def core(d, w, hh): d.line([q(-L * 0.38, 0, w, hh), q(L * 0.36, 0, w, hh)], fill=255, width=max(2, int(bw * 0.45 * hh)))
        return [_mask(f) for f in (left, right, grip, gold, core)]
    for k in range(6):
        b = TAU * k / 6 + TAU * t / 6
        cx, cy = 0.5 + 0.335 * math.cos(b), 0.45 + 0.335 * math.sin(b) * 1.05
        l, r_, g_, o_, c_ = sw(cx, cy, 0.19, b, 0.0125)
        img = _over(img, np.clip(l + r_ + o_, 0, 1) * 0.95, 'D8A23A')
        img = _over(img, l, 'E2E8F0'); img = _over(img, r_, '7C8BA1'); img = _over(img, c_ * 0.9, 'FFF3C4')
    l, r_, g_, o_, c_ = sw(0.5, 0.47, 0.72, math.pi / 2, 0.036)
    allm = np.clip(l + r_ + g_ + o_, 0, 1)
    img += glow(allm[..., None] * hx('F59E0B'), 7 * SS, 0.8)
    sweep = np.exp(-(((Y - X * 0.3) - (t * 1.7 - 0.45)) / 0.035) ** 2)[..., None]
    img = _over(img, l, ramp(Y, [(0, 'FFFFFF'), (0.6, 'DCE4EF'), (1, 'A7B4C7')]) + sweep * 0.6)
    img = _over(img, r_, ramp(Y, [(0, 'A9B6C9'), (0.6, '75849B'), (1, '4B5A70')]) + sweep * 0.6)
    img = _over(img, g_, '5B1A2C'); img = _over(img, o_, ramp(np.abs(X - 0.5) * 3 + 0.2, [(0, 'FFF3C4'), (0.5, 'F2C14E'), (1, '9A6516')]))
    img = _over(img, c_, ramp(np.full((H, W), 0.5 + 0.5 * math.sin(TAU * t), np.float32), [(0, 'F59E0B'), (1, 'FFFBEB')]))
    rr = random.Random(1721)
    for k in range(20):
        x0, ph, s0 = rr.random(), rr.random(), rr.uniform(0.004, 0.009)
        u = (ph + t) % 1
        img += (np.exp(-(((X - x0 - 0.03 * math.sin(TAU * (t + ph))) / s0) ** 2 + ((Y - 1 + u) / s0) ** 2)) * math.sin(math.pi * u))[..., None] * hx('FDBA74') * 1.2
    return frame(img, '3B0A14', 'F2C14E')


def greatwave(t):
    asp = W / H
    img = ramp(Y, [(0, 'F6E7C8'), (0.45, 'F3C9A5'), (0.7, 'E89B83'), (1, 'E89B83')])
    rs = np.sqrt(((X - 0.68) * asp) ** 2 + (Y - 0.2) ** 2)
    img = _over(img, np.clip((0.092 - rs) * H / 2, 0, 1), 'D93A2B')

    def fuji(d, w, hh): d.polygon([(0.0 * w, 0.62 * hh), (0.2 * w, 0.44 * hh), (0.27 * w, 0.44 * hh), (0.52 * w, 0.62 * hh)], fill=255)
    def snow(d, w, hh): d.polygon([(x * w, y * hh) for x, y in ((0.125, 0.508), (0.2, 0.44), (0.27, 0.44), (0.36, 0.504), (0.31, 0.492), (0.275, 0.52), (0.235, 0.492), (0.19, 0.518))], fill=255)
    img = _over(img, _mask(fuji), '5C7FA6'); img = _over(img, _mask(snow), 'FFFDF5')
    s = math.sin(TAU * t)
    c = math.cos(TAU * t)

    def cr(pts, n=9):
        ext = [pts[0]] + pts + [pts[-1]]
        out = []
        for i in range(1, len(ext) - 2):
            p0, p1, p2, p3 = ext[i - 1:i + 3]
            for k in range(n):
                q = k / n
                out.append(tuple(0.5 * (2 * p1[j] + (p2[j] - p0[j]) * q + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * q * q + (3 * p1[j] - p0[j] - 3 * p2[j] + p3[j]) * q ** 3) for j in (0, 1)))
        return out + [pts[-1]]
    sx, sy = 0.012 * s, 0.01 * c
    crest = cr([(1.06, 0.44), (0.9, 0.355), (0.72, 0.29), (0.52, 0.285), (0.34, 0.345), (0.23, 0.44), (0.2, 0.52)])
    lip = cr([(0.2, 0.52), (0.29, 0.455), (0.4, 0.425), (0.51, 0.455), (0.565, 0.54), (0.53, 0.65), (0.4, 0.75), (0.2, 0.8)])
    shape = [(x + sx, y + sy) for x, y in crest + lip] + [(0.2, 0.95), (1.06, 0.95)]
    body = _mask(lambda d, w, hh: d.polygon([(x * w, y * hh) for x, y in shape], fill=255))
    cxw, cyw = 0.42 + sx, 0.62 + sy
    rw = np.sqrt(((X - cxw) * asp * 1.25) ** 2 + (Y - cyw) ** 2)
    lines = 0.5 + 0.5 * np.sin(TAU * (rw * 21 + 0.5 * np.sin(np.arctan2(Y - cyw, X - cxw) * 2) - t * 2))
    img = _over(img, body, ramp(np.clip(lines, 0, 1), [(0, '0F2C59'), (0.5, '1D4F8F'), (0.78, '3C7FB8'), (0.9, 'DCEBF2'), (1, 'FFFFFF')]))
    rr = random.Random(1731)
    for k, (x, y) in enumerate(crest[::2] + lip[:22:2]):
        q = rr.uniform(0.013, 0.026) * (1 + 0.15 * math.sin(TAU * (t + rr.random()))) * (1 if k < 27 else 0.6)
        for m_ in range(2):
            ox, oy = rr.uniform(-0.02, 0.02), rr.uniform(-0.012, 0.012)
            d2 = np.sqrt(((X - x - sx - ox) * asp) ** 2 + (Y - y - sy - oy) ** 2)
            img = _over(img, np.clip((q - d2) * H / 1.6, 0, 1), 'FFFFFF')
    for k in range(22):
        ph, x0 = rr.random(), rr.uniform(0.0, 0.5)
        u = (ph + t) % 1
        x, y, q = x0 - 0.06 * u, 0.36 + 0.3 * u * u - 0.05 * math.sin(math.pi * u), rr.uniform(0.004, 0.009)
        img = _over(img, np.clip((q - np.sqrt(((X - x) * asp) ** 2 + (Y - y) ** 2)) * H / 1.4, 0, 1) * math.sin(math.pi * u), 'FFFFFF')
    for k, (y0, amp, c0, c1) in enumerate(((0.76, 0.02, '2E6BA6', 'EAF4F8'), (0.84, 0.024, '1B4B87', 'D5E9F2'), (0.92, 0.02, '0F2C59', 'B9D7E8'))):
        dirn = 1 if k % 2 else -1
        yy = y0 + amp * np.sin(TAU * (X * 2 + dirn * t + k * 0.3)) + amp * 0.35 * np.sin(TAU * (X * 5 - dirn * t))
        img = _over(img, np.clip((Y - yy) * H / 2, 0, 1), c0)
        img = _over(img, np.exp(-((Y - yy - 0.006) / 0.008) ** 2), c1)
        img = _over(img, np.exp(-((Y - yy - 0.034) / 0.004) ** 2) * 0.5, c1)
    return frame(img, '0F2C59', 'F6E7C8')


def eventhorizon(t):
    asp = W / H
    img = ramp(Y, [(0, '03020A'), (0.5, '0B0618'), (1, '04030C')])
    img += (np.clip(waves(t, 1741, 6, (1, 4), (1, 1)) - 0.45, 0, 1) ** 1.3)[..., None] * hx('4C1D95') * 0.9
    dx, dy = (X - 0.5) * asp, Y - 0.45
    ca, sa = math.cos(-0.32), math.sin(-0.32)
    u, v = dx * ca - dy * sa, dx * sa + dy * ca
    r = np.hypot(u, v)
    img += stars(t, 1742, 55, 1.1, True, 'E9E5FF') * np.clip((r - 0.17) * 20, 0, 1)[..., None]
    R = 0.112
    fire = [(0, '7C1D0B'), (0.35, 'EA580C'), (0.7, 'FDBA74'), (1, 'FFFBEB')]
    halo = np.exp(-np.abs(r - R * 1.17) / 0.011)
    ang = np.arctan2(v, u)
    tex = 0.72 + 0.28 * np.sin(ang * 5 - TAU * t + 9 * r * 6)
    img = img * (1 - np.clip(halo, 0, 1)[..., None]) + ramp(np.clip(halo * tex, 0, 1), fire) * np.clip(halo * 1.15, 0, 1)[..., None]
    arch = np.exp(-(((np.hypot(u, v * 1.02) - R * 1.42) / 0.022) ** 2)) * (v < 0.01) * 0.8
    img += arch[..., None] * ramp(np.clip(tex, 0, 1), fire) * 0.75
    img *= np.clip((r - R) * 60, 0, 1)[..., None]
    e = np.hypot(u, v / 0.155)
    band = np.clip((e - R * 1.25) * 18, 0, 1) * np.clip((0.315 - e) * 8, 0, 1)
    a2 = np.arctan2(v / 0.155, u)
    swirl = 0.5 + 0.26 * np.sin(a2 * 4 - TAU * t * 2 + e * 60) + 0.24 * np.sin(e * 170 + a2 * 2 - TAU * t)
    heat = np.clip(swirl * 0.7 + (1 - (e - 0.12) / 0.2) * 0.45, 0, 1) * (1 - 0.3 * u / 0.3)
    front = band * ((v > -0.004) | (r > R * 1.05))
    img = _over(img, np.clip(front * 1.1, 0, 1), ramp(np.clip(heat, 0, 1), fire))
    img += glow((front * np.clip(heat, 0, 1) + halo * 0.7)[..., None] * hx('FB923C'), 7 * SS, 0.75)
    jet = np.exp(-(u / (0.006 + 0.05 * np.abs(v))) ** 2) * np.clip((np.abs(v) - R * 1.1) * 12, 0, 1) * np.exp(-np.abs(v) * 3.2) * (0.75 + 0.25 * np.sin(TAU * (np.abs(v) * 9 - t * 2)))
    img += jet[..., None] * hx('93C5FD') * 0.9
    return frame(img, '0B0618', 'FB923C')


PIX = {
    'inv': ('00100000100', '00010001000', '00111111100', '01101110110', '11111111111', '10111111101', '10100000101', '00011011000'),
    'inv2': ('00100000100', '10010001001', '10111111101', '11101110111', '11111111111', '01111111110', '00100000100', '01000000010'),
    'ship': ('0000001000000', '0000011100000', '0000011100000', '0111111111110', '1111111111111', '1111111111111', '1111111111111'),
    'heart': ('0110110', '1111111', '1111111', '0111110', '0011100', '0001000'),
}


def arcade(t):
    gw, gh = 40, 64
    g = np.zeros((gh, gw, 3), np.float32)
    g[:] = hx('07071A')
    f = int(round(t * N)) % N
    rr = random.Random(1751)
    for k in range(34):
        x, y, s = rr.randrange(2, gw - 2), rr.randrange(gh), rr.choice([1, 1, 2])
        g[(y + f * gh * s // N) % gh, x] = hx(('3B3F78', '6B70B8')[s - 1])

    def put(name, x, y, col):
        for j, row in enumerate(PIX[name]):
            for i, ch in enumerate(row):
                if ch == '1' and 0 <= x + i < gw and 0 <= y + j < gh: g[y + j, x + i] = hx(col)
    step = [0, 1, 2, 3, 3, 2, 1, 0, -1, -2, -2, -1][f]
    hit = 6 <= f <= 8
    for r, col in enumerate(('F472B6', '22D3EE', 'A3E635')):
        for c in range(2):
            x, y = 7 + c * 15 + step, 12 + r * 11
            if r == 2 and c == 1 and f >= 6:
                if hit:
                    for q in range(8):
                        a = q * math.pi / 4
                        rad = 2 + (f - 6) * 2
                        yy, xx = int(y + 4 + rad * math.sin(a)), int(x + 5 + rad * math.cos(a))
                        if 0 <= yy < gh and 0 <= xx < gw: g[yy, xx] = hx(('FFFFFF', 'FDE047', 'FB923C')[f - 6])
                continue
            put('inv' if f // 2 % 2 == 0 else 'inv2', x, y, col)
    put('ship', 21, 53, 'FDE047')
    if f < 6:
        y = 51 - f * 2
        for q in range(3): g[max(0, y - q), 27] = hx('FFFFFF')
    for q in range(3): put('heart', 4 + q * 9, 3, 'EF4444' if q < 2 or f % 4 < 2 else '4B1520')
    for b in range(2):
        for j in range(3):
            for i in range(7):
                if not (j == 2 and 2 <= i <= 4) and (i + j * 3 + b) % 9 != 8: g[46 + j, 6 + b * 21 + i] = hx('34D399')
    big = np.repeat(np.repeat(g, H // gh, 0), W // gw, 1)
    scan = 0.86 + 0.14 * (np.arange(H) % (H // gh) < H // gh * 0.75)[:, None, None]
    img = big * scan + glow(big, 3 * SS, 0.55)
    return frame(img, '1E1B4B', 'F472B6')


MOTIFS = {
    'celestial': (celestial, 'feather', 'F7D774', 'FFF7D6', 'FFFFFF'),
    'abyss': (abyss, 'bat', '1A0B2E', 'A855F7', 'F0ABFC'),
    'solar': (solar, 'flame', 'B91C1C', 'FDE047', 'FFF7D6'),
    'borealis': (borealis, 'feather', '0B1E3F', '34D399', '22D3EE'),
    'nebula': (nebula, 'crystal', '312E81', 'F0ABFC', '22D3EE'),
    'starfall': (starfall, 'feather', '1E1B4B', 'FDE68A', 'F0ABFC'),
    'thunder': (thunder, 'bat', '1E293B', '93C5FD', 'E0F2FE'),
    'cascade': (cascade, 'petal', '1C1917', '38BDF8', 'F0F9FF'),
    'circuit': (circuit, 'tech', '052E16', '4ADE80', '86EFAC'),
    'glitch': (glitch, 'tech', '1E0A3C', 'F0ABFC', '22D3EE'),
    'blossom': (blossom, 'petal', '4A1033', 'FBCFE8', 'F9A8D4'),
    'lavalamp': (lavalamp, 'flame', '581C87', 'FB923C', 'FDE047'),
    'tempest': (tempest, 'bat', '0F172A', '60A5FA', 'E0F2FE'),
    'shogun': (shogun, 'petal', '450A0A', 'DC2626', 'FBCFE8'),
    'hyperspace': (hyperspace, 'tech', '1E1B4B', 'A5B4FC', 'E0E7FF'),
    'inferno': (inferno, 'flame', '450A0A', 'F97316', 'FDE68A'),
    'koipond': (koipond, 'petal', '082F49', 'F97316', '67E8F9'),
    'prism': (prism, 'crystal', '1E1B4B', 'F0ABFC', 'FFFFFF'),
    'frostking': (frostking, 'crystal', '0C1E3E', '7DD3FC', 'F0F9FF'),
    'cosmos': (cosmos, 'feather', '1E1B4B', 'C026D3', 'FBCFE8'),
    'dragonfire': (dragonfire, 'bat', '1C0505', 'F97316', 'FDE047'),
    'deepsea': (deepsea, 'petal', '082F49', '14B8A6', 'A5F3FC'),
    'chrono': (chrono, 'tech', '78350F', 'F59E0B', 'FDE68A'),
    'grove': (grove, 'petal', '14532D', '4ADE80', 'FEF08A'),
    'sugarland': (sugarland, 'petal', 'F9A8D4', 'C4B5FD', 'FFFFFF'),
    'pharaoh': (pharaoh, 'feather', '78350F', 'FACC15', 'FEF9C3'),
    'shadowclan': (shadowclan, 'feather', '1E1B4B', '7C3AED', 'C4B5FD'),
    'rainbowsky': (rainbowsky, 'feather', 'F9A8D4', 'C4B5FD', 'FFFFFF'),
    'bloodmoon': (bloodmoon, 'bat', '1C0306', 'BE123C', 'FDA4AF'),
    'reactor': (reactor, 'tech', '1F2937', '22D3EE', 'E0F2FE'),
    'soulking': (soulking, 'bat', '0B3B36', '2DD4BF', 'F0FDFA'),
    'moonlight': (moonlight, 'feather', '1E2560', 'A5B4FC', 'FFF6D8'),
    'bladestorm': (bladestorm, 'tech', '4A0A16', 'F2C14E', 'E2E8F0'),
    'greatwave': (greatwave, 'petal', '0F2C59', '3C7FB8', 'FFFFFF'),
    'eventhorizon': (eventhorizon, 'flame', '0B0618', 'EA580C', 'FFFBEB'),
    'arcade': (arcade, 'tech', '07071A', 'F472B6', '22D3EE'),
}


def to_img(a):
    return Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).resize((FW, FH), Image.LANCZOS)


def layout(face):
    """Umhang-Layout 64x32 (mal S) aus der Rueckseite: Innenseite dunkler, Kanten aus den Randpixeln."""
    im = Image.new('RGBA', (64 * S, 32 * S), (0, 0, 0, 0))
    im.paste(face, (S, S))
    im.paste(face.point(lambda v: int(v * 0.6)), (12 * S, S))
    px, fp = im.load(), face.load()
    for i in range(FW):
        for j in range(S): px[S + i, j] = fp[i, 0] + (255,); px[11 * S + i, j] = fp[i, FH - 1] + (255,)
    for j in range(FH):
        for i in range(S): px[i, S + j] = fp[0, j] + (255,); px[11 * S + i, S + j] = fp[FW - 1, j] + (255,)
    return im


def make(name, f):
    faces = [to_img(f(k / N)) for k in range(N)]
    strip = Image.new('RGBA', (64 * S, 32 * S * N), (0, 0, 0, 0))
    for k, fc in enumerate(faces): strip.paste(layout(fc), (0, 32 * S * k))
    first = layout(faces[0])
    ely = faces[0].resize((192, 352), Image.LANCZOS)
    for o in CAPE_OUT:
        first.save(o / f'{name}.png', optimize=True)
        strip.save(o / f'{name}_anim.png', optimize=True)
    for o in ELY_OUT: ely.save(o / f'{name}.png', optimize=True)
    return faces


if __name__ == '__main__':
    only = [a for a in sys.argv[1:] if not a.endswith('.png')]
    sheet_path = next((a for a in sys.argv[1:] if a.endswith('.png')), None)
    rows = []
    for name, (f, *_rest) in MOTIFS.items():
        if only and name not in only: continue
        rows.append((name, make(name, f)))
        print('fertig:', name)
    meta = {k: [N, FPS] for k in MOTIFS}
    for p in META_OUT: p.write_text(json.dumps(meta), encoding='utf-8')
    if sheet_path:
        sheet = Image.new('RGB', (6 * (FW + 6), len(rows) * (FH + 6)), (20, 20, 28))
        for r, (name, faces) in enumerate(rows):
            for c in range(6): sheet.paste(faces[c * N // 6], (c * (FW + 6), r * (FH + 6)))
        sheet.save(sheet_path)
