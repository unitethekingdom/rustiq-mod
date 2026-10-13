"""Adapt locally exported Rust sockets/items to the mod; --check leaves assets untouched."""
from pathlib import Path
import argparse, hashlib, json

R = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--check', action='store_true')
check = parser.parse_args().check

def read(path):
    return json.loads((R / path).read_text(encoding='utf-8'))

def digest(path):
    return hashlib.sha256((R / path).read_bytes()).hexdigest()

def save(path, data):
    (R / path).write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding='utf-8')

trees_path = 'asset-import/native-construction-trees-0819.json'
trees = read(trees_path)
names = {'foundation':'foundation', 'foundation_triangle':'foundation.triangle',
         'floor':'floor', 'floor_triangle':'floor.triangle', 'wall':'wall',
         'wall_half':'wall.half', 'wall_doorway':'wall.doorway',
         'wall_window':'wall.window', 'wall_frame':'wall.frame'}
sockets = {}
for kind, native in names.items():
    seen, values = set(), []
    for row in trees:
        f = row['fields']
        if row['class'] != 'NativeSocket' or not row['path'].startswith(native+'/') or 'socketType' not in f or row['path'] in seen:
            continue
        seen.add(row['path'])
        m = row['matrix']
        pos, normal = [m[i][3] for i in range(3)], [m[i][2] for i in range(3)]
        if kind.startswith('wall'):
            pos, normal = [pos[2],pos[1],-pos[0]], [normal[2],normal[1],-normal[0]]
        if kind.startswith('foundation'):
            pos[1] += 1  # User's existing foundation model origin is its bottom.
        values.append({'path':row['path'], 'type':f['socketType'], 'male':bool(f['male']),
                       'female':bool(f['female']), 'maleDummy':bool(f['maleDummy']),
                       'femaleDummy':bool(f['femaleDummy']), 'noStability':bool(f['femaleNoStability']),
                       'support':f['support'], 'position':[round(v,6) for v in pos],
                       'normal':[round(v,6) for v in normal]})
    construction = next((r['fields'] for r in trees if r['path']==native and r['class']=='Construction'), None)
    block = next((r['fields'] for r in trees if r['path']==native and r['class']=='BuildingBlock'), None)
    # Door/window add-ons share the wall's Construction/BuildingBlock settings.
    if construction is None:
        construction = next(r['fields'] for r in trees if r['path']=='wall' and r['class']=='Construction')
    if block is None:
        block = next(r['fields'] for r in trees if r['path']=='wall' and r['class']=='BuildingBlock')
    sockets[kind] = {'sockets':values, 'healthThreshold':block['showHealthInfoThreshold']/100,
                     'maxDistance':construction['maxplaceDistance'], 'minDistance':construction['minPlaceDistance']}

item_manifest = read('asset-import/item-stack-limits-0819.json')
scan = read(item_manifest['source'])
definitions = {r['fields']['shortname']:r['fields']['stackable'] for r in scan if r['class']=='ItemDefinition'}
limits = {key:definitions[native] for key,native in item_manifest['nativeShortnames'].items()}
for key in ['metal_ore','sulfur_ore','hqm_ore']:
    limits[key] = item_manifest['oreUserOverride']

socket_output = 'src/main/resources/assets/rustcraft/rust/building-sockets.json'
if check:
    assert read(socket_output)==sockets
    assert read(item_manifest['output'])==limits
else:
    save(socket_output,sockets)
    save(item_manifest['output'],limits)
    item_manifest.update(sha256=digest(item_manifest['output']),sourceSha256=digest(item_manifest['source']))
    save('asset-import/item-stack-limits-0819.json',item_manifest)
    socket_manifest=read('asset-import/building-sockets-0819.json')
    socket_manifest.update(sha256=digest(socket_output),sourceSha256=digest(trees_path))
    save('asset-import/building-sockets-0819.json',socket_manifest)
print('NATIVE_RULES_0819_OK',sum(len(v['sockets']) for v in sockets.values()),'sockets;',len(limits),'item limits')
