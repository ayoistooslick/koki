#!/usr/bin/env python3
"""Validate the generated Koki GLB and its comic-outline material."""
import json
import struct
import sys
from pathlib import Path

model = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(
    "core/character/src/main/assets/models/koki.glb"
)
data = model.read_bytes()
if len(data) < 20:
    raise SystemExit("Koki GLB is truncated")
magic, version, total_length = struct.unpack("<III", data[:12])
if magic != 0x46546C67 or version != 2 or total_length != len(data):
    raise SystemExit("Koki GLB header is invalid")

json_length, json_type = struct.unpack("<II", data[12:20])
if json_type != 0x4E4F534A:
    raise SystemExit("Koki GLB JSON chunk is missing")
gltf = json.loads(data[20:20 + json_length].decode("utf-8").rstrip(" \t\r\n\0"))

materials = gltf.get("materials", [])
names = {material.get("name"): index for index, material in enumerate(materials)}
if "ink" not in names:
    raise SystemExit("Comic ink material is missing")
primitives = gltf.get("meshes", [{}])[0].get("primitives", [])
if not any(primitive.get("material") == names["ink"] for primitive in primitives):
    raise SystemExit("No skinned outline primitive uses the ink material")

animation_names = {animation.get("name") for animation in gltf.get("animations", [])}
required = {"idle", "alert", "urgent", "happy", "sleep", "completed"}
if not required.issubset(animation_names):
    raise SystemExit("Required Koki animation clips are missing: " + ", ".join(sorted(required - animation_names)))

print(
    "Koki GLB valid:",
    len(primitives), "material primitives;",
    len(gltf.get("animations", [])), "animation clips;",
    "comic ink shell present;",
    len(data), "bytes"
)
