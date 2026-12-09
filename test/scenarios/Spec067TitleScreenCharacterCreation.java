package scenarios;

import Exile.actors.CharacterClass;
import Exile.ui.CharacterCreationScreen;
import Exile.actors.ClassTexts;
import Exile.items.EquipmentSlot;
import Exile.ui.EscapeMenu;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.actors.Player;
import Exile.items.StartingKit;
import Exile.ui.TitleScreen;
import Exile.ui.UiButton;
import Exile.ui.UiList;
import Exile.ui.UiPanel;
import Exile.ui.UiText;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 067-title-screen-character-creation:
// Title screen with a character list, and a character creation screen with the seven classes.
public final class Spec067TitleScreenCharacterCreation {
    private Spec067TitleScreenCharacterCreation() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("title_screen_list", TitleScreenList::new);
        registry.register("title_screen_create", TitleScreenCreate::new);
        registry.register("title_screen_flow", TitleScreenFlow::new);
        registry.register("title_screen_frame_time", TitleScreenFrameTime::new);
    }

    // AC1: three Marauders in the list, the mouse on the second row.
    static class TitleScreenList extends TitleScript {
        TitleScreenList() {
            super(new CharacterList.Entry("Karhor", CharacterClass.MARAUDER, 7),
                    new CharacterList.Entry("Dunmoss", CharacterClass.MARAUDER, 3),
                    new CharacterList.Entry("Brannoc", CharacterClass.MARAUDER, 12));
        }

        @Override
        protected String name() {
            return "title_screen_list";
        }

        @Override
        protected void script() {
            then(10, () -> {
                java.awt.Rectangle second = game.getTitleScreen().getRows().lineBounds(1);
                game.getMouse().placeAt(second.x + 60, second.y + second.height / 2);
            });
            then(3, () -> {
                FrameCapture.request("title_screen_list");
                note("scene = " + scene() + "; characters " + list() + "; mouse on the second row at ("
                        + game.getMouse().getX() + ", " + game.getMouse().getY() + "), line under it = "
                        + game.getTitleScreen().getRows().lineAt(game.getMouse().getX(), game.getMouse().getY()));
                noteTitle("AC1");
            });
        }
    }

    // AC2-AC4: the creation screen from a list holding Karhor.
    static class TitleScreenCreate extends TitleScript {
        TitleScreenCreate() {
            super(new CharacterList.Entry("Karhor", CharacterClass.MARAUDER, 7));
        }

        @Override
        protected String name() {
            return "title_screen_create";
        }

        private CharacterCreationScreen creation() {
            return game.getCreationScreen();
        }

        @Override
        protected void script() {
            then(5, () -> note("scene = " + scene() + ", characters " + list()));
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> creation() != null, 2, () -> note("Create pressed: scene = " + scene() + ", picked at the start = "
                    + creation().getPicked().getDisplayName()));
            type("Karhor2");
            then(1, () -> {
                java.awt.Rectangle witch = creation().getClassButtons().get(
                        CharacterCreationScreen.ORDER.indexOf(CharacterClass.WITCH)).bounds();
                game.getMouse().placeAt(witch.x + witch.width / 2, witch.y + witch.height / 2);
            });
            then(10, () -> {
                FrameCapture.request("title_screen_create");
                noteScreen("AC2");
            });
            then(1, this::noteClasses);
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                if (CharacterCreationScreen.isSelectable(each)) {
                    continue;
                }
                clickButton(() -> creation().getClassButtons().get(CharacterCreationScreen.ORDER.indexOf(each)));
                then(1, () -> note("AC3 simulated click on " + each.getDisplayName() + " (greyed): picked after click = "
                        + creation().getPicked().getDisplayName() + ", clicks taken by the entry = "
                        + creation().getClassButtons().get(CharacterCreationScreen.ORDER.indexOf(each)).getClicks()));
            }
            // AC4: each input typed into an emptied field.
            check("empty", "");
            check("too short", "Ab");
            check("already used (Karhor is in the list)", "Karhor");
            check("free", "Karhor2");
            check("24 characters", "Abcdefghijklmnopqrstuvwx");
            check("with a %", "Bad%Name");
            check("a Windows device name (the file could not be written)", "Con");
            check("BackSpace", "Karhor2\b");
        }

        // Steps: the field emptied with BackSpace, the input typed, the result logged.
        private void check(String label, String input) {
            then(1, () -> {
                int length = creation().getNameField().getText().length();
                for (int i = 0; i < length; i++) {
                    game.getGamePad().type('\b');
                }
            });
            then(2, () -> {
            });
            type(input);
            then(1, () -> {
                CharacterCreationScreen screen = creation();
                String message = screen.getMessage();
                note("AC4 " + label + ": typed \"" + input.replace("\b", "<BackSpace>") + "\" (" + input.length()
                        + " keys), field holds \"" + screen.getNameField().getText() + "\" (" + screen.getNameField().getText()
                        .length() + " characters), message " + (message == null ? "none" : "\"" + message + "\" in red")
                        + ", create enabled = " + screen.getCreateButton().isEnabled());
            });
        }

        private void noteScreen(String label) {
            CharacterCreationScreen screen = creation();
            java.util.List<String> entries = new java.util.ArrayList<>();
            for (int i = 0; i < CharacterCreationScreen.ORDER.size(); i++) {
                UiButton button = screen.getClassButtons().get(i);
                entries.add(button.getLabel() + (button.isEnabled() ? "" : " (greyed)") + " " + box(button.bounds()));
            }
            ClassTexts.Text text = ClassTexts.of(screen.getPicked());
            note(label + ": scene = " + scene() + "; class entries in order " + entries);
            note(label + ": picked " + screen.getPicked().getDisplayName() + " (framed in gold), traits \"" + text.traits()
                    + "\", \"" + text.attributes() + "\"; name field \"" + screen.getNameField().getText() + "\"; Create "
                    + "enabled = " + screen.getCreateButton().isEnabled() + ", Back enabled = "
                    + screen.getBackButton().isEnabled() + "; mouse over "
                    + screen.hoveredClass(game.getMouse().getX(), game.getMouse().getY()) + ", hover line \""
                    + CharacterCreationScreen.hoverLine(CharacterClass.WITCH) + "\"");
            UiList description = screen.getDescription();
            note(label + ": description lines in the panel (" + description.getLineCount() + ", shown "
                    + description.getFirstVisible() + "-" + description.getLastVisible() + "): " + description.getLines());
            UiPanel info = screen.getInfoPanel();
            java.awt.Rectangle panel = new java.awt.Rectangle(info.getLeft(), info.getTop(), info.getWidth(), info.getHeight());
            java.awt.Rectangle sprite = screen.spriteBox();
            java.awt.Rectangle field = screen.getNameField().bounds();
            note(label + ": info panel " + box(panel) + " on the screen = " + onScreen(panel) + "; description list "
                    + box(description.bounds()) + " inside the panel = " + panel.contains(description.bounds())
                    + "; sprite " + box(sprite) + " beside the panel (left of it) = " + (sprite.x + sprite.width <= panel.x)
                    + "; name field " + box(field) + " below the panel = " + (field.y >= panel.y + panel.height)
                    + "; Create " + box(screen.getCreateButton().bounds()) + ", Back " + box(screen.getBackButton().bounds())
                    + ", both on the screen = " + (onScreen(screen.getCreateButton().bounds())
                    && onScreen(screen.getBackButton().bounds())) + "; message box " + box(screen.messageBox()));
        }

        // AC3: each class's texts against the table's row (T:characters, read from the dump).
        private void noteClasses() {
            java.util.List<java.util.List<String>> table;
            try {
                table = CsvTable.read("characters");
            } catch (RuntimeException e) {
                // The dump lives on this PC only: say so loudly rather than stop the run.
                note("AC3 the table dump " + CsvTable.FOLDER + "characters.csv can't be read (" + e.getMessage()
                        + "): matches table row not checked  <-- WRONG");
                return;
            }
            int descriptionColumn = table.get(0).indexOf("Description");
            int traitsColumn = table.get(0).indexOf("TraitDescription");
            int nameColumn = table.get(0).indexOf("Name");
            int allMatch = 0;
            for (CharacterClass each : CharacterCreationScreen.ORDER) {
                ClassTexts.Text text = ClassTexts.of(each);
                java.util.List<String> row = table.get(text.tableRow() + 1);
                String joined = String.join(ClassTexts.PARAGRAPH_BREAK, text.paragraphs());
                boolean matches = row.get(nameColumn).equals(each.getDisplayName())
                        && joined.equals(row.get(descriptionColumn).replace("\r\n", "\n"))
                        && text.traits().equals(row.get(traitsColumn));
                allMatch += matches ? 1 : 0;
                note(String.format(java.util.Locale.ROOT, "AC3 class = %s, selectable = %b, traits = \"%s\", str/dex/int = "
                                + "%d/%d/%d (equal to CharacterClass = %b), description length = %d (%d paragraphs), matches "
                                + "table row = %b (T:characters r%d)", each.getDisplayName(),
                        CharacterCreationScreen.isSelectable(each), text.traits(), text.strength(), text.dexterity(),
                        text.intelligence(), ClassTexts.matchesCharacterClass(each), joined.length(),
                        text.paragraphs().size(), matches, text.tableRow()));
            }
            note("AC3 classes matching their table row: " + allMatch + " of 7");
        }
    }

    // AC5-AC7: the whole way through, from an empty list.
    static class TitleScreenFlow extends TitleScript {
        private long monstersBefore;
        private int playerItems;

        TitleScreenFlow() {
            super();
        }

        @Override
        protected String name() {
            return "title_screen_flow";
        }

        // Play loads Exile1's file (S01): the game writes it on its triggers here, in the run's
        // temporary folder.
        @Override
        public boolean savesCharacter() {
            return true;
        }

        private boolean inZone(int updatesAfter) {
            return game.getCurrentZone() != null && updatesInZone >= updatesAfter;
        }

        @Override
        protected void script() {
            then(30, () -> monstersBefore = ZoneScene.getMonsterUpdates());
            then(1, () -> {
                TitleScreen title = game.getTitleScreen();
                FrameCapture.request("title_screen_empty");
                note("AC5 start: scene = " + scene() + ", characters = " + game.getCharacters().size() + ", rows "
                        + title.getRows().getLines() + ", Play enabled = " + title.getPlayButton().isEnabled()
                        + ", Delete enabled = " + title.getDeleteButton().isEnabled() + ", ZoneScene made = "
                        + ZoneScene.getZonesMade() + ", zones alive = " + ZoneScene.getZonesAlive());
                note("AC7 on the title screen for " + updates + " updates: monsters updated = "
                        + (ZoneScene.getMonsterUpdates() - monstersBefore) + ", player made = " + (game.getPlayer() != null));
            });
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> game.getCreationScreen() != null, 2, () -> note("AC5 Create pressed: scene = " + scene()));
            type("Exile1");
            clickButton(() -> game.getCreationScreen().getCreateButton());
            thenWhen(() -> inZone(20), 1, () -> {
                Player player = game.getPlayer();
                note("AC5 Exile1 typed and Create pressed: scene = " + scene() + ", player name = " + player.getName()
                        + ", player class = " + player.getCharacterClass().getDisplayName() + ", level " + player.getLevel()
                        + ", list = " + list() + ", the area is " + game.getCurrentZone().getArea().getName() + " ("
                        + game.getCurrentAreaId() + ")");
                java.nio.file.Path file = game.getCharacters().fileOf("Exile1");
                String json = "";
                try {
                    json = java.nio.file.Files.readString(file);
                } catch (java.io.IOException e) {
                    json = "unreadable: " + e.getMessage();
                }
                java.util.List<String> keys = CharacterList.keysOf(json);
                note("AC6 list file " + file + ": file exists = " + java.nio.file.Files.exists(file) + ", keys " + keys
                        + " (exactly name, class, level = " + keys.equals(java.util.List.of("name", "class", "level"))
                        + "), content " + json.replace("\n", " ").replace("\r", ""));
                note("AC6 written in the folder of the capture property = " + file.getParent().equals(folder)
                        + " (" + folder + "); real home folder " + CharacterList.homeFolder() + ": home folder untouched = "
                        + homeUntouched());
                // A level gained in the game, so the list shows the level it was left at.
                player.gainLevel();
                player.gainLevel();
                note("two levels gained in the game (test key N): level " + player.getLevel());
            });
            tap(java.awt.event.KeyEvent.VK_ESCAPE);
            then(3, () -> {
                UiButton button = game.getCurrentZone().getEscapeMenu().button(EscapeMenu.CHARACTER_SELECTION);
                note("AC5/AC7 Escape menu open = " + game.getCurrentZone().getEscapeMenu().isOpen() + "; \""
                        + EscapeMenu.CHARACTER_SELECTION + "\" button enabled = " + button.isEnabled()
                        + " (disabled before this item)");
            });
            clickButton(() -> game.getCurrentZone().getEscapeMenu().button(EscapeMenu.CHARACTER_SELECTION));
            thenWhen(() -> game.getTitleScreen() != null, 1, () -> monstersBefore = ZoneScene.getMonsterUpdates());
            then(20, () -> {
                TitleScreen title = game.getTitleScreen();
                FrameCapture.request("title_screen_back");
                note("AC5 after Exit to Character Selection: scene = " + scene() + ", zones alive = "
                        + ZoneScene.getZonesAlive() + ", player kept = " + (game.getPlayer() != null) + ", list still "
                        + "holds Exile1 = " + game.getCharacters().isUsed("Exile1") + ", list = " + list()
                        + ", selected " + (title.getSelected() == null ? "none" : title.getSelected().name())
                        + ", row text \"" + title.getRows().getLine(1) + "\" | \"" + title.getRows().getRightText(0) + "\"");
                note("AC7 title screen for 20 updates after the zone: monsters updated = "
                        + (ZoneScene.getMonsterUpdates() - monstersBefore));
                noteTitle("AC5 back");
            });
            clickButton(() -> game.getTitleScreen().getPlayButton());
            thenWhen(() -> inZone(20), 1, () -> {
                Player player = game.getPlayer();
                Player fresh = new Player(CharacterClass.MARAUDER, 0, 0);
                StartingKit.give(fresh);
                String items = carried(player);
                String kit = carried(fresh);
                playerItems = player.getInventory().getItems().size();
                note("AC5 Play with Exile1 selected: scene = " + scene() + ", player name = " + player.getName()
                        + ", class = " + player.getCharacterClass().getDisplayName() + ", level " + player.getLevel()
                        + " (loaded from its file, S01: saved in the Strand before any town, so no Visited-1_town flag"
                        + " and it loads into the Strand with the starting kit it had), inventory items " + playerItems
                        + ": " + items + "; the starting kit's: " + kit + "; equal = " + items.equals(kit) + "; area "
                        + game.getCurrentZone().getArea().getName() + "; load dropped " + game.getLastLoaded().dropped());
            });
            tap(java.awt.event.KeyEvent.VK_ESCAPE);
            clickButton(() -> game.getCurrentZone().getEscapeMenu().button(EscapeMenu.CHARACTER_SELECTION));
            thenWhen(() -> game.getTitleScreen() != null, 5, () -> note("back on the title screen after the loaded"
                    + " game: scene = " + scene() + ", list = " + list() + "; level 3 kept (the saved level, loaded and"
                    + " saved again) = " + (game.getCharacters().find("Exile1").level() == 3)));
            clickButton(() -> game.getTitleScreen().getDeleteButton());
            then(2, () -> {
                TitleScreen title = game.getTitleScreen();
                FrameCapture.request("title_screen_delete");
                note("AC5 Delete pressed: question \"" + title.getQuestion() + "\", Yes " + box(title.getYesButton().bounds())
                        + ", No " + box(title.getNoButton().bounds()));
            });
            // Enter while the question shows does nothing (only a click on Yes deletes).
            then(1, () -> game.getGamePad().type('\n'));
            then(2, () -> note("Enter pressed on the question: question still showing = "
                    + (game.getTitleScreen().getQuestion() != null) + ", list size = " + game.getCharacters().size()));
            clickButton(() -> game.getTitleScreen().getNoButton());
            then(1, () -> note("AC5 Delete then No: question showing = " + (game.getTitleScreen().getQuestion() != null)
                    + ", list size = " + game.getCharacters().size() + " " + list()));
            clickButton(() -> game.getTitleScreen().getDeleteButton());
            clickButton(() -> game.getTitleScreen().getYesButton());
            then(1, () -> {
                TitleScreen title = game.getTitleScreen();
                note("AC5 Delete then Yes: list size = " + game.getCharacters().size() + ", file exists = "
                        + java.nio.file.Files.exists(game.getCharacters().fileOf("Exile1")) + ", rows "
                        + title.getRows().getLines() + ", Play enabled = " + title.getPlayButton().isEnabled());
                note("AC6 at the end: home folder untouched = " + homeUntouched());
            });
        }

        // The flasks worn and the bag's items with their stack sizes.
        private static String carried(Player player) {
            java.util.List<String> items = new java.util.ArrayList<>();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                Item item = player.getEquipment().get(slot);
                if (item != null) {
                    items.add(slot + " " + item.getName());
                }
            }
            for (Inventory.Placed placed : player.getInventory().getItems()) {
                items.add("bag " + placed.item().getName() + " x" + placed.item().getStackSize());
            }
            return items.toString();
        }
    }

    // AC8: 300 updates on the title screen with the mouse moving over the rows, then 300 on the
    // creation screen typing a name.
    static class TitleScreenFrameTime extends TitleScript {
        private static final int SAMPLE = 300;
        private static final int WARM_UP = 60;
        private final java.util.List<Double> titleFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> creationFrames = new java.util.ArrayList<>();
        private long collectorStart;

        // Milliseconds the garbage collectors have run since the game started.
        private static long collectorMillis() {
            long total = 0;
            for (java.lang.management.GarbageCollectorMXBean collector
                    : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
                total += Math.max(0, collector.getCollectionTime());
            }
            return total;
        }

        TitleScreenFrameTime() {
            super(new CharacterList.Entry("Karhor", CharacterClass.MARAUDER, 7),
                    new CharacterList.Entry("Dunmoss", CharacterClass.MARAUDER, 3),
                    new CharacterList.Entry("Brannoc", CharacterClass.MARAUDER, 12));
        }

        @Override
        protected String name() {
            return "title_screen_frame_time";
        }

        @Override
        protected void script() {
            // A warm-up first: the same motion for one second, not measured (the first frames
            // of a hover pay for the code being compiled), then the sample.
            for (int i = -WARM_UP; i < SAMPLE; i++) {
                int step = i + WARM_UP;
                boolean start = i == 0;
                then(1, () -> {
                    if (start) {
                        gathering = titleFrames;
                        collectorStart = collectorMillis();
                    }
                    // Down and up the three rows, a few pixels a frame.
                    java.awt.Rectangle first = game.getTitleScreen().getRows().lineBounds(0);
                    int span = 3 * UiText.LINE_HEIGHT;
                    int offset = (step * 3) % (2 * span);
                    int y = first.y + (offset < span ? offset : 2 * span - offset);
                    game.getMouse().placeAt(first.x + 80 + step % 200, y);
                });
            }
            then(1, () -> {
                gathering = null;
                note("on the title screen with " + game.getCharacters().size() + " characters, the mouse moving over the rows");
                note(frameTimeSummary("AC8 title screen", titleFrames));
                note(frameLimits("AC8 title screen", titleFrames));
                note("AC8 title screen slowest frame: number " + (titleFrames.indexOf(java.util.Collections.max(titleFrames)) + 1)
                        + " of " + titleFrames.size() + "; garbage collector time during the sample "
                        + (collectorMillis() - collectorStart) + " ms");
                FrameCapture.request("title_screen_frame_time");
            });
            clickButton(() -> game.getTitleScreen().getCreateButton());
            thenWhen(() -> game.getCreationScreen() != null, 5, () -> {
            });
            String name = "Brannoc the Second";
            for (int i = -WARM_UP; i < SAMPLE; i++) {
                int step = i + WARM_UP;
                boolean start = i == 0;
                then(1, () -> {
                    if (start) {
                        gathering = creationFrames;
                    }
                    // A key every 6 updates: the name typed, then rubbed out, again and again.
                    if (step % 6 == 0) {
                        int at = (step / 6) % (2 * name.length());
                        game.getGamePad().type(at < name.length() ? name.charAt(at) : '\b');
                    }
                });
            }
            then(1, () -> {
                gathering = null;
                note("on the creation screen typing \"" + name + "\" and rubbing it out (field now \""
                        + game.getCreationScreen().getNameField().getText() + "\")");
                note(frameTimeSummary("AC8 creation screen", creationFrames));
                note(frameLimits("AC8 creation screen", creationFrames));
                note("AC8 creation screen slowest frame: number " + (creationFrames.indexOf(
                        java.util.Collections.max(creationFrames)) + 1) + " of " + creationFrames.size());
                FrameCapture.request("title_screen_frame_time_create");
            });
        }
    }

    // Test only: a table dumped as CSV by an older poe_data_tools (characters.csv), read straight
    // from the extraction folder; quoted fields may hold commas and line breaks.
    static final class CsvTable {
        private static final String FOLDER = "C:/Projects/poe-extract/out/tables/data/";

        private CsvTable() {
        }

        // The rows, the header first.
        static java.util.List<java.util.List<String>> read(String table) {
            String text;
            try {
                text = java.nio.file.Files.readString(java.nio.file.Path.of(FOLDER + table + ".csv"));
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to read table " + table, e);
            }
            java.util.List<java.util.List<String>> rows = new java.util.ArrayList<>();
            java.util.List<String> row = new java.util.ArrayList<>();
            StringBuilder field = new StringBuilder();
            boolean quoted = false;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (quoted) {
                    if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else if (c == '"') {
                        quoted = false;
                    } else {
                        field.append(c);
                    }
                } else if (c == '"') {
                    quoted = true;
                } else if (c == ',') {
                    row.add(field.toString());
                    field.setLength(0);
                } else if (c == '\n' || c == '\r') {
                    if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                        i++;
                    }
                    row.add(field.toString());
                    field.setLength(0);
                    rows.add(row);
                    row = new java.util.ArrayList<>();
                } else {
                    field.append(c);
                }
            }
            if (!field.isEmpty() || !row.isEmpty()) {
                row.add(field.toString());
                rows.add(row);
            }
            return rows;
        }
    }
}
