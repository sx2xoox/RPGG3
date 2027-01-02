"""주간 의뢰와 순위: 순위 육각 표와 날개 등급장."""
import math, os
import numpy as np
from PIL import Image, ImageDraw
from kit import *

TONES = {'gold': ('#ffe19a', '#d9a13a', '#8a5a1c'), 'silver': ('#eef3f6', '#a9b6c0', '#5d6a74'), 'bronze': ('#f0b48c', '#b8714a', '#6a3a24'), 'teal': ('#8fe8ea', '#3a9fac', '#1c525e')}
K = 4      # 네 배로 그려 줄인다


def ramp(w, h, lo, hi):
    """위에서 아래로 어두워지는 면."""
    t = np.linspace(0, 1, h)[:, None, None]; a, b = np.array(rgb(hi)[:3], float), np.array(rgb(lo)[:3], float)
    return Image.fromarray(np.broadcast_to(a + (b - a) * t, (h, w, 3)).astype('uint8')).convert('RGBA')


def hexa(cx, cy, r): return [(cx + r * math.sin(math.radians(60 * i)), cy - r * math.cos(math.radians(60 * i))) for i in range(6)]


class Plate:
    def __init__(self, w, h): self.w, self.h = w, h; self.im = Image.new('RGBA', (w * K, h * K), (0, 0, 0, 0))

    def shape(self, pts, hi, lo):
        m = Image.new('L', self.im.size); ImageDraw.Draw(m).polygon([(x * K, y * K) for x, y in pts], fill=255); x0, y0, x1, y1 = m.getbbox()
        g = Image.new('RGBA', self.im.size); g.paste(ramp(x1 - x0, y1 - y0, lo, hi), (x0, y0)); self.im.paste(g, (0, 0), m)

    def save(self, name):
        d = f'{ASSETS}/textures/gui/week'; os.makedirs(d, exist_ok=True); a = np.asarray(self.im).astype(float); al = a[..., 3:] / 255
        # 투명한 곳의 검은색이 번지지 않게 색에 불투명도를 곱해 줄인 뒤 되돌린다
        q = np.concatenate([a[..., :3] * al, a[..., 3:]], -1).reshape(self.h, K, self.w, K, 4).mean((1, 3)); z = np.maximum(q[..., 3:] / 255, 1e-4); q[..., :3] = np.clip(q[..., :3] / z, 0, 255)
        Image.fromarray(q.round().astype('uint8')).save(f'{d}/{name}.png'); save_json(f'{d}/{name}.png.mcmeta', {'texture': {'blur': True}})


def make(preview=None):
    for name, (hi, mid, lo) in TONES.items():
        p = Plate(128, 128); p.shape(hexa(64, 64, 60), hi, mid); p.shape(hexa(64, 64, 53), lo, '#1a1f26'); p.shape(hexa(64, 64, 47), mid, lo); p.save(f'hex_{name}')
        p = Plate(224, 176)
        for s in (1, -1):      # 세 겹 깃. 위가 길다
            X = lambda x: 112 + s * x
            for y, far, t in ((44, 104, 0), (70, 86, 1), (96, 68, 2)):
                q = [(X(30), y + 6), (X(far), y - 20), (X(far - 5), y - 2), (X(30), y + 25)]; p.shape(q, hi, lo); p.shape([(X(33), y + 11), (X(far - 9), y - 11), (X(far - 11), y - 5), (X(33), y + 19)], mid, lo)
        p.shape(hexa(112, 88, 56), hi, mid); p.shape(hexa(112, 88, 48), lo, '#1a1f26'); p.shape(hexa(112, 88, 43), mid, lo)
        star = [(112 + (26 if i % 2 == 0 else 10.8) * math.sin(math.radians(36 * i)), 89 - (26 if i % 2 == 0 else 10.8) * math.cos(math.radians(36 * i))) for i in range(10)]; p.shape(star, '#ffffff', hi)
        p.shape([(96, 150), (112, 160), (128, 150), (112, 172)], hi, lo); p.save(f'wing_{name}')


if __name__ == '__main__': make()
