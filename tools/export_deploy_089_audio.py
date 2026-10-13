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
  file='089_'+key.replace('.','_')+f'_{i+1}';mix(file,layers);names.append({'name':'rustcraft:expansion/'+file,'attenuation_distance':48 if key.endswith('.fire') else 16})
 sounds[key]={'sounds':names}
def single(key,name):event(key,[[(name,0,1)]])
event('ak.deploy',[[('ak74u-deploy',0,1),('ak74u-bolt-action',.65,1)]])
event('sar.deploy',[[('sar-deploy',0,1),('deploy_grab_forearm',.28,.7),('bolt_back',.66,.85),('bolt_forward',1.18,.85)]])
event('thompson.deploy',[[('thompson-deploy',0,1),('thompson-safety-off',.608482,1),('thompson-bolt-action',.83,.85)]])
(D/'sounds.json').write_text(json.dumps(sounds,indent=2))
(R/'asset-import/deploy-089-provenance.json').write_text(json.dumps(records,indent=2))
print('DEPLOY_MECHANICAL_AUDIO_OK',flush=True)
