"""Native Rust weapons, tools, ore stages and item art. Does not modify old models."""
from pathlib import Path
import copy,gc,json,numpy as np
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
P='assets/prefabs/weapons/'
configs={
 'bow':('bow/model/v_bow.fbx','bow/model/v_bow_anims.fbx','bow/model/materials/bow.mat'),
 'crossbow':('crossbow/model/v_crossbow.fbx','crossbow/model/v_crossbow_anims.fbx','crossbow/model/materials/crossbow.mat'),
 'revolver':('revolver/model/v_revolver.fbx','revolver/model/v_revolver@','revolver/model/materials/revolver.mat'),
 'thompson':('thompson/model/v_thompson.fbx','thompson/model/v_thompson@','thompson/model/materials/v_thompson.mat'),
 'nailgun':('nailgun/model/v_nailgun.fbx','nailgun/model/v_nailgun@','nailgun/materials/nailgun.mat'),
 'stone_hatchet':('stone hatchet/model/v_hatchet_stone.fbx','stone hatchet/model/v_hatchet@','stone hatchet/model/materials/stone_hatchet.mat'),
 'stone_pickaxe':('stone pickaxe/model/v_stone_pickaxe.fbx','stone hatchet/model/v_hatchet@','stone pickaxe/textures/stone_pickaxe.mat'),
 'metal_hatchet':('hatchet/model/v_hatchet.fbx','stone hatchet/model/v_hatchet@','hatchet/model/materials/v_axe_mat.mat'),
 'metal_pickaxe':('pickaxe/model/v_pickaxe.fbx','pickaxe/model/v_pickaxe@','pickaxe/model/materials/v_pickaxe.mat'),
 'salvaged_icepick':('salvaged_icepick/model/v_salvaged_icepick.fbx','salvaged_icepick/model/v_salvaged_icepick@','salvaged_icepick/model/materials/salvaged_icepick.mat'),
 'salvaged_axe':('salvaged_axe/model/v_salvaged_axe_rig.fbx','salvaged_axe/model/v_salvaged_axe_anims.fbx','salvaged_axe/model/materials/salvaged_axe.mat'),
 'rock':('rock/model/v_rock.fbx','rock/model/v_rock_anims.fbx','rock/model/materials/rock.mat'),
 'rust_torch':('torch/model/v_torch.fbx','torch/model/v_torch@','torch/model/materials/v_torch.mat')}
native=json.loads((ROOT/'asset-import/native-arms-legacy.json').read_text());events={}
def clip_state(name):
 n=name.lower().replace('v_salvaged_axe_','')
 return {'idle_loaded':'idle','idle_unloaded':'empty_idle','deploy_loaded':'deploy','deploy_unloaded':'empty_deploy',
 'admire_loaded':'inspect','admire_unloaded':'empty_inspect','admire':'inspect','idle_ads':'ads','attack':'fire',
 'attack_ads':'fire_ads','attack1':'fire','attack_1':'fire','attack2':'fire2','attack_2':'fire2',
 'attack1_hit':'hit','attack_1_hit':'hit','attack2_hit':'hit2','attack_2_hit':'hit2','attack_hit':'hit',
 'fire-1':'fire','fire-1_ads':'fire_ads','fire_1':'fire','dryfire':'dry','drawarrow':'draw','idledrawn':'drawn',
 'cancelarrow':'cancel','lit_idle':'lit_idle','lit_attack':'lit_fire','lit_deploy':'lit_deploy'}.get(n,n)
def merge_nodes(nodes,other):
 paths={n['path']:i for i,n in enumerate(nodes)}
 for n in other:
  if n['path'] in paths:continue
  parent=n['path'].rsplit('/',1)[0] if '/' in n['path'] else ''
  n=copy.deepcopy(n);n['parent']=paths[parent];paths[n['path']]=len(nodes);nodes.append(n)
def material(path):
 m=next(o.read() for p,o in env.container.items() if p==path and o.type.name=='Material');mid=str(m.object_reader.path_id);materials[mid]=m;return mid
for key,(modelpath,animationpath,matpath) in configs.items():
 path=P+modelpath;prefix=P+animationpath;nodes,renderers,ids,ws=tree(path)
 clipsrc=[(p,o) for p,o in env.container.items() if o.type.name=='AnimationClip' and (p==prefix if prefix.endswith('.fbx') else p.startswith(prefix))]
 assert clipsrc,(key,prefix)
 output=OUT/f'{key}.json'
 if output.exists():
  cached=json.loads(output.read_text())
  if cached.get('source')==path and cached.get('armsSource')==native['source']:
   material(P+matpath)
   if key=='nailgun':material(P+'nailgun/materials/ammong.mat')
   events[key]={clip_state(o.read_typetree()['m_Name']):o.read_typetree().get('m_Events',[]) for p,o in clipsrc}
   record(output,path);print('CACHED_MODEL_OK',key,flush=True);continue
 for p in sorted(set(p for p,o in clipsrc)):merge_nodes(nodes,tree(p)[0])
 mid=material(P+matpath);parts=[]
 for node,r,mp,sk in renderers:
  mesh=mp.read();h=MeshHandler(mesh);h.process()
  if sk:
   palette=[{'bone':ids[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)]
  else:
   socket=next((i for i,n in enumerate(nodes) if n['name'].lower() in ['weaponbody','axe','axe_root','axe_handle','weapon_root','salvaged_axe']),None)
   assert socket is not None,(key,[n['name'] for n in nodes])
   palette=[{'bone':socket,'bind':list(np.eye(4).T.flatten())}]
  for sub,tris in enumerate(h.get_triangles()):
   pm=material(P+'nailgun/materials/ammong.mat') if key=='nailgun' and mesh.m_Name.startswith('Ammo') else mid
   parts.append({'name':mesh.m_Name,'material':pm,'vertices':[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)],
    'weights':[list(w)+[0]*(4-len(w)) for w in (h.m_BoneWeights or [[1,0,0,0]]*len(h.m_Vertices))],
    'boneIndices':[list(v)+[0]*(4-len(v)) for v in (h.m_BoneIndices or [[0,0,0,0]]*len(h.m_Vertices))],
    'palette':palette,'triangles':[i for tri in tris for i in tri]})
 names={n['name']:i for i,n in enumerate(nodes)}
 for arm in copy.deepcopy(native['parts']):
  for b in arm['palette']:b['bone']=names[b['name']]
  parts.append(arm)
 animations={};events[key]={}
 for p,o in clipsrc:
  d=o.read_typetree();state=clip_state(d['m_Name'])
  if state in animations:continue
  animations[state]=clip_tracks(d,nodes);events[key][state]=d.get('m_Events',[])
 assert 'idle' in animations and 'fire' in animations and 'deploy' in animations,key
 output.write_text(json.dumps({'nodes':nodes,'parts':parts,'animations':animations,'source':path,'armsSource':native['source']},separators=(',',':')));record(output,path)
 print('EXPANSION_MODEL_OK',key,len(parts),len(animations),flush=True)
for stage in range(1,5):
 path=f'assets/content/nature/ores/models/ore_node_stage_{stage}.fbx';nodes,rs,ids,ws=tree(path)
 for ore,suffix in [('stone','rock'),('metal','metal'),('sulfur','sulfur')]:
  mid=material(f'assets/content/nature/ores/models/materials/ore_node_{suffix}.mat');parts=[]
  for node,r,mp,sk in rs:
   h=MeshHandler(mp.read());h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T;vs=[]
   for tris in h.get_triangles():
    for tri in tris:
     for i in tri:
      pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm)
      vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':f'{ore}_stage_{stage}','material':mid,'vertices':vs})
  coords=np.array([v[:3] for p in parts for v in p['vertices']]);lo=coords.min(axis=0);hi=coords.max(axis=0);center=(lo+hi)/2;center[1]=lo[1]
  for p in parts:
   for v in p['vertices']:v[:3]=list(np.array(v[:3])-center)
  out=DEST/'rust/addons'/f'ore_{ore}_{stage}.json';out.write_text(json.dumps({'parts':parts,'source':path,'bounds':[list(lo-center),list(hi-center)]},separators=(',',':')));record(out,path)
  print('ORE_MODEL_OK',ore,stage,hi-lo,flush=True)
for key,path in [('wooden_arrow',P+'bow/arrow new/model/w_wooden_arrow.fbx'),('bone_arrow',P+'bow/arrow new/model/w_bonearrow.fbx'),('fire_arrow',P+'bow/arrow new/model/w_firearrow.fbx'),('hv_arrow',P+'bow/arrow new/model/w_wooden_arrow.fbx'),('nails',P+'nailgun/model/nail_projectile.fbx')]:
 nodes,rs,ids,ws=tree(path);parts=[]
 for node,r,mp,sk in rs:
  h=MeshHandler(mp.read());h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)];m=ptr.read()
   if m.m_Name=='Default-Material':mid=material(P+'nailgun/materials/ammong.mat' if key=='nails' else P+'bow/arrow new/material/woodenarrownew.mat')
   else:mid=str(ptr.path_id);materials[mid]=m
   vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm);vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mp.read().m_Name,'material':mid,'vertices':vs})
 assert parts,key
 coords=np.array([v[:3] for p in parts for v in p['vertices']]);lo=coords.min(axis=0);hi=coords.max(axis=0);center=(lo+hi)/2;axis=int(np.argmax(hi-lo));order=[i for i in range(3) if i!=axis]+[axis];scale=(.18 if key=='nails' else 1)/(hi[axis]-lo[axis])
 for p in parts:
  for v in p['vertices']:v[:3]=list(((np.array(v[:3])-center)*scale)[order]);v[5:8]=list(np.array(v[5:8])[order])
 out=DEST/'rust/addons'/f'projectile_{key}.json';out.write_text(json.dumps({'parts':parts,'source':path},separators=(',',':')));record(out,path)
exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text());file=next(f for f in env.files.values() if hasattr(f,'externals'))
for key,m in materials.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 exports[key]={'name':m.m_Name,'textures':refs}
(ROOT/'asset-import/expansion-animation-events.json').write_text(json.dumps(events,indent=2))
del env,roots,allobjects,materials;gc.collect()
refs={(r['external'],r['id']) for m in exports.values() for r in m['textures'] if r['property'] in ('_MainTex','_BaseColorMap') and not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  ids={oid for ext,oid in refs if ext==cab}
  if not ids:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for oid in ids:
   tex=objects[oid].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f'{oid}.png';im=tex.image.convert('RGBA');im.putalpha(255);im.save(out);record(out,tex.m_Name,oid)
  del e,objects
 b.close()
for m in exports.values():
 for r in m['textures']:
  if r['property'] in ('_MainTex','_BaseColorMap'):r['texture']=f"rustcraft:textures/rust/{r['id']}.png"
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2));(DEST/'rust/weapon-materials.json').write_text(json.dumps(exports,separators=(',',':')))
from PIL import Image
icons={'bow':'bow.hunting','crossbow':'crossbow','revolver':'pistol.revolver','thompson':'smg.thompson','nailgun':'pistol.nailgun',
 'stone_hatchet':'stonehatchet','stone_pickaxe':'stone.pickaxe','metal_hatchet':'hatchet','metal_pickaxe':'pickaxe','salvaged_axe':'axe.salvaged','salvaged_icepick':'icepick.salvaged','rock':'rock','rust_torch':'torch',
 'wooden_arrow':'arrow.wooden','bone_arrow':'arrow.bone','fire_arrow':'arrow.fire','hv_arrow':'arrow.hv','pistol_ammo':'ammo.pistol','pistol_hv_ammo':'ammo.pistol.hv','pistol_fire_ammo':'ammo.pistol.fire','nails':'ammo.nailgun.nails',
 'metal_ore':'metal.ore','sulfur_ore':'sulfur.ore','hqm_ore':'hq.metal.ore','scrap':'scrap','smg_body':'smgbody','metal_blade':'metalblade','sewing_kit':'sewingkit','bone_fragments':'bone.fragments'}
for key,shortname in icons.items():
 source=SHARED.parent/'items'/f'{shortname}.png';out=DEST/'textures/item'/f'{key}.png';Image.open(source).save(out);record(out,str(source))
 (DEST/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{key}'}} if key in configs else {'parent':'minecraft:item/generated','textures':{'layer0':f'rustcraft:item/{key}'}}))
(ROOT/'asset-import/expansion-provenance.json').write_text(json.dumps(provenance,indent=2));print('EXPANSION_ASSETS_OK',len(provenance),flush=True)
