from pathlib import Path
import json,hashlib,io,gc
import numpy as np
from PIL import Image
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
paths={'furnace':'assets/prefabs/deployable/furnace/model/furnace_v3.fbx','furnace_large':'assets/prefabs/deployable/furnace.large/model/furnace_t2.fbx','wood_ladder':'assets/prefabs/building/ladder.wall.wood/model/ladder.fbx'}
newmats={};sizes={};provenance=[]
for key,path in paths.items():
 nodes,rs,ids,world=tree(path);parts=[]
 for node,r,mp,sk in rs:
  mesh=mp.read()
  if any('LOD'+str(i) in mesh.m_Name for i in range(1,6)):continue
  h=MeshHandler(mesh);h.process();M=world[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   ptr=r.m_Materials[min(sub,len(r.m_Materials)-1)]
   if not ptr.path_id:continue
   material=ptr.read();mid=str(material.object_reader.path_id);newmats[mid]=material;vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@[*h.m_Vertices[i][:3],1])[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm);vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 v=np.array([v[:3] for p in parts for v in p['vertices']]);lo=v.min(0);hi=v.max(0);center=(lo+hi)/2;center[1]=lo[1]
 for part in parts:
  for v in part['vertices']:v[:3]=list(np.array(v[:3])-center)
 sizes[key]=(hi-lo).tolist();out=DEST/'rust/addons'/f'{key}.json';out.write_text(json.dumps({'parts':parts,'source':path},separators=(',',':')),encoding='utf8');record(out,path);print('EXPORT',key,'size',sizes[key],flush=True)
 file=next(f for f in env.files.values() if hasattr(f,'externals'))
exports={}
for key,m in newmats.items():
 refs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id and prop in ['_MainTex','_BaseColorMap']:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y],'texture':f'rustcraft:textures/rust/{p.path_id}.png'})
 exports[key]={'name':m.m_Name,'textures':refs}
del env,roots,allobjects,newmats;gc.collect()
refs={(r['external'],r['id']) for m in exports.values() for r in m['textures'] if not (DEST/'textures/rust'/f"{r['id']}.png").exists()}
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  ids={oid for ext,oid in refs if ext==cab}
  if not ids:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for oid in ids:
   tex=objects[oid].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f'{oid}.png';image=tex.image.convert('RGBA');image.putalpha(255);image.save(out);record(out,tex.m_Name,oid)
  del e,objects
 b.close()
mp=DEST/'rust/deployable-materials.json';mp.write_text(json.dumps(exports,separators=(',',':')),encoding='utf8');record(mp,'Original albedo references')
for key,name in [('furnace','furnace'),('furnace_large','furnace.large'),('wood_ladder','ladder.wooden.wall')]:
 icon=SHARED.parent/'items'/(name+'.png');out=DEST/'textures/item'/f'{key}.png';Image.open(icon).save(out);record(out,str(icon));out=DEST/'models/item'/f'{key}.json';out.write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{key}'}}));record(out,str(icon))
# Native oven/burnable/cookable values, captured independently of renderer export.
b=Bundle(SHARED/'assetscenes.bundle');e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs']:e.load_file(b.stream(n),name=n)
items={}
for o in e.objects:
 if o.type.name!='GameObject':continue
 go=o.read()
 if not go.m_Name.endswith('.item.prefab'):continue
 comps=[]
 for ptr in go.m_Component:
  try:
   r=ptr.component.deref()
   if r.type.name=='MonoBehaviour':comps.append(r.read_typetree())
  except Exception:pass
 d=next((t for t in comps if 'shortname' in t),None)
 if d and d['shortname'] in ['wood','metal.ore','sulfur.ore','hq.metal.ore','furnace','furnace.large','ladder.wooden.wall']:
  items[d['shortname']]=comps;print('ITEM',d['shortname'],[{k:v for k,v in t.items() if k in ['fuelAmount','byproductAmount','byproductChance','cookTime','amountOfBecome','lowTemp','highTemp','ingredients','time']} for t in comps if any(k in t for k in ['cookTime','fuelAmount','ingredients'])],flush=True)
Path('asset-import/deployables-0826-items.json').write_text(json.dumps(items,indent=2),encoding='utf8')
Path('asset-import/deployables-0826-sizes.json').write_text(json.dumps(sizes,indent=2),encoding='utf8')
Path('asset-import/deployables-0826-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf8')
