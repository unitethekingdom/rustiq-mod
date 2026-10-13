"""Local Rust LOD0 weapons, indexed skinning and sampled original AnimationClips.

Unity streamed/dense/constant tracks are decoded; no animation is invented.
The runtime applies source bind poses to the original weighted vertices.
"""
import bisect, gc, hashlib, json, math, struct, zlib
from pathlib import Path
import UnityPy
from UnityPy.helpers.MeshHelper import MeshHandler
from unity_bundle import Bundle

ROOT=Path(__file__).resolve().parents[1]
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
DEST=ROOT/'src/main/resources/assets/rustcraft'
OUT=DEST/'rust/weapons';OUT.mkdir(parents=True,exist_ok=True)
print('Loading Rust content...',flush=True)
env=UnityPy.load(str(SHARED/'content.bundle_unpacked'))
roots={p:o for p,o in env.container.items() if o.type.name=='GameObject'}
materials={};provenance=[];rigdata={}

def vec(v):return [v.x,v.y,v.z]
def quat(v):return [v.x,v.y,v.z,v.w]
def mat(m):return [getattr(m,f'e{row}{col}') for col in range(4) for row in range(4)]
def record(file,source,oid=None):provenance.append({'output':str(file.relative_to(ROOT)),'source':source,'id':oid,'sha256':hashlib.sha256(file.read_bytes()).hexdigest()})

def clip_tracks(data,nodes):
    clip=data['m_MuscleClip']['m_Clip']['data'];stream=clip['m_StreamedClip'];dense=clip['m_DenseClip'];constant=clip.get('m_ConstantClip',{}).get('data',[])
    raw=struct.pack('<'+'I'*len(stream['data']),*stream['data']);pos=0;curves={}
    while pos<len(raw):
        time,count=struct.unpack_from('<fI',raw,pos);pos+=8
        for _ in range(count):
            index,a,b,c,d=struct.unpack_from('<I4f',raw,pos);pos+=20
            curves.setdefault(index,[]).append((time,(a,b,c,d)))
    streamed=stream['curveCount'];dc=dense['m_CurveCount'];fps=30
    duration=data['m_MuscleClip']['m_StopTime']-data['m_MuscleClip']['m_StartTime'];frames=max(2,math.ceil(duration*fps)+1)
    hashes={0:0}
    for i,node in enumerate(nodes):
        path=node['path'];hashes[zlib.crc32(path.encode())&0xffffffff]=i
    def sample(index,time):
        if index<streamed:
            keys=curves.get(index,[])
            if not keys:return 0
            k=max(0,bisect.bisect_right([p[0] for p in keys],time)-1);t,coeff=keys[k];dt=max(0,time-t)
            a,b,c,d=coeff
            return ((a*dt+b)*dt+c)*dt+d
        index-=streamed
        if index<dc:
            f=max(0,min(dense['m_FrameCount']-1,(time-dense['m_BeginTime'])*dense['m_SampleRate']));lo=int(f);hi=min(lo+1,dense['m_FrameCount']-1)
            values=dense['m_SampleArray'];a=values[lo*dc+index];b=values[hi*dc+index];return a+(b-a)*(f-lo)
        return constant[index-dc]
    tracks=[];offset=0;missing=[]
    for binding in data['m_ClipBindingConstant']['genericBindings']:
        attribute=binding['attribute'];size=4 if attribute==2 else 3 if attribute in (1,3,4) else 1
        bone=hashes.get(binding['path']);values=[]
        if bone is not None and attribute in (1,2,3):
            for frame in range(frames):
                row=[sample(offset+k,min(duration,frame/fps)) for k in range(size)]
                if attribute==2:
                    length=math.sqrt(sum(v*v for v in row)) or 1;row=[v/length for v in row]
                assert all(math.isfinite(v) for v in row),(data['m_Name'],bone,frame,row)
                values.extend(round(v,6) for v in row)
            if all(abs(values[i]-values[i%size])<1e-6 for i in range(len(values))):values=values[:size]
            tracks.append({'bone':bone,'property':{1:'t',2:'q',3:'s'}[attribute],'values':values})
        elif bone is None:missing.append(binding['path'])
        offset+=size
    assert tracks and not missing,('Unmapped animation paths',data['m_Name'],missing)
    print('ANIMATION',data['m_Name'],'frames',frames,'tracks',len(tracks),flush=True)
    return {'name':data['m_Name'],'duration':duration,'fps':fps,'frames':frames,'tracks':tracks}

def export(key,rootpath,prefix,clip_names):
    root=roots[rootpath].read();nodes=[];renderers=[];byid={}
    def walk(go,parent,path):
        comps=[c.component.read() for c in go.m_Component if c.component.path_id]
        t=next(c for c in comps if c.__class__.__name__=='Transform');i=len(nodes);byid[t.object_reader.path_id]=i
        nodes.append({'name':go.m_Name,'path':path,'parent':parent,'t':vec(t.m_LocalPosition),'q':quat(t.m_LocalRotation),'s':vec(t.m_LocalScale)})
        if not any(s in go.m_Name.lower() for s in ['lod1','lod2','lod3','lod4','collider']):
            for c in comps:
                if c.__class__.__name__=='SkinnedMeshRenderer':renderers.append(c)
        for child in t.m_Children:
            ct=child.read();cg=ct.m_GameObject.read();walk(cg,i,(path+'/' if path else '')+cg.m_Name)
    walk(root,-1,'');parts=[]
    # Animation FBXs also contain control/camera nodes absent from the mesh FBX.
    paths={n['path']:i for i,n in enumerate(nodes)}
    def extra(go,path):
        comps=[c.component.read() for c in go.m_Component if c.component.path_id];t=next(c for c in comps if c.__class__.__name__=='Transform')
        if path not in paths:
            parent=path.rsplit('/',1)[0] if '/' in path else ''
            paths[path]=len(nodes);nodes.append({'name':go.m_Name,'path':path,'parent':paths[parent],'t':vec(t.m_LocalPosition),'q':quat(t.m_LocalRotation),'s':vec(t.m_LocalScale)})
            print('ANIMATION_CONTROL',key,path,flush=True)
        for child in t.m_Children:
            cg=child.read().m_GameObject.read();extra(cg,(path+'/' if path else '')+cg.m_Name)
    for suffix in clip_names.values():extra(roots[prefix+suffix+'.fbx'].read(),'')
    for r in renderers:
        mesh=r.m_Mesh.read();h=MeshHandler(mesh);h.process()
        palette=[{'bone':byid[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)]
        for sub,triangles in enumerate(h.get_triangles()):
            material=r.m_Materials[min(sub,len(r.m_Materials)-1)].read();mid=str(material.object_reader.path_id);materials[mid]=material
            vs=[]
            for i,v in enumerate(h.m_Vertices):vs.append([round(n,6) for n in [*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]]])
            weights=h.m_BoneWeights or [(1,0,0,0)]*len(vs);indices=h.m_BoneIndices or [(0,0,0,0)]*len(vs)
            weights=[list(v)+[0]*(4-len(v)) for v in weights];indices=[list(v)+[0]*(4-len(v)) for v in indices]
            parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs,'weights':weights,'boneIndices':indices,'palette':palette,'triangles':[v for triangle in triangles for v in triangle]})
    animations={}
    for state,suffix in clip_names.items():
        path=prefix+suffix+'.fbx';objects=[o for p,o in env.container.items() if p==path and o.type.name=='AnimationClip']
        assert len(objects)==1,(path,len(objects));o=objects[0];raw=o.read_typetree();animations[state]=clip_tracks(raw,nodes)
        rawfile=ROOT/'asset-import/animations'/f'{o.path_id}.json';rawfile.write_text(json.dumps(raw,separators=(',',':')))
    result={'nodes':nodes,'parts':parts,'animations':animations,'source':rootpath}
    file=OUT/f'{key}.json';file.write_text(json.dumps(result,separators=(',',':')));record(file,rootpath)
    print('MODEL',key,'parts',len(parts),'nodes',len(nodes),'vertices',sum(len(p['vertices']) for p in parts),flush=True)
    rigdata[key]=result

export('ak','assets/prefabs/weapons/ak47u/model/v_ak47u.fbx','assets/prefabs/weapons/ak47u/model/v_ak47u@',{'idle':'idle','ads':'idle_ads','fire':'fire-1','fire_ads':'fire_ads','deploy':'deploy','reload':'reload','dry':'dryfire','inspect':'admire'})
export('sar','assets/prefabs/weapons/semi auto rifle/model/v_sar.fbx','assets/prefabs/weapons/semi auto rifle/model/v_sar@',{'idle':'idle','ads':'idle_ads','fire':'attack-1','fire_ads':'attack-1_ads','deploy':'deploy','reload':'reload','dry':'dryfire','inspect':'admire'})

arm_candidates=[p for p in roots if ('/player/' in p or '/player_model/' in p) and any(s in p.lower() for s in ['viewmodel','arms','hand'])]
print('ARM_CANDIDATES',json.dumps(arm_candidates),flush=True)
(ROOT/'asset-import/arm-candidates.json').write_text(json.dumps(arm_candidates,indent=2))
file=next(f for f in env.files.values() if hasattr(f,'externals'))
exports={}
for key,m in materials.items():
    refs=[]
    for prop,slot in m.m_SavedProperties.m_TexEnvs:
        p=slot.m_Texture
        if p.path_id:
            refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
    exports[key]={'name':m.m_Name,'textures':refs}
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2))
(ROOT/'asset-import/weapon-provenance.json').write_text(json.dumps(provenance,indent=2))
print('CONTENT_EXPORT_OK',flush=True)
