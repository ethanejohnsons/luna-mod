"""Generates the 2x2 dog bed's block models, blockstate and item model.

The bed is a round, plush donut bed. Each quarter is modelled for facing=north (HEAD end to the north,
LEFT half to the west) and the blockstate rotates it. Every face gets an explicit UV so the item model,
whose quarters sit outside the 0-16 range, samples the right texels.
Run from anywhere: python tools/modelgen/gen_dog_bed.py
"""
import json
import os

ASSETS = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/lunamod")

import math

# A round donut bed 32px across, centred where the four quarters meet
OUTER_R = 16     # outside of the plush rim
SLOPE_R = 12.5   # where the rim's top starts rounding down into the middle
INNER_R = 10     # edge of the cushion
RIM_H = 8
SLOPE_H = 6
CUSHION_H = 3
BAND = 2         # the circle is built from slices this many pixels deep


def half_width(r, d):
    return math.sqrt(r * r - d * d) if d < r else 0.0


def snap(v):
    return round(v * 2) / 2


def boxes(part, right):
    """(from, to, cushion_top) boxes for one quarter, in block pixels."""
    # the bed's centre is the corner this quarter shares with the other three
    cx = 0 if right else 16
    cz = 16 if part == "head" else 0
    out = []
    for z0 in range(0, 16, BAND):
        d = abs(z0 + BAND / 2 - cz)
        rings = ((0, INNER_R, CUSHION_H, True), (INNER_R, SLOPE_R, SLOPE_H, False), (SLOPE_R, OUTER_R, RIM_H, False))
        for r0, r1, h, top in rings:
            w0, w1 = snap(half_width(r0, d)), snap(half_width(r1, d))
            if w1 - w0 < 0.5:
                continue
            x0, x1 = (cx - w1, cx - w0) if cx == 16 else (cx + w0, cx + w1)
            out.append(((x0, 0, z0), (x1, h, z0 + BAND), top))
    return out


def default_uv(face, f, t):
    """Vanilla's automatic UVs for an element inside one block."""
    return {
        "down": [f[0], 16 - t[2], t[0], 16 - f[2]],
        "up": [f[0], f[2], t[0], t[2]],
        "north": [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]],
        "south": [f[0], 16 - t[1], t[0], 16 - f[1]],
        "west": [f[2], 16 - t[1], t[2], 16 - f[1]],
        "east": [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]],
    }[face]


def element(f, t, cushion_top, offset=(0, 0, 0)):
    faces = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        tex = "#cushion" if cushion_top and face == "up" else "#fabric"
        faces[face] = {"uv": default_uv(face, f, t), "texture": tex}
    shift = lambda p: [p[0] + offset[0], p[1] + offset[1], p[2] + offset[2]]
    return {"from": shift(f), "to": shift(t), "faces": faces}


TEXTURES = {
    "fabric": "lunamod:block/dog_bed_fabric",
    "cushion": "lunamod:block/dog_bed_cushion",
    "particle": "lunamod:block/dog_bed_fabric",
}


def quarter_model(part, right):
    return {
        "parent": "minecraft:block/block",
        "textures": TEXTURES,
        "elements": [element(f, t, c) for f, t, c in boxes(part, right)],
    }


def item_model():
    elements = []
    for part, dz in (("head", -8), ("foot", 8)):
        for right, dx in ((False, -8), (True, 8)):
            elements += [element(f, t, c, (dx, 0, dz)) for f, t, c in boxes(part, right)]
    display = {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [0.36, 0.36, 0.36]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.18, 0.18, 0.18]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.22, 0.22, 0.22]},
        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.22, 0.22, 0.22]},
        "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.22, 0.22, 0.22]},
    }
    return {"parent": "minecraft:block/block", "textures": TEXTURES, "elements": elements, "display": display}


def blockstate():
    variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for part in ("head", "foot"):
            for right in (False, True):
                v = {"model": f"lunamod:block/dog_bed_{part}_{'right' if right else 'left'}"}
                if y:
                    v["y"] = y
                variants[f"facing={facing},part={part},right={str(right).lower()}"] = v
    return {"variants": variants}


def dump(obj, rel):
    path = os.path.join(ASSETS, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent="\t")
        f.write("\n")


if __name__ == "__main__":
    for part in ("head", "foot"):
        for right in (False, True):
            dump(quarter_model(part, right), f"models/block/dog_bed_{part}_{'right' if right else 'left'}.json")
    dump(item_model(), "models/item/dog_bed.json")
    dump(blockstate(), "blockstates/dog_bed.json")
