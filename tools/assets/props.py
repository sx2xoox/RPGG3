"""거리 소품. 1블록 = 1m, 1단위 = 6.25cm 로 실물 규격에 맞춘다."""
import numpy as np
from kit import *

FULL = (0, 0, 0, 16, 16, 16)



def strut(m, a, b, t, tex):
    """두 점을 잇는 각재."""
    a, b = np.array(a, float), np.array(b, float); d = b - a; n = np.linalg.norm(d); y = d / n; z = np.cross((1, 0, 0) if abs(y[0]) < .9 else (0, 0, 1), y); z /= np.linalg.norm(z); x = np.cross(y, z); c = (a + b) / 2
    m.box(c[0] - t / 2, c[1] - n / 2, c[2] - t / 2, c[0] + t / 2, c[1] + n / 2, c[2] + t / 2, tex, R=np.stack((x, y, z), 1))


def tower():
    """옥상 기지국 철탑: 위로 갈수록 좁아지는 격자 여섯 단과 판 안테나 머리."""
    W = [13 - i * 1.45 for i in range(7)]; Q = ((-1, -1), (1, -1), (1, 1), (-1, 1))
    for k in range(6):
        m = Model('m_steel_d'); a, b = W[k], W[k + 1]
        for i in range(4):
            p, q = Q[i], Q[(i + 1) % 4]; at = lambda s, w, y: (8 + s[0] * w, y, 8 + s[1] * w)
            strut(m, at(p, a, 0), at(p, b, 16), 1.7, 'm_steel_d'); strut(m, at(p, b, 15.4), at(q, b, 15.4), .9, 'm_steel_d')
            strut(m, at(p, a, 0), at(q, b, 15.4), .7, 'm_steel_d'); strut(m, at(q, a, 0), at(p, b, 15.4), .7, 'm_steel_d')
            if k == 0: m.box(8 + p[0] * a - 2, 0, 8 + p[1] * a - 2, 8 + p[0] * a + 2, 1, 8 + p[1] * a + 2, 'm_dark')
        c = round(max(1, 8 - a)); prop(f'tower_{k}', '기지국 철탑', m, [(c, 0, c, 16 - c, 16, 16 - c)])
    m = Model('m_steel_d'); m.box(-1, 0, -1, 17, 1, 17, 'm_dark'); m.oct(8, 8, 1.3, 1, 20, 'm_steel_d'); m.oct(8, 8, .5, 20, 32, 'm_steel_d')
    for y in (4.6, 12):
        for i in range(4):
            p, q = Q[i], Q[(i + 1) % 4]; strut(m, (8 + p[0] * 8, y, 8 + p[1] * 8), (8 + q[0] * 8, y, 8 + q[1] * 8), .8, 'm_steel_d'); strut(m, (8, y, 8), (8 + p[0] * 8, y, 8 + p[1] * 8), .8, 'm_steel_d')
    for i in range(6):
        m.at(ry(i * 60), (8, 0, 8)); m.box(-1.7, 1.6, -11.4, 1.7, 16.5, -9.8, 'm_plastic'); m.box(-.5, 3, -9.9, .5, 15, -8.4, 'm_dark')
    m.at(); prop('tower_head', '기지국 안테나', m, [(1, 0, 1, 15, 16, 15)])

def marks():
    W, Y = '#d6d7d3', '#d0a02f'
    y = -1.95   # 도로면은 아래 블록의 14/16 높이

    def plane(name, ko, tex, x0=0, z0=0, x1=16, z1=16):
        m = Model('asphalt'); m.box(x0, y, z0, x1, y, z1, tex, fit=True, faces=('up',)); m.ambient = False
        prop(name, ko, m, [], solid=False)

    def t(name, w, h, rects, polys=()):
        im = Tex(w, h, '#000000', 0)
        for a in rects: im.r(*a)
        for p, c in polys: im.poly(p, c)
        im.save(f'block/{name}')
    t('mk_cross', 16, 16, [(0, 0, 8, 16, W), (0, 0, 1, 16, '#c4c5c1')]); plane('mark_cross', '횡단보도', 'mk_cross')
    t('mk_side', 16, 16, [(1, 0, 2, 16, W)]); plane('mark_side', '백색 실선', 'mk_side')
    t('mk_dash', 16, 16, [(7, 0, 2, 16, W)]); plane('mark_dash', '차선', 'mk_dash')
    t('mk_yellow', 16, 16, [(1, 0, 2, 16, Y)]); plane('mark_center', '중앙선', 'mk_yellow')
    t('mk_yside', 16, 16, [(1, 0, 2, 16, Y)]); plane('mark_noparking', '황색 실선', 'mk_yside')
    t('mk_stop', 16, 16, [(0, 5, 16, 6, W)]); plane('mark_stop', '정지선', 'mk_stop')
    t('mk_arrow', 16, 48, [(6, 14, 3, 32, W)], [([(7, 0), (8, 0), (13, 15), (2, 15)], W)]); plane('mark_arrow', '직진 표시', 'mk_arrow', 0, -16, 16, 32)
    t('mk_left', 16, 48, [(8, 16, 3, 30, W), (5, 16, 5, 3, W)], [([(0, 17), (6, 10), (6, 25)], W)]); plane('mark_left', '좌회전 표시', 'mk_left', 0, -16, 16, 32)
    t('mk_manhole', 32, 32, [], []);
    im = Tex(32, c='#000000', a=0); d = im.d
    d.ellipse((1, 1, 30, 30), fill=rgb('#26292d')); d.ellipse((3, 3, 28, 28), fill=rgb('#4a4d50')); d.ellipse((5, 5, 26, 26), fill=rgb('#3b3e42'))
    for k in (9, 14, 19): im.r(8, k, 16, 2, '#54575a')
    im.save('block/mk_manhole'); plane('manhole', '맨홀', 'mk_manhole', 1, 1, 15, 15)


def poles():
    c = 'm_concrete'
    m = Model(c).oct(8, 8, 2.6, 0, 16, c); prop('pole', '전봇대', m, [(5, 0, 5, 11, 16, 11)])
    m = Model(c).oct(8, 8, 2.9, 0, 16, 'hazard'); prop('pole_base', '전봇대 하단', m, [(5, 0, 5, 11, 16, 11)])
    # 완철과 애자
    m = Model(c).oct(8, 8, 2.6, 0, 16, c)
    m.box(-14, 8, 4, 30, 10, 5.6, 'm_steel_d'); m.box(-9, 1, 10.4, 25, 3, 12, 'm_steel_d')
    for x in (-12, -2, 18, 28): m.oct(x, 4.8, 1.2, 10, 11.5, 'm_ceramic'); m.oct(x, 4.8, .8, 11.5, 13.5, 'm_ceramic')
    for x in (-7, 23): m.oct(x, 11.2, 1.1, 3, 5.4, 'm_ceramic')
    prop('pole_cross', '전봇대 완철', m, [(5, 0, 5, 11, 16, 11)])
    # 주상 변압기
    m = Model(c).oct(8, 8, 2.6, 0, 16, c)
    for x in (-1.5, 17.5):
        m.oct(x, 8, 4.6, 0, 13, 'm_steel'); m.oct(x, 8, 5, 12, 13.2, 'm_steel_d'); m.oct(x, 8, 4.8, 1, 2, 'm_steel_d')
        for k in (-2, 2): m.oct(x + k, 8, .8, 13, 15.6, 'm_ceramic')
        for k in (-5.2, 5.2): m.box(x - 2.4, 3, 8 + k - .6, x + 2.4, 11, 8 + k + .6, 'm_steel_d')
    m.box(3, 5, 7, 13, 6.5, 9, 'm_steel_d')
    prop('pole_trans', '주상 변압기', m, [(-4, 0, 3, 20, 16, 13)])

    s = 'm_steel'
    m = Model(s).oct(8, 8, 1.5, 0, 16, s); prop('lamp_pole', '가로등 기둥', m, [(6, 0, 6, 10, 16, 10)])
    m = Model(s).oct(8, 8, 1.5, 0, 16, s).oct(8, 8, 2.6, 0, 5, 'm_steel_d'); m.box(4, 0, 4, 12, 1, 12, 'm_steel_d'); prop('lamp_base', '가로등 하단', m, [(5, 0, 5, 11, 16, 11)])
    m = Model(s).oct(8, 8, 1.5, 0, 9, s)
    m.box(7, -.8, -.8, 9, .8, .8, s, R=None) if False else None
    m.box(7.2, 6.5, -11, 8.8, 8, 9, s, R=rx(6), o=(8, 7, 8))
    m.box(5.4, 7.6, -16, 10.6, 9.6, -5, 'm_steel_d', R=rx(6), o=(8, 7, 8)); m.box(6.1, 7.3, -15, 9.9, 7.7, -6.5, 'g_warm', R=rx(6), o=(8, 7, 8), emit=15)
    prop('lamp_head', '가로등', m, [(6, 0, 0, 10, 10, 10)], light=15)

    # 신호등: 한국식 가로형 4구
    def head(m, x, y, z, on):
        m.box(x, y, z, x + 17, y + 4.6, z + 2.4, 'm_black')
        for i, k in enumerate(('red', 'amber', 'green', 'green')):
            a = i == on
            m.oct(x + 2.4 + i * 4.07, y + 2.3, 1.55, z - .15, z + .3, f'g_{k}' if a else f'g_{k}_off', axis='z', emit=15 if a else 0)
            m.box(x + .9 + i * 4.07, y + 3.8, z - 1.6, x + 3.9 + i * 4.07, y + 4.2, z, 'm_black')
    for k, ko, n in ((0, '적', 'red'), (1, '황', 'amber'), (3, '녹', 'green')):
        m = Model(s); m.oct(7, 8, 1, -16, 32, s, axis='x'); head(m, -14, 4.7, 5.6, k)
        prop(f'signal_arm_{n}', f'차량 신호등({ko}색)', m, [(0, 5, 6, 16, 10, 10)], light=5)
    m = Model(s).oct(8, 8, 1.9, 0, 16, s); prop('signal_pole', '신호등 기둥', m, [(6, 0, 6, 10, 16, 10)])
    m = Model(s).oct(8, 8, 1.9, 0, 16, s); m.oct(7, 8, 1, 8, 32, s, axis='x'); prop('signal_top', '신호등 상단', m, [(6, 0, 6, 10, 16, 10)])
    for go in (0, 1):
        m = Model(s).oct(8, 8, 1.9, 0, 16, s)
        m.box(5.2, 1, 2.4, 10.8, 13, 5.2, 'm_black'); m.box(6, 7.6, 2.2, 10, 11.8, 2.5, 'g_red_off' if go else 'g_red', emit=0 if go else 15, fit=True); m.box(6, 2.2, 2.2, 10, 6.4, 2.5, 'g_green' if go else 'g_green_off', emit=15 if go else 0, fit=True)
        m.box(7, 6, 5, 9, 8, 7, s)
        prop('signal_walk_go' if go else 'signal_walk', '보행 신호등(녹색)' if go else '보행 신호등', m, [(5, 0, 2, 11, 16, 10)], light=4)


def street():
    g = 'm_green'
    m = Model(g)
    for x in (0, 15): m.box(x, 0, 7, x + 1, 15, 9, g)
    m.box(1, 12.6, 7.3, 15, 14, 8.7, g); m.box(1, 2, 7.3, 15, 3.2, 8.7, g)
    for a in (35, -35): m.box(-.2, 7.4, 7.6, 16.2, 8.4, 8.4, g, R=rz(a), o=(8, 7.9, 8))
    m.box(5.2, 5.1, 7.4, 10.8, 10.7, 8.6, g, R=rz(45), o=(8, 7.9, 8)); m.box(6.3, 6.2, 7.3, 9.7, 9.6, 8.7, 'm_steel', R=rz(45), o=(8, 7.9, 8))
    prop('guard_fence', '보행자 안전 난간', m, [(0, 0, 7, 16, 16, 9)])

    # 버스정류장(폭 3m): 뒤판+지붕+벤치, 좌측 노선 광고판
    ad = Tex(32, 64, '#dfeeee'); ad.r(3, 3, 26, 40, '#b7d9d8')
    for a in ((3, 14, 26, 2), (12, 3, 2, 40), (21, 3, 2, 22)): ad.r(*a, '#f4fbfa')
    ad.poly([(4, 42), (28, 20), (28, 23), (4, 42)], '#3e8f94'); ad.r(16, 24, 3, 3, '#d5503f'); ad.r(3, 47, 18, 3, '#3a5560'); ad.r(3, 52, 24, 2, '#7d98a0'); ad.r(3, 56, 20, 2, '#7d98a0'); ad.save('block/bus_ad')
    d = 'm_dark'
    m = Model(d)
    for x in (-15, 30): m.box(x, 0, 12.5, x + 1.6, 32, 14, d); m.box(x, 0, -6, x + 1.6, 32, -4.5, d)
    m.box(-13.4, 3, 13, 30, 30, 13.4, 'glass_clear', fit=True)
    m.box(-14, 6.5, 6.5, 14, 7.6, 12, 'm_wood'); m.box(-12, 0, 8, -10.5, 6.5, 10.5, d); m.box(11, 0, 8, 12.5, 6.5, 10.5, d)
    prop('bus_stop', '버스정류장', m, [(0, 0, 12, 16, 16, 14), (0, 0, 7, 16, 8, 12)])
    m = Model(d); m.box(-16, 0, -9, 32, 1.6, 15.5, d); m.box(-15, -.3, -8, 31, 0, 14.5, 'm_steel_d'); m.box(-12, -.6, 1, 28, -.2, 3, 'g_white', emit=15)
    m.box(-16, 1.6, -9, 32, 2, 15.5, 'm_steel_d')
    prop('bus_stop_roof', '버스정류장 지붕', m, [(0, 0, 0, 16, 2, 16)], light=11)
    m = Model(d); m.box(6.5, 1, -5, 9.5, 30, 13, d); m.box(6.3, 3, -3.6, 9.7, 28.5, 11.6, 'bus_ad', fit=True, faces=('east', 'west'), emit=13)
    prop('bus_ad', '노선 안내판', m, [(6, 0, 0, 10, 16, 13)], light=11)

    # 자판기 (2단)
    lo, hi = Tex(32, c='#d5dad9'), Tex(32, c='#d5dad9')
    hi.r(2, 3, 22, 29, '#dff1ee'); lo.r(2, 0, 22, 8, '#dff1ee')
    cs = ('#c8483c', '#3a7fae', '#dfa738', '#3f9a66', '#8c5aa0')
    for r, y in enumerate((6, 15, 24)):
        hi.r(3, y + 6, 20, 1, '#93a5a3')
        for i in range(5): hi.r(4 + i * 4, y, 3, 6, cs[(i + r * 2) % 5]); hi.r(4 + i * 4, y + 1, 1, 4, lum(cs[(i + r * 2) % 5], .35))
    hi.r(26, 6, 4, 5, '#26343c'); hi.r(26, 14, 4, 7, '#a8b0b0')
    lo.r(3, 13, 21, 9, '#2a3036'); lo.r(4, 14, 19, 3, '#444c53'); lo.r(0, 27, 32, 5, '#7f8888')
    hi.save('block/vending_hi'); lo.save('block/vending_lo')
    for n, k in (('vending_lo', 0), ('vending_hi', 9)):
        m = Model('m_white'); m.box(.5, 0, 2.5, 15.5, 16, 15.5, 'm_blue' if 0 else 'm_red', over={'north': None}); m.box(.5, 0, 2.4, 15.5, 16, 2.5, n, fit=True, faces=('north',), emit=k)
        prop(n, '음료 자판기', m, [(0, 0, 2, 16, 16, 16)], light=k)

    m = Model('m_green')
    for x, c in ((1, 'm_dark'), (8.6, 'm_teal')):
        m.box(x, 0, 4, x + 6.6, 12, 12, c); m.box(x - .3, 12, 3.7, x + 6.9, 13.4, 12.3, 'm_steel_d'); m.box(x + 1.4, 9, 3.8, x + 5.2, 11, 4.1, 'm_black'); m.box(x + 2, 4, 3.9, x + 4.6, 6.6, 4.1, 'm_white')
    prop('trash_bin', '분리수거함', m, [(1, 0, 4, 15, 13, 12)])
    m = Model('m_green'); m.box(-4, 2, 1, 20, 14, 15, 'm_green'); m.box(-5, 14, .4, 21, 16.5, 9, 'm_dark', R=rx(-8), o=(8, 14, 15)); m.box(-5, 14, 7, 21, 16.5, 15.6, 'm_dark')
    for x in (0, 8, 16): m.box(x - .8, 3, .4, x + .8, 13, 1, 'm_leaf_d')
    for x in (-2, 16): m.oct(1.2, 4, 1.2, x, x + 2, 'm_rubber', axis='x'); m.oct(1.2, 12, 1.2, x, x + 2, 'm_rubber', axis='x')
    prop('dumpster', '수거 컨테이너', m, [(-4, 0, 1, 20, 16, 15)])

    def crate(m, x, y, z, w, h, d, a=0):
        o = (x + w / 2, y, z + d / 2); R = ry(a) if a else None
        m.box(x, y, z, x + w, y + h, z + d, 'm_card', R=R, o=o); m.box(x + w * .42, y - .02, z - .05, x + w * .58, y + h + .05, z + d + .05, 'm_card_d', R=R, o=o)
    m = Model('m_card'); crate(m, 0, 0, 5, 10, 8, 9, 4); crate(m, 9.5, 0, 2, 6, 5, 7, -12); crate(m, 1.4, 8.05, 6, 7.5, 6, 7, -9); prop('boxes', '택배 상자', m, [(0, 0, 3, 15, 13, 14)])
    m = Model('m_card'); crate(m, 1, 0, 3, 13, 9, 11, 0); crate(m, 2.4, 9.05, 4, 10, 7, 9, 7); crate(m, 4, 16.1, 5, 7, 5, 6, -14); prop('boxes_tall', '쌓인 상자', m, [(1, 0, 3, 14, 16, 14)])

    m = Model('m_ceramic'); m.box(2, 0, 2, 14, 7, 14, 'm_ceramic'); m.box(1.4, 6, 1.4, 14.6, 8, 14.6, 'm_ceramic'); m.box(2.4, 7.9, 2.4, 13.6, 8.1, 13.6, 'm_soil', faces=('up',))
    for i in range(6):
        m.box(4, 8, 7.4, 12, 15, 8.6, ('m_leaf', 'm_leaf_l', 'm_leaf_d')[i % 3], R=ry(i * 30) @ rx(10), o=(8, 8, 8))
    prop('planter', '화분', m, [(2, 0, 2, 14, 14, 14)])

    # 야외 테이블
    m = Model('m_wood'); m.oct(8, 8, 6, 10.4, 11.4, 'm_wood'); m.oct(8, 8, .8, 1, 10.4, 'm_dark'); m.oct(8, 8, 3, 0, 1, 'm_dark'); prop('cafe_table', '야외 테이블', m, [(3, 0, 3, 13, 11, 13)])
    m = Model('m_wood'); m.box(4, 6.6, 4, 12, 7.6, 12, 'm_wood'); m.box(4, 7.6, 11.2, 12, 15, 12, 'm_wood', R=rx(8), o=(8, 7.6, 11.6))
    for x in (4.4, 10.8):
        for z in (4.4, 10.8): m.box(x, 0, z, x + .8, 6.6, z + .8, 'm_dark')
    prop('cafe_chair', '야외 의자', m, [(4, 0, 4, 12, 8, 12)])
    b = Tex(32, c='#2b2a28'); b.r(1, 1, 30, 30, '#33413b'); b.text('오늘의', 16, 8, font('Galmuri9', 10), '#e8e2cd'); b.text('메뉴', 16, 20, font('Galmuri11', 12), '#f3c667'); b.r(6, 28, 20, 1, '#9fb0a6'); b.save('block/menu_board')
    m = Model('m_wood')
    for s, z in ((-1, 7), (1, 9)):
        m.box(3, 0, z - .5, 13, 14, z + .5, 'm_wood', over={'north' if s < 0 else 'south': 'menu_board'}, fit=True, R=rx(-12 * s * -1), o=(8, 14, 8))
    prop('menu_board', '입간판', m, [(3, 0, 4, 13, 13, 12)])


def facade():
    # 실외기: 팬 그릴
    t = Tex(32, c='#c9ccca'); t.r(0, 0, 32, 2, '#dcdedc'); t.r(0, 29, 32, 3, '#a5a9a8'); d = t.d
    d.ellipse((3, 3, 24, 27), fill=rgb('#6d7376')); d.ellipse((5, 5, 22, 25), fill=rgb('#34393d')); d.ellipse((11, 12, 16, 18), fill=rgb('#7d8386'))
    for k in range(6, 25, 3): t.r(5, k, 18, 1, '#7a8083')
    for k in (6, 9, 12, 15): t.r(26, k, 4, 1, '#8f9594')
    t.save('block/ac_front')
    m = Model('m_plastic'); m.box(1, 4, 5, 15, 15, 12, 'm_plastic', over={'north': None}); m.box(1, 4, 4.9, 15, 15, 5, 'ac_front', fit=True, faces=('north',))
    for x in (2.5, 12): m.box(x, 3, 4, x + 1.5, 4, 16, 'm_steel_d'); m.box(x + .3, -1.5, 9.5, x + 1.2, 10, 10.5, 'm_steel_d', R=rx(-50), o=(8, 3.4, 10))
    m.oct(15.4, 13, .6, 0, 8, 'm_cream'); prop('ac_unit', '에어컨 실외기', m, [(1, 3, 4, 15, 15, 16)])
    m = Model('m_steel'); m.oct(8, 14, 1.3, 0, 16, 'm_steel'); m.box(6, 7, 13, 10, 8, 16, 'm_steel_d'); prop('drain_pipe', '우수관', m, [(6, 0, 12, 10, 16, 16)], solid=False)
    m = Model('m_yellow'); m.oct(5, 14.5, .8, 0, 16, 'm_yellow'); m.box(8, 4, 12.5, 14, 12, 16, 'm_steel'); m.box(9, 8, 12.3, 13, 11, 12.6, 'm_dark'); m.box(5, 9, 14, 9, 10, 15, 'm_yellow'); prop('gas_meter', '도시가스 배관', m, [(4, 0, 12, 15, 16, 16)], solid=False)
    # 어닝
    for n, a, b in (('green', '#2f6b4f', '#2f6b4f'), ('red', '#a9433a', '#a9433a'), ('stripe', '#4a4e55', '#d8d6cd'), ('orange', '#c2602f', '#e8dcc3')):
        t = Tex(16, c=a)
        for x in (0, 8): t.r(x + 4, 0, 4, 16, b)
        t.r(0, 0, 16, 2, lum(a, .10)) if a == b else None
        t.save(f'block/awning_{n}')
        m = Model(f'awning_{n}'); m.box(0, 11, -2, 16, 11.8, 17.4, f'awning_{n}', R=rx(-28), o=(8, 14, 16), uv={'up': [0, 0, 16, 16], 'down': [0, 0, 16, 16]})
        m.box(0, -.6, .2, 16, 3, .5, f'awning_{n}', uv=[0, 12, 16, 16]); prop(f'awning_{n}', '차양', m, [], solid=False)
    # 옥상
    m = Model('m_dark')
    for x in (0, 8): m.box(x, 0, 7.4, x + 1.1, 15, 8.6, 'm_dark')
    for y in (4, 8.5, 14): m.box(0, y, 7.6, 16, y + 1, 8.4, 'm_dark')
    prop('roof_rail', '옥상 난간', m, [(0, 0, 7, 16, 16, 9)])
    m = Model('m_steel'); m.oct(8, 8, .6, 0, 32, 'm_steel'); m.box(-4, 28, 7.6, 20, 28.7, 8.4, 'm_steel')
    for x in (-3, 1.5, 6, 10.5, 15, 19): m.box(x, 28, 3, x + .6, 28.6, 13, 'm_steel')
    prop('antenna', '옥상 안테나', m, [(7, 0, 7, 9, 16, 9)], solid=False)
    tower()
    m = Model('m_plastic'); m.oct(8, 8, .9, 0, 8, 'm_steel_d'); m.at(rx(35), (8, 11, 7)); m.oct(0, 0, 6.5, -.5, .4, 'm_plastic', axis='z'); m.oct(0, 0, 4.6, .4, 1.2, 'm_plastic', axis='z'); m.box(-.3, -.3, -6, .3, .3, -.4, 'm_steel_d'); m.oct(0, 0, 1, -7, -5.6, 'm_dark', axis='z'); m.at()
    prop('dish', '위성 안테나', m, [(4, 0, 4, 12, 14, 12)])
    for n, c in (('blue', 'm_blue'), ('yellow', 'm_yellow')):
        m = Model(c); m.oct(16, 16, 14, 2, 24, c); m.oct(16, 16, 14.4, 8, 9.5, c); m.oct(16, 16, 14.4, 16, 17.5, c); m.oct(16, 16, 10, 24, 26, c); m.oct(16, 16, 3, 26, 27.5, 'm_dark'); m.box(3, 0, 3, 29, 2, 29, 'm_concrete')
        prop(f'water_tank_{n}', '물탱크', m, [(2, 0, 2, 30, 26, 30)])
    # 철제 외부 계단 (남쪽으로 올라감)
    m = Model('m_dark')
    for i in range(4): m.box(0, i * 4 + 2.8, i * 4, 16, i * 4 + 4, i * 4 + 4.8, 'm_steel_d')
    for x in (0, 15): m.box(x, -1, -3, x + 1, 1.6, 19.5, 'm_dark', R=rx(-45), o=(8, 8, 8)) ; m.box(x, 13, -3, x + .8, 14, 19.5, 'm_dark', R=rx(-45), o=(8, 8, 8))
    for x in (0, 15): m.box(x, 8, 5, x + .8, 23, 5.8, 'm_dark')
    prop('metal_stair', '철제 계단', m, [(0, 0, 0, 16, 4, 16), (0, 4, 4, 16, 8, 16), (0, 8, 8, 16, 12, 16), (0, 12, 12, 16, 16, 16)])
    m = Model('m_dark'); m.box(0, 13, 0, 16, 16, 16, 'm_steel_d'); prop('metal_deck', '철제 발판', m, [(0, 13, 0, 16, 16, 16)])
    m = Model('m_dark'); m.box(0, 14, .2, 16, 15, 1.2, 'm_dark'); m.box(0, 7, .4, 16, 7.8, 1, 'm_dark')
    for x in (0, 5, 10, 15): m.box(x, 0, .3, x + .8, 14, 1.1, 'm_dark')
    prop('metal_rail', '철제 난간', m, [(0, 0, 0, 16, 16, 1.5)])

    # 셔터
    t = Tex(16, c='#7f8488')
    for y in range(0, 16, 4): t.r(0, y, 16, 1, '#9a9fa2'); t.r(0, y + 3, 16, 1, '#64696d')
    t.save('block/shutter'); m = Model('shutter'); m.box(0, 0, 4, 16, 16, 16, 'shutter'); prop('shutter', '셔터', m)

    # 창과 매장 유리
    def frame(tex, back, depth, t0=1.6):
        e = {}
        z0, z1 = depth - 1.6, depth + .6
        for k, b in (('left', (16 - t0, 0, 16, 16)), ('right', (0, 0, t0, 16)), ('top', (0, 16 - t0, 16, 16)), ('bottom', (0, 0, 16, t0))):
            m = Model(tex); m.box(b[0], b[1], z0, b[2], b[3], z1, tex); e[k] = m
        e['top'].box(0, 14.6, 0, 16, 16, z0, back, faces=('down',)); return e
    for n, ko, fr in (('window_dark_frame', '알루미늄 창', 'm_dark'), ('window_white_frame', '흰색 샷시 창', 'm_white')):
        base = {}
        for k in ('off', 'lit'):
            m = Model('window_dark'); m.box(0, 0, 5, 16, 16, 16, 'm_concrete', over={'north': None}); m.box(0, 0, 4.9, 16, 16, 5, 'window_lit' if k == 'lit' else 'window_dark', fit=True, faces=('north',), emit=10 if k == 'lit' else 0)
            base[k] = m
        e = frame(fr, 'm_concrete', 5)
        e['bottom'].box(0, -.8, -1.2, 16, .6, 5, 'm_concrete')      # 창대석
        framed(n, ko, base, e, False, light=7)
    base = {}
    for k in ('off', 'lit'):
        m = Model('glass_clear'); m.box(0, 0, 7.8, 16, 16, 8.2, 'glass_clear', fit=True, faces=('north', 'south')); base[k] = m
    e = frame('m_steel', 'm_steel', 8, 1.2); e['top'] = Model('m_steel').box(0, 14.8, 6.4, 16, 16, 9.6, 'm_steel'); e['bottom'] = Model('m_steel').box(0, 0, 6, 16, 3, 10, 'm_steel')
    framed('shop_glass', '매장 유리', base, e, True)
    q = 16 * math.sqrt(2)
    # 45° 모서리: 정면 북동
    m = Model('glass_clear').at(ry(-45), (8, 0, 8)); m.box(-q / 2, 0, -.2, q / 2, 16, .2, 'glass_clear', fit=True, faces=('north', 'south')); m.box(-.6, 0, -1, .6, 16, 1, 'm_steel'); prop('shop_glass_diag', '모서리 유리문', m, [])
    for n, ko in (('brick_grey', '회색 벽돌'), ('brick_red', '적벽돌'), ('concrete', '콘크리트')):
        m = Model(n).at(ry(-45), (8, 0, 8))
        for s in (-1, 1): m.box(min(0, s * q / 2), 0, -1, max(0, s * q / 2), 16, 7, n, uv=[0, 0, 11.31, 16])
        prop(f'{n}_diag', f'{ko} 모서리', m)
    for k in ('dark', 'lit'):
        m = Model('window_dark').at(ry(-45), (8, 0, 8)); m.box(-q / 2, 0, 2, q / 2, 16, 7, f'window_{k}', fit=True, emit=10 if k == 'lit' else 0)
        for x in (-q / 2, -.7, q / 2 - 1.4): m.box(x, 0, .8, x + 1.4, 16, 2.4, 'm_dark')
        m.box(-q / 2, 0, .7, q / 2, 1.4, 2.4, 'm_dark'); m.box(-q / 2, 14.6, .7, q / 2, 16, 2.4, 'm_dark')
        prop(f'window_diag_{k}', '모서리 창', m, light=7 if k == 'lit' else 0)


def interior():
    cs = ['#c8483c', '#e0a63a', '#3a7fae', '#3f9a66', '#d9d4c2', '#8c5aa0', '#e07a3c', '#4aa7a8']
    for v in range(2):
        t = Tex(32, c='#b9bfbe')
        for r, y in enumerate((1, 11, 21)):
            t.r(0, y, 32, 8, '#5d6567'); x = 1; i = r * 3 + v * 2
            while x < 30:
                w = (4, 3, 5, 4)[(i + r) % 4]; h = (6, 7, 5, 7)[(i + v) % 4]; c = cs[i % 8]
                if x + w > 31: break
                t.r(x, y + 8 - h, w - 1, h, c); t.r(x, y + 8 - h, w - 1, 1, lum(c, .3)); t.r(x, y + 5, w - 1, 1, lum(c, -.25)); x += w; i += 1
            t.r(0, y + 8, 32, 2, '#e4e8e6'); t.r(1, y + 8, 5, 1, '#d5503f')
        t.save(f'block/shelf_{v}')
        m = Model('m_white'); m.box(0, 0, 3, 16, 16, 13, f'shelf_{v}', fit=True, over={'up': 'm_white', 'down': 'm_white', 'east': 'm_white', 'west': 'm_white'}, emit=4)
        prop(f'shelf_{v}', '매대', m, [(0, 0, 3, 16, 16, 13)])
    t = Tex(32, c='#dfeeee')
    for r, y in enumerate((2, 12, 22)):
        for i in range(7): c = cs[(i // 2 + r * 2) % 8]; t.r(2 + i * 4, y + 1, 3, 7, c); t.r(3 + i * 4, y - 1, 1, 2, lum(c, .4)); t.r(2 + i * 4, y + 1, 1, 7, lum(c, .3))
        t.r(0, y + 8, 32, 1, '#9fb3b3')
    t.r(0, 0, 1, 32, '#5f6a6c'); t.r(31, 0, 1, 32, '#5f6a6c'); t.save('block/fridge')
    m = Model('m_white'); m.box(0, 0, 4, 16, 16, 16, 'm_white', over={'north': None}); m.box(0, 0, 3.9, 16, 16, 4, 'fridge', fit=True, faces=('north',), emit=13); prop('fridge', '음료 냉장고', m, light=9)
    m = Model('m_teal'); m.box(0, 0, 3, 16, 14, 13, 'm_teal'); m.box(0, 14, 2, 16, 16, 14, 'm_white'); m.box(5, 16, 6, 11, 21, 7, 'm_dark'); prop('counter', '계산대', m)


def trees():
    # 잎: 겹친 잎덩이 실루엣. 덩어리마다 위쪽 밝고 아래쪽 어둡다
    t = Tex(32, c='#000000', a=0)
    blobs = [(5, 6, 5), (14, 4, 5), (24, 6, 5), (29, 15, 4), (3, 16, 5), (11, 13, 6), (21, 14, 6), (7, 25, 6), (17, 24, 6), (27, 25, 5)]
    for x, y, r in blobs:
        for dx in (-32, 0, 32):
            for dy in (-32, 0, 32):
                X, Y = x + dx, y + dy
                t.poly([(X - r, Y), (X - r // 2, Y - r), (X + r // 2, Y - r), (X + r, Y), (X + r // 2, Y + r), (X - r // 2, Y + r)], '#2c4433')
    for x, y, r in blobs:
        r -= 1; t.poly([(x - r, y - 1), (x - r // 2, y - r), (x + r // 2, y - r), (x + r, y - 1), (x + r // 2, y + 2), (x - r // 2, y + 2)], '#43603f')
        t.poly([(x - r // 2 - 1, y - r + 2), (x - 1, y - r), (x + r // 2, y - r + 1), (x + 1, y - 1), (x - 2, y - 1)], '#5d7a50')
    t.save('block/leaves')
    m = Model('leaves')
    for R in (ry(0), ry(90), ry(45), ry(-45)): m.box(-4, -4, 7.99, 20, 20, 8.01, 'leaves', fit=True, R=R, o=(8, 8, 8), faces=('north', 'south'), shade='up')
    for a in (22.5, -22.5): m.box(-4, 7.99, -4, 20, 8.01, 20, 'leaves', fit=True, R=rx(a), o=(8, 8, 8), faces=('up', 'down')); m.box(-4, 7.99, -4, 20, 8.01, 20, 'leaves', fit=True, R=rz(a), o=(8, 8, 8), faces=('up', 'down'))
    m.ambient = False
    prop('leaves', '가로수 잎', m, solid=False, shape=[])
    m = Model('m_bark').oct(8, 8, 2.4, 0, 16, 'm_bark'); prop('trunk', '가로수 줄기', m, [(5, 0, 5, 11, 16, 11)])
    m = Model('m_bark').oct(8, 8, 2.4, 0, 16, 'm_bark'); m.box(1, 0, 1, 15, .8, 15, 'm_steel_d'); m.box(4, .8, 4, 12, .9, 12, 'm_soil', faces=('up',)); prop('trunk_base', '가로수 밑동', m, [(5, 0, 5, 11, 16, 11)])


def vehicles():
    """주차 차량. 앞(front)/뒤(rear) 두 블록으로 4.5m 를 채운다. 정면 북쪽."""
    def wheel(m, x, z, r=3.6):
        s = 1 if x > 8 else -1
        m.oct(r, z, r, x - 1.4, x + 1.4, 'm_rubber', axis='x'); m.oct(r, z, r * .58, x + s * 1.3 - .3, x + s * 1.3 + .3, 'm_steel', axis='x')

    for n, ko, c in (('white', '흰색', 'm_carwhite'), ('silver', '은색', 'm_carsilver'), ('blue', '남색', 'm_carblue')):
        g = 'm_glass'
        f = Model(c)   # 원점 블록 중심 = 앞바퀴 뒤쪽. z: -16(범퍼) ~ 20
        f.box(-6, 3, -13, 22, 9.2, 20, c); f.box(-5, 3.4, -15.6, 21, 7.6, -13, c, R=None)
        f.box(-5.4, 8.6, -13.6, 21.4, 10.6, 4, c, R=rx(-3.5), o=(8, 9.2, 4))
        f.box(-4.2, 2.2, -16, 20.2, 3.6, -12, 'm_dark')
        for x in (-5, 16.4): f.box(x, 6.2, -15.9, x + 4.6, 8, -13.5, 'g_white', emit=3)
        f.box(1, 5.6, -15.8, 15, 7.2, -15.4, 'm_black'); f.box(4.6, 3.7, -16, 11.4, 5.2, -15.5, 'm_white')
        f.box(-4, 0, 0, 20, .5, 12.4, g, R=rx(-57.5), o=(8, 0, 0)) if False else None
        # 앞유리: 보닛 끝에서 지붕까지
        f.at(rx(-58), (8, 10.4, 3.4)); f.box(-11.6, -.4, 0, 11.6, .4, 9.6, g); f.at()
        f.box(-3.4, 9.2, 8.2, 19.4, 17.9, 20, g); f.box(-3.2, 17.9, 7.8, 19.2, 18.9, 20, c)
        for x in (-3.9, 18.9): f.at(rx(-58), (x + .5, 10.2, 3)); f.box(-.6, -.5, 0, .6, .5, 10.2, c); f.at()
        f.box(-4, 9, 19, 20, 18.6, 20, c, faces=('east', 'west'))
        for x in (-8, 22): f.box(x, 10, 6, x + 2, 12.4, 8, c)
        for x in (-4.4, 20.4): wheel(f, x, -5.5)
        for x in (-6.05, 22.05): f.box(x - .02, 7.4, 12, x + .02, 8, 14.6, 'm_steel'); f.box(x - .02, 3.4, 6.3, x + .02, 9, 6.6, 'm_dark')
        prop(f'car_{n}_front', f'{ko} 승용차 앞', f, [(-6, 0, -14, 22, 14, 16)])
        r = Model(c)
        r.box(-6, 3, -12, 22, 9.2, 16, c); r.box(-5, 3.4, 16, 21, 8, 18.6, c)
        r.box(-5.4, 8.8, 5, 21.4, 10.8, 16.6, c); r.box(-3.4, 9.2, -12, 19.4, 17.9, .4, g); r.box(-3.2, 17.9, -12, 19.2, 18.9, .8, c)
        r.at(rx(52), (8, 10.4, 7.2)); r.box(-11.6, -.4, -10.4, 11.6, .4, 0, g); r.at()
        for x in (-3.9, 18.9): r.at(rx(52), (x + .5, 10.2, 7.8)); r.box(-.6, -.5, -11, .6, .5, 0, c); r.at()
        r.box(-4, 9, -9.5, 20, 18.4, -8.3, c, faces=('east', 'west'))
        for x in (-5, 16): r.box(x, 6, 16.4, x + 5, 8.4, 18.9, 'm_red', emit=2)
        r.box(-4.2, 2.2, 14, 20.2, 3.6, 19, 'm_dark'); r.box(4.6, 5, 18.4, 11.4, 6.6, 18.9, 'm_white')
        for x in (-4.4, 20.4): wheel(r, x, 7.5)
        for x in (-6.05, 22.05): r.box(x - .02, 3.4, -9.2, x + .02, 9, -8.9, 'm_dark')
        prop(f'car_{n}_rear', f'{ko} 승용차 뒤', r, [(-6, 0, -12, 22, 14, 18)])

    # 1톤 탑차
    c = 'm_white'
    f = Model(c); f.box(-7, 5, -13, 23, 13, 10, c); f.box(-6, 4, -14, 22, 7, -13, 'm_dark'); f.at(rx(-14), (8, 13, -12.6)); f.box(-13.6, 0, -.2, 13.6, 11.6, .6, 'm_glass'); f.at()
    f.box(-7, 13, -9.6, 23, 24, 10, c); f.box(-7.1, 14, -6, 23.1, 21, 5, 'm_glass', faces=('east', 'west')); f.box(-6, 24, -9, 22, 25.4, 10, c)
    for x in (-6, 17): f.box(x, 8, -13.4, x + 5, 10.6, -12.9, 'g_white', emit=3)
    f.box(4, 5, -14.4, 12, 6.8, -13.9, 'm_white'); f.box(-4, 3, 10, 20, 6, 32, 'm_dark')
    for x in (-5, 21): wheel(f, x, -4, 3.8)
    prop('truck_front', '1톤 탑차 앞', f, [(-7, 0, -13, 23, 16, 12)])
    r = Model(c); r.box(-9, 7, -15, 25, 32, 30, 'm_cream'); r.box(-4, 3.5, -15, 20, 7, 29, 'm_dark')
    for y in (12, 19, 26): r.box(-9.1, y, -15.1, 25.1, y + .6, 30.1, 'm_plastic')
    for x in (-5, 21): wheel(r, x, 16, 3.8)
    r.box(-8, 3, 29.6, 24, 6, 30.4, 'm_dark')
    for x in (-8, 21): r.box(x, 4, 30.3, x + 3, 5.4, 30.7, 'm_red', emit=2)
    prop('truck_rear', '1톤 탑차 적재함', r, [(-9, 0, -15, 25, 32, 30)])

    # 배달 스쿠터
    m = Model('m_white')
    for z in (-3, 17): m.oct(2.7, z, 2.7, 7, 9, 'm_rubber', axis='x'); m.oct(2.7, z, 1.4, 6.8, 9.2, 'm_steel', axis='x')
    m.box(5.6, 2.6, 1, 10.4, 4, 9, 'm_dark'); m.box(5.2, 4, 8, 10.8, 9, 18, 'm_white'); m.box(5.4, 9, 7.6, 10.6, 10.4, 18, 'm_black')
    m.box(5.6, 2, -2, 10.4, 12.6, .4, 'm_white', R=rx(-16), o=(8, 3, 0)); m.box(7.2, 3, -4, 8.8, 14, -2.4, 'm_steel_d', R=rx(-16), o=(8, 3, -3)); m.box(3, 13.4, .4, 13, 14.4, 1.4, 'm_dark'); m.oct(8, 12, 1.4, -2.6, -.9, 'g_white', axis='z', emit=4)
    m.box(4, 11, 11, 12, 18.4, 19, 'm_orange'); m.box(3.8, 17, 10.8, 12.2, 18.6, 19.2, 'm_dark')
    prop('scooter', '배달 스쿠터', m, [(5, 0, -3, 11, 14, 19)])


def rift():
    """침식 결정: 육각기둥 + 육각뿔 끝. 면마다 밝기가 다른 큰 색면으로 결을 만든다."""
    tones = ('#c9f6f1', '#8fe3e0', '#5cc6cb', '#3ca3b0', '#6fd3d6', '#a9efe9')
    for i, c in enumerate(tones):
        t = Tex(16, 32, c); t.poly([(0, 31), (0, 14), (9, 31)], lum(c, -.16)); t.poly([(15, 0), (15, 12), (6, 0)], lum(c, .30)); t.r(0, 0, 1, 32, '#e6fffb'); t.save(f'block/crystal_{i}')
        s = 64; im = Image.new('RGBA', (s, s), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.polygon([(0, s), (s // 2, 0), (s, s)], fill=rgb(c)); d.polygon([(0, s), (s // 2, 0), (s // 2, s)], fill=lum(c, .22))
        x = Tex(s); x.im = im; x.save(f'block/crystal_tip_{i}')

    def crystal(m, R, base, r, h, tip, seed=0):
        """base: 밑면 중심. r: 육각형 변 길이."""
        ap = r * math.sqrt(3) / 2
        for k in range(6):
            Q = R @ ry(60 * k)
            mid = np.array(base) + R @ np.array([0, h / 2, 0])
            m.at(Q, mid); m.box(-r / 2, -h / 2, -ap - .01, r / 2, h / 2, -ap, f'crystal_{(k + seed) % 6}', fit=True, faces=('north',), emit=11)
            sl = math.hypot(tip, ap); a = math.degrees(math.atan2(ap, tip))
            top = np.array(base) + Q @ np.array([0, h, -ap])
            m.at(Q @ rx(a), top); m.box(-r / 2, 0, -.01, r / 2, sl, 0, f'crystal_tip_{(k + seed) % 6}', fit=True, faces=('north', 'south'), emit=13)
        m.at()

    def rot(tilt, yaw): return ry(yaw) @ rx(tilt)
    m = Model('crystal_1'); crystal(m, rot(6, 20), (8, -3, 8), 7, 22, 10); crystal(m, rot(24, 100), (11, -2, 9), 4.4, 14, 7, 2); crystal(m, rot(28, 230), (4, -2, 10), 4.6, 12, 7, 3); crystal(m, rot(38, 320), (8, -1, 4), 3, 8, 5, 1); crystal(m, rot(42, 165), (9, -1, 12), 2.8, 7, 4.6, 4)
    prop('crystal_large', '침식 결정(대)', m, [(1, 0, 1, 15, 16, 15)], light=13)
    m = Model('crystal_1'); crystal(m, rot(8, 200), (8, -2, 8), 4.4, 14, 7); crystal(m, rot(30, 40), (10, -2, 7), 3, 9, 5, 2); crystal(m, rot(34, 150), (6, -2, 9), 2.8, 8, 4.4, 4)
    prop('crystal_small', '침식 결정(소)', m, [(3, 0, 3, 13, 14, 13)], light=10)
    # 벽에서 바깥(북)으로 자란 결정
    m = Model('crystal_1')
    for a, y, b, r, h, tp, s in ((-52, 0, (8, 6, 16), 6.4, 20, 9, 0), (-34, 35, (12, 8, 16), 4.4, 15, 7, 2), (-40, -42, (3, 5, 16), 4.6, 14, 7, 3), (-80, 20, (10, 0, 16), 3.2, 11, 5, 1), (-78, -28, (4, 0, 16), 3, 9, 5, 4)):
        crystal(m, ry(y) @ rx(a), b, r, h, tp, s)
    prop('crystal_wall', '침식 결정(벽)', m, [(2, 2, 2, 14, 16, 16)], light=13)

    # 떠오른 콘크리트 조각
    for i, (w, h, d, e) in enumerate(((13, 11, 12, (20, 32, 14)), (7, 6, 7, (38, 12, 30)), (4, 4, 4, (15, 50, 24)))):
        m = Model('concrete').at(rz(e[2]) @ ry(e[1]) @ rx(e[0]), (8, 8, 8)); m.box(-w / 2, -h / 2, -d / 2, w / 2, h / 2, d / 2, 'concrete'); m.box(-w * .3, -h / 2 - 1.2, -d * .3, w * .34, -h / 2, d * .3, 'concrete_dark')
        m.box(-w * .2, -h / 2 - 1.3, -d * .2, w * .2, -h / 2 - 1.2, d * .2, 'g_cyan', faces=('down',), emit=12); m.at()
        prop(f'debris_{i}', '떠오른 파편', m, [(3, 3, 3, 13, 13, 13)] if i == 0 else [], solid=i == 0, light=3)
    # 솟은 도로판
    m = Model('asphalt').at(rz(16) @ rx(12), (8, 1, 8)); m.box(-9, -9, -9, 9, 2, 9, 'void_rock', over={'up': 'asphalt'}); m.at(); prop('road_slab', '들린 도로판', m, [(0, 0, 0, 16, 6, 16)])


def make():
    marks(); poles(); street(); facade(); interior(); trees(); vehicles(); rift()
