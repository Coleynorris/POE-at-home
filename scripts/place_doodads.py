"""Place decoration sprites on a zone map, once, so the zone looks the same every visit.

Usage:
    python place_doodads.py <zone.map> <zone.properties> <sprites.txt> <doodads.ddt.json>
                            <rooms_dir> <out.objects> [--group ChrisBeachMiddleSand]
                            [--scatter 90] [--shore-planks 35] [--seed 1] [--skip NAME_PART ...]

Two kinds of placement, both taken from the game's own data:

1. Arrangements. The game builds a zone from hand-made room pieces (.arm files), each
   with objects placed by its designers. Which piece went where in a given layout is
   not stored anywhere, so each arrangement is put down whole at a suitable spot: the
   "washed up" one where the player arrives, the town entrance one at the exit, the
   cliff ones near cliffs, the rest on open sand. Inside an arrangement the objects
   keep the positions and turns the designers gave them.
2. A light scatter of loose debris, picked with the weights of the game's list for this
   ground (the .ddt file), mostly along the shore, plus a few planks in the shallows.

Writes one object per line:  sprite;x;y   (world pixels, the object's ground position)
"""
import argparse
import glob
import json
import math
import os
import random

import numpy as np

# One room unit is one cell of the game's walkability grid: about 0.109 m, 8.7 game pixels.
PIXELS_PER_UNIT = 8.7
# The zone is seen along a diagonal, from above: this is the overlay's view of the ground.
DIAGONAL = math.sqrt(0.5)
SQUASH = math.sqrt(0.5)
CLUSTER_SPACING = 1100
ARRANGEMENTS = [  # room file, how many times, where
    ("cliff_beach", 2, "open"), ("wall_2a", 2, "cliff"), ("wall_1a", 2, "cliff"),
    ("wall_4a", 1, "cliff"), ("streams", 1, "open"), ("cliff_nests", 1, "cliff"),
    ("cliff_nests2", 1, "cliff"), ("cliff_nests3", 1, "cliff"),
]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("map")
    parser.add_argument("properties")
    parser.add_argument("sprites")
    parser.add_argument("ddt")
    parser.add_argument("rooms_dir")
    parser.add_argument("out")
    parser.add_argument("--group", default="ChrisBeachMiddleSand")
    parser.add_argument("--scatter", type=int, default=90)
    parser.add_argument("--shore-planks", type=int, default=35)
    parser.add_argument("--seed", type=int, default=1)
    parser.add_argument("--skip", nargs="*", default=[])
    args = parser.parse_args()

    rng = random.Random(args.seed)
    settings = dict(line.strip().split("=") for line in open(args.properties) if "=" in line)
    tile = int(settings["tileSize"])
    grid = np.array([list(line.rstrip("\n")) for line in open(args.map)])
    floor = np.isin(grid, [".", "P", "E"])
    water = grid == "~"
    rock = grid == "#"

    # Sprites: for each object name, its turns (degrees) and whether it blocks movement.
    turns, solid = {}, {}
    for line in open(args.sprites):
        if line.startswith("#") or not line.strip():
            continue
        fields = line.strip().split(";")
        name, turn = fields[0].rsplit("_", 1)
        if not any(part in name for part in args.skip):
            turns.setdefault(name, []).append(int(turn))
            solid[name] = fields[3] == "false"

    def spread(mask, reach):
        result = mask.copy()
        for dy in range(-reach, reach + 1):
            for dx in range(-reach, reach + 1):
                result |= np.roll(np.roll(mask, dy, 0), dx, 1)
        return result

    blocked = ~floor
    open_floor = ~spread(blocked, 3)
    wide_open = ~spread(blocked, 7)
    near_cliff = open_floor & spread(rock, 9) & ~spread(water, 6)
    near_water = open_floor & spread(water, 8)

    lines, taken = [], []

    def put(name, turn, x, y):
        """Places one object if its spot is free floor; solid ones need room around them."""
        column, row = int(x // tile), int(y // tile)
        if not (0 <= row < grid.shape[0] and 0 <= column < grid.shape[1]):
            return False
        if not (open_floor[row, column] if solid[name] else floor[row, column]):
            return False
        nearest = min(turns[name], key=lambda t: min(abs(t - turn % 360), 360 - abs(t - turn % 360)))
        lines.append(f"{name}_{nearest:03d};{x:.0f};{y:.0f}")
        return True

    def arrangement(room, centre_x, centre_y, turned=False):
        """Puts a room's objects down around (centre_x, centre_y). turned: half a turn
        around, so a room used twice doesn't look like a copy of the first one."""
        doodads = json.load(open(os.path.join(args.rooms_dir, room + ".arm.json"), encoding="utf-8"))["doodads"]
        usable = [d for d in doodads if d.get("ao_file")
                  and d["ao_file"].split("/")[-1][:-3].lower() in turns]
        if not usable:
            return 0
        mid_u = sum(d["x"] for d in usable) / len(usable)
        mid_v = sum(d["y"] for d in usable) / len(usable)
        made = 0
        for d in usable:
            u, v = d["x"] - mid_u, d["y"] - mid_v
            if turned:
                u, v = -u, -v
            x = centre_x + (u - v) * DIAGONAL * PIXELS_PER_UNIT
            y = centre_y + (u + v) * DIAGONAL * SQUASH * PIXELS_PER_UNIT
            name = d["ao_file"].split("/")[-1][:-3].lower()
            made += put(name, math.degrees(d["radians1"]) + 45 + (180 if turned else 0), x, y)
        taken.append((centre_x, centre_y))
        return made

    def free_spot(mask):
        cells = list(zip(*np.nonzero(mask)))
        rng.shuffle(cells)
        for row, column in cells:
            x, y = (column + 0.5) * tile, (row + 0.5) * tile
            if all((x - tx) ** 2 + (y - ty) ** 2 >= CLUSTER_SPACING ** 2 for tx, ty in taken):
                return x, y
        return None

    def tile_centre(char):
        rows, columns = np.nonzero(grid == char)
        return (columns.mean() + 0.5) * tile, (rows.mean() + 0.5) * tile

    in_arrangements = 0
    spawn_x, spawn_y = tile_centre("P")
    in_arrangements += arrangement("washed_up3", spawn_x + 260, spawn_y - 200)
    if (grid == "E").any():
        exit_x, exit_y = tile_centre("E")
        in_arrangements += arrangement("town_entrance_exclude", exit_x - 240, exit_y + 330)
    for room, times, where in ARRANGEMENTS:
        for copy in range(times):
            spot = free_spot(near_cliff if where == "cliff" else wide_open)
            if spot:
                in_arrangements += arrangement(room, *spot, turned=copy % 2 == 1)

    # Loose debris with the game's weights; only things that are walked over.
    weights = {}
    for group in json.load(open(args.ddt, encoding="utf-8"))["groups"]:
        if group["name"] == args.group:
            for entry in group["objects"]:
                name = entry["ao_file"].split("/")[-1][:-3].lower()
                if name in turns and not solid[name]:
                    weights[name] = float(next(iter(entry["weight"].values())))
    pool = sorted(weights)
    planks = [n for n in pool if n.startswith("plank_doodads")]
    loose = []

    def scatter(mask, count, names, spacing):
        cells = list(zip(*np.nonzero(mask)))
        rng.shuffle(cells)
        made = 0
        for row, column in cells:
            if made >= count:
                break
            x, y = (column + rng.random()) * tile, (row + rng.random()) * tile
            if any((x - px) ** 2 + (y - py) ** 2 < spacing ** 2 for px, py in loose):
                continue
            if any((x - tx) ** 2 + (y - ty) ** 2 < 500 ** 2 for tx, ty in taken):
                continue
            name = rng.choices(names, [weights[n] for n in names])[0]
            lines.append(f"{name}_{rng.choice(turns[name]):03d};{x:.0f};{y:.0f}")
            loose.append((x, y))
            made += 1
        return made

    scattered = scatter(near_water, args.scatter * 2 // 3, pool, 260)
    scattered += scatter(open_floor, args.scatter - scattered, pool, 420)
    shallows = water & spread(floor, 4) & ~spread(floor, 1)
    floating = scatter(shallows, args.shore_planks, planks, 320) if planks else 0

    with open(args.out, "w", newline="\n") as f:
        f.write("# sprite;x;y   (generated by place_doodads.py, seed %d)\n" % args.seed)
        f.write("\n".join(lines) + "\n")
    print(f"{in_arrangements} objects in {len(taken)} arrangements, {scattered} scattered, "
          f"{floating} planks in the shallows: {len(lines)} in all")


if __name__ == "__main__":
    main()
