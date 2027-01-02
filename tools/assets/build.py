import shutil, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import kit
for d in ('models', 'textures', 'blockstates', 'items', 'lang', 'font', 'mob'):
    shutil.rmtree(f'{kit.ASSETS}/{d}', ignore_errors=True)
import importlib, time
TOOK = []
for m in ('materials', 'signs', 'props', 'weapons', 'gear', 'hud', 'mobs', 'erosion', 'districts', 'rides', 'shop', 'relics', 'metro', 'ruin', 'ruinmobs', 'workshop', 'fishing', 'wreck', 'front', 'perks', 'worldmap', 'home', 'outfits', 'suits', 'mall', 'people', 'traffic', 'alarm', 'bosses', 'archon', 'elites', 'fair', 'tunnel', 'park', 'boats', 'codex', 'sounds'):
    if os.path.exists(f'{os.path.dirname(os.path.abspath(__file__))}/{m}.py'):
        t = time.time(); importlib.import_module(m).make(); TOOK.append((round(time.time() - t, 1), m))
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
