import json,numpy as np
from pathlib import Path
R=Path(__file__).resolve().parents[1]
def matrix(t,q,s):
 x,y,z,w=q;q=np.asarray(q);q=q/np.linalg.norm(q);x,y,z,w=q
 m=np.eye(4);m[:3,:3]=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])@np.diag(s);m[:3,3]=t;return m
results={}
for key in ['bow','crossbow','revolver','thompson','nailgun','stone_hatchet','stone_pickaxe','metal_hatchet','metal_pickaxe','salvaged_icepick','salvaged_axe','rock','rust_torch']:
 d=json.loads((R/f'src/main/resources/assets/rustcraft/rust/weapons/{key}.json').read_text());bounds={}
 for clipname in ['idle','ads']:
  if clipname not in d['animations']:continue
  nodes=[dict(n) for n in d['nodes']]
  for track in d['animations'][clipname]['tracks']:nodes[track['bone']][track['property']]=track['values'][:4 if track['property']=='q' else 3]
  world=[]
  for n in nodes:
   m=matrix(n['t'],n['q'],n['s']);world.append(world[n['parent']]@m if n['parent']>=0 else m)
  partbounds=[]
  for p in d['parts']:
   if p['name'].startswith('rust_arms'):continue
   v=np.array(p['vertices'])[:,:3];weights=np.array(p['weights']);indices=np.array(p['boneIndices']);out=np.zeros_like(v);v=np.column_stack([v,np.ones(len(v))])
   for i,palette in enumerate(p['palette']):
    bind=np.array(palette['bind']).reshape(4,4,order='F');skin=world[palette['bone']]@bind;points=(skin@v.T).T[:,:3]
    out+=points*(np.sum(weights*(indices==i),axis=1)[:,None])
   partbounds.append((p['name'],out.min(0).round(4).tolist(),out.max(0).round(4).tolist()))
  bounds[clipname]=partbounds
 results[key]=bounds;print(key,bounds['idle'][:2])
(R/'asset-import/expansion-pose-bounds.json').write_text(json.dumps(results,indent=2))
