"""Generates the 2x2 dog bed's block models, blockstate and item model.

The bed is a plush, rounded-square donut bed: a domed bolster all the way round (lower at the FOOT end,
where Luna steps in) around a flat cushion. It's described as a 32x32 heightmap, and each quarter is
built from that with neighbouring columns of the same height merged into boxes. Each quarter is
modelled for facing=north (HEAD end to the north, LEFT half to the west) and the blockstate rotates it.
Every face gets an explicit UV so the item model, whose quarters sit outside the 0-16 range, samples
the right texels. Run from anywhere: python tools/modelgen/gen_dog_bed.py
"""
import json
import math
import os

ASSETS = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/lunamod")

SIZE = 32           # the whole bed, in pixels
CORNER_R = 9        # rounding of the outer corners
BOLSTER_W = 7       # how far in from the outside the bolster reaches
BOLSTER_H = 8.5     # top of the bolster's dome
EDGE_H = 2.5        # where the dome meets the ground on the outside
CUSHION_H = 3
FRONT_DIP = 0.4     # how much lower the bolster is at the FOOT end


def smoothstep(a, b, x):
    t = min(1.0, max(0.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


def inside_distance(x, z):
    """Distance in from the edge of the rounded square, negative outside it."""
    half = SIZE / 2
    qx = abs(x - half) - (half - CORNER_R)
    qz = abs(z - half) - (half - CORNER_R)
    outside = math.hypot(max(qx, 0), max(qz, 0)) + min(max(qx, qz), 0)
    return CORNER_R - outside


def column(x, z):
    """(height, is_cushion) of the pixel column at bed coordinates x, z (HEAD end at z=0)."""
    d = inside_distance(x + 0.5, z + 0.5)
    if d < 0:
        return 0, False
    if d >= BOLSTER_W:
        return CUSHION_H, True
    t = d / BOLSTER_W
    dome = math.sqrt(max(0.0, 1 - (2 * t - 1) ** 2))
    dip = 1 - FRONT_DIP * smoothstep(SIZE * 0.55, SIZE * 0.9, z + 0.5)
    return max(CUSHION_H, round(EDGE_H + (BOLSTER_H - EDGE_H) * dome * dip)), False


def boxes(part, right):
    """(from, to, cushion_top) boxes for one quarter, in block pixels."""
    ox = 16 if right else 0
    oz = 16 if part == "foot" else 0
    rows = []
    for z in range(16):
        runs, x = [], 0
        while x < 16:
            cell = column(ox + x, oz + z)
            x1 = x
            while x1 < 16 and column(ox + x1, oz + z) == cell:
                x1 += 1
            if cell[0] > 0:
                runs.append((x, x1, cell))
            x = x1
        rows.append(runs)
    # merge identical runs on consecutive rows into one box
    out, open_runs = [], {}
    for z, runs in enumerate(rows + [[]]):
        keys = set(runs)
        for key in list(open_runs):
            if key not in keys:
                x0, x1, (h, cushion) = key
                out.append(((x0, 0, open_runs.pop(key)), (x1, h, z), cushion))
        for key in runs:
            open_runs.setdefault(key, z)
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
