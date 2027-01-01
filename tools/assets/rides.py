"""탈것: 마력 바이크, 세단, 야전 SUV. 시안의 옆모습 비율을 자로 재서 옮겼다. 앞은 -z, 단위 1/16 블록."""
from mesh import *

RC = {'white': '#c6cacd', 'grey': '#6d747b', 'dark': '#3f454c', 'black': '#24282d', 'bronze': '#a87642', 'steel': '#8b9197', 'glass': '#2b3a44', 'tire': '#2f3337', 'rim': '#4b5157', 'red': '#d8483a', 'amber': '#e39a3f', 'cyan': '#4fd2e4', 'visor': '#3f8b9c'}
GLOW = {'cyan': 1, 'red': .8, 'amber': .8}


def painter(mat, w, h, r, phase, flat=False, seam=0, edge=True, slats=0, **o):
    c = rgb(RC[mat]); T = Image.new('RGBA', (w, h), c); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(T)
    if mat in GLOW:
        if w > 2 and h > 2: d.rectangle((w // 4, h // 4, w - 1 - w // 4, h - 1 - h // 4), fill=lum(c, .45))
        return T, T.copy()
    if mat in ('glass', 'visor') and w > 5 and h > 4:       # 유리에는 비스듬한 반사 한 줄
        for y in range(h): x = w * 3 // 4 - y; d.line((x, y, x + max(1, w // 5), y), fill=lum(c, .07))
    if flat: return T, G
    if edge and h >= 3: d.line((0, 0, w, 0), fill=lum(c, .16)); d.line((0, h - 1, w, h - 1), fill=lum(c, -.2))
    if h >= 8 and mat in ('white', 'grey', 'dark'): d.rectangle((0, h - 1 - h // 5, w, h - 2), fill=lum(c, -.08))
    for k in range(1, seam + 1): x = w * k // (seam + 1); d.line((x, 0, x, h), fill=lum(c, -.3))
    for k in range(slats): y = int((k + .5) * h / slats); d.line((0, y, w, y), fill=lum(c, -.42))
    return T, G


class Ride(Mesh):
    def __init__(self, name): super().__init__(name); self.bone('body', (0, 0, 0))

    def b(self, x0, y0, z0, x1, y1, z1, mat, bone='body', **o): self.box(bone, ((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2), (abs(x1 - x0), abs(y1 - y0), abs(z1 - z0)), mat, **o)

    def two(self, x0, y0, z0, x1, y1, z1, mat, bone='body', **o):
        for s in (1, -1): self.b(min(s * x0, s * x1), y0, z0, max(s * x0, s * x1), y1, z1, mat, bone, **o)

    def rod(self, a, b, t, mat, bone='body', t2=None, **o): self.limb(bone, a, b, (t, t2 or t), (t, t2 or t), mat, **o)

    def rods(self, a, b, t, mat, bone='body', t2=None, **o):
        for s in (1, -1): self.rod((s * a[0], *a[1:]), (s * b[0], *b[1:]), t, mat, bone, t2, **o)

    def tri(self, bone, a, b, c, mat, **o): self.quad(bone, (a, b, c, a), mat, **o)

    def slab(self, pts, x0, x1, mat, bone='body', inset=0, rim=None, **o):
        """옆에서 본 볼록 다각형 [(z, y)] 을 x0(안)에서 x1(바깥)까지 밀어낸 판. inset: 바깥 면을 안으로 줄여 깎인 면을 만든다."""
        P = np.array(pts, float); m = P.mean(0); s = 1 if x1 > x0 else -1; n = len(P)
        area = sum(P[i][0] * P[(i + 1) % n][1] - P[(i + 1) % n][0] * P[i][1] for i in range(n))
        if (area > 0) == (s > 0): P = P[::-1]       # 바깥에서 볼 때 반시계
        L = np.linalg.norm(P - m, axis=1, keepdims=True); Q = m + (P - m) * (1 - inset / L)
        out = [np.array((x1, y, z)) for z, y in Q]; mid = [np.array((x1 - s * inset * .6, y, z)) for z, y in P]; inn = [np.array((x0, y, z)) for z, y in P]
        for i in range(1, n - 1): self.tri(bone, out[0], out[i], out[i + 1], mat, flat=True, **o)
        for i in range(n):
            j = (i + 1) % n
            if inset: self.quad(bone, (mid[j], mid[i], out[i], out[j])[::-1], rim or mat, flat=True)
            self.quad(bone, (inn[j], inn[i], mid[i], mid[j])[::-1], rim or mat, flat=True)

    def tube(self, a, b, r, mat, cap=None, n=6, r2=None):
        """a 에서 b 로 뻗은 육각 통. cap: b 쪽 마구리 재질."""
        a, b = np.array(a, float), np.array(b, float); d = norm(b - a); u = norm(np.cross(d, [0, 1, 0])); v = np.cross(u, d); r2 = r2 or r
        P = lambda c, k, R: c + (u * math.cos(2 * math.pi * k / n) + v * math.sin(2 * math.pi * k / n)) * R
        for i in range(n):
            self.quad('body', (P(a, i + 1, r), P(a, i, r), P(b, i, r2), P(b, i + 1, r2)), mat, flat=True)
            if cap: self.tri('body', b, P(b, i + 1, r2), P(b, i, r2), cap, flat=True)

    def slabs(self, pts, x0, x1, mat, **o):
        self.slab(pts, x0, x1, mat, **o); self.slab(pts, -x0, -x1, mat, **o)

    def ring(self, bone, c, r0, r1, x, s, mat, n=18):
        """x 평면의 고리. s: 바깥 방향."""
        c = np.array(c, float); P = lambda r, i: c + (x, r * math.sin(2 * math.pi * i / n), r * math.cos(2 * math.pi * i / n))
        for i in range(n):
            q = (P(r1, i), P(r0, i), P(r0, i + 1), P(r1, i + 1)); self.quad(bone, q if s > 0 else q[::-1], mat, flat=True)

    def wheel(self, name, c, R, w, style):
        n = 18; self.bone(name, c, 'body'); c = np.array(c, float)
        P = lambda r, i, x: c + (x, r * math.sin(2 * math.pi * i / n), r * math.cos(2 * math.pi * i / n))
        for i in range(n):
            self.quad(name, (P(R, i, -w / 2), P(R, i, w / 2), P(R, i + 1, w / 2), P(R, i + 1, -w / 2)), 'tire')
            if style in ('bike', 'suv') and i % 2 == 0:       # 굵은 트레드 블록
                a = 2 * math.pi * (i + .5) / n; self.box(name, c + (0, (R + .1) * math.sin(a), (R + .1) * math.cos(a)), (w + .5, .7, R * .2), 'tire', r=(-math.degrees(a) + 90, 0, 0))
        rim, lit = dict(bike=(.76, .66), sedan=(.80, .74), suv=(.68, 0))[style]; col = 'bronze' if style == 'suv' else 'rim'
        for s in (1, -1):
            x = s * w / 2; self.ring(name, c, R * rim, R, x, s, 'tire')
            if lit: self.ring(name, c, R * lit, R * rim, x + s * .05, s, 'cyan')
            self.ring(name, c, R * .3, R * (lit or rim), x - s * .45, s, 'black')
            if style == 'bike':
                self.ring(name, c, R * .26, R * .5, x + s * .06, s, 'steel'); self.ring(name, c, 0, R * .26, x + s * .3, s, 'dark')
                for k in range(3): a = k * 120; self.box(name, c + (x - s * .25, 0, 0), (.4, R * 1.3, .8), 'rim', r=(a, 0, 0))
            else:
                self.ring(name, c, 0, R * .2, x + s * .25, s, 'dark' if style == 'sedan' else 'black')
                m = 5 if style == 'sedan' else 8
                for k in range(m):
                    a = 2 * math.pi * k / m; L = R * (lit or rim); d = np.array((0, math.sin(a), math.cos(a)))
                    self.limb(name, c + (x, 0, 0) + d * R * .16, c + (x, 0, 0) + d * L, (.9, 1.4 if style == 'sedan' else 1.1), (.7, .8 if style == 'sedan' else 1.1), col if style == 'suv' else 'steel')
                if style == 'suv': self.ring(name, c, R * .58, R * .68, x + s * .2, s, 'bronze')

    def shell(self, sec, rows):
        """sec: [(z, [(x, y) 아래→위 가운데])]. rows(구간, 줄) -> 재질. 좌우를 함께 만든다."""
        for k, ((z0, A), (z1, B)) in enumerate(zip(sec, sec[1:])):
            for i in range(len(A) - 1):
                m = rows(k, i)
                if not m: continue
                o = {}
                if isinstance(m, tuple): m, o = m
                (ax, ay), (bx, by), (cx, cy), (dx, dy) = A[i], A[i + 1], B[i], B[i + 1]
                q = [(bx, by, z0), (ax, ay, z0), (cx, cy, z1), (dx, dy, z1)]          # +x 쪽에서 보면 앞(-z)이 오른쪽
                self.quad('body', q[::-1], m, **o); self.quad('body', [(-x, y, z) for x, y, z in q], m, **o)

    def cap(self, z, A, mats, front):
        for i in range(len(A) - 1):
            (ax, ay), (bx, by) = A[i], A[i + 1]; q = [(bx, by, z), (ax, ay, z), (-ax, ay, z), (-bx, by, z)]
            self.quad('body', q if front else q[::-1], mats[i])


def bike():
    m = Ride('bike'); F, B = (0, 5.4, -13.2), (0, 5.6, 13)
    m.bone('fork', (0, 13.5, -8), 'body')
    m.wheel('front', F, 5.4, 2.6, 'bike'); m.bones['front'] = ('fork', m.bones['front'][1]); m.wheel('back', B, 5.6, 3.4, 'bike')
    # 앞 포크와 흙받이, 캘리퍼
    m.rods((2.1, 5.4, -13.2), (2.1, 11, -10.4), 1, 'steel', 'fork'); m.rods((2.1, 9.4, -11.2), (2.1, 16.4, -7.4), 1.3, 'bronze', 'fork'); m.two(1.6, 4.4, -11.8, 2.5, 7.8, -10.2, 'bronze', 'fork')
    m.slabs([(-18.4, 9.8), (-15.5, 11.8), (-14, 11.6), (-15, 10.6)], 1.7, 2.6, 'white', bone='fork'); m.slabs([(-14, 11.7), (-10.4, 11.4), (-11, 9.8), (-15, 10.6)], 1.7, 2.6, 'white', bone='fork'); m.slabs([(-10.4, 11.4), (-9, 8), (-11, 9.8)], 1.7, 2.6, 'white', bone='fork'); m.b(-1.9, 11.2, -16, 1.9, 11.9, -10, 'white', 'fork')
    # 핸들과 계기판
    m.rods((1.4, 16.6, -7.2), (6.4, 17.2, -5), .9, 'dark', 'fork'); m.rods((4.2, 17, -5.8), (7.2, 17.3, -4.6), 1.3, 'black', 'fork'); m.rods((3.6, 16.6, -7), (6.4, 16.8, -6.2), .4, 'steel', 'fork')
    m.b(-1.7, 17, -8.4, 1.7, 17.6, -6.4, 'dark', 'fork', r=(-28, 0, 0)); m.b(-1.2, 17.55, -8.1, 1.2, 17.75, -6.8, 'cyan', 'fork', r=(-28, 0, 0))
    # 앞 카울: 뾰족한 코와 전조등, 바람막이
    nose = [(-13.6, 13.4), (-14.2, 14.6), (-9, 18.6), (-5.4, 17.8), (-6.4, 14), (-10.6, 12.8)]
    m.slabs(nose, 0, 2.9, 'white', inset=1.1, rim='white'); m.slabs([(-14.4, 13.9), (-14.2, 14.8), (-10.4, 15.4), (-11.2, 14)], 1, 2.75, 'cyan'); m.b(-1.2, 12.9, -13.5, 1.2, 14.2, -12.6, 'dark')
    m.hexa('body', [(1.9, 17.4, -10.2), (-1.9, 17.4, -10.2), (-1.9, 17.6, -9.4), (1.9, 17.6, -9.4), (1.3, 21.4, -5.6), (-1.3, 21.4, -5.6), (-1.3, 21.4, -5.2), (1.3, 21.4, -5.2)], 'visor')
    m.rods((2, 17.5, -10), (1.4, 21.4, -5.5), .35, 'cyan')
    # 옆 카울: 큰 판 하나와 아래로 접힌 판
    m.slabs([(-9.6, 15.4), (-3.4, 15), (-1.2, 13), (-4.4, 11.6), (-10, 11.4), (-11, 13)], 2.2, 3.7, 'white', inset=.6); m.slabs([(-9.9, 11.7), (-4.5, 11.8), (-6, 6), (-7.8, 5.4)], 2.2, 3.55, 'white', inset=.5)
    m.slabs([(-8.6, 13.9), (-7.4, 14.3), (-6.2, 14.2), (-7.4, 13.6)], 3.2, 3.85, 'cyan'); m.slabs([(-5.6, 12.4), (-2.4, 12.6), (-3.2, 11.4), (-5.4, 9)], 2.2, 3.2, 'dark')
    m.slabs([(-7, 3), (-5.4, 6.4), (-2, 5.4), (.4, 4), (0, 2.9)], .8, 3, 'white', inset=.5); m.slabs([(-5, 3.6), (-4, 5), (-2.6, 4.2)], 2.8, 3.1, 'black')
    # 연료통, 안장, 꼬리
    m.slabs([(-6, 15.6), (-4.6, 18.4), (-1, 18.9), (2.4, 17.6), (3.6, 14.6), (-1, 13.4)], 0, 3.2, 'white', inset=1.3); m.b(-1.3, 17.6, -4.8, 1.3, 19.2, 1.4, 'dark', top=(.8, .8))
    m.slabs([(2.4, 15.4), (4, 13.8), (8, 14.2), (7.6, 15.5), (4.4, 15)], 0, 2.5, 'black', inset=.4); m.slabs([(7.4, 15.5), (7.9, 14.2), (9.8, 16), (9, 17)], 0, 2.4, 'black', inset=.3); m.b(-2, 16.4, 8.8, 2, 17.8, 13.4, 'black', r=(5, 0, 0), top=(.8, .9))
    m.slabs([(4, 13.6), (9.4, 16.6), (16.2, 18.2), (15.2, 16.4), (9.6, 13), (5, 12.6)], .4, 2.52, 'white', inset=.6); m.slabs([(10.6, 16), (15, 17.3), (14.6, 16.9), (10.8, 15.5)], 2.2, 2.62, 'cyan')
    m.two(.8, 16.5, 14.9, 2.2, 17.4, 15.7, 'red'); m.b(-1, 13.4, 11.4, 1, 14.2, 16, 'dark', r=(12, 0, 0))
    # 뼈대
    m.rods((2.3, 15, -5), (2.5, 9.6, 3.4), 1.5, 'dark', t2=2.4); m.rods((2.4, 13, 1), (2.6, 4.6, 4.6), 1.6, 'dark', t2=2.6); m.rods((2.3, 11.6, 3), (2, 14.4, 9), .9, 'bronze'); m.rods((2.3, 9.6, 4), (2, 13, 10), .9, 'bronze')
    # 엔진: 구리 냉각핀 실린더와 육각 마력핵
    for i in range(5): m.b(-2.3, 8 + i * 1.05, -4.8 - i * .22, 2.3, 8.7 + i * 1.05, -1.2 - i * .22, 'bronze')
    m.b(-1.8, 8, -4.6, 1.8, 13, -1.6, 'dark'); m.b(-2.2, 4, -4.4, 2.2, 8.2, 4, 'dark')
    H = lambda R, z=-1.8, y=6.6: [(z + R * math.cos(math.radians(60 * k + 30)), y + R * math.sin(math.radians(60 * k + 30))) for k in range(6)]
    m.slabs(H(2.7), 2, 3.4, 'bronze', inset=.5); m.slabs(H(1.5), 3.3, 3.7, 'cyan'); m.slabs(H(2.2, 3, 6.6), 2, 3, 'grey', inset=.5)
    m.rods((2.8, 9.2, -.6), (2.8, 10.6, .6), .5, 'cyan'); m.rods((2.8, 10.6, .6), (2.8, 8, 1.9), .5, 'cyan'); m.rods((2.9, 6.4, -4), (2.9, 9.6, -5.6), .5, 'cyan')
    # 스윙암, 체인, 발판, 완충기
    m.rods((2.5, 6.8, 4), (2.5, 5.6, 13.4), 1.2, 'dark', t2=2.2); m.two(2.6, 4.7, 12, 3.3, 6.5, 14, 'steel'); m.rod((-2.1, 7.4, 4), (-2.1, 7.6, 13), .3, 'black'); m.rod((-2.1, 4.8, 4), (-2.1, 3.8, 13), .3, 'black')
    for i in range(4): m.b(-.9, 8.6 + i * .9, 6.6 + i * .3, .9, 9.1 + i * .9, 8.4 + i * .3, 'bronze')
    m.rod((0, 8, 7.4), (0, 13, 9), .7, 'steel'); m.rods((2.8, 6, 4.4), (4.6, 5, 5.6), .7, 'steel'); m.two(3, 4.6, 4.6, 5, 5.1, 6.2, 'dark'); m.slabs([(5, 8), (6.2, 8.6), (6.6, 6), (5.4, 5.4)], 2.8, 3.4, 'white'); m.b(-1.4, 2.8, 2, 1.4, 3.8, 6.4, 'bronze')
    m.slabs([(8, 11.2), (12.6, 12.4), (12.6, 11.6), (9, 10.6)], 0, 1.9, 'dark'); m.slabs([(12.6, 12.4), (16.4, 10.4), (12.6, 11.6)], 0, 1.9, 'dark')
    # 배기: 두 갈래, 뒤로 푸른 불빛
    for s in (1, -1):
        m.rod((s * 2.6, 9.4, 4), (s * 2.9, 12, 9), 1.1, 'steel'); m.tube((s * 2.9, 11.9, 8.8), (s * 3, 14, 13.4), 1.15, 'dark'); m.tube((s * 3, 14, 13.4), (s * 3.05, 14.9, 15.4), 1.35, 'bronze', 'bronze'); m.tube((s * 3, 13.4, 12.1), (s * 3, 13.75, 12.9), 1.25, 'cyan'); m.tube((s * 3.05, 14.9, 15.3), (s * 3.05, 14.98, 15.55), .85, 'cyan', 'cyan')
    return m


def sedan():
    m = Ride('sedan')
    S = [(-37, [(11, 4), (13, 6.5), (13.4, 9.4), (12, 10.4), (0, 10.8)]), (-33, [(14, 3.4), (15.2, 6.5), (15.2, 10.6), (12.4, 12), (0, 12.4)]), (-16, [(14.4, 3), (15.4, 6.5), (15.2, 12.6), (12.4, 14.2), (0, 14.8)]),
         (-3, [(14.2, 3), (15, 6.5), (15, 13.4), (11, 21.8), (0, 22.6)]), (9, [(14.2, 3), (15, 6.5), (15, 13.8), (11, 22.2), (0, 23)]), (18, [(14.4, 3), (15.4, 6.5), (15.4, 14.2), (10.8, 20.4), (0, 21.2)]), (29, [(14.4, 3.4), (15.6, 6.5), (15.6, 14.4), (12.4, 16), (0, 16.4)]), (36, [(13, 4.4), (14.6, 6.5), (14.6, 13.4), (12.8, 14.8), (0, 15.2)])]
    m.shell(S, lambda k, i: {0: 'dark', 1: 'white', 2: 'white' if k in (0, 1, 6) else 'glass', 3: 'glass' if k in (2, 5) else 'white'}[i])
    m.cap(-37, S[0][1], ['dark', 'dark', 'white', 'white'], True); m.cap(36, S[-1][1], ['dark', 'dark', 'white', 'white'], False)
    m.shell([(z, [(12, 3.4), (0, 3.4)]) for z in (-36, 36)], lambda k, i: 'black')
    # 지붕과 보닛의 짙은 띠, 유리 기둥
    m.b(-7, 22.5, -2.6, 7, 23.1, 9, 'dark', r=(-1.8, 0, 0)); m.b(-5, 13.4, -28, 5, 14, -19, 'dark', r=(-8, 0, 0), slats=3); m.b(-1.1, 23, 7, 1.1, 24.6, 9.6, 'dark', top=(.5, .4)); m.b(-2.6, 21.4, 16.4, 2.6, 22, 17.6, 'red', r=(-14, 0, 0))
    for z0, z1 in ((2.4, 4),): m.rods((15.15, 13.4, z0), (11.1, 22, z1), .8, 'dark', t2=1.6)
    m.rods((15.1, 13.9, 14.4), (11, 21.4, 14), .8, 'white', t2=3); m.rods((15.15, 13.2, -10), (15.15, 14, 21), .5, 'bronze', t2=.6)
    # 문 이음매, 손잡이, 거울
    m.two(15.1, 5, -6, 15.5, 13, -5.6, 'dark'); m.two(15.2, 5, 5, 15.6, 13.2, 5.4, 'dark'); m.two(15.2, 11, 2, 15.8, 11.8, 4.6, 'steel'); m.two(15.2, 11.2, 13, 15.8, 12, 15.6, 'steel'); m.two(15, 13.6, -9.6, 18, 16, -7.6, 'white', top=(.9, .7)); m.two(15.4, 13.9, -7.7, 17.8, 15.7, -7.5, 'black')
    # 옆면 짙은 판과 마력선
    m.slabs([(-7, 9.6), (4, 9.2), (20, 5), (-10, 4.6), (-12, 7)], 14.9, 15.7, 'dark'); m.slabs([(-4, 7.2), (15, 6.6), (17.4, 6), (-4.6, 6.6)], 15.5, 15.85, 'cyan'); m.slabs([(17.4, 6), (20.6, 9.6), (21.2, 9.6), (18, 6)], 15.3, 15.85, 'cyan')
    # 바퀴 덮개와 바퀴
    for z in (-22.5, 22.5):
        for s in (1, -1):
            for a in range(0, 180, 30):
                t0, t1 = math.radians(a), math.radians(a + 30); R0, R1 = 6.7, 8.5; p = lambda R, t, x: (s * x, 5.4 + R * math.sin(t), z + R * math.cos(t))
                q = [p(R1, t1, 16.1), p(R0, t1, 16.1), p(R0, t0, 16.1), p(R1, t0, 16.1)]; m.quad('body', q if s > 0 else q[::-1], 'white', flat=True)
                q = [p(R0, t0, 16.1), p(R0, t1, 16.1), p(R0, t1, 11), p(R0, t0, 11)]; m.quad('body', q if s > 0 else q[::-1], 'black', flat=True); q = [p(R1, t0, 16.1), p(R1, t1, 16.1), p(R1, t1, 15), p(R1, t0, 15)]; m.quad('body', q[::-1] if s > 0 else q, 'white', flat=True)
            q = [(s * 15.75, 5.4 + 6.7 * math.sin(math.radians(a)), z + 6.7 * math.cos(math.radians(a))) for a in range(0, 181, 30)]
            for i in range(1, 6): t = (q[0], q[i], q[i + 1]); m.tri('body', *(t[::-1] if s > 0 else t), 'black', flat=True)
        for s, n in ((1, 'l'), (-1, 'r')): m.wheel(('f' if z < 0 else 'b') + n, (s * 14.6, 5.4, z), 5.6, 3.4, 'sedan')
    # 앞: 가는 전조등, 구리 입술
    m.two(6, 8.2, -37.4, 13.2, 9.6, -36.4, 'cyan'); m.b(-5.4, 5, -37.5, 5.4, 9.4, -36.6, 'black', slats=4); m.b(-13, 2.4, -38, 13, 3.8, -34, 'dark'); m.two(8, 2, -38.4, 14.4, 3, -33, 'bronze')
    # 뒤: 잇는 불빛 띠, 붉은 등, 확산기, 날개, 옆 추진기
    m.two(8.6, 10.4, 35.6, 14.9, 13, 36.5, 'red'); m.two(8.4, 12.2, 36.2, 14.6, 12.8, 36.7, 'cyan'); m.b(-8.6, 11.6, 35.7, 8.6, 12.5, 36.6, 'cyan'); m.b(-8.6, 9.6, 35.7, 8.6, 11.4, 36.3, 'dark'); m.b(-3.4, 6.4, 35.8, 3.4, 8, 36.6, 'cyan'); m.two(9.4, 5.6, 35.4, 14.2, 9, 36.4, 'black', slats=3)
    m.b(-13.2, 2.6, 33, 13.2, 5.4, 36.8, 'dark'); [m.b(x - .4, 1.4, 32.4, x + .4, 4.6, 37.2, 'black') for x in (-5, -1.7, 1.7, 5)]; m.two(8, 4.8, 36, 14.4, 5.8, 37.2, 'bronze'); m.two(13.4, 2, 28.4, 16, 5, 34, 'bronze')
    m.b(-13, 16.8, 30.6, 13, 17.6, 35, 'dark', r=(-7, 0, 0)); m.two(9.6, 15, 31.6, 10.6, 17, 33.6, 'dark')
    for s in (1, -1): m.tube((s * 14.2, 16.2, 19.4), (s * 14.2, 16.2, 27), 1.7, 'grey', 'dark', r2=1.8); m.tube((s * 14.2, 16.2, 22.6), (s * 14.2, 16.2, 24.4), 2.05, 'dark', 'dark'); m.tube((s * 14.2, 16.2, 26.6), (s * 14.2, 16.2, 27.2), 1.1, 'cyan', 'cyan')
    m.two(14.4, 2, -13, 16, 3.8, 14, 'bronze'); m.two(14.4, 2.4, -15, 16.2, 6, -12, 'bronze')
    return m


def suv():
    m = Ride('suv'); g = 6
    S = [(-34, [(13, g), (13.4, 10), (13.4, 16.6), (12.6, 17.6), (0, 18)]), (-13, [(13.4, g), (13.8, 10), (13.8, 17.6), (13, 18.8), (0, 19.4)]), (-7.6, [(13.6, g), (14, 10), (14, 18.4), (12.4, 27.4), (0, 28)]), (31, [(13.6, g), (14, 10), (14, 18.4), (12.8, 28), (0, 28.6)]), (33, [(13.4, g), (13.8, 10), (13.8, 18.4), (12.4, 27.4), (0, 27.8)])]
    m.shell(S, lambda k, i: {0: 'dark', 1: ('white', dict(seam=0)), 2: 'white' if k == 0 else 'white', 3: 'glass' if k == 1 else 'grey' if k == 2 else 'white'}[i])
    m.cap(-34, S[0][1], ['dark', 'dark', 'white', 'white'], True); m.cap(33, S[-1][1], ['dark', 'white', 'white', 'dark'], False); m.shell([(z, [(13, g), (0, g)]) for z in (-34, 33)], lambda k, i: 'black')
    # 창: 앞문·뒷문·짐칸 환기 패널. 옆면은 위로 갈수록 안으로 기운다
    def pane(z0, z1, y0, y1, mat, t=.35, **o):
        X = lambda y: 14 - (y - 18.4) * .14
        for s in (1, -1):
            q = [(s * (X(y1) + t), y1, z0), (s * (X(y0) + t), y0, z0), (s * (X(y0) + t), y0, z1), (s * (X(y1) + t), y1, z1)]; m.quad('body', q[::-1] if s > 0 else q, mat, **o)
    for z0, z1 in ((-5.4, 4.4), (7, 16)): pane(z0 - .9, z1 + .9, 17.9, 27, 'dark', .3); pane(z0, z1, 18.7, 26.2, 'glass', .45)
    pane(19, 28.6, 18.2, 26.8, 'dark', .5)
    for i in range(4): pane(20.4, 27.4, 19.4 + i * 1.8, 20.3 + i * 1.8, 'cyan', .7)
    for i in range(4): m.two(14, 14.6, 18.8 + i * 2.2, 15.2, 17.6, 20 + i * 2.2, 'cyan')
    m.two(13.8, 13.4, 18, 15.4, 14.8, 27.6, 'bronze'); m.rods((14.2, 17.4, 28.4), (13.6, 25, 29.6), .6, 'cyan'); m.rods((13.6, 25, 29.6), (11, 29.6, 27), .6, 'cyan')
    # 문 이음매, 경첩, 손잡이
    for z in (-7, 5.4, 17.6): m.two(13.9, 8, z, 14.3, 18.4, z + .4, 'dark')
    for z in (-6.6, 5.9):
        for y in (10.6, 15.6): m.two(14, y, z, 15, y + 1.4, z + 2, 'bronze')
    for z in (2, 13.4): m.two(14, 14.6, z, 14.8, 15.6, z + 2.6, 'dark')
    m.two(14, 18, -9.4, 18, 21.6, -7.2, 'dark'); m.two(14.6, 18.4, -7.3, 17.6, 21.2, -7, 'cyan')
    # 바퀴와 각진 덮개
    for z in (-22, 21.5):
        for s in (1, -1):
            for pts in ([(-10.4, g + 1), (-8, 15.4), (-5.8, 14), (-8, g + 1)], [(-8, 15.4), (8, 15.4), (5.8, 14), (-5.8, 14)], [(8, 15.4), (10.4, g + 1), (8, g + 1), (5.8, 14)]): m.slab([(z + a, y) for a, y in pts], s * 12, s * 17, 'dark')
            q = [(z - 8, 5), (z - 6, 14.2), (z + 6, 14.2), (z + 8, 5)]; m.slab(q, s * 13, s * 14.2, 'black')
        for s, n in ((1, 'l'), (-1, 'r')): m.wheel(('f' if z < 0 else 'b') + n, (s * 14.4, 6.6, z), 6.8, 4.6, 'suv')
    m.two(13.4, 4.6, -11, 16.6, 5.8, 11, 'dark'); m.two(14, 5.8, -8, 16.8, 6.3, -1, 'bronze'); m.two(14, 5.8, 2, 16.8, 6.3, 9, 'bronze')
    # 앞: 범퍼와 보호대, 전조등
    m.b(-15, 5.4, -38, 15, 9.6, -33.6, 'dark'); m.b(-8, 11, -34.6, 8, 16.4, -33.8, 'black', slats=0, seam=6); m.two(9, 11.6, -34.8, 12.8, 15.4, -33.8, 'cyan'); m.two(13, 14.4, -33, 13.9, 16, -30, 'amber'); m.two(13.4, 12.6, -31, 14.4, 13.6, -14, 'cyan')
    m.rods((11, 9.4, -37), (11, 18.6, -36.4), 1.4, 'dark'); m.rod((-11.6, 18.4, -36.4), (11.6, 18.4, -36.4), 1.4, 'dark'); m.rods((11, 18.4, -36.4), (12.4, 19.4, -14), 1, 'dark'); m.b(-5, 18.4, -28, 5, 19.3, -17, 'dark', r=(-3.6, 0, 0), slats=4); m.two(11.4, 19, -21, 13.2, 20.4, -18.6, 'bronze')
    # 지붕 짐받이와 조명대
    for x in (-11, 11): m.rod((x, 31.4, 0), (x, 31.4, 30), .9, 'dark'); m.rod((x, 29.8, 0), (x, 29.8, 30), .8, 'dark')
    for z in (0, 30): m.rod((-11, 31.4, z), (11, 31.4, z), .9, 'dark'); m.rod((-11, 29.8, z), (11, 29.8, z), .8, 'dark')
    for z in range(5, 30, 5): m.b(-11, 29.5, z - .5, 11, 30, z + .5, 'black')
    for x in (-11, 11):
        for z in (1.5, 28.5): m.b(x - 1.1, 27.6, z - 1.2, x + 1.1, 32.2, z + 1.2, 'bronze')
    m.b(-9, 28.6, -5, 9, 31, -2.6, 'dark'); m.two(1, 29, -5.3, 8, 30.6, -4.8, 'cyan')
    # 뒤: 마력 연료통, 등, 범퍼
    m.b(-9.6, 19.4, 32.6, 9.6, 26.6, 33.5, 'glass'); m.b(-3, 27.4, 32.6, 3, 28.4, 33.6, 'red')
    m.b(-6.4, 11, 33, 6.4, 23, 37, 'dark'); m.rods((4, 11.4, 37.2), (4, 22.4, 37.2), 3.4, 'grey', t2=3); m.b(-1.6, 13, 36.6, 1.6, 21, 38, 'cyan'); m.two(2.9, 13.6, 37.9, 5.1, 20, 38.9, 'cyan'); [m.b(-6.8, y, 33.4, 6.8, y + 1.5, 39.2, 'bronze') for y in (11.6, 20.8)]
    m.two(11, 10.6, 32.8, 13.9, 17.4, 33.7, 'red'); m.two(11, 12.6, 33, 14, 15.4, 33.9, 'cyan'); m.b(-15, 5.4, 32.6, 15, 9.6, 37.4, 'dark'); m.two(9.4, 6.4, 37, 12.6, 8.6, 37.7, 'cyan'); m.two(6, 5, 33, 7.6, 10, 38, 'bronze'); m.b(-2, 5.8, 37, 2, 8.6, 38.8, 'black'); m.rods((13.4, 19, 32.6), (12.6, 26, 32.2), 1.2, 'bronze')
    return m


def topcase():
    """바이크 뒤에 얹는 배달 상자. 바이크와 같은 좌표를 쓴다."""
    m = Ride('topcase'); y0, y1, z0, z1, w = 18.4, 27.6, 6.4, 18.4, 6.2
    m.b(-2.4, 14.6, 8, 2.4, 18.6, 16, 'steel'); m.b(-w, y0, z0, w, 24.4, z1, 'dark'); m.b(-w - .3, 24.4, z0 - .3, w + .3, 25.2, z1 + .3, 'black'); m.b(-w, 25.2, z0, w, y1, z1, 'grey', top=(.93, .93))
    for z in (z0 - .25, z1 - 1.3):
        for s in (1, -1): x = s * (w - .45); m.b(x - .75, y0 - .2, z, x + .75, 24.4, z + 1.55, 'steel')
    m.two(w - .05, 19.2, 8.4, w + .3, 20, 16.4, 'black'); m.two(w, 21, 9.4, w + .5, 23.6, 11, 'steel'); m.two(w, 21, 13.8, w + .5, 23.6, 15.4, 'steel')
    m.two(w - .1, 25.9, 8.6, w + .12, 26.5, 16.2, 'cyan'); m.b(-3.4, 26, z1 - .3, 3.4, 26.6, z1 + .1, 'cyan')
    for s in (1, -1): m.b(s * 4.6 - .3, 19.2, z1 - .1, s * 4.6 + .3, 23.4, z1 + .22, 'cyan')
    # 뒷면 글자
    G = dict(R=('110', '101', '110', '101', '101'), I=('1', '1', '1', '1', '1'), F=('111', '100', '110', '100', '100'), T=('111', '010', '010', '010', '010')); u = .52; x = -3.3
    for ch in 'RIFT':
        for r, row in enumerate(G[ch]):
            for c, v in enumerate(row):
                if v == '1': m.b(x + c * u, 22.9 - (r + 1) * u, z1 - .05, x + (c + 1) * u, 22.9 - r * u, z1 + .14, 'white')
        x += (len(G[ch][0]) + 1) * u
    m.b(-2.2, y1, 11.4, 2.2, y1 + .9, 13.2, 'black'); return m


ALL = (bike, sedan, suv, topcase)


def make(preview=None):
    for f in ALL:
        m = f(); m.paint(painter, W=512 if m.name in ('sedan', 'suv') else 256); m.export()
        if preview:
            for n, y, p in (('a', -90, 0), ('b', 145, 18), ('c', 35, 14)): m.preview(f'{preview}/{m.name}_{n}.png', yaw=y, pitch=p, size=(660, 480))


if __name__ == '__main__':
    import sys; make(sys.argv[1])
    from PIL import Image as I
    for n in ('bike', 'sedan', 'suv'):
        S = I.new('RGB', (1980, 480)); [S.paste(I.open(f'{sys.argv[1]}/{n}_{k}.png'), (i * 660, 0)) for i, k in enumerate('abc')]; S.save(f'{sys.argv[1]}/{n}.png')
