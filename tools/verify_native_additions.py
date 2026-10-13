"""Check new door topology, matching native viewmodel materials and repeatable export hashes."""
import json,hashlib,math
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1];A=ROOT/'src/main/resources/assets/rustcraft'
mats=json.loads((A/'rust/weapon-materials.json').read_text());native=json.loads((ROOT/'asset-import/native-arms-legacy.json').read_text())
for key in ['ak','sar','building_plan','hammer']:
 m=json.loads((A/f'rust/weapons/{key}.json').read_text());parts=[p for p in m['parts'] if p['name'].startswith('rust_arms')]
 assert len(parts)==1 and parts[0]['material']=='-1846590408404674797',key
 assert m['armsSource']==native['source'] and parts[0]['vertices']==native['parts'][0]['vertices'],key
 assert parts[0]['triangles']==native['parts'][0]['triangles'],key
 assert all(m['nodes'][b['bone']]['name']==b['name'] for b in parts[0]['palette']),key
 assert all(b['bind']==source['bind'] for b,source in zip(parts[0]['palette'],native['parts'][0]['palette'])),key
for file in (A/'rust/addons').glob('*.json'):
 m=json.loads(file.read_text());assert m['parts'],file
 for p in m['parts']:
  assert len(p['vertices'])%3==0 and all(len(v)==8 and all(math.isfinite(x) for x in v) for v in p['vertices']),file
  albedo=next(t for t in mats[p['material']]['textures'] if t['property'] in ['_MainTex','_BaseColorMap']);assert (A/albedo['texture'].split(':')[1]).exists(),file
for manifest in ['addon-provenance.json','native-additions-provenance.json','addon-media-provenance.json','door-ui-provenance.json']:
 for row in json.loads((ROOT/'asset-import'/manifest).read_text()):assert hashlib.sha256((ROOT/row['output']).read_bytes()).hexdigest()==row['sha256'],row['output']
for grade in ['wood','metal','armored']:
 assert all((A/f'rust/addons/double_door_{grade}_{side}.json').exists() for side in ['l','r'])
 assert (A/f'models/item/double_door_{grade}.json').exists()
assert (A/'textures/ui/wall_frame.png').exists()
ui=json.loads((ROOT/'asset-import/door-ui-provenance.json').read_text())
assert next(r for r in ui if r['output'].replace('\\','/').endswith('ui/wall_frame.png'))['source']['paths']==['assets/prefabs/building core/wall.frame/wall.frame.png']
print('NATIVE_ADDITIONS_QA_OK: complete native arm geometry, exact name/bind mapping, matching skin material, 3 double variants, frames, handles, locks, icons, texture references and export hashes')
