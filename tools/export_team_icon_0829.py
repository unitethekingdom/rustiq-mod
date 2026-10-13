import gc,hashlib,json,sys
from pathlib import Path
from PIL import Image
import UnityPy
sys.path.insert(0,str(Path(__file__).resolve().parent))
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1]
rows=json.loads((root/'asset-import/shared-texture-inventory.json').read_text(encoding='utf-8'))
row=next(r for r in rows if r['name']=='friends_servers' and any(p.startswith('assets/icons/') for p in r['paths']))
bundle=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')/row['bundle'])
env=UnityPy.load(bundle.stream(row['cab']));obj=next(o for o in env.objects if o.path_id==row['id']);tex=obj.read();stream=tex.m_StreamData
if stream and stream.size:tex.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
alpha=tex.image.convert('RGBA').getchannel('A');image=Image.new('RGBA',alpha.size,'white');image.putalpha(alpha);image=image.crop(alpha.getbbox());image.thumbnail((108,108),Image.Resampling.LANCZOS);canvas=Image.new('RGBA',(128,128));canvas.paste(image,((128-image.width)//2,(128-image.height)//2));out=root/'src/main/resources/assets/rustcraft/textures/ui/icons/nav_team.png';canvas.save(out);Path(str(out)+'.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}',encoding='utf-8')
(root/'asset-import/teams-0829/icon-provenance.json').write_text(json.dumps({'source':row['paths'][0],'texture_id':row['id'],'bundle':row['bundle'],'output':out.relative_to(root).as_posix(),'sha256':hashlib.sha256(out.read_bytes()).hexdigest()},indent=2)+'\n',encoding='utf-8')
bundle.close();print('Exported native Rust friends icon')
