from pathlib import Path
import json
exec(Path(__file__).with_name('export_addons.py').read_text(encoding='utf-8').split('static={')[0])
for o in env.objects:
 if o.type.name!='MonoBehaviour':continue
 try:
  t=o.read_typetree()
  if any('loot' in k.lower() and ('time' in k.lower() or 'delay' in k.lower()) for k in t):print(o.path_id,json.dumps(t),flush=True)
 except Exception:pass
print('DONE',flush=True)
