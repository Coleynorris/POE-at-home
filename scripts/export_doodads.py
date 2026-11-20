"""Export static decoration objects ("doodads") from the game files to .obj models.

Usage:
    python export_doodads.py <list.txt> <out_dir>

<list.txt> : one object file per line, e.g. Metadata/Terrain/Doodads/Beach/nest03.ao
<out_dir>  : gets one folder per object with <name>.obj, <name>.mtl and its textures

For each object: its .ao names a fixed mesh (.fmt); every part of the mesh names a
material (.mat), which names a colour texture (.dds). Objects without a fixed mesh
(effects, animated objects, invisible blockers) are skipped.

Everything is read from the local game install with poe_data_tools; the game must be closed.
"""
import json
import os
import re
import shutil
import struct
import subprocess
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
TOOL = os.path.join(ROOT, "tool", "poe_data_tools.exe")
GAME = r"C:\Program Files (x86)\Steam\steamapps\common\Path of Exile"
WORK = os.path.join(ROOT, "out", "doodads")
UV_OFFSET = 20


def tool(command, folder, paths):
    """Runs one poe_data_tools command on many files at once."""
    paths = sorted(set(paths))
    for start in range(0, len(paths), 150):
        subprocess.run([TOOL, "--patch", "1", "--steam", GAME, command, folder] + paths[start:start + 150],
                       capture_output=True, text=True)


def read_text(path):
    data = open(path, "rb").read()
    if data[:2] in (b"\xff\xfe", b"\xfe\xff") or b"\x00" in data[:64]:
        return data.decode("utf-16", errors="replace")
    return data.decode("utf-8", errors="replace")


def colour_texture(material_path):
    """The colour texture of a material, and whether its alpha channel is transparency."""
    try:
        text = read_text(material_path)
    except OSError:
        return None, False
    textures = [t.lower() for t in re.findall(r'"path"\s*:\s*"([^"]+\.dds)"', text)]
    textures += [t.lower() for t in re.findall(r'"filename"\s*:\s*"([^"]+\.dds)"', text)]
    colours = [t for t in textures if "colour" in t or "color" in t]
    transparent = bool(re.search(r"AlbedoTransparency|AlphaTest|alpha_test|Transparen", text))
    return (colours[0] if colours else None), transparent


def write_obj(mesh, raw, folder, name, materials):
    section = next(iter(mesh["section"].values()))
    vertices = section["vertex_buffer"]
    indices = next(iter(section["index_buffer"].values()))
    shapes = mesh["shapes"]
    count = len(vertices)
    start = raw.find(struct.pack("<3f", *vertices[0]["pos"]))
    second = raw.find(struct.pack("<3f", *vertices[1]["pos"]), start + 12)
    stride = second - start
    if start < 0 or second < 0 or stride < 24 or start + count * stride > len(raw):
        return False
    triangles = [indices[i:i + 3] for i in range(0, len(indices), 3)]
    with open(os.path.join(folder, name + ".obj"), "w") as f:
        f.write(f"mtllib {name}.mtl\n")
        for i in range(count):
            x, y, z = struct.unpack_from("<3f", raw, start + i * stride)
            f.write(f"v {x:.5f} {-z:.5f} {y:.5f}\n")
        for i in range(count):
            u, v = np.frombuffer(raw, dtype="<f2", count=2, offset=start + i * stride + UV_OFFSET)
            f.write(f"vt {float(u):.6f} {1 - float(v):.6f}\n")
        for n, shape in enumerate(shapes):
            begin = shape["triangle_start"]
            end = shapes[n + 1]["triangle_start"] if n + 1 < len(shapes) else len(triangles)
            f.write(f"o part{n}\nusemtl {materials[shape['material'].lower()][0]}\ns 1\n")
            for a, b, c in triangles[begin:end]:
                f.write(f"f {a + 1}/{a + 1} {b + 1}/{b + 1} {c + 1}/{c + 1}\n")
    with open(os.path.join(folder, name + ".mtl"), "w") as f:
        for material, texture, transparent in set(materials.values()):
            f.write(f"newmtl {material}\nKd 1 1 1\n")
            if texture:
                f.write(f"map_Kd {texture}\n")
                if transparent:
                    f.write(f"map_d {texture}\n")
    return True


def main():
    list_path, out_dir = sys.argv[1:3]
    objects = [line.strip().lower() for line in open(list_path) if line.strip() and not line.startswith("#")]
    raw_dir, json_dir, art_dir = (os.path.join(WORK, d) for d in ("raw", "json", "art"))

    tool("extract", raw_dir, objects)
    meshes = {}
    for ao in objects:
        path = os.path.join(raw_dir, ao)
        if not os.path.exists(path):
            continue
        found = re.search(r'fixed_mesh\s*=\s*"([^"]+\.fmt)"', read_text(path))
        if found:
            meshes[ao] = found.group(1).lower()
    tool("extract", raw_dir, meshes.values())
    tool("translate", json_dir, meshes.values())

    loaded, material_paths = {}, set()
    for ao, fmt in meshes.items():
        json_path = os.path.join(json_dir, fmt + ".json")
        if os.path.exists(json_path):
            loaded[ao] = json.load(open(json_path, encoding="utf-8"))
            material_paths.update(s["material"].lower() for s in loaded[ao]["shapes"])
    tool("extract", raw_dir, material_paths)
    textures = {m: colour_texture(os.path.join(raw_dir, m)) for m in material_paths}
    tool("dump-art", art_dir, [t for t, _ in textures.values() if t])

    done = 0
    for ao, mesh in loaded.items():
        name = os.path.basename(ao)[:-3]
        folder = os.path.join(out_dir, name)
        os.makedirs(folder, exist_ok=True)
        materials = {}
        for shape in mesh["shapes"]:
            material = shape["material"].lower()
            texture, transparent = textures[material]
            file_name = None
            if texture:
                png = os.path.join(art_dir, texture[:-4] + ".png")
                if os.path.exists(png):
                    file_name = os.path.basename(png)
                    target = os.path.join(folder, file_name)
                    if not os.path.exists(target):
                        image = Image.open(png)
                        # Textures without real transparency are saved opaque.
                        if not transparent:
                            image = image.convert("RGB")
                        image.save(target)
            label = re.sub(r"[^a-z0-9]+", "_", os.path.basename(material)[:-4])
            materials[material] = (label, file_name, transparent and file_name is not None)
        raw = open(os.path.join(raw_dir, meshes[ao]), "rb").read()
        if write_obj(mesh, raw, folder, name, materials):
            done += 1
        else:
            shutil.rmtree(folder, ignore_errors=True)
    skipped = [os.path.basename(o) for o in objects if o not in loaded]
    print(f"exported {done} of {len(objects)} objects to {out_dir}")
    if skipped:
        print("no fixed mesh:", ", ".join(skipped))


if __name__ == "__main__":
    main()
