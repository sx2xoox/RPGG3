"""게임에서 찍은 사진(gametest poster)을 런처 배경으로 다듬고 아이콘을 그린다.

    python3 tools/launcher/art.py build/run/clientGameTest/screenshots/poster.png
"""
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[2] / 'launcher'


def bolt(rnd, a, b, rough, depth=7):
    """두 점 사이를 반으로 나누며 옆으로 밀어 번개 줄기를 만든다."""
    pts = [a, b]
    for _ in range(depth):
        nxt = []
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            d = rnd.uniform(-1, 1) * rough
            nxt += [(x0, y0), ((x0 + x1) / 2 - (y1 - y0) * d, (y0 + y1) / 2 + (x1 - x0) * d)]
        pts = nxt + [pts[-1]]
    return pts


def poster(src):
    im = Image.open(src).convert('RGB'); w, h = im.size
    im = im.crop((int(w * .035), 0, int(w * .035) + int(h * 1.44), h)).resize((2074, 1440), Image.LANCZOS); w, h = im.size
    a = np.asarray(im, float) / 255
    # 해가 막 진 빛: 전체를 어둡고 푸르게, 창문 불빛과 수정은 그대로
    lum = a.max(-1, keepdims=True); warm = np.clip((a[..., :1] - a[..., 2:]) * 4, 0, 1) * (lum > .45); cyan = np.clip((a[..., 2:] - a[..., :1]) * 3 - .6, 0, 1) * (lum > .6)
    keep = np.clip(warm + cyan, 0, 1)
    dark = a ** 1.25 * np.array([.56, .66, .80]); a = dark * (1 - keep) + a * keep
    im = Image.fromarray((np.clip(a, 0, 1) * 255).astype('uint8'))
    # 갈라진 틈에서 하늘로 뻗는 번개
    rnd = random.Random(26); core = Image.new('L', (w, h)); d = ImageDraw.Draw(core)
    top = (w * .468, h * .17)
    main = bolt(rnd, top, (w * .66, h * -.02), .2); d.line(main, fill=255, width=6, joint='curve')
    for at, to, n in ((40, (.74, .16), 4), (74, (.80, .05), 3), (22, (.60, .27), 3), (96, (.70, .1), 2)):
        d.line(bolt(rnd, main[at], (w * to[0], h * to[1]), .24, 6), fill=210, width=n, joint='curve')
    c = np.asarray(core.filter(ImageFilter.GaussianBlur(1)), float)[..., None] / 255
    glow = sum(np.asarray(core.filter(ImageFilter.GaussianBlur(r)), float)[..., None] / 255 * k for r, k in ((9, 1.2), (34, 1.7), (110, 2.4)))
    a = np.asarray(im, float) / 255
    a = 1 - (1 - a) * (1 - np.clip(glow * np.array([.16, .72, .86]), 0, 1)); a = a * (1 - c) + np.array([.86, .99, 1]) * c
    Image.fromarray((np.clip(a, 0, 1) * 255).astype('uint8')).save(OUT / 'ui/city.jpg', quality=88)


def icon():
    """어두운 판 위의 갈라진 R."""
    n = 1024; im = Image.new('RGBA', (n, n)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((40, 40, n - 40, n - 40), 190, fill='#141b22', outline='#5b6f7c', width=10)
    r = [(270, 270), (690, 270), (780, 360), (780, 480), (690, 570), (640, 570), (800, 770), (640, 770), (480, 570), (400, 570), (400, 770), (270, 770)]
    d.polygon(r, fill='#eef3f5'); d.polygon([(400, 380), (640, 380), (665, 405), (665, 440), (640, 465), (400, 465)], fill='#141b22')
    d.polygon([(560, 220), (600, 220), (420, 820), (380, 820)], fill='#141b22'); d.line([(580, 200), (400, 840)], fill='#3fd6e4', width=14)
    im.resize((512, 512), Image.LANCZOS).save(OUT / 'res/icon.png')


if __name__ == '__main__':
    poster(sys.argv[1]); icon()
