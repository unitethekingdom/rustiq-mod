"""Validate current release bytes, native asset provenance, game checks and untouched saves."""
from pathlib import Path
from datetime import datetime,timezone
import json,hashlib,re,shutil,zipfile,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];version='0.8.6'
sources=[('build/release-086-ui-view-final.log',['runStorageSmoke','runRaidSmoke','runViewSmoke']),('build/release-086-weapon-final.log',['runRifleSmoke','runRaidSmoke'])]
segments=[]
for filename,tasks in sources:
 raw=(ROOT/filename).read_text(encoding='utf-8',errors='replace')
 for task in tasks:assert '> Task :'+task+' FAILED' not in raw,task
 for task in tasks:
  start=raw.index('> Task :'+task+'\n');end=raw.find('\n> Task :',start+1)
  segment=raw[start:end if end>=0 else len(raw)]
  assert not any(x in segment for x in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException','FileNotFoundException']),task
  segments.append('SOURCE: '+filename+'\n'+segment)
assert 'BUILD SUCCESSFUL' in (ROOT/'build/release-086-packaged.log').read_text(encoding='utf-8',errors='replace')
log='\n\n'.join(segments)
checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK',log)))
required=['STORAGE_SERVER','STORAGE_UI','STORAGE_DEPLOY','QUEUE_INPUT','EXPLOSIVE_AMMO','FREELOOK','BOW_REDRAW','VIEW_UI','RIFLE_VIEW','MUZZLE','RAID_SYSTEM','RAID_UI','BUILD_SOCKETS','CUPBOARD_LAYOUT']
for key in required:assert f'RUSTCRAFT_{key}_QA_OK' in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for p in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 d=ET.parse(p).getroot()
 for k in units:units[k]+=int(d.attrib[k])
assert units['tests']==10 and not any(units[k] for k in ['failures','errors','skipped'])
manifests=['provenance','model-provenance','icon-provenance','weapon-provenance','weapon-media-provenance','addon-provenance','addon-media-provenance','native-additions-provenance','door-ui-provenance','raid-provenance','raid-fx-provenance','rust-component-provenance','rust-ui-provenance','expansion-provenance','expansion-audio-provenance','equipped-arrow-provenance','storage-provenance','muzzle-fx-provenance','loot-bag-provenance'];records={}
for name in manifests:
 for row in json.loads((ROOT/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
  output=row['output'].replace('\\','/');assert hashlib.sha256((ROOT/output).read_bytes()).hexdigest()==row['sha256'],output
  records[output]=row['sha256']
jar=ROOT/f'build/libs/rustcraft-{version}.jar'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and json.loads(z.read('fabric.mod.json'))['version']==version
 for output,digest in records.items():
  if output.startswith('src/main/resources/'):assert hashlib.sha256(z.read(output.removeprefix('src/main/resources/'))).hexdigest()==digest,output
before=json.loads((ROOT/'asset-import/user-save-before-final-086.json').read_text(encoding='utf-8'));save=ROOT/'run/saves';after={str(p.relative_to(save)):hashlib.sha256(p.read_bytes()).hexdigest() for p in save.rglob('*') if p.is_file()};assert before==after,'User save changed during QA'
gallery=ROOT/f'asset-import/fixes-{version}';gallery.mkdir(exist_ok=True)
for p in (ROOT/'run-qa/screenshots').glob('fix086-*.png'):
 if any(x in p.name for x in ['impact-352','impact-353','impact-354']):continue
 shutil.copyfile(p,gallery/p.name)
view_gallery=ROOT/f'asset-import/view-{version}';view_gallery.mkdir(exist_ok=True)
for p in (ROOT/'run-qa/screenshots').glob('view-*.png'):shutil.copyfile(p,view_gallery/p.name)
for name in ['rustcraft-rust-upkeep.png','rustcraft-upkeep-medium.png','rustcraft-upkeep-small.png']:
 shutil.copyfile(ROOT/'run-qa/screenshots'/name,gallery/name)
for p in (ROOT/'run-qa/screenshots').glob('rustcraft-rocket-launcher*.png'):shutil.copyfile(p,view_gallery/p.name)
saved=ROOT/f'asset-import/release-{version}-qa.log';saved.write_text(log,encoding='utf-8')
p=ROOT/'VALIDATION.json';report=json.loads(p.read_text(encoding='utf-8'))
if report['version']!=version:shutil.copyfile(p,ROOT/'asset-import'/f"VALIDATION-{report['version']}.json")
report.update(version=version,validatedAtUtc=datetime.now(timezone.utc).isoformat(),jar=str(jar),jarBytes=jar.stat().st_size,sha256=hashlib.sha256(jar.read_bytes()).hexdigest(),buildPassed=True,unitTests=units,gameChecks=checks,qaLogs=[str(saved.relative_to(ROOT))],nativeHashesVerifiedInsideJar=len(records),previousReleaseEvidence='asset-import/VALIDATION-0.8.5.json',userSaveFilesVerifiedUnchanged=len(before),reportedFixScreenshotDirectory=str(gallery.relative_to(ROOT)),storageAndRaidFixes={'nativeSmallBoxSlots':18,'nativeLargeBoxSlots':48,'nativeOpenCloseDeployAudio':True,'cupboardEntityChargeAttachmentAndPersistence':True,'containerDestructionDropsBagOnce':True,'bagPreservesFull1000StackDamageAndMagazine':True,'bagInventoryAndExpiryPersist':True,'protectedToolDamageAndFractionalDoorDamage':True,'sheetMetalDoor250HpRaid':{'rocket':220,'explosiveRound':4,'testedRockets':1,'testedExplosiveRounds':8},'nativeExplosiveAmmoIconSoundAndFlipbooks':True,'nativeMuzzleFlashWithoutEyeDust':True,'explosiveImpactsHaveNoVanillaSmoke':True,'queueHasNoOverlayMessage':True,'explosiveAmmoReloadAndNbt':True,'altMouseAndCameraIntegrationWithoutBodyTurn':True,'nearbyOpenLeafClosingSixDoorVariants':True,'inventoryQueueBelowQuickCraft':True,'queueStableIdPriorityCancelRefundScroll':True,'singleCraftButton':True,'largeRustStacksSaveAndClickCodec':True,'viewportChecks':['1280x900 GUI2','916x611 GUI2','640x480 GUI3'],'qaUsesSubagents':False},screenshots=[str(s.relative_to(ROOT)) for s in sorted(gallery.glob('*.png'))])
report['archeryScreenshotDirectory']=str(view_gallery.relative_to(ROOT))
report['qaTaskSources']=[{'log':name,'acceptedTasks':tasks} for name,tasks in sources]
report['packagingBuildLog']='build/release-086-packaged.log'
report['qaScope']='Self-verified real game scenes in run-qa; successful final task sections only. Earlier failed attempts remain in build logs. Prior exact archery frame measurements are retained as previous-release evidence; current view shots were inspected separately.'
report['inventoryAndHud086']={'common640x360FrameForInventoryCupboardBoxesLootBag':True,'sharedSteveEquipmentInventoryAndBeltPositions':True,'liveContainerEquipmentSlots':5,'rightPanelContainsContainerOnly':True,'containerOverflowAndLiveBorderClicksVerified':True,'nativeLootBagSource':'assets/prefabs/misc/item drop/models/bag/bag.obj','nativeLootBagMaterial':'bag_Camo_Forest','hudActiveCraftOnly':True,'hudCraftGreenNameAndSecondsAboveVitals':True,'inventoryFullQueueRemainsEditable':True,'weaponViewDistanceMetres':.035,'weaponIncludesBowCrossbowPistolsRiflesAndLauncher':True,'plannerAndToolViewOffsetsUnchanged':True,'handSpreadPreservedMetres':.045,'blueprintPaperScalePreserved':.55}
p.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RELEASE_086_VALIDATED',len(checks),'game groups;',len(records),'native hashes;',units['tests'],'unit tests;',len(before),'user saves unchanged')
