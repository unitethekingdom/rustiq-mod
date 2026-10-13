"""Check raid topology, skin weights/binds, source clips, textures and audible sounds."""
import hashlib
import json
import math
from pathlib import Path
import numpy as np
import soundfile as sf
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/rustcraft'
materials = json.loads((ASSETS / 'rust/weapon-materials.json').read_text())
model = json.loads((ASSETS / 'rust/weapons/rocket_launcher.json').read_text())
nodes = model['nodes']
assert all(-1 <= node['parent'] < i for i, node in enumerate(nodes))
assert set(model['animations']) == {'idle', 'ads', 'fire', 'fire_ads', 'deploy', 'reload', 'dry', 'inspect'}
for clip in model['animations'].values():
    assert clip['duration'] > 0 and clip['frames'] >= 2
    for track in clip['tracks']:
        size = 4 if track['property'] == 'q' else 3
        assert 0 <= track['bone'] < len(nodes)
        assert len(track['values']) in (size, size * clip['frames'])
        assert all(math.isfinite(value) for value in track['values'])
for part in model['parts']:
    vertices = np.array(part['vertices'])
    weights = np.array(part['weights'])
    indices = np.array(part['boneIndices'])
    assert vertices.shape[1] == 8 and np.isfinite(vertices).all()
    assert len(vertices) == len(weights) == len(indices)
    assert np.max(abs(weights.sum(axis=1) - 1)) < .001
    assert indices.min() >= 0 and indices.max() < len(part['palette'])
    assert len(part['triangles']) % 3 == 0
    assert min(part['triangles']) >= 0 and max(part['triangles']) < len(vertices)
    for bone in part['palette']:
        assert 0 <= bone['bone'] < len(nodes) and len(bone['bind']) == 16
        assert np.isfinite(bone['bind']).all()
    albedo = next(t for t in materials[part['material']]['textures'] if t['property'] in ('_MainTex', '_BaseColorMap'))
    assert (ASSETS / albedo['texture'].split(':', 1)[1]).exists()
native = json.loads((ROOT / 'asset-import/native-arms-legacy.json').read_text())
arms = next(p for p in model['parts'] if p['name'].startswith('rust_arms'))
assert arms['vertices'] == native['parts'][0]['vertices']
assert arms['triangles'] == native['parts'][0]['triangles']
assert arms['material'] == '-1846590408404674797'
for bone, original in zip(arms['palette'], native['parts'][0]['palette'], strict=True):
    assert nodes[bone['bone']]['name'] == bone['name'] and bone['bind'] == original['bind']
for key in ('c4', 'satchel', 'cupboard', 'rocket'):
    item = json.loads((ASSETS / 'rust/addons' / (key + '.json')).read_text())
    assert item['parts']
    vertices = []
    for part in item['parts']:
        assert len(part['vertices']) % 3 == 0
        assert all(len(v) == 8 and all(math.isfinite(x) for x in v) for v in part['vertices'])
        vertices.extend(part['vertices'])
        albedo = next(t for t in materials[part['material']]['textures'] if t['property'] in ('_MainTex', '_BaseColorMap'))
        assert (ASSETS / albedo['texture'].split(':', 1)[1]).exists()
    xyz = np.array(vertices)[:, :3]
    size = xyz.max(axis=0) - xyz.min(axis=0)
    if key == 'cupboard':
        assert abs(size[1] - 1.9) < .0001 and abs(xyz[:, 1].min()) < .0001
    if key == 'rocket':
        assert item['sourceMesh'] == 'rocket_mesh' and abs(max(size) - .65) < .0001
    if key == 'satchel':
        assert all('HIGH' not in part['name'] for part in item['parts'])
sounds = json.loads((ASSETS / 'sounds.json').read_text())
for name in ('rocket.explode', 'c4.explode', 'satchel.explode', 'c4.beep', 'satchel.fuse', 'c4.place', 'launch', 'reload'):
    entries = sounds['raid.' + name]['sounds']
    assert entries
    for entry in entries:
        data, rate = sf.read(ASSETS / 'sounds' / (entry['name'].split(':', 1)[1] + '.ogg'))
        assert data.ndim == 1 and len(data) > rate*.05 and max(abs(data)) > .01
for filename in ('raid-provenance.json', 'raid-fx-provenance.json'):
    for entry in json.loads((ROOT / 'asset-import' / filename).read_text()):
        path = ROOT / entry['output']
        assert hashlib.sha256(path.read_bytes()).hexdigest() == entry['sha256'], path
        if filename == 'raid-fx-provenance.json':
            with Image.open(path) as image:
                assert list(image.size) == entry['size'] and image.mode == 'RGBA'
                extrema = image.getextrema()
                if path.stem.endswith('_em'):
                    # Rust emissive sheets use black RGB with additive blending, not cutout alpha.
                    assert min(e[0] for e in extrema[:3]) == 0 and max(e[1] for e in extrema[:3]) > 200
                else:
                    assert extrema[3][0] == 0 and extrema[3][1] > 200
print('RAID_ASSET_QA_OK: four native world meshes, native basic reload rocket, matching launcher arms/materials, eight source clips, eight audible audio events, alpha effect sheets and final export hashes')
