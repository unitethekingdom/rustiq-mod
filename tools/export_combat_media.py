"""Native samples; reload layers use the times from exported Unity clip events."""
from pathlib import Path
import json,io,hashlib
import numpy as np
import soundfile as sf
import UnityPy
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/assets/rustcraft';S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
a=json.loads((R/'asset-import/audio-inventory.json').read_text());events=json.loads((R/'asset-import/expansion-animation-events.json').read_text());sounds=json.loads((D/'sounds.json').read_text());records=[];cache={}
b=Bundle(S/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
def sample(name):
 entries=[x for x in a if x['name'].lower()==name.lower()];assert entries,name;entry=entries[0];oid=entry['id']
 if oid not in cache:
  clip=objects[oid].read();resource=clip.m_Resource;clip.m_AudioData=b.read(resource.m_Source.rsplit('/',1)[-1],resource.m_Offset,resource.m_Size)
  data=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(data),always_2d=True);cache[oid]=(samples.mean(axis=1),rate,entry)
 return cache[oid]
def mix(key,layers):
 parts=[];sources=[];rate=44100
 for name,time,volume in layers:
  samples,sr,source=sample(name);sources.append({'clip':source,'time':time,'gain':volume})
  if sr!=rate:samples=np.interp(np.arange(round(len(samples)*rate/sr))*sr/rate,np.arange(len(samples)),samples)
  parts.append((round(time*rate),samples*volume))
 out=np.zeros(max(offset+len(samples) for offset,samples in parts))
 for offset,samples in parts:out[offset:offset+len(samples)]+=samples
 out/=max(1,float(abs(out).max())/.93)
 path=D/'sounds/expansion'/f'{key}.ogg';path.parent.mkdir(parents=True,exist_ok=True);sf.write(path,out,rate,format='OGG',subtype='VORBIS');records.append({'output':str(path.relative_to(R)),'source':sources,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()});print('NATIVE_AUDIO',key,round(len(out)/rate,3),flush=True)
def event(key,clips):
 names=[]
 for i,layers in enumerate(clips):
  file=key.replace('.','_')+f'_{i+1}';mix(file,layers);names.append({'name':'rustcraft:expansion/'+file,'attenuation_distance':48 if key.endswith('.fire') else 16})
 sounds[key]={'sounds':names}
def single(key,name):event(key,[[(name,0,1)]])

event('combat.body',[[(f'flesh_bullet_impact-{i}',0,1)] for i in range(1,5)])
single('combat.head','headshot-1')
(D/'sounds.json').write_text(json.dumps(sounds,indent=2));b.close()
inv=json.loads((R/'asset-import/shared-texture-inventory.json').read_text())
for source,target in [('Blood_Spray_SubUV_1x4','blood_spray'),('bloodsplat1','blood_screen'),('tracers-1','tracer')]:
 entry=next(x for x in inv if x['name']==source);tb=Bundle(S/entry['bundle']);te=UnityPy.load(tb.stream(entry['cab']));obj=next(o for o in te.objects if o.path_id==entry['id']);tex=obj.read();stream=tex.m_StreamData
 if stream and stream.size:tex.image_data=tb.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
 path=D/'textures/fx'/f'{target}.png';image=tex.image
 if target=='blood_spray':
  from PIL import Image
  packed=image.getchannel('R');image=Image.new('RGBA',image.size,(130,9,5));image.putalpha(packed)
 image.save(path);records.append({'output':str(path.relative_to(R)),'source':entry,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()});tb.close();print('NATIVE_TEXTURE',source,tex.image.size,flush=True)
(R/'asset-import/combat-media-provenance.json').write_text(json.dumps(records,indent=2))

