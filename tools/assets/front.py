"""타이틀과 로딩: 글자표, 문장(紋章), 로딩 막대 옆 육각형. 배경 사진은 gametest 의 view_* 로 찍어 gui/view 에 넣는다."""
from kit import *
from hud import V, BLUR

# 높이 10 을 기준으로 한 글자 조각
MARK = [
    [(0, 0), (9.2, 0), (10.8, 1.6), (10.8, 5), (9.3, 6.4), (11, 10), (8, 10), (6.3, 6.4), (2.4, 6.4), (2.4, 4.3), (8.2, 4.3), (8.2, 2.3), (.9, 2.3)],
    [(0, 3.3), (2.5, 3.3), (2.5, 10), (0, 10)],
    [(12.6, 0), (15.2, 0), (15.2, 6.1), (12.6, 7.9)], [(15.2, 7), (15.2, 10), (12.6, 10), (12.6, 8.8)],
    [(16.8, 0), (26.8, 0), (25.8, 2.3), (19.4, 2.3), (19.4, 4.3), (24.9, 4.3), (23.9, 6.5), (19.4, 6.5), (19.4, 10), (16.8, 10)],
    [(28.2, 0), (39.6, 0), (38.6, 2.3), (35.1, 2.3), (35.1, 5.2), (32.5, 7), (32.5, 2.3), (27.2, 2.3)], [(35.1, 6.1), (35.1, 10), (32.5, 10), (32.5, 7.9)]]
W = 39.6
VIEWS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'views')


def mark(h, pad=0):
    k = 6; im = Image.new('L', (int(round(W * h / 10 + pad * 2)) * k, (h + pad * 2) * k), 0); dr = ImageDraw.Draw(im)
    for p in MARK: dr.polygon([((x * h / 10 + pad) * k, (y * h / 10 + pad) * k) for x, y in p], fill=255)
    return im.resize((im.width // k, im.height // k), Image.LANCZOS)


def white(a, name):
    t = Tex(16); t.im = Image.merge('RGBA', [Image.new('L', a.size, 255)] * 3 + [a]); t.save(f'gui/hud/{name}', BLUR)


def make():
    white(mark(96), 'wordmark')
    from PIL import ImageFilter, ImageChops
    g = mark(96, 48); glow = g.filter(ImageFilter.GaussianBlur(20)); white(glow.point(lambda v: min(255, int(v * .8))), 'wordmark_glow')
    # 게임이 켜지는 동안에는 텍스처를 쓸 수 없어 줄마다 이어진 칸을 적어 둔다
    m = mark(72).load(); w = int(round(W * 7.2)); rows = []
    for y in range(72):
        run = []; x = 0
        while x < w:
            if m[x, y] > 127:
                s = x
                while x < w and m[x, y] > 127: x += 1
                run += [s, x]
            else: x += 1
        rows.append(' '.join(map(str, run)))
    open(os.path.join(os.path.dirname(ASSETS), '..', 'rift_mark.txt'), 'w').write('\n'.join(rows) + '\n')
    # 문장: 가운데 마름모와 세 겹의 날개
    v = V(256, 3)
    def both(*p):
        v.poly(*p); v.poly(*[(256 - x, y) for x, y in p])
    v.line((128, 10), (160, 48), (128, 86), (96, 48), (128, 10), w=9); v.poly((128, 34), (140, 48), (128, 62), (116, 48))
    both((16, 52), (84, 96), (84, 122), (34, 90)); both((34, 104), (88, 136), (88, 160), (52, 138)); both((54, 152), (92, 174), (92, 196), (72, 184))
    both((98, 84), (122, 104), (122, 214), (98, 190)); v.poly((128, 250), (106, 222), (128, 236), (150, 222)); v.save('emblem')
    v = V(); import math
    for f in sorted(os.listdir(VIEWS)):
        os.makedirs(f'{ASSETS}/textures/gui/view', exist_ok=True); p = f'{ASSETS}/textures/gui/view/{f[:-4]}.png'; Image.open(f'{VIEWS}/{f}').convert('RGB').save(p, optimize=True); save_json(p + '.mcmeta', BLUR)
    for r, w in ((56, 5), (38, 6), (20, 5)):
        p = [(64 + r * math.cos(math.radians(60 * i - 90)), 64 + r * math.sin(math.radians(60 * i - 90))) for i in range(7)]; v.line(*p, w=w)
    v.save('hex')


if __name__ == '__main__': make()
