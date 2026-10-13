"""Extract raid meshes, source rocket clips, cupboard, icons and audio locally."""
from pathlib import Path
import copy,io,json,hashlib
import numpy as np
import soundfile as sf
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])

export('rocket_launcher','assets/prefabs/weapons/rocketlauncher/model/v_rocketlauncher.fbx',
       'assets/prefabs/weapons/rocketlauncher/model/v_rocketlauncher@',
       {'idle':'idle','ads':'idle_ads','fire':'attack','fire_ads':'attack_ads','deploy':'deploy','reload':'reload','dry':'dryfire','inspect':'admire'})
native=json.loads((ROOT/'asset-import/native-arms-legacy.json').read_text())
m=rigdata['rocket_launcher'];names={n['name']:i for i,n in enumerate(m['nodes'])}
for part in copy.deepcopy(native['parts']):
 for bone in part['palette']:bone['bone']=names[bone['name']]
 m['parts'].append(part)
m['armsSource']=native['source'];out=OUT/'rocket_launcher.json';out.write_text(json.dumps(m,separators=(',',':')))
record(out,m['source'])

paths={
 'c4':'assets/prefabs/tools/c4/model/w_c4_charge.fbx',
 'satchel':'assets/prefabs/weapons/satchelcharge/model/w_satchel_charge.fbx',
 'cupboard':'assets/prefabs/deployable/tool cupboard/tool_cupboard.fbx'}
rockets=[p for p in roots if '/prefabs/ammo/rocket/' in p and p.endswith('.fbx') and '/skins/' not in p and not any(k in p for k in ['@','gib','_col'])]
print('ROCKET CANDIDATES',rockets,flush=True)
paths['rocket']=next((p for p in rockets if 'rocket_basic' in p or 'rocket_standard' in p),'assets/prefabs/ammo/rocket/model/w_incendiaryrocket.fbx')
for key,path in paths.items():
 nodes,renderers,ids,world=tree(path);parts=[]
 for node,r,mp,sk in renderers:
  mesh=mp.read();
  if key=="satchel" and "HIGH" in mesh.m_Name:continue
  h=MeshHandler(mesh);h.process();M=world[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=ptr.read();mid=str(ptr.path_id);materials[mid]=material;vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm)
     vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 assert parts,key
 vertices=np.array([v[:3] for p in parts for v in p['vertices']]);lo=vertices.min(axis=0);hi=vertices.max(axis=0)
 print('RAID MODEL',key,'bounds',lo,hi,flush=True)
 # Keep native proportions, cupboard base at y=0; all smaller deployables centred.
 scale=(1.9/(hi[1]-lo[1])) if key=='cupboard' else (.65 if key=='rocket' else .4)/max(hi-lo)
 center=(lo+hi)/2
 if key=='cupboard':center[1]=lo[1]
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
 exports[key]={'name':m.m_Name,'textures':refs}
 del refs
del env,roots,allobjects,materials
import gc;gc.collect()
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
refs={(r['external'],r['id']) for m in exports.values() for r in m['textures'] if r['property'] in ('_MainTex','_BaseColorMap') and not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
icons={'satchel':'explosive.satchel.icon','c4':'explosive.timed','cupboard':'cupboard.tool'}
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
for key,source in [('rocket_launcher','rocket.launcher'),('rocket','ammo.rocket.basic')]:
 icon=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/items')/(source+'.png')
 from PIL import Image
 out=DEST/'textures/item'/f'{key}.png';Image.open(icon).save(out);record(out,str(icon))
for key in ['rocket_launcher','rocket','satchel','c4','cupboard']:
 (DEST/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{key}'}}))

audio=json.loads((ROOT/'asset-import/audio-inventory.json').read_text());b=Bundle(SHARED/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects};sounds=json.loads((DEST/'sounds.json').read_text())
groups={'raid.rocket.explode':['rocket_explosion-001','rocket_explosion-002'],
 'raid.c4.explode':['c4-explosion-1','c4-explosion-2'],
 'raid.satchel.explode':['satchel-charge-explosion-001','satchel-charge-explosion-002'],
 'raid.c4.beep':['c4-beep-confirmed'],'raid.satchel.fuse':['satchel-charge-deploy'],
 'raid.c4.place':['c4-stick'],'raid.launch':['fire'],
 'raid.reload':['rocket-launcher-reload-insert-rocket-01']}
for event,names in groups.items():
 entries=[]
 for name in names:
  row=next((r for r in audio if r['name']==name and (name!='fire' or '/rocketlauncher/sound/' in r['path'])),None)
  if row is None:
   print('AUDIO MISSING',name,'candidates',[r['name'] for r in audio if '/rocketlauncher/sound/' in r['path'] and any(k in r['name'] for k in ['fire','shoot','launch'])],flush=True);continue
  clip=objects[row['id']].read();s=clip.m_Resource;clip.m_AudioData=b.read(s.m_Source.rsplit('/',1)[-1],s.m_Offset,s.m_Size)
  wave=next(iter(extract_audioclip_samples(clip).values()));data,rate=sf.read(io.BytesIO(wave),always_2d=True)
  out=DEST/'sounds/raid'/f'{name}.ogg';out.parent.mkdir(exist_ok=True);sf.write(out,data.mean(axis=1),rate,format='OGG',subtype='VORBIS');record(out,row['path'],row['id'])
  entries.append({'name':f'rustcraft:raid/{name}','attenuation_distance':96 if 'explode' in event else 24})
 sounds[event]={'sounds':entries};print('RAID SOUND',event,len(entries),flush=True)
(DEST/'sounds.json').write_text(json.dumps(sounds,indent=2));(ROOT/'asset-import/raid-provenance.json').write_text(json.dumps(provenance,indent=2))
print('RAID_ASSETS_OK',flush=True)
