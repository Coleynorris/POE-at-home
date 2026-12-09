package Exile.ui;

import Exile.actors.CharacterClass;
import Exile.CharacterList;
import Exile.ExileGamePad;
import Exile.GameFiles;
import Engine.Canvas;
import Engine.Config;
import Engine.MouseController;
import Engine.SpriteSheet;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The screen the game opens on (G05): the game's name at the top, the character list on the left
// (one row per character: the name, and "Level N Marauder" at the row's right end), the selected
// character drawn large on the right, Create and Delete under the list, Play at the bottom right
// and Exit Game at the bottom left. Delete asks "Delete <name>?" with Yes and No first. Enter
// plays (and does nothing while the question shows), Escape exits the game (or answers No to
// the question). The 3D ship deck of the real
// screen is out of reach: the flat dark background stands in.
public class TitleScreen extends MenuScreen {
    public static final String GAME_NAME = "Exile";
    public static final String PLAY = "Play";
    public static final String CREATE = "Create";
    public static final String DELETE = "Delete";
    public static final String EXIT_GAME = "Exit Game";
    public static final String YES = "Yes";
    public static final String NO = "No";
    public static final String NO_CHARACTERS = "You have no characters.";
    // Under the list when the selected character's save file can't be read (S01).
    public static final String LOAD_FAILED = "This character could not be loaded";
    private static final Color ERROR_TEXT = new Color(220, 60, 50);

    private static final int TITLE_SIZE = 72;
    private static final int TITLE_BASELINE = 120;
    private static final int LIST_LEFT = 120;
    private static final int LIST_TOP = 190;
    private static final int LIST_WIDTH = 800;
    private static final int MARGIN = 36;
    private static final int GAP = 24;
    private static final int VISIBLE_ROWS = 12;
    private static final int BAR = UiPanel.titleBarHeight(LIST_WIDTH);
    private static final int ROWS_TOP = BAR + GAP;
    private static final int ROWS_WIDTH = LIST_WIDTH - 2 * MARGIN;
    private static final int BUTTONS_TOP = ROWS_TOP + UiList.heightFor(VISIBLE_ROWS) + GAP;
    private static final int LIST_HEIGHT = BUTTONS_TOP + UiButton.buttonHeight() + MARGIN;
    private static final int BUTTON_WIDTH = (ROWS_WIDTH - GAP) / 2;
    // Play and Exit Game sit at the bottom corners of the screen.
    private static final int CORNER_BUTTON_WIDTH = 300;
    private static final int CORNER_MARGIN = 60;
    private static final int CORNER_TOP = Config.GAME_HEIGHT - CORNER_MARGIN - UiButton.buttonHeight();
    private static final int CONFIRM_WIDTH = 640;
    private static final Color LEVEL_TEXT = new Color(150, 146, 138);
    // The selected character, drawn large on the right (its class's idle sprite, facing down).
    private static final int SPRITE_SCALE = 2;
    private static final int SPRITE_CENTRE_X = 1420;
    private static final int SPRITE_FEET_Y = 700;
    // The selected character's name, under the sprite's lowest pixels (its shadow included).
    private static final int NAME_BASELINE = SPRITE_FEET_Y + 130;
    // Many faint rings, one over the other: brighter towards the middle without hard edges.
    private static final int RINGS = 14;
    private static final int POOL_RADIUS = 240;
    private static final Color POOL = new Color(150, 100, 50, 12);

    private final CharacterList characters;
    private final UiPanel listPanel;
    private final UiButton create;
    private final UiButton delete;
    private final UiButton play;
    private final UiButton exit;
    private UiList rows;
    private UiPanel confirm;
    private String confirmName;
    private UiButton yes;
    private UiButton no;
    private int selected;
    // What the player chose, for the game to act on (taken once).
    private CharacterList.Entry playRequest;
    private boolean createRequest;
    private boolean exitRequest;
    // The character whose file could not be loaded (the red line shows while it is selected), or null.
    private String loadFailed;

    public TitleScreen(CharacterList characters, MouseController mouse, ExileGamePad gamePad) {
        super(mouse, gamePad);
        this.characters = characters;
        // The pictures are made now, not on the first frames.
        prepare(SPRITE_SCALE, POOL_RADIUS);
        listPanel = addPanel(framed("Characters", LIST_LEFT, LIST_TOP, LIST_WIDTH, LIST_HEIGHT));
        create = listPanel.add(new UiButton(listPanel, MARGIN, BUTTONS_TOP, BUTTON_WIDTH, CREATE,
                later(() -> createRequest = true)));
        delete = listPanel.add(new UiButton(listPanel, MARGIN + BUTTON_WIDTH + GAP, BUTTONS_TOP, BUTTON_WIDTH, DELETE,
                later(this::askDelete)));
        UiPanel corners = addPanel(bare(0, CORNER_TOP, Config.GAME_WIDTH, UiButton.buttonHeight()));
        exit = corners.add(new UiButton(corners, CORNER_MARGIN, 0, CORNER_BUTTON_WIDTH, EXIT_GAME,
                later(() -> exitRequest = true)));
        play = corners.add(new UiButton(corners, Config.GAME_WIDTH - CORNER_MARGIN - CORNER_BUTTON_WIDTH, 0,
                CORNER_BUTTON_WIDTH, PLAY, later(this::play)));
        selected = characters.size() > 0 ? 0 : -1;
        rebuildRows();
    }

    // The list's rows made again from the character list (after a delete).
    private void rebuildRows() {
        if (rows != null) {
            listPanel.remove(rows);
        }
        List<CharacterList.Entry> entries = characters.getEntries();
        List<String> names = new ArrayList<>();
        for (CharacterList.Entry entry : entries) {
            names.add(entry.name());
        }
        if (entries.isEmpty()) {
            names.add(NO_CHARACTERS);
        }
        rows = new UiList(listPanel, MARGIN, ROWS_TOP, ROWS_WIDTH, VISIBLE_ROWS, names);
        for (int i = 0; i < entries.size(); i++) {
            rows.setLineLook(i, UiText.GOLD, null, null);
            rows.setRightText(i, entries.get(i).describe(), LEVEL_TEXT);
        }
        if (entries.isEmpty()) {
            rows.setLineLook(0, LEVEL_TEXT, null, null);
            selected = -1;
        } else {
            rows.onSelect(line -> selected = line);
            rows.showHover();
            selected = Math.max(0, Math.min(selected, entries.size() - 1));
            rows.select(selected);
        }
        listPanel.add(rows);
        refreshButtons();
    }

    private void refreshButtons() {
        play.setEnabled(getSelected() != null);
        delete.setEnabled(getSelected() != null);
    }

    @Override
    protected void updateScreen() {
        refreshButtons();
    }

    @Override
    protected void typed(String text) {
        for (char character : text.toCharArray()) {
            // Enter plays; while the Delete question shows it does nothing (a stray Enter must
            // never delete a character: only a click on Yes does).
            if ((character == '\n' || character == '\r') && confirm == null) {
                play();
            }
        }
    }

    @Override
    public void takeEscape() {
        if (confirm != null) {
            answerDelete(false);
        } else {
            exitRequest = true;
        }
    }

    // The selected character, or null.
    public CharacterList.Entry getSelected() {
        List<CharacterList.Entry> entries = characters.getEntries();
        return selected >= 0 && selected < entries.size() ? entries.get(selected) : null;
    }

    public void select(String name) {
        List<CharacterList.Entry> entries = characters.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).name().equalsIgnoreCase(name)) {
                selected = i;
                rows.select(i);
            }
        }
        refreshButtons();
    }

    private void play() {
        if (confirm == null && getSelected() != null) {
            playRequest = getSelected();
        }
    }

    private void askDelete() {
        CharacterList.Entry entry = getSelected();
        if (entry == null || confirm != null) {
            return;
        }
        confirmName = entry.name();
        String question = getQuestion();
        int textWidth = CONFIRM_WIDTH - 2 * MARGIN;
        int bar = UiPanel.titleBarHeight(CONFIRM_WIDTH);
        int textHeight = UiText.wrap(question, textWidth).size() * UiText.LINE_HEIGHT;
        int buttonsTop = bar + GAP + textHeight + GAP;
        int height = buttonsTop + UiButton.buttonHeight() + MARGIN;
        // A short title: the plate of a 640 px wide title bar holds about ten letters.
        confirm = framed("Delete",(Config.GAME_WIDTH - CONFIRM_WIDTH) / 2, (Config.GAME_HEIGHT - height) / 2,
                CONFIRM_WIDTH, height);
        int questionWidth = Math.min(textWidth, UiText.width(question) + 4);
        confirm.add(new UiText(confirm, (CONFIRM_WIDTH - questionWidth) / 2, bar + GAP, questionWidth, question));
        int buttonWidth = (textWidth - GAP) / 2;
        yes = confirm.add(new UiButton(confirm, MARGIN, buttonsTop, buttonWidth, YES, later(() -> answerDelete(true))));
        no = confirm.add(new UiButton(confirm, MARGIN + buttonWidth + GAP, buttonsTop, buttonWidth, NO,
                later(() -> answerDelete(false))));
        setModal(confirm);
    }

    private void answerDelete(boolean sure) {
        if (confirm == null) {
            return;
        }
        setModal(null);
        confirm = null;
        yes = null;
        no = null;
        if (sure) {
            characters.remove(confirmName);
            System.out.println("Character deleted: " + confirmName);
        }
        confirmName = null;
        rebuildRows();
    }

    // Play found the character's file unreadable: the red line shows under the list while that
    // character is selected, and the game does not start.
    public void showLoadFailure(String name) {
        loadFailed = name;
    }

    // The red line's text now, or null.
    public String getLoadMessage() {
        CharacterList.Entry entry = getSelected();
        return entry != null && entry.name().equalsIgnoreCase(loadFailed) ? LOAD_FAILED : null;
    }

    // Where the red line is written (test hook: overlaps), or null.
    public Rectangle loadMessageBox() {
        String message = getLoadMessage();
        if (message == null) {
            return null;
        }
        return new Rectangle(LIST_LEFT + (LIST_WIDTH - UiText.width(message)) / 2, LIST_TOP + LIST_HEIGHT + 14,
                UiText.width(message), UiText.LINE_HEIGHT);
    }

    // The character to play, once (null if Play was not chosen).
    public CharacterList.Entry takePlayRequest() {
        CharacterList.Entry request = playRequest;
        playRequest = null;
        return request;
    }

    public boolean takeCreateRequest() {
        boolean request = createRequest;
        createRequest = false;
        return request;
    }

    public boolean takeExitRequest() {
        boolean request = exitRequest;
        exitRequest = false;
        return request;
    }

    // Test hooks: the controls, and the question box's (null when none shows).
    public UiButton getPlayButton() {
        return play;
    }

    public UiButton getCreateButton() {
        return create;
    }

    public UiButton getDeleteButton() {
        return delete;
    }

    public UiButton getExitButton() {
        return exit;
    }

    // Play, Create, Delete, Exit Game.
    public List<UiButton> getButtons() {
        return List.of(play, create, delete, exit);
    }

    public UiList getRows() {
        return rows;
    }

    public UiPanel getListPanel() {
        return listPanel;
    }

    public UiButton getYesButton() {
        return yes;
    }

    public UiButton getNoButton() {
        return no;
    }

    public String getQuestion() {
        return confirmName == null ? null : "Delete " + confirmName + "?";
    }

    public CharacterList getCharacters() {
        return characters;
    }

    // Where the selected character's name is written under the sprite (test hook: overlaps).
    public Rectangle selectedNameBox() {
        CharacterList.Entry entry = getSelected();
        if (entry == null) {
            return null;
        }
        int width = Math.max(UiText.width(entry.describe()), UiText.width(entry.name()) * 44 / UiText.TEXT_SIZE);
        return new Rectangle(SPRITE_CENTRE_X - width / 2, NAME_BASELINE - 40, width, 100);
    }

    @Override
    protected void drawUnderPanels(Canvas canvas) {
        drawHeading(canvas, GAME_NAME, Config.GAME_WIDTH / 2, TITLE_BASELINE, TITLE_SIZE);
        Rectangle message = loadMessageBox();
        if (message != null) {
            UiText.drawShadowed(canvas, LOAD_FAILED, message.x, message.y + UiText.baseline(0), ERROR_TEXT);
        }
        CharacterList.Entry entry = getSelected();
        if (entry == null) {
            return;
        }
        // The selected character, standing on a faint pool of light, its name and level under it.
        drawPool(canvas, SPRITE_CENTRE_X, SPRITE_FEET_Y, POOL_RADIUS);
        drawIdle(canvas, spriteClass(entry.characterClass()), getUpdates(), SPRITE_CENTRE_X, SPRITE_FEET_Y,
                SPRITE_SCALE);
        drawHeading(canvas, entry.name(), SPRITE_CENTRE_X, NAME_BASELINE, 44);
        String line = entry.describe();
        UiText.drawShadowed(canvas, line, SPRITE_CENTRE_X - UiText.width(line) / 2, NAME_BASELINE + 46, LEVEL_TEXT);
    }

    // The class whose sprite stands for a character: its own, or the Marauder's for a class with
    // no sheets yet (none can be created, but an old list could hold one).
    static CharacterClass spriteClass(CharacterClass characterClass) {
        return characterClass.hasSprites() ? characterClass : CharacterClass.MARAUDER;
    }

    // A faint warm pool of light on the ground under a character's feet: flat ellipses, the
    // inner ones brighter.
    // Makes the frames of every playable class's sprite at that scale and the pool of that size.
    static void prepare(int scale, int poolRadius) {
        for (CharacterClass each : CharacterClass.values()) {
            if (each.hasSprites()) {
                idleFrames(each, scale);
            }
        }
        POOLS.computeIfAbsent(poolRadius, TitleScreen::makePool);
    }

    // Drawn once per size into a picture.
    static void drawPool(Canvas canvas, int centreX, int feetY, int radius) {
        java.awt.image.BufferedImage pool = POOLS.computeIfAbsent(radius, TitleScreen::makePool);
        canvas.drawImage(pool, centreX - pool.getWidth() / 2, feetY - pool.getHeight() / 2);
    }

    private static java.awt.image.BufferedImage makePool(int radius) {
        java.awt.image.BufferedImage picture = Engine.ImageLoader.createCompatibleImage(2 * radius, radius / 2,
                Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        for (int ring = RINGS; ring >= 1; ring--) {
            int width = 2 * radius * ring / RINGS;
            int height = width / 4;
            canvas.drawArc(radius - width / 2, radius / 4 - height / 2, width, height, 0, 360, POOL);
        }
        graphics.dispose();
        return picture;
    }

    private static final java.util.Map<Integer, java.awt.image.BufferedImage> POOLS =
            new java.util.concurrent.ConcurrentHashMap<>();

    // A class's idle sheet (facing down) and its settings, read once per class.
    private record Idle(SpriteSheet sheet, int frames, int anchorX, int anchorY, int updatesPerFrame) {
    }

    private static Idle idle(CharacterClass characterClass) {
        return IDLES.computeIfAbsent(characterClass, each -> {
            String path = each.getIdleSheet();
            java.util.Properties settings = GameFiles.readProperties(path + ".properties");
            return new Idle(new SpriteSheet(path + ".png", GameFiles.number(settings, "frameWidth"),
                    GameFiles.number(settings, "frameHeight")), GameFiles.number(settings, "frameCount"),
                    GameFiles.number(settings, "anchorX"), GameFiles.number(settings, "anchorY"),
                    GameFiles.number(settings, "updatesPerFrame"));
        });
    }

    // The idle sheet's frame size and anchor (the feet), in sheet pixels.
    static int idleWidth(CharacterClass characterClass) {
        return idle(characterClass).sheet().getFrameWidth();
    }

    static int idleHeight(CharacterClass characterClass) {
        return idle(characterClass).sheet().getFrameHeight();
    }

    static int idleAnchorX(CharacterClass characterClass) {
        return idle(characterClass).anchorX();
    }

    static int idleAnchorY(CharacterClass characterClass) {
        return idle(characterClass).anchorY();
    }

    // The class's idle animation, facing down, scaled, its feet at (centreX, feetY).
    static void drawIdle(Canvas canvas, CharacterClass characterClass, int frameUpdates, int centreX, int feetY,
                         int scale) {
        Idle sheet = idle(characterClass);
        java.awt.image.BufferedImage[] frames = idleFrames(characterClass, scale);
        int frame = (frameUpdates / sheet.updatesPerFrame()) % sheet.frames();
        canvas.drawImage(frames[frame], centreX - sheet.anchorX() * scale, feetY - sheet.anchorY() * scale);
    }

    // The idle frames at that scale, made once (scaling out of the big sheet every frame cost
    // up to tens of milliseconds now and then).
    static java.awt.image.BufferedImage[] idleFrames(CharacterClass characterClass, int scale) {
        Idle sheet = idle(characterClass);
        return SCALED_IDLE.computeIfAbsent(new ScaledKey(characterClass, scale), key -> {
            int width = sheet.sheet().getFrameWidth();
            int height = sheet.sheet().getFrameHeight();
            java.awt.image.BufferedImage[] frames = new java.awt.image.BufferedImage[sheet.frames()];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = Engine.ImageLoader.createCompatibleImage(width * scale, height * scale,
                        Transparency.TRANSLUCENT);
                Graphics2D graphics = UiPanel.prepare(frames[i]);
                sheet.sheet().draw(new Canvas(graphics), i, 0, 0, 0, width * scale, height * scale);
                graphics.dispose();
            }
            return frames;
        });
    }

    // The caches are concurrent maps, as the pools' are.
    private static final java.util.Map<CharacterClass, Idle> IDLES = new java.util.concurrent.ConcurrentHashMap<>();
    // A class's idle frames at one scale (a record: no string built on every draw).
    private record ScaledKey(CharacterClass characterClass, int scale) {
    }

    private static final java.util.Map<ScaledKey, java.awt.image.BufferedImage[]> SCALED_IDLE =
            new java.util.concurrent.ConcurrentHashMap<>();
}
