"""Unity opaque albedo alpha stores shader data; Minecraft blending needs opaque alpha.

Raw PNG exports remain unchanged. Derived render copies have explicit provenance.
"""
import hashlib
import json
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
assets=ROOT/'src/main/resources/assets/rustcraft'
file=assets/'rust/materials.json'
materials=json.loads(file.read_text())
# Restore the already exported source twig material if a foundations-only import omitted it.
key='9218543290688298094'
if key not in materials:
    materials[key]={'name':'atlas_twig','textures':[{'property':prop,'external':'CAB-2ad51f17dcae275ff50f4fededcbbf0b','id':oid,'scale':[1,1],'offset':[0,0],'texture':f'rustcraft:textures/rust/{oid}.png'} for prop,oid in [('_BumpMap',5642159682829969994),('_MainTex',3279710340177990544),('_MetallicGlossMap',4089080968179199222),('_OcclusionMap',-7631085537038879692)]]}
provenance=json.loads((ROOT/'asset-import/provenance.json').read_text())
recorded={x['output'] for x in provenance}
for mat in materials.values():
    for ref in mat['textures']:
        if not ref.get('texture'):continue
        raw=assets/f"textures/rust/{ref['id']}.png"
        if str(raw.relative_to(ROOT)) not in recorded:
            provenance.append({'output':str(raw.relative_to(ROOT)),'id':ref['id'],'sourceBundle':'C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/textures.4.bundle','source':mat['name']+' '+ref['property'],'sha256':hashlib.sha256(raw.read_bytes()).hexdigest()})
            recorded.add(str(raw.relative_to(ROOT)))
        if ref['property']!='_MainTex':continue
        out=raw.with_stem(raw.stem+'_opaque')
        image=Image.open(raw).convert('RGBA');image.putalpha(255);image.save(out)
        ref['texture']=f'rustcraft:textures/rust/{out.name}'
        output=str(out.relative_to(ROOT))
        if output not in recorded:
            provenance.append({'output':output,'derivedFrom':str(raw.relative_to(ROOT)),'transform':'Opaque Unity shader albedo: alpha=255 for Minecraft material; RGB unchanged','sha256':hashlib.sha256(out.read_bytes()).hexdigest()});recorded.add(output)
file.write_text(json.dumps(materials,separators=(',',':')))
(ROOT/'asset-import/materials.json').write_text(json.dumps(materials,indent=2))
(ROOT/'asset-import/provenance.json').write_text(json.dumps(provenance,indent=2))
print('Prepared',len(materials),'materials without altering the source texture exports.')
