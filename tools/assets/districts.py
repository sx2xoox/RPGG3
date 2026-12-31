"""도심 바깥 구역: 아파트 단지, 시장과 골목, 한강, 항만. 규격은 실물(1블록 = 1m)에 맞춘다."""
from mesh import *
from signs import box_sign

FULL = [(0, 0, 0, 16, 16, 16)]


# ---------------------------------------------------------------- 재질

def materials():
    def clump(n, c, hi, lo):
        t = Tex(16, c=c)
        for x, y, w, h in ((1, 1, 6, 3), (9, 6, 6, 3), (3, 11, 5, 3)): t.r(x, y, w, h, hi)
        for x, y, w, h in ((8, 2, 5, 2), (1, 7, 6, 2), (10, 12, 5, 2)): t.r(x, y, w, h, lo)
        t.save(f'block/{n}')
    clump('turf', '#566b3c', '#5c7241', '#506437'); clump('soil', '#5d4b39', '#64513f', '#564534'); clump('trail', '#8a7a62', '#908068', '#83735c'); clump('sand', '#a89a7c', '#aea083', '#a19375')
    clump('woodland', '#4a5a38', '#50613d', '#445333')
    # 도장한 아파트 외벽: 층마다 도장 줄눈 하나
    for n, c in (('apt_white', '#b9bab7'), ('apt_grey', '#97999b'), ('apt_beige', '#bdb09a'), ('apt_brown', '#77675f'), ('apt_blue', '#6f8494'), ('apt_green', '#7d9184'), ('apt_ochre', '#b0905e')):
        t = Tex(16, c=c); t.r(0, 0, 16, 6, lum(c, .035)); t.r(3, 9, 9, 4, lum(c, -.03)); t.save(f'block/{n}')
    t = Tex(16, c='#a9abaa')      # 측벽의 세로 골 패널
    for x in (0, 4, 8, 12): t.r(x, 0, 1, 16, '#959797'); t.r(x + 1, 0, 1, 16, '#b5b7b5')
    t.save('block/apt_rib')
    t = Tex(16, c='#9c9a95'); t.r(0, 0, 16, 1, '#b1afa9'); t.r(0, 7, 16, 1, '#7d7b77'); t.r(0, 8, 16, 1, '#aba9a3'); t.r(0, 15, 16, 1, '#7d7b77'); t.r(7, 0, 1, 7, '#85837f'); t.r(12, 8, 1, 7, '#85837f'); t.save('block/granite')
    t = Tex(16, c='#6f7072')      # 견치석 옹벽
    for x, y, c in ((0, 0, '#7b7c7e'), (8, 0, '#717274'), (4, 8, '#787a7b'), (12, 8, '#6c6d70')):
        for dx in (0, -16): t.r(x + dx, y, 7, 7, c); t.r(x + dx, y, 7, 1, lum(c, .14)); t.r(x + dx, y + 6, 7, 1, lum(c, -.18))
    t.save('block/stone_wall')
    for n, c in (('path_red', '#7e4238'), ('path_green', '#4c6a4f')):
        t = Tex(16, c=c); t.r(1, 2, 7, 4, lum(c, .04)); t.r(8, 9, 6, 4, lum(c, -.05)); t.save(f'block/{n}')
    t = Tex(16, c='#85847f'); t.r(0, 0, 16, 5, '#8a8984'); t.r(3, 9, 9, 4, '#7f7e79'); t.r(0, 15, 16, 1, '#6b6a66'); t.r(15, 0, 1, 16, '#6f6e6a'); t.save('block/quay')
    # 골판: 세로 골. 물 자국은 넓은 띠로만
    def sheet(n, c, stain=None):
        t = Tex(16, c=c)
        for x in range(0, 16, 4): t.r(x, 0, 1, 16, lum(c, -.24)); t.r(x + 1, 0, 1, 16, lum(c, .13)); t.r(x + 3, 0, 1, 16, lum(c, -.10))
        if stain:
            for x, y, w, h in stain: t.im.paste(Image.blend(t.im.crop((x, y, x + w, y + h)), Image.new('RGBA', (w, h), rgb('#7a4a31')), .55), (x, y))
        t.save(f'block/{n}')
    sheet('sheet_grey', '#868b8e'); sheet('sheet_rust', '#7f8284', ((2, 0, 3, 13), (9, 0, 2, 9), (11, 0, 2, 5))); sheet('sheet_green', '#5b7466'); sheet('sheet_roof', '#5d666d'); sheet('sheet_blue', '#4a6880')
    CONT = {'red': '#8a3c33', 'blue': '#2f557d', 'green': '#47614d', 'yellow': '#a5813c', 'white': '#a7a89f', 'orange': '#a6532f'}
    for n, c in CONT.items():
        sheet(f'cont_{n}', c); base = Image.open(f'{ASSETS}/textures/block/cont_{n}.png')
        for part, y in (('t', 0), ('b', 13)):
            t = Tex(16); t.im.paste(base); t.r(0, y, 16, 3, lum(c, -.10)); t.r(0, y, 16, 1, lum(c, .16)); t.r(0, y + 2, 16, 1, lum(c, -.3)); t.save(f'block/cont_{n}_{part}')
        t = Tex(48, c=c)         # 문짝 두 장과 잠금봉
        t.r(0, 0, 48, 2, lum(c, .12)); t.r(0, 45, 48, 3, lum(c, -.25)); t.r(0, 0, 2, 48, lum(c, -.2)); t.r(46, 0, 2, 48, lum(c, -.2)); t.r(23, 2, 2, 43, lum(c, -.4))
        for y in (14, 28): t.r(3, y, 19, 1, lum(c, -.16)); t.r(26, y, 19, 1, lum(c, -.16))
        for x in (7, 17, 30, 40):
            t.r(x, 3, 1, 42, '#a9abaa'); t.r(x + 1, 3, 1, 42, lum(c, -.35))
            for y in (5, 41): t.r(x - 1, y, 3, 2, '#77797a')
            t.r(x - 2 if x < 24 else x, 24, 4, 2, '#8d8f90')
        t.r(28, 7, 9, 3, lum(c, .55)); t.r(28, 11, 6, 1, lum(c, .45)); t.save(f'block/cont_{n}_door')
        cube(f'cont_{n}', '컨테이너'); cube(f'cont_{n}_t', '컨테이너 상단', top=f'cont_{n}'); cube(f'cont_{n}_b', '컨테이너 하단', top=f'cont_{n}')
        m = Model(f'cont_{n}'); m.box(-16, -16, 15, 32, 32, 15.9, f'cont_{n}_door', fit=True, faces=('north',)); prop(f'cont_{n}_door', '컨테이너 문', m, [], solid=False)
    for n, ko in (('turf', '잔디'), ('woodland', '숲 바닥'), ('soil', '흙'), ('trail', '흙길'), ('sand', '모래'), ('granite', '화강석'), ('path_red', '자전거길'), ('path_green', '산책로'), ('quay', '안벽 콘크리트'), ('concrete', '콘크리트'), ('sheet_roof', '골판 지붕'), ('sheet_blue', '파란 골판 지붕'), ('sheet_green', '녹색 골판 지붕')):
        if n != 'concrete' : cube(n, ko)
        cube(f'{n}_low', f'{ko} 반단', tex=n, h=8)
    for n, ko in (('apt_white', '아파트 백색 도장'), ('apt_grey', '아파트 회색 도장'), ('apt_beige', '아파트 베이지 도장'), ('apt_brown', '아파트 갈색 도장'), ('apt_blue', '아파트 청회색 도장'), ('apt_green', '아파트 녹회색 도장'), ('apt_ochre', '아파트 황토 도장'), ('apt_rib', '측벽 골 패널'), ('stone_wall', '견치석 옹벽'), ('sheet_grey', '골판 외벽'), ('sheet_rust', '녹슨 골판 외벽')):
        cube(n, ko)
    t = Tex(16, c='#6d7379'); t.r(0, 0, 16, 2, '#858b90'); t.r(0, 14, 16, 2, '#51575d'); t.r(0, 6, 16, 4, '#676d73'); t.save('block/girder'); cube('girder', '강재 거더')
    t = Tex(16, c='#3a4d33'); t.r(0, 0, 16, 16, '#3c5035')
    for x, y, w, h in ((1, 1, 6, 5), (8, 3, 7, 5), (2, 8, 6, 6), (10, 10, 5, 5)): t.r(x, y, w, h, '#47603c'); t.r(x + 1, y, w - 2, 2, '#587349'); t.r(x, y + h, w, 1, '#2e3f2a')
    t.save('block/hedge'); cube('hedge', '회양목 울타리', h=13)
    # 아스팔트 경사로(1/8 단)
    for h in range(2, 16, 2): cube(f'asphalt_{h}', '아스팔트 경사', tex='asphalt', h=h)


def marks():
    W, Y = '#d6d7d3', '#d0a02f'

    def flat(name, ko, tex, y, a=0, b=0, c=16, d=16):
        m = Model('asphalt'); m.box(a, y, b, c, y, d, tex, fit=True, faces=('up',)); m.ambient = False; prop(name, ko, m, [], solid=False)
    for h in range(2, 16, 2): flat(f'mark_center_{h}', '중앙선', 'mk_yellow', h - 15.95); flat(f'mark_side_{h}', '백색 실선', 'mk_side', h - 15.95)
    t = Tex(16, c='#000000', a=0); t.r(0, 0, 2, 16, W); t.save('block/mk_park'); flat('mark_park', '주차 구획선', 'mk_park', -1.95)
    t = Tex(16, c='#000000', a=0); t.r(0, 0, 2, 16, W); t.r(0, 0, 16, 2, W); t.save('block/mk_parkend'); flat('mark_parkend', '주차 구획선 끝', 'mk_parkend', -1.95)
    flat('mark_lane', '자전거길 차선', 'mk_dash', .06); flat('mark_lane_yellow', '자전거길 중앙선', 'mk_yellow', .06)
    t = Tex(16, c='#000000', a=0); t.r(1, 0, 3, 16, '#4b4d50'); t.r(2, 0, 1, 16, '#8b8f93'); t.r(12, 0, 3, 16, '#4b4d50'); t.r(13, 0, 1, 16, '#8b8f93'); t.save('block/mk_rail'); flat('mark_rail', '크레인 레일', 'mk_rail', .06)
    t = Tex(32, 48, '#000000', 0); d = t.d         # 자전거 그림
    for x in (3, 19): d.ellipse((x, 25, x + 10, 35), outline=rgb(W), width=2)
    for a in ((8, 30, 13, 20), (13, 20, 21, 20), (13, 20, 16, 30), (8, 30, 16, 30), (16, 30, 22, 20), (24, 30, 21, 17), (11, 18, 15, 18), (20, 16, 25, 16)): d.line(a, fill=rgb(W), width=2)
    t.save('block/mk_bike'); flat('mark_bike', '자전거 표시', 'mk_bike', .07, 0, -4, 16, 20)
    m = Model('hazard'); m.box(0, -2, 5, 16, .4, 11, 'hazard'); m.box(0, .4, 6.4, 16, 1.4, 9.6, 'hazard'); prop('speed_bump', '과속방지턱', m, [(0, 0, 5, 16, 1, 11)])


def water():
    """물결: 가로로 긴 잔물결 몇 줄이 천천히 흐른다. 바닐라의 얼룩 무늬를 대신한다."""
    F, d = 16, os.path.join(RES, 'assets/minecraft/textures/block'); os.makedirs(d, exist_ok=True)
    for name, S, rows in (('water_still', 32, ((3, 2, 13, 0), (9, 18, 10, 1), (15, 7, 15, 0), (21, 24, 9, 1), (27, 12, 12, 0))), ('water_flow', 64, ((3, 2, 22, 0), (15, 36, 18, 1), (27, 12, 26, 0), (39, 44, 16, 1), (51, 22, 24, 0)))):
        im = Image.new('RGBA', (S, S * F), (150, 156, 162, 205)); D = ImageDraw.Draw(im)
        for f in range(F):
            for y, x, w, k in rows:
                sway = round(3 * math.sin(2 * math.pi * f / F + y)); grow = round(2 * math.sin(2 * math.pi * f / F + x)); y2 = (y + (S * f // F if S == 64 else 0)) % S
                for a in range(x + sway - grow, x + sway + w + grow):
                    im.putpixel((a % S, f * S + y2), (196, 203, 210, 212) if k == 0 else (178, 185, 192, 208))
                    if S > y2 + 1 and x + sway + 2 < a < x + sway + w - 2: im.putpixel((a % S, f * S + y2 + 1), (134, 140, 147, 205))
        im.save(f'{d}/{name}.png'); save_json(f'{d}/{name}.png.mcmeta', {'animation': {'frametime': 6, 'interpolate': True}})


# ---------------------------------------------------------------- 단지

def apartment():
    # 발코니 난간: 외벽에 붙는 세로살
    m = Model('m_steel_d'); m.box(0, 11, 13.2, 16, 12.2, 14.6, 'm_steel_d'); m.box(0, 1, 13.4, 16, 2, 14.4, 'm_steel_d'); m.box(0, -1, 13, 16, .4, 16, 'm_concrete')
    for x in (1, 4.2, 7.4, 10.6, 13.8): m.box(x, 2, 13.6, x + .8, 11, 14.2, 'm_steel_d')
    prop('balcony_rail', '발코니 난간', m, [(0, 0, 13, 16, 12, 16)], solid=False)
    f = font('Galmuri14', 30)
    for d in range(10):           # 동 번호: 숫자 하나가 가로 1.5m, 세로 2m
        t = Tex(32, 48, '#000000', 0); [t.text(str(d), 15 + k % 2, 24 + k // 2, f, '#2f3438') for k in range(4)]; t.save(f'block/num_{d}')
        m = Model('apt_white'); m.box(-8, -10, 15.9, 24, 32, 15.92, f'num_{d}', fit=True, faces=('north',)); prop(f'num_{d}', f'동 번호 {d}', m, [], solid=False)
    t = Tex(48, 16, '#2c3238'); t.text('경비실', 24, 8, font('Galmuri11', 12), '#e8ebea', 2); t.save('block/sign_guard')
    m = Model('m_dark'); m.box(-8, 3, 12, 24, 14, 15.9, 'm_dark', over={'north': 'sign_guard'}, fit=True, emit=0); prop('sign_guard', '간판: 경비실', m, [], solid=False)
    # 차단기: 팔 길이 3m
    t = Tex(48, 16, '#d8dad7');
    for x in range(0, 48, 12): t.r(x, 0, 6, 16, '#c04a3c')
    t.save('block/gate_arm')
    m = Model('m_yellow'); m.box(3, 0, 4, 13, 15, 12, 'm_yellow'); m.box(3.4, 15, 4.4, 12.6, 16.4, 11.6, 'm_dark'); m.box(5, 9, 3.8, 11, 13, 4, 'm_black', faces=('north',)); m.box(-16, 11.4, 5.4, 8, 13.6, 6.4, 'gate_arm', fit=True); m.box(-16, 0, 5.6, -15, 11.4, 6.2, 'm_steel_d'); m.oct(8, 12.5, 1.6, 3.2, 5.4, 'm_steel_d', axis='z')
    prop('gate_bar', '주차 차단기', m, [(3, 0, 4, 13, 16, 12), (-16, 0, 5, 3, 14, 7)])
    m = Model('m_steel'); m.box(5, 0, 5, 11, 20, 11, 'm_dark'); m.box(5.6, 12, 4.8, 10.4, 18, 5, 'g_cyan', emit=8, faces=('north',)); m.box(5.6, 6, 4.8, 10.4, 8, 5, 'm_steel'); m.box(5.6, 12, 11, 10.4, 18, 11.2, 'g_cyan', emit=8, faces=('south',)); m.box(5.6, 6, 11, 10.4, 8, 11.2, 'm_steel'); prop('ticket_post', '주차 인식기', m, [(5, 0, 5, 11, 16, 11)], light=4)
    m = Model('m_concrete'); m.box(2, 0, 6, 14, 1.6, 9, 'm_concrete'); m.box(3, 1.6, 6.4, 5, 1.7, 8.6, 'm_yellow', faces=('up',)); m.box(11, 1.6, 6.4, 13, 1.7, 8.6, 'm_yellow', faces=('up',)); prop('wheel_stop', '차량 멈춤턱', m, [(2, 0, 6, 14, 2, 9)], solid=False)
    # 긴 의자(1.8m)
    m = Model('m_wood')
    for z in (4.4, 7, 9.6): m.box(-6, 6.6, z, 22, 7.6, z + 2.1, 'm_wood')
    for y in (9.4, 12): m.box(-6, y, 12.6, 22, y + 2, 13.5, 'm_wood', R=rx(9), o=(8, 7, 13))
    for x in (-4, 18.6): m.box(x, 0, 4.6, x + 1.4, 6.6, 6, 'm_dark'); m.box(x, 0, 11, x + 1.4, 14, 12.4, 'm_dark'); m.box(x, 5.6, 5, x + 1.4, 6.6, 12, 'm_dark')
    prop('bench', '긴 의자', m, [(-6, 0, 4, 22, 8, 13)])
    m = Model('m_steel_d'); m.oct(8, 8, 2, 0, 13, 'm_steel_d'); m.oct(8, 8, 2.1, 9, 11, 'm_white'); m.oct(8, 8, 1.6, 13, 14, 'm_steel_d'); prop('bollard', '차량 진입 방지 말뚝', m, [(6, 0, 6, 10, 14, 10)])
    # 공원등: 둥근 등 두 개
    m = Model('m_dark'); m.oct(8, 8, 1.2, 0, 13, 'm_dark'); m.box(-1, 10, 7.4, 17, 11, 8.6, 'm_dark')
    for x in (-1, 17): m.oct(x, 8, 1.4, 11, 12, 'm_dark'); m.oct(x, 8, 3.2, 12, 17.5, 'g_warm', emit=15); m.oct(x, 8, 2.2, 17.5, 18.6, 'm_dark')
    prop('park_lamp', '공원등', m, [(7, 0, 7, 9, 16, 9)], light=14)
    m = Model('m_dark'); m.oct(8, 8, 1.2, 0, 16, 'm_dark'); prop('park_pole', '공원등 기둥', m, [(6, 0, 6, 10, 16, 10)])
    # 자전거 보관대
    m = Model('m_steel')
    for k, c in ((0, 'm_red'), (8, 'm_blue')):
        x = k + 4
        for z in (-1, 15): m.oct(4.4, z, 4.4, x - .5, x + .5, 'm_rubber', axis='x'); m.oct(4.4, z, 3.6, x - .55, x + .55, 'm_steel_d', axis='x')
        m.box(x - .5, 4, 5.5, x + .5, 5, 15, c); m.box(x - .5, 4.4, 5.6, x + .5, 12, 6.6, c, R=rx(-14), o=(x, 4.4, 6)); m.box(x - .5, 10, 0, x + .5, 11, 8, c); m.box(x - .5, 4, -1, x + .5, 14, 0, c, R=rx(12), o=(x, 4.4, -1)); m.box(x - 1.3, 12.2, 5, x + 1.3, 13.2, 10, 'm_black'); m.box(x - 3, 13.4, .6, x + 3, 14.2, 1.6, 'm_dark')
    m.box(-1, 0, 6, 17, 1, 7, 'm_steel'); m.box(-1, 7, 6.2, 17, 8, 7, 'm_steel'); prop('bikes', '자전거 보관대', m, [(0, 0, 0, 16, 13, 16)])

    # 놀이터
    R, B, Yl, G = 'm_red', 'm_blue', 'm_yellow', 'm_teal'
    m = Model(B)
    for x in (-14, 6):
        for z in (-10, 10): m.oct(x, z, 1.2, 0, 32, B)
    m.box(-14, 14, -10, 6, 15.4, 10, Yl)
    for z in (-10, 10): m.box(-14, 22, z - .5, 6, 23, z + .5, R); m.box(-14, 17, z - .5, 6, 18, z + .5, R)
    for a in (45, -45): m.box(-17 if a > 0 else -4, 27, -13, -4 if a > 0 else 9, 28.2, 13, R, R=rz(a * .8), o=(-4, 27.5, 0)) if False else None
    m.at(rz(38), (-4, 32, 0)); m.box(-15, -1.2, -12, 0, 0, 12, R); m.at(rz(-38), (-4, 32, 0)); m.box(0, -1.2, -12, 15, 0, 12, R); m.at()
    m.at(rz(-34), (6, 15, 0)); m.box(0, -1, -4.5, 25, 0, 4.5, Yl); m.box(0, 0, -5.3, 25, 3, -4.5, R); m.box(0, 0, 4.5, 25, 3, 5.3, R); m.at()
    for i in range(4): m.box(-9 , 2 + i * 3.4, -12 - (3 - i) * 0 - 1, 1, 3 + i * 3.4, -10, G)
    for x in (-10, 1): m.box(x, 0, -12.6, x + 1, 24, -11.6, G)
    prop('play_tower', '미끄럼틀', m, [(-15, 0, -11, 7, 15.4, 11), (7, 0, -5, 16, 9, 5)])
    m = Model(B)
    for x in (-14, 30):
        for a in (16, -16): m.oct(x, 8, 1, 0, 31, B) if False else m.box(x - .8, 0, 7.2, x + .8, 31, 8.8, B, R=rx(a), o=(x, 31, 8))
    m.oct(30.6, 8, 1.2, -15, 31, Yl, axis='x')
    for x in (-1, 17):
        for d in (-3, 3): m.box(x + d - .25, 7, 7.75, x + d + .25, 30, 8.25, 'm_steel')
        m.box(x - 4, 6, 6, x + 4, 7, 10, R)
    prop('swing', '그네', m, [], solid=False)
    m = Model(G); m.oct(8, 8, 2, 0, 7, 'm_steel_d'); m.at(rz(9), (8, 8, 8)); m.box(-22, -1, -2.4, 22, 1, 2.4, G); m.box(-22, 1, -3, -15, 2, 3, R); m.box(15, 1, -3, 22, 2, 3, Yl); m.box(-13, 1, -.5, -12, 5, .5, 'm_steel_d'); m.box(12, 1, -.5, 13, 5, .5, 'm_steel_d'); m.at(); prop('seesaw', '시소', m, [(-8, 0, 5, 24, 8, 11)])
    # 나무: 은행잎(가을 직전의 누런 초록)과 숲의 짙은 잎
    base = json.load(open(f'{ASSETS}/models/block/leaves.json'))
    for n, ko, tint in (('leaves_gold', '은행잎', (1.24, 1.06, .74)), ('leaves_deep', '숲 잎', (.80, .84, .86)), ('leaves_pine', '솔잎', (.62, .74, .80))):
        a = np.asarray(Image.open(f'{ASSETS}/textures/block/leaves.png').convert('RGBA')).astype(float); a[..., :3] = np.clip(a[..., :3] * tint, 0, 255); os.makedirs(f'{ASSETS}/textures/block', exist_ok=True); Image.fromarray(a.astype('uint8')).save(f'{ASSETS}/textures/block/{n}.png')
        m = Model(n); m.ambient = False; m.save(n); j = json.loads(json.dumps(base).replace('block/leaves"', f'block/{n}"'))
        if n in ('leaves_deep', 'leaves_pine'): j['elements'] = j['elements'][:2] + j['elements'][4:5]      # 숲은 많이 심으므로 판을 줄인다
        prop(n, ko, m, solid=False, shape=[]); save_json(f'{ASSETS}/models/block/{n}.json', j)


# ---------------------------------------------------------------- 시장과 골목

def market():
    # 아케이드 지붕: 폭 14 를 반쪽 7칸으로 나눈 완만한 아치. 갈비 한 줄과 비치는 판
    t = Tex(16, c='#b7c8cc', a=96); t.r(0, 0, 16, 1, (150, 164, 170, 190)); t.r(0, 8, 16, 1, (150, 164, 170, 150)); t.r(1, 1, 6, 7, (205, 219, 222, 104)); t.save('block/polycarb')
    W, RISE = 7 * 16, 44
    prof = lambda x: RISE * (1 - ((W - x) / W) ** 2)      # x: 바깥 끝 0 → 가운데 W
    for i in range(7):
        x0, x1 = i * 16, (i + 1) * 16; y0, y1 = prof(x0), prof(x1); a = math.degrees(math.atan2(y1 - y0, 16)); L = math.hypot(16, y1 - y0); base = int(y0 // 16) * 16
        m = Model('m_steel').at(rz(a), (0, y0 - base, 0)); m.box(0, 0, 0, L, .5, 16, 'polycarb', faces=('up', 'down'), uv=[0, 0, 16, 16]); m.box(0, -1.4, 7.2, L, 0, 8.8, 'm_steel_d'); m.at()
        m.ambient = False; prop(f'arcade_{i}', '아케이드 지붕', m, [], solid=False)
        m2 = Model('m_steel').at(rz(a), (0, y0 - base, 0)); m2.box(0, 0, 0, L, .5, 16, 'polycarb', faces=('up', 'down'), uv=[0, 0, 16, 16]); m2.box(0, -3, 6.4, L, 0, 9.6, 'm_steel'); m2.at()
        m2.box(0, -base + 0 if i == 0 else 0, 6.8, 16, 1.2 if i == 0 else .01, 9.2, 'm_steel_d') if i == 0 else None
        m2.ambient = False; prop(f'arcade_rib_{i}', '아케이드 지붕 갈비', m2, [], solid=False)
    print('아케이드 높이', [int(prof(i * 16) // 16) for i in range(7)])
    m = Model('m_steel'); m.box(5, 0, 5, 11, 16, 11, 'm_steel'); m.box(4, 0, 6.6, 12, 16, 9.4, 'm_steel_d'); prop('steel_post', '철골 기둥', m, [(4, 0, 4, 12, 16, 12)])
    m = Model('m_steel'); m.box(0, 6, 5, 16, 16, 11, 'm_steel'); m.box(0, 6, 4.2, 16, 7.4, 11.8, 'm_steel_d'); m.box(0, 14.6, 4.2, 16, 16, 11.8, 'm_steel_d'); prop('steel_beam', '철골 보', m, [(0, 6, 4, 16, 16, 12)])

    # 좌판: 기울인 나무 상자 셋에 과일을 줄지어 쌓는다
    def stall(n, ko, cols, fish=False):
        m = Model('m_wood'); m.box(-7, 0, 1, 23, 7, 14, 'm_card_d'); m.box(-8, 7, 0, 24, 8, 15, 'm_wood')
        for k, (c, hi, r) in enumerate(cols):
            X = -7.6 + k * 10.6; m.at(rx(-20), (X, 8.4, 0)); R = lambda *v: v
            m.box(0, 0, 0, 10, 1, 15, 'm_card'); m.box(0, 0, -.6, 10, 3.4, 0, 'm_card'); m.box(0, 0, 15, 10, 3.4, 15.6, 'm_card'); m.box(-.3, 0, 0, .3, 3.4, 15, 'm_card'); m.box(9.7, 0, 0, 10.3, 3.4, 15, 'm_card')
            nx, nz = int(9.4 // (2 * r)), int(14.6 // (2 * r)); sx, sz = 9.4 / nx, 14.6 / nz
            if fish:
                for a in range(4):
                    for b in range(2): x = 1 + a * 2.3; z = .8 + b * 7.2; m.box(x, 1.1, z, x + 1.7, 2.2, z + 5, hi if (a + b) % 2 else c, R=ry(12), o=(x, 1, z + 2)); m.box(x + .2, 1.3, z + 5, x + 1.5, 1.9, z + 6.4, c, R=ry(12), o=(x, 1, z + 2))
                continue
            for a in range(nx):
                for b in range(nz):
                    lift = 1.6 if (a + b) % 2 else 1.1; cx, cz = .3 + sx * (a + .5), .2 + sz * (b + .5); e = r * .82
                    m.box(cx - e, lift, cz - e, cx + e, lift + e * 1.7, cz + e, hi if (a * 2 + b) % 3 == 0 else c, R=ry(45 * (a % 2)) @ rx(45 * (b % 2)))
            m.at()
        prop(n, ko, m, [(-8, 0, 0, 24, 13, 16)])
    pal = {'f_red': '#b8372e', 'f_red_l': '#d25a45', 'f_orange': '#d9812c', 'f_orange_l': '#eaa045', 'f_yellow': '#d9b13c', 'f_yellow_l': '#ecce66', 'f_green': '#4f8a3c', 'f_green_l': '#79ad52', 'f_purple': '#57386c', 'f_purple_l': '#775491', 'f_white': '#cfd3bf', 'f_white_l': '#e8eadb', 'f_dark': '#3c4a2c', 'f_dark_l': '#56683c', 'f_silver': '#8b9aa4', 'f_silver_l': '#b7c4ca', 'm_basin': '#9b3a34', 'm_tarp': '#33689a'}
    for n, c in pal.items(): t = Tex(16, c=c); t.r(0, 0, 16, 5, lum(c, .12)); t.r(0, 11, 16, 5, lum(c, -.14)); t.save(f'block/{n}')
    F = lambda c, r: (f'f_{c}', f'f_{c}_l', r)
    stall('stall_fruit', '과일 좌판', (F('red', 1.7), F('orange', 1.6), F('yellow', 1.8))); stall('stall_fruit2', '제철 과일 좌판', (F('orange', 2), F('red', 1.4), F('purple', 1.4)))
    stall('stall_veg', '채소 좌판', (F('green', 2.3), F('white', 2.1), F('dark', 1.7))); stall('stall_veg2', '나물 좌판', (F('white', 1.7), F('green', 1.6), F('red', 1.3))); stall('stall_fish', '생선 좌판', (F('silver', 1.5), F('white', 1.8), F('silver', 1.8)), True)
    # 고무 대야
    m = Model('m_basin')
    for x, z, c, f in ((3, 5, 'm_basin', 'f_green'), (13, 10, 'm_tarp', 'f_white')): m.oct(x, z, 5.4, 0, 1, c); [m.box(x - 2.4, .6, z - 6, x + 2.4, 5, z - 5, c, R=ry(45 * k), o=(x, 0, z)) for k in range(8)]; m.oct(x, z, 4.6, 1, 3.6, f)
    prop('basins', '고무 대야', m, [(-2, 0, 0, 18, 5, 16)], solid=False)
    # 플라스틱 상자
    def crates(n, lay):
        m = Model('m_red')
        for c, x, y, z in lay:
            m.box(x, y, z, x + 12, y + 1, z + 9, c)
            for a in ((x, y, z, x + 12, y + 7, z + .8), (x, y, z + 8.2, x + 12, y + 7, z + 9), (x, y, z, x + .8, y + 7, z + 9), (x + 11.2, y, z, x + 12, y + 7, z + 9)): m.box(*a, c)
            m.box(x + 2, y + 2.4, z - .05, x + 10, y + 4, z, 'm_black', faces=('north',)); m.box(x + 4, y + 5, z - .05, x + 8, y + 6, z, 'm_black', faces=('north',))
        prop(n, '플라스틱 상자', m, [(1, 0, 3, 15, 16, 14)])
    crates('crates_a', (('m_blue', 2, 0, 4), ('m_red', 1.6, 7.1, 4.4), ('m_yellow', 2.2, 14.2, 3.9))); crates('crates_b', (('m_green', 2, 0, 4), ('m_blue', 2.4, 7.1, 3.8))); crates('crates_c', (('m_red', 1.4, 0, 4), ('m_red', 2, 7.1, 4.2)))
    # 줄 전구
    m = Model('m_black'); m.box(0, 13.8, 7.8, 16, 14.2, 8.2, 'm_black')
    for x in (4, 12): m.box(x - .3, 11, 7.7, x + .3, 14, 8.3, 'm_black'); m.oct(x, 8, 1.3, 8, 11, 'g_warm', emit=15)
    prop('bulbs', '줄 전구', m, [], light=13, solid=False)
    # 시장 간판
    f = font('Galmuri14', 15)
    for n, s, bg, fg in (('produce', '야채 과일', '#e6e2d2', '#2f7a43'), ('banchan', '반찬', '#e9e4d6', '#a83a2e'), ('meat', '정육점', '#a3322c', '#fff0e2'), ('fish', '싱싱수산', '#24587c', '#eaf4f7'), ('rice', '떡집', '#e7dcc4', '#6a3b22'), ('mill', '참기름 방앗간', '#c99a34', '#2c2016'), ('bowl', '그릇 도매', '#d9dcd6', '#2b4566'), ('side', '분식', '#c7502f', '#fff2d2'), ('mart', '골목슈퍼', '#d7ddd9', '#1f6f5c'), ('repair', '수선집', '#4d5a66', '#eceae0')):
        t = Tex(96, 32, bg); t.r(0, 0, 96, 2, lum(bg, -.25)); t.r(0, 29, 96, 3, lum(bg, -.25)); t.text(s, 48, 15, f, fg, 1 if len(s) < 6 else 0); t.save(f'block/sign_{n}')
        prop(f'sign_{n}', f'간판: {s}', box_sign(f'sign_{n}', 11), [(0, 0, 8.6, 16, 16, 16)], light=7)
    for n, w, s, bg, fg, ko in (('market', 112, '성수 골목시장', '#24423a', '#f3e6bf', '시장 입구 간판'), ('dock', 64, '제3부두', '#e5e7e3', '#22282d', '부두 표지판'), ('safety', 64, '안전제일', '#e4e8e2', '#1f7a4a', '안전 표지판'), ('cargo', 80, '화물 취급장', '#e5e7e3', '#22282d', '화물 표지판')):
        t = Tex(w, 32, bg); t.r(0, 0, w, 1, lum(bg, -.35)); t.r(0, 31, w, 1, lum(bg, -.35)); t.r(0, 0, 1, 32, lum(bg, -.35)); t.r(w - 1, 0, 1, 32, lum(bg, -.35)); t.text(s, w / 2, 16, f, fg, 1); t.save(f'block/sign_{n}')
        k = 48 / w * 32; m = Model('m_steel_d'); m.box(-16, 8 - k / 2, 14.6, 32, 8 + k / 2, 15.9, 'm_steel_d', over={'north': f'sign_{n}'}, fit=True, emit=9 if n == 'market' else 2); prop(f'sign_{n}', ko, m, [], light=6 if n == 'market' else 0, solid=False)
    # 철대문(2m)과 담장 위 화분
    t = Tex(32, 48, '#3b4247')
    for x in (2, 17): t.r(x, 3, 13, 42, '#444c52'); t.r(x + 1, 24, 11, 19, '#3b4247'); t.r(x, 3, 13, 1, '#59626a'); [t.r(x + 2 + k * 3, 6, 1, 16, '#6a747b') for k in range(4)]; t.r(x + 5, 12, 3, 3, '#7c868c')
    t.r(15, 0, 2, 48, '#24292d'); t.r(18, 25, 1, 4, '#c5a552'); t.save('block/iron_gate')
    m = Model('m_dark'); m.box(0, 0, 6, 32, 32, 8, 'iron_gate', fit=True); m.box(-1, 0, 5, 0, 32, 9, 'm_dark'); m.box(32, 0, 5, 32, 32, 9, 'm_dark'); prop('iron_gate', '철대문', m, [(0, 0, 5, 32, 32, 9)])
    m = Model('m_ceramic')
    for x, z, r, h, k in ((3, 5, 3, 6, 0), (11, 10, 3.6, 8, 1)):
        m.oct(x, z, r, 0, h, 'm_ceramic' if k else 'm_basin'); m.oct(x, z, r + .5, h - 1.4, h, 'm_ceramic' if k else 'm_basin')
        for i in range(6): m.box(x - 3.4, h, z - .5, x + 3.4, h + 7 + i % 3 * 1.4, z + .5, ('m_leaf', 'm_leaf_l', 'm_leaf_d')[i % 3], R=ry(i * 30 + 10) @ rx(12), o=(x, h, z))
    prop('pots', '골목 화분', m, [(0, 0, 1, 15, 14, 14)])


# ---------------------------------------------------------------- 항만 소품

def port():
    t = Tex(64, c='#000000', a=0)
    for k in range(0, 64, 8):
        for i in range(64): t.im.putpixel((i, (i + k) % 64), rgb('#a3a9ad')); t.im.putpixel((i, (k - i) % 64), rgb('#7d8387'))
    t.save('block/chain')
    m = Model('m_steel'); m.box(0, 0, 7.9, 16, 16, 8.1, 'chain', fit=True, faces=('north', 'south')); m.oct(8, 8, .9, 0, 16, 'm_steel'); prop('chain_fence', '철망 울타리', m, [(0, 0, 7, 16, 16, 9)])
    m = Model('m_steel'); m.box(0, 0, 7.9, 16, 12, 8.1, 'chain', uv=[0, 4, 16, 16], faces=('north', 'south')); m.oct(8, 8, .9, 0, 12, 'm_steel'); m.box(0, 11.4, 7.5, 16, 12.4, 8.5, 'm_steel'); m.box(7.4, 11.5, 7.4, 8.6, 17.5, 8.6, 'm_steel', R=rx(-35), o=(8, 12, 8))
    for k in (1.6, 3.4, 5.2): m.box(0, 12 + k * .82, 8 - k * .57 - .15, 16, 12.3 + k * .82, 8 - k * .57 + .15, 'm_dark')
    prop('chain_top', '철망 울타리 윗단', m, [(0, 0, 7, 16, 16, 9)])
    m = Model('m_yellow'); m.oct(8, 8, 5, 0, 1.4, 'm_yellow'); m.oct(8, 8, 3, 1.4, 7, 'm_yellow'); m.box(1.5, 7, 5, 14.5, 10, 11, 'm_yellow'); m.oct(8, 8, 3.4, 9, 10.6, 'm_yellow'); prop('mooring', '계선주', m, [(3, 0, 3, 13, 10, 13)])
    m = Model('hazard'); m.box(-4, 0, 5, 20, 5, 11, 'hazard'); prop('quay_curb', '차막이', m, [(-4, 0, 5, 20, 5, 11)])
    m = Model('m_rubber'); m.box(4, -16, 10, 12, 16, 16, 'm_rubber'); m.box(3, 10, 12, 13, 12, 16, 'm_black'); m.box(3, -12, 12, 13, -10, 16, 'm_black'); prop('fender', '방충재', m, [(4, 0, 10, 12, 16, 16)])
    # 조명탑
    m = Model('m_steel')
    for x in (2, 14):
        for z in (2, 14): m.box(x - .8, 0, z - .8, x + .8, 16, z + .8, 'm_steel')
    for z in (2, 14): m.box(-.4, 7.6, z - .35, 16.4, 8.4, z + .35, 'm_steel_d', R=rz(52), o=(8, 8, z)); m.box(2, 0, z - .4, 14, .8, z + .4, 'm_steel_d')
    for x in (2, 14): m.box(x - .35, 7.6, -.4, x + .35, 8.4, 16.4, 'm_steel_d', R=rx(52), o=(x, 8, 8)); m.box(x - .4, 0, 2, x + .4, .8, 14, 'm_steel_d')
    prop('mast', '조명탑', m, FULL)
    m = Model('m_steel'); m.box(-10, 0, -4, 26, 1, 20, 'm_steel_d'); [m.box(x, 1, z, x + .8, 9, z + .8, 'm_steel_d') for x in (-10, 25) for z in (-4, 19)]
    for r in (0, 7.4):
        for i in range(4):
            for z, a in ((-4, 1), (20, -1)): x = -8 + i * 8.6; m.box(x, 2.4 + r, z - 1, x + 7, 8.4 + r, z + 1, 'm_dark'); m.box(x + .6, 3 + r, z - 1.1 if a > 0 else z + 1, x + 6.4, 7.8 + r, z - 1 if a > 0 else z + 1.1, 'g_warm', emit=15, fit=True, faces=('north' if a > 0 else 'south',))
    prop('flood_head', '조명탑 등', m, [(0, 0, 0, 16, 8, 16)], light=15)
    m = Model('m_steel'); m.oct(8, 8, 5, 0, 4, 'm_steel'); m.oct(8, 8, 7.6, 4, 11, 'm_steel'); m.oct(8, 8, 5.6, 11, 13, 'm_steel_d'); prop('roof_vent', '지붕 환풍기', m, [(1, 0, 1, 15, 12, 15)])
    m = Model('m_wood')
    for x in (-3, 6.5, 16): m.box(x, 0, -2, x + 3, 1.6, 18, 'm_wood')
    for z in (-2, 2, 6, 10, 14.6): m.box(-3, 1.6, z, 19, 2.4, z + 3, 'm_wood')
    for x, y, z, c in ((-2.5, 2.4, -1.5, 0), (8.2, 2.4, -1.5, 1), (-2.5, 2.4, 8.2, 1), (8.2, 2.4, 8.2, 0), (-2, 11.4, -1, 1), (8, 11.4, 7.6, 0)): m.box(x, y, z, x + 10.4, y + 9, z + 9.4, 'm_card' if c else 'm_card_d'); m.box(x + 4.4, y, z - .05, x + 6, y + 9.05, z + 9.45, 'm_cream')
    prop('pallet', '적재 팔레트', m, [(-3, 0, -2, 19, 16, 18)])
    m = Model('hazard'); m.box(0, 0, 3, 16, 13, 13, 'm_concrete'); m.box(-.05, 5, 2.95, 16.05, 10, 13.05, 'hazard'); prop('jersey', '방호벽', m, [(0, 0, 3, 16, 13, 13)])
    m = Model('m_steel'); m.box(0, 0, 13, 16, 1.4, 16, 'm_steel_d'); [m.box(x, 0, 14, x + 1, 14, 15, 'm_steel') for x in (2, 10)]; m.box(0, 12.6, 14, 16, 14, 15.2, 'm_steel'); m.box(0, 6.6, 14.2, 16, 7.6, 15, 'm_steel'); prop('bridge_rail', '교량 난간', m, [(0, 0, 13, 16, 14, 16)])
    m = Model('m_wood'); m.box(-4, 11, 2, 20, 12.2, 14, 'm_wood')
    for z in (-4, 16): m.box(-4, 6, z, 20, 7, z + 4, 'm_wood')
    for x in (-1, 15): m.box(x, 0, 7.2, x + 1.4, 11, 8.8, 'm_dark'); m.box(x, 5, -3, x + 1.4, 6, 19, 'm_dark')
    prop('picnic', '야외 탁자', m, [(-4, 0, -4, 20, 12, 20)])
    # 시장 손수레: 철제 틀에 나무 바닥, 바퀴 둘, 떡 상자 두 개
    m = Model('m_steel'); m.box(1, 6, -2, 15, 7.2, 18, 'm_wood'); m.box(0.4, 5.4, -2.6, 1.6, 8, 18.6, 'm_steel_d'); m.box(14.4, 5.4, -2.6, 15.6, 8, 18.6, 'm_steel_d')
    m.box(0.4, 5.4, 17.8, 15.6, 11, 18.8, 'm_steel_d')
    for x in (0.4, 14.4): m.box(x, 7, -9, x + 1.2, 8.2, -2.6, 'm_steel'); m.box(x, 0, -2.4, x + 1.2, 5.4, -1.2, 'm_steel')
    m.box(0.4, 7, -9.8, 15.6, 8.2, -8.8, 'm_dark')
    for x in (-1.4, 15.8): m.box(x, 0, 7, x + 1.6, 9, 13, 'm_dark'); m.box(x, 1.5, 5.5, x + 1.6, 7.5, 14.5, 'm_dark'); m.box(x - .05, 3, 8.5, x + 1.65, 6, 11.5, 'm_steel')
    m.box(2.5, 7.2, 1, 13.5, 11.5, 9, 'm_cream'); m.box(2.5, 7.2, 9.6, 13.5, 11.5, 16.8, 'm_cream'); m.box(3.2, 11.5, 1.8, 12.8, 14.6, 9.4, 'm_card')
    prop('cart', '손수레', m, [(0, 0, -2, 16, 12, 18)])


# ---------------------------------------------------------------- 큰 구조물(메시)

COL = {'steel': '#7f868c', 'steel_d': '#596067', 'steel_w': '#a4a9ab', 'dark': '#2c3137', 'cable': '#8d9498', 'orange': '#b9702c', 'cab': '#b8bcba', 'glass': '#26343f', 'navy': '#26333f', 'boot': '#6f2f2a', 'deck': '#5c4a44', 'white': '#c2c5c0', 'lamp': '#ffdf9e', 'red': '#ff5a48', 'conc': '#8d8b86', 'tank': '#9da2a2', 'chim_r': '#93392f', 'chim_w': '#bfc0ba',
       'c0': '#8a3c33', 'c1': '#2f557d', 'c2': '#47614d', 'c3': '#a5813c', 'c4': '#a7a89f', 'c5': '#a6532f'}


def painter(mat, w, h, r, phase, rib=0, win=0, **o):
    c = rgb(COL[mat]); T = Image.new('RGBA', (w, h), c); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(T)
    if mat in ('lamp', 'red'): return T, T.copy()
    # 큰 면만 위는 밝게 아래는 어둡게, 폭이 넓으면 판 이음매
    if h >= 4: d.rectangle((0, 0, w - 1, max(0, h // 5 - 1)), fill=lum(c, .07)); d.rectangle((0, h - max(1, h // 5), w - 1, h - 1), fill=lum(c, -.12))
    if rib:
        for x in range(0, w, rib): d.line((x, 0, x, h), fill=lum(c, -.25)); d.line((x + 1, 0, x + 1, h), fill=lum(c, .10))
    elif w >= 24:
        for x in range(12, w - 4, 16): d.line((x, 0, x, h), fill=lum(c, -.14))
    if win:
        g = ImageDraw.Draw(G)
        for y in range(3, h - 3, 6):
            for i, x in enumerate(range(3, w - 4, 6)):
                lit = (i * 5 + y) % 4 == 0; q = (x, y, x + 3, y + 2); d.rectangle(q, fill=rgb('#e8c988') if lit else rgb('#22303a')); g.rectangle(q, fill=rgb('#e8c988')) if lit else None
    return T, G


class Big(Mesh):
    """큰 구조물용: 그림 1픽셀이 덮는 길이(texel)를 늘리고, 면 하나의 그림 크기를 제한한다."""
    def __init__(self, name, texel=3): super().__init__(name); self.k = texel; self.bone('b', (0, 0, 0))

    def quad(self, bone, p, mat, size=None, **o):
        p = [np.array(v, float) for v in p]; w, h = np.linalg.norm(p[3] - p[0]), np.linalg.norm(p[1] - p[0]); w2, h2 = np.linalg.norm(p[2] - p[1]), np.linalg.norm(p[2] - p[3])
        super().quad(bone, p, mat, (int(np.clip(round(max(w, w2) / self.k), 1, 200)), int(np.clip(round(max(h, h2) / self.k), 1, 200))), **o)

    # 아래는 블록 단위 좌표
    def b(self, x0, y0, z0, x1, y1, z1, mat, **o): self.box('b', ((x0 + x1) * 8, (y0 + y1) * 8, (z0 + z1) * 8), ((x1 - x0) * 16, (y1 - y0) * 16, (z1 - z0) * 16), mat, **o)

    def beam(self, a, b, t, mat, t2=None): self.limb('b', np.array(a, float) * 16, np.array(b, float) * 16, (t * 16, (t2 or t) * 16), (t * 16, (t2 or t) * 16), mat)

    def done(self, W=256): self.paint(painter, W=W); self.export()


def gantry():
    """안벽 크레인. 레일은 x 방향, 붐은 북쪽(바다)으로 나간다. 원점은 뒷다리 줄 가운데."""
    m = Big('gantry'); S, D, g = 'steel', 'steel_d', 15       # g: 앞뒤 다리 간격
    for x in (-7, 7):
        for z in (0, -g):
            m.b(x - 1.6, .5, z - .7, x + 1.6, 1.8, z + .7, 'orange'); m.b(x - .7, 1.8, z - .7, x + .7, 25, z + .7, S)
            for k in (-1, 1): m.b(x + k - .4, 0, z - .35, x + k + .4, .7, z + .35, 'dark')
        m.b(x - .5, 9, -g, x + .5, 10.2, 0, S); m.beam((x, 10.5, -.4), (x, 23, -g + .4), .6, D); m.b(x - .6, 24, -g - .6, x + .6, 25.4, .6, S)
    for z in (0, -g): m.b(-7, 7.6, z - .5, 7, 8.8, z + .5, S); m.b(-7, 24, z - .6, 7, 25.4, z + .6, S)
    for k in (-1, 1): m.beam((k * 6.6, 9, 0), (0, 23.6, 0), .5, D)
    for x in (-2.4, 2.4):          # 붐: 두 줄 거더
        m.b(x - .5, 25.4, -44, x + .5, 27.2, 13, S); m.b(x - .06, 28.2, -43.5, x + .06, 28.3, 12.6, D)
        for z in range(-43, 13, 4): m.b(x - .05, 27.2, z - .05, x + .05, 28.3, z + .05, D)
    for z in range(-42, 13, 6): m.b(-2, 25.7, z - .25, 2, 26.2, z + .25, D)
    for x in (-2.4, 2.4):          # 탑과 당김대
        m.beam((x, 27, -g), (x * .5, 40, -g + 2), .8, S); m.beam((x, 27, 0), (x * .5, 40, -g + 2), .6, S)
        m.beam((x * .5, 40, -g + 2), (x, 27.2, -30), .28, D); m.beam((x * .5, 40, -g + 2), (x, 27.2, -42), .28, D); m.beam((x * .5, 40, -g + 2), (x, 27.2, 11), .28, D)
    m.b(-1.8, 39.6, -g + 1.4, 1.8, 40.6, -g + 2.6, S); m.b(-.25, 40.6, -g + 1.8, .25, 41.1, -g + 2.3, 'red')
    m.b(-3.4, 27.4, 1, 3.4, 31, 9, 'cab', rib=4); m.b(-3.6, 31, .8, 3.6, 31.4, 9.2, D)      # 기계실
    m.b(-2, 24.6, -27, 2, 25.4, -23, 'orange'); m.b(2, 21.6, -26.4, 4, 24.2, -23.6, 'cab'); m.b(1.95, 22.2, -26.45, 4.05, 23.6, -25, 'glass')   # 트롤리와 운전실
    for x in (-1.4, 1.4):
        for z in (-26, -24): m.b(x - .05, 14, z - .05, x + .05, 24.6, z + .05, 'dark')
    m.b(-3, 13.2, -26.2, 3, 14, -23.8, 'orange'); m.b(-3.1, 12.6, -26.3, -2.5, 13.4, -23.7, 'orange'); m.b(2.5, 12.6, -26.3, 3.1, 13.4, -23.7, 'orange')
    for i in range(12): m.b(7.8 if i % 2 else 8.8, 1.8 + i * 1.9, -1.6, 8.8 if i % 2 else 9.8, 2 + i * 1.9, 1.6, D)      # 오르는 계단참
    for x in (7.9, 9.7): m.b(x - .06, 1, 1.5, x + .06, 25, 1.62, D)
    for z in (-40, -32, -19, 10): m.b(-2.2, 25.1, z - .3, -1.4, 25.4, z + .3, 'lamp'); m.b(1.4, 25.1, z - .3, 2.2, 25.4, z + .3, 'lamp')
    m.b(-.2, 27.2, -43.9, .2, 27.7, -43.5, 'red'); m.done(512)


def bridge():
    # 사장교 케이블: 주탑 꼭대기에서 상판 양 끝으로. 원점은 상판 높이, 주탑 가운데
    m = Big('bridge_cable', 6)
    for x in (-7.4, 7.4):
        for i in range(11):
            y, z = 41 - i * 1.7, 58 - i * 4.6
            for k in (-1, 1): m.beam((x * 1.12, y, k * 1.6), (x, .9, k * z), .16, 'cable')
    for x in (-8.5, 8.5): m.b(x - .25, 47, -.25, x + .25, 47.6, .25, 'red')
    m.done()
    # 닐센 아치: 경간 88, 솟음 20
    m = Big('bridge_arch', 5); N, L, H = 16, 44, 20
    P = lambda i: (-L + 2 * L * i / N, H * (1 - (2 * i / N - 1) ** 2) + .4)
    for x in (-7.4, 7.4):
        for i in range(N): (a, ya), (b, yb) = P(i), P(i + 1); m.beam((x, ya, a), (x, yb, b), 1.1, 'steel_w', 1.3)
        for i in range(1, N):
            a, y = P(i); m.beam((x, .4, a), (x, y, a), .3, 'steel_w')
            if 2 <= i <= N - 2: q = P(i + (1 if i < N / 2 else -1)); m.beam((x, .4, a), (x, q[1], q[0]), .18, 'cable')
    for i in range(3, N - 2):
        a, y = P(i); m.beam((-7.4, y, a), (7.4, y, a), .5, 'steel_w')
        if i < N - 3: b, yb = P(i + 1); m.beam((-7.4, y, a), (7.4, yb, b), .3, 'steel_w')
    for x in (-7.4, 7.4): m.b(x - .25, H + 1, -.25, x + .25, H + 1.6, .25, 'red')
    m.done()


def ship():
    """접안한 컨테이너선. 선수가 북쪽, 길이 96, 폭 18. 원점은 수면 높이의 배 가운데."""
    m = Big('ship', 5); H = 9; A = 8.6
    # 선체 단면을 이어 붙인다: (z, 갑판 반폭, 수선 반폭, 갑판 높이)
    sec = [(-50, .4, .2, H + 3), (-46, 4.4, 1.2, H + 2.6), (-41, 7.4, 4.2, H + 2), (-34, A, 7.6, H + .4), (-30, A, A, H), (36, A, A, H), (42, A, 7.4, H), (46, 7.6, 5, H)]
    for (z0, a0, w0, h0), (z1, a1, w1, h1) in zip(sec, sec[1:]):
        for s in (1, -1):
            lo0, lo1 = (s * w0, -3, z0), (s * w1, -3, z1); f0, f1 = 5 / 12, 5 / 12
            mid = lambda w, a, h, z, y: (s * (w + (a - w) * (y + 3) / (h + 3)), y, z)
            for ya, yb, c in ((-3, 1.2, 'boot'), (1.2, None, 'navy')):
                p = [mid(w0, a0, h0, z0, yb if yb else h0), mid(w0, a0, h0, z0, ya), mid(w1, a1, h1, z1, ya), mid(w1, a1, h1, z1, yb if yb else h1)]
                q = p if s < 0 else [p[3], p[2], p[1], p[0]]
                m.quad('b', [np.array(v) * 16 for v in (q if s < 0 else q)], c)
        m.quad('b', [np.array(v) * 16 for v in ((-a0, h0, z0), (-a1, h1, z1), (a1, h1, z1), (a0, h0, z0))], 'deck')
    m.quad('b', [np.array(v) * 16 for v in ((7.6, H, 46), (5, -3, 46), (-5, -3, 46), (-7.6, H, 46))][::-1], 'navy')
    m.quad('b', [np.array(v) * 16 for v in ((7.6, H, 46), (5, -3, 46), (-5, -3, 46), (-7.6, H, 46))], 'navy')
    r = random.Random(7)
    for bay, z in enumerate((-29, -16, -3, 10)):
        for i in range(6):
            for k in range(r.choice((1, 2, 2, 3)) + (1 if bay in (1, 2) else 0)): x = -8.1 + i * 2.7; m.b(x, H + .4 + k * 2.7, z, x + 2.6, H + 3.05 + k * 2.7, z + 12.2, f'c{r.randrange(6)}', rib=3)
    m.b(-8, H, 26, 8, H + 15, 34, 'white', win=1); m.b(-9, H + 15, 25.4, 9, H + 18, 33, 'white', win=1); m.b(-8, H + 18, 26, 8, H + 18.5, 33, 'steel_d'); m.b(-3, H, 36, 3, H + 14, 41, 'orange'); m.b(-3.1, H + 9, 35.9, 3.1, H + 11.6, 41.1, 'white')
    m.b(-.3, H + 18.5, 29, .3, H + 25, 29.6, 'steel_w'); m.b(-2.4, H + 22, 29.1, 2.4, H + 22.4, 29.5, 'steel_w'); m.b(-.2, H + 25, 29.1, .2, H + 25.5, 29.5, 'red'); m.b(-.25, H + 3, -44, .25, H + 11, -43.5, 'steel_w'); m.b(-.3, H + 11, -44.1, .3, H + 11.6, -43.5, 'lamp')
    for x in (-8.3, 8.3): m.b(x - .06, H + 1.1, -30, x + .06, H + 1.2, 45, 'steel_w'); [m.b(x - .06, H, z - .06, x + .06, H + 1.1, z + .06, 'steel_w') for z in range(-30, 46, 5)]
    m.done(512)


def tanks():
    def cyl(m, r, y0, y1, r1, mat, n=20, cap=None, **o):
        q = [(math.cos(2 * math.pi * i / n), math.sin(2 * math.pi * i / n)) for i in range(n + 1)]
        for (a, b), (c, d) in zip(q, q[1:]):
            m.quad('b', [np.array(v) * 16 for v in ((c * r1, y1, d * r1), (c * r, y0, d * r), (a * r, y0, b * r), (a * r1, y1, b * r1))][::1], mat, **o)
            if cap is not None: m.quad('b', [np.array(v) * 16 for v in ((a * r1, y1, b * r1), (c * r1, y1, d * r1), (0, y1 + cap, 0), (0, y1 + cap, 0))][::-1], mat)
    m = Big('tank', 5); cyl(m, 6.4, 0, 9, 6.4, 'tank', cap=1.2)
    for y in (3, 6, 8.8): cyl(m, 6.5, y - .12, y + .12, 6.5, 'steel_d')
    for i in range(14):
        t = math.radians(200 + i * 10); x, z = math.cos(t) * 7, math.sin(t) * 7; m.b(x - .5, i * .65 + .5, z - .5, x + .5, i * .65 + .62, z + .5, 'steel_d')
    m.b(-.2, 10.1, -.2, .2, 10.6, .2, 'red'); m.done()
    m = Big('chimney', 5)
    for i in range(8): y = i * 5; cyl(m, 2 - y * .018, y, y + 5, 2 - (y + 5) * .018, 'chim_r' if i in (5, 7) else 'chim_w' if i == 6 else 'conc', cap=.1 if i == 7 else None)
    for y in (20, 34): cyl(m, 2.5, y, y + .3, 2.5, 'steel_d', cap=.05)
    m.b(-.25, 40, -.25, .25, 40.5, .25, 'red'); m.done()


def big():
    gantry(); bridge(); ship(); tanks()
    for n, ko in (('gantry', '안벽 크레인'), ('bridge_cable', '사장교 케이블'), ('bridge_arch', '교량 아치'), ('ship', '컨테이너선'), ('tank', '저장 탱크'), ('chimney', '굴뚝')):
        prop(n, ko, Model('m_steel'), [], solid=False); blocks[n]['mesh'] = True; item_def(n, 'rift:block/girder')


def make():
    materials(); water(); marks(); apartment(); market(); port(); big()
