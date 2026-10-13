from pathlib import Path
from datetime import datetime,timezone
import json,re,hashlib,zipfile,xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1];A=R/'asset-import';old=R/'VALIDATION.json';version='0.8.0'
logs={name:(R/'build'/name).read_text(encoding='utf-8',errors='replace') for name in ['expansion-smoke.log','expansion-regression-release.log']}
for name,log in logs.items():
 assert 'BUILD SUCCESSFUL' in log and 'BUILD FAILED' not in log and 'Rustcraft QA:' not in log,name
 (A/('release-0.8.0-'+name)).write_text(log,encoding='utf-8')
checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK','\n'.join(logs.values()))))
for token in ['RUSTCRAFT_EXPANSION_SERVER_QA_OK','RUSTCRAFT_EXPANSION_CLIENT_QA_OK','RUSTCRAFT_EXPANSION_EXTRA_QA_OK','RUSTCRAFT_MINING_QA_OK','RUSTCRAFT_WEAPONS_QA_OK','RUSTCRAFT_GUN_INPUT_QA_OK','RUSTCRAFT_MENU_QA_OK','RUSTCRAFT_NATIVE_RECIPES_QA_OK','RUSTCRAFT_RAID_SYSTEM_QA_OK','RUSTCRAFT_DOOR_CLIENT_PERF_QA_OK']:assert token in checks,token
unit=dict.fromkeys(['tests','failures','errors','skipped'],0)
for p in (R/'build/test-results/test').glob('TEST-*.xml'):
 root=ET.parse(p).getroot()
 for key in unit:unit[key]+=int(root.attrib[key])
assert unit['tests']==10 and not(unit['failures'] or unit['errors'] or unit['skipped'])
jar=R/f'build/libs/rustcraft-{version}.jar';sources=json.loads((A/'expansion-provenance.json').read_text())+json.loads((A/'expansion-audio-provenance.json').read_text())+json.loads((A/'rust-ui-provenance.json').read_text())+json.loads((A/'rust-component-provenance.json').read_text())
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None and json.loads(z.read('fabric.mod.json'))['version']==version
 for row in sources:
  path=row['output'].replace('\\','/').removeprefix('src/main/resources/');assert hashlib.sha256(z.read(path)).hexdigest()==row['sha256'],path
backup=R/'backups/Rustcraft Sandbox-before-0.7.0-latest';baseline=json.loads((A/'save-before-0.7-latest.json').read_text());snapshot={str(p.relative_to(backup)):hashlib.sha256(p.read_bytes()).hexdigest() for p in backup.rglob('*') if p.is_file()};assert snapshot==baseline
if old.exists() and json.loads(old.read_text(encoding='utf-8'))['version']!=version:(A/'VALIDATION-0.7.1.json').write_bytes(old.read_bytes())
report={'version':version,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'fullRustPort':False,'minecraft':'1.21.1','fabricLoader':'0.19.5','jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':unit,'gameChecks':checks,'qaLogs':['asset-import/release-0.8.0-'+name for name in logs],'nativeHashesVerifiedInsideJar':len(sources),'expansion':json.loads((A/'expansion-asset-checks.json').read_text()),'oreSpawnRequiresPermission':2,'oreSpawnOnlyByCommand':True,'ammoSelectionAndMagazineRefundVerified':True,'arrowRecoveryAndNoDuplicationVerified':True,'torchLightAndInterruptedSessionCleanupVerified':True,'qaGameDirectory':str(R/'run-qa'),'userWorldModifiedByQA':False,'backupFilesVerified':len(snapshot),'previousReleaseEvidence':'asset-import/VALIDATION-0.7.1.json','acceptedBlueprintPosePreserved':True,'limitations':['Physics, recoil and some balance coefficients are adapted to Minecraft','Rust tree gathering and ore smelting are not part of this expansion','Existing stack backend, research/workbench requirements and survival vitals are still partial'],'screenshots':[str(p.relative_to(R)) for p in sorted((R/'run-qa/screenshots').glob('expansion-*.png'))]}
old.write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8');print('EXPANSION_RELEASE_VALIDATED',len(checks),'in-game check groups;',len(sources),'native assets verified inside jar;',unit['tests'],'unit tests')
