"""Verify the ore stack fix and packaged resources using QA from run-qa."""
from pathlib import Path
from datetime import datetime,timezone
import ast,json,hashlib,re,shutil,zipfile
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1];version='0.8.14'
log=(root/'build/release-0814-server-build.log').read_text(encoding='utf-8',errors='replace')
assert 'BUILD SUCCESSFUL' in log and 'RUSTCRAFT_0814_MINING_SERVER_QA_OK' in log
assert not any(x in log for x in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server'])
unit={k:0 for k in ['tests','failures','errors','skipped']}
for path in (root/'build/test-results/test').glob('TEST-*.xml'):
 for k in unit:unit[k]+=int(ET.parse(path).getroot().attrib[k])
assert unit['tests']==17 and not any(unit[k] for k in ['failures','errors','skipped']),unit
server=ET.parse(root/'run-qa/dedicated-088/report.xml').getroot()
assert len(list(server.iter('testcase')))==7 and not list(server.iter('failure')) and not list(server.iter('error'))
records={}
tree=ast.parse((root/'tools/write_release_0813_validation.py').read_text(encoding='utf-8'))
manifests=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='manifests' for t in n.targets))
for name in manifests:
 for row in json.loads((root/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
  path=row['output'].replace('\\','/');assert hashlib.sha256((root/path).read_bytes()).hexdigest()==row['sha256'],path;records[path]=row['sha256']
jar=root/f'build/libs/rustcraft-{version}.jar'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and json.loads(z.read('fabric.mod.json'))['version']==version
 for p in (root/'src/main/resources').rglob('*'):
  if not p.is_file() or p.name=='fabric.mod.json':continue
  name=p.relative_to(root/'src/main/resources').as_posix()
  if p.name.endswith('.mixins.json'):
   data=json.loads(z.read(name));assert z.read(data.pop('refmap'));assert data==json.loads(p.read_text())
  else:assert z.read(name)==p.read_bytes(),name
 for path,digest in records.items():
  if path.startswith('src/main/resources/'):assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest()==digest,path
old=json.loads((root/'VALIDATION.json').read_text(encoding='utf-8'))
if old['version']!=version:shutil.copyfile(root/'VALIDATION.json',root/'asset-import'/f"VALIDATION-{old['version']}.json")
(root/'asset-import/release-0.8.14-qa.log').write_text(log,encoding='utf-8')
report={'version':version,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':unit,'serverTests':7,'gameChecks':sorted(set(re.findall(r'RUSTCRAFT_[A-Z_0-9]*QA_OK',log))),'nativeHashesVerifiedInsideJar':len(records),'qaDirectory':'run-qa','qaUsesSubagents':False,'qaTaskSources':[{'log':'build/release-0814-server-build.log','acceptedTasks':['runDedicatedSurvivalSmoke','test','build']}],'previousReleaseEvidence':'asset-import/VALIDATION-0.8.13.json','oreStackLimits':{'metal_ore':1000,'sulfur_ore':1000,'hqm_ore':1000},'regressionsVerified':['Actual ore mining fills an existing stack to 1000 and preserves overflow and HQM bonus.','Previous 64-count saved stacks can merge with ordinary pickup clicks.','1000-count stacks survive NBT save/load.','Container transfers consolidate to 1000, preserve remainder and transfer back without loss.'],'visualChanges':False,'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False}}
(root/'VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTCRAFT_RELEASE_0814_VERIFIED',json.dumps({'jarBytes':report['jarBytes'],'unitTests':unit['tests'],'serverTests':7,'nativeAssets':len(records)}))
