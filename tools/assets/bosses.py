"""백화점의 '지배인'. 마네킹 진열대와 에스컬레이터를 뜯어 입은 해골이고, 떨어진 샹들리에를 쓰고 다닌다."""
from mesh import *
import mobs, ruinmobs
from mobs import CY, FIRE, Pen, cluster, crack
from ruinmobs import OR, disc, chain

STEEL = {'plate': '#a3abb0', 'plate_d': '#767e85', 'joint': '#2a2d33', 'bronze': '#b07a3d'}
BONE = '#cfcbc0'


def keeper(mat, w, h, r, phase, text=None, **o):
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d, e = Pen(b), Pen(g)
    if mat == 'name':      # 몸에 박힌 간판
        s, c, back = text; d.rectangle((0, 0, w, h), fill=rgb(back)); F = font('Galmuri14', 15); t = Image.new('1', (w, h)); q = F.getbbox(s); ImageDraw.Draw(t).text((round((w - q[0] - q[2]) / 2), round((h - q[1] - q[3]) / 2)), s, 1, font=F)
        for z in (b, g): z.paste(Image.new('RGBA', (w, h), rgb(c)), (0, 0), t)
        d.line([(0, 0), (w - 1, 0), (w - 1, h - 1), (0, h - 1), (0, 0)], fill=rgb('#4b5359'), width=2)
        return b, g
    if mat == 'step':      # 에스컬레이터 단: 세로 홈이 난 발판
        c = '#6a5230'; d.rectangle((0, 0, w, h), fill=rgb('#3a2f20')); [d.rectangle((x, 1, x + 1, h - 2), fill=rgb(c)) for x in range(1, w, 3)]; d.rectangle((0, 0, w, 0), fill=rgb('#c59a4e')); return b, g
    if mat == 'skull':      # 얼굴
        c = BONE; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, 0, w, 1), fill=rgb(lum(c, .3))); d.rectangle((0, h - 4, w, h), fill=rgb(lum(c, -.16))); dark = '#16130f'
        for s in (0, 1):
            x = w // 2 - 9 if s == 0 else w // 2 + 2; d.rectangle((x, h // 2 - 4, x + 6, h // 2 + 2), fill=rgb(dark)); d.rectangle((x + (0 if s else 5), h // 2 - 5, x + (1 if s else 6), h // 2 - 5), fill=rgb(c)); d.rectangle((x, h // 2 - 5, x + 6, h // 2 - 5), fill=rgb(lum(c, -.3)))
            for z in (d, e): z.rectangle((x + 1, h // 2 - 3, x + 5, h // 2 + 1), fill=rgb(OR[1])); z.rectangle((x + 2, h // 2 - 2, x + 4, h // 2), fill=rgb(OR[3]))
        d.polygon([(w // 2 - 2, h - 6), (w // 2, h - 10), (w // 2 + 1, h - 6)], fill=rgb(dark)); q = [(w * 2 // 3, 0), (w * 2 // 3 - 2, 3), (w * 2 // 3 + 1, 5), (w * 2 // 3 - 1, 8)]; d.line(q, fill=rgb(lum(c, -.6))); d.line([(w * 2 // 3 + 1, 5), (w * 2 // 3 + 4, 6)], fill=rgb(lum(c, -.6)))
        return b, g
    if mat == 'bone':
        c = BONE; d.rectangle((0, 0, w, h), fill=rgb(c)); d.rectangle((0, h * 2 // 3, w, h), fill=rgb(lum(c, -.12))); cluster(d, w, h, rgb(lum(c, -.08)), r, max(1, w * h // 200)); d.rectangle((0, 0, w, 0), fill=rgb(lum(c, .3))); d.rectangle((0, h - 1, w, h), fill=rgb(lum(c, -.4)))
        if w * h > 150: d.line(crack(w, h, r), fill=rgb(lum(c, -.55)))
        return b, g
    if mat == 'joint' and o.get('hot'): mat = 'furnace'
    keep = dict(ruinmobs.M); ruinmobs.M.update(STEEL)
    try: return ruinmobs.machine(mat, w, h, r, phase, **o)
    finally: ruinmobs.M.update(keep)


def ring(m, bone, c, R, h, t, mat, n=16, tilt=0):
    """가운데가 빈 고리."""
    c = np.array(c, float); T = rot(x=tilt); q = lambda a, r, y: c + T @ np.array((math.sin(a) * r, y, math.cos(a) * r))
    for i in range(n):
        a, b = math.tau * i / n, math.tau * (i + 1) / n
        m.quad(bone, (q(a, R + t, h / 2), q(a, R + t, -h / 2), q(b, R + t, -h / 2), q(b, R + t, h / 2)), mat); m.quad(bone, (q(b, R, h / 2), q(b, R, -h / 2), q(a, R, -h / 2), q(a, R, h / 2)), mat)
        m.quad(bone, (q(a, R, h / 2), q(a, R + t, h / 2), q(b, R + t, h / 2), q(b, R, h / 2)), mat); m.quad(bone, (q(a, R + t, -h / 2), q(a, R, -h / 2), q(b, R, -h / 2), q(b, R + t, -h / 2)), mat)


def manager():
    m = Mesh('manager', 83); P, D = 'plate', 'plate_d'
    m.bone('hips', (0, 62, 0)); m.bone('torso', (0, 68, 0), 'hips'); m.bone('head', (0, 106, -12), 'torso'); m.bone('jaw', (0, 107, -14), 'head'); m.bone('crown', (0, 132, -18), 'head'); m.bone('core', (0, 88, -12), 'torso')
    # 골반: 가운데 판과 벌어진 옆판
    m.box('hips', (0, 62, 0), (22, 11, 18), P, top=(1.25, 1.05)); m.box('hips', (0, 54, -3), (12, 10, 12), P, top=(1.5, 1.2)); m.box('hips', (0, 62, 0), (34, 7, 14), D)
    for s in (-1, 1): m.box('hips', (s * 14, 63, -7), (12, 8, 8), P, r=(0, 0, -s * 16), top=(1.1, .9))
    # 허리: 달아오른 갈비와 등뼈
    for i in range(4): m.box('hips' if i == 0 else 'torso', (0, 69 + i * 5.4, -1), (12 + i * 1.6, 3.8, 11), 'joint'); m.box('hips' if i == 0 else 'torso', (0, 69 + i * 5.4, -6.9), (7 + i * 1.6, 2.6, 2), 'furnace')
    m.box('torso', (0, 97, 3), (40, 26, 22), D, top=(1.18, .96)); m.box('torso', (0, 96, -7), (34, 22, 8), 'joint')
    for i in range(3):
        for s in (-1, 1): m.limb('torso', (s * 4, 76 + i * 5, -12.6), (s * (17 + i * 1.6), 80 + i * 5.4, -8), (4, 3), (4.4, 4), P if i < 2 else D); m.limb('torso', (s * 4, 78.6 + i * 5, -12), (s * 15, 82.6 + i * 5.2, -8.8), (2.4, 1.8), (2.4, 1.8), 'furnace')
    m.box('core', (0, 91, -13.6), (7, 13, 4), 'furnace', top=(1.2, 1)); m.box('core', (0, 99, -13), (10, 3, 5), 'bronze')
    # 간판 두 장이 가슴판이 되었다
    for x, y, w, h, z, t in ((17.5, 97.6, 27, 13, -12, ('새마루', '#7fe9ee', '#1b2b33')), (-16, 96, 20, 16, 11, ('4층', '#ffb061', '#2b211b'))):
        m.box('torso', (x, y, -15), (w, h, 4), D, r=(-8, 10 if x > 0 else -12, z), over={'front': dict(mat='name', text=t, size=(w * 2, h * 2))}, rivets=False)
    for s in (-1, 1):
        m.box('torso', (s * 17, 112, 1), (19, 8, 24), P, r=(0, 0, -s * 12), top=(.86, .9)); m.box('torso', (s * 18, 92, -4), (9, 16, 18), P, r=(0, 0, s * 12), top=(1.1, 1)); m.box('torso', (s * 12, 100, 15.6), (17, 22, 5), P, top=(1, .8)); m.box('torso', (s * 9, 114, -3), (5, 14, 5), 'joint', r=(18, 0, s * 8))
    for i in range(5): m.box('torso', (0, 74 + i * 8.4, 15 + (i > 2) * 2.4), (7, 6, 4.6), D, over={'back': dict(mat='spine')})
    # 머리뼈
    m.limb('head', (0, 104, -6), (0, 114, -13), (11, 10), (12, 11), 'joint'); m.box('head', (0, 124, -19), (25, 20, 24), 'bone', over={'front': dict(mat='skull')}, top=(.86, .86)); m.box('head', (0, 135, -18), (17, 4, 17), 'bone', top=(.8, .8))
    m.box('head', (0, 112.6, -23), (18, 5, 14), 'bone', top=(1.1, 1.05))
    for s in (-1, 1): m.box('head', (s * 10.4, 116.4, -24), (5, 6, 12), 'bone', r=(0, 0, s * 12)); m.box('jaw', (s * 9.4, 107.4, -18), (3.4, 11, 9), 'bone', r=(14, 0, 0))
    m.box('jaw', (0, 102, -24), (20, 5, 13), 'bone', top=(1.06, 1))
    for i in range(6): x = -7.4 + i * 2.96; m.box('head', (x, 109, -29.2), (2.4, 4.4, 1.8), 'tooth'); m.box('jaw', (x, 105.6, -29.2), (2.4, 3.8, 1.8), 'tooth')
    # 샹들리에 왕관
    c = (0, 142, -18); ring(m, 'crown', c, 15.4, 2.6, 2.2, 'bronze'); ring(m, 'crown', (0, 139.4, -18), 8, 1.8, 1.6, 'bronze', 10)
    for i in range(8):
        a = math.tau * i / 8 + .2; u = np.array((math.sin(a), 0, math.cos(a))); q = np.array(c) + u * 17.4
        m.limb('crown', np.array(c) + u * 8.6 - (0, 2.4, 0), q, (1.6, 1.6), (1.6, 1.6), 'bronze'); m.box('crown', q + (0, 2, 0), (3, 2, 3), 'bronze'); m.crystal('crown', q + (0, 2.8, 0), (u[0] * .1, 1, u[2] * .1), 8.5, 1.9, n=4); m.crystal('crown', q - (0, 1.4, 0), (0, -1, 0), 6.5, 1.5, n=4)
    m.crystal('crown', (0, 136, -18), (0, 1, 0), 32, 5.4, n=6, waist=.62)
    for dx, dz, L in ((.28, .1, 20), (-.3, .05, 22), (.05, -.3, 17), (-.05, .32, 18)): m.crystal('crown', (dx * 14, 137, -18 + dz * 14), (dx, 1, dz), L, 3.2, n=5)
    for s, n in ((1, 'r'), (-1, 'l')):
        a, b, h = m.bone(f'au_{n}', (s * 27, 108, 2), 'torso'), m.bone(f'al_{n}', (s * 42, 82, 0), f'au_{n}'), m.bone(f'hand_{n}', (s * 48, 44, -6), f'al_{n}')
        # 어깨: 둥근 관절과 덮개 두 겹, 위로 자란 결정
        disc(m, a, (s * 31, 105, -13), 8, 6, 'bronze', 'z'); disc(m, a, (s * 31, 105, -16.4), 5, 3, D, 'z'); m.box(a, (s * 34, 111, 2), (25, 17, 30), P, r=(0, 0, -s * 14), top=(.78, .84)); m.box(a, (s * 41, 103, 2), (16, 15, 26), P, r=(0, 0, -s * 22), top=(.9, .9)); m.box(a, (s * 33, 103, 2), (18, 16, 20), 'joint')
        for x, z, dx, dz, L, w in ((33, 2, .1, .1, 23, 4.6), (40, -4, .6, -.2, 16, 3.6), (27, 7, -.25, .4, 14, 3.2), (43, 8, .8, .4, 13, 3)) if s > 0 else ((34, 3, .25, .1, 17, 4), (41, -3, .75, -.1, 13, 3.2), (29, 8, -.1, .5, 12, 3)): m.crystal(a, (s * x, 117 - (x > 38) * 5, z), (s * dx, 1, dz), L, w, n=5)
        m.limb(a, (s * 42, 82, 0), (s * 36, 102, 1), (10, 11), (12, 13), 'joint'); m.limb(a, (s * 41.6, 87, -1), (s * 38, 99, 0), (14, 15), (16, 17), P)
        disc(m, b, (s * 42, 82, 0), 8, 17, 'bronze'); disc(m, b, (s * 42, 82, 0), 4.6, 19, D)
        # 팔뚝: 에스컬레이터 한 토막
        p, q = np.array((s * 47.4, 50, -5.4)), np.array((s * 43, 80, -.8)); m.limb(b, p, q, (11, 9), (11, 10), 'joint')
        for i in range(7): t = (i + .4) / 7; c0 = p * (1 - t) + q * t; m.box(b, c0 + (0, 0, -6.4), (13, 3.2, 4.6), 'step', r=(8, 0, s * 8)); m.box(b, c0 + (s * 6.6, 0, 0), (3.4, 3, 11), 'step', r=(8, 0, s * 8))
        for k in (-1, 1): m.limb(b, p + (k * 8.4, -1, -3), q + (k * 8.4, 2, -3), (2.8, 12), (2.8, 12), P); m.limb(b, p + (k * 8.4, 0, -9.8), q + (k * 8.4, 1, -9.8), (3.4, 2.4), (3.4, 2.4), D)
        m.limb(b, p + (0, 0, 7), q + (0, 0, 7), (17, 4), (17, 4), P); m.box(b, p + (0, -2, -3), (22, 5.4, 18), 'bronze', r=(8, 0, s * 8))
        for x, y, z, dx, L, w in ((54, 64, 2, 1, 20, 4), (53, 56, 4, 1.3, 14, 3.2), (52, 73, 3, .9, 13, 3)): m.crystal(b, (s * x, y, z), (s * dx, .9, .25), L, w, n=5)
        # 손: 손등과 두 마디 손가락
        m.box(h, (s * 49, 38, -7), (18, 14, 14), P, top=(1.02, 1.04), r=(8, 0, 0)); m.box(h, (s * 49, 32, -13.4), (19, 4, 4), 'bronze')
        for i in range(4): x = s * 49 + (i - 1.5) * 4.9; m.limb(h, (x, 22, -15), (x, 33, -12), (4, 4.6), (4.4, 5), D); m.limb(h, (x, 13, -11), (x, 22.6, -15), (3.4, 3.6), (4.2, 4.6), P)
        m.limb(h, (s * 36, 28, -10), (s * 41, 37, -8), (4, 4.4), (5.4, 5.6), D); m.limb(h, (s * 36, 20, -13), (s * 36, 28.6, -10), (3.4, 3.6), (4.2, 4.6), P)
        # 결정 손톱: 내려칠 때만 자란다
        k = m.bone(f'nail_{n}', (s * 49, 15, -12), h)
        for i in range(4): x = s * 49 + (i - 1.5) * 4.9; m.crystal(k, (x, 15, -11.4), (s * .05 * (i - 1.5), -1, .12), 17 - abs(i - 1.5) * 2, 2.6, n=5)
        # 다리
        u, l, f = m.bone(f'lu_{n}', (s * 14, 58, 0), 'hips'), m.bone(f'll_{n}', (s * 20, 32, -4), f'lu_{n}'), m.bone(f'lf_{n}', (s * 22, 8, 2), f'll_{n}')
        disc(m, u, (s * 19, 57, 0), 8, 9, 'bronze'); m.limb(u, (s * 20, 32, -4), (s * 15, 58, 0), (10, 10), (12, 12), 'joint'); m.limb(u, (s * 20.4, 36, -5), (s * 17, 55, -2), (16, 15), (17, 17), P); disc(m, l, (s * 20, 32, -4), 6.6, 19, 'bronze'); m.box(l, (s * 20, 33, -11), (14, 11, 6), P, r=(8, 0, 0), top=(.86, .8))
        m.limb(l, (s * 22, 8, 2), (s * 20, 32, -3), (9, 9), (10, 10), 'joint'); m.limb(l, (s * 22, 11, 0), (s * 20.6, 27, -4), (17, 16), (14, 13), P); m.crystal(u, (s * 25, 47, 2), (s * 1, .7, .2), 11, 2.6, n=5)
        disc(m, l, (s * 22, 9, 2), 5, 18, 'bronze'); m.box(f, (s * 22, 5.4, 0), (17, 9, 18), P, top=(.8, .76)); m.box(f, (s * 22, 3, 11), (12, 6, 8), D, top=(.8, .6))
        for k in (-1, 0, 1): m.box(f, (s * 22 + k * 6.4, 3.2, -13), (5.6, 6.4, 11), D if k else P, top=(.8, .5), shift=(0, 2))
        # 어깨에서 갈비로, 골반에서 허벅지로 늘어진 결정 사슬
        chain(m, 'torso', (s * 29, 99, -12), (s * 8, 84, -14), 12, 12); chain(m, 'torso', (s * 30, 98, 14), (s * 8, 80, 14), 12, 10); chain(m, 'hips', (s * 15, 59, -12), (s * 4, 52, -10), 10, 7)
    # 턱이 가슴의 간판을 가리지 않게 머리를 통째로 올린다
    for f in m.faces:
        if f['bone'] in ('head', 'jaw', 'crown'): f['p'] = [v + (0, 5, -2) for v in f['p']]
    for n in ('head', 'jaw', 'crown'): m.bones[n] = (m.bones[n][0], m.bones[n][1] + (0, 5, -2))
    return m


def lamp():
    """행사장 천장에서 떨어지는 작은 샹들리에."""
    m = Mesh('chandelier', 5); m.bone('root', (0, 0, 0)); b = 'root'; m.limb(b, (0, 8, 0), (0, 22, 0), (2, 2), (2, 2), 'bronze'); ring(m, b, (0, 6, 0), 13, 2.6, 2.2, 'bronze', 12); m.crystal(b, (0, 9, 0), (0, -1, 0), 21, 4.6, n=6, waist=.4)
    for i in range(6):
        a = math.tau * i / 6; u = np.array((math.sin(a), 0, math.cos(a))); m.limb(b, (0, 15, 0), u * 13 + (0, 7, 0), (1.5, 1.5), (1.5, 1.5), 'bronze'); m.crystal(b, u * 14 + (0, 5, 0), (0, -1, 0), 11, 2.2, n=5); m.crystal(b, u * 14 + (0, 8, 0), (0, 1, 0), 6, 1.6, n=4)
    return m


def make(preview=None):
    m = lamp(); m.paint(keeper, W=256); m.export()
    if preview: m.preview(f'{preview}/chandelier.png', size=(360, 360))
    m = manager(); m.paint(keeper, W=512)
    if preview:
        for k, y, p in (('', 25, {}), ('_b', 205, {}), ('_face', -8, {'jaw': ((-16, 0, 0), (0, 0, 0))})): m.preview(f'{preview}/manager{k}.png', yaw=y, size=(620, 720), pose=p)
    m.paint(keeper, '_2', 2, 512)
    if preview: m.preview(f'{preview}/manager_2.png', yaw=-30, size=(620, 720))
    m.export()


if __name__ == '__main__':
    import sys; make(sys.argv[1])
