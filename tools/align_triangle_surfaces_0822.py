"""Restore the authored base-centred triangle origin without altering raised support posts."""
import hashlib,json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
MODELS=ROOT/'src/main/resources/assets/rustcraft/rust/models'
BACKUP=ROOT/'asset-import/originals-0.8.22'
REPORT=ROOT/'asset-import/triangle-alignment-0822.json'
rows=[]
for grade in ['twig','wood','stone','metal','armored']:
    rawpath=ROOT/f'asset-import/raw-models/{grade}_floor_triangle.json'
    raw=json.loads(rawpath.read_text(encoding='utf8'))
    # The native mesh includes beams outside the construction polygon. Its min Z is
    # decorative overhang, not the construction's base edge (which is at Z=0).
    native_min=min(v[2] for p in raw['parts'] for v in p['vertices'])
    for kind in ['floor','foundation']:
        path=MODELS/f'{grade}_{kind}_triangle.json'
        o=json.loads(path.read_text(encoding='utf8'))
        if o.get('triangleOrigin')=='native_base_0822':continue
        before=hashlib.sha256(path.read_bytes()).hexdigest()
        backup=BACKUP/path.name;backup.parent.mkdir(parents=True,exist_ok=True)
        if not backup.exists():backup.write_bytes(path.read_bytes())
        changed=0
        for p in o['parts']:
            if 'floor.triangle' in p['name']:
                for v in p['vertices']:v[2]=round(v[2]+native_min,6)
                changed+=len(p['vertices'])
        assert changed,'Missing native surface'
        o['triangleOrigin']='native_base_0822'
        path.write_text(json.dumps(o,separators=(',',':')),encoding='utf8')
        rows.append(dict(file=path.relative_to(ROOT).as_posix(),raw=rawpath.relative_to(ROOT).as_posix(),surfaceOffsetZ=native_min,vertices=changed,before=before,after=hashlib.sha256(path.read_bytes()).hexdigest()))
if rows:REPORT.write_text(json.dumps(dict(version='0.8.22',purpose='Native triangle cap origin; existing raised posts and side meshes preserved',models=rows),indent=2),encoding='utf8')
print(f'Aligned {len(rows)} triangle surfaces')
