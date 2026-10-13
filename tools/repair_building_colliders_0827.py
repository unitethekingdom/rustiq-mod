"""Re-export collider sections affected by near-vertical float noise."""
from pathlib import Path
R=Path(__file__).resolve().parents[1]
s=(R/'tools/export_donor_building_0827.py').read_text(encoding='utf8')
exec(s[:s.index('pieceNames=')],globals())
for name in ['floor.triangle.frame','foundation','wall.doorway']:
 p=OUT/f'{name}.json';d=json.loads(p.read_text(encoding='utf8'));rows=byPath[name]
 for gi,grade in enumerate(d['grades']):
  if not any(max(map(abs,b['center']))>10 or max(b['extents'])>10 for section in grade['sections'] for b in section['colliders']):continue
  native=next(r for r in rows if 'gradeData' in r and r['gradeData']['type']==gi and r['gradeData'].get('skin',0)==0)
  skin=guids[native['fields']['skinObject']['guid']]
  conditionals=[r for path,rs in byPath.items() if path==skin or path.startswith(skin+'/') for r in rs if r['cls']=='ConditionalModel' and r['fields'].get('onServer')]
  for si,section in enumerate(grade['sections']):
   prefab=guids[conditionals[si]['fields']['prefab']['guid']] if conditionals else skin
   offset=np.array(conditionals[si]['matrix']) if conditionals else np.eye(4)
   _,section['colliders']=mesh_model(prefab,offset)
   print(name,grade['grade'],si,len(section['colliders']),flush=True)
 p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
print('DONOR_COLLIDERS_REPAIRED',flush=True)
