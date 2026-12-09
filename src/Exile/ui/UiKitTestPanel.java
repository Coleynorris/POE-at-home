package Exile.ui;

import Engine.Config;

import java.util.ArrayList;
import java.util.List;

// A debug panel that shows every part of the UI kit (Y opens and closes it): three buttons,
// a list of 30 numbered lines with its scrollbar, and a wrapped paragraph.
public class UiKitTestPanel extends UiPanel {
    private static final int WIDTH = 900;
    // Room between the panel's edge and its controls, and between two controls.
    private static final int MARGIN = 30;
    private static final int GAP = 22;
    private static final int BUTTON_WIDTH = 240;
    private static final int BUTTON_GAP = 30;
    private static final int LIST_LINES = 30;
    private static final int VISIBLE_LINES = 7;
    private static final String PARAGRAPH = "The tide brings the drowned back to the shore of this cold land, and every "
            + "exile who wakes on the sand must learn to fight before nightfall. This paragraph is here to test the "
            + "text block of the interface kit: it has to wrap at the width it is given, keep whole words together "
            + "and cut a word longer than a line, so later windows can show long stories inside their frame.";

    private static final int BUTTONS_TOP = titleBarHeight(WIDTH) + GAP;
    private static final int LIST_TOP = BUTTONS_TOP + UiButton.buttonHeight() + GAP;
    private static final int LIST_HEIGHT = UiList.heightFor(VISIBLE_LINES);
    private static final int CONTENT_WIDTH = WIDTH - 2 * MARGIN;
    // The paragraph's text box, inside its inset (UiText.INSET_PAD round it).
    private static final int TEXT_LEFT = MARGIN + UiText.INSET_PAD;
    private static final int TEXT_TOP = LIST_TOP + LIST_HEIGHT + GAP + UiText.INSET_PAD;
    private static final int TEXT_WIDTH = CONTENT_WIDTH - 2 * UiText.INSET_PAD;
    private static final int HEIGHT = TEXT_TOP + UiText.wrap(PARAGRAPH, TEXT_WIDTH).size() * UiText.LINE_HEIGHT
            + UiText.INSET_PAD + MARGIN;

    private final UiButton normal;
    private final UiButton hover;
    private final UiButton pressed;
    private final UiList list;
    private final UiText text;
    // Times the "Normal" button's callback ran.
    private int normalCallbacks;

    public UiKitTestPanel() {
        super("Test panel", WIDTH, HEIGHT, (Config.GAME_WIDTH - WIDTH) / 2, (Config.GAME_HEIGHT - HEIGHT) / 2);
        int buttonsLeft = (WIDTH - 3 * BUTTON_WIDTH - 2 * BUTTON_GAP) / 2;
        normal = add(new UiButton(this, buttonsLeft, BUTTONS_TOP, BUTTON_WIDTH, "Normal", () -> normalCallbacks++));
        hover = add(new UiButton(this, buttonsLeft + BUTTON_WIDTH + BUTTON_GAP, BUTTONS_TOP, BUTTON_WIDTH, "Hover", null));
        pressed = add(new UiButton(this, buttonsLeft + 2 * (BUTTON_WIDTH + BUTTON_GAP), BUTTONS_TOP, BUTTON_WIDTH,
                "Pressed", null));
        List<String> lines = new ArrayList<>();
        for (int i = 1; i <= LIST_LINES; i++) {
            lines.add("Line " + i);
        }
        list = add(new UiList(this, MARGIN, LIST_TOP, CONTENT_WIDTH, VISIBLE_LINES, lines));
        text = add(new UiText(this, TEXT_LEFT, TEXT_TOP, TEXT_WIDTH, PARAGRAPH, true));
    }

    public int getNormalCallbacks() {
        return normalCallbacks;
    }

    // A point of empty stone: between the first two buttons.
    public java.awt.Point emptyStonePoint() {
        java.awt.Rectangle first = normal.bounds();
        return new java.awt.Point(first.x + first.width + BUTTON_GAP / 2, first.y + first.height / 2);
    }

    public UiButton getNormalButton() {
        return normal;
    }

    public UiButton getHoverButton() {
        return hover;
    }

    public UiButton getPressedButton() {
        return pressed;
    }

    public UiList getList() {
        return list;
    }

    public UiText getText() {
        return text;
    }

    public static String getParagraph() {
        return PARAGRAPH;
    }
}
