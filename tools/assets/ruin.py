"""폐역: 때 묻은 타일, 부서진 승강장 문, 탈선한 전동차, 무너진 터널과 기계실."""
import copy
from mesh import *
from kit import *
import mobs, erosion, metro
from mobs import CY, FIRE, cluster, crack, Pen

STATION = '돈암역'
RUST = ['#5a3a2a', '#7a4a30', '#935c38']


# ---------------------------------------------------------------- 재질

def cracks(t, *lines, c='#1b1c20'):
    for l in lines: t.d.line(l, fill=rgb(c))


def tiles(t, missing=(), tone=('#a9a596', '#a29e8f', '#aeaa9b', '#9c988a'), grout='#6a675d'):
    t.r(0, 0, 16, 16, grout)
    for i, (x, y) in enumerate(((0, 0), (8, 0), (0, 8), (8, 8))):
        if i in missing: t.r(x, y, 8, 8, '#57554f'); t.r(x + 1, y + 1, 5, 3, '#5f5d56'); t.r(x, y, 8, 1, '#3c3a36'); t.r(x, y, 1, 8, '#3c3a36'); continue
        c = tone[i]; t.r(x, y, 7, 7, c); t.r(x, y, 7, 1, lum(c, .12)); t.r(x, y + 5, 7, 2, lum(c, -.12))
    return t


def textures():
    tiles(Tex(16)).save('block/old_tile')
    t = tiles(Tex(16), (1,)); t.r(0, 8, 3, 7, '#8b8371'); t.save('block/old_tile_b')
    t = tiles(Tex(16), (2, 3)); t.r(9, 1, 2, 6, '#8d8470'); t.save('block/old_tile_c')
    t = tiles(Tex(16)); cracks(t, [(2, 0), (4, 4), (3, 7), (7, 10), (8, 15)], [(4, 4), (9, 3), (12, 6)]); t.save('block/old_tile_d')
    tiles(Tex(16), tone=('#33475f', '#2e4159', '#384d66', '#2b3d54'), grout='#1f2a38').save('block/old_band')
    # 바닥: 물때가 앉은 석재. 깨진 것은 모서리가 떨어져 나가 있다
    def floor(): t = Tex(16, c='#77766f'); t.r(0, 0, 16, 1, '#86857d'); t.r(0, 15, 16, 1, '#53524d'); t.r(15, 0, 1, 16, '#5a5953'); t.r(1, 2, 8, 5, '#7e7d76'); t.r(8, 9, 6, 4, '#6e6d67'); return t
    floor().save('block/old_floor')
    t = floor(); t.poly([(16, 6), (16, 16), (7, 16), (9, 11), (13, 10)], '#4a4944'); t.poly([(16, 9), (16, 16), (10, 16), (12, 12)], '#3d3c38'); cracks(t, [(9, 11), (5, 7), (4, 0)]); t.save('block/old_floor_b')
    t = floor(); cracks(t, [(0, 5), (4, 6), (7, 4), (11, 8), (15, 9)], [(7, 4), (8, 0)], [(11, 8), (9, 15)]); t.save('block/old_floor_c')
    for k in ('dot', 'line'):
        t = Tex(16, c='#8a7238'); t.r(0, 15, 16, 1, '#5f4f29'); t.r(15, 0, 1, 16, '#5f4f29')
        if k == 'dot':
            for x in (1, 5, 9, 12):
                for y in (1, 5, 9, 12): t.r(x, y, 2, 2, '#a48a48')
        else:
            for x in (1, 5, 9, 13): t.r(x, 1, 2, 13, '#a48a48')
        t.poly([(16, 0), (16, 6), (12, 4), (10, 0)], '#4f4d46'); t.save(f'block/old_tactile_{k}')
    t = Tex(16, c='#5d5d5a'); t.r(0, 0, 16, 5, '#636360'); t.r(3, 8, 9, 5, '#575754'); t.save('block/old_concrete')
    t = Tex(16, c='#5d5d5a'); t.r(0, 0, 16, 5, '#636360'); t.r(4, 0, 4, 13, '#4d4a45'); t.r(5, 0, 2, 16, '#54443a'); t.r(12, 0, 2, 9, '#504e4a'); t.save('block/old_concrete_b')      # 물이 흘러내린 자국
    t = Tex(16, c='#5d5d5a'); t.r(0, 0, 16, 4, '#636360'); t.poly([(3, 3), (11, 2), (14, 8), (10, 14), (4, 12), (1, 7)], '#3b3a39')      # 떨어져 나가 철근이 드러난 곳
    for x in (4, 8, 12): t.r(x, 4, 1, 8, RUST[1])
    t.r(2, 7, 12, 1, RUST[2]); t.save('block/old_concrete_c')
    t = Tex(16, c='#6b6a65'); t.r(0, 0, 16, 1, '#4b4a47'); t.r(0, 0, 1, 16, '#4b4a47'); t.r(3, 3, 9, 6, '#716f6a'); t.save('block/old_ceiling')
    t = Tex(16, c='#6b6a65'); t.r(0, 0, 16, 1, '#4b4a47'); t.r(0, 0, 1, 16, '#4b4a47'); t.poly([(4, 5), (12, 3), (15, 10), (9, 14), (3, 11)], '#514a42'); t.poly([(6, 7), (11, 6), (12, 10), (8, 12)], '#453c34'); t.save('block/old_ceiling_b')
    # 동굴 암반 둘: 큰 덩어리, 위가 밝다
    for n, P, base in (('cave_rock', ((0, 0, 9, 7), (10, 1, 6, 6), (2, 8, 7, 7), (10, 8, 6, 7)), '#5a5958'), ('cave_rock_b', ((0, 1, 6, 9), (7, 0, 9, 6), (7, 7, 5, 8), (13, 8, 3, 6), (0, 11, 6, 4)), '#504f52')):
        t = Tex(16, c='#38383c')
        for i, (x, y, w, h) in enumerate(P): c = lum(base, (.08, 0, .04, -.05, .02)[i]); t.r(x, y, w, h, c); t.r(x, y, w, 1, lum(c, .13)); t.r(x, y + h - 1, w, 1, lum(c, -.25))
        t.save(f'block/{n}')
    # 갈라진 틈 바닥에서 새는 푸른 빛
    e = Tex(16, c='#000000', a=0); A = [(3, 0), (3, 4), (7, 7), (6, 11), (10, 15)]; Bb = [(7, 7), (12, 5), (15, 5)]
    e.d.line(A, fill=rgb(CY[0]), width=4); e.d.line(Bb, fill=rgb(CY[0]), width=3); e.d.line(A, fill=rgb(CY[3]), width=2); e.d.line(Bb, fill=rgb(CY[2])); e.save('block/rift_arc')
    for n, c in (('m_rust', RUST[1]), ('m_rust_d', RUST[0]), ('m_iron', '#54565a'), ('m_iron_d', '#3b3d41'), ('m_bronze', '#8a6236')):
        t = Tex(16, c=c); t.r(0, 0, 16, 4, lum(c, .09)); t.r(0, 12, 16, 4, lum(c, -.14)); t.save(f'block/{n}')
    t = Tex(16, c='#54565a'); t.r(0, 0, 16, 4, '#5e6064'); t.r(0, 12, 16, 4, '#484a4e'); t.r(2, 0, 3, 9, RUST[1]); t.r(3, 0, 1, 12, RUST[2]); t.r(10, 6, 5, 4, RUST[0]); t.r(11, 6, 3, 7, RUST[1]); t.save('block/iron_rust')
    t = Tex(16, c=(0, 0, 0, 0))      # 구멍 난 발판
    for k in range(0, 16, 4): t.r(k, 0, 1, 16, '#6a4a36'); t.r(0, k, 16, 1, '#7a553c')
    t.r(0, 0, 16, 1, '#8d6547'); t.save('block/rust_grate')
    t = Tex(16, c=(0, 0, 0, 0)); g = (150, 190, 194, 60)      # 깨진 유리: 틀 가장자리에만 남아 있다
    t.poly([(0, 0), (16, 0), (16, 5), (11, 3), (9, 7), (6, 2), (3, 6), (0, 4)], g); t.poly([(0, 16), (0, 10), (3, 13), (6, 9), (9, 14), (13, 11), (16, 15), (16, 16)], g)
    for l in ([(0, 4), (3, 6), (6, 2), (9, 7), (11, 3), (15, 5)], [(0, 10), (3, 13), (6, 9), (9, 14), (13, 11), (15, 15)]): t.d.line(l, fill=(214, 236, 236, 130))
    t.save('block/glass_broken')
    flood()
    t = Tex(32, c=(0, 0, 0, 0))      # 계단 위에서 내려오는 빛줄기
    for y in range(32): t.r(0, y, 32, 1, (244, 240, 222, int(58 * (1 - y / 32) ** 1.5)))
    t.save('block/light_shaft')
    P = [f'old_{n}' for n in ('tile', 'tile_b', 'tile_c', 'tile_d', 'floor', 'floor_b', 'floor_c', 'concrete', 'concrete_b', 'concrete_c', 'ceiling', 'ceiling_b')] + ['cave_rock', 'cave_rock_b', 'iron_rust', 'm_iron']
    for n in P:       # 역 재질과 같은 까닭으로 푸른 쪽으로 옮긴다
        p = f'{ASSETS}/textures/block/{n}.png'; a = np.array(Image.open(p).convert('RGBA'), float); a[..., :3] = np.clip(a[..., :3] * (.93, 1.0, 1.14), 0, 255); Image.fromarray(a.round().astype('uint8')).save(p)


def flood():
    """얕게 고인 물. 두 칸에 걸쳐 이어지는 32픽셀 그림을 네 토막으로 나눈다. 물결은 네 단계 색의 띠."""
    N, F = 32, 24; y, x = np.mgrid[0:N, 0:N] / N * 2 * np.pi; T = [rgb('#0e2027', 172), rgb('#15303a', 166), rgb('#27505b', 150), rgb('#6fb0b6', 150)]; big = []
    for f in range(F):
        t = 2 * np.pi * f / F; w = np.sin(y * 3 + 1.1 * np.sin(x + t) + t) + .7 * np.sin(y * 5 - x + .8 * np.sin(x * 2 - t) - t) + .5 * np.sin(x * 2 + y + 2 * t)
        big.append(np.array(T, 'uint8')[np.digitize(w, (-.35, .75, 1.72))])
    for i in range(4):
        a, b = i % 2 * 16, i // 2 * 16; im = Image.fromarray(np.concatenate([g[b:b + 16, a:a + 16] for g in big])); im.save(f'{ASSETS}/textures/block/flood_{i}.png')
        save_json(f'{ASSETS}/textures/block/flood_{i}.png.mcmeta', {'animation': {'frametime': 4, 'interpolate': False}})


# ---------------------------------------------------------------- 블록

def frame_sign(key, ko, W, H, img, both=False, hang=True, light=6):
    m = Model('metro_black'); x0 = 8 - W / 2; m.box(x0, 1, 7, x0 + W, 1 + H, 9, 'm_iron_d')
    if hang:
        for x in (x0 + 6, x0 + W - 7): m.box(x, 1 + H, 7.5, x + 1, 16, 8.5, 'm_iron')
    m.box(x0, 1, 6.9, x0 + W, 1 + H, 7, img, uv=[0, 0, 16, 16], faces=('north',), emit=11)
    if both: m.box(x0, 1, 9, x0 + W, 1 + H, 9.1, img, uv=[0, 0, 16, 16], faces=('south',), emit=11)
    prop(key, ko, m, [], light=light, solid=False)


def blocks_():
    for n, ko in (('old_tile', '낡은 타일'), ('old_tile_b', '이 빠진 타일'), ('old_tile_c', '떨어진 타일'), ('old_tile_d', '금 간 타일'), ('old_band', '남색 타일 띠'), ('old_floor', '낡은 역 바닥'), ('old_floor_b', '깨진 역 바닥'), ('old_floor_c', '금 간 역 바닥'),
                  ('old_tactile_dot', '낡은 점형 블록'), ('old_tactile_line', '낡은 선형 블록'), ('old_concrete', '오래된 콘크리트'), ('old_concrete_b', '물 자국 난 콘크리트'), ('old_concrete_c', '철근이 드러난 콘크리트'), ('old_ceiling', '낡은 천장'), ('old_ceiling_b', '얼룩진 천장'), ('cave_rock', '동굴 암반'), ('cave_rock_b', '동굴 암반')): cube(n, ko)
    m = Model('cave_rock'); m.box(0, 0, 0, 16, 16, 16, 'cave_rock'); m.box(-.03, -.03, -.03, 16.03, 16.03, 16.03, 'rift_arc', emit=15, fit=True); prop('rift_arc', '마력이 새는 암반', m, light=10)
    prop('unseen', '보이지 않는 벽', Model('m_dark').box(7.9, 7.9, 7.9, 8, 8, 8, 'metro_glass'), [(0, 0, 0, 16, 16, 16)])
    prop('unseen_low', '보이지 않는 턱', Model('m_dark').box(7.9, 7.9, 7.9, 8, 8, 8, 'metro_glass'), [(0, 0, 0, 16, 8, 16)])
    for i in range(4):
        m = Model(f'flood_{i}'); m.ambient = False; m.box(0, 0, 0, 16, 2.4, 16, f'flood_{i}', faces=('up',), uv=[0, 0, 16, 16]); prop(f'flood_{i}', '고인 물', m, [], solid=False)
    m = Model('m_dark')
    for a in ((0, 0, 1.2, 16), (14.8, 0, 16, 16), (1.2, 0, 14.8, 1.2), (1.2, 14.8, 14.8, 16)): m.box(a[0], a[1], 5, a[2], a[3], 8, 'm_dark')
    m.box(1.2, 1.2, 6, 14.8, 14.8, 6.2, 'glass_broken', uv=[0, 0, 16, 16], faces=('north', 'south')); prop('old_window', '깨진 창', m, [(0, 0, 5, 16, 16, 8)])
    # 승강장 문의 잔해
    m = Model('m_iron')
    for x in (0, 14.4): m.box(x, -16, 2, x + 1.6, 32, 5, 'iron_rust')
    m.box(1.6, -16, 2.4, 14.4, -9, 4.6, 'iron_rust'); m.box(1.6, 30, 2.4, 14.4, 32, 4.6, 'm_iron_d'); m.box(1.6, -9, 3.4, 14.4, 30, 3.6, 'glass_broken', uv=[0, 0, 16, 16], faces=('north', 'south')); prop('old_psd', '깨진 스크린도어', m, [(0, -16, 2, 16, 32, 5)])
    m = Model('m_iron'); m.box(0, -16, 2, 1.6, 32, 5, 'iron_rust'); m.box(14.4, -16, 2, 16, 14, 5, 'iron_rust', R=rz(-5), o=(15, -16, 3)); m.box(1.6, -16, 2.4, 14.4, -9, 4.6, 'iron_rust'); prop('old_psd_b', '뜯긴 스크린도어', m, [(0, -16, 2, 16, -9, 5)])
    m = Model('m_iron'); m.box(0, 0, 1, 16, 16, 7, 'old_head', over={'up': 'm_iron_d', 'down': 'm_iron_d'}); t = Tex(16, c='#9b9c97'); t.r(0, 0, 16, 5, '#a3a49f'); t.r(0, 12, 16, 2, '#38557e'); t.r(0, 15, 16, 1, '#6d6e6b'); t.r(5, 0, 2, 12, '#8a7f6f'); t.r(5, 0, 1, 14, '#7c6450'); t.save('block/old_head'); prop('old_head', '낡은 띠 간판', m, [(0, 0, 1, 16, 16, 7)])
    # 등: 한쪽 줄이 끊어져 기운 것, 죽은 것
    for k, lit in (('old_lamp', 1), ('old_lamp_off', 0)):
        m = Model('m_iron'); R = rx(9 if lit else -17); m.box(5, 12, -4, 11, 14, 20, 'm_iron', R=R, o=(8, 14, 20 if lit else -4)); m.box(6, 11.4, -3, 10, 12, 19, 'g_white' if lit else 'm_iron_d', emit=15 * lit, R=R, o=(8, 14, 20 if lit else -4)); m.box(7.6, 12, 0 if lit else 15, 8.2, 17, .5 if lit else 15.5, 'm_black'); prop(k, '낡은 천장등', m, [], light=13 * lit, solid=False)
    # 늘어진 전선: 천장에서 두 가닥. 여러 토막을 꺾어 처진 선을 만든다
    for i, pts in enumerate((((0, 16), (3, 9), (6, 4), (10, 3), (13, 8), (16, 16)), ((2, 16), (2.6, 6), (4, -3), (3.6, -11), (5, -15.4)), ((0, 13), (5, 10.6), (11, 10.6), (16, 13)))):
        m = Model('m_black')
        for (a, b), (c, d) in zip(pts, pts[1:]):
            L = math.hypot(c - a, d - b); X, Y = (a + c) / 2, (b + d) / 2
            for z in ((7,) if i == 1 else (5, 8.4)): m.box(X - L / 2 - .2, Y - .45, z, X + L / 2 + .2, Y + .45, z + .9, 'm_rubber', R=rz(math.degrees(math.atan2(d - b, c - a))), o=(X, Y, z + .45))
        if i == 1: m.box(4.6, -16, 6.8, 5.6, -15, 8.2, 'm_bronze')
        prop(f'old_cable_{i}', '늘어진 전선', m, [], solid=False)
    m = Model('m_rust'); m.oct(4, 9, 2.6, 0, 16, 'm_rust', 'z'); m.oct(11, 11, 1.7, 0, 16, 'iron_rust', 'z'); m.oct(4, 9, 3.1, 6, 8, 'm_rust_d', 'z')
    for x in (1, 13): m.box(x, 9, 7, x + 1, 16, 8.6, 'm_black')
    prop('old_pipe', '녹슨 배관', m, [], solid=False)
    # 벽에 붙는 것들. 뒤(+z)가 벽
    m = Model('m_iron'); m.box(1, -13, 11, 15, 15, 16, 'iron_rust'); m.box(2, -12, 10.7, 14, 2, 11, 'm_iron', faces=('north',)); m.box(3, 5, 10.2, 13, 12, 11, 'm_red'); m.oct(8, 8.5, 1.8, 9, 10.2, 'g_red', 'z', emit=15); prop('old_hydrant', '소화전', m, [(1, -13, 11, 15, 15, 16)], light=5)
    m = Model('m_iron'); m.box(1, 1, 10, 15, 15, 16, 'm_iron'); m.box(2, 2, 9.6, 14, 14, 10, 'iron_rust'); m.box(10, 9, 9.2, 12, 11, 9.8, 'g_red', emit=13); m.box(4, 9, 9.2, 6, 11, 9.8, 'm_iron_d'); prop('old_panel', '분전함', m, [(1, 1, 10, 15, 15, 16)], light=3)
    big, mid = font('Galmuri14', 15), font('Galmuri11-Bold', 12)
    for ex, arrow in ((2, '→'), (2, '←'), (2, '↑'), (4, '→'), (4, '↑')):
        k = f'old_exit_{ex}{dict(zip("→←↑", "rlu"))[arrow]}'; t = Tex(128, 32, '#c9992b'); t.r(0, 28, 128, 4, '#a47a22'); t.text('나가는 곳', 37, 15, big, '#22201b', 1); t.r(94, 0, 34, 32, '#d8d5c8') if arrow == '→' else None
        t.text(str(ex), 82, 15, big, '#22201b'); t.r(94, 0, 34, 32, '#cfccbf'); t.text(arrow, 111, 15, big, '#22201b'); t.r(20, 0, 3, 11, '#94732f'); t.r(70, 20, 9, 8, '#8c6b2c'); t.save(f'block/{k}'); frame_sign(k, f'{ex}번 출구 안내판', 44, 11, k, both=False)
    t = Tex(240, 48, '#b5b6b0'); t.r(0, 38, 240, 6, '#3a5a86'); t.text(STATION, 120, 19, big, '#25282b', 2); t.r(34, 0, 5, 30, '#97897a'); t.r(35, 0, 2, 38, '#7f6450'); t.r(180, 26, 26, 12, '#9c9587'); t.save('block/old_name')
    m = Model('m_iron'); m.box(-16, 1, .2, 32, 10.6, .9, 'old_name', uv=[0, 0, 16, 16], faces=('north',), emit=7); m.box(-16, 1, .3, 32, 10.6, 1, 'm_iron_d', faces=('up', 'down', 'east', 'west')); prop('old_name', f'{STATION} 이름판', m, [], light=3, solid=False)
    t = Tex(144, 48, '#d9d4c4'); t.r(0, 0, 144, 9, '#a5362e'); t.r(0, 39, 144, 9, '#a5362e'); t.text('폐쇄된 역', 72, 24, big, '#26282b', 2); t.r(108, 9, 4, 22, '#b9a98f'); t.save('block/old_closed')
    # 셔터 세 칸 x 세 칸. 가운데 칸에 놓는다. 출구 쪽은 빛이 샌다
    m = Model('m_iron')
    for i in range(16): m.box(-15, -16 + i * 3, 7, 31, -16 + i * 3 + 2.7, 8.4, 'iron_rust' if i % 5 == 2 else 'm_iron')
    for x in (-16, 30): m.box(x, -16, 5.6, x + 2, 32, 9.8, 'm_iron_d')
    m.box(-9, 1, 6.7, 25, 12, 7, 'old_closed', uv=[0, 0, 16, 16], faces=('north',), emit=4); prop('old_shutter', '내려온 셔터', m, [(-16, -16, 5, 32, 32, 10)])
    # 열린 출구의 빛
    m = Model('light_shaft'); m.ambient = False
    for x in (-10, 0, 10): m.box(x - 5, -16, 8, x + 21, 32, 8, 'light_shaft', fit=True, faces=('north', 'south'), emit=15, R=rx(32), o=(8, 32, 8))
    prop('exit_light', '새어 드는 빛', m, [], light=15, solid=False)
    # 사물함, 보급 상자, 금고, 배낭: 닫힌 것과 연 것
    m = lambda: Model('m_iron')
    a = m(); a.box(0, 0, 4, 16, 32, 16, 'm_iron_d', over={'north': 'm_iron'})
    b = m(); b.box(0, 0, 4, 1, 32, 16, 'm_iron'); b.box(15, 0, 4, 16, 32, 16, 'm_iron'); b.box(1, 0, 15, 15, 32, 16, 'm_iron_d')
    for y in (0, 10.4, 20.8, 31): b.box(1, y, 4.4, 15, y + 1, 15, 'm_iron')
    for x in (.6, 8.2):
        for y in (.6, 10.8, 21.2):
            a.box(x, y, 3.4, x + 7.2, y + 9.8, 4.2, 'iron_rust' if (x, y) == (8.2, .6) else 'm_iron'); a.box(x + 5.6, y + 4, 2.9, x + 6.4, y + 6.4, 3.6, 'm_bronze'); a.box(x + 1.4, y + 7.6, 3.2, x + 4.6, y + 8.8, 3.5, 'm_white')
            if y > 5: b.box(x + (-7.2 if x < 5 else 7.2), y, 3.4, x + (0 if x < 5 else 14.4), y + 9.8, 4.2, 'm_iron', R=ry(68 if x < 5 else -68), o=(x if x < 5 else x + 7.2, y, 3.8))
    for n, x in (('locker', a), ('locker_open', b)): prop(n, '물품 보관함', x, [(0, 0, 4, 16, 32, 16)])
    def crate(o):
        c = Model('m_iron'); c.box(-4, 0, 1, 20, 8, 15, 'm_iron_d', over={'up': 'm_black'})
        for x in (-4.4, 18.8): c.box(x, 0, .6, x + 1.6, 8.4, 15.4, 'm_iron')
        for x in (2, 12): c.box(x, 4, .2, x + 2, 9, 1.2, 'm_bronze')
        c.box(5, 2, .7, 11, 5, 1, 'm_orange'); R = rx(-74) if o else None; q = (8, 8, 15); c.box(-4.2, 8, .8, 20.2, 12, 15.2, 'm_iron', R=R, o=q); c.box(-1, 12, 3, 17, 13, 13, 'm_iron_d', R=R, o=q)
        for x in (-4.6, 18.8): c.box(x, 7.8, .4, x + 1.8, 12.4, 15.6, 'iron_rust', R=R, o=q)
        if o: c.box(-2, 6, 3, 18, 7.9, 13, 'm_card_d')
        return c
    for n, o in (('crate', 0), ('crate_open', 1)): prop(n, '보급 상자', crate(o), [(-4, 0, 1, 20, 12, 15)])
    def safe(o):
        c = Model('m_iron'); c.box(0, 1, 3, 16, 22, 16, 'm_iron_d', over={'north': 'm_black'} if o else None); c.box(1, 0, 4, 15, 1, 15, 'm_black'); R = ry(-104) if o else None; q = (16, 10, 3); c.box(.6, 1.6, 1.2, 15.4, 21.4, 3, 'm_steel', R=R, o=q); c.box(1.8, 2.8, .9, 14.2, 20.2, 1.2, 'm_iron', R=R, o=q); c.oct(5, 12, 2.2, .2, 1.2, 'm_bronze', 'z') if not o else None; c.box(9.6, 9, .3, 11, 15, 1.2, 'm_steel', R=R, o=q)
        return c
    for n, o in (('safe', 0), ('safe_open', 1)): prop(n, '금고', safe(o), [(0, 0, 3, 16, 22, 16)])
    def bag(o):
        c = Model('m_soil'); c.box(2, 0, 4, 14, 7, 12, 'm_soil'); c.box(3, 7, 5, 13, 10, 11, 'm_soil' if not o else 'm_black'); c.box(4, 1, 2, 12, 6, 4, 'm_card_d'); c.box(2.4, 9.6, 4.6, 13.6, 11, 11.4, 'm_card_d', R=rx(-60 if o else 0), o=(8, 10, 11.4)); c.box(5, 0, 1.6, 6, 7, 2.2, 'm_dark'); c.box(10, 0, 1.6, 11, 7, 2.2, 'm_dark'); c.box(0, 0, 6, 2, 1.4, 14, 'm_dark', R=ry(20)); return c
    for n, o in (('old_bag', 0), ('old_bag_open', 1)): prop(n, '버려진 배낭', bag(o), [(2, 0, 2, 14, 10, 12)], solid=False)
    # 개찰구, 책상
    m = Model('m_iron'); m.box(0, 0, -2, 4, 14, 18, 'iron_rust'); m.box(0, 14, -3, 4, 15.4, 19, 'm_iron_d'); m.box(.8, 15.4, -1, 3.2, 15.8, 3, 'g_green', emit=12); prop('old_gate', '낡은 개찰구', m, [(0, 0, -2, 4, 16, 18)], light=3)
    m = Model('m_wood'); m.box(-8, 11, 2, 24, 12.6, 15, 'm_wood'); m.box(-7, 0, 3, -5.6, 11, 14, 'm_iron'); m.box(14, 0, 3, 23, 11, 14, 'm_iron'); m.box(14.6, 6, 2.6, 22.4, 10, 3, 'iron_rust'); m.box(-2, 12.6, 6, 7, 13, 12, 'm_white', R=ry(13)); m.box(9, 12.6, 9, 11.4, 16, 11.4, 'm_cream'); prop('old_desk', '역무실 책상', m, [(-8, 0, 2, 24, 12.6, 15)])
    m = Model('m_iron')      # 멈춘 에스컬레이터
    for y, z in ((0, 8), (8, 0)): m.box(0, y, z, 16, y + 8, z + 8, 'metro_step'); m.box(2, y + 8, z + 7.2, 14, y + 8.1, z + 8, 'm_rust', faces=('up',))
    m.box(0, 0, 0, 16, 8, 8, 'metro_step')
    for x in (0, 14.6): m.box(x + .2, 12, -3.35, x + 1.2, 25, 19.35, 'iron_rust', R=rx(45), o=(8, 12, 8)); m.box(x - .1, 25, -3.35, x + 1.5, 26.6, 19.35, 'm_black', R=rx(45), o=(8, 12, 8))
    prop('old_step', '멈춘 에스컬레이터', m, [(0, 0, 0, 16, 8, 16), (0, 8, 0, 16, 16, 8)])
    # 기계실
    m = Model('rust_grate'); m.box(0, 14.9, 0, 16, 15, 16, 'rust_grate', uv=[0, 0, 16, 16], faces=('up', 'down'))
    for x in (0, 14.6): m.box(x, 12, 0, x + 1.4, 16, 16, 'm_rust')
    m.box(1.4, 12.6, 7, 14.6, 14.8, 8.6, 'm_rust_d'); prop('rust_deck', '녹슨 발판', m, [(0, 12, 0, 16, 16, 16)])
    m = Model('m_rust')
    for y in (6, 14): m.box(0, y, 0, 16, y + 1.4, 1.4, 'm_rust')
    for x in (0, 8): m.box(x, 0, 0, x + 1.4, 14, 1.4, 'm_rust_d')
    prop('rust_rail', '녹슨 난간', m, [(0, 0, 0, 16, 16, 1.5)])
    m = Model('m_rust')
    for i in range(4): m.box(0, i * 4 + 2.8, i * 4, 16, i * 4 + 4, i * 4 + 4.6, 'rust_grate', over={'north': 'm_rust', 'south': 'm_rust'}, uv=None)
    for x in (0, 15): m.box(x, 5, -3.3, x + 1, 9, 19.3, 'm_rust_d', R=rx(-45), o=(8, 7, 8)); m.box(x, 20, -3.3, x + 1, 21.2, 19.3, 'm_rust', R=rx(-45), o=(8, 20, 8)); m.box(x, 8, 7.4, x + 1, 21, 8.4, 'm_rust_d')
    prop('rust_stair', '녹슨 철계단', m, [(0, 0, 0, 16, 4, 16), (0, 4, 4, 16, 8, 16), (0, 8, 8, 16, 12, 16), (0, 12, 12, 16, 16, 16)])
    m = Model('m_rust')
    for z in (3, 11.6): m.box(3, 0, z, 13, 16, z + 1.4, 'm_rust')
    m.box(7.2, 0, 4, 8.8, 16, 12, 'm_rust_d'); prop('rust_post', '철골 기둥', m, [(3, 0, 3, 13, 16, 13)])
    m = Model('m_rust')      # 트러스 보: x 로 뻗는다
    for y in (0, 14.4): m.box(0, y, 6.4, 16, y + 1.6, 9.6, 'm_rust')
    m.box(-2, 7.2, 7.4, 18, 8.6, 8.6, 'm_rust_d', R=rz(42), o=(8, 8, 8)); prop('rust_truss', '철골 보', m, [(0, 0, 6, 16, 16, 10)])
    m = Model('m_rust'); m.box(5, 0, 5, 11, 3, 11, 'm_rust_d'); m.box(6.6, 3, 6.6, 9.4, 16, 9.4, 'm_rust'); prop('old_post_base', '나트륨등 받침', m, [(5, 0, 5, 11, 16, 11)])
    m = Model('m_rust'); m.box(6.8, 0, 6.8, 9.2, 16, 9.2, 'm_rust'); prop('old_post', '나트륨등 기둥', m, [(6, 0, 6, 10, 16, 10)])
    m = Model('m_rust'); m.box(6.8, 0, 6.8, 9.2, 12, 9.2, 'm_rust'); m.box(7, 10, -10, 9, 12, 9, 'm_rust'); m.box(7.4, 3, 2, 8.6, 12, 3.2, 'm_rust_d', R=rx(-42), o=(8, 8, 4)); m.box(5, 9.4, -14, 11, 12.4, -4, 'm_iron_d'); m.box(5.4, 7.6, -13.6, 10.6, 9.4, -4.4, 'g_amber', emit=15); prop('old_post_head', '나트륨등', m, [], light=14, solid=False)
    m = Model('m_iron'); m.box(-8, 2, -3, 24, 21, 19, 'm_iron')      # 변압기
    for x in np.arange(-7, 23, 3.4): m.box(x, 3, -5.4, x + 1.2, 19, 21.4, 'm_iron_d')
    m.box(-9, 21, -4, 25, 23, 20, 'iron_rust'); m.box(-8, 0, -1, 24, 2, 3, 'm_rust_d'); m.box(-8, 0, 13, 24, 2, 17, 'm_rust_d'); m.box(2, 8, -5.8, 14, 15, -5.4, 'hazard', faces=('north',)); m.box(17, 13, -5.9, 21, 16, -5.4, 'g_red', emit=12)
    for x in (-3, 8, 19):
        for y in (23, 25.4, 27.8): m.oct(x, 8, 2.4, y, y + 1.4, 'm_ceramic'); m.oct(x, 8, 1.5, y + 1.4, y + 2.4, 'm_ceramic')
        m.box(x - .7, 30, 7.3, x + .7, 31.8, 8.7, 'm_bronze')
    prop('transformer', '변압기', m, [(-9, 0, -4, 25, 23, 20)], light=4)
    m = Model('m_iron'); m.box(-14, 0, 0, 30, 3, 16, 'm_rust_d')      # 발전기
    for a, b, r, t in ((-12, -2, 6, 'm_iron_d'), (-2, 1, 8.6, 'iron_rust'), (1, 15, 8, 'm_iron'), (15, 18, 8.6, 'iron_rust'), (18, 26, 5.4, 'm_rust')): m.oct(11, 8, r, a, b, t, 'x')
    m.box(4, 18, 5, 12, 22, 11, 'm_iron_d'); m.box(5, 20, 4.6, 7, 21.4, 5, 'g_amber', emit=13); prop('generator', '발전기', m, [(-14, 0, 0, 30, 19, 16)], light=4)
    m = Model('m_iron'); m.box(0, 0, 3, 16, 31, 16, 'm_iron'); m.box(1, 2, 2.5, 15, 18, 3, 'iron_rust'); m.box(1, 20, 2.5, 15, 29, 3, 'm_iron_d')
    for i, g in enumerate(('g_amber', 'g_red', 'g_red_off')): m.box(3 + i * 4, 24, 2, 5 + i * 4, 26, 2.6, g, emit=13 if i < 2 else 0)
    m.box(12, 9, 1.8, 13, 13, 2.6, 'm_steel'); prop('control_box', '제어반', m, [(0, 0, 3, 16, 31, 16)], light=5)
    m = Model('m_wood')
    for x0, y0, z0, s, a in ((0, 0, 0, 13, 4), (3, 13, 3, 10, -13)):
        R, o = ry(a), (x0 + s / 2, y0, z0 + s / 2); m.box(x0 + .8, y0, z0 + .8, x0 + s - .8, y0 + s - .4, z0 + s - .8, 'wood_plank', R=R, o=o)
        for X in (x0, x0 + s - 2):
            for Z in (z0, z0 + s - 2): m.box(X, y0, Z, X + 2, y0 + s, Z + 2, 'm_wood', R=R, o=o)
    prop('old_boxes', '나무 상자', m, [(0, 0, 0, 14, 23, 14)])
    # 승강기: 세 칸 폭 철망 문. 열리면 안이 밝다
    for k, on in (('old_lift', 0), ('old_lift_on', 1)):
        m = Model('m_rust')
        for x in (-16, 30): m.box(x, -16, 2, x + 2, 32, 16, 'm_rust')
        m.box(-16, 28, 1, 32, 32, 16, 'm_rust_d'); m.box(-14, -16, 15, 30, 28, 16, 'm_iron_d')
        if on: m.box(-8, 26, 5, 24, 27.4, 11, 'g_white', emit=15); m.box(5, 29, .6, 11, 31, 1, 'g_green', emit=15)
        else:
            m.box(5, 29, .6, 11, 31, 1, 'g_red', emit=13)
            for x in range(-14, 30, 4): m.box(x, -16, 3, x + 1, 28, 4, 'm_rust')
            for y in (-10, 4, 18): m.box(-14, y, 2.8, 30, y + 1.4, 4.2, 'm_rust_d')
        prop(k, '환기구 승강기', m, [(-16, -16, 2, -14, 32, 16), (30, -16, 2, 32, 32, 16), (-14, -16, 14, 30, 28, 16)] + ([] if on else [(-14, -16, 2, 30, 28, 5)]), light=14 if on else 4)
    # 무너진 자리의 철근 다발
    m = Model('m_rust')
    for x, a, b in ((2, 14, 6), (6, -9, -14), (10, 22, 10), (14, -16, 4)): m.box(x - .5, -6, 7.5, x + .5, 17, 8.5, 'm_rust', R=rz(a) @ rx(b), o=(x, 16, 8))
    prop('old_rebar', '드러난 철근', m, [], solid=False)
    gates()


def gates():
    """길 위의 폐쇄된 출입구. 지하철 출입구와 같은 치수에 유리만 깨져 있다."""
    big = font('Galmuri14', 15)
    for ex in (1, 2):
        t = Tex(128, 32, '#2f4a6d'); t.r(0, 0, 128, 2, '#3b5a82'); t.r(5, 7, 18, 18, '#b9bab4'); t.r(8, 10, 12, 9, '#2f4a6d'); t.r(9, 20, 3, 2, '#2f4a6d'); t.r(16, 20, 3, 2, '#2f4a6d'); t.r(10, 12, 8, 4, '#b9bab4'); t.text(STATION, 65, 16, big, '#c3c5c0', 1); t.r(107, 5, 17, 22, '#1b1d21'); t.text(str(ex), 115, 16, big, '#a8862a', 1)
        t.r(30, 0, 3, 14, '#5d4a3f'); t.r(94, 0, 4, 22, '#5d4a3f'); t.r(95, 0, 1, 27, '#7a5840'); t.save(f'block/old_gatesign_{ex}')
        m = Model('metro_teal')
        for x in (-16, 29): m.box(x, -16, 0, x + 3, 27, 3, 'metro_teal')
        m.box(-16, 27, -6, 32, 30, 16, 'metro_teal'); m.box(-14, 16, -1.4, 30, 27, .6, 'metro_black'); m.box(-14, 16, -1.5, 30, 27, -1.4, f'old_gatesign_{ex}', uv=[0, 0, 16, 16], faces=('north',), emit=5)
        for x in (-15.6, 31): m.box(x, -16, 3, x + .6, 27, 16, 'glass_broken', uv=[0, 0, 16, 16], faces=('east', 'west'))
        prop(f'old_front_{ex}', f'{STATION} {ex}번 출입구', m, [(-16, -16, 0, -13, 30, 16), (29, -16, 0, 32, 30, 16)])
    for k in range(1, 7):
        h, g = 27 - (k - 1) * 2.2, 27 - k * 2.2; m = Model('metro_teal')
        for x in (-16, 30): m.box(x, -16, 0, x + 2, 1, 16, 'metro_granite')
        if k % 2 == 0:
            for x in (-16, 29.6): m.box(x, 1, 6, x + 2.4, g, 9, 'metro_teal')
        for x in (-15.4, 30.8): m.box(x, 1, 0, x + .6, g, 16, 'glass_broken' if k % 3 else 'metro_glass', uv=[0, 0, 16, 16], faces=('east', 'west'))
        a = math.degrees(math.atan2(2.2, 16)); m.box(-16, g - .2, -.3, 32, g + 2.6, 16.3, 'metro_teal', R=rx(a), o=(8, g + 1.1, 8))
        for x in (-16, 30): m.box(x, g - 2, -.1, x + 2, g, 16.1, 'metro_teal', R=rx(a), o=(8, g + 1.1, 8))
        prop(f'old_roof_{k}', '폐쇄된 출입구', m, [(-16, -16, 0, -14, 16, 16), (30, -16, 0, 32, 16, 16)])
    # 비상구 건물과 환기탑의 문
    t = Tex(48, 96, '#4b5458'); t.r(2, 2, 44, 92, '#566065'); t.r(6, 8, 36, 30, '#4b5458'); t.r(6, 46, 36, 40, '#4b5458'); t.r(38, 48, 4, 10, '#a3a9ab'); t.r(10, 60, 5, 26, '#6b4a35'); t.r(11, 60, 2, 32, '#85603f'); t.save('block/old_door')
    m = Model('m_iron'); m.box(-4, -16, 12, 20, 24, 16, 'm_iron_d'); m.box(-3, -16, 11.6, 19, 23, 12, 'old_door', uv=[0, 0, 16, 16], faces=('north',)); m.box(1, 25, 11, 15, 30, 16, 'm_iron_d'); m.box(2, 25.6, 10.8, 14, 29.4, 11, 'g_green', emit=14, faces=('north',)); prop('old_door', '비상구', m, [(-4, -16, 11.6, 20, 24, 16)], light=6)


# ---------------------------------------------------------------- 메시

WRECK = {'shard': '#4c6068', 'silver': '#7d8286', 'silver_l': '#8e9397', 'roof': '#54585c', 'under': '#2a2c30', 'cream': '#77736a', 'floor': '#4a4c4e', 'seat': '#2f4260', 'steel': '#6d7174', 'dark': '#1c1e22', 'glass': '#131b21', 'ceil': '#6f6d68', 'lamp': '#3d3d3b', 'white': '#cfe9ec', 'red': '#5a2a26', 'frame': '#35393e'}


def wreckage(skin, lamps):
    C = {**metro.TC, **WRECK, **skin}

    def paint(mat, w, h, r, phase, seam=0, bright=False, **o):
        c = rgb(C.get(mat, mat)); T = Image.new('RGBA', (w, h), c); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = Pen(T)
        if mat == 'shard':      # 창틀에 남은 유리 조각
            T = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(T); p = [(0, 0)]
            for k in range(0, w + 1, 4): p.append((k, r.randint(2, max(3, h // 2))))
            d.polygon(p + [(w, 0)], fill=rgb('#4c6068')); p = [(0, h)]
            for k in range(0, w + 1, 5): p.append((k, h - r.randint(1, max(2, h // 3))))
            d.polygon(p + [(w, h)], fill=rgb('#3d5059')); return T, G
        if mat == 'white' and lamps: return T, T.copy()
        out = mat in ('silver', 'silver_l', 'roof') or mat.startswith('#') or mat in skin
        if h >= 4 and mat != 'dark': d.rectangle((0, 0, w, 0), fill=lum(c, .14)); d.rectangle((0, h - 1, w, h), fill=lum(c, -.24))
        if out and w * h > 60:
            cluster(d, w, h, lum(c, -.13), r, max(1, w * h // 420))
            for _ in range(max(1, w // 34)):      # 위에서 흘러내린 녹. 폭 2~4픽셀의 띠와 그 안의 밝은 줄
                x, L, k = r.randrange(w), r.randint(max(2, h // 3), h), r.randint(2, 4); d.rectangle((x, 0, x + k, L), fill=mix(RUST[0], c, .22)); d.rectangle((x + 1, 0, x + 1, max(0, L - 2)), fill=mix(RUST[1], c, .22))
            if r.random() < .5: a, b = r.randrange(max(1, w - 6)), r.randint(h // 2, h); d.rectangle((a, b - 2, a + r.randint(5, 10), h), fill=mix(RUST[0], c, .3))
        if mat == 'glass':
            p = crack(w, h, r); d.line(p, fill=rgb('#6d838a')); d.line(crack(w, h, r), fill=rgb('#55686f')); x, y = w // 3, h // 2; d.polygon([(x, y - 5), (x + 6, y - 2), (x + 4, y + 5), (x - 4, y + 4)], fill=rgb('#07090b'))
        for k in range(1, seam + 1): x = w * k // (seam + 1); d.rectangle((x, 0, x, h), fill=lum(c, -.25))
        return T, G
    return paint


def wreck(name, color, head, pose, skin={}, lamps=False, gone=()):
    """탈선한 한 칸. pose = (기울기 xyz, 이동)."""
    keep = Mesh.export, Mesh.paint; Mesh.export = lambda s: None; Mesh.paint = lambda s, *a, **k: None
    try: m = metro.car('_', color, head)
    finally: Mesh.export, Mesh.paint = keep
    m.name = name; m.seed = len(name) * 7 + sum(map(ord, name)); R, t = rot(*pose[0]), np.array(pose[1], float)
    m.faces = [f for f in m.faces if f['bone'] not in gone]
    H, W, front = 118, 28, -118 + (18 if head else 0)
    for s in (1, -1):
        e = [front, -96, -64, -16, 16, 64, 96, H]
        for k in range(0, 8, 2):
            z0, z1 = e[k] + 3, e[k + 1] - 3
            if z1 - z0 > 8: q = ((s * (W - 1), 48, z1), (s * (W - 1), 31, z1), (s * (W - 1), 31, z0), (s * (W - 1), 48, z0)); m.quad('body', q, 'shard'); m.quad('body', q[::-1], 'shard')
    for f in m.faces:
        f['bone'] = 'body'; f['o'].pop('bright', None); f['p'] = [R @ v + t for v in f['p']]; f['n'] = R @ f['n']
    m.bones = {'body': (None, np.zeros(3))}; m.order = ['body']; m.paint(wreckage(skin, lamps), W=512); m.export(); return m


def concrete(mat, w, h, r, phase, **o):
    c = rgb({'shell': '#4c4e50', 'rib': '#5a5b5b', 'rust': RUST[1], 'dark': '#2c2d30'}.get(mat, mat)); T = Image.new('RGBA', (w, h), c); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = Pen(T)
    if mat == 'shell':
        for x in range(0, w, 32): d.rectangle((x, 0, x, h), fill=lum(c, -.3)); d.rectangle((x + 1, 0, x + 1, h), fill=lum(c, .1))
        cluster(d, w, h, lum(c, -.14), r, 3); x = r.randrange(w - 6); d.rectangle((x, 0, x + 3, h), fill=lum(c, -.2)); d.rectangle((x + 1, 0, x + 1, h * 2 // 3), fill=rgb(RUST[0])); d.rectangle((0, 0, w, 0), fill=lum(c, -.34))
        if r.random() < .35:
            p = crack(w, h, r); d.line([(a + 1, b + 1) for a, b in p], fill=lum(c, .1)); d.line(p, fill=rgb('#131417'), width=2)
    elif w > 5 and h > 5: d.rectangle((0, 0, w, 1), fill=lum(c, .14)); d.rectangle((0, h - 2, w, h), fill=lum(c, -.24)); cluster(d, w, h, lum(c, -.1), r, 1)
    return T, G


def vault(broken):
    """반지름 11칸, 길이 4칸짜리 원형 천장 한 토막. 원점은 꼭대기 바로 아래 칸, 터널은 z 로 뻗는다."""
    m = Mesh('vault_b' if broken else 'vault', 5 + broken); m.bone('root', (0, 0, 0)); Rr, cy, n = 176, -168, 14; A = [math.radians(4 + 172 * i / n) for i in range(n + 1)]; P = lambda a, r, z: (r * math.cos(a), cy + r * math.sin(a), z)
    for i in range(n):
        a, b = A[i], A[i + 1]
        if not (broken and i in (8, 9, 10)): m.quad('root', (P(b, Rr, 32), P(a, Rr, 32), P(a, Rr, -32), P(b, Rr, -32)), 'shell')
        if broken and i in (9,): continue
        r0, r1, z0, z1 = Rr - 9, Rr + 1, -6, 6      # 갈비
        m.quad('root', (P(b, r0, z1), P(a, r0, z1), P(a, r0, z0), P(b, r0, z0)), 'rib'); m.quad('root', (P(b, r1, z0), P(b, r0, z0), P(a, r0, z0), P(a, r1, z0)), 'rib'); m.quad('root', (P(a, r1, z1), P(a, r0, z1), P(b, r0, z1), P(b, r1, z1)), 'rib')
    if broken:
        r = random.Random(3)
        for k in range(9):      # 휘어진 철근
            a = A[8] + (A[11] - A[8]) * (k + .5) / 9; z = -28 + k * 23 % 56; q = np.array(P(a, Rr + 3, z)); u = q + (r.uniform(-7, 7), -r.uniform(14, 26), r.uniform(-7, 7)); m.limb('root', u, q, (1.6, 1.6), (1.6, 1.6), 'rust'); m.limb('root', u + (r.uniform(-8, 8), -r.uniform(4, 9), 3), u, (1.5, 1.5), (1.6, 1.6), 'rust')
    return m


def meshes():
    out = []
    for m in (vault(False), vault(True)): m.paint(concrete, W=512); m.export(); out.append((m, '원형 천장'))
    H = erosion.crystals('crystal_hang', 9, (0, 18, 0), [((0, 0, 0), (.06, -1, .04), 74, 11), ((12, 0, 2), (.5, -1, .1), 50, 8), ((-12, 0, 0), (-.55, -1, -.1), 46, 7.4), ((4, 0, -10), (.2, -1, -.6), 38, 6.4), ((-6, 0, 11), (-.3, -1, .6), 34, 6), ((20, 0, -6), (1, -.8, -.2), 28, 5), ((-20, 0, 6), (-1, -.75, .3), 26, 4.6)])
    H.paint(mobs.painter); H.export(); out.append((H, '매달린 결정'))
    red = {'silver': '#a59a86', 'silver_l': '#b3a893'}
    for a in (('wreck_blue_a', '#3d5f94', True, ((0, 0, -9), (6, -6, 0)), {}, False, ('rm',)), ('wreck_blue_b', '#3d5f94', False, ((-3, -4, -5), (4, -4, 0)), {}, False, ('rp', 'rm')),
              ('wreck_red_a', '#a14a34', True, ((-4, 9, 7), (0, -4, 0)), red, False, ()), ('wreck_red_b', '#a14a34', True, ((5, -13, -12), (0, 0, 0)), red, False, ('lm',)), ('wreck_red_c', '#a14a34', False, ((8, 4, 10), (0, 4, 0)), red, False, ())): out.append((wreck(*a), '부서진 전동차'))
    return out


def make(preview=None):
    textures(); blocks_()
    for m, ko in meshes():
        g = f'{ASSETS}/textures/mob/{m.name}_glow.png'
        if Image.open(g).getchannel('A').getbbox() is None: os.remove(g)      # 빛나는 데가 없는 메시는 게임도 이 층을 그리지 않는다
        if preview: m.preview(f'{preview}/{m.name}.png', yaw=30, size=(760, 420) if 'wreck' in m.name else (560, 560))
        prop(m.name, ko, Model('old_concrete'), [], light=13 if 'crystal' in m.name else 0, solid=False); blocks[m.name]['mesh'] = True; item_def(m.name, 'rift:item/crystal')


if __name__ == '__main__':
    import sys; make(sys.argv[1])
