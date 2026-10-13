from pathlib import Path
R=Path(__file__).resolve().parents[1]
s=(R/'tools/export_donor_building_0827.py').read_text(encoding='utf8')
exec(s[:s.index('pieceNames=')],globals())
path='assets/prefabs/building core/wall.low/wall.low.wood.prefab'
row=next(r for r in data if r['path']==path and r['cls']=='MeshCollider')
boxes=collider_mesh(row,np.array(row['matrix']))
p=OUT/'wall.low.json';d=json.loads(p.read_text(encoding='utf8'));d['grades'][1]['sections'][0]['colliders']=boxes;p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
print('Native low wood wall collision',boxes,flush=True)
