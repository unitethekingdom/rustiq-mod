"""Bake the native basic reload rocket into a world mesh, preserving UVs and normals."""
import json
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/rustcraft'

def export():
    model = json.loads((ASSETS / 'rust/weapons/rocket_launcher.json').read_text())
    part = next(p for p in model['parts'] if p['name'] == 'rocket_mesh')
    world = []
    for node in model['nodes']:
        x, y, z, w = np.array(node['q']) / np.linalg.norm(node['q'])
        rotation = np.array([
            [1-2*(y*y+z*z), 2*(x*y-z*w), 2*(x*z+y*w)],
            [2*(x*y+z*w), 1-2*(x*x+z*z), 2*(y*z-x*w)],
            [2*(x*z-y*w), 2*(y*z+x*w), 1-2*(x*x+y*y)]])
        matrix = np.eye(4)
        matrix[:3, :3] = rotation @ np.diag(node['s'])
        matrix[:3, 3] = node['t']
        world.append(matrix if node['parent'] < 0 else world[node['parent']] @ matrix)
    vertices = np.array(part['vertices']).reshape(-1, 8)
    weights = np.array(part['weights']).reshape(-1, 4)
    indices = np.array(part['boneIndices']).reshape(-1, 4)
    skin = np.array([world[p['bone']] @ np.array(p['bind']).reshape(4, 4, order='F')
                     for p in part['palette']])
    source = np.c_[vertices[:, :3], np.ones(len(vertices))]
    positions = np.zeros((len(vertices), 3))
    normals = np.zeros_like(positions)
    for index in range(4):
        transforms = skin[indices[:, index]]
        positions += np.einsum('nij,nj->ni', transforms, source)[:, :3] * weights[:, index, None]
        normal_transforms = np.linalg.inv(transforms[:, :3, :3]).transpose(0, 2, 1)
        normals += np.einsum('nij,nj->ni', normal_transforms, vertices[:, 5:]) * weights[:, index, None]
    low, high = positions.min(axis=0), positions.max(axis=0)
    positions = (positions - (low + high)/2) * (.65/max(high-low))
    normals /= np.linalg.norm(normals, axis=1)[:, None]
    rows = np.c_[positions, vertices[:, 3:5], normals]
    expanded = rows[np.array(part['triangles']).flatten()].round(6).tolist()
    result = {'source': model['source'], 'sourceMesh': part['name'],
              'parts': [{'name': part['name'], 'material': part['material'], 'vertices': expanded}]}
    output = ASSETS / 'rust/addons/rocket.json'
    output.write_text(json.dumps(result, separators=(',', ':')))
    print('BASIC_ROCKET_OK:', len(expanded)//3, 'native triangles; .65 block length')

if __name__ == '__main__':
    export()
