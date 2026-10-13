from pathlib import Path
import json,hashlib
exec(Path(__file__).with_name('export_expansion_audio.py').read_text(encoding='utf-8').split('for weapon')[0])
single('raid.deploy','rocket-launcher-deploy-01')
event('loot.barrel.break',[[('loot-barrel-gib-full-1',0,1)],[('loot-barrel-gib-1',0,1)],[('loot-barrel-gib-2',0,1)]])
event('loot.barrel.hit',[[('loot-barrel-impact-full-1',0,1)],[('loot-barrel-impact-full-2',0,1)]])
(D/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf-8')
# Original inventory icon from the installed Rust texture bundles.
inventory=json.loads((R/'asset-import/shared-texture-inventory.json').read_text())
entry=next(x for x in inventory if x['name']=='crude_oil');bundle=Bundle(S/entry['bundle']);texture_env=UnityPy.load(bundle.stream(entry['cab']));obj=next(x for x in texture_env.objects if x.path_id==entry['id']);tex=obj.read();stream=tex.m_StreamData
if stream and stream.size:tex.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
out=D/'textures/item/crude_oil.png';tex.image.save(out);records.append({'output':str(out.relative_to(R)),'source':entry,'sha256':hashlib.sha256(out.read_bytes()).hexdigest()})
(D/'models/item/crude_oil.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':'rustcraft:item/crude_oil'}}))
for name,label in [('ru_ru','Сырая нефть'),('en_us','Crude Oil')]:
 p=D/'lang'/f'{name}.json';d=json.loads(p.read_text(encoding='utf-8'));d['item.rustcraft.crude_oil']=label;p.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding='utf-8')
(R/'asset-import/loot-089-extras-provenance.json').write_text(json.dumps(records,indent=2),encoding='utf-8')
print('LOOT_NATIVE_EXTRAS_OK',flush=True)
