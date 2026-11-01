"""Offline preview of a GeckoLib geo + animation, mimicking GeckoLib 4's transform rules.

usage: python preview.py <geo.json> <anim.json> <texture.png> <out.png> <anim_name> [frames] [views]
"""
import json, math, sys
import numpy as np
from PIL import Image, ImageDraw


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]])


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]])


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]])


def tr(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def sc(x, y, z):
    return np.diag([x, y, z, 1.0])


def load_geo(path):
    g = json.load(open(path))["minecraft:geometry"][0]
    bones = {}
    for b in g["bones"]:
        bones[b["name"]] = b
    return g["description"], bones


def keyframes(chan):
    """Return sorted list of (time, vec3) for a channel."""
    if isinstance(chan, list):
        return [(0.0, chan)]
    out = []
    for k, v in chan.items():
        if isinstance(v, dict):
            v = v.get("post", v.get("pre"))
        out.append((float(k), v))
    out.sort()
    return out


def sample(chan, t):
    ks = keyframes(chan)
    if t <= ks[0][0]:
        return ks[0][1]
    for (t0, v0), (t1, v1) in zip(ks, ks[1:]):
        if t0 <= t <= t1:
            f = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return [a + (b - a) * f for a, b in zip(v0, v1)]
    return ks[-1][1]


def bone_matrices(bones, anim, t):
    mats = {}

    def get(name):
        if name in mats:
            return mats[name]
        b = bones[name]
        parent = mats_parent = np.eye(4)
        if "parent" in b:
            mats_parent = get(b["parent"])
        px, py, pz = b.get("pivot", [0, 0, 0])
        pivot = (-px, py, pz)
        r = b.get("rotation", [0, 0, 0])
        rot = [-math.radians(r[0]), -math.radians(r[1]), math.radians(r[2])]
        pos = [0, 0, 0]
        scale = [1, 1, 1]
        a = (anim or {}).get("bones", {}).get(name, {})
        if "rotation" in a:
            v = sample(a["rotation"], t)
            rot[0] += -math.radians(v[0]); rot[1] += -math.radians(v[1]); rot[2] += math.radians(v[2])
        if "position" in a:
            pos = sample(a["position"], t)
        if "scale" in a:
            scale = sample(a["scale"], t)
            if not isinstance(scale, list):
                scale = [scale] * 3
        m = (mats_parent @ tr(-pos[0], pos[1], pos[2]) @ tr(*pivot) @ rz(rot[2]) @ ry(rot[1]) @ rx(rot[0])
             @ sc(*scale) @ tr(-pivot[0], -pivot[1], -pivot[2]))
        mats[name] = m
        return m

    for n in bones:
        get(n)
    return mats


def face_colors(tex, cube):
    u, v = cube["uv"]
    sx, sy, sz = cube["size"]
    regions = {  # bedrock box uv layout
        "up": (u + sz, v, sx, sz), "down": (u + sz + sx, v, sx, sz),
        "east": (u, v + sz, sz, sy), "north": (u + sz, v + sz, sx, sy),
        "west": (u + sz + sx, v + sz, sz, sy), "south": (u + 2 * sz + sx, v + sz, sx, sy),
    }
    out = {}
    for k, (x, y, w, h) in regions.items():
        x0, y0 = int(x), int(y)
        x1, y1 = max(x0 + 1, int(round(x + w))), max(y0 + 1, int(round(y + h)))
        px = tex[y0:y1, x0:x1].reshape(-1, 4)
        px = px[px[:, 3] > 0]
        out[k] = tuple(px[:, :3].mean(0)) if len(px) else (255, 0, 255)
    return out


def cube_quads(cube):
    ox, oy, oz = cube["origin"]
    sx, sy, sz = cube["size"]
    inf = cube.get("inflate", 0)
    x0, x1 = -(ox + sx) - inf, -ox + inf
    y0, y1 = oy - inf, oy + sy + inf
    z0, z1 = oz - inf, oz + sz + inf
    P = lambda x, y, z: np.array([x, y, z, 1.0])
    q = {
        "up": [P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)],
        "down": [P(x0, y0, z0), P(x1, y0, z0), P(x1, y0, z1), P(x0, y0, z1)],
        "north": [P(x0, y0, z0), P(x1, y0, z0), P(x1, y1, z0), P(x0, y1, z0)],
        "south": [P(x0, y0, z1), P(x1, y0, z1), P(x1, y1, z1), P(x0, y1, z1)],
        "east": [P(x0, y0, z0), P(x0, y0, z1), P(x0, y1, z1), P(x0, y1, z0)],
        "west": [P(x1, y0, z0), P(x1, y0, z1), P(x1, y1, z1), P(x1, y1, z0)],
    }
    cm = np.eye(4)
    if "rotation" in cube:
        px, py, pz = cube.get("pivot", [0, 0, 0])
        r = cube["rotation"]
        cm = (tr(-px, py, pz) @ rz(math.radians(r[2])) @ ry(-math.radians(r[1])) @ rx(-math.radians(r[0]))
              @ tr(px, -py, -pz))
    return {k: [cm @ p for p in v] for k, v in q.items()}


VIEWS = {
    "side": ry(math.radians(90)),     # head (-Z) on the left
    "front": ry(math.radians(180)) @ np.eye(4),
    "q34": rx(math.radians(-20)) @ ry(math.radians(135)),
    "top": rx(math.radians(-90)),
}


def render(bones, tex, anim, t, view, size=220, scale=6.0):
    img = Image.new("RGB", (size, size), (235, 238, 242))
    d = ImageDraw.Draw(img)
    V = VIEWS[view]
    cy = size * 0.72
    cx = size / 2
    # ground line
    d.line([(0, cy), (size, cy)], fill=(160, 170, 160), width=1)
    mats = bone_matrices(bones, anim, t)
    polys = []
    light = np.array([0.4, 0.8, -0.45]); light /= np.linalg.norm(light)
    for name, b in bones.items():
        for cube in b.get("cubes", []):
            cols = face_colors(tex, cube)
            for face, pts in cube_quads(cube).items():
                w = [V @ mats[name] @ p for p in pts]
                a, bb, c = (w[0][:3], w[1][:3], w[2][:3])
                n = np.cross(bb - a, c - a)
                nl = np.linalg.norm(n)
                if nl == 0:
                    continue
                n /= nl
                depth = np.mean([p[2] for p in w])
                shade = 0.55 + 0.45 * abs(float(np.dot(n, light)))
                col = tuple(int(min(255, ch * shade)) for ch in cols[face])
                scr = [(cx + p[0] * scale, cy - p[1] * scale) for p in w]
                polys.append((depth, scr, col))
    polys.sort(key=lambda x: x[0])  # far (smaller z after view) first
    for _, scr, col in polys:
        d.polygon(scr, fill=col, outline=(40, 40, 40))
    return img


def main():
    geo, animf, texf, out, name = sys.argv[1:6]
    frames = int(sys.argv[6]) if len(sys.argv) > 6 else 6
    views = sys.argv[7].split(",") if len(sys.argv) > 7 else ["side", "q34"]
    _, bones = load_geo(geo)
    anims = json.load(open(animf))["animations"] if animf != "-" else {}
    anim = anims.get(name)
    length = float(anim.get("animation_length", 1)) if anim else 1
    tex = np.array(Image.open(texf).convert("RGBA"))
    size = 220
    sheet = Image.new("RGB", (size * frames, size * len(views) + 18), (255, 255, 255))
    d = ImageDraw.Draw(sheet)
    d.text((4, 2), f"{name}  len={length}s", fill=(0, 0, 0))
    for i in range(frames):
        t = length * i / frames if frames > 1 else 0
        for j, v in enumerate(views):
            im = render(bones, tex, anim, t, v, size)
            ImageDraw.Draw(im).text((4, size - 14), f"t={t:.2f}", fill=(0, 0, 0))
            sheet.paste(im, (i * size, 18 + j * size))
    sheet.save(out)


if __name__ == "__main__":
    main()
