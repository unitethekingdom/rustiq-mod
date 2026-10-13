import hashlib
import json
from pathlib import Path
import UnityPy
from unity_bundle import Bundle

ROOT=Path(__file__).resolve().parents[1]
shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
dest=ROOT/'src/main/resources/assets/rustcraft'
items={'building_plan':['building.planner','buildingplan','building_planner','building_plan'],
       'hammer':['hammer'],'wood':['wood'],'stones':['stones','stone'],
       'metal_fragments':['metal.fragments','metal_fragments'],'high_quality_metal':['metal.refined','metal_refined','metal_hq']}
provenance=[]; inventory=[]; found=set()
for path in sorted(shared.glob('textures.*.bundle')):
    b=Bundle(path)
    print(path.name,list(b.nodes),flush=True)
    for name,(offset,size) in b.nodes.items():
        if name.endswith('.resS'):continue
        print('Metadata',name,size,flush=True)
        env=UnityPy.load(b.stream(name))
        mapping={}
        for p,obj in env.container.items():mapping.setdefault(obj.path_id,[]).append(p)
        for obj in env.objects:
            if obj.type.name!='Texture2D':continue
            data=obj.read(); paths=mapping.get(obj.path_id,[])
            entry={'bundle':path.name,'cab':name,'id':obj.path_id,'name':data.m_Name,'paths':paths}
            inventory.append(entry)
            lower=' '.join(paths).lower()
            for item,tokens in items.items():
                if item in found:continue
                if not (data.m_Name.lower().removesuffix('.icon') in tokens or any(('/'+t+'/icon' in lower or '/'+t+'.png' in lower) for t in tokens)):continue
                if 'skin' in lower:continue
                stream=data.m_StreamData
                if stream and stream.size:
                    data.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size); stream.size=0
                out=dest/'textures/item'/f'{item}.png'; out.parent.mkdir(parents=True,exist_ok=True); data.image.save(out)
                model=dest/'models/item'/f'{item}.json'; model.parent.mkdir(parents=True,exist_ok=True)
                model.write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'rustcraft:item/{item}'}}))
                provenance.append({'output':str(out.relative_to(ROOT)),'source':entry,'sha256':hashlib.sha256(out.read_bytes()).hexdigest()})
                found.add(item); print('ICON',item,entry,flush=True)
        del env
    b.close()
(ROOT/'asset-import/shared-texture-inventory.json').write_text(json.dumps(inventory,indent=2))
(ROOT/'asset-import/icon-provenance.json').write_text(json.dumps(provenance,indent=2))
print('Found icons:',found,flush=True)
