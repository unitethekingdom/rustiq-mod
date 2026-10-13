from pathlib import Path
import UnityPy,json,hashlib
from unity_bundle import Bundle
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/assetscenes.bundle'));e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs']:e.load_file(b.stream(n),name=n)
go=next(o.read() for o in e.objects if o.type.name=='GameObject' and o.read().m_Name=='assets/prefabs/weapons/bandage/bandage.viewmodel.prefab')
nodes={}
def vec(t):return [t.x,t.y,t.z]
def quat(t):return [t.x,t.y,t.z,t.w]
def walk(go,parent,path):
 t=next(c.component.read() for c in go.m_Component if c.component.type.name=='Transform')
 path=(path+'/' if path else '')+go.m_Name
 if go.m_Name in ['v_bandages','_ROOT_bandage','joint41','bandage_wrap','pouch','r_prop','bandages_mesh']:
  print('BONE',go.m_Name,'PARENT',parent,vec(t.m_LocalPosition),quat(t.m_LocalRotation),vec(t.m_LocalScale),flush=True)
  for c in go.m_Component:
   if c.component.type.name not in ['Transform','SkinnedMeshRenderer','MeshFilter','MeshRenderer']:
    print('COMP',go.m_Name,c.component.type.name,c.component.read_typetree(),flush=True)
 nodes[go.m_Name]={'parentName':parent,'t':vec(t.m_LocalPosition),'q':quat(t.m_LocalRotation),'s':vec(t.m_LocalScale)}
 for child in t.m_Children:walk(child.read().m_GameObject.read(),go.m_Name,path)
walk(go,None,'')
Path('asset-import/native-bandage-prefab-rig-0813.json').write_text(json.dumps(nodes,indent=2))
