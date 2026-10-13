import json,io,hashlib
from pathlib import Path
import UnityPy,soundfile as sf
from unity_bundle import Bundle
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
ROOT=Path(__file__).resolve().parents[1];DEST=ROOT/'src/main/resources/assets/rustcraft';SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared');provenance=[]
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text());materials=json.loads((ROOT/'asset-import/weapon-materials.json').read_text());refs={(r['external'],r['id']) for m in materials.values() for r in m['textures'] if r['property'] in ('_MainTex','_BaseColorMap') and not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
icons={}
for key,needle in {'door_wood':'door.hinged.wood','door_metal':'door.hinged.metal','door_armored':'door.hinged.toptier','double_door_wood':'door.double.hinged.wood','double_door_metal':'door.double.hinged.metal','double_door_armored':'door.double.hinged.toptier','key_lock':'lock.key','code_lock':'lock.code','door_key':'door.key','wall_frame':'wall.frame'}.items():
 candidates=[r for r in inventory if r['name']==needle+'.icon']
 if key=='wall_frame':candidates=[r for r in inventory if 'assets/prefabs/building core/wall.frame/wall.frame.png' in r['paths']]
 if not candidates:candidates=[r for r in inventory if r['name']==key or key=='key_lock' and r['name']=='lock.key']
 if candidates:icons[key]=candidates[0]
 else: print('NO_ICON',key,flush=True)
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  ids={i for ext,i in refs if ext==cab};selected={k:r for k,r in icons.items() if r['bundle']==path.name and r['cab']==cab}
  ids.update(r['id'] for r in selected.values())
  if not ids:continue
  env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
  for oid in ids:
   tex=objects[oid].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   img=tex.image.convert('RGBA');out=DEST/'textures/rust'/f'{oid}.png';img.putalpha(255);img.save(out)
   for key,r in selected.items():
    if r['id']==oid:
     icon=tex.image.convert('RGBA');icon.save(DEST/'textures/item'/f'{key}.png')
     if key=='wall_frame':icon.resize((256,256)).save(DEST/'textures/ui/wall_frame.png')
   provenance.append({'output':str(out.relative_to(ROOT)),'bundle':path.name,'id':oid,'sha256':hashlib.sha256(out.read_bytes()).hexdigest()});print('TEXTURE',oid,flush=True)
 b.close()
for m in materials.values():
 for r in m['textures']:
  if r['property'] in ('_MainTex','_BaseColorMap'):
   raw=DEST/'textures/rust'/f"{r['id']}.png"
   from PIL import Image
   image=Image.open(raw).convert('RGBA');out=raw
   if image.getextrema()[3]!=(255,255):
    out=raw.with_stem(raw.stem+'_opaque');image.putalpha(255);image.save(out)
   r['texture']=f"rustcraft:textures/rust/{out.name}"
(DEST/'rust/weapon-materials.json').write_text(json.dumps(materials,separators=(',',':')))
for key in icons:
 (DEST/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'rustcraft:item/{key}'}}))
for key in ['building_plan','hammer','key_lock','code_lock']:
 (DEST/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{key}'}}))
audio=json.loads((ROOT/'asset-import/audio-inventory.json').read_text());b=Bundle(SHARED/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects};sounds=json.loads((DEST/'sounds.json').read_text());cache={}
def sound(event,names):
 entries=[]
 for name in names:
  row=next(r for r in audio if r['name']==name);oid=row['id'];file=DEST/'sounds/building'/f'{name}.ogg';file.parent.mkdir(exist_ok=True)
  if oid not in cache:
   clip=objects[oid].read();s=clip.m_Resource;clip.m_AudioData=b.read(s.m_Source.rsplit('/',1)[-1],s.m_Offset,s.m_Size)
   wave=next(iter(extract_audioclip_samples(clip).values()));data,rate=sf.read(io.BytesIO(wave),always_2d=True);sf.write(file,data.mean(axis=1),rate,format='OGG',subtype='VORBIS');cache[oid]=file;provenance.append({'output':str(file.relative_to(ROOT)),'source':row,'sha256':hashlib.sha256(file.read_bytes()).hexdigest()})
  entries.append({'name':f'rustcraft:building/{name}','attenuation_distance':20})
 sounds[event]={'sounds':entries};print('SOUND',event,flush=True)
sound('build.place',[f'hammer-saw-{i}' for i in range(1,4)])
sound('build.repair',[f'hammer-saw-{i}' for i in range(1,4)])
sound('build.rotate',['hammer-saw-1'])
for grade in ['twig','wood','stone','metal','armored']:
 sound('build.upgrade.'+grade,[f"construction-upgrade-{'wood' if grade=='twig' else grade}-{i:02}" for i in range(1,4)])
 sound('build.demolish.'+grade,[f"{'wood' if grade in ('twig','wood') else 'stone' if grade=='stone' else 'metal'}_gib-{i}" for i in range(1,5)])
for e,n in {'lock.deploy':['lock-code-deploy'],'lock.lock':['keylock-lock'],'lock.unlock':['keylock-unlock'],'lock.denied':['lock-code-shock'],'door.open.wood':['door-open-wood'],'door.close.wood':['door-close-wood'],'door.open.metal':['door-open-metal'],'door.close.metal':['door-close-metal-1','door-close-metal-2']}.items():sound(e,n)
(DEST/'sounds.json').write_text(json.dumps(sounds,indent=2));(ROOT/'asset-import/addon-media-provenance.json').write_text(json.dumps(provenance,indent=2));print('ADDON_MEDIA_OK',flush=True)
