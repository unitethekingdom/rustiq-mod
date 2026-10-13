"""Record final source/asset hashes without changing generated resources."""
from pathlib import Path
import hashlib,json
R=Path(__file__).resolve().parents[1];D=Path('D:/VADYM-RUST-MC/mod')
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
mappings={
 'src/main/java/local/rustak/building/BuildingDefs.java':'src/main/java/local/rustcraft/donor/building/BuildingDefs.java',
 'src/main/java/local/rustak/building/Obb.java':'src/main/java/local/rustcraft/donor/building/Obb.java',
 'src/main/java/local/rustak/building/RoofShape.java':'src/main/java/local/rustcraft/donor/building/RoofShape.java',
 'src/main/java/local/rustak/building/RoofPlacement.java':'src/main/java/local/rustcraft/donor/building/RoofPlacement.java',
 'src/main/java/local/rustak/building/PlacementRules.java':'src/main/java/local/rustcraft/donor/building/PlacementRules.java',
 'src/client/java/local/rustak/client/building/BuildingPlacement.java':'src/main/java/local/rustcraft/donor/building/SocketPlacement.java',
 'src/main/java/local/rustak/RocketEntity.java':'src/main/java/local/rustcraft/donor/DonorRocket.java',
 'src/client/java/local/rustak/client/building/RadialMenu.java':'src/client/java/local/rustcraft/client/DonorWheel.java',
 'src/client/java/local/rustak/client/Viewmodel.java':'src/client/java/local/rustcraft/client/DonorViewMotion.java',
 'src/client/java/local/rustak/client/ViewmodelRenderer.java':'src/client/java/local/rustcraft/client/DonorViewPlacement.java',
 'src/client/java/local/rustak/client/RocketGun.java':'src/client/java/local/rustcraft/client/RaidClient.java',
 'src/client/java/local/rustak/client/PlannerTool.java':'src/client/java/local/rustcraft/client/RadialMenu.java',
 'src/main/resources/assets/rustak/shaders/core/skinned.vsh':'src/main/resources/assets/rustcraft/shaders/core/rust_item.vsh',
}
for name in ['FxDef','FxManager','RustParticle','RocketSound']:
 mappings[f'src/client/java/local/rustak/client/{name}.java']=f'src/client/java/local/rustcraft/client/donor/{name}.java'
source=[dict(source=str(D/a),source_sha256=sha(D/a),output=b,output_sha256=sha(R/b)) for a,b in mappings.items()]
native=json.loads((R/'asset-import/donor-building-provenance-0827.json').read_text(encoding='utf8'))
for entry in native:entry['sha256']=sha(R/entry['output'])
(R/'asset-import/donor-building-provenance-0827.json').write_text(json.dumps(native,indent=2),encoding='utf8')
res=R/'src/main/resources/assets/rustcraft'
assets=list((res/'donor').rglob('*'))+list((res/'particles').glob('donor_*.json'))+list((res/'textures/particle').glob('donor_*.png'))
assets+=list((R/'src/main/resources/META-INF/licenses').glob('VADYM*'))
assets+=list((res/'sounds').rglob('*rocket*'))
outputs=[dict(output=p.relative_to(R).as_posix(),sha256=sha(p)) for p in sorted(set(assets)) if p.is_file()]
report=dict(version='0.8.27',donor='D:/VADYM-RUST-MC',code_license='PolyForm Noncommercial 1.0.0',code_copyright='2026 misterbobrust',native_assets='User-installed Rust; Facepunch assets, separate from donor code license',native_root='C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared',source_adaptations=source,asset_hashes=outputs,building_asset_sources='donor-building-provenance-0827.json',reconstruction_metadata=['donor-prefabs-0827.json','donor-weapon-prefabs-0827.json','donor-game-manifest-0827.json','donor-engine-audio-0827.json'],notes=['1.21.11 Mojang to 1.21.1 Yarn; persisted old nine piece pivots retained','Native explosion emission maps baked once into flipbook frames','Server authoritative shot, reload, placement and damage; no vanilla crater mechanic'])
(R/'asset-import/donor-integration-0827.json').write_text(json.dumps(report,indent=2),encoding='utf8')
print('DONOR_INTEGRATION_RECORDED',len(source),'source adaptations,',len(outputs),'output assets')
