"""내 집: 장비 진열대와 방 안의 가구. 벽에 붙는 것은 등이 남쪽(z=16)이고 정면이 북쪽이다."""
from kit import *
import gear, weapons

WARM = '#f6dfae'


def wood(name, base, rows=4, size=32):
    """결이 길게 이어지는 나무판. 판마다 밝기가 한 단씩 다르고 점무늬는 쓰지 않는다."""
    t = Tex(size, c=base); h = size // rows
    for i in range(rows):
        c = lum(base, (.05, -.04, .0, -.08)[i % 4]); t.r(0, i * h, size, h, c); t.r(0, i * h + h - 1, size, 1, lum(base, -.24))
        x = (i * 13 + 5) % size; t.r(x, i * h + 2, size * 2 // 5, 1, lum(c, -.08)); t.r((x + 17) % size, i * h + h // 2 + 1, size // 3, 1, lum(c, .07))
    t.save(f'block/{name}')


def textures():
    # 마루: 긴 널을 엇갈려 깐다
    t = Tex(32, c='#8d6140')
    for i in range(4):
        c = ('#8f6341', '#855a3a', '#946846', '#8a5e3d')[i]; t.r(0, i * 8, 32, 8, c); t.r(0, i * 8 + 7, 32, 1, '#5e3d27'); x = (6, 22, 13, 29)[i]; t.r(x, i * 8, 1, 7, '#5e3d27'); t.r((x + 4) % 24, i * 8 + 2, 9, 1, lum(c, -.09)); t.r((x + 13) % 22, i * 8 + 5, 7, 1, lum(c, .08))
    t.save('block/hm_floor')
    W0 = '#c9c0b0'
    t = Tex(32, c=W0); t.save('block/hm_wall')
    t = Tex(32, c=W0); t.r(0, 0, 32, 7, '#5d4331'); t.r(0, 0, 32, 2, '#6f523c'); t.r(0, 6, 32, 1, '#412e21'); t.r(0, 7, 32, 2, lum(W0, -.13)); t.save('block/hm_wall_top')
    t = Tex(32, c=W0); t.r(0, 27, 32, 5, '#54402f'); t.r(0, 27, 32, 1, '#6a5240'); t.r(0, 25, 32, 2, lum(W0, -.07)); t.save('block/hm_wall_low')
    t = Tex(16, c='#d8d2c6'); t.save('block/hm_ceil')
    t = Tex(32, c='#a9a59b')      # 현관 타일
    for a in (0, 16): t.r(a, 0, 1, 32, '#85817a'); t.r(0, a, 32, 1, '#85817a')
    t.save('block/hm_tile')
    t = Tex(16, c='#dcd7ca')      # 부엌 타일
    for a in (0, 8): t.r(a, 0, 1, 16, '#b7b1a4'); t.r(0, a, 16, 1, '#b7b1a4')
    t.save('block/hm_ktile')
    wood('hm_wood', '#a9794f'); wood('hm_wood_d', '#7c5537'); wood('hm_ply', '#b6946a', 2)
    t = Tex(16, c='#3d434a'); t.r(0, 0, 16, 1, '#555c64'); t.r(0, 15, 16, 1, '#2a2f35'); t.save('block/hm_steel')
    t = Tex(8, 64, '#3a4047'); t.r(0, 0, 1, 64, '#565d65'); t.r(7, 0, 1, 64, '#292e33')
    for y in range(3, 64, 7): t.r(3, y, 2, 3, '#1b1f23')
    t.save('block/hm_post')
    t = Tex(32, 48, '#4a5057')      # 타공판: 간격이 고른 구멍
    for y in range(3, 48, 5):
        for x in range(2, 32, 5): t.r(x, y, 2, 2, '#2c3136')
    t.r(0, 0, 1, 48, '#596068'); t.r(31, 0, 1, 48, '#363b41'); t.save('block/hm_peg')
    t = Tex(32, c='#4b5158'); t.r(0, 0, 32, 1, '#666d75'); t.r(0, 0, 1, 32, '#5d646c'); t.r(31, 0, 1, 32, '#33383e'); t.r(0, 31, 32, 1, '#2c3136'); t.r(2, 2, 28, 28, '#464c53'); t.r(2, 2, 28, 1, '#3a4046'); t.r(2, 29, 28, 1, '#565d64')
    t.r(12, 7, 11, 4, '#123a44'); t.r(13, 8, 9, 2, '#63d8ea')
    for y in (22, 24, 26): t.r(17, y, 9, 1, '#2c3136')
    t.save('block/hm_locker')
    t = Tex(32, 20, '#3f464e'); t.r(0, 0, 32, 5, '#4a525a'); t.r(0, 5, 32, 1, '#272c31'); t.r(0, 0, 32, 1, '#606871'); t.r(0, 19, 32, 1, '#272c31')
    for x in (5, 24): t.r(x, 3, 3, 6, '#79828a'); t.r(x, 8, 3, 1, '#3a4046')
    t.r(13, 9, 7, 5, '#123a44'); t.r(14, 10, 2, 3, '#63d8ea'); t.r(17, 10, 2, 3, '#63d8ea'); t.save('block/hm_crate')
    t = Tex(32, 16, '#47533c'); t.r(0, 0, 32, 5, '#526047'); t.r(0, 5, 32, 1, '#2c3526'); t.r(0, 0, 32, 1, '#65745a'); t.r(0, 15, 32, 1, '#2c3526')
    for x in (4, 25): t.r(x, 3, 3, 5, '#8d9179'); t.r(x, 7, 3, 1, '#4f5344')
    t.r(12, 8, 8, 1, '#8d9179'); t.r(12, 8, 1, 3, '#8d9179'); t.r(19, 8, 1, 3, '#8d9179'); t.save('block/hm_case')
    t = Tex(16, c='#47533c'); t.r(0, 0, 16, 1, '#65745a'); t.r(0, 15, 16, 1, '#2c3526'); t.save('block/hm_olive')
    t = Tex(16, c='#39424e'); t.r(0, 0, 16, 1, '#4d5865'); t.save('block/hm_navy')
    # 부엌
    t = Tex(32, c='#b08a5e'); t.r(0, 0, 32, 1, '#c8a274'); t.r(0, 31, 32, 1, '#7a5c3b'); t.r(0, 0, 1, 32, '#8d6b45'); t.r(31, 0, 1, 32, '#8d6b45'); t.r(2, 2, 28, 28, '#b8925f'); t.r(2, 2, 28, 1, '#94714a'); t.r(2, 29, 28, 1, '#cba878'); t.r(5, 9, 2, 8, '#5a5f63'); t.save('block/hm_cab')
    t = Tex(32, c='#b08a5e')
    for i in range(3): t.r(1, i * 11 + 1, 30, 9, '#b8925f'); t.r(1, i * 11 + 1, 30, 1, '#cba878'); t.r(0, i * 11 + 10, 32, 1, '#7a5c3b'); t.r(12, i * 11 + 4, 8, 2, '#5a5f63')
    t.save('block/hm_drawer')
    t = Tex(16, c='#c9cac6'); t.r(0, 0, 16, 1, '#e0e1dd'); t.r(0, 15, 16, 1, '#9fa19d'); t.save('block/hm_top')
    t = Tex(32, 64, '#aeb4b8'); t.r(0, 0, 32, 1, '#c8cdd0'); t.r(0, 0, 1, 64, '#c0c5c8'); t.r(31, 0, 1, 64, '#8b9196'); t.r(0, 22, 32, 2, '#6c7277'); t.r(0, 63, 32, 1, '#7e8489'); t.r(3, 12, 2, 8, '#6c7277'); t.r(3, 27, 2, 12, '#6c7277')
    t.r(19, 6, 6, 7, '#e6c35a'); t.r(20, 8, 4, 1, '#8f7428'); t.r(20, 10, 3, 1, '#8f7428'); t.r(21, 29, 6, 5, '#d8dbd6'); t.r(22, 30, 4, 1, '#b8463e'); t.save('block/hm_fridge')
    t = Tex(32, 20, '#c4c6c5'); t.r(0, 0, 32, 1, '#dcdedc'); t.r(2, 3, 20, 14, '#23292e'); t.r(3, 4, 18, 12, '#303a42'); t.r(4, 5, 8, 2, '#43505a'); t.r(24, 3, 6, 3, '#123a30'); t.r(25, 4, 4, 1, '#7fe0a8')
    for y in (8, 11, 14): t.r(24, y, 2, 2, '#8b8f90'); t.r(28, y, 2, 2, '#8b8f90')
    t.save('block/hm_micro')
    t = Tex(16, c='#e0ddd3'); t.r(0, 0, 16, 4, '#33383d'); t.r(0, 10, 16, 6, '#33383d'); t.r(5, 5, 6, 4, '#123a30'); t.r(6, 6, 4, 2, '#7fe0a8'); t.save('block/hm_rice')
    # 잠자리, 자리, 천
    t = Tex(32, c='#d9d4c6'); t.r(0, 0, 32, 2, '#e8e4d8'); t.r(4, 9, 14, 1, '#c4beae'); t.r(15, 20, 13, 1, '#c4beae'); t.r(0, 30, 32, 2, '#bab4a4'); t.save('block/hm_sheet')
    t = Tex(32, c='#7d807b'); t.r(0, 0, 32, 3, '#949791'); t.r(0, 9, 32, 5, '#686b67'); t.r(0, 19, 32, 2, '#8d908a'); t.r(0, 26, 32, 4, '#686b67'); t.save('block/hm_blanket')
    t = Tex(48, c='#a5a765')      # 자리: 씨줄이 고르게 지나간다
    for y in range(0, 48, 3): t.r(0, y, 48, 1, '#93955a')
    for x in range(11, 48, 12): t.r(x, 0, 1, 48, '#8b8d52')
    for a in (0, 23, 45): t.r(0, a, 48, 3 if a != 23 else 2, '#4c5f39')
    for a in (0, 45): t.r(a, 0, 3, 48, '#4c5f39')
    t.save('block/hm_mat')
    t = Tex(32, 16, '#8d9296'); t.r(0, 0, 32, 1, '#a9aeb1'); t.r(2, 3, 28, 10, '#9a9fa2'); t.r(0, 15, 32, 1, '#6e7377'); t.save('block/hm_rug')
    t = Tex(16, c='#dcdad2'); t.r(0, 0, 16, 1, '#ecebe4'); t.r(0, 15, 16, 1, '#b3b1a9'); t.save('block/hm_white')
    t = Tex(32, 16, '#dcdad2'); t.r(0, 0, 32, 1, '#ecebe4'); t.r(0, 10, 32, 1, '#a5a39c'); t.r(3, 12, 26, 2, '#4a4f53'); t.r(26, 4, 3, 1, '#7fe0a8'); t.save('block/hm_air')
    t = Tex(16, c='#dcdad2')
    for y in range(3, 14, 2): t.r(2, y, 12, 1, '#8f8d86')
    t.save('block/hm_vent')
    t = Tex(32, 20, '#0c2026')      # 화면: 줄 맞춘 기록
    for i, (a, b) in enumerate(((3, 9), (3, 16), (6, 11), (6, 7), (3, 13), (3, 5))): t.r(a, 3 + i * 2, b, 1, ('#3fa7b8', '#2c7785')[i % 2])
    t.r(22, 3, 7, 6, '#1d525e'); t.r(23, 6, 2, 2, '#63d8ea'); t.r(26, 4, 2, 4, '#63d8ea'); t.r(22, 11, 7, 1, '#2c7785'); t.r(22, 13, 5, 1, '#2c7785'); t.save('block/hm_mon')
    t = Tex(16, 8, '#23272c')
    for y in (1, 3, 5):
        for x in range(1, 15, 2): t.r(x, y, 1, 1, '#3f464e')
    t.save('block/hm_keys')
    t = Tex(16, c='#272b30'); t.r(0, 0, 16, 1, '#3a4047'); t.r(0, 0, 1, 16, '#353a41'); t.r(6, 4, 1, 1, '#63d8ea'); t.r(6, 7, 4, 1, '#1a1d20'); t.r(6, 9, 4, 1, '#1a1d20'); t.r(3, 12, 10, 1, '#3c9fb0'); t.save('block/hm_pc')
    t = Tex(16, c='#3a4148'); t.r(0, 0, 16, 1, '#4f575f'); t.r(0, 15, 16, 1, '#282d32'); t.save('block/hm_seat')
    for n, c in (('hm_bk_g', '#4d6b4a'), ('hm_bk_r', '#8a4238'), ('hm_bk_b', '#3f5670'), ('hm_bk_w', '#cfc8b6'), ('hm_pot', '#a2573b'), ('hm_pot_w', '#d5d2c9'), ('hm_jar', '#c08a3a'), ('hm_paper', '#e9e4d5')):
        t = Tex(8, c=c); t.r(0, 0, 8, 1, lum(c, .14)); t.r(0, 7, 8, 1, lum(c, -.18)); t.save(f'block/{n}')
    t = Tex(8, c=WARM); t.save('block/hm_lamp')
    t = Tex(16, 32, '#9c5b46'); t.r(1, 1, 14, 30, '#2c3a4a'); t.r(3, 4, 10, 8, '#c4694a'); t.r(3, 15, 10, 1, '#d9d4c6'); t.r(3, 18, 7, 1, '#d9d4c6'); t.r(3, 26, 4, 2, '#c4694a'); t.save('block/hm_poster')
    # 현관문
    t = Tex(32, 64, '#566068'); t.r(0, 0, 32, 1, '#6d7880'); t.r(0, 0, 1, 64, '#68737b'); t.r(31, 0, 1, 64, '#3d454c'); t.r(4, 5, 24, 22, '#4f5961'); t.r(4, 5, 24, 1, '#3d454c'); t.r(4, 36, 24, 22, '#4f5961'); t.r(4, 36, 24, 1, '#3d454c'); t.r(15, 15, 3, 3, '#1e2327'); t.save('block/hm_door')
    t = Tex(16, 24, '#2b3036'); t.r(0, 0, 16, 1, '#444b53'); t.r(2, 3, 12, 8, '#123a44'); t.r(3, 4, 10, 6, '#2f8fa2'); t.r(4, 5, 5, 1, '#a8f2f4'); t.r(4, 7, 8, 1, '#a8f2f4')
    for y in (13, 16, 19):
        for x in (3, 7, 11): t.r(x, y, 2, 2, '#8b949c')
    t.save('block/hm_phone')
    t = Tex(24, 16, '#1d6472'); t.r(0, 0, 24, 1, '#2f8fa2'); t.r(3, 4, 8, 8, '#a8f2f4'); t.r(5, 8, 4, 4, '#1d6472'); t.r(5, 2, 4, 2, '#a8f2f4'); t.r(14, 5, 7, 1, '#a8f2f4'); t.r(14, 8, 5, 1, '#63d8ea'); t.r(14, 11, 7, 1, '#63d8ea'); t.save('block/hm_dial')


def rack():
    """세 칸 너비, 세 칸 높이. 가운데 칸에 놓는다."""
    m = Model('hm_steel'); S = 'hm_steel'
    for x in (-15.5, 29.5):
        for z in (4, 13.8): m.box(x, -16, z, x + 2, 25, z + 2, 'hm_post', fit=True)
    for y in (23.6, -3): m.box(-15.4, y, 4.1, 31.4, y + 1.5, 15.9, S, fit=True)
    m.box(-15.4, -14.6, 4.3, 31.4, -13.6, 15.7, S, fit=True)
    for i in range(3): m.box(-13.5 + i * 14.34, -1.5, 14.6, .84 + i * 14.34, 23.6, 15.4, 'hm_peg', fit=True)
    for x in (-8, 13): m.box(x, 22.9, 6.5, x + 11, 23.6, 7.7, 'hm_lamp', emit=15, fit=True); m.box(x - .5, 23.1, 6.2, x + 11.5, 23.6, 8, S, fit=True)
    # 위: 국방색 상자 셋
    def case(x0, y0, z0, x1, y1, z1, h=.0):
        m.box(x0, y0, z0, x1, y1, z1, 'hm_olive', over={'north': 'hm_case'}, fit=True); m.box(x0 - .3, y0 + (y1 - y0) * .66, z0 - .3, x1 + .3, y0 + (y1 - y0) * .72, z1 + .2, 'hm_olive', fit=True)
    case(-12, 25.1, 5.5, 4, 31.4, 14); case(11, 25.1, 6, 18.5, 29.8, 13); case(20, 25.1, 7, 27, 30.4, 14)
    # 가운데 선반 위: 탄창과 잔 부품
    for x, c in ((-8, 'hm_steel'), (-3.5, 'hm_steel'), (6, 'hm_olive'), (17, 'hm_jar')): m.box(x, -1.5, 6, x + 3.4, -.7, 7.4, c, fit=True); m.box(x + 2.4, -1.45, 5.9, x + 3.5, -.6, 7.5, 'hm_steel', fit=True)
    # 아래: 문 달린 보관함 둘, 잠금 상자와 작은 상자 둘
    for x in (-13, -1.4): m.box(x, -13.6, 5, x + 11, -3.6, 15, S, over={'north': 'hm_locker'}, fit=True); m.box(x + .8, -10.4, 4.3, x + 1.5, -6.4, 5, 'm_steel', fit=True); m.box(x + 4.1, -5.8, 4.9, x + 7.9, -4.6, 5, 'hm_mon_on', emit=12, fit=True)
    m.box(11, -13.6, 4.8, 29, -7.6, 14.6, 'hm_navy', over={'north': 'hm_crate'}, fit=True); m.box(18.2, -10.8, 4.7, 21.8, -9.4, 4.8, 'hm_mon_on', emit=12, fit=True)
    case(12, -7.6, 6, 19, -3.8, 12); case(20.5, -7.6, 7, 27.5, -3.4, 13)
    return m


def book(m, x, y, z, w, h, d, c, **k): m.box(x, y, z, x + w, y + h, z + d, c, fit=True, **k)


def leafy(m, cx, y, cz, n, r, h, seed=0):
    """잎 덩어리를 몇 단으로 어긋나게 쌓은 화분 식물."""
    for i in range(n):
        a = i * 2.4 + seed; k = r * (.45 + .55 * ((i * 7) % 5) / 4); x, z = cx + math.cos(a) * k, cz + math.sin(a) * k; yy = y + h * i / n; s = 1.7 + (i % 3) * .5
        m.box(cx - .25, yy - 1, cz - .25, cx + .25, yy + .6, cz + .25, 'm_bark', fit=True)
        m.box(x - s, yy, z - s, x + s, yy + 1.1, z + s, ('m_leaf', 'm_leaf_d', 'm_leaf_l')[i % 3], fit=True, R=ry(i * 31) @ rz(14 if i % 2 else -14))


def make():
    textures()
    t = Tex(8, 4, '#63d8ea'); t.r(0, 0, 8, 1, '#a8f2f4'); t.save('block/hm_mon_on')
    for n, ko, tx in (('home_floor', '마루', 'hm_floor'), ('home_wall', '벽지', 'hm_wall'), ('home_wall_top', '천장 몰딩', 'hm_wall_top'), ('home_wall_low', '걸레받이', 'hm_wall_low'), ('home_ceil', '천장', 'hm_ceil'), ('home_tile', '현관 타일', 'hm_tile'), ('home_ktile', '부엌 타일', 'hm_ktile')): cube(n, ko, tx)
    prop('home_rack', '장비 진열대', rack(), [(0, -16, 4, 16, 16, 16)], light=11)
    empty = Model('hm_steel'); empty.box(7, 0, 15.9, 9, .1, 16, 'hm_steel')
    prop('home_rack_side', '장비 진열대', empty, [(0, 0, 4, 16, 16, 16)])
    # 부엌: 조리대 두 칸(개수대, 서랍), 냉장고, 위 찬장과 선반
    m = Model('hm_cab'); m.box(0, 0, 3, 16, 13.5, 16, 'hm_ply', over={'north': 'hm_cab'}, fit=True); m.box(0, 0, 3.6, 16, 1.5, 4, 'hm_steel'); m.box(-.01, 13.5, 2.2, 16.01, 15, 16, 'hm_top', fit=True)
    m.box(2.5, 15, 5, 13.5, 15.1, 13, 'hm_steel', fit=True); m.box(3.1, 15.05, 5.6, 12.9, 15.2, 12.4, 'm_steel_d', fit=True); m.box(7.5, 15, 13.6, 8.5, 20, 14.6, 'm_steel', fit=True); m.box(7.5, 19.3, 9.6, 8.5, 20.3, 14.6, 'm_steel', fit=True)
    m.box(0, 15, 15.6, 16, 32, 16, 'hm_ktile'); prop('home_sink', '개수대', m, [(0, 0, 3, 16, 15, 16)])
    m = Model('hm_cab'); m.box(0, 0, 3, 16, 13.5, 16, 'hm_ply', over={'north': 'hm_drawer'}, fit=True); m.box(-.01, 13.5, 2.2, 16.01, 15, 16, 'hm_top', fit=True); m.box(0, 15, 15.6, 16, 32, 16, 'hm_ktile')
    m.box(5, 15, 6, 13.5, 20.5, 13.5, 'hm_rice', over={'up': 'm_black', 'south': 'hm_white'}, fit=True); m.box(5.6, 20.5, 6.6, 12.9, 21.6, 12.9, 'm_black', fit=True); m.box(7.5, 21.6, 7.5, 11, 22.4, 8.5, 'm_steel_d', fit=True)
    for x, c in ((1, 'hm_jar'), (3, 'hm_jar')): m.box(x, 15, 10.5, x + 1.6, 17.6, 12.1, c, fit=True); m.box(x - .1, 17.6, 10.4, x + 1.7, 18.2, 12.2, 'm_steel_d', fit=True)
    m.box(1, 27.4, 14.8, 15, 28, 15.4, 'm_steel_d', fit=True)
    for x, w, l in ((2.5, .6, 7), (4.8, .6, 6), (7, .6, 7.5)): m.box(x, 27.6 - l, 14.6, x + w, 27.6, 15.1, 'm_steel', fit=True); m.box(x - .7, 27.6 - l - 1.6, 14.5, x + w + .7, 27.6 - l, 15.2, 'm_steel', fit=True)
    m.box(10, 21, 14.3, 14, 25, 15, 'm_black', fit=True); m.box(11.7, 25, 14.5, 12.3, 28, 15, 'm_black', fit=True); prop('home_counter', '조리대', m, [(0, 0, 3, 16, 15, 16)])
    m = Model('hm_ply'); m.box(0, 1, 7, 16, 15, 16, 'hm_ply', over={'north': 'hm_cab'}, fit=True); m.box(1, .2, 9, 15, 1, 10.5, 'hm_lamp', emit=14, fit=True); prop('home_cupboard', '찬장', m, [(0, 1, 7, 16, 15, 16)], light=8, solid=False)
    m = Model('hm_ply')
    for y in (1, 8.4): m.box(0, y, 8.5, 16, y + 1, 16, 'hm_wood', fit=True)
    for x, y, w, h, c in ((1, 2, 2.6, 4, 'hm_jar'), (4, 2, 2.6, 4, 'hm_bk_r'), (7, 2, 2.6, 3.4, 'hm_pot_w'), (10, 2, 2.6, 4, 'hm_bk_g'), (13, 2, 2, 3, 'hm_jar'), (1.5, 9.4, 3.4, 4.6, 'hm_jar'), (5.4, 9.4, 3, 4, 'hm_bk_r'), (9.5, 9.4, 5, 3, 'hm_bk_b')): m.box(x, y, 10.5, x + w, y + h, 10.5 + min(w, 3.4), c, fit=True); m.box(x - .1, y + h, 10.4, x + w + .1, y + h + .5, 10.6 + min(w, 3.4), 'hm_white', fit=True)
    prop('home_spice', '양념 선반', m, [(0, 0, 8, 16, 16, 16)], solid=False)
    m = Model('hm_white'); m.box(.6, 0, 2.4, 15.4, 29, 16, 'hm_white', over={'north': 'hm_fridge'}, fit=True); m.box(.3, 1, 1.6, 1, 28, 2.4, 'm_steel_d', fit=True)
    m.box(1.4, 29, 4.5, 14.6, 32, 14, 'hm_white', fit=True); prop('home_fridge', '냉장고', m, [(.6, 0, 2.4, 15.4, 16, 16)])
    m = Model('hm_white'); m.box(1.4, -3, 4.5, 14.6, 5, 14, 'hm_white', over={'north': 'hm_micro'}, fit=True); m.box(10.7, -1.5, 3.9, 11.3, 3.5, 4.5, 'm_steel_d', fit=True); prop('home_micro', '전자레인지', m, [(1, 0, 4, 15, 5, 16)])
    # 창가
    m = Model('hm_white')
    for i in range(7): m.box(.6 + i * 2.15, 2, 10.5, 2.3 + i * 2.15, 14, 14, 'hm_white', fit=True)
    for y in (3, 12): m.box(.3, y, 11.4, 15.9, y + 1, 13, 'hm_white', fit=True)
    m.box(1, 0, 11.5, 2, 2, 13, 'm_steel', fit=True); m.box(14, 0, 11.5, 15, 2, 13, 'm_steel', fit=True); prop('home_radiator', '라디에이터', m, [(0, 0, 10, 16, 14, 16)])
    m = Model('hm_pot'); m.box(4, 0, 4, 12, 6.5, 12, 'hm_pot', fit=True); m.box(3.4, 6.5, 3.4, 12.6, 8.2, 12.6, 'hm_pot', over={'up': 'm_soil'}, fit=True); m.box(7.6, 8, 7.6, 8.4, 16, 8.4, 'm_bark', fit=True); leafy(m, 8, 12, 8, 13, 5.4, 12); prop('home_plant', '고무나무', m, [(3.4, 0, 3.4, 12.6, 16, 12.6)])
    m = Model('hm_pot_w'); m.box(4, 0, 4, 12, 7, 12, 'hm_pot_w', over={'up': 'm_soil'}, fit=True)
    for i, (x, z, h) in enumerate(((5.5, 6, 11), (8, 5.4, 14), (10.2, 7, 12), (6.5, 9, 15), (9, 9.6, 10), (7.6, 7.6, 17))): m.box(x - .8, 6.5, z - .35, x + .8, 6.5 + h, z + .35, ('m_leaf', 'm_leaf_d')[i % 2], R=ry(i * 40) @ rz((-7, 5, 8, -4, 6, 0)[i]), o=(x, 6.5, z), fit=True)
    prop('home_snake', '산세비에리아', m, [(4, 0, 4, 12, 16, 12)])
    m = Model('hm_card'); m.box(1.5, 0, 4, 14.5, 9.5, 15, 'hm_ply', over={'north': 'hm_drawer'}, fit=True); m.box(1, 9.5, 3.6, 15, 10.4, 15.4, 'hm_wood', fit=True); m.box(2.5, 10.4, 6, 13.5, 14.4, 14, 'hm_white', fit=True); m.box(3.5, 12.8, 5.4, 12.5, 13.4, 9, 'm_black', fit=True); m.box(4.5, 13, 4.2, 11.5, 13.2, 7, 'hm_paper', fit=True); m.tex['particle'] = 'rift:block/hm_ply'; prop('home_drawer', '서랍과 인쇄기', m, [(1, 0, 4, 15, 14, 16)])
    # 책상: 두 칸 너비. 왼쪽 칸에 놓고 오른쪽(x 16~32)으로 뻗는다
    m = Model('hm_wood'); m.box(-.5, 12.4, 2, 32, 13.8, 16, 'hm_wood', fit=True)
    for x in (0, 30.2):
        for z in (2.6, 14): m.box(x, 0, z, x + 1.4, 12.4, z + 1.4, 'hm_steel', fit=True)
    m.box(1, 10.6, 14.4, 31, 12.4, 15.2, 'hm_steel', fit=True)
    for x, a in ((4, 9), (18.5, -9)):
        m.box(x, 16.6, 10.2, x + 13, 25, 11, 'm_black', over={'north': 'hm_mon'}, fit=True, R=ry(a)); m.box(x + .5, 17.1, 10.1, x + 12.5, 24.5, 10.2, 'hm_mon', fit=True, emit=13, R=ry(a), o=(x + 6.5, 20.8, 10.6)); m.box(x + 5.7, 14, 11, x + 7.3, 18, 12, 'hm_steel', fit=True); m.box(x + 3.5, 13.8, 9.4, x + 9.5, 14.3, 13, 'hm_steel', fit=True)
    m.box(9, 13.8, 4, 20.5, 14.5, 7.6, 'm_black', over={'up': 'hm_keys'}, fit=True); m.box(22.2, 13.8, 4.6, 23.8, 14.6, 7, 'm_black', fit=True)
    m.box(1.2, 13.8, 8, 3.6, 17, 10.4, 'hm_bk_r', fit=True); [m.box(1.5 + i * .7, 15, 8.6 + i * .4, 1.8 + i * .7, 19.4, 8.9 + i * .4, c, fit=True) for i, c in enumerate(('m_yellow', 'm_blue', 'm_black'))]
    m.box(28.4, 13.8, 8, 30.8, 17, 10.4, 'hm_white', fit=True)
    m.box(24, 0, 5, 29, 10.4, 15, 'm_black', over={'north': 'hm_pc'}, fit=True); m.box(25, 1.6, 4.9, 28, 2.3, 5, 'hm_mon_on', emit=12, fit=True)
    prop('home_desk', '책상', m, [(0, 0, 2, 16, 14, 16)], light=8)
    prop('home_desk_side', '책상', empty, [(0, 0, 2, 16, 14, 16)])
    m = Model('hm_seat'); m.box(3, 7, 3, 13, 8.8, 13, 'hm_seat', fit=True); m.box(3.4, 10.5, 2, 12.6, 19, 3.4, 'hm_seat', fit=True, R=rx(-6), o=(8, 10, 3)); m.box(7.2, 8, 2, 8.8, 12, 3, 'hm_steel', fit=True); m.box(7.3, 2, 7.3, 8.7, 7, 8.7, 'm_steel_d', fit=True)
    for i in range(5): m.box(7.4, 1.2, 8, 8.6, 2.2, 14, 'm_black', fit=True, R=ry(i * 72), o=(8, 1.7, 8)); a = math.radians(i * 72); m.box(8 + math.sin(a) * 5.4 - .8, 0, 8 + math.cos(a) * 5.4 - .8, 8 + math.sin(a) * 5.4 + .8, 1.3, 8 + math.cos(a) * 5.4 + .8, 'm_rubber', fit=True)
    for x in (2, 12.9): m.box(x, 11.3, 4.5, x + 1.1, 12.1, 10.5, 'm_black', fit=True); m.box(x + .2, 8, 7, x + .9, 11.3, 8, 'm_black', fit=True)
    prop('home_chair', '의자', m, [(3, 0, 3, 13, 10, 13)])
    # 낮은 탁자: 두 칸 너비
    m = Model('hm_wood')
    for x in (-12, 8): m.box(x, 0, -13, x + 20, .5, 29, 'hm_mat', fit=True)
    m.box(-3, 5.6, 1, 19, 7, 15, 'hm_wood', fit=True); m.box(-1.5, 2, 2.4, 17.5, 2.8, 13.6, 'hm_wood_d', fit=True)
    for x in (-2.4, 16.4):
        for z in (1.6, 12.4): m.box(x, 0, z, x + 2, 5.6, z + 2, 'hm_wood', fit=True)
    m.box(3, 7, 9, 5, 9.2, 11, 'hm_pot_w', over={'up': 'm_soil'}, fit=True); m.box(5, 7.5, 9.7, 5.7, 8.6, 10.3, 'hm_pot_w', fit=True); m.box(8.6, 7, 4, 15, 7.7, 9, 'hm_paper', over={'up': 'ws_note'}, fit=True, R=ry(-12)); m.box(-1, 7, 5, 2, 7.6, 6.4, 'm_black', fit=True, R=ry(18)); prop('home_table', '낮은 탁자', m, [(0, 0, 1, 16, 7, 15)])
    m = Model('hm_rug'); m.box(-6, 0, 3, 22, .5, 15, 'hm_rug', fit=True); prop('home_rug', '발깔개', m, [(0, 0, 3, 16, .5, 15)], solid=False)
    # 침대: 가운데 칸에서 x -16~16, z -16~32. 머리맡이 남쪽
    m = Model('hm_wood'); m.box(-15, 1.5, -14, 15, 6, 24, 'hm_wood_d', fit=True)
    for x in (-15.5, 12.5):
        for z in (-14.5, 21): m.box(x, 0, z, x + 3, 6.2, z + 3, 'hm_wood_d', fit=True)
    m.box(-14, 6, -13, 14, 10, 23.4, 'hm_sheet', fit=True); m.box(-14.6, 7, -13.6, 14.6, 10.8, 10.6, 'hm_blanket', fit=True); m.box(-14.4, 9.8, 9, 14.4, 11.4, 13, 'hm_sheet', fit=True)
    for x in (-12.6, 1): m.box(x, 10, 15, x + 11.6, 12.4, 22.4, 'hm_sheet', fit=True, R=rx(-8))
    m.box(-15.6, 0, 24, 15.6, 15, 32, 'hm_wood', fit=True); m.box(-16, 15, 23.6, 16, 16.2, 32, 'hm_wood', fit=True)
    m.box(-11, 16.2, 26, -4, 17.2, 30.5, 'hm_bk_g', fit=True, R=ry(8)); m.box(-10.6, 17.2, 26.2, -4.4, 18.2, 30.2, 'hm_bk_w', fit=True, R=ry(-4)); m.box(-15, 16.2, 27, -12.4, 18, 29.4, 'm_black', fit=True)
    m.box(4, 16.2, 26, 9, 17.2, 30.4, 'm_black', fit=True); m.box(6, 17, 27.4, 6.9, 24, 28.3, 'm_black', fit=True, R=rz(-14), o=(6.4, 17, 28)); m.box(1.6, 23.2, 27.4, 8, 24.1, 28.3, 'm_black', fit=True, R=rz(20)); m.box(-1.6, 20, 26, 3, 23.2, 29.6, 'm_black', fit=True, R=rz(-28)); m.box(-1.4, 20, 26.4, 2, 20.5, 29.2, 'hm_lamp', emit=15, fit=True, R=rz(-28), o=(.7, 21.6, 27.8))
    prop('home_bed', '침대', m, [(0, 0, 0, 16, 11, 16)], light=10)
    prop('home_bed_side', '침대', empty, [(0, 0, 0, 16, 11, 16)])
    # 벽걸이
    m = Model('hm_wood')
    for y in (2, 10): m.box(-7, y, 9, 15, y + 1, 16, 'hm_wood', fit=True); [m.box(x, y - 2, 12, x + .8, y, 16, 'hm_wood_d', fit=True) for x in (-4, 11.4)]
    for i, (c, h, w) in enumerate((('hm_bk_g', 6, 1.5), ('hm_bk_r', 5.4, 1.4), ('hm_bk_g', 6.2, 1.6), ('hm_bk_b', 5.2, 1.2), ('hm_bk_w', 5.8, 1.5))): book(m, -5.6 + i * 1.7, 3, 10.5, w, h, 4.5, c)
    for i, c in enumerate(('hm_bk_r', 'hm_bk_w', 'hm_bk_b')): book(m, 5.6, 3 + i * 1.3, 10.3, 6.6 - i * .6, 1.3, 4.6, c)
    m.box(-4, 11, 10, 0, 14.4, 14, 'hm_pot_w', fit=True); leafy(m, -2, 14.4, 12, 7, 3.2, 3.4); m.box(6.5, 11, 10, 11, 14.4, 14.4, 'hm_pot', fit=True); leafy(m, 8.7, 14.4, 12.2, 7, 3.4, 4, 1); prop('home_shelf', '벽 선반', m, [(0, 0, 9, 16, 16, 16)], solid=False)
    m = Model('hm_white'); m.box(-5, 5, 8, 21, 14, 16, 'hm_white', over={'north': 'hm_air'}, fit=True); m.box(-4, 4.4, 8.6, 20, 5, 12, 'm_steel_d', fit=True); prop('home_aircon', '벽걸이 에어컨', m, [(0, 4, 8, 16, 14, 16)], solid=False)
    m = Model('hm_white'); m.box(3, 4, 14.4, 13, 14, 16, 'hm_white', over={'north': 'hm_vent'}, fit=True); m.box(2.4, 3.4, 15.4, 13.6, 14.6, 16, 'hm_white', fit=True); prop('home_vent', '환풍구', m, [(3, 4, 14, 13, 14, 16)], solid=False)
    m = Model('hm_steel'); m.box(-3, 13.4, -3, 19, 16, 19, 'hm_steel', fit=True); m.box(-2, 12.9, -2, 18, 13.4, 18, 'hm_lamp', emit=15, fit=True); prop('home_light', '방등', m, [(0, 13, 0, 16, 16, 16)], light=14, solid=False)
    m = Model('hm_steel'); m.box(2, 14, 2, 14, 16, 14, 'hm_steel', fit=True); m.box(2.8, 13.6, 2.8, 13.2, 14, 13.2, 'hm_lamp', emit=15, fit=True); prop('home_light_s', '작은 방등', m, [(2, 13, 2, 14, 16, 14)], light=12, solid=False)
    m = Model('hm_poster'); m.box(2, 1, 15.6, 9, 15, 16, 'hm_poster', fit=True); m.box(10.5, 5, 15.6, 15, 11, 16, 'hm_paper', over={'north': 'ws_note'}, fit=True); prop('home_poster', '벽에 붙인 종이', m, [(2, 1, 15, 15, 15, 16)], solid=False)
    m = Model('hm_wood'); m.box(1, 0, 6, 15, 12, 16, 'hm_ply', over={'north': 'hm_cab'}, fit=True); m.box(.6, 12, 5.6, 15.4, 13, 16, 'hm_wood', fit=True); m.box(3, 13, 8, 7, 14.4, 12, 'hm_pot_w', fit=True); prop('home_shoes', '신발장', m, [(1, 0, 6, 15, 13, 16)])
    # 현관문 안쪽과, 길에서 부르는 인터폰
    m = Model('hm_door'); m.box(0, 0, 13, 16, 31, 15.4, 'hm_door', fit=True); m.box(12.6, 13.4, 11.6, 14.4, 17.6, 13, 'm_black', fit=True); m.box(12.9, 15.6, 11.4, 14.1, 16.6, 11.7, 'hm_mon_on', emit=10, fit=True); m.box(9.4, 14.2, 11.8, 13, 15, 12.4, 'm_steel', fit=True)
    for x in (-1, 16): m.box(x, 0, 12.6, x + 1, 32, 16, 'hm_steel', fit=True)
    m.box(0, 31, 12.6, 16, 32, 16, 'hm_steel', fit=True); prop('home_door', '현관문', m, [(0, 0, 12.6, 16, 16, 16)]); prop('home_door_top', '현관문', empty, [(0, 0, 12.6, 16, 16, 16)])
    m = Model('hm_steel'); m.box(4, 2, 14, 12, 14, 16, 'hm_steel', over={'north': 'hm_phone'}, fit=True); m.box(5, 8.5, 13.96, 11, 12.5, 14, 'hm_dial', emit=12, fit=True); m.box(3.4, 1.4, 14.8, 12.6, 14.6, 16, 'hm_steel', fit=True); prop('home_phone', '인터폰', m, [(3, 1, 13, 13, 15, 16)], light=7, solid=False)
    # 벽 안쪽에 덧대는 얇은 벽지
    for n, x in (('home_panel', 'hm_wall'), ('home_panel_top', 'hm_wall_top'), ('home_panel_low', 'hm_wall_low')): m = Model(x); m.box(0, 0, 15.6, 16, 16, 16, x, fit=True); prop(n, '벽지', m, [(0, 0, 15.6, 16, 16, 16)], solid=False)
    # 밖이 보이는 거실 창
    base = {}
    for k in ('off', 'lit'): m = Model('glass_clear'); m.box(0, 0, 7.8, 16, 16, 8.2, 'glass_clear', fit=True, faces=('north', 'south')); base[k] = m
    edges = {k: Model('m_dark').box(*b, 'm_dark') for k, b in (('left', (14.4, 0, 5.6, 16, 16, 10.4)), ('right', (0, 0, 5.6, 1.6, 16, 10.4)), ('top', (0, 14, 5.4, 16, 16, 10.6)), ('bottom', (0, 0, 5.2, 16, 2, 10.8)))}
    framed('home_glass', '거실 창', base, edges, True)
    # 진열대에 거는 조끼와 코어
    for n, f in (('vest_show', gear.vest), ('core_show', gear.core)): o = f(); o.display = weapons.view((0, 0, 0)); o.save(n, 'item'); item_def(n, f'rift:item/{n}')


if __name__ == '__main__':
    import sys, render; make()
