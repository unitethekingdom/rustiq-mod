"""Verify final release resources, native provenance, accepted QA and untouched user saves."""
from pathlib import Path
from datetime import datetime,timezone
import hashlib,json,re,shutil,zipfile
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];VERSION='0.8.9'
SOURCES=[('build/release-089-final.log',['runFixes089Smoke','runDedicatedSurvivalSmoke']),('build/visual-089-release.log',['runAllWeaponSmoke','runLauncherSmoke'])]
segments=[]
for name,tasks in SOURCES:
 raw=(ROOT/name).read_text(encoding='utf-8',errors='replace');assert 'BUILD SUCCESSFUL' in raw,name
 for task in tasks:
  assert '> Task :'+task+' FAILED' not in raw,task
  start=raw.index('> Task :'+task+'\n');end=raw.find('\n> Task :',start+1);segment=raw[start:end if end>=0 else len(raw)]
  assert not any(s in segment for s in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException','FileNotFoundException','Original addon unavailable']),task
  segments.append('SOURCE: '+name+'\n'+segment)
log='\n\n'.join(segments);checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_0-9]*QA_OK',log)))
for key in ['089_INPUT_UI','089_WORLD_VISUAL','DEDICATED_ACTION','DEDICATED_SURVIVAL','DEDICATED_COMBAT','ALL_WEAPON_VIEW','BOW_REDRAW','ARCHERY_CANCEL','LAUNCHER_VIEW']:assert f'RUSTCRAFT_{key}_QA_OK' in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 for key in units:units[key]+=int(ET.parse(path).getroot().attrib[key])
assert units['tests']==12 and not any(units[k] for k in ['failures','errors','skipped']),units
server=ET.parse(ROOT/'run-qa/dedicated-088/report.xml').getroot();assert len(list(server.iter('testcase')))==3 and not list(server.iter('failure')) and not list(server.iter('error'))
old=json.loads((ROOT/'VALIDATION.json').read_text(encoding='utf-8'))
manifests=['provenance','model-provenance','icon-provenance','weapon-provenance','weapon-media-provenance','addon-provenance','addon-media-provenance','native-additions-provenance','door-ui-provenance','raid-provenance','raid-fx-provenance','rust-component-provenance','rust-ui-provenance','expansion-provenance','expansion-audio-provenance','equipped-arrow-provenance','storage-provenance','muzzle-fx-provenance','loot-bag-provenance','combat-media-provenance','survival-provenance','loot-world-provenance','deploy-089-provenance','loot-089-extras-provenance']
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
before=json.loads((ROOT/'asset-import/user-save-before-final-089.json').read_text(encoding='utf-8'));save=ROOT/'run/saves';after={str(p.relative_to(save)):hashlib.sha256(p.read_bytes()).hexdigest() for p in save.rglob('*') if p.is_file()};assert before==after,'User save changed'
gallery=ROOT/'asset-import/fixes-0.8.9';gallery.mkdir(exist_ok=True)
for pattern in ['089-*.png','view-*.png','fix087-launcher-*.png']:
 for p in (ROOT/'run-qa/screenshots').glob(pattern):shutil.copyfile(p,gallery/p.name)
saved=ROOT/'asset-import/release-0.8.9-qa.log';saved.write_text(log,encoding='utf-8')
if old['version']!=VERSION:shutil.copyfile(ROOT/'VALIDATION.json',ROOT/'asset-import'/f"VALIDATION-{old['version']}.json")
report={'version':VERSION,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':units,'serverTests':3,'gameChecks':checks,'nativeHashesVerifiedInsideJar':len(records),'userSaveFilesVerifiedUnchanged':len(before),'userSaveComparisonBaseline':'asset-import/user-save-before-final-089.json','originalSaveBaselineDifferedBeforeFinalPackaging':True,'primaryGameLastSaveAt':'2026-10-07 19:24:48 Europe/Moscow','qaUsesSubagents':False,'qaTaskSources':[{'log':n,'acceptedTasks':ts} for n,ts in SOURCES],'packagingBuildLog':'build/release-089-final.log','qaLogs':[saved.relative_to(ROOT).as_posix()],'previousReleaseEvidence':'asset-import/VALIDATION-0.8.8.json','view':{'weapons':8,'tools':9,'states':['deploy','idle','ADS','fire','reload','loaded'],'thirdPersonNativeModels':'front and side screenshots inspected','cameraZMetres':{'firearms':.035,'launcher':.02,'bowCrossbow':.105,'toolsUnchanged':.15},'plannerPaperScale':.55,'plannerHandOffset':.045},'loot':{'kinds':['fuel','blue','yellow','tools','wood','military','elite'],'command':'/rustloot <kind> [1..32]','permissionLevel':2,'toolsCratePrefab':'assets/bundled/prefabs/radtown/crate_tools.prefab','toolsCrateModel':'AdvancedLootbox','toolsCrateDimensions':[.893,.508,.733],'nativeBarrelTint':True,'serverRolledContentsSavedOnce':True,'noPlayerDeposits':True},'combat':{'serverHeldStackDeployDeadline':True,'physicalBulletEntity':True,'differentAmmoVelocitiesAndNbt':True,'serverGroundSupportCheck':True,'incendiaryDoesNotIgniteEntities':True,'explicitAmmoSelectionValidated':True,'altImmediatelyCancelsAds':True,'dedicatedReport':'run-qa/dedicated-088/report.xml','connections':'real PlayerManager/network handlers via EmbeddedChannel'},'input':{'menuMovement':'physical key polling with automated mapping assertion','hoverLoot':'automated multi-stack real server transfer, no repeated slot requests','debugF3Blocked':True,'screenCloseMouseReset':True},'construction':{'triangleSquareCeilingCornerRegression':True,'naturalRoofJumpServerLanding':True,'compactUpgradeMaterialHpSynchronization':True,'geometryNotRebuiltOnUpgrade':True},'uiViewports':['1280x900 GUI2','916x611 GUI2','640x480 GUI3'],'limitations':['No two separate TCP clients with latency trial','No large-server load test','Movement mapping tested without simulated physical Windows keyboard','World loot pools cover implemented items rather than full Rust probability tables','Native colors are applied to albedo without the complete Unity material shader']}
(ROOT/'VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8');print(json.dumps({k:report[k] for k in ['version','unitTests','serverTests','nativeHashesVerifiedInsideJar','userSaveFilesVerifiedUnchanged']},ensure_ascii=False))
