from pathlib import Path
import json,UnityPy
from unity_bundle import Bundle
S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared');rows=json.loads(Path('asset-import/audio-inventory.json').read_text(encoding='utf8'));b=Bundle(S/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
for name in ['furnace-loop','large-furnace-loop']:
 row=next(r for r in rows if r['name']==name);clip=objects[row['id']].read();res=clip.m_Resource;data=b.read(res.m_Source.rsplit('/',1)[-1],res.m_Offset,res.m_Size);Path('asset-import/native-server-tools/'+name+'.fsb').write_bytes(data);print(name,len(data),data[:32],clip.m_Channels,clip.m_CompressionFormat,flush=True)
