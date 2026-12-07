"""3D-Cosmetics "Drop 9" (Launcher 0.6.57 / Boost 1.30.7): Suessigkeiten-Set Zuckerreich (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feather_spine, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2033)
WINGS, HATS, PETS, AURAS, BACKS, FACES = {}, {}, {}, {}, {}, {}


def wing(name, flap=(7, 18)):
    m = Model('wing', True, [1.5, 4, 2.4], list(flap)); WINGS[name] = m; return m


def hat(name):
    m = Model('hat'); HATS[name] = m; return m


def pet(name, mb=(1.1, 1.5, 5)):
    m = Model('pet'); m.mb = list(mb) + list(PET); PETS[name] = m; m.push(PET); return m


def at(v):
    return add(PET, v)


def aura(name):
    m = Model('aura'); AURAS[name] = m; return m


def back(name):
    m = Model('back'); BACKS[name] = m; return m


def face(name):
    m = Model('face'); FACES[name] = m; return m


PASTEL = ['F9A8D4', 'A5F3FC', 'FDE68A', 'C4B5FD', 'BBF7D0']


def lolli(m, c, r, cols, nrm_ry=0, stick=0):
    """Spirallutscher in der XY-Ebene (optional mit Stiel nach unten)."""
    m.push(c, ry=nrm_ry)
    pts = []
    for k in range(60):
        t = k / 59
        a = t * TAU * 3
        pts.append((r * t * math.cos(a), r * t * math.sin(a), 0))
    m.tube(pts, lambda t: 0.28 * r * (0.4 + 0.6 * t), lambda t, a: cols[int(t * 12) % len(cols)], 6, True, 0.6)
    if stick: m.tube([(0, r, 0), (0, r + stick, 0)], 0.18, 'FFFFFF', 5)
    m.pop()


def candy(m, c, col, rz=0):
    """Bonbon mit Wicklern."""
    m.push(c, rz=rz)
    m.ball((0, 0, 0), 0.6, col, 8, 5, (1.2, 0.9, 0.9))
    for s in (-1, 1):
        m.shard((s * 0.6, 0, 0), (s * 1.3, 0, 0), 0.45, col, 'FFFFFF', 4)
    m.pop()


m = wing('candywing', (8, 18))
for i in range(11):
    t = i / 10
    p = lerp((2.0, 1.0, 2.8), (14.0, -10.0, 3.9), 1 - t)
    a = 54 - t * 118
    L = 20 - 7 * t + 3 * math.sin(t * math.pi)
    sp = feather_spine(p[0], p[1], p[2] + 0.3 + i * 0.12, a, L, 10, 0.8, 6)
    col = PASTEL[i % len(PASTEL)]
    m.group(0.25, 1)
    m.tube(sp, lambda u: 1.0 * (1 - u * 0.5) + 0.2, lambda u, b, col=col: col if int(u * 10 + b * 0.6) % 2 else 'FFFFFF', 8)
m.group(0.1, 1)
m.tube([(1.2, 1.6, 2.5), (6.2, -4.6, 3.0), (14.0, -10.2, 3.8)], lambda t: 1.1 - 0.3 * t, lambda t, a: 'F472B6' if int(t * 14 + a) % 2 else 'FFFFFF', 10)
for k, c in enumerate(((24, -22, 6), (30, -8, 7), (26, 7, 6), (15, -25, 5))):
    m.group(0.5, 1, 'bob', c, 1.2)
    candy(m, c, PASTEL[k], 30 * k)

m = hat('cupcake')
m.group(0.05, 1)
m.lathe([(4.8, -6.6), (5.4, -7.0), (6.0, -10.0), (0, -10.0)], lambda i, th: 'F9A8D4' if int(th / TAU * 24) % 2 else 'F472B6', 48, 4)
m.lathe([(6.0, -10.0), (6.4, -10.6), (5.8, -12.0), (4.4, -13.2), (2.4, -14.6), (1.0, -16.2), (0, -16.6)], lambda i, th: mix('FFF7ED', 'FBCFE8', 0.3 + 0.3 * math.sin(th * 6 + i)), 48, 4,
        mod=lambda r, y, th: (r * (1 + 0.06 * math.sin(th * 8 + y)), y))
m.group(0.5, 0)
for k in range(28):
    a, h = random.uniform(0, TAU), random.uniform(0.1, 0.9)
    r = 6.2 - 5.2 * h
    y = -10.6 - 5.6 * h
    m.box(r * math.cos(a) - 0.15, y - 0.4, r * math.sin(a) - 0.15, 0.3, 0.8, 0.3, PASTEL[k % 5])
m.group(0.4, 1)
m.ball((0, -17.4, 0), 1.0, 'DC2626', 10, 6)
m.tube([(0, -18.2, 0), (0.6, -19.6, 0.3)], 0.08, '166534', 4)

m = pet('gummybear', (1.3, 1.8, 6))
GB = alpha('F87171', 200)
m.group(0.4, 1)
m.ball((0, 0.6, 0.2), 1.7, GB, 14, 9, (1, 1.15, 0.85))
m.ball((0, -1.8, -0.1), 1.25, GB, 12, 8)
for s in (-1, 1):
    m.ball((s * 0.95, -2.85, 0), 0.5, GB, 8, 5)
    m.ball((s * 1.5, 0.0, -0.2), 0.6, GB, 8, 5, (1, 1.3, 1))
    m.ball((s * 0.9, 2.2, -0.2), 0.65, GB, 8, 5)
m.group(0.6, 0)
m.ball((0, 0.6, 0.2), 0.8, alpha('FECACA', 120), 8, 5)
eyes(m, -1.3, -2.0, 0.45, 0.18, '7F1D1D', False)
for k in range(4):
    a = TAU * k / 4
    m.group(0.6, 1, 'spin', at((0, 0, 0)), 60)
    candy(m, (3.4 * math.cos(a), 0.4 * math.sin(a * 2), 3.4 * math.sin(a)), PASTEL[k], 45)

m = aura('sweets')
mist(m, FEET - 0.05, 3, 12, lambda i, th: alpha(['F9A8D4', 'A5F3FC', 'C4B5FD'][int((th % TAU) / TAU * 3)], 190), 18, 0.7)
for k in range(8):
    a = TAU * k / 8
    c = (11 * math.cos(a), 2 + 8 * (k % 3) - 4, 11 * math.sin(a))
    m.group(0.45, 1, 'spin', (0, 0, 0), 30)
    lolli(m, c, 1.6, ['FFFFFF', PASTEL[k % 5]], -math.degrees(a) - 90, 2.0)
for k in range(16):
    a = TAU * k / 16 + 0.2
    m.group(0.5, 1, 'spin', (0, 0, 0), -45)
    candy(m, (8.5 * math.cos(a), FEET - 4 - 22 * (k % 4) / 3, 8.5 * math.sin(a)), PASTEL[k % 5], 30 * k)

m = back('lollipop')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, 'F472B6', 0.1)
diag(m, (3.4, 13.0, Z + 1.0), (-2.6, -4.0, Z + 1.0))
m.group(0.1, 1)
m.tube([(0, 0, 0), (0, 13, 0)], 0.35, 'FFFFFF', 6)
m.group(0.4, 1)
lolli(m, (0, 18.5, 0.0), 5.5, ['F472B6', 'FFFFFF', 'A5F3FC', 'FFFFFF'])
m.group(0.3, 1)
m.push((0, 18.5, 0), rx=90)
m.torus((0, 0, 0), 5.6, 0.35, 'F9A8D4', 40, 6)
m.pop()
m.pop()

m = face('candyglasses')
for s in (-1, 1):
    m.group(0.5, 1)
    m.push((s * 2.0, -4.4, F - 0.4), rx=90)
    m.torus((0, 0, 0), 1.4, 0.32, lambda a, b, s=s: 'F472B6' if int(a * 6 / TAU) % 2 else 'FFFFFF', 24, 6)
    m.pop()
    m.group(0.7, 1)
    m.ball((s * 2.0, -4.4, F - 0.45), 1.15, alpha(('A5F3FC', 'FDE68A')[s > 0], 160), 12, 6, (1, 1, 0.25))
m.group(0.3, 1)
m.box(-0.6, -4.6, F - 0.5, 1.2, 0.4, 0.3, 'F472B6', 0.1)
temples(m, -4.4, 'F9A8D4')

m = pet('bat', (1.4, 2.4, 10))
m.group(0, 1)
m.ball((0, 0, 0), 1.3, lambda n: mix('1C1917', '3F3F46', 0.5 + 0.5 * -n[1]), 12, 8, (1, 1.1, 1))
for s in (-1, 1):
    m.shard((s * 0.6, -1.0, 0), (s * 1.0, -2.2, 0.1), 0.35, '1C1917', '52525B', 4)
    m.group(1, 0)
    m.ball((s * 0.45, -0.3, -1.15), 0.2, 'F87171', 6, 4)
    m.group(0, 0, 'sway', at((s * 1.0, 0, 0)), 40)
    tips = [(s * 3.8, -1.4, 0.2), (s * 4.6, 0.4, 0.3), (s * 3.4, 1.4, 0.2), (s * 1.8, 1.2, 0.1)]
    rows = [[lerp((s * 1.0, 0, 0), p, t) for p in tips] for t in (0.2, 0.6, 1.0)]
    m.sheet(rows, [[grad([(0, '27272A'), (1, '52525B')], t) for _ in tips] for t in (0.2, 0.6, 1.0)], 0.12, (0, 0, 1))
m.group(0.2, 0)
for s in (-1, 1):
    m.shard((s * 0.3, 0.3, -1.2), (s * 0.3, 0.75, -1.25), 0.12, 'FFFFFF', 'FFFFFF', 3)

m = hat('bow')
m.group(0.2, 1)
m.lathe([(4.75, -6.6), (4.95, -7.2), (4.75, -7.8)], 'F472B6', 40, 4)
for s in (-1, 1):
    m.ball((s * 2.2, -8.6, -2.6), 1.7, lambda n: mix('EC4899', 'FBCFE8', 0.5 + 0.5 * -n[1]), 12, 8, (1.3, 1, 0.55))
m.ball((0, -8.6, -2.8), 0.8, 'DB2777', 10, 6)

m = face('blush')
m.group(0.6, 1)
for s in (-1, 1):
    m.ball((s * 2.7, -2.8, F + 0.05), 0.85, alpha('F472B6', 130), 10, 6, (1.2, 0.7, 0.2))
    for k in range(3):
        m.group(0.6, 0)
        m.box(s * 2.7 - 0.6 + k * 0.45, -3.0, F - 0.1, 0.12, 0.45, 0.05, 'FBCFE8')
        m.group(0.6, 1)

GLIDE = {'candywing': [22, 1.1, 0.25, 0.08, 7]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
