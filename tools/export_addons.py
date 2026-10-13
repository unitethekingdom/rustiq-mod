"""Extract local Rust tool rigs, original doors/locks and matching materials."""
import json, math, hashlib, zlib
import numpy as np
from pathlib import Path
# Reuse decoding helpers, stop before the weapon export calls.
exec(Path(__file__).with_name('export_weapons.py').read_text().split("export('ak',")[0])
contentbundle=Bundle(SHARED/"content.bundle")
OriginalMeshHandler=MeshHandler
def MeshHandler(mesh):
 stream=mesh.m_StreamData
 if stream and stream.path and stream.size:
  mesh.m_VertexData.m_DataSize=contentbundle.read(stream.path.rsplit("/",1)[-1],stream.offset,stream.size);stream.path=""
 return OriginalMeshHandler(mesh)
allobjects={o.path_id:o for o in env.objects}
def matrix(t):
 q=quat(t.m_LocalRotation);x,y,z,w=q
 R=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
 M=np.eye(4);M[:3,:3]=R@np.diag(vec(t.m_LocalScale));M[:3,3]=vec(t.m_LocalPosition);return M
def tree(path):
 nodes=[];renderers=[];byid={};world=[]
 def walk(go,parent,path):
  comps=[c.component.read() for c in go.m_Component if c.component.path_id];t=next(c for c in comps if c.__class__.__name__=='Transform');i=len(nodes);byid[t.object_reader.path_id]=i
  nodes.append({'name':go.m_Name,'path':path,'parent':parent,'t':vec(t.m_LocalPosition),'q':quat(t.m_LocalRotation),'s':vec(t.m_LocalScale)})
  world.append(matrix(t) if parent<0 else world[parent]@matrix(t))
  if not any(v in go.m_Name.lower() for v in ['lod1','lod2','lod3','collider','collision','_col']):
   skin=next((c for c in comps if c.__class__.__name__=='SkinnedMeshRenderer'),None);mr=next((c for c in comps if c.__class__.__name__=='MeshRenderer'),None);mf=next((c for c in comps if c.__class__.__name__=='MeshFilter'),None)
   if skin:renderers.append((i,skin,skin.m_Mesh,True))
   elif mr and mf:renderers.append((i,mr,mf.m_Mesh,False))
  for child in t.m_Children:
   g=child.read().m_GameObject.read();walk(g,i,(path+'/' if path else '')+g.m_Name)
 walk(roots[path].read(),-1,'');return nodes,renderers,byid,world
static={
 'door_wood':'assets/content/building/parts/log/wall.doorway.door.fbx',
 'door_metal':'assets/content/building/parts/corrugated/wall.doorway.door.fbx',
 'door_armored':'assets/content/building/parts/armored/wall.doorway.door.fbx',
 'key_lock':'assets/prefabs/locks/keylock/model/keylock.fbx',
 'code_lock':'assets/prefabs/locks/keypad/model/keypad.fbx'}
for key,path in static.items():
 nodes,rs,ids,ws=tree(path);parts=[]
 for node,r,meshptr,skinned in rs:
  mesh=meshptr.read();h=MeshHandler(mesh);h.process();M=ws[node];normal=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=ptr.read();mid=str(material.object_reader.path_id);materials[mid]=material;vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=normal@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm)
     vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 assert parts,key
 vs=np.array([v[:3] for p in parts for v in p['vertices']]);lo=vs.min(axis=0);hi=vs.max(axis=0);print('STATIC',key,'bounds',lo,hi,'materials',[p['material'] for p in parts],flush=True)
 # Unity authored door is in XY, pivot convention varies by asset. Map physical leaf to doorway.
 if key.startswith('door_'):
  # Authored door faces lie in YZ; rotate -90 degrees into doorway XY.
  for p in parts:
   for v in p['vertices']:v[0],v[2],v[5],v[7]=v[2],-v[0],v[7],-v[5]
  vs=np.array([v[:3] for p in parts for v in p['vertices']]);lo=vs.min(axis=0);hi=vs.max(axis=0)
  for p in parts:
   for v in p['vertices']:
    v[0]=(v[0]-(lo[0]+hi[0])/2)/(hi[0]-lo[0]);v[1]=(v[1]-lo[1])*2/(hi[1]-lo[1]);v[2]=(v[2]-(lo[2]+hi[2])/2)*(.14/(hi[2]-lo[2]))
 else:
  for p in parts:
   for v in p['vertices']:v[0],v[2],v[5],v[7]=v[2],-v[0],v[7],-v[5]
  vs=np.array([v[:3] for p in parts for v in p['vertices']]);lo=vs.min(axis=0);hi=vs.max(axis=0)
  scale=.22/max(hi-lo)
  for p in parts:
   for v in p['vertices']:
    v[:3]=list((np.array(v[:3])-(lo+hi)/2)*scale)
 out=DEST/'rust/addons'/f'{key}.json';out.parent.mkdir(exist_ok=True);out.write_text(json.dumps({'parts':parts,'source':path},separators=(',',':')));record(out,path)
for key,path,animpath,matid in [
 ('building_plan','assets/prefabs/tools/planner/model/v_building_planner.fbx','assets/prefabs/tools/planner/model/v_building_planner_anims.fbx',-9028208512449088500),
 ('hammer','assets/prefabs/weapons/hammer/model/v_hammer.fbx','assets/prefabs/weapons/hammer/model/v_hammer_anims.fbx',4341610115874278004)]:
 nodes,rs,ids,ws=tree(path);other,_,_,_=tree(animpath);paths={n['path']:i for i,n in enumerate(nodes)}
 for n in other:
  if n['path'] in paths:continue
  parent=n['path'].rsplit('/',1)[0] if '/' in n['path'] else '';n['parent']=paths[parent];paths[n['path']]=len(nodes);nodes.append(n)
 parts=[]
 for node,r,meshptr,skinned in rs:
  mesh=meshptr.read();h=MeshHandler(mesh);h.process()
  material=allobjects[matid].read();mid=str(matid);materials[mid]=material
  palette=[{'bone':ids[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)] if skinned else [{'bone':node,'bind':list(np.eye(4).T.flatten())}]
  for tris in h.get_triangles():
   vs=[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)]
   weights=h.m_BoneWeights or [[1,0,0,0]]*len(vs);indices=h.m_BoneIndices or [[0,0,0,0]]*len(vs)
   if not h.m_BoneWeights:palette=[{'bone':next(i for i,n in enumerate(nodes) if n['name']==('weapon_root' if key=='building_plan' else 'hammer_handle')),'bind':list(np.eye(4).T.flatten())}]
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs,'weights':[list(v)+[0]*(4-len(v)) for v in weights],'boneIndices':[list(v)+[0]*(4-len(v)) for v in indices],'palette':palette,'triangles':[v for tri in tris for v in tri]})
 clips={}
 for p,o in env.container.items():
  if p==animpath and o.type.name=='AnimationClip':
   raw=o.read_typetree();name=raw['m_Name'].lower();print('TOOLCLIP',key,name,flush=True)
   state='idle' if 'idle' in name else 'deploy' if 'deploy' in name or 'draw' in name else 'fire' if any(x in name for x in ['attack','build','repair','strike','hit','apply']) else name
   if state not in clips:clips[state]=clip_tracks(raw,nodes)
 assert 'idle' in clips and parts,(key,clips.keys())
 out=OUT/f'{key}.json';out.write_text(json.dumps({'nodes':nodes,'parts':parts,'animations':clips,'source':path},separators=(',',':')));record(out,path)
# Inspect compatible historic arm mesh and current full arm segments, preserve info for repair.
for path in ['assets/content/player/animations/playerupdateanims/rustplayermodelexport_alex.fbx','assets/content/player/clothing/skin/core/rustplayermodel_male.fbx']:
 nodes,rs,ids,ws=tree(path)
 for i,r,m,s in rs:
  mesh=m.read();print('PLAYERMESH',path,mesh.m_Name,'id',mesh.object_reader.path_id,'bones',len(r.m_Bones) if s else 0,flush=True)
file=next(f for f in env.files.values() if hasattr(f,'externals'));exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text())
for key,m in materials.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 exports[key]={'name':m.m_Name,'textures':refs}
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2));(ROOT/'asset-import/addon-provenance.json').write_text(json.dumps(provenance,indent=2));print('ADDONS_EXPORT_OK',flush=True)

# Arms: retain original skin vertices and solve each bind against its nearest
# animated ancestor. Missing twist bones must not inherit incompatible rotations.
source='assets/content/player/clothing/skin/core/rustplayermodel_male.fbx'
snodes,srs,sids,sws=tree(source);sname={n['name']:i for i,n in enumerate(snodes)}
for key in ['ak','sar','building_plan','hammer']:
 out=OUT/f'{key}.json';model=json.loads(out.read_text());names={n['name']:i for i,n in enumerate(model['nodes'])};model['parts']=[p for p in model['parts'] if not p['name'].startswith('rust_arms')]
 for ni,r,meshptr,skinned in srs:
  name=snodes[ni]['name']
  if name not in ['PlayerModelHands_Male_LOD0','PlayerModelTorso_Male_LOD0']:continue
  mesh=meshptr.read();h=MeshHandler(mesh);h.process();palette=[]
  sourcebones=[]
  for i,b in enumerate(r.m_Bones):
   bi=sids[b.path_id];original=bi
   while snodes[bi]['name'] not in names and snodes[bi]['parent']>=0:bi=snodes[bi]['parent']
   bn=snodes[bi]['name'];sourcebones.append(snodes[original]['name'])
   if bn not in names:bn=next(n for n in names if 'spine' in n.lower())
   B=np.array(mat(mesh.m_BindPose[i])).reshape((4,4),order='F');B=np.linalg.inv(sws[bi])@sws[original]@B
   palette.append({'bone':names[bn],'bind':list(B.flatten(order='F'))})
  triangles=[tri for sub in h.get_triangles() for tri in sub]
  if 'Torso' in name:
   def arm(i):return sum(w for w,bi in zip(h.m_BoneWeights[i],h.m_BoneIndices[i]) if any(x in sourcebones[bi] for x in ['forearm','hand']))>.99
   triangles=[tri for tri in triangles if all(arm(i) for i in tri)]
  used=sorted({i for tri in triangles for i in tri});remap={old:i for i,old in enumerate(used)}
  material=r.m_Materials[0].read();mid=str(material.object_reader.path_id);materials[mid]=material
  # Keep the existing darker skin material for hands and upper arms.
  mid='3883079550371537753'
  model['parts'].append({'name':'rust_arms_'+name,'material':mid,'vertices':[[*h.m_Vertices[i][:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i in used],'weights':[h.m_BoneWeights[i] for i in used],'boneIndices':[h.m_BoneIndices[i] for i in used],'palette':palette,'triangles':[remap[i] for tri in triangles for i in tri]})
  print('REPAIRED_ARMS',key,name,len(used),len(triangles),flush=True)
 out.write_text(json.dumps(model,separators=(',',':')))
print('ARMS_REPAIR_OK',flush=True)
