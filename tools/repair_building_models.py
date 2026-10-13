"""Convert authored FBX layouts to one socket coordinate system, preserving UVs.

Floors: top Y=0. Foundations: bottom Y=0, top Y=1. Walls: bottom Y=0,
length along X, center Z=0. Meshes are rebuilt from a saved raw export, so the
repair is idempotent. Original Rust containers and textures are never changed.
"""
import copy
import hashlib
import json
import math
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MODELS = ROOT / 'src/main/resources/assets/rustcraft/rust/models'
RAW = ROOT / 'asset-import/raw-models'
RAW.mkdir(parents=True, exist_ok=True)

def bounds(parts):
    v = [v for p in parts for v in p['vertices']]
    return [(min(row[i] for row in v), max(row[i] for row in v)) for i in range(3)]

def shift(parts, x=0, y=0, z=0):
    for part in parts:
        for v in part['vertices']:
            v[0] += x; v[1] += y; v[2] += z

def rotate(parts, angle):
    c, s = math.cos(angle), math.sin(angle)
    for part in parts:
        for v in part['vertices']:
            x,z,nx,nz=v[0],v[2],v[5],v[7]
            v[0]=c*x-s*z; v[2]=s*x+c*z
            v[5]=c*nx-s*nz; v[7]=s*nx+c*nz

def canonical_floor(parts, triangle):
    b=bounds(parts)
    shift(parts, -(b[0][0]+b[0][1])/2, -b[1][1], 0 if triangle else -(b[2][0]+b[2][1])/2)
    return parts

def clip_y(parts, minimum, maximum):
    """Clip source triangles with UV/normal interpolation, retaining texture scale."""
    def cut(poly, height, keep_above):
        result=[]
        for a,b in zip(poly,poly[1:]+poly[:1]):
            ain=a[1]>=height-1e-8 if keep_above else a[1]<=height+1e-8
            bin=b[1]>=height-1e-8 if keep_above else b[1]<=height+1e-8
            if ain:result.append(a)
            if ain != bin:
                t=(height-a[1])/(b[1]-a[1])
                result.append([a[i]+t*(b[i]-a[i]) for i in range(8)])
        return result
    for p in parts:
        new=[]
        for i in range(0,len(p['vertices']),3):
            poly=p['vertices'][i:i+3]
            poly=cut(cut(poly,minimum,True),maximum,False)
            for k in range(1,len(poly)-1):new.extend([list(poly[0]),list(poly[k]),list(poly[k+1])])
        p['vertices']=new
    return [p for p in parts if p['vertices']]

def original(name):return json.loads((RAW/f'{name}.json').read_text())['parts']

if '--refresh-raw' in sys.argv:
    assert all(json.loads(f.read_text()).get('coordinateSpace')!='rustcraft_socket_v2' for f in MODELS.glob('*.json')), 'Refresh requires fresh export + foundation assembly, not already repaired models'
for file in MODELS.glob('*.json'):
    raw=RAW/file.name
    if not raw.exists() or '--refresh-raw' in sys.argv:raw.write_bytes(file.read_bytes())

reports=[]
for file in sorted(MODELS.glob('*.json')):
    grade,kind=file.stem.split('_',1)
    triangle='triangle' in kind
    parts=copy.deepcopy(original(file.stem))
    if kind.startswith('foundation'):
        floor=canonical_floor(copy.deepcopy(original(f'{grade}_floor{"_triangle" if triangle else ""}')),triangle)
        shift(floor,y=1)
        if grade in ('twig','wood'):
            frame=[p for p in parts if not p.get('assembledSurface')]
            b=bounds(frame)
            # Authored frame top and floor underside meet at a common plane.
            floor_bottom=bounds(floor)[1][0]
            shift(frame,x=-(b[0][0]+b[0][1])/2,y=floor_bottom-b[1][1],z=0 if triangle else -(b[2][0]+b[2][1])/2)
            parts=clip_y(frame,0,1)+floor
        else:
            # The previous export translated an X-normal panel as an X-long wall.
            # Recover ONE source panel from its first rotated copy, then align it
            # and instantiate it at the polygon edges (not at quadrant centers).
            side=[p for p in parts if 'floor' not in p['name'].lower()]
            copies=3 if triangle else 4
            side=copy.deepcopy(side[:len(side)//copies])
            b=bounds(side)
            if b[2][1]-b[2][0] > b[0][1]-b[0][0]:rotate(side,-math.pi/2)
            b=bounds(side)
            shift(side,x=-(b[0][0]+b[0][1])/2,y=1-b[1][1],z=-(b[2][0]+b[2][1])/2)
            side=clip_y(side,0,1)
            h=3*math.sqrt(3)/2
            polygon=[(-1.5,0),(1.5,0),(0,h)] if triangle else [(-1.5,-1.5),(1.5,-1.5),(1.5,1.5),(-1.5,1.5)]
            assembled=[]
            for a,b in zip(polygon,polygon[1:]+polygon[:1]):
                panel=copy.deepcopy(side)
                rotate(panel,math.atan2(b[1]-a[1],b[0]-a[0]))
                shift(panel,x=(a[0]+b[0])/2,z=(a[1]+b[1])/2)
                assembled+=panel
            parts=assembled+floor
    elif kind.startswith('floor'):
        parts=canonical_floor(parts,triangle)
    else:
        b=bounds(parts)
        if b[2][1]-b[2][0]>b[0][1]-b[0][0]:rotate(parts,-math.pi/2)
        b=bounds(parts)
        shift(parts,x=-(b[0][0]+b[0][1])/2,y=-b[1][0],z=-(b[2][0]+b[2][1])/2)
    for part in parts:
        for v in part['vertices']:
            length=math.sqrt(sum(n*n for n in v[5:8])) or 1
            v[5:8]=[n/length for n in v[5:8]]
            v[:]=[round(x,6) for x in v]
    data={'coordinateSpace':'rustcraft_socket_v2','parts':parts}
    file.write_text(json.dumps(data,separators=(',',':')))
    reports.append({'model':file.name,'bounds':bounds(parts),'parts':len(parts)})
    print(file.name, bounds(parts),flush=True)

for name in ('provenance.json','model-provenance.json'):
    manifest=ROOT/'asset-import'/name
    entries=json.loads(manifest.read_text())
    for entry in entries:
        out=ROOT/entry['output']
        if out.parent==MODELS:
            entry['sha256']=hashlib.sha256(out.read_bytes()).hexdigest()
            entry['assembly']='Socket coordinates v2; authored offsets removed; foundation panels placed on actual polygon edges; original UVs retained; geometry clipped to 1m foundation height'
    manifest.write_text(json.dumps(entries,indent=2))
(ROOT/'asset-import/model-repair-report.json').write_text(json.dumps(reports,indent=2))
