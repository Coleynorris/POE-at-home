package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Npc;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.MARAUDER_IDLE;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.Spec034TownNpcSprites.allRowsHeight;
import static scenarios.Spec034TownNpcSprites.fileBytes;
import static scenarios.Spec034TownNpcSprites.pngSize;

// The capture scenarios of spec 037-sand-spitter-sprites:
// Sprites for the Sand Spitter, the crab-like monster of the Twilight Strand.
public final class Spec037SandSpitterSprites {
    private Spec037SandSpitterSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("sand_spitter_facings", SandSpitterFacings::new);
        registry.register("sand_spitter_in_zone", SandSpitterInZone::new);
    }

    // The Sand Spitter's sheets (spec 037), made from the game's SandSpitter1 model; the
    // clip each comes from (sandspitter1.act) is in the name list below.
    static final String SAND_SPITTER = "poe/sandspitter/sandspitter_";

    static final String[][] SAND_SPITTER_SHEETS = {
            {"idle", "idle (Idle)", "6"},
            {"walk", "run (Run)", "6"},
            {"attack", "attack1 (SpellProjectile)", "8"},
            {"flinch", "flinch (TakeHit)", "3"},
            {"death", "death (Death), first 24 kept frames", "8"},
    };

    static final String DROWNED_WALK = "poe/zombie/zombie_walk1";

    // One Sand Spitter sheet drawn standing in a zone (not a monster: no life, no AI), sorted
    // with the characters by its feet.
    static class SandSpitterFigure extends Engine.StaticActor {
        private ActorSprite sprite;
        private final double feetX;
        private final double feetY;
        // The zone's ambient light, as the zone's monsters are tinted (null: none).
        private final java.awt.Color light;

        SandSpitterFigure(String sheet, double feetX, double feetY, Engine.Facing facing, java.awt.Color light) {
            this.feetX = feetX;
            this.feetY = feetY;
            this.light = light;
            moveTo((int) Math.round(feetX), (int) Math.round(feetY));
            show(sheet, facing);
        }

        // Plays another of the sheets from its first frame.
        void show(String sheet, Engine.Facing facing) {
            sprite = new ActorSprite(SAND_SPITTER + sheet, light);
            sprite.setFacing(facing);
            sprite.reset();
        }

        void update() {
            sprite.update();
        }

        ActorSprite getSprite() {
            return sprite;
        }

        @Override
        public void draw(Engine.Canvas canvas) {
            sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        }

        @Override
        public int getDepth() {
            return (int) Math.round(feetY);
        }
    }

    // Average colour of the mostly opaque pixels of one frame, as "r,g,b" (to show it is
    // textured, not white, grey or black).
    static String averageColour(java.awt.image.BufferedImage image, int x, int y, int width, int height) {
        long r = 0;
        long g = 0;
        long b = 0;
        long count = 0;
        for (int py = y; py < y + height; py++) {
            for (int px = x; px < x + width; px++) {
                int argb = image.getRGB(px, py);
                if ((argb >>> 24) >= 128) {
                    r += (argb >> 16) & 255;
                    g += (argb >> 8) & 255;
                    b += argb & 255;
                    count++;
                }
            }
        }
        return count == 0 ? "none" : (r / count) + "," + (g / count) + "," + (b / count) + " over " + count + " px";
    }

    // AC1-AC3: the first frame of each of the 8 rows of the Sand Spitter's walk sheet side by
    // side at the game's scale (1 px = 1 px) on a dark background, a line at the feet, a
    // Drowned (walk, frame 0, DOWN) at the end for scale; the five sheets' settings.
    static class SandSpitterFacings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int HEADER = 40;
        private static final int TOP_GAP = 30;
        private static final int FOOTER = 40;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(22, 22, 26);
        private static final java.awt.Color GROUND = new java.awt.Color(70, 70, 80);
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            for (String[] sheet : SAND_SPITTER_SHEETS) {
                String path = SAND_SPITTER + sheet[0];
                java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
                int width = ActorSprite.number(settings, "frameWidth");
                int height = ActorSprite.number(settings, "frameHeight");
                int count = ActorSprite.number(settings, "frameCount");
                java.awt.Dimension png = pngSize(path + ".png");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_facings: AC3 %s (%s.png + .properties, clip %s): frameWidth=%d frameHeight=%d "
                                + "frameCount=%d (>= %s: %b) updatesPerFrame=%d looping=%s anchor=(%d, %d); PNG %d x %d "
                                + "(height = 8 x frameHeight: %b, width = frameCount x frameWidth: %b); %.2f MB; plays "
                                + "%.2f s; tallest opaque height in any facing %d px",
                        sheet[0], path, sheet[1], width, height, count, sheet[2], count >= Integer.parseInt(sheet[2]),
                        ActorSprite.number(settings, "updatesPerFrame"), settings.getProperty("looping"),
                        ActorSprite.number(settings, "anchorX"), ActorSprite.number(settings, "anchorY"), png.width,
                        png.height, png.height == 8 * height, png.width == count * width,
                        fileBytes(path + ".png") / (1024.0 * 1024.0),
                        count * ActorSprite.number(settings, "updatesPerFrame") / 60.0, allRowsHeight(path)));
            }

            String walk = SAND_SPITTER + "walk";
            java.util.Properties settings = ActorSprite.loadSettings(walk + ".properties");
            int width = ActorSprite.number(settings, "frameWidth");
            int height = ActorSprite.number(settings, "frameHeight");
            int anchorX = ActorSprite.number(settings, "anchorX");
            int anchorY = ActorSprite.number(settings, "anchorY");
            java.awt.image.BufferedImage walkImage = Engine.ImageLoader.load(walk + ".png");
            Engine.SpriteSheet sheet = new Engine.SpriteSheet(walkImage, width, height);
            java.util.Properties drownedSettings = ActorSprite.loadSettings(DROWNED_WALK + ".properties");
            int drownedWidth = ActorSprite.number(drownedSettings, "frameWidth");
            int drownedHeight = ActorSprite.number(drownedSettings, "frameHeight");
            int drownedAnchorX = ActorSprite.number(drownedSettings, "anchorX");
            int drownedAnchorY = ActorSprite.number(drownedSettings, "anchorY");
            Engine.SpriteSheet drowned = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(DROWNED_WALK + ".png",
                    new java.awt.Rectangle(0, 0, drownedWidth, drownedHeight)), drownedWidth, drownedHeight);

            int facings = Engine.Facing.values().length;
            int aboveFeet = Math.max(anchorY, drownedAnchorY);
            int feetY = HEADER + TOP_GAP + aboveFeet;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage((facings + 1) * CELL_WIDTH,
                    feetY + Math.max(height - anchorY, drownedHeight - drownedAnchorY) + FOOTER,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(16);
            StringBuilder heights = new StringBuilder();
            for (Engine.Facing facing : Engine.Facing.values()) {
                int left = facing.ordinal() * CELL_WIDTH;
                int feetX = left + CELL_WIDTH / 2;
                canvas.drawString(left + 6, 26, facing.name(), java.awt.Color.WHITE);
                canvas.drawRectangle(left + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
                sheet.draw(canvas, 0, facing.ordinal(), feetX - anchorX, feetY - anchorY);
                int[] sides = sheet.getOpaqueSides(0, facing.ordinal(), 128);
                heights.append(heights.length() == 0 ? "" : "; ").append(facing.name()).append(' ')
                        .append(anchorY - sheet.getTopRow(0, facing.ordinal(), 128)).append(" px high, ")
                        .append(sides[1] - sides[0] + 1).append(" px wide, colour ")
                        .append(averageColour(walkImage, 0, facing.ordinal() * height, width, height));
            }
            int left = facings * CELL_WIDTH;
            canvas.drawString(left + 6, 26, "Drowned", java.awt.Color.GRAY);
            canvas.drawRectangle(left + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
            drowned.draw(canvas, 0, 0, left + CELL_WIDTH / 2 - drownedAnchorX, feetY - drownedAnchorY);
            canvas.drawString(6, picture.getHeight() - 14, "Sand Spitter, walk sheet frame 0 in each facing (1:1); "
                    + "grey line = the feet; right: a Drowned (walk, frame 0, DOWN) for scale", java.awt.Color.GRAY);
            graphics.dispose();
            FrameCapture.save("sand_spitter_facings", picture);

            int spitterTallest = allRowsHeight(walk);
            int drownedTallest = allRowsHeight(DROWNED_WALK);
            int drownedFrameZero = drownedAnchorY - drowned.getTopRow(0, 0, 128);
            FrameCapture.note("sand_spitter_facings: AC1 walk frame 0 per facing (opaque: alpha >= 128; colour = "
                    + "average r,g,b of the opaque pixels): " + heights);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "sand_spitter_facings: AC2/AC4 opaque height: Sand Spitter walk tallest frame in any facing %d px, "
                            + "Drowned walk %d px (ratio %.3f, 0.3..1.1: %b); Drowned walk frame 0 DOWN %d px",
                    spitterTallest, drownedTallest, spitterTallest / (double) drownedTallest,
                    spitterTallest >= 0.3 * drownedTallest && spitterTallest <= 1.1 * drownedTallest, drownedFrameZero));
            FrameCapture.note("sand_spitter_facings: shot sand_spitter_facings.png: columns in Facing order (DOWN, "
                    + "DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT), then a Drowned for scale");
        }
    }

    // AC4-AC6 in the Twilight Strand: the player (the Marauder), a standing Drowned and a
    // Sand Spitter (walk, facing the player) in a row; eight Sand Spitters, one per facing,
    // for 300 updates of frame times; then the attack and death sheets played on the row's
    // spitter, their frame indexes logged, and a shot on the death's last frame.
    static class SandSpitterInZone extends CurrencyScript {
        private static final double SPACING = 125;
        private final java.util.List<SandSpitterFigure> ring = new java.util.ArrayList<>();
        private SandSpitterFigure spitter;
        private StandingMonster drowned;
        private java.awt.Color light;
        // Opaque heights of the Marauder's idle, the Drowned's walk and the spitter's walk.
        private int[] heights;
        private java.util.List<Double> measuring;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private int[] sequence;

        @Override
        protected void setUp() {
            panel.close();
            FrameCapture.allowFrames(3000);
            FrameCapture.note("sand_spitter_in_zone: zone " + zone.getInstance().getArea().getName() + " ("
                    + zone.getInstance().getArea().getId() + ")");
            // The five sheets are read off the game thread, as a zone loads its monsters.
            light = zone.getInstance().getMap().getAmbient();
            then(1, () -> {
                watchingLoad = true;
                loader = new Thread(() -> {
                    for (String[] sheet : SAND_SPITTER_SHEETS) {
                        long start = System.nanoTime();
                        ActorSprite.preload(SAND_SPITTER + sheet[0], light);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "sand_spitter_in_zone: AC6 sheet %s read (and tinted with the zone's light, as its "
                                        + "monsters are) on a background thread in %.1f ms",
                                sheet[0], (System.nanoTime() - start) / 1e6));
                    }
                    // Measured here too, so the reads stay off the game thread.
                    heights = new int[]{allRowsHeight(MARAUDER_IDLE), allRowsHeight(DROWNED_WALK),
                            allRowsHeight(SAND_SPITTER + "walk")};
                }, "sand-spitter-sheets");
                loader.start();
            });
            then(120, () -> {
            });
            then(1, () -> {
                try {
                    loader.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                watchingLoad = false;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC6 while the five sheets loaded: %d frames, slowest game frame %.2f ms "
                                + "(under 50: %b); on the game thread a figure only wraps the loaded sheet",
                        framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request("sand_spitter_in_zone");
                int marauder = heights[0];
                int drownedHeight = heights[1];
                int spitterHeight = heights[2];
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC4 opaque heights (feet to the top of the tallest frame in any facing, "
                                + "alpha >= 128): Marauder idle %d px, Drowned walk %d px, Sand Spitter walk %d px = %.3f x "
                                + "the Drowned's (0.3..1.1: %b), %.3f x the Marauder's",
                        marauder, drownedHeight, spitterHeight, spitterHeight / (double) drownedHeight,
                        spitterHeight >= 0.3 * drownedHeight && spitterHeight <= 1.1 * drownedHeight,
                        spitterHeight / (double) marauder));
            });
            then(1, this::placeRing);
            then(1, () -> measuring = new java.util.ArrayList<>());
            then(301, () -> {
            });
            then(1, () -> {
                FrameCapture.request("sand_spitter_eight");
                java.util.List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary("sand_spitter_in_zone: AC6 eight Sand Spitters (one per facing) "
                        + "walking on the spot, a ninth, a Drowned and the Marauder on screen", frames));
                FrameCapture.note(frameLimits("sand_spitter_in_zone: AC6", frames));
            });
            // The ring stays drawn until the shot above is taken.
            then(1, () -> {
                for (SandSpitterFigure figure : ring) {
                    zone.getFigures().remove(figure);
                }
                ring.clear();
            });
            playOnce("attack", false);
            playOnce("death", true);
        }

        // Plays a sheet once on the row's spitter: the frame at the start, the middle and
        // after the end (a few updates later, to show it stays on the last frame).
        private void playOnce(String sheet, boolean shoot) {
            then(1, () -> {
                long start = System.nanoTime();
                spitter.show(sheet, Engine.Facing.LEFT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC6 switching the spitter to the %s sheet on the game thread took %.2f ms "
                                + "(under 50: %b)", sheet, (System.nanoTime() - start) / 1e6,
                        (System.nanoTime() - start) / 1e6 < 50));
                sequence = new int[]{spitter.getSprite().getCurrentFrame(), -1, -1};
            });
            then(1, () -> {
            });
            // From the settings only: the picture is read later, by the background loader.
            java.util.Properties settings = ActorSprite.loadSettings(SAND_SPITTER + sheet + ".properties");
            int duration = ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame");
            then(duration / 2 - 1, () -> {
            });
            then(1, () -> sequence[1] = spitter.getSprite().getCurrentFrame());
            then(duration / 2 + 30, () -> {
            });
            then(1, () -> {
                ActorSprite sprite = spitter.getSprite();
                sequence[2] = sprite.getCurrentFrame();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC5 %s (%d frames x %d updates = %d updates): frame at the start %d, at "
                                + "the middle (update %d) %d, %d updates after the start %d; forward (start < middle < end): "
                                + "%b; ends on its last frame (%d) and stays: %b; finished = %b",
                        sheet, sprite.getFrameCount(), sprite.getUpdatesPerFrame(), sprite.getDuration(), sequence[0],
                        duration / 2, sequence[1], duration + 30, sequence[2],
                        sequence[0] < sequence[1] && sequence[1] < sequence[2], sprite.getFrameCount() - 1,
                        sequence[2] == sprite.getFrameCount() - 1, sprite.isFinished()));
                if (shoot) {
                    FrameCapture.request("sand_spitter_death");
                    FrameCapture.note("sand_spitter_in_zone: shot sand_spitter_death.png: the row's Sand Spitter on the "
                            + "death sheet's last frame (" + sequence[2] + "), next to the Drowned and the Marauder");
                }
            });
        }

        @Override
        protected void everyUpdate() {
            if (watchingLoad) {
                slowestWhileLoading = Math.max(slowestWhileLoading, game.getLastFrameMillis());
                framesWhileLoading++;
            }
            if (measuring != null) {
                measuring.add(game.getLastFrameMillis());
            }
            if (spitter != null) {
                spitter.update();
            }
            for (SandSpitterFigure figure : ring) {
                figure.update();
            }
        }

        // The player stopped facing right; a Drowned and the Sand Spitter to his right on the
        // same line (the spitter about 250 px away), on open ground.
        private void placeRow() {
            double[] place = openRow();
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Engine.Facing.RIGHT);
            drowned = new StandingMonster(place[0] + SPACING, place[1], 7);
            zone.prepare(drowned);
            drowned.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            spitter = new SandSpitterFigure("walk", place[0] + 2 * SPACING, place[1], Engine.Facing.LEFT, light);
            zone.getFigures().add(spitter);
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "sand_spitter_in_zone: player (the Marauder) at (%.0f, %.0f) facing RIGHT; a standing Drowned at "
                            + "(%.0f, %.0f) facing LEFT; the Sand Spitter (walk sheet, facing LEFT, toward the player) at "
                            + "(%.0f, %.0f), %.0f px from the player; all on open ground: %b",
                    player.getFeetX(), player.getFeetY(), drowned.getFeetX(), drowned.getFeetY(), place[0] + 2 * SPACING,
                    place[1], 2 * SPACING, zone.isOpenGround(place[0] + 2 * SPACING, place[1])));
        }

        // Open ground for the row, away from the NPCs (their labels would cover it): the
        // nearest such spot around the player's start.
        private double[] openRow() {
            double x0 = player.getFeetX();
            double y0 = player.getFeetY();
            for (int ring = 0; ring <= 2000; ring += 40) {
                for (int step = 0; step < Math.max(1, ring / 10); step++) {
                    double angle = 2 * Math.PI * step / Math.max(1, ring / 10);
                    double x = x0 + Math.cos(angle) * ring;
                    double y = y0 + Math.sin(angle) * ring;
                    if (rowIsOpen(x, y)) {
                        return new double[]{x, y};
                    }
                }
            }
            throw new IllegalStateException("No open ground for the Sand Spitter row");
        }

        private boolean rowIsOpen(double x, double y) {
            for (Npc npc : zone.getNpcs()) {
                if (Math.hypot(npc.getFeetX() - (x + SPACING), npc.getFeetY() - y) < 450) {
                    return false;
                }
            }
            for (double dx = -40; dx <= 2 * SPACING + 60; dx += 20) {
                for (double dy = -40; dy <= 40; dy += 40) {
                    if (!zone.isOpenGround(x + dx, y + dy)) {
                        return false;
                    }
                }
            }
            return true;
        }

        // Eight more spitters, one per facing, in a ring below the row (all on screen).
        private void placeRing() {
            double centreX = player.getFeetX() + SPACING;
            double centreY = player.getFeetY() + 230;
            for (Engine.Facing facing : Engine.Facing.values()) {
                double angle = Math.PI * 2 * facing.ordinal() / Engine.Facing.values().length;
                SandSpitterFigure figure = new SandSpitterFigure("walk", centreX + Math.cos(angle) * 250,
                        centreY + Math.sin(angle) * 110, facing, light);
                ring.add(figure);
                zone.getFigures().add(figure);
            }
            FrameCapture.note("sand_spitter_in_zone: AC6 eight Sand Spitters placed (one per facing, walk sheet, not "
                    + "moving) around (" + Math.round(centreX) + ", " + Math.round(centreY) + "); figures drawn = "
                    + zone.getFigures().size());
        }
    }
}
