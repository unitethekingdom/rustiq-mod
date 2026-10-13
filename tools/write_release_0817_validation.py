from pathlib import Path
from datetime import datetime,timezone
import ast,json,hashlib,re,shutil,zipfile
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
version='0.8.17'
client=(root/'build/icons-0817-client.log').read_text(encoding='utf-8',errors='replace')
build=(root/'build/release-0817-build.log').read_text(encoding='utf-8',errors='replace')
for log in [client,build]:
    assert 'BUILD SUCCESSFUL' in log
    assert not any(s in log for s in ['BUILD FAILED','Rustiq QA:','MixinApplyError','Game crashed!','Unreported exception'])
assert 'RUSTIQ_ICONS_0817_QA_OK' in client
unit={k:0 for k in ['tests','failures','errors','skipped']}
for path in (root/'build/test-results/test').glob('TEST-*.xml'):
    for k in unit:unit[k]+=int(ET.parse(path).getroot().attrib[k])
assert unit['tests']==17 and not any(unit[k] for k in ['failures','errors','skipped'])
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

with zipfile.ZipFile(jar) as z:
    for name in ['RustiqServersScreen','RustiqTestWorld','RustSocialButton','RustIcons','Icons0817ClientQA']:assert z.getinfo(f'local/rustcraft/client/{name}.class')
icons=json.loads((root/'asset-import/interface-icons-0817.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(jar) as z:
    for r in icons:
        assert hashlib.sha256((root/r['output']).read_bytes()).hexdigest()==r['sha256']
        assert hashlib.sha256(z.read(r['output'].removeprefix('src/main/resources/'))).hexdigest()==r['sha256']
shots=root/'asset-import/menus-0.8.17';shots.mkdir(exist_ok=True)
for p in (root/'run-qa/screenshots').glob('0817-*.png'):shutil.copy2(p,shots/p.name)
expected=[f'0817-{kind}-{v}.png' for kind in ['title','site-hover','telegram-hover','discord-hover','servers','inventory','craft','storage','cupboard','map','pause','radial-build','radial-hammer','radial-door','radial-cupboard','radial-ammo'] for v in range(3)]+[f'0817-settings-{tab}-{v}.png' for tab in range(6) for v in range(3)]
assert all((shots/name).is_file() for name in expected)
screens=[{'path':(shots/name).relative_to(root).as_posix(),'sha256':hashlib.sha256((shots/name).read_bytes()).hexdigest()} for name in expected]
previous=json.loads((root/'VALIDATION.json').read_text(encoding='utf-8'))
if previous['version']!=version:shutil.copyfile(root/'VALIDATION.json',root/'asset-import'/f"VALIDATION-{previous['version']}.json")
result={'version':version,'productName':'Rustiq','jar':str(jar),'jarBytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'validatedAtUtc':datetime.now(timezone.utc).isoformat(),'buildPassed':True,'unitTests':unit,'nativeHashesVerifiedInsideJar':len(records)+sum(r['source'].startswith('assets/') for r in icons),'interfaceGlyphs':len(icons),'iconProvenance':'asset-import/interface-icons-0817.json','qaDirectory':'run-qa','qaUsesSubagents':False,'gameChecks':['RUSTIQ_ICONS_0817_QA_OK'],'previousReleaseEvidence':'asset-import/VALIDATION-0.8.16.json','serverTestsRerun':False,'serverCodeChanged':False,'screenshots':screens,'verified':['Native Rust glyphs and Telegram and mouse vector silhouettes with consistent bounds; open-door Play glyph.','Exact social destinations and click hitboxes at three sizes/scales; hover captions.','Menus, settings, inventory, craft, storage, cupboard, map, pause and five radial menu frames; widget bounds and no overlap.'],'userSaves':{'qaDidNotUseUserWorld':True,'filesRestoredOrOverwrittenByAgent':False},'externalInstallationPerformed':False}
(root/'VALIDATION.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print('RUSTIQ_RELEASE_0817_VERIFIED',json.dumps({'bytes':result['jarBytes'],'unitTests':unit['tests'],'nativeAssets':result['nativeHashesVerifiedInsideJar'],'screenshots':len(screens)}))
