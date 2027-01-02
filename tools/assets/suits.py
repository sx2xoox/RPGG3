"""조끼 등급에 따라 입는 전투복 네 벌: 정찰, 선봉, 이지스, 균열 군주. 본과 좌표는 outfits.py 와 같다."""
from outfits import *
from outfits import body as figure
import outfits

GL = ('#155f70', '#2fb3c6', '#6fe6f0', '#d8fdfd')
FIRE = ('#b3471a', '#f08a2c', '#ffc868')
HAIR = '#4a3020'


def plate(c, line=None, vent=False, up=.24):
    """모서리를 깎은 쇠판. 위와 왼쪽이 밝고, 안쪽에 이음매 한 줄."""
    def f(p):
        w, h = p.w, p.h; p.fill(c); p.r(0, h * 2 // 3, w, h, lum(c, -.1)); p.r(0, 0, w, 1, lum(c, up)); p.r(0, 1, 1, h - 1, lum(c, .12)); p.r(w - 1, 1, 1, h - 1, lum(c, -.24)); p.r(0, h - 1, w, 1, lum(c, -.34))
        if w > 6 and h > 6: p.r(2, h // 2, w - 4, 1, lum(c, -.28)); p.r(2, h // 2 + 1, w - 4, 1, lum(c, .1))
        if line: p.r(0, h - 2, w, 1, line)
        if vent and h > 5: [p.r(2, y, w - 4, 1, lum(c, -.45)) for y in range(2, h - 2, 2)]
    return f


def lit(c=1, glow=GL):
    """빛나는 면. 가운데가 밝다."""
    def f(p): p.r(0, 0, p.w, p.h, glow[min(c, len(glow) - 1)], True); p.r(1, 1, p.w - 2, p.h - 2, glow[min(c + 1, len(glow) - 1)], True); p.r(p.w // 3, p.h // 4, max(1, p.w // 4), p.h // 2, glow[-1], True)
    return f


def trim(c, gold, edge='all'):
    """금테를 두른 검은 판."""
    def f(p):
        plate(c)(p); w, h = p.w, p.h; g, d = lum(gold, .18), lum(gold, -.28)
        if edge in ('all', 'v'): p.r(0, 0, 1, h, gold); p.r(w - 1, 0, 1, h, d)
        if edge in ('all', 'h'): p.r(0, 0, w, 1, g); p.r(0, h - 1, w, 1, d)
        if w > 7 and h > 7: p.r(2, 2, w - 4, 1, lum(c, .16))
    return f


def straps(c):
    def f(p): p.fill(c); p.r(0, 0, 1, p.h, lum(c, .2)); p.r(p.w - 1, 0, 1, p.h, lum(c, -.25)); [p.r(0, y, p.w, 1, lum(c, -.2)) for y in range(3, p.h, 5)]
    return f


def pouch(c, clip='#8b8f8a'):
    def f(p): p.fill(c).rim(c, .2, -.32); p.r(0, p.h // 3, p.w, 1, lum(c, -.34)); p.r(1, p.h // 3 + 1, p.w - 2, 1, lum(c, .1)); p.r(p.w // 2 - 1, p.h // 3 - 1, 2, 3, clip)
    return f


def crop(m, seed=0):
    """시안의 짧은 갈색 머리. 앞머리가 한쪽으로 넘어간다."""
    H = HAIR; m.b('head', -4.45, 27.4, -3.5, 4.45, 32.6, 4.55, hair(H, 2)); m.b('head', -4.3, 25, 1.2, 4.3, 27.6, 4.45, hair(H, 5))
    for x, w, y, t in ((3.5, 2, 28.6, 6), (1.7, 2.2, 29.8, -7), (-.3, 2.3, 30, -10), (-2.2, 2.1, 29.1, -12), (-3.7, 1.7, 27.8, -5)): m.box('head', (x, (y + 32.5) / 2, -4.1), (w, 32.5 - y, 1.2), hair(H, int(x * 3) + 9), r=(0, 0, t), top=(1.12, 1))
    for s in (1, -1): m.box('head', (4.4 * s, 28.4, -2.5), (.7, 3.4, 1.8), hair(H, 30 + s))


def headset(m, c, glow=None, band=True):
    """귀덮개와 입가로 뻗은 마이크."""
    for s in (1, -1):
        m.b('head', min(4.3 * s, 6 * s), 26.4, -1.7, max(4.3 * s, 6 * s), 30, 1.7, plate(c), {('right' if s > 0 else 'left'): (lambda p: (plate(c)(p), p.r(2, 2, p.w - 4, p.h - 4, lum(c, -.3)), p.r(3, 3, p.w - 6, p.h - 6, glow or lum(c, .22), bool(glow))))})
        m.b('head', min(4.5 * s, 5.2 * s), 30, -.6, max(4.5 * s, 5.2 * s), 33, .6, plate(c))
    m.b('head', -5.2, 32.7, -.7, 5.2, 33.5, .7, plate(c))
    if band: m.b('head', -4.75, 27.2, -.2, 4.75, 28.7, 4.95, plate(lum(c, .12)))
    m.box('head', (4.9, 25.9, -3), (.5, .5, 4), solid(lum(c, -.2)), r=(12, 14, 0)); m.box('head', (3.3, 25.2, -4.7), (1.6, .7, .6), solid('#1b1d20'), r=(0, 0, 0))


def glove(m, c, tip=True, knuckle=None):
    """손등을 덮는 장갑. tip: 손끝이 드러난다."""
    m.both('arm', 4.1, 13.1 if tip else 11.85, -2.05, 7.95, 15.6, 2.05, solid(c), {'front': solid(c)})
    if knuckle: m.both('arm', 7.8, 12.8, -1.5, 8.4, 14.2, 1.5, plate(knuckle))


def holster(m, c, side='right_leg', x=4.3):
    """허벅지에 찬 권총집."""
    m.b(side, x - .1, 5.6, -1.5, x + 1.1, 10.6, 1.4, pouch(c)); m.b(side, x + .2, 9.8, -1.1, x + 1, 11.9, .2, solid('#1f2124')); m.b(side, -.0, 8.5, -2.62, x + .1, 9.3, 2.62, straps(c)); m.b(side, -.0, 6.4, -2.62, x + .1, 7.1, 2.62, straps(c))


def boots(m, c, sole='#232326', high=5.2, toe=None):
    def lace(p):
        plate(c)(p); [p.r(2, y, p.w - 4, 1, lum(c, -.4)) for y in range(1, p.h - 1, 3)]
    m.both('leg', .2, .9, -2.5, 4.4, high, 2.6, solid(c), {'front': lace}); m.both('leg', .24, .9, -4.2, 4.36, 2.8, -2.4, solid(lum(c, .05)), {'front': plate(toe or c), 'top': plate(toe or c)}, skip='back'); m.both('leg', .1, 0, -4.4, 4.5, 1, 2.8, solid(sole))


# ---------------------------------------------------------------- 네 벌

def scout():
    m = Doll('suit_0'); shirt, vest, pants, dark = '#7f8b93', '#5c5547', '#5b6874', '#3a3a38'
    figure(m, '#2c1d14'); crop(m); headset(m, '#4b4f52')
    m.b('body', -4.3, 12, -2.3, 4.3, 24, 2.3, cloth(shirt, 3, seed=2))
    for s in (1, -1): m.box('body', (2 * s, 23.6, -2.1), (2.6, 2, 1.2), solid(lum(shirt, .1)), r=(-10, 0, -28 * s)); m.box('body', (2.9 * s, 24.1, .2), (1, 1.8, 4.4), solid(shirt), r=(0, 0, 8 * s))
    # 방탄 조끼와 탄창 주머니 셋
    def front(p): cloth(vest, 1, seed=3)(p); [p.r(1, y, p.w - 2, 1, lum(vest, -.3)) for y in range(3, p.h, 3)]; [p.r(x, 4, 1, p.h - 6, lum(vest, -.2)) for x in range(4, p.w, 5)]
    m.b('body', -3.9, 13.4, -3.3, 3.9, 21.6, -2.2, cloth(vest, 2), {'front': front}); m.b('body', -4.6, 13.2, -2.5, 4.6, 19, 2.8, cloth(lum(vest, -.1), 2), skip='front'); m.b('body', -3.7, 14, 2.3, 3.7, 23, 3.4, cloth(vest, 2), {'back': front})
    for s in (1, -1): m.b('body', min(1.9 * s, 3.6 * s), 21, -3.1, max(1.9 * s, 3.6 * s), 24.5, -2.2, straps(vest)); m.b('body', min(1.9 * s, 3.6 * s), 24, -3, max(1.9 * s, 3.6 * s), 24.7, 3.2, straps(vest))
    for x in (-2.6, 0, 2.6): m.b('body', x - 1.15, 13.6, -4.6, x + 1.15, 17.2, -3.2, pouch('#665e4e'))
    m.b('body', -4.1, 19, -4, -2.3, 22.3, -3.1, solid('#26282b'), {'front': lambda p: p.fill('#26282b').rim('#26282b').r(1, 1, p.w - 2, 2, GL[1], True).r(1, 4, p.w - 2, 1, '#55595c')}); m.b('body', -3.9, 22.2, -3.7, -3.5, 25, -3.4, flat('#1b1c1e'))
    # 허리띠와 뒤 주머니
    m.b('body', -4.7, 11.6, -2.8, 4.7, 13.2, 2.9, straps(dark)); m.b('body', -1, 11.5, -3.2, 1, 13.3, -2.7, plate('#8d9296')); m.b('body', -3, 11.2, 2.8, 3, 14.2, 4.6, pouch('#5a5346')); m.b('body', 3.1, 11.1, -3.6, 4.9, 13.4, -2.3, pouch('#4d483e'))
    def patch(p): p.r(1, 5, p.w - 2, 6, lum(shirt, -.14)); p.r(1, 5, p.w - 2, 2, lum(shirt, .12)); p.r(1, 11, p.w - 2, 1, lum(shirt, -.3))
    sleeves(m, shirt, .6, 15, patch, rib(lum(shirt, -.08))); m.both('arm', 7.9, 15.6, -2.3, 8.9, 18.4, 2.1, plate('#54585b')); glove(m, '#39393a')
    legs(m, pants, None, .45, 4.2, '#525f6a'); holster(m, '#4d483e')
    def knee(p): c = '#6b6f70'; plate(c)(p); p.r(2, 2, p.w - 4, p.h // 2 - 1, lum(c, .1)); [p.r(x, 1, 1, 1, lum(c, -.5)) for x in (1, p.w - 2)]
    m.both('leg', .6, 5.6, -3.5, 3.9, 8.4, -2.3, plate('#6b6f70'), {'front': knee}); m.both('leg', .05, 6.3, -2.6, 4.5, 7.2, 2.6, straps(dark)); boots(m, '#56514a')
    return m


def vanguard():
    m = Doll('suit_1'); st, dk, pk, teal = '#8f979c', '#34383d', '#55524a', '#2f8f95'
    figure(m, '#2c1d14'); crop(m); headset(m, '#565c61', GL[1])
    # 눈을 덮는 투명 고글
    def visor(p): p.fill('#3a7f8d'); p.r(0, p.h // 2, p.w, p.h, '#2c6674'); p.r(0, 0, p.w, 1, GL[2], True); p.r(0, p.h - 1, p.w, 1, '#24525c'); p.r(1, 2, p.w // 3, 1, GL[3], True); p.r(p.w // 3 + 2, 3, 3, 1, GL[2], True)
    m.b('head', -4.6, 26.7, -5.1, 4.6, 29, -4.2, visor); m.b('head', -4.75, 28.9, -5.15, 4.75, 29.4, -3.4, plate('#5a6064'))
    for s in (1, -1): m.b('head', min(4.2 * s, 4.9 * s), 27.1, -4.7, max(4.2 * s, 4.9 * s), 28.7, -1.6, plate('#4a4f54'))
    m.b('body', -4.3, 12, -2.3, 4.3, 24, 2.3, cloth(dk, 3, seed=2)); m.b('body', -2.5, 23.4, -2.4, 2.5, 25, 2.4, rib(lum(dk, .05), step=1))
    # 가슴판 두 장과 청록 줄
    for s in (1, -1):
        m.hexa('body', [(x * s, y, z) for x, y, z in ((.25, 17.4, -3.3), (4.1, 18, -2.7), (4.1, 18, -2), (.25, 17.4, -2), (.25, 23.4, -3.5), (4.3, 23, -2.8), (4.3, 23, -2), (.25, 23.4, -2))][::1] if s > 0 else [(-4.1, 18, -2.7), (-.25, 17.4, -3.3), (-.25, 17.4, -2), (-4.1, 18, -2), (-4.3, 23, -2.8), (-.25, 23.4, -3.5), (-.25, 23.4, -2), (-4.3, 23, -2)], plate(st))
        m.box('body', (3 * s, 23.9, -.3), (1.5, .9, 5.6), plate(teal)); m.box('body', (2.9 * s, 21.8, -3.3), (1, 3.6, .5), plate(teal), r=(0, 0, 14 * s))
    m.b('body', -.35, 18, -3.75, .35, 23, -3.1, lit(0))
    for i, (w, y) in enumerate(((3, 15.9), (2.6, 14.2))): m.box('body', (0, y + .6, -2.75), (w * 2, 1.6, 1.2), plate(lum(st, -.1 * i)), top=(1.12, 1))
    for s in (1, -1): m.b('body', min(3 * s, 4.7 * s), 13.4, -2.5, max(3 * s, 4.7 * s), 17.4, 2.5, plate('#4f565c'))
    m.b('body', -4.75, 11.5, -2.9, 4.75, 13.1, 2.9, straps('#3b3a37')); m.b('body', -1.1, 11.3, -3.3, 1.1, 13.2, -2.8, plate(st)); m.box('body', (0, 10.5, -2.7), (3.6, 2.2, 1), plate(st), top=(1.3, 1)); [m.b('body', x, 11, -3.8, x + 1.7, 13.3, -2.8, pouch(pk)) for x in (-4.6, -2.9, 1.4, 3.1)]
    # 무전기 달린 배낭
    def pack(p): pouch(pk)(p); p.r(1, 1, 2, p.h - 2, teal); p.r(p.w - 3, 1, 2, p.h - 2, teal); p.r(p.w // 2 - 2, 2, 4, 2, GL[1], True)
    m.b('body', -3.7, 15.6, 2.3, 3.7, 23.4, 5, solid(pk), {'back': pack}); m.b('body', -3.3, 15.2, 5, -.3, 19, 6.3, pouch('#5f5b51')); m.b('body', .3, 15.2, 5, 3.3, 19, 6.3, pouch('#5f5b51')); m.b('body', -2.2, 23.3, 2.8, 2.2, 24.4, 4.4, plate(teal)); m.b('body', 3.6, 17.4, 2.8, 5, 22, 4.6, plate('#3d4247')); m.b('body', 4.1, 22, 3.4, 4.5, 29.4, 3.8, flat('#1f2224')); m.b('body', 3.9, 23.6, 3.2, 4.7, 24.6, 4, solid('#4a4f54'))
    sleeves(m, dk, .3, 15, None, rib(dk))
    # 어깨와 팔뚝 장갑
    m.both('arm', 4.6, 20.4, -2.9, 9.2, 24.8, 2.9, plate(st), top=(.78, .84)); m.both('arm', 5, 19.6, -2.7, 9.1, 20.5, 2.7, plate(teal)); m.both('arm', 7.4, 14.9, -2.5, 9, 18.6, 2.5, plate(st), {'out': lambda p: (plate(st)(p), p.r(p.w // 2 - 1, 1, 3, p.h - 2, GL[1], True), p.r(p.w // 2, 2, 1, p.h - 4, GL[3], True))}); glove(m, '#2d2f33')
    legs(m, '#414850', None, .25, 4.2); holster(m, pk)
    m.both('leg', .5, 8.6, -3.05, 3.9, 11.4, -2, plate(st)); m.both('leg', .45, 5.9, -3.6, 4, 8.3, -2.2, plate(lum(st, .06))); m.both('leg', .5, 2.8, -3.2, 4, 5.8, -2, plate(st, teal)); m.both('leg', 3.9, 5.9, -1.2, 4.9, 8, 1.2, plate(teal)); m.both('leg', .1, 7.9, -2.55, 4.5, 8.6, 2.55, straps(teal)); boots(m, '#70777c', '#26282b', 4, st)
    return m


def aegis():
    m = Doll('suit_2'); st, dk, br = '#9aa0a4', '#3b3f45', '#b07a42'; s2 = lum(st, -.14)
    figure(m, '#2c1d14')
    # 얼굴 가운데만 트인 투구
    m.b('head', -4.9, 29.4, -4.9, 4.9, 32.2, 5, plate(st)); m.box('head', (0, 33.1, .1), (9, 2, 9.2), plate(st), top=(.72, .74)); m.b('head', -4.9, 24.4, 1, 4.9, 29.5, 5, plate(s2, vent=False)); m.b('head', -1.4, 32.2, -5, 1.4, 34.6, 4.6, plate(lum(st, .08)), top=(.7, .9)); m.b('head', -1, 29.6, -5.5, 1, 31.4, -4.8, plate(br)); m.box('head', (0, 29.3, -4.9), (8.8, 1.1, 1.4), plate(s2), r=(-8, 0, 0))
    for s in (1, -1):
        m.b('head', min(4 * s, 5 * s), 24, -4.8, max(4 * s, 5 * s), 29.6, 1.2, plate(st)); m.b('head', min(2.2 * s, 4.4 * s), 23.7, -5.3, max(2.2 * s, 4.4 * s), 26, -4.1, plate(s2)); m.b('head', min(4.9 * s, 5.9 * s), 26.4, -1.5, max(4.9 * s, 5.9 * s), 29.4, 1.5, plate(lum(st, .1))); m.b('head', min(5.8 * s, 6.1 * s), 27.2, -.7, max(5.8 * s, 6.1 * s), 28.6, .7, plate(br))
    m.box('head', (0, 24.3, -5), (5, 2, 1.6), plate(dk, vent=True), top=(.9, .8)); m.b('head', -3.6, 26, 4.8, 3.6, 28.4, 5.7, plate(lum(st, .05)))
    # 몸통: 푸른 심장과 회로
    m.b('body', -4.5, 12, -2.4, 4.5, 24, 2.4, solid(dk)); m.b('body', -3, 23.4, -2.8, 3, 25.2, 2.9, plate(s2))
    def chest(p):
        plate(st)(p); w, h = p.w, p.h; c = w // 2
        for k in (-1, 1): x = c + k * 5; [p.r(*q, GL[1], True) for q in ((min(x, c + k * 8), h // 3, 4, 1), (c + k * 8 - (k > 0) * 0, h // 3 - 3, 1, 4), (min(x, c + k * 7), h * 2 // 3, 3, 1), (c + k * 7, h * 2 // 3, 1, 4))]
    m.b('body', -4.4, 17.6, -3.5, 4.4, 23.7, -2.2, plate(st), {'front': chest}); m.box('body', (0, 20.9, -3.9), (3.6, 3.8, 1), plate(dk), top=(.9, 1))
    c = np.array((0, 20.9, -4.45)); P6 = [c + (math.sin(math.tau * i / 6 + math.pi / 6) * 1.5, math.cos(math.tau * i / 6 + math.pi / 6) * 1.5, 0) for i in range(6)]
    for a, b in ((0, 3), (3, 0)): m.quad('body', [P6[a], P6[(a + 1) % 6], P6[(a + 2) % 6], P6[b]], lit(1)); m.quad('body', [P6[b], P6[(a + 2) % 6], P6[(a + 1) % 6], P6[a]], lit(1))
    for i in range(3): m.box('body', (0, 16.6 - i * 1.6, -2.9), (5.4 - i * .5, 1.4, 1.2), plate(st if i % 2 == 0 else s2), top=(1.1, 1)); [m.box('body', (s * (3.7 - i * .2), 16.4 - i * 1.6, -2.5), (1.5, 1.2, .9), plate(dk)) for s in (1, -1)]
    for s in (1, -1): m.b('body', min(4 * s, 4.85 * s), 13.4, -2.3, max(4 * s, 4.85 * s), 20, 2.5, plate(s2)); m.box('body', (3.3 * s, 15.1, -3.1), (.5, 2.4, .4), lit(0), r=(0, 0, 18 * s)); m.b('body', min(2.2 * s, 3.6 * s), 23.5, -3.2, max(2.2 * s, 3.6 * s), 24.8, 3, plate(br))
    m.b('body', -4.8, 11.4, -2.9, 4.8, 13, 2.9, straps('#33322f')); m.box('body', (0, 11.1, -2.9), (4, 3, 1.1), plate(st), top=(1.25, 1)); [m.b('body', x, 11, -3.5, x + 1.5, 13.1, -2.7, pouch('#4b4843')) for x in (-4.6, 3.1)]
    # 등의 분사 장치
    m.b('body', -3.8, 15.2, 2.3, 3.8, 23.8, 4.4, plate(s2)); [m.b('body', min(1.1 * s, 3.4 * s), 18.4, 4.3, max(1.1 * s, 3.4 * s), 23, 5.4, plate(st), {'back': lambda p: (plate(st)(p), [p.r(1, y, p.w - 2, 1, GL[2], True) for y in range(2, p.h - 1, 2)])}) for s in (1, -1)]; m.b('body', -.9, 19.4, 4.3, .9, 22.6, 5, plate(br))
    for s in (1, -1): m.limb('body', np.array((2.9 * s, 14.2, 4.6)), np.array((2.1 * s, 18.2, 4.2)), (2.2, 2.2), (1.9, 1.9), plate(br)); m.box('body', (3 * s, 13.8, 4.7), (1.5, .6, 1.5), lit(1))
    sleeves(m, dk, .3, 15, None, solid(dk))
    m.both('arm', 4.5, 20.2, -3.1, 9.7, 24.9, 3.1, plate(st), top=(.74, .82)); m.both('arm', 5.4, 24.3, -1.5, 8.2, 25.4, 1.5, plate(s2), top=(.8, .8)); m.both('arm', 8.6, 21.4, -1, 10, 23, 1, plate(br)); m.both('arm', 4.2, 18.3, -2.4, 8.6, 20, 2.4, plate(s2))
    m.both('arm', 3.9, 14, -2.6, 8.9, 17.9, 2.6, plate(st), {'out': lambda p: (plate(st)(p), p.r(p.w // 2 - 1, 2, 3, p.h - 4, GL[1], True), p.r(p.w // 2, 3, 1, p.h - 6, GL[3], True))}); glove(m, '#34373c', False, st)
    legs(m, dk, None, .2, 4.2)
    m.both('leg', .2, 7.9, -2.9, 4.75, 11.6, 2.7, plate(st), top=(1.04, 1.02)); m.both('leg', .3, 5.7, -3.5, 4.5, 8, 2.4, plate(s2)); m.both('leg', .8, 6, -4, 3.7, 8.4, -3.2, plate(lum(st, .08))); m.both('leg', .1, 2.2, -3, 4.8, 5.6, 2.9, plate(st, br)); m.both('leg', 4.6, 6, -1, 5.3, 7.7, 1, plate(br)); boots(m, s2, '#2a2c30', 3, st)
    return m


def lord():
    m = Doll('suit_3'); bk, gd = '#2c2735', '#d09a35'; pl = lum(bk, .07)
    figure(m, '#2c1d14')
    gold = plate(gd, up=.34); dark = trim(bk, gd); hm = trim(pl, gd)
    # 날개 달린 투구
    m.b('head', -4.9, 29.2, -4.8, 4.9, 32.4, 5, hm); m.box('head', (0, 33.2, .1), (9, 2, 9), trim(pl, gd, 'h'), top=(.7, .74)); m.b('head', -4.9, 24.3, .6, 4.9, 29.3, 5, hm); m.b('head', -.9, 31.6, -5.4, .9, 35, 4.9, gold, top=(.7, .9))
    m.hexa('head', [(1.9, 28.2, -5.6), (-1.9, 28.2, -5.6), (-1.9, 28.2, -4.7), (1.9, 28.2, -4.7), (2.6, 32.6, -5.2), (-2.6, 32.6, -5.2), (-2.6, 32.6, -4.6), (2.6, 32.6, -4.6)], gold); m.crystal('head', (0, 29.3, -5.6), (0, 1, .05), 3, .8, mat=lit(1), bright=True)
    for s in (1, -1):
        m.box('head', (3.5 * s, 29.6, -5), (3.2, 1, .9), gold, r=(0, 0, 17 * s)); m.b('head', min(4 * s, 5 * s), 23.8, -4.9, max(4 * s, 5 * s), 29.4, .8, hm); m.box('head', (3.7 * s, 24.9, -4.9), (1.7, 3, .9), gold, r=(0, 0, -20 * s))
        m.b('head', min(4.9 * s, 6 * s), 26.5, -1.6, max(4.9 * s, 6 * s), 29.6, 1.6, gold, {('right' if s > 0 else 'left'): lambda p: (plate(gd)(p), p.r(2, 2, p.w - 4, p.h - 4, GL[1], True), p.r(p.w // 2, 3, 1, p.h - 6, GL[3], True))})
        m.limb('head', np.array((5.3 * s, 29.4, -.4)), np.array((6.5 * s, 33, .4)), (1.5, 2.6), (1.2, 2), gold); m.limb('head', np.array((6.4 * s, 32.6, .4)), np.array((5.6 * s, 36.4, .8)), (1.2, 2), (.3, .5), gold)
    # 몸통: 불타는 심장
    m.b('body', -4.4, 12, -2.4, 4.4, 24, 2.4, solid(bk)); m.b('body', -3, 23.4, -2.8, 3, 25, 2.9, trim(pl, gd, 'h'))
    for s in (1, -1):
        m.box('body', (2.4 * s, 21, -3), (4.2, 5.2, 1.4), dark, r=(0, -8 * s, -6 * s)); m.box('body', (1.6 * s, 22.2, -3.9), (3, .8, .7), gold, r=(0, 0, 32 * s)); m.box('body', (1.5 * s, 19.3, -3.9), (2.8, .8, .7), gold, r=(0, 0, -38 * s)); m.box('body', (3.2 * s, 16, -2.6), (2.3, 4, 1), dark, r=(0, 0, 12 * s)); m.b('body', min(3.8 * s, 4.8 * s), 13.2, -2.4, max(3.8 * s, 4.8 * s), 20, 2.5, trim(pl, gd, 'v'))
    m.crystal('body', (0, 18.6, -4), (0, 1, 0), 4.6, 1.7, n=6, mat=lit(0, FIRE), bright=True)
    for i in range(3): m.box('body', (0, 17 - i * 1.5, -2.9), (4 - i * .4, 1.4, 1), trim(pl, gd, 'h'), top=(1.2, 1))
    m.b('body', -4.9, 11.5, -2.9, 4.9, 13.1, 2.9, gold); m.box('body', (0, 12, -3.3), (3.4, 2.8, 1), gold, top=(1.2, 1)); m.crystal('body', (0, 11, -3.7), (0, 1, 0), 2.2, .8, mat=lit(1), bright=True)
    m.box('body', (0, 8.6, -2.95), (3, 5.4, .7), dark, top=(1.25, 1)); m.box('body', (0, 5.6, -2.95), (1.6, 1.4, .7), gold, top=(1.8, 1))
    # 등: 금테와 결정 날개
    m.b('body', -2.4, 14, 2.3, 2.4, 23.8, 3.6, dark)
    for s in (1, -1): m.box('body', (1.9 * s, 21.6, 3.9), (4.4, 1.1, .9), gold, r=(0, 0, 40 * s)); m.box('body', (1.6 * s, 17.4, 3.9), (3.6, 1, .9), gold, r=(0, 0, -44 * s))
    m.crystal('body', (0, 17.6, 4.2), (0, 1, 0), 4.6, 1.2, mat=lit(1), bright=True)
    for s in (1, -1):
        for d, l, w, y in (((.9, 1, .55), 11, 1.5, 21.6), ((1.1, .5, .5), 9, 1.3, 20.4), ((1, 1.5, .6), 7, 1.1, 22.4), ((1, -.7, .5), 5.6, 1.1, 16.8), ((.7, -1.2, .5), 4, .9, 16)): m.crystal('body', (2 * s, y, 4), (d[0] * s, d[1], d[2]), l, w, mat=lit(1), bright=True)
    sleeves(m, bk, .3, 15, None, solid(bk))
    # 겹쳐 내려오는 어깨
    for i, (x, y, w, t) in enumerate(((7, 23.9, 5.4, 12), (7.8, 22, 4.6, 24), (8.2, 20.2, 3.6, 32))):
        for s, n in ((1, 'right_arm'), (-1, 'left_arm')): m.box(n, (x * s, y, 0), (w, 1.9, 6.6 - i * .7), dark, r=(0, 0, -t * s), top=(.94, .9))
    for s, n in ((1, 'right_arm'), (-1, 'left_arm')):
        m.limb(n, np.array((8.6 * s, 24.3, 0)), np.array((10.8 * s, 27, .3)), (1.6, 2.2), (.3, .4), gold); m.box(n, (6.4 * s, 23.2, -3.4), (2, 2, .7), gold, r=(0, 0, 45)); m.box(n, (6.4 * s, 23.2, -3.75), (1, 1, .5), lit(1), r=(0, 0, 45)); m.box(n, (8.7 * s, 16.3, 0), (1, 3.8, 3.6), gold, top=(1, .7)); m.crystal(n, (9.2 * s, 14.9, 0), (0, 1, 0), 2.8, .9, mat=lit(1), bright=True)
    m.both('arm', 3.9, 14, -2.5, 8.6, 18, 2.5, dark); glove(m, '#1f1b26', False)
    legs(m, bk, None, .2, 4.2)
    m.both('leg', .3, 7.9, -2.8, 4.6, 11.2, 2.6, dark); m.both('leg', .5, 5.5, -3.5, 4, 8.2, -2.1, gold, {'front': lambda p: (plate(gd)(p), p.r(2, 2, p.w - 4, p.h - 4, bk), p.r(p.w // 2 - 1, p.h // 2 - 1, 3, 2, lum(bk, .2)))}); m.both('leg', .2, 2.2, -2.9, 4.6, 5.6, 2.8, dark); m.both('leg', 4.4, 1.6, -.9, 5, 3.4, .9, lit(1)); boots(m, pl, '#17141c', 3, gd)
    # 다리와 함께 흔들리는 자락: 옆과 뒤
    for s, n in ((1, 'right_leg'), (-1, 'left_leg')):
        m.hexa(n, [(5.3 * s, 2.2, -2.9), (4.4 * s, 2.2, -2.9), (4.4 * s, 2.2, 3.4), (5.3 * s, 2.2, 3.4), (5 * s, 12.2, -2.6), (4.4 * s, 12.2, -2.6), (4.4 * s, 12.2, 2.9), (5 * s, 12.2, 2.9)] if s > 0 else [(-4.4, 2.2, -2.9), (-5.3, 2.2, -2.9), (-5.3, 2.2, 3.4), (-4.4, 2.2, 3.4), (-4.4, 12.2, -2.6), (-5, 12.2, -2.6), (-5, 12.2, 2.9), (-4.4, 12.2, 2.9)], dark)
        x0, x1 = (.05, 5.2) if s > 0 else (-5.2, -.05); m.hexa(n, [(x1, 1.6, 3.9), (x0, 1.6, 3.9), (x0, 1.6, 4.5), (x1, 1.6, 4.5), (x1, 12.2, 2.7), (x0, 12.2, 2.7), (x0, 12.2, 3.3), (x1, 12.2, 3.3)], dark)
        x0, x1 = (2.2, 4.9) if s > 0 else (-4.9, -2.2); m.hexa(n, [(x1, 4, -4), (x0, 5.4, -4), (x0, 5.4, -3.4), (x1, 4, -3.4), (x1, 12, -3.3), (x0, 12, -3.3), (x0, 12, -2.7), (x1, 12, -2.7)], dark)
    return m


def make(preview=None):
    Path(GUI, 'wear').mkdir(parents=True, exist_ok=True)
    for i, f in enumerate((scout, vanguard, aegis, lord)):
        m = f(); m.paint(paint, W=256); m.export(); m.preview(f'{GUI}/wear/s{i}.png', -24, 4, (300, 440), 12.2, clear=True)
        if preview:
            for yaw, n in ((-22, 'f'), (158, 'b')): m.preview(f'{preview}/s{i}{n}.png', yaw, 6, (420, 640), 16)


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
