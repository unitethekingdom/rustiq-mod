"""Project the actual skinned archery meshes to inspect camera candidates."""
import json,math
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]
exec(Path(__file__).with_name('verify_weapons.py').read_text().split("for key in ('ak','sar'):")[0])
def skinned(m,state,time):
 world=pose(m,state,time);parts=[]
 for p in m['parts']:
  v=np.array(p['vertices']);w=np.array(p['weights']);ix=np.array(p['boneIndices']);pal=p['palette']
  skin=np.array([world[b['bone']]@np.array(b['bind']).reshape(4,4,order='F') for b in pal]);source=np.c_[v[:,:3],np.ones(len(v))];out=np.zeros((len(v),4))
  for i in range(4):out+=np.einsum('nij,nj->ni',skin[ix[:,i]],source)*w[:,i,None]
  if p['name'].startswith('rust_arms'):
   proximal=np.array([m['nodes'][b['bone']]['name'].endswith(('upperarm','clavicle')) for b in pal]);strength=(proximal[ix]*w).sum(axis=1);out[:,2]-=.65*strength;out[:,1]-=.35*strength
  parts.append((p['name'],out[:,:3],np.array(p['triangles']).reshape(-1,3)))
 return world,parts
def project(parts,eye,target,name):
 d=(target-eye);d/=np.linalg.norm(d);right=np.cross([0,1,0],d);right/=np.linalg.norm(right);up=np.cross(d,right);R=np.array([right,up,d]);polys=[]
 for key,v,tris in parts:
  q=(v-eye)@R.T;screen=q[:,:2]/np.maximum(q[:,2,None],.001)*460;screen[:,0]+=640;screen[:,1]=360-screen[:,1]
  for tr in tris:
   if q[tr,2].min()<.02:continue
   norm=np.cross(v[tr[1]]-v[tr[0]],v[tr[2]]-v[tr[0]]);brightness=.45+.35*abs(norm[1]/(np.linalg.norm(norm)+1e-9));base=np.array([200,190,180]) if key.startswith('rust_arms') else np.array([80,48,23])
   polys.append((q[tr,2].mean(),screen[tr].reshape(-1).tolist(),tuple((base*brightness).astype(int))))
 im=Image.new('RGB',(1280,720),(150,185,235));draw=ImageDraw.Draw(im)
 for z,points,color in sorted(polys,key=lambda t:-t[0]):draw.polygon(points,fill=color)
 draw.line((630,360,650,360),fill='red');draw.line((640,350,640,370),fill='red');draw.text((10,10),name,fill='black');im.save(ROOT/'build'/f'archery-projection-{name}.png')
m=json.loads((assets/'rust/weapons/bow.json').read_text());world,parts=skinned(m,'drawn',0);socket=world[2];tip=(socket@np.array([-.0002792,.001615,.5048447,1]))[:3]
arrow=json.loads((assets/'rust/addons/equipped_arrow_nofletching.json').read_text())
for p in arrow['parts']:
 v=np.array(p['vertices']);coords=(np.c_[v[:,:3],np.ones(len(v))]@socket.T)[:,:3];parts.append(('arrow',coords,np.arange(len(v)).reshape(-1,3)))
for i,(y,z) in enumerate([(.025,-.005),(.025,.08),(.01,.08),(-.025,.05)]):
 eye=np.array([tip[0]-socket[0,2]*(tip[2]-z)/socket[2,2],y,z]);project(parts,eye,tip,f'bow-{i}')
print('TIP',tip)
