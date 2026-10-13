"""Export clip lengths only, avoiding parsing full native meshes on the server/equip path."""
from pathlib import Path
import hashlib,json

root=Path(__file__).resolve().parents[1]
base=root/'src/main/resources/assets/rustcraft/rust'
sources=sorted((base/'weapons').glob('*.json'))
durations={p.stem:{k:v['duration'] for k,v in json.loads(p.read_text())['animations'].items()} for p in sources}
output=base/'animation-durations.json'
output.write_text(json.dumps(durations,indent=2)+'\n',encoding='utf-8')
manifest={'output':output.relative_to(root).as_posix(),'sha256':hashlib.sha256(output.read_bytes()).hexdigest(),'sources':[{'path':p.relative_to(root).as_posix(),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in sources],'rates':{'tools':.90,'weapons':1.08,'medicine':1}}
(root/'asset-import/animation-durations-0818.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
