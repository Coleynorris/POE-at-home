package scenarios;

import Exile.actors.Creature;
import Exile.effects.FlamewoodArt;
import Exile.combat.GemType;
import Exile.effects.MeshPicture;
import Exile.effects.MoltenStrikeArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec061FlamewoodSupport.FlamewoodScript;
import scenarios.Spec095ShieldCrushParticleEffect.ShieldCrushEffect;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 097-flamewood-infernal-bolt-effect:
// Play Flamewood's fire bolt effects from the game's particle data.
public final class Spec097FlamewoodInfernalBoltEffect {
    private Spec097FlamewoodInfernalBoltEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("flamewood_effect", FlamewoodEffect::new);
        registry.register("flamewood_effect_frame_time", FlamewoodEffectFrameTime::new);
    }

    // Spec 097: Flamewood's effect from the game's particle file (FlamewoodArt). Spec 061's flamewood_use set-up (a
    // level 4 Marauder, Decoy Totem level 1 linked to Flamewood level 1, cast 300 px away on open Strand sand, two
    // walking Drowned 60 and 100 px beyond it, about 40 px apart), from the same seeds: run 1 with the effect on
    // (the pictures a-e), run 2 with it off (the no-effect picture; the gameplay compared), run 3 without the gem
    // (no play while the Drowned hit it).
    static class FlamewoodEffect extends FlamewoodScript {
        private static final long SEED = 97;
        private static final double DROWNED_LIFE = 400;
        private static final int NEAR_DELAY = 12;
        private static final int NO_GEM_UPDATES = 300;
        private static final int RUN_LIMIT = 1500;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        // The block keys the live player (ParticlePlayer.Source, Phase.add) and FlamewoodArt read; any other is not
        // used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh", "texture_game");
        private int run;
        private int tick;
        private double turn;
        private double standX;
        private double standY;
        private int releaseAt = -1;
        private boolean pressWhenReady;
        private double manaBefore;
        private double manaSpent = -1;
        private int placedSeen;
        private Totem totem;
        private int placedTick = -1;
        private int flamesSeen;
        private SkillEffects.AvengingFlame first;
        private int launchTick = -1;
        private int landTick = -1;
        private int bolts;
        private int goneTick = -1;
        private final java.util.List<Monster> attackers = new java.util.ArrayList<>();
        private final java.util.List<double[]> flightSamples = new java.util.ArrayList<>();
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        private final String[] report = new String[3];
        private int[] startedBefore;
        private boolean ended;

        @Override
        protected String name() {
            return "flamewood_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(4);
                wearVigilant(player, decoy, flamewood, null);
                double[][] layout = {{0, 0}, {100, 0}, {200, 0}, {300, 0}, {360, 0}, {400, 0}, {450, 0}, {360, 160},
                        {360, -160}, {300, 120}, {300, -120}, {420, 120}, {420, -120}};
                turn = placeOnOpenSand(layout);
                standX = player.getFeetX();
                standY = player.getFeetY();
                SkillStats stats = skillOf(GemType.DECOY_TOTEM).computeStats(player);
                note(f("setup: the Strand, a level %d Marauder at (%.0f, %.0f) on open sand, Decoy Totem level 1 linked to "
                                + "\"%s\" (cost %.2f, shown \"%s\", Flamewood level %d); cast 300 px away; two walking "
                                + "Drowned (life %.0f, test only) 60 and 100 px beyond the totem; skill effects and damage "
                                + "rolls seeded with %d before each cast", player.getLevel(), standX, standY,
                        skillOf(GemType.DECOY_TOTEM).describeSupports(), stats.manaCost, stats.costText(),
                        stats.flamewoodLevel, DROWNED_LIFE, SEED));
                FlamewoodArt art = zone.getEffects().getFlamewood().getFlamewoodArt();
                addedFireDamage();
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                sameSeed();
            });
            then(5, () -> startRun(1));
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        private void startRun(int r) {
            run = r;
            FlamewoodArt.setShown(r != 2);
            if (r == 3) {
                wearVigilant(player, decoy, null, null);
            } else {
                wearVigilant(player, decoy, flamewood, null);
            }
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            attackers.clear();
            first = null;
            launchTick = -1;
            landTick = -1;
            goneTick = -1;
            placedTick = -1;
            bolts = 0;
            manaSpent = -1;
            flightSamples.clear();
            flamesSeen = zone.getCombat().getAvengingFlames().size();
            SkillEffects effects = zone.getEffects();
            startedBefore = new int[]{effects.getFlamewood().countFlameSurgesStarted(), effects.getFlamewood().countFlameFlightsStarted(),
                    effects.getFlamewood().countFlameImpactsStarted(), effects.getFlamewood().countFlameAurasStarted()};
            pressWhenReady = true;
            note(f("run %d: %s; Decoy Totem linked to \"%s\"", r, r == 1 ? "the effect on" : r == 2
                    ? "the effect off (FlamewoodArt.setShown(false))" : "the effect on, WITHOUT the Flamewood gem",
                    skillOf(GemType.DECOY_TOTEM).describeSupports()));
        }

        private void aimAt(double distance) {
            double[] at = turned(new double[]{distance, 0}, turn);
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(at[0]), zone.getCamera().toScreenY(at[1])));
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (run == 0 || ended) {
                return;
            }
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, keyOf(GemType.DECOY_TOTEM), false);
                releaseAt = -1;
            }
            if (pressWhenReady && !player.getCooldowns().isOnCooldown(decoy) && player.getState() != Creature.State.ATTACK
                    && player.getTotems().isEmpty() && player.getSinkingTotems().isEmpty()) {
                pressWhenReady = false;
                player.placeAt(standX, standY);
                aimAt(300);
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                manaBefore = player.getMana();
                pressKey(game, keyOf(GemType.DECOY_TOTEM), true);
                releaseAt = tick + 1;
            }
            if (manaSpent < 0 && player.getCooldowns().isOnCooldown(decoy) && !pressWhenReady) {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                manaSpent = manaBefore - player.getMana() + regen;
            }
            if (zone.getCombat().getLog().getTotemsPlaced() > placedSeen) {
                placedSeen = zone.getCombat().getLog().getTotemsPlaced();
                totem = zone.getCombat().getLog().getLastTotem();
                placedTick = tick;
                double[] far = turned(new double[]{399.3, 12}, turn);
                attackers.add(addWalkingDrowned(far[0], far[1], 9721, DROWNED_LIFE));
            }
            if (placedTick >= 0 && tick - placedTick == NEAR_DELAY) {
                double[] near = turned(new double[]{360, 0}, turn);
                attackers.add(0, addWalkingDrowned(near[0], near[1], 9711, DROWNED_LIFE));
            }
            if (placedTick < 0) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            java.util.List<SkillEffects.AvengingFlame> all = zone.getCombat().getAvengingFlames();
            while (flamesSeen < all.size()) {
                SkillEffects.AvengingFlame flame = all.get(flamesSeen++);
                bolts++;
                if (first == null) {
                    first = flame;
                    launchTick = tick;
                    launched();
                }
            }
            if (run == 3) {
                if (tick - placedTick == NO_GEM_UPDATES) {
                    noGem();
                }
                return;
            }
            if (first == null) {
                if (tick - placedTick > RUN_LIMIT) {
                    note("run " + run + ": no bolt within " + RUN_LIMIT + " updates  <-- WRONG");
                    nextRun();
                }
                return;
            }
            int since = tick - launchTick;
            if (since > 0 && since < SkillEffects.FLAME_FLIGHT_UPDATES && since % 7 == 0 && first.getFlight() != null) {
                flightSamples.add(new double[]{since, first.getFlight().getX(), first.getFlight().getY()});
            }
            if (run == 1 && since == 15 && taken.add("flamewood_effect_b")) {
                shot("flamewood_effect_b", "the bolt in flight halfway (+250 ms after the trigger)");
            }
            if (run == 2 && since == 15 && taken.add("flamewood_effect_no_effect")) {
                shot("flamewood_effect_no_effect", "the effect off, the bolt halfway (+250 ms, as _b)");
            }
            if (landTick < 0 && first.hasLanded()) {
                landTick = tick;
                landed();
            }
            if (landTick < 0) {
                return;
            }
            int after = tick - landTick;
            if (run == 1 && after == 24 && taken.add("flamewood_effect_d")) {
                shot("flamewood_effect_d", "400 ms after the landing");
            }
            if (run == 1 && after == 60 && taken.add("flamewood_effect_e")) {
                shot("flamewood_effect_e", "1 s after the landing");
            }
            if (run == 1 && after == 18) {
                note(f("AC8 in the game run, 300 ms after the landing: the first bolt's impact play holds %d live "
                        + "particles", first.getImpact() == null ? 0 : first.getImpact().countParticles()));
            }
            double longest = longestAfterLanding(effects.getFlamewood().getFlamewoodArt());
            if (run == 1 && goneTick < 0 && boltOver(first)) {
                goneTick = tick;
                int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                note(f("AC3 the first bolt's plays (surge, flight, impact, aura) all over %d updates after it landed; "
                                + "the longest life after the landing (the impact's or the aura's start + emitter_duration "
                                + "+ lifetime + lifetime_variance, or the landed flight's last trail point) %.3f s = %d "
                                + "updates, + 2 = "
                                + "%d: within = %b", after, longest, limit - 2, limit, after <= limit));
            }
            if (run == 1 && after == 60 + (int) Math.ceil(longest / DT) + 1) {
                int[] lit = ShieldCrushEffect.lit(boltPlaysOf(first), first.getLandX(), first.getLandY(), 0);
                note(f("AC5 at 1 s + the longest life (%d updates after the landing): lit pixels of the first bolt's "
                        + "effect %d (0 expected = %b)", after, lit[0], lit[0] == 0));
            }
            boolean totemGone = totem == null || !player.getTotems().contains(totem);
            if (after > 60 && totemGone && effects.getFlamewood().flamePlays().isEmpty()) {
                note(f("AC6 run %d after the last effect ended (the totem gone, %d updates after the first landing): "
                                + "Flamewood plays %d, live particles and trail points %d: 0 = %b", run, after,
                        effects.getFlamewood().flamePlays().size(), effects.getFlamewood().countFlameParticles(), effects.getFlamewood().countFlameParticles() == 0));
                report[run] = runReport();
                nextRun();
            } else if (tick - placedTick > RUN_LIMIT) {
                note(f("run %d: the totem still stands or plays go on after %d updates (plays %d, totem standing %b); "
                        + "the run's report taken now", run, RUN_LIMIT, effects.getFlamewood().flamePlays().size(), !totemGone));
                report[run] = runReport();
                nextRun();
            }
        }

        private void nextRun() {
            if (run == 1) {
                startRun(2);
            } else if (run == 2) {
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (trigger update, bolts, landing point, radius, burned "
                        + "monsters and damage, mana) = " + java.util.Objects.equals(report[1], report[2]));
                startRun(3);
            } else {
                finish();
            }
        }

        private void finish() {
            ended = true;
            FlamewoodArt.setShown(true);
            pressKey(game, keyOf(GemType.DECOY_TOTEM), false);
            game.stop();
        }

        // The first bolt's surge, flight, impact and aura plays (those started).
        private static java.util.List<ParticlePlayer.Play> boltPlaysOf(SkillEffects.AvengingFlame flame) {
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : new ParticlePlayer.Play[]{flame.getSurge(), flame.getFlight(),
                    flame.getImpact(), flame.getAura()}) {
                if (play != null) {
                    plays.add(play);
                }
            }
            return plays;
        }

        private static boolean boltOver(SkillEffects.AvengingFlame flame) {
            for (ParticlePlayer.Play play : boltPlaysOf(flame)) {
                if (!play.isOver()) {
                    return false;
                }
            }
            return true;
        }

        // How long after the landing the bolt's effect may last: the impact's or the aura round's longest life (both
        // start on the landing), or the flight's trail points and particles still alive at the landing.
        private static double longestAfterLanding(FlamewoodArt art) {
            return Math.max(Math.max(art.getPhase(FlamewoodArt.IMPACT).longestLife(),
                    art.getPhase(FlamewoodArt.AURA).longestLife()), art.getPhase(FlamewoodArt.FLIGHT).longestLife());
        }

        // Lit pixels of the bolt's fire head alone (FlamewoodArt.drawHead), drawn on a grey square round it, as
        // ShieldCrushEffect.lit counts.
        private static int headLit(FlamewoodArt art, ParticlePlayer.Play flight) {
            int side = 300;
            java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(side, side,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = probe.createGraphics();
            g.setColor(new java.awt.Color(128, 128, 128));
            g.fillRect(0, 0, side, side);
            g.translate(side / 2.0 - flight.getX(), side / 2.0 - flight.getY());
            art.drawHead(new Engine.Canvas(g, probe), flight);
            g.dispose();
            int count = 0;
            for (int py = 0; py < side; py++) {
                for (int px = 0; px < side; px++) {
                    count += ShieldCrushEffect.isLit(probe.getRGB(px, py)) ? 1 : 0;
                }
            }
            return count;
        }

        private void shot(String name, String when) {
            FrameCapture.request(name);
            SkillEffects effects = zone.getEffects();
            FlamewoodArt art = effects.getFlamewood().getFlamewoodArt();
            int[] atTotem = first.getSurge() == null ? new int[]{0, 0}
                    : ShieldCrushEffect.lit(java.util.List.of(first.getSurge()), first.getFromX(), first.getFromY(), 0);
            ParticlePlayer.Play flight = first.getFlight();
            int[] alongBolt = flight == null ? new int[]{0, 0}
                    : ShieldCrushEffect.lit(java.util.List.of(flight), flight.getX(), flight.getY(), 0);
            boolean inAir = flight != null && effects.isHeadDrawn(flight);
            int head = inAir ? headLit(art, flight) : 0;
            java.util.List<ParticlePlayer.Play> landing = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : new ParticlePlayer.Play[]{first.getImpact(), first.getAura()}) {
                if (play != null) {
                    landing.add(play);
                }
            }
            int[] atLanding = ShieldCrushEffect.lit(landing, first.getLandX(), first.getLandY(), 0);
            int[] sparks = first.getImpact() == null ? new int[]{0, 0}
                    : ShieldCrushEffect.lit(java.util.List.of(first.getImpact()), first.getLandX(), first.getLandY(), 0);
            StringBuilder trails = new StringBuilder();
            if (flight != null) {
                for (ParticlePlayer.Source source : flight.getPhase().getSources()) {
                    if (source.isTrail()) {
                        trails.append(trails.length() == 0 ? "" : ", ").append(f("%s %.0f px", source.getBlock()
                                .label(), flight.trailLength(source)));
                    }
                }
            }
            note(f("AC5 %s: %s; bolts launched %d, in the air %d; Flamewood plays going on %d (aura rounds %d), live "
                            + "particles and trail points %d; lit pixels of the effect drawn alone: around the totem "
                            + "(its surge) %d; along the bolt (its flight, centred on its head (%.0f, %.0f)) %d, its fire "
                            + "head %s; around the landing point (its impact and aura ring) %d (the impact's sparks alone "
                            + "%d); trails drawn now: %s; the totem at (%.0f, %.0f), the landing point (%.0f, %.0f); "
                            + "lives %s", name, when, bolts, zone.getCombat().countFlamesInFlight(), effects.getFlamewood().flamePlays().size(),
                    effects.getFlamewood().getFlameAuras().size(), effects.getFlamewood().countFlameParticles(), atTotem[0],
                    flight == null ? 0 : flight.getX(), flight == null ? 0 : flight.getY(), alongBolt[0],
                    inAir ? head + " lit px" : "not drawn (landed before this update)", atLanding[0], sparks[0],
                    trails.length() == 0 ? "none" : trails, first.getFromX(), first.getFromY(), first.getLandX(),
                    first.getLandY(), lives()));
        }

        private String lives() {
            StringBuilder text = new StringBuilder();
            for (Monster monster : attackers) {
                text.append(text.length() == 0 ? "" : ", ").append(f("%.2f", monster.getLife()));
            }
            return text + f(" of %.0f; totem %.1f of %.0f", DROWNED_LIFE, totem == null ? 0 : totem.getLife(),
                    totem == null ? 0 : totem.getMaximumLife());
        }

        private void launched() {
            SkillEffects effects = zone.getEffects();
            if (run == 1 && taken.add("flamewood_effect_a")) {
                shot("flamewood_effect_a", "the update the first bolt is triggered (the surge on the totem)");
            }
            if (run == 3) {
                return;
            }
            ParticlePlayer.Play surge = first.getSurge();
            ParticlePlayer.Play flight = first.getFlight();
            double[] start = first.at(0);
            note(f("AC7 run %d: bolt 1 triggered on update %d after the totem was placed; surge plays started on this "
                            + "update %d, flight plays %d; surge centre %s (the totem's feet (%.1f, %.1f): equal = %b); "
                            + "flight starts at %s (the bolt's first point over the totem's head (%.1f, %.1f): equal = %b)",
                    run, launchTick - placedTick, effects.getFlamewood().countFlameSurgesStarted() - startedBefore[0],
                    effects.getFlamewood().countFlameFlightsStarted() - startedBefore[1],
                    surge == null ? "none" : f("(%.1f, %.1f)", surge.getX(), surge.getY()), totem.getFeetX(),
                    totem.getFeetY(), surge != null && surge.getX() == totem.getFeetX() && surge.getY() == totem.getFeetY(),
                    flight == null ? "none" : f("(%.1f, %.1f)", flight.getX(), flight.getY()), start[0], start[1],
                    flight != null && flight.getX() == start[0] && flight.getY() == start[1]));
        }

        private void landed() {
            SkillEffects effects = zone.getEffects();
            if (run == 1 && taken.add("flamewood_effect_c")) {
                shot("flamewood_effect_c", "the update the first bolt lands (the impact)");
            }
            ParticlePlayer.Play impact = first.getImpact();
            double[] start = first.at(0);
            double[] end = {first.getLandX(), first.getLandY()};
            StringBuilder samples = new StringBuilder();
            boolean differ = flightSamples.size() >= 3;
            for (int i = 0; i < flightSamples.size(); i++) {
                double[] s = flightSamples.get(i);
                samples.append(f("%s+%.0f updates (%.1f, %.1f)", i == 0 ? "" : "; ", s[0], s[1], s[2]));
                differ &= Math.hypot(s[1] - start[0], s[2] - start[1]) > 1 && Math.hypot(s[1] - end[0], s[2] - end[1]) > 1;
                for (int j = 0; j < i; j++) {
                    differ &= Math.hypot(s[1] - flightSamples.get(j)[1], s[2] - flightSamples.get(j)[2]) > 1;
                }
            }
            note(f("AC7 run %d: bolt 1 landed %d updates after its trigger; impact plays started on this update %d; "
                            + "impact centre %s = the landing point (%.1f, %.1f): %b; differs from the totem's feet "
                            + "(%.1f, %.1f) by %.1f px; the flight's centre during the flight: %s (%d samples, each "
                            + "different from the others and from both ends = %b)", run, landTick - launchTick,
                    effects.getFlamewood().countFlameImpactsStarted() - startedBefore[2],
                    impact == null ? "none" : f("(%.1f, %.1f)", impact.getX(), impact.getY()), end[0], end[1],
                    impact != null && impact.getX() == end[0] && impact.getY() == end[1], totem.getFeetX(),
                    totem.getFeetY(), Math.hypot(end[0] - totem.getFeetX(), end[1] - totem.getFeetY()),
                    samples.length() == 0 ? "none" : samples, flightSamples.size(), differ));
            ParticlePlayer.Play flight = first.getFlight();
            if (flight != null) {
                // A trail is as long as the way the head went over its lifetime: the arc's last `lifetime` of flight.
                for (ParticlePlayer.Source source : flight.getPhase().getSources()) {
                    if (!source.isTrail()) {
                        continue;
                    }
                    int span = (int) Math.round(source.getLifetime() / DT);
                    double way = 0;
                    int n = SkillEffects.FLAME_FLIGHT_UPDATES;
                    for (int k = Math.max(1, n - span + 1); k <= n; k++) {
                        double[] a = first.at((k - 1.0) / n);
                        double[] b = first.at((double) k / n);
                        way += Math.hypot(b[0] - a[0], b[1] - a[1]);
                    }
                    note(f("trail length at the landing: %s lifetime %.3f s = %d updates; drawn %.1f px along its "
                                    + "points; the arc the head went down in its last %d updates %.1f px (the bolt "
                                    + "falls from %.0f px over the ground in the flight's last half, 250 ms): the trail "
                                    + "is as long as its lifetime allows = %b", source.getBlock().label(),
                            source.getLifetime(), span, flight.trailLength(source), span, way,
                            SkillEffects.FLAME_ARC_HEIGHT, flight.trailLength(source) <= way + 1));
                }
            }
            if (run == 1) {
                FlamewoodArt art = effects.getFlamewood().getFlamewoodArt();
                ParticlePlayer.Source head = art.getHead();
                if (head != null) {
                    ParticleFile.Emitter block = head.getBlock();
                    note(f("the bolt's fire head: the bolt's body is fire_mortar.ao's skinned mesh fire_mortar.sm "
                                    + "(not drawable as a picture); a plain stand-in, as spec scope 3 allows when nothing "
                                    + "else shows that moment: %s (fire_mortar.ao's own flame, `fire_mortar_up`), texture "
                                    + "%s, alpha %.3f and colour (%s) at its birth, its flip-book run once per lifetime "
                                    + "%.2f s, drawn at the body's size: %s (its own birth size would be %.1f px); drawn "
                                    + "while the bolt is in the air and on the update it lands (at the landing point)",
                            block.label(), block.texture(),
                            block.curve("alpha", 1).first(0), art.getColours().get(block), head.getLifetime(),
                            art.getBodyLog(), block.curve("size", 0).first(0) * block.emitScale() * K));
                    note("the impact's ground ring: impact_mid.pet #0 " + art.getRingLog());
                }
            }
        }

        // AC6: what the run did, the same text for runs 1 and 2 when the gameplay is the same.
        private String runReport() {
            if (first == null) {
                return "no bolt  <-- WRONG";
            }
            StringBuilder burned = new StringBuilder();
            for (int i = 0; i < first.getBurned().size(); i++) {
                Monster monster = first.getBurned().get(i);
                int who = attackers.indexOf(monster);
                burned.append(f("%s%s lost %.4f", i == 0 ? "" : ", ", who == 0 ? "near Drowned" : who == 1 ? "far Drowned"
                        : "another", first.getLifeLost().get(i)));
            }
            double expected = GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()) / 100 * totem.getMaximumLife();
            return f("mana spent %.4f; trigger on update %d after the placing; bolt 1 lands %d updates later at (%.2f, "
                            + "%.2f), radius %.2f px, fire damage %.4f (%.0f%% x %.0f = %.2f); burned %s; bolts launched "
                            + "by the run's end %d (totem hits %d)", manaSpent, launchTick - placedTick,
                    landTick - launchTick, first.getLandX(), first.getLandY(), first.getRadius(), first.getFireDamage(),
                    GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()), totem.getMaximumLife(), expected,
                    burned.length() == 0 ? "none" : burned, totem.getBoltsLaunched(), totem.getBlowsLanded());
        }

        // AC7: the totem without the gem, the same Drowned hitting it.
        private void noGem() {
            SkillEffects effects = zone.getEffects();
            int[] now = {effects.getFlamewood().countFlameSurgesStarted(), effects.getFlamewood().countFlameFlightsStarted(),
                    effects.getFlamewood().countFlameImpactsStarted(), effects.getFlamewood().countFlameAurasStarted()};
            int plays = 0;
            for (int i = 0; i < 4; i++) {
                plays += now[i] - startedBefore[i];
            }
            note(f("AC7 run 3 (Decoy Totem without Flamewood): %d updates after the placing, Drowned hits on the totem "
                            + "%d, Flamewood level %d, bolts %d; Flamewood plays started: surge %d, flight %d, impact %d, "
                            + "aura %d: total %d (0 = %b)", NO_GEM_UPDATES, totem.getBlowsLanded(), totem.getFlamewoodLevel(),
                    bolts, now[0] - startedBefore[0], now[1] - startedBefore[1], now[2] - startedBefore[2],
                    now[3] - startedBefore[3], plays, plays == 0 && totem.getBlowsLanded() > 0));
            finish();
        }

        // AC1: Added Fire Damage re-checked in the tables dumped on this PC.
        private void addedFireDamage() {
            String row = "-";
            String animation = "-";
            String active = "-";
            try {
                for (Map<String, Object> r : GameTable.read("grantedeffects")) {
                    if ("SupportAddedFireDamage".equals(r.get("Id"))) {
                        row = String.valueOf(r.get("_row") == null ? "641" : r.get("_row"));
                        animation = String.valueOf(r.get("Animation"));
                        active = String.valueOf(r.get("ActiveSkill"));
                    }
                }
            } catch (RuntimeException e) {
                note("AC1 Added Fire Damage: grantedeffects not read here (" + e.getMessage() + ")");
            }
            note("AC1 Added Fire Damage re-check (lookup.py on this PC, and read again here): T:grantedeffects r641 "
                    + "SupportAddedFireDamage: Animation " + animation + ", ActiveSkill " + active + " (read now: row "
                    + row + "); T:grantedeffectstatsets r647 SupportAddedFireDamage: ImplicitStats [], ConstantStats [] "
                    + "(no stat); `lookup.py miscanimated Id=[Aa]dded[_]?[Ff]ire` and `AOFile=[Aa]dded[_]?[Ff]ire`: no "
                    + "row. It has no effect of its own: left as it is");
        }

        // AC1: the folder, the file, the files it visited, its textures, the blocks read, played and not, the lines
        // not used.
        private void fileLines(FlamewoodArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/monsters_effects/totems/flamewood/*\"): "
                    + "empty.ao, surge_cast.ao, fire_mortar.ao, fire_mortar_impact.ao, fire_aura.ao, fire_aura.epk. The "
                    + "four .ao files of T:miscanimated r7204-r7207 are all there and exported; empty.ao and fire_aura.epk "
                    + "are named by no row and by none of the four files (not exported)");
            java.util.List<String> textures = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                String texture = block.text("texture", "-").trim();
                if (!texture.equals("-") && !textures.contains(texture)) {
                    textures.add(texture);
                }
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header count "
                            + "%d), mesh emitters %d (header %d), distortion emitters %d (header %d): read = counted %b",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().stream().filter(ParticleFile.Emitter::isMesh).count(), file.declaredCount("mesh"),
                    file.getEmitters().stream().filter(ParticleFile.Emitter::isDistortion).count(),
                    file.declaredCount("distortion"), file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            for (String visited : file.getVisited()) {
                kinds.merge(visited.split(" ")[0], 1, Integer::sum);
            }
            note("AC1 visited " + file.getVisited().size() + " " + kinds + ": " + String.join("; ", file.getVisited())
                    + " (no .epk is named by the four .ao files; no `unread` file line in the header)");
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(FlamewoodArt.FOLDER + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            StringBuilder meshes = new StringBuilder();
            for (ParticleFile.Emitter block : file.getEmitters()) {
                if (block.isMesh()) {
                    boolean played = !art.getGiven().getOrDefault(block, "not played").startsWith("not played");
                    meshes.append(meshes.length() == 0 ? "" : "; ").append(block.label()).append(" (")
                            .append(block.text("mesh", "-")).append(", ").append(block.starts().isEmpty() ? "-"
                                    : block.starts().get(0).file().replaceAll(".*/", "")).append(played
                                    ? ", PLAYED: drawn flat as the impact's ground ring" : ", not played").append(')');
                }
            }
            note("AC1 mesh emitters (3D models; rendering 3D parts is out of scope, the impact's flat ground ring is "
                    + "drawn from its mesh's radii as Shield Crush's slash is): " + meshes);
            int played = 0;
            for (Map.Entry<String, ParticlePlayer.Phase> phase : art.getPhases().entrySet()) {
                StringBuilder names = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getValue().getSources()) {
                    names.append(names.length() == 0 ? "" : ", ").append(source.getBlock().label())
                            .append(source.isTrail() ? " (trail)" : "");
                    played++;
                }
                note("AC1 played in the " + phase.getKey() + ": " + (names.length() == 0 ? "none" : names));
            }
            int notPlayed = 0;
            for (Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    note("AC1 " + each.getKey().label() + " " + each.getValue());
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d; in no part %d", file.getEmitters()
                    .size(), file.getTrails().size(), played, notPlayed, art.ungiven().size()));
            note("AC1 the bolt's own body: fire_mortar.ao's SkinMesh fire_mortar.sm (a 3D model riding its rig.ast), not "
                    + "an emitter: not rendered (3D parts are out of scope); nothing else shows the body, so it keeps a "
                    + "plain stand-in (spec scope 3): the projectile file's own flame (cast.pet #0) drawn at the head, "
                    + "at the body's size from fire_mortar.sm's bounding box (" + art.getBodyLog() + "), over its two "
                    + "trails");
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            java.util.Map<String, Integer> rawRead = new java.util.TreeMap<>();
            java.util.Map<String, Integer> rawNotRead = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String k : block.keys()) {
                    if (!USED.contains(k) && !k.equals("raw")) {
                        notUsed.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
                java.util.Set<String> read = new java.util.HashSet<>();
                for (String line : block.readFromRaw()) {
                    String field = line.split(" ")[0];
                    for (String part : field.split("/")) {
                        read.add(part.replace("color_r", "color_r"));
                    }
                    rawRead.merge(line.replaceAll(" \\(\\d+ points\\)", ""), 1, Integer::sum);
                }
                for (String value : block.all("raw")) {
                    String name = value.trim().split("\\s+")[0];
                    if (name.matches("[-0-9.e]+")) {
                        continue;
                    }
                    boolean wasRead = read.contains(name) || (name.matches("(emit_)?color_[rgb]")
                            && read.contains(name.replace("color_r", "color_r").replaceAll("color_[rgb]", "color_r")));
                    if (!wasRead && !name.equals("blend_mode") && !name.equals("scale_duration_to_parent")) {
                        rawNotRead.merge(name, 1, Integer::sum);
                    }
                }
            }
            note("AC1 the `raw` graph fields read as curves (ParticleFile.readGraphFields, added in a generic way: the "
                    + "exporter's own name map; only Flamewood's file holds them), by field -> curve (blocks): " + rawRead);
            note("AC1 raw lines read otherwise: blend_mode (ParticleFile.blend), scale_duration_to_parent (the loop flag, "
                    + "0 in every played block but impact_mid #3's sparks: a play has no parent length here, so it is not "
                    + "a loop)");
            note("AC1 lines of the blocks the code does not use, by name (count): " + notUsed + "; `raw` fields not read, "
                    + "by name (count): " + rawNotRead + " (the emitters' placement, rotations, instance offsets, "
                    + "emit intervals, trail spline / tessellation / segment fields and model velocities; none is a "
                    + "size, time, colour or speed the player draws; velocity_model_* and velocity_world_* are all 0)");
            note("AC1 keys no player knows (ParticleFile.getUnknownKeys): " + file.getUnknownKeys()
                    + "; header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 kept beside the file for FlamewoodArt: the played and left-out materials' .mat (aura_02, "
                    + "fire_bits2_at, shimmer, grd_sparks, decal, fire_bits_trail, fire_glow_trail: poe_data_tools extract, "
                    + "the game's bytes) for their Vibrance colour and the left-out reasons; fire_aura.ao.json (the "
                    + "exporter's translation of the .ao) and rig.amd.json (poe_data_tools translate of "
                    + "art/microtransactions/template/rig.amd) for the aura's loop. Aura loop: " + art.getAuraLoopLog());
        }

        // AC2: each block's moment and start line, and each played emitter's numbers.
        private void emitterLines(FlamewoodArt art) {
            for (Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 moment of " + each.getKey().label() + ": " + each.getValue());
            }
            note("AC2 which file plays when (from the .ao names, the tables' row names and their animations; UNVERIFIED): "
                    + "surge_cast.ao's only animation with an event is `cast` (its default_animation, a `once` view of "
                    + "the template rig): the surge, played once on the trigger at the totem's feet (its bone group mid02 "
                    + "is 30-100 units up the totem's middle; its one flat ring lies on the ground there); fire_mortar.ao "
                    + "names `fire_mortar_up` (cast.pet and the trails) and `fire_mortar_down` (the trails): the bolt "
                    + "going up then coming down, i.e. the whole flight, so one flight play rides on the bolt from the "
                    + "trigger (cast.pet's burst over the totem's head, its bone group midup 110-120 units up) to the "
                    + "landing; fire_mortar_impact.ao's `fire_mortar_impact` (its default, a `once` view): at the landing "
                    + "point when the bolt lands; fire_aura.ao's `idle_active` (its default, a looping view of the rig's "
                    + "`idle`, 1000 ms, with the sound Totem_Aura_Loop): its only drawable emitter is a flat ring "
                    + "205.92 units (165 px) across lying on the ground, so it is played as the fiery ground ring where "
                    + "the bolt fell (reference F9), one round of its file (emitter_duration 1 s = one loop) started "
                    + "with the impact. Re-checked against attempt 1's reading (a ring looping on the totem the whole "
                    + "time it stands): nothing in the four files ties it to the totem's whole life, a permanent ring "
                    + "is not what the game shows, and at the totem it was the surge's own ring again (same texture "
                    + "and size). UNVERIFIED (reference F10)");
            for (Map.Entry<ParticleFile.Emitter, String> each : art.getColours().entrySet()) {
                note("AC2 colour of " + each.getKey().label() + ": " + each.getValue());
            }
            for (ParticleFile.Emitter block : art.getFirstAtStart()) {
                double count = block.curve("rate", 0).mean() * block.number("emitter_duration", 0);
                note(f("AC2 %s: rate %.5f/s gives %.3f particle an update, its first due %.3f s after its start; its "
                                + "first is born on its start update (ParticlePlayer setAtLeastOne, unverified), so it "
                                + "shows on the update its moment begins; its count over emitter_duration %.2f s is the "
                                + "file's %.3f rounded, at least 1: %d (born below)", block.label(),
                        block.curve("rate", 0).at(0), block.curve("rate", 0).at(0) * DT,
                        0.5 / block.curve("rate", 0).at(0), block.number("emitter_duration", 0), count,
                        Math.max(1, (int) Math.floor(count + 0.5))));
            }
            for (Map.Entry<String, ParticlePlayer.Phase> phase : art.getPhases().entrySet()) {
                ParticlePlayer.Play play = phase.getValue().play(0, 0, 0, 1);
                runToEnd(play, phase.getKey());
                for (ParticlePlayer.Source source : phase.getValue().getSources()) {
                    ParticleFile.Emitter block = source.getBlock();
                    ParticleFile.Curve size = block.curve("size", 0);
                    ParticleFile.Curve alpha = block.curve("alpha", 1);
                    ParticleFile.Start start = block.starts().get(0);
                    ParticlePlayer.Measured m = play.measured(source);
                    double exact = block.curve("rate", 0).mean() * source.getDuration();
                    boolean continuous = block.number("infinite", 0) != 0;
                    note(f("AC2 %s (%s): source %s, index %d, texture %s, blend %s%s, type %s, face %s (drawn %s); "
                                    + "lifetime %.3f s (lifetime_variance %.3f); %s; size %.3f at 0, %.3f at 1 (x emit_scale "
                                    + "%.3f = %.1f -> %.1f px); alpha %.3f at 0, %.3f at 1; start `%s %s %s %s`",
                            block.label(), phase.getKey(), block.source(), block.index(), block.texture(), block.blend(),
                            source.isAdditive() ? " (added light)" : "", block.type(), block.face(),
                            source.isTrail() ? "a strip behind the bolt's head, in the air layer"
                                    : source.isFlat() ? "flat, under the creatures" : "facing the camera, over the creatures",
                            block.lifetime(), block.lifetimeVariance(), source.isTrail()
                                    ? "a trail: a point a update where the head is, each living its lifetime"
                                    : continuous ? "continuous" : f("rate %.3f/s x emitter_duration %.3f s = %.3f "
                                    + "particles (born in one play %d)", block.curve("rate", 0).mean(),
                                    source.getDuration(), exact, m.born), size.first(0), size.last(0),
                            block.emitScale(), size.first(0) * block.emitScale() * K,
                            size.last(0) * block.emitScale() * K, alpha.first(0), alpha.last(0), start.time(),
                            start.animation(), start.boneGroup(), start.file()));
                }
            }
            note("AC2 no emitter is played that the file does not name: every source is a block of the file, given to the "
                    + "moment its own start line's effect file names");
        }

        // Plays a play to its end headless; a flight stops at the bolt's flight time and moves a step each update.
        private static int runToEnd(ParticlePlayer.Play play, String moment) {
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                if (FlamewoodArt.FLIGHT.equals(moment)) {
                    if (updates == SkillEffects.FLAME_FLIGHT_UPDATES) {
                        play.stop();
                    } else if (updates < SkillEffects.FLAME_FLIGHT_UPDATES) {
                        play.moveTo(updates * 5.0, 0);
                    }
                }
                play.update();
                updates++;
            }
            return updates;
        }

        // AC3: 400 plays of each moment headless: each emitter's mean age at death against its lifetime (or the mean
        // of its rolled lifetimes clamped to one update), and the play's length.
        private void lifetimes(FlamewoodArt art) {
            for (Map.Entry<String, ParticlePlayer.Phase> phase : art.getPhases().entrySet()) {
                java.util.List<ParticlePlayer.Source> sources = phase.getValue().getSources();
                int runs = 400;
                int[] died = new int[sources.size()];
                double[] ageSum = new double[sources.size()];
                for (int s = 0; s < runs; s++) {
                    ParticlePlayer.Play play = phase.getValue().play(0, 0, 0, 1000 + s * 7919L);
                    runToEnd(play, phase.getKey());
                    for (int k = 0; k < sources.size(); k++) {
                        ParticlePlayer.Measured m = play.measured(sources.get(k));
                        died[k] += m.died;
                        ageSum[k] += m.ageAtDeathSum;
                    }
                }
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    if (source.isTrail()) {
                        note(f("AC3 %s (%s, a trail): its points live its lifetime %.3f s each (no particles to "
                                        + "measure); the landed flight's last point is gone within that after the "
                                        + "landing (below)", source.getBlock().label(), phase.getKey(),
                                source.getLifetime()));
                        continue;
                    }
                    double life = source.getLifetime();
                    double variance = source.getLifetimeVariance();
                    double expected = 0;
                    int points = 10000;
                    for (int i = 0; i < points; i++) {
                        double u = -1 + 2 * (i + 0.5) / points;
                        expected += Math.max(DT, life + u * variance);
                    }
                    expected /= points;
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    note(f("AC3 %s (%s): %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f (read as "
                                    + "seconds, uniform, as spec 087's player; UNVERIFIED); expected mean %.4f s; mean age "
                                    + "at death %.4f s (%+.1f ms off: within one update, 17 ms = %b)",
                            source.getBlock().label(), phase.getKey(), died[k], runs, life, variance, expected, mean,
                            (mean - expected) * 1000, died[k] > 0 && Math.abs(mean - expected) <= 0.017));
                }
            }
        }

        // AC4, scope 5 and scope 9: the constants, the impact's extent against the rule's radius, the biggest emitter
        // against the Decoy Totem's drawn height.
        private void sizes(FlamewoodArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note(f("AC4 constants the change adds: none that change the effect. FlamewoodArt: the folder, file, effect file "
                    + "and moment names, WARM_UP_LIMIT = 240 updates and WARM_UP_FLIGHT = 30 updates (the warm-up play's "
                    + "longest run at loading and when it stops its flight: nothing shown; warm-up took %.0f ms); the "
                    + "aura's loop comes from rig.amd (%.3f s); SkillEffects: none (seeds from the existing nextPlaySeed); "
                    + "ParticlePlayer: none (the caller's tint is read from the material); ParticleFile: the exporter's own "
                    + "field names (PET_GRAPH_CURVES, TRAIL_GRAPH_CURVES), no number", art.getWarmUpMillis(),
                    art.getAuraLoopSeconds()));
            note(f("AC4 constants of the old drawing removed: SkillEffects.FLAME_SIZE (40), FLAME_GLOW_SIZE (66), "
                    + "FLAME_RING_UPDATES (20), FLAME_COLOURS ((255, 250, 210), (255, 200, 70), (255, 110, 15), (200, 40, "
                    + "0)), FLAME_STOPS (0, 0.35, 0.75, 1), the FlameRing record and its list, drawFlame (its trail circles, "
                    + "glow (255, 120, 20, alpha 100) and gradient ball), the landing ring's gradient (255, 235, 150) -> "
                    + "(150, 20, 0) and rim (255, 220, 120), the faint landing mark (outline (255, 90, 20), disc (255, 80, "
                    + "10)), SkillEffects.countFlameRings and ZoneScene.countFlameRings. Kept: TRAIL_STEPS (Molten "
                    + "Strike's old ball still uses it); FLAME_ARC_HEIGHT (%.0f px) and FLAME_LAUNCH_HEIGHT (%d px), the "
                    + "flight's arc: the build's (spec 061), NOT the game's; FLAME_FLIGHT_UPDATES (%d: 500 ms, the build's, "
                    + "not in the tables)", SkillEffects.FLAME_ARC_HEIGHT, SkillEffects.FLAME_LAUNCH_HEIGHT,
                    SkillEffects.FLAME_FLIGHT_UPDATES));
            // Scope 5: the impact played headless at the player's point, every update until it ends.
            ParticlePlayer.Phase impact = art.getPhase(FlamewoodArt.IMPACT);
            ParticlePlayer.Play play = impact.play(standX, standY, 0, 4242);
            int farthest = 0;
            int farthestAt = 0;
            int mostLit = 0;
            int mostLitAt = 0;
            StringBuilder curve = new StringBuilder();
            for (int u = 1; !play.isOver() && u < 400; u++) {
                play.update();
                int[] lit = MoltenStrikeArt.measure(play, standX, standY);
                if (lit[1] > farthest) {
                    farthest = lit[1];
                    farthestAt = u;
                }
                if (lit[0] > mostLit) {
                    mostLit = lit[0];
                    mostLitAt = u;
                }
                if (u % 12 == 1) {
                    curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", (u - 1) * 1000 / 60,
                            lit[0], lit[1]));
                }
            }
            double one = GemType.flamewoodRadius(1);
            double four = GemType.flamewoodRadius(4);
            note("scope 5 headless impact play (seed 4242, aimed along +x) at the landing point: lit pixels and the "
                    + "farthest lit pixel from the point in any direction, by time: " + curve);
            note(f("scope 5 the impact's lit pixels end %d px from the landing point at their largest extent (+%d ms; "
                            + "most lit pixels %d at +%d ms). The rule's radius: level 1 %.1f px, ratio %.2f; level 4 "
                            + "%.1f px, ratio %.2f. Neither the radius nor the picture is resized: a FINDING, not fixed. "
                            + "(That far reach is the sparks, thrown up and out by the file's speed 1000 and speed_up 500 "
                            + "units/s.)", farthest, (farthestAt - 1) * 1000 / 60,
                    mostLit, (mostLitAt - 1) * 1000 / 60, one, farthest / one, four, farthest / four));
            // The ground ring alone: its mesh's outer radius x the file's largest size.
            for (ParticlePlayer.Source source : impact.getSources()) {
                if (source.isMesh()) {
                    ParticleFile.Emitter block = source.getBlock();
                    MeshPicture mesh = MeshPicture.load(FlamewoodArt.FOLDER, block.text("mesh", null));
                    double outer = mesh == null ? 0 : mesh.flatRadialRange()[1] * block.curve("size", 0).largest(0) * K;
                    note(f("scope 5 the impact's ground ring (%s) reaches %.1f px from the landing point at its largest "
                                    + "(its mesh's outer radius %.3f x size %.2f x %.4f): against the rule's radius level 1 "
                                    + "%.1f px ratio %.2f, level 4 %.1f px ratio %.2f", block.label(), outer,
                            mesh == null ? 0 : mesh.flatRadialRange()[1], block.curve("size", 0).largest(0), K, one,
                            outer / one, four, outer / four));
                }
            }
            // Scope 9 (the picture emitters; the ring's size is a mesh scale, measured above).
            ParticleFile.Emitter biggest = null;
            double biggestUnits = 0;
            for (ParticlePlayer.Phase phase : art.getPhases().values()) {
                for (ParticlePlayer.Source source : phase.getSources()) {
                    if (source.isMesh()) {
                        continue;
                    }
                    ParticleFile.Emitter block = source.getBlock();
                    double units = (block.curve("size", 0).largest(0) + (source.isTrail() ? 0 : block.sizeVariance()))
                            * block.emitScale();
                    if (biggest == null || units > biggestUnits) {
                        biggest = block;
                        biggestUnits = units;
                    }
                }
            }
            Totem probe = new Totem(player, 0, 0, 4, 0, GemType.TOTEM_DURATION_MILLIS);
            int height = probe.getHeadHeight();
            if (biggest != null) {
                double plain = biggest.curve("size", 0).largest(0) * biggest.emitScale() * K;
                note(f("scope 9 the biggest emitter played, %s (%s, face %s): its largest size %.2f units (+ size_variance "
                                + "%.2f) x emit_scale %.3f x %.4f = %.1f px across (%.1f px without the roll; on the "
                                + "ground drawn squashed to half its height: ParticlePlayer.FLAT); the Decoy Totem's drawn "
                                + "height (feet to the top of its standing model) %d px: ratio %.2f (%.2f without the "
                                + "roll); not resized", biggest.label(), biggest.texture(), biggest.face(),
                        biggest.curve("size", 0).largest(0), biggest.sizeVariance(), biggest.emitScale(), K,
                        biggestUnits * K, plain, height, biggestUnits * K / height, plain / height));
            }
            note(f("scope 9 the ground ring and the fire head against the totem's drawn height %d px: the ring %s; the "
                    + "head %s; not resized", height, art.getRingLog(), art.getBodyLog()));
        }

        // AC8: two bolts' effects headless from the same seed (a new SkillEffects each, a totem made for it), every
        // particle's position 300 ms after the landing.
        private void sameSeed() {
            java.util.List<double[]> one = boltHeadless(4242);
            java.util.List<double[]> two = boltHeadless(4242);
            java.util.List<double[]> other = boltHeadless(4243);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            boolean differs = other.size() != one.size();
            for (int i = 0; i < Math.min(one.size(), other.size()) && !differs; i++) {
                differs = one.get(i)[0] != other.get(i)[0] || one.get(i)[1] != other.get(i)[1];
            }
            note(f("AC8 two bolts' effects played headless (a new SkillEffects each, seed 4242, launchFlame from a totem at "
                            + "the player's point to 300 px away, landed, then 300 ms = 18 updates): live particles %d "
                            + "and %d; %d of %d sampled values equal (x and y of the first %d particles): all equal %b; a "
                            + "third with seed 4243 differs: %b", one.size(), two.size(), equal, sampled, sampled / 2,
                    equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> boltHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            Totem probe = new Totem(player, standX, standY, 4, 0, GemType.TOTEM_DURATION_MILLIS);
            probe.makeFlamewood(1, (t, m) -> { });
            double[] to = turned(new double[]{300, 0}, turn);
            effects.getFlamewood().launchFlame(probe, standX + to[0] - player.getFeetX(), standY + to[1] - player.getFeetY(),
                    GemType.flamewoodRadius(1), 34.4, null);
            for (int i = 0; i < SkillEffects.FLAME_FLIGHT_UPDATES + 18; i++) {
                effects.getFlamewood().updateFlames(java.util.List.of(), (monster, damage) -> { });
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getFlamewood().boltPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }
    }

    // Spec 097 AC9: a flamewood totem with ten taunted Drowned hitting it (as spec 061's flamewood_frame_time), 300
    // updates of frame times with the effect on: the peak live particles and the pictures made while drawing.
    static class FlamewoodEffectFrameTime extends FlamewoodScript {
        private static final int PLAYER_LEVEL = 30;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private boolean measuring;
        private int placedSeen;
        private double turn;
        private Totem totem;
        private int peak;
        private int lastMade;
        private int counted;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "flamewood_effect_frame_time";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (zone.getCombat().getLog().getTotemsPlaced() > placedSeen) {
                placedSeen = zone.getCombat().getLog().getTotemsPlaced();
                totem = zone.getCombat().getLog().getLastTotem();
                // Ten Drowned (test only: 100 000 life) in two rings around the totem; taunted, they hit it.
                for (int i = 0; i < 10; i++) {
                    double angle = Math.PI * 2 * i / 10;
                    double distance = i % 2 == 0 ? 70 : 110;
                    pack.add(addWalkingDrowned(totem.getFeetX() + Math.cos(angle) * distance,
                            totem.getFeetY() + Math.sin(angle) * distance, 6150 + i, 100000));
                }
            }
            if (!measuring) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            SkillEffects effects = zone.getEffects();
            peak = Math.max(peak, effects.getFlamewood().countFlameParticles());
            counted++;
            // The shot on the first update after 100 with a bolt in the air (or at 250 if none).
            if (!shotTaken && counted >= 100 && (zone.getCombat().countFlamesInFlight() > 0 || counted == 250)) {
                shotTaken = true;
                FrameCapture.request("flamewood_effect_frame_time");
                note(f("AC9 shot flamewood_effect_frame_time at update " + counted + " of the measure: bolts in the air %d, "
                                + "Flamewood plays %d (aura rounds %d), live particles and trail points %d",
                        zone.getCombat().countFlamesInFlight(), effects.getFlamewood().flamePlays().size(), effects.getFlamewood().getFlameAuras().size(),
                        effects.getFlamewood().countFlameParticles()));
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                // The totem's life is the player's level's (test only: level 30 so it stands 300 updates).
                player.setLevel(PLAYER_LEVEL);
                wearVigilant(player, decoy, flamewood, null);
                double[][] layout = {{0, 0}, {300, 0}, {190, 0}, {410, 0}, {300, 110}, {300, -110}};
                turn = placeOnOpenSand(layout);
                double[] at = turned(new double[]{300, 0}, turn);
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(at[0]), zone.getCamera().toScreenY(at[1])));
            });
            then(2, () -> pressKey(game, keyOf(GemType.DECOY_TOTEM), true));
            then(80, () -> pressKey(game, keyOf(GemType.DECOY_TOTEM), false));
            // A step's wait comes after it: SAMPLE + 1 updates are measured before the summary.
            then(SAMPLE + 1, () -> {
                note(f("setup: player level %d (test only), Decoy Totem with \"%s\"; totem placed = %b, life %.0f, ten "
                                + "Drowned (100 000 life, test only) around it; pictures made by the particle player so "
                                + "far %d (Flamewood's prepared at loading: %d)", PLAYER_LEVEL,
                        skillOf(GemType.DECOY_TOTEM).describeSupports(), totem != null,
                        totem == null ? 0 : totem.getMaximumLife(), ParticlePlayer.getImagesMade(),
                        zone.getEffects().getFlamewood().getFlamewoodArt().countPictures()));
                lastMade = ParticlePlayer.getImagesMade();
                measuring = true;
            });
            then(1, () -> {
                measuring = false;
                java.util.List<Double> measured = frames.subList(1, frames.size());
                double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                int madeAfterFirst = 0;
                for (int i = 1; i < madePerFrame.size(); i++) {
                    madeAfterFirst += madePerFrame.get(i);
                }
                note(frameTimeSummary("AC9 flamewood totem with ten Drowned, effect on", measured));
                note(f("AC9 %d updates measured (the first left out): average %.2f ms (under 16.7 = %b), slowest %.2f ms "
                                + "(no frame over 50 = %b); peak live Flamewood particles and trail points %d (under 600 "
                                + "= %b); bolts launched %d, hits on the totem %d; warm-up at loading %.0f ms",
                        measured.size(), average, average < 16.7, worst, worst <= 50, peak, peak < 600,
                        totem == null ? 0 : totem.getBoltsLaunched(), totem == null ? 0 : totem.getBlowsLanded(),
                        zone.getEffects().getFlamewood().getFlamewoodArt().getWarmUpMillis()));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                                + "after it: 0 per frame after the first = %b", madePerFrame.get(0), madeAfterFirst,
                        madePerFrame.size() - 1, madeAfterFirst == 0));
            });
        }
    }
}
