"""Generate the enamel bowl's five fill states and the small waste pile."""
from gen_dog_bed import dump, element


def box(f, t, texture, **kwargs):
    return element(f, t, texture, **kwargs)


def octagon(lo, hi, cut, y0, y1, texture):
    # Axis-aligned stepped corners keep the models native to Minecraft.
    return [box([lo+cut, y0, lo], [hi-cut, y1, lo+cut], texture),
            box([lo, y0, lo+cut], [hi, y1, hi-cut], texture),
            box([lo+cut, y0, hi-cut], [hi-cut, y1, hi], texture)]


def rim(lo, hi, cut, width, y0, y1, texture):
    return [box([lo+cut, y0, lo], [hi-cut, y1, lo+width], texture),
            box([lo+cut, y0, hi-width], [hi-cut, y1, hi], texture),
            box([lo, y0, lo+cut], [lo+width, y1, hi-cut], texture),
            box([hi-width, y0, lo+cut], [hi, y1, hi-cut], texture),
            box([lo+width, y0, lo+width], [lo+cut, y1, lo+cut], texture),
            box([hi-cut, y0, lo+width], [hi-width, y1, lo+cut], texture),
            box([lo+width, y0, hi-cut], [lo+cut, y1, hi-width], texture),
            box([hi-cut, y0, hi-cut], [hi-width, y1, hi-width], texture)]


def bowl(fill):
    elements = octagon(3, 13, 2, 0, 0.5, 'metal')
    elements += octagon(3.25, 12.75, 1.75, 0.5, 1, 'bowl')
    elements += octagon(4, 12, 1, 1, 1.25, 'metal')
    walls = rim(3.25, 12.75, 1.75, 0.75, 1, 3.5, 'bowl')
    # Paint inward faces as steel on the same mesh, avoiding overlapping liners.
    inward = [('south',), ('north',), ('east',), ('west',),
              ('south', 'east'), ('south', 'west'), ('north', 'east'), ('north', 'west')]
    for wall, faces in zip(walls, inward):
        for face in faces:
            wall['faces'][face]['texture'] = '#metal'
    elements += walls
    elements += rim(3, 13, 2, 0.75, 3.5, 4, 'metal')
    # Ivory bone badge on the outward face; actual geometry avoids a stretched decal.
    elements += [box([6.5, 1.85, 3.20], [9.5, 2.35, 3.25], 'metal'),
                 box([6.25, 1.6, 3.20], [6.75, 2.6, 3.25], 'metal'),
                 box([9.25, 1.6, 3.20], [9.75, 2.6, 3.25], 'metal')]
    if fill:
        height = 1.25 + fill * 0.55
        elements += octagon(4.25, 11.75, 1, 1.25, height, 'kibble')
        for x, z in ((5.5, 5.5), (8.25, 6.5), (6.5, 9), (9.5, 9.5)):
            elements.append(box([x, height, z], [x+0.75, height+0.25, z+0.75], 'kibble'))
    return {'parent': 'minecraft:block/block', 'textures': {
        'bowl': 'lunamod:block/food_bowl', 'metal': 'lunamod:block/bowl_metal',
        'kibble': 'lunamod:block/kibble', 'particle': 'lunamod:block/food_bowl'},
        'elements': elements,
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 2, 0], 'scale': [1.05]*3},
                    'ground': {'translation': [0, 3, 0], 'scale': [0.5]*3}}}


def waste():
    elements = octagon(5, 11, 1, 0, 1.25, 'poop')
    elements += octagon(5.5, 10.5, 1, 1.25, 2.25, 'poop')
    elements += octagon(6.25, 9.75, 0.75, 2.25, 3.25, 'poop')
    elements.append(box([7.5, 3.25, 7], [8.75, 4, 8.25], 'poop'))
    return {'parent': 'minecraft:block/block', 'textures': {
        'poop': 'lunamod:block/dog_poop', 'particle': 'lunamod:block/dog_poop'}, 'elements': elements}


if __name__ == '__main__':
    for fill in range(5):
        dump(bowl(fill), f'models/block/food_bowl_{fill}.json')
    dump(waste(), 'models/block/dog_poop.json')
