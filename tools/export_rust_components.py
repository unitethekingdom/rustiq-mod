"""Selected original resource/component inventory icons from the installed Rust bundles."""
import json,hashlib,gc
from pathlib import Path
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
OUT=ROOT/'src/main/resources/assets/rustcraft'
names={'gunpowder':'gunpowder','metal_pipe':'metalpipe','metal_spring':'spring.icon','rifle_body':'riflebody',
       'semi_body':'semibody','cloth':'cloth','rope':'rope','small_stash':'small_stash',
       'beancan_component':'grenade.beancan','explosives':'explosives','tech_trash':'techparts',
       'low_grade_fuel':'lowgradefuel','sulfur':'sulfur','charcoal':'charcoal'}
rows=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
chosen={key:next(r for r in rows if r['name'] in (name,name+'.icon') and any('prefabs' in p and p.endswith('.png') for p in r['paths'])) for key,name in names.items()}
provenance=[]
for filename in sorted({r['bundle'] for r in chosen.values()}):
    bundle=Bundle(SHARED/filename)
    for cab in {r['cab'] for r in chosen.values() if r['bundle']==filename}:
        env=UnityPy.load(bundle.stream(cab));objects={o.path_id:o for o in env.objects}
        for key,row in chosen.items():
            if row['cab']!=cab:continue
            texture=objects[row['id']].read();stream=texture.m_StreamData
            if stream and stream.size:
                texture.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
            path=OUT/'textures/item'/(key+'.png');texture.image.save(path)
            if key=='low_grade_fuel':
                from shutil import copyfile
                native_icon=SHARED.parent/'items/lowgradefuel.png';copyfile(native_icon,path)
            (OUT/'models/item'/(key+'.json')).write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'rustcraft:item/'+key}}))
            provenance.append({'output':str(path.relative_to(ROOT)),'source':str(native_icon) if key=='low_grade_fuel' else row,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
            print('NATIVE_COMPONENT',key,row['paths'][0],flush=True)
    bundle.close();del env,objects;gc.collect()
ru=['Порох','Металлическая труба','Металлическая пружина','Корпус винтовки','Корпус полуавтомата','Ткань','Верёвка','Маленький тайник','Бобовая граната','Взрывчатые вещества','Микросхемы','Топливо низкого качества','Сера','Древесный уголь']
en=['Gun Powder','Metal Pipe','Metal Spring','Rifle Body','Semi Automatic Body','Cloth','Rope','Small Stash','Beancan Grenade','Explosives','Tech Trash','Low Grade Fuel','Sulfur','Charcoal']
for lang,labels in [('ru_ru',ru),('en_us',en)]:
    path=OUT/'lang'/(lang+'.json');data=json.loads(path.read_text(encoding='utf-8'))
    data.update({'item.rustcraft.'+key:label for key,label in zip(names,labels)})
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
(ROOT/'asset-import/rust-component-provenance.json').write_text(json.dumps(provenance,indent=2))
print('RUST_COMPONENTS_OK:',len(provenance))
