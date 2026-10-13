from pathlib import Path
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
for path,obj in env.container.items():
 if 'sleep' in path.lower():
  print('ASSET',path,obj.type.name,obj.path_id,flush=True)
  if obj.type.name=='Material':
   m=obj.read();print('MAT',m.m_Name,[(n,s.m_Texture.path_id) for n,s in m.m_SavedProperties.m_TexEnvs],flush=True)
