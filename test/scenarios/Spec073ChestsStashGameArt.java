package scenarios;

import Exile.actors.CharacterClass;
import Exile.world.Container;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec023ChestsBarrelsRuthless.ContainerScript;
import scenarios.Spec044Stash.StashScript;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 073-chests-stash-game-art:
// Draw the Large Chest and the town stash with the game's own models.
public final class Spec073ChestsStashGameArt {
    private Spec073ChestsStashGameArt() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("chest_art_closed", () -> new ChestArt(false));
        registry.register("chest_art_open", () -> new ChestArt(true));
        registry.register("stash_art", StashArt::new);
    }

    // Spec 073: the sizes of the chests' and the barrel's pictures against their models. Each
    // model's size in metres is its .sm bounding box (PoE units are centimetres): height, and
    // the two sides on the ground. A picture rendered at 80 px per metre from 45 degrees above,
    // the model turned by 45 degrees, is (height + ground depth) x sin 45 metres tall, where
    // the ground depth of a box turned 45 degrees is (long side + short side) x cos 45; the
    // barrel is round: its depth is its width whatever the turn.
    static final class ModelSize {
        // Art/Models/Chests/CopperChests/CopperChestEpic3.sm: -81.97 -50.25 -92.33 .. 81.97 50.25 0.
        static final double CHEST_HEIGHT = 0.9233;
        static final double CHEST_DEPTH = (1.6393 + 1.0051) * Math.sqrt(0.5);
        // Art/Models/Chests/StashChest/Stash.sm: -47.73 -36.15 -74.03 .. 47.73 35.41 -0.09.
        static final double STASH_HEIGHT = 0.7394;
        static final double STASH_DEPTH = (0.9546 + 0.7155) * Math.sqrt(0.5);
        // Art/Models/Chests/Barrels/Barrel1old.sm: -24.03 -24.05 -61.56 .. 24.03 24.03 -0.40.
        static final double BARREL_HEIGHT = 0.6116;
        static final double BARREL_DEPTH = 0.4808;

        // Rows of the picture with something drawn in them (alpha over 16).
        static int drawnHeight(java.awt.image.BufferedImage picture) {
            int top = -1;
            int bottom = -1;
            for (int y = 0; y < picture.getHeight(); y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if ((picture.getRGB(x, y) >>> 24) > 16) {
                        top = top < 0 ? y : top;
                        bottom = y;
                        break;
                    }
                }
            }
            return top < 0 ? 0 : bottom - top + 1;
        }

        // The picture's drawn height against the model's: its height over the model's height in
        // metres, and its pixels per metre of the model's outline on the screen.
        static String compare(String what, String art, double height, double depth) {
            int drawn = drawnHeight(Engine.ImageLoader.load(art));
            double outline = (height + depth) * Math.sqrt(0.5);
            return String.format(java.util.Locale.ROOT, "%s: picture %s drawn %d px tall; model %.3f m tall (.sm bounding box);"
                    + " picture height / model height = %.1f px per m; outline seen from 45 degrees (%.3f m) -> %.1f px per m",
                    what, art, drawn, height, drawn / height, outline, drawn / outline);
        }

        // Where the drawn base of a picture is: the middle of the drawn pixels on its lowest 6
        // drawn rows, and that lowest row (picture pixels).
        static double[] drawnBase(java.awt.image.BufferedImage picture) {
            int bottom = -1;
            for (int y = picture.getHeight() - 1; y >= 0 && bottom < 0; y--) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if ((picture.getRGB(x, y) >>> 24) > 16) {
                        bottom = y;
                        break;
                    }
                }
            }
            double sum = 0;
            int count = 0;
            for (int y = Math.max(0, bottom - 5); y <= bottom; y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if ((picture.getRGB(x, y) >>> 24) > 16) {
                        sum += x;
                        count++;
                    }
                }
            }
            return new double[]{count == 0 ? 0 : sum / count, bottom};
        }

        static double pixelsPerMetre(String art, double height, double depth) {
            return drawnHeight(Engine.ImageLoader.load(art)) / ((height + depth) * Math.sqrt(0.5));
        }

        // The size note (AC4) of a chest picture against the barrel's.
        static String againstBarrel(String what, String art, double height, double depth) {
            double barrel = pixelsPerMetre(BARREL_ART, BARREL_HEIGHT, BARREL_DEPTH);
            double own = pixelsPerMetre(art, height, depth);
            double off = Math.abs(own / barrel - 1) * 100;
            return compare(what, art, height, depth) + "\n    " + compare("barrel", BARREL_ART, BARREL_HEIGHT, BARREL_DEPTH)
                    + String.format(java.util.Locale.ROOT, "\n    %s scale %.1f px per m against the barrel's %.1f: %.1f %% off"
                    + " (within 5 %% = %b); all three rendered by make_sprites.py at --pixels-per-metre 80", what, own, barrel,
                    off, off <= 5);
        }

        static final String BARREL_ART = "poe/doodads/beach/barrel1old_intact.png";
    }

    // Spec 073 AC1, AC2, AC4, AC6-AC8: the Large Chest drawn from the game's model, closed (the
    // player 200 px from it) and, for chest_art_open, after the click with its lids open.
    static class ChestArt extends ContainerScript {
        private final boolean open;
        private Container chest;
        private String before;
        private double beforeX;
        private double beforeY;
        private int openedAt = -1;

        ChestArt(boolean open) {
            this.open = open;
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected String name() {
            return open ? "chest_art_open" : "chest_art_closed";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (chest != null && openedAt < 0 && chest.getState() == Container.State.OPEN) {
                openedAt = updates;
            }
        }

        private String place() {
            return String.format(java.util.Locale.ROOT, "picture at (%d, %d) %d x %d, ground point (%d, %d) = picture pixel"
                            + " (%d, %d), picture bottom y %d", Math.round(chest.getX()), Math.round(chest.getY()),
                    chest.getWidth(), chest.getHeight(), chest.getGroundX(), chest.getGroundY(),
                    chest.getGroundX() - Math.round(chest.getX()), chest.getGroundY() - Math.round(chest.getY()),
                    Math.round(chest.getY()) + chest.getHeight());
        }

        @Override
        protected void script() {
            chest = find(Container.LARGE_CHEST_ID);
            then(1, () -> {
                standNear(chest, 200);
                placeMouse(MOUSE_AWAY);
            });
            then(5, () -> {
                before = place();
                beforeX = chest.getX();
                beforeY = chest.getY();
                FrameCapture.note(name() + ": " + chest.getName() + " (" + chest.getId() + ", T:chests r39), state "
                        + chest.getState() + "; " + distances(chest) + "; player at " + playerPlace() + ", "
                        + player.getHeadHeight() + " px tall (feet to head); " + before);
                FrameCapture.note(name() + ": AC4 " + ModelSize.againstBarrel("Large Chest closed",
                        Container.CHEST_CLOSED_ART, ModelSize.CHEST_HEIGHT, ModelSize.CHEST_DEPTH));
                FrameCapture.note(name() + ": AC6 sources: object Metadata/Chests/CopperChests/CopperChestEpic3.ao ->"
                        + " skin Art/Models/Chests/CopperChests/CopperChestEpic3.sm -> mesh Art/Models/Chests/CopperChests/"
                        + "CopperChest3_epic_c51412e4.smd (part chestShape8), skeleton CopperChestEpic3.ast (animation"
                        + " \"open\"), texture Art/Textures/Environment/interactables/chestepic7_colour.dds (material"
                        + " chestepic7cchest7ns.mat); placeholder drawing removed = true (Container has no chestPicture)");
                if (!open) {
                    FrameCapture.note(name() + ": AC5 reference: YouTube -UEyZdYSrp0 (\"Path Of Exile - Farewell to Large"
                            + " Chests\", 1080p) at 0:01, a closed Large Chest with a character beside it (frame cut:"
                            + " ref_chest_-UEyZdYSrp0_1s_zoom.png; side by side: compare_chest_closed.png); also hlIEFj3Fj8E"
                            + " at 0:05 (gold variant)");
                    FrameCapture.request("chest_art_closed");
                }
            });
            if (!open) {
                measureFrames("300 updates with the Large Chest on the screen");
                then(1, () -> {
                    // The update that makes a chest with a light not used yet (its pictures loaded
                    // and tinted then), and one more with the same light (shared).
                    long start = System.nanoTime();
                    Container.chest(Container.LARGE_CHEST_ID, 0, 0, new java.awt.Color(201, 203, 207),
                            CharacterClass.MARAUDER);
                    double first = (System.nanoTime() - start) / 1e6;
                    start = System.nanoTime();
                    Container.chest(Container.LARGE_CHEST_ID, 0, 0, new java.awt.Color(201, 203, 207),
                            CharacterClass.MARAUDER);
                    double again = (System.nanoTime() - start) / 1e6;
                    FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC8 making a Large Chest with a new zone"
                            + " light (pictures loaded and tinted) took %.2f ms, with the same light again %.2f ms (under"
                            + " 50 = %b)", name(), first, again, first < 50));
                });
                then(1, () -> FrameCapture.note(name() + ": exceptions = " + exceptions));
                return;
            }
            click(() -> onContainer(chest));
            then(1, () -> placeMouse(MOUSE_AWAY));
            thenUntilOpen();
        }

        private void thenUntilOpen() {
            then(90, () -> {
            });
            then(1, () -> {
                String after = place();
                FrameCapture.note(name() + ": AC2 state " + chest.getState() + " (opened by the click path = "
                        + (openedAt >= 0) + ")");
                FrameCapture.note(name() + ": AC2 before: " + before);
                FrameCapture.note(name() + ": AC2 after:  " + after);
                // The drawn base of each picture where it is drawn: closed before the click, open now.
                double[] closedBase = ModelSize.drawnBase(Engine.ImageLoader.load(Container.CHEST_CLOSED_ART));
                double[] openBase = ModelSize.drawnBase(Engine.ImageLoader.load(Container.CHEST_OPEN_ART));
                double closedX = beforeX + closedBase[0];
                double closedY = beforeY + closedBase[1];
                double openX = chest.getX() + openBase[0];
                double openY = chest.getY() + openBase[1];
                double moved = Math.hypot(openX - closedX, openY - closedY);
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 drawn base (middle of the lowest drawn"
                                + " rows, world px): closed (%.1f, %.0f), open (%.1f, %.0f); moved %.1f px (within 4 = %b)",
                        name(), closedX, closedY, openX, openY, moved, moved <= 4));
                StringBuilder ground = new StringBuilder();
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    ground.append(ground.length() == 0 ? "" : ", ").append(String.format(java.util.Locale.ROOT,
                            "\"%s\" at (%.0f, %.0f), %.0f px from the chest's ground point", item.item().getName(), item.x(),
                            item.y(), Math.hypot(item.x() - chest.getGroundX(), item.y() - chest.getGroundY())));
                }
                FrameCapture.note(name() + ": AC2 on the ground: " + ground);
                // The size check is the closed picture's (the model's bounding box is the closed
                // chest): open, the two lids stand up above it.
                FrameCapture.note(name() + ": AC4 open picture " + Container.CHEST_OPEN_ART + " drawn "
                        + ModelSize.drawnHeight(Engine.ImageLoader.load(Container.CHEST_OPEN_ART)) + " px tall, closed "
                        + ModelSize.drawnHeight(Engine.ImageLoader.load(Container.CHEST_CLOSED_ART)) + " px: the lids"
                        + " raised by the \"open\" animation add the difference; same render scale (one sprite sheet)");
                FrameCapture.note(name() + ": AC5 reference: YouTube -UEyZdYSrp0 at 0:09, the same Large Chest open"
                        + " (frame cut: ref_chest_open_-UEyZdYSrp0_9s_zoom.png; side by side: compare_chest_open.png). The"
                        + " loot labels hide most of it; between them the upper-right end lid stands upright and the dark"
                        + " inside shows, as in ours. The lid pose itself is the last frame of the game's own \"open\""
                        + " animation (CopperChestEpic3.ast)");
                FrameCapture.request("chest_art_open");
            });
            click(() -> onContainer(chest));
            then(30, () -> placeMouse(MOUSE_AWAY));
            then(1, () -> {
                long gems = zone.getInstance().getGroundItems().stream()
                        .filter(g -> g.item().getBase().getGem() == GemType.RUTHLESS).count();
                FrameCapture.note(name() + ": AC7 clicked the open chest again: clickable = " + chest.isClickable()
                        + ", items dropped = " + chest.getItemsDropped() + ", Ruthless Support on the ground = " + gems
                        + " -> chest opened twice = " + (chest.getItemsDropped() == 1 && gems == 1 ? "no second drop"
                        : "SECOND DROP  <-- WRONG"));
                FrameCapture.note(name() + ": exceptions = " + exceptions);
            });
        }
    }

    // Spec 073 AC3, AC4, AC6-AC8: the stash in Lioneye's Watch drawn from the game's stash
    // model, with the mouse away and over it; then a click opens its window.
    static class StashArt extends StashScript {
        @Override
        protected String name() {
            return "stash_art";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromChest(170));
            then(5, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(1, () -> {
                double[] mark = mark(zone.getInstance().getMap(), "stash");
                note(String.format(java.util.Locale.ROOT, "AC3 stash at ground (%d, %d), mark stash=%.0f,%.0f; picture at"
                                + " (%d, %d) %d x %d (the Large Chest's pictures are %s and %s, not used); player at %s, %d px"
                                + " tall", chest.getGroundX(), chest.getGroundY(), mark[0], mark[1], Math.round(chest.getX()),
                        Math.round(chest.getY()), chest.getWidth(), chest.getHeight(), Container.CHEST_CLOSED_ART,
                        Container.CHEST_OPEN_ART, "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY())
                                + ")", player.getHeadHeight()));
                note("AC4 " + ModelSize.againstBarrel("Stash", Container.STASH_ART, ModelSize.STASH_HEIGHT,
                        ModelSize.STASH_DEPTH));
                note("AC6 sources: Metadata/MiscellaneousObjects/Stash.ot -> animated object Metadata/Terrain/Doodads/"
                        + "Encampment/chest_v01_01.ao -> skin Art/Models/Chests/StashChest/Stash.sm -> mesh"
                        + " Art/Models/Chests/StashChest/Chests_7514f965.smd (parts base and lid2; the items inside"
                        + " left out), skeleton Chests.ast (animation \"open\", first frame), texture Art/Textures/"
                        + "Environment/encampment/ChestStash_colour_DXT5.dds (material ChestStashc.mat)");
                note("AC3 lit up with the mouse away = " + chest.isLitUp());
                note("AC5 reference: YouTube Vu88XNjYXPQ (\"Path of Exile - Gameplay Walkthrough Part 1 - Act 1\") at"
                        + " 2:30, the stash in Lioneye's Watch with a guard standing beside it (frame cut:"
                        + " ref_stash_Vu88XNjYXPQ_150s_zoom.png; side by side with stash_art.png: compare_stash.png)."
                        + " Size there: the stash about 90 video px tall against the guard's 105 (0.86 of a person);"
                        + " here " + ModelSize.drawnHeight(Engine.ImageLoader.load(Container.STASH_ART)) + " px against the"
                        + " player's " + player.getHeadHeight() + " (" + String.format(java.util.Locale.ROOT, "%.2f",
                        ModelSize.drawnHeight(Engine.ImageLoader.load(Container.STASH_ART)) / (double) player.getHeadHeight())
                        + "); warm torch light on the stash = Container.TORCH_LIGHT");
                FrameCapture.request("stash_art");
            });
            then(2, this::pointAtChest);
            then(1, () -> {
                Container under = zone.containerAt(game.getMouse().getX(), game.getMouse().getY());
                java.awt.Rectangle label = chest.labelBounds();
                note(String.format(java.util.Locale.ROOT, "AC3 hover at (%d, %d): under the mouse \"%s\" (the stash = %b),"
                                + " label \"%s\" at screen (%d, %d) %d x %d, lit up = %b", game.getMouse().getX(),
                        game.getMouse().getY(), under == null ? "none" : under.getName(), under == chest, chest.getName(),
                        zone.getCamera().toScreenX(label.x), zone.getCamera().toScreenY(label.y), label.width,
                        label.height, chest.isLitUp()));
                FrameCapture.request("stash_art_hover");
            });
            then(1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            measureStashFrames();
            clickChest("AC7");
            then(1, () -> note("AC7 the stash window opened on the click = " + panel.isOpen()));
        }

        // 300 updates with the stash on the screen (spec 073 AC8).
        private void measureStashFrames() {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            then(1, () -> gathering = frames);
            then(301, () -> {
            });
            then(1, () -> {
                gathering = null;
                java.util.List<Double> sample = frames.subList(Math.min(1, frames.size()), frames.size());
                note("AC8 " + frameTimeSummary("300 updates with the stash on the screen", sample));
                note("AC8 " + frameLimits("300 updates with the stash on the screen", sample));
            });
        }
    }
}
