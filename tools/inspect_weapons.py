import json
from pathlib import Path
import UnityPy
ROOT=Path(__file__).resolve().parents[1]
source=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
print('Loading local Rust content...',flush=True)
env=UnityPy.load(str(source))
paths=[{'path':p,'type':o.type.name,'id':o.path_id} for p,o in env.container.items() if any(s in p.lower() for s in ['/ak47/','/ak47.','/semiauto','/semi auto','/semi-auto','/rifle.ak/','/rifle.semiauto/','/radialmenu','/pie_menu'])]
(ROOT/'asset-import/weapon-paths.json').write_text(json.dumps(paths,indent=2))
print('Paths:',len(paths),flush=True)
for x in paths:
    if x['type'] in ('GameObject','AnimationClip','AudioClip','AnimatorController','Avatar'):print(x,flush=True)
