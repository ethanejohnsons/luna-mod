"""Generates the 16x16 item and block textures for the toys, treat, food bowl and dog bed.

Shapes are described as point-in-shape functions, rasterized, then outlined and shaded so they
read like vanilla item sprites. Run from anywhere: python tools/texgen/gen_textures.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/lunamod/textures")


def save(img, kind, name):
    path = os.path.join(OUT, kind, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


def capsule(ax, ay, bx, by, r):
    return lambda x, y: seg_dist(x, y, ax, ay, bx, by) <= r


def circle(cx, cy, r):
    return lambda x, y: math.hypot(x - cx, y - cy) <= r


def union(*shapes):
    return lambda x, y: any(s(x, y) for s in shapes)


def sprite(layers, outline=True):
    """layers: list of (shape, color_fn(x, y)); later layers draw over earlier ones."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    filled = [[None] * 16 for _ in range(16)]
    for shape, color in layers:
        for y in range(16):
            for x in range(16):
                if shape(x + 0.5, y + 0.5):
                    filled[y][x] = color(x, y)

    def solid(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and filled[y][x] is not None

    for y in range(16):
        for x in range(16):
            c = filled[y][x]
            if c is None:
                continue
            r, g, b = c
            if not solid(x - 1, y - 1) or not solid(x, y - 1):
                r, g, b = (min(255, int(v * 1.18 + 12)) for v in (r, g, b))
            elif not solid(x + 1, y + 1) or not solid(x, y + 1):
                r, g, b = (int(v * 0.72) for v in (r, g, b))
            px[x, y] = (r, g, b, 255)
    if outline:
        for y in range(16):
            for x in range(16):
                if filled[y][x] is None and any(solid(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    neighbour = next(filled[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)) if solid(x + dx, y + dy))
                    px[x, y] = tuple(int(v * 0.35) for v in neighbour) + (255,)
    return img


def flat(c):
    return lambda x, y: c


def bone(ax, ay, bx, by, shaft, knob):
    nx, ny = by - ay, ax - bx
    n = math.hypot(nx, ny)
    nx, ny = nx / n * knob * 0.8, ny / n * knob * 0.8
    return union(
        capsule(ax, ay, bx, by, shaft),
        circle(ax + nx, ay + ny, knob), circle(ax - nx, ay - ny, knob),
        circle(bx + nx, by + ny, knob), circle(bx - nx, by - ny, knob),
    )


# ---------------------------------------------------------------- items

def tennis_ball():
    cx = cy = 8.0

    def color(x, y):
        # two seams curving towards each other, like a real tennis ball
        px, py = x + 0.5, y + 0.5
        for sx in (-1, 1):
            if abs(math.hypot(px - (cx + sx * 9.5), py - cy) - 6.6) < 0.55:
                return (240, 245, 225)
        return (190, 225, 45)

    return sprite([(circle(cx, cy, 6.2), color)])


def squeaky_bone():
    return sprite([(bone(4.2, 11.8, 11.8, 4.2, 1.5, 1.9), flat((245, 140, 185)))])


def dog_treat():
    rng = random.Random(4)
    speckles = {(rng.randrange(16), rng.randrange(16)) for _ in range(30)}
    return sprite([(bone(4.5, 8, 11.5, 8, 2.0, 2.2),
                    lambda x, y: (120, 70, 35) if (x, y) in speckles else (190, 125, 65))])


def rope_toy():
    def twist(x, y):
        return (220, 45, 45) if (x + y + (x - y) // 3) % 4 < 2 else (240, 235, 220)

    knots = union(circle(3.8, 12.2, 2.7), circle(12.2, 3.8, 2.7))
    frays = union(capsule(1.5, 14.5, 2.6, 13.4, 0.6), capsule(3.5, 15.2, 3.9, 14, 0.5),
                  capsule(14.5, 1.5, 13.4, 2.6, 0.6), capsule(15.2, 3.5, 14, 3.9, 0.5))
    return sprite([
        (frays, flat((225, 215, 190))),
        (capsule(4, 12, 12, 4, 2.0), twist),
        (knots, flat((60, 120, 210))),
    ])


def rubber_chicken():
    yellow = (250, 215, 50)
    img = sprite([
        (union(capsule(11, 12, 12.5, 15, 0.5), capsule(7, 12.5, 7.5, 15, 0.5)), flat((235, 130, 30))),
        (capsule(12.5, 3.2, 15, 3.8, 0.8), flat((235, 130, 30))),
        (union(capsule(10.8, 1.4, 11.8, 0.8, 0.9)), flat((225, 40, 40))),
        (union(capsule(3, 10, 11, 10.5, 3.0), capsule(5.5, 8.6, 10.4, 3.6, 1.2), circle(11, 3.4, 2.2), capsule(1.5, 8, 3.5, 10, 1.1)), flat(yellow)),
    ])
    img.putpixel((11, 3), (25, 25, 25, 255))
    return img


def ellipse(cx, cy, rx, ry):
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def dog_poop_item():
    brown = lambda x, y: (115, 72, 38) if y % 3 else (95, 58, 30)
    return sprite([(union(ellipse(8, 12.3, 6.2, 2.4), ellipse(8, 9.3, 4.6, 2.0), ellipse(8, 6.6, 3.0, 1.7),
                          capsule(8, 5, 9.5, 2.8, 0.9)), brown)])


def luna_skull():
    """A dog skull in profile, snout to the right, with the lower jaw hanging slightly open."""
    bone_c = lambda x, y: (236, 228, 204) if (x + 2 * y) % 9 else (220, 211, 184)
    hollow = flat((52, 42, 36))
    tooth = flat((250, 247, 236))
    return sprite([
        (union(capsule(4.6, 13.2, 13.4, 12.6, 1.1), capsule(4.6, 13.2, 5.0, 10.6, 1.1)), bone_c),  # lower jaw
        (union(ellipse(5.4, 6.6, 4.6, 4.1), capsule(8.0, 8.0, 14.0, 8.6, 1.6),
               capsule(5.0, 3.6, 11.8, 6.4, 1.3), capsule(2.2, 9.4, 5.0, 10.2, 1.3)), bone_c),
        (capsule(6.4, 11.3, 13.6, 11.0, 0.55), hollow),                                         # gap between the jaws
        (union(capsule(12.0, 10.0, 12.0, 12.3, 0.55), capsule(9.2, 12.3, 9.2, 11.0, 0.5)), tooth),  # fangs
        (ellipse(9.4, 6.9, 1.6, 1.5), hollow),                                                  # eye socket
        (circle(14.6, 8.0, 0.75), hollow),                                                      # nose
    ])


# ---------------------------------------------------------------- blocks

def noise_tex(base, spread, seed, fn=None):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = fn(x, y, rng) if fn else base
            d = rng.randint(-spread, spread)
            img.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    return img


def food_bowl():
    rows = [random.Random(9 + y).randint(-10, 10) for y in range(16)]

    def fn(x, y, rng):
        if y >= 13:  # enamel band around the outside of the bowl
            return (200, 50, 50) if y < 15 else (160, 35, 35)
        v = 175 + rows[y] + (20 if y == 12 else 0)
        return (v, v + 3, v + 8)

    return noise_tex(None, 4, 1, fn)


def dog_poop_block():
    # horizontal bands so the stacked swirl reads as coils from the side
    def fn(x, y, rng):
        return (95, 58, 30) if y % 3 == 0 else (120, 76, 40)

    return noise_tex(None, 6, 7, fn)


def kibble():
    rng = random.Random(3)
    img = Image.new("RGBA", (16, 16), (70, 40, 20, 255))
    browns = [(150, 90, 45), (170, 110, 55), (125, 70, 35), (185, 130, 70), (140, 60, 40)]
    for _ in range(40):
        x, y = rng.randrange(16), rng.randrange(16)
        c = rng.choice(browns)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            img.putpixel(((x + dx) % 16, (y + dy) % 16), c + (255,))
        img.putpixel(((x + 1) % 16, (y + 1) % 16), tuple(int(v * 0.75) for v in c) + (255,))
    return img


def poop_smear():
    """Smeared poop, painted onto blocks pixel by pixel (see PoopSmearRenderer), so it covers the whole
    texture and tiles: brown with darker drag streaks running across it and a few lighter wet spots."""
    rng = random.Random(9)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            # streaks along a shallow diagonal, wrapping so neighbouring blocks line up
            streak = math.sin((x * 0.35 + y) * math.pi / 4 + math.sin(x * math.pi / 8) * 0.8)
            c = mix_rgb((112, 74, 40), (82, 52, 28), max(0.0, streak) * 0.8)
            if rng.random() < 0.08:
                c = mix_rgb(c, (140, 98, 56), 0.7)
            d = rng.randint(-4, 4)
            img.putpixel((x, y), tuple(max(0, min(255, int(v) + d)) for v in c) + (255,))
    return img


def plush_tex(seed, base, dark, light, tuft_contrast):
    """Soft plush fur: overlapping tufts of slightly different shades, blurred together so no single
    pixel stands out. Wraps around at the edges, so it tiles."""
    rng = random.Random(seed)
    value = [[0.0] * 16 for _ in range(16)]
    for _ in range(26):
        cx, cy, r = rng.uniform(0, 16), rng.uniform(0, 16), rng.uniform(1.6, 3.2)
        amount = rng.uniform(-1, 1) * tuft_contrast
        for y in range(16):
            for x in range(16):
                dx = min(abs(x + 0.5 - cx), 16 - abs(x + 0.5 - cx))
                dy = min(abs(y + 0.5 - cy), 16 - abs(y + 0.5 - cy))
                falloff = max(0.0, 1 - math.hypot(dx, dy * 0.8) / r)
                value[y][x] += amount * falloff
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = max(-1.0, min(1.0, value[y][x] + rng.uniform(-0.12, 0.12)))
            c = mix_rgb(base, dark, -v) if v < 0 else mix_rgb(base, light, v)
            img.putpixel((x, y), tuple(int(ch) for ch in c) + (255,))
    return img


def mix_rgb(a, b, f):
    return tuple(x + (y - x) * f for x, y in zip(a, b))


def dog_bed_fabric():
    # the bolster: soft light grey with a cool tint, like faux fur
    return plush_tex(5, (208, 209, 213), (178, 180, 186), (232, 233, 236), 0.75)


def dog_bed_cushion():
    # the cushion is a touch paler and flatter
    return plush_tex(4, (222, 223, 226), (204, 205, 210), (238, 239, 241), 0.5)


if __name__ == "__main__":
    for name, fn in (("tennis_ball", tennis_ball), ("squeaky_bone", squeaky_bone), ("dog_treat", dog_treat),
                     ("rope_toy", rope_toy), ("rubber_chicken", rubber_chicken), ("dog_poop", dog_poop_item),
                     ("luna_skull", luna_skull)):
        save(fn(), "item", name)
    for name, fn in (("food_bowl", food_bowl), ("kibble", kibble), ("dog_bed_fabric", dog_bed_fabric),
                     ("dog_bed_cushion", dog_bed_cushion), ("dog_poop", dog_poop_block),
                     ("poop_smear", poop_smear)):
        save(fn(), "block", name)

    # contact sheet for eyeballing
    if os.environ.get("SHEET"):
        names = [("item", n) for n in ("tennis_ball", "squeaky_bone", "dog_treat", "rope_toy", "rubber_chicken", "dog_poop", "luna_skull")] + \
                [("block", n) for n in ("food_bowl", "kibble", "dog_bed_fabric", "dog_bed_cushion", "dog_poop", "poop_smear")]
        sheet = Image.new("RGBA", (len(names) * 18 * 8, 18 * 8), (120, 120, 120, 255))
        for i, (kind, n) in enumerate(names):
            im = Image.open(os.path.join(OUT, kind, n + ".png")).resize((128, 128), Image.NEAREST)
            sheet.alpha_composite(im, (i * 144 + 8, 8))
        sheet.save(os.environ["SHEET"])
