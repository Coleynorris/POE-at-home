package scenarios;

import Exile.actors.ActorSprite;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.Ground;
import Exile.actors.Hillock;
import Exile.world.InstanceCache;
import Exile.actors.Monster;
import Exile.world.PathFinder;
import Exile.actors.Player;
import Exile.world.Terrain;
import Exile.world.ZoneMap;
import Exile.world.ZoneObjects;
import Exile.world.ZoneResources;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec004CooldownClass.CooldownInGame;
import scenarios.SpecMisc.ZoneStart;
import static scenarios.ScenarioSupport.describe;

// The capture scenarios of spec 006-free-zone-resources:
// A zone's sprite sheets and ground pictures are freed when its instance leaves the cache.
public final class Spec006FreeZoneResources {
    private Spec006FreeZoneResources() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("free_zone_resources", Spec006FreeZoneResources::olderThenFreeZoneResources);
    }

    // A zone's sprite sheets and map data are let go when its instance leaves the cache.
    // The game uses this scenario's cache, whose clock is moved by hand.
    // Warm-up: the game starts in the Strand as usual (so the HUD, tree and minimap pictures,
    // loaded once per game, are in memory for every heap reading); it is left for a black
    // screen and dropped by expiry. Then, out of every zone:
    // - before: counts and heap;
    // - expiry: enter the Strand, 60 updates, inside; leave, clock +10 min, the cache's own
    //   check (contains) drops it: after;
    // - overflow: six copies of the Strand under other ids built and left one minute apart;
    //   the sixth pushes out the first; the five others then expire;
    // - shared map: two ids on the same map, left five minutes apart; the first expires
    //   alone (counts unchanged), then the second (counts back to before);
    // - reload: enter the Strand again; at update 10, with the player in it, the clock jumps
    //   20 minutes and six more copies come and go (their overflow and expiry don't touch
    //   it); at update 30 the counts, the shot and reload ok;
    // - Hillock: his sword sheets, loading while his instance is dropped, go too;
    // - frame time: two more entries, the second after a drop with release off (AC7).
    static class FreeZoneResources implements CaptureScenario {
        private static final long MINUTE = 60 * 1000;
        private static final int HEAP_READINGS = 5;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private int phase;
        private AreaDefinition strand;
        private int[] before;
        private int[] inside;
        private double heapBefore;
        private java.lang.ref.WeakReference<AreaInstance> firstInstance;
        private int exceptions;
        private Player player;
        // Hillock's sword loader test (phases 4 and 5).
        private static final String SWORD_IDLE = "poe/hillock/hillock_idle_sword";
        private java.awt.Color hillockLight;
        private Thread loader;
        private int hillockWait;
        private int mostSheetsAfterDrop;
        // Frame time of updates 1-60 of the Strand's entries (see timedEntryDone): entered
        // after a drop that let everything go (this build), or after one that let nothing go
        // (release off: the game before this feature).
        private double timedMillis;
        private int timedFrames;
        private boolean timedReleaseOff;
        private final java.util.List<Double> afterRelease = new java.util.ArrayList<>();
        private final java.util.List<Double> nothingReleased = new java.util.ArrayList<>();

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            try {
                step(game, updatesInZone);
            } catch (RuntimeException e) {
                exceptions++;
                ZoneResources.setReleasing(true);
                FrameCapture.note("phase " + phase + " threw " + e);
                game.stop();
            }
        }

        private void step(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            switch (phase) {
                case 0 -> {
                    if (zone == null) {
                        return;
                    }
                    player = game.getPlayer();
                    if (updatesInZone == 50) {
                        showNearestMonster(zone, "warm-up");
                    } else if (updatesInZone == 60) {
                        // The first instance (the one the older scenarios played in), to compare
                        // with free_zone_resources.png (the same zone built again after the drop).
                        strand = zone.getInstance().getArea();
                        FrameCapture.request("free_zone_resources_first");
                        FrameCapture.note("warm-up (the game's first instance of " + strand.getName()
                                + ", 60 updates into this part): shot free_zone_resources_first, FPS shown " + game.getFps()
                                + ", monsters left " + zone.getInstance().countLivingMonsters()
                                + ", loaded counts " + describe(ZoneResources.counts()));
                    } else if (updatesInZone == 62) {
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        FrameCapture.note("warm-up: left, clock +10 min, dropped = " + !cache.contains(strand)
                                + ", loaded counts " + describe(ZoneResources.counts()));
                        phase = 1;
                    }
                }
                case 1 -> {
                    before = ZoneResources.counts();
                    heapBefore = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                    FrameCapture.note("before (no zone built, player's sheets loaded = " + playerSheetsLoaded(game)
                            + "): loaded counts " + describe(before));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "before heap MB = %.1f (used heap after System.gc(), lowest of %d readings 100 ms apart)",
                            heapBefore, HEAP_READINGS));
                    game.travelTo(strand.getId());
                    phase = 2;
                }
                case 2 -> {
                    // Entered after the warm-up instance was dropped and let go: timed for AC7.
                    if (zone != null && updatesInZone >= 1 && updatesInZone <= 60) {
                        timedMillis += game.getLastFrameMillis();
                        timedFrames++;
                    }
                    if (zone != null && updatesInZone == 60) {
                        afterRelease.add(timedMillis / timedFrames);
                        FrameCapture.note(String.format(java.util.Locale.ROOT, "frame time, entry after a drop"
                                + " that let everything go (this build): average over updates 1-60 = %.2f ms",
                                timedMillis / timedFrames));
                        timedMillis = 0;
                        timedFrames = 0;
                        inside = ZoneResources.counts();
                        double heapInside = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                        firstInstance = new java.lang.ref.WeakReference<>(zone.getInstance());
                        FrameCapture.note("inside (" + strand.getName() + " built and drawn for 60 updates, "
                                + zone.getInstance().getMonsters().size() + " monsters): loaded counts "
                                + describe(inside));
                        FrameCapture.note(String.format(java.util.Locale.ROOT, "inside heap MB = %.1f", heapInside));
                        check("inside > before in sheets, terrain, objects, pathfinders and maps", true, allAbove(inside, before));
                        zone = null;
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        boolean dropped = !cache.contains(strand);
                        int[] after = ZoneResources.counts();
                        double heapAfter = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                        FrameCapture.note("expiry: left, clock +10 min, cache.contains (removeExpired): dropped = " + dropped);
                        FrameCapture.note("after: loaded counts " + describe(after));
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "after heap MB = %.1f (%+.1f%% from before; inside - before = %+.1f MB)",
                                heapAfter, 100 * (heapAfter - heapBefore) / heapBefore, heapInside - heapBefore));
                        check("after = before (every count)", java.util.Arrays.toString(before), java.util.Arrays.toString(after));
                        check("after heap within 5% of before", true, Math.abs(heapAfter - heapBefore) <= 0.05 * heapBefore);
                        check("inside heap > before heap", true, heapInside > heapBefore);
                        FrameCapture.note("player's sheets still loaded after the drop = " + playerSheetsLoaded(game));
                        overflow();
                        sharedMap();
                        game.travelTo(strand.getId());
                        phase = 3;
                    }
                }
                case 3 -> {
                    if (zone == null) {
                        return;
                    }
                    if (updatesInZone == 10) {
                        playerZoneUntouched(zone);
                    } else if (updatesInZone == 20) {
                        showNearestMonster(zone, "reload");
                    } else if (updatesInZone == 30) {
                        AreaInstance instance = zone.getInstance();
                        int[] counts = ZoneResources.counts();
                        boolean same = firstInstance.get() == instance;
                        boolean countsAsInside = java.util.Arrays.equals(counts, inside);
                        FrameCapture.request("free_zone_resources");
                        FrameCapture.note("reload (" + strand.getName() + " entered again, 30 updates, "
                                + instance.getMonsters().size() + " monsters): shot free_zone_resources, FPS shown "
                                + game.getFps() + ", monsters left " + instance.countLivingMonsters()
                                + ", loaded counts " + describe(counts));
                        FrameCapture.note("same instance = " + same + ", counts equal inside = " + countsAsInside
                                + ", exceptions = " + exceptions);
                        FrameCapture.note("reload ok = " + (exceptions == 0 && !same && countsAsInside));
                    } else if (updatesInZone == 32) {
                        startHillockChase(zone);
                        phase = 4;
                    }
                }
                case 4 -> {
                    // Waits for Hillock to notice the player and start loading his sword sheets,
                    // then drops the instance at once, with the loader most likely still running.
                    Thread running = findLoader();
                    boolean swordLoaded = ActorSprite.isLoaded(ActorSprite.sheetKey(SWORD_IDLE, hillockLight));
                    hillockWait++;
                    if (zone != null && (running != null || swordLoaded || hillockWait > 300)) {
                        loader = running;
                        FrameCapture.note("hillock: chasing after " + hillockWait + " updates, sword loader running = "
                                + (running != null) + ", loaded counts " + describe(ZoneResources.counts()));
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        boolean dropped = !cache.contains(strand);
                        FrameCapture.note("hillock: left, clock +10 min, dropped = " + dropped
                                + ", sword loader still running at the drop = " + (loader != null && loader.isAlive())
                                + ", loaded counts " + describe(ZoneResources.counts()));
                        hillockWait = 0;
                        phase = 5;
                    }
                }
                case 5 -> {
                    // Out of every zone: once the loader has ended, what it loaded after the
                    // drop must be gone too.
                    hillockWait++;
                    int[] seen = ZoneResources.counts();
                    mostSheetsAfterDrop = Math.max(mostSheetsAfterDrop, seen[0] + seen[1]);
                    if ((loader == null || !loader.isAlive()) || hillockWait > 600) {
                        int[] counts = ZoneResources.counts();
                        FrameCapture.note("hillock: while the loader ran after the drop, up to " + mostSheetsAfterDrop
                                + " sheets were loaded (its late sheets)");
                        FrameCapture.note("hillock: sword loader ended = " + (loader == null || !loader.isAlive())
                                + " (" + hillockWait + " updates after the drop), loaded counts " + describe(counts));
                        check("hillock: counts after the loader ended = before", java.util.Arrays.toString(before),
                                java.util.Arrays.toString(counts));
                        // The frame-time entries: this drop let everything go, so the first
                        // is again an entry after a release.
                        game.travelTo(strand.getId());
                        phase = 6;
                    }
                }
                case 6 -> {
                    if (zone == null) {
                        return;
                    }
                    if (updatesInZone >= 1 && updatesInZone <= 60) {
                        timedMillis += game.getLastFrameMillis();
                        timedFrames++;
                    }
                    if (updatesInZone == 60) {
                        timedEntryDone(game);
                    }
                }
                default -> {
                }
            }
        }

        // AC3, second run: six areas (copies of the Strand under other ids) left one minute
        // apart; entering the sixth pushes out the oldest.
        private void overflow() {
            java.util.List<AreaDefinition> copies = copies("overflow", 6);
            for (int i = 0; i < copies.size(); i++) {
                build(copies.get(i));
                if (i == copies.size() - 2) {
                    FrameCapture.note("overflow: five copies built and left, cache size " + cache.size()
                            + ": loaded counts " + describe(ZoneResources.counts()));
                }
            }
            boolean dropped = !cache.contains(copies.get(0));
            FrameCapture.note("overflow: sixth copy entered, cache size " + cache.size() + " (max "
                    + InstanceCache.MAX_INSTANCES + "), oldest copy dropped = " + dropped
                    + ", loaded counts " + describe(ZoneResources.counts())
                    + " (the five others share its map and sheets: kept)");
            now[0] += 10 * MINUTE;
            boolean rest = true;
            for (AreaDefinition copy : copies) {
                rest &= !cache.contains(copy);
            }
            int[] after = ZoneResources.counts();
            FrameCapture.note("overflow: clock +10 min, the five others dropped = " + rest
                    + ", loaded counts " + describe(after));
            check("overflow: after = before", java.util.Arrays.toString(before), java.util.Arrays.toString(after));
        }

        // AC4: two instances on the same map file; the first dropped alone keeps everything.
        private void sharedMap() {
            java.util.List<AreaDefinition> two = copies("shared", 2);
            build(two.get(0));
            now[0] += 5 * MINUTE;
            build(two.get(1));
            int[] both = ZoneResources.counts();
            FrameCapture.note("shared map: " + two.get(0).getId() + " and " + two.get(1).getId() + " (both map "
                    + strand.getMapName() + ") built and left 5 min apart: loaded counts " + describe(both));
            check("shared map: both built = inside", java.util.Arrays.toString(inside), java.util.Arrays.toString(both));
            now[0] += 5 * MINUTE;
            boolean firstDropped = !cache.contains(two.get(0));
            boolean secondKept = cache.contains(two.get(1));
            int[] one = ZoneResources.counts();
            FrameCapture.note("shared map: clock +5 min, first dropped = " + firstDropped + ", second kept = " + secondKept
                    + ", loaded counts " + describe(one));
            check("shared map: first dropped, counts unchanged from inside", java.util.Arrays.toString(inside),
                    java.util.Arrays.toString(one));
            now[0] += 5 * MINUTE;
            boolean secondDropped = !cache.contains(two.get(1));
            int[] none = ZoneResources.counts();
            FrameCapture.note("shared map: clock +5 min, second dropped = " + secondDropped
                    + ", loaded counts " + describe(none));
            check("shared map: second dropped, counts = before", java.util.Arrays.toString(before),
                    java.util.Arrays.toString(none));
        }

        // AC5: with the player in the Strand, the clock jumps far ahead and six copies come
        // and go (overflow, then expiry). The player's instance stays, with all it loaded.
        private void playerZoneUntouched(ZoneScene zone) {
            AreaInstance current = zone.getInstance();
            int[] counts = ZoneResources.counts();
            // Its sheets loaded so far (Hillock's sword set only loads during his fight).
            java.util.List<String> loaded = new java.util.ArrayList<>();
            for (String key : current.getSheetKeys()) {
                if (ActorSprite.isLoaded(key)) {
                    loaded.add(key);
                }
            }
            now[0] += 20 * MINUTE;
            java.util.List<AreaDefinition> copies = copies("while_inside", 6);
            for (AreaDefinition copy : copies) {
                build(copy);
            }
            now[0] += 10 * MINUTE;
            boolean copiesGone = true;
            for (AreaDefinition copy : copies) {
                copiesGone &= !cache.contains(copy);
            }
            boolean kept = cache.contains(strand) && cache.enter(strand) == current;
            boolean sheets = !loaded.isEmpty();
            for (String key : loaded) {
                sheets &= ActorSprite.isLoaded(key);
            }
            boolean sameCounts = java.util.Arrays.equals(counts, ZoneResources.counts());
            FrameCapture.note("while in " + strand.getName() + ": clock +30 min, six copies built, left and dropped = "
                    + copiesGone + "; current instance kept = " + kept + ", its " + loaded.size()
                    + " loaded sheets still loaded = " + sheets + ", counts unchanged = " + sameCounts
                    + ", player's sheets loaded = " + playerSheetsLoaded(zone.getPlayer()));
            FrameCapture.note("player zone untouched = " + (copiesGone && kept && sheets && sameCounts));
        }

        // Monsters stand at least 900 px from the spawn: the nearest normal one of the
        // instance is moved 250 px right of the player (idle), so the shot shows its sprite
        // (in the reloaded instance: loaded again after the drop).
        private void showNearestMonster(ZoneScene zone, String when) {
            Player player = zone.getPlayer();
            Monster nearest = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isUnique() && (nearest == null
                        || Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY())
                        < Math.hypot(nearest.getFeetX() - player.getFeetX(), nearest.getFeetY() - player.getFeetY()))) {
                    nearest = monster;
                }
            }
            if (nearest != null) {
                nearest.setNoticeRange(0);
                nearest.placeAt(player.getFeetX() + 250, player.getFeetY());
                nearest.face(Engine.Facing.LEFT);
                FrameCapture.note(when + ": one of the instance's own monsters (" + nearest.getName()
                        + ") moved 250 px right of the player for the shot");
            }
        }

        // The player is put 300 px from Hillock (he notices within 600), so his chase starts
        // and with it the background loader of his sword sheets.
        private void startHillockChase(ZoneScene zone) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock hillock) {
                    hillockLight = hillock.getLight();
                    zone.getPlayer().placeAt(hillock.getFeetX() - 300, hillock.getFeetY());
                    FrameCapture.note("hillock: player put 300 px left of Hillock (sword sheets loaded = "
                            + ActorSprite.isLoaded(ActorSprite.sheetKey(SWORD_IDLE, hillockLight)) + ")");
                    return;
                }
            }
            FrameCapture.note("hillock: no Hillock in the instance  <-- WRONG");
        }

        // Hillock's sword loader thread, if it is running.
        private static Thread findLoader() {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.getName().equals(Hillock.LOADER_NAME) && thread.isAlive()) {
                    return thread;
                }
            }
            return null;
        }

        // AC7's frame-time clause, measured in this run. The feature adds no work to a frame
        // (it only runs when the cache drops an instance); what it changes is that entering a
        // dropped zone again loads and paints everything anew, where before the old pictures
        // were still in memory. So the Strand's entries are timed like zone_start (updates
        // 1-60): phase 2's and phase 6's first, each made after a drop that let everything
        // go (this build); then, with release off, the instance is dropped letting nothing go
        // (the game before this feature) and the Strand entered and timed again. This build
        // may not be more than 1 ms slower. Release is back on for the last drop, which lets
        // everything go: counts back to before.
        private void timedEntryDone(ExileGame game) {
            double average = timedMillis / timedFrames;
            timedMillis = 0;
            timedFrames = 0;
            (timedReleaseOff ? nothingReleased : afterRelease).add(average);
            ZoneResources.setReleasing(timedReleaseOff);
            game.leaveToBlankScreen();
            now[0] += 10 * MINUTE;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "frame time, entry after a drop that let %s: average over updates 1-60 = %.2f ms;"
                            + " then left, clock +10 min, dropped = %b (release %s), loaded counts %s",
                    timedReleaseOff ? "nothing go (release off, as before this feature)" : "everything go (this build)",
                    average, !cache.contains(strand), timedReleaseOff ? "on again" : "off",
                    describe(ZoneResources.counts())));
            if (!timedReleaseOff) {
                timedReleaseOff = true;
                game.travelTo(strand.getId());
                return;
            }
            double beforeMillis = mean(nothingReleased);
            double afterMillis = mean(afterRelease);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "zone_start frame time, measured in this run: before (entry after a drop that let nothing go,"
                            + " as before this feature) = %.2f ms %s, after (entries after a drop that let everything"
                            + " go, this build) = %.2f ms %s, difference %+.2f ms, limit +1 ms -> %s;"
                            + " zone_start part of this run: %.2f ms",
                    beforeMillis, list(nothingReleased), afterMillis, list(afterRelease), afterMillis - beforeMillis,
                    afterMillis - beforeMillis <= 1 ? "ok" : "WRONG", ZoneStart.lastAverageMillis));
            check("after the frame-time entries, counts = before", java.util.Arrays.toString(before),
                    java.util.Arrays.toString(ZoneResources.counts()));
            phase = 7;
            game.stop();
        }

        private static double mean(java.util.List<Double> values) {
            double sum = 0;
            for (double value : values) {
                sum += value;
            }
            return sum / values.size();
        }

        private static String list(java.util.List<Double> values) {
            java.util.List<String> shown = new java.util.ArrayList<>();
            for (double value : values) {
                shown.add(String.format(java.util.Locale.ROOT, "%.2f", value));
            }
            return shown.toString();
        }

        // The counts line, with the player's loaded sheets apart from the zone's.
        private String describe(int[] counts) {
            return ZoneResources.describe(counts, ZoneResources.loadedSheetsOf(player));
        }

        // Builds an instance as entering a zone does (ZoneScene.load: map, ground, objects,
        // path grid), then leaves it, a minute later on the clock.
        private void build(AreaDefinition area) {
            AreaInstance instance = cache.enter(area);
            ZoneMap map = instance.getMap();
            Terrain terrain = Terrain.load(map);
            PathFinder.load(map, new Ground(terrain, ZoneObjects.load(map)));
            cache.leave(instance);
            now[0] += MINUTE;
        }

        private java.util.List<AreaDefinition> copies(String name, int count) {
            java.util.List<AreaDefinition> copies = new java.util.ArrayList<>();
            for (int i = 1; i <= count; i++) {
                copies.add(new AreaDefinition(strand.getId() + "_" + name + i, strand.getName() + " (" + name + " " + i + ")",
                        strand.getLevel(), false, false, java.util.List.of(), strand.getMapName()));
            }
            return copies;
        }

        private static boolean allAbove(int[] a, int[] b) {
            // Sheets (plain + tinted) and each of the four map caches.
            boolean above = a[0] + a[1] > b[0] + b[1];
            for (int i = 2; i < a.length; i++) {
                above &= a[i] > b[i];
            }
            return above;
        }

        private static boolean playerSheetsLoaded(ExileGame game) {
            return playerSheetsLoaded(game.getPlayer());
        }

        private static boolean playerSheetsLoaded(Player player) {
            boolean loaded = true;
            for (String key : player.getSheetKeys()) {
                loaded &= ActorSprite.isLoaded(key);
            }
            return loaded;
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }

    // The older scenarios first (safe_changes, zone_start, monster_packs, cooldown_in_game:
    // their notes show they still run, and zone_start logs its frame time), then
    // free_zone_resources, all in one run on free_zone_resources' fake-clock cache (its clock
    // only moves in its own part, so the older ones play as with the normal cache).
    static CaptureScenario olderThenFreeZoneResources() {
        FreeZoneResources free = new FreeZoneResources();
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game",
                "free_zone_resources"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new, () -> free),
                free.makeInstanceCache());
    }
}
