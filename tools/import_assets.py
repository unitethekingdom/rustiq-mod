"""Inventory local Unity assets; export only selected textures with provenance.

Does not download Rust assets or alter input containers.
"""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import UnityPy

ROOT = Path(__file__).resolve().parents[1]

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--source', default='D:/', type=Path)
    parser.add_argument('--pattern', default='textures.*.bundle_unpacked')
    parser.add_argument('--export', action='store_true')
    args = parser.parse_args()
    output = ROOT / 'asset-import'
    output.mkdir(exist_ok=True)
    inventory, selected, errors = [], [], []
    candidates = ('building', 'foundation', 'wood', 'stone', 'concrete', 'metal', 'hammer', 'blueprint', 'building_planner')
    for folder in sorted(args.source.glob(args.pattern)):
        print(f'Inspecting {folder.name}', flush=True)
        env = UnityPy.load(str(folder))
        counts = Counter(o.type.name for o in env.objects)
        paths = {}
        for path, obj in env.container.items():
            paths.setdefault(obj.path_id, []).append(path)
        objects = []
        for obj in env.objects:
            if obj.type.name not in ('Texture2D', 'Mesh', 'AnimationClip', 'GameObject', 'Material', 'TextAsset'):
                continue
            try:
                data = obj.read()
                name = getattr(data, 'm_Name', '')
                entry = {'id': obj.path_id, 'type': obj.type.name, 'name': name, 'paths': paths.get(obj.path_id, [])}
                objects.append(entry)
                haystack = ' '.join([name, *entry['paths']]).lower()
                if any(t in haystack for t in candidates):
                    selected.append({'bundle': folder.name, **entry})
                    if args.export and obj.type.name == 'Texture2D':
                        file = output / 'textures' / folder.name / f'{obj.path_id}_{re.sub(r"[^a-zA-Z0-9_.-]", "_", name)}.png'
                        file.parent.mkdir(parents=True, exist_ok=True)
                        data.image.save(file)
                        selected[-1]['export'] = str(file.relative_to(ROOT))
                        selected[-1]['sha256'] = hashlib.sha256(file.read_bytes()).hexdigest()
            except Exception as ex:
                errors.append({'bundle': folder.name, 'id': obj.path_id, 'error': str(ex)})
        inventory.append({'bundle': folder.name, 'counts': dict(counts), 'objects': objects})
        print(dict(counts), flush=True)
    (output / 'inventory.json').write_text(json.dumps(inventory, ensure_ascii=False, indent=2), encoding='utf-8')
    (output / 'selected.json').write_text(json.dumps(selected, ensure_ascii=False, indent=2), encoding='utf-8')
    (output / 'errors.json').write_text(json.dumps(errors, indent=2), encoding='utf-8')
    print(f'{len(selected)} candidates; {len(errors)} errors. Inventory: {output}', flush=True)

if __name__ == '__main__':
    main()
