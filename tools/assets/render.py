"""모델을 정지 그림으로 그린다: 장비 화면의 큰 그림과 칸 그림. 게임 속 모델과 같은 자료라 모양이 어긋나지 않는다."""
from kit import *
from PIL import ImageFilter

SS = 3
CORNERS = {'north': '110 100 000 010', 'south': '011 001 101 111', 'west': '010 000 001 011', 'east': '111 101 100 110', 'up': '010 011 111 110', 'down': '001 000 100 101'}
UV = ((0, 0), (0, 1), (1, 1), (1, 0))


def _tex(ref, m, cache={}):
    r = m.tex[ref[1:]]
    if r not in cache:
        im = Image.open(f"{ASSETS}/textures/{r.split(':')[1]}.png").convert('RGBA'); w = im.width; cache[r] = np.asarray(im, float)
    return cache[r]


def faces(m):
    """(꼭짓점 4, 텍스처 좌표 4, 그림, 발광)"""
    for e in getattr(m, 'el', ()):
        a, b = np.array(e['from']), np.array(e['to']); r = e.get('rotation')
        R = rz(r['z']) @ ry(r['y']) @ rx(r['x']) if r else np.eye(3); o = np.array(r['origin']) if r else np.zeros(3)
        for f, d in e['faces'].items():
            p = np.array([[b[i] if c == '1' else a[i] for i, c in enumerate(k)] for k in CORNERS[f].split()])
            u0, v0, u1, v1 = (x / 16 for x in d['uv'])
            yield (p - o) @ R.T + o, [(u0 + (u1 - u0) * u, v0 + (v1 - v0) * v) for u, v in UV], _tex(d['texture'], m), e.get('light_emission', 0) > 0
    for p, c in getattr(m, 'tris', ()):
        yield np.array(p, float), [(0, 0)] * 3, np.array([[rgb(c)]], float), True
    if hasattr(m, 'WH'):      # 본이 있는 메시(탈것)
        T = np.maximum(np.asarray(m.T, float), np.asarray(m.G, float)); W, H = m.WH
        for f in m.faces: yield np.array(f['p']), [(u / W, v / H) for u, v in m.uvs(f)], T, bool(f.get('glow'))


def shot(m, w, h, az, el, pad=.06, roll=0, glow=.55):
    a, t = math.radians(az), math.radians(el)
    fwd = -np.array([math.cos(t) * math.cos(a), math.sin(t), math.cos(t) * math.sin(a)]); right = np.cross(fwd, (0, 1, 0)); right /= np.linalg.norm(right); up = np.cross(right, fwd)
    c, s = math.cos(math.radians(roll)), math.sin(math.radians(roll)); right, up = right * c + up * s, up * c - right * s
    B = np.stack([right, up, fwd]); F = [(p @ B.T, uv, tx, em) for p, uv, tx, em in faces(m)]
    P = np.vstack([f[0] for f in F]); lo, hi = P.min(0), P.max(0); W, H = w * SS, h * SS
    k = min(W * (1 - 2 * pad) / (hi[0] - lo[0]), H * (1 - 2 * pad) / (hi[1] - lo[1])); mid = (lo + hi) / 2
    z = np.full((H, W), 1e9); out = np.zeros((H, W, 4)); lit = np.zeros((H, W)); face = np.zeros((H, W), int)
    L = np.array([-.45, .75, -.6]); L /= np.linalg.norm(L)
    for idx, (p, uv, tx, em) in enumerate(F):
        q = np.stack([(p[:, 0] - mid[0]) * k + W / 2, H / 2 - (p[:, 1] - mid[1]) * k, p[:, 2] * k], 1)
        n = np.cross(p[1] - p[0], p[2] - p[0]); ln = np.linalg.norm(n)
        if ln < 1e-9: continue
        n /= ln; n = -n if n[2] > 0 else n; shade = 1.0 if em else .5 + .62 * max(0, float(n @ L)) + .1 * max(0, -n[2])
        for tri in (((0, 1, 2),) if len(p) == 3 else ((0, 1, 2), (0, 2, 3))):
            A, Bq, C = q[list(tri)]; x0, x1 = int(max(0, min(A[0], Bq[0], C[0]))), int(min(W - 1, max(A[0], Bq[0], C[0]) + 1)); y0, y1 = int(max(0, min(A[1], Bq[1], C[1]))), int(min(H - 1, max(A[1], Bq[1], C[1]) + 1))
            det = (Bq[0] - A[0]) * (C[1] - A[1]) - (C[0] - A[0]) * (Bq[1] - A[1])
            if abs(det) < 1e-9 or x1 < x0 or y1 < y0: continue
            yy, xx = np.mgrid[y0:y1 + 1, x0:x1 + 1]; xx = xx + .5; yy = yy + .5
            b = ((xx - A[0]) * (C[1] - A[1]) - (C[0] - A[0]) * (yy - A[1])) / det; g = ((Bq[0] - A[0]) * (yy - A[1]) - (xx - A[0]) * (Bq[1] - A[1])) / det
            d = A[2] + b * (Bq[2] - A[2]) + g * (C[2] - A[2]); T = [uv[i] for i in tri]
            u = T[0][0] + b * (T[1][0] - T[0][0]) + g * (T[2][0] - T[0][0]); v = T[0][1] + b * (T[1][1] - T[0][1]) + g * (T[2][1] - T[0][1])
            col = tx[np.clip((v * tx.shape[0]).astype(int), 0, tx.shape[0] - 1), np.clip((u * tx.shape[1]).astype(int), 0, tx.shape[1] - 1)]
            ok = (b >= -1e-6) & (g >= -1e-6) & (b + g <= 1 + 1e-6) & (d < z[y0:y1 + 1, x0:x1 + 1]) & (col[..., 3] > 25)
            c = np.clip(col[..., :3] * shade, 0, 255); s = (slice(y0, y1 + 1), slice(x0, x1 + 1))
            z[s][ok] = d[ok]; out[s][ok] = np.dstack([c, np.full(c.shape[:2], 255.)])[ok]; lit[s][ok] = em; face[s][ok] = idx + 1
    # 앞뒤가 크게 벌어지는 경계에 어두운 선: 작은 칸에서도 형태가 읽힌다
    step = k * .55; e = np.zeros((H, W), bool)
    for ax in (0, 1):
        for sh in (1, -1, 2, -2):
            e |= (np.roll(z, sh, ax) + step < z) & (out[..., 3] > 0)
    e &= lit < .5; out[e, :3] *= .5
    im = Image.fromarray(out.astype('uint8'))
    pm = out[..., :3] * (out[..., 3:] / 255); small = lambda x: np.asarray(Image.fromarray(np.clip(x, 0, 255).astype('uint8')).resize((w, h), Image.BOX), float)
    col, al = small(pm), small(out[..., 3])
    # 발광부 번짐
    gl = small(pm * lit[..., None]); R = max(2, w / 34); bl = np.asarray(Image.fromarray(gl.astype('uint8')).filter(ImageFilter.GaussianBlur(R)), float) * glow
    ga = bl.max(2); A = al + ga * (1 - al / 255); C = col + bl * (1 - al[..., None] / 255 * .85)
    return Image.fromarray(np.dstack([np.clip(C / np.maximum(A, 1)[..., None] * 255, 0, 255), np.clip(A, 0, 255)]).astype('uint8'))
