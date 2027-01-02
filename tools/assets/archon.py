"""하늘 교차로의 '군주'. 어두운 청동 갑주가 떠 있고, 가슴에는 작은 태양, 등에는 결정 깃을 단 기계 날개가 있다."""
from mesh import *
import ruinmobs, math
from mobs import CY, Pen, cluster, crack
from ruinmobs import OR, disc, chain
from bosses import ring

METAL = {'plate': '#4a423b', 'plate_d': '#2f2a27', 'joint': '#1d1b1c', 'bronze': '#a8742f'}


def painter(mat, w, h, r, phase, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'sun':      # 달아오른 태양: 가운데로 갈수록 희다
        for y in range(h):
            for x in range(w):
                k = max(abs(x + .5 - w / 2) / (w / 2), abs(y + .5 - h / 2) / (h / 2)); c = rgb('#fff6d0' if k < .4 else '#ffce62' if k < .72 else '#ff8a22'); d.point((x, y), fill=c); e.point((x, y), fill=c)
        return b, g
    if mat == 'vein':      # 갑주 틈으로 새는 빛
        d.rectangle((0, 0, w, h), fill=rgb('#c65512')); e.rectangle((0, 0, w, h), fill=rgb('#e0661a'))
        for z in (d, e): z.rectangle((1, 1, max(1, w - 2), max(1, h - 2)), fill=rgb('#ffb347'))
        return b, g
    if mat == 'gem':
        for z in (d, e): z.rectangle((0, 0, w, h), fill=rgb('#2fb7c8')); z.rectangle((1, 1, max(1, w - 2), max(1, h - 2)), fill=rgb('#8ff4f4')); z.rectangle((1, 1, max(1, w // 2 - 1), max(1, h // 3)), fill=rgb('#e6ffff'))
        return b, g
    if mat == 'feather':      # 결정 깃: 뿌리에서 끝으로 밝아지는 층, 마디마다 어긋난 결
        n = max(2, h // 5)
        for y in range(h):
            t = 1 - y / h; row = y // 5
            for x in range(w):
                v = (x * 2 + row * 3) % 7; c = '#3ba9b6' if t < .25 else '#4fd0d6' if t < .6 else '#7be9e6'
                k = .78 if v < 2 else 1.1 if v == 4 else 1; k *= .72 if y % 5 == 4 else 1
                q = tuple(min(255, int(z * k)) for z in rgb(c)[:3]) + (255,); d.point((x, y), fill=q); e.point((x, y), fill=tuple(int(z * (.2 + .25 * t)) for z in q[:3]) + (255,))
        for z in (d, e): z.rectangle((0, 0, 0, h), fill=rgb('#c8fffb'))
        return b, g
    if mat == 'rock':
        c = '#4b4540'; d.rectangle((0, 0, w, h), fill=rgb(c)); cluster(d, w, h, rgb(lum(c, -.16)), r, max(1, w * h // 90)); d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .18)))
        if w * h > 120: q = crack(w, h, r); d.line(q, fill=rgb('#ff8a22')); e.line(q, fill=rgb('#ff8a22'))
        return b, g
    if mat == 'track':      # 고리의 마디
        d.rectangle((0, 0, w, h), fill=rgb('#3a332e')); d.rectangle((0, 0, 0, h), fill=rgb('#7c5a2c')); d.rectangle((0, 0, w, 0), fill=rgb('#8b6633')); d.rectangle((2, h // 2, w - 2, h // 2), fill=rgb('#241f1d')); return b, g
    keep = dict(ruinmobs.M); ruinmobs.M.update(METAL)
    try: return ruinmobs.machine(mat, w, h, r, phase, **o)
    finally: ruinmobs.M.update(keep)


def hoop(m, bone, c, R, h, t, tilt, n=22, gems=0):
    """마디로 이어진 고리. tilt 는 (x, z) 로 기울인 각도."""
    T = rot(x=tilt[0], z=tilt[1]); c = np.array(c, float)
    for i in range(n):
        a0, a1 = (i + .06) / n * math.tau, (i + .94) / n * math.tau
        q = lambda a, r, y: c + T @ np.array((math.sin(a) * r, y, math.cos(a) * r))
        V = [q(a1, R - t, -h), q(a0, R - t, -h), q(a0, R, -h), q(a1, R, -h), q(a1, R - t, h), q(a0, R - t, h), q(a0, R, h), q(a1, R, h)]
        m.hexa(bone, V, 'track')
        if i % 2 == 0: m.hexa(bone, [q(a, r, y) for y in (-h * 1.25, h * 1.25) for a, r in ((a1 - .05, R - t * 1.3), (a0 + .05, R - t * 1.3), (a0 + .05, R + t * .2), (a1 - .05, R + t * .2))], 'bronze')
        if gems and i % gems == 1:
            a = (a0 + a1) / 2; m.hexa(bone, [q(a + s * .05, r, y) for y in (-h * .5, h * .5) for s, r in ((1, R), (-1, R), (-1, R + .8), (1, R + .8))], 'gem')


def hexnut(m, bone, c, r, d, s=1):
    """육각 너트와 가운데 박힌 결정. z 를 앞뒤로 둔다."""
    disc(m, bone, c, r, d, 'bronze', 'z'); m.box(bone, (c[0], c[1], c[2] - d / 2 - .5), (r * .9, r * .9, 1.4), 'gem', r=(0, 0, 45))


def wing(m, n, s):
    w = m.bone(f'wing_{n}', (s * 20, 104, 12), 'torso'); t = m.bone(f'tip_{n}', (s * 40, 134, 16), w)
    P = lambda x, y, z=16: np.array((s * x, y, z), float)
    # 팔: 등에서 올라가 마디를 꺾고 바깥으로 뻗는다
    m.limb(w, P(18, 102, 12), P(34, 110, 15), (9, 8), (9, 8), 'plate'); m.limb(w, P(33, 108, 15), P(41, 132), (10, 8), (9, 8), 'plate'); m.limb(w, P(36, 110, 11), P(43.4, 131, 12), (4, 3), (4, 3), 'bronze'); m.limb(w, P(30, 106, 12), P(20, 101, 9), (4, 3), (5, 3), 'bronze')
    hexnut(m, w, tuple(P(40, 133, 15)), 7.5, 10)
    m.limb(t, P(42, 137), P(62, 150), (9, 7), (6, 6), 'plate'); m.limb(t, P(60, 149), P(84, 160), (6, 6), (2.4, 3), 'plate_d'); m.limb(t, P(42, 142, 13), P(60, 153, 13), (3.4, 3), (3, 3), 'bronze'); m.limb(t, P(60, 153, 13.4), P(82, 161.6, 14), (3, 3), (1.6, 2), 'bronze')
    # 깃: 위쪽은 날개 끝 본, 아래쪽은 뿌리 본에 붙는다
    F = [(t, (58, 150), (126, 176), 11), (t, (54, 146), (128, 160), 11), (t, (50, 142), (118, 143), 11), (t, (46, 138), (108, 127), 10), (w, (43, 130), (94, 112), 10), (w, (41, 124), (80, 99), 9), (w, (38, 118), (66, 90), 8), (w, (34, 112), (53, 86), 7)]
    for i, (bone, a, c, wd) in enumerate(F):
        a, c = P(*a, 17 + i * .5), P(*c, 20 + i * .7); L = np.linalg.norm(c - a); d = (c - a) / L; up = norm(np.cross(d, (0, 0, 1))) * (1 if s > 0 else -1)
        m.limb(bone, a - d * 3, a + d * L * .3, (4.4, 3.4), (2, 2), 'bronze' if i % 2 else 'plate')
        # 단마다 좁아지는 결정 판 셋
        for k, (p, q, e0, e1) in enumerate(((.12, .44, .7, 1), (.42, .68, .86, .84), (.66, .86, .66, .6), (.84, 1, .42, .1))):
            lo, hi = a + d * L * p, a + d * L * q; o = up * 0; th = np.array((0, 0, 1.2 - k * .22))
            V = [lo + up * wd * (.5 - e0) + th, lo + up * wd * .5 + th, hi + up * wd * .5 + th, hi + up * wd * (.5 - e1) + th]; size = (max(4, int(wd)), max(8, int(L * (q - p) / 1.6)))
            f = lambda pts: m.quad(bone, pts, 'feather', size=size)
            f((V[3], V[0], V[1], V[2])); B = [v - 2 * th for v in V]; f((B[2], B[1], B[0], B[3]))


def archon():
    m = Mesh('archon', 97); P, D = 'plate', 'plate_d'
    m.bone('hips', (0, 62, 0)); m.bone('torso', (0, 74, 0), 'hips'); m.bone('head', (0, 116, -2), 'torso'); m.bone('core', (0, 95, -10), 'torso'); m.bone('belt', (0, 68, 0), 'hips'); m.bone('tail', (0, 54, 0), 'hips')
    # 아래: 부서진 돌기둥이 거꾸로 매달린다
    for x, z, y, w in ((0, 0, 14, 13), (-9, 3, 28, 8), (9, 2, 26, 8), (-5, -6, 30, 7), (6, -5, 33, 7), (0, 8, 24, 8), (-15, 0, 42, 5), (15, 1, 40, 5)): m.limb('tail', (x * .8, y, z * .8), (x, 58, z), (w * .22, w * .22), (w, w), 'rock', roll=20)
    m.box('hips', (0, 62, 0), (28, 9, 20), D, top=(1.1, 1)); m.box('hips', (0, 61, -9.6), (10, 11, 3), 'bronze', top=(1.3, 1)); m.box('hips', (0, 62, -11.4), (4, 4, 1.4), 'gem', r=(0, 0, 45))
    for i in range(3): m.box('torso', (0, 69 + i * 5, 0), (17 + i * 2.4, 4.2, 14), 'joint'); m.box('torso', (0, 69 + i * 5, -7.2), (9 + i * 3, 1.6, 1.6), 'vein')
    for s in (-1, 1):
        for i in range(3): m.limb('torso', (s * 5, 67 + i * 5, -8.6), (s * (11 + i * 2), 70 + i * 5, -5), (3.6, 2.6), (4, 3), P)
    # 가슴: 태양을 둘러싼 갑판
    m.box('torso', (0, 98, 2), (40, 28, 22), D, top=(1.16, .94)); m.box('torso', (0, 112, 2), (32, 6, 18), P, top=(.8, .8))
    for s in (-1, 1):
        m.box('torso', (s * 15, 106, -9), (17, 12, 7), P, r=(-10, s * 10, -s * 14), top=(1.05, .8)); m.box('torso', (s * 17, 92, -9), (10, 15, 6), P, r=(4, s * 12, s * 16), top=(1.15, 1)); m.limb('torso', (s * 5, 80, -11), (s * 15, 86, -11), (4, 3), (4.4, 3), P)
        m.limb('torso', (s * 2, 113, -13), (s * 22, 116, -10), (3, 3), (3, 3), 'bronze'); m.limb('torso', (s * 11, 103, -13.4), (s * 24, 112, -11), (2.4, 2.4), (2.4, 2.4), 'bronze'); m.limb('torso', (s * 10, 88, -13), (s * 21, 97, -11), (2.2, 2.2), (2.2, 2.2), 'bronze'); m.limb('torso', (s * 6, 104, -13), (s * 2, 113, -13), (2.2, 2.2), (2.4, 2.4), 'bronze')
        for a, b in (((8, 101), (17, 110)), ((9, 93), (20, 92)), ((6, 87), (13, 79))): m.limb('torso', (s * a[0], a[1], -12.4), (s * b[0], b[1], -11.4), (1.6, 1), (.7, .8), 'vein')
    m.limb('torso', (0, 83, -12), (0, 72, -9), (1.8, 1), (.8, .8), 'vein')
    for i in range(3): r = (13, 11, 8.6)[i]; disc(m, 'core', (0, 95, -10 - i * 1.8), r, 2.4, ('bronze', 'plate_d', 'sun')[i], 'z')
    m.box('core', (0, 95, -15), (9.4, 9.4, 2), 'sun', r=(0, 0, 45)); m.box('core', (0, 95, -15.6), (8, 8, 2), 'sun')
    for i in range(8): a = math.tau * i / 8; m.limb('core', (math.cos(a) * 9.6, 95 + math.sin(a) * 9.6, -14), (math.cos(a) * 15, 95 + math.sin(a) * 15, -12.6), (2.6, 2), (1.2, 1.2), 'bronze')
    # 투구
    H = lambda y: y + 2
    m.limb('head', (0, 112, 0), (0, 121, -4), (11, 10), (12, 11), 'joint'); m.box('head', (0, 129, -4), (17, 17, 17), P, top=(.84, .86)); m.box('head', (0, 139, -3), (13, 4, 13), D, top=(.7, .7))
    for s in (-1, 1):
        m.box('head', (s * 5.4, 123.6, -12.4), (6.4, 12, 5), P, r=(-8, -s * 20, 0), top=(1.1, 1)); m.box('head', (s * 4.6, 130.4, -12.8), (5, 2, 1.6), 'gem', r=(0, -s * 16, -s * 12)); m.limb('head', (s * 1.4, 118, -15), (s * 1.9, 129, -14.4), (1.6, 2), (1.8, 2), 'bronze')
        m.box('head', (s * 9, 126, -3), (3, 12, 13), 'bronze', r=(0, 0, -s * 5), top=(1, .7)); m.limb('head', (s * 8, 133, -10), (s * 14, 143, -6), (4.4, 2.4), (1.2, 1.4), 'bronze'); m.limb('head', (s * 4.4, 135, -12.4), (s * 7.4, 142.6, -10), (4, 2), (1, 1.2), 'bronze')
        # 뿔: 바깥으로 벌어졌다가 선다
        m.limb('head', (s * 9, 136, -1), (s * 16, 140, 0), (4, 4), (4.4, 4.4), 'gem'); m.limb('head', (s * 15.4, 139, 0), (s * 17, 150, -1), (4.4, 4.4), (3, 3), 'gem'); m.limb('head', (s * 17, 149, -1), (s * 14.4, 158, -2), (3, 3), (.8, .8), 'gem')
    m.limb('head', (0, 133, -13.6), (0, 147, -11), (7, 2.4), (1.2, 1.4), 'bronze'); m.box('head', (0, 137.4, -14.6), (4.6, 4.6, 1.8), 'gem', r=(0, 0, 45)); m.box('head', (0, 132.8, -13.2), (17, 2.6, 2.6), 'bronze')
    # 허리 고리
    hoop(m, 'belt', (0, 74, 0), 37, 3.6, 3.4, (-9, 0), 26, 4)
    for n, s in (('r', 1), ('l', -1)):
        h = m.bone(f'hoop_{n}', (s * 29, 112, 0), 'torso'); hoop(m, h, (s * 31, 121, 4), 19, 3.2, 2.8, (78, s * 24), 20)
        wing(m, n, s)
        a, b, c = m.bone(f'au_{n}', (s * 26, 107, 0), 'torso'), m.bone(f'al_{n}', (s * 44, 84, -2), f'au_{n}'), m.bone(f'hand_{n}', (s * 60, 60, -12), f'al_{n}')
        # 어깨 덮개 셋과 결정 단추
        m.box(a, (s * 30, 106, 0), (16, 16, 18), 'joint'); m.box(a, (s * 33, 113, 0), (22, 11, 24), P, r=(0, 0, -s * 18), top=(.74, .8)); m.box(a, (s * 40, 106, 0), (15, 9, 25), P, r=(0, 0, -s * 30), top=(.86, .9)); m.limb(a, (s * 24, 108, -13), (s * 48, 101, -12), (3.4, 3), (2.4, 2.4), 'bronze'); m.limb(a, (s * 46, 101, -12), (s * 53, 108, -8), (3, 3), (1, 1), 'bronze'); hexnut(m, a, (s * 31, 104, -13), 6.4, 4)
        m.limb(a, (s * 44, 84, -2), (s * 35, 102, 0), (10, 11), (12, 13), 'joint'); m.limb(a, (s * 43, 88, -2), (s * 37, 99, 0), (14, 15), (16, 16), P)
        disc(m, b, (s * 44, 84, -2), 7.4, 16, 'bronze'); p, q = np.array((s * 58, 64, -11)), np.array((s * 46, 82, -3)); m.limb(b, p, q, (12, 11), (10, 10), 'joint'); m.limb(b, p + (q - p) * .05, p + (q - p) * .8, (17, 16), (13, 13), P); m.limb(b, p - (q - p) * .03, p + (q - p) * .16, (19, 18), (18.4, 17.4), 'bronze'); m.limb(b, p + (q - p) * .62, p + (q - p) * .74, (16, 15.4), (15.4, 15), 'bronze'); m.limb(b, p + (s * 5, 3, 0), q + (s * 7, 6, 3), (5, 6), (1.4, 2), 'bronze')
        for k, L in ((.3, 13), (.6, 10)): m.crystal(b, p + (q - p) * k + (s * 7, 3, 4), (s * .5, 1, .3), L, 2.4, n=5)
        # 손: 벌린 갑주 손가락
        m.box(c, (s * 62.4, 56.6, -14), (19, 14, 14), P, r=(18, 0, s * 30), top=(1, 1.1)); m.box(c, (s * 62, 57, -21), (15, 10, 2.6), 'bronze', r=(18, 0, s * 30))
        for i in range(4):
            o = (i - 1.5); k0 = np.array((s * (63 + o * 5.6), 50 + o * 2.6, -17)); k1 = k0 + (s * (o * 2.4 + .6), -10, -6); k2 = k1 + (s * o * 1, -9, 4.6); m.limb(c, k1, k0, (5, 5), (5.6, 6), P); m.limb(c, k2, k1, (3, 3.2), (4.8, 5), D); m.limb(c, k2 - (0, 3, -1), k2, (1, 1.2), (3, 3.2), 'bronze')
        k0 = np.array((s * 53, 55, -18)); k1 = k0 + (-s * 7, -5, -6); m.limb(c, k1, k0, (5, 5), (6, 6), P); m.limb(c, k1 + (s * .6, -8.4, .6), k1, (2, 2.4), (4.8, 4.8), D)
    return m


def feather():
    m = Mesh('feather', 98); m.bone('root', (0, 0, 0))
    for y0, y1, a, b, t in ((0, 13, .8, 7, 2.2), (11, 28, 7, 8.6, 2.8), (26, 40, 8, 5, 2.4)): m.limb('root', (0, y0, 0), (0, y1, 0), (a, t * .5), (b, t), 'feather')
    m.limb('root', (0, 37, 0), (0, 52, 0), (4, 3.4), (1.6, 1.8), 'bronze'); return m


def make(preview=None):
    f = feather(); f.paint(painter, W=128); f.export()
    m = archon(); m.paint(painter, W=512); m.export(); print('archon', len(m.faces), m.WH)
    if preview:
        for n, y, p in (('a', 0, 4), ('b', 40, 12), ('c', 180, 6)): m.preview(f'{preview}/a_{n}.png', yaw=y, pitch=p, size=(900, 640))


if __name__ == '__main__':
    import sys; make(sys.argv[1])
