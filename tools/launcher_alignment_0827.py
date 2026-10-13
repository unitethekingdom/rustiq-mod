from pathlib import Path
import json,numpy as np
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/rustcraft'
d=json.loads((A/'rust/weapons/rocket_launcher.json').read_text(encoding='utf8'));world=[]
tracks={(t['bone'],t['property']):t['values'] for t in d['animations']['ads']['tracks']}
for i,n in enumerate(d['nodes']):
 t=tracks.get((i,'t'),n['t'])[:3];q=tracks.get((i,'q'),n['q'])[:4];x,y,z,w=q;m=np.eye(4)
 m[:3,:3]=[[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]];m[:3,3]=t;world.append(world[n['parent']]@m if n['parent']>=0 else m)
p=A/'donor/viewmodels.json';meta=json.loads(p.read_text(encoding='utf8'));gun=meta['rocket_launcher'];bone=next(world[i] for i,n in enumerate(d['nodes']) if n['name']=='Launcher');basis=np.diag(gun['scale'])@bone[:3,:3]
gun['barrel_forward']=basis[:,2].tolist();gun['barrel_up']=basis[:,1].tolist();p.write_text(json.dumps(meta,indent=2),encoding='utf8')
print('Native barrel orientation',gun['barrel_forward'],gun['barrel_up'])
