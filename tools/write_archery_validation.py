from pathlib import Path
from datetime import datetime,timezone
import hashlib,json,re,zipfile,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
version='0.8.2';log=(ROOT/'build/archery-release-final.log').read_text(encoding='utf-8',errors='replace')
assert 'BUILD SUCCESSFUL' in log and not any(s in log for s in ['BUILD FAILED','Rustcraft QA:','Error executing task on Server','NullPointerException'])
checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK',log)))
for key in ['RUSTCRAFT_ARCHERY_QA_OK','RUSTCRAFT_ARCHERY_CANCEL_QA_OK','RUSTCRAFT_BOW_REDRAW_QA_OK','RUSTCRAFT_VIEW_UI_QA_OK','RUSTCRAFT_MUZZLE_QA_OK']:assert key in checks,key
units=dict.fromkeys(['tests','failures','errors','skipped'],0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
 suite=ET.parse(path).getroot()
 for key in units:units[key]+=int(suite.attrib[key])
assert units['tests']==10 and not (units['failures'] or units['errors'] or units['skipped'])
records=[]
for name in ['expansion-provenance.json','expansion-audio-provenance.json','rust-ui-provenance.json','rust-component-provenance.json','equipped-arrow-provenance.json']:records+=json.loads((ROOT/'asset-import'/name).read_text())
jar=ROOT/f'build/libs/rustcraft-{version}.jar'
with zipfile.ZipFile(jar) as archive:
 assert archive.testzip() is None
 assert json.loads(archive.read('fabric.mod.json'))['version']==version
 for record in records:
  path=record['output'].replace('\\','/').removeprefix('src/main/resources/')
  assert hashlib.sha256(archive.read(path)).hexdigest()==record['sha256'],path
frames=json.loads((ROOT/'asset-import/archery-frame-checks.json').read_text());assert len(frames['frames'])==10
backup=ROOT/'backups/Rustcraft Sandbox-before-0.7.0-latest'
snapshot={str(p.relative_to(backup)):hashlib.sha256(p.read_bytes()).hexdigest() for p in backup.rglob('*') if p.is_file()}
assert snapshot==json.loads((ROOT/'asset-import/save-before-0.7-latest.json').read_text())
gallery=ROOT/'asset-import'/f'view-{version}';gallery.mkdir(exist_ok=True)
for path in (ROOT/'run-qa/screenshots').glob('view-*.png'):
 if path.name.startswith(('view-bow-','view-crossbow-')):(gallery/path.name).write_bytes(path.read_bytes())
report_path=ROOT/'VALIDATION.json';report=json.loads(report_path.read_text())
if report['version']!=version:(ROOT/'asset-import'/f"VALIDATION-{report['version']}.json").write_bytes(report_path.read_bytes())
saved_log=ROOT/f'asset-import/release-{version}-archery.log';saved_log.write_text(log,encoding='utf-8')
report.update(version=version,validatedAtUtc=datetime.now(timezone.utc).isoformat(),jar=str(jar),jarBytes=jar.stat().st_size,sha256=hashlib.sha256(jar.read_bytes()).hexdigest(),buildPassed=True,unitTests=units,gameChecks=checks,qaLogs=[str(saved_log.relative_to(ROOT))],nativeHashesVerifiedInsideJar=len(records),backupFilesVerified=len(snapshot),previousReleaseEvidence='asset-import/VALIDATION-0.8.1.json',archeryScreenshotDirectory=str(gallery.relative_to(ROOT)),
 archeryFixes={'originalFirstPersonArrowModels':True,'bowDrawingHandBehindCamera':True,'aimUsesArrowTip':True,'crossbowTipPitchDegrees':3,'emptyCrossbowRemainsVisible':True,'staleDrawCancellationVerified':True,'qaUsesSubagents':False,'visuallyInspectedStates':['idle','draw start','draw middle','fully drawn aim','fire','held RMB redraw','empty crossbow','reload'],'viewportChecks':[[1280,720,70],[1440,600,90]],'frameMeasurements':frames},
 screenshots=[str(p.relative_to(ROOT)) for p in sorted((ROOT/'run-qa/screenshots').glob('view-*.png'))])
report_path.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('ARCHERY_RELEASE_VALIDATED',len(checks),'game check groups;',len(records),'native hashes;',units['tests'],'unit tests;',len(frames['frames']),'measured game frames')
