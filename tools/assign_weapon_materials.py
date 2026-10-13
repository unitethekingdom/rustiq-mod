"""FBX embeds Default-Material. Use Rust's matching authored material assets."""
import json,hashlib
from pathlib import Path
import UnityPy
ROOT=Path(__file__).resolve().parents[1];DEST=ROOT/'src/main/resources/assets/rustcraft'
env=UnityPy.load('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared/content.bundle_unpacked')
file=next(f for f in env.files.values() if hasattr(f,'externals'));materials=json.loads((ROOT/'asset-import/weapon-materials.json').read_text());records=[]
for key,folder in [('ak','ak47u'),('sar','semi auto rifle')]:
    path=DEST/'rust/weapons'/f'{key}.json';model=json.loads(path.read_text())
    for part in model['parts']:
        part['boneIndices']=[list(v)+[0]*(4-len(v)) for v in part['boneIndices']]
        name=part['name'].lower()
        if name.startswith('rust_arms'):continue
        if 'barrel' in name:suffix='barrel'
        elif 'stock' in name:suffix='stock'
        elif 'mag' in name or 'grip' in name:suffix='maggrip' if key=='ak' else 'gripmag'
        else:suffix='main'
        source=f'assets/prefabs/weapons/{folder}/model/materials/{"ak47" if key=="ak" else "sar"}_{suffix}.mat'
        material=next(o.read() for p,o in env.container.items() if p==source and o.type.name=='Material');mid=str(material.object_reader.path_id);part['material']=mid;refs=[]
        for prop,slot in material.m_SavedProperties.m_TexEnvs:
            p=slot.m_Texture
            if p.path_id:refs.append({'property':prop,'external':file.externals[p.file_id-1].name if p.file_id else file.name,'id':p.path_id,'scale':[slot.m_Scale.x,slot.m_Scale.y],'offset':[slot.m_Offset.x,slot.m_Offset.y]})
        materials[mid]={'name':material.m_Name,'textures':refs};print(key,part['name'],material.m_Name,flush=True)
    path.write_text(json.dumps(model,separators=(',',':')));records.append({'output':str(path.relative_to(ROOT)),'source':model['source'],'armsSource':'assets/content/player/clothing/skin/core/rustplayermodel_male.fbx','sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
materials.pop('-1682175822698124268',None)
(ROOT/'asset-import/weapon-materials.json').write_text(json.dumps(materials,indent=2));(ROOT/'asset-import/weapon-provenance.json').write_text(json.dumps(records,indent=2));print('WEAPON_MATERIALS_OK',flush=True)
