"""침식 거리: 갈라진 벽 단면, 금, 솟은 결정, 떠 있는 잔해, 통제 시설물."""
from mobs import *

EMPTY = Tex(16, c='#000000', a=0)


def grow(w, h, start, heading, length, seed, fork=3):
    """한 점에서 뻗어 나가며 가늘어지는 금. (점 목록, 굵기) 가지들."""
    r = random.Random(seed); out = []

    def walk(p, a, n, thick, depth):
        pts = [p]; x, y = p; k = 0
        while k < n and -2 < x < w + 2 and -2 < y < h + 2:
            step = r.randint(4, 8); b = a + r.choice((-1, 1)) * r.uniform(.35, .95)
            x += math.cos(b) * step; y += math.sin(b) * step; pts.append((x, y)); k += step
            if depth and r.random() < .55: walk((x, y), a + r.choice((-1, 1)) * r.uniform(.7, 1.2), (n - k) * .6, max(1, thick - 1), depth - 1)
        out.append((pts, thick))
    walk(start, heading, length, fork, 2); return out


def crack_tex(name, seed, lip):
    # 아래 가운데에서 시작해 위로 퍼진다. 어두운 틈 + 한쪽에만 밝은 이 빠진 면
    t = Tex(48, 48, '#000000', 0)
    B = grow(48, 48, (24, 48), -math.pi / 2, 52, seed)
    for pts, th in B: t.d.line([(x + 1, y + 1) for x, y in pts], fill=lip, width=th)
    for pts, th in B:
        n = len(pts)
        for i in range(n - 1): t.d.line((pts[i], pts[i + 1]), fill=rgb('#121116'), width=max(1, round(th * (1 - i / n))))
    t.save(f'block/{name}')


def textures():
    # 드러난 속살: 큰 덩어리 세 톤. 덩어리마다 위는 밝고 아래는 어둡다
    t = Tex(16, c='#25242a')
    for x, y, w, h, c in ((0, 0, 7, 6, '#2d2c33'), (8, 2, 8, 7, '#292830'), (1, 8, 9, 7, '#2a2930'), (11, 10, 5, 5, '#302f37')):
        t.r(x, y, w, h, c); t.r(x, y, w, 1, lum(c, .10)); t.r(x, y + h - 1, w, 1, '#18171c')
    t.save('block/rift_rock')
    t = Tex(16, c='#0c0a13'); t.r(2, 3, 8, 4, '#110e1b'); t.r(7, 10, 7, 3, '#0f0c18'); t.save('block/rift_void')
    e = Tex(16, c='#000000', a=0)
    e.d.line([(3, 0), (3, 4), (7, 7), (6, 11), (10, 15)], fill=rgb(FIRE[0]), width=4); e.d.line([(7, 7), (12, 5), (15, 5)], fill=rgb(FIRE[0]), width=3)
    e.d.line([(3, 0), (3, 4), (7, 7), (6, 11), (10, 15)], fill=rgb(FIRE[2]), width=2); e.d.line([(7, 7), (12, 5), (15, 5)], fill=rgb(FIRE[1])); e.save('block/rift_vein')
    t = Tex(16, c=FIRE[1]); t.r(0, 0, 16, 5, FIRE[2]); t.r(5, 9, 8, 4, FIRE[3]); t.save('block/m_ember')
    for i, s in enumerate((5, 14, 23)): crack_tex(f'crack_{i}', s, rgb('#bdb8ae', 170)); crack_tex(f'crack_f{i}', s, rgb('#5b5f67', 200))
    # 통제 가림막
    t = Tex(48, 32, '#e0a526')
    for x in range(-8, 56, 12): t.poly([(x, 8), (x + 6, 8), (x, 0), (x - 6, 0)], '#26262a'); t.poly([(x, 32), (x + 6, 32), (x, 24), (x - 6, 24)], '#26262a')
    t.r(0, 8, 48, 16, '#e9e6dc'); t.text('출입 통제', 24, 16, font('Galmuri9', 10), '#a92f28'); t.save('block/barricade')


def chunk(m, x, y, z, s, a, tex='m_concrete'):
    m.box(x - s, y, z - s * .8, x + s, y + s * 1.3, z + s * .8, tex, R=ry(a) @ rz(a % 23 - 11), o=(x, y + s * .6, z))


def props_():
    t = Tex(16, c='#40444a'); t.r(0, 0, 9, 7, '#474b52'); t.r(8, 8, 8, 8, '#4a4e55'); t.r(0, 0, 9, 1, '#5d6169'); t.r(8, 8, 8, 1, '#5d6169')
    t.d.line([(0, 8), (5, 7), (9, 8), (9, 3), (12, 0)], fill=rgb('#15151a')); t.d.line([(9, 8), (7, 12), (8, 15)], fill=rgb('#15151a')); t.d.line([(9, 7), (15, 6)], fill=rgb('#15151a')); t.save('block/asphalt_broken')
    cube('asphalt_broken', '깨진 노면', tex='rift_rock', top='asphalt_broken', h=14)
    cube('rift_rock', '드러난 암반'); cube('rift_void', '균열 속')
    m = Model('rift_rock'); m.box(0, 0, 0, 16, 16, 16, 'rift_rock'); m.box(-.03, -.03, -.03, 16.03, 16.03, 16.03, 'rift_vein', emit=15, fit=True); prop('rift_ember', '달아오른 암반', m, light=7)
    # 부서진 벽 단면. 왼쪽 단면은 보는 사람의 왼쪽(+x)이 남는다
    for tone, wall in (('plaster', 'plaster'), ('dark', 'rift_rock')):
        for i, L in enumerate(((6, 8, 12, 13), (13, 11, 8, 6), (9, 10, 7, 8))):
            for side in 'lr':
                m = Model(wall)
                for k, w in enumerate(L):
                    x0, x1 = (16 - w, 16) if side == 'l' else (0, w)
                    m.box(x0, k * 4, 0, x1, k * 4 + 4, 5, 'rift_rock', over={'north': wall}); q = max(2, w - 3); a0, a1 = (16 - q, 16) if side == 'l' else (0, q)
                    m.box(a0, k * 4, 5, a1, k * 4 + 4, 16, 'rift_rock')
                    if i == 1:       # 셋 중 하나는 안쪽 모서리가 달아올라 있다
                        e = (x0 - .5, x0) if side == 'l' else (x1, x1 + .5); m.box(e[0], k * 4, .6, e[1], k * 4 + 4, 2.4, 'm_ember', emit=15)
                prop(f'rim_{tone}_{side}{i}', '부서진 벽', m, [(16 - 9, 0, 0, 16, 16, 16) if side == 'l' else (0, 0, 0, 9, 16, 16)])
    for i in range(3):
        for side, uv in (('l', None), ('r', None)):
            m = Model('rift_rock'); m.ambient = False
            # 벽의 금: 균열에서 바깥으로(왼쪽 단면이면 보는 사람의 왼쪽으로) 눕힌다
            m.box(-16, -16, 15.9, 32, 32, 15.9, f'crack_{i}', R=rz(-90 if side == 'l' else 90), o=(8, 8, 15.9), fit=True, faces=('north',)); prop(f'crack_wall_{side}{i}', '벽의 금', m, [], solid=False)
        for n, y in (('road', -1.9), ('walk', .08)):
            m = Model('rift_rock'); m.ambient = False; m.box(-16, y, -16, 32, y, 32, f'crack_f{i}', fit=True, faces=('up',)); prop(f'crack_{n}{i}', '바닥의 금', m, [], solid=False)
    # 들린 아스팔트 판
    m = Model('asphalt'); m.box(-4, -2.5, 1, 15, .5, 14, 'asphalt', over={'north': 'rift_rock', 'south': 'rift_rock', 'east': 'rift_rock', 'west': 'rift_rock'}, R=rz(17) @ rx(6), o=(8, -2, 8)); chunk(m, 14, -2, 4, 1.8, 30, 'asphalt'); prop('slab_a', '들린 노면', m, [(1, 0, 1, 15, 3, 14)], solid=False)
    m = Model('asphalt'); m.box(1, -3, -3, 15, 0, 12, 'asphalt', over={f: 'rift_rock' for f in ('north', 'south', 'east', 'west')}, R=rx(-21) @ rz(-5), o=(8, -2, 5)); m.box(5, -2, 11, 13, .4, 17, 'asphalt', R=ry(24) @ rz(9)); prop('slab_b', '들린 노면', m, [(1, 0, 1, 15, 3, 14)], solid=False)
    m = Model('m_concrete')
    for a in ((4, 0, 5, 3.6, 12), (11, 0, 9, 4.4, 50), (5, 0, 12, 2.6, 80), (8, 4.6, 8, 2.8, 33), (13, 0, 3, 2, 66)): chunk(m, *a, 'concrete')
    for x, a in ((6, 25), (10, -35)): m.box(x, 3, 7, x + .7, 14, 7.7, 'm_wood', R=rz(a))
    prop('rubble', '무너진 콘크리트', m, [(1, 0, 1, 15, 7, 15)])
    m = Model('m_concrete')
    for a in ((3, 0, 4, 1.8, 20), (10, 0, 6, 2.5, 70), (6, 0, 12, 2.1, 44), (13, 0, 12, 1.5, 10)): chunk(m, *a, 'concrete')
    prop('rubble_low', '콘크리트 조각', m, [(1, 0, 1, 15, 3, 15)], solid=False)
    m = Model('m_yellow'); m.box(-14, 4, 7.4, 30, 15, 8.6, 'm_yellow', over={'north': 'barricade', 'south': 'barricade'}, fit=True)
    for x in (-11, 25):
        for a in (16, -16): m.box(x, -2, 7.4, x + 1.6, 16, 8.6, 'm_dark', R=rx(a), o=(8, 15, 8))
    prop('barricade', '통제 가림막', m, [(-14, 0, 5, 30, 15, 11)])
    m = Model('m_red'); m.box(3.4, -2, 3.4, 12.6, -.8, 12.6, 'm_dark')
    for y, s in ((-.8, 3), (2, 2.5), (4.8, 2), (7.6, 1.4)): m.oct(8, 8, s, y, y + 2.8, 'm_white' if y in (2, 7.6) else 'm_red')
    prop('cone', '안전 고깔', m, [(5, 0, 5, 11, 9, 11)], solid=False)


# ---- 메시: 결정과 떠 있는 잔해 (원점은 블록 바닥 가운데, 앞은 -z) ----
def crystals(name, seed, base, L):
    m = Mesh(name, seed); m.bone('root', (0, 0, 0))
    for off, d, n, r in L: m.crystal('root', np.array(base) + off, d, n, r, n=6, waist=.72, bulge=1.02, twist=seed + n * .1)
    return m


def debris():
    m = Mesh('rift_debris', 31); r = random.Random(4)
    for i, (x, y, z, s) in enumerate(((-30, 6, 0, 9), (14, 34, 6, 13), (-52, 40, -4, 7), (-14, 66, 4, 10), (38, 78, 0, 6), (-66, 74, 8, 5), (20, 104, -6, 7), (-34, 104, 0, 4))):
        n = m.bone(f'c{i}', (x, y, z)); a = r.uniform(0, 90)
        m.box(n, (x, y, z), (s * 2, s * 1.7, s * 1.8), 'concrete', r=(a * .4, a, 18), top=(.86, .9), cracks=1)
        if s > 6: m.box(n, (x + s * .7, y - s * .5, z), (s, s * .9, s), 'concrete', r=(20, a + 30, 0))
    for i, (x, y, z) in enumerate(((-8, 18, -8), (30, 54, -6), (-44, 60, 2), (6, 88, 0), (52, 40, 4))):
        n = m.bone(f'k{i}', (x, y, z)); m.crystal(n, (x, y - 5, z), (.2, 1, .1), 11, 2.8, n=5)
    for i in range(12):
        p = (r.uniform(-60, 50), 0, r.uniform(-14, 14)); n = m.bone(f'm{i}', p); m.box(n, p, (1.6, 1.6, 1.6), 'eye', light=CY[3] if i % 4 else FIRE[2])
    return m


def meshes():
    W = (0, 0, 8)
    return [
        crystals('crystal_wall', 1, W, [((0, 0, 0), (.05, .86, -.62), 70, 9.5), ((9, 0, 0), (.5, .72, -.6), 50, 7), ((-9, 2, 0), (-.55, .62, -.6), 44, 6.5), ((3, -7, 0), (.35, .2, -.9), 30, 5.5), ((-6, -8, 0), (-.4, .05, -.9), 24, 4.5), ((14, -4, 0), (.85, .3, -.5), 26, 4)]),
        crystals('crystal_ground', 2, (0, -3, 0), [((0, 0, 0), (-.12, 1, .05), 58, 9), ((10, 0, 2), (.42, 1, .05), 42, 7), ((-10, 0, 0), (-.6, 1, -.1), 34, 6), ((4, 0, -8), (.2, 1, -.55), 30, 5.5), ((-5, 0, 9), (-.25, 1, .5), 26, 5), ((15, 0, -4), (.95, .8, -.3), 20, 4)]),
        crystals('crystal_crown', 3, (0, -6, 0), [((0, 0, 0), (.16, 1, 0), 116, 14), ((-15, 0, -2), (-.3, 1, -.12), 80, 10.5), ((16, 0, 2), (.55, 1, .1), 62, 9), ((-4, 0, -13), (-.1, 1, -.5), 54, 8), ((-26, 0, 2), (-.8, .9, 0), 42, 7), ((8, 0, 13), (.3, 1, .6), 40, 7)]),
        crystals('crystal_small', 4, (0, -2, 0), [((0, 0, 0), (.1, 1, -.1), 24, 4.4), ((5, 0, 1), (.6, 1, 0), 16, 3.4), ((-5, 0, -1), (-.6, 1, -.2), 13, 3)]),
        debris()]


def make(preview=None):
    textures(); props_()
    for m in meshes():
        m.paint(painter, W=512 if m.name == 'crystal_crown' else 256); m.export()
        if preview: m.preview(f'{preview}/{m.name}.png')
    # 떨어진 장비: 작은 결정과 같은 모양에 등급 색만 입힌다 (gear/Grade.java 와 같은 순서)
    for i, c in enumerate(('#C3CBD1', '#7FC98F', '#5AA9F0', '#B58CF2', '#F0A848')):
        for end in ('', '_glow'):
            a = np.asarray(Image.open(f'{ASSETS}/textures/mob/crystal_small{end}.png').convert('RGBA')).astype(float); l = (a[..., :3] @ [.3, .59, .11]) / 255
            base = np.array(rgb(c)[:3], float); k = np.clip(l / .72, 0, 1)[..., None]; hi = np.clip((l - .72) / .28, 0, 1)[..., None]
            out = base * (.35 + .65 * k); out = out + (255 - out) * hi * .8
            Image.fromarray(np.dstack([out, a[..., 3]]).astype('uint8')).save(f'{ASSETS}/textures/mob/loot_{i}{end}.png')
    names = {'crystal_wall': ('벽을 뚫은 결정', []), 'crystal_ground': ('솟은 결정', [(1, 0, 1, 15, 16, 15)]), 'crystal_crown': ('거대 결정', [(0, 0, 0, 16, 16, 16)]), 'crystal_small': ('어린 결정', []), 'rift_debris': ('떠 있는 잔해', [])}
    icon = Tex(16, c='#000000', a=0); icon.poly([(8, 0), (12, 6), (10, 15), (6, 15), (4, 6)], CY[2]); icon.poly([(8, 0), (8, 15), (6, 15), (4, 6)], CY[3]); icon.save('item/crystal')
    save_json(f'{ASSETS}/models/item/crystal.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'rift:item/crystal'}})
    for n, (ko, shape) in names.items():
        prop(n, ko, Model('rift_rock'), shape, light=0 if n == 'rift_debris' else 9 if n == 'crystal_small' else 13, solid=bool(shape)); blocks[n]['mesh'] = True; item_def(n, 'rift:item/crystal')


if __name__ == '__main__':
    import sys; make(sys.argv[1])
