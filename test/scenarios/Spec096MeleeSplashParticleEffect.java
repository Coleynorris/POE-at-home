package scenarios;

import Exile.actors.Creature;
import Exile.combat.GemType;
import Exile.effects.MeleeSplashArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec057MeleeSplashLifetap.SplashLifetapScript;
import scenarios.Spec095ShieldCrushParticleEffect.ShieldCrushEffect;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 096-melee-splash-particle-effect:
// Play Melee Splash's area effect from the game's particle data.
public final class Spec096MeleeSplashParticleEffect {
    private Spec096MeleeSplashParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("melee_splash_effect", MeleeSplashEffect::new);
        registry.register("melee_splash_effect_frame_time", MeleeSplashEffectFrameTime::new);
    }

    // Spec 096: Melee Splash's effect from the game's particle file (MeleeSplashArt). The Marauder with the kit's
    // Driftwood Club, Heavy Strike linked to Melee Splash level 1, on open Strand sand strikes one standing Drowned
    // 120 px away with two more within the splash radius of it; once with the effect on, once with it off, both
    // from the same seeds; then once with Ancestral Call added (several splash centres in one swing: AC7).
    static class MeleeSplashEffect extends SplashLifetapScript {
        private static final long SEED = 96;
        private static final double LIFE = 400;
        private static final double[][] LAYOUT = {{120, 0},
                {120 + 60 * Math.cos(Math.toRadians(80)), 60 * Math.sin(Math.toRadians(80))},
                {120 + 70 * Math.cos(Math.toRadians(-60)), 70 * Math.sin(Math.toRadians(-60))}};
        private static final String[] NAMES = {"the struck Drowned (120 px)", "neighbour A (60 px from it)",
                "neighbour B (70 px from it)"};
        // AC7's layout (Ancestral Call): two more Drowned behind the player, nearer than the neighbours (so its two
        // spirit strikes take them and the main strike still splashes both neighbours), far from every other.
        private static final double[][] BEHIND = {{-110, 20}, {-40, -115}};
        private static final int RUN_UPDATES = 150;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        // AC5's pictures: updates after the strike (0, 150, 400 ms and 1 s).
        private static final int[] SHOT_AT = {0, 9, 24, 60};
        private static final String[] SHOTS = {"melee_splash_a", "melee_splash_b", "melee_splash_c", "melee_splash_d"};
        // The block keys the live player (ParticlePlayer.Source, Phase.add) and MeleeSplashArt read; any other is not
        // used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh", "anim_play_once");
        private final Monster[] three = new Monster[3];
        private final java.util.List<Monster> extra = new java.util.ArrayList<>();
        private double standX;
        private double standY;
        private double turn;
        private int run;
        private int tick;
        private int pressTick;
        private int strikeTick = -1;
        private int playTick = -1;
        private int startedBefore;
        private int lastGoneTick = -1;
        // Updates after the press each of the three was first hurt (-1: not yet).
        private final int[] hitTick = {-1, -1, -1};
        private double manaBefore;
        private double manaAtStrike;
        private final String[] report = new String[4];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "melee_splash_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                splashGem.setGemLevelAndExperience(1, 0);
                linkHeavy(splashGem);
                moveToOpenSand(new double[][]{LAYOUT[0], LAYOUT[1], LAYOUT[2], BEHIND[0], BEHIND[1], {-51, -141},
                        {-101, -141}});
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] all = {LAYOUT[0], LAYOUT[1], LAYOUT[2], BEHIND[0], BEHIND[1]};
                turn = openTurn(all);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (int i = 0; i < 3; i++) {
                    double[] at = turned(LAYOUT[i], turn);
                    three[i] = addDrowned(at[0], at[1], 9601 + i, LIFE);
                }
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                StringBuilder where = new StringBuilder();
                for (int i = 0; i < 3; i++) {
                    where.append(f("%s%s at (%.0f, %.0f): %.1f px from the player, %.1f px from the struck one",
                            i == 0 ? "" : "; ", NAMES[i], three[i].getFeetX(), three[i].getFeetY(),
                            Math.hypot(three[i].getFeetX() - standX, three[i].getFeetY() - standY),
                            Math.hypot(three[i].getFeetX() - three[0].getFeetX(),
                                    three[i].getFeetY() - three[0].getFeetY())));
                }
                note(f("setup: the Strand, the Marauder at (%.0f, %.0f) on open sand, %s in the main hand (sockets %s), "
                                + "Melee Splash level %d (splash radius %.1f px, splash damage %.0f%%); three standing "
                                + "Drowned (life %.0f): %s; every attack roll forced to hit; skill effects and damage rolls "
                                + "seeded with %d at the start of each run", standX, standY, club.getName(), gemsOf(club),
                        splashGem.getGemLevel(), stats.splashRadius, stats.splashDamage, LIFE, where, SEED));
                SkillStats splashStats = stats.withDamageTimes(1 + stats.splashDamage / 100);
                note(f("AC6 the strike's hit range %.2f-%.2f, a splash hit's %.2f-%.2f: x%.4f and x%.4f (60%% = %b); each "
                                + "hit rolls its own damage in its range (spec 057), so a splash hit over the strike's "
                                + "rolled hit is not exactly 0.6", stats.minPhysical, stats.maxPhysical,
                        splashStats.minPhysical, splashStats.maxPhysical, splashStats.minPhysical / stats.minPhysical,
                        splashStats.maxPhysical / stats.maxPhysical,
                        Math.abs(splashStats.minPhysical / stats.minPhysical - 0.6) < 0.01
                                && Math.abs(splashStats.maxPhysical / stats.maxPhysical - 0.6) < 0.01));
                MeleeSplashArt art = zone.getEffects().getStrikeHits().getSplashArt();
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                sameSeed();
            });
            for (int r = 1; r <= 2; r++) {
                int thisRun = r;
                then(1, () -> {
                    run = thisRun;
                    MeleeSplashArt.setShown(thisRun == 1);
                    resetPlaces();
                });
                strike(thisRun);
            }
            then(1, () -> {
                MeleeSplashArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (the splashed monsters, each hit's damage, the hit "
                        + "updates, the mana, the lives after) = " + report[1].equals(report[2]));
                // AC7: Ancestral Call added, two more Drowned behind the player for its spirit strikes.
                run = 3;
                linkHeavyWith(splashGem, ancestralGem);
                resetPlaces();
                for (int i = 0; i < BEHIND.length; i++) {
                    double[] at = turned(BEHIND[i], turn);
                    extra.add(addDrowned(at[0], at[1], 9611 + i, LIFE));
                }
                note("AC7 run 3: Heavy Strike linked to \"" + skillOf(GemType.HEAVY_STRIKE).describeSupports() + "\" ("
                        + heavySockets() + "); two more Drowned behind the player at "
                        + f("%.1f and %.1f px", distanceFrom(extra.get(0), standX, standY),
                        distanceFrom(extra.get(1), standX, standY)) + " (Ancestral Call's "
                        + GemType.SPIRIT_STRIKES + " spirit strikes, " + (int) GemType.SPIRIT_STRIKE_MIN_DISTANCE + "-"
                        + (int) GemType.SPIRIT_STRIKE_RANGE + " px)");
            });
            strike(3);
            then(1, () -> placeMouse(MOUSE_AWAY));
        }

        private void resetPlaces() {
            player.respawn(standX, standY);
            paintGroundAround(zone, player);
            for (int i = 0; i < 3; i++) {
                double[] at = turned(LAYOUT[i], turn);
                three[i].placeAt(at[0], at[1]);
                three[i].refillLife();
            }
        }

        // One Heavy Strike at the struck Drowned, the seeds reset, then the run's report.
        private void strike(int thisRun) {
            then(20, () -> pointAtMonster(three[0]));
            then(2, () -> {
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                strikeTick = -1;
                playTick = -1;
                lastGoneTick = -1;
                java.util.Arrays.fill(hitTick, -1);
                startedBefore = zone.getEffects().getStrikeHits().getSplashesStarted();
                pressTick = tick;
                manaBefore = player.getMana();
                note(f("run %d: the effect %s (MeleeSplashArt.setShown(%b)); seeds reset to %d; lives %s", thisRun,
                        MeleeSplashArt.isShown() ? "on" : "off", MeleeSplashArt.isShown(), SEED, lives()));
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.HEAVY_STRIKE), false));
            then(RUN_UPDATES, () -> {
            });
            then(1, () -> report[thisRun] = runReport(thisRun));
        }

        private String lives() {
            return f("%.2f, %.2f, %.2f of %.0f", three[0].getLife(), three[1].getLife(), three[2].getLife(), LIFE);
        }

        private String nameOf(Monster monster) {
            int i = java.util.Arrays.asList(three).indexOf(monster);
            if (i >= 0) {
                return NAMES[i];
            }
            int j = extra.indexOf(monster);
            return j >= 0 ? "behind " + (j + 1) : "another monster";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (run == 0 || three[0] == null) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            for (int i = 0; i < 3; i++) {
                if (hitTick[i] < 0 && three[i].getLife() < LIFE) {
                    hitTick[i] = tick - pressTick;
                }
            }
            if (strikeTick < 0 && hitTick[0] >= 0) {
                strikeTick = tick;
                manaAtStrike = player.getMana();
                // Off the Drowned, so no name plate covers the shots (the strike is aimed already).
                placeMouse(MOUSE_AWAY);
            }
            if (playTick < 0 && effects.getStrikeHits().getSplashesStarted() > startedBefore) {
                playTick = tick;
                if (run == 3) {
                    centresLine();
                } else {
                    ParticlePlayer.Play play = effects.getStrikeHits().getLastSplash();
                    note(f("AC7 run %d: plays started on this update %d, on the strike's update = %b (strike update "
                                    + "%d, play update %d); centre (%.1f, %.1f), the struck Drowned's feet (%.1f, %.1f), "
                                    + "the player (%.1f, %.1f): on the struck one = %b, differs from the player = %b",
                            run, effects.getStrikeHits().getSplashesStarted() - startedBefore, playTick == strikeTick,
                            strikeTick - pressTick, playTick - pressTick, play.getX(), play.getY(), three[0].getFeetX(),
                            three[0].getFeetY(), player.getFeetX(), player.getFeetY(),
                            play.getX() == three[0].getFeetX() && play.getY() == three[0].getFeetY(),
                            Math.hypot(play.getX() - player.getFeetX(), play.getY() - player.getFeetY()) > 1));
                }
            }
            if (strikeTick < 0 || run == 3) {
                return;
            }
            int since = tick - strikeTick;
            double x = three[0].getFeetX();
            double y = three[0].getFeetY();
            if (run == 1) {
                for (int s = 0; s < SHOT_AT.length; s++) {
                    if (since == SHOT_AT[s] && taken.add(SHOTS[s])) {
                        FrameCapture.request(SHOTS[s]);
                        int[] lit = ShieldCrushEffect.lit(effects.getStrikeHits().getSplashPlays(), x, y, 0);
                        note(f("AC5 %s: +%d ms after the strike (%d updates): splash plays %d, live particles %d; lit "
                                        + "pixels of the effect drawn alone around the struck Drowned %d (farthest to the "
                                        + "right %d px)%s; lives %s", SHOTS[s], SHOT_AT[s] * 1000 / 60, SHOT_AT[s],
                                effects.getStrikeHits().countSplashPlays(), effects.getStrikeHits().countSplashParticles(), lit[0], lit[1],
                                SHOT_AT[s] == 9 ? f(" (lit at 150 ms = %b)", lit[0] > 0) : "", lives()));
                    }
                }
                double longest = effects.getStrikeHits().getSplashArt().getSplash().longestLife();
                if (lastGoneTick < 0 && playTick >= 0 && effects.getStrikeHits().countSplashPlays() == 0
                        && effects.getStrikeHits().countSplashParticles() == 0) {
                    lastGoneTick = tick;
                    int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                    int[] lit = ShieldCrushEffect.lit(effects.getStrikeHits().getSplashPlays(), x, y, 0);
                    note(f("AC3 the play's last particle gone %d updates after its start (update of the strike +%d); "
                                    + "the longest life (start + emitter_duration + lifetime + lifetime_variance) %.3f s = "
                                    + "%d updates, + 2 = %d: within = %b", tick - playTick, since, longest, limit - 2,
                            limit, tick - playTick <= limit));
                    note(f("AC6 after the last effect ended: live splash particles %d, plays %d, lit pixels %d: 0 = %b",
                            effects.getStrikeHits().countSplashParticles(), effects.getStrikeHits().countSplashPlays(), lit[0],
                            effects.getStrikeHits().countSplashParticles() == 0 && lit[0] == 0));
                }
                if (since == 60 + (int) Math.ceil(longest / DT)) {
                    int[] lit = ShieldCrushEffect.lit(effects.getStrikeHits().getSplashPlays(), x, y, 0);
                    note(f("AC5 at 1 s + the longest life (%d updates after the strike): lit pixels of the effect %d, "
                            + "live particles %d (0 expected = %b)", since, lit[0], effects.getStrikeHits().countSplashParticles(),
                            lit[0] == 0));
                }
            } else if (since == 9 && taken.add("melee_splash_no_effect")) {
                FrameCapture.request("melee_splash_no_effect");
                int[] lit = ShieldCrushEffect.lit(effects.getStrikeHits().getSplashPlays(), x, y, 0);
                note(f("AC5 melee_splash_no_effect: the effect off, +150 ms after the strike (as melee_splash_b): splash "
                                + "plays %d, particles %d, lit pixels %d; damage numbers SkillEffects holds %d; lives %s",
                        effects.getStrikeHits().countSplashPlays(), effects.getStrikeHits().countSplashParticles(), lit[0], effects.countNumbers(),
                        lives()));
            }
        }

        // AC7: the plays of the swing with Ancestral Call, each against its struck monster.
        private void centresLine() {
            SkillEffects effects = zone.getEffects();
            java.util.List<ParticlePlayer.Play> plays = effects.getStrikeHits().getSplashPlays();
            int started = effects.getStrikeHits().getSplashesStarted() - startedBefore;
            java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
            StringBuilder text = new StringBuilder();
            int own = 0;
            int hitCount = 0;
            for (PlayerCombat.Struck one : struck) {
                if (one.hit() != null) {
                    hitCount++;
                }
            }
            for (int p = Math.max(0, plays.size() - started); p < plays.size(); p++) {
                ParticlePlayer.Play play = plays.get(p);
                Monster at = null;
                for (PlayerCombat.Struck one : struck) {
                    if (one.monster().getFeetX() == play.getX() && one.monster().getFeetY() == play.getY()) {
                        at = one.monster();
                    }
                }
                own += at != null ? 1 : 0;
                text.append(f("; play %d centred (%.1f, %.1f) = the feet of %s, %.1f px from the player, age %d updates",
                        p - (plays.size() - started) + 1, play.getX(), play.getY(),
                        at == null ? "NO struck monster  <-- WRONG" : nameOf(at),
                        Math.hypot(play.getX() - player.getFeetX(), play.getY() - player.getFeetY()), play.getAge()));
            }
            StringBuilder splashed = new StringBuilder();
            for (PlayerCombat.Splashed one : zone.getCombat().getLog().getLastSplashed()) {
                splashed.append(splashed.length() == 0 ? "" : ", ").append(nameOf(one.monster())).append(" around ")
                        .append(nameOf(one.around()));
            }
            StringBuilder struckNames = new StringBuilder();
            for (PlayerCombat.Struck one : struck) {
                struckNames.append(struckNames.length() == 0 ? "" : ", ").append(nameOf(one.monster()))
                        .append(one.spirit() ? " (spirit strike)" : "");
            }
            note(f("AC7 the swing with Ancestral Call: struck %s (hit %d); splashed %s; splash plays started on this "
                            + "update %d (one per struck monster hit = %b), on the strike's update = %b; each centred on "
                            + "its own struck monster's feet: %d of %d%s; live splash plays %d",
                    struckNames, hitCount, splashed.length() == 0 ? "none" : splashed, started, started == hitCount,
                    playTick == strikeTick, own, started, text, effects.getStrikeHits().countSplashPlays()));
        }

        // AC6: what the strike did, the same text for both runs when the gameplay is the same.
        private String runReport(int thisRun) {
            if (strikeTick < 0) {
                return "run " + thisRun + ": no strike  <-- WRONG";
            }
            StringBuilder text = new StringBuilder(f("mana %.4f before the press, %.4f on the strike's update; strike "
                    + "on update +%d of the press", manaBefore, manaAtStrike, strikeTick - pressTick));
            java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
            for (PlayerCombat.Struck one : struck) {
                text.append(f("; struck %s: %s", nameOf(one.monster()),
                        one.hit() == null ? "missed" : f("%.4f physical", one.hit().total())));
            }
            for (PlayerCombat.Splashed one : zone.getCombat().getLog().getLastSplashed()) {
                text.append(f("; splashed %s around %s (%.1f px): %s", nameOf(one.monster()), nameOf(one.around()),
                        one.distance(), one.hit() == null ? "missed" : f("%.4f physical (x%.4f of the strike's)",
                                one.hit().total(), struck.isEmpty() || struck.get(0).hit() == null ? 0
                                        : one.hit().total() / struck.get(0).hit().total())));
            }
            text.append("; hit updates after the press:");
            for (int i = 0; i < 3; i++) {
                text.append(f(" %s +%d", NAMES[i], hitTick[i]));
            }
            text.append("; lives after ").append(lives());
            return text.toString();
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        private void fileLines(MeleeSplashArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(MeleeSplashArt.PARTICLE_FILE)) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("visited ")) {
                        visited.add(line.substring("visited ".length()));
                    } else if (line.startsWith("texture ") && !line.trim().equals("texture -")
                            && !textures.contains(line.substring("texture ".length()).trim())) {
                        textures.add(line.substring("texture ".length()).trim());
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 could not read " + MeleeSplashArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/supports/melee_splash/*\"): one file, "
                    + "metadata/effects/spells/supports/melee_splash/melee_splash.ao (T:miscanimated r3368 MeleeSplash)");
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d), meshes %d, distortions %d (header counts %d, %d): read = counted %b",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().stream().filter(ParticleFile.Emitter::isMesh).count(),
                    file.getEmitters().stream().filter(ParticleFile.Emitter::isDistortion).count(),
                    file.declaredCount("mesh"), file.declaredCount("distortion"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited) + " (no .epk, .trl: the .ao names "
                    + "two .pet files; no `unread` line in the file)");
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(MeleeSplashArt.FOLDER + texture)
                        != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            ParticlePlayer.Phase phase = art.getSplash();
            StringBuilder playing = new StringBuilder();
            for (ParticlePlayer.Source source : phase.getSources()) {
                playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
            }
            note(f("AC1 played %d: %s", phase.getSources().size(), playing));
            int notPlayed = 0;
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                notPlayed++;
                note("AC1 not played: " + left.getKey().label() + ": " + left.getValue());
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    note("AC1 not played (no part): " + each.getKey().label() + ": " + each.getValue());
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d; mesh emitters 0, distortion "
                            + "emitters 0 (none in the file); blocks in no part %d", file.getEmitters().size(),
                    file.getTrails().size(), phase.getSources().size(), notPlayed, art.ungiven().size()));
            for (String line : art.getRigLog()) {
                note("AC1 rig read: " + line);
            }
            note("AC1 the effect's rig, kept beside the file: melee_splash.ao.json (the exporter's translation of the .ao: "
                    + "AnimationController meleesplash.amd, skeleton meleesplash.ast, bone groups `line` = aux_midcircle "
                    + "aux_line and `circle` = aux_circle1 aux_midcircle aux_circle2), meleesplash.ast.json and "
                    + "meleesplash.amd.json (poe_data_tools translate of art/models/effects/supports/melee_splash/), "
                    + "meleesplash.ast.tracks.bin (the .ast's keyframes unpacked by "
                    + "C:/Projects/poe-extract/scripts/ast_tracks.py, game bytes). The folder also holds splash.fmt (a "
                    + "mesh no emitter names: not used)");
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String k : block.keys()) {
                    if (!USED.contains(k)) {
                        notUsed.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
            }
            note("AC1 lines of the blocks the code does not use, by name (count): " + notUsed);
            java.util.Map<String, Integer> raws = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String value : block.all("raw")) {
                    raws.merge(value.trim().split("\\s+")[0], 1, Integer::sum);
                }
            }
            note("AC1 of these: texture_game (the game path, a name only), stretch_variance (stretch read without a roll), "
                    + "offset (splash_circle's `offset 0 0.4`: its emitter's offset from its bone, not read; 0.4 units is "
                    + "under a pixel), emit_colour (white in all three), rotation_direction, flip_x / flip_y "
                    + "(the live player does not mirror); the `raw` lines (the exporter's unread fields), by name: " + raws
                    + " (splash_circle's raw distribute_distance 66 is not read: what it spaces is unverified); keys no "
                    + "player knows (ParticleFile.getUnknownKeys): " + file.getUnknownKeys());
            note("AC1 header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 added to the reader, generically (spec 096 scope 2): ParticlePlayer.RigRing and Source.setRing: a "
                    + "CircleEmitter's particles born on its circle on the effect's rig (before: at its centre, radius 0) "
                    + "and sent out through their birth point; the rig read by the existing EffectRig. No other skill "
                    + "sets a ring: their circle emitters are unchanged. Source.setPlayOnce: the block's `anim_play_once 1` "
                    + "read as its flip-book played once over the life from the first frame (the shock waves' 8x8 "
                    + "flip-books widen from a small ring to a wide burst, then fade; from a random frame a particle "
                    + "could start on a faded late frame); set by MeleeSplashArt only, the other skills' files (which "
                    + "also hold the line) keep their look. Source.setAtLeastOne (spec 095) reused for the two "
                    + "single-shot shock waves");
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        private void emitterLines(MeleeSplashArt art) {
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 part of " + each.getKey().label() + ": " + each.getValue());
            }
            note("AC2 every start line names melee_splash.ao's own animation `animate` (its AnimationController's "
                    + "default_animation, 500 ms in meleesplash.amd) at 0 s: all three play from the splash's start, at "
                    + "the struck monster's feet (reading of the start line: UNVERIFIED, as spec 095)");
            ParticlePlayer.Phase phase = art.getSplash();
            ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
            runToEnd(play);
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                ParticleFile.Start start = block.starts().get(0);
                ParticlePlayer.Measured m = play.measured(source);
                double exact = block.curve("rate", 0).mean() * source.getDuration();
                note(f("AC2 %s: source %s, index %d, texture %s, tint %s, blend %s%s, type %s, face %s (drawn %s); "
                                + "lifetime %.3f s (lifetime_variance %.3f s); rate %.3f/s x emitter_duration %.3f s = "
                                + "%.3f particles (born in one play %d%s)%s; size %.3f at 0, %.3f at 1 (x emit_scale %.3f "
                                + "= %.1f -> %.1f px, size_variance %.2f); alpha %.3f at 0, %.3f at 1; speed %.2f at 0, "
                                + "%.2f at 1; start `%s %s %s %s`; born %s",
                        block.label(), block.source(), block.index(), block.texture(),
                        block.tint() == null ? "-" : java.util.Arrays.toString(block.tint()), block.blend(),
                        source.isAdditive() ? " (added light)" : "", block.type(), block.face(),
                        source.isFlat() ? "flat, under the creatures" : "facing the camera, over the creatures",
                        block.lifetime(), block.lifetimeVariance(), block.curve("rate", 0).mean(), source.getDuration(),
                        exact, m.born, source.isAtLeastOne() ? ": Source.setAtLeastOne, below" : "",
                        block.number("infinite", 0) != 0 ? " (continuous)" : "", size.first(0), size.last(0),
                        block.emitScale(), size.first(0) * block.emitScale() * K, size.last(0) * block.emitScale() * K,
                        block.sizeVariance(), alpha.first(0), alpha.last(0), block.curve("speed", 0).first(0),
                        block.curve("speed", 0).last(0), start.time(), start.animation(), start.boneGroup(),
                        start.file(), (source.getRing() != null ? "on the ring " + source.getRingName()
                                : "at the splash centre") + f("; frames %s, anim_play_once %.0f: flip-book played once "
                                + "from the first frame = %b", block.text("frames", "-"),
                                block.number("anim_play_once", 0), source.isPlayOnce())));
                if (source.isAtLeastOne()) {
                    note(f("AC2 %s: rate %.3f/s x emitter_duration %.3f s = %.3f particle: born one at its start "
                                    + "(Source.setAtLeastOne, spec 095's rule for the file's single-shot pattern, "
                                    + "UNVERIFIED: the game's rule for a 0.1-particle count is not read; the player's "
                                    + "rounding would give none and the shock wave would never show)", block.label(),
                            source.getRate(), source.getDuration(), source.getRate() * source.getDuration()));
                }
            }
            note("AC2 no emitter is played that the file does not name: the sources are the file's three blocks, all "
                    + "started by melee_splash.ao");
        }

        private static int runToEnd(ParticlePlayer.Play play) {
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                play.update();
                updates++;
            }
            return updates;
        }

        // AC3: 400 plays headless: each emitter's mean age at death against its lifetime (or the mean of its rolled
        // lifetimes clamped to one update), and the play's length.
        private void lifetimes(MeleeSplashArt art) {
            ParticlePlayer.Phase phase = art.getSplash();
            java.util.List<ParticlePlayer.Source> sources = phase.getSources();
            int runs = 400;
            int[] died = new int[sources.size()];
            double[] ageSum = new double[sources.size()];
            int lengthMax = 0;
            double lengthSum = 0;
            for (int s = 0; s < runs; s++) {
                // Seeds far apart: java.util.Random's first draws of neighbouring seeds are close together.
                ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                int length = runToEnd(play);
                lengthMax = Math.max(lengthMax, length);
                lengthSum += length;
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Measured m = play.measured(sources.get(k));
                    died[k] += m.died;
                    ageSum[k] += m.ageAtDeathSum;
                }
            }
            for (int k = 0; k < sources.size(); k++) {
                ParticlePlayer.Source source = sources.get(k);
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
                note(f("AC3 %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f s (read as seconds "
                                + "either way, uniform, as spec 087's player; UNVERIFIED); expected mean %.4f s; mean "
                                + "age at death %.4f s (%+.1f ms off the expected mean: within one update, 17 ms = %b)",
                        source.getBlock().label(), died[k], runs, life, variance, expected, mean,
                        (mean - expected) * 1000, Math.abs(mean - expected) <= 0.017));
            }
            double longest = phase.longestLife();
            note(f("AC3 the play's length (updates from the start until its last particle is gone) over %d plays: mean "
                            + "%.1f, longest %d; the file's longest start + emitter_duration + lifetime + variance = "
                            + "%.3f s = %d updates: the longest within it + 2 updates = %b", runs, lengthSum / runs,
                    lengthMax, longest, (int) Math.round(longest / DT),
                    lengthMax <= Math.ceil(longest / DT - 1e-9) + 2));
        }

        // AC4, scope 4 and scope 8: the constants, the effect's extent against the rule's radius, the biggest
        // emitter against the Drowned's drawn height.
        private void sizes(MeleeSplashArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times; the ring's "
                    + "radius comes from the rig (meleesplash.ast), scaled by the same constant", Player.PIXELS_PER_UNIT,
                    K));
            note(f("AC4 constants the change adds: none that change the effect. MeleeSplashArt: the folder, file, effect "
                    + "file and part names, WARM_UP_LIMIT = 120 updates (a warm-up play's longest run at loading; the play "
                    + "lasts %d updates: AC3; warm-up took %.0f ms); SkillEffects: none (the seeds come from the existing "
                    + "nextPlaySeed); ParticlePlayer: none (Source.setRing types in no number)",
                    (int) Math.round(art.getSplash().longestLife() / DT), art.getWarmUpMillis()));
            note("AC4 constants removed with the old ring: SkillEffects.SPLASH_UPDATES (16), the SplashRing record, its "
                    + "disc colour (255, 200, 120, alpha 70) and rim colour (255, 235, 190, alpha 230, 6 px wide); "
                    + "SkillEffects.addSplashRing / countSplashRings and ZoneScene.countSplashRings replaced by addSplash / "
                    + "countSplashPlays (the live play count)");
            // Scope 4: one play headless at the player's point, every update until it ends.
            ParticlePlayer.Phase phase = art.getSplash();
            ParticlePlayer.Play play = phase.play(standX, standY, 0, 4242);
            int farthest = 0;
            int farthestAt = 0;
            int mostLit = 0;
            int mostLitAt = 0;
            StringBuilder curve = new StringBuilder();
            for (int u = 1; !play.isOver() && u < 200; u++) {
                play.update();
                int[] lit = ShieldCrushEffect.lit(java.util.List.of(play), standX, standY, 0);
                if (lit[1] > farthest) {
                    farthest = lit[1];
                    farthestAt = u;
                }
                if (lit[0] > mostLit) {
                    mostLit = lit[0];
                    mostLitAt = u;
                }
                if (u % 6 == 1) {
                    curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", (u - 1) * 1000 / 60,
                            lit[0], lit[1]));
                }
            }
            double one = GemType.meleeSplashRadius(1);
            double six = GemType.meleeSplashRadius(6);
            note(f("scope 4 headless play (seed 4242) at the splash centre: lit pixels and the farthest lit pixel to the "
                    + "right of the centre (along the ground, not squashed) by time: %s", curve));
            note(f("scope 4 the effect's lit pixels end %d px from the centre at its largest extent (+%d ms, update %d of "
                            + "the play; most lit pixels %d at +%d ms). The rule's radius (spec 057's guess, "
                            + "GemType.meleeSplashRadius): level 1 %.1f px, ratio %.2f; level 6 %.1f px, ratio %.2f. The "
                            + "picture is the file's at both levels (not scaled with the area); the radius is not "
                            + "resized: a FINDING, not fixed here (the ring alone is born on a %.0f-unit circle = %.1f px)",
                    farthest, (farthestAt - 1) * 1000 / 60, farthestAt, mostLit, (mostLitAt - 1) * 1000 / 60, one,
                    farthest / one, six, farthest / six, ringRadius(art), ringRadius(art) * K));
            // Scope 8.
            ParticleFile.Emitter biggest = null;
            double biggestUnits = 0;
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double units = (block.curve("size", 0).largest(0) + block.sizeVariance()) * block.emitScale();
                if (biggest == null || units > biggestUnits) {
                    biggest = block;
                    biggestUnits = units;
                }
            }
            int height = three[0].getSprite(Creature.State.IDLE).getShownHeight();
            if (biggest != null) {
                double plain = biggest.curve("size", 0).largest(0) * biggest.emitScale() * K;
                note(f("scope 8 the biggest emitter played, %s (%s, face %s): its largest size %.2f units (+ size_variance "
                                + "%.2f) x emit_scale %.3f x %.4f = %.1f px across (%.1f px without the roll; drawn "
                                + "squashed to half its height on the ground: ParticlePlayer.FLAT); the Drowned's drawn "
                                + "height (feet to head, its idle frame) %d px: ratio %.2f (%.2f without the roll); the "
                                + "picture is not resized", biggest.label(), biggest.texture(), biggest.face(),
                        biggest.curve("size", 0).largest(0), biggest.sizeVariance(), biggest.emitScale(), K,
                        biggestUnits * K, plain, height, biggestUnits * K / height, plain / height));
            }
        }

        // The ring's radius on the rig at the play's first update (world units), 0 when not read.
        private static double ringRadius(MeleeSplashArt art) {
            for (ParticlePlayer.Source source : art.getSplash().getSources()) {
                if (source.getRing() != null) {
                    double[] at = source.getRing().at(DT, 0);
                    return Math.hypot(at[0], at[1]);
                }
            }
            return 0;
        }

        // AC8: two swings' effects headless from the same seed (two splash centres each), every particle's position
        // 300 ms after the strike.
        private void sameSeed() {
            java.util.List<double[]> one = splashHeadless(4242);
            java.util.List<double[]> two = splashHeadless(4242);
            java.util.List<double[]> other = splashHeadless(4243);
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
            note(f("AC8 two swings' effects played headless (a new SkillEffects each, seed 4242, addSplash at the struck "
                            + "Drowned and at neighbour A), 300 ms (18 updates) after the strike: live particles %d and "
                            + "%d; %d of %d sampled values equal (x and y of the first %d particles): all equal %b; a "
                            + "third with seed 4243 differs: %b", one.size(), two.size(), equal, sampled, sampled / 2,
                    equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> splashHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            effects.getStrikeHits().addSplash(three[0].getFeetX(), three[0].getFeetY());
            effects.getStrikeHits().addSplash(three[1].getFeetX(), three[1].getFeetY());
            for (int i = 0; i <= 18; i++) {
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getStrikeHits().getSplashPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }
    }

    // Spec 096 AC9: three Melee Splash strikes in the same update on three groups of Drowned (test set-up, the
    // effect only: SkillEffects.addSplash at two struck monsters of each group, as a swing with Ancestral Call
    // splashes round its main target and a spirit strike's: six splashes), again as soon as the plays are over, so
    // the effect plays all through the 300 measured updates.
    static class MeleeSplashEffectFrameTime extends SplashLifetapScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private final java.util.List<Monster> centres = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int startedAt;
        private int peak;
        private int lastMade;
        private int batches;

        @Override
        protected String name() {
            return "melee_splash_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                linkHeavy(splashGem);
                double[][] layout = new double[9][];
                double[][] groups = {{150, -120}, {150, 120}, {-150, 0}};
                double[][] around = {{0, 0}, {55, 20}, {-30, 50}};
                for (int g = 0; g < 3; g++) {
                    for (int m = 0; m < 3; m++) {
                        layout[g * 3 + m] = new double[]{groups[g][0] + around[m][0], groups[g][1] + around[m][1]};
                    }
                }
                moveToOpenSand(layout);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                double turn = openTurn(layout);
                for (int i = 0; i < 9; i++) {
                    double[] at = turned(layout[i], turn);
                    Monster monster = addDrowned(at[0], at[1], 9620 + i, 100000);
                    if (i % 3 != 2) {
                        centres.add(monster);
                    }
                }
                zone.getCombat().seedSkillEffects(96);
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(f("setup: three groups of three standing Drowned round the player; every %d updates (a play's "
                                + "whole life) six splashes in the same update (SkillEffects.addSplash at two Drowned of "
                                + "each group: three strikes, each splashing round its main target and a spirit "
                                + "strike's); pictures made by the particle player before %d (prepared at loading: %d)",
                        cycle(), lastMade, zone.getEffects().getStrikeHits().getSplashArt().countPictures()));
                lastMade = ParticlePlayer.getImagesMade();
                startSix();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        private int cycle() {
            return (int) Math.ceil(zone.getEffects().getStrikeHits().getSplashArt().getSplash().longestLife()
                    / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9) + 1;
        }

        private void startSix() {
            for (Monster monster : centres) {
                zone.getEffects().getStrikeHits().addSplash(monster.getFeetX(), monster.getFeetY());
            }
            startedAt = counted;
            batches++;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting || counted >= SAMPLE) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            SkillEffects effects = zone.getEffects();
            peak = Math.max(peak, effects.getStrikeHits().countSplashParticles());
            if (game.getLastFrameMillis() > 33) {
                slow.add(f("update %d (%d after its splashes): %.1f ms, %d live", counted, counted - startedAt,
                        game.getLastFrameMillis(), effects.getStrikeHits().countSplashParticles()));
            }
            counted++;
            if (counted == 9) {
                FrameCapture.request("melee_splash_effect_frame_time");
                note(f("AC9 shot melee_splash_effect_frame_time at +150 ms after the first six splashes: splash plays "
                        + "%d, live particles %d", effects.getStrikeHits().countSplashPlays(), effects.getStrikeHits().countSplashParticles()));
            }
            if (counted - startedAt == cycle() && counted < SAMPLE) {
                startSix();
            }
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int madeAfterFirst = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
            }
            note(frameTimeSummary("AC9 six Melee Splash effects", measured));
            note("AC9 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            note(f("AC9 %d updates measured (the first left out), %d times six splashes: average %.2f ms (under 16.7 = "
                            + "%b), slowest %.2f ms (no frame over 50 = %b); peak live particles %d (under 600 = %b); "
                            + "warm-up at loading %.0f ms", measured.size(), batches, average, average < 16.7, worst,
                    worst <= 50, peak, peak < 600, zone.getEffects().getStrikeHits().getSplashArt().getWarmUpMillis()));
            note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames after "
                            + "it: 0 per frame after the first = %b", madePerFrame.get(0), madeAfterFirst,
                    madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
