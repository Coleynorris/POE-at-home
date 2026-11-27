package Exile;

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
    private final Random seeds = new Random();
    // The character's quest flags, kept for the game session with the areas it went through.
    private final QuestFlags questFlags = new QuestFlags();
    // The character's activated waypoints and entered areas, kept beside the quest flags.
    private final WaypointState waypoints = new WaypointState();
    private QuestTracker questTracker;

    public InstanceCache() {
        this(System::currentTimeMillis);
    }

    // clock: gives the current time in milliseconds (replaceable, to test expiry).
    public InstanceCache(LongSupplier clock) {
        this.clock = clock;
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
            instance = new AreaInstance(area, seeds.nextLong());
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
        instance.markDropped(this);
        ZoneResources.release(instance, instances.values());
    }

    // Sheets a dropped instance's background loader finished after the drop (from that
    // loader's thread; synchronized like every other use of the kept instances).
    synchronized void releaseLateSheets(java.util.Collection<String> keys) {
        ZoneResources.releaseSheets(keys, instances.values());
    }
}
