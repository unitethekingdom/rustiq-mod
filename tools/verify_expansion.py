"""Validate the shipped native expansion, including all skin/animation references."""
from pathlib import Path
import json,hashlib,math
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/assets/rustcraft'
materials=json.loads((D/'rust/weapon-materials.json').read_text());models=['bow','revolver','thompson','crossbow','nailgun','rock','rust_torch','stone_hatchet','stone_pickaxe','metal_hatchet','metal_pickaxe','salvaged_axe','salvaged_icepick'];clips=vertices=0
for key in models:
 d=json.loads((D/f'rust/weapons/{key}.json').read_text());assert d['source'].startswith('assets/prefabs/weapons/');assert d['armsSource'];n=len(d['nodes']);assert {'idle','fire','deploy'}<=d['animations'].keys();clips+=len(d['animations'])
 for node in d['nodes']:assert len(node['q'])==4 and all(math.isfinite(v) for p in ['q','t','s'] for v in node[p])
 for part in d['parts']:
  count=len(part['vertices']);vertices+=count;assert len(part['weights'])==len(part['boneIndices'])==count;assert all(0<=i<count for i in part['triangles']);assert all(0<=b['bone']<n for b in part['palette']);assert all(len(v)==8 and all(math.isfinite(x) for x in v) for v in part['vertices']);assert all(abs(sum(w)-1)<.01 for w in part['weights']);assert all(0<=i<len(part['palette']) for indices in part['boneIndices'] for i in indices)
  mat=materials[part['material']];refs=[t for t in mat['textures'] if t['property'] in ['_MainTex','_BaseColorMap']];assert refs;assert (D/refs[0]['texture'].split(':')[1].removeprefix('')).exists()
 for name,clip in d['animations'].items():
  assert clip['duration']>0 and clip['fps']==30
  for track in clip['tracks']:assert 0<=track['bone']<n and len(track['values'])%(4 if track['property']=='q' else 3)==0 and all(math.isfinite(x) for x in track['values'])
 assert (D/f'textures/item/{key}.png').exists()
for kind in ['stone','metal','sulfur']:
 for stage in range(1,5):
  d=json.loads((D/f'rust/addons/ore_{kind}_{stage}.json').read_text());assert d['source'].startswith('assets/content/nature/ores/')
  for p in d['parts']:assert len(p['vertices'])%3==0 and len(p['vertices'])>30 and p['material'] in materials
for key in ['wooden_arrow','bone_arrow','fire_arrow','hv_arrow','nails']:assert (D/f'rust/addons/projectile_{key}.json').exists()
sounds=json.loads((D/'sounds.json').read_text())
for key in models:
 for event in ['attack','hit','deploy'] if key not in models[:5] else ['fire','deploy','reload']:
  assert key+'.'+event in sounds,(key,event)
for key in ['ore.bonus','ore.hit','ore.break','rust_torch.ignite','rust_torch.extinguish','rust_torch.burn']:
 assert key in sounds,key
for key,definition in sounds.items():
 for sound in definition['sounds']:
  path=sound if isinstance(sound,str) else sound['name'];namespace,path=path.split(':') if ':' in path else ['minecraft',path]
  if namespace=='rustcraft':assert (D/'sounds'/(path+'.ogg')).exists(),key
records=[]
for name in ['expansion-provenance.json','expansion-audio-provenance.json']:
 rows=json.loads((R/'asset-import'/name).read_text());records+=rows
 for row in rows:assert hashlib.sha256((R/row['output']).read_bytes()).hexdigest()==row['sha256'],row['output']
report={'models':len(models),'nativeClips':clips,'skinnedVertices':vertices,'oreVariants':12,'projectileModels':5,'nativeAssetRecords':len(records),'hashedSources':True,'viewAdapters':['camera socket offsets','proximal arm boundary kept outside view','native stone pickaxe axe-bone animation rig'],'physics':'server projectiles/recoil and ore balance adapted to Minecraft; not byte-identical Unity gameplay'}
(R/'asset-import/expansion-asset-checks.json').write_text(json.dumps(report,ensure_ascii=False,indent=2));print('EXPANSION_ASSET_VERIFICATION_OK',report)
