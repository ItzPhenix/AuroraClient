"""3D-Cosmetics "Drop 11" (Launcher 0.6.59 / Boost 1.30.9): Ninja-Set Schattenkrieger (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feathered, feather_spine, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples, strap_round

random.seed(2035)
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


INK = [(0, '020617'), (0.5, '1E1B4B'), (0.85, '4C1D95'), (1, 'A78BFA')]


def wisp(m, base, d, L, col0='1E1B4B', col1='A78BFA', w=0.7):
    """Rauchfahne: geschwungener, auslaufender Schlauch."""
    pts = [add(base, (d[0] * L * t + 0.8 * math.sin(t * 5), d[1] * L * t, d[2] * L * t + 0.6 * math.cos(t * 4))) for t in (0, 0.25, 0.5, 0.75, 1.0)]
    m.tube(catmull(pts, 3), lambda t: w * (1 - t) + 0.05, lambda t, a: alpha(mix(col0, col1, t), int(230 - 180 * t)), 6)


m = wing('shadowwing', (7, 18))
arm = feathered(m, [(0, '020617'), (0.5, '111827'), (0.8, '312E81'), (1, '7C3AED')], [(0, '030712'), (0.6, '1E1B4B'), (1, '6D28D9')],
                [(0, '0B0B18'), (0.6, '1E1B4B'), (1, '4C1D95')], 1.06, True, (0.15, 0.1, 0.08), True, (3.6, 3.1, 2.5))
m.group(0, 1)
m.tube(arm, lambda t: 1.0 - 0.5 * t, lambda t, a: mix('020617', '312E81', 0.5 + 0.5 * math.sin(a)), 8)
for k in range(7):
    p = (random.uniform(12, 30), random.uniform(-22, 10), random.uniform(5, 7))
    m.group(0.6, 1, 'flame', p, 0.18)
    wisp(m, p, (0.3, -1, 0.1), 5 + 2 * (k % 3))
m.group(1, 0, 'pulse')
m.gem((arm[16][0], arm[16][1] - 0.1, arm[16][2] - 0.9), 0.9, 2.6, 'A78BFA', 6)

m = hat('ninjaband')
m.group(0, 1)
m.lathe([(4.78, -5.2), (4.98, -5.6), (4.98, -6.6), (4.78, -7.0)], lambda i, th: mix('1E1B4B', '312E81', light(th)), 44, 4)
m.group(0.35, 0)
m.box(-2.4, -6.9, -5.25, 4.8, 1.9, 0.35, 'CBD5E1', 0.2, 'F1F5F9', '94A3B8')
m.group(0.9, 0)
m.tube([(-1.0, -6.4, -5.45), (0, -5.6, -5.45), (1.0, -6.4, -5.45)], 0.12, '7C3AED', 4, False)
m.tube([(0, -6.6, -5.45), (0, -5.5, -5.45)], 0.12, '7C3AED', 4, False)
for s in (-1, 1):
    m.group(0.05, 0, 'sway', (s * 0.6, -6.0, 5.0), 14)
    m.blade([(s * 0.6, -6.0, 5.0), (s * 1.6, -4.6, 7.4), (s * 2.0, -2.6, 9.6)], lambda t: 0.9 * (1 - t) + 0.25, 0.15, '312E81', side=(1, 0, 0))

m = pet('crow', (1.1, 1.4, 6))
CR = lambda n: mix('020617', '1E1B4B', 0.5 + 0.5 * -n[1])
m.group(0, 1)
m.ball((0, 0, 0.4), 1.7, CR, 14, 9, (1, 1, 1.3))
m.ball((0, -1.5, -1.7), 1.1, CR, 12, 8)
m.group(0.1, 0)
m.shard((0, -1.4, -2.7), (0, -1.0, -4.0), 0.35, '1F2937', '6B7280', 4)
m.group(1, 0)
for s in (-1, 1):
    m.ball((s * 0.6, -1.8, -2.55), 0.2, 'C084FC', 6, 4)
for s in (-1, 1):
    m.group(0.05, 0, 'sway', at((s * 1.4, -0.4, 0)), 24)
    for f in range(6):
        b = (s * 1.4, -0.4, 0.2 * f - 0.4)
        tip = (s * (4.8 - 0.35 * f), -2.4 + 0.85 * f, 0.9 + 0.3 * f)
        m.blade([b, lerp(b, tip, 0.5), tip], lambda t: 0.9 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.12, lambda t: grad(INK, 0.1 + 0.5 * t), side=(0, 0, 1))
m.group(0.05, 0)
for k in range(4):
    m.blade([(0, 0.6, 2.0), ((k - 1.5) * 0.4, 0.9, 3.6), ((k - 1.5) * 0.8, 1.0, 5.0)], lambda t: 0.5 * (1 - t) + 0.1, 0.1, '0B0B18', side=(0, -1, 0))
m.group(0.6, 1, 'flame', at((0, 1.0, 0.6)), 0.18)
wisp(m, (0, 1.2, 1.0), (0, 1, 0.4), 3.0, w=0.5)

m = aura('inkstorm')
mist(m, FEET - 0.05, 0, 12, lambda i, th: alpha(grad(INK, 0.2 + 0.5 * (0.5 + 0.5 * math.sin(th * 4))), 210), 18, 0.5)
for k in range(10):
    a = TAU * k / 10
    m.group(0.6, 1, 'flame', (9.5 * math.cos(a), FEET, 9.5 * math.sin(a)), 0.16)
    wisp(m, (9.5 * math.cos(a), FEET, 9.5 * math.sin(a)), (0.1 * math.sin(a), -1, 0.1 * math.cos(a)), 9 + 3 * (k % 3), w=0.9)
for k in range(6):
    a = TAU * k / 6
    c = (11 * math.cos(a), 0 + 8 * (k % 2), 11 * math.sin(a))
    m.group(0.4, 0, 'spin', (0, 0, 0), 70)
    m.push(c, ry=-math.degrees(a))
    for j in range(4):
        b = TAU * j / 4
        m.blade([(0, 0, 0), (0.8 * math.cos(b), 0.8 * math.sin(b), 0), (1.6 * math.cos(b + 0.4), 1.6 * math.sin(b + 0.4), 0)], lambda t: 0.5 * (1 - t) + 0.03, 0.12, 'CBD5E1', side=(0, 0, 1))
    m.pop()

m = back('kunai')
for s in (-1, 1): strap(m, s * 2.6, '1E1B4B')
for s in (-1, 1):
    m.push((s * 1.6, 3.0, Z + 1.2), rz=s * 25)
    m.group(0.1, 0)
    m.blade([(0, -3.0, 0), (0, -5.4, 0), (0, -8.0, 0)], lambda t: 1.0 * (1 - t ** 1.5) + 0.03, 0.35, 'CBD5E1', side=(0, 0, 1), ridge=1.3)
    m.group(0, 1)
    m.tube([(0, -3.0, 0), (0, 2.0, 0)], 0.3, lambda t, a: '1E1B4B' if int(t * 10) % 2 else '7C3AED', 6)
    m.torus((0, 2.5, 0), 0.6, 0.15, 'CBD5E1', 12, 4)
    m.pop()
m.group(0.1, 1)
m.push((0, 9.0, Z + 1.6), rz=90)
m.lathe([(0, -3.6), (1.1, -3.6), (1.1, 3.6), (0, 3.6)], lambda i, th: hx('FEF3C7') if abs(i - 1.5) < 1 else hx('7F1D1D'), 16, 2)
m.pop()

m = face('shadowmask')
m.group(0, 1)
m.lathe([(4.76, -3.8), (4.96, -2.6), (4.94, -1.0), (4.6, 0.4)], lambda i, th: mix('020617', '1E1B4B', 0.5 + 0.5 * math.cos(th + 1.57)), 44, 4, cap0=False, cap1=False)
m.group(0.9, 0)
m.tube([(1.0, -4.6, F - 0.2), (2.6, -4.4, F - 0.2)], 0.2, 'A78BFA', 5)
m.group(1, 0, 'pulse')
m.ball((1.8, -4.5, F - 0.4), 0.35, 'C084FC', 6, 4)
m.group(0.5, 1, 'flame', (2.4, -4.5, F), 0.16)
wisp(m, (2.6, -4.5, F + 0.2), (1, 0.1, 0.8), 4, w=0.35)

m = pet('panda', (1.0, 1.3, 4))
m.group(0.05, 1)
m.ball((0, 0.6, 0.5), 1.8, 'F8FAFC', 14, 9, (1, 0.95, 1.1))
m.ball((0, -1.5, -0.7), 1.4, 'F8FAFC', 12, 8)
for s in (-1, 1):
    m.ball((s * 1.0, -2.6, -0.5), 0.5, '111827', 8, 5)
    m.ball((s * 0.55, -1.6, -1.9), 0.42, '111827', 8, 5, (1, 1.2, 0.5))
    m.group(0.6, 0)
    m.ball((s * 0.55, -1.7, -2.15), 0.13, 'FFFFFF', 4, 3)
    m.group(0.05, 1)
    m.ball((s * 1.7, 0.4, -0.2), 0.7, '111827', 8, 5, (0.8, 1.2, 1))
    m.ball((s * 0.9, 2.0, 0.0), 0.6, '111827', 8, 5)
m.ball((0, -1.1, -2.05), 0.25, '111827', 6, 4)
m.group(0.05, 0)
m.tube([(1.6, 0.0, -1.2), (2.2, -2.2, -1.6)], 0.2, '65A30D', 5)
m.blade([(2.2, -2.2, -1.6), (2.8, -2.8, -1.6), (3.2, -2.6, -1.6)], lambda t: 0.4 * math.sin(min(1, t + 0.2) * math.pi) + 0.05, 0.08, '84CC16', side=(0, 0, 1))

m = hat('buckethat')
m.group(0, 1)
m.lathe([(4.7, -7.0), (6.6, -6.4), (6.8, -6.6), (5.1, -7.4), (5.0, -10.2), (4.2, -10.8), (0, -11.0)], lambda i, th: shade(mix('A16207', 'EAB308', light(th)), 0.85 + 0.15 * math.cos(th * 30)), 44, 4)
m.group(0.2, 1)
m.lathe([(5.05, -7.6), (5.1, -8.4), (5.0, -8.5)], '78350F', 44, 4)

m = back('kite')
for s in (-1, 1): strap(m, s * 2.6, '374151')
KC = (5.0, -11.5, Z + 5.0)
m.group(0.1, 0, 'sway', (1.5, 4.0, Z + 1.0), 6)
m.tube([(1.5, 4.0, Z + 1.0), (3.5, -6, Z + 3.0), KC], 0.05, 'F5F5F4', 3, False)
m.push(KC, rx=-20, rz=15)
m.plate([(0, -4.0), (2.8, 0), (0, 5.0), (-2.8, 0)], -0.1, 0.2, 'EF4444', center=(0, 0), bev=0.02, edge=hx('7F1D1D'))
m.push((0, 0, -0.15))
m.plate([(0, -4.0), (2.8, 0), (0, 0)], -0.05, 0.05, 'FACC15', center=(0.9, -1.3))
m.plate([(0, 0), (-2.8, 0), (0, 5.0)], -0.05, 0.05, 'FACC15', center=(-0.9, 1.6))
m.pop()
m.tube([(0, 5.0, 0), (0.8, 7.0, 0), (-0.6, 9.0, 0), (0.4, 11.0, 0)], 0.06, 'F5F5F4', 3, False)
for k, y in enumerate((6.6, 8.4, 10.2)):
    m.ball(((-1) ** k * 0.3, y, 0), 0.35, ('3B82F6', '22C55E', 'EC4899')[k], 6, 4, (1.6, 0.6, 0.4))
m.pop()

GLIDE = {'shadowwing': [30, 0.9, 0.4, 0.07, 6]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
