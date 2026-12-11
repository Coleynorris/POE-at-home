package scenarios;

import Engine.Facing;
import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Creature;
import Exile.actors.GravelEater;
import Exile.actors.Monster;
import Exile.actors.MonsterPack;
import Exile.actors.Player;
import Exile.actors.SandSpitter;
import Exile.items.Rarity;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.AreaPacks;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAtWorld;
import static scenarios.ScenarioSupport.shownSheet;
import static scenarios.Spec136CoastCrabPacks.CoastCrabPacks.percent;
import static scenarios.Spec136CoastCrabPacks.CoastCrabPacks.rarityMismatches;

// The capture scenario of spec 140-gravel-eater-packs: The Coast's Gravel Eater packs (T:monsterpacks r4
// Act1-SandspitterEmerge, its one entry T:monsterpackentries r5000) beside its crab and Drowned packs, placed hidden in
// the sand. The instances are built on The Twilight Strand's map (the Coast has none yet); one normal pack is then
// laid hidden on the shown Strand, the Marauder walks at it, it rises and spits.
public final class Spec140GravelEaterPacks {
    private static final String EATER_PACK = "Act1-SandspitterEmerge";
    private static final List<String> COAST_IDS = List.of("Act1-CoastCrabs", "Act1-ZombieDrowned", EATER_PACK);

    private Spec140GravelEaterPacks() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("gravel_eater_packs", GravelEaterPacks::new);
    }

    static class GravelEaterPacks implements CaptureScenario {
        private static final int START = 30;
        private static final long[] COAST_SEEDS = {14001, 14002, 14003, 14004, 14005, 14006, 14007, 14008, 14009,
                14010};
        private static final long[] ISLAND_SEEDS = {14021, 14022, 14023, 14024, 14025};
        private static final long[] STRAND_SEEDS = {14031, 14032, 14033, 14034, 14035};
        private static final int BUILDS = COAST_SEEDS.length + ISLAND_SEEDS.length + STRAND_SEEDS.length;
        // Further Coast seeds tried for AC6 when no pack of the ten fits.
        private static final long EXTRA_SEED = 14041;
        private static final int EXTRA_SEEDS = 30;
        private static final double START_DISTANCE = 650;
        private static final double STOP_DISTANCE = 300;
        private static final int HIDDEN_UPDATES = 60;
        private static final int RISING_SHOT_AFTER = 24;
        private static final int FIGHT_UPDATES = 150;
        // Open sand (no weeds or driftwood drawn) {left, up, right, down} of each member's spot, as spec 139's.
        private static final int[] CLEAR_MARGIN = {100, 100, 100, 30};

        private enum Phase { BUILD, FIND, HIDDEN, WALK, FIGHT, DONE }

        private final Counts coast = new Counts();
        private final Counts island = new Counts();
        private final Counts strand = new Counts();
        // AC6's candidates: normal Gravel Eater packs with at least 3 members placed, and their seeds.
        private final List<MonsterPack> candidates = new ArrayList<>();
        private final List<Long> candidateSeeds = new ArrayList<>();
        private int extraSeedsTried;

        private Phase phase = Phase.BUILD;
        private int phaseUpdates;
        private ExileGame game;
        private ZoneScene zone;
        private AreaInstance instance;
        private Player player;
        private MonsterPack pack;
        private List<GravelEater> members;
        private double centreX;
        private double centreY;
        private int refills;
        // HIDDEN
        private int hiddenRight;
        private int noneInMonsters;
        private int noneHovered;
        private int allFar;
        // WALK
        private double toX;
        private double toY;
        private boolean[] hiddenBefore;
        private int[] wokeAt;
        private int[] riseEndAt;
        private int[] shotsSeen;
        private int lastWake = -1;
        private boolean risingShot;
        private boolean walkEnded;
        private int shotsInSpecial;
        // FIGHT
        private int lastRiseEnd = -1;
        private List<List<int[]>> spits;
        private boolean fightShot;
        private int lastSpitAt = -1;
        private final List<Double> frames = new ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < START) {
                return;
            }
            if (zone == null) {
                this.game = game;
                zone = current;
                instance = zone.getInstance();
                player = game.getPlayer();
                FrameCapture.allowFrames(5000);
            }
            phaseUpdates++;
            switch (phase) {
                case BUILD -> build();
                case FIND -> find();
                case HIDDEN -> hidden();
                case WALK -> walk();
                case FIGHT -> fight();
                case DONE -> game.stop();
            }
            if (phase == Phase.WALK || phase == Phase.FIGHT) {
                frames.add(game.getLastFrameMillis());
                // Test only: the Marauder never dies.
                if (player.getLife() < player.getMaximumLife()) {
                    refills++;
                }
                player.refillInTown();
            }
        }

        private void next(Phase to) {
            phase = to;
            phaseUpdates = 0;
        }

        // ---- AC1 to AC5: the pack kinds and the built instances, one an update ----

        private void build() {
            int step = phaseUpdates - 1;
            String map = instance.getArea().getMapName();
            if (step == 0) {
                for (String area : new String[]{"1_1_2", "1_1_2a", "1_1_1"}) {
                    logKinds(area);
                }
            }
            if (step < COAST_SEEDS.length) {
                build("1_1_2", map, COAST_SEEDS[step], coast);
            } else if (step < COAST_SEEDS.length + ISLAND_SEEDS.length) {
                build("1_1_2a", map, ISLAND_SEEDS[step - COAST_SEEDS.length], island);
            } else if (step < BUILDS) {
                build("1_1_1", map, STRAND_SEEDS[step - COAST_SEEDS.length - ISLAND_SEEDS.length], strand);
            } else {
                logCoast();
                logOther("AC5: The Tidal Island (1_1_2a, level 3)", island);
                logOther("AC5: The Twilight Strand (1_1_1, level 1)", strand);
                next(Phase.FIND);
            }
        }

        // AC1: an area's pack kinds as AreaPacks gives them.
        private static void logKinds(String areaId) {
            List<AreaPacks.Pack> kinds = AreaPacks.of(areaId).packs();
            FrameCapture.note("AC1: AreaPacks.of(\"" + areaId + "\"): " + kinds.size() + " pack kinds");
            for (AreaPacks.Pack kind : kinds) {
                StringBuilder entries = new StringBuilder();
                for (AreaPacks.Entry entry : kind.entries()) {
                    entries.append(entries.length() == 0 ? "" : ", ").append(entry.kind()).append(' ')
                            .append(entry.weight());
                }
                AreaPacks.Extra extra = kind.extra();
                FrameCapture.note(String.format(Locale.ROOT, "AC1:   %s %s: weight %d, min %d, max %d, entries [%s], "
                                + "extra %s", areaId, kind.id(), kind.weight(), kind.min(), kind.max(), entries,
                        extra == null ? "none" : extra.kind() + " " + extra.chance() + "% x " + extra.count()));
            }
        }

        // What the packs of one area's instances hold.
        private static final class Counts {
            int instances;
            int packs;
            final Map<String, Integer> byId = new LinkedHashMap<>();
            int otherIds;
            int kindMismatches;
            int spitterKeys;
            int levelMismatches;
            // Gravel Eater packs
            int eaterPacks;
            int badSizes;
            int extras;
            int full;
            int magicPacks;
            int rarePacks;
            int rarityMismatches;
            // Hidden
            int eaterMembers;
            int hidden;
            int hiddenCountMismatches;
            int eaterNotHidden;
            int eaterInMonsters;
            int otherNotInMonsters;
            int otherHidden;
            int hiddenNotIdle;
            // One maximum life of each rarity, read from a member: normal, magic, rare.
            final double[] life = {-1, -1, -1};
        }

        private void build(String areaId, String map, long seed, Counts counts) {
            AreaDefinition area = game.getAct1().get(areaId).withMap(map);
            AreaInstance built = new AreaInstance(area, seed);
            counts.instances++;
            FrameCapture.note(String.format(Locale.ROOT, "instance %s \"%s\" level %d, map %s, seed %d: %d packs",
                    areaId, area.getName(), area.getLevel(), map, seed, built.getPacks().size()));
            int eaters = 0;
            for (MonsterPack each : built.getPacks()) {
                eaters += logPack(areaId, area.getLevel(), built, each, counts);
                if (areaId.equals("1_1_2")) {
                    keepCandidate(each, seed);
                }
            }
            int hiddenCount = built.getHiddenMonsters().size();
            counts.hidden += hiddenCount;
            counts.hiddenCountMismatches += hiddenCount == eaters ? 0 : 1;
            for (GravelEater hidden : built.getHiddenMonsters()) {
                counts.hiddenNotIdle += hidden.getState() == Creature.State.IDLE ? 0 : 1;
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC4: instance %s seed %d: Gravel Eater members placed %d, "
                    + "getHiddenMonsters().size() %d (equal %b)", areaId, seed, eaters, hiddenCount, eaters == hiddenCount));
        }

        // Logs one pack and counts it; returns its Gravel Eater members.
        private static int logPack(String areaId, int level, AreaInstance built, MonsterPack pack, Counts counts) {
            List<Monster> placed = pack.members();
            StringBuilder line = new StringBuilder(String.format(Locale.ROOT,
                    "pack %s: id %s, %s, planned %d, extra %d, placed %d:", areaId, pack.id(), pack.kind(),
                    pack.plannedSize(), pack.extras(), placed.size()));
            boolean eaterPack = pack.id().equals(EATER_PACK);
            int eaters = 0;
            for (Monster monster : placed) {
                String kind = monster.getKind().name();
                boolean isEater = monster instanceof GravelEater;
                boolean hidden = isEater && built.getHiddenMonsters().contains(monster);
                line.append(" [").append(kind).append(' ').append(monster.getClass().getSimpleName()).append(' ')
                        .append(monster.getRarity()).append(" L").append(monster.getLevel())
                        .append(hidden ? " hidden" : " shown").append(']');
                boolean eaterKind = kind.equals(GravelEater.KIND) && monster.getClass() == GravelEater.class;
                counts.kindMismatches += eaterPack == eaterKind ? 0 : 1;
                counts.spitterKeys += kind.equals(SandSpitter.KIND) ? 1 : 0;
                counts.levelMismatches += monster.getLevel() == level ? 0 : 1;
                boolean inMonsters = built.getMonsters().contains(monster);
                if (isEater) {
                    eaters++;
                    counts.eaterNotHidden += hidden ? 0 : 1;
                    counts.eaterInMonsters += inMonsters ? 1 : 0;
                    int rarity = monster.getRarity() == Rarity.NORMAL ? 0 : monster.getRarity() == Rarity.MAGIC ? 1 : 2;
                    if (counts.life[rarity] < 0) {
                        counts.life[rarity] = monster.getMaximumLife();
                    }
                } else {
                    counts.otherNotInMonsters += inMonsters ? 0 : 1;
                    counts.otherHidden += built.getHiddenMonsters().contains(monster) ? 1 : 0;
                }
            }
            FrameCapture.note(line.toString());
            counts.packs++;
            counts.byId.merge(pack.id(), 1, Integer::sum);
            counts.otherIds += !areaId.equals("1_1_2") || COAST_IDS.contains(pack.id()) ? 0 : 1;
            counts.eaterMembers += eaters;
            if (eaterPack) {
                boolean rareLed = pack.kind() == MonsterPack.Kind.RARE_LED;
                int size = pack.plannedSize();
                counts.eaterPacks++;
                counts.badSizes += (rareLed ? size >= 4 && size <= 5 : size >= 3 && size <= 4) ? 0 : 1;
                counts.extras += pack.extras() == 0 ? 0 : 1;
                counts.full += placed.size() == size ? 1 : 0;
                counts.magicPacks += pack.kind() == MonsterPack.Kind.MAGIC ? 1 : 0;
                counts.rarePacks += rareLed ? 1 : 0;
                counts.rarityMismatches += rarityMismatches(pack);
            }
            return eaters;
        }

        private void keepCandidate(MonsterPack each, long seed) {
            if (each.id().equals(EATER_PACK) && each.kind() == MonsterPack.Kind.NORMAL && each.members().size() >= 3) {
                candidates.add(each);
                candidateSeeds.add(seed);
            }
        }

        private void logCoast() {
            Counts c = coast;
            StringBuilder shares = new StringBuilder();
            for (String id : COAST_IDS) {
                int count = c.byId.getOrDefault(id, 0);
                shares.append(String.format(Locale.ROOT, "%s %d = %.1f%% (limit 22-45%%); ", id, count,
                        percent(count, c.packs)));
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC2: The Coast (1_1_2, level 2), %d instances: %d packs; %s"
                            + "other pack ids %d (limit 0); Gravel Eater kind/class mismatches %d (limit 0); \"Sand "
                            + "Spitter\" kind keys %d (limit 0); members not of level 2: %d (limit 0)", c.instances,
                    c.packs, shares, c.otherIds, c.kindMismatches, c.spitterKeys, c.levelMismatches));
            FrameCapture.note(String.format(Locale.ROOT, "AC3: Coast Gravel Eater packs %d: planned size outside 3-4 "
                            + "(rare-led 4-5) %d (limit 0); extra not 0: %d (limit 0); placed = planned %d = %.1f%% "
                            + "(limit >= 85%%); magic packs %d, rare-led packs %d, normal %d; rarity mismatches %d (limit 0)",
                    c.eaterPacks, c.badSizes, c.extras, c.full, percent(c.full, c.eaterPacks), c.magicPacks, c.rarePacks,
                    c.eaterPacks - c.magicPacks - c.rarePacks, c.rarityMismatches));
            FrameCapture.note(String.format(Locale.ROOT, "AC3: Gravel Eater maximum life read from members before any "
                    + "hit: normal %.0f (limit 18), magic %.0f (limit 45), rare %.0f (limit 89)", c.life[0], c.life[1],
                    c.life[2]));
            FrameCapture.note(String.format(Locale.ROOT, "AC4: over the %d Coast instances: Gravel Eater members %d, "
                            + "hidden monsters %d; instances whose hidden count is not their Gravel Eater members %d "
                            + "(limit 0); Gravel Eater members not in getHiddenMonsters() %d (limit 0), in getMonsters() %d "
                            + "(limit 0); other members not in getMonsters() %d (limit 0), in getHiddenMonsters() %d (limit "
                            + "0); hidden members whose state is not IDLE %d (limit 0)", c.instances, c.eaterMembers,
                    c.hidden, c.hiddenCountMismatches, c.eaterNotHidden, c.eaterInMonsters, c.otherNotInMonsters,
                    c.otherHidden, c.hiddenNotIdle));
        }

        private static void logOther(String label, Counts c) {
            FrameCapture.note(String.format(Locale.ROOT, "%s, %d instances: %d packs %s; Gravel Eater members %d (limit "
                            + "0), hidden monsters %d (limit 0), %s packs %d (limit 0)", label, c.instances, c.packs,
                    c.byId, c.eaterMembers, c.hidden, EATER_PACK, c.byId.getOrDefault(EATER_PACK, 0)));
        }

        // ---- AC6: one normal pack laid hidden on the shown Strand ----

        // Waits for the area's name to fade (no text at the top of the hidden shot), then takes the first candidate
        // pack with open sand for the Marauder 650 px from its centre; one more Coast seed is built an update while
        // none fits.
        private void find() {
            if (zone.getAreaBanner().isVisible()) {
                return;
            }
            PathFinder paths = PathFinder.load(instance.getMap(), zone.ground);
            for (int i = 0; i < candidates.size(); i++) {
                double[] spot = marauderSpot(candidates.get(i), paths);
                if (spot != null) {
                    setUp(candidates.get(i), candidateSeeds.get(i), spot, paths);
                    return;
                }
            }
            candidates.clear();
            candidateSeeds.clear();
            if (extraSeedsTried == EXTRA_SEEDS) {
                FrameCapture.note("AC6: no normal Gravel Eater pack with open sand around it  <-- WRONG");
                next(Phase.DONE);
                return;
            }
            long seed = EXTRA_SEED + extraSeedsTried++;
            AreaInstance built = new AreaInstance(game.getAct1().get("1_1_2").withMap(instance.getArea().getMapName()),
                    seed);
            FrameCapture.note("AC6: no pack fits yet; Coast seed " + seed + " built: " + built.getPacks().size()
                    + " packs");
            for (MonsterPack each : built.getPacks()) {
                keepCandidate(each, seed);
            }
        }

        // A spot 650 px from the pack's centre, nearly level with it (so the pack stays on screen), with open sand
        // along the lines to the centre and each member and around each member, and a clear line to the centre.
        private double[] marauderSpot(MonsterPack candidate, PathFinder paths) {
            double cx = candidate.centreX();
            double cy = candidate.centreY();
            double[] turns = {0, 1, -1, 2, -2};
            for (double side : new double[]{0, Math.PI}) {
                for (double turn : turns) {
                    double angle = side + turn * Math.PI / 16;
                    double x = cx + Math.cos(angle) * START_DISTANCE;
                    double y = cy + Math.sin(angle) * START_DISTANCE;
                    List<double[]> places = new ArrayList<>();
                    places.add(new double[]{20, 0});
                    places.add(new double[]{cx - x, cy - y});
                    for (Monster member : candidate.members()) {
                        places.add(new double[]{member.getFeetX() - x, member.getFeetY() - y});
                    }
                    CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone,
                            places.toArray(new double[0][]), CLEAR_MARGIN);
                    if (zone.isOpenGround(x, y) && sand.isOpen(x, y) && paths.isClear(x, y, cx, cy)) {
                        return new double[]{x, y};
                    }
                }
            }
            return null;
        }

        private void setUp(MonsterPack chosen, long seed, double[] spot, PathFinder paths) {
            pack = chosen;
            centreX = pack.centreX();
            centreY = pack.centreY();
            instance.removeMonstersNowIf(monster -> true);
            int containers = instance.getContainers().size();
            instance.removeContainersNowIf(container -> Math.hypot(container.getFootX() - centreX,
                    container.getFootY() - centreY) < 300);
            player.placeAt(spot[0], spot[1]);
            player.stop();
            zone.walkTo(spot[0], spot[1]);
            player.face(Facing.fromVector(centreX - spot[0], centreY - spot[1]));
            paintGroundAround(zone, player);
            members = new ArrayList<>();
            for (Monster member : pack.members()) {
                GravelEater eater = (GravelEater) member;
                members.add(eater);
                instance.addHiddenMonsterNow(eater);
            }
            pointAtWorld(game, zone, centreX, centreY);
            FrameCapture.note(String.format(Locale.ROOT, "AC6: pack taken from Coast seed %d: %s %s, centre (%.0f, %.0f), "
                            + "planned %d, extra %d, placed %d; containers within 300 px of the centre taken away %d",
                    seed, pack.id(), pack.kind(), centreX, centreY, pack.plannedSize(), pack.extras(), members.size(),
                    containers - instance.getContainers().size()));
            for (GravelEater eater : members) {
                FrameCapture.note(String.format(Locale.ROOT, "AC6: member %s %s %s at (%.0f, %.0f), %.1f px from the "
                                + "centre, state %s", eater.getKind().name(), eater.getClass().getSimpleName(),
                        eater.getRarity(), eater.getFeetX(), eater.getFeetY(),
                        Math.hypot(eater.getFeetX() - centreX, eater.getFeetY() - centreY), eater.getState()));
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC6: the Marauder at (%.0f, %.0f) on open sand %b, %.1f px from "
                            + "the centre (650), PathFinder.isClear to the centre %b; the mouse on the centre at %d,%d",
                    player.getFeetX(), player.getFeetY(), zone.isOpenGround(spot[0], spot[1]),
                    Math.hypot(player.getFeetX() - centreX, player.getFeetY() - centreY),
                    paths.isClear(player.getFeetX(), player.getFeetY(), centreX, centreY), game.getMouse().getX(),
                    game.getMouse().getY()));
            int count = members.size();
            hiddenBefore = new boolean[count];
            wokeAt = new int[count];
            riseEndAt = new int[count];
            shotsSeen = new int[count];
            spits = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                wokeAt[i] = -1;
                riseEndAt[i] = -1;
                spits.add(new ArrayList<>());
            }
            next(Phase.HIDDEN);
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // AC6: 60 updates with the Marauder standing 650 px from the centre.
        private void hidden() {
            int hiddenCount = instance.getHiddenMonsters().size();
            int inMonsters = 0;
            int hovered = 0;
            StringBuilder distances = new StringBuilder();
            boolean far = true;
            for (GravelEater eater : members) {
                inMonsters += instance.getMonsters().contains(eater) ? 1 : 0;
                hovered += zone.monsterAt(zone.getCamera().toScreenX(eater.getFeetX()),
                        zone.getCamera().toScreenY(eater.getFeetY())) == null ? 0 : 1;
                distances.append(String.format(Locale.ROOT, " %.1f", distance(eater)));
                far &= distance(eater) > 435;
            }
            hiddenRight += hiddenCount == members.size() ? 1 : 0;
            noneInMonsters += inMonsters == 0 ? 1 : 0;
            noneHovered += hovered == 0 ? 1 : 0;
            allFar += far ? 1 : 0;
            FrameCapture.note(String.format(Locale.ROOT, "AC6 hidden update %d: hidden count %d (members %d), in "
                            + "getMonsters() %d, monsterAt a member's feet not null %d, distances to the Marauder%s (all "
                            + "over 435: %b)", phaseUpdates, hiddenCount, members.size(), inMonsters, hovered, distances,
                    far));
            if (phaseUpdates == HIDDEN_UPDATES) {
                FrameCapture.request("gravel_eater_pack_hidden");
                FrameCapture.note(String.format(Locale.ROOT, "AC6 over all %d updates: hidden count = members on %d, none "
                                + "in getMonsters() on %d, monsterAt null at every member's feet on %d, all over 435 px on "
                                + "%d; shot gravel_eater_pack_hidden.png with the mouse at %d,%d on the centre",
                        HIDDEN_UPDATES, hiddenRight, noneInMonsters, noneHovered, allFar, game.getMouse().getX(),
                        game.getMouse().getY()));
            } else if (phaseUpdates == HIDDEN_UPDATES + 1) {
                for (int i = 0; i < members.size(); i++) {
                    hiddenBefore[i] = instance.getHiddenMonsters().contains(members.get(i));
                }
                double length = Math.hypot(player.getFeetX() - centreX, player.getFeetY() - centreY);
                toX = centreX + (player.getFeetX() - centreX) / length * STOP_DISTANCE;
                toY = centreY + (player.getFeetY() - centreY) / length * STOP_DISTANCE;
                zone.walkTo(toX, toY);
                game.getMouse().placeAt(160, 900);
                FrameCapture.note(String.format(Locale.ROOT, "AC7: move order to (%.0f, %.0f), %.0f px from the centre",
                        toX, toY, STOP_DISTANCE));
                next(Phase.WALK);
            }
        }

        // AC7: the Marauder walks at the pack; each member wakes on its own and rises.
        private void walk() {
            int woken = 0;
            for (int i = 0; i < members.size(); i++) {
                GravelEater eater = members.get(i);
                boolean hiddenNow = instance.getHiddenMonsters().contains(eater);
                if (wokeAt[i] < 0 && !hiddenNow) {
                    wokeAt[i] = phaseUpdates;
                    FrameCapture.note(String.format(Locale.ROOT, "AC7: member %d woke on walk update %d at %.1f px from "
                                    + "the Marauder (425..435: %b), in getHiddenMonsters() on the update before %b, state %s",
                            i + 1, phaseUpdates, distance(eater), distance(eater) >= 425 && distance(eater) <= 435,
                            hiddenBefore[i], eater.getState()));
                }
                hiddenBefore[i] = hiddenNow;
                woken += wokeAt[i] >= 0 ? 1 : 0;
                watchShots(i);
            }
            if (!walkEnded && phaseUpdates > 1 && player.getState() == Creature.State.IDLE) {
                walkEnded = true;
                FrameCapture.note(String.format(Locale.ROOT, "AC7: the walk ended on walk update %d, %.1f px from the "
                                + "centre; hidden count %d (limit 0)", phaseUpdates,
                        Math.hypot(player.getFeetX() - centreX, player.getFeetY() - centreY),
                        instance.getHiddenMonsters().size()));
            }
            if (woken == members.size() && lastWake < 0) {
                lastWake = phaseUpdates;
                int first = Integer.MAX_VALUE;
                for (int at : wokeAt) {
                    first = Math.min(first, at);
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC7: updates between the first and the last wake %d (at "
                        + "most 30)", lastWake - first));
            }
            if (lastWake >= 0 && !risingShot && phaseUpdates == lastWake + RISING_SHOT_AFTER) {
                risingShot = true;
                FrameCapture.request("gravel_eater_pack_rising");
                for (int i = 0; i < members.size(); i++) {
                    GravelEater eater = members.get(i);
                    FrameCapture.note(String.format(Locale.ROOT, "AC7: rising shot (%d updates after the last wake): "
                                    + "member %d state %s, sheet %s, frame %d (3..9: %b), %.1f px from the centre",
                            RISING_SHOT_AFTER, i + 1, eater.getState(), shownSheet(eater), eater.getCurrentFrame(),
                            eater.getCurrentFrame() >= 3 && eater.getCurrentFrame() <= 9,
                            Math.hypot(eater.getFeetX() - centreX, eater.getFeetY() - centreY)));
                }
            }
            boolean allRisen = lastWake >= 0;
            for (int at : riseEndAt) {
                allRisen &= at >= 0;
            }
            if (allRisen && risingShot) {
                lastRiseEnd = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "AC7: every member's rise is over on walk update %d; shots "
                        + "fired during SPECIAL %d (limit 0)", phaseUpdates, shotsInSpecial));
                next(Phase.FIGHT);
            } else if (phaseUpdates > 600) {
                FrameCapture.note("AC7: the pack never rose  <-- WRONG");
                next(Phase.DONE);
            }
        }

        // A member's rise end and spits, counted in walk updates from the move order.
        private void watchShots(int i) {
            GravelEater eater = members.get(i);
            int update = phase == Phase.WALK ? phaseUpdates : lastRiseEnd + phaseUpdates;
            boolean special = eater.getState() == Creature.State.SPECIAL;
            if (wokeAt[i] >= 0 && riseEndAt[i] < 0 && !special) {
                riseEndAt[i] = update;
            }
            if (eater.getShotsFired() > shotsSeen[i]) {
                shotsSeen[i] = eater.getShotsFired();
                shotsInSpecial += special ? 1 : 0;
                spits.get(i).add(new int[]{update, (int) Math.round(distance(eater) * 10)});
                lastSpitAt = update;
            }
        }

        // AC8: 150 updates of the standing Marauder after the last rise ended.
        private void fight() {
            for (int i = 0; i < members.size(); i++) {
                watchShots(i);
            }
            int update = lastRiseEnd + phaseUpdates;
            if (!fightShot && update - lastSpitAt == 12) {
                List<double[]> shots = zone.getEffects().getProjectilePositions();
                if (!shots.isEmpty()) {
                    fightShot = true;
                    double[] shot = shots.get(shots.size() - 1);
                    FrameCapture.request("gravel_eater_pack_fight");
                    FrameCapture.note(String.format(Locale.ROOT, "AC8: shot gravel_eater_pack_fight.png %d updates after "
                                    + "the last rise ended, %d spits in flight; the newest at (%.0f, %.0f), %.0f px from the "
                                    + "Marauder at (%.0f, %.0f) and %.0f px from the centre (%.0f px apart)", phaseUpdates,
                            shots.size(), shot[0], shot[1], Math.hypot(shot[0] - player.getFeetX(),
                                    shot[1] - player.getFeetY()), player.getFeetX(), player.getFeetY(),
                            Math.hypot(shot[0] - centreX, shot[1] - centreY),
                            Math.hypot(player.getFeetX() - centreX, player.getFeetY() - centreY)));
                }
            }
            if (phaseUpdates == FIGHT_UPDATES) {
                logFight();
                next(Phase.DONE);
            }
        }

        private void logFight() {
            int end = lastRiseEnd + FIGHT_UPDATES;
            for (int i = 0; i < members.size(); i++) {
                StringBuilder line = new StringBuilder();
                int count = 0;
                int previous = -1;
                for (int[] spit : spits.get(i)) {
                    if (spit[0] > end) {
                        continue;
                    }
                    count++;
                    String since = previous < 0
                            ? String.format(Locale.ROOT, "%d updates after its rise ended (at most 40: %b)",
                            spit[0] - riseEndAt[i], spit[0] - riseEndAt[i] <= 40)
                            : String.format(Locale.ROOT, "%d updates after the one before (55..70: %b)",
                            spit[0] - previous, spit[0] - previous >= 55 && spit[0] - previous <= 70);
                    line.append(String.format(Locale.ROOT, "; spit %d at %.1f px (52.2..435: %b), %s", count,
                            spit[1] / 10.0, spit[1] >= 522 && spit[1] <= 4350, since));
                    previous = spit[0];
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC8: member %d woke on walk update %d, rise ended on %d; "
                                + "%d spits up to update %d (at least 2: %b)%s", i + 1, wokeAt[i], riseEndAt[i], count,
                        end, count >= 2, line));
            }
            FrameCapture.note("AC8: the Marauder stood still from the walk's end; his life refilled every update "
                    + "(refillInTown, test only), refills needed " + refills);
            FrameCapture.note(frameTimeSummary("AC8: from the move order to the end of the fight", frames));
            FrameCapture.note(frameLimits("AC8", frames));
        }
    }
}
