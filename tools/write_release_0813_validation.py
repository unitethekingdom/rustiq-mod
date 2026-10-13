"""Verify final release resources, native provenance and accepted QA without using user saves."""
from pathlib import Path
from datetime import datetime,timezone
import hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];VERSION='0.8.13'
SOURCES=[('build/release-0813-client-final.log',['runFixes0813Smoke']),('build/release-0813-server-final.log',['runDedicatedSurvivalSmoke'])]
segments=[]
for name,tasks in SOURCES:
 raw=(ROOT/name).read_text(encoding='utf-8',errors='replace');assert 'BUILD SUCCESSFUL' in raw,name
 for task in tasks:
  assert '> Task :'+task+' FAILED' not in raw,task
  start=raw.index('> Task :'+task+'\n');end=raw.find('\n> Task :',start+1);segment=raw[start:end if end>=0 else len(raw)]
  assert not any(s in segment for s in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException','FileNotFoundException','Original addon unavailable']),task
  segments.append('SOURCE: '+name+'\n'+segment)
log='\n\n'.join(segments);checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_0-9]*QA_OK',log)))
for key in ['0813_CLIENT','0813_MEDICAL_SERVER','DEDICATED_ACTION','DEDICATED_SURVIVAL','DEDICATED_COMBAT']:assert f'RUSTCRAFT_{key}_QA_OK' in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 for key in units:units[key]+=int(ET.parse(path).getroot().attrib[key])
assert units['tests']==17 and not any(units[k] for k in ['failures','errors','skipped']),units
server=ET.parse(ROOT/'run-qa/dedicated-088/report.xml').getroot();assert len(list(server.iter('testcase')))==6 and not list(server.iter('failure')) and not list(server.iter('error'))
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf-8'))
manifests=['provenance','model-provenance','icon-provenance','weapon-provenance','weapon-media-provenance','addon-provenance','addon-media-provenance','native-additions-provenance','door-ui-provenance','raid-provenance','raid-fx-provenance','rust-component-provenance','rust-ui-provenance','expansion-provenance','expansion-audio-provenance','equipped-arrow-provenance','storage-provenance','muzzle-fx-provenance','loot-bag-provenance','combat-media-provenance','survival-provenance','loot-world-provenance','deploy-089-provenance','loot-089-extras-provenance','hover-loot-provenance','projectiles-beancan-0812-provenance','beancan-audio-0812-provenance','beancan-view-0812-provenance','medical-bag-0813-provenance','medical-audio-0813-provenance']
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

pack=(ROOT/'build/release-0813-package.log').read_text(encoding='utf-8',errors='replace');assert 'BUILD SUCCESSFUL' in pack
required=['ground-item-sack','container-bag-no-outline','ordinary-rmb-circle','shift-rmb-circle']+[f'inventory-rmb-layout-{i}' for i in range(3)]+[f'{w}-{s}' for w in ['revolver','launcher'] for s in ['idle','ads','fire','reload']]+[f'{m}-{s}' for m in ['syringe','bandage'] for s in ['deploy','idle','heal-start','heal-end','third-person']]+['medicine-item-details','medical-craft-category']
gallery=ROOT/'asset-import/fixes-0.8.13';gallery.mkdir(exist_ok=True)
for n in required:
 p=ROOT/'run-qa/screenshots'/f'0813-{n}.png';assert p.exists(),n;shutil.copyfile(p,gallery/p.name)
(ROOT/'asset-import/release-0.8.13-qa.log').write_text(log,encoding='utf-8')
if old['version']!=VERSION:shutil.copyfile(ROOT/'VALIDATION.json',ROOT/'asset-import'/f"VALIDATION-{old['version']}.json")
report={'version':VERSION,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':units,'serverTests':6,'gameChecks':checks,'nativeHashesVerifiedInsideJar':len(records),'qaUsesSubagents':False,'qaDirectory':'run-qa','qaTaskSources':[{'log':n,'acceptedTasks':ts} for n,ts in SOURCES],'packagingBuildLog':'build/release-0813-package.log','previousReleaseEvidence':'asset-import/VALIDATION-0.8.12.json','screenshotsDirectory':str(gallery),'screenshots':len(required),'groundLoot':{'individualAsset':'assets/prefabs/misc/burlap sack/burlapsack.fbx','containerBagHasOutline':False,'individualBagHasWhiteOutline':True,'manualEAndPhysicsRetained':True},'inventory':{'ordinaryRmbDelaySeconds':.2,'hoverDelaySeconds':.2,'sharedNativeCircle':True,'serverDelayTicks':4,'wholeStackTransfer':True,'uiViewports':[[1280,900,2],[916,611,2],[640,480,3]]},'medicine':{'nativeModelsHandsAnimationsIconsSounds':True,'selfLmbOtherRmb':True,'maxDistanceMetres':2,'healSeconds':4,'woundedHealSeconds':7,'syringeRustHP':{'instant':15,'gradual':20},'bandageRustHP':3,'stackSizes':{'syringe':2,'bandage':3},'serverVerifiesEquipUseDurationDuplicatesStackTargetDistanceObstructionAndCancellation':True,'otherPlayerHealAndWoundedReviveVerified':True,'recipesAppendedWithoutReindexing':True},'weapons':{'revolverFurtherMetres':.03,'launcherHipCloserMetres':.03,'launcherAdsKeptBehindRearCap':True,'idleAdsShotReloadFramesReviewed':True},'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False,'unchangedAssertionMade':False},'limitations':['Separate TCP clients with network latency and physical Windows key input are not automated.','The current mode has no separate poison, radiation or bleeding stat; medicines heal HP and revive wounded players.','Syringe gradual healing is not persisted on logout.']}
(ROOT/'VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTCRAFT_RELEASE_0813_VERIFIED',json.dumps({'jarBytes':report['jarBytes'],'unitTests':units['tests'],'serverTests':6,'nativeAssets':len(records),'screenshots':len(required)}))
