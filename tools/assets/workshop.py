"""시장 골목 공방: 마력 모루, 작업대, 벽 선반, 걸어 둔 방호복, 공구판, 갓 전등과 재료 그림. 벽에 붙는 것은 등이 남쪽(z=16)."""
import random
from kit import *
from hud import V
from weapons import W, A, D, K, S, C, G
from render import shot
import shop

BLUR = {'texture': {'blur': True}}
CYAN = ('#123a48', '#1f7f92', '#3fc4d4', '#a8f2f4')


def textures():
    # 모루의 돌쇠: 위가 밝은 큰 면, 아래쪽은 한 단 어둡게
    for n, c in (('ws_iron', '#4b5560'), ('ws_iron_d', '#333b45'), ('ws_face', '#8d979f')):
        t = Tex(16, c=c); t.r(0, 0, 16, 2, lum(c, .16)); t.r(0, 2, 16, 5, lum(c, .05)); t.r(0, 12, 16, 4, lum(c, -.16)); t.save(f'block/{n}')
    def rune(n, w, h, *paths):
        t = Tex(w, h, (0, 0, 0, 0))
        for p in paths: t.d.line(p, fill=rgb(CYAN[1]), width=3)
        for p in paths: t.d.line(p, fill=rgb(CYAN[3]), width=1)
        t.save(f'block/{n}')
    rune('ws_rune', 32, 32, [(4, 4), (27, 4)], [(5, 4), (5, 9), (11, 14), (11, 21), (5, 27), (5, 29)], [(26, 4), (26, 9), (20, 14), (20, 21), (26, 27), (26, 29)], [(15, 9), (15, 29)], [(12, 8), (18, 8)])
    rune('ws_rune_s', 16, 16, [(3, 3), (12, 3), (12, 12), (3, 12), (3, 3)], [(7, 6), (7, 9)])
    t = Tex(32, c='#30363d')      # 바닥 철판: 줄무늬 미끄럼 방지
    for y in range(3, 30, 6):
        for x in range(3 + y // 6 % 2 * 4, 28, 8): t.r(x, y, 4, 1, '#454d55')
    t.r(0, 0, 32, 1, '#4d565e'); t.r(0, 0, 1, 32, '#4d565e'); t.r(0, 31, 32, 1, '#1f2429'); t.r(31, 0, 1, 32, '#1f2429'); t.save('block/ws_plate')
    t = Tex(16, c='#67717a'); t.r(0, 0, 16, 3, '#77828b'); t.r(0, 13, 16, 3, '#57606a'); t.save('block/ws_steel')
    t = Tex(32, c='#9a7f58')      # 공구판
    for y in range(3, 32, 5):
        for x in range(3, 32, 5): t.r(x, y, 1, 1, '#6b5638')
    t.r(0, 0, 32, 1, '#b2956a'); t.r(0, 31, 32, 1, '#6b5638'); t.save('block/ws_peg')
    t = Tex(32, 24, '#0d2a2c')      # 브라운관: 표와 막대
    for i, w in enumerate((18, 11, 15, 8, 13)): t.r(3, 3 + i * 4, 2, 2, '#49c9b4'); t.r(7, 3 + i * 4, w, 1, '#2f9a8c')
    t.d.line([(20, 20), (23, 14), (26, 17), (29, 9)], fill=rgb('#8ff0d8')); t.save('block/ws_crt')
    for n, c in (('cyan', CYAN), ('violet', ('#2c1d4a', '#6c48b8', '#a684ec', '#e6d8ff')), ('lime', ('#26380f', '#6e9a28', '#b4dc4c', '#f0fbb4'))):
        t = Tex(16, c='#3a424b'); t.r(0, 0, 16, 1, '#5a6570'); t.r(0, 0, 1, 16, '#5a6570'); t.r(3, 3, 10, 10, c[0]); t.r(4, 4, 8, 8, c[1]); t.r(5, 5, 6, 6, c[2]); t.r(7, 7, 2, 2, c[3])
        for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)): t.r(x, y, 2, 2, '#8a959e')
        t.save(f'block/ws_cube_{n}')
    t = Tex(16, c='#9a7246'); t.r(0, 0, 16, 2, '#b08654'); t.r(7, 0, 3, 16, '#c9a672'); t.r(0, 14, 16, 2, '#7d5a36'); t.save('block/ws_card')
    t = Tex(16, c='#6f7a52'); t.r(0, 0, 16, 2, '#87946a'); t.r(0, 13, 16, 3, '#565f3e'); t.save('block/ws_olive')
    for n, a, b in (('ws_jar_g', '#5d8a48', '#8fb86a'), ('ws_jar_o', '#a8652e', '#d6954e')):
        t = Tex(8, c=a); t.r(1, 1, 3, 2, b); t.r(4, 4, 3, 2, b); t.r(0, 6, 3, 2, lum(a, -.2)); t.save(f'block/{n}')
    t = Tex(16, c='#d9d2bd'); t.r(0, 0, 16, 1, '#a39c88')
    for y, w in ((3, 11), (6, 9), (8, 11), (10, 7)): t.r(2, y, w, 1, '#6b6a66')
    t.save('block/ws_note')


def anvil(m):
    """뿔은 서쪽, 옆면의 마력 홈이 앞을 본다."""
    I, Dk, F = 'ws_iron', 'ws_iron_d', 'ws_face'; z0, z1 = 3, 13
    m.box(-9, 0, -3, 25, .8, 19, 'ws_plate', fit=True)
    m.box(-4, .8, 1, 20, 4, 15, Dk); m.box(-2.6, 4, 2, 18.6, 6, 14, I)
    m.box(.6, 6, 3.4, 15.4, 8.4, 12.6, I); m.box(2, 8.4, 4, 14, 12.4, 12, Dk); m.box(.2, 12.4, 3, 15.8, 14.6, 13, I)
    m.box(-4, 14.6, 2, 21, 19.4, 14, I); m.box(-4, 19.4, 2, 21, 20.4, 14, F)
    for i, (w, h) in enumerate(((5, 4), (3.6, 3), (2.2, 2), (1, 1.1))): m.box(-7 - i * 3, 19.8 - h, 8 - w, -4 - i * 3, 19.8, 8 + w, F if i > 1 else I)
    m.box(21, 16.6, 3, 27, 20.2, 13, I); m.box(21, 20.1, 3, 27, 20.4, 13, F); m.box(23.6, 20.3, 7, 25.4, 20.5, 9, 'm_black')
    for x in (-4.4, 17.6):
        for z in (.6, 12.6): m.box(x, .8, z, x + 2.8, 4.6, z + 2.8, 'ws_steel')
    for s, f in ((1, 'north'), (-1, 'south')):      # 앞뒤의 홈
        z = 1.94 if s > 0 else 14.06
        q = lambda d: 8 - s * d      # 가운데에서 잰 깊이
        m.box(1, 12, q(4), 15, 14.8, q(6.2), Dk); m.box(3.4, 7.6, q(3.6), 12.6, 12.4, q(6.1), Dk); m.box(1, 4.2, q(4), 15, 8, q(6.2), Dk)
        m.box(1.4, 4.6, q(6.1), 14.6, 14.6, q(6.24), 'ws_rune', emit=15, fit=True, faces=(f,))
        m.box(-1.6, 1.2, .95 if s > 0 else 15.0, .8, 3.6, 1 if s > 0 else 15.05, 'ws_rune_s', emit=15, fit=True, faces=(f,)); m.box(15.2, 1.2, .95 if s > 0 else 15.0, 17.6, 3.6, 1 if s > 0 else 15.05, 'ws_rune_s', emit=15, fit=True, faces=(f,))
        m.box(-3, 17, z - .03, 20, 17.6, z + .03, 'g_cyan', emit=15, faces=(f,))
    m.box(3, 20.42, 4.6, 13, 20.5, 11.4, 'ws_rune_s', emit=15, fit=True, faces=('up',))
    return m


def hammer(m):
    """모루 위에 떠 있는 마력 망치. 머리가 왼아래."""
    m.at(t=(-6, 9, 0)); R = rz(-132); o = (8, 8, 8); b = lambda *a, **k: m.box(*a, R=R, o=o, **k)
    b(7, -3, 7.2, 9, 8, 8.8, 'm_black'); b(7.2, 8, 7.4, 8.8, 13, 8.6, 'm_copper'); b(6.6, 12.4, 7, 9.4, 13.4, 9, 'ws_steel')
    b(3.4, 13.2, 5.6, 12.6, 18.4, 10.4, 'ws_iron'); b(2.2, 12.8, 5.2, 4, 18.8, 10.8, 'ws_face'); b(12, 12.8, 5.2, 13.8, 18.8, 10.8, 'ws_face')
    b(4.6, 15, 5.5, 11.4, 16.6, 10.5, 'g_cyan', emit=15); b(6.7, -4, 6.9, 9.3, -2.8, 9.1, 'ws_steel'); b(7.6, 0, 7.1, 8.4, 7, 7.2, 'g_cyan', emit=15, faces=('north',))
    m.at(); return m


def cube_(m, x, y, z, s, t): m.box(x, y, z, x + s, y + s, z + s, t, fit=True, emit=9)


def jar(m, x, y, z, t):
    m.oct(x, z, 1.7, y, y + 4, t); m.oct(x, z, 1.85, y + 4, y + 4.8, 'ws_steel'); m.box(x - 1.9, y + .4, z - 1.9, x + 1.9, y + 4.6, z + 1.9, 'glass_clear', fit=True)


def crate(m, x, y, z, w, h, d, t):
    m.box(x, y, z, x + w, y + h, z + d, t, fit=True); m.box(x - .15, y + h - .9, z - .15, x + w + .15, y + h, z + d + .15, t); m.box(x + w / 2 - .7, y + h * .45, z - .25, x + w / 2 + .7, y + h * .7, z, 'ws_steel')


def blocks_():
    prop('ws_anvil', '마력 모루', anvil(Model('ws_iron')), [(0, 0, 1, 16, 20, 15)], light=11)
    prop('ws_hammer', '마력 망치', hammer(Model('ws_iron')), [(0, 0, 1, 16, 14, 15)], light=7, solid=False)
    # 작업대 한 칸. 아래 선반까지 같고 위와 아래의 물건만 다르다
    def bench():
        m = Model('ws_steel'); m.box(0, 13, 1, 16, 14.6, 16, 'ws_steel'); m.box(0, 11.6, 1.6, 16, 13, 2.6, 'm_steel_d'); m.box(0, 3.4, 3, 16, 4.2, 15.6, 'ws_steel')
        for z in (2, 14): m.box(0, 0, z, 1.6, 13, z + 1.6, 'm_steel_d')
        return m
    S0 = [(0, 11, 1, 16, 15, 16), (0, 0, 3, 16, 5, 16)]
    m = bench(); crate(m, 3, 4.2, 5, 11, 5.6, 8, 'ws_card'); m.box(4, 14.6, 5, 10, 15, 9, 'ws_note', fit=True, R=ry(14)); m.oct(12.5, 6, 1, 14.6, 17, 'm_orange'); prop('ws_bench', '작업대', m, S0)
    m = bench(); crate(m, 2.6, 4.2, 4.6, 11.5, 4.6, 8, 'ws_olive')      # 전동 드릴
    m.box(6, 14.6, 5.4, 11, 16.6, 9.6, 'm_black'); m.box(7.4, 16.4, 6.4, 9.6, 20.4, 8.8, 'm_black', R=rz(-8)); m.box(3.4, 19.6, 6, 12.4, 23, 9.2, 'ws_steel'); m.box(4, 20.4, 5.9, 11, 21.6, 9.3, 'm_orange'); m.oct(21.3, 7.6, 1.1, 1, 3.4, 'm_black', axis='x'); m.oct(21.3, 7.6, .4, -3, 1, 'ws_face', axis='x'); prop('ws_bench_drill', '드릴이 놓인 작업대', m, S0)
    m = bench()      # 단말기
    m.box(2.2, 14.6, 5, 13.8, 17.4, 15, 'm_cream'); m.box(3, 15.2, 4.9, 7, 16, 5, 'm_dark', faces=('north',)); m.box(11.6, 15.4, 4.9, 12.4, 16, 5, 'g_green', emit=15, faces=('north',)); m.box(2.6, 18, 6, 13.4, 27, 10, 'm_cream'); m.box(4, 18.8, 10, 12, 26, 15.4, 'm_cream'); m.box(6, 17.4, 7, 10, 18, 12, 'm_dark')
    m.box(3.5, 19, 5.9, 12.5, 26, 6, 'ws_crt', fit=True, emit=12, faces=('north',)); m.box(3, 14.6, 1.6, 12.4, 15.3, 4.4, 'm_cream')
    for i in range(7): m.box(3.5 + i * 1.22, 15.3, 2, 4.4 + i * 1.22, 15.6, 4, 'm_white')
    crate(m, 4, 4.2, 5, 9, 5, 8, 'ws_card'); prop('ws_bench_crt', '단말기가 놓인 작업대', m, S0, light=7)
    m = bench(); m.box(4, 14.6, 4, 6, 15.4, 13, 'ws_face', R=ry(24)); m.box(9, 14.6, 5, 10, 15.4, 13, 'm_orange', R=ry(-30)); m.box(9.4, 14.6, 11, 13, 17, 14.4, 'ws_iron'); cube_(m, 3, 14.6, 10.5, 4, 'ws_cube_cyan'); crate(m, 1.8, 4.2, 5, 5.6, 4.4, 8, 'ws_olive'); crate(m, 8.6, 4.2, 5, 5.8, 6, 8, 'ws_card'); prop('ws_bench_tool', '공구가 놓인 작업대', m, S0, light=3)
    # 벽 선반: 한 칸에 두 단
    def shelf():
        m = Model('ws_steel')
        for y in (1, 11): m.box(0, y, 8, 16, y + .9, 16, 'ws_steel'); [m.box(x, y - 2.6, 9 + 0, x + .8, y, 16, 'm_steel_d', R=rx(0)) for x in (1, 14)]
        return m
    m = shelf(); cube_(m, 1, 11.9, 9.4, 5, 'ws_cube_cyan'); cube_(m, 7, 11.9, 9.8, 5.4, 'ws_cube_cyan'); cube_(m, 1, 1.9, 9.6, 3.6, 'ws_cube_violet'); cube_(m, 5.6, 1.9, 9.6, 3.6, 'ws_cube_violet'); cube_(m, 10.4, 1.9, 9.6, 3.6, 'ws_cube_cyan'); prop('ws_shelf_a', '코어 선반', m, [(0, 0, 8, 16, 2, 16)], light=8, solid=False)
    m = shelf(); cube_(m, 1, 11.9, 9.6, 4.2, 'ws_cube_lime'); crate(m, 6.4, 11.9, 9, 8, 4, 6, 'ws_olive'); crate(m, .8, 1.9, 9.4, 5, 3.4, 5.6, 'ws_card'); crate(m, 6.6, 1.9, 9.4, 3.4, 4.6, 5.6, 'ws_card'); jar(m, 12.8, 1.9, 12, 'ws_jar_g'); prop('ws_shelf_b', '부품 선반', m, [(0, 0, 8, 16, 2, 16)], light=4, solid=False)
    m = shelf(); jar(m, 2.6, 11.9, 12, 'ws_jar_g'); jar(m, 7, 11.9, 12, 'ws_jar_o'); crate(m, 10, 11.9, 9.4, 5, 3.6, 5.6, 'ws_olive'); jar(m, 2.6, 1.9, 12, 'ws_jar_o'); crate(m, 5.8, 1.9, 9.4, 8.6, 4.2, 5.6, 'ws_card'); prop('ws_shelf_c', '유리병 선반', m, [(0, 0, 8, 16, 2, 16)], solid=False)
    # 걸어 둔 방호복: 가슴판 둘, 배 세 단, 어깨, 옆 벨트
    for n, a, b, pad in (('ws_vest_a', 'ws_iron', 'ws_iron_d', 'm_copper'), ('ws_vest_b', 'w', 'ws_iron', 'm_bronze')):
        a = 'ws_face' if a == 'w' else a; m = Model('ws_iron'); m.box(7.4, 20, 11, 8.6, 21.4, 16, 'ws_steel'); m.box(2, 18.6, 12.6, 14, 19.6, 13.8, 'm_wood')
        m.box(2, 4, 12, 14, 17, 15, 'm_dark')
        for s in (-1, 1):
            x = lambda u: 8 + s * u
            m.box(x(.3), 10.4, 10, x(5.6), 16.6, 12.4, a, R=rz(s * 3)); m.box(x(1), 11.6, 9.7, x(4.6), 12.4, 10.2, b); m.box(x(3), 16, 10.6, x(5.6), 19.6, 14.6, b); m.box(x(5.4), 14.2, 10.2, x(9.2), 19, 15.4, a, R=rz(-s * 14)); m.box(x(5.8), 14.4, 9.9, x(8.8), 15.3, 15.6, pad, R=rz(-s * 14))
            m.box(x(6), 4.6, 11.4, x(7), 10.6, 15, b); m.box(x(5.8), 8, 11.2, x(7.2), 9, 15.2, pad); m.box(x(1), 1, 11.4, x(5), 4.2, 14, b, R=rz(s * 6))
        for i in range(3): m.box(3.4 + i * .5, 8.2 - i * 2.2, 10.5 + i * .2, 12.6 - i * .5, 10 - i * 2.2, 12.4, a if i % 2 else b)
        m.box(7, 12.6, 9.4, 9, 14.8, 10.2, 'g_cyan' if n[-1] == 'b' else pad, emit=12 if n[-1] == 'b' else 0); prop(n, '걸어 둔 방호복', m, [(1, 1, 10, 15, 20, 16)], solid=False, light=3 if n[-1] == 'b' else 0)
    # 공구판 두 칸 너비: 스패너, 망치, 펜치, 톱
    m = Model('ws_peg'); m.box(-8, 1, 15, 24, 15, 15.8, 'ws_peg', fit=True)
    for i, h in enumerate((9.6, 8.2, 7)): x = -6 + i * 2.6; m.box(x, 13 - h, 14.2, x + 1, 13, 15, 'ws_face'); m.box(x - .6, 12.2, 14.1, x + 1.6, 14, 15, 'ws_face'); m.box(x + .1, 13, 14, x + .9, 14.1, 15, 'ws_peg')
    for i, c in enumerate(('m_red', 'm_orange')): x = 3 + i * 4; m.box(x, 3, 14, x + 1, 12, 15, 'm_wood'); m.box(x - 1.2, 11.6, 13.6, x + 2.2, 13.6, 15, 'ws_iron'); m.box(x - .1, 3, 13.9, x + 1.1, 6, 15, c)
    for s in (-1, 1): m.box(12.4 - .5, 3, 14, 12.4 + .5, 9, 15, 'm_red', R=rz(s * 12), o=(12.4, 9, 14.5)); m.box(12.4 - .5, 9, 14, 12.4 + .5, 12.6, 15, 'ws_face', R=rz(-s * 8), o=(12.4, 9, 14.5))
    m.box(16, 9.6, 14.2, 22.6, 12.4, 14.8, 'ws_face', R=rz(-6)); m.box(20.6, 8.4, 14, 23.2, 12.6, 15, 'm_wood', R=rz(-6)); m.box(16, 3, 14.2, 22, 4, 15, 'ws_face'); m.box(16, 5.6, 14.2, 21, 6.6, 15, 'ws_face'); prop('ws_pegboard', '공구판', m, [], solid=False)
    # 갓 전등: 천장에서 내려온 줄 끝
    m = Model('m_dark'); m.box(7.7, 9, 7.7, 8.3, 16, 8.3, 'm_black'); m.oct(8, 8, 1.3, 7, 9.4, 'm_black'); m.oct(8, 8, 3, 5.6, 7.2, 'ws_iron'); m.oct(8, 8, 5.2, 4.4, 5.7, 'ws_iron'); m.oct(8, 8, 7, 3.4, 4.5, 'ws_iron'); m.oct(8, 8, 5.6, 3, 3.5, 'g_warm', emit=15); m.oct(8, 8, 1.8, 1.4, 3.2, 'g_warm', emit=15); prop('ws_lamp', '갓 전등', m, [], light=15, solid=False)
    m = Model('ws_steel'); m.box(.6, 0, 4, 15.4, 15.6, 16, 'ws_steel')      # 부품 서랍
    for r in range(4):
        for c in range(3): x, y = 1.4 + c * 4.5, .8 + r * 3.7; m.box(x, y, 3.5, x + 4.1, y + 3.2, 4, 'ws_iron'); m.box(x + 1.2, y + 1.9, 3.1, x + 2.9, y + 2.4, 3.6, 'ws_face'); m.box(x + .8, y + .5, 3.45, x + 3.3, y + 1.4, 3.5, 'ws_note', fit=True, faces=('north',))
    prop('ws_drawers', '부품 서랍', m, [(0, 0, 4, 16, 16, 16)])
    # 말아 올린 셔터와 문틀
    m = Model('m_iron'); m.oct(8, 8, 5, 0, 16, 'shutter', axis='x'); m.box(0, 13, 2, 16, 16, 14, 'm_iron_d'); m.box(0, 1.6, 6.4, 16, 3.4, 9.6, 'm_iron_d'); prop('ws_roller', '말아 올린 셔터', m, [(0, 2, 2, 16, 16, 14)])
    m = Model('m_iron'); m.box(3, 0, 2, 13, 16, 4, 'iron_rust'); m.box(3, 0, 12, 13, 16, 14, 'iron_rust'); m.box(7, 0, 4, 9, 16, 12, 'm_iron_d'); prop('ws_post', '녹슨 문틀', m, [(3, 0, 2, 13, 16, 14)])
    m = Model('m_iron'); m.box(0, 12, 3, 16, 14, 13, 'iron_rust'); m.box(0, 2, 3, 16, 4, 13, 'iron_rust'); m.box(0, 4, 7, 16, 12, 9, 'm_iron_d'); prop('ws_beam', '녹슨 들보', m, [(0, 2, 3, 16, 14, 13)])
    t = Tex(64, 32, '#26323a'); t.r(0, 0, 64, 1, '#46565f'); t.r(0, 30, 64, 2, '#c8803a'); t.text('골목 공방', 32, 15, font('Galmuri11', 12), '#f2e2c0', 0); t.save('block/sign_workshop')
    m = Model('m_iron_d'); m.box(-12, 0, 13.6, 28, 16, 15.8, 'm_iron_d', over={'north': None}); m.box(-12, 0, 13.5, 28, 16, 13.7, 'sign_workshop', fit=True, emit=8, faces=('north',)); prop('sign_workshop', '공방 간판', m, [], light=6, solid=False)
    m = Model('ws_note'); m.box(4, 2, 15.6, 11, 13, 15.8, 'ws_note', fit=True); m.box(11.6, 6, 15.6, 15, 11, 15.8, 'ws_note', fit=True); prop('ws_notes', '벽에 붙인 종이', m, [], solid=False)


# ---------------------------------------------------------------- 재료 그림

def alloy():
    """회수 합금: 눌러 붙인 주괴 셋, 위가 좁다."""
    m = W()
    for x, y, z, a in ((0, 0, 0, 0), (10.6, 0, .6, -4), (5.4, 5.3, .8, 3)):
        R, o = ry(a), (x + 4.6, y, z + 8)
        m.b(x, y, z, x + 9.6, y + 1.8, z + 16, D, R=R, o=o); m.b(x + .5, y + 1.8, z + .6, x + 9.1, y + 3.6, z + 15.4, S, R=R, o=o); m.b(x + 1.1, y + 3.6, z + 1.2, x + 8.5, y + 5.2, z + 14.8, S, R=R, o=o); m.b(x + 2, y + 5.2, z + 2.4, x + 7.6, y + 5.4, z + 13.6, A, R=R, o=o); m.b(x + 3, y + 5.4, z + 6.4, x + 6.6, y + 5.5, z + 9.6, C, R=R, o=o)
    return m


def circuit():
    """회로 기판: 녹색 판, 금색 다리, 가운데 마력 칩."""
    m = W(); m.b(0, 0, 0, 16, 1, 16, 'ws_pcb'); m.b(4.6, 1, 4.6, 11.4, 2.2, 11.4, K); m.b(5.6, 2.2, 5.6, 10.4, 2.5, 10.4, G, emit=15)
    for i in range(5):
        for s in (0, 1): m.b(4.9 + i * 1.3, 1, 3.4 if s else 11.4, 5.5 + i * 1.3, 1.5, 4.6 if s else 12.6, C); m.b(3.4 if s else 11.4, 1, 4.9 + i * 1.3, 4.6 if s else 12.6, 1.5, 5.5 + i * 1.3, C)
    for x, z in ((1.2, 1.2), (13.2, 1.2), (1.2, 13.2)): m.b(x, 1, z, x + 1.6, 3.4, z + 1.6, S)
    m.b(12.8, 1, 12.6, 15, 2, 15, K); m.b(6, 1, 1, 10, 1.8, 2, D); m.b(1, 1, 6, 2, 1.8, 10, D)
    for i in range(7): m.b(2 + i * 1.8, -.1, -1.2, 3.1 + i * 1.8, .9, 0, C)
    return m


def crystal():
    """마력 결정: 금속 고리에 물린 큰 결정 하나."""
    m = shop.shards(1)
    for i in range(6): m.at(ry(60 * i), (8, 0, 8)); m.b(-1.6, -.4, -3.4, 1.6, 2, -2.2, D); m.b(-.6, 1.6, -3.2, .6, 4.2, -2.4, S, R=rx(-14)); m.b(-.3, .3, -3.5, .3, 1.3, -3.3, G, emit=15)
    m.at(); return m


VIEW = {'alloy': (305, 32, 0), 'circuit': (300, 48, 0), 'crystal': (280, 12, 14)}


def make():
    textures(); blocks_()
    t = Tex(16, c='#2c6a50'); t.r(0, 0, 16, 1, '#3f8a6a'); t.r(0, 15, 16, 1, '#1d4a38')
    for p in ([(1, 3), (4, 3), (4, 6)], [(14, 5), (11, 5)], [(2, 12), (5, 12), (5, 10)], [(12, 14), (12, 11)]): t.d.line(p, fill=rgb('#58a986'))
    t.save('item/ws_pcb')
    for n, f in (('alloy', alloy), ('circuit', circuit), ('crystal', crystal)):
        T = Tex(1); T.im = shot(f(), 576, 320, *VIEW[n][:2], roll=VIEW[n][2], pad=.08, glow=.35); T.save(f'gui/shop/{n}', BLUR)
    # 공방 표시: 모루
    v = V(); v.poly((8, 40), (40, 40), (40, 32), (118, 32), (118, 46), (96, 58), (84, 60), (84, 80), (100, 92), (100, 104), (34, 104), (34, 92), (50, 80), (50, 62), (28, 58)); v.save('workshop')


if __name__ == '__main__':
    import sys; textures(); blocks_(); make()
