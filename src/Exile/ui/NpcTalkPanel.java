package Exile.ui;

import Exile.actors.CharacterClass;
import Exile.items.Inventory;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.items.QuestRewards;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The talk window of an NPC, as PoE 1 shows it (measured on 1080p frames of Tarkleigh's and
// Nessa's windows, spec 122): one dark, see-through window hanging from the top edge at the
// screen's middle, its title bar (NPCMenuBar, or NPCMenuBarWide when a label doesn't fit)
// holding the NPC's name, its options under it as plain centred text lines, the rows of one
// kind together (talk, quest talk, trade, Goodbye last) with NPCDivider between two kinds; the
// row under the mouse lights up. Picking a talk or quest option replaces the list by the speech
// window: the NPC's name on NPCSpeechBar, the text on the NPCTextFade backing in a scrolling
// list (always from its first line), a divider and the "Continue" row (back to the list).
// "Goodbye" in the list, Escape, walking away or opening the inventory close everything.
// The list holds only the options the character's quest flags show (NpcTalk.optionsOf), and
// follows them while open; picking an option sets the flags it sets when read.
// Both parts are frameless panels of the UI kit, so a click on them is theirs (it never walks
// the player). The game's pictures are drawn at PICTURE_SCALE and every picture is made once
// (per NPC for the list, per option for a speech).
public class NpcTalkPanel {
    // The bars at 65 % of their atlas size: on the frames NPCMenuBar is 253 px wide (396 in the
    // atlas: 0.64), NPCSpeechBar 493 px (751: 0.66), NPCDivider 164 px (257: 0.64).
    public static final double PICTURE_SCALE = 0.65;
    // The window's middle and top on the 1920x1080 screen: the frames' windows are centred on
    // x 960 and hang from the top edge (their bars' top rim at y 2).
    public static final int CENTRE_X = Config.GAME_WIDTH / 2;
    public static final int TOP = 0;
    private static final String ART = "poe/ui/npc/";
    // The body's left and right edges inside the bar's pointed ends (frames: bar 832-1085,
    // body 842-1078; speech bar 711-1204, body 723-1197).
    static final int BODY_INSET = 9;
    // The rows (frames: Tarkleigh's first row's middle at y 57, one row every 22 px, 16 px more
    // where a divider stands between two kinds of rows, the body ending 20 px under the middle
    // of Goodbye).
    static final int FIRST_ROW_TOP = 46;
    static final int ROW_HEIGHT = 22;
    static final int GROUP_GAP = 16;
    static final int BOTTOM_PAD = 8;
    // The label's baseline in its row ("Introduction": letters from y 52 to the baseline at 63).
    private static final int ROW_BASELINE = 17;
    // Room kept between a label and the body's edges: a label wider than the narrow window's
    // rows less this needs the wide bar.
    private static final int LABEL_MARGIN = 16;
    // The NPC's name on the bar: its baseline ("Tarkleigh", "Nessa": y 27).
    private static final int NAME_BASELINE = 27;
    // Text sizes: Dialog at the size whose letters measure as the frames' Fontin for the same
    // words ("Purchase Items" 128 x 16 px, "Continue" 76 x 14, the name "Nessa" 57 x 16).
    public static final int ROW_TEXT_SIZE = 20;
    public static final int NAME_TEXT_SIZE = 22;
    // The window's body: a dark brown-black the world shows through, with a thin bronze rim
    // (the project's own: the atlas has no body piece; the frames show a dark see-through body).
    private static final Color BODY_FILL = new Color(15, 12, 10, 200);
    private static final Color BODY_RIM = new Color(132, 98, 52);
    // The speech's NPCTextFade backing is laid over the body at this strength.
    private static final float TEXT_FADE_STRENGTH = 0.6f;
    private static final int FADE_DEPTH = 24;
    private static final int TEXT_SIDE_FADE = 16;
    // Colours read on the frames (brightest pixel of the letters): the name a warm white
    // ("Nessa" 243,225,216, "Tarkleigh" 249,235,219), the labels ("Purchase Items" 240,235,221,
    // "Goodbye" 240,237,224) and the speech (234,225,221) near white. Under the mouse and
    // pressed: UNVERIFIED (no frame shows the mouse on a row), white and dimmer.
    public static final Color NAME_TEXT = new Color(246, 230, 217);
    public static final Color ROW_TEXT = new Color(240, 236, 222);
    public static final Color ROW_TEXT_HOVER = new Color(255, 255, 255);
    public static final Color ROW_TEXT_PRESSED = new Color(170, 164, 150);
    public static final Color SPEECH_TEXT = new Color(234, 225, 221);
    // The speech (frames: the text's lines from y 53 to 207, 22 px each, a divider, then the
    // middle of "Continue" at y 230, the body ending at 248).
    static final int SPEECH_TEXT_TOP = 53;
    static final int SPEECH_LINES = 7;
    static final int CONTINUE_GAP = 12;
    // A scripted speech opened with no list (the Dying Exile's) is short and cut off at its
    // end, so all of it shows at once, up to this many lines.
    private static final int ALONE_SPEECH_LINES = 12;
    public static final String NOT_YET = "Not yet";

    private static BufferedImage bar;
    private static BufferedImage wideBar;
    private static BufferedImage speechBar;
    private static BufferedImage textFade;
    private static BufferedImage divider;

    // The NPC talked to, or null while closed.
    private Npc npc;
    private OptionList list;
    private Speech speech;
    // Every list and speech made, kept for the next time (no picture made twice). A list is
    // kept per NPC and set of options shown.
    private final Map<String, OptionList> lists = new HashMap<>();
    private final Map<String, Speech> speeches = new HashMap<>();
    // The character's flags, which decide the options shown and which reading sets, and the
    // class whose texts are said.
    private final QuestFlags flags;
    private final CharacterClass characterClass;
    // The character whose bag a quest reward goes into (null: no reward can be taken).
    private final Player player;
    // The quest reward window open now (a QuestReward row picked), or null. It takes the
    // list's place: while it shows, every click is its own.
    private QuestRewardWindow reward;
    // Opens the sell window of a vendor (the zone's VendorSellPanel), or null: then "Sell
    // Items" answers like the other trade rows.
    private java.util.function.Consumer<Npc> sellItems;
    // Opens the purchase window of a vendor that has one (the zone's VendorBuyPanel: only
    // Tarkleigh's shop so far), or null: then "Purchase Items" answers NOT_YET.
    private java.util.function.Consumer<Npc> buyItems;

    public NpcTalkPanel(QuestFlags flags, CharacterClass characterClass) {
        this(flags, characterClass, null);
    }

    public NpcTalkPanel(QuestFlags flags, CharacterClass characterClass, Player player) {
        this.flags = flags;
        this.characterClass = characterClass;
        this.player = player;
        loadPictures();
    }

    public void setSellItems(java.util.function.Consumer<Npc> opener) {
        sellItems = opener;
    }

    public void setBuyItems(java.util.function.Consumer<Npc> opener) {
        buyItems = opener;
    }

    // Opens the NPC's option list (a speech that was showing goes).
    public void open(Npc talker) {
        closePanels();
        npc = talker;
        list = listFor(talker);
        list.show();
    }

    // The list of the options the flags show now (made the first time it is needed).
    private OptionList listFor(Npc talker) {
        List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(talker.getId(), flags);
        StringBuilder key = new StringBuilder(talker.getId());
        for (NpcTalk.Option option : shown) {
            key.append('|').append(option.row());
        }
        return lists.computeIfAbsent(key.toString(), k -> new OptionList(this, talker.getName(), shown));
    }

    // Opens a speech at once, with no option list (the Dying Exile's scripted talks): the
    // name on its bar, the text, and only the Goodbye row (no list to continue to).
    public void openSpeech(Npc talker, String title, String text) {
        closePanels();
        npc = talker;
        speech = speeches.computeIfAbsent(talker.getId() + "|alone|" + title + "|" + text,
                key -> new Speech(this, talker.getName(), title, text, false));
        speech.show();
    }

    public void close() {
        closePanels();
        npc = null;
    }

    private void closePanels() {
        if (list != null) {
            list.close();
        }
        if (speech != null) {
            speech.close();
        }
        if (reward != null) {
            reward.close();
        }
        list = null;
        speech = null;
        reward = null;
    }

    public boolean isOpen() {
        return npc != null || getReward() != null;
    }

    // The quest reward window open now, or null.
    public QuestRewardWindow getReward() {
        return reward != null && reward.isOpen() ? reward : null;
    }

    // Opens the reward window of an offer (T:questrewardoffers Id) with the items offered to
    // the character's class; the list or speech showing goes. Refused, showing nothing, when
    // the offer is unknown or already taken. Also the scenarios' way in, with no NPC.
    public boolean openReward(String offerId) {
        QuestRewards.Offer offer = QuestRewards.get().offer(offerId);
        if (offer == null) {
            System.out.println("Quest reward " + offerId + ": refused: no such offer");
            return false;
        }
        if (offer.isTaken(flags)) {
            System.out.println("Quest reward " + offerId + ": refused: already taken (" + offer.takenFlag() + " is set)");
            return false;
        }
        Npc talker = npc;
        closePanels();
        npc = talker;
        List<QuestRewards.Offered> items = offer.itemsFor(characterClass);
        String title = QuestLog.get().quest(offer.getQuestId()).getName();
        reward = new QuestRewardWindow(offer, items, title, flags, player == null ? new Inventory() : player.getInventory(),
                player, this::close);
        reward.show();
        StringBuilder shown = new StringBuilder();
        for (QuestRewards.Offered item : items) {
            shown.append(shown.length() == 0 ? "" : ", ").append(item.name()).append(item.isBuilt() ? "" : " (not built)");
        }
        System.out.println("Quest reward " + offerId + ": window opened for " + characterClass.getDisplayName() + ": "
                + shown);
        return true;
    }

    public Npc getNpc() {
        return npc;
    }

    public OptionList getList() {
        return list != null && list.isOpen() ? list : null;
    }

    public Speech getSpeech() {
        return speech != null && speech.isOpen() ? speech : null;
    }

    // The panel showing now (the reward window, the speech or the list), or null.
    private UiPanel shown() {
        if (getReward() != null) {
            return reward;
        }
        if (getSpeech() != null) {
            return speech;
        }
        return getList();
    }

    // The screen rectangle of the panel showing, or null while closed.
    public Rectangle bounds() {
        UiPanel panel = shown();
        return panel == null ? null : new Rectangle(panel.getLeft(), panel.getTop(), panel.getWidth(), panel.getHeight());
    }

    public boolean contains(int x, int y) {
        UiPanel panel = shown();
        return panel != null && panel.contains(x, y);
    }

    // A new left press: true if the window took it (anywhere on the panel showing). While the
    // reward window is open every press is taken: one outside it does nothing (it never walks
    // the player away from the choice); Escape or "Close" closes the window.
    public boolean press(int x, int y, long time) {
        UiPanel panel = shown();
        if (panel != null && panel == getReward()) {
            panel.press(x, y, time);
            return true;
        }
        return panel != null && panel.press(x, y, time);
    }

    public void update(int mouseX, int mouseY, boolean held, int wheel) {
        refreshList();
        UiPanel panel = shown();
        if (panel != null) {
            panel.update(mouseX, mouseY, held, wheel);
        }
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        UiPanel panel = shown();
        if (panel != null) {
            panel.draw(canvas, mouseX, mouseY);
        }
    }

    // While the list shows, it follows the flags: when a flag changes what fits, the list of
    // the options that fit now takes its place.
    private void refreshList() {
        OptionList showing = getList();
        if (showing == null || getSpeech() != null || getReward() != null || npc == null) {
            return;
        }
        List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(npc.getId(), flags);
        if (!shown.equals(showing.getOptions())) {
            showing.close();
            list = listFor(npc);
            list.show();
        }
    }

    // A row of the list was picked: reading it sets its flags, then its speech opens.
    private void choose(NpcTalk.Option option) {
        if (option.category() == NpcTalk.Category.Goodbye) {
            close();
            return;
        }
        NpcTalk.get().read(option, flags);
        // "Sell Items": the list closes and the vendor's sell window opens in its place.
        if (option.category() == NpcTalk.Category.SellItems && sellItems != null) {
            Npc vendor = npc;
            close();
            sellItems.accept(vendor);
            return;
        }
        // "Purchase Items" of a vendor with a shop window (Tarkleigh's): the same, the
        // purchase window in the list's place. The others still say NOT_YET below.
        if (option.category() == NpcTalk.Category.BuyItems && buyItems != null && VendorBuyPanel.hasShop(npc)) {
            Npc vendor = npc;
            close();
            buyItems.accept(vendor);
            return;
        }
        // A quest reward row opens its offer's reward window in the list's place.
        if (option.category() == NpcTalk.Category.QuestReward && option.offer() != null) {
            if (!openReward(option.offer())) {
                // Already taken (its row would be hidden by then): back to the list as it is now.
                list.close();
                list = listFor(npc);
                list.show();
            }
            return;
        }
        String text = option.category().isTrade() ? NOT_YET : NpcTalk.get().textFor(option.textKeys(), characterClass);
        if (text == null) {
            text = NOT_YET;
        }
        String speechText = text;
        String name = npc.getName();
        list.close();
        speech = speeches.computeIfAbsent(npc.getId() + "|r" + option.row(),
                key -> new Speech(this, name, option.title(), speechText, true));
        speech.show();
    }

    // "Continue": back to the list, as the flags show it now (an option that hid itself when
    // read is gone).
    private void backToList() {
        speech.close();
        speech = null;
        if (list != null) {
            list = listFor(npc);
            list.show();
        } else {
            close();
        }
    }

    // The option list: the title bar with the name, then one text row per option and Goodbye
    // last, the kinds of rows parted by dividers, all on one dark window body.
    public static class OptionList extends UiPanel {
        private final String name;
        // The NPC's options it lists (without Goodbye).
        private final List<NpcTalk.Option> shown;
        private final List<MenuRow> rows = new ArrayList<>();
        private final BufferedImage frame;
        private final boolean wide;

        private OptionList(NpcTalkPanel window, String name, List<NpcTalk.Option> shown) {
            this(window, name, shown, withGoodbye(shown), barFor(withGoodbye(shown)));
        }

        private OptionList(NpcTalkPanel window, String name, List<NpcTalk.Option> shown, List<NpcTalk.Option> options,
                           BufferedImage titleBar) {
            super(titleBar.getWidth(), rowTops(options)[options.size()], CENTRE_X - titleBar.getWidth() / 2, TOP);
            this.name = name;
            this.shown = List.copyOf(shown);
            wide = titleBar == wideBar;
            int[] tops = rowTops(options);
            for (int i = 0; i < options.size(); i++) {
                NpcTalk.Option option = options.get(i);
                rows.add(add(new MenuRow(this, BODY_INSET, tops[i], getWidth() - 2 * BODY_INSET, option,
                        () -> window.choose(option))));
            }
            frame = drawFrame(titleBar);
        }

        // Each row's top in the window, then the window's height: one row every ROW_HEIGHT,
        // GROUP_GAP more where the kind of row changes.
        public static int[] rowTops(List<NpcTalk.Option> options) {
            int[] tops = new int[options.size() + 1];
            int y = FIRST_ROW_TOP;
            for (int i = 0; i < options.size(); i++) {
                if (i > 0 && groupOf(options.get(i)) != groupOf(options.get(i - 1))) {
                    y += GROUP_GAP;
                }
                tops[i] = y;
                y += ROW_HEIGHT;
            }
            tops[options.size()] = y + BOTTOM_PAD;
            return tops;
        }

        // The kind of a row: the frames part talk (Nessa's "Introduction"), quest talk (her
        // "Lioneye's Watch", T:npctalk r5 Quests), the trade rows (Purchase and Sell Items
        // together) and Goodbye.
        static int groupOf(NpcTalk.Option option) {
            NpcTalk.Category category = option.category();
            return category.isTrade() ? NpcTalk.Category.BuyItems.getRank() : category.getRank();
        }

        private void show() {
            if (!isOpen()) {
                toggle();
            }
        }

        public String getName() {
            return name;
        }

        public List<NpcTalk.Option> getOptions() {
            return shown;
        }

        public List<MenuRow> getRows() {
            return rows;
        }

        public MenuRow row(String title) {
            for (MenuRow row : rows) {
                if (row.getOption().title().equals(title)) {
                    return row;
                }
            }
            return null;
        }

        // True if the title bar is the wide one.
        public boolean isWide() {
            return wide;
        }

        // The title bar on the screen (for the notes).
        @Override
        public Rectangle titleBarBounds() {
            BufferedImage titleBar = wide ? wideBar : bar;
            return new Rectangle(left, top, titleBar.getWidth(), titleBar.getHeight());
        }

        // The dividers on the screen, top to bottom (for the notes).
        public List<Rectangle> dividerBounds() {
            List<Rectangle> found = new ArrayList<>();
            for (int i = 1; i < rows.size(); i++) {
                if (groupOf(rows.get(i).getOption()) != groupOf(rows.get(i - 1).getOption())) {
                    found.add(new Rectangle(left + (getWidth() - divider.getWidth()) / 2, top + dividerY(i),
                            divider.getWidth(), divider.getHeight()));
                }
            }
            return found;
        }

        // The divider's top above row i: in the middle of the gap.
        private int dividerY(int i) {
            return rows.get(i).y - GROUP_GAP / 2 - divider.getHeight() / 2;
        }

        @Override
        public String describe() {
            return "npc option list";
        }

        @Override
        public void draw(Canvas canvas, int mouseX, int mouseY) {
            if (!isOpen()) {
                return;
            }
            canvas.drawImage(frame, left, top);
            super.draw(canvas, mouseX, mouseY);
        }

        // The body, the title bar with the name, and the dividers between the kinds of rows.
        private BufferedImage drawFrame(BufferedImage titleBar) {
            BufferedImage picture = ImageLoader.createCompatibleImage(getWidth(), getHeight(), Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            drawBody(canvas, titleBar.getHeight() / 2, getWidth(), getHeight() - titleBar.getHeight() / 2);
            canvas.drawImage(titleBar, 0, 0);
            drawName(canvas, name, getWidth());
            for (int i = 1; i < rows.size(); i++) {
                if (groupOf(rows.get(i).getOption()) != groupOf(rows.get(i - 1).getOption())) {
                    canvas.drawImage(divider, (getWidth() - divider.getWidth()) / 2, dividerY(i));
                }
            }
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }

        private static List<NpcTalk.Option> withGoodbye(List<NpcTalk.Option> options) {
            List<NpcTalk.Option> all = new ArrayList<>(options);
            all.add(NpcTalk.Option.windowRow("Goodbye", all.size()));
            return all;
        }

        // The narrow bar if every label fits the narrow window's rows, else the wide one.
        private static BufferedImage barFor(List<NpcTalk.Option> options) {
            int widest = 0;
            for (NpcTalk.Option option : options) {
                widest = Math.max(widest, MenuRow.labelWidth(option.title()));
            }
            return widest <= bar.getWidth() - 2 * BODY_INSET - 2 * LABEL_MARGIN ? bar : wideBar;
        }
    }

    // One option as a line of text across the window's body: normal, hover (white) and
    // pressed (dimmer, a pixel lower). A click counts when the button is let go over it.
    public static class MenuRow extends UiControl {
        private final NpcTalk.Option option;
        private final Runnable onClick;
        private final BufferedImage[] looks = new BufferedImage[3];
        private boolean armed;
        private boolean hovered;
        private boolean held;

        private MenuRow(UiPanel panel, int x, int y, int width, NpcTalk.Option option, Runnable onClick) {
            super(panel, x, y, width, ROW_HEIGHT);
            this.option = option;
            this.onClick = onClick;
            looks[UiButton.Look.NORMAL.ordinal()] = drawLook(ROW_TEXT, 0);
            looks[UiButton.Look.HOVER.ordinal()] = drawLook(ROW_TEXT_HOVER, 0);
            looks[UiButton.Look.PRESSED.ordinal()] = drawLook(ROW_TEXT_PRESSED, 1);
        }

        public NpcTalk.Option getOption() {
            return option;
        }

        public String getLabel() {
            return option.title();
        }

        // A quest row (T:npctalk Category); the game draws no marker before it (the frames'
        // quest rows, Nessa's "Lioneye's Watch" and Bestel's "The Medicine Chest", have none).
        public boolean isMarked() {
            return option.category().isMarked();
        }

        public UiButton.Look getLook() {
            if (armed && hovered && held) {
                return UiButton.Look.PRESSED;
            }
            return hovered ? UiButton.Look.HOVER : UiButton.Look.NORMAL;
        }

        @Override
        public String describe() {
            return "row " + option.title();
        }

        @Override
        protected void press(int pointX, int pointY) {
            armed = true;
            held = true;
            hovered = true;
        }

        @Override
        protected void update(int mouseX, int mouseY, boolean held) {
            this.held = held;
            hovered = contains(mouseX, mouseY);
            if (armed && !held) {
                armed = false;
                if (hovered) {
                    onClick.run();
                }
            }
        }

        @Override
        protected void reset() {
            armed = false;
            hovered = false;
            held = false;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY) {
            canvas.drawImage(looks[getLook().ordinal()], screenX(), screenY());
        }

        static int labelWidth(String label) {
            return UiText.width(label, ROW_TEXT_SIZE);
        }

        private BufferedImage drawLook(Color colour, int shift) {
            // Two pixels more under and right of the row for the label's shadow.
            BufferedImage picture = ImageLoader.createCompatibleImage(width + 2, height + 2, Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            canvas.setFontSize(ROW_TEXT_SIZE);
            int x = (width - labelWidth(option.title())) / 2 + shift;
            UiText.drawShadowed(canvas, option.title(), x, ROW_BASELINE + shift, colour);
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }
    }

    // The speech: the NPC's name on its bar, the text scrolling on its backing, a divider and
    // the Continue row at the bottom (Goodbye alone for a speech with no list), all on one dark
    // window body. A speech of the list is always as tall as the frames' (its text area holds
    // SPEECH_LINES); one with no list as tall as its text.
    public static class Speech extends UiPanel {
        private final String name;
        private final String title;
        private final String text;
        private final UiList lines;
        private final MenuRow continueRow;
        private final MenuRow goodbyeRow;
        private final BufferedImage frame;

        // withContinue: false for a speech opened with no list (only Goodbye under the text).
        private Speech(NpcTalkPanel window, String name, String title, String text, boolean withContinue) {
            super(speechBar.getWidth(), heightFor(text, withContinue), CENTRE_X - speechBar.getWidth() / 2, TOP);
            this.name = name;
            this.title = title;
            this.text = text;
            int listWidth = getWidth() - 2 * BODY_INSET;
            // The scrollbar only when the text doesn't fit (the game's window has none then).
            lines = add(new UiList(this, BODY_INSET, SPEECH_TEXT_TOP - UiList.padding(), listWidth,
                    visibleLines(text, withContinue), entries(text), false, true, ROW_TEXT_SIZE, ROW_HEIGHT));
            for (int i = 0; i < lines.getLineCount(); i++) {
                lines.setLineLook(i, SPEECH_TEXT, null, null);
            }
            int textBottom = SPEECH_TEXT_TOP + areaLines(text, withContinue) * ROW_HEIGHT;
            int rowTop = textBottom + CONTINUE_GAP;
            NpcTalk.Option row = NpcTalk.Option.windowRow(withContinue ? "Continue" : "Goodbye", 0);
            MenuRow only = add(new MenuRow(this, BODY_INSET, rowTop, listWidth, row,
                    withContinue ? window::backToList : window::close));
            continueRow = withContinue ? only : null;
            goodbyeRow = withContinue ? null : only;
            frame = drawFrame(textBottom, textBottom + CONTINUE_GAP / 2);
        }

        // Always from the first line, as the game starts every text it shows at its top.
        private void show() {
            lines.scrollTo(0);
            if (!isOpen()) {
                toggle();
            }
        }

        // The NPC's name, on the bar.
        public String getName() {
            return name;
        }

        // The option picked (the Dying Exile's speech: his name).
        @Override
        public String getTitle() {
            return title;
        }

        public String getText() {
            return text;
        }

        public UiList getLines() {
            return lines;
        }

        // The Continue row, or null in a speech opened with no list.
        public MenuRow getContinueButton() {
            return continueRow;
        }

        // The Goodbye row of a speech opened with no list, or null (the list's own speeches end
        // on Continue alone, as the game's do; Goodbye is the list's last row).
        public MenuRow getGoodbyeButton() {
            return goodbyeRow;
        }

        // The row under the text (Continue, or Goodbye with no list).
        public MenuRow getBottomRow() {
            return continueRow != null ? continueRow : goodbyeRow;
        }

        // The divider over the bottom row, on the screen (for the notes).
        public Rectangle dividerBounds() {
            MenuRow row = getBottomRow();
            return new Rectangle(left + (getWidth() - divider.getWidth()) / 2, row.bounds().y - CONTINUE_GAP / 2
                    - divider.getHeight() / 2, divider.getWidth(), divider.getHeight());
        }

        // The text area on the screen (the NPCTextFade backing's box).
        public Rectangle textAreaBounds() {
            int textBottom = getBottomRow().bounds().y - top - CONTINUE_GAP;
            return new Rectangle(left + BODY_INSET + 1, top + SPEECH_TEXT_TOP, getWidth() - 2 * BODY_INSET - 2,
                    textBottom - SPEECH_TEXT_TOP);
        }

        // Paragraphs of the text (split at the table's blank lines).
        public int paragraphs() {
            return text.split(NpcTalk.PARAGRAPH_BREAK).length;
        }

        @Override
        public String describe() {
            return "npc speech";
        }

        @Override
        public void draw(Canvas canvas, int mouseX, int mouseY) {
            if (!isOpen()) {
                return;
            }
            canvas.drawImage(frame, left, top);
            super.draw(canvas, mouseX, mouseY);
        }

        // The body, the text's backing, the bar with the name and the divider over the row.
        private BufferedImage drawFrame(int textBottom, int dividerY) {
            BufferedImage picture = ImageLoader.createCompatibleImage(getWidth(), getHeight(), Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            drawBody(canvas, speechBar.getHeight() / 2, getWidth(), getHeight() - speechBar.getHeight() / 2);
            graphics.setComposite(AlphaComposite.SrcOver.derive(TEXT_FADE_STRENGTH));
            canvas.drawImage(fadeBacking(getWidth() - 2 * BODY_INSET - 2, textBottom - SPEECH_TEXT_TOP), BODY_INSET + 1,
                    SPEECH_TEXT_TOP);
            graphics.setComposite(AlphaComposite.SrcOver);
            canvas.drawImage(speechBar, 0, 0);
            drawName(canvas, name, getWidth());
            canvas.drawImage(divider, (getWidth() - divider.getWidth()) / 2, dividerY - divider.getHeight() / 2);
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }

        // The list's entries: each paragraph, with an empty entry (a blank line) between two.
        private static List<String> entries(String text) {
            List<String> entries = new ArrayList<>();
            String[] paragraphs = text.split(NpcTalk.PARAGRAPH_BREAK);
            for (int i = 0; i < paragraphs.length; i++) {
                if (i > 0) {
                    entries.add("");
                }
                entries.add(paragraphs[i]);
            }
            return entries;
        }

        // Lines the text takes in the speech's list.
        private static int lineCount(String text) {
            int width = UiList.textWidthFor(speechBar.getWidth() - 2 * BODY_INSET);
            int count = 0;
            for (String entry : entries(text)) {
                count += Math.max(1, UiText.wrap(entry, width, ROW_TEXT_SIZE).size());
            }
            return count;
        }

        // Every line of a short text; a long one scrolls.
        private static int visibleLines(String text, boolean withContinue) {
            return Math.min(withContinue ? SPEECH_LINES : ALONE_SPEECH_LINES, lineCount(text));
        }

        // Lines of room the text area has: always SPEECH_LINES in a speech of the list.
        private static int areaLines(String text, boolean withContinue) {
            return withContinue ? SPEECH_LINES : visibleLines(text, false);
        }

        private static int heightFor(String text, boolean withContinue) {
            return SPEECH_TEXT_TOP + areaLines(text, withContinue) * ROW_HEIGHT + CONTINUE_GAP + ROW_HEIGHT + BOTTOM_PAD;
        }
    }

    // The window body from y down to its bottom, between the bar's pointed ends: the dark
    // see-through fill and a 1 px bronze rim.
    private static void drawBody(Canvas canvas, int y, int width, int height) {
        canvas.drawRectangle(BODY_INSET, y, width - 2 * BODY_INSET, height, BODY_FILL);
        canvas.drawRectangleOutline(BODY_INSET, y, width - 2 * BODY_INSET, height, 1, BODY_RIM);
    }

    // The NPC's name centred on the title bar.
    private static void drawName(Canvas canvas, String name, int width) {
        canvas.setFontSize(NAME_TEXT_SIZE);
        UiText.drawShadowed(canvas, name, (width - UiText.width(name, NAME_TEXT_SIZE)) / 2, NAME_BASELINE, NAME_TEXT);
    }

    // A dark backing of that size made from NPCTextFade (a dark band fading out on one side):
    // the fade at the top and at the bottom, its darkest colour between them, the ends faded.
    private static BufferedImage fadeBacking(int width, int height) {
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        int fade = Math.min(FADE_DEPTH, height / 2);
        int pieceHeight = textFade.getHeight();
        // The piece's dark end is its top: drawn as it is at the bottom, upside down at the top.
        canvas.drawImage(textFade, 0, height - fade, width, fade);
        graphics.drawImage(textFade, 0, fade, width, 0, 0, 0, textFade.getWidth(), pieceHeight, null);
        if (height > 2 * fade) {
            canvas.drawRectangle(0, fade, width, height - 2 * fade, new Color(textFade.getRGB(textFade.getWidth() / 2, 0), true));
        }
        float side = Math.min(0.45f, (float) TEXT_SIDE_FADE / width);
        graphics.setComposite(AlphaComposite.DstIn);
        graphics.setPaint(new LinearGradientPaint(0, 0, width, 0, new float[]{0f, side, 1f - side, 1f},
                new Color[]{new Color(0, 0, 0, 0), Color.BLACK, Color.BLACK, new Color(0, 0, 0, 0)}));
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // The game's pieces at PICTURE_SCALE, scaled once.
    private static synchronized void loadPictures() {
        if (bar != null) {
            return;
        }
        bar = scaledPiece("NPCMenuBar");
        wideBar = scaledPiece("NPCMenuBarWide");
        speechBar = scaledPiece("NPCSpeechBar");
        divider = scaledPiece("NPCDivider");
        textFade = darkEndOnTop(scaledPiece("NPCTextFade"));
    }

    private static BufferedImage scaledPiece(String name) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        UiPanel.countPicture();
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * PICTURE_SCALE),
                (int) Math.round(image.getHeight() * PICTURE_SCALE));
    }

    // The fade piece with its darkest (most opaque) row at the top.
    private static BufferedImage darkEndOnTop(BufferedImage piece) {
        int middle = piece.getWidth() / 2;
        int topAlpha = piece.getRGB(middle, 0) >>> 24;
        int bottomAlpha = piece.getRGB(middle, piece.getHeight() - 1) >>> 24;
        if (topAlpha >= bottomAlpha) {
            return piece;
        }
        BufferedImage flipped = ImageLoader.createCompatibleImage(piece.getWidth(), piece.getHeight(), Transparency.TRANSLUCENT);
        Graphics2D graphics = flipped.createGraphics();
        graphics.drawImage(piece, 0, piece.getHeight(), piece.getWidth(), 0, 0, 0, piece.getWidth(), piece.getHeight(), null);
        graphics.dispose();
        return flipped;
    }
}
