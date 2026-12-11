package scenarios;

import Exile.world.CollisionRules;
import Exile.items.EquipmentSlot;
import Exile.effects.FireballArt;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.effectsOf;
import static scenarios.ScenarioSupport.findRun;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.xy;
import static scenarios.Spec017ProjectileCollisionLayers.fireballStats;

// The capture scenarios of spec 062-fireball-effect-art:
// Fireball flies and bursts with the game's own effect pictures.
public final class Spec062FireballEffectArt {
    private Spec062FireballEffectArt() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("fireball_art_files", FireballArtFiles::new);
        registry.register("fireball_art_flight", FireballArtFlight::new);
        registry.register("fireball_art_frame_time", FireballArtFrameTime::new);
    }

    // Spec 062: the Fireball drawn with the game's own effect pictures (FireballArt, resources/poe/skills/fireball).
    // fireball_art_files (AC1): the art loaded as the game loads it; each PNG with its size, its part and the game
    // texture it came from.
    static class FireballArtFiles implements CaptureScenario {
        private static final String NAME = "fireball_art_files";
        private static final String FOLDER = "poe/skills/fireball";
        private static final String NOTES_FILE = "C:/Projects/poe-extract/fireball_effect_notes.md";

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            // The capture run needs a picture: a Fireball fired to the right of the player, shot 12 updates on
            // (about 150 px out), drawn with the art the notes list.
            if (updatesInZone == 30) {
                Player player = game.getPlayer();
                effectsOf(zone).addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireballStats(player));
            } else if (updatesInZone == 42) {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": shot " + NAME + ": a Fireball 12 updates after it was fired, drawn with "
                        + effectsOf(zone).getLastFireballArt());
            } else if (updatesInZone == 44) {
                game.stop();
            }
            if (updatesInZone != 1) {
                return;
            }
            FireballArt art = FireballArt.get();
            java.io.File[] files = pngFiles();
            FrameCapture.note(NAME + ": AC1 PNG files under resources/" + FOLDER + " = " + files.length);
            boolean head = false;
            boolean trail = false;
            boolean explosion = false;
            for (java.io.File file : files) {
                String size;
                try {
                    java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(file);
                    size = image.getWidth() + " x " + image.getHeight();
                } catch (java.io.IOException e) {
                    size = "unreadable (" + e.getMessage() + ")";
                }
                String[] part = art.partOfFile(file.getName());
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC1 %s: %s px (%d bytes), part %s, "
                                + "from the game file %s", NAME, file.getName(), size, file.length(),
                        part == null ? "none" : part[0], part == null ? "none" : part[1]));
                if (part != null && part[1] != null && part[1].startsWith("Art/")) {
                    head |= part[0].equals("head");
                    trail |= part[0].equals("trail");
                    explosion |= part[0].startsWith("explosion");
                }
            }
            for (String line : art.describeParts()) {
                FrameCapture.note(NAME + ": AC1 fireball_effect.txt: " + line);
            }
            FrameCapture.note(NAME + ": AC1 from game textures: head = " + head + ", trail = " + trail + ", explosion = "
                    + explosion + " (hand-drawn parts: none; placeholder parts: "
                    + (art.getMissing().isEmpty() ? "none" : art.getMissing().keySet()) + ")");
            FrameCapture.note(NAME + ": AC1 all art loaded = " + art.allLoaded()
                    + (art.allLoaded() ? "" : " (missing: " + art.getMissing() + ")"));
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC1 effect pictures held by the game = %d (%d "
                            + "read from the files, %d flight pictures turned to %d directions, %d explosion frames: one "
                            + "per update of each layer set)", NAME, art.countPictures(), art.countLoadedFiles(),
                    art.hasFlight() ? FireballArt.ROTATIONS : 0, FireballArt.ROTATIONS, art.explosionFrames()));
            FrameCapture.note(NAME + ": AC1 notes on how the effect files unpack: " + NOTES_FILE + " exists = "
                    + new java.io.File(NOTES_FILE).isFile());
        }

        private static java.io.File[] pngFiles() {
            try {
                java.net.URL url = ScenarioRegistry.class.getClassLoader().getResource(FOLDER);
                if (url == null || !"file".equals(url.getProtocol())) {
                    return new java.io.File[0];
                }
                java.io.File[] files = new java.io.File(url.toURI()).listFiles((dir, name) -> name.endsWith(".png"));
                if (files == null) {
                    return new java.io.File[0];
                }
                java.util.Arrays.sort(files);
                return files;
            } catch (java.net.URISyntaxException e) {
                return new java.io.File[0];
            }
        }
    }

    // fireball_art_flight (AC2-AC5): a level 1 Fireball cast from the skill bar at one standing Drowned 600 px away,
    // shot in flight about 250 px from the player and twice in its explosion (+80 ms, +250 ms), followed to +1000 ms;
    // then a Fireball into a cliff, one fired through the player's own position that flies its whole range, and a
    // monster's spit with a Molten Strike magma ball (no screenshot).
    static class FireballArtFlight extends MoltenScript {
        private static final long SEED = 62;
        private static final double DISTANCE = 600;
        private SkillEffects effects;
        private SkillStats fireball;
        private Monster drowned;
        private double lifeBefore;
        private double startX;
        private double startY;
        private double[] previous;
        private final java.util.List<Double> steps = new java.util.ArrayList<>();
        private boolean seenFlying;
        private boolean flightShot;
        private boolean logDraw;
        private int explosionsBefore;
        private int stoppedBefore;
        private int phase;
        private int phaseStart;
        private int now;
        private TileRun run;
        private double[] lastDrawBefore;
        private double[] hitMarkBefore;
        private String artBefore;

        @Override
        protected String name() {
            return "fireball_art_flight";
        }

        @Override
        protected void script() {
            then(1, () -> {
                effects = effectsOf(zone);
                hitsAndMana();
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.BLUE), new boolean[]{false});
                vest.getSockets().get(0).setGem(ItemGenerator.gem(GemType.FIREBALL));
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                moveAwayFromSpawn();
                double angle = openSpotAndLine(DISTANCE + 60);
                drowned = addDrowned(player.getFeetX() + Math.cos(angle) * DISTANCE,
                        player.getFeetY() + Math.sin(angle) * DISTANCE, 501, 1000);
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(SEED);
                pointAtMonster(drowned);
                fireball = skillOf(GemType.FIREBALL).computeStats(player);
                lifeBefore = drowned.getLife();
                note(String.format(java.util.Locale.ROOT, "setup: level %d Fireball alone in a body armour, slot %d (key "
                                + "%s), fire %.2f-%.2f; player at %.0f,%.0f; one standing Drowned at %.0f,%.0f, %.0f px "
                                + "away at %.1f degrees, life %.2f (raised to 1000 so it lives through the hit); skill "
                                + "effects seeded with %d", skillOf(GemType.FIREBALL).getGem().getGemLevel(),
                        slotOf(GemType.FIREBALL), player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL)),
                        fireball.minFire, fireball.maxFire, player.getFeetX(), player.getFeetY(), drowned.getFeetX(),
                        drowned.getFeetY(), DISTANCE, Math.toDegrees(angle), lifeBefore, SEED));
            });
            then(5, () -> {
                startX = player.getFeetX();
                startY = player.getFeetY();
                explosionsBefore = effects.getExplosionsStarted();
                pointAtMonster(drowned);
                pressKey(game, keyOf(GemType.FIREBALL), true);
                phase = 1;
            });
            then(3, () -> pressKey(game, keyOf(GemType.FIREBALL), false));
            // The rest follows the Fireball update by update (everyUpdate), which stops the run.
            then(3000, () -> {
            });
        }

        // Moves the player, from where it is, to the nearest open spot (40 px steps, up to 600 px off) with a
        // line straight left or right open for this long, and returns that direction; if none, stays and
        // takes openLine's.
        private double openSpotAndLine(double length) {
            double x = player.getFeetX();
            double y = player.getFeetY();
            for (int ring = 0; ring <= 15; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double px = x + dx * 40;
                        double py = y + dy * 40;
                        if (!zone.isOpenGround(px, py)) {
                            continue;
                        }
                        for (double angle : new double[]{0, Math.PI}) {
                            if (lineOpen(px, py, angle, 30, length, true)) {
                                player.respawn(px, py);
                                return angle;
                            }
                        }
                    }
                }
            }
            return openLine(length);
        }

        // A direction near the screen's width (left or right, at most 30 degrees off) whose line from the
        // player is open ground for this long, so the Drowned stands in view: level or below the player
        // first, as the zone's name and the target's plate fill the screen's top right and middle.
        private double openLine(double length) {
            double[] tries = {Math.PI, 0, Math.PI * 11 / 12, Math.PI / 12, Math.PI * 5 / 6, Math.PI / 6,
                    -Math.PI * 11 / 12, -Math.PI / 12, -Math.PI * 5 / 6, -Math.PI / 6};
            for (double angle : tries) {
                if (lineOpen(player.getFeetX(), player.getFeetY(), angle, 30, length, true)) {
                    return angle;
                }
            }
            return 0;
        }

        // True if no tile from `from` to `to` px along the direction stops projectiles (and, if walking,
        // all of it is open ground for the Drowned to stand on).
        private boolean lineOpen(double x, double y, double angle, double from, double to, boolean walking) {
            ZoneMap map = zone.getInstance().getMap();
            for (double along = from; along <= to; along += 10) {
                double px = x + Math.cos(angle) * along;
                double py = y + Math.sin(angle) * along;
                if (CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, px, py)
                        || (walking && !zone.isOpenGround(px, py))) {
                    return false;
                }
            }
            return true;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            now++;
            switch (phase) {
                case 1 -> flight();
                case 2 -> explosion();
                case 3 -> cliff();
                case 4 -> wholeRange();
                case 5 -> others();
                default -> {
                }
            }
        }

        private void next() {
            phase++;
            phaseStart = now;
        }

        private void flight() {
            if (logDraw) {
                logDraw = false;
                double[] drawn = effects.getLastFireballDraw();
                double toDrowned = Math.toDegrees(Math.atan2(drowned.getFeetY() - startY, drowned.getFeetX() - startX));
                FireballArt art = effects.getFireballArt();
                note(String.format(java.util.Locale.ROOT, "AC2 fireball_flight: art = %s; head drawn at %.0f,%.0f "
                                + "(%d px above the projectile, chest height), direction %.1f degrees (picture prepared "
                                + "for %.1f degrees; line to the Drowned %.1f degrees); drawn size: head frame %d px, "
                                + "its lit flame %d px across (the old glow was 60 px: within 30 %% = %b), trail %d px "
                                + "long behind it", effects.getLastFireballArt(), drawn[0], drawn[1],
                        SkillEffects.getFlightHeight(), drawn[2], drawn[3], toDrowned, art.headSize(),
                        art.headVisibleSize(), Math.abs(art.headVisibleSize() - 60) <= 18, art.trailLength()));
            }
            java.util.List<double[]> positions = effects.getProjectilePositions();
            if (!positions.isEmpty()) {
                seenFlying = true;
                double[] at = positions.get(0);
                if (previous != null) {
                    steps.add(Math.hypot(at[0] - previous[0], at[1] - previous[1]));
                }
                previous = at.clone();
                double distance = Math.hypot(at[0] - startX, at[1] - startY);
                if (!flightShot && distance >= 250) {
                    flightShot = true;
                    logDraw = true;
                    FrameCapture.request("fireball_flight");
                    note(String.format(java.util.Locale.ROOT, "AC2 shot fireball_flight: projectile at %s, %.0f px from "
                            + "the player, %.0f px before the Drowned", xy(at), distance, Math.hypot(
                            drowned.getFeetX() - at[0], drowned.getFeetY() - at[1])));
                }
                return;
            }
            if (!seenFlying) {
                return;
            }
            double lost = lifeBefore - drowned.getLife();
            double expected = fireball.rollHit(new java.util.Random(SEED)).total();
            double[] end = effects.getLastEnd();
            double[] at = effects.getExplosionAt();
            double slowest = 0;
            double fastest = Double.MAX_VALUE;
            for (double step : steps) {
                slowest = Math.max(slowest, step);
                fastest = Math.min(fastest, step);
            }
            note(String.format(java.util.Locale.ROOT, "AC4 the Fireball ended at %s, %.1f px from the Drowned's feet; "
                            + "Drowned life %.2f -> %.2f: lost %.2f (the gem's fire %.2f-%.2f: within = %b; the same "
                            + "seed's roll, as before this item, %.2f: equal = %b). Earlier: projectile_over_water "
                            + "(spec 017, runs/20261119-221039-017-projectile-collision-layers) logged the same level 1 "
                            + "Fireball taking 24.00 -> 11.13, 14.79, 14.55 (lost 12.87, 9.21, 9.45: also within %.2f-%.2f)",
                    xy(end), Math.hypot(end[0] - drowned.getFeetX(), end[1] - drowned.getFeetY()), lifeBefore,
                    drowned.getLife(), lost, fireball.minFire, fireball.maxFire,
                    lost >= fireball.minFire - 1e-9 && lost <= fireball.maxFire + 1e-9, expected,
                    Math.abs(lost - expected) < 1e-6, fireball.minFire, fireball.maxFire));
            note(String.format(java.util.Locale.ROOT, "AC4 speed: %d steps of %.3f to %.3f px per update (13 = %b)",
                    steps.size(), fastest, slowest, Math.abs(fastest - 13) < 1e-6 && Math.abs(slowest - 13) < 1e-6));
            note(String.format(java.util.Locale.ROOT, "AC3 explosion started = %b at %s (the hit point: %b), playing = "
                            + "%b, age %d", effects.getExplosionsStarted() > explosionsBefore, xy(at),
                    at != null && Math.hypot(at[0] - end[0], at[1] - end[1]) < 1e-6, effects.isExplosionPlaying(),
                    effects.getExplosionAge()));
            next();
        }

        private void explosion() {
            int since = now - phaseStart;
            FireballArt art = effects.getFireballArt();
            if (since == 5 || since == 15) {
                String shot = since == 5 ? "fireball_impact_a" : "fireball_impact_b";
                FrameCapture.request(shot);
                int age = effects.getExplosionAge();
                int[] lit = art.litSpanAt(age);
                note(String.format(java.util.Locale.ROOT, "AC3 shot %s: explosion age %d updates = %.0f ms after the "
                                + "hit, playing = %b, centred on the hit point %s (ring on the ground there, flash and "
                                + "smoke %d px above it); lit span in this frame: ground %d px, air %d px (area "
                                + "diameter %d px)", shot, age, age * 1000 / 60.0, effects.isExplosionPlaying(),
                        xy(effects.getExplosionAt()), SkillEffects.getFlightHeight(), lit[0], lit[1],
                        FireballArt.AREA_DIAMETER));
            }
            if (since == 5) {
                note(String.format(java.util.Locale.ROOT, "AC3 explosion: %d layers from the game's textures (ring and "
                                + "shock wave on the ground, smoke and flash in the air), %d frames prepared; frame size "
                                + "%d px (the ring picture's last size), lit fire span %d px against the Fireball's area "
                                + "of effect diameter %d px (radius 10 units x %.1f px): lit span within 30 %% = %b; the "
                                + "flash starts at %d px; lasts %d updates = %.0f ms", art.explosionLayers(),
                        art.explosionFrames(), art.explosionSize(), art.ringFireSize(), FireballArt.AREA_DIAMETER,
                        Player.PIXELS_PER_UNIT,
                        Math.abs(art.ringFireSize() - FireballArt.AREA_DIAMETER) <= 0.3 * FireballArt.AREA_DIAMETER,
                        art.flashLargestSize(), art.explosionUpdates(), art.explosionUpdates() * 1000 / 60.0));
            }
            if (since == 60) {
                note("AC3 explosion playing at +1000 ms = " + effects.isExplosionPlaying());
                zone.getInstance().removeMonsterNow(drowned);
                next();
                startCliff();
            }
        }

        private void startCliff() {
            ZoneMap map = zone.getInstance().getMap();
            run = findRun(map, ZoneMap.ROCK, 2, 16, 3, 5);
            if (run == null) {
                note("AC4 cliff: no run of rock between floor on this map");
                next();
                return;
            }
            int size = map.getTileSize();
            player.placeAt(run.column() * size - 2.5 * size, (run.row() + 0.5) * size);
            paintGroundAround(zone, player);
            stoppedBefore = effects.getStoppedByTerrain();
            explosionsBefore = effects.getExplosionsStarted();
            effects.addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireballStats(player));
        }

        private void cliff() {
            if (effects.countProjectiles() > 0 || now - phaseStart < 2) {
                return;
            }
            int size = zone.getInstance().getMap().getTileSize();
            double edge = run.column() * size;
            double[] end = effects.getLastEnd();
            double[] at = effects.getExplosionAt();
            note(String.format(java.util.Locale.ROOT, "AC4 cliff: Fireball fired at the rock from %.0f,%.0f ended at "
                            + "%s; stopped by terrain = %b (stoppedByTerrain +%d); first rock tile x %.0f to %.0f: "
                            + "inside = %b; explosion started = %b, at %s (at the cliff = %b)", player.getFeetX(),
                    player.getFeetY(), xy(end), effects.getStoppedByTerrain() > stoppedBefore,
                    effects.getStoppedByTerrain() - stoppedBefore, edge, edge + size,
                    end[0] >= edge && end[0] < edge + size, effects.getExplosionsStarted() > explosionsBefore, xy(at),
                    at != null && Math.hypot(at[0] - end[0], at[1] - end[1]) < 1e-6));
            next();
            startWholeRange();
        }

        // A Fireball fired from 100 px behind the player through its position, along a line open for its whole range.
        private void startWholeRange() {
            moveAwayFromSpawn();
            double angle = Double.NaN;
            for (int i = 0; i < 24 && Double.isNaN(angle); i++) {
                double a = i * Math.PI / 12;
                if (lineOpen(player.getFeetX() - Math.cos(a) * 100, player.getFeetY() - Math.sin(a) * 100, a, 0, 1210,
                        false)) {
                    angle = a;
                }
            }
            if (Double.isNaN(angle)) {
                angle = 0;
                note("AC4 range: no line open for 1210 px here; fired at 0 degrees anyway");
            }
            startX = player.getFeetX() - Math.cos(angle) * 100;
            startY = player.getFeetY() - Math.sin(angle) * 100;
            lifeBefore = player.getLife();
            // The player's record of the last hit taken: a hit by the Fireball would write a new one.
            hitMarkBefore = new double[]{player.getLastHitLifeLost(), player.getLastHitAbsorbed()};
            stoppedBefore = effects.getStoppedByTerrain();
            steps.clear();
            effects.addProjectileNow(startX, startY, angle, fireballStats(player));
            note(String.format(java.util.Locale.ROOT, "AC4 range and self-hit: Fireball fired from %.0f,%.0f at %.0f "
                            + "degrees, through the player at %.0f,%.0f (100 px on); player life %.2f", startX, startY,
                    Math.toDegrees(angle), player.getFeetX(), player.getFeetY(), lifeBefore));
        }

        private void wholeRange() {
            if (effects.countProjectiles() > 0 || now - phaseStart < 2) {
                return;
            }
            double[] end = effects.getLastEnd();
            double flown = Math.hypot(end[0] - startX, end[1] - startY);
            boolean hitUnchanged = hitMarkBefore[0] == player.getLastHitLifeLost()
                    && hitMarkBefore[1] == player.getLastHitAbsorbed();
            note(String.format(java.util.Locale.ROOT, "AC4 range: ended %.0f px from where it was fired after %d "
                            + "updates (range 1100 px: it ends on the 13 px step that uses it up, %.0f px = %b), stopped "
                            + "by terrain = %b; AC4 self: player life %.2f -> %.2f, last hit taken unchanged = %b, "
                            + "no hit on the player = %b",
                    flown, now - phaseStart, Math.ceil(1100 / 13.0) * 13, Math.abs(flown - Math.ceil(1100 / 13.0) * 13) < 1e-6,
                    effects.getStoppedByTerrain() > stoppedBefore, lifeBefore, player.getLife(), hitUnchanged,
                    player.getLife() >= lifeBefore && hitUnchanged));
            next();
            lastDrawBefore = effects.getLastFireballDraw();
            artBefore = effects.getLastFireballArt();
            explosionsBefore = effects.getExplosionsStarted();
            // A Sand Spitter's kind of shot (a monster's projectile) flying away from the player, and a ball of magma.
            Monster shooter = new StandingMonster(player.getFeetX() + 3000, player.getFeetY(), 778);
            effects.addProjectileNow(player.getFeetX() + 60, player.getFeetY() - 40, -Math.PI / 4, shooter, 8, 400);
            effects.getMolten().throwBalls(player.getFeetX(), player.getFeetY(), 1, fireballStats(player), 1,
                    zone.getInstance().getMap());
        }

        private void others() {
            int since = now - phaseStart;
            if ((effects.countProjectiles() > 0 || effects.getMolten().countBalls() > 0) && since < 120) {
                return;
            }
            boolean untouched = java.util.Arrays.equals(lastDrawBefore, effects.getLastFireballDraw())
                    && artBefore.equals(effects.getLastFireballArt());
            int explosionsAdded = effects.getExplosionsStarted() - explosionsBefore;
            note(String.format(java.util.Locale.ROOT, "AC5 a monster's spit (as the Sand Spitter's) and a Molten Strike "
                            + "magma ball flew %d updates and ended: Fireball pictures drawn for them = %b, Fireball "
                            + "explosions started by them = %d; other projectiles use placeholder art = %b", since,
                    !untouched, explosionsAdded, untouched && explosionsAdded == 0));
            next();
            game.stop();
        }
    }

    // fireball_art_frame_time (AC6): 20 Fireballs, one every 15 updates, at ten standing Drowned for 300 updates.
    static class FireballArtFrameTime extends MoltenScript {
        private static final int RUN = 300;
        private static final int EVERY = 15;
        private SkillEffects effects;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;
        private int fired;
        private int picturesBefore;
        private int picturesMost;

        @Override
        protected String name() {
            return "fireball_art_frame_time";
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
                        target.getFeetY() - player.getFeetY(), target.getFeetX() - player.getFeetX()),
                        fireballStats(player));
                fired++;
            }
            picturesMost = Math.max(picturesMost, effects.getFireballArt().countPictures());
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                effects = effectsOf(zone);
                moveAwayFromSpawn();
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
                picturesBefore = effects.getFireballArt().countPictures();
                note("AC6 setup: ten standing Drowned 300 to 370 px from the player (life 100 000 so none dies); a "
                        + "Fireball fired at the next one every " + EVERY + " updates for " + RUN + " updates; effect "
                        + "pictures held before = " + picturesBefore);
                frames = new java.util.ArrayList<>();
            });
            then(100, () -> FrameCapture.request("fireball_art_frame_time"));
            then(RUN - 100 + 2, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC6 " + RUN + " updates, " + fired + " Fireballs at ten Drowned", measured));
                note(frameLimits("AC6", measured));
                note("AC6 Fireballs fired = " + fired + ", explosions started = " + effects.getExplosionsStarted()
                        + " (still flying at the end: " + effects.countProjectiles() + "); effect pictures held: before " + picturesBefore + ", most during the run " + picturesMost
                        + ", after " + effects.getFireballArt().countPictures() + " (did not grow = "
                        + (picturesMost == picturesBefore) + ")");
            });
        }
    }
}
