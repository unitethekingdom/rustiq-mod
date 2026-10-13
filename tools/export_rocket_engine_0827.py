from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]
exec((R/'tools/export_deploy_089_audio.py').read_text(encoding='utf8').split("event('ak.deploy'")[0].replace("file='089_'","file='0827_'"))
single('raid.rocket.engine','rocket-engine-loop')
(D/'sounds.json').write_text(json.dumps(sounds,indent=2),encoding='utf8')
(R/'asset-import/donor-engine-audio-0827.json').write_text(json.dumps(records,indent=2),encoding='utf8')
print('NATIVE_ROCKET_ENGINE_OK')
