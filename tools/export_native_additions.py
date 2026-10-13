"""First-person Rust arm meshes and native frame/double-door geometry."""
import json,math,hashlib
import numpy as np
from pathlib import Path
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
reports=[]
for key,path in [('legacy','assets/prefabs/weapons/arms/model/v_arms_only.fbx')]:
 nodes,rs,ids,ws=tree(path);parts=[]
 print('ARMRIG',key,len(nodes),'names',[n['name'] for n in nodes],flush=True)
 for node,r,mp,sk in rs:
  mesh=mp.read();h=MeshHandler(mesh);h.process();print('ARMMESH',key,mesh.m_Name,'vertices',len(h.m_Vertices),'bones',len(r.m_Bones) if sk else 0,'materials',[p.path_id for p in r.m_Materials],flush=True)
  if not sk:continue
  palette=[{'name':nodes[ids[b.path_id]]['name'],'bone':ids[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)]
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=ptr.read();mid=str(ptr.path_id);materials[mid]=material
   weights=h.m_BoneWeights;indices=h.m_BoneIndices;assert weights and indices,(key,mesh.m_Name)
   parts.append({'name':'rust_arms_native_'+mesh.m_Name,'material':mid,'vertices':[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)],'weights':[list(w)+[0]*(4-len(w)) for w in weights],'boneIndices':[list(w)+[0]*(4-len(w)) for w in indices],'palette':palette,'triangles':[v for tri in tris for v in tri]})
 assert parts,key
 out=ROOT/'asset-import'/f'native-arms-{key}.json';out.write_text(json.dumps({'nodes':nodes,'parts':parts,'source':path},separators=(',',':')))
 for m in materials.values():print('ARMMATERIAL',m.m_Name,[(prop,slot.m_Texture.path_id) for prop,slot in m.m_SavedProperties.m_TexEnvs],flush=True)
# Cache raw world geometry; coordinate normalization is an independent step.
paths={
 'wall_frame_twig':'assets/prefabs/building core/wall.frame/models/wall.frame.twig.fbx',
 'wall_frame_wood':'assets/prefabs/building core/wall.frame/models/wall.frame.wood.fbx',
 'wall_frame_stone':'assets/prefabs/building core/wall.frame/models/wall.frame.stone.fbx',
 'wall_frame_metal':'assets/prefabs/building core/wall.frame/models/wall.frame.metal.fbx',
 'wall_frame_armored':'assets/prefabs/building core/wall.frame/models/wall.frame.toptier.fbx'}
for grade,source in [('wood','wood'),('metal','metal'),('armored','toptier')]:
 paths[f'double_frame_{grade}']=f'assets/prefabs/building/door.double.hinged/model/doubledoor.frame.{source}.fbx'
 for side in ['l','r']:
  paths[f'double_door_{grade}_{side}']=f'assets/prefabs/building/door.double.hinged/model/doubledoor.{source}_{side}.fbx'
  paths[f'double_handle_{grade}_{side}']=f'assets/prefabs/building/door.double.hinged/model/doubledoor.{source}.handle_{side}.fbx'
for grade,source in [('wood','log'),('metal','corrugated'),('armored','armored')]:
 paths[f'door_{grade}']=f'assets/content/building/parts/{source}/wall.doorway.door.fbx'
for side in ['l','r']:
 paths[f'double_hatch_armored_{side}']=f'assets/prefabs/building/door.double.hinged/model/doubledoor.toptier.hatch_{side}.fbx'
paths['single_hatch_armored']='assets/content/building/parts/armored/wall.doorway.door.hatch.fbx'
for key,path in paths.items():
 nodes,rs,ids,ws=tree(path);parts=[]
 for node,r,mp,sk in rs:
  mesh=mp.read();h=MeshHandler(mesh);h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=ptr.read();mid=str(ptr.path_id);materials[mid]=material;vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm);vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 assert parts,key
 out=ROOT/'asset-import'/f'{key}-raw.json';out.write_text(json.dumps({'parts':parts,'source':path},separators=(',',':')));print('FRAME',key,flush=True)
# Native double doors use building meshes, rather than store preview materials.
for p,o in env.container.items():
 if o.type.name in ['GameObject','Material'] and ('door.double.hinged' in p or ('/parts/' in p and 'double' in p)):
  print('DOUBLE_SOURCE',p,o.type.name,o.path_id,flush=True)
file=next(f for f in env.files.values() if hasattr(f,'externals'));exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text())
for key,m in materials.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 exports[key]={'name':m.m_Name,'textures':refs}
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2));print('NATIVE_ADDITIONS_OK',flush=True)
