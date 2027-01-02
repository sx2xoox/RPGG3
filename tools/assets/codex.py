"""도감: 물고기 모델, 표본을 비추는 바닥, 아이콘."""
import os, math, random
import numpy as np
from PIL import Image
from kit import *
from mesh import Mesh
from hud import V
import kit

# 몸통: (앞에서부터의 자리, 높이, 폭, 가운데 높이). 단위는 1/16 블록
def body(k, tall, wide, hump=.35):
    prof = ((0, .18, .25), (.06, .5, .6), (.16, .82, .92), (hump, 1, 1), (.56, .84, .8), (.74, .52, .46), (.88, .28, .2), (1, .24, .12))
    return [(z * k, h * tall, w * wide) for z, h, w in prof]

FISH = dict(
    minnow=dict(k=15, tall=3.4, wide=2, back='#7c8a72', side='#c8cfc4', belly='#eceee6', stripe='#5c7f8c', fin='#b8b59a'),
    crucian=dict(k=17, tall=8, wide=3.6, back='#6b6a3c', side='#a89a58', belly='#d9cd98', fin='#8a7c48', hump=.4),
    barbel=dict(k=22, tall=5, wide=3.4, back='#5f6c70', side='#a9b4b4', belly='#e4e6de', fin='#c08a62', barb=1),
    mullet=dict(k=23, tall=5.2, wide=3.6, back='#3f5564', side='#9fb0b8', belly='#eef0ec', fin='#7c8c94', stripe='#61757f'),
    carp=dict(k=24, tall=8, wide=4.6, back='#5b4a26', side='#a88238', belly='#dcc078', fin='#9a5c30', barb=1, hump=.38),
    catfish=dict(k=26, tall=5.6, wide=6, back='#2f322c', side='#4c4f42', belly='#a8a48c', fin='#3a3c34', barb=3, flat=True),
    eel=dict(k=34, tall=2.8, wide=2.5, back='#2c3528', side='#48533c', belly='#c8c29c', fin='#39442f', eel=True),
    perch=dict(k=20, tall=7, wide=3.8, back='#6a5a2c', side='#b09444', belly='#e0d2a0', fin='#7a6430', spots='#3c3018', spiny=True),
    glow=dict(k=27, tall=8.4, wide=4.8, back='#1c3a48', side='#2e6a78', belly='#a8dce0', fin='#58d8e4', barb=1, glow=True, hump=.38),
    giant=dict(k=40, tall=9.4, wide=10.4, back='#23261f', side='#3d4036', belly='#918c74', fin='#2c2e27', barb=3, flat=True, scar=True))


def fish(name, k, tall, wide, back, side, belly, fin, stripe=None, spots=None, barb=0, hump=.35, flat=False, eel=False, spiny=False, glow=False, scar=False):
    m = Mesh(f'fish_{name}', seed=len(name) * 31); m.look = dict(back=back, side=side, belly=belly, fin=fin, stripe=stripe, spots=spots, glow=glow, scar=scar)
    P = body(k, tall, wide, hump)
    if flat: P = [(z, h * (1.05 - .3 * z / k), w * (1.5 if z < k * .12 else 1.1 if z < k * .3 else .8)) for z, h, w in P]
    if eel: P = [(z, tall * max(.3, min(1, .55 + z / k * 5) * (1 - .6 * max(0, z / k - .6) / .4)), wide * max(.15, min(1, .6 + z / k * 5) * (1 - .8 * max(0, z / k - .6) / .4))) for z in np.linspace(0, k, 13)]
    cy = tall * .5 + 6
    bend = lambda z: (math.sin(z / k * 5.4) * 3.2 if eel else 0)
    ring = lambda z, h, w: [(bend(z) + x * w / 2, cy + y * h / 2, z - k / 2) for x, y in ((0, 1), (.62, .7), (1, .08), (.66, -.66), (0, -1), (-.66, -.66), (-1, .08), (-.62, .7))]
    last = None; names = ['body', 'rear']; m.bone('body', (0, cy, 0)); m.bone('rear', (bend(k * .56), cy, k * .06), 'body'); m.bone('tail', (bend(k * .88), cy, k * .38), 'rear')
    mats = ['back', 'side', 'side', 'belly', 'belly', 'side', 'side', 'back']
    for i, (z, h, w) in enumerate(P):
        R = ring(z, h, w); bone = 'body' if z <= k * .57 else 'rear' if z <= k * .89 else 'tail'
        if last is None:
            for a in range(8): m.quad(bone, (R[a], R[(a + 1) % 8], (bend(0), cy - .2, -k / 2 - .3), (bend(0), cy - .2, -k / 2 - .3)), mats[a], part=-1, size=(max(2, int(w)), 2))
        else:
            dz = abs(z - last[0])
            for a in range(8):
                A, B = last[1][a], last[1][(a + 1) % 8]; C, D = R[(a + 1) % 8], R[a]
                m.quad(bone, (D, A, B, C), mats[a], part=i, upper=a in (0, 1, 6, 7), size=(max(2, int(dz * 2)), max(2, int(np.linalg.norm(np.subtract(A, B)) * 2))))
        last = (z, R)
    def blade(bone, pts, n=1.0):      # 얇은 지느러미. 양면
        pts = [np.array(p, float) for p in pts]; s = (max(3, int(np.linalg.norm(pts[1] - pts[2]) * 2)), max(3, int(np.linalg.norm(pts[0] - pts[1]) * 2)))
        m.quad(bone, pts, 'fin', size=s); m.quad(bone, pts[::-1], 'fin', size=s)
    K = k / 2; t = tall / 2; bx = bend(k * .95)
    if eel:
        blade('rear', [(bend(k * .6), cy + t * .8, k * .1), (bend(k * .6), cy, k * .1), (bx, cy, K), (bx, cy + .9, K)]); blade('tail', [(bx, cy + .9, K - .6), (bx, cy - .9, K - .6), (bx, cy - .3, K + 2), (bx, cy + .3, K + 2)])
    else:
        for s in (1, -1): blade('tail', [(0, cy + s * .5, K - .8), (0, cy, K - .4), (0, cy + s * tall * .2, K + k * .13), (0, cy + s * tall * (.62 if not flat else .36), K + k * (.2 if not flat else .13))])
        hi = t * (1.55 if spiny else 1.5)
        blade('body', [(0, cy + hi, -K + k * .36), (0, cy + t * .8, -K + k * .28), (0, cy + t * .7, -K + k * (.62 if not flat else .42)), (0, cy + t * (1.1 if not flat else 1.2), -K + k * (.6 if not flat else .44))])
        if flat: blade('rear', [(0, cy - t * .5, k * .02), (0, cy - t * 1.05, k * .04), (0, cy - t * .7, k * .36), (0, cy - t * .1, k * .36)])
        else: blade('rear', [(0, cy - t * .5, k * .16), (0, cy - t * 1.15, k * .24), (0, cy - t * .8, k * .3), (0, cy - t * .3, k * .3)])
        for s in (1, -1):
            blade('body', [(s * wide * .42, cy - t * .3, -K + k * .25), (s * wide * .36, cy - t * .6, -K + k * .25), (s * (wide * .5 + 1.6), cy - t * 1.05, -K + k * .4), (s * (wide * .5 + 1.9), cy - t * .6, -K + k * .41)])
            blade('body', [(s * wide * .22, cy - t * .8, -K + k * .48), (s * wide * .2, cy - t * .9, -K + k * .45), (s * (wide * .2 + .8), cy - t * 1.3, -K + k * .55), (s * (wide * .22 + .9), cy - t * 1.15, -K + k * .58)])
    e = k * .1; ew = P[1][2] * (.5 if not eel else .45)
    for s in (1, -1):
        r = .75 if not flat else .55; r *= max(1, k / 26) if not eel else .6
        m.box('body', (bend(e) + s * (ew * .96 + (.05 if not flat else -.3)), cy + P[1][1] * .22, -K + e), (.4, r * 1.3, r * 1.3), 'eye')
        for b in range(barb): m.limb('body', (bend(0) + s * P[0][2] * .5, cy - .4 - b * .2, -K + .4), (s * (P[0][2] * .6 + 1.4 + b * (1.6 if flat else .4)), cy - 1.6 - b * .5 + (2.2 if flat and b == 0 else 0), -K + .2 + b * (2 if flat else .6)), (.34, .34), (.14, .14), 'fin')
    if spiny:
        for i in range(6): z = -K + k * (.3 + i * .045); m.limb('body', (0, cy + t * .9, z), (0, cy + t * 1.72 - abs(i - 2) * .35, z + .9), (.3, .3), (.1, .1), 'fin')
    return m


def scrap(name):
    m = Mesh(f'fish_{name}', seed=5); m.look = dict(back='#5c6670', side='#5c6670', belly='#d8d8d0', fin='#2f6f8c', stripe=None, spots=None, glow=False, scar=False); m.bone('body', (0, 7, 0)); m.bone('rear', (0, 7, 4), 'body'); m.bone('tail', (0, 7, 7), 'rear')
    if name == 'shoe':
        m.box('body', (0, 4.1, 0), (5.2, 1.6, 15), 'belly', top=(1, 1)); m.box('body', (0, 6.2, -4), (4.9, 2.8, 6.6), 'back', top=(.8, .8)); m.box('body', (0, 7.8, 3.2), (4.9, 6, 8), 'back', top=(.9, .86)); m.box('body', (0, 10.9, 3.6), (3.4, .4, 5), 'hole')
        for i in range(4): m.box('body', (0, 8 + i * .9, -1.7 + i * .5), (3.2, .35, .9), 'belly', r=(-35, 0, 0))
        for s in (1, -1): m.box('body', (s * 2.45, 7.2, 2.4), (.3, 1.3, 5.6), 'fin', r=(24, 0, 0))
    else:
        P = ((3.2, 2.6), (3.6, 3.1), (5, 3.1), (5.6, 2.8), (7.6, 2.8), (8.2, 3.1), (11, 3.1), (13.4, 1.5), (14.6, 1.1))
        for (y0, r0), (y1, r1) in zip(P, P[1:]):
            for a in range(8):
                q = [(math.cos(math.pi * (a + d) / 4) * r, y, math.sin(math.pi * (a + d) / 4) * r) for r, y, d in ((r1, y1, 0), (r0, y0, 0), (r0, y0, 1), (r1, y1, 1))]
                m.quad('body', q, 'fin' if y0 == 5.6 else 'plastic', size=(3, max(2, int((y1 - y0) * 2))))
        m.box('body', (0, 15.1, 0), (2.5, 1.1, 2.5), 'fin')
    return m


def painter(look):
    def paint(mat, w, h, r, phase, part=0, upper=True, **o):
        C = lambda c, k=1: tuple(min(255, int(v * k)) for v in kit.rgb(c)[:3]) + (255,)
        im, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h))
        px, gp = im.load(), g.load()
        for x in range(w):
            for y in range(h):
                if mat == 'eye': c = C('#14171a') if 0 < x < w - 1 and 0 < y < h - 1 or w < 3 else C('#c8a858')
                elif mat == 'hole': c = C('#23282e')
                elif mat == 'plastic': c = C('#a9c4cc', .9 if x == 0 else 1.05)
                elif mat == 'fin':
                    c = C(look['fin'], .78 if x % 3 == 0 else 1)      # 지느러미 살
                    if look['glow']: gp[x, y] = C(look['fin'], .35 if x % 3 == 0 else .6)
                else:
                    c = C(look[mat], 1.06 if (x + y * 2) % 4 == 0 and mat == 'side' else 1)      # 비늘 줄
                    if mat == 'side' and part == 2 and x >= w - 1: c = C(look['side'], .6)      # 아가미
                    if mat == 'side' and upper and y < 1 and look['stripe'] and part > 2: c = C(look['stripe'])
                    if look['spots'] and mat != 'belly' and part > 1 and ((x // 2 + part) % 3 == 0 and (y // 2) % 2 == part % 2): c = C(look['spots'])
                    if look['glow'] and mat == 'side' and part > 2 and (x // 2 + y) % 3 == 0: gp[x, y] = C('#58e4f0', .75)
                    if look['scar'] and mat == 'side' and part == 4 and abs(x - y) < 1: c = C('#8c7c70')
                px[x, y] = c
        return im, g
    return paint


def make(preview=None):
    for m in [fish(n, **v) for n, v in FISH.items()] + [scrap('shoe'), scrap('bottle')]:
        m.paint(painter(m.look)); m.export()
        if m.G.getbbox() is None: os.remove(f'{ASSETS}/textures/mob/{m.name}_glow.png')
        if preview: m.preview(f'{preview}/f_{m.name}.png', yaw=62, pitch=12, size=(380, 260))
    # 표본을 비추는 원판과 빛기둥
    W, H = 320, 220; y, x = np.mgrid[0:H, 0:W].astype(float); cy, rx, ry = 178, 78, 20; e = np.hypot((x - W / 2) / rx, (y - cy) / ry)
    a = np.exp(-((e - 1) * 9) ** 2) * .95 + np.exp(-((e - .82) * 16) ** 2) * .4 + (e < 1) * .16 + np.exp(-np.maximum(0, e - 1) * 4) * .22 * (e > 1)
    k = np.clip((cy - y) / cy, 0, 1); half = rx * (1 + .55 * k); inside = (np.abs(x - W / 2) < half) & (y < cy); edge = np.clip((half - np.abs(x - W / 2)) / 10, 0, 1)
    a = np.maximum(a, inside * (1 - k) ** 1.5 * (.1 + .14 * (1 - edge)))
    grid = ((x.astype(int) % 20 == 0) | (y.astype(int) % 20 == 0)) & (y < cy); a = np.maximum(a, grid * .07 * np.clip(1 - np.abs(x - W / 2) / (W / 2), 0, 1))
    im = np.zeros((H, W, 4), 'uint8'); im[..., 0] = 104; im[..., 1] = 222; im[..., 2] = 232; im[..., 3] = np.clip(a * 255, 0, 255)
    d = f'{ASSETS}/textures/gui/codex'; os.makedirs(d, exist_ok=True); Image.fromarray(im).resize((640, 440), Image.BICUBIC).save(f'{d}/pad.png')
    v = V(); v.poly((34, 12), (94, 12), (90, 62), (76, 76), (52, 76), (38, 62)); v.arc(30, 36, 20, 70, 290, w=8); v.arc(98, 36, 20, 250, 110, w=8); v.line((64, 74), (64, 98), w=10); v.line((40, 108), (88, 108), w=14); v.save('trophy')
    v = V(); v.circ(64, 62, 25); v.circ(64, 30, 13)
    for s in (-1, 1):
        for a, b, c in ((-14, -34, -46), (2, -6, 10), (18, 30, 56)): v.line((64 + s * 20, 62 + a * .7), (64 + s * 42, 62 + b), w=8); v.line((64 + s * 42, 62 + b), (64 + s * 54, 62 + c), w=7)
    v.save('bug')
    v = V(); v.line((20, 104), (92, 32), w=13); v.line((108, 104), (36, 32), w=13); v.line((24, 78), (50, 104), w=9); v.line((104, 78), (78, 104), w=9); v.save('arms')


if __name__ == '__main__':
    import sys; os.makedirs(sys.argv[1], exist_ok=True); make(sys.argv[1])
