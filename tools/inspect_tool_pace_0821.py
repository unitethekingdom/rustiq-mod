"""Read native melee cadence and viewmodel state speed without changing source assets."""
from pathlib import Path
import json
import UnityPy
from unity_bundle import Bundle

root=Path(__file__).resolve().parents[1]
shared=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
b=Bundle(shared/'assetscenes.bundle');env=UnityPy.Environment()
for name in ['BuildPlayer-AssetScene-prefabs.sharedAssets','BuildPlayer-AssetScene-prefabs','BuildPlayer-AssetScene-bootstrap.sharedAssets']:
    print('LOAD',name,flush=True);env.load_file(b.stream(name),name=name)
rows=[]
for o in env.objects:
    if o.type.name!='GameObject':continue
    go=o.read()
    if not any(t in go.m_Name.lower() for t in ['hatchet','pickaxe','icepick','axe.salvaged','salvaged_axe']):continue
    for pointer in go.m_Component:
        try:
            reader=pointer.component.deref()
            if reader.type.name!='MonoBehaviour':continue
            tree=reader.read_typetree()
            fields={k:v for k,v in tree.items() if any(t in k.lower() for t in ['delay','duration','attack','deploy','animation','speed','viewmodel','busy'])}
            if fields:
                row={'object':go.m_Name,'id':reader.path_id,'fields':fields}
                rows.append(row);print(json.dumps(row),flush=True)
        except Exception:pass
(root/'asset-import/native-tool-pace-0821.json').write_text(json.dumps(rows,indent=2),encoding='utf-8')
print('DONE',len(rows),flush=True)
