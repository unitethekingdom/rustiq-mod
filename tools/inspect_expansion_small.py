import json
from pathlib import Path
R=Path(__file__).resolve().parents[1]
for key in ['bow','crossbow','revolver','thompson','nailgun','stone_pickaxe','salvaged_axe','rock','rust_torch']:
 d=json.loads((R/f'src/main/resources/assets/rustcraft/rust/weapons/{key}.json').read_text())
 print(key,[(n['name'],n['t']) for n in d['nodes'] if any(s in n['name'].lower() for s in ['camera','weaponbody','_root','viewmodel'])])
a=json.loads((R/'asset-import/audio-inventory.json').read_text())
print('DRY',[x['name'] for x in a if 'dryfire' in x['name']])
print('PICK',[x['name'] for x in a if '/stone pickaxe/' in x['path']])
print('SALVAGE',[x['name'] for x in a if '/salvaged_icepick/sound/' in x['path'] or '/salvaged_axe/sound/' in x['path']])
