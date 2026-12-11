package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Monster;
import Exile.actors.MonsterPack;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.actors.SandSpitter;
import Exile.items.Rarity;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.ZoneScene;
import java.util.Locale;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.pointAt;

// The capture scenarios of spec 131-coast-drowned: the Drowned of The Coast (T:monstervarieties r1207,
// its own kind line) and the Coast's and the Tidal Island's Drowned packs (T:monsterpacks r3).
public final class Spec131CoastDrowned {
    private Spec131CoastDrowned() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("coast_drowned_stats", CoastDrownedStats::new);
        registry.register("coast_drowned_packs", CoastDrownedPacks::new);
    }

    // AC1 to AC4 from the tables and from monsters built at level 2, then AC5: a Coast Drowned and a Strand
    // Drowned standing still beside each other, the mouse on the Coast's, its plate at the top of the screen.
    static class CoastDrownedStats implements CaptureScenario {
        // Set up once the area's name banner is gone, so the plate stands alone at the top.
        private static final int SET_UP = Exile.ui.AreaBanner.LIFE_UPDATES + 20;
        private Monster coast;
        private Monster strand;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == SET_UP) {
                logKinds();
                logLevelTwo();
                logHits();
                logRolls();
                coast = new Monster(player.getFeetX() + 300, player.getFeetY(), 131, 2, Monster.COAST_KIND);
                strand = new Monster(player.getFeetX() + 300, player.getFeetY() + 200, 132, 1);
                for (Monster monster : new Monster[]{coast, strand}) {
                    monster.setNoticeRange(0);
                    zone.prepare(monster);
                    monster.face(Engine.Facing.LEFT);
                    zone.getInstance().addMonsterNow(monster);
                }
                pointAt(game, zone, coast);
            } else if (updatesInZone == SET_UP + 10) {
                FrameCapture.request("coast_drowned_plate");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note("AC5: mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + " (on the upper of the two Drowned on the right), hovered monster is the Coast Drowned = "
                        + (hovered == coast) + ", the Strand Drowned = " + (hovered == strand)
                        + ", the plate shows its getName() \"" + (hovered == null ? "-" : hovered.getName()) + "\"");
                FrameCapture.note(String.format(Locale.ROOT, "AC5: Strand Drowned %.0f px from the Coast Drowned "
                                + "(limit 150-300), on open ground: Coast %b, Strand %b",
                        Math.hypot(strand.getFeetX() - coast.getFeetX(), strand.getFeetY() - coast.getFeetY()),
                        zone.isOpenGround(coast.getFeetX(), coast.getFeetY()),
                        zone.isOpenGround(strand.getFeetX(), strand.getFeetY())));
                for (Monster monster : new Monster[]{coast, strand}) {
                    // Where its feet are on the screenshot (1920 x 1080), to tie the plate to it by eye.
                    FrameCapture.note(String.format(Locale.ROOT, "AC5: %s level %d: getName() \"%s\", kind key \"%s\", "
                                    + "variety %s, maximum life %.0f, state %s, feet on screen at %d,%d",
                            monster == coast ? "Coast" : "Strand", monster.getLevel(), monster.getName(),
                            monster.getKind().name(), monster.getKind().variety(), monster.getMaximumLife(),
                            monster.getState(), zone.getCamera().toScreenX(monster.getFeetX()),
                            zone.getCamera().toScreenY(monster.getFeetY())));
                }
                FrameCapture.note("AC5: Coast Drowned: " + describe(coast, player));
            } else if (updatesInZone == SET_UP + 12) {
                zone.getInstance().removeMonsterNow(coast);
                zone.getInstance().removeMonsterNow(strand);
                game.stop();
            }
        }

        // AC1: both Drowned kind lines as parsed from monster_stats.txt.
        private void logKinds() {
            for (String key : new String[]{Monster.COAST_KIND, Monster.KIND}) {
                MonsterStats.Kind kind = MonsterStats.of(key, 1, Rarity.NORMAL).kind();
                FrameCapture.note(String.format(Locale.ROOT, "AC1: kind \"%s\": variety %s, name \"%s\", life %.0f, "
                                + "damage %.0f, experience %.0f, attack %d, movement %.0f, reach %.0f, type %s, "
                                + "spread %.0f, accuracy %.0f, armour %.0f, evasion %.0f",
                        kind.name(), kind.variety(), kind.shownName(), kind.lifePercent(), kind.damagePercent(),
                        kind.experiencePercent(), kind.attackTime(), kind.movementSpeed(), kind.attackDistance(),
                        kind.type(), kind.damageSpread(), kind.accuracy(), kind.armour(), kind.evasion()));
            }
        }

        // AC2: the Coast kind at level 2 per rarity, before modifiers.
        private void logLevelTwo() {
            for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                MonsterStats stats = MonsterStats.of(Monster.COAST_KIND, 2, rarity);
                FrameCapture.note(String.format(Locale.ROOT, "AC2: Coast level 2 %s: maximum life %.0f, experience "
                                + "%.0f, attack time %.1f ms = %d updates, accuracy %.0f, armour %.0f",
                        rarity, stats.maximumLife(), stats.experience(), stats.attackTimeMillis(),
                        stats.attackTimeUpdates(), stats.accuracy(), stats.armour()));
            }
        }

        // AC3: the hit ranges at level 2, and the Strand's base hit.
        private void logHits() {
            for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                MonsterStats stats = MonsterStats.of(Monster.COAST_KIND, 2, rarity);
                FrameCapture.note(String.format(Locale.ROOT, "AC3: Coast level 2 %s: base hit %.2f, range before "
                                + "rarity %.2f-%.2f, damage factor %.3f, range after rarity %.2f-%.2f",
                        rarity, stats.baseHit(), stats.minHit(), stats.maxHit(), stats.damageFactor(),
                        stats.minHitAfterRarity(), stats.maxHitAfterRarity()));
            }
            double coastHit = MonsterStats.of(Monster.COAST_KIND, 2, Rarity.NORMAL).baseHit();
            double strandHit = MonsterStats.of(Monster.KIND, 2, Rarity.NORMAL).baseHit();
            FrameCapture.note(String.format(Locale.ROOT, "AC3: Strand Drowned level 2 base hit %.2f; ratio Coast / "
                    + "Strand %.4f (limit 1.99-2.01)", strandHit, coastHit / strandHit));
        }

        // AC4: 200 hits of a normal level 2 Coast Drowned made by the kind constructor.
        private void logRolls() {
            Monster roller = new Monster(0, 0, 2024, 2, Monster.COAST_KIND);
            double smallest = Double.MAX_VALUE;
            double largest = 0;
            double total = 0;
            for (int i = 0; i < 200; i++) {
                double hit = roller.rollHit().physical();
                smallest = Math.min(smallest, hit);
                largest = Math.max(largest, hit);
                total += hit;
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC4: 200 rolled hits of a normal level 2 Coast Drowned "
                            + "(kind \"%s\"): smallest %.1f (limit >= 7.0), largest %.1f (limit <= 13.0), mean %.3f "
                            + "(limit 9.4-10.6)", roller.getKind().name(), smallest, largest, total / 200));
        }
    }

    // AC6 and AC7: instances of The Coast (5), The Tidal Island (1) and The Twilight Strand (5) built on the
    // Strand's map, one an update, every pack logged, then the counts.
    static class CoastDrownedPacks implements CaptureScenario {
        private static final long[] SEEDS = {13101, 13102, 13103, 13104, 13105};
        // Counts over the Coast's five instances.
        private int coastPacks;
        private int coastOthers;
        private int coastSpitters;
        private int coastBadSizes;
        private int coastFull;
        private int coastThrees;
        private int coastFours;
        // Over the Tidal Island's instance.
        private int islandOthers;
        private int islandBadSizes;
        private boolean islandNormalLogged;
        // Over the Strand's five instances.
        private int strandPacks;
        private int strandSpitterPacks;
        private int strandOthers;
        private int strandBadSizes;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < 30) {
                return;
            }
            int step = updatesInZone - 30;
            String map = zone.getInstance().getArea().getMapName();
            if (step < 5) {
                build(game, "1_1_2", map, SEEDS[step]);
            } else if (step == 5) {
                build(game, "1_1_2a", map, SEEDS[0]);
            } else if (step < 11) {
                build(game, "1_1_1", map, SEEDS[step - 6]);
            } else if (step == 11) {
                logCounts();
                // The scenario's last frame (nothing to see: the instances are only counted).
                FrameCapture.request("coast_drowned_packs");
            } else if (step == 12) {
                game.stop();
            }
        }

        private void build(ExileGame game, String areaId, String map, long seed) {
            AreaDefinition area = game.getAct1().get(areaId).withMap(map);
            AreaInstance instance = new AreaInstance(area, seed);
            FrameCapture.note(String.format(Locale.ROOT, "instance %s \"%s\" level %d, map %s, seed %d: %d packs",
                    areaId, area.getName(), area.getLevel(), map, seed, instance.getPacks().size()));
            for (MonsterPack pack : instance.getPacks()) {
                logPack(areaId, area.getLevel(), pack);
            }
        }

        private void logPack(String areaId, int level, MonsterPack pack) {
            StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "pack %s: %s, planned %d, placed %d:",
                    areaId, pack.kind(), pack.plannedSize(), pack.members().size()));
            boolean spitters = false;
            int others = 0;
            for (Monster monster : pack.members()) {
                line.append(" [").append(monster.getKind().name()).append(' ').append(monster.getKind().variety())
                        .append(" L").append(monster.getLevel()).append(' ').append(monster.getRarity()).append(']');
                String kind = monster.getKind().name();
                boolean spitter = kind.equals(SandSpitter.KIND);
                spitters |= spitter;
                // The Strand: its Drowned or Sand Spitters; the Coast and the Island: the Coast's Drowned only.
                boolean expected = areaId.equals("1_1_1") ? kind.equals(Monster.KIND) || spitter
                        : kind.equals(Monster.COAST_KIND);
                if (!expected || monster.getLevel() != level) {
                    others++;
                }
            }
            FrameCapture.note(line.toString());
            boolean rareLed = pack.kind() == MonsterPack.Kind.RARE_LED;
            int planned = pack.plannedSize();
            switch (areaId) {
                case "1_1_2" -> {
                    coastPacks++;
                    coastOthers += others;
                    coastSpitters += spitters ? 1 : 0;
                    coastBadSizes += coastSizeOk(planned, rareLed) ? 0 : 1;
                    coastFull += planned == pack.members().size() ? 1 : 0;
                    if (pack.kind() == MonsterPack.Kind.NORMAL) {
                        coastThrees += planned == 3 ? 1 : 0;
                        coastFours += planned == 4 ? 1 : 0;
                    }
                }
                case "1_1_2a" -> {
                    islandOthers += others + (spitters ? 1 : 0);
                    islandBadSizes += coastSizeOk(planned, rareLed) ? 0 : 1;
                    if (!islandNormalLogged && pack.kind() == MonsterPack.Kind.NORMAL && !pack.members().isEmpty()) {
                        islandNormalLogged = true;
                        Monster normal = pack.members().get(0);
                        FrameCapture.note(String.format(Locale.ROOT, "AC7: a normal Tidal Island Drowned: maximum "
                                        + "life %.0f, base hit %.2f (range %.2f-%.2f)", normal.getMaximumLife(),
                                (normal.getMinDamage() + normal.getMaxDamage()) / 2, normal.getMinDamage(),
                                normal.getMaxDamage()));
                    }
                }
                default -> {
                    strandPacks++;
                    strandSpitterPacks += spitters ? 1 : 0;
                    strandOthers += others;
                    int base = planned - (rareLed ? 1 : 0);
                    strandBadSizes += base >= 1 && base <= 3 ? 0 : 1;
                }
            }
        }

        // Normal and magic packs 3 or 4, rare-led 4 or 5.
        private static boolean coastSizeOk(int planned, boolean rareLed) {
            int base = planned - (rareLed ? 1 : 0);
            return base == 3 || base == 4;
        }

        private void logCounts() {
            FrameCapture.note(String.format(Locale.ROOT, "AC6: The Coast, 5 instances: %d packs; members not "
                            + "\"Drowned of the Coast\" of level 2: %d; Sand Spitter packs: %d; planned sizes outside "
                            + "3-4 (rare-led 4-5): %d; normal packs of 3: %d, of 4: %d; placed = planned: %d of %d "
                            + "(%.1f%%, limit >= 90%%)", coastPacks, coastOthers, coastSpitters, coastBadSizes,
                    coastThrees, coastFours, coastFull, coastPacks, 100.0 * coastFull / Math.max(1, coastPacks)));
            FrameCapture.note(String.format(Locale.ROOT, "AC7: The Tidal Island: members not \"Drowned of the "
                    + "Coast\" of level 3 or Sand Spitters: %d; planned sizes outside 3-4 (rare-led 4-5): %d",
                    islandOthers, islandBadSizes));
            FrameCapture.note(String.format(Locale.ROOT, "AC7: The Twilight Strand, 5 instances: %d packs; Drowned "
                            + "not of the \"Drowned\" kind or of another level: %d; planned sizes outside 1-3 (rare-led "
                            + "2-4): %d; Sand Spitter packs %d = %.1f%% (limit 15-50%%)", strandPacks, strandOthers,
                    strandBadSizes, strandSpitterPacks, 100.0 * strandSpitterPacks / Math.max(1, strandPacks)));
        }
    }
}
