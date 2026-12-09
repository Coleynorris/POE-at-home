package Exile.ui;

import Exile.actors.CharacterSheet;
import Exile.actors.Player;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
import java.util.ArrayList;
import java.util.List;

// The character screen (C), made of the game's own pictures: the title bar, the character
// sheet header (name and level bars, the three attribute orbs) and the bottom frame.
// Under the sheet, two tabs as in the game, Offence and Defence (CharacterPanelTabs rows 0
// and 1), each a list of stats with the label on the left and the value on the right
// (CharacterSheet works them out each time the panel is drawn). It can be dragged by its
// title bar and closed with the golden X; a click on a tab selects it.
public class CharacterPanel extends Window {
    private static final int WIDTH = 969;
    private static final int TITLE_HEIGHT = 123;
    private static final int SHEET_TOP = TITLE_HEIGHT;
    private static final int SHEET_HEIGHT = 322;
    // The tab strip and the list under the sheet (picture pixels from the window's top).
    private static final int TABS_TOP = SHEET_TOP + SHEET_HEIGHT + 14;
    // The game's tab piece (InventoryTabSelected / UnSelected, 186x46) drawn larger so its
    // name fits at 28 px.
    private static final int TAB_WIDTH = 330;
    private static final int TAB_HEIGHT = 82;
    private static final int TAB_GAP = 24;
    private static final int LIST_TOP = TABS_TOP + TAB_HEIGHT + 18;
    // 58 picture pixels: 36 px a line on the screen.
    private static final int LINE_HEIGHT = 58;
    private static final int MOST_LINES = 10;
    private static final int LIST_BOTTOM = LIST_TOP + MOST_LINES * LINE_HEIGHT + 14;
    private static final int FRAME_HEIGHT = 45;
    private static final int HEIGHT = LIST_BOTTOM + FRAME_HEIGHT;
    private static final int LIST_LEFT = 40;
    private static final int LIST_RIGHT = WIDTH - 40;
    // Places on the sheet picture (picture pixels, relative to the sheet's top-left).
    private static final int TITLE_X = 484;
    private static final int TITLE_Y = 113;
    private static final int BARS_CENTRE_X = 389;
    private static final int NAME_Y = 68;
    private static final int LEVEL_Y = 114;
    private static final int LINES_LEFT = 200;
    private static final int LINES_RIGHT = 580;
    private static final int LIFE_Y = 185;
    private static final int MANA_Y = 240;
    private static final int[] STRENGTH_ORB = {705, 218};
    private static final int[] DEXTERITY_ORB = {852, 218};
    private static final int[] INTELLIGENCE_ORB = {777, 97};
    private static final int[] STRENGTH_BOX = {680, 290};
    private static final int[] DEXTERITY_BOX = {879, 290};
    private static final int[] INTELLIGENCE_BOX = {776, 42};
    // Defence is shown first (the game opens on the last tab used; spec 051).
    private static final String FIRST_TAB = "Defence";

    private static final Color TITLE = new Color(60, 40, 20);
    private static final Color GOLD = new Color(220, 190, 130);
    private static final Color TEXT = new Color(200, 200, 200);
    private static final Color LABEL = new Color(175, 170, 160);
    private static final Color VALUE = new Color(240, 240, 240);
    private static final Color DIM_TAB_TEXT = new Color(130, 125, 115);
    private static final Color LIFE = new Color(225, 80, 70);
    private static final Color MANA = new Color(110, 140, 255);
    private static final Color FIRE = new Color(225, 75, 50);
    private static final Color COLD = new Color(95, 145, 255);
    private static final Color LIGHTNING = new Color(235, 215, 70);
    private static final Color CHAOS = new Color(210, 90, 210);
    private static final Color NEGATIVE = new Color(235, 60, 60);
    private static final Color ABOVE_MAXIMUM = new Color(110, 160, 255);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final int TEXT_SIZE = 28;
    private static final int LABEL_SIZE = 17;

    // One line as shown: its label, its value's text and how the value is coloured.
    public record ShownLine(String id, String label, String text, CharacterSheet.Shade shade) {
    }

    private final Player player;
    // The title bar has see-through parts; the sheet under it is solid (faster to draw).
    private final BufferedImage title = scaled(InventoryPanel.load("PanelTitleBar"));
    private final BufferedImage sheet = buildSheet();
    // The tab pieces, made once: lit (selected), dim, and dim under the mouse.
    private final BufferedImage tabLit;
    private final BufferedImage tabDim;
    private final BufferedImage tabHover;
    private final List<CharacterSheet.Tab> tabs = CharacterSheet.tabs();
    private final List<List<CharacterSheet.Row>> rowsByTab = new ArrayList<>();
    // The values of the shown tab, filled again at each draw.
    private final String[] texts = new String[MOST_LINES];
    private final CharacterSheet.Shade[] shades = new CharacterSheet.Shade[MOST_LINES];
    private int selected;
    // The level of the area's monsters, for the hit chance and the defence estimates.
    private int areaLevel;

    public CharacterPanel(Player player, int areaLevel) {
        super((int) Math.round(WIDTH * SCALE), (int) Math.round(HEIGHT * SCALE), (int) Math.round(TITLE_HEIGHT * SCALE),
                0, 160);
        this.player = player;
        this.areaLevel = areaLevel;
        int tabWidth = (int) Math.round(TAB_WIDTH * SCALE);
        int tabHeight = (int) Math.round(TAB_HEIGHT * SCALE);
        tabLit = ImageLoader.scaled(ImageLoader.load("poe/ui/common/InventoryTabSelected.png"), tabWidth, tabHeight);
        BufferedImage unselected = ImageLoader.scaled(ImageLoader.load("poe/ui/common/InventoryTabUnSelected.png"),
                tabWidth, tabHeight);
        tabDim = brightened(unselected, 0.8f);
        tabHover = brightened(unselected, 1.6f);
        for (CharacterSheet.Tab tab : tabs) {
            rowsByTab.add(CharacterSheet.rows(tab.id()));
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
        canvas.drawImage(title, left, top);
        canvas.drawImage(sheet, left, y(SHEET_TOP));
        canvas.setFontSize(TEXT_SIZE);
        centred(canvas, "Character", x(TITLE_X), y(TITLE_Y), TITLE);
        drawCloseButton(canvas, mouseX, mouseY);

        Stats stats = player.getStats();
        String className = player.getCharacterClass().getDisplayName();
        centred(canvas, className, x(BARS_CENTRE_X), sheetY(NAME_Y), GOLD);
        centred(canvas, "Level " + player.getLevel(), x(BARS_CENTRE_X), sheetY(LEVEL_Y), TEXT);
        line(canvas, "Life", (int) Math.ceil(player.getLife()) + " / " + player.getMaximumLife(), LIFE_Y, LIFE);
        line(canvas, "Mana", (int) Math.ceil(player.getMana()) + " / " + player.getMaximumMana(), MANA_Y, MANA);

        orb(canvas, STRENGTH_ORB, STRENGTH_BOX, "Strength", stats.getInt(Stat.STRENGTH));
        orb(canvas, DEXTERITY_ORB, DEXTERITY_BOX, "Dexterity", stats.getInt(Stat.DEXTERITY));
        orb(canvas, INTELLIGENCE_ORB, INTELLIGENCE_BOX, "Intelligence", stats.getInt(Stat.INTELLIGENCE));

        drawTabs(canvas, mouseX, mouseY);
        drawLines(canvas);
    }

    private void drawTabs(Canvas canvas, int mouseX, int mouseY) {
        canvas.setFontSize(TEXT_SIZE);
        int hovered = tabAt(mouseX, mouseY);
        for (int i = 0; i < tabs.size(); i++) {
            Rectangle box = tabBox(i);
            boolean lit = i == selected;
            canvas.drawImage(lit ? tabLit : i == hovered ? tabHover : tabDim, box.x, box.y);
            int baseline = box.y + (box.height + canvas.getTextAscent() - canvas.getTextDescent()) / 2;
            centred(canvas, tabs.get(i).text(), box.x + box.width / 2, baseline,
                    lit ? GOLD : i == hovered ? TEXT : DIM_TAB_TEXT);
        }
    }

    private void drawLines(Canvas canvas) {
        List<CharacterSheet.Row> rows = rowsByTab.get(selected);
        CharacterSheet.fill(rows, player, areaLevel, texts, shades);
        canvas.setFontSize(TEXT_SIZE);
        for (int i = 0; i < rows.size(); i++) {
            int baseline = y(LIST_TOP + i * LINE_HEIGHT + 42);
            CharacterSheet.Row row = rows.get(i);
            shadowed(canvas, row.label(), x(LIST_LEFT), baseline, labelColour(row.id()));
            shadowed(canvas, texts[i], x(LIST_RIGHT) - canvas.getTextWidth(texts[i]), baseline, valueColour(shades[i]));
        }
    }

    // Resistance names in their element's colour, every other label in the text colour.
    private static Color labelColour(String id) {
        switch (id) {
            case "FireResist":
                return FIRE;
            case "ColdResist":
                return COLD;
            case "LightningResist":
                return LIGHTNING;
            case "ChaosResist":
                return CHAOS;
            default:
                return LABEL;
        }
    }

    private static Color valueColour(CharacterSheet.Shade shade) {
        return shade == CharacterSheet.Shade.NEGATIVE ? NEGATIVE
                : shade == CharacterSheet.Shade.ABOVE_MAXIMUM ? ABOVE_MAXIMUM : VALUE;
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

    // A tab's place on the screen: the tabs side by side, centred under the sheet.
    private Rectangle tabBox(int index) {
        int strip = tabs.size() * TAB_WIDTH + (tabs.size() - 1) * TAB_GAP;
        int pictureX = (WIDTH - strip) / 2 + index * (TAB_WIDTH + TAB_GAP);
        return new Rectangle(x(pictureX), y(TABS_TOP), tabLit.getWidth(), tabLit.getHeight());
    }

    private int tabIndex(String id) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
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

    // The screen box of a line of the shown tab (for overlap checks).
    public Rectangle lineBox(int index) {
        return new Rectangle(x(LIST_LEFT), y(LIST_TOP + index * LINE_HEIGHT), x(LIST_RIGHT) - x(LIST_LEFT),
                (int) Math.round(LINE_HEIGHT * SCALE));
    }

    public Rectangle bounds() {
        return new Rectangle(left, top, getWidth(), getHeight());
    }

    // ---- Drawing helpers ----

    private void line(Canvas canvas, String name, String value, int sheetY, Color colour) {
        canvas.setFontSize(TEXT_SIZE);
        shadowed(canvas, name, x(LINES_LEFT), sheetY(sheetY), colour);
        shadowed(canvas, value, x(LINES_RIGHT) - canvas.getTextWidth(value), sheetY(sheetY), TEXT);
    }

    // The value in the attribute's orb, its name in the small box under (or over) it.
    private void orb(Canvas canvas, int[] orb, int[] box, String name, int value) {
        canvas.setFontSize(TEXT_SIZE);
        centred(canvas, String.valueOf(value), x(orb[0]), sheetY(orb[1]) + 10, Color.WHITE);
        canvas.setFontSize(LABEL_SIZE);
        centred(canvas, name, x(box[0]), sheetY(box[1]) + 6, TEXT);
    }

    private int sheetY(int sheetPictureY) {
        return y(SHEET_TOP + sheetPictureY);
    }

    private static void centred(Canvas canvas, String text, int centreX, int baseline, Color colour) {
        shadowed(canvas, text, centreX - canvas.getTextWidth(text) / 2, baseline, colour);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }

    // The tab piece with its colours multiplied (its see-through parts kept).
    private static BufferedImage brightened(BufferedImage image, float factor) {
        BufferedImage copy = ImageLoader.createCompatibleImage(image.getWidth(), image.getHeight(), Transparency.TRANSLUCENT);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return new RescaleOp(new float[]{factor, factor, factor, 1}, new float[4], null).filter(copy, null);
    }

    // The sheet, the dark ground of the tab strip and list, and the bottom frame, in one picture.
    private static BufferedImage buildSheet() {
        int height = HEIGHT - SHEET_TOP;
        BufferedImage full = ImageLoader.createCompatibleImage(WIDTH, height, Transparency.OPAQUE);
        Graphics2D g = full.createGraphics();
        g.setColor(new Color(12, 12, 14));
        g.fillRect(0, 0, WIDTH, height);
        g.drawImage(ImageLoader.load("poe/ui/common/CharacterPanelBackdrop.png"), 0, 0, null);
        // A thin golden rule between the tab strip and the list.
        g.setColor(new Color(90, 75, 50));
        g.fillRect(LIST_LEFT - 20, LIST_TOP - SHEET_TOP - 8, LIST_RIGHT - LIST_LEFT + 40, 3);
        g.drawImage(InventoryPanel.load("PanelFrameBottom"), (WIDTH - 936) / 2, LIST_BOTTOM - SHEET_TOP, null);
        g.dispose();
        BufferedImage scaled = ImageLoader.createCompatibleImage((int) Math.round(WIDTH * SCALE),
                (int) Math.round(height * SCALE), Transparency.OPAQUE);
        Graphics2D sg = scaled.createGraphics();
        sg.drawImage(scaled(full), 0, 0, null);
        sg.dispose();
        return scaled;
    }
}
