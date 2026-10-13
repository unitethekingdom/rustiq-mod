from pathlib import Path
import json,io,hashlib
import UnityPy,soundfile as sf
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1];dest=root/'src/main/resources/assets/rustcraft';shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
rows=json.loads((root/'asset-import/audio-inventory.json').read_text(encoding='utf-8'));b=Bundle(shared/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects};provenance=[]
sounds=json.loads((dest/'sounds.json').read_text(encoding='utf-8'))
for event,names in {'syringe.deploy':['syringe-deploy-3p'],'syringe.self':['syringe-inject-self-3p'],'syringe.other':['syringe-inject-friend-3p'],'bandage.deploy':['bandage-deploy-3p'],'bandage.self':['bandage-3p'],'bandage.other':['bandage-other-3p']}.items():
 refs=[]
 for name in names:
  row=next(r for r in rows if r['name']==name);clip=objects[row['id']].read();s=clip.m_Resource;clip.m_AudioData=b.read(s.m_Source.rsplit('/',1)[-1],s.m_Offset,s.m_Size)
  wave=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(wave),always_2d=True);out=dest/'sounds/medical'/f'{name}.ogg';out.parent.mkdir(exist_ok=True);sf.write(out,samples.mean(axis=1),rate,format='OGG',subtype='VORBIS')
  provenance.append({'output':str(out.relative_to(root)),'source':row['path'],'id':row['id'],'sha256':hashlib.sha256(out.read_bytes()).hexdigest()});refs.append({'name':'rustcraft:medical/'+name,'attenuation_distance':64 if event=='explode' else 16})
 sounds['medical.'+event]={'sounds':refs}
(dest/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf-8');(root/'asset-import/medical-audio-0813-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf-8')
print('MEDICAL_AUDIO_OK',flush=True)
