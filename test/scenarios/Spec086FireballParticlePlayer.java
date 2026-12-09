package scenarios;

import Exile.world.CollisionRules;
import Exile.items.EquipmentSlot;
import Exile.effects.FireballArt;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.effectsOf;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.xy;

// The capture scenarios of spec 086-fireball-particle-player:
// Play the Fireball from the game's particle data with one particle player.
public final class Spec086FireballParticlePlayer {
    private Spec086FireballParticlePlayer() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("particle_player_fireball_flight", ParticlePlayerFlight::new);
        registry.register("particle_player_fireball_impact", ParticlePlayerImpact::new);
        registry.register("particle_player_frame_time", ParticlePlayerFrameTime::new);
    }

    // Spec 086 (F19 first slice): the Fireball played from the game's particle file (fireball_particles.txt) by
    // ParticlePlayer. The three scenarios share the setting up: a level 1 Fireball alone in a body armour, the
    // player on open sand with a straight line to the right open for the Fireball's whole range, no monster near.
    abstract static class ParticleScript extends MoltenScript {
        protected static final long SEED = 86;
        protected SkillEffects effects;
        protected FireballArt art;
        protected SkillStats fireball;

        protected void setUpFireball(double lineLength) {
            effects = effectsOf(zone);
            art = effects.getFireballArt();
            hitsAndMana();
            Item vest = new Item(ItemBase.PLATE_VEST);
            vest.setSockets(java.util.List.of(SocketColour.BLUE), new boolean[]{false});
            vest.getSockets().get(0).setGem(ItemGenerator.gem(GemType.FIREBALL));
            player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
            player.refreshSkills();
            moveAwayFromSpawn();
            openLineRight(lineLength);
            int removed = 0;
            for (Monster monster : new java.util.ArrayList<>(zone.getInstance().getMonsters())) {
                if (Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY()) < 1800) {
                    zone.getInstance().removeMonsterNow(monster);
                    removed++;
                }
            }
            paintGroundAround(zone, player);
            zone.getCombat().seedSkillEffects(SEED);
            fireball = skillOf(GemType.FIREBALL).computeStats(player);
            note(String.format(java.util.Locale.ROOT, "setup: level %d Fireball alone in a body armour, slot %d (key %s), "
                            + "fire %.2f-%.2f; player at %.0f,%.0f with the line to the right open for %.0f px; "
                            + "monsters within 1800 px taken away: %d; skill effects seeded with %d",
                    skillOf(GemType.FIREBALL).getGem().getGemLevel(), slotOf(GemType.FIREBALL),
                    player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL)), fireball.minFire, fireball.maxFire,
                    player.getFeetX(), player.getFeetY(), lineLength, removed, SEED));
        }

        // Moves the player to the nearest open spot (40 px steps) whose line straight right is open ground.
        private void openLineRight(double length) {
            double x = player.getFeetX();
            double y = player.getFeetY();
            ZoneMap map = zone.getInstance().getMap();
            for (int ring = 0; ring <= 20; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double px = x + dx * 40;
                        double py = y + dy * 40;
                        boolean open = zone.isOpenGround(px, py);
                        for (double along = 30; open && along <= length; along += 10) {
                            open = !CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, px + along, py)
                                    && zone.isOpenGround(px + along, py);
                        }
                        if (open) {
                            player.respawn(px, py);
                            return;
                        }
                    }
                }
            }
        }

        // The mouse straight right of the player, and the Fireball's key pressed (released by the caller).
        protected void aimRightAndPress() {
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(player.getFeetX() + 500),
                    zone.getCamera().toScreenY(player.getFeetY())));
            pressKey(game, keyOf(GemType.FIREBALL), true);
        }

        protected static String f3(double value) {
            return String.format(java.util.Locale.ROOT, "%.3f", value);
        }

        // An emitter's measurements over many plays of its effect alone at one point (not drawn): an infinite
        // (flight) emitter played `seconds` then stopped, a burst played once per seed (SEED + i), each to its end.
        protected static ParticlePlayer.Measured measureAlone(ParticlePlayer.Phase effect, ParticlePlayer.Source source,
                                                              double seconds, int plays) {
            ParticlePlayer.Measured total = new ParticlePlayer.Measured();
            for (int i = 0; i < plays; i++) {
                ParticlePlayer.Play play = effect.play(0, 0, 0, SEED + i);
                int updates = (int) Math.round(seconds / ParticlePlayer.SECONDS_PER_UPDATE);
                for (int u = 0; u < updates; u++) {
                    play.update();
                }
                if (seconds > 0) {
                    // An infinite emitter stops only when told; a burst ends on its own.
                    play.stop();
                }
                for (int u = 0; u < 600 && !play.isOver(); u++) {
                    play.update();
                }
                ParticlePlayer.Measured m = play.measured(source);
                total.born += m.born;
                total.bornFirstSecond += m.bornFirstSecond;
                total.died += m.died;
                total.ageAtDeathSum += m.ageAtDeathSum;
                total.rolledLifetimeSum += m.rolledLifetimeSum;
                total.worstDeathError = Math.max(total.worstDeathError, m.worstDeathError);
                total.birthSizeSum += m.birthSizeSum;
                total.deathSizeSum += m.deathSizeSum;
                total.deathShareSum += m.deathShareSum;
            }
            return total;
        }

        // AC3's line for one emitter: lifetime, size at birth and end and rate as read; the sizes the live
        // particles had (their size roll included) at birth and on the update they died, mean over the particles,
        // next to the file's; and the lifetime measured (age at death, mean over the particles; each particle's
        // against the life rolled for it) next to the read one. lifetime_variance is read as ± seconds, so the
        // mean rolled lifetime moves off the read one only where a roll under one update is raised to one update.
        protected String lifetimeLine(String what, ParticlePlayer.Source source, ParticlePlayer.Measured m) {
            ParticleFile.Emitter block = source.getBlock();
            ParticleFile.Curve size = source.getSize();
            double meanAge = m.ageAtDeathSum / Math.max(1, m.died);
            double meanRolled = m.rolledLifetimeSum / Math.max(1, m.died);
            double update = ParticlePlayer.SECONDS_PER_UPDATE;
            double birth = m.birthSizeSum / Math.max(1, m.born);
            double death = m.deathSizeSum / Math.max(1, m.died);
            double deathShare = m.deathShareSum / Math.max(1, m.died);
            double fileAtDeath = size.at(deathShare);
            // A uniform roll of ± v has a standard deviation v / sqrt(3): the mean of n rolls strays about that
            // over sqrt(n). Tolerance: 1 update, or 3 such standard errors when the roll is wider.
            double variance = source.getBlock().number("lifetime_variance", 0);
            double spread = variance / Math.sqrt(3);
            double tolerance = Math.max(update, 3 * spread / Math.sqrt(Math.max(1, m.died)));
            // The mean the rolls should give: uniform on [lifetime - v, lifetime + v], a roll under one update
            // raised to one update (only the ring's 0.22 ± 0.27 s reaches under it).
            double low = source.getLifetime() - variance;
            double high = source.getLifetime() + variance;
            double expected = variance <= 0 || low >= update ? source.getLifetime()
                    : ((update - low) * update + (high * high - update * update) / 2) / (high - low);
            return String.format(java.util.Locale.ROOT, "AC3 %s (%s): read lifetime %s s (lifetime_variance ± %s s), "
                            + "size %s -> %s units (%d key points, size_variance ± %s), rate %s per second; live "
                            + "particles measured: size at birth %.2f units (mean of %d, against the file's %s: %.1f %% "
                            + "apart), at death %.2f units (mean of %d, dying at %.1f %% of their life on average, where "
                            + "the file's curve is %.2f: %.1f %% apart; at 100 %% it is %s), %.1f px and %.1f px on the "
                            + "screen; %d particles died, mean age at death %.4f s against the read %s s: %.1f updates "
                            + "apart; against the mean the clamped rolls should give, %.4f s: equal within tolerance "
                            + "(%.4f s: 1 update, or 3 standard errors of the mean of %d rolls when wider) = %b; each "
                            + "particle's age at death against the "
                            + "lifetime rolled for it: worst %.4f s apart (within 1 update = %b); mean rolled lifetime "
                            + "%.4f s", what, block.label(), block.text("lifetime"),
                    block.text("lifetime_variance", "0"), f3(size.first(0)), f3(size.last(0)), size.size(),
                    block.text("size_variance", "0"),
                    block.curve("rate") == null ? "-" : f3(block.curve("rate").first(0)), birth, m.born,
                    f3(size.first(0)), 100 * Math.abs(birth - size.first(0)) / Math.max(1e-9, size.first(0)), death,
                    m.died, 100 * deathShare, fileAtDeath, 100 * Math.abs(death - fileAtDeath) / Math.max(1e-9,
                            fileAtDeath), f3(size.last(0)), birth * source.getScale(),
                    death * source.getScale(),
                    m.died, meanAge, block.text("lifetime"), Math.abs(meanAge - source.getLifetime()) / update,
                    expected, tolerance, m.died, Math.abs(meanAge - expected) <= tolerance + 1e-9, m.worstDeathError,
                    m.worstDeathError <= update + 1e-9, meanRolled);
        }

        // The flight play alone drawn on a plain sand-coloured picture (the Strand's sand, about), head in the
        // middle: the pixels within 40 px of the head that the Fireball lit, that are bright (a channel 230 or
        // more), and that are orange-to-white (red over 200, red >= green >= blue), plus the lit span across
        // and up; the picture is saved next to the screenshots as <file>.png when a name is given.
        protected String headPixels(ParticlePlayer.Play play, double headX, double headY, String file) {
            return litPixels(play, headX, headY, 240, 40, null, file, "the head", "the flight");
        }

        // The play (only the sources `only` accepts, all when null) drawn alone on a `side` px sand-coloured
        // picture centred on (centreX, centreY): the lit, bright and orange-to-white pixels within `radius` px of
        // the centre, the darkened ones (smoke), and the span of everything changed.
        protected String litPixels(ParticlePlayer.Play play, double centreX, double centreY, int side, int radius,
                                   java.util.function.Predicate<ParticlePlayer.Source> only, String file,
                                   String centreName, String what) {
            int sand = 0x8C7B5E;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(side, side,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = picture.createGraphics();
            g.setColor(new java.awt.Color(sand));
            g.fillRect(0, 0, side, side);
            g.translate(side / 2.0 - centreX, side / 2.0 - centreY);
            Engine.Canvas canvas = new Engine.Canvas(g);
            play.draw(canvas, true, only);
            play.draw(canvas, false, only);
            g.dispose();
            int darker = 0;
            int lit = 0;
            int bright = 0;
            int orangeWhite = 0;
            int minX = side;
            int maxX = -1;
            int minY = side;
            int maxY = -1;
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    int rgb = picture.getRGB(x, y) & 0xFFFFFF;
                    int r = (rgb >> 16) & 255;
                    int gr = (rgb >> 8) & 255;
                    int b = rgb & 255;
                    int dr = r - ((sand >> 16) & 255);
                    int dg = gr - ((sand >> 8) & 255);
                    int db = b - (sand & 255);
                    boolean changed = Math.abs(dr) + Math.abs(dg) + Math.abs(db) > 24;
                    if (!changed) {
                        continue;
                    }
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                    if (Math.hypot(x - side / 2.0, y - side / 2.0) > radius) {
                        continue;
                    }
                    lit++;
                    darker += dr + dg + db < -24 ? 1 : 0;
                    bright += Math.max(r, Math.max(gr, b)) >= 230 ? 1 : 0;
                    orangeWhite += r > 200 && r >= gr && gr >= b ? 1 : 0;
                }
            }
            if (file != null) {
                FrameCapture.save(file, picture);
            }
            return String.format(java.util.Locale.ROOT, "within %d px of %s (%d px in that circle): changed %d (of them "
                            + "darker than the sand %d), bright (a channel >= 230) %d, orange-to-white %d; everything "
                            + "%s changed spans %d px across and %d px up and down%s", radius, centreName,
                    (int) Math.round(Math.PI * radius * radius), lit, darker, bright, orangeWhite, what,
                    maxX < 0 ? 0 : maxX - minX + 1, maxY < 0 ? 0 : maxY - minY + 1,
                    file == null ? "" : " (picture: " + file + ".png)");
        }
    }

    // particle_player_fireball_flight (AC2, AC3, AC4): a Fireball fired toward the right; shot when its head is
    // 300 px from the player and 8 updates later; the flight's emitters listed, the flame's first second counted.
    static class ParticlePlayerFlight extends ParticleScript {
        private double startX;
        private double startY;
        private int shotAt = -1;
        private int now;
        private boolean fired;
        private boolean ended;
        private ParticlePlayer.Play flight;

        @Override
        protected String name() {
            return "particle_player_fireball_flight";
        }

        @Override
        protected void script() {
            then(1, () -> setUpFireball(1150));
            then(5, () -> {
                startX = player.getFeetX();
                startY = player.getFeetY();
                aimRightAndPress();
                fired = true;
            });
            then(3, () -> pressKey(game, keyOf(GemType.FIREBALL), false));
            then(3000, () -> {
            });
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!fired) {
                return;
            }
            now++;
            java.util.List<double[]> positions = effects.getProjectilePositions();
            if (flight == null && !positions.isEmpty()) {
                flight = effects.getLastFireballFlight();
            }
            if (!positions.isEmpty()) {
                double[] at = positions.get(0);
                double distance = Math.hypot(at[0] - startX, at[1] - startY);
                if (shotAt < 0 && distance >= 300) {
                    shotAt = now;
                    FrameCapture.request("fireball_flight_a");
                    note(String.format(java.util.Locale.ROOT, "AC4 shot fireball_flight_a: head at %s, %.0f px from the "
                                    + "player, flying right (%.1f degrees); live flight particles %d, trail points %d",
                            xy(at), distance, effects.getLastFireballDraw()[2], flight == null ? -1
                                    : flight.countParticles(), flight == null ? -1 : flight.countTrailPoints()));
                    if (flight != null) {
                        note("AC4 head measured at fireball_flight_a: the flight play alone drawn on sand "
                                + "(0x8C7B5E), head at its flight height " + SkillEffects.getFlightHeight() + " px: "
                                + headPixels(flight, flight.getX(), flight.getY() - SkillEffects.getFlightHeight(),
                                "head_alone_flight_a"));
                        logHeadData();
                    }
                    logFlight();
                } else if (shotAt > 0 && now == shotAt + 8) {
                    FrameCapture.request("fireball_flight_b");
                    note(String.format(java.util.Locale.ROOT, "AC4 shot fireball_flight_b: 8 updates later, head at %s, "
                            + "%.0f px from the player", xy(at), distance));
                }
                return;
            }
            if (flight != null && !ended) {
                ended = true;
                note(String.format(java.util.Locale.ROOT, "the Fireball ended at %s after %d updates of flight (range "
                        + "1100 px)", xy(effects.getLastEnd()), flight.getAge()));
            }
            if (ended && flight.isOver()) {
                logMeasured();
                game.stop();
            }
        }

        // AC4: what the file says about where the flight's particles go once born, and the trails' widths, so
        // the head's look can be checked against the data.
        private void logHeadData() {
            for (String label : java.util.List.of("point.pet #1", "point.pet #2")) {
                ParticlePlayer.Source played = art.getFlight().find(label);
                ParticleFile.Emitter b = played.getBlock();
                double px = played.getScale();
                ParticleFile.Curve speed = b.curve("speed");
                ParticleFile.Curve size = b.curve("size");
                note(String.format(java.util.Locale.ROOT, "AC4 file, %s %s: speed %s -> %s units/s (variance ± %s; "
                                + "negative = backward, against the flight), locked_to_bone %s, raw "
                                + "is_locked_movement_to_bone %s, emitted from bone group `%s`; size %s -> %s units "
                                + "(largest %s) = %.1f -> %.1f px (largest %.1f px); lifetime %s s. Played with "
                                + "`follow` (fireball_effect.txt): its particles ride with the head (%.0f px/s) and move "
                                + "by their own speed from it, so they gather round the head instead of being left on "
                                + "the ground behind it (unverified reading, see fireball_effect.txt)",
                        label, b.text("texture"), f3(speed.first(0)), f3(speed.last(0)),
                        b.text("speed_variance", "0"), b.text("locked_to_bone", "-"),
                        rawValue(b, "is_locked_movement_to_bone"), b.text("bone", "-"), f3(size.first(0)),
                        f3(size.last(0)), f3(size.largest(0)), size.first(0) * px,
                        size.last(0) * px, size.largest(0) * px,
                        b.text("lifetime"), SkillEffects.PROJECTILE_SPEED / ParticlePlayer.SECONDS_PER_UPDATE));
            }
            for (ParticlePlayer.Source source : art.getFlight().getSources()) {
                if (!source.isTrail()) {
                    continue;
                }
                ParticleFile.Emitter b = source.getBlock();
                ParticleFile.Curve size = source.getSize();
                double toPx = b.curve("emit_scale").at(0, 0) * ParticlePlayer.TRAIL_SPAN * source.getScale();
                note(String.format(java.util.Locale.ROOT, "AC4 file, %s %s: width curve %s at the head (age 0), %s at "
                                + "its widest (%s of its life), %s at the tail (end of life) x emit_scale %s = %.1f, "
                                + "%.1f and %.1f px wide; lifetime %s s = a strip %.0f px long at the flight speed",
                        b.label(), b.text("texture"), f3(size.first(0)), f3(size.largest(0)),
                        f3(widestAt(size)), f3(size.last(0)), f3(b.curve("emit_scale").at(0, 0)),
                        size.first(0) * toPx, size.largest(0) * toPx, size.last(0) * toPx, b.text("lifetime"),
                        source.getLifetime() * SkillEffects.PROJECTILE_SPEED / ParticlePlayer.SECONDS_PER_UPDATE));
            }
            note(String.format(java.util.Locale.ROOT, "AC4 file: the flight is drawn at the player's world scale "
                    + "ParticlePlayer.PX_PER_WORLD_UNIT = %.3f px per world unit (Player.PIXELS_PER_UNIT %.1f / 10.87 "
                    + "world units per unit, the scale Ground Slam is drawn at; the earlier attempts drew it at the "
                    + "area-fitted 0.394, which made the flame bits 9 -> 29 px); the glowing scroll over the ball in the "
                    + "game is the mesh emitter point.pet #3 (fire_tip.mat, fire_scroll_bc7), which the spec leaves out "
                    + "(Out of scope: 3D mesh emitters; AC2 lists it as not drawn)", ParticlePlayer.PX_PER_WORLD_UNIT,
                    Player.PIXELS_PER_UNIT));
        }

        private static String rawValue(ParticleFile.Emitter block, String key) {
            for (String raw : block.all("raw")) {
                if (raw.startsWith(key + " ")) {
                    return raw.substring(key.length() + 1);
                }
            }
            return "-";
        }

        private static double widestAt(ParticleFile.Curve curve) {
            double best = 0;
            double widest = -1;
            for (int i = 0; i <= 1000; i++) {
                double v = curve.at(i / 1000.0, 0);
                if (v > widest) {
                    widest = v;
                    best = i / 1000.0;
                }
            }
            return best;
        }

        // AC2: what the flight plays, and what it leaves out.
        private void logFlight() {
            ParticleFile file = art.getFile();
            note("AC2 particle file " + file.getPath() + ": flight phase = the blocks whose start line names the "
                    + "animation `fireball` (fireball_effect.txt: " + art.getSettingsRead() + ")");
            for (ParticlePlayer.Source source : art.getFlight().getSources()) {
                note("AC2 played = true, flight: " + source.describe());
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : art.getFlight().getNotDrawn().entrySet()) {
                note("AC2 played = false, flight: " + left.getKey().label() + " (" + left.getKey().text("source") + ") "
                        + "texture " + left.getKey().text("texture") + ": not drawn, " + left.getValue());
            }
        }

        // AC3: the flame's (point.pet #2) particles born in the flight's first second against its rate, and its
        // lifetime; then the same over a 10 s play of the flight alone.
        private void logMeasured() {
            for (ParticlePlayer.Source source : art.getFlight().getSources()) {
                if (source.isTrail()) {
                    continue;
                }
                ParticlePlayer.Measured m = flight.measured(source);
                double rate = source.getRate();
                note(String.format(java.util.Locale.ROOT, "AC3 in this flight, %s: born in the first second %d against "
                                + "the read rate %.2f per second (within 15 %% = %b); born in all %d over %d updates "
                                + "(%.2f per second); died %d", source.getBlock().label(), m.bornFirstSecond, rate,
                        Math.abs(m.bornFirstSecond - rate) <= 0.15 * rate, m.born, flight.getAge(),
                        m.born / (flight.getAge() * ParticlePlayer.SECONDS_PER_UPDATE), m.died));
            }
            ParticlePlayer.Source flame = art.getFlight().find("point.pet #2");
            note(lifetimeLine("flame, this flight", flame, flight.measured(flame)));
            ParticlePlayer.Measured alone = measureAlone(art.getFlight(), flame, 10, 1);
            note(lifetimeLine("flame, a 10 s play of the flight alone", flame, alone));
            note(String.format(java.util.Locale.ROOT, "AC3 flame, a 10 s play alone: born in the first second %d "
                            + "(rate %.2f: within 15 %% = %b), %d in 10 s (%.2f per second)", alone.bornFirstSecond,
                    flame.getRate(), Math.abs(alone.bornFirstSecond - flame.getRate()) <= 0.15 * flame.getRate(),
                    alone.born, alone.born / 10.0));
        }
    }

    // particle_player_fireball_impact (AC1-AC3, AC5-AC8): a Fireball fired at an idle Drowned 400 px to the right;
    // shot at +60, +250 and +700 ms after its burst began, followed to +1000 ms.
    static class ParticlePlayerImpact extends ParticleScript {
        private static final double DISTANCE = 400;
        private Monster drowned;
        private double lifeBefore;
        private double startX;
        private double startY;
        private double[] previous;
        private final java.util.List<Double> steps = new java.util.ArrayList<>();
        private int explosionsBefore;
        private int flightUpdates;
        private boolean fired;
        private ParticlePlayer.Play impact;
        private int impactAge;
        private double ringWidest;

        @Override
        protected String name() {
            return "particle_player_fireball_impact";
        }

        @Override
        protected void script() {
            then(1, () -> {
                setUpFireball(DISTANCE + 100);
                drowned = addDrowned(player.getFeetX() + DISTANCE, player.getFeetY(), 501, 1000);
                lifeBefore = drowned.getLife();
                note(String.format(java.util.Locale.ROOT, "setup: one idle (standing) Drowned at %.0f,%.0f, %.0f px to "
                        + "the right, life %.2f (raised to 1000 so it lives through the hit)", drowned.getFeetX(),
                        drowned.getFeetY(), DISTANCE, lifeBefore));
                logFile();
            });
            then(5, () -> {
                startX = player.getFeetX();
                startY = player.getFeetY();
                explosionsBefore = effects.getExplosionsStarted();
                pointAtMonster(drowned);
                pressKey(game, keyOf(GemType.FIREBALL), true);
                fired = true;
            });
            then(3, () -> pressKey(game, keyOf(GemType.FIREBALL), false));
            then(3000, () -> {
            });
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!fired) {
                return;
            }
            if (impact == null) {
                java.util.List<double[]> positions = effects.getProjectilePositions();
                if (!positions.isEmpty()) {
                    double[] at = positions.get(0);
                    if (previous != null) {
                        steps.add(Math.hypot(at[0] - previous[0], at[1] - previous[1]));
                    }
                    previous = at.clone();
                    flightUpdates++;
                }
                if (effects.getExplosionsStarted() > explosionsBefore) {
                    impact = effects.getLastFireballImpact();
                    impactAge = impact.getAge() - 1;
                    flightUpdates++;
                    logHit();
                } else {
                    return;
                }
            }
            // Counted here: the play stops counting once it is over and gone.
            int age = ++impactAge;
            ParticlePlayer.Source ring = art.getImpact().find("splode.pet #0");
            ringWidest = Math.max(ringWidest, impact.widestNow(ring));
            double ms = age * 1000 * ParticlePlayer.SECONDS_PER_UPDATE;
            // Besides the spec's three: the ring half-way through its 0.22 s life (+133 ms), as it spreads.
            String shot = age == 4 ? "fireball_impact_a" : age == 8 ? "fireball_impact_ring" : age == 15
                    ? "fireball_impact_b" : age == 42 ? "fireball_impact_c" : null;
            if (shot != null) {
                FrameCapture.request(shot);
                StringBuilder alive = new StringBuilder();
                for (ParticlePlayer.Source source : art.getImpact().getSources()) {
                    alive.append(alive.length() == 0 ? "" : ", ").append(source.getBlock().label()).append(" ")
                            .append(source.getBlock().text("texture")).append(" ").append(impact.countParticles(source));
                }
                note(String.format(java.util.Locale.ROOT, "AC5 shot %s: +%.0f ms after the burst began (impact age %d "
                                + "updates), at %s; impact particles alive by emitter: %s; Fireball particles alive in "
                                + "all %d (the ended flight's flame bits and trail: %d trail points)", shot, ms, age,
                        xy(new double[]{impact.getX(), impact.getY()}), alive, effects.countFireballParticles(),
                        effects.countFireballTrailPoints()));
                logImpactPixels(shot, ring);
            }
            if (age == 60) {
                note(String.format(java.util.Locale.ROOT, "AC5 fireball particles alive at +1000 ms = %d (this impact's %d, "
                                + "trail points %d); impact playing = %b", effects.countFireballParticles(),
                        impact.countParticles(), effects.countFireballTrailPoints(), effects.isExplosionPlaying()));
                double lit = ringWidest * ring.getLitShare();
                note(String.format(java.util.Locale.ROOT, "AC5 the ring (splode.pet #0) at its biggest: picture %.1f px "
                                + "wide, its lit fire (%.1f %% of the picture) %.1f px, against the area diameter "
                                + "FireballArt.AREA_DIAMETER %d px: within 30 %% = %b (drawn flat: %.0f px high)",
                        ringWidest, ring.getLitShare() * 100, lit, FireballArt.AREA_DIAMETER,
                        Math.abs(lit - FireballArt.AREA_DIAMETER) <= 0.3 * FireballArt.AREA_DIAMETER,
                        lit * ParticlePlayer.FLAT));
                logMeasured();
                logDeterminism();
                logOldNumbers();
                game.stop();
            }
        }

        // AC5 measured: the impact play alone drawn on sand at the moment of a shot, all of it and each part on
        // its own: the ring and the shock wave round the point on the ground, the flash and the smoke round the
        // point at the Fireball's height.
        private void logImpactPixels(String shot, ParticlePlayer.Source ring) {
            double x = impact.getX();
            double y = impact.getY();
            double up = SkillEffects.getFlightHeight();
            ParticlePlayer.Source flash = art.getImpact().find("point_impact.pet #1");
            ParticlePlayer.Source smoke = art.getImpact().find("point_impact.pet #2");
            ParticlePlayer.Source wave = art.getImpact().find("splode_circ.pet #0");
            note("AC5 measured at " + shot + ", the impact alone: " + litPixels(impact, x, y - up / 2, 320, 120, null,
                    shot + "_impact_alone", "the burst", "the impact"));
            note("AC5 measured at " + shot + ", the ring (splode.pet #0) alone: " + litPixels(impact, x, y, 320,
                    110, s -> s == ring, null, "the ground point", "the ring") + "; its live particles (file curves "
                    + "at their age; AdditiveBlend adds colour x alpha): " + impact.describeAlive(ring));
            note("AC5 measured at " + shot + ", the shock wave (splode_circ.pet #0) alone: " + litPixels(impact, x, y,
                    320, 110, s -> s == wave, null, "the ground point", "the shock wave"));
            note("AC5 measured at " + shot + ", the flash (point_impact.pet #1) alone: " + litPixels(impact, x,
                    y - up, 320, 80, s -> s == flash, null, "the burst point", "the flash"));
            note("AC5 measured at " + shot + ", the smoke (point_impact.pet #2) alone: " + litPixels(impact, x,
                    y - up, 320, 80, s -> s == smoke, null, "the burst point", "the smoke"));
        }

        // AC1 and AC2: what the reader found in the file, and what the Fireball plays of it.
        private void logFile() {
            ParticleFile file = art.getFile();
            int emitters = file.getEmitters().size();
            int trails = file.getTrails().size();
            int declared = file.declaredCount("emitters") + file.declaredCount("trails");
            note(String.format(java.util.Locale.ROOT, "AC1 %s read by ParticleFile: emitters %d, trails %d (file's count "
                            + "lines: emitters %d, trails %d; read %d = counted %d: %b); raw lines %d (file's count raw %d); "
                            + "unread lines %d; unknown keys = %d %s (kept in their blocks, not dropped)",
                    file.getPath(), emitters, trails, file.declaredCount("emitters"), file.declaredCount("trails"),
                    emitters + trails, declared, emitters + trails == declared, file.getRawLines(),
                    file.declaredCount("raw"), file.getUnreadLines(), file.getUnknownKeys().size(),
                    file.getUnknownKeys()));
            int played = 0;
            int left = 0;
            for (ParticlePlayer.Phase effect : java.util.List.of(art.getFlight(), art.getImpact())) {
                for (ParticlePlayer.Source source : effect.getSources()) {
                    note("AC2 played = true, " + source.getPhase() + ": " + source.describe());
                    played++;
                }
                for (java.util.Map.Entry<ParticleFile.Emitter, String> entry : effect.getNotDrawn().entrySet()) {
                    ParticleFile.Emitter block = entry.getKey();
                    note("AC2 played = false: " + block.label() + " (" + block.text("source") + "), texture "
                            + block.text("texture") + ", start " + String.join(",", block.animations()) + ": not drawn, "
                            + entry.getValue());
                    left++;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC2 played %d + not drawn %d = %d (the file's %d: %b); flight %d "
                            + "(emitters and trails), impact %d", played, left, played + left, emitters + trails,
                    played + left == emitters + trails, art.getFlight().getSources().size(),
                    art.getImpact().getSources().size()));
        }

        // AC8: the hit, the speed and where the Fireball ended, against what the earlier scenarios logged.
        private void logHit() {
            double lost = lifeBefore - drowned.getLife();
            double expected = fireball.rollHit(new java.util.Random(SEED)).total();
            double[] end = effects.getLastEnd();
            double slowest = 0;
            double fastest = Double.MAX_VALUE;
            for (double step : steps) {
                slowest = Math.max(slowest, step);
                fastest = Math.min(fastest, step);
            }
            note(String.format(java.util.Locale.ROOT, "AC8 the Fireball ended at %s, %.1f px from the Drowned's feet "
                            + "(it ends on the first 13 px step within 34 px of a monster), on its %d. update of flight; "
                            + "Drowned life %.2f -> %.2f: lost %.2f (the gem's fire %.2f-%.2f: within = %b; the same "
                            + "seed's roll %.2f: equal = %b); speed %d steps of %.3f to %.3f px per update (13 = %b); "
                            + "area diameter %d px", xy(end), Math.hypot(end[0] - drowned.getFeetX(),
                            end[1] - drowned.getFeetY()), flightUpdates, lifeBefore, drowned.getLife(), lost,
                    fireball.minFire, fireball.maxFire, lost >= fireball.minFire - 1e-9 && lost <= fireball.maxFire + 1e-9,
                    expected, Math.abs(lost - expected) < 1e-6, steps.size(), fastest, slowest,
                    Math.abs(fastest - 13) < 1e-6 && Math.abs(slowest - 13) < 1e-6, FireballArt.AREA_DIAMETER));
            note("AC8 earlier (fireball_art_flight / fireball_flight, run 20261128-181147-062-fireball-effect-art): fire "
                    + "9.00-14.00, Drowned 600 px away lost 12.24 with seed 62 (the seed's roll, equal = true); 42 steps of "
                    + "13.000 px per update; ended 28.0 px from the Drowned's feet; through its whole range it ended "
                    + "1105 px out after 85 updates; area diameter 174 px. This item changes none of them: the same "
                    + "scenario run again (fireball_art_flight) logs the same lines");
        }

        // AC3: lifetimes, sizes and rates as read, against what the player measured.
        private void logMeasured() {
            ParticlePlayer.Source flash = art.getImpact().find("point_impact.pet #1");
            ParticlePlayer.Source ring = art.getImpact().find("splode.pet #0");
            ParticlePlayer.Source flame = art.getFlight().find("point.pet #2");
            note(lifetimeLine("flash, this impact", flash, impact.measured(flash)));
            note(lifetimeLine("ring, this impact", ring, impact.measured(ring)));
            note(lifetimeLine("flash, 200 impacts played alone (seeds 86-285)", flash,
                    measureAlone(art.getImpact(), flash, 0, 200)));
            note(lifetimeLine("ring, 200 impacts played alone (seeds 86-285)", ring,
                    measureAlone(art.getImpact(), ring, 0, 200)));
            note(lifetimeLine("flame, a 10 s play of the flight alone", flame, measureAlone(art.getFlight(), flame, 10, 1)));
            for (ParticlePlayer.Source source : art.getImpact().getSources()) {
                ParticlePlayer.Measured m = impact.measured(source);
                double burst = source.getRate() * source.getBlock().number("emitter_duration", 0);
                note(String.format(java.util.Locale.ROOT, "AC3 burst %s %s: rate %.2f per second over %s s = %.2f "
                                + "particles, born %d (the count rounded: %b)", source.getBlock().label(),
                        source.getBlock().text("texture"), source.getRate(), source.getBlock().text("emitter_duration"),
                        burst, m.born, m.born == Math.round(burst)));
            }
        }

        // AC6: two plays of the impact from the same start, counted at +100 and +250 ms.
        private void logDeterminism() {
            double[] at = effects.getLastEnd();
            ParticlePlayer.Play one = art.startImpact(at[0], at[1], 0);
            ParticlePlayer.Play two = art.startImpact(at[0], at[1], 0);
            int[] counts = new int[4];
            for (int age = 1; age <= 15; age++) {
                one.update();
                two.update();
                if (age == 6) {
                    counts[0] = one.countParticles();
                    counts[1] = two.countParticles();
                } else if (age == 15) {
                    counts[2] = one.countParticles();
                    counts[3] = two.countParticles();
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC6 two plays of the impact from the same start (seed %d): "
                            + "particles at +100 ms %d and %d, at +250 ms %d and %d; deterministic = %b",
                    FireballArt.SEED, counts[0], counts[1], counts[2], counts[3],
                    counts[0] == counts[1] && counts[2] == counts[3]));
        }

        // AC7: the old numbers no longer read, and the scale constants left.
        private void logOldNumbers() {
            note(String.format(java.util.Locale.ROOT, "AC7 fireball_effect.txt keys read now: %s; the old explosion "
                            + "layers' keys %s still read = %d (glow, updates, spread, rise and count are gone)",
                    art.getSettingsRead(), FireballArt.OLD_KEYS, art.countOldKeysRead()));
            StringBuilder gains = new StringBuilder();
            for (ParticlePlayer.Phase effect : java.util.List.of(art.getFlight(), art.getImpact())) {
                for (ParticlePlayer.Source source : effect.getSources()) {
                    gains.append(gains.length() == 0 ? "" : "; ").append(source.getBlock().label()).append(" ")
                            .append(source.getBlock().text("material")).append(" gain ")
                            .append(f3(source.getGain())).append(" (brightest HDR colour x")
                            .append(f3(source.getPictureGain())).append(source.isLight() ? ", light" : ", see-through")
                            .append(")");
                }
            }
            note("AC7 material intensity gains (fireball_effect.txt `gain` lines " + art.getGains() + ", each copied "
                    + "from the material's .mat in C:/Projects/poe-extract/out/t02/fireball/raw; not tuned), per "
                    + "played source: " + gains);
            note(String.format(java.util.Locale.ROOT, "AC7 scale constants left (sizes and speeds alike): the player's "
                            + "world scale ParticlePlayer.PX_PER_WORLD_UNIT = %.3f px per world unit (from "
                            + "Player.PIXELS_PER_UNIT / 10.87, shared with Ground Slam) for the projectile's own effect "
                            + "(fireball_new2.ao: flight, flash, smoke); the area burst (explode_new2.ao: ring, shock "
                            + "wave, sparks) at FireballArt.AREA_SCALE = %.3f px per world unit (chosen so the ring's lit "
                            + "edge reaches the area's diameter: the allowed difference); also from the build, not "
                            + "tuned: FLAT = %.2f (the ground's oval, as ZoneScene's cast circle), TRAIL_SPAN = %.1f "
                            + "world units (the trail's bones in rig.ast); the scene's light on the one lit material "
                            + "(the smoke: no NoLighting graph) FireballArt.SCENE_LIGHT = %s (GroundSlamArt.DUST_TINT, "
                            + "spec 087's measured brown of the Strand's dust)", ParticlePlayer.PX_PER_WORLD_UNIT,
                    FireballArt.AREA_SCALE, ParticlePlayer.FLAT, ParticlePlayer.TRAIL_SPAN,
                    java.util.Arrays.toString(FireballArt.SCENE_LIGHT)));
        }
    }

    // particle_player_frame_time (AC9): a Fireball every 30 updates at ten standing Drowned for 300 updates.
    static class ParticlePlayerFrameTime extends ParticleScript {
        private static final int RUN = 300;
        private static final int EVERY = 30;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;
        private int fired;
        private int picturesBefore;
        private int texturesBefore;
        private int peakParticles;
        private int peakTrail;
        private boolean shot;

        @Override
        protected String name() {
            return "particle_player_frame_time";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            if (updates < RUN && updates % EVERY == 0) {
                Monster target = pack.get(fired % pack.size());
                effects.addProjectileNow(player.getFeetX(), player.getFeetY(), Math.atan2(
                        target.getFeetY() - player.getFeetY(), target.getFeetX() - player.getFeetX()), fireball);
                fired++;
            }
            peakParticles = Math.max(peakParticles, effects.countFireballParticles());
            peakTrail = Math.max(peakTrail, effects.countFireballTrailPoints());
            // The picture with an impact on screen: the second Fireball's, 4 updates (+67 ms) into its burst.
            if (!shot && fired >= 2 && effects.getExplosionAge() == 4) {
                shot = true;
                FrameCapture.request("particle_player_frame_time");
                note("AC9 shot particle_player_frame_time at update " + updates + ": an impact +67 ms old, the next "
                        + "Fireball in flight; Fireball particles alive " + effects.countFireballParticles());
            }
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                setUpFireball(400);
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{300 + (i / 5) * 70, (i % 5 - 2) * 50};
                }
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    pack.add(addDrowned(at[0], at[1], 80 + i, 100000));
                }
                paintGroundAround(zone, player);
                picturesBefore = art.countPictures();
                texturesBefore = art.countLoadedFiles();
                note("AC9 setup: ten standing Drowned 300 to 370 px from the player (life 100 000 so none dies); a "
                        + "Fireball fired at the next one every " + EVERY + " updates for " + RUN + " updates; effect "
                        + "pictures held before = " + picturesBefore + " (from " + texturesBefore + " game textures)");
                frames = new java.util.ArrayList<>();
            });
            then(RUN + 2, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC9 " + RUN + " updates, " + fired + " Fireballs at ten Drowned", measured));
                note(frameLimits("AC9", measured));
                note(String.format(java.util.Locale.ROOT, "AC9 peak live Fireball particles %d (under 600 = %b), peak "
                                + "trail points %d; Fireballs fired %d, impacts started %d; effect pictures held before "
                                + "%d, after %d (equal = %b); game textures loaded before %d, after %d", peakParticles,
                        peakParticles < 600, peakTrail, fired, effects.getExplosionsStarted(), picturesBefore,
                        art.countPictures(), picturesBefore == art.countPictures(), texturesBefore,
                        art.countLoadedFiles()));
                game.stop();
            });
        }
    }
}
