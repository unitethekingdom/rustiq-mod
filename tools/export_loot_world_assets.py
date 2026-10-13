"""Export original local Rust wooden cover barricade and deployed sleeping bag meshes, icons and audio."""
from pathlib import Path
import io,json,hashlib
import numpy as np
import soundfile as sf
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
paths={'loot_barrel_blue': 'assets/prefabs/deployable/loot barrels/models/lootbarrel.fbx', 'loot_barrel_yellow': 'assets/prefabs/deployable/loot barrels/models/lootbarrel.fbx', 'loot_barrel_fuel': 'assets/prefabs/deployable/loot barrels/models/lootbarrel.fbx', 'loot_tools': 'assets/prefabs/deployable/advanced lootbox/advancedlootbox.fbx', 'loot_wood': 'assets/prefabs/deployable/wooden loot crates/wooden_crate_1.fbx', 'loot_military': 'assets/prefabs/deployable/wooden loot crates/wooden_crate_2.fbx', 'loot_elite': 'assets/prefabs/deployable/loot crate b/elitecrate.fbx', 'held_ak': 'assets/prefabs/weapons/ak47u/model/w_ak47_rigged.fbx', 'held_sar': 'assets/prefabs/weapons/semi auto rifle/model/w_sar.fbx', 'held_bow': 'assets/prefabs/weapons/bow/model/w_bow.fbx', 'held_crossbow': 'assets/prefabs/weapons/crossbow/model/w_crossbow.fbx', 'held_thompson': 'assets/prefabs/weapons/thompson/model/w_thompson.fbx', 'held_revolver': 'assets/prefabs/weapons/revolver/model/w_revolver.fbx', 'held_nailgun': 'assets/prefabs/weapons/nailgun/model/w_nailgun.fbx', 'held_rocket_launcher': 'assets/prefabs/weapons/rocketlauncher/model/w_rocketlauncher.fbx', 'held_rock': 'assets/prefabs/weapons/rock/model/w_rock.fbx', 'held_hammer': 'assets/prefabs/weapons/hammer/model/w_hammer.fbx', 'held_metal_hatchet': 'assets/prefabs/weapons/hatchet/model/w_hatchet.fbx', 'held_metal_pickaxe': 'assets/prefabs/weapons/pickaxe/model/w_pickaxe.fbx', 'held_stone_hatchet': 'assets/prefabs/weapons/stone hatchet/model/w_hatchet_stone.fbx', 'held_stone_pickaxe': 'assets/prefabs/weapons/stone pickaxe/model/w_stone_pickaxe.fbx', 'held_salvaged_axe': 'assets/prefabs/weapons/salvaged_axe/model/w_salvaged_axe.fbx', 'held_salvaged_icepick': 'assets/prefabs/weapons/salvaged_icepick/model/w_salvaged_icepick.fbx', 'held_rust_torch': 'assets/prefabs/weapons/torch/model/w_torch.fbx'}
overrides={"loot_barrel_blue":6386156206146895194,"loot_barrel_yellow":3634251221023827879,"loot_barrel_fuel":5061812868395916807,"loot_tools":5365718365087523406,"loot_military":-2138994063363836207}
bounds={}
for key,path in paths.items():
 nodes,renderers,ids,world=tree(path);parts=[]
 for node,r,mp,sk in renderers:
  mesh=mp.read();
  if key=="loot_bag" and "_Closed_" not in mesh.m_Name:continue
  if "HIGH" in mesh.m_Name:continue
  h=MeshHandler(mesh);h.process();M=world[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=allobjects[overrides[key]].read() if key in overrides else ptr.read();mid=str(material.object_reader.path_id);materials[mid]=material;vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm)
     vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 assert parts,key
 vertices=np.array([v[:3] for p in parts for v in p['vertices']]);lo=vertices.min(axis=0);hi=vertices.max(axis=0)
 print('WORLD MODEL',key,'bounds',lo,hi,'parts',[p['name'] for p in parts],flush=True)
 # Keep native proportions, cupboard base at y=0; all smaller deployables centred.
 scale=1.0
 center=(lo+hi)/2
 center[1]=lo[1]
 if key.startswith("held_"):center=np.zeros(3)
 bounds[key]={"min":lo.tolist(),"max":hi.tolist()}
 for p in parts:
  for v in p['vertices']:v[:3]=list((np.array(v[:3])-center)*scale)
 out=DEST/'rust/addons'/f'{key}.json';out.write_text(json.dumps({'parts':parts,'source':path},separators=(',',':')));record(out,path)

file=next(f for f in env.files.values() if hasattr(f,'externals'))
exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text())
for key,m in materials.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 colors={k:[v.r,v.g,v.b,v.a] for k,v in m.m_SavedProperties.m_Colors}
 exports[key]={'name':m.m_Name,'textures':refs,'tint':colors.get('_DetailColor' if m.m_Name.startswith('barrel_') else '_Color',[1,1,1,1]),'nativeColors':colors}
 del refs
del env,roots,allobjects,materials
import gc;gc.collect()
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
refs={(r['external'],r['id']) for m in exports.values() for r in m['textures'] if r['property'] in ('_MainTex','_BaseColorMap') and not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
icons={}
chosen={k:next(r for r in inventory if r['name']==name) for k,name in icons.items()}
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  selected={k:r for k,r in chosen.items() if r['bundle']==path.name and r['cab']==cab}
  ids={oid for ext,oid in refs if ext==cab};ids.update(r['id'] for r in selected.values())
  if not ids:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for oid in ids:
   tex=objects[oid].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f'{oid}.png';image=tex.image.convert('RGBA');image.putalpha(255);image.save(out);record(out,tex.m_Name,oid)
   for key,r in selected.items():
    if r['id']==oid:out=DEST/'textures/item'/f'{key}.png';tex.image.save(out);record(out,r['paths'][0],oid)
  del e,objects
 b.close()
for m in exports.values():
 for r in m['textures']:
  if r['property'] in ('_MainTex','_BaseColorMap'):
   if 'texture' not in r:r['texture']=f"rustcraft:textures/rust/{r['id']}.png"
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2))
(DEST/'rust/weapon-materials.json').write_text(json.dumps(exports,separators=(',',':')))
(ROOT/'asset-import/loot-world-bounds.json').write_text(json.dumps(bounds,indent=2))
(ROOT/'asset-import/loot-world-provenance.json').write_text(json.dumps(provenance,indent=2))
print('WORLD_LOOT_HELD_ASSETS_OK',flush=True)
