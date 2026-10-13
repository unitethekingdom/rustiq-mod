from pathlib import Path
import json,hashlib
import numpy as np
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
m=allobjects[7608448642749630227].read();file=next(f for f in env.files.values() if hasattr(f,'externals'));exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text());refs=[]
for prop,slot in m.m_SavedProperties.m_TexEnvs:
 p=slot.m_Texture
 if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
exports[str(m.object_reader.path_id)]={'name':m.m_Name,'textures':refs};del env,roots,allobjects;import gc;gc.collect()
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  chosen=[r for r in refs if r['external']==cab and r['property'] in ('_MainTex','_BaseColorMap')]
  if not chosen:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for r in chosen:
   tex=objects[r['id']].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f"{r['id']}.png";tex.image.convert('RGBA').save(out);record(out,tex.m_Name,r['id']);r['texture']=f"rustcraft:textures/rust/{r['id']}.png"
 b.close()
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(exports,indent=2))
(DEST/'rust/weapon-materials.json').write_text(json.dumps(exports,separators=(',',':')))
records=json.loads((ROOT/'asset-import/loot-world-provenance.json').read_text())
records+=provenance
for rec in records:
 out=ROOT/rec['output']
 if out.suffix!='.json' or not (out.stem.startswith('held_') or out.stem=='loot_tools'):continue
 data=json.loads(out.read_text());key=out.stem
 if key=='loot_tools':
  continue
 else:
  fp=json.loads((DEST/'rust/weapons'/f'{key[5:]}.json').read_text());body=[p for p in fp['parts'] if not p['name'].startswith('rust_arms')]
  for part in data['parts']:
   name=part['name'].lower();material=body[0]['material']
   if key=='held_ak':material=next(p['material'] for p in body if ('barrel' if 'barrel' in name else 'stock' if 'stock' in name else 'maggrip' if 'handle' in name or 'mag' in name else 'body') in p['name'].lower())
   elif key=='held_nailgun':material=next(p['material'] for p in body if p['name']=='Nailgun')
   elif key=='held_sar':
    uvs={(round(v[3],4),round(v[4],4)) for v in part['vertices']};scores={p['material']:len(uvs&{(round(v[3],4),round(v[4],4)) for v in p['vertices']}) for p in body};material=max(scores,key=scores.get);print('SAR_SUBMESH',len(part['vertices']),scores,'CHOSEN',material,flush=True)
   part['material']=material
 out.write_text(json.dumps(data,separators=(',',':')));rec['sha256']=hashlib.sha256(out.read_bytes()).hexdigest();rec['materialBindings']=list(dict.fromkeys(p['material'] for p in data['parts']))
(ROOT/'asset-import/loot-world-provenance.json').write_text(json.dumps(records,indent=2))
print('WORLD_PREFAB_MATERIALS_OK',flush=True)
