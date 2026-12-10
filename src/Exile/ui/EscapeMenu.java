package Exile.ui;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The menu Escape opens when no panel is open (G03), laid out as the real one (spec 120,
// measured on YouTube BAUdr95t3Yo at 1:20, a 720p still read at 1080p): a small dark panel
// with a thin metal frame and curled corners, no title and no close button, the game's generic
// buttons stacked in it, their labels in capitals (clientstrings rows 544-549, EscapeMenu*).
// The real menu has six: Resume Game, Options, Microtransaction Shop, Exit to Log In Screen,
// Exit to Character Selection, Exit Path of Exile; the project has no shop and no log in
// screen, so it shows the other four in the same order. The world keeps running around it:
// PoE 1 never pauses. Escape or Resume Game closes it. "Exit to Character Selection" goes back
// to the title screen's character list (G05).
public class EscapeMenu extends UiPanel {
    // The labels (clientstrings r544 EscapeMenuResume, r545 EscapeMenuOptions, r548
    // EscapeMenuExitToCharacterSelect, r549 EscapeMenuExitToDesktop).
    public static final String RESUME = "Resume Game";
    public static final String OPTIONS = "Options";
    public static final String CHARACTER_SELECTION = "Exit to Character Selection";
    public static final String EXIT_GAME = "Exit Path of Exile";

    // Measured on the frame (1080p): the panel 336 px wide from y 271; the buttons 34 px high
    // and 298 wide, 18 px in from the sides, the first 22 px under the top, one every 41 px
    // (a 7 px gap), 21 px from the last to the bottom.
    public static final int WIDTH = 336;
    public static final int TOP = 271;
    private static final int MARGIN = 18;
    private static final int TOP_GAP = 22;
    private static final int BUTTON_GAP = 7;
    private static final int BOTTOM_GAP = 21;
    private static final int BUTTON_WIDTH = WIDTH - 2 * MARGIN;
    // ButtonGeneric* are 58 piece pixels high: 34 on the screen.
    public static final double BUTTON_SCALE = 34.0 / 58;
    private static final int BUTTON_COUNT = 4;
    private static final int HEIGHT = TOP_GAP + BUTTON_COUNT * UiButton.buttonHeight(BUTTON_SCALE)
            + (BUTTON_COUNT - 1) * BUTTON_GAP + BOTTOM_GAP;
    // The labels: capitals about 9 px high (Dialog's are 0.72 of its size; "RESUME GAME" 97 px
    // wide on the frame), bold for Fontin's heavier strokes, in the frame's tan (its letters'
    // brightest pixel).
    public static final int LABEL_SIZE = 13;
    public static final Color LABEL_TEXT = new Color(227, 185, 139);
    private static final Color LABEL_DISABLED = new Color(120, 116, 108);
    // The frame: the game's LoadingScreenBorder pieces (corners 66 x 66, sides 23 thick) at 0.3,
    // their corner curls 20 px as the frame's; inside, the stash's plain dark backing.
    private static final String BORDER = "poe/ui/common/LoadingScreenBorder";
    public static final double BORDER_SCALE = 0.3;
    private static final String BACKING = "poe/ui/common/StashTabBackingPieceMiddle.png";

    private static BufferedImage background;

    private final List<UiButton> buttons = new ArrayList<>();
    private final Runnable onOptions;
    private int exitRequests;
    private boolean exitWaiting;
    private boolean characterSelectionWaiting;

    // onOptions: what Options opens once the menu has closed (the key binding screen).
    public EscapeMenu(Runnable onOptions) {
        // Fixed, centred across the screen at the frame's height; a click anywhere on it is its own.
        super(WIDTH, HEIGHT, (Config.GAME_WIDTH - WIDTH) / 2, TOP);
        this.onOptions = onOptions;
        backgroundPicture();
        addButton(RESUME, this::close);
        addButton(OPTIONS, () -> {
            close();
            this.onOptions.run();
        });
        addButton(CHARACTER_SELECTION, () -> {
            close();
            characterSelectionWaiting = true;
        });
        addButton(EXIT_GAME, () -> {
            close();
            exitRequests++;
            exitWaiting = true;
        });
    }

    private UiButton addButton(String label, Runnable onClick) {
        int top = TOP_GAP + buttons.size() * (UiButton.buttonHeight(BUTTON_SCALE) + BUTTON_GAP);
        UiButton button = add(new UiButton(this, MARGIN, top, BUTTON_WIDTH, label, onClick,
                new UiButton.Letters(LABEL_SIZE, LABEL_TEXT, LABEL_DISABLED, true, true), BUTTON_SCALE));
        buttons.add(button);
        return button;
    }

    @Override
    public String describe() {
        return "escape menu";
    }

    public void open() {
        if (!isOpen()) {
            toggle();
        }
    }

    // Every update with the mouse: the buttons' looks and their clicks (on release).
    public void update(int mouseX, int mouseY, boolean held) {
        update(mouseX, mouseY, held, 0);
    }

    // True once after Exit Path of Exile was clicked: the game stops.
    public boolean takeExitRequest() {
        boolean waiting = exitWaiting;
        exitWaiting = false;
        return waiting;
    }

    // True once after Exit to Character Selection was clicked: the game goes back to the title screen.
    public boolean takeCharacterSelectionRequest() {
        boolean waiting = characterSelectionWaiting;
        characterSelectionWaiting = false;
        return waiting;
    }

    // Exit clicks since the menu was made (test hook).
    public int getExitRequests() {
        return exitRequests;
    }

    // The buttons from the top down (test hook: labels, boxes, enabled flags).
    public List<UiButton> getButtons() {
        return List.copyOf(buttons);
    }

    public UiButton button(String label) {
        for (UiButton button : buttons) {
            if (button.getLabel().equals(label)) {
                return button;
            }
        }
        throw new IllegalArgumentException("No button " + label);
    }

    public Rectangle bounds() {
        return new Rectangle(left, top, getWidth(), getHeight());
    }

    @Override
    protected void drawUnderControls(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(background, left, top);
    }

    // The dark backing inside the frame pieces (sides repeated, corners on top), made once.
    private static synchronized void backgroundPicture() {
        if (background != null) {
            return;
        }
        BufferedImage picture = ImageLoader.createCompatibleImage(WIDTH, HEIGHT, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        BufferedImage backing = ImageLoader.load(BACKING);
        BufferedImage top = border("Top");
        BufferedImage bottom = border("Bottom");
        BufferedImage leftSide = border("Left");
        BufferedImage rightSide = border("Right");
        int inset = leftSide.getWidth() / 2;
        graphics.drawImage(backing, inset, inset, WIDTH - 2 * inset, HEIGHT - 2 * inset, null);
        for (int x = 0; x < WIDTH; x += top.getWidth()) {
            graphics.drawImage(top, x, 0, null);
            graphics.drawImage(bottom, x, HEIGHT - bottom.getHeight(), null);
        }
        for (int y = 0; y < HEIGHT; y += leftSide.getHeight()) {
            graphics.drawImage(leftSide, 0, y, null);
            graphics.drawImage(rightSide, WIDTH - rightSide.getWidth(), y, null);
        }
        BufferedImage corner = border("TopLeft");
        int size = corner.getWidth();
        graphics.drawImage(corner, 0, 0, null);
        graphics.drawImage(border("TopRight"), WIDTH - size, 0, null);
        graphics.drawImage(border("BottomLeft"), 0, HEIGHT - size, null);
        graphics.drawImage(border("BottomRight"), WIDTH - size, HEIGHT - size, null);
        graphics.dispose();
        UiPanel.countPicture();
        background = picture;
    }

    private static BufferedImage border(String part) {
        return UiPanel.piece(BORDER + part, BORDER_SCALE);
    }
}
