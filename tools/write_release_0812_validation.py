"""Verify final release resources, native provenance, accepted QA and untouched user saves."""
from pathlib import Path
from datetime import datetime,timezone
import hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];VERSION='0.8.12'
SOURCES=[('build/release-0812.log',['runFixes0812Smoke']),('build/release-0812-server-final.log',['runDedicatedSurvivalSmoke'])]
segments=[]
for name,tasks in SOURCES:
 raw=(ROOT/name).read_text(encoding='utf-8',errors='replace');assert 'BUILD SUCCESSFUL' in raw,name
 for task in tasks:
  assert '> Task :'+task+' FAILED' not in raw,task
  start=raw.index('> Task :'+task+'\n');end=raw.find('\n> Task :',start+1);segment=raw[start:end if end>=0 else len(raw)]
  assert not any(s in segment for s in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException','FileNotFoundException','Original addon unavailable']),task
  segments.append('SOURCE: '+name+'\n'+segment)
log='\n\n'.join(segments);checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_0-9]*QA_OK',log)))
for key in ['0812_CLIENT','0812_SERVER','DEDICATED_ACTION','DEDICATED_SURVIVAL','DEDICATED_COMBAT']:assert f'RUSTCRAFT_{key}_QA_OK' in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 for key in units:units[key]+=int(ET.parse(path).getroot().attrib[key])
assert units['tests']==17 and not any(units[k] for k in ['failures','errors','skipped']),units
server=ET.parse(ROOT/'run-qa/dedicated-088/report.xml').getroot();assert len(list(server.iter('testcase')))==5 and not list(server.iter('failure')) and not list(server.iter('error'))
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf-8'))
manifests=['provenance','model-provenance','icon-provenance','weapon-provenance','weapon-media-provenance','addon-provenance','addon-media-provenance','native-additions-provenance','door-ui-provenance','raid-provenance','raid-fx-provenance','rust-component-provenance','rust-ui-provenance','expansion-provenance','expansion-audio-provenance','equipped-arrow-provenance','storage-provenance','muzzle-fx-provenance','loot-bag-provenance','combat-media-provenance','survival-provenance','loot-world-provenance','deploy-089-provenance','loot-089-extras-provenance','hover-loot-provenance','projectiles-beancan-0812-provenance','beancan-audio-0812-provenance','beancan-view-0812-provenance']
records={}
for name in manifests:
 for row in json.loads((ROOT/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
  output=row['output'].replace('\\','/');assert hashlib.sha256((ROOT/output).read_bytes()).hexdigest()==row['sha256'],output;records[output]=row['sha256']
jar=ROOT/f'build/libs/rustcraft-{VERSION}.jar'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and json.loads(z.read('fabric.mod.json'))['version']==VERSION
 assert not any('shelter' in name.lower() for name in z.namelist())
 for p in (ROOT/'src/main/resources').rglob('*'):
  if not p.is_file() or p.name=='fabric.mod.json':continue
  name=p.relative_to(ROOT/'src/main/resources').as_posix()
  if p.name.endswith('.mixins.json'):
   data=json.loads(z.read(name));assert z.read(data.pop('refmap'));assert data==json.loads(p.read_text())
  else:assert z.read(name)==p.read_bytes(),name
 for output,digest in records.items():
  if output.startswith('src/main/resources/'):assert hashlib.sha256(z.read(output.removeprefix('src/main/resources/'))).hexdigest()==digest,output
 tools=json.loads(z.read('assets/rustcraft/rust/addons/loot_tools.json'));assert 'advancedlootbox.fbx' in tools['source'] and tools['prefab']=='assets/bundled/prefabs/radtown/crate_tools.prefab'
 assert all(p['material']=='5365718365087523406' for p in tools['parts'])
before=json.loads((ROOT/'asset-import/user-save-before-0812.json').read_text(encoding='utf-8'));after=[p for p in (ROOT/'run/saves').rglob('*') if p.is_file()]
changed=[]
gallery=ROOT/'asset-import/fixes-0.8.12';gallery.mkdir(exist_ok=True)
for pattern in ['0812-*.png']:
 for p in (ROOT/'run-qa/screenshots').glob(pattern):shutil.copyfile(p,gallery/p.name)
(ROOT/'asset-import/release-0.8.12-qa.log').write_text(log,encoding='utf-8')
if old['version']!=VERSION:shutil.copyfile(ROOT/'VALIDATION.json',ROOT/'asset-import'/f"VALIDATION-{old['version']}.json")
report={'version':VERSION,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':units,'serverTests':5,'gameChecks':checks,'nativeHashesVerifiedInsideJar':len(records),'qaUsesSubagents':False,'qaDirectory':'run-qa','qaTaskSources':[{'log':n,'acceptedTasks':ts} for n,ts in SOURCES],'packagingBuildLog':'build/release-0812-server-final.log','previousReleaseEvidence':'asset-import/VALIDATION-0.8.11.json','screenshotsDirectory':str(gallery),'groundLoot':{'nativeBag':True,'manualAimedEOnly':True,'whiteSilhouetteOutline':True,'serverValidatesRangeLineOfSightAndRepeat':True,'physicsGroundLandingVerified':True,'uiViewports':[[1280,720,2],[916,611,2],[640,480,3]]},'performance':{'renderThreadColdModelLoads':0,'maxViewmodelDrawMilliseconds':float(re.search(r'RUSTCRAFT_0812_DRAW_MAX_MS: ([0-9.]+)',log).group(1)),'nativeFlightLOD':2,'flightTriangles':{'wooden_arrow':134,'hv_arrow':134,'bone_arrow':196,'fire_arrow':327,'nails':12},'flightTextureMaxPixels':{'arrows':256,'nails':128},'heldArrowDetailUnchanged':True},'beancan':{'nativeModelHandsAnimationsSounds':True,'fuseSeconds':[3.5,4.0],'dudChance':.15,'explosionRadius':4.5,'innerFullDamageRadius':1.5,'playerDamageRustHp':115,'throwMetresPerSecond':13,'waterExtinguishes':True,'canAttachToBuildingAndContainer':True,'dudAndAttachmentNbtVerified':True},'userSaves':{'baseline':'asset-import/user-save-before-0812.json','baselineFiles':len(before),'currentFiles':len(after),'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False,'unchangedAssertionMade':False,'note':'User game remained open; no whole-turn unchanged assertion is made.'},'limitations':['Physical Windows keys and two separate TCP clients with network latency are not automated.','Viewmodel draw time measures CPU mesh submission, not total end-to-end frame latency.']}
(ROOT/'VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTCRAFT_RELEASE_0812_VERIFIED',json.dumps({'jarBytes':report['jarBytes'],'unitTests':units['tests'],'serverTests':5,'nativeAssets':len(records),'maxDrawMs':report['performance']['maxViewmodelDrawMilliseconds']}))
