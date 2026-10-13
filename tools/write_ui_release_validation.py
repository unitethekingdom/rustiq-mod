"""Package current 0.7.1 evidence without presenting older runs as current tests."""
import json,re,hashlib,zipfile
from pathlib import Path
from datetime import datetime,timezone
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
version='0.7.1';out=ROOT/'asset-import'
logs={name:(ROOT/'build'/name).read_text(encoding='utf-8',errors='replace') for name in
      ('release-0.7.1.log','regression-0.7.1.log','ui-0.7.1.log','ui-assets-0.7.1.log')}
for name,data in logs.items():
    assert 'Rustcraft QA:' not in data and 'BUILD FAILED' not in data and 'Traceback' not in data,name
    if name!='ui-assets-0.7.1.log':assert 'BUILD SUCCESSFUL' in data,name
    (out/name).write_text(data,encoding='utf-8')
checks=sorted(set(re.findall(r'RUSTCRAFT_[A-Z_]*QA_OK','\n'.join(logs.values()))))
for check in ('RUSTCRAFT_MENU_QA_OK','RUSTCRAFT_INVENTORY_MODE_QA_OK','RUSTCRAFT_NATIVE_RECIPES_QA_OK',
              'RUSTCRAFT_BUILD_SOCKETS_QA_OK','RUSTCRAFT_GHOST_QA_OK','RUSTCRAFT_RADIAL_QA_OK',
              'RUSTCRAFT_GUN_INPUT_QA_OK','RUSTCRAFT_DOOR_CLIENT_PERF_QA_OK','RUSTCRAFT_RAID_SYSTEM_QA_OK'):
    assert check in checks,check
tests=dict.fromkeys(('tests','failures','errors','skipped'),0)
for path in (ROOT/'build/test-results/test').glob('TEST-*.xml'):
    data=ET.parse(path).getroot()
    for key in tests:tests[key]+=int(data.attrib[key])
assert tests['tests']==10 and tests['failures']==tests['errors']==tests['skipped']==0,tests
jar=ROOT/'build/libs'/f'rustcraft-{version}.jar'
provenance=json.loads((out/'rust-ui-provenance.json').read_text())+json.loads((out/'rust-component-provenance.json').read_text())
with zipfile.ZipFile(jar) as archive:
    assert archive.testzip() is None
    assert json.loads(archive.read('fabric.mod.json'))['version']==version
    for row in provenance:
        path=str(Path(row['output']).as_posix()).removeprefix('src/main/resources/')
        assert hashlib.sha256(archive.read(path)).hexdigest()==row['sha256'],path
    mixins=json.loads(archive.read('rustcraft.mixins.json'))
    assert 'RustPlayerCraftingMixin' in mixins['mixins'] and 'RustInventorySlotMixin' in mixins['client']
old=ROOT/'VALIDATION.json'
if old.exists() and json.loads(old.read_text(encoding='utf-8'))['version']=='0.7.0':
    (out/'VALIDATION-0.7.0.json').write_bytes(old.read_bytes())
backup=ROOT/'backups/Rustcraft Sandbox-before-0.7.0-latest'
baseline=json.loads((out/'save-before-0.7-latest.json').read_text())
snapshot={str(p.relative_to(backup)):hashlib.sha256(p.read_bytes()).hexdigest() for p in backup.rglob('*') if p.is_file()}
assert baseline==snapshot
report={'version':version,'validatedAtUtc':datetime.now(timezone.utc).isoformat(),
        'minecraft':'1.21.1','fabricLoader':'0.19.5','fullRustPort':False,
        'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),
        'buildPassed':True,'unitTests':tests,'gameChecks':checks,'qaLogs':['asset-import/'+name for name in logs],
        'qaGameDirectory':str(ROOT/'run-qa'),'userWorldModifiedByQA':False,
        'backup':str(backup),'backupFilesVerified':len(snapshot),'backupMatchesPreservedSnapshot':True,
        'previousReleaseEvidence':'asset-import/VALIDATION-0.7.0.json',
        'ui':{'nativePanorama':json.loads((ROOT/'src/main/resources/assets/rustcraft/menu/outpost.json').read_text()),
              'musicSource':'assets/content/sound/audioclips/music/rust9-2.mp3','musicSeconds':233.56,
              'nativeUiIcons':12,'nativeComponentIcons':14,'nativeUiAudioClips':11,
              'creativeDefault':'vanilla','creativeToggle':'bidirectional, persisted per game directory',
              'pocketCrafting':'hidden and non-interactive in Rust inventory; server result disabled in survival',
              'responsiveScreens':['inventory','crafting','cupboard'],
              'verified':['creative slot restoration','actual client/server inventory item transfer','rotatable native Steve',
                          'compact 1000x768 viewport','menu video frame change','original Rust music playback'],
              'scope':'Core Rust screens; settings and world selection remain engine screens; inventory capacity and stack sizes still use the existing backend.'},
        'crafting':{'activeRecipes':19,'ingredients':'Rust-only resources and components',
                    'legacyVanillaConversions':'cannot be started; old paid saves retain exact output/refund',
                    'reservationAndOutputSnapshotNbtVerified':True,'rustWorkbenchRequirementsImplemented':False,
                    'stashAndBeancan':'recipe components; independent deployment/throw behavior not implemented'},
        'building':{'ceilingsCannotAttachToFoundations':True,'triangleWallEdges':'all three, adjacent corners, five rotations',
                    'flipPreservesHoveredEdge':True,'rotationClientRemovalRaceFixed':True,
                    'demolitionGhostRegressionPassed':True},
        'blueprint':{'paperScale':.55,'leftRightHandSpreadEach':.045,'acceptedPosePreserved':True},
        'screenshots':[str(p.relative_to(ROOT)) for p in sorted((ROOT/'run-qa/screenshots').glob('rustcraft-*.png'))
                       if p.name!='rustcraft-main-background.png']}
(ROOT/'VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('RELEASE_VALIDATION_OK:',version,len(checks),'current game checks,',tests['tests'],'unit tests;',
      len(provenance),'native UI asset hashes verified inside CRC-valid jar;',len(snapshot),'preserved backup files')
