"""Record hashes of the final native exports after material repair and rocket baking."""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/rustcraft'
MANIFEST = ROOT / 'asset-import/raid-provenance.json'
rows = {entry['output'].replace('\\', '/'): entry for entry in json.loads(MANIFEST.read_text())}
for key in ('rocket_launcher', 'c4', 'satchel', 'cupboard', 'rocket'):
    folder = 'weapons' if key == 'rocket_launcher' else 'addons'
    path = ASSETS / 'rust' / folder / (key + '.json')
    model = json.loads(path.read_text())
    output = str(path.relative_to(ROOT)).replace('\\', '/')
    rows[output] = {'output': output, 'source': model['source']}
    if key == 'rocket':
        rows[output]['sourceMesh'] = model['sourceMesh']
        rows[output]['conversion'] = 'Native reload rocket baked at bind pose; UV retained; world length .65 block'
    elif key == 'rocket_launcher':
        rows[output]['armsSource'] = model['armsSource']
        rows[output]['conversion'] = 'Native skinned FBX and eight original clips; separate native arm mesh; authored material'
    elif key == 'satchel':
        rows[output]['conversion'] = 'Native LOD0 only, without simultaneously drawing the high LOD'
    else:
        rows[output]['conversion'] = 'Native world mesh with authored material and normalized world scale'
materials = json.loads((ASSETS / 'rust/weapon-materials.json').read_text())
for mid, source in {
    '2044818567114539023': 'assets/prefabs/weapons/rocketlauncher/model/materials/rocketlauncher.mat',
    '-1600055360133464906': 'assets/prefabs/tools/c4/model/c4charge.mat',
    '-166752937484070430': 'assets/prefabs/weapons/satchelcharge/model/materials/satchel charge.mat'
}.items():
    for texture in materials[mid]['textures']:
        if texture['property'] not in ('_MainTex', '_BaseColorMap'):
            continue
        path = ASSETS / texture['texture'].split(':', 1)[1]
        output = str(path.relative_to(ROOT)).replace('\\', '/')
        rows[output] = {'output': output, 'source': {'material': source, 'materialId': int(mid),
                        'textureId': texture['id'], 'bundleCab': texture['external']},
                        'conversion': 'Native albedo decoded to PNG with opaque alpha'}
for output, entry in rows.items():
    entry['output'] = output
    entry['sha256'] = hashlib.sha256((ROOT / output).read_bytes()).hexdigest()
MANIFEST.write_text(json.dumps(list(rows.values()), indent=2))
print('RAID_PROVENANCE_OK:', len(rows), 'unique final files')
