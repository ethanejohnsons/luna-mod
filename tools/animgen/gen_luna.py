"""Generates Luna's rig (geo.json bone hierarchy) and animation set.

Sign conventions (Bedrock json, as GeckoLib applies them):
  legs   +X rot -> foot swings backward
  neck   +X rot -> nose down
  torso  -X rot -> front rises (pivot at the hips)
  tail   +X rot -> tip rises (rest pose droops 35 deg)
  pos    +Y up, +Z backward
"""
import json, math, sys, copy
from pathlib import Path

REPO = sys.argv[1] if len(sys.argv) > 1 else str(Path(__file__).resolve().parents[2])
ASSETS = f"{REPO}/src/main/resources/assets/lunamod"
TAU = 2 * math.pi


# --------------------------------------------------------------------------- rig

def build_geo():
    src = json.load(open(f"{ASSETS}/geo/entity/luna.geo.json"))
    geo = src["minecraft:geometry"][0]
    old = {b["name"]: b for b in geo["bones"]}
    if "root" in old:
        apply_rig_tweaks(geo)
        return src  # already restructured

    def bone(name, parent, pivot, **kw):
        b = {"name": name}
        if parent:
            b["parent"] = parent
        b["pivot"] = pivot
        b.update(kw)
        return b

    body = copy.deepcopy(old["body"]); body["parent"] = "torso"
    head = copy.deepcopy(old["head"]); head["parent"] = "neck"
    tail = copy.deepcopy(old["tail"]); tail["parent"] = "torso"
    rightear = copy.deepcopy(old["rightear"])

    # The left ear used a 180 degree bone rotation to mirror the right one, which flips the
    # direction of every animated rotation. Rebuild it as a plain mirror so both ears animate
    # symmetrically (rot X same sign, rot Z opposite sign).
    leftear = {"name": "leftear", "parent": "head",
               "pivot": [-rightear["pivot"][0], rightear["pivot"][1], rightear["pivot"][2]], "cubes": []}
    for c in rightear["cubes"]:
        m = copy.deepcopy(c)
        m["origin"][0] = -(c["origin"][0] + c["size"][0])
        m["pivot"][0] = -c["pivot"][0]
        m["rotation"] = [c["rotation"][0], -c["rotation"][1], -c["rotation"][2]]
        m["mirror"] = True
        leftear["cubes"].append(m)

    legs = []
    for n in ("leg0", "leg1", "leg2", "leg3"):
        l = copy.deepcopy(old[n]); l["parent"] = "torso"; legs.append(l)

    geo["bones"] = [
        bone("root", None, [0, 0, 0]),
        bone("torso", "root", [0, 6, 7]),
        body,
        bone("neck", "torso", [0, 12, -6]),
        head, rightear, leftear,
        tail,
        *legs,
    ]
    apply_rig_tweaks(geo)
    return src


def apply_rig_tweaks(geo):
    bones = geo["bones"]
    by_name = {b["name"]: b for b in bones}
    # roll around the middle of the body (belly-up flop), not the ground
    by_name["root"]["pivot"] = [0, 10, 0]
    # carried toys render at this bone
    if "mouth" not in by_name:
        i = bones.index(by_name["head"]) + 1
        bones.insert(i, {"name": "mouth", "parent": "head", "pivot": [0, 9.5, -15.5]})


# --------------------------------------------------------------------------- animation helpers

def r2(v):
    v = round(v, 2)
    return 0.0 if v == 0 else v


class Anim:
    def __init__(self, length, loop=True, dt=0.05):
        self.length, self.loop, self.dt = length, loop, dt
        self.chan = {}  # (bone, channel) -> fn(t) -> (x,y,z)

    def set(self, bone, channel, fn):
        self.chan[(bone, channel)] = fn
        return self

    def rot(self, bone, fn):
        return self.set(bone, "rotation", fn)

    def pos(self, bone, fn):
        return self.set(bone, "position", fn)

    def scale(self, bone, fn):
        return self.set(bone, "scale", fn)

    def to_json(self):
        n = max(1, round(self.length / self.dt))
        times = [self.length * i / n for i in range(n + 1)]
        bones = {}
        for (b, ch), fn in self.chan.items():
            vals = [[r2(c) for c in fn(t)] for t in times]
            neutral = [1, 1, 1] if ch == "scale" else [0, 0, 0]
            if all(v == neutral for v in vals) and ch != "scale":
                continue
            keys = {}
            prev = None
            for i, (t, v) in enumerate(zip(times, vals)):
                nxt = vals[i + 1] if i + 1 < len(vals) else None
                if v == prev and v == nxt:
                    continue  # drop redundant hold keys
                keys[f"{r2(t)}"] = {"post": v, "lerp_mode": "catmullrom"}
                prev = v
            bones.setdefault(b, {})[ch] = keys
        out = {"animation_length": r2(self.length), "bones": bones}
        if self.loop is True:
            out = {"loop": True, **out}
        elif self.loop == "hold":
            out = {"loop": "hold_on_last_frame", **out}
        return out


def wave(t, period, phase=0.0):
    return math.sin(TAU * (t / period + phase))


def smooth(x):
    x = min(1.0, max(0.0, x))
    return x * x * (3 - 2 * x)


def ramp(t, t0, t1):
    """0 before t0, eases to 1 at t1."""
    return smooth((t - t0) / (t1 - t0)) if t1 > t0 else float(t >= t1)


def pulse(t, t0, peak, t1):
    """Eases 0 -> 1 between t0 and peak, back to 0 by t1."""
    if t <= peak:
        return ramp(t, t0, peak)
    return 1 - ramp(t, peak, t1)


def mix(a, b, f):
    return tuple(x + (y - x) * f for x, y in zip(a, b))


def V(x=0.0, y=0.0, z=0.0):
    return (x, y, z)


LEGS = ("leg0", "leg1", "leg2", "leg3")  # leg0/1 hind, leg2/3 front; 0/2 one side, 1/3 the other
EARS = ("rightear", "leftear")


def ear_rot(side, x, z):
    """Ears are mirrored: Z rotation flips sign on the left ear."""
    return V(x, 0, z if side == "rightear" else -z)


# --------------------------------------------------------------------------- poses
# Each pose is a dict of (bone, channel) -> vec3, used as a base for idle loops and transitions.

SIT = {
    ("root", "position"): V(0, -4, 0),
    ("torso", "rotation"): V(-22, 0, 0),
    ("leg0", "rotation"): V(-63, 0, 0), ("leg1", "rotation"): V(-63, 0, 0),
    ("leg2", "rotation"): V(18, 0, 0), ("leg3", "rotation"): V(18, 0, 0),
    ("leg2", "scale"): V(1, 1.08, 1), ("leg3", "scale"): V(1, 1.08, 1),
    ("neck", "rotation"): V(17, 0, 0),
}

# Lying legs sit out to the sides of the body; any face flush with the belly or flanks z-fights,
# and the body's breathing scale would push through them
LIE = {
    ("root", "position"): V(0, -5.5, 0),
    ("leg0", "rotation"): V(86, 14, -8), ("leg1", "rotation"): V(86, -14, 8),
    ("leg0", "position"): V(-1.2, 0.3, 0), ("leg1", "position"): V(1.2, 0.3, 0),
    ("leg2", "rotation"): V(-86, -12, 0), ("leg3", "rotation"): V(-86, 12, 0),
    ("leg2", "position"): V(-1.0, 0.3, 0), ("leg3", "position"): V(1.0, 0.3, 0),
}

SLEEP = {
    **LIE,
    ("neck", "rotation"): V(16, 0, 0),
    ("neck", "position"): V(0, -1.6, 0),
    ("rightear", "rotation"): ear_rot("rightear", 10, -14),
    ("leftear", "rotation"): ear_rot("leftear", 10, -14),
}


def pose_get(pose, bone, ch):
    return pose.get((bone, ch), V(1, 1, 1) if ch == "scale" else V())


def pose_channels(*poses):
    keys = set()
    for p in poses:
        keys |= set(p)
    return keys


def apply_pose(a, pose, extra=None):
    """Static pose plus optional per-channel additive fn(t)."""
    extra = extra or {}
    for key in pose_channels(pose) | set(extra):
        b, ch = key
        base = pose_get(pose, b, ch)
        add = extra.get(key)
        a.set(b, ch, (lambda base, add: lambda t: tuple(x + y for x, y in zip(base, add(t))) if add else base)(base, add))
    return a


def blend_poses(a, p0, p1, t0, t1, extra=None):
    """Eases from pose p0 to p1 between t0 and t1."""
    extra = extra or {}
    for key in pose_channels(p0, p1) | set(extra):
        b, ch = key
        v0, v1 = pose_get(p0, b, ch), pose_get(p1, b, ch)
        add = extra.get(key)

        def fn(t, v0=v0, v1=v1, add=add):
            v = mix(v0, v1, ramp(t, t0, t1))
            return tuple(x + y for x, y in zip(v, add(t))) if add else v

        a.set(b, ch, fn)
    return a


def ear_twitch(t, at, strength=16):
    return pulse(t, at, at + 0.07, at + 0.3) * strength


# --------------------------------------------------------------------------- movement set

def idle():
    L = 4.0
    a = Anim(L, dt=0.1)
    breath = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 2.0)
    a.scale("body", lambda t: V(1 + 0.025 * breath(t), 1, 1 + 0.03 * breath(t)))
    a.pos("torso", lambda t: V(0, 0.12 * breath(t), 0))
    a.rot("neck", lambda t: V(2.5 * wave(t, L, 0.1) - 1, 0, 4 * wave(t, L, 0.35)))
    a.rot("rightear", lambda t: ear_rot("rightear", 0, ear_twitch(t, 2.5) + 2 * breath(t)))
    a.rot("leftear", lambda t: ear_rot("leftear", 0, ear_twitch(t, 0.9) + ear_twitch(t, 3.3, 10) + 2 * breath(t)))
    return a


def swim():
    P = 0.9
    a = Anim(P, dt=P / 12)
    a.rot("torso", lambda t: V(-12 + 2 * wave(t, P / 2), 0, 2 * wave(t, P)))
    a.rot("neck", lambda t: V(-6 - 2 * wave(t, P / 2), 0, 0))
    for leg, base, amp, ph in (("leg2", -25, 35, 0.0), ("leg3", -25, 35, 0.5), ("leg0", 20, 25, 0.25), ("leg1", 20, 25, 0.75)):
        a.rot(leg, lambda t, b=base, A=amp, p=ph: V(b + A * wave(t, P, p), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 25, -6 + 3 * wave(t, P, 0.2)))
    return a


def airborne():
    a = Anim(0.5, dt=0.25)
    a.rot("torso", lambda t: V(-6, 0, 0))
    a.rot("leg2", lambda t: V(-38, 0, 0)); a.rot("leg3", lambda t: V(-34, 0, 0))
    a.rot("leg0", lambda t: V(36, 0, 0)); a.rot("leg1", lambda t: V(40, 0, 0))
    a.rot("neck", lambda t: V(4, 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 10, 18))
    return a


# --------------------------------------------------------------------------- resting

def sit_down():
    a = Anim(0.45, loop="hold", dt=0.05)
    return blend_poses(a, {}, SIT, 0.0, 0.45)


def sit_idle():
    L = 3.0
    a = Anim(L, dt=0.1)
    breath = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 1.5)
    apply_pose(a, SIT, {
        ("neck", "rotation"): lambda t: V(2 * wave(t, L, 0.2), 0, 5 * wave(t, L, 0.6) * ramp(t, 0.0, 0.5)),
        ("rightear", "rotation"): lambda t: ear_rot("rightear", 0, ear_twitch(t, 1.9)),
        ("leftear", "rotation"): lambda t: ear_rot("leftear", 0, ear_twitch(t, 0.6)),
        ("torso", "position"): lambda t: V(0, 0.12 * breath(t), 0),
    })
    a.scale("body", lambda t: V(1 + 0.025 * breath(t), 1, 1 + 0.03 * breath(t)))
    return a


def lie_down():
    # sit first, then slide the front legs out and settle
    a = Anim(0.9, loop="hold", dt=0.05)
    keys = pose_channels(SIT, LIE)
    for (b, ch) in keys:
        s, l = pose_get(SIT, b, ch), pose_get(LIE, b, ch)
        n = pose_get({}, b, ch)

        # the body only drops once the hind legs are out of the way
        settle = (0.72, 0.9) if b == "root" else (0.35, 0.9)

        def fn(t, s=s, l=l, n=n, settle=settle):
            if t < 0.35:
                return mix(n, s, ramp(t, 0.0, 0.35))
            return mix(s, l, ramp(t, *settle))

        a.set(b, ch, fn)

    # Hind legs can't swing from tucked-forward to splayed-back through the ground, so they
    # go around the outside: out sideways at hip height, sweep back, then roll flat.
    def hind(leg, side):
        lying = pose_get(LIE, leg, "rotation")

        def fn(t):
            if t < 0.35:
                return mix(V(), pose_get(SIT, "leg0", "rotation"), ramp(t, 0.0, 0.35))
            out = V(-10, 0, side * 85)
            if t < 0.55:
                # swing outward first so the paw stays above the ground
                sx = pose_get(SIT, "leg0", "rotation")[0]
                return V(sx + (out[0] - sx) * ramp(t, 0.38, 0.55), 0, out[2] * ramp(t, 0.35, 0.45))
            if t < 0.8:
                return mix(out, V(86, 0, side * 85), ramp(t, 0.55, 0.8))
            return mix(V(86, 0, side * 85), lying, ramp(t, 0.8, 0.9))
        return fn

    a.rot("leg0", hind("leg0", 1))
    a.rot("leg1", hind("leg1", -1))
    return a


def lie_idle():
    L = 5.0
    a = Anim(L, dt=0.125)
    breath = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 2.5)
    apply_pose(a, LIE, {
        ("neck", "rotation"): lambda t: V(3 * wave(t, L, 0.1) + 3, 0, 6 * wave(t, L, 0.4)),
        ("rightear", "rotation"): lambda t: ear_rot("rightear", 0, ear_twitch(t, 3.6)),
        ("leftear", "rotation"): lambda t: ear_rot("leftear", 0, ear_twitch(t, 1.4)),
    })
    a.scale("body", lambda t: V(1 + 0.03 * breath(t), 1, 1 + 0.035 * breath(t)))
    return a


def fall_asleep():
    a = Anim(1.2, loop="hold", dt=0.06)
    # head droops in two nods before settling
    extra = {("neck", "rotation"): lambda t: V(-6 * pulse(t, 0.3, 0.5, 0.8), 0, 0)}
    return blend_poses(a, LIE, SLEEP, 0.0, 1.2, extra)


def sleep():
    L = 6.0
    a = Anim(L, dt=0.15)
    breath = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 3.0)
    apply_pose(a, SLEEP, {
        # dreaming: a little paddle of the front paws and an ear flick
        ("leg2", "rotation"): lambda t: V(-9 * pulse(t, 3.6, 3.75, 3.9) + 7 * pulse(t, 3.9, 4.05, 4.3), 0, 0),
        ("leg3", "rotation"): lambda t: V(-7 * pulse(t, 3.75, 3.9, 4.1), 0, 0),
        ("rightear", "rotation"): lambda t: V(0, 0, ear_twitch(t, 1.2, 10)),
        ("neck", "rotation"): lambda t: V(1.5 * breath(t), 0, 0),
    })
    a.scale("body", lambda t: V(1 + 0.04 * breath(t), 1, 1 + 0.045 * breath(t)))
    return a


# --------------------------------------------------------------------------- tail

def tail(period, raise_, amp, z=0.0, dt=None, extra_x=None):
    a = Anim(period, dt=dt or period / 8)
    a.rot("tail", lambda t: V(raise_ + (extra_x(t) if extra_x else 0), amp * wave(t, period), z * wave(t, period / 2)))
    return a


def tail_lie():
    L = 4.0
    a = Anim(L, dt=0.1)
    # two lazy thumps, then still
    a.rot("tail", lambda t: V(-22 + 4 * pulse(t, 0.2, 0.5, 0.8) + 4 * pulse(t, 0.8, 1.1, 1.4), 14 * wave(t, 1.2) * (1 - ramp(t, 1.2, 1.8)), 0))
    return a


def tail_sleep():
    a = Anim(3.0, dt=0.25)
    a.rot("tail", lambda t: V(-26, 28, 0))
    return a


# --------------------------------------------------------------------------- triggered actions

def shake():
    L = 1.3
    a = Anim(L, loop=False, dt=0.035)
    env_head = lambda t: pulse(t, 0.0, 0.12, 0.45)
    env_body = lambda t: ramp(t, 0.12, 0.3) * (1 - ramp(t, 0.85, 1.1))
    env_tail = lambda t: ramp(t, 0.6, 0.75) * (1 - ramp(t, 1.05, 1.25))
    a.rot("neck", lambda t: V(-4 * env_body(t), 32 * env_head(t) * wave(t, 0.13) + 10 * env_body(t) * wave(t, 0.14, 0.25), 18 * env_head(t) * wave(t, 0.13, 0.2)))
    a.rot("body", lambda t: V(0, 0, 24 * env_body(t) * wave(t, 0.14)))
    a.rot("torso", lambda t: V(0, 6 * env_body(t) * wave(t, 0.14, 0.5), 0))
    a.pos("torso", lambda t: V(0, 0.4 * env_body(t), 0))
    a.rot("tail", lambda t: V(10 * env_tail(t), 40 * env_tail(t) * wave(t, 0.1), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 0, 38 * max(env_head(t), env_body(t)) * wave(t, 0.07, 0.1 if e == "rightear" else 0.6)))
    return a


def bark():
    a = Anim(0.4, loop=False, dt=0.02)
    hit = lambda t: pulse(t, 0.0, 0.07, 0.22)
    a.rot("neck", lambda t: V(-14 * hit(t) + 5 * pulse(t, 0.15, 0.22, 0.4), 0, 0))
    a.scale("body", lambda t: V(1 + 0.04 * hit(t), 1, 1 + 0.05 * hit(t)))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, -6 * hit(t), 14 * hit(t)))
    return a


def head_tilt():
    a = Anim(1.8, loop=False, dt=0.05)
    hold = lambda t: ramp(t, 0.0, 0.25) * (1 - ramp(t, 1.35, 1.75))
    flip = lambda t: ramp(t, 0.75, 0.95)  # tilt the other way halfway through
    a.rot("neck", lambda t: V(-6 * hold(t), 0, hold(t) * (24 - 46 * flip(t))))
    a.rot("rightear", lambda t: ear_rot("rightear", 0, 14 * hold(t) * (1 - flip(t))))
    a.rot("leftear", lambda t: ear_rot("leftear", 0, 14 * hold(t) * flip(t)))
    return a


def sniff():
    L = 2.2
    a = Anim(L, loop=False, dt=0.04)
    down = lambda t: ramp(t, 0.0, 0.35) * (1 - ramp(t, 1.7, 2.15))
    sniffs = lambda t: ramp(t, 0.35, 0.45) * (1 - ramp(t, 1.5, 1.7))
    a.rot("neck", lambda t: V(36 * down(t) + 4 * sniffs(t) * wave(t, 0.16), 12 * wave(t, 1.3, 0.1) * sniffs(t), 0))
    a.rot("torso", lambda t: V(4 * down(t), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, -12 * down(t), 0))
    return a


def flinch():
    a = Anim(0.45, loop=False, dt=0.03)
    hit = lambda t: pulse(t, 0.0, 0.06, 0.4)
    a.pos("torso", lambda t: V(0, -0.6 * hit(t), 1.4 * hit(t)))
    a.rot("neck", lambda t: V(-14 * hit(t), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 30 * hit(t), -10 * hit(t)))
    return a


def stretch():
    """Play-bow, hold, then shift forward to stretch the hind legs."""
    L = 2.4
    a = Anim(L, loop=False, dt=0.05)
    bow = lambda t: ramp(t, 0.1, 0.5) * (1 - ramp(t, 1.2, 1.55))
    fwd = lambda t: ramp(t, 1.25, 1.6) * (1 - ramp(t, 1.95, 2.35))
    pull = lambda t: ramp(t, 0.5, 0.9) * (1 - ramp(t, 1.1, 1.3))
    a.pos("root", lambda t: V(0, -0.5 * bow(t), 1.2 * pull(t) - 0.6 * fwd(t)))
    a.rot("torso", lambda t: V(14 * bow(t) - 6 * fwd(t), 0, 0))
    a.rot("leg2", lambda t: V(-84 * bow(t) + 6 * fwd(t), 0, 0))
    a.rot("leg3", lambda t: V(-84 * bow(t) + 6 * fwd(t), 0, 0))
    a.rot("leg0", lambda t: V(-14 * bow(t) + 40 * fwd(t), 0, 0))
    a.rot("leg1", lambda t: V(-14 * bow(t) + 40 * fwd(t), 0, 0))
    a.rot("neck", lambda t: V(-8 * bow(t) - 10 * fwd(t), 0, 0))
    a.rot("tail", lambda t: V(30 * bow(t), 25 * bow(t) * wave(t, 0.35), 0))
    a.scale("body", lambda t: V(1, 1 + 0.06 * pull(t) + 0.05 * fwd(t), 1))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 0, 10 * bow(t)))
    return a


# --------------------------------------------------------------------------- goofy & social

BEG = {**SIT, ("leg2", "rotation"): V(-55, 0, 0), ("neck", "rotation"): V(12, 0, 8)}


def beg():
    """Sitting pretty with one paw up, for whoever's holding food."""
    L = 1.2
    a = Anim(L, dt=0.05)
    apply_pose(a, BEG, {
        ("leg2", "rotation"): lambda t: V(10 * wave(t, 0.6), 0, 0),
        ("neck", "rotation"): lambda t: V(0, 0, 4 * wave(t, L)),
        ("rightear", "rotation"): lambda t: ear_rot("rightear", -8, 10),
        ("leftear", "rotation"): lambda t: ear_rot("leftear", -8, 10),
    })
    return a


def eat():
    L = 2.0
    a = Anim(L, loop=False, dt=0.04)
    down = lambda t: ramp(t, 0.0, 0.3) * (1 - ramp(t, 1.65, 2.0))
    chew = lambda t: ramp(t, 0.3, 0.4) * (1 - ramp(t, 1.5, 1.65))
    a.rot("neck", lambda t: V(42 * down(t) + 6 * chew(t) * wave(t, 0.25), 4 * chew(t) * wave(t, 0.5), 0))
    a.rot("torso", lambda t: V(5 * down(t), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, -6 * down(t), 5 * chew(t) * wave(t, 0.25)))
    return a


def happy_wiggle():
    L = 1.4
    a = Anim(L, loop=False, dt=0.035)
    env = lambda t: ramp(t, 0.0, 0.15) * (1 - ramp(t, 1.1, 1.4))
    a.rot("torso", lambda t: V(0, 12 * env(t) * wave(t, 0.28), 0))
    a.rot("body", lambda t: V(0, 0, 5 * env(t) * wave(t, 0.28, 0.25)))
    a.pos("root", lambda t: V(0, 0.5 * env(t) * max(0.0, wave(t, 0.28)), 0))
    a.rot("neck", lambda t: V(-6 * env(t), 0, 8 * env(t) * wave(t, 0.56)))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 0, 12 * env(t) * wave(t, 0.28)))
    return a


def play_bow():
    L = 1.3
    a = Anim(L, loop=False, dt=0.035)
    bow = lambda t: ramp(t, 0.0, 0.25) * (1 - ramp(t, 1.0, 1.3))
    a.pos("root", lambda t: V(0, -0.5 * bow(t) + 0.6 * bow(t) * max(0.0, wave(t, 0.65)), 0))
    a.rot("torso", lambda t: V(14 * bow(t), 8 * bow(t) * wave(t, 0.3), 0))
    for leg in ("leg2", "leg3"):
        a.rot(leg, lambda t: V(-84 * bow(t), 0, 0))
    for leg in ("leg0", "leg1"):
        a.rot(leg, lambda t: V(-14 * bow(t), 0, 0))
    a.rot("neck", lambda t: V(-14 * bow(t), 0, 0))
    a.rot("tail", lambda t: V(35 * bow(t), 35 * bow(t) * wave(t, 0.22), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 0, 12 * bow(t)))
    return a


def tug():
    """Tug of war: hips dropped and paws braced out in front, shaking the rope side to side."""
    P = 0.6
    a = Anim(P, dt=P / 12)
    shake = lambda t: wave(t, P / 2)
    # the root drop, torso tilt and leg angles are matched so all four paws stay on the ground
    a.pos("root", lambda t: V(0, -1.2, 0))
    a.rot("torso", lambda t: V(-4, 3 * wave(t, P), 0))
    for leg in ("leg2", "leg3"):
        a.rot(leg, lambda t: V(-22, 0, 0))
    for leg, ph in (("leg0", 0.0), ("leg1", 0.5)):
        a.rot(leg, lambda t, ph=ph: V(-37 + 3 * wave(t, P, ph), 0, 0))
    a.rot("neck", lambda t: V(16, 20 * shake(t), 10 * shake(t)))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 25, 10 + 6 * wave(t, P / 2, 0.25)))
    return a


def tail_chase():
    """Three spins after her own tail, head turned back toward it."""
    L = 3.0
    a = Anim(L, loop=False, dt=0.04)
    env = lambda t: ramp(t, 0.0, 0.2) * (1 - ramp(t, 2.7, 3.0))
    a.rot("root", lambda t: V(0, 1080 * ramp(t, 0.2, 2.75), 0))
    a.rot("neck", lambda t: V(4 * env(t), 35 * env(t), 0))
    a.rot("torso", lambda t: V(0, 10 * env(t), 0))
    a.rot("tail", lambda t: V(20 * env(t), -35 * env(t) + 15 * env(t) * wave(t, 0.2), 0))
    for i, leg in enumerate(LEGS):
        a.rot(leg, lambda t, i=i: V(22 * env(t) * wave(t, 0.25, i * 0.25), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 20 * env(t), 10 * env(t) * wave(t, 0.25)))
    return a


def sneeze():
    L = 1.0
    a = Anim(L, loop=False, dt=0.025)
    build = lambda t: ramp(t, 0.0, 0.35) * (1 - ramp(t, 0.38, 0.45))
    snap = lambda t: pulse(t, 0.38, 0.45, 0.75)
    shake = lambda t: ramp(t, 0.6, 0.7) * (1 - ramp(t, 0.9, 1.0))
    a.rot("neck", lambda t: V(-14 * build(t) + 30 * snap(t), 10 * shake(t) * wave(t, 0.15), 0))
    a.scale("body", lambda t: V(1 + 0.05 * snap(t), 1, 1 + 0.06 * snap(t)))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 20 * snap(t), -10 * build(t) + 20 * snap(t) * wave(t, 0.08)))
    return a


def flop():
    """Rolls onto her back for belly rubs, wiggles, and rolls back up."""
    L = 3.6
    a = Anim(L, loop=False, dt=0.04)
    roll = lambda t: 90 * ramp(t, 0.35, 0.7) + 90 * ramp(t, 0.7, 1.0) - 180 * ramp(t, 2.8, 3.3)
    crouch = lambda t: ramp(t, 0.0, 0.35) * (1 - ramp(t, 3.2, 3.6))
    on_back = lambda t: ramp(t, 0.7, 1.0) * (1 - ramp(t, 2.8, 3.1))
    wiggle = lambda t: ramp(t, 1.0, 1.2) * (1 - ramp(t, 2.6, 2.8))

    def drop(t):
        r = roll(t)
        return -5 * min(r, 90) / 90 - max(0.0, r - 90) / 90 - 1.5 * crouch(t) * (1 - min(r, 90) / 90)

    a.rot("root", lambda t: V(0, 0, roll(t)))
    a.pos("root", lambda t: V(0, drop(t), 0))
    a.rot("torso", lambda t: V(0, 10 * wiggle(t) * wave(t, 0.6), 0))
    for leg, base, ph in (("leg2", -35, 0.0), ("leg3", -35, 0.5), ("leg0", 25, 0.25), ("leg1", 25, 0.75)):
        a.rot(leg, lambda t, b=base, p=ph: V(b * max(on_back(t), 0.4 * crouch(t)) + 15 * wiggle(t) * wave(t, 0.3, p), 0, 0))
    # upside down, "nose down" lifts the head off the ground
    a.rot("neck", lambda t: V(15 * on_back(t), 10 * wiggle(t) * wave(t, 0.6, 0.3), 0))
    a.pos("neck", lambda t: V(0, -2.2 * on_back(t), 0))
    a.rot("tail", lambda t: V(0, 30 * on_back(t) * wave(t, 0.25), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 25 * on_back(t), -25 * on_back(t)))
    return a


def yawn():
    L = 2.2
    a = Anim(L, loop=False, dt=0.05)
    up = lambda t: ramp(t, 0.0, 0.6) * (1 - ramp(t, 1.5, 2.1))
    a.rot("neck", lambda t: V(-32 * up(t), 0, 6 * up(t)))
    a.rot("torso", lambda t: V(4 * up(t), 0, 0))
    a.scale("body", lambda t: V(1, 1 + 0.04 * up(t), 1 + 0.03 * up(t)))
    for leg in ("leg2", "leg3"):
        a.rot(leg, lambda t: V(-12 * up(t), 0, 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 25 * up(t), -10 * up(t)))
    return a


def howl():
    """Sits back and howls at the sky."""
    L = 3.6
    a = Anim(L, loop=False, dt=0.05)
    sit = lambda t: ramp(t, 0.0, 0.4) * (1 - ramp(t, 3.2, 3.6))
    head = lambda t: ramp(t, 0.45, 0.8) * (1 - ramp(t, 2.9, 3.3))
    for (b, ch), v in SIT.items():
        if (b, ch) == ("neck", "rotation"):
            continue
        n = pose_get({}, b, ch)
        a.set(b, ch, lambda t, v=v, n=n: mix(n, v, sit(t)))
    a.rot("neck", lambda t: V(17 * sit(t) - 55 * head(t), 2 * head(t) * wave(t, 0.2), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 30 * head(t), -8 * head(t)))
    a.rot("tail", lambda t: V(-16 * sit(t), 0, 0))
    return a


def dig():
    L = 3.0
    a = Anim(L, loop=False, dt=0.03)
    env = lambda t: ramp(t, 0.0, 0.3) * (1 - ramp(t, 2.6, 3.0))
    a.pos("root", lambda t: V(0, -0.6 * env(t), 0))
    a.rot("torso", lambda t: V(9 * env(t), 0, 0))
    a.rot("neck", lambda t: V(28 * env(t) + 4 * env(t) * wave(t, 0.3), 0, 0))
    a.rot("leg2", lambda t: V(env(t) * (-35 + 38 * wave(t, 0.22)), 0, 0))
    a.rot("leg3", lambda t: V(env(t) * (-35 + 38 * wave(t, 0.22, 0.5)), 0, 0))
    for leg in ("leg0", "leg1"):
        a.rot(leg, lambda t: V(-9 * env(t), 0, 0))
    a.rot("tail", lambda t: V(20 * env(t), 25 * env(t) * wave(t, 0.5), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, -10 * env(t), 8 * env(t) * wave(t, 0.22)))
    return a


def poop():
    """Circles to find the perfect spot, squats with a little shiver, then kicks the ground behind her."""
    L = 4.4
    a = Anim(L, loop=False, dt=0.04)
    circle = lambda t: ramp(t, 0.0, 0.1) * (1 - ramp(t, 1.1, 1.25))
    squat = lambda t: ramp(t, 1.2, 1.6) * (1 - ramp(t, 3.0, 3.3))
    shiver = lambda t: ramp(t, 1.6, 1.8) * (1 - ramp(t, 2.8, 3.0))
    kick = lambda t: ramp(t, 3.3, 3.4) * (1 - ramp(t, 4.1, 4.3))
    # the squat is most of the way to sitting, so it borrows the sit pose
    sq = lambda t: 0.65 * squat(t)
    a.rot("root", lambda t: V(0, 360 * ramp(t, 0.05, 1.15), 0))
    a.pos("root", lambda t: mix(V(), SIT[("root", "position")], sq(t)))
    a.rot("torso", lambda t: V(SIT[("torso", "rotation")][0] * sq(t) + 6 * kick(t), 0, 1.5 * shiver(t) * wave(t, 0.08)))
    a.rot("neck", lambda t: V(25 * circle(t) - 6 * squat(t) + 10 * kick(t), 0, 0))
    for i, leg in enumerate(("leg0", "leg1")):
        a.rot(leg, lambda t, i=i: V(22 * circle(t) * wave(t, 0.3, i * 0.5) + SIT[("leg0", "rotation")][0] * sq(t)
                                    + 55 * kick(t) * max(0.0, wave(t, 0.35, i * 0.5)), 0, 0))
    for i, leg in enumerate(("leg2", "leg3")):
        a.rot(leg, lambda t, i=i: V(22 * circle(t) * wave(t, 0.3, 0.25 + i * 0.5) + SIT[("leg2", "rotation")][0] * sq(t) - 10 * kick(t), 0, 0))
        a.scale(leg, lambda t: mix(V(1, 1, 1), SIT[("leg2", "scale")], sq(t)))
    a.rot("tail", lambda t: V(55 * squat(t) + 20 * circle(t), 6 * shiver(t) * wave(t, 0.1), 0))
    for e in EARS:
        a.rot(e, lambda t, e=e: ear_rot(e, 10 * squat(t), -12 * squat(t)))
    return a


def build_anims():
    anims = {
        # movement controller
        "idle": idle(),
        "swim": swim(),
        "airborne": airborne(),
        "sit_down": sit_down(),
        "sit_idle": sit_idle(),
        "lie_down": lie_down(),
        "lie_idle": lie_idle(),
        "fall_asleep": fall_asleep(),
        "sleep": sleep(),
        # tail controller
        "tail_relaxed": tail(1.6, 4, 16, dt=0.1),
        "tail_happy": tail(0.45, 24, 30, z=4),
        "tail_excited": tail(0.28, 34, 38, z=8),
        "tail_scared": tail(0.24, -28, 4),
        "tail_run": tail(0.4, 26, 8),
        "tail_swim": tail(1.2, 30, 18, dt=0.1),
        "tail_sit": tail(1.0, -16, 24),
        "tail_lie": tail_lie(),
        "tail_sleep": tail_sleep(),
        # action controller (triggered)
        "shake": shake(),
        "bark": bark(),
        "head_tilt": head_tilt(),
        "sniff": sniff(),
        "flinch": flinch(),
        "stretch": stretch(),
        "eat": eat(),
        "happy_wiggle": happy_wiggle(),
        "play_bow": play_bow(),
        "tail_chase": tail_chase(),
        "sneeze": sneeze(),
        "flop": flop(),
        "yawn": yawn(),
        "howl": howl(),
        "dig": dig(),
        "poop": poop(),
        "beg": beg(),
        "tug": tug(),
    }
    return {"format_version": "1.8.0", "animations": {k: v.to_json() for k, v in anims.items()}}


def dump(obj, path):
    with open(path, "w") as f:
        json.dump(obj, f, indent="\t")
        f.write("\n")


if __name__ == "__main__":
    dump(build_geo(), f"{ASSETS}/geo/entity/luna.geo.json")
    dump(build_anims(), f"{ASSETS}/animations/entity/luna.animation.json")
