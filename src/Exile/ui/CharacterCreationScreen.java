package Exile.ui;

import Exile.actors.CharacterClass;
import Exile.CharacterList;
import Exile.actors.ClassTexts;
import Exile.ExileGamePad;
import Engine.Canvas;
import Engine.Config;
import Engine.MouseController;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The creation screen (G05): the seven classes in a row in the order of the game's screen
// (Marauder, Ranger, Witch, Duelist, Templar, Shadow, Scion), the picked one framed in gold. Only
// the classes whose sprite sheets exist can be picked (OD11, isSelectable): the others are greyed
// and a click on them does nothing, but the mouse over one still shows its traits and attributes
// on the line under the row. The picked class's panel shows its name in large gold letters, its
// trait line, its start Strength / Dexterity / Intelligence and the judge's farewell
// (T:characters Description), with the class's own idle sprite beside it. The name field takes letters, digits, apostrophes, hyphens and
// spaces, 3 to 23 of them (reference F6); a name that is empty, too short or already in the list
// shows a red message and Create stays greyed. Create (or Enter) starts the game; Back (or
// Escape) goes back to the list.
public class CharacterCreationScreen extends MenuScreen {
    public static final String CREATE = "Create";
    public static final String BACK = "Back";
    public static final String EMPTY_NAME = "Enter a name for your character.";
    public static final String SHORT_NAME = "The name must be " + CharacterList.SHORTEST_NAME + " to "
            + CharacterList.LONGEST_NAME + " characters long.";
    public static final String USED_NAME = "That name is already used by one of your characters.";
    public static final String SPACE_NAME = "The name can't start or end with a space.";
    public static final String RESERVED_NAME = "That name is reserved: choose another.";
    // Windows device names: no file can have them as its name.
    private static final java.util.Set<String> RESERVED_NAMES = java.util.Set.of("CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");
    // The order of the classes on the game's creation screen (reference F4).
    public static final List<CharacterClass> ORDER = List.of(CharacterClass.MARAUDER, CharacterClass.RANGER,
            CharacterClass.WITCH, CharacterClass.DUELIST, CharacterClass.TEMPLAR, CharacterClass.SHADOW,
            CharacterClass.SCION);

    private static final int HEADING_BASELINE = 64;
    private static final int HEADING_SIZE = 44;
    private static final int CLASS_WIDTH = 230;
    private static final int CLASS_GAP = 16;
    private static final int ROW_TOP = 90;
    private static final int ROW_LEFT = (Config.GAME_WIDTH - 7 * CLASS_WIDTH - 6 * CLASS_GAP) / 2;
    private static final int HOVER_BASELINE = ROW_TOP + UiButton.buttonHeight() + 36;
    private static final int INFO_LEFT = 640;
    private static final int INFO_TOP = 196;
    private static final int INFO_WIDTH = 1000;
    private static final int MARGIN = 40;
    private static final int BAR = UiPanel.titleBarHeight(INFO_WIDTH);
    private static final int NAME_SIZE = 40;
    private static final int NAME_BASELINE = BAR + 20 + NAME_SIZE;
    private static final int TRAITS_BASELINE = NAME_BASELINE + 44;
    private static final int ATTRIBUTES_BASELINE = TRAITS_BASELINE + 38;
    private static final int TEXT_TOP = ATTRIBUTES_BASELINE + 26;
    private static final int TEXT_WIDTH = INFO_WIDTH - 2 * MARGIN;
    private static final int FIELD_WIDTH = 520;
    private static final int FIELD_HEIGHT = 52;
    // The field and its message sit under the middle of the class panel.
    private static final int FIELD_CENTRE_X = INFO_LEFT + INFO_WIDTH / 2;
    private static final int CORNER_BUTTON_WIDTH = 300;
    private static final int CORNER_MARGIN = 60;
    private static final int CORNER_TOP = Config.GAME_HEIGHT - CORNER_MARGIN - UiButton.buttonHeight();
    private static final int SPRITE_CENTRE_X = INFO_LEFT / 2;
    private static final int SPRITE_SCALE = 2;
    private static final int POOL_RADIUS = 220;
    private static final Color PICKED_RIM = new Color(255, 214, 150);
    private static final Color LOCKED_TEXT = new Color(150, 146, 138);
    private static final Color ERROR_TEXT = new Color(220, 60, 50);
    private static final Color LABEL_TEXT = UiText.TEXT;

    private final CharacterList characters;
    private final List<UiButton> classButtons = new ArrayList<>();
    private final UiPanel info;
    private final UiTextField nameField;
    private final UiButton create;
    private final UiButton back;
    private final int fieldTop;
    private final int spriteFeetY;
    private UiList description;
    private CharacterClass picked = CharacterClass.MARAUDER;
    private String message;
    private CharacterList.Entry created;
    private boolean backRequest;

    public CharacterCreationScreen(CharacterList characters, MouseController mouse, ExileGamePad gamePad) {
        super(mouse, gamePad);
        this.characters = characters;
        TitleScreen.prepare(SPRITE_SCALE, POOL_RADIUS);
        UiPanel row = addPanel(bare(ROW_LEFT, ROW_TOP, 7 * CLASS_WIDTH + 6 * CLASS_GAP, UiButton.buttonHeight()));
        for (int i = 0; i < ORDER.size(); i++) {
            CharacterClass each = ORDER.get(i);
            UiButton button = row.add(new UiButton(row, i * (CLASS_WIDTH + CLASS_GAP), 0, CLASS_WIDTH,
                    each.getDisplayName(), later(() -> pick(each))));
            button.setEnabled(isSelectable(each));
            classButtons.add(button);
        }
        // Room under the description inset, clear of the panel's bottom frame.
        int infoHeight = TEXT_TOP + UiList.heightFor(longestDescription()) + 48;
        info = addPanel(framed("Class", INFO_LEFT, INFO_TOP, INFO_WIDTH, infoHeight));
        spriteFeetY = INFO_TOP + infoHeight - 120;
        fieldTop = INFO_TOP + infoHeight + 22;
        UiPanel bottom = addPanel(bare(0, fieldTop, Config.GAME_WIDTH, Config.GAME_HEIGHT - fieldTop));
        nameField = bottom.add(new UiTextField(bottom, FIELD_CENTRE_X - FIELD_WIDTH / 2, 0, FIELD_WIDTH, FIELD_HEIGHT,
                CharacterList.LONGEST_NAME, CharacterCreationScreen::allowedInName));
        back = bottom.add(new UiButton(bottom, CORNER_MARGIN, CORNER_TOP - fieldTop, CORNER_BUTTON_WIDTH, BACK,
                later(() -> backRequest = true)));
        create = bottom.add(new UiButton(bottom, Config.GAME_WIDTH - CORNER_MARGIN - CORNER_BUTTON_WIDTH,
                CORNER_TOP - fieldTop, CORNER_BUTTON_WIDTH, CREATE, later(this::create)));
        pick(CharacterClass.MARAUDER);
        check();
    }

    // A class whose sprite sheets exist (all five in resources/poe/<class>/); the others stay
    // greyed until theirs are rendered (OD11).
    public static boolean isSelectable(CharacterClass characterClass) {
        return characterClass.hasSprites();
    }

    // Letters, digits, apostrophe, hyphen and space (ASCII only: the name is also the file's name).
    public static boolean allowedInName(char character) {
        return (character >= 'a' && character <= 'z') || (character >= 'A' && character <= 'Z')
                || (character >= '0' && character <= '9') || character == '\'' || character == '-' || character == ' ';
    }

    // What is wrong with a name, or null when it can be created.
    public static String nameProblem(String name, CharacterList characters) {
        if (name.isEmpty()) {
            return EMPTY_NAME;
        }
        if (name.length() < CharacterList.SHORTEST_NAME || name.length() > CharacterList.LONGEST_NAME) {
            return SHORT_NAME;
        }
        if (!name.equals(name.strip())) {
            return SPACE_NAME;
        }
        if (characters.isUsed(name)) {
            return USED_NAME;
        }
        // The name is also the list file's name: Windows refuses files named after its devices.
        if (RESERVED_NAMES.contains(name.toUpperCase(java.util.Locale.ROOT))) {
            return RESERVED_NAME;
        }
        return null;
    }

    // The most lines the description of a class that can be picked takes in the panel: the
    // panel's height fits them, with no empty band under the text (a greyed class's text never
    // shows in the panel).
    private static int longestDescription() {
        int most = 0;
        for (CharacterClass each : ORDER) {
            if (isSelectable(each)) {
                most = Math.max(most, wrappedLines(each));
            }
        }
        return most;
    }

    private static int wrappedLines(CharacterClass characterClass) {
        int lines = 0;
        for (String entry : descriptionEntries(characterClass)) {
            lines += Math.max(1, UiText.wrap(entry, UiList.textWidthFor(TEXT_WIDTH)).size());
        }
        return lines;
    }

    // The paragraphs with a blank line between two.
    private static List<String> descriptionEntries(CharacterClass characterClass) {
        List<String> entries = new ArrayList<>();
        for (String paragraph : ClassTexts.of(characterClass).paragraphs()) {
            if (!entries.isEmpty()) {
                entries.add("");
            }
            entries.add(paragraph);
        }
        return entries;
    }

    // A class entry clicked: picked if it can be (a greyed one does nothing).
    private void pick(CharacterClass characterClass) {
        if (!isSelectable(characterClass)) {
            return;
        }
        picked = characterClass;
        if (description != null) {
            info.remove(description);
        }
        description = info.add(new UiList(info, MARGIN, TEXT_TOP, TEXT_WIDTH, longestDescription(),
                descriptionEntries(characterClass), true, true));
    }

    private void check() {
        message = nameProblem(nameField.getText(), characters);
        create.setEnabled(message == null);
    }

    private void create() {
        check();
        if (message == null) {
            created = new CharacterList.Entry(nameField.getText(), picked, 1);
        }
    }

    @Override
    protected void typed(String text) {
        for (char character : text.toCharArray()) {
            if (character == '\n' || character == '\r') {
                create();
            } else {
                nameField.type(character);
            }
        }
        check();
    }

    @Override
    public void takeEscape() {
        backRequest = true;
    }

    // The character made by Create, once (null if none).
    public CharacterList.Entry takeCreated() {
        CharacterList.Entry entry = created;
        created = null;
        return entry;
    }

    public boolean takeBackRequest() {
        boolean request = backRequest;
        backRequest = false;
        return request;
    }

    // Test hooks.
    public CharacterClass getPicked() {
        return picked;
    }

    public List<UiButton> getClassButtons() {
        return List.copyOf(classButtons);
    }

    public UiButton getCreateButton() {
        return create;
    }

    public UiButton getBackButton() {
        return back;
    }

    public UiTextField getNameField() {
        return nameField;
    }

    // The red message under the field, or null when the name is fine.
    public String getMessage() {
        return message;
    }

    public UiList getDescription() {
        return description;
    }

    public UiPanel getInfoPanel() {
        return info;
    }

    // The class entry under the mouse, or null.
    public CharacterClass hoveredClass(int x, int y) {
        for (int i = 0; i < classButtons.size(); i++) {
            if (classButtons.get(i).contains(x, y)) {
                return ORDER.get(i);
            }
        }
        return null;
    }

    // The line under the row for a class the mouse is over.
    public static String hoverLine(CharacterClass characterClass) {
        ClassTexts.Text text = ClassTexts.of(characterClass);
        return characterClass.getDisplayName() + (isSelectable(characterClass) ? "" : " (locked)") + "   "
                + text.traits() + "   " + text.attributes();
    }

    // The sprite's box on the screen (test hook: beside the panel, not over it).
    public Rectangle spriteBox() {
        int width = TitleScreen.idleWidth(picked) * SPRITE_SCALE;
        int height = TitleScreen.idleHeight(picked) * SPRITE_SCALE;
        return new Rectangle(SPRITE_CENTRE_X - TitleScreen.idleAnchorX(picked) * SPRITE_SCALE,
                spriteFeetY - TitleScreen.idleAnchorY(picked) * SPRITE_SCALE, width, height);
    }

    @Override
    protected void drawUnderPanels(Canvas canvas) {
        drawHeading(canvas, "Choose a Class", Config.GAME_WIDTH / 2, HEADING_BASELINE, HEADING_SIZE);
        if (isSelectable(picked)) {
            TitleScreen.drawPool(canvas, SPRITE_CENTRE_X, spriteFeetY, POOL_RADIUS);
            TitleScreen.drawIdle(canvas, picked, getUpdates(), SPRITE_CENTRE_X, spriteFeetY, SPRITE_SCALE);
        }
    }

    @Override
    protected void drawOverPanels(Canvas canvas, int mouseX, int mouseY) {
        // The picked class framed in gold.
        Rectangle box = classButtons.get(ORDER.indexOf(picked)).bounds();
        canvas.drawRectangleOutline(box.x - 3, box.y - 3, box.width + 6, box.height + 6, 2, PICKED_RIM);
        CharacterClass hovered = hoveredClass(mouseX, mouseY);
        canvas.setFontSize(UiText.TEXT_SIZE);
        if (hovered != null) {
            String line = hoverLine(hovered);
            UiText.drawShadowed(canvas, line, (Config.GAME_WIDTH - UiText.width(line)) / 2, HOVER_BASELINE,
                    isSelectable(hovered) ? UiText.TEXT : LOCKED_TEXT);
        }
        // The picked class: its name large, its traits and start attributes.
        ClassTexts.Text text = ClassTexts.of(picked);
        int left = info.getLeft() + MARGIN;
        int top = info.getTop();
        canvas.setFontSize(NAME_SIZE);
        canvas.drawString(left + 2, top + NAME_BASELINE + 2, picked.getDisplayName(), UiText.SHADOW);
        canvas.drawString(left, top + NAME_BASELINE, picked.getDisplayName(), UiText.GOLD);
        canvas.setFontSize(UiText.TEXT_SIZE);
        UiText.drawShadowed(canvas, text.traits(), left, top + TRAITS_BASELINE, UiText.TEXT);
        UiText.drawShadowed(canvas, text.attributes(), left, top + ATTRIBUTES_BASELINE, UiText.TEXT);
        // The name field's label and its message.
        String label = "Character Name";
        Rectangle field = nameField.bounds();
        int baseline = field.y + (field.height - UiText.LINE_HEIGHT) / 2 + UiText.baseline(0);
        UiText.drawShadowed(canvas, label, field.x - 24 - UiText.width(label), baseline, LABEL_TEXT);
        if (message != null) {
            UiText.drawShadowed(canvas, message, FIELD_CENTRE_X - UiText.width(message) / 2,
                    field.y + field.height + 36, ERROR_TEXT);
        }
    }

    // Where the message is written (test hook: overlaps), or null.
    public Rectangle messageBox() {
        if (message == null) {
            return null;
        }
        Rectangle field = nameField.bounds();
        int width = UiText.width(message);
        return new Rectangle(FIELD_CENTRE_X - width / 2, field.y + field.height + 10, width, UiText.LINE_HEIGHT);
    }
}
