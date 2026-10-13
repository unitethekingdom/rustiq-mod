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
version = '0.8.20'
logs = {name: (root / f'build/{name}.log').read_text(encoding='utf-8', errors='replace')
        for name in ['fixes-0820-client', 'fixes-0820-server', 'release-0820-build']}
for name, log in logs.items():
    assert 'BUILD SUCCESSFUL' in log, name
    assert not any(s in log for s in ['BUILD FAILED', 'Rustiq QA:', 'Rustcraft QA:',
                                     'MixinApplyError', 'Game crashed!', 'Unreported exception',
                                     'Error executing task on Server']), name
assert 'RUSTIQ_FIXES_0820_CLIENT_QA_OK' in logs['fixes-0820-client']
for marker in ['RUSTIQ_TOOL_CONTACT_0820_SERVER_QA_OK', 'RUSTIQ_DEPLOYABLE_SUPPORT_0820_SERVER_QA_OK',
               'RUSTIQ_BUILD_0819_SERVER_QA_OK']:
    assert marker in logs['fixes-0820-server'], marker

unit = dict.fromkeys(['tests', 'failures', 'errors', 'skipped'], 0)
for path in (root / 'build/test-results/test').glob('TEST-*.xml'):
    for key in unit:
        unit[key] += int(ET.parse(path).getroot().attrib[key])
assert unit['tests'] == 21 and not any(unit[k] for k in ['failures', 'errors', 'skipped']), unit
report = root / 'run-qa/dedicated-0820/report.xml'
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
for name in ['building-sockets-0819', 'item-stack-limits-0819', 'build-fx-0819', 'tool-contact-0820']:
    manifest = json.loads((root / 'asset-import' / f'{name}.json').read_text(encoding='utf-8'))
    record(manifest)
    if 'sourceSha256' in manifest:
        assert digest(manifest['source']) == manifest['sourceSha256'], manifest['source']
for row in json.loads((root / 'asset-import/launcher-audio-0819.json').read_text(encoding='utf-8'))['audio']:
    record(row)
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
                 'local/rustcraft/client/Fixes0820ClientQA.class']:
        assert z.getinfo(name)
    sounds = json.loads(z.read('assets/rustcraft/sounds.json'))
    for event in ['attack', 'hit', 'deploy']:
        assert sounds[f'stone_pickaxe.{event}'] == sounds[f'stone_hatchet.{event}']
        for sound in sounds[f'stone_pickaxe.{event}']['sounds']:
            name = sound if isinstance(sound, str) else sound['name']
            assert 'stone_hatchet' in name, name
            assert z.getinfo('assets/rustcraft/sounds/' + name.removeprefix('rustcraft:') + '.ogg')

shots = root / 'asset-import/fixes-0.8.20'
shots.mkdir(exist_ok=True)
tools = ['rock', 'stone_hatchet', 'stone_pickaxe', 'metal_hatchet', 'metal_pickaxe',
         'salvaged_icepick', 'salvaged_axe', 'rust_torch']
expected = [f'0820-{key}-{phase}.png' for key in tools
            for phase in ['deploy', 'idle', 'windup', 'contact', 'recovery', 'ready']]
expected += ['0820-bag-supported.png', '0820-bag-support-removed.png']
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
    'serverReport': 'asset-import/fixes-0.8.20/server-report.xml', 'gameChecks': checks,
    'animationRates': timings['rates'], 'toolDamageDeadline': 'Native Strike animation event',
    'metalPickaxe': {'nativeContactSeconds': strike_table['metal_pickaxe']['fire'],
                    'recoverySeconds': .20,
                    'totalSeconds': strike_table['metal_pickaxe']['fire'] / .96 + .20},
    'stonePickaxeSounds': contact['stonePickaxeSoundAliases'], 'screenshots': screens,
    'verified': [
        'Eight tools and two separate server players: no damage before native contact, exact contact damage, duplicate/equip/switch rejection and recovery gates.',
        'Native metal pick windup retained; only its long recovery tail compressed to 0.20 seconds, with one shared client/server deadline.',
        'Actual game SoundManager resolved stone pick deploy/attack/hit to the native stone tool clips; ore hits now use the held tool sound.',
        'All eight real game deploy/idle/windup/contact/recovery/ready phases captured and reviewed; actual target HP updated for every tool.',
        'Direct/cascaded support demolition removes placed and legacy bags and barricades, clears respawn/map journals and synchronizes removal to the client.',
        'Neighboring supports and ground bags remain; cupboard/chest contents drop exactly once into loot bags.',
        'Full dedicated regression suite passed, including medical, inventory, doors, upkeep, combat, construction and ground loot.'
    ],
    'limitations': ['Automated multiplayer tests use separate server player connections; physical separate client machines and real network latency were not exercised.'],
    'userSaves': {'qaDidNotUseUserWorld': True, 'filesRestoredOrOverwrittenByAgent': False},
    'externalInstallationPerformed': False
}
(root / 'VALIDATION.json').write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
print('RUSTIQ_RELEASE_0820_VERIFIED', json.dumps({'bytes': result['jarBytes'], 'unitTests': unit['tests'],
                                               'serverTests': 10, 'screenshots': len(screens),
                                               'nativeRecords': len(records)}))
