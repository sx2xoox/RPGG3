import shutil, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import kit
for d in ('models', 'textures', 'blockstates', 'items', 'lang', 'font', 'mob'):
    shutil.rmtree(f'{kit.ASSETS}/{d}', ignore_errors=True)
import importlib
for m in ('materials', 'signs', 'props', 'weapons', 'hud', 'mobs'):
    if os.path.exists(f'{os.path.dirname(os.path.abspath(__file__))}/{m}.py'):
        importlib.import_module(m).make()
kit.finish()
print(len(kit.blocks), 'blocks')
if kit.ERR:
    raise SystemExit(f'범위를 벗어난 모델 요소 {len(kit.ERR)}개')
