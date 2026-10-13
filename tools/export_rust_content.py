"""Export local building FBX hierarchies and retain original material texture refs."""
import argparse
import hashlib
import json
import math
from pathlib import Path
import UnityPy
from UnityPy.helpers.MeshHelper import MeshHandler
from unity_bundle import Bundle

ROOT = Path(__file__).resolve().parents[1]
RESOURCE = ROOT / 'src/main/resources/assets/rustcraft'
PARTS = {'foundation':'foundation', 'foundation_triangle':'foundation.triangle', 'floor':'floor',
         'floor_triangle':'floor.triangle', 'wall':'wall', 'wall_doorway':'wall.doorway',
         'wall_window':'wall.window', 'wall_half':'wall.half'}
GRADES = {'twig':'thatched','wood':'log','stone':'stone','metal':'corrugated','armored':'armored'}
ENV = None

def multiply(a,b): return [[sum(a[i][k]*b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
IDENTITY = [[int(i==j) for j in range(4)] for i in range(4)]
def matrix(t):
    q=t.m_LocalRotation; x,y,z,w=q.x,q.y,q.z,q.w
    r=[[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],
       [2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],
       [2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]]
    scale=t.m_LocalScale; pos=t.m_LocalPosition
    return [[r[i][j]*[scale.x,scale.y,scale.z][j] for j in range(3)]+[[pos.x,pos.y,pos.z][i]] for i in range(3)]+[[0,0,0,1]]
def point(m,v): return [sum(m[i][j]*v[j] for j in range(3))+m[i][3] for i in range(3)]

def main():
    global ENV
    parser=argparse.ArgumentParser()
    parser.add_argument('--rust',type=Path,default=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust'))
    parser.add_argument('--foundations-only',action='store_true')
    args=parser.parse_args()
    shared=args.rust/'Bundles/shared'
    source=shared/'content.bundle_unpacked'
    print('Loading Rust content...',flush=True)
    if ENV is None:
        ENV=UnityPy.load(str(source)) if source.exists() else UnityPy.load(str(shared/'content.bundle'))
    env=ENV
    file=next(f for f in env.files.values() if hasattr(f,'externals'))
    models=RESOURCE/'rust/models'; models.mkdir(parents=True,exist_ok=True)
    provenance=json.loads((ROOT/'asset-import/model-provenance.json').read_text()) if args.foundations_only else []
    materials={}; missing=[]
    roots={p:o for p,o in env.container.items() if o.type.name=='GameObject'}

    def walk(go, parent, meshes):
        components=[c.component.read() for c in go.m_Component if c.component.path_id]
        transform=next((c for c in components if c.__class__.__name__=='Transform'),None)
        if transform is None:return
        world=multiply(parent,matrix(transform))
        name=go.m_Name.lower()
        # Keep source LOD0 geometry; skip coarse LODs and collider proxy nodes.
        skip=any(s in name for s in ['collider','collision','shadow','lod1','lod2','lod3','lod4','lod5'])
        mf=next((c for c in components if c.__class__.__name__=='MeshFilter'),None)
        mr=next((c for c in components if c.__class__.__name__=='MeshRenderer'),None)
        if not skip and mf and mr and mf.m_Mesh.path_id:
            mesh=mf.m_Mesh.read(); handler=MeshHandler(mesh); handler.process()
            vertices=[point(world,v[:3]) for v in handler.m_Vertices]
            normals=handler.m_Normals or [[0,1,0]]*len(vertices)
            normals=[[sum(world[i][j]*n[j] for j in range(3)) for i in range(3)] for n in normals]
            uv=handler.m_UV0 or [[0,0]]*len(vertices)
            triangles=handler.get_triangles()
            for sub,faces in enumerate(triangles):
                mat=mr.m_Materials[min(sub,len(mr.m_Materials)-1)].read() if mr.m_Materials else None
                tex=None
                if mat:
                    key=str(mat.object_reader.path_id)
                    materials[key]=mat
                    tex=key
                # Unity and Minecraft both use Y up; retain Unity world coordinates.
                packed=[]
                for face in faces:
                    for index in face:
                        packed.append([round(v,6) for v in [*vertices[index],*uv[index][:2],*normals[index][:3]]])
                meshes.append({'name':mesh.m_Name,'material':tex,'vertices':packed})
        for child in transform.m_Children:
            ct=child.read(); walk(ct.m_GameObject.read(),world,meshes)

    for grade,folder in GRADES.items():
        if args.foundations_only and grade in ('twig','wood'):continue
        for kind,part in PARTS.items():
            if args.foundations_only and kind not in ('foundation','foundation_triangle'):continue
            path=f'assets/content/building/parts/{folder}/{part}.fbx'
            go=roots.get(path)
            meshes=[]
            if go:
                walk(go.read(),IDENTITY,meshes)
            elif kind in ('foundation','foundation_triangle'):
                # These Rust grades build their foundation from the original floor and side panels.
                floor_path=f'assets/content/building/parts/{folder}/{"floor.triangle" if kind.endswith("triangle") else "floor"}.fbx'
                side_path=f'assets/content/building/parts/{folder}/wall.foundation.fbx'
                if floor_path in roots and side_path in roots:
                    walk(roots[floor_path].read(),IDENTITY,meshes)
                    offsets=[(0,0,-1.5,0),(1.5,0,0,math.pi/2),(0,0,1.5,math.pi),(-1.5,0,0,-math.pi/2)]
                    if kind.endswith('triangle'):
                        offsets=[(0,0,0,0),(0.75,0,1.299038,2*math.pi/3),(-0.75,0,1.299038,-2*math.pi/3)]
                    for x,y,z,angle in offsets:
                        c,s=math.cos(angle),math.sin(angle)
                        transform=[[c,0,s,x],[0,1,0,y],[-s,0,c,z],[0,0,0,1]]
                        walk(roots[side_path].read(),transform,meshes)
                    path=floor_path+' + '+side_path
                else:missing.append(path);continue
            else: missing.append(path); continue
            if not meshes: missing.append(path+' (no render meshes)'); continue
            output=models/f'{grade}_{kind}.json'
            output.write_text(json.dumps({'parts':meshes},separators=(',',':')))
            provenance.append({'output':str(output.relative_to(ROOT)), 'source':path, 'rootId':go.path_id if go else None,
                               'sha256':hashlib.sha256(output.read_bytes()).hexdigest(), 'assembled':go is None})
            print(grade,kind,sum(len(m['vertices'])//3 for m in meshes),'triangles',flush=True)

    # Keep source clips for a later skeletal animation runtime, without claiming playback.
    clips=[]
    animation_dir=ROOT/'asset-import/animations'; animation_dir.mkdir(parents=True,exist_ok=True)
    for path,obj in env.container.items():
        if obj.type.name=='AnimationClip' and ('/hammer/' in path or '/building plan/' in path):
            data=obj.read_typetree(); name=data.get('m_Name','clip')
            output=animation_dir/f'{obj.path_id}.json'
            output.write_text(json.dumps(data,separators=(',',':')))
            clips.append({'path':path,'id':obj.path_id,'name':name,'file':str(output.relative_to(ROOT))})

    texture_refs={}
    material_export=json.loads((ROOT/'asset-import/materials.json').read_text()) if args.foundations_only else {}
    for key,mat in materials.items():
        tex_envs=mat.m_SavedProperties.m_TexEnvs
        refs=[]
        for prop,slot in tex_envs:
            pointer=slot.m_Texture
            if pointer.path_id:
                external=file.externals[pointer.file_id-1].name if pointer.file_id else file.name
                ref={'property':prop,'external':external,'id':pointer.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]}
                refs.append(ref)
                texture_refs[(external,pointer.path_id)]=None
        material_export[key]={'name':mat.m_Name,'textures':refs}
    (ROOT/'asset-import/materials.json').write_text(json.dumps(material_export,indent=2))
    (ROOT/'asset-import/clips.json').write_text(json.dumps(clips,indent=2))
    (ROOT/'asset-import/model-provenance.json').write_text(json.dumps(provenance,indent=2))
    (ROOT/'asset-import/missing-models.json').write_text(json.dumps(missing,indent=2))
    print('Models exported. Material refs:',len(texture_refs),'Clips:',len(clips),'Missing:',missing,flush=True)
    # Release the very large content environment before reading texture metadata.
    ENV=None
    del roots,materials,env,file
    import gc; gc.collect()
    bundles=[]
    for p in sorted(shared.glob('textures.*.bundle')):
        b=Bundle(p); bundles.append(b)
        print('Texture index',p.name,list(b.nodes),flush=True)
    textures=RESOURCE/'textures/rust'; textures.mkdir(parents=True,exist_ok=True)
    texture_map={}
    for b in bundles:
        for name in b.nodes:
            if name not in {external for external,_ in texture_refs}:continue
            tenv=UnityPy.load(b.stream(name)); objects={o.path_id:o for o in tenv.objects}
            for external,oid in texture_refs:
                if external!=name or oid not in objects:continue
                obj=objects[oid]; tex=obj.read(); stream=tex.m_StreamData
                if stream and stream.size:
                    resource=stream.path.rsplit('/',1)[-1]
                    tex.image_data=b.read(resource,stream.offset,stream.size)
                    stream.size=0
                output=textures/f'{oid}.png'; tex.image.save(output)
                texture_map[f'{external}:{oid}']=f'rustcraft:textures/rust/{oid}.png'
                provenance.append({'output':str(output.relative_to(ROOT)),'sourceBundle':str(b.path),'source':tex.m_Name,'id':oid,'sha256':hashlib.sha256(output.read_bytes()).hexdigest()})
                print('Texture',tex.m_Name,tex.m_Width,tex.m_Height,flush=True)
            del tenv,objects
    for key,mat in material_export.items():
        for ref in mat['textures']:ref['texture']=texture_map.get(f"{ref['external']}:{ref['id']}")
    (RESOURCE/'rust/materials.json').write_text(json.dumps(material_export,separators=(',',':')))
    (ROOT/'asset-import/provenance.json').write_text(json.dumps(provenance,indent=2))
    print('Completed:',len(provenance),'exported files,',len(texture_map),'textures',flush=True)
    for b in bundles:b.close()

if __name__=='__main__':main()
