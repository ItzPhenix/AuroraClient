"""3D-Cosmetics "Drop 3" (Launcher 0.6.51 / Boost 1.30.1): Winter-Set Frostkoenig (goettlich) und drei Einzelteile.
Konventionen wie in models3d_drop2.py; gen_models3d.py haengt die Modelle an."""
import random
from mesh3d import *
from models3d_wings import feathered, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2027)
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


def flake(m, c, r, col='F0F9FF', nrm_ry=0):
    """Schneeflocke (sechs Arme mit Seitenzweigen) in der XY-Ebene, um Y gedreht."""
    m.push(c, ry=nrm_ry)
    for j in range(6):
        b = TAU * j / 6
        m.tube([(0, 0, 0), (r * math.cos(b), r * math.sin(b), 0)], 0.13 * r / 1.3, col, 4)
        for f in (0.55,):
            p = (r * f * math.cos(b), r * f * math.sin(b), 0)
            for s in (-1, 1):
                m.tube([p, (p[0] + 0.4 * r * math.cos(b + s * 0.8), p[1] + 0.4 * r * math.sin(b + s * 0.8), 0)], 0.1 * r / 1.3, col, 4)
    m.pop()


ICE = [(0, '0C4A6E'), (0.4, '38BDF8'), (0.75, 'BAE6FD'), (1, 'F0F9FF')]

m = wing('icewing', (6, 15))
arm = feathered(m, [(0, '075985'), (0.35, '38BDF8'), (0.7, 'BAE6FD'), (1, 'FFFFFF')], [(0, '0369A1'), (0.6, '7DD3FC'), (1, 'F0F9FF')],
                [(0, '7DD3FC'), (0.6, 'E0F2FE'), (1, 'FFFFFF')], 1.08, True, (0.45, 0.45, 0.5), False, (3.5, 3.0, 2.4))
m.group(0.5, 1)
m.tube(arm, lambda t: 1.05 - 0.55 * t, lambda t, a: mix('0EA5E9', 'F0F9FF', 0.5 + 0.5 * math.sin(a)), 8)
for t, L, a, r in ((1.0, 11, 60, .95), (0.84, 10, 80, .9), (0.68, 9, 96, .85), (0.52, 7.5, 106, .75), (0.36, 6, 114, .65)):
    p = arm[round(t * (len(arm) - 1))]
    m.group(0.7, 0)
    m.shard(p, add(p, (*polar(a, L), 0.6)), r, alpha('38BDF8', 225), alpha('FFFFFF', 240), 6, 0.5)
m.group(1, 0, 'pulse')
m.gem((arm[16][0], arm[16][1] - 0.2, arm[16][2] - 1.0), 1.1, 3.2, 'E0F2FE', 6)
for i, c in enumerate(((24, -25, 6), (31, -11, 7), (27, 5, 6.4), (14, -27, 5), (20, 12, 5.6))):
    m.group(1, 0, 'spin', c, 40 + 10 * i)
    flake(m, c, 1.4)

m = hat('icecrown')
m.group(0.35, 1)
m.lathe([(4.8, -7.0), (5.15, -7.2), (5.15, -8.6), (4.9, -8.8)], lambda i, th: mix('7DD3FC', 'F0F9FF', light(th)), 40, 4)
for k, (p, th) in enumerate(around(12, 5.0, -8.6, 4)):
    h = 5.2 if k % 3 == 0 else 3.2
    m.group(0.6, 0)
    m.shard(p, add(p, (math.cos(th) * 0.6, -h, math.sin(th) * 0.6)), 0.75 if k % 3 == 0 else 0.55, alpha('38BDF8', 230), alpha('FFFFFF', 245), 5, 0.55)
for k, (p, th) in enumerate(around(6, 5.25, -7.9, 4, 0.5)):
    m.group(1, 0, 'pulse')
    m.gem(p, 0.45, 0.9, ('22D3EE', 'A78BFA', 'F0F9FF')[k % 3], 6, rx=90, ry=-math.degrees(th) - 90)
m.group(1, 0, 'spin', (0, -15.6, 0), 30)
flake(m, (0, -15.6, 0), 1.8, 'FFFFFF')
for c in ((3.0, -14, -3.2), (-3.4, -13.2, 1.8), (1.4, -16.8, 3.0)):
    spark(m, c, 0.24, 'E0F2FE', 0.9)

m = pet('penguin', (1.0, 1.6, 6))
m.group(0, 1)
m.ball((0, 0, 0), 1.9, lambda n: '111827' if n[2] > -0.35 or abs(n[0]) > 0.62 else 'F8FAFC', 16, 10, (0.95, 1.2, 0.9))
m.ball((0, -2.3, -0.2), 1.25, lambda n: '111827' if n[2] > -0.5 or n[1] < -0.55 else 'F8FAFC', 12, 8)
eyes(m, -1.3, -2.5, 0.5, 0.22, '0B0B12')
m.group(0.1, 0)
m.shard((0, -2.2, -1.35), (0, -2.0, -2.4), 0.32, 'F59E0B', 'FCD34D', 4)
for s in (-1, 1):
    m.group(0, 1, 'sway', at((s * 1.8, -0.6, 0)), 22)
    m.ball((s * 1.95, 0.2, 0.1), 0.9, '111827', 8, 6, (0.35, 1.2, 0.8))
    m.group(0.1, 1)
    m.ball((s * 0.7, 2.2, -0.5), 0.55, 'F59E0B', 8, 5, (1, 0.4, 1.4))
m.group(0.4, 1)
m.torus((0, -1.2, 0), 1.35, 0.32, lambda a, b: 'DC2626' if int(a * 4) % 2 else 'F8FAFC', 24, 6)
m.group(0.4, 1, 'sway', at((1.0, -1.1, 0.8)), 18)
m.blade([(1.0, -1.1, 0.9), (1.3, 0.2, 1.4), (1.2, 1.4, 1.6)], lambda t: 0.6 * (1 - t) + 0.25, 0.2, 'DC2626', side=(1, 0, 0))

m = aura('blizzard')
mist(m, FEET - 0.05, 3, 12, lambda i, th: alpha(mix('BAE6FD', 'FFFFFF', 0.5 + 0.5 * math.sin(th * 6)), 190), 30, 0.8)
for y, R, sp, tilt in ((FEET - 1.5, 10.5, 70, (0, 0)), (8, 11.5, -90, (10, 6))):
    ring(m, y, R, 0.2, lambda a, b: mix('7DD3FC', 'FFFFFF', 0.5 + 0.5 * math.sin(a * 12)), 54, sp, 1, 0, tilt)
for k in range(36):
    t = k / 36
    a = TAU * t * 3
    R = 10 - 2 * math.sin(t * math.pi)
    m.group(0.9, 0, 'spin', (0, 0, 0), 120)
    m.gem((R * math.cos(a), FEET - 1 - 30 * t, R * math.sin(a)), 0.22, 0.7, ('FFFFFF', 'E0F2FE', 'BAE6FD')[k % 3], 4)
for k in range(6):
    a = TAU * k / 6 + 0.3
    c = (11.5 * math.cos(a), 4 + 5 * (k % 2), 11.5 * math.sin(a))
    m.group(1, 0, 'spin', (0, 0, 0), -30)
    flake(m, c, 1.6, 'F0F9FF', -math.degrees(a) - 90)

m = back('icestaff')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '0C4A6E', 0.1)
diag(m, (3.6, 14.0, Z + 1.0), (-3.2, -7.0, Z + 1.0))
m.group(0.3, 1)
m.tube([(0, 0, 0), (0, 10, 0), (0, 19, 0)], 0.42, lambda t, a: mix('E0F2FE', '7DD3FC', 0.5 + 0.5 * math.cos(a + t * 20)), 8)
for y in (2.0, 9.0, 18.2):
    m.torus((0, y, 0), 0.6, 0.18, 'F0F9FF', 12, 4)
m.group(0.8, 0, 'pulse')
m.shard((0, 18.5, 0), (0, 25.5, 0), 1.3, alpha('38BDF8', 230), alpha('FFFFFF', 245), 6, 0.45)
for k in range(5):
    a = TAU * k / 5
    m.shard((0, 19.2, 0), (2.2 * math.cos(a), 23.0, 2.2 * math.sin(a)), 0.6, alpha('7DD3FC', 225), alpha('F0F9FF', 240), 5, 0.5)
m.group(1, 0, 'spin', (0, 22, 0), 60)
flake(m, (0, 22, 0), 2.6, 'FFFFFF')
m.pop()

m = face('frostmask')
m.group(0.4, 1)
m.lathe([(0, -7.8), (2.8, -7.6), (4.3, -6.2), (4.4, -4.2), (3.6, -3.0), (0, -2.8)], lambda i, th: alpha(mix('7DD3FC', 'F0F9FF', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.2), 225), 28, 2,
        center=(0, -3.6), mod=lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (0.42 if math.sin(th) < 0 else 0.3)) ** 2), y))
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.ball((s * 1.7, -4.6, F - 0.9), 0.4, '22D3EE', 8, 5, (1.4, 0.6, 0.5))
for k in range(7):
    x = (k - 3) * 1.2
    m.group(0.6, 0)
    m.shard((x, -7.4, F + 0.2), (x * 1.15, -9.6 - (1.6 if k % 2 == 0 else 0.4), F + 0.3), 0.45, alpha('38BDF8', 230), 'FFFFFF', 4)
m.group(0.3, 0)
temples(m, -4.6, '7DD3FC')

m = pet('snowman', (1.2, 1.4, 4))
m.group(0.15, 1)
for y, r in ((1.6, 1.7), (-0.9, 1.3), (-3.0, 1.0)):
    m.ball((0, y, 0), r, lambda n: mix('FFFFFF', 'DBEAFE', 0.5 + 0.5 * n[1]), 14, 9)
eyes(m, -0.95, -3.2, 0.4, 0.16, '111827', False)
m.group(0.1, 0)
m.shard((0, -2.95, -0.9), (0, -2.85, -2.2), 0.22, 'EA580C', 'FB923C', 4)
for k in range(3):
    m.ball((0, -1.4 + k * 0.6, -1.25), 0.14, '111827', 5, 3)
m.group(0, 1)
m.lathe([(0.9, -3.8), (1.0, -4.6), (0.9, -5.6), (0, -5.7)], '111827', 16, 2)
m.lathe([(0, -3.75), (1.5, -3.8), (1.5, -3.95), (0, -3.95)], '111827', 16, 2)
m.group(0.5, 1)
m.torus((0, -2.05, 0), 1.0, 0.25, lambda a, b: 'DC2626' if int(a * 4) % 2 else '16A34A', 20, 5)
for s in (-1, 1):
    m.group(0, 1, 'sway', at((s * 1.2, -0.8, 0)), 16)
    m.tube([(s * 1.2, -0.8, 0), (s * 2.3, -1.6, 0), (s * 3.0, -2.4, 0.2)], 0.12, '7C4A2D', 4)

m = back('presents')
for s in (-1, 1): strap(m, s * 2.6, '7F1D1D')
for (x, y, w, h, col, rib) in ((-3.2, 4.4, 6.4, 6.0, 'DC2626', 'FDE047'), (-2.4, 0.2, 4.8, 4.2, '16A34A', 'F8FAFC'), (-1.5, -2.8, 3.0, 3.0, '2563EB', 'F472B6')):
    m.group(0, 1)
    m.box(x, y, Z, w, h, w * 0.6, col, 0.3)
    m.group(0.35, 0)
    m.box(x + w / 2 - 0.4, y - 0.05, Z - 0.05, 0.8, h + 0.1, w * 0.6 + 0.1, rib)
    m.box(x - 0.05, y + h / 2 - 0.4, Z - 0.05, w + 0.1, 0.8, w * 0.6 + 0.1, rib)
m.group(0.35, 1)
for s in (-1, 1):
    m.ball((s * 0.7, -3.2, Z + 0.9), 0.65, 'F472B6', 8, 5, (1.2, 0.7, 0.6))

m = face('scarf')
m.group(0, 1)
m.lathe([(4.7, -1.6), (5.15, -1.0), (5.2, 0.4), (4.9, 1.1)], lambda i, th: 'F8FAFC' if int((th + 6) * 3) % 4 == 0 else mix('B91C1C', 'EF4444', 0.5 + 0.5 * math.cos(th * 18)), 48, 4)
m.group(0, 1, 'sway', (-2.6, 0.6, -4.9), 10)
m.box(-3.4, 0.4, -5.6, 1.8, 5.2, 0.6, 'DC2626', 0.25)
m.box(-3.4, 4.6, -5.7, 1.8, 0.5, 0.7, 'F8FAFC', 0.1)

GLIDE = {'icewing': [22, 0.6, 0.35, 0.07, 5]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
