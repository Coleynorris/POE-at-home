package scenarios;

import Exile.ui.TitleScreen;
import Exile.ui.UiButton;
import Exile.ui.UiList;
import Exile.ui.UiText;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.pressKey;

// Spec 067: the title screen and the creation screen. The run opens on the title screen
// (startsOnTitleScreen) with its own temporary characters folder, given to the game by the
// system property CharacterList.FOLDER_PROPERTY, holding the characters a scenario lists.
public abstract class TitleScript implements CaptureScenario {
    private static final int WAIT_LIMIT = 3600;
    protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1000, 40);
    protected ExileGame game;
    protected final java.nio.file.Path folder;
    // The real home folder's characters before the run (null: no such folder).
    private final java.util.List<String> homeBefore;
    private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
    private final java.util.List<Integer> waits = new java.util.ArrayList<>();
    private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
    private boolean started;
    private int index;
    private int waitLeft;
    private int waited;
    protected int updates;
    protected int updatesInZone = -1;
    protected java.util.List<Double> gathering;

    protected TitleScript(CharacterList.Entry... entries) {
        homeBefore = homeListing();
        try {
            folder = java.nio.file.Files.createTempDirectory("exile-characters-" + name());
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        System.setProperty(CharacterList.FOLDER_PROPERTY, folder.toString());
        CharacterList list = new CharacterList(folder);
        for (CharacterList.Entry entry : entries) {
            list.add(entry);
        }
    }

    @Override
    public boolean startsOnTitleScreen() {
        return true;
    }

    @Override
    public boolean startsWithTestingKit() {
        return false;
    }

    protected abstract String name();

    protected abstract void script();

    @Override
    public void update(ExileGame game, int updatesInZone) {
        this.game = game;
        this.updatesInZone = updatesInZone;
        updates++;
        if (gathering != null && updates > 1) {
            gathering.add(game.getLastFrameMillis());
        }
        if (!started) {
            started = true;
            FrameCapture.allowFrames(9000);
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            note("characters folder (system property " + CharacterList.FOLDER_PROPERTY + "): " + folder
                    + "; the game's list reads " + game.getCharacters().getFolder() + " (same = "
                    + folder.equals(game.getCharacters().getFolder()) + ")");
            script();
        }
        if (waitLeft > 0) {
            waitLeft--;
            return;
        }
        if (index >= actions.size()) {
            game.stop();
            return;
        }
        java.util.function.BooleanSupplier condition = conditions.get(index);
        if (condition != null && !condition.getAsBoolean()) {
            if (++waited < WAIT_LIMIT) {
                return;
            }
            note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
        }
        waited = 0;
        waitLeft = waits.get(index) - 1;
        actions.get(index++).run();
    }

    protected void then(int wait, Runnable step) {
        thenWhen(null, wait, step);
    }

    protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
        actions.add(step);
        waits.add(wait);
        conditions.add(condition);
    }

    protected void note(String text) {
        FrameCapture.note(name() + ": " + text);
    }

    // Steps: a press on a point given when the step runs, let go 2 updates later, then the
    // mouse away.
    protected void clickOn(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            game.getMouse().placeAt(point.x, point.y);
            game.getMouse().setLeftPressed(true);
        });
        then(2, () -> game.getMouse().setLeftPressed(false));
        then(2, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
    }

    protected void clickButton(java.util.function.Supplier<UiButton> button) {
        clickOn(() -> centre(button.get().bounds()));
    }

    // Steps: a key pressed and let go (Escape).
    protected void tap(int key) {
        then(2, () -> pressKey(game, key, true));
        then(2, () -> pressKey(game, key, false));
    }

    // Steps: each character typed, one per update, as the keyboard gives them.
    protected void type(String text) {
        for (char character : text.toCharArray()) {
            then(1, () -> game.getGamePad().type(character));
        }
        then(2, () -> {
        });
    }

    protected static java.awt.Point centre(java.awt.Rectangle box) {
        return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    protected static String box(java.awt.Rectangle box) {
        return box == null ? "none" : "x " + box.x + "-" + (box.x + box.width) + ", y " + box.y + "-"
                + (box.y + box.height);
    }

    protected static boolean onScreen(java.awt.Rectangle box) {
        return box.x >= 0 && box.y >= 0 && box.x + box.width <= Engine.Config.GAME_WIDTH
                && box.y + box.height <= Engine.Config.GAME_HEIGHT;
    }

    protected String scene() {
        Engine.Scene scene = game.getCurrentScene();
        return scene == null ? "none" : scene.getClass().getSimpleName();
    }

    protected String list() {
        java.util.List<String> rows = new java.util.ArrayList<>();
        for (CharacterList.Entry entry : game.getCharacters().getEntries()) {
            rows.add(entry.name() + " (" + entry.characterClass().getDisplayName() + ", level " + entry.level() + ")");
        }
        return rows.toString();
    }

    protected boolean homeUntouched() {
        return java.util.Objects.equals(homeBefore, homeListing());
    }

    private static java.util.List<String> homeListing() {
        java.nio.file.Path home = CharacterList.homeFolder();
        if (!java.nio.file.Files.isDirectory(home)) {
            return null;
        }
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(home)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        } catch (java.io.IOException e) {
            return java.util.List.of("unreadable");
        }
    }

    // The rows, the buttons and their boxes of the title screen, and whether any overlap.
    protected void noteTitle(String label) {
        TitleScreen title = game.getTitleScreen();
        if (title == null) {
            note(label + ": not on the title screen (" + scene() + ")  <-- WRONG");
            return;
        }
        UiList rows = title.getRows();
        java.util.List<java.awt.Rectangle> boxes = new java.util.ArrayList<>();
        java.util.List<String> names = new java.util.ArrayList<>();
        for (int i = 0; i < rows.getLineCount(); i++) {
            java.awt.Rectangle line = rows.lineBounds(i);
            String right = rows.getRightText(i);
            note(String.format(java.util.Locale.ROOT, "%s: row %d \"%s\" | \"%s\", box %s, selected = %b", label, i + 1,
                    rows.getLine(i + 1), right, box(line), rows.getSelected() == i));
            names.add(rows.getLine(i + 1));
            if (right != null) {
                int nameEnd = UiText.width(rows.getLine(i + 1));
                int rightStart = rows.textWidth() - UiText.width(right);
                note(label + ": row " + (i + 1) + " name and level text apart = " + (nameEnd < rightStart)
                        + " (name ends at " + nameEnd + " px, level text starts at " + rightStart + " px)");
            }
            boxes.add(line);
        }
        note(label + ": rows in order " + names + "; selected " + (title.getSelected() == null ? "none"
                : title.getSelected().name()));
        boolean inside = true;
        for (UiButton button : title.getButtons()) {
            note(String.format(java.util.Locale.ROOT, "%s: button \"%s\" (drawn \"%s\"), box %s, enabled = %b, look %s",
                    label, button.getLabel(), button.getShownLabel(), box(button.bounds()), button.isEnabled(),
                    button.getLook()));
            boxes.add(button.bounds());
            inside &= onScreen(button.bounds());
        }
        java.awt.Rectangle panel = new java.awt.Rectangle(title.getListPanel().getLeft(), title.getListPanel().getTop(),
                title.getListPanel().getWidth(), title.getListPanel().getHeight());
        java.awt.Rectangle named = title.selectedNameBox();
        boolean overlap = false;
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = 0; j < i; j++) {
                overlap |= boxes.get(i).intersects(boxes.get(j));
            }
        }
        note(label + ": list panel " + box(panel) + ", on the screen = " + onScreen(panel)
                + "; selected character's name under the sprite " + box(named) + ", clear of the list panel = "
                + (named == null || !named.intersects(panel)) + "; no two rows or buttons overlap = " + !overlap
                + ", all buttons on the screen = " + inside + "; text size " + UiText.TEXT_SIZE + " px (the game's name "
                + "72 px)");
    }
}
