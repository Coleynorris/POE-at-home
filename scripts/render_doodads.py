"""Blender side of make_doodad_sprites.py: render static objects to PNG pictures.

Run by make_doodad_sprites.py, not by hand:
    blender.exe -b --factory-startup --python render_doodads.py -- <options as JSON>

Each object is rendered a few times, turned around the vertical axis, with the same
camera as the characters (orthographic, looking down at `elevation` degrees), on a
transparent background. The picture is as large as the object needs; info.json records,
for each picture, where the object's ground position is inside it.
"""
import json
import math
import os
import sys

import bpy
from mathutils import Vector

options = json.loads(sys.argv[sys.argv.index("--") + 1])
elevation = math.radians(options["elevation"])
scale = options["pixels_per_metre"]

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene

# Soft light from everywhere plus a sun from the upper left, like the character renders.
world = bpy.data.worlds.new("world")
world.use_nodes = True
world.node_tree.nodes["Background"].inputs[0].default_value = (1, 1, 1, 1)
world.node_tree.nodes["Background"].inputs[1].default_value = 0.55
scene.world = world
sun = bpy.data.objects.new("sun", bpy.data.lights.new("sun", "SUN"))
sun.data.energy = 2.2
sun.rotation_euler = (math.radians(50), 0, math.radians(-35))
scene.collection.objects.link(sun)

camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
scene.collection.objects.link(camera)
camera.data.type = "ORTHO"
scene.camera = camera
direction = Vector((0, -math.cos(elevation), math.sin(elevation)))
camera.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()

engines = [item.identifier for item in bpy.types.RenderSettings.bl_rna.properties["engine"].enum_items]
scene.render.engine = "BLENDER_EEVEE" if "BLENDER_EEVEE" in engines else "BLENDER_EEVEE_NEXT"
scene.render.film_transparent = True
scene.render.image_settings.file_format = "PNG"
scene.render.image_settings.color_mode = "RGBA"
scene.view_settings.view_transform = "Standard"
scene.render.resolution_percentage = 100

os.makedirs(options["frames_dir"], exist_ok=True)
info = {}
for model in options["models"]:
    name = os.path.splitext(os.path.basename(model))[0]
    before = set(bpy.data.objects)
    bpy.ops.wm.obj_import(filepath=model)
    parts = [o for o in bpy.data.objects if o not in before]
    turntable = bpy.data.objects.new("turntable", None)
    scene.collection.objects.link(turntable)
    turntable.scale = (0.01, 0.01, 0.01)  # PoE units are about centimetres
    for part in parts:
        part.parent = turntable
        part.data.shade_smooth()
        for slot in part.material_slots:
            if slot.material and hasattr(slot.material, "surface_render_method"):
                slot.material.surface_render_method = "DITHERED"
    bpy.context.view_layer.update()

    radius, low, high = 0.0, 1e9, -1e9
    for part in parts:
        for vertex in part.data.vertices:
            p = part.matrix_world @ vertex.co
            radius = max(radius, math.hypot(p.x, p.y))
            low, high = min(low, p.z), max(high, p.z)
    top = high * math.cos(elevation) + radius * math.sin(elevation)
    bottom = low * math.cos(elevation) - radius * math.sin(elevation)
    centre = (top + bottom) / 2
    width = 2 * (math.ceil(radius * scale) + 3)
    height = 2 * (math.ceil((top - bottom) / 2 * scale) + 3)
    scene.render.resolution_x, scene.render.resolution_y = width, height
    camera.data.ortho_scale = max(width, height) / scale
    camera.location = Vector((0, 0, centre / math.cos(elevation))) + direction * 50
    camera.data.clip_start, camera.data.clip_end = 0.1, 100

    for turn in options["turns"]:
        turntable.rotation_euler = (0, 0, math.radians(turn))
        bpy.context.view_layer.update()
        key = f"{name}_{turn:03d}"
        scene.render.filepath = os.path.join(options["frames_dir"], key + ".png")
        bpy.ops.render.render(write_still=True)
        # Area of ground the object covers at this turn, as an ellipse on the picture:
        # its centre relative to the anchor, and its two radii, in pixels.
        xs, ys = [], []
        for part in parts:
            for vertex in part.data.vertices:
                p = part.matrix_world @ vertex.co
                xs.append(p.x)
                ys.append(p.y)
        squash = math.sin(elevation)
        info[key] = {
            "anchorX": width // 2,
            "anchorY": round(height / 2 + centre * scale),
            # Low objects (planks, fish) lie on the ground: characters always walk over them.
            # Taller ones (barrels, crates, hulls) stand in the way.
            "flat": (high - low) < options["flat_height"],
            "footX": round((min(xs) + max(xs)) / 2 * scale),
            "footY": round(-(min(ys) + max(ys)) / 2 * squash * scale),
            "footRadiusX": round((max(xs) - min(xs)) / 2 * scale * 0.8),
            "footRadiusY": round((max(ys) - min(ys)) / 2 * squash * scale * 0.8),
        }

    for part in parts:
        bpy.data.objects.remove(part)
    bpy.data.objects.remove(turntable)

with open(os.path.join(options["frames_dir"], "info.json"), "w") as f:
    json.dump(info, f)
print("RENDERED", len(info))
