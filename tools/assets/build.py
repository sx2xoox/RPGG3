import shutil, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import kit
for d in ('models', 'textures', 'blockstates', 'items', 'lang', 'font', 'mob'):
    shutil.rmtree(f'{kit.ASSETS}/{d}', ignore_errors=True)
import importlib, time
TOOK = []
# 그림만 만들고 블록 목록은 건드리지 않는 오래 걸리는 것들. 따로 떼어 함께 돌린다
import multiprocessing
CTX = multiprocessing.get_context('fork'); APART = {'gear', 'front', 'shop', 'worldmap', 'relics'}; JOBS = []
def apart(m):
    n = len(kit.blocks), len(kit.ERR); importlib.import_module(m).make()
    assert n == (len(kit.blocks), len(kit.ERR)), f'{m} 은 블록을 더하므로 따로 돌릴 수 없다'
for m in ('materials', 'signs', 'props', 'weapons', 'gear', 'hud', 'mobs', 'erosion', 'districts', 'rides', 'shop', 'relics', 'metro', 'ruin', 'ruinmobs', 'workshop', 'fishing', 'wreck', 'front', 'perks', 'worldmap', 'home', 'outfits', 'suits', 'mall', 'people', 'traffic', 'alarm', 'bosses', 'archon', 'elites', 'fair', 'tunnel', 'park', 'boats', 'codex', 'weekly', 'sounds'):
    if os.path.exists(f'{os.path.dirname(os.path.abspath(__file__))}/{m}.py'):
        mod = importlib.import_module(m)
        if m in APART:
            p = CTX.Process(target=apart, args=(m,)); p.start(); JOBS.append((m, p)); continue
        t = time.time(); mod.make(); TOOK.append((round(time.time() - t, 1), m))
for m, p in JOBS:
    p.join()
    if p.exitcode: raise SystemExit(f'{m} 이(가) 멈췄다')
kit.finish()
print(len(kit.blocks), 'blocks'); print('오래 걸린 것', sorted(TOOK)[-12:])
if kit.ERR:
    raise SystemExit(f'잘못된 것 {len(kit.ERR)}개: {kit.ERR}')

# 통째로 투명한 그림은 게임에서 조용히 안 보이기만 하므로 여기서 잡는다
import glob
from PIL import Image
empty = [f for f in glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/rift/textures/**/*.png'), recursive=True) if Image.open(f).convert('RGBA').getchannel('A').getbbox() is None]
assert not empty, f'빈 그림: {empty}'

# 아틀라스는 가장 잘게 어긋난 그림에 맞춰 밉맵을 버린다. 그러면 멀리 있는 벽이 자글거리므로 모두 16 의 배수로 키워 둔다
for f in glob.glob(os.path.join(kit.ASSETS, 'textures/block/*.png')) + glob.glob(os.path.join(kit.ASSETS, 'textures/item/*.png')):
    im = Image.open(f); k = 1
    while k * im.width % 16 or k * im.height % 16:
        k *= 2
    if k > 1:
        im.resize((im.width * k, im.height * k), Image.NEAREST).save(f)
