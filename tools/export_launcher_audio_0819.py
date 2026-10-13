"""Use native launcher reload animation events and all native mechanical samples."""
from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]
exec((R/'tools/export_deploy_089_audio.py').read_text(encoding='utf-8').split("event('ak.deploy'")[0].replace("file='089_'","file='0819_'"))
ce=UnityPy.load(str(S/'content.bundle_unpacked'))
events={}
for path,obj in ce.container.items():
 if obj.type.name!='AnimationClip' or '/rocketlauncher/model/v_rocketlauncher@' not in path:continue
 raw=obj.read_typetree();events[raw['m_Name']]=raw.get('m_Events',[])
(R/'asset-import/launcher-events-0819.json').write_text(json.dumps(events,indent=2),encoding='utf-8')
for name,es in events.items():print('EVENTS',name,[(x['time'],x['functionName'],x['data']) for x in es],flush=True)

clips=['rocket-launcher-reload-start-01','rocket-launcher-reload-open-hatch-01','rocket-launcher-reload-insert-rocket-01','rocket-launcher-reload-close-hatch-01','rocket-launcher-reload-finish-01']
times=[x['time'] for x in events['reload'] if x['functionName']=='PlaySoundFirstPerson']
for stage,clip in zip(['start','open','insert','close','finish'],clips):single('raid.reload.'+stage,clip)
single('raid.deploy','rocket-launcher-deploy-01')
single('build.repair','hammer_impact_wood')
(D/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf-8')
(R/'asset-import/launcher-audio-0819.json').write_text(json.dumps({'audio':records,'times':times,'clips':clips},indent=2),encoding='utf-8')
print('LAUNCHER_AUDIO_0819_OK',flush=True)
