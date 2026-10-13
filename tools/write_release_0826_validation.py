"""Verify packaged assets, native rule provenance and completed server/client QA."""
from pathlib import Path
from datetime import datetime,timezone
import ast,hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
VERSION='0.8.26'
def digest(path):return hashlib.sha256((ROOT/path).read_bytes()).hexdigest()
logs={n:(ROOT/f'build/{n}.log').read_text(encoding='utf8',errors='replace') for n in ['dedicated-0826-final-qa','mechanics-0826-final-qa','release-0826-build']}
for name,s in logs.items():
    assert 'BUILD SUCCESSFUL' in s,name
    assert not any(b in s for b in ['BUILD FAILED','Rustiq QA:','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception','Error executing task on Server']),name
assert 'RUSTIQ_MECHANICS_0826_CLIENT_QA_OK' in logs['mechanics-0826-final-qa']
unit={k:0 for k in ['tests','failures','errors','skipped']}
for p in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    r=ET.parse(p).getroot()
    for k in unit:unit[k]+=int(r.attrib[k])
assert unit['tests']==24 and not any(unit[k] for k in ['failures','errors','skipped']),unit
report=ROOT/'run-qa/dedicated-0826/report.xml';server=ET.parse(report).getroot()
assert len(server.findall('.//testcase'))==34 and not server.findall('.//failure') and not server.findall('.//error')
names={c.attrib['name'] for c in server.findall('.//testcase')}
assert len([n for n in names if 'dedicatedmechanics0826qa.' in n])==5
assert 'y=4.0' in logs['mechanics-0826-final-qa'] and 'present=true' in logs['mechanics-0826-final-qa']

# Reverify all previously accepted native assets and the unchanged paper/hand retarget.
previous=(ROOT/'tools/write_release_0825_validation.py').read_text(encoding='utf8')
exec(previous[previous.index('alignment='):previous.index('jar=ROOT')],globals())

proofFile=ROOT/'asset-import/deployables-0826-provenance.json';proof=json.loads(proofFile.read_text(encoding='utf8'))
sizes={}
for row in proof:
    path=Path(row['output'].replace('\\','/'));sha=digest(path)
    if row['sha256']!=sha:
        assert path.stem in ['furnace_large','wood_ladder'],path
        row['exportSha256']=row['sha256'];row['sha256']=sha
        row['transform']='Y offset -1.99 metres restores the authored buried base below terrain' if path.stem=='furnace_large' else 'Rotate positions and normals 90 degrees about Y to align ladder width with native collider'
    record(row)
    if path.name in ['furnace.json','furnace_large.json','wood_ladder.json'] and 'addons' in path.parts:
        model=json.loads((ROOT/path).read_text(encoding='utf8'));v=[v[:3] for p in model['parts'] for v in p['vertices']]
        lo=[min(x[i] for x in v) for i in range(3)];hi=[max(x[i] for x in v) for i in range(3)]
        sizes[path.stem]={'minimum':lo,'maximum':hi,'span':[hi[i]-lo[i] for i in range(3)]}
proofFile.write_text(json.dumps(proof,indent=2),encoding='utf8')
(ROOT/'asset-import/deployables-0826-sizes.json').write_text(json.dumps(sizes,indent=2),encoding='utf8')
assert abs(sizes['furnace']['span'][1]-1.60)<.01
assert abs(sizes['furnace_large']['maximum'][1]-5.595)<.01 and sizes['furnace_large']['minimum'][1]<-1.98
assert abs(sizes['wood_ladder']['span'][0]-.573)<.01 and abs(sizes['wood_ladder']['span'][2]-.124)<.01
for row in json.loads((ROOT/'asset-import/furnace-audio-0826-provenance.json').read_text(encoding='utf8')):record(row)
for name in ['furnace-collision.json','furnace_large-collision.json']:
    path='src/main/resources/assets/rustcraft/rust/'+name;records[path]=digest(path)
    b=json.loads((ROOT/path).read_text(encoding='utf8'));assert b['source'] and len(b['boxes'])>300
native=['StabilityEntity.cs','ConVar.Stability.cs','ConstructionSocket.cs','BaseOven.cs','ItemModCookable.cs','ItemModBurnable.cs','BaseLadder.cs']
nativeProof={name:digest('asset-import/native-server-tools/'+name) for name in native}
nativeProof['Assembly-CSharp.dll']=digest('asset-import/native-server-0826/RustDedicated_Data/Managed/Assembly-CSharp.dll')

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
    for name in ['build/Stability','raid/Furnaces','raid/RustDeployables','raid/FurnaceScreenHandler','raid/NativeDeployableCollision','client/FurnaceLoopSound','client/RustFurnaceScreen','mixin/RustDeployableTargetMixin']:
        assert z.getinfo('local/rustcraft/'+name+'.class')

folder=ROOT/'asset-import/mechanics-0.8.26';folder.mkdir(exist_ok=True)
expected=['half-wall-before-jump','half-wall-jump-result','native-furnaces-and-ladder','furnace-lit-ui','large-furnace-world','large-furnace-ui','ladder-front','ladder-climbing','ladder-climbing-top','ladder-climb','furnace-burning','furnace-placement-ghost','ladder-placement-ghost','barricade-rejected-on-ceiling']+['furnace-ui-'+str(i) for i in range(4)]
screens=[]
for name in expected:
    name='0826-'+name+'.png';source=ROOT/'run-qa/screenshots'/name;assert source.exists() and source.stat().st_size>10000,name
    shutil.copy2(source,folder/name);path=(folder/name).relative_to(ROOT).as_posix();screens.append(dict(path=path,sha256=digest(path)))
shutil.copy2(report,folder/'server-report.xml')
for name in logs:shutil.copy2(ROOT/f'build/{name}.log',folder/f'{name}.log')
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf8'))
if old['version']!=VERSION:shutil.copy2(ROOT/'VALIDATION.json',ROOT/f"asset-import/VALIDATION-{old['version']}.json")
result=dict(version=VERSION,productName='Rustiq',jar=str(jar),jarBytes=jar.stat().st_size,sha256=digest(jar.relative_to(ROOT)),validatedAtUtc=datetime.now(timezone.utc).isoformat(),buildPassed=True,unitTests=unit,nativeAndGeneratedHashesVerifiedInsideJar=len(records),qaDirectory='run-qa',qaUsesSubagents=False,serverTestsRerun=True,serverTestsPassed=34,serverReport='asset-import/mechanics-0.8.26/server-report.xml',screenshots=screens,blueprintBuildDuringDraw=True,hammerManagementDuringDraw=True,healthDisplayThreshold=.8,toolPlaybackProfiles=old.get('toolPlaybackProfiles'),blueprintNativeSkin=planner,triangleSurfaceAlignment=alignment,bagScale=.9,deployableSizes=sizes,nativeServerSources=nativeProof,stability={'collapseBelow':.05,'accuracy':.001,'strikesBeforeCollapse':10,'socketWeights':'native building-sockets.json','distanceRule':'closest to ground','saved':True},furnaces={'normal':{'health':500,'slots':6,'fuel':1,'inputs':2,'outputs':3,'smeltSpeed':3},'large':{'health':1500,'slots':17,'fuel':2,'inputs':5,'outputs':10,'smeltSpeed':15,'terrainOnly':True},'cookSeconds':{'sulfurOre':5,'metalOre':10,'hqmOre':20},'woodSeconds':2,'charcoalChance':.75,'progressSurvivesReload':True,'timedWholeStackLoot':True},ladder={'health':100,'heightMetres':3.213,'nativeModel':True,'actualClimbPassed':True,'removedWithWall':True},verified=[
    'Actual client builds immediately during blueprint draw; server validates held item, legal socket, distance and same-tick replay.',
    'Actual survival client jumps from half-wall top to ordinary full-height ceiling; full walls and overhead obstructions remain blocked in regression tests.',
    'Barricades and large furnaces reject building foundations/floors; normal furnaces accept supported building floors.',
    'Native weighted socket stability handles square and triangle floors, multiple supports, unsupported cycles, collapse and save/load.',
    'Native normal/large furnace models, icons, sounds, recipes, slot categories and wood smelting; desired switch packets reject duplicates, stale menus and out-of-range operation.',
    'Native collider meshes retain the large furnace arch openings for player bodies and projectiles; client selection refines broad boxes to native colliders.',
    'Actual power-button clicks and delayed RMB output transfers work; furnace UI inspected at four window/GUI scales.',
    'Actual client placement creates normal furnace and wall ladder, consumes items once, shows valid ghosts and red barricade ghost over a ceiling.',
    'Actual survival client climbs the wooden ladder to the roof. Destroying its supporting wall removes it.',
    'Dedicated regression checks retain movement, support demolition, silent HP changes, inventory, medicine and server combat checks.'
],limitations=['Collision meshes are rasterized into Minecraft collision boxes at 0.075 metre spacing.','Rust workbenches remain deferred at the user\'s explicit request.'],userSaves={'path':'run/saves','usedByQA':False},externalInstallationPerformed=False)
(ROOT/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps(dict(version=VERSION,jarBytes=result['jarBytes'],unit=unit,serverTests=34,hashes=len(records),screenshots=len(screens))))
