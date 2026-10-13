from pathlib import Path
import json,io,hashlib
import UnityPy,soundfile as sf
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1];dest=root/'src/main/resources/assets/rustcraft';shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
rows=json.loads((root/'asset-import/audio-inventory.json').read_text(encoding='utf-8'));b=Bundle(shared/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects};provenance=[]
sounds=json.loads((dest/'sounds.json').read_text(encoding='utf-8'))
for event,names in {'explode':['beancan-grenade-explosion-001','beancan-grenade-explosion-002'],'bounce':['beancan-grenade-bounce-1','beancan-grenade-bounce-2','beancan-grenade-bounce-3'],'deploy':['beancan-grenade-deploy'],'light':['beancan-grenade-light-fuse']}.items():
 refs=[]
 for name in names:
  row=next(r for r in rows if r['name']==name);clip=objects[row['id']].read();s=clip.m_Resource;clip.m_AudioData=b.read(s.m_Source.rsplit('/',1)[-1],s.m_Offset,s.m_Size)
  wave=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(wave),always_2d=True);out=dest/'sounds/raid'/f'{name}.ogg';sf.write(out,samples.mean(axis=1),rate,format='OGG',subtype='VORBIS')
  provenance.append({'output':str(out.relative_to(root)),'source':row['path'],'id':row['id'],'sha256':hashlib.sha256(out.read_bytes()).hexdigest()});refs.append({'name':'rustcraft:raid/'+name,'attenuation_distance':64 if event=='explode' else 16})
 sounds['raid.beancan.'+event]={'sounds':refs}
sounds['raid.beancan.fuse']=sounds['raid.satchel.fuse'];(dest/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf-8');(root/'asset-import/beancan-audio-0812-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf-8')
print('BEANCAN_AUDIO_OK',flush=True)
e=UnityPy.load(str(shared/'content.bundle_unpacked'));out=[]
for path,o in e.container.items():
 if '/protection/' in path and o.type.name=='MonoBehaviour' and any(s in path for s in ['blockwood','blockstone','blockmetal','blockarmored','metaldoor','wooddoor','armoreddoor','deployablewood']):
  data=o.read_typetree();out.append({'path':path,'fields':data});print('PROTECTION',path,json.dumps(data),flush=True)
(root/'asset-import/native-protection-0812.json').write_text(json.dumps(out,indent=2),encoding='utf-8')
