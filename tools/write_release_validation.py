"""Package the observed 0.7 QA evidence and verify the final JAR and preserved save copy."""
import hashlib
import json
import re
import xml.etree.ElementTree as ET
import zipfile
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'asset-import'
release = ROOT / 'build/release-auth-0.7.log'
assert 'BUILD SUCCESSFUL' in release.read_text(encoding='utf-8', errors='replace'), 'Final build has not succeeded'
logs = {
    'qa-0.7-release.log': release.read_text(encoding='utf-8', errors='replace'),
    'qa-0.7-migration.log': (ROOT/'build/final-0.7.log').read_text(encoding='utf-8', errors='replace').split('> Task :runRaidSmoke')[0],
    'qa-0.7-regression.log': (ROOT/'build/full-0.7.log').read_text(encoding='utf-8', errors='replace').split('> Task :runMigrationSmoke')[0],
    'qa-0.7-native.log': (ROOT/'build/release-0.7.log').read_text(encoding='utf-8', errors='replace').split('> Task :runRaidSmoke')[0],
    'qa-0.7-assets.log': (ROOT/'build/assets-0.7.log').read_text(encoding='utf-8', errors='replace'),
    'qa-0.7-weapons.log': (ROOT/'build/weapons-0.7.log').read_text(encoding='utf-8', errors='replace')
}
for filename, data in logs.items():
    assert 'Rustcraft QA:' not in data and 'FAILURE:' not in data, filename
    (OUT/filename).write_text(data, encoding='utf-8')
checks = sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK', '\n'.join(logs.values()))))
for check in ('RUSTCRAFT_RAID_SYSTEM_QA_OK', 'RUSTCRAFT_RAID_UI_QA_OK', 'RUSTCRAFT_GHOST_QA_OK',
              'RUSTCRAFT_SPLASH_CRAFT_QA_OK', 'RUSTCRAFT_MIGRATION_QA_OK', 'RUSTCRAFT_GUN_INPUT_QA_OK',
              'RUSTCRAFT_DOUBLE_DOORS_QA_OK', 'RUSTCRAFT_DOOR_UI_QA_OK', 'RUSTCRAFT_CROUCH_QA_OK'):
    assert check in checks, check
tests = dict.fromkeys(('tests', 'failures', 'errors', 'skipped'), 0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    suite = ET.parse(path).getroot()
    for key in tests:
        tests[key] += int(suite.attrib[key])
assert tests['tests'] == 8 and tests['failures'] == tests['errors'] == tests['skipped'] == 0, tests
jar = ROOT / 'build/libs/rustcraft-0.7.0.jar'
with zipfile.ZipFile(jar) as archive:
    assert archive.testzip() is None
    mod = json.loads(archive.read('fabric.mod.json'))
    assert mod['version'] == '0.7.0'
    assert b'AUTHORIZED' in archive.read('local/rustcraft/raid/RaidEntity.class')
    for name in ('rocket_launcher', 'rocket', 'satchel', 'c4', 'cupboard'):
        folder = 'weapons' if name == 'rocket_launcher' else 'addons'
        assert 'assets/rustcraft/rust/'+folder+'/'+name+'.json' in archive.namelist()
backup = ROOT/'backups/Rustcraft Sandbox-before-0.7.0-latest'
baseline = json.loads((OUT/'save-before-0.7-latest.json').read_text())
snapshot = {str(p.relative_to(backup)): hashlib.sha256(p.read_bytes()).hexdigest()
            for p in backup.rglob('*') if p.is_file()}
assert snapshot == baseline
report = {
    'version': '0.7.0', 'validatedAtUtc': datetime.now(timezone.utc).isoformat(),
    'minecraft': '1.21.1', 'fabricLoader': '0.19.5', 'fullRustPort': False,
    'jar': str(jar), 'jarBytes': jar.stat().st_size, 'sha256': hashlib.sha256(jar.read_bytes()).hexdigest(),
    'buildPassed': True, 'unitTests': tests, 'gameChecks': checks,
    'qaLogs': ['asset-import/'+name for name in logs],
    'qaGameDirectory': 'D:\\rust-in-minecraft\\run-qa',
    'backup': str(backup), 'backupFilesVerified': len(snapshot), 'backupMatchesPreservedSnapshot': True,
    'savedWorldMigration': {'copiedWorld': 'Rustcraft Migration QA7', 'piecesBefore': 12, 'piecesAfter': 12,
                           'verified': ['owners', 'grades', 'health', 'door and lock state', 'collision cells']},
    'liveWorldHashComparison': 'Not asserted: user is playing the live world during verification; QA uses a separate game directory.',
    'buildingModels': 45, 'weapons': ['AK', 'Semi-Automatic Rifle', 'Rocket Launcher'],
    'sourceAnimationClips': {'AK': 8, 'SAR': 8, 'Rocket Launcher': 8},
    'nativeAssetValidation': ['verify_assets.py', 'verify_weapons.py', 'verify_native_additions.py', 'verify_raid_assets.py'],
    'raid': {'items': ['Rocket Launcher', 'Basic Rocket', 'C4', 'Satchel'],
             'verified': ['swept projectile impact', 'ammo and six-second reload', 'attached explosive fuse',
                          'satchel dud and relight persistence', 'all 15 explosive/grade direct raid counts',
                          'adjacent rocket splash', 'C4 attachment-only building damage', 'mob damage and cover',
                          'fractional building damage', 'client cleanup of standalone foundation demolition'],
             'stoneMetalArmoredDirectHits': {'rocket': [4, 8, 15], 'c4': [2, 4, 8]},
             'effects': 'Native Rust albedo/emissive texture sheets and AudioClips; Minecraft particle motion and lighting.',
             'resistanceAndFalloff': 'approximate'},
    'cupboard': {'slots': 24, 'resourceStackLimit': 64, 'onePerConnectedBuilding': True,
                 'verified': ['inventory and authorization NBT', 'synced client privilege in survival',
                              'authorized preview allowed and unauthorized denied', '24 real server hours of upkeep',
                              'unprotected stone decay', 'unloaded chunk queries do not force loading'],
                 'offlineProgression': False, 'upkeepTaxAndExposure': 'approximate'},
    'wallSides': 'Soft side follows local +Z and changes when the wall is flipped; tool damage and bullet resistance are approximate.',
    'ui': ['HP/water/food HUD', 'building privilege and protection time', 'inventory with rotatable native Steve',
           'craft categories/search', '19 timed recipes with saved queue and cancellation/refund',
           'cupboard storage/upkeep/authorization', 'Rust-style title and pause menus'],
    'uiScope': 'Core screens styled after Rust; Minecraft settings, world selection and workbench remain vanilla.',
    'blueprint': {'paperScale': .55, 'leftRightHandSpreadEach': .045, 'acceptedPosePreserved': True},
    'doorPerformance': {'closedFps': [55, 56], 'openFps': [58, 60], 'fpsCap': 60,
                        'renderDistanceChunks': 5, 'cachedCollisionBuildsIn10000Queries': 0,
                        'scope': 'This machine in QA with another Minecraft session running; older isolated 0.7 checks reached 59..60/60..60.'},
    'screenshots': [str(p.relative_to(ROOT)) for p in sorted((ROOT/'run-qa/screenshots').glob('rustcraft-*.png'))]
}
(ROOT/'VALIDATION.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
print('RELEASE_VALIDATION_OK:', report['version'], len(checks), 'game checks,', tests['tests'], 'unit tests;',
      'CRC-valid jar', jar.stat().st_size, 'bytes; preserved backup', len(snapshot), 'files')
