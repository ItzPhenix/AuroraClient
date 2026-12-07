"""3D-Cosmetics "Drop 5" (Launcher 0.6.53 / Boost 1.30.3): Drachen-Set Drachenfuerst (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import bat, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2029)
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


FIRE = [(0, '7F1D1D'), (0.35, 'DC2626'), (0.65, 'F97316'), (0.9, 'FDE047'), (1, 'FFFBEB')]
GOLD = lambda t, a: mix('92400E', 'FDE68A', 0.5 + 0.5 * math.sin(a))


def flame(m, base, h, w, glow=1):
    m.group(glow, 1, 'flame', base, 0.12)
    m.blade([base, add(base, (0, -h * 0.5, 0)), add(base, (0.3, -h, 0.2))], lambda u: w * (1 - u) ** 0.8 + 0.04, 0.5,
            lambda u: alpha(grad(FIRE, 0.3 + 0.7 * u), int(240 - 90 * u)), side=(1, 0, 0.3))


m = wing('dragonlord', (6, 16))
armp, cv = bat(m, ('120406', '3F0A0A'), [(0, '1C0505'), (0.45, '450A0A'), (0.8, '7F1D1D'), (1, 'B91C1C')], '1C0505', [(0, 'FFFBEB'), (0.4, 'FDE047'), (1, 'EA580C')], 1.12, 'FDE68A')
for c in cv:
    flame(m, c[-1], 4.5, 1.1)
m.group(0, 0)
for i in range(7):
    p = armp[2 + i * 3]
    m.blade([p, add(p, (-0.4, -1.8, -0.6)), add(p, (0.2, -3.4 - 0.3 * i, -1.0))], lambda t: 1.2 * (1 - t) + 0.02, lambda t: 0.9 * (1 - t) + 0.02, lambda t: grad([(0, '1C0505'), (1, 'FDE68A')], t))
m.group(1, 0, 'pulse')
m.gem((12.0, -11.5, 1.9), 1.1, 3.0, 'F97316', 6)
for c in ((25, -25, 6), (32, -9, 6.5), (28, 6, 6)):
    spark(m, c, 0.38, 'FDBA74', 1.6)

m = hat('dragonhorns')
for s in (-1, 1):
    c = catmull([(s * 2.4, -7.6, 0.6), (s * 3.6, -10.4, 2.0), (s * 4.4, -13.4, 3.8), (s * 3.8, -16.0, 6.2), (s * 2.4, -17.0, 8.2)], 6)
    m.group(0, 1)
    m.tube(c, lambda t: 1.4 * (1 - t) ** 0.8 + 0.06, lambda t, a: shade(grad([(0, '1C0505'), (0.5, '3F0A0A'), (1, '78350F')], t), 0.85 + 0.25 * math.cos(t * 50)), 10, False)
    for t in (0.15, 0.35):
        p = c[round(t * (len(c) - 1))]
        m.group(0.4, 1)
        m.push(p, rx=70, rz=s * 20)
        m.torus((0, 0, 0), 1.25 - t, 0.22, lambda a, b: mix('B45309', 'FDE68A', 0.5 + 0.5 * math.sin(b)), 14, 5)
        m.pop()
    m.group(1, 0, 'pulse')
    m.blade(c[-6:], lambda t: 0.5 * (1 - t) + 0.02, lambda t: 0.5 * (1 - t) + 0.02, lambda t: grad(FIRE, 0.4 + 0.6 * t))
for x in (-1.2, 0, 1.2):
    flame(m, (x, -8.2, -1.0 + abs(x) * 0.4), 3.0 + (1.2 if x == 0 else 0), 1.1)

m = pet('wyvern', (1.2, 1.4, 6))
SC = [(0, '1C0505'), (0.5, '7F1D1D'), (1, 'DC2626')]
body = catmull([(0, 0.6, 2.6), (0, 0.0, 0.8), (0, -0.4, -1.0), (0, -1.6, -2.4), (0, -2.6, -2.9)], 3)
m.group(0, 1)
m.tube(body, lambda t: 1.3 * math.sin(0.25 + 0.75 * t * math.pi) ** 0.6 + 0.35, lambda t, a: grad(SC, 0.35 + 0.5 * math.cos(a) ** 2 - 0.1 * t), 10)
m.ball((0, -2.9, -3.5), 1.35, lambda n: grad(SC, 0.55 - 0.4 * n[1]), 12, 8, (1, 0.9, 1.25))
m.group(0, 0)
for s in (-1, 1):
    m.shard((s * 0.6, -3.9, -3.2), (s * 1.1, -5.8, -2.0), 0.3, 'FDE68A', 'FFFBEB', 5)
    m.group(1, 0)
    m.ball((s * 0.72, -3.2, -4.4), 0.26, 'FDE047', 6, 4, (1, 1, 0.5))
    m.group(0, 0, 'sway', at((s * 0.9, -1.0, -0.6)), 26)
    root = (s * 0.9, -1.0, -0.6)
    tips = [(s * 5.2, -4.8, 0.2), (s * 6.4, -2.0, 0.8), (s * 5.2, 0.4, 1.2), (s * 2.8, 0.6, 0.8)]
    rows = [[lerp(root, p, t) for p in tips] for t in (0.15, 0.6, 1.0)]
    m.sheet(rows, [[alpha(grad([(0, '450A0A'), (1, 'F97316')], t), 230) for _ in tips] for t in (0.15, 0.6, 1.0)], 0.12, (0, 0, 1))
    m.tube([root, tips[0]], lambda t: 0.3 - 0.2 * t, '1C0505', 6)
m.group(0, 1, 'sway', at((0, 0.9, 2.6)), 14)
tail = catmull([(0, 0.6, 2.6), (0, 1.6, 4.2), (0.8, 1.3, 5.8), (1.6, 0.2, 6.4), (1.2, -0.7, 6.2)], 3)
m.tube(tail, lambda t: 0.75 * (1 - t) + 0.08, lambda t, a: grad(SC, 0.4 + 0.3 * math.cos(a)), 8)
m.group(1, 1, 'flame', at((0, -2.6, -4.6)), 0.18)
m.blade([(0, -2.6, -4.6), (0, -2.4, -6.0), (0.2, -2.0, -7.6)], lambda u: 0.8 * u + 0.2, 0.6, lambda u: alpha(grad(FIRE, 0.95 - 0.6 * u), int(230 - 120 * u)), side=(1, 0, 0))

m = aura('hellfire')
mist(m, FEET - 0.05, 4, 12, lambda i, th: alpha(grad(FIRE, 0.2 + 0.5 * (0.5 + 0.5 * math.sin(th * 5))), 210), 24, 1)
for k in range(20):
    a = TAU * k / 20
    flame(m, (10 * math.cos(a), FEET, 10 * math.sin(a)), 4 + 3 * (k % 3), 1.6)
for k in range(24):
    a = random.uniform(0, TAU)
    R = random.uniform(5, 10)
    m.group(1, 0, 'bob', (k * 2.1, 0, k), 2.6)
    m.gem((R * math.cos(a), random.uniform(-6, FEET - 4), R * math.sin(a)), 0.25, 0.8, ('FDE047', 'F97316', 'FFFBEB')[k % 3], 4)
ring(m, FEET - 0.3, 12, 0.22, lambda a, b: mix('DC2626', 'FDE047', 0.5 + 0.5 * math.sin(a * 10)), 60, 25, 1, 0)

m = back('dragonblade')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '3F0A0A', 0.1)
diag(m, (-3.8, -5.0, Z + 1.2), (3.6, 14.5, Z + 1.2))
m.group(0, 1)
m.tube([(0, 0, 0), (0, 4.5, 0)], 0.5, lambda t, a: '1C0505' if int(t * 12) % 2 else '7F1D1D', 6)
m.group(0.4, 1)
m.ball((0, -0.4, 0), 0.75, 'F97316', 8, 5)
m.group(0.2, 0)
m.box(-2.6, 4.4, -0.6, 5.2, 0.9, 1.2, 'B45309', 0.3, 'FDE68A', '92400E')
for s in (-1, 1):
    m.shard((s * 2.4, 4.8, 0), (s * 3.6, 3.0, 0), 0.4, '92400E', 'FDE68A', 4)
m.group(0.15, 0)
edge = [(0, 5.3, 0), (1.3, 8, 0), (0.9, 11, 0), (1.5, 14, 0), (0.8, 17, 0), (1.1, 19.5, 0), (0, 22.5, 0)]
for p, q in zip(edge, edge[1:]):
    for s in (-1, 1):
        m.quad([(0, p[1], -0.25 * s), (s * p[0], p[1], 0), (s * q[0], q[1], 0), (0, q[1], -0.25 * s)], [hx('1F2937'), hx('9CA3AF'), hx('9CA3AF'), hx('1F2937')], (s, 0, -0.5 * s))
        m.quad([(0, p[1], 0.25 * s), (s * p[0], p[1], 0), (s * q[0], q[1], 0), (0, q[1], 0.25 * s)], [hx('1F2937'), hx('9CA3AF'), hx('9CA3AF'), hx('1F2937')], (s, 0, 0.5 * s))
m.group(1, 0, 'pulse')
m.tube([(0, 6, -0.3), (0, 14, -0.3), (0, 20, -0.3)], lambda t: 0.25 * (1 - t) + 0.05, lambda t, a: grad(FIRE, 0.9 - 0.5 * t), 4, False)
m.tube([(0, 6, 0.3), (0, 14, 0.3), (0, 20, 0.3)], lambda t: 0.25 * (1 - t) + 0.05, lambda t, a: grad(FIRE, 0.9 - 0.5 * t), 4, False)
m.pop()

m = face('dragonmask')
m.group(0, 1)
m.lathe([(0, -7.6), (2.8, -7.4), (4.3, -6.0), (4.4, -4.0), (3.6, -3.2), (0, -3.0)], lambda i, th: shade(mix('1C0505', '7F1D1D', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.3), 0.85 + 0.25 * math.cos(th * 30)), 28, 2,
        center=(0, -3.6), mod=lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (0.42 if math.sin(th) < 0 else 0.3)) ** 2), y))
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.push((s * 1.8, -4.6, F - 0.75))
    m.plate([(-1.3 * s, 0.2), (1.2 * s, -0.6), (1.3 * s, 0.2)], -0.1, 0.2, 'F97316')
    m.pop()
    m.group(0, 1)
    m.tube(catmull([(s * 2.8, -6.8, F - 0.2), (s * 3.6, -8.6, F + 0.4), (s * 3.4, -10.0, F + 1.4)], 3), lambda t: 0.6 * (1 - t) + 0.05, lambda t, a: mix('1C0505', 'FDE68A', t), 8)
m.group(0.4, 0)
temples(m, -4.6, 'B45309')

m = hat('pumpkin')
m.group(0, 1)
m.lathe([(0, 0.4), (4.4, 0.2), (5.6, -2.0), (5.9, -4.6), (5.4, -7.6), (3.8, -9.2), (0, -9.4)], lambda i, th: shade(mix('C2410C', 'FB923C', light(th)), 0.8 + 0.25 * abs(math.cos(th * 5))), 40, 4)
m.lathe([(0, -9.3), (0.5, -9.4), (0.6, -11.4), (0, -11.6)], '3F6212', 10, 2)
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.push((s * 2.0, -5.6, -5.95))
    m.plate([(0, -1.0), (1.0, 0.7), (-1.0, 0.7)], -0.1, 0.2, 'FDE047')
    m.pop()
m.push((0, -2.6, -5.9))
m.plate([(-2.8, -0.4), (-1.6, 0.2), (-0.8, -0.3), (0, 0.3), (0.8, -0.3), (1.6, 0.2), (2.8, -0.4), (1.8, 0.9), (0, 1.2), (-1.8, 0.9)], -0.1, 0.2, 'FDE047', center=(0, 0.4))
m.pop()

m = pet('cat', (1.0, 1.2, 4))
K = lambda n: mix('0B0B12', '27273A', 0.5 + 0.5 * -n[1])
m.group(0, 1)
m.ball((0, 0.6, 0.8), 1.4, K, 12, 8, (0.9, 0.85, 1.5))
m.ball((0, -1.0, -1.3), 1.2, K, 12, 8)
for s in (-1, 1):
    m.shard((s * 0.6, -1.9, -1.2), (s * 0.95, -3.1, -1.1), 0.45, '0B0B12', '3F3F55', 4)
    m.group(1, 0)
    m.ball((s * 0.5, -1.2, -2.35), 0.24, '4ADE80', 6, 4, (1, 1.3, 0.5))
m.group(0.3, 0)
m.ball((0, -0.75, -2.45), 0.12, 'F9A8D4', 4, 3)
m.group(0, 1, 'sway', at((0, 0.6, 2.6)), 20)
m.tube(catmull([(0, 0.6, 2.4), (0, -0.6, 3.6), (0.6, -2.4, 3.8), (1.2, -3.2, 3.2)], 4), 0.28, K and '15151F', 6)

m = back('umbrella')
for s in (-1, 1): strap(m, s * 2.6, '374151')
m.group(0, 1)
m.tube([(3.4, 6.5, Z + 1.0), (3.4, -4, Z + 1.0), (3.0, -10.8, Z + 0.4)], 0.22, '1F2937', 5)
m.tube(catmull([(3.4, 6.5, Z + 1.0), (3.4, 7.6, Z + 1.0), (2.6, 8.2, Z + 1.0), (2.0, 7.4, Z + 1.0)], 3), 0.25, '7C2D12', 5, False)
m.push((3.0, -10.6, Z + 0.4), rx=-8, rz=-10)
m.group(0.05, 1)
m.lathe([(0, -1.4), (3.0, -0.9), (5.6, 0.4), (7.4, 2.0), (7.2, 2.3)], lambda i, th: hx('2563EB') if int(th / TAU * 8) % 2 else hx('F8FAFC'), 8, 2, cap1=False)
m.pop()

GLIDE = {'dragonlord': [32, 0.85, 0.3, 0.07, 6]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
