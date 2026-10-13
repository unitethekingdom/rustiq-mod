from pathlib import Path
import json,io,hashlib,soundfile as sf,UnityPy
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/assets/rustcraft';S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
rows=json.loads((R/'asset-import/audio-inventory.json').read_text(encoding='utf8'));sounds=json.loads((D/'sounds.json').read_text(encoding='utf8'));b=Bundle(S/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects};proof=[]
for prefix,native in [('furnace','furnace'),('furnace_large','large-furnace')]:
 for event,needle in [('ignite',native+'-ignite'),('extinguish',native+'-extinguish'),('open',native+'-open-00'),('close',native+'-close-00'),('deploy','furnace-deploy' if prefix=='furnace' else 'furnace-large-deploy')]:
  matches=[r for r in rows if r['name'].startswith(needle) and '/furnace' in r['path']];assert matches,(prefix,event);entries=[]
  for row in matches:
   clip=objects[row['id']].read();res=clip.m_Resource;clip.m_AudioData=b.read(res.m_Source.rsplit('/',1)[-1],res.m_Offset,res.m_Size);data=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(data),always_2d=True);name=prefix+'_'+row['name'];out=D/'sounds/deployables'/(name+'.ogg');out.parent.mkdir(exist_ok=True);sf.write(out,samples.mean(1),rate,format='OGG',subtype='VORBIS');entries.append('rustcraft:deployables/'+name);proof.append({'output':str(out.relative_to(R)).replace('\\','/'),'source':row['path'],'sha256':hashlib.sha256(out.read_bytes()).hexdigest()});print(prefix,event,row['name'],flush=True)
  sounds[prefix+'.'+event]={'sounds':entries}
(D/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf8');(R/'asset-import/furnace-audio-0826-provenance.json').write_text(json.dumps(proof,indent=2),encoding='utf8')
