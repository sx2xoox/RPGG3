"""HUD 아이콘·레이더 틀. 흰색 마스크로 그려 게임에서 색을 입힌다. 512px 에서 그려 축소해 가장자리를 매끈하게 한다."""
from kit import *
import subprocess, sys

N = 128
BLUR = {'texture': {'blur': True, 'clamp': True}}


class V:
    def __init__(self, n=N, k=4):
        self.k, self.n = k, n; self.im = Image.new('L', (n * k, n * k), 0); self.d = ImageDraw.Draw(self.im)

    def s(self, p): return [(x * self.k, y * self.k) for x, y in p]
    def poly(self, *p, c=255): self.d.polygon(self.s(p), fill=c); return self

    def line(self, *p, w=6, c=255):
        q = self.s(p); self.d.line(q, fill=c, width=int(w * self.k), joint='curve'); r = w * self.k / 2
        for x, y in (q[0], q[-1]): self.d.ellipse((x - r, y - r, x + r, y + r), fill=c)
        return self

    def circ(self, x, y, r, w=0, c=255):
        b = [v * self.k for v in (x - r, y - r, x + r, y + r)]
        self.d.ellipse(b, fill=None if w else c, outline=c if w else None, width=int(w * self.k)); return self

    def arc(self, x, y, r, a, b, w=6, c=255): self.d.arc([v * self.k for v in (x - r, y - r, x + r, y + r)], a, b, fill=c, width=int(w * self.k)); return self

    def save(self, name):
        a = self.im.resize((self.n, self.n), Image.LANCZOS); t = Tex(self.n); t.im = Image.merge('RGBA', [Image.new('L', a.size, 255)] * 3 + [a]); t.save(f'gui/hud/{name}', BLUR)


def make():
    # 질주
    v = V(); v.circ(80, 24, 10); v.line((74, 42), (58, 68), w=15); v.line((72, 44), (92, 56), (106, 48), w=8); v.line((68, 44), (48, 48), (38, 62), w=8); v.line((59, 70), (80, 84), (76, 108), w=10); v.line((57, 70), (46, 90), (24, 94), w=10)
    for y, a, b in ((32, 16, 42), (52, 8, 30), (74, 12, 34)): v.line((a, y), (b, y), w=4)
    v.save('dash')
    # 결계
    v = V(); v.line((64, 14), (104, 28), (104, 62), (92, 90), (64, 112), (36, 90), (24, 62), (24, 28), (64, 14), w=7); v.poly((64, 32), (88, 41), (88, 62), (80, 80), (64, 94)); v.save('ward')
    # 전격탄
    v = V(); v.poly((74, 12), (36, 70), (60, 70), (50, 116), (94, 52), (68, 52)); v.arc(64, 64, 52, 200, 250); v.arc(64, 64, 52, 20, 70); v.save('shock')
    # 과부하 방출
    v = V()
    for i in range(12):
        a = math.radians(i * 30 - 90); r = 54 if i % 2 == 0 else 34; w = .2
        v.poly((64 + 20 * math.cos(a - w * 1.6), 64 + 20 * math.sin(a - w * 1.6)), (64 + r * math.cos(a), 64 + r * math.sin(a)), (64 + 20 * math.cos(a + w * 1.6), 64 + 20 * math.sin(a + w * 1.6)))
    v.circ(64, 64, 14); v.save('burst')
    # 근접
    v = V(); v.poly((104, 14), (110, 22), (58, 82), (46, 70)); v.line((38, 66), (62, 90), w=8); v.line((46, 82), (26, 102), w=11); v.save('melee')
    # 와이어: 갈고리와 줄
    v = V(); v.line((14, 112), (66, 60), w=6); v.poly((56, 54), (74, 72), (84, 62), (66, 44)); v.arc(84, 44, 30, 150, 300, w=9); v.arc(84, 44, 30, -40, 60, w=9); v.poly((92, 8), (112, 12), (100, 30)); v.line((74, 54), (100, 28), w=8); v.line((20, 82), (34, 82), w=4); v.line((44, 108), (44, 94), w=4); v.save('wire')
    # 무기 칸
    v = V(); v.poly((6, 56), (30, 56), (30, 50), (84, 50), (84, 55), (120, 55), (120, 61), (84, 61), (84, 68), (66, 68), (70, 88), (58, 88), (54, 70), (46, 70), (40, 88), (28, 88), (32, 68), (22, 68), (8, 78)); v.line((44, 44), (62, 44), w=7); v.save('slot_mana_rifle')
    v = V(); v.poly((2, 54), (44, 54), (44, 58), (2, 58)); v.poly((2, 64), (44, 64), (44, 68), (2, 68)); v.poly((42, 50), (86, 50), (92, 56), (126, 54), (126, 78), (116, 78), (112, 68), (84, 68), (88, 88), (77, 88), (73, 70), (64, 70), (64, 82), (52, 82), (52, 70), (42, 70)); v.line((38, 38), (88, 38), w=9); v.line((52, 42), (52, 52), w=5); v.line((74, 42), (74, 52), w=5); v.line((28, 68), (20, 90), w=5); v.line((28, 68), (36, 90), w=5); v.save('slot_rail_sniper')
    v = V(); v.poly((2, 48), (12, 48), (12, 52), (42, 50), (42, 72), (12, 70), (12, 74), (2, 74)); v.circ(60, 66, 21); v.poly((58, 44), (96, 46), (96, 52), (126, 48), (126, 76), (116, 76), (112, 64), (94, 66), (100, 92), (88, 92), (82, 68)); v.line((28, 70), (28, 92), w=8); v.line((62, 36), (84, 36), w=9); v.line((72, 38), (72, 46), w=5)
    for i in range(6): a = math.radians(60 * i); v.circ(60 + 13 * math.cos(a), 66 + 13 * math.sin(a), 4, c=0)
    v.save('slot_pulse_launcher')
    v = V(); v.poly((112, 12), (114, 24), (54, 84), (44, 74)); v.line((36, 70), (58, 92), w=7); v.line((42, 86), (20, 108), w=9); v.save('slot_mana_blade')
    v = V(); v.line((70, 62), (24, 110), w=9); v.poly((44, 34), (74, 6), (112, 44), (84, 74)); v.poly((36, 42), (42, 36), (82, 76), (76, 82)); v.line((84, 8), (92, 0), w=7); v.line((110, 34), (118, 26), w=7); v.circ(78, 40, 9, c=0); v.save('slot_grav_hammer')
    v = V(); v.line((78, 50), (18, 110), w=8); v.line((80, 40), (100, 6), w=7); v.line((92, 52), (122, 28), w=7); v.poly((70, 42), (84, 56), (78, 62), (64, 48)); v.poly((66, 42), (50, 6), (24, 44), (40, 52)); v.line((90, 62), (106, 78), w=7); v.line((106, 78), (104, 92), w=6); v.save('slot_arc_halberd')
    v = V(); v.poly((44, 48), (84, 48), (92, 62), (84, 78), (44, 78), (36, 62)); v.line((40, 54), (20, 40), w=6); v.line((88, 54), (108, 40), w=6); v.line((40, 72), (22, 88), w=6); v.line((88, 72), (106, 88), w=6)
    for x, y in ((18, 38), (110, 38), (20, 90), (108, 90)): v.circ(x, y, 13, 5)
    v.circ(64, 63, 7, c=0); v.save('slot_tactical_drone')
    v = V(); pts = [(64 + 50 * math.cos(math.radians(22.5 + 45 * i)), 64 + 50 * math.sin(math.radians(22.5 + 45 * i))) for i in range(9)]; v.line(*pts, w=9); v.circ(64, 64, 16)
    for i in range(4): a = math.radians(90 * i); v.line((64 + 22 * math.cos(a), 64 + 22 * math.sin(a)), (64 + 42 * math.cos(a), 64 + 42 * math.sin(a)), w=6)
    v.save('slot_ward_shield')
    v = V(); v.poly((30, 62), (36, 40), (48, 36), (96, 44), (100, 70), (92, 84), (46, 86), (34, 78))
    for i in range(4): v.line((46 + i * 14, 36 + i * 2), (46 + i * 14, 58), w=3, c=0)
    v.line((44, 98), (90, 96), w=8); v.line((46, 110), (88, 108), w=8); v.save('slot_gravity_gauntlet')
    # 저격 조준경: 둥근 창 밖은 어둡고, 눈금은 아래로만 길다
    N = 768; y, x = np.mgrid[0:N, 0:N]; r = np.hypot(x - (N - 1) / 2, y - (N - 1) / 2); a = np.clip((r - 350) / 3, 0, 1) * .97 + np.clip((r - 290) / 60, 0, 1) ** 2 * .35; T = Tex(1)
    T.im = Image.merge('RGBA', [Image.new('L', (N, N), c) for c in (10, 14, 18)] + [Image.fromarray((np.clip(a, 0, .97) * 255).astype('uint8'))]); T.save('gui/hud/scope', BLUR)
    # 레이더 틀: 가는 동심원, 십자선, 눈금
    v = V(512, 3); c = 256
    v.circ(c, c, 226, 2.6); v.circ(c, c, 150, 1.6, 120); v.circ(c, c, 75, 1.6, 120)
    for i in range(72):
        a = math.radians(i * 5); L = 14 if i % 18 == 0 else 9 if i % 6 == 0 else 4
        v.line((c + 230 * math.cos(a), c + 230 * math.sin(a)), (c + (230 + L) * math.cos(a), c + (230 + L) * math.sin(a)), w=2.2, c=255 if i % 6 == 0 else 150)
    for i in range(4): a = math.radians(90 * i); v.line((c + 14 * math.cos(a), c + 14 * math.sin(a)), (c + 224 * math.cos(a), c + 224 * math.sin(a)), w=1.2, c=70)
    v.save('radar')
    # 일시정지 화면의 차림표
    v = V(); v.poly((30, 18), (108, 64), (30, 110)); v.save('menu_play')
    v = V(); v.circ(64, 64, 40)
    for i in range(8): a = math.radians(45 * i); c0, s0 = math.cos(a), math.sin(a); v.poly(*[(64 + c0 * r - s0 * w, 64 + s0 * r + c0 * w) for r, w in ((34, -13), (58, -9), (58, 9), (34, 13))])
    v.circ(64, 64, 17, c=0); v.save('menu_gear')
    v = V(); v.line((14, 34), (114, 34), (114, 96), (14, 96), (14, 34), w=9); [v.poly((x, y), (x + 9, y), (x + 9, y + 9), (x, y + 9)) for y in (47, 62) for x in (26, 42, 58, 74, 92)]; v.line((42, 83), (86, 83), w=8); v.save('menu_keys')
    v = V(); v.poly((10, 46), (34, 46), (64, 20), (64, 108), (34, 82), (10, 82)); v.arc(64, 64, 26, -45, 45, 8); v.arc(64, 64, 46, -48, 48, 8); v.save('menu_sound')
    v = V(); v.line((12, 22), (116, 22), (116, 90), (12, 90), (12, 22), w=9); v.line((64, 92), (64, 108), w=12); v.line((38, 110), (90, 110), w=9); v.save('menu_screen')
    v = V(); v.poly((64, 12), (120, 62), (104, 62), (104, 112), (76, 112), (76, 78), (52, 78), (52, 112), (24, 112), (24, 62), (8, 62)); v.save('menu_home')
    v = V(); v.line((62, 16), (18, 16), (18, 112), (62, 112), w=10); v.line((46, 64), (110, 64), w=10); v.line((86, 40), (111, 64), (86, 88), w=10); v.save('menu_exit')
    v = V(); v.poly((64, 14), (100, 110), (64, 88), (28, 110)); v.save('arrow')
    v = V(); v.circ(64, 64, 40); v.save('dot')
    v = V(); v.poly((16, 28), (112, 28), (64, 104)); v.save('objective')
    v = V(); v.line((14, 34), (114, 34), (114, 94), (14, 94), (14, 34), w=7); v.line((14, 36), (64, 72), (114, 36), w=7); v.save('message')
    # 메신저: 얼굴 자리 육각 틀, 목표 마름모, 장소 핀, 경고, 보급 상자, 신뢰
    hexa = lambda r: [(64 + r * math.cos(math.radians(60 * i - 90)), 64 + r * math.sin(math.radians(60 * i - 90))) for i in range(7)]
    v = V(); v.line(*hexa(56), w=5); v.save('hex')
    v = V(); v.poly(*hexa(58)); v.save('hex_full')
    dia = lambda r: ((64, 64 - r), (64 + r, 64), (64, 64 + r), (64 - r, 64))
    v = V(); v.line(*dia(48), dia(48)[0], w=6); v.save('todo')
    v = V(); v.poly(*dia(54)); v.line((42, 64), (58, 80), (88, 48), w=11, c=0); v.save('done')
    v = V(); v.poly(*dia(54)); v.save('diamond')
    v = V(); v.circ(64, 46, 34); v.poly((33, 60), (95, 60), (64, 118)); v.circ(64, 46, 14, c=0); v.save('pin')
    v = V(); v.poly((64, 14), (120, 112), (8, 112)); v.line((64, 48), (64, 78), w=11, c=0); v.circ(64, 96, 6.5, c=0); v.save('warn')
    v = V(); v.poly((12, 44), (64, 20), (116, 44), (64, 68)); v.poly((12, 54), (59, 76), (59, 116), (12, 92)); v.poly((69, 76), (116, 54), (116, 92), (69, 116)); v.line((38, 32), (90, 56), w=6, c=0); v.save('crate')
    v = V(); v.line(*hexa(54), w=6); v.line((40, 64), (64, 42), (88, 64), w=10); v.line((40, 88), (64, 66), (88, 88), w=10); v.save('trust')
    for n, f in (('ring', lambda r: max(0, 1 - abs(r - .82) / .16) ** 1.5),):
        y, x = np.mgrid[0:128, 0:128]; r = np.hypot(x - 63.5, y - 63.5) / 63.5; a = (np.vectorize(f, otypes=[float])(r) * 255).astype('uint8')
        t = Tex(128); t.im = Image.merge('RGBA', [Image.new('L', (128, 128), 255)] * 3 + [Image.fromarray(a)]); t.save(f'fx/{n}', BLUR)
    y = np.abs(np.linspace(-1, 1, 32)); a = (np.clip(1 - y, 0, 1) ** 1.6 * 255).astype('uint8'); t = Tex(4, 32); t.im = Image.merge('RGBA', [Image.new('L', (4, 32), 255)] * 3 + [Image.fromarray(np.repeat(a[:, None], 4, 1))]); t.save('fx/beam', BLUR)

    y, x = np.mgrid[0:128, 0:128]; r = np.maximum(np.abs(x - 63.5), np.abs(y - 63.5)) / 63.5 * .5 + np.hypot(x - 63.5, y - 63.5) / 90 * .5; a = (np.clip((r - .55) / .45, 0, 1) ** 2 * 255).astype('uint8')
    t = Tex(128); t.im = Image.merge('RGBA', [Image.new('L', (128, 128), 255)] * 3 + [Image.fromarray(a)]); t.save('gui/hud/vignette', BLUR)

    # 태양: 사각형 대신 부드러운 원
    y, x = np.mgrid[0:128, 0:128]; r = np.hypot(x - 63.5, y - 63.5) / 63.5; g = np.clip((.17 - r) / .03, 0, 1) * .85; h = np.clip(1 - r, 0, 1) ** 4 * .5
    I = np.clip(g + h, 0, 1); rgbm = np.dstack([I * 255, I * (244 - 40 * (1 - g)), I * (222 - 90 * (1 - g))]).astype('uint8')
    A = np.zeros((256, 64, 4), 'uint8'); A[..., :3] = (176, 190, 200)
    # 가는 빗줄기 몇 가닥만. 촘촘하면 화면을 가린다
    for x, y, L, a in ((8, 10, 58, 92), (27, 150, 46, 74), (43, 70, 66, 96), (58, 205, 40, 66)):
        for i in range(L): A[(y + i) % 256, x - i // 18, 3] = int(a * np.sin(np.pi * (i + .5) / L) ** .6)
    Image.fromarray(A).save(f'{RES}/assets/minecraft/textures/environment/rain.png')
    os.makedirs(f'{RES}/assets/minecraft/textures/environment/celestial', exist_ok=True); Image.fromarray(np.dstack([rgbm, np.full((128, 128), 255, 'uint8')])).save(f'{RES}/assets/minecraft/textures/environment/celestial/sun.png')

    # 글꼴: 화면 픽셀에 1:1 로 찍히도록 크기별로 등록한다
    os.makedirs(f'{ASSETS}/font', exist_ok=True)
    chars = f'{ROOT}/build/hud_chars.txt'; os.makedirs(f'{ROOT}/build', exist_ok=True)
    han = [bytes((h, l)).decode('euc-kr') for h in range(0xB0, 0xC9) for l in range(0xA1, 0xFF)]
    open(chars, 'w', encoding='utf-8').write(''.join(chr(i) for i in range(32, 127)) + ''.join(han) + '·…‘’“”→←↑↓×°％▲▼■□−')
    for w, n in (('Medium', 'hud'), ('Bold', 'hud_bold')):
        subprocess.run([sys.executable, '-m', 'fontTools.subset', f'{FONT_DIR}/Pretendard-{w}.ttf', f'--text-file={chars}', f'--output-file={ASSETS}/font/{n}.ttf', '--no-hinting', '--desubroutinize'], check=True)
        for s in (10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 28, 32, 40):
            save_json(f'{ASSETS}/font/{n}_{s}.json', {'providers': [{'type': 'space', 'advances': {' ': round(s * .26)}}, {'type': 'ttf', 'file': f'rift:{n}.ttf', 'size': s, 'oversample': 1}, {'type': 'reference', 'id': 'minecraft:default'}]})
