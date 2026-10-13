from pathlib import Path
import json,math,gc,hashlib
import numpy as np,UnityPy
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1];S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared');A=R/'src/main/resources/assets/rustcraft';O=A/'donor/fx';O.mkdir(parents=True,exist_ok=True)
rows=json.loads((R/'asset-import/donor-weapon-prefabs-0827.json').read_text(encoding='utf8'));build=json.loads((R/'asset-import/donor-prefabs-0827.json').read_text(encoding='utf8'))
b=Bundle(S/'assetscenes.bundle');e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets']:e.load_file(b.stream(n),name=n)
e.load_file(str(S/'content.bundle_unpacked/CAB-e2446ae3835fd7310524e3e713bd9b72'));files={f.name:f for f in e.files.values() if hasattr(f,'objects')}
def ptr(r,p):return UnityPy.classes.PPtr(m_FileID=p['m_FileID'],m_PathID=p['m_PathID'],assetsfile=files[r['file']]).deref()
def vec(v):return [v.get(k,0) for k in ['x','y','z']]
def M(t):
 if not hasattr(t,'m_LocalPosition'):
  raw=t.object_reader.read_typetree();ref=raw['targetPoint'];return M(UnityPy.classes.PPtr(m_FileID=ref['m_FileID'],m_PathID=ref['m_PathID'],assetsfile=t.object_reader.assets_file).read())
 p,q,s=t.m_LocalPosition,t.m_LocalRotation,t.m_LocalScale;x,y,z,w=q.x,q.y,q.z,q.w;m=np.eye(4);m[:3,:3]=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])@np.diag([s.x,s.y,s.z]);m[:3,3]=[p.x,p.y,p.z];return M(t.m_Father.read())@m if t.m_Father.m_PathID else m


for r in rows:
 if r['cls']!='ParticleSystemRenderer' or not r['path'].startswith('assets/prefabs/weapons/rocketlauncher/effects/rocket_explosion.prefab'):continue
 try:
  ref=r['fields']['m_Materials'][0];m=ptr(r,ref).read();shader=m.m_Shader.read()
  print(r['path'],m.m_Name,shader.m_ParsedForm.m_Name if hasattr(shader,'m_ParsedForm') else shader.m_Name, [(k,v) for k,v in m.m_SavedProperties.m_Floats if any(x.lower() in k.lower() for x in ['emis','glow','blend','color'])],[(k,v.m_Texture.path_id) for k,v in m.m_SavedProperties.m_TexEnvs if v.m_Texture.path_id],flush=True)
 except Exception as e: print(type(e).__name__,r['path'],flush=True)
