#!/usr/bin/env python3
"""Generate core/character/src/main/assets/models/koki.glb.

Koki is an original round forest creature:
  * warm cream pear-shaped body with a soft belly patch
  * two curved signal-lime leaf crest leaves and a bud
  * large glossy dark eyes with double highlights, brows and a curved mouth
  * coral cheeks, rounded mitten arms and little feet

The exporter writes one skinned mesh split into per-material PBR primitives
and twelve looping skeletal animation clips (one per KokiCharacterState).
Only the Python standard library is used.
"""
import json
import math
import os
import struct

OUT = os.path.join(
    os.path.dirname(os.path.abspath(__file__)),
    "..",
    "core",
    "character",
    "src",
    "main",
    "assets",
    "models",
    "koki.glb",
)
os.makedirs(os.path.dirname(OUT), exist_ok=True)


# --------------------------------------------------------------------------
# Colour helpers (glTF baseColorFactor is linear RGB)
# --------------------------------------------------------------------------
def lin(hex_color):
    h = hex_color.lstrip("#")
    sr, sg, sb = (int(h[i : i + 2], 16) / 255.0 for i in (0, 2, 4))

    def to_linear(c):
        return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

    return (to_linear(sr), to_linear(sg), to_linear(sb))


# Flat, saturated colours and a dedicated ink material create a comic-book
# finish while preserving the existing rig and animation clips.
MATERIALS = [
    {"name": "body", "color": lin("FFF0D8"), "roughness": 1.0, "metallic": 0.0},
    {"name": "belly", "color": lin("FFFAEF"), "roughness": 1.0, "metallic": 0.0},
    {"name": "eye", "color": lin("202923"), "roughness": 0.72, "metallic": 0.0},
    {"name": "highlight", "color": lin("FFFFFF"), "roughness": 1.0, "metallic": 0.0,
     "emissive": lin("FFFFFF"), "emissiveStrength": 0.2},
    {"name": "brow", "color": lin("25312B"), "roughness": 1.0, "metallic": 0.0},
    {"name": "mouth", "color": lin("75453D"), "roughness": 1.0, "metallic": 0.0},
    {"name": "blush", "color": lin("F07F70"), "roughness": 1.0, "metallic": 0.0},
    {"name": "leaf", "color": lin("9BDE55"), "roughness": 1.0, "metallic": 0.0},
    {"name": "feet", "color": lin("E6B68C"), "roughness": 1.0, "metallic": 0.0},
    {"name": "ink", "color": lin("25312B"), "roughness": 1.0, "metallic": 0.0},
]
MAT = {m["name"]: i for i, m in enumerate(MATERIALS)}


# --------------------------------------------------------------------------
# Skeleton. Rest pose joints are translations only; the inverse bind matrix
# is the inverse of the accumulated rest translation.
# --------------------------------------------------------------------------
JOINTS = [
    ("root", -1, (0.0, 0.0, 0.0)),
    ("body", 0, (0.0, 0.0, 0.0)),
    ("eyeL", 1, (-0.17, 0.10, 0.41)),
    ("eyeR", 1, (0.17, 0.10, 0.41)),
    ("browL", 1, (-0.17, 0.255, 0.42)),
    ("browR", 1, (0.17, 0.255, 0.42)),
    ("mouth", 1, (0.0, -0.15, 0.43)),
    ("mouthOpen", 1, (0.0, -0.15, 0.435)),
    ("cheekL", 1, (-0.33, -0.03, 0.33)),
    ("cheekR", 1, (0.33, -0.03, 0.33)),
    ("armL", 1, (-0.47, 0.04, 0.02)),
    ("armR", 1, (0.47, 0.04, 0.02)),
    ("footL", 1, (-0.24, -0.49, 0.08)),
    ("footR", 1, (0.24, -0.49, 0.08)),
    ("leafL", 1, (-0.09, 0.46, 0.0)),
    ("leafR", 1, (0.09, 0.46, 0.0)),
    ("bud", 1, (0.0, 0.47, 0.0)),
    ("head", 1, (0.0, 0.0, 0.0)),
]
J = {name: i for i, (name, _, _) in enumerate(JOINTS)}


def rest_world(j):
    x = y = z = 0.0
    i = j
    while i != -1:
        t = JOINTS[i][2]
        x += t[0]
        y += t[1]
        z += t[2]
        i = JOINTS[i][1]
    return x, y, z


INV_BIND = []
for i in range(len(JOINTS)):
    wx, wy, wz = rest_world(i)
    INV_BIND.append([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, -wx, -wy, -wz, 1])


# --------------------------------------------------------------------------
# Geometry accumulation, grouped by material so each material is one
# primitive with proper PBR parameters.
# --------------------------------------------------------------------------
GROUPS = {m: {"pos": [], "nor": [], "jnt": [], "wgt": [], "idx": []} for m in range(len(MATERIALS))}


def append_mesh_group(group, positions, indices, joint):
    """Append skinned geometry with area-weighted vertex normals."""
    normals = [[0.0, 0.0, 0.0] for _ in positions]
    for k in range(0, len(indices), 3):
        a, b, c = indices[k], indices[k + 1], indices[k + 2]
        pa, pb, pc = positions[a], positions[b], positions[c]
        ux, uy, uz = pb[0] - pa[0], pb[1] - pa[1], pb[2] - pa[2]
        vx, vy, vz = pc[0] - pa[0], pc[1] - pa[1], pc[2] - pa[2]
        nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
        for idx in (a, b, c):
            normals[idx][0] += nx
            normals[idx][1] += ny
            normals[idx][2] += nz
    base = len(group["pos"])
    j = J[joint] if isinstance(joint, str) else joint
    for (px, py, pz), (nx, ny, nz) in zip(positions, normals):
        ln = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
        group["pos"].append((px, py, pz))
        group["nor"].append((nx / ln, ny / ln, nz / ln))
        group["jnt"].append(j)
        group["wgt"].append(1.0)
    group["idx"].extend(base + i for i in indices)


def add_mesh(positions, indices, joint, material):
    """Append a part and a slightly expanded, back-face ink shell.

    Reversing the shell winding lets back-face culling expose only its outer
    silhouette. The outline follows the same joint, so it stays attached during
    every animation instead of being a static sticker around the character.
    """
    append_mesh_group(GROUPS[material], positions, indices, joint)
    if material == MAT["ink"] or not positions:
        return

    centre = tuple(
        sum(point[axis] for point in positions) / len(positions)
        for axis in range(3)
    )
    outline_scale = 1.035
    outline_positions = [
        tuple(centre[axis] + (point[axis] - centre[axis]) * outline_scale
              for axis in range(3))
        for point in positions
    ]
    outline_indices = []
    for k in range(0, len(indices), 3):
        a, b, c = indices[k], indices[k + 1], indices[k + 2]
        outline_indices.extend((a, c, b))
    append_mesh_group(GROUPS[MAT["ink"]], outline_positions, outline_indices, joint)


def ellipsoid_mesh(cx, cy, cz, rx, ry, rz, u=24, v=16, pear=0.0, rot_z=0.0, rot_x=0.0, rot_y=0.0,
                   flatten_front=0.0):
    """Smooth UV ellipsoid with optional pear taper and rotation about its centre."""
    positions = []
    rz_c, rx_c = math.radians(rot_z), math.radians(rot_x)
    ry_c = math.radians(rot_y)
    for i in range(v + 1):
        phi = math.pi * i / v
        ny = math.cos(phi)
        ring = math.sin(phi)
        for k in range(u + 1):
            theta = 2 * math.pi * k / u
            nx = ring * math.cos(theta)
            nz = ring * math.sin(theta)
            # Pear taper: wider below the equator, slightly narrower on top.
            swell = 1.0 + pear * (-ny) * 0.14 - pear * ny * 0.06
            x = nx * rx * swell
            y = ny * ry
            z = nz * rz * swell
            if flatten_front > 0.0 and z > 0.0:
                z *= 1.0 - flatten_front * (z / rz)
            # rotate around X
            if rx_c:
                c, s = math.cos(rx_c), math.sin(rx_c)
                y, z = y * c - z * s, y * s + z * c
            # rotate around Y
            if ry_c:
                c, s = math.cos(ry_c), math.sin(ry_c)
                x, z = x * c + z * s, -x * s + z * c
            # rotate around Z
            if rz_c:
                c, s = math.cos(rz_c), math.sin(rz_c)
                x, y = x * c - y * s, x * s + y * c
            positions.append((cx + x, cy + y, cz + z))
    indices = []
    for i in range(v):
        for k in range(u):
            a = i * (u + 1) + k
            b = (i + 1) * (u + 1) + k
            c = (i + 1) * (u + 1) + k + 1
            d = i * (u + 1) + k + 1
            indices += [a, b, d, b, c, d]
    return positions, indices


def add_ellipsoid(cx, cy, cz, rx, ry, rz, joint, material, **kw):
    pos, idx = ellipsoid_mesh(cx, cy, cz, rx, ry, rz, **kw)
    add_mesh(pos, idx, joint, material)


def leaf_mesh(base, length, width, thickness, tilt_deg, curve, sweep=0.0, rings=14, seg=10):
    """Closed, curved leaf blade. Grows from base along +Y, tilted outward by
    tilt_deg around Z, curving forward (+Z) by `curve` and outward by `sweep`."""
    bx, by, bz = base
    tilt = math.radians(tilt_deg)
    positions = []
    for i in range(rings + 1):
        t = i / rings
        # Blade width: narrow base, broad middle, pointed tip.
        w = width * (math.sin(math.pi * (t ** 0.78)) ** 0.9) + 0.004
        th = thickness * (0.35 + 0.65 * math.sin(math.pi * min(1.0, t * 1.15))) + 0.002
        centre_y = length * t
        centre_z = curve * math.sin(math.pi * t)
        centre_x = sweep * t * t
        for k in range(seg):
            ang = 2 * math.pi * k / seg
            lx = w * math.cos(ang) + centre_x
            lz = th * math.sin(ang) + centre_z
            ly = centre_y
            # tilt around Z
            rx_ = lx * math.cos(tilt) - ly * math.sin(tilt)
            ry_ = lx * math.sin(tilt) + ly * math.cos(tilt)
            positions.append((bx + rx_, by + ry_, bz + lz))
    indices = []
    stride = seg
    for i in range(rings):
        for k in range(seg):
            a = i * stride + k
            b = i * stride + (k + 1) % seg
            c = (i + 1) * stride + (k + 1) % seg
            d = (i + 1) * stride + k
            indices += [a, b, d, b, c, d]
    # Base and tip caps.
    base_idx = len(positions)
    positions.append((bx, by, bz))
    for k in range(seg):
        indices += [base_idx, (k + 1) % seg, k]
    tip_x = sweep
    tip_y = length * math.cos(tilt)
    tip_x = tip_x * math.cos(tilt) - length * math.sin(tilt)
    tip_z = 0.0
    tip_idx = len(positions)
    positions.append((bx + tip_x, by + tip_y, bz + tip_z))
    last = rings * stride
    for k in range(seg):
        indices += [tip_idx, last + k, last + (k + 1) % seg]
    return positions, indices


def add_leaf(base, length, width, thickness, tilt_deg, curve, sweep, joint):
    pos, idx = leaf_mesh(base, length, width, thickness, tilt_deg, curve, sweep)
    add_mesh(pos, idx, joint, MAT["leaf"])


def mouth_arc_mesh(centre, half_width, curve, radius):
    """Smile-shaped tube around the mouth pivot. Rotating the mouth joint 180
    degrees around Z produces a frown; scaling Y makes a neutral line."""
    cx, cy, cz = centre
    segs = 18
    ring = 10
    positions = []
    centres = []
    for i in range(segs + 1):
        s = -1.0 + 2.0 * i / segs
        x = s * half_width
        y = curve * (s * s) - curve * 0.35
        centres.append((x, y))
    for i in range(segs + 1):
        s = -1.0 + 2.0 * i / segs
        x, y = centres[i]
        # tangent
        if i == 0:
            tx, ty = centres[1][0] - x, centres[1][1] - y
        elif i == segs:
            tx, ty = x - centres[i - 1][0], y - centres[i - 1][1]
        else:
            tx, ty = centres[i + 1][0] - centres[i - 1][0], centres[i + 1][1] - centres[i - 1][1]
        ln = math.hypot(tx, ty) or 1.0
        tx, ty = tx / ln, ty / ln
        nx, ny = -ty, tx
        r = radius * (0.55 + 0.45 * math.sin(math.pi * (i / segs) ** 0.9))
        for k in range(ring):
            ang = 2 * math.pi * k / ring
            ox = nx * r * math.cos(ang)
            oy = ny * r * math.cos(ang)
            oz = r * 0.9 * math.sin(ang)
            positions.append((cx + x + ox, cy + y + oy, cz + oz))
    indices = []
    for i in range(segs):
        for k in range(ring):
            a = i * ring + k
            b = i * ring + (k + 1) % ring
            c = (i + 1) * ring + (k + 1) % ring
            d = (i + 1) * ring + k
            indices += [a, b, d, b, c, d]
    return positions, indices


# --------------------------------------------------------------------------
# Build Koki in the rest pose (about 1.15 units tall, facing +Z).
# --------------------------------------------------------------------------
# Body: rounded pear.
add_ellipsoid(0.0, 0.0, 0.0, 0.50, 0.50, 0.44, "body", MAT["body"], u=44, v=30, pear=1.0)
# Soft raised belly.
add_ellipsoid(0.0, -0.07, 0.365, 0.31, 0.28, 0.105, "body", MAT["belly"], u=30, v=18)

# Feet: little rounded pods.
add_ellipsoid(-0.23, -0.50, 0.10, 0.16, 0.095, 0.21, "footL", MAT["feet"], u=20, v=12)
add_ellipsoid(0.23, -0.50, 0.10, 0.16, 0.095, 0.21, "footR", MAT["feet"], u=20, v=12)

# Arms: shoulder stub plus mitten hand, placed so the shoulder joint is the pivot.
for side, sx, joint in (("L", -1.0, "armL"), ("R", 1.0, "armR")):
    add_ellipsoid(sx * 0.50, 0.02, 0.03, 0.115, 0.20, 0.115, joint, MAT["body"],
                  u=18, v=12, rot_z=sx * -26.0)
    add_ellipsoid(sx * 0.585, -0.14, 0.05, 0.12, 0.115, 0.12, joint, MAT["body"],
                  u=18, v=12, rot_z=sx * -20.0)

# Cheeks: soft coral ovals on the face surface.
add_ellipsoid(-0.335, -0.035, 0.305, 0.085, 0.062, 0.045, "cheekL", MAT["blush"], u=18, v=12, rot_y=-28)
add_ellipsoid(0.335, -0.035, 0.305, 0.085, 0.062, 0.045, "cheekR", MAT["blush"], u=18, v=12, rot_y=28)

# Eyes: glossy dark beads with double highlights, slightly angled around the face.
for sx, joint in ((-1.0, "eyeL"), (1.0, "eyeR")):
    add_ellipsoid(sx * 0.17, 0.105, 0.405, 0.108, 0.138, 0.075, joint, MAT["eye"],
                  u=28, v=20, rot_y=sx * 14)
    add_ellipsoid(sx * 0.17 - 0.035, 0.155, 0.472, 0.032, 0.040, 0.020, joint, MAT["highlight"],
                  u=14, v=10)
    add_ellipsoid(sx * 0.17 + 0.035, 0.068, 0.470, 0.014, 0.016, 0.010, joint, MAT["highlight"],
                  u=10, v=8)

# Brows: soft rounded dashes above the eyes.
add_ellipsoid(-0.17, 0.268, 0.40, 0.105, 0.030, 0.032, "browL", MAT["brow"], u=18, v=10, rot_z=-10)
add_ellipsoid(0.17, 0.268, 0.40, 0.105, 0.030, 0.032, "browR", MAT["brow"], u=18, v=10, rot_z=10)

# Smile + open mouth (hidden at rest by the mouthOpen joint scale).
mp, mi = mouth_arc_mesh((0.0, -0.15, 0.435), 0.105, 0.070, 0.024)
add_mesh(mp, mi, "mouth", MAT["mouth"])
add_ellipsoid(0.0, -0.16, 0.425, 0.078, 0.060, 0.030, "mouthOpen", MAT["mouth"], u=20, v=12)

# Leaf crest: two curved leaves and a small bud.
add_leaf((-0.085, 0.44, -0.01), 0.32, 0.092, 0.030, 30.0, 0.075, -0.055, "leafL")
add_leaf((0.085, 0.44, -0.01), 0.32, 0.092, 0.030, -30.0, 0.075, 0.055, "leafR")
add_ellipsoid(0.0, 0.475, 0.0, 0.038, 0.05, 0.038, "bud", MAT["leaf"], u=14, v=10)


# --------------------------------------------------------------------------
# Animation sampling
# --------------------------------------------------------------------------
def quat_from_euler(rx, ry, rz):
    rx, ry, rz = math.radians(rx), math.radians(ry), math.radians(rz)
    cx, sx = math.cos(rx / 2), math.sin(rx / 2)
    cy, sy = math.cos(ry / 2), math.sin(ry / 2)
    cz, sz = math.cos(rz / 2), math.sin(rz / 2)
    return (
        sx * cy * cz + cx * sy * sz,
        cx * sy * cz - sx * cy * sz,
        cx * cy * sz + sx * sy * cz,
        cx * cy * cz - sx * sy * sz,
    )


def P(**kw):
    """Pose map: joint name -> (dx, dy, dz, rx, ry, rz, sx, sy, sz)."""
    return kw


IDENT = (0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0)


def wave(t, dur, cycles, phase=0.0):
    return math.sin(2 * math.pi * (t / dur) * cycles + phase)


def blink_at(t, dur, blink_times, half=0.075):
    """1 while open, near 0 during each blink inside a loop."""
    value = 1.0
    for bt in blink_times:
        d = abs(t - bt)
        d = min(d, dur - d) if dur else d
        if d < half:
            edge = min(1.0, d / (half * 0.45))
            value = min(value, 0.07 + (1.0 - 0.07) * edge)
    return value


def idle_pose(t, dur):
    b = wave(t, dur, 1)
    sway = wave(t, dur, 1, 0.7)
    blink = blink_at(t, dur, (3.75,), 0.09)
    p = P(
        body=(0.0, 0.012 * b, 0.0, 0.8 * b, 0.0, 1.1 * sway, 1.0 + 0.012 * b, 1.0 - 0.012 * b, 1.0 + 0.012 * b),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, blink, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, blink, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.62 + 0.08 * b, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.001, 0.001, 0.001),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -3.0 + 2.2 * sway, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 3.0 - 2.2 * sway, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 3.5 * wave(t, dur, 1, 0.4), 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -3.5 * wave(t, dur, 1, 0.9), 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0 + 0.04 * b, 1.0 + 0.04 * b, 1.0 + 0.04 * b),
    )
    return p


def curious_pose(t, dur):
    b = wave(t, dur, 1)
    blink = blink_at(t, dur, (2.3,), 0.09)
    p = P(
        body=(0.0, 0.018, 0.01, 2.0 + 1.0 * b, 11.0, -5.5, 1.0, 1.0, 1.0),
        eyeL=(0.012, 0.012, 0.0, 0.0, 0.0, 0.0, 1.08, 1.06 * blink, 1.0),
        eyeR=(0.012, 0.012, 0.0, 0.0, 0.0, 0.0, 1.08, 1.06 * blink, 1.0),
        browL=(0.0, 0.035, 0.0, 0.0, 0.0, -16.0, 1.0, 1.0, 1.0),
        browR=(0.0, -0.004, 0.0, 0.0, 0.0, 4.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.72, 0.55, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.55, 0.55, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -16.0 + 3.0 * b, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 12.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 8.0 + 3.0 * b, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -4.0 - 3.0 * b, 1.0, 1.0, 1.0),
    )
    return p


def happy_pose(t, dur):
    b = abs(math.sin(2 * math.pi * (t / dur) * 2))
    hop = -b * 0.065
    squeeze = 0.035 * b
    p = P(
        body=(0.0, hop, 0.0, 0.0, 0.0, 3.0 * wave(t, dur, 2), 1.0 + squeeze, 1.0 - squeeze, 1.0 + squeeze),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.06, 0.30, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.06, 0.30, 1.0),
        browL=(0.0, 0.018, 0.0, 0.0, 0.0, -8.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.018, 0.0, 0.0, 0.0, 8.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.05, 0.95, 1.0),
        mouthOpen=(0.0, 0.004, 0.0, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -72.0 + 22.0 * wave(t, dur, 2), 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 72.0 - 22.0 * wave(t, dur, 2, 0.5), 1.0, 1.0, 1.0),
        cheekL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0 + 0.08 * b, 1.0 + 0.08 * b, 1.0),
        cheekR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0 + 0.08 * b, 1.0 + 0.08 * b, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 9.0 + 6.0 * wave(t, dur, 2, 0.3), 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -9.0 + 6.0 * wave(t, dur, 2, 0.8), 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -12.0 * b, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, -12.0 * b, 0.0, 0.0, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0 + 0.1 * b, 1.0 + 0.1 * b, 1.0 + 0.1 * b),
    )
    return p


def greeting_pose(t, dur):
    w = wave(t, dur, 2)
    b = wave(t, dur, 1)
    p = P(
        body=(0.0, 0.012 * b, 0.0, 0.0, 0.0, 3.0 * b, 1.0, 1.0, 1.0),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.04, 0.36, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.04, 0.36, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.9, 1.0),
        mouthOpen=(0.0, 0.004, 0.0, 0.0, 0.0, 0.0, 0.85, 0.85, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 105.0 + 28.0 * w, 1.0, 1.0, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -8.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 8.0 + 4.0 * w, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -8.0 + 4.0 * w, 1.0, 1.0, 1.0),
    )
    return p


def thinking_pose(t, dur):
    b = wave(t, dur, 1)
    blink = blink_at(t, dur, (2.5,), 0.09)
    p = P(
        body=(0.0, 0.01, 0.0, 2.0 + 1.0 * b, -9.0, 5.0, 1.0, 1.0, 1.0),
        eyeL=(0.025, 0.028, 0.0, 0.0, 0.0, 0.0, 1.0, 0.95 * blink, 1.0),
        eyeR=(0.025, 0.028, 0.0, 0.0, 0.0, 0.0, 1.0, 0.95 * blink, 1.0),
        browL=(0.0, 0.018, 0.0, 0.0, 0.0, -7.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.018, 0.0, 0.0, 0.0, 10.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, -8.0, 0.72, 0.28, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.001, 0.001, 0.001),
        armL=(0.0, 0.03, 0.03, 0.0, 0.0, -96.0 + 4.0 * b, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 10.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, -7.0 + 3.0 * b, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, 7.0 + 3.0 * b, 1.0, 1.0, 1.0),
    )
    return p


def sleep_pose(t, dur):
    b = wave(t, dur, 1)
    p = P(
        body=(0.0, -0.055 + 0.008 * b, 0.0, 5.0 + 1.0 * b, 0.0, 2.0, 1.0 + 0.02 * b, 1.0 + 0.025 * b, 1.0 + 0.02 * b),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.02, 0.06, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.02, 0.06, 1.0),
        browL=(0.0, -0.012, 0.0, 0.0, 0.0, -6.0, 1.0, 1.0, 1.0),
        browR=(0.0, -0.012, 0.0, 0.0, 0.0, 6.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.66, 0.34, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.42, 0.35, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, 16.0, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, -16.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, -22.0 + 3.0 * b, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, 22.0 - 3.0 * b, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.96, 0.9, 0.96),
    )
    return p


def sad_pose(t, dur):
    b = wave(t, dur, 1)
    p = P(
        body=(0.0, -0.04 + 0.006 * b, 0.0, 3.0, 0.0, -3.5 + 1.0 * b, 0.985, 0.975, 0.985),
        eyeL=(0.0, -0.012, 0.0, 0.0, 0.0, 0.0, 1.0, 0.72, 1.0),
        eyeR=(0.0, -0.012, 0.0, 0.0, 0.0, 0.0, 1.0, 0.72, 1.0),
        browL=(0.0, 0.01, 0.0, 0.0, 0.0, 18.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.01, 0.0, 0.0, 0.0, -18.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 180.0, 0.9, 0.85, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.001, 0.001, 0.001),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, 14.0, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, -14.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, -18.0 + 2.0 * b, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, 18.0 - 2.0 * b, 1.0, 1.0, 1.0),
        cheekL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.92, 0.92, 1.0),
        cheekR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.92, 0.92, 1.0),
    )
    return p


def alert_pose(t, dur):
    jitter = wave(t, dur, 3)
    hop = abs(math.sin(2 * math.pi * (t / dur) * 2))
    # Clear anticipation, take-off and landing beats rather than a tiny idle
    # shake. The root/limbs remain on the existing rig and cross-fade safely.
    p = P(
        body=(0.0, 0.075 + 0.055 * hop, 0.0, -3.0 + 4.0 * hop, 0.0, 2.8 * jitter,
              1.0 + 0.065 * hop, 1.08 - 0.12 * hop, 1.0 + 0.045 * hop),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.2, 1.2, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.2, 1.2, 1.0),
        browL=(0.0, 0.045, 0.0, 0.0, 0.0, -12.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.045, 0.0, 0.0, 0.0, 12.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.9, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.7, 0.72, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -62.0 + 16.0 * jitter, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 62.0 + 16.0 * jitter, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 22.0 + 8.0 * jitter, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -22.0 + 8.0 * jitter, 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -16.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, -16.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.18, 1.18, 1.18),
    )
    return p


def angry_pose(t, dur):
    jitter = wave(t, dur, 4)
    stomp = abs(math.sin(2 * math.pi * (t / dur) * 2))
    p = P(
        body=(0.0, -0.012 + 0.006 * stomp, 0.025, 6.0, 0.0, 1.8 * jitter, 0.97, 1.03, 0.97),
        eyeL=(-0.006, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.68, 1.0),
        eyeR=(0.006, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.68, 1.0),
        browL=(0.0, -0.014, 0.0, 0.0, 0.0, -26.0, 1.05, 1.05, 1.0),
        browR=(0.0, -0.014, 0.0, 0.0, 0.0, 26.0, 1.05, 1.05, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 180.0, 1.05, 0.95, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.001, 0.001, 0.001),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, 34.0 + 5.0 * jitter, 1.05, 1.05, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, -34.0 + 5.0 * jitter, 1.05, 1.05, 1.0),
        cheekL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.18, 1.12, 1.0),
        cheekR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.18, 1.12, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 12.0 + 4.0 * jitter, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -12.0 + 4.0 * jitter, 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -6.0 * stomp, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, 6.0 * stomp, 0.0, 0.0, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.08, 1.08, 1.08),
    )
    return p


def urgent_pose(t, dur):
    jitter = wave(t, dur, 5)
    hop = abs(math.sin(2 * math.pi * (t / dur) * 2))
    p = P(
        body=(0.0, 0.095 + 0.075 * hop, 0.0, -5.0 + 6.0 * hop, 0.0, 4.0 * jitter,
              1.0 + 0.09 * hop, 1.12 - 0.18 * hop, 1.0 + 0.07 * hop),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.26, 1.26, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.26, 1.26, 1.0),
        browL=(0.0, 0.05, 0.0, 0.0, 0.0, -22.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.05, 0.0, 0.0, 0.0, 22.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.08, 1.0, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.95, 1.15, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -76.0 + 28.0 * jitter, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 76.0 + 28.0 * jitter, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 26.0 + 10.0 * jitter, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -26.0 + 10.0 * jitter, 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -22.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, -22.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.22, 1.22, 1.22),
    )
    return p


def dragging_pose(t, dur):
    flail = wave(t, dur, 3)
    kick = wave(t, dur, 2, 0.5)
    p = P(
        body=(0.0, 0.0, 0.0, 0.0, 0.0, 4.0 + 3.0 * flail, 1.06, 0.94, 1.0),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.12, 1.12, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.12, 1.12, 1.0),
        browL=(0.0, 0.025, 0.0, 0.0, 0.0, -12.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.025, 0.0, 0.0, 0.0, 12.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.9, 0.8, 1.0),
        mouthOpen=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.62, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -58.0 + 24.0 * flail, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 58.0 + 24.0 * flail, 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -22.0 * kick, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, 22.0 * kick, 0.0, 0.0, 1.0, 1.0, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, -12.0 + 6.0 * flail, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, 12.0 + 6.0 * flail, 1.0, 1.0, 1.0),
    )
    return p


def completed_pose(t, dur):
    hop = abs(math.sin(2 * math.pi * (t / dur) * 2))
    swing = wave(t, dur, 2)
    p = P(
        body=(0.0, -hop * 0.085, 0.0, 0.0, 0.0, 4.0 * swing, 1.0 + 0.03 * hop, 1.0 - 0.02 * hop, 1.0 + 0.03 * hop),
        eyeL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.08, 0.28, 1.0),
        eyeR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.08, 0.28, 1.0),
        browL=(0.0, 0.02, 0.0, 0.0, 0.0, -10.0, 1.0, 1.0, 1.0),
        browR=(0.0, 0.02, 0.0, 0.0, 0.0, 10.0, 1.0, 1.0, 1.0),
        mouth=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.12, 1.0, 1.0),
        mouthOpen=(0.0, 0.006, 0.0, 0.0, 0.0, 0.0, 1.1, 1.1, 1.0),
        armL=(0.0, 0.0, 0.0, 0.0, 0.0, -88.0 + 26.0 * swing, 1.0, 1.0, 1.0),
        armR=(0.0, 0.0, 0.0, 0.0, 0.0, 88.0 + 26.0 * swing, 1.0, 1.0, 1.0),
        cheekL=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.1, 1.1, 1.0),
        cheekR=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.1, 1.1, 1.0),
        leafL=(0.0, 0.0, 0.0, 0.0, 0.0, 12.0 + 8.0 * swing, 1.0, 1.0, 1.0),
        leafR=(0.0, 0.0, 0.0, 0.0, 0.0, -12.0 + 8.0 * swing, 1.0, 1.0, 1.0),
        footL=(0.0, 0.0, 0.0, -18.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        footR=(0.0, 0.0, 0.0, -18.0 * hop, 0.0, 0.0, 1.0, 1.0, 1.0),
        bud=(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.14, 1.14, 1.14),
    )
    return p


CLIPS = {
    "idle": (4.2, 20, idle_pose),
    "curious": (3.0, 20, curious_pose),
    "happy": (1.6, 24, happy_pose),
    "greeting": (1.8, 24, greeting_pose),
    "thinking": (3.2, 20, thinking_pose),
    "sleep": (4.0, 16, sleep_pose),
    "sad": (3.2, 20, sad_pose),
    "alert": (1.0, 24, alert_pose),
    "angry": (1.2, 24, angry_pose),
    "urgent": (0.9, 24, urgent_pose),
    "dragging": (1.1, 24, dragging_pose),
    "completed": (1.8, 24, completed_pose),
}


# --------------------------------------------------------------------------
# GLB writer
# --------------------------------------------------------------------------
BIN = bytearray()
BUFFER_VIEWS = []
ACCESSORS = []


def pad4():
    while len(BIN) % 4:
        BIN.append(0)


def add_view(data, target=None):
    pad4()
    offset = len(BIN)
    BIN.extend(data)
    view = {"buffer": 0, "byteOffset": offset, "byteLength": len(data)}
    if target is not None:
        view["target"] = target
    BUFFER_VIEWS.append(view)
    return len(BUFFER_VIEWS) - 1


def add_accessor(view, comp_type, count, type_, min_=None, max_=None):
    acc = {
        "bufferView": view,
        "byteOffset": 0,
        "componentType": comp_type,
        "count": count,
        "type": type_,
    }
    if min_ is not None:
        acc["min"] = min_
        if max_ is not None:
            acc["max"] = max_
    ACCESSORS.append(acc)
    return len(ACCESSORS) - 1


# Primitives
PRIMITIVES = []
all_positions = []
for mat_index, g in GROUPS.items():
    if not g["pos"]:
        continue
    n = len(g["pos"])
    pos_flat = [c for p in g["pos"] for c in p]
    nor_flat = [c for p in g["nor"] for c in p]
    jnt_flat = []
    wgt_flat = []
    for jn, w in zip(g["jnt"], g["wgt"]):
        jnt_flat += [jn, 0, 0, 0]
        wgt_flat += [w, 0.0, 0.0, 0.0]
    pos_data = struct.pack("<%df" % (n * 3), *pos_flat)
    nor_data = struct.pack("<%df" % (n * 3), *nor_flat)
    jnt_data = struct.pack("<%dB" % (n * 4), *jnt_flat)
    wgt_data = struct.pack("<%df" % (n * 4), *wgt_flat)
    idx_data = struct.pack("<%dH" % len(g["idx"]), *g["idx"])
    xs = [p[0] for p in g["pos"]]
    ys = [p[1] for p in g["pos"]]
    zs = [p[2] for p in g["pos"]]
    all_positions += g["pos"]
    pos_acc = add_accessor(
        add_view(pos_data, 34962), 5126, n, "VEC3",
        [min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)],
    )
    nor_acc = add_accessor(add_view(nor_data, 34962), 5126, n, "VEC3")
    jnt_acc = add_accessor(add_view(jnt_data, 34962), 5121, n, "VEC4")
    wgt_acc = add_accessor(add_view(wgt_data, 34962), 5126, n, "VEC4")
    idx_acc = add_accessor(add_view(idx_data, 34963), 5123, len(g["idx"]), "SCALAR")
    PRIMITIVES.append({
        "attributes": {
            "POSITION": pos_acc,
            "NORMAL": nor_acc,
            "JOINTS_0": jnt_acc,
            "WEIGHTS_0": wgt_acc,
        },
        "indices": idx_acc,
        "material": mat_index,
        "mode": 4,
    })

# Inverse bind matrices
ibm_flat = []
for m in INV_BIND:
    ibm_flat += m
ibm_data = struct.pack("<%df" % len(ibm_flat), *ibm_flat)
ibm_acc = add_accessor(add_view(ibm_data), 5126, len(JOINTS), "MAT4")

# Materials
material_defs = []
for m in MATERIALS:
    pbr = {
        "baseColorFactor": [m["color"][0], m["color"][1], m["color"][2], 1.0],
        "metallicFactor": m["metallic"],
        "roughnessFactor": m["roughness"],
    }
    d = {"name": m["name"], "pbrMetallicRoughness": pbr, "doubleSided": False}
    if "emissive" in m:
        e = m["emissive"]
        d["emissiveFactor"] = [e[0], e[1], e[2]]
    material_defs.append(d)

# Nodes: joints first, then the skinned mesh node.
NODES = []
for i, (name, parent, trans) in enumerate(JOINTS):
    node = {"name": name, "translation": list(trans)}
    # mouthOpen is hidden at rest and opened by animation clips.
    node["scale"] = [0.001, 0.001, 0.001] if name == "mouthOpen" else [1.0, 1.0, 1.0]
    NODES.append(node)
for i, (name, parent, trans) in enumerate(JOINTS):
    if parent >= 0:
        NODES[parent].setdefault("children", []).append(i)
mesh_node_index = len(NODES)
NODES.append({"name": "koki_mesh", "mesh": 0, "skin": 0})
NODES[0].setdefault("children", []).append(mesh_node_index)

SKINS = [{
    "name": "koki_rig",
    "inverseBindMatrices": ibm_acc,
    "skeleton": 0,
    "joints": list(range(len(JOINTS))),
}]

MESHES = [{"name": "koki", "primitives": PRIMITIVES}]

ANIMATIONS = []
for clip_name, (dur, fps, pose_fn) in CLIPS.items():
    n = max(2, int(round(dur * fps)) + 1)
    times = [dur * i / (n - 1) for i in range(n)]
    time_acc = add_accessor(
        add_view(struct.pack("<%df" % n, *times)), 5126, n, "SCALAR", [0.0], [dur]
    )
    channels = []
    samplers = []
    for j, (jname, _, base) in enumerate(JOINTS):
        trans_frames = []
        rot_frames = []
        scale_frames = []
        for t in times:
            pose = pose_fn(t, dur)
            vals = pose.get(jname, IDENT)
            dx, dy, dz, rx, ry, rz, sx, sy, sz = vals
            trans_frames += [base[0] + dx, base[1] + dy, base[2] + dz]
            rot_frames += list(quat_from_euler(rx, ry, rz))
            scale_frames += [sx, sy, sz]
        t_acc = add_accessor(
            add_view(struct.pack("<%df" % (n * 3), *trans_frames)), 5126, n, "VEC3"
        )
        r_acc = add_accessor(
            add_view(struct.pack("<%df" % (n * 4), *rot_frames)), 5126, n, "VEC4"
        )
        s_acc = add_accessor(
            add_view(struct.pack("<%df" % (n * 3), *scale_frames)), 5126, n, "VEC3"
        )
        for path, acc in (("translation", t_acc), ("rotation", r_acc), ("scale", s_acc)):
            samplers.append({"input": time_acc, "output": acc, "interpolation": "LINEAR"})
            channels.append({
                "sampler": len(samplers) - 1,
                "target": {"node": j, "path": path},
            })
    ANIMATIONS.append({"name": clip_name, "channels": channels, "samplers": samplers})

pad4()
gltf = {
    "asset": {"version": "2.0", "generator": "Koki GLB generator 1.3.0"},
    "scene": 0,
    "scenes": [{"name": "Koki", "nodes": [0]}],
    "nodes": NODES,
    "meshes": MESHES,
    "materials": material_defs,
    "skins": SKINS,
    "animations": ANIMATIONS,
    "accessors": ACCESSORS,
    "bufferViews": BUFFER_VIEWS,
    "buffers": [{"byteLength": len(BIN)}],
}
json_bytes = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
while len(json_bytes) % 4:
    json_bytes += b" "
total = 12 + 8 + len(json_bytes) + 8 + len(BIN)
with open(OUT, "wb") as f:
    f.write(struct.pack("<III", 0x46546C67, 2, total))
    f.write(struct.pack("<II", len(json_bytes), 0x4E4F534A))
    f.write(json_bytes)
    f.write(struct.pack("<II", len(BIN), 0x004E4942))
    f.write(BIN)

ys = [p[1] for p in all_positions]
print("wrote", os.path.normpath(OUT))
print("vertices", sum(len(g["pos"]) for g in GROUPS.values()),
      "triangles", sum(len(g["idx"]) // 3 for g in GROUPS.values()),
      "primitives", len(PRIMITIVES), "joints", len(JOINTS),
      "animations", len(ANIMATIONS), "bytes", total,
      "height", round(max(ys) - min(ys), 3))
