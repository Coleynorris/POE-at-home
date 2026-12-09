package Exile.world;

import Exile.GameFiles;
import Engine.Camera;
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
    // Largest distance a picture can reach from its ground position (the town's stone ruin,
    // ruin01, reaches 415 px above its ground point).
    private static final int REACH = 480;

    private static final ConcurrentHashMap<String, ZoneObjects> LOADED = new ConcurrentHashMap<>();

    // Sprites whose name starts with this are barrels (Container), not decorations.
    private static final String BARREL_PREFIX = "barrel_";
    // The zone's torches' light (they also light the ground, Terrain), or null.
    private final TorchLight torchLight;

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
        TorchLight.release(mapName);
    }

    static int loadedCount() {
        return LOADED.size();
    }

    private ZoneObjects(ZoneMap map) {
        String placements = "maps/" + map.getName() + ".objects";
        String set = map.getSettings().getProperty("objectSet");
        torchLight = TorchLight.load(map);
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
        // Night shade per kind (map setting objectShade.<kind>=red,green,blue, shares 0-1):
        // how much of each colour the decoration keeps under the zone's light before the
        // ambient tint, as the real game lights the same models darker at night.
        Map<String, double[]> shades = new HashMap<>();
        for (String name : map.getSettings().stringPropertyNames()) {
            if (name.startsWith("objectShade.")) {
                String[] parts = map.getSettings().getProperty(name).split(",");
                shades.put(name.substring("objectShade.".length()), new double[]{Double.parseDouble(parts[0].trim()),
                        Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())});
            }
        }
        java.util.function.Function<String, BufferedImage> picture = name -> images.computeIfAbsent(name, n -> {
            BufferedImage loaded = ImageLoader.load(set + "/" + n + ".png");
            double[] shade = shades.get(kindOf(n));
            if (shade != null) {
                loaded = shaded(loaded, shade);
            }
            return map.getAmbient() == null ? loaded : ImageLoader.tint(loaded, map.getAmbient());
        });
        // Lit copies of the pictures, by sprite and light step.
        Map<String, BufferedImage> litImages = new HashMap<>();
        // Where each solid sprite's footprint lies under its picture (spec 115), by sprite.
        Map<String, boolean[]> footprints = new HashMap<>();
        // Spec 115: the objects standing on an inner obstacle belong to its dark rock mass, so their
        // final colour gets the same share of what it was as the rock gets of the sand
        // (Terrain.REAL_ROCK_TO_SAND); one copy per picture.
        Terrain terrain = Terrain.load(map);
        Map<BufferedImage, BufferedImage> rockMass = new java.util.IdentityHashMap<>();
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
            Decoration decoration = place(fields[0], picture.apply(fields[0]), sprite,
                    Integer.parseInt(fields[1]), Integer.parseInt(fields[2]), litImages);
            if (!decoration.isFlat()) {
                decoration.setFootDrawn(footprints.computeIfAbsent(fields[0], name -> Decoration.drawnFootprint(
                        picture.apply(name), Integer.parseInt(sprite[1]), Integer.parseInt(sprite[2]),
                        Integer.parseInt(sprite[4]), Integer.parseInt(sprite[5]), Integer.parseInt(sprite[6]),
                        Integer.parseInt(sprite[7]))));
            }
            if (terrain.isInnerObstacleAt(decoration.getGroundX(), decoration.getGroundY())) {
                decoration.setRockMassImage(rockMass.computeIfAbsent(decoration.getImage(),
                        drawn -> Engine.ImageLoader.toCompatibleImage(shaded(drawn, Terrain.REAL_ROCK_TO_SAND))));
            }
            if (lookSection) {
                lookObjects.add(decoration);
            }
        }
    }

    // Puts one decoration on the ground, lit by the zone's torches.
    private Decoration place(String name, BufferedImage image, String[] sprite, int x, int y,
                             Map<String, BufferedImage> litImages) {
        if (torchLight != null) {
            // The light at the object's footprint, in steps (so copies are shared).
            double amount = torchLight.objectAmountAt(x + Integer.parseInt(sprite[4]), y + Integer.parseInt(sprite[5]));
            if (amount > 0) {
                BufferedImage plain = image;
                image = litImages.computeIfAbsent(name + "@" + amount, k -> torchLight.lit(plain, amount));
            }
        }
        Decoration decoration = new Decoration(image, x, y,
                Integer.parseInt(sprite[1]), Integer.parseInt(sprite[2]),
                Boolean.parseBoolean(sprite[3]),
                Integer.parseInt(sprite[4]), Integer.parseInt(sprite[5]),
                Integer.parseInt(sprite[6]), Integer.parseInt(sprite[7]));
        cells.computeIfAbsent(key(decoration.getGroundX() / CELL_SIZE, decoration.getGroundY() / CELL_SIZE),
                k -> new ArrayList<>()).add(decoration);
        count++;
        decoration.setKind(kindOf(name));
        decoration.setName(name);
        countsByKind.merge(decoration.getKind(), 1, Integer::sum);
        return decoration;
    }

    // The light of the zone's torches, or null when it has none.
    public TorchLight getTorchLight() {
        return torchLight;
    }

    // The decorations the camera can see (plus a margin for large pictures).
    public List<Decoration> visibleTo(Camera camera) {
        List<Decoration> visible = new ArrayList<>();
        int left = camera.getX() - REACH;
        int top = camera.getY() - REACH;
        int right = camera.getX() + camera.getViewWidth() + REACH;
        int bottom = camera.getY() + camera.getViewHeight() + REACH;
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
        return blockerAt(worldX, worldY, radius) != null;
    }

    // The solid object a body of this radius at (worldX, worldY) would be inside, or null.
    // Only where its picture covers its footprint (spec 115, Decoration.blocks); the capture
    // switch Terrain.invisibleWallsLook brings back the whole footprints of before.
    public Decoration blockerAt(double worldX, double worldY, double radius) {
        return blockerAt(worldX, worldY, radius, !Terrain.invisibleWallsLook());
    }

    // trimmed false: the whole footprint blocks, as before spec 115 (the audit's cause test).
    Decoration blockerAt(double worldX, double worldY, double radius, boolean trimmed) {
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
                    if (decoration.blocks(worldX, worldY, radius, trimmed)) {
                        return decoration;
                    }
                }
            }
        }
        return null;
    }

    public int getCount() {
        return count;
    }

    // Decorations per kind (weed, rock, other), for capture scenarios.
    public Map<String, Integer> getCountsByKind() {
        return java.util.Collections.unmodifiableMap(countsByKind);
    }

    // Every decoration of the zone, for capture scenarios' checks.
    public List<Decoration> all() {
        List<Decoration> list = new ArrayList<>();
        for (List<Decoration> cell : cells.values()) {
            list.addAll(cell);
        }
        return list;
    }

    // The objects StrandLookPlacer added, for capture scenarios' checks.
    public java.util.Set<Decoration> lookObjectsForCheck() {
        return java.util.Collections.unmodifiableSet(lookObjects);
    }

    // A copy of the picture with each colour channel multiplied by its share (alpha kept).
    private static BufferedImage shaded(BufferedImage picture, double[] shade) {
        BufferedImage copy = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int red = (int) Math.round(((argb >> 16) & 0xFF) * shade[0]);
                int green = (int) Math.round(((argb >> 8) & 0xFF) * shade[1]);
                int blue = (int) Math.round((argb & 0xFF) * shade[2]);
                copy.setRGB(x, y, (argb & 0xFF000000) | (Math.min(255, red) << 16) | (Math.min(255, green) << 8)
                        | Math.min(255, blue));
            }
        }
        return copy;
    }

    // Kind of a sprite by its name: weeds, rocks (stones or rock), the town's pieces (wall,
    // hut, notice board, letter poles, chimney, ruin, torch), palisade (the camp wall at the
    // gate), debris (the small beach remains: fish, nests, shells, dead gulls, which hardly
    // show at night), or other (wreck, planks, driftwood, barrels).
    public static String kindOf(String sprite) {
        if (sprite.contains("weed")) {
            return "weed";
        }
        if (sprite.contains("stones") || sprite.contains("rock")) {
            return "rock";
        }
        for (String[] town : TOWN_KINDS) {
            if (sprite.startsWith(town[0])) {
                return town[1];
            }
        }
        if (sprite.startsWith("palisade")) {
            return "palisade";
        }
        if (sprite.startsWith("fish_") || sprite.startsWith("nest") || sprite.contains("shell")
                || sprite.contains("seagull")) {
            return "debris";
        }
        return "other";
    }

    // Name start of the town's sprites (resources/poe/doodads/town) and their kind.
    private static final String[][] TOWN_KINDS = {{"beachtownwall", "wall"}, {"v2_hutdoodads", "hut"},
            {"v2_noticeboard", "noticeboard"}, {"v2_letterpoles", "letterpoles"}, {"letterpoles", "letterpoles"},
            {"fireplace", "chimney"}, {"ruin", "ruin"}, {"bodybag", "bodybag"}, {TorchLight.TORCH_PREFIX, "torch"}};

    // The barrels the map places (the same spots in every instance).
    public List<BarrelSpot> getBarrelSpots() {
        return java.util.Collections.unmodifiableList(barrelSpots);
    }

    private static long key(int column, int row) {
        return ((long) row << 32) | (column & 0xFFFFFFFFL);
    }
}
