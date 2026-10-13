import json
from collections import Counter
from pathlib import Path
import UnityPy

root = Path(__file__).resolve().parents[1]
source = Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
print('Loading content (large file)...', flush=True)
env = UnityPy.load(str(source))
paths = [{'path': p, 'type': o.type.name, 'id': o.path_id} for p, o in env.container.items()
         if ('assets/content/building/' in p or 'assets/prefabs/building core/' in p
             or '/hammer/' in p or '/building_planner/' in p or '/building plan/' in p)]
(root / 'asset-import/content-paths.json').write_text(json.dumps(paths, indent=2))
print(f'Saved {len(paths)} building paths', flush=True)
print(json.dumps([x for x in paths if 'foundation' in x['path'] and 'gibs' not in x['path']][:30], indent=2), flush=True)
print('External files:', [x.name for f in env.files.values() if hasattr(f, 'externals') for x in f.externals], flush=True)
for p, o in env.container.items():
    if p == 'assets/prefabs/building core/foundation/foundation.prefab':
        print('Foundation root',o.type.name, json.dumps(o.read_typetree(),default=str)[:4000], flush=True)
