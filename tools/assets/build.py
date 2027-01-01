import shutil, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import kit
for d in ('models', 'textures', 'blockstates', 'items', 'lang', 'font', 'mob'):
    shutil.rmtree(f'{kit.ASSETS}/{d}', ignore_errors=True)
import importlib
for m in ('materials', 'signs', 'props', 'weapons', 'gear', 'hud', 'mobs', 'erosion', 'districts', 'rides', 'shop', 'relics', 'metro', 'ruin', 'ruinmobs', 'workshop', 'fishing', 'wreck', 'front', 'perks', 'worldmap', 'home', 'outfits', 'mall', 'people', 'traffic', 'alarm', 'sounds'):
    if os.path.exists(f'{os.path.dirname(os.path.abspath(__file__))}/{m}.py'):
        importlib.import_module(m).make()
kit.finish()
print(len(kit.blocks), 'blocks')
if kit.ERR:
    raise SystemExit(f'범위를 벗어난 모델 요소 {len(kit.ERR)}개')

# 통째로 투명한 그림은 게임에서 조용히 안 보이기만 하므로 여기서 잡는다
import glob
from PIL import Image
empty = [f for f in glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/rift/textures/**/*.png'), recursive=True) if Image.open(f).convert('RGBA').getchannel('A').getbbox() is None]
assert not empty, f'빈 그림: {empty}'
