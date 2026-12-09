package Exile.ui;

import Engine.Canvas;
import Engine.Config;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The menu Escape opens when no panel is open (G03): a small stone panel in the middle of the
// screen with four of the game's generic buttons stacked under its title, Resume, Options,
// Exit to Character Selection and Exit Game. The world keeps running around it: PoE 1 never
// pauses. It has no close button (the game's menu has none); Escape or Resume closes it.
// "Exit to Character Selection" goes back to the title screen's character list (G05).
public class EscapeMenu extends UiPanel {
    public static final String TITLE = "Menu";
    public static final String RESUME = "Resume";
    public static final String OPTIONS = "Options";
    public static final String CHARACTER_SELECTION = "Exit to Character Selection";
    public static final String EXIT_GAME = "Exit Game";

    private static final int WIDTH = 520;
    // Room between the panel's edges and the buttons, and between two buttons.
    private static final int MARGIN = 50;
    private static final int TOP_GAP = 30;
    private static final int BUTTON_GAP = 16;
    private static final int BOTTOM_GAP = 40;
    private static final int BUTTON_WIDTH = WIDTH - 2 * MARGIN;
    private static final int BUTTONS_TOP = titleBarHeight(WIDTH) + TOP_GAP;
    private static final int HEIGHT = BUTTONS_TOP + 4 * UiButton.buttonHeight() + 3 * BUTTON_GAP + BOTTOM_GAP;

    private final List<UiButton> buttons = new ArrayList<>();
    private final Runnable onOptions;
    private int exitRequests;
    private boolean exitWaiting;
    private boolean characterSelectionWaiting;

    // onOptions: what Options opens once the menu has closed (the key binding screen).
    public EscapeMenu(Runnable onOptions) {
        // Fixed in the middle of the screen, on the stash's plain backing (no slots show through).
        super(TITLE, WIDTH, HEIGHT, (Config.GAME_WIDTH - WIDTH) / 2, (Config.GAME_HEIGHT - HEIGHT) / 2, true, false);
        this.onOptions = onOptions;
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
        int top = BUTTONS_TOP + buttons.size() * (UiButton.buttonHeight() + BUTTON_GAP);
        UiButton button = add(new UiButton(this, MARGIN, top, BUTTON_WIDTH, label, onClick));
        buttons.add(button);
        return button;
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

    // True once after Exit Game was clicked: the game stops.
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

    // Exit Game clicks since the menu was made (test hook).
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

    // The game's menu has no close button.
    @Override
    protected boolean isOverClose(int x, int y) {
        return false;
    }

    @Override
    protected void drawCloseButton(Canvas canvas, int mouseX, int mouseY) {
    }
}
