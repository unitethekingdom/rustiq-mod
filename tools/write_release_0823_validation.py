"""Verify the actual release jar, native model changes and completed multiplayer/client QA."""
from pathlib import Path
from datetime import datetime,timezone
import ast,hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
VERSION='0.8.23'
def digest(path):return hashlib.sha256((ROOT/path).read_bytes()).hexdigest()
logs={name:(ROOT/f'build/{name}.log').read_text(encoding='utf8',errors='replace') for name in ['placement-0823-final-qa','release-0823-build']}
for name,s in logs.items():
    assert 'BUILD SUCCESSFUL' in s,name
    assert not any(b in s for b in ['BUILD FAILED','Rustiq QA:','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception','Error executing task on Server']),name
for marker in ['RUSTIQ_PLACEMENT_0823_CLIENT_QA_OK','RUSTIQ_PLACEMENT_0823_SERVER_QA_OK','RUSTIQ_BUILD_SOUND_0823_SERVER_QA_OK','RUSTIQ_TOOL_CONTACT_0821_SERVER_QA_OK','RUSTIQ_DEPLOYABLE_SUPPORT_0820_SERVER_QA_OK']:
    assert marker in logs['placement-0823-final-qa'],marker
unit={k:0 for k in ['tests','failures','errors','skipped']}
for p in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    r=ET.parse(p).getroot()
    for k in unit:unit[k]+=int(r.attrib[k])
assert unit['tests']==24 and not any(unit[k] for k in ['failures','errors','skipped']),unit
report=ROOT/'run-qa/dedicated-0823/report.xml';server=ET.parse(report).getroot()
assert len(server.findall('.//testcase'))==21 and not server.findall('.//failure') and not server.findall('.//error')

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
for row in timings['sources']:assert digest(row['path'])==row['sha256']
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
    for name in ['raid/DeployablePlacement','raid/DeployablePickup','raid/PickupPayload','build/DedicatedPlacement0823QA','client/PickupMenu','client/Placement0823ClientQA']:
        assert z.getinfo('local/rustcraft/'+name+'.class')

folder=ROOT/'asset-import/placement-0.8.23';folder.mkdir(exist_ok=True)
expected=['0823-'+s+'.png' for s in ['square-triangle-free-edge','two-occupied-free-edge','triangle-ceiling-opposite','half-wall-ceiling-opposite','door-open-over-bag','door-close-over-bag']]
expected += [f'0823-{s}-{i}.png' for s in ['placed','pickup-progress','pickup-complete'] for i in range(4)]
screens=[]
for name in expected:
    source=ROOT/'run-qa/screenshots'/name;assert source.exists() and source.stat().st_size>10000,name
    shutil.copy2(source,folder/name);path=(folder/name).relative_to(ROOT).as_posix();screens.append(dict(path=path,sha256=digest(path)))
shutil.copy2(report,folder/'server-report.xml')
for name in logs:shutil.copy2(ROOT/f'build/{name}.log',folder/f'{name}.log')
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf8'))
if old['version']!=VERSION:shutil.copy2(ROOT/'VALIDATION.json',ROOT/f"asset-import/VALIDATION-{old['version']}.json")
result=dict(version=VERSION,productName='Rustiq',jar=str(jar),jarBytes=jar.stat().st_size,sha256=digest(jar.relative_to(ROOT)),validatedAtUtc=datetime.now(timezone.utc).isoformat(),buildPassed=True,unitTests=unit,nativeAndGeneratedHashesVerifiedInsideJar=len(records),qaDirectory='run-qa',qaUsesSubagents=False,serverTestsRerun=True,serverTestsPassed=21,serverReport='asset-import/placement-0.8.23/server-report.xml',gameChecks=sorted(set(re.findall(r'RUST(?:IQ|CRAFT)_[A-Z_0-9]*QA_OK','\n'.join(logs.values())))),screenshots=screens,triangleSurfaceAlignment=alignment,bagScale=.9,pickupHoldServerTicks=8,pickupHoldClientTicks=10,pickupProgressShowsSeconds=True,pickupMenuWithHammer=False,pickupExclusions=['cupboard','structural building pieces','wood barricade','world loot containers','corpses and sleepers'],nativeConstructionSocketsPreserved=True,toolPlaybackProfiles=old.get('toolPlaybackProfiles'),verified=[
    'Occupied and overlapping sockets are skipped in favour of the nearest valid complete native edge, preserving square/triangle coordinates.',
    'Adjacent full and half walls are considered when a ray hits the roof; an occupied side does not hide the opposite triangle ceiling socket.',
    'All neighbouring foundations checked for narrow gaps and partial-edge contact; offset/rotated/buried walls rejected by full native poses.',
    'Real client construction packets install the same preview pose, with captures before and after placement.',
    'Server door packets open and close over bags/boxes, retaining lock/LOS/range checks and solid block collision.',
    'Native white pickup progress circle and time remaining captured at four window/GUI scales; actual direct pickup returns one item without a menu.',
    'Construction health restoration and door decay/damage send no construction sound packets; dedicated sound monitor proves upgrade sounds still play.',
    'Dedicated regression tests retain timed/replay-safe pickup, cupboards and walls exclusion, combat, movement, medicine, inventory, tool contact and support demolition.'
],limitations=['Existing illegal pieces in saved worlds are not automatically deleted.','Rust workbenches are deferred at the user\'s explicit request.'],userSaves={'path':'run/saves','usedByQA':False},externalInstallationPerformed=False)
(ROOT/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps(dict(version=VERSION,jarBytes=result['jarBytes'],unit=unit,serverTests=21,hashes=len(records),screenshots=len(screens)),ensure_ascii=False))
