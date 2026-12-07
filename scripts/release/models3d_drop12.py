"""3D-Cosmetics "Drop 12" (Launcher 0.6.60 / Boost 1.31.0): Regenbogen-Set Einhornzauber (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feathered, polar, spark
from models3d_hats import around, light, star
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2036)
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


RB = [(0, 'F87171'), (0.2, 'FB923C'), (0.4, 'FACC15'), (0.6, '4ADE80'), (0.8, '60A5FA'), (1, 'C084FC')]


def cloud(m, c, r, col='FFFFFF'):
    for dx, dy, k in ((0, 0, 1.0), (-r * 0.9, r * 0.25, 0.75), (r * 0.9, r * 0.25, 0.75), (-r * 0.4, -r * 0.35, 0.7), (r * 0.45, -r * 0.3, 0.65)):
        m.ball(add(c, (dx, dy, 0)), r * k, lambda n: mix(col, 'E0E7FF', max(0, n[1]) * 0.6), 10, 6)


def arc(m, c, R, w, y_up=True, n=6):
    """Regenbogenbogen in der XY-Ebene um c."""
    for i in range(n):
        col = grad(RB, i / (n - 1))
        r = R - i * w
        pts = [add(c, (r * math.cos(a), -r * math.sin(a) if y_up else r * math.sin(a), 0)) for a in [math.pi * k / 24 for k in range(25)]]
        m.tube(pts, w * 0.55, col, 5, False)


m = wing('rainbowwing', (6, 15))
arm = feathered(m, RB, [(0, 'FBCFE8'), (0.5, 'FFFFFF'), (1, 'C4B5FD')], [(0, 'FFFFFF'), (1, 'FBCFE8')], 1.04, False, (0.45, 0.4, 0.4), False, (3.5, 3.0, 2.4))
m.group(0.4, 1)
m.tube(arm, lambda t: 1.0 - 0.5 * t, lambda t, a: grad(RB, t), 8)
for k, c in enumerate(((24, -24, 6), (31, -10, 7), (27, 6, 6), (14, -27, 5))):
    m.group(1, 0, 'spin', c, 50)
    m.push(c)
    m.plate(star(0, 0, 1.2), -0.15, 0.3, ('FDE047', 'F9A8D4', 'A5F3FC', 'FFFFFF')[k], center=(0, 0))
    m.pop()

m = hat('cloudcrown')
m.group(0.4, 1, 'bob', (0, -13, 0), 0.6)
cloud(m, (0, -12.5, 0), 2.6)
m.group(0.8, 1, 'bob', (0, -13, 0), 0.6)
arc(m, (0, -13.4, 0), 5.6, 0.45)
m.group(1, 0, 'bob', (0, -13, 0), 0.6)
for k in range(5):
    m.ball(((k - 2) * 1.1, -10.6 + 0.3 * (k % 2), 0.6), 0.22, ('A5F3FC', 'FDE047')[k % 2], 5, 3)

m = pet('pony', (1.2, 1.4, 5))
WH = lambda n: mix('FFFFFF', 'EDE9FE', 0.5 + 0.5 * n[1])
m.group(0.1, 1)
m.ball((0, 0.4, 0.6), 1.5, WH, 14, 9, (0.95, 0.9, 1.5))
m.ball((0, -1.4, -1.4), 1.0, WH, 12, 8, (0.9, 1.0, 1.2))
m.ball((0, -1.0, -2.4), 0.6, WH, 8, 5, (0.9, 0.8, 1))
eyes(m, -2.0, -1.6, 0.55, 0.2, '4C1D95')
for s in (-1, 1):
    for z in (-0.4, 1.6):
        m.group(0.1, 1)
        m.tube([(s * 0.7, 1.4, z), (s * 0.75, 2.8, z)], 0.28, 'FFFFFF', 6)
        m.ball((s * 0.75, 2.9, z), 0.3, 'FDE68A', 6, 4)
m.group(0.6, 1)
m.tube([(0, -2.3, -1.6), (0, -3.6, -2.0)], lambda t: 0.3 * (1 - t) + 0.04, lambda t, a: mix('FDE68A', 'FFFBEB', 0.5 + 0.5 * math.sin(t * 30)), 6)
for k in range(6):
    m.group(0.5, 1, 'sway', at((0, -2.2, -0.8)), 14)
    m.tube([(0, -2.2 + k * 0.4, -1.0 + k * 0.3), (0.3, -1.4 + k * 0.5, 0.0 + k * 0.4), (0.5, -0.4 + k * 0.5, 0.6 + k * 0.4)], 0.22, grad(RB, k / 5), 5)
m.group(0.5, 1, 'sway', at((0, 0.2, 2.6)), 16)
for k in range(4):
    m.tube([(0, 0.2, 2.6), (0.4 * (k - 1.5), 1.4, 3.6), (0.6 * (k - 1.5), 2.6, 3.8)], 0.22, grad(RB, k / 3), 5)

m = aura('rainbow')
mist(m, FEET - 0.05, 3, 12, lambda i, th: alpha(grad(RB, (th % TAU) / TAU), 190), 20, 0.7)
for k in range(4):
    a = TAU * k / 4
    m.group(0.8, 1, 'spin', (0, 0, 0), 20)
    m.push((0, FEET - 1, 0), ry=-math.degrees(a))
    arc(m, (0, 0, 11), 9.5, 0.5, True, 6)
    m.pop()
for k in range(6):
    a = TAU * k / 6 + 0.4
    m.group(0.4, 1, 'spin', (0, 0, 0), -15)
    cloud(m, (12 * math.cos(a), -4 + 6 * (k % 2), 12 * math.sin(a)), 1.4)
for k in range(20):
    a = random.uniform(0, TAU)
    m.group(1, 0, 'bob', (k * 1.7, 0, k), 1.8)
    m.gem((random.uniform(7, 11) * math.cos(a), random.uniform(-8, FEET - 2), random.uniform(7, 11) * math.sin(a)), 0.25, 0.8, grad(RB, k / 19), 4)

m = back('starwand')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, 'F9A8D4', 0.1)
diag(m, (3.6, 12.0, Z + 1.0), (-2.8, -5.0, Z + 1.0))
m.group(0.3, 1)
m.tube([(0, 0, 0), (0, 12, 0)], 0.35, lambda t, a: grad(RB, t), 6)
m.group(1, 0, 'pulse')
m.push((0, 14.5, 0))
m.plate(star(0, 0, 3.0), -0.4, 0.8, 'FDE047', center=(0, 0), bev=0.12, edge=hx('CA8A04'))
m.pop()
m.group(0.6, 0)
for k in range(3):
    m.blade([(0, 12, 0), (0.8 * (k - 1), 9.5, 0.4), (1.6 * (k - 1), 7.0, 0.8)], lambda t: 0.4 * (1 - t) + 0.1, 0.08, grad(RB, k / 2 * 0.8 + 0.1), side=(0, 0, 1))
m.pop()

m = face('starglasses')
for s in (-1, 1):
    m.group(0.6, 0)
    m.push((s * 2.1, -4.3, F - 0.1))
    m.plate(star(0, 0, 2.0, 0.5), -0.1, 0.35, alpha(('F9A8D4', 'A5F3FC')[s > 0], 220), center=(0, 0), bev=0.1, edge=hx('FFFFFF'))
    m.pop()
m.group(0.3, 0)
m.box(-0.5, -4.6, F - 0.05, 1.0, 0.3, 0.3, 'FFFFFF', 0.05)
temples(m, -4.4, 'FBCFE8')

m = pet('hamster', (0.9, 1.6, 4))
HM = lambda n: mix('F59E0B', 'FDE68A', 0.5 + 0.5 * -n[1])
m.group(0.05, 1)
m.ball((0, 0, 0), 1.9, HM, 14, 9, (1, 0.9, 1.1))
m.ball((0, 0.5, -1.4), 1.1, 'FFF7ED', 10, 6, (1, 0.8, 0.5))
eyes(m, -1.75, -0.6, 0.65, 0.22, '111827')
for s in (-1, 1):
    m.ball((s * 1.2, -1.6, -0.2), 0.45, 'FDBA74', 8, 5, (1, 1, 0.5))
    m.group(0.4, 1)
    m.ball((s * 1.1, 0.0, -1.55), 0.32, 'FDA4AF', 6, 4, (1, 0.7, 0.4))
    m.group(0.05, 1)
m.ball((0, -0.2, -1.95), 0.15, 'F472B6', 5, 3)
m.group(0.1, 1)
m.ball((0.3, 1.1, -1.8), 0.5, 'A16207', 6, 4, (1, 1.3, 0.8))

m = hat('tiara')
m.group(0.4, 1)
m.lathe([(4.8, -7.0), (5.0, -7.2), (4.8, -7.4)], 'E5E7EB', 40, 4, a0=math.pi + 0.5, a1=TAU - 0.5)
for k in range(7):
    a = math.pi + 0.6 + k * (math.pi - 1.2) / 6
    x, z = 5.0 * math.cos(a), 5.0 * math.sin(a)
    h = 3.0 if k == 3 else (2.0 if k % 2 == 0 else 1.4)
    m.group(0.4, 0)
    m.shard((x, -7.3, z), (x * 1.02, -7.3 - h, z * 1.02), 0.3, 'E5E7EB', 'FFFFFF', 4)
    m.group(1, 0, 'pulse')
    m.gem((x * 1.03, -7.6 - h * 0.6, z * 1.03), 0.35 if k != 3 else 0.6, 0.8, ('F472B6', 'A5F3FC', 'C4B5FD')[k % 3], 6, rx=90, ry=-math.degrees(a) - 90)

m = back('jollyroger')
for s in (-1, 1): strap(m, s * 2.6, '3F2A14')
m.group(0, 1)
m.tube([(-3.0, 9, Z + 1.2), (-3.0, -4, Z + 1.2), (-3.0, -17, Z + 1.2)], 0.25, '57534E', 6)
m.group(0.05, 0, 'sway', (-3.0, -12, Z + 1.2), 6)
rows = [[(-3.0 + x, y, Z + 1.2 + 0.4 * math.sin(x * 0.8 + y * 0.3)) for x in (0.2, 2.4, 4.6, 6.8)] for y in (-16.6, -14.0, -11.4, -8.8)]
m.sheet(rows, [[hx('0B0B0F') for _ in range(4)] for _ in range(4)], 0.2, (0, 0, 1))
m.group(0.3, 0, 'sway', (-3.0, -12, Z + 1.2), 6)
for zz in (0.85, 1.55):
    m.ball((0.4, -13.4, Z + zz), 0.9, 'F5F5F4', 8, 5, (1, 1, 0.3))
    for s in (-1, 1):
        m.box(0.4 - 1.6, -11.8 + s * 0.0, Z + zz - 0.05, 3.2, 0.35, 0.1, 'F5F5F4')

GLIDE = {'rainbowwing': [24, 0.8, 0.35, 0.08, 5]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
