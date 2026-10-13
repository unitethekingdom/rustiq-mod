import json
from pathlib import Path
import UnityPy
ROOT=Path(__file__).resolve().parents[1]
print('Loading content...',flush=True)
env=UnityPy.load('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
paths=[]
for p,o in env.container.items():
    if ('/ak47u/' in p or '/semi auto rifle/' in p) and '/skins/' not in p:
        paths.append({'path':p,'type':o.type.name,'id':o.path_id})
        if o.type.name in ('GameObject','AnimationClip','AudioClip'):print(p,o.type.name,o.path_id,flush=True)
        if o.type.name=='AnimationClip' and '/model/' in p:
            data=o.read_typetree();(ROOT/'asset-import/animations'/f'{o.path_id}.json').write_text(json.dumps(data,separators=(',',':')))
            print('CLIP',data['m_Name'],'duration',data.get('m_MuscleClip',{}).get('m_StopTime'),flush=True)
    if o.type.name=='AudioClip' and any(s in p.lower() for s in ['/ak47','/semi auto rifle/']):print('AUDIO',p,o.path_id,flush=True)
(ROOT/'asset-import/weapon-paths.json').write_text(json.dumps(paths,indent=2))
def walk(go,prefix=''):
    components=[c.component.read() for c in go.m_Component if c.component.path_id]
    t=next((c for c in components if c.__class__.__name__=='Transform'),None)
    path=prefix+'/'+go.m_Name
    print('NODE',path,'components',[c.__class__.__name__ for c in components],flush=True)
    for c in components:
        if c.__class__.__name__=='SkinnedMeshRenderer':
            mesh=c.m_Mesh.read();print('MESH',mesh.m_Name,'bones',len(c.m_Bones),'vertexcount',mesh.m_VertexData.m_VertexCount,flush=True)
            print('BONES',[(b.read().m_GameObject.read().m_Name,b.path_id) for b in c.m_Bones],flush=True)
            if hasattr(mesh,'m_BindPose'):print('BIND',str(mesh.m_BindPose)[:200],flush=True)
    if t:
        for child in t.m_Children:walk(child.read().m_GameObject.read(),path)
for p,o in env.container.items():
    if o.type.name=='GameObject' and '/model/' in p and (p.endswith('/v_sar.fbx') or p.endswith('/v_ak47.fbx') or p.endswith('/v_ak47u.fbx')):print('ROOT',p,flush=True);walk(o.read())
