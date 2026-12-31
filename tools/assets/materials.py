"""건물·도로 재질. 전부 손으로 배치한 덩어리 음영."""
from kit import *


def bricks(name, tones, mortar, bw=8, bh=4):
    t = Tex(16, c=mortar)
    order = [0, 1, 2, 0, 2, 0, 1, 0, 1, 2, 0, 1]
    i = 0
    for row in range(16 // bh):
        off = -bw // 2 if row % 2 else 0
        ids = {}
        for k in range(16 // bw + 1):
            x = off + k * bw
            key = x % 16
            if key not in ids:
                ids[key] = tones[order[i % len(order)]]; i += 1
            c = ids[key]
            t.r(x, row * bh, bw - 1, bh - 1, c)
            t.r(x, row * bh, bw - 1, 1, lum(c, .10))
            t.r(x, row * bh + bh - 2, bw - 1, 1, lum(c, -.12))
    t.save(f'block/{name}')


def make():
    # 도로: 거의 단색 + 넓은 덩어리 두 겹
    t = Tex(16, c='#373a3f')
    for x, y, w, h in ((1, 2, 6, 3), (9, 9, 5, 4), (3, 11, 4, 2)): t.r(x, y, w, h, '#3a3d42')
    for x, y, w, h in ((10, 3, 5, 3), (2, 7, 5, 2)): t.r(x, y, w, h, '#34373c')
    t.save('block/asphalt')
    t = Tex(16, c='#2f3237'); t.r(0, 0, 16, 1, '#35383d'); t.r(3, 5, 8, 5, '#2c2f34'); t.save('block/asphalt_patch')

    t = Tex(16, c='#8b8a86'); t.r(0, 0, 16, 5, '#908f8b'); t.r(0, 12, 16, 4, '#868581'); t.r(4, 3, 7, 4, '#93928e'); t.save('block/concrete')
    t = Tex(16, c='#8f8e8a'); t.r(0, 0, 16, 1, '#a19f9a'); t.r(0, 15, 16, 1, '#74736f'); t.r(15, 0, 1, 16, '#787773'); t.r(0, 1, 1, 14, '#989692')
    for x in (3, 11): t.r(x, 4, 2, 2, '#7b7a76'); t.r(x, 11, 2, 2, '#7b7a76')
    t.save('block/concrete_panel')
    t = Tex(16, c='#6c6b69'); t.r(0, 0, 16, 4, '#716f6d'); t.r(2, 8, 9, 4, '#676664'); t.save('block/concrete_dark')
    # 물 자국 난 콘크리트: 세로 띠
    t = Tex(16, c='#8b8a86'); t.r(3, 0, 3, 12, '#7f7e79'); t.r(4, 0, 1, 16, '#777671'); t.r(11, 0, 2, 9, '#82817c'); t.r(12, 0, 1, 13, '#7b7a75'); t.save('block/concrete_stain')

    bricks('brick_grey', ['#76767b', '#6f6f75', '#7d7d81'], '#5a5a60')
    bricks('brick_dark', ['#55565c', '#4f5056', '#5b5c62'], '#404147')
    bricks('brick_red', ['#7d4a3d', '#744338', '#865143'], '#56433d')
    bricks('brick_beige', ['#b3a48d', '#ab9c86', '#baac96'], '#8f8372')
    bricks('tile_white', ['#b9bcbd', '#b3b6b8', '#bfc1c1'], '#979b9e', 4, 4)
    bricks('tile_teal', ['#5d8683', '#577e7c', '#648e8a'], '#456563', 4, 4)

    t = Tex(16, c='#a39f97'); t.r(0, 0, 16, 6, '#a8a49c'); t.r(5, 9, 8, 4, '#9e9a92'); t.save('block/plaster')
    t = Tex(16, c='#c9c6bd'); t.r(0, 0, 16, 5, '#cecbc2'); t.save('block/plaster_white')
    # 보도블록 8px 두 장씩
    t = Tex(16, c='#6d6e6e')
    for i, (x, y) in enumerate(((0, 0), (8, 0), (0, 8), (8, 8))):
        c = ('#8d8d8b', '#868685', '#838382', '#8f8f8d')[i]
        t.r(x, y, 7, 7, c); t.r(x, y, 7, 1, lum(c, .10)); t.r(x, y + 6, 7, 1, lum(c, -.08))
    t.save('block/paving')
    for kind in ('dot', 'line'):
        t = Tex(16, c='#c39a35'); t.r(0, 15, 16, 1, '#94742a'); t.r(15, 0, 1, 16, '#94742a')
        if kind == 'dot':
            for x in (1, 5, 9, 12):
                for y in (1, 5, 9, 12): t.r(x, y, 2, 2, '#dcb450'); t.r(x, y + 2, 2, 1, '#a27f2c')
        else:
            for x in (1, 5, 9, 13): t.r(x, 1, 2, 13, '#dcb450'); t.r(x + 2, 1, 1, 13, '#a27f2c')
        t.save(f'block/tactile_{kind}')
    t = Tex(16, c='#9a9a98'); t.r(0, 0, 16, 2, '#aeaeab'); t.r(0, 14, 16, 2, '#7c7c7b'); t.r(15, 0, 1, 16, '#717170'); t.save('block/curb')
    t = Tex(16, c='#4c6a5b'); t.r(0, 0, 1, 16, '#476455'); t.r(1, 0, 1, 16, '#507060'); t.save('block/roof_green')
    t = Tex(16, c='#c9ccca'); t.r(0, 15, 16, 1, '#aeb2b1'); t.r(15, 0, 1, 16, '#aeb2b1'); t.r(1, 1, 8, 5, '#d1d4d2'); t.save('block/shop_floor')
    t = Tex(16, c='#6b4b34')
    for y in (0, 4, 8, 12): t.r(0, y, 16, 3, ('#75543b', '#6f4f37', '#7a583f', '#6c4c35')[y // 4]); t.r(0, y + 3, 16, 1, '#4e3626')
    t.save('block/wood_plank')
    # 침식: 검게 탄 단면
    t = Tex(16, c='#17181d'); t.r(1, 1, 7, 5, '#1f2127'); t.r(9, 6, 6, 5, '#1c1e24'); t.r(3, 10, 6, 4, '#121318'); t.save('block/void_rock')
    t = Tex(16, c='#17181d'); t.r(1, 1, 7, 5, '#1f2127')
    t.poly([(0, 11), (4, 9), (7, 12), (11, 8), (15, 10), (15, 12), (11, 10), (7, 14), (4, 11), (0, 13)], '#e8863a')
    t.poly([(4, 10), (7, 13), (11, 9), (11, 9), (7, 13)], '#ffd08a'); t.save('block/void_ember')

    # ---------- 소품용 단색 재질: 위쪽 밝은 띠, 아래쪽 어두운 띠 ----------
    pal = {
        'm_steel': '#8f959b', 'm_steel_d': '#5f656c', 'm_dark': '#2b2f35', 'm_black': '#1b1d21', 'm_white': '#d9dbda', 'm_cream': '#c8c5ba',
        'm_green': '#2f6b4f', 'm_yellow': '#d9a632', 'm_red': '#b8463e', 'm_orange': '#d07a35', 'm_blue': '#3a6a96', 'm_teal': '#2f8f92',
        'm_copper': '#b07a4a', 'm_card': '#a8814f', 'm_card_d': '#8c6a40', 'm_wood': '#7a5638', 'm_rubber': '#222428', 'm_glass': '#2c3b46',
        'm_ceramic': '#8a5a42', 'm_carwhite': '#c6cacb', 'm_carsilver': '#8d9499', 'm_carblue': '#3e566f', 'm_leaf': '#3f6b3a', 'm_leaf_d': '#2f5430', 'm_leaf_l': '#5a8747',
        'm_soil': '#4a3a2e', 'm_bark': '#5b4a3c', 'm_plastic': '#b9bdbd', 'm_concrete': '#96948f', 'm_mint': '#8fc7b8',
    }
    for n, c in pal.items():
        t = Tex(16, c=c); t.r(0, 0, 16, 4, lum(c, .07)); t.r(0, 12, 16, 4, lum(c, -.10)); t.save(f'block/{n}')
    glow = {'g_warm': ('#ffe3ab', '#fff4d8'), 'g_white': ('#eef6f4', '#ffffff'), 'g_red': ('#ff5a48', '#ffb09c'), 'g_green': ('#4fe08a', '#c4ffd9'), 'g_amber': ('#ffb13d', '#ffe3a3'),
            'g_cyan': ('#4fd6d8', '#c9fbf6'), 'g_ember': ('#f08a3c', '#ffd592')}
    for n, (a, b) in glow.items():
        t = Tex(16, c=a); t.r(3, 3, 10, 10, b); t.save(f'block/{n}')
    for n, c in (('g_red_off', '#3c1f1d'), ('g_amber_off', '#3d321c'), ('g_green_off', '#1a3326')):
        Tex(16, c=c).r(3, 3, 6, 4, lum(c, .10)).save(f'block/{n}')
    # 전주 하단 황흑 도색
    t = Tex(16, c='#d9a632')
    for k in range(-16, 32, 8): t.poly([(k, 15), (k + 3, 15), (k + 18, 0), (k + 15, 0)], '#1d1e21')
    t.save('block/hazard')

    # ---------- 유리 ----------
    t = Tex(32, c='#1d2831')
    t.r(0, 0, 32, 9, '#24323d'); t.poly([(20, 0), (31, 0), (31, 6), (12, 31), (2, 31)], '#2a3a46'); t.poly([(26, 0), (30, 0), (8, 31), (5, 31)], '#334653')
    t.save('block/window_dark')
    t = Tex(32, c='#dcbc8a'); t.r(0, 0, 32, 5, '#efdcb4'); t.r(0, 22, 32, 10, '#c6a272')
    t.r(0, 0, 6, 32, '#bfa07a'); t.r(2, 0, 1, 32, '#ad8d67'); t.r(5, 0, 1, 32, '#9c7e5c')   # 커튼 주름
    t.r(12, 3, 8, 2, '#fff6dc'); t.save('block/window_lit')
    t = Tex(32, c='#bcd3d6', a=38); t.poly([(18, 0), (25, 0), (6, 31), (0, 31), (0, 27)], (225, 242, 244, 66)); t.save('block/glass_clear')

    for n, ko in (('concrete', '콘크리트'), ('concrete_panel', '노출 콘크리트 패널'), ('concrete_dark', '짙은 콘크리트'), ('concrete_stain', '물 자국 콘크리트'),
                  ('brick_grey', '회색 벽돌'), ('brick_dark', '흑회색 벽돌'), ('brick_red', '적벽돌'), ('brick_beige', '베이지 벽돌'), ('tile_white', '백색 외장 타일'), ('tile_teal', '청록 외장 타일'),
                  ('plaster', '미장 벽'), ('plaster_white', '백색 미장 벽'), ('paving', '보도블록'), ('tactile_dot', '점형 점자블록'), ('tactile_line', '선형 점자블록'), ('curb', '화강석 경계석'),
                  ('roof_green', '옥상 방수 도장'), ('shop_floor', '매장 바닥 타일'), ('wood_plank', '목재 마감'), ('void_rock', '침식 암반'), ('void_ember', '잔불 침식 암반')):
        cube(n, ko, light=6 if n == 'void_ember' else 0)
    cube('asphalt', '아스팔트', h=14)
    cube('asphalt_patch', '덧댄 아스팔트', h=14)
    cube('light_panel', '매장 조명', tex='g_white', light=15)
