from pathlib import Path
import UnityPy,json
from unity_bundle import Bundle
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/assetscenes.bundle')); e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs']:
 print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
rows=[]
for n in b.nodes:
 if n.lower()=='buildplayer-assetscene-monument.21.sharedassets':
  print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
for o in list(e.objects):
 if o.type.name!='GameObject':continue
 go=o.read()
 if not go.m_Name.lower().endswith('/player.prefab'):continue
 print('PLAYER',go.m_Name,flush=True)
 for p in go.m_Component:
  try:
   obj=p.component.read()
   if obj.__class__.__name__=='MonoBehaviour':
    cl=obj.m_Script.read().m_ClassName
    print('CLASS',cl,flush=True)
    if 'Movement' in cl:
     t=p.component.get_obj().read_typetree();rows.append({'class':cl,'id':p.component.path_id,'fields':t});print('FOUND',cl,json.dumps(t),flush=True)
  except Exception as ex:print('ERR',str(ex),flush=True)
Path('asset-import/native-movement-0811.json').write_text(json.dumps(rows,indent=2))
print('DONE',len(rows),flush=True)
