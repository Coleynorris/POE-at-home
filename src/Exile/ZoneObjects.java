package Exile;

import Engine.Camera;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// The decorations of a zone, read from maps/<name>.objects (one "sprite;x;y" per line)
// and the sprite list of the zone's object set
// ("name;anchorX;anchorY;flat;footX;footY;footRadiusX;footRadiusY" per line).
// They are part of the fixed layout: the same in every instance of the zone.
public class ZoneObjects {
    // The zone is cut into squares of this size, to find quickly what is on screen.
    private static final int CELL_SIZE = 512;
    // Largest distance a picture can reach from its ground position.
    private static final int REACH = 320;

    private static final ConcurrentHashMap<String, ZoneObjects> LOADED = new ConcurrentHashMap<>();

    // Sprites whose name starts with this are barrels (Container), not decorations.
    private static final String BARREL_PREFIX = "barrel_";

    // Where a barrel stands (the ground point of its sprite) and the zone's light.
    public record BarrelSpot(int x, int y, java.awt.Color ambient) {
        public Container build() {
            return Container.barrel(x, y, ambient);
        }

        // The same barrel somewhere else (capture scenarios).
        public BarrelSpot at(int otherX, int otherY) {
            return new BarrelSpot(otherX, otherY, ambient);
        }
    }

    private final Map<Long, List<Decoration>> cells = new HashMap<>();
    private final List<BarrelSpot> barrelSpots = new ArrayList<>();
    private int count;
    // The rocks, wreck and weeds StrandLookPlacer added (C09): left out while the capture
    // scenarios' "before" switch (Terrain.flatLook) is on.
    private final java.util.Set<Decoration> lookObjects = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final Map<String, Integer> countsByKind = new java.util.TreeMap<>();

    public static ZoneObjects load(ZoneMap map) {
        return LOADED.computeIfAbsent(map.getName(), name -> new ZoneObjects(map));
    }

    // Forgets a zone's decorations and their pictures once no kept instance uses them.
    static void release(String mapName) {
        LOADED.remove(mapName);
    }

    static int loadedCount() {
        return LOADED.size();
    }

    private ZoneObjects(ZoneMap map) {
        String placements = "maps/" + map.getName() + ".objects";
        String set = map.getSettings().getProperty("objectSet");
        if (set == null || !GameFiles.exists(placements)) {
            return;
        }
        Map<String, String[]> sprites = new HashMap<>();
        for (String line : GameFiles.readLines(set + "/sprites.txt")) {
            if (!line.isBlank() && !line.startsWith("#")) {
                String[] fields = line.split(";");
                sprites.put(fields[0], fields);
            }
        }
        Map<String, BufferedImage> images = new HashMap<>();
        boolean lookSection = false;
        for (String line : GameFiles.readLines(placements)) {
            if (line.startsWith(StrandLookPlacer.MARKER)) {
                lookSection = true;
            }
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split(";");
            String[] sprite = sprites.get(fields[0]);
            if (sprite == null) {
                throw new RuntimeException("Unknown object sprite in " + placements + ": " + fields[0]);
            }
            if (fields[0].startsWith(BARREL_PREFIX)) {
                // Not a decoration: each instance makes its own barrel there (it can break).
                barrelSpots.add(new BarrelSpot(Integer.parseInt(fields[1]), Integer.parseInt(fields[2]), map.getAmbient()));
                continue;
            }
            BufferedImage image = images.computeIfAbsent(fields[0], name -> {
                BufferedImage picture = ImageLoader.load(set + "/" + name + ".png");
                return map.getAmbient() == null ? picture : ImageLoader.tint(picture, map.getAmbient());
            });
            Decoration decoration = new Decoration(image,
                    Integer.parseInt(fields[1]), Integer.parseInt(fields[2]),
                    Integer.parseInt(sprite[1]), Integer.parseInt(sprite[2]),
                    Boolean.parseBoolean(sprite[3]),
                    Integer.parseInt(sprite[4]), Integer.parseInt(sprite[5]),
                    Integer.parseInt(sprite[6]), Integer.parseInt(sprite[7]));
            cells.computeIfAbsent(key(decoration.getGroundX() / CELL_SIZE, decoration.getGroundY() / CELL_SIZE),
                    k -> new ArrayList<>()).add(decoration);
            count++;
            if (lookSection) {
                lookObjects.add(decoration);
            }
            decoration.setKind(kindOf(fields[0]));
            countsByKind.merge(decoration.getKind(), 1, Integer::sum);
        }
    }

    // The decorations the camera can see (plus a margin for large pictures).
    public List<Decoration> visibleTo(Camera camera) {
        List<Decoration> visible = new ArrayList<>();
        int left = camera.getX() - REACH;
        int top = camera.getY() - REACH;
        int right = camera.getX() + Config.GAME_WIDTH + REACH;
        int bottom = camera.getY() + Config.GAME_HEIGHT + REACH;
        boolean hideLook = !lookObjects.isEmpty() && Terrain.flatLook();
        for (int row = Math.floorDiv(top, CELL_SIZE); row <= Math.floorDiv(bottom, CELL_SIZE); row++) {
            for (int column = Math.floorDiv(left, CELL_SIZE); column <= Math.floorDiv(right, CELL_SIZE); column++) {
                List<Decoration> cell = cells.get(key(column, row));
                if (cell == null) {
                    continue;
                }
                for (Decoration decoration : cell) {
                    if (decoration.getGroundX() >= left && decoration.getGroundX() <= right
                            && decoration.getGroundY() >= top && decoration.getGroundY() <= bottom
                            && !(hideLook && lookObjects.contains(decoration))) {
                        visible.add(decoration);
                    }
                }
            }
        }
        return visible;
    }

    // True if a body of this radius at (worldX, worldY) would be inside a solid object.
    public boolean isBlocked(double worldX, double worldY, double radius) {
        int firstColumn = Math.floorDiv((int) worldX - REACH, CELL_SIZE);
        int lastColumn = Math.floorDiv((int) worldX + REACH, CELL_SIZE);
        int firstRow = Math.floorDiv((int) worldY - REACH, CELL_SIZE);
        int lastRow = Math.floorDiv((int) worldY + REACH, CELL_SIZE);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                List<Decoration> cell = cells.get(key(column, row));
                if (cell == null) {
                    continue;
                }
                for (Decoration decoration : cell) {
                    if (decoration.blocks(worldX, worldY, radius)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public int getCount() {
        return count;
    }

    // Decorations per kind (weed, rock, other), for capture scenarios.
    Map<String, Integer> getCountsByKind() {
        return java.util.Collections.unmodifiableMap(countsByKind);
    }

    // The objects StrandLookPlacer added, for capture scenarios' checks.
    java.util.Set<Decoration> lookObjectsForCheck() {
        return java.util.Collections.unmodifiableSet(lookObjects);
    }

    // Kind of a sprite by its name: weeds, rocks (stones or rock), or anything else.
    static String kindOf(String sprite) {
        return sprite.contains("weed") ? "weed" : sprite.contains("stones") || sprite.contains("rock") ? "rock" : "other";
    }

    // The barrels the map places (the same spots in every instance).
    public List<BarrelSpot> getBarrelSpots() {
        return java.util.Collections.unmodifiableList(barrelSpots);
    }

    private static long key(int column, int row) {
        return ((long) row << 32) | (column & 0xFFFFFFFFL);
    }
}
