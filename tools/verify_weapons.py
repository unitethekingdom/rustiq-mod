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
for key in ('ak','sar'):
    model=json.loads((assets/'rust/weapons'/f'{key}.json').read_text());nodes=model['nodes'];count=0
    assert all(-1<=n['parent']<i for i,n in enumerate(nodes)),key
    for state,clip in model['animations'].items():
        assert clip['duration']>0 and clip['frames']>=2
        for t in clip['tracks']:
            size=4 if t['property']=='q' else 3
            assert 0<=t['bone']<len(nodes) and len(t['values']) in (size,size*clip['frames']),(key,state,t['bone'])
            assert all(math.isfinite(v) for v in t['values'])
    assert len(model['animations'])==8 and any(p['name'].startswith('rust_arms') for p in model['parts'])
    for part in model['parts']:
        vertices=np.array(part['vertices']);weights=np.array(part['weights']);indices=np.array(part['boneIndices']);assert vertices.shape[1]==8
        assert len(vertices)==len(weights)==len(indices);assert np.max(abs(weights.sum(axis=1)-1))<.001
        assert len(part['triangles'])%3==0 and min(part['triangles'])>=0 and max(part['triangles'])<len(vertices)
        assert indices.min()>=0 and indices.max()<len(part['palette']);assert all(0<=b['bone']<len(nodes) and len(b['bind'])==16 for b in part['palette'])
        albedo=next(t for t in materials[part['material']]['textures'] if t['property'] in ('_MainTex','_BaseColorMap'));assert (assets/albedo['texture'].split(':',1)[1]).exists()
        count+=len(vertices)
        ranges=[]
        for state,time in [('idle',0),('ads',0),('fire',.1),('reload',2)]:
            world=pose(model,state,time);skin=np.array([world[b['bone']]@np.array(b['bind']).reshape(4,4,order='F') for b in part['palette']]);source=np.c_[vertices[:,:3],np.ones(len(vertices))];out=np.zeros((len(vertices),4))
            for i in range(4):out+=np.einsum('nij,nj->ni',skin[indices[:,i]],source)*weights[:,i,None]
            assert np.isfinite(out).all() and np.max(abs(out))<6,(key,part['name'],state,out.min(axis=0),out.max(axis=0))
            ranges.append((state,[round(v,3) for v in out[:,:3].min(axis=0)],[round(v,3) for v in out[:,:3].max(axis=0)]))
        print(key,part['name'],'POSED_BOUNDS',ranges,flush=True)
    for name in [f'{key}_fire_1',f'{key}_fire_2',f'{key}_fire_3',f'{key}_deploy',f'{key}_reload']:
        samples,rate=sf.read(assets/'sounds/weapons'/f'{name}.ogg');assert len(samples)>rate*.1 and np.max(abs(samples))>.01
    print('WEAPON_OK',key,count,'vertices, eight source clips, original arms, albedos and audible OGG',flush=True)
for manifest in ['weapon-provenance.json','weapon-media-provenance.json']:
    for entry in json.loads((ROOT/'asset-import'/manifest).read_text()):
        path=ROOT/entry['output'];assert hashlib.sha256(path.read_bytes()).hexdigest()==entry['sha256'],path
print('WEAPON_ASSETS_OK',flush=True)
