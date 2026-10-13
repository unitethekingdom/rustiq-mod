from pathlib import Path
import UnityPy,json
from unity_bundle import Bundle
shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
b=Bundle(shared/'assetscenes.bundle');e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-bootstrap']:
 print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
rows=[]
for o in list(e.objects):
 if o.type.name!='MonoBehaviour':continue
 try:
  t=o.read_typetree();s=json.dumps(t)
  script=o.read().m_Script.read(); classname=script.m_ClassName
  if classname in ['ItemIcon','Inventory','InventoryOverlay','InventoryGrid','ItemMoveProgress','DragItemIcon'] or any(k in s.lower() for k in ['lootprogress','hoverloottime']):
   t['nativeScriptClass']=classname
   print('MATCH',o.path_id,s,flush=True);rows.append(t)
 except Exception:pass

if rows:
 t=rows[0]; objects={o.path_id:o for o in e.objects if o.assets_file==next(o for o in e.objects if o.type.name=='MonoBehaviour' and o.path_id==t.get('nativeId',-1)).assets_file} if False else {}
 for o in e.objects:
  if o.type.name=='MonoBehaviour':
   try:
    z=o.read_typetree()
    if z.get('m_GameObject',{}).get('m_PathID')==t['m_GameObject']['m_PathID'] and z.get('progressImage'):
     obj=o.assets_file.objects[z['progressImage']['m_PathID']];im=obj.read_typetree();print('NATIVE_PROGRESS_IMAGE',json.dumps(im),flush=True)
     sp=obj.read().m_Sprite.read();print('NATIVE_PROGRESS_SPRITE',sp.m_Name,sp.m_RD.texture.path_id,sp.m_RD.texture.read().m_Name,flush=True)
     break
   except Exception as ex:print('ERR',str(ex)[:100])
Path('asset-import/hover-loot-native-fields.json').write_text(json.dumps(rows,indent=2))
print('DONE',len(rows),flush=True)
