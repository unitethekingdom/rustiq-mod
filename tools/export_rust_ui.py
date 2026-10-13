"""Import native Rust icons, inventory sounds, menu music and moving menu video."""
import io,json,hashlib,subprocess,gc
from pathlib import Path
import UnityPy
import soundfile as sf
import imageio_ffmpeg
from PIL import Image
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle

ROOT=Path(__file__).resolve().parents[1]
SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
ASSETS=ROOT/'src/main/resources/assets/rustcraft'
provenance=[]
def record(path,source,**extra):
    provenance.append({'output':str(path.relative_to(ROOT)), 'source':source,
                       'sha256':hashlib.sha256(path.read_bytes()).hexdigest(),**extra})
textures=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text())
names={'health':'health','water':'cup_water','food':'fork_and_spoon','inventory':'inventory','gear':'gear',
       'clothing':'clothing','authorize':'authorize','deauthorize':'deauthorize','arrow':'arrow_right',
       'logo':'rust_logo_marque','loot':'loot','lock':'lock'}
chosen={key:next(r for r in textures if r['name']==name) for key,name in names.items()}
destination=ASSETS/'textures/ui/icons';destination.mkdir(parents=True,exist_ok=True)
for filename in sorted({r['bundle'] for r in chosen.values()}):
    print('UI TEXTURES',filename,flush=True)
    bundle=Bundle(SHARED/filename)
    for cab in {r['cab'] for r in chosen.values() if r['bundle']==filename}:
        env=UnityPy.load(bundle.stream(cab));objects={o.path_id:o for o in env.objects}
        for key,row in chosen.items():
            if row['cab']!=cab:continue
            texture=objects[row['id']].read();stream=texture.m_StreamData
            if stream and stream.size:
                texture.image_data=bundle.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
            original=texture.image.convert('RGBA');image=original
            if key!='logo':
                image=Image.new('RGBA',original.size,'white');image.putalpha(original.getchannel('A'))
            path=destination/(key+'.png');image.save(path);record(path,row['paths'][0],id=row['id'],conversion='Native alpha glyph, white UI tint' if key!='logo' else 'Original RGBA')
    bundle.close();del env,objects,texture;gc.collect()
audio=json.loads((ROOT/'asset-import/audio-inventory.json').read_text())
print('UI AUDIO',flush=True)
sounds=json.loads((ASSETS/'sounds.json').read_text())
events={'ui.open':['piemenu_open'],'ui.close':['piemenu_cancel'],'ui.select':['piemenu_select'],
        'ui.hover':['piemenu_selectionchange'],'ui.pickup':['ui-pickup-wood-light-1','ui-pickup-metal-sheet-001','ui-pickup-cloth-2'],
        'ui.drop':['ui-drop-wood-light-1','ui-drop-metal-sheet-001','ui-drop-cloth-2'],'ui.music.menu':['rust9-2']}
bundle=Bundle(SHARED/'audio.bundle');cab=next(n for n in bundle.nodes if not n.endswith(('.resource','.resS')))
env=UnityPy.load(bundle.stream(cab));objects={o.path_id:o for o in env.objects}
for event,names in events.items():
    entries=[]
    for name in names:
        print('UI CLIP',name,flush=True)
        row=next(r for r in audio if r['name']==name);clip=objects[row['id']].read();stream=clip.m_Resource
        clip.m_AudioData=bundle.read(stream.m_Source.rsplit('/',1)[-1],stream.m_Offset,stream.m_Size)
        wave=next(iter(extract_audioclip_samples(clip).values()))
        path=ASSETS/'sounds/ui'/(name+'.ogg');path.parent.mkdir(exist_ok=True)
        if 'music' in event:
            temporary=ROOT/'build/menu-music.wav';temporary.write_bytes(wave)
            subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(),'-hide_banner','-loglevel','error','-y','-i',str(temporary),'-c:a','libvorbis','-q:a','4',str(path)],check=True)
            info=sf.info(path);duration=info.duration;assert duration>200
        else:
            data,rate=sf.read(io.BytesIO(wave),always_2d=True)
            sf.write(path,data.mean(axis=1),rate,format='OGG',subtype='VORBIS');duration=len(data)/rate
        entries.append({'name':'rustcraft:ui/'+name,'stream':'music' in event})
        record(path,row['path'],id=row['id'],duration=round(duration,3))
    sounds[event]={'sounds':entries}
(ASSETS/'sounds.json').write_text(json.dumps(sounds,indent=2));bundle.close()
print('UI VIDEO',flush=True)
video=SHARED.parent.parent/'RustClient_Data/StreamingAssets/MenuVideo/mp4/outpost.mp4'
frames=ASSETS/'menu/outpost';frames.mkdir(parents=True,exist_ok=True)
subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(),'-hide_banner','-loglevel','error','-y','-i',str(video),
                '-vf','fps=15,scale=960:540','-q:v','3',str(frames/'%04d.jpg')],check=True)
count=len(list(frames.glob('*.jpg')))
meta={'frames':count,'fps':15,'width':960,'height':540,'source':str(video),'sourceSha256':hashlib.sha256(video.read_bytes()).hexdigest()}
(ASSETS/'menu/outpost.json').write_text(json.dumps(meta))
for path in sorted(frames.glob('*.jpg')):record(path,str(video),conversion='Original Rust menu video resampled at 960x540, 15fps')
record(ASSETS/'menu/outpost.json',str(video))
(ROOT/'asset-import/rust-ui-provenance.json').write_text(json.dumps(provenance,indent=2))
print('RUST_UI_ASSETS_OK:',len(chosen),'native icons,',len(events),'audio events;',count,'native outpost video frames')
