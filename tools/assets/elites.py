"""정예 변이 셋. 시안의 사람 그림자(1.8블록)를 자로 삼아 크기를 옮겼다."""
from mesh import *
import math
import mobs, ruinmobs
from mobs import CY, FIRE, Pen, cluster, crack
from ruinmobs import disc

METAL = {'iron': '#62666c', 'iron_d': '#43464c', 'gap': '#232529', 'slab': '#85837c', 'slab_d': '#6a6862', 'post': '#767a7c', 'trim': '#8d6a42'}
LAVA = ['#8a2b0c', '#e0561a', '#ff9a34', '#ffe09a']


def rough(d, w, h, r, k):
    """녹 얼룩: 가장자리에서 번져 나온 덩어리와 흘러내린 자국."""
    for _ in range(k):
        x, y, a, b = r.randrange(w), r.choice((0, h - 3, r.randrange(h))), r.randint(3, 7), r.randint(2, 4)
        d.rectangle((x, y, x + a, y + b), fill=rgb('#7a4c30')); d.rectangle((x + 1, y + b, x + a - 1, y + b + 1), fill=rgb('#6a4029')); d.rectangle((x + 1, y, x + a // 2, y), fill=rgb('#96613a'))
        if h > 12: d.rectangle((x + 1, y + b, x + 1, y + b + r.randint(3, 7)), fill=rgb('#6a4029'))


def vein(d, e, w, h, r, n):
    """식지 않은 금. 줄기에서 잔가지가 갈라진다."""
    for _ in range(n):
        p = crack(w, h, r); q = crack(w, h, r, p[len(p) // 2]); wide = 3 if min(w, h) > 11 else 1
        for z in (d, e): z.line(p, fill=rgb(LAVA[0]), width=wide + 1)
        for z in (d, e): z.line(q, fill=rgb(LAVA[1]), width=1); z.line(p, fill=rgb(LAVA[2]), width=max(1, wide - 1))
        for z in (d, e): z.line(p[len(p) // 3:len(p) * 4 // 5], fill=rgb(LAVA[3]), width=1)


def painter(mat, w, h, r, phase, lava=0, rust=1, seam=False, hazard=False, bolts=False, light=None, **o):
    if mat not in METAL and mat not in ('window', 'maw', 'fang', 'molten', 'claw', 'plug'): return mobs.painter(mat, w, h, r, phase, light=light, **o)
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'molten':      # 달아오른 속: 바깥이 식어 어둡다
        for k, c in enumerate(LAVA):
            m = k * min(w, h) // 8
            for z in (d, e): z.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(c)); cluster(z, w, h, rgb(c), random.Random(w * 31 + h + k), 1 if 0 < k < 3 else 0)
        return b, g
    if mat in ('window', 'plug'):      # 네모 등: 테두리 안에서 층지어 밝다
        c = light or ('#ff8a2a' if mat == 'window' else '#4fe0dc'); d.rectangle((0, 0, w, h), fill=rgb('#2a2c31')); d.rectangle((0, 0, w, 0), fill=rgb('#8c9095')); d.rectangle((0, 0, 0, h), fill=rgb('#7a7e84'))
        for z in (d, e): z.rectangle((1, 1, w - 2, h - 2), fill=rgb(lum(c, -.35))); z.rectangle((2, 2, w - 3, h - 3), fill=rgb(c)); z.rectangle((3, 3, max(3, w - 5), max(3, h // 2)), fill=rgb(lum(c, .55)))
        return b, g
    if mat == 'maw':
        d.rectangle((0, 0, w, h), fill=rgb('#4e1f2a')); d.rectangle((0, h // 2, w, h), fill=rgb('#351520'))
        for x in range(2, w, 5): d.rectangle((x, 0, x, h), fill=rgb('#662b36'))
        return b, g
    if mat in ('fang', 'claw'):
        c = '#d8cdb0' if mat == 'fang' else '#cfc5a8'; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((w * 2 // 3, 0, w, h), fill=rgb('#a8997a')); d.rectangle((0, h * 3 // 4, w, h), fill=rgb('#8e7f62') if mat == 'claw' else rgb('#b8aa88')); return b, g
    c = METAL[mat]; n = w * h; d.rectangle((0, 0, w, h), fill=rgb(c))
    if mat == 'gap':
        for y in range(1, h, 3): d.rectangle((0, y, w, y), fill=rgb('#17181b'))
        d.rectangle((0, 0, 0, h), fill=rgb('#3a3d43')); return b, g
    cluster(d, w, h, rgb(lum(c, .1)), r, max(1, n // 130)); cluster(d, w, h, rgb(lum(c, -.14)), r, max(1, n // 110))
    if h > 7: d.rectangle((0, h * 3 // 4, w, h), fill=rgb(lum(c, -.13)))
    if seam and w > 10 and h > 8:      # 판을 이은 금
        y = h * 2 // 5; d.rectangle((0, y, w, y), fill=rgb(lum(c, -.45))); d.rectangle((0, y + 1, w, y + 1), fill=rgb(lum(c, .18))); x = w * 3 // 5; d.rectangle((x, y, x, h), fill=rgb(lum(c, -.45))); d.rectangle((x + 1, y + 1, x + 1, h), fill=rgb(lum(c, .18)))
    if hazard:      # 노랑과 검정 빗금 띠
        y0, y1 = h // 5, h * 4 // 5
        for y in range(y0, y1):
            for x in range(1, w - 1): d.point((x, y), fill=rgb('#d3a02c' if (x + y) // 4 % 2 else '#26241f'))
        d.rectangle((1, y0, w - 2, y0), fill=rgb('#1c1b19')); d.rectangle((1, y1, w - 2, y1), fill=rgb('#1c1b19'))
        rough(d, w, h, r, 1)
    if n > 30: rough(d, w, h, r, rust * max(1, n // 260))
    if w > 3 and h > 3:
        d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .36))); d.rectangle((0, 1, 0, h), fill=rgb(lum(c, .2))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.5))); d.rectangle((w - 1, 0, w, h - 1), fill=rgb(lum(c, -.34)))
    if bolts and w > 7 and h > 7:
        for x, y in ((2, 2), (w - 4, 2), (2, h - 4), (w - 4, h - 4)): d.rectangle((x, y, x + 1, y + 1), fill=rgb(lum(c, -.5))); d.point((x, y), fill=rgb(lum(c, .4)))
    if lava: vein(d, e, w, h, r, lava)
    return b, g


def cable(m, bone, a, b, sag, n=6, t=1.5, mat='gap'):
    p = [np.array(a, float) * (1 - u) + np.array(b, float) * u - (0, sag * 4 * u * (1 - u), 0) for u in np.linspace(0, 1, n + 1)]
    for i in range(n): m.limb(bone, p[i], p[i] + (p[i + 1] - p[i]) * 1.06, (t, t), (t, t), mat)


def steps(m, bone, base, d, hs, w, mat='iron_d'):
    """층층이 좁아지는 뿔."""
    p = np.array(base, float); d = norm(d)
    for i, h in enumerate(hs): q = p + d * h; k = w * (1 - i * .26); m.limb(bone, p, q, (k, k), (k * .86, k * .86), mat); p = q - d * .4


def teeth(m, bone, R, P, xs, y, z0, z1, n, L, up, mat='fang'):
    """턱 가장자리를 따라 서로 다른 길이의 이빨. R,P: 머리의 자세와 자리."""
    for s in xs:
        for i in range(n):
            z = z0 + (z1 - z0) * i / max(1, n - 1); l = L * (1.35 if i == 0 else 1 if i % 2 == 0 else .68); a = np.array((s, y, z)); b = a + (0, l * up, 0)
            m.limb(bone, *( (R @ b + P, R @ a + P) if up < 0 else (R @ a + P, R @ b + P)), *(((.5, .5), (1.7, 1.9)) if up < 0 else ((1.7, 1.9), (.5, .5))), mat)


def hound():
    m = Mesh('hound_elite', 61); I, D, G = 'iron', 'iron_d', 'gap'
    m.bone('body', (0, 52, 4)); m.bone('chest', (0, 54, -2), 'body'); m.bone('neck', (0, 56, -28), 'chest'); m.bone('head', (0, 58, -42), 'neck'); m.bone('jaw', (0, 51, -46), 'head')
    # 몸통: 어두운 속에 갈비 판을 세운다. 판 사이로 달아오른 속이 보인다
    m.box('body', (0, 51, 9), (15, 17, 34), G); m.box('body', (0, 50.6, 8.6), (16, 12, 25), 'molten')
    for i, z in enumerate((-4, 2.6, 9.2, 15.8, 22)):
        for s in (-1, 1): m.box('body', (s * 9, 51 - i * .3, z), (3, 21 - i * 1.4, 3.6), I, r=(0, 0, s * 7), top=(1, .9)); m.limb('body', (s * 9.6, 41.6, z), (s * 3, 39, z), (2.6, 3.4), (2.6, 3), D)
        m.box('body', (0, 61.6 - i * .5, z), (18 - i, 3.4, 4.4), I if i % 2 else D, top=(.8, .9))
    m.box('chest', (0, 53, -16), (27, 27, 21), I, r=(-4, 0, 0), top=(.8, .92), seam=True, bolts=True); m.box('chest', (0, 65.4, -14), (17, 4, 20), D, r=(-4, 0, 0), top=(.8, .9)); m.box('chest', (0, 55, -5), (20, 21, 8), D)
    m.box('chest', (0, 46, -26.6), (17, 13, 5), G); m.box('chest', (0, 45.6, -28.6), (12, 8, 2.6), 'molten')
    for s in (-1, 1): m.box('chest', (s * 7.6, 50.4, -29), (8, 4, 4), D, r=(0, s * 14, s * -18)); m.box('chest', (s * 6.4, 40.6, -28.4), (8, 3.4, 4), D, r=(0, s * 14, s * 20))
    m.box('body', (0, 52, 33), (21, 19, 17), I, top=(.82, .9), seam=True, bolts=True); m.box('body', (0, 62, 33), (13, 3.4, 14), D, top=(.8, .8)); m.box('body', (0, 46, 41), (10, 8, 5), G)
    # 목: 쇠줄 다발
    m.limb('neck', (0, 54, -26), (0, 57, -42), (11, 13), (9, 10), G)
    for x, y in ((-5.6, 3), (5.6, 3), (-5, -4.6), (5, -4.6), (0, 6.6)): cable(m, 'neck', (x, 55 + y, -25), (x * .8, 57.6 + y * .8, -43), 1.6, 4, 2.6, D if y > 0 else G)
    # 머리
    R = rot(x=14); P = np.array((0., 58., -42.)); B = lambda c, s, mat=I, bone='head', r=(0, 0, 0), **o: m.box(bone, R @ np.array(c, float) + P, s, mat, r=(14 + r[0], r[1], r[2]), **o)
    B((0, 2, -6), (18, 14, 15), top=(.84, .9), bolts=True); B((0, 9.6, -6), (11, 3, 13), D, top=(.8, .9)); B((0, 1.4, -20), (11.6, 7.4, 18), top=(.72, .96), seam=True); B((0, 5.8, -19), (6, 2.4, 15), D, top=(.7, .9)); B((0, 3.4, -29.6), (7.4, 4.4, 3.4), G, top=(.8, .8)); B((0, -2.6, -16), (9, 1.6, 22), 'maw')
    for s in (-1, 1):
        B((s * 6.4, 7, -12.4), (8.4, 3.6, 7), D, r=(10, 0, -s * 16)); B((s * 7.6, 3.6, -13.4), (4.6, 2.6, 2.2), 'eye', light='#ff8a22', r=(0, s * -24, -s * 12)); B((s * 7.2, 3.9, -14.4), (1.8, 1.6, 1.4), 'eye', light='#ffe7a8', r=(0, s * -24, -s * 12))
        disc(m, 'head', R @ np.array((s * 9.4, -2.6, -3)) + P, 4, 2.2, D, 'x', 8, cap='plug')
        steps(m, 'head', R @ np.array((s * 6.6, 8, 0)) + P, (s * .16, 1, .18), (7, 5.6, 4.4), 5.2, 'iron_d')
        B((s * 9.6, 3, 1.6), (2.4, 9, 6), D, top=(.8, .7), r=(-18, 0, 0))
    teeth(m, 'head', R, P, (-4.8, 4.8), -2, -27.6, -9, 6, 5.4, -1)
    for x in (-2.6, 2.6): m.limb('head', R @ np.array((x, -7.4, -28.4)) + P, R @ np.array((x, -1.4, -28.2)) + P, (.5, .5), (1.8, 1.8), 'fang')
    J = rot(x=14 - 24); Q = np.array((0., 51.4, -45.)); K = lambda c, s, mat=I, **o: m.box('jaw', J @ np.array(c, float) + Q, s, mat, r=(-10, 0, 0), **o)
    K((0, -4, -12), (10.4, 4.4, 24), I, top=(1.06, 1), seam=True); K((0, -6.8, -8), (7, 3, 14), D); K((0, -1.5, -12), (7.6, .9, 21), 'maw'); K((0, -2, -24.6), (9, 4, 2), D)
    teeth(m, 'jaw', J, Q, (-4.4, 4.4), -2, -23, -6, 5, 4.6, 1)
    for x in (-2.2, 2.2): m.limb('jaw', J @ np.array((x, -1.6, -23.6)) + Q, J @ np.array((x, 3.8, -23.8)) + Q, (1.8, 1.8), (.5, .5), 'fang')
    for s, n in ((1, 'r'), (-1, 'l')):
        # 앞다리: 어깨 갑옷, 위·아래 기둥, 마디 원판, 발
        a, b, c = m.bone(f'fu_{n}', (s * 15, 54, -17), 'chest'), m.bone(f'fl_{n}', (s * 16.4, 28, -13), f'fu_{n}'), m.bone(f'fp_{n}', (s * 16.4, 8, -18), f'fl_{n}')
        m.box(a, (s * 17.4, 52, -17), (9, 22, 20), I, r=(0, 0, s * 5), top=(.86, .8), bolts=True); m.box(a, (s * 22, 51, -17), (2.4, 11, 11), 'iron_d'); m.box(a, (s * 23.3, 51, -17), (1, 8, 7.6), 'window'); m.box(a, (s * 17.4, 63.8, -17), (7, 3, 15), D, r=(0, 0, s * 8), top=(.8, .8))
        m.limb(a, (s * 16.4, 27, -13), (s * 16.8, 44, -16), (8, 9), (10, 13), D); m.limb(a, (s * 20, 28, -14), (s * 20.4, 44, -17), (1.8, 2.6), (1.8, 2.6), 'trim')
        disc(m, b, (s * 16.4, 28, -13), 6, 11, I, 'x', 8); disc(m, b, (s * 22.2, 28, -13), 3.4, 1.4, 'plug', 'x', 8)
        m.limb(b, (s * 16.4, 8, -18), (s * 16.4, 28, -13.6), (7, 7.4), (8.4, 9.4), I, seam=True); m.box(b, (s * 20.6, 18, -16), (1.2, 7, 4), 'window', light='#b8352a'); m.limb(b, (s * 16.4, 10, -12.6), (s * 16.4, 25, -7.6), (2.6, 2.6), (2.6, 2.6), G)
        disc(m, c, (s * 16.4, 8, -17.4), 4.4, 8.4, D, 'x', 8); m.box(c, (s * 16.4, 3.6, -21), (13, 7, 14), I, top=(.78, .7), shift=(0, 2), bolts=True)
        for i in range(3): x = s * 16.4 + (i - 1) * 4.5; m.box(c, (x, 3, -29), (4, 5, 5), D, top=(.9, .7)); m.limb(c, (x, .4, -36.4), (x, 3, -30.6), (.9, .8), (3, 3.6), 'claw')
        # 뒷다리
        a, b, c = m.bone(f'hu_{n}', (s * 11.6, 54, 33), 'body'), m.bone(f'hl_{n}', (s * 14, 31, 25), f'hu_{n}'), m.bone(f'hp_{n}', (s * 14, 17, 42), f'hl_{n}')
        m.box(a, (s * 14.4, 49, 32), (8, 24, 20), I, r=(6, 0, s * 4), top=(.84, .84), bolts=True); m.box(a, (s * 18.6, 49, 32), (2.2, 15, 11), D, r=(6, 0, 0)); m.box(a, (s * 19.8, 49.4, 32), (1, 11, 7), 'plug', r=(6, 0, 0)); m.limb(a, (s * 14, 30, 25.6), (s * 14, 42, 29), (7.4, 9), (8, 14), D)
        disc(m, b, (s * 14, 31, 25), 5.4, 10, I, 'x', 8); disc(m, b, (s * 19.3, 31, 25), 3, 1.4, 'plug', 'x', 8); m.limb(b, (s * 14, 16.6, 42), (s * 14, 31, 26), (6, 7), (7.4, 9), I, seam=True)
        disc(m, c, (s * 14, 17, 42), 5, 8.6, D, 'x', 8); disc(m, c, (s * 18.6, 17, 42), 2.6, 1.2, 'plug', 'x', 8); m.limb(c, (s * 14, 4, 38), (s * 14, 17, 41.6), (6, 6.4), (6.4, 7), I); m.box(c, (s * 17.4, 10, 39.6), (1, 6, 3.2), 'window', light='#b8352a'); m.box(c, (s * 14, 3.2, 35), (11.4, 6.2, 13), I, top=(.78, .7), shift=(0, 2), bolts=True)
        for i in range(3): x = s * 14 + (i - 1) * 4; m.box(c, (x, 2.8, 27.6), (3.6, 4.6, 4.4), D, top=(.9, .7)); m.limb(c, (x, .4, 21), (x, 2.8, 26.2), (.8, .7), (2.7, 3.2), 'claw')
        # 어깨와 갈비의 결정
        for (x, y, z), d, l, r_ in (((20, 60, -20), (.7, 1, -.25), 13, 3), ((21, 57, -12), (.95, .8, .2), 10, 2.5), ((18, 63, -12), (.35, 1, .25), 9, 2.2), ((21.6, 59, -24), (.8, .5, -.6), 7, 1.9)): m.crystal(f'fu_{n}', (s * x, y, z), (s * d[0], d[1], d[2]), l, r_)
    for x, z, l, w, t in ((0, -20, 13, 3, -.14), (-4, -14, 17, 3.4, .1), (4.4, -12, 12, 2.8, .2), (0, -7, 19, 3.8, .24), (-3.4, -2, 11, 2.6, .36)): m.crystal('chest', (x, 65, z), (x * .05, 1, t), l, w)
    for x, z, l, w, t in ((2.6, 5, 13, 3, .2), (-2, 12, 9.6, 2.5, .3), (1.4, 19, 8, 2.2, .3), (-1, 27, 7.4, 2.1, .3), (2, 34, 6, 1.9, .4)): m.crystal('body', (x, 61, z), (x * .05, 1, t), l, w)
    T = [(0, 58, 40), (0, 58, 50), (0, 62, 59), (0, 69, 66), (0, 78, 69), (0, 87, 68)]; W = [8, 7, 6, 5.2, 4.4]; prev = 'body'
    for i in range(5):
        b = m.bone(f't{i}', T[i], prev); prev = b; p, q = np.array(T[i], float), np.array(T[i + 1], float); u = norm(q - p)
        m.limb(b, p, p + (q - p) * .74, (W[i], W[i]), (W[i] * .9, W[i] * .9), I if i % 2 == 0 else D); m.limb(b, p + (q - p) * .6, q + u * .8, (W[i] * .6, W[i] * .6), (W[i] * .6, W[i] * .6), G)
    m.limb(prev, T[5], np.array(T[5]) + (0, 9, -2), (4.4, 4.4), (3.2, 3.2), D)
    return m


def maw(m, n, root, at, yaw, L, W, parent):
    """가로등 머리가 턱이 된 것. at 에서 yaw 쪽으로 벌어진다."""
    at = np.array(at, float); h, j = m.bone(f'head_{n}', at, parent), m.bone(f'jaw_{n}', at + rot(y=yaw) @ np.array((0, -W * .16, -W * .2)), f'head_{n}')
    put = lambda bone, tilt, c, s, mat, **o: hexbox(m, bone, rot(y=yaw) @ rot(x=tilt), at, c, s, mat, **o)
    U, D = 10, -34
    put(h, U, (0, W * .1, -L * .5), (W, W * .3, L), 'post', top=(.86, .94), seam=True); put(h, U, (0, W * .32, -L * .52), (W * .72, W * .17, L * .8), 'post', top=(.84, .9)); put(h, U, (0, W * .46, -L * .54), (W * .44, W * .14, L * .5), 'iron_d', top=(.8, .9)); put(h, U, (0, -W * .1, -L * .5), (W * .8, W * .12, L * .92), 'maw')
    put(h, 0, (0, 0, 1), (W * .6, W * .6, W * .44), 'post', bolts=True); disc(m, h, at + rot(y=yaw) @ np.array((0, 0, 0)), W * .2, W * .7, 'iron_d', 'x' if abs(math.sin(math.radians(yaw))) < .5 else 'z', 8)
    put(j, D, (0, -W * .24, -L * .46), (W * .84, W * .24, L * .86), 'post', top=(1.1, 1), seam=True); put(j, D, (0, -W * .1, -L * .46), (W * .66, W * .06, L * .78), 'maw'); put(j, D, (0, -W * .4, -L * .4), (W * .5, W * .14, L * .5), 'iron_d')
    k = max(4, int(L / 5))
    for s in (-1, 1):
        for i in range(k):
            z = -L * .95 + L * .76 * i / (k - 1); l = W * (.44 if i == 0 else .3 if i % 2 else .22)
            R = rot(y=yaw) @ rot(x=U); a = R @ np.array((s * W * .4, -W * .06, z)) + at; b = R @ np.array((s * W * .38, -W * .06 - l, z)) + at; m.limb(h, b, a, (.5, .5), (W * .09, W * .1), 'fang')
            R = rot(y=yaw) @ rot(x=D); a = R @ np.array((s * W * .37, -W * .12, z * .9)) + at; b = R @ np.array((s * W * .35, -W * .12 + l * .9, z * .9)) + at; m.limb(j, a, b, (W * .09, W * .1), (.5, .5), 'fang')
    for x in (-.2, 0, .2): R = rot(y=yaw) @ rot(x=U); m.limb(h, R @ np.array((x * W, -W * .32, -L * .98)) + at, R @ np.array((x * W, -W * .02, -L * .97)) + at, (.5, .5), (W * .09, W * .09), 'fang')
    return h


def hexbox(m, bone, R, at, c, s, mat, top=(1, 1), **o):
    h = np.array(s, float) / 2; L = [(1, -1), (-1, -1), (-1, 1), (1, 1)]
    v = [(x * h[0], -h[1], z * h[2]) for x, z in L] + [(x * h[0] * top[0], h[1], z * h[2] * top[1]) for x, z in L]
    m.hexa(bone, [R @ (np.array(q) + c) + at for q in v], mat, **o)


def lamp():
    m = Mesh('sentinel_elite', 62); P, D = 'post', 'iron_d'
    m.bone('root', (0, 0, 0)); m.bone('low', (0, 46, 0), 'root'); m.bone('pole', (0, 90, 0), 'low')
    # 받침: 층진 콘크리트
    m.box('root', (0, 4, 0), (40, 8, 40), 'slab', top=(.96, .96), rust=2); m.box('root', (0, 10.6, 0), (32, 6, 32), 'slab', top=(.9, .9)); m.box('root', (0, 28, 0), (24, 30, 24), P, lava=2, rust=2, bolts=True); m.box('root', (0, 44.4, 0), (28, 4, 28), P, top=(.88, .88))
    # 부러졌다 이어진 기둥. 어긋난 자리마다 속이 비친다
    m.box('low', (0, 55, 0), (17, 20, 17), P, top=(.92, .92), rust=2, seam=True); m.box('low', (1, 67, 0), (12, 9, 12), 'molten')
    m.box('low', (2.4, 74, .6), (15, 13, 15), P, r=(4, 8, -7), lava=1); m.box('low', (2.2, 82, 0), (10.6, 8, 10.6), 'molten'); m.box('low', (.6, 90, 0), (14, 13, 14), P, r=(-3, -6, 5), lava=1); m.box('low', (5.4, 69, -5), (6, 8, 6), P, r=(10, 20, -16)); m.box('low', (-4.6, 82, 4), (6, 7, 6), P, r=(-12, 10, 14))
    m.box('pole', (0, 118, 0), (13.4, 46, 13.4), P, lava=2, rust=2); m.box('pole', (0, 100, 0), (16, 4, 16), D); m.box('pole', (0, 142, 0), (16, 5, 16), P, bolts=True); m.box('pole', (0, 154, 0), (11.6, 20, 11.6), P, rust=2)
    for y, w, h in ((165, 15, 3), (168, 11, 3), (172, 8, 5), (176.4, 5, 4)): m.box('pole', (0, y, 0), (w, h, w), P if w != 11 else D, top=(.8, .8))
    # 팔 셋. 왼쪽 큰 턱이 앞으로, 오른쪽에 작은 턱 둘
    # 위 큰 턱 (+x 가 몬스터의 오른쪽, 보는 사람의 왼쪽)
    m.bone('arm_a', (4, 150, 0), 'pole'); m.limb('arm_a', (4, 148, 0), (20, 156, -4), (10, 9), (8, 8), P, lava=1); m.limb('arm_a', (18, 155, -4), (36, 157, -9), (8, 8), (7, 7), P); maw(m, 'a', None, (40, 156, -10), -62, 40, 26, 'arm_a')
    m.bone('arm_b', (-4, 138, 0), 'pole'); m.limb('arm_b', (-4, 134, 0), (-15, 146, -4), (8, 8), (7, 7), P, lava=1); m.limb('arm_b', (-14, 145, -4), (-22, 147, -6), (6.4, 6.4), (5.6, 5.6), P); maw(m, 'b', None, (-24, 146, -7), 54, 24, 16, 'arm_b')
    m.bone('arm_c', (-4, 104, 0), 'pole'); m.limb('arm_c', (-4, 102, 0), (-20, 109, -5), (9, 9), (7.4, 7.4), P, lava=1); m.limb('arm_c', (-18, 108, -5), (-31, 111, -9), (7, 7), (6, 6), P); maw(m, 'c', None, (-34, 110, -10), 48, 34, 21, 'arm_c')
    # 늘어진 전선
    for b, p, q, s in (('arm_a', (6, 148, -3), (38, 150, -10), 13), ('arm_a', (6, 146, 3), (34, 150, -6), 18), ('arm_a', (12, 152, -4), (52, 167, -18), -5), ('arm_b', (-5, 134, -3), (-22, 141, -6), 11), ('arm_b', (-5, 132, 3), (-24, 140, -4), 17), ('arm_c', (-5, 100, -3), (-32, 106, -9), 12), ('arm_c', (-5, 98, 3), (-30, 104, -6), 20), ('arm_c', (-8, 106, -3), (-46, 120, -20), -6)): cable(m, b, p, q, s, 8, 1.7)
    for x, z, y0, y1 in ((-8, -4, 98, 62), (-20, -5, 106, 76), (26, -6, 154, 128)): cable(m, 'pole', (x, y0, z), (x - 2, y1, z - 1), 0, 5, 1.5)
    # 등롱: 팔에 매달려 마력을 모은다
    m.bone('lantern', (22, 152, -14), 'arm_a'); cable(m, 'lantern', (22, 154, -8), (22, 134, -14), 0, 4, 2, D)
    for y, w, h in ((134, 7, 4), (130, 13, 3.6), (126, 19, 4), (99.4, 18, 3.4), (96, 12, 3.4), (92, 6, 5)): m.box('lantern', (22, y, -14), (w, h, w), D if w > 12 else P, top=(.74, .74) if y > 110 else (1.2, 1.2))
    for a in range(4): x, z = ((-7.4, -7.4), (7.4, -7.4), (7.4, 7.4), (-7.4, 7.4))[a]; m.box('lantern', (22 + x, 112.6, -14 + z), (2.2, 24, 2.2), P)
    m.bone('gem', (22, 112.6, -14), 'lantern')
    for i, (x, z, h, w) in enumerate(((0, 0, 21, 4.6), (-4, 2, 15, 2.8), (4, -1, 17, 3), (0, 4.4, 13, 2.6), (1.4, -4.6, 14, 2.6))): m.crystal('gem', (22 + x, 112.6 - h / 2, -14 + z), (x * .012, 1, z * .012), h, w, waist=.55)
    return m


def giant():
    m = Mesh('bulwark_elite', 63); S, D, G = 'slab', 'slab_d', 'gap'
    m.bone('hips', (0, 58, 0)); m.bone('torso', (0, 68, 0), 'hips'); m.bone('head', (0, 112, -10), 'torso')
    m.box('hips', (0, 57, 0), (40, 13, 25), S, top=(1.08, 1.05), seam=True); m.box('hips', (0, 47, -3), (17, 12, 20), D, top=(1.3, 1)); m.box('hips', (0, 66, 0), (30, 9, 20), G)
    for s in (-1, 1): m.box('hips', (s * 17, 54, -11), (13, 13, 6), S, r=(0, s * -14, s * 8), bolts=True)
    m.box('torso', (0, 74, -1), (34, 8, 20), G); m.box('torso', (0, 73, -9.6), (16, 7, 3), 'slab_d', lava=1)
    m.box('torso', (0, 95, 2), (52, 34, 26), D, top=(1.06, 1)); m.box('torso', (0, 92, -11), (18, 18, 6), 'molten')
    # 가슴: 깨진 판 네 장이 핵을 둘러싼다
    for x, y, w, h, t, lv in ((15, 101, 24, 19, 7, 2), (-15, 101, 24, 19, -7, 2), (14, 82, 21, 16, -9, 1), (-14, 82, 21, 16, 9, 1)): m.box('torso', (x, y, -14), (w, h, 9), S, r=(0, -x * .8, t), lava=lv, top=(.96, .9))
    m.box('torso', (0, 110, -11.6), (13, 8, 5), S, r=(8, 0, 0)); m.crystal('torso', (0, 92, -12), (0, .04, -1), 6, 5.6, n=6, waist=.5, mat='molten')
    m.box('torso', (0, 97, 16), (44, 34, 8), S, lava=2, seam=True, top=(.9, .9)); m.box('torso', (0, 92, 19), (16, 16, 6), 'molten'); m.box('torso', (0, 104, 20), (20, 7, 7), S); m.box('torso', (0, 80, 20), (20, 7, 7), S)
    m.box('torso', (0, 114, 3), (34, 8, 20), D, top=(.86, .86)); m.box('torso', (17, 117, 3), (20, 10, 22), S, r=(0, 0, -14)); m.box('torso', (-17, 117, 3), (20, 10, 22), S, r=(0, 0, 14))
    # 머리: 투구 같은 콘크리트 얼굴
    m.box('head', (0, 117, -13), (22, 21, 20), S, top=(.9, .9), rust=2); m.box('head', (0, 128, -12), (14, 4, 16), S, top=(.8, .8)); m.box('head', (0, 121.6, -23.6), (21, 5, 4), S); m.box('head', (0, 115.4, -23.4), (4.6, 7, 3), S, top=(.8, 1))
    for s in (-1, 1): m.box('head', (s * 5.4, 116.6, -23.1), (6, 2.8, 1), 'eye', light='#ff8a22'); m.box('head', (s * 5.4, 116.8, -23.5), (3, 1.4, .8), 'eye', light='#ffe29a'); m.box('head', (s * 9, 111, -22), (5, 8, 4), S); m.box('head', (s * 11.6, 116, -12), (3, 11, 10), D, bolts=True)
    m.box('head', (0, 107.6, -21.4), (15, 6, 5), S, top=(1, .8)); m.box('head', (0, 111.2, -22.2), (11, 2, 2), G)
    for i in range(4): m.box('head', (-4.5 + i * 3, 111, -23.5), (1.8, 2.8, 1.4), S)
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b = m.bone(f'au_{n}', (s * 31, 106, 0), 'torso'), m.bone(f'al_{n}', (s * 45, 72, -2), f'au_{n}')
        m.box(a, (s * 40, 106, 0), (29, 27, 30), S, r=(0, 0, s * 13), top=(.86, .86), lava=1, rust=2, bolts=True); m.box(a, (s * 42, 92, -16), (15, 11, 4), D, r=(0, 0, s * 10), bolts=True); m.limb(a, (s * 45, 71, -1), (s * 42, 96, 0), (17, 18), (20, 20), S, lava=2); disc(m, b, (s * 45, 71, -1), 9, 21, D, 'x', 8)
        m.limb(b, (s * 51, 37, -7), (s * 45.6, 72, -2), (27, 26), (21, 20), S, lava=2, rust=2); m.box(b, (s * 51, 41, -7), (30.4, 15, 29), S, r=(8, 0, s * -9), hazard=True); m.box(b, (s * 58, 60, -4), (6, 18, 14), S, r=(6, 0, s * -9), bolts=True)
        m.box(b, (s * 52, 26, -9), (20, 12, 20), D, r=(6, 0, 0))
        for i in range(4):
            z = -17 + i * 6.2; m.box(b, (s * 58, 20, z), (8, 12, 5.6), S, r=(0, 0, s * 8)); m.limb(b, (s * 53, 8.4, z), (s * 57.6, 16, z), (5, 4.8), (7, 5.2), S)
        m.limb(b, (s * 42, 18, -20), (s * 44, 28, -16), (6, 6), (7, 7), S); m.limb(b, (s * 45, 11, -22), (s * 42, 19, -20), (4.6, 4.6), (6, 6), S)
        a, b = m.bone(f'lu_{n}', (s * 14, 55, 0), 'hips'), m.bone(f'll_{n}', (s * 19, 30, -1), f'lu_{n}')
        m.limb(a, (s * 19, 30, -2), (s * 14.6, 56, 0), (20, 20), (22, 22), S, lava=1, rust=2); disc(m, b, (s * 19, 30, 0), 8, 18, G, 'x', 8); m.box(b, (s * 19.4, 32, -9), (18, 14, 9), S, r=(8, 0, 0), top=(.86, .8), bolts=True)
        m.limb(b, (s * 21, 6, 0), (s * 19.4, 30, 0), (24, 24), (20, 20), S, lava=1, rust=2); m.box(b, (s * 21, 4.6, -4), (28, 9, 36), S, top=(.88, .8), shift=(0, 3))
        for i in range(3): m.box(b, (s * 21 - 9 + i * 9, 4, -24), (8.2, 7.6, 8), S, top=(.88, .7))
        # 어깨 결정
        for (x, y, z), d, l, r_ in (((36, 118, -3), (.24, 1, -.06), 27, 5.4), ((44, 117, 4), (.55, 1, .1), 21, 4.6), ((29, 119, 4), (0, 1, .1), 15, 3.6), ((52, 110, -3), (1, .8, -.1), 19, 4.4), ((54, 103, 4), (1, .3, .1), 13, 3.6), ((41, 117, -10), (.3, .9, -.5), 14, 3.4), ((53, 105, -11), (.8, .4, -.6), 10, 3)): m.crystal(f'au_{n}', (s * x, y, z), (s * d[0], d[1], d[2]), l * (1 if s > 0 else .9), r_)
    for x, z, l, w in ((-7, 10, 17, 4), (4, 13, 23, 4.8), (13, 9, 12, 3.2), (-14, 13, 10, 3)): m.crystal('torso', (x, 117, z), (x * .03, 1, .22), l, w)
    return m


ALL = (hound, lamp, giant)


def make(preview=None):
    for f in ALL:
        m = f(); m.paint(painter, W=512); m.export(); print(m.name, len(m.faces), m.WH)
        if preview:
            m.preview(f'{preview}/{m.name}.png', yaw=35 if f is not giant else 24, pitch=12, size=(900, 900)); m.preview(f'{preview}/{m.name}_b.png', yaw=205, pitch=12, size=(900, 900))


if __name__ == '__main__':
    import sys; make(sys.argv[1])
