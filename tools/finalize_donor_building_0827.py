from pathlib import Path
import json,hashlib
R=Path(__file__).resolve().parents[1];P=R/'src/main/resources/assets/rustcraft/donor/building'
rows=json.loads((R/'asset-import/donor-prefabs-0827.json').read_text(encoding='utf8'))
def unique(v):return list({json.dumps(x,sort_keys=True):x for x in v}.values())
def empty(t):
 k=t['kind']
 if k=='constant':return t['value']
 if k=='not':return not all(empty(x) for x in t['tests'])
 if k=='all':return all(empty(x) for x in t['tests'])
 return k in ['empty_wall','top','bottom','wall_full']
def repair(t):
 if t['kind']=='constant' and not t['value']:t.clear();t.update(kind='empty_wall')
 for sub in t.get('tests',[]):repair(sub)
for p in P.glob('*.json'):
 if p.name=='materials.json':continue
 d=json.loads(p.read_text(encoding='utf8'));name=d['name'];d['sockets']=unique(d['sockets']);d['terrain_checks']=unique(d['terrain_checks']);d['placement_checks']=unique(d['placement_checks'])
 root=name if not name.startswith('stairs.') else f'assets/prefabs/building core/{name}/block.stair.{"lshape" if name=="stairs.l" else "ushape"}.prefab'
 d['proximity_points']=unique([[r['matrix'][i][3] for i in range(3)] for r in rows if r['cls']=='BuildingProximity' and r['path'].startswith(root+'/')])
 for g in d['grades']:
  for s in g['sections']:
   if name.startswith('roof'):
    for t in s['tests']:repair(t)
   s['colliders']=unique(s['colliders'])
 d['colliders']=unique([c for s in d['grades'][0]['sections'] if all(empty(t) for t in s['tests']) for c in s['colliders']])
 assert d['colliders'],name
 p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
 print(name,len(d['sockets']),len(d['colliders']),len(d['proximity_points']))
provenance=json.loads((R/'asset-import/donor-building-provenance-0827.json').read_text(encoding='utf8'))
for entry in provenance:
 if 'output' in entry:entry['sha256']=hashlib.sha256((R/entry['output']).read_bytes()).hexdigest()
(R/'asset-import/donor-building-provenance-0827.json').write_text(json.dumps(provenance,indent=2),encoding='utf8')
