from pathlib import Path
import json,hashlib
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
DEST=ROOT/'src/main/resources/assets/rustcraft/textures/fx';DEST.mkdir(exist_ok=True)
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
names=['muzzle_flash-front-3x3']
rows=[next(r for r in inventory if r['name']==name) for name in names]
b=Bundle(SHARED/rows[0]['bundle']);env=UnityPy.load(b.stream(rows[0]['cab']));objects={o.path_id:o for o in env.objects};provenance=[]
for row in rows:
 t=objects[row['id']].read();s=t.m_StreamData
 if s and s.size:t.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
 image=t.image;out=DEST/(row['name']+'.png');image.save(out)
 provenance.append({'output':str(out.relative_to(ROOT)),'source':row['paths'][0],'id':row['id'],'size':list(image.size),'sha256':hashlib.sha256(out.read_bytes()).hexdigest()})
 print(row['name'],image.size,image.getextrema(),flush=True)
(ROOT/'asset-import/muzzle-fx-provenance.json').write_text(json.dumps(provenance,indent=2))
