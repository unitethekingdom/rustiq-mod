"""Read the local Rust prefab data required by the VADYM source port."""
from pathlib import Path
import json, hashlib, UnityPy, numpy as np
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1]
S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
b=Bundle(S/'assetscenes.bundle'); e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets']:
    print('LOAD',n,flush=True); e.load_file(b.stream(n),name=n)
print('LOAD content metadata',flush=True)
e.load_file(str(S/'content.bundle_unpacked/CAB-e2446ae3835fd7310524e3e713bd9b72'))
names=['foundation','wall','floor','wall.window','wall.doorway','wall.half','wall.frame','foundation.triangle','floor.triangle','roof','roof.triangle','wall.low','floor.frame','floor.triangle.frame','foundation.steps','stairs.l','stairs.u','rocketlauncher.viewmodel','building_planner.viewmodel']
rows=[]
def walk(go,path,parent):
    comps=[p.component.deref() for p in go.m_Component if p.component.m_PathID]
    tr=next((r.read() for r in comps if r.type.name=='Transform'),None)
    if tr is None:return
    q=tr.m_LocalRotation;x,y,z,w=q.x,q.y,q.z,q.w
    rot=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
    local=np.eye(4);local[:3,:3]=rot@np.diag([tr.m_LocalScale.x,tr.m_LocalScale.y,tr.m_LocalScale.z]);local[:3,3]=[tr.m_LocalPosition.x,tr.m_LocalPosition.y,tr.m_LocalPosition.z];world=parent@local
    for reader in comps:
        if reader.type.name=='Transform':continue
        try:
            fields=reader.read_typetree(); cls=reader.type.name
            if cls=='MonoBehaviour':
                try:cls=reader.read().m_Script.read().m_ClassName
                except Exception:cls='Unknown'
            row=dict(path=path,cls=cls,id=reader.path_id,file=reader.assets_file.name,matrix=world.tolist(),fields=fields)
            if 'gradeBase' in fields:
                try:
                    p=fields['gradeBase'];ptr=UnityPy.classes.PPtr(m_FileID=p['m_FileID'],m_PathID=p['m_PathID'],assetsfile=reader.assets_file)
                    row['gradeData']=ptr.deref().read_typetree()
                except Exception as ex:print('GRADE_ERROR',path,str(ex)[:160],flush=True)
            rows.append(row)
        except Exception as ex:print('COMPONENT_ERROR',path,str(ex)[:90],flush=True)
    for child in tr.m_Children:
        try:walk(child.read().m_GameObject.read(),path+'/'+child.read().m_GameObject.read().m_Name,world)
        except Exception as ex:print('CHILD_ERROR',path,str(ex)[:90],flush=True)
for obj in e.objects:
    if obj.type.name!='GameObject':continue
    go=obj.read()
    if not any(k in go.m_Name.lower() for k in ['/weapons/rocketlauncher/','/tools/planner/','/ammo/rocket/']):continue
    try:
        tr=next(p.component.read() for p in go.m_Component if p.component.deref().type.name=='Transform')
        if not tr.m_Father.m_PathID:
            print('ROOT',go.m_Name,flush=True);walk(go,go.m_Name,np.eye(4))
    except Exception as ex:print('ROOT_ERROR',go.m_Name,str(ex)[:90],flush=True)
out=R/'asset-import/donor-weapon-prefabs-0827.json';out.write_text(json.dumps(rows,separators=(',',':')),encoding='utf8')
print('PREFAB_INSPECTION_OK',len(rows),out,flush=True)
