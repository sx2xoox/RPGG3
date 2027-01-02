"""거리의 사람 열한 명. 앞의 다섯은 메신저로 연락하던 사람, 뒤의 여섯은 시민과 상인이다.

몸의 짜임은 outfits.py 와 같다. 손에 든 것은 팔 본에 붙여 걸을 때 함께 움직인다.
"""
from pathlib import Path

from outfits import *
from outfits import GUI
from PIL import ImageChops

TONE = {'fair': ('#e8b795', '#c48c6d', '#f3cbad'), 'mid': ('#dba07c', '#b97c5c', '#e9b391'), 'tan': ('#c98f6c', '#a3694b', '#d9a27f'), 'old': ('#d9a684', '#b58163', '#e6b998')}


def face(t, brow, lip='#9c5a48', age=0, glasses=False, lash=False, stern=False, beard=False, blush=False):
    s, lo, hi = TONE[t]
    def f(p):
        p.fill(s); p.r(0, 0, 16, 4, lo); p.r(0, 4, 2, 10, hi); p.r(14, 4, 2, 12, lum(s, -.09)); p.r(0, 15, 16, 1, lo)
        for x, a in ((2, 2), (10, 0)):
            p.r(x, 8, 4, 3, '#f1ece6'); p.r(x + a, 8, 2, 3, '#2b1a14'); p.r(x + a, 8, 1, 1, '#7a5240'); p.r(x, 7, 4, 1, '#3c241b' if lash else lum(s, -.3)); p.r(x, 11, 4, 1, lum(s, -.1))
            if lash: p.r(1 if x == 2 else 14, 7, 1, 2, '#3c241b')
            p.r(x, 5, 4, 1, brow)
            if stern: p.r(x + 2 if x == 2 else x, 6, 2, 1, brow)
            if age: p.r(x + (0 if x == 2 else 1), 12, 3, 1, lum(s, -.16))
            if age > 1: p.r(1 if x == 2 else 14, 9, 1, 2, lo); p.r(x, 5, 4, 1, lum(brow, .1))
            if blush: p.r(x, 12, 3, 1, '#dc9a80')
        p.r(7, 10, 2, 2, lum(s, -.09)); p.r(7, 11, 2, 1, lo); p.r(6, 13, 4, 1, lip)
        if age: p.r(4, 13, 1, 2, lum(s, -.16)); p.r(11, 13, 1, 2, lum(s, -.16)); p.r(4, 3, 8, 1, lum(s, -.12))
        if beard: p.r(2, 12, 3, 3, lum(s, -.14)); p.r(11, 12, 3, 3, lum(s, -.14)); p.r(4, 14, 8, 1, lum(s, -.18))
        if glasses:
            for x in (1, 9): p.r(x, 7, 6, 1, '#1d1d21'); p.r(x, 11, 6, 1, '#1d1d21'); p.r(x, 7, 1, 5, '#1d1d21'); p.r(x + 5, 7, 1, 5, '#1d1d21')
            p.r(7, 8, 2, 1, '#1d1d21')
    return f


def base(m, t, f, gloves=None):
    s, lo, _ = TONE[t]
    def side(p): p.fill(s); p.r(0, p.h - 1, p.w, 1, lo); p.r(0, 0, p.w, 3, lo)
    m.b('head', -4, 24, -4, 4, 32, 4, side, {'front': f, 'bottom': flat(lo)})
    for k in (-1, 1): m.b('head', min(4 * k, 4.6 * k), 26.3, -.4, max(4 * k, 4.6 * k), 28.6, 1, solid(s))
    m.b('body', -2, 23, -1.6, 2, 24.6, 1.6, flat(lo), skip='bottom')
    h = gloves or s
    def hand(p): p.fill(h); p.r(0, p.h - 2, p.w, 2, lum(h, -.16)); p.r(0, 0, p.w, 1, lum(h, -.16)); [p.r(x, p.h - 3, 1, 3, lum(h, -.16)) for x in range(2, p.w, 2) if p.w > 6]
    m.both('arm', 4.3, 12, -1.8, 7.7, 15.2, 1.8, hand)
    if gloves: m.both('arm', 4.1, 14.4, -2, 7.9, 15.6, 2, solid(lum(h, .1)))


def torso(m, c, shirt, gap=1.4, lo=12.2, w=.5, front=None, back=None, lapel=None, hem=None):
    """속옷 위에 앞이 열린 겉옷. gap: 앞이 벌어진 너비의 절반, 0 이면 잠근 옷."""
    m.b('body', -4, 11.6, -2.05, 4, 23.8, 2.05, shirt)
    z = -2.1 - w
    for s in (1, -1):
        a, b = sorted((gap * s, (4 + w) * s)); m.b('body', a, lo, z, b, 24.1, -1.9, cloth(c, 2), {'front': (lambda s: lambda p: (cloth(c, 2, seed=5 + s)(p), front and front(p, s)))(s)})
    m.b('body', -4 - w, lo, -1.9, 4 + w, 24.1, 2.1 + w, cloth(c, 3, seed=9), {'back': lambda p: (cloth(c, 3, seed=12)(p), back and back(p))}, skip='front')
    if hem: m.b('body', -4.15 - w, lo - .6, -2.2 - w, 4.15 + w, lo + .9, 2.2 + w, hem)
    if lapel:
        for s in (1, -1): m.box('body', ((gap + .75) * s, 20.9, z - .2), (1.7, 5.4, .45), solid(lapel), r=(0, 0, -11 * s), top=(1.3, 1)); m.box('body', (2.5 * s, 24, -.2), (1.2, 1.5, 4.9), solid(lapel), r=(0, 0, 12 * s))
        m.box('body', (0, 24.2, 2.3), (5.4, 1.5, .9), solid(lapel), r=(-8, 0, 0))


def coat(m, c, lo=4.6, w=.75, belt=None, buttons=None):
    """무릎까지 오는 외투 자락. 다리마다 반쪽씩 붙어 걸을 때 갈라진다."""
    for side, n in ((1, 'right_leg'), (-1, 'left_leg')):
        for a, b, y0, y1 in ((-2 - w, -1.5 - w, lo, 12.6), (1.5 + w, 2 + w, lo, 12.6)): x = sorted((side * (.9 if a < 0 else .02), side * (4.2 + w))); m.b(n, x[0], y0, a, x[1], y1, b, cloth(c, 2, seed=int(a) + 20))
        x = sorted((side * (3.7 + w), side * (4.2 + w))); m.b(n, x[0], lo, -1.5 - w, x[1], 12.6, 1.5 + w, cloth(c, 2, seed=31))
    if belt: m.b('body', -4.3 - w, 12, -2.35 - w, 4.3 + w, 13.3, 2.35 + w, solid(belt))


def suit_legs(m, c, y=2.6): legs(m, c, None, .1, y, None, 3); return m


def shoe(m, c, heel=False, sole='#1b1a1b', skin=None):
    if skin: m.both('leg', .5, 1, -1.5, 3.5, 3.2, 1.6, flat(TONE[skin][0]))
    shine = lambda p: p.fill(c).r(1, 0, max(1, p.w // 2), 1, lum(c, .35)).r(0, p.h - 1, p.w, 1, lum(c, -.2))
    m.both('leg', .3, .5, -1.6, 3.8, 2 if heel else 2.7, 2.3, shine); m.both('leg', .4, .5, -4, 3.7, 1.9, -1.6, shine, skip='back')
    if heel: m.both('leg', 1.2, 0, 1, 2.9, 1, 2.2, flat(sole)); m.both('leg', .4, 0, -4, 3.7, .5, -.8, flat(sole))
    else: m.both('leg', .2, 0, -4.1, 3.9, .8, 2.5, flat(sole))


def boots(m, c, top=5, sole='#1c1a18', lace='#6f665c'):
    def fr(p):
        p.fill(c); p.r(2, 0, p.w - 4, p.h, lum(c, -.22))
        for y in range(1, p.h, 2): p.r(2, y, p.w - 4, 1, lace)
    m.both('leg', .2, .8, -2.4, 4.3, top, 2.5, solid(c), {'front': fr}); m.both('leg', .25, .8, -4.1, 4.25, 2.9, -2.3, solid(lum(c, .05)), skip='back'); m.both('leg', .1, 0, -4.35, 4.45, 1, 2.75, lambda p: p.fill(sole).r(0, 0, p.w, 1, lum(sole, .2)))


def strands(m, c, rows, seed=0):
    """앞머리. rows: (x, 폭, 아래 끝 y, z, 기울기)"""
    for i, (x, w, y, z, t) in enumerate(rows): m.box('head', (x, (y + 32.2) / 2, z), (w, 32.2 - y, 1.1), hair(c, seed + i), r=(0, 0, t), top=(1.12, 1))


def cap(m, c, seed, lo=27.4, back=25, side=26.6, zb=4.7):
    """머리통을 감싸는 머리카락. side: 귀 앞 옆머리의 끝."""
    m.b('head', -4.5, lo, -3.5, 4.5, 32.6, zb, hair(c, seed)); m.b('head', -4.35, back, 1.2, 4.35, lo + .3, zb - .15, hair(c, seed + 1)); m.b('head', -4.4, 30.9, -4.5, 4.4, 32.55, -3.4, hair(c, seed + 2))
    for s in (1, -1): m.b('head', min(4 * s, 4.55 * s), side, -3.6, max(4 * s, 4.55 * s), lo + .2, -1.9, hair(c, seed + 3))


def bob(m, c, seed, lo=24.6):
    """턱까지 오는 단발."""
    m.b('head', -4.7, 28, -3.4, 4.7, 32.7, 4.8, hair(c, seed), top=(.97, .97)); m.b('head', -4.8, lo, .6, 4.8, 28.2, 4.9, hair(c, seed + 1))
    for s in (1, -1): m.box('head', (4.5 * s, 27.4, -1.9), (.9, 2 * (28.9 - lo) * .78, 3.9), hair(c, seed + 2), r=(0, 0, 2 * s)); m.box('head', (2.5 * s, 31.1, -4.2), (4.2, 2.3, 1.1), hair(c, seed + 3), r=(0, 0, 17 * s)); m.box('head', (4.1 * s, 29, -4), (1.3, 3.4, 1), hair(c, seed + 4), r=(0, 0, 5 * s))


# ---------------------------------------------------------------- 연락하던 사람들

def handler():
    m = Doll('person_0'); c = '#373c46'; H = '#232226'
    base(m, 'fair', face('fair', '#2a2526', '#b0604f', 1, lash=True)); bob(m, H, 3)
    m.b('head', 4.5, 26.6, -1.4, 5.1, 28, .4, solid('#1b1d21')); m.box('head', (4.4, 26, -2.6), (.4, .5, 2.6), solid('#1b1d21'), r=(20, 0, 0))
    def fr(p, s): p.r(1, p.h * 7 // 10, p.w - 2, 1, lum(c, -.35)); p.r(0 if s < 0 else p.w - 1, p.h * 3 // 5, 1, 1, '#9aa0a8')
    torso(m, c, rib('#1d1e22', step=1), .9, 11, .35, fr, lambda p: p.r(p.w // 2, 3, 1, p.h, lum(c, -.25)), '#424855'); m.b('body', -2.4, 23, -2, 2.4, 24.9, 2, rib('#232428', step=1))
    sleeves(m, c, .25, 14.9, None, solid('#2b2f38')); suit_legs(m, '#30343d'); shoe(m, '#1f2024', True, skin='fair')
    # 왼손에 든 태블릿
    def scr(p): p.fill('#8f99a3').rim('#8f99a3'); p.r(p.w // 2 - 2, p.h // 2 - 2, 4, 4, CYAN[2], True)
    m.box('left_arm', (-5.4, 13.6, -4), (5.6, 7.4, .6), solid('#6b747e'), r=(-16, 0, 14), over={'front': {'mat': scr}}); return m


def broker():
    m = Doll('person_1'); c = '#48433e'; H = '#26262b'
    base(m, 'mid', face('mid', '#222126', age=1, glasses=True, beard=True)); cap(m, H, 11, side=27.2)
    strands(m, H, ((3, 2.2, 29.6, -4.2, 14), (.9, 2.3, 30.2, -4.4, 9), (-1.3, 2.2, 29.8, -4.4, -8), (-3.3, 2, 29.4, -4.2, -12)), 5)
    for x, z, r in ((2.4, -1, (12, 0, -16)), (-1.6, .4, (-8, 20, 12)), (.6, 2.6, (-16, 0, -6))): m.box('head', (x, 32.8, z), (2.8, 1.3, 2.8), hair(H, 40 + int(x)), r=r)
    shirt = '#6d6a5e'
    def fr(p, s): p.r(1, p.h * 6 // 10, 3, 4, lum(c, -.25)); [p.r(0 if s < 0 else p.w - 1, y, 1, 2, lum(c, -.45)) for y in (8, 15)]
    torso(m, c, lambda p: (cloth(shirt, 2, seed=3)(p), p.r(p.w // 2, 0, 1, p.h, lum(shirt, -.2)))[0], 1.7, 12, .7, fr, lambda p: p.r(p.w // 2, 8, 1, p.h, lum(c, -.25)), '#544e48'); coat(m, c, 4.4, .75)
    m.b('body', -4.1, 11.5, -2.35, 4.1, 12.8, 2.3, solid('#1f1d1d')); m.b('body', -.9, 11.5, -2.6, .9, 12.8, -2.3, solid('#a9adb1'))
    for s in (1, -1): m.box('body', (.95 * s, 21, -2.6), (.45, 5.6, .3), flat('#3a8c9b'), r=(0, 0, -17 * s))
    m.b('body', -1, 15.9, -3, 1, 18.6, -2.6, lambda p: p.fill('#e5e8ea').r(1, 1, 2, 2, '#7b8b98').r(0, p.h - 1, p.w, 1, CYAN[1]))
    sleeves(m, c, .6, 14.9, None, solid('#3a3631')); suit_legs(m, '#2c2e34'); shoe(m, '#25221f')
    def case(p): b = '#4b4f55'; p.fill(b).rim(b); p.r(0, p.h // 2, p.w, 1, lum(b, -.35)); [p.r(x, p.h // 2 - 1, 2, 3, '#b9bec3') for x in (3, p.w - 5)]
    m.b('left_arm', -6.9, 5.4, -4.6, -5.1, 11.4, 4.6, solid('#40444a'), {'left': case, 'right': case}); m.b('left_arm', -6.3, 11.3, -1.4, -5.7, 12.5, 1.4, solid('#2a2c30')); return m


def mechanic():
    m = Doll('person_2'); c = '#475a78'; H = '#3a2c27'; lt = '#7b5233'
    base(m, 'fair', face('fair', '#30211c', '#b5634f', lash=True, blush=True), '#3b3a38'); cap(m, H, 21, 27.6, 24.4, 24.8, 4.9)
    strands(m, H, ((3.4, 2, 28.2, -4.2, 10), (1.4, 2, 29.4, -4.5, -7), (-.6, 2, 29, -4.6, 8), (-2.4, 1.8, 29.5, -4.5, -6), (-3.8, 1.7, 28, -4.1, -8)), 8)
    for s in (1, -1): m.box('head', (4.7 * s, 26.2, 1.6), (1.3, 3.8, 2), hair(H, 30), r=(0, 0, 14 * s)); m.box('head', (2.8 * s, 24.6, 4.4), (2.3, 2.4, 1.3), hair(H, 31), r=(-12, 0, 10 * s))
    m.b('head', -4.75, 30.6, -4.3, 4.75, 31.8, 4.95, solid('#4a3a30'))
    def lens(p): p.fill('#8f8b84').rim('#8f8b84'); p.r(1, 1, p.w - 2, p.h - 2, '#5b8792'); p.r(1, 1, 2, 2, '#b8d8dc')
    for s in (1, -1): m.b('head', min(.4 * s, 3.9 * s), 30, -5.5, max(.4 * s, 3.9 * s), 32.4, -4.4, solid('#6a5a4a'), {'front': lens})
    def fr(p, s): p.r(1, 6, p.w - 2, 6, lum(c, .1)); p.r(1, 6, p.w - 2, 2, lum(c, .2)); p.r(1, 8, p.w - 2, 1, lum(c, -.3)); p.r(2, 3, 3, 1, '#d08a3c'); p.r(p.w - 1 if s > 0 else 0, 0, 1, p.h, '#b4a27c')
    torso(m, c, cloth('#4d8fa0', 2), .5, 13, .4, fr, lambda p: p.r(2, 5, p.w - 4, 1, lum(c, -.3)), '#50658a')
    def sh(p): cloth(c, 1)(p); p.r(p.w // 2 - 2, 3, 4, 3, '#cf7f3a')
    m.both('arm', 3.9, 18.3, -2.5, 8.5, 24.1, 2.5, cloth(c, 1), {'out': sh}, top=(.94, .94)); m.both('arm', 3.85, 17.4, -2.6, 8.6, 18.9, 2.6, solid('#8ea0b5')); m.both('arm', 4.2, 15, -1.9, 7.8, 18, 1.9, solid(TONE['fair'][0]))
    # 공구 허리띠
    m.b('body', -4.55, 11.4, -2.55, 4.55, 13.1, 2.55, solid(lt)); m.b('body', -1, 11.3, -2.85, 1, 13.2, -2.5, solid('#b9bec3'))
    for x, k in ((3.4, '#8a5c38'), (-3, '#7a4f30')): m.b('body', x - 1.3, 9.4, -3.4, x + 1.3, 12.6, -2.4, solid(k))
    m.b('body', 2.6, 12.2, -3.2, 3.1, 14, -2.8, solid('#e0a23e')); m.b('body', -3.6, 12.2, -3.2, -3.1, 14, -2.8, solid('#c4563c')); m.b('body', -2.7, 12.2, -3.2, -2.3, 13.7, -2.8, flat('#b9bec3')); m.b('body', 4.4, 9.3, -1.4, 5.5, 12.6, 1.4, solid('#8a5c38'))
    legs(m, c, None, .45, 3.6, '#4d6182'); m.both('leg', .7, 6, -3, 3.7, 8.6, -2.3, solid('#6a5f4c')); boots(m, '#54483b')
    st = '#aab1b7'; m.box('right_arm', (6, 12.9, -4.2), (1, .7, 7.6), solid(st)); m.box('right_arm', (6, 12.9, -8.2), (2.6, .9, 1.6), solid(st))
    for s in (1, -1): m.box('right_arm', (6 + .95 * s, 12.9, -9.6), (.8, .9, 1.7), solid(st), r=(0, -12 * s, 0))
    return m


def camo(c, seed=0):
    def f(p):
        cloth(c, 1, seed=seed)(p); r = random.Random(seed + p.w * 3 + p.h)
        for i in range(max(1, p.w * p.h // 45)):
            k = lum(c, (-.2, .13)[i % 2]); x, y, n, h = r.randrange(-1, max(1, p.w - 3)), r.randrange(1, max(2, p.h - 3)), r.randint(3, 5), 2; p.r(x, y, n, h, k); p.r(x + r.choice((-1, 2)), y + h, n - 1, 1, k)
        p.r(0, p.h - 1, p.w, 1, lum(c, -.3))
    return f


def captain():
    m = Doll('person_3'); c = '#4b5142'; H = '#3b2f28'; web = '#33382f'
    base(m, 'tan', face('tan', '#2b201b', '#83503f', age=1, stern=True, beard=True), '#383732'); cap(m, H, 41, 28.4, 25.6, 27.6, 4.45); strands(m, H, ((3, 2, 30.4, -4.1, 0), (1, 2.1, 30.8, -4.2, 0), (-1, 2, 30.6, -4.2, 0), (-3, 2.1, 30.3, -4.1, 0)), 9)
    m.b('body', -2.3, 23, -2, 2.3, 24.6, 2, rib('#272a26', step=1)); m.b('body', -4.6, 11.4, -2.6, 4.6, 24.1, 2.6, camo(c, 3), {'front': lambda p: (camo(c, 5)(p), p.r(p.w // 2, 0, 1, p.h, lum(c, -.35)), p.r(1, 6, 6, 5, lum(c, .07)), p.r(1, 6, 6, 1, lum(c, -.3)))})
    for s in (1, -1): m.box('body', (2.5 * s, 23.9, -.4), (1.5, 1.6, 5.4), solid(lum(c, .08)), r=(0, 0, 12 * s)); m.b('body', min(2.1 * s, 3.3 * s), 13, -3, max(2.1 * s, 3.3 * s), 24.3, -2.55, solid(web)); m.b('body', min(2.1 * s, 3.3 * s), 13, 2.55, max(2.1 * s, 3.3 * s), 24.3, 3, solid(web)); m.b('body', min(2.4 * s, 4.9 * s), 11, -4.1, max(2.4 * s, 4.9 * s), 14, -2.6, lambda p: p.fill('#5f5f48').rim('#5f5f48').r(0, 2, p.w, 1, '#3c3d2f').r(p.w // 2, 2, 1, 2, '#a59a6e'))
    m.b('body', -4.8, 11.7, -2.8, 4.8, 13.3, 2.8, solid(web)); m.b('body', -1.1, 11.6, -3.1, 1.1, 13.4, -2.75, solid('#9da2a2'))
    def radio(p): p.fill('#22262a').rim('#22262a'); p.r(1, 1, p.w - 2, 3, '#4fae63', True); [p.r(x, y, 1, 1, '#6d747a') for x in (1, 3) for y in (5, 7)]
    m.b('body', -3.9, 17.3, -4, -1.8, 21.6, -2.9, solid('#22262a'), {'front': radio}); m.b('body', -3.7, 21.5, -3.7, -3.2, 25.6, -3.2, solid('#1b1e21')); m.b('body', 2.1, 19, -3.8, 3.4, 21.4, -2.9, solid('#565b4b'))
    def patch(p): p.r(p.w // 2 - 2, 4, 5, 6, '#2f3430'); p.r(p.w // 2 - 1, 5, 3, 4, '#a98d4c'); p.r(p.w // 2, 6, 2, 2, '#2f3430')
    sleeves(m, c, .55, 15, patch, solid(lum(c, -.15))); legs(m, c, None, .55, 4.2, lum(c, .05)); m.both('leg', .6, 6, -3.2, 3.9, 9, -2.4, lambda p: p.fill('#6b6e66').rim('#6b6e66').r(1, p.h // 2, p.w - 2, 1, '#484b45'))
    m.b('right_leg', 4.4, 6.4, -1.6, 5.8, 11.6, 1.6, solid('#262a27')); m.b('right_leg', -.0, 9.5, -2.75, 4.9, 10.3, 2.75, solid(web)); boots(m, '#4a4842', 5.2); return m


def informant():
    m = Doll('person_4'); c = '#2b2c30'; n = '#3c4754'; H = '#26201f'
    base(m, 'fair', face('fair', '#241c1b')); m.b('head', -4.3, 25, -1, 4.3, 30, 4.5, hair(H, 1)); strands(m, H, ((3.2, 2, 28.3, -4.3, 10), (1.1, 2, 29, -4.4, -6), (-1.1, 2, 28.5, -4.4, 8), (-3.2, 2, 28.2, -4.3, -8)), 3)
    def knit(p):
        p.fill(n)
        for x in range(0, p.w, 4): p.r(x, 0, 2, p.h, lum(n, .11)); p.r(x + 3, 0, 1, p.h, lum(n, -.14))
    m.b('head', -4.85, 29.4, -4.85, 4.85, 31.8, 4.9, knit); m.box('head', (0, 33, 0), (9.1, 2.6, 9.1), knit, top=(.8, .8))
    def fr(p): cloth(c, 2, seed=2)(p); w = p.w; p.r(3, p.h * 3 // 5, w - 6, 1, lum(c, .2)); p.r(3, p.h * 3 // 5, 1, 6, lum(c, .16)); p.r(w - 4, p.h * 3 // 5, 1, 6, lum(c, .16))
    m.b('body', -4.6, 12.4, -2.7, 4.6, 24, 2.7, cloth(c, 3, seed=5), {'front': fr}); m.b('body', -4.75, 11.4, -2.85, 4.75, 12.9, 2.85, rib(lum(c, -.08)))
    m.box('body', (0, 24.4, 3), (8.3, 3.7, 3), cloth(c, 1, .5), r=(-16, 0, 0), top=(.84, .8))
    for s in (1, -1): m.box('body', (2.9 * s, 24, -.6), (2, 2.2, 5.4), cloth(c, 1), r=(10, 0, 14 * s)); m.b('body', min(.9 * s, 1.3 * s), 19.3, -3.1, max(.9 * s, 1.3 * s), 23, -2.7, flat('#8e9196'))
    sleeves(m, c, .6, 14.9); legs(m, '#35353a', rib('#2c2c31'), .55, 3, '#3c3c42'); sneaker(m, '#3a3c40', '#e1e0da', '#bdbdb8', '#c9c9c4', '#77797d'); return m


# ---------------------------------------------------------------- 시민과 상인

# 시민은 저마다 세 가지 차림이 있다. 같은 사람이 줄지어 다니지 않게 한다

def worker_m(v=0):
    m = Doll(f'person_5_{v}'); c = ('#e4e7ea', '#c3d1de', '#e6dfd2')[v]; H = ('#2c2725', '#3a2e28', '#26262a')[v]; tie = ('#33496f', '#7a3b3b', '#47604f')[v]
    base(m, 'mid', face('mid', '#2a211e')); cap(m, H, 51, 28.2, 25.4, 27.4, 4.5); m.box('head', (1.2, 31.5, -4.2), (6, 2.3, 1.4), hair(H, 55), r=(0, 0, -8)); m.box('head', (-2.8, 31.3, -4.1), (2.7, 2.6, 1.2), hair(H, 56), r=(0, 0, 16))
    def fr(p): cloth(c, 2, seed=3)(p); p.r(p.w // 2, 0, 1, p.h, lum(c, -.15)); p.r(2, 8, 4, 5, lum(c, -.06)); p.r(2, 8, 4, 1, lum(c, -.2))
    m.b('body', -4.25, 12, -2.3, 4.25, 24, 2.3, cloth(c, 3, seed=8), {'front': fr})
    for s in (1, -1): m.box('body', (1.5 * s, 23.7, -1.6), (2.4, 1.2, 2.2), solid(c), r=(0, 0, 18 * s))
    m.box('body', (0, 22.9, -2.6), (1.4, 1.3, .7), solid(lum(tie, -.08))); m.box('body', (0, 18.3, -2.6), (1.7, 8.2, .4), solid(tie), top=(.55, 1))
    m.b('body', -4.3, 11.5, -2.4, 4.3, 12.8, 2.4, solid('#221f1f')); m.b('body', -.8, 11.5, -2.6, .8, 12.8, -2.35, solid('#a9adb1')); sleeves(m, c, .4, 15, None, solid(lum(c, -.07))); suit_legs(m, ('#3a3d44', '#2d3547', '#4d4740')[v]); shoe(m, '#2b2422')
    lt = '#744a30'; m.b('right_arm', 5.2, 5.6, -4.2, 6.8, 11.2, 4.2, solid(lt), {'right': lambda p: p.fill(lt).rim(lt).r(0, 4, p.w, 1, lum(lt, -.3)).r(p.w // 2 - 1, 4, 3, 3, '#c9a253')}); m.b('right_arm', 5.7, 11.1, -1.3, 6.3, 12.4, 1.3, solid('#4e3020'))
    m.b('left_arm', -7, 12.6, -5, -4.8, 15.8, -2.8, solid('#efece4'), {'front': lambda p: p.fill('#efece4').r(0, 2, p.w, 3, '#9a6a42')}); m.b('left_arm', -7.15, 15.7, -5.15, -4.65, 16.5, -2.65, solid('#3a2c25')); return m


def worker_f(v=0):
    m = Doll(f'person_6_{v}'); c = ('#c0a47c', '#6c7686', '#8d5f54')[v]; H = ('#44322b', '#272427', '#5d4031')[v]; d = lum(c, -.13)
    base(m, 'fair', face('fair', '#3a2822', '#c06655', lash=True, blush=True)); bob(m, H, 61, 24.3); m.b('head', -4.9, 24.9, -.3, -4.5, 25.7, .3, solid('#e2c15c')); m.b('head', 4.5, 24.9, -.3, 4.9, 25.7, .3, solid('#e2c15c'))
    def fr(p, s): [p.r(1 if s < 0 else p.w - 2, y, 1, 1, '#5d4730') for y in (11, 16)]; p.r(1, 18, p.w - 2, 1, lum(c, -.2))
    torso(m, c, cloth('#25272d', 2), 1.1, 12, .5, fr, lambda p: (p.r(1, 6, p.w - 2, 1, lum(c, -.25)), p.r(p.w // 2, 7, 1, p.h, lum(c, -.18))), lum(c, .08)); coat(m, c, 4.2, .6, d)
    sleeves(m, c, .4, 14.9, None, solid(d)); suit_legs(m, '#2c2f37', 3); shoe(m, '#232327', True, skin='fair')
    b = '#8a6a55'; m.b('right_arm', 7.9, 11.5, -3, 9.7, 17, 3.2, solid(b), {'right': lambda p: p.fill(b).rim(b).r(0, 3, p.w, 1, lum(b, -.25))}); m.box('body', (4.6, 21.6, 0), (.7, 6, 5.6), solid('#6f5342')); return m


def student(v=0):
    m = Doll(f'person_7_{v}'); c = '#2c3a58'; H = ('#3a2a22', '#272426', '#4c3427')[v]
    base(m, 'fair', face('fair', '#34251f', blush=True)); cap(m, H, 71, 27.8, 25.2, 26.6); strands(m, H, ((3.6, 1.8, 28, -4.2, 8), (1.9, 2, 29, -4.5, -6), (0, 2, 28.5, -4.6, 7), (-1.9, 1.9, 29.1, -4.5, -6), (-3.7, 1.7, 27.9, -4.2, -6)), 4)
    for x, z, r in ((1.8, -1.6, (14, 0, -18)), (-1.8, .2, (-10, 10, 14)), (.5, 2.4, (-20, 0, 6))): m.box('head', (x, 32.8, z), (2.6, 1.4, 2.6), hair(H, 80), r=r)
    def sh(p): p.fill('#858c96'); p.r(p.w // 2 - 3, 0, 6, 6, '#e8eaec'); p.r(p.w // 2 - 2, 6, 4, 2, '#e8eaec'); [p.r(0, y, p.w, 1, '#7a818b') for y in range(9, p.h, 3)]
    def fr(p, s):
        p.r(1, p.h * 7 // 10, p.w - 2, 1, lum(c, -.35)); p.r(0 if s < 0 else p.w - 1, p.h * 6 // 10, 1, 1, '#c9a84f')
        if s < 0: p.r(p.w - 5, 8, 3, 4, '#c9a84f'); p.r(p.w - 4, 9, 1, 2, '#2c3a58')
    torso(m, c, sh, 1.3, 11.4, .4, fr, None, '#35456a'); m.box('body', (0, 19.6, -2.45), (1.2, 6, .4), solid('#3e527c'), top=(.6, 1))
    sleeves(m, c, .35, 14.9, None, lambda p: p.fill(c).r(0, p.h - 1, p.w, 1, '#e8eaec')); suit_legs(m, '#6b6f78', 2.8); sneaker(m, '#2f3c58', '#eceae4', '#eceae4', '#eceae4', '#eceae4')
    pk = ('#33363d', '#5b6b57', '#7b4a42')[v]; m.b('body', -3.7, 13, 2.5, 3.7, 22.6, 6.2, solid(pk), {'back': lambda p: p.fill(pk).rim(pk).r(0, 7, p.w, 1, lum(pk, -.35)).r(2, 11, p.w - 4, 6, lum(pk, .1)).r(2, 11, p.w - 4, 1, lum(pk, -.3))})
    for s in (1, -1): m.b('body', min(2.7 * s, 3.9 * s), 15, -2.95, max(2.7 * s, 3.9 * s), 24.5, -2.5, solid(pk)); m.b('body', min(2.7 * s, 3.9 * s), 24.1, -2.8, max(2.7 * s, 3.9 * s), 24.6, 3, flat(pk))
    m.box('left_arm', (-6, 11.6, -.6), (.9, 5, 6.6), solid('#dfe3e6'), r=(8, 0, 0), over={'left': {'mat': solid('#5b6a84')}}); return m


def vendor(k=0):
    m = Doll(f'person_8_{k}'); v = ('#6b4a3d', '#4e5b4a', '#5a4a63')[k]; sl = ('#8b5870', '#5d7690', '#a8674e')[k]; ap = ('#dcc9a3', '#cfd6cf', '#e0c3b4')[k]; H = '#3c3331'
    base(m, 'old', face('old', '#4a3b35', '#a9604c', age=2, blush=True)); m.b('head', -4.6, 28, -3, 4.6, 32.6, 4.7, hair(H, 81))
    # 뽀글뽀글한 파마
    R = random.Random(8)
    for x, y, z in [(a, 32.6, b) for a in (-3, 0, 3) for b in (-2.6, .4, 3.4)] + [(s * 4.6, y, z) for s in (1, -1) for y in (30.9, 28.2) for z in (-2.2, .9, 3.6)] + [(a, 31.5, -4.2) for a in (-3.2, -1.1, 1.1, 3.2)] + [(a, y, 4.7) for a in (-3, 0, 3) for y in (30.6, 27.6)]: m.box('head', (x, y, z), (2.9, 2.7, 2.9), hair(H, int(x * 3 + y + z * 5)), r=(R.uniform(-25, 25), R.uniform(-30, 30), R.uniform(-25, 25)))
    def flower(p, c):
        for i, (x, y) in enumerate((int(p.w * a), int(p.h * b)) for a, b in ((.12, .12), (.6, .2), (.3, .48), (.78, .62), (.1, .8), (.52, .86))):
            k = ('#d9756a', '#e29a7c')[i % 2]; p.r(x, y + 1, 3, 1, k); p.r(x + 1, y, 1, 3, k); p.r(x + 1, y + 1, 1, 1, '#f3e1a0'); p.r(x + 3, y + 3, 2, 1, '#7d9a6a')
    def quilt(p): cloth(v, 1)(p); [p.r(0, y, p.w, 1, lum(v, -.2)) for y in range(4, p.h, 5)]
    m.b('body', -4.6, 11.6, -2.6, 4.6, 24, 2.7, quilt); m.b('body', -2.3, 23, -2.1, 2.3, 24.7, 2.1, solid('#6c4f72'))
    def apron(p): p.fill(ap).rim(ap); flower(p, ap)
    def skirt(p): p.fill(ap).rim(ap); flower(p, ap); p.r(3, 3, p.w - 6, 1, lum(ap, -.25))
    m.b('body', -3.5, 11.8, -3.1, 3.5, 21.4, -2.6, solid(ap), {'front': apron}); m.b('body', -4.9, 11.9, -2.9, 4.9, 13, 2.95, solid('#e9dcc0'))
    for s in (1, -1): m.b('body', min(2.5 * s, 3.3 * s), 21.2, -3, max(2.5 * s, 3.3 * s), 24.5, -2.6, flat('#e9dcc0'))
    m.both('leg', .05, 4.6, -3.25, 4.6, 12.2, -2.75, solid(ap), {'front': skirt})
    def dots(p): cloth(sl, 2)(p); [p.r(x, y, 1, 1, '#d9a9b4') for x in range(2, p.w, 4) for y in range(3 + x % 3, p.h, 5)]
    m.both('arm', 3.9, 16.6, -2.5, 8.5, 24.1, 2.5, dots, top=(.94, .94)); m.both('arm', 3.8, 14.8, -2.65, 8.6, 17.6, 2.65, solid('#a9a3a0')); legs(m, '#6e564d', None, .6, 4.6, None, 2)
    bt = '#3c4f6d'; m.both('leg', .25, .8, -2.5, 4.3, 6, 2.5, solid(bt)); m.both('leg', .25, .8, -4, 4.3, 2.8, -2.4, solid(bt), skip='back'); m.both('leg', .1, 0, -4.2, 4.5, .9, 2.7, flat('#26324a'))
    # 채소 바구니
    wk = '#a9793f'
    def weave(p): p.fill(wk); [p.r(x, y, 2, 1, lum(wk, (-.2, .14)[(x // 2 + y // 2) % 2])) for x in range(0, p.w, 2) for y in range(0, p.h, 2)]; p.r(0, 0, p.w, 1, lum(wk, .25))
    m.box('left_arm', (-5.2, 8.9, -4.2), (7.4, 3.6, 5), weave, top=(1.14, 1.14), bottom=None)
    for x in (-8.9, -1.5): m.box('left_arm', (x, 12, -4.2), (.5, 4, .8), flat(wk), r=(0, 0, 14 if x < -5 else -14))
    m.box('left_arm', (-5.2, 14, -4.2), (6.9, .5, .8), flat(wk))
    for x, z, k, h in ((-7.6, -5, '#7fa04c', 2), (-6, -4, '#c4473a', 1.9), (-4.4, -5.1, '#e8e4d4', 2), (-3, -3.6, '#5f8a44', 2.4), (-5.2, -2.9, '#8fb25a', 2)): m.box('left_arm', (x, 11, z), (h, h, h), solid(k), r=(10, 30, 8))
    for a in (-14, 4, 20): m.box('left_arm', (-3 - a * .05, 12.9, -5), (.7, 3.2, .5), solid('#4f8a46'), r=(0, 0, a))
    return m


def rider(v=0):
    m = Doll(f'person_9_{v}'); c = ('#3b3f45', '#34425a', '#4c4a46')[v]; o = '#d97a35'; H = '#2a2321'
    base(m, 'mid', face('mid', '#2a201d')); m.b('head', -4.25, 25.6, -2.4, 4.25, 29.6, 4.35, hair(H, 91))
    def cp(p): p.fill(c).rim(c)
    m.b('head', -4.6, 29.3, -4.6, 4.6, 31.2, 4.7, cp, {'front': lambda p: p.fill(c).r(p.w // 2 - 3, 0, 6, 3, o)}); m.box('head', (0, 32.3, 0), (9.2, 2.3, 9.3), cp, top=(.78, .78)); m.box('head', (0, 29.3, -6.2), (8, .6, 3.6), solid(lum(c, -.08)), r=(9, 0, 0))
    def fr(p, s): h = p.h; p.r(0, 3, p.w, h // 3, o); p.r(0, 3 + h // 3, p.w, 1, lum(o, -.3)); p.r(1, 5, p.w - 2, 1, '#e9e6df'); p.r(p.w - 1 if s > 0 else 0, 0, 1, h, '#8b9096')
    torso(m, c, flat('#26282c'), .25, 12.6, .7, fr, lambda p: (p.r(0, 3, p.w, p.h // 3, o), p.r(3, 6, p.w - 6, 2, '#e9e6df')), None, rib('#2d3035')); m.b('body', -2.9, 23.2, -2.9, 2.9, 25.4, 2.9, solid('#33373c'))
    def sh(p): p.r(0, 2, p.w, p.h // 4, o); p.r(p.w // 2 - 2, 4, 4, 2, '#e9e6df'); p.r(0, p.h * 3 // 5, p.w, 4, o)
    sleeves(m, c, .65, 15, sh, solid('#26282c')); k = ('#58573f', '#3c3f46', '#5d5346')[v]; legs(m, k, None, .55, 4, lum(k, .05)); m.both('leg', .7, 6, -3.1, 3.8, 8.6, -2.4, solid('#3b3c36')); boots(m, '#57493a')
    bx = '#b98d5c'; m.b('right_arm', 3.3, 11.8, -8, 9, 16.3, -2.4, solid(bx), {'top': lambda p: p.fill(bx).r(p.w // 2 - 1, 0, 2, p.h, '#d9be92'), 'front': lambda p: p.fill(bx).r(p.w // 2 - 1, 0, 2, 3, '#d9be92').r(p.w - 5, p.h - 4, 3, 2, '#7d5b38')})
    hl = '#2c2f34'; m.b('left_arm', -9.4, 9.6, -3, -5.4, 14, 2.6, solid(hl), {'front': lambda p: p.fill(hl).r(1, 2, p.w - 2, 4, '#6d8894').r(1, 2, 3, 1, '#b5cad2')}); m.box('left_arm', (-7.4, 14.6, -.2), (4, 1.4, 5.6), solid(o), top=(.75, .75)); return m


def resident(k=0):
    m = Doll(f'person_10_{k}'); v = ('#8a7f5c', '#5f6b78', '#7a5f4e')[k]; sh = ('#5e5046', '#6b3f3c', '#4c5d52')[k]; H = '#b9b6b0'; cp = ('#8b7350', '#575c63', '#6a5644')[k]
    base(m, 'old', face('old', '#a8a49c', '#9a5f4d', age=2)); m.b('head', -4.3, 25.8, -1.6, 4.3, 29.6, 4.35, hair(H, 101))
    def tweed(p): p.fill(cp); [p.r(x, y, 2, 1, lum(cp, -.1)) for y in range(1, p.h, 2) for x in range(y % 4, p.w, 4)]; p.r(0, 0, p.w, 1, lum(cp, .15))
    m.box('head', (0, 30.4, .2), (9.6, 2, 9.8), tweed); m.box('head', (0, 31.9, -.2), (9.8, 1.7, 10.4), tweed, top=(.72, .76)); m.box('head', (0, 29.7, -5.7), (7.6, .7, 2.6), solid(lum(cp, -.12)), r=(10, 0, 0))
    def check(p): cloth(sh, 1)(p); [p.r(x, 0, 1, p.h, '#8a7763') for x in range(2, p.w, 5)]; [p.r(0, y, p.w, 1, '#8a7763') for y in range(3, p.h, 5)]
    def fr(p, s):
        for y in (4, p.h // 2 + 1): p.r(1, y, p.w - 2, 7, lum(v, .08)); p.r(1, y, p.w - 2, 2, lum(v, .17)); p.r(1, y + 2, p.w - 2, 1, lum(v, -.3)); p.r(p.w // 2, y + 1, 1, 1, '#5b5238')
        p.r(p.w - 1 if s > 0 else 0, 0, 1, p.h, '#c8bd94')
    torso(m, v, check, .8, 12, .45, fr, lambda p: p.r(1, 6, p.w - 2, 1, lum(v, -.25)))
    for s in (1, -1): m.box('body', (1.9 * s, 23.8, -1.2), (2.4, 1.1, 2.9), solid('#57493f'), r=(0, 0, 16 * s))
    m.both('arm', 3.95, 15.6, -2.3, 8.3, 24, 2.3, check, top=(.94, .94)); m.both('arm', 4.1, 14.8, -2.15, 8.05, 16, 2.15, solid('#57493f')); legs(m, '#57504a', None, .4, 2.8, None, 3); sneaker(m, '#7a6247', '#4a3d30', '#c9b893', '#6d573f')
    um = '#2b2f37'; m.box('right_arm', (6.2, 6.4, -3.1), (1.7, 9.4, 1.7), lambda p: p.fill(um).r(0, 0, 1, p.h, lum(um, .16)).r(0, p.h // 3, p.w, 1, '#12141a'), top=(.7, .7)); m.b('right_arm', 6, .6, -3.3, 6.4, 2, -2.9, flat('#9aa0a6')); m.b('right_arm', 5.9, 11, -3.4, 6.5, 14.4, -2.8, solid('#7a5334')); m.b('right_arm', 5.9, 14.1, -3.4, 6.5, 14.7, -.6, solid('#7a5334')); return m


ALL = (handler, broker, mechanic, captain, informant, worker_m, worker_f, student, vendor, rider, resident)


UMBRELLA = (('navy', '#27365a', 255), ('green', '#2f6b52', 255), ('clear', '#d5e3e8', 120), ('grey', '#4a4f57', 255))


def umbrella(c, a):
    """편 우산. 원점이 손잡이를 쥔 손이고 살 여덟 개가 완만하게 처진다."""
    m = Mesh(f'umbrella_{[u[1] for u in UMBRELLA].index(c)}', 5); m.bone('all', (0, 0, 0))
    m.box('all', (0, 9, 0), (.7, 22, .7), solid('#8d959b')); m.box('all', (0, -1, 0), (1.2, 4, 1.2), solid('#2a2624')); m.box('all', (0, -3, .9), (1.2, .9, 2.4), solid('#2a2624')); m.box('all', (0, 21.4, 0), (.5, 2, .5), solid('#8d959b'))
    ring = [(0, 20.4), (6.4, 19.2), (11.4, 16.6), (14.2, 13.4)]; P = lambda r, y, i: (r * math.cos(i * math.pi / 4), y, r * math.sin(i * math.pi / 4))
    for i in range(8):
        for k in range(3):
            tone = (.1, .03, -.05)[k] + (.05 if i in (4, 5) else -.06 if i in (0, 1) else 0)
            def f(p, tone=tone, k=k, under=False): p.fill(lum(c, tone - (.16 if under else 0))); p.r(0, 0, 1, p.h, lum(c, tone - .14)); k == 2 and p.r(0, p.h - 1, p.w, 1, lum(c, tone + .12))
            (r0, y0), (r1, y1) = ring[k], ring[k + 1]; q = [P(r0, y0, i + 1), P(r1, y1, i + 1), P(r1, y1, i), P(r0, y0, i)]
            m.quad('all', q, f, size=(max(3, round(r1 * .77)), 6)); m.quad('all', [(v[0], v[1] - .4, v[2]) for v in (q[3], q[2], q[1], q[0])], lambda p, f=f: f(p, under=True), size=(max(3, round(r1 * .77)), 6))
    m.paint(paint, W=128)
    if a < 255:
        T = m.T; A = np.array(T); cloth = (np.abs(A[..., :3].astype(int) - np.array(rgb(c)[:3])).sum(2) < 190) & (A[..., 3] > 0) & (A[..., 2] > 150) & (A[..., 2] > A[..., 0] + 6); A[cloth, 3] = a; Image.fromarray(A).save(f'{ASSETS}/textures/mob/{m.name}.png')
    g = f'{ASSETS}/textures/mob/{m.name}_glow.png'; os.path.exists(g) and os.remove(g); m.export(); return m


def make(preview=None):
    for _, c, a in UMBRELLA: umbrella(c, a)
    Path(GUI, 'face').mkdir(parents=True, exist_ok=True)
    for i, f in enumerate(ALL):
        for v in range(3 if i > 4 else 1):
            m = f(v) if i > 4 else f(); m.paint(paint, W=256); m.export()
            if not m.G.getbbox(): os.remove(f'{ASSETS}/textures/mob/{m.name}_glow.png')
            # 메신저의 얼굴 사진: 가슴 위만 잘라 쓴다
            if v == 0 and (i < 5 or i == 8):
                t = Path(GUI, 'face', f'{i}.png'); m.preview(str(t), -18, 3, (520, 760), 23, clear=True); im = Image.open(t); b = im.getbbox(); cx = im.width // 2; im = im.crop((cx - 128, b[1] - 20, cx + 128, b[1] + 236)).resize((128, 128), Image.LANCZOS); k = Image.open(Path(GUI, 'hud', 'hex_full.png')).convert('RGBA').resize((128, 128)).getchannel('A'); im.putalpha(ImageChops.multiply(im.getchannel('A'), k)); im.save(t)
            if preview:
                for yaw, n in ((-22, 'f'), (158, 'b')): m.preview(f'{preview}/p{i}{v}{n}.png', yaw, 6, (330, 560), 14.5)


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
