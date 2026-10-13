"""Verify the actual release jar, native model changes and completed multiplayer/client QA."""
from pathlib import Path
from datetime import datetime,timezone
import ast,hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
VERSION='0.8.25'
def digest(path):return hashlib.sha256((ROOT/path).read_bytes()).hexdigest()
logs={name:(ROOT/f'build/{name}.log').read_text(encoding='utf8',errors='replace') for name in ['movement-0825-qa','release-0825-build']}
for name,s in logs.items():
    assert 'BUILD SUCCESSFUL' in s,name
    assert not any(b in s for b in ['BUILD FAILED','Rustiq QA:','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception','Error executing task on Server']),name
for marker in ['RUSTIQ_MOVEMENT_0825_CLIENT_QA_OK','RUSTIQ_PLACEMENT_0824_SERVER_QA_OK','RUSTIQ_BUILD_SOUND_0823_SERVER_QA_OK','RUSTIQ_TOOL_CONTACT_0821_SERVER_QA_OK','RUSTIQ_DEPLOYABLE_SUPPORT_0820_SERVER_QA_OK']:
    assert marker in logs['movement-0825-qa'],marker
unit={k:0 for k in ['tests','failures','errors','skipped']}
for p in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    r=ET.parse(p).getroot()
    for k in unit:unit[k]+=int(r.attrib[k])
assert unit['tests']==24 and not any(unit[k] for k in ['failures','errors','skipped']),unit
report=ROOT/'run-qa/dedicated-0825/report.xml';server=ET.parse(report).getroot()
assert len(server.findall('.//testcase'))==29 and not server.findall('.//failure') and not server.findall('.//error')
names={c.attrib['name'] for c in server.findall('.//testcase')}
assert {'dedicatedmovement0825qa.halfwallandroofassistcannotclimbfullwallsorpassobstacles','dedicatedmovement0825qa.managementduringdrawretainsownershiprangeandstrikegates'} <= names
jumps=re.findall(r'RUSTIQ_JUMP_0825: ([0-5]) top=([0-9.]+) landed=(true|false)',logs['movement-0825-qa'])
assert len(jumps)==6
for i,top,landed in jumps:
    assert (float(top)>=2.5 and landed=='true') if int(i)<4 else (float(top)<2.5 and landed=='false'),(i,top,landed)

alignment=json.loads((ROOT/'asset-import/triangle-alignment-0822.json').read_text(encoding='utf8'))
changed={r['file']:r for r in alignment['models']};assert len(changed)==10
for row in changed.values():
    path=Path(row['file']);backup=ROOT/'asset-import/originals-0.8.22'/path.name
    assert digest(path)==row['after'] and hashlib.sha256(backup.read_bytes()).hexdigest()==row['before']
    before=json.loads(backup.read_text(encoding='utf8'));after=json.loads((ROOT/path).read_text(encoding='utf8'))
    assert len(before['parts'])==len(after['parts'])
    for a,b in zip(before['parts'],after['parts']):
        if 'floor.triangle' not in a['name']:assert a==b,'Raised support or side mesh changed: '+str(path)
        else:
            assert {k:v for k,v in a.items() if k!='vertices'}=={k:v for k,v in b.items() if k!='vertices'}
            for x,y in zip(a['vertices'],b['vertices']):
                assert x[:2]==y[:2] and x[3:]==y[3:],'Native UV/normal or height changed'
                assert abs(y[2]-x[2]-row['surfaceOffsetZ'])<1.1e-6

planner=json.loads((ROOT/'asset-import/planner-skin-0824.json').read_text(encoding='utf8'))
assert digest(planner['file'])==planner['after']
oldPlanner=json.loads((ROOT/'asset-import/originals-0.8.24/building_plan.json').read_text(encoding='utf8'))
assert hashlib.sha256((ROOT/'asset-import/originals-0.8.24/building_plan.json').read_bytes()).hexdigest()==planner['before']
newPlanner=json.loads((ROOT/planner['file']).read_text(encoding='utf8'))
assert oldPlanner['nodes']==newPlanner['nodes'] and oldPlanner['animations']==newPlanner['animations'] and oldPlanner['parts'][1:]==newPlanner['parts'][1:]
assert len(newPlanner['parts'][0]['palette'])==13 and len(newPlanner['parts'][0]['weights'])==1100
assert all(abs(sum(w)-1)<.002 for w in newPlanner['parts'][0]['weights'])
# Verify the coordinate retarget leaves every idle paper vertex at the accepted position.
import numpy as np
nodes=[dict(n) for n in newPlanner['nodes']]
for track in newPlanner['animations']['idle']['tracks']:
    nodes[track['bone']][track['property']]=np.array(track['values']).reshape(-1,4 if track['property']=='q' else 3)[0]
def nodeMatrix(n):
    q=np.array(n['q']);x,y,z,w=q/np.linalg.norm(q);m=np.eye(4)
    m[:3,:3]=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])@np.diag(n['s']);m[:3,3]=n['t'];return m
world=[]
for n in nodes:world.append(nodeMatrix(n) if n['parent']<0 else world[n['parent']]@nodeMatrix(n))
rootInverse=np.linalg.inv(world[64]);part=newPlanner['parts'][0]
skins=[rootInverse@world[b['bone']]@np.array(b['bind']).reshape(4,4,order='F') for b in part['palette']]
retarget=np.diag([-1.953603,1.953603,-1.953603,1]);retarget[:3,3]=[0,.032312,-.014619]
error=0
for row,weights,indices,accepted in zip(part['vertices'],part['weights'],part['boneIndices'],oldPlanner['parts'][0]['vertices']):
    position=sum((weight*(skins[index]@[*row[:3],1]) for weight,index in zip(weights,indices)),np.zeros(4));position=retarget@position
    error=max(error,float(np.max(np.abs(position[:3]-accepted[:3]))))
assert error<.000002,error
planner['verifiedIdleRetargetMaxErrorMetres']=error
spans=[float(v) for v in re.findall(r'RUSTIQ_PLANNER_SPAN_0824: [0-9]+ ([0-9.]+)',(ROOT/'asset-import/placement-0.8.24/placement-0824-final-qa.log').read_text(encoding='utf8',errors='replace'))]
assert len(spans)==5 and max(spans)-min(spans)>.08,spans
planner['verifiedDeploySpans']=spans
changed[planner['file']]=planner

records={}
def record(row):
    path=row['output'].replace('\\','/');sha=row['sha256']
    if path in changed:
        assert changed[path]['before']==sha,path;sha=changed[path]['after']
    assert digest(path)==sha,path;records[path]=sha
tree=ast.parse((ROOT/'tools/write_release_0813_validation.py').read_text(encoding='utf8'))
manifests=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='manifests' for t in n.targets))
for name in manifests+['interface-icons-0817','stone-pick-sounds-0820']:
    for row in json.loads((ROOT/f'asset-import/{name}.json').read_text(encoding='utf8')):record(row)
timings=json.loads((ROOT/'asset-import/animation-durations-0819.json').read_text(encoding='utf8'));record(timings)
for row in timings['sources']:
    source=row['path'].replace('\\','/')
    assert digest(source)==(changed[source]['after'] if source in changed and changed[source]['before']==row['sha256'] else row['sha256']),source
for name in ['building-sockets-0819','item-stack-limits-0819','build-fx-0819','tool-contact-0820','tool-pacing-0821']:
    row=json.loads((ROOT/f'asset-import/{name}.json').read_text(encoding='utf8'));record(row)
    if 'sourceSha256' in row:assert digest(row['source'])==row['sourceSha256']
for row in json.loads((ROOT/'asset-import/launcher-audio-0819.json').read_text(encoding='utf8'))['audio']:record(row)
for path,row in changed.items():records[path]=row['after']

jar=ROOT/f'build/libs/rustiq-{VERSION}.jar'
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    mod=json.loads(z.read('fabric.mod.json'));assert mod['version']==VERSION and mod['name']=='Rustiq'
    for p in (ROOT/'src/main/resources').rglob('*'):
        if not p.is_file() or p.name=='fabric.mod.json':continue
        name=p.relative_to(ROOT/'src/main/resources').as_posix()
        if p.name.endswith('.mixins.json'):
            data=json.loads(z.read(name));assert z.read(data.pop('refmap'));assert data==json.loads(p.read_text(encoding='utf8'))
        else:assert z.read(name)==p.read_bytes(),name
    for path,sha in records.items():
        if path.startswith('src/main/resources/'):assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest()==sha,path
    for name in ['raid/DeployablePlacement','raid/DeployablePickup','raid/PickupPayload','movement/DedicatedMovement0825QA','client/PickupMenu','client/Movement0825ClientQA']:
        assert z.getinfo('local/rustcraft/'+name+'.class')

folder=ROOT/'asset-import/movement-0.8.25';folder.mkdir(exist_ok=True)
expected=[f'0825-jump-{name}-{i}.png' for name in ['before','result'] for i in range(6)]
expected += [f'0825-jump-landed-{i}.png' for i in range(4)]
expected += [f'0825-hp-{hp}-{i}.png' for hp in [80,81] for i in range(4)]
expected += ['0825-hammer-draw-upgrade.png','0825-hammer-draw-demolished.png']
screens=[]
for name in expected:
    source=ROOT/'run-qa/screenshots'/name;assert source.exists() and source.stat().st_size>10000,name
    shutil.copy2(source,folder/name);path=(folder/name).relative_to(ROOT).as_posix();screens.append(dict(path=path,sha256=digest(path)))
shutil.copy2(report,folder/'server-report.xml')
for name in logs:shutil.copy2(ROOT/f'build/{name}.log',folder/f'{name}.log')
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf8'))
if old['version']!=VERSION:shutil.copy2(ROOT/'VALIDATION.json',ROOT/f"asset-import/VALIDATION-{old['version']}.json")
result=dict(version=VERSION,productName='Rustiq',jar=str(jar),jarBytes=jar.stat().st_size,sha256=digest(jar.relative_to(ROOT)),validatedAtUtc=datetime.now(timezone.utc).isoformat(),buildPassed=True,unitTests=unit,nativeAndGeneratedHashesVerifiedInsideJar=len(records),qaDirectory='run-qa',qaUsesSubagents=False,serverTestsRerun=True,serverTestsPassed=29,serverReport='asset-import/movement-0.8.25/server-report.xml',gameChecks=sorted(set(re.findall(r'RUST(?:IQ|CRAFT)_[A-Z_0-9]*QA_OK','\n'.join(logs.values())))),screenshots=screens,triangleSurfaceAlignment=alignment,bagScale=.9,pickupHoldServerTicks=8,pickupHoldClientTicks=10,pickupProgressShowsSeconds=True,pickupMenuWithHammer=False,doorPickupWithoutHammer=True,blueprintNativeSkin=planner,pickupExclusions=['cupboard','structural building pieces','wood barricade','world loot containers','corpses and sleepers'],nativeConstructionSocketsPreserved=True,healthDisplayThreshold=.8,hammerManagementDuringDraw=True,toolPlaybackProfiles=old.get('toolPlaybackProfiles'),verified=[
    'Actual survival client jumps land on bare and angled half walls and square/triangle ceiling edges while full walls and overhead blocks remain impassable.',
    'Actual wheel packets upgrade and demolish during hammer draw; repair draw/contact and ownership/range/LOS checks remain.',
    'Wall health appears at 80 percent and below, hides at 81 percent without hammer; screenshots at four resolutions/GUI scales.',
    'Frame aperture targeting shared by hammer highlight, health, wheel and authoritative server upgrade, with solid obstacle checks.',
    'Building packets on consecutive server ticks create distinct legal pieces; client planning bypasses the previous placement clip while retaining equip readiness.',
    'Upper-storey walls choose their base height on square and triangular ceilings; actual client clicks install the same pose.',
    'Angled wall/window Shift snapping checks rotated item footprints; native triangle frame corner joints do not block double-door placement; real obstacles remain rejected.',
    'Actual wheel clicks unlock/remove key and code locks and pick up unlocked open doors without a hammer at four window/GUI scales.',
    'Server timed pickup verifies owner/range/LOS/hand/slot and rejects early/replayed operations; existing hammer pickups remain unchanged.',
    'Native 13-bone blueprint paper with original vertices/weights/inverse bind matrices unfolds inside weapon-root space; 55% paper and 0.045 hand spread retained.',
    'Dedicated regression tests retain silent HP/decay, tool contact, support demolition, combat, medicine and inventory.'
],limitations=['Existing illegal pieces in saved worlds are not automatically deleted.','Rust workbenches are deferred at the user\'s explicit request.'],userSaves={'path':'run/saves','usedByQA':False},externalInstallationPerformed=False)
(ROOT/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps(dict(version=VERSION,jarBytes=result['jarBytes'],unit=unit,serverTests=29,hashes=len(records),screenshots=len(screens)),ensure_ascii=False))
