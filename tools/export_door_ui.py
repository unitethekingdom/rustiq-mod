"""Export exact building-frame and interaction glyphs from the local Rust bundles."""
import json,hashlib
from pathlib import Path
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
DEST=ROOT/'src/main/resources/assets/rustcraft/textures/ui'
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
paths={'wall_frame':'assets/prefabs/building core/wall.frame/wall.frame.png'}
paths.update({name:'assets/icons/'+name+'.png' for name in ('key','lock','unlock','open','close','pickup')})
selected={key:next(r for r in inventory if path in r['paths']) for key,path in paths.items()}
records=[]
for bundle in sorted({r['bundle'] for r in selected.values()}):
 b=Bundle(SHARED/bundle)
 for cab in {r['cab'] for r in selected.values() if r['bundle']==bundle}:
  env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
  for key,row in selected.items():
   if row['bundle']!=bundle or row['cab']!=cab:continue
   tex=objects[row['id']].read();stream=tex.m_StreamData
   if stream and stream.size:tex.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
   output=DEST/(key+'.png');tex.image.convert('RGBA').resize((256,256)).save(output)
   records.append({'output':str(output.relative_to(ROOT)),'source':row,'sha256':hashlib.sha256(output.read_bytes()).hexdigest()})
   if key=='wall_frame':tex.image.save(DEST.parent/'item/wall_frame.png')
   print('RUST_UI',key,row['id'],flush=True)
 b.close()
(ROOT/'asset-import/door-ui-provenance.json').write_text(json.dumps(records,indent=2))
