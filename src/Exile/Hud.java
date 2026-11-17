package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// What is drawn over the zone for the player: the game's own bottom frame (statues,
// flask and skill slots) with the life and mana globes.
// The pictures come from PoE's UI files (resources/poe/ui/hud) and are scaled once.
public class Hud {
    private static final String ART = "poe/ui/hud/";
    // Size of the game's UI pictures at 1080p (they are made for 4K-ready screens).
    private static final double SCALE = 0.625;
    // Where the globe sits inside each frame picture (picture pixels): centre and size.
    private static final int LIFE_CENTRE_X = 218;
    private static final int MANA_CENTRE_X = 692;
    private static final int GLOBE_CENTRE_Y = 166;
    private static final int GLOBE_PICTURE_SIZE = 322;
    private static final int TEXT_SIZE = 28;
    private static final Color SHADOW = new Color(0, 0, 0, 170);
    // The flask arches in the left frame picture (picture pixels): centres and top/bottom.
    private static final int[] FLASK_CENTRE_X = {544, 613, 681, 750, 818};
    private static final int FLASK_TOP = 184;
    private static final int FLASK_BOTTOM = 318;
    private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
    private static final int FLASK_KEY_SIZE = 18;
    // The skill slots in the right frame picture: left edges, top and size (picture pixels).
    private static final int[] SKILL_SLOT_X = {102, 184, 268, 350, 435};
    private static final int SKILL_SLOT_Y = 241;
    private static final int SKILL_SLOT_SIZE = 78;
    private static final Color NO_MANA = new Color(20, 30, 90, 150);
    private final java.util.EnumMap<GemType, BufferedImage> skillIcons = new java.util.EnumMap<>(GemType.class);
    // Where the liquid is in the full flask picture (fraction of its height).
    private static final double LIQUID_TOP = 0.335;
    private static final double LIQUID_BOTTOM = 0.915;
    private static final int FLASK_GLOW_WIDTH = 38;
    private static final Color FLASK_GLOW = new Color(255, 230, 150, 200);
    private final java.util.EnumMap<ItemBase, BufferedImage[]> flaskPictures = new java.util.EnumMap<>(ItemBase.class);

    private final BufferedImage leftFrame = load("MainLeft", 1);
    private final BufferedImage rightFrame = load("MainRight", 1);
    private final int globeSize = (int) Math.round(GLOBE_PICTURE_SIZE * SCALE);
    private final BufferedImage[] life = globe("OrbLife");
    private final BufferedImage[] mana = globe("OrbMana");
    private final int frameTop = Config.GAME_HEIGHT - leftFrame.getHeight();
    private final int rightFrameX = Config.GAME_WIDTH - rightFrame.getWidth();

    public void draw(Canvas canvas, Player player) {
        int globeTop = frameTop + (int) Math.round(GLOBE_CENTRE_Y * SCALE) - globeSize / 2;
        drawGlobe(canvas, (int) Math.round(LIFE_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                life, player.getLife(), player.getMaximumLife());
        drawGlobe(canvas, rightFrameX + (int) Math.round(MANA_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                mana, player.getMana(), player.getMaximumMana());
        canvas.drawImage(leftFrame, 0, frameTop);
        canvas.drawImage(rightFrame, rightFrameX, frameTop);
        drawFlasks(canvas, player);
        drawSkillBar(canvas, player);
    }

    // The flasks in the five arches of the left frame: the liquid up to the flask's charges,
    // the glass bottle over it, a glow while it is working, and the key that drinks it.
    private void drawFlasks(Canvas canvas, Player player) {
        canvas.setFontSize(FLASK_KEY_SIZE);
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            int centreX = (int) Math.round(FLASK_CENTRE_X[i] * SCALE);
            int top = frameTop + (int) Math.round(FLASK_TOP * SCALE);
            int bottom = frameTop + (int) Math.round(FLASK_BOTTOM * SCALE);
            Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
            if (flask != null) {
                BufferedImage[] pictures = flaskPictures(flask.getBase());
                int x = centreX - pictures[0].getWidth() / 2;
                int y = bottom - pictures[0].getHeight();
                // The liquid fills only the body of the bottle: charges map onto that part.
                double fraction = (double) flask.getCharges() / flask.getBase().getMaxCharges();
                if (fraction > 0) {
                    int height = pictures[1].getHeight();
                    int from = (int) Math.round(height * (LIQUID_TOP + (1 - fraction) * (LIQUID_BOTTOM - LIQUID_TOP)));
                    canvas.drawImage(pictures[1], new Rectangle(0, from, pictures[1].getWidth(), height - from), x, y + from);
                }
                canvas.drawImage(pictures[0], x, y);
                if (player.isRecovering(flask)) {
                    canvas.drawRectangleOutline(centreX - FLASK_GLOW_WIDTH / 2, top, FLASK_GLOW_WIDTH, bottom - top,
                            2, FLASK_GLOW);
                }
            }
            String key = String.valueOf(i + 1);
            canvas.drawString(centreX - FLASK_GLOW_WIDTH / 2 + 3, bottom - 1, key, SHADOW);
            canvas.drawString(centreX - FLASK_GLOW_WIDTH / 2 + 2, bottom - 2, key, Color.WHITE);
        }
    }

    // The skill bar in the bottom row of the right frame: each slot shows its skill's icon
    // (dimmed when there is not enough mana) and its key.
    private void drawSkillBar(Canvas canvas, Player player) {
        SkillBar bar = player.getSkillBar();
        int size = (int) Math.round(SKILL_SLOT_SIZE * SCALE);
        int y = frameTop + (int) Math.round(SKILL_SLOT_Y * SCALE);
        canvas.setFontSize(FLASK_KEY_SIZE);
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            int x = rightFrameX + (int) Math.round(SKILL_SLOT_X[slot] * SCALE);
            Skill skill = bar.skillIn(slot, player.getSkills());
            if (skill != null) {
                BufferedImage icon = skillIcons.computeIfAbsent(skill.getType(), type -> ImageLoader.scaled(
                        ImageLoader.load("poe/skills/" + type.getPicture() + ".png"), size - 6, size - 6));
                canvas.drawImage(icon, x + 3, y + 3);
                if (player.getMana() < Math.floor(skill.computeStats(player).manaCost)) {
                    canvas.drawRectangle(x + 3, y + 3, size - 6, size - 6, NO_MANA);
                }
            }
            String key = bar.getKeyName(slot);
            canvas.drawString(x + 5, y + size - 4, key, SHADOW);
            canvas.drawString(x + 4, y + size - 5, key, Color.WHITE);
        }
    }

    // The glass bottle and the liquid of a flask (the game draws one over the other), scaled to fit the arches.
    private BufferedImage[] flaskPictures(ItemBase base) {
        return flaskPictures.computeIfAbsent(base, b -> {
            BufferedImage empty = ImageLoader.load("poe/items/" + b.getPicture() + "_empty.png");
            BufferedImage full = ImageLoader.load("poe/items/" + b.getPicture() + "_liquid.png");
            int height = (int) Math.round((FLASK_BOTTOM - FLASK_TOP) * SCALE);
            int width = (int) Math.round(full.getWidth() * (double) height / full.getHeight());
            return new BufferedImage[]{ImageLoader.scaled(empty, width, height), ImageLoader.scaled(full, width, height)};
        });
    }

    // An empty globe, the liquid up to the current level, then the glass highlight.
    private void drawGlobe(Canvas canvas, int x, int y, BufferedImage[] layers, double value, int maximum) {
        canvas.drawImage(layers[0], x, y);
        double fraction = maximum == 0 ? 0 : Math.max(0, Math.min(1, value / maximum));
        int height = (int) Math.round(globeSize * fraction);
        if (height > 0) {
            canvas.drawImage(layers[1], new Rectangle(0, globeSize - height, globeSize, height),
                    x, y + globeSize - height);
        }
        canvas.drawImage(layers[2], x, y);
        canvas.setFontSize(TEXT_SIZE);
        String text = (int) Math.ceil(value) + " / " + maximum;
        drawText(canvas, x + (globeSize - canvas.getTextWidth(text)) / 2, y - 14, text, Color.WHITE);
    }

    private BufferedImage[] globe(String name) {
        return new BufferedImage[]{load(name + "Background", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Content", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Foreground", GLOBE_PICTURE_SIZE / 314.0)};
    }

    // Loads a UI picture at 1080p size; extra: further scaling of this picture.
    private static BufferedImage load(String name, double extra) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE * extra),
                (int) Math.round(image.getHeight() * SCALE * extra));
    }

    private void drawText(Canvas canvas, int x, int y, String text, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
