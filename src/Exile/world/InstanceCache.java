package Exile.world;

import Exile.GameRandom;
import Exile.ui.QuestTracker;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.function.LongSupplier;

// Keeps the areas the player visited recently, so going back to one finds its monsters
// as they were left. Like in Path of Exile:
// - an area resets when the player has been away from it for too long;
// - only a few areas are kept; beyond that, the one left longest ago is dropped;
// - towns never reset.
// A dropped instance's art and map data are let go (ZoneResources), unless another kept
// instance uses them too.
public class InstanceCache {
    public static final int MAX_INSTANCES = 5;
    public static final long EXPIRY_MILLIS = 10 * 60 * 1000;

    private final Map<String, AreaInstance> instances = new HashMap<>();
    private final LongSupplier clock;
    private final Random seeds;
    // The character's quest flags, kept for the game session with the areas it went through.
    private final QuestFlags questFlags = new QuestFlags();
    // The character's activated waypoints and entered areas, kept beside the quest flags.
    private final WaypointState waypoints = new WaypointState();
    private QuestTracker questTracker;
    // The player's open town portal (the one in the area; its twin stands in the town), or null.
    // A player has one at a time, as in the game (spec 043).
    private TownPortal playerPortal;

    public InstanceCache() {
        this(System::currentTimeMillis);
    }

    // clock: gives the current time in milliseconds (replaceable, to test expiry).
    public InstanceCache(LongSupplier clock) {
        this(clock, GameRandom.create("instances"));
    }

    // seed: the instances' rolls (monsters, packs) start from it, so a scripted run repeats.
    public InstanceCache(LongSupplier clock, long seed) {
        this(clock, new Random(seed));
    }

    private InstanceCache(LongSupplier clock, Random seeds) {
        this.clock = clock;
        this.seeds = seeds;
    }

    public QuestFlags getQuestFlags() {
        return questFlags;
    }

    public WaypointState getWaypoints() {
        return waypoints;
    }

    // The quest tracker next to the flags, made at the first zone (its first look only
    // remembers the quests' states, so nothing set before shows as news).
    public synchronized QuestTracker getQuestTracker() {
        if (questTracker == null) {
            questTracker = new QuestTracker(questFlags);
        }
        return questTracker;
    }

    // Returns the kept instance of the area, or a new one if there is none or it expired.
    public synchronized AreaInstance enter(AreaDefinition area) {
        removeExpired();
        AreaInstance instance = instances.get(area.getId());
        if (instance == null) {
            instance = new AreaInstance(area, seeds.nextLong(), questFlags);
            instances.put(area.getId(), instance);
        }
        instance.setLeftAt(-1);
        removeOldest();
        return instance;
    }

    // Call when the player leaves an area: its expiry countdown starts now.
    public synchronized void leave(AreaInstance instance) {
        instance.setLeftAt(clock.getAsLong());
    }

    public synchronized boolean contains(AreaDefinition area) {
        removeExpired();
        return instances.containsKey(area.getId());
    }

    public synchronized int size() {
        return instances.size();
    }

    // Drops the instances left too long ago now (the zone calls it now and then, so an area
    // left behind expires, and its portal closes, while the player stays in the town).
    public synchronized void dropExpired() {
        removeExpired();
    }

    // The player's open portal (the area side), or null.
    public synchronized TownPortal getPlayerPortal() {
        return playerPortal;
    }

    // A new portal of the player's: the one open before closes first, with its twin.
    public synchronized void openPortal(TownPortal portal) {
        closePortal("a new portal opened");
        playerPortal = portal;
    }

    // Closes the player's portal and its twin, if one is open.
    public synchronized void closePortal(String why) {
        if (playerPortal == null) {
            return;
        }
        playerPortal.close();
        System.out.println("Town portal closed (" + why + "): " + playerPortal.describe());
        playerPortal = null;
    }

    // The player's portals standing in an instance (none, one, or both in a test).
    public synchronized java.util.List<TownPortal> portalsIn(AreaInstance instance) {
        if (playerPortal == null) {
            return java.util.List.of();
        }
        java.util.List<TownPortal> found = new java.util.ArrayList<>(2);
        if (playerPortal.isIn(instance)) {
            found.add(playerPortal);
        }
        if (playerPortal.getTwin().isIn(instance)) {
            found.add(playerPortal.getTwin());
        }
        return found;
    }

    // Open portals in the whole world (0 or 2: a portal and its twin), for capture scenarios.
    public synchronized int countOpenPortals() {
        return playerPortal == null ? 0 : 2;
    }

    private void removeExpired() {
        long now = clock.getAsLong();
        Iterator<AreaInstance> iterator = instances.values().iterator();
        while (iterator.hasNext()) {
            AreaInstance instance = iterator.next();
            boolean away = instance.getLeftAt() >= 0;
            if (away && !instance.getArea().isTown() && now - instance.getLeftAt() >= EXPIRY_MILLIS) {
                iterator.remove();
                dropped(instance);
            }
        }
    }

    // Towns and the area the player is in don't count and are never dropped.
    private void removeOldest() {
        while (true) {
            AreaInstance oldest = null;
            int count = 0;
            for (AreaInstance instance : instances.values()) {
                if (instance.getArea().isTown()) {
                    continue;
                }
                count++;
                boolean away = instance.getLeftAt() >= 0;
                if (away && (oldest == null || instance.getLeftAt() < oldest.getLeftAt())) {
                    oldest = instance;
                }
            }
            if (count <= MAX_INSTANCES || oldest == null) {
                return;
            }
            instances.remove(oldest.getArea().getId());
            dropped(oldest);
        }
    }

    // An instance just taken out: its resources go, except what a kept one uses.
    private void dropped(AreaInstance instance) {
        // A portal standing in it (or its twin) goes with it.
        if (playerPortal != null && (playerPortal.getHome() == instance || playerPortal.getTwin().getHome() == instance)) {
            closePortal("the instance of " + instance.getArea().getId() + " was dropped");
        }
        instance.markDropped(this);
        ZoneResources.release(instance, instances.values());
    }

    // Sheets a dropped instance's background loader finished after the drop (from that
    // loader's thread; synchronized like every other use of the kept instances).
    synchronized void releaseLateSheets(java.util.Collection<String> keys) {
        ZoneResources.releaseSheets(keys, instances.values());
    }
}
