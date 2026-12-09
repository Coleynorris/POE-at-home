package Exile.world;

import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// What a zone loads and keeps in shared caches: its monsters' sprite sheets, and per map
// its layout (ZoneMap), ground (Terrain), decorations (ZoneObjects) and path grid
// (PathFinder). The InstanceCache calls release() when it drops an instance, so memory
// doesn't grow with every zone ever visited. What another kept instance still uses
// stays; the player's sheets, the HUD and the ground items are never touched (no monster
// uses the player's sheets, and the rest isn't in these caches).
public final class ZoneResources {
    // Always on in play. A capture turns it off for a while to time the game as it was
    // before this release existed (nothing let go), next to the game with it.
    private static volatile boolean releasing = true;

    private ZoneResources() {
    }

    public static void setReleasing(boolean on) {
        releasing = on;
    }

    // dropped: the instance just taken out of the cache; kept: every instance still in it.
    static void release(AreaInstance dropped, Collection<AreaInstance> kept) {
        if (!releasing) {
            return;
        }
        releaseSheets(dropped.getSheetKeys(), kept);
        String mapName = dropped.getMap().getName();
        boolean mapUsed = false;
        for (AreaInstance other : kept) {
            mapUsed |= other.getMap().getName().equals(mapName);
        }
        if (!mapUsed) {
            ZoneMap.release(mapName);
            Terrain.release(mapName);
            ZoneObjects.release(mapName);
            PathFinder.release(mapName);
        }
    }

    // Lets go of these sheets, except those a kept instance uses.
    static void releaseSheets(Collection<String> keys, Collection<AreaInstance> kept) {
        if (!releasing) {
            return;
        }
        Set<String> sheets = new HashSet<>(keys);
        for (AreaInstance other : kept) {
            sheets.removeAll(other.getSheetKeys());
        }
        ActorSprite.release(sheets);
    }

    // Loaded counts: plain and tinted sprite sheets, then the four map caches.
    public static int[] counts() {
        return new int[]{ActorSprite.countSheets(false), ActorSprite.countSheets(true),
                Terrain.loadedCount(), ZoneObjects.loadedCount(), PathFinder.loadedCount(), ZoneMap.loadedCount()};
    }

    // The counts on one line. playerSheets: how many of the loaded sheets are the player's,
    // so the line shows them apart from the zone's.
    public static String describe(int[] counts, int playerSheets) {
        int sheets = counts[0] + counts[1];
        return String.format(Locale.ROOT,
                "sheets=%d (player %d, zone %d; plain %d, tinted %d) terrain=%d objects=%d pathfinders=%d maps=%d",
                sheets, playerSheets, sheets - playerSheets, counts[0], counts[1],
                counts[2], counts[3], counts[4], counts[5]);
    }

    // How many of a creature's sheets are loaded (the player's, for describe).
    public static int loadedSheetsOf(Creature creature) {
        int loaded = 0;
        for (String key : creature.getSheetKeys()) {
            loaded += ActorSprite.isLoaded(key) ? 1 : 0;
        }
        return loaded;
    }

    // Used heap in megabytes after asking for a garbage collection. gc() is only a hint, so
    // it is read a few times (a short wait after each) and the lowest reading is kept.
    public static double usedHeapMegabytes(int readings) {
        Runtime runtime = Runtime.getRuntime();
        long lowest = Long.MAX_VALUE;
        for (int i = 0; i < readings; i++) {
            System.gc();
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            lowest = Math.min(lowest, runtime.totalMemory() - runtime.freeMemory());
        }
        return lowest / (1024.0 * 1024.0);
    }
}
