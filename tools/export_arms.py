"""Retarget the original Rust male LOD0 hands/forearms onto native weapon rigs."""
import json,hashlib
from pathlib import Path
import UnityPy
from UnityPy.helpers.MeshHelper import MeshHandler
ROOT=Path(__file__).resolve().parents[1];DEST=ROOT/'src/main/resources/assets/rustcraft'
env=UnityPy.load('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
source='assets/content/player/clothing/skin/core/rustplayermodel_male.fbx'
root=next(o.read() for p,o in env.container.items() if p==source and o.type.name=='GameObject')
transforms={};renderer=None
def walk(go):
    global renderer
    comps=[c.component.read() for c in go.m_Component if c.component.path_id];t=next(c for c in comps if c.__class__.__name__=='Transform');transforms[go.m_Name]=t
    if go.m_Name=='PlayerModelHands_Male_LOD0':renderer=next(c for c in comps if c.__class__.__name__=='SkinnedMeshRenderer')
    for child in t.m_Children:walk(child.read().m_GameObject.read())
walk(root);assert renderer
mesh=renderer.m_Mesh.read();h=MeshHandler(mesh);h.process();material=renderer.m_Materials[0].read();mid=str(material.object_reader.path_id)
def vec(v):return [v.x,v.y,v.z]
def quat(v):return [v.x,v.y,v.z,v.w]
def mat(m):return [getattr(m,f'e{r}{c}') for c in range(4) for r in range(4)]
files=[]
for key in ('ak','sar'):
    path=DEST/'rust/weapons'/f'{key}.json';model=json.loads(path.read_text());nodes=model['nodes'];names={n['name']:i for i,n in enumerate(nodes)}
    def bone(name):
        if name in names:return names[name]
        t=transforms[name];parentname=t.m_Father.read().m_GameObject.read().m_Name
        parent=bone(parentname);index=len(nodes);names[name]=index
        nodes.append({'name':name,'path':nodes[parent]['path']+'/'+name,'parent':parent,'t':vec(t.m_LocalPosition),'q':quat(t.m_LocalRotation),'s':vec(t.m_LocalScale)})
        return index
    palette=[{'bone':bone(b.read().m_GameObject.read().m_Name),'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(renderer.m_Bones)]
    vertices=[[round(n,6) for n in [*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]]] for i,v in enumerate(h.m_Vertices)]
    model['parts']=[p for p in model['parts'] if not p['name'].startswith('rust_arms')]
    model['parts'].append({'name':'rust_arms_'+mesh.m_Name,'material':mid,'vertices':vertices,'weights':h.m_BoneWeights,'boneIndices':h.m_BoneIndices,'palette':palette,'triangles':[v for triangles in h.get_triangles() for triangle in triangles for v in triangle]})
    path.write_text(json.dumps(model,separators=(',',':')));files.append({'output':str(path.relative_to(ROOT)),'source':source,'mesh':mesh.object_reader.path_id,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()});print('ARMS',key,len(vertices),'nodes',len(nodes),flush=True)
file=next(f for f in env.files.values() if hasattr(f,'externals'));refs=[]
for prop,slot in material.m_SavedProperties.m_TexEnvs:
    p=slot.m_Texture
    if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
path=ROOT/'asset-import/weapon-materials.json';materials=json.loads(path.read_text());materials[mid]={'name':material.m_Name,'textures':refs};path.write_text(json.dumps(materials,indent=2))
(ROOT/'asset-import/weapon-provenance.json').write_text(json.dumps(files,indent=2));print('ARMS_EXPORT_OK',flush=True)
