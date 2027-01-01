"""Exports the .bbmodel files of the torch, the blast and the great fire to files ready for the game.
The .bbmodel files are the source: retouch them in Blockbench, then run `python exporter.py` here again. Only the standard library is used."""
import base64, json, os
HERE = os.path.dirname(os.path.abspath(__file__))

def load(path):
    with open(os.path.join(HERE, path), encoding='utf-8') as f:
        return json.load(f)

def write(path, data):
    path = os.path.join(HERE, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if isinstance(data, bytes):
        with open(path, 'wb') as f:
            f.write(data)
    else:
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(data, f, indent=2)
            f.write('\n')

def images(model, folder):
    for t in model['textures']:
        write(f"{folder}/{t['name']}", base64.b64decode(t['source'].split(',', 1)[1]))
        if t['height'] > t['width'] and folder == 'flambeau/textures':
            write(f"{folder}/{t['name']}.mcmeta", {'animation': {'frametime': t['frame_time']}})

def torch(model, state):
    """state: 0 unlit, 1 to 4 the height of the flame"""
    names = [t['name'][:-4] for t in model['textures']]
    body = 'temple_torch' if state else 'temple_torch_out'
    ref = {names.index('temple_torch'): '#torch', names.index('temple_torch_flame_4'): '#flame'}
    elements = []
    for e in model['elements']:
        faces = {d: {'uv': f['uv'], **({'rotation': f['rotation']} if f.get('rotation') else {}), 'texture': ref[f['texture']]}
                 for d, f in e['faces'].items() if f.get('texture') is not None}
        if not state and any(f['texture'] == '#flame' for f in faces.values()):
            continue
        out = {'name': e['name'], 'from': e['from'], 'to': e['to']}
        if e['rotation'][1]:
            out['rotation'] = {'angle': e['rotation'][1], 'axis': 'y', 'origin': e['origin']}
        if e.get('light_emission') and state:
            out['shade'] = False
            out['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
        elements.append({**out, 'faces': faces})
    textures = {'particle': 'therift:item/' + body, 'torch': 'therift:item/' + body}
    if state:
        textures['flame'] = f'therift:item/temple_torch_flame_{state}'
    return {'render_type': 'minecraft:cutout', 'gui_light': 'front', 'textures': textures, 'elements': elements, 'display': model['display']}

if __name__ == '__main__':
    flambeau = load('flambeau/temple_torch.bbmodel')
    images(flambeau, 'flambeau/textures')
    for s in range(5):
        write('flambeau/models/temple_torch_%s.json' % (s or 'out'), torch(flambeau, s))
    images(load('souffle/temple_breath.bbmodel'), 'souffle')
    images(load('sommet/summit_fire.bbmodel'), 'sommet')
    images(load('foyer/hearth_fire.bbmodel'), 'foyer')
    images(load('autel/altar_fire.bbmodel'), 'autel')
