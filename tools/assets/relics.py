"""폐역 전리품 그림. 결과 화면의 칸과 주웠을 때의 알림에 쓴다."""
import random
from shop import BLUR
from weapons import *
from render import shot


def spin(m, R, o):
    """다음 상자들을 점 o 를 축으로 돌린다. 좌표는 그대로 모델 좌표를 쓴다."""
    o = np.array(o, float); m.at(R, tuple(o - np.asarray(R)[:3, :3] @ o))


def ring(m, r, y, t, w, tx, n=16, tilt=0, wob=0, seed=0):
    """가는 상자를 이어 만든 고리."""
    R = random.Random(seed); L = 2 * r * math.tan(math.pi / n) / 2 + .15
    for i in range(n):
        a = 360 / n * i; o = R.uniform(-wob, wob)
        spin(m, rx(tilt) @ ry(a), (8, y + o, 8)); m.b(8 - L, y + o - t / 2, 8 + r - w / 2, 8 + L, y + o + t / 2, 8 + r + w / 2, tx)
    m.at()


def wire():
    """둥글게 감아 묶은 구리 전선."""
    m = W()
    for k, (r, y, tx) in enumerate(((6.4, 1.2, C), (7.4, 2.4, 'w_wire'), (6.1, 3.4, 'w_wire'), (7.2, 4.6, C), (6.5, 5.8, 'w_wire'), (7.0, 7, C))): ring(m, r, y, 1.25, 1.25, tx, wob=.22, seed=k)
    for a in (20, 140, 260): spin(m, ry(a), (8, 0, 8)); m.b(6.9, .2, 13, 9.1, 8, 16.4, K); m.b(6.6, 3, 16.2, 9.4, 5, 16.9, D)
    spin(m, ry(70) @ rz(-24), (8, 6, 8)); m.b(13, 7, 7.4, 20, 8.2, 8.6, 'w_wire'); m.b(20, 7.2, 7.6, 22.4, 8, 8.4, C); m.at(); return m


def ticket():
    """고무줄로 묶은 두꺼운 종이 승차권."""
    m = W(); R = random.Random(4)
    for i in range(9):
        a = R.uniform(-5, 5); spin(m, ry(a), (8, 0, 8)); m.b(1.4 + R.uniform(-.5, .5), i * .95, 4, 14.6 + R.uniform(-.5, .5), i * .95 + .82, 12, 'w_ticket_side');
    spin(m, ry(-3), (8, 0, 8)); m.b(1.2, 8.55, 3.9, 14.8, 9.2, 12.1, 'w_ticket_side'); m.b(1.2, 9.2, 3.9, 14.8, 9.25, 12.1, 'w_ticket', uv=[0, 0, 16, 16])
    m.b(6.6, -.3, 3.4, 7.8, 9.7, 12.6, 'w_band'); spin(m, ry(24), (8, 0, 8)); m.b(9, 9.3, 5, 19, 9.8, 11.4, 'w_ticket_side'); m.at(); return m


def tools():
    """기름때 묻은 정비 가방과 삐져나온 렌치, 드라이버."""
    m = W(); B = 'w_canvas'
    m.b(0, 0, 3.5, 16, 7.6, 12.5, B); m.b(.6, 7.6, 4.1, 15.4, 9.4, 11.9, B); m.b(-.3, -.3, 3.2, 16.3, 1.5, 12.8, K); m.b(.4, 8.8, 3.9, 15.6, 9.7, 12.1, K)
    for x in (2.6, 11.8): m.b(x, 0, 3, x + 1.6, 9.8, 3.6, 'w_strap'); m.b(x - .2, 5, 2.7, x + 1.8, 6.6, 3.2, S)
    m.b(5.4, 1.8, 2.8, 10.6, 5.8, 3.6, B); m.b(5.2, 5, 2.6, 10.8, 6.2, 3.7, 'w_strap')
    spin(m, rz(-14), (5, 9, 8)); m.b(3.8, 7, 7, 5.6, 17, 8, S); m.b(2.8, 16.4, 6.8, 6.6, 18.4, 8.2, S); m.b(2.8, 18.4, 6.8, 3.9, 20.2, 8.2, S); m.b(5.5, 18.4, 6.8, 6.6, 20.2, 8.2, S)
    spin(m, rz(9), (10, 9, 8)); m.b(9.4, 7, 7, 10.2, 12, 7.8, S); m.b(8.7, 12, 6.3, 10.9, 17.4, 8.5, 'w_grip'); m.b(8.9, 17.4, 6.5, 10.7, 18, 8.3, K)
    spin(m, rz(22), (12.6, 9, 9)); m.b(12, 7, 8.6, 13.4, 14, 9.4, C); m.at()
    for x in (3.4, 11.6): m.b(x, 9.4, 11, x + 1, 13, 12, K)
    m.b(3.4, 12.4, 11, 12.6, 13.6, 12, K); return m


def relay():
    """유리 덮개 안에 구리 코일이 보이는 신호용 계전기."""
    m = W(); m.b(2, 0, 2.6, 14, 2.4, 13.4, K); m.b(1.4, 2.2, 2, 14.6, 3.2, 14, D)
    for x in (3.4, 6.2, 9, 11.6):
        for z in (4, 11): m.b(x, -2.6, z, x + .9, 0, z + 1.2, C)
    for x in (4.2, 9.2):
        m.oct(x + 1.3, 8, 1.1, 3.2, 14, S)
        for i in range(7): m.oct(x + 1.3, 8, 2, 4 + i * 1.3, 5 + i * 1.3, C)
        m.oct(x + 1.3, 8, 2.4, 13.2, 14, K)
    m.b(3.4, 14, 6.6, 12.6, 14.8, 9.4, S); m.b(6.2, 14.8, 7.4, 13.4, 15.4, 8.6, C); m.b(12.4, 11.6, 7.2, 13.4, 14.8, 8.8, G, emit=15)
    for x in (1.7, 13.5):
        for z in (2.3, 12.9): m.b(x, 3.2, z, x + .8, 16.4, z + .8, D)
    m.b(1.4, 16.2, 2, 14.6, 17.4, 14, D); m.b(4, 17.4, 5, 12, 17.9, 11, A); m.b(5, 3.2, 2.1, 11, 5, 2.5, A); return m


def cell():
    """두꺼운 축전지. 가운데 띠에서 마력이 샌다."""
    m = W(); m.oct(8, 8, 6.2, 0, 15, D); m.oct(8, 8, 6.7, .6, 2.6, K); m.oct(8, 8, 6.7, 12.4, 14.4, K); m.oct(8, 8, 6.5, 5.4, 6.4, G, emit=15); m.oct(8, 8, 6.5, 8.6, 9.6, G, emit=15); m.oct(8, 8, 5.4, 15, 16, A)
    for x in (4.8, 9.8): m.oct(x + .7, 8, 1.3, 16, 18.4, C); m.oct(x + .7, 8, 1.8, 16.8, 17.4, S)
    for i in range(4): spin(m, ry(45 + 90 * i), (8, 0, 8)); m.b(6.9, 0, 13.6, 9.1, 15, 15.2, A)
    spin(m, ry(90), (8, 0, 8)); m.b(5.4, 6.7, 14, 10.6, 8.3, 14.6, A); m.at(); return m


def log():
    """주황색 운행 기록 장치."""
    m = W(); O = 'w_orange'; m.b(0, 0, 2, 16, 11, 14, O)
    for x in (-.4, 14.4):
        for y in (-.4, 9.4):
            for z in (1.6, 12.4): m.b(x, y, z, x + 2, y + 2, z + 2, D)
    m.b(1.8, 3, 1.5, 9, 9.4, 2, K); m.b(2.4, 3.6, 1.3, 8.4, 8.8, 1.6, 'w_reel', uv=[0, 0, 16, 16], faces=('north',)); m.b(10.2, 6.6, 1.5, 14, 9.4, 2, 'w_ticket_side'); m.b(10.2, 3.2, 1.4, 11.6, 4.6, 2, G, emit=15); m.b(12.4, 3.2, 1.4, 13.8, 4.6, 2, K)
    for x in (4, 11): m.b(x, 11, 7.4, x + 1.2, 13.6, 8.6, D)
    m.b(4, 13, 7.2, 12.2, 14.4, 8.8, K); m.b(3, 11, 3.6, 13, 11.4, 5, D); m.b(3, 11, 11, 13, 11.4, 12.4, D); m.b(16, 3, 5, 16.6, 8, 11, K); m.b(16.5, 4.4, 6.4, 17.2, 6.6, 9.6, C); return m


def gem(m, c, h, w, lean, a, tone, k=6, turn=0):
    M = ry(-math.degrees(a)) @ rz(-lean) @ ry(turn); L = np.array([-.35, .7, -.62]); L /= np.linalg.norm(L); c = np.array(c, float)
    R = lambda t, s: [c + M @ np.array([math.cos(math.tau * j / k) * w * s, h * t, math.sin(math.tau * j / k) * w * s]) for j in range(k)]
    lo, hi, tip, foot, mid = R(.16, .8), R(.68, 1), c + M @ np.array([w * .15, h, 0]), c, c + M @ np.array([0, h * .45, 0])
    for j in range(k):
        q = (j + 1) % k
        for T in ((hi[j], lo[j], lo[q]), (hi[j], lo[q], hi[q]), (tip, hi[j], hi[q]), (foot, lo[q], lo[j])):
            T = np.array(T); n = np.cross(T[1] - T[0], T[2] - T[0]); n /= np.linalg.norm(n); n = n if n @ (T.mean(0) - mid) > 0 else -n
            m.tris.append((T, tone[int(max(0, min(.999, (n @ L + .75) / 1.6)) * len(tone))]))


def crystal():
    """흠 없이 맑은 결정 하나와 작은 곁가지."""
    m = W(); m.tris = []; T = ['#1c5f78', '#2b8ba0', '#45b6c6', '#8fe3ea', '#e2fbfb']
    gem(m, (8, 0, 8), 18, 4, 6, .4, T, turn=14); gem(m, (10.8, 0, 7), 9, 2.2, 26, .2, T, turn=30); gem(m, (5.4, 0, 9), 7.4, 1.9, 28, 2.8, T, turn=8); gem(m, (8.6, 0, 4.8), 5, 1.5, 32, 4.9, T); return m


def heart():
    """막차의 가슴에 박혀 있던 결정심. 주황빛 심을 검은 갈고리가 움켜쥐고 있다."""
    m = W(); m.tris = []; T = ['#8a3414', '#c9571e', '#ee8a34', '#f9bc62', '#ffeec0']; c = np.array([8, 9, 8.]); L = np.array([-.35, .7, -.62]); L /= np.linalg.norm(L)
    P = [[c + 5.6 * np.array([math.cos(b) * math.cos(a + r % 2 * .39), math.sin(b) * 1.12, math.cos(b) * math.sin(a + r % 2 * .39)]) for a in np.linspace(0, math.tau, 8, False)] for r, b in enumerate((-.62, 0, .62))]; top, bot = c + (0, 6.9, 0), c - (0, 6.9, 0)
    def tri(*V):
        V = np.array(V); n = np.cross(V[1] - V[0], V[2] - V[0]); n /= np.linalg.norm(n); n = n if n @ (V.mean(0) - c) > 0 else -n; m.tris.append((V, T[int(max(0, min(.999, (n @ L + .75) / 1.6)) * 5)]))
    for r in (0, 1):
        for j in range(8):
            q, s = (j + 1) % 8, (j + r % 2) % 8; u, v = P[r], P[r + 1]
            if r % 2: tri(u[j], u[q], v[q]); tri(u[j], v[j], v[q])
            else: tri(u[j], u[q], v[j]); tri(v[j], v[q], u[q])
    for j in range(8): tri(P[2][j], P[2][(j + 1) % 8], top); tri(P[0][j], P[0][(j + 1) % 8], bot)
    for i in range(3):
        F = ry(120 * i + 40)
        for (r0, y0), (r1, y1) in (((2.4, .6), (6.6, 3.2)), ((6.4, 2.8), (7.8, 8.4)), ((7.7, 8), (6, 13.2)), ((6.1, 12.8), (3.4, 15.4))):
            n = math.hypot(r1 - r0, y1 - y0); spin(m, F @ rx(math.degrees(math.atan2(-(y1 - y0), r1 - r0))), (8, 0, 8)); a = math.atan2(y1 - y0, r1 - r0)
            # 갈고리 토막: 회전 뒤 (r0, y0) 에서 시작하도록 되돌린 자리
            z = r0 * math.cos(a) + y0 * math.sin(a); y = -r0 * math.sin(a) + y0 * math.cos(a); m.b(7.1, y - .8, 8 + z, 8.9, y + .8, 8 + z + n + .5, D if y0 < 8 else K)
    m.at(); m.oct(8, 8, 3.4, -.8, 1, K); m.oct(8, 8, 2.6, -2, -.6, C); return m


ALL = {'wire': (wire, 285, 34, 0), 'ticket': (ticket, 300, 38, 0), 'tools': (tools, 292, 20, 0), 'relay': (relay, 298, 20, 0), 'cell': (cell, 290, 22, 0), 'log': (log, 296, 24, 0), 'crystal': (crystal, 280, 12, 0), 'heart': (heart, 280, 14, 0)}


def make():
    from kit import Tex
    from hud import V
    t = Tex(16, c='#2d3036'); t.r(0, 0, 16, 5, '#3d4149'); t.r(0, 12, 16, 4, '#202328'); t.save('item/w_wire')
    t = Tex(16, c='#d8cdb0'); t.r(0, 12, 16, 4, '#b9ab8a'); t.save('item/w_ticket_side')
    t = Tex(16, c='#a5453a'); t.save('item/w_band')
    t = Tex(16, c='#6b5a41'); t.r(0, 0, 16, 5, '#7a6849'); t.r(9, 8, 6, 5, '#544632'); t.save('item/w_canvas')
    t = Tex(16, c='#3e3428'); t.r(0, 0, 16, 4, '#4c4032'); t.save('item/w_strap')
    t = Tex(16, c='#b8433a'); t.r(0, 0, 16, 5, '#cf5a4c'); t.r(4, 0, 2, 16, '#8f3029'); t.r(10, 0, 2, 16, '#8f3029'); t.save('item/w_grip')
    t = Tex(16, c='#c96a24'); t.r(0, 0, 16, 5, '#dd7f35'); t.r(0, 13, 16, 3, '#a4531a'); t.save('item/w_orange')
    t = Tex(64, 40, c='#dccfae'); t.r(0, 0, 64, 6, '#3f7a5a'); t.r(0, 34, 64, 6, '#3f7a5a'); t.r(8, 13, 30, 4, '#4a443a'); t.r(8, 21, 20, 3, '#8a7f69'); t.r(46, 12, 10, 14, '#b4553f'); t.save('item/w_ticket')
    t = Tex(32, 28, c='#15181c')
    for x in (9, 23):
        t.d.ellipse((x - 6, 8, x + 6, 20), fill='#5b6168'); t.d.ellipse((x - 2, 12, x + 2, 16), fill='#15181c')
    t.r(6, 22, 20, 2, '#8a5a34'); t.save('item/w_reel')
    for n, (f, az, el, roll) in ALL.items():
        T = Tex(1); T.im = shot(f(), 256, 256, az, el, roll=roll, pad=.09, glow=.2 if n in ('crystal', 'heart') else .5); T.save(f'gui/relic/{n}', BLUR)

    # 화면 그림: 탈출, 끊긴 신호, 시계, 전리품 자루
    v = V(); v.line((64, 78), (64, 18), w=11); v.line((38, 44), (64, 17), (90, 44), w=11); v.line((38, 66), (64, 39), (90, 66), w=9); v.line((14, 82), (14, 110), (114, 110), (114, 82), w=10); v.save('extract')
    v = V()
    for a, b in (((16, 40), (40, 16)), ((52, 28), (28, 52)), ((16, 92), (44, 64)), ((60, 48), (92, 16)), ((36, 112), (68, 80)), ((84, 64), (112, 36)), ((76, 100), (100, 76)), ((88, 112), (112, 88))): v.line(a, b, w=9)
    v.save('lost')
    v = V(); v.circ(64, 72, 42, 9); v.line((64, 72), (64, 46), w=8); v.line((64, 72), (80, 80), w=8); v.line((50, 14), (78, 14), w=10); v.line((64, 14), (64, 28), w=8); v.save('clock')
    v = V(); v.poly((46, 40), (82, 40), (108, 78), (104, 108), (88, 118), (40, 118), (24, 108), (20, 78)); v.poly((44, 32), (34, 12), (54, 18), (64, 10), (74, 18), (94, 12), (84, 32)); v.line((40, 72), (88, 72), w=6, c=0); v.save('loot')
    v = V()
    for sx in (-1, 1):
        for sy in (-1, 1): v.line((64 + sx * 54, 64 + sy * 30), (64 + sx * 54, 64 + sy * 54), (64 + sx * 30, 64 + sy * 54), w=6)
    v.poly((64, 34), (94, 64), (64, 94), (34, 64)); v.poly((64, 22), (106, 64), (64, 106), (22, 64), (22, 64)); v.line((64, 26), (102, 64), (64, 102), (26, 64), (64, 26), w=6, c=0); v.save('exit')


if __name__ == '__main__':
    import sys; make()
    S = Image.new('RGB', (1024, 512), (32, 42, 52))
    for i, n in enumerate(ALL): im = Image.open(f'{ASSETS}/textures/gui/relic/{n}.png'); S.paste(im, (i % 4 * 256, i // 4 * 256), im)
    S.save(sys.argv[1])
