package scenarios;

import Exile.actors.CharacterClass;
import Exile.ui.CharacterCreationScreen;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.ui.UiButton;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// G07 (spec 083): the Witch, the first class played after the Marauder. Each script starts on
// the title screen with an empty characters folder and makes the Witch through the creation
// screen, as a player does.
public abstract class WitchScript extends SaveScript {
    protected static final String STRAND = "1_1_1";
    protected static final java.awt.Point AWAY = new java.awt.Point(1500, 700);
    protected static final String NAME = "Morwen";

    WitchScript() {
        super(true);
    }

    protected CharacterCreationScreen creation() {
        return game.getCreationScreen();
    }

    protected UiButton classButton(CharacterClass characterClass) {
        return creation().getClassButtons().get(CharacterCreationScreen.ORDER.indexOf(characterClass));
    }

    // Steps: Create on the title screen, the name typed, the class clicked, Create.
    protected void createCharacter(String name, CharacterClass characterClass) {
        clickButton(() -> game.getTitleScreen().getCreateButton());
        thenWhen(() -> creation() != null, 2, () -> {
        });
        type(name);
        clickButton(() -> classButton(characterClass));
        clickButton(() -> creation().getCreateButton());
    }

    // The highest opaque pixel of a frame, as px above the sheet's feet line (the figure's height).
    protected static int figureHeight(String sheet, int row, int column) {
        int[] rows = opaqueRows(sheet, row, column);
        return rows == null ? 0 : anchorY(sheet) - rows[0];
    }

    // The lowest opaque pixel of a frame, as px below the feet line (negative: above it).
    protected static int lowestBelowFeet(String sheet, int row, int column) {
        int[] rows = opaqueRows(sheet, row, column);
        return rows == null ? 0 : rows[1] - anchorY(sheet);
    }

    // The tallest figure of a sheet's facing DOWN row, over every frame.
    protected static int tallestFigure(String sheet) {
        int frames = GameFiles.number(GameFiles.readProperties(sheet + ".properties"), "frameCount");
        int tallest = 0;
        for (int frame = 0; frame < frames; frame++) {
            tallest = Math.max(tallest, figureHeight(sheet, 0, frame));
        }
        return tallest;
    }

    protected static int anchorY(String sheet) {
        return GameFiles.number(GameFiles.readProperties(sheet + ".properties"), "anchorY");
    }

    // First and last row of a frame holding an opaque pixel (frame coordinates), or null.
    private static int[] opaqueRows(String sheet, int row, int column) {
        java.util.Properties settings = GameFiles.readProperties(sheet + ".properties");
        int width = GameFiles.number(settings, "frameWidth");
        int height = GameFiles.number(settings, "frameHeight");
        java.awt.image.BufferedImage image = Engine.ImageLoader.load(sheet + ".png");
        int top = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((image.getRGB(column * width + x, row * height + y) >>> 24) > 40) {
                    top = top < 0 ? y : top;
                    bottom = y;
                    break;
                }
            }
        }
        return top < 0 ? null : new int[]{top, bottom};
    }

    protected static String sheetSettings(String sheet) {
        java.util.Properties s = GameFiles.readProperties(sheet + ".properties");
        return sheet + ": frame " + s.getProperty("frameWidth") + " x " + s.getProperty("frameHeight") + ", "
                + s.getProperty("frameCount") + " frames x 8 facings, feet at (" + s.getProperty("anchorX") + ", "
                + s.getProperty("anchorY") + "), " + s.getProperty("updatesPerFrame") + " updates per frame, looping "
                + s.getProperty("looping");
    }

    // One frame of a sheet drawn into a cell of a picture, its feet on a red line, with a label.
    protected static void drawFrame(java.awt.Graphics2D g, String sheet, int row, int column, int x, int y, int cell,
                                    String label) {
        java.util.Properties settings = GameFiles.readProperties(sheet + ".properties");
        int width = GameFiles.number(settings, "frameWidth");
        int height = GameFiles.number(settings, "frameHeight");
        int anchorX = GameFiles.number(settings, "anchorX");
        int anchorY = GameFiles.number(settings, "anchorY");
        java.awt.image.BufferedImage image = Engine.ImageLoader.load(sheet + ".png");
        int feetX = x + cell / 2;
        int feetY = y + cell - 30;
        g.setColor(new java.awt.Color(200, 30, 30));
        g.drawLine(x + 10, feetY, x + cell - 10, feetY);
        g.drawImage(image.getSubimage(column * width, row * height, width, height), feetX - anchorX, feetY - anchorY,
                null);
        g.setColor(java.awt.Color.BLACK);
        g.drawString(label, x + 8, y + cell - 8);
    }

    // "R-R": the socket colours' first letters, "-" between linked sockets.
    protected static String sockets(Item item) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < item.getSockets().size(); i++) {
            text.append(item.getSockets().get(i).getColour().name().charAt(0));
            if (i + 1 < item.getSockets().size()) {
                text.append(item.isLinkedToNext(i) ? "-" : " ");
            }
        }
        return text.toString();
    }

    protected boolean inBag(Item item) {
        for (Inventory.Placed placed : player().getInventory().getItems()) {
            if (placed.item() == item) {
                return true;
            }
        }
        return false;
    }

    protected Skill skillOf(GemType type) {
        for (Skill skill : player().getSkills()) {
            if (skill.getType() == type) {
                return skill;
            }
        }
        return null;
    }

    protected int slotOf(GemType type) {
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            Skill skill = player().getSkillBar().skillIn(slot, player().getSkills());
            if (skill != null && skill.getType() == type) {
                return slot;
            }
        }
        return 0;
    }

    // Open ground at or near a point (rings around it).
    protected double[] openSpot(double x, double y) {
        for (double distance : new double[]{0, 30, 60, 90, 120}) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8;
                double tx = x + Math.cos(angle) * distance;
                double ty = y + Math.sin(angle) * distance;
                if (zone().isOpenGround(tx, ty)) {
                    return new double[]{tx, ty};
                }
            }
        }
        return new double[]{x, y};
    }
}
