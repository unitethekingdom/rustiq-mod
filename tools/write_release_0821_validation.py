"""Verify release resources, native contact/sound provenance and completed game QA."""
from pathlib import Path
from datetime import datetime, timezone
import ast
import hashlib
import json
import re
import shutil
import zipfile
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
version = '0.8.21'
logs = {name: (root / f'build/{name}.log').read_text(encoding='utf-8', errors='replace')
        for name in ['tool-pace-0821-client', 'tool-pace-0821-server', 'release-0821-build']}
for name, log in logs.items():
    assert 'BUILD SUCCESSFUL' in log, name
    assert not any(s in log for s in ['BUILD FAILED', 'Rustiq QA:', 'Rustcraft QA:',
                                     'MixinApplyError', 'Game crashed!', 'Unreported exception',
                                     'Error executing task on Server']), name
assert 'RUSTIQ_TOOLS_0821_CLIENT_QA_OK' in logs['tool-pace-0821-client']
for marker in ['RUSTIQ_TOOL_CONTACT_0821_SERVER_QA_OK', 'RUSTIQ_DEPLOYABLE_SUPPORT_0820_SERVER_QA_OK',
               'RUSTIQ_BUILD_0819_SERVER_QA_OK']:
    assert marker in logs['tool-pace-0821-server'], marker

unit = dict.fromkeys(['tests', 'failures', 'errors', 'skipped'], 0)
for path in (root / 'build/test-results/test').glob('TEST-*.xml'):
    for key in unit:
        unit[key] += int(ET.parse(path).getroot().attrib[key])
assert unit['tests'] == 21 and not any(unit[k] for k in ['failures', 'errors', 'skipped']), unit
report = root / 'run-qa/dedicated-0821/report.xml'
server = ET.parse(report).getroot()
assert len(server.findall('.//testcase')) == 10
assert not server.findall('.//failure') and not server.findall('.//error')

def digest(path):
    return hashlib.sha256((root / path).read_bytes()).hexdigest()

records = {}

def record(row):
    path = row['output'].replace('\\', '/')
    assert digest(path) == row['sha256'], path
    records[path] = row['sha256']

tree = ast.parse((root / 'tools/write_release_0813_validation.py').read_text(encoding='utf-8'))
manifests = next(ast.literal_eval(n.value) for n in tree.body if isinstance(n, ast.Assign)
                 and any(isinstance(t, ast.Name) and t.id == 'manifests' for t in n.targets))
for name in manifests + ['interface-icons-0817', 'stone-pick-sounds-0820']:
    for row in json.loads((root / 'asset-import' / f'{name}.json').read_text(encoding='utf-8')):
        record(row)
timings = json.loads((root / 'asset-import/animation-durations-0819.json').read_text(encoding='utf-8'))
record(timings)
for row in timings['sources']:
    assert digest(row['path']) == row['sha256']
for name in ['building-sockets-0819', 'item-stack-limits-0819', 'build-fx-0819', 'tool-contact-0820', 'tool-pacing-0821']:
    manifest = json.loads((root / 'asset-import' / f'{name}.json').read_text(encoding='utf-8'))
    record(manifest)
    if 'sourceSha256' in manifest:
        assert digest(manifest['source']) == manifest['sourceSha256'], manifest['source']
for row in json.loads((root / 'asset-import/launcher-audio-0819.json').read_text(encoding='utf-8'))['audio']:
    record(row)
pacing = json.loads((root / 'asset-import/tool-pacing-0821.json').read_text(encoding='utf-8'))
assert pacing['profiles'] == json.loads((root / pacing['output']).read_text(encoding='utf-8'))
contact = json.loads((root / 'asset-import/tool-contact-0820.json').read_text(encoding='utf-8'))
strike_table = json.loads((root / contact['output']).read_text(encoding='utf-8'))
assert strike_table == contact['nativeStrikeTimes']

jar = root / f'build/libs/rustiq-{version}.jar'
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    mod = json.loads(z.read('fabric.mod.json'))
    assert mod['version'] == version and mod['name'] == 'Rustiq'
    for p in (root / 'src/main/resources').rglob('*'):
        if not p.is_file() or p.name == 'fabric.mod.json':
            continue
        name = p.relative_to(root / 'src/main/resources').as_posix()
        if p.name.endswith('.mixins.json'):
            data = json.loads(z.read(name))
            assert z.read(data.pop('refmap'))
            assert data == json.loads(p.read_text(encoding='utf-8')), name
        else:
            assert z.read(name) == p.read_bytes(), name
    for path, sha in records.items():
        if path.startswith('src/main/resources/'):
            assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest() == sha, path
    for name in ['local/rustcraft/raid/DeployableSupport.class', 'local/rustcraft/weapon/AnimationPace.class',
                 'local/rustcraft/build/DedicatedDeployableSupportQA.class',
                 'local/rustcraft/client/Tools0821ClientQA.class']:
        assert z.getinfo(name)
    sounds = json.loads(z.read('assets/rustcraft/sounds.json'))
    for event in ['attack', 'hit', 'deploy']:
        assert sounds[f'stone_pickaxe.{event}'] == sounds[f'stone_hatchet.{event}']
        for sound in sounds[f'stone_pickaxe.{event}']['sounds']:
            name = sound if isinstance(sound, str) else sound['name']
            assert 'stone_hatchet' in name, name
            assert z.getinfo('assets/rustcraft/sounds/' + name.removeprefix('rustcraft:') + '.ogg')

shots = root / 'asset-import/tools-0.8.21'
shots.mkdir(exist_ok=True)
tools = ['rock', 'stone_hatchet', 'stone_pickaxe', 'metal_hatchet', 'metal_pickaxe',
         'salvaged_icepick', 'salvaged_axe', 'rust_torch']
expected = [f'0821-{key}-{phase}.png' for key in tools for phase in ['deploy', 'idle']]
expected += [f'0821-{key}-{swing}-{phase}.png' for key in tools for swing in ['first', 'second']
             for phase in ['windup', 'contact', 'follow-through', 'recovery', 'recovery-late', 'ready']]
for name in expected:
    source = root / 'run-qa/screenshots' / name
    assert source.exists() and source.stat().st_size > 10000, name
    shutil.copy2(source, shots / name)
shutil.copy2(report, shots / 'server-report.xml')
for name in logs:
    shutil.copy2(root / f'build/{name}.log', shots / f'{name}.log')
screens = [{'path': (shots / name).relative_to(root).as_posix(),
            'sha256': digest((shots / name).relative_to(root))} for name in expected]

previous = json.loads((root / 'VALIDATION.json').read_text(encoding='utf-8'))
if previous['version'] != version:
    shutil.copyfile(root / 'VALIDATION.json', root / 'asset-import' / f"VALIDATION-{previous['version']}.json")
checks = sorted(set(re.findall(r'RUST(?:IQ|CRAFT)_[A-Z_0-9]*QA_OK', '\n'.join(logs.values()))))
result = {
    'version': version, 'productName': 'Rustiq', 'jar': str(jar), 'jarBytes': jar.stat().st_size,
    'sha256': hashlib.sha256(jar.read_bytes()).hexdigest(),
    'validatedAtUtc': datetime.now(timezone.utc).isoformat(), 'buildPassed': True, 'unitTests': unit,
    'nativeAndGeneratedHashesVerifiedInsideJar': len(records), 'qaDirectory': 'run-qa',
    'qaUsesSubagents': False, 'serverTestsRerun': True, 'serverTestsPassed': 10,
    'serverReport': 'asset-import/tools-0.8.21/server-report.xml', 'gameChecks': checks,
    'animationRates': timings['rates'], 'toolDamageDeadline': 'Native Strike animation event',
    'toolPlaybackProfiles': pacing['profiles'], 'completeNativeClipsAtUniformSpeed': True,
    'stonePickaxeSounds': contact['stonePickaxeSoundAliases'], 'screenshots': screens,
    'verified': [
        'Six local Rust melee prefab repeatDelay values drive complete tool animations and server cadence; metal pick deployDelay is one second.',
        'Metal pick contact accelerated to approximately 0.32 seconds; the full original 2.625-second clip is played uniformly over 1.50 seconds, with no compressed recovery segment.',
        'Eight tools and two server players: exact native contact, no early damage, full recovery/deploy gates, duplicate requests and switch cancellation.',
        'Eight actual game tool deploy/idle views and two complete consecutive swings each reviewed, including native follow-through and late recovery; both hits damage real targets.',
        'Dedicated medical, combat, building, inventory, support demolition and ground loot regression tests passed; medicine, weapons, rock and torch retained their timing.'
    ],
    'limitations': ['Automated multiplayer tests use separate server player connections; physical separate client machines and real network latency were not exercised.'],
    'userSaves': {'qaDidNotUseUserWorld': True, 'filesRestoredOrOverwrittenByAgent': False},
    'externalInstallationPerformed': False
}
(root / 'VALIDATION.json').write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
print('RUSTIQ_RELEASE_0821_VERIFIED', json.dumps({'bytes': result['jarBytes'], 'unitTests': unit['tests'],
                                               'serverTests': 10, 'screenshots': len(screens),
                                               'nativeRecords': len(records)}))
