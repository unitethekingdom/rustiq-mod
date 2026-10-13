import json
from pathlib import Path
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/audio.bundle'))
print('NODES',b.nodes,flush=True);entries=[]
for name in b.nodes:
    if name.endswith(('.resource','.resS')):continue
    env=UnityPy.load(b.stream(name));mapping={o.path_id:p for p,o in env.container.items()}
    for o in env.objects:
        if o.type.name!='AudioClip':continue
        a=o.read();e={'cab':name,'path':mapping.get(o.path_id,''),'name':a.m_Name,'id':o.path_id,'duration':a.m_Length,'source':a.m_Resource.m_Source if a.m_Resource else None}
        entries.append(e)
        if any(s in (e['path']+' '+e['name']).lower() for s in ['ak47','sar-','sar_','semi-auto-rifle','semiauto-rifle','semi_auto_rifle']):print(e,flush=True)
(ROOT/'asset-import/audio-inventory.json').write_text(json.dumps(entries,indent=2));print('AUDIO_COUNT',len(entries),flush=True)
