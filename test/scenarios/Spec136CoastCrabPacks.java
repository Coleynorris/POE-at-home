package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.CoastCrab;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterPack;
import Exile.actors.Player;
import Exile.actors.SandSpitter;
import Exile.actors.SavageCrab;
import Exile.items.Rarity;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import static scenarios.ScenarioSupport.pointAt;

// The capture scenario of spec 136-coast-crab-packs: The Coast's and The Tidal Island's crab packs
// (T:monsterpacks r2 Act1-CoastCrabs, entries T:monsterpackentries r4990-r4995, the large Savage Crab r4621 as its
// extra) beside their Drowned packs (r3), built on The Twilight Strand's map, and the Strand's packs unchanged.
public final class Spec136CoastCrabPacks {
    private static final String CRAB_PACK = "Act1-CoastCrabs";
    private static final String DROWNED_PACK = "Act1-ZombieDrowned";
    private static final String LARGE = SavageCrab.Size.LARGE.kind();
    // The entries' kind keys, in the order of T:monsterpackentries r4990-r4995.
    private static final String[] ENTRY_KINDS = {SavageCrab.Size.SMALL.kind(), SavageCrab.Size.MEDIUM.kind(),
            CoastCrab.Crab.KELP.kind(), CoastCrab.Crab.SHORE.kind(), CoastCrab.Crab.COCONUT.kind(),
            CoastCrab.Crab.SPIDER.kind()};

    private Spec136CoastCrabPacks() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("coast_crab_packs", CoastCrabPacks::new);
    }

    // AC1 to AC7 from built instances, one an update; then AC8: a crab pack with its large crab shown on the Strand.
    static class CoastCrabPacks implements CaptureScenario {
        private static final int START = 30;
        private static final long[] COAST_SEEDS = {13601, 13602, 13603, 13604, 13605, 13606, 13607, 13608, 13609,
                13610};
        private static final long[] ISLAND_SEEDS = {13621, 13622, 13623, 13624, 13625};
        private static final long[] STRAND_SEEDS = {13631, 13632, 13633, 13634, 13635};
        private static final int BUILDS = COAST_SEEDS.length + ISLAND_SEEDS.length + STRAND_SEEDS.length;
        // AC8 is set up once the area's name banner is gone, so the plate stands alone at the top.
        private static final int SET_UP = Math.max(START + BUILDS + 2, Exile.ui.AreaBanner.LIFE_UPDATES + 20);

        private final Counts coast = new Counts();
        private final Counts island = new Counts();
        private final Counts strand = new Counts();
        // The Coast's crab packs with their large crab and at least 3 members placed, for AC8.
        private final List<MonsterPack> showable = new ArrayList<>();
        private List<Monster> shown = List.of();
        private Monster large;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < START) {
                return;
            }
            int step = updatesInZone - START;
            String map = zone.getInstance().getArea().getMapName();
            if (step < COAST_SEEDS.length) {
                build(game, "1_1_2", map, COAST_SEEDS[step], coast);
            } else if (step < COAST_SEEDS.length + ISLAND_SEEDS.length) {
                build(game, "1_1_2a", map, ISLAND_SEEDS[step - COAST_SEEDS.length], island);
            } else if (step < BUILDS) {
                build(game, "1_1_1", map, STRAND_SEEDS[step - COAST_SEEDS.length - ISLAND_SEEDS.length], strand);
            } else if (step == BUILDS) {
                logCoast();
                logIsland();
                logStrand();
                logTags();
            } else if (updatesInZone == SET_UP) {
                showPack(game, zone);
            } else if (updatesInZone == SET_UP + 10) {
                FrameCapture.request("coast_crab_pack");
                logShown(game, zone);
            } else if (updatesInZone == SET_UP + 12) {
                for (Monster monster : shown) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                game.stop();
            }
        }

        // What the packs of one area's instances hold.
        private static final class Counts {
            int instances;
            int packs;
            int crabPacks;
            int drownedPacks;
            int otherIds;
            int spitters;
            int levelMismatches;
            int drownedMismatches;
            int crabMismatches;
            int badSizes;
            int extraOne;
            int withExtra;
            int badExtras;
            int full;
            int magicCrabPacks;
            int rareCrabPacks;
            int rarityMismatches;
            int classMismatches;
            int extraNotLarge;
            int crabMembers;
            int extrasPlaced;
            final Map<String, Integer> kinds = new LinkedHashMap<>();
        }

        private void build(ExileGame game, String areaId, String map, long seed, Counts counts) {
            AreaDefinition area = game.getAct1().get(areaId).withMap(map);
            AreaInstance instance = new AreaInstance(area, seed);
            counts.instances++;
            FrameCapture.note(String.format(Locale.ROOT, "instance %s \"%s\" level %d, map %s, seed %d: %d packs",
                    areaId, area.getName(), area.getLevel(), map, seed, instance.getPacks().size()));
            for (MonsterPack pack : instance.getPacks()) {
                logPack(areaId, area.getLevel(), pack, counts);
            }
        }

        private void logPack(String areaId, int level, MonsterPack pack, Counts counts) {
            List<Monster> members = pack.members();
            StringBuilder line = new StringBuilder(String.format(Locale.ROOT,
                    "pack %s: id %s, %s, planned %d, extra %d, placed %d:", areaId, pack.id(), pack.kind(),
                    pack.plannedSize(), pack.extras(), members.size()));
            for (Monster monster : members) {
                line.append(" [").append(monster.getKind().name()).append(' ').append(monster.getRarity())
                        .append(" L").append(monster.getLevel()).append(']');
            }
            FrameCapture.note(line.toString());
            counts.packs++;
            boolean crabs = pack.id().equals(CRAB_PACK);
            counts.crabPacks += crabs ? 1 : 0;
            counts.drownedPacks += pack.id().equals(DROWNED_PACK) ? 1 : 0;
            boolean strandIds = pack.id().equals("Act1-ZombieDrownedStrand") || pack.id().equals("Act1-SandspitterStrand");
            boolean expectedId = areaId.equals("1_1_1") ? strandIds : crabs || pack.id().equals(DROWNED_PACK);
            counts.otherIds += expectedId ? 0 : 1;
            counts.withExtra += pack.extras() != 0 ? 1 : 0;
            counts.badExtras += pack.extras() == 0|| (crabs && pack.extras() == 1) ? 0 : 1;
            // Members past the rolled ones are the extras (placed last).
            int rolled = pack.plannedSize() - pack.extras();
            for (int i = 0; i < members.size(); i++) {
                Monster monster = members.get(i);
                String kind = monster.getKind().name();
                boolean crabKind = isCrab(kind);
                counts.spitters += kind.equals(SandSpitter.KIND) ? 1 : 0;
                counts.crabMembers += crabKind ? 1 : 0;
                counts.levelMismatches += monster.getLevel() == level ? 0 : 1;
                if (pack.id().equals(DROWNED_PACK)) {
                    counts.drownedMismatches += kind.equals(Monster.COAST_KIND) ? 0 : 1;
                }
                if (crabs) {
                    counts.crabMismatches += crabKind ? 0 : 1;
                    counts.classMismatches += classMatches(monster) ? 0 : 1;
                    if (i < rolled) {
                        counts.kinds.merge(kind, 1, Integer::sum);
                    } else {
                        counts.extrasPlaced++;
                        counts.extraNotLarge += kind.equals(LARGE) ? 0 : 1;
                    }
                }
            }
            if (!crabs) {
                return;
            }
            boolean rareLed = pack.kind() == MonsterPack.Kind.RARE_LED;
            int base = rolled;
            counts.badSizes += (rareLed ? base >= 3 && base <= 5 : base >= 2 && base <= 4) ? 0 : 1;
            counts.extraOne += pack.extras() == 1 ? 1 : 0;
            counts.full += members.size() == pack.plannedSize() ? 1 : 0;
            counts.magicCrabPacks += pack.kind() == MonsterPack.Kind.MAGIC ? 1 : 0;
            counts.rareCrabPacks += rareLed ? 1 : 0;
            counts.rarityMismatches += rarityMismatches(pack);
            if (areaId.equals("1_1_2") && pack.extras() == 1 && members.size() >= 3
                    && members.get(members.size() - 1).getKind().name().equals(LARGE)) {
                showable.add(pack);
            }
        }

        private static boolean isCrab(String kind) {
            return kind.equals(LARGE) || List.of(ENTRY_KINDS).contains(kind);
        }

        // A Savage size key is a SavageCrab of that size, a small crab's key a CoastCrab of that crab.
        private static boolean classMatches(Monster monster) {
            String kind = monster.getKind().name();
            if (monster instanceof SavageCrab crab) {
                return crab.getSize().kind().equals(kind);
            }
            return monster instanceof CoastCrab crab && crab.getCrab().kind().equals(kind);
        }

        // AC4: magic packs all MAGIC; rare-led: the first RARE with its own name and not the large crab, the rest
        // NORMAL; normal packs all NORMAL.
        private static int rarityMismatches(MonsterPack pack) {
            int mismatches = 0;
            List<Monster> members = pack.members();
            for (int i = 0; i < members.size(); i++) {
                Monster monster = members.get(i);
                Rarity expected = switch (pack.kind()) {
                    case MAGIC -> Rarity.MAGIC;
                    case RARE_LED -> i == 0 ? Rarity.RARE : Rarity.NORMAL;
                    case NORMAL -> Rarity.NORMAL;
                };
                boolean ok = monster.getRarity() == expected;
                if (pack.kind() == MonsterPack.Kind.RARE_LED && i == 0) {
                    ok &= !monster.getName().equals(monster.getTypeName()) && !monster.getKind().name().equals(LARGE);
                }
                mismatches += ok ? 0 : 1;
            }
            return mismatches;
        }

        private static double percent(int part, int whole) {
            return 100.0 * part / Math.max(1, whole);
        }

        private void logCoast() {
            Counts c = coast;
            FrameCapture.note(String.format(Locale.ROOT, "AC1: The Coast (1_1_2, level 2), %d instances: %d packs; "
                            + "Act1-CoastCrabs %d = %.1f%% (limit 38-62%%), Act1-ZombieDrowned %d, other pack ids %d; "
                            + "Sand Spitters %d (limit 0); members not of level 2: %d (limit 0); Drowned pack members "
                            + "not \"Drowned of the Coast\": %d (limit 0); crab pack members not a crab kind: %d (limit 0)",
                    c.instances, c.packs, c.crabPacks, percent(c.crabPacks, c.packs), c.drownedPacks, c.otherIds,
                    c.spitters, c.levelMismatches, c.drownedMismatches, c.crabMismatches));
            FrameCapture.note(String.format(Locale.ROOT, "AC2: Coast crab packs %d: planned minus extra outside 2-4 "
                            + "(rare-led 3-5): %d (limit 0); extras not 0 or 1: %d (limit 0); extra 1: %d = %.1f%% "
                            + "(limit 65-95%%); placed = planned: %d = %.1f%% (limit >= 85%%)", c.crabPacks, c.badSizes,
                    c.badExtras, c.extraOne, percent(c.extraOne, c.crabPacks), c.full, percent(c.full, c.crabPacks)));
            int rolled = 0;
            for (int count : c.kinds.values()) {
                rolled += count;
            }
            StringBuilder kinds = new StringBuilder();
            String[] limits = {"36-55%", "12-25%", "4-15%", "4-15%", "4-15%", "4-15%"};
            for (int i = 0; i < ENTRY_KINDS.length; i++) {
                int count = c.kinds.getOrDefault(ENTRY_KINDS[i], 0);
                kinds.append(String.format(Locale.ROOT, "%s %d = %.1f%% (limit %s); ", ENTRY_KINDS[i], count,
                        percent(count, rolled), limits[i]));
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC3: Coast crab members not the extra: %d; %s%s %d (limit 0); "
                            + "extras placed %d, not \"%s\": %d (limit 0); object class mismatches: %d (limit 0)",
                    rolled, kinds, LARGE, c.kinds.getOrDefault(LARGE, 0), c.extrasPlaced, LARGE, c.extraNotLarge,
                    c.classMismatches));
            FrameCapture.note(String.format(Locale.ROOT, "AC4: Coast crab packs: magic %d = %.1f%%, rare-led %d = %.1f%%, "
                            + "normal %d; rarity mismatches %d (limit 0)", c.magicCrabPacks,
                    percent(c.magicCrabPacks, c.crabPacks), c.rareCrabPacks, percent(c.rareCrabPacks, c.crabPacks),
                    c.crabPacks - c.magicCrabPacks - c.rareCrabPacks, c.rarityMismatches));
        }

        private void logIsland() {
            Counts c = island;
            FrameCapture.note(String.format(Locale.ROOT, "AC6: The Tidal Island (1_1_2a, level 3), %d instances: %d "
                            + "packs; Act1-CoastCrabs %d = %.1f%% (limit 50-83%%), Act1-ZombieDrowned %d, other pack ids "
                            + "%d; members not of level 3: %d (limit 0); Drowned pack members not \"Drowned of the "
                            + "Coast\": %d (limit 0); Sand Spitters %d (limit 0); crab members not a crab kind %d, "
                            + "rarity mismatches %d, class mismatches %d", c.instances, c.packs, c.crabPacks,
                    percent(c.crabPacks, c.packs), c.drownedPacks, c.otherIds, c.levelMismatches, c.drownedMismatches,
                    c.spitters, c.crabMismatches, c.rarityMismatches, c.classMismatches));
            Monster small = new SavageCrab(0, 0, 13626, 3, SavageCrab.Size.SMALL);
            Monster big = new SavageCrab(0, 0, 13627, 3, SavageCrab.Size.LARGE);
            FrameCapture.note(String.format(Locale.ROOT, "AC6: built normal level 3 crabs: %s %s maximum life %.0f "
                            + "(limit 17), %s %s maximum life %.0f (limit 37)", small.getKind().name(), small.getRarity(),
                    small.getMaximumLife(), big.getKind().name(), big.getRarity(), big.getMaximumLife()));
        }

        private void logStrand() {
            Counts c = strand;
            FrameCapture.note(String.format(Locale.ROOT, "AC7: The Twilight Strand (1_1_1, level 1), %d instances: %d "
                            + "packs; crab members %d (limit 0); packs not Act1-ZombieDrownedStrand or "
                            + "Act1-SandspitterStrand: %d (limit 0); packs with extra not 0: %d (limit 0); members not "
                            + "of level 1: %d", c.instances, c.packs, c.crabMembers, c.otherIds,
                    c.withExtra, c.levelMismatches));
        }

        // AC5: the three new tag lines, and the tags give() uses for built monsters.
        private void logTags() {
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                Set<String> tags = MonsterModifiers.tagsOf(size.kind());
                FrameCapture.note(String.format(Locale.ROOT, "AC5: MonsterModifiers.tagsOf(\"%s\"): %d tags %s",
                        size.kind(), tags.size(), new java.util.TreeSet<>(tags)));
            }
            int mismatches = 0;
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                SavageCrab crab = new SavageCrab(0, 0, 13640 + size.ordinal(), 2, size);
                Set<String> used = MonsterModifiers.tagsFor(crab);
                boolean same = used.equals(MonsterModifiers.tagsOf(size.kind()));
                mismatches += same ? 0 : 1;
                FrameCapture.note(String.format(Locale.ROOT, "AC5: built %s level %d %s (shown \"%s\"): tagsFor gives "
                                + "%d tags, equal to its line %b", crab.getKind().name(), crab.getLevel(),
                        crab.getRarity(), crab.getTypeName(), used.size(), same));
            }
            FrameCapture.note("AC5: Savage Crab tag mismatches: " + mismatches + " (limit 0); tagsOf(\"Savage Crab\") "
                    + "(the shown name) has " + MonsterModifiers.tagsOf("Savage Crab").size() + " tags");
            Set<String> drownedLine = MonsterModifiers.tagsOf(Monster.KIND);
            Monster strandDrowned = new Monster(0, 0, 13645, 1);
            Monster coastDrowned = new Monster(0, 0, 13646, 2, Monster.COAST_KIND);
            for (Monster drowned : new Monster[]{strandDrowned, coastDrowned}) {
                Set<String> used = MonsterModifiers.tagsFor(drowned);
                FrameCapture.note(String.format(Locale.ROOT, "AC5: built \"%s\" level %d: tagsFor gives %d tags, equal "
                                + "to the \"Drowned\" line (%d tags) %b", drowned.getKind().name(), drowned.getLevel(),
                        used.size(), drownedLine.size(), used.equals(drownedLine)));
            }
        }

        // AC8: the first Coast crab pack with its large crab whose members all fit on screen with the Marauder on open
        // sand 300-450 px from its centre; its members join the shown Strand instance at their own spots.
        private void showPack(ExileGame game, ZoneScene zone) {
            Player player = game.getPlayer();
            // Packs whose large crab stands clear of the others first (it may overlap a small one), the fuller first.
            List<MonsterPack> order = new ArrayList<>(showable);
            order.sort(java.util.Comparator.comparing((MonsterPack pack) -> !largeStandsClear(pack))
                    .thenComparing(pack -> -pack.members().size()));
            for (MonsterPack pack : order) {
                double[] spot = marauderSpot(zone, pack);
                if (spot == null) {
                    continue;
                }
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                player.placeAt(spot[0], spot[1]);
                shown = pack.members();
                for (Monster monster : shown) {
                    monster.setNoticeRange(0);
                    zone.getInstance().addMonsterNow(monster);
                }
                large = shown.get(shown.size() - 1);
                FrameCapture.note(String.format(Locale.ROOT, "AC8: shown pack %s %s, centre %.0f,%.0f, planned %d, "
                                + "extra %d, placed %d", pack.id(), pack.kind(), pack.centreX(), pack.centreY(),
                        pack.plannedSize(), pack.extras(), shown.size()));
                FrameCapture.note(String.format(Locale.ROOT, "AC8: the Marauder at %.0f,%.0f, %.0f px from the pack's "
                                + "centre (limit 300-450), on open ground %b", spot[0], spot[1],
                        Math.hypot(spot[0] - pack.centreX(), spot[1] - pack.centreY()),
                        zone.isOpenGround(spot[0], spot[1])));
                pointAt(game, zone, large);
                for (Monster monster : shown) {
                    FrameCapture.note(String.format(Locale.ROOT, "AC8: member %s %s \"%s\" at %.0f,%.0f, %.0f px from "
                                    + "the centre (limit 200)", monster.getKind().name(), monster.getRarity(),
                            monster.getName(), monster.getFeetX(), monster.getFeetY(),
                            Math.hypot(monster.getFeetX() - pack.centreX(), monster.getFeetY() - pack.centreY())));
                }
                return;
            }
            FrameCapture.note("AC8: no Coast crab pack with its large crab and room for the Marauder");
        }

        // True when the pack's large crab (its last member) is at least 85 px from each other member.
        private static boolean largeStandsClear(MonsterPack pack) {
            List<Monster> members = pack.members();
            Monster big = members.get(members.size() - 1);
            for (Monster other : members) {
                if (other != big && Math.hypot(other.getFeetX() - big.getFeetX(), other.getFeetY() - big.getFeetY()) < 85) {
                    return false;
                }
            }
            return true;
        }

        // An open spot 350 px from the pack's centre (or 300 / 400 / 450) from which every member stands well inside
        // the 1920 x 1080 view, above the HUD's bottom bar.
        // Of those, the one with the pack most nearly level with the Marauder (beside him, mid-screen).
        private static double[] marauderSpot(ZoneScene zone, MonsterPack pack) {
            double[] best = null;
            double[] distances = {350, 300, 400, 450};
            for (double distance : distances) {
                for (int turn = 0; turn < 16; turn++) {
                    double angle = Math.PI * turn / 8;
                    double x = pack.centreX() + Math.cos(angle) * distance;
                    double y = pack.centreY() + Math.sin(angle) * distance;
                    if (!zone.isOpenGround(x, y)) {
                        continue;
                    }
                    boolean inView = true;
                    for (Monster monster : pack.members()) {
                        double dx = monster.getFeetX() - x;
                        double dy = monster.getFeetY() - y;
                        inView &= Math.abs(dx) < 800 && dy > -380 && dy < 330;
                    }
                    if (inView && (best == null || Math.abs(pack.centreY() - y) < Math.abs(pack.centreY() - best[1]))) {
                        best = new double[]{x, y};
                    }
                }
            }
            return best;
        }

        private void logShown(ExileGame game, ZoneScene zone) {
            Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
            FrameCapture.note("AC8: mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                    + ", hovered monster kind key \"" + (hovered == null ? "-" : hovered.getKind().name())
                    + "\", the large crab = " + (hovered != null && hovered == large) + ", its plate shows getName() \""
                    + (hovered == null ? "-" : hovered.getName()) + "\"");
            for (Monster monster : shown) {
                FrameCapture.note(String.format(Locale.ROOT, "AC8: on screen %s at %d,%d (feet), state %s",
                        monster.getKind().name(), zone.getCamera().toScreenX(monster.getFeetX()),
                        zone.getCamera().toScreenY(monster.getFeetY()), monster.getState()));
            }
        }
    }
}
