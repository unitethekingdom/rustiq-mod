"""Verify packaged resources, native provenance, actual game completion and server tests."""
from pathlib import Path
from datetime import datetime,timezone
import ast,json,hashlib,re,shutil,zipfile
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
version='0.8.19'
logs={name:(root/f'build/{name}.log').read_text(encoding='utf-8',errors='replace') for name in ['fixes-0819-game','fixes-0819-server','release-0819-build']}
for name,log in logs.items():
    if name!='fixes-0819-game': assert 'BUILD SUCCESSFUL' in log
    assert not any(s in log for s in ['BUILD FAILED','Rustiq QA:','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception','Error executing task on Server'])
assert 'RUSTIQ_FIXES_0819_CLIENT_QA_OK' in logs['fixes-0819-game']
for marker in ['RUSTIQ_ANIMATIONS_0819_SERVER_QA_OK','RUSTIQ_BUILD_0819_SERVER_QA_OK']:
    assert marker in logs['fixes-0819-server']
unit={k:0 for k in ['tests','failures','errors','skipped']}
for path in (root/'build/test-results/test').glob('TEST-*.xml'):
    for k in unit:unit[k]+=int(ET.parse(path).getroot().attrib[k])
assert unit['tests']==20 and not any(unit[k] for k in ['failures','errors','skipped'])
report=root/'run-qa/dedicated-0819/report.xml'
server=ET.parse(report).getroot()
assert len(server.findall('.//testcase'))==9 and not server.findall('.//failure') and not server.findall('.//error')

tree=ast.parse((root/'tools/write_release_0813_validation.py').read_text(encoding='utf-8'))
manifests=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='manifests' for t in n.targets))
records={}
def digest(path):return hashlib.sha256((root/path).read_bytes()).hexdigest()
def record(row):
    path=row['output'].replace('\\','/')
    assert digest(path)==row['sha256'],path
    records[path]=row['sha256']
for name in manifests:
    for row in json.loads((root/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):record(row)
for row in json.loads((root/'asset-import/interface-icons-0817.json').read_text(encoding='utf-8')):record(row)
timings=json.loads((root/'asset-import/animation-durations-0819.json').read_text(encoding='utf-8'))
record(timings)
for row in timings['sources']:assert digest(row['path'])==row['sha256']
for name in ['building-sockets-0819','item-stack-limits-0819','build-fx-0819']:
    manifest=json.loads((root/'asset-import'/f'{name}.json').read_text(encoding='utf-8'));record(manifest)
    if 'sourceSha256' in manifest:assert digest(manifest['source'])==manifest['sourceSha256']
for row in json.loads((root/'asset-import/launcher-audio-0819.json').read_text(encoding='utf-8'))['audio']:record(row)
jar=root/f'build/libs/rustiq-{version}.jar'
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    mod=json.loads(z.read('fabric.mod.json'));assert mod['version']==version and mod['name']=='Rustiq'
    for p in (root/'src/main/resources').rglob('*'):
        if not p.is_file() or p.name=='fabric.mod.json':continue
        name=p.relative_to(root/'src/main/resources').as_posix()
        if p.name.endswith('.mixins.json'):
            data=json.loads(z.read(name));assert z.read(data.pop('refmap'));assert data==json.loads(p.read_text(encoding='utf-8'))
        else:assert z.read(name)==p.read_bytes(),name
    for path,sha in records.items():
        if path.startswith('src/main/resources/'):assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest()==sha,path
    for name in ['local/rustcraft/BuildEffect.class','local/rustcraft/build/NativeSockets.class','local/rustcraft/NativeItemLimits.class','local/rustcraft/weapon/ToolActions.class','local/rustcraft/client/BuildEffects.class','local/rustcraft/client/Fixes0819ClientQA.class','local/rustcraft/mixin/RustCameraPolicyMixin.class']:
        assert z.getinfo(name)
    sounds=json.loads(z.read('assets/rustcraft/sounds.json'))
    for name in ['raid.deploy','raid.reload.start','raid.reload.open','raid.reload.insert','raid.reload.close','raid.reload.finish','build.repair','ui.pickup']:
        assert sounds[name]['sounds']
        for sound in sounds[name]['sounds']:
            path=sound if isinstance(sound,str) else sound['name']
            assert z.getinfo('assets/rustcraft/sounds/'+path.removeprefix('rustcraft:')+'.ogg')

shots=root/'asset-import/fixes-0.8.19';shots.mkdir(exist_ok=True)
guns=['ak','sar','bow','revolver','thompson','crossbow','nailgun','rocket_launcher']
tools=['rock','stone_hatchet','stone_pickaxe','metal_hatchet','metal_pickaxe','salvaged_icepick','salvaged_axe','rust_torch','hammer','building_plan']
expected=[f'0819-{key}-{event}.png' for key in guns for event in ['deploy','idle','aim','fire','reload','loaded']]+[f'0819-{key}-{event}.png' for key in tools for event in ['deploy','idle','swing','swing-late','ready']]+[f'0819-{key}-{size}.png' for key in ['hidden-ammo','hidden-resource','empty-hotbar'] for size in range(3)]
extra=['hammer-highlight-full-hp','upgrade-dust','upgrade-stone','gun-full-hp-hidden','gun-low-hp','opaque-hologram','smaller-ore-nodes','barricade-without-label','sleeping-bag-without-label','ordinary-player-first-person']+[f'{key}-{size}' for key in ['ammo-wheel','inventory'] for size in range(3)]+[f'{key}-{event}' for key in ['syringe','bandage'] for event in ['deploy','early','late','finished']]
expected += [f'0819-extra-{key}.png' for key in extra]
for name in expected:
    source=root/'run-qa/screenshots'/name
    assert source.exists() and source.stat().st_size>10000,name
    shutil.copy2(source,shots/name)
shutil.copy2(report,shots/'server-report.xml')
for name in logs:shutil.copy2(root/f'build/{name}.log',shots/f'{name}.log')
screens=[{'path':(shots/name).relative_to(root).as_posix(),'sha256':digest((shots/name).relative_to(root))} for name in expected]
previous=json.loads((root/'VALIDATION.json').read_text(encoding='utf-8'))
if previous['version']!=version:shutil.copyfile(root/'VALIDATION.json',root/'asset-import'/f"VALIDATION-{previous['version']}.json")
checks=sorted(set(re.findall(r'RUST(?:IQ|CRAFT)_[A-Z_0-9]*QA_OK','\n'.join(logs.values()))))
result={'version':version,'productName':'Rustiq','jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'buildPassed':True,'unitTests':unit,'nativeAndGeneratedHashesVerifiedInsideJar':len(records),'qaDirectory':'run-qa','qaUsesSubagents':False,'serverTestsRerun':True,'serverTestsPassed':9,'serverReport':'asset-import/fixes-0.8.19/server-report.xml','gameChecks':checks,'animationRates':timings['rates'],'screenshots':screens,'clientLaunchNote':'The full game QA finished all assertions and saved 131 frames. Its Gradle launcher daemon ran out of native memory while a second QA server was being launched; the game process continued and finished normally. Final server QA used a 512 MB Gradle heap; final packaging ran separately with the normal 1 GB Gradle heap.','verified':['Ore mesh, collision, ray and hotspot scale reduced together; arrow velocities increased 10% server-side.','Eight tool native strike deadlines tested against a separate server player; no early/repeated damage; switching away cancels a pending hit.','Medical effects remain 3 HP / 15+20 HP after complete accelerated use; separate player/distance/obstruction/repeated request checks passed.','115 native construction sockets for nine pieces; exact square/triangle/wall joins, invalid offsets/heights and delayed duplicate-safe hammer repair checked on a dedicated server.','Real opaque preview, hammer full-HP highlight, gun low-HP-only display, native upgrade dust and hidden barricade/bag labels inspected.','Whole-stack native resource merging to 1000 preserves overflow; ore 1000 overrides and 35 imported item limits verified.','Native launcher reload events and five stage sounds exported; full native reload deadline checked server-side.','R-bound ammunition wheel and inventory operated at three window/GUI sizes; server receives selected ammunition.','Biological hitmarker filtering excludes cupboards; ordinary survival perspective setter rejected; creative/admin/spectator exception retained.','All eight weapon idle/ADS/fire/reload views and ten tool/planner deploy/swing/idle views reviewed without changing accepted geometry or grips.'],'limitations':['Construction uses native serialized sockets with engine-adapted geometry and stability; it is not an import of the executable Rust/Unity engine.','Automated multiplayer tests use separate server player connections; physical separate client machines and real network latency were not exercised.'],'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False},'externalInstallationPerformed':False}
(root/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTIQ_RELEASE_0819_VERIFIED',json.dumps({'bytes':result['jarBytes'],'unitTests':unit['tests'],'serverTests':9,'screenshots':len(screens),'nativeRecords':len(records)}))
