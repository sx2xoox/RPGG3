"""지하철: 역 재질, 스크린도어, 출입구, 역 이름판, 전동차. 역 목록은 게임과 같은 rift_metro.json 을 읽는다."""
from mesh import *
from kit import *

DATA = json.load(open(f'{RES}/rift_metro.json', encoding='utf-8'))['lines']


def cool(*names):
    """역 조명은 노랗게 물드는 블록 빛이라, 흰 타일이 희게 보이도록 미리 푸른 쪽으로 옮긴다."""
    for n in names:
        p = f'{ASSETS}/textures/block/metro_{n}.png'; a = np.array(Image.open(p).convert('RGBA'), float); a[..., :3] = np.clip(a[..., :3] * (.95, 1.02, 1.2), 0, 255); Image.fromarray(a.round().astype('uint8')).save(p)


def textures():
    t = Tex(16, c='#c3c6c5'); t.r(0, 15, 16, 1, '#a4a8a8'); t.r(15, 0, 1, 16, '#a4a8a8'); t.r(1, 1, 9, 5, '#cbcecc'); t.save('block/metro_floor')
    t = Tex(16, c='#8f9494'); t.r(0, 15, 16, 1, '#777c7d'); t.r(15, 0, 1, 16, '#777c7d'); t.r(1, 1, 9, 5, '#979c9b'); t.save('block/metro_floor_d')
    t = Tex(16, c='#d3d6d5'); t.r(0, 0, 16, 5, '#d9dcda'); t.r(0, 15, 16, 1, '#aeb3b3'); t.r(15, 0, 1, 16, '#b4b9b9'); t.save('block/metro_panel')
    t = Tex(16, c='#a9aeae')
    for x, y, c in ((0, 0, '#d6d8d6'), (8, 0, '#cfd2d0'), (0, 8, '#d1d4d2'), (8, 8, '#d8dad8')): t.r(x, y, 7, 7, c); t.r(x, y, 7, 1, lum(c, .08))
    t.save('block/metro_tile')
    t = Tex(16, c='#53575c'); t.r(0, 0, 16, 4, '#585c61'); t.r(0, 15, 16, 1, '#3f4348'); t.r(15, 0, 1, 16, '#44484d'); t.r(3, 8, 8, 4, '#4f5358'); t.save('block/metro_tunnel')
    t = Tex(16, c='#b4b8b8'); t.r(0, 0, 16, 1, '#969b9c'); t.r(0, 0, 1, 16, '#969b9c'); t.r(2, 2, 12, 5, '#babebd'); t.save('block/metro_ceiling')
    t = Tex(16, c='#3b3f44')
    for y in range(0, 16, 4): t.r(0, y, 16, 1, '#5b6066'); t.r(0, y + 3, 16, 1, '#26292d')
    t.save('block/metro_step')
    t = Tex(16, c='#1d2024'); t.r(0, 0, 16, 2, '#2a2e33'); t.save('block/metro_black')
    t = Tex(16, c='#1c5c61'); t.r(0, 0, 16, 4, '#21686d'); t.r(0, 13, 16, 3, '#174d52'); t.save('block/metro_teal')
    t = Tex(16, c=(0, 0, 0, 0)); g = (150, 196, 200, 46); t.r(0, 0, 16, 16, g)
    for y in range(3, 13): t.r(13 - y, y, 2, 1, (214, 236, 236, 96))
    t.save('block/metro_glass')
    t = Tex(16, c='#8a857c'); t.r(0, 0, 16, 5, '#938e85'); t.r(0, 15, 16, 1, '#6c6860'); t.r(15, 0, 1, 16, '#736f67'); t.save('block/metro_granite')
    for n, l in enumerate(DATA, 1):
        c = l['color']
        t = Tex(16, c='#d3d6d5'); t.r(0, 5, 16, 5, c); t.r(0, 5, 16, 1, lum(c, .18)); t.r(0, 15, 16, 1, '#aeb3b3'); t.r(15, 0, 1, 5, '#b4b9b9'); t.r(15, 10, 1, 6, '#b4b9b9'); t.save(f'block/metro_stripe_{n}')
        t = Tex(16, c='#d8dbd9'); t.r(0, 12, 16, 2, c); t.r(0, 15, 16, 1, '#b0b5b5'); t.save(f'block/metro_head_{n}')
    cool('floor', 'floor_d', 'panel', 'tile', 'ceiling', 'step', 'tunnel', 'stripe_1', 'stripe_2', 'head_1', 'head_2')


def blocks_():
    for n, ko in (('floor', '역 바닥'), ('floor_d', '역 어두운 바닥'), ('panel', '역 벽판'), ('tile', '역 타일'), ('tunnel', '터널 벽'), ('ceiling', '역 천장'), ('stripe_1', '1호선 벽띠'), ('stripe_2', '2호선 벽띠')): cube(f'metro_{n}', ko)
    # 선로: 침목과 레일 두 줄. 궤도 중심이 블록 경계(+8)에 온다. 레일은 z 방향
    m = Model('concrete_dark')
    for z in (1, 9): m.box(-6, 0, z, 22, 2, z + 5, 'm_concrete')
    for x in (-4, 20): m.box(x - 1.5, 2, 0, x + 1.5, 2.6, 16, 'm_dark'); m.box(x - .8, 2.6, 0, x + .8, 5, 16, 'm_steel')
    prop('metro_track', '선로', m, [], solid=False)
    m = Model('m_dark')          # 뒤(+z)가 벽
    for y in (2, 6, 10): m.box(0, y, 12, 16, y + 2, 14, 'm_rubber'); m.box(6, y - 1, 13, 8, y + 3, 16, 'm_steel_d')
    prop('metro_cable', '터널 배선', m, [], solid=False)
    m = Model('m_dark'); m.box(1, 5, 12, 15, 10, 16, 'm_steel_d'); m.box(2, 6, 11.6, 14, 9, 12, 'g_white', emit=15); prop('metro_lamp', '터널 등', m, [], light=11, solid=False)
    m = Model('m_white'); m.box(5, 14, 0, 11, 16, 16, 'm_white'); m.box(6, 13.4, 0, 10, 14, 16, 'g_white', emit=15); prop('metro_light', '역 천장등', m, [], light=15, solid=False)
    m = Model('m_steel_d')      # 천장 아래 배관
    m.oct(4, 9, 2.4, 0, 16, 'm_steel_d', 'z'); m.oct(11, 11, 1.6, 0, 16, 'm_dark', 'z'); m.box(1, 5, 7, 15, 6, 9, 'm_black'); m.box(2, 6, 7, 3, 16, 9, 'm_black'); m.box(13, 6, 7, 14, 16, 9, 'm_black'); prop('metro_pipe', '천장 배관', m, [], solid=False)

    # 스크린도어. 선로 쪽이 정면(-z). 가운데 블록에서 위아래로 한 칸씩 뻗는다
    m = Model('metro_black')
    for x in (0, 14.4): m.box(x, -16, 2, x + 1.6, 32, 5, 'm_dark')
    m.box(1.6, -16, 2.4, 14.4, -9, 4.6, 'm_steel_d'); m.box(1.6, 30, 2.4, 14.4, 32, 4.6, 'm_dark'); m.box(1.6, -9, 3.2, 14.4, 30, 3.8, 'metro_glass', uv=[0, 0, 16, 16], faces=('north', 'south'))
    m.box(4, 6, 3.9, 12, 7.2, 4.1, 'm_white', faces=('south',))
    prop('psd_fix', '스크린도어 고정벽', m, [(0, -16, 2, 16, 32, 5)])
    prop('psd_door', '스크린도어', Model('m_dark').box(0, 31.4, 2, 16, 32, 5, 'm_dark'), [(0, -16, 2, 16, 32, 5)]); blocks['psd_door']['door'] = True
    for n in (1, 2):
        m = Model(f'metro_head_{n}'); m.box(0, 0, 1, 16, 16, 7, f'metro_head_{n}', over={'up': 'm_dark', 'down': 'm_dark'}, emit=6); prop(f'metro_head_{n}', '승강장 띠 간판', m, [(0, 0, 1, 16, 16, 7)])

    # 계단과 에스컬레이터. 정면(-z)이 올라가는 쪽
    step = [(0, 0, 0, 16, 8, 16), (0, 8, 0, 16, 16, 8)]
    m = Model('metro_granite'); m.box(0, 0, 0, 16, 8, 16, 'metro_granite'); m.box(0, 8, 0, 16, 16, 8, 'metro_granite')
    m.box(0, 16, 6.6, 16, 16.1, 7.8, 'm_yellow', faces=('up',)); m.box(0, 8, 14.6, 16, 8.1, 15.8, 'm_yellow', faces=('up',)); prop('metro_stair', '역 계단', m, step)
    for d, ko in (('up', '올라가는'), ('down', '내려가는')):
        m = Model('metro_step')
        for y, z in ((0, 8), (8, 0)): m.box(0, y, z, 16, y + 8, z + 8, 'metro_step'); m.box(2, y + 8, z + 7.2, 14, y + 8.1, z + 8, 'm_yellow', faces=('up',))
        m.box(0, 0, 0, 16, 8, 8, 'metro_step')
        # 난간: 기울기 45도로 이어지는 옆판과 손잡이
        for x in (0, 14.6):
            m.box(x + .2, 12, -3.35, x + 1.2, 25, 19.35, 'm_steel', R=rx(45), o=(8, 12, 8))
            m.box(x - .1, 25, -3.35, x + 1.5, 26.6, 19.35, 'm_black', R=rx(45), o=(8, 12, 8))
        prop(f'metro_esc_{d}', f'{ko} 에스컬레이터', m, step); blocks[f'metro_esc_{d}']['belt'] = 1 if d == 'up' else -1
    m = Model('m_steel'); m.box(0, 0, 7, 16, 2, 9, 'm_steel_d'); m.box(0, 2, 7.7, 16, 14, 8.3, 'metro_glass', uv=[0, 0, 16, 12], faces=('north', 'south')); m.box(0, 14, 6.8, 16, 16, 9.2, 'm_steel')
    for x in (0, 15): m.box(x, 2, 7.2, x + 1, 14, 8.8, 'm_steel')
    prop('metro_fence', '역 유리 난간', m, [(0, 0, 7, 16, 18, 9)])
    m = Model('m_steel'); m.box(0, 0, -2, 4, 14, 18, 'm_steel'); m.box(0, 14, -3, 4, 15.4, 19, 'metro_black'); m.box(.8, 15.4, -1, 3.2, 15.8, 3, 'g_cyan', emit=15); m.box(4, 7, 7, 6.4, 12, 9, 'm_red'); m.box(.6, 9, -2.2, 3.4, 12, -2, 'g_green', emit=15, faces=('north',)); prop('metro_gate', '개찰구', m, [(0, 0, -2, 4, 16, 18)])
    m = Model('m_wood')
    for z in (3, 6.4, 9.8): m.box(-14, 7, z, 30, 8.4, z + 2.8, 'm_wood')
    for x in (-10, 24): m.box(x, 0, 4, x + 2, 7, 12, 'm_steel_d')
    prop('metro_bench', '승강장 의자', m, [(-14, 0, 3, 30, 8.4, 12.6)])


def signs():
    big, mid, small = font('Galmuri14', 15), font('Galmuri11-Bold', 12), font('Galmuri11', 12)
    for n, l in enumerate(DATA, 1):
        S = [s[0] for s in l['stops']]; c = l['color']
        for k, name in enumerate(S):
            # 승강장 이름판: 가운데 이 역, 양옆 이웃 역
            t = Tex(240, 48, '#eef0ee'); t.r(0, 38, 240, 6, c)
            t.text(name + '역', 120, 19, big, '#1f2327', 2)
            if k: t.text('← ' + S[k - 1], 36, 20, small, '#59616a')
            if k + 1 < len(S): t.text(S[k + 1] + ' →', 204, 20, small, '#59616a')
            t.save(f'block/metro_name_{n}_{k}')
            m = Model('metro_black'); m.box(-16, 1, .2, 32, 11 - .4, .9, f'metro_name_{n}_{k}', uv=[0, 0, 16, 16], faces=('north',), emit=13); m.box(-16, 1, .3, 32, 10.6, 1, 'metro_black', faces=('up', 'down', 'east', 'west'))
            prop(f'metro_name_{n}_{k}', f'{name}역 이름판', m, [], light=6, solid=False)
            for ex in (1, 2):
                t = Tex(128, 32, '#1f4f8f'); t.r(0, 0, 128, 2, '#2c64ad'); t.r(5, 7, 18, 18, '#f3f5f4'); t.r(8, 10, 12, 9, '#1f4f8f'); t.r(9, 20, 3, 2, '#1f4f8f'); t.r(16, 20, 3, 2, '#1f4f8f'); t.r(10, 12, 8, 4, '#f3f5f4')
                t.text(name + '역', 65, 16, big, '#f5f7f6', 1); t.r(107, 5, 17, 22, '#1b1d21'); t.text(str(ex), 115, 16, big, '#f2c230', 1); t.save(f'block/metro_gatesign_{n}_{k}_{ex}')
                # 입구 정면: 기둥 둘과 이름 간판. 정면(-z)이 들어가는 쪽
                m = Model('metro_teal')
                for x in (-16, 29): m.box(x, -16, 0, x + 3, 27, 3, 'metro_teal')
                m.box(-16, 27, -6, 32, 30, 16, 'metro_teal'); m.box(-14, 16, -1.4, 30, 27, .6, 'metro_black'); m.box(-14, 16, -1.5, 30, 27, -1.4, f'metro_gatesign_{n}_{k}_{ex}', uv=[0, 0, 16, 16], faces=('north',), emit=15)
                for x in (-15.6, 31): m.box(x, -16, 3, x + .6, 27, 16, 'metro_glass', uv=[0, 0, 16, 16], faces=('east', 'west'))
                m.box(0, 26, 5, 16, 27, 9, 'g_white', emit=15)
                prop(f'metro_front_{n}_{k}_{ex}', f'{name}역 {ex}번 출입구', m, [(-16, -16, 0, -13, 30, 16), (29, -16, 0, 32, 30, 16)], light=12)
            t = Tex(32, 96, '#17191c'); t.r(0, 0, 32, 25, '#f2c230'); t.r(7, 4, 18, 15, '#17191c'); t.r(9, 6, 14, 6, '#f2c230'); t.r(9, 20, 4, 2, '#17191c'); t.r(19, 20, 4, 2, '#17191c')
            word = name + '역'
            for i, ch in enumerate(word): t.text(ch, 16, 60 + (i - (len(word) - 1) / 2) * 13.5, small, '#f3f1e6')
            t.save(f'block/metro_pole_{n}_{k}')
            m = Model('metro_black'); m.box(3, -16, 5, 13, 32, 11, 'metro_black')
            for f, z in (('north', 4.9), ('south', 11)): m.box(3, 1, z, 13, 31, z + .1, f'metro_pole_{n}_{k}', uv=[0, 0, 16, 16], faces=(f,), emit=14)
            prop(f'metro_pole_{n}_{k}', f'{name}역 표지 기둥', m, [(3, -16, 5, 13, 32, 11)], light=7)
        # 방향 안내: 승강장 양쪽 끝 역
        for d, end in ((0, S[0]), (1, S[-1])):
            t = Tex(128, 32, '#1b1e22'); t.r(6, 8, 16, 16, c); t.text(str(n), 14, 16, mid, '#ffffff'); t.text(('← ' if d == 0 else '') + end + ' 방면' + (' →' if d else ''), 74, 16, small, '#f0f2f1'); t.save(f'block/metro_dir_{n}_{d}')
        t = Tex(128, 32, '#1b1e22'); t.text('나가는 곳', 74, 16, mid, '#f2c230'); t.r(6, 8, 16, 16, '#f2c230'); t.text('↑', 14, 16, mid, '#1b1e22'); t.save('block/metro_exit')
        t = Tex(128, 32, '#1b1e22'); t.r(6, 8, 16, 16, c); t.text(str(n), 14, 16, mid, '#ffffff'); t.text(l['name'] + ' 타는 곳', 74, 16, small, '#f0f2f1'); t.save(f'block/metro_way_{n}')
        for key, a, b in ((f'dir_{n}', f'metro_dir_{n}_1', f'metro_dir_{n}_0'), (f'way_{n}', f'metro_way_{n}', 'metro_exit')):
            m = Model('metro_black'); m.box(-12, 1, 7, 28, 11, 9, 'metro_black')
            for x in (-6, 21): m.box(x, 11, 7.5, x + 1, 16, 8.5, 'm_steel_d')
            m.box(-12, 1, 6.9, 28, 11, 7, a, uv=[0, 0, 16, 16], faces=('north',), emit=15); m.box(-12, 1, 9, 28, 11, 9.1, b, uv=[0, 0, 16, 16], faces=('south',), emit=15)
            prop(f'metro_{key}', '역 안내판', m, [], light=6, solid=False)
    # 출입구 지붕 토막: 뒤로 갈수록 낮아진다
    for k in range(1, 7):
        h, g = 27 - (k - 1) * 2.2, 27 - k * 2.2; m = Model('metro_teal')
        for x in (-16, 30): m.box(x, -16, 0, x + 2, 1, 16, 'metro_granite')
        if k % 2 == 0:
            for x in (-16, 29.6): m.box(x, 1, 6, x + 2.4, g, 9, 'metro_teal')
        for x in (-15.4, 30.8): m.box(x, 1, 0, x + .6, g, 16, 'metro_glass', uv=[0, 0, 16, 16], faces=('east', 'west'))
        a = math.degrees(math.atan2(2.2, 16)); m.box(-16, g - .2, -.3, 32, g + 2.6, 16.3, 'metro_teal', R=rx(a), o=(8, g + 1.1, 8))
        for x in (-16, 30): m.box(x, g - 2, -.1, x + 2, g, 16.1, 'metro_teal', R=rx(a), o=(8, g + 1.1, 8))
        if k % 2: m.box(2, g - 1, 5, 14, g - .3, 8, 'g_white', emit=15)
        prop(f'metro_roof_{k}', '지하철 출입구', m, [(-16, -16, 0, -14, 16, 16), (30, -16, 0, 32, 16, 16)], light=8 if k % 2 else 0)
    m = Model('metro_granite'); m.box(-16, -16, 0, 32, 1, 2, 'metro_granite'); m.box(-16, 1, .7, 32, 13, 1.3, 'metro_glass', uv=[0, 0, 16, 16], faces=('north', 'south')); m.box(-16, 13, -.6, 32, 16, 2, 'metro_teal'); prop('metro_back', '지하철 출입구 뒷벽', m, [(-16, -16, 0, 32, 16, 2)])
    # 노선도
    t = Tex(352, 192, '#eef0ee'); t.r(0, 0, 352, 20, '#2b3036'); t.text('노선도', 176, 10, mid, '#f2f4f3')
    X = [26 + 43 * i for i in range(8)]; Y = [30, 46, 62, 78, 104, 128, 160, 178]; cx, cy = X[3], Y[4]
    t.r(0, 139, 352, 11, '#c3d9e6'); t.text('한강', 326, 144, small, '#5f8296')
    t.r(X[0], cy - 2, X[-1] - X[0], 5, DATA[0]['color']); t.r(cx - 2, Y[0], 5, Y[-1] - Y[0], DATA[1]['color'])
    dot = lambda x, y, r: (t.r(x - r, y - r, 2 * r + 1, 2 * r + 1, '#1f2327'), t.r(x - r + 1, y - r + 1, 2 * r - 1, 2 * r - 1, '#ffffff'))
    for i, (nme, _) in enumerate(DATA[0]['stops']):
        dot(X[i], cy, 5 if i == 3 else 3); t.text(nme, X[i] + (22 if i == 3 else 0), cy + (13 if i == 3 else -13), small, '#2b3036')
    for i, (nme, _) in enumerate(DATA[1]['stops']):
        if i != 4: dot(cx, Y[i], 3); t.text(nme, cx + 24, Y[i], small, '#2b3036')
    t.save('block/metro_map')
    m = Model('metro_black'); m.box(-14, -4, 14.8, 30, 22, 16, 'metro_black'); m.box(-13, -3, 14.7, 29, 21, 14.8, 'metro_map', uv=[0, 0, 16, 16], faces=('north',), emit=13); prop('metro_map', '노선도', m, [], light=6, solid=False)
    m = Model('metro_black'); m.box(-10, 0, 6, 26, 12, 10, 'metro_black')
    for x in (-4, 19): m.box(x, 12, 7.5, x + 1, 16, 8.5, 'm_steel_d')
    m.box(-9, 1, 5.9, 25, 11, 6, 'm_glass', faces=('north',), emit=6); m.box(-9, 1, 10, 25, 11, 10.1, 'm_glass', faces=('south',), emit=6); prop('metro_lcd', '열차 안내 화면', m, [], light=5, solid=False)


TC = {'silver': '#a9afb4', 'silver_l': '#c0c5c9', 'roof': '#767c82', 'under': '#33373c', 'cream': '#d5d2c8', 'floor': '#7b8084', 'seat': '#3c5f8d', 'steel': '#b8bdc1', 'dark': '#24282d', 'glass': '#1d2830', 'ceil': '#dfe0db', 'lamp': '#fff3d4', 'white': '#eef6f4', 'red': '#e0483c', 'frame': '#4a5057'}


def paint(mat, w, h, r, phase, bright=False, seam=0, line=None, **o):
    c = rgb(TC.get(mat, mat)); T = Image.new('RGBA', (w, h), c); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(T)
    if mat in ('lamp', 'white', 'red'): return T, T.copy()
    if h >= 4 and mat != 'dark': d.line((0, 0, w, 0), fill=lum(c, .12)); d.line((0, h - 1, w, h - 1), fill=lum(c, -.16))
    if mat == 'glass':
        for y in range(h): d.line((w * 2 // 3 - y, y, w * 2 // 3 - y + max(1, w // 6), y), fill=lum(c, .12))
    for k in range(1, seam + 1): x = w * k // (seam + 1); d.line((x, 0, x, h), fill=lum(c, -.2))
    return T, G


def car(name, color, head):
    """한 칸 240 x 56. 원점은 레일 바닥, 앞은 -z. 문은 z=-80, 0, 80."""
    m = Mesh(name); m.bone('body', (0, 0, 0)); H, W, F, R = 118, 28, 16, 60
    for b in ('rp', 'rm', 'lp', 'lm'): m.bone(b, (0, 0, 0))
    B = lambda x0, y0, z0, x1, y1, z1, mat, bone='body', **o: m.box(bone, ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), (abs(x1 - x0), abs(y1 - y0), abs(z1 - z0)), mat, **o)
    I = dict(bright=True)

    def wall(s, z0, z1, y0, y1, out, inn, bone='body', at=W, t=2.2, **o):
        """옆벽 한 장: 바깥 면과 안쪽 면, 구멍 가장자리."""
        a, b = s * at, s * (at - t); q = ((a, y1, z0), (a, y0, z0), (a, y0, z1), (a, y1, z1)); p = ((b, y1, z1), (b, y0, z1), (b, y0, z0), (b, y1, z0))
        m.quad(bone, q[::-1] if s > 0 else q, out, **o); m.quad(bone, p[::-1] if s > 0 else p, inn, **I)
        m.quad(bone, ((a, y1, z0), (a, y1, z1), (b, y1, z1), (b, y1, z0)) if s < 0 else ((b, y1, z0), (b, y1, z1), (a, y1, z1), (a, y1, z0)), 'frame'); m.quad(bone, ((a, y0, z1), (a, y0, z0), (b, y0, z0), (b, y0, z1)) if s < 0 else ((b, y0, z1), (b, y0, z0), (a, y0, z0), (a, y0, z1)), 'frame')
        for z, f in ((z0, 0), (z1, 1)):
            e = ((a, y1, z), (a, y0, z), (b, y0, z), (b, y1, z)); m.quad(bone, e if (s > 0) != bool(f) else e[::-1], 'frame')
    front = -H + (18 if head else 0)
    for s in (1, -1):
        edges = [front, -96, -64, -16, 16, 64, 96, H]
        for k in range(0, 8, 2):
            z0, z1 = edges[k], edges[k + 1]
            wall(s, z0, z1, 12, 26, 'silver', 'cream', seam=(z1 - z0) // 24); wall(s, z0, z1, 26, 31, color, 'cream'); wall(s, z0, z1, 48, R - 4, 'silver_l', 'cream')
            for a, b in ((z0, z0 + 3), (z1 - 3, z1)) + ((((z0 + z1) / 2 - 1.5, (z0 + z1) / 2 + 1.5),) if z1 - z0 > 30 else ()): wall(s, a, b, 31, 48, 'silver', 'cream')
            # 긴 의자와 손잡이 기둥
            if z1 - z0 > 30:
                B(s * (W - 2.2), F + 6, z0 + 3, s * (W - 10), F + 8.4, z1 - 3, 'seat', **I); B(s * (W - 2.2), F + 8.4, z0 + 3, s * (W - 4), F + 17, z1 - 3, 'seat', seam=5, **I); B(s * (W - 3), F, z0 + 5, s * (W - 7), F + 6, z1 - 5, 'steel', **I)
                for z in (z0 + 2, z1 - 2): B(s * (W - 10.6), F, z - .6, s * (W - 9.4), R - 5, z + .6, 'steel', **I)
            B(s * 11.4, R - 8, z0, s * 12.4, R - 7, z1, 'steel', **I)
            for z in np.arange(z0 + 5, z1 - 3, 8): B(s * 11.7, R - 11, z - .3, s * 12.1, R - 8, z + .3, 'under', **I); B(s * 11.6, R - 12.6, z - 1, s * 12.2, R - 11, z + 1, 'cream', **I)
        for z in (-80, 0, 80):
            wall(s, z - 16, z + 16, 52, R - 4, 'silver_l', 'cream'); wall(s, z - 16, z + 16, 12, F, 'under', 'floor')
            for bone, a, b in (('rm' if s > 0 else 'lm', z - 16, z), ('rp' if s > 0 else 'lp', z, z + 16)):
                o = dict(bone=bone, at=W - .5, t=1.2); wall(s, a, b, F, 26, 'silver_l', 'steel', **o); wall(s, a, b, 26, 31, color, 'steel', **o); wall(s, a, b, 47, 52, 'silver_l', 'steel', **o); wall(s, a, a + 3, 31, 47, 'silver_l', 'steel', **o); wall(s, b - 3, b, 31, 47, 'silver_l', 'steel', **o)
        # 둥근 지붕 모서리
        m.quad('body', [(s * W, R - 4, front), (s * W, R - 4, H), (s * (W - 6), R, H), (s * (W - 6), R, front)][::1 if s < 0 else -1], 'roof')
    m.quad('body', ((-W + 6, R, front), (-W + 6, R, H), (W - 6, R, H), (W - 6, R, front))[::-1], 'roof', seam=0)
    m.quad('body', ((-W, R - 4.2, front), (-W, R - 4.2, H), (W, R - 4.2, H), (W, R - 4.2, front)), 'ceil', **I)
    m.quad('body', ((-W, F, front), (-W, F, H), (W, F, H), (W, F, front))[::-1], 'floor', **I)
    for x in (-9, 9): B(x - 1.6, R - 5, front + 6, x + 1.6, R - 4.3, H - 6, 'lamp')
    B(-W + 1, 11, front, W - 1, F - .4, H, 'under')
    for z in (-70, 70): B(-20, 3, z - 24, 20, 11, z + 24, 'dark')
    B(-22, 4, -34, 22, 11, 34, 'under'); B(-14, R, -50, 14, R + 5, 50, 'roof', seam=4)

    def end(z, f):       # 칸 사이 통로가 있는 끝벽. f: 바깥 방향
        for a, b, y0, y1 in ((-W, -11, 12, R - 4), (11, W, 12, R - 4), (-11, 11, 50, R - 4)):
            q = ((b, y1, z), (b, y0, z), (a, y0, z), (a, y1, z)); m.quad('body', q if f < 0 else q[::-1], 'silver'); p = z - f * 2; q = ((b, y1, p), (b, y0, p), (a, y0, p), (a, y1, p)); m.quad('body', q[::-1] if f < 0 else q, 'cream', **I)
        for x in (-11.5, 11.5): B(x - .8, F, z - f * 2, x + .8, 50, z + f * 2, 'dark')
        B(-12, 49, z - f * 2, 12, 51, z + f * 2, 'dark')
    end(H, 1)
    if head:
        # 운전실 칸막이와 비스듬한 앞면
        m.quad('body', ((-W, R - 4, front + 1), (-W, F, front + 1), (W, F, front + 1), (W, R - 4, front + 1)), 'cream', **I); B(-8, F, front + 1, 8, 50, front + 1.6, 'steel', **I)
        lo, hi = -H, front - 4; P = lambda x, y: (x, y, lo + (hi - lo) * max(0, y - 30) / (R - 4 - 30))
        X = [-W + 3, -W + 8, W - 8, W - 3]
        def strip(y0, y1, mats, inset=0):
            for i, mt in enumerate(mats):
                if mt: m.quad('body', (P(X[i + 1], y1), P(X[i + 1], y0), P(X[i], y0), P(X[i], y1)), mt)
        strip(6, 18, ('dark',) * 3); strip(18, 26, ('silver_l',) * 3); strip(26, 31, (color,) * 3); strip(31, 53, ('silver_l', 'glass', 'silver_l')); strip(53, R - 4, ('dark',) * 3)
        for s in (1, -1):
            for y0, y1, mt in ((6, 18, 'dark'), (18, 26, 'silver'), (26, 31, color), (31, 53, 'silver'), (53, R - 4, 'silver_l')):
                q = (P(s * (W - 3), y1), P(s * (W - 3), y0), (s * W, y0, front), (s * W, y1, front)); m.quad('body', q if s < 0 else q[::-1], mt)
            B(s * 13, 20, lo - .5, s * 21, 24, lo + 1, 'white'); B(s * 9, 20.6, lo - .4, s * 12, 23.4, lo + 1, 'red')
        q = ((-W, R - 4, front), (W, R - 4, front), P(W - 3, R - 4), P(-W + 3, R - 4)); m.quad('body', q, 'roof'); m.quad('body', q[::-1], 'roof')
        q = ((-W + 6, R, front), (W - 6, R, front), P(W - 5, R - 4), P(-W + 5, R - 4)); m.quad('body', q, 'roof'); m.quad('body', q[::-1], 'roof')
    else: end(-H, -1)
    m.paint(paint, W=512); m.export(); return m


def leaf():
    m = Mesh('psd_leaf'); m.bone('body', (0, 0, 0)); B = lambda x0, y0, x1, y1, mat: m.box('body', ((x0 + x1) / 2, (y0 + y1) / 2, 0), (x1 - x0, y1 - y0, 1.6), mat)
    B(0, 0, 16, 7, 'silver'); B(0, 45, 16, 47.4, 'frame'); B(0, 7, 1.8, 45, 'frame'); B(14.2, 7, 16, 45, 'frame'); B(1.8, 21, 14.2, 22, 'silver_l')
    m.paint(paint); os.remove(f'{ASSETS}/textures/mob/psd_leaf_glow.png'); m.export()


def make():
    textures(); blocks_(); signs(); leaf()
    for n, l in enumerate(DATA, 1): car(f'metro_head_{n}', l['color'], True); car(f'metro_mid_{n}', l['color'], False)
