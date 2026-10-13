"""Rebuild VADYM's required building schema from the user's local Rust copy.

Native GUIDs resolve conditional grade models; no substitute Minecraft geometry.
"""
from pathlib import Path
import json,hashlib,gc,math
import numpy as np,UnityPy
from UnityPy.helpers.MeshHelper import MeshHandler
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1];S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared');DEST=R/'src/main/resources/assets/rustcraft';OUT=DEST/'donor/building';OUT.mkdir(parents=True,exist_ok=True)
data=json.loads((R/'asset-import/donor-prefabs-0827.json').read_text(encoding='utf8'));manifest=json.loads((R/'asset-import/donor-game-manifest-0827.json').read_text(encoding='utf8'));guids={x['guid']:x['name'] for x in manifest['guidPaths']+manifest['prefabProperties']}
byPath={}
for row in data:byPath.setdefault(row['path'],[]).append(row)
print('LOAD native metadata',flush=True);bundle=Bundle(S/'assetscenes.bundle');env=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets']:env.load_file(bundle.stream(n),name=n)
env.load_file(str(S/'content.bundle_unpacked/CAB-e2446ae3835fd7310524e3e713bd9b72'))
files={f.name:f for f in env.files.values() if hasattr(f,'objects')};materials={};provenance=[]
def vec(v):return [v.get(k,0) for k in ['x','y','z']]
def ptr(row,p):return UnityPy.classes.PPtr(m_FileID=p['m_FileID'],m_PathID=p['m_PathID'],assetsfile=files[row['file']]).deref()
def record(out,source):provenance.append(dict(output=str(out.relative_to(R)),source=source,sha256=hashlib.sha256(out.read_bytes()).hexdigest()))
def matrixQuat(M):
    m=np.array(M)[:3,:3];m=m/np.linalg.norm(m,axis=0);t=np.trace(m)
    if t>0:
        s=math.sqrt(t+1)*2;q=[(m[2,1]-m[1,2])/s,(m[0,2]-m[2,0])/s,(m[1,0]-m[0,1])/s,s/4]
    else:
        i=int(np.argmax(np.diag(m)));j=(i+1)%3;k=(i+2)%3;s=math.sqrt(1+m[i,i]-m[j,j]-m[k,k])*2;q=[0,0,0,(m[k,j]-m[j,k])/s];q[i]=s/4;q[j]=(m[j,i]+m[i,j])/s;q[k]=(m[k,i]+m[i,k])/s
    return [float(v) for v in q]
def collider_mesh(row,M):
    h=MeshHandler(ptr(row,row['fields']['m_Mesh']).read());h.process();vertices=np.array([(M@[*p[:3],1])[:3] for p in h.m_Vertices]);tris=vertices[np.array([t for sub in h.get_triangles() for t in sub])]
    lo=vertices.min(0);hi=vertices.max(0);step=.10;boxes=[]
    # Each convex source collider is sampled vertically; plane coefficients preserve the smooth slope.
    for x in np.arange(np.floor(lo[0]/step)*step,hi[0],step):
      for z in np.arange(np.floor(lo[2]/step)*step,hi[2],step):
        hit=[]
        for a,b,c in tris:
            den=(b[2]-c[2])*(a[0]-c[0])+(c[0]-b[0])*(a[2]-c[2])
            # Reject nearly vertical faces by relative normal, not an absolute
            # projected area. Floating point noise otherwise creates million-
            # metre planes from an authored vertical collider face.
            face_normal=np.cross(b-a,c-a)
            if abs(den)<1e-10 or abs(face_normal[1])<np.linalg.norm(face_normal)*1e-5:continue
            u=((b[2]-c[2])*(x+step/2-c[0])+(c[0]-b[0])*(z+step/2-c[2]))/den;v=((c[2]-a[2])*(x+step/2-c[0])+(a[0]-c[0])*(z+step/2-c[2]))/den
            if u>=-1e-5 and v>=-1e-5 and u+v<=1.00001:
                n=np.cross(b-a,c-a);ax=-n[0]/n[1];az=-n[2]/n[1];constant=a[1]-ax*a[0]-az*a[2];y=ax*(x+step/2)+az*(z+step/2)+constant;hit.append((y,[float(ax),float(az),float(constant)]))
        hit.sort(key=lambda v:v[0]);unique=[]
        for v in hit:
            if not unique or abs(v[0]-unique[-1][0])>1e-4:unique.append(v)
        if len(unique)==1:unique=[(unique[0][0]-.04,[*unique[0][1][:2],unique[0][1][2]-.04]),unique[0]]
        for a,b in zip(unique[::2],unique[1::2]):
            if b[0]-a[0]<1e-5:continue
            bottom=max(lo[1],min(a[1][0]*xx+a[1][1]*zz+a[1][2] for xx in [x,x+step] for zz in [z,z+step]));top=min(hi[1],max(b[1][0]*xx+b[1][1]*zz+b[1][2] for xx in [x,x+step] for zz in [z,z+step]))
            boxes.append(dict(center=[float(x+step/2),float((bottom+top)/2),float(z+step/2)],extents=[step/2,float((top-bottom)/2),step/2],top_plane=b[1],bottom_plane=a[1]))
    # A non-convex wood wall can be a single vertical plane, with no horizontal
    # faces to sample. Keep its authored bounds as a thin collision slab.
    if not boxes:boxes=[dict(center=((lo+hi)*.5).tolist(),extents=np.maximum((hi-lo)*.5,.01).tolist())]
    return boxes
def mesh_model(path,offset=None):
    offset=np.eye(4) if offset is None else offset;parts=[];colliders=[]
    nodes=[(p,rows) for p,rows in byPath.items() if p==path or p.startswith(path+'/')]
    for p,rows in nodes:
        if any(k in p.lower() for k in ['lod1','lod2','lod3','lod4','lod5','wallpaper','shadow']):continue
        for row in rows:
            M=offset@np.array(row['matrix']);f=row['fields']
            if row['cls']=='BoxCollider' and f.get('m_Enabled',1) and not f.get('m_IsTrigger',0):
                center=(M@[*vec(f['m_Center']),1])[:3];extent=np.abs(M[:3,:3])@np.array(vec(f['m_Size']))*.5;colliders.append(dict(center=center.tolist(),extents=extent.tolist()))
            if row['cls']=='MeshCollider' and f.get('m_Enabled',1) and not f.get('m_IsTrigger',0):colliders.extend(collider_mesh(row,M))
            if row['cls']!='MeshFilter':continue
            renderer=next((r for r in rows if r['cls']=='MeshRenderer'),None)
            if not renderer:continue
            h=MeshHandler(ptr(row,f['m_Mesh']).read());h.process();N=np.linalg.inv(M[:3,:3]).T
            for sub,triangles in enumerate(h.get_triangles()):
                material=ptr(renderer,renderer['fields']['m_Materials'][min(sub,len(renderer['fields']['m_Materials'])-1)]).read();key=str(material.object_reader.path_id);materials[key]=material;v=[]
                for triangle in triangles:
                    for i in triangle:
                        pos=(M@[*h.m_Vertices[i][:3],1])[:3];normal=N@h.m_Normals[i][:3];normal/=max(np.linalg.norm(normal),1e-12);v.append([*pos,*h.m_UV0[i][:2],*normal])
                parts.append(dict(name=h.mesh.m_Name if hasattr(h,'mesh') else p,material=key,vertices=v))
    return parts,colliders
conditionRows={r['id']:r for r in data}
def condition(row,seen=None):
    seen=set() if seen is None else set(seen);seen.add(row['id']);c=row['cls'].replace('ModelConditionTest_','');f=row['fields']
    if c=='RoofLeft' or c=='RoofRight':return dict(kind=c[4:].lower(),angle=f['angle'],shape=f['shape'])
    if c=='RoofTop':return dict(kind='top')
    if c=='RoofBottom':return dict(kind='bottom')
    if c=='RoofTriangle':return dict(kind='constant',value=currentPiece=='roof.triangle')
    if c=='RoofSquare':return dict(kind='constant',value=currentPiece!='roof.triangle')
    if c=='WallFull':return dict(kind='wall_full')
    if c in ['WallLeft','WallRight','WallTriangleLeft','WallTriangleRight']:return dict(kind='wall_cut_'+('left' if c.endswith('Left') else 'right'))
    if c in ['WallCornerLeft','WallCornerRight']:return dict(kind='wall_corner_'+c[10:].lower())
    if 'reference' in f:
        ref=conditionRows.get(f['reference']['m_PathID']);tests=[condition(r,seen) for r in byPath.get(ref['path'],[]) if r['cls'].startswith('ModelConditionTest_') and r['id'] not in seen] if ref else []
        return dict(kind='not',tests=tests)
    if c in ['Socket','SocketEmpty']:return dict(kind='empty_wall')
    if c in ['True','FoundationSide','FoundationCornerLeft','FoundationCornerRight','Inside','Outside','Variant','RampLow','RampHigh']:return dict(kind='constant',value=True)
    if c=='SpiralStairs':return dict(kind='constant',value=False)
    raise ValueError(('Unsupported native condition',c,f))
pieceNames=['foundation','wall','floor','wall.window','wall.doorway','wall.half','wall.frame','foundation.triangle','floor.triangle','roof','roof.triangle','wall.low','floor.frame','floor.triangle.frame','foundation.steps','stairs.l','stairs.u']
for name in pieceNames:
    currentPiece=name
    root=name if name not in ['stairs.l','stairs.u'] else f'assets/prefabs/building core/{name}/block.stair.{"lshape" if name=="stairs.l" else "ushape"}.prefab'
    rows=byPath[root];build=next(r for r in rows if r['cls']=='BuildingBlock');construction=next(r for r in rows if r['cls']=='Construction');f=construction['fields'];bound=build['fields']['bounds'];sockets=[];terrain=[];checks=[]
    for path,rs in byPath.items():
        if not path.startswith(root+'/'):continue
        for r in rs:
            t=r['fields'];M=np.array(r['matrix'])
            if 'socketName' in t:
                terrainSocket='placementHeight' in t;s=dict(name=path.replace(root,name,1),cls='Socket_Terrain' if terrainSocket else 'NeighbourSocket' if r['cls']=='NeighbourSocket' else 'ConstructionSocket',pos=M[:3,3].tolist(),rot=matrixQuat(M),male=bool(t.get('male')),female=bool(t.get('female')),male_dummy=bool(t.get('maleDummy')),female_dummy=bool(t.get('femaleDummy')),type=t.get('socketType',-2),rotation_degrees=t.get('rotationDegrees',0),rotation_offset=t.get('rotationOffset',0),restrict_rotation=bool(t.get('restrictPlacementRotation')),restrict_angle=bool(t.get('restrictPlacementAngle')),face_angle=t.get('faceAngle',0),angle_allowed=t.get('angleAllowed',150),female_no_stability=bool(t.get('femaleNoStability')),support=t.get('support',1),monogamous=bool(t.get('monogamous')),select_size=vec(t['selectSize']),select_center=vec(t['selectCenter']));sockets.append(s)
                mods=[r0 for p0,rs0 in byPath.items() if p0.startswith(path+'/') for r0 in rs0 if r0['cls']=='SocketMod_TerrainCheck'];inverse=np.linalg.inv(M);s['terrain_checks']=[dict(pos=(inverse@np.array(r0['matrix'])@np.array([0,0,0,1]))[:3].tolist(),wants=bool(r0['fields']['wantsInTerrain'])) for r0 in mods]
                if terrainSocket:terrain.extend(dict(pos=np.array(r0['matrix'])[:3,3].tolist(),wants=bool(r0['fields']['wantsInTerrain'])) for r0 in mods)
            if r['cls'].startswith('DeployVolume') and 'layers' in t and 'bounds' in t and '/deploy/' in path:
                names=[]
                for ref in t.get('entityList',[]):
                    target=ptr(r,ref).read_typetree();go=ptr(r,target['m_GameObject']).read_typetree();nativeName=go['m_Name'].lower()
                    for pieceName in pieceNames:
                        if nativeName==pieceName or '/building core/'+pieceName+'/' in nativeName:names.append(pieceName);break
                    else:names.append(nativeName)
                b=t['bounds'];center=(M@[*vec(b['m_Center']),1])[:3];bits=t['layers']['m_Bits'];checks.append(dict(center=center.tolist(),extents=vec(b['m_Extent']),rot=matrixQuat(M),include=not bool(t.get('ignore')),blocks_world=bool(bits&65536),blocks_buildings=bool(bits&2097152),blocks_players=bool(bits&131072),blocks_deployed=bool(bits&256),pieces=names))
    grades=[];baseColliders=[]
    for gi,grade in enumerate(['twig','wood','stone','metal','toptier']):
        native=next(r for r in rows if 'gradeData' in r and r['gradeData']['type']==gi and r['gradeData'].get('skin',0)==0);gd=native['gradeData'];skin=guids[native['fields']['skinObject']['guid']];sections=[]
        for path,rs in byPath.items():
            if path!=skin and not path.startswith(skin+'/'):continue
            conditional=next((r for r in rs if r['cls']=='ConditionalModel'),None)
            if not conditional or not conditional['fields'].get('onServer'):continue
            prefab=guids.get(conditional['fields']['prefab']['guid']);parts,colliders=mesh_model(prefab,np.array(conditional['matrix']));tests=[condition(r) for r in rs if r['cls'].startswith('ModelConditionTest_')]
            key=f'{name}_{grade}_{len(sections)}';out=OUT/'meshes'/f'{key}.json';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(json.dumps(dict(parts=parts),separators=(',',':')),encoding='utf8');record(out,prefab)
            sections.append(dict(mesh=key,visible=bool(parts),tests=tests,colliders=colliders));print('SECTION',key,len(parts),len(colliders),flush=True)
        if not sections:
            parts,colliders=mesh_model(skin);key=f'{name}_{grade}';out=OUT/'meshes'/f'{key}.json';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(json.dumps(dict(parts=parts),separators=(',',':')),encoding='utf8');record(out,skin);sections.append(dict(mesh=key,visible=bool(parts),tests=[],colliders=colliders));print('MODEL',key,len(parts),len(colliders),flush=True)
        protection=ptr(dict(file='CAB-e2446ae3835fd7310524e3e713bd9b72'),gd['damageProtecton']).read_typetree();protection=protection.get('amounts',protection.get('protection',[]));grades.append(dict(grade=grade,health=gd['baseHealth']*f['healthMultiplier'],protection=protection,sections=sections))
        if gi==0:baseColliders=[b for s in sections if not s['tests'] for b in s['colliders']]
    if not baseColliders:baseColliders=[dict(center=vec(bound['m_Center']),extents=vec(bound['m_Extent']))]
    out=OUT/f'{name}.json';out.write_text(json.dumps(dict(name=name,bounds=dict(center=vec(bound['m_Center']),extents=vec(bound['m_Extent'])),max_distance=f['maxplaceDistance'],rotation_amount=f['rotationAmount']['y'],can_rotate=bool(f['canRotateAfterPlacement']),colliders=baseColliders,sockets=sockets,placement_checks=checks,terrain_checks=terrain,sight_points=[vec(v) for v in f['alternativeLOSPositions']],alternate_sight=bool(f['alternativeLOSChecks']),check_parent_sight=bool(f['enforceLineOfSightCheckAgainstParentEntity']),grades=grades),separators=(',',':')),encoding='utf8');record(out,root);print('PIECE',name,len(sockets),flush=True)
exports={}
for key,m in materials.items():
    refs=[];file=m.object_reader.assets_file
    for prop,slot in m.m_SavedProperties.m_TexEnvs:
        p=slot.m_Texture
        if p.path_id and prop in ['_MainTex','_BaseColorMap']:refs.append(dict(property=prop,external=file.externals[p.file_id-1].name if p.file_id else file.name,id=p.path_id,scale=[slot.m_Scale.x,slot.m_Scale.y],offset=[slot.m_Offset.x,slot.m_Offset.y],texture=f'rustcraft:textures/rust/{p.path_id}.png'))
    exports[key]=dict(name=m.m_Name,textures=refs)
del env,materials,files;gc.collect()
refs={(r['external'],r['id']) for m in exports.values() for r in m['textures'] if not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
for path in S.glob('textures.*.bundle'):
    b=Bundle(path)
    for cab in b.nodes:
        ids={i for ext,i in refs if ext==cab}
        if not ids:continue
        e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
        for oid in ids:
            t=objects[oid].read();s=t.m_StreamData
            if s and s.size:t.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
            out=DEST/'textures/rust'/f'{oid}.png';t.image.save(out);record(out,t.m_Name)
    b.close()
out=OUT/'materials.json';out.write_text(json.dumps(exports,separators=(',',':')),encoding='utf8');record(out,'Native prefab material references')
(R/'asset-import/donor-building-provenance-0827.json').write_text(json.dumps(provenance,indent=2),encoding='utf8');print('DONOR_BUILDING_EXPORT_OK',len(provenance),flush=True)
