from pathlib import Path
import numpy as np
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
for path in ['assets/prefabs/deployable/loot crate b/w_loot crate b.fbx']+[f'assets/content/props/metal_crates/models/metal_crate_{s}.fbx' for s in 'abcde']:
 nodes,renderers,ids,world=tree(path)
 for n,r,mp,sk in renderers:
  mesh=mp.read();h=MeshHandler(mesh);h.process();v=np.array([(world[n]@np.array([*p[:3],1]))[:3] for p in h.m_Vertices]);print('MODEL',path,mesh.m_Name,'BOUNDS',v.min(axis=0),v.max(axis=0),'MAT',[(p.path_id,p.read().m_Name if p.path_id else None) for p in r.m_Materials],flush=True)
for mid in [-5572451879949558716,6386156206146895194,3634251221023827879,5061812868395916807,3257608371982520448]:
 m=allobjects[mid].read();print('MATERIAL',mid,m.m_Name,flush=True)
 for k,v in m.m_SavedProperties.m_Colors: print('COLOR',k,v,flush=True)
 for k,v in m.m_SavedProperties.m_TexEnvs:
  if v.m_Texture.path_id:print('TEXTURE',k,v.m_Texture.path_id,flush=True)
