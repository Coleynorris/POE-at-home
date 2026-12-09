package scenarios;

import Exile.actors.ActorSprite;
import Exile.combat.Buff;
import Exile.effects.BuffArt;
import Exile.actors.Creature;
import Exile.combat.GemType;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.RigModel;
import Exile.combat.SkillStats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec098ArcaneSurgeEffect.ArcaneSurgeScript;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 110-arcane-surge-buff-effect:
// Play Arcane Surge's buff effect on the player from the game's particle data.
public final class Spec110ArcaneSurgeBuffEffect {
    private Spec110ArcaneSurgeBuffEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("arcane_surge_effect", ArcaneSurgeEffect::new);
        registry.register("arcane_surge_effect_frame_time", ArcaneSurgeEffectFrameTime::new);
    }

    // Spec 110: Arcane Surge's buff look (BuffArt ARCANE_SURGE, from arcane_surge.epk) on the Witch in the Strand,
    // one standing Drowned in reach, the supported Fireball cast with its key held. Run 1 with the effect on (the
    // shots, then a renewal and a walk), run 2 the same with it off (surge_effect_no_effect, the gameplay compared),
    // then the effect on again for the death. The file's numbers are logged from the file (AC1 to AC4, AC8).
    static class ArcaneSurgeEffect extends ArcaneSurgeScript {
        private static final long SEED = 110;
        private static final long DROWNED_SEED = 980;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        // Updates of steps made (the runs end the game themselves, well before).
        private static final int STEPS = 5000;
        private static final int AT_B = SECOND;
        private static final int AT_C = SECOND * 7 / 2;
        private static final int MANA_AT = SECOND * 5;
        private static final int BUFF_UPDATES = GemType.ARCANE_SURGE_DURATION_MILLIS * SECOND / 1000;
        // The run's phases.
        private static final int CASTING = 0;
        private static final int BUFFED = 1;
        private static final int RENEWAL = 2;
        private static final int WALK = 3;
        private static final int NEXT_RUN = 4;
        private static final int DEATH_CAST = 5;
        private static final int DEATH_WAIT = 6;
        private static final int DONE = 7;
        private int run = -1;
        private int tick;
        private int phase;
        private int phaseAt;
        private double standX;
        private double standY;
        private Monster drowned;
        private double drownedLife;
        private SkillStats lastStats;
        private final java.util.List<Integer> castAt = new java.util.ArrayList<>();
        private final java.util.List<Double> castCosts = new java.util.ArrayList<>();
        private final java.util.List<String> castLines = new java.util.ArrayList<>();
        private final java.util.List<String> hits = new java.util.ArrayList<>();
        private double manaAtStart;
        private Buff seen;
        private int seenLeft;
        private int buffs;
        private int startAt = -1;
        private int endAt = -1;
        private int goneAt = -1;
        private int renewedAt = -1;
        private int deathAt = -1;
        private boolean stoppedBefore;
        // The update the buff up now was gained or last renewed.
        private int gainedAt;
        private int playsAtRun;
        private double walkX;
        private double walkY;
        private double lastFeetX;
        private int samples;
        private double worstFollow;
        private StringBuilder trace;
        private final String[] traces = new String[2];
        private final String[] summaries = new String[2];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "arcane_surge_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        private BuffArt art() {
            return effects.getBuffEffects().arcaneSurgeArt();
        }

        // Updates from the buff's end until its last particle may be gone: the longest lifetime (with its variance)
        // rounded up, + 2 updates.
        private int endWait() {
            return (int) Math.ceil(art().getPhase(BuffArt.BUFF).longestLife(BUFF_UPDATES * DT) / DT - 1e-9) + 2;
        }

        @Override
        protected void script() {
            setUp(1, 250, 0);
            then(1, () -> {
                FrameCapture.allowFrames(9000);
                standX = player().getFeetX();
                standY = player().getFeetY();
                drowned = pack.get(0);
                fileLines();
                emitterLines();
                lifetimes();
                constants();
                sameSeed();
                modelSheet();
            });
            for (int i = 0; i < STEPS; i++) {
                then(1, this::step);
            }
        }

        // For the reviewers: the buff drawn alone (the rune circle and the particles of a headless play from seed
        // 4242) every 0.25 s over the 2 s loop, twice the screen's size, on grey; the feet dotted, a line as tall as
        // the Witch's idle sprite (feet to the top of the head) beside them. Saved as surge_effect_sheet.png.
        private void modelSheet() {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            int cells = 8;
            int cell = 320;
            int zoom = 2;
            int body = player().getSprite(Creature.State.IDLE).getTallestHeadHeight();
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(cell * cells / 2, cell * 2,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = sheet.createGraphics();
            ParticlePlayer.Play play = art().startBuff(0, 0, 4242, BUFF_UPDATES * DT);
            int age = 0;
            for (int c = 0; c < cells; c++) {
                int want = (int) Math.round(c * 0.25 / DT);
                while (age < want) {
                    play.update();
                    age++;
                }
                int x0 = (c % (cells / 2)) * cell;
                int y0 = (c / (cells / 2)) * cell;
                g.setClip(x0, y0, cell, cell);
                g.setColor(new java.awt.Color(128, 128, 128));
                g.fillRect(x0, y0, cell, cell);
                java.awt.geom.AffineTransform before = g.getTransform();
                g.translate(x0 + cell / 2.0, y0 + cell * 0.8);
                g.scale(zoom, zoom);
                Engine.Canvas canvas = new Engine.Canvas(g, sheet);
                double seconds = play.getAge() * DT;
                art().drawModels(canvas, 0, 0, seconds);
                play.draw(canvas, true);
                play.draw(canvas, false);
                art().drawFrontModels(canvas, 0, 0, seconds);
                g.setTransform(before);
                g.setColor(java.awt.Color.BLACK);
                g.fillOval(x0 + cell / 2 - 3, (int) (y0 + cell * 0.8) - 3, 6, 6);
                g.drawLine(x0 + cell / 2 - 60, (int) (y0 + cell * 0.8), x0 + cell / 2 - 60,
                        (int) (y0 + cell * 0.8) - body * zoom);
                g.setClip(null);
                g.drawRect(x0, y0, cell - 1, cell - 1);
                g.drawString(f("%.2f s", seconds), x0 + 8, y0 + 16);
            }
            g.dispose();
            try {
                javax.imageio.ImageIO.write(sheet, "png", new java.io.File(folder, "surge_effect_sheet.png"));
                note(f("surge_effect_sheet.png: the buff alone (the rune circle and a headless play's particles, seed "
                        + "4242) at 0 to 1.75 s every 0.25 s, x %d, on grey; the feet dotted, the line beside them as "
                        + "tall as the Witch's idle sprite (%d px on screen)", zoom, body));
            } catch (java.io.IOException ex) {
                note("surge_effect_sheet.png not written: " + ex.getMessage() + "  <-- WRONG");
            }
        }

        // Every run starts the same: the Witch respawned on the stand (full life and mana, no buff, no count), the
        // Drowned made again from its seed, the seeds reset.
        private void startRun(int which) {
            run = which;
            BuffArt.setShown(run != 1);
            Player player = player();
            player.respawn(standX, standY);
            paintGroundAround(zone(), player);
            zone().getInstance().removeMonsterNow(drowned);
            drowned = new StandingMonster(standX - 250, standY, DROWNED_SEED);
            double[] at = open(standX - 250, standY);
            drowned.placeAt(at[0], at[1]);
            zone().prepare(drowned);
            zone().getInstance().addMonsterNow(drowned);
            drowned.setMaximumLife(100000);
            drowned.refillLife();
            pack.set(0, drowned);
            zone().getCombat().seedSkillEffects(SEED);
            zone().getCombat().seedDamageRandom(SEED);
            tick = 0;
            phase = run == 2 ? DEATH_CAST : CASTING;
            phaseAt = 0;
            lastStats = zone().getCombat().getLastUseStats();
            castAt.clear();
            castCosts.clear();
            castLines.clear();
            hits.clear();
            manaAtStart = player.getMana();
            drownedLife = drowned.getLife();
            seen = null;
            seenLeft = 0;
            buffs = 0;
            startAt = endAt = goneAt = renewedAt = deathAt = -1;
            playsAtRun = effects.getBuffEffects().countArcaneSurgePlaysStarted();
            trace = new StringBuilder();
            aimAtFeet();
            pressKey(game, fireballKey(), true);
            note(f("run %d: effect %s (BuffArt.setShown(%b)); the Witch at (%.0f, %.0f), mana %.2f / %d, life %.0f; the "
                            + "Drowned (seed %d, life %.0f) %.0f px away; skill effects and damage seeded with %d; plays "
                            + "started so far %d", run + 1, BuffArt.isShown() ? "on" : "off", BuffArt.isShown(),
                    player.getFeetX(), player.getFeetY(), player.getMana(), player.getMaximumMana(), player.getLife(),
                    DROWNED_SEED, drowned.getLife(), Math.hypot(drowned.getFeetX() - standX, drowned.getFeetY() - standY),
                    SEED, playsAtRun));
        }

        private void step() {
            if (phase == DONE) {
                return;
            }
            if (run < 0) {
                startRun(0);
                return;
            }
            tick++;
            Player player = player();
            SkillStats stats = zone().getCombat().getLastUseStats();
            if (stats != lastStats) {
                lastStats = stats;
                castAt.add(tick);
                castCosts.add(stats.manaCost);
                castLines.add(f("cast %d at update %d (%s): mana cost %.2f, hit range %s, cast time %.4f s", castAt.size(),
                        tick, player.hasArcaneSurge() ? "the buff on after paying" : "no buff", stats.manaCost,
                        range(stats), 1 / stats.usesPerSecond));
            }
            if (drowned.getLife() < drownedLife - 1e-9) {
                hits.add(f("update %d: %.4f", tick, drownedLife - drowned.getLife()));
            }
            drownedLife = drowned.getLife();
            watchBuff(player);
            if (run < 2 && startAt >= 0 && tick <= startAt + MANA_AT) {
                trace.append(f("%d %.4f %d %.4f %.4f;", tick, player.getMana(), player.getArcaneSurgeUpdatesLeft(),
                        player.getArcaneSurgeSpent(), drowned.getLife()));
            } else if (run < 2 && startAt < 0) {
                trace.append(f("%d %.4f %.4f %.4f;", tick, player.getMana(), player.getArcaneSurgeSpent(),
                        drowned.getLife()));
            }
            shots(player);
            phases(player);
        }

        // The buff as the game has it after this update: gained, renewed, ended; and the play's state then.
        private void watchBuff(Player player) {
            Buff surge = player.getArcaneSurgeBuff();
            ParticlePlayer.Play play = effects.getBuffEffects().getLastArcaneSurgePlay();
            int left = player.getArcaneSurgeUpdatesLeft();
            if (surge != seen && surge != null) {
                buffs++;
                if (buffs == 1) {
                    startAt = tick;
                }
                gainedAt = tick;
                boolean started = effects.getBuffEffects().countArcaneSurgePlaysStarted() > playsAtRun + buffs - 1;
                note(f("AC7 run %d: buff %d gained at update %d (%d updates left, %d of %d gone); plays started this run "
                                + "%d; %s", run + 1, buffs, tick, left, BUFF_UPDATES - left, BUFF_UPDATES,
                        effects.getBuffEffects().countArcaneSurgePlaysStarted() - playsAtRun, !BuffArt.isShown()
                                ? "effect off: no play started = " + !started
                                : f("a play started this update = %b (its age %d updates), its centre (%.2f, %.2f), the "
                                        + "feet (%.2f, %.2f): %.2f px apart (within 2 = %b)", started && play != null,
                                play == null ? -1 : play.getAge(), play == null ? 0 : play.getX(),
                                play == null ? 0 : play.getY(), player.getFeetX(), player.getFeetY(), apart(play, player),
                                apart(play, player) <= 2)));
            } else if (surge != null && surge == seen && left > seenLeft) {
                renewedAt = tick;
                gainedAt = tick;
                note(f("AC6 run %d: the buff renewed while on at update %d (the threshold reached again: %d -> %d updates "
                                + "left, the same Buff); plays started this run %d (the renewal starts none: 1 play for "
                                + "this buff = %b), plays whose buff is up %d", run + 1, tick, seenLeft, left,
                        effects.getBuffEffects().countArcaneSurgePlaysStarted() - playsAtRun,
                        effects.getBuffEffects().countArcaneSurgePlaysStarted() - playsAtRun == buffs, effects.getBuffEffects().countLiveArcaneSurgePlays()));
            } else if (surge == null && seen != null) {
                if (buffs == 1 && endAt < 0) {
                    endAt = tick;
                }
                note(f("AC7 run %d: buff %d ended at update %d (%s); %s", run + 1, buffs, tick,
                        player.isDead() ? "the player died" : f("%d updates = %.3f s after it was gained or last renewed",
                                tick - gainedAt, (tick - gainedAt) * DT), play == null || !BuffArt.isShown()
                                ? "effect off: no play"
                                : f("its play stopped this update = %b (not stopped the update before = %b), live "
                                        + "particles %d, plays whose buff is up %d", play.isStopped(), !stoppedBefore,
                                play.countParticles(), effects.getBuffEffects().countLiveArcaneSurgePlays())));
            }
            if (run == 0 && endAt >= 0 && goneAt < 0 && buffs == 1 && play != null && play.countParticles() == 0) {
                goneAt = tick;
                note(f("AC3 run 1: the last particle was gone at update %d, %d updates after the buff ended; the longest "
                                + "lifetime + 2 updates = %d updates: within = %b", tick, tick - endAt, endWait(),
                        tick - endAt <= endWait()));
            }
            stoppedBefore = play != null && play.isStopped();
            seen = surge;
            seenLeft = left;
        }

        // The mouse on the Drowned's feet, so the Fireballs fly into it and their hits are logged.
        private void aimAtFeet() {
            game.getMouse().placeAt(zone().getCamera().toScreenX(drowned.getFeetX()),
                    zone().getCamera().toScreenY(drowned.getFeetY()));
        }

        private static double apart(ParticlePlayer.Play play, Player player) {
            return play == null ? Double.NaN : Math.hypot(play.getX() - player.getFeetX(), play.getY() - player.getFeetY());
        }

        private void shots(Player player) {
            if (startAt < 0) {
                return;
            }
            if (run == 0) {
                shotAt("surge_effect_a", startAt, "the update the buff was gained (the third cast paid)");
                // Not asked by the spec: the ramp-in a little later, as the file's first particles fade in.
                shotAt("surge_effect_a_150ms", startAt + 9, "150 ms after the buff was gained (an extra shot: the "
                        + "first particles fading in)");
                shotAt("surge_effect_b", startAt + AT_B, "1 s after the buff was gained");
                shotAt("surge_effect_c", startAt + AT_C, "3.5 s after the buff was gained");
                if (endAt >= 0) {
                    shotAt("surge_effect_end", endAt + endWait(), f("%d updates (the longest lifetime + 2 updates) after "
                            + "the buff ended", endWait()));
                }
            } else if (run == 1) {
                shotAt("surge_effect_no_effect", startAt + AT_B, "the effect off (BuffArt.setShown(false)), 1 s after "
                        + "the buff was gained, as surge_effect_b");
            }
        }

        private void shotAt(String shot, int at, String when) {
            if (tick != at || !taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            Player player = player();
            ParticlePlayer.Play play = effects.getBuffEffects().getLastArcaneSurgePlay();
            StringBuilder icons = new StringBuilder();
            for (Buff buff : player.getBuffs()) {
                icons.append(icons.length() == 0 ? "" : ", ").append(buff.getName()).append(' ')
                        .append(buff.getSecondsShown(SECOND)).append(" s");
            }
            int lit = 0;
            String measured;
            if (play == null || !BuffArt.isShown()) {
                measured = "effect off: no play started in this run (plays started this run "
                        + (effects.getBuffEffects().countArcaneSurgePlaysStarted() - playsAtRun) + "), lit pixels 0";
            } else {
                // The model only while the buff is up (as drawGround draws it), the particles always.
                boolean model = effects.getBuffEffects().drawsArcaneSurgeModel();
                int[] m = art().measure(play, model, play.getX(), play.getY());
                int[] particles = art().measure(play, false, play.getX(), play.getY());
                lit = m[0];
                measured = f("lit pixels round the feet (the effect drawn alone on a grey probe, BuffArt.measure) %d, "
                                + "farthest %d px (the rune circle drawn %b; the particles alone %d lit, farthest %d px); "
                                + "play age %d updates, stopped %b, live particles %d; frames drawGround drew the rune "
                                + "circle in so far %d", m[0], m[1], model, particles[0], particles[1], play.getAge(),
                        play.isStopped(), play.countParticles(), effects.getBuffEffects().countArcaneSurgeModelDraws());
            }
            note(f("AC5 %s: %s (update %d of run %d); the Witch at (%.0f, %.0f), buff on %b (%d updates left), icons: %s; "
                            + "the Drowned %.0f px away; %s", shot, when, tick, run + 1, player.getFeetX(),
                    player.getFeetY(), player.hasArcaneSurge(), player.getArcaneSurgeUpdatesLeft(), icons,
                    Math.hypot(drowned.getFeetX() - player.getFeetX(), drowned.getFeetY() - player.getFeetY()), measured));
            if (shot.equals("surge_effect_b")) {
                sizeAgainstPlayer(play);
            }
            if (shot.equals("surge_effect_a")) {
                // The player's rule (spec 087): an emitter's particle is due once rate x time rounds to 1.
                double first = Double.MAX_VALUE;
                for (ParticlePlayer.Source source : art().getPhase(BuffArt.BUFF).getSources()) {
                    first = Math.min(first, 0.5 / source.getBlock().curve("rate", 0).at(0));
                }
                note(f("AC5 surge_effect_a: the rune circle is drawn from the update the buff is gained; the file's "
                        + "first particle is due when rate x time reaches 0.5 (ParticlePlayer's rounding), %.3f s = %d "
                        + "updates in, fading in from opacity 0 (shot surge_effect_a_150ms)", first,
                        (int) Math.ceil(first / DT)));
            }
            boolean on = player.hasArcaneSurge() && BuffArt.isShown();
            if (on && lit == 0) {
                note("AC5 " + shot + ": the buff is up and its effect is not lit  <-- WRONG");
            }
            if (shot.equals("surge_effect_end") && (lit != 0 || effects.getBuffEffects().countArcaneSurgeParticles() != 0)) {
                note("AC5 " + shot + ": the effect is still lit after the buff ended  <-- WRONG");
            }
        }

        // Scope 4: the farthest lit pixel round the feet next to the Witch's drawn height.
        private void sizeAgainstPlayer(ParticlePlayer.Play play) {
            if (play == null) {
                return;
            }
            ActorSprite sprite = player().getSprite(Creature.State.IDLE);
            int body = sprite.getTallestHeadHeight();
            int[] m = art().measure(play, true, play.getX(), play.getY());
            int[] box = litBox(art().getLastProbe());
            int[] particles = art().measure(play, false, play.getX(), play.getY());
            note(f("AC4 scope 4 at surge_effect_b: the farthest lit pixel from the feet %d px (%d lit), the lit box "
                            + "from the feet x %d..%d, y %d..%d px: %d px across, %d px high (the particles alone: farthest "
                            + "%d px); the Witch's drawn height (feet to the top of the head, idle sprite) %d px, its "
                            + "frame %d px: the lit height against hers %.2f, the farthest pixel against it %.2f; nothing "
                            + "resized (the model's own size from its mesh and rig, x %.4f px per unit)", m[1], m[0],
                    box[0], box[2], box[1], box[3], box[2] - box[0] + 1, box[3] - box[1] + 1, particles[1], body,
                    sprite.getFrameHeight(), (box[3] - box[1] + 1) / (double) body, m[1] / (double) body, K));
        }

        // The box of the lit pixels (changed by more than 25 of 255 from the grey) of a BuffArt.measure probe, from
        // its centre (the feet): {x0, y0, x1, y1} px.
        private static int[] litBox(java.awt.image.BufferedImage probe) {
            int side = probe.getWidth();
            int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (int py = 0; py < side; py++) {
                for (int px = 0; px < side; px++) {
                    int rgb = probe.getRGB(px, py);
                    int change = Math.max(Math.abs(((rgb >> 16) & 255) - 128), Math.max(Math.abs(((rgb >> 8) & 255)
                            - 128), Math.abs((rgb & 255) - 128)));
                    if (change > 25) {
                        box[0] = Math.min(box[0], px - side / 2);
                        box[1] = Math.min(box[1], py - side / 2);
                        box[2] = Math.max(box[2], px - side / 2);
                        box[3] = Math.max(box[3], py - side / 2);
                    }
                }
            }
            return box[2] < box[0] ? new int[]{0, 0, -1, -1} : box;
        }

        // The run's steps after the casts.
        private void phases(Player player) {
            switch (phase) {
                case CASTING -> {
                    // The key held: casts 1 to 3 reach the threshold (6.5 mana each, 15 to reach); cast 4 is the
                    // first with the buff on. Then the mouse off the Drowned.
                    if (castAt.size() >= 4) {
                        pressKey(game, fireballKey(), false);
                        game.getMouse().placeAt(AWAY.x, AWAY.y);
                        phase = BUFFED;
                    }
                }
                case BUFFED -> {
                    if (startAt >= 0 && tick == startAt + MANA_AT) {
                        note(f("AC6 run %d: mana 5 s after the buff was gained %.4f / %d", run + 1, player.getMana(),
                                player.getMaximumMana()));
                    }
                    int after = Math.max(startAt + MANA_AT, endAt < 0 ? Integer.MAX_VALUE : endAt + endWait());
                    if (tick > after && effects.countProjectiles() == 0) {
                        endRun(player);
                    }
                }
                case RENEWAL -> {
                    if (tick == phaseAt + 1) {
                        player.setManaForTesting(player.getMaximumMana());
                        aimAtFeet();
                        pressKey(game, fireballKey(), true);
                    }
                    if (renewedAt >= 0) {
                        pressKey(game, fireballKey(), false);
                        startWalk(player);
                    }
                }
                case WALK -> walk(player);
                case NEXT_RUN -> {
                    if (effects.countProjectiles() == 0 && effects.getBuffEffects().countArcaneSurgeParticles() == 0
                            && tick > phaseAt + 10) {
                        startRun(run + 1);
                    }
                }
                case DEATH_CAST -> {
                    if (buffs >= 1) {
                        pressKey(game, fireballKey(), false);
                        game.getMouse().placeAt(AWAY.x, AWAY.y);
                        if (tick >= startAt + SECOND) {
                            ParticlePlayer.Play play = effects.getBuffEffects().getLastArcaneSurgePlay();
                            note(f("AC7 the death: run 3 (effect on), the buff on for %d updates, its play stopped %b, live "
                                    + "particles %d; the player dies now. The scenario calls Player.die() between two "
                                    + "updates, so the stop is checked on the first update after it; no in-update death "
                                    + "path (a monster's hit killing her inside an update) is tested here",
                                    tick - startAt, play.isStopped(), play.countParticles()));
                            player.die();
                            deathAt = tick;
                            phase = DEATH_WAIT;
                        }
                    }
                }
                case DEATH_WAIT -> {
                    ParticlePlayer.Play play = effects.getBuffEffects().getLastArcaneSurgePlay();
                    if (tick == deathAt + 1) {
                        note(f("AC7 the death: the first update after it (%d): buff on %b, the play stopped %b (its emitters "
                                        + "stop on the first update that sees the buff gone, as at the buff's end; the death "
                                        + "was applied between updates, so this is that update), plays whose buff is up %d, "
                                        + "live particles %d, the rune circle drawn %b", tick, player.hasArcaneSurge(),
                                play.isStopped(), effects.getBuffEffects().countLiveArcaneSurgePlays(), play.countParticles(),
                                effects.getBuffEffects().drawsArcaneSurgeModel()));
                    }
                    if (play.countParticles() == 0 || tick > deathAt + endWait() + 10) {
                        note(f("AC7 the death: the last particle gone %d updates after it (the longest lifetime + 2 "
                                        + "updates = %d: within = %b); plays started in all %d", tick - deathAt, endWait(),
                                tick - deathAt <= endWait() + 1, effects.getBuffEffects().countArcaneSurgePlaysStarted()));
                        finish();
                    }
                }
                default -> {
                }
            }
        }

        private void endRun(Player player) {
            traces[run] = trace.toString();
            java.util.List<String> intervals = new java.util.ArrayList<>();
            for (int i = 1; i < castAt.size(); i++) {
                intervals.add(String.valueOf(castAt.get(i) - castAt.get(i - 1)));
            }
            summaries[run] = f("mana paid until the buff %.4f (mana %.4f at the start), the buff from update %d to %d (%d "
                            + "updates = %.3f s, 4.0 +- 0.1 = %b), updates between the paid casts %s (the last: cast 4, "
                            + "with the buff on); casts: %s; hits on the Drowned (life lost): %s; its life now %.4f of "
                            + "%.0f", manaPaidUntilBuff(), manaAtStart,
                    startAt, endAt, endAt - startAt, (endAt - startAt) * DT, Math.abs((endAt - startAt) * DT - 4) <= 0.1,
                    intervals, String.join(" | ", castLines), String.join(" | ", hits), drowned.getLife(),
                    drowned.getMaximumLife());
            note(f("AC6 run %d (effect %s): %s", run + 1, run == 0 ? "on" : "off", summaries[run]));
            note(f("AC6 run %d: after the buff ended and its effect finished (%d updates after the end): live Arcane Surge "
                            + "particles %d, its plays going on %d: 0 = %b", run + 1, tick - endAt,
                    effects.getBuffEffects().countArcaneSurgeParticles(), effects.getBuffEffects().getArcaneSurgePlays().size(),
                    effects.getBuffEffects().countArcaneSurgeParticles() == 0 && effects.getBuffEffects().getArcaneSurgePlays().isEmpty()));
            phaseAt = tick;
            phase = run == 0 ? RENEWAL : NEXT_RUN;
            if (run == 1) {
                note("AC6 the per-update trace (mana, buff updates left, count, the Drowned's life) from the run's start to "
                        + "5 s after the buff was gained is the same with the effect on and off = "
                        + traces[0].equals(traces[1]) + " (" + traces[0].split(";").length + " updates compared)");
                note("AC6 mana paid until the buff, the buff's time, the cast times, the casts' damage ranges and the hits "
                        + "on the Drowned are the same with the effect on and off = " + summaries[0].equals(summaries[1]));
            }
        }

        private double manaPaidUntilBuff() {
            double paid = 0;
            for (int i = 0; i < castAt.size(); i++) {
                paid += castAt.get(i) <= startAt ? castCosts.get(i) : 0;
            }
            return paid;
        }

        // The walk while the renewed buff is up: the mouse held on open sand to the right; 10 samples of the play's
        // centre against the feet, every 3rd update she moved.
        private void startWalk(Player player) {
            double[] to = open(player.getFeetX() + 170, player.getFeetY());
            walkX = to[0];
            walkY = to[1];
            game.getMouse().placeAt(zone().getCamera().toScreenX(walkX), zone().getCamera().toScreenY(walkY));
            game.getMouse().setLeftPressed(true);
            lastFeetX = player.getFeetX();
            samples = 0;
            worstFollow = 0;
            phase = WALK;
            phaseAt = tick;
        }

        private void walk(Player player) {
            ParticlePlayer.Play play = effects.getBuffEffects().getLastArcaneSurgePlay();
            boolean moved = Math.abs(player.getFeetX() - lastFeetX) > 1e-9;
            lastFeetX = player.getFeetX();
            if (moved && samples < 10 && (tick - phaseAt) % 3 == 0) {
                samples++;
                double meanX = 0;
                java.util.List<double[]> at = play.positions();
                for (double[] p : at) {
                    meanX += p[0];
                }
                meanX = at.isEmpty() ? player.getFeetX() : meanX / at.size();
                double gap = apart(play, player);
                worstFollow = Math.max(worstFollow, gap);
                note(f("AC7 walk sample %d (update %d, the buff on %b, play stopped %b): the feet (%.2f, %.2f), the play's "
                                + "centre (%.2f, %.2f): %.2f px apart; its %d particles' mean x %.2f (they ride with the "
                                + "feet: locked_to_parent 1; spread round the centre)", samples, tick,
                        player.hasArcaneSurge(), play.isStopped(), player.getFeetX(), player.getFeetY(), play.getX(),
                        play.getY(), gap, at.size(), meanX));
            }
            if (samples >= 10 || tick > phaseAt + 90) {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("AC7 the walk: %d samples while she walked, the play's centre at most %.2f px from the feet "
                        + "(within 2 = %b); plays started in run 1 %d (the first buff, the second buff; the renewal "
                        + "none)", samples, worstFollow, samples == 10 && worstFollow <= 2,
                        effects.getBuffEffects().countArcaneSurgePlaysStarted() - playsAtRun));
                phase = NEXT_RUN;
                phaseAt = tick;
            }
        }

        private void finish() {
            phase = DONE;
            BuffArt.setShown(true);
            game.stop();
        }

        // AC1: the file, the files it visited, its textures, the blocks played and not, the table rows.
        private void fileLines() {
            BuffArt art = art();
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> header = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(art.getParticleFile())) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("note ") || line.startsWith("from ") || line.startsWith("unread ")
                            || line.startsWith("visited ")) {
                        header.add(line);
                    } else if (line.startsWith("texture ") && !textures.contains(line.substring(8).trim())) {
                        textures.add(line.substring(8).trim());
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 could not read " + art.getParticleFile() + ": " + e.getMessage() + "  <-- WRONG");
            }
            note("AC1 the table rows that picked the file: T:buffdefinitions r895 arcane_surge (BuffVisualsKey "
                    + "arcane_surge) -> T:buffvisuals r744 arcane_surge, EPKFiles1 Metadata/Effects/Spells/monsters_effects/"
                    + "aura/support_gem_buff/arcane_surge/arcane_surge.epk (EPKFiles2 empty)");
            note(f("AC1 resources/%s: %d lines; emitters %d (header count %d), trails %d (header %d), mesh emitters %d "
                            + "(header %d), distortion %d (header %d)", file.getPath(), file.getLines(),
                    file.getEmitters().size(), file.getCountedEmitters(), file.getTrails().size(),
                    file.declaredCount("trails"), count(file, true), file.declaredCount("mesh"), count(file, false),
                    file.declaredCount("distortion")));
            for (String line : header) {
                note("AC1 header: " + line);
            }
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(art.getFolder() + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named by the emitters %d, PNG beside the file %d: all present %b (%s)", textures.size(),
                    present, present == textures.size(), list));
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC1 block " + each.getKey().label() + ": " + each.getValue());
            }
            int notPlayed = 0;
            for (java.util.Map.Entry<String, ParticlePlayer.Phase> part : art.getPhases().entrySet()) {
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : part.getValue().getNotDrawn().entrySet()) {
                    notPlayed++;
                    note("AC1 not played (" + part.getKey() + " part): " + left.getKey().label() + ": " + left.getValue());
                }
            }
            note(f("AC1 played %d emitters (buff part: %d; hit part: %d, the file has no hit), not played %d; mesh and "
                            + "distortion emitters %d, trails %d: none to list", art.getPhase(BuffArt.BUFF).getSources().size(),
                    art.getPhase(BuffArt.BUFF).getSources().size(), art.getPhase(BuffArt.HIT).getSources().size(),
                    notPlayed + art.ungiven().size(), count(file, true) + count(file, false), file.getTrails().size()));
            for (String line : art.getRigNotes()) {
                note("AC1 emitter on the rig: " + line);
            }
            note(f("AC1 the mesh part: arcane_surge.ao's skinned model, drawn by RigModel (rigged models %d, flat "
                    + "models %d); its files kept beside the particle file: arcane_surge.ao.json, arcane_surge.sm, "
                    + "arcane_surge.gltf + .bin (poe-extract smd_to_gltf.py from arcane_surge_rig_1325a7f6.smd), "
                    + "arcane_surge_rig.ast.json + .ast.tracks.bin (ast_tracks.py), arcane_surge_rig.amd.json, the 4 "
                    + ".mat files and their 4 pictures; attachrig.ao.json, attachrig.ast.json + .tracks.bin, "
                    + "attachrig.amd.json", art.getRigModels().size(), art.getModels().size()));
            for (RigModel rigged : art.getRigModels()) {
                for (String line : rigged.getLog()) {
                    note("AC1 rig model: " + line);
                }
                java.util.List<double[]> boxes = rigged.getFrameBoxes();
                for (int i = 0; i < boxes.size(); i += 6) {
                    double[] b = boxes.get(i);
                    double[] mid = rigged.getRig().point("aux_runecircle_mid", b[0]);
                    note(f("AC1 rig model pose at %.3f s: box x %.1f..%.1f, y %.1f..%.1f, z %.1f..%.1f units (%.1f across, "
                                    + "%.1f deep, from %.1f to %.1f units up); aux_runecircle_mid at (%.1f, %.1f, %.1f)",
                            b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[2] - b[1], b[4] - b[3], -b[6], -b[5], mid[0],
                            mid[1], mid[2]));
                }
            }
            if (art.getRigModels().isEmpty()) {
                note("AC1 the rune circle model was not loaded  <-- WRONG");
            }
            if (!art.getMissing().isEmpty()) {
                note("AC1 not loaded: " + art.getMissing() + "  <-- WRONG");
            }
        }

        // Mesh emitters (true) or distortion ones (false).
        private static int count(ParticleFile file, boolean meshes) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += (meshes ? block.isMesh() : block.isDistortion()) ? 1 : 0;
            }
            return count;
        }

        // AC2: each played emitter's numbers, as the file gives them.
        private void emitterLines() {
            for (ParticlePlayer.Source source : art().getPhase(BuffArt.BUFF).getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                ParticleFile.Curve opacity = block.curve("opacity", 1);
                ParticleFile.Start start = block.starts().get(0);
                boolean loops = block.number("infinite", 0) != 0;
                note(f("AC2 %s: file %s, index %d, texture %s, blend %s%s, face %s (drawn %s), lifetime %.3f s "
                                + "(lifetime_variance %.3f), count %s, emitter_duration %.3f s, size %.3f at 0 and %.3f at 1 "
                                + "units (x emit_scale %.3f x %.4f px per unit = %.1f -> %.1f px, size_variance %.3f), "
                                + "alpha %.3f at 0 and %.3f at 1, opacity %.3f at 0 and %.3f at 1 (%.3f at its peak), "
                                + "speed_up %.3f, locked_to_parent %s (%s), start `%s %s %s %s`, bone `%s`",
                        block.label(), block.source(), block.index(), block.texture(), block.blend(),
                        source.isAdditive() ? " (added light)" : "", block.face(),
                        source.isFlat() ? "flat, under the creatures" : "facing the camera, over the creatures",
                        block.lifetime(), block.lifetimeVariance(), loops ? f("continuous (`infinite 1`: rate %.4f a "
                                + "second while the buff is up)", block.curve("rate", 0).mean())
                                : f("rate %.4f x emitter duration %.3f = %.3f", block.curve("rate", 0).mean(),
                                block.emitterDuration(), block.curve("rate", 0).mean() * block.emitterDuration()),
                        block.emitterDuration(), size.first(0), size.last(0), block.emitScale(), K,
                        size.first(0) * block.emitScale() * K, size.last(0) * block.emitScale() * K,
                        block.sizeVariance(), alpha.first(0), alpha.last(0), opacity.first(0), opacity.last(0),
                        opacity.max(), block.curve("speed_up", 0).mean(), block.text("locked_to_parent", "-"),
                        source.isFollowing() ? "its particles ride with the player" : "they stay where born",
                        start.time(), start.animation(), start.boneGroup(), start.file(), block.text("bone", "-")));
            }
            note("AC2 no emitter plays that the file does not name: the sources are the file's blocks whose start line "
                    + "names one of Arcane Surge's buff files (" + BuffArt.ARCANE_SURGE_FILES + ", kept for this skill "
                    + "only); both say `infinite 1` with emitter_duration 1 s: "
                    + "read as the file says (spec 087's player: an infinite emitter emits for as long as its play goes "
                    + "on), so they emit from the update the buff is gained to the update it ends");
        }

        // AC3: 200 headless plays of a 4 s buff (stopped at 4 s): each emitter's mean age at death against its
        // lifetime (or the mean of its rolls clamped to one update), and the updates from the stop to the last
        // particle gone.
        private void lifetimes() {
            ParticlePlayer.Phase phase = art().getPhase(BuffArt.BUFF);
            java.util.List<ParticlePlayer.Source> sources = phase.getSources();
            int runs = 200;
            int[] died = new int[sources.size()];
            double[] ageSum = new double[sources.size()];
            double[] rolledSum = new double[sources.size()];
            int longestAfter = 0;
            for (int s = 0; s < runs; s++) {
                ParticlePlayer.Play play = art().startBuff(0, 0, 1000 + s * 7919L, BUFF_UPDATES * DT);
                for (int u = 0; u < BUFF_UPDATES; u++) {
                    play.update();
                }
                play.stop();
                int after = 0;
                while (!play.isOver() && after < 1000) {
                    play.update();
                    after++;
                }
                longestAfter = Math.max(longestAfter, after);
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Measured m = play.measured(sources.get(k));
                    died[k] += m.died;
                    ageSum[k] += m.ageAtDeathSum;
                    rolledSum[k] += m.rolledLifetimeSum;
                }
            }
            for (int k = 0; k < sources.size(); k++) {
                ParticlePlayer.Source source = sources.get(k);
                double life = source.getLifetime();
                double variance = source.getLifetimeVariance();
                // The mean of the rolls max(one update, lifetime + u x variance), u uniform in -1..1.
                double expected = 0;
                int points = 10000;
                for (int i = 0; i < points; i++) {
                    expected += Math.max(DT, life + (-1 + 2 * (i + 0.5) / points) * variance);
                }
                expected /= points;
                double mean = ageSum[k] / Math.max(1, died[k]);
                note(f("AC3 %s: %d particles over %d headless 4 s buffs; lifetime %.3f s, lifetime_variance %.3f s (read "
                                + "as seconds either way, uniform, as spec 087's player; the shortest roll %.3f s: no "
                                + "clamp); expected mean %.4f s, mean rolled %.4f s, mean age at death %.4f s (%+.1f ms: "
                                + "within one update, 17 ms = %b)", source.getBlock().label(), died[k], runs, life,
                        variance, life - variance, expected, rolledSum[k] / Math.max(1, died[k]), mean,
                        (mean - expected) * 1000, Math.abs(mean - expected) <= 0.017));
            }
            note(f("AC3 headless: the longest from the stop (the buff's end) to the last particle gone %d updates; the "
                            + "longest lifetime with its variance %.3f s rounded up + 2 updates = %d: within = %b",
                    longestAfter, phase.longestLife(BUFF_UPDATES * DT), endWait(), longestAfter <= endWait()));
        }

        // AC4: the constants the change adds and what it removes.
        private void constants() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds or times", Player.PIXELS_PER_UNIT,
                    K));
            note(f("AC4 constants the change adds: none that change the effect. BuffArt: the name ARCANE_SURGE and the "
                    + "file names arcane_surge.epk, arcane_surge.ao, attachrig.ao in ARCANE_SURGE_FILES (names read from "
                    + "T:buffvisuals r744 and the files the .epk attaches; used for this skill only). RigModel: none (the "
                    + "mesh, bones, weights, inverse bind matrices, keyframes, loop length, frame rate, materials' "
                    + "pictures, DarkenTex, UV_tiling, UV_move and RotateUVOld all read from the kept files; the glTF "
                    + "component type codes are the glTF format's). SkillEffects: none (the play's seed from the "
                    + "existing nextPlaySeed; the buff's length from the Buff). Player: a getter. Removed: nothing. "
                    + "Warm-up at loading %.0f ms", art().getWarmUpMillis()));
        }

        // AC8: two headless plays of the buff from the same seed: the particles' positions over the first 300 ms
        // (each update), 32 values compared; another seed for contrast.
        private void sameSeed() {
            java.util.List<Double> one = valuesHeadless(4242);
            int atEnd = liveAtEnd;
            java.util.List<Double> two = valuesHeadless(4242);
            java.util.List<Double> other = valuesHeadless(4243);
            int sampled = Math.min(32, Math.min(one.size(), two.size()));
            int equal = 0;
            for (int i = 0; i < sampled; i++) {
                equal += one.get(i).equals(two.get(i)) ? 1 : 0;
            }
            int differ = 0;
            for (int i = 0; i < Math.min(one.size(), other.size()); i++) {
                differ += one.get(i).equals(other.get(i)) ? 0 : 1;
            }
            note(f("AC8 headless from seed 4242 twice (BuffArt.startBuff, as SkillEffects starts it): the live particles' "
                            + "x and y at every update of the first 300 ms (18 updates) after the buff started, then each "
                            + "emitter's summed size roll and rolled lifetime of the particles born by then: %d and %d "
                            + "values; %d of %d sampled equal: all equal %b. Particles alive at 300 ms: %d (the file's rates "
                            + "5.2174 + 1.7391 a second give about 2 by then, so the positions alone at 300 ms are not 32 "
                            + "values). Seed 4243: %d values differ (the positions do not depend on the seed: the file "
                            + "gives speed 0, rising only by speed_up, and the size and life rolls do)", one.size(),
                    two.size(), equal, sampled, equal == sampled && sampled == 32, atEnd, differ));
        }

        // Particles alive at the end of the last valuesHeadless.
        private int liveAtEnd;

        private java.util.List<Double> valuesHeadless(long seed) {
            ParticlePlayer.Play play = art().startBuff(0, 0, seed, BUFF_UPDATES * DT);
            java.util.List<Double> values = new java.util.ArrayList<>();
            for (int update = 1; update <= 18; update++) {
                play.update();
                for (double[] p : play.positions()) {
                    values.add(p[0]);
                    values.add(p[1]);
                }
            }
            for (ParticlePlayer.Source source : play.getPhase().getSources()) {
                values.add(play.measured(source).birthSizeSum);
                values.add(play.measured(source).rolledLifetimeSum);
            }
            liveAtEnd = play.countParticles();
            return values;
        }
    }

    // Spec 110 AC9: the Witch with Arcane Surge up (the supported Fireball cast with its key held at five Drowned,
    // the mana filled every 30 updates: test set-up), 300 measured updates from the update the buff is gained.
    static class ArcaneSurgeEffectFrameTime extends ArcaneSurgeScript {
        private static final int SAMPLE = 300;
        private static final int EVERY = 30;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private int counted = -1;
        private int lastMade;
        private int peak;
        private int buffed;
        private int presses;
        private int waited;

        @Override
        protected String name() {
            return "arcane_surge_effect_frame_time";
        }

        @Override
        protected void script() {
            setUp(5, 250, 100);
            then(1, () -> {
                BuffArt.setShown(true);
                zone().getCombat().seedSkillEffects(110);
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(0));
                pressKey(game, fireballKey(), true);
            });
            for (int update = 0; update < SAMPLE + 400; update++) {
                then(1, this::step);
            }
        }

        private void step() {
            Player player = player();
            if (counted < 0) {
                // Until the third cast gives the buff.
                if (player.hasArcaneSurge()) {
                    counted = 0;
                    lastMade = ParticlePlayer.getImagesMade();
                    note(String.format(java.util.Locale.ROOT, "setup: five standing Drowned, the supported Fireball's key "
                                    + "held, aimed at the next Drowned every %d updates with the mana filled (test set-up); "
                                    + "the buff gained after %d updates; pictures made by the particle player so far %d "
                                    + "(prepared at loading: %d)", EVERY, waited, lastMade,
                            effects.getBuffEffects().arcaneSurgeArt().countPictures()));
                } else {
                    waited++;
                }
                return;
            }
            if (counted >= SAMPLE) {
                if (counted == SAMPLE) {
                    counted++;
                    pressKey(game, fireballKey(), false);
                    report();
                    game.stop();
                }
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            peak = Math.max(peak, effects.getBuffEffects().countArcaneSurgeParticles());
            buffed += player.hasArcaneSurge() ? 1 : 0;
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d: %.1f ms, %d live", counted,
                        game.getLastFrameMillis(), effects.getBuffEffects().countArcaneSurgeParticles()));
            }
            if (counted % EVERY == 0) {
                player.setManaForTesting(player.getMaximumMana());
                aimAt(pack.get(presses % pack.size()));
                presses++;
            }
            counted++;
            if (counted == 150) {
                FrameCapture.request("arcane_surge_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC9 shot arcane_surge_effect_frame_time at measured update "
                                + "150: buff on %b, Arcane Surge plays going on %d, live particles %d, Fireballs in the air %d",
                        player.hasArcaneSurge(), effects.getBuffEffects().getArcaneSurgePlays().size(),
                        effects.getBuffEffects().countArcaneSurgeParticles(), effects.countProjectiles()));
            }
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            int madeAfterFirst = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
            }
            note(frameTimeSummary("AC9 the Witch casting with Arcane Surge up, five Drowned in reach", measured));
            note(frameLimits("AC9", measured));
            // The bound from the file: a continuous emitter keeps rate x lifetime alive; one that is not,
            // rate x (min(emitter duration, 4 s) + lifetime).
            double bound = 0;
            StringBuilder terms = new StringBuilder();
            for (ParticlePlayer.Source source : effects.getBuffEffects().arcaneSurgeArt().getPhase(BuffArt.BUFF).getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double rate = block.curve("rate", 0).mean();
                boolean loops = block.number("infinite", 0) != 0;
                double term = loops ? rate * block.lifetime()
                        : rate * (Math.min(block.emitterDuration(), 4) + block.lifetime());
                bound += term;
                terms.append(terms.length() == 0 ? "" : " + ").append(String.format(java.util.Locale.ROOT,
                        loops ? "%.4f x %.3f" : "%.4f x (min(%.3f, 4) + %.3f)", rate, loops ? block.lifetime()
                                : block.emitterDuration(), block.lifetime()));
            }
            note(String.format(java.util.Locale.ROOT, "AC9 peak live Arcane Surge particles %d; the bound from the file %s "
                            + "= %.2f (continuous emitters: rate x lifetime); 1.5 x the bound = %.2f: under = %b; the buff "
                            + "on in %d of %d measured updates; plays started %d (renewals start none)", peak, terms, bound,
                    bound * 1.5, peak < bound * 1.5, buffed, SAMPLE, effects.getBuffEffects().countArcaneSurgePlaysStarted()));
            note(String.format(java.util.Locale.ROOT, "AC9 new BufferedImages made while drawing: %d in the first measured "
                            + "frame, %d in the %d frames after it (0 per frame after the first = %b); frames over 33 ms: %s",
                    madePerFrame.isEmpty() ? 0 : madePerFrame.get(0), madeAfterFirst, madePerFrame.size() - 1,
                    madeAfterFirst == 0, slow.isEmpty() ? "none" : String.join("; ", slow)));
        }
    }
}
