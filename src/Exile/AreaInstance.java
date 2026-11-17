package Exile;

import Engine.Facing;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// One live copy of an area: its monsters and where the player was standing.
// The layout is always the same (ZoneMap); what is in it is rolled anew for each instance.
// The InstanceCache keeps instances for a while, so coming back to an area finds it
// as it was left.
public class AreaInstance {
    private static final int MONSTER_COUNT = 45;
    // Monsters keep this far from where the player arrives.
    private static final double SAFE_DISTANCE = 900;
    private static final double MONSTER_RADIUS = 20;

    private final AreaDefinition area;
    private final ZoneMap map;
    private final List<Monster> monsters = new ArrayList<>();
    private final List<GroundItem> groundItems = new ArrayList<>();
    private double playerX;
    private double playerY;
    private long leftAt = -1;

    public AreaInstance(AreaDefinition area, long seed) {
        this.area = area;
        this.map = ZoneMap.load(area.getMapName());
        playerX = map.getSpawnX();
        playerY = map.getSpawnY();
        if (!area.isTown()) {
            spawnMonsters(new Random(seed));
        }
    }

    private void spawnMonsters(Random random) {
        List<Point> floor = map.getFloorTiles();
        ZoneObjects objects = ZoneObjects.load(map);
        Ground ground = new Ground(Terrain.load(map), objects);
        Facing[] facings = Facing.values();
        int attempts = 0;
        while (monsters.size() < MONSTER_COUNT && attempts < MONSTER_COUNT * 50 && !floor.isEmpty()) {
            attempts++;
            Point tile = floor.get(random.nextInt(floor.size()));
            double x = map.centerX(tile);
            double y = map.centerY(tile);
            if (Math.hypot(x - map.getSpawnX(), y - map.getSpawnY()) < SAFE_DISTANCE
                    || !ground.canStandAt(x, y, MONSTER_RADIUS)) {
                continue;
            }
            Monster monster = new Monster(x, y, random.nextLong());
            monster.load(map.getAmbient());
            monster.face(facings[random.nextInt(facings.length)]);
            monsters.add(monster);
        }
    }

    public AreaDefinition getArea() {
        return area;
    }

    public ZoneMap getMap() {
        return map;
    }

    public List<Monster> getMonsters() {
        return monsters;
    }

    // Items lying in this instance (dropped by monsters or by the player).
    public List<GroundItem> getGroundItems() {
        return groundItems;
    }

    public int countLivingMonsters() {
        int living = 0;
        for (Monster monster : monsters) {
            if (!monster.isDead()) {
                living++;
            }
        }
        return living;
    }

    public void rememberPlayer(double x, double y) {
        playerX = x;
        playerY = y;
    }

    public double getPlayerX() {
        return playerX;
    }

    public double getPlayerY() {
        return playerY;
    }

    // Time (milliseconds) the player left this instance, or -1 while the player is in it.
    long getLeftAt() {
        return leftAt;
    }

    void setLeftAt(long leftAt) {
        this.leftAt = leftAt;
    }
}
