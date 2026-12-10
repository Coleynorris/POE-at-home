package Exile.ui;

import Exile.world.QuestLog;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

// The world panel's quest strip, as the real one at 1080p (spec 121: YouTube LkXlaR_YS_M at
// 1:15): the strip piece (WorldPanelQuestListBackground) with one quest frame per listed quest,
// left to right in the journal's order: WorldPanelQuestFrame for a main quest,
// WorldPanelOptionalQuestFrame for an optional one, the quest's own icon in it (T:quest
// Icon_DDSFile, Art/2DArt/QuestIcons, copied as poe/ui/world/QuestIcon_<quest id>). A completed
// quest's frame and icon are grey, as the frame's completed quests are; the selected quest's
// frame is drawn lighter. A click on a frame selects its quest. Seven frames show at once (as
// on the frame); with more, the wheel moves the row one frame per notch.
// The pictures are made with the strip (when the quest flags change), never on other frames.
public class QuestStrip extends UiControl {
    // The strip is 600 px wide on the frame: 0.634 of the piece's 946; the frames at the same scale.
    public static final double SCALE = 600 / 946.0;
    public static final int WIDTH = scaled(946);
    public static final int HEIGHT = scaled(131);
    public static final int VISIBLE = 7;
    // The first frame's left edge from the strip's (86 - 37 on the frame) and one frame every 75 px.
    private static final int FIRST_X = 50;
    private static final int PITCH = 75;
    private static final int FRAME_WIDTH = scaled(104);
    private static final int FRAME_HEIGHT = scaled(107);
    private static final int FRAME_Y = (HEIGHT - FRAME_HEIGHT) / 2;
    // The icon fills the frame's window: the frame's border is 9 piece pixels.
    private static final int ICON_INSET = scaled(9);
    // The selected frame: its colours times this (the frame's selected one reads lighter).
    private static final float SELECTED_LIGHT = 1.3f;
    private static final String ART = "poe/ui/world/";

    private static BufferedImage strip;
    // Per quest id and look ("a1q1 complete selected"): its framed icon, made once per game.
    private static final Map<String, BufferedImage> framed = new HashMap<>();

    private final List<String> ids = new ArrayList<>();
    private final List<BufferedImage> pictures = new ArrayList<>();
    private final List<BufferedImage> selectedPictures = new ArrayList<>();
    private final IntConsumer onSelect;
    private int selected;
    // Index of the first frame shown.
    private int first;

    // complete: per quest, whether it is done (drawn grey).
    public QuestStrip(UiPanel panel, int x, int y, List<QuestLog.Quest> quests, List<Boolean> complete, int selected,
                      IntConsumer onSelect) {
        super(panel, x, y, WIDTH, HEIGHT);
        loadStrip();
        for (int i = 0; i < quests.size(); i++) {
            QuestLog.Quest quest = quests.get(i);
            ids.add(quest.getId());
            pictures.add(framedIcon(quest, complete.get(i), false));
            selectedPictures.add(framedIcon(quest, complete.get(i), true));
        }
        this.onSelect = onSelect;
        this.selected = selected;
        showSelected();
    }

    private static int scaled(int piecePixels) {
        return (int) Math.round(piecePixels * SCALE);
    }

    @Override
    public String describe() {
        return "quest strip";
    }

    public int getSelected() {
        return selected;
    }

    public int getFirstVisible() {
        return first;
    }

    // The frame of the quest at that place of the list, on the screen now (null: not shown).
    public Rectangle frameBounds(int index) {
        int slot = index - first;
        if (index < 0 || index >= ids.size() || slot < 0 || slot >= VISIBLE) {
            return null;
        }
        return new Rectangle(screenX() + FIRST_X + slot * PITCH, screenY() + FRAME_Y, FRAME_WIDTH, FRAME_HEIGHT);
    }

    // The quest ids, left to right.
    public List<String> getIds() {
        return List.copyOf(ids);
    }

    @Override
    protected void press(int pointX, int pointY) {
        for (int i = first; i < Math.min(ids.size(), first + VISIBLE); i++) {
            if (frameBounds(i).contains(pointX, pointY)) {
                selected = i;
                onSelect.accept(i);
                return;
            }
        }
    }

    @Override
    protected void wheel(int notches) {
        first = Math.max(0, Math.min(Math.max(0, ids.size() - VISIBLE), first + notches));
    }

    // The selected quest's frame in view.
    private void showSelected() {
        if (selected >= first + VISIBLE) {
            first = selected - VISIBLE + 1;
        } else if (selected >= 0 && selected < first) {
            first = selected;
        }
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(strip, screenX(), screenY());
        for (int i = first; i < Math.min(ids.size(), first + VISIBLE); i++) {
            Rectangle frame = frameBounds(i);
            canvas.drawImage(i == selected ? selectedPictures.get(i) : pictures.get(i), frame.x, frame.y);
        }
    }

    private static synchronized void loadStrip() {
        if (strip == null) {
            strip = ImageLoader.scaled(ImageLoader.load(ART + "WorldPanelQuestListBackground.png"), WIDTH, HEIGHT);
            UiPanel.countPicture();
        }
    }

    // The quest's icon in its frame (main or optional), grey when complete, lighter when selected.
    private static synchronized BufferedImage framedIcon(QuestLog.Quest quest, boolean complete, boolean selected) {
        String key = quest.getId() + (complete ? " complete" : "") + (selected ? " selected" : "");
        BufferedImage made = framed.get(key);
        if (made != null) {
            return made;
        }
        BufferedImage picture = ImageLoader.createCompatibleImage(FRAME_WIDTH, FRAME_HEIGHT, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        BufferedImage icon = ImageLoader.load(ART + "QuestIcon_" + quest.getId() + ".png");
        graphics.drawImage(icon, ICON_INSET, ICON_INSET, FRAME_WIDTH - 2 * ICON_INSET, FRAME_HEIGHT - 2 * ICON_INSET,
                null);
        String frame = quest.isOptional() ? "WorldPanelOptionalQuestFrame" : "WorldPanelQuestFrame";
        graphics.drawImage(ImageLoader.load(ART + frame + ".png"), 0, 0, FRAME_WIDTH, FRAME_HEIGHT, null);
        graphics.dispose();
        UiPanel.countPicture();
        made = recoloured(picture, complete, selected ? SELECTED_LIGHT : 1f);
        framed.put(key, made);
        return made;
    }

    // Grey (each pixel's brightness) when complete, and every colour times light.
    private static BufferedImage recoloured(BufferedImage picture, boolean grey, float light) {
        if (!grey && light == 1f) {
            return picture;
        }
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int red = argb >> 16 & 255;
                int green = argb >> 8 & 255;
                int blue = argb & 255;
                if (grey) {
                    int value = (red * 299 + green * 587 + blue * 114) / 1000;
                    red = value;
                    green = value;
                    blue = value;
                }
                red = Math.min(255, Math.round(red * light));
                green = Math.min(255, Math.round(green * light));
                blue = Math.min(255, Math.round(blue * light));
                picture.setRGB(x, y, argb & 0xFF000000 | red << 16 | green << 8 | blue);
            }
        }
        return picture;
    }
}
