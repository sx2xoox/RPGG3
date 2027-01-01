"""소리 묶음. 파일은 마인크래프트 원본 소리를 겹치고 높낮이를 바꿔 쓴다.
한 소리는 여러 겹이고, 겹마다 'name', 'name.2x', 'name.3x' 으로 저장된다. client/fx/Sounds.java 가 있는 만큼 함께 튼다."""
import glob, json, os
from kit import *

# 겹: (파일, 크기, 높낮이). 파일 끝 '#n' 은 1..n 번 가운데 하나를 고른다
S = {
    'shot': [('mob/breeze/wind_burst#3', .35, 1.7), ('item/crossbow/shoot#3', .55, 1.5), ('random/explode#4', .16, 2)],
    'shot_hot': [('mob/breeze/wind_burst#3', .45, 1.35), ('item/crossbow/shoot#3', .55, 1.2), ('random/explode#4', .26, 1.7)],
    'rail': [('item/trident/thunder#2', .5, 1.9), ('random/explode#4', .5, 1.6), ('block/beacon/deactivate', .5, 2)],
    'lob': [('tile/piston/out', .7, .7), ('entity/wind_charge/wind_burst#3', .5, .8)],
    'blast': [('random/explode#4', .8, 1.15), ('block/amethyst_cluster/break#4', .5, .7)],
    'dry': [('random/click', .4, 1.8)],
    'reload': [('item/crossbow/loading_start', .7, 1.3)],
    'reload_end': [('item/crossbow/loading_end', .8, 1.25), ('tile/piston/in', .16, 2)],
    'hit': [('item/trident/pierce#3', .35, 1.5)],
    'crit': [('item/trident/pierce#3', .45, 1.2), ('block/amethyst_cluster/break#4', .6, 1.5)],
    'weak': [('block/amethyst_cluster/break#4', .8, 1.1), ('item/trident/pierce#3', .3, 1.7)],
    'blocked': [('item/shield/block#5', .45, 1.4)],
    'kill': [('random/successful_hit', .35, .8), ('block/amethyst/place#4', .6, .7)],
    'blade': [('item/spear/attack#3', .7, 1.15), ('item/trident/throw#2', .3, 1.5)],
    'blade_hit': [('item/spear/hit#3', .7, .95)],
    'shock': [('item/trident/thunder#2', .3, 1.7), ('block/conduit/attack#3', .8, 1.4)],
    'burst': [('random/explode#4', .7, .8), ('entity/wind_charge/wind_burst#3', .7, .6), ('item/mace/smash_ground_heavy', .6, .9)],
    'ward': [('block/beacon/activate', .5, 1.7), ('item/armor/equip_netherite#4', .7, 1.2)],
    'parry': [('item/shield/block#5', .9, .85), ('block/amethyst_cluster/break#4', .9, .8), ('mob/breeze/deflect#3', .6, 1.2)],
    'dash': [('mob/breeze/jump#2', .4, 1.5), ('item/spear/lunge#3', .5, 1.3)],
    'drone_up': [('block/beacon/activate', .35, 2)],
    'drone': [('item/crossbow/shoot#3', .26, 1.95), ('block/conduit/short#9', .3, 1.8)],
    'pull': [('mob/breeze/inhale#2', .7, .8), ('block/respawn_anchor/deplete#2', .5, .7), ('item/mace/smash_air#3', .5, .7)],
    'struck': [('item/mace/smash_air#3', .5, .9), ('item/armor/equip_iron#6', .5, .7)],
    # 몬스터: 예고 동작마다 다른 소리로 귀로도 피할 수 있게
    'mob.hound.1': [('mob/ravager/idle#8', .5, 1.6), ('block/amethyst/resonate#4', .4, 1.3)],
    'mob.hound.2': [('mob/ravager/bite#3', .8, 1.4)],
    'mob.sentinel.1': [('block/respawn_anchor/charge#3', .7, 1.3), ('block/copper_bulb/toggle', .8, .7)],
    'mob.sentinel.lock': [('block/copper_bulb/toggle', 1, 1.8)],
    'mob.bulwark.4': [('mob/ravager/idle#8', .8, .6), ('block/heavy_core/step#4', .8, .6)],
    'mob.bulwark.5': [('mob/ravager/roar#4', .6, .7)],
    'mob.colossus.4': [('mob/warden/agitated_#6', .8, .8), ('block/chain/break#4', .8, .5)],
    'mob.colossus.5': [('block/chain/break#4', 1, .5), ('mob/warden/agitated_#6', .6, 1.1)],
    'mob.colossus.6': [('mob/warden/roar_#5', .6, .8)],
    'mob.colossus.7': [('block/copper_bulb/toggle', 1, .8), ('block/beacon/activate', .7, .7)],
    'mob.colossus.amber': [('block/copper_bulb/toggle', 1, 1.1), ('block/beacon/deactivate', .8, .8)],
    'mob.colossus.8': [('block/respawn_anchor/charge#3', .9, .6), ('block/amethyst/resonate#4', 1, .6)],
    'mob.colossus.9': [('mob/warden/roar_#5', 1, .6), ('random/explode#4', .6, .6)],
    'mob.crawler.4': [('block/chain/step#6', 1, .7), ('mob/ravager/idle#8', .5, 1.3)],
    'mob.crawler.5': [('block/chain/break#4', .9, .8)],
    'mob.crawler.6': [('block/iron_door/open#4', .6, 1.5), ('block/chain/step#6', 1, 1.3)],
    'mob.dynamo.4': [('block/respawn_anchor/charge#3', .8, .8), ('block/copper_bulb/toggle', .8, .6)],
    'mob.dynamo.5': [('block/beacon/activate', .9, .6), ('block/respawn_anchor/charge#3', .9, .5)],
    'mob.dynamo.6': [('block/beacon/deactivate', .9, .8)],
    'mob.dozer.4': [('mob/ravager/roar#4', .5, .5), ('minecart/base', .7, .5)],
    'mob.dozer.5': [('tile/piston/in', .9, .5), ('block/heavy_core/step#4', .8, .6)],
    'mob.dozer.6': [('item/armor/equip_netherite#4', 1, .5), ('random/fizz', .4, .7)],
    'mob.dozer.7': [('minecart/base', .8, .8), ('block/chain/step#6', .8, .7)],
    'mob.lasttrain.4': [('tile/piston/in', 1, .4), ('block/chain/break#4', .8, .5)],
    'mob.lasttrain.5': [('block/chain/break#4', 1, .5), ('mob/warden/agitated_#6', .6, .9)],
    'mob.lasttrain.6': [('block/deepslate/break#4', 1, .5), ('mob/warden/agitated_#6', .7, .7)],
    'mob.lasttrain.7': [('item/goat_horn/call3', .8, .55), ('minecart/base', .9, .5)],
    'mob.lasttrain.8': [('mob/ravager/roar#4', .8, .5), ('random/fizz', .5, .5)],
    'mob.lasttrain.9': [('mob/warden/roar_#5', 1, .5), ('item/goat_horn/call3', .7, .45)],
    'mob.lasttrain.10': [('item/armor/equip_netherite#4', 1, .4), ('random/explode#4', .5, .6)],
    'mob.lasttrain.11': [('random/fizz', .8, .5), ('item/elytra/elytra_loop', .5, 1.5)],
    'mob.wreck.4': [('tile/piston/in', 1, .35), ('block/chain/break#4', .9, .45)],
    'mob.wreck.5': [('item/armor/equip_netherite#4', 1, .35), ('mob/warden/agitated_#6', .6, .6)],
    'mob.wreck.6': [('block/chain/break#4', 1, .4), ('block/respawn_anchor/charge#3', .8, .6)],
    'mob.wreck.7': [('minecart/base', .8, .45), ('block/chain/step#6', 1, .5)],
    'mob.wreck.8': [('block/iron_door/open#4', 1, .4), ('tile/piston/in', .9, .5)],
    'mob.wreck.9': [('mob/warden/roar_#5', 1, .45), ('item/goat_horn/call3', .9, .4)],
    'mob.wreck.10': [('mob/ravager/roar#4', .9, .4), ('random/fizz', .5, .4)],
    'mob.wreck.11': [('item/goat_horn/call3', 1, .45), ('minecart/base', 1, .4)],
    'mob.wreck.12': [('random/explode#4', .6, .5), ('item/armor/equip_netherite#4', 1, .35)],
    'mob.wreck.13': [('item/goat_horn/call3', 1, .38), ('block/deepslate/break#4', 1, .4)],
    'honk': [('note/trumpet', .35, .79), ('note/trumpet', .3, 1)],
    'horn': [('item/goat_horn/call3', 1, .5)],
    'chain': [('block/chain/step#6', .9, .6)],
    'mark': [('block/copper_bulb/toggle', .5, 1.4)],
    'flame': [('mob/ghast/fireball4', .35, .6)],
    'nova': [('item/trident/thunder#2', .6, .8), ('block/conduit/attack#3', .9, .8)],
    'rock': [('item/mace/smash_air#3', .8, .5)],
    'ray': [('mob/warden/sonic_boom#4', .45, 1.6), ('item/trident/thunder#2', .3, 1.6)],
    'slam': [('item/mace/smash_ground_heavy', .9, .7), ('random/explode#4', .4, .6)],
    'spike': [('block/amethyst_cluster/place#4', .9, .6), ('block/deepslate/break#4', .9, .6)],
    'shatter': [('block/amethyst_cluster/break#4', 1, .7), ('random/glass#3', .5, .8), ('block/amethyst/break#4', .9, .6)],
    'bolt': [('item/trident/thunder#2', .6, 1.2)],
    # 전리품: 등급이 오를수록 울림이 길어진다
    'drop.0': [('block/amethyst/step#14', .5, .8)],
    'drop.1': [('block/amethyst/place#4', .6, 1)],
    'drop.2': [('block/amethyst/place#4', .7, 1.2), ('block/amethyst/shimmer', .5, 1.2)],
    'drop.3': [('block/amethyst/resonate#4', .9, .9), ('block/amethyst/shimmer', .6, 1.4)],
    'drop.4': [('block/amethyst/resonate#4', 1, .7), ('block/beacon/power#3', .6, 1.4), ('block/amethyst/shimmer', .8, 1)],
    'pickup': [('item/armor/equip_chain#6', .6, 1.3), ('random/pop', .2, .8)],
    'wire': [('item/crossbow/shoot#3', .6, 1.3), ('item/trident/thunder#2', .25, 1.9), ('item/trident/return#3', .7, 1.2)],
    'wire_miss': [('item/crossbow/shoot#3', .4, 1.5), ('item/crossbow/loading_end', .3, 1.4)],
    'wire_off': [('item/crossbow/loading_end', .5, 1.3), ('block/chain/step#6', .3, 1.4)],
    # 탈것
    'ride_on': [('block/copper_bulb/toggle', .6, .9), ('block/beacon/activate', .4, 1.6)],
    'engine': [('block/beacon/ambient', .9, 1)],
    'engine_wind': [('item/elytra/elytra_loop', .5, 1)],
    'bump': [('item/armor/equip_iron#6', .7, .6)],
    'crash': [('item/mace/smash_ground_heavy', .6, 1.1), ('item/armor/equip_netherite#4', 1, .6)],
    # 지하철
    'train_in': [('minecart/base', .7, .6), ('item/elytra/elytra_loop', .35, .7)],
    'train_out': [('item/elytra/elytra_loop', .3, .6), ('block/beacon/activate', .3, .6)],
    'train_open': [('block/iron_door/open#4', .5, .7), ('random/fizz', .15, 1.4)],
    'train_chime': [('note/icechime', .5, 1.2), ('note/icechime', .4, .95)],
    'train_run': [('minecart/inside', .9, 1)],
    # 상점
    'buy': [('item/bundle/drop_contents#3', .8, 1), ('item/armor/equip_leather#6', .5, 1.2)],
    'sell': [('item/bundle/insert#3', .9, 1), ('block/chain/step#6', .35, 1.5)],
    'use_kit': [('item/armor/equip_leather#6', .8, 1.1), ('item/bundle/remove_one#3', .7, 1.2)],
    'use_clip': [('item/crossbow/loading_end', .7, 1.1), ('item/armor/equip_chain#6', .5, 1.2)],
    'use_cell': [('block/respawn_anchor/charge#3', .5, 1.6), ('block/copper_bulb/toggle', .6, 1.3)],
    'forge': [('random/anvil_use', .5, 1.25), ('block/respawn_anchor/charge#3', .35, 1.7)],
    # 낚시
    'cast': [('entity/bobber/castfast', .5, .9), ('item/trident/throw1', .2, 1.5)],
    'plop': [('random/splash', .22, 1.5)],
    'nibble': [('entity/bobber/retrieve#3', .5, 1.3), ('random/splash', .2, 1.8), ('note/icechime', .35, 1.5)],
    'hooked': [('random/splash', .5, 1), ('item/crossbow/loading_end', .5, 1.3)],
    'snap': [('random/bowhit2', .4, 1.5), ('random/splash', .3, 1.3)],
    'reel': [('random/wood_click', .18, 2)],
    'load': [('block/iron_door/close#4', .35, 1.3), ('item/bundle/insert#3', .7, .9)],
    'deliver': [('item/bundle/drop_contents#3', .8, .9), ('block/amethyst/place#4', .5, 1.3)],
    'shutter': [('block/iron_door/close#4', .8, .5), ('block/chain/step#6', .6, .7)],
    'exit': [('block/iron_door/open#4', .7, .7), ('block/copper_bulb/toggle', .7, .8)],
    'escaped': [('block/amethyst/place#4', .6, 1.2), ('random/levelup', .25, 1.1)],
    'failed': [('block/beacon/deactivate', .7, .7), ('block/iron_door/close#4', .5, .5)],
    'level': [('block/amethyst/resonate#4', .8, 1.2), ('block/amethyst/place#4', .7, 1.5), ('block/beacon/power#3', .35, 1.7)],
    'message': [('block/amethyst/place#4', .5, 1.5), ('random/orb', .12, 1.6)],
    'send': [('random/wood_click', .3, 1.4), ('random/pop', .15, 1.5)],
    'tick': [('random/wood_click', .25, 1.7)],
    'equip': [('item/armor/equip_netherite#4', .9, 1), ('item/crossbow/loading_end', .5, .9)],
}
FAR = {'train_in', 'train_out', 'train_open', 'train_chime', 'shot', 'shot_hot', 'rail', 'lob', 'blast', 'shock', 'burst', 'ray', 'slam', 'shatter', 'bolt', 'drop.4'}


def make():
    have = None
    idx = glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/assets/indexes/*.json'))
    if idx: have = {k[len('minecraft/sounds/'):-4] for k in json.load(open(idx[0]))['objects'] if k.startswith('minecraft/sounds/')}
    out = {}
    for name, layers in S.items():
        for i, (f, vol, pitch) in enumerate(layers):
            base, _, n = f.partition('#')
            files = [f'{base}{k}' for k in range(1, int(n) + 1)] if n else [base]
            if have: files = [x for x in files if x in have] or ERR.append(f'없는 소리 {f}') or []
            out[name + (f'.{i + 1}x' if i else '')] = {'sounds': [{'name': x, 'volume': vol, 'pitch': pitch, **({'attenuation_distance': 40} if name in FAR or name.startswith(('mob.colossus', 'mob.lasttrain', 'mob.wreck', 'horn')) else {})} for x in files]}
    save_json(f'{ASSETS}/sounds.json', out)
