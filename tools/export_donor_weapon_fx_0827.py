from pathlib import Path
import json,math,gc,hashlib
import numpy as np,UnityPy
from unity_bundle import Bundle
R=Path(__file__).resolve().parents[1];S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared');A=R/'src/main/resources/assets/rustcraft';O=A/'donor/fx';O.mkdir(parents=True,exist_ok=True)
rows=json.loads((R/'asset-import/donor-weapon-prefabs-0827.json').read_text(encoding='utf8'));build=json.loads((R/'asset-import/donor-prefabs-0827.json').read_text(encoding='utf8'))
b=Bundle(S/'assetscenes.bundle');e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets','BuildPlayer-AssetScene-monument.23.sharedAssets']:e.load_file(b.stream(n),name=n)
e.load_file(str(S/'content.bundle_unpacked/CAB-e2446ae3835fd7310524e3e713bd9b72'));files={f.name:f for f in e.files.values() if hasattr(f,'objects')}
def ptr(r,p):return UnityPy.classes.PPtr(m_FileID=p['m_FileID'],m_PathID=p['m_PathID'],assetsfile=files[r['file']]).deref()
def vec(v):return [v.get(k,0) for k in ['x','y','z']]
def M(t):
 if not hasattr(t,'m_LocalPosition'):
  raw=t.object_reader.read_typetree();ref=raw['targetPoint'];return M(UnityPy.classes.PPtr(m_FileID=ref['m_FileID'],m_PathID=ref['m_PathID'],assetsfile=t.object_reader.assets_file).read())
 p,q,s=t.m_LocalPosition,t.m_LocalRotation,t.m_LocalScale;x,y,z,w=q.x,q.y,q.z,q.w;m=np.eye(4);m[:3,:3]=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])@np.diag([s.x,s.y,s.z]);m[:3,3]=[p.x,p.y,p.z];return M(t.m_Father.read())@m if t.m_Father.m_PathID else m
metadata={}
for key,root,rigName in [('rocket_launcher','assets/prefabs/weapons/rocketlauncher/rocket_launcher.viewmodel.prefab','v_rocketlauncher'),('building_plan','assets/prefabs/tools/planner/building_planner.viewmodel.prefab','v_building_planner_rig')]:
 rig=next(r for r in rows if r['path']==root+'/'+rigName);m=np.array(rig['matrix']);offset=m[:3,3];scale=np.linalg.norm(m[:3,:3],axis=0);aim=next((r for r in rows if r['path']==root and 'aimPoint' in r['fields']),None);worldAim=M(ptr(aim,aim['fields']['aimPoint']).read())[:3,3] if aim else offset
 metadata[key]=dict(offset=offset.tolist(),scale=scale.tolist(),aim=((worldAim-offset)/scale).tolist(),source=root,zoom=aim['fields']['zoomFactor'] if aim else 1)
 print('VIEW',key,metadata[key],flush=True)
(A/'donor/viewmodels.json').write_text(json.dumps(metadata,indent=2),encoding='utf8')
def curve(c):return dict(mode=c.get('minMaxState',0),scalar=c.get('scalar',0),min=c.get('minScalar',0),max_curve=[[x[k] for k in ['time','value','inSlope','outSlope']] for x in c.get('maxCurve',{}).get('m_Curve',[])],min_curve=[[x[k] for k in ['time','value','inSlope','outSlope']] for x in c.get('minCurve',{}).get('m_Curve',[])])
def constant(v=0):return dict(mode=0,scalar=v,min=v,max_curve=[],min_curve=[])
def gradient(g):return dict(colors=[[g['ctime'+str(i)]/65535,*[g['key'+str(i)][k] for k in ['r','g','b']]] for i in range(g['m_NumColorKeys'])],alphas=[[g['atime'+str(i)]/65535,g['key'+str(i)]['a']] for i in range(g['m_NumAlphaKeys'])])
def colors(c):return dict(mode=c['minMaxState'],min_color=[c['minColor'][k] for k in ['r','g','b','a']],max_color=[c['maxColor'][k] for k in ['r','g','b','a']],max_gradient=gradient(c['maxGradient']),min_gradient=gradient(c['minGradient']))
textures={};sprites={};icons={}
for r in build:
 if r['cls']!='Construction' or '/' in r['path'] and not '/stairs.' in r['path']:continue
 name=r['path'] if '/' not in r['path'] else 'stairs.l' if '/stairs.l/' in r['path'] else 'stairs.u'
 if name not in ['roof','roof.triangle','wall.low','floor.frame','floor.triangle.frame','foundation.steps','stairs.l','stairs.u']:continue
 ref=r['fields']['info']['icon'];file=files[r['file']];cab=file.externals[ref['m_FileID']-1].name if ref['m_FileID'] else file.name;oid=ref['m_PathID'];icons[oid]=(cab,name.replace('.','_'));textures[oid]=cab
effects={'rocket_explosion':'assets/prefabs/weapons/rocketlauncher/effects/rocket_explosion.prefab','rocket_launch':'assets/prefabs/weapons/rocketlauncher/effects/rocket_launch_fx.prefab','rocket_trail':'assets/prefabs/ammo/rocket/rocket_basic.prefab'}
for effect,root in effects.items():
 systems=[];rootInverse=np.linalg.inv(next(np.array(r["matrix"]) for r in rows if r["path"]==root))
 for r in rows:
  if r['cls']!='ParticleSystem' or not(r['path']==root or r['path'].startswith(root+'/')):continue
  f=r['fields'];render=next((x for x in rows if x['path']==r['path'] and x['cls']=='ParticleSystemRenderer' and x['fields'].get('m_Enabled')),None)
  if not render or not render['fields']['m_Materials'] or not render['fields']['m_Materials'][0]['m_PathID']:continue
  mat=ptr(render,render['fields']['m_Materials'][0]).read();albedo=next((slot.m_Texture for prop,slot in mat.m_SavedProperties.m_TexEnvs if prop in ['_MainTex','_BaseColorMap'] and slot.m_Texture.path_id),None)
  if not albedo:continue
  uv=f['UVModule'];cols=uv['tilesX'] if uv['enabled'] else 1;lines=uv['tilesY'] if uv['enabled'] else 1;oid=albedo.path_id;sprite='donor_'+str(abs(oid))+'_'+str(cols)+'x'+str(lines);file=albedo.assetsfile;cab=file.externals[albedo.file_id-1].name if albedo.file_id else file.name;textures[oid]=cab;sprites[sprite]=(oid,cols,lines)
  tint=next((v for k,v in mat.m_SavedProperties.m_Colors if k in ['_TintColor','_Color']),None);tint=[getattr(tint,k) for k in ['r','g','b','a']] if tint else [1,1,1,1];initial=f['InitialModule'];em=f['EmissionModule'];shape=f['ShapeModule'];shaderName=mat.m_Name.lower();emissive=any(k in shaderName for k in ['additive','emiss','_em','flash','fire','sparks']) and 'smoke' not in r['path'].lower()
  system=dict(name=r['path'].replace(root,''),sprite=sprite,matrix=(rootInverse@np.array(r['matrix'])).tolist(),duration=f['lengthInSec'],sim_speed=f['simulationSpeed'],looping=f['looping'],world_space=not bool(f['moveWithTransform']),emissive=emissive,max_particles=initial['maxNumParticles'],frames=cols*lines,scaling_mode=f['scalingMode'],max_size=render['fields']['m_MaxParticleSize'],tint=tint,start_delay=curve(f['startDelay']),lifetime=curve(initial['startLifetime']),speed=curve(initial['startSpeed']),size=curve(initial['startSize']),rotation=curve(initial['startRotation']),gravity=curve(initial['gravityModifier']),rate=curve(em['rateOverTime']) if em['enabled'] else constant(),rate_distance=curve(em['rateOverDistance']) if em['enabled'] else constant(),color=colors(initial['startColor']),bursts=[dict(time=v['time'],interval=v['repeatInterval'],probability=v['probability'],cycles=v['cycleCount'],count=curve(v['countCurve'])) for v in em.get('m_Bursts',[])[:em['m_BurstCount']]] if em['enabled'] else [],shape=dict(enabled=shape['enabled'],type=shape['type'],angle=shape['angle'],radius=shape['radius']['value'],radius_thickness=shape['radiusThickness'],arc=shape['arc']['value'],length=shape['length'],random_dir=shape['randomDirectionAmount'],spherical_dir=shape['sphericalDirectionAmount'],position=vec(shape['m_Position']),rotation=vec(shape['m_Rotation']),scale=vec(shape['m_Scale'])))
  for native,target,value in [('SizeModule','size_over_life','curve'),('RotationModule','rotation_over_life','curve'),('ColorModule','color_over_life','gradient')]:
   mod=f[native]
   if mod['enabled']:system[target]=colors(mod[value]) if native=='ColorModule' else curve(mod[value])
  if uv['enabled']:system['uv']=dict(frame=curve(uv['frameOverTime']),start_frame=curve(uv['startFrame']),cycles=uv['cycles'])
  for native,target in [('VelocityModule','velocity'),('ForceModule','force')]:
   mod=f[native]
   if mod['enabled']:system[target]=dict(x=curve(mod['x']),y=curve(mod['y']),z=curve(mod['z']),world=bool(mod['inWorldSpace']))
  limit=f['ClampVelocityModule']
  if limit['enabled']:system['limit']=dict(magnitude=curve(limit['magnitude']),drag=curve(limit['drag']),dampen=limit['dampen'])
  systems.append(system)
 assert systems,(effect,root)
 (O/(effect+'.json')).write_text(json.dumps(dict(systems=systems),separators=(',',':')),encoding='utf8');print('FX',effect,len(systems),flush=True)
del e,files;gc.collect()
for path in S.glob('textures.*.bundle'):
 b=Bundle(path)
 for cab in b.nodes:
  ids={i for i,f in textures.items() if f==cab}
  if not ids:continue
  env=UnityPy.load(b.stream(cab));objs={o.path_id:o for o in env.objects}
  for i in ids:
   t=objs[i].read();sprite=t if objs[i].type.name=='Sprite' else None
   if sprite:
    ref=sprite.m_RD.texture
    if ref.file_id:
     other=ref.assetsfile.externals[ref.file_id-1].name
     if other in b.nodes:env.load_file(b.stream(other),name=other)
    t=ref.read()
   s=t.m_StreamData
   if s and s.size:t.image_data=b.read(s.path.rsplit('/',1)[-1],s.offset,s.size);s.size=0
   image=t.image
   if sprite:
    rect=sprite.m_RD.textureRect;image=image.crop((int(rect.x),int(image.height-rect.y-rect.height),int(rect.x+rect.width),int(image.height-rect.y)))
   if i in icons:
    out=A/'textures/ui'/(icons[i][1]+'.png');image.resize((256,256)).save(out)
   for sprite,(oid,cols,lines) in sprites.items():
    if oid!=i:continue
    paths=[]
    for row in range(lines):
     for col in range(cols):
      name=f'particle/{sprite}_{row*cols+col}';out=A/'textures'/(name+'.png');out.parent.mkdir(parents=True,exist_ok=True);image.crop((col*image.width//cols,row*image.height//lines,(col+1)*image.width//cols,(row+1)*image.height//lines)).save(out);paths.append('rustcraft:'+name.removeprefix('particle/'))
    out=A/'particles'/(sprite+'.json');out.parent.mkdir(exist_ok=True);out.write_text(json.dumps(dict(textures=paths)),encoding='utf8')
 b.close()
(O/'sprites.json').write_text(json.dumps(list(sprites)),encoding='utf8');print('DONOR_WEAPON_FX_EXPORT_OK',len(sprites),len(icons),flush=True)
