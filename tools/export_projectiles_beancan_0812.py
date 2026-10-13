from pathlib import Path
import json,re,hashlib
import numpy as np
from PIL import Image
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
# Read all authored levels, then select the coarsest source mesh for flight only.
source=Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8')
definition=source[source.index('def tree('):source.index('static={')].replace("['lod1','lod2','lod3','collider','collision','_col']","['collider','collision','_col']")
exec(definition)
mats=json.loads((DEST/'rust/weapon-materials.json').read_text(encoding='utf-8'));provenance=[]
configs={key:json.loads((DEST/'rust/addons'/f'projectile_{key}.json').read_text())['source'] for key in ['wooden_arrow','hv_arrow','bone_arrow','fire_arrow','nails']}
configs['beancan']='assets/prefabs/weapons/beancan grenade/model/w_beancan_grenade.fbx'
for key,path in configs.items():
 ns,rs,ids,ws=tree(path);rank=lambda name:int(re.search(r'lod[ _]?(\d)',name,re.I).group(1)) if re.search(r'lod[ _]?(\d)',name,re.I) else 0
 highest=max(rank(mp.read().m_Name) for _,r,mp,sk in rs);selected=[v for v in rs if rank(v[2].read().m_Name)==highest];parts=[]
 print('LEVEL',key,highest,[v[2].read().m_Name for v in selected],flush=True)
 for node,r,mp,sk in selected:
  mesh=mp.read();h=MeshHandler(mesh);h.process();M=ws[node];N=np.linalg.inv(M[:3,:3]).T
  for sub,tris in enumerate(h.get_triangles()):
   if key=='beancan':mid='-6881590457246829504'
   else:
    original=json.loads((DEST/'rust/addons'/f'projectile_{key}.json').read_text());mid=original['parts'][min(sub,len(original['parts'])-1)]['material']
   vs=[]
   for tri in tris:
    for i in tri:
     pos=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];norm=N@np.array(h.m_Normals[i][:3]);norm/=np.linalg.norm(norm);vs.append([*pos,*h.m_UV0[i][:2],*norm])
   parts.append({'name':mesh.m_Name,'material':mid,'vertices':vs})
 assert parts,key
 coords=np.array([v[:3] for p in parts for v in p['vertices']]);lo=coords.min(axis=0);hi=coords.max(axis=0);center=(lo+hi)/2
 if key!='beancan':
  axis=int(np.argmax(hi-lo));order=[i for i in range(3) if i!=axis]+[axis];scale=(.18 if key=='nails' else 1)/(hi[axis]-lo[axis])
  for p in parts:
   for v in p['vertices']:v[:3]=list(((np.array(v[:3])-center)*scale)[order]);v[5:8]=list(np.array(v[5:8])[order])
 else:
  center[1]=lo[1]
  for p in parts:
   for v in p['vertices']:v[:3]=list(np.array(v[:3])-center)
 for p in parts:
  if key!='beancan':
   ref=next(v for v in mats[p['material']]['textures'] if v['property'] in ['_MainTex','_BaseColorMap']);native=DEST/ref['texture'].split(':')[1];out=DEST/'textures/projectiles'/native.name;out.parent.mkdir(exist_ok=True)
   image=Image.open(native);image.thumbnail((128 if key=='nails' else 256,)*2,Image.Resampling.LANCZOS);image.save(out)
   p['texture']='rustcraft:'+str(out.relative_to(DEST)).replace('\\','/')
   record(out,str(native.relative_to(ROOT)))
  elif p['material'] not in mats:
   matobj=env.container['assets/prefabs/weapons/beancan grenade/model/materials/beancan_grenade.mat'].read()
   refs=[]
   for prop,slot in matobj.m_SavedProperties.m_TexEnvs:
    if prop not in ['_MainTex','_BaseColorMap'] or not slot.m_Texture.path_id:continue
    inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text(encoding='utf-8'));row=next(v for v in inventory if v['id']==slot.m_Texture.path_id)
    bundle=Bundle(SHARED/row['bundle']);te=UnityPy.load(bundle.stream(row['cab']));tex=next(o for o in te.objects if o.path_id==row['id']).read();stream=tex.m_StreamData
    if stream and stream.size:tex.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
    out=DEST/'textures/rust'/f'{slot.m_Texture.path_id}.png';tex.image.save(out);record(out,tex.m_Name,slot.m_Texture.path_id)
    refs.append({'property':prop,'texture':'rustcraft:'+str(out.relative_to(DEST)).replace('\\','/'),'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
   mats[p['material']]={'name':matobj.m_Name,'textures':refs}
 output=DEST/'rust/addons'/f'{key if key=="beancan" else "flight_"+key}.json';output.write_text(json.dumps({'parts':parts,'source':path,'lod':highest},separators=(',',':')),encoding='utf-8');record(output,path)
 print('EXPORT_OK',key,sum(len(p['vertices'])//3 for p in parts),flush=True)
(DEST/'rust/weapon-materials.json').write_text(json.dumps(mats,separators=(',',':')),encoding='utf-8')
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(mats,indent=2),encoding='utf-8')
(ROOT/'asset-import/projectiles-beancan-0812-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf-8')
