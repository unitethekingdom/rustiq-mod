from pathlib import Path
import json,hashlib,math,UnityPy
from PIL import Image
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1];shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
b=Bundle(shared/'textures.0.bundle');env=UnityPy.load(b.stream('CAB-92bf9b10df3c708440c2a5e5ee940f12'));objects={o.path_id:o for o in env.objects}
sprite=objects[-2497998261351129312].read();print('SPRITE',sprite.m_Name,'TEXTURE',sprite.m_RD.texture.path_id,flush=True)
t=sprite.m_RD.texture.read();stream=t.m_StreamData
if stream and stream.size:t.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
print('RECT',sprite.m_Rect,'RDRECT',sprite.m_RD.textureRect,'OFFSET',sprite.m_RD.textureRectOffset,flush=True)
im=t.image.convert('RGBA');rect=sprite.m_RD.textureRect
im=im.crop((round(rect.x),round(im.height-rect.y-rect.height),round(rect.x+rect.width),round(im.height-rect.y)))
alpha=im.getchannel('A');im=Image.new('RGBA',im.size,'white');im.putalpha(alpha);out=root/'src/main/resources/assets/rustcraft/textures/ui/loot_progress.png';im.save(out)
record={'spriteId':-2497998261351129312,'textureId':t.object_reader.path_id,'source':'assets/icons/'+sprite.m_Name.lower()+'.png','nativeColor':[.606948,.8088235,.2497837,1],'conversion':'Native sprite alpha, white UI tint; radial geometry clips the filled circle','nativeFillMethod':4,'nativeFillOrigin':0,'nativeFillClockwise':True,'output':out.relative_to(root).as_posix(),'sha256':hashlib.sha256(out.read_bytes()).hexdigest()}
(root/'asset-import/hover-loot-provenance.json').write_text(json.dumps([record],indent=2));print('EXPORTED',im.size,flush=True)
