from pathlib import Path
import json,numpy as np
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/rustcraft'
rows=json.loads((R/'asset-import/donor-weapon-prefabs-0827.json').read_text(encoding='utf8'))
effects={'rocket_explosion':'assets/prefabs/weapons/rocketlauncher/effects/rocket_explosion.prefab','rocket_launch':'assets/prefabs/weapons/rocketlauncher/effects/rocket_launch_fx.prefab','rocket_trail':'assets/prefabs/ammo/rocket/rocket_basic.prefab'}
for name,root in effects.items():
 p=A/'donor/fx'/(name+'.json');d=json.loads(p.read_text(encoding='utf8'));inv=np.linalg.inv(next(np.array(r['matrix']) for r in rows if r['path']==root))
 for system in d['systems']:
  row=next(r for r in rows if r['cls']=='ParticleSystem' and r['path']==root+system['name'])
  system['matrix']=(inv@np.array(row['matrix'])).tolist()
 p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
for p in (A/'particles').glob('donor_*.json'):
 d=json.loads(p.read_text(encoding='utf8'));d['textures']=[t.replace(':particle/',':') for t in d['textures']];p.write_text(json.dumps(d),encoding='utf8')
p=R/'tools/export_donor_weapon_fx_0827.py';s=p.read_text(encoding='utf8').replace(' systems=[]',' systems=[];rootInverse=np.linalg.inv(next(np.array(r["matrix"]) for r in rows if r["path"]==root))').replace("matrix=r['matrix']","matrix=(rootInverse@np.array(r['matrix'])).tolist()").replace("paths.append('rustcraft:'+name)","paths.append('rustcraft:'+name.removeprefix('particle/'))");p.write_text(s,encoding='utf8')
print('Native FX origins and atlas identifiers repaired')
