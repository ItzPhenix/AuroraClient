"""3D-Cosmetics "Drop 8" (Launcher 0.6.56 / Boost 1.30.6): Wald-Set Waldgeist (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feathered, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2032)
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


LEAF = [(0, '14532D'), (0.4, '16A34A'), (0.75, '4ADE80'), (1, 'D9F99D')]


def leaf(m, p, d, L, col_t=0.5, side=(0, 0, 1)):
    m.blade([p, add(p, mul(d, L * 0.5)), add(p, mul(d, L))], lambda t: 0.45 * L * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.8 + 0.04, 0.12,
            lambda t: grad(LEAF, col_t * 0.6 + 0.4 * t), side=side)


def firefly(m, c, sp=1.6):
    m.group(1, 0, 'bob', c, sp)
    m.ball(c, 0.3, 'FEF08A', 6, 4)
    m.group(0.9, 1, 'bob', c, sp)
    m.ball(c, 0.7, alpha('FDE047', 70), 6, 4)


m = wing('leafwing', (7, 17))
arm = feathered(m, [(0, '14532D'), (0.4, '15803D'), (0.75, '4ADE80'), (1, 'BEF264')], [(0, '166534'), (0.6, '22C55E'), (1, 'D9F99D')],
                [(0, '3F6212'), (0.6, '65A30D'), (1, 'BEF264')], 1.04, True, (0.2, 0.2, 0.2), False, (3.6, 3.1, 2.5))
m.group(0, 1)
m.tube(arm, lambda t: 1.0 - 0.5 * t, lambda t, a: mix('3F2A14', '78350F', 0.5 + 0.5 * math.sin(a)), 8)
for k in range(8):
    p = arm[min(len(arm) - 1, 2 + k * 4)]
    m.group(0.4, 1)
    m.ball(add(p, (0, -0.4, -0.8)), 0.55, ('F472B6', 'FDE047', 'FFFFFF')[k % 3], 6, 4)
for c in ((24, -22, 6), (30, -8, 7), (26, 7, 6), (15, -25, 5), (20, 12, 5.5)):
    firefly(m, c)

m = hat('leafcrown')
m.group(0, 1)
R = [p for p, _ in around(36, 5.0, -7.6, 5)]
m.tube(R + [R[0]], 0.45, lambda t, a: mix('3F2A14', '78350F', 0.5 + 0.5 * math.sin(a)), 6, False)
for k, (p, th) in enumerate(around(22, 5.2, -7.6, 5)):
    n = (math.cos(th), 0, math.sin(th))
    m.group(0.15, 0)
    leaf(m, p, norm(add(mul(n, 0.4), (0, -1, 0))), 3.4 if k % 2 == 0 else 2.4, (k % 3) / 2, side=n)
for k, (p, th) in enumerate(around(4, 5.4, -8.0, 5, 0.3)):
    m.group(0.3, 1)
    m.lathe([(0, -0.6), (1.0, -0.4), (1.1, 0), (0, 0.1)], lambda i, t2: 'DC2626', 12, 2, center=(p[0], p[2]), mod=lambda r, y, t2, py=p[1]: (r, y + py - 1.0))
    m.lathe([(0.3, 0), (0.3, 1.0)], 'F5F5F4', 8, 2, center=(p[0], p[2]), mod=lambda r, y, t2, py=p[1]: (r, y + py - 1.0))
m.group(1, 0, 'pulse')
m.ball((0, -9.0, -5.3), 0.7, 'F9A8D4', 8, 5)

m = pet('firefly', (1.1, 1.1, 0))
m.group(0.9, 1, 'pulse')
m.ball((0, 0, 0), 1.0, 'FEF9C3', 10, 6)
m.group(0.8, 1)
m.ball((0, 0, 0), 2.0, alpha('FDE047', 70), 12, 8)
for k in range(6):
    a = TAU * k / 6
    m.group(0.2, 0, 'spin', at((0, 0, 0)), 20)
    leaf(m, (0.5 * math.cos(a), -1.6, 0.5 * math.sin(a)), norm((math.cos(a) * 0.8, 1, math.sin(a) * 0.8)), 3.4, 0.4, side=(math.cos(a + 1.57), 0, math.sin(a + 1.57)))
for k in range(7):
    a = TAU * k / 7
    m.group(1, 0, 'spin', at((0, 0, 0)), 60 + 15 * (k % 3))
    m.ball((3.0 * math.cos(a), 0.6 * math.sin(a * 2), 3.0 * math.sin(a)), 0.28, 'FDE047', 6, 4)

m = aura('grove')
mist(m, FEET - 0.05, 4, 12, lambda i, th: alpha(grad(LEAF, 0.3 + 0.5 * (0.5 + 0.5 * math.sin(th * 7))), 180), 10, 0.6)
for k in range(30):
    a = TAU * k / 30
    b = (10.5 * math.cos(a), FEET, 10.5 * math.sin(a))
    m.group(0.1, 0, 'sway', b, 8)
    m.blade([b, add(b, (0, -1.5, 0)), add(b, (0.3 * math.sin(k), -3.0 - (k % 3), 0.3 * math.cos(k)))], lambda t: 0.5 * (1 - t) + 0.05, 0.1, lambda t: grad(LEAF, 0.2 + 0.7 * t), side=(math.cos(a), 0, math.sin(a)))
for k in range(20):
    t = k / 20
    a = TAU * t * 2
    R = 9.5
    m.group(0.2, 0, 'spin', (0, 0, 0), 22)
    leaf(m, (R * math.cos(a), FEET - 3 - 24 * t, R * math.sin(a)), norm((math.cos(a + 1.4), -0.3, math.sin(a + 1.4))), 2.4, (k % 3) / 2, side=(0, -1, 0.3))
for k in range(12):
    firefly(m, (random.uniform(-11, 11), random.uniform(-6, FEET - 3), random.uniform(-11, 11)), 1.2 + 0.2 * (k % 3))

m = back('vinebow')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '3F2A14', 0.1)
BOW = catmull([(-4.5, -3, Z + 1.2), (-1.5, 2, Z + 2.0), (0, 6, Z + 2.2), (1.5, 10, Z + 2.0), (4.5, 15, Z + 1.2)], 6)
m.group(0, 1)
m.tube(BOW, lambda t: 0.55 * (1 - 0.4 * abs(2 * t - 1)), lambda t, a: mix('3F2A14', '92400E', 0.5 + 0.5 * math.sin(a + t * 20)), 7)
m.group(0.3, 0)
m.tube([BOW[0], BOW[-1]], 0.07, 'F5F5F4', 3, False)
for k in range(9):
    p = BOW[2 + k * 2]
    m.group(0.15, 0)
    leaf(m, p, norm((random.uniform(-1, 1), random.uniform(-1, 0.3), 0.6)), 2.2, (k % 3) / 2)
m.group(1, 0, 'pulse')
m.ball(BOW[len(BOW) // 2], 0.6, 'BEF264', 8, 5)

m = face('leafmask')
for k in range(11):
    a = math.radians(180 + k * 18)
    c = (math.cos(a) * 2.6, -4.6 + math.sin(a) * 1.6, F - 0.6)
    m.group(0.15, 0)
    leaf(m, c, norm((math.cos(a), math.sin(a) * 0.8, -0.2)), 2.0, (k % 3) / 2)
m.group(0, 0)
for s in (-1, 1):
    m.ball((s * 1.7, -4.6, F - 0.75), 0.65, '052E16', 8, 5, (1.3, 0.8, 0.3))
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.ball((s * 1.7, -4.55, F - 0.95), 0.22, 'BEF264', 6, 4)
m.group(0.3, 0)
temples(m, -4.6, '3F6212')

m = pet('frog', (0.9, 1.9, 6))
GR = lambda n: mix('15803D', '4ADE80', 0.5 + 0.5 * -n[1])
m.group(0.05, 1)
m.ball((0, 0, 0), 1.8, GR, 14, 9, (1.1, 0.75, 1.1))
for s in (-1, 1):
    m.ball((s * 0.9, -1.3, -0.9), 0.75, GR, 10, 6)
    m.ball((s * 0.9, -1.45, -1.45), 0.5, 'FFFFFF', 8, 5)
    m.ball((s * 0.9, -1.5, -1.85), 0.25, '111827', 6, 4)
    m.ball((s * 1.6, 0.9, 0.6), 0.8, GR, 8, 5, (1.2, 0.5, 1.4))
m.group(0, 0)
m.tube(catmull([(-1.0, 0.0, -1.55), (0, 0.3, -1.75), (1.0, 0.0, -1.55)], 4), 0.1, '14532D', 4)
m.group(0.3, 1)
for s in (-1, 1):
    m.ball((s * 1.3, -0.1, -1.35), 0.28, 'F9A8D4', 5, 3, (1, 0.6, 0.4))

m = hat('flowerpot')
m.group(0, 1)
m.lathe([(4.7, -7.0), (5.6, -7.4), (6.0, -11.0), (6.3, -11.2), (6.3, -11.9), (5.6, -12.0), (0, -11.6)], lambda i, th: mix('9A3412', 'EA580C', light(th)), 32, 4)
m.lathe([(0, -11.7), (5.4, -11.7), (5.4, -11.9), (0, -11.9)], '3F2A14', 24, 4)
m.group(0.05, 0)
m.tube([(0, -11.8, 0), (0.4, -15, 0), (0, -18.5, 0)], 0.3, '15803D', 6)
for s in (-1, 1):
    leaf(m, (0, -14.2, 0), norm((s, -0.4, 0)), 2.6, 0.5)
m.push((0, -19.5, -0.4), rx=-20)
m.group(0.35, 0)
for k in range(14):
    a = TAU * k / 14
    m.blade([(math.cos(a) * 1.2, math.sin(a) * 1.2, 0), (math.cos(a) * 2.2, math.sin(a) * 2.2, 0), (math.cos(a) * 3.0, math.sin(a) * 3.0, 0)],
            lambda t: 0.6 * math.sin(min(1, t + 0.2) * math.pi) + 0.05, 0.1, 'FACC15', side=(0, 0, 1))
m.group(0.1, 1)
m.ball((0, 0, -0.1), 1.3, '78350F', 10, 6, (1, 1, 0.4))
m.pop()

m = back('lantern')
for s in (-1, 1): strap(m, s * 2.6, '3F2A14')
m.group(0, 1)
m.tube([(-3.2, 10, Z + 1.0), (-2.0, 0, Z + 1.2), (0.5, -9, Z + 1.4), (2.8, -10.5, Z + 1.6)], 0.28, '57534E', 6)
LC = (2.8, -7.6, Z + 1.8)
m.tube([(2.8, -10.5, Z + 1.6), (2.8, -9.4, Z + 1.8)], 0.06, '1C1917', 3)
m.group(0.2, 1)
m.lathe([(0, -1.9), (1.1, -1.6), (1.2, -1.4), (0, -1.3)], '1C1917', 12, 4, center=(LC[0], LC[2]), mod=lambda r, y, th: (r, y + LC[1]))
m.lathe([(0, 1.3), (1.2, 1.4), (1.2, 1.6), (0, 1.7)], '1C1917', 12, 4, center=(LC[0], LC[2]), mod=lambda r, y, th: (r, y + LC[1]))
m.group(0.9, 1, 'pulse')
m.lathe([(0.95, -1.3), (1.05, 0), (0.95, 1.3)], alpha('FDBA74', 160), 12, 4, center=(LC[0], LC[2]), mod=lambda r, y, th: (r, y + LC[1]), cap0=False, cap1=False)
m.group(1, 1, 'flame', LC, 0.2)
m.ball(LC, 0.45, 'FEF08A', 8, 5, (1, 1.5, 1))

GLIDE = {'leafwing': [26, 0.75, 0.35, 0.08, 6]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
