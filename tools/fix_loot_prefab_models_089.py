"""Export models/materials verified against native radtown prefab scene bindings."""
from pathlib import Path
import json,hashlib,gc
import numpy as np
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
paths={'loot_tools':('assets/prefabs/deployable/advanced lootbox/advancedlootbox.fbx',5365718365087523406,'assets/bundled/prefabs/radtown/crate_tools.prefab'),
 'loot_military':('assets/prefabs/deployable/wooden loot crates/wooden_crate_2.fbx',-2138994063363836207,'assets/bundled/prefabs/radtown/crate_normal.prefab')}
bounds=json.loads((ROOT/'asset-import/loot-world-bounds.json').read_text())
for key,(path,mid,prefab) in paths.items():
 nodes,renderers,ids,world=tree(path);parts=[]
 for node,r,mp,sk in renderers:
  mesh=mp.read();h=MeshHandler(mesh);h.process();M=world[node];N=np.linalg.inv(M[:3,:3]).T
  for tris in h.get_triangles():
   vs=[]
   for tri in tris:
    for i in tri:
     p=(M@np.array([*h.m_Vertices[i][:3],1]))[:3];n=N@np.array(h.m_Normals[i][:3]);n/=np.linalg.norm(n);vs.append([*p,*h.m_UV0[i][:2],*n])
   parts.append({'name':mesh.m_Name,'material':str(mid),'vertices':vs})
 v=np.array([v[:3] for p in parts for v in p['vertices']]);lo=v.min(axis=0);hi=v.max(axis=0);center=(lo+hi)/2;center[1]=lo[1]
 for p in parts:
  for v in p['vertices']:v[:3]=list(np.array(v[:3])-center)
 bounds[key]={'min':lo.tolist(),'max':hi.tolist()};print(key,'SIZE',hi-lo,flush=True)
 out=DEST/'rust/addons'/f'{key}.json';out.write_text(json.dumps({'source':path,'prefab':prefab,'parts':parts},separators=(',',':')),encoding='utf-8');record(out,prefab,mid);materials[str(mid)]=allobjects[mid].read()
for mid in [6386156206146895194,3634251221023827879,5061812868395916807]:materials[str(mid)]=allobjects[mid].read()
file=next(f for f in env.files.values() if hasattr(f,'externals'));exports=json.loads((ROOT/'asset-import/weapon-materials.json').read_text())
refs=[]
for key,m in materials.items():
 texrefs=[]
 for prop,slot in m.m_SavedProperties.m_TexEnvs:
  p=slot.m_Texture
  if p.path_id:texrefs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
 colors={k:[v.r,v.g,v.b,v.a] for k,v in m.m_SavedProperties.m_Colors}
 color=colors['_DetailColor'] if m.m_Name.startswith('barrel_') else colors.get('_Color',[1,1,1,1])
 exports[key]={'name':m.m_Name,'textures':texrefs,'tint':color,'nativeColors':colors};refs+=texrefs
del env,roots,allobjects,materials;gc.collect()
for path in sorted(SHARED.glob('textures.*.bundle')):
 b=Bundle(path)
 for cab in b.nodes:
  chosen=[r for r in refs if r['external']==cab and r['property'] in ('_MainTex','_BaseColorMap') and not (DEST/'textures/rust'/f"{r['id']}.png").exists()]
  if not chosen:continue
  e=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in e.objects}
  for r in chosen:
   tex=objects[r['id']].read();s=tex.m_StreamData
   if s and s.size:tex.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   out=DEST/'textures/rust'/f"{r['id']}.png";im=tex.image.convert('RGBA');im.putalpha(255);im.save(out);record(out,tex.m_Name,r['id'])
  del e,objects
 b.close()
for m in exports.values():
 for r in m['textures']:
  if r['property'] in ('_MainTex','_BaseColorMap'):r['texture']=f"rustcraft:textures/rust/{r['id']}.png"
for out in [ROOT/'asset-import/weapon-materials.json',DEST/'rust/weapon-materials.json']:out.write_text(json.dumps(exports,separators=(',',':')),encoding='utf-8')
(ROOT/'asset-import/loot-world-bounds.json').write_text(json.dumps(bounds,indent=2))
records=json.loads((ROOT/'asset-import/loot-world-provenance.json').read_text());new={r['output']:r for r in provenance};records=[r for r in records if r['output'] not in new]+list(new.values());(ROOT/'asset-import/loot-world-provenance.json').write_text(json.dumps(records,indent=2))
print('NATIVE_LOOT_PREFAB_MODELS_OK',flush=True)
