"""Keep the native first-person arrow dimensions and inspect its attachment data."""
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parent))
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
P='assets/prefabs/weapons/bow/arrow new/model/'
for key,name in [('equipped_wooden_arrow','v_wooden_arrow.fbx'),('equipped_arrow_nofletching','v_wooden_arrow_nofletching.fbx')]:
 path=P+name;nodes,rs,ids,ws=tree(path);parts=[]
 print('NATIVE_ARROW_NODES',key,nodes,flush=True)
 for node,r,mp,sk in rs:
  h=MeshHandler(mp.read());h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)];mid=str(ptr.path_id);vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm)
     vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mp.read().m_Name,'material':mid,'vertices':vs})
 coords=np.array([v[:3] for p in parts for v in p['vertices']]);lo=coords.min(axis=0);hi=coords.max(axis=0)
 print('NATIVE_ARROW_BOUNDS',key,lo,hi,flush=True)
 out=DEST/'rust/addons'/f'{key}.json';out.write_text(json.dumps({'parts':parts,'source':path,'bounds':[list(lo),list(hi)]},separators=(',',':')));record(out,path)
for p,o in env.container.items():
 if o.type.name=='GameObject' and any(s in p for s in ['bow/hunting','bow/bow','bow/view','crossbow/view','crossbow/crossbow']):
  print('BOW_PREFAB',p,flush=True)
(ROOT/'asset-import/equipped-arrow-provenance.json').write_text(json.dumps(provenance,indent=2))
