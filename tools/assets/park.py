"""무지개동산의 시설: 관람차, 회전목마, 청룡열차, 매표소와 매점, 안내도, 개찰구, 가로등, 물웅덩이.

청룡열차는 월드 좌표로 선로를 만들고 여러 토막으로 나눈다. 토막과 기둥의 자리는 park.json 으로 게임에 넘긴다.
"""
from kit import *
from mesh import *
import fair, json, math, os, ruinmobs
from pathlib import Path
from fair import canopy, disc, horse, wheel

fair.FLAT.update({'vine': '#54703c', 'vine_d': '#3b532e', 'iron': '#3c4147', 'post': '#5b4a3f', 'post_d': '#43362f', 'track': '#5d6068', 'seat': '#9a4a38', 'car': '#b0643a', 'glass_d': '#1d2429', 'counter': '#8d8a80'})
U = 16


def painter(mat, w, h, r, phase, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = ImageDraw.Draw(b), ImageDraw.Draw(g)
    if mat == 'awn':      # 빨강과 크림 줄무늬 차양
        for x in range(0, w, 8):
            c = '#a8453a' if x // 8 % 2 else '#d9c9a3'; d.rectangle((x, 0, x + 7, h), fill=rgb(c)); d.rectangle((x, h * 2 // 3, x + 7, h), fill=rgb(lum(c, -.16))); d.rectangle((x, 0, x, h), fill=rgb(lum(c, .14)))
        return b, g
    if mat == 'lamp':
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb('#f0a446')); z.rectangle((1, 1, w - 2, h - 2), fill=rgb('#ffd488')); z.rectangle((w // 3, h // 4, w * 2 // 3, h * 3 // 4), fill=rgb('#fff3cf'))
        return b, g
    if mat == 'lamp_off':
        d.rectangle((0, 0, w, h), fill=rgb('#4a4f52')); d.rectangle((1, 1, w - 2, h // 2), fill=rgb('#686e70')); return b, g
    if mat == 'window':      # 깨진 매표창
        d.rectangle((0, 0, w, h), fill=rgb('#161b20')); d.polygon([(0, 0), (w // 2, 0), (w // 4, h // 2), (0, h // 3)], fill=rgb('#3c5a62')); d.polygon([(w, h), (w, h // 2), (w * 2 // 3, h)], fill=rgb('#34505a')); d.line([(w // 2, 0), (w // 4, h // 2)], fill=rgb('#7fa3aa')); return b, g
    if mat == 'goods':      # 진열대에 남은 것들
        d.rectangle((0, 0, w, h), fill=rgb('#1d2023')); x = 2
        while x < w - 5:
            k = r.choice((5, 6, 7)); q = r.choice((h // 2, h * 2 // 3, h // 3)); c = r.choice(('#a8453a', '#5f8f8c', '#c59a4e', '#d9c9a3')); d.rectangle((x, h - q, x + k - 2, h - 2), fill=rgb(c)); d.rectangle((x, h - q, x + k - 2, h - q), fill=rgb(lum(c, .3))); x += k + r.choice((0, 1, 4))
        d.rectangle((0, h - 2, w, h), fill=rgb('#4b3b30')); return b, g
    if mat == 'water':      # 하늘이 비친 물. 가로로 긴 결
        d.rectangle((0, 0, w, h), fill=rgb('#1c3540'))
        for _ in range(max(1, w * h // 260)):
            x, y, n = r.randrange(w), r.randrange(h), r.randrange(5, 14); c = r.choice(('#27505d', '#27505d', '#16282f')); d.rectangle((x, y, x + n, y + 1), fill=rgb(c)); d.rectangle((x + 2, y + 2, x + n - 3, y + 2), fill=rgb(c))
        if o.get('shine'):
            for y in range(2, h - 2, 5): x = w // 2 + (y * 7 % 5) - 2; [z.rectangle((x - 3, y, x + 3, y + 1), fill=rgb('#3f9fae')) for z in (d, e)]; [z.rectangle((x - 1, y, x + 1, y), fill=rgb('#9ff0f2')) for z in (d, e)]
        return b, g
    return fair.painter(mat, w, h, r, phase, **o)


def crystals(m, bone, at, rows):
    for (x, y, z), d, l, w in rows: m.crystal(bone, np.array(at, float) + (x, y, z), d, l, w)


def burst(m, bone, c, k, seed):
    """바퀴에 매달린 결정 뭉치: 사방으로 뻗는다."""
    r = random.Random(seed)
    for i in range(15):
        a = math.tau * i / 15 + r.uniform(-.15, .15); up = r.uniform(-.55, .75); l = k * (r.uniform(.6, 1) if i % 3 else 1.35); m.crystal(bone, c, (math.cos(a), math.sin(a), up), l, k * .17 + l * .03)
    for s in (-1, 1): m.crystal(bone, c, (.2, .3, s), k * .9, k * .2)


def park_wheel():
    """높이 40블록 관람차. 축은 y=22블록."""
    m = Mesh('park_wheel', 101); m.bone('root', (0, 0, 0)); m.bone('wheel', (0, 352, 0), 'root'); H, R = 352, 288
    wheel(m, (0, H, 0), R, 16, 15, bulbs='bulb_off', cabin=1.02, skip=(5,))
    for z in (-1, 1):
        for x in (-1, 1):
            a, b = np.array((x * 148, 0, z * 74)), np.array((x * 10, H + 6, z * 36)); m.limb('root', a, b, (20, 20), (15, 15), 'pipe', rust=2); m.box('root', a + (0, 6, 0), (40, 16, 40), 'steel_d', top=(.8, .8))
        for t in (.24, .5, .74): w = 148 - 138 * t; y = (H + 6) * t; zz = z * (74 - 38 * t); m.limb('root', (-w, y, zz), (w, y, zz), (9, 9), (9, 9), 'pipe_d')
        for t, q in ((0.02, .24), (.24, .5), (.5, .74)):
            for x in (-1, 1): m.limb('root', (x * (148 - 138 * t), (H + 6) * t, z * (74 - 38 * t)), (-x * (148 - 138 * q), (H + 6) * q, z * (74 - 38 * q)), (6, 6), (6, 6), 'pipe_d')
    for x in (-1, 1):
        for t in (.24, .5): m.limb('root', (x * (148 - 138 * t), (H + 6) * t, -(74 - 38 * t)), (x * (148 - 138 * t), (H + 6) * t, 74 - 38 * t), (8, 8), (8, 8), 'pipe_d')
    disc(m, 'root', (0, H, 0), 24, 92, 'bronze', 'z', 10); m.box('root', (0, H, -48), (34, 34, 4), 'cream', r=(0, 0, 45), rust=1)
    q = lambda a, r, z: np.array((math.sin(a) * r, H + math.cos(a) * r, z)); T = math.tau
    burst(m, 'wheel', q(T * .095, R * .86, -18), 78, 5); burst(m, 'wheel', q(-T * .13, R * .98, -16), 50, 6); burst(m, 'wheel', q(-T * .33, R * .72, -18), 66, 7)
    # 덩굴: 테와 살을 따라 감기고 아래로 늘어진다
    r = random.Random(9)
    for i in range(46):
        a = r.choice((.31, .36, .4, .62, .66, .71, .9, .18)) * T + r.uniform(-.14, .14); k = r.choice((1, 1, .72, .5)); p = q(a, R * k, r.choice((-16, 15))); n = r.randrange(2, 5); c = 'vine' if i % 3 else 'vine_d'
        for j in range(n): m.limb('wheel', p + (r.uniform(-4, 4), -12 * (j + 1), 0), p + (0, -12 * j, 0), (7 - j, 2.6), (9 - j, 3), c)
    for x, z in ((-148, -74), (148, 74), (-148, 74)):
        for j in range(6): m.limb('root', (x * (1 - .05 * j) + (j % 2 * 14 - 7), 18 * j, z * .98), (x * (1 - .05 * (j + 1)) + (7 - j % 2 * 14), 18 * (j + 1), z * .94), (9, 24), (8, 23), 'vine' if j % 2 else 'vine_d')
    # 타는 곳
    m.box('root', (0, 12, -4), (150, 24, 96), 'deck'); m.box('root', (0, 25, -4), (156, 3, 102), 'steel_d')
    return m


def park_carousel():
    m = Mesh('park_carousel', 102); m.bone('root', (0, 0, 0)); m.bone('spin', (0, 0, 0), 'root'); T = math.tau; R = 116
    disc(m, 'root', (0, 5, 0), R + 10, 10, 'grey', 'y', 24); disc(m, 'spin', (0, 13, 0), R, 7, 'deck', 'y', 24)
    for i in range(24): a = T * (i + .5) / 24; m.box('spin', (math.sin(a) * R * .995, 12, math.cos(a) * R * .995), (30, 8, 3), 'red' if i % 2 else 'gold', r=(0, math.degrees(a), 0))
    for i in range(40):
        a, b_ = T * i / 40, T * (i + 1) / 40
        if i in (0, 1, 39, 20, 21): continue
        f = lambda q, y: (math.sin(q) * (R + 6), y, math.cos(q) * (R + 6))
        for y in (16, 27): m.limb('root', f(a, y), f(b_, y), (1.6, 1.6), (1.6, 1.6), 'iron', skip='top bottom')
        for k in (0, .5): m.limb('root', f(a + (b_ - a) * k, 10), f(a + (b_ - a) * k, 30), (1.5, 1.5), (1.5, 1.5), 'iron', skip='bottom')
    # 가운데 기둥: 금테 장식판과 전구 줄
    disc(m, 'spin', (0, 52, 0), 30, 76, 'cream', 'y', 10)
    for i in range(10):
        a = T * (i + .5) / 10; d = np.array((math.sin(a), 0, math.cos(a))); s = np.array((d[2], 0, -d[0]))
        m.box('spin', d * 30 + (0, 50, 0), (17, 50, 2), 'panel', r=(0, math.degrees(a), 0), facet=i); m.box('spin', d * 31 + (0, 22, 0), (20, 7, 3), 'gold', r=(0, math.degrees(a), 0)); m.box('spin', d * 33 + (0, 80, 0), (22, 9, 4), 'gold', r=(0, math.degrees(a), 0))
        for k in range(5): m.box('spin', d * 32 + s * 9.6 + (0, 30 + k * 11, 0), (2.6, 2.6, 2.6), 'bulb')
    canopy(m, 'spin', (0, 100, 0), 126, 62, 27, 16)
    for i in range(48): a = T * i / 48; m.box('spin', (math.sin(a) * 118, 86, math.cos(a) * 118), (3.4, 3.4, 3.4), 'bulb'); m.box('spin', (math.sin(a) * 118, 91, math.cos(a) * 118), (1, 7, 1), 'dark')
    for i in range(20): a = T * (i + .5) / 20; m.box('spin', (math.sin(a) * 74, 95, math.cos(a) * 74), (3.4, 3.4, 3.4), 'bulb')
    for i in range(16): a = T * (i + .5) / 16; m.limb('spin', (math.sin(a) * 109, 16, math.cos(a) * 109), (math.sin(a) * 109, 102, math.cos(a) * 109), (2.6, 2.6), (2.6, 2.6), 'gold') if i % 2 else None
    for i in range(10):
        a = T * i / 10; b = m.bone(f'h{i}', (0, 0, 0), 'spin'); k = 1.06; horse(m, b, (math.sin(a) * 88, 46, math.cos(a) * 88), math.degrees(a) + 90, k, (-30 / 1, 54), coat=('horse', 'cream', 'horse', 'grey')[i % 4], saddle=('saddle', 'blue', 'teal')[i % 3], rear=i % 3 != 1)
    for i in range(6): a = T * (i + .5) / 6; b = m.bone(f'h{i + 10}', (0, 0, 0), 'spin'); horse(m, b, (math.sin(a) * 54, 45, math.cos(a) * 54), math.degrees(a) + 90, .84, (-28, 54), coat=('cream', 'horse')[i % 2], saddle=('teal', 'saddle')[i % 2], rear=i % 2 == 0)
    for a, r_, k in ((.6, 92, 1), (2.9, 76, 1.25), (4.4, 96, .9), (5.3, 60, 1.1)):
        o = np.array((math.sin(a) * r_, 16, math.cos(a) * r_)); crystals(m, 'spin', o, [((0, 0, 0), (.05, 1, .1), 44 * k, 7), ((7, 0, 3), (.5, 1, .2), 28 * k, 5), ((-7, 0, 2), (-.45, 1, 0), 30 * k, 5), ((2, 0, -7), (.1, 1, -.5), 22 * k, 4.4)])
    crystals(m, 'spin', (58, 122, -44), [((0, 0, 0), (.4, 1, -.2), 56, 10), ((-9, 4, 4), (-.1, 1, 0), 40, 8), ((8, -5, -6), (.9, .8, -.5), 34, 7)])
    return m


# ---------------------------------------------------------------- 청룡열차

CX, CZ = 0, 0
POINTS = [(768, -748, 3), (768, -760, 3), (768, -770, 5), (769, -782, 13), (769, -794, 21), (768, -804, 25), (762, -812, 25), (752, -815, 21), (742, -816, 14), (732, -816, 7), (721, -816, 8), (710, -816, 15), (699, -816, 19), (688, -816, 15), (676, -816, 9), (664, -816, 10), (650, -816, 16), (636, -816, 18), (622, -816, 15), (610, -815, 12), (600, -811, 10), (594, -803, 9), (592, -792, 10), (592, -778, 13), (593, -766, 13), (597, -757, 10), (604, -753, 8), (610, -757, 7), (611, -766, 7), (609, -778, 8), (606, -790, 8), (609, -800, 7), (618, -806, 6), (632, -807, 6), (648, -807, 9), (662, -807, 7), (676, -807, 6), (690, -807, 9), (704, -807, 10), (718, -807, 7), (732, -806, 5), (744, -803, 7), (752, -797, 9), (756, -787, 9), (757, -775, 7), (757, -762, 5), (757, -750, 3), (758, -742, 3), (763, -738, 3), (767, -741, 3)]
GAP = (713, 733)      # 바깥 선로가 끊긴 자리 (x, 북쪽 변에서만)


def spline():
    """닫힌 곡선을 1.25블록마다 찍은 점."""
    P = [np.array((x, h, z), float) for x, z, h in POINTS]; n = len(P); dense = []
    for i in range(n):
        a, b, c, d = P[i - 1], P[i], P[(i + 1) % n], P[(i + 2) % n]
        for k in range(24): t = k / 24; dense.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    out, left = [dense[0]], 1.25
    for p, q in zip(dense, dense[1:] + dense[:1]):
        L = np.linalg.norm(q - p); at = 0
        while L - at >= left: at += left; out.append(p + (q - p) * at / L); left = 1.25
        left -= L - at
    return out


def coaster():
    """토막 메시들과 {이름: 자리}, 기둥 자리."""
    P = spline(); n = len(P); cells, where, posts = {}, {}, []
    up = np.array((0, 1., 0))
    def gone(p): return p[2] < -811.5 and GAP[0] < p[0] < GAP[1]
    def piece(p):      # 가로세로 64블록 칸마다 한 토막
        k = (int(p[0] // 64), int(p[2] // 64))
        if k not in cells:
            m = Mesh(f'park_track_{len(cells)}', 110 + len(cells)); m.bone('root', (0, 0, 0)); cells[k] = m; where[m.name] = (k[0] * 64 + 32, k[1] * 64 + 32)
        x, z = where[cells[k].name]; return cells[k], lambda v: (np.array(v) - (x + .5, 0, z + .5)) * U
    def flat(p, q): d = np.array((q[0] - p[0], 0, q[2] - p[2])); return d / np.linalg.norm(d)
    def side(i): d = flat(P[i - 1], P[(i + 1) % n]); return np.array((-d[2], 0, d[0]))
    for i in range(n):
        p, q = P[i], P[(i + 1) % n]
        if gone(p) or gone(q): continue
        m, L = piece(p); s, s2 = side(i), side((i + 1) % n)
        for k in (-1, 1): m.limb('root', L(p + s * k * .62), L(q + s2 * k * .62), (3.4, 3.4), (3.4, 3.4), 'track', skip='top bottom')
        m.limb('root', L(p - up * .55), L(q - up * .55), (5, 5), (5, 5), 'pipe_d', skip='top bottom')
        m.limb('root', L(p - s * .95 - up * .16), L(p + s * .95 - up * .16), (4.4, 2.4), (4.4, 2.4), 'wood' if i % 5 else 'wood_d')
        if i % 2 == 0: m.limb('root', L(p - s * 1.05 + up * .1), L(p - s * 1.05 + up * .9), (1.4, 1.4), (1.4, 1.4), 'iron', skip='bottom'); m.limb('root', L(p + s * 1.05 + up * .1), L(p + s * 1.05 + up * .9), (1.4, 1.4), (1.4, 1.4), 'iron', skip='bottom')
        for k in (-1, 1): m.limb('root', L(p + s * k * 1.05 + up * .86), L(q + s2 * k * 1.05 + up * .86), (1.4, 1.4), (1.4, 1.4), 'iron', skip='top bottom')
    # 나무 받침: 두 다리가 벌어지고 다섯 블록마다 가로대와 엇갈린 버팀
    last = None
    for i in range(0, n, 5):
        p = P[i]
        if gone(p): last = None; continue
        m, L = piece(p); s = side(i); h = p[1] - .6; w = lambda y: 1.0 + (h - y) * .085; feet = [p * (1, 0, 1) + s * k * w(0) for k in (-1, 1)]
        for k in (-1, 1): m.limb('root', L(p * (1, 0, 1) + s * k * w(0)), L(p * (1, 0, 1) + s * k * 1. + up * h), (6.4, 6.4), (5.4, 5.4), 'post', skip='bottom'); posts.append((int(math.floor(feet[k > 0][0])), int(math.floor(feet[k > 0][2])), int(h)))
        m.limb('root', L(p * (1, 0, 1) - s * 1.5 + up * h), L(p * (1, 0, 1) + s * 1.5 + up * h), (5, 5), (5, 5), 'post_d')
        y = 4.5; ys = [0]
        while y < h - 1.5: ys.append(y); y += 5
        for y in ys[1:]: m.limb('root', L(p * (1, 0, 1) - s * (w(y) + .25) + up * y), L(p * (1, 0, 1) + s * (w(y) + .25) + up * y), (4, 4), (4, 4), 'post_d')
        for a, b in zip(ys, ys[1:] + [h]):
            if b - a > 2.4:
                for k in (-1, 1): m.limb('root', L(p * (1, 0, 1) + s * k * w(a) + up * a), L(p * (1, 0, 1) - s * k * w(b) + up * b), (2.8, 2.8), (2.8, 2.8), 'post_d', skip='top bottom')
        if last is not None:      # 앞 받침과 잇는 세로 버팀
            j, hh = last; pj, sj = P[j], side(j); low = min(h, hh)
            for k in (-1, 1):
                for y in [v for v in (4.5, 14.5) if v < low - 2]: m.limb('root', L(pj * (1, 0, 1) + sj * k * (1 + (hh - y) * .085) + up * y), L(p * (1, 0, 1) + s * k * w(y) + up * y), (3.4, 3.4), (3.4, 3.4), 'post_d', skip='top bottom')
        last = (i, h)
    # 끊긴 자리에 걸린 열차: 내리막을 따라 네 칸, 맨 앞은 땅에 처박혔다
    ks = [i for i in range(n) if P[i][2] < -811.5 and GAP[1] <= P[i][0] < 752]; ks.sort(key=lambda i: P[i][0])
    at = [ks[1], ks[4], ks[7], ks[10]]
    m, L = piece(P[at[1]])
    def car(c, d, roll=0):
        d = d / np.linalg.norm(d); s = np.cross(d, up); s /= np.linalg.norm(s); v = np.cross(s, d); c = np.array(c)
        def B(a, b, y, z, hh, ll, mat, **o):      # s, v, d 로 기운 상자
            x0, x1 = a, b; q = [(x1, y, z), (x0, y, z), (x0, y, z - ll), (x1, y, z - ll), (x1, y + hh, z), (x0, y + hh, z), (x0, y + hh, z - ll), (x1, y + hh, z - ll)]; m.hexa('root', [L(c + s * a_ + v * b_ + d * c_) for a_, b_, c_ in q], mat, **o)
        B(-.95, .95, .25, 1.5, .35, 3, 'iron'); B(-.95, .95, .6, 1.5, .8, .3, 'car', rust=1); B(-.95, -.7, .6, 1.3, .7, 2.7, 'car', rust=1); B(.7, .95, .6, 1.3, .7, 2.7, 'car', rust=1)
        for z in (.35, -1.0): B(-.7, .7, .6, z, .4, .7, 'seat'); B(-.7, .7, .6, z - .5, 1.25, .3, 'seat'); B(-.72, .72, 1.25, z + .45, .14, .14, 'track')
    for i in at: d = P[i - 1] - P[i + 1]; car(P[i], -d)
    end = P[ks[0]]; car((end[0] - 3.4, 1.2, end[2] + .6), np.array((-1, -.35, .25)))
    # 무너진 받침 더미
    r = random.Random(77); m2, L2 = piece(np.array((722, 0, -816)))
    for i in range(58):
        x = r.gauss(723, 4.2); z = r.gauss(-815, 2.4); a = r.uniform(0, math.pi); t = r.uniform(-.1, .75); l = r.uniform(2.2, 5.4); y = max(.15, 2.4 - abs(x - 723) * .42) * r.uniform(.1, 1); d = np.array((math.cos(a), math.sin(t), math.sin(a))) * l / 2; c = np.array((x, y + abs(d[1]) * .8, z)); m2.limb('root', L2(c - d), L2(c + d), (5.4, 5), (5.4, 5), ('post', 'post_d', 'wood')[i % 3])
    return list(cells.values()), where, sorted(set(posts))


# ---------------------------------------------------------------- 작은 시설

def booth(name, text, seed, accent):
    """매표소 한 채: 폭 4, 깊이 3, 높이 3.6블록."""
    m = Mesh(name, seed); m.bone('root', (0, 0, 0)); b = 'root'
    m.box(b, (0, 3, 0), (70, 6, 54), 'grey'); m.box(b, (0, 15, 0), (62, 20, 46), 'booth', rust=2); m.box(b, (0, 42, 4), (62, 34, 38), 'booth', rust=2)
    for x in (-30, 30): m.box(b, (x, 32, -22), (5, 54, 5), accent)
    for x in (-14, 14): m.box(b, (x, 40, -16), (23, 24, 2), 'window'); m.box(b, (x, 53, -18), (26, 3, 4), accent); m.box(b, (x, 27.4, -18), (26, 3, 6), 'counter'); m.box(b, (x + 2, 31, -18.4), (8, 4, 1.4), 'glass_d')
    m.box(b, (0, 40, -17), (4, 26, 4), accent); m.box(b, (0, 18, -23.6), (40, 11, 1), 'cream', rust=1); m.box(b, (0, 61, -2), (78, 5, 62), accent, rust=1); m.box(b, (0, 65, -2), (72, 4, 56), 'grey')
    m.box(b, (0, 74, -24), (48, 16, 4), 'wood', over={'front': dict(mat='sign', text=(text, '#4a2418', '#dccca6'), size=(96, 34))}); m.box(b, (0, 74, -22.6), (53, 20, 2), 'gold')
    for s in (-1, 1): m.limb(b, (s * 20, 64, -18), (s * 20, 78, -21), (2, 2), (2, 2), 'iron'); m.box(b, (s * 31.6, 42, 6), (1, 18, 20), 'window')
    for i in range(5): m.limb(b, (-28 + i * 5, 48 - i % 3 * 7, 23.4), (-29 + i * 5, 62, 23.2), (6, 1.4), (7, 1.6), 'vine' if i % 2 else 'vine_d')
    return m


def stall(name, text, seed):
    """줄무늬 차양을 친 매점."""
    m = Mesh(name, seed); m.bone('root', (0, 0, 0)); b = 'root'
    m.box(b, (0, 11, 0), (72, 20, 34), 'red', rust=2); m.box(b, (0, 11, -17.6), (60, 11, 1), 'cream', rust=1, over={'front': dict(mat='sign', text=(text, '#8c2e26', '#dccca6'), size=(120, 34))}); m.box(b, (0, 22.4, -2), (78, 3, 42), 'counter')
    for x in (-34, 34):
        for z in (-16, 14): m.limb(b, (x, 1, z), (x, 52 if z > 0 else 44, z), (3, 3), (3, 3), 'iron')
    m.box(b, (0, 36, 14), (66, 26, 2), 'wood_d'); m.box(b, (0, 32, 11), (62, 14, 5), 'wood', over={'front': dict(mat='goods')}); m.box(b, (0, 45, 11), (62, 10, 5), 'wood', over={'front': dict(mat='goods')})
    a, c = [(41, 55, 18), (41, 42, -30), (-41, 42, -30), (-41, 55, 18)], (0, -2, 0); m.quad(b, a, 'awn', size=(88, 48)); m.quad(b, [np.array(p) + c for p in (a[3], a[2], a[1], a[0])], 'awn', size=(88, 48))
    for i in range(11): x = 37.3 - i * 7.45; m.box(b, (x, 38.6, -30), (7.2, 7, 1), 'red' if i % 2 else 'cream', top=(1, 1))
    m.box(b, (-22, 29, -12), (12, 10, 10), 'steel'); m.box(b, (-22, 35.4, -12), (9, 3, 8), 'steel_d'); m.box(b, (17, 25.4, -10), (16, 3, 9), 'wood'); m.box(b, (20, 28, -10), (5, 4, 5), 'teal')
    return m


def board():
    m = Mesh('park_board', 133); m.bone('root', (0, 0, 0)); b = 'root'
    for x in (-25, 25): m.box(b, (x, 24, 0), (5, 48, 5), 'post'); m.box(b, (x, 2, 0), (9, 4, 9), 'grey')
    m.box(b, (0, 30, 0), (48, 32, 3), 'wood_d', over={'front': dict(mat='map', size=(92, 60))}); m.box(b, (0, 47, -1), (50, 3, 5), 'wood'); m.box(b, (0, 13, -1), (50, 3, 5), 'wood')
    n = 8
    for i in range(n):      # 물들인 작은 지붕
        x0, x1 = 34 - i * 8.5, 34 - (i + 1) * 8.5
        for s in (-1, 1): q = [(x0, 59, 0), (x0, 50, 14 * s), (x1, 50, 14 * s), (x1, 59, 0)]; m.quad(b, q if s < 0 else [q[3], q[2], q[1], q[0]], ('red', 'cream', 'teal', 'cream')[i % 4]); r = [np.array(v) - (0, 1.4, 0) for v in q]; m.quad(b, [r[3], r[2], r[1], r[0]] if s < 0 else r, 'wood_d')
    return m


def turnstile():
    m = Mesh('park_turnstile', 134); m.bone('root', (0, 0, 0)); b = 'root'
    m.box(b, (0, 9, 0), (9, 18, 14), 'steel', rust=2); m.box(b, (0, 19, 0), (11, 3, 16), 'bronze', rust=1); m.box(b, (0, 14, -7.4), (5, 4, 1), 'glass_d'); m.box(b, (0, 14, -8), (3, 1.6, .6), 'eye', light='#4fd7dc')
    for a in (0, 120, 240): t = math.radians(a + 20); m.limb(b, (6, 13, 0), (16, 13 + math.sin(t) * 7, math.cos(t) * 7), (1.8, 1.8), (1.8, 1.8), 'track')
    return m


def lantern(on):
    m = Mesh('park_lantern' if on else 'park_lantern_off', 135); m.bone('root', (0, 0, 0)); b = 'root'; g = 'lamp' if on else 'lamp_off'
    m.box(b, (0, 4, 0), (13, 8, 13), 'iron'); m.box(b, (0, 14, 0), (9, 14, 9), 'iron', top=(.7, .7)); m.box(b, (0, 46, 0), (4.4, 52, 4.4), 'iron'); m.box(b, (0, 24, 0), (7.4, 3, 7.4), 'iron'); m.box(b, (0, 68, 0), (13, 2.6, 2.6), 'iron'); m.box(b, (0, 72.6, 0), (7, 4, 7), 'iron', top=(1.3, 1.3))
    m.box(b, (0, 81, 0), (8, 13, 8), g, top=(1.45, 1.45))
    for x in (-1, 1):
        for z in (-1, 1): m.limb(b, (x * 4.6, 74.6, z * 4.6), (x * 6.4, 88, z * 6.4), (1.2, 1.2), (1.2, 1.2), 'iron')
    m.box(b, (0, 89, 0), (15.6, 2.4, 15.6), 'iron'); m.box(b, (0, 93, 0), (13, 6, 13), 'iron', top=(.3, .3)); m.box(b, (0, 97.4, 0), (2, 4, 2), 'iron')
    return m


def arch():
    """정문 위의 아치: 무지개동산."""
    m = Mesh('park_arch', 137); m.bone('root', (0, 0, 0)); b = 'root'; n = 14; W = 118
    for s in (-1, 1): m.box(b, (s * W, 40, 0), (20, 80, 20), 'cream', rust=2); m.box(b, (s * W, 4, 0), (26, 8, 26), 'grey'); m.box(b, (s * W, 82, 0), (25, 6, 25), 'gold'); m.box(b, (s * W, 90, 0), (16, 12, 16), 'red', top=(.3, .3)); [m.box(b, (s * W, 16 + i * 18, 0), (21, 5, 21), ('red', 'teal', 'blue')[i % 3]) for i in range(4)]
    p = lambda i, r: np.array((math.cos(math.pi * i / n) * W * r, 74 + math.sin(math.pi * i / n) * 64 * r, 0))
    for k, c in enumerate(('red', 'gold', 'teal', 'blue')):
        for i in range(n):
            if (i, k) in ((9, 0), (10, 0), (10, 1), (3, 3)): continue      # 떨어져 나간 조각
            m.limb(b, p(i, 1 - k * .09), p(i + 1, 1 - k * .09), (9.6, 7), (9.6, 7), c, rust=1, skip='top bottom')
    for j, t in enumerate('무지개동산'): x = 62 - j * 31; m.box(b, (x, 92 + (0, 6, 9, 6, 0)[j], -9), (27, 27, 4), 'gold', r=(0, 0, (-3, 2, 0, -2, -11)[j]), over={'front': dict(mat='sign', text=(t, '#a8332a', '#dccca6'), size=(44, 44))})
    for i in range(1, n): m.box(b, p(i, 1.05) + (0, 0, -3), (4, 4, 4), 'bulb_off' if i % 4 else 'bulb')
    m.limb(b, (-W, 76, 2), (W, 76, 2), (5, 5), (5, 5), 'iron')
    return m


def hut():
    """관람차 기계실."""
    m = Mesh('park_hut', 138); m.bone('root', (0, 0, 0)); b = 'root'; m.box(b, (0, 22, 0), (72, 44, 52), 'steel', rust=3); m.box(b, (0, 46, 0), (80, 5, 60), 'teal', rust=2); m.box(b, (20, 19, -26.6), (24, 38, 2), 'steel_d', rust=1); m.box(b, (11, 20, -28), (2, 6, 2), 'gold'); m.box(b, (-16, 28, -26.4), (24, 14, 1.6), 'grille'); m.box(b, (-22, 53, 6), (18, 9, 18), 'steel_d'); m.box(b, (-22, 58, 6), (13, 2, 13), 'grille'); m.box(b, (37, 30, 10), (4, 22, 16), 'bronze', rust=1)
    return m


def puddle(name, w, d, seed):
    """가장자리가 계단진 얕은 물웅덩이. 2점 단위로 깎는다."""
    m = Mesh(name, seed); m.bone('root', (0, 0, 0)); r = random.Random(seed); n = d // 4; k = [r.uniform(-.2, .2) for _ in range(5)]
    def ext(i):
        t = (i + .5) / n * 2 - 1; base = math.sqrt(max(0, 1 - t * t)); return [round(w / 2 * (base * (.82 + .18 * math.sin(i * f + k[q] * 20)) + k[q] * .4 * (1 - t * t)) / 4) * 4 for q, f in ((0, .9), (1, 1.3))]
    for i in range(n):
        a, c = ext(i); z = -d / 2 + i * 4
        if a + c > 6: m.quad('root', [(a, .5, z + 4), (a, .5, z), (-c, .5, z), (-c, .5, z + 4)], 'water', shine=i % 5 in (1, 2))
    for f in m.faces:
        if f['n'][1] < 0: f['p'] = [f['p'][i] for i in (3, 2, 1, 0)]; f['n'] = -f['n']
    return m


def ground():
    """광장 돌판, 깨진 돌판, 금 안쪽의 지층."""
    c = '#6d7377'
    def slab(t, x, y, w, h, k): q = lum(c, k); t.r(x, y, w, h, q); t.r(x, y, w, 1, lum(q, .13)); t.r(x, y, 1, h, lum(q, .07)); t.r(x, y + h - 1, w, 1, lum(q, -.2)); t.r(x + w - 1, y, 1, h, lum(q, -.13))
    t = Tex(32, c=lum(c, -.42))
    for x, y, w, h, k in ((0, 0, 15, 15, 0), (16, 0, 15, 15, -.05), (0, 16, 15, 15, -.07), (16, 16, 15, 15, .03)): slab(t, x, y, w, h, k); t.r(x + 4, y + 9, 7, 2, lum(c, k - .06)); t.r(x + 6, y + 11, 4, 1, lum(c, k - .06))
    t.save('block/park_stone'); cube('park_stone', '광장 돌판')
    t = Tex(32, c=lum(c, -.5))
    slab(t, 0, 0, 15, 15, -.06); slab(t, 16, 0, 15, 9, -.1); slab(t, 16, 16, 15, 15, -.02); slab(t, 0, 16, 9, 15, -.12)
    for q in ([(3, 0), (5, 0), (8, 6), (7, 10), (10, 15), (8, 15), (5, 10), (6, 6)], [(31, 20), (31, 22), (25, 24), (22, 30), (20, 31), (23, 24)]): t.poly(q, lum(c, -.5))
    t.r(20, 11, 7, 3, lum(c, -.24)); t.r(20, 11, 7, 1, lum(c, -.1)); t.r(11, 20, 3, 7, lum(c, -.28)); t.r(11, 20, 3, 1, lum(c, -.14)); t.r(2, 24, 5, 4, '#4f6138'); t.r(3, 23, 3, 1, '#647a46')
    t.save('block/park_stone_b'); cube('park_stone_b', '깨진 광장 돌판', spin=True)
    d = '#4d575c'; t = Tex(32, c=lum(d, -.45))
    for x, y, w, h, k in ((0, 0, 13, 9, .06), (14, 0, 17, 6, -.04), (14, 7, 9, 10, -.12), (24, 7, 7, 10, .03), (0, 10, 13, 7, -.08), (0, 18, 19, 6, .02), (20, 18, 11, 13, -.07), (0, 25, 10, 6, -.14), (11, 25, 8, 6, .05)): q = lum(d, k); t.r(x, y, w, h, q); t.r(x, y, w, 1, lum(q, .16)); t.r(x, y + h - 1, w, 1, lum(q, -.24)); t.r(x + w - 1, y, 1, h, lum(q, -.14))
    t.save('block/park_cut'); cube('park_cut', '갈라진 땅속 바위')
    m = Model('m_iron_d')      # 공원 난간
    for y in (3, 12): m.box(0, y, 7, 16, y + 1.4, 9, 'm_iron_d')
    for x in (1, 5, 9, 13): m.box(x, 0, 7.3, x + 1.2, 14.6, 8.7, 'm_iron_d')
    prop('park_fence', '공원 난간', m, [(0, 0, 6.5, 16, 16, 9.5)])
    m = Model('m_iron_d'); m.box(0, 10, 7, 16, 11.4, 8.4, 'm_iron_d'); prop('park_lane', '개찰구 가로대', m, [(0, 0, 6.5, 16, 16, 9.5)])


def make(preview=None):
    ground()
    out = [(park_wheel(), '멈춘 관람차', 0, 512), (park_carousel(), '회전목마', 12, 512), (booth('park_booth_a', '매표소', 131, 'bronze'), '매표소', 0, 256), (booth('park_booth_b', '티켓', 132, 'teal'), '입장권 창구', 0, 256), (stall('park_stall_a', '솜사탕', 139), '솜사탕 매점', 0, 256), (stall('park_stall_b', '어묵 떡볶이', 140), '분식 매점', 0, 256),
        (board(), '놀이공원 안내도', 0, 256), (turnstile(), '개찰구', 4, 128), (lantern(True), '공원 가로등', 14, 128), (lantern(False), '꺼진 공원 가로등', 0, 128), (arch(), '무지개동산 정문', 5, 256), (hut(), '관람차 기계실', 0, 256), (puddle('park_puddle_a', 84, 60, 141), '물웅덩이', 0, 128), (puddle('park_puddle_b', 52, 72, 142), '물웅덩이', 0, 128)]
    tracks, where, posts = coaster(); out += [(m, '청룡열차 선로', 0, 512) for m in tracks]
    for m, ko, light, W in out:
        m.paint(painter, W=W); m.export(); print(m.name, len(m.faces), m.WH)
        g = f'{ASSETS}/textures/mob/{m.name}_glow.png'
        if Image.open(g).getchannel('A').getbbox() is None: os.remove(g)
        prop(m.name, ko, Model('concrete_dark'), [], light=light, solid=False); blocks[m.name]['mesh'] = True; item_def(m.name, 'rift:item/crystal')
        if preview: m.preview(f'{preview}/pk_{m.name}.png', yaw=24, pitch=12, size=(700, 700))
    p = Path(ASSETS).parents[1] / 'data/rift/park.json'; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(dict(tracks={k: list(v) for k, v in where.items()}, posts=[list(q) for q in posts]), separators=(',', ':')))


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
