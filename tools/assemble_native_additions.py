"""Use original viewmodel arms and native door assemblies in shared socket coordinates."""
import copy,json,hashlib
from pathlib import Path
import numpy as np
ROOT=Path(__file__).resolve().parents[1];A=ROOT/'src/main/resources/assets/rustcraft';CACHE=ROOT/'asset-import'
def write(path,data):path.write_text(json.dumps(data,separators=(',',':')))
def rotate(parts):
 for p in parts:
  for v in p['vertices']:v[0],v[2],v[5],v[7]=v[2],-v[0],v[7],-v[5]
def bounds(parts):
 v=np.array([v[:3] for p in parts for v in p['vertices']]);return v.min(axis=0),v.max(axis=0)
native=json.loads((CACHE/'native-arms-legacy.json').read_text())
for key in ['ak','sar','building_plan','hammer']:
 path=A/'rust/weapons'/f'{key}.json';m=json.loads(path.read_text());names={n['name']:i for i,n in enumerate(m['nodes'])};parts=copy.deepcopy(native['parts'])
 for p in parts:
  for bone in p['palette']:bone['bone']=names[bone['name']]
 m['parts']=[p for p in m['parts'] if not p['name'].startswith('rust_arms')]+parts;m['armsSource']=native['source'];write(path,m)
for grade in ['twig','wood','stone','metal','armored']:
 d=json.loads((CACHE/f'wall_frame_{grade}-raw.json').read_text());rotate(d['parts']);lo,hi=bounds(d['parts'])
 for p in d['parts']:
  for v in p['vertices']:v[0]=(v[0]-(lo[0]+hi[0])/2)*3/(hi[0]-lo[0]);v[1]=(v[1]-lo[1])*3/(hi[1]-lo[1])
 d['coordinateSpace']='rustcraft_socket_v2';write(A/'rust/models'/f'{grade}_wall_frame.json',d)
for grade in ['wood','metal','armored']:
 for kind in ['door','double_frame','double_door']:
  for suffix in ['_l','_r'] if kind=='double_door' else ['']:
   key=f'{kind}_{grade}{suffix}';d=json.loads((CACHE/f'{key}-raw.json').read_text());rotate(d['parts']);lo,hi=bounds(d['parts'])
   d['sourceParts']=[d['source']]
   if kind=='door' and grade=='armored':
    hatch=json.loads((CACHE/'single_hatch_armored-raw.json').read_text());rotate(hatch['parts']);d['parts']+=hatch['parts'];d['sourceParts'].append(hatch['source'])
   if kind=='double_door':
    # Handles have their own authored mesh, at the meeting stile of each leaf.
    h=json.loads((CACHE/f'double_handle_{grade}{suffix}-raw.json').read_text());rotate(h['parts'])
    for p in h['parts']:
     for v in p['vertices']:v[0]+=hi[0]-.13 if suffix=='_l' else lo[0]+.13
    d['parts']+=h['parts']
    d['sourceParts'].append(h['source'])
    if grade=='armored':
     hatch=json.loads((CACHE/f'double_hatch_armored{suffix}-raw.json').read_text());rotate(hatch['parts'])
     for p in hatch['parts']:
      for v in p['vertices']:v[0]+=-.60 if suffix=='_l' else .60;v[1]+=.390
     d['parts']+=hatch['parts']
     d['sourceParts'].append(hatch['source'])
   for p in d['parts']:
    for v in p['vertices']:
     if kind=='double_frame':v[0]-=(lo[0]+hi[0])/2;v[2]-=(lo[2]+hi[2])/2
     else:v[0]=(v[0]-(lo[0]+hi[0])/2)/(hi[0]-lo[0]);v[1]=(v[1]-lo[1])*2/(hi[1]-lo[1]);v[2]=(v[2]-(lo[2]+hi[2])/2)*.14/(hi[2]-lo[2])
   write(A/'rust/addons'/f'{key}.json',d)
for manifest in ['weapon-provenance.json','addon-provenance.json']:
 path=CACHE/manifest;data=json.loads(path.read_text())
 for row in data:row['sha256']=hashlib.sha256((ROOT/row['output']).read_bytes()).hexdigest()
 write(path,data)
records=[]
for path in list((A/'rust/addons').glob('double*.json'))+list((A/'rust/models').glob('*_wall_frame.json')):
 records.append({'output':str(path.relative_to(ROOT)),'source':json.loads(path.read_text())['source'],'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
write(CACHE/'native-additions-provenance.json',records)
print('NATIVE_ASSEMBLY_OK: source viewmodel arms, 5 frame grades, 3 single doors, 6 double leaves and 3 native double frames')
