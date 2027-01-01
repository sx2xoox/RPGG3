"""전체 지도. map/citymap.png(시험 묶음 bake 가 구운 도시 평면)을 세 가지 배율로 칠한다."""
from kit import *
from hud import BLUR
import numpy as np

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'map', 'citymap.png')
WALK, ROAD, GREEN, WATER, ROOF, SAND = 2, 1, 3, 4, 5, 6
HEX = {0: '#2a343b', WALK: '#2a343b', ROAD: '#5f6f78', GREEN: '#22332e', WATER: '#14283a', ROOF: '#202a31', SAND: '#303837'}


def rgb(h): return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], dtype=np.float32)


def grow(m, r):
    """켜진 칸을 상하좌우로 r 칸 넓힌다."""
    o = m.copy()
    for k in range(1, r + 1):
        o[k:] |= m[:-k]; o[:-k] |= m[k:]
    p = o.copy()
    for k in range(1, r + 1):
        p[:, k:] |= o[:, :-k]; p[:, :-k] |= o[:, k:]
    return p


def near(n, cells, pitch, r):
    """한 점이 두 칸인 그림에서, 번호가 cells 인 길의 가운데에서 r 칸 안인 줄."""
    at = np.arange(n) * 2 - n; o = np.zeros(n, bool)
    for c in cells: o |= np.abs(at - c * pitch) <= r
    return o


def runs(m, axis, least):
    """axis 를 따라 least 점 넘게 이어진 곳만 남긴다. 단지에 막혀 토막 난 길을 뺀다."""
    m = m if axis == 1 else m.T; o = np.zeros_like(m)
    for y in np.flatnonzero(m.any(1)):
        d = np.diff(np.concatenate(([0], m[y].astype(np.int8), [0])))
        for s, e in zip(np.flatnonzero(d == 1), np.flatnonzero(d == -1)):
            if e - s >= least: o[y, s:e] = True
    return o if axis == 1 else o.T


def make():
    a = np.array(Image.open(SRC)); h = np.array(Image.open(SRC.replace('citymap', 'cityhill'))).astype(np.float32)
    pal = np.zeros((8, 3), np.float32)
    for k, v in HEX.items(): pal[k] = rgb(v)
    n = a.shape[0]; base = pal[np.minimum(a, 7)]
    # 산지: 높을수록 조금 밝고, 여덟 칸마다 등고선
    H = np.array(Image.fromarray(h).resize((n, n), Image.BILINEAR)); hill = H > 64.5
    lift = np.clip((H - 64) / 60, 0, 1)[..., None]
    gy, gx = np.gradient(np.array(Image.fromarray(h).resize((n, n), Image.BICUBIC))); shade = np.clip(-(gx + gy) * 9, -9, 11)[..., None]
    land = rgb('#1e2c2a') + (rgb('#33463f') - rgb('#1e2c2a')) * lift + shade
    step = np.floor(H / 8); ring = np.zeros_like(hill); ring[1:] |= step[1:] != step[:-1]; ring[:, 1:] |= step[:, 1:] != step[:, :-1]
    path = a == SAND
    water = a == WATER; road = a == ROAD; roof = a == ROOF
    soft = hill & ~water & ~road
    base[soft] = land[soft]; base[soft & ring] = land[soft & ring] + 11; base[soft & path] = rgb('#4d564f')
    shore = grow(water, 1) & ~water; base[shore] = rgb('#3c5560')
    rim = roof & grow(~roof, 1); base[rim] = rgb('#3a464e')
    # 큰길: 다리와 이어지는 남북 길, 구역을 가르는 동서 길
    col = near(n, (-27, -19, -8, 0, 9, 21, 28), 72, 7)[None, :]; row = near(n, (-31, -23, -15, -6, 0, 6, 10, 16, 24, 31), 64, 7)[:, None]
    z = np.arange(n) * 2 - n; span = near(n, (-19, -8, 0, 9, 21), 72, 11)[None, :] & ((z > 640) & (z < 1024))[:, None] & (roof | road)
    road |= span; major = runs(road & col, 0, 60) | runs(road & row, 1, 60) | span
    for lod, f in enumerate((1, 2, 4)):
        im = base.copy()
        im[road] = rgb(('#48565f', '#4c5a63', '#404d56')[lod])
        if f > 1:
            im[rim] = pal[ROOF] + 5        # 작게 볼 때는 윤곽선이 서로 붙어 뿌옇게 된다
        im[major if f == 1 else grow(major, f - 1) & ~water | major] = rgb(('#8596a0', '#8596a0', '#8394a0')[lod])
        im = im.reshape(n // f, f, n // f, f, 3).mean((1, 3))
        out = f'{ASSETS}/textures/gui/map/city_{lod}.png'; os.makedirs(os.path.dirname(out), exist_ok=True)
        Image.fromarray(im.clip(0, 255).round().astype('uint8')).quantize(128, dither=Image.Dither.NONE).convert('RGB').save(out, optimize=True); save_json(out + '.mcmeta', BLUR)
    from hud import V
    v = V(); v.circ(64, 52, 38); v.poly((42, 76), (86, 76), (86, 108), (42, 108)); v.circ(49, 56, 10, c=0); v.circ(79, 56, 10, c=0); v.poly((64, 66), (71, 80), (57, 80), c=0)
    for x in (53, 64, 75): v.line((x, 94), (x, 110), w=4, c=0)
    v.save('skull')
    v = V(); v.poly((64, 16), (118, 64), (102, 64), (102, 110), (26, 110), (26, 64), (10, 64)); v.poly((52, 76), (76, 76), (76, 110), (52, 110), c=0); v.save('home')


if __name__ == '__main__': make()
