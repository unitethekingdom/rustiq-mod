from pathlib import Path
import json,copy
exec(Path(__file__).with_name('export_expansion_assets.py').read_text(encoding='utf-8').split('for key,(modelpath')[0])
path=P+'beancan grenade/model/v_beancan_grenade.fbx';prefix=P+'beancan grenade/model/v_beancan_grenade@';nodes,rs,ids,ws=tree(path)
clipsrc=[(p,o) for p,o in env.container.items() if o.type.name=='AnimationClip' and p.startswith(prefix)]
for p in sorted(set(p for p,o in clipsrc)):merge_nodes(nodes,tree(p)[0])
parts=[];mid='-6881590457246829504'
for node,r,mp,sk in rs:
 mesh=mp.read();h=MeshHandler(mesh);h.process()
 palette=[{'bone':ids[b.path_id],'bind':mat(mesh.m_BindPose[i])} for i,b in enumerate(r.m_Bones)] if sk else [{'bone':node,'bind':list(np.eye(4).T.flatten())}]
 for tris in h.get_triangles():parts.append({'name':mesh.m_Name,'material':mid,'vertices':[[*v[:3],*h.m_UV0[i][:2],*h.m_Normals[i][:3]] for i,v in enumerate(h.m_Vertices)],'weights':[list(w)+[0]*(4-len(w)) for w in (h.m_BoneWeights or [[1,0,0,0]]*len(h.m_Vertices))],'boneIndices':[list(v)+[0]*(4-len(v)) for v in (h.m_BoneIndices or [[0,0,0,0]]*len(h.m_Vertices))],'palette':palette,'triangles':[i for tri in tris for i in tri]})
names={n['name']:i for i,n in enumerate(nodes)}
for arm in copy.deepcopy(native['parts']):
 for b in arm['palette']:b['bone']=names[b['name']]
 parts.append(arm)
clips={};events={}
for p,o in clipsrc:
 data=o.read_typetree();state={'pull_and_throw':'fire','admire':'inspect'}.get(data['m_Name'],data['m_Name']);clips[state]=clip_tracks(data,nodes);events[state]=data.get('m_Events',[])
print('CLIPS',list(clips),flush=True);assert 'idle' in clips and 'deploy' in clips and 'fire' in clips
out=DEST/'rust/weapons/beancan.json';out.write_text(json.dumps({'nodes':nodes,'parts':parts,'animations':clips,'source':path,'armsSource':native['source']},separators=(',',':')),encoding='utf-8');record(out,path)
(ROOT/'asset-import/beancan-view-0812-provenance.json').write_text(json.dumps(provenance,indent=2),encoding='utf-8');(ROOT/'asset-import/beancan-view-events-0812.json').write_text(json.dumps(events,indent=2),encoding='utf-8');print('BEANCAN_VIEW_OK',flush=True)
