"""플레이어 복장 네 벌. 바닐라 스킨을 쓰지 않고 머리, 몸통, 팔다리를 본마다 새로 만든다.

본의 축은 바닐라 사람 모델과 같다: 발밑이 0, 앞은 -z, 입은 사람의 오른쪽이 +x. 그림은 한 칸(1/16)에 두 점.
"""
from pathlib import Path

from mesh import *

SKIN, SKIN_D, SKIN_L = '#dba07c', '#b97c5c', '#e9b391'
CYAN = ('#12606e', '#2fb3c6', '#6fe6f0', '#d2fbfb')


class P:
    """한 면의 그림. g 로 그린 것은 스스로 빛난다."""
    def __init__(s, w, h):
        s.w, s.h = w, h; s.b, s.e = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); s.db, s.de = ImageDraw.Draw(s.b), ImageDraw.Draw(s.e)

    def r(s, x, y, w, h, c, glow=False):
        if w > 0 and h > 0:
            q = (x, y, x + w - 1, y + h - 1); s.db.rectangle(q, fill=rgb(c))
            if glow: s.de.rectangle(q, fill=rgb(c))
        return s

    def fill(s, c): return s.r(0, 0, s.w, s.h, c)

    def rim(s, c, up=.14, lo=-.2):
        """천의 가장자리: 위는 밝고 아래와 오른쪽은 어둡다."""
        s.r(0, 0, s.w, 1, lum(c, up)); s.r(0, s.h - 1, s.w, 1, lum(c, lo)); s.r(s.w - 1, 1, 1, s.h - 2, lum(c, lo * .6)); return s


def solid(c): return lambda p: p.fill(c).rim(c)
def flat(c): return lambda p: p.fill(c)


def cloth(c, folds=3, seam=None, hem=0, seed=0):
    """접힌 천. 주름은 계단식으로 꺾인 두 줄짜리 그늘과 그 위의 밝은 면으로 그린다."""
    def f(p):
        r = random.Random(seed * 31 + p.w * 7 + p.h); p.fill(c); hi, lo = lum(c, .07), lum(c, -.12)
        p.r(0, 0, max(1, p.w // 5), p.h, lum(c, .05)); p.r(p.w - max(1, p.w // 6), 0, p.w, p.h, lum(c, -.09))
        for i in range(folds if p.w > 4 and p.h > 5 else 0):
            y = int(p.h * (i + .7) / (folds + .4)) + r.randint(-1, 1); n = max(3, int(p.w * r.uniform(.4, .65))); x = r.choice((0, p.w - n)); up = -1 if x == 0 else 1; a = n // 2
            x0, x1 = (x, x + a) if x == 0 else (x + n - a, x); y1 = y + up if x == 0 else y - up
            p.r(x0, y, a, 2, lo); p.r(x1, y1, n - a, 1, lo)
        if seam is not None: x = int(p.w * seam); p.r(x, 0, 1, p.h, lum(c, -.22)); p.r(x + 1, 0, 1, p.h, hi)
        if hem: p.r(0, p.h - hem, p.w, hem, lum(c, -.12)); p.r(0, p.h - hem - 1, p.w, 1, lum(c, -.24))
        p.r(0, 0, p.w, 1, lum(c, .13)); p.r(0, p.h - 1, p.w, 1, lum(c, -.26))
    return f


def rib(c, line=None, step=2):
    """골이 진 니트 단. line: 가로 줄 색."""
    def f(p):
        p.fill(c)
        for x in range(0, p.w, step * 2): p.r(x, 0, step, p.h, lum(c, .1))
        p.r(0, p.h - 1, p.w, 1, lum(c, -.22))
        if line:
            for y in (1, p.h - 2) if p.h > 4 else (p.h // 2,): p.r(0, y, p.w, 1, line)
    return f


def hair(c, seed=0):
    """머리칼: 결 방향으로 이어지는 굵은 가닥 묶음."""
    def f(p):
        r = random.Random(seed * 17 + p.w * 5 + p.h); p.fill(c); x = 0
        while x < p.w:
            n = r.choice((2, 2, 3)); k = r.choice((-.18, 0, .0, .16)); p.r(x, 0, n, p.h, lum(c, k))
            if k > 0 and p.h > 5: p.r(x, 1, 1, p.h * 2 // 5, lum(c, .34))
            x += n
        p.r(0, p.h - 1, p.w, 1, lum(c, -.3))
    return f


class Doll(Mesh):
    def __init__(s, name):
        super().__init__(name)
        for n, o in (('head', (0, 24, 0)), ('body', (0, 24, 0)), ('right_arm', (5, 22, 0)), ('left_arm', (-5, 22, 0)), ('right_leg', (1.9, 12, 0)), ('left_leg', (-1.9, 12, 0))): s.bone(n, o)

    def quad(s, bone, p, mat, size=None, **o):
        p = [np.array(v, float) for v in p]
        w = (np.linalg.norm(p[3] - p[0]) + np.linalg.norm(p[2] - p[1])) / 2; h = (np.linalg.norm(p[1] - p[0]) + np.linalg.norm(p[2] - p[3])) / 2
        super().quad(bone, p, mat, (max(1, round(w * 2)), max(1, round(h * 2))), **o)

    def b(s, bone, x0, y0, z0, x1, y1, z1, mat, over=None, skip='', **k):
        s.box(bone, ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), (x1 - x0, y1 - y0, z1 - z0), mat, over={n: {'mat': m} for n, m in (over or {}).items()}, skip=skip, **k)

    def both(s, limb, x0, y0, z0, x1, y1, z1, mat, over=None, **k):
        """양쪽에 거울처럼. x 는 몸 바깥쪽이 큰 값인 오른쪽 기준. over 의 out/in 은 바깥과 안쪽 면."""
        o = dict(over or {}); a, c = o.pop('out', None), o.pop('in', None)
        for side, n in ((1, 'right_'), (-1, 'left_')):
            q = dict(o)
            if a: q['left' if side < 0 else 'right'] = a
            if c: q['right' if side < 0 else 'left'] = c
            s.b(n + limb, min(x0 * side, x1 * side), y0, z0, max(x0 * side, x1 * side), y1, z1, mat, q, **k)


def paint(mat, w, h, r, phase, **_):
    p = P(w, h); mat(p); return p.b, p.e


# ---------------------------------------------------------------- 몸

def face(brow, lid=0):
    def f(p):
        p.fill(SKIN); p.r(0, 0, 16, 5, SKIN_D); p.r(0, 5, 2, 9, SKIN_L); p.r(14, 5, 2, 11, lum(SKIN, -.1)); p.r(0, 15, 16, 1, SKIN_D); p.r(3, 14, 10, 1, lum(SKIN, -.08))
        for x in (2, 9):      # 눈: 흰자와 큰 눈동자, 위는 눈꺼풀 그늘
            p.r(x, 7, 5, 1, '#5a3526'); p.r(x, 8, 5, 3, '#f1ece6'); p.r(x + (2 if x == 2 else 0) + (1 if x == 9 else 0), 8, 2, 3, '#2b1a14'); p.r(x + (2 if x == 2 else 1), 8, 1, 1, '#7a5240')
            p.r(x, 11, 5, 1, lum(SKIN, -.1)); p.r(x - (x == 2), 5 + lid, 6, 1, brow)
        p.r(7, 10, 2, 2, lum(SKIN, -.09)); p.r(7, 11, 2, 1, SKIN_D); p.r(6, 13, 4, 1, '#9c5a48')
    return f


def side_head(p):
    p.fill(SKIN); p.r(0, p.h - 1, p.w, 1, SKIN_D); p.r(0, 0, p.w, 3, SKIN_D)


def body(m, brow):
    m.b('head', -4, 24, -4, 4, 32, 4, side_head, {'front': face(brow), 'bottom': flat(SKIN_D)})
    for s in (-1, 1): m.b('head', min(4 * s, 4.6 * s), 26.3, -.4, max(4 * s, 4.6 * s), 28.6, 1, solid(SKIN))      # 귀
    m.b('body', -2, 23, -1.6, 2, 24.6, 1.6, flat(SKIN_D), skip='bottom')
    def hand(p): p.fill(SKIN); p.r(0, p.h - 2, p.w, 2, SKIN_D); p.r(0, 0, p.w, 1, SKIN_D); [p.r(x, p.h - 3, 1, 3, SKIN_D) for x in range(2, p.w, 2) if p.w > 6]
    m.both('arm', 4.3, 12, -1.8, 7.7, 15.2, 1.8, hand)


def sneaker(m, top, sole, lace, toe, accent=None):
    def sideface(p): p.fill(top); p.r(0, p.h - 2, p.w, 2, toe); p.r(p.w // 3, 0, 2, p.h - 2, accent or lum(top, .2)); p.r(p.w // 3 + 3, 1, 2, p.h - 3, accent or lum(top, .2)); p.r(0, 0, p.w, 1, lum(top, .16))
    def tongue(p):
        p.fill(top); p.r(2, 0, p.w - 4, p.h, lum(top, -.2))
        for y in range(1, p.h, 2): p.r(2, y, p.w - 4, 1, lace)
    m.both('leg', .3, .9, -2.5, 4.25, 3.3, 2.5, sideface, {'front': tongue, 'top': flat(lum(top, -.3))})
    m.both('leg', .36, .9, -4.1, 4.15, 2.3, -2.5, sideface, {'front': solid(toe), 'top': tongue}, skip='back')
    m.both('leg', .2, 0, -4.3, 4.4, 1, 2.75, lambda p: p.fill(sole).r(0, p.h - 1, p.w, 1, lum(sole, -.28)))


def legs(m, c, cuff, bag=.3, y=3, pocket=None, folds=4, seam=True):
    a = bag
    m.both('leg', .22, y, -2 - a, 3.95 + a, 12.2, 2 + a, cloth(c, folds, seed=3), {'out': cloth(c, folds, .5 if seam else None, seed=5), 'back': cloth(c, folds, seed=8)}, skip='top')
    if cuff: m.both('leg', .14, y - .4, -2.25 - a, 4.2 + a, y + 1.1, 2.25 + a, cuff)
    if pocket:
        def bagface(p): cloth(pocket, 1)(p); p.r(0, 0, p.w, 3, lum(pocket, .07)); p.r(0, 3, p.w, 1, lum(pocket, -.28)); p.r(p.w // 2 - 1, 2, 2, 1, lum(pocket, .3))
        m.both('leg', 3.9 + a, 5.8, -1.5, 4.7 + a, 9, 1.6, bagface)


def sleeves(m, c, w=.45, lo=15, extra=None, cuff=None):
    def sh(p): cloth(c, 3, seed=11)(p); (extra or (lambda q: 0))(p)
    m.both('arm', 4 - w * .2, lo + .8, -2 - w, 8 + w, 24.1, 2 + w, cloth(c, 3, seed=9), {'out': sh, 'in': cloth(c, 2, seed=4)}, top=(.94, .94))
    m.both('arm', 4 + .1, lo - .2, -2.1, 8 + .1, lo + 1.1, 2.1, cuff or rib(lum(c, -.1)))


# ---------------------------------------------------------------- 네 벌

def windbreaker():
    m = Doll('outfit_0'); c, tee, pants = '#34373f', '#e6e5e0', '#303238'; H = '#25262c'
    body(m, '#1b1b20')
    # 흐트러진 검은 머리
    m.b('head', -4.5, 27.6, -3.7, 4.5, 32.5, 4.6, hair(H, 1)); m.b('head', -4.4, 24.9, 1.3, 4.4, 28, 4.7, hair(H, 2), top=(1, 1))
    for x, w, y, z, t in ((3.7, 1.7, 27.3, -4.1, 6), (2, 2, 28.9, -4.5, -6), (.2, 2, 28.1, -4.7, 8), (-1.7, 1.8, 29, -4.5, -7), (-3.7, 1.7, 27.6, -4.1, 5)): m.box('head', (x, (y + 32.3) / 2, z), (w, 32.3 - y, 1.3), hair(H, int(x * 3) + 9), r=(0, 0, t), top=(1.15, 1))
    for x, y, z, s, r in ((2.6, 32.7, -2, 2.6, (18, 10, -22)), (-.4, 33, -1.2, 3, (-14, 20, 8)), (-3, 32.5, .2, 2.6, (10, -16, 24)), (1.6, 32.8, 1.9, 2.8, (-18, 30, -12)), (-1.6, 32.7, 3, 2.6, (-24, 8, 10)), (4.4, 30.8, .6, 1.5, (0, 10, 24)), (-4.4, 30.6, 1, 1.5, (0, -10, -24)), (4.4, 28.4, 2.6, 1.3, (0, 0, 16)), (-4.4, 28.3, 2.4, 1.3, (0, 0, -16))): m.box('head', (x, y, z), (s, 1.5 if s > 2 else 3, s), hair(H, int(x * 5 + z * 3) + 40), r=r)
    # 흰 티셔츠 위에 열린 바람막이
    m.b('body', -4.1, 11.3, -2.1, 4.1, 23.8, 2.1, cloth(tee, 3, seed=2))
    def front(p): cloth(c, 3, seed=6)(p); p.r(p.w - 1, 0, 1, p.h, '#8b9199'); p.r(1, p.h * 3 // 5, 4, 1, lum(c, -.35))
    def front2(p): cloth(c, 3, seed=7)(p); p.r(0, 0, 1, p.h, '#8b9199'); p.r(p.w - 5, p.h * 3 // 5, 4, 1, lum(c, -.35))
    for s, f in ((1, front), (-1, front2)): m.b('body', *sorted((1.5 * s, 4.5 * s))[:1], 13.2, -2.75, sorted((1.5 * s, 4.5 * s))[1], 24.1, -1.9, cloth(c, 2), {'front': f})
    m.b('body', -4.5, 13.2, -1.9, 4.5, 24.2, 2.7, cloth(c, 3, seed=12), skip='front'); m.b('body', -4.65, 12.5, -1.6, 4.65, 13.9, 2.85, rib(lum(c, -.1)), skip='front')
    for s in (1, -1): m.b('body', min(1.7 * s, 4.65 * s), 12.5, -2.9, max(1.7 * s, 4.65 * s), 13.9, -1.6, rib(lum(c, -.1)))
    # 접힌 후드와 깃
    m.box('body', (0, 24.2, 3.1), (8.2, 3.3, 2.8), cloth(c, 1, .5), r=(-14, 0, 0), top=(.84, .8)); m.box('body', (0, 25.3, 2.4), (6.2, 1, 2.4), flat(lum(c, -.35)), r=(-14, 0, 0))
    for s in (1, -1): m.box('body', (3.1 * s, 24.1, -.3), (1.7, 2, 5.2), cloth(c, 1), r=(9, 0, 10 * s)); m.b('body', min(2.1 * s, 2.5 * s), 19.3, -3, max(2.1 * s, 2.5 * s), 22.4, -2.7, flat('#9aa1a8')); m.b('body', min(2 * s, 2.6 * s), 18.5, -3.1, max(2 * s, 2.6 * s), 19.4, -2.7, lambda p: p.r(0, 0, p.w, p.h, CYAN[2], True))
    def patch(p): p.r(p.w // 4, 5, p.w // 2, 6, lum(c, -.22)); p.r(p.w // 4, 5, p.w // 2, 1, lum(c, .2)); p.r(p.w // 4 + 1, 7, p.w // 2 - 2, 1, lum(c, .1))
    sleeves(m, c, .6, 15, patch)
    # 가슴을 가로지르는 가방
    st = '#4b4f57'
    for z in (-3.15, 2.95): m.box('body', (0, 19.2, z), (1.3, 13.2, .5), lambda p: p.fill(st).r(0, 0, 1, p.h, lum(st, .2)).r(p.w - 1, 0, 1, p.h, lum(st, -.25)), r=(0, 0, -39))
    def bag(p):
        b = '#464b54'; p.fill(b).rim(b); p.r(1, 2, p.w - 2, 1, lum(b, -.3)); p.r(2, p.h // 2, p.w - 6, 1, CYAN[1], True); p.r(3, p.h // 2, p.w - 9, 1, CYAN[3], True); p.r(p.w - 3, p.h - 3, 2, 2, CYAN[1], True)
    m.box('body', (-1.4, 17.6, -3.9), (6.6, 3.2, 1.7), solid('#3b4048'), r=(0, 0, 51), over={'front': {'mat': bag}}); m.box('body', (-.6, 18.4, 3.6), (4.6, 2, 1), solid('#3b4048'), r=(0, 0, -51 + 0))
    legs(m, pants, rib(lum(pants, -.12)), .55, 3, '#383b42'); sneaker(m, '#3d4653', '#e7e6e1', '#e7e6e1', '#cfd0cd', '#aab4bf')
    return m


def bomber():
    m = Doll('outfit_1'); c, rc = '#43464b', '#3a3d42'; line = '#a9adb1'; H = '#2b211d'
    body(m, '#241a17')
    m.b('head', -4.3, 25.6, -1, 4.3, 30, 4.4, hair(H, 1)); m.b('head', -4.25, 28.9, -4.35, 4.25, 30, -3.4, hair(H, 4))
    for x, y in ((3.3, 28.8), (1.1, 29.2), (-1.3, 28.9), (-3.4, 29)): m.box('head', (x, y, -4.4), (1.8, 1.4, .7), hair(H, int(x) + 6), r=(0, 0, 10))
    # 골진 비니
    n = '#3b4560'
    def knit(p):
        p.fill(n)
        for x in range(0, p.w, 4): p.r(x, 0, 2, p.h, lum(n, .13)); p.r(x + 3, 0, 1, p.h, lum(n, -.16))
        for y in range(3, p.h, 5): p.r(0, y, p.w, 1, lum(n, -.1))
    m.b('head', -4.9, 29.3, -4.9, 4.9, 31.8, 4.9, knit, {'bottom': flat(lum(n, -.4))}); m.box('head', (0, 33, 0), (9.2, 2.6, 9.2), knit, top=(.78, .78)); m.b('head', -3.3, 34.2, -3.3, 3.3, 34.8, 3.3, knit)
    # 줄무늬 단의 점퍼
    m.b('body', -4, 13, -2.05, 4, 23.8, 2.05, cloth('#24262a', 3, seed=2))
    def fr(s):
        def f(p):
            cloth(c, 3, seed=6 + s)(p); x = p.w - 2 if s > 0 else 0; p.r(x, 0, 2, p.h, lum(c, -.18))
            for y in range(3, p.h - 2, 5): p.r(x + (s < 0), y, 1, 2, '#c8ccd0')
            a = 1 if s > 0 else p.w - 5; p.r(a, p.h * 3 // 5, 4, 1, lum(c, -.4)); p.r(a, p.h * 3 // 5 + 1, 4, 1, lum(c, .2))
        return f
    for s in (1, -1): m.b('body', min(1 * s, 4.6 * s), 14, -2.85, max(1 * s, 4.6 * s), 24, -1.9, cloth(c, 2), {'front': fr(s)})
    m.b('body', -4.6, 14, -1.9, 4.6, 24.1, 2.8, cloth(c, 3, seed=14), skip='front')
    stripe = rib(rc, line)
    m.b('body', -4.75, 12.2, -1.7, 4.75, 14.2, 2.95, stripe, skip='front')
    for s in (1, -1): m.b('body', min(1.1 * s, 4.75 * s), 12.2, -3, max(1.1 * s, 4.75 * s), 14.2, -1.7, stripe); m.box('body', (2.6 * s, 24.1, -.4), (1.1, 1.8, 5), stripe, r=(8, 0, 8 * s))
    m.box('body', (0, 24.2, 2.4), (5.6, 1.9, 1), stripe, r=(-8, 0, 0))
    def badge(p): p.fill(CYAN[0]); p.r(0, 0, p.w, p.h, CYAN[1], True); p.r(1, 1, p.w - 2, p.h - 2, CYAN[2], True); p.r(1, 2, 1, p.h - 4, CYAN[3], True); p.r(p.w - 2, 1, 1, 2, CYAN[3], True)
    m.b('body', -3.9, 19.6, -3.1, -2, 21.6, -2.8, badge, {'left': flat(CYAN[0]), 'right': flat(CYAN[0]), 'top': flat(CYAN[0]), 'bottom': flat(CYAN[0])})
    sleeves(m, c, .7, 15, None, stripe)
    m.b('right_arm', 8.55, 19.8, -1.1, 8.95, 22, 1.1, badge)
    # 허리에 비스듬히 찬 주머니
    jean = '#2f4256'; st = '#4a4038'
    for z in (-2.75, 2.6): m.box('body', (0, 12, z), (9.2, .8, .45), solid(st), r=(0, 0, -9 if z < 0 else 0))
    def pouch(p): b = '#54483e'; p.fill(b).rim(b); p.r(0, p.h // 3, p.w, 1, lum(b, -.3)); p.r(p.w // 2 - 1, p.h // 2, 3, 3, CYAN[1], True); p.r(p.w // 2, p.h // 2 + 1, 1, 1, CYAN[3], True)
    m.box('body', (3.9, 10.6, -2.9), (3.1, 3.3, 1.7), solid('#4a3f36'), r=(0, 0, -9), over={'front': {'mat': pouch}})
    legs(m, jean, solid('#7f97ab'), .15, 3); sneaker(m, '#3c3a38', '#ddd8cb', '#ddd8cb', '#ddd8cb', '#a79f90')
    return m


def hoodie():
    m = Doll('outfit_2'); c, v, jean = '#ddd3bd', '#333d55', '#4f6a86'; H = '#3c2b22'
    body(m, '#33241d')
    # 가운데 가르마
    m.b('head', -4.5, 27.4, -3.6, 4.5, 32.6, 4.6, hair(H, 2)); m.b('head', -4.3, 25, 1.4, 4.3, 27.6, 4.5, hair(H, 5))
    m.b('head', -4.2, 31.2, -4.4, 4.2, 32.7, -3.4, hair(H, 19))
    for s in (1, -1):
        m.box('head', (1.6 * s, 31.1, -4.5), (3.2, 2.2, 1.3), hair(H, 7 + s), r=(0, 0, 24 * s)); m.box('head', (3.5 * s, 29.3, -4.2), (1.9, 4.4, 1.4), hair(H, 9 + s), r=(0, 0, 11 * s), top=(1.25, 1)); m.box('head', (4.5 * s, 29, -2.5), (.9, 4.2, 2.6), hair(H, 12), r=(0, 0, 4 * s)); m.box('head', (2.2 * s, 32.7, -1), (4.5, 1.2, 6.4), hair(H, 15 + s), r=(0, 0, -7 * s))
    # 후드티: 지퍼와 남색 조끼판
    def zipf(p): cloth(c, 3, seed=3)(p); x = p.w // 2 - 1; p.r(x, 0, 2, p.h, lum(c, -.2)); p.r(x, 0, 1, p.h, '#8d8a80'); p.r(x - 1, 2, 3, 2, '#6f6c64')
    m.b('body', -4.4, 12.9, -2.5, 4.4, 24, 2.5, cloth(c, 3, seed=5), {'front': zipf}); m.b('body', -4.6, 11.8, -2.7, 4.6, 13.2, 2.7, rib(lum(c, -.05), '#333d55'))
    def vest(p):
        cloth(v, 1, seed=4)(p); h = p.h
        for y, k in ((h // 6, h // 3), (h * 5 // 9, h * 2 // 5)): p.r(1, y, p.w - 2, k, lum(v, .1)); p.r(1, y, p.w - 2, 3, lum(v, .2)); p.r(1, y + 3, p.w - 2, 1, lum(v, -.35)); p.r(p.w // 2 - 1, y + 2, 2, 1, '#9aa4b4'); p.r(1, y + k - 1, p.w - 2, 1, lum(v, -.3))
    for s in (1, -1): m.b('body', min(1.5 * s, 4.65 * s), 13.3, -3.1, max(1.5 * s, 4.65 * s), 21.4, 2.75, cloth(v, 2), {'front': vest})
    # 목 둘레와 등 뒤로 넘긴 후드
    m.box('body', (0, 24.5, 3.1), (8.4, 3.8, 3), cloth(c, 1, .5), r=(-16, 0, 0), top=(.84, .8)); m.box('body', (0, 25.9, 2.3), (6, 1, 2.4), flat(lum(c, -.3)), r=(-16, 0, 0))
    for s in (1, -1): m.box('body', (2.9 * s, 23.9, -.6), (1.9, 2.1, 5.2), cloth(c, 1), r=(10, 0, 14 * s)); m.b('body', min(.9 * s, 1.3 * s), 19.8, -3, max(.9 * s, 1.3 * s), 22.7, -2.5, flat('#f0ead9')); m.b('body', min(.8 * s, 1.4 * s), 19.2, -3.05, max(.8 * s, 1.4 * s), 20, -2.45, flat('#8d8a80'))
    def stripe(p): x = p.w // 2 - 2; p.r(0, 0, p.w, 7, v); p.r(0, 7, p.w, 1, lum(v, -.3)); p.r(x, 9, 4, p.h - 9, v); p.r(x + 4, 9, 1, p.h - 9, '#8fa0b8'); p.r(x - 1, 9, 1, p.h - 9, '#8fa0b8')
    sleeves(m, c, .6, 15, stripe, rib(lum(c, -.06), '#333d55'))
    # 배낭과 어깨끈
    pk = '#4b4e4c'; ol = '#66603f'
    for s in (1, -1): m.b('body', min(2.3 * s, 3.7 * s), 17, -3.4, max(2.3 * s, 3.7 * s), 24.5, -2.9, lambda p: p.fill(ol).r(0, 0, 1, p.h, lum(ol, .2)).r(0, p.h // 2, p.w, 2, '#8d8a80')); m.b('body', min(2.3 * s, 3.7 * s), 24.2, -3.3, max(2.3 * s, 3.7 * s), 24.8, 3.2, flat(ol))
    def pack(p): p.fill(pk).rim(pk); w = p.w; p.r(0, 5, w, 1, lum(pk, -.35)); p.r(0, 4, w, 1, lum(pk, .18)); p.r(w // 2 - 3, 7, 6, 3, '#9c7a45'); p.r(w // 2 - 3, 7, 6, 1, '#bb9658'); p.r(1, 1, 2, p.h - 2, lum(pk, .1)); p.r(w - 3, 1, 2, p.h - 2, lum(pk, -.12))
    def pocket(p): b = '#555956'; p.fill(b).rim(b); p.r(0, 2, p.w, 1, lum(b, -.35)); [p.r(x, 2, 1, 4, '#b08a4c') for x in (3, p.w - 4)]
    m.b('body', -3.6, 13.2, 2.7, 3.6, 22.4, 6.1, solid(pk), {'back': pack}); m.b('body', -3.1, 22.3, 2.9, 3.1, 23.3, 5.6, solid(lum(pk, .06))); m.b('body', -2.8, 13.7, 6.1, 2.8, 17.5, 7.3, solid('#4d514e'), {'back': pocket})
    for s in (1, -1): m.b('body', min(3.6 * s, 4.5 * s), 13.8, 3.3, max(3.6 * s, 4.5 * s), 16.8, 5.6, solid('#454947'))
    m.b('body', 2.6, 16.4, 7.2, 3, 18.2, 7.5, flat('#b08a4c')); m.crystal('body', (2.8, 16.6, 7.6), (0, -1, .06), 2.9, 1, mat=flat(CYAN[1]), bright=True)
    for f in m.faces[-10:]: k = (CYAN[1], CYAN[2], CYAN[3])[round(f['o']['facet'] * 2)]; f['mat'] = lambda p, k=k: p.r(0, 0, p.w, p.h, k, True)
    legs(m, jean, solid('#9db2c4'), .5, 3, '#587491'); sneaker(m, '#dfddd6', '#f2f1ec', '#a9a79f', '#eceae4', '#b9b6ac')
    return m


def bluson():
    m = Doll('outfit_3'); c, t, pants = '#2c2c30', '#33343a', '#2a2b31'; H = '#33251e'; ag = '#b9bec3'
    body(m, '#2c201a')
    # 뒤로 넘긴 머리: 결이 앞에서 뒤로 흐른다
    m.b('head', -4.4, 27.2, -3.2, 4.4, 32.3, 4.5, hair(H, 3)); m.b('head', -4.2, 25, 2, 4.2, 27.4, 4.4, hair(H, 6))
    for x, w, y, k in ((3.4, 2.1, 31, 5), (1.2, 2.5, 31.9, 9), (-1.3, 2.5, 32.1, 11), (-3.5, 2, 31.3, 6)): m.box('head', (x, y, -3.6), (w, 2.5, 2.4), hair(H, int(x * 2) + 21), r=(-k * 2, 0, 0), top=(.95, .7)); m.box('head', (x, y + .9, .6), (w, 1.3, 7.2), hair(H, int(x * 2) + 31), r=(5, 0, 0))
    m.box('head', (1.9, 29.6, -4.3), (1, 2, .7), hair(H, 40), r=(0, 0, 16))
    for s in (1, -1): m.box('head', (4.45 * s, 28.4, -2.4), (.7, 3.2, 1.8), hair(H, 41))
    # 목까지 오는 니트
    m.b('body', -4, 12, -2.05, 4, 23.6, 2.05, rib(t, step=1)); m.b('body', -2.5, 23.2, -2.1, 2.5, 25, 2.1, rib(lum(t, .05), step=1))
    def leather(seed, s=0):
        def f(p):
            cloth(c, 3, seed=seed)(p); p.r(1, 1, p.w // 3, 2, lum(c, .26)); p.r(p.w // 2, p.h // 2, p.w // 4, 1, lum(c, .22))
            if s:
                for i in range(4): x = 1 + i // 2 if s > 0 else p.w - 2 - i // 2; p.r(x, p.h * 3 // 5 + i * 2, 1, 2, ag)      # 비스듬한 주머니 지퍼
                p.r(p.w - 1 if s > 0 else 0, 0, 1, p.h, '#83898f')
        return f
    for s in (1, -1): m.b('body', min(1.6 * s, 4.5 * s), 12.9, -2.8, max(1.6 * s, 4.5 * s), 24, -1.9, leather(3), {'front': leather(4, s)})
    def back(p): leather(9)(p); p.r(0, 6, p.w, 1, lum(c, -.35)); p.r(0, 7, p.w, 1, lum(c, .16)); p.r(p.w // 2, 7, 1, p.h, lum(c, -.3))
    m.b('body', -4.5, 12.9, -1.9, 4.5, 24.1, 2.7, leather(6), {'back': back}, skip='front')
    # 접힌 깃
    for s in (1, -1):
        m.box('body', (2.35 * s, 20.6, -3.1), (2.5, 5.4, .55), solid('#37373c'), r=(0, 0, -15 * s), top=(1.2, 1)); m.box('body', (3.2 * s, 23.1, -2.95), (2.3, 1.9, .9), solid('#3d3d43'), r=(0, 0, -20 * s)); m.box('body', (2.9 * s, 24.3, 0), (1.1, 2, 5), solid('#35353a'), r=(0, 0, 10 * s)); m.b('body', min(2.6 * s, 2.9 * s), 19.6, -3.5, max(2.6 * s, 2.9 * s), 20, -3.3, flat(ag))
    m.box('body', (0, 24.4, 2.4), (5.8, 2, .9), solid('#35353a'), r=(-8, 0, 0))
    def cuff(p): p.fill(lum(c, -.1)); p.r(0, 0, p.w, 1, lum(c, .25)); [p.r(2, y, 1, 1, ag) for y in range(0, p.h)]
    def strap(p): p.r(1, 1, p.w - 2, 2, lum(c, .2)); p.r(p.w // 2, 1, 1, 2, ag)
    sleeves(m, c, .45, 14.9, strap, cuff)
    # 벨트와 사슬
    m.b('body', -4.3, 11.5, -2.45, 4.3, 13, 2.45, solid('#1d1b1c')); m.b('body', -1.1, 11.3, -2.8, 1.1, 13.2, -2.4, lambda p: p.fill(ag).r(1, 1, p.w - 2, p.h - 2, '#4a4d52').r(1, p.h // 2, p.w - 2, 1, ag)); m.b('body', -2.7, 11, -2.9, -2, 13.3, -2.4, solid('#b08a3c'))
    for i in range(6): a = i / 5; m.box('body', (-3 - 1.5 * a, 11.2 - 2.6 * math.sin(a * math.pi), -2.7 + 2.6 * a), (.75, .45, .45) if i % 2 else (.45, .8, .45), flat(ag if i % 2 else '#8e949a'), r=(0, 50 * a, 0))
    legs(m, pants, None, .25, 4.6, None, 4); m.both('leg', .14, 4.2, -2.55, 4.4, 5.3, 2.6, cloth(pants, 0))
    # 끈을 맨 부츠
    k = '#26211f'
    def lace(p):
        p.fill(k); p.r(2, 0, p.w - 4, p.h, lum(k, -.25))
        for y in range(1, p.h, 2): p.r(2, y, p.w - 4, 1, '#6c645c')
    m.both('leg', .3, 1, -2.35, 4.25, 4.6, 2.4, solid(k), {'front': lace, 'out': lambda p: p.fill(k).rim(k).r(0, p.h // 2, p.w, 1, lum(k, .2))}); m.both('leg', .34, .9, -4.1, 4.2, 2.8, -2.3, solid(lum(k, .06)), skip='back'); m.both('leg', .18, 0, -4.35, 4.5, 1.1, 2.7, lambda p: p.fill('#171413').r(0, 0, p.w, 1, '#3c3532'))
    # 손목 장치
    def band(p): p.fill('#20262b'); p.r(0, 1, p.w, 1, CYAN[0], True); p.r(p.w // 2 - 1, 0, 3, p.h, CYAN[1], True); p.r(p.w // 2, 0, 1, p.h, CYAN[2], True)
    m.b('right_arm', 3.8, 14, -2.3, 8.3, 15, 2.3, band)
    return m


GUI = str(Path(__file__).resolve().parents[2] / 'src/main/resources/assets/rift/textures/gui')


def make(preview=None):
    Path(GUI, 'wear').mkdir(parents=True, exist_ok=True)
    for i, f in enumerate((windbreaker, bomber, hoodie, bluson)):
        m = f(); m.paint(paint, W=256); m.export()
        m.preview(f'{GUI}/wear/{i}.png', -24, 4, (300, 440), 12.6, clear=True)      # 고르는 화면의 작은 그림
        if preview:
            for yaw, n in ((-22, 'f'), (158, 'b')): m.preview(f'{preview}/o{i}{n}.png', yaw, 6, (420, 640), 17)


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
