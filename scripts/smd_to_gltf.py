"""Convert a PoE skinned mesh (.smd) + skeleton (.ast) to glTF (rigged, Blender-ready).

Usage:
    python smd_to_gltf.py <mesh.smd.json> <mesh.smd> <rig.ast.json> <out_dir> <name>
                          [--texture colour.png] [--tracks tracks.bin] [--parts REGEX]
                          [--part-texture REGEX=colour.png ...]
                          [--attach item.smd.json item.smd BONE NAME]

<mesh.smd.json> : `poe_data_tools translate` output for the .smd
<mesh.smd>      : the raw .smd (`poe_data_tools cat`), used for texture coordinates
<rig.ast.json>  : `poe_data_tools translate` output for the .ast (bones + animation list)
--tracks        : the decompressed animation data of the .ast (see ast_tracks.py);
                  without it the model is exported rigged but with no animations
--part-texture  : parts whose name matches REGEX use this texture instead (a mesh with
                  several materials, e.g. Hillock's sword)
--attach        : adds a held item (its own .smd, e.g. a weapon) as one more part, fixed to
                  BONE (its rest pose placed at the bone's rest pose), named NAME
--parts         : only export body parts whose name matches this regular expression
                  (monster meshes hold several variants of each part on top of each other)

Output: <name>.gltf + <name>.bin (+ the texture), one object per body part, all bound
to one armature. PoE has Z pointing down; a root node turns the model Y-up for glTF.

File formats follow the diagrams in ../docs (from the poe_data_tools project).
"""
import argparse
import json
import os
import re
import shutil
import struct

import numpy as np

UV_OFFSET, BONES_OFFSET, WEIGHTS_OFFSET, NORMAL_OFFSET = 20, 24, 28, 12
FLOAT, USHORT, UBYTE = 5126, 5123, 5121
ARRAY_BUFFER, ELEMENT_ARRAY_BUFFER = 34962, 34963


class Buffer:
    """Collects binary data and the glTF bufferViews/accessors describing it."""

    def __init__(self):
        self.data = bytearray()
        self.views = []
        self.accessors = []

    def add(self, array, component, kind, target=None, minmax=False):
        array = np.ascontiguousarray(array)
        while len(self.data) % 4:
            self.data.append(0)
        view = {"buffer": 0, "byteOffset": len(self.data), "byteLength": array.nbytes}
        if target:
            view["target"] = target
        self.data += array.tobytes()
        self.views.append(view)
        accessor = {
            "bufferView": len(self.views) - 1,
            "componentType": component,
            "count": len(array),
            "type": kind,
        }
        if minmax:
            flat = array.reshape(len(array), -1)
            accessor["min"] = flat.min(0).tolist()
            accessor["max"] = flat.max(0).tolist()
        self.accessors.append(accessor)
        return len(self.accessors) - 1


def quat_from_matrix(m):
    """Rotation matrix (column-vector convention) to quaternion (x, y, z, w)."""
    t = m[0, 0] + m[1, 1] + m[2, 2]
    if t > 0:
        s = np.sqrt(t + 1) * 2
        q = [(m[2, 1] - m[1, 2]) / s, (m[0, 2] - m[2, 0]) / s, (m[1, 0] - m[0, 1]) / s, s / 4]
    elif m[0, 0] > m[1, 1] and m[0, 0] > m[2, 2]:
        s = np.sqrt(1 + m[0, 0] - m[1, 1] - m[2, 2]) * 2
        q = [s / 4, (m[0, 1] + m[1, 0]) / s, (m[0, 2] + m[2, 0]) / s, (m[2, 1] - m[1, 2]) / s]
    elif m[1, 1] > m[2, 2]:
        s = np.sqrt(1 + m[1, 1] - m[0, 0] - m[2, 2]) * 2
        q = [(m[0, 1] + m[1, 0]) / s, s / 4, (m[1, 2] + m[2, 1]) / s, (m[0, 2] - m[2, 0]) / s]
    else:
        s = np.sqrt(1 + m[2, 2] - m[0, 0] - m[1, 1]) * 2
        q = [(m[0, 2] + m[2, 0]) / s, (m[1, 2] + m[2, 1]) / s, s / 4, (m[1, 0] - m[0, 1]) / s]
    q = np.array(q)
    return q / np.linalg.norm(q)


def read_skeleton(ast):
    """Returns bone names, parent indices, local and world matrices (PoE row-vector form)."""
    bones = ast["bones"]
    parent = [-1] * len(bones)
    for i, bone in enumerate(bones):
        child = bone["child"]
        while child is not None and child != 255:
            parent[child] = i
            child = bones[child]["sibling"]
    local = [np.array(b["transform"], dtype=np.float64) for b in bones]
    world = [None] * len(bones)

    def resolve(i):
        if world[i] is None:
            world[i] = local[i] if parent[i] < 0 else local[i] @ resolve(parent[i])
        return world[i]

    for i in range(len(bones)):
        resolve(i)
    names = [b["name"].split("|")[-1] for b in bones]
    return names, parent, local, world


def read_vertices_v3(smd, raw):
    """Newer meshes ("V3"/DOLm): the translated JSON has no vertex list, so read the raw file.
    Seen layout (weapons): the uint16 index buffer, then the vertices, 36 bytes each with the
    same first 32 bytes as the older format (position, normal, tangent, uv, bones, weights)."""
    section = smd["section"]["V3"]
    lod = section["dolm"]["lods"][0]
    indices = np.array(lod["indices"]["U16"], dtype=np.uint32)
    count = section["dolm"]["lod_extents"][0][1]  # [triangles, vertices]
    start = raw.find(struct.pack(f"<{min(6, len(indices))}H", *indices[:6])) + 2 * len(indices)
    stride = 36
    table = np.frombuffer(raw, dtype=np.uint8, count=count * stride, offset=start).reshape(count, stride)
    pos = table[:, 0:12].copy().view("<f4")
    uv = table[:, UV_OFFSET:UV_OFFSET + 4].copy().view("<f2").astype(np.float32)
    joints = table[:, BONES_OFFSET:BONES_OFFSET + 4].copy()
    weights = table[:, WEIGHTS_OFFSET:WEIGHTS_OFFSET + 4].astype(np.float32)
    weights = (weights / np.maximum(weights.sum(1, keepdims=True), 1)).astype(np.float32)
    normal = np.zeros((count, 3), dtype=np.float32)
    shapes = [(name, e["start_index"] // 3) for name, e in zip(section["shape_names"], lod["shape_extents"])]
    return pos, normal, uv, joints, weights, indices.reshape(-1, 3), shapes


def read_vertices(smd, raw):
    if "V3" in smd["section"]:
        return read_vertices_v3(smd, raw)
    section = next(iter(smd["section"].values()))
    listed = section["vertex_buffer"]
    count = len(listed)
    start = raw.find(struct.pack("<3f", *listed[0]["pos"]))
    second = raw.find(struct.pack("<3f", *listed[1]["pos"]), start + 12)
    stride = second - start
    if start < 0 or second < 0 or stride < 32 or start + count * stride > len(raw):
        raise SystemExit("vertex buffer not found in raw file")
    table = np.frombuffer(raw, dtype=np.uint8, count=count * stride, offset=start).reshape(count, stride)
    pos = table[:, 0:12].copy().view("<f4")
    normal = table[:, NORMAL_OFFSET:NORMAL_OFFSET + 3].copy().view(np.int8).astype(np.float32)
    length = np.linalg.norm(normal, axis=1, keepdims=True)
    normal = np.where(length > 0, normal / np.maximum(length, 1e-9), [0, 0, -1]).astype(np.float32)
    uv = table[:, UV_OFFSET:UV_OFFSET + 4].copy().view("<f2").astype(np.float32)
    joints = table[:, BONES_OFFSET:BONES_OFFSET + 4].copy()
    weights = table[:, WEIGHTS_OFFSET:WEIGHTS_OFFSET + 4].astype(np.float32)
    joints[weights == 0] = 0
    total = weights.sum(1, keepdims=True)
    weights = np.where(total > 0, weights / np.maximum(total, 1), [1, 0, 0, 0]).astype(np.float32)
    indices = np.array(next(iter(section["index_buffer"].values())), dtype=np.uint32).reshape(-1, 3)
    shapes = [(s["name"], s["triangle_index"]) for s in section["shape_extents"]]
    return pos, normal, uv, joints, weights, indices, shapes


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("smd_json")
    parser.add_argument("smd_raw")
    parser.add_argument("ast_json")
    parser.add_argument("out_dir")
    parser.add_argument("name")
    parser.add_argument("--texture")
    parser.add_argument("--tracks")
    parser.add_argument("--parts")
    parser.add_argument("--part-texture", nargs="*", default=[])
    parser.add_argument("--attach", nargs=4)
    args = parser.parse_args()

    smd = json.load(open(args.smd_json, encoding="utf-8"))
    ast = json.load(open(args.ast_json, encoding="utf-8"))
    raw = open(args.smd_raw, "rb").read()
    names, parent, local, world = read_skeleton(ast)
    pos, normal, uv, joints, weights, triangles, shapes = read_vertices(smd, raw)
    if joints.max() >= len(names):
        raise SystemExit("mesh uses a bone index the skeleton does not have")

    buf = Buffer()
    # Node 0 turns PoE space (Z down) into glTF space (Y up); bones follow from node 1.
    nodes = [{"name": args.name, "rotation": [0.70710678, 0, 0, 0.70710678], "children": []}]
    first_bone = 1
    for i, bone_name in enumerate(names):
        m = local[i]
        node = {
            "name": bone_name,
            "translation": m[3, :3].tolist(),
            "rotation": quat_from_matrix(m[:3, :3].T).tolist(),
        }
        kids = [first_bone + c for c in range(len(names)) if parent[c] == i]
        if kids:
            node["children"] = kids
        nodes.append(node)
    nodes[0]["children"] = [first_bone + i for i in range(len(names)) if parent[i] < 0]

    inverse_bind = np.array([np.linalg.inv(w) for w in world], dtype=np.float32)
    skin = {
        "joints": [first_bone + i for i in range(len(names))],
        "inverseBindMatrices": buf.add(inverse_bind.reshape(-1, 16), FLOAT, "MAT4"),
        "skeleton": first_bone,
    }

    gltf = {
        "asset": {"version": "2.0", "generator": "poe-extract smd_to_gltf.py"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": nodes,
        "skins": [skin],
        "meshes": [],
        "materials": [{"name": "colour", "pbrMetallicRoughness": {"metallicFactor": 0, "roughnessFactor": 0.9}}],
    }
    if args.texture:
        os.makedirs(args.out_dir, exist_ok=True)
        tex_name = os.path.basename(args.texture)
        shutil.copyfile(args.texture, os.path.join(args.out_dir, tex_name))
        gltf["images"] = [{"uri": tex_name}]
        gltf["samplers"] = [{"wrapS": 10497, "wrapT": 10497}]
        gltf["textures"] = [{"source": 0, "sampler": 0}]
        gltf["materials"][0]["pbrMetallicRoughness"]["baseColorTexture"] = {"index": 0}
    # Extra materials for parts with their own texture: (regex, material index).
    part_materials = []
    for rule in args.part_texture:
        regex, path = rule.split("=", 1)
        os.makedirs(args.out_dir, exist_ok=True)
        tex_name = os.path.basename(path)
        shutil.copyfile(path, os.path.join(args.out_dir, tex_name))
        gltf.setdefault("images", []).append({"uri": tex_name})
        gltf.setdefault("samplers", [{"wrapS": 10497, "wrapT": 10497}])
        gltf.setdefault("textures", []).append({"source": len(gltf["images"]) - 1, "sampler": 0})
        gltf["materials"].append({"name": tex_name, "pbrMetallicRoughness": {
            "metallicFactor": 0, "roughnessFactor": 0.9,
            "baseColorTexture": {"index": len(gltf["textures"]) - 1}}})
        part_materials.append((regex, len(gltf["materials"]) - 1))

    # One mesh object per body part, each with only the vertices it uses.
    exported = 0
    for n, (shape_name, begin) in enumerate(shapes):
        end = shapes[n + 1][1] if n + 1 < len(shapes) else len(triangles)
        tris = triangles[begin:end]
        if args.parts and not re.search(args.parts, shape_name):
            continue
        used, remapped = np.unique(tris, return_inverse=True)
        attributes = {
            "POSITION": buf.add(pos[used], FLOAT, "VEC3", ARRAY_BUFFER, minmax=True),
            # No NORMAL: the packed normals in the file decode badly; Blender computes its own.
            "TEXCOORD_0": buf.add(uv[used], FLOAT, "VEC2", ARRAY_BUFFER),
            "JOINTS_0": buf.add(joints[used], UBYTE, "VEC4", ARRAY_BUFFER),
            "WEIGHTS_0": buf.add(weights[used], FLOAT, "VEC4", ARRAY_BUFFER),
        }
        index_accessor = buf.add(remapped.astype(np.uint16).reshape(-1), USHORT, "SCALAR", ELEMENT_ARRAY_BUFFER)
        gltf["meshes"].append({
            "name": shape_name,
            "primitives": [{"attributes": attributes, "indices": index_accessor,
                            "material": next((m for r, m in part_materials if re.search(r, shape_name)), 0)}],
        })
        nodes.append({"name": shape_name, "mesh": len(gltf["meshes"]) - 1, "skin": 0})
        gltf["scenes"][0]["nodes"].append(len(nodes) - 1)
        exported += 1

    if args.attach:
        item_json, item_raw, bone_name, part_name = args.attach
        item = json.load(open(item_json, encoding="utf-8"))
        ipos, _, iuv, _, _, itris, _ = read_vertices(item, open(item_raw, "rb").read())
        bone = names.index(bone_name)
        # Bone matrices are row-vector style (translation in the last row): v' = v @ M.
        placed = (np.hstack([ipos, np.ones((len(ipos), 1))]) @ world[bone])[:, :3].astype(np.float32)
        used, remapped = np.unique(itris, return_inverse=True)
        ijoints = np.zeros((len(used), 4), dtype=np.uint8)
        ijoints[:, 0] = bone
        iweights = np.zeros((len(used), 4), dtype=np.float32)
        iweights[:, 0] = 1
        attributes = {
            "POSITION": buf.add(placed[used], FLOAT, "VEC3", ARRAY_BUFFER, minmax=True),
            "TEXCOORD_0": buf.add(iuv[used], FLOAT, "VEC2", ARRAY_BUFFER),
            "JOINTS_0": buf.add(ijoints, UBYTE, "VEC4", ARRAY_BUFFER),
            "WEIGHTS_0": buf.add(iweights, FLOAT, "VEC4", ARRAY_BUFFER),
        }
        index_accessor = buf.add(remapped.astype(np.uint16).reshape(-1), USHORT, "SCALAR", ELEMENT_ARRAY_BUFFER)
        gltf["meshes"].append({"name": part_name, "primitives": [{
            "attributes": attributes, "indices": index_accessor,
            "material": next((m for r, m in part_materials if re.search(r, part_name)), 0)}]})
        nodes.append({"name": part_name, "mesh": len(gltf["meshes"]) - 1, "skin": 0})
        gltf["scenes"][0]["nodes"].append(len(nodes) - 1)
        exported += 1

    animation_count = 0
    if args.tracks:
        from ast_tracks import add_animations
        animation_count = add_animations(gltf, buf, ast, open(args.tracks, "rb").read(), first_bone)

    os.makedirs(args.out_dir, exist_ok=True)
    gltf["buffers"] = [{"uri": args.name + ".bin", "byteLength": len(buf.data)}]
    gltf["bufferViews"] = buf.views
    gltf["accessors"] = buf.accessors
    with open(os.path.join(args.out_dir, args.name + ".bin"), "wb") as f:
        f.write(buf.data)
    with open(os.path.join(args.out_dir, args.name + ".gltf"), "w") as f:
        json.dump(gltf, f)
    print(f"{args.name}: {len(pos)} vertices, {len(triangles)} triangles, {exported} of {len(shapes)} parts, "
          f"{len(names)} bones, {animation_count} animations")


if __name__ == "__main__":
    main()
