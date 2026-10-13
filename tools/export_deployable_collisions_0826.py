from pathlib import Path
import json,numpy as np
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
for key,path in [('furnace','assets/prefabs/deployable/furnace/model/furnace_v3_col.fbx'),('furnace_large','assets/prefabs/deployable/furnace.large/model/furnace_t2_col.fbx')]:
 meshes=[]
 def walk(go,parent):
  cs=[c.component.read() for c in go.m_Component if c.component.path_id];t=next(c for c in cs if c.__class__.__name__=='Transform');M=parent@matrix(t)
  for c in cs:
   if c.__class__.__name__=='MeshFilter':
    m=c.m_Mesh.read();h=MeshHandler(m);h.process();v=np.array([(M@[*v[:3],1])[:3] for v in h.m_Vertices]);tris=np.array([t for sub in h.get_triangles() for t in sub]);print(key,m.m_Name,len(v),'bounds',v.min(0).tolist(),v.max(0).tolist(),flush=True);meshes.append((v,tris))
  for ch in t.m_Children:walk(ch.read().m_GameObject.read(),M)
 walk(roots[path].read(),np.eye(4))
 # Convex collider pieces are preserved separately; vertical rays keep the archways clear.
 boxes=[];step=.075
 if max(max(v.max(0)-v.min(0)) for v,t in meshes)>20:
  meshes=[(v*.01,t) for v,t in meshes]
 for v,ix in meshes:
  tri=v[ix];lo=v.min(0);hi=v.max(0)
  for x in np.arange(np.floor(lo[0]/step)*step,hi[0],step):
   for z in np.arange(np.floor(lo[2]/step)*step,hi[2],step):
    hits=[];vertical=[]
    for a,b,c in tri:
     den=(b[2]-c[2])*(a[0]-c[0])+(c[0]-b[0])*(a[2]-c[2])
     if abs(den)<1e-9:
      point=np.array([x+step/2,z+step/2]);a2=a[[0,2]];b2=b[[0,2]];c2=c[[0,2]]
      for u0,u1 in [(a2,b2),(b2,c2),(c2,a2)]:
       delta=u1-u0;q=np.clip(np.dot(point-u0,delta)/max(1e-15,np.dot(delta,delta)),0,1)
       if np.linalg.norm(point-u0-q*delta)<=step*.6:vertical.append((min(a[1],b[1],c[1]),max(a[1],b[1],c[1])));break
      continue
     u=((b[2]-c[2])*(x+step/2-c[0])+(c[0]-b[0])*(z+step/2-c[2]))/den;w=((c[2]-a[2])*(x+step/2-c[0])+(a[0]-c[0])*(z+step/2-c[2]))/den
     if u>=-1e-5 and w>=-1e-5 and u+w<=1.00001:hits.append(u*a[1]+w*b[1]+(1-u-w)*c[1])
    hits=sorted(set(round(y,5) for y in hits))
    for low,high in vertical:
     if high-low>.005:boxes.append([round(x,5),round(low,5),round(z,5),round(x+step,5),round(high,5),round(z+step,5)])
    if len(hits)%2:boxes.append([round(x,5),hits[-1]-.02,round(z,5),round(x+step,5),hits[-1]+.02,round(z+step,5)])
    for j in range(0,len(hits)-1,2):
     if hits[j+1]-hits[j]>.005:boxes.append([round(x,5),hits[j],round(z,5),round(x+step,5),hits[j+1],round(z+step,5)])
 print('COLLISION',key,len(boxes),'bounds',np.array(boxes).min(0).tolist(),np.array(boxes).max(0).tolist(),flush=True)
 (DEST/'rust'/f'{key}-collision.json').write_text(json.dumps({'source':path,'boxes':boxes},separators=(',',':')),encoding='utf8')
