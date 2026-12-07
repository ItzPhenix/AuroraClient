"""3D-Cosmetics "Drop 2" (Launcher 0.6.50 / Boost 1.30): zwei neue Goettlich-Sets (Sturmgott, Shogun) und viele Einzelteile.
Konventionen je Slot wie in den Dateien models3d_wings/hats/pets/auras/backs/faces (siehe dort). gen_models3d.py haengt die
Modelle an die bestehenden Listen an (ORDER_* unten)."""
import random
from mesh3d import *
from models3d_wings import feathered, feather_spine, bat, lobe, polar, spark
from models3d_hats import around, band, star, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist, heart, plate_at
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples, strap_round, shell, oval

random.seed(2026)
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


def bolt(p0, p1, n=6, jit=0.9, seed=0):
    """Zickzack-Blitz von p0 nach p1."""
    r = random.Random(seed)
    out = []
    for i in range(n + 1):
        t = i / n
        q = lerp(p0, p1, t)
        if 0 < i < n: q = add(q, (r.uniform(-jit, jit), r.uniform(-jit * 0.3, jit * 0.3), r.uniform(-jit, jit) * 0.4))
        out.append(q)
    return out


def blossom(m, c, r, col='FBCFE8', core='FDE047', nrm=(0, 0, -1), res=(6, 4)):
    """Kirschbluete: fuenf Blaetter um einen Kern (in der Ebene senkrecht zu nrm)."""
    n = norm(nrm)
    u = norm(cross(n, (0, 1, 0) if abs(n[1]) < 0.9 else (1, 0, 0)))
    v = cross(n, u)
    for k in range(5):
        a = TAU * k / 5
        d = add(mul(u, math.cos(a)), mul(v, math.sin(a)))
        m.ball(add(c, mul(d, r * 0.75)), r * 0.62, lambda q, col=col: mix(col, 'FFFFFF', 0.3 + 0.3 * q[1]), res[0], res[1], (1, 1, 0.45))
    m.ball(add(c, mul(n, 0.1)), r * 0.3, core, 6, 4)


m = wing('storm', (6, 16))
arm = feathered(m, [(0, '0F172A'), (0.4, '1E293B'), (0.75, '334155'), (1, '93C5FD')], [(0, '111827'), (0.6, '273449'), (1, '60A5FA')],
                [(0, '1E293B'), (0.6, '334155'), (1, 'BFDBFE')], 1.06, True, (0.12, 0.12, 0.1), False, (3.6, 3.1, 2.5))
m.group(0.4, 1)
m.tube(arm, lambda t: 1.05 - 0.55 * t, lambda t, a: mix('0B1220', '60A5FA', 0.3 + 0.3 * math.sin(a)), 8)
for i, (a, L) in enumerate(((58, 24), (30, 27), (0, 25), (-30, 21), (-58, 16))):
    p = arm[min(len(arm) - 1, 4 + i * 6)]
    tip = add(p, (*polar(a, L * 0.9), 2.4))
    m.group(1, 0, 'pulse')
    m.tube(bolt(add(p, (0, 0, 0.9)), tip, 7, 1.1, i), lambda t: 0.3 * (1 - t) + 0.08, lambda t, b: mix('E0F2FE', '38BDF8', t), 4, False)
m.group(1, 0, 'pulse')
m.gem((arm[16][0], arm[16][1] - 0.1, arm[16][2] - 0.9), 1.0, 2.8, 'BAE6FD', 6)
for c in ((24, -25, 6), (31, -10, 7), (27, 6, 6), (15, -27, 5)):
    spark(m, c, 0.4, 'E0F2FE', 2.2)

m = wing('sakura', (6, 15))
arm = feathered(m, [(0, 'FFF1F7'), (0.45, 'FBCFE8'), (0.8, 'F472B6'), (1, 'BE185D')], [(0, 'FFFFFF'), (0.6, 'FCE7F3'), (1, 'F9A8D4')],
                [(0, 'FDF2F8'), (0.6, 'FFFFFF'), (1, 'FBCFE8')], 1.02, False, (0.28, 0.3, 0.34), False, (3.4, 3.0, 2.4))
m.group(0, 1)
m.tube(arm, lambda t: 1.0 - 0.5 * t, lambda t, a: mix('3B1A12', '7C4A3A', 0.5 + 0.5 * math.sin(a)), 8)
m.group(0.35, 1)
for k in range(9):
    p = arm[min(len(arm) - 1, 2 + k * 3)]
    blossom(m, add(p, (0, -0.6, 2.3)), 1.05 - 0.04 * k, ('FBCFE8', 'F9A8D4', 'FFFFFF')[k % 3], 'FDE047', (0, 0, 1))
for i, c in enumerate(((22, -18, 6), (28, -4, 7), (24, 10, 6), (14, -24, 5), (32, 4, 7))):
    m.group(0.4, 1, 'sway', c, 20 + i * 3)
    blossom(m, c, 0.75, 'FBCFE8', 'FDE68A', (0.3, 0.2, 1))

m = wing('void', (6, 16))
armp, cv = bat(m, ('05030C', '2A1050'), [(0, '0B0618'), (0.45, '1E0B3D'), (0.8, '3B0764'), (1, '6D28D9')], '120826', [(0, 'F5D0FE'), (0.5, 'C026D3'), (1, '6D28D9')], 1.08, 'C4B5FD')
for k in range(26):
    c = cv[k % 5]
    p = c[3 + (k * 7) % 6]
    q = add(p, (random.uniform(-2.5, -0.5), random.uniform(0.5, 3.5), 0.1))
    m.group(1, 0, 'pulse')
    m.gem(q, 0.16 + 0.12 * (k % 3), 0.5, ('FFFFFF', 'E9D5FF', 'A5F3FC')[k % 3], 4)
m.group(1, 0, 'pulse')
m.gem((12.0, -11.5, 1.9), 1.0, 2.8, 'D946EF', 6)
for c in ((24, -24, 6), (31, -9, 6.5), (27, 6, 6)):
    m.group(1, 0, 'spin', c, 50)
    m.torus(c, 1.2, 0.12, 'E879F9', 14, 4)
    m.group(1, 0, 'pulse')
    m.ball(c, 0.45, 'FDF4FF', 6, 4)

m = wing('cyber', (3, 8))
for i in range(8):
    t = i / 7
    p = lerp((2.0, 1.0, 2.8), (13.5, -9.6, 3.8), 1 - t)
    a = 52 - t * 116
    L = 21 - 8 * t + 3 * math.sin(t * math.pi)
    sp = feather_spine(p[0], p[1], p[2] + 0.3 + i * 0.18, a, L, 2, 0.5, 4)
    col = grad([(0, '0E7490'), (0.5, '7C3AED'), (1, 'DB2777')], t)
    m.group(0.5, 0)
    m.blade(sp, lambda u: 2.6 if u < 0.7 else max(0.03, 2.6 * (1 - (u - 0.7) / 0.3)), 0.35, lambda u, col=col: alpha(mix(col, 'FFFFFF', 0.15 * u), 150), ridge=1.0, edge=0.9)
    m.group(1, 0, 'pulse')
    m.tube([add(x, (0, 0, -0.25)) for x in sp], 0.16, lambda u, b, t=t: mix('22D3EE', 'F0ABFC', t), 4, False)
m.group(0, 1)
m.tube([(1.2, 1.6, 2.5), (6.0, -4.4, 3.0), (13.6, -9.8, 3.8)], lambda t: 1.1 - 0.3 * t, lambda t, a: mix('0F172A', '475569', 0.5 + 0.5 * math.sin(a)), 8)
m.group(1, 0, 'pulse')
for p in ((6.0, -4.4, 3.0), (13.6, -9.8, 3.8)):
    m.ball(add(p, (0, 0, -1.0)), 0.7, '22D3EE', 8, 5)
for i, c in enumerate(((24, -22, 6), (30, -8, 7), (25, 6, 6))):
    m.group(1, 0, 'spin', c, 80 - i * 20)
    m.box(c[0] - 0.6, c[1] - 0.6, c[2] - 0.6, 1.2, 1.2, 1.2, ('22D3EE', 'F0ABFC', 'A78BFA')[i], 0.2)

m = wing('bone', (6, 15))
armp, cv = bat(m, ('BFB6A0', 'F5F0E1'), [(0, '1E3A5F58'), (0.5, '0E749066'), (1, '1E3A5F58')], 'F5F0E1', None, 1.0, 'FFFFFF')
for k, c in enumerate(cv):
    e = c[-1]
    m.group(1, 1, 'flame', e, 0.14)
    m.blade([e, add(e, (0.2, -1.4, 0)), add(e, (0, -2.8, 0.1))], lambda t: 0.8 * (1 - t) + 0.05, 0.4, lambda t: alpha(mix('67E8F9', 'ECFEFF', t), int(230 - 80 * t)), side=(0, 0, 1))
m.group(1, 0, 'pulse')
m.gem((12.0, -11.5, 1.9), 0.9, 2.4, '22D3EE', 6)

GLIDE = {'storm': [30, 0.9, 0.3, 0.07, 6], 'sakura': [22, 0.75, 0.4, 0.08, 5], 'void': [32, 0.9, 0.3, 0.07, 6], 'cyber': [4, 1.5, 0.0, 0.0, 3], 'bone': [28, 1.0, 0.35, 0.06, 6]}

m = hat('kabuto')
LAQ = lambda i, th: mix('1A0508', '7F1D1D', (0.5 + 0.5 * math.cos(th - 0.9)) ** 1.5)
m.group(0, 1)
m.lathe([(4.85, -6.2), (5.2, -7.6), (5.1, -9.4), (4.3, -10.9), (2.6, -11.8), (0, -12.1)], LAQ, 40, 4)
for k in range(3):
    y = -6.4 + k * 1.3
    r = 5.4 + k * 0.6
    m.lathe([(r - 0.3, y - 0.2), (r + 0.4, y + 0.9), (r + 0.1, y + 1.2)], lambda i, th: mix('2A0A0E', '991B1B', 0.5 + 0.5 * math.cos(th)), 40, 4, a0=0.35, a1=math.pi - 0.35)
m.group(0.35, 1)
m.lathe([(5.22, -6.9), (5.32, -7.2), (5.22, -7.5)], 'D4A017', 40, 4)
for k in range(10):
    p, th = around(10, 5.25, -8.4, 4, 0.5)[k]
    m.ball(p, 0.26, 'FDE68A', 6, 4)
m.group(0.6, 1)
for s in (-1, 1):
    c = catmull([(s * 0.6, -9.4, -5.0), (s * 2.6, -11.2, -5.6), (s * 5.2, -14.6, -5.4), (s * 6.4, -18.6, -4.6), (s * 5.6, -21.4, -4.2)], 4)
    m.blade(c, lambda t: 1.3 * (1 - t) ** 0.7 + 0.06, 0.35, lambda t: grad([(0, 'B8860B'), (0.6, 'FDE047'), (1, 'FFFBEB')], t), side=(0, 0, -1))
m.group(1, 0, 'pulse')
m.push((0, -9.0, -5.4))
m.plate([(0, -1.6), (1.4, 0), (0, 1.6), (-1.4, 0)], -0.2, 0.4, 'FDE047', center=(0, 0), bev=0.1)
m.pop()

m = hat('witch')
m.group(0, 1)
m.lathe([(4.7, -7.7), (9.0, -7.9), (9.4, -8.3), (8.8, -8.6), (5.0, -8.5)], lambda i, th: mix('110A1F', '3B2A5C', light(th)), 44, 2.6,
        mod=lambda r, y, th: (r, y + (0.8 * math.sin(th * 2) if r > 7 else 0)))
spine = catmull([(0, -8.5, 0), (0, -12, 0.4), (0.3, -15.5, 1.2), (1.6, -18.6, 2.6), (4.2, -19.8, 3.8)], 6)
m.tube(spine, lambda t: 4.9 * (1 - t) ** 1.1 + 0.15, lambda t, a: mix('140B26', '4C3575', light(a) * (1 - t * 0.4)), 18)
m.group(0.2, 1)
m.lathe([(5.0, -8.6), (4.75, -10.0), (4.6, -10.2)], lambda i, th: mix('4C1D95', '8B5CF6', light(th)), 40, 2.6)
m.group(0.5, 0)
for a, b, w, h in ((-1.1, -10.1, 2.2, 0.35), (-1.1, -8.85, 2.2, 0.35), (-1.1, -10.1, 0.35, 1.6), (0.75, -10.1, 0.35, 1.6)):
    m.box(a, b, -5.2, w, h, 0.4, 'FDE047', 0.08)
for c in ((3.2, -14, -3.4), (-3.4, -12.6, -2.2), (2.0, -17.4, 3.0), (5.6, -18.6, 4.0)):
    spark(m, c, 0.26, 'E9D5FF', 1.1)
m.group(1, 0, 'pulse')
m.push((4.2, -20.6, 3.8))
m.plate(star(0, 0, 0.9), -0.1, 0.2, 'FDE047', center=(0, 0))
m.pop()

m = hat('jester')
m.group(0, 1)
m.lathe([(4.8, -6.4), (5.15, -8.0), (4.8, -9.6), (3.2, -10.6), (0, -10.9)], lambda i, th: mix('7C3AED' if math.cos(th) > 0 else 'DB2777', 'FFFFFF', 0.15 * light(th)), 48, 4)
for k, (d, col) in enumerate((((-1, 0, 0), 'DB2777'), ((0, 0, 1), 'FACC15'), ((1, 0, 0), '7C3AED'))):
    base = (d[0] * 2.4, -10.0, d[2] * 2.4)
    tip = (d[0] * 8.4, -13.6 + 3.2 * (k == 1), d[2] * 7.4)
    pts = catmull([base, add(lerp(base, tip, 0.5), (0, -3.6, 0)), tip], 6)
    m.group(0, 1, 'sway', base, 10)
    m.tube(pts, lambda t: 2.0 * (1 - t) + 0.2, lambda t, a, col=col: mix(col, 'FFFFFF', 0.12 * light(a)), 10)
    m.group(0.4, 1, 'sway', base, 10)
    m.ball(add(tip, (0, 0.9, 0)), 0.85, 'FDE047', 10, 6)
m.group(0.2, 1)
m.lathe([(5.0, -6.0), (5.6, -6.4), (5.0, -6.9)], lambda i, th: 'FACC15' if int(th / TAU * 16) % 2 else 'F8FAFC', 48, 4)

m = hat('mushroom')
m.group(0.05, 1)
m.lathe([(4.8, -7.0), (8.4, -8.0), (9.0, -9.2), (8.0, -11.2), (5.6, -13.0), (2.6, -13.9), (0, -14.1)], lambda i, th: mix('991B1B', 'EF4444', light(th) ** 0.8), 44, 2.2)
m.lathe([(4.8, -7.0), (8.4, -8.0), (8.3, -7.95), (4.75, -6.95)], 'F5E6C8', 44, 2.2)
m.group(0.1, 1)
for k in range(13):
    th = TAU * k / 13 + random.uniform(-0.2, 0.2)
    el = random.uniform(0.25, 1.15)
    r = 9.0 * math.cos(el * 0.9) * 0.92
    y = -9.2 - 4.6 * math.sin(el)
    m.ball((r * math.cos(th), y, r * math.sin(th)), random.uniform(0.6, 1.0), 'FFFBEB', 8, 5, (1, 0.5, 1))

m = hat('neonhorns')
for s in (-1, 1):
    c = catmull([(s * 2.6, -7.6, -0.8), (s * 4.4, -10.8, -1.6), (s * 7.4, -12.0, -0.6), (s * 8.6, -15.4, 0.8), (s * 7.2, -18.2, 1.2)], 6)
    m.group(0, 1)
    m.tube(c, lambda t: 1.3 * (1 - t) ** 0.8 + 0.12, lambda t, a: mix('0F0A1E', '3B2A5C', 0.5 + 0.5 * math.sin(a)), 10, False)
    m.group(1, 1, 'pulse')
    m.tube([add(p, (0, 0, -0.05)) for p in c], lambda t: 1.45 * (1 - t) ** 0.8 + 0.2, lambda t, a: alpha(mix('F0ABFC', '22D3EE', t), 110), 10, False)
    m.tube([(p[0], p[1], p[2]) for p in c[::2]], 0.14, lambda t, a: mix('FFFFFF', '67E8F9', t), 4, False)
for c in ((3.0, -16.4, -2.2), (-3.2, -15.0, 0.2), (0, -18.4, -1.0)):
    spark(m, c, 0.22, 'F5D0FE', 1.4)

m = pet('thunderbird', (1.2, 1.4, 6))
SB = [(0, '0F172A'), (0.5, '1E3A8A'), (1, '93C5FD')]
m.group(0.3, 1)
m.ball((0, 0, 0.4), 1.8, lambda n: grad(SB, 0.35 - 0.35 * n[1]), 14, 9, (1, 0.95, 1.3))
m.ball((0, -1.6, -1.8), 1.2, lambda n: grad(SB, 0.5 - 0.4 * n[1]), 12, 8)
m.group(0.6, 0)
m.shard((0, -1.5, -2.8), (0, -0.7, -4.0), 0.35, 'CA8A04', 'FDE047', 4)
eyes(m, -2.75, -1.9, 0.6, 0.26, 'E0F2FE', False, 1)
for s in (-1, 1):
    m.group(0.6, 0, 'sway', at((s * 1.3, -0.4, 0)), 24)
    for f in range(6):
        b = (s * 1.3, -0.4, 0.25 * f - 0.4)
        tip = (s * (5.2 - 0.4 * f), -2.8 + 0.9 * f, 1.0 + 0.3 * f)
        m.blade([b, lerp(b, tip, 0.5), tip], lambda t: 1.0 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.14, lambda t: grad(SB, 0.3 + 0.7 * t), side=(0, 0, 1))
    m.group(1, 0, 'pulse')
    m.tube(bolt((s * 1.6, -0.6, -0.2), (s * 5.6, -3.4, 0.9), 5, 0.6, 7 + s), 0.12, 'E0F2FE', 4, False)
m.group(1, 0, 'flame', at((0, 0.6, 2.2)), 0.12)
for k in range(3):
    m.tube(bolt((0, 0.6, 2.0), ((k - 1) * 1.6, 3.6, 5.0), 5, 0.5, 20 + k), lambda t: 0.25 * (1 - t) + 0.05, lambda t, a: mix('BAE6FD', 'FFFFFF', t), 4, False)
m.group(0.9, 1, 'pulse')
m.ball((0, 0, 0), 3.0, alpha('60A5FA', 34), 14, 8)

m = pet('kitsune', (1.1, 1.3, 4))
FX = lambda n: mix('FFFFFF', 'FCE7F3', 0.5 + 0.5 * n[1])
m.group(0.12, 1)
m.ball((0, 0.4, 0.6), 1.5, FX, 14, 8, (0.9, 0.85, 1.4))
m.ball((0, -1.2, -1.7), 1.2, FX, 12, 8, (1.05, 0.95, 1.05))
m.ball((0, -0.85, -2.85), 0.55, FX, 8, 5, (0.85, 0.65, 1.3))
m.group(0, 0)
m.ball((0, -0.95, -3.5), 0.2, '1F1F2E', 6, 4)
for s_ in (-1, 1):
    m.group(0.1, 0)
    m.blade([(s_ * 0.7, -2.1, -1.7), (s_ * 1.0, -3.0, -1.75), (s_ * 1.15, -3.9, -1.8)], lambda t: 0.75 * (1 - t) + 0.03, 0.3, 'FFFFFF', side=(0, 0, 1))
    m.group(0.4, 0)
    m.blade([(s_ * 0.75, -2.3, -1.85), (s_ * 1.0, -3.0, -1.9), (s_ * 1.1, -3.5, -1.92)], lambda t: 0.4 * (1 - t) + 0.02, 0.12, 'F472B6', side=(0, 0, 1))
    m.group(0, 0)
    m.ball((s_ * 0.5, -1.45, -2.75), 0.2, '1F1F2E', 6, 4, (1.3, 0.55, 0.5))
    m.group(0.7, 0, 'pulse')
    m.tube([(s_ * 0.25, -2.25, -2.3), (s_ * 0.8, -1.95, -2.4)], 0.08, 'DB2777', 4)
for k in range(3):
    a = (k - 1) * 0.55
    m.group(0.3, 1, 'sway', at((0, 0.6, 2.2)), 18 + k * 4)
    pts = catmull([(0, 0.6, 2.2), (math.sin(a) * 1.4, 0.0, 3.6), (math.sin(a) * 2.6, -1.6, 4.5), (math.sin(a) * 3.1, -3.4, 4.3)], 4)
    m.tube(pts, lambda t: 0.3 + 0.45 * math.sin(min(1, t * 0.85 + 0.1) * math.pi), lambda t, b: mix('FFFFFF', 'F472B6', max(0, t - 0.55) * 2.2), 9)
    m.group(1, 0, 'flame', at(pts[-1]), 0.14)
    m.blade([pts[-1], add(pts[-1], (0, -0.8, 0)), add(pts[-1], (0, -1.7, -0.1))], lambda t: 0.45 * (1 - t) + 0.04, 0.3, lambda t: alpha(mix('F9A8D4', 'FFFFFF', t), 220), side=(1, 0, 0))
for k in range(4):
    a = TAU * k / 4
    m.group(1, 0, 'spin', at((0, 0, 0)), 45)
    m.ball((3.4 * math.cos(a), -0.6 + 0.4 * math.sin(a * 2), 3.4 * math.sin(a)), 0.3, 'F0ABFC', 8, 5)

m = pet('axolotl', (1.0, 1.6, 6))
AX = lambda n: mix('FBCFE8', 'F9A8D4', 0.5 + 0.5 * n[1])
m.group(0.05, 1)
m.ball((0, 0.2, 0.8), 1.4, AX, 12, 8, (1, 0.8, 1.6))
m.ball((0, -0.2, -1.6), 1.45, AX, 12, 8, (1.15, 0.85, 1.0))
eyes(m, -2.9, -0.4, 1.05, 0.3, '1F1F2E')
m.group(0, 0)
m.tube([(-0.6, 0.4, -3.0), (0, 0.55, -3.05), (0.6, 0.4, -3.0)], 0.07, '9D174D', 4)
for s in (-1, 1):
    for k in range(3):
        b = (s * 1.4, -0.9 + k * 0.6, -1.4)
        m.group(0.5, 1, 'sway', at(b), 14)
        m.blade([b, add(b, (s * 1.0, -0.6 + 0.2 * k, 0.2)), add(b, (s * 1.8, -1.1 + 0.5 * k, 0.4))], lambda t: 0.55 * (1 - t) + 0.08, 0.3, lambda t: mix('EC4899', 'F472B6', t), side=(0, 0, 1))
    m.group(0.05, 1)
    m.ball((s * 1.1, 1.1, -0.6), 0.45, AX, 6, 4, (1, 0.6, 1.4))
    m.ball((s * 1.0, 1.0, 1.8), 0.4, AX, 6, 4, (1, 0.6, 1.4))
m.group(0.1, 1, 'sway', at((0, 0.2, 2.6)), 16)
m.blade(catmull([(0, 0.2, 2.4), (0, 0.1, 4.0), (0.4, -0.2, 5.4)], 4), lambda t: 1.1 * (1 - t) + 0.1, 0.25, lambda t: mix('F9A8D4', 'FCE7F3', t), side=(1, 0, 0))

m = pet('owl', (1.0, 1.2, 4))
OW = lambda n: mix('C2A27A', '6B4F2E', 0.5 + 0.5 * n[1])
m.group(0, 1)
m.ball((0, 0, 0), 2.2, OW, 14, 10, (1, 1.1, 0.95))
m.ball((0, 0.5, -1.5), 1.6, 'F5E6C8', 12, 8, (1, 1.05, 0.5))
for s in (-1, 1):
    m.group(0, 1)
    m.ball((s * 0.85, -0.9, -1.75), 0.8, 'FFFBEB', 10, 6, (1, 1, 0.45))
    m.group(0.5, 0)
    m.ball((s * 0.85, -0.9, -2.1), 0.48, 'F59E0B', 8, 5, (1, 1, 0.4))
    m.group(0, 0)
    m.ball((s * 0.85, -0.9, -2.3), 0.26, '111827', 6, 4, (1, 1, 0.4))
    m.group(0, 1)
    m.shard((s * 1.2, -1.8, -0.4), (s * 1.6, -3.4, -0.2), 0.45, '6B4F2E', 'A07A52', 4)
    m.group(0, 1, 'sway', at((s * 2.0, 0, 0)), 16)
    m.ball((s * 2.1, 0.4, 0.2), 0.9, OW, 8, 6, (0.4, 1.2, 1))
m.group(0, 0)
m.shard((0, -0.4, -2.0), (0, 0.4, -2.4), 0.3, 'CA8A04', 'FDE047', 4)

m = pet('koi', (1.1, 1.3, 8))
KC = lambda n: 'FFFFFF' if (math.sin(n[0] * 5 + n[2] * 3) > 0.2) else 'F97316'
m.group(0.1, 1)
m.ball((0, 0, 0), 1.3, KC, 14, 8, (0.9, 0.9, 2.2))
eyes(m, -2.4, -0.3, 0.7, 0.2, '111827')
for s in (-1, 1):
    m.group(0.15, 0, 'sway', at((s * 1.0, 0.4, -0.8)), 22)
    m.blade([(s * 1.0, 0.4, -0.8), (s * 2.2, 1.0, -0.2), (s * 2.6, 1.4, 0.6)], lambda t: 0.8 * math.sin(min(1, t + 0.15) * math.pi) + 0.05, 0.15, lambda t: alpha(mix('FDBA74', 'FFFFFF', t), 210), side=(0, 1, 0.2))
m.group(0.2, 0, 'sway', at((0, 0, 2.6)), 26)
for s in (-1, 1):
    m.blade(catmull([(0, 0, 2.6), (s * 1.0, -0.2, 3.8), (s * 2.2, 0.2, 5.0)], 3), lambda t: 1.1 * math.sin(min(1, t * 0.9 + 0.15) * math.pi) + 0.05, 0.12, lambda t: alpha(mix('F97316', 'FFEDD5', t), 215), side=(0, 1, 0))
m.group(0.15, 0)
m.blade(catmull([(0, -1.1, -0.8), (0, -1.9, 0.2), (0, -1.4, 1.4)], 3), lambda t: 0.7 * math.sin(min(1, t + 0.1) * math.pi) + 0.05, 0.12, alpha('FDBA74', 200), side=(1, 0, 0))
for k in range(5):
    m.group(0.6, 1, 'bob', at((k * 1.7, 0, k)), 1.6)
    m.ball((random.uniform(-1.5, 1.5), -2.4 - k * 0.8, -1.6 + random.uniform(-0.6, 0.6)), 0.25 + 0.08 * (k % 2), alpha('BAE6FD', 120), 8, 5)

m = pet('blackhole', (1.0, 0.9, 0))
m.group(0, 1)
m.ball((0, 0, 0), 1.6, '000000', 14, 10)
m.group(1, 1, 'spin', at((0, 0, 0)), 90)
m.push((0, 0, 0), rx=38, rz=14)
for k, (R, r, c0, c1) in enumerate(((2.3, 0.35, 'FFFBEB', 'FDE047'), (3.0, 0.45, 'FB923C', 'F97316'), (3.9, 0.4, 'DC2626', '7C2D12'))):
    m.torus((0, 0, 0), R, r, lambda a, b, c0=c0, c1=c1: alpha(mix(c0, c1, 0.5 + 0.5 * math.sin(a * 3)), 230), 40, 5, 2, 0)
m.pop()
m.group(1, 1, 'spin', at((0, 0, 0)), -30)
m.push((0, 0, 0), rx=90)
m.torus((0, 0, 0), 1.75, 0.18, 'FFF7D6', 32, 5)
m.pop()
m.group(0.9, 1, 'pulse')
m.ball((0, 0, 0), 2.6, alpha('7C3AED', 36), 14, 8)
for k in range(8):
    a = TAU * k / 8
    m.group(1, 0, 'spin', at((0, 0, 0)), 140)
    m.gem((5.0 * math.cos(a), 0.6 * math.sin(a * 3), 5.0 * math.sin(a)), 0.18, 0.8, ('FDE047', 'FFFFFF', 'C4B5FD')[k % 3], 4)

m = aura('tempest')
mist(m, FEET - 0.05, 4, 12, lambda i, th: alpha(mix('1E3A8A', '93C5FD', 0.5 + 0.5 * math.sin(th * 5)), 200), 50, 0.9)
for y, R, sp, tilt in ((FEET - 2, 11, 90, (0, 0)), (10, 12, -120, (10, -8)), (-2, 10, 140, (-12, 6))):
    ring(m, y, R, 0.2, lambda a, b: mix('3B82F6', 'F0F9FF', 0.5 + 0.5 * math.sin(a * 11)), 54, sp, 1, 0, tilt)
for k in range(8):
    a = TAU * k / 8
    m.group(1, 0, 'spin', (0, 0, 0), 40)
    pts = bolt((11 * math.cos(a), FEET - 0.5, 11 * math.sin(a)), (10 * math.cos(a + 0.3), -10, 10 * math.sin(a + 0.3)), 9, 1.3, 50 + k)
    m.tube(pts, lambda t: 0.22, lambda t, b: mix('FFFFFF', '7DD3FC', 0.5 + 0.5 * math.sin(t * 9)), 4, False)
for k in range(14):
    a = TAU * k / 14
    m.group(1, 0, 'bob', (k * 2.1, 0, k), 2.2)
    m.gem((8 * math.cos(a), FEET - 3 - 22 * (k % 5) / 4, 8 * math.sin(a)), 0.3, 1.0, 'E0F2FE', 4)

m = aura('sakura')
mist(m, FEET - 0.05, 6, 11, lambda i, th: alpha(mix('F9A8D4', 'FBCFE8', 0.5 + 0.5 * math.sin(th * 4)), 170), 18, 0.7)
for k in range(30):
    t = k / 30
    a = TAU * t * 2.6
    R = 10 - 3 * t
    p = (R * math.cos(a), FEET - 1 - 30 * t, R * math.sin(a))
    m.group(0.45, 1, 'spin', (0, 0, 0), 26)
    blossom(m, p, 0.7 + 0.2 * (k % 3), ('FBCFE8', 'F9A8D4', 'FFFFFF')[k % 3], 'FDE68A', (math.cos(a), 0.6, math.sin(a)), (5, 3))
for k in range(8):
    a = TAU * k / 8 + 0.2
    m.group(0.4, 1, 'bob', (k * 1.9, 0, k), 1.4)
    blossom(m, (12 * math.cos(a), FEET - 2.5 - (k % 3) * 1.5, 12 * math.sin(a)), 0.8, ('FBCFE8', 'FFFFFF')[k % 2], 'FDE68A', (math.cos(a), 0.8, math.sin(a)), (5, 3))

m = aura('matrix')
mist(m, FEET - 0.05, 6, 11, alpha('22C55E', 150), 10, 0.8)
for k in range(18):
    a = TAU * k / 18
    R = 10.5 + (k % 2)
    m.group(1, 0, 'spin', (0, 0, 0), 14)
    for j in range(9):
        y = FEET - 2 - j * 3.3 - (k * 1.7) % 3
        b = 255 - j * 24
        col = 'DCFCE7' if j == 0 else ('4ADE80' if j % 3 else '16A34A')
        m.box(R * math.cos(a) - 0.45, y - 0.9, R * math.sin(a) - 0.45, 0.9, 1.8 - 0.6 * (j % 2), 0.9, alpha(col, b))

m = aura('bubbles')
for k in range(18):
    a = TAU * k / 18 + random.uniform(-0.2, 0.2)
    R = random.uniform(6, 11)
    y = FEET - 2 - random.uniform(0, 28)
    r = random.uniform(0.6, 1.5)
    m.group(0.5, 1, 'bob', (k * 1.3, 0, k), 1.2 + 0.2 * (k % 4))
    m.ball((R * math.cos(a), y, R * math.sin(a)), r, lambda n: alpha(mix('A5F3FC', 'F0ABFC', 0.5 + 0.5 * n[0]), 70), 10, 6)
    m.ball((R * math.cos(a) - r * 0.35, y - r * 0.35, R * math.sin(a) - r * 0.35), r * 0.2, 'FFFFFF', 4, 3)

m = aura('shadow')
mist(m, FEET - 0.05, 0, 11, lambda i, th: alpha(mix('0B0613', '3B0764', 0.5 + 0.5 * math.sin(th * 3)), 210), 20, 0.5)
for k in range(18):
    a = TAU * k / 18
    b = (9.5 * math.cos(a), FEET, 9.5 * math.sin(a))
    h = 5 + 3 * (k % 3)
    m.group(0.8, 1, 'flame', b, 0.16)
    m.blade([b, add(b, (0, -h * 0.5, 0)), add(b, (0.6 * math.sin(k), -h, 0.6 * math.cos(k)))], lambda u: 1.8 * (1 - u) ** 0.8 + 0.05, 0.6,
            lambda u: alpha(grad([(0, '05030A'), (0.4, '4C1D95'), (0.85, 'A855F7'), (1, 'F5D0FE')], u), int(240 - 110 * u)), side=(math.cos(a), 0, math.sin(a)))
for k in range(10):
    a = TAU * k / 10
    m.group(1, 0, 'bob', (k * 2.7, 0, k), 2.0)
    m.gem((7 * math.cos(a), FEET - 8 - 12 * (k % 4) / 3, 7 * math.sin(a)), 0.3, 1.0, 'E879F9', 4)

m = back('stormhammer')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '1E293B', 0.1)
diag(m, (3.8, 13.5, Z + 1.0), (-3.0, -2.0, Z + 1.0))
m.group(0, 1)
m.tube([(0, 0, 0), (0, 6, 0), (0, 13, 0)], 0.5, lambda t, a: mix('3F2A1A', '8B5A2B', 0.5 + 0.5 * math.cos(a) * (0.6 if int(t * 20) % 2 else 1)), 8)
m.group(0.3, 1)
m.ball((0, -0.4, 0), 0.75, 'CBD5E1', 8, 5)
m.group(0, 0)
m.box(-3.4, 12.6, -2.0, 6.8, 4.4, 4.0, '64748B', 0.5, '94A3B8', '475569')
m.box(-3.8, 12.2, -2.3, 0.6, 5.2, 4.6, '334155', 0.2)
m.box(3.2, 12.2, -2.3, 0.6, 5.2, 4.6, '334155', 0.2)
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.box(-1.6, 13.8, s * 2.05 - 0.1, 3.2, 0.3, 0.2, '7DD3FC')
    m.box(-0.15, 13.4, s * 2.05 - 0.1, 0.3, 2.6, 0.2, '7DD3FC')
m.group(1, 0, 'flame', (0, 14.6, 0), 0.1)
for k in range(4):
    a = TAU * k / 4 + 0.4
    m.tube(bolt((0, 14.8, 0), (5.2 * math.cos(a), 14.8 + random.uniform(-3, 3), 5.2 * math.sin(a)), 5, 0.6, 90 + k), 0.13, 'E0F2FE', 4, False)
m.pop()

m = back('shogun')
for s in (-1, 1): strap(m, s * 2.6, '7F1D1D')
m.group(0, 1)
m.tube([(0, 6, Z + 1.0), (0, -6, Z + 1.0), (0, -19, Z + 1.0)], 0.28, '1C1917', 6)
m.group(0.25, 0, 'sway', (0, -6, Z + 1.0), 5)
rows = [[(x, y, Z + 1.0) for x in (0.3, 2.8, 5.3, 7.8)] for y in (-18.4, -14.4, -10.4, -6.4)]
m.sheet(rows, [[mix('F5F5F4', 'FFFBEB', (x + y) % 1) for x in (0.3, 2.8, 5.3, 7.8)] for y in (-18.4, -14.4, -10.4, -6.4)], 0.2, (0, 0, 1))
m.group(0.6, 0, 'sway', (0, -6, Z + 1.0), 5)
SUN = [(1.6 * math.cos(TAU * k / 24), 1.6 * math.sin(TAU * k / 24)) for k in range(24)]
m.push((4.05, -12.4, Z + 1.12))
m.plate(SUN, 0, 0.12, 'DC2626')
m.pop()
m.push((4.05, -12.4, Z + 0.76))
m.plate(SUN, 0, 0.12, 'DC2626')
m.pop()
diag(m, (-4.2, -4.0, Z + 1.6), (3.8, 14.0, Z + 1.6))
m.group(0, 1)
m.tube([(0, 0, 0), (0, 4.2, 0)], 0.45, lambda t, a: '1C1917' if int(t * 14) % 2 else '7F1D1D', 6)
m.group(0.3, 0)
m.lathe([(0, -0.2), (1.2, -0.15), (1.25, 0.15), (0, 0.2)], 'D4A017', 16, 2, center=(0, 0), mod=lambda r, y, th: (r, y + 4.4))
m.group(0, 1)
m.tube([(0, 4.8, 0), (0, 10, 0), (0.2, 15.5, 0), (0.7, 18.5, 0)], lambda t: 0.6 - 0.15 * t, lambda t, a: mix('0C0A09', '44403C', 0.5 + 0.5 * math.cos(a)), 8)
m.pop()

m = back('rocket')
for s in (-1, 1): strap(m, s * 2.6, '374151')
m.group(0, 1)
m.lathe([(0, -4.2), (1.4, -3.0), (2.3, -0.8), (2.5, 3.5), (2.2, 7.6), (1.4, 8.4)], lambda i, th: mix('B91C1C', 'EF4444', light(th)) if i < 2 or i > 3 else mix('D1D5DB', 'FFFFFF', light(th)), 24, 2, center=(0, Z + 2.8), mod=lambda r, y, th: (r, y + 2.0))
m.group(0.4, 0)
m.push((0, 2.4, Z + 5.25), rx=90)
m.torus((0, 0, 0), 0.95, 0.2, 'FBBF24', 16, 5)
m.pop()
m.group(0.5, 1)
m.ball((0, 2.4, Z + 5.2), 0.8, '38BDF8', 10, 6, (1, 1, 0.4))
m.group(0, 0)
for k in range(3):
    a = TAU * k / 3 + math.pi / 2
    d = (math.cos(a), 0, math.sin(a))
    b = (d[0] * 2.3, 6.0, Z + 2.8 + d[2] * 2.3)
    m.blade([b, add(b, (d[0] * 1.6, 2.0, d[2] * 1.6)), add(b, (d[0] * 1.9, 4.0, d[2] * 1.9))], lambda t: 1.6 * (1 - t) + 0.1, 0.35, 'DC2626', side=(-d[2], 0, d[0]))
m.group(1, 1, 'flame', (0, 10.5, Z + 2.8), 0.08)
m.blade([(0, 10.4, Z + 2.8), (0, 13.0, Z + 2.9), (0, 16.0, Z + 3.1), (0, 19.5, Z + 3.3)], lambda u: 1.8 * (1 - u) ** 0.7 + 0.03, lambda u: 1.6 * (1 - u) + 0.03,
        lambda u: alpha(grad([(0, 'FFFBEB'), (0.25, 'FDE047'), (0.6, 'F97316'), (1, 'DC2626')], u), int(245 - 100 * u)))

m = back('cybercore')
for s in (-1, 1): strap(m, s * 2.6, '111827')
m.group(0, 1)
m.box(-3.4, 1.2, Z, 6.8, 9.0, 1.6, '111827', 0.5, '1F2937', '0B0F19')
m.group(1, 0, 'pulse')
for k in range(4):
    m.box(-2.8 + k * 1.6, 9.0, Z + 1.55, 0.8, 0.4, 0.15, ('22D3EE', 'A855F7', '22D3EE', 'F472B6')[k])
CC = (0, 5.4, Z + 4.4)
m.group(1, 1, 'pulse')
m.ball(CC, 1.5, lambda n: mix('FFFFFF', '67E8F9', 0.5 + 0.5 * n[1]), 14, 9)
m.group(0.9, 1)
m.ball(CC, 2.4, alpha('22D3EE', 60), 14, 9)
for k, (R, sp, rx, rz, col) in enumerate(((3.2, 120, 90, 0, '22D3EE'), (3.9, -90, 30, 50, 'A855F7'), (4.6, 70, 70, -40, 'F472B6'))):
    m.group(1, 1, 'spin' if k == 0 else 'roll', CC, sp)
    m.push(CC, rx=rx, rz=rz)
    m.torus((0, 0, 0), R, 0.16, col, 40, 5)
    m.gem((R, 0, 0), 0.35, 1.0, 'FFFFFF', 4, rz=90)
    m.pop()
m.group(0, 1)
for s in (-1, 1):
    m.tube([(s * 2.2, 5.4, Z + 1.6), (s * 2.0, 5.4, Z + 3.0), (s * 1.2, 5.4, Z + 4.0)], 0.3, '374151', 6)

m = back('teddy')
for s in (-1, 1): strap(m, s * 2.6, '7C2D12')
TB = lambda n: mix('C08457', '8B5A2B', 0.5 + 0.5 * n[1])
m.group(0, 1)
m.ball((0, 7.6, Z + 2.2), 3.0, TB, 14, 9, (1, 1.1, 0.75))
m.ball((0, 2.6, Z + 2.2), 2.6, TB, 14, 9, (1.05, 1, 0.8))
for s in (-1, 1):
    m.ball((s * 1.9, 0.2, Z + 2.0), 1.0, TB, 8, 6)
    m.ball((s * 2.7, 6.8, Z + 2.2), 1.0, TB, 8, 6, (1, 1.2, 0.9))
    m.ball((s * 1.8, 10.6, Z + 2.4), 0.95, TB, 8, 6)
m.ball((0, 3.4, Z + 4.0), 1.0, 'E7C9A9', 8, 6, (1, 0.85, 0.6))
m.group(0, 0)
m.ball((0, 3.0, Z + 4.55), 0.35, '1C1917', 6, 4)
for s in (-1, 1):
    m.ball((s * 0.9, 2.0, Z + 4.1), 0.3, '1C1917', 6, 4)
m.group(0.4, 0)
m.ball((0, 5.2, Z + 4.1), 0.45, 'EF4444', 6, 4, (1.6, 0.8, 0.5))

m = face('kitsune')
WH = lambda i, th: mix('E2E8F0', 'FFFFFF', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.2)
m.group(0.05, 1)
m.lathe([(0, -8.0), (2.8, -7.6), (4.2, -6.0), (4.2, -4.0), (3.2, -2.4), (1.6, -1.4), (0, -1.1)], WH, 28, 2, center=(0, -3.6), mod=shell())
m.group(0.05, 1)
m.tube(catmull([(0, -3.6, F - 0.6), (0, -2.6, F - 2.0), (0, -1.6, F - 2.8)], 4), lambda t: 1.4 * (1 - t) + 0.45, lambda t, a: mix('FFFFFF', 'E2E8F0', 0.5 + 0.5 * math.sin(a)), 10)
m.group(0, 0)
m.ball((0, -1.55, F - 3.05), 0.35, '111827', 6, 4)
for s in (-1, 1):
    m.group(0.05, 1)
    m.shard((s * 2.4, -7.4, F + 0.6), (s * 3.6, -11.2, F + 0.6), 1.1, 'FFFFFF', 'F1F5F9', 4)
    m.group(0.3, 0)
    m.shard((s * 2.4, -7.6, F + 0.2), (s * 3.4, -10.4, F + 0.2), 0.6, 'DC2626', 'F87171', 4)
    m.group(0, 0)
    m.push((s * 1.7, -4.6, F - 0.65))
    m.plate([(-1.1 * s, 0.3), (1.2 * s, -0.5), (0.4 * s, 0.4)], -0.1, 0.2, '111827')
    m.pop()
    m.group(0.6, 0)
    for k in range(3):
        m.tube([(s * (1.2 + 0.5 * k), -3.6 + 0.4 * k, F - 0.95), (s * (2.8 + 0.4 * k), -3.2 + 0.5 * k, F - 0.55)], 0.13, 'DC2626', 4)
    m.tube(catmull([(s * 0.7, -6.4, F - 0.9), (s * 1.8, -6.9, F - 0.75), (s * 3.0, -6.4, F - 0.4)], 3), 0.16, 'DC2626', 4)
m.group(0.9, 0, 'pulse')
m.ball((0, -6.6, F - 1.0), 0.35, 'F43F5E', 6, 4)
m.group(0, 0)
for s in (-1, 1):
    m.tube([(s * 3.9, -4.6, F + 0.6), (s * 4.75, -4.6, -2.0)], 0.15, 'DC2626', 4)

m = face('tempest')
ST = lambda i, th: mix('1E293B', '94A3B8', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.4)
m.group(0, 1)
m.lathe([(0, -8.0), (2.8, -7.8), (4.3, -6.4), (4.4, -4.2), (3.9, -2.8), (2.2, -2.2), (0, -2.1)], ST, 28, 2, center=(0, -3.6), mod=shell())
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.push((s * 1.8, -4.6, F - 0.75))
    m.plate([(-1.4 * s, -0.1), (1.3 * s, -0.5), (1.4 * s, 0.25), (-0.8 * s, 0.4)], -0.1, 0.2, 'BAE6FD')
    m.pop()
m.group(1, 0, 'pulse')
m.tube(bolt((0, -7.6, F - 0.85), (0, -5.4, F - 0.95), 4, 0.5, 33), 0.15, 'E0F2FE', 4, False)
for s in (-1, 1):
    m.group(0.3, 0)
    for f in range(4):
        b = (s * 3.8, -5.6 + f * 0.5, F + 0.4)
        tip = (s * (6.8 - 0.5 * f), -9.4 + f * 1.6, F + 1.6 + 0.4 * f)
        m.blade([b, lerp(b, tip, 0.5), tip], lambda t: 0.8 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.14, lambda t: mix('CBD5E1', 'F8FAFC', t), side=(0, 0, -1))
m.group(0, 0)
temples(m, -4.6, '334155')

m = face('hearts')
for s in (-1, 1):
    m.group(0.6, 0)
    m.push((s * 2.0, -4.3, F - 0.1))
    m.plate(heart(0, 0, 2.0), -0.1, 0.35, alpha('F43F5E', 220), center=(0, -0.1), bev=0.1, edge=hx('BE123C'))
    m.pop()
    m.group(1, 0)
    m.ball((s * 2.0 - 0.6, -4.9, F - 0.35), 0.22, 'FFFFFF', 4, 3)
m.group(0, 0)
m.box(-0.6, -4.6, F - 0.05, 1.2, 0.35, 0.3, 'BE123C', 0.05)
temples(m, -4.4, 'BE123C')

m = face('skull')
BN = lambda i, th: mix('A8A29E', 'F5F5F4', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.1)
m.group(0, 1)
m.lathe([(0, -8.0), (2.9, -7.7), (4.3, -6.0), (4.2, -3.6), (3.2, -1.8), (1.6, -0.6), (0, -0.4)], BN, 28, 2, center=(0, -3.6), mod=shell())
m.group(0, 0)
for s in (-1, 1):
    m.push((s * 1.7, -4.6, F - 0.85))
    m.plate(oval(0, 0, 1.15, 1.0, 18, 0.9), -0.1, 0.2, '0C0A09')
    m.pop()
    m.group(1, 0, 'pulse')
    m.ball((s * 1.7, -4.5, F - 1.0), 0.28, '4ADE80', 6, 4)
    m.group(0, 0)
m.push((0, -2.9, F - 0.95))
m.plate([(0, -0.7), (0.55, 0.3), (-0.55, 0.3)], -0.1, 0.2, '0C0A09')
m.pop()
for k in range(6):
    m.box(-2.1 + k * 0.72, -1.7, F - 0.75, 0.55, 0.9, 0.2, 'FAFAF9', 0.08)
    m.box(-2.1 + k * 0.72, -1.7, F - 0.6, 0.06, 0.9, 0.1, '44403C')

m = face('bandana')
def _bandana_col(i, th):
    return hx('FEF2F2') if (int((th + 6) * 7) % 3 == 0 and i in (1, 2)) else mix('991B1B', 'DC2626', 0.5 + 0.5 * math.cos(th + 1.57))
m.group(0, 1)
m.lathe([(4.76, -3.6), (4.98, -2.6), (4.96, -1.4), (4.8, -0.4)], _bandana_col, 48, 4, cap0=False, cap1=False,
        mod=lambda r, y, th: (r, y + (1.3 * max(0.0, -math.sin(th)) ** 2 if y > -1.0 else 0)))
m.group(0, 1, 'sway', (0, -3.0, 4.8), 8)
for s_ in (-1, 1):
    m.blade([(s_ * 0.4, -3.0, 4.95), (s_ * 1.3, -1.8, 6.0), (s_ * 1.7, -0.4, 6.7)], lambda t: 1.0 * (1 - t) + 0.2, 0.3, 'B91C1C', side=(0, 0, 1))
m.ball((0, -3.0, 5.0), 0.55, 'B91C1C', 8, 5)

ORDER_W = list(WINGS)
ORDER_H = list(HATS)
ORDER_PET = list(PETS)
ORDER_AURA = list(AURAS)
ORDER_BACK = list(BACKS)
ORDER_FACE = list(FACES)
