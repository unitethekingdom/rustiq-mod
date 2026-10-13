"""Validate every skinned part, sampled source clip, texture, audio and provenance."""
import json,hashlib,math
from pathlib import Path
import numpy as np
import soundfile as sf
ROOT=Path(__file__).resolve().parents[1];assets=ROOT/'src/main/resources/assets/rustcraft'
materials=json.loads((assets/'rust/weapon-materials.json').read_text())
def rotation(q):
    x,y,z,w=q
    return np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w),0],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w),0],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y),0],[0,0,0,1.]])
def pose(model,state,time):
    nodes=model['nodes'];ts=[n['t'][:] for n in nodes];qs=[n['q'][:] for n in nodes];ss=[n['s'][:] for n in nodes];clip=model['animations'][state]
    frame=min(int(time*clip['fps']),clip['frames']-1)
    for track in clip['tracks']:
        size=4 if track['property']=='q' else 3;values=track['values'];start=0 if len(values)==size else frame*size
        {'t':ts,'q':qs,'s':ss}[track['property']][track['bone']]=values[start:start+size]
    world=[]
    for i,n in enumerate(nodes):
        mat=rotation(qs[i]);mat[:3,:3]*=np.array(ss[i]);mat[:3,3]=ts[i]
        world.append(mat if n['parent']<0 else world[n['parent']]@mat)
    return world

m=json.loads((assets/'rust/weapons/rocket_launcher.json').read_text());w=pose(m,'ads',m['animations']['ads']['duration']);p=m['parts'][0];v=np.array(p['vertices']);wt=np.array(p['weights']);ix=np.array(p['boneIndices']);skin=np.array([w[b['bone']]@np.array(b['bind']).reshape(4,4,order='F') for b in p['palette']]);s=np.c_[v[:,:3],np.ones(len(v))];out=np.zeros((len(v),4))
for k in range(4):out+=np.einsum('nij,nj->ni',skin[ix[:,k]],s)*wt[:,k,None]
q=out[:,:3];print('BOUNDS',q.min(0),q.max(0));ids=np.where(q[:,1]>.11)[0];print('HIGH',q[ids][::max(1,len(ids)//35)].round(4).tolist());np.save(ROOT/'build/launcher-posed.npy',q)
