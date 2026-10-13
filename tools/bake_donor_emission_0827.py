"""Adapt native 6-point particle emission maps to the donor's flipbook path."""
from pathlib import Path
import json,gc
import numpy as np
from PIL import Image
R=Path(__file__).resolve().parents[1]
s=(R/'tools/export_donor_weapon_fx_0827.py').read_text(encoding='utf8')
exec(s[:s.index('metadata={}')],globals())
pending={};specs=[]
effects={'rocket_explosion':'assets/prefabs/weapons/rocketlauncher/effects/rocket_explosion.prefab','rocket_launch':'assets/prefabs/weapons/rocketlauncher/effects/rocket_launch_fx.prefab','rocket_trail':'assets/prefabs/ammo/rocket/rocket_basic.prefab'}
for effect,root in effects.items():
 p=O/(effect+'.json');d=json.loads(p.read_text(encoding='utf8'))
 for system in d['systems']:
  row=next(r for r in rows if r['cls']=='ParticleSystemRenderer' and r['path']==root+system['name'])
  mat=ptr(row,row['fields']['m_Materials'][0]).read();colors=dict(mat.m_SavedProperties.m_Colors);tint=colors.get('_TintColor',colors.get('_Color'))
  if tint:system['tint']=[getattr(tint,k) for k in ['r','g','b','a']]
  em=next((v.m_Texture for k,v in mat.m_SavedProperties.m_TexEnvs if k=='_EmissionMap' and v.m_Texture.path_id),None)
  if em:
   file=em.assetsfile;cab=file.externals[em.file_id-1].name if em.file_id else file.name;pending[em.path_id]=cab
   system['emission_fade']=True;system['emission_map']=em.path_id
   specs.append((system['sprite'],em.path_id,dict(mat.m_SavedProperties.m_Floats).get('_EmissionScale',1)))
 p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
del e,files;gc.collect()
for path in S.glob('textures.*.bundle'):
 b=Bundle(path)
 for cab in b.nodes:
  ids={i for i,c in pending.items() if c==cab}
  if not ids:continue
  env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
  for oid in ids:
   t=objects[oid].read();stream=t.m_StreamData
   if stream and stream.size:t.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
   image=t.image.convert('RGBA')
   for sprite,ref,scale in specs:
    if oid!=ref:continue
    cols,lines=map(int,sprite.rsplit('_',1)[1].split('x'))
    for y in range(lines):
     for x in range(cols):
      p=A/'textures/particle'/f'{sprite}_{y*cols+x}.png';raw=Image.open(p).convert('RGBA');em=image.crop((x*image.width//cols,y*image.height//lines,(x+1)*image.width//cols,(y+1)*image.height//lines)).resize(raw.size)
      albedo=np.asarray(raw,dtype=np.float32)/255;glow=np.asarray(em,dtype=np.float32)/255
      # Shader emission is additive in linear space, independent of the world lightmap.
      linear=np.power(albedo[:,:,:3],2.2)+np.power(glow[:,:,:3],2.2)*scale
      albedo[:,:,:3]=np.power(np.clip(linear,0,1),1/2.2)
      Image.fromarray(np.round(albedo*255).astype('uint8'),'RGBA').save(p)
    print('BAKED_NATIVE_EMISSION',sprite,oid,scale,flush=True)
 b.close()
print('DONOR_EMISSION_EXPORT_OK',len(specs),flush=True)
