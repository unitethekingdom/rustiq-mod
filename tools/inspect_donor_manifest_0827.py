from pathlib import Path
import UnityPy,json
R=Path(__file__).resolve().parents[1];S=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
print('LOAD content',flush=True);e=UnityPy.load(str(S/'content.bundle_unpacked'))
o=e.container['assets/manifest.asset'];t=o.read_typetree()
out=R/'asset-import/donor-game-manifest-0827.json';out.write_text(json.dumps(t,separators=(',',':')),encoding='utf8')
print('MANIFEST',list(t),flush=True)
for k,v in t.items():print(k,str(v)[:600],flush=True)
