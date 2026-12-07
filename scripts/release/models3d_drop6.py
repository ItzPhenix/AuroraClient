"""3D-Cosmetics "Drop 6" (Launcher 0.6.54 / Boost 1.30.4): Tiefsee-Set Meereskoenig (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2030)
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


SEA = [(0, '082F49'), (0.4, '0E7490'), (0.7, '14B8A6'), (0.9, '5EEAD4'), (1, 'F0FDFA')]


def bubbles(m, n, box, glow=0.6):
    (x0, x1), (y0, y1), (z0, z1) = box
    for k in range(n):
        m.group(glow, 1, 'bob', (k * 1.7, 0, k), 1.3 + 0.2 * (k % 3))
        r = random.uniform(0.25, 0.6)
        c = (random.uniform(x0, x1), random.uniform(y0, y1), random.uniform(z0, z1))
        m.ball(c, r, alpha('A5F3FC', 110), 8, 5)
        m.ball(add(c, (-r * 0.35, -r * 0.35, -r * 0.35)), r * 0.25, 'FFFFFF', 4, 3)


m = wing('manta', (8, 14))
root = (1.2, 1.0, 2.6)
edge = catmull([(1.2, -4.0, 2.8), (8, -12, 3.6), (18, -16, 4.6), (28, -13, 5.6), (31, -6, 6.0), (26, 2, 5.4), (16, 8, 4.4), (6, 8, 3.2), (1.2, 6.0, 2.8)], 4)
n = len(edge) - 1
rows = [[lerp(root, p, t) for p in edge] for t in (0.0, 0.3, 0.6, 0.85, 1.0)]
rows = [[(p[0], p[1], p[2] + 1.2 * math.sin(t * 2.2)) for p in r] for r, t in zip(rows, (0.0, 0.3, 0.6, 0.85, 1.0))]
cols = [[grad(SEA, 0.1 + 0.6 * t + 0.2 * math.sin(j / n * math.pi)) for j in range(n + 1)] for t in (0.0, 0.3, 0.6, 0.85, 1.0)]
m.group(0.25, 0)
m.sheet(rows, cols, 0.35, both=lambda c: shade(c, 0.7))
m.group(1, 1)
m.tube(rows[-1], lambda t: 0.25 + 0.2 * math.sin(t * math.pi), lambda t, a: mix('5EEAD4', 'F0FDFA', t), 6, False)
for k in range(14):
    j = 2 + (k * 5) % (n - 3)
    t = (0.35, 0.6, 0.8)[k % 3]
    p = lerp(rows[1][j], rows[3][j], (t - 0.3) / 0.55)
    m.group(1, 0, 'pulse')
    m.ball(add(p, (0, 0, 0.3)), 0.35 + 0.15 * (k % 2), ('67E8F9', 'A7F3D0', 'F0FDFA')[k % 3], 6, 4)
bubbles(m, 6, ((8, 30), (-20, 10), (5, 7)))

m = hat('coralcrown')
m.group(0.2, 1)
m.lathe([(4.8, -7.0), (5.15, -7.2), (5.15, -8.4), (4.9, -8.6)], lambda i, th: mix('0E7490', '5EEAD4', light(th)), 40, 4)
CORAL = ['F472B6', 'FB7185', 'F97316', 'A78BFA']
for k, (p, th) in enumerate(around(9, 5.0, -8.4, 4)):
    col = CORAL[k % 4]
    d = (math.cos(th) * 0.3, -1, math.sin(th) * 0.3)
    top = add(p, mul(d, 4.5 if k % 2 == 0 else 3.2))
    m.group(0.3, 1)
    m.tube([p, lerp(p, top, 0.5), top], lambda t: 0.5 * (1 - t) + 0.15, col, 6)
    for s in (-1, 1):
        b = lerp(p, top, 0.45)
        m.tube([b, add(b, (s * math.sin(th) * 1.4, -1.6, -s * math.cos(th) * 1.4))], lambda t: 0.3 * (1 - t) + 0.1, col, 5)
for k, (p, th) in enumerate(around(6, 5.3, -7.8, 4, 0.5)):
    m.group(1, 0, 'pulse')
    m.ball(p, 0.55, 'FFF7ED', 8, 5)
m.group(1, 0, 'bob', (0, -12, 0), 0.6)
m.gem((0, -13.4, 0), 0.9, 1.6, '67E8F9', 6)

m = pet('octopus', (1.1, 1.3, 6))
OC = lambda n: mix('7E22CE', 'C084FC', 0.5 + 0.5 * -n[1])
m.group(0.1, 1)
m.ball((0, -1.0, 0.4), 2.0, OC, 16, 10, (1, 1.15, 1.1))
eyes(m, -1.55, -0.6, 0.8, 0.42, '1E1B4B')
for k in range(8):
    a = TAU * k / 8
    b = (1.3 * math.cos(a), 0.6, 0.4 + 1.3 * math.sin(a))
    m.group(0.1, 1, 'sway', at(b), 18 + (k % 3) * 6)
    pts = [b, add(b, (1.0 * math.cos(a), 1.6, 1.0 * math.sin(a))), add(b, (1.9 * math.cos(a + 0.4), 2.8, 1.9 * math.sin(a + 0.4))), add(b, (2.2 * math.cos(a + 0.9), 3.4, 2.2 * math.sin(a + 0.9)))]
    m.tube(catmull(pts, 3), lambda t: 0.42 * (1 - t) + 0.08, lambda t, b2: mix('A855F7', 'F5D0FE', t * 0.7), 6)
m.group(0.6, 1)
for k in range(5):
    m.ball((random.uniform(-1, 1), -2.2 + random.uniform(-0.5, 0.6), -1.4 + random.uniform(0, 1.6)), 0.18, 'F0ABFC', 5, 3)

m = aura('tide')
mist(m, FEET - 0.05, 3, 12, lambda i, th: alpha(grad(SEA, 0.3 + 0.5 * (0.5 + 0.5 * math.sin(th * 4))), 200), 20, 0.8)
for y, R, sp, tilt in ((FEET - 2, 10.5, 50, (0, 0)), (6, 11.5, -70, (12, -6))):
    ring(m, y, R, 0.25, lambda a, b: alpha(mix('22D3EE', 'F0FDFA', 0.5 + 0.5 * math.sin(a * 8)), 200), 54, sp, 0.9, 1, tilt)
for k in range(10):
    a = TAU * k / 10
    y = 2 + 12 * (k % 3) / 2
    c = (11 * math.cos(a), y, 11 * math.sin(a))
    m.group(0.3, 0, 'spin', (0, 0, 0), 45)
    d = (-math.sin(a), 0, math.cos(a))
    m.ball(c, 0.7, ('F97316', 'FACC15', '38BDF8')[k % 3], 8, 5, (1.6 if abs(d[0]) > 0.5 else 0.7, 0.8, 1.6 if abs(d[2]) > 0.5 else 0.7))
    m.blade([sub(c, mul(d, 0.8)), sub(c, mul(d, 1.6)), sub(c, mul(d, 2.0))], lambda t: 0.6 * t + 0.1, 0.12, ('F97316', 'FACC15', '38BDF8')[k % 3], side=(0, 1, 0))
bubbles(m, 14, ((-10, 10), (-10, FEET - 2), (-10, 10)), 0.5)

m = back('trident')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '0E7490', 0.1)
diag(m, (3.8, 14.0, Z + 1.0), (-3.2, -6.5, Z + 1.0))
m.group(0.3, 1)
m.tube([(0, 0, 0), (0, 10, 0), (0, 17.5, 0)], 0.38, lambda t, a: mix('0E7490', '99F6E4', 0.5 + 0.5 * math.cos(a)), 8)
m.group(0.5, 1)
m.tube([(-2.4, 17.2, 0), (0, 17.8, 0), (2.4, 17.2, 0)], 0.35, 'FDE68A', 6)
for x in (-2.4, 0, 2.4):
    m.group(0.6, 0)
    m.shard((x, 17.2, 0), (x * 1.05, 22.5 if x == 0 else 21.0, 0), 0.5, 'FDE68A', 'FFFBEB', 4)
m.group(1, 0, 'pulse')
m.gem((0, 17.8, 0), 0.7, 1.2, '22D3EE', 6, rx=90)
m.pop()
bubbles(m, 4, ((-3, 4), (-6, 4), (Z + 1, Z + 4)))

m = face('pearlmask')
m.group(0.15, 1)
m.lathe([(0, -7.0), (2.8, -6.9), (4.3, -5.8), (4.4, -4.0), (3.6, -3.2), (0, -3.0)], lambda i, th: mix('0E7490', '99F6E4', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.2), 28, 2,
        center=(0, -3.6), mod=lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (0.42 if math.sin(th) < 0 else 0.3)) ** 2), y))
m.group(0, 0)
for s in (-1, 1):
    m.ball((s * 1.7, -4.7, F - 0.8), 0.75, '0C2340', 8, 5, (1.4, 0.8, 0.4))
for k in range(9):
    a = math.radians(200 + k * 17.5)
    m.group(0.5, 1)
    m.ball((math.cos(a) * 3.6, -5.4 + math.sin(a) * 1.4, F - 0.85), 0.32, 'FFF7ED', 8, 5)
m.group(1, 0, 'pulse')
m.ball((0, -6.8, F - 0.95), 0.5, 'F0ABFC', 8, 5)
m.group(0.3, 0)
temples(m, -4.6, '99F6E4')

m = hat('chickhat')
CH = lambda n: mix('FDE047', 'FEF9C3', 0.5 + 0.5 * -n[1])
m.group(0.1, 1)
m.ball((0, -10.4, 0.4), 2.4, CH, 14, 9, (1, 0.9, 1.1))
m.ball((0, -13.4, -0.6), 1.6, CH, 12, 8)
m.group(0, 0)
for s in (-1, 1):
    m.ball((s * 0.6, -13.7, -2.05), 0.22, '111827', 6, 4)
    m.group(0.1, 1, 'sway', (s * 2.2, -10.6, 0.4), 18)
    m.ball((s * 2.3, -10.6, 0.6), 0.9, CH, 8, 6, (0.4, 0.8, 1.2))
    m.group(0, 0)
m.shard((0, -13.2, -2.0), (0, -13.0, -2.9), 0.3, 'F97316', 'FDBA74', 4)
for k in range(3):
    m.shard((0, -14.8, -0.6 + k * 0.4), ((k - 1) * 0.4, -15.9, -0.4 + k * 0.4), 0.15, 'FACC15', 'FEF9C3', 3)
m.group(0.1, 1)
for s in (-1, 1):
    m.box(s * 0.8 - 0.3, -8.2, -0.2, 0.6, 0.3, 1.0, 'F97316', 0.1)

m = pet('crab', (0.8, 1.6, 8))
CR = lambda n: mix('B91C1C', 'F87171', 0.5 + 0.5 * -n[1])
m.group(0.05, 1)
m.ball((0, 0, 0), 1.9, CR, 14, 8, (1.3, 0.65, 1))
for s in (-1, 1):
    m.group(0, 1)
    m.tube([(s * 0.6, -1.0, -0.9), (s * 0.7, -2.2, -1.0)], 0.12, 'B91C1C', 4)
    m.ball((s * 0.7, -2.4, -1.0), 0.35, 'F8FAFC', 6, 4)
    m.ball((s * 0.7, -2.45, -1.3), 0.17, '111827', 5, 3)
    m.group(0.05, 1, 'sway', at((s * 2.2, 0, -1.2)), 20)
    m.tube([(s * 2.0, 0, -0.8), (s * 3.0, -0.4, -1.8)], 0.3, 'DC2626', 5)
    m.ball((s * 3.2, -0.6, -2.4), 0.75, CR, 8, 6, (1, 0.8, 1.2))
    m.shard((s * 3.0, -0.8, -2.9), (s * 2.7, -1.4, -3.6), 0.3, 'F87171', 'FECACA', 4)
    for k in range(3):
        m.group(0, 1)
        m.tube([(s * 2.2, 0.3, 0.2 + k * 0.6), (s * 3.2, 1.0, 0.4 + k * 0.7), (s * 3.6, 2.0, 0.5 + k * 0.7)], 0.16, 'B91C1C', 4)

m = back('surfboard')
for s in (-1, 1): strap(m, s * 2.6, '0E7490')
m.push((0, 5.0, Z + 1.0), rz=12)
m.group(0.05, 1)
m.lathe([(0, -12), (1.6, -10), (2.8, -5), (3.0, 1), (2.6, 8), (1.4, 12), (0, 12.6)], lambda i, th: hx('F8FAFC') if abs(math.cos(th)) < 0.35 else mix('06B6D4', '22D3EE', light(th)), 24, 2,
        mod=lambda r, y, th: (r, y) if abs(math.sin(th)) < 2 else (r, y))
m.pop()
for g in BACKS['surfboard'].groups:
    if g['q']: g['q'] = [([(v[0], v[1], Z + 1.0 + (v[2] - Z - 1.0) * 0.18) for v in a], cs) for a, cs in g['q']]

GLIDE = {'manta': [26, 0.55, 0.35, 0.1, 6]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
