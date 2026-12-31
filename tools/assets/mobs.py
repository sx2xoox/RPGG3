"""몬스터 3종과 첫 보스. 시안의 사람 그림자(1.8~2블록)를 자로 삼아 크기를 옮겼다."""
from mesh import *

CY = ['#1f7f95', '#2fa9bb', '#54cdd8', '#8be6ea', '#d2fbf8']
FIRE = ['#a8401b', '#e2702a', '#f9a53c', '#ffd98a']
STONE = {'asphalt': '#46474a', 'concrete': '#92918a', 'charcoal': '#3a393d', 'hide': '#2a2730', 'void': '#15111f', 'steel': '#625e58', 'dark': '#1c1c21', 'rebar': '#6b4132', 'rusty': '#5b4a41', 'housing': '#4b5450'}


def lit(im, k):
    """빛나는 층: 색만 어둡게 하고 투명도는 그대로 둔다(둘 다 깎으면 밝기가 제곱으로 준다)."""
    r, g, b, a = im.split(); f = lambda c: c.point(lambda v: int(v * k))
    return Image.merge('RGBA', (f(r), f(g), f(b), a))


class Pen(ImageDraw.ImageDraw):
    def rectangle(self, b, fill=None):      # 아주 작은 면에서는 안쪽 띠가 사라질 수 있다
        if b[2] >= b[0] and b[3] >= b[1]: super().rectangle(b, fill=fill)


def cluster(d, w, h, c, r, n):
    """모서리가 직각인 덩어리 얼룩. 한 덩어리는 항상 6픽셀을 넘어 점박이가 되지 않는다."""
    for _ in range(n):
        x, y = r.randrange(-1, max(1, w - 2)), r.randrange(-1, max(1, h - 1)); a, b = r.randint(3, max(3, min(9, w // 2))), r.randint(2, max(2, min(5, h // 2)))
        d.rectangle((x, y, x + a - 1, y + b - 1), fill=c); d.rectangle((x + r.randint(1, 2), y + b - 1, x + a + r.randint(0, 2), y + b + r.randint(0, 1)), fill=c)


def crack(w, h, r, at=None):
    """가장자리에서 안쪽으로 계단식으로 뻗는 금."""
    x, y = at or (r.choice((0, w - 1)), r.randrange(h)); tx, ty = r.uniform(.25, .75) * w, r.uniform(.25, .75) * h; p = [(int(x), int(y))]
    for _ in range(w + h):
        if abs(tx - x) < 1.5 and abs(ty - y) < 1.5: break
        for _ in range(r.randint(1, 3)):
            if r.random() * (abs(tx - x) + abs(ty - y)) < abs(tx - x): x += np.sign(tx - x)
            else: y += np.sign(ty - y)
            p.append((int(x), int(y)))
    return p


def painter(mat, w, h, r, phase, facet=0, part=0, cracks=0, glow=0, stripe=None, rust=0, light=None, eye=None, veins=0, teeth=False, dim=1.0, **_):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'crystal':
        i = 1 + round(facet * 2); lo, mid, hi = CY[max(0, i - 1)], CY[i], CY[min(4, i + 1)]
        d.rectangle((0, 0, w, h), fill=rgb(mid))
        if part == 0: d.rectangle((0, h * 2 // 3, w, h), fill=rgb(lo)); d.rectangle((0, 0, max(0, w // 4 - 1), h), fill=rgb(hi))
        else: d.rectangle((0, 0, w, h // 3), fill=rgb(hi)); d.rectangle((0, 0, max(0, w // 5 - 1), h // 2), fill=rgb(CY[4]))
        g = lit(b, (.6 if part == 0 else .4) * dim); return b, g
    if mat == 'fire':
        # 가운데로 갈수록 밝아지는 층. 층 경계는 덩어리로 흔든다
        for k, c in enumerate(FIRE):
            m = k * min(w, h) // 9; d.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(c)); cluster(d, w, h, rgb(c), r, 1 if k < 3 else 0)
        for _ in range(2 + w // 14):
            d.line(crack(w, h, r), fill=rgb(CY[3] if r.random() < .4 else FIRE[3]), width=1)
        return b, lit(b, .9)
    if mat == 'lens':
        c = light or '#f2a53c'; d.rectangle((0, 0, w, h), fill=rgb(lum(c, -.55))); m = max(1, w // 6); d.rectangle((m, m, w - 1 - m, h - 1 - m), fill=rgb(c)); d.rectangle((m + 1, m + 1, w // 2, h // 2), fill=rgb(lum(c, .55)))
        return b, lit(b, .9)
    if mat == 'eye':
        d.rectangle((0, 0, w, h), fill=rgb(light or '#ffb53a')); return b, lit(b, .65)
    if mat == 'tooth':
        d.rectangle((0, 0, w, h), fill=rgb('#d9cfb8')); d.rectangle((0, h // 2, w, h), fill=rgb('#a99a80')); return b, g
    c = STONE[mat]; n = w * h
    d.rectangle((0, 0, w, h), fill=rgb(c)); q = max(1, n // 90)
    if mat == 'hide':
        for _ in range(q): x, y = r.randrange(w), r.randrange(h); L = r.randint(4, 8); d.rectangle((x, y, x + 1, y + L), fill=rgb(lum(c, .1)))
        cluster(d, w, h, rgb(lum(c, -.3)), r, max(1, n // 130))
    elif mat in ('steel', 'rebar', 'rusty', 'housing'):
        d.rectangle((0, h * 3 // 5, w, h), fill=rgb(lum(c, -.14))); rust = rust or (2 if mat != 'housing' else 0)
    elif mat == 'void':
        cluster(d, w, h, rgb('#241b38'), r, max(1, n // 60)); cluster(d, w, h, rgb('#0b0912'), r, max(1, n // 60))
    else:
        cluster(d, w, h, rgb(lum(c, .09)), r, q); cluster(d, w, h, rgb(lum(c, -.16)), r, q)
    if stripe is not None:
        # 갈라진 차선: 곳곳이 떨어져 나간 노란 띠
        a = max(2, w // 6); x = int(w * stripe); d.rectangle((x, 0, x + a - 1, h), fill=rgb('#b9963c')); d.rectangle((x, 0, x, h), fill=rgb('#d3b158'))
        for _ in range(max(1, h // 9)): y = r.randrange(h); d.rectangle((x + r.randint(-1, a - 2), y, x + a, y + r.randint(1, 2)), fill=rgb(lum(c, -.1)))
    for _ in range(rust if n > 20 else 0):
        x = r.randrange(w); L = r.randint(2, max(2, h // 2)); d.rectangle((x, 0, x + r.randint(1, 3), L), fill=rgb('#7d4a2f')); d.rectangle((x, 0, x, max(0, L - 2)), fill=rgb('#99603a'))
    if w > 3 and h > 3:      # 모서리: 위·왼쪽은 닳아 밝고 아래·오른쪽은 어둡다
        d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .24))); d.rectangle((0, 1, 0, h), fill=rgb(lum(c, .12))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.38))); d.rectangle((w - 1, 0, w, h - 1), fill=rgb(lum(c, -.24)))
        for _ in range(1 + (w + h) // 40): x = r.randrange(w - 2); d.rectangle((x, 0, x + r.randint(1, 3), 0), fill=rgb(lum(c, -.2)))
    if n > 60:
        for _ in range(min(1, cracks) if n < 420 or mat == 'asphalt' else (cracks + 1) // 2):
            p = crack(w, h, r); d.line([(x + 1, y + 1) for x, y in p], fill=rgb(lum(c, .08))); d.line(p, fill=rgb(lum(c, -.62)))
        for k in range(glow if glow > 0 else (-glow if phase == 2 else 0)):
            p = crack(w, h, r); core = p[len(p) // 2:]; cy = r.random() < .3
            d.line(p, fill=rgb(FIRE[0]), width=3); d.line(p, fill=rgb(CY[2] if cy else FIRE[1]), width=1 if w < 14 else 2); d.line(core, fill=rgb(CY[4] if cy else FIRE[3]))
            e.line(p, fill=rgb(CY[1] if cy else FIRE[1])); e.line(core, fill=rgb(CY[3] if cy else FIRE[2]), width=2 if w >= 14 else 1)
    for _ in range(veins):
        p = crack(w, h, r); d.line(p, fill=rgb(CY[1])); e.line(p, fill=rgb(CY[1]))
    return b, g


def hound():
    m = Mesh('hound', 3); H = 'hide'
    m.bone('body', (0, 17, 4)); m.bone('chest', (0, 19, 0), 'body'); m.bone('neck', (0, 21, -14), 'chest'); m.bone('head', (0, 21, -18), 'neck'); m.bone('jaw', (0, 16.5, -20), 'head')
    m.box('body', (0, 17.8, 3), (8.6, 8.4, 10), H, top=(.8, 1)); m.box('body', (0, 18.2, 10), (9.6, 9, 8), H, top=(.8, .9), r=(6, 0, 0))
    m.box('chest', (0, 18.4, -9), (12.4, 13.4, 13), H, top=(.72, .92), r=(-5, 0, 0)); m.box('chest', (0, 17.6, -1), (10, 10.4, 6), H, top=(.8, 1))
    for z, w in ((-6, 9), (-1.6, 8.4), (2.4, 7.4)): m.box('chest' if z < 0 else 'body', (0, 11.9, z), (w, 1.6, 3), 'dark', top=(1.1, 1))
    m.limb('neck', (0, 21.4, -12), (0, 20.4, -20), (8.6, 9.6), (7, 7.6), H)
    R = (24, 0, 0); P = (0, 21, -18)
    B = lambda c, s, mat=H, bone='head', r=(0, 0, 0), **o: m.box(bone, rot(*R) @ (np.array(c, float)) + P, s, mat, r=(R[0] + r[0], r[1], r[2]), **o)
    B((0, .4, -3.4), (8.2, 7, 7.4), top=(.8, .9)); B((0, -.4, -9.2), (5.4, 4.6, 6), top=(.74, .95)); B((0, 1.2, -12.2), (4.2, 2.2, 1.4), 'dark', top=(.7, 1))
    for s in (-1, 1):
        B((s * 3, 2.8, -5.8), (2.8, 1.4, 5.2), 'dark', r=(6, 0, -s * 14)); B((s * 3.96, 1.1, -5.7), (.6, 1.1, 2.4), 'eye', light='#f08a1e', r=(0, 0, 0)); B((s * 4.02, 1.2, -6.5), (.62, .8, .8), 'eye', light='#ffe9b0')
        B((s * 3, 4.6, -.8), (1.9, 6.4, 2.6), top=(.35, .45), r=(-58, 0, -s * 12)); B((s * 4, 1.2, 1), (1.4, 4.6, 5), 'dark', top=(.6, .6), r=(-30, 0, s * 8))
        for i in range(4): B((s * (2.3 - i * .12), -3.1, -11.6 + i * 1.6), (.7, 1.7 if i else 2.4, .8), 'tooth', top=(1.2, 1.2))
        for i in range(3): m.box('jaw', rot(*R) @ np.array((s * 1.9, -3.7, -10.6 + i * 1.7)) + P, (.65, 1.4, .7), 'tooth', r=R, top=(.3, .3))
    m.box('jaw', rot(*R) @ np.array((0, -4.7, -7)) + P, (4.8, 1.7, 9.6), 'dark', r=R, top=(1.05, 1)); m.box('jaw', rot(*R) @ np.array((0, -3.8, -6)) + P, (3.4, .4, 7), 'eye', light='#d8561f', r=R)
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, c = m.bone(f'fu_{n}', (s * 6, 19, -10), 'chest'), m.bone(f'fl_{n}', (s * 6.8, 9.6, -6.6), f'fu_{n}'), m.bone(f'fp_{n}', (s * 6.8, 2.6, -13), f'fl_{n}')
        m.limb(a, (s * 6.8, 8.6, -6.4), (s * 5.9, 22, -10), (4.6, 4.8), (5.2, 8.4), H); m.limb(b, (s * 6.8, 1.6, -13.6), (s * 6.8, 11, -6.6), (3.7, 3.6), (4.5, 4.9), H)
        m.box(c, (s * 6.8, 1.7, -14.6), (5.4, 3, 6), H, top=(.8, .7), shift=(0, 1))
        for i in range(3): m.limb(c, (s * 6.8 + (i - 1) * 1.8, .3, -20), (s * 6.8 + (i - 1) * 1.7, 1.7, -17), (.7, .5), (1.4, 1.6), 'dark')
        m.crystal(a, (s * 8, 17, -10), (s * .55, 1, -.1), 7, 1.7); m.crystal(a, (s * 8, 14.6, -9), (s * .9, .5, .35), 4.4, 1.2); m.crystal(b, (s * 8.2, 8.4, -7.6), (s * .5, .9, .5), 6.6, 1.5); m.crystal(b, (s * 7.9, 6, -9.4), (s * .6, .5, .8), 4.2, 1.1)
        a, b, c = m.bone(f'hu_{n}', (s * 4.6, 19, 10), 'body'), m.bone(f'hl_{n}', (s * 5.6, 10.6, 6.6), f'hu_{n}'), m.bone(f'hp_{n}', (s * 5.6, 8.6, 14), f'hl_{n}')
        m.limb(a, (s * 5.6, 9.4, 7), (s * 4.7, 22, 10.6), (4.4, 5.4), (5.4, 9), H); m.limb(b, (s * 5.6, 8.2, 14.6), (s * 5.6, 11, 5.6), (3.4, 3.6), (4, 4.8), H)
        m.limb(c, (s * 5.6, 1.6, 11.6), (s * 5.6, 9.6, 14.2), (3, 3), (3.6, 4), H); m.box(c, (s * 5.6, 1.4, 9.8), (4.8, 2.7, 6.2), H, top=(.8, .7), shift=(0, .9)); m.crystal(c, (s * 6.4, 7.4, 15), (s * .3, .9, .7), 4.4, 1.1)
        for i in range(3): m.limb(c, (s * 5.6 + (i - 1) * 1.6, .3, 4.6), (s * 5.6 + (i - 1) * 1.5, 1.4, 7.4), (.7, .5), (1.2, 1.4), 'dark')
    for x, z, h, w, t in ((0, -15, 5.4, 1.5, -.1), (.6, -11, 8.4, 1.8, .1), (-1.6, -9.4, 5.2, 1.4, .3), (-.3, -6, 11.6, 2.2, .32), (2, -4.8, 7, 1.6, .45), (0, -1.4, 7.6, 1.8, .5)): m.crystal('chest', (x, 22.6 if z < -3 else 21.4, z), (x * .12, 1, t), h, w)
    for x, z, h, w in ((-.4, 3, 4.6, 1.4), (.8, 8.4, 4, 1.2), (-.6, 11.2, 4.6, 1.3)): m.crystal('body', (x, 21, z), (x * .1, 1, .5), h, w)
    P = [(0, 20.4, 13), (0, 17.4, 19), (0, 14, 24.4), (0, 11.4, 29.6), (0, 10.6, 34.6), (0, 11.4, 39)]; W = [6.4, 5.2, 4.2, 3.4, 2.6, 1.2]; prev = 'body'
    for i in range(5):
        b = m.bone(f't{i}', P[i], prev); prev = b; q = np.array(P[i + 1], float); u = norm(q - P[i]); m.limb(b, np.array(P[i]) - u * .8, q, (W[i], W[i]), (W[i + 1], W[i + 1]), H)
        c = (np.array(P[i]) + q) / 2 + (0, W[i] * .42, 0)
        if i < 2: m.crystal(b, c, (0, 1, .5), 4 - i, 1.1)
        else: m.limb(b, c, c + (0, 2.4, .9), (1, 1.4), (.3, .4), 'dark')
    return m


def lamp():
    m = Mesh('sentinel', 5); m.bone('root', (0, 25, 0)); m.bone('pole', (0, 25, 0), 'root'); m.bone('arm', (0, 42, 0), 'pole'); m.bone('core', (0, 25, 0), 'root'); m.bone('gem', (0, 25, -9), 'core')
    for y0, y1, w in ((12, 43, 3.2),): m.box('pole', (0, (y0 + y1) / 2, 0), (w, y1 - y0, w), 'steel', rust=2); m.box('pole', (0, (y0 + y1) / 2, 0), (w - .02, y1 - y0 - .1, w - .02), 'steel', r=(0, 45, 0))
    for y, w, h in ((35.6, 5, 1.6), (16.4, 5.4, 3)): m.box('pole', (0, y, 0), (w, h, w), 'rusty', top=(.9, .9))
    m.box('pole', (0, 11.6, 0), (9.4, 6.6, 9.4), 'concrete', cracks=2, rust=1, top=(.92, .92)); m.box('pole', (.4, 6.8, .3), (6, 3.6, 6), 'concrete', cracks=1, top=(1.2, 1.2))
    for x, z, h in ((-3.6, -3, 3), (3.4, 3, 4), (3.6, -3.2, 2.2), (0, .6, 3)): m.box('pole', (x, 8.6 - h / 2 - (4 if x == 0 else 0), z), (.8, h, .8), 'rebar')
    m.box('arm', (0, 43, 0), (4.6, 4.6, 4.6), 'rusty', top=(.9, .9)); m.limb('arm', (0, 43.4, -1.5), (0, 46.6, -8.4), (2.6, 2.8), (2.4, 2.6), 'steel'); m.limb('arm', (0, 46.4, -7.6), (0, 47.6, -14), (2.4, 2.4), (2.2, 2.2), 'steel')
    m.box('arm', (0, 47.4, -16), (7, 1.8, 9.4), 'steel', r=(-6, 0, 0), top=(.8, .85)); m.box('arm', (0, 48.8, -15.6), (3.8, 1.6, 4.4), 'steel', r=(-6, 0, 0)); m.box('arm', (0, 45.9, -16.2), (8.2, 1.4, 10.6), 'rusty', r=(-6, 0, 0)); m.box('arm', (0, 44.8, -16.4), (5.6, 1.2, 7.6), 'lens', r=(-6, 0, 0), light='#c9d2c4')
    for a, b in (((0, 41, -2), (0, 40.2, -4.2)), ((0, 40.2, -4.2), (0, 42.6, -6)), ((0, 42.6, -6), (0, 45, -9))): m.limb('arm', a, b, (.8, .8), (.8, .8), 'rebar')
    for r_, s in (((0, 0, 0), 9.2), ((45, 0, 0), 8.8), ((0, 45, 0), 8.8), ((0, 0, 45), 8.8), ((35, 45, 0), 8.6)): m.box('core', (0, 25, 1), (s, s, s), 'void', r=r_)
    m.limb('core', (0, 25, -3), (0, 25, -6.6), (5, 5), (4.2, 4.2), 'rusty')
    for i in range(8):
        a = i * 45; R = rot(z=a); m.box('core', R @ np.array((0, 5, 0)) + (0, 25, -7.6), (4.4, 2.2, 3.4), 'steel', r=(0, 0, a), top=(1.12, .8), rust=1)
        b = m.bone(f'petal{i}', R @ np.array((0, 5.2, 0)) + (0, 25, -8.4), 'core'); q = R @ np.array((0, 5.4, 0)) + (0, 25, -8.4); m.crystal(b, q, R @ np.array((0, .62, -.8)), 8.4 if i % 2 == 0 else 5.6, 1.5 if i % 2 == 0 else 1.1, n=4)
    g = lambda r, z, k=0: [np.array((r * np.sin(np.pi * 2 * (i + k) / 8), 25 + r * np.cos(np.pi * 2 * (i + k) / 8), z)) for i in range(8)]
    A, B, tip = g(4.2, -8), g(4.7, -12), np.array((0, 25, -20.4))
    for i in range(8): j = (i + 1) % 8; f = (i * 3 % 8) / 7; m.quad('gem', (B[i], A[i], A[j], B[j]), 'crystal', facet=f); m.quad('gem', (tip, B[i], B[j], tip), 'crystal', facet=f, part=1)
    r = random.Random(4)
    for i in range(8):
        a = np.pi * 2 * i / 8; p = np.array((np.cos(a) * 9.4, 25 + np.sin(a) * 9.6, 4 + (i % 3) * 2.6)); b = m.bone(f'shard{i}', p, 'root'); m.box(b, p, (r.uniform(4, 6), r.uniform(5, 7), r.uniform(4, 6)), 'concrete', r=(r.uniform(-30, 30), r.uniform(-40, 40), np.degrees(a) - 90 + r.uniform(-15, 15)), cracks=1, top=(.8, .85))
    for i in range(6): p = (r.uniform(-6, 6), 25 + r.uniform(-7, 7), 8 + i * 1.5); b = m.bone(f'mote{i}', p, 'root'); m.box(b, p, (1.4, 1.4, 1.4), 'void' if i % 2 else 'eye', light='#ffb04a')
    return m


def bulwark():
    m = Mesh('bulwark', 8); C = 'concrete'; D = 'charcoal'
    m.bone('hips', (0, 24, 0)); m.bone('torso', (0, 28, 0), 'hips'); m.bone('head', (0, 46, -2), 'torso')
    m.box('hips', (0, 23.4, 0), (19, 6.4, 12), C, cracks=1, top=(1.08, 1.05)); m.box('hips', (0, 28.4, 0), (15, 5, 10), D)
    for i in range(4): m.box('hips', (-5.4 + i * 3.6, 29, -5), (3, 4, 1.2), D)
    m.box('torso', (0, 38, 0), (22, 15, 11.6), D, top=(1.05, 1)); m.box('torso', (0, 46.4, 1), (15, 4.4, 10), D, top=(.8, .8)); m.box('torso', (-7.6, 47.4, 2), (7, 4.6, 7), D, r=(0, 10, 6)); m.box('torso', (7.4, 47, 2.4), (6, 4, 6.4), D, r=(0, -8, -6))
    for sgn, z in ((-1, -6.2), (1, 6.2)):      # 가슴과 등: 갈라진 네 판 사이로 핵이 보인다
        m.box('torso', (0, 38.6, z - sgn * .5), (9.6, 9.6, 2), 'fire'); m.crystal('torso', (0, 38.6, z - sgn * 1), (0, .05, sgn), 2.6 if sgn < 0 else 3.4, 2 if sgn < 0 else 2.8, n=6, waist=.5)
        for i, (x, y, w, h, t) in enumerate(((7.4, 42.6, 11, 8, 5), (-7.4, 42.4, 11, 8.4, -6), (7, 34.4, 11.6, 7.6, -4), (-7.2, 34.2, 11.2, 7.4, 5))): m.box('torso', (x, y, z + sgn * .9), (w, h, 5), C, r=(0, sgn * x * .9, t), glow=1, cracks=2, top=(.94, .9))
    m.box('head', (0, 52, -3.4), (11.6, 10.8, 11), C, cracks=2, top=(.94, .94)); m.box('head', (0, 54.6, -9.2), (11, 2.6, 1.6), C); m.box('head', (0, 51.6, -9.3), (2.6, 4.4, 1.6), C, top=(.8, 1)); m.box('head', (0, 47.6, -8.8), (10, 3, 2), C, top=(1, .8))
    for s in (-1, 1): m.box('head', (s * 3.2, 52.6, -8.75), (2.8, 1, .5), 'eye', light='#ffa63c')
    for i in range(3): m.box('head', (-3 + i * 3, 49.5, -9.2), (1.4, 1.6, 1.2), C)
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b = m.bone(f'au_{n}', (s * 13, 44, 0), 'torso'), m.bone(f'al_{n}', (s * 18, 30.6, 0), f'au_{n}')
        m.box(a, (s * 17.4, 43.4, 0), (12, 13, 13), C if s > 0 else D, r=(0, 0, s * 12), cracks=3, top=(.9, .9)); m.limb(a, (s * 18.6, 30, 0), (s * 17.4, 39, 0), (7.6, 7.6), (8.4, 8.4), C if s < 0 else D, cracks=1); m.box(a, (s * 18.6, 30.4, 0), (6, 4, 6.4), D)
        for i, (x, y, z, dx) in enumerate(((13, 48.6, 2, -.1), (17, 49.6, -3, .3), (21, 47.6, 3, .7), (23, 42, -2, 1.1))):
            p, q = np.array((s * x, y, z), float), np.array((s * (x + dx * 3), y + 4 - i * .7, z + .6)); m.limb(a, p, q, (1.1, 1.1), (1.1, 1.1), 'rebar'); m.limb(a, q, q + (s * (2.2 if i % 2 else -1.6), 2, 0), (1.05, 1.05), (.9, .9), 'rebar')
        if s > 0: m.limb(b, (19.6, 14.6, -2.6), (18.8, 31, 0), (10.4, 10.4), (9.4, 9.6), C, cracks=3); hand = (20, 11.6, -3)
        else: m.limb(b, (-19, 18, -3), (-18.8, 31, 0), (8.6, 8.6), (8, 8), C, cracks=2); hand = (-19, 15.8, -4)
        m.box(b, hand, (8, 5.4, 8), C, r=(0, 0, s * 6), cracks=1)
        for i in range(4): m.box(b, np.array(hand) + (s * 1.4, -3.4, -3 + i * 2.1), (5, 3.4, 1.8), C, r=(0, 0, -s * 20))
        a, b = m.bone(f'lu_{n}', (s * 6, 23, 0), 'hips'), m.bone(f'll_{n}', (s * 8, 12.6, -.6), f'lu_{n}')
        m.limb(a, (s * 8, 12, -.8), (s * 6.4, 24, 0), (8.8, 9.6), (10.4, 11), C, cracks=2); m.box(a, (s * 8, 12.8, .4), (7, 4, 7), D)
        m.limb(b, (s * 8.8, 2.6, 0), (s * 8.2, 13, 0), (10.4, 11), (8.8, 9.6), C, cracks=2); m.box(b, (s * 8.2, 13.2, -4.8), (7.2, 5, 3.2), C, r=(6, 0, 0)); m.box(b, (s * 8.8, 1.8, -1.4), (11.6, 3.6, 15), C, top=(.92, .84), shift=(0, 1), cracks=1)
        for i in range(3): m.box(b, (s * 8.8 - 3.8 + i * 3.8, 1.5, -9), (3.4, 3, 3), C, top=(.9, .7))
    s = m.bone('shield', (-20, 24, -6), 'al_l')
    m.box(s, (-22, 25, -9), (18, 32, 3), D)
    for x, y, h, z in ((-14.2, 26, 41, -10.4), (-22, 24.6, 34, -11.8), (-29.6, 25.4, 37, -10.4)): m.box(s, (x, y, z), (7.6 if x != -22 else 9, h, 5), C, cracks=4, r=(0, (x + 22) * -1.1, 1.2 if x > -20 else -1), top=(.96, .96))
    for y in (13, 15.6, 33.4, 36): m.limb(s, (-10.6, y + .5, -13.6), (-33.4, y - .5, -13.6), (1.2, 1.2), (1.2, 1.2), 'rebar'); m.limb(s, (-10.6, y + .5, -13.6), (-10.4, y + .5, -7.6), (1.1, 1.1), (1.1, 1.1), 'rebar'); m.limb(s, (-33.4, y - .5, -13.6), (-33.6, y - .5, -7.6), (1.1, 1.1), (1.1, 1.1), 'rebar')
    for y in (16, 21, 26, 31): m.box(s, (-21, y, -6.6), (9, 3.6, 3), D)
    return m


def colossus():
    m = Mesh('colossus', 11); A = 'asphalt'
    m.bone('hips', (0, 68, 0)); m.bone('torso', (0, 78, 0), 'hips'); m.bone('head', (0, 116, -4), 'torso')
    m.box('hips', (0, 68, 0), (41, 11, 24), A, cracks=2, glow=-1, top=(1.06, 1.06)); m.box('hips', (0, 60.6, -2), (17, 13, 23), A, cracks=1, top=(1.3, 1)); m.box('hips', (0, 79, 0), (26, 14, 17), 'dark', veins=3)
    for i in range(3):
        for s in (-1, 1): m.box('hips', (s * (4.6 + i * .3), 76 + i * 4.4, -8.4), (8, 3.8, 3.4), A, r=(0, 0, s * 8)); m.box('hips', (s * 12.4, 76 + i * 4.4, -5), (6.6, 3.8, 5), A, r=(0, -s * 24, s * 8))
    m.box('torso', (0, 100, 1), (36, 34, 17), 'dark', veins=4); m.box('torso', (0, 98, -4), (25, 31, 12), 'fire', top=(1.1, 1))
    for i in range(4):       # 갈비뼈: 2페이즈에서 드러난다
        for s in (-1, 1): m.limb('torso', (s * 3.4, 88 + i * 6.4, -11.4), (s * 13.5, 91.4 + i * 6.4, -9.4), (3, 3), (4, 5), A)
    for s, n in ((1, 'r'), (-1, 'l')):
        b = m.bone(f'plate_{n}', (s * 24, 100, -8), 'torso'); m.box(b, (s * 14.4, 104, -10), (24, 21, 9), A, r=(0, s * 9, s * 3), cracks=4, glow=-2, top=(.92, .9), stripe=.3 if s > 0 else .6); m.box(b, (s * 13.4, 88.4, -9), (20, 11.4, 7.6), A, r=(6, s * 10, -s * 7), cracks=2, glow=-1, top=(1.1, 1))
        m.box('torso', (s * 17.6, 117, 1), (14, 10, 19), A, r=(0, 0, s * 10), cracks=1, glow=-1, stripe=.4, top=(.86, .9)); m.box('torso', (s * 22, 98, 1), (9, 24, 18), A, cracks=2, glow=-1)
    m.crystal('torso', (0, 99, -9.6), (0, .2, -1), 5, 4.6, n=6, waist=.5, mat='fire')
    for i, (y, h) in enumerate(((112, 11), (100, 11), (88, 10))):
        for s in (-1, 1): m.box('torso', (s * 10.4, y, 11), (20, h, 6), A, r=(0, -s * 5, 0), cracks=2, glow=-1)
    # 머리: 눈 틈이 있는 투구
    m.box('head', (0, 129, -5), (21, 22, 20), 'dark', top=(.9, .9), veins=2); [m.limb('head', (s * 1.6, 127, -16.2), (s * 9.4, 130.6, -14.6), (3, 1.6), (4, 1.6), 'eye', light='#8ff4f6') for s in (-1, 1)]
    for s, n in ((1, 'r'), (-1, 'l')):
        b = m.bone(f'mask_{n}', (s * 8, 128, -14), 'head'); m.box(b, (s * 6.7, 120.4, -14.6), (10.6, 11.4, 6), A, r=(0, s * 14, s * 5), top=(1.05, 1), cracks=1, glow=-1); m.box(b, (s * 6, 136, -14), (10.6, 7.6, 8), A, r=(-8, s * 6, -s * 9), cracks=1, glow=-1)
        m.box('head', (s * 10.6, 128, -4), (4.6, 23, 19), A, cracks=2, glow=-1, top=(.9, .9))
    m.box('head', (0, 141.6, -4), (18, 5, 19), A, top=(.8, .86), cracks=1); m.box('head', (0, 139, -13.4), (5, 9, 5), A, top=(.8, .8)); m.box('head', (0, 127, 7), (18, 22, 5), A, cracks=2)
    # 결정 뿔
    for s, n in ((1, 'r'), (-1, 'l')):
        b = m.bone(f'antler_{n}', (s * 15, 118, 8), 'torso'); p = [np.array(v, float) for v in ((s * 14, 114, 8), (s * 17, 129, 10), (s * 25, 143, 11), (s * 24, 160, 10))]
        for i, w in enumerate((8, 6.6, 5.4)): m.limb(b, p[i] - norm(p[i + 1] - p[i]), p[i + 1], (w, w), (w - 1.5, w - 1.5), 'crystal', facet=(i + 1) / 3, roll=20)
        for q, d, L, w in ((p[3], (0, 1, 0), 7, 2.4), (p[1], (-s * .1, 1, .1), 13, 2.3), (p[2], (s * 1, .75, 0), 13, 2.4), (p[2] * .5 + p[1] * .5, (s * 1, .3, -.2), 9, 2), (p[2] * .4 + p[3] * .6, (-s * .8, 1, 0), 9, 1.9), ((s * 11, 114, 5), (-s * .3, 1, 0), 13, 2.8), ((s * 19, 118, 4), (s * .5, 1, -.2), 14, 2.8)): m.crystal(b, q, d, L * 1.45, w * 1.3, waist=.45)
    # 오른팔: 신호등이 박힌 주먹
    a, b, h = m.bone('au_r', (28, 112, 0), 'torso'), m.bone('al_r', (41, 82, 0), 'au_r'), m.bone('hand_r', (45, 57, -3), 'al_r')
    m.box(a, (31, 108, 0), (18, 22, 20), A, r=(0, 0, 14), cracks=2, glow=-1); m.limb(a, (41, 80, 0), (34, 104, 0), (15, 15), (17, 17), A, cracks=2, glow=-2, stripe=.7)
    p = m.bone('sig_r', (41, 114, -2), 'au_r'); m.box(p, (42, 113, 0), (27, 28, 21), 'housing', r=(0, -10, 12), rust=2, top=(.94, .94)); Q = rot(0, -10, 12)
    for i, (x, y, c) in enumerate(((-6, 6.6, '#f09a2e'), (6, 6.6, '#e2513c'), (-6, -6.4, '#f2a93c'), (6, -6.4, '#e8a13a'))):
        q = np.array((-x, y, -10.8)); c0 = np.array((42, 113, 0)); m.box(p, Q @ q + c0, (10, 10, 2.4), 'dark', r=(0, -10, 12)); m.box(p, Q @ (q + (0, 0, -1)) + c0, (7.4, 7.4, 1.6), 'lens', r=(0, -10, 12), light=c); m.box(p, Q @ (q + (0, 5, -3)) + c0, (10, 1.4, 5), 'housing', r=(0, -10, 12))
    m.limb(b, (46, 58, -3), (41.4, 84, 0), (20, 20), (17, 18), A, cracks=3, glow=-2, stripe=.3); m.box(b, (54, 72, -2), (9, 26, 13), 'housing', r=(0, 0, 9), rust=2)
    for y, c in ((79, '#e2513c'), (66, '#f2a93c')): m.box(b, (55 - (79 - y) * -.14, y, -9.4), (8, 9, 2.6), 'dark', r=(0, 0, 9)); m.box(b, (55 + (79 - y) * .14, y, -10.6), (6, 6.4, 1.6), 'lens', r=(0, 0, 9), light=c)
    for x in (50, 54): m.box(b, (x, 90, 1), (2.6, 14, 2.6), 'rusty', r=(0, 0, -4))
    m.box(h, (46, 51, -4), (18, 13, 17), A, cracks=2, glow=-1)
    for i in range(4): m.box(h, (45, 42.6, -10.4 + i * 4.4), (13, 7, 4), A, r=(0, 0, 8)); m.box(h, (38.6, 45.4, -10.4 + i * 4.4), (4, 6, 3.8), A, r=(0, 0, 20))
    m.box(h, (40, 50, -12.6), (6, 10, 5), A, r=(20, 0, 20))
    # 왼팔: 철망과 결정 발톱
    a, b, h = m.bone('au_l', (-28, 112, 0), 'torso'), m.bone('al_l', (-39, 82, 0), 'au_l'), m.bone('hand_l', (-49, 54, -5), 'al_l')
    p = m.bone('sig_l', (-34, 112, 0), 'au_l'); m.box(p, (-33, 109, 0), (22, 24, 23), A, r=(0, 0, -14), cracks=3, glow=-2, top=(.86, .9)); m.limb(a, (-39, 80, 0), (-33, 104, 0), (14, 14), (15, 15), A, cracks=2, glow=-2)
    for i in range(5):
        q = np.array((-36 - i * 2.2, 116 - i * 1.3, -8 + (i % 3) * 7)); k = q + ((-1.4 if i % 2 else 1), 9 + i % 2 * 4, 0); m.limb(p, q, k, (1.7, 1.7), (1.5, 1.5), 'rebar'); m.limb(p, k, k + (-4 if i % 2 else 3.4, 2.4, 0), (1.5, 1.5), (1.4, 1.4), 'rebar')
    for y in (121, 126): m.limb(p, (-34, y, -5), (-47, y - 5, 4), (1.4, 1.4), (1.4, 1.4), 'rebar')
    m.limb(b, (-48, 57, -4), (-39.4, 82, 0), (10, 10), (13, 13), 'dark', veins=2)
    for x in (-1, 1):
        for z in (-1, 1): m.limb(b, (-48 + x * 8, 56, -4 + z * 8), (-39.6 + x * 8, 84, z * 8), (4.2, 4.2), (4.2, 4.2), 'rusty')
    for t in (0, .5, 1): c = np.array((-48, 56, -4)) * (1 - t) + np.array((-39.6, 84, 0)) * t; m.box(b, c, (21, 4, 21), 'rusty', r=(-8, 0, -17))
    for t in np.linspace(.12, .88, 6):
        c = np.array((-48, 56, -4)) * (1 - t) + np.array((-39.6, 84, 0)) * t
        if abs(t - .5) > .07: m.limb(b, c + (8, 0, -8.6), c + (-8, 0, -8.6), (.9, .9), (.9, .9), 'rebar'); m.limb(b, c + (-8.8, 2, -8), c + (-8.8, 2, 8), (.9, .9), (.9, .9), 'rebar')
    m.box(h, (-50, 51, -5), (12, 9, 13), 'rusty', r=(0, 0, -17), top=(1.3, 1.2))
    for i, (x, z) in enumerate(((-55, -9), (-54, -3), (-53, 3), (-45, -8))): q = np.array((x, 47, z), float); m.limb(h, q, q + (1.4, 6, 1), (3.4, 3.4), (4.4, 4.4), 'rusty'); m.crystal(h, q + (.6, 2, 0), (-.25 + (.6 if i == 3 else 0), -1, -.35), 17, 2.9, n=5, waist=.35)
    # 다리
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, f = m.bone(f'lu_{n}', (s * 13, 66, 0), 'hips'), m.bone(f'll_{n}', (s * 19, 40, -3), f'lu_{n}'), m.bone(f'lf_{n}', (s * 21, 12, 0), f'll_{n}')
        m.limb(a, (s * 19, 40, -3), (s * 13.6, 68, 0), (18, 19), (20, 21), A, cracks=3, glow=-2, stripe=.45); m.box(a, (s * 19, 40, 0), (13, 8, 13), 'dark', veins=1)
        m.limb(b, (s * 21, 11, 1), (s * 19.4, 40, -1), (21, 21), (17, 18), A, cracks=4, glow=-3, stripe=.45); m.box(b, (s * 19.2, 39.6, -11), (14.6, 13, 6), A, r=(8, 0, 0), cracks=1, glow=-1, stripe=.4, top=(.9, .8))
        m.box(f, (s * 21, 9, 1), (15, 6, 15), 'dark'); m.box(f, (s * 21.4, 4.6, -3), (24, 9.2, 31), A, cracks=2, glow=-1, top=(.86, .78), shift=(0, 3), stripe=.45)
    # 2페이즈에 떨어져 나와 떠다니는 껍질 조각
    for i, (par, p, s, r_) in enumerate((('au_r', (52, 98, -6), (5, 16, 12), (0, 0, 14)), ('al_r', (36, 70, -8), (5, 15, 11), (0, 20, 10)), ('au_l', (-45, 101, -4), (5, 16, 13), (0, 0, -20)), ('al_l', (-37, 66, -9), (4, 14, 9), (0, -20, -17)), ('lu_r', (24.4, 55, -6), (4, 15, 12), (0, 0, 12)), ('lu_l', (-24.4, 55, -6), (4, 15, 12), (0, 0, -12)), ('ll_r', (31, 27, -5), (4, 16, 13), (0, 0, 4)), ('ll_l', (-31, 27, -5), (4, 16, 13), (0, 0, -4)), ('torso', (25.6, 99, -9), (6, 15, 8), (0, 30, 0)), ('torso', (-25.6, 99, -9), (6, 15, 8), (0, -30, 0)))):
        b = m.bone(f'shard{i}', p, par); m.box(b, p, s, A, r=r_, cracks=1, glow=-1, top=(.9, .7))
    return m


ALL = (hound, lamp, bulwark, colossus)


def make(preview=None):
    for f in ALL:
        m = f(); W = 512 if m.name == 'colossus' else 256
        m.paint(painter, W=W)
        if preview: m.preview(f'{preview}/{m.name}.png', yaw=20 if W == 512 else 35, size=(760, 900) if W == 512 else (560, 560))
        if preview and m.name == 'bulwark': m.preview(f'{preview}/back.png', yaw=205)
        if preview and m.name == 'hound': m.preview(f'{preview}/side.png', yaw=-90)
        if m.name == 'colossus':
            m.paint(painter, '_2', 2, W)
            if preview:
                P = {'plate_r': ((0, 38, 0), (9, 0, -3)), 'plate_l': ((0, -38, 0), (-9, 0, -3)), 'mask_r': ((0, 12, 0), (2.5, 0, -1)), 'mask_l': ((0, -12, 0), (-2.5, 0, -1))}
                for i in range(10): q = np.array(m.bones[f'shard{i}'][1]); P[f'shard{i}'] = ((20, 30, 15), tuple(norm(q * (1, 0, 1)) * 9))
                m.preview(f'{preview}/colossus_2.png', pose=P, yaw=-20, size=(760, 900))
        m.export()


if __name__ == '__main__':
    import sys; make(sys.argv[1])
