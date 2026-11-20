"""Convert a PoE mesh to Wavefront .obj + .mtl.

Handles fixed meshes (.fmt, static decorations) and skinned meshes (.smd, chests and
other animated objects, exported in their rest pose without the skeleton).

Usage:
    python fmt_to_obj.py <mesh.json> <mesh.raw> <out_dir> [texture.png]

<mesh.json>   : output of `poe_data_tools translate` (positions, indices, parts)
<mesh.raw>    : the same file from `poe_data_tools cat/extract` (used for texture
                coordinates, which the JSON does not decode correctly)
[texture.png] : colour texture from `poe_data_tools dump-art`, copied next to the .obj

Vertex record in the raw file: 3 x float32 position, 8 bytes normal/tangent (not
decoded; Blender recomputes normals), 2 x float16 texture coordinate at byte 20, then
bone data for skinned meshes. Record size is 24 bytes (.fmt) or 32 bytes (.smd) and is
measured from the file.
PoE has Z pointing down; the .obj is written Y-up, which Blender's importer expects.
"""
import json
import os
import shutil
import struct
import sys

import numpy as np

UV_OFFSET = 20


def main():
    json_path, raw_path, out_dir = sys.argv[1:4]
    texture = sys.argv[4] if len(sys.argv) > 4 else None

    mesh = json.load(open(json_path, encoding="utf-8"))
    section = next(iter(mesh["section"].values()))
    vertices = section["vertex_buffer"]
    indices = next(iter(section["index_buffer"].values()))
    # Parts: .fmt has "shapes"/"triangle_start", .smd has "shape_extents"/"triangle_index".
    shapes = [
        {"name": s["name"], "triangle_start": s.get("triangle_start", s.get("triangle_index"))}
        for s in mesh.get("shapes") or section.get("shape_extents")
    ]
    count = len(vertices)

    # Find the vertex buffer in the raw file from the first vertex's position bytes.
    raw = open(raw_path, "rb").read()
    start = raw.find(struct.pack("<3f", *vertices[0]["pos"]))
    second = raw.find(struct.pack("<3f", *vertices[1]["pos"]), start + 12)
    stride = second - start
    if start < 0 or second < 0 or stride < 24 or start + count * stride > len(raw):
        sys.exit("vertex buffer not found in raw file")

    positions, uvs = [], []
    for i in range(count):
        o = start + i * stride
        x, y, z = struct.unpack_from("<3f", raw, o)
        u, v = np.frombuffer(raw, dtype="<f2", count=2, offset=o + UV_OFFSET)
        positions.append((x, y, z))
        uvs.append((float(u), float(v)))

    # Check the raw positions against the JSON ones.
    worst = max(abs(a - b) for p, q in zip(positions, vertices) for a, b in zip(p, q["pos"]))
    if worst > 1e-3:
        sys.exit(f"raw positions do not match JSON (max diff {worst})")

    name = os.path.basename(raw_path).rsplit(".", 1)[0]
    os.makedirs(out_dir, exist_ok=True)
    tex_name = None
    if texture:
        tex_name = os.path.basename(texture)
        shutil.copyfile(texture, os.path.join(out_dir, tex_name))

    triangles = [indices[i:i + 3] for i in range(0, len(indices), 3)]
    with open(os.path.join(out_dir, name + ".obj"), "w") as f:
        f.write(f"# converted from {name}.fmt\nmtllib {name}.mtl\n")
        for x, y, z in positions:
            f.write(f"v {x:.5f} {-z:.5f} {y:.5f}\n")
        for u, v in uvs:
            f.write(f"vt {u:.6f} {1 - v:.6f}\n")
        for n, shape in enumerate(shapes):
            begin = shape["triangle_start"]
            end = shapes[n + 1]["triangle_start"] if n + 1 < len(shapes) else len(triangles)
            f.write(f"o {shape['name'].split('|')[-1]}\nusemtl mat0\ns 1\n")
            for a, b, c in triangles[begin:end]:
                f.write(f"f {a + 1}/{a + 1} {b + 1}/{b + 1} {c + 1}/{c + 1}\n")

    with open(os.path.join(out_dir, name + ".mtl"), "w") as f:
        f.write("newmtl mat0\nKd 1 1 1\n")
        if tex_name:
            f.write(f"map_Kd {tex_name}\n")

    print(f"{name}: {count} vertices ({stride} bytes each), {len(triangles)} triangles, {len(shapes)} parts")
    us, vs = zip(*uvs)
    print(f"uv range: u {min(us):.3f}..{max(us):.3f}  v {min(vs):.3f}..{max(vs):.3f}")


if __name__ == "__main__":
    main()
