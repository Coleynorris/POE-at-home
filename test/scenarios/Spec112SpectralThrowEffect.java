package scenarios;

import Exile.combat.ProjectileBehaviour;
import Exile.combat.ThrownWeapons;
import Exile.actors.CharacterClass;
import Exile.world.CollisionRules;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.effects.GameMaterial;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.items.SocketColour;
import Exile.combat.SpectralThrow;
import Exile.effects.SpectralThrowArt;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec107PrismaticBurstEffects.PrismaticScript;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 112-spectral-throw-effect:
// Play Spectral Throw's weapon trail, wind and impact from the game's particle data.
public final class Spec112SpectralThrowEffect {
    private Spec112SpectralThrowEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("spectral_throw_effect", SpectralThrowEffect::new);
        registry.register("spectral_throw_effect_frame_time", SpectralThrowEffectFrameTime::new);
    }

    // Spec 112: Spectral Throw's effect. The Scion on the Strand with the beach's Rusted Sword and Spectral Throw in its
    // first socket (spec 104's g13_spectral_throw set-up), standing Drowned (life 100 000), the seeds fixed. Shared by
    // the two scenarios.
    abstract static class SpectralEffectScript extends PrismaticScript {
        protected static final String[] PARTS = {SpectralThrowArt.FLIGHT, SpectralThrowArt.IMPACT};
        // How far north of her start she is placed for the pictures (px).
        private static final double CLEAR_OF_EXILE = 260;
        // One flight out and back: 500 px at 18 px an update, twice (spec 104), in updates.
        protected static final int FLIGHT_UPDATES = (int) Math.ceil(SpectralThrow.RANGE / SpectralThrow.SPEED) * 2;

        // The sword in her hand with Spectral Throw alone (its linked socket emptied), or with `support` linked.
        protected void armThrow(Item support) {
            armScion();
            sword.getSockets().get(1).setGem(null);
            if (support != null) {
                // The sword's second socket made green and linked for a green support (test set-up).
                sword.setSockets(java.util.List.of(sword.getSockets().get(0).getColour(), SocketColour.GREEN),
                        new boolean[]{true});
                sword.getSockets().get(0).setGem(throwGem);
                sword.getSockets().get(1).setGem(support);
            }
            player().refreshSkills();
            game.getGamePad().watchSkillKeys(player().getSkillBar().getKeys());
        }

        protected SpectralThrowArt art() {
            return zone().getEffects().getThrowEffects().getThrowArt();
        }

        // A clear line for the whole flight that stays on the screen (the cursor 600 px out must be on it, so the weapon
        // goes its full range): the first of the directions within 30 degrees of west, then of east, clear for `reach`
        // px (clearAngle's rule), in radians; west when none is.
        protected double flatAngle(double reach) {
            Player player = player();
            // Out of the Dying Exile's way first: his name label lies just east of her start (test set-up).
            if (zone().isOpenGround(player.getFeetX(), player.getFeetY() - CLEAR_OF_EXILE)) {
                player.placeAt(player.getFeetX(), player.getFeetY() - CLEAR_OF_EXILE);
            }
            ZoneScene zone = zone();
            ZoneMap map = zone.getInstance().getMap();
            for (double from : new double[]{180, 0}) {
                for (int step = 0; step < 7; step++) {
                    double a = Math.toRadians(from + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 10);
                    boolean clear = true;
                    for (double along = 0; along <= reach && clear; along += 8) {
                        double x = player.getFeetX() + Math.cos(a) * along;
                        double y = player.getFeetY() + Math.sin(a) * along;
                        clear = zone.isOpenGround(x, y)
                                && !CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, x, y);
                    }
                    if (clear) {
                        return a;
                    }
                }
            }
            return Math.PI;
        }

        protected ParticlePlayer.Phase[] phases() {
            return new ParticlePlayer.Phase[]{art().getPhase(SpectralThrowArt.FLIGHT),
                    art().getPhase(SpectralThrowArt.IMPACT)};
        }

        // The most particles of one play of a moment alive at once by the file (spec 112 AC9): over its played
        // emitters, rate x (min(emitter_duration, the flight's seconds) + lifetime), or rate x lifetime for a
        // continuous one.
        protected static double playBound(ParticlePlayer.Phase phase) {
            double flightSeconds = FLIGHT_UPDATES * ParticlePlayer.SECONDS_PER_UPDATE;
            double bound = 0;
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double rate = block.curve("rate", 0).mean();
                bound += block.number("infinite", 0) != 0 ? rate * source.getLifetime()
                        : rate * (Math.min(source.getDuration(), flightSeconds) + source.getLifetime());
            }
            return bound;
        }

        // The plays drawn alone (both layers) on a mid-grey probe centred on (x, y): {pixels changed by more than 25 of
        // 255 in a channel (litAround's rule), the farthest of them from (x, y) px, pixels changed at all, the farthest
        // of those}.
        static int[] litProbe(java.util.List<ParticlePlayer.Play> plays, double x, double y) {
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
            int lit = 0;
            int changed = 0;
            double far = 0;
            double farChanged = 0;
            for (int py = 0; py < side; py++) {
                for (int px = 0; px < side; px++) {
                    int rgb = probe.getRGB(px, py);
                    int change = Math.max(Math.abs(((rgb >> 16) & 255) - 128), Math.max(Math.abs(((rgb >> 8) & 255)
                            - 128), Math.abs((rgb & 255) - 128)));
                    double d = Math.hypot(px - side / 2.0, py - side / 2.0);
                    if (change > 0) {
                        changed++;
                        farChanged = Math.max(farChanged, d);
                    }
                    if (change > 25) {
                        lit++;
                        far = Math.max(far, d);
                    }
                }
            }
            return new int[]{lit, (int) Math.round(far), changed, (int) Math.round(farChanged)};
        }
    }

    // Spec 112 AC1-AC8: one throw at a Drowned 350 px away along a clear line (the cursor 600 px out: the weapon goes
    // its whole 500 px range), the effect on (shots a, b, c, impact, end), then the same throw with the effect off
    // (shot no_effect, the gameplay compared); the file's notes, the timing, the size, the same-seed check.
    static class SpectralThrowEffect extends SpectralEffectScript {
        private static final int SHOT_DELAY = 6;
        private static final double DROWNED_DISTANCE = 350;
        private boolean running;
        private boolean on;
        private int throwsBefore;
        private int impactsBefore;
        private int throwTick;
        private SpectralThrow followed;
        private ParticlePlayer.Play flight;
        private int turnTick;
        private int firstHitTick;
        private int passTick;
        private int vanishTick;
        private int endAfter;
        private int bornAtStop;
        private double manaAtVanish;
        private final java.util.List<String> samples = new java.util.ArrayList<>();
        private int samplesWithin;
        private final String[] report = new String[2];

        @Override
        protected String name() {
            return "spectral_throw_effect";
        }

        @Override
        protected void script() {
            createCharacter(ScionScript.SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                armThrow(null);
                // Across the screen, so the whole 500 px flight is in the pictures (west first: the Dying Exile lies
                // east of her start).
                angle = flatAngle(560);
                target = drownedAt(angle, DROWNED_DISTANCE, 4001);
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("setup: the Strand, a new Scion; the beach's %s with Spectral Throw (level %d) alone (\"%s\"), in "
                                + "her hand; a standing Drowned (life %.0f, seed 4001) %.0f px away along %.0f degrees (the "
                                + "first line within 30 degrees of west, then of east, clear of anything that stops a "
                                + "projectile for 560 px: across the screen, so the whole flight is in the pictures); the "
                                + "cursor 600 px along the line (the weapon flies its whole %.0f px); "
                                + "attack rolls forced to hit; the skill effects and damage rolls seeded %d at the start "
                                + "of each run", sword.getName(), throwGem.getGemLevel(),
                        skillOf(GemType.SPECTRAL_THROW).describeSupports(), LIFE, distance(target, player()),
                        Math.toDegrees(angle), SpectralThrow.RANGE, SEED));
                throwFileNotes();
                throwConstantNotes();
                throwSizeNotes();
                sameSeed();
            });
            // The area's name gone before the pictures.
            thenWhen(() -> !zone().getAreaBanner().isVisible(), 1, () -> {
            });
            run(true);
            run(false);
            then(1, () -> {
                SpectralThrowArt.setShown(true);
                note("AC6 effect on:  " + report[0]);
                note("AC6 effect off: " + report[1]);
                note("AC6 gameplay equal with the effect on and off (throws, rolls, hits, misses, the Drowned's hit "
                        + "updates, its life after the return, the mana, the flight's updates out and back, the turning "
                        + "point) = " + report[0].equals(report[1]));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
            deathInFlight();
        }

        // Attempt 1's review: the Scion dies with a weapon in the air (ZoneScene.onPlayerDeath clears the weapons):
        // its flight must stop emitting on the update of the death and its particles fade out, not stay at the dead
        // weapon's last point.
        private void deathInFlight() {
            ParticlePlayer.Play[] play = new ParticlePlayer.Play[1];
            SpectralThrow[] weapon = new SpectralThrow[1];
            int[] born = new int[1];
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && player().getState() != Creature.State.ATTACK
                    && zone().getEffects().getThrowEffects().countThrowParticles() == 0, 3, () -> aimAlong(angle, 600));
            then(1, () -> {
                SpectralThrowArt.setShown(true);
                zone().getCombat().seedSkillEffects(SEED);
                player().setManaForTesting(player().getMaximumMana());
                throwsBefore = zone().getCombat().getLog().getThrowsMade();
                aimAlong(angle, 600);
                pressKey(game, throwKey(), true);
            });
            then(6, () -> pressKey(game, throwKey(), false));
            thenWhen(() -> zone().getCombat().getLog().getThrowsMade() > throwsBefore && !zone().getCombat().getThrown().getThrownWeapons().isEmpty()
                    && zone().getCombat().getThrown().getThrownWeapons().get(0).getAge() >= 20, 1, () -> {
                weapon[0] = zone().getCombat().getThrown().getThrownWeapons().get(0);
                play[0] = zone().getEffects().getThrowEffects().getLastThrowFlight();
                Player player = player();
                player.takeHit(new Damage(1000000, 0, 0, 0), new java.util.Random(1));
                note(f("death test: the Scion killed by a test hit (life %.1f, dead = %b) with weapon %d in the air "
                                + "(flight update %d at (%.0f, %.0f)); its flight play live particles %d",
                        player.getLife(), player.isDead(), weapon[0].getId(), weapon[0].getAge(), weapon[0].getX(),
                        weapon[0].getY(), play[0].countParticles()));
            });
            // A step's wait runs after it: the next check comes the longest life + 2 updates after the death, the
            // longer of the flight's and the impact's (the weapon may have hit just before: that impact fades too).
            // Counted while the script is built, before any zone: the art is read from its own loader.
            then((int) Math.ceil(Math.max(SpectralThrowArt.get().getPhase(SpectralThrowArt.FLIGHT).longestLife(),
                    SpectralThrowArt.get().getPhase(SpectralThrowArt.IMPACT).longestLife()) / DT - 1e-9) + 1, () -> {
                SkillEffects effects = zone().getEffects();
                ParticlePlayer.Source glow = art().getPhase(SpectralThrowArt.FLIGHT).getSources().get(0);
                born[0] = play[0].measured(glow).born;
                note(f("death test, the update after the death: weapons in the air %d; the flight play stopped = %b, "
                                + "moved to the fading plays = %b, flights still following a weapon %d (0 = %b); "
                                + "particles born so far %d, live %d", zone().getCombat().getThrown().getThrownWeapons().size(),
                        play[0].isStopped(), effects.getThrowEffects().getThrowFading().contains(play[0]),
                        effects.getThrowEffects().getThrowFlights().size(), effects.getThrowEffects().getThrowFlights().isEmpty(), born[0],
                        play[0].countParticles()));
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                ParticlePlayer.Source glow = art().getPhase(SpectralThrowArt.FLIGHT).getSources().get(0);
                note(f("death test, the longest life (the flight's or the impact's, the longer) + 2 updates after the death: the flight play's particles born %d (none since "
                                + "the stop = %b), live %d, over = %b; live particles of the whole effect %d, plays %d "
                                + "(0 = %b)", play[0].measured(glow).born, play[0].measured(glow).born == born[0],
                        play[0].countParticles(), play[0].isOver(), effects.getThrowEffects().countThrowParticles(),
                        effects.getThrowEffects().getThrowFlights().size() + effects.getThrowEffects().getThrowFading().size()
                                + effects.getThrowEffects().getThrowImpacts().size(), effects.getThrowEffects().countThrowParticles() == 0
                                && effects.getThrowEffects().getThrowFlights().isEmpty() && effects.getThrowEffects().getThrowFading().isEmpty()));
            });
        }

        // One throw at the Drowned, the effect on or off; watch() follows it.
        private void run(boolean effectOn) {
            thenWhen(() -> zone().getCombat().getThrown().getThrownWeapons().isEmpty() && player().getState() != Creature.State.ATTACK
                    && zone().getEffects().getThrowEffects().countThrowParticles() == 0, 3, () -> aimAlong(angle, 600));
            then(1, () -> {
                ZoneScene zone = zone();
                SpectralThrowArt.setShown(effectOn);
                on = effectOn;
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                target.refillLife();
                player().setManaForTesting(player().getMaximumMana());
                throwsBefore = zone.getCombat().getLog().getThrowsMade();
                impactsBefore = zone.getEffects().getThrowEffects().getThrowImpactsStarted();
                followed = null;
                flight = null;
                throwTick = -1;
                turnTick = -1;
                firstHitTick = -1;
                passTick = -1;
                vanishTick = -1;
                samples.clear();
                samplesWithin = 0;
                running = true;
                note(f("run effect %s: attack rolls forced to hit, seeds %d; the throw's key pressed toward the Drowned",
                        on ? "on" : "off", SEED));
                aimAlong(angle, 600);
                pressKey(game, throwKey(), true);
            });
            then(6, () -> pressKey(game, throwKey(), false));
            thenWhen(() -> vanishTick >= 0 && ticks > vanishTick + endAfter
                    && zone().getEffects().getThrowEffects().countThrowParticles() == 0, 1, () -> {
                running = false;
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                zone.getCombat().forceAttackRolls(null);
                int hits = 0;
                int misses = 0;
                java.util.List<Integer> hitAges = new java.util.ArrayList<>();
                for (PlayerCombat.ThrowHit hit : zone.getCombat().getLog().getThrowHits()) {
                    hits += hit.hit() != null ? 1 : 0;
                    misses += hit.hit() == null ? 1 : 0;
                    if (hit.monster() == target) {
                        hitAges.add(hit.age());
                    }
                }
                int[] back = zone.getCombat().getLog().getThrowsReturned().get(zone.getCombat().getLog().getThrowsReturned().size() - 1);
                report[on ? 0 : 1] = f("throws %d, rolls %d (hits %d, misses %d), the Drowned rolled at flight updates "
                                + "%s, its life after the return %.4f, mana at the vanish %.4f, flight %d updates (turned at "
                                + "%d), turning point (%.1f, %.1f), %.1f px out", zone.getCombat().getLog().getThrowsMade() - throwsBefore,
                        zone.getCombat().getLog().getThrowHits().size(), hits, misses, hitAges, target.getLife(), manaAtVanish, back[1],
                        back[2], followed.getTurnX(), followed.getTurnY(), followed.getOutDistance());
                int impacts = effects.getThrowEffects().getThrowImpactsStarted() - impactsBefore;
                note(f("AC6 effect %s: impact plays started %d for %d hits on the one Drowned (one per hit that lands; at "
                                + "most two for a monster crossed out and back = %b); the flight %d updates (56 +- 1 = %b); "
                                + "after the weapon vanished and the effect finished: live particles of this effect %d, "
                                + "plays %d (0 = %b)", on ? "on" : "off", impacts, hits,
                        on ? impacts == hits && impacts <= 2 : impacts == 0, back[1], Math.abs(back[1] - 56) <= 1,
                        effects.getThrowEffects().countThrowParticles(), effects.getThrowEffects().getThrowFlights().size() + effects.getThrowEffects().getThrowFading().size()
                                + effects.getThrowEffects().getThrowImpacts().size(), effects.getThrowEffects().countThrowParticles() == 0
                                && effects.getThrowEffects().getThrowFlights().isEmpty() && effects.getThrowEffects().getThrowFading().isEmpty()
                                && effects.getThrowEffects().getThrowImpacts().isEmpty()));
                if (on) {
                    note("AC7 flight samples (play centre against the weapon's ground point): "
                            + String.join("; ", samples));
                    note(f("AC7 %d samples along the flight out and back, within 2 px: %d (all = %b)", samples.size(),
                            samplesWithin, samples.size() >= 10 && samplesWithin == samples.size()));
                    ParticlePlayer.Source glow = art().getPhase(SpectralThrowArt.FLIGHT).getSources().get(0);
                    ParticlePlayer.Measured m = flight.measured(glow);
                    note(f("AC3 the live flight play: %d particles born (%d while the weapon flew), %d died; mean age at "
                                    + "death %.4f s against the lifetime %.3f s (within one update = %b)", m.born,
                            bornAtStop, m.died, m.ageAtDeathSum / Math.max(1, m.died), glow.getLifetime(),
                            m.died > 0 && Math.abs(m.ageAtDeathSum / m.died - glow.getLifetime()) <= 0.017));
                }
            });
        }

        @Override
        protected void watch() {
            if (!running) {
                return;
            }
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            Player player = player();
            if (followed == null && zone.getCombat().getLog().getThrowsMade() > throwsBefore) {
                java.util.List<SpectralThrow> flying = zone.getCombat().getThrown().getThrownWeapons();
                followed = flying.get(flying.size() - 1);
                throwTick = ticks;
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                if (on) {
                    flight = effects.getThrowEffects().getLastThrowFlight();
                    double apart = Math.hypot(flight.getX() - followed.getX(), flight.getY() - followed.getY());
                    note(f("AC7 the throw: weapon %d thrown on this update (its flight update %d, %.0f px from her feet); "
                                    + "its flight play started on the same update = %b (updated %d time, live particles "
                                    + "%d); play centre (%.1f, %.1f), the weapon's ground point (%.1f, %.1f): %.2f px apart "
                                    + "(within 2 = %b); particles born %.1f px above it, the weapon drawn %.1f px above it",
                            followed.getId(), followed.getAge(), Math.hypot(followed.getX() - player.getFeetX(),
                                    followed.getY() - player.getFeetY()), flight.getAge() == followed.getAge(),
                            flight.getAge(), flight.countParticles(), flight.getX(), flight.getY(), followed.getX(),
                            followed.getY(), apart, apart <= 2, flight.getLift(), followed.getLift()));
                }
            }
            if (followed == null) {
                return;
            }
            int since = ticks - throwTick;
            boolean flying = !followed.isOver();
            if (since == SHOT_DELAY) {
                shot(on ? "spectral_throw_effect_a" : "spectral_throw_effect_no_effect", f("%d updates (%d ms) after the "
                        + "throw, the weapon going out", since, since * 1000 / 60));
            }
            if (on && flying && since % 5 == 0 && samples.size() < 11) {
                double apart = Math.hypot(flight.getX() - followed.getX(), flight.getY() - followed.getY());
                samplesWithin += apart <= 2 ? 1 : 0;
                samples.add(f("flight update %d (%s): %.2f px", followed.getAge(), followed.isReturning() ? "back" : "out",
                        apart));
            }
            if (turnTick < 0 && followed.getTurnAge() >= 0) {
                turnTick = ticks;
                if (on) {
                    shot("spectral_throw_effect_b", f("the update the weapon turns (its flight update %d), at its farthest "
                            + "point %.1f px from the throw point", followed.getTurnAge(), followed.getOutDistance()));
                }
            }
            if (firstHitTick < 0) {
                for (PlayerCombat.ThrowHit hit : zone.getCombat().getLog().getThrowHits()) {
                    if (hit.monster() == target && hit.hit() != null) {
                        firstHitTick = ticks;
                        if (on) {
                            ParticlePlayer.Play impact = effects.getThrowEffects().getLastThrowImpact();
                            double apart = Math.hypot(impact.getX() - target.getFeetX(), impact.getY() - target.getFeetY());
                            note(f("AC7 first hit (flight update %d, %s): an impact play started on this update = %b; "
                                            + "its centre (%.1f, %.1f), the Drowned's feet (%.1f, %.1f): %.2f px (within 2 = "
                                            + "%b); aimed along the weapon's way %.0f degrees",
                                    hit.age(), hit.returning() ? "on the way back" : "on the way out",
                                    effects.getThrowEffects().getThrowImpactsStarted() > impactsBefore, impact.getX(), impact.getY(),
                                    target.getFeetX(), target.getFeetY(), apart, apart <= 2,
                                    Math.toDegrees(followed.getHeading())));
                        }
                        break;
                    }
                }
            }
            if (on && firstHitTick >= 0 && ticks == firstHitTick + SHOT_DELAY) {
                FrameCapture.request("spectral_throw_effect_impact");
                int[] lit = litProbe(effects.getThrowEffects().getThrowImpacts(), target.getFeetX(), target.getFeetY());
                note(f("AC5 shot spectral_throw_effect_impact: %d ms after the first hit; impact plays %d, their live "
                                + "particles %d; the impacts drawn alone round the Drowned's feet: lit pixels %d (farthest "
                                + "%d px), pixels changed at all %d", SHOT_DELAY * 1000 / 60, effects.getThrowEffects().getThrowImpacts().size(),
                        countParticles(effects.getThrowEffects().getThrowImpacts()), lit[0], lit[1], lit[2]));
            }
            if (passTick < 0 && followed.isReturning() && Math.hypot(followed.getX() - player.getFeetX(),
                    followed.getY() - player.getFeetY()) < distance(target, player)) {
                passTick = ticks;
            }
            if (on && passTick >= 0 && ticks == passTick + SHOT_DELAY) {
                shot("spectral_throw_effect_c", f("%d ms after the weapon passed the Drowned on the way back",
                        SHOT_DELAY * 1000 / 60));
            }
            if (vanishTick < 0 && followed.isOver()) {
                vanishTick = ticks;
                manaAtVanish = player.getMana();
                ParticlePlayer.Phase phase = art().getPhase(SpectralThrowArt.FLIGHT);
                endAfter = (int) Math.ceil(phase.longestLife() / DT - 1e-9) + 2;
                if (on) {
                    ParticlePlayer.Source glow = phase.getSources().get(0);
                    bornAtStop = flight.measured(glow).born;
                    note(f("AC7 the weapon vanished at the player on this update (its flight update %d): its play stopped "
                                    + "emitting on this update = %b (moved to the fading plays = %b); particles born %d, "
                                    + "live %d", followed.getAge(), flight.isStopped(),
                            effects.getThrowEffects().getThrowFading().contains(flight), bornAtStop, flight.countParticles()));
                }
            }
            if (on && vanishTick >= 0 && ticks == vanishTick + endAfter) {
                FrameCapture.request("spectral_throw_effect_end");
                int[] lit = litProbe(java.util.List.of(flight), followed.getX(), followed.getY());
                note(f("AC5 / AC3 shot spectral_throw_effect_end: %d updates after the weapon vanished (the flight's "
                                + "longest life %.3f s = %d updates, + 2): the flight play's live particles %d (over = %b), "
                                + "lit pixels round the weapon's last point %d, pixels changed at all %d (0 = %b); "
                                + "impact plays %d", endAfter, art().getPhase(SpectralThrowArt.FLIGHT).longestLife(),
                        endAfter - 2, flight.countParticles(), flight.isOver(), lit[0], lit[2], lit[0] == 0 && lit[2] == 0,
                        effects.getThrowEffects().getThrowImpacts().size()));
            }
        }

        private static int countParticles(java.util.List<ParticlePlayer.Play> plays) {
            int count = 0;
            for (ParticlePlayer.Play play : plays) {
                count += play.countParticles();
            }
            return count;
        }

        // A shot with the weapon in the air: the flight plays drawn alone round the weapon's ground point.
        private void shot(String name, String when) {
            FrameCapture.request(name);
            SkillEffects effects = zone().getEffects();
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>(effects.getThrowEffects().getThrowFlights());
            plays.addAll(effects.getThrowEffects().getThrowFading());
            int[] lit = litProbe(plays, followed.getX(), followed.getY());
            note(f("AC5 shot %s: %s; weapon at (%.0f, %.0f), drawn %.0f px above the ground; flight plays %d, live "
                            + "particles %d; the flight drawn alone round the weapon: lit pixels (a channel changed by more "
                            + "than 25 of 255) %d (> 0 = %b, farthest %d px), pixels changed at all %d (> 0 = %b, farthest "
                            + "%d px)", name, when, followed.getX(), followed.getY(), followed.getLift(),
                    effects.getThrowEffects().getThrowFlights().size(), countParticles(plays), lit[0], lit[0] > 0, lit[1], lit[2],
                    lit[2] > 0, lit[3]));
        }

        // AC1, AC2, AC3: the file, what each moment plays and what not, the rig, each played emitter, the timing.
        private void throwFileNotes() {
            SpectralThrowArt art = art();
            ParticleFile file = art.getFile();
            note("AC1 folder listing (C:/Projects/poe-extract/out/all_files.txt, grep spectral_weapon_throw, other "
                    + "owners' copies left out): metadata/effects/spells/spectral_weapon_throw/ rig.ao, "
                    + "spectralweaponthrow_impact.ao, pet/wind_blast.pet; metadata/particles/spectral_weapon_throw/ cyl.pet, "
                    + "mid.pet, mid_mini_impact.pet, weapon_throw_small_mid.pet, weapon_effects/small_weapon.epk, "
                    + "small_weapons.pet, small_weapon_epk_pass0.mat, small_weapon_epk_pass1.mat, large_weapon.epk, "
                    + "large_weapons.pet, large_weapon_epk_pass0.mat, large_weapon_epk_pass1.mat; "
                    + "art/particles/spectral_weapon_throw/ wind_spiral, wind_ada, base_wind, weapon_overlay, runes, "
                    + "middle_detail, light_gradient, flash (.dds + .mat), wind_gust.mat, wind_gust_detail.mat; models "
                    + "art/models/effects/spectral_weapon_throw/ spectral_weapon_throw.sm, rig.ast, rig.amd, "
                    + "rig_5b36ce06.smd and spectral_weapon_throw_impacts/main/ spectralweaponthrow.sm, .ast, .amd, "
                    + "rig_880d4286.smd");
            // The table rows as the export wrote them (its `note` lines, checked with lookup.py when exported), read
            // from the file rather than typed here.
            String text = GameMaterial.readText(SpectralThrowArt.PARTICLE_FILE);
            int notes = 0;
            for (String line : text == null ? new String[0] : text.split("\\R")) {
                if (line.startsWith("note ")) {
                    notes++;
                    note("AC1 table rows (the file's note line " + notes + "): " + line.substring(5));
                }
            }
            if (notes == 0) {
                note("AC1 the particle file has no note line naming the table rows  <-- WRONG");
            }
            // The conclusion checked against those lines: a row naming each .ao the art plays, and the gem's row
            // naming ThrownWeapon.
            boolean flightRow = false;
            boolean impactRow = false;
            boolean gemRow = false;
            for (String line : text == null ? new String[0] : text.split("\\R")) {
                if (line.startsWith("note ")) {
                    flightRow |= line.contains("T:projectiles r94") && line.contains(SpectralThrowArt.FLIGHT_FILE);
                    impactRow |= line.contains("T:miscanimated r271") && line.contains(SpectralThrowArt.IMPACT_FILE);
                    gemRow |= line.contains("T:activeskills r367") && line.contains("GrantedEffect ThrownWeapon");
                }
            }
            note(f("AC1 so the link from the gem to the folder is NOT the folder name only: a note line names %s "
                            + "with T:projectiles r94 (%b) and %s with T:miscanimated r271 (%b); they meet the gem "
                            + "through the name ThrownWeapon (T:activeskills r367 GrantedEffect, %b), not a key: "
                            + "UNVERIFIED%s", SpectralThrowArt.FLIGHT_FILE, flightRow, SpectralThrowArt.IMPACT_FILE,
                    impactRow, gemRow, flightRow && impactRow && gemRow ? "" : "  <-- WRONG"));
            note("AC1 second candidate read: metadata/effects/spells/spectral_spinning_weapon/rig.ao (exported to "
                    + "C:/Projects/poe-extract/out/t02/spectral_spinning_weapon_candidate/: spinfx.pet, one emitter, and "
                    + "spintrail.trl, one trail). Not used: it is T:miscanimated r1865 SpectralSpinningWeaponAttach, the "
                    + "file of another skill (T:activeskills r1220 spectral_spinning_weapon, T:grantedeffects r9217 "
                    + "SpectralSpinningWeapon)");
            for (int p = 0; p < PARTS.length; p++) {
                note("AC1 moment " + PARTS[p] + " = " + (p == 0 ? SpectralThrowArt.FLIGHT_FILE : SpectralThrowArt.IMPACT_FILE)
                        + ", picked by " + SpectralThrowArt.PICKED_BY[p]);
            }
            if (file == null) {
                note("AC1 Spectral Throw particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            fileNotes("Spectral Throw", file, SpectralThrowArt.FOLDER, PARTS, phases(), art.getGiven());
            note("AC1 reached from the two .ao files: rig.ao names only weapon_throw_small_mid.pet (its nine weapon "
                    + "animations, 1h_axe_throw to 2h_sword_throw, all at time 0 on bone group mid) and the mesh "
                    + "art/models/effects/spectral_weapon_throw/spectral_weapon_throw.sm; the impact names only "
                    + "pet/wind_blast.pet (animation `animate`, bone group midline) and the mesh "
                    + "spectral_weapon_throw_impacts/main/spectralweaponthrow.sm. Neither names a .epk or a .trl: "
                    + "small_weapon.epk / large_weapon.epk, cyl.pet, mid.pet, mid_mini_impact.pet and the wind_spiral, "
                    + "weapon_overlay, runes, flash textures are not reached (F5's small / large choice does not arise); "
                    + "nothing the file does not name is played");
            note("AC1 the meshes listed, not rendered (out of scope): art/models/effects/spectral_weapon_throw/"
                    + "spectral_weapon_throw.sm (the thrown weapon's model: the project's spinning item picture stands in) "
                    + "and art/models/effects/spectral_weapon_throw_impacts/main/spectralweaponthrow.sm (the impact's, "
                    + "hide_segments pCylinderShape1-3)");
            for (String line : art.getRigNotes()) {
                note("AC1 rig: " + line);
            }
            note("AC1 the impact's rig, kept beside the file: spectralweaponthrow_impact.ao.json (translate of the .ao: "
                    + "socket aux_mid on root, translation 0 0 -125.439; aux_mid_fwdpt 0 -55 -125.439), "
                    + "spectralweaponthrow.ast.json and .amd.json (translate), spectralweaponthrow.ast.tracks.bin "
                    + "(ast_tracks.py from the raw .ast)");
            note("AC1 not played, by reason: flight none; impact wind_blast.pet#0 and #3 (mesh emitters on "
                    + "cleaveGeo01.fmt, 3D slashes), #1 (a mesh distortion on mid_sphere.fmt: it bends the picture "
                    + "behind it). Trails: none in the file. Count: 5 emitters, 2 played (the flight's glow, the "
                    + "impact's spiral), 3 not");
            emitterNotes("Spectral Throw", PARTS, phases(), new String[]{
                    "flight: on the thrown weapon, born at its point (its ground point, lifted to its drawn height), from "
                            + "the update it leaves the hand until it vanishes at the player",
                    "impact: at the hit monster's feet, born at the impact rig's socket height, on the update of a hit "
                            + "that lands"});
            for (int p = 0; p < PARTS.length; p++) {
                for (ParticlePlayer.Source source : phases()[p].getSources()) {
                    for (ParticleFile.Start start : source.getBlock().starts()) {
                        note(f("AC2 / scope 3 %s %s: the file's start time %s s, animation %s, bone group %s (%s)",
                                PARTS[p], source.getBlock().label(), start.time(), start.animation(), start.boneGroup(),
                                start.file()));
                        break;
                    }
                    note(f("AC2 %s %s: born on %s", PARTS[p], source.getBlock().label(),
                            source.getShapeName() == null ? "the play's point (lifted by the play: the weapon's height)"
                                    : source.getShapeName()));
                }
            }
            lifetimeNotes("Spectral Throw", PARTS, phases(), FLIGHT_UPDATES);
            note(f("AC9 warm-up at loading %.2f ms; pictures prepared %d", art.getWarmUpMillis(), art.countPictures()));
        }

        private void throwConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none beyond the world unit. SpectralThrowArt: the folder, file and "
                    + "effect file names and the table rows' names (text), WARM_UP_LIMIT = 120 updates (a warm-up play's "
                    + "longest run at loading, the other arts' value). The impact's height comes from its rig (socket "
                    + "aux_mid); the flight's from the weapon (SpectralThrow.getLift, spec 104's throw height, "
                    + "ParticlePlayer.Play.setLift). SkillEffects, ZoneScene: none. SpectralThrow.PICTURE_SIZE and "
                    + "ZoneScene.PROJECTILE_SPREAD_DEGREES made visible to the package (for the notes), not changed");
            note("AC4 removed: nothing. Scope 4 removes the two trailing copies and the glow only if the game's trail "
                    + "and overlay emitters are played: the effect file names neither (no .trl; weapon_overlay is not "
                    + "reached), so the weapon's picture, spin, pale blue tint, glow and trailing copies stay as spec 104 "
                    + "made them (GLOW, GLOW_SPREAD, TINT, TRAIL, TRAIL_OPACITY, SHADOW kept)");
        }

        // Scope 6: one flight play headless at a point, not moving, until its emitter has run a second: the largest
        // extent of its lit pixels round the weapon's drawn point, against the weapon picture's drawn size.
        private void throwSizeNotes() {
            ParticlePlayer.Phase phase = art().getPhase(SpectralThrowArt.FLIGHT);
            double x = target.getFeetX();
            double y = target.getFeetY();
            double lift = player().getThrowReleaseLift();
            ParticlePlayer.Play play = phase.play(x, y, angle, 4242);
            play.setLift(lift);
            int lit = 0;
            int changed = 0;
            int litAt = 0;
            int changedAt = 0;
            for (int u = 1; u <= 60; u++) {
                play.update();
                int[] probe = litProbe(java.util.List.of(play), x, y - lift);
                if (probe[1] > lit) {
                    lit = probe[1];
                    litAt = u;
                }
                if (probe[3] > changed) {
                    changed = probe[3];
                    changedAt = u;
                }
            }
            int picture = SpectralThrow.PICTURE_SIZE;
            note(f("scope 6 the flight's glow, a headless play (seed 4242) at the weapon's height (%.1f px over its ground "
                            + "point), 60 updates: largest extent of the lit pixels (changed by more than 25) %d px across "
                            + "(+%d ms); of the pixels changed at all %d px across (+%d ms); the weapon picture's drawn size "
                            + "(SpectralThrow.PICTURE_SIZE) %d px: ratios %.2f and %.2f. Not resized: a mismatch is a "
                            + "finding", lift, 2 * lit, litAt * 1000 / 60, 2 * changed, changedAt * 1000 / 60, picture,
                    2.0 * lit / picture, 2.0 * changed / picture));
            ParticleFile.Emitter glow = phase.getSources().get(0).getBlock();
            note(f("scope 6 the glow's own numbers: size %.3f units (+- size_variance %.3f) x %.4f = %.1f px (%.1f to %.1f); "
                            + "its alpha curve peaks at %.4f (the file's alpha 0.0194729 at 0.333), additive (blend_mode "
                            + "Additive) on light_gradient.png: at most a few levels of 255 added to what is under it",
                    glow.curve("size", 0).first(0), glow.sizeVariance(), K, glow.curve("size", 0).first(0) * K,
                    (glow.curve("size", 0).first(0) - glow.sizeVariance()) * K,
                    (glow.curve("size", 0).first(0) + glow.sizeVariance()) * K, glow.curve("alpha", 1).largest(0)));
            // Attempt 1's look review: the impact's alpha and blend as read (AC2 gives the curve's ends only).
            ParticleFile.Emitter spiral = art().getPhase(SpectralThrowArt.IMPACT).getSources().get(0).getBlock();
            ParticleFile.Curve alpha = spiral.curve("alpha", 1);
            note(f("scope 6 the impact's spiral as read: alpha %.3f at its start, largest %.3f (the file's 0.806 in the "
                            + "middle of the curve), %.3f at its end, %d points; blend %s; size %.2f to %.2f units",
                    alpha.first(0), alpha.largest(0), alpha.last(0), alpha.size(), spiral.blend(),
                    spiral.curve("size", 0).first(0), spiral.curve("size", 0).last(0)));
        }

        // AC8: a throw's effect headless from the same seed twice (a new SkillEffects seeded 4242, a weapon flown by
        // its own update toward the Drowned's line), positions 300 ms (18 updates) after the throw.
        private void sameSeed() {
            double[][] one = headless(4242);
            double[][] two = headless(4242);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.length, two.length) && sampled < 32; i++) {
                sampled++;
                equal += one[i][0] == two[i][0] ? 1 : 0;
            }
            note(f("AC8 two headless throws from seed 4242: one play holds about rate 12.17 x lifetime 0.4 = 5 particles "
                            + "at once, so the sample is every live particle's x and y on each update from 300 ms back "
                            + "(updates 18, 17, ...) until 32 values; values %d and %d; %d of %d sampled equal "
                            + "(32 of 32 = %b); particles live at 300 ms: %d and %d", one.length, two.length, equal,
                    sampled, equal == sampled && sampled == 32, (int) one[0][1], (int) two[0][1]));
            // Attempt 1's review: the same code twice would also agree with nothing drawn. So: the particles at 300 ms
            // checked against where the file puts them by hand, the play drawn, and another seed told apart.
            Player player = player();
            double lift = player.getThrowReleaseLift();
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            ParticlePlayer.Source glow = art().getPhase(SpectralThrowArt.FLIGHT).getSources().get(0);
            // The farthest a particle moves from its birth point in its life: speed x scale x lifetime.
            double drift = glow.getBlock().curve("speed", 0).first(0) * K * glow.getLifetime();
            java.util.List<double[]> at = headlessPlays.get(0).positions();
            int onLine = 0;
            StringBuilder list = new StringBuilder();
            for (double[] p : at) {
                // Born on the weapon's ground point (on its line from the throw point), lifted by its height.
                double along = (p[0] - startX) * Math.cos(angle) + (p[1] + lift - startY) * Math.sin(angle);
                double off = Math.abs(-(p[0] - startX) * Math.sin(angle) + (p[1] + lift - startY) * Math.cos(angle));
                boolean ok = along >= -drift && along <= Math.hypot(headlessThrown.getX() - startX,
                        headlessThrown.getY() - startY) + drift && off <= drift + 1e-6;
                onLine += ok ? 1 : 0;
                list.append(f("%s(%.2f, %.2f): %.1f px along, %.3f px off", list.length() == 0 ? "" : "; ", p[0], p[1],
                        along, off));
            }
            note(f("AC8 by hand: at 300 ms the weapon is %.1f px out (18 updates x 18 px = 324); each live particle must "
                            + "lie on its line between the throw point and the weapon, %.1f px above the ground, within "
                            + "the file's drift (speed %.3f units/s x %.4f x lifetime %.1f s = %.3f px): %s; %d of %d on "
                            + "it (all = %b)", Math.hypot(headlessThrown.getX() - startX, headlessThrown.getY() - startY),
                    lift, glow.getBlock().curve("speed", 0).first(0), K, glow.getLifetime(), drift, list, onLine,
                    at.size(), onLine == at.size() && !at.isEmpty()));
            int[] drawn = litProbe(headlessPlays, headlessThrown.getX(), headlessThrown.getY());
            note(f("AC8 the same play drawn alone at 300 ms: pixels changed at all %d (> 0 = %b), lit over 25: %d (the "
                    + "file's alpha keeps it under: spec problem 1)", drawn[2], drawn[2] > 0, drawn[0]));
            double[][] other = headless(4243);
            int differ = 0;
            int compared = 0;
            for (int i = 0; i < Math.min(one.length, other.length) && compared < 32; i++) {
                compared++;
                differ += one[i][0] != other[i][0] ? 1 : 0;
            }
            note(f("AC8 seed 4243 against 4242: %d of %d sampled values differ (the check tells seeds apart = %b)",
                    differ, compared, differ > 0));
        }

        // The last headless run's flight plays and weapon (for the checks by hand).
        private java.util.List<ParticlePlayer.Play> headlessPlays;
        private SpectralThrow headlessThrown;

        // Values sampled (newest update first), each {value, particles live at 300 ms}.
        private double[][] headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            Player player = player();
            SpectralThrow thrown = new SpectralThrow(1, sword.getBase(), socketedThrow(), player.getFeetX(),
                    player.getFeetY(), angle, SpectralThrow.RANGE, player.getThrowReleaseLift());
            ZoneMap map = zone().getInstance().getMap();
            java.util.List<java.util.List<double[]>> byUpdate = new java.util.ArrayList<>();
            boolean first = true;
            for (int u = 1; u <= 18; u++) {
                thrown.update(map, player.getFeetX(), player.getFeetY());
                if (first) {
                    effects.getThrowEffects().addThrowFlight(thrown);
                    first = false;
                }
                effects.getThrowEffects().updateThrowPlays(java.util.List.of(thrown));
                java.util.List<double[]> at = new java.util.ArrayList<>();
                for (ParticlePlayer.Play play : effects.getThrowEffects().getThrowFlights()) {
                    at.addAll(play.positions());
                }
                byUpdate.add(at);
            }
            headlessPlays = effects.getThrowEffects().getThrowFlights();
            headlessThrown = thrown;
            java.util.List<double[]> values = new java.util.ArrayList<>();
            int liveAt300 = byUpdate.get(byUpdate.size() - 1).size();
            for (int u = byUpdate.size() - 1; u >= 0 && values.size() < 32; u--) {
                for (double[] p : byUpdate.get(u)) {
                    values.add(new double[]{p[0], liveAt300});
                    values.add(new double[]{p[1], liveAt300});
                }
            }
            return values.toArray(new double[0][]);
        }
    }

    // Spec 112 AC9: Multiple Projectiles linked (three weapons a throw), six standing Drowned on their lines, the key
    // held for 300 updates: frame times, peak live particles of the effect against the bound the file gives, new
    // pictures made while drawing.
    static class SpectralThrowEffectFrameTime extends SpectralEffectScript {
        private static final int RUN = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int peakFlights;
        private int peakImpacts;
        private int lastMade;
        private int throwsBefore;
        private int flightsBefore;
        private int impactsBefore;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "spectral_throw_effect_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(ScionScript.SCION_NAME, CharacterClass.SCION);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                armThrow(ItemGenerator.gem(GemType.MULTIPLE_PROJECTILES));
                angle = flatAngle(560);
            });
            thenWhen(() -> !zone().getAreaBanner().isVisible(), 1, () -> {
                ZoneScene zone = zone();
                double spread = Math.toRadians(ProjectileBehaviour.PROJECTILE_SPREAD_DEGREES);
                int seed = 4900;
                for (int line = -1; line <= 1; line++) {
                    for (double reach : new double[]{200, 380}) {
                        target = drownedAt(angle + line * spread, reach, seed++);
                    }
                }
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                zone.getCombat().getThrown().resetThrowAndBurstLogs();
                throwsBefore = zone.getCombat().getLog().getThrowsMade();
                flightsBefore = zone.getEffects().getThrowEffects().getThrowFlightsStarted();
                impactsBefore = zone.getEffects().getThrowEffects().getThrowImpactsStarted();
                note(f("AC9 setup: the Rusted Sword with Spectral Throw and Multiple Projectiles Support linked (\"%s\": "
                                + "%d weapons a throw, fanned %.0f degrees apart), six standing Drowned (life %.0f), two on "
                                + "each weapon's line at 200 and 380 px; the key held for %d updates toward %.0f degrees, "
                                + "mana filled each update", skillOf(GemType.SPECTRAL_THROW).describeSupports(),
                        socketedThrow().projectiles, ProjectileBehaviour.PROJECTILE_SPREAD_DEGREES, LIFE, RUN,
                        Math.toDegrees(angle)));
                aimAlong(angle, 600);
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
                note(frameTimeSummary("AC9 " + RUN + " updates, the Scion using Spectral Throw (" + (zone.getCombat().getLog().getThrowsMade()
                        - throwsBefore) + " weapons thrown, " + zone.getCombat().getLog().getThrowHits().size() + " hit rolls, "
                        + (effects.getThrowEffects().getThrowFlightsStarted() - flightsBefore) + " flight plays and "
                        + (effects.getThrowEffects().getThrowImpactsStarted() - impactsBefore) + " impact plays started)", measured));
                note(frameLimits("AC9", measured));
                double perFlight = playBound(art().getPhase(SpectralThrowArt.FLIGHT));
                double perImpact = playBound(art().getPhase(SpectralThrowArt.IMPACT));
                double bound = peakFlights * perFlight + peakImpacts * perImpact;
                ParticlePlayer.Source glow = art().getPhase(SpectralThrowArt.FLIGHT).getSources().get(0);
                ParticlePlayer.Source spiral = art().getPhase(SpectralThrowArt.IMPACT).getSources().get(0);
                note(f("AC9 bound from the file: per flight play the glow is continuous (infinite 1): rate %.4f x lifetime "
                                + "%.3f = %.3f; per impact play the spiral: rate %.4f x (min(emitter_duration %.3f, flight "
                                + "%.3f s) + lifetime %.3f) = %.3f; plays at once from the scenario: flight plays %d (in the "
                                + "air and living out their particles), impact plays %d; bound %d x %.3f + %d x %.3f = "
                                + "%.1f, 1.5 x = %.1f", glow.getBlock().curve("rate", 0).mean(), glow.getLifetime(),
                        perFlight, spiral.getBlock().curve("rate", 0).mean(), spiral.getDuration(),
                        FLIGHT_UPDATES * DT, spiral.getLifetime(), perImpact, peakFlights, peakImpacts, peakFlights,
                        perFlight, peakImpacts, perImpact, bound, 1.5 * bound));
                note(f("AC9 peak live Spectral Throw particles %d; under 1.5 x the bound (%.1f) = %b", peak, 1.5 * bound,
                        peak < 1.5 * bound));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                        + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0), madeAfterFirst,
                        Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        private void step(int update) {
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
                int now = ParticlePlayer.getImagesMade();
                made.add(now - lastMade);
                lastMade = now;
            } else {
                lastMade = ParticlePlayer.getImagesMade();
                zone.getCombat().forceAttackRolls(true);
                pressKey(game, throwKey(), true);
            }
            player().setManaForTesting(player().getMaximumMana());
            peak = Math.max(peak, effects.getThrowEffects().countThrowParticles());
            peakFlights = Math.max(peakFlights, effects.getThrowEffects().getThrowFlights().size() + effects.getThrowEffects().getThrowFading().size());
            peakImpacts = Math.max(peakImpacts, effects.getThrowEffects().getThrowImpacts().size());
            int flying = zone.getCombat().getThrown().getThrownWeapons().size();
            if (!shotTaken && flying >= 3 && zone.getCombat().getThrown().getThrownWeapons().get(flying - 1).getAge() == 10) {
                shotTaken = true;
                FrameCapture.request("spectral_throw_effect_frame_time");
                note(f("AC9 shot spectral_throw_effect_frame_time: update %d, weapons in the air %d, flight plays %d, "
                                + "impact plays %d, live particles of the effect %d", update, flying,
                        effects.getThrowEffects().getThrowFlights().size(), effects.getThrowEffects().getThrowImpacts().size(),
                        effects.getThrowEffects().countThrowParticles()));
            }
            if (update == RUN - 1) {
                zone.getCombat().forceAttackRolls(null);
            }
        }
    }
}
