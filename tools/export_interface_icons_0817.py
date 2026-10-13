import json,hashlib,gc,sys
from pathlib import Path
from PIL import Image,ImageDraw
import UnityPy
sys.path.insert(0,str(Path(__file__).resolve().parent))
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1]
shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
out=root/'src/main/resources/assets/rustcraft/textures/ui/icons'
rows=json.loads((root/'asset-import/shared-texture-inventory.json').read_text())
names=['open_door','close_door','clear_list','authorize','deauthorize','lock','unlock','key','change_code','pickup','joystick','cursor-hand','palette','check','enter','exit','refresh','close','dir_left','dir_right','gear','inventory','construction','resource','tools','weapon','ammunition','explosion','medical','blueprint','stopwatch','voice','input','picture','chat','icon-map','sleepingbag','crate','info','web','discord','link','examine','home','community_servers']
chosen={name:next((r for r in rows if r['name']==name and any(p.startswith('assets/icons/') for p in r['paths'])),None) for name in names}
chosen={k:r for k,r in chosen.items() if r}
manifest=[]
for filename in sorted({r['bundle'] for r in chosen.values()}):
 print(filename,flush=True);bundle=Bundle(shared/filename)
 for cab in {r['cab'] for r in chosen.values() if r['bundle']==filename}:
  env=UnityPy.load(bundle.stream(cab));objects={o.path_id:o for o in env.objects}
  for name,r in chosen.items():
   if r['bundle']!=filename or r['cab']!=cab:continue
   tex=objects[r['id']].read();stream=tex.m_StreamData
   if stream and stream.size:tex.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
   alpha=tex.image.convert('RGBA').getchannel('A');im=Image.new('RGBA',alpha.size,'white');im.putalpha(alpha)
   box=alpha.getbbox()
   if box:im=im.crop(box)
   factor=108/max(im.size);im=im.resize((max(1,round(im.width*factor)),max(1,round(im.height*factor))),Image.Resampling.LANCZOS);canvas=Image.new('RGBA',(128,128));canvas.paste(im,((128-im.width)//2,(128-im.height)//2));dest=out/('nav_'+name+'.png');canvas.save(dest)
   manifest.append({'output':dest.relative_to(root).as_posix(),'source':r['paths'][0],'id':r['id'],'sha256':hashlib.sha256(dest.read_bytes()).hexdigest(),'conversion':'Native alpha glyph, white tint; bounded aspect ratio and common padding'})
  del env,objects;gc.collect()
 bundle.close()
# Code-native vector silhouette of Telegram's paper-plane mark, rendered with supersampling.
im=Image.new('RGBA',(512,512));d=ImageDraw.Draw(im)
d.polygon([(52,247),(464,88),(367,424),(261,333),(206,388),(215,284)],fill='white')
d.polygon([(215,284),(404,143),(245,311),(206,388)],fill=(0,0,0,0))
dest=out/'nav_telegram.png';im.resize((128,128),Image.Resampling.LANCZOS).save(dest)
manifest.append({'output':dest.relative_to(root).as_posix(),'source':'Code-native paper-plane vector in tools/export_interface_icons_0817.py','sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
# Smooth code-native mouse outline, scroll wheel and cable; never enlarge a tiny cursor raster.
im=Image.new('RGBA',(512,512));d=ImageDraw.Draw(im)
d.rounded_rectangle((144,108,368,456),radius=100,fill='white')
d.rounded_rectangle((164,128,348,436),radius=80,fill=(0,0,0,0))
d.line((256,48,256,115),fill='white',width=20)
d.rounded_rectangle((244,155,268,208),radius=12,fill='white')
d.line((156,234,356,234),fill='white',width=18)
dest=out/'nav_mouse.png';im.resize((128,128),Image.Resampling.LANCZOS).save(dest)
manifest.append({'output':dest.relative_to(root).as_posix(),'source':'Code-native mouse vector in tools/export_interface_icons_0817.py','sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
for r in manifest:(root/(r['output']+'.mcmeta')).write_text('{"texture":{"blur":true,"clamp":true}}')
(root/'asset-import/interface-icons-0817.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8')
# Review sheet of native shapes before using them.
sheet=Image.new('RGB',(640,((len(manifest)+7)//8)*92),'#303a32');d=ImageDraw.Draw(sheet)
for i,r in enumerate(manifest):
 x=i%8*80;y=i//8*92;image=Image.open(root/r['output']).resize((48,48));sheet.paste(image,(x+16,y+5),image);d.text((x+2,y+57),Path(r['output']).stem.removeprefix('nav_')[:13],fill='white')
sheet.save(root/'build/interface-icons-0817.jpg')
print('EXPORTED',len(manifest),flush=True)
