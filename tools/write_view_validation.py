from pathlib import Path
from datetime import datetime, timezone
import hashlib, json, re, zipfile, xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
version = '0.8.1'
log_path = root / 'build/view-regression-release.log'
log = log_path.read_text(encoding='utf-8', errors='replace')
assert 'BUILD SUCCESSFUL' in log and 'BUILD FAILED' not in log and 'Rustcraft QA:' not in log
final_view = (root / 'build/view-final.log').read_text(encoding='utf-8', errors='replace')
assert 'BUILD SUCCESSFUL' in final_view and 'Rustcraft QA:' not in final_view and 'RUSTCRAFT_VIEW_UI_QA_OK' in final_view
log += '\n' + final_view
checks = sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK', log)))
for token in ['RUSTCRAFT_VIEW_UI_QA_OK', 'RUSTCRAFT_BOW_REDRAW_QA_OK', 'RUSTCRAFT_MUZZLE_QA_OK',
              'RUSTCRAFT_EXPANSION_SERVER_QA_OK', 'RUSTCRAFT_EXPANSION_CLIENT_QA_OK',
              'RUSTCRAFT_EXPANSION_EXTRA_QA_OK', 'RUSTCRAFT_MINING_QA_OK',
              'RUSTCRAFT_RAID_SYSTEM_QA_OK', 'RUSTCRAFT_RAID_UI_QA_OK',
              'RUSTCRAFT_INVENTORY_MODE_QA_OK', 'RUSTCRAFT_BUILD_SOCKETS_QA_OK']:
    assert token in checks, token
unit = dict.fromkeys(['tests', 'failures', 'errors', 'skipped'], 0)
for path in (root / 'build/test-results/test').glob('TEST-*.xml'):
    suite = ET.parse(path).getroot()
    for key in unit:
        unit[key] += int(suite.attrib[key])
assert unit['tests'] == 10 and not (unit['failures'] or unit['errors'] or unit['skipped'])
records = []
for name in ['expansion-provenance.json', 'expansion-audio-provenance.json', 'rust-ui-provenance.json', 'rust-component-provenance.json']:
    records += json.loads((root / 'asset-import' / name).read_text(encoding='utf-8'))
jar = root / f'build/libs/rustcraft-{version}.jar'
with zipfile.ZipFile(jar) as archive:
    assert archive.testzip() is None
    assert json.loads(archive.read('fabric.mod.json'))['version'] == version
    for record in records:
        path = record['output'].replace('\\', '/').removeprefix('src/main/resources/')
        assert hashlib.sha256(archive.read(path)).hexdigest() == record['sha256'], path
backup = root / 'backups/Rustcraft Sandbox-before-0.7.0-latest'
snapshot = {str(p.relative_to(backup)): hashlib.sha256(p.read_bytes()).hexdigest() for p in backup.rglob('*') if p.is_file()}
assert snapshot == json.loads((root / 'asset-import/save-before-0.7-latest.json').read_text())
report_path = root / 'VALIDATION.json'
report = json.loads(report_path.read_text(encoding='utf-8'))
if report['version'] != version:
    (root / 'asset-import' / ('VALIDATION-' + report['version'] + '.json')).write_bytes(report_path.read_bytes())
saved_log = root / f'asset-import/release-{version}-view-regression.log'
saved_log.write_text(log, encoding='utf-8')
report.update(version=version, validatedAtUtc=datetime.now(timezone.utc).isoformat(), jar=str(jar),
              jarBytes=jar.stat().st_size, sha256=hashlib.sha256(jar.read_bytes()).hexdigest(), buildPassed=True,
              unitTests=unit, gameChecks=checks, qaLogs=[str(saved_log.relative_to(root))],
              nativeHashesVerifiedInsideJar=len(records), backupFilesVerified=len(snapshot),
              previousReleaseEvidence='asset-import/VALIDATION-0.8.0.json',
              viewFixes={'heldRmbBowRedraw': True, 'loadedCrossbowArrow': True,
                        'sightsAndHandPosesVisuallyInspected': True, 'revolverHipOffsetMeters': -0.04,
                        'closeMuzzleWallAndMobCollisionVerified': True,
                        'nonoverlappingInventorySlotsAndScrolledRecipeClicksVerified': True,
                        'viewportChecks': [[1280,720,2], [916,611,2], [640,480,3]],
                        'qaUsesSubagents': False},
              screenshots=[str(p.relative_to(root)) for p in sorted((root / 'run-qa/screenshots').glob('view-*.png'))])
report_path.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
print('VIEW_RELEASE_VALIDATED', len(checks), 'game check groups;', len(records), 'native hashes;', unit['tests'], 'unit tests')
