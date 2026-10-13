from pathlib import Path
import json
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
nodes,rs,ids,ws=tree('assets/prefabs/weapons/bandage/model/v_bandages.fbx')
for _,r,mp,_ in rs:
 m=mp.read();print('MESH',m.m_Name,flush=True)
 print('MATERIALS',[(p.read().m_Name,p.path_id) for p in r.m_Materials],flush=True)
 print('SHAPES',str(m.m_Shapes)[:3500],flush=True)
 print('BLEND',r.m_BlendShapeWeights,flush=True)
for p,o in env.container.items():
 if o.type.name=='Material' and ('bandag' in p or o.path_id==-5332657632772093725):
  m=o.read();print('MAT',p,o.path_id,m.m_Shader.read().m_Name,m.m_SavedProperties,flush=True)
