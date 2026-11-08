"""Compact bolster bed with a stepped rounded outline and a low front entry.
Ten broad cuboids describe the whole bed, before splitting its 2x2 blocks.
The cushion top stays at 3.5 pixels, matching DogBedBlock.CUSHION_HEIGHT.
Run: python tools/modelgen/gen_dog_bed.py
"""
import json
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/lunamod'
FACES = ('north', 'south', 'east', 'west', 'up', 'down')
TEXTURES = {'fabric': 'lunamod:block/dog_bed_cushion', 'cushion': 'lunamod:block/dog_bed_cushion',
            'cushion_side': 'lunamod:block/dog_bed_cushion_side',
            'particle': 'lunamod:block/dog_bed_cushion'}


def default_uv(face, f, t):
    return {
        'down': [f[0], 16-t[2], t[0], 16-f[2]], 'up': [f[0], f[2], t[0], t[2]],
        'north': [16-t[0], 16-t[1], 16-f[0], 16-f[1]],
        'south': [f[0], 16-t[1], t[0], 16-f[1]],
        'west': [f[2], 16-t[1], t[2], 16-f[1]],
        'east': [16-t[2], 16-t[1], 16-f[2], 16-f[1]],
    }[face]


def element(f, t, texture, offset=(0, 0, 0), hidden=()):
    shift = lambda p: [round(p[i]+offset[i], 4) for i in range(3)]
    return {'from': shift(f), 'to': shift(t), 'faces': {
        face: {'uv': default_uv(face, f, t), 'texture': '#'+texture}
        for face in FACES if face not in hidden}}


def bed_boxes():
    # The four rotated corner pillows soften the outline without a dense
    # circular mesh. All rotated pieces fit entirely inside one quarter.
    plain = [([6, 0, 6], [26, 1.5, 26], 'fabric'),
             ([6, 1.5, 6], [26, 3.5, 26], 'cushion'),
             ([7, 0, 1], [25, 7, 6], 'fabric'),
             ([1, 0, 7], [6, 7, 25], 'fabric'),
             ([26, 0, 7], [31, 7, 25], 'fabric'),
             ([7, 0, 26], [25, 4.25, 31], 'fabric')]
    out = [(f, t, tex, None) for f, t, tex in plain]
    for x, z, angle, height in ((5.5, 5.5, 45, 7.0625),
                                 (26.5, 5.5, -45, 7.0625),
                                 (5.5, 26.5, -45, 5.5625),
                                 (26.5, 26.5, 45, 5.5625)):
        # A tiny height difference prevents coplanar faces where pillows meet.
        out.append(([x-3.5355, 0, z-2.5], [x+3.5355, height, z+2.5], 'fabric',
                    {'origin': [x, 0, z], 'axis': 'y', 'angle': angle, 'rescale': False}))
    return out


def fabric_faces(e, f, t):
    # Use the knitted center of the cushion artwork, excluding its sewn border.
    # A common material scale spans the bolsters in both model forms.
    for name, face in e['faces'].items():
        face['uv'] = [2+v*12/16 for v in default_uv(name, [v/2 for v in f], [v/2 for v in t])]


def cushion_faces(e, f, t):
    """Map one sewn panel over the full cushion, not one per block quarter.

    Side strips have their own short texture so the weave and seam are not
    squeezed from a square top tile into a shallow vertical face.
    f/t are coordinates in the complete 32-unit bed, before item translation.
    """
    x0, z0 = (f[0]-6)*16/20, (f[2]-6)*16/20
    x1, z1 = (t[0]-6)*16/20, (t[2]-6)*16/20
    uv = {'up': [x0, z0, x1, z1], 'down': [x0, 16-z1, x1, 16-z0],
          'north': [16-x1, 0, 16-x0, 16], 'south': [x0, 0, x1, 16],
          'east': [16-z1, 0, 16-z0, 16], 'west': [z0, 0, z1, 16]}
    for name, face in e['faces'].items():
        face['uv'] = [round(v, 6) for v in uv[name]]
        face['texture'] = '#cushion' if name in ('up', 'down') else '#cushion_side'


def quarter_elements(part, right, offset=(0, 0, 0)):
    ox, oz = (16 if right else 0), (16 if part == 'foot' else 0)
    out = []
    for f, t, tex, rotation in bed_boxes():
        a = [max(f[0], ox)-ox, f[1], max(f[2], oz)-oz]
        b = [min(t[0], ox+16)-ox, t[1], min(t[2], oz+16)-oz]
        if a[0] >= b[0] or a[2] >= b[2]:
            continue
        hidden = []
        if f[0] < 16 < t[0]: hidden.append('west' if right else 'east')
        if f[2] < 16 < t[2]: hidden.append('north' if part == 'foot' else 'south')
        e = element(a, b, tex, offset, hidden)
        if rotation:
            assert a[0]+ox == f[0] and b[0]+ox == t[0]
            assert a[2]+oz == f[2] and b[2]+oz == t[2]
            e['rotation'] = {**rotation, 'origin': [rotation['origin'][0]-ox+offset[0],
                                                   offset[1], rotation['origin'][2]-oz+offset[2]]}
        mapper = cushion_faces if tex == 'cushion' else fabric_faces
        mapper(e, [a[0]+ox, a[1], a[2]+oz], [b[0]+ox, b[1], b[2]+oz])
        out.append(e)
    return out


def quarter_model(part, right):
    return {'parent': 'minecraft:block/block', 'textures': TEXTURES,
            'elements': quarter_elements(part, right)}


def item_model():
    elements = []
    for f, t, texture, rotation in bed_boxes():
        e = element(f, t, texture, (-8, 0, -8))
        if rotation:
            e['rotation'] = {**rotation, 'origin': [rotation['origin'][0]-8, 0, rotation['origin'][2]-8]}
        mapper = cushion_faces if texture == 'cushion' else fabric_faces
        mapper(e, f, t)
        elements.append(e)
    return {'parent': 'minecraft:block/block', 'textures': TEXTURES, 'elements': elements,
            'display': {
                'gui': {'rotation': [30, 225, 0], 'translation': [0, 2, 0], 'scale': [0.4]*3},
                'ground': {'translation': [0, 3, 0], 'scale': [0.2]*3},
                'fixed': {'rotation': [90, 0, 0], 'scale': [0.4]*3},
                'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.22]*3},
                'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.22]*3},
                'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [0.22]*3},
                'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [0.22]*3}}}


def blockstate():
    variants = {}
    for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for part in ('head', 'foot'):
            for right in (False, True):
                v = {'model': f'lunamod:block/dog_bed_{part}_{"right" if right else "left"}'}
                if y: v['y'] = y
                variants[f'facing={facing},part={part},right={str(right).lower()}'] = v
    return {'variants': variants}


def dump(obj, rel):
    path = ASSETS / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent='\t') + '\n')


if __name__ == '__main__':
    for part in ('head', 'foot'):
        for right in (False, True):
            dump(quarter_model(part, right), f'models/block/dog_bed_{part}_{"right" if right else "left"}.json')
    dump(item_model(), 'models/item/dog_bed.json')
    dump(blockstate(), 'blockstates/dog_bed.json')
