package Exile.world;

import Exile.GameFiles;
import Exile.items.GroundItem;
import Exile.actors.GravelEater;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterPack;
import Exile.actors.Npc;
import Exile.actors.PackMonsters;
import Exile.items.Rarity;
import Exile.audio.SoundEffects;
import Exile.combat.PlayerCombat;
import Engine.ChangeList;
import Engine.Facing;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// One live copy of an area: its monsters and where the player was standing.
// The layout is always the same (ZoneMap); what is in it is rolled anew for each instance.
// The InstanceCache keeps instances for a while, so coming back to an area finds it
// as it was left.
public class AreaInstance {
    // 22 packs of 1-3 (plus the rares) make about the 45 monsters the strand had before. What
    // the packs are made of, by area, is in AreaPacks.
    private static final int PACK_COUNT = 22;
    // Shares of magic and rare-led packs: not in the game's tables (see spawnMonsters).
    private static final double MAGIC_PACK_SHARE = 0.17;
    private static final double RARE_PACK_SHARE = 0.08;
    // A pack's monsters stand within this distance of its centre, this far apart from each
    // other; pack centres are at least PACK_GAP apart, so packs read as separate groups.
    private static final double PACK_RADIUS = 95;
    private static final double PACK_SPACING = 50;
    private static final double PACK_GAP = 420;
    // Monsters keep this far from where the player arrives.
    private static final double SAFE_DISTANCE = 900;
    private static final double MONSTER_RADIUS = 20;
    private static final double BOSS_CLEARING = 700;
    private static final Facing[] FACINGS = Facing.values();

    private final AreaDefinition area;
    private final ZoneMap map;
    // Changed during an update only through add / remove, done at its end (applyChanges).
    private final ChangeList<Monster> monsters = new ChangeList<>();
    // Gravel Eaters still hidden in the sand: apart from the monsters, so nothing but the wake check
    // (wakeHiddenMonsters) sees them. Kept with the instance until woken.
    private final List<GravelEater> hiddenMonsters = new ArrayList<>();
    private final List<GravelEater> hiddenView = java.util.Collections.unmodifiableList(hiddenMonsters);
    private final List<MonsterPack> packs = new ArrayList<>();
    private final ChangeList<GroundItem> groundItems = new ChangeList<>();
    // What the player has seen of this instance, for the minimap.
    private final ExploredArea explored;
    // Sprite sheets of every monster ever placed in this instance (even ones removed since),
    // so the cache can let them go when it drops the instance (see ZoneResources).
    private final Set<String> sheetKeys = ConcurrentHashMap.newKeySet();
    // The cache that dropped this instance, once it has (its resources were let go then).
    private volatile InstanceCache droppedBy;
    private double playerX;
    private double playerY;
    private long leftAt = -1;
    private boolean startingItemsPlaced;
    // Its barrels and chests, made once when the zone is first built on this instance.
    private final List<Container> containers = new ArrayList<>();
    private boolean containersPlaced;
    // Its NPCs (the town's people, the Dying Exile), made once like the containers.
    private final List<Npc> npcs = new ArrayList<>();
    private boolean npcsPlaced;
    // The Dying Exile's scene (only zones whose map places him use it), kept with the
    // instance so a kept copy remembers how far it went.
    private final DyingExileScene exileScene;

    public AreaInstance(AreaDefinition area, long seed) {
        this(area, seed, null);
    }

    // questFlags: the character's flags; an act boss whose kill flag is set is not placed again
    // (a new copy of the area after a reload or an expiry has no Hillock once he died). null:
    // the boss is always placed.
    public AreaInstance(AreaDefinition area, long seed, QuestFlags questFlags) {
        this.area = area;
        this.map = ZoneMap.load(area.getMapName());
        explored = new ExploredArea(map);
        exileScene = new DyingExileScene(area.getLevel(), seed + 1);
        playerX = map.getSpawnX();
        playerY = map.getSpawnY();
        if (!area.isTown()) {
            Random random = new Random(seed);
            Monster boss = spawnBoss(random);
            spawnMonsters(random);
            // Removed only after the packs are placed: they keep the same places and the boss's
            // clearing stays empty.
            if (boss != null && isBossKilled(map.getSettings().getProperty("boss"), questFlags)) {
                monsters.removeNow(boss);
            }
        }
    }

    // True when the boss of that kind (a map's "boss" setting) has died for this character: its
    // quest flag is set. A boss with no such flag, or no flags given, counts as alive.
    public static boolean isBossKilled(String kind, QuestFlags questFlags) {
        if (kind == null || questFlags == null) {
            return false;
        }
        String flag = switch (kind.trim()) {
            case "hillock" -> PlayerCombat.KILLED_HILLOCK;
            default -> null;
        };
        return flag != null && questFlags.has(flag);
    }

    // The area's boss, where its map settings put it (boss, bossX, bossY), or null.
    private Monster spawnBoss(Random random) {
        String kind = map.getSettings().getProperty("boss");
        if (kind == null) {
            return null;
        }
        double x = GameFiles.decimal(map.getSettings(), "bossX");
        double y = GameFiles.decimal(map.getSettings(), "bossY");
        Monster boss = switch (kind.trim()) {
            case "hillock" -> new Hillock(x, y, random.nextLong(), area.getLevel());
            default -> throw new IllegalArgumentException("Unknown boss: " + kind);
        };
        boss.load(map.getAmbient());
        boss.face(Facing.DOWN_LEFT);
        addMonsterNow(boss);
        return boss;
    }

    // The monsters come in packs placed close together, of the area's pack kinds picked by their weights
    // (AreaPacks: the Strand's Drowned or Sand Spitters 1 to 3; the Coast's and the Tidal Island's Drowned
    // 3 to 4 or crabs 2 to 4 with a large Savage Crab; the Coast's hidden Gravel Eaters 3 to 4). Which packs are magic or led by a
    // rare isn't in the game's tables: about 17% are all magic and 8% are led by one rare
    // (that rare comes on top of the pack's normal monsters); the rest are normal. The
    // kinds are dealt from a shuffled list in those shares, so every instance has some of each.
    private void spawnMonsters(Random random) {
        List<Point> floor = map.getFloorTiles();
        if (floor.isEmpty()) {
            return;
        }
        ZoneObjects objects = ZoneObjects.load(map);
        Ground ground = new Ground(Terrain.load(map), objects);
        List<MonsterPack.Kind> kinds = new ArrayList<>();
        int magic = (int) Math.round(PACK_COUNT * MAGIC_PACK_SHARE);
        int rare = (int) Math.round(PACK_COUNT * RARE_PACK_SHARE);
        for (int i = 0; i < PACK_COUNT; i++) {
            kinds.add(i < magic ? MonsterPack.Kind.MAGIC : i < magic + rare ? MonsterPack.Kind.RARE_LED
                    : MonsterPack.Kind.NORMAL);
        }
        java.util.Collections.shuffle(kinds, random);
        AreaPacks areaPacks = AreaPacks.of(area.getId());
        int attempts = 0;
        while (!kinds.isEmpty() && attempts < PACK_COUNT * 200) {
            attempts++;
            Point tile = floor.get(random.nextInt(floor.size()));
            double x = map.centerX(tile);
            double y = map.centerY(tile);
            if (Math.hypot(x - map.getSpawnX(), y - map.getSpawnY()) < SAFE_DISTANCE
                    || !ground.canStandAt(x, y, MONSTER_RADIUS) || isNearBoss(x, y) || isNearPack(x, y)) {
                continue;
            }
            // No roll in an area with one pack kind; the Strand's one roll is the one it always had.
            AreaPacks.Pack pack = areaPacks.pick(random);
            packs.add(spawnPack(kinds.remove(kinds.size() - 1), pack, x, y, ground, random));
        }
    }

    // One pack around (x, y): its rare (if any) in the middle, the others around it, each of a kind
    // picked by the pack's entries; then, if the pack kind has one and its roll comes, its extra monster
    // (the Coast's large Savage Crab), magic in a magic pack, else normal.
    private MonsterPack spawnPack(MonsterPack.Kind kind, AreaPacks.Pack pack, double x, double y,
                                  Ground ground, Random random) {
        int size = pack.min() + random.nextInt(pack.max() - pack.min() + 1)
                + (kind == MonsterPack.Kind.RARE_LED ? 1 : 0);
        List<Monster> members = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            double[] spot = i == 0 ? new double[]{x, y} : freeSpotNear(x, y, members, ground, random);
            if (spot == null) {
                break;
            }
            Rarity rarity = kind == MonsterPack.Kind.MAGIC ? Rarity.MAGIC
                    : kind == MonsterPack.Kind.RARE_LED && i == 0 ? Rarity.RARE : Rarity.NORMAL;
            members.add(spawnMember(pack.pickKind(random), spot, rarity, random));
        }
        int extras = 0;
        AreaPacks.Extra extra = pack.extra();
        if (extra != null && random.nextInt(100) < extra.chance()) {
            extras = extra.count();
            Rarity rarity = kind == MonsterPack.Kind.MAGIC ? Rarity.MAGIC : Rarity.NORMAL;
            // Placed only when every member found room, so a pack's extras are always its last members.
            for (int i = 0; i < extras && members.size() == size + i; i++) {
                double[] spot = freeSpotNear(x, y, members, ground, random);
                if (spot != null) {
                    members.add(spawnMember(extra.kind(), spot, rarity, random));
                }
            }
        }
        return new MonsterPack(pack.id(), kind, x, y, List.copyOf(members), size + extras, extras);
    }

    // A pack's monster of a kind line at a spot: its life, damage, attack time and experience are those
    // of the area's level. A Gravel Eater lies hidden in the sand until the player comes near
    // (wakeHiddenMonsters); every other monster stands among the monsters.
    private Monster spawnMember(String monsterKind, double[] spot, Rarity rarity, Random random) {
        Monster monster = PackMonsters.make(monsterKind, spot[0], spot[1], random.nextLong(), area.getLevel());
        MonsterModifiers.give(monster, rarity, random);
        monster.load(map.getAmbient());
        monster.face(FACINGS[random.nextInt(FACINGS.length)]);
        if (monster instanceof GravelEater hidden) {
            addHiddenMonsterNow(hidden);
        } else {
            addMonsterNow(monster);
        }
        return monster;
    }

    // A spot close to a pack's centre where a monster can stand, not on top of the others.
    private double[] freeSpotNear(double x, double y, List<Monster> members, Ground ground, Random random) {
        for (int tries = 0; tries < 40; tries++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = PACK_SPACING + random.nextDouble() * (PACK_RADIUS - PACK_SPACING);
            double sx = x + Math.cos(angle) * distance;
            double sy = y + Math.sin(angle) * distance;
            boolean free = ground.canStandAt(sx, sy, MONSTER_RADIUS);
            for (Monster other : members) {
                free &= Math.hypot(other.getFeetX() - sx, other.getFeetY() - sy) >= PACK_SPACING;
            }
            if (free) {
                return new double[]{sx, sy};
            }
        }
        return null;
    }

    private boolean isNearPack(double x, double y) {
        for (MonsterPack pack : packs) {
            if (Math.hypot(pack.centreX() - x, pack.centreY() - y) < PACK_GAP) {
                return true;
            }
        }
        return false;
    }

    // Normal monsters keep away from the boss's spot, so the fight is his.
    private boolean isNearBoss(double x, double y) {
        for (Monster monster : monsters.items()) {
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

    // Read-only; see addMonster / removeMonster.
    public List<Monster> getMonsters() {
        return monsters.items();
    }

    // Asked during an update (a summon): the monster joins the list when the update ends.
    public void addMonster(Monster monster) {
        sheetKeys.addAll(monster.getSheetKeys());
        monster.setHome(this);
        monsters.add(monster);
    }

    public void removeMonster(Monster monster) {
        monsters.remove(monster);
    }

    // Immediate, only outside an update (building the zone, a capture scenario's set-up).
    public void addMonsterNow(Monster monster) {
        sheetKeys.addAll(monster.getSheetKeys());
        monster.setHome(this);
        monsters.addNow(monster);
    }

    // A Gravel Eater lying hidden in the sand. Immediate, only outside an update (building the zone, a
    // capture scenario's set-up). Its sheets count as the instance's from now, as a placed monster's.
    public void addHiddenMonsterNow(GravelEater monster) {
        sheetKeys.addAll(monster.getSheetKeys());
        monster.setHome(this);
        hiddenMonsters.add(monster);
    }

    // Read-only: the monsters still hidden.
    public List<GravelEater> getHiddenMonsters() {
        return hiddenView;
    }

    // Each hidden monster whose wake distance the player's feet are within rises, facing the player, and
    // joins the monsters at once (ZoneScene calls this before the monsters think, when no loop walks the
    // list, so it thinks on this very update).
    public void wakeHiddenMonsters(double playerX, double playerY) {
        for (int i = hiddenMonsters.size() - 1; i >= 0; i--) {
            GravelEater hidden = hiddenMonsters.get(i);
            if (Math.hypot(hidden.getFeetX() - playerX, hidden.getFeetY() - playerY) <= hidden.getWakeDistance()) {
                hiddenMonsters.remove(i);
                hidden.rise(playerX, playerY);
                monsters.addNow(hidden);
            }
        }
    }

    // Called by the cache when it drops this instance, just before its resources go.
    void markDropped(InstanceCache cache) {
        droppedBy = cache;
    }

    public boolean isDropped() {
        return droppedBy != null;
    }

    // Sheets a background loader of this instance finished loading (Hillock's sword set):
    // if the instance was dropped meanwhile, they are let go too, unless a kept instance
    // uses them.
    public void releaseLateSheets(java.util.Collection<String> keys) {
        InstanceCache cache = droppedBy;
        if (cache != null) {
            cache.releaseLateSheets(keys);
        }
    }

    // Sprite sheets this instance's monsters use (ActorSprite.sheetKey).
    public Set<String> getSheetKeys() {
        return java.util.Collections.unmodifiableSet(sheetKeys);
    }

    public void removeMonsterNow(Monster monster) {
        monsters.removeNow(monster);
    }

    public void removeMonstersNowIf(java.util.function.Predicate<Monster> test) {
        monsters.removeNowIf(test);
    }

    // The packs the monsters were placed in (the boss is in none).
    public List<MonsterPack> getPacks() {
        return java.util.Collections.unmodifiableList(packs);
    }

    // Items lying in this instance (dropped by monsters or by the player).
    // Read-only; see addGroundItem / removeGroundItem.
    public List<GroundItem> getGroundItems() {
        return groundItems.items();
    }

    // Asked during an update (a loot drop, an item let go by the player): done when the update
    // ends. The item makes its drop sound where it lands.
    public void addGroundItem(GroundItem item) {
        groundItems.add(item);
        SoundEffects.fire(SoundEffects.dropSound(item.item()), item.x(), item.y());
    }

    public void removeGroundItem(GroundItem item) {
        groundItems.remove(item);
    }

    // Immediate, only outside an update (a capture scenario's set-up).
    public void addGroundItemNow(GroundItem item) {
        groundItems.addNow(item);
    }

    public void removeGroundItemNow(GroundItem item) {
        groundItems.removeNow(item);
    }

    // Puts the start of a new game's ground items (the class weapon) in this instance, once:
    // a zone built again on the same instance finds them already there or picked up.
    // False if they were placed before.
    public boolean placeStartingItems(java.util.function.Supplier<GroundItem> weapon) {
        if (startingItemsPlaced) {
            return false;
        }
        startingItemsPlaced = true;
        groundItems.addNow(weapon.get());
        return true;
    }

    // Puts the instance's barrels and chests in, once: a zone built again on the same instance
    // finds them as they were left (broken, open).
    public void placeContainers(java.util.function.Supplier<List<Container>> make) {
        if (containersPlaced) {
            return;
        }
        containersPlaced = true;
        containers.addAll(make.get());
    }

    // Puts the instance's NPCs in, once: a zone built again on the same instance finds the same
    // people where they stood (none made twice).
    public void placeNpcs(java.util.function.Supplier<List<Npc>> make) {
        if (npcsPlaced) {
            return;
        }
        npcsPlaced = true;
        npcs.addAll(make.get());
    }

    // The instance's NPCs. Changed only outside an update (a capture scenario adds some).
    public List<Npc> getNpcs() {
        return npcs;
    }

    // Only outside an update (a capture scenario's set-up).
    public void addContainerNow(Container container) {
        containers.add(container);
    }

    public void removeContainersNowIf(java.util.function.Predicate<Container> test) {
        containers.removeIf(test);
    }

    public List<Container> getContainers() {
        return java.util.Collections.unmodifiableList(containers);
    }

    // Does the monster and ground item changes asked during the update (end of ZoneScene.update).
    public void applyChanges() {
        monsters.apply();
        groundItems.apply();
    }

    public ExploredArea getExplored() {
        return explored;
    }

    public DyingExileScene getExileScene() {
        return exileScene;
    }

    public int countLivingMonsters() {
        int living = 0;
        for (Monster monster : monsters.items()) {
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
