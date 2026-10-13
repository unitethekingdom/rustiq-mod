from pathlib import Path
import json,UnityPy
from unity_bundle import Bundle
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
paths=[p for p in roots if any(t in p.lower() for t in ['furnace','ladder'])]
print('MODELS',json.dumps(paths),flush=True)
for p in paths:
 try:
  nodes,rs,ids,ws=tree(p)
  print('MODEL',p,[(x[2].read().m_Name,x[2].read().m_VertexData.m_VertexCount) for x in rs],flush=True)
 except Exception as ex:print('MODELERR',p,str(ex),flush=True)
b=Bundle(SHARED/'assetscenes.bundle');e=UnityPy.Environment()
for n in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs']:e.load_file(b.stream(n),name=n)
rows=[]
for o in e.objects:
 if o.type.name!='GameObject':continue
 go=o.read();name=go.m_Name.lower()
 if not any(t in name for t in ['furnace','ladder.wooden','ladder.wall','barricade.wood.cover']):continue
 for ptr in go.m_Component:
  try:
   r=ptr.component.deref()
   if r.type.name=='MonoBehaviour':
    t=r.read_typetree();obj=r.read()
    try:cl=obj.m_Script.read().m_ClassName
    except:cl='Unknown'
    rows.append({'object':go.m_Name,'class':cl,'fields':t});print('NATIVE',go.m_Name,cl,json.dumps(t),flush=True)
  except Exception:pass
Path('asset-import/native-deployables-0826.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
