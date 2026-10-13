"""The stone axe-bone rig uses the native hatchet clips, not metal pickaxe sockets."""
import json,hashlib
from pathlib import Path
R=Path(__file__).resolve().parents[1];p=R/'src/main/resources/assets/rustcraft/rust/weapons/stone_pickaxe.json';d=json.loads(p.read_text());source=json.loads((p.parent/'stone_hatchet.json').read_text());index={n['path']:i for i,n in enumerate(d['nodes'])}
anims={}
for name,clip in source['animations'].items():
 tracks=[]
 for t in clip['tracks']:
  path=source['nodes'][t['bone']]['path']
  if path not in index:continue
  tracks.append(dict(t,bone=index[path]))
 anims[name]=dict(clip,tracks=tracks)
d['animations']=anims;d['animationRigSource']=source['animationSource'] if 'animationSource' in source else 'assets/prefabs/weapons/stone hatchet/model/v_hatchet@*.fbx';p.write_text(json.dumps(d,separators=(',',':')))
events=json.loads((R/'asset-import/expansion-animation-events.json').read_text());events['stone_pickaxe']=events['stone_hatchet'];(R/'asset-import/expansion-animation-events.json').write_text(json.dumps(events))
manifest=R/'asset-import/expansion-provenance.json';records=json.loads(manifest.read_text());entry=next(x for x in records if x['output']==str(p.relative_to(R)));entry['sha256']=hashlib.sha256(p.read_bytes()).hexdigest();entry['animationRigSource']=d['animationRigSource'];manifest.write_text(json.dumps(records,indent=2));print('STONE_PICKAXE_NATIVE_SOCKET_FIXED')
