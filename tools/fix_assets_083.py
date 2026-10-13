"""Small, repeatable adaptations of local Rust assets for the reported defects."""
import copy,json,hashlib,shutil
import numpy as np
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1];A=ROOT/'src/main/resources/assets/rustcraft';C=ROOT/'asset-import'
def write(p,d):p.write_text(json.dumps(d,separators=(',',':'),ensure_ascii=False),encoding='utf-8')
def backup(p):
 out=C/'originals-0.8.2'/p.relative_to(A);out.parent.mkdir(parents=True,exist_ok=True)
 if not out.exists():shutil.copyfile(p,out)
source=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/items/lowgradefuel.png')
p=A/'textures/item/low_grade_fuel.png';backup(p);shutil.copyfile(source,p)
for lang,labels in [('ru_ru',['Ракетница','Ракета','Взрывчатка с таймером (C4)','Сумка с зарядом','Шкаф']),('en_us',['Rocket Launcher','Rocket','Timed Explosive Charge','Satchel Charge','Tool Cupboard'])]:
 p=A/'lang'/f'{lang}.json';d=json.loads(p.read_text(encoding='utf-8'));d.update({'item.rustcraft.'+k:v for k,v in zip(['rocket_launcher','rocket','c4','satchel','cupboard'],labels)});write(p,d)
for suffix in ['','_triangle']:
 p=A/'rust/models'/f'twig_foundation{suffix}.json';backup(p);d=json.loads((C/'originals-0.8.2'/p.relative_to(A)).read_text())
 target=max(v[1] for part in d['parts'] for v in part['vertices']);posts=0
 for part in d['parts']:
  if 'floor' in part['name'].lower():continue
  # Keep rails and braces untouched. Separate the authored disconnected logs
  # by their shared positions and extend only the four (triangle: three) posts.
  keys=[tuple(np.round(v[:3],5)) for v in part['vertices']];parent={k:k for k in keys}
  def find(k):
   while parent[k]!=k:parent[k]=parent[parent[k]];k=parent[k]
   return k
  for i in range(0,len(keys),3):
   root=find(keys[i]);parent[find(keys[i+1])]=root;parent[find(keys[i+2])]=root
  groups={}
  for i,k in enumerate(keys):groups.setdefault(find(k),[]).append(i)
  for inds in groups.values():
   vs=np.array([part['vertices'][i][:3] for i in inds]);lo=vs.min(0);hi=vs.max(0)
   if hi[0]-lo[0]>.4 or hi[2]-lo[2]>.4 or hi[1]-lo[1]<.6:continue
   posts+=1;top=hi[1]
   for i in inds:
    v=part['vertices'][i];v[1]=round(v[1]*target/top,6);n=[v[5],v[6]*top/target,v[7]];length=sum(x*x for x in n)**.5;v[5:8]=[x/length for x in n]
 assert posts==(3 if suffix else 4)
 d['supportsRaised083']='Only vertical corner posts';write(p,d)
 original=json.loads((C/'originals-0.8.2'/p.relative_to(A)).read_text())
 assert [part for part in original['parts'] if 'floor' in part['name'].lower()]==[part for part in d['parts'] if 'floor' in part['name'].lower()]
for grade in ['wood','metal','armored']:
 for side in ['l','r']:
  p=A/'rust/addons'/f'double_door_{grade}_{side}.json';backup(p);d=json.loads(p.read_text())
  if not d.get('facingCorrected083'):
   for part in d['parts']:
    if 'handle' in part['name'].lower():continue
    for v in part['vertices']:v[0]=-v[0];v[5]=-v[5]
    for i in range(0,len(part['vertices']),3):part['vertices'][i+1],part['vertices'][i+2]=part['vertices'][i+2],part['vertices'][i+1]
   d['facingCorrected083']=True;write(p,d)
for manifest in ['provenance.json','native-additions-provenance.json','addon-provenance.json','rust-component-provenance.json']:
 p=C/manifest;rows=json.loads(p.read_text())
 for row in rows:
  path=ROOT/row['output'];row['sha256']=hashlib.sha256(path.read_bytes()).hexdigest()
  if path==A/'textures/item/low_grade_fuel.png':row['source']=str(source)
  if 'twig_foundation' in path.name:row['adaptation']='Only vertical corner posts raised to floor top; floor, rails and braces unchanged; feet retained at ground level'
  if path.name.startswith('double_door_'):row['adaptation']='Native leaf facing corrected in socket coordinates; handles stay at the meeting stile'
 write(p,rows)
print('FIX_ASSETS_083_OK: native yellow fuel jar, raid translations, twig supports with unchanged floors, door leaf facing')
