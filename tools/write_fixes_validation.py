"""Verify the packaged release against the complete QA run and asset manifests."""
from pathlib import Path
from datetime import datetime,timezone
import json,hashlib,re,shutil,zipfile,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];version='0.8.3'
log=(ROOT/'build/release-083-final.log').read_text(encoding='utf-8',errors='replace')
assert 'BUILD SUCCESSFUL' in log and not any(x in log for x in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException'])
checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK',log)))
required=['REPORTED_FIXES','CROSSBOW_FIX','DEPLOY_INPUT','CUPBOARD_SNAP','NO_VANILLA_DEMOLITION','ARCHERY','BOW_REDRAW','VIEW_UI','MUZZLE','DOOR_UI','DOUBLE_DOORS','ENCLOSED_DOORS','RAID_SYSTEM','RAID_UI','BUILD_SOCKETS']
for key in required:assert f'RUSTCRAFT_{key}_QA_OK' in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for p in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 d=ET.parse(p).getroot()
 for k in units:units[k]+=int(d.attrib[k])
assert units['tests']==10 and not any(units[k] for k in ['failures','errors','skipped'])
manifests=['provenance','model-provenance','icon-provenance','weapon-provenance','weapon-media-provenance','addon-provenance','addon-media-provenance','native-additions-provenance','door-ui-provenance','raid-provenance','raid-fx-provenance','rust-component-provenance','rust-ui-provenance','expansion-provenance','expansion-audio-provenance','equipped-arrow-provenance'];records={}
for name in manifests:
 for row in json.loads((ROOT/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
  output=row['output'].replace('\\','/');assert hashlib.sha256((ROOT/output).read_bytes()).hexdigest()==row['sha256'],output
  records[output]=row['sha256']
jar=ROOT/f'build/libs/rustcraft-{version}.jar'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and json.loads(z.read('fabric.mod.json'))['version']==version
 for output,digest in records.items():
  if output.startswith('src/main/resources/'):assert hashlib.sha256(z.read(output.removeprefix('src/main/resources/'))).hexdigest()==digest,output
before=json.loads((ROOT/'asset-import/user-save-before-final-083.json').read_text(encoding='utf-8'));save=ROOT/'run/saves';after={str(p.relative_to(save)):hashlib.sha256(p.read_bytes()).hexdigest() for p in save.rglob('*') if p.is_file()};assert before==after,'User save changed during QA'
gallery=ROOT/f'asset-import/fixes-{version}';gallery.mkdir(exist_ok=True)
for p in (ROOT/'run-qa/screenshots').glob('fix083-*.png'):shutil.copyfile(p,gallery/p.name)
view_gallery=ROOT/f'asset-import/view-{version}';view_gallery.mkdir(exist_ok=True)
for p in (ROOT/'run-qa/screenshots').glob('view-*.png'):shutil.copyfile(p,view_gallery/p.name)
saved=ROOT/f'asset-import/release-{version}-qa.log';shutil.copyfile(ROOT/'build/release-083-final.log',saved)
p=ROOT/'VALIDATION.json';report=json.loads(p.read_text(encoding='utf-8'))
if report['version']!=version:shutil.copyfile(p,ROOT/'asset-import'/f"VALIDATION-{report['version']}.json")
report.update(version=version,validatedAtUtc=datetime.now(timezone.utc).isoformat(),jar=str(jar),jarBytes=jar.stat().st_size,sha256=hashlib.sha256(jar.read_bytes()).hexdigest(),buildPassed=True,unitTests=units,gameChecks=checks,qaLogs=[str(saved.relative_to(ROOT))],nativeHashesVerifiedInsideJar=len(records),previousReleaseEvidence='asset-import/VALIDATION-0.8.2.json',userSaveFilesVerifiedUnchanged=len(before),reportedFixScreenshotDirectory=str(gallery.relative_to(ROOT)),reportedFixes={'crossbowLiveStackAndFeedbackMagazine':True,'crossbowStableAdsCameraDuringShot':True,'crossbowArrowRailCentredAndRecessedMetres':.04,'crossbowNativeReloadInsertionArrow':True,'nativeFuelJarIcon':True,'onlyTwigCornerPostsRaised':True,'leftClickDoorAndCupboardPlacement':True,'rightClickLocksAndHeldDoorWheel':True,'rightClickDoorToggleRemoved':True,'vanillaBuildingDamageRemoved':True,'shiftCupboardSnapClientAndServer':True,'doubleDoorFacingAndSeam':True,'locksVisibleOnBothSides':True,'explosiveNamesRuEn':True,'greenExplosivePlacementOutlines':True,'nativeSpatialFuseLoopStopsOnDudAndRemoval':True,'nativeSkinnedAxeBinding':True,'qaUsesSubagents':False,'frameMeasurements':json.loads((ROOT/'asset-import/fixes-frame-checks-083.json').read_text(encoding='utf-8'))},screenshots=[str(s.relative_to(ROOT)) for s in sorted(gallery.glob('*.png'))])
report['archeryFixes']['frameMeasurements']=json.loads((ROOT/'asset-import/archery-frame-checks.json').read_text(encoding='utf-8'))
report['archeryScreenshotDirectory']=str(view_gallery.relative_to(ROOT))
p.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RELEASE_083_VALIDATED',len(checks),'game groups;',len(records),'native output hashes;',units['tests'],'unit tests;',len(before),'user save files unchanged')
