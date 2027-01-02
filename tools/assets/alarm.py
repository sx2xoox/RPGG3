"""도시 침식 경보: 하늘이 갈라진 사거리에 놓이는 것들과, 그때만 나오는 등불해파리와 바위거인."""
from mobs import *
from kit import *
from rides import Ride
import traffic
from traffic import Car, solid, flat, sign, lum, GL

ROCK, ICE = '#5c666c', ['#1b6f84', '#35b3c6', '#7be6ee', '#d9fdfb']


def rocky(mat, w, h, r, phase, facet=0, part=0, seams=0, dim=1.0, **o):
    """바위는 넓은 면 몇 장으로 나눠 칠하고, 틈에서만 푸른 빛이 샌다."""
    if mat not in ('rock', 'rock_d', 'spike'): return painter(mat, w, h, r, phase, facet=facet, part=part, dim=dim, **o)
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g); c = lum(ROCK, -.3 if mat == 'rock_d' else 0)
    if mat == 'spike':
        c = lum(ROCK, (-.22, -.04, .12)[round(facet * 2)]); d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, 0, w, h // 3 if part else 1), fill=rgb(lum(c, .12))); return b, g
    d.rectangle((0, 0, w, h), fill=rgb(c))
    if w > 5 and h > 5:
        # 비스듬히 깨진 면 두 장과 아래 그늘
        x = r.randint(w // 4, w * 3 // 4); k = r.choice((-1, 1)) * w // 5
        d.polygon([(0, 0), (x + k, 0), (x - k, h), (0, h)], fill=rgb(lum(c, .09))); d.polygon([(w, h), (w, h * 3 // 5), (x - k, h)], fill=rgb(lum(c, -.17)))
        d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .2))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.3)))
        for _ in range(seams):
            p = crack(w, h, r); q = p[len(p) // 3:]
            d.line(p, fill=rgb(lum(c, -.5)), width=4); d.line(p, fill=rgb(ICE[1]), width=2); d.line(q, fill=rgb(ICE[3])); e.line(p, fill=rgb(ICE[1]), width=2); e.line(q, fill=rgb(ICE[3]))
    return b, g


# ---------------------------------------------------------------- 등불해파리

def jelly():
    m = Mesh('jelly', 61); F = 'dark'; m.bone('root', (0, 22, 0)); m.bone('lamp', (0, 24, 0), 'root'); m.bone('core', (0, 24, 0), 'lamp')
    # 등잔 틀: 아래판, 네 기둥, 처마가 들린 지붕
    m.box('lamp', (0, 16.6, 0), (13, 1.8, 13), F, top=(1.1, 1.1)); m.box('lamp', (0, 15, 0), (8, 2, 8), F, top=(1.3, 1.3)); m.box('lamp', (0, 30.6, 0), (15, 1.4, 15), F)
    for x in (-1, 1):
        for z in (-1, 1): m.limb('lamp', (x * 5.8, 17, z * 5.8), (x * 6.6, 30.4, z * 6.6), (1.7, 1.7), (1.7, 1.7), F)
    for a in range(4):
        R = rot(y=a * 90); q = lambda x, y, z: R @ np.array((x, y, z), float)
        m.quad('lamp', (q(5.4, 30, -5.7), q(4.8, 17.4, -5), q(-4.8, 17.4, -5), q(-5.4, 30, -5.7)), 'pane'); m.limb('lamp', q(0, 17.4, -5.5), q(0, 30, -6.1), (.8, .8), (.8, .8), F); m.limb('lamp', q(-5, 24.4, -5.9), q(5, 24.4, -5.9), (.8, .8), (.8, .8), F)
    for (w0, y0), (w1, y1) in (((19, 31.2), (12, 34.4)), ((12, 34.4), (5, 37.4))): m.box('lamp', (0, (y0 + y1) / 2, 0), (w0, y1 - y0, w0), 'roof', top=(w1 / w0, w1 / w0))
    for x in (-1, 1):
        for z in (-1, 1): m.limb('lamp', (x * 7.6, 31, z * 7.6), (x * 10.4, 33.4, z * 10.4), (2, 2), (1, 1), F)
    m.box('lamp', (0, 38.2, 0), (3.4, 2, 3.4), F); m.crystal('lamp', (0, 38.6, 0), (0, 1, 0), 5, 1.5, n=4)
    m.crystal('core', (0, 19, 0), (.05, 1, 0), 10.5, 2.7, n=6, waist=.5)
    # 촉수 여덟 가닥, 세 마디씩
    for i in range(8):
        a = math.tau * i / 8 + .2; r0 = 4.6 if i % 2 else 2.8; L = 6.4 if i % 2 else 7.6; p = np.array((math.cos(a) * r0, 15, math.sin(a) * r0)); par = 'root'
        for k in range(3):
            b = m.bone(f't{i}{k}', p, par); q = p + (math.cos(a) * (1.5 - k * .6), -L, math.sin(a) * (1.5 - k * .6)); w = (2.3, 1.8, 1.3)[k]
            m.limb(b, q, p + (0, .4, 0), (w * .8, w * .8), (w, w), 'skin', tip=k == 2); par, p = b, q
    return m


def jelly_paint(mat, w, h, r, phase, tip=False, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'pane':
        for D in (d, e): D.rectangle((0, 0, w, h), fill=rgb(ICE[1])); D.rectangle((1, 2, w - 2, h - 3), fill=rgb(ICE[2])); D.rectangle((w // 3, h // 3, w - 1 - w // 3, h - 1 - h // 3), fill=rgb(ICE[3]))
    elif mat == 'skin':
        c = '#20262d'; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, 0, 0, h), fill=rgb(lum(c, .16)))
        if tip:
            for D in (d, e): D.rectangle((0, h * 2 // 3, w, h), fill=rgb(ICE[1]))
    elif mat == 'roof':
        c = '#2b3137'; d.rectangle((0, 0, w, h), fill=rgb(c)); [d.rectangle((x, 0, x, h), fill=rgb(lum(c, .14))) for x in range(1, w, 4)]; d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.35)))
    elif mat == 'dark':
        c = '#23282d'; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .22))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.35)))
    else: return painter(mat, w, h, r, phase, **o)
    return b, g


# ---------------------------------------------------------------- 바위거인: 게임에서 세 배로 키워 쓴다

def titan():
    m = Mesh('titan', 77); K = 'rock'
    m.bone('hips', (0, 62, 0)); m.bone('torso', (0, 72, 0), 'hips'); m.bone('head', (0, 122, -8), 'torso'); m.bone('core', (0, 101, -15), 'torso')
    m.box('hips', (0, 62, 0), (34, 13, 22), K, r=(0, 8, 0), seams=1, top=(1.1, 1)); m.box('hips', (0, 74, 0), (24, 14, 16), 'rock_d', seams=1)
    for s in (-1, 1): m.box('hips', (s * 12, 55, -4), (13, 14, 16), K, r=(6, s * 10, s * 12), top=(1.2, 1))
    # 가슴: 가운데 핵 자리를 두고 바깥으로 벌어진 바위들
    m.box('torso', (0, 100, 4), (50, 40, 24), 'rock_d', top=(1.12, .9)); m.box('torso', (0, 82, -2), (30, 14, 22), K, r=(0, 12, 0), seams=1, top=(1.3, 1.05))
    for s in (-1, 1):
        m.box('torso', (s * 19, 108, -10), (22, 24, 13), K, r=(-6, s * 16, s * 7), seams=2, top=(.9, .8)); m.box('torso', (s * 17, 88, -9), (18, 15, 12), K, r=(8, s * 20, -s * 10), seams=1, top=(1.12, 1))
        m.box('torso', (s * 21, 108, 17), (28, 28, 12), K, r=(8, -s * 14, 0), seams=1, top=(.8, .8)); m.box('torso', (s * 15, 124, 2), (22, 12, 22), K, r=(0, s * 18, s * 14), seams=1, top=(.8, .8))
    m.box('torso', (0, 116, -14), (17, 9, 9), K, r=(-14, 0, 4), top=(.8, .8)); m.box('torso', (0, 86, -14), (15, 7, 8), K, r=(12, 0, -5))
    m.crystal('core', (0, 101, -10), (0, .1, -1), 13, 9, n=6, waist=.4)
    for i, (x, y, dx, dy, L) in enumerate(((-9, 108, -.5, .5, 11), (9, 95, .6, -.4, 10), (8, 109, .5, .7, 9), (-9, 94, -.6, -.5, 9))): m.crystal('torso', (x, y, -11), (dx, dy, -.9), L, 2.8, n=5)
    # 머리는 어깨 사이에 묻혀 있다
    m.box('head', (0, 129, -10), (19, 17, 18), K, r=(6, 0, 0), top=(.72, .76)); m.box('head', (0, 133, -18), (17, 5, 6), K, r=(14, 0, 0)); m.box('head', (0, 121, -17), (13, 7, 8), 'rock_d', top=(1.1, 1))
    for s in (-1, 1): m.limb('head', (s * 2, 127, -19.6), (s * 7.4, 128.4, -18.6), (2.6, 1.6), (3, 1.6), 'eye', light=ICE[3])
    for x, y, z, dx, L, w in ((0, 136, -8, .05, 14, 4), (-6, 134, -4, -.5, 10, 3.2), (6, 134, -4, .45, 11, 3.4)): m.crystal('head', (x, y, z), (dx, 1, .35), L, w, n=5, mat='spike')
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, h = m.bone(f'au_{n}', (s * 31, 116, 2), 'torso'), m.bone(f'al_{n}', (s * 44, 84, 0), f'au_{n}'), m.bone(f'hand_{n}', (s * 48, 48, -4), f'al_{n}')
        # 어깨: 큰 바위 하나와 위로 솟은 바위 가시
        m.box(a, (s * 36, 115, 2), (30, 27, 29), K, r=(0, s * 14, -s * 12), seams=2, top=(.8, .82)); m.box(a, (s * 41, 99, 1), (20, 14, 22), 'rock_d', r=(0, 0, s * 8), seams=1)
        for x, z, dx, dz, L, w in ((30, 0, .2, 0, 24, 6), (40, -5, .62, -.2, 22, 5.6), (36, 9, .45, .5, 20, 5.4), (46, 5, 1.1, .2, 17, 5), (28, 10, -.1, .5, 17, 4.6)): m.crystal(a, (s * x, 122 if x < 44 else 116, z), (s * dx, 1, dz), L, w, n=5, mat='spike', waist=.35)
        m.limb(a, (s * 45, 82, 0), (s * 38, 104, 1), (17, 18), (20, 21), K, seams=1, roll=12)
        m.box(b, (s * 44.6, 83, 0), (15, 13, 15), 'rock_d', r=(0, 20, 0), seams=1); m.limb(b, (s * 48, 50, -3), (s * 44.6, 80, 0), (26, 27), (18, 19), K, seams=3, roll=-10); m.box(b, (s * 57, 66, 0), (9, 25, 17), K, r=(0, s * 12, s * 12), top=(.7, .7))
        for y, L in ((58, 13), (72, 11)): m.crystal(b, (s * 57, y, 3), (s * 1, .55, .35), L, 4, n=5, mat='spike')
        m.box(h, (s * 48, 42, -5), (24, 16, 24), K, r=(0, s * 8, 0), seams=2, top=(1.05, 1.05))
        for i in range(4): m.box(h, (s * 47, 30, -14 + i * 6.2), (13, 12, 5.6), K, r=(0, 0, s * 8), top=(1.2, 1))
        m.box(h, (s * 37, 36, -11), (7, 13, 7), K, r=(10, 0, s * 16))
        # 다리는 짧고 굵다
        a, b, f = m.bone(f'lu_{n}', (s * 13, 58, 0), 'hips'), m.bone(f'll_{n}', (s * 18, 34, -3), f'lu_{n}'), m.bone(f'lf_{n}', (s * 20, 10, 0), f'll_{n}')
        m.limb(a, (s * 18, 34, -2), (s * 13, 59, 0), (19, 20), (21, 22), K, seams=1, roll=8); m.box(a, (s * 18, 34, -3), (15, 9, 15), 'rock_d')
        m.limb(b, (s * 20, 9, 1), (s * 18, 34, -2), (25, 25), (19, 20), K, seams=2, roll=-8); m.box(b, (s * 18, 35, -12), (15, 12, 7), K, r=(10, 0, 0), top=(.8, .8)); m.crystal(b, (s * 18, 38, -13), (s * .2, 1, -.5), 10, 3.6, n=5, mat='spike')
        m.box(f, (s * 20, 5, -3), (28, 10, 32), K, seams=1, top=(.84, .8), shift=(0, 3)); [m.box(f, (s * 20 + k * 8.6, 3, -20), (7.4, 6, 7), K, top=(.8, .7)) for k in (-1, 0, 1)]
    return m


# ---------------------------------------------------------------- 하늘에 뜬 것, 차, 통제선

def boulder(name, seed, s, L):
    """뜯겨 올라간 건물 덩어리. 한쪽 면에 결정이 자랐다."""
    m = Mesh(name, seed); m.bone('root', (0, 0, 0)); b = m.bone('rock', (0, 0, 0), 'root')
    m.box(b, (0, 0, 0), (s, s * .92, s * .96), 'concrete', r=(14, 24, 12), cracks=3, top=(.94, .94)); m.box(b, (s * .22, s * .4, -s * .1), (s * .5, s * .3, s * .6), 'concrete', r=(20, 40, 6), cracks=1); m.box(b, (-s * .3, -s * .36, s * .16), (s * .46, s * .36, s * .5), 'concrete', r=(4, 10, 24), cracks=1)
    for off, d, n, w in L: m.crystal(b, np.array(off) * s * .8, d, n * s * 1.1, w * s, n=6, waist=.66)
    return m


def police():
    m = traffic.sedan('police', '#e6eaec', tag='95다 1120'); blue = '#2f5f9e'
    # 옆구리의 푸른 띠와 글자, 지붕의 경광등
    m.face(15.58, 7.4, -30, 9.6, 30, flat(blue)); m.face(15.6, 10.2, -7, 13, 7.6, sign('순찰', 10, '#e6eaec', blue, kind='Galmuri9'))
    m.b(-9.6, 23.5, 1, 9.6, 24.5, 6, solid('#2b3036')); m.b(-2.4, 24.4, 1.4, 2.4, 26.8, 5.6, solid('#c9ced1')); beacon(m, 2.6, 9.2, 24.4, 27.2, 1.3, 5.7); return m


def beacon(m, x0, x1, y0, y1, z0, z1):
    """번갈아 켜지는 붉은 등과 푸른 등. 꺼진 등의 갓은 늘 보인다."""
    m.bone('beacon_r', (0, 0, 0)); m.bone('beacon_b', (0, 0, 0))
    m.b(x0, y0, z0, x1, y1, z1, solid('#8e2f2a')); m.b(-x1, y0, z0, -x0, y1, z1, solid('#2b4a86'))
    on = lambda c, k: lambda p: p.r(0, 0, p.w, p.h, c, True).r(1, 1, max(1, p.w - 2), max(1, p.h - 2), k, True)
    m.b(x0 - .2, y0, z0 - .2, x1 + .2, y1 + .2, z1 + .2, on('#ff3d35', '#ffb1a4'), 'beacon_r'); m.b(-x1 - .2, y0, z0 - .2, -x0 + .2, y1 + .2, z1 + .2, on('#3d7dff', '#b4d2ff'), 'beacon_b')


def rescue():
    """짐칸이 상자로 덮인 통제 지원차."""
    m = traffic.truck('#dfe3e4', '88가 4019'); m.name = 'rescue'; c = '#e4e7e8'
    def side(p):
        p.fill(c).rim(c); [p.r(x, 2, 1, p.h - 4, lum(c, -.1)) for x in range(8, p.w, 14)]; p.r(0, p.h * 2 // 3, p.w, 5, '#c9503f'); q = type(p)(56, 18); sign('통제 지원', 12, c, '#3a4046')(q); p.b.paste(q.b, (p.w // 2 - 28, p.h // 4))
    def back(p): p.fill(c).rim(c); p.r(p.w // 2, 0, 1, p.h, lum(c, -.35)); p.r(p.w // 2 - 5, p.h // 2, 3, 8, '#5c6268'); p.r(p.w // 2 + 3, p.h // 2, 3, 8, '#5c6268'); p.r(2, p.h - 7, p.w - 4, 4, '#c9503f')
    m.b(-16.2, 10.2, -11.6, 16.2, 43, 42.4, solid(c), over={'left': {'mat': side}, 'right': {'mat': side}, 'back': {'mat': back}}); m.b(-16.6, 42.6, -12, 16.6, 43.6, 42.8, solid(lum(c, -.12)))
    m.b(-9, 31.2, -30, 9, 32.4, -25, solid('#2b3036')); beacon(m, 2, 8.6, 32.2, 35, -29.6, -25.4); return m


def scooter():
    """길가에 세워 둔 배달 스쿠터."""
    m = Car('scooter'); c, k = '#dfe2e0', '#2a2d31'
    m.tyre('front', (0, 4, -13), 4, 2.6); m.tyre('back', (0, 4, 10), 4, 3)
    m.b(-3, 4.4, -6, 3, 5.6, 5, solid(k)); m.b(-3.6, 5.2, 3, 3.6, 12.4, 14.4, solid(c), top=(.84, .86)); m.b(-3.2, 12.2, 2, 3.2, 14.2, 14, solid(k), top=(.9, .94)); m.box('body', (0, 11, -8.2), (7, 13, 2.2), solid(c), r=(-14, 0, 0), top=(.72, 1)); m.b(-2, 7.2, -16.4, 2, 8.4, -9.4, solid(c))
    m.rods((1.5, 4, -13), (1.3, 15, -9.6), .9, solid('#8e9499')); m.box('body', (0, 18.4, -8.4), (5.6, 4.4, 3.4), solid(c), r=(-10, 0, 0)); m.b(-1.7, 17.2, -10.9, 1.7, 19.4, -9.8, lambda p: p.r(0, 0, p.w, p.h, '#f3ecd0', True)); m.rods((2.4, 19.6, -7.6), (7.2, 20.2, -5.6), .9, solid(k)); m.rods((5, 20.4, -6.6), (6.6, 24, -7), .5, solid(k)); m.two(5.4, 23.6, -7.6, 8, 25.8, -7, solid(k))
    m.two(2.6, 13.2, 14, 3.6, 14, 17, solid(k)); m.b(-5.6, 14.2, 7.6, 5.6, 24, 18, solid('#c9503f'), over={'back': {'mat': sign('배달', 10, '#c9503f', '#f3efe2', kind='Galmuri9')}}); m.b(-5.8, 22.6, 7.4, 5.8, 24.6, 18.2, solid('#a8402f')); m.b(-1.4, 9.4, 14.2, 1.4, 11, 15.2, lambda p: p.fill('#a5352c').rim('#a5352c')); m.limb('body', (4.6, 0, 3), (2.6, 5, 2), (.7, .7), (.7, .7), solid(k)); return m


def props_():
    # 등이 켜진 접이식 가림막
    t = Tex(48, 16, c='#e8e6de')
    for x in range(-16, 60, 12): t.poly([(x, 16), (x + 6, 16), (x + 14, 0), (x + 8, 0)], '#e0762f')
    t.r(0, 0, 48, 1, '#f6f4ec'); t.r(0, 15, 48, 1, '#9a8f82'); t.save('block/alarm_board')
    Tex(16, c='#ffad3d').r(4, 4, 8, 8, '#ffe2a6').save('block/alarm_lamp')
    m = Model('m_white')
    for y in (4, 10.5): m.box(-13, y, 7.5, 29, y + 4.6, 8.5, 'm_white', over={'north': 'alarm_board', 'south': 'alarm_board'}, fit=True)
    for x in (-10, 24.4):
        for a in (15, -15): m.box(x, 0, 7.3, x + 1.6, 17.6, 8.7, 'm_steel_d', R=rx(a), o=(8, 17, 8))
        m.box(x - .6, 16.8, 6.8, x + 2.2, 17.8, 9.2, 'm_dark'); m.oct(x + .8, 8, 1.7, 17.8, 21, 'alarm_lamp', emit=15)
    prop('alarm_barrier', '경보 가림막', m, [(-14, 0, 5, 30, 18, 11)], light=9)


def make(preview=None):
    J, T = jelly(), titan(); J.paint(jelly_paint, W=256); T.paint(rocky, W=512)
    B = [boulder('sky_rock_a', 3, 44, [((-.3, .1, -.3), (-1, .1, -.5), .78, .15), ((-.3, -.16, -.25), (-1, -.5, -.3), .6, .12), ((-.2, .3, -.3), (-.8, .8, -.6), .55, .11), ((-.34, 0, .05), (-1, .15, .4), .5, .1)]), boulder('sky_rock_b', 8, 26, [((.3, .1, -.3), (1, .3, -.6), .7, .14), ((.3, -.2, -.1), (1, -.5, 0), .5, .11)])]
    for b in B: b.paint(rocky, W=256)
    V = [police(), rescue(), scooter()]
    for v in V: v.paint(traffic.paint, W=512)
    for m in [J, T, *B, *V]: m.export()
    props_()
    for b, ko in zip(B, ('떠오른 콘크리트 덩어리', '떠오른 콘크리트 조각')): prop(b.name, ko, Model('rift_rock'), [], light=0, solid=False); blocks[b.name]['mesh'] = True; item_def(b.name, 'rift:item/crystal')
    if preview:
        J.preview(f'{preview}/jelly.png', yaw=30, pitch=4); T.preview(f'{preview}/titan.png', yaw=18, pitch=2, size=(760, 760)); T.preview(f'{preview}/titan_b.png', yaw=70, pitch=2, size=(760, 760)); B[0].preview(f'{preview}/rock.png')
        for v in V: v.preview(f'{preview}/{v.name}.png', yaw=-38, pitch=18, size=(600, 480))


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
