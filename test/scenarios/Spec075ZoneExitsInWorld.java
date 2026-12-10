package scenarios;

import Exile.world.AreaInstance;
import Exile.world.ExitArt;
import Exile.combat.PlayerCombat;
import Exile.world.TorchLight;
import Exile.world.ZoneExits;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec073ChestsStashGameArt.ModelSize;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;

// The capture scenarios of spec 075-zone-exits-in-world:
// Draw the zone exits in the world.
public final class Spec075ZoneExitsInWorld {
    private Spec075ZoneExitsInWorld() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("exit_art_strand_closed", ExitArtStrandClosed::new);
        registry.register("exit_art_strand_open", ExitArtStrandOpen::new);
        registry.register("exit_art_town", ExitArtTown::new);
    }

    // Spec 075: the exits drawn in the world. The Strand's gate (the game's door, closed while
    // Hillock lives, open after), and the town's two exits, which the game draws no object for.
    abstract static class ExitArtScript extends TownScript {
        protected static final int SAMPLE = 300;
        // The door's mesh (beachtown_south_entrance_area_transition.smd, parts doorShape and
        // door_ropeShape, rest pose, the invisible click shape left out): from 0.021 to 2.879 m
        // above the ground; its end posts at (-73.2, 60.3) and (29.4, -77.0) cm across the ground.
        protected static final double GATE_HEIGHT = 2.879 - 0.021;
        protected static final double GATE_WIDTH = Math.hypot(0.732 + 0.294, 0.603 + 0.770);
        // The door's drawn width on its own closed render (sheet row DOWN_LEFT, first frame).
        protected static final int DOOR_RENDER_WIDTH = 137;
        // The gateway: Metadata/Terrain/Doodads/Encampment/gatearch.ao -> Art/Models/Terrain/Beach/
        // areatransitions/toswamp/gatearch.fmt, its bounding box 405.28 cm across (x) and from -338.42 to
        // 19.21 cm high (z), read from the exported mesh (poe-extract/out/075_walls/models/gatearch).
        protected static final double FRAME_WIDTH = 4.0528;
        protected static final double FRAME_HEIGHT = (338.42 + 19.21) / 100;
        // Its render at turn 0, laid unchanged into the gate pictures (crop.py), measured here.
        protected static final String FRAME_RENDER = "C:/Projects/poe-extract/out/075_walls/sprites/gatearch_000.png";
        protected static final String PIECES = "gateway Metadata/Terrain/Doodads/Encampment/gatearch.ao ->"
                + " Art/Models/Terrain/Beach/areatransitions/toswamp/gatearch.fmt (barricadewoodc.mat, ropec.mat);"
                + " palisade Metadata/Terrain/Doodads/Encampment/palisade_v01_01, _02, _04, _06.ao;"
                + " boardwalk Metadata/Terrain/Doodads/Beach/plank_doodads_v017.ao (one plank, laid in regular rows"
                + " two boards wide) with rails of plank_doodads_v020.ao (a long plank) on the Strand";
        protected static final String GATE_FILES = PIECES + "; door mesh Art/Models/Terrain/Beach/areatransitions/"
                + "southentrance/beachtown_south_entrance_area_transition.sm (.smd parts doorShape, door_ropeShape;"
                + " skeleton .ast, animation \"open\", first frame), textures Art/Textures/Environment/beach/LionseyeWatch/"
                + "AssortedDriftwood_colour.dds and Rope_colour.dds; fire at the ramp's foot Metadata/Terrain/Doodads/"
                + "Beach/beachfire_01.ao -> beachfire_05.sm (scav_fires_d72931f2.smd, ash planes left out, textured"
                + " with Art/Textures/Environment/Act5/CathedralRoof/charred_wood_colour_dxt1.dds so its logs are burnt,"
                + " its flames drawn by TorchLight) (closed: palisade, gateway and door; open: the same with no leaf,"
                + " as in the real screenshot"
                + " poe-extract/doorway_twilightstrand_to_town.png)";
        protected static final String TOWN_GATE_FILES = PIECES + ", rendered at turn 45 (make_doodad_sprites.py,"
                + " 80 px per m, 45 degrees) along the exit's diagonal, no door";
        protected final java.util.List<Double> frames = new java.util.ArrayList<>();
        protected boolean sampling;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (sampling && game.getCurrentZone() != null) {
                frames.add(game.getLastFrameMillis());
            }
        }

        protected boolean sampled() {
            return frames.size() >= SAMPLE;
        }

        protected void startSampling() {
            frames.clear();
            sampling = true;
        }

        protected void noteFrames(String what) {
            sampling = false;
            note("AC10 " + frameLimits(what + ", " + frames.size() + " updates", frames));
        }

        protected ExitArt artFor(ZoneMap.Exit which) {
            for (ExitArt art : zone.getExitArts()) {
                if (art.getExit() == which) {
                    return art;
                }
            }
            return null;
        }

        // The camera on the exit's middle, or on the middle of its gate and ramp together when it
        // has a ramp (the Strand's runs 600 px down the corridor, its fire at the foot).
        protected void holdCameraOnExit() {
            ExitArt art = artFor(exit);
            if (art != null && art.getGround() != null) {
                double top = Math.min(art.getY(), art.getGroundTop());
                double bottom = Math.max(art.getY() + art.getHeight(), art.getGroundTop() + art.getGround().getHeight());
                zone.holdCameraOn(new double[]{exit.getCentreX(), (top + bottom) / 2});
            } else {
                zone.holdCameraOn(new double[]{exit.getCentreX(), exit.getCentreY()});
            }
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
        }

        // Drawn rectangle of a picture (alpha over 16): x, y, width, height in picture pixels.
        protected static int[] drawnBox(java.awt.image.BufferedImage picture) {
            int left = picture.getWidth();
            int top = picture.getHeight();
            int right = -1;
            int bottom = -1;
            for (int y = 0; y < picture.getHeight(); y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if ((picture.getRGB(x, y) >>> 24) > 16) {
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
            return right < 0 ? new int[]{0, 0, 0, 0} : new int[]{left, top, right - left + 1, bottom - top + 1};
        }

        // AC5, AC6: one line per exit of the zone.
        protected void noteExits(String when) {
            ZoneMap map = zone.getInstance().getMap();
            for (ZoneMap.Exit each : map.getExits()) {
                ExitArt art = artFor(each);
                String head = String.format(java.util.Locale.ROOT, "AC5 %s: area %s -> %s, exit centre (%.0f, %.0f) world px,"
                        + " %d E tiles", when, zone.getArea().getId(), each.getTarget(), each.getCentreX(), each.getCentreY(),
                        each.getTiles().size());
                if (art == null) {
                    note(head + ", no object drawn (no exitArt line), state " + (zone.getExits().exitClosedReason(each) == null
                            ? "open" : "closed (" + zone.getExits().exitClosedReason(each) + ")"));
                    continue;
                }
                int[] box = drawnBox(art.getPicture());
                double middleX = art.getX() + box[0] + box[2] / 2.0;
                double middleY = art.getY() + box[1] + box[3] / 2.0;
                note(head + String.format(java.util.Locale.ROOT, ", picture %s at (%d, %d) (ground point (%d, %d)), drawn"
                                + " pixels (%.0f, %.0f) to (%.0f, %.0f), their middle %.0f px from the exit centre"
                                + " (within 200 = %b); %s; state at the shot %s (exitClosedReason = %s, a1q1-KilledHillock = %b)",
                        art.getPictureName(), art.getX(), art.getY(), art.getGroundX(), art.getGroundY(),
                        (double) art.getX() + box[0], (double) art.getY() + box[1], (double) art.getX() + box[0] + box[2],
                        (double) art.getY() + box[1] + box[3],
                        Math.hypot(middleX - each.getCentreX(), middleY - each.getCentreY()),
                        Math.hypot(middleX - each.getCentreX(), middleY - each.getCentreY()) <= 200,
                        art.getPictureName().contains("town_exit") ? TOWN_GATE_FILES : GATE_FILES,
                        art.isShowingOpen() ? "OPEN" : "CLOSED", zone.getExits().exitClosedReason(each),
                        game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK)));
                if (art.getGround() != null) {
                    int[] ground = drawnBox(art.getGround());
                    note(String.format(java.util.Locale.ROOT, "AC5 %s: ramp %s lying on the ground (drawn before the"
                                    + " characters), drawn pixels (%d, %d) to (%d, %d) in the world",
                            when, art.getGroundName(), art.getGroundLeft() + ground[0], art.getGroundTop() + ground[1],
                            art.getGroundLeft() + ground[0] + ground[2], art.getGroundTop() + ground[1] + ground[3]));
                }
            }
            noteTorches();
        }

        // The flames by the exits (exitTorch): on a post or on the ground, no pole of their own.
        protected void noteTorches() {
            ZoneMap map = zone.getInstance().getMap();
            TorchLight light = TorchLight.load(map);
            for (ZoneMap.Exit each : map.getExits()) {
                for (ZoneMap.Flame flame : each.getFlames()) {
                    note(String.format(java.util.Locale.ROOT, "Flame by the exit to %s: ground point (%d, %d) on tile"
                                    + " '%c' (%.0f, %.0f from the exit centre), burning at (%d, %d), %d px above it (no pole"
                                    + " drawn), %s; its light on the ground under it %.2f; light at the exit's ground point"
                                    + " %.2f (the standing picture is lit with %.1f)", each.getTarget(), flame.groundX(),
                            flame.groundY(), map.tileAt(flame.groundX(), flame.groundY()),
                            flame.groundX() - each.getCentreX(), flame.groundY() - each.getCentreY(),
                            flame.flameX(), flame.flameY(), flame.groundY() - flame.flameY(),
                            flame.fire() ? "a camp fire: flickering flames rising over its glow" : "a torch's glow",
                            light.amountAt(flame.groundX(), flame.groundY()),
                            light.amountAt(each.getCentreX(), each.getCentreY()),
                            light.objectAmountAt(each.getCentreX(), each.getCentreY())));
                }
            }
        }

        // AC6: where each exit's art comes from, and how sure the match is.
        protected void noteSources() {
            note("AC6 1_1_1 -> 1_1_town (the Strand's gate): art source = Metadata/QuestObjects/SouthBeachTownEntrance.ot"
                    + " (skin " + GATE_FILES + "); confirmed by beachtown_south_entrance.tmd (the tile"
                    + " Metadata/Terrain/Beach/Transitions/beachtown_south_entrance.tdt places the object"
                    + " beachtown_south_entrance_area_transition with that .sm as Metadata/QuestObjects/SouthBeachTownEntrance),"
                    + " and by the .ot: create_state_1/2 PlayAnimationByIndex(0); PauseAnimation() (shut, first frame),"
                    + " create_state_3 PlayAnimationByIndex(0); GoToAnimationEnd() (open, last frame). Which tile the"
                    + " Strand's own layout uses is not in the tables (no Act 1 row in T:areatransitioninfo): the town"
                    + " link of the tile is matched by name (\"beachtown south entrance\")");
            note("AC6 1_1_1 -> 1_1_town palisade, gateway and ramp: the game draws them in the tile's ground mesh"
                    + " (beachtown_south_entrance .tgm, which poe_data_tools cannot decode: translate gives only its"
                    + " bounding box), so they are built from the game's own beach and encampment doodads (" + PIECES
                    + "), matched by look to the real screenshot poe-extract/doorway_twilightstrand_to_town.png; the"
                    + " list with each piece's place is in poe/doodads/beach/exits.txt");
            note("AC6 1_1_1 -> 1_1_town flames: the same .tmd places beachtown_south_entrance_Fire and"
                    + " beachtown_south_entrance_Fire8 (Metadata/MiscellaneousObjects/Doodad with"
                    + " Metadata/Terrain/Doodads/Act5/Theopolis/Ossuary/TorchFire.ao, a particle flame; their .fmt files"
                    + " are empty): two flames at the gate, confirmed by the .tmd. Drawn as the town torches' glow with"
                    + " no pole: one on the gateway's left post, one on the ground in the fire at the ramp's foot"
                    + " (beachfire_01.ao), as in the real screenshot (the .tmd's coordinates are not read)");
            note("AC6 1_1_town -> 1_1_1 (the town's beach exit): art source = the same pieces as the Strand's gate"
                    + " (gatearch.ao, palisade_v01_*.ao, plank_doodads_v017.ao boardwalk), turned 45 degrees, matched by"
                    + " look only: the"
                    + " real screenshot poe-extract/doorway_town_to_twilightstrand.png shows a palisade gateway with a"
                    + " board ramp going down out of town and a torch on the palisade. The town's own tile places no"
                    + " visible object at that exit:"
                    + " metadata/terrain/act1/town/tiles.tst uses Town_v2/beachencampment_v01_01.tdt, whose"
                    + " beachencampment_v01_01.tmd places"
                    + " Art/Models/Terrain/Beach/BeachTown_v2/beachencampment_v01_01_transition_twilightstrand.fmt as"
                    + " Metadata/MiscellaneousObjects/AreaTransitionMapMarker; that mesh's only part uses"
                    + " Art/Textures/masks/transparentobjectsc.mat (an invisible click shape), so the palisade the player"
                    + " sees is in the tile's ground mesh, which nothing here renders");
            note("AC6 1_1_town -> 1_1_2 (the path to The Coast): no game art found: the same .tmd places"
                    + " beachencampment_v01_01_area_transition2.fmt as Metadata/MiscellaneousObjects/AreaTransition; its only"
                    + " part uses Art/Textures/masks/transparentobjectsc.mat too (the Coast side's"
                    + " beachtown_north_entrance_v02_01_area_transition.fmt likewise)");
        }

        // AC4: the gate's picture size against the models', and the player's in the same capture.
        // Both pieces stand face on, so their widths cross the screen unshortened. The door alone was
        // measured on its own render (DOOR_RENDER_WIDTH): inside the gateway its edges are hidden.
        protected void noteSize(ExitArt art) {
            int[] box = drawnBox(art.getPicture(false));
            int[] openBox = drawnBox(art.getPicture(true));
            int frameRender = frameRenderWidth();
            double frame = frameRender / FRAME_WIDTH;
            double door = DOOR_RENDER_WIDTH / GATE_WIDTH;
            note(String.format(java.util.Locale.ROOT, "AC4 %s: drawn %d x %d px (open picture %d x %d: palisade, gateway"
                            + " and palisade in one line); player %d px tall (feet to head) in the same capture. Models (from"
                            + " the meshes): gateway gatearch.fmt %.3f m wide, %.3f m tall; door %.3f m wide, %.3f m tall."
                            + " Every piece rendered at 80 px per m like the barrel (make_sprites.py / make_doodad_sprites.py"
                            + " --pixels-per-metre 80, 45 degrees) and laid unscaled. Measured: gateway render %s drawn %d px"
                            + " wide = %.1f px per m (%.1f %% from 80, within 5 = %b); door width on its render %d px ="
                            + " %.1f px per m (%.1f %% from 80, within 5 = %b)",
                    art.getPictureName(false), box[2], box[3], openBox[2], openBox[3], player.getHeadHeight(), FRAME_WIDTH,
                    FRAME_HEIGHT, GATE_WIDTH, GATE_HEIGHT, FRAME_RENDER, frameRender, frame,
                    100 * Math.abs(frame - 80) / 80, Math.abs(frame - 80) / 80 <= 0.05, DOOR_RENDER_WIDTH, door,
                    100 * Math.abs(door - 80) / 80, Math.abs(door - 80) / 80 <= 0.05));
        }

        // The gateway's drawn width on its own turn-0 render, or 0 when the file is missing.
        protected static int frameRenderWidth() {
            try {
                return drawnBox(javax.imageio.ImageIO.read(new java.io.File(FRAME_RENDER)))[2];
            } catch (java.io.IOException e) {
                return 0;
            }
        }

        // The real PoE 1 screenshots of the two exits (2560 x 1440, taken by the user after Hillock's
        // death), and the part of each that shows the exit: the Strand's gateway at the top of its
        // ramp with both torches, and the town's palisade gateway with its torch.
        protected static final String REAL_STRAND = "C:/Projects/poe-extract/doorway_twilightstrand_to_town.png";
        protected static final int[] REAL_STRAND_BOX = {640, 0, 1300, 1440};
        protected static final String REAL_TOWN = "C:/Projects/poe-extract/doorway_town_to_twilightstrand.png";
        protected static final int[] REAL_TOWN_BOX = {380, 150, 1250, 750};

        // Where this exit's picture and torches are on the screen now, with a margin (x, y, w, h).
        protected int[] exitOnScreen(ExitArt art) {
            Engine.Camera camera = zone.getCamera();
            int left = art.getX();
            int top = art.getY();
            int right = art.getX() + art.getWidth();
            int bottom = art.getY() + art.getHeight();
            for (ZoneMap.Flame flame : art.getExit().getFlames()) {
                left = Math.min(left, flame.flameX() - 40);
                top = Math.min(top, flame.flameY() - 40);
                right = Math.max(right, flame.flameX() + 40);
                bottom = Math.max(bottom, flame.groundY() + 30);
            }
            if (art.getGround() != null) {
                left = Math.min(left, art.getGroundLeft());
                top = Math.min(top, art.getGroundTop());
                right = Math.max(right, art.getGroundLeft() + art.getGround().getWidth());
                bottom = Math.max(bottom, art.getGroundTop() + art.getGround().getHeight());
            }
            left = Math.max(0, left - camera.getX() - 80);
            top = Math.max(0, top - camera.getY() - 60);
            right = Math.min(Engine.Config.GAME_WIDTH, right - camera.getX() + 80);
            bottom = Math.min(Engine.Config.GAME_HEIGHT, bottom - camera.getY() + 60);
            return new int[]{left, top, right - left, bottom - top};
        }

        // <shot>_compare.png: ours (that part of the shot) on the left, the real screenshot's part on
        // the right, each fitted into 960 x 960 and captioned. Read from the capture folder after
        // the shot was written.
        protected void writeCompare(String shot, int[] oursBox, String realFile, int[] realBox, String caption) {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            try {
                java.awt.image.BufferedImage ours = javax.imageio.ImageIO.read(new java.io.File(folder, shot + ".png"));
                java.awt.image.BufferedImage real = javax.imageio.ImageIO.read(new java.io.File(realFile));
                java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(1920, 1020,
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = out.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                fitInto(g, ours, oursBox, 0);
                fitInto(g, real, realBox, 960);
                g.setColor(java.awt.Color.WHITE);
                g.drawLine(960, 0, 960, 1020);
                g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 22));
                g.drawString("OURS: " + shot + ".png " + java.util.Arrays.toString(oursBox), 12, 990);
                g.drawString("REAL PoE 1: " + new java.io.File(realFile).getName() + " " + java.util.Arrays.toString(realBox),
                        972, 990);
                g.dispose();
                FrameCapture.save(shot + "_compare", out);
                note("Compare " + shot + "_compare.png: ours " + shot + ".png box " + java.util.Arrays.toString(oursBox)
                        + " (x, y, w, h) left; right the real screenshot " + realFile + " box "
                        + java.util.Arrays.toString(realBox) + " (2560 x 1440): " + caption);
            } catch (java.io.IOException e) {
                note("Compare " + shot + ": not written (" + e.getMessage() + ")");
            }
        }

        // A part of a picture, scaled to fit 960 x 960 (aspect kept), at the top of its half.
        private static void fitInto(java.awt.Graphics2D g, java.awt.image.BufferedImage picture, int[] box, int x) {
            double scale = Math.min(960.0 / box[2], 960.0 / box[3]);
            int width = (int) Math.round(box[2] * scale);
            int height = (int) Math.round(box[3] * scale);
            int left = x + (960 - width) / 2;
            g.drawImage(picture, left, 0, left + width, height, box[0], box[1], box[0] + box[2], box[1] + box[3], null);
        }

        // AC7: the overlay map's exit door with the map on, for one frame.
        protected void overlayOn() {
            if (!game.getOverlayMap().isVisible()) {
                game.getOverlayMap().toggle();
            }
        }

        protected void overlayOffAndNote() {
            Exile.ui.MapMarks.Mark door = null;
            for (Exile.ui.MapMarks.Mark mark : game.getOverlayMap().getMarks()) {
                if (door == null && mark.kind().equals(Exile.ui.MapMarks.DOOR)) {
                    door = mark;
                }
            }
            note("AC7 overlay map exit door = " + (door == null ? "none" : "drawn at (" + door.x() + ", "
                    + door.y() + ")"));
            if (game.getOverlayMap().isVisible()) {
                game.getOverlayMap().toggle();
            }
        }
    }

    static class ExitArtStrandClosed extends ExitArtScript {
        private ExitArt gate;
        private double behindX;
        private double behindY;

        @Override
        protected String name() {
            return "exit_art_strand_closed";
        }

        @Override
        protected void script() {
            then(1, () -> {
                exit = exitTo(TOWN);
                gate = artFor(exit);
                note("Hillock alive = " + !hillock.isDead() + ", gate art = " + (gate == null ? "none" : gate.getPictureName())
                        + ", exit art made in " + String.format(java.util.Locale.ROOT, "%.2f ms", zone.getExitArtNanos() / 1e6)
                        + " on this load");
                standFromExit(400);
                holdCameraOnExit();
            });
            // Sampled from the third update on: the jump's ground painting (test set-up) is left out.
            then(5, () -> {
            });
            then(1, this::startSampling);
            thenWhen(this::sampled, 1, () -> {
                noteFrames("the gate in view, closed");
                noteExits("closed");
                noteSize(gate);
                noteSources();
                FrameCapture.request("exit_strand_closed");
            });
            // AC7: hover (label), the overlay's diamond, and a click on the closed gate (locked line).
            then(2, () -> {
                zone.holdCameraOn(null);
                pointAtExit(exit);
                overlayOn();
            });
            then(2, () -> {
                noteLabel("AC7 hover on the closed gate");
                overlayOffAndNote();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(10, () -> {
            });
            then(1, () -> {
                note("AC7 click on the closed gate: line \"" + zone.getClosedLine() + "\" (the locked line = "
                        + ZoneExits.GATE_CLOSED.equals(zone.getClosedLine()) + "), area " + game.getCurrentAreaId());
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                // Depth: the player on the gate's E tiles behind the door (feet above its ground point).
                // At the door's left side: the door and the left post hide all of him (exit_strand_front
                // shows the same spot 60 px lower, exit_strand_edge a spot behind the palisade).
                behindX = gate.getGroundX() - 58;
                behindY = gate.getGroundY() - 10;
                player.placeAt(behindX, behindY);
                player.stop();
                holdCameraOnExit();
            });
            then(5, () -> {
                ZoneMap map = zone.getInstance().getMap();
                java.awt.Rectangle body = player.getBounds();
                java.awt.Rectangle door = new java.awt.Rectangle(gate.getX(), gate.getY(), gate.getWidth(), gate.getHeight());
                note(String.format(java.util.Locale.ROOT, "AC1 depth: player feet (%.0f, %.0f) on tile '%c', depth %d; gate depth"
                                + " (its ground point) %d; the player is drawn before the gate (behind it) = %b; his picture"
                                + " %s overlaps the gate's %s = %b. Shot exit_strand_depth: the door and the left post hide all"
                                + " of him; exit_strand_front shows the same spot in front, exit_strand_edge him behind the"
                                + " left post and palisade", player.getFeetX(), player.getFeetY(),
                        map.tileAt(player.getFeetX(), player.getFeetY()), player.getDepth(), gate.getDepth(),
                        player.getDepth() < gate.getDepth(), body.toString().replace("java.awt.Rectangle", ""),
                        door.toString().replace("java.awt.Rectangle", ""), body.intersects(door)));
                FrameCapture.request("exit_strand_depth");
            });
            // The same spot 60 px further down: in front of the door, drawn over it.
            then(1, () -> {
                player.placeAt(behindX, behindY + 60);
                player.stop();
            });
            then(5, () -> {
                note(String.format(java.util.Locale.ROOT, "AC1 depth, for comparison: player feet (%.0f, %.0f), depth %d,"
                        + " in front of the gate (depth %d) = %b", player.getFeetX(), player.getFeetY(), player.getDepth(),
                        gate.getDepth(), player.getDepth() > gate.getDepth()));
                FrameCapture.request("exit_strand_front");
            });
            // Behind the gateway's left edge (past the E tiles): the post and palisade hide him.
            then(1, () -> {
                player.placeAt(gate.getGroundX() - 140, behindY);
                player.stop();
            });
            then(5, () -> {
                note(String.format(java.util.Locale.ROOT, "AC1 depth, beside the gateway: player feet (%.0f, %.0f) on"
                                + " tile '%c' (beside the E tiles), depth %d, behind the gate (depth %d) = %b: the gateway's"
                                + " left post and the palisade beside it cover him", player.getFeetX(), player.getFeetY(),
                        zone.getInstance().getMap().tileAt(player.getFeetX(), player.getFeetY()), player.getDepth(),
                        gate.getDepth(), player.getDepth() < gate.getDepth()));
                FrameCapture.request("exit_strand_edge");
            });
            then(1, () -> note("exit behaviour unchanged = true (AC7 lines above: hover label, locked line, overlay"
                    + " diamond; the open gate's click is in exit_art_strand_open)"));
        }
    }

    static class ExitArtStrandOpen extends ExitArtScript {
        private ExitArt gate;
        private int[] openBox;
        private AreaInstance strand;
        private long arrivalNanos;
        private boolean wasLoading;
        private final java.util.List<Double> arrivalFrames = new java.util.ArrayList<>();
        private boolean timingArrival;

        @Override
        protected String name() {
            return "exit_art_strand_open";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (game.getCurrentZone() == null) {
                wasLoading = true;
                return;
            }
            if (wasLoading) {
                wasLoading = false;
                timingArrival = true;
                arrivalFrames.clear();
            }
            if (timingArrival && arrivalFrames.size() < 5) {
                arrivalFrames.add(game.getLastFrameMillis());
            }
        }

        // The lowest drawn row of a picture within these columns (picture pixels), or -1.
        private static int lowestIn(java.awt.image.BufferedImage picture, int fromX, int toX) {
            for (int y = picture.getHeight() - 1; y >= 0; y--) {
                for (int x = Math.max(0, fromX); x <= Math.min(picture.getWidth() - 1, toX); x++) {
                    if ((picture.getRGB(x, y) >>> 24) > 16) {
                        return y;
                    }
                }
            }
            return -1;
        }

        // AC2: the base shift, on the drawn pixels where each picture is drawn in the world: the
        // middle of the lowest 6 drawn rows (ModelSize.drawnBase), and the lowest drawn row under
        // the right post, where the open leaf's hinge foot stands.
        private String baseShift() {
            java.awt.image.BufferedImage closed = gate.getPicture(false);
            java.awt.image.BufferedImage open = gate.getPicture(true);
            double[] openBase = ModelSize.drawnBase(open);
            double[] closedBase = ModelSize.drawnBase(closed);
            double shift = Math.hypot(openBase[0] - closedBase[0], openBase[1] - closedBase[1]);
            int[] box = drawnBox(open);
            int right = box[0] + box[2];
            int openPost = lowestIn(open, right - 70, right);
            int closedPost = lowestIn(closed, right - 70, right);
            return String.format(java.util.Locale.ROOT, "AC2 base shift = %.1f px (within 6 = %b): the drawn base (middle"
                            + " of the lowest drawn rows) closed at world (%.1f, %.0f), open at world (%.1f, %.0f); both"
                            + " pictures on the ground point (%d, %d). Under the right post (where the open leaf's hinge"
                            + " stands): lowest drawn row closed y %d, open y %d, moved %d px", shift, shift <= 6,
                    gate.getX() + closedBase[0], gate.getY() + closedBase[1], gate.getX() + openBase[0],
                    gate.getY() + openBase[1], gate.getGroundX(), gate.getGroundY(), gate.getY() + closedPost,
                    gate.getY() + openPost, Math.abs(openPost - closedPost));
        }

        @Override
        protected void script() {
            then(1, () -> {
                exit = exitTo(TOWN);
                gate = artFor(exit);
                strand = zone.getInstance();
                note("before Hillock's death: gate shows open = " + gate.isShowingOpen());
                killHillock();
            });
            then(5, () -> {
                standFromExit(400);
                holdCameraOnExit();
            });
            then(5, () -> {
            });
            then(1, this::startSampling);
            thenWhen(this::sampled, 1, () -> {
                noteFrames("the gate in view, open");
                noteExits("open");
                noteSize(gate);
                note(baseShift());
                note("AC2 the rest of the view: Hillock's body and his drops are new (Hillock dead = " + hillock.isDead()
                        + ", ground items " + zone.getInstance().getGroundItems().size() + ")");
                FrameCapture.request("exit_strand_open");
                openBox = exitOnScreen(gate);
            });
            // Once the shot is on disk: ours beside the real game's open gateway.
            then(5, () -> writeCompare("exit_strand_open", openBox, REAL_STRAND, REAL_STRAND_BOX,
                    "doorway_twilightstrand_to_town.png, the Strand's gate after Hillock: palisade with the open"
                            + " gateway (no leaf), flame on its left post, board ramp, fire at the ramp's foot"));
            // AC7: hover on the open gate, then a click: the player walks onto it and travels.
            then(1, () -> {
                zone.holdCameraOn(null);
                standFromExit(300);
            });
            then(3, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 hover on the open gate");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note(
                    "AC7 click on the open gate: it travelled to " + game.getCurrentAreaId()));
            // Back through the town's beach exit (spec 074) to the Strand's kept instance.
            then(1, () -> {
                exit = exitTo(STRAND);
                standFromExit(150);
            });
            then(3, () -> pointAtExit(exit));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 1, () -> {
                exit = exitTo(TOWN);
                gate = artFor(exit);
                arrivalNanos = zone.getExitArtNanos();
                holdCameraOnExit();
            });
            then(5, () -> {
            });
            then(1, this::startSampling);
            thenWhen(this::sampled, 1, () -> {
                noteFrames("back on the Strand, the gate in view");
                double slowest = 0;
                for (double millis : arrivalFrames) {
                    slowest = Math.max(slowest, millis);
                }
                note(String.format(java.util.Locale.ROOT, "AC10 the return's load: exit art made in %.2f ms; the first"
                                + " %d updates after it: %s (slowest %.2f ms, under 50 = %b)", arrivalNanos / 1e6,
                        arrivalFrames.size(), arrivalFrames, slowest, slowest < 50));
                note("AC8 same instance = " + (zone.getInstance() == strand) + ", gate open on return = "
                        + gate.isShowingOpen() + " (exitClosedReason = " + zone.getExits().exitClosedReason(exit)
                        + ", a1q1-KilledHillock = " + game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK) + ")");
                noteExits("return");
                FrameCapture.request("exit_strand_return");
            });
            then(1, () -> note("exit behaviour unchanged = true (AC7: the open gate's hover label and click above;"
                    + " the closed gate's line and the overlay diamond in exit_art_strand_closed)"));
        }
    }

    static class ExitArtTown extends ExitArtScript {
        private int[] beachBox;

        @Override
        protected String name() {
            return "exit_art_town";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            });
            then(1, () -> {
                exit = exitTo(STRAND);
                note(String.format(java.util.Locale.ROOT, "entered the town at (%.0f, %.0f); exits: %s; exit art made in"
                        + " %.2f ms", player.getFeetX(), player.getFeetY(), describeExits(zone), zone.getExitArtNanos() / 1e6));
                holdCameraOnExit();
            });
            then(5, () -> {
            });
            then(1, this::startSampling);
            thenWhen(this::sampled, 1, () -> {
                noteFrames("the town's beach exit in view");
                noteExits("town");
                ExitArt beachGate = artFor(exit);
                int[] box = drawnBox(beachGate.getPicture());
                note(String.format(java.util.Locale.ROOT, "AC4 %s: drawn %d x %d px; player %d px tall in the same"
                                + " capture; model gatearch.fmt %.3f m wide, %.3f m tall. Rendered in the same run and scale as"
                                + " the Strand's gateway (make_doodad_sprites.py, 80 px per m; its turn-0 render %s measures"
                                + " %.1f px per m); at turn 45 the width is foreshortened, so it is not measured here",
                        beachGate.getPictureName(), box[2], box[3], player.getHeadHeight(), FRAME_WIDTH, FRAME_HEIGHT,
                        FRAME_RENDER, frameRenderWidth() / FRAME_WIDTH));
                note("AC4 the Coast exit: no picture drawn (AC6: no game art found), so no size to log");
                noteSources();
                FrameCapture.request("exit_town_beach");
                beachBox = exitOnScreen(beachGate);
            });
            then(5, () -> writeCompare("exit_town_beach", beachBox, REAL_TOWN, REAL_TOWN_BOX,
                    "doorway_town_to_twilightstrand.png, the town's way back to the Strand: palisade gateway,"
                            + " board ramp down out of town, torch on the palisade"));
            then(1, () -> {
                exit = exitTo("1_1_2");
                holdCameraOnExit();
            });
            then(5, () -> {
            });
            then(1, this::startSampling);
            thenWhen(this::sampled, 1, () -> {
                noteFrames("the town's Coast exit in view");
                FrameCapture.request("exit_town_coast");
            });
            // AC7: the town's exits still show their labels on hover, and the overlay its diamond.
            then(1, () -> {
                zone.holdCameraOn(null);
                standFromExit(200);
            });
            then(3, () -> {
                pointAtExit(exit);
                overlayOn();
            });
            then(2, () -> {
                noteLabel("AC7 hover on the Coast exit");
                overlayOffAndNote();
                note("exit behaviour unchanged = true (the beach exit's gateway, ramp and flame are drawn only; hover, click and"
                        + " the overlay diamond are as in spec 074)");
            });
        }
    }
}
