"""Restore the axe's authored skin binding and import the native charge fuse."""
from pathlib import Path
import json,hashlib,io
import soundfile as sf
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
path='assets/prefabs/weapons/salvaged_axe/model/v_salvaged_axe_rig.fbx'
nodes,renderers,ids,world=tree(path)
out=DEST/'rust/weapons/salvaged_axe.json';d=json.loads(out.read_text());names={n['name']:i for i,n in enumerate(d['nodes'])};mid=d['parts'][0]['material'];parts=[]
for node,r,mp,sk in renderers:
 if not sk:continue
 mesh=mp.read();h=MeshHandler(mesh);h.process()
 palette=[{'bone':names[nodes[ids[b.path_id]]['name']],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)]
 for tris in h.get_triangles():parts.append({'name':mesh.m_Name,'material':mid,'vertices':[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)],'weights':[list(w)+[0]*(4-len(w)) for w in h.m_BoneWeights],'boneIndices':[list(v)+[0]*(4-len(v)) for v in h.m_BoneIndices],'palette':palette,'triangles':[i for tri in tris for i in tri]})
assert parts
d['parts']=parts+[p for p in d['parts'] if p['name'].startswith('rust_arms')];d['bindingRepair083']='Original skinned rig mesh and bind poses, replacing the static mesh with identity binding';out.write_text(json.dumps(d,separators=(',',':')))
manifest=ROOT/'asset-import/expansion-provenance.json';rows=json.loads(manifest.read_text())
for row in rows:
 if ROOT/row['output']==out:row['sha256']=hashlib.sha256(out.read_bytes()).hexdigest();row['adaptation']=d['bindingRepair083']
manifest.write_text(json.dumps(rows,indent=2))
print('NATIVE_AXE_BINDING_OK',len(parts),len(parts[0]['palette']),flush=True)
# The charge uses a burning fuse, not its deploy sound.
audio=json.loads((ROOT/'asset-import/audio-inventory.json').read_text());row=next(r for r in audio if r['name']=='beancan-grenade-fuse')
b=Bundle(SHARED/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));e=UnityPy.load(b.stream(cab));clip=next(o for o in e.objects if o.path_id==row['id']).read();s=clip.m_Resource;clip.m_AudioData=b.read(s.m_Source.rsplit('/',1)[-1],s.m_Offset,s.m_Size)
wave=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(wave),always_2d=True);out=DEST/'sounds/raid/beancan-grenade-fuse.ogg';sf.write(out,samples.mean(axis=1),rate,format='OGG',subtype='VORBIS')
sounds=json.loads((DEST/'sounds.json').read_text());sounds['raid.satchel.fuse']={'sounds':[{'name':'rustcraft:raid/beancan-grenade-fuse','attenuation_distance':24}]};(DEST/'sounds.json').write_text(json.dumps(sounds,indent=2))
manifest=ROOT/'asset-import/raid-provenance.json';rows=json.loads(manifest.read_text());rows=[r for r in rows if r['output']!=str(out.relative_to(ROOT))];rows.append({'output':str(out.relative_to(ROOT)),'source':row['path'],'sha256':hashlib.sha256(out.read_bytes()).hexdigest(),'id':row['id']});manifest.write_text(json.dumps(rows,indent=2))
print('NATIVE_SATCHEL_FUSE_OK',len(samples)/rate,flush=True)
