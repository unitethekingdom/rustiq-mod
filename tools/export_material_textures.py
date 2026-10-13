"""Resume material texture import without rereading the large model container."""
import hashlib
import json
from pathlib import Path
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
RESOURCE=ROOT/'src/main/resources/assets/rustcraft'
shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
materials=json.loads((ROOT/'asset-import/materials.json').read_text())
refs={(t['external'],t['id']) for m in materials.values() for t in m['textures']}
texture_map={}; provenance=json.loads((ROOT/'asset-import/model-provenance.json').read_text())
for path in sorted(shared.glob('textures.*.bundle')):
    b=Bundle(path)
    for name in b.nodes:
        if name not in {external for external,_ in refs}:continue
        env=UnityPy.load(b.stream(name)); objects={o.path_id:o for o in env.objects}
        for external,oid in refs:
            if external!=name or oid not in objects:continue
            tex=objects[oid].read(); stream=tex.m_StreamData
            if stream and stream.size:
                tex.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size); stream.size=0
            output=RESOURCE/'textures/rust'/f'{oid}.png'; output.parent.mkdir(parents=True,exist_ok=True); tex.image.save(output)
            texture_map[f'{external}:{oid}']=f'rustcraft:textures/rust/{oid}.png'
            provenance.append({'output':str(output.relative_to(ROOT)),'sourceBundle':str(path),'source':tex.m_Name,'id':oid,'sha256':hashlib.sha256(output.read_bytes()).hexdigest()})
            print(tex.m_Name,tex.m_Width,tex.m_Height,flush=True)
        del env,objects
    b.close()
for mat in materials.values():
    for ref in mat['textures']:ref['texture']=texture_map.get(f"{ref['external']}:{ref['id']}")
(RESOURCE/'rust/materials.json').write_text(json.dumps(materials,separators=(',',':')))
(ROOT/'asset-import/provenance.json').write_text(json.dumps(provenance,indent=2))
print('Exported',len(texture_map),'original textures',flush=True)
