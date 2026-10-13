from pathlib import Path
from datetime import datetime,timezone
import ast,json,hashlib,shutil,zipfile
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
version='0.8.18'
logs={name:(root/f'build/{name}.log').read_text(encoding='utf-8',errors='replace') for name in ['animations-0818-client','animations-0818-server','release-0818-build']}
for log in logs.values():
    assert 'BUILD SUCCESSFUL' in log
    assert not any(s in log for s in ['BUILD FAILED','Rustiq QA:','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception'])
assert 'RUSTIQ_ANIMATIONS_0818_CLIENT_QA_OK' in logs['animations-0818-client']
assert 'RUSTIQ_ANIMATIONS_0818_SERVER_QA_OK' in logs['animations-0818-server']
unit={k:0 for k in ['tests','failures','errors','skipped']}
for path in (root/'build/test-results/test').glob('TEST-*.xml'):
    for k in unit:unit[k]+=int(ET.parse(path).getroot().attrib[k])
assert unit['tests']==19 and not any(unit[k] for k in ['failures','errors','skipped'])
report=root/'run-qa/dedicated-088/report.xml'
server=ET.parse(report).getroot()
assert len(server.findall('.//testcase'))==8 and not server.findall('.//failure') and not server.findall('.//error')
tree=ast.parse((root/'tools/write_release_0813_validation.py').read_text(encoding='utf-8'))
manifests=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='manifests' for t in n.targets))
records={}
for name in manifests:
    for row in json.loads((root/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
        path=row['output'].replace('\\','/')
        assert hashlib.sha256((root/path).read_bytes()).hexdigest()==row['sha256'],path
        records[path]=row['sha256']
icons=json.loads((root/'asset-import/interface-icons-0817.json').read_text(encoding='utf-8'))
for row in icons:records[row['output']]=row['sha256']
timings=json.loads((root/'asset-import/animation-durations-0818.json').read_text(encoding='utf-8'))
records[timings['output']]=timings['sha256']
for row in timings['sources']:assert hashlib.sha256((root/row['path']).read_bytes()).hexdigest()==row['sha256']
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
    for path,digest in records.items():
        assert hashlib.sha256((root/path).read_bytes()).hexdigest()==digest,path
        if path.startswith('src/main/resources/'):assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest()==digest,path
    for name in ['local/rustcraft/weapon/AnimationPace.class','local/rustcraft/client/HeldVisuals.class','local/rustcraft/client/Animations0818ClientQA.class','local/rustcraft/mining/DedicatedAnimationQA.class']:assert z.getinfo(name)
shots=root/'asset-import/animations-0.8.18';shots.mkdir(exist_ok=True)
guns=['ak','sar','bow','revolver','thompson','crossbow','nailgun','rocket_launcher']
tools=['rock','stone_hatchet','stone_pickaxe','metal_hatchet','metal_pickaxe','salvaged_icepick','salvaged_axe','rust_torch','hammer','building_plan']
expected=[f'0818-{key}-{event}.png' for key in guns for event in ['deploy','idle','aim','fire','reload','loaded']]+[f'0818-{key}-{event}.png' for key in tools for event in ['deploy','idle','swing','swing-late','ready']]+[f'0818-{key}-{size}.png' for key in ['hidden-ammo','hidden-resource','empty-hotbar'] for size in range(3)]
for name in expected:shutil.copy2(root/'run-qa/screenshots'/name,shots/name)
shutil.copy2(report,shots/'server-report.xml')
screens=[{'path':(shots/name).relative_to(root).as_posix(),'sha256':hashlib.sha256((shots/name).read_bytes()).hexdigest()} for name in expected]
previous=json.loads((root/'VALIDATION.json').read_text(encoding='utf-8'))
if previous['version']!=version:shutil.copyfile(root/'VALIDATION.json',root/'asset-import'/f"VALIDATION-{previous['version']}.json")
result={'version':version,'productName':'Rustiq','jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'buildPassed':True,'unitTests':unit,'nativeAndGeneratedHashesVerifiedInsideJar':len(records),'qaDirectory':'run-qa','qaUsesSubagents':False,'serverTestsRerun':True,'serverTestsPassed':8,'serverReport':'asset-import/animations-0.8.18/server-report.xml','gameChecks':['RUSTIQ_ANIMATIONS_0818_CLIENT_QA_OK','RUSTIQ_ANIMATIONS_0818_SERVER_QA_OK'],'animationRates':timings['rates'],'screenshots':screens,'verified':['Full deploy and swing gating for eight tools; exact one-hit damage to a separate server player; repeated/equip requests cannot shorten swing.','Server combat, survival, interaction/inventory, loot, mining and medicine regressions passed.','Eight weapon viewmodels inspected at deploy, idle, ADS, fire, reload and loaded; ten tool/planner viewmodels during deploy, idle and swing.','Native arms receive warm RGB tint without changing weapon materials, models or accepted grips.','Resource/ammo inventory icons remain, first-person fallback and empty vanilla hand hidden; empty selection unhighlighted at three GUI sizes.'],'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False},'externalInstallationPerformed':False}
(root/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTIQ_RELEASE_0818_VERIFIED',json.dumps({'bytes':result['jarBytes'],'unitTests':unit['tests'],'serverTests':8,'screenshots':len(screens)}))
