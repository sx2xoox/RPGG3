"""외곽 산지의 버려진 고속도로 터널과 요금소. 메시의 앞은 -z, 단위 1/16 블록, 터널은 z 로 뻗는다."""
import mobs, traffic
from mesh import *
from mobs import Pen, cluster, crack
from ruin import RUST
from outfits import P, flat, solid

LEAF, LEAF_L, LEAF_D = '#4f6b35', '#6c8a45', '#34492a'
CON = '#7f8682'
# 터널 안쪽 반폭, 벽이 서는 높이, 그 위 천장이 솟는 높이 (1/16 블록)
HALF, WALL, RISE = 170, 48, 130


def textures():
    # 바깥 암벽: 면마다 한 톤, 위는 밝고 아래는 그늘
    for n, Q, base in (('crag', ((0, 0, 9, 6), (9, 0, 7, 8), (0, 6, 6, 10), (6, 8, 10, 8)), '#6f6f6c'), ('crag_b', ((0, 0, 6, 9), (6, 0, 10, 5), (6, 5, 10, 7), (0, 9, 8, 7), (8, 12, 8, 4)), '#646462')):
        t = Tex(16, c='#47474a')
        for i, (x, y, w, h) in enumerate(Q): c = lum(base, (.07, -.03, .02, -.08, .05)[i]); t.r(x, y, w, h, c); t.r(x, y, w, 1, lum(c, .14)); t.r(x, y + h - 1, w, 1, lum(c, -.24)); t.r(x + w - 1, y, 1, h, lum(c, -.14))
        t.save(f'block/{n}')
    t = Tex(16, c='#6f6f6c'); t.r(0, 0, 16, 5, '#56733a'); t.r(0, 0, 16, 1, '#6c8a45')
    for x, w, h in ((0, 4, 8), (6, 3, 7), (11, 4, 10)): t.r(x, 5, w, h - 5, '#56733a'); t.r(x, h - 1, w, 1, '#3b5230')
    t.r(4, 9, 8, 1, '#5b5b5a'); t.r(2, 13, 12, 1, '#565656'); t.save('block/crag_moss')
    # 옹벽 콘크리트: 거푸집 줄눈과 물 자국
    for n, k in (('tunnel_face', 0), ('tunnel_face_b', 1), ('tunnel_face_c', 2)):
        c = '#8f918b'; t = Tex(16, c=c); t.r(0, 0, 16, 1, lum(c, .1)); t.r(0, 15, 16, 1, lum(c, -.2)); t.r(15, 0, 1, 16, lum(c, -.1))
        if k: t.r(3, 1, 4, 14, lum(c, -.1)); t.r(4, 1, 2, 11, '#7d6a55')
        if k == 2: t.r(9, 1, 5, 9, lum(c, -.16)); t.r(10, 1, 2, 12, '#5f6b4c'); t.d.line([(15, 4), (11, 7), (12, 11), (8, 15)], fill=rgb('#2b2c2d'))
        t.save(f'block/{n}')
    # 뿌리에서 벌어지는 풀잎. 한 잎은 두 점 폭이다
    for n, B, H in (('tuft', ((7, 8, 9), (5, 2, 6), (9, 13, 7), (4, 5, 4), (11, 10, 5)), 16), ('tuft_tall', ((7, 7, 15), (5, 1, 10), (9, 14, 12), (3, 4, 7), (11, 11, 8), (8, 4, 13)), 16)):
        t = Tex(16, H, '#000000', 0)
        for i, (x0, x1, h) in enumerate(B):
            c = (LEAF, LEAF_D, LEAF_L)[i % 3]
            for y in range(h): x = round(x0 + (x1 - x0) * (y / h) ** 1.6); t.r(x, 15 - y, 2 if y < h - 2 else 1, 1, c)
        t.save(f'block/{n}')
    # 늘어진 덩굴: 줄기와 양옆의 잎 뭉치
    for n, S in (('vine_a', ((3, 15, 1), (9, 11, -1), (13, 6, 1))), ('vine_b', ((5, 9, -1), (11, 16, 1)))):
        t = Tex(16, 16, '#000000', 0)
        for x, L, d in S:
            t.r(x, 0, 1, L, LEAF_D)
            for k, y in enumerate(range(0, L - 1, 3)): q = x - 3 if (k % 2 == 0) == (d > 0) else x + 1; t.r(q, y, 3, 2, LEAF if k % 3 else LEAF_L); t.r(q + (0 if q < x else 1), y + 2, 2, 1, LEAF_D)
        t.save(f'block/{n}')
    t = Tex(128, 48, '#1f5c45'); t.r(2, 2, 124, 44, '#d5dad2'); t.r(4, 4, 120, 40, '#236650'); t.text('갈마재터널', 64, 17, font('Galmuri14', 15), '#eef0ea', 1); t.text('길이 1,240m', 64, 35, font('Galmuri11', 12), '#cfd6cc')
    for x, w, h in ((12, 5, 20), (98, 7, 31), (60, 4, 11)): t.r(x, 0, w, h, '#6a5240'); t.r(x + 1, 0, 2, h + 4, '#85603f')
    t.save('block/tunnel_name')
    t = Tex(160, 24, '#d3d2c8'); t.r(0, 0, 160, 3, '#2c5b8c'); t.r(0, 21, 160, 3, '#2c5b8c'); t.text('갈마재 요금소', 80, 12, font('Galmuri14', 15), '#2b3036', 1)
    for x, w, h in ((8, 6, 15), (34, 4, 22), (118, 8, 12), (146, 5, 24)): t.r(x, 0, w, h, '#8a6a50'); t.r(x + 1, 0, 2, h, '#a07a55')
    t.save('block/toll_name')
    t = Tex(32, 32, '#2a2d30'); t.r(2, 2, 28, 28, '#24513f'); t.text('비상', 16, 10, font('Galmuri9', 10), '#dfe8df'); t.text('전화', 16, 22, font('Galmuri9', 10), '#dfe8df'); t.save('block/tunnel_sos')
    t = Tex(96, 20, '#1e5c43'); t.r(1, 1, 94, 18, '#247352'); t.text('피난연결통로', 54, 10, font('Galmuri11', 12), '#eafaf0')
    for x, y, w, h in ((8, 3, 3, 3), (6, 7, 6, 2), (8, 7, 3, 5), (5, 12, 4, 2), (10, 12, 4, 2), (4, 14, 2, 2), (13, 14, 2, 2)): t.r(x, y, w, h, '#eafaf0')
    t.save('block/tunnel_exit')


def props_():
    for n, ko in (('crag', '바위 벼랑'), ('crag_b', '바위 벼랑'), ('crag_moss', '이끼 낀 벼랑'), ('tunnel_face', '옹벽'), ('tunnel_face_b', '물 자국 난 옹벽'), ('tunnel_face_c', '금 간 옹벽')): cube(n, ko)
    for n, ko in (('tuft', '풀'), ('tuft_tall', '키 큰 풀')):
        m = Model(n); m.ambient = False
        for a in (38, -52): m.box(0, 0, 8, 16, 16, 8.01, n, uv=[0, 0, 16, 16], faces=('north', 'south'), R=ry(a), o=(8, 0, 8))
        prop(n, ko, m, [], solid=False)
    for n in ('vine_a', 'vine_b'): m = Model(n); m.ambient = False; m.box(0, 0, 15.6, 16, 16, 15.61, n, uv=[0, 0, 16, 16], faces=('north', 'south')); prop(n, '덩굴', m, [], solid=False)
    # 가드레일: 물결 단면의 철판과 짧은 기둥
    for n, bad in (('guardrail', 0), ('guardrail_b', 1)):
        m = Model('m_iron'); m.box(6.6, 0, 8, 9.4, 11, 10.4, 'm_iron_d')
        R = rx(9) if bad else None
        for y0, y1, z, tx in ((5.4, 7.2, 6.6, 'm_iron'), (7.2, 8.8, 7.3, 'm_iron_d'), (8.8, 10.8, 6.6, 'm_iron')): m.box(0, y0, z, 16, y1, 8, tx, R=R, o=(8, 8, 8))
        if bad: m.box(3, 5.2, 6.4, 8, 11, 8.2, 'm_rust', R=R, o=(8, 8, 8)); m.box(0, 0, 5.9, 16, 16, 5.91, 'vine_b', uv=[0, 0, 16, 16], faces=('north', 'south'))
        prop(n, '녹슨 가드레일', m, [(0, 0, 6, 16, 16, 10)])
    # 터널 등: 벽에 비스듬히 붙은 긴 등갓
    for n, on in (('tunnel_lamp', 0), ('tunnel_lamp_on', 1)):
        m = Model('m_iron_d'); m.box(-6, 5, 11.5, 22, 10, 16, 'm_iron_d', R=rx(24), o=(8, 8, 16)); m.box(-5, 5.6, 11.1, 21, 9.4, 11.6, 'g_warm' if on else 'm_iron', R=rx(24), o=(8, 8, 16), emit=15 * on); prop(n, '터널 등', m, [], light=15 if on else 0, solid=False)
    m = Model('m_iron_d'); m.box(1, 0, 11, 15, 16, 16, 'm_iron_d'); m.box(2, 1, 10.9, 14, 13, 11, 'tunnel_sos', uv=[0, 0, 16, 16], faces=('north',), emit=5); m.box(5, 13.6, 9.6, 11, 15.4, 11, 'g_green', emit=14); prop('tunnel_sos', '비상전화', m, [(1, 0, 11, 15, 16, 16)], light=6)
    m = Model('m_iron_d'); m.box(-16, 2, 13, 32, 12, 16, 'm_iron_d'); m.box(-15.4, 2.6, 12.9, 31.4, 11.4, 13, 'tunnel_exit', uv=[0, 0, 16, 16], faces=('north',), emit=15); prop('tunnel_exit', '피난연결통로 표시등', m, [], light=11, solid=False)
    # 요금소 부스
    m = Model('m_cream') if os.path.exists(f'{ASSETS}/textures/block/m_cream.png') else Model('m_concrete'); W = 'plaster'
    m.box(-4, 0, -8, 20, 14, 24, W); m.box(-4, 13, -8, 20, 15, 24, 'm_rust')
    for x in (-4, 18):
        for z in (-8, 7, 22): m.box(x, 15, z, x + 2, 29, z + 2, 'm_rust_d')
    for a in ((-3.4, 15, -7.4, 19.4, 29, -7.2), (-3.4, 15, 23.2, 19.4, 29, 23.4)): m.box(*a, 'glass_broken', uv=[0, 0, 16, 16], faces=('north', 'south'))
    m.box(-3.4, 15, 8, -3.2, 29, 23, 'glass_broken', uv=[0, 0, 16, 16], faces=('east', 'west')); m.box(19.2, 15, -7, 19.4, 29, 23, 'glass_broken', uv=[0, 0, 16, 16], faces=('east', 'west'))
    m.box(-2, 15, -4, 18, 16, 6, 'm_iron_d'); m.box(4, 16, -3, 11, 21, 2, 'm_dark'); m.box(-6, 29, -11, 22, 32, 27, 'm_rust'); m.box(-6, 28.4, -11, 22, 29, 27, 'm_iron_d'); m.box(-5, 3, 6, -4, 9, 14, 'm_rust_d'); prop('toll_booth', '요금 부스', m, [(-4, 0, -8, 20, 32, 24)])
    m = Model('m_concrete'); m.box(2, 0, 2, 14, 9, 14, 'm_concrete'); m.box(1, 0, 1, 15, 2, 15, 'm_concrete'); m.box(6, 9, 6, 10, 10.4, 10, 'm_iron_d'); m.box(5.6, 10.4, 5.6, 10.4, 15, 10.4, 'g_warm', emit=15); m.box(6.2, 15, 6.2, 9.8, 16, 9.8, 'g_amber' if os.path.exists(f'{ASSETS}/textures/block/g_amber.png') else 'g_warm', emit=15); prop('toll_lamp', '경고등', m, [(1, 0, 1, 15, 15, 15)], light=13)
    m = Model('m_rust'); m.box(5, 0, 5, 11, 16, 11, 'm_rust'); m.box(4.6, 0, 7, 5, 16, 9, 'm_rust_d'); m.box(11, 0, 7, 11.4, 16, 9, 'm_rust_d'); prop('toll_post', '캐노피 기둥', m, [(5, 0, 5, 11, 16, 11)])


# ---------------------------------------------------------------- 메시

def paint(mat, w, h, r, phase, **o):
    if mat == 'crystal': return mobs.painter(mat, w, h, r, phase, **o)
    if callable(mat): p = P(w, h); mat(p); return p.b, p.e
    T, G = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d = Pen(T)
    if mat in ('tunnel_name', 'toll_name'): return Image.open(f'{ASSETS}/textures/block/{mat}.png').convert('RGBA').resize((w, h), Image.NEAREST), G
    c = rgb({'shell': CON, 'rib': '#8b918c', 'face': '#8f918b', 'rust': RUST[1], 'rustd': RUST[0], 'roof': '#8e8d84', 'fascia': '#b3b1a6', 'dark': '#232527', 'blade': '#3b3937', 'fan': '#7a4a38', 'iron': '#54565a', 'edge': '#5d615f'}[mat])
    d.rectangle((0, 0, w, h), fill=c)
    if mat == 'shell':
        d.rectangle((0, 0, 0, h), fill=lum(c, -.3)); d.rectangle((1, 0, 1, h), fill=lum(c, .1)); d.rectangle((0, 0, w, 0), fill=lum(c, -.2))
        cluster(d, w, h, lum(c, -.08), r, max(1, w * h // 900)); cluster(d, w, h, lum(c, .06), r, max(1, w * h // 1100))
        if o.get('low'):      # 바퀴가 튀긴 때. 아래로 갈수록 짙다
            for k, v in ((.45, -.12), (.68, -.2), (.86, -.3)): d.rectangle((1, int(h * k), w, h), fill=lum(c, v))
            d.rectangle((0, int(h * .3), w, int(h * .3) + 2), fill=rgb('#9c8a4e'))
        if r.random() < .55: x, k, L = r.randrange(4, w - 8), r.randint(3, 6), int(h * r.uniform(.5, 1)); d.rectangle((x, 0, x + k, L), fill=lum(c, -.17)); d.rectangle((x + 1, 0, x + 2, int(L * .7)), fill=mix(RUST[0], '#7f8682', .35))
        if r.random() < .3: p = crack(w, h, r); d.line([(a + 1, b + 1) for a, b in p], fill=lum(c, .12)); d.line(p, fill=rgb('#1d1f20'), width=2)
    elif mat == 'roof':       # 골이 진 지붕판. 녹이 번지고 군데군데 뚫렸다
        for x in range(0, w, 8): d.rectangle((x, 0, x + 1, h), fill=lum(c, -.18)); d.rectangle((x + 2, 0, x + 2, h), fill=lum(c, .1))
        for _ in range(w * h // 1500 + 1):
            x, y, a, b = r.randrange(w), r.randrange(h), r.randint(8, 26), r.randint(8, 22); d.rectangle((x, y, x + a, y + b), fill=rgb(RUST[1])); d.rectangle((x + 3, y + 3, x + a - 3, y + b + 4), fill=rgb(RUST[0]))
        for x, y, a, b in o.get('holes', ()):
            q = [(x, y + b * .3), (x + a * .25, y), (x + a * .7, y + b * .12), (x + a, y + b * .5), (x + a * .8, y + b), (x + a * .3, y + b * .85)]; d.polygon(q, fill=(0, 0, 0, 0)); d.line(q + q[:1], fill=rgb(RUST[0]), width=3)
    elif mat == 'fascia':
        d.rectangle((0, 0, w, 1), fill=lum(c, .2)); d.rectangle((0, h - 2, w, h), fill=lum(c, -.3))
        for _ in range(max(1, w // 36)): x, k, L = r.randrange(w), r.randint(3, 9), r.randint(h // 3, h); d.rectangle((x, 0, x + k, L), fill=rgb(RUST[1])); d.rectangle((x + 1, 0, x + 3, L - 2), fill=rgb(RUST[0]))
    else:
        if w > 2 and h > 2: d.rectangle((0, 0, w, 0), fill=lum(c, .18)); d.rectangle((0, h - 1, w, h), fill=lum(c, -.26))
        if w * h > 80 and mat in ('rib', 'face', 'fan', 'rust', 'edge'): cluster(d, w, h, lum(c, -.14), r, max(1, w * h // 500)); cluster(d, w, h, lum(c, .08), r, max(1, w * h // 900))
        if mat in ('rib', 'face') and h > 20 and r.random() < .5: x = r.randrange(max(1, w - 5)); d.rectangle((x, 0, x + 3, h * 2 // 3), fill=mix(RUST[0], '#8b918c', .3))
    return T, G


def profile(k=0., n=12):
    """터널 단면의 점들. 오른쪽(+x) 바닥에서 왼쪽 바닥으로. k: 바깥으로 민 거리."""
    return [(HALF + k, 0), (HALF + k, WALL)] + [((HALF + k) * math.cos(math.pi * i / n), WALL + (RISE + k) * math.sin(math.pi * i / n)) for i in range(1, n)] + [(-HALF - k, WALL), (-HALF - k, 0)]


TOP = 176      # 원점에서 바닥까지: 메시는 천장 바로 아래 칸에 놓는다


def ring(m, k0, k1, z0, z1, mat, skip=(), part=None):
    """단면을 따라 도는 띠: 안쪽 면 k0, 바깥 면 k1, 앞뒤 z0~z1. part: 남길 구간 번호."""
    A, B = profile(k0), profile(k1); V = lambda p, z: (p[0], p[1] - TOP, z)
    for i in range(len(A) - 1):
        if i in skip or part and i not in part: continue
        a, b, c, d = A[i], A[i + 1], B[i], B[i + 1]
        m.quad('root', (V(b, z1), V(a, z1), V(a, z0), V(b, z0)), mat); m.quad('root', (V(d, z0), V(b, z0), V(a, z0), V(c, z0)), mat); m.quad('root', (V(c, z1), V(a, z1), V(b, z1), V(d, z1)), mat)
        if part:
            if i - 1 not in part: m.quad('root', (V(c, z0), V(a, z0), V(a, z1), V(c, z1)), 'edge')
            if i + 1 not in part: m.quad('root', (V(d, z1), V(b, z1), V(b, z0), V(d, z0)), 'edge')


def lining(name, gone=(), torn=True):
    m = Mesh(name, 7 + 5 * len(gone)); m.bone('root', (0, 0, 0)); A = profile(); V = lambda p, z: (p[0], p[1] - TOP, z); r = random.Random(len(gone))
    for i in range(len(A) - 1):
        if i not in gone: m.quad('root', (V(A[i + 1], 32), V(A[i], 32), V(A[i], -32), V(A[i + 1], -32)), 'shell', low=i in (0, len(A) - 2))
    if gone and torn:      # 깨진 자리 가장자리의 철근
        for k in range(8):
            e = A[gone[0]] if k % 2 else A[gone[-1] + 1]; q = np.array((e[0], e[1] - TOP, -28 + k * 8)); u = q + ((-1 if k % 2 else 1) * r.uniform(10, 24), -r.uniform(3, 12), r.uniform(-6, 6)); m.limb('root', u, q, (1.6, 1.6), (1.8, 1.8), 'rust'); m.limb('root', u + (r.uniform(-5, 5), -r.uniform(8, 18), 0), u, (1.5, 1.5), (1.6, 1.6), 'rust')
    return m


def ribs():
    out = []
    for n, part in (('tunnel_rib', None), ('tunnel_rib_b', (0, 1, 2, 3, 4)), ('tunnel_rib_c', (0, 1, 2, 3, 4, 5, 6, 7, 12, 13))):
        m = Mesh(n, 90 + len(n)); m.bone('root', (0, 0, 0)); ring(m, -14, 6, -12, 12, 'rib', part=part); r = random.Random(4)
        if part:
            e = profile(-4)[5 if n[-1] == 'b' else 8]
            for k in range(6): q = np.array((e[0], e[1] - TOP, -9 + k * 3.6)); u = q + (-r.uniform(12, 30), -r.uniform(-4, 12), r.uniform(-4, 4)); m.limb('root', u, q, (1.8, 1.8), (1.8, 1.8), 'rust'); m.limb('root', u + (-r.uniform(4, 12), -r.uniform(6, 14), 0), u, (1.5, 1.5), (1.8, 1.8), 'rust')
        out.append((m, '터널 뼈대'))
    m = Mesh('tunnel_collar', 33); m.bone('root', (0, 0, 0)); ring(m, -6, 26, -18, 14, 'rib'); out.append((m, '터널 입구 테두리'))
    return out


def fan(name):
    """천장에 매달린 제트팬. 날개는 rotor 본이 돈다."""
    m = Mesh(name, 51); m.bone('root', (0, 0, 0)); m.bone('rotor', (0, 0, -24), 'root'); n = 14; C = lambda R, i, z: (R * math.cos(2 * math.pi * i / n), R * math.sin(2 * math.pi * i / n), z)
    S = [(-34, 18.5), (-27, 15.6), (-14, 15.6), (-14, 16.6), (-10, 16.6), (-10, 15.6), (10, 15.6), (10, 16.6), (14, 16.6), (14, 15.6), (27, 15.6), (34, 18.5)]
    for (z0, r0), (z1, r1) in zip(S, S[1:]):
        for i in range(n): m.quad('root', (C(r1, i, z1), C(r0, i, z0), C(r0, i + 1, z0), C(r1, i + 1, z1)) if z1 == z0 and r1 < r0 else (C(r1, i + 1, z1), C(r0, i + 1, z0), C(r0, i, z0), C(r1, i, z1))[::-1], 'fan' if i % 5 else 'rustd')
    for i in range(n):
        for z0, z1, R0, R1 in ((-34, -24, 17.6, 14), (-24, 0, 14, 14), (24, 34, 14, 17.6)): m.quad('root', (C(R1, i + 1, z1), C(R0, i + 1, z0), C(R0, i, z0), C(R1, i, z1)), 'iron' if z0 == -34 or z0 == 24 else 'dark')
        for z, s in ((-34, 1), (34, -1)): q = (C(18.5, i, z), C(17, i, z), C(17, i + 1, z), C(18.5, i + 1, z)); m.quad('root', q if s > 0 else q[::-1], 'rust')
        q = (C(14, i, 2), (0, 0, 2), (0, 0, 2), C(14, i + 1, 2)); m.quad('root', q, 'dark'); m.quad('root', (C(14, i + 1, 24), (0, 0, 24), (0, 0, 24), C(14, i, 24)), 'dark')
    for k in range(8):
        a = 2 * math.pi * k / 8; u, v = np.array((math.cos(a), math.sin(a), 0)), np.array((-math.sin(a), math.cos(a), 0)); c = np.array((0, 0, -24)); q = [c + u * 13.6 + v * 2.6 + (0, 0, 2.4), c + u * 3, c + u * 3 + v * 2, c + u * 13.6 - v * 2.8 - (0, 0, 2.4)]
        m.quad('rotor', q, 'blade'); m.quad('rotor', q[::-1], 'blade')
    m.box('rotor', (0, 0, -25), (7, 7, 7), 'iron', r=(0, 0, 45)); m.box('rotor', (0, 0, -25.4), (7, 7, 6.6), 'iron')
    for z in (-12, 12):
        for s in (1, -1): m.limb('root', (s * 15, 6, z), (s * 11, 40, z), (2, 2.6), (2, 2.6), 'iron')
        m.box('root', (0, 40, z), (30, 2.4, 4), 'iron')
    m.limb('root', (13, 12, 4), (20, 38, 9), (1.4, 1.4), (1.4, 1.4), 'dark'); return m


def canopy():
    """요금소 지붕. 길을 가로질러 31칸, 길을 따라 7칸. 원점은 가운데 바닥에서 여섯 칸 위."""
    m = Mesh('toll_canopy', 61); m.bone('root', (0, 0, 0)); X, Z = 248, 56; r = random.Random(8)
    H = {1: ((30, 20, 44, 30),), 3: ((8, 52, 30, 34),), 4: ((40, 8, 46, 42), (6, 70, 22, 18)), 6: ((20, 40, 34, 26),)}
    for k in range(8):
        x0, x1 = -X + k * 62, -X + k * 62 + 62; sag = (0, 0, -1, -4, -6, -3, 0, 0, 0)
        y0, y1 = 16 + sag[k], 16 + sag[k + 1]; o = {'holes': H[k]} if k in H else {}
        top = ((x1, y1, Z), (x1, y1, -Z), (x0, y0, -Z), (x0, y0, Z)); m.quad('root', top, 'roof', **o); m.quad('root', [(a, b - 3, c) for a, b, c in top[::-1]], 'roof', **({'holes': [(62 - a - c, b, c, d) for a, b, c, d in H[k]]} if k in H else {}))
        for z, s in ((-Z, 1), (Z, -1)): q = ((x1, y1 + 3, z - s * 2), (x1, y1 - 17, z - s * 2), (x0, y0 - 17, z - s * 2), (x0, y0 + 3, z - s * 2)); m.quad('root', q if s > 0 else q[::-1], 'fascia'); m.quad('root', [(a, b, c + s * 3) for a, b, c in (q[::-1] if s > 0 else q)], 'iron')
        for z in (-38, 0, 38): m.limb('root', (x0, y0 - 6, z), (x1, y1 - 6, z), (4, 5), (4, 5), 'rustd')
    for s in (1, -1): q = ((s * (X + 1), 19, -Z), (s * (X + 1), -1, -Z), (s * (X + 1), -1, Z), (s * (X + 1), 19, Z)); m.quad('root', q if s < 0 else q[::-1], 'fascia')
    m.quad('root', ((-10, 17, -Z - 3), (-10, 1, -Z - 3), (-116, 1, -Z - 3), (-116, 17, -Z - 3))[::1], 'toll_name', size=(160, 24))
    m.quad('root', ((-116, 17, -Z - 3), (-116, 1, -Z - 3), (-10, 1, -Z - 3), (-10, 17, -Z - 3)), 'toll_name', size=(160, 24))
    m.faces.pop(-2 if norm(m.faces[-1]['n'])[2] < 0 else -1)
    for x, on in ((-128, 1), (0, 0), (128, 1)):       # 차로 위 신호: 꺼진 X 와 켜진 화살표 자리
        m.box('root', (x, -6, -Z + 4), (16, 14, 5), 'dark'); R = (lambda p: p.fill('#1b1d1f') and [p.r(i, i, 3, 2, '#c8402f', True) or p.r(p.w - 3 - i, i, 3, 2, '#c8402f', True) for i in range(1, min(p.w, p.h) - 2)]) if on else flat('#2a2d2f'); m.box('root', (x, -6, -Z + 1.4), (11, 11, .5), 'dark', over={'front': {'mat': R}})
    return m


def sign(name, tex, w, h):
    m = Mesh(name, 3); m.bone('root', (0, 0, 0)); m.box('root', (0, h / 2, 1), (w + 4, h + 4, 2), 'iron'); m.quad('root', ((w / 2, h, -.3), (w / 2, 0, -.3), (-w / 2, 0, -.3), (-w / 2, h, -.3)), tex, size=(128, 48)); return m


def husk(name, m, tone, sink=0, tilt=(0, 0, 0), gone=()):
    """버려진 차. 달리는 차의 모형에 녹을 입히고, 꺼진 등과 깨진 유리로 바꾼다."""
    m.name = name; m.seed = sum(map(ord, name)); m.faces = [f for f in m.faces if f['bone'] not in ('stop', 'turn_r', 'turn_l') + tuple(gone)]; R = rot(*tilt)
    for f in m.faces: f['bone'] = 'body'; f['p'] = [R @ v - (0, sink, 0) for v in f['p']]; f['n'] = R @ f['n']
    m.bones = {'body': (None, np.zeros(3))}; m.order = ['body']

    def brush(mat, w, h, r, phase, **o):
        b, g = traffic.paint(mat, w, h, r, phase, **o); g = Image.new('RGBA', (w, h)); a = np.array(b.convert('RGBA'), float); k = np.array(rgb(tone)[:3], float); L = a[..., :3].mean(-1, keepdims=True); a[..., :3] = np.clip(a[..., :3] * .3 + L * .25 + k * .38 * (L / 150 + .25), 0, 255); b = Image.fromarray(a.astype('uint8')); d = Pen(b); big = w * h
        if big > 300 and L.mean() > 70:
            for _ in range(max(1, big // 900)):
                x, y, p, q = r.randrange(w), r.randrange(h), r.randint(5, max(6, w // 3)), r.randint(4, max(5, h // 2)); d.rectangle((x, y, x + p, y + q), fill=rgb(RUST[1])); d.rectangle((x + 2, y + 1, x + p - 2, y + q + 2), fill=rgb(RUST[0]))
        return b, g
    m.paint(brush, W=512); m.export(); return m


def boxtruck():
    """냉동 탑차: 1톤 트럭의 짐칸 자리에 네모난 탑을 얹었다."""
    m = traffic.truck('#b9bdba'); m.faces = [f for f in m.faces if not (f['bone'] == 'body' and np.mean([p[2] for p in f['p']]) > -11 and np.mean([p[1] for p in f['p']]) > 10.9)]

    def side(c):
        def f(p):
            p.fill(c).rim(c)
            for y in range(6, p.h - 4, 8): p.r(0, y, p.w, 1, lum(c, -.14)); p.r(0, y + 1, p.w, 1, lum(c, .08))
        return f
    m.b(-16, 11, -10, 16, 47, 44, side('#8fb3ab')); m.b(-16.4, 46, -10.4, 16.4, 48, 44.4, flat('#5d6a68')); m.b(-.4, 13, 44, .4, 45, 44.8, flat('#33393a')); return m


def meshes():
    out = [(lining('tunnel_arch'), '터널 안벽'), (lining('tunnel_arch_b', (4, 5)), '깨진 터널 안벽'), (lining('tunnel_arch_c', (6, 7, 8, 9)), '무너진 터널 안벽'), (lining('tunnel_arch_d', (0,), False), '통로가 난 터널 안벽')] + ribs() + [(fan('jet_fan'), '제트팬'), (fan('jet_fan_on'), '제트팬'), (canopy(), '요금소 지붕'), (sign('tunnel_name', 'tunnel_name', 128, 48), '터널 표지')]
    for m, _ in out: m.paint(paint, W=512); m.export()
    return out + [(husk('husk_a', traffic.sedan('_', '#a89c86'), '#8f7c62', 1), '버려진 승용차'), (husk('husk_b', traffic.sedan('_', '#b05f38'), '#a05a38', 2.5, (0, 0, 2), ('fr',)), '버려진 승용차'), (husk('husk_c', traffic.sedan('_', '#6d7a72'), '#64705f', 1.5), '버려진 승용차'), (husk('husk_truck', boxtruck(), '#7f948c', 1), '버려진 탑차')]


def make(preview=None):
    textures(); props_()
    for m, ko in meshes():
        g = f'{ASSETS}/textures/mob/{m.name}_glow.png'
        if Image.open(g).getchannel('A').getbbox() is None: os.remove(g)
        if preview: m.preview(f'{preview}/u_{m.name}.png', yaw=30, pitch=14, size=(760, 480))
        prop(m.name, ko, Model('old_concrete'), [], light=0, solid=False); blocks[m.name]['mesh'] = True; item_def(m.name, 'rift:item/crystal')


if __name__ == '__main__':
    import sys; make(sys.argv[1] if len(sys.argv) > 1 else None)
