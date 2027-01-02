"""한강의 배: 마력 제트스키, 2층 유람선, 선착장 시설. 앞은 -z, 단위 1/16 블록. 유람선은 y=0 이 물높이다."""
from kit import *
from mesh import *
from hud import V
import fair, os, park, rides

fair.FLAT.update({'hullw': '#c9ced1', 'hulld': '#2c3a4c', 'keel': '#8e3a30', 'plank': '#8a6a4b', 'railw': '#d3d7d9', 'seatw': '#7d5a3c', 'ring': '#d9673a', 'mast': '#aeb4b8', 'dark': '#26282d', 'roof': '#a9b0b4', 'ropec': '#a58a5c', 'booth_w': '#b4b2a8', 'shutter': '#8b8f8e', 'tirec': '#2c2f33'})


def jetski():
    m = rides.Ride('jetski')
    sec = [(-31, [(0, 7), (1.2, 7.4), (2.4, 9.6), (2.5, 11)]), (-26, [(0, 2), (4.2, 4), (7.4, 8), (7.6, 10)]), (-16, [(0, -2), (7.4, 1), (10.8, 6.2), (11, 8.6)]), (-2, [(0, -3.4), (9, -.4), (12, 5), (12.2, 7.4)]), (14, [(0, -3.4), (9, -.4), (12, 5), (12.2, 7.4)]), (29, [(0, -2), (8, .2), (11, 5), (11.2, 7.4)])]
    m.shell(sec, lambda k, i: ('black', ('dark', dict(seam=2)), 'bronze')[i])
    m.cap(29, sec[-1][1], ['black', 'dark', 'bronze'], False)
    # 갑판: 앞은 겹쳐 얹은 판, 뒤는 발을 두는 홈
    deck = [(-31, [(2.5, 11), (0, 12)]), (-26, [(7.6, 10), (0, 12.6)]), (-16, [(11, 8.6), (0, 13.4)]), (-4, [(12.2, 7.4), (0, 13)])]
    m.shell(deck, lambda k, i: ('grey', dict(seam=1)))
    for z, w, y in ((-27.5, 5.4, 11.6), (-23, 8, 11.8), (-18.5, 10, 11.6)): m.two(1.2, y - 1, z, w, y + .9, z + 3.8, 'grey' if z != -23 else 'dark', r=(6, 0, 0)); m.two(w - 2.2, y + .6, z + .8, w - .8, y + 1.2, z + 3, 'cyan')
    m.b(-12, 4.6, -4, 12, 5.4, 28.6, 'black')
    m.two(9.6, 5, -4, 12.2, 9.4, 27, 'dark', seam=3); m.two(9.2, 9.2, -5, 12.5, 10.3, 26, 'grey'); m.two(11.9, 6.6, 2, 12.7, 8, 14, 'cyan'); m.two(11.9, 6.8, 18, 12.6, 7.8, 25, 'cyan')
    # 머리: 흰 장갑판과 전조등, 바람막이
    m.slabs([(-24, 12), (-20, 16.2), (-10, 20.4), (-4, 20), (-3, 14), (-10, 11.4)], 0, 5.6, 'white', inset=1.8, rim='white')
    m.slabs([(-21, 11), (-14, 15.4), (-5, 16.6), (1, 14), (-2, 9.4), (-14, 9.2)], 4, 9, 'white', inset=1.5)
    m.slabs([(-19.4, 12), (-13.6, 14.3), (-12.4, 13.2), (-18, 11)], 8, 9.25, 'cyan'); m.slabs([(-6.4, 11.6), (-2, 13.4), (-1, 12), (-5, 10.4)], 8.4, 9.2, 'cyan')
    m.b(-3.4, 17.3, -17.6, 3.4, 18.6, -10.4, 'black', r=(-22, 0, 0))
    m.hexa('body', [(4.4, 19, -15.4), (-4.4, 19, -15.4), (-4.4, 19.4, -14.6), (4.4, 19.4, -14.6), (3.2, 28, -6.6), (-3.2, 28, -6.6), (-3.2, 28, -6.1), (3.2, 28, -6.1)], 'visor')
    m.rods((4.5, 19, -15.3), (3.3, 28.1, -6.4), .5, 'cyan'); m.rod((-3.3, 28.1, -6.4), (3.3, 28.1, -6.4), .5, 'cyan'); m.rods((5.2, 16.6, -14), (4, 21.4, -6), .9, 'bronze')
    # 핸들과 계기판
    m.b(-2.6, 20, -7, 2.6, 21.6, -3.4, 'dark', r=(-25, 0, 0)); m.b(-1.9, 21.5, -6.2, 1.9, 21.9, -4.2, 'cyan', r=(-25, 0, 0)); m.rod((0, 15, -3), (0, 21, -4.4), 2.4, 'dark')
    m.rods((1, 21.6, -4.2), (7.6, 22.6, -2), 1, 'steel'); m.rods((5, 22.3, -2.9), (9, 22.8, -1.5), 1.6, 'black')
    # 안장 두 단과 꼬리
    m.slabs([(-3, 13.4), (1, 16.4), (11, 16.6), (12.4, 14), (8, 11), (0, 11)], 0, 4.6, 'white', inset=.8)
    m.slabs([(-1, 16), (1.4, 17.8), (10.4, 17.6), (12, 20), (13, 19.4), (11.4, 15.6), (1, 15.4)], 0, 3.9, 'black', inset=.6); m.slabs([(11, 18.6), (12.6, 20.6), (20.6, 21.4), (21.4, 19.6), (12.6, 17.6)], 0, 3.7, 'black', inset=.6)
    m.slabs([(10, 15), (13, 18), (22.4, 20), (25, 18.4), (19, 15.4), (12, 12.6)], 0, 4.4, 'white', inset=.9); m.slabs([(14, 16.3), (20.4, 18.5), (19.6, 17.3), (14.4, 15.4)], 4, 4.7, 'cyan'); m.two(1.4, 19, 24.3, 3.4, 20, 25.2, 'red')
    # 마력핵과 용수철 완충기: 안장 아래로 드러난 기계
    m.b(-4.2, 5.4, 0, 4.2, 11.4, 14, 'dark'); H = lambda R, z, y: [(z + R * math.cos(math.radians(60 * k + 30)), y + R * math.sin(math.radians(60 * k + 30))) for k in range(6)]
    m.slabs(H(3.4, 3, 9), 4, 5.6, 'bronze', inset=.7); m.slabs(H(1.9, 3, 9), 5.4, 6, 'cyan')
    for s in (1, -1):
        a, b = np.array((s * 5.8, 6, 15.6)), np.array((s * 5.2, 15, 10)); m.rod(a, b, 1, 'steel')
        for k in range(5): p = a + (b - a) * (.2 + k * .15); m.tube(p, p + (b - a) * .07, 1.9, 'bronze', 'bronze')
        m.rod((s * 5, 6.4, 9), (s * 5, 14, 16), 1.4, 'dark')
    m.rods((6.4, 7, 21), (4, 15, 18), 1.3, 'bronze'); m.two(5, 5.4, 18, 8.6, 8.6, 26, 'dark', slats=2); m.two(5.6, 8.6, 19, 8, 9.1, 25, 'cyan')
    # 뒤쪽 추진기
    m.tube((0, 15.4, 18), (0, 16.6, 26), 2.7, 'dark'); m.tube((0, 16.6, 26), (0, 17.1, 30), 3.3, 'bronze', 'bronze', n=8); m.tube((0, 16.9, 28), (0, 17, 28.9), 3.5, 'cyan', n=8); m.tube((0, 17.1, 29.9), (0, 17.15, 30.3), 2.3, 'cyan', 'cyan', n=8); m.b(-3, 8, 26, 3, 14.6, 28.6, 'dark')
    return m


def painter(mat, w, h, r, phase, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = ImageDraw.Draw(b), ImageDraw.Draw(g); R = lambda z, x0, y0, x1, y1, c: x1 >= x0 and y1 >= y0 and z.rectangle((x0, y0, x1, y1), fill=rgb(c))
    if mat in ('win', 'winb'):      # 불 켜진 창: 안쪽 의자와 사람 그림자 대신 천장 등과 좌석 등받이만
        warm = mat == 'win'; R(d, 0, 0, w, h, '#dfe2e2'); m = max(1, h // 9)
        for z in (d, e):
            R(z, m, m, w - 1 - m, h - 1 - m, '#d9a258' if warm else '#8fb7b8'); R(z, m, m, w - 1 - m, m + h // 4, '#f4d596' if warm else '#b9dcd8'); R(z, m, h - 1 - m - h // 4, w - 1 - m, h - 1 - m, '#9a6a3c' if warm else '#4d7378')
        for x in range(m + 2, w - m - 3, 7): R(d, x, h - 1 - m - h // 3, x + 4, h - 1 - m, '#6a4a30' if warm else '#36565c'); R(e, x, h - 1 - m - h // 3, x + 4, h - 1 - m, '#6a4a30' if warm else '#36565c')
        return b, g
    if mat == 'bridge':      # 조타실 앞창
        R(d, 0, 0, w, h, '#1f2a33'); R(d, 0, 0, w, h // 4, '#2f404c'); d.polygon([(w // 3, 0), (w // 2, 0), (w // 4, h), (w // 8, h)], fill=rgb('#3d5360')); return b, g
    if mat == 'panel_l':      # 난간 밑에 늘어선 작은 등
        for z in (d, e): R(z, 0, 0, w, h, '#f2b765'); R(z, 1, 0, w - 2, h // 2, '#ffe2a6')
        return b, g
    if mat in ('dark', 'tirec', 'mast', 'seatw', 'railw', 'grey', 'keel', 'roof', 'shutter', 'booth_w', 'ring', 'ropec', 'hullw', 'hulld') and (w * h <= 60 or mat not in ('hullw', 'hulld')):
        c = fair.FLAT[mat]; R(d, 0, 0, w, h, c)      # 얼룩 없이 윗날과 아랫단만 나눈다
        if h >= 4: R(d, 0, 0, w, 0, lum(c, .16)); R(d, 0, h - 1, w, h, lum(c, -.2))
        if h >= 14 and mat == 'booth_w':
            R(d, 0, h * 3 // 4, w, h - 2, lum(c, -.13)); R(d, 0, h * 3 // 4, w, h * 3 // 4, lum(c, -.3))
            for x in range(20, w - 6, 20): R(d, x, 1, x, h - 2, lum(c, -.1))
        if mat == 'shutter':
            for y in range(2, h - 1, 3): R(d, 0, y, w, y, lum(c, -.2))
        return b, g
    if mat in ('hullw', 'hulld') and w * h > 60:
        c = fair.FLAT[mat]; R(d, 0, 0, w, h, c); R(d, 0, 0, w, 0, lum(c, .2)); R(d, 0, h * 3 // 4, w, h, lum(c, -.1)); R(d, 0, h - 1, w, h, lum(c, -.25))
        for x in range(24, w - 6, 32): R(d, x, 1, x, h - 2, lum(c, -.14))
        return b, g
    if mat == 'sign':
        t, ink, bg = o['text']; R(d, 0, 0, w, h, bg); R(d, 0, 0, w, 0, lum(bg, .2)); R(d, 0, h - 1, w, h, lum(bg, -.25)); F = font('Galmuri14', 15); q = F.getbbox(t); m = Image.new('1', (w, h)); ImageDraw.Draw(m).text((round((w - q[0] - q[2]) / 2), round((h - q[1] - q[3]) / 2)), t, 1, font=F)
        for z, k in ((b, ink), (g, ink)) if o.get('lit') else ((b, ink),): z.paste(Image.new('RGBA', (w, h), rgb(k)), (0, 0), m)
        return b, g
    if mat == 'plank':
        c = fair.FLAT[mat]; R(d, 0, 0, w, h, c)
        for x in range(0, w, 5): R(d, x, 0, x, h, lum(c, -.24)); k = (x * 7) % 23; R(d, x, k, x + 4, k, lum(c, -.2)) if h > 24 else None
        return b, g
    return fair.painter(mat, w, h, r, phase, **o)


def rail(m, bone, a, b, y, high=15, n=None, mat='railw'):
    a, b = np.array(a, float), np.array(b, float); L = np.linalg.norm(b - a); n = n or max(1, round(L / 16)); P = lambda t, k: (a[0] + (b[0] - a[0]) * t, y + k, a[1] + (b[1] - a[1]) * t)
    for k in (5, 10, high): m.limb(bone, P(0, k), P(1, k), (1.6 if k == high else 1, 1.6 if k == high else 1), (1.6 if k == high else 1,) * 2, mat, skip='top bottom')
    for i in range(n + 1): m.limb(bone, P(i / n, 0), P(i / n, high), (1.6, 1.6), (1.6, 1.6), mat, skip='top bottom')


def ring(m, bone, c, axis):
    """구명환."""
    c = np.array(c, float)
    for k in range(8):
        a, q = math.tau * k / 8, math.tau * (k + 1) / 8; f = lambda t: c + ((0, math.cos(t) * 5, math.sin(t) * 5) if axis == 'x' else (math.cos(t) * 5, math.sin(t) * 5, 0)); m.limb(bone, f(a), f(q), (2.6, 2.6), (2.6, 2.6), 'ring' if k % 2 else 'railw', skip='top bottom')


def deckbox(m, y0, y1, hw, z0, z1, mat, **o): m.box('root', (0, (y0 + y1) / 2, (z0 + z1) / 2), (hw * 2, y1 - y0, z1 - z0), mat, **o)


def ferry():
    """길이 22블록, 너비 7블록."""
    m = Mesh('ferry', 211); m.bone('root', (0, 0, 0)); m.bone('radar', (0, 158, -84), 'root'); b = 'root'
    # 선체: 뱃머리는 세 번 꺾이고 고물은 네모지다. (z, 반폭)
    out = [(-176, 8), (-162, 28), (-138, 44), (-100, 54), (0, 56), (120, 56), (168, 52), (176, 46)]
    def band(y0, y1, k0, k1, mat, lo=None):
        for (za, wa), (zb, wb) in zip(out, out[1:]):
            f = lambda z, w, k: (w * k, z * (1 - (1 - k) * .55) if z < 0 else z)
            (ax, az), (bx, bz), (cx, cz), (dx, dz) = f(za, wa, k0), f(zb, wb, k0), f(za, wa, k1), f(zb, wb, k1); n = math.hypot(bx - ax, bz - az)
            m.quad(b, [(dx, y1, dz), (bx, y0, bz), (ax, y0, az), (cx, y1, cz)][::-1], mat, size=(max(1, round(n)), max(1, round(y1 - y0)))); m.quad(b, [(-dx, y1, dz), (-bx, y0, bz), (-ax, y0, az), (-cx, y1, cz)], mat, size=(max(1, round(n)), max(1, round(y1 - y0))))
        for z, w, s in ((out[0][0], out[0][1], 1), (out[-1][0], out[-1][1], -1)):
            p, q = (w * k0, z * (1 - (1 - k0) * .55) if z < 0 else z), (w * k1, z * (1 - (1 - k1) * .55) if z < 0 else z); v = [(q[0], y1, q[1]), (p[0], y0, p[1]), (-p[0], y0, p[1]), (-q[0], y1, q[1])]; m.quad(b, v if s > 0 else v[::-1], mat, size=(2 * w, y1 - y0))
    band(-14, 2, .72, .86, 'keel'); band(2, 18, .86, .96, 'hulld'); band(18, 21, .97, .98, 'railw'); band(21, 36, .96, 1, 'hullw')
    for (za, wa), (zb, wb) in zip(out, out[1:]): m.quad(b, [(wa, 24, za), (-wa, 24, za), (-wb, 24, zb), (wb, 24, zb)], 'plank', size=(112, abs(zb - za)))
    for (za, wa), (zb, wb) in zip(out, out[1:]):      # 뱃전 안쪽과 윗면
        for s in (1, -1): q = [(s * wa, 36, za), (s * (wa - 3), 36, za + 1), (s * (wb - 3), 36, zb + .5), (s * wb, 36, zb)]; m.quad(b, q if s > 0 else q[::-1], 'railw'); q = [(s * (wa - 3), 36, za + 1), (s * (wa - 3), 24, za + 1), (s * (wb - 3), 24, zb + .5), (s * (wb - 3), 36, zb + .5)]; m.quad(b, q if s > 0 else q[::-1], 'hullw')
    for s in (1, -1):
        for (za, wa), (zb, wb) in zip(out[:3], out[1:4]): rail(m, b, (s * wa, za), (s * wb, zb), 36, 12)
    # 아래층 선실
    L0, L1 = -112, 120; deckbox(m, 24, 72, 47, L0, L1, 'hullw')
    for s in (1, -1):
        for z in [L0 + 20 + i * 26 for i in range(8)]:
            if z == L0 + 20 + 4 * 26: m.box(b, (s * 47.4, 44, z), (1.4, 38, 18), 'mast'); m.box(b, (s * 48, 52, z), (1, 14, 11), 'win'); continue
            m.box(b, (s * 47.4, 52, z), (1.6, 21, 21), 'win')
        m.box(b, (s * 48, 31, 4), (1, 2.4, L1 - L0), 'hulld')
    for x in (-28, 0, 28): m.box(b, (x, 52, L0 - .4), (22, 20, 1.6), 'win')
    for x in (-26, 26): m.box(b, (x, 52, L1 + .4), (22, 20, 1.6), 'win')
    m.box(b, (0, 45, L1 + .6), (18, 40, 1.6), 'mast')
    # 위층 갑판
    deckbox(m, 72, 77, 54, -124, 168, 'hullw'); m.box(b, (0, 77.4, 22), (104, .8, 288), 'plank')
    for s in (1, -1):
        rail(m, b, (s * 52.6, -122), (s * 52.6, 166), 77.6); ring(m, b, (s * 54.6, 87, -96), 'x'); ring(m, b, (s * 54.6, 87, 6), 'x'); ring(m, b, (s * 54.6, 87, 112), 'x')
        for z in range(-112, 168, 28): m.box(b, (s * 54.3, 74.4, z), (1, 2.4, 9), 'panel_l')
        for z in (130, 164): m.limb(b, (s * 48, 24, z), (s * 48, 72, z), (4, 4), (4, 4), 'railw')
    rail(m, b, (-52.6, -122), (52.6, -122), 77.6); rail(m, b, (-52.6, 166), (52.6, 166), 77.6); ring(m, b, (0, 88, 168), 'z')
    # 조타실과 위층 휴게실
    deckbox(m, 77, 116, 34, -104, -18, 'hullw'); m.box(b, (0, 101, -104.6), (62, 20, 1.6), 'bridge'); m.box(b, (0, 88, -106), (66, 3, 4), 'mast')
    for s in (1, -1):
        m.box(b, (s * 34.5, 101, -88), (1.4, 20, 26), 'bridge')
        for z in (-58, -34): m.box(b, (s * 34.5, 101, z), (1.4, 20, 20), 'win')
    m.box(b, (0, 96, -17.4), (18, 36, 1.4), 'mast'); m.box(b, (22, 101, -17.4), (14, 18, 1.4), 'win')
    deckbox(m, 116, 120, 40, -112, 62, 'mast'); deckbox(m, 120, 122, 36, -106, -20, 'hullw')
    for x in (-36, 36): m.limb(b, (x, 77, 58), (x, 116, 58), (3.4, 3.4), (3.4, 3.4), 'railw')
    for z in range(-10, 60, 22): m.box(b, (0, 115, z), (30, 1.6, 6), 'panel_l')
    # 갑판 위 긴 의자: 진행 방향을 본다
    for z in (14, 44, 74, 104, 134):
        for x in (-26, 26): m.box(b, (x, 85, z), (34, 2.6, 12), 'seatw'); m.box(b, (x, 93, z + 6.4), (34, 11, 2.4), 'seatw', r=(8, 0, 0)); [m.box(b, (x + k, 81, z), (2, 6, 10), 'mast') for k in (-14, 14)]
    # 돛대와 레이더, 굴뚝
    for s in (1, -1): m.limb(b, (s * 9, 122, -78), (s * 2.4, 156, -84), (3.4, 3.4), (2.6, 2.6), 'mast')
    m.limb(b, (0, 122, -96), (0, 190, -84), (3, 3), (1.4, 1.4), 'mast'); m.box(b, (0, 156, -84), (20, 2.4, 12), 'mast'); m.box('radar', (0, 161, -84), (34, 4, 4), 'railw'); m.box('radar', (0, 158.6, -84), (6, 3, 6), 'mast')
    m.box(b, (0, 172, -86), (22, 1.6, 1.6), 'mast'); m.box(b, (0, 191, -84), (3, 3, 3), 'bulb_hot'); m.box(b, (-38, 110, -112.6), (3, 4, 2), 'eye', light='#4fe08a'); m.box(b, (38, 110, -112.6), (3, 4, 2), 'eye', light='#ff5a48')
    for x in (-18, 18): m.box(b, (x, 126, -4), (14, 8, 18), 'roof'); m.box(b, (x, 126, -13.4), (10, 5, 1), 'grille')
    m.box(b, (0, 128, -60), (20, 11, 22), 'ring'); m.box(b, (0, 134.5, -60), (22, 2, 24), 'railw')
    # 이름: 뱃머리 옆
    for s in (1, -1): m.box(b, (s * 55.4, 28.5, -60), (1.4, 10, 54), 'hullw', over={'right' if s > 0 else 'left': dict(mat='sign', text=('마루호', '#26343f', '#c9ced1'), size=(108, 20))})
    return m


def booth():
    """선착장 매표소: 폭 4, 깊이 3.2, 높이 4블록."""
    m = Mesh('pier_booth', 212); m.bone('root', (0, 0, 0)); b = 'root'
    m.box(b, (0, 3, 0), (68, 6, 54), 'grey'); m.box(b, (0, 30, 0), (60, 48, 46), 'booth_w')
    for x in (-29, 29): m.box(b, (x, 30, -22.4), (5, 48, 3), 'hulld')
    m.box(b, (0, 33, -23.4), (50, 26, 1.6), 'win'); m.box(b, (0, 33, -24.4), (2, 26, 1.4), 'mast'); m.box(b, (0, 19, -27), (54, 2.6, 9), 'counter'); m.box(b, (0, 12, -23.6), (48, 9, 1), 'shutter')
    for s in (1, -1): m.box(b, (s * 30.4, 35, -4), (1.4, 20, 20), 'win')
    m.box(b, (0, 56, -2), (70, 5, 58), 'hulld'); m.box(b, (0, 66, -20), (66, 15, 12), 'hulld', over={'front': dict(mat='sign', text=('유람선 선착장', '#f1e4c4', '#2c3a4c'), size=(132, 30), lit=1)}); m.box(b, (0, 59.6, 4), (62, 3, 40), 'roof'); m.box(b, (-14, 64, 8), (16, 8, 14), 'mast')
    m.box(b, (24, 12, -28), (8, 16, 2), 'plank', r=(-12, 0, 0))
    return m


def tire():
    m = Mesh('pier_tire', 213); m.bone('root', (0, 0, 0)); b = 'root'; c = np.array((0, 3, 6))
    P = lambda k, R, z: tuple(c + (math.cos(math.tau * k / 16) * R, math.sin(math.tau * k / 16) * R, z))
    for k in range(16):      # 바닥면, 옆면 두 장, 안쪽
        q = k + 1
        m.quad(b, (P(q, 13, -3), P(k, 13, -3), P(k, 13, 3), P(q, 13, 3)), 'tirec', size=(12, 10)); m.quad(b, (P(k, 6.5, -3), P(q, 6.5, -3), P(q, 6.5, 3), P(k, 6.5, 3)), 'dark')
        for z, f in ((-3, 1), (3, -1)):
            for r0, r1, mat in ((6.5, 8.5, 'tirec'), (8.5, 11, 'dark'), (11, 13, 'tirec')): Q = (P(q, r1, z), P(q, r0, z), P(k, r0, z), P(k, r1, z)); m.quad(b, Q[::f], mat)
    for s in (1, -1): m.limb(b, (s * 5, 11, 6), (s * 2, 19, 9), (1.6, 1.6), (1.6, 1.6), 'ropec')
    return m


def props():
    v = V(); v.poly((14, 66), (114, 66), (98, 96), (30, 96)); v.poly((34, 42), (92, 42), (98, 60), (30, 60)); v.line((62, 38), (62, 18), w=7); v.line((16, 110), (40, 104), (64, 110), (88, 104), (112, 110), w=6); v.save('ferry')
    t = Tex(8, c='#ffffff'); t.r(0, 7, 8, 1, '#dfeaea'); t.r(7, 0, 1, 8, '#e8f0f0'); t.save('fx/foam')
    for n, ko, c, hot, lit in (('pier_light_cyan', '물빛 경계등', '#3fa9b4', '#a8f4f0', 11), ('pier_light_amber', '주황 경계등', '#d08a3c', '#ffe0a0', 11)):
        t = Tex(16, c=c); t.r(0, 0, 16, 2, lum(c, .25)); t.r(4, 2, 8, 12, hot); t.r(0, 14, 16, 2, lum(c, -.25)); t.save('block/' + n)
        m = Model('m_steel_d'); m.box(6, 0, 6, 10, 9, 10, 'm_steel_d'); m.box(5.4, 9, 5.4, 10.6, 15, 10.6, n, emit=15); m.box(5, 15, 5, 11, 16, 11, 'm_steel_d'); m.box(5, 8, 5, 11, 9, 11, 'm_steel_d'); prop(n, ko, m, [(5, 0, 5, 11, 16, 11)], light=lit)
    g = '#55706c'; t = Tex(16, c=g); t.r(0, 0, 16, 3, lum(g, .16)); t.r(0, 13, 16, 3, lum(g, -.2)); t.save('block/m_sea')
    m = Model('m_sea')
    for y in (4, 9, 13.6): m.box(0, y, 7, 16, y + 1.8, 9, 'm_sea')
    m.box(7, 0, 6.6, 9, 15.4, 9.4, 'm_sea'); prop('pier_rail', '선착장 난간', m, [(0, 0, 6.5, 16, 16, 9.5)])
    m = Model('m_iron_d'); m.box(4, 0, 4, 12, 2, 12, 'm_iron_d'); m.box(6, 2, 6, 10, 7, 10, 'm_iron_d'); m.box(1, 7, 6, 15, 10, 10, 'm_iron_d'); prop('pier_cleat', '계선주', m, [(2, 0, 4, 14, 10, 12)])
    w = '#6d5036'; t = Tex(16, c=w); [t.r(x, 0, 1, 16, lum(w, -.26)) for x in (0, 5, 11)]; t.r(6, 3, 5, 6, lum(w, .08)); t.r(1, 9, 4, 5, lum(w, -.1)); t.save('block/pier_pile'); e = Tex(16, c=lum(w, .1)); e.r(3, 3, 10, 10, lum(w, -.08)); e.r(5, 5, 6, 6, lum(w, .16)); e.save('block/pier_pile_top'); cube('pier_pile', '선착장 나무 기둥', top='pier_pile_top')


def make(preview=None):
    props(); m = jetski(); m.paint(rides.painter, W=256); m.export()
    if preview: [m.preview(f'{preview}/jetski_{k}.png', yaw=y, pitch=p, size=(900, 600)) for k, (y, p) in enumerate(((-50, 18), (-90, 4), (140, 20)))]
    m = ferry(); m.paint(painter, W=512); m.export()
    if preview: [m.preview(f'{preview}/ferry_{k}.png', yaw=y, pitch=p, size=(1100, 650)) for k, (y, p) in enumerate(((-50, 14), (-90, 4), (140, 24)))]
    for m, ko, light in ((booth(), '유람선 매표소', 12), (tire(), '완충 타이어', 0)):
        m.paint(painter, W=256); m.export(); g = f'{ASSETS}/textures/mob/{m.name}_glow.png'
        if Image.open(g).getchannel('A').getbbox() is None: os.remove(g)
        prop(m.name, ko, Model('concrete_dark'), [], light=light, solid=False); blocks[m.name]['mesh'] = True; item_def(m.name, 'rift:item/crystal')
        if preview: m.preview(f'{preview}/{m.name}.png', yaw=-30, pitch=12, size=(600, 600))


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
