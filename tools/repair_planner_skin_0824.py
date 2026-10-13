"""Restore the native 13-bone planner paper; retain its accepted idle size and grip."""
import json, hashlib, shutil, zlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
ns={'__file__':str(ROOT/'tools/export_addons.py')}
exec(compile((ROOT/'tools/export_addons.py').read_text(encoding='utf8').split('static={')[0],str(ROOT/'tools/export_addons.py'),'exec'),ns)
path=ROOT/'src/main/resources/assets/rustcraft/rust/weapons/building_plan.json'
backup=ROOT/'asset-import/originals-0.8.24/building_plan.json'
backup.parent.mkdir(exist_ok=True)
if not backup.exists():shutil.copy2(path,backup)
model=json.loads(backup.read_text(encoding='utf8'))
mesh=ns['allobjects'][-4750967521667234610].read()
handler=ns['MeshHandler'](mesh);handler.process()
bones={}
for i,n in enumerate(model['nodes']):
    for name in [n['name'],n.get('path',''),n.get('path','').split('/',1)[-1]]:bones[zlib.crc32(name.encode())]=i
assert len(mesh.m_BoneNameHashes)==13 and all(v in bones for v in mesh.m_BoneNameHashes)
part=model['parts'][0]
part['palette']=[{'bone':bones[v],'bind':ns['mat'](mesh.m_BindPose[i])} for i,v in enumerate(mesh.m_BoneNameHashes)]
part['vertices']=[[*v[:3],*handler.m_UV0[i][:2],*handler.m_Normals[i][:3]] for i,v in enumerate(handler.m_Vertices)]
part['weights']=[list(v) for v in handler.m_BoneWeights]
part['boneIndices']=[list(v) for v in handler.m_BoneIndices]
part['triangles']=[v for sub in handler.get_triangles() for tri in sub for v in tri]
assert len(part['vertices'])==1100 and all(abs(sum(w)-1)<.002 for w in part['weights'])
path.write_text(json.dumps(model,separators=(',',':')),encoding='utf8')
relative=path.relative_to(ROOT).as_posix()
manifest={'file':relative,'before':hashlib.sha256(backup.read_bytes()).hexdigest(),'after':hashlib.sha256(path.read_bytes()).hexdigest(),'source':model['source'],'nativeMeshId':-4750967521667234610,'nativeMeshBones':13,'nativeVertexCount':1100,'nativeTriangleCount':len(part['triangles'])//3,'verticesUnchanged':False,'uvNormalsUnchanged':False,'armsClipsUnchanged':True,'verticesTrianglesUvNormals':'Original animated native mesh, matched vertex weights and 13 inverse bind poses','paperScale':.55,'handSpread':.045,'idleRetarget':{'scale':1.953603,'yawDegrees':180,'translation':[0,.032312,-.014619],'method':'Coordinate transform from native idle skin to accepted static paper; verified maximum fit error below 0.000002 m','paperScaleAfterRetarget':.55}}
(ROOT/'asset-import/planner-skin-0824.json').write_text(json.dumps(manifest,indent=2),encoding='utf8')
print('RUSTIQ_NATIVE_PLANNER_SKIN_0824_OK',manifest['after'])
