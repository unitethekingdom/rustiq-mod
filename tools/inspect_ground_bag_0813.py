from pathlib import Path
import UnityPy,json
from unity_bundle import Bundle
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/assetscenes.bundle'));e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-monument.21.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-props.other.sharedAssets']:
 print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
rows=[]
def walk(ptr,depth=0):
 g=ptr.read(); comps=[p.component.read() for p in g.m_Component if p.component.path_id]; t=next((c for c in comps if c.__class__.__name__=='Transform'),None); print('  '*depth+'NODE '+g.m_Name,flush=True)
 for p in g.m_Component:
  c=p.component.read()
  if c.__class__.__name__ in ['MeshFilter','SkinnedMeshRenderer']:print('MESH',c.m_Mesh.path_id,flush=True)
 if t:
  for ch in t.m_Children:walk(ch.read().m_GameObject,depth+1)

for o in list(e.objects):
 if o.type.name!='GameObject':continue
 go=o.read()
 if not any(k in go.m_Name.lower() for k in ['burlap sack/generic_world','item_drop.prefab']):continue
 print('OBJECT',go.m_Name,flush=True);walk(o)
 for p in go.m_Component:
  try:
   obj=p.component.read()
   if obj.__class__.__name__=='MonoBehaviour':
    cl=obj.m_Script.read().m_ClassName
    if True:
     t=p.component.deref().read_typetree();rows.append({'object':go.m_Name,'class':cl,'fields':t});print('FOUND',cl,json.dumps(t),flush=True)
  except Exception as ex: print('ERR',str(ex)[:150],flush=True)
Path('asset-import/native-ground-bag-0813.json').write_text(json.dumps(rows,indent=2),encoding='utf-8')
print('DONE',len(rows),flush=True)
