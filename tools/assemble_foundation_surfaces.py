"""Add original floor meshes to open-frame twig/wood foundation meshes."""
import copy
import hashlib
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
models=ROOT/'src/main/resources/assets/rustcraft/rust/models'
manifest=ROOT/'asset-import/provenance.json'
provenance=json.loads(manifest.read_text())
for grade in ('twig','wood'):
    for suffix in ('','_triangle'):
        file=models/f'{grade}_foundation{suffix}.json'
        foundation=json.loads(file.read_text());floor=json.loads((models/f'{grade}_floor{suffix}.json').read_text())
        # Idempotent: remove previously assembled surface parts.
        foundation['parts']=[part for part in foundation['parts'] if not part.get('assembledSurface')]
        top=max(v[1] for part in foundation['parts'] for v in part['vertices'])
        floor_top=max(v[1] for part in floor['parts'] for v in part['vertices'])
        for part in floor['parts']:
            part=copy.deepcopy(part);part['assembledSurface']=True
            for vertex in part['vertices']:vertex[1]=round(vertex[1]+top-floor_top,6)
            foundation['parts'].append(part)
        file.write_text(json.dumps(foundation,separators=(',',':')))
        for entry in provenance:
            if entry['output']==str(file.relative_to(ROOT)):
                entry['sha256']=hashlib.sha256(file.read_bytes()).hexdigest()
                entry['assembly']='Original foundation frame plus original grade floor mesh, aligned to frame top; approximate prefab reconstruction'
manifest.write_text(json.dumps(provenance,indent=2))
print('Assembled four foundation surfaces from original meshes.')
