"""Check exported topology, original texture references, and provenance before packaging."""
import hashlib
import json
import math
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
assets=ROOT/'src/main/resources/assets/rustcraft'
materials=json.loads((assets/'rust/materials.json').read_text())
count=0;triangles=0
for file in (assets/'rust/models').glob('*.json'):
    model=json.loads(file.read_text())
    assert model.get('coordinateSpace')=='rustcraft_socket_v2',file
    assert model['parts'],file
    vertices=[v for p in model['parts'] for v in p['vertices']]
    limits=[(min(v[i] for v in vertices),max(v[i] for v in vertices)) for i in range(3)]
    grade,kind=file.stem.split('_',1)
    assert limits[0][1]-limits[0][0]<3.8 and limits[2][1]-limits[2][0]<3.8,(file,limits)
    if kind.startswith('foundation'):
        assert limits[1][0]>=-1e-6 and abs(limits[1][1]-1)<1e-6,(file,limits)
        assert abs(sum(limits[0]))<.15,(file,limits)
        floor=[p for p in model['parts'] if 'floor' in p['name'].lower()]
        frame=[p for p in model['parts'] if p not in floor]
        if floor and frame:
            floor_bottom=min(v[1] for p in floor for v in p['vertices'])
            frame_top=max(v[1] for p in frame for v in p['vertices'])
            assert frame_top>=floor_bottom-1e-6,(file,'disconnected support')
    elif kind.startswith('floor'):
        assert abs(limits[1][1])<1e-6,(file,limits)
    else:
        assert abs(limits[1][0])<1e-6,(file,limits)
    for part in model['parts']:
        rows=part['vertices'];assert len(rows)%3==0,file
        assert all(len(row)==8 and all(math.isfinite(v) for v in row) for row in rows),file
        material=materials[part['material']]
        albedo=[ref for ref in material['textures'] if ref['property']=='_MainTex']
        assert albedo and albedo[0].get('texture'),(file,material['name'])
        assert (assets/albedo[0]['texture'].split(':',1)[1]).is_file(),file
        triangles+=len(rows)//3
    count+=1
for manifest in ['provenance.json','model-provenance.json','icon-provenance.json']:
    for entry in json.loads((ROOT/'asset-import'/manifest).read_text()):
        file=ROOT/entry['output'];assert file.is_file(),file
        assert hashlib.sha256(file.read_bytes()).hexdigest()==entry['sha256'],file
for item in ['building_plan','hammer','wood','stones','metal_fragments','high_quality_metal']:
    assert (assets/f'textures/item/{item}.png').is_file(),item
print(f'ASSETS_OK: {count} models, {triangles} sourced triangles, socket bounds, support contact, all albedo refs and recorded hashes valid.')
