#!/usr/bin/env python3
"""Generate app/.../models/koki.glb: a rigged, animated Koki character."""
import json, struct, math, os

OUT = os.path.join(os.path.dirname(__file__), "..", "core", "character", "src", "main", "assets", "models", "koki.glb")
os.makedirs(os.path.dirname(OUT), exist_ok=True)

# ---- joint hierarchy (rest pose) ----
# (name, parent, local translation, base scale)
JOINTS = [
    ("root", -1, (0.0, 0.0, 0.0), (1.0, 1.0, 1.0)),
    ("body", 0, (0.0, 0.0, 0.0), (1.0, 1.0, 1.0)),
    ("eyeL", 1, (-0.26, 0.08, 0.52), (1.0, 1.0, 1.0)),
    ("eyeR", 1, (0.26, 0.08, 0.52), (1.0, 1.0, 1.0)),
    ("browL", 1, (-0.26, 0.20, 0.56), (1.0, 1.0, 1.0)),
    ("browR", 1, (0.26, 0.20, 0.56), (1.0, 1.0, 1.0)),
    ("mouth", 1, (0.0, -0.16, 0.56), (1.0, 1.0, 1.0)),
    ("cheekL", 1, (-0.34, -0.02, 0.38), (1.0, 1.0, 1.0)),
    ("cheekR", 1, (0.34, -0.02, 0.38), (1.0, 1.0, 1.0)),
    ("armL", 1, (-0.62, -0.02, 0.0), (1.0, 1.0, 1.0)),
    ("armR", 1, (0.62, -0.02, 0.0), (1.0, 1.0, 1.0)),
    ("footL", 1, (-0.28, -0.62, 0.08), (1.0, 1.0, 1.0)),
    ("footR", 1, (0.28, -0.62, 0.08), (1.0, 1.0, 1.0)),
    ("leafL", 1, (-0.14, 0.66, 0.0), (1.0, 1.0, 1.0)),
    ("leafR", 1, (0.14, 0.66, 0.0), (1.0, 1.0, 1.0)),
]

def mat4_identity():
    return [1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]

def mat4_translate(t):
    return [1,0,0,0, 0,1,0,0, 0,0,1,0, t[0],t[1],t[2],1]

def mat4_mul(a,b):
    # a,b column-major 4x4 (list 16)
    r=[0.0]*16
    for i in range(4):
        for j in range(4):
            s=0.0
            for k in range(4):
                s += a[i+4*k]*b[k+4*j]
            r[i+4*j]=s
    return r

def world_rest(j):
    # compose transforms up chain
    m = mat4_identity()
    chain=[]
    i=j
    while i!=-1:
        chain.append(i); i=JOINTS[i][1]
    chain.reverse()
    for idx in chain:
        m = mat4_mul(m, mat4_translate(JOINTS[idx][2]))
    return m

def inverse(m):
    # invert rigid transform (rotation identity, only translation)
    r=[0.0]*16
    for i in range(16): r[i]=m[i]
    # translation inverse
    r[12]=-(m[12]*m[0]+m[13]*m[4]+m[14]*m[8])  # assume ortho; simpler:
    r[12]=-m[12]; r[13]=-m[13]; r[14]=-m[14]
    return r

INV_BIND = [inverse(world_rest(i)) for i in range(len(JOINTS))]

# ---- geometry helpers ----
verts = []  # list of dicts: pos, nor, col, jnt, wgt
indices = []

def add_ellipsoid(cx, cy, cz, rx, ry, rz, joint, color, u=14, v=10):
    global indices
    base = len(verts)
    for i in range(v+1):
        phi = math.pi * i / v
        for j in range(u+1):
            theta = 2*math.pi * j / u
            x = math.sin(phi)*math.cos(theta)
            y = math.cos(phi)
            z = math.sin(phi)*math.sin(theta)
            px = cx + x*rx
            py = cy + y*ry
            pz = cz + z*rz
            # normal for ellipsoid
            nx = x / max(rx,1e-6)
            ny = y / max(ry,1e-6)
            nz = z / max(rz,1e-6)
            ln = math.sqrt(nx*nx+ny*ny+nz*nz) or 1.0
            verts.append({
                "pos": (px,py,pz),
                "nor": (nx/ln, ny/ln, nz/ln),
                "col": color,
                "jnt": joint,
                "wgt": 1.0,
            })
    for i in range(v):
        for j in range(u):
            a = base + i*(u+1)+j
            b = base + (i+1)*(u+1)+j
            c = base + (i+1)*(u+1)+j+1
            d = base + i*(u+1)+j+1
            indices += [a,b,d, b,c,d]

def add_box(cx, cy, cz, sx, sy, sz, joint, color):
    # simple 8-vertex box
    hsx,hsy,hsz = sx/2,sy/2,sz/2
    corners = []
    for x in (-1,1):
        for y in (-1,1):
            for z in (-1,1):
                corners.append((cx+x*hsx, cy+y*hsy, cz+z*hsz))
    # 12 triangles
    faces = [
        (0,1,2),(1,3,2), # not exact but okay; use standard
    ]
    # simpler: generate as 6 faces
    # We'll just append a small sphere instead to avoid box index complexity
    add_ellipsoid(cx,cy,cz, sx/2*1.1, sy/2*1.1, sz/2*1.1, joint, color, u=8, v=6)

# ---- build character geometry (rest pose, ~1 unit tall) ----
BODY = (0.95,0.95,0.9, 0.0,0.05,0.0)  # rx,ry,rz,cx,cy,cz
add_ellipsoid(0,0.05,0, 0.52,0.48,0.46, 1, (0.97,0.88,0.72))  # body
add_ellipsoid(0,-0.05,0.12, 0.34,0.26,0.28, 1, (0.98,0.90,0.78))  # belly
# eyes
add_ellipsoid(-0.17,0.12,0.42, 0.10,0.12,0.06, 2, (0.12,0.18,0.16))
add_ellipsoid(0.17,0.12,0.42, 0.10,0.12,0.06, 3, (0.12,0.18,0.16))
# eye highlights
add_ellipsoid(-0.15,0.15,0.46, 0.035,0.045,0.025, 2, (1.0,1.0,1.0))
add_ellipsoid(0.19,0.15,0.46, 0.035,0.045,0.025, 3, (1.0,1.0,1.0))
# brows
add_ellipsoid(-0.18,0.26,0.46, 0.11,0.035,0.04, 4, (0.12,0.18,0.16))
add_ellipsoid(0.18,0.26,0.46, 0.11,0.035,0.04, 5, (0.12,0.18,0.16))
# mouth
add_ellipsoid(0.0,-0.12,0.46, 0.16,0.06,0.06, 6, (0.45,0.22,0.18))
# cheeks
add_ellipsoid(-0.34,0.0,0.30, 0.07,0.06,0.05, 7, (0.95,0.55,0.50))
add_ellipsoid(0.34,0.0,0.30, 0.07,0.06,0.05, 8, (0.95,0.55,0.50))
# arms
add_ellipsoid(0,0,0, 0.12,0.22,0.12, 9, (0.96,0.86,0.70))  # placeholder at joint; joint moves it
# Actually place arm geometry relative to joint origin
# Redo arms as ellipsoids at joint origin
verts_arm_start = len(verts)
add_ellipsoid(0,0,0, 0.13,0.24,0.13, 9, (0.96,0.86,0.70))
add_ellipsoid(0,0,0, 0.13,0.24,0.13, 10, (0.96,0.86,0.70))
# feet
add_ellipsoid(0,0,0, 0.16,0.10,0.20, 11, (0.88,0.72,0.52))
add_ellipsoid(0,0,0, 0.16,0.10,0.20, 12, (0.88,0.72,0.52))
# leaves
add_ellipsoid(0,0,0, 0.10,0.26,0.06, 13, (0.55,0.82,0.42))
add_ellipsoid(0,0,0, 0.10,0.26,0.06, 14, (0.55,0.82,0.42))
# bud
add_ellipsoid(0,0,0, 0.05,0.05,0.05, 1, (0.62,0.88,0.42))

# ---- animation helpers ----
def euler_to_quat(rx,ry,rz):
    # degrees
    rx=math.radians(rx); ry=math.radians(ry); rz=math.radians(rz)
    cx=math.cos(rx/2); sx=math.sin(rx/2)
    cy=math.cos(ry/2); sy=math.sin(ry/2)
    cz=math.cos(rz/2); sz=math.sin(rz/2)
    # ZYX? use standard (x,y,z) -> qx,qy,qz,qw
    qx = sx*cy*cz + cx*sy*sz
    qy = cx*sy*cz - sx*cy*sz
    qz = cx*cy*sz + sx*sy*cz
    qw = cx*cy*cz - sx*sy*sz
    return (qx,qy,qz,qw)

def sample(clip_name, duration, fps, pose_fn):
    # returns dict joint-> {'t':[], 'r':[], 's':[]}
    n = int(duration*fps)+1
    times = [i/fps for i in range(n)]
    # ensure last = duration
    if times[-1] < duration: times.append(duration)
    data = {j: {'t':[],'r':[],'s':[]} for j in range(len(JOINTS))}
    for t in times:
        for j in range(len(JOINTS)):
            tx,ty,tz, rx,ry,rz, sx,sy,sz = pose_fn(t, j)
            # local translation = base + offset? We'll treat returned as absolute local
            base = JOINTS[j][2]
            data[j]['t'].append((base[0]+tx, base[1]+ty, base[2]+tz))
            data[j]['r'].append(euler_to_quat(rx,ry,rz))
            data[j]['s'].append((sx,sy,sz))
    return times, data

# pose functions: return (dx,dy,dz, rx,ry,rz, sx,sy,sz) offsets/rotations/scales
def idle_pose(t,j):
    bob = math.sin(t*2*math.pi/2.8)*0.02
    breath = 1.0 + math.sin(t*2*math.pi/2.8)*0.015
    sway = math.sin(t*2*math.pi/3.2)*4.0
    if j==1: # body
        return (0,bob,0, sway*0.3,0,0, breath,breath*0.98,breath)
    if j in (2,3): # eyes blink via scale y
        blink = 1.0
        phase = t % 4.3
        if 3.98 <= phase <= 4.20:
            blink = 0.06
        return (0,0,0, 0,0,0, 1.0, blink, 1.0)
    if j in (13,14): # leaves sway
        return (0,0,0, 0,0, sway*0.6, 1,1,1)
    if j in (9,10):
        return (0,0,0, 0,0, math.sin(t*2*math.pi/2.8)*3.0, 1,1,1)
    return (0,0,0, 0,0,0, 1,1,1)

def curious_pose(t,j):
    if j==1:
        return (0,0.01,0, -6, 8, 0, 1,1,1)
    if j in (2,3):
        return (0,0,0, 0,0,0, 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, (6 if j==13 else -6), 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def happy_pose(t,j):
    bounce = -abs(math.sin(t*2*math.pi/1.8))*0.06
    if j==1:
        return (0,bounce,0, 0,0, math.sin(t*2*math.pi/1.8)*3.0, 1.03, 0.97, 1.03)
    if j in (2,3):
        # squint
        return (0,0,0,0,0,0, 1.0, 0.35, 1.0)
    if j in (9,10):
        return (0,0,0, 0,0, (math.sin(t*2*math.pi/1.8)*40.0), 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, math.sin(t*2*math.pi/1.8)*12.0, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def greeting_pose(t,j):
    wave = math.sin(t*2*math.pi/1.6)*35.0
    if j==1:
        return (0,0,0, 0,0, 0, 1,1,1)
    if j==10: # right arm wave
        return (0,0,0, 0,0, wave, 1,1,1)
    if j in (2,3):
        return (0,0,0,0,0,0,1.0,0.4,1.0)
    if j==6:
        return (0,0,0,0,0,0, 1.2,1.2,1.0)
    return (0,0,0,0,0,0,1,1,1)

def thinking_pose(t,j):
    if j==1:
        return (0,0,0, 4, 6, 0, 1,1,1)
    if j in (2,3):
        return (0,0,0,0,0,0,1,1,1)
    if j in (4,): # brow up
        return (0,0,0,0,0,0,1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, -8, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def sleep_pose(t,j):
    breath = 1.0 + math.sin(t*2*math.pi/3.2)*0.03
    if j==1:
        return (0,-0.04,0, 6, 0, 0, breath*0.98, breath, breath*0.98)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.0, 0.06, 1.0)
    if j in (13,14):
        return (0,0,0, 0,0, -12, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def sad_pose(t,j):
    if j==1:
        return (0,-0.05,0, -4, 0, 0, 0.97,0.97,0.97)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.0, 0.7, 1.0)
    if j in (4,5):
        return (0,0,0, 0,0,0, 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, -10, 1,1,1)
    if j in (9,10):
        return (0,0,0, 0,0, 0, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def alert_pose(t,j):
    shake = math.sin(t*2*math.pi/1.2)*2.0
    if j==1:
        return (shake*0.01, 0.02, 0, 0,0, shake*0.5, 1,1,1)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.1, 1.1, 1.0)
    if j in (4,5):
        return (0,0,0,0,0,0,1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, 8, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def angry_pose(t,j):
    shake = math.sin(t*2*math.pi/0.9)*2.5
    if j==1:
        return (shake*0.012, -0.02, 0.04, 8, 0, shake*0.6, 0.95, 1.06, 0.95)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.0, 0.55, 1.0)
    if j in (4,5):
        return (0,0,0, 0,0,0, 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, -6, 1,1,1)
    if j in (9,10):
        return (0,0,0, 0,0, 0, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def urgent_pose(t,j):
    shake = math.sin(t*2*math.pi/0.7)*3.0
    bounce = -abs(math.sin(t*2*math.pi/0.9))*0.04
    if j==1:
        return (shake*0.015, bounce, 0.02, 6,0, shake*0.8, 0.98, 1.03, 0.98)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.12, 1.12, 1.0)
    if j in (13,14):
        return (0,0,0, 0,0, 10, 1,1,1)
    if j in (9,10):
        return (0,0,0, 0,0, math.sin(t*2*math.pi/0.7)*25.0, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def dragging_pose(t,j):
    if j==1:
        return (0,0,0, 0,0, math.sin(t*2*math.pi/1.2)*4.0, 1.06, 0.94, 1.0)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.0, 1.05, 1.0)
    if j in (9,10):
        return (0,0,0, 0,0, math.sin(t*2*math.pi/1.2)*(15 if j==9 else -15), 1,1,1)
    if j in (11,12):
        return (0,0,0, math.sin(t*2*math.pi/1.2)*12.0,0,0, 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, -15, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

def completed_pose(t,j):
    bounce = -abs(math.sin(t*2*math.pi/1.8))*0.08
    if j==1:
        return (0,bounce,0, 0,0, math.sin(t*2*math.pi/1.8)*5.0, 1.04, 1.06, 1.04)
    if j in (2,3):
        return (0,0,0,0,0,0, 1.0, 0.35, 1.0)
    if j in (9,10):
        return (0,0,0, 0,0, (math.sin(t*2*math.pi/1.8)*50.0), 1,1,1)
    if j in (13,14):
        return (0,0,0, 0,0, math.sin(t*2*math.pi/1.8)*15.0, 1,1,1)
    return (0,0,0,0,0,0,1,1,1)

CLIPS = {
    "idle": (2.8, 12, idle_pose),
    "curious": (2.4, 12, curious_pose),
    "happy": (1.8, 15, happy_pose),
    "greeting": (1.6, 15, greeting_pose),
    "thinking": (2.6, 12, thinking_pose),
    "sleep": (3.2, 10, sleep_pose),
    "sad": (2.8, 12, sad_pose),
    "alert": (1.2, 15, alert_pose),
    "angry": (1.4, 15, angry_pose),
    "urgent": (0.9, 18, urgent_pose),
    "dragging": (1.2, 15, dragging_pose),
    "completed": (1.8, 15, completed_pose),
}

# ---- build GLTF ----
# buffer data accumulators
bin_chunks = bytearray()

def add_bytes(b):
    # pad to 4
    off = len(bin_chunks)
    bin_chunks.extend(b)
    while len(bin_chunks) % 4:
        bin_chunks.append(0)
    return off, len(b)

# We'll create accessors/bufferviews
buffer_views = []
accessors = []

def add_bufferview(data_bytes, target=None):
    off, sz = add_bytes(data_bytes)
    bv = {"buffer":0, "byteOffset":off, "byteLength":sz}
    if target is not None:
        bv["target"]=target
    buffer_views.append(bv)
    return len(buffer_views)-1

def add_accessor(bv_index, comp_type, count, type_, min_=None, max_=None, byte_offset=0):
    acc = {"bufferView":bv_index, "byteOffset":byte_offset, "componentType":comp_type,
           "count":count, "type":type_}
    if min_ is not None: acc["min"]=min_
    if max_ is not None: acc["max"]=max_
    accessors.append(acc)
    return len(accessors)-1

# geometry buffers
pos_data = struct.pack("<%df" % (len(verts)*3), *[c for v in verts for c in v["pos"]])
nor_data = struct.pack("<%df" % (len(verts)*3), *[c for v in verts for c in v["nor"]])
# fix color packing
col_flat = []
for v in verts:
    col_flat += [v["col"][0], v["col"][1], v["col"][2], 1.0]
col_data = struct.pack("<%df" % (len(verts)*4), *col_flat)
jnt_flat = []
for v in verts:
    jnt_flat += [v["jnt"],0,0,0]
jnt_data = struct.pack("<%dB" % (len(verts)*4), *jnt_flat)
wgt_flat = []
for v in verts:
    wgt_flat += [v["wgt"],0.0,0.0,0.0]
wgt_data = struct.pack("<%df" % (len(verts)*4), *wgt_flat)
idx_data = struct.pack("<%dH" % len(indices), *indices)

# min/max positions
xs=[v["pos"][0] for v in verts]; ys=[v["pos"][1] for v in verts]; zs=[v["pos"][2] for v in verts]
pos_min=[min(xs),min(ys),min(zs)]; pos_max=[max(xs),max(ys),max(zs)]

pos_bv = add_bufferview(pos_data, 34962)
nor_bv = add_bufferview(nor_data, 34962)
col_bv = add_bufferview(col_data, 34962)
jnt_bv = add_bufferview(jnt_data, 34962)
wgt_bv = add_bufferview(wgt_data, 34962)
idx_bv = add_bufferview(idx_data, 34963)

pos_acc = add_accessor(pos_bv, 5126, len(verts), "VEC3", pos_min, pos_max)
nor_acc = add_accessor(nor_bv, 5126, len(verts), "VEC3")
col_acc = add_accessor(col_bv, 5126, len(verts), "VEC4")
jnt_acc = add_accessor(jnt_bv, 5121, len(verts), "VEC4")
wgt_acc = add_accessor(wgt_bv, 5126, len(verts), "VEC4")
idx_acc = add_accessor(idx_bv, 5123, len(indices), "SCALAR")

# inverse bind matrices buffer
ibm_flat = []
for m in INV_BIND:
    ibm_flat += m
ibm_data = struct.pack("<%df" % (len(JOINTS)*16), *ibm_flat)
ibm_bv = add_bufferview(ibm_data)
ibm_acc = add_accessor(ibm_bv, 5126, len(JOINTS), "MAT4")

# materials
materials = [{"pbrMetallicRoughness": {"baseColorFactor":[1.0,1.0,1.0,1.0],
            "metallicFactor":0.05, "roughnessFactor":0.55}, "doubleSided": False}]

# nodes: joints + mesh node
nodes = []
# joint nodes first
joint_node_indices = []
for i,(name,parent,trans,scale) in enumerate(JOINTS):
    node = {"name": name, "translation": list(trans), "scale": list(scale)}
    if parent >= 0:
        node["children"] = []  # filled later
    nodes.append(node)
    joint_node_indices.append(len(nodes)-1)

# fix children lists
for i,(name,parent,trans,scale) in enumerate(JOINTS):
    if parent >= 0:
        nodes[joint_node_indices[parent]].setdefault("children", []).append(joint_node_indices[i])

# mesh node
mesh_node_index = len(nodes)
nodes.append({"name":"koki_mesh", "mesh":0, "skin":0})

# scene root = root joint
scene_root = joint_node_indices[0]
# attach mesh node under root
nodes[scene_root].setdefault("children", []).append(mesh_node_index)

# skin
skins = [{"inverseBindMatrices": ibm_acc, "skeleton": scene_root,
          "joints": joint_node_indices}]

# mesh
meshes = [{"primitives":[{"attributes":{"POSITION":pos_acc,"NORMAL":nor_acc,
            "COLOR_0":col_acc,"JOINTS_0":jnt_acc,"WEIGHTS_0":wgt_acc},
            "indices":idx_acc, "material":0}]}]

# animations
animations = []
for clip_name,(dur,fps,pose_fn) in CLIPS.items():
    times, data = sample(clip_name, dur, fps, pose_fn)
    # time accessor
    time_bytes = struct.pack("<%df" % len(times), *times)
    time_bv = add_bufferview(time_bytes)
    time_acc = add_accessor(time_bv, 5126, len(times), "SCALAR", [times[0]], [times[-1]])
    channels = []
    samplers = []
    for j in range(len(JOINTS)):
        # translation
        t_flat = []
        for frame in data[j]['t']:
            t_flat += list(frame)
        t_bytes = struct.pack("<%df" % (len(times)*3), *t_flat)
        t_bv = add_bufferview(t_bytes)
        t_acc = add_accessor(t_bv, 5126, len(times), "VEC3")
        samplers.append({"input":time_acc, "output":t_acc, "interpolation":"LINEAR"})
        si = len(samplers)-1
        channels.append({"sampler":si, "target":{"node":joint_node_indices[j], "path":"translation"}})
        # rotation
        r_flat = []
        for frame in data[j]['r']:
            r_flat += list(frame)
        r_bytes = struct.pack("<%df" % (len(times)*4), *r_flat)
        r_bv = add_bufferview(r_bytes)
        r_acc = add_accessor(r_bv, 5126, len(times), "VEC4")
        samplers.append({"input":time_acc, "output":r_acc, "interpolation":"LINEAR"})
        si = len(samplers)-1
        channels.append({"sampler":si, "target":{"node":joint_node_indices[j], "path":"rotation"}})
        # scale
        s_flat = []
        for frame in data[j]['s']:
            s_flat += list(frame)
        s_bytes = struct.pack("<%df" % (len(times)*3), *s_flat)
        s_bv = add_bufferview(s_bytes)
        s_acc = add_accessor(s_bv, 5126, len(times), "VEC3")
        samplers.append({"input":time_acc, "output":s_acc, "interpolation":"LINEAR"})
        si = len(samplers)-1
        channels.append({"sampler":si, "target":{"node":joint_node_indices[j], "path":"scale"}})
    animations.append({"name":clip_name, "channels":channels, "samplers":samplers})

# gltf json
gltf = {
    "asset": {"version":"2.0", "generator":"Koki GLB generator"},
    "scene": 0,
    "scenes": [{"nodes":[scene_root]}],
    "nodes": nodes,
    "meshes": meshes,
    "materials": materials,
    "skins": skins,
    "animations": animations,
    "accessors": accessors,
    "bufferViews": buffer_views,
    "buffers": [{"byteLength": len(bin_chunks)}],
}

# write glb
json_str = json.dumps(gltf, separators=(",",":"))
json_bytes = json_str.encode("utf-8")
# pad json to 4
while len(json_bytes) % 4:
    json_bytes += b" "
# header
header = struct.pack("<III", 0x46546C67, 2, 12 + 8 + len(json_bytes) + 8 + len(bin_chunks))
json_chunk_header = struct.pack("<II", len(json_bytes), 0x4E4F534A)
bin_chunk_header = struct.pack("<II", len(bin_chunks), 0x004E4942)
with open(OUT, "wb") as f:
    f.write(header)
    f.write(json_chunk_header)
    f.write(json_bytes)
    f.write(bin_chunk_header)
    f.write(bin_chunks)
print("wrote", OUT, "verts", len(verts), "indices", len(indices), "anims", len(animations))
