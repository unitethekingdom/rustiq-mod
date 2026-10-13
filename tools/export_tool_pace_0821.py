"""Use local Rust melee prefab cadence while playing complete native clips uniformly."""
from pathlib import Path
import hashlib,json

root=Path(__file__).resolve().parents[1]
source=root/'asset-import/native-tool-pace-0821.json'
rows=json.loads(source.read_text(encoding='utf-8'))
paths={
    'stone_hatchet':'stone hatchet/stonehatchet',
    'stone_pickaxe':'stone pickaxe/stone_pickaxe',
    'metal_hatchet':'hatchet/hatchet',
    'metal_pickaxe':'pickaxe/pickaxe',
    'salvaged_icepick':'salvaged_icepick/icepick_salvaged',
    'salvaged_axe':'salvaged_axe/axe_salvaged',
}
profiles={}
for key,path in paths.items():
    row=next(r for r in rows if r['object']==f'assets/prefabs/weapons/{path}.entity.prefab' and 'repeatDelay' in r['fields'])
    fields=row['fields']
    profiles[key]={'repeatDelay':round(fields['repeatDelay'],4),'attackSeconds':round(fields['repeatDelay'],4)}
    if key=='metal_pickaxe':profiles[key]['deploySeconds']=fields['deployDelay']
output=root/'src/main/resources/assets/rustcraft/rust/tool-pacing.json'
output.write_text(json.dumps(profiles,indent=2)+'\n',encoding='utf-8')
manifest={'source':source.relative_to(root).as_posix(),'sourceSha256':hashlib.sha256(source.read_bytes()).hexdigest(),
          'output':output.relative_to(root).as_posix(),'sha256':hashlib.sha256(output.read_bytes()).hexdigest(),
          'profiles':profiles,'policy':'Uniform complete clip playback; native repeatDelay cadence; metal pick native deployDelay',
          'prefabs':{key:next(r for r in rows if r['object']==f'assets/prefabs/weapons/{path}.entity.prefab' and 'repeatDelay' in r['fields']) for key,path in paths.items()}}
(root/'asset-import/tool-pacing-0821.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print(json.dumps(profiles))
