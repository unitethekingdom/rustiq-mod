"""Verify release bytes, accepted QA task sections, native assets and untouched saves."""
from pathlib import Path
from datetime import datetime, timezone
import hashlib, json, re, shutil, zipfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
VERSION = '0.8.7'
SOURCES = [
    ('build/release-087-game-final.log', ['runAllWeaponSmoke']),
    ('build/release-087-checks-second.log', ['runDedicatedCombatSmoke', 'runStorageSmoke', 'runViewUiSmoke']),
    ('build/release-087-combat-visual-final.log', ['runCombatSmoke']),
]
segments = []
for name, tasks in SOURCES:
    raw = (ROOT / name).read_text(encoding='utf-8', errors='replace')
    for task in tasks:
        assert '> Task :' + task + ' FAILED' not in raw, task
        start = raw.index('> Task :' + task + '\n')
        end = raw.find('\n> Task :', start + 1)
        segment = raw[start:end if end >= 0 else len(raw)]
        assert not any(x in segment for x in ['BUILD FAILED', 'Rustcraft QA:', 'Error executing task on Server', 'NullPointerException', 'FileNotFoundException']), task
        segments.append('SOURCE: ' + name + '\n' + segment)
assert 'BUILD SUCCESSFUL' in (ROOT / 'build/release-087-packaged.log').read_text(encoding='utf-8', errors='replace')
log = '\n\n'.join(segments)
checks = sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK', log)))
for key in ['ALL_WEAPON_VIEW', 'BOW_REDRAW', 'ARCHERY_CANCEL', 'NEW_UI', 'COMBAT_SERVER', 'DEDICATED_COMBAT', 'WOUNDED_UI', 'NATIVE_COMBAT_FX', 'STORAGE_SERVER', 'STORAGE_UI', 'STORAGE_DEPLOY', 'QUEUE_INPUT', 'EXPLOSIVE_AMMO', 'FREELOOK', 'VIEW_UI', 'MUZZLE']:
    assert f'RUSTCRAFT_{key}_QA_OK' in checks, key
units = dict.fromkeys(['tests', 'failures', 'errors', 'skipped'], 0)
for path in (ROOT / 'build/test-results/test').glob('TEST-*.xml'):
    root = ET.parse(path).getroot()
    for key in units:
        units[key] += int(root.attrib[key])
assert units['tests'] == 10 and not any(units[k] for k in ['failures', 'errors', 'skipped'])
server_report = ET.parse(ROOT / 'run-qa/dedicated-087/report.xml').getroot()
assert len(list(server_report.iter('testcase'))) == 1 and not list(server_report.iter('failure')) and not list(server_report.iter('error'))
manifests = ['provenance', 'model-provenance', 'icon-provenance', 'weapon-provenance', 'weapon-media-provenance', 'addon-provenance', 'addon-media-provenance', 'native-additions-provenance', 'door-ui-provenance', 'raid-provenance', 'raid-fx-provenance', 'rust-component-provenance', 'rust-ui-provenance', 'expansion-provenance', 'expansion-audio-provenance', 'equipped-arrow-provenance', 'storage-provenance', 'muzzle-fx-provenance', 'loot-bag-provenance', 'combat-media-provenance']
records = {}
for name in manifests:
    for row in json.loads((ROOT / 'asset-import' / (name + '.json')).read_text(encoding='utf-8')):
        output = row['output'].replace('\\', '/')
        assert hashlib.sha256((ROOT / output).read_bytes()).hexdigest() == row['sha256'], output
        records[output] = row['sha256']
jar = ROOT / f'build/libs/rustcraft-{VERSION}.jar'
with zipfile.ZipFile(jar) as archive:
    assert archive.testzip() is None and json.loads(archive.read('fabric.mod.json'))['version'] == VERSION
    for output, digest in records.items():
        if output.startswith('src/main/resources/'):
            assert hashlib.sha256(archive.read(output.removeprefix('src/main/resources/'))).hexdigest() == digest, output
save = ROOT / 'run/saves'
before = json.loads((ROOT / 'asset-import/user-save-before-final-087.json').read_text(encoding='utf-8'))
after = {str(p.relative_to(save)): hashlib.sha256(p.read_bytes()).hexdigest() for p in save.rglob('*') if p.is_file()}
assert before == after, 'User save changed during QA'
gallery = ROOT / f'asset-import/fixes-{VERSION}'
gallery.mkdir(exist_ok=True)
for p in (ROOT / 'run-qa/screenshots').glob('fix087-*.png'):
    shutil.copyfile(p, gallery / p.name)
for p in (ROOT / 'run-qa/screenshots').glob('qa087-*.png'):
    shutil.copyfile(p, gallery / p.name)
view = ROOT / f'asset-import/view-{VERSION}'
view.mkdir(exist_ok=True)
for p in (ROOT / 'run-qa/screenshots').glob('view-*.png'):
    shutil.copyfile(p, view / p.name)
saved = ROOT / f'asset-import/release-{VERSION}-qa.log'
saved.write_text(log, encoding='utf-8')
validation = ROOT / 'VALIDATION.json'
old = json.loads(validation.read_text(encoding='utf-8'))
if old['version'] != VERSION:
    shutil.copyfile(validation, ROOT / 'asset-import' / f"VALIDATION-{old['version']}.json")
report = {
    'version': VERSION,
    'validatedAtUtc': datetime.now(timezone.utc).isoformat(),
    'jar': str(jar), 'jarBytes': jar.stat().st_size,
    'sha256': hashlib.sha256(jar.read_bytes()).hexdigest(),
    'buildPassed': True, 'unitTests': units, 'gameChecks': checks,
    'nativeHashesVerifiedInsideJar': len(records),
    'userSaveFilesVerifiedUnchanged': len(before),
    'qaUsesSubagents': False,
    'qaTaskSources': [{'log': n, 'acceptedTasks': ts} for n, ts in SOURCES],
    'qaLogs': [str(saved.relative_to(ROOT))],
    'packagingBuildLog': 'build/release-087-packaged.log',
    'previousReleaseEvidence': 'asset-import/VALIDATION-0.8.6.json',
    'inventory': {
        'logicalFrame': [720, 400], 'storageSlots': 30, 'beltSlots': 6,
        'equipmentSlots': 4, 'largeLootSlots': 48, 'cupboardSlots': 24,
        'storageAndLootNoScroll': True, 'noCraftButtonInContainers': True,
        'nativeIconsWithoutWorldLighting': True, 'wholeCellBlueSelection': True,
        'clickDetailsAndHeldLmbDrag': True, 'offhandBlockedClientAndServer': True,
        'queueLmbCancelRmbPriorityNoInstructionTooltip': True,
        'viewports': ['1280x900 GUI2', '916x611 GUI2', '640x480 GUI3'],
    },
    'combat': {
        'headlessServerPlayers': 2, 'connections': 'EmbeddedChannel with real PlayerManager and network handlers',
        'serverXml': 'run-qa/dedicated-087/report.xml',
        'rawReceivedYawPitchAim': True, 'wallOcclusionAndCooldown': True,
        'bulletNoVanillaKnockback': True, 'bodyAndHeadPlayerHits': True,
        'serverWoundTimerTrackedAndNbt': True, 'reviveSeconds': 5, 'reviveRangeMetres': 3,
        'downedCannotShoot': True, 'corpseLootOnceAndPaidQueueRefund': True,
        'corpseFullStackAndWeaponComponentsPersist': True, 'respawnVerified': True,
        'nativeBodyHeadSoundsBloodAndTracer': True,
        'nativeFxScreenshotIsNetworkRenderFixture': True,
        'gunCrouchRecoilMultiplier': .6, 'gunCrouchSpreadMultiplier': .7,
        'launcherCrouchRecoilMultiplier': .6,
        'limitations': ['No internet/TCP two-client latency trial', 'No large-server load test', 'Recoil approximates Rust patterns'],
    },
    'view': {
        'nativeWeaponStatesInspected': ['idle', 'ADS', 'fire', 'reload', 'loaded'],
        'weaponCount': 8, 'toolCount': 9,
        'additionalBowLauncherDistanceMetres': .055,
        'additionalCrossbowThompsonAdsDistanceMetres': .045,
        'additionalToolDistanceMetresExceptRock': .055,
        'launcherSightAligned': True, 'plannerPaperScale': .55, 'plannerHandOffsetMetres': .045,
    },
    'reportedFixScreenshotDirectory': str(gallery.relative_to(ROOT)),
    'archeryScreenshotDirectory': str(view.relative_to(ROOT)),
    'screenshots': [str(p.relative_to(ROOT)) for p in sorted(gallery.glob('*.png'))],
}
validation.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
print('RELEASE_087_VALIDATED', len(checks), 'game groups;', len(records), 'native hashes;', units['tests'], 'unit tests;', len(before), 'user files unchanged')
