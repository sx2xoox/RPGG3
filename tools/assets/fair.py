"""무지개동산: 회전목마, 관람차, 청룡열차, 그리고 그것을 뜯어 입은 보스 '매표원'."""
from mesh import *
import math, os
import mobs, ruinmobs, erosion
from mobs import CY, Pen, cluster, crack
from ruinmobs import disc
from elites import LAVA, rough, cable, METAL
import elites

T = math.tau
FLAT = {'red': '#a8453a', 'cream': '#d9c9a3', 'teal': '#5f8f8c', 'blue': '#4f7c96', 'gold': '#b98a3c', 'horse': '#d8d0bf', 'hoof': '#4b3a2e', 'mane': '#6b4a2f', 'saddle': '#9c3b34', 'pipe': '#7b6a5e', 'pipe_d': '#5a4438', 'wood': '#6b4c34', 'wood_d': '#4b3527', 'steel': '#a3a9ae', 'steel_d': '#757c83', 'deck': '#7a5638', 'rail': '#6f6a66', 'dark': '#26282d', 'bronze': '#a8763a', 'booth': '#b9ab8c', 'grey': '#8b8d8a'}


def painter(mat, w, h, r, phase, text=None, rust=0, bulbs=0, hot=False, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'sign':      # 글씨가 적힌 판. 가장자리가 벗겨져 있다
        s, c, back = text; d.rectangle((0, 0, w, h), fill=rgb(back)); F = font('Galmuri14', 15); k = max(1, h // 17); t = Image.new('1', (w // k, h // k)); q = F.getbbox(s); ImageDraw.Draw(t).text((round((t.width - q[0] - q[2]) / 2), round((t.height - q[1] - q[3]) / 2)), s, 1, font=F); t = t.resize((w // k * k, h // k * k), Image.NEAREST)
        b.paste(Image.new('RGBA', t.size, rgb(c)), (0, 0), t); rough(d, w, h, r, 1 + w * h // 900); d.line([(0, 0), (w - 1, 0), (w - 1, h - 1), (0, h - 1), (0, 0)], fill=rgb('#6b4c34'), width=1); return b, g
    if mat == 'bulb':
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb('#e8842c')); z.rectangle((0, 0, max(0, w - 2), max(0, h - 2)), fill=rgb('#ffc267')); z.rectangle((0, 0, max(0, w // 2 - 1), max(0, h // 2 - 1)), fill=rgb('#fff0c4'))
        return b, g
    if mat == 'heat':
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb('#ff7a2a')); z.rectangle((0, 0, w, max(0, h // 3)), fill=rgb('#ffb45a'))
        return b, g
    if mat == 'bulb_hot':
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb('#e0501c')); z.rectangle((0, 0, max(0, w - 2), max(0, h - 2)), fill=rgb('#ff8436')); z.rectangle((0, 0, max(0, w // 2 - 1), max(0, h // 2 - 1)), fill=rgb('#ffc98a'))
        return b, g
    if mat == 'bulb_off':
        d.rectangle((0, 0, w, h), fill=rgb('#8f8468')); d.rectangle((0, 0, max(0, w // 2), max(0, h // 2)), fill=rgb('#b5aa8a')); return b, g
    if mat == 'ember':      # 창살 안의 불
        for k, c in enumerate(LAVA):
            m = k * min(w, h) // 7
            for z in (d, e): z.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(c)); cluster(z, w, h, rgb(c), random.Random(w + h * 7 + k), 1 if 0 < k < 3 else 0)
        return b, g
    if mat == 'vent':      # 달아오른 통풍구
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb(LAVA[1]))
        for y in range(0, h, 4):
            for z in (d, e): z.rectangle((0, y, w, y + 1), fill=rgb(LAVA[2]))
            d.rectangle((0, y + 2, w, y + 2), fill=rgb('#2a1b16')); e.rectangle((0, y + 2, w, y + 2), fill=rgb('#2a1b16'))
        return b, g
    if mat == 'canopy':      # 천막: 빨강과 크림이 번갈아, 아래로 갈수록 바랜다
        c = FLAT['red'] if o.get('facet', 0) else FLAT['cream']; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, h * 2 // 3, w, h), fill=rgb(lum(c, -.14))); cluster(d, w, h, rgb(lum(c, -.2)), r, max(1, w * h // 190)); cluster(d, w, h, rgb(lum(c, .12)), r, max(1, w * h // 300)); d.rectangle((0, 0, 0, h), fill=rgb(lum(c, -.35)))
        if w * h > 200 and r.random() < .45: x = r.randrange(w // 2); d.polygon([(x, h // 3), (x + 4, h // 3 + 2), (x + 3, h * 2 // 3), (x - 1, h * 2 // 3 - 3)], fill=rgb('#3a2a26'))
        return b, g
    if mat == 'panel':      # 둘레 장식판: 금테 안에 그림 한 칸
        c = FLAT[('teal', 'cream', 'blue', 'cream')[int(o.get('facet', 0)) % 4]]; d.rectangle((0, 0, w, h), fill=rgb(FLAT['gold'])); d.rectangle((0, 0, w, 0), fill=rgb(lum(FLAT['gold'], .4))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(FLAT['gold'], -.45)))
        x, y = max(1, w // 9), max(1, h // 7); d.rectangle((x, y, w - 1 - x, h - 1 - y), fill=rgb(lum(c, -.3))); d.rectangle((x + 1, y + 1, w - 2 - x, h - 2 - y), fill=rgb(c)); m, n = w // 2, h // 2
        if w > 9 and h > 7: q = max(2, min(w, h) // 4); d.polygon([(m, n - q), (m + q, n), (m, n + q), (m - q, n)], fill=rgb(FLAT['red'] if c != FLAT['red'] else FLAT['cream'])); d.polygon([(m, n - q // 2), (m + q // 2, n), (m, n + q // 2), (m - q // 2, n)], fill=rgb(FLAT['gold']))
        return b, g
    if mat == 'map':
        d.rectangle((0, 0, w, h), fill=rgb('#c9b98e')); d.rectangle((3, 3, w - 4, h - 4), fill=rgb('#7f9a6a')); [d.line([(w * a // 92, h * b // 60) for a, b in q], fill=rgb('#d9c9a3'), width=k) for q, k in ((((46, 56), (46, 40), (52, 22), (40, 8)), 4), (((46, 44), (26, 42), (16, 24), (24, 12)), 3), (((48, 40), (74, 42), (78, 20)), 3), (((52, 22), (30, 24)), 2))]; d.polygon([(w * a // 92, h * b // 60) for a, b in ((8, 44), (18, 40), (22, 50), (10, 54))], fill=rgb('#6f9fae')); d.line([(w * a // 92, h * b // 60) for a, b in ((84, 14), (70, 7), (50, 9), (34, 5), (10, 8), (7, 26))], fill=rgb('#6b4a3a'), width=2)
        for x, y, c in ((w // 4, h // 3, '#a8453a'), (w * 2 // 3, h // 2, '#4f7c96'), (w // 2, h // 5, '#b98a3c'), (w * 4 // 5, h * 3 // 4, '#a8453a')): d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=rgb(c)); d.ellipse((x - 2, y - 2, x + 1, y + 1), fill=rgb(lum(c, .35)))
        d.polygon([(w * 3 // 4, 3), (w - 4, 3), (w - 4, h // 3)], fill=rgb('#7a6a4c')); return b, g
    if mat == 'grille':
        d.rectangle((0, 0, w, h), fill=rgb('#23252a'))
        for y in range(1, h, 3): d.rectangle((1, y, w - 2, y), fill=rgb('#7d848a'))
        return b, g
    if mat not in FLAT: return elites.painter(mat, w, h, r, phase, rust=rust, **o)
    c = FLAT[mat]; n = w * h; d.rectangle((0, 0, w, h), fill=rgb(c))
    if mat in ('deck', 'wood', 'wood_d'):
        for y in range(3, h, 5): d.rectangle((0, y, w, y), fill=rgb(lum(c, -.35)))
        cluster(d, w, h, rgb(lum(c, -.13)), r, max(1, n // 150)); cluster(d, w, h, rgb(lum(c, .1)), r, n // 260)
    elif n > 24:
        d.rectangle((0, h * 3 // 4, w, h), fill=rgb(lum(c, -.12))); cluster(d, w, h, rgb(lum(c, .09)), r, max(0, n // 200)); cluster(d, w, h, rgb(lum(c, -.13)), r, max(0, n // 170))
        k = rust or (mat in ('pipe', 'pipe_d', 'steel', 'steel_d', 'booth', 'rail') and n > 50)
        if k: rough(d, w, h, r, int(k) * max(1, n // 420))
    if w > 2 and h > 2: d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .32))); d.rectangle((0, 1, 0, h), fill=rgb(lum(c, .16))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.45))); d.rectangle((w - 1, 0, w, h - 1), fill=rgb(lum(c, -.28)))
    if mat in ('steel', 'steel_d') and w > 9 and h > 8:
        for x in (2, w - 4):
            for y in (2, h - 4): d.rectangle((x, y, x + 1, y + 1), fill=rgb(lum(c, -.42))); d.point((x, y), fill=rgb(lum(c, .4)))
    if mat == 'bronze' and w > 6 and h > 6: d.rectangle((2, 2, w - 3, h - 3), fill=rgb(lum(c, -.18))); d.rectangle((3, 3, w - 4, max(3, h // 2)), fill=rgb(lum(c, .1)))
    return b, g


def horse(m, bone, at, yaw, k, pole=None, coat='horse', saddle='saddle', rear=True):
    """회전목마의 말. at 은 배 가운데, 앞은 yaw 쪽. k: 크기. rear: 앞발을 들었는가."""
    R = rot(y=yaw) @ rot(x=16 if rear else 0); at = np.array(at, float); P = lambda x, y, z: at + R @ (np.array((x, y, z), float) * k)
    L = lambda a, b, s, t, mat: m.limb(bone, P(*a), P(*b), (s[0] * k, s[1] * k), (t[0] * k, t[1] * k), mat)
    L((0, -3.6, 0), (0, 4, 0), (7.4, 17), (7, 18), coat); L((0, -3, -7.4), (0, 4.6, -8), (6.8, 6), (6, 6), coat); L((0, -2.4, 7.6), (0, 4.6, 7.6), (7.8, 6.6), (6.4, 6), coat)
    L((0, 2, -8.6), (0, 13.4, -13.4), (5.4, 7.6), (3.8, 5), coat); L((0, 12.4, -11), (0, 9.4, -21), (4.4, 5.4), (3, 3.6), coat); L((0, 9.9, -19.6), (0, 8.6, -22.6), (3.4, 3.8), (2.6, 2.8), 'hoof')
    for s in (-1, 1): L((s * 1.5, 14.6, -11.6), (s * 1.8, 18, -11.8), (1.3, 1.5), (.4, .5), coat); L((s * 2.25, 12, -14.4), (s * 2.3, 13.2, -14.4), (.5, 1.3), (.5, 1.3), 'dark')
    for i in range(5): t = i / 4; L((0, 4.6 + 9.6 * t, -5.4 - 5.2 * t), (0, 8.4 + 9.4 * t, -4.6 - 5.6 * t), (1.7, 3.2), (1.3, 1.8), 'mane')
    L((0, 15.6, -12.4), (0, 13, -16), (1.5, 1.6), (1, 1), 'mane'); L((0, 11.6, -15.2), (0, 9.4, -15.8), (4.9, 1), (4.5, 1), 'gold'); L((0, 11, -18.6), (0, 7.6, -19), (4.2, .9), (3.8, .9), 'gold')
    L((0, 3.6, .4), (0, 6, .4), (8, 9), (6.4, 7), saddle); L((0, 5.6, 3.4), (0, 8.4, 4.2), (6, 1.8), (4.6, 1.2), saddle); L((0, -4, .4), (0, 4, .4), (7.9, 2), (7.9, 2), 'gold'); L((0, -1.6, -9), (0, 3.4, -10.6), (7.2, 1.4), (6.6, 1.4), 'gold')
    for s in (-1, 1):
        if rear: A = (((2.4, -2.4, -8), (2.8, -7.4, -14), (2.8, -13.4, -11.6)) if s > 0 else ((2.4, -2.4, -8), (2.8, -5, -15), (2.8, -11.6, -15.6)))
        else: A = ((2.4, -2.4, -7.6), (2.6, -9.6, -7.4), (2.6, -17, -7))
        B = ((2.6, -2.4, 7.8), (2.8, -9, 11), (2.8, -16.4, 9.4)) if not rear else ((2.6, -2.4, 7.8), (2.8, -9, 9), (2.8, -15, 14.6))
        for q in (A, B):
            a, b, c = [(s * v[0], v[1], v[2]) for v in q]; L(b, a, (2.5, 2.8), (3.6, 4.6), coat); L(c, b, (1.9, 2.1), (2.5, 2.7), coat); z = np.array(c) + (np.array(c) - b) / np.linalg.norm(np.array(c) - b) * 2.2; L(tuple(z), c, (2.9, 3.1), (2.1, 2.3), 'hoof')
    for a, b, s, t in (((0, 4, 10.4), (0, 3, 15), 2.2, 2.8), ((0, 3.4, 14.6), (0, -5, 17), 2.8, 2), ((0, -4.6, 17), (0, -9, 15.8), 2, .8)): L(a, b, (s, s), (t, t), 'mane')
    if pole: m.limb(bone, at + (0, pole[0], 0), at + (0, pole[1], 0), (1.5 * k, 1.5 * k), (1.5 * k, 1.5 * k), 'gold')


def canopy(m, bone, c, R, rise, skirt, n, bulb='bulb', panels=True, tip=True):
    """회전목마 지붕: 번갈아 물들인 천막, 물결 장식판, 둘레 전구."""
    c = np.array(c, float); q = lambda i, r, y: c + (math.sin(T * i / n) * r, y, math.cos(T * i / n) * r); mid = .46
    for i in range(n):
        o = dict(facet=i % 2); j = i + 1; tint = o
        m.quad(bone, (q(i, R * mid, rise * .72), q(i, R, 0), q(j, R, 0), q(j, R * mid, rise * .72)), 'canopy', **tint); m.quad(bone, (q(i, R * .07, rise), q(i, R * mid, rise * .72), q(j, R * mid, rise * .72), q(j, R * .07, rise)), 'canopy', **tint)
        m.quad(bone, (q(j, R, 0), q(j, R * .1, 1), q(i, R * .1, 1), q(i, R, 0)), 'dark')
        if panels:
            a, b = q(i, R * 1.03, 0), q(j, R * 1.03, 0); y = np.array((0, skirt, 0)); u = (b - a); m.quad(bone, (a + y * .35, a - y * .65, b - y * .65, b + y * .35), 'panel', facet=i); m.quad(bone, (b + y * .35, b - y * .65, a - y * .65, a + y * .35), 'gold')
            p = (a + b) / 2; m.quad(bone, (p - u * .2 + y * .72, a + u * .1 + y * .34, b - u * .1 + y * .34, p + u * .2 + y * .72), 'gold')
            for t in (.2, .5, .8): v = a + u * t - y * .74; s = R * .022; m.box(bone, v, (s * 2, s * 2, s * 2), bulb)
    if tip:
        for k, (w, h) in enumerate(((.13, .1), (.08, .14), (.13, .07), (.05, .2))): y = rise * (1 + sum((.1, .14, .07, .2)[:k])) ; m.box(bone, c + (0, y + rise * h / 2, 0), (R * w, rise * h, R * w), 'gold' if k % 2 else 'red', top=(.8, .8))


def wheel(m, c, R, n, t, hub='wheel', bulbs='bulb', cabin=1., hot=0, twin=True, skip=()):
    """관람차 바퀴. 축은 z. 객차는 저마다 본을 가져 늘 바로 선다."""
    c = np.array(c, float); q = lambda a, r, z: c + (math.sin(a) * r, math.cos(a) * r, z); D = t
    for z in ((-D, D) if twin else (0,)):
        for r_ in (R, R * .72):
            for i in range(n * 2): a, b = T * i / n / 2, T * (i + 1) / n / 2; m.limb(hub, q(a, r_, z), q(b, r_, z), (t * .42, t * .42), (t * .42, t * .42), 'pipe' if i % 3 else 'pipe_d')
        for i in range(n): a = T * i / n; m.limb(hub, q(a, R * .07, z), q(a, R, z), (t * .36, t * .36), (t * .3, t * .3), 'pipe' if i % 2 else 'pipe_d', **{})
        for i in range(n): a, b = T * i / n, T * (i + .5) / n; m.limb(hub, q(a, R * .72, z), q(b, R, z), (t * .2, t * .2), (t * .2, t * .2), 'pipe_d'); m.limb(hub, q(a + T / n, R * .72, z), q(b, R, z), (t * .2, t * .2), (t * .2, t * .2), 'pipe_d')
    if hot:
        for i in range(n): a = T * i / n; m.limb(hub, q(a, R * .08, D * 1.1), q(a, R * hot, D * 1.1), (t * .34, t * .34), (t * .14, t * .14), 'heat')
    disc(m, hub, c, R * .13, t * 2.9, 'bronze', 'z', 10); disc(m, hub, c, R * .08, t * 3.5, 'steel_d', 'z', 8)
    for i in range(n):
        a = T * i / n; p = q(a, R, 0)
        if twin: m.limb(hub, p - (0, 0, D), p + (0, 0, D), (t * .3, t * .3), (t * .3, t * .3), 'pipe_d')
        for z in (-D, D): m.box(hub, q(T * (i + .5) / n, R * 1.0, z * 1.25), (t * .62, t * .62, t * .62), bulbs)
        if i in skip: continue
        b = m.bone(f'g{i}', p, hub); k = R * .085 * cabin; col = ('red', 'teal', 'cream', 'blue', 'bronze')[i % 5]
        m.limb(b, p - (0, k * 1.15, 0), p, (k * .2, k * .2), (k * .2, k * .2), 'pipe_d'); m.box(b, p - (0, k * 1.3, 0), (k * 2.1, k * .36, k * 1.7), col, top=(.7, .7)); m.box(b, p - (0, k * 2.75, 0), (k * 1.9, k * .95, k * 1.5), col, top=(1.1, 1.1), rust=1); m.box(b, p - (0, k * 2.24, 0), (k * 2.2, k * .2, k * 1.8), 'pipe_d')
        for x in (-1, 1):
            for z in (-1, 1): m.limb(b, p + (x * k * .9, -k * 2.3, z * k * .7), p + (x * k * .8, -k * 1.4, z * k * .6), (k * .18, k * .18), (k * .18, k * .18), 'pipe')


def teller():
    """매표원. 매표소가 머리, 회전목마가 어깨, 선로가 팔뚝, 관람차가 등이다."""
    m = Mesh('teller', 64); P, D, G, B = 'steel', 'steel_d', 'gap', 'bronze'
    m.bone('hips', (0, 66, 0)); m.bone('torso', (0, 76, 0), 'hips'); m.bone('head', (0, 122, -8), 'torso'); m.bone('core', (0, 102, -16), 'torso'); m.bone('wheel', (0, 136, 34), 'torso')
    # 골반과 허리
    m.box('hips', (0, 66, 0), (34, 12, 22), D, top=(1.1, 1)); m.box('hips', (0, 58, -4), (15, 20, 20), P, top=(1.5, 1.1)); m.box('hips', (0, 72, -10), (20, 6, 5), P)
    for s in (-1, 1): m.box('hips', (s * 17, 68, -4), (13, 14, 22), P, r=(0, 0, -s * 14), top=(1.1, .9))
    m.box('torso', (0, 80, 0), (17, 16, 15), G); m.limb('torso', (-7, 74, -7), (-10, 90, -9), (4, 4), (4, 4), B); m.limb('torso', (7, 74, -7), (10, 90, -9), (4, 4), (4, 4), B)
    for y in (70, 79): m.box('hips' if y < 74 else 'torso', (0, y, 12), (11, 8, 6), D); m.box('hips' if y < 74 else 'torso', (0, y, 15.4), (7, 6, 1.4), 'ember')
    # 가슴: 여섯 모난 창살 우리, 안에서 불이 탄다
    m.box('torso', (0, 106, 4), (60, 34, 28), D, top=(1.05, .95)); m.box('torso', (0, 92, 2), (40, 14, 26), D, top=(1.3, 1.05))
    m.box('core', (0, 102, -14), (30, 24, 12), 'ember')
    hexa = [(-20, -12), (-11, -25), (11, -25), (20, -12)]
    for y, h, k in ((88, 6, 1), (117, 5, 1.08)):
        for (x0, z0), (x1, z1) in zip(hexa, hexa[1:]): m.hexa('torso', [(x1 * k, y - h / 2, z1 * k), (x0 * k, y - h / 2, z0 * k), (x0 * k, y - h / 2, -6), (x1 * k, y - h / 2, -6), (x1 * k, y + h / 2, z1 * k), (x0 * k, y + h / 2, z0 * k), (x0 * k, y + h / 2, -6), (x1 * k, y + h / 2, -6)], B if y < 100 else P)
    for (x0, z0), (x1, z1) in zip(hexa, hexa[1:]):
        for t in np.linspace(0, 1, 5 if abs(x1 - x0) > 15 else 4)[:-1]: x, z = x0 + (x1 - x0) * t, z0 + (z1 - z0) * t; m.limb('torso', (x, 90, z), (x * 1.06, 116, z * 1.06), (2.2, 2.2), (2.2, 2.2), B)
    m.limb('torso', (20, 90, -12), (21.2, 116, -12.7), (2.2, 2.2), (2.2, 2.2), B)
    m.box('torso', (0, 121, -13), (42, 5, 20), 'red', r=(-9, 0, 0), top=(.94, .9), rust=1)
    for s, t in ((1, '매표'), (-1, '소')): m.box('torso', (s * 27, 104, -15), (22, 15, 4), D, r=(0, s * 24, s * 10), over={'front': dict(mat='sign', text=(t, '#8c2e26', '#d2c29a'), size=(44, 30))})
    m.box('torso', (0, 104, 19), (26, 30, 8), D); m.box('torso', (0, 113, 24), (17, 13, 3), P); m.box('torso', (0, 113, 25.6), (12, 9, 1.4), 'vent'); m.box('torso', (0, 96, 24), (19, 14, 4), P); m.box('torso', (0, 96, 26.2), (14, 10, 1.2), 'grille')
    for s in (-1, 1): m.box('torso', (s * 26, 122, 0), (16, 15, 26), P, r=(0, 0, -s * 10), top=(.86, .9)); m.box('torso', (s * 20, 128, -6), (10, 20, 12), P, r=(8, 0, s * 8), top=(.8, .8)); m.limb('torso', (s * 22, 86, 16), (s * 5, 136, 31), (6, 6), (5, 5), 'pipe_d'); m.limb('torso', (s * 24, 118, 12), (s * 3, 136, 31), (5, 5), (5, 5), 'pipe')
    # 머리: 작은 매표소
    m.box('head', (0, 128, -12), (26, 9, 20), 'booth', rust=1); m.box('head', (0, 128, -22.4), (16, 5, 1.2), 'gold', over={'front': dict(mat='sign', text=('1회권', '#5a3c20', '#c59a4e'), size=(48, 17))}); m.box('head', (0, 133.4, -13), (29, 2.6, 24), 'gold')
    m.box('head', (0, 142, -10), (23, 15, 15), 'dark')
    for s in (-1, 1): m.box('head', (s * 11.6, 142, -12), (4, 16, 19), 'booth'); m.box('head', (s * 7.4, 141.6, -21.4), (4.4, 15, 1), 'grey', r=(0, s * 16, s * 3)); m.box('head', (s * 4.3, 143.4, -18), (4, 2.6, 1), 'eye', light='#ff8a22', r=(0, 0, -s * 14)); m.box('head', (s * 4.1, 143.6, -18.5), (1.6, 1.3, .8), 'eye', light='#ffe7a8', r=(0, 0, -s * 14))
    for i in range(5): x = -6.4 + i * 3.2; m.limb('head', (x, 145.6 - (i % 2) * 1.6, -21.6), (x, 150, -21.2), (.5, .5), (2.8, 1), 'grey'); m.limb('head', (x + .6, 134.4, -21), (x + .6, 138.6 + (i % 2) * 1.4, -21.4), (2.6, 1), (.5, .5), 'grey')
    m.box('head', (0, 151.4, -12), (31, 4, 24), 'red', rust=1); m.box('head', (0, 156.6, -21), (29, 9, 3), 'cream', over={'front': dict(mat='sign', text=('매표소', '#a8332a', '#dcccA6'), size=(58, 18))}, top=(.86, 1)); m.box('head', (0, 162.4, -21), (13, 4, 3), 'red', top=(.6, 1)); m.box('head', (0, 155, -10), (24, 5, 17), 'red', top=(.6, .6))
    for i in range(7): m.box('head', (-12 + i * 4, 149.4, -24), (1.9, 1.9, 1.6), 'bulb')
    # 관람차
    wheel(m, (0, 136, 34), 53, 10, 4, hot=.55, cabin=1.15, bulbs='bulb_hot'); m.limb('torso', (0, 136, 16), (0, 136, 42), (9, 9), (9, 9), 'pipe_d')
    for s in (-1, 1): m.limb('torso', (s * 26, 84, 40), (0, 138, 42), (5.4, 5.4), (5, 5), 'pipe_d'); m.box('torso', (s * 27, 83, 32), (10, 8, 24), D)
    for (x, y, z), d, l, w in (((17, 128, -10), (.1, 1, -.1), 24, 5), ((24, 128, -5), (.5, 1, 0), 17, 4), ((13, 126, -14), (-.1, 1, -.5), 13, 3.2), ((28, 124, -10), (.9, .8, -.3), 13, 3.2), ((19, 118, -22), (.5, .5, -1), 11, 2.8), ((12, 121, -23), (-.1, .9, -.8), 9, 2.4)):
        for s in (-1, 1): m.crystal('torso', (s * x, y, z), (s * d[0], d[1], d[2]), l * (1 if s > 0 else .86), w)
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, h = m.bone(f'au_{n}', (s * 34, 118, 0), 'torso'), m.bone(f'al_{n}', (s * 55, 84, -2), f'au_{n}'), m.bone(f'hand_{n}', (s * 62, 42, -10), f'al_{n}')
        c = m.bone(f'merry_{n}', (s * 50, 122, 0), a)
        disc(m, a, (s * 36, 112, -12), 9, 8, B, 'z'); disc(m, a, (s * 36, 112, -16.4), 5, 2, D, 'z'); m.box(a, (s * 42, 112, 0), (24, 18, 22), D)
        # 어깨에 얹힌 회전목마
        ce = np.array((s * 50, 118, 0)); disc(m, c, ce + (0, -7, 0), 23, 4, B, 'y', 12); disc(m, c, ce + (0, -3, 0), 21, 4, 'red', 'y', 12); disc(m, c, ce + (0, 9, 0), 11, 22, 'cream', 'y', 8)
        for i in range(12): t = T * i / 12; m.box(c, ce + (math.sin(t) * 23.4, -7, math.cos(t) * 23.4), (2.4, 2.4, 2.4), 'bulb')
        for i in range(8): t = T * i / 8; m.limb(c, ce + (math.sin(t) * 18, -2, math.cos(t) * 18), ce + (math.sin(t) * 18, 20, math.cos(t) * 18), (1.4, 1.4), (1.4, 1.4), 'gold'); m.box(c, ce + (math.sin(t) * 10.4, 9, math.cos(t) * 10.4), (6.4, 15, .8), 'panel', r=(0, math.degrees(t), 0), facet=i)
        canopy(m, c, ce + (0, 21, 0), 22, 17, 7, 12)
        horse(m, c, ce + (s * 17, 7, -13), -s * 52, .92, (-10, 14)); horse(m, c, ce + (s * 13, 7, 17), s * 148, .8, (-10, 14), coat='cream', saddle='blue')
        # 팔: 쇠판, 청동 마디, 선로로 짠 팔뚝
        m.limb(a, (s * 55, 84, -2), (s * 47, 110, 0), (13, 14), (16, 17), G); m.limb(a, (s * 53, 89, -3), (s * 48, 107, -1), (19, 19), (22, 21), P, rust=1); m.box(a, (s * 57, 98, -12), (12, 14, 4), D, r=(0, 0, s * 16)); disc(m, b, (s * 55, 84, -2), 9.6, 20, B); disc(m, b, (s * 55, 84, -2), 5, 22.6, D)
        p, q = np.array((s * 62, 48, -9)), np.array((s * 56, 80, -3)); m.limb(b, p, q, (14, 12), (13, 12), G)
        for k in (-1, 1): m.limb(b, p + (k * 9.6, 0, -8.6), q + (k * 9, 1, -8), (3, 3.6), (3, 3.6), 'rail'); m.limb(b, p + (k * 10, -1, 0), q + (k * 9.4, 2, 0), (3, 15), (3, 14), D); m.limb(b, p + (k * 9.6, 0, 9), q + (k * 9, 1, 8.6), (3, 3.6), (3, 3.6), 'rail')
        for i in range(6): t = (i + .5) / 6; v = p * (1 - t) + q * t; m.box(b, v + (0, 0, -8), (17, 2.6, 3), 'wood', r=(10, 0, s * 10)); m.box(b, v + (0, 0, 8.4), (17, 2.6, 3), 'wood', r=(10, 0, s * 10))
        m.limb(b, p + (0, 2, -9.6), q + (0, -4, -9), (3.4, 3), (3.4, 3), D); m.box(b, p + (0, -2, 0), (26, 7, 23), B, r=(10, 0, s * 9), rust=1)
        m.box(h, (s * 63, 36, -11), (20, 15, 17), P, r=(8, 0, s * 4), rust=1)
        for i in range(4):
            x = s * 63 + (i - 1.5) * 5.6; y = abs(i - 1.5); m.box(h, (x, 29.6, -18), (4.8, 5, 4), B); m.limb(h, (x + (i - 1.5) * .8, 18, -21), (x, 30, -17), (4, 4.4), (4.8, 5.4), P); m.limb(h, (x + (i - 1.5) * 1.4, 9 + y * 2, -17), (x + (i - 1.5) * .8, 18.6, -21), (3.2, 3.6), (4.2, 4.6), D); m.limb(h, (x + (i - 1.5) * 1.6, -3 + y * 3, -9), (x + (i - 1.5) * 1.4, 10 + y * 2, -17), (.7, .8), (3.2, 3.8), P)
        m.limb(h, (s * 46, 24, -16), (s * 53, 34, -12), (4.6, 5), (6, 6), D); m.limb(h, (s * 46, 14, -18), (s * 46, 24.6, -16), (3.4, 3.8), (4.6, 5), P); m.limb(h, (s * 49, 3, -14), (s * 46, 14.6, -18), (.7, .8), (3.4, 3.8), P)
        for (x, y, z), d, l, w in (((66, 76, 0), (.8, 1, 0), 18, 4), ((68, 68, 4), (1, .6, .3), 14, 3.4), ((70, 58, -2), (1, .7, -.2), 11, 3), ((64, 82, 5), (.5, 1, .5), 11, 2.8)) if s > 0 else (((66, 74, 1), (.9, 1, .1), 15, 3.6), ((68, 64, 3), (1, .6, .2), 11, 3)): m.crystal(b, (s * x, y, z), (s * d[0], d[1], d[2]), l, w)
        # 다리
        u, l, f = m.bone(f'lu_{n}', (s * 17, 64, 0), 'hips'), m.bone(f'll_{n}', (s * 25, 36, -6), f'lu_{n}'), m.bone(f'lf_{n}', (s * 28, 9, 1), f'll_{n}')
        disc(m, u, (s * 23, 62, 0), 10, 10, B); disc(m, u, (s * 23, 62, 0), 5.6, 12.6, D); m.limb(u, (s * 25, 36, -6), (s * 18, 64, 0), (12, 12), (14, 14), G); m.limb(u, (s * 25, 41, -7), (s * 21, 60, -3), (19, 18), (21, 21), P, rust=1); m.box(u, (s * 23, 51, -15), (12, 14, 4), D, r=(12, 0, s * 8))
        disc(m, l, (s * 25, 36, -6), 8.4, 22, B); disc(m, l, (s * 25, 36, -6), 4.6, 24.4, D); m.box(l, (s * 25.4, 36, -15), (16, 13, 6), P, r=(8, 0, 0), top=(.86, .8)); m.limb(l, (s * 28, 9, 1), (s * 25.4, 35, -5), (10, 10), (11, 11), G); m.limb(l, (s * 27.6, 12, -2), (s * 26, 30, -7), (20, 19), (17, 16), P, rust=1)
        for k in (-1, 1): m.limb(l, (s * 28 + k * 5, 10, 10), (s * 26 + k * 5, 32, 3), (3.4, 3.4), (3.4, 3.4), B)
        disc(m, l, (s * 28, 10, 1), 6.4, 22, B); m.box(f, (s * 28, 6, -2), (20, 10, 22), P, top=(.8, .76)); m.box(f, (s * 28, 3.4, 12), (14, 7, 9), D, top=(.8, .6))
        for k in (-1, 1): m.box(f, (s * 28 + k * 5.6, 4, -18), (9.4, 8, 14), P if k > 0 else D, top=(.84, .5), shift=(0, 2))
        m.crystal(u, (s * 32, 54, 0), (s * 1, .8, .1), 13, 3); m.crystal(u, (s * 31, 47, 4), (s * 1, .4, .3), 9, 2.4)
        ruinmobs.chain(m, 'torso', (s * 33, 106, -14), (s * 14, 86, -20), 13, 12); ruinmobs.chain(m, 'torso', (s * 34, 104, 12), (s * 14, 82, 12), 12, 10); ruinmobs.chain(m, 'hips', (s * 21, 62, -14), (s * 7, 50, -12), 11, 8); cable(m, 'torso', (s * 31, 100, 14), (s * 31, 70, 16), 0, 8, 2.2, 'pipe_d')
    return m


def merry_horse():
    """달려 나온 말. 몸에서 떨어진 다리 넷이 따로 움직인다."""
    m = Mesh('merry_horse', 12); m.bone('root', (0, 19, 0)); horse(m, 'root', (0, 19, 0), 0, 1.15, (-9, 20), rear=False)
    for n, s, z in (('f_r', 1, -8), ('f_l', -1, -8), ('h_r', 1, 8), ('h_l', -1, 8)): m.bone(n, (s * 3, 17, z), 'root')
    for f in m.faces:
        c = sum(f['p']) / len(f['p'])
        if c[1] < 15.2 and abs(c[0]) > 1 and c[2] < 15: f['bone'] = ('f_' if c[2] < 0 else 'h_') + ('r' if c[0] > 0 else 'l')
    for x, z, h in ((-2.4, -3, 7), (2.2, 3, 8), (1, 8, 5)): m.crystal('root', (x, 23, z), (x * .12, 1, .15), h, 1.5, n=5)
    return m


def merry_cabin():
    m = Mesh('merry_cabin', 13); m.bone('root', (0, 0, 0)); k = 13; b = 'root'
    m.box(b, (0, k * 1.45, 0), (k * 2.1, k * .36, k * 1.7), 'red', top=(.7, .7)); m.box(b, (0, -k * .2, 0), (k * 1.9, k * 1.1, k * 1.5), 'red', top=(1.1, 1.1), rust=1); m.box(b, (0, k * .4, 0), (k * 2.2, k * .2, k * 1.8), 'pipe_d'); m.box(b, (0, k * 1.75, 0), (k * .3, k * .5, k * .3), 'pipe_d')
    for x in (-1, 1):
        for z in (-1, 1): m.limb(b, (x * k * .9, k * .4, z * k * .7), (x * k * .8, k * 1.4, z * k * .6), (2.2, 2.2), (2.2, 2.2), 'pipe')
    return m


def make(preview=None):
    for m in (merry_horse(), merry_cabin()):
        m.paint(painter, W=256); m.export(); g = f'{ASSETS}/textures/mob/{m.name}_glow.png'
        if Image.open(g).getchannel('A').getbbox() is None: os.remove(g)
        if preview: m.preview(f'{preview}/{m.name}.png', size=(460, 460))
    m = teller(); m.paint(painter, W=512); print('teller', len(m.faces), m.WH)
    if preview:
        m.preview(f'{preview}/teller.png', yaw=26, pitch=6, size=(900, 900)); m.preview(f'{preview}/teller_b.png', yaw=212, pitch=6, size=(900, 900))
    m.export()


if __name__ == '__main__':
    import sys; make(sys.argv[1])
