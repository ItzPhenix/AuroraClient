"""3D-Cosmetics "Drop 10" (Launcher 0.6.58 / Boost 1.30.8): Wuesten-Set Pharao (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feather_spine, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2034)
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


GOLD = [(0, '78350F'), (0.4, 'CA8A04'), (0.75, 'FACC15'), (1, 'FEF9C3')]
LAPIS = '1E3A8A'

m = wing('scarab', (5, 22))
m.group(0.3, 1)
for (A, L, W, z) in ((30, 21, 5.0, 3.4), (-10, 19, 4.2, 3.9)):
    sp = feather_spine(1.4, 0.5, z, A, L, 8, 1.0, 6)
    m.blade(sp, lambda u, W=W: W * math.sin(min(1, u * 0.85 + 0.15) * math.pi) ** 0.6 + 0.1, 0.9, lambda u: grad(GOLD, 0.25 + 0.6 * u), ridge=1.4, edge=0.7)
m.group(0.6, 0)
for (A, L) in ((55, 24), (12, 26), (-28, 22)):
    sp = feather_spine(1.4, 1.0, 4.6, A, L, 4, 1.4, 6)
    m.blade(sp, lambda u: 3.6 * math.sin(min(1, u * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.12, lambda u: alpha(mix('5EEAD4', 'C4B5FD', u), 150), side=(0, 0, 1))
m.group(1, 0, 'pulse')
for k in range(5):
    p = add((1.4, 0.5, 3.0), (*polar(30 - k * 10, 6 + k * 3), 0))
    m.gem(p, 0.55, 1.2, ('1E3A8A', '0EA5E9', 'DC2626')[k % 3], 6, rx=90)
for c in ((24, -22, 6), (30, -6, 7), (24, 8, 6)):
    spark(m, c, 0.35, 'FDE68A', 1.0)

m = hat('pharaoh')
STRIPE = lambda i, th: hx('FACC15') if int((math.sin(th) * 3 + i) * 2) % 2 else hx(LAPIS)
m.group(0.15, 1)
m.lathe([(4.8, -6.2), (5.3, -7.6), (5.2, -9.4), (4.0, -10.6), (0, -11.0)], lambda i, th: hx('FACC15') if int(i * 2 + th * 0) % 2 == 0 and False else (hx('FACC15') if int((-math.sin(th) + 1) * 0 + i) % 2 else hx(LAPIS)), 44, 4)
for s in (-1, 1):
    rows = [[(s * (5.0 + 0.4 * t), y, z) for z in (-3.0, -1.0, 1.0)] for t, y in ((0, -7.0), (0.5, -3.5), (1, 0.0))]
    rows = [[(s * (5.0 + 0.6 * k), -7.0 + 3.6 * k, z + (0.0 if k == 0 else -0.6 * k)) for z in (-3.6, -2.0, -0.4)] for k in range(3)]
    cols = [[hx('FACC15') if k % 2 == 0 else hx(LAPIS) for _ in range(3)] for k in range(3)]
    m.sheet(rows, cols, 0.3, (s, 0, 0))
m.group(0.5, 1)
m.lathe([(4.85, -6.4), (5.35, -6.6), (4.85, -6.9)], 'FDE047', 44, 4)
m.group(0.6, 1)
m.tube(catmull([(0, -7.0, -5.3), (0, -8.4, -5.8), (0, -9.6, -5.5), (0, -10.2, -5.9)], 4), lambda t: 0.45 * (1 - 0.3 * t) + 0.12, lambda t, a: grad(GOLD, 0.4 + 0.5 * t), 8)
m.ball((0, -10.4, -6.1), 0.55, 'FACC15', 8, 5, (1.4, 0.8, 0.9))
m.group(1, 0)
m.ball((0, -9.0, -5.95), 0.25, 'DC2626', 6, 4)

m = pet('scarab', (1.0, 1.3, 4))
m.group(0.3, 1)
m.ball((0, 0, 0.4), 1.8, lambda n: grad(GOLD, 0.35 + 0.5 * -n[1]), 14, 9, (1, 0.7, 1.3))
m.ball((0, -0.2, -1.8), 0.9, lambda n: grad(GOLD, 0.3 + 0.4 * -n[1]), 10, 6, (1.2, 0.7, 0.8))
m.group(0.9, 0)
m.box(-0.05, -1.3, -0.6, 0.1, 0.1, 2.6, '78350F')
m.group(1, 0, 'pulse')
m.gem((0, -1.3, 0.6), 0.5, 1.0, LAPIS, 6, rx=90)
for s in (-1, 1):
    for k in range(3):
        m.group(0.2, 1)
        m.tube([(s * 1.2, 0.6, -0.8 + k * 1.0), (s * 2.2, 1.2, -1.0 + k * 1.1), (s * 2.6, 2.0, -1.2 + k * 1.2)], 0.14, '78350F', 4)
    m.group(0.5, 0, 'sway', at((s * 0.8, -0.8, 0.4)), 30)
    m.blade([(s * 0.8, -0.8, 0.4), (s * 2.6, -1.6, 1.6), (s * 3.6, -1.2, 2.8)], lambda t: 1.0 * math.sin(min(1, t + 0.2) * math.pi) + 0.05, 0.1, alpha('5EEAD4', 150), side=(0, 1, 0))
m.group(0.9, 1, 'spin', at((0, 0, 0)), 30)
m.push((0, 0, 0), rx=90)
m.torus((0, 0, 0), 3.2, 0.12, 'FDE68A', 30, 4)
m.pop()

m = aura('sandstorm')
mist(m, FEET - 0.05, 2, 12, lambda i, th: alpha(mix('CA8A04', 'FDE68A', 0.5 + 0.5 * math.sin(th * 7)), 200), 40, 0.6)
for k in range(60):
    t = k / 60
    a = TAU * t * 4
    R = 8 + 3 * math.sin(t * 9)
    m.group(0.5, 0, 'spin', (0, 0, 0), 140)
    m.gem((R * math.cos(a), FEET - 1 - 30 * t, R * math.sin(a)), 0.18, 0.5, ('FDE68A', 'CA8A04', 'FEF3C7')[k % 3], 4)
for y, R, sp in ((FEET - 3, 11, 30), (4, 11.5, -25)):
    ring(m, y, R, 0.22, lambda a, b: grad(GOLD, 0.5 + 0.4 * math.sin(a * 10)), 60, sp, 0.8, 0)
    for k in range(10):
        a = TAU * k / 10
        m.group(1, 0, 'spin', (0, y, 0), sp)
        m.box(R * math.cos(a) - 0.2, y - 1.4, R * math.sin(a) - 0.2, 0.4, 1.2, 0.4, LAPIS if k % 2 else 'FACC15')

m = back('ankh')
for s in (-1, 1): strap(m, s * 2.6, '78350F')
m.group(0.4, 1)
m.box(-0.7, 2.0, Z + 1.2, 1.4, 10.0, 1.2, 'FACC15', 0.3, 'FEF08A', 'CA8A04')
m.box(-3.6, 1.2, Z + 1.2, 7.2, 1.4, 1.2, 'FACC15', 0.3, 'FEF08A', 'CA8A04')
m.push((0, -1.6, Z + 1.8), rx=90)
m.torus((0, 0, 0), 2.1, 0.65, lambda a, b: grad(GOLD, 0.5 + 0.4 * math.sin(b)), 24, 8, 2.0)
m.pop()
m.group(1, 0, 'pulse')
m.gem((0, 1.9, Z + 2.5), 0.6, 1.0, LAPIS, 6, rx=90)

m = face('goldmask')
m.group(0.35, 1)
m.lathe([(0, -7.8), (2.8, -7.6), (4.3, -6.0), (4.4, -3.8), (3.6, -1.8), (2.0, -0.4), (0, 0.2)], lambda i, th: grad(GOLD, 0.3 + 0.6 * (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.2), 28, 2,
        center=(0, -3.6), mod=lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (0.42 if math.sin(th) < 0 else 0.3)) ** 2), y))
m.group(0, 0)
for s in (-1, 1):
    m.push((s * 1.7, -4.6, F - 0.85))
    m.plate([(-1.3 * s, 0), (0, -0.5), (1.4 * s, 0.1), (0.2 * s, 0.4)], -0.1, 0.2, LAPIS)
    m.pop()
    m.tube([(s * 2.8, -4.4, F - 0.7), (s * 3.8, -4.0, F - 0.3)], 0.16, LAPIS, 4)
m.group(0.4, 1)
m.tube([(0, -0.3, F - 0.4), (0, 1.8, F - 0.2)], lambda t: 0.4 - 0.15 * t, lambda t, a: hx('FACC15') if int(t * 8) % 2 else hx(LAPIS), 6)

m = pet('cactus', (0.9, 1.4, 4))
m.group(0.05, 1)
m.lathe([(0, 2.2), (1.2, 2.0), (1.3, 0), (1.1, -2.2), (0, -2.6)], lambda i, th: mix('15803D', '4ADE80', 0.5 + 0.5 * math.cos(th * 8)), 24, 2)
for s in (-1, 1):
    m.tube([(s * 1.1, 0.4, 0), (s * 2.2, 0.2, 0), (s * 2.3, -1.2, 0)], 0.5, '22C55E', 8)
m.group(0.2, 0)
for k in range(10):
    a, y = random.uniform(0, TAU), random.uniform(-2, 1.8)
    m.shard((1.25 * math.cos(a), y, 1.25 * math.sin(a)), (1.7 * math.cos(a), y - 0.2, 1.7 * math.sin(a)), 0.06, 'FEF9C3', 'FFFFFF', 3)
m.group(0.4, 1)
m.ball((0, -2.8, 0), 0.6, 'F472B6', 8, 5, (1, 0.6, 1))
eyes(m, -1.3, -0.4, 0.45, 0.17, '052E16', False)
m.group(0.05, 1)
m.lathe([(1.4, 2.0), (1.6, 3.6), (0, 3.6)], 'C2410C', 16, 2)

m = hat('pizza')
m.push((0, -8.4, 0), rx=-8)
m.group(0.05, 0)
tri = [(0, -6.2), (5.6, 6.0), (-5.6, 6.0)]
m.push((0, 0, 0), rx=90)
m.plate(tri, -0.4, 0.8, 'FACC15', center=(0, 2.0), bev=0.05, edge=hx('D97706'))
m.pop()
m.group(0.05, 1)
m.tube([(-5.8, -0.2, 6.0), (0, -0.4, 6.4), (5.8, -0.2, 6.0)], 0.75, lambda t, a: mix('B45309', 'F59E0B', 0.5 + 0.5 * math.sin(a)), 8)
for c in ((0, -0.5, 0.0), (-2.0, -0.5, 3.4), (2.2, -0.5, 3.0), (0.4, -0.5, -3.0)):
    m.lathe([(0, 0), (1.1, 0), (1.1, -0.25), (0, -0.3)], 'B91C1C', 14, 2, center=(c[0], c[2]), mod=lambda r, y, th, cy=c[1]: (r, y + cy))
m.pop()

m = back('skateboard')
for s in (-1, 1): strap(m, s * 2.6, '111827')
m.push((0, 5.0, Z + 1.2), rz=15)
m.group(0.1, 1)
m.box(-2.2, -9.5, 0, 4.4, 19.0, 0.6, '7C3AED', 0.3, 'A855F7', '5B21B6')
for y in (-6.5, 6.5):
    m.group(0.05, 1)
    m.box(-1.6, y - 0.5, 0.6, 3.2, 1.0, 0.6, 'D4D4D8', 0.1)
    for s in (-1, 1):
        m.push((s * 2.0, y, 1.6), rz=90)
        m.lathe([(0, -0.5), (0.8, -0.5), (0.8, 0.5), (0, 0.5)], 'FACC15', 12, 2)
        m.pop()
m.group(0.4, 0)
m.box(-1.2, -2.0, -0.05, 2.4, 4.0, 0.06, 'F472B6')
m.pop()

GLIDE = {'scarab': [12, 3.2, 0.1, 0.03, 10]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
