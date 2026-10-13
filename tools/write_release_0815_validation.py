"""Package verification and actual-client screenshots for Rustiq's menu release."""
from pathlib import Path
from datetime import datetime,timezone
import ast,json,hashlib,re,shutil,zipfile
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
version='0.8.15'
client=(root/'build/menu-0815-client.log').read_text(encoding='utf-8',errors='replace')
server=(root/'build/release-0815-server-build.log').read_text(encoding='utf-8',errors='replace')
build=(root/'build/release-0815-final-build.log').read_text(encoding='utf-8',errors='replace')
for log in [client,server,build]:
    assert 'BUILD SUCCESSFUL' in log
    assert not any(s in log for s in ['BUILD FAILED','Rustcraft QA:','MixinApplyError','Game crashed!','Unreported exception'])
assert 'RUSTIQ_MENU_0815_QA_OK' in client
assert 'RUSTCRAFT_0814_MINING_SERVER_QA_OK' in server
unit={k:0 for k in ['tests','failures','errors','skipped']}
for path in (root/'build/test-results/test').glob('TEST-*.xml'):
    for k in unit:unit[k]+=int(ET.parse(path).getroot().attrib[k])
assert unit['tests']==17 and not any(unit[k] for k in ['failures','errors','skipped']),unit
report=ET.parse(root/'run-qa/dedicated-088/report.xml').getroot()
assert len(list(report.iter('testcase')))==7 and not list(report.iter('failure')) and not list(report.iter('error'))
tree=ast.parse((root/'tools/write_release_0813_validation.py').read_text(encoding='utf-8'))
manifests=next(ast.literal_eval(n.value) for n in tree.body if isinstance(n,ast.Assign) and any(isinstance(t,ast.Name) and t.id=='manifests' for t in n.targets))
records={}
for name in manifests:
    for row in json.loads((root/'asset-import'/f'{name}.json').read_text(encoding='utf-8')):
        path=row['output'].replace('\\','/')
        assert hashlib.sha256((root/path).read_bytes()).hexdigest()==row['sha256'],path
        records[path]=row['sha256']
jar=root/f'build/libs/rustiq-{version}.jar'
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    mod=json.loads(z.read('fabric.mod.json'))
    assert mod['version']==version and mod['name']=='Rustiq' and mod['id']=='rustcraft'
    for name in ['RustiqSplashMixin','RustiqFieldMixin','RustiqConnectMixin','RustiqTerrainMixin','RustiqFontMixin']:
        assert z.getinfo(f'local/rustcraft/mixin/{name}.class')
    for p in (root/'src/main/resources').rglob('*'):
        if not p.is_file() or p.name=='fabric.mod.json':continue
        name=p.relative_to(root/'src/main/resources').as_posix()
        if p.name.endswith('.mixins.json'):
            data=json.loads(z.read(name));assert z.read(data.pop('refmap'));assert data==json.loads(p.read_text(encoding='utf-8'))
        else:assert z.read(name)==p.read_bytes(),name
    for path,digest in records.items():
        if path.startswith('src/main/resources/'):
            assert hashlib.sha256(z.read(path.removeprefix('src/main/resources/'))).hexdigest()==digest,path
brand=json.loads((root/'asset-import/rustiq-wordmark.json').read_text(encoding='utf-8'))
assert brand['text']=='Rustiq' and hashlib.sha256((root/brand['source']).read_bytes()).hexdigest()==brand['sourceSha256']
assert hashlib.sha256((root/brand['output']).read_bytes()).hexdigest()==brand['sha256']
shots=root/'asset-import/menus-0.8.15';shots.mkdir(exist_ok=True)
for p in (root/'run-qa/screenshots').glob('0815-*.png'):shutil.copy2(p,shots/p.name)
for suffix in range(3):
    for kind in ['title','controls','controls-scrolled','mouse','audio','graphics','display','chat','servers','address','add-server','server-search','disconnected','progress','terrain','world-loading','message']:
        assert (shots/f'0815-{kind}-{suffix}.png').is_file(),(kind,suffix)
for kind in ['startup-resources','actual-connecting','actual-network-failure','actual-world-loading','pause-world','settings-world']:
    assert (shots/f'0815-{kind}.png').is_file(),kind
screens=[{'path':p.relative_to(root).as_posix(),'bytes':p.stat().st_size,'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in sorted(shots.glob('*.png'))]
old=json.loads((root/'VALIDATION.json').read_text(encoding='utf-8'))
if old['version']!=version:shutil.copyfile(root/'VALIDATION.json',root/'asset-import'/f"VALIDATION-{old['version']}.json")
(root/'asset-import/release-0.8.15-qa.log').write_text(client+'\n'+server+'\n'+build,encoding='utf-8')
result={'version':version,'productName':'Rustiq','internalModId':'rustcraft','validatedAtUtc':datetime.now(timezone.utc).isoformat(),'jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'buildPassed':True,'unitTests':unit,'serverTests':7,'gameChecks':sorted(set(re.findall(r'(?:RUSTCRAFT|RUSTIQ)_[A-Z_0-9]*QA_OK',client+server))),'nativeHashesVerifiedInsideJar':len(records),'qaDirectory':'run-qa','qaUsesSubagents':False,'previousReleaseEvidence':'asset-import/VALIDATION-0.8.14.json','qaTaskSources':['build/menu-0815-client.log','build/release-0815-server-build.log','build/release-0815-final-build.log'],'visualChanges':True,'guiVariants':[{'width':1280,'height':720,'guiScale':2},{'width':916,'height':611,'guiScale':2},{'width':640,'height':480,'guiScale':3}],'screenshots':screens,'brandAssetProvenance':'asset-import/rustiq-wordmark.json','verified':['Rustiq wordmark without Rust symbol and without My Worlds; Play opens server browser.','Only useful bindings; scaled button clicks, key remap and Rust-default reset.','Actual sound options update and persistent client settings.','Server list and search, address validation and cancellation.','Real network connect, connection cancellation and refused socket error.','Real QA world load, pause and settings over world; startup resources screen.','Ore, medical, inventory, loot, combat, construction and multiplayer server regressions.'],'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False},'externalInstallationPerformed':False}
(root/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTIQ_RELEASE_0815_VERIFIED',json.dumps({'jarBytes':result['jarBytes'],'unitTests':unit['tests'],'serverTests':7,'nativeAssets':len(records),'screenshots':len(screens)}))
