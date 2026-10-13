"""Resolve the authored launcher material instead of FBX Default-Material."""
from pathlib import Path
import json,gc
import UnityPy
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1]
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
DEST=ROOT/'src/main/resources/assets/rustcraft'
env=UnityPy.load(str(SHARED/'content.bundle_unpacked'))
assignments={
 'weapons/rocket_launcher.json':'assets/prefabs/weapons/rocketlauncher/model/materials/rocketlauncher.mat',
 'addons/c4.json':'assets/prefabs/tools/c4/model/c4charge.mat',
 'addons/satchel.json':'assets/prefabs/weapons/satchelcharge/model/materials/satchel charge.mat',
 'addons/rocket.json':'assets/prefabs/weapons/rocketlauncher/model/materials/rocketlauncher.mat'}
entries={};mids={};refs=[]
for target,path in assignments.items():
 mat=env.container[path].read();file=mat.object_reader.assets_file;mid=str(mat.object_reader.path_id);mids[target]=mid;materialrefs=[]
 for prop,slot in mat.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:
   r={'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]};materialrefs.append(r);refs.append(r)
 entries[mid]={'name':mat.m_Name,'textures':materialrefs}
del env,mat,file;gc.collect()
for path in SHARED.glob('textures.*.bundle'):
 b=Bundle(path)
 for cab in b.nodes:
  selected=[r for r in refs if r['external']==cab and r['property'] in ('_MainTex','_BaseColorMap')]
  if not selected:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for r in selected:
   tex=objects[r['id']].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f"{r['id']}.png";im=tex.image.convert('RGBA');im.putalpha(255);im.save(out)
   r['texture']=f"rustcraft:textures/rust/{r['id']}.png"
  del e,objects
 b.close()
assert any('texture' in r for r in refs)
for path in [DEST/'rust/weapon-materials.json',ROOT/'asset-import/weapon-materials.json']:
 data=json.loads(path.read_text());data.update(entries);path.write_text(json.dumps(data,separators=(',',':')))
for target,mid in mids.items():
 path=DEST/'rust'/target;data=json.loads(path.read_text())
 for part in data['parts']:
  if part['material']=='-1682175822698124268':part['material']=mid
 path.write_text(json.dumps(data,separators=(',',':')))
print('RAID_MATERIALS_OK',mids,flush=True)
