"""방호 조끼와 마력 코어 모델, 그리고 장비 화면에 쓰는 여섯 장비 그림."""
import weapons
from weapons import *
from render import shot

B = 'w_web'
BLUR = {'texture': {'blur': True}}


def plate(m, cx, cy, hw, hh, c, z0, z1, t, **k):
    """모서리를 깎은 판. 같은 그림이 이어지도록 무늬 없는 재질을 쓴다."""
    o = (cx, cy, (z0 + z1) / 2); R = k.pop('R', np.eye(3)); at = m.at
    at(R, o)
    m.b(-hw, -hh + c, z0 - o[2], hw, hh - c, z1 - o[2], t, **k); m.b(-hw + c, -hh, z0 - o[2] + .004, hw - c, hh, z1 - o[2], t, **k)
    for x in (-1, 1):
        for y in (-1, 1): d = c * .7071; X, Y = x * (hw - c), y * (hh - c); m.b(X - d, Y - d, z0 - o[2] + .008, X + d, Y + d, z1 - o[2], t, R=rz(45), **k)
    at()


def vest():
    m = W(); F = 'w_plate'
    # 안감, 등판
    m.b(1.2, .6, 4.4, 14.8, 12, 5.8, D); m.b(3, 11.5, 4.2, 13, 14.4, 5.6, D); m.b(1.6, .4, 12.4, 14.4, 14.6, 13.6, D); m.b(3, 14.4, 12.2, 13, 16.8, 13.4, D); m.b(3, 2, 13.4, 13, 13, 14, K)
    for s in (-1, 1):
        def q(a, y0, z0, b, y1, z1, t, **k): x = sorted((8 + s * a, 8 + s * b)); return m.b(x[0], y0, z0, x[1], y1, z1, t, **k)
        # 옆구리와 겨드랑이 아래 둘레
        q(6.6, .6, 5, 7.9, 6.8, 13, D); q(6.5, 6.6, 5, 7.6, 8.2, 13, A); q(6.3, 8, 4.6, 7.5, 11.4, 6.2, D, R=rx(8)); q(6.3, 8, 11.8, 7.5, 12, 13.4, D, R=rx(-8))
        for y in (1.6, 4.4): q(7.8, y, 5.2, 8.2, y + 1.4, 12.8, B); q(8.1, y - .1, 8.4, 8.4, y + 1.5, 9.4, K)
        # 가슴판
        R = ry(s * -11); c = (8 + s * 3.75, 10.9, 3.3)
        plate(m, *c[:2], 3.55, 3.2, 1.5, 2.3, 4.6, F, R=R); plate(m, 8 + s * 6.7, 10.2, 1.5, 2.3, .8, 3.7, 5.8, F, R=ry(s * -46)); plate(m, 8 + s * 3.3, 7.9, 2.5, 1.2, .8, 2.7, 4.4, D, R=R)
        # 마력 회로: 겨드랑이에서 명치로 꺾여 내려온다
        def g(a, y0, b, y1, z=2.02):
            x0, x1 = 8 + s * a, 8 + s * b; L = math.hypot(x1 - x0, y1 - y0); m.at(R, c); X, Y = (x0 + x1) / 2 - c[0], (y0 + y1) / 2 - c[1]
            m.b(X - L / 2 - .12, Y - .24, z - c[2], X + L / 2 + .12, Y + .24, z - c[2] + .5, G, emit=15, R=rz(math.degrees(math.atan2(y1 - y0, x1 - x0)))); m.at()
        g(6.9, 12.2, 5.3, 11.7); g(5.3, 11.7, 4.2, 9.7); g(4.2, 9.7, 2.9, 9.2); g(2.9, 9.2, 2.3, 8.2)
        q(5.2, 5.9, 3.9, 6.9, 6.4, 4.6, G, emit=15); q(5.2, 4, 3.9, 5.7, 6.2, 4.6, G, emit=15)
        # 어깨끈
        P = dict(R=rx(17), o=(8, 13, 3.4))
        q(3.1, 12.9, 3.2, 6.2, 18.6, 4.6, A, **P); q(3.1, 17.7, 5, 6.2, 18.9, 11, A); q(3.1, 14, 11.4, 6.2, 18.6, 12.8, A, R=rx(-10), o=(8, 15, 12))
        q(3.7, 13, 2.8, 5.6, 19, 4.4, B, **P); q(3.7, 18.7, 5, 5.6, 19.3, 11, B)
        q(3.3, 14.9, 2.3, 6, 16, 4, C, **P); q(3.3, 12.3, 1.9, 6, 13.5, 3.6, C, **P); q(3.9, 13.4, 2.2, 5.4, 15, 3.6, C, **P); q(4.15, 13.7, 2, 5.15, 14.7, 2.6, K, **P); q(4, 10.8, 1.5, 5.3, 12.4, 2.6, B, R=rx(5), o=(8, 12, 3))
        # 깃
        m.at(ry(s * -10) @ rz(s * 9), (8, 14.6, 3.6)); x = sorted((0, s * 3.4)); m.b(x[0], -1, -1, x[1], 1.7, .9, D); x = sorted((s * .1, s * 2.6)); m.b(x[0], -.2, -1.35, x[1], .3, -.9, G, emit=15); x = sorted((s * 2.3, s * 2.8)); m.b(x[0], -.2, -1.35, x[1], 1.2, -.9, G, emit=15); m.at()
    # 주머니: 오른쪽 앞 둘, 왼쪽 하나
    for x in (9.9, 13): m.b(x, -.2, 1.4, x + 2.7, 4.6, 4.6, D); m.b(x - .15, 3.4, 1.1, x + 2.85, 5.3, 4.7, K); m.b(x + .95, 2.2, .8, x + 1.75, 4, 1.4, C)
    m.b(-.9, 0, 3.4, 1.9, 5.2, 6.4, D, R=ry(24)); m.b(-1.05, 4, 3.2, 2.05, 5.9, 6.5, K, R=ry(24)); m.b(.1, 2.6, 2.9, .9, 4.6, 3.5, C, R=ry(24))
    # 가운데: 마력선, 잠금쇠, 배판 셋
    m.b(7.6, 9.8, 2.1, 8.4, 13.4, 2.8, G, emit=15); m.b(7.1, 9.6, 2.6, 8.9, 13.6, 3.8, D)
    plate(m, 8, 8.4, 1.8, 1.05, .7, 1.2, 2.8, C); m.b(7.1, 8.15, 1, 8.9, 8.7, 1.4, K)
    for i, w in enumerate((3.9, 3.6, 3.2)):
        y = 5.9 - i * 2.7; z = 2 + i * .15
        plate(m, 8, y, w, 1.15, .7, z, 4.4, F); m.b(8 - w * .5, y - 1.5, z - .25, 8 + w * .5, y + .5, 4, A)
        for s in (-1, 1): m.b(8 + s * (w - .8) - .28, y - .45, z - .1, 8 + s * (w - .8) + .28, y + .45, 2.6, K)
    plate(m, 8, -1.4, 2.8, .8, .5, 2.8, 4.6, D)
    return m


def core():
    m = W(); O = (8, 8, 8)
    for i in range(4):
        # 모서리 블록과 구리 창틀
        m.at(rz(45 + 90 * i), O)
        m.b(-4.1, 5.6, -3.9, 4.1, 10, 3.9, D); m.b(-3.2, 9.9, -3, 3.2, 10.5, 3, K); m.b(-3, 5.2, -2.6, 3, 5.7, 2.6, D); m.b(-1.1, 5.1, -2.2, 1.1, 5.5, 2.2, G, emit=15)
        t = G if i == 3 else K
        m.b(-2, 6.6, -4.3, 2, 9.2, -3.7, t, emit=15 if i == 3 else 0)
        m.b(-2.7, 9.1, -4.7, 2.7, 9.8, -3.6, C); m.b(-2.7, 6, -4.7, 2.7, 6.7, -3.6, C); m.b(-2.7, 6.65, -4.68, -2, 9.15, -3.6, C); m.b(2, 6.65, -4.68, 2.7, 9.15, -3.6, C)
        if i != 3:
            for x in (-1.2, 0, 1.2): m.b(x - .25, 6.7, -4.5, x + .25, 9.1, -4, S)
        m.b(-2.3, 10.3, -2, 2.3, 10.9, 2, C); m.b(-1.6, 10.7, -1.3, 1.6, 11, 1.3, G, emit=15)
        # 곧은 변: 흰 레일 두 줄과 구리 죔쇠
        m.at(rz(90 * i), O)
        m.b(-4.4, 6.5, -3.3, 4.4, 9.2, -1.1, A); m.b(-4.4, 6.5, 1.1, 4.4, 9.2, 3.3, A); m.b(-4.2, 6, -1.4, 4.2, 8.6, 1.4, K); m.b(-1.2, 8.5, -.8, 1.2, 9, .8, G, emit=15)
        m.b(-1.7, 5.6, -4.5, 1.7, 10.1, -3.2, C); m.b(-1.7, 9.4, -4.45, 1.7, 10.4, 4.45, C); m.b(-1.7, 5.6, 3.2, 1.7, 10.1, 4.5, C); m.b(-1.7, 5.4, -4.45, 1.7, 6.1, 4.45, C); m.b(-.55, 6.6, -4.8, .55, 9, -4.3, G, emit=15)
    # 결정 둘레를 도는 끊긴 고리
    for r, n, skip in ((5, 32, 8), (4.45, 32, 5)):
        for i in range(n):
            if i % skip: m.at(rz(360 / n * i), O); w = r * math.pi / n * (1.02 if skip == 8 else .8); m.b(-w, r - .09, -2.2, w, r + .09, -2, G, emit=15)
    m.at()
    # 정이십면체 결정
    p = (1 + 5 ** .5) / 2; V = [(0, s * 1, t * p) for s in (-1, 1) for t in (-1, 1)]; V += [(a, b, 0) for s in (-1, 1) for t in (-1, 1) for a, b in ((s, t * p),)]; V += [(t * p, 0, s) for s in (-1, 1) for t in (-1, 1)]
    V = np.array(V, float); V = V / np.linalg.norm(V[0]) @ (rx(14) @ ry(20)).T; m.tris = []; tone = ['#1f7f96', '#2f9fb4', '#4cc4d2', '#86e6ec', '#c8f8f8']; e = min(np.linalg.norm(V[0] - v) for v in V[1:]) * 1.05
    for i in range(12):
        for j in range(i):
            for k in range(j):
                if max(np.linalg.norm(V[i] - V[j]), np.linalg.norm(V[j] - V[k]), np.linalg.norm(V[i] - V[k])) < e:
                    n = V[[i, j, k]].mean(0); q = float(n @ np.array([.35, .6, -.72])) / np.linalg.norm(n); q = max(0, min(.999, (q + .9) / 1.85)); T = V[[i, j, k]] * 3.7 + 8; c = T.mean(0)
                    m.tris.append((T, '#a9f1f2')); m.tris.append((c + (T - c) * .93 + n * .08, tone[int(q * 5)]))
    return m


# 장비마다 (모델, 방위, 높이, 기울기). 방위 180 은 서쪽에서 보는 옆모습
VIEW = {'rifle': (180, 14, 4), 'rail': (180, 14, 4), 'pulse': (196, 16, 4), 'blade': (180, 6, -24), 'hammer': (205, 14, 30), 'halberd': (190, 8, 30), 'drone': (232, 30, 0), 'gauntlet': (214, 26, -6), 'vest': (294, 13, 0), 'core': (288, 14, 0)}


def make():
    # 화면 부품: 가로로 사라지는 띠, 둥근 빛, 정렬/잠금/파편 그림
    from hud import V
    white = lambda a: Image.merge('RGBA', [Image.new('L', (a.shape[1], a.shape[0]), 255)] * 3 + [Image.fromarray((a * 255).astype('uint8'))])
    T = Tex(1); T.im = white(np.repeat(np.linspace(1, 0, 64)[None] ** 1.3, 4, 0)); T.save('gui/gear/fade', BLUR)
    y, x = np.mgrid[0:64, 0:64]; T = Tex(1); T.im = white(np.clip(1 - np.hypot(x - 31.5, y - 31.5) / 31.5, 0, 1) ** 1.8); T.save('gui/gear/halo', BLUR)
    v = V(); v.poly((28, 58), (100, 58), (100, 112), (28, 112)); v.arc(64, 56, 25, 180, 360, w=10); v.line((43, 58), (43, 52), w=9); v.line((85, 58), (85, 52), w=9); v.circ(64, 82, 7, c=0); v.save('lock')
    v = V(); v.poly((64, 8), (92, 44), (64, 60), (36, 44)); v.poly((34, 50), (61, 65), (61, 118)); v.poly((94, 50), (67, 65), (67, 118), c=170); v.save('shard')
    v = V()
    for i, w in enumerate((44, 30, 14)): v.line((64 - w, 38 + i * 26), (64 + w, 38 + i * 26), w=8)
    v.save('sort')
    t = Tex(16, c='#5d5142'); c = '#5d5142'; t.r(0, 0, 16, 1, lum(c, .25)); t.r(0, 15, 16, 1, lum(c, -.35)); t.r(0, 5, 16, 1, lum(c, -.18)); t.r(0, 10, 16, 1, lum(c, -.18)); t.save(f'item/{B}'); Tex(16, c='#cfd3d2').save('item/w_plate')
    M = {'rifle': weapons.MODELS['mana_rifle'], 'rail': weapons.MODELS['rail_sniper'], 'pulse': weapons.MODELS['pulse_launcher'], 'blade': weapons.MODELS['mana_blade'], 'hammer': weapons.MODELS['grav_hammer'], 'halberd': weapons.MODELS['arc_halberd'], 'drone': weapons.MODELS['tactical_drone'], 'gauntlet': weapons.MODELS['gravity_gauntlet'], 'vest': vest(), 'core': core()}
    for n, m in M.items():
        for size, w, h in (('', 576, 320), ('_s', 128, 128)):
            T = Tex(1); T.im = shot(m, w, h, *VIEW[n][:2], roll=VIEW[n][2], pad=.07 if size else .05); T.save(f'gui/gear/{n}{size}', BLUR)
