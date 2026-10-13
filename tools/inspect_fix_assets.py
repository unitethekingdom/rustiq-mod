"""Inspect authored axe rig transforms and satchel sound references locally."""
from pathlib import Path
import json
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
for path in ['assets/prefabs/weapons/salvaged_axe/model/v_salvaged_axe_rig.fbx','assets/prefabs/weapons/salvaged_axe/model/v_salvaged_axe.fbx']:
 ns,rs,ids,ws=tree(path)
 print('AXE',path,flush=True)
 for i,n in enumerate(ns):
  if 'axe' in n['name'].lower() or n['name']=='weaponbody':print(i,n,ws[i].tolist(),flush=True)
 for node,r,mp,sk in rs:print('RENDERER',node,mp.read().m_Name,sk,ws[node].tolist(),flush=True)
for p,o in env.container.items():
 if ('satchelcharge' in p or 'beancan' in p) and o.type.name in ['MonoBehaviour','GameObject']:
  try:
   data=o.read_typetree();st=json.dumps(data)
   if any(k in st.lower() for k in ['fuse','sound','ignite']):print('SATCHEL_REF',p,st[:15000],flush=True)
  except Exception:pass
