import UnityPy
from pathlib import Path
env=UnityPy.load('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
root=next(o.read() for p,o in env.container.items() if p=='assets/content/player/clothing/skin/core/rustplayermodel_male.fbx' and o.type.name=='GameObject')
def walk(go):
    comps=[c.component.read() for c in go.m_Component if c.component.path_id]
    t=next(c for c in comps if c.__class__.__name__=='Transform')
    for c in comps:
        if c.__class__.__name__=='SkinnedMeshRenderer':
            mesh=c.m_Mesh.read();print('RENDERER',go.m_Name,'MESH',mesh.m_Name,mesh.object_reader.path_id,flush=True)
            print('MATS',[(m.read().m_Name,m.path_id) for m in c.m_Materials],flush=True)
            print('BONES',[b.read().m_GameObject.read().m_Name for b in c.m_Bones],flush=True)
    for child in t.m_Children:walk(child.read().m_GameObject.read())
walk(root)
