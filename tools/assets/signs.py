"""간판. 상호는 전부 가상이며 실제 상표를 쓰지 않는다."""
from kit import *

# 이름, 표시 문구, 바탕, 글자색, 띠 색
FASCIA = [
    ('cafe', '카페 모퉁이', '#4a3024', '#f2e2c4', '#6a4733'), ('diner', '한끼식당', '#b9482f', '#fff1d6', '#8e3423'),
    ('hair', '봄날미용실', '#2e4457', '#e7eef2', '#22333f'), ('pharm', '성수약국', '#e6e9e6', '#2c7a4b', '#2c7a4b'),
    ('print', '대성인쇄', '#d8d4c6', '#29405e', '#29405e'), ('laundry', '흰구름세탁', '#2b6f9b', '#f1f7f9', '#205677'),
    ('hardware', '제일철물', '#d5a43a', '#2b2622', '#9f7826'), ('chicken', '옛날통닭', '#92322a', '#ffe0a0', '#6d241e'),
    ('realty', '우리부동산', '#e2e4df', '#a8322c', '#a8322c'), ('leather', '수제화 거리', '#3b332e', '#d9b98a', '#574a41'),
    ('academy', '바른수학학원', '#274a7a', '#f4f6f8', '#1c3759'), ('blank', '', '#b9b7b0', '#b9b7b0', '#9b9993'),
]
BLADE = [('b_noodle', '국수', '#e8dfcb', '#8f2f22'), ('b_pc', '피시방', '#1e2c4a', '#7fe0f0'), ('b_clinic', '치과', '#eef2f1', '#2a7f86'),
         ('b_karaoke', '노래방', '#5a2350', '#ffc7e6'), ('b_billiard', '당구장', '#1f5a3f', '#f0f3df'), ('b_inn', '여관', '#7d2a26', '#ffe7bd')]


def box_sign(tex, lit):
    m = Model('m_dark')
    m.box(-16, 1, 9, 32, 15, 15.9, 'm_steel_d', faces=('east', 'west', 'up', 'down'))
    m.box(-16, 1, 8.9, 32, 15, 9, tex, uv=[0, 1, 16, 15], faces=('north',), emit=lit)
    m.box(-16, 0.2, 8.6, 32, 1, 15.9, 'm_steel_d'); m.box(-16, 15, 8.6, 32, 15.8, 15.9, 'm_steel_d')
    return m


def make():
    f = font('Galmuri14', 15)
    for n, s, bg, fg, bar in FASCIA:
        t = Tex(96, 32, bg)
        t.r(0, 0, 96, 3, bar); t.r(0, 28, 96, 4, bar)
        if s:
            t.text(s, 48, 15, f, fg, 1)
        t.save(f'block/sign_{n}')
        prop(f'sign_{n}', f'간판: {s or "빈 간판"}', box_sign(f'sign_{n}', 0 if not s else 11), [(0, 0, 8.6, 16, 16, 16)], light=0 if not s else 7)

    # 편의점: 세 줄 띠. 띠만 있는 판, 상호가 들어간 판, 24 표시판
    def stripes(w):
        t = Tex(w, 32, '#eef2ee')
        t.r(0, 3, w, 5, '#2f9aa0'); t.r(0, 12, w, 5, '#e8a33a'); t.r(0, 21, w, 5, '#cf4b40'); t.r(0, 30, w, 2, '#c9cfcc')
        return t
    stripes(32).save('block/cvs_band')
    t = stripes(96); t.r(17, 1, 62, 28, '#f7faf7'); t.text('편의점', 48, 15, font('Galmuri14', 15), '#1f7f86', 2); t.save('block/cvs_name')
    t = Tex(64, 32, '#f7faf7'); t.r(0, 0, 64, 2, '#2f9aa0'); t.r(0, 30, 64, 2, '#2f9aa0')
    seg = {'2': 'abged', '4': 'fgbc'}
    for ch, x in (('2', 14), ('4', 35)):
        g = {'a': (0, 0, 15, 4), 'd': (0, 20, 15, 4), 'g': (0, 10, 15, 4), 'f': (0, 0, 4, 14), 'b': (11, 0, 4, 14), 'e': (0, 10, 4, 14), 'c': (11, 10, 4, 14)}
        for k in seg[ch]:
            a, b, w, h = g[k]; t.r(x + a, 4 + b, w, h, '#cf4b40')
    t.save('block/cvs_24')
    m = Model('cvs_band'); m.box(0, 0, 9, 16, 16, 15.9, 'm_teal', faces=('up', 'down', 'east', 'west')); m.box(0, 0, 8.9, 16, 16, 9, 'cvs_band', fit=True, faces=('north',), emit=15)
    prop('cvs_band', '편의점 띠 간판', m, [(0, 0, 9, 16, 16, 16)], light=11)
    m = Model('cvs_band'); m.box(-16, 0, 9, 32, 16, 15.9, 'm_teal', faces=('up', 'down', 'east', 'west')); m.box(-16, 0, 8.9, 32, 16, 9, 'cvs_name', fit=True, faces=('north',), emit=15)
    prop('cvs_name', '편의점 상호 간판', m, [(0, 0, 9, 16, 16, 16)], light=11)
    # 모서리(45°)용: 폭 22.63 = 블록 대각선. 정면은 북동(+x,-z)
    q = 16 * math.sqrt(2)
    for n, tex, w in (('cvs_band_diag', 'cvs_band', 1), ('cvs_24_diag', 'cvs_24', 2)):
        m = Model('cvs_band').at(ry(-45), (8, 0, 8))
        m.box(-q * w / 2, 0, -1.2, q * w / 2, 16, 6, 'm_teal', faces=('up', 'down')); f = -1.2 * w; m.box(-q * w / 2, 0, f - .1, q * w / 2, 16, f, tex, fit=True, faces=('north',), emit=15)
        prop(n, '편의점 모서리 간판', m, [(0, 0, 0, 16, 16, 16)], light=11)

    fb = font('Galmuri11-Bold', 12)
    for n, s, bg, fg in BLADE:
        t = Tex(32, 96, bg); t.r(0, 0, 32, 3, lum(bg, -.3)); t.r(0, 93, 32, 3, lum(bg, -.3)); t.r(0, 0, 2, 96, lum(bg, -.2)); t.r(30, 0, 2, 96, lum(bg, -.2))
        step = 84 / len(s)
        fbig = font('Galmuri14', 15)
        for i, ch in enumerate(s):
            g = Tex(16, 16, bg); g.text(ch, 8, 8, fbig, fg)
            g.im = g.im.resize((24, 24), Image.NEAREST) if False else g.im
            t.im.paste(g.im, (8, round(6 + step * (i + .5) - 8)))
        t.save(f'block/sign_{n}')
        m = Model('m_dark')
        # 벽(남쪽)에서 북쪽으로 튀어나온 양면 간판. 면은 동/서
        m.box(6, -15, 0, 10, 31, 13, 'm_steel_d', faces=('north', 'south', 'up', 'down'))
        m.box(5.9, -15, 0, 10.1, 31, 13, f'sign_{n}', fit=True, faces=('east', 'west'), emit=12)
        m.box(7, 24, 13, 9, 26, 16, 'm_steel_d'); m.box(7, -10, 13, 9, -8, 16, 'm_steel_d')
        prop(f'sign_{n}', f'돌출 간판: {s}', m, [(5, 0, 0, 11, 16, 16)], light=8, solid=False)
