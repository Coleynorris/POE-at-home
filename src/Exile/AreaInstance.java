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
    private static final double BOSS_CLEARING = 700;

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
            Random random = new Random(seed);
            spawnBoss(random);
            spawnMonsters(random);
        }
    }

    // The area's boss, where its map settings put it (boss, bossX, bossY).
    private void spawnBoss(Random random) {
        String kind = map.getSettings().getProperty("boss");
        if (kind == null) {
            return;
        }
        double x = GameFiles.decimal(map.getSettings(), "bossX");
        double y = GameFiles.decimal(map.getSettings(), "bossY");
        Monster boss = switch (kind.trim()) {
            case "hillock" -> new Hillock(x, y, random.nextLong());
            default -> throw new IllegalArgumentException("Unknown boss: " + kind);
        };
        boss.load(map.getAmbient());
        boss.face(Facing.DOWN_LEFT);
        monsters.add(boss);
    }

    private void spawnMonsters(Random random) {
        List<Point> floor = map.getFloorTiles();
        ZoneObjects objects = ZoneObjects.load(map);
        Ground ground = new Ground(Terrain.load(map), objects);
        Facing[] facings = Facing.values();
        int attempts = 0;
        int bosses = monsters.size();
        while (monsters.size() < MONSTER_COUNT + bosses && attempts < MONSTER_COUNT * 50 && !floor.isEmpty()) {
            attempts++;
            Point tile = floor.get(random.nextInt(floor.size()));
            double x = map.centerX(tile);
            double y = map.centerY(tile);
            if (Math.hypot(x - map.getSpawnX(), y - map.getSpawnY()) < SAFE_DISTANCE
                    || !ground.canStandAt(x, y, MONSTER_RADIUS) || isNearBoss(x, y)) {
                continue;
            }
            Monster monster = new Monster(x, y, random.nextLong());
            monster.load(map.getAmbient());
            monster.face(facings[random.nextInt(facings.length)]);
            monsters.add(monster);
        }
    }

    // Normal monsters keep away from the boss's spot, so the fight is his.
    private boolean isNearBoss(double x, double y) {
        for (Monster monster : monsters) {
            if (monster.isUnique() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < BOSS_CLEARING) {
                return true;
            }
        }
        return false;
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
