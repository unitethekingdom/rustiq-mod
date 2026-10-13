from pathlib import Path
import json,hashlib,UnityPy
from unity_bundle import Bundle
root=Path(__file__).resolve().parents[1];dest=root/'src/main/resources/assets/rustcraft'
row=next(x for x in json.loads((root/'asset-import/shared-texture-inventory.json').read_text()) if x['id']==-759211679921637109)
b=Bundle(Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')/row['bundle']);e=UnityPy.load(b.stream(row['cab']))
tex=next(o for o in e.objects if o.path_id==row['id']).read();s=tex.m_StreamData
if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
im=tex.image.convert('RGBA');print('Native alpha',im.getchannel('A').getextrema(),flush=True)
out=dest/'textures/rust/bandages_native_alpha.png';im.save(out)
model=dest/'rust/weapons/bandage.json';data=json.loads(model.read_text())
for i,p in enumerate(data['parts']):
 if p['name']=='bandages_mesh':
  p['material']='-4227445647138962203' if i==0 else '-5332657632772093725'
  # Native cloth submesh occupies the second repeating UV tile.
  for v in p['vertices']:v[3]=v[3]%1
model.write_text(json.dumps(data,separators=(',',':')))
mfile=dest/'rust/weapon-materials.json';m=json.loads(mfile.read_text());import copy
m['-5332657632772093725']=copy.deepcopy(m['-4227445647138962203']);m['-5332657632772093725']['name']='bandages_alpha'
for r in m['-5332657632772093725']['textures']:
 if r['property']=='_MainTex':r['texture']='rustcraft:textures/rust/bandages_native_alpha.png'
mfile.write_text(json.dumps(m,separators=(',',':')));(root/'asset-import/weapon-materials.json').write_text(json.dumps(m,indent=2))
for file in (root/'asset-import').glob('*provenance.json'):
 rows=json.loads(file.read_text());changed=False
 if not isinstance(rows,list):continue
 for r in rows:
  if r['output'].replace('\\','/') in [str(p.relative_to(root)).replace('\\','/') for p in [model,mfile]]:
   r['sha256']=hashlib.sha256((root/r['output']).read_bytes()).hexdigest();r['adaptation0813']='Preserve native bandage cloth alpha and repeating UV tile';changed=True
 if file.name=='medical-bag-0813-provenance.json':
  rows.append({'output':str(out.relative_to(root)),'source':'assets/prefabs/weapons/bandage/model/materials/bandages_bc.tga','id':row['id'],'sha256':hashlib.sha256(out.read_bytes()).hexdigest(),'adaptation':'Preserved native alpha for bandages_alpha cloth submesh'});changed=True
 if changed:file.write_text(json.dumps(rows,indent=2))
print('BANDAGE_NATIVE_ALPHA_OK')
