from pathlib import Path
import UnityPy,json
from unity_bundle import Bundle
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/assetscenes.bundle'));e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-monument.21.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-props.other.sharedAssets']:
 print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
rows=[]
for o in list(e.objects):
 if o.type.name!='GameObject':continue
 go=o.read()
 if 'beancan' not in go.m_Name.lower() or not go.m_Name.lower().endswith('.prefab'):continue
 print('OBJECT',go.m_Name,flush=True)
 for p in go.m_Component:
  try:
   obj=p.component.read()
   if obj.__class__.__name__=='MonoBehaviour':
    cl=obj.m_Script.read().m_ClassName
    if any(s in cl.lower() for s in ['grenade','explosive','weapon','effect']):
     t=p.component.deref().read_typetree();rows.append({'object':go.m_Name,'class':cl,'fields':t});print('FOUND',cl,json.dumps(t),flush=True)
  except Exception as ex: print('ERR',str(ex)[:150],flush=True)
Path('asset-import/native-beancan-0812.json').write_text(json.dumps(rows,indent=2),encoding='utf-8')
print('DONE',len(rows),flush=True)
