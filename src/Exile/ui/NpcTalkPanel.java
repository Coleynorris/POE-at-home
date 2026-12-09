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

// The talk window of an NPC, as PoE 1 shows it: one dark, see-through window at the top
// centre of the screen, its title bar (a menu bar) holding the NPC's name, its options under
// it, one per menu bar (NPCMenuBar, or NPCMenuBarWide when a label doesn't fit), bars
// separated by NPCDivider; quest rows carry a gold marker and the row under the mouse lights
// up. Picking a talk or quest option replaces the list by the speech window: the option's
// title on NPCSpeechBar, the text on the NPCTextFade backing in a scrolling list (always from
// its first line), then the "Continue" (back to the list) and "Goodbye" (closes) rows at the
// window's bottom. "Goodbye", Escape, walking away or opening the inventory close everything.
// The list holds only the options the character's quest flags show (NpcTalk.optionsOf), and
// follows them while open; picking an option sets the flags it sets when read.
// Both parts are frameless panels of the UI kit, so a click on them is theirs (it never walks
// the player). The game's pictures are drawn at PICTURE_SCALE and every picture is made once
// (per NPC for the list, per option for a speech).
public class NpcTalkPanel {
    // The menu pictures at 68 % of their atlas size: a 28 px label sits inside the 48 px bar.
    public static final double PICTURE_SCALE = 0.68;
    // The window's middle and top on the 1920x1080 screen (TODO D02: about y = 150,
    // unverified; the spec allows 100 to 220). At 100, the list of a vendor (7 rows) ends
    // above the name label of an NPC standing just below the player; the game hangs its
    // window higher still, from the top edge.
    public static final int CENTRE_X = Config.GAME_WIDTH / 2;
    public static final int TOP = 100;
    private static final String ART = "poe/ui/npc/";
    // The free middle of the narrow menu bar, between the iron handles at its ends (atlas
    // pixels, measured on the picture): a label wider than that needs the wide bar.
    private static final int BAR_FREE = 200;
    // Room between two bars (the divider sits in its middle), and between the window's rim
    // and the bars.
    private static final int ROW_GAP = 4;
    private static final int BODY_PAD = 8;
    // The window's body: a dark brown-black the world shows through, with a thin bronze rim.
    private static final Color BODY_FILL = new Color(15, 12, 10, 200);
    private static final Color BODY_RIM = new Color(132, 98, 52);
    // The speech's NPCTextFade backing is laid over the body at this strength.
    private static final float TEXT_FADE_STRENGTH = 0.6f;
    private static final int FADE_DEPTH = 24;
    private static final int TEXT_SIDE_FADE = 16;
    // The labels: light stone grey, brighter under the mouse, dimmer while pressed.
    private static final Color ROW_TEXT = new Color(214, 206, 190);
    private static final Color ROW_TEXT_HOVER = new Color(255, 252, 240);
    private static final Color ROW_TEXT_PRESSED = new Color(170, 160, 142);
    private static final Color PRESSED_SHADE = new Color(0, 0, 0, 110);
    // The quest marker: a small gold diamond before the label.
    private static final int MARKER_SIZE = 16;
    private static final int MARKER_GAP = 10;
    private static final Color MARKER_GOLD = new Color(240, 196, 92);
    private static final Color MARKER_RIM = new Color(70, 44, 12);
    // Hover: the bar's pixels made twice as bright, with a light rim round its plate (the
    // game lights the row under the mouse strongly).
    private static final double HOVER_BRIGHTNESS = 2.0;
    private static final Color HOVER_RIM = new Color(255, 236, 190, 210);
    // The speech: lines shown at most before it scrolls (a shorter text shows all its lines,
    // so the window is only as tall as its text), room round the text.
    private static final int SPEECH_LINES = 8;
    // A scripted speech opened with no list (the Dying Exile's) is short and cut off at its
    // end, so all of it shows at once, up to this many lines.
    private static final int ALONE_SPEECH_LINES = 12;
    // ... and hangs higher (nearer the top edge, as the game's window does), so its bottom
    // stays above the name label of the NPC lying just below the player: the Dying Exile's
    // 10-line weapon speech ends at y = 572, his label starts at about 587.
    public static final int ALONE_TOP = 64;
    private static final int SPEECH_SIDE = 18;
    public static final String NOT_YET = "Not yet";

    private static BufferedImage bar;
    private static BufferedImage wideBar;
    private static BufferedImage barBright;
    private static BufferedImage wideBarBright;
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
    // title on its bar, the text, and only the Goodbye row (no list to continue to).
    public void openSpeech(Npc talker, String title, String text) {
        closePanels();
        npc = talker;
        speech = speeches.computeIfAbsent(talker.getId() + "|alone|" + title + "|" + text,
                key -> new Speech(this, title, text, false));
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
        list.close();
        speech = speeches.computeIfAbsent(npc.getId() + "|r" + option.row(),
                key -> new Speech(this, option.title(), speechText, true));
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

    // The option list: the title bar with the name, then one menu bar per option and Goodbye
    // last, all on one dark window body.
    public static class OptionList extends UiPanel {
        private final String name;
        // The NPC's options it lists (without Goodbye).
        private final List<NpcTalk.Option> shown;
        private final List<MenuRow> rows = new ArrayList<>();
        private final BufferedImage frame;
        private final boolean wide;

        private OptionList(NpcTalkPanel window, String name, List<NpcTalk.Option> shown) {
            this(window, name, shown, withGoodbye(shown));
        }

        private OptionList(NpcTalkPanel window, String name, List<NpcTalk.Option> shown, List<NpcTalk.Option> options) {
            super(barFor(options).getWidth() + 2 * BODY_PAD, heightFor(options),
                    CENTRE_X - (barFor(options).getWidth() + 2 * BODY_PAD) / 2, TOP);
            this.name = name;
            this.shown = List.copyOf(shown);
            wide = barFor(options) == wideBar;
            BufferedImage[] looks = wide ? new BufferedImage[]{wideBar, wideBarBright} : new BufferedImage[]{bar, barBright};
            int y = looks[0].getHeight() + ROW_GAP;
            for (NpcTalk.Option option : options) {
                rows.add(add(new MenuRow(this, BODY_PAD, y, looks, option, () -> window.choose(option))));
                y += looks[0].getHeight() + ROW_GAP;
            }
            frame = drawFrame(looks[0]);
        }

        private static int heightFor(List<NpcTalk.Option> options) {
            int rowHeight = barFor(options).getHeight();
            return rowHeight + ROW_GAP + options.size() * (rowHeight + ROW_GAP) - ROW_GAP + BODY_PAD;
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

        // True if the bars are the wide ones.
        public boolean isWide() {
            return wide;
        }

        // The title bar on the screen (for the notes).
        public Rectangle titleBarBounds() {
            return new Rectangle(left, top, getWidth(), rows.get(0).bounds().height);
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

        // The body, the title bar with the name, and the dividers between the rows.
        private BufferedImage drawFrame(BufferedImage rowBar) {
            BufferedImage picture = ImageLoader.createCompatibleImage(getWidth(), getHeight(), Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            int barHeight = rowBar.getHeight();
            drawBody(canvas, barHeight / 2, getWidth(), getHeight() - barHeight / 2);
            canvas.drawImage(rowBar, 0, 0, getWidth(), barHeight);
            drawCentred(canvas, graphics, name, getWidth(), barHeight, UiText.GOLD);
            for (int i = 1; i < rows.size(); i++) {
                int y = rows.get(i).y - ROW_GAP / 2 - divider.getHeight() / 2;
                canvas.drawImage(divider, (getWidth() - divider.getWidth()) / 2, y);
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

        // The narrow bar if every label fits on it, else the wide one, so the rows line up.
        private static BufferedImage barFor(List<NpcTalk.Option> options) {
            int widest = 0;
            for (NpcTalk.Option option : options) {
                widest = Math.max(widest, MenuRow.labelWidth(option));
            }
            return widest <= BAR_FREE * PICTURE_SCALE ? bar : wideBar;
        }
    }

    // One option on a menu bar: normal, hover (the bar twice as bright with a light rim, a
    // white label) and pressed (darker, the label a pixel lower). A click counts when the
    // button is let go over it.
    public static class MenuRow extends UiControl {
        private final NpcTalk.Option option;
        private final Runnable onClick;
        private final BufferedImage[] looks = new BufferedImage[3];
        private boolean armed;
        private boolean hovered;
        private boolean held;

        private MenuRow(UiPanel panel, int x, int y, BufferedImage[] bars, NpcTalk.Option option, Runnable onClick) {
            super(panel, x, y, bars[0].getWidth(), bars[0].getHeight());
            this.option = option;
            this.onClick = onClick;
            looks[UiButton.Look.NORMAL.ordinal()] = drawLook(bars[0], ROW_TEXT, false, false);
            looks[UiButton.Look.HOVER.ordinal()] = drawLook(bars[1], ROW_TEXT_HOVER, false, true);
            looks[UiButton.Look.PRESSED.ordinal()] = drawLook(bars[0], ROW_TEXT_PRESSED, true, false);
        }

        public NpcTalk.Option getOption() {
            return option;
        }

        public String getLabel() {
            return option.title();
        }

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

        // The label's width with its marker.
        static int labelWidth(NpcTalk.Option option) {
            int marker = option.category().isMarked() ? MARKER_SIZE + MARKER_GAP : 0;
            return marker + UiText.width(option.title());
        }

        private BufferedImage drawLook(BufferedImage barPicture, Color colour, boolean pressed, boolean lit) {
            BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            canvas.drawImage(barPicture, 0, 0);
            if (pressed) {
                canvas.drawRectangle(8, 6, width - 16, height - 12, PRESSED_SHADE);
            }
            if (lit) {
                // Round the plate, inside the bar's pointed ends.
                canvas.drawRectangleOutline(10, 4, width - 20, height - 9, 2, HOVER_RIM);
            }
            canvas.setFontSize(UiText.TEXT_SIZE);
            FontMetrics font = graphics.getFontMetrics();
            int shift = pressed ? 1 : 0;
            int x = (width - labelWidth(option)) / 2 + shift;
            int baseline = (height - font.getAscent() - font.getDescent()) / 2 + font.getAscent() + shift;
            if (isMarked()) {
                drawMarker(graphics, x + MARKER_SIZE / 2, height / 2 + shift);
                x += MARKER_SIZE + MARKER_GAP;
            }
            UiText.drawShadowed(canvas, option.title(), x, baseline, colour);
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }

        // A gold diamond with a dark rim, centred on (x, y).
        private static void drawMarker(Graphics2D graphics, int x, int y) {
            int half = MARKER_SIZE / 2;
            Polygon diamond = new Polygon(new int[]{x, x + half, x, x - half}, new int[]{y - half, y, y + half, y}, 4);
            graphics.setColor(MARKER_GOLD);
            graphics.fillPolygon(diamond);
            graphics.setColor(MARKER_RIM);
            graphics.setStroke(new BasicStroke(2f));
            graphics.drawPolygon(diamond);
        }
    }

    // The speech: the title on its bar, the text scrolling on its backing, then the Continue
    // and Goodbye rows at the bottom, all on one dark window body as tall as its text.
    public static class Speech extends UiPanel {
        private final String title;
        private final String text;
        private final UiList lines;
        private final MenuRow continueRow;
        private final MenuRow goodbyeRow;
        private final BufferedImage frame;

        // withContinue: false for a speech opened with no list (only Goodbye under the text).
        private Speech(NpcTalkPanel window, String title, String text, boolean withContinue) {
            super(speechBar.getWidth(), heightFor(text, withContinue), CENTRE_X - speechBar.getWidth() / 2,
                    withContinue ? TOP : ALONE_TOP);
            this.title = title;
            this.text = text;
            int listTop = speechBar.getHeight() + BODY_PAD;
            // The scrollbar only when the text doesn't fit (the game's window has none then).
            lines = add(new UiList(this, SPEECH_SIDE, listTop, getWidth() - 2 * SPEECH_SIDE,
                    visibleLines(text, withContinue), entries(text), false, true));
            int rowsTop = listTop + lines.bounds().height + BODY_PAD;
            int rowLeft = (getWidth() - bar.getWidth()) / 2;
            BufferedImage[] looks = {bar, barBright};
            int goodbyeTop = rowsTop;
            if (withContinue) {
                continueRow = add(new MenuRow(this, rowLeft, rowsTop, looks,
                        NpcTalk.Option.windowRow("Continue", 0), window::backToList));
                goodbyeTop += bar.getHeight() + ROW_GAP;
            } else {
                continueRow = null;
            }
            goodbyeRow = add(new MenuRow(this, rowLeft, goodbyeTop, looks,
                    NpcTalk.Option.windowRow("Goodbye", 1), window::close));
            frame = drawFrame(listTop, lines.bounds().height, withContinue ? goodbyeTop - ROW_GAP / 2 : -1);
        }

        // Always from the first line, as the game starts every text it shows at its top.
        private void show() {
            lines.scrollTo(0);
            if (!isOpen()) {
                toggle();
            }
        }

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

        public MenuRow getGoodbyeButton() {
            return goodbyeRow;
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

        // The body, the text's backing, the title bar with the title and the divider between
        // the two rows (dividerY < 0: one row, no divider).
        private BufferedImage drawFrame(int textTop, int textHeight, int dividerY) {
            BufferedImage picture = ImageLoader.createCompatibleImage(getWidth(), getHeight(), Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            drawBody(canvas, speechBar.getHeight() / 2, getWidth(), getHeight() - speechBar.getHeight() / 2);
            graphics.setComposite(AlphaComposite.SrcOver.derive(TEXT_FADE_STRENGTH));
            canvas.drawImage(fadeBacking(getWidth() - 2, textHeight), 1, textTop);
            graphics.setComposite(AlphaComposite.SrcOver);
            canvas.drawImage(speechBar, 0, 0);
            drawCentred(canvas, graphics, title, getWidth(), speechBar.getHeight(), UiText.GOLD);
            if (dividerY >= 0) {
                canvas.drawImage(divider, (getWidth() - divider.getWidth()) / 2, dividerY - divider.getHeight() / 2);
            }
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
            int width = UiList.textWidthFor(speechBar.getWidth() - 2 * SPEECH_SIDE);
            int count = 0;
            for (String entry : entries(text)) {
                count += Math.max(1, UiText.wrap(entry, width).size());
            }
            return count;
        }

        // Every line of a short text; a long one scrolls.
        private static int visibleLines(String text, boolean withContinue) {
            return Math.min(withContinue ? SPEECH_LINES : ALONE_SPEECH_LINES, lineCount(text));
        }

        // One row (Goodbye) without Continue, else two.
        private static int heightFor(String text, boolean withContinue) {
            int rows = withContinue ? 2 : 1;
            return speechBar.getHeight() + BODY_PAD + UiList.heightFor(visibleLines(text, withContinue)) + BODY_PAD
                    + rows * bar.getHeight() + (rows - 1) * ROW_GAP + BODY_PAD;
        }
    }

    // The window body from y down to its bottom: the dark see-through fill and a 1 px bronze rim.
    private static void drawBody(Canvas canvas, int y, int width, int height) {
        canvas.drawRectangle(0, y, width, height, BODY_FILL);
        canvas.drawRectangleOutline(0, y, width, height, 1, BODY_RIM);
    }

    // A text in gold, centred on a bar of that size.
    private static void drawCentred(Canvas canvas, Graphics2D graphics, String text, int width, int height, Color colour) {
        canvas.setFontSize(UiText.TEXT_SIZE);
        FontMetrics font = graphics.getFontMetrics();
        int baseline = (height - font.getAscent() - font.getDescent()) / 2 + font.getAscent();
        UiText.drawShadowed(canvas, text, (width - canvas.getTextWidth(text)) / 2, baseline, colour);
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

    // The game's pieces at PICTURE_SCALE, scaled once; the hover bars brightened once.
    private static synchronized void loadPictures() {
        if (bar != null) {
            return;
        }
        bar = scaledPiece("NPCMenuBar");
        wideBar = scaledPiece("NPCMenuBarWide");
        speechBar = scaledPiece("NPCSpeechBar");
        divider = scaledPiece("NPCDivider");
        textFade = darkEndOnTop(scaledPiece("NPCTextFade"));
        barBright = brightened(bar);
        wideBarBright = brightened(wideBar);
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

    private static BufferedImage brightened(BufferedImage piece) {
        BufferedImage bright = ImageLoader.toCompatibleImage(piece);
        for (int y = 0; y < bright.getHeight(); y++) {
            for (int x = 0; x < bright.getWidth(); x++) {
                int argb = bright.getRGB(x, y);
                int r = Math.min(255, (int) Math.round(((argb >> 16) & 0xFF) * HOVER_BRIGHTNESS));
                int g = Math.min(255, (int) Math.round(((argb >> 8) & 0xFF) * HOVER_BRIGHTNESS));
                int b = Math.min(255, (int) Math.round((argb & 0xFF) * HOVER_BRIGHTNESS));
                bright.setRGB(x, y, (argb & 0xFF000000) | (r << 16) | (g << 8) | b);
            }
        }
        return bright;
    }
}
