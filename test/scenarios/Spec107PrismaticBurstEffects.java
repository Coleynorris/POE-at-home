package scenarios;

import Exile.actors.CharacterClass;
import Exile.world.CollisionRules;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.PrismaticBurst;
import Exile.effects.PrismaticBurstArt;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 107-prismatic-burst-effects:
// Play Prismatic Burst's fire, cold and lightning bursts from the game's particle data.
public final class Spec107PrismaticBurstEffects {
    private Spec107PrismaticBurstEffects() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("prismatic_burst_effect", PrismaticBurstEffect::new);
        registry.register("prismatic_burst_effect_frame_time", PrismaticBurstEffectFrameTime::new);
    }

    // Spec 107: Prismatic Burst's effect. The Scion on the Strand with the beach's Rusted Sword, Spectral Throw and
    // Prismatic Burst Support linked in it, standing Drowned (life 100 000), the seeds fixed (spec 104's g13_burst
    // set-up). Shared by the two scenarios.
    abstract static class PrismaticScript extends StrikeEffectScript {
        protected static final PrismaticBurst.Element[] ELEMENTS = PrismaticBurst.Element.values();
        protected Item sword;
        protected Item throwGem;
        protected Item burstGem;
        protected double angle;

        // The beach's sword taken off the ground (test set-up), Spectral Throw in its first socket and Prismatic
        // Burst Support (both level 1) in the linked second one, the sword in her hand; no other monster.
        protected void armScion() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            GroundItem ground = zone.getInstance().getGroundItems().get(0);
            zone.getInstance().removeGroundItemNow(ground);
            sword = ground.item();
            throwGem = ItemGenerator.gem(GemType.SPECTRAL_THROW);
            burstGem = ItemGenerator.gem(GemType.PRISMATIC_BURST);
            sword.getSockets().get(0).setGem(throwGem);
            sword.getSockets().get(1).setGem(burstGem);
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sword);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
        }

        protected int throwKey() {
            return player().getSkillBar().getKey(slotOf(GemType.SPECTRAL_THROW));
        }

        protected SkillStats socketedThrow() {
            return skillOf(GemType.SPECTRAL_THROW).computeStats(player());
        }

        // The first direction (every 10 degrees from `fromDegrees`) with open ground and nothing that stops a
        // projectile over `reach` px from the player, in radians (as spec 104's scenarios).
        protected double clearAngle(double reach, double fromDegrees) {
            Player player = player();
            ZoneScene zone = zone();
            ZoneMap map = zone.getInstance().getMap();
            for (int step = 0; step < 36; step++) {
                double a = Math.toRadians(fromDegrees + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 10);
                boolean clear = true;
                for (double along = 0; along <= reach && clear; along += 8) {
                    double x = player.getFeetX() + Math.cos(a) * along;
                    double y = player.getFeetY() + Math.sin(a) * along;
                    clear = zone.isOpenGround(x, y) && !CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, x, y);
                }
                if (clear) {
                    return a;
                }
            }
            return Math.toRadians(fromDegrees);
        }

        // A standing Drowned `distance` px from the player along `along` (life 100 000).
        protected Monster drownedAt(double along, double distance, long seed) {
            Player player = player();
            double x = player.getFeetX() + Math.cos(along) * distance;
            double y = player.getFeetY() + Math.sin(along) * distance;
            Monster drowned = new StandingDrowned(x, y, seed, 1);
            drowned.placeAt(x, y);
            zone().prepare(drowned);
            zone().getInstance().addMonsterNow(drowned);
            drowned.setMaximumLife((int) LIFE);
            drowned.refillLife();
            return drowned;
        }

        // The cursor `distance` px from the player along `along` (kept on the screen).
        protected void aimAlong(double along, double distance) {
            ZoneScene zone = zone();
            Player player = player();
            int x = zone.getCamera().toScreenX(player.getFeetX() + Math.cos(along) * distance);
            int y = zone.getCamera().toScreenY(player.getFeetY() + Math.sin(along) * distance);
            game.getMouse().placeAt(Math.max(1, Math.min(Engine.Config.GAME_WIDTH - 2, x)),
                    Math.max(1, Math.min(Engine.Config.GAME_HEIGHT - 2, y)));
        }

        // The most particles alive at once by the files (spec 107 AC9): the largest element's sum over its played
        // emitters of rate x (emitter_duration + lifetime), times the bursts alive at once, ceil(the longest lifetime
        // / the cooldown) + 1. {per burst, bursts at once, the longest lifetime s, the element's index}.
        protected double[] particleBound() {
            PrismaticBurstArt art = zone().getEffects().getThrowEffects().getBurstArt();
            double largest = 0;
            int which = 0;
            double longest = 0;
            for (PrismaticBurst.Element element : ELEMENTS) {
                double sum = 0;
                for (ParticlePlayer.Source source : art.getPart(element).getSources()) {
                    sum += source.getBlock().curve("rate", 0).mean() * (source.getDuration() + source.getLifetime());
                    longest = Math.max(longest, source.getLifetime());
                }
                if (sum > largest) {
                    largest = sum;
                    which = element.ordinal();
                }
            }
            double cooldown = GemLevels.burst(GemType.PRISMATIC_BURST, 1).cooldownMillis() / 1000.0;
            int atOnce = (int) Math.ceil(longest / cooldown - 1e-9) + 1;
            return new double[]{largest, atOnce, longest, which};
        }
    }

    // Spec 107 AC1-AC8: the Scion throws at one Drowned 200 px away (spec 104's g13_burst), the burst forced to each
    // element in turn (shots a, b, c of each), then two runs with the element chosen by her attributes, the effect on
    // and off (the gameplay compared; shot no_effect), with the cooldown and a missed hit played.
    static class PrismaticBurstEffect extends PrismaticScript {
        // Shots a, b, c: on the update the burst starts, 250 ms and 600 ms later.
        private static final int[] SHOT_AT = {0, 15, 36};
        private static final String[] SUFFIX = {"_a", "_b", "_c"};
        private PrismaticBurst.Element running;
        private int burstsSeen;
        private int pressTick;
        private int hitTick = -1;
        private int limit;
        private final String[] report = new String[2];

        @Override
        protected String name() {
            return "prismatic_burst_effect";
        }

        @Override
        protected void script() {
            createCharacter(ScionScript.SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                armScion();
                // Away from the Dying Exile (east of her start: his name would lie over the burst).
                angle = clearAngle(560, 180);
                target = drownedAt(angle, 200, 4101);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("setup: the Strand, a new Scion; the beach's %s with Spectral Throw (level %d) and Prismatic "
                                + "Burst Support (level %d) linked (\"%s\"), in her hand; a standing Drowned (life %.0f) "
                                + "%.0f px away along %.0f degrees (spec 104's g13_burst: seed 4101, the line clear for 560 "
                                + "px; to the west, away from the Dying Exile); the skill effects and damage rolls seeded "
                                + "%d at the start of each run",
                        sword.getName(), throwGem.getGemLevel(), burstGem.getGemLevel(),
                        skillOf(GemType.SPECTRAL_THROW).describeSupports(), LIFE, distance(target, player()),
                        Math.toDegrees(angle), SEED));
                burstFileNotes();
                burstConstantNotes();
                burstSizeNotes();
                sameSeed();
            });
            // The area's name gone before the pictures.
            thenWhen(() -> !zone().getAreaBanner().isVisible(), 1, () -> {
            });
            for (PrismaticBurst.Element element : ELEMENTS) {
                elementRun(element);
            }
            gameplay(true);
            gameplay(false);
            then(1, () -> {
                PrismaticBurstArt.setShown(true);
                note("AC6 effect on:  " + report[0]);
                note("AC6 effect off: " + report[1]);
                note("AC6 gameplay equal with the effect on and off (element chosen, damage rolled, life lost, mana, "
                        + "the cooldown's answers at 300 and 900 ms, the second burst, the missed hit) = "
                        + report[0].equals(report[1]));
                SkillEffects effects = zone().getEffects();
                note(f("AC6 after the last effect: live Prismatic Burst particles %d, plays %d (0 = %b)",
                        effects.getThrowEffects().countBurstParticles(), effects.getThrowEffects().getBurstPlays().size(),
                        effects.getThrowEffects().countBurstParticles() == 0 && effects.getThrowEffects().getBurstPlays().isEmpty()));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
        }

        // AC5, AC7: one throw at the Drowned with the burst forced to `element`; its shots and lit pixels (watch).
        private void elementRun(PrismaticBurst.Element element) {
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && player().getState() != Creature.State.ATTACK
                    && zone().getEffects().getThrowEffects().getBurstPlays().isEmpty(), 3, () -> aimAlong(angle, 600));
            then(1, () -> {
                ZoneScene zone = zone();
                PrismaticBurstArt.setShown(true);
                zone.getCombat().getThrown().forceBurstElement(element);
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().getThrown().readyPrismaticBurst();
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                target.refillLife();
                player().setManaForTesting(player().getMaximumMana());
                burstsSeen = zone.getCombat().getLog().getBurstsTriggered();
                hitTick = -1;
                pressTick = ticks;
                limit = (int) Math.ceil(zone.getEffects().getThrowEffects().getBurstArt().getPart(element).longestLife() / DT - 1e-9) + 2;
                running = element;
                note(f("run %s: the burst forced to %s, attack rolls forced to hit, seeds %d; the throw's key pressed "
                        + "toward the Drowned", element.getWord(), element.getWord(), SEED));
                aimAlong(angle, 600);
                pressKey(game, throwKey(), true);
            });
            then(6, () -> pressKey(game, throwKey(), false));
            thenWhen(() -> hitTick >= 0 && ticks - hitTick > limit && zone().getCombat().getThrown().getThrownWeapons().isEmpty(), 1, () -> {
                note(f("run %s: bursts triggered by the throw %d (its way back came inside the cooldown: held back)",
                        running.getWord(), zone().getCombat().getLog().getBurstsTriggered() - burstsSeen));
                running = null;
                zone().getCombat().forceAttackRolls(null);
                zone().getCombat().getThrown().forceBurstElement(null);
            });
        }

        @Override
        protected void watch() {
            if (running == null) {
                return;
            }
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            if (hitTick < 0 && zone.getCombat().getLog().getBurstsTriggered() > burstsSeen) {
                hitTick = ticks;
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                PlayerCombat.Burst burst = zone.getCombat().getLog().getLastBurst();
                ParticlePlayer.Play play = effects.getThrowEffects().getLastBurstPlay();
                double apart = Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY());
                note(f("AC7 run %s: the burst triggered on update +%d after the press (element %s, centred on the Drowned "
                                + "= %b); its play started on this update = %b (it took %d update, live particles %d); "
                                + "play centre (%.1f, %.1f), the Drowned's feet (%.1f, %.1f): %.2f px apart (within 2 = "
                                + "%b); the effect file of the element's part: %s", running.getWord(), ticks - pressTick,
                        burst.element().getWord(), burst.centre() == target, play.getAge() == 1, play.getAge(),
                        play.countParticles(), play.getX(), play.getY(), target.getFeetX(), target.getFeetY(), apart,
                        apart <= 2, PrismaticBurstArt.EFFECT_FILES[running.ordinal()]));
            }
            if (hitTick < 0) {
                return;
            }
            int since = ticks - hitTick;
            for (int s = 0; s < SHOT_AT.length; s++) {
                if (since == SHOT_AT[s]) {
                    shot(s, since);
                }
            }
            if (since == limit) {
                double[] lit = litAndHue(effects.getThrowEffects().getBurstPlays(), target.getFeetX(), target.getFeetY());
                double longest = effects.getThrowEffects().getBurstArt().getPart(running).longestLife();
                note(f("AC3 / AC5 run %s: %d updates after the start (the part's longest life %.3f s = %d updates, + 2): "
                                + "lit pixels round the Drowned %.0f, live particles %d, plays %d (0 = %b)",
                        running.getWord(), since, longest, limit - 2, lit[0], effects.getThrowEffects().countBurstParticles(),
                        effects.getThrowEffects().getBurstPlays().size(), lit[0] == 0 && effects.getThrowEffects().countBurstParticles() == 0));
            }
        }

        private void shot(int s, int since) {
            String name = "prismatic_burst_effect_" + running.getWord() + SUFFIX[s];
            FrameCapture.request(name);
            SkillEffects effects = zone().getEffects();
            double[] lit = litAndHue(effects.getThrowEffects().getBurstPlays(), target.getFeetX(), target.getFeetY());
            note(f("AC5 shot %s: %d updates (%d ms) after the burst started; plays %d, live particles %d; lit pixels of "
                            + "the effect drawn alone round the Drowned %.0f (> 0 = %b; farthest %.0f px); their mean "
                            + "colour (%.0f, %.0f, %.0f) on the grey probe, mean hue %.0f degrees (%s)", name, since,
                    since * 1000 / 60, effects.getThrowEffects().getBurstPlays().size(), effects.getThrowEffects().countBurstParticles(), lit[0], lit[0] > 0,
                    lit[1], lit[3], lit[4], lit[5], lit[2], hueName(lit[0], lit[2])));
        }

        // AC6, AC7: a supported hit through the thrown weapon's own path on one Drowned (the element by the attributes,
        // seeded), a hit 300 ms later on it, a hit on a second Drowned 900 ms after the burst, a missed hit; the effect
        // on or off.
        private void gameplay(boolean on) {
            Monster[] pair = new Monster[2];
            StringBuilder text = new StringBuilder();
            double[] first = new double[1];
            int[] mark = new int[2];
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && zone().getEffects().getThrowEffects().getBurstPlays().isEmpty(), 1, () -> {
                ZoneScene zone = zone();
                PrismaticBurstArt.setShown(on);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                pair[0] = drownedAt(angle, 200, 4701);
                pair[1] = drownedAt(angle + Math.toRadians(60), 200, 4702);
                target = pair[0];
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().getThrown().readyPrismaticBurst();
                player().setManaForTesting(player().getMaximumMana() / 2);
                note(f("run effect %s: two standing Drowned 200 px away (seeds 4701, 4702; %.0f px apart), the element "
                                + "chosen by her attributes, seeds %d, attack rolls forced to hit; hits through the thrown "
                                + "weapon's path (ZoneScene.throwHitOnce)", on ? "on" : "off",
                        distance(pair[0], pair[1]), SEED));
            });
            then(18, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                mark[0] = effects.getThrowEffects().getBurstPlaysStarted();
                mark[1] = zone.getCombat().getLog().getBurstsTriggered();
                double before = player().getMana();
                zone.getCombat().getThrown().throwHitOnce(pair[0], socketedThrow());
                double after = player().getMana();
                PlayerCombat.Burst burst = zone.getCombat().getLog().getLastBurst();
                first[0] = zone.getCombat().getThrown().getLastBurstMillis();
                text.append(f("first hit: bursts %d, element %s, rolled %s, life lost %s, monsters hit %d; mana %.3f -> "
                                + "%.3f (no cost = %b)", zone.getCombat().getLog().getBurstsTriggered() - mark[1], burst.element().getWord(),
                        burst.rolled(), burst.lifeLost(), burst.hit().size(), before, after, before == after));
                ParticlePlayer.Play play = effects.getThrowEffects().getBurstPlaysStarted() > mark[0] ? effects.getThrowEffects().getLastBurstPlay() : null;
                note(f("AC7 effect %s, first hit: plays started %d; %s", on ? "on" : "off",
                        effects.getThrowEffects().getBurstPlaysStarted() - mark[0], play == null ? "no play (the effect off)"
                                : f("centre (%.1f, %.1f), the Drowned's feet (%.1f, %.1f): %.2f px (within 2 = %b)",
                                play.getX(), play.getY(), pair[0].getFeetX(), pair[0].getFeetY(),
                                Math.hypot(play.getX() - pair[0].getFeetX(), play.getY() - pair[0].getFeetY()),
                                Math.hypot(play.getX() - pair[0].getFeetX(), play.getY() - pair[0].getFeetY()) <= 2)));
                if (!on) {
                    FrameCapture.request("prismatic_burst_effect_no_effect");
                    note(f("AC5 shot prismatic_burst_effect_no_effect: the burst (%s) just triggered with the effect "
                                    + "off: plays %d, live particles %d, lit pixels round the Drowned %.0f",
                            burst.element().getWord(), effects.getThrowEffects().getBurstPlays().size(), effects.getThrowEffects().countBurstParticles(),
                            litAndHue(effects.getThrowEffects().getBurstPlays(), pair[0].getFeetX(), pair[0].getFeetY())[0]));
                }
            });
            then(36, () -> {
                ZoneScene zone = zone();
                int before = zone.getCombat().getLog().getBurstsTriggered();
                double millis = zone.getCombat().getZoneMillis() - first[0];
                zone.getCombat().getThrown().throwHitOnce(pair[0], socketedThrow());
                text.append(f("; a hit %.0f ms after the burst: bursts %d (none = %b)", millis,
                        zone.getCombat().getLog().getBurstsTriggered() - before, zone.getCombat().getLog().getBurstsTriggered() == before));
            });
            then(1, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                int before = zone.getCombat().getLog().getBurstsTriggered();
                int plays = effects.getThrowEffects().getBurstPlaysStarted();
                double millis = zone.getCombat().getZoneMillis() - first[0];
                zone.getCombat().getThrown().throwHitOnce(pair[1], socketedThrow());
                PlayerCombat.Burst burst = zone.getCombat().getLog().getLastBurst();
                text.append(f("; a hit on the second Drowned %.0f ms after the first burst: bursts %d (one = %b), element "
                                + "%s, rolled %s", millis, zone.getCombat().getLog().getBurstsTriggered() - before,
                        zone.getCombat().getLog().getBurstsTriggered() - before == 1, burst.element().getWord(), burst.rolled()));
                ParticlePlayer.Play play = effects.getThrowEffects().getBurstPlaysStarted() > plays ? effects.getThrowEffects().getLastBurstPlay() : null;
                int alive = 0;
                for (ParticlePlayer.Play each : effects.getThrowEffects().getBurstPlays()) {
                    alive += each.isOver() ? 0 : 1;
                }
                note(f("AC7 effect %s, the second Drowned's burst %.0f ms after the first: plays started %d; %s; plays "
                                + "alive at once %d%s", on ? "on" : "off", millis,
                        effects.getThrowEffects().getBurstPlaysStarted() - plays, play == null ? "no play (the effect off)"
                                : f("its centre (%.1f, %.1f), that Drowned's feet (%.1f, %.1f): %.2f px (within 2 = %b)",
                                play.getX(), play.getY(), pair[1].getFeetX(), pair[1].getFeetY(),
                                Math.hypot(play.getX() - pair[1].getFeetX(), play.getY() - pair[1].getFeetY()),
                                Math.hypot(play.getX() - pair[1].getFeetX(), play.getY() - pair[1].getFeetY()) <= 2),
                        alive, on ? f(" (two = %b)", alive == 2) : " (the effect off: none drawn)"));
            });
            then(1, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                zone.getCombat().forceAttackRolls(false);
                zone.getCombat().getThrown().readyPrismaticBurst();
                int before = zone.getCombat().getLog().getBurstsTriggered();
                int plays = effects.getThrowEffects().getBurstPlaysStarted();
                Damage missed = zone.getCombat().getThrown().throwHitOnce(pair[0], socketedThrow());
                zone.getCombat().forceAttackRolls(null);
                text.append(f("; a missed hit (rolls forced to miss): hit %s, bursts %d", missed,
                        zone.getCombat().getLog().getBurstsTriggered() - before));
                note(f("AC6 effect %s, a missed hit: hit = %s, bursts %d, plays started %d (0 = %b)", on ? "on" : "off",
                        missed, zone.getCombat().getLog().getBurstsTriggered() - before, effects.getThrowEffects().getBurstPlaysStarted() - plays,
                        effects.getThrowEffects().getBurstPlaysStarted() == plays));
            });
            thenWhen(() -> zone().getEffects().getThrowEffects().getBurstPlays().isEmpty(), 1, () -> {
                text.append(f("; the Drowned's life now %.4f and %.4f", pair[0].getLife(), pair[1].getLife()));
                report[on ? 0 : 1] = text.toString();
                note(f("AC6 effect %s: all plays over: live particles %d (0 = %b)", on ? "on" : "off",
                        zone().getEffects().getThrowEffects().countBurstParticles(), zone().getEffects().getThrowEffects().countBurstParticles() == 0));
            });
        }

        private static String hueName(double lit, double hue) {
            if (lit <= 0) {
                return "none lit";
            }
            return hue < 45 || hue >= 330 ? "red-orange" : hue < 75 ? "yellow" : hue < 165 ? "green"
                    : hue < 260 ? "blue" : "purple";
        }

        // The plays drawn alone on the mid-grey probe of litAround: {lit pixels, farthest px, the hue of their mean
        // colour (degrees), that mean colour r, g, b}.
        private static double[] litAndHue(java.util.List<ParticlePlayer.Play> plays, double x, double y) {
            int side = 900;
            java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(side, side,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = probe.createGraphics();
            g.setColor(new java.awt.Color(128, 128, 128));
            g.fillRect(0, 0, side, side);
            g.translate(side / 2.0 - x, side / 2.0 - y);
            Engine.Canvas canvas = new Engine.Canvas(g, probe);
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
            g.dispose();
            int count = 0;
            double far = 0;
            long[] sum = new long[3];
            for (int py = 0; py < side; py++) {
                for (int px = 0; px < side; px++) {
                    int rgb = probe.getRGB(px, py);
                    int r = (rgb >> 16) & 255;
                    int gr = (rgb >> 8) & 255;
                    int b = rgb & 255;
                    if (Math.max(Math.abs(r - 128), Math.max(Math.abs(gr - 128), Math.abs(b - 128))) > 25) {
                        count++;
                        far = Math.max(far, Math.hypot(px - side / 2.0, py - side / 2.0));
                        sum[0] += r;
                        sum[1] += gr;
                        sum[2] += b;
                    }
                }
            }
            double[] mean = new double[3];
            for (int c = 0; c < 3; c++) {
                mean[c] = count == 0 ? 0 : sum[c] / (double) count;
            }
            float[] hsb = java.awt.Color.RGBtoHSB((int) Math.round(mean[0]), (int) Math.round(mean[1]),
                    (int) Math.round(mean[2]), null);
            return new double[]{count, Math.round(far), hsb[0] * 360.0, mean[0], mean[1], mean[2]};
        }

        // AC1, AC2, AC3: the file, what each element plays and what not, the rig, each played emitter, the timing.
        private void burstFileNotes() {
            PrismaticBurstArt art = zone().getEffects().getThrowEffects().getBurstArt();
            ParticleFile file = art.getFile();
            String[] parts = new String[ELEMENTS.length];
            ParticlePlayer.Phase[] phases = new ParticlePlayer.Phase[ELEMENTS.length];
            for (PrismaticBurst.Element element : ELEMENTS) {
                parts[element.ordinal()] = element.getWord();
                phases[element.ordinal()] = art.getPart(element);
            }
            note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/elemental_burst/*\"): cold_burst.ao, "
                    + "fire_burst.ao, lightning_burst.ao (3 files); all three exported into one file");
            for (PrismaticBurst.Element element : ELEMENTS) {
                note("AC1 element " + element.getWord() + " = " + PrismaticBurstArt.EFFECT_FILES[element.ordinal()]
                        + ", picked by " + PrismaticBurstArt.PICKED_BY[element.ordinal()]);
            }
            if (file == null) {
                note("AC1 Prismatic Burst particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            fileNotes("Prismatic Burst", file, PrismaticBurstArt.FOLDER, parts, phases, art.getGiven());
            for (PrismaticBurst.Element element : ELEMENTS) {
                String effect = PrismaticBurstArt.EFFECT_FILES[element.ordinal()];
                int emitters = 0;
                int mesh = 0;
                int distortion = 0;
                int trails = 0;
                for (ParticleFile.Emitter block : file.getBlocks()) {
                    boolean mine = false;
                    for (ParticleFile.Start start : block.starts()) {
                        mine |= start.file().endsWith("/" + effect);
                    }
                    if (!mine) {
                        continue;
                    }
                    if (block.isTrail()) {
                        trails++;
                    } else {
                        emitters++;
                    }
                    mesh += block.isMesh() ? 1 : 0;
                    distortion += block.isDistortion() ? 1 : 0;
                }
                note(f("AC1 %s (%s): emitters %d (mesh %d, distortion %d: the distortions are mesh emitters too), trails "
                                + "%d; played %d (the sphere meshes drawn as their sphere seen from the camera), not "
                                + "played %d (the distortion emitters: they only bend the picture behind them)",
                        element.getWord(), effect, emitters, mesh, distortion, trails,
                        art.getPart(element).getSources().size(), art.getPart(element).getNotDrawn().size()));
            }
            for (String line : art.getRigNotes()) {
                note("AC1 rig (EffectRig: <element>_burst.ao.json -> boom.ast.json, boom.ast.tracks.bin, "
                        + "boom.amd.json): " + line);
            }
            note("AC1 the sphere meshes (poe_data_tools translate, kept beside the file): mid_sphere.fmt.json and "
                    + "low_sphere_nds.fmt.json (Art/Models/Effects/template_models/normalized_prtcls/, bounding box "
                    + "-99.0501..99.0501 on x, y and z); the core graphs fire_core / cold_core / lightning_core.fxgraph "
                    + "(the materials' own graphs) and the shared luminancefb_once_alphasmoothstep.fxgraph (extract). "
                    + "Their size: the file's size curve x emit_scale as the mesh's scale (Phase.addMesh)");
            for (String line : art.getMeshNotes()) {
                note("AC1 mesh: " + line);
            }
            note("AC1 the lava splash under the ground plane (its gravity takes it below the play's ground): hidden, "
                    + "not drawn through the ground (ParticlePlayer.setHidesBelowGround); it still lives its whole life");
            note("AC1 the smoke's pictures (ParticlePlayer.setReadsGraphs): the file names muddle_double.png for both "
                    + "smoke emitters, a noise their materials only bend the picture by (MuddleTex / "
                    + "MuddleTex_ByAlpha: a UV distortion). Kept beside the file, extracted from the game "
                    + "(poe_data_tools extract / dump-art): lava_splash_2x2.mat and its own graph "
                    + "lava_splash_2x2.fxgraph (SampleTexture base_color_texture "
                    + "Art/particles/EnduranceSlam_02/impact/lava_splash_2X2_DXT1.dds, its red channel to AlbedoColor "
                    + "xyz and, times the vertex alpha, to w) -> lava_splash_2x2_dxt1.png; smoke_2x2.mat and the shared "
                    + "graph it names first, Effects/Graphs/General/Smoke.fxgraph (InputTexture 01.Smoke_tex "
                    + "Art/particles/lib/smoke/smoke_BC7.dds, not set by the material) -> smoke_bc7.png");
            note("AC1 the .ao files' fields not read (fire_burst.ao.json, the same in the other two): AnimatedRender "
                    + "z_translation 50 (its meaning unverified: the burst stays on the rig's own heights), the "
                    + "SoundEvents (Audio/Sound Effects/Skills/PrismaticBurst/OnHit_<element>: sounds are out of scope)");
            emitterNotes("Prismatic Burst", parts, phases, new String[]{
                    "fire: at the hit monster's feet on the update a fire burst is placed",
                    "cold: at the hit monster's feet on the update a cold burst is placed",
                    "lightning: at the hit monster's feet on the update a lightning burst is placed"});
            for (PrismaticBurst.Element element : ELEMENTS) {
                for (ParticlePlayer.Source source : art.getPart(element).getSources()) {
                    note(f("AC2 %s %s: %s; born on %s; picture drawn %s%s", element.getWord(),
                            source.getBlock().label(), source.getBlock().type(), source.getShapeName() == null
                                    ? "the play's point" : source.getShapeName(), source.getBasePicture() == null
                                    ? source.getBlock().texture() + " (the file's texture)"
                                    : source.getBasePicture() + " (its material's graph, the file's "
                                    + source.getBlock().texture() + " only an input of it)",
                            source.getAlphaChannel() < 0 ? "" : ", its alpha the picture's "
                                    + "RGBA".charAt(source.getAlphaChannel()) + " channel (the graph's)"));
                }
            }
            note("AC2 direction: none. The played emitters are sphere, cylinder and point emitters, sent all round "
                    + "from their shape or with their spread of pi (ParticlePlayer.Source.setShape); the play's angle (0) "
                    + "is not used by any of them. No emitter plays that the file does not name (each source is a block "
                    + "of the file)");
            lifetimeNotes("Prismatic Burst", parts, phases, 0);
            note(f("AC9 warm-up at loading %.2f ms; pictures prepared %d", art.getWarmUpMillis(), art.countPictures()));
        }

        private void burstConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none beyond the world unit. PrismaticBurstArt: the folder, file and "
                    + "effect file names and the table rows' names (text), WARM_UP_LIMIT = 120 updates (a warm-up play's "
                    + "longest run at loading, the other arts' value). The shapes' radius and height come from the rig "
                    + "(boom.ast); the spheres' radius from their mesh, the cores' and bolts' constants from their "
                    + "graphs, the power shells' colour from the file's tint. ParticlePlayer.setShape, setStanding, "
                    + "setAlphaInPicture, setHidesBelowGround, SkillEffects, ZoneScene: none");
            note("AC4 removed (scope 5): PrismaticBurst.Flash (the hand-made disc, rim, glow and core), FLASH_UPDATES "
                    + "(30), the elements' disc / rim / glow / core colours and their core colour, ZoneScene's "
                    + "burstFlashes list and its update and draw: every element's file gives drawable emitters. Kept: "
                    + "Element.getColour() (the damage numbers' colour)");
        }

        // Scope 4: each element's play headless at the Drowned's feet, every second update until it ends: the
        // farthest lit pixel from the feet against the burst's radius.
        private void burstSizeNotes() {
            PrismaticBurstArt art = zone().getEffects().getThrowEffects().getBurstArt();
            GemLevels.BurstRow row = GemLevels.burst(GemType.PRISMATIC_BURST, burstGem.getGemLevel());
            double radius = PrismaticBurst.radius(row);
            for (PrismaticBurst.Element element : ELEMENTS) {
                ParticlePlayer.Play play = art.start(element, target.getFeetX(), target.getFeetY(), 4242);
                int farthest = 0;
                int farthestAt = 0;
                for (int u = 1; !play.isOver() && u < 400; u++) {
                    play.update();
                    if (u % 2 == 1) {
                        int[] lit = litAround(java.util.List.of(play), target.getFeetX(), target.getFeetY());
                        if (lit[1] > farthest) {
                            farthest = lit[1];
                            farthestAt = u;
                        }
                    }
                }
                note(f("scope 4 %s: the lit pixels end %d px from the monster's feet at their largest extent (+%d ms, "
                                + "a headless play seeded 4242); the burst's radius (PrismaticBurst.radius at gem level %d) "
                                + "%.1f px; ratio %.2f. Not resized: a mismatch is a finding; the damage area stays the "
                                + "radius", element.getWord(), farthest, farthestAt * 1000 / 60, burstGem.getGemLevel(),
                        radius, farthest / radius));
            }
        }

        // AC8: each element's burst headless from the same seed twice, positions 300 ms (18 updates) after the start.
        private void sameSeed() {
            for (PrismaticBurst.Element element : ELEMENTS) {
                java.util.List<double[]> one = headless(element, 4242);
                java.util.List<double[]> two = headless(element, 4242);
                int sampled = 0;
                int equal = 0;
                for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                    for (int c = 0; c < 2 && sampled < 32; c++) {
                        sampled++;
                        equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                    }
                }
                note(f("AC8 %s: a burst headless (a new SkillEffects seeded 4242, twice, at the Drowned's feet), 300 ms "
                                + "after the start: live particles %d and %d; %d of %d sampled values equal (32 of 32 = %b)",
                        element.getWord(), one.size(), two.size(), equal, sampled, equal == sampled && sampled == 32));
            }
        }

        private java.util.List<double[]> headless(PrismaticBurst.Element element, long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            effects.getThrowEffects().addPrismaticBurst(element, target.getFeetX(), target.getFeetY());
            for (int i = 0; i < 18; i++) {
                effects.getThrowEffects().updateBurstPlays();
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getThrowEffects().getBurstPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }
    }

    // Spec 107 AC9: the Scion throwing (the key held, Prismatic Burst linked) at five standing Drowned around her for
    // 300 updates (spec 104's g13_scion_frame_time): frame times, peak live particles against the bound the file gives,
    // new pictures made while drawing.
    static class PrismaticBurstEffectFrameTime extends PrismaticScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int peakPlays;
        private int lastMade;
        private int aimed;
        private int burstsBefore;
        private int playsBefore;
        private double[] bound;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "prismatic_burst_effect_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(ScionScript.SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                armScion();
            });
            then(1, () -> {
                ZoneScene zone = zone();
                for (int i = 0; i < 5; i++) {
                    Monster drowned = standing(250, 4900 + i, 1, -90 + i * 72);
                    drowned.setMaximumLife((int) LIFE);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                burstsBefore = zone.getCombat().getLog().getBurstsTriggered();
                playsBefore = zone.getEffects().getThrowEffects().getBurstPlaysStarted();
                bound = particleBound();
                note(f("AC9 setup: the Rusted Sword with Spectral Throw and Prismatic Burst Support (\"%s\"), five "
                                + "standing Drowned (life %.0f) 250 px around her; the key held, the aim on the next "
                                + "Drowned every %d updates, mana filled each time",
                        skillOf(GemType.SPECTRAL_THROW).describeSupports(), LIFE, EVERY));
                note(f("AC9 bound from the file: the largest element (%s): its played emitters' sum of rate x "
                                + "(emitter_duration + lifetime) = %.0f particles per burst; bursts alive at once: "
                                + "ceil(the longest played lifetime %.3f s / the %d ms cooldown) + 1 = %.0f; bound %.0f, "
                                + "1.5 x = %.0f", ELEMENTS[(int) bound[3]].getWord(), bound[0], bound[2],
                        GemLevels.burst(GemType.PRISMATIC_BURST, 1).cooldownMillis(), bound[1], bound[0] * bound[1],
                        1.5 * bound[0] * bound[1]));
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, throwKey(), false);
                SkillEffects effects = zone.getEffects();
                java.util.List<Double> measured = frames.subList(1, frames.size());
                int madeAfterFirst = 0;
                for (int i = 1; i < made.size(); i++) {
                    madeAfterFirst += made.get(i);
                }
                note(frameTimeSummary("AC9 " + RUN + " updates, the Scion using Spectral Throw (" + zone.getCombat().getLog().getThrowsMade()
                        + " weapons thrown, " + zone.getCombat().getLog().getThrowHits().size() + " hit rolls, "
                        + (zone.getCombat().getLog().getBurstsTriggered() - burstsBefore) + " bursts, "
                        + (effects.getThrowEffects().getBurstPlaysStarted() - playsBefore) + " burst plays started)", measured));
                note(frameLimits("AC9", measured));
                double limit = bound[0] * bound[1];
                note(f("AC9 peak live Prismatic Burst particles %d (peak plays at once %d); the bound %.0f, 1.5 x = %.0f: "
                        + "peak under it = %b", peak, peakPlays, limit, 1.5 * limit, peak < 1.5 * limit));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                        + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0), madeAfterFirst,
                        Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        private void step(int update) {
            SkillEffects effects = zone().getEffects();
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
                int now = ParticlePlayer.getImagesMade();
                made.add(now - lastMade);
                lastMade = now;
            } else {
                lastMade = ParticlePlayer.getImagesMade();
            }
            peak = Math.max(peak, effects.getThrowEffects().countBurstParticles());
            peakPlays = Math.max(peakPlays, effects.getThrowEffects().getBurstPlays().size());
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, throwKey(), true);
                }
            }
            // A fresh burst (at most 10 updates old, so its sparks and smoke are still out); any live one near the end.
            ParticlePlayer.Play newest = effects.getThrowEffects().getLastBurstPlay();
            boolean fresh = newest != null && !newest.isOver() && newest.getAge() <= 10;
            if (update >= 150 && !shotTaken && effects.getThrowEffects().countBurstParticles() > 0 && (fresh || update >= 280)) {
                shotTaken = true;
                FrameCapture.request("prismatic_burst_effect_frame_time");
                ParticlePlayer.Play play = effects.getThrowEffects().getLastBurstPlay();
                note(f("AC9 shot prismatic_burst_effect_frame_time: update %d, burst plays %d, live particles %d, the "
                                + "newest play %d updates old at (%.0f, %.0f)", update, effects.getThrowEffects().getBurstPlays().size(),
                        effects.getThrowEffects().countBurstParticles(), play.getAge(), play.getX(), play.getY()));
            }
        }
    }
}
