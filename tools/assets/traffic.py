"""길을 달리는 차: 시내버스, 택시, 승용차, 1톤 트럭. 앞은 -z, 단위 1/16 블록, 그림은 한 칸에 두 점.

등은 본을 따로 두어 게임이 켜고 끈다: stop(제동등), turn_r·turn_l(방향지시등).
"""
from outfits import P, flat, solid
from rides import *

GL, GLASS = '#2f424b', '#3f5963'
BLACK, TRIM, CHROME = '#1f2226', '#2f3338', '#a9afb4'


def paint(mat, w, h, r, phase, **_):
    p = P(w, h); mat(p); return p.b, p.e


def body(c, belt=0, crease=None):
    """도장한 철판. 위는 하늘이 비쳐 밝고, 허리선 아래로 한 번 꺾인다."""
    def f(p):
        p.fill(c)
        if p.h > 6: p.r(0, 0, p.w, 2, lum(c, .16)); p.r(0, p.h - 2, p.w, 2, lum(c, -.18)); p.r(0, p.h * 2 // 3, p.w, p.h // 3 - 2, lum(c, -.07))
        if crease: p.r(0, int(p.h * crease), p.w, 1, lum(c, -.24)); p.r(0, int(p.h * crease) + 1, p.w, 1, lum(c, .1))
    return f


def glass(seats=0, frame=True):
    """어두운 유리. 비스듬한 하늘빛 두 줄과 안쪽 의자 등받이."""
    def f(p):
        w, h = p.w, p.h; p.fill(GL); p.r(0, 0, w, h // 3, lum(GL, .05))
        for i in range(seats): x = int(w * (i + .5) / seats); p.r(x - 3, h // 2, 6, h, '#22303a'); p.r(x - 2, h // 2 - 3, 4, 3, '#22303a')
        for y in range(h):
            x = w * 3 // 5 - y * 2 // 3; p.r(x, y, max(2, w // 7), 1, GLASS); p.r(x + w // 6 + 2, y, max(1, w // 24), 1, GLASS)
        if frame: p.r(0, 0, w, 1, '#171b1f'); p.r(0, h - 1, w, 1, '#171b1f')
    return f


def lamp(c, core, n=1):
    def f(p):
        p.fill('#c9ced1').rim('#c9ced1'); q = p.w / n
        for i in range(n): p.r(int(q * i) + 1, 1, int(q) - 2, p.h - 2, c, True); p.r(int(q * i) + 2, 2, max(1, int(q) - 5), max(1, p.h - 5), core, True)
    return f


def grille(n, c=BLACK, bar='#4b5157'):
    def f(p):
        p.fill(c)
        for i in range(n): p.r(1, int((i + .5) * p.h / n), p.w - 2, 1, bar)
    return f


def sign(text, size, bg, fg, glow=False, kind='Galmuri11'):
    """글자를 번짐 없이 찍은 판."""
    def f(p):
        p.fill(bg); F = font(kind, size); t = Image.new('1', (p.w, p.h)); b = F.getbbox(text); ImageDraw.Draw(t).text((round((p.w - b[0] - b[2]) / 2), round((p.h - b[1] - b[3]) / 2)), text, 1, font=F)
        for im in (p.b, p.e) if glow else (p.b,): im.paste(Image.new('RGBA', (p.w, p.h), rgb(fg)), (0, 0), t)
    f.px = 4; return f


def plate(t, c='#e9e9e4'): f = sign(t, 10, c, '#26292c', kind='Galmuri9'); f.px = 5; return f


def top(c): return lambda p: p.fill(lum(c, .05))


class Car(Ride):
    def quad(s, bone, p, mat, size=None, flat=None, slats=None, **o):
        p = [np.array(v, float) for v in p]; w = (np.linalg.norm(p[3] - p[0]) + np.linalg.norm(p[2] - p[1])) / 2; h = (np.linalg.norm(p[1] - p[0]) + np.linalg.norm(p[2] - p[3])) / 2
        Mesh.quad(s, bone, p, solid(mat) if isinstance(mat, str) else mat, (max(1, round(w * getattr(mat, 'px', 2))), max(1, round(h * getattr(mat, 'px', 2)))), **o)

    def face(s, x, y0, z0, y1, z1, mat, bone='body', t=.3):
        """옆면에 붙인 얇은 판. 양쪽 모두."""
        for k in (1, -1): s.b(min(k * x, k * (x + t)), y0, z0, max(k * x, k * (x + t)), y1, z1, flat(BLACK), bone, over={'left' if k > 0 else 'right': {'mat': mat}, 'right' if k > 0 else 'left': {'mat': mat}})

    def tyre(s, name, c, R, w, hub='#9ba1a6', spokes=5):
        n = 16; s.bone(name, c, None); c = np.array(c, float); Q = lambda r, i, x: c + (x, r * math.sin(2 * math.pi * i / n), r * math.cos(2 * math.pi * i / n))
        for i in range(n): s.quad(name, (Q(R, i, -w / 2), Q(R, i, w / 2), Q(R, i + 1, w / 2), Q(R, i + 1, -w / 2)), flat('#2a2d31' if i % 2 else '#303439'))
        for k in (1, -1):
            x = k * w / 2; s.ring(name, c, R * .66, R, x, k, flat('#33373c')); s.ring(name, c, R * .6, R * .66, x + k * .1, k, flat(CHROME)); s.ring(name, c, 0, R * .6, x - k * .5, k, flat('#24272b')); s.ring(name, c, 0, R * .2, x + k * .15, k, flat(hub))
            for i in range(spokes):
                a = 2 * math.pi * i / spokes; d = np.array((0, math.sin(a), math.cos(a))); s.limb(name, c + (x - k * .1, 0, 0) + d * R * .14, c + (x - k * .1, 0, 0) + d * R * .62, (.6, R * .26), (.6, R * .2), flat(hub))

    def arch(s, z, y, R0, R1, x, c, deep=4):
        """바퀴 덮개: 바깥 테와 안쪽 어둠."""
        for k in (1, -1):
            V = lambda R, t, X: (k * X, y + R * math.sin(t), z + R * math.cos(t)); T = [math.radians(a) for a in range(0, 181, 20)]
            for a, b in zip(T, T[1:]):
                for q, m in (([V(R1, b, x), V(R0, b, x), V(R0, a, x), V(R1, a, x)], c), ([V(R0, a, x), V(R0, b, x), V(R0, b, x - deep), V(R0, a, x - deep)], '#17191c'), ([V(R1, b, x), V(R1, a, x), V(R1, a, x - 1), V(R1, b, x - 1)], c)): s.quad('body', q if k > 0 else q[::-1], flat(m))
                t = (V(0, 0, x - .25), V(R0, a, x - .25), V(R0, b, x - .25)); s.quad('body', (t + t[:1]) if k < 0 else (t[::-1] + t[-1:]), flat('#17191c'))

    def lights(s, stop, turn):
        """제동등과 방향지시등. 꺼져 있을 때는 게임이 차 안으로 밀어 넣는다."""
        s.bone('stop', (0, 0, 0)); s.bone('turn_r', (0, 0, 0)); s.bone('turn_l', (0, 0, 0))
        red, amb = (lambda p: p.fill('#ff5a44').r(0, 0, p.w, p.h, '#ff5a44', True)), (lambda p: p.r(0, 0, p.w, p.h, '#ffb347', True))
        for x0, y0, z0, x1, y1, z1 in stop: s.two(x0, y0, z0, x1, y1, z1, red, 'stop')
        for x0, y0, z0, x1, y1, z1 in turn: s.b(x0, y0, z0, x1, y1, z1, amb, 'turn_r'); s.b(-x1, y0, z0, -x0, y1, z1, amb, 'turn_l')


def sedan(name, low, high=None, tag='38수 4107', taxi=False):
    """세 칸짜리 승용차. high 를 주면 지붕과 허리 위가 다른 색이다."""
    m = Car(name); high = high or low
    S = [(-36, [(11, 4), (13.4, 7), (13.6, 10), (11.4, 11.4), (0, 11.8)]), (-32, [(14, 3.4), (15.2, 7), (15.2, 11.4), (12.2, 13), (0, 13.4)]), (-15, [(14.4, 3), (15.5, 7), (15.3, 13.2), (12.4, 15.2), (0, 15.8)]),
         (-3, [(14.2, 3), (15.2, 7), (15.2, 14), (11.2, 22.4), (0, 23.2)]), (10, [(14.2, 3), (15.2, 7), (15.2, 14.4), (11.2, 22.8), (0, 23.6)]), (21, [(14.4, 3), (15.5, 7), (15.5, 14.8), (11, 20), (0, 20.8)]), (30, [(14.4, 3.4), (15.5, 7), (15.5, 14.8), (12.6, 16.4), (0, 16.8)]), (36, [(13, 4.4), (14.4, 7), (14.4, 13.8), (12.8, 15), (0, 15.4)])]
    g, gt = glass(), glass(frame=False); hd = body(low); bl = body(low, crease=.45); up = body(high)
    m.shell(S, lambda k, i: {0: flat(TRIM), 1: bl, 2: (hd if k < 2 else up if k > 4 else g), 3: gt if k in (2, 4) else top(low) if k < 2 else top(high)}[i])
    fr = [flat(TRIM), hd, hd, hd]; m.cap(-36, S[0][1], fr, True); m.cap(36, S[-1][1], [flat(TRIM), hd, up, up], False); m.shell([(z, [(12, 3.4), (0, 3.4)]) for z in (-35, 35)], lambda k, i: flat(BLACK))
    if high != low:       # 허리선 위로 말려 올라가는 색 띠
        m.face(15.25, 11.6, -13, 14, 24, body(high)); m.face(15.3, 10.4, -6, 11.7, 22, flat(high)); m.face(15.28, 12.6, 22, 14.6, 31, body(high))
    # 유리 기둥과 창틀
    for z0, z1, w in ((3.2, 4.2, 1.6), (15.4, 14, 2.2)): m.rods((15.2, 14, z0), (11.25, 22.5, z1), 1, flat(BLACK if w < 2 else high), t2=w)
    m.rods((15.3, 14.2, -12.6), (11.5, 22.7, -2.4), 1.1, flat(high), t2=1.3); m.rods((11.3, 22.9, -3), (11.2, 23.2, 11), 1, flat(high)); m.rods((11.2, 23, 10), (15.2, 15, 23), 1.1, flat(high), t2=1.5); m.rods((15.45, 14.1, -12), (15.6, 14.9, 22), .5, flat(CHROME))
    # 문 이음매, 손잡이, 거울
    for z in (-10.6, 4.2, 17.4): m.face(15.35, 5, z, 13.8, z + .5, flat(lum(low, -.45)))
    for z in (.4, 13.6): m.face(15.5, 11.2, z, 12.1, z + 3, solid(CHROME), t=.5)
    m.two(15.2, 14, -9.8, 18.4, 16.6, -7.4, solid(high), top=(.9, .7)); m.two(15.6, 14.3, -7.5, 18.1, 16.3, -7.25, flat('#8fa3ac')); m.two(13.4, 3, -14, 15.5, 4.2, 14, solid(TRIM))
    for z in (-22, 22):
        m.arch(z, 5.5, 6.8, 7.9, 15.9, low)
        for s, n in ((1, 'r'), (-1, 'l')): m.tyre(('f' if z < 0 else 'b') + n, (s * 14.4, 5.5, z), 5.5, 3.6)
    # 앞: 육각 그릴, 눈매 전조등, 안개등
    m.b(-6.4, 6.4, -36.9, 6.4, 11.2, -35.8, solid(CHROME), over={'front': {'mat': lambda p: (grille(5)(p), p.r(0, 0, p.w, 1, CHROME), p.r(p.w // 2 - 2, p.h // 2 - 2, 4, 3, '#c8cdd1'))}}, top=(.9, 1)); m.b(-5.2, 3.9, -37, 5.2, 6.1, -36, plate(tag, '#eec04e' if taxi else '#e9e9e4'))
    m.two(7, 8.6, -36.4, 13.3, 11, -33.6, lamp('#e8f0f2', '#ffffff', 2), top=(.94, .8)); m.b(-12.6, 2.6, -36.8, 12.6, 3.9, -34, solid(TRIM)); m.two(7.6, 4.3, -36.6, 12.4, 5.8, -35, grille(2)); m.two(9, 4.6, -36.8, 11.6, 5.4, -35, flat('#d8dcd6'))
    for x0, x1, a in ((.6, 9.4, 1), (-9.4, -.6, 1)): m.box('body', ((x0 + x1) / 2, 15.9, -13.9), (8.8, .35, .6), flat(BLACK), r=(0, 6, 0))
    # 뒤: 뒷등, 번호판, 범퍼
    m.two(8.4, 10.4, 35.4, 14.5, 13.4, 36.5, lambda p: p.fill('#a5352c').rim('#a5352c').r(p.w // 3, 2, p.w // 3, 2, '#d9d4cc')); m.b(-8.4, 11.4, 35.7, 8.4, 12.2, 36.4, flat(CHROME)); m.b(-5.2, 7.4, 35.8, 5.2, 9.8, 36.5, plate(tag, '#eec04e' if taxi else '#e9e9e4')); m.b(-13.4, 3, 34, 13.4, 6, 36.8, solid(TRIM)); m.two(8.6, 2.2, 34.6, 11, 3.4, 37, solid(CHROME)); m.b(-.5, 22.6, 12, .5, 24.9, 14.6, solid(high), top=(1, .4))
    m.lights([(9, 10.9, 36.45, 14, 13, 36.7)], [(12.2, 9, -36.55, 13.5, 10.6, -35.2), (11.6, 10.6, 36.5, 14.3, 11.6, 36.85)])
    if taxi:
        m.b(-5.8, 23.4, 1.2, 5.8, 24.2, 5.8, solid(TRIM)); cap = sign('택시', 12, '#f3efe2', '#26292c', True); m.b(-5.4, 24.1, 1.5, 5.4, 28.6, 5.5, solid(high), over={'front': {'mat': cap}, 'back': {'mat': cap}}, top=(.9, .7)); m.face(15.56, 8, -3, 11.2, 3.6, sign('택시', 10, '#3a3026', '#f0b23c', kind='Galmuri9'))
    return m


def truck(c='#d9dcdc', tag='86두 2953'):
    m = Car('truck' if c == '#d9dcdc' else 'truck_b'); hd = body(c)
    # 앞이 짧고 높은 캡오버
    S = [(-42, [(13.2, 6), (14.2, 9), (14.2, 15.6), (13.2, 17.4), (0, 17.8)]), (-40, [(14, 5), (15, 8), (15, 16.6), (14, 18), (0, 18.4)]), (-32.5, [(14, 5), (15, 8), (15, 17), (13.2, 30.4), (0, 31)]), (-14, [(14, 5), (15, 8), (15, 17), (13.4, 30.8), (0, 31.4)])]
    m.shell(S, lambda k, i: {0: flat(TRIM), 1: hd, 2: hd if k == 0 else glass(), 3: top(c) if k != 1 else glass(frame=False)}[i]); m.cap(-42, S[0][1], [flat(TRIM), hd, hd, hd], True); m.cap(-14, S[-1][1], [flat(TRIM), hd, hd, hd], False)
    m.rods((15, 17, -39.6), (13.3, 30.6, -32.2), 1.4, flat(c)); m.rods((15, 17, -15), (13.4, 30.8, -14.8), 1.8, flat(c)); m.rods((15, 17, -19.4), (13.4, 30.7, -19), 1.6, flat(c)); m.rods((13.3, 30.4, -32), (13.4, 30.7, -14.4), 1.4, flat(c)); m.rods((15, 17.1, -39), (15, 17.1, -14.4), 1, flat(BLACK))
    for z in (-37.6, -18.4): m.face(15.05, 6, z, 16.6, z + .5, flat(lum(c, -.4)))
    m.face(15.1, 13, -22.6, 14, -19.4, solid(BLACK), t=.5); m.two(15, 17.6, -39, 19.4, 23.4, -37.4, solid(BLACK)); m.two(15.3, 18, -37.5, 19, 23, -37.2, flat('#8fa3ac'))
    [m.b(x - .5, 31.1, -31, x + .5, 31.9, -15, solid(lum(c, -.08))) for x in (-8, -4, 0, 4, 8)]; m.box('body', (0, 17.9, -41), (21, .5, 1), flat(BLACK)); [m.box('body', (x, 20.4, -40.1), (.5, 7, .5), flat(BLACK), r=(-29, 0, 38)) for x in (-6, 3)]
    m.two(8.8, 9.4, -42.8, 14.4, 13.4, -39.6, lamp('#e8f0f2', '#ffffff')); m.two(8.8, 13.5, -42.6, 14.4, 15.4, -39.6, flat('#c7772f')); m.b(-8, 11.6, -42.5, 8, 14.6, -41.6, body(lum(c, -.06))); m.b(-15, 3, -43.4, 15, 8.4, -40, body(lum(c, -.03)), over={'front': {'mat': lambda p: (body(lum(c, -.03))(p), p.r(8, p.h - 6, p.w - 16, 3, BLACK))}}); m.two(10.4, 5, -43.7, 13.4, 6.8, -43, flat('#d8dcd6')); m.b(-5.2, 5.6, -43.8, 5.2, 7.9, -43, plate(tag))
    # 짐받이 뒤 보호대, 차대
    m.rods((13.6, 9, -12.6), (13.6, 34, -12.6), 1.1, solid(c)); m.b(-14, 33.2, -13.2, 14, 34.4, -12, solid(c)); m.b(-13.6, 27, -13, 13.6, 27.8, -12.2, solid(c)); m.two(4.4, 6.6, -14, 7.4, 9.4, 41, solid(TRIM)); m.b(-10, 4.4, -7, -7.6, 8.8, 6, solid('#555b61')); m.b(8, 4, -6, 12.6, 9, 3, solid(TRIM)); m.b(-13, 5, 40.4, 13, 7, 41.8, solid(TRIM))
    # 짐받이: 접이식 옆문과 물결 철판 바닥
    def fl(p): p.fill('#7d8388'); [p.r(0, y, p.w, 2, '#6a7075') for y in range(2, p.h, 7)]; [p.r(0, y + 2, p.w, 1, '#90969b') for y in range(2, p.h, 7)]
    def gate(p):
        k = lum(c, -.03); p.fill(k).rim(k); p.r(0, 2, p.w, 1, lum(k, -.2)); p.r(0, p.h - 4, p.w, 1, lum(k, -.16))
        for x in range(p.w // 6, p.w, max(9, p.w // 3)): p.r(x, 0, 2, p.h, lum(k, -.2))
    inn = lambda p: (p.fill('#70767c').rim('#70767c'), [p.r(x, 0, 2, p.h, '#5d6369') for x in range(6, p.w, 18)])
    m.b(-15.6, 9.4, -11.4, 15.6, 10.8, 42, solid('#6a7075'), over={'top': {'mat': fl}})
    for s in (1, -1): m.b(min(14.6 * s, 15.6 * s), 10.6, -11.4, max(14.6 * s, 15.6 * s), 17.6, 42, gate, over={'left' if s > 0 else 'right': {'mat': inn}, 'top': {'mat': flat(TRIM)}})
    for z, a in ((41, 'front'), (-11.4, 'back')): m.b(-14.6, 10.6, z, 14.6, 17.6, z + 1, gate, over={a: {'mat': inn}, 'top': {'mat': flat(TRIM)}})
    # 실은 짐: 묶은 상자 더미
    for x, y, z, w, h, d, k in ((-7, 14, -3, 12, 7, 14, '#b08a5c'), (6.4, 13.4, -4, 11, 6, 12, '#a47d50'), (-5, 20, -3, 9, 5, 9, '#bb9566'), (4, 13.6, 13, 17, 6, 14, '#5d7a8a')): m.box('body', (x, y, z), (w, h, d), (lambda k: lambda p: p.fill(k).rim(k).r(p.w // 2 - 2, 0, 3, p.h, lum(k, .2)))(k))
    m.two(9, 7.4, 41.2, 14.2, 9.4, 42.4, lambda p: p.fill('#a5352c').rim('#a5352c').r(0, 1, p.w // 4, p.h - 2, '#c7772f')); m.b(-5.2, 7, 41.6, 5.2, 9.3, 42.3, plate(tag))
    for s, n in ((1, 'r'), (-1, 'l')): m.tyre('f' + n, (s * 13.4, 5.6, -29), 5.6, 3.8, '#9ba1a6', 6); m.tyre('b' + n, (s * 12.4, 5.2, 24), 5.2, 5.4, '#8b9197', 6)
    m.arch(-29, 5.6, 6.8, 7.8, 15.3, c); m.two(9.4, 9, 16.4, 15, 9.6, 31.6, flat(BLACK)); m.two(9.4, 3.4, 30.6, 15, 9.2, 31.4, flat(BLACK))
    m.lights([(9.4, 7.7, 42.3, 12.6, 9.1, 42.6)], [(8.9, 13.6, -42.8, 14.5, 15.3, -42.4), (12.7, 7.7, 42.3, 14.1, 9.1, 42.7)]); return m


def bus(c='#3f78b5', no='143', to='성수 시장'):
    m = Car('bus' if c == '#3f78b5' else 'bus_g'); wh = '#dfe3e5'; X, Z = 19.4, 76; hd = body(c, crease=.5)
    roof = [(-Z, 48, 17.4), (-Z + 5, 50, 17.6), (Z - 4, 50, 17.6), (Z, 47.4, 17)]
    S = [(z, [(X - .8, 4), (X, 7), (X, 23), (X - .5, t - 3), (w, t), (0, t + .8)]) for z, t, w in roof]
    m.shell(S, lambda k, i: {0: flat(TRIM), 1: hd, 2: body(c), 3: flat(wh), 4: top(wh)}[i]); m.cap(-Z, S[0][1], [flat(TRIM), body(c), body(c), flat(c), flat(c)], True); m.cap(Z, S[-1][1], [flat(TRIM), body(c), body(c), flat(c), flat(c)], False); m.shell([(z, [(X - 1, 4), (0, 4)]) for z in (-Z, Z)], lambda k, i: flat(BLACK))
    # 앞유리와 행선판
    def wind(p): glass(0)(p); p.r(p.w // 2 - 1, 0, 1, p.h, '#171b1f'); p.r(6, p.h - 12, 12, 12, '#1d2a32'); p.r(8, p.h - 17, 8, 6, '#8a6a55'); p.r(7, p.h - 19, 10, 3, '#3a4a66')
    def led(p):
        p.fill('#15181b'); sign(no, 12, '#15181b', '#ff8a4a', True)(half := P(30, p.h)); p.b.paste(half.b, (0, 0)); p.e.paste(half.e, (0, 0), half.e); sign(to, 12, '#15181b', '#ffd27a', True)(r := P(p.w - 30, p.h)); p.b.paste(r.b, (30, 0)); p.e.paste(r.e, (30, 0), r.e)
    led.px = 3
    m.b(-17.6, 17, -Z - .5, 17.6, 39, -Z + .4, flat(BLACK), over={'front': {'mat': wind}}); m.b(-17.6, 39, -Z - .6, 17.6, 46.4, -Z + .4, flat(BLACK), over={'front': {'mat': led}}); [m.box('body', (x, 23, -Z - .9), (.6, 11, .5), flat(BLACK), r=(0, 0, a)) for x, a in ((-5, 24), (5, -24))]; m.box('body', (0, 17.6, -Z - .9), (14, .8, .6), flat(BLACK))
    m.b(-6, 13, -Z - .6, 6, 14, -Z, flat(CHROME)); m.b(-19.6, 3.4, -Z - 1.6, 19.6, 9.4, -Z + 4, solid('#3a3f45')); m.two(12, 9.6, -Z - .7, 18.6, 15, -Z + 1, lamp('#e8f0f2', '#ffffff', 2)); m.b(-5.2, 5, -Z - 2, 5.2, 7.5, -Z - 1, plate('74사 1438', '#eec04e')); m.two(12.6, 5, -Z - 1.9, 16.6, 7, -Z, flat('#d8dcd6'))
    for s in (1, -1): m.rod((s * 17, 46, -Z), (s * 22, 44, -Z - 5), 1.1, flat(BLACK)); m.b(min(s * 20.8, s * 24), 33.6, -Z - 6, max(s * 20.8, s * 24), 44, -Z - 4, solid(BLACK))
    # 옆 창: 오른쪽은 문이 둘, 왼쪽은 창만
    def win(p): glass(1)(p); p.r(0, p.h // 3, p.w, 2, '#171b1f'); p.r(p.w // 2, 0, 1, p.h // 3, '#171b1f'); p.r(p.w - 2, 0, 2, p.h, '#171b1f'); p.r(0, 0, 2, p.h, '#171b1f')
    def door(p):
        p.fill(BLACK); w = p.w // 2
        for x in (1, w + 1): q = P(w - 2, p.h - 6); glass(0)(q); p.b.paste(q.b, (x, 2)); p.r(x + w - 5, p.h // 3, 1, p.h // 3, '#d8a53c')
        p.r(0, p.h - 4, p.w, 4, lum(c, -.1))
    def small(p): p.fill('#15181b'); sign(no, 12, '#15181b', '#ff8a4a', True)(q := P(p.w, p.h)); p.b.paste(q.b, (0, 0)); p.e.paste(q.e, (0, 0), q.e)
    small.px = 3
    def strip(x0, parts):
        for z0, z1, y0, y1, f in parts: k = {'right' if x0 > 0 else 'left': {'mat': f}}; m.b(min(x0, x0 * 1.02), y0, z0, max(x0, x0 * 1.02), y1, z1, flat(BLACK), over=k)
    strip(X, [(-72, -58, 7, 44, door), (-57, -46, 38, 44, small), (-57, -40, 24, 38, win), (-39, -23, 24, 44, win), (-22, -7, 24, 44, win), (-6, 9, 7, 44, door), (10, 26, 24, 44, win), (27, 43, 24, 44, win), (44, 60, 24, 44, win)]); strip(-X, [(a, a + 16, 24, 44, win) for a in range(-72, 60, 17)])
    def band(p): p.fill(wh).rim(wh); p.r(6, 3, 3, 4, c); p.r(10, 3, 8, 4, '#e08a3e')
    m.face(X + .05, 16, -56, 23, -40, band)
    for z in (-38, -22, 10, 26, 44, 60): m.face(X + .02, 6, z, 22.6, z + .5, flat(lum(c, -.3)))
    m.face(X + .1, 26, 64, 31, 73, grille(4)); m.face(X + .1, 9, 62, 20, 73, grille(7, lum(c, -.25), lum(c, -.45))); [m.face(X + .1, 12, z, 13, z + 2.4, flat('#d9822f')) for z in (-40, 4, 56)]
    # 지붕: 냉방기와 환기구
    def vent(p): p.fill(wh).rim(wh); [p.r(4, y, p.w - 8, 1, '#8d949a') for y in range(5, p.h - 4, 4)]
    m.b(-13, 50, -50, 13, 53.4, -14, body(wh), top=(.9, .94), over={'front': {'mat': vent}, 'back': {'mat': vent}}); [(m.b(x - 3, 53.2, z - 3, x + 3, 53.9, z + 3, solid('#4a5056'))) for x in (-5, 5) for z in (-41, -32)]; [m.b(-5, 50, z, 5, 51.8, z + 8, solid(wh)) for z in (8, 42)]
    # 뒤
    m.b(-15, 27, Z - .4, 15, 42, Z + .4, flat(BLACK), over={'back': {'mat': glass(0)}}); m.b(-9, 42.4, Z - .4, 9, 46, Z + .4, flat(BLACK), over={'back': {'mat': small}}); m.b(-13, 10, Z - .3, 13, 22, Z + .5, grille(6, lum(c, -.2), lum(c, -.42))); m.two(15, 12, Z - .4, 18.8, 24, Z + .6, lambda p: p.fill('#a5352c').rim('#a5352c').r(1, p.h // 2, p.w - 2, 4, '#c7772f')); m.b(-19.4, 4, Z - 3, 19.4, 9, Z + 1.4, solid('#3a3f45')); m.b(-5.2, 5.4, Z + 1, 5.2, 7.9, Z + 1.7, plate('74사 1438', '#eec04e'))
    for z in (-44, 38):
        m.arch(z, 7, 8.6, 9.8, X + .3, lum(c, -.25), 6)
        for s, n in ((1, 'r'), (-1, 'l')): m.tyre(('f' if z < 0 else 'b') + n, (s * 17, 7, z), 7, 5.4, '#9ba1a6', 8)
    m.lights([(15.3, 19, Z + .5, 18.5, 23.4, Z + .9)], [(12.2, 13.4, -Z - 1, 18.4, 14.9, -Z - .6), (15.3, 15.6, Z + .5, 18.5, 18.6, Z + .9)]); return m


ALL = [lambda: bus(), lambda: bus('#4f8f58', '2016', '한강 공원'), lambda: sedan('taxi', '#aeb4b8', '#e08a35', '31바 6620', True), lambda: sedan('car_0', '#4d5258'), lambda: sedan('car_1', '#d5d8d8', tag='152가 3018'), lambda: sedan('car_2', '#2c3240', tag='60다 7742'), lambda: sedan('car_3', '#8f979d', tag='217로 5290'), lambda: truck(), lambda: truck('#4a6d94', '91모 8035')]


def make(preview=None):
    for f in ALL:
        m = f(); m.paint(paint, W=1024 if m.name.startswith('bus') else 512); m.export()
        if preview:
            hide = {k: ((0, 0, 0), (0, 0, 0)) for k in ('stop', 'turn_r', 'turn_l')}
            for n, y, p in (('a', -38, 24), ('b', 145, 20), ('c', 90, 0)): m.preview(f'{preview}/t_{m.name}_{n}.png', yaw=y, pitch=p, size=(760, 480), pose=hide)


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
