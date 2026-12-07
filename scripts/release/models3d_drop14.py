"""3D-Cosmetics "Drop 14" (Launcher 0.6.62 / Boost 1.31.2): Tech-Set Mechatitan (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feather_spine, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples, strap_round

random.seed(2038)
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


STEEL = [(0, '1F2937'), (0.5, '4B5563'), (1, 'D1D5DB')]
NEON = '22D3EE'


def jet(m, p, r, L, flame=True):
    """Duese mit Flammenstrahl nach unten (+y)."""
    m.group(0.05, 1)
    m.lathe([(r * 0.7, -L * 0.5), (r, -L * 0.3), (r, L * 0.3), (r * 1.15, L * 0.5), (r * 0.8, L * 0.5)], lambda i, th: mix('374151', 'D1D5DB', light(th)), 14, 2, center=(p[0], p[2]), mod=lambda rr, y, th: (rr, y + p[1]))
    if flame:
        m.group(1, 1, 'flame', add(p, (0, L * 0.5, 0)), 0.1)
        m.blade([add(p, (0, L * 0.5, 0)), add(p, (0, L * 0.5 + 2.5, 0)), add(p, (0, L * 0.5 + 5.0, 0))], lambda u: r * 1.2 * (1 - u) ** 0.8 + 0.03, lambda u: r * (1 - u) + 0.03,
                lambda u: alpha(grad([(0, 'FFFFFF'), (0.3, '67E8F9'), (1, '3B82F6')], u), int(240 - 120 * u)))


m = wing('jetwing', (2, 6))
for i in range(6):
    t = i / 5
    p = lerp((2.4, 0.8, 2.8), (13.0, -9.0, 3.8), 1 - t)
    a = 40 - t * 90
    L = 18 - 6 * t
    sp = feather_spine(p[0], p[1], p[2] + 0.3 + i * 0.2, a, L, 2, 0.5, 4)
    m.group(0, 0)
    m.blade(sp, lambda u: 3.2 if u < 0.7 else max(0.03, 3.2 * (1 - (u - 0.7) / 0.3)), 0.9, lambda u: grad(STEEL, 0.2 + 0.6 * u), ridge=1.2, edge=0.75)
    m.group(1, 0, 'pulse')
    m.tube([add(x, (0, 0, -0.5)) for x in sp[1:4]], 0.12, NEON, 4, False)
m.group(0, 1)
m.tube([(1.2, 1.6, 2.5), (6.0, -4.4, 3.0), (13.0, -9.0, 3.8)], lambda t: 1.3 - 0.3 * t, lambda t, a: grad(STEEL, 0.3 + 0.4 * math.sin(a)), 10)
jet(m, (6.0, -2.6, 4.2), 1.1, 2.6)
jet(m, (11.5, -6.5, 4.6), 0.9, 2.2)

m = hat('antenna')
m.group(0.05, 1)
BAND = [(math.cos(t * math.pi) * 5.0, -6.0 - math.sin(t * math.pi) ** 0.5 * 3.2, 0) for t in [i / 16 for i in range(17)]]
m.tube(BAND, 0.45, lambda t, a: grad(STEEL, 0.4 + 0.4 * math.sin(a)), 8)
for s in (-1, 1):
    m.push((s * 5.1, -4.2, 0), rz=s * 90)
    m.lathe([(0, -0.7), (1.7, -0.6), (1.8, 0.4), (0, 0.6)], lambda i, th: mix('1F2937', '6B7280', light(th)), 16, 2)
    m.pop()
    m.group(1, 0, 'pulse')
    m.box(s * 5.75 - 0.1, -4.6, -0.6, 0.2, 0.8, 1.2, NEON)
    m.group(0.05, 1)
m.tube([(4.6, -8.2, 0), (5.6, -12.0, 0.4)], 0.15, '9CA3AF', 5)
m.group(1, 0, 'pulse')
m.ball((5.6, -12.4, 0.4), 0.45, 'EF4444', 8, 5)
m.group(0.1, 1)
m.push((-4.2, -10.6, 0.5), rz=35, rx=-20)
m.lathe([(0, 0), (1.8, -0.4), (2.4, -1.4), (2.2, -1.5), (0, -0.4)], lambda i, th: mix('9CA3AF', 'F3F4F6', light(th)), 18, 2)
m.tube([(0, -0.4, 0), (0, -2.0, 0)], 0.12, '6B7280', 4)
m.pop()

m = pet('robodog', (0.8, 2.0, 4))
m.group(0.05, 1)
m.box(-1.2, -0.8, -1.6, 2.4, 1.8, 3.4, '9CA3AF', 0.5, 'E5E7EB', '4B5563')
m.box(-1.0, -2.6, -3.0, 2.0, 1.8, 1.8, '9CA3AF', 0.5, 'E5E7EB', '4B5563')
m.group(1, 0, 'pulse')
m.box(-0.75, -2.0, -3.1, 1.5, 0.45, 0.15, NEON)
m.group(0.05, 1)
for s in (-1, 1):
    m.box(s * 0.7 - 0.25, -3.6, -2.4, 0.5, 1.1, 0.4, '6B7280', 0.1)
    for z in (-1.2, 1.4):
        m.group(0.05, 1, 'sway', at((s * 0.8, 1.0, z)), 18)
        m.box(s * 0.8 - 0.3, 1.0, z - 0.3, 0.6, 1.8, 0.6, '4B5563', 0.15)
m.group(0.05, 1, 'sway', at((0, -0.4, 1.8)), 30)
m.tube([(0, -0.4, 1.8), (0, -1.4, 2.6), (0, -2.0, 2.8)], 0.18, '6B7280', 5)
m.group(1, 0, 'pulse')
m.ball((0, -2.1, 2.85), 0.25, 'EF4444', 6, 4)

m = aura('hologrid')
mist(m, FEET - 0.05, 3, 12, lambda i, th: alpha(mix('0891B2', '67E8F9', 0.5 + 0.5 * math.sin(th * 16)), 190), 20, 0.9)
for y, R, sp in ((FEET - 1, 10.5, 60), (12, 10.8, -50), (0, 11.2, 40)):
    ring(m, y, R, 0.14, lambda a, b: alpha(mix(NEON, 'FFFFFF', 0.5 + 0.5 * math.sin(a * 20)), 220), 64, sp, 1, 1)
for k in range(16):
    a = TAU * k / 16
    m.group(1, 0, 'spin', (0, 0, 0), 25)
    for j in range(5):
        y = FEET - 3 - j * 5 - (k % 3) * 1.5
        m.box(11 * math.cos(a) - 0.12, y - 1.0, 11 * math.sin(a) - 0.12, 0.24, 1.0 + (j % 2) * 0.8, 0.24, alpha(NEON if j % 2 else '67E8F9', 210))

m = back('railgun')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '1F2937', 0.1)
diag(m, (-3.6, -4.0, Z + 1.2), (3.6, 14.0, Z + 1.2))
m.group(0.05, 1)
m.box(-1.0, 0, -1.0, 2.0, 15.0, 2.0, '4B5563', 0.4, 'D1D5DB', '1F2937')
m.box(-1.4, 5.0, -1.6, 2.8, 4.0, 1.0, '374151', 0.2)
for y in (2.0, 4.0, 10.0, 12.0):
    m.group(1, 0, 'pulse')
    m.push((0, y, 0))
    m.torus((0, 0, 0), 1.3, 0.25, NEON, 16, 5)
    m.pop()
m.group(1, 1, 'pulse')
m.ball((0, 15.2, 0), 0.8, 'E0F2FE', 8, 5)
m.pop()

m = face('robovisor')
m.group(0.1, 1)
m.box(-4.6, -5.4, F - 0.2, 9.2, 2.2, 0.6, '111827', 0.4)
m.group(1, 0, 'pulse')
for k in range(9):
    m.box(-3.9 + k * 0.85, -4.7, F - 0.32, 0.55, 0.8, 0.1, ('EF4444', 'F97316')[k % 2] if k in (3, 4, 5) else NEON)
strap_round(m, -4.3, 1.4, '374151', 4.75)

m = pet('toaster', (1.0, 1.4, 4))
m.group(0.05, 1)
m.box(-1.8, -1.0, -1.2, 3.6, 2.6, 2.4, 'D1D5DB', 0.6, 'F3F4F6', '9CA3AF')
eyes(m, -1.3, 0.2, 0.7, 0.22, '111827', False)
for x in (-0.8, 0.8):
    m.group(0, 0)
    m.box(x - 0.4, -1.05, -0.8, 0.8, 0.1, 1.6, '111827')
    m.group(0.1, 1, 'bob', at((x, -1.5, 0)), 0.8)
    m.box(x - 0.35, -2.2, -0.7, 0.7, 1.4, 1.4, 'D97706', 0.25, 'FBBF24', 'B45309')
m.group(0.1, 0)
m.box(1.8, -0.2, -0.2, 0.5, 0.3, 0.4, '111827')

m = hat('cone')
m.group(0.05, 1)
m.box(-5.2, -7.6, -5.2, 10.4, 0.7, 10.4, 'EA580C', 0.3)
m.lathe([(4.4, -8.2), (1.2, -17.0), (0.5, -17.2), (0, -17.2)], lambda i, th: 'EA580C', 24, 2)
m.group(0.4, 1)
for y0, r0, r1 in ((-10.6, 3.6, 3.15), (-13.6, 2.55, 2.1)):
    m.lathe([(r0 + 0.05, y0), (r1 + 0.05, y0 - 1.0)], 'F8FAFC', 24, 2, cap0=False, cap1=False)

m = back('boombox')
for s in (-1, 1): strap(m, s * 2.6, '111827')
m.group(0.05, 1)
m.box(-4.6, 2.0, Z + 0.2, 9.2, 5.4, 2.8, '1F2937', 0.5, '374151', '111827')
m.tube([(-3.4, 2.0, Z + 1.6), (-3.4, 0.6, Z + 1.6), (3.4, 0.6, Z + 1.6), (3.4, 2.0, Z + 1.6)], 0.3, '9CA3AF', 5)
for s in (-1, 1):
    m.push((s * 2.5, 4.7, Z + 3.0), rx=90)
    m.group(0.1, 1, 'pulse')
    m.lathe([(0, -0.1), (1.6, -0.1), (1.8, 0.1), (0, 0.2)], lambda i, th: mix('4B5563', '9CA3AF', 0.5 + 0.5 * math.cos(th * 6)), 18, 2)
    m.pop()
m.group(1, 0, 'pulse')
for k in range(5):
    m.box(-0.9 + k * 0.4, 3.0 + (k % 2) * 0.3, Z + 3.02, 0.25, 1.6 - (k % 3) * 0.4, 0.08, ('22D3EE', 'A855F7', 'F472B6')[k % 3])

GLIDE = {'jetwing': [3, 1.8, 0.0, 0.0, 3]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
