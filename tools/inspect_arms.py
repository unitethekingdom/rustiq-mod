import json
from pathlib import Path
import UnityPy
ROOT=Path(__file__).resolve().parents[1]
print('Loading Rust content...',flush=True)
env=UnityPy.load('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
paths=[{'path':p,'type':o.type.name,'id':o.path_id} for p,o in env.container.items()]
(ROOT/'asset-import/all-content-paths.json').write_text(json.dumps(paths,indent=2))
for p,o in env.container.items():
    if o.type.name=='GameObject' and any(s in p.lower() for s in ['viewmodel','player_model','v_player','arms','/hands','playermodel']) and '/animations/' not in p and '/weapons/' not in p:print(p,o.path_id,flush=True)
