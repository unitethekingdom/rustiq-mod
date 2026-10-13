"""Extract local Rust item limits and serialized construction/socket rules, without scanning sound prefabs."""
from pathlib import Path
import json,UnityPy
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1]
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/assetscenes.bundle'));e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets']:
 print('LOAD',n,flush=True);e.load_file(b.stream(n),name=n)
rows=[];items=[];scripts={}
for o in e.objects:
 if o.type.name!='GameObject':continue
 go=o.read();name=go.m_Name
 if not (name.endswith('.item.prefab') or '/building core/' in name.lower() or '/building/' in name.lower() or name.lower().startswith(('socket','wall','foundation','floor'))):continue
 for pointer in go.m_Component:
  try:
   reader=pointer.component.deref()
   if reader.type.name!='MonoBehaviour':continue
   obj=reader.read();sid=(obj.m_Script.m_FileID,obj.m_Script.m_PathID)
   if sid not in scripts:scripts[sid]=obj.m_Script.read().m_ClassName
   cl=scripts[sid]
   if cl=='ItemDefinition':
    t=reader.read_typetree();items.append({'shortname':t['shortname'],'stackable':t['stackable'],'object':name,'id':reader.path_id});print('ITEM',t['shortname'],t['stackable'],flush=True)
   elif cl=='Construction' or cl.startswith('Socket'):
    t=reader.read_typetree();rows.append({'object':name,'class':cl,'id':reader.path_id,'fields':t});print('RULE',name,cl,flush=True)
  except Exception as ex:print('ERR',name,str(ex)[:100],flush=True)
# Capture complete construction prefab trees, including sockets whose object names are just female/male.
import numpy as np
socket_rows=[];visited=set()
def walk(go,path,world):
 comps=[p.component.deref() for p in go.m_Component if p.component.m_PathID]
 tr=next((r.read() for r in comps if r.type.name=='Transform'),None)
 if tr is None:return
 q=tr.m_LocalRotation;x,y,z,w=q.x,q.y,q.z,q.w
 rot=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
 local=np.eye(4);local[:3,:3]=rot@np.diag([tr.m_LocalScale.x,tr.m_LocalScale.y,tr.m_LocalScale.z]);local[:3,3]=[tr.m_LocalPosition.x,tr.m_LocalPosition.y,tr.m_LocalPosition.z];world=world@local
 for reader in comps:
  if reader.type.name!='MonoBehaviour':continue
  try:
   t=reader.read_typetree()
   try:obj=reader.read();cl=obj.m_Script.read().m_ClassName
   except Exception:cl='NativeSocket' if 'socketName' in t else 'NativeSocketMod' if '/sockets/' in path else ''
   if cl.startswith(('Socket','NativeSocket')) or cl in ('BuildingBlock','Construction','Viewmodel'):
    t=reader.read_typetree();socket_rows.append({'path':path,'class':cl,'fields':t,'matrix':world.tolist()});print('TREE',path,cl,flush=True)
  except Exception as ex:pass
 for child in tr.m_Children:
  try:
   cg=child.read().m_GameObject.read();walk(cg,path+'/'+cg.m_Name,world)
  except Exception:pass
for o in e.objects:
 if o.type.name!='GameObject':continue
 go=o.read()
 if go.m_Name not in ['foundation','foundation.triangle','floor','floor.triangle','wall','wall.half','wall.doorway','wall.window','wall.frame']:continue
 try:
  tr=next(p.component.read() for p in go.m_Component if p.component.deref().type.name=='Transform')
  if tr.m_Father.m_PathID==0:walk(go,go.m_Name,np.eye(4))
 except Exception:pass
(R/'asset-import/native-construction-trees-0819.json').write_text(json.dumps(socket_rows,indent=2),encoding='utf-8')
(R/'asset-import/native-construction-items-0819.json').write_text(json.dumps({'items':items,'rules':rows},indent=2),encoding='utf-8')
print('DONE',len(items),len(rows),flush=True)
