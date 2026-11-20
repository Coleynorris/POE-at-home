"""Animation data of a PoE skeleton file (.ast): unpack it, and add it to a glTF export.

Unpack (needs the pyooz package in ../pylibs):
    python ast_tracks.py <rig.ast.json> <rig.ast> <tracks.bin>

<rig.ast.json> : `poe_data_tools translate` output for the .ast
<rig.ast>      : the raw .ast (`poe_data_tools cat`)
<tracks.bin>   : output, the decompressed keyframe data of every animation

The keyframes sit at the end of the .ast in an Oodle-compressed "bundle": a 60-byte head,
one uint32 size per block, then the blocks. Each animation is a byte range in the
unpacked data holding one track per bone:
    uint8 ?, uint32 bone, 6 x uint32 key counts,
    then the keys as float32: scale (frame, x, y, z), rotation (frame, x, y, z, w),
    position (frame, x, y, z), and three more sets that are empty in the files seen.
Positions and rotations are relative to the parent bone, like the bone transforms.
"""
import json
import os
import struct
import sys

import numpy as np

BUNDLE_HEAD = 60
# Track head size by skeleton file version: version 12 (player classes) has one more
# uint32 after the key counts (always seen as 0).
TRACK_HEADS = {8: 29, 12: 33}
FLOAT = 5126


def unpack(ast, raw):
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "pylibs"))
    import ooz

    head = ast["bundle"]["head"]
    count, payload = head["block_count"], head["total_payload_size"]
    size, granularity = head["uncompressed_size"], head["uncompressed_block_granularity"]
    start = len(raw) - payload - 4 * count - BUNDLE_HEAD
    sizes = struct.unpack_from(f"<{count}I", raw, start + BUNDLE_HEAD)
    offset = start + BUNDLE_HEAD + 4 * count
    out = bytearray()
    for block in sizes:
        out += ooz.decompress(raw[offset:offset + block], min(granularity, size - len(out)))
        offset += block
    if len(out) != size:
        raise SystemExit("unpacked size does not match the file's header")
    return bytes(out)


def read_animation(animation, tracks_data, version=8):
    """Returns {bone index: (scale keys, rotation keys, position keys)} as float arrays."""
    location = animation["data_location"]
    data = tracks_data[location["offset"]:location["offset"] + location["length"]]
    p, tracks = 0, {}
    for _ in range(animation["num_tracks"]):
        bone, *counts = struct.unpack_from("<7I", data, p + 1)
        p += TRACK_HEADS.get(version, 29)
        sets = []
        for n, width in zip(counts, (4, 5, 4, 4, 5, 4)):
            sets.append(np.frombuffer(data, dtype="<f4", count=n * width, offset=p).reshape(n, width))
            p += 4 * n * width
        tracks[bone] = sets[:3]
    if p != len(data):
        raise SystemExit(f"animation {animation['name']}: track data not fully read")
    return tracks


def add_animations(gltf, buf, ast, tracks_data, first_bone):
    """Adds every animation of the .ast to the glTF as rotation/translation/scale channels."""
    gltf["animations"] = []
    for animation in ast["animations"]:
        rate = animation["framerate"] or 30
        samplers, channels = [], []

        def channel(node, path, keys):
            if len(keys) == 0:
                return
            times = (keys[:, 0] / rate).astype(np.float32)
            values = keys[:, 1:].astype(np.float32)
            if path == "rotation":
                values = values / np.linalg.norm(values, axis=1, keepdims=True)
            samplers.append({
                "input": buf.add(times, FLOAT, "SCALAR", minmax=True),
                "output": buf.add(values, FLOAT, "VEC4" if path == "rotation" else "VEC3"),
                "interpolation": "LINEAR",
            })
            channels.append({"sampler": len(samplers) - 1, "target": {"node": node, "path": path}})

        for bone, (scale, rotation, position) in read_animation(animation, tracks_data, ast["header"]["version"]).items():
            node = first_bone + bone
            channel(node, "translation", position)
            channel(node, "rotation", rotation)
            if len(scale) and not np.allclose(scale[:, 1:], 1, atol=1e-4):
                channel(node, "scale", scale)
        gltf["animations"].append({"name": animation["name"], "samplers": samplers, "channels": channels})
    return len(gltf["animations"])


if __name__ == "__main__":
    ast_json, ast_raw, out_path = sys.argv[1:4]
    data = unpack(json.load(open(ast_json, encoding="utf-8")), open(ast_raw, "rb").read())
    with open(out_path, "wb") as f:
        f.write(data)
    print(f"wrote {out_path}: {len(data)} bytes")
