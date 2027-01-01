"""에셋 공용 도구: 텍스처 캔버스, 모델 요소 빌더, 출력.

원칙: 난수 점박이를 쓰지 않는다. 음영은 전부 면/띠/덩어리(클러스터) 단위로 직접 배치한다.
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/rift')
FONT_DIR = os.path.join(ROOT, 'tools/fonts')

blocks = {}      # 이름 -> 등록 정보
lang = {}
ERR = []


def rgb(h, a=255):
    if isinstance(h, tuple):
        return h
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def mix(a, b, t):
    a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def lum(c, k):
    """k>0 밝게, k<0 어둡게. 어두운 쪽은 푸르게, 밝은 쪽은 따뜻하게 살짝 민다."""
    c = rgb(c) if isinstance(c, str) else c
    t = (255, 244, 222, c[3]) if k > 0 else (14, 20, 34, c[3])
    return mix(c, t, abs(k))


def save_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, ensure_ascii=False, separators=(',', ':'))


class Tex:
    def __init__(self, w=16, h=None, c='#000000', a=255):
        self.im = Image.new('RGBA', (w, h or w), rgb(c, a) if isinstance(c, str) else c)
        self.d = ImageDraw.Draw(self.im)
        self.w, self.h = self.im.size

    def r(self, x, y, w, h, c):
        self.d.rectangle((x, y, x + w - 1, y + h - 1), fill=rgb(c) if isinstance(c, str) else c)
        return self

    def poly(self, pts, c):
        self.d.polygon(pts, fill=rgb(c) if isinstance(c, str) else c)
        return self

    def text(self, s, cx, cy, font, c, spacing=0):
        """픽셀 폰트를 안티앨리어싱 없이 가운데 정렬로 찍는다."""
        c = rgb(c) if isinstance(c, str) else c
        m = Image.new('1', self.im.size)
        d = ImageDraw.Draw(m)
        w = sum(font.getlength(ch) for ch in s) + spacing * (len(s) - 1)
        b = font.getbbox(s)
        x, y = round(cx - w / 2), round(cy - (b[1] + b[3]) / 2)
        for ch in s:
            d.text((x, y), ch, 1, font=font)
            x += round(font.getlength(ch)) + spacing
        self.im.paste(Image.new('RGBA', self.im.size, c), (0, 0), m)
        return self

    def save(self, name, meta=None):
        p = f'{ASSETS}/textures/{name}.png'
        os.makedirs(os.path.dirname(p), exist_ok=True)
        self.im.save(p)
        if meta:
            save_json(p + '.mcmeta', meta)
        return self


def font(name, size):
    return ImageFont.truetype(f'{FONT_DIR}/{name}.ttf', size)


# ---------- 회전 ----------
def rx(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def ry(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def rz(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def euler(R):
    """R = Rz·Ry·Rx 분해 (26.4 CuboidRotation.EulerXYZRotation 과 같은 순서)."""
    y = math.asin(max(-1, min(1, -R[2, 0])))
    if abs(math.cos(y)) > 1e-6:
        x, z = math.atan2(R[2, 1], R[2, 2]), math.atan2(R[1, 0], R[0, 0])
    else:
        x, z = math.atan2(-R[1, 2], R[1, 1]), 0
    return [round(math.degrees(v), 4) for v in (x, y, z)]


FACES = ('north', 'south', 'east', 'west', 'up', 'down')


class Model:
    def __init__(self, particle='concrete'):
        self.el, self.tex = [], {'particle': f'rift:block/{particle}'}
        self.R, self.t = np.eye(3), np.zeros(3)
        self.ambient = True
        self.display = None

    def _key(self, tex):
        k = tex.replace('/', '_')
        self.tex[k] = tex if ':' in tex else f'rift:block/{tex}'
        return '#' + k

    def at(self, R=None, t=(0, 0, 0)):
        """이후 요소에 적용할 강체 변환. at() 로 초기화."""
        self.R = np.eye(3) if R is None else R
        self.t = np.array(t, float)
        return self

    def box(self, x0, y0, z0, x1, y1, z1, tex, emit=0, R=None, o=None, uv=None, faces=FACES, fit=False, over=None, shade=None):
        """R/o: 요소 자체 회전과 회전축. uv: {면:[u0,v0,u1,v1]} 또는 공통. fit: 면 전체에 텍스처를 맞춤.
        over: {면: 텍스처} 면별 교체."""
        a, b = np.minimum((x0, y0, z0), (x1, y1, z1)).astype(float), np.maximum((x0, y0, z0), (x1, y1, z1)).astype(float)
        o = np.array(o if o is not None else (a + b) / 2, float)
        Rl = np.eye(3) if R is None else R
        Rt = self.R @ Rl
        # v -> self.R(Rl(v-o)+o)+t  ==  Rt(v-o) + p,  p = self.R·o + t
        p = self.R @ o + self.t
        A, B = a - o + p, b - o + p
        if A.min() > -16.05 and B.max() < 32.05:
            A, B = np.clip(A, -16, 32), np.clip(B, -16, 32)
        if A.min() < -16.001 or B.max() > 32.001:
            # 회전축을 옮겨도 결과는 같다: 상자를 s 만큼 밀고 축을 p+w 로 잡으면 s = w - R^-1·w
            for k in range(1, 60):
                for w in np.vstack((np.eye(3), -np.eye(3))) * k:
                    s = w - Rt.T @ w
                    if (A + s).min() >= -16 and (B + s).max() <= 32:
                        A, B, p = A + s, B + s, p + w
                        break
                else:
                    continue
                break
        if A.min() < -16.001 or B.max() > 32.001:
            import traceback; print(traceback.extract_stack()[-2]); ERR.append(1)
            return self
            raise ValueError(f'요소가 허용 범위를 벗어남: {A} {B}')
        e = {'from': [round(v, 4) for v in A], 'to': [round(v, 4) for v in B], 'faces': {}}
        if not np.allclose(Rt, np.eye(3)):
            r = euler(Rt)
            e['rotation'] = {'origin': [round(v, 4) for v in p], 'x': r[0], 'y': r[1], 'z': r[2]}
        if emit:
            e['light_emission'] = emit
        if shade:
            e['shade_direction_override'] = shade
        d = b - a
        size = {'north': (d[0], d[1]), 'south': (d[0], d[1]), 'east': (d[2], d[1]), 'west': (d[2], d[1]), 'up': (d[0], d[2]), 'down': (d[0], d[2])}
        for f in faces:
            w, h = size[f]
            if w <= 1e-6 or h <= 1e-6:
                continue
            if isinstance(uv, dict):
                q = uv.get(f)
            else:
                q = uv
            if q is None:
                if fit or w > 16 or h > 16:
                    q = [0, 0, 16, 16] if fit else [0, 0, min(w, 16), min(h, 16)]
                else:
                    u0 = {'north': 16 - b[0], 'south': a[0], 'east': 16 - b[2], 'west': a[2], 'up': a[0], 'down': a[0]}[f] % 16
                    v0 = {'up': a[2], 'down': 16 - b[2]}.get(f, 16 - b[1]) % 16
                    u0, v0 = min(u0, 16 - w), min(v0, 16 - h)
                    q = [u0, v0, u0 + w, v0 + h]
            t = (over or {}).get(f, tex)
            if t is None:
                continue
            e['faces'][f] = {'texture': self._key(t), 'uv': [round(v, 4) for v in q]}
        self.el.append(e)
        return self

    def oct(self, cx, cz, r, y0, y1, tex, axis='y', emit=0, caps=True):
        """팔각기둥: 폭 2r, 두께 2r·tan(22.5°) 판 4장을 45°씩 돌려 겹친다."""
        k = r * math.tan(math.radians(22.5))
        fs = FACES if caps else FACES[:4]
        for i in range(2):
            for q in ((r, k), (k, r)):
                e = 0.004 * (i * 2 + (q[0] == k))
                if axis == 'y':
                    self.box(cx - q[0], y0 - e, cz - q[1], cx + q[0], y1 + e, cz + q[1], tex, R=ry(45 * i) if i else None, o=(cx, (y0 + y1) / 2, cz), emit=emit, faces=fs)
                elif axis == 'z':
                    self.box(cx - q[0], cz - q[1], y0 - e, cx + q[0], cz + q[1], y1 + e, tex, R=rz(45 * i) if i else None, o=(cx, cz, (y0 + y1) / 2), emit=emit)
                else:
                    self.box(y0 - e, cx - q[0], cz - q[1], y1 + e, cx + q[0], cz + q[1], tex, R=rx(45 * i) if i else None, o=((y0 + y1) / 2, cx, cz), emit=emit)
        return self

    def json(self):
        j = {'textures': self.tex, 'elements': self.el}
        if not self.ambient:
            j['ambientocclusion'] = False
        if self.display:
            j['display'] = self.display
        return j

    def save(self, name, folder='block'):
        save_json(f'{ASSETS}/models/{folder}/{name}.json', self.json())
        return self


ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def item_def(name, model):
    save_json(f'{ASSETS}/items/{name}.json', {'model': {'type': 'minecraft:model', 'model': model}})


def cube(name, ko, tex=None, top=None, light=0, h=16, spin=False):
    """정육면체 재질 블록. h<16 이면 낮은 도로면. spin 이면 자리마다 다른 쪽으로 돌려 놓아 금과 얼룩이 줄지어 보이지 않는다."""
    tex = tex or name
    m = Model(tex)
    m.box(0, 0, 0, 16, h, 16, tex, over={'up': top or tex}, emit=light)
    for f, e in m.el[0]['faces'].items():
        if f != 'up' or h == 16:
            e['cullface'] = f
    m.save(name)
    save_json(f'{ASSETS}/blockstates/{name}.json', {'variants': {'': [{'model': f'rift:block/{name}', 'y': a} for a in (0, 90, 180, 270)] if spin else {'model': f'rift:block/{name}'}}})
    item_def(name, f'rift:block/{name}')
    blocks[name] = {'kind': 'cube' if h == 16 else 'low', 'light': light, 'height': h}
    lang[f'block.rift.{name}'] = ko


def prop(name, ko, model, shape=((0, 0, 0, 16, 16, 16),), light=0, solid=True):
    """방향이 있는 소품 블록. 모델 정면은 북쪽(-z)."""
    model.save(name)
    save_json(f'{ASSETS}/blockstates/{name}.json', {'variants': {f'facing={d}': {'model': f'rift:block/{name}', **({'y': r} if r else {})} for d, r in ROT.items()}})
    item_def(name, f'rift:block/{name}')
    blocks[name] = {'kind': 'prop', 'light': light, 'solid': solid, 'shape': [list(s) for s in shape]}
    lang[f'block.rift.{name}'] = ko


def framed(name, ko, base, edges, glass, light=0):
    """창틀이 이어지는 블록. 속성: facing, lit, left/right/top/bottom(그쪽에 틀이 있는가)."""
    for k, m in base.items():
        m.save(f'{name}_{k}')
    for k, m in edges.items():
        m.save(f'{name}_{k}')
    parts = []
    for d, r in ROT.items():
        y = {'y': r} if r else {}
        for k in base:
            parts.append({'when': {'facing': d, 'lit': 'true' if k == 'lit' else 'false'}, 'apply': {'model': f'rift:block/{name}_{k}', **y}})
        for k in edges:
            parts.append({'when': {'facing': d, k: 'true'}, 'apply': {'model': f'rift:block/{name}_{k}', **y}})
    save_json(f'{ASSETS}/blockstates/{name}.json', {'multipart': parts})
    item_def(name, f'rift:block/{name}_{list(base)[0]}')
    blocks[name] = {'kind': 'framed', 'light': light, 'glass': glass}
    lang[f'block.rift.{name}'] = ko


def finish():
    save_json(f'{RES}/rift_blocks.json', blocks)
    old = {}
    p = f'{ASSETS}/lang/ko_kr.json'
    base = json.load(open(f'{os.path.dirname(__file__)}/lang_base.json', encoding='utf-8'))
    base.update(lang)
    save_json(p, base)
    save_json(f'{ASSETS}/lang/en_us.json', base)
