"""폐역의 몬스터 셋과 보스 '막차'. 시안의 사람 그림자(1.8블록)를 자로 삼았다."""
from mesh import *
import mobs
from mobs import CY, FIRE, Pen, cluster, crack

M = {'plate': '#6e7277', 'plate_d': '#4c5055', 'joint': '#2b2d32', 'bronze': '#94693b', 'track': '#3b352f', 'rail': '#80858a', 'wood': '#5d4632', 'white': '#c4c6c3', 'shell': '#4a4747', 'stone': '#8b8880'}
OR = ['#7d2f12', '#d9601f', '#ff9a3a', '#ffd896']


def machine(mat, w, h, r, phase, slits=0, rivets=True, rust=1, hot=0, **o):
    if mat not in M and mat not in ('circuit', 'slit', 'front', 'side', 'seam', 'grille', 'fan', 'furnace', 'spine'): return mobs.painter(mat, w, h, r, phase, **o)
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h), (0, 0, 0, 0)); d, e = Pen(b), Pen(g)
    if mat == 'slit':
        d.rectangle((0, 0, w, h), fill=rgb(OR[2])); d.rectangle((0, h // 2, w, h), fill=rgb(OR[1])); return b, b.copy()
    if mat == 'seam':
        d.rectangle((0, 0, w, h), fill=rgb(CY[2])); d.rectangle((0, 0, max(0, w // 3), h), fill=rgb(CY[4])); return b, b.copy()
    if mat == 'circuit':      # 어두운 판 위의 회로. 직각으로만 꺾인다
        d.rectangle((0, 0, w, h), fill=rgb('#17343e')); d.rectangle((0, 0, w, 0), fill=rgb(CY[2])); d.rectangle((0, h - 1, w, h), fill=rgb(CY[1])); e.rectangle((0, 0, w, 0), fill=rgb(CY[2])); e.rectangle((0, h - 1, w, h), fill=rgb(CY[1]))
        for k in range(max(1, w // 6)):
            x = 2 + k * 6; y = r.randint(2, max(2, h - 4)); p = [(x, y), (x + 3, y), (x + 3, max(2, min(h - 3, y + r.choice((-4, 4))))), (x + 6, max(2, min(h - 3, y + r.choice((-4, 4)))))]
            for z in (d, e): z.line(p, fill=rgb(CY[2])); z.rectangle((x, y, x + 1, y + 1), fill=rgb(CY[4]))
        return b, g
    if mat == 'furnace':
        for k, c in enumerate(OR): m = k * min(w, h) // 7; d.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(c))
        return b, b.copy()
    if mat == 'spine':
        d.rectangle((0, 0, w, h), fill=rgb(M['plate_d'])); m = max(1, w // 6); d.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(OR[1])); d.rectangle((m + 1, m + 1, w - 2 - m, h - 2 - m), fill=rgb(OR[2])); d.rectangle((m + 2, m + 2, w // 2, h // 2), fill=rgb(OR[3])); g = b.crop((m, m, w - m, h - m)); G = Image.new('RGBA', (w, h), (0, 0, 0, 0)); G.paste(g, (m, m)); return b, G
    if mat == 'grille':
        d.rectangle((0, 0, w, h), fill=rgb(M['plate_d'])); d.rectangle((2, 2, w - 3, h - 3), fill=rgb('#141519'))
        for y in range(3, h - 2, 3): d.rectangle((2, y, w - 3, y), fill=rgb('#5c6065')); 
        return b, g
    if mat == 'fan':      # 환풍기 날개
        cx, cy, R = (w - 1) / 2, (h - 1) / 2, min(w, h) / 2; d.rectangle((0, 0, w, h), fill=rgb('#17181c'))
        for k in range(10):
            a = 2 * np.pi * k / 10; q = lambda t, s: (cx + np.cos(a + t) * s, cy + np.sin(a + t) * s); d.polygon([q(0, R * .2), q(-.12, R * .92), q(.26, R * .92)], fill=rgb('#6d7176')); d.line([q(-.12, R * .92), q(0, R * .2)], fill=rgb('#9a9ea2'))
        c = R * .24; d.ellipse((cx - c, cy - c, cx + c, cy + c), fill=rgb('#8b8f93')); d.ellipse((cx - c / 2, cy - c, cx + c / 3, cy), fill=rgb('#b9bdc0')); return b, g
    if mat == 'front':      # 전동차 앞얼굴
        c = M['white']; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, h * 5 // 6, w, h), fill=rgb(lum(c, -.16))); d.rectangle((3, 3, w - 4, h * 11 // 20), fill=rgb('#23272c')); d.rectangle((w // 5, 4, w * 4 // 5, 8), fill=rgb('#4a4f54')); d.rectangle((5, 10, w - 6, h * 11 // 20 - 2), fill=rgb('#31434d')); d.polygon([(w // 2, 10), (w - 9, 10), (w * 3 // 5, h * 11 // 20 - 2), (w * 2 // 5, h * 11 // 20 - 2)], fill=rgb('#3f5660')); d.rectangle((w // 2 - 1, 10, w // 2, h * 11 // 20 - 2), fill=rgb('#1b1e22'))
        x, y = w * 7 // 10, h * 3 // 10; d.polygon([(x - 5, y - 6), (x + 1, y - 3), (x + 6, y - 5), (x + 4, y + 2), (x + 7, y + 7), (x, y + 5), (x - 6, y + 7), (x - 3, y)], fill=rgb('#050608')); d.line([(x - 6, y + 7), (x - 11, y + 9), (x - 14, y + 6)], fill=rgb('#7b98a1')); d.line([(x, y + 5), (x - 1, h * 11 // 20 - 2)], fill=rgb('#7b98a1'))
        y = h * 13 // 20; d.rectangle((0, y, w, y + h // 6), fill=rgb('#3a63a4')); d.rectangle((0, y, w, y), fill=rgb('#5d86c4')); d.rectangle((0, y + h // 6 + 2, w, y + h // 6 + 2), fill=rgb('#3a63a4'))
        for x in (3, w - 13):
            d.rectangle((x, y + 1, x + 9, y + h // 6 - 1), fill=rgb('#1c1f24'))
            for z in (d, e): z.rectangle((x + 1, y + 2, x + 5, y + h // 6 - 2), fill=rgb('#d8f3f6')); z.rectangle((x + 7, y + 2, x + 8, y + h // 6 - 2), fill=rgb(OR[1]))
        p = [(w * 2 // 5, h), (w * 2 // 5 + 3, h - 6), (w * 2 // 5, h - 10), (w * 2 // 5 + 4, h * 11 // 20)]; d.line(p, fill=rgb('#15161a'), width=2); d.rectangle((w - 8, 2, w - 6, h // 2), fill=rgb('#86604a')); d.rectangle((2, h - 6, 9, h), fill=rgb('#7a4f37')); return b, g
    if mat == 'side':
        c = M['white']; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, 0, w, 2), fill=rgb(lum(c, .12))); d.rectangle((0, h * 4 // 5, w, h), fill=rgb(lum(c, -.14))); d.rectangle((0, 5, w, 5), fill=rgb('#4a73b2')); y = h * 13 // 20; d.rectangle((0, y, w, y + h // 6), fill=rgb('#3a63a4')); d.rectangle((0, y, w, y), fill=rgb('#5d86c4'))
        for x, k in ((5, 9), (w // 3, 7), (w // 3 + 9, 7), (w * 3 // 4, 9)):
            door = k == 7; d.rectangle((x - 1, 9, x + k, h - 3 if door else y - 4), fill=rgb(lum(c, -.24))); d.rectangle((x, 10, x + k - 1, y - 5), fill=rgb('#26333b')); d.rectangle((x, 10, x + 1, y - 5), fill=rgb('#40565f'))
        x = w * 3 // 4 + 3; d.polygon([(x, 12), (x + 5, 14), (x + 2, y - 6), (x - 2, y - 9)], fill=rgb('#050608'))
        for x in (w // 5, w * 3 // 5): d.rectangle((x, 0, x + 2, h // 2), fill=rgb('#86604a')); d.rectangle((x, 0, x, h // 2 - 4), fill=rgb('#a5714e'))
        d.rectangle((0, h - 5, w // 4, h), fill=rgb('#7a4f37')); return b, g
    c = M[mat]; d.rectangle((0, 0, w, h), fill=rgb(c)); n = w * h
    if mat in ('plate', 'plate_d', 'shell', 'stone'):
        if h >= 6: d.rectangle((0, h * 2 // 3, w, h), fill=rgb(lum(c, -.1)))
        if n > 50: cluster(d, w, h, rgb(lum(c, .08)), r, max(1, n // 260)); cluster(d, w, h, rgb(lum(c, -.13)), r, max(1, n // 260))
        if rust and n > 40 and mat != 'stone':
            for _ in range(max(1, n // 340)):
                x, a = r.randrange(max(1, w - 3)), r.randint(3, 6); L = r.randint(2, max(3, h // 3)); d.rectangle((x, 0, x + a, L), fill=rgb('#77503a')); d.rectangle((x + 1, 0, x + a - 1, max(0, L - 2)), fill=rgb('#94653f'))
        if w > 2 and h > 2: d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .3))); d.rectangle((0, 1, 0, h), fill=rgb(lum(c, .14))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.42))); d.rectangle((w - 1, 0, w, h), fill=rgb(lum(c, -.28)))
        if rivets and w >= 10 and h >= 8 and mat != 'stone' and mat != 'shell':
            for x in (2, w - 4):
                for y in (2, h - 4): d.rectangle((x, y, x + 1, y + 1), fill=rgb(lum(c, -.34))); d.rectangle((x, y, x, y), fill=rgb(lum(c, .34)))
        for _ in range(1 if n > 260 and r.random() < .6 or mat in ('shell', 'stone') and n > 60 else 0): p = crack(w, h, r); d.line([(x + 1, y + 1) for x, y in p], fill=rgb(lum(c, .1))); d.line(p, fill=rgb(lum(c, -.6)))
        if phase == 2 and mat in ('plate', 'plate_d') and n > 200 and r.random() < .75:      # 달아올라 갈라진 자리
            p = crack(w, h, r); core = p[len(p) // 3:]; d.line(p, fill=rgb(OR[0]), width=3); d.line(p, fill=rgb(OR[1])); d.line(core, fill=rgb(OR[2])); e.line(p, fill=rgb(OR[1])); e.line(core, fill=rgb(OR[2]))
        for k in range(slits):
            x, y, a = w * (k + 1) // (slits + 1) - 1, h // 2, max(2, w // 5)
            for z in (d, e): z.rectangle((x - a // 2, y, x + a // 2, y + 1), fill=rgb(OR[2]))
            d.rectangle((x - a // 2 - 1, y + 2, x + a // 2 + 1, y + 2), fill=rgb('#1b1b1f'))
    elif mat == 'track':
        for x in range(0, w, 5): d.rectangle((x, 0, x + 1, h), fill=rgb('#1c1a18')); d.rectangle((x + 2, 0, x + 2, h), fill=rgb('#6b5a48'))
    elif w > 2 and h > 2:
        d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .28))); d.rectangle((0, 0, 0, h), fill=rgb(lum(c, .16))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.38)))
        if mat == 'bronze' and w >= 6 and h >= 6: d.rectangle((2, 2, w - 3, h - 3), fill=rgb(lum(c, -.24))); d.rectangle((w // 2 - 1, 3, w // 2, h - 4), fill=rgb(lum(c, .2)))
    return b, g


def disc(m, bone, c, r, t, mat, axis='x', n=8, cap=None, r2=None, **o):
    """원판·원통. 축은 x 또는 z, 두께 t. r2: 축의 + 쪽 끝 반지름."""
    c = np.array(c, float); r2 = r2 or r; A = [2 * np.pi * (k + .5) / n for k in range(n)]
    P = (lambda a, s, q: c + (s, np.cos(a) * q, np.sin(a) * q)) if axis == 'x' else (lambda a, s, q: c + (np.cos(a) * q, np.sin(a) * q, s)) if axis == 'z' else (lambda a, s, q: c + (np.sin(a) * q, s, np.cos(a) * q))
    for i in range(n):
        a, b = A[i], A[(i + 1) % n]; f = [P(a, -t / 2, r), P(b, -t / 2, r), P(b, t / 2, r2), P(a, t / 2, r2)]; nn = np.cross(f[1] - f[0], f[3] - f[0])
        if np.dot(nn, (f[0] + f[2]) / 2 - c) < 0: f = f[::-1]
        m.quad(bone, f, mat, **o)
    for s, q in ((-1, r), (1, r2)):      # 뚜껑은 네모 한 장에 팔각을 새기는 대신 띠로 나눈다
        v = [P(a, s * t / 2, q) for a in A]
        for i in range(1, n - 1, 2):
            f = [v[0], v[i], v[i + 1], v[(i + 2) % n]]; nn = np.cross(f[1] - f[0], f[3] - f[0]) + np.cross(f[2] - f[1], f[0] - f[1])
            u = np.zeros(3); u['xyz'.index(axis)] = s
            if np.dot(nn, u) < 0: f = f[::-1]
            m.quad(bone, f, cap or mat, **o)


def crawler():
    m = Mesh('crawler', 21); L = 14; N = 8; z0 = -30
    m.bone('body', (0, 14, z0 + 7)); prev = 'body'
    m.bone('head', (0, 14, z0), 'body'); H = 'head'
    m.box(H, (0, 14.4, -36.5), (15, 9.4, 13), 'plate', top=(.76, .8), shift=(0, 1)); m.box(H, (0, 12, -43.6), (11.6, 6, 4), 'plate_d', top=(.8, .7)); m.box(H, (0, 18.8, -36), (7, 2, 9), 'plate_d', top=(.7, .8)); m.box(H, (0, 9.4, -37), (10, 2.4, 10), 'joint')
    for s in (-1, 1):
        m.box(H, (s * 6.9, 14.6, -40), (2.4, 2.6, 3.4), 'slit', r=(0, s * 10, 0)); m.box(H, (s * 6.4, 17.2, -40.4), (3.4, 1.4, 5), 'plate_d', r=(0, 0, -s * 16))
        n = 'r' if s > 0 else 'l'; b = m.bone(f'jaw_{n}', (s * 5, 9.4, -43), H); disc(m, b, (s * 6, 9.4, -43), 2.4, 3, 'bronze', 'y'); m.limb(b, (s * 9.6, 7.4, -51), (s * 6, 9.4, -43), (2.6, 3.6), (3.6, 4), 'plate'); m.limb(b, (s * 3.2, 6.2, -58), (s * 9.8, 7.4, -50.4), (.7, 1), (2.6, 3.4), 'plate_d')
        b = m.bone(f'claw_{n}', (s * 6, 12, -36), H); m.limb(b, (s * 15, 12.4, -44), (s * 6, 12, -36), (3.6, 3.6), (4.2, 4.2), 'plate'); disc(m, b, (s * 15, 12.4, -44), 2.6, 3.4, 'bronze', 'y'); m.limb(b, (s * 12, 2, -52), (s * 15, 12.4, -44), (1, 1.4), (3.4, 3.6), 'plate_d')
    for i in range(N):
        z, w = z0 + i * L, 15.5 - max(0, i - 3) * 1.1; h = 11 - max(0, i - 3) * .6
        b = 'body' if i == 0 else m.bone(f's{i}', (0, 14, z), prev); prev = b
        m.box(b, (0, 14, z + 1), (w * .7, h * .74, 4), 'joint'); m.box(b, (0, 14.4, z + 7.6), (w, h, 10.6), 'plate', top=(.72, .94), over={'left': dict(slits=1), 'right': dict(slits=1)})
        m.box(b, (0, 9.4, z + 7.6), (w * .7, 2.6, 9), 'joint'); t = 14.4 + h / 2; m.box(b, (0, t + .5, z + 7.4), (6.4, 1.6, 6.4), 'plate_d'); m.box(b, (0, t + 3.6, z + 7.4), (3.6, 5.2, 3.6), 'crystal', top=(.62, .62), facet=.8, part=1)
        for s in (-1, 1):
            n = 'r' if s > 0 else 'l'; k = 1 - max(0, i - 4) * .08; x = w * .46
            u = m.bone(f'u{i}_{n}', (s * x, 12, z + 7), b); disc(m, u, (s * (x + .6), 12, z + 7), 2.6 * k, 2.6, 'bronze'); a, q, e = (s * (x + .4), 12, z + 7), (s * (x + 9 * k), 17 * k + 1.4, z + 7.6), (s * (x + 14 * k), .2, z + 8.6)
            m.limb(u, q, a, (3.2 * k, 3.6 * k), (3.8 * k, 4 * k), 'plate_d'); v = m.bone(f'v{i}_{n}', q, u); disc(m, v, q, 2.5 * k, 4.4 * k, 'bronze', 'z'); m.limb(v, e, q, (1, 1.4), (4 * k, 4.2 * k), 'plate')
    for s in (-1, 1):
        n = 'r' if s > 0 else 'l'; z = z0 + N * L; b = m.bone(f'tail_{n}', (s * 3, 14, z), prev); p = [np.array(q, float) for q in ((s * 3, 14, z - 2), (s * 6, 16, z + 10), (s * 11, 17, z + 20), (s * 10, 16, z + 31))]
        for i, w in enumerate((3, 2.4, 1.7)): m.limb(b, p[i + 1], p[i], (w * .7, w * .7), (w, w), 'plate_d' if i else 'joint'); m.box(b, tuple(p[i + 1]), (w, w, w), 'bronze') if i < 2 else None
    return m


def dynamo():
    m = Mesh('dynamo', 23); c = 38; m.bone('root', (0, c, 0)); m.bone('core', (0, c, 0), 'root')
    def ring(y, r, off=0, n=6): return [np.array((np.sin(2 * np.pi * k / n + off) * r, c + y, np.cos(2 * np.pi * k / n + off) * r)) for k in range(n)]
    # 안쪽의 빛나는 심과 바깥 껍질 조각
    for a, b_ in (((-27, 4.4), (-1.4, 11.4)), ((-1.4, 12.4), (1.6, 12.4)), ((1.6, 11.4), (27, 4.4))):
        A, B = ring(a[0], a[1]), ring(b_[0], b_[1])
        for k in range(6): j = (k + 1) % 6; m.quad('core', (B[k], A[k], A[j], B[j]), 'seam')
    for y, k in ((1, 'up'), (-1, 'dn')):
        for i in range(6):
            t = 2 * np.pi * (i + .5) / 6; u, v = np.array((np.sin(t), 0, np.cos(t))), np.array((np.cos(t), 0, -np.sin(t))); b = m.bone(f'{k}{i}', (u[0] * 9, c + y * 12, u[2] * 9), 'core'); P = lambda r, w, h: u * r + v * w + (0, c + y * h, 0)
            q = [(P(10.4, s * 2.6, 27), P(14.6, s * 6.6, 3)) for s in (-1, 1)]; i0 = [(P(5, s * 1.4, 26), P(11, s * 5.4, 3)) for s in (-1, 1)]
            f = [q[0][0] * (.7, 1, .7) + (0, c * 0, 0), q[0][1], q[1][1], q[1][0] * (.7, 1, .7)]
            def put(f, mat):
                n = np.cross(f[1] - f[0], f[3] - f[0]); o = sum(f) / 4 - (u * 8 + (0, c + y * 14, 0)); m.quad(b, f if np.dot(n, o) > 0 else [f[1], f[0], f[3], f[2]], mat)
            put(f, 'shell'); g = [i0[0][0], i0[0][1], i0[1][1], i0[1][0]]
            for s in (0, 1): put([f[0] if s == 0 else f[3], f[1] if s == 0 else f[2], g[1] if s == 0 else g[2], g[0] if s == 0 else g[3]], 'plate_d')
            put([f[1], g[1], g[2], f[2]], 'plate_d'); put([f[0], f[3], g[3], g[0]], 'plate_d')
            mid = u * 12.8 + (0, c + y * 13, 0); m.box(b, tuple(mid), (1.2, 4, 1.2), 'slit', r=(0, np.degrees(t), 0)) if i % 2 == 0 else None
        m.crystal('core', (0, c + y * 24, 0), (0, y, 0), 12, 3.6, n=6, waist=.4)
    # 회로 고리와 바깥 고리의 조각
    for nm, R, H, T, spans, mat in (('ring', 25, 9, 1.6, ((8, 62), (98, 150), (188, 238), (280, 334)), 'circuit'), ('hoop', 34, 11, 2.6, ((30, 62), (120, 158), (205, 240), (300, 338)), 'plate_d')):
        m.bone(nm, (0, c, 0), 'root')
        for a, z in spans:
            n = 3; A = [np.radians(a + (z - a) * k / n) for k in range(n + 1)]
            for k in range(n):
                p = lambda a, r, y: np.array((np.sin(a) * r, c + y, np.cos(a) * r)); s = -1 if k == 0 else 0; h0, h1 = (H / 2 - (2 if k == 0 else 0)), (H / 2 - (3 if k == n - 1 else 0)); a0, a1 = A[k], A[k + 1]
                m.quad(nm, (p(a0, R + T, h0), p(a0, R + T, -h0), p(a1, R + T, -h1), p(a1, R + T, h1)), mat); m.quad(nm, (p(a1, R, h1), p(a1, R, -h1), p(a0, R, -h0), p(a0, R, h0)), 'circuit')
                m.quad(nm, (p(a0, R, h0), p(a0, R + T, h0), p(a1, R + T, h1), p(a1, R, h1)), 'plate'); m.quad(nm, (p(a0, R + T, -h0), p(a0, R, -h0), p(a1, R, -h1), p(a1, R + T, -h1)), 'plate_d')
                if k == 0: m.quad(nm, (p(a0, R, h0), p(a0, R, -h0), p(a0, R + T, -h0), p(a0, R + T, h0)), 'plate_d')
                if k == n - 1: m.quad(nm, (p(a1, R + T, h1), p(a1, R + T, -h1), p(a1, R, -h1), p(a1, R, h1)), 'plate_d')
    for i, (a, y, s, r) in enumerate(((35, 24, (15, 10, 2), (18, 10)), (130, 26, (9, 12, 2), (-14, 24)), (215, -25, (13, 8, 2), (-20, -16)), (320, -24, (14, 9, 2), (16, -20)))):
        t = np.radians(a); p = (np.sin(t) * 25, c + y, np.cos(t) * 25); b = m.bone(f'panel{i}', p, 'root'); m.box(b, p, s, 'plate_d', r=(r[0], a, r[1]), over={'back': dict(mat='circuit'), 'front': dict(mat='shell')})
    for i in range(6): t = 1.05 * i + .4; p = (np.sin(t) * (30 + i % 3 * 3), c + (-1) ** i * (14 + i * 2), np.cos(t) * (30 + i % 3 * 3)); b = m.bone(f'bit{i}', p, 'root'); m.box(b, p, (3, 2.2, 3.4), 'shell', r=(20 * i, 33 * i, 10), top=(.7, .8))
    return m


def dozer():
    m = Mesh('dozer', 25); m.bone('body', (0, 16, 4)); B = 'body'
    m.box(B, (0, 17, 6), (34, 16, 62), 'joint'); m.box(B, (0, 27, 6), (38, 7, 60), 'plate_d', top=(.94, .92))
    # 둥근 등딱지: 앞에서 뒤로 네 줄, 좌우로 세 장
    for i, (z, L, h, a) in enumerate(((-21, 14, 33, 18), (-6, 17, 38, 6), (11, 17, 38.6, -4), (27, 15, 34, -16))):
        m.box(B, (0, h, z), (21, 8, L - .8), 'plate', r=(-a, 0, 0), top=(.9, .92))
        for s in (-1, 1): m.box(B, (s * 15.4, h - 4.4, z), (14, 8.6, L - .8), 'plate', r=(-a, 0, -s * 34), top=(.88, .92), over={'top': dict(slits=1)} if i in (0, 2) else {})
    m.box(B, (0, 27, -30), (24, 11, 9), 'plate', r=(14, 0, 0), top=(.82, .8)); m.box(B, (0, 26, -35), (14, 3.6, 2), 'joint', r=(14, 0, 0))
    for s in (-1, 1): m.box(B, (s * 5, 26.2, -36), (4.4, 2, 1.4), 'slit', r=(14, 0, 0)); m.box(B, (s * 7, 43, 10), (1.6, 1.4, 6), 'slit')
    for s in (-1, 1):
        n = 'r' if s > 0 else 'l'; x = s * 24
        # 궤도: 위아래 판과 앞뒤로 도는 조각, 바퀴 넷
        m.box(B, (x, 18.6, 4), (11, 2, 46), 'track'); m.box(B, (x, 1.1, 6), (11, 2.2, 40), 'track')
        for a, b_ in (((-19, 18.6), (-27, 13)), ((-27, 13), (-25, 6)), ((-25, 6), (-14, 1.1)), ((27, 18.6), (35, 13)), ((35, 13), (34, 6)), ((34, 6), (25, 1.1))): m.limb(B, (x, a[1], a[0]), (x, b_[1], b_[0]), (11, 2.2), (11, 2.2), 'track')
        for i, (z, r) in enumerate(((-17, 7), (-3, 5.4), (10, 5.4), (25, 7))): w = m.bone(f'w{i}_{n}', (x, 9 if r > 6 else 7.6, z), B); disc(m, w, (x, 9 if r > 6 else 7.6, z), r, 9.4, 'plate_d', 'x', 8); disc(m, w, (x, 9 if r > 6 else 7.6, z), r * .45, 10.6, 'bronze', 'x', 6)
        m.box(B, (s * 26, 25, 9), (13, 15, 27), 'plate', r=(0, 0, -s * 4), top=(.86, .92), over={'left': dict(slits=2), 'right': dict(slits=2)}); m.box(B, (s * 25, 24, -15), (12, 12, 15), 'plate', r=(-14, 0, -s * 4), top=(.86, .86)); m.box(B, (s * 25, 22, 31), (11, 9, 12), 'plate_d', r=(16, 0, 0), top=(.86, .8)); m.box(B, (s * 30.6, 32.4, 9), (3.6, 1.4, 20), 'bronze')
        # 뒤로 솟은 배기관. 끝의 결정이 약점이다
        b = m.bone(f'pipe_{n}', (s * 11, 33, 30), B); u = norm((s * .12, .62, .78)); p = np.array((s * 11, 32, 28.)); m.limb(b, p, p + u * 17, (8, 8), (8.6, 8.6), 'plate_d'); m.limb(b, p + u * 13, p + u * 17.6, (9.8, 9.8), (9.8, 9.8), 'bronze'); m.crystal(b, p + u * 16, u, 13, 4.2, n=6, waist=.55); m.crystal(b, p + u * 16 + (s * 2, 0, 0), u + (s * .3, 0, 0), 8, 2.4)
    # 삽날: 세로 살과 이빨
    m.bone('blade', (0, 14, -30), B); b = 'blade'
    for s in (-1, 1): m.limb(b, (s * 12, 12, -42), (s * 13, 14, -26), (5, 5), (5, 5), 'plate_d'); m.box(b, (s * 31, 13.4, -46), (3, 25, 13), 'plate', r=(8, 0, 0)); m.limb(b, (s * 19, 6, -45), (s * 22, 12, -26), (4, 4), (4, 4), 'joint')
    m.box(b, (0, 24, -46.4), (62, 5, 5), 'plate', r=(-14, 0, 0)); m.box(b, (0, 4.4, -46), (62, 6.4, 4), 'plate', r=(24, 0, 0)); m.box(b, (0, 13.6, -42.6), (62, 14, 1.6), 'joint')
    for i in range(11): x = -27 + i * 5.4; m.box(b, (x, 14, -45), (2.6, 17, 3.6), 'plate_d', r=(4, 0, 0))
    for i in range(7): x = -26 + i * 8.7; m.box(b, (x, 1.8, -51), (4.6, 2.6, 6.4), 'rail', top=(.8, .9), r=(8, 0, 0))
    return m


def chain(m, bone, a, b, sag, n):
    p = [np.array(a, float) * (1 - t) + np.array(b, float) * t - (0, sag * 4 * t * (1 - t), 0) for t in np.linspace(0, 1, n + 1)]
    for i in range(n): m.limb(bone, p[i], p[i] + (p[i + 1] - p[i]) * 1.12, (2.6, 1.1) if i % 2 else (1.1, 2.6), (2.6, 1.1) if i % 2 else (1.1, 2.6), 'crystal', facet=.6)


def last():
    m = Mesh('lasttrain', 27); P = 'plate'
    m.bone('hips', (0, 74, 0)); m.bone('torso', (0, 82, 0), 'hips'); m.bone('head', (0, 122, -12), 'torso'); m.bone('jaw', (0, 112, -22), 'head')
    m.box('hips', (0, 72, 0), (34, 13, 22), P, top=(1.14, 1.06)); m.box('hips', (0, 63, -1), (15, 13, 20), 'plate_d', top=(1.4, 1)); m.box('hips', (0, 73, -12), (9, 9, 3), 'bronze')
    for i in range(3): m.box('hips' if i == 0 else 'torso', (0, 81 + i * 6, 0), (24 + i * 3, 5, 18 + i), 'joint' if i % 2 else 'plate_d')
    m.box('torso', (0, 105, 1), (46, 26, 27), 'plate_d', top=(1.16, 1)); m.box('torso', (0, 104, 0), (40, 24, 30), 'joint')
    for s in (-1, 1):
        m.box('torso', (s * 14, 104, -13), (24, 21, 8), P, r=(-10, s * 14, s * 8), top=(1.08, .9)); m.box('torso', (s * 11, 90.6, -9.6), (17, 10, 6), P, r=(-4, s * 14, -s * 14)); m.box('torso', (s * 20, 121, 3), (17, 9, 25), P, r=(0, 0, s * 10), top=(.84, .9)); m.box('torso', (s * 18, 106, 15.4), (15, 19, 4), 'grille')
    # 등뼈: 달아오른 덩이
    for i in range(6): m.box('torso' if i else 'hips', (0, 80 + i * 7.6, 14.6 + (i > 2) * 1.6), (8.4 + (i == 5) * 5, 6 + (i == 5) * 2, 4), 'plate_d', over={'back': dict(mat='spine')})
    # 어깨의 환풍기. 앞은 날개, 뒤는 불길
    for s in (-1, 1):
        n = 'r' if s > 0 else 'l'; b = m.bone(f'fan_{n}', (s * 27, 134, 4), 'torso'); disc(m, b, (s * 27, 136, 4), 14, 28, P, 'z'); disc(m, b, (s * 27, 136, -7), 15.2, 5, 'plate_d', 'z'); disc(m, b, (s * 27, 136, 15.6), 15.2, 5, 'plate_d', 'z')
        w = m.bone(f'spin_{n}', (s * 27, 136, -10), b); m.quad(w, ((s * 27 + 9.4, 145.4, -10.2), (s * 27 + 9.4, 126.6, -10.2), (s * 27 - 9.4, 126.6, -10.2), (s * 27 - 9.4, 145.4, -10.2)), 'fan'); m.quad(b, ((s * 27 - 9, 145, 18.4), (s * 27 - 9, 127, 18.4), (s * 27 + 9, 127, 18.4), (s * 27 + 9, 145, 18.4)), 'furnace')
        m.box(b, (s * 41, 137, 2), (2, 8, 8), P, over={'left': dict(slits=2), 'right': dict(slits=2)}); m.box(b, (s * 24, 152, 8), (5, 8, 9), 'plate_d', r=(-24, 0, 0), top=(.7, .6)); m.box(b, (s * 27, 122, 4), (14, 8, 16), 'joint')
    # 머리: 전동차 앞칸
    m.box('head', (0, 134, -31), (42, 35, 60), 'white', over={'front': dict(mat='front'), 'left': dict(mat='side'), 'right': dict(mat='side'), 'bottom': dict(mat='joint'), 'top': dict(mat='plate')}, top=(.93, .985)); m.box('head', (0, 152.4, -28), (24, 3.4, 34), 'plate_d', top=(.9, .92)); m.box('head', (0, 126, 2), (24, 22, 12), 'joint'); m.box('head', (0, 115.8, -34), (38, 2.4, 50), 'plate_d')
    m.box('jaw', (0, 105, -43), (40, 6, 37), 'plate_d', top=(1.04, 1)); m.box('jaw', (0, 108.6, -42), (31, 1.6, 30), 'furnace'); m.box('jaw', (0, 105, -61), (41, 8.4, 4), P)
    for s in (-1, 1): m.box('jaw', (s * 19.6, 109, -31), (4, 13, 15), P, r=(10, 0, 0), top=(.9, .7)); disc(m, 'jaw', (s * 21, 113, -23), 6, 5, 'bronze'); m.box('head', (s * 20.7, 119.4, -30), (1.4, 9, 13), 'furnace', r=(0, 0, 0), top=(.95, .3))
    r = random.Random(8)
    for up in (0, 1):
        for i in range(8):
            x, L = -16.8 + i * 4.8, r.uniform(5, 7.4) + (4 if i in (1, 6) else 0); m.limb('head' if up else 'jaw', (x, (115 - L) if up else 109 + L * .95, -60.2), (x, 115.4 if up else 108.4, -59.8), (.8, .8), (3.8, 3.4), 'tooth')
        for i in range(4):
            for s in (-1, 1): z, L = -54 + i * 6.4, r.uniform(4, 6.4); m.limb('head' if up else 'jaw', (s * 18, (115 - L) if up else 109 + L, z), (s * 18, 115.4 if up else 108.4, z), (.8, .8), (3, 3.6), 'tooth')
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, h = m.bone(f'au_{n}', (s * 34, 114, 2), 'torso'), m.bone(f'al_{n}', (s * 48, 84, 0), f'au_{n}'), m.bone(f'hand_{n}', (s * 52, 52, -6), f'al_{n}')
        m.box(a, (s * 41, 115, 2), (25, 22, 28), P, r=(0, 0, -s * 16), top=(.8, .84)); m.box(a, (s * 44, 101, 2), (18, 11, 24), P, r=(0, 0, -s * 24)); disc(m, a, (s * 36, 105, -12), 8, 6, 'bronze', 'z'); m.limb(a, (s * 48, 84, 0), (s * 40, 106, 1), (12, 13), (13, 14), 'joint'); m.box(a, (s * 46, 92, 0), (15, 9, 17), P, r=(0, 0, -s * 20))
        disc(m, b, (s * 48, 84, 0), 8, 17, 'bronze')
        # 팔뚝: 침목에 묶인 레일
        m.limb(b, (s * 52, 56, -5), (s * 48.6, 82, -.6), (12, 12), (12, 13), 'joint')
        for k in (-1, 1):
            for q in (-1, 1): m.limb(b, (s * 52 + k * 7.4, 53, -5 + q * 7), (s * 48.6 + k * 7.4, 86, -.6 + q * 7), (2.2, 2.6), (2.2, 2.6), 'rail')
        for i in range(5): t = i / 4.6; c = np.array((s * 52, 57, -5)) * (1 - t) + np.array((s * 48.6, 83, -.6)) * t; m.box(b, tuple(c), (17.6, 3, 16), 'wood', r=(8, 0, s * 7))
        m.box(b, (s * 52, 54, -5.4), (20, 6, 19), 'bronze', r=(8, 0, s * 7))
        m.box(h, (s * 53, 43, -7), (17, 15, 13), P, top=(1, .94), r=(8, 0, 0)); m.box(h, (s * 53, 36.6, -13), (18, 4, 4), 'bronze')
        for i in range(4): x = s * 53 + (i - 1.5) * 4.6; m.limb(h, (x, 27, -15), (x, 36, -14), (3.8, 4.4), (4, 5), 'plate_d'); m.limb(h, (x, 21, -8), (x, 28, -15), (3, 3.4), (3.8, 4.4), P)
        m.limb(h, (s * 42, 27, -9), (s * 46, 38, -8), (3.6, 4), (5, 5), 'plate_d')
        c = m.bone(f'rock_{n}', (s * 52, 26, -4), h); R = random.Random(5 + s)
        for i in range(4): m.box(c, (s * 52 + R.uniform(-4, 4), 25 + R.uniform(-4, 4), -2 + R.uniform(-3, 5)), (17, 16, 16), 'stone', r=(R.uniform(-40, 40), R.uniform(-60, 60), R.uniform(-30, 30)), top=(.8, .8))
        for i in range(5): v = norm((R.uniform(-1, 1), R.uniform(-1, .2), R.uniform(-.6, 1))); q = np.array((s * 52, 25, -1.)); m.limb(c, q + v * 17, q + v * 7, (1.3, 1.3), (1.4, 1.4), 'rebar')
        # 다리
        u, l, f = m.bone(f'lu_{n}', (s * 15, 66, 0), 'hips'), m.bone(f'll_{n}', (s * 21, 38, -4), f'lu_{n}'), m.bone(f'lf_{n}', (s * 23, 10, 2), f'll_{n}')
        disc(m, u, (s * 20, 66, 0), 9, 9, 'bronze'); m.limb(u, (s * 21, 38, -4), (s * 16, 66, 0), (12, 12), (14, 15), 'joint'); m.limb(u, (s * 21, 42, -6), (s * 17, 65, -3), (17, 15), (18, 18), P); disc(m, l, (s * 21, 38, -4), 8, 20, 'bronze')
        m.limb(l, (s * 23, 10, 2), (s * 21, 38, -3), (11, 11), (11, 12), 'joint'); m.limb(l, (s * 23, 13, -1), (s * 21, 35, -7), (18, 15), (16, 13), P)
        for k in (-1, 1): m.limb(l, (s * 23 + k * 4, 12, 8), (s * 21 + k * 4, 33, 4), (2.6, 2.6), (2.6, 2.6), 'rail')
        disc(m, l, (s * 23, 11, 2), 6, 19, 'bronze'); m.box(f, (s * 23, 6, -1), (19, 9, 21), P, top=(.8, .74)); m.box(f, (s * 23, 3, 12), (12, 6, 9), 'plate_d', top=(.8, .6))
        for k in (-1, 0, 1): m.box(f, (s * 23 + k * 7, 3.2, -15), (6, 6.4, 11), 'plate_d', top=(.8, .5), shift=(0, 2))
    for s in (-1, 1): chain(m, 'torso', (s * 33, 104, -13), (s * 7, 90, -16), 15, 13); chain(m, 'torso', (s * 33, 104, 15), (s * 10, 86, 14), 14, 12); chain(m, 'hips', (s * 16, 68, -12), (s * 5, 60, -12), 12, 9)
    return m


ALL = (crawler, dynamo, dozer, last)


def make(preview=None):
    for f in ALL:
        m = f(); W = 512; m.paint(machine, W=W)
        if preview:
            for k, y in (('', 35), ('_back', 215), ('_side', 90)): m.preview(f'{preview}/{m.name}{k}.png', yaw=y, size=(620, 760) if m.name == 'lasttrain' else (620, 480))
        if m.name == 'lasttrain':
            m.paint(machine, '_2', 2, W)
            if preview: m.preview(f'{preview}/lasttrain_2.png', yaw=-20, size=(620, 760))
        m.export()
    m = Mesh('debris', 31); m.bone('root', (0, 0, 0)); R = random.Random(2)
    for i in range(5): m.box('root', (R.uniform(-5, 5), R.uniform(-5, 5), R.uniform(-5, 5)), (21, 19, 20), 'stone', r=(R.uniform(-40, 40), R.uniform(-60, 60), R.uniform(-30, 30)), top=(.8, .8))
    for i in range(7): v = norm((R.uniform(-1, 1), R.uniform(-1, 1), R.uniform(-1, 1))); m.limb('root', v * 23, v * 9, (1.8, 1.8), (1.8, 1.8), 'rebar')
    m.paint(machine, W=256); g = f'{ASSETS}/textures/mob/debris_glow.png'; os.remove(g); m.export()


if __name__ == '__main__':
    import sys; make(sys.argv[1])
