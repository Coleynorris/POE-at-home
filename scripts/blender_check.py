"""Import a .gltf in Blender without opening its window, report what arrived, render PNGs.

Usage:
    blender.exe -b --factory-startup --python blender_check.py -- <model.gltf> <out.png>
                [action_name frame frame ...]

With an action name and frames, renders one PNG per frame (out_<frame>.png) of that
animation; otherwise renders the rest pose. Used to check exported models; does not
touch any open Blender session or saved file.
"""
import math
import sys

import bpy
from mathutils import Vector

args = sys.argv[sys.argv.index("--") + 1:]
model, out = args[:2]
action_name = args[2] if len(args) > 2 else None
frames = [int(f) for f in args[3:]]

bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.import_scene.gltf(filepath=model)

meshes = [o for o in bpy.data.objects if o.type == "MESH" and o.find_armature()]
armatures = [o for o in bpy.data.objects if o.type == "ARMATURE"]
print("CHECK meshes:", len(meshes), "armatures:", len(armatures),
      "bones:", sum(len(a.data.bones) for a in armatures),
      "actions:", len(bpy.data.actions))

scene = bpy.context.scene
if action_name:
    action = bpy.data.actions.get(action_name) or next(
        a for a in bpy.data.actions if a.name.startswith(action_name))
    for armature in armatures:
        if armature.animation_data is None:
            armature.animation_data_create()
        armature.animation_data.action = action
        slots = getattr(action, "slots", None)
        if slots:
            armature.animation_data.action_slot = slots[0]
    print("CHECK action:", action.name, tuple(round(v) for v in action.frame_range))


def bounds():
    depsgraph = bpy.context.evaluated_depsgraph_get()
    low, high = Vector((1e9,) * 3), Vector((-1e9,) * 3)
    for obj in meshes:
        evaluated = obj.evaluated_get(depsgraph)
        mesh = evaluated.to_mesh()
        for vertex in mesh.vertices:
            p = evaluated.matrix_world @ vertex.co
            low = Vector(map(min, low, p))
            high = Vector(map(max, high, p))
        evaluated.to_mesh_clear()
    return low, high


# Frame the camera on the union of all requested frames so the pictures line up.
low, high = Vector((1e9,) * 3), Vector((-1e9,) * 3)
for frame in frames or [scene.frame_current]:
    scene.frame_set(frame)
    a, b = bounds()
    print("CHECK frame", frame, "bounds:", [round(v, 1) for v in a], [round(v, 1) for v in b])
    low, high = Vector(map(min, low, a)), Vector(map(max, high, b))

centre, size = (low + high) / 2, max(high - low)
camera = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
scene.collection.objects.link(camera)
camera.data.type = "ORTHO"
camera.data.ortho_scale = size * 1.25
camera.data.clip_end = size * 20
direction = Vector((math.sin(math.radians(35)), -math.cos(math.radians(35)), 0.75)).normalized()
camera.location = centre + direction * size * 5
camera.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
scene.camera = camera

scene.render.engine = "BLENDER_WORKBENCH"
scene.display.shading.light = "FLAT"
scene.display.shading.color_type = "TEXTURE"
scene.render.resolution_x = scene.render.resolution_y = 600
scene.render.filepath = out

if frames:
    for frame in frames:
        scene.frame_set(frame)
        scene.render.filepath = out.replace(".png", f"_{frame:03d}.png")
        bpy.ops.render.render(write_still=True)
        print("CHECK wrote", scene.render.filepath)
else:
    bpy.ops.render.render(write_still=True)
    print("CHECK wrote", out)
