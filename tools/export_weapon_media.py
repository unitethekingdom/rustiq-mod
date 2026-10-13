"""Import source UI icons, weapon textures and Rust audio into Minecraft formats."""
import hashlib,io,json,sys
from pathlib import Path
import numpy as np
import soundfile as sf
from PIL import Image
import UnityPy
from UnityPy.export.AudioClipConverter import extract_audioclip_samples
from unity_bundle import Bundle
ROOT=Path(__file__).resolve().parents[1];DEST=ROOT/'src/main/resources/assets/rustcraft';SHARED=Path('C:/Program Files (x86)/Steam/steamapps/common/Rust/Bundles/shared')
inventory=json.loads((ROOT/'asset-import/shared-texture-inventory.json').read_text());records=[]
def record(path,source,derived=False):records.append({'output':str(path.relative_to(ROOT)),'source':source,'derived':derived,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
icons={}
for kind,source in {'foundation':'foundation','foundation_triangle':'foundation.triangle','floor':'floor','floor_triangle':'floor.triangle','wall':'wall','wall_half':'wall.half','wall_doorway':'wall.doorway','wall_window':'wall.window'}.items():
    icons[kind]=next(x for x in inventory if f'assets/prefabs/building core/{source}/{source}.png' in x['paths'])
for name,original in {'level_wood':'level_wood','level_stone':'level_stone','level_metal':'level_metal','level_armored':'level_top','rotate':'rotate','demolish':'demolish','repair':'tools','hammer':'tools'}.items():icons[name]=next(x for x in inventory if f'assets/icons/{original}.png' in x['paths'])
items={key:next(x for x in inventory if x['name']==name) for key,name in {'ak':'ak47u.icon','sar':'semi_auto_rifle.icon','rifle_ammo':'ammo_rifle'}.items() if any(x['name']==name for x in inventory)}
if 'rifle_ammo' not in items:
    candidates=[x for x in inventory if 'ammo.rifle' in ' '.join(x['paths']) and '.icon' in x['name'] and not any(s in x['name'] for s in ['hv','incendiary','explosive'])]
    assert candidates,'Source rifle ammo icon';items['rifle_ammo']=candidates[0]
materials=json.loads((ROOT/'asset-import/weapon-materials.json').read_text()) if (ROOT/'asset-import/weapon-materials.json').exists() else {}
refs={(x['external'],x['id']) for m in materials.values() for x in m['textures'] if x['property'] in ('_MainTex','_BaseColorMap')}
for bundlepath in sorted(SHARED.glob('textures.*.bundle')):
    selected=[(name,x,False) for name,x in icons.items() if x['bundle']==bundlepath.name]+[(name,x,True) for name,x in items.items() if x['bundle']==bundlepath.name]
    b=Bundle(bundlepath)
    for cab in b.nodes:
        matches=[p for p in selected if p[1]['cab']==cab];texture_ids=[oid for ext,oid in refs if ext==cab]
        if not matches and not texture_ids:continue
        env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
        def image(oid):
            tex=objects[oid].read();stream=tex.m_StreamData
            if stream and stream.size:tex.image_data=b.read(stream.path.rsplit('/',1)[-1],stream.offset,stream.size);stream.size=0
            return tex.image.convert('RGBA')
        for name,source,is_item in matches:
            img=image(source['id']);out=DEST/('textures/item' if is_item else 'textures/ui')/f'{name}.png';out.parent.mkdir(parents=True,exist_ok=True)
            if not is_item:
                original=ROOT/'asset-import/ui-originals'/f'{name}.png';original.parent.mkdir(parents=True,exist_ok=True);img.save(original)
                alpha=img.getchannel('A');img=Image.new('RGBA',img.size,'white');img.putalpha(alpha);img=img.resize((256,256),Image.Resampling.LANCZOS)
            img.save(out);record(out,source,not is_item)
            if is_item:
                model=DEST/'models/item'/f'{name}.json';model.write_text(json.dumps({'parent':'builtin/entity','textures':{'particle':f'rustcraft:item/{name}'}}) if name in ('ak','sar') else json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'rustcraft:item/{name}'}}))
            print('ICON',name,flush=True)
        for oid in texture_ids:
            img=image(oid);original=ROOT/'asset-import/textures'/f'{oid}.png';original.parent.mkdir(parents=True,exist_ok=True);img.save(original)
            img.putalpha(255);out=DEST/'textures/rust'/f'{oid}.png';img.save(out);record(out,{'cab':cab,'id':oid},True)
        del env,objects
    b.close()
for m in materials.values():
    for t in m['textures']:
        if t['property'] in ('_MainTex','_BaseColorMap'):t['texture']=f'rustcraft:textures/rust/{t["id"]}.png'
(DEST/'rust/weapon-materials.json').write_text(json.dumps(materials,separators=(',',':')))

# Mix the original body/mechanical/tail layers, then encode positional mono Vorbis.
b=Bundle(SHARED/'audio.bundle');cab=next(n for n in b.nodes if not n.endswith(('.resource','.resS')));env=UnityPy.load(b.stream(cab));objects={o.path_id:o for o in env.objects}
audio=json.loads((ROOT/'asset-import/audio-inventory.json').read_text());cache={}
def sample(name,folder):
    entry=next(x for x in audio if x['name']==name and folder in x['path']);oid=entry['id']
    if oid not in cache:
        clip=objects[oid].read();resource=clip.m_Resource;clip.m_AudioData=b.read(resource.m_Source.rsplit('/',1)[-1],resource.m_Offset,resource.m_Size)
        wave=next(iter(extract_audioclip_samples(clip).values()));samples,rate=sf.read(io.BytesIO(wave),always_2d=True);cache[oid]=(samples.mean(axis=1),rate,entry)
    return cache[oid]
def mix(key,layers):
    rate=44100;parts=[];sources=[]
    for name,folder,time,volume in layers:
        samples,source_rate,entry=sample(name,folder);sources.append(entry)
        if source_rate!=rate:samples=np.interp(np.arange(round(len(samples)*rate/source_rate))*source_rate/rate,np.arange(len(samples)),samples)
        parts.append((round(time*rate),samples*volume))
    result=np.zeros(max(offset+len(samples) for offset,samples in parts))
    for offset,samples in parts:result[offset:offset+len(samples)]+=samples
    peak=max(1,float(abs(result).max())/.93);result/=peak
    out=DEST/'sounds/weapons'/f'{key}.ogg';out.parent.mkdir(parents=True,exist_ok=True);sf.write(out,result,rate,format='OGG',subtype='VORBIS');record(out,sources,True);print('AUDIO',key,len(result)/rate,flush=True)
for weapon,folder,prefix in [('ak','/ak47u/sound/','ak47'),('sar','/semi auto rifle/sound/','semi-auto-rifle')]:
    for i in range(1,4):mix(f'{weapon}_fire_{i}',[(f'{prefix}-gunshot-body-{i:02}',folder,0,.85),(f'{prefix}-gunshot-mech-{i:02}',folder,0,.5),(f'{prefix}-gunshot-tail-outdoor-{i:02}',folder,0,.3)])
mix('ak_deploy',[('ak74u-deploy','/ak47u/sound/',0,1)])
mix('sar_deploy',[('sar-deploy','/semi auto rifle/sound/',0,1)])
mix('ak_reload',[('ak74u-reload-start','/ak47u/sound/',0,.35),('ak74u-grab-magazine','/ak47u/sound/',1.327317,.65),('ak74u-insert-magazine','/ak47u/sound/',2.229218,.65),('ak74u-bolt-back','/ak47u/sound/',3.783775,.65),('ak74u-bolt-forward','/ak47u/sound/',4.471427,.65)])
mix('sar_reload',[('clip_out','/semi auto rifle/sound/',.320404,.8),('clip_in','/semi auto rifle/sound/',1.612778,.8),('clip_slap','/semi auto rifle/sound/',2.043411,.8),('bolt_back','/semi auto rifle/sound/',3.054077,.8),('bolt_forward','/semi auto rifle/sound/',3.729179,.8)])
sounds={}
for weapon in ('ak','sar'):
    sounds[f'{weapon}.fire']={'sounds':[{'name':f'rustcraft:weapons/{weapon}_fire_{i}','attenuation_distance':48} for i in range(1,4)]}
    for event in ('reload','deploy'):sounds[f'{weapon}.{event}']={'sounds':[{'name':f'rustcraft:weapons/{weapon}_{event}','attenuation_distance':16}]}
(DEST/'sounds.json').write_text(json.dumps(sounds,indent=2));(ROOT/'asset-import/weapon-media-provenance.json').write_text(json.dumps(records,indent=2));print('MEDIA_EXPORT_OK',flush=True)
