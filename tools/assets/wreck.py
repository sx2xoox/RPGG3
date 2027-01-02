"""항만의 보스 '좌초선'. 부서진 화물선과 크레인, 컨테이너가 한 몸이 되었다. 시안의 사람을 자로 삼아 키를 잡았다."""
from mesh import *
import ruinmobs
from materials import *
from ruinmobs import CY, OR, Pen, cluster, crack, disc, machine

HULL, RED, STEEL = '#737b80', '#7a3d30', '#5d5a57'
CONT = dict(c_red='#98402f', c_blue='#2f5379', c_yel='#b28a35', c_org='#b25a35', c_grn='#4d6a53')


def rusty(d, w, h, r, k, deep='#5c3526', warm='#8a5235'):
    """위에서 흘러내린 녹. 덩어리와 밝은 심으로만 그린다."""
    for _ in range(k):
        x, a, L = r.randrange(max(1, w - 4)), r.randint(3, 9), r.randint(max(2, h // 5), max(3, h * 3 // 5)); d.rectangle((x, 0, x + a, L), fill=rgb(deep)); d.rectangle((x + 1, L, x + max(1, a // 2), min(h, L + r.randint(2, 6))), fill=rgb(deep)); d.rectangle((x + 1, 0, x + a - 1, L * 2 // 3), fill=rgb(warm))


def painter(mat, w, h, r, phase, **o):
    if mat not in CONT and mat not in ('hull', 'hullred', 'frame', 'tower', 'deck', 'turbine', 'core', 'cyan', 'lamp', 'tread'): return machine(mat, w, h, r, phase, **o)
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h), (0, 0, 0, 0)); d, e = Pen(b), Pen(g); n = w * h
    if mat == 'cyan': d.rectangle((0, 0, w, h), fill=rgb(CY[2])); d.rectangle((0, 0, max(0, w // 2), h), fill=rgb(CY[3])); return b, b.copy()
    if mat == 'lamp': d.rectangle((0, 0, w, h), fill=rgb('#ffe2b0')); return b, b.copy()
    if mat in CONT:      # 컨테이너: 골판과 모서리 틀
        c = CONT[mat]; d.rectangle((0, 0, w, h), fill=rgb(c))
        for x in range(2, w - 2, 4): d.rectangle((x, 1, x, h - 2), fill=rgb(lum(c, .14))); d.rectangle((x + 2, 1, x + 2, h - 2), fill=rgb(lum(c, -.2)))
        rusty(d, w, h, r, max(1, n // 520), lum(c, -.34), '#7c4630'); d.rectangle((0, 0, w, 1), fill=rgb(lum(c, .2))); d.rectangle((0, h - 2, w, h), fill=rgb(lum(c, -.36))); d.rectangle((0, 0, 1, h), fill=rgb(lum(c, -.1))); d.rectangle((w - 2, 0, w, h), fill=rgb(lum(c, -.28))); return b, g
    if mat in ('turbine', 'core'):      # 달아오른 원판. 날개 사이로 불이 샌다
        cx, cy, R = (w - 1) / 2, (h - 1) / 2, min(w, h) / 2; b = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = Pen(b)
        for k, c in ((1, OR[0]), (.86, OR[1]), (.62, OR[2]), (.36, OR[3])): d.ellipse((cx - R * k, cy - R * k, cx + R * k, cy + R * k), fill=rgb(c))
        g = b.copy(); e = Pen(g); N = 12 if mat == 'turbine' else 6
        for z in (d, e):
            for k in range(N):
                a = 2 * np.pi * k / N; q = lambda t, s: (cx + np.cos(a + t) * s, cy + np.sin(a + t) * s)
                if mat == 'turbine': z.polygon([q(0, R * .3), q(.06, R * .95), q(.3, R * .95)], fill=rgb('#3b2a25'))
                else: z.line([q(0, R * .42), q(.1, R)], fill=rgb('#4a2a1e'), width=2)
            c = R * (.24 if mat == 'turbine' else .16); z.ellipse((cx - c, cy - c, cx + c, cy + c), fill=rgb('#57443c' if mat == 'turbine' else OR[3]))
        return b, g
    if mat == 'tower':      # 함교: 흰 벽, 창 줄
        c = '#c3c3bb'; d.rectangle((0, 0, w, h), fill=rgb(c)); lit = o.get('lit', 1)
        for y in range(4, h - 4, 9):
            d.rectangle((0, y + 5, w, y + 5), fill=rgb(lum(c, -.2)))
            for x in range(3, w - 4, 7):
                on = lit and r.random() < .55; d.rectangle((x, y, x + 3, y + 3), fill=rgb('#f2c98a' if on else '#39444c'))
                if on: e.rectangle((x, y, x + 3, y + 3), fill=rgb('#c98f4a'))
        rusty(d, w, h, r, max(1, n // 900), '#8d6a52', '#a98264'); d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .2))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.35))); return b, g
    if mat == 'tread':
        d.rectangle((0, 0, w, h), fill=rgb('#3a3735'))
        for y in range(0, h, 6): d.rectangle((0, y, w, y + 1), fill=rgb('#1b1a19')); d.rectangle((0, y + 2, w, y + 2), fill=rgb('#6c655d')); d.rectangle((w // 3, y + 2, w * 2 // 3, y + 4), fill=rgb('#4f4a45'))
        return b, g
    c = dict(hull=HULL, hullred=RED, frame=STEEL, deck='#5b4a40')[mat]; d.rectangle((0, 0, w, h), fill=rgb(c))
    if h > 8: d.rectangle((0, h * 3 // 5, w, h), fill=rgb(lum(c, -.1)))
    if n > 60: cluster(d, w, h, rgb(lum(c, .08)), r, max(1, n // 420)); cluster(d, w, h, rgb(lum(c, -.13)), r, max(1, n // 420))
    if mat in ('hull', 'hullred') and n > 90:
        rusty(d, w, h, r, max(1, n // 420), '#573426' if mat == 'hull' else '#4f261d', '#8b5538' if mat == 'hull' else '#99553e')
        for x in range(16, w - 3, 18): d.rectangle((x, 0, x, h), fill=rgb(lum(c, -.34))); d.rectangle((x + 1, 0, x + 1, h), fill=rgb(lum(c, .12)))      # 철판 이음매
        for y in range(13, h - 3, 14): d.rectangle((0, y, w, y), fill=rgb(lum(c, -.34)))
    elif mat == 'frame' and n > 70: rusty(d, w, h, r, max(1, n // 380), '#5a3a2b', '#85553b')
    if w > 2 and h > 2: d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .28))); d.rectangle((0, 1, 0, h), fill=rgb(lum(c, .12))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.42))); d.rectangle((w - 1, 0, w, h), fill=rgb(lum(c, -.28)))
    if mat != 'deck' and w >= 10 and h >= 8:
        for x in range(2, w - 2, 7): d.rectangle((x, 2, x, 2), fill=rgb(lum(c, .36))); d.rectangle((x, 3, x, 3), fill=rgb(lum(c, -.4)))
    if phase == 2 and n > 260 and r.random() < .6:
        p = crack(w, h, r); core = p[len(p) // 3:]; d.line(p, fill=rgb(OR[0]), width=3); d.line(p, fill=rgb(OR[1])); d.line(core, fill=rgb(OR[2])); e.line(p, fill=rgb(OR[1])); e.line(core, fill=rgb(OR[2]))
    return b, g


def loft(m, bone, secs, mat, top=None, bottom=None, cap=None):
    """배 모양: (z, 위 반폭, 아래 반폭, 위 y, 아래 y)를 앞에서 뒤로 잇는다."""
    for (z0, a0, b0, t0, u0), (z1, a1, b1, t1, u1) in zip(secs, secs[1:]):
        for s in (1, -1):
            A, B, C, D = (s * a0, t0, z0), (s * b0, u0, z0), (s * b1, u1, z1), (s * a1, t1, z1); m.quad(bone, (A, B, C, D) if s > 0 else (D, C, B, A), mat)
        if top: m.quad(bone, ((a1, t1, z1), (a0, t0, z0), (-a0, t0, z0), (-a1, t1, z1)), top)
        if bottom: m.quad(bone, ((b0, u0, z0), (b1, u1, z1), (-b1, u1, z1), (-b0, u0, z0)), bottom)
    z, a, b, t, u = secs[-1]; m.quad(bone, ((-a, t, z), (-b, u, z), (b, u, z), (a, t, z)), cap or mat)


def lattice(m, bone, p, q, a, b, n, t=2.2, mat='frame'):
    """크레인 붐: 네 모서리 봉과 지그재그 살."""
    p, q = np.array(p, float), np.array(q, float); y = norm(q - p); x = norm(np.cross(y, [0, 0, 1])) if abs(y[2]) < .9 else np.array([1., 0, 0]); z = np.cross(x, y)
    P = lambda k, i, j: p + (q - p) * k + (x * i + z * j) * (a * (1 - k) + b * k) / 2; C = [(1, 1), (1, -1), (-1, -1), (-1, 1)]
    for i, j in C: m.limb(bone, P(0, i, j), P(1, i, j), (t, t), (t * .9, t * .9), mat)
    for k in range(n):
        for f in range(4):
            c, e = C[f], C[(f + 1) % 4]; c, e = (c, e) if k % 2 else (e, c); m.limb(bone, P(k / n, *c), P((k + 1) / n, *e), (t * .6, t * .6), (t * .6, t * .6), mat)


def grab(m, g, at, links, tine=None):
    """사슬에 매달린 여섯 갈래 집게. at 에서 아래로."""
    x, y, z = at; y -= 1
    for i in range(links): m.box(g, (x, y - 7 - i * 6.4, z), (5, 7, 1.8) if i % 2 else (1.8, 7, 5), 'rail')
    y -= links * 6.4 + 10; m.box(g, (x, y, z), (18, 10, 18), 'frame', top=(.7, .7)); disc(m, g, (x, y - 7, z), 11, 5, 'plate_d', 'y', 8)
    for i in range(6):
        a = np.pi * i / 3; v = np.array((np.sin(a), 0, np.cos(a))); o_ = np.array((x, y, z), float); f = m.bone(f'{tine}{i}', tuple(o_ + v * 9 - (0, 8, 0)), g) if tine else g; p = [o_ + v * 9 - (0, 7, 0), o_ + v * 21 - (0, 18, 0), o_ + v * 21 - (0, 32, 0), o_ + v * 9 - (0, 44, 0)]
        for k, w in enumerate((6, 6, 5)): m.limb(f, p[k + 1], p[k], (w * (.4 if k == 2 else 1), w * (.4 if k == 2 else 1)), (w, w), 'plate_d')


def wreck():
    m = Mesh('wreck', 41); F = 'frame'
    m.bone('hips', (0, 112, 0)); m.bone('torso', (0, 128, 0), 'hips'); m.bone('head', (0, 214, 0), 'torso'); m.bone('jaw', (0, 224, -14), 'head')
    # 골반과 허리
    m.box('hips', (0, 112, 0), (54, 20, 34), F, top=(1.1, 1.05)); m.box('hips', (0, 99, -2), (22, 14, 28), 'plate_d', top=(1.5, 1.1)); m.box('hips', (0, 112, -18), (18, 12, 4), 'plate')
    for s in (-1, 1): disc(m, 'hips', (s * 17, 113, -18), 6, 4, 'bronze', 'z'); m.box('hips', (s * 24, 121, 0), (10, 6, 30), 'plate_d')
    for i in range(4): m.box('hips' if i == 0 else 'torso', (0, 126 + i * 6.4, 1), (30 + i * 3, 5.4, 24 + i * 2), 'joint' if i % 2 else 'plate_d')
    for s in (-1, 1): m.limb('torso', (s * 13, 122, -10), (s * 20, 150, -14), (4, 4), (5, 5), 'rail'); m.limb('torso', (s * 20, 122, 8), (s * 27, 152, 8), (4, 4), (5, 5), 'rail')
    # 흉곽: 등뼈에서 앞으로 감싸는 갈비와 그 속의 결정
    m.box('torso', (0, 180, 6), (40, 62, 26), 'joint', top=(1.3, 1)); m.box('torso', (0, 182, 24), (26, 66, 12), F, top=(1.2, 1))
    for i in range(7):
        y, w = 150 + i * 9, 29 + 12 * np.sin((i + 1.2) / 7.4 * np.pi * .8); m.box('torso', (0, y, 31), (12, 6, 7), 'plate_d')
        for s in (-1, 1):
            p = [np.array(v, float) for v in ((s * 8, y + 4, 29), (s * w, y + 2, 20), (s * (w + 4), y - 1, 0), (s * w * .9, y - 4, -21), (s * w * .5, y - 5, -31))]
            for k in range(4): m.limb('torso', p[k + 1], p[k] + (p[k] - p[k + 1]) * .04, (4.4, 4.4), (4.8, 5), 'plate_d' if k % 2 else F, roll=45 if k in (1, 2) else 0)
    R = random.Random(6)
    for i in range(9):
        s = 1 if i % 2 else -1; y = 152 + i * 7; m.crystal('torso', (s * 16, y, 2 + R.uniform(-8, 8)), (s, R.uniform(.1, .7), R.uniform(-.5, .2)), R.uniform(20, 32), R.uniform(3.6, 5.4))
    for v, L, rr in (((-.7, .5, .5), 40, 7), ((-1, .12, .3), 34, 6), ((-.9, -.3, .4), 28, 5), ((.6, .5, .7), 30, 5), ((.2, .7, .9), 26, 5)): m.crystal('torso', (v[0] * 24, 176 + v[1] * 20, 18), v, L, rr)
    # 가슴의 화로
    b = m.bone('core', (0, 176, -30), 'torso'); disc(m, b, (0, 176, -27), 19, 14, 'plate_d', 'z', 10); disc(m, b, (0, 176, -34), 17.4, 5, 'bronze', 'z', 10); q = 14
    m.quad(b, ((q, 176 + q, -37), (q, 176 - q, -37), (-q, 176 - q, -37), (-q, 176 + q, -37)), 'core')
    for k in range(6): a = np.pi * k / 3; m.box(b, (np.sin(a) * 17, 176 + np.cos(a) * 17, -36), (5, 7, 5), F, r=(0, 0, -np.degrees(a)))
    # 머리: 뱃머리. 윗배와 턱 사이가 입이다
    U = [(-104, 2, 1.4, 276, 250), (-88, 15, 9, 274, 245), (-66, 27, 19, 271, 242), (-38, 35, 28, 268, 240), (-8, 38, 33, 266, 238), (24, 38, 34, 266, 214), (66, 36, 31, 266, 216)]
    loft(m, 'head', U[:5], 'hull', 'deck', 'furnace', 'joint'); loft(m, 'head', U[4:], 'hull', 'deck', 'joint', 'hull')
    J = [(-92, 2, 1.4, 228, 214), (-76, 12, 8, 228, 205), (-54, 22, 14, 229, 198), (-26, 29, 20, 231, 197), (4, 31, 22, 232, 200)]
    loft(m, 'jaw', J, 'hullred', 'furnace', 'hullred', 'joint')
    I = [(-84, 9, 6, 246, 229), (-60, 18, 15, 244, 230), (-30, 26, 22, 242, 231), (0, 29, 25, 240, 232)]; loft(m, 'head', I, 'furnace', None, None, 'furnace')
    for s in (-1, 1):
        for L, up, bone in ((U, 1, 'head'), (J, 0, 'jaw')):
            for (z0, a0, b0, t0, u0), (z1, a1, b1, t1, u1) in list(zip(L, L[1:]))[:4]:
                n = 3 if up else 2
                for k in range(n):
                    t = (k + .5) / n; z = z0 + (z1 - z0) * t; x = (b0 + (b1 - b0) * t if up else a0 + (a1 - a0) * t) - .6; y = u0 + (u1 - u0) * t if up else t0 + (t1 - t0) * t; h = R.uniform(8, 11) + (4 if (k + int(z)) % 3 == 0 else 0)
                    m.limb(bone, (s * (x - 1), y + (-h if up else h), z), (s * x, y + (1 if up else -1), z), (1, 1), (4, 6), 'tooth')
        # 난간, 닻, 배 옆구리를 잇는 경첩
        for (z0, a0, *_, ), (z1, a1, *_) in zip(U, U[1:]): m.limb('head', (s * a0, 275, z0), (s * a1, 272, z1), (1.4, 5), (1.4, 5), 'hull')
        m.box('head', (s * 26, 258, -72), (5, 10, 9), 'joint', r=(0, s * 28, 0)); m.box('head', (s * 29, 249, -71), (3, 14, 4), 'rail', r=(0, s * 28, 0)); m.box('head', (s * 30, 243, -71), (3.4, 4, 14), 'rail', r=(0, s * 28, 0)); disc(m, 'jaw', (s * 32, 224, -6), 12, 7, 'plate_d'); disc(m, 'jaw', (s * 33, 224, -6), 6, 8, 'bronze'); m.box('head', (s * 31, 226, 8), (12, 26, 26), F)
    m.box('head', (0, 212, 20), (52, 16, 46), F, top=(1.2, 1))
    m.limb('head', (0, 268, -72), (0, 312, -72), (4, 4), (2, 2), 'white'); m.box('head', (0, 298, -72), (20, 2, 2), 'white'); m.box('head', (0, 314, -72), (4, 4, 4), 'lamp', bright=1)
    for s in (-1, 1): m.limb('head', (s * 24, 272, -62), (0, 306, -72), (.8, .8), (.8, .8), 'rail')
    for i, (x, y, z, c) in enumerate(((-16, 274, -38, 'c_red'), (16, 274, -38, 'c_blue'), (-16, 274, -18, 'c_yel'), (16, 274, -18, 'c_red'), (-16, 274, 2, 'c_blue'), (16, 274, 2, 'c_org'), (-16, 288, -16, 'c_blue'), (16, 288, 0, 'c_red'), (-16, 288, 3, 'c_org'))): m.box('head', (x, y, z), (31, 14, 18.6), c)
    # 함교
    T = 'tower'; m.box('head', (0, 290, 40), (62, 48, 30), T); m.box('head', (0, 318, 38), (70, 10, 34), T); m.box('head', (0, 326, 41), (44, 8, 26), T); m.box('head', (0, 313, 38), (74, 2, 38), 'hull'); m.box('head', (0, 322.6, 38), (72, 1.6, 36), 'hull')
    m.limb('head', (0, 328, 40), (0, 360, 40), (4, 4), (2, 2), F); m.box('head', (0, 342, 40), (22, 3, 3), 'white'); m.box('head', (0, 351, 40), (13, 2, 2), 'white'); m.box('head', (0, 361, 40), (3, 3, 3), 'lamp', bright=1); m.box('head', (19, 336, 50), (14, 20, 14), 'hull', top=(.9, .9)); m.box('head', (19, 347, 50), (15, 4, 15), 'joint')
    for s in (-1, 1): m.box('head', (s * 30, 333, 30), (7, 6, 7), 'white')
    # 어깨: 쌓인 컨테이너
    for s, n, cs in ((1, 'r', ('c_org', 'c_blue', 'c_red')), (-1, 'l', ('c_yel', 'c_red', 'c_blue'))):
        a = m.bone(f'au_{n}', (s * 52, 198, 2), 'torso'); b = m.bone(f'al_{n}', (s * 84, 148, -2), a)
        t = -s * 10; m.box(a, (s * 72, 200, 0), (54, 20, 24), cs[0], r=(0, 0, t)); m.box(a, (s * 74.6, 220, -1), (54, 20, 24), cs[1], r=(0, 0, t)); m.box(a, (s * 73, 210, 23), (52, 20, 21), cs[2], r=(0, 0, t)); m.box(a, (s * 48, 198, 4), (26, 24, 26), F)
        # 위팔
        m.limb(a, (s * 84, 148, -2), (s * 70, 194, 2), (17, 18), (20, 22), 'joint'); m.limb(a, (s * 83, 154, -4), (s * 74, 188, -2), (26, 24), (29, 28), F); m.limb(a, (s * 72, 156, -14), (s * 62, 190, -12), (5, 5), (5, 5), 'rail'); disc(m, b, (s * 84, 148, -2), 13, 28, 'plate_d'); disc(m, b, (s * 84, 148, -2), 7, 32, 'bronze')
        if s > 0:      # 집게 팔
            W = (100, 92, -24); m.limb(b, W, (86, 144, -4), (18, 18), (16, 16), 'joint'); m.limb(b, (99, 97, -23), (88, 138, -7), (31, 30), (26, 25), 'hull'); m.box(b, (97, 104, -24), (35, 9, 33), F, r=(20, 0, 14)); m.limb(b, (109, 100, -8), (97, 140, 6), (5, 5), (5, 5), 'rail'); m.limb(b, (99, 103, -38), (90, 134, -20), (4, 4), (4, 4), 'rail')
            h = m.bone('hand_r', W, b); disc(m, h, W, 12, 30, 'plate_d'); m.box(h, (101, 80, -27), (30, 17, 24), F, r=(10, 0, 8))
            for i, (x, z, k) in enumerate(((88, -36, -1), (102, -39, 0), (115, -34, 1))):
                f = m.bone(f'f{i}', (x, 74, z), h); p = [np.array(v, float) for v in ((x, 76, z), (x + k * 7, 60, z - 8), (x + k * 6, 44, z - 3), (x + k * 1, 33, z + 9))]
                for j, w in enumerate((9, 8, 6)): m.limb(f, p[j + 1], p[j], (w * (.5 if j == 2 else .9), w * (.4 if j == 2 else .9)), (w, w * 1.1), 'plate' if j % 2 else F); disc(m, f, p[j], w * .62, w * 1.15, 'bronze', 'x', 6)
            f = m.bone('thumb', (100, 74, -16), h); m.limb(f, (104, 54, 0), (101, 76, -16), (9, 9), (10, 10), F); disc(m, f, (104, 54, 0), 5.4, 10, 'bronze', 'x', 6); m.limb(f, (101, 36, -10), (104, 54, 0), (3, 3), (8, 8), 'plate')
        else:      # 화로 팔과 사슬
            W = (-96, 76, -20); m.limb(b, W, (-85, 144, -4), (17, 17), (17, 17), 'joint'); m.limb(b, (-90, 118, -9), (-85, 140, -5), (26, 26), (24, 24), F); disc(m, b, (-92, 104, -12), 21, 26, 'hull', 'z', 10); disc(m, b, (-92, 104, -27), 20, 6, 'plate_d', 'z', 10); disc(m, b, (-92, 104, 3), 19, 6, 'plate_d', 'z', 10); q = 15.4
            w = m.bone('turbine', (-92, 104, -30), b); m.quad(w, ((-92 + q, 104 + q, -30.4), (-92 + q, 104 - q, -30.4), (-92 - q, 104 - q, -30.4), (-92 - q, 104 + q, -30.4)), 'turbine')
            for i in range(3): m.box(b, (-70.6, 98 + i * 6, -12), (2, 3.4, 13), 'slit')
            m.box(b, (-112, 106, -12), (8, 20, 16), 'plate_d', top=(.8, .8)); h = m.bone('hand_l', W, b); disc(m, h, (-97, 78, -18), 12, 12, 'bronze', 'y', 8); disc(m, h, (-98, 69, -20), 9, 8, 'plate_d', 'y', 8, r2=12); disc(m, h, (-99, 62, -21), 5, 8, 'bronze', 'y', 8, r2=8)
            prev, c, d = h, np.array((-99.5, 58, -21.)), np.array((-.1, -1, 0))
            for i in range(16):      # 쉬는 자세에서는 바닥을 스치다 위로 휘어 오른다
                a = np.radians(-84 + i * 11 if i > 1 else -80); d = np.array((-np.cos(a), np.sin(a), -.1)); L = 11.5; u = m.bone(f'ch{i}', tuple(c), prev); prev = u; hot = i >= 7; k = 1 - i * .022; mid = c + d * L * .5
                mat = 'rail' if not hot else 'plate_d'; deg = np.degrees(np.arctan2(d[0], -d[1])); X = lambda x, y, z: mid + rot(0, 0, deg) @ np.array((x, y, z))
                flat = i % 2
                for s2 in (-1, 1): o_ = (s2 * 3.6 * k, 0, 0) if flat else (0, 0, s2 * 3.6 * k); m.box(u, X(*o_), (2.8 * k, 13 * k, 2.8 * k), mat, r=(0, 0, deg)); o2 = (0, s2 * 5.6 * k, 0); m.box(u, X(*o2), ((9 * k, 2.6 * k, 2.8 * k) if flat else (2.8 * k, 2.6 * k, 9 * k)), mat, r=(0, 0, deg))
                if hot:
                    for s2 in (-1, 1): o_ = (s2 * 5.9 * k, 0, 0) if flat else (0, 0, s2 * 5.9 * k); m.box(u, X(*o_), (2 * k, 8 * k, 3.2 * k) if flat else (3.2 * k, 8 * k, 2 * k), 'cyan', r=(0, 0, deg), bright=1)
                c = c + d * L
    # 다리와 무한궤도 발
    for s, n in ((1, 'r'), (-1, 'l')):
        H, K, A = (s * 27, 108, 0), (s * 42, 66, -10), (s * 48, 24, 4); u, l, f = m.bone(f'lu_{n}', H, 'hips'), m.bone(f'll_{n}', K, f'lu_{n}'), m.bone(f'lf_{n}', A, f'll_{n}')
        disc(m, u, (s * 30, 108, 0), 14, 16, 'plate_d'); disc(m, u, (s * 32, 108, 0), 7, 20, 'bronze'); m.limb(u, K, H, (18, 18), (20, 20), 'joint'); m.limb(u, (s * 41, 72, -11), (s * 30, 104, -3), (28, 26), (28, 28), 'hull'); m.limb(u, (s * 47, 74, 6), (s * 38, 104, 10), (6, 6), (6, 6), 'rail')
        disc(m, l, K, 13, 30, 'plate_d'); disc(m, l, K, 7, 34, 'bronze'); m.limb(l, A, K, (16, 16), (16, 16), 'joint'); m.limb(l, (s * 47.4, 30, 0), (s * 43, 62, -12), (32, 27), (25, 23), F); m.box(l, (s * 45.6, 46, -18), (20, 24, 6), 'hull', r=(-14, 0, 0), top=(.86, 1))
        for k in (-1, 1): m.limb(l, (s * 47 + k * 7, 28, 18), (s * 43 + k * 7, 60, 6), (4.4, 4.4), (4.4, 4.4), 'rail')
        disc(m, l, (s * 48, 24, 4), 9, 34, 'bronze'); m.box(f, (s * 49, 22, 2), (28, 9, 34), F, top=(.8, .7)); m.box(f, (s * 49, 9, 0), (17, 13, 46), 'plate_d')
        for k in (-1, 1):
            x = s * 49 + k * 14; m.box(f, (x, 19.5, 0), (13, 3, 52), 'tread'); m.box(f, (x, 1.5, 0), (13, 3, 50), 'tread'); m.box(f, (x, 10.5, 0), (9, 15, 50), 'joint')
            for a_, b_ in (((-25, 19.5), (-34, 13)), ((-34, 13), (-32, 6)), ((-32, 6), (-24, 1.5)), ((25, 19.5), (34, 13)), ((34, 13), (32, 6)), ((32, 6), (24, 1.5))): m.limb(f, (x, a_[1], a_[0]), (x, b_[1], b_[0]), (13, 3), (13, 3), 'tread')
            for i, z in enumerate((-25, -9, 8, 25)): w = m.bone(f'w{i}_{n}{"a" if k > 0 else "b"}', (x, 10, z), f); rr = 7.6 if i in (0, 3) else 6; disc(m, w, (x, 10, z), rr, 11, 'plate_d', 'x', 8); disc(m, w, (x, 10, z), 3, 12.4, 'bronze', 'x', 6)
    # 등에 달린 집게 크레인
    c = m.bone('crane', (-38, 236, 34), 'torso'); m.box(c, (-40, 232, 34), (28, 24, 26), F, top=(.9, .9)); disc(m, c, (-44, 250, 34), 11, 22, 'plate_d'); m.limb(c, (-34, 240, 44), (-62, 312, 42), (5, 5), (4, 4), 'rail')
    lattice(m, c, (-46, 250, 34), (-86, 350, 24), 20, 15, 7); j = m.bone('jib', (-86, 350, 24), c); disc(m, j, (-86, 350, 24), 9, 20, 'bronze', 'z'); lattice(m, j, (-86, 352, 24), (-186, 304, -16), 15, 9, 8, 2); m.box(j, (-188, 302, -17), (12, 12, 12), F)
    grab(m, m.bone('grab', (-188, 300, -17), j), (-188, 300, -17), 7, 'tine')
    return m


def make(preview=None):
    m = wreck(); m.paint(painter, W=1024)
    if preview:
        for k, y in (('', -25), ('_back', 200), ('_side', 90), ('_front', 0)): m.preview(f'{preview}/wreck{k}.png', yaw=y, pitch=4, size=(900, 900))
    m.paint(painter, '_2', 2, 1024); m.export(); print('wreck', len(m.faces), m.WH)
    c = Mesh('claw', 3); c.bone('root', (0, 0, 0)); grab(c, 'root', (0, 190, 0), 20); c.paint(painter, W=256); os.remove(f'{ASSETS}/textures/mob/claw_glow.png'); c.export()
    b = Mesh('box_blue', 1); b.bone('root', (0, 0, 0)); b.box('root', (0, 0, 0), (60, 24, 26), 'c_blue'); b.paint(painter, W=256); os.remove(f'{ASSETS}/textures/mob/box_blue_glow.png'); b.export()

    # 부두 경적기와 물 고인 안벽 바닥
    t = Tex(16, c='#4f575c'); t.r(0, 15, 16, 1, '#485055'); t.r(15, 0, 1, 16, '#485055'); t.save('block/quay_wet')
    cube('quay_wet', '젖은 안벽 콘크리트')
    m = Model('m_dark'); m.box(3, 0, 3, 13, 2, 13, 'm_black'); m.box(5.6, 2, 6, 10.4, 11, 11, 'm_steel_d'); m.box(2.4, 11, 4, 13.6, 20, 11, 'm_yellow'); m.box(2, 20, 3.6, 14, 21, 11.4, 'm_black'); m.box(3.4, 12, 3.7, 8, 18.6, 4, 'm_dark'); m.box(4.4, 15.6, 3.3, 7, 17.6, 3.7, 'g_orange', emit=14, faces=('north',))
    m.box(10, 13, 1.4, 11.2, 14.2, 4, 'm_steel'); m.box(9.4, 13, .6, 11.8, 18, 1.8, 'm_red'); m.box(7.2, 21, 6.4, 8.8, 26, 8, 'm_steel_d')
    for k, w in enumerate((1.5, 2.2, 3)): m.box(8 - w, 26 - w + 1, 3.4 - k * 1.6, 8 + w, 26 + w + 1, 5 - k * 1.6, ('m_red', 'm_yellow', 'm_red')[k])
    m.box(5.8, 24.8, .1, 10.2, 29.2, .3, 'm_black'); m.box(6.8, 25.8, 5, 9.2, 28.2, 10, 'm_steel_d'); prop('dock_horn', '부두 경적기', m, [(2, 0, 2, 14, 24, 13)], light=6)


if __name__ == '__main__':
    import sys; make(sys.argv[1])
