package Exile.ui;

import Exile.actors.CharacterSheet;
import Exile.actors.Player;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The character screen (C), made of the game's own pictures and laid out as the real one at
// 1080p (spec 119, measured on YouTube 03ff1Hhj934 at 2:40): docked at the top left; the title
// bar with the character medallion and "Character" in small capitals, the close button at its
// right end; the character sheet: the name, the area line, the Life and Mana lines, the level
// in the ring at the bottom left, the three attribute orbs with their names; under it the
// panel's frame, the tabs at the left (Offence and Defence, CharacterPanelTabs rows 0 and 1)
// and the list of the tab's stats in a thin bordered box, the label in small capitals on the
// left and the value in a column on the right (CharacterSheet works them out each time the
// panel is drawn). Everything that does not change is drawn once into pictures: the panel,
// each tab's three looks, each tab's labels. It can be dragged by its title bar and closed
// with the golden X; a click on a tab selects it.
public class CharacterPanel extends Window {
    // The real panel draws the game's pieces at this size at 1080p: the name bar (425 px in the
    // piece) is 288 px wide there, Strength to Dexterity orb 146 piece px for 98 px (1080 / 1600).
    public static final double PICTURE_SCALE = 0.675;
    // Every place below is in picture pixels from the panel's top-left corner, read on the real
    // frame at 1080p: (x - 8) / 0.675, y / 0.675.
    private static final int LEFT = 8;
    private static final int TOP = 0;
    private static final int WIDTH = 970;
    private static final int HEIGHT = 1274;
    // The title bar (PanelTitleBar 970 x 124): its metal bar from x 15 to 651, its top at 4.
    private static final int TITLE_TOP = 6;
    private static final int TITLE_BAR_HEIGHT = 124;
    // The medallion with the character's silhouette (IconCharacterPanel 113 x 60) over the
    // bar's middle, and the title's baseline on the plaque.
    private static final int MEDALLION_X = 428;
    private static final int TITLE_X = 485;
    private static final int TITLE_BASELINE = 114;
    // The close button: its ring x 615-644, y 52-81 (29 px) on the frame.
    private static final int CLOSE_RIGHT = 27;
    private static final int CLOSE_TOP = 77;
    private static final int CLOSE_SIZE = 29;
    // The character sheet (CharacterPanelBackdrop 969 x 323): its orbs put it at y 92.
    private static final int SHEET_TOP = 136;
    // The ornament over the lower part (PanelFrameTop 937 x 46), at y 312.
    private static final int FRAME_TOP = 462;
    // The tabs: from x 34, y 461, 25 px high, 11 px apart, the name 11 px from each end.
    private static final int TABS_LEFT = 39;
    private static final int TABS_TOP = 683;
    private static final int TAB_HEIGHT = 37;
    private static final int TAB_GAP = 16;
    private static final int TAB_PADDING = 16;
    // The list's box: x 25-640, y 489-829, its thin border (InnerBorder pieces).
    private static final int LIST_LEFT = 25;
    private static final int LIST_TOP = 724;
    private static final int LIST_RIGHT = 937;
    private static final int LIST_BOTTOM = 1228;
    // The lines: the first baseline at y 511, one every 17.6 px; labels from x 36, values from x 492.
    private static final int FIRST_BASELINE = 757;
    private static final double LINE_PITCH = 26.07;
    private static final int LABEL_X = 41;
    private static final int VALUE_X = 717;
    // The bottom ornament (PanelFrameBottom 936 x 46), y 830-858.
    private static final int FRAME_BOTTOM_TOP = 1229;
    // Places on the sheet picture (picture pixels from the sheet's top-left).
    private static final int NAME_X = 191;
    private static final int NAME_BASELINE = 70;
    private static final int AREA_X = 231;
    private static final int AREA_BASELINE = 111;
    private static final int LINES_X = 191;
    private static final int LIFE_BASELINE = 169;
    private static final int MANA_BASELINE = 194;
    private static final int LINE_VALUE_X = 498;
    private static final int[] LEVEL_RING = {96, 247};
    private static final int[] STRENGTH_ORB = {705, 212};
    private static final int[] DEXTERITY_ORB = {848, 216};
    private static final int[] INTELLIGENCE_ORB = {774, 95};
    // The middles of the names' plates (the piece's own plates), and their baselines.
    private static final int[] STRENGTH_PLATE = {680, 289};
    private static final int[] DEXTERITY_PLATE = {879, 289};
    private static final int[] INTELLIGENCE_PLATE = {777, 40};
    // Defence is shown first (the game opens on the last tab used; spec 051).
    private static final String FIRST_TAB = "Defence";
    public static final String TITLE = "Character";

    // Text sizes (screen pixels): the real capitals' heights at 1080p (Dialog's capitals are
    // 0.72 of its size): the title 16 px, the name 15, the area line and the header lines 10,
    // the level's digits 15, the orbs' digits 14, the attribute names 11, the tabs' names 12,
    // the list's capitals 9.
    public static final int TITLE_SIZE = 25;
    public static final int NAME_SIZE = 23;
    public static final int AREA_SIZE = 14;
    public static final int LINE_SIZE = 16;
    public static final int LEVEL_SIZE = 25;
    public static final int ORB_SIZE = 18;
    public static final int ATTRIBUTE_SIZE = 14;
    public static final int TAB_SIZE = 18;
    public static final int LIST_SIZE = 14;

    // Colours: the brightest pixel of each text on the real frame (the darkest for the title on
    // its gold plaque; spec 119 notes, AC3). The frame's small letters are dim.
    public static final Color TITLE_TEXT = new Color(4, 0, 0);
    public static final Color NAME_TEXT = new Color(255, 219, 199);
    public static final Color AREA_TEXT = new Color(120, 118, 116);
    public static final Color LABEL_TEXT = new Color(113, 98, 84);
    public static final Color VALUE_TEXT = new Color(106, 93, 79);
    public static final Color LEVEL_TEXT = Color.WHITE;
    public static final Color ORB_TEXT = Color.WHITE;
    public static final Color ATTRIBUTE_TEXT = new Color(123, 91, 85);
    public static final Color TAB_TEXT = new Color(255, 214, 173);
    public static final Color TAB_OFF_TEXT = new Color(221, 188, 152);
    public static final Color NEGATIVE_TEXT = new Color(230, 40, 30);
    // The tab pieces are grey, tinted by the game: the lit tab, the others, one under the mouse
    // (between the two). Chosen so the tabs' bodies come out at the frame's mean colours, lit
    // rgb(88,58,38) and dim rgb(77,45,28) (AC3).
    private static final Color TAB_TINT = new Color(193, 116, 66);
    private static final Color TAB_OFF_TINT = new Color(169, 90, 49);
    private static final Color TAB_HOVER_TINT = new Color(181, 103, 58);
    // The list box's inside, and the tint of its border (InnerBorder pieces, grey in the atlas).
    private static final Color LIST_BACK = new Color(28, 20, 15);
    private static final Color BORDER_TINT = new Color(120, 90, 60);
    private static final Color SHADOW = new Color(0, 0, 0, 200);

    // One line as shown: its label, its value's text and how the value is coloured.
    public record ShownLine(String id, String label, String text, CharacterSheet.Shade shade) {
    }

    private final Player player;
    private final String areaName;
    // The whole panel without what changes (the numbers, the tabs), drawn once.
    private final BufferedImage panel;
    private final List<CharacterSheet.Tab> tabs = CharacterSheet.tabs();
    private final List<List<CharacterSheet.Row>> rowsByTab = new ArrayList<>();
    // Each tab's looks (lit, dim, under the mouse) and box, and its labels, drawn once.
    private final BufferedImage[][] tabLooks;
    private final Rectangle[] tabBoxes;
    private final BufferedImage[] labelColumns;
    // The values of the shown tab, filled again at each draw.
    private final String[] texts;
    private final CharacterSheet.Shade[] shades;
    // The header's numbers (level, life, mana, the three attributes) and their texts, written
    // again only when a number changes.
    private final int[] numbers = {-1, -1, -1, -1, -1, -1};
    private final String[] numberTexts = new String[6];
    // The close button's picture is drawn CLOSE_SIZE px wide.
    private final double closeScale = CLOSE_SIZE / (double) ImageLoader.load("poe/ui/common/ButtonCloseNormal.png")
            .getWidth();
    private int selected;
    // The level of the area's monsters, for the hit chance and the defence estimates.
    private int areaLevel;

    public CharacterPanel(Player player, int areaLevel, String areaName) {
        super(screen(WIDTH), screen(HEIGHT), screen(TITLE_TOP + TITLE_BAR_HEIGHT), LEFT, TOP, PICTURE_SCALE, true, true);
        this.player = player;
        this.areaLevel = areaLevel;
        this.areaName = areaName;
        int most = 0;
        for (CharacterSheet.Tab tab : tabs) {
            List<CharacterSheet.Row> rows = CharacterSheet.rows(tab.id());
            rowsByTab.add(rows);
            most = Math.max(most, rows.size());
        }
        texts = new String[most];
        shades = new CharacterSheet.Shade[most];
        panel = buildPanel();
        tabLooks = new BufferedImage[tabs.size()][];
        tabBoxes = new Rectangle[tabs.size()];
        labelColumns = new BufferedImage[tabs.size()];
        buildTabs();
        for (int i = 0; i < tabs.size(); i++) {
            labelColumns[i] = buildLabels(rowsByTab.get(i));
        }
        selected = Math.max(0, tabIndex(FIRST_TAB));
    }

    @Override
    protected boolean clickInside(int x, int y, long time) {
        int tab = tabAt(x, y);
        if (tab >= 0) {
            selected = tab;
        }
        // Any click on the panel is used up here: it never walks the player.
        return contains(x, y);
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(panel, left, top);
        drawCloseButton(canvas, mouseX, mouseY);
        drawHeaderNumbers(canvas);
        int hovered = tabAt(mouseX, mouseY);
        for (int i = 0; i < tabs.size(); i++) {
            BufferedImage[] looks = tabLooks[i];
            canvas.drawImage(i == selected ? looks[0] : i == hovered ? looks[2] : looks[1], left + tabBoxes[i].x,
                    top + tabBoxes[i].y);
        }
        canvas.drawImage(labelColumns[selected], left, top);
        drawValues(canvas);
    }

    // The level in its ring, the maximum life and mana, the attributes in their orbs.
    private void drawHeaderNumbers(Canvas canvas) {
        Stats stats = player.getStats();
        Font old = canvas.getFont();
        canvas.setFont(GameFont.serif(LEVEL_SIZE, true));
        centred(canvas, number(0, player.getLevel()), sheetX(LEVEL_RING[0]), sheetY(LEVEL_RING[1]) + middle(canvas),
                LEVEL_TEXT);
        canvas.setFont(GameFont.serif(LINE_SIZE, false));
        shadowed(canvas, number(1, player.getMaximumLife()), sheetX(LINE_VALUE_X), sheetY(LIFE_BASELINE), VALUE_TEXT);
        shadowed(canvas, number(2, player.getMaximumMana()), sheetX(LINE_VALUE_X), sheetY(MANA_BASELINE), VALUE_TEXT);
        canvas.setFont(GameFont.serif(ORB_SIZE, true));
        int[][] orbs = {STRENGTH_ORB, DEXTERITY_ORB, INTELLIGENCE_ORB};
        Stat[] attributes = {Stat.STRENGTH, Stat.DEXTERITY, Stat.INTELLIGENCE};
        for (int i = 0; i < 3; i++) {
            centred(canvas, number(3 + i, stats.getInt(attributes[i])), sheetX(orbs[i][0]),
                    sheetY(orbs[i][1]) + middle(canvas), ORB_TEXT);
        }
        canvas.setFont(old);
    }

    // How far below a middle the baseline goes for the digits to sit on it: half a digit's height
    // (Dialog's digits are about 0.72 of its size).
    private static int middle(Canvas canvas) {
        return (int) Math.round(canvas.getFont().getSize() * 0.72 / 2);
    }

    // A header number's text, made again only when the number changed.
    private String number(int slot, int value) {
        if (numbers[slot] != value || numberTexts[slot] == null) {
            numbers[slot] = value;
            numberTexts[slot] = String.valueOf(value);
        }
        return numberTexts[slot];
    }

    private void drawValues(Canvas canvas) {
        List<CharacterSheet.Row> rows = rowsByTab.get(selected);
        CharacterSheet.fill(rows, player, areaLevel, texts, shades);
        Font old = canvas.getFont();
        canvas.setFont(GameFont.serif(LIST_SIZE, false));
        for (int i = 0; i < rows.size(); i++) {
            shadowed(canvas, texts[i], x(VALUE_X), y(baseline(i)), valueColour(shades[i]));
        }
        canvas.setFont(old);
    }

    // As on the real frame, a value is in the value colour, a negative resistance in red (a
    // resistance above its maximum is not coloured there: "75% (119%)").
    private static Color valueColour(CharacterSheet.Shade shade) {
        return shade == CharacterSheet.Shade.NEGATIVE ? NEGATIVE_TEXT : VALUE_TEXT;
    }

    private static double baseline(int line) {
        return FIRST_BASELINE + line * LINE_PITCH;
    }

    // The tab under (x, y), or -1.
    private int tabAt(int x, int y) {
        if (!isOpen()) {
            return -1;
        }
        for (int i = 0; i < tabs.size(); i++) {
            if (tabBox(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    // A tab's place on the screen.
    private Rectangle tabBox(int index) {
        Rectangle box = tabBoxes[index];
        return new Rectangle(left + box.x, top + box.y, box.width, box.height);
    }

    private int tabIndex(String id) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected int closeOffsetX() {
        return CLOSE_RIGHT;
    }

    @Override
    protected int closeOffsetY() {
        return CLOSE_TOP;
    }

    @Override
    protected double closeScale() {
        return closeScale;
    }

    // ---- Test hooks (capture scenarios) ----

    public void selectTab(String id) {
        selected = Math.max(0, tabIndex(id));
    }

    public String getSelectedTab() {
        return tabs.get(selected).id();
    }

    public void setAreaLevel(int level) {
        areaLevel = level;
    }

    public int getAreaLevel() {
        return areaLevel;
    }

    // The middle of a tab on the screen.
    public Point tabCentre(String id) {
        Rectangle box = tabBox(Math.max(0, tabIndex(id)));
        return new Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    // A tab's box on the screen.
    public Rectangle tabBounds(String id) {
        return tabBox(Math.max(0, tabIndex(id)));
    }

    // A point of the title bar to drag the panel by (right of the "Character" title).
    public Point titleBarPoint() {
        return new Point(x(WIDTH * 0.75), top + getTitleHeight() / 2);
    }

    // The lines of a tab as they are drawn now: label and shown text.
    public List<ShownLine> shownLines(String tab) {
        List<CharacterSheet.Row> rows = rowsByTab.get(Math.max(0, tabIndex(tab)));
        String[] values = new String[rows.size()];
        CharacterSheet.Shade[] valueShades = new CharacterSheet.Shade[rows.size()];
        CharacterSheet.fill(rows, player, areaLevel, values, valueShades);
        List<ShownLine> lines = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            lines.add(new ShownLine(rows.get(i).id(), rows.get(i).label(), values[i], valueShades[i]));
        }
        return lines;
    }

    // The texts of the shown tab as the last draw wrote them (null before the first draw).
    public List<String> drawnTexts() {
        List<String> drawn = new ArrayList<>();
        for (int i = 0; i < rowsByTab.get(selected).size(); i++) {
            drawn.add(texts[i]);
        }
        return drawn;
    }

    // The screen box of a line of the shown tab: the list's width, one line high, its baseline
    // 4/5 of the way down.
    public Rectangle lineBox(int index) {
        int pitch = (int) Math.round(LINE_PITCH * PICTURE_SCALE);
        int baseline = y(baseline(index));
        return new Rectangle(x(LIST_LEFT), baseline - pitch * 4 / 5, x(LIST_RIGHT) - x(LIST_LEFT), pitch);
    }

    // Where a line's label starts and its value starts, and its baseline (screen pixels).
    public Point labelStart(int index) {
        return new Point(x(LABEL_X), y(baseline(index)));
    }

    public int valueLeft() {
        return x(VALUE_X);
    }

    public Rectangle bounds() {
        return new Rectangle(left, top, getWidth(), getHeight());
    }

    // The boxes of the panel's pictures on the screen: the title bar, the sheet, the list's box.
    public Rectangle titleBarBounds() {
        return new Rectangle(left, y(TITLE_TOP), screen(WIDTH), screen(TITLE_BAR_HEIGHT));
    }

    public Rectangle sheetBounds() {
        return new Rectangle(left, y(SHEET_TOP), screen(969), screen(323));
    }

    public Rectangle listBounds() {
        return new Rectangle(x(LIST_LEFT), y(LIST_TOP), x(LIST_RIGHT) - x(LIST_LEFT), y(LIST_BOTTOM) - y(LIST_TOP));
    }

    // An attribute's orb middle and its name plate's middle (Strength, Dexterity, Intelligence).
    public Point orbCentre(Stat attribute) {
        int[] orb = attribute == Stat.STRENGTH ? STRENGTH_ORB : attribute == Stat.DEXTERITY ? DEXTERITY_ORB
                : INTELLIGENCE_ORB;
        return new Point(sheetX(orb[0]), sheetY(orb[1]));
    }

    // ---- Drawing helpers ----

    private int sheetX(int sheetPictureX) {
        return x(sheetPictureX);
    }

    private int sheetY(int sheetPictureY) {
        return y(SHEET_TOP + sheetPictureY);
    }

    private static int screen(double picture) {
        return (int) Math.round(picture * PICTURE_SCALE);
    }

    private static void centred(Canvas canvas, String text, int centreX, int baseline, Color colour) {
        shadowed(canvas, text, centreX - canvas.getTextWidth(text) / 2, baseline, colour);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 1, y + 1, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }

    // The panel without its numbers and tabs, at the screen's size: the lower part's ground
    // (PanelFiller), the title bar and its medallion, the sheet with its texts that never
    // change (the name, the area, "Life", "Mana", the attributes' names), the ornaments and the
    // list's box.
    private BufferedImage buildPanel() {
        BufferedImage picture = ImageLoader.createCompatibleImage(screen(WIDTH), screen(HEIGHT), Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        BufferedImage filler = ImageLoader.load("poe/ui/common/PanelFiller.png");
        int fillerHeight = Math.max(1, screen(filler.getHeight()));
        for (int y = screen(TITLE_TOP + TITLE_BAR_HEIGHT / 2); y < screen(HEIGHT); y += fillerHeight) {
            graphics.drawImage(filler, 0, y, screen(WIDTH), fillerHeight, null);
        }
        drawPiece(graphics, "poe/ui/inventory/PanelTitleBar", 0, TITLE_TOP);
        drawPiece(graphics, "poe/ui/common/IconCharacterPanel", MEDALLION_X, TITLE_TOP);
        drawPiece(graphics, "poe/ui/common/CharacterPanelBackdrop", 0, SHEET_TOP);
        drawPiece(graphics, "poe/ui/common/PanelFrameTop", (WIDTH - 937) / 2, FRAME_TOP);
        drawPiece(graphics, "poe/ui/inventory/PanelFrameBottom", (WIDTH - 936) / 2, FRAME_BOTTOM_TOP);
        drawListBox(graphics);
        // In bold: Fontin's strokes on the plaque are heavier than Dialog's plain ones.
        int titleWidth = GameFont.smallCapsWidth(canvas, TITLE, TITLE_SIZE, true);
        GameFont.drawSmallCaps(canvas, screen(TITLE_X) - titleWidth / 2, screen(TITLE_BASELINE), TITLE, TITLE_SIZE, true,
                TITLE_TEXT, null);
        int sheet = SHEET_TOP;
        GameFont.draw(canvas, screen(NAME_X), screen(sheet + NAME_BASELINE), player.getName(), NAME_SIZE, false,
                NAME_TEXT, SHADOW);
        GameFont.draw(canvas, screen(AREA_X), screen(sheet + AREA_BASELINE), areaName, AREA_SIZE, false, AREA_TEXT,
                SHADOW);
        GameFont.draw(canvas, screen(LINES_X), screen(sheet + LIFE_BASELINE), "Life", LINE_SIZE, false, LABEL_TEXT,
                SHADOW);
        GameFont.draw(canvas, screen(LINES_X), screen(sheet + MANA_BASELINE), "Mana", LINE_SIZE, false, LABEL_TEXT,
                SHADOW);
        String[] names = {"Strength", "Dexterity", "Intelligence"};
        int[][] plates = {STRENGTH_PLATE, DEXTERITY_PLATE, INTELLIGENCE_PLATE};
        for (int i = 0; i < 3; i++) {
            int width = GameFont.width(canvas, names[i], ATTRIBUTE_SIZE, false);
            GameFont.draw(canvas, screen(plates[i][0]) - width / 2, screen(sheet + plates[i][1]), names[i],
                    ATTRIBUTE_SIZE, false, ATTRIBUTE_TEXT, SHADOW);
        }
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // A piece of the game's UI at the panel's scale, its top-left at a picture place.
    private static void drawPiece(Graphics2D graphics, String path, int pictureX, int pictureY) {
        BufferedImage piece = ImageLoader.load(path + ".png");
        graphics.drawImage(piece, screen(pictureX), screen(pictureY), screen(piece.getWidth()), screen(piece.getHeight()),
                null);
    }

    // The list's dark box and its thin border, the game's InnerBorder pieces (4 x 4, grey,
    // tinted by the game) laid along each edge.
    private static void drawListBox(Graphics2D graphics) {
        int x0 = screen(LIST_LEFT);
        int y0 = screen(LIST_TOP);
        int x1 = screen(LIST_RIGHT);
        int y1 = screen(LIST_BOTTOM);
        graphics.setColor(LIST_BACK);
        graphics.fillRect(x0, y0, x1 - x0, y1 - y0);
        String border = "poe/ui/common/InnerBorder";
        BufferedImage top = border(border + "Top");
        BufferedImage bottom = border(border + "Bottom");
        BufferedImage left = border(border + "Left");
        BufferedImage right = border(border + "Right");
        int size = top.getWidth();
        for (int x = x0 + size; x < x1 - size; x += size) {
            graphics.drawImage(top, x, y0, null);
            graphics.drawImage(bottom, x, y1 - size, null);
        }
        for (int y = y0 + size; y < y1 - size; y += size) {
            graphics.drawImage(left, x0, y, null);
            graphics.drawImage(right, x1 - size, y, null);
        }
        graphics.drawImage(border(border + "TopLeft"), x0, y0, null);
        graphics.drawImage(border(border + "TopRight"), x1 - size, y0, null);
        graphics.drawImage(border(border + "BottomLeft"), x0, y1 - size, null);
        graphics.drawImage(border(border + "BottomRight"), x1 - size, y1 - size, null);
    }

    private static BufferedImage border(String path) {
        return VendorBuyPanel.tinted(ImageLoader.load(path + ".png"), BORDER_TINT);
    }

    // Each tab's three looks (lit, dim, under the mouse): the game's TabLabel pieces (left,
    // middle repeated, right) tinted, as wide as its name and the padding, the name on it.
    private void buildTabs() {
        Color[] tints = {TAB_TINT, TAB_OFF_TINT, TAB_HOVER_TINT};
        Color[] colours = {TAB_TEXT, TAB_OFF_TEXT, TAB_TEXT};
        BufferedImage[][] pieces = new BufferedImage[3][];
        for (int look = 0; look < 3; look++) {
            pieces[look] = tabPieces(tints[look]);
        }
        BufferedImage measure = ImageLoader.createCompatibleImage(1, 1, Transparency.TRANSLUCENT);
        Graphics2D measuring = measure.createGraphics();
        Canvas measureCanvas = new Canvas(measuring);
        int x = screen(TABS_LEFT);
        int height = screen(TAB_HEIGHT);
        for (int i = 0; i < tabs.size(); i++) {
            String name = tabs.get(i).text();
            int width = GameFont.width(measureCanvas, name, TAB_SIZE, false) + 2 * screen(TAB_PADDING);
            tabBoxes[i] = new Rectangle(x, screen(TABS_TOP), width, height);
            tabLooks[i] = new BufferedImage[3];
            for (int look = 0; look < 3; look++) {
                BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
                Graphics2D graphics = UiPanel.prepare(picture);
                Canvas canvas = new Canvas(graphics);
                UiPanel.drawRow(canvas, pieces[look], 0, 0, width);
                canvas.setFont(GameFont.serif(TAB_SIZE, false));
                int baseline = (height + canvas.getTextAscent() - canvas.getTextDescent()) / 2 + 1;
                GameFont.draw(canvas, screen(TAB_PADDING), baseline, name, TAB_SIZE, false, colours[look], SHADOW);
                graphics.dispose();
                UiPanel.countPicture();
                tabLooks[i][look] = picture;
            }
            x += width + screen(TAB_GAP);
        }
        measuring.dispose();
    }

    // The TabLabel pieces at the tab's height, tinted.
    private static BufferedImage[] tabPieces(Color tint) {
        String[] ends = {"Left", "Middle", "Right"};
        BufferedImage[] pieces = new BufferedImage[3];
        int height = screen(TAB_HEIGHT);
        for (int i = 0; i < 3; i++) {
            BufferedImage image = ImageLoader.load("poe/ui/npc/TabLabel" + ends[i] + ".png");
            int width = (int) Math.round(image.getWidth() * (double) height / image.getHeight());
            pieces[i] = VendorBuyPanel.tinted(ImageLoader.scaled(image, width, height), tint);
        }
        return pieces;
    }

    // A tab's labels in small capitals, each on its line, on a see-through picture of the panel's size.
    private BufferedImage buildLabels(List<CharacterSheet.Row> rows) {
        int bottom = screen(baseline(Math.max(0, rows.size() - 1))) + screen(LINE_PITCH);
        BufferedImage picture = ImageLoader.createCompatibleImage(screen(WIDTH), bottom, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        for (int i = 0; i < rows.size(); i++) {
            GameFont.drawSmallCaps(canvas, screen(LABEL_X), screen(baseline(i)), rows.get(i).label(), LIST_SIZE,
                    LABEL_TEXT, SHADOW);
        }
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }
}
