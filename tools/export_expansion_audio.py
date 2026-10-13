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
for weapon in ['revolver','thompson']:
 event(weapon+'.fire',[[ (f'{weapon}-gunshot-body-{i:02}',0,.85),(f'{weapon}-gunshot-mech-{i:02}',0,.5),(f'{weapon}-gunshot-tail-outdoor-{i:02}',0,.3)] for i in range(1,4)])
 names={'open_cylinder':'revolver-open-cylinder','eject_shells':'revolver-eject-shells','insert_shells':'revolver-insert-shells','shut_cylinder':'revolver-shut-cylinder','remove_clip':'thompson-remove-clip','insert_clip':'thompson-insert-clip','bolt_action':'thompson-bolt-action'}
 layers=[(names[e['data']],e['time'],.9) for e in events[weapon]['reload'] if e['data'] in names];event(weapon+'.reload',[layers])
 if weapon=='thompson':event(weapon+'.deploy',[[('thompson-deploy',0,1),('thompson-safety-off',.608482,1)]])
 else:single(weapon+'.deploy','revolver-deploy-3p')
 single(weapon+'.dry',weapon+'-dryfire')
for weapon in ['bow','crossbow']:
 event(weapon+'.fire',[[(f'{weapon}-attack-{i}',0,1)] for i in range(1,4)])
 single(weapon+'.deploy',weapon+'-deploy')
single('bow.draw','bow-draw');single('bow.cancel','bow-draw-cancel');single('bow.reload','bow-draw');single('bow.dry','bow-draw-cancel')
single('crossbow.reload','crossbow-reload');single('crossbow.dry','thompson-dryfire')
single('nailgun.fire','nailgun-attack');single('nailgun.deploy','nailgun-deploy');single('nailgun.dry','thompson-dryfire')
single('ak.dry','ak74u-dryfire');single('sar.dry','m92-dryfire')
event('nailgun.reload',[[('nailgun-'+e['data'].replace('_','-'),e['time'],1) for e in events['nailgun']['reload']]])
for key,prefix in {'stone_hatchet':'hatchet-stone','stone_pickaxe':'hatchet-stone','metal_hatchet':'hatchet','metal_pickaxe':'pickaxe','salvaged_icepick':'salvaged-icepick','salvaged_axe':'salvaged-axe','rock':'rock','rust_torch':'torch'}.items():
 attack=prefix+'-attack';hit=prefix+'-strike';deploy=prefix+'-deploy'
 if prefix=='hatchet-stone':attack='hatchet-attack';deploy='hatchet-deploy'
 if prefix=='salvaged-axe':attack+='-1';hit+='-1'
 if prefix=='rock':hit+='-1'
 single(key+'.attack',attack);single(key+'.hit',hit);single(key+'.deploy',deploy)
for key,name in {'ignite':'torch-ignite','extinguish':'torch-extinguish','lit_attack':'torch-attack-lit-1','burn':'torch-burn-loop'}.items():single('rust_torch.'+key,name)
for key,name in {'hit':'pickaxe-strike','bonus':'bonus_hit','fail':'bonus_fail','break':'ore-break-001'}.items():single('ore.'+key,name)
(D/'sounds.json').write_text(json.dumps(sounds,indent=2));(R/'asset-import/expansion-audio-provenance.json').write_text(json.dumps(records,indent=2));b.close()
# The actual ore hotspot texture, without a generated replacement.
from PIL import Image
inv=json.loads((R/'asset-import/shared-texture-inventory.json').read_text());entry=next(x for x in inv if x['name']=='flare_ore');tb=Bundle(S/entry['bundle']);te=UnityPy.load(tb.stream(entry['cab']));obj=next(o for o in te.objects if o.path_id==entry['id']);tex=obj.read();stream=tex.m_StreamData
if stream and stream.size:tex.image_data=tb.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
p=D/'textures/fx/ore_hotspot.png';tex.image.convert('RGBA').save(p);records.append({'output':str(p.relative_to(R)),'source':entry,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()})
entry=next(x for x in inv if x['name']=='flame_torch');te=UnityPy.load(tb.stream(entry['cab']));obj=next(o for o in te.objects if o.path_id==entry['id']);tex=obj.read();stream=tex.m_StreamData
if stream and stream.size:tex.image_data=tb.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
p=D/'textures/fx/flame_torch.png';img=tex.image.convert('RGBA');img.putalpha(255);img.save(p);print('TORCH_TEXTURE',tex.m_Width,tex.m_Height,flush=True);records.append({'output':str(p.relative_to(R)),'source':entry,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()});(R/'asset-import/expansion-audio-provenance.json').write_text(json.dumps(records,indent=2));tb.close();print('EXPANSION_AUDIO_OK',len(records),flush=True)
