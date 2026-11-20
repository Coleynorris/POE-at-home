"""Turn an exported .gltf into ready-to-open .blend files, one per animation.

Usage:
    blender.exe -b --factory-startup --python make_blend.py -- <model.gltf> <out_dir> <name>
                animation [animation ...]

Each file opens with the model at human size (PoE units are about centimetres), the
texture visible (Material Preview), the skeleton hidden and the animation ready to
loop: just press Space. The texture is packed inside the .blend.
"""
import os
import sys

import bpy

args = sys.argv[sys.argv.index("--") + 1:]
model, out_dir, name = args[:3]
animations = args[3:]

scene = bpy.context.scene
for obj in list(bpy.data.objects):
    if obj.type == "MESH":  # the default cube
        bpy.data.objects.remove(obj)

scene.render.fps = 30  # PoE animations are 30 frames per second
bpy.ops.import_scene.gltf(filepath=model)

armature = next(o for o in bpy.data.objects if o.type == "ARMATURE")
# The importer draws every bone as a small sphere mesh: drop those.
for bone in armature.pose.bones:
    bone.custom_shape = None
for obj in list(bpy.data.objects):
    if obj.type == "MESH" and obj.find_armature() is None:
        bpy.data.objects.remove(obj)
armature.scale = (0.01, 0.01, 0.01)
armature.hide_set(True)
armature.hide_render = True

for action in bpy.data.actions:
    action.use_fake_user = True  # keep every animation in the file

# Show textures in every 3D view of the saved layout.
for screen in bpy.data.screens:
    for area in screen.areas:
        for space in area.spaces:
            if space.type == "VIEW_3D":
                space.shading.type = "MATERIAL"

bpy.ops.file.pack_all()
os.makedirs(out_dir, exist_ok=True)

for animation in animations:
    action = bpy.data.actions[animation]
    armature.animation_data.action = action
    slots = getattr(action, "slots", None)
    if slots:
        armature.animation_data.action_slot = slots[0]
    start, end = (round(v) for v in action.frame_range)
    scene.frame_start, scene.frame_end = start, end
    scene.frame_set(start)
    path = os.path.join(out_dir, f"{name}_{animation}.blend")
    bpy.ops.wm.save_as_mainfile(filepath=path, copy=True)
    print("MADE", path, "frames", start, end)
