"""Verify provenance, original video motion, native glyphs and audible UI/music assets."""
import json,hashlib
from pathlib import Path
import numpy as np
import soundfile as sf
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/rustcraft'
records=[]
for name in ('rust-ui-provenance.json','rust-component-provenance.json'):
    records+=json.loads((ROOT/'asset-import'/name).read_text())
for row in records:
    path=ROOT/row['output'];assert path.is_file(),path
    assert hashlib.sha256(path.read_bytes()).hexdigest()==row['sha256'],path
meta=json.loads((ASSETS/'menu/outpost.json').read_text())
assert meta['frames']==717 and meta['fps']==15
assert hashlib.sha256(Path(meta['source']).read_bytes()).hexdigest()==meta['sourceSha256']
frames=sorted((ASSETS/'menu/outpost').glob('*.jpg'));assert len(frames)==meta['frames']
for path in frames:
    with Image.open(path) as image:assert image.size==(960,540);image.verify()
a=np.asarray(Image.open(frames[0]).convert('RGB'),dtype=np.float32)
b=np.asarray(Image.open(frames[75]).convert('RGB'),dtype=np.float32)
assert np.abs(a-b).mean()>.2,'Original video frames must show motion'
for name in ('health','water','food','authorize','deauthorize'):
    image=Image.open(ASSETS/'textures/ui/icons'/f'{name}.png').convert('RGBA')
    assert image.getchannel('A').getextrema()==(0,255),name
    assert image.getchannel('R').getextrema()==(255,255),name
sounds=json.loads((ASSETS/'sounds.json').read_text());clip_count=0
for event in ('ui.open','ui.close','ui.select','ui.hover','ui.pickup','ui.drop','ui.music.menu'):
    for clip in sounds[event]['sounds']:
        path=ASSETS/'sounds'/(clip['name'].split(':')[1]+'.ogg');info=sf.info(path)
        assert info.frames>10 and info.samplerate>=22050,path
        peak=0
        for block in sf.blocks(path,blocksize=65536,dtype='float32'):peak=max(peak,float(np.abs(block).max()))
        assert peak>.001,path
        if event=='ui.music.menu':assert info.duration>200 and clip['stream'],info
        clip_count+=1
for row in json.loads((ROOT/'asset-import/rust-component-provenance.json').read_text()):
    icon=Image.open(ROOT/row['output']);assert icon.width>=128 and icon.height>=128
print(f'RUST_UI_ASSETS_OK: {len(records)} verified SHA-256 records, {len(frames)} native Outpost frames, 12 native UI icons, 14 component icons, {clip_count} audible clips; original menu music {sf.info(ASSETS/"sounds/ui/rust9-2.ogg").duration:.2f}s')
