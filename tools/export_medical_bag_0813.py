from pathlib import Path
import json,copy,hashlib,gc
exec(Path(__file__).with_name('export_expansion_assets.py').read_text(encoding='utf-8').split('for key,(modelpath')[0])
configs={
 'medical_syringe':('assets/prefabs/tools/medical syringe/model/v_medical_syringe.fbx','assets/prefabs/tools/medical syringe/model/v_medical_syringe_anims.fbx','assets/prefabs/tools/medical syringe/materials/medicalsyringe.mat'),
 'bandage':('assets/prefabs/weapons/bandage/model/v_bandages.fbx','assets/prefabs/weapons/bandage/model/v_bandages_','assets/prefabs/weapons/bandage/model/materials/bandages.mat')}
events={}
for key,(path,prefix,matpath) in configs.items():
 nodes,rs,ids,ws=tree(path);clipsrc=[(p,o) for p,o in env.container.items() if o.type.name=='AnimationClip' and (p==prefix if prefix.endswith('.fbx') else p.startswith(prefix))]
 for p in sorted(set(p for p,o in clipsrc)):merge_nodes(nodes,tree(p)[0])
 mid=material(matpath);parts=[]
 for node,r,mp,sk in rs:
  mesh=mp.read();h=MeshHandler(mesh);h.process();print('PART',key,mesh.m_Name,flush=True)
  palette=[{'bone':ids[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)] if sk else [{'bone':node,'bind':list(np.eye(4).T.flatten())}]
  for sub,tris in enumerate(h.get_triangles()):
   pm=material('assets/prefabs/weapons/bandage/model/materials/bandages_alpha.mat') if key=='bandage' and sub==1 else mid
   if len(r.m_Materials)>sub and r.m_Materials[sub].path_id:
    m=r.m_Materials[sub].read()
    if any(n in m.m_Name.lower() for n in ['bandage','syringe']):pm=str(m.object_reader.path_id);materials[pm]=m
   parts.append({'name':mesh.m_Name,'material':pm,'vertices':[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)],'weights':[list(w)+[0]*(4-len(w)) for w in (h.m_BoneWeights or [[1,0,0,0]]*len(h.m_Vertices))],'boneIndices':[list(v)+[0]*(4-len(v)) for v in (h.m_BoneIndices or [[0,0,0,0]]*len(h.m_Vertices))],'palette':palette,'triangles':[i for tri in tris for i in tri]})
 names={n['name']:i for i,n in enumerate(nodes)}
 for arm in copy.deepcopy(native['parts']):
  for b in arm['palette']:b['bone']=names[b['name']]
  parts.append(arm)
 clips={};events[key]={}
 for p,o in clipsrc:
  d=o.read_typetree();name=d['m_Name'].lower().replace('v_bandages_','');state={'wraparm':'heal','wrapother':'heal_other','wraphead':'wraphead','attack':'heal','attack_alt':'heal_other','attack_alt_wounded':'heal_wounded','inject_self':'heal','inject_friend':'heal_other','inject_friend_wounded':'heal_wounded','admire':'inspect'}.get(name,name)
  clips[state]=clip_tracks(d,nodes);events[key][state]=d.get('m_Events',[])
 print('CLIPS',key,[(k,v['duration']) for k,v in clips.items()],flush=True)
 assert 'idle' in clips and 'deploy' in clips and 'heal' in clips,key
 out=OUT/f'{key}.json';out.write_text(json.dumps({'nodes':nodes,'parts':parts,'animations':clips,'source':path,'armsSource':native['source']},separators=(',',':')),encoding='utf-8');record(out,path)
# The individual-item fallback is generic_world's native burlap sack, not item_drop's container bag.
for key,path in [('ground_item_bag','assets/prefabs/misc/burlap sack/burlapsack.fbx'),('held_medical_syringe','assets/prefabs/tools/medical syringe/model/w_medical_syringe.fbx'),('held_bandage','assets/prefabs/weapons/bandage/model/w_bandage.fbx')]:
 nodes,rs,ids,ws=tree(path);parts=[]
 for node,r,mp,sk in rs:
  h=MeshHandler(mp.read());h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   m=r.m_Materials[min(sub,len(r.m_Materials)-1)].read();mid=material('assets/prefabs/weapons/bandage/model/materials/bandages.mat') if key=='held_bandage' and m.m_Name=='Default-Material' else str(m.object_reader.path_id)
   if m.m_Name!='Default-Material':materials[mid]=m
   vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm);vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mp.read().m_Name,'material':mid,'vertices':vs})
 coords=np.array([v[:3] for p in parts for v in p['vertices']]);lo=coords.min(axis=0);hi=coords.max(axis=0);center=(lo+hi)/2
 if key=='ground_item_bag':center[1]=lo[1]
 for part in parts:
  for v in part['vertices']:v[:3]=list(np.array(v[:3])-center)
 out=DEST/'rust/addons'/f'{key}.json';out.write_text(json.dumps({'parts':parts,'source':path,'bounds':[list(lo-center),list(hi-center)]},separators=(',',':')),encoding='utf-8');record(out,path);print('STATIC',key,hi-lo,flush=True)
exports=json.loads((DEST/'rust/weapon-materials.json').read_text(encoding='utf-8'));file=next(f for f in env.files.values() if hasattr(f,'externals'))
for key,m in materials.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 exports[key]={'name':m.m_Name,'textures':refs}
del env,roots,allobjects,materials;gc.collect()
inv=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text(encoding='utf-8'))
for m in exports.values():
 for r in m['textures']:
  if r['property'] not in ('_MainTex','_BaseColorMap') or 'id' not in r:continue
  r['texture']=f"rustcraft:textures/rust/{r['id']}.png";out=DEST/'textures/rust'/f"{r['id']}.png"
  if out.exists():continue
  row=next(x for x in inv if x['id']==r['id']);b=Bundle(SHARED/row['bundle']);e=UnityPy.load(b.stream(row['cab']));tex=next(o for o in e.objects if o.path_id==r['id']).read();s=tex.m_StreamData
  if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
  im=tex.image.convert('RGBA');im.putalpha(255);im.save(out);record(out,tex.m_Name,r['id']);b.close();del e
out=DEST/'rust/weapon-materials.json';out.write_text(json.dumps(exports,separators=(',',':')),encoding='utf-8');record(out,'native medical / burlap materials');(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2),encoding='utf-8')
for p in (ROOT/'asset-import').glob('*provenance.json'):
 data=json.loads(p.read_text(encoding='utf-8'))
 if isinstance(data,list):
  changed=False
  for row in data:
   if row.get('output','').endswith('rust/weapon-materials.json'):row['sha256']=hashlib.sha256(out.read_bytes()).hexdigest();row['adaptation0813']='Appended original medicine and ground sack materials';changed=True
  if changed:p.write_text(json.dumps(data,indent=2),encoding='utf-8')
from PIL import Image
for key,short in [('medical_syringe','syringe.medical'),('bandage','bandage')]:
 source=SHARED.parent/'items'/f'{short}.png';out=DEST/'textures/item'/f'{key}.png';Image.open(source).save(out);record(out,str(source));(DEST/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{key}'}}),encoding='utf-8')
(ROOT/'asset-import/medical-bag-0813-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf-8');(ROOT/'asset-import/medical-events-0813.json').write_text(json.dumps(events,indent=2),encoding='utf-8');print('MEDICAL_BAG_ASSETS_OK',flush=True)
# Preserve the alpha cloth pass separately from opaque bandage packaging.
exec(Path(__file__).with_name('fix_bandage_material_0813.py').read_text(encoding='utf-8'))
