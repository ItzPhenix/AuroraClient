"""3D-Cosmetics "Drop 4" (Launcher 0.6.52 / Boost 1.30.2): Weltraum-Set Sternenwanderer (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feathered, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2028)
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


def star4(m, c, r, col):
    """Vierzackiger Funkelstern (zwei gekreuzte Klingen)."""
    for d in ((1, 0, 0), (0, 1, 0)):
        m.blade([sub(c, mul(d, r)), c, add(c, mul(d, r))], lambda t: 0.35 * r * (1 - abs(2 * t - 1)) + 0.03, 0.12, col, side=(0, 0, 1))


NEB = [(0, '1E1B4B'), (0.35, '4C1D95'), (0.65, '7C3AED'), (0.85, 'EC4899'), (1, 'FDE68A')]

m = wing('starwing', (6, 15))
arm = feathered(m, [(0, '0B0A2A'), (0.35, '3B1A78'), (0.65, '7C3AED'), (0.85, 'EC4899'), (1, 'FDE68A')], [(0, '1E1B4B'), (0.6, '6D28D9'), (1, 'F0ABFC')],
                [(0, '312E81'), (0.6, '8B5CF6'), (1, 'C4B5FD')], 1.06, False, (0.55, 0.5, 0.45), False, (3.5, 3.0, 2.4))
m.group(0.6, 1)
m.tube(arm, lambda t: 1.0 - 0.5 * t, lambda t, a: mix('1E1B4B', 'A78BFA', 0.5 + 0.5 * math.sin(a)), 8)
for k in range(22):
    c = (random.uniform(6, 30), random.uniform(-26, 14), random.uniform(4.5, 7.2))
    m.group(1, 0, 'pulse')
    star4(m, c, random.uniform(0.5, 1.1), ('FFFFFF', 'FDE68A', 'A5F3FC')[k % 3])
m.group(1, 0, 'spin', (25, -12, 6.5), 30)
m.torus((25, -12, 6.5), 2.2, 0.15, 'FDE68A', 24, 4)
m.ball((25, -12, 6.5), 1.1, lambda n: mix('F472B6', 'FDE68A', 0.5 + 0.5 * n[1]), 10, 6)

m = hat('saturn')
PC = (0, -12.5, 0)
m.group(0.25, 1, 'bob', PC, 0.5)
m.ball(PC, 2.8, lambda n: mix('F59E0B', 'FDE68A', 0.5 + 0.5 * math.sin(n[1] * 9)), 18, 12)
m.group(0.5, 1, 'spin', PC, 40)
m.push(PC, rx=18, rz=-12)
m.torus((0, 0, 0), 5.0, 0.35, lambda a, b: mix('C4B5FD', 'F0ABFC', 0.5 + 0.5 * math.sin(a * 5)), 40, 5)
m.torus((0, 0, 0), 6.0, 0.18, alpha('A78BFA', 200), 40, 4)
m.pop()
m.group(1, 0, 'spin', PC, -70)
m.ball((7.0, -12.5, 0), 0.6, 'E0E7FF', 8, 5)
for c in ((3.2, -16.6, -2.4), (-3.6, -15.4, 1.6), (0.6, -17.8, 3.0), (-4.4, -10.4, -2.8)):
    m.group(1, 0, 'pulse')
    star4(m, c, 0.7, 'FFFFFF')

m = pet('planet', (1.0, 0.9, 0))
m.group(0.2, 1, 'roll', at((0, 0, 0)), 20)
m.ball((0, 0, 0), 1.9, lambda n: '22C55E' if math.sin(n[0] * 6) * math.cos(n[2] * 5 + n[1] * 3) > 0.25 else mix('2563EB', '60A5FA', 0.5 + 0.5 * n[1]), 18, 12)
m.group(0.8, 1)
m.ball((0, 0, 0), 2.3, alpha('93C5FD', 60), 14, 8)
m.group(0.6, 1, 'spin', at((0, 0, 0)), 50)
m.push((0, 0, 0), rx=24, rz=10)
m.torus((0, 0, 0), 3.4, 0.25, lambda a, b: alpha(mix('FDE68A', 'F472B6', 0.5 + 0.5 * math.sin(a * 6)), 220), 36, 4)
m.pop()
m.group(0.3, 1, 'spin', at((0, 0, 0)), -90)
m.ball((4.4, -0.6, 0), 0.6, lambda n: mix('9CA3AF', 'F3F4F6', 0.5 + 0.5 * n[1]), 10, 6)
sparks(m, 5, 4.0, 0.4, ['FFFFFF', 'FDE68A', 'C4B5FD'], 30, 0.25)

m = aura('nebula')
mist(m, FEET - 0.05, 2, 12, lambda i, th: alpha(grad(NEB, 0.3 + 0.6 * (0.5 + 0.5 * math.sin(th * 3))), 210), 16, 0.9)
for k in range(3):
    ring(m, FEET - 6 - k * 9, 10.5 + k, 0.14, lambda a, b, k=k: mix(('7C3AED', 'EC4899', '22D3EE')[k], 'FFFFFF', 0.5 + 0.5 * math.sin(a * 9)), 48, (40, -55, 70)[k], 1, 0, ((8, 4), (-6, 8), (10, -6))[k])
for k in range(26):
    a = random.uniform(0, TAU)
    R = random.uniform(7.5, 12)
    m.group(1, 0, 'spin', (0, 0, 0), random.choice((18, -24, 30)))
    star4(m, (R * math.cos(a), random.uniform(-10, FEET - 2), R * math.sin(a)), random.uniform(0.6, 1.2), ('FFFFFF', 'FDE68A', 'F0ABFC', 'A5F3FC')[k % 4])

m = back('comet')
for s in (-1, 1): strap(m, s * 2.6, '1E1B4B')
CC = (2.0, 1.5, Z + 3.0)
m.group(1, 1, 'pulse')
m.ball(CC, 1.6, lambda n: mix('FFFFFF', 'A5F3FC', 0.5 + 0.5 * n[1]), 14, 9)
m.group(0.9, 1)
m.ball(CC, 2.4, alpha('67E8F9', 70), 14, 8)
for k in range(5):
    off = ((k - 2) * 0.9, 0, (k % 2) * 0.6)
    m.group(0.9, 1, 'flame', CC, 0.1)
    pts = [add(CC, add(mul(off, t), (-6.5 * t, 13 * t, 1.5 * t))) for t in (0, 0.25, 0.5, 0.75, 1.0)]
    m.tube(pts, lambda t: 1.3 * (1 - t) + 0.1, lambda t, a: alpha(mix('A5F3FC', '7C3AED', t), int(230 - 190 * t)), 7)
sparks(m, 0, 0, 0, ['FFFFFF'], 0)
for k in range(8):
    m.group(1, 0, 'bob', (k * 1.6, 0, k), 1.4)
    star4(m, add(CC, (-random.uniform(1, 7), random.uniform(2, 14), random.uniform(0.5, 2.5))), 0.5, 'FFFFFF')

m = face('starvisor')
m.group(0.2, 1)
m.lathe([(0, -6.4), (3.0, -6.3), (4.5, -5.4), (4.6, -3.6), (3.4, -2.8), (0, -2.7)], lambda i, th: alpha(grad(NEB, 0.2 + 0.6 * (0.5 + 0.5 * math.cos(th + 1.57))), 235), 28, 2,
        center=(0, -3.6), mod=lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (0.42 if math.sin(th) < 0 else 0.3)) ** 2), y))
CON = [(-2.6, -5.2), (-1.4, -4.2), (-0.2, -4.9), (1.2, -3.9), (2.6, -4.6)]
m.group(1, 0, 'pulse')
for p, q in zip(CON, CON[1:]):
    m.tube([(p[0], p[1], F - 0.95), (q[0], q[1], F - 0.95)], 0.07, 'E0E7FF', 4)
for p in CON:
    star4(m, (p[0], p[1], F - 1.0), 0.45, 'FFFFFF')
m.group(0.3, 0)
temples(m, -4.6, 'A78BFA')

m = hat('froghat')
GR = lambda n: mix('15803D', '4ADE80', 0.5 + 0.5 * -n[1])
m.group(0, 1)
m.lathe([(4.8, -7.0), (5.2, -8.2), (4.9, -9.8), (3.4, -11.0), (0, -11.4)], lambda i, th: mix('16A34A', '4ADE80', light(th)), 40, 4)
for s in (-1, 1):
    m.group(0, 1)
    m.ball((s * 2.6, -11.2, -2.2), 1.7, GR, 12, 8)
    m.ball((s * 2.6, -11.5, -3.6), 1.05, 'FFFFFF', 10, 6, (1, 1, 0.6))
    m.ball((s * 2.6, -11.5, -4.2), 0.55, '111827', 8, 5, (1, 1, 0.5))
    m.group(0.3, 1)
    m.ball((s * 3.4, -9.4, -4.4), 0.7, 'F9A8D4', 8, 5, (1, 0.6, 0.4))
m.group(0, 0)
m.tube(catmull([(-2.2, -9.0, -5.0), (0, -8.4, -5.3), (2.2, -9.0, -5.0)], 4), 0.18, '14532D', 5)

m = pet('duck', (1.2, 1.8, 6))
Y_ = lambda n: mix('FACC15', 'FEF08A', 0.5 + 0.5 * -n[1])
m.group(0.1, 1)
m.ball((0, 0.3, 0.4), 1.9, Y_, 16, 10, (1, 0.8, 1.3))
m.ball((0, -1.8, -1.0), 1.25, Y_, 14, 9)
m.ball((0, -0.6, 2.4), 0.8, Y_, 8, 5, (0.8, 1.2, 0.7))
eyes(m, -2.0, -2.1, 0.55, 0.25, '111827')
m.group(0.1, 1)
m.ball((0, -1.6, -2.4), 0.6, 'F97316', 10, 6, (1.2, 0.45, 1.2))
for s in (-1, 1):
    m.group(0.1, 1, 'sway', at((s * 1.7, 0.2, 0.4)), 14)
    m.ball((s * 1.8, 0.2, 0.6), 0.9, Y_, 8, 6, (0.4, 0.8, 1.3))

m = back('balloons')
for s in (-1, 1): strap(m, s * 2.6, '374151')
COLS = ['EF4444', '3B82F6', 'FACC15', '22C55E', 'EC4899']
for k, col in enumerate(COLS):
    a = (k - 2) * 0.32
    top = (math.sin(a) * 7.5, -9.5 - 2.5 * math.cos(a * 2) - (k % 2) * 2.0, Z + 3 + (k % 2) * 1.5)
    m.group(0.15, 1, 'sway', (0, 5, Z + 1.5), 6 + k)
    m.tube([(0, 5, Z + 1.5), lerp((0, 5, Z + 1.5), top, 0.5), add(top, (0, 2.4, 0))], 0.06, 'E5E7EB', 3, False)
    m.ball(top, 2.2, lambda n, col=col: mix(col, 'FFFFFF', max(0, -n[1] * 0.5 + n[0] * 0.2)), 14, 9, (1, 1.2, 1))
    m.ball(add(top, (0, 2.55, 0)), 0.3, col, 6, 4)

GLIDE = {'starwing': [24, 0.7, 0.4, 0.08, 5]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
