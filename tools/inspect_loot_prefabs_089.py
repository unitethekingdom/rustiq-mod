from pathlib import Path
import json
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
b=Bundle(SHARED/'assetscenes.bundle')
for name in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs']:
 print('LOADING',name,b.nodes[name],flush=True);env.load_file(b.stream(name),name=name)
for o in list(env.objects):
 if o.type.name!='GameObject':continue
 go=o.read()
 if not any(s in go.m_Name.lower() for s in ['crate_tools','crate_normal','loot-barrel-1','loot-barrel-2','oil_barrel']):continue
 print('PREFAB',go.m_Name,o.path_id,flush=True)
 def walk(go,depth=0):
  comps=[p.component.read() for p in go.m_Component if p.component.path_id];t=next((c for c in comps if c.__class__.__name__=='Transform'),None)
  print('NODE',' '*depth,go.m_Name,'TRANSFORM',t.m_LocalPosition if t else None,t.m_LocalScale if t else None,flush=True)
  for c in comps:
   if c.__class__.__name__ in ['MeshFilter','MeshRenderer','SkinnedMeshRenderer']:
    print('COMP',c.__class__.__name__,flush=True)
    if hasattr(c,'m_Mesh'):
     try:print('MESH',c.m_Mesh.path_id,c.m_Mesh.read().m_Name,flush=True)
     except Exception as e:print('MESHERR',e,flush=True)
    if hasattr(c,'m_Materials'):
     for p in c.m_Materials:
      try:print('MAT',p.path_id,p.read().m_Name,flush=True)
      except Exception as e:print('MATERR',e,flush=True)
  if t:
   for p in t.m_Children:walk(p.read().m_GameObject.read(),depth+1)
 walk(go)
