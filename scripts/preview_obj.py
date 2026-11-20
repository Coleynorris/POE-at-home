"""Render a quick textured preview of an .obj (written by fmt_to_obj.py) to a PNG.

Usage:
    python preview_obj.py <model.obj> <out.png> [yaw_degrees] [pitch_degrees]

Small software renderer (z-buffer, texture lookup, simple lighting). Only meant to
check that the mesh and texture coordinates came out right, without needing Blender.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

SIZE = 900


def load_obj(path):
    verts, uvs, faces, tex = [], [], [], None
    folder = os.path.dirname(path)
    for line in open(path):
        p = line.split()
        if not p:
            continue
        if p[0] == "v":
            verts.append([float(a) for a in p[1:4]])
        elif p[0] == "vt":
            uvs.append([float(a) for a in p[1:3]])
        elif p[0] == "f":
            faces.append([[int(i) - 1 for i in c.split("/")[:2]] for c in p[1:4]])
        elif p[0] == "mtllib":
            for m in open(os.path.join(folder, p[1])):
                if m.startswith("map_Kd"):
                    tex = os.path.join(folder, m.split(None, 1)[1].strip())
    return np.array(verts), np.array(uvs), np.array(faces), tex


def main():
    obj_path, out_path = sys.argv[1:3]
    yaw = math.radians(float(sys.argv[3]) if len(sys.argv) > 3 else 35)
    pitch = math.radians(float(sys.argv[4]) if len(sys.argv) > 4 else 50)

    verts, uvs, faces, tex_path = load_obj(obj_path)
    tex = np.asarray(Image.open(tex_path).convert("RGB"), dtype=np.float32) if tex_path else None

    # Rotate around the up axis (Y), then tilt the camera down by `pitch`.
    cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
    rot_y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rot_x = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    cam = (verts - verts.mean(0)) @ rot_y.T @ rot_x.T

    scale = SIZE * 0.45 / np.abs(cam[:, :2]).max()
    sx = cam[:, 0] * scale + SIZE / 2
    sy_ = -cam[:, 1] * scale + SIZE / 2
    depth = cam[:, 2]

    image = np.full((SIZE, SIZE, 3), 40, dtype=np.float32)
    zbuf = np.full((SIZE, SIZE), -np.inf)
    light = np.array([0.3, 0.8, 0.5])
    light /= np.linalg.norm(light)

    for face in faces:
        vi, ti = face[:, 0], face[:, 1]
        px, py, pz = sx[vi], sy_[vi], depth[vi]
        normal = np.cross(cam[vi[1]] - cam[vi[0]], cam[vi[2]] - cam[vi[0]])
        length = np.linalg.norm(normal)
        if length == 0:
            continue
        shade = 0.35 + 0.65 * abs(float(normal @ light) / length)

        x0, x1 = max(int(px.min()), 0), min(int(px.max()) + 1, SIZE - 1)
        y0, y1 = max(int(py.min()), 0), min(int(py.max()) + 1, SIZE - 1)
        if x0 > x1 or y0 > y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        area = (px[1] - px[0]) * (py[2] - py[0]) - (px[2] - px[0]) * (py[1] - py[0])
        if area == 0:
            continue
        w0 = ((px[1] - gx) * (py[2] - gy) - (px[2] - gx) * (py[1] - gy)) / area
        w1 = ((px[2] - gx) * (py[0] - gy) - (px[0] - gx) * (py[2] - gy)) / area
        w2 = 1 - w0 - w1
        inside = (w0 >= 0) & (w1 >= 0) & (w2 >= 0)
        z = w0 * pz[0] + w1 * pz[1] + w2 * pz[2]
        view = zbuf[y0:y1 + 1, x0:x1 + 1]
        visible = inside & (z > view)
        if not visible.any():
            continue
        if tex is not None:
            u = w0 * uvs[ti[0], 0] + w1 * uvs[ti[1], 0] + w2 * uvs[ti[2], 0]
            v = w0 * uvs[ti[0], 1] + w1 * uvs[ti[1], 1] + w2 * uvs[ti[2], 1]
            tx = (np.mod(u, 1) * tex.shape[1]).astype(int) % tex.shape[1]
            ty = (np.mod(1 - v, 1) * tex.shape[0]).astype(int) % tex.shape[0]
            colour = tex[ty, tx] * shade
        else:
            colour = np.full(gx.shape + (3,), 200.0) * shade
        view[visible] = z[visible]
        image[y0:y1 + 1, x0:x1 + 1][visible] = colour[visible]

    Image.fromarray(image.clip(0, 255).astype(np.uint8)).save(out_path)
    print("wrote", out_path)


if __name__ == "__main__":
    main()
