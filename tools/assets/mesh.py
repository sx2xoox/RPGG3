"""몬스터 메시 도구. 단위는 1/16 블록, y 위, 앞은 -z, 몬스터의 오른쪽이 +x.

바닐라 엔티티 모델과 달리 면마다 자기 그림을 갖고, 끝이 좁아지는 상자·결정·임의 각도를 쓴다.
본(bone)별 사각형 목록을 JSON 으로 내보내고, 게임이 본을 움직여 그린다.
"""
import random
from kit import *


def norm(v): v = np.array(v, float); return v / (np.linalg.norm(v) or 1)


def rot(x=0, y=0, z=0):
    x, y, z = np.radians([x, y, z]); cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


class Mesh:
    def __init__(self, name, seed=1):
        self.name, self.seed = name, seed
        self.bones, self.order, self.faces = {}, [], []

    def bone(self, name, pivot, parent=None):
        self.bones[name] = (parent, np.array(pivot, float)); self.order.append(name); return name

    def quad(self, bone, p, mat, size=None, **o):
        """p: 바깥에서 볼 때 왼위, 왼아래, 오른아래, 오른위. o: 그림 옵션."""
        p = [np.array(v, float) for v in p]
        if size is None:
            w = (np.linalg.norm(p[3] - p[0]) + np.linalg.norm(p[2] - p[1])) / 2; h = (np.linalg.norm(p[1] - p[0]) + np.linalg.norm(p[2] - p[3])) / 2
            size = max(1, round(w)), max(1, round(h))
        n = np.cross(p[1] - p[0], p[3] - p[0]) + np.cross(p[3] - p[2], p[1] - p[2])
        self.faces.append(dict(bone=bone, p=p, n=norm(n), mat=mat, size=size, o=o))

    def hexa(self, bone, v, mat, over={}, skip='', **o):
        """v: 아래 네 점(앞왼, 앞오, 뒤오, 뒤왼 — 앞(-z)에서 볼 때 왼쪽이 +x)과 위 네 점."""
        a, b, c, d, A, B, C, D = v
        for k, q in dict(front=(A, a, b, B), left=(B, b, c, C), back=(C, c, d, D), right=(D, d, a, A), top=(D, A, B, C), bottom=(a, d, c, b)).items():
            if k not in skip.split():
                x = over.get(k, {}); self.quad(bone, q, x.get('mat', mat), **{**o, **{i: j for i, j in x.items() if i != 'mat'}})

    def box(self, bone, c, s, mat, r=(0, 0, 0), top=(1, 1), shift=(0, 0), about=None, **o):
        """가운데 c, 크기 s. top: 윗면 (가로,세로) 배율, shift: 윗면을 민 거리. about: 회전 중심."""
        c, h = np.array(c, float), np.array(s, float) / 2; R = rot(*r); o0 = c if about is None else np.array(about, float)
        L = [(1, -1), (-1, -1), (-1, 1), (1, 1)]
        v = [(x * h[0], -h[1], z * h[2]) for x, z in L] + [(x * h[0] * top[0] + shift[0], h[1], z * h[2] * top[1] + shift[1]) for x, z in L]
        self.hexa(bone, [R @ (np.array(q) + c - o0) + o0 for q in v], mat, **o)

    def limb(self, bone, p0, p1, a, b, mat, roll=0, **o):
        """p0(아래)에서 p1(위)로 뻗은 기둥. a,b: 양 끝의 (좌우, 앞뒤) 두께."""
        p0, p1 = np.array(p0, float), np.array(p1, float); y = norm(p1 - p0)
        x = norm(np.array([1, 0, 0]) - y * y[0]) if abs(y[0]) < .95 else norm(np.cross(y, [0, 0, 1])); z = np.cross(x, y)
        if roll: t = np.radians(roll); x, z = x * np.cos(t) + z * np.sin(t), z * np.cos(t) - x * np.sin(t)
        L = [(1, -1), (-1, -1), (-1, 1), (1, 1)]
        self.hexa(bone, [p0 + x * i * a[0] / 2 + z * k * a[1] / 2 for i, k in L] + [p1 + x * i * b[0] / 2 + z * k * b[1] / 2 for i, k in L], mat, **o)

    def crystal(self, bone, base, d, length, r, n=5, waist=.66, bulge=1.05, twist=.3, mat='crystal', **o):
        """밑동이 좁고 허리가 굵은 다각 결정."""
        base, d = np.array(base, float), norm(d); u = norm(np.cross(d, [.31, .2, .93])); v = np.cross(d, u)
        ring = lambda t, k: [base + d * length * t + (u * np.cos(twist + 2 * np.pi * i / n) + v * np.sin(twist + 2 * np.pi * i / n)) * r * k for i in range(n)]
        A, B, tip = ring(0, .75), ring(waist, bulge), base + d * length
        for i in range(n):
            j = (i + 1) % n; f = i * 5 % n / max(1, n - 1)
            self.quad(bone, (B[i], A[i], A[j], B[j]), mat, facet=f, part=0, **o); self.quad(bone, (tip, B[i], B[j], tip), mat, facet=f, part=1, **o)

    # ---- 출력 ----
    def atlas(self, W=256):
        x = y = row = 0; order = sorted(range(len(self.faces)), key=lambda i: -self.faces[i]['size'][1])
        for i in order:
            w, h = self.faces[i]['size']
            if x + w + 1 > W: x, y, row = 0, y + row + 1, 0
            self.faces[i]['uv'] = (x, y); x += w + 1; row = max(row, h)
        H = 32
        while H < y + row: H *= 2
        return W, H

    def paint(self, painter, suffix='', phase=1, W=256):
        W, H = self.atlas(W); T, G = Image.new('RGBA', (W, H)), Image.new('RGBA', (W, H))
        for i, f in enumerate(self.faces):
            w, h = f['size']; b, g = painter(f['mat'], w, h, random.Random(self.seed * 7919 + i), phase, **f['o'])
            T.paste(b, f['uv']); f['glow'] = f.get('glow', False) or g.getbbox() is not None; G.paste(g, f['uv'])
        d = f'{ASSETS}/textures/mob'; os.makedirs(d, exist_ok=True)
        T.save(f'{d}/{self.name}{suffix}.png'); G.save(f'{d}/{self.name}{suffix}_glow.png'); self.T, self.G, self.WH = T, G, (W, H)

    def uvs(self, f):
        (x, y), (w, h) = f['uv'], f['size']; return [(x, y), (x, y + h), (x + w, y + h), (x + w, y)]

    def export(self):
        W, H = self.WH; out = []
        for n in self.order:
            par, piv = self.bones[n]; q = []
            for f in self.faces:
                if f['bone'] == n:
                    for v, (a, b) in zip(f['p'], self.uvs(f)): q += [round(float(t), 3) for t in v - piv] + [round(a / W, 5), round(b / H, 5)]
                    q += [round(float(t), 3) for t in f['n']] + [2 if f['mat'] == 'crystal' or f['o'].get('bright') else int(f['glow'])]      # 2: 스스로 밝아 주변 어둠을 타지 않는다
            out.append(dict(n=n, p=self.order.index(par) if par else -1, o=[round(float(t), 3) for t in piv], q=q))
        save_json(f'{ASSETS}/mob/{self.name}.json', dict(bones=out))

    def preview(self, path, yaw=35, pitch=8, size=(560, 560), scale=None, pose=None, clear=False):
        """확인용 그림. 게임과 같은 방식으로 본을 풀어 z 버퍼로 찍는다. pose: 본 -> (회전, 이동)."""
        S, Hh = size; pose = pose or {}; M = {}
        for n in self.order:
            par, piv = self.bones[n]; r, t = pose.get(n, ((0, 0, 0), (0, 0, 0))); PR, Pt = M[par] if par else (np.eye(3), np.zeros(3))
            R = PR @ rot(*r); M[n] = (R, PR @ (piv + np.array(t, float)) + Pt - R @ piv)
        V = rot(x=pitch) @ rot(y=180 + yaw); pts = [[V @ (M[f['bone']][0] @ v + M[f['bone']][1]) for v in f['p']] for f in self.faces]
        A = np.array(pts).reshape(-1, 3); lo, hi = A.min(0), A.max(0); k = scale or min((S - 30) / (hi[0] - lo[0]), (Hh - 30) / (hi[1] - lo[1])); ox, oy = S / 2 - k * (lo[0] + hi[0]) / 2, Hh / 2 + k * (lo[1] + hi[1]) / 2
        img = np.full((Hh, S, 3), (224, 221, 209), float); zb = np.full((Hh, S), -1e9); T, G = np.array(self.T, float), np.array(self.G, float); L = norm((-.45, .8, .5))
        for f, q in zip(self.faces, pts):
            uv = self.uvs(f); n = V @ (M[f['bone']][0] @ f['n']); sh = .62 + .42 * max(0, float(n @ L))
            for tri in ((0, 1, 2), (0, 2, 3)):
                P = np.array([(ox + k * q[i][0], oy - k * q[i][1], q[i][2]) for i in tri]); U = np.array([uv[i] for i in tri], float)
                x0, y0 = np.maximum(np.floor(P[:, :2].min(0)).astype(int), 0); x1, y1 = np.minimum(np.ceil(P[:, :2].max(0)).astype(int) + 1, (S, Hh))
                den = (P[1, 1] - P[2, 1]) * (P[0, 0] - P[2, 0]) + (P[2, 0] - P[1, 0]) * (P[0, 1] - P[2, 1])
                if x1 <= x0 or y1 <= y0 or abs(den) < 1e-6: continue
                X, Y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
                a = ((P[1, 1] - P[2, 1]) * (X - P[2, 0]) + (P[2, 0] - P[1, 0]) * (Y - P[2, 1])) / den; b = ((P[2, 1] - P[0, 1]) * (X - P[2, 0]) + (P[0, 0] - P[2, 0]) * (Y - P[2, 1])) / den; c = 1 - a - b
                Z = a * P[0, 2] + b * P[1, 2] + c * P[2, 2]; tu = np.clip(a * U[0, 0] + b * U[1, 0] + c * U[2, 0], uv[0][0], uv[2][0] - 1).astype(int); tv = np.clip(a * U[0, 1] + b * U[1, 1] + c * U[2, 1], uv[0][1], uv[2][1] - 1).astype(int)
                ok = (a >= -1e-3) & (b >= -1e-3) & (c >= -1e-3) & (Z > zb[y0:y1, x0:x1]) & (T[tv, tu, 3] > 20)
                g = G[tv, tu]; ga = g[..., 3:] / 255; col = np.minimum(255, T[tv, tu, :3] * sh * (1 - ga * .0) + g[..., :3] * ga)
                img[y0:y1, x0:x1][ok] = col[ok]; zb[y0:y1, x0:x1][ok] = Z[ok]
        if clear: Image.fromarray(np.dstack((img, (zb > -1e8) * 255)).astype('uint8')).save(path); return
        Image.fromarray(img.astype('uint8')).save(path)
