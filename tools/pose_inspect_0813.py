import json,numpy as np
from pathlib import Path
def posed(key,state):
 a=json.loads(Path(f'src/main/resources/assets/rustcraft/rust/weapons/{key}.json').read_text());ns=a['nodes'];clip=a['animations'][state];ts=[np.array(n['t']) for n in ns];qs=[np.array(n['q']) for n in ns];ss=[np.array(n['s']) for n in ns]
 for tr in clip['tracks']:
  v=tr['values'];size=4 if tr['property']=='q' else 3;v=v[-1] if isinstance(v[0],list) else v[-size:];{'t':ts,'q':qs,'s':ss}[tr['property']][tr['bone']]=np.array(v)
 ms=[]
 for i,n in enumerate(ns):
  x,y,z,w=qs[i]/np.linalg.norm(qs[i]);rot=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
  mat=np.eye(4);mat[:3,:3]=rot@np.diag(ss[i]);mat[:3,3]=ts[i];ms.append(mat if n['parent']<0 else ms[n['parent']]@mat)
 out=[]
 for p in a['parts']:
  skins=[ms[x['bone']]@np.array(x['bind']).reshape((4,4),order='F') for x in p['palette']];pts=[]
  for v,weights,ids in zip(p['vertices'],p['weights'],p['boneIndices']):pts.append(sum((skins[b]@np.array([*v[:3],1]))[:3]*weight for weight,b in zip(weights,ids)))
  out.append(np.array(pts))
 return a,out
if __name__=='__main__':
 a,pts=posed('rocket_launcher','ads');p=a['parts'][0];v=pts[0];parent=list(range(len(v)))
 def root(i):
  while parent[i]!=i:parent[i]=parent[parent[i]];i=parent[i]
  return i
 def join(a,b):parent[root(a)]=root(b)
 seen={}
 for i,c in enumerate(v):
  key=tuple(c.round(5))
  if key in seen:join(i,seen[key])
  else:seen[key]=i
 for t in np.array(p['triangles']).reshape((-1,3)):join(t[0],t[1]);join(t[1],t[2])
 groups={}
 for i in range(len(v)):groups.setdefault(root(i),[]).append(i)
 for g in sorted(groups.values(),key=len,reverse=True)[:30]:
  q=v[g];print(len(g),q.min(0).round(5),q.max(0).round(5))
