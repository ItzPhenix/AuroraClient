import random
from mesh3d import *
from models3d_wings import feathered, feather_spine, bat, lobe, polar, spark
from models3d_hats import around, light, star
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, strap_round, oval

random.seed(2039)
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


SOUL = [(0, 'F0FDFA'), (0.3, '5EEAD4'), (0.65, '14B8A6'), (1, '134E4A')]
BONE = [(0, 'FAF5E4'), (0.6, 'D6CBAE'), (1, '8C7F63')]
SILVER = [(0, 'FFFFFF'), (0.45, 'DDE6F7'), (1, '7C8DB5')]
MOON = [(0, 'FFFBEB'), (0.5, 'FDE9B0'), (1, 'C9A24B')]
STEEL = [(0, 'F8FAFC'), (0.5, 'B6C2D4'), (1, '4B5A70')]
GOLD = [(0, 'FFF3C4'), (0.45, 'F2C14E'), (1, '8A5A14')]


def soulfire(m, p, h, w, k=0, a=0.16, base=(0, 0, 0)):
    m.group(1, 1, 'flame', add(base, p), a)
    for j, (s, o) in enumerate(((1.0, 235), (0.62, 250))):
        cols = [(0, 'CCFBF1'), (0.4, '2DD4BF'), (1, '0F766E')] if j == 0 else [(0, 'FFFFFF'), (0.6, 'CCFBF1'), (1, '5EEAD4')]
        sp = catmull([p, add(p, (0.18 * h * math.sin(k), -h * 0.4 * s, 0.05 * h)), add(p, (-0.14 * h * math.sin(k + 1), -h * s, -0.03 * h))], 4)
        for side in ((0, 0, 1), (1, 0, 0)):
            m.blade(sp, lambda t, s=s: w * s * math.sin(min(1, 0.32 + t * 0.68) * math.pi) ** 0.8 + 0.03, w * 0.25 * s, lambda t, cols=cols, o=o: alpha(grad(cols, t), int(o * (1 - 0.6 * t))), side=side)


def skull(m, c, r, cols=BONE, glow='5EEAD4', jaw=True):
    m.push(c)
    m.group(0.08, 1)
    m.ball((0, 0, 0), r, lambda n: grad(cols, 0.35 + 0.5 * n[1]), 14, 9, (0.92, 0.95, 1.05))
    m.box(-r * 0.62, r * 0.3, -r * 0.95, r * 1.24, r * 0.62, r * 1.1, grad(cols, 0.4), r * 0.18)
    if jaw: m.box(-r * 0.5, r * 0.98, -r * 0.82, r * 1.0, r * 0.32, r * 0.8, grad(cols, 0.6), r * 0.12)
    m.group(0, 0)
    for s in (-1, 1): m.ball((s * r * 0.4, r * 0.02, -r * 0.86), r * 0.31, '0A0F14', 10, 6, (1, 1.05, 0.5))
    m.quad([(0, r * 0.25, -r * 1.02), (-r * 0.13, r * 0.5, -r * 1.0), (r * 0.13, r * 0.5, -r * 1.0)], '14181C', (0, 0, -1))
    for k in range(5): m.box(-r * 0.42 + k * r * 0.19, r * 0.66, -r * 0.99, r * 0.05, r * 0.26, r * 0.06, '3A3426')
    m.group(1, 0, 'pulse')
    for s in (-1, 1): m.ball((s * r * 0.4, r * 0.04, -r * 1.0), r * 0.14, glow, 8, 5)
    m.pop()


def crescent(R, k=0.62, n=22, a0=-150, a1=150, off=0.42):
    outer, inner = [], []
    for i in range(n + 1):
        t = i / n
        a = math.radians(a0 + (a1 - a0) * t)
        w = math.sin(t * math.pi) ** 0.8
        outer.append((R * math.cos(a), R * math.sin(a)))
        inner.append(((R - R * off * w) * math.cos(a), (R - R * off * w) * math.sin(a)))
    return outer, inner


def moon(m, c, R, d, cols=MOON, off=0.42, a0=-150, a1=150, rz=0, ry=0, rx=0, n=22):
    outer, inner = crescent(R, 0.6, n, a0, a1, off)
    m.push(c, rz=rz, ry=ry, rx=rx)
    for i in range(n):
        oa, ob, ia, ib = outer[i], outer[i + 1], inner[i], inner[i + 1]
        ma, mb_ = lerp((*oa, 0), (*ia, 0), 0.5), lerp((*ob, 0), (*ib, 0), 0.5)
        t = i / n
        co, cr, ci = grad(cols, 0.55 + 0.2 * math.sin(t * 9)), grad(cols, 0.02), grad(cols, 0.85)
        for s in (-1, 1):
            A, B = (ma[0], ma[1], s * d / 2), (mb_[0], mb_[1], s * d / 2)
            m.quad([(*oa, 0), (*ob, 0), B, A], [co, co, cr, cr], (0, 0, s))
            m.quad([(*ia, 0), (*ib, 0), B, A], [ci, ci, cr, cr], (0, 0, s))
    m.pop()


def sword(m, p, ang, L, w, z=0.0, glow='FDE68A', steel=STEEL, gold=GOLD, bob=0.5, rune=True, grip=True, clear=False):
    d2 = (math.cos(math.radians(ang)), -math.sin(math.radians(ang)), 0)
    n2 = (-d2[1], d2[0], 0)
    def P(u, v, q=0): return add(p, add(add(mul(d2, u), mul(n2, v)), (0, 0, z + q)))
    an = ('bob', p, bob) if bob else (None, None, None)
    m.group(0.22, 0, *an)
    prof = [(0.0, 0.86), (0.08, 1.0), (0.62, 0.86), (0.84, 0.72), (1.0, 0.0)]
    th = w * 0.2
    f = w * 0.17
    for (u0, k0), (u1, k1) in zip(prof, prof[1:]):
        U0, U1 = u0 * L, u1 * L
        for s in (-1, 1):
            for q in (-1, 1):
                a, b = P(U0, s * w / 2 * k0), P(U1, s * w / 2 * k1)
                c, d = P(U1, s * f * min(1, k1 * 2), q * th), P(U0, s * f, q * th)
                k = (0.02 if s * q > 0 else 0.42) + 0.16 * u0
                ea, eb = grad(steel, max(0, k - 0.02)), grad(steel, min(1, k + 0.22))
                if clear: ea, eb = alpha(ea, 200), alpha(eb, 150)
                m.quad([a, b, c, d], [ea, ea, eb, eb], (n2[0] * s * 0.5, n2[1] * s * 0.5, q))
        for q in (-1, 1):
            m.quad([P(U0, -f, q * th), P(U1, -f * min(1, k1 * 2), q * th), P(U1, f * min(1, k1 * 2), q * th), P(U0, f, q * th)], grad(steel, 0.62), (0, 0, q))
    if rune:
        m.group(1, 0, *an)
        for q in (-1, 1):
            m.quad([P(L * 0.03, -f * 0.5, q * (th + 0.04)), P(L * 0.8, -f * 0.22, q * (th + 0.04)), P(L * 0.8, f * 0.22, q * (th + 0.04)), P(L * 0.03, f * 0.5, q * (th + 0.04))], [glow, 'FFFFFF', 'FFFFFF', glow], (0, 0, q))
            for k in range(3):
                u = L * (0.16 + k * 0.17)
                e = f * 1.9
                m.quad([P(u - e, 0, q * (th + 0.06)), P(u, -e * 0.62, q * (th + 0.06)), P(u + e, 0, q * (th + 0.06)), P(u, e * 0.62, q * (th + 0.06))], glow, (0, 0, q))
    m.group(0.3, 1, *an)
    guard = [P(-0.05 * w - 0.5 * abs(v) ** 1.6 * w * 0.35, v * w * 1.25) for v in (-1, -0.6, -0.25, 0, 0.25, 0.6, 1)]
    m.tube(guard, lambda t: w * (0.16 + 0.12 * math.sin(t * math.pi)), lambda t, a: grad(gold, 0.45 - 0.45 * math.sin(a)), 7)
    for v in (-1, 1): m.ball(P(-0.05 * w - 0.175 * w, v * w * 1.25), w * 0.21, grad(gold, 0.15), 7, 5)
    if grip:
        m.tube([P(-0.1 * w, 0), P(-1.35 * w, 0)], lambda t: w * (0.15 + 0.02 * math.sin(t * 22)), lambda t, a: mix('2A1530', '6D3A5E', 0.5 + 0.5 * math.sin(t * 24 + a)), 7)
        m.ball(P(-1.5 * w, 0), w * 0.25, grad(gold, 0.2), 8, 5)
    m.group(1, 0, *an)
    m.gem(P(-0.08 * w, 0, -w * 0.3), w * 0.19, w * 0.5, glow, 6)
    m.gem(P(-0.08 * w, 0, w * 0.3), w * 0.19, w * 0.5, glow, 6)


m = wing('soulwing', (6, 16))
armp, cv = bat(m, ('2B2A33', 'E7DFC8'), [(0, '0B1F20F0'), (0.45, '0F4F4CB8'), (0.8, '14B8A688'), (1, '99F6E470')], 'D6CBAE', [(0, 'CCFBF1'), (0.5, '2DD4BF'), (1, '115E59')], 1.12, 'F5F0E1')
for k, c in enumerate(cv[:5]):
    for u in (0.35, 0.6, 0.85):
        p = c[min(len(c) - 1, round(u * (len(c) - 1)))]
        m.group(0.1, 1)
        m.ball(p, 0.62 - 0.22 * u, lambda n: grad(BONE, 0.4 + 0.4 * n[1]), 8, 5)
    e = c[-1]
    d = norm(sub(e, c[-3]))
    m.group(1, 1, 'flame', e, 0.12)
    for w0, o in ((1.7, 170), (0.9, 245)):
        m.blade([e, add(e, add(mul(d, 1.8), (0, -0.6, 0))), add(e, add(mul(d, 3.2), (0, -2.0, 0)))], lambda t, w0=w0: w0 * (1 - t) ** 0.8 + 0.03, 0.4, lambda t, o=o: alpha(grad(SOUL, t * 0.6), int(o * (1 - 0.6 * t))))
for k in range(6):
    c = cv[k % 4]
    p = c[4 + k % 4]
    q = add(p, (-1.2, 2.2 + 0.4 * k, -0.6))
    soulfire(m, q, 1.7 + 0.2 * (k % 3), 0.9, k)
skull(m, (12.2, -12.3, 2.0), 1.35)
for c in ((25, -22, 6), (31, -7, 7), (25, 9, 6)):
    spark(m, c, 0.34, '99F6E4', 1.6)

m = hat('lichcrown')
m.group(0.12, 1)
m.lathe([(4.75, -6.4), (5.35, -6.7), (5.45, -7.6), (5.2, -8.4), (4.85, -8.3)], lambda i, th: mix('14232A', '5B7C86', light(th) * 0.8 + 0.1), 44, 4)
m.group(0.4, 1)
for y in (-6.75, -8.15): m.lathe([(5.3, y + 0.16), (5.55, y), (5.3, y - 0.16)], lambda i, th: grad(SOUL, 0.35 + 0.35 * light(th)), 44, 4)
for k, (p, th) in enumerate(around(10, 5.15, -8.0, 4, 0.5)):
    tall = k % 2 == 1 or k in (7,)
    h = 6.6 if tall else 3.8
    o = (math.cos(th), 0, math.sin(th))
    m.group(0.14, 0)
    sp = catmull([p, add(p, add(mul(o, 0.9), (0, -h * 0.5, 0))), add(p, add(mul(o, 0.1), (0, -h, 0)))], 4)
    m.blade(sp, lambda t: 1.75 * (1 - t) ** 0.75 + 0.04, 0.75, lambda t: grad([(0, '22343C'), (0.6, '8FB3B5'), (1, 'E6FFFA')], t), side=o)
    if tall:
        m.group(1, 0, 'pulse')
        m.gem(add(p, add(mul(o, 0.75), (0, -1.3, 0))), 0.36, 1.5, '2DD4BF', 5)
skull(m, (0, -8.1, -5.55), 1.45, BONE, '5EEAD4', False)
for k in range(5):
    a = TAU * k / 5
    c = (6.6 * math.cos(a), -15.2 + 0.8 * math.sin(a * 2), 6.6 * math.sin(a))
    m.group(0.8, 0, 'spin', (0, 0, 0), 26)
    m.shard(add(c, (0, 1.1, 0)), add(c, (0.3, -1.6, 0)), 0.42, '0F766E', 'CCFBF1', 5)
soulfire(m, (0, -9.2, 0), 5.4, 3.0, 0, 0.14)

m = pet('reaper', (1.4, 1.3, 6))
m.group(0.04, 1, 'flame', at((0, 1.0, 0)), 0.12)
m.lathe([(1.5, -1.4), (2.15, 0.4), (2.3, 2.2), (1.7, 4.0), (0.7, 5.4), (0.05, 6.2)], lambda i, th: mix('0A0E15', '2A3A48', 0.5 * light(th) + 0.1 * (int(th * 5) % 2)), 24, 2, mod=lambda r, y, th: (r * (1 + 0.12 * math.sin(th * 5 + y)), y))
m.group(0.04, 1)
m.lathe([(0.1, -5.2), (1.1, -4.7), (1.9, -3.4), (2.05, -2.1), (1.6, -1.0)], lambda i, th: mix('0A0E15', '33475A', 0.6 * light(th)), 24, 2, a0=-math.pi * 0.28, a1=math.pi * 1.28)
m.group(0, 1)
m.ball((0, -2.7, 0.1), 1.7, '05070B', 12, 8, (1, 1.1, 0.95))
skull(m, (0, -2.55, -0.75), 1.05)
for s in (-1, 1):
    m.group(0.04, 1)
    m.tube([(s * 1.4, -0.6, 0), (s * 2.4, 0.5, -0.8), (s * 2.5, 0.7, -1.8)], lambda t: 0.55 + 0.35 * t, lambda t, a: mix('0A0E15', '2A3A48', 0.5 + 0.5 * math.sin(a)), 8)
    m.group(0.1, 1)
    m.ball((s * 2.5, 0.7, -2.0), 0.38, grad(BONE, 0.3), 7, 5)
m.group(0.05, 1)
m.tube([(-2.6, 5.0, -2.1), (-2.5, 0.7, -2.1), (-2.2, -5.4, -2.0)], 0.2, lambda t, a: mix('3B2A1C', '7A5A3A', 0.5 + 0.5 * math.sin(a)), 6)
m.group(0.9, 0)
m.blade(catmull([(-2.4, -5.2, -2.0), (0.2, -6.7, -2.0), (2.6, -5.9, -2.0), (3.9, -3.9, -2.0)], 5), lambda t: 1.25 * (1 - t) ** 0.6 + 0.04, 0.22, lambda t: grad([(0, '134E4A'), (0.5, '2DD4BF'), (1, 'F0FDFA')], t))
sparks(m, 4, 3.8, 1.5, ['5EEAD4', 'CCFBF1'], 45, 0.24)

m = aura('souls')
mist(m, FEET - 0.05, 3, 13, lambda i, th: alpha(mix('0F766E', '5EEAD4', 0.5 + 0.5 * math.sin(th * 5)), 200), 16, 0.95)
ring(m, FEET - 0.5, 11.4, 0.16, lambda a, b: alpha(mix('2DD4BF', 'F0FDFA', 0.5 + 0.5 * math.sin(a * 12)), 235), 72, 22, 1, 1)
ring(m, FEET - 0.5, 8.4, 0.12, lambda a, b: alpha('5EEAD4', 210), 60, -30, 1, 1)
for k in range(12):
    a = TAU * k / 12
    m.group(1, 0, 'spin', (0, 0, 0), 22)
    m.push((9.9 * math.cos(a), FEET - 0.5, 9.9 * math.sin(a)), ry=-math.degrees(a))
    m.box(-0.8, -0.06, -0.12, 1.6, 0.12, 0.24, '99F6E4')
    m.box((-0.7, 0.1, 0.45)[k % 3], -0.06, -0.55, 0.22, 0.12, 1.1, '99F6E4')
    m.pop()
for k in range(6):
    a = TAU * k / 6
    y = 14 - 13 * ((k * 0.37) % 1)
    R = 10.2 + (k % 2)
    c = (R * math.cos(a), y, R * math.sin(a))
    ta = (-math.sin(a), 0, math.cos(a))
    m.group(1, 1, 'spin', (0, 0, 0), 30)
    tail = catmull([c, add(c, add(mul(ta, 2.6), (0, 1.2, 0))), add(c, add(mul(ta, 5.0), (-0.8 * math.cos(a), 0.4, -0.8 * math.sin(a)))), add(c, add(mul(ta, 7.2), (-2 * math.cos(a), 2.2, -2 * math.sin(a))))], 4)
    m.tube(tail, lambda t: 1.15 * (1 - t) ** 0.8 + 0.05, lambda t, b: alpha(grad([(0, 'CCFBF1'), (0.4, '2DD4BF'), (1, '0F766E')], t), int(210 * (1 - t) + 15)), 9)
    m.group(0.9, 1, 'spin', (0, 0, 0), 30)
    m.ball(c, 1.22, lambda n: alpha(mix('F0FDFA', '5EEAD4', 0.5 + 0.5 * n[1]), 225), 12, 8)
    m.group(0, 0, 'spin', (0, 0, 0), 30)
    for s in (-1, 1):
        m.ball(add(c, add(mul(ta, -0.95), (0.42 * s * math.cos(a), -0.18, 0.42 * s * math.sin(a)))), 0.27, '042F2E', 7, 5, (1, 1.5, 1))
    m.ball(add(c, add(mul(ta, -1.0), (0, 0.5, 0))), 0.2, '042F2E', 6, 4, (1, 1.4, 1))
for k in range(14):
    a = TAU * k / 14 + 0.2
    soulfire(m, (11.6 * math.cos(a), FEET - 0.2, 11.6 * math.sin(a)), 2.4 + 1.6 * ((k * 0.61) % 1), 1.3, k, 0.12)

m = back('scythe')
strap(m, 2.6, '1C1A22')
diag(m, (6.2, -9.0, Z + 1.3), (-7.0, 17.5, Z + 1.3))
SL = 29.6
m.group(0.04, 1)
m.tube(catmull([(0, 0, 0), (0.4, SL * 0.35, 0), (-0.4, SL * 0.7, 0), (0, SL, 0)], 4), lambda t: 0.5, lambda t, a: mix('4A3626', 'A98A62', 0.5 + 0.4 * math.sin(a) + 0.1 * math.sin(t * 60)), 9)
for y in (3.2, 9.5, 20.0):
    m.group(0.35, 1)
    m.torus((0.2, y, 0), 0.55, 0.17, 'B9A77A', 14, 6)
m.group(0.1, 1)
m.ball((0, SL + 0.3, 0), 0.7, lambda n: grad(BONE, 0.5 + 0.4 * n[1]), 8, 6)
m.group(0.18, 0)
EDGE = catmull([(0.2, 0.6, 0), (-6.0, -2.6, 0), (-12.4, 0.6, 0), (-16.8, 8.0, 0)], 7)
m.blade(EDGE, lambda t: 4.2 * (1 - t) ** 0.6 + 0.05, 0.7, lambda t: grad([(0, '1B262C'), (0.5, '5E7A80'), (1, 'D5F5EF')], t), ridge=1.25, edge=1.5)
m.group(1, 0, 'pulse')
INN = [add(p, (0.25 + 0.5 * i / 21, 1.55 * (1 - i / 21) ** 0.6, 0)) for i, p in enumerate(EDGE)]
m.blade(INN, lambda t: 0.75 * (1 - t) ** 0.5 + 0.04, 0.3, lambda t: grad([(0, '14B8A6'), (0.6, '5EEAD4'), (1, 'F0FDFA')], t))
for k in range(4):
    p = EDGE[3 + k * 4]
    m.gem(add(p, (0, 0, 0.55)), 0.35, 1.3, '99F6E4', 4)
    soulfire(m, add(p, (0, -1.0, 0)), 2.6 - 0.3 * k, 1.1, k)
m.push((0, 1.4, 0.7), ry=180)
skull(m, (0, 0, 0), 1.5)
m.pop(2)

m = face('lichmask')
m.group(0.1, 1)
SK = [(0, -8.2), (2.6, -8.1), (4.1, -7.0), (4.45, -5.0), (4.1, -3.3), (3.0, -2.5), (2.7, -0.9), (1.5, -0.3), (0, -0.25)]
SKP = SK + [(-x, y) for x, y in SK[-2:0:-1]]
def bow(x, y): return F - 0.95 + 0.055 * x * x
for ring_i in range(5):
    t0, t1 = ring_i / 5, (ring_i + 1) / 5
    for A, B in zip(SKP, SKP[1:] + SKP[:1]):
        vs = [(q[0] * t, -4.2 + (q[1] + 4.2) * t, 0) for q, t in ((A, t0), (B, t0), (B, t1), (A, t1))]
        vs = [(v[0], v[1], bow(v[0], v[1])) for v in vs]
        if ring_i == 0: vs = [vs[0], vs[2], vs[3]]
        m.quad(vs, [grad(BONE, 0.1 + 0.09 * abs(v[0]) + (0.16 if v[1] > -2.4 else 0)) for v in vs], (0, 0, -1))
for A, B in zip(SKP, SKP[1:] + SKP[:1]):
    m.quad([(A[0], A[1], bow(*A)), (B[0], B[1], bow(*B)), (B[0], B[1], F + 0.5), (A[0], A[1], F + 0.5)], grad(BONE, 0.8), ((A[0] + B[0]) / 2, (A[1] + B[1]) / 2 + 4.2, 0))
m.group(0, 1)
for s in (-1, 1):
    m.ball((s * 1.95, -4.5, F - 0.78), 1.18, '05090C', 12, 7, (1.05, 0.95, 0.4))
m.quad([(0, -3.5, F - 1.05), (-0.55, -2.55, F - 1.05), (0.55, -2.55, F - 1.05)], '0A0F12', (0, 0, -1))
for k in range(7): m.box(-1.95 + k * 0.62, -1.95, F - 1.02 + 0.04 * abs(k - 3), 0.12, 1.1, 0.2, '2C2718')
m.box(-2.15, -1.5, F - 0.98, 4.3, 0.13, 0.2, '2C2718')
m.group(1, 1, 'pulse')
for s in (-1, 1): m.ball((s * 1.95, -4.4, F - 1.12), 0.48, 'CCFBF1', 10, 6)
for s in (-1, 1): soulfire(m, (s * 2.15, -4.5, F - 1.2), 2.9, 1.0, s, 0.14)
m.group(0.9, 0)
for a, b in (((-0.4, -8.0), (0.3, -7.1)), ((0.3, -7.1), (-0.3, -6.3)), ((-0.3, -6.3), (0.4, -5.6))):
    m.tube([(a[0], a[1], F - 1.0), (b[0], b[1], F - 1.0)], 0.1, '2DD4BF', 5)
strap_round(m, -4.6, 1.0, '1C1A22', 4.75)


m = wing('moonwing', (6, 15))
arm = feathered(m, [(0, '1E2350'), (0.4, '4C5AA8'), (0.75, 'B9C8F5'), (1, 'FFFFFF')], [(0, 'C7D2FE'), (0.6, 'EEF2FF'), (1, 'FDE9B0')],
                [(0, 'FFFFFF'), (0.6, 'E0E7FF'), (1, 'A5B4FC')], 1.06, False, (0.32, 0.36, 0.42), False, (3.6, 3.0, 2.4))
m.group(0.5, 1)
m.tube(arm, lambda t: 1.05 - 0.55 * t, lambda t, a: grad(SILVER, 0.5 - 0.5 * math.sin(a)), 9)
m.group(0.75, 0)
moon(m, (13.6, -11.6, 2.3), 4.4, 1.0, MOON, 0.46, rz=130)
m.group(1, 0, 'pulse')
m.gem((13.0, -11.0, 1.9), 0.75, 2.4, 'E0E7FF', 6)
for i, (u, r) in enumerate(((0.18, 0.95), (0.38, 0.85), (0.84, 0.7))):
    p = arm[round(u * (len(arm) - 1))]
    m.group(0.9, 1)
    m.ball(add(p, (0, -0.2, -1.05)), r, lambda n: mix('FFFFFF', 'A5B4FC', 0.5 + 0.5 * n[0]), 10, 6)
for i in range(5):
    p = add(arm[5 + i * 5], (0.4, 3.0, 0.4))
    m.group(0.9, 0, 'sway', p, 12)
    q = add(p, (0, 3.0 + 0.7 * (i % 3), 0))
    m.tube([p, q], 0.08, 'E0E7FF', 4)
    if i % 2: moon(m, add(q, (0, 0.9, 0)), 0.95, 0.35, MOON, 0.5, rz=90, n=12)
    else: m.gem(add(q, (0, 0.8, 0)), 0.42, 1.7, 'C7D2FE', 5)
for c in ((23, -25, 6), (31, -13, 7), (29, 3, 6.5), (17, -28, 5.5), (22, 13, 6)):
    m.group(1, 0, 'bob', c, 0.8)
    m.push(c)
    for q in range(4):
        m.push((0, 0, 0), rz=q * 90)
        m.quad([(0, -1.5, 0), (0.24, -0.24, 0), (-0.24, -0.24, 0)], ['FFFFFF', 'C7D2FE', 'C7D2FE'], (0, 0, 1))
        m.quad([(0, -1.5, 0), (0.24, -0.24, 0), (-0.24, -0.24, 0)], ['FFFFFF', 'C7D2FE', 'C7D2FE'], (0, 0, -1))
        m.pop()
    m.quad([(-0.24, -0.24, 0), (0.24, -0.24, 0), (0.24, 0.24, 0), (-0.24, 0.24, 0)], 'FFFFFF', (0, 0, 1))
    m.quad([(-0.24, -0.24, 0), (0.24, -0.24, 0), (0.24, 0.24, 0), (-0.24, 0.24, 0)], 'FFFFFF', (0, 0, -1))
    m.pop()

m = hat('mooncrown')
m.group(0.35, 1)
m.lathe([(4.8, -6.1), (5.15, -6.4), (5.1, -6.9), (4.8, -7.0)], lambda i, th: grad(SILVER, 0.7 - 0.7 * light(th)), 48, 4)
for k, (p, th) in enumerate(around(12, 5.1, -6.9, 4, 0.5)):
    o = (math.cos(th), 0, math.sin(th))
    front = max(0, -math.sin(th))
    h = 1.8 + 1.8 * front
    m.group(0.45, 1)
    q = add(p, add(mul(o, 0.45), (0, -h, 0)))
    m.tube(catmull([p, add(p, add(mul(o, 0.75), (0, -h * 0.55, 0))), q], 4), lambda t: 0.27 * (1 - t) + 0.08, lambda t, a: grad(SILVER, 0.35), 6)
    m.group(1, 0, 'pulse')
    m.gem(add(q, (0, -0.4, 0)), 0.34, 1.2, 'E0E7FF' if k % 2 else 'FDE9B0', 5)
m.group(0.85, 0)
moon(m, (0, -11.6, -5.5), 3.7, 0.9, MOON, 0.46, rz=90)
m.group(1, 0, 'pulse')
m.push((0, -11.8, -5.5))
m.gem((0, 0, 0), 0.8, 3.0, 'FFFFFF', 4)
m.push((0, 0, 0), rz=90); m.gem((0, 0, 0), 0.5, 2.6, 'C7D2FE', 4); m.pop(2)
m.group(0.9, 1)
m.ball((0, -6.7, -5.4), 0.62, lambda n: mix('FFFFFF', '818CF8', 0.5 + 0.5 * n[1]), 10, 6)
for k in range(8):
    a = TAU * k / 8
    c = (8.0 * math.cos(a), -11.2 + 1.2 * math.sin(a), 8.0 * math.sin(a))
    ph = k / 8
    m.group(0.42, 1, 'spin', (0, 0, 0), 24)
    lit = math.cos(TAU * ph)
    m.ball(c, 0.78, lambda n, lit=lit, a=a: mix('2B3166', 'FFF7DC', 1.0 if (n[0] * -math.sin(a) + n[2] * math.cos(a)) * (1 if a < math.pi else -1) < lit else 0.0), 12, 8)
ring(m, -11.2, 8.0, 0.07, lambda a, b: alpha('C7D2FE', 190), 56, 24, 1, 1)

m = pet('moonrabbit', (1.1, 1.4, 6))
m.group(0.8, 0)
moon(m, (0, 1.2, 0.2), 4.3, 1.5, MOON, 0.4, rz=90)
FUR = lambda n: mix('FFFFFF', 'C4CDF0', 0.45 + 0.5 * n[1])
m.group(0.25, 1)
m.ball((0, 2.2, 0.2), 1.9, FUR, 14, 9, (0.95, 1.0, 1.05))
m.ball((0, -0.7, -0.7), 1.65, FUR, 14, 9, (1.05, 0.95, 0.95))
m.ball((0, 2.6, 2.1), 0.75, 'FFFFFF', 9, 6)
for s in (-1, 1):
    m.group(0.25, 1, 'sway', at((s * 0.6, -2.0, -0.6)), 7)
    e = catmull([(s * 0.6, -1.8, -0.6), (s * 0.95, -3.8, -0.4), (s * 1.7, -5.4, 0.1)], 4)
    m.blade(e, lambda t: 1.15 * math.sin(min(1, 0.25 + t * 0.75) * math.pi) ** 0.7 + 0.08, 0.6, lambda t: mix('FFFFFF', 'B8C4EE', t))
    m.group(0.3, 0, 'sway', at((s * 0.6, -2.0, -0.6)), 7)
    m.blade([add(p, (0, 0, -0.3)) for p in e], lambda t: 0.55 * math.sin(min(1, 0.25 + t * 0.7) * math.pi) ** 0.7 + 0.03, 0.2, 'F9A8D4')
    m.group(0.25, 1)
    m.ball((s * 0.75, 1.9, -1.45), 0.55, 'FFFFFF', 8, 5, (0.85, 1.25, 1))
    m.ball((s * 1.05, 3.7, -0.9), 0.68, 'F4F6FF', 8, 5, (0.9, 0.6, 1.4))
eyes(m, -2.15, -0.8, 0.68, 0.34, '312E81')
m.group(0.3, 1)
m.ball((0, -0.25, -2.25), 0.2, 'F472B6', 6, 4)
for s in (-1, 1): m.ball((s * 1.05, -0.2, -1.95), 0.3, 'FBCFE8', 6, 4, (1, 0.7, 0.4))
m.group(0.9, 0)
moon(m, (0, -1.75, -2.1), 0.42, 0.2, MOON, 0.5, rz=90, n=10)
sparks(m, 6, 4.8, 0, ['FFFFFF', 'FDE9B0', 'C7D2FE'], 32, 0.24)

m = aura('moonphase')
mist(m, FEET - 0.05, 2, 13, lambda i, th: alpha(mix('4338CA', 'C7D2FE', 0.5 + 0.5 * math.sin(th * 3)), 190), 14, 0.95)
for R, sp in ((11.8, 14), (7.4, -20)): ring(m, FEET - 0.5, R, 0.14, lambda a, b: alpha(mix('A5B4FC', 'FFFFFF', 0.5 + 0.5 * math.sin(a * 8)), 230), 72, sp, 1, 1)
for k in range(8):
    a = TAU * k / 8
    lit = math.cos(TAU * k / 8)
    c = (12.6 * math.cos(a), 5.5 + 1.4 * math.sin(a * 2), 12.6 * math.sin(a))
    ta = (-math.sin(a), 0, math.cos(a))
    m.group(0.42, 1, 'spin', (0, 0, 0), 18)
    m.ball(c, 1.6, lambda n, lit=lit, ta=ta, k=k: mix('262C63', 'FFF9E6', 1.0 if dot(n, ta) * (1 if k < 4 else -1) < lit else 0.0), 18, 11)
    m.group(1, 1, 'spin', (0, 0, 0), 18)
    m.ball(c, 2.05, alpha('C7D2FE', 34), 12, 8)
m.group(0.9, 1, 'spin', (0, 0, 0), 18)
m.tube([(12.6 * math.cos(TAU * i / 72), 5.5 + 1.4 * math.sin(TAU * i / 72 * 2), 12.6 * math.sin(TAU * i / 72)) for i in range(73)], 0.07, alpha('E0E7FF', 170), 4, False)
STARS = [(TAU * k / 13 + 0.3 * math.sin(k * 2.3), 9 + 9 * math.sin(k * 1.45)) for k in range(13)]
SP = [(11.0 * math.cos(a), y, 11.0 * math.sin(a)) for a, y in STARS]
for k, p in enumerate(SP):
    m.group(1, 0, 'spin', (0, 0, 0), -12)
    m.gem(p, 0.42 if k % 3 else 0.62, 1.7 if k % 3 else 2.5, ('FFFFFF', 'FDE9B0', 'C7D2FE')[k % 3], 4)
    q = SP[(k + 1) % 13]
    if k % 4 != 3:
        n = 6
        m.group(1, 1, 'spin', (0, 0, 0), -12)
        a0, a1 = math.atan2(p[2], p[0]), math.atan2(q[2], q[0])
        if a1 < a0 - math.pi: a1 += TAU
        m.tube([(11 * math.cos(a0 + (a1 - a0) * i / n), p[1] + (q[1] - p[1]) * i / n, 11 * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n + 1)], 0.06, alpha('C7D2FE', 150), 4, False)

m = back('moonblade')
strap(m, -2.6, '27305E')
m.group(0.28, 0)
moon(m, (0, 5.0, Z + 1.7), 10.2, 1.1, SILVER, 0.3, -158, 158, rz=-38, n=34)
m.group(1, 0, 'pulse')
o, i_ = crescent(10.2, 0.6, 34, -158, 158, 0.3)
m.push((0, 5.0, Z + 1.7), rz=-38)
for s in (-1, 1):
    m.tube([(*lerp((*a, 0), (*b, 0), 0.5)[:2], s * 0.62) for a, b in list(zip(o, i_))[5:30]], 0.14, lambda t, a: mix('818CF8', 'FFFFFF', math.sin(t * math.pi)), 5, False)
m.group(0.35, 1)
m.tube([(9.4, -3.0, 0), (6.2, -2.2, 0), (5.6, 0, 0), (6.2, 2.2, 0), (9.4, 3.0, 0)], 0.45, lambda t, a: grad(GOLD, 0.45 - 0.4 * math.sin(a)), 8)
m.group(0.05, 1)
m.tube([(5.75, -1.7, 0), (5.45, 0, 0), (5.75, 1.7, 0)], 0.62, lambda t, a: mix('27305E', '5563B5', 0.5 + 0.5 * math.sin(t * 30 + a)), 8)
m.pop()
m.group(0.9, 1)
m.ball((7.0, -0.4, Z + 1.7), 0.95, lambda n: mix('FFFFFF', '818CF8', 0.5 + 0.5 * n[1]), 12, 8)
for k, c in enumerate(((-9.6, -2.0, Z + 1.8), (1.0, 5.0, Z + 1.8), (-1.6, 16.0, Z + 1.8), (6.8, 14.2, Z + 1.8))): spark(m, c, 0.36, ('FFFFFF', 'FDE9B0')[k % 2], 0.8)

m = face('moonveil')
m.group(0.45, 1)
strap_round(m, -5.9, 0.55, 'C7D2FE', 4.78)
rows, cols = [], []
for r in range(7):
    t = r / 6
    rows.append([(x := -4.3 + 8.6 * c / 14, -3.55 + 4.0 * t + 0.7 * t * abs(x / 4.3) ** 2 * -1 + 0.22 * math.sin(c * 1.6) * t, F - 0.75 + 0.05 * x * x - 0.35 * t + 0.22 * math.sin(c * 1.9 + 1) * t) for c in range(15)])
    cols.append([alpha(mix('818CF8', 'EEF2FF', t * 0.9 + 0.1 * math.sin(c * 1.9)), int(222 - 70 * t)) for c in range(15)])
m.group(0.45, 1)
m.sheet(rows, cols, 0.1, (0, 0, -1))
m.group(0.6, 1)
m.tube([add(p, (0, 0, -0.08)) for p in rows[0]], 0.17, lambda t, a: grad(SILVER, 0.3), 6)
m.tube([add(p, (0, 0, -0.05)) for p in rows[-1]], 0.11, lambda t, a: grad(MOON, 0.4), 5)
for c in range(1, 14, 2):
    p = rows[-1][c]
    m.group(1, 0, 'pulse')
    m.gem(add(p, (0, 0.45, 0)), 0.2, 0.95, 'FFFFFF' if c % 4 == 1 else 'FDE9B0', 5)
for s in (-1, 1):
    m.group(0.6, 1)
    m.tube([(s * 4.3, -3.5, F + 0.2), (s * 4.8, -4.6, F + 1.4), (s * 4.85, -5.9, F + 3.0)], 0.12, 'DDE6F7', 5)
    m.group(0.85, 0, 'sway', (s * 4.9, -3.6, -0.4), 8)
    moon(m, (s * 5.0, -2.4, -0.4), 0.95, 0.3, MOON, 0.5, rz=90, ry=90, n=12)
m.group(0.9, 0)
moon(m, (0, -6.6, F - 1.0), 1.15, 0.35, MOON, 0.5, rz=90, n=16)
m.group(1, 0, 'pulse')
m.gem((0, -6.8, F - 1.05), 0.28, 1.0, 'FFFFFF', 5)


m = wing('swordwing', (4, 10))
SW = [(74, 20.5, 2.7), (54, 24.0, 2.9), (34, 25.0, 3.0), (14, 24.0, 2.9), (-6, 21.5, 2.7), (-27, 18.5, 2.5), (-49, 15.5, 2.3)]
for k, (a, L, w) in enumerate(SW):
    t = k / (len(SW) - 1)
    root = lerp((11.4, -9.4, 0), (3.2, 2.4, 0), t ** 0.9)
    p = add(root, (*polar(a, 3.4), 0))
    sword(m, p, a, L, w, 4.6 - 0.32 * k, ('FDE68A', 'FCD34D')[k % 2], STEEL, GOLD, 0.35)
for k in range(5):
    a = 60 - k * 24
    root = lerp((8.6, -6.6, 0), (3.0, 1.8, 0), k / 4)
    sword(m, add(root, (*polar(a, 1.4), 0)), a, 9.6 - 0.6 * k, 1.5, 1.6, '93C5FD', [(0, 'FFFFFF'), (0.5, 'BFDBFE'), (1, '3B5B8C')], GOLD, 0.25, True, False)
m.group(0.35, 1)
AR = catmull([(1.2, 2.0, 2.4), (5.0, -3.4, 2.5), (9.0, -7.2, 2.7), (12.6, -9.8, 3.0)], 6)
m.tube(AR, lambda t: 1.15 - 0.45 * t, lambda t, a: grad(GOLD, 0.5 - 0.45 * math.sin(a)), 10)
for u in (0.12, 0.45, 0.78):
    m.group(0.2, 1)
    m.ball(AR[round(u * 18)], 1.45 - 0.45 * u, lambda n: grad(STEEL, 0.4 + 0.4 * n[1]), 10, 7)
    m.group(1, 0, 'pulse')
    m.gem(add(AR[round(u * 18)], (0, 0, -1.4 + 0.4 * u)), 0.5, 1.5, 'FDE68A', 6)

m = hat('bladecrown')
m.group(0.25, 1)
m.lathe([(4.8, -6.2), (5.4, -6.5), (5.5, -7.7), (5.2, -8.3), (4.8, -8.2)], lambda i, th: grad(GOLD, 0.75 - 0.7 * light(th)), 48, 4)
m.group(0.15, 1)
m.lathe([(5.5, -6.8), (5.62, -7.1), (5.5, -7.4)], lambda i, th: mix('4C0519', '9F1239', light(th)), 48, 4)
for k, (p, th) in enumerate(around(10, 5.2, -8.2, 4, 0.0)):
    front = max(0, -math.sin(th))
    L = 4.6 + 3.6 * front ** 2
    m.push(add(p, (0, -0.5, 0)), ry=-math.degrees(th) - 90, rx=-8)
    sword(m, (0, 0, 0), 90, L, 1.25, 0, 'FDE68A', STEEL, GOLD, 0, True, False)
    m.pop()
for k, (p, th) in enumerate(around(10, 5.6, -7.1, 4, 0.5)):
    m.group(1, 0, 'pulse')
    m.gem(p, 0.4, 1.0, 'FB7185' if k % 2 else 'FDE68A', 6)
for k in range(4):
    a = TAU * k / 4
    m.push((7.9 * math.cos(a), -12.0, 7.9 * math.sin(a)), ry=-math.degrees(a) - 90)
    n0 = len(m.groups)
    sword(m, (0, 0, 0), -90, 4.4, 1.0, 0, 'FDE68A', STEEL, GOLD, 0)
    m.pop()
    for g in m.groups[n0:]: g['a'], g['p'], g['w'] = 'spin', (0, 0, 0), 40

m = pet('livingsword', (1.6, 1.6, 9))
sword(m, (0, -1.6, 0), -90, 8.6, 2.5, 0, 'FDE68A', STEEL, GOLD, 0)
m.group(0, 1)
m.ball((0, 0.6, -0.55), 0.95, 'FFFFFF', 14, 8, (1.05, 0.95, 0.42))
m.group(0.7, 1)
m.ball((0, 0.65, -0.85), 0.55, 'F59E0B', 12, 7, (1, 1.05, 0.35))
m.group(0, 1)
m.ball((0, 0.68, -1.0), 0.28, '1C0A05', 8, 5, (0.8, 1.3, 0.4))
m.group(1, 0)
m.ball((-0.22, 0.38, -1.08), 0.13, 'FFFFFF', 6, 4)
m.group(0.3, 1)
for y, s in ((-0.32, 1), (1.5, -1)):
    m.tube([(-1.0, y + 0.55 * s, -0.5), (0, y - 0.05 * s, -0.75), (1.0, y + 0.55 * s, -0.5)], 0.17, grad(GOLD, 0.3), 6)
for s in (-1, 1):
    m.group(0.5, 0, 'sway', at((s * 1.6, -2.2, 0.2)), 22)
    for k in range(3):
        m.blade(feather_spine(s * 1.6, -2.0, 0.2, 60 - k * 38 if s > 0 else 120 + k * 38, 4.4 - k * 0.7, 8 * s, 0.8, 4), lambda t: 1.3 * math.sin(min(1, t * 0.8 + 0.2) * math.pi) ** 0.7 + 0.04, 0.25, lambda t: mix('FFFFFF', 'FCD34D', t))
sparks(m, 5, 3.9, 1.0, ['FDE68A', 'FFFFFF'], 60, 0.26)

m = aura('swordring')
mist(m, FEET - 0.05, 3, 13, lambda i, th: alpha(mix('B45309', 'FDE68A', 0.5 + 0.5 * math.sin(th * 6)), 190), 18, 0.95)
for R, r, sp in ((12.4, 0.2, 14), (11.2, 0.1, 14), (6.6, 0.14, -22)): ring(m, FEET - 0.5, R, r, lambda a, b: alpha(mix('F59E0B', 'FFFBEB', 0.5 + 0.5 * math.sin(a * 10)), 235), 72, sp, 1, 1)
m.group(1, 0, 'spin', (0, 0, 0), 14)
for tri in range(2):
    pts = [(10.9 * math.cos(TAU * j / 3 + tri * math.pi / 3), FEET - 0.5, 10.9 * math.sin(TAU * j / 3 + tri * math.pi / 3)) for j in range(3)]
    for A, B in zip(pts, pts[1:] + pts[:1]): m.tube([A, B], 0.11, 'FCD34D', 4)
for k in range(8):
    a = TAU * k / 8
    m.push((12.6 * math.cos(a), 6.0 + 2.2 * (k % 2), 12.6 * math.sin(a)), ry=-math.degrees(a) - 90)
    n0 = len(m.groups)
    sword(m, (0, 0, 0), -90, 9.6, 1.9, 0, ('FDE68A', '93C5FD')[k % 2], STEEL, GOLD, 0)
    m.pop()
    for g in m.groups[n0:]: g['a'], g['p'], g['w'] = 'spin', (0, 0, 0), 26
for k in range(18):
    a = TAU * k / 18
    c = (9.6 * math.cos(a * 2.3), 22 - (k * 5.3) % 25, 9.6 * math.sin(a * 2.3))
    m.group(1, 0, 'bob', c, 1.6)
    m.gem(c, 0.2, 0.9, ('FDE68A', 'FFFFFF')[k % 2], 4)

m = back('runeblade')
strap(m, -2.6, '3B0A14')
m.push((0, 0, Z + 1.9))
RB = [(0, 'FFFFFF'), (0.35, 'C5CFDE'), (0.7, '5C6B82'), (1, '232C3A')]
sword(m, (5.6, -4.4, 0), -118, 24.0, 4.6, 0, 'F59E0B', RB, GOLD, 0)
m.pop()
m.push((5.6, -4.4, Z + 1.9), rz=118 - 90)
m.group(0.25, 0)
for s in (-1, 1):
    for k in range(3):
        y = 5.0 + k * 4.6
        m.shard((s * 1.9, y, 0), (s * 4.0, y - 1.7, 0), 0.62, '39465A', 'E2E8F0', 5)
m.group(0.35, 1)
for s in (-1, 1):
    w_ = catmull([(s * 1.4, 0.2, 0), (s * 4.4, -0.6, 0), (s * 6.4, -2.8, 0), (s * 6.0, -5.0, 0)], 5)
    m.blade(w_, lambda t: 1.9 * (1 - t) ** 0.7 + 0.05, 0.7, lambda t: grad(GOLD, 0.65 - 0.6 * t))
m.group(1, 1, 'pulse')
m.ball((0, 0.4, 0.95), 0.95, lambda n: mix('FFFBEB', 'F59E0B', 0.5 + 0.5 * n[1]), 12, 8)
for k in range(6):
    p = (1.9 * (1 if k % 2 else -1), 3.0 + k * 3.0, 0)
    m.group(1, 1, 'flame', p, 0.14)
    m.blade([p, add(p, (0.6 * (1 if k % 2 else -1), -1.3, 0.1)), add(p, (0.4 * (1 if k % 2 else -1), -3.0, 0.2))], lambda t: 1.1 * (1 - t) ** 0.7 + 0.03, 0.3, lambda t: alpha(grad([(0, 'FFFBEB'), (0.4, 'FBBF24'), (1, 'DC2626')], t), int(225 * (1 - t) + 20)))
m.pop()

m = face('knighthelm')
def vis(i, th):
    return grad([(0, 'FFFFFF'), (0.35, 'CBD5E1'), (0.7, '64748B'), (1, '1E293B')], 0.85 - 0.8 * light(th + 2.6) - 0.04 * i)
def nose(r, y, th):
    f = max(0, -math.sin(th))
    return (r + 1.5 * f ** 14 * (1 - abs(y + 3.6) / 7), y)
m.group(0.12, 1)
m.lathe([(4.55, 0.3), (4.95, -0.4), (5.1, -1.8), (5.1, -3.9)], vis, 64, 4, mod=nose, a0=math.pi * 0.9, a1=math.pi * 2.1)
m.lathe([(5.1, -4.9), (5.15, -6.4), (5.0, -7.9), (4.7, -8.7)], vis, 64, 4, mod=nose, a0=math.pi * 0.9, a1=math.pi * 2.1)
m.group(0, 1)
m.lathe([(4.8, -3.8), (4.8, -5.0)], '07080C', 48, 4, a0=math.pi * 0.95, a1=math.pi * 2.05)
m.group(0.4, 1)
for y, r in ((-3.85, 5.2), (-4.95, 5.22), (-0.2, 5.0)):
    m.lathe([(r - 0.1, y + 0.2), (r + 0.12, y), (r - 0.1, y - 0.2)], lambda i, th: grad(GOLD, 0.7 - 0.6 * light(th + 2.6)), 64, 4, mod=nose, a0=math.pi * 0.9, a1=math.pi * 2.1)
m.tube([(0, -8.7, F - 1.35), (0, -6.8, F - 1.75), (0, -4.95, F - 2.35)], 0.24, lambda t, a: grad(GOLD, 0.25), 6)
m.tube([(0, -3.8, F - 2.4), (0, -1.8, F - 2.1), (0, -0.1, F - 1.5)], 0.24, lambda t, a: grad(GOLD, 0.25), 6)
m.group(1, 1, 'pulse')
for s in (-1, 1): m.ball((s * 1.8, -4.42, F - 0.95), 0.62, 'FDE68A', 10, 6, (1.5, 0.5, 0.35))
m.group(0, 0)
for s in (-1, 1):
    for r in range(3):
        for q in range(3): m.ball((s * (1.5 + q * 0.8), -2.9 + r * 0.75, F - 1.42 + 0.03 * q * q + 0.1 * q), 0.18, '0B0D12', 6, 4, (1, 1, 0.5))
for s in (-1, 1):
    m.group(0.4, 1)
    m.push((s * 5.2, -4.4, -0.2), rz=90)
    m.lathe([(0, -0.35), (1.2, -0.3), (1.35, 0.1), (1.2, 0.4), (0, 0.45)], lambda i, th: grad(GOLD, 0.6 - 0.5 * light(th)), 18, 2)
    m.pop()


m = wing('stainedglass', (10, 24))
GL = ['DB2777', 'F59E0B', '2563EB', '059669', '7C3AED', 'DC2626', '0891B2', 'FACC15']
for w_i, (root, pts) in enumerate((((1.3, 2.4, 2.6), [(1.3, 2.4, 2.6), (3.4, -9, 3.2), (10, -20, 4.2), (20, -23.5, 5.4), (26, -18, 6.0), (24, -9.5, 5.6), (16, -2.0, 4.4), (7.5, 2.4, 3.2), (1.3, 2.4, 2.6)]),
                                   ((1.3, 4.0, 2.8), [(1.3, 4.0, 2.8), (8.5, 3.8, 3.4), (16.8, 5.2, 4.4), (19.5, 11.5, 5.0), (15.6, 18.0, 4.8), (10.2, 17.4, 4.4), (9.4, 23.4, 4.4), (5.0, 16.0, 3.6), (1.3, 4.0, 2.8)]))):
    out = catmull(pts, 4); n = len(out) - 1
    K = 6
    rows = [[(root[0] + (p[0] - root[0]) * t, root[1] + (p[1] - root[1]) * t, root[2] + (p[2] - root[2]) * t + 0.9 * math.sin(t * 2.4)) for p in out] for t in [k / K for k in range(K + 1)]]
    seg = 4
    m.group(0.75, 0)
    for r in range(1, K, 2):
        for j in range(0, n, seg):
            c = GL[(j // seg * 3 + r + w_i * 2) % len(GL)]
            for jj in range(j, min(n, j + seg)):
                for rr in (r, r + 1) if r + 1 <= K - 1 or True else (r,):
                    if rr >= K: continue
                    v = [rows[rr][jj], rows[rr][jj + 1], rows[rr + 1][jj + 1], rows[rr + 1][jj]]
                    q = 0.18 * ((jj * 7 + rr * 3) % 3)
                    cc = [alpha(mix(c, 'FFFFFF', q + 0.12 * (i in (0, 1))), 190) for i in range(4)]
                    m.quad(v, cc, (0, 0, 1)); m.quad(v, cc, (0, 0, -1))
    for jj in range(n):
        cc = [alpha(mix('FDE68A', 'FFFFFF', 0.4), 210)] * 3
        v = [rows[0][jj], rows[1][jj + 1], rows[1][jj]]
        m.quad(v, cc, (0, 0, 1)); m.quad(v, cc, (0, 0, -1))
    m.group(0.05, 1)
    LEAD = lambda t, a: mix('0B0D14', '4B5563', 0.5 + 0.5 * math.sin(a))
    for r in (1, 3, 5): m.tube(rows[r], 0.17, LEAD, 5, False)
    m.tube(rows[-1], lambda t: 0.26 + 0.24 * math.sin(t * math.pi), lambda t, a: grad(GOLD, 0.5 - 0.45 * math.sin(a)), 7, False)
    for j in range(seg, n, seg):
        for r0, r1 in ((0, 3), (3, 5), (5, 6)):
            off = seg // 2 if r0 == 3 else 0
            m.tube([rows[r][min(n, j - off if off else j)] for r in range(r0, r1 + 1)], 0.15, LEAD, 5, False)
m.group(0.4, 1)
m.tube(curve([(0.9, -2, 2.3), (1.3, 4, 2.7), (0.8, 12, 2.4)], 6), lambda t: 0.85 * math.sin((t * 0.8 + 0.15) * math.pi) + 0.1, lambda t, a: grad(GOLD, 0.5 - 0.4 * math.sin(a)), 8)

m = hat('shark')
SH = lambda n: mix('E8EEF5', '4A6A8A', 0.5 - 1.2 * n[1])
m.group(0.03, 1)
def sharkm(r, y, th):
    f = max(0, -math.sin(th))
    return (r * (1 + 0.2 * f ** 2), y - 0.7 * f ** 3)
m.lathe([(5.1, -6.2), (5.5, -7.2), (5.5, -9.0), (4.9, -11.0), (3.4, -12.6), (1.5, -13.3), (0, -13.4)], lambda i, th: mix('6E92B4', '2F4B66', 0.25 + 0.1 * i - 0.5 * light(th) + 0.25), 44, 3, mod=sharkm)
m.group(0.03, 1)
m.lathe([(4.75, -5.6), (5.45, -5.8), (5.55, -6.4), (5.0, -6.6)], lambda i, th: mix('BE4B5B', 'F39AA5', light(th)), 44, 3, mod=sharkm)
m.group(0.1, 0)
for k, (p, th) in enumerate(around(22, 5.2, -5.9, 3, 0.5)):
    if math.sin(th) > 0.45: continue
    f = 1 + 0.2 * max(0, -math.sin(th)) ** 2
    q = (p[0] * f, p[1] - 0.6 * max(0, -math.sin(th)) ** 3, p[2] * f)
    m.gem(add(q, (0, 0.5, 0)), 0.45, 1.9 if k % 2 else 1.5, 'F8FAFC', 4, top=0.25, dark=0.92)
m.group(0.03, 0)
fin = catmull([(0, -12.4, 0.8), (0, -16.0, 2.0), (0, -18.6, 4.8)], 5)
m.blade(fin, lambda t: 4.2 * (1 - t) ** 0.7 + 0.08, 0.8, lambda t: mix('3B5C7C', '6E92B4', t), side=(1, 0, 0))
for s in (-1, 1):
    m.group(0, 1)
    m.ball((s * 4.75, -9.6, -3.2), 0.85, 'FFFFFF', 10, 7, (0.6, 1, 1))
    m.ball((s * 5.05, -9.55, -3.55), 0.52, '0B0F16', 9, 6, (0.6, 1, 1))
    m.group(1, 0)
    m.ball((s * 5.32, -9.85, -3.75), 0.15, 'FFFFFF', 5, 4)
    m.group(0.03, 0)
    for k in range(3): m.box(s * 5.35 - 0.12, -9.8, 0.6 + k * 0.9, 0.24, 2.3, 0.28, '22384E')
    m.group(0.03, 0, 'sway', (s * 5.2, -7.6, 1.0), 8)
    m.blade(catmull([(s * 5.2, -7.8, 1.0), (s * 7.6, -6.9, 1.8), (s * 9.2, -5.0, 3.0)], 4), lambda t: 2.5 * (1 - t) ** 0.7 + 0.06, 0.5, lambda t: mix('3B5C7C', '7FA3C4', t), side=(0, 1, 0))

m = pet('capybara', (0.7, 1.1, 3))
FU = lambda n: mix('B98553', '6E4526', 0.42 + 0.5 * n[1])
m.group(0.03, 1)
m.ball((0, 0.6, 0.9), 2.5, FU, 16, 10, (0.86, 0.82, 1.22))
m.ball((0, -1.2, -1.9), 1.5, FU, 14, 9, (0.92, 0.92, 1.1))
m.box(-1.02, -1.65, -4.15, 2.04, 1.75, 1.9, 'A06F42', 0.55, 'B98553', '7A4E2C')
m.group(0, 1)
for s in (-1, 1):
    m.ball((s * 0.42, -1.25, -4.16), 0.19, '2B170C', 6, 4, (1, 1.2, 0.5))
    m.ball((s * 1.22, -1.75, -2.75), 0.24, '120A06', 8, 5)
    m.box(s * 1.24 - 0.35, -2.12, -2.98, 0.7, 0.22, 0.5, '7A4E2C', 0.08)
    m.ball((s * 1.0, -2.6, -1.4), 0.42, '7A4E2C', 7, 5, (0.8, 1, 0.6))
    for z in (-0.7, 2.6): m.box(s * 1.15 - 0.45, 1.9, z - 0.45, 0.9, 1.6, 0.9, '5E3A20', 0.25)
m.tube([(-0.45, -0.45, -4.2), (0, -0.32, -4.24), (0.45, -0.45, -4.2)], 0.07, '2B170C', 4)
m.group(1, 0)
for s in (-1, 1): m.ball((s * 1.36, -1.84, -2.9), 0.08, 'FFFFFF', 5, 3)
m.group(0.12, 1, 'bob', at((0, -3.4, -1.8)), 0.12)
m.ball((0, -3.35, -1.8), 0.92, lambda n: mix('FDBA3B', 'EA7A12', 0.5 + 0.5 * n[1]), 12, 8, (1, 0.9, 1))
m.group(0.12, 0, 'bob', at((0, -3.4, -1.8)), 0.12)
m.tube([(0, -4.1, -1.8), (0.05, -4.55, -1.8)], 0.09, '5E3A20', 4)
m.blade([(0, -4.4, -1.8), (0.6, -4.8, -1.8), (1.2, -4.7, -1.8)], lambda t: 0.6 * math.sin(min(1, t + 0.1) * math.pi) + 0.03, 0.12, '4ADE80', side=(0, 1, 0))

m = pet('shiba', (0.9, 2.0, 5))
SB = lambda n: mix('F2A65A', 'C97526', 0.4 + 0.5 * n[1])
CR = lambda n: mix('FFFAF0', 'F3E1C5', 0.5 + 0.5 * n[1])
m.group(0.04, 1)
m.ball((0, 1.2, 0.9), 1.85, SB, 14, 9, (0.9, 0.9, 1.25))
m.ball((0, 1.7, -0.1), 1.5, CR, 12, 8, (0.85, 0.8, 1.1))
m.ball((0, -1.5, -1.5), 1.85, SB, 16, 10, (1.08, 0.95, 0.95))
for s in (-1, 1): m.ball((s * 0.95, -0.95, -2.3), 1.0, CR, 10, 7, (1, 0.85, 0.9))
m.ball((0, -0.85, -3.0), 0.82, CR, 10, 7, (1, 0.8, 1.05))
m.group(0, 1)
m.ball((0, -1.25, -3.75), 0.32, '1C1210', 8, 5, (1.2, 0.85, 0.8))
m.tube([(-0.55, -0.62, -3.62), (-0.28, -0.42, -3.78), (0, -0.62, -3.85), (0.28, -0.42, -3.78), (0.55, -0.62, -3.62)], 0.07, '1C1210', 4)
m.group(0.1, 1)
m.ball((0, -0.2, -3.6), 0.28, 'F9758C', 7, 5, (0.9, 1.3, 0.5))
eyes(m, -3.0, -1.85, 0.72, 0.27, '1C1210')
for s in (-1, 1):
    m.group(0.04, 1)
    m.ball((s * 0.7, -2.45, -2.9), 0.24, 'FFFAF0', 6, 4, (1.2, 0.8, 0.5))
    m.shard((s * 1.05, -2.6, -1.4), (s * 1.6, -4.7, -1.5), 0.72, 'D98936', 'F2A65A', 5)
    m.group(0.1, 0)
    m.shard((s * 1.08, -2.8, -1.85), (s * 1.5, -4.2, -1.85), 0.36, 'F9A8B4', 'FBCFD6', 5)
    m.group(0.04, 1)
    m.box(s * 0.8 - 0.36, 2.3, -0.9, 0.72, 1.5, 0.72, 'FFFAF0', 0.22, 'E3954A', 'FFFAF0')
    m.box(s * 0.85 - 0.36, 2.3, 1.8, 0.72, 1.5, 0.72, 'FFFAF0', 0.22, 'E3954A', 'FFFAF0')
m.group(0.04, 1, 'sway', at((0, 0.4, 2.8)), 16)
m.tube(catmull([(0, 0.6, 2.7), (0, -1.0, 3.6), (0.2, -1.9, 2.8), (0.3, -1.2, 2.1)], 5), lambda t: 0.75 * math.sin(min(1, 0.3 + t * 0.6) * math.pi) + 0.15, lambda t, a: mix('E3954A', 'FFFAF0', 0.5 + 0.5 * math.sin(a)), 9)
m.group(0.15, 1)
m.push((0, 0.05, -0.75), rx=-24); m.torus((0, 0, 0), 1.45, 0.24, 'DC2626', 20, 6); m.pop()
m.group(0.5, 1)
m.ball((0, 0.75, -2.05), 0.36, 'FACC15', 8, 6)

m = aura('butterflies')
mist(m, FEET - 0.05, 2, 12, lambda i, th: alpha(mix('7C3AED', '22D3EE', 0.5 + 0.5 * math.sin(th * 4)), 170), 14, 0.9)
BC = [('22D3EE', 'E0F2FE'), ('A78BFA', 'F5F3FF'), ('F472B6', 'FDF2F8'), ('38BDF8', 'FEF9C3')]
for k in range(13):
    a = TAU * k / 13
    R = 9.6 + 2.2 * ((k * 0.61) % 1)
    y = 20 - 25 * ((k * 0.382) % 1)
    s0 = 0.95 + 0.5 * ((k * 0.27) % 1)
    c0, c1 = BC[k % 4]
    sp = 18 + 8 * (k % 3)
    m.push((R * math.cos(a), y, R * math.sin(a)), ry=-math.degrees(a), rz=(-28, 12, 30)[k % 3], scale=s0)
    m.group(0.2, 1, 'spin', (0, 0, 0), sp)
    m.tube([(0, 0, -1.0), (0, 0, 1.0)], lambda t: 0.16, '1E1B4B', 5)
    for s in (-1, 1):
        m.group(0.95, 0, 'spin', (0, 0, 0), sp)
        lift = (0.75, 0.35, 1.1)[(k + (s > 0)) % 3]
        for pts, kk in (([(0, 0, -0.5), (s * 1.0, -lift * 0.7, -2.1), (s * 2.5, -lift * 1.6, -2.0), (s * 2.6, -lift * 1.6, -0.6), (s * 1.2, -lift * 0.7, 0.1), (0, 0, 0.1)], 1), ([(0, 0, 0.1), (s * 1.3, -lift * 0.8, 0.2), (s * 2.0, -lift * 1.2, 1.2), (s * 1.4, -lift * 0.8, 2.2), (s * 0.5, -lift * 0.3, 1.5), (0, 0, 0.7)], 2)):
            for i in range(1, len(pts) - 1):
                for o in ((0, -1, 0), (0, 1, 0)):
                    m.quad([pts[0], pts[i], pts[i + 1]], [c1, alpha(c0, 225), alpha(c0, 225)], o)
            m.group(0.1, 1, 'spin', (0, 0, 0), sp)
            m.tube(pts, 0.07, '312E81', 4, False)
            m.group(0.95, 0, 'spin', (0, 0, 0), sp)
    m.pop()
for k in range(20):
    a = TAU * k / 20
    c = (9.0 * math.cos(a * 3.1), 23 - (k * 7.7) % 27, 9.0 * math.sin(a * 3.1))
    m.group(1, 0, 'bob', c, 1.1)
    m.gem(c, 0.17, 0.8, BC[k % 4][1], 4)

m = back('turtleshell')
for s in (-1, 1): strap(m, s * 2.8, '7A5A34')
m.push((0, 5.6, Z + 0.3), rx=90, scale=(1.0, 1.0, 1.18))
m.group(0.04, 1)
m.lathe([(5.4, 0.0), (5.9, 0.4), (5.9, 1.0), (5.2, 1.3)], lambda i, th: mix('D9C48A', '9A7E45', 0.5 - 0.5 * light(th)), 36, 2.3)
m.lathe([(5.3, 1.2), (4.9, 2.2), (3.8, 3.4), (2.2, 4.2), (0, 4.5)], lambda i, th: mix('1F5A33', '3E8F4C', 0.3 + 0.13 * i), 36, 2.3)
m.group(0.06, 0)
def dome(x, z):
    r = min(1, math.hypot(x, z) / 5.3)
    return 1.2 + 3.42 * math.sqrt(max(0, 1 - r ** 2.2))
cells = [(0, 0)] + [(3.0 * math.cos(TAU * k / 6 + math.pi / 6), 3.0 * math.sin(TAU * k / 6 + math.pi / 6)) for k in range(6)]
for i, (cx, cz) in enumerate(cells):
    hexa = [(cx + 1.42 * math.cos(TAU * k / 6), cz + 1.42 * math.sin(TAU * k / 6)) for k in range(6)]
    top = (cx, dome(cx, cz) + 0.42, cz)
    for A, B in zip(hexa, hexa[1:] + hexa[:1]):
        ia, ib = ((cx + (q[0] - cx) * 0.7, cz + (q[1] - cz) * 0.7) for q in (A, B))
        a1, b1 = (ia[0], dome(*ia) + 0.36, ia[1]), (ib[0], dome(*ib) + 0.36, ib[1])
        m.quad([top, a1, b1], ['A3E07A', '6FC25C', '6FC25C'], (cx * 0.2, 1, cz * 0.2))
        m.quad([a1, b1, (B[0], dome(*B) + 0.02, B[1]), (A[0], dome(*A) + 0.02, A[1])], ['4FA34C', '4FA34C', '2C7038', '2C7038'], (A[0] + B[0] - 2 * cx + cx * 0.2, 0.8, A[1] + B[1] - 2 * cz + cz * 0.2))
m.pop()

m = face('cyclops')
m.group(0.12, 1)
m.lathe([(4.85, -3.1), (5.25, -3.4), (5.35, -4.6), (5.25, -5.8), (4.85, -6.1)], lambda i, th: grad([(0, 'F8FAFC'), (0.5, '94A3B8'), (1, '334155')], 0.75 - 0.7 * light(th + 2.6)), 56, 4, a0=math.pi * 0.98, a1=math.pi * 2.02)
m.group(1, 1, 'pulse')
m.lathe([(5.36, -4.15), (5.46, -4.6), (5.36, -5.05)], lambda i, th: mix('DC2626', 'FFE4E6', max(0, -math.sin(th)) ** 6), 56, 4, a0=math.pi * 1.08, a1=math.pi * 1.92)
m.group(0.12, 1)
for s in (-1, 1): m.box(s * 4.95 - 0.35, -5.7, -1.4, 0.7, 2.2, 3.4, '475569', 0.25, '94A3B8', '1E293B')
strap_round(m, -4.6, 0.9, '1E293B', 4.72)

GLIDE = {'soulwing': [30, 0.9, 0.35, 0.07, 6], 'moonwing': [23, 0.7, 0.45, 0.075, 5], 'swordwing': [8, 0.7, 0.3, 0.03, 4], 'stainedglass': [32, 1.5, 0.35, 0.04, 12]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
