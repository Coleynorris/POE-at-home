"""Blender side of make_sprites.py: render one animation from 8 directions to PNG frames.

Run by make_sprites.py, not by hand:
    blender.exe -b --factory-startup --python render_frames.py -- <options as JSON>

The model stands at the origin facing +Y (away from the camera). For each facing the model is turned around
the vertical axis while an orthographic camera stays in front of it, looking down at
`elevation` degrees. The frame size is the same for every frame and direction, so the
pictures can be laid out on a grid.
"""
import json
import math
import os
import sys

import bpy
from mathutils import Vector

options = json.loads(sys.argv[sys.argv.index("--") + 1])

# Rows of the sheet, in the order of the engine's Facing enum, with the turn (degrees,
# counter-clockwise seen from above) that makes the model face that way on screen.
FACINGS = [
    ("DOWN", 180), ("DOWN_LEFT", 135), ("LEFT", 90), ("UP_LEFT", 45),
    ("UP", 0), ("UP_RIGHT", -45), ("RIGHT", -90), ("DOWN_RIGHT", -135),
]

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.fps = 30
bpy.ops.import_scene.gltf(filepath=options["model"])

armature = next(o for o in bpy.data.objects if o.type == "ARMATURE")
for bone in armature.pose.bones:
    bone.custom_shape = None
for obj in list(bpy.data.objects):
    if obj.type == "MESH" and obj.find_armature() is None:
        bpy.data.objects.remove(obj)
meshes = [o for o in bpy.data.objects if o.type == "MESH"]
for obj in meshes:
    obj.data.shade_smooth()

# PoE units are about centimetres.
armature.scale = (0.01, 0.01, 0.01)
turntable = bpy.data.objects.new("turntable", None)
scene.collection.objects.link(turntable)
armature.parent = turntable

action = bpy.data.actions[options["animation"]]
armature.animation_data.action = action
slots = getattr(action, "slots", None)
if slots:
    armature.animation_data.action_slot = slots[0]
first, last = (round(v) for v in action.frame_range)
if options["loop"] and last > first:
    last -= 1  # the last frame of a loop repeats the first
frames = list(range(first, last + 1, options["step"]))

# How far the model reaches from the origin over the whole animation.
radius, low, high = 0.0, 1e9, -1e9
for frame in frames:
    scene.frame_set(frame)
    depsgraph = bpy.context.evaluated_depsgraph_get()
    for obj in meshes:
        evaluated = obj.evaluated_get(depsgraph)
        mesh = evaluated.to_mesh()
        for vertex in mesh.vertices:
            p = evaluated.matrix_world @ vertex.co
            radius = max(radius, math.hypot(p.x, p.y))
            low, high = min(low, p.z), max(high, p.z)
        evaluated.to_mesh_clear()

elevation = math.radians(options["elevation"])
scale = options["pixels_per_metre"]
top = high * math.cos(elevation) + radius * math.sin(elevation)
bottom = low * math.cos(elevation) - radius * math.sin(elevation)
centre = (top + bottom) / 2
margin = 4
width = 2 * (math.ceil(radius * scale) + margin)
height = 2 * (math.ceil((top - bottom) / 2 * scale) + margin)

camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
scene.collection.objects.link(camera)
camera.data.type = "ORTHO"
camera.data.ortho_scale = max(width, height) / scale
target = Vector((0, 0, centre / math.cos(elevation)))
direction = Vector((0, -math.cos(elevation), math.sin(elevation)))
distance = 50
camera.location = target + direction * distance
camera.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
camera.data.clip_start, camera.data.clip_end = 0.1, distance * 2
scene.camera = camera

scene.render.engine = "BLENDER_WORKBENCH"
scene.display.shading.light = "STUDIO"
scene.display.shading.color_type = "TEXTURE"
scene.display.shading.show_shadows = False
scene.display.shading.show_cavity = False
scene.display.render_aa = "8"
scene.render.film_transparent = True
scene.render.image_settings.file_format = "PNG"
scene.render.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"
scene.render.resolution_x, scene.render.resolution_y = width, height
scene.render.resolution_percentage = 100

os.makedirs(options["frames_dir"], exist_ok=True)
for row, (facing, turn) in enumerate(FACINGS):
    turntable.rotation_euler = (0, 0, math.radians(turn))
    for column, frame in enumerate(frames):
        scene.frame_set(frame)
        scene.render.filepath = os.path.join(options["frames_dir"], f"{row}_{column:03d}.png")
        bpy.ops.render.render(write_still=True)

info = {
    "animation": options["animation"],
    "frameWidth": width,
    "frameHeight": height,
    "frameCount": len(frames),
    "rows": [name for name, _ in FACINGS],
    # Pixel inside a frame where the model's ground position (its feet) is.
    "anchorX": width // 2,
    "anchorY": round(height / 2 + centre * scale),
    # Engine runs 60 updates per second; PoE animations are 30 frames per second.
    "updatesPerFrame": 2 * options["step"],
    "looping": options["loop"],
}
with open(os.path.join(options["frames_dir"], "info.json"), "w") as f:
    json.dump(info, f, indent=2)
print("FRAMES", json.dumps(info))
