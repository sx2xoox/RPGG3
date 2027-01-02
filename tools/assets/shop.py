"""상점에 놓이는 물건 그림: 소모품과 파편은 여기서 만들고, 탈것은 게임 속 메시를 그대로 찍는다."""
import random
import boats, rides
from hud import V
from weapons import *
from render import shot

BLUR = {'texture': {'blur': True}}


def kit():
    """응급 키트: 흰 상자, 녹십자, 구리 모서리, 손잡이."""
    m = W(); o = (8, 8, 8); green = 'w_med'
    m.b(0, 1, 3, 16, 12, 13, A); m.b(-.2, 6.2, 2.8, 16.2, 7, 13.2, K); m.b(.6, 12, 3.6, 15.4, 12.8, 12.4, A)
    for x in (-.4, 14.6):
        for z in (2.6, 11.8): m.b(x, .8, z, x + 1.8, 12.4, z + 1.6, D)
    m.b(6.9, 2.4, 2.4, 9.1, 10.8, 3.2, green); m.b(3.8, 5.5, 2.38, 12.2, 7.7, 3.2, green)
    for x in (2, 12): m.b(x, 5.4, 2.2, x + 2, 7.8, 3.4, C); m.b(x + .5, 5, 1.9, x + 1.5, 6.6, 2.6, S)
    m.b(4.6, 12.6, 7, 5.8, 15.4, 9, K); m.b(10.2, 12.6, 7, 11.4, 15.4, 9, K); m.b(4.6, 14.6, 6.8, 11.4, 16.2, 9.2, D)
    m.b(15.9, 3, 6, 16.2, 5, 10, G, emit=15); m.b(-.2, 3, 6, .1, 5, 10, G, emit=15)
    return m


def clip():
    """예비 탄창: 살짝 휜 검은 통, 잔량 창, 위로 보이는 마탄."""
    m = W()
    for i in range(6):
        y = i * 2.6; z = (i - 2.5) ** 2 * -.12
        m.b(5.2, y, 3 + z, 10.8, y + 2.7, 13 + z, K if i % 2 else D); m.b(5, y + .5, 4.4 + z, 11, y + 2, 6 + z, S)
        if 0 < i < 5: m.b(4.9, y + .3, 8 + z, 11.1, y + 2.3, 9.4 + z, G, emit=15)
    m.b(4.6, -1.2, 1.8, 11.4, .6, 13, A); m.b(5, -1.6, 2.6, 11, -1.1, 12, C); m.b(5, 15.2, 2.2, 11, 16.8, 12.8, C)
    m.b(6.6, 16.6, 3.6, 9.4, 18, 8.4, G, emit=15); m.b(6.6, 16.6, 8.5, 9.4, 18, 11, S)
    return m


def cell():
    """마력 전지: 양 끝이 금속 뚜껑인 유리통 속에서 마력이 빛난다."""
    m = W()
    m.oct(8, 8, 3.6, 1, 15, 'w_cell', emit=15); m.oct(8, 8, 4.1, 5.4, 6, S); m.oct(8, 8, 4.1, 10, 10.6, S)
    for i in range(4): m.at(ry(45 + 90 * i), (8, 0, 8)); m.b(-.5, .6, -4.7, .5, 15.4, -3.8, D)
    m.at()
    for y0, y1 in ((-3, 1.4), (14.6, 19)): m.oct(8, 8, 5, y0, y1, D); m.oct(8, 8, 5.4, y0 + 1.5, y0 + 2.7, C)
    m.oct(8, 8, 3.8, 19, 20.4, A); m.oct(8, 8, 2, 20.4, 21.6, K); m.oct(8, 8, 3.8, -4.2, -3, K)
    for i in range(4): m.at(ry(90 * i), (8, 0, 8)); m.b(-1, 15.8, -5.5, 1, 17.8, -4.6, A)
    m.at(); return m


def shards(n):
    """파편: 침식 결정 조각이 n 개 모인 무더기."""
    m = W(); m.tris = []; R = random.Random(n * 13 + 1); tone = ['#11485c', '#1a6a80', '#2a92a6', '#4dbccb', '#a5e9ec']; L = np.array([-.35, .7, -.62])
    for i in range(n):
        a = i * 2.4; r = 0 if i == 0 else 1.9 * i ** .5; lean = 0 if i == 0 else R.uniform(16, 34); h = R.uniform(9, 11) if i == 0 else R.uniform(4.5, 8.5) * (1 - .04 * i); w = h * R.uniform(.19, .24)
        base = np.array([8 + math.cos(a) * r, 0, 8 + math.sin(a) * r]); M = ry(-math.degrees(a)) @ rz(-lean) @ ry(R.uniform(0, 70)); k = 6
        ring = lambda t, s: [base + M @ np.array([math.cos(math.tau * j / k) * w * s, h * t, math.sin(math.tau * j / k) * w * s]) for j in range(k)]
        A0, B0, tip, foot = ring(.12, .72), ring(.66, 1.05), base + M @ np.array([w * .2, h, 0]), base + M @ np.array([0, -.4, 0])
        for j in range(k):
            q = (j + 1) % k
            for T in ((B0[j], A0[j], A0[q]), (B0[j], A0[q], B0[q]), (tip, B0[j], B0[q]), (foot, A0[q], A0[j])):
                T = np.array(T); nn = np.cross(T[1] - T[0], T[2] - T[0]); nn /= np.linalg.norm(nn); c = T.mean(0); nn = nn if nn @ (c - (base + M @ np.array([0, h * .45, 0]))) > 0 else -nn
                m.tris.append((T, tone[int(max(0, min(.999, (nn @ L + .75) / 1.6)) * 5)]))
    return m


# 이름: (모델, 방위, 높이, 기울기)
VIEW = {'kit': (300, 22, 0), 'clip': (214, 14, -18), 'cell': (290, 10, -38), 'shard_s': (280, 24, 0), 'shard_m': (280, 24, 0), 'shard_l': (280, 24, 0), 'bike': (212, 10, 0), 'sedan': (226, 14, 0), 'suv': (226, 14, 0), 'jetski': (212, 14, 0)}


def make():
    t = Tex(16, c='#2f9a63'); t.r(0, 0, 16, 1, '#3fb478'); t.r(0, 15, 16, 1, '#237a4d'); t.save('item/w_med')
    t = Tex(16)
    for x, c in enumerate(('#2aa3b4', '#3fc0cd', '#63d9e2', '#9beef2', '#c9fafa', '#9beef2', '#63d9e2', '#3fc0cd')): t.r(x * 2, 0, 2, 16, c)
    t.save('item/w_cell')
    M = {'kit': kit(), 'clip': clip(), 'cell': cell(), 'shard_s': shards(4), 'shard_m': shards(8), 'shard_l': shards(15)}
    m = boats.jetski(); m.paint(rides.painter, W=256); M['jetski'] = m
    for f in rides.ALL[:3]: r = f(); r.paint(rides.painter, W=512 if r.name != 'bike' else 256); M[r.name] = r
    for n, m in M.items():
        T = Tex(1); T.im = shot(m, 576, 320, *VIEW[n][:2], roll=VIEW[n][2], pad=.06, glow=.12 if n in M and n[:5] in ('shard', 'cell') else .5); T.save(f'gui/shop/{n}', BLUR)
    # 화면 그림: 지폐 다발, 소모품 셋, 보급 상자
    v = V(); v.poly((12, 36), (116, 36), (116, 92), (12, 92)); v.circ(64, 64, 20, c=0); v.circ(64, 64, 13); v.line((26, 48), (26, 80), w=5, c=0); v.line((102, 48), (102, 80), w=5, c=0); v.save('won')
    v = V(); v.poly((14, 44), (114, 44), (114, 108), (14, 108)); v.line((46, 42), (46, 26), (82, 26), (82, 42), w=9); v.poly((57, 54), (71, 54), (71, 98), (57, 98), c=0); v.poly((42, 69), (86, 69), (86, 83), (42, 83), c=0); v.save('good_kit')
    v = V(); v.poly((44, 30), (88, 30), (84, 70), (74, 112), (28, 104), (40, 66)); v.line((52, 14), (80, 14), w=10)
    for y in (48, 64, 80): v.line((50 - (y - 48) * .2, y), (76 - (y - 48) * .2, y + 2), w=4, c=0)
    v.save('good_clip')
    v = V(); v.poly((40, 26), (88, 26), (88, 112), (40, 112)); v.poly((52, 12), (76, 12), (76, 24), (52, 24)); v.poly((70, 40), (52, 72), (64, 72), (58, 98), (78, 64), (65, 64), c=0); v.save('good_cell')
    v = V(); v.line((64, 12), (112, 38), (112, 90), (64, 116), (16, 90), (16, 38), (64, 12), w=7); v.line((16, 38), (64, 64), (112, 38), w=7); v.line((64, 64), (64, 116), w=7); v.save('depot')


if __name__ == '__main__':
    import sys; make()
    S = Image.new('RGB', (1728, 960), (40, 52, 64))
    for i, n in enumerate(VIEW): im = Image.open(f'{ASSETS}/textures/gui/shop/{n}.png'); S.paste(im, (i % 3 * 576, i // 3 * 320), im)
    S.save(sys.argv[1])
