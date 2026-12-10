package Exile.ui;

import Exile.world.AreaDefinition;
import Exile.world.AreaGraph;
import Exile.GameFiles;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.world.WaypointState;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The world panel (U, TODO D08): the game's Act 1 map picture (WorldPanelMapAct1) with a pin
// per area, dashed lines between connected areas and the player's figure over the area he is
// in; under the map the quest strip (QuestStrip: a quest frame with its icon per quest) and,
// in a box under it, the selected quest's name and text. It is the quest journal's panel with
// the map on top: the quests follow the journal's rules (QuestJournalPanel).
// A pin's icon says what the character knows of the area: the town, an activated waypoint, a
// waypoint entered but not activated, an entered area, or one never entered. The mouse on a
// pin draws its highlighted icon, the links touching it in their highlighted dashes, and a
// label with the area's name and its monster level ("Town" for the town).
// Opened by U it only shows (as in the game, a click on a pin does nothing); opened for travel
// (openForTravel, the waypoint stone in the next slice) a click on an activated waypoint's pin
// travels there through the loading screen.
// Laid out as the real panel at 1080p (spec 121: YouTube LkXlaR_YS_M at 1:15, the Act 1 map
// open at the Coast's waypoint): docked at the top left as the stash, the title bar with the
// world medallion (IconWorldPanel) and "World" in small capitals, the "Part 1" and "Act 1"
// tabs over the map (the only ones: the other acts and parts are left out), the map at 68 % of
// its atlas size, the pins at half theirs. The map, the pins and the tabs are read and scaled
// once per game (prepare), never on later opens or frames.
public class WorldPanel extends QuestJournalPanel {
    // clientstrings r191 WorldPanelTitle, r193 WorldPanelPart "Part {0}", r192 WorldPanelAct "Act {0}".
    public static final String TITLE = "World";
    public static final String PART = "Part 1";
    public static final String ACT = "Act 1";
    // The hover label's second line: clientstrings r742 WorldPanelPinPopupMonsterLevel (the
    // frame's "Monster level: 5" on The Submerged Passage) and r743 WorldPanelPinPopupTown.
    public static final String MONSTER_LEVEL = "Monster level: {0}";
    public static final String TOWN = "Town";
    public static final String NOT_BUILT = "(not built yet)";
    // The map at 68 % of its atlas size: 614 x 388 (the frame's map 606 x 387).
    public static final double PICTURE_SCALE = 0.68;
    // The pins at half their atlas size: the frame's rings are 24 px (48 in the atlas); the
    // links' dashes and the label's waypoint icon go with them.
    public static final double PIN_SCALE = 0.5;
    // The player's figure: 12 x 19 px on the frame (WorldPanelPlayerIcon 26 x 45).
    public static final double FIGURE_SCALE = 0.45;
    // Its feet 3 px above the centre of the pin it stands on, as on the frame.
    private static final int FIGURE_ABOVE = 3;
    private static final String ART = "poe/ui/world/WorldPanel";
    private static final String PINS = "areas/act1_pins.txt";
    // The map picture's atlas size (WorldPanelMapAct1).
    private static final int MAP_PICTURE_WIDTH = 903;
    private static final int MAP_PICTURE_HEIGHT = 571;
    private static final int MAP_WIDTH = scaled(MAP_PICTURE_WIDTH);
    private static final int MAP_HEIGHT = scaled(MAP_PICTURE_HEIGHT);
    // The frame's boxes: the window 662 px wide from the top left (as the stash window), the
    // map's corner at (31, 168), the quest strip's at (37, 558), the text box at (30, 676) 610
    // px wide (three lines of the kit's 28 px text; the frame's box is 147 px high).
    public static final int WIDTH = 662;
    private static final int LEFT = 0;
    private static final int TOP = 0;
    private static final int MAP_X = 31;
    private static final int MAP_Y = 168;
    private static final int STRIP_X = 37;
    private static final int STRIP_Y = 558;
    private static final int TEXT_X = 30;
    private static final int TEXT_Y = 676;
    private static final int TEXT_WIDTH = 610;
    // Three lines of the kit's text: 136 px against the frame's 147; a longer text scrolls.
    private static final int TEXT_LINES = 3;
    // Under the box the window goes on to the frame's bottom (856 px, its ornament ends near 848).
    private static final int BOTTOM_GAP = 44;
    private static final int HEIGHT = TEXT_Y + UiList.heightFor(TEXT_LINES) + BOTTOM_GAP;
    // The list part of the layout is the strip's place (makeList puts the strip there).
    private static final Layout LAYOUT = new Layout(STRIP_X, STRIP_Y, QuestStrip.WIDTH, 2, false, TEXT_X, TEXT_Y,
            TEXT_WIDTH, TEXT_LINES);
    // The text box: the quest's name, then its text, in the frame's colours.
    public static final Color TEXT_NAME = new Color(222, 196, 154);
    public static final Color TEXT_BODY = new Color(130, 99, 72);
    // The title, as the stash's: the medallion over the bar's middle (piece column 432 on the
    // bar), "World" in dark small capitals, its baseline on the bar's row 111.
    private static final String MEDALLION = "poe/ui/world/IconWorldPanel";
    private static final int MEDALLION_X = 432;
    private static final int TITLE_BASELINE = 111;
    // 24 px: the frame's 'WORLD' is 77 px wide (22 px, the stash's size, gave 68).
    public static final int TITLE_SIZE = 24;
    public static final Color TITLE_TEXT = new Color(20, 12, 6);
    // The close button: 27 px, its corner 19 px from the window's right edge and 55 from its top.
    private static final int CLOSE_SIZE = 27;
    private static final int CLOSE_RIGHT = 19;
    private static final int CLOSE_TOP = 55;
    // CLOSE_SIZE over the button picture's width, read on first use (0: not yet).
    private static double closeScale;
    // The tabs: "Part 1" on the game's WorldPanelDifficultyTabLabel (166 x 41) at 111 x 26 from
    // (165, 105), "Act 1" on the tab pieces (TabLabelLeft / Middle / Right) at 61 x 27 from
    // (152, 139), both in the frame's brown, their names 12.5 px capitals (17 px Dialog).
    public static final Rectangle PART_TAB = new Rectangle(165, 105, 111, 26);
    public static final Rectangle ACT_TAB = new Rectangle(152, 139, 61, 27);
    public static final Color TAB_TINT = new Color(150, 100, 60);
    public static final Color TAB_TEXT = new Color(240, 210, 150);
    private static final int TAB_TEXT_SIZE = 17;
    // The pins (48 x 48 in the atlas) and the player's figure (26 x 45).
    private static final int PIN_SIZE = pinScaled(48);
    // A link starts and ends this share of a pin's size from the pins' centres: on the ring's
    // rim (the icons' outer pixels are see-through).
    private static final double LINK_GAP = 0.42;
    // A never-entered area's pin is drawn darker, as the game's unreached pins read as dark discs.
    private static final float REVEALED_DIM = 0.7f;
    // A pin twin the atlas lacks is the normal icon 20 % brighter (the spec's rule).
    private static final float BRIGHTER = 1.2f;
    // The refusal line shows 2 s (120 updates at 60 per second).
    private static final int MESSAGE_UPDATES = 120;
    private static final int MESSAGE_GAP = 16;
    // The hover label: like the item tooltips, a near-black box with a bronze rim; the area's
    // name in the frame's light gold with the waypoint icon after it for a waypoint area
    // (WorldPanelWaypointIcon 32 x 37, as the frame's popup), its second line in the frame's white.
    private static final int LABEL_PAD = 10;
    private static final int ICON_GAP = 6;
    // Room between the mouse and the label: about a pin, so the label clears the hovered pin's
    // nearest neighbours.
    private static final int LABEL_FROM_MOUSE = 32;
    private static final Color LABEL_FILL = new Color(0, 0, 0, 225);
    private static final Color LABEL_RIM = new Color(132, 98, 52);
    public static final Color LABEL_NAME = new Color(240, 214, 160);
    public static final Color LABEL_LINE = new Color(235, 235, 235);

    // What a pin shows, with the atlas pictures of its normal and highlighted icon (null:
    // the atlas has no highlighted twin, the normal one is brightened).
    public enum PinState {
        TOWN("TownPinIcon", "TownHighlightedPinIcon"),
        ACTIVATED_WAYPOINT("ActivatedWaypointPinIcon", "ActivatedWaypointHighlightedPinIcon"),
        VISITED_WAYPOINT("VisitedWaypointPinIcon", null),
        VISITED("VisitedPinIcon", null),
        REVEALED("RevealedPinIcon", null);

        private final String picture;
        private final String highlighted;

        PinState(String picture, String highlighted) {
            this.picture = picture;
            this.highlighted = highlighted;
        }

        // The atlas piece's name ("WorldPanelTownPinIcon").
        public String pieceName() {
            return "WorldPanel" + picture;
        }

        public boolean hasHighlightedTwin() {
            return highlighted != null;
        }
    }

    // A pin as the screen shows it now: its area, state and centre (screen pixels).
    public record PinView(String areaId, String name, PinState state, int x, int y) {
    }

    // A pin's place on the map picture (atlas pixels).
    private record Pin(AreaDefinition area, int pictureX, int pictureY) {
        int x() {
            return (int) Math.round(pictureX * PICTURE_SCALE);
        }

        int y() {
            return (int) Math.round(pictureY * PICTURE_SCALE);
        }
    }

    // A link's highlighted dashes, drawn into a small picture once, and its place on the map.
    private record Overlay(BufferedImage picture, int x, int y) {
    }

    // Read and scaled on the first open, once per game.
    private static BufferedImage map;
    private static final Map<PinState, BufferedImage> pinIcons = new HashMap<>();
    private static final Map<PinState, BufferedImage> highlightedIcons = new HashMap<>();
    private static BufferedImage figure;
    private static BufferedImage waypointIcon;
    // The "Part 1" and "Act 1" tabs, drawn into one picture the size of the panel's tab rows.
    private static BufferedImage tabs;
    // Per area id: the highlighted dashes of the links touching its pin.
    private static final Map<String, List<Overlay>> highlightedLinks = new HashMap<>();
    private static List<Pin> pins;

    private final AreaGraph graph;
    private final WaypointState waypoints;
    private final String currentAreaId;
    private boolean travelMode;
    // The area a click asked to travel to, for the zone to take (takeTravel), or null.
    private String travelTarget;
    // The refusal line, its height on the screen and the updates it still shows.
    private String message;
    private int messageY;
    private int messageLeft;
    private Rectangle lastLabelBox;

    public WorldPanel(QuestFlags flags, AreaGraph graph, WaypointState waypoints, String currentAreaId) {
        super(TITLE, WIDTH, HEIGHT, LEFT, TOP, false, flags, LAYOUT);
        this.graph = graph;
        this.waypoints = waypoints;
        this.currentAreaId = currentAreaId;
    }

    private static int scaled(int pictureSize) {
        return (int) Math.round(pictureSize * PICTURE_SCALE);
    }

    private static int pinScaled(int pictureSize) {
        return (int) Math.round(pictureSize * PIN_SCALE);
    }

    @Override
    public String describe() {
        return "world panel";
    }

    // Reads and scales the map and the icons now if no panel did yet (once per game). The zone
    // calls it under the loading screen: done on the frame U is pressed, it held that frame
    // about 75 ms (world_panel_view, attempt 1). Opening does it too, for a panel made elsewhere.
    public void prepare() {
        prepareArt(graph);
    }

    // U: opens the panel to look (clicks on pins do nothing), or closes it.
    @Override
    public void toggle() {
        travelMode = false;
        message = null;
        if (!isOpen()) {
            prepareArt(graph);
        }
        super.toggle();
    }

    // Opens the panel so that a click on an activated waypoint's pin travels there.
    public void openForTravel() {
        prepareArt(graph);
        if (!isOpen()) {
            super.toggle();
        }
        travelMode = true;
        message = null;
    }

    @Override
    public void close() {
        super.close();
        travelMode = false;
        message = null;
    }

    public boolean isTravelMode() {
        return travelMode;
    }

    @Override
    public void update(int mouseX, int mouseY, boolean held, int wheel) {
        if (message != null && --messageLeft <= 0) {
            message = null;
        }
        super.update(mouseX, mouseY, held, wheel);
    }

    // A click on a pin is the pin's; anywhere else the journal part takes it (its list).
    @Override
    protected boolean clickInside(int x, int y, long time) {
        Pin pin = pinAt(x, y);
        if (pin != null) {
            clickPin(pin, y);
            return true;
        }
        return super.clickInside(x, y, time);
    }

    // Only in travel mode, and only an activated waypoint other than the area the player is
    // in: travel there if its map exists, else the refusal line.
    private void clickPin(Pin pin, int y) {
        AreaDefinition area = pin.area();
        if (!travelMode || !area.hasWaypoint() || !waypoints.isActivated(area.getId())
                || area.getId().equals(currentAreaId)) {
            return;
        }
        if (!area.hasMap()) {
            message = NOT_BUILT;
            messageY = y;
            messageLeft = MESSAGE_UPDATES;
            return;
        }
        travelTarget = area.getId();
        close();
    }

    // The area a click on a pin chose to travel to, once, or null.
    public String takeTravel() {
        String target = travelTarget;
        travelTarget = null;
        return target;
    }

    // The refusal line now shown, or null.
    public String getMessage() {
        return message;
    }

    public PinState stateOf(AreaDefinition area) {
        String id = area.getId();
        if (area.isTown()) {
            return PinState.TOWN;
        }
        if (area.hasWaypoint() && waypoints.isActivated(id)) {
            return PinState.ACTIVATED_WAYPOINT;
        }
        if (area.hasWaypoint() && waypoints.hasEntered(id)) {
            return PinState.VISITED_WAYPOINT;
        }
        return waypoints.hasEntered(id) ? PinState.VISITED : PinState.REVEALED;
    }

    // Every pin with its state and its centre on the screen now.
    public List<PinView> getPins() {
        List<PinView> views = new ArrayList<>();
        for (Pin pin : pins(graph)) {
            views.add(new PinView(pin.area().getId(), pin.area().getName(), stateOf(pin.area()),
                    left + MAP_X + pin.x(), top + MAP_Y + pin.y()));
        }
        return views;
    }

    // The pin under a screen point (within its round icon), or null.
    public PinView pinViewAt(int x, int y) {
        Pin pin = pinAt(x, y);
        return pin == null ? null : new PinView(pin.area().getId(), pin.area().getName(), stateOf(pin.area()),
                left + MAP_X + pin.x(), top + MAP_Y + pin.y());
    }

    private Pin pinAt(int x, int y) {
        if (!isOpen()) {
            return null;
        }
        for (Pin pin : pins(graph)) {
            double dx = x - (left + MAP_X + pin.x());
            double dy = y - (top + MAP_Y + pin.y());
            if (dx * dx + dy * dy <= PIN_SIZE * PIN_SIZE / 4.0) {
                return pin;
            }
        }
        return null;
    }

    // The hover label's lines for a pin: its name, then "Monster level: N" (the area's level,
    // T:worldareas AreaLevel) or, for the town, "Town" (its table level 13 is not shown).
    public static List<String> labelOf(AreaDefinition area) {
        return List.of(area.getName(), area.isTown() ? TOWN
                : MONSTER_LEVEL.replace("{0}", String.valueOf(area.getLevel())));
    }

    // The map picture's place on the screen.
    public Rectangle mapBounds() {
        return new Rectangle(left + MAP_X, top + MAP_Y, MAP_WIDTH, MAP_HEIGHT);
    }

    // The window on the screen.
    public Rectangle bounds() {
        return new Rectangle(left, top, getWidth(), getHeight());
    }

    // The quest strip and the text box on the screen.
    public QuestStrip getStrip() {
        return getListControl() instanceof QuestStrip strip ? strip : null;
    }

    public Rectangle stripBounds() {
        return new Rectangle(left + STRIP_X, top + STRIP_Y, QuestStrip.WIDTH, QuestStrip.HEIGHT);
    }

    public Rectangle textBounds() {
        return new Rectangle(left + TEXT_X, top + TEXT_Y, TEXT_WIDTH, UiList.heightFor(TEXT_LINES));
    }

    // The player's figure on the screen now (null: the area has no pin).
    public Rectangle figureBounds() {
        for (PinView pin : getPins()) {
            if (pin.areaId().equals(currentAreaId)) {
                return new Rectangle(pin.x() - figure.getWidth() / 2, pin.y() - FIGURE_ABOVE - figure.getHeight(),
                        figure.getWidth(), figure.getHeight());
            }
        }
        return null;
    }

    // The quests as a strip of frames, a click on one choosing it.
    @Override
    protected UiControl makeList(List<QuestLog.Quest> quests, List<String> shownNames, int selected) {
        List<Boolean> complete = new ArrayList<>();
        for (QuestLog.Quest quest : quests) {
            complete.add(quest.isComplete(getFlags()));
        }
        return new QuestStrip(this, STRIP_X, STRIP_Y, quests, complete, selected, this::choose);
    }

    // The box under the strip: the quest's name over its text, as the frame's.
    @Override
    protected List<String> textEntries(QuestLog.Quest quest, QuestLog.State state) {
        List<String> entries = new ArrayList<>();
        entries.add(quest.getName());
        entries.addAll(super.textEntries(quest, state));
        return entries;
    }

    @Override
    protected void styleText(UiList shown) {
        shown.setLineLook(0, TEXT_NAME, null, null);
        for (int i = 1; i < shown.getLineCount(); i++) {
            shown.setLineLook(i, TEXT_BODY, null, null);
        }
    }

    @Override
    protected void drawUnderControls(Canvas canvas, int mouseX, int mouseY) {
        int mapX = left + MAP_X;
        int mapY = top + MAP_Y;
        canvas.drawImage(tabs, left, top);
        canvas.drawImage(map, mapX, mapY);
        Pin hovered = pinAt(mouseX, mouseY);
        if (hovered != null) {
            for (Overlay link : highlightedLinks.getOrDefault(hovered.area().getId(), List.of())) {
                canvas.drawImage(link.picture(), mapX + link.x(), mapY + link.y());
            }
        }
        Pin current = null;
        for (Pin pin : pins(graph)) {
            PinState state = stateOf(pin.area());
            BufferedImage icon = pin == hovered ? highlightedIcons.get(state) : pinIcons.get(state);
            canvas.drawImage(icon, mapX + pin.x() - PIN_SIZE / 2, mapY + pin.y() - PIN_SIZE / 2);
            if (pin.area().getId().equals(currentAreaId)) {
                current = pin;
            }
        }
        if (current != null) {
            canvas.drawImage(figure, mapX + current.x() - figure.getWidth() / 2,
                    mapY + current.y() - FIGURE_ABOVE - figure.getHeight());
        }
    }

    // The world medallion and "World" in dark small capitals on the bar's plate (into the
    // window's picture, made once; constants only, as it runs while the panel is built).
    @Override
    protected void drawTitle(Canvas canvas, Graphics2D graphics, String title, double barScale) {
        BufferedImage medallion = ImageLoader.load(MEDALLION + ".png");
        UiPanel.countPicture();
        canvas.drawImage(medallion, (int) Math.round(MEDALLION_X * barScale), 0,
                (int) Math.round(medallion.getWidth() * barScale), (int) Math.round(medallion.getHeight() * barScale));
        int width = GameFont.smallCapsWidth(canvas, title, TITLE_SIZE, true);
        GameFont.drawSmallCaps(canvas, (int) Math.round(PLATE_MIDDLE_X * barScale) - width / 2,
                (int) Math.round(TITLE_BASELINE * barScale), title, TITLE_SIZE, true, TITLE_TEXT, null);
    }

    // The close button where the frame has it (Window multiplies the offsets by the kit's scale).
    @Override
    protected int closeOffsetX() {
        return (int) Math.round(CLOSE_RIGHT / KIT_SCALE);
    }

    @Override
    protected int closeOffsetY() {
        return (int) Math.round(CLOSE_TOP / KIT_SCALE);
    }

    @Override
    protected double closeScale() {
        if (closeScale == 0) {
            closeScale = CLOSE_SIZE / (double) ImageLoader.load("poe/ui/common/ButtonCloseNormal.png").getWidth();
        }
        return closeScale;
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        super.draw(canvas, mouseX, mouseY);
        canvas.setFontSize(UiText.TEXT_SIZE);
        if (message != null) {
            UiText.drawShadowed(canvas, message, left + getWidth() + MESSAGE_GAP,
                    messageY + canvas.getTextAscent() / 2, Color.WHITE);
        }
        Pin hovered = pinAt(mouseX, mouseY);
        if (hovered != null) {
            drawLabel(canvas, labelOf(hovered.area()), hovered, mouseX, mouseY);
        }
    }

    // The area's name (with the waypoint icon after it for a waypoint area) and its monster
    // level in a tooltip box next to the mouse: above and to the right first, else the first
    // other place round the mouse that hides no other pin.
    private void drawLabel(Canvas canvas, List<String> lines, Pin hovered, int mouseX, int mouseY) {
        boolean waypoint = hovered.area().hasWaypoint();
        int width = 0;
        for (int i = 0; i < lines.size(); i++) {
            int icon = i == 0 && waypoint ? ICON_GAP + waypointIcon.getWidth() : 0;
            width = Math.max(width, canvas.getTextWidth(lines.get(i)) + icon);
        }
        width += 2 * LABEL_PAD;
        int height = lines.size() * UiText.LINE_HEIGHT + 2 * LABEL_PAD;
        Rectangle box = labelBox(hovered, width, height, mouseX, mouseY);
        lastLabelBox = box;
        int x = box.x;
        int y = box.y;
        canvas.drawRectangle(x, y, width, height, LABEL_FILL);
        canvas.drawRectangleOutline(x, y, width, height, 2, LABEL_RIM);
        for (int i = 0; i < lines.size(); i++) {
            UiText.drawShadowed(canvas, lines.get(i), x + LABEL_PAD, y + LABEL_PAD + UiText.baseline(i),
                    i == 0 ? LABEL_NAME : LABEL_LINE);
        }
        if (waypoint) {
            canvas.drawImage(waypointIcon, x + LABEL_PAD + canvas.getTextWidth(lines.get(0)) + ICON_GAP,
                    y + LABEL_PAD + (UiText.LINE_HEIGHT - waypointIcon.getHeight()) / 2);
        }
    }

    // Where the hover label goes: above-right of the mouse, else right, below-right,
    // above-left, left, below-left: the first that hides no pin but the hovered one, or the
    // one that hides the fewest; kept on the screen.
    private Rectangle labelBox(Pin hovered, int width, int height, int mouseX, int mouseY) {
        int gap = LABEL_FROM_MOUSE;
        int[][] corners = {{mouseX + gap, mouseY - gap - height}, {mouseX + gap, mouseY - height / 2},
                {mouseX + gap, mouseY + gap}, {mouseX - gap - width, mouseY - gap - height},
                {mouseX - gap - width, mouseY - height / 2}, {mouseX - gap - width, mouseY + gap}};
        Rectangle best = null;
        int fewest = Integer.MAX_VALUE;
        for (int[] corner : corners) {
            Rectangle box = new Rectangle(Math.max(0, Math.min(corner[0], Config.GAME_WIDTH - width)),
                    Math.max(0, Math.min(corner[1], Config.GAME_HEIGHT - height)), width, height);
            int hidden = 0;
            for (Pin pin : pins(graph)) {
                Rectangle icon = new Rectangle(left + MAP_X + pin.x() - PIN_SIZE / 2,
                        top + MAP_Y + pin.y() - PIN_SIZE / 2, PIN_SIZE, PIN_SIZE);
                hidden += pin != hovered && box.intersects(icon) ? 1 : 0;
            }
            if (hidden < fewest) {
                fewest = hidden;
                best = box;
            }
            if (hidden == 0) {
                break;
            }
        }
        return best;
    }

    // Each link drawn on the map: "from - to: line length px, n dashes" (test hook, the same
    // sums as drawDashes).
    public List<String> describeLinks() {
        List<String> links = new ArrayList<>();
        int dashWidth = pinScaled(24);
        for (Pin pin : pins(graph)) {
            for (Pin to : pins(graph)) {
                if (pin.area().getId().compareTo(to.area().getId()) >= 0
                        || !pin.area().getConnections().contains(to.area().getId())) {
                    continue;
                }
                double line = Math.hypot(to.x() - pin.x(), to.y() - pin.y()) - 2 * PIN_SIZE * LINK_GAP;
                int dashes = line <= 0 ? 0 : Math.max(1, (int) Math.round(line / dashWidth));
                links.add(String.format(java.util.Locale.ROOT, "%s - %s: line %.1f px, %d dashes",
                        pin.area().getId(), to.area().getId(), line, dashes));
            }
        }
        return links;
    }

    // Where the hover label was last drawn, or null (test hook: which pins it covers).
    public Rectangle getLastLabelBox() {
        return lastLabelBox;
    }

    // The pins whose icon a screen rectangle covers (test hook).
    public List<String> pinsUnder(Rectangle box) {
        List<String> ids = new ArrayList<>();
        for (PinView pin : getPins()) {
            if (box.intersects(new Rectangle(pin.x() - PIN_SIZE / 2, pin.y() - PIN_SIZE / 2, PIN_SIZE, PIN_SIZE))) {
                ids.add(pin.areaId());
            }
        }
        return ids;
    }

    // The pins of the act's areas that have a place on the map (act1_pins.txt), read once.
    private static synchronized List<Pin> pins(AreaGraph graph) {
        if (pins == null) {
            Map<String, Pin> read = new LinkedHashMap<>();
            for (String line : GameFiles.readLines(PINS)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] fields = line.split(";");
                if (fields.length != 3) {
                    throw new RuntimeException("Bad pin line in " + PINS + ": " + line);
                }
                read.put(fields[0], new Pin(graph.get(fields[0]), Integer.parseInt(fields[1].trim()),
                        Integer.parseInt(fields[2].trim())));
            }
            for (AreaDefinition area : graph.getAreas()) {
                if (!read.containsKey(area.getId())) {
                    throw new RuntimeException("No pin for " + area.getId() + " in " + PINS);
                }
            }
            pins = List.copyOf(read.values());
        }
        return pins;
    }

    // Reads and scales the map, the icons and the strip, and draws the links on the map, once.
    private static synchronized void prepareArt(AreaGraph graph) {
        if (map != null) {
            return;
        }
        List<Pin> all = pins(graph);
        BufferedImage picture = ImageLoader.createCompatibleImage(MAP_WIDTH, MAP_HEIGHT, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        graphics.drawImage(load("MapAct1", MAP_WIDTH, MAP_HEIGHT), 0, 0, null);
        BufferedImage dash = loadScaled("Connection", PIN_SCALE);
        BufferedImage brightDash = loadScaled("ConnectionHighlighted", PIN_SCALE);
        Map<String, Pin> byId = new HashMap<>();
        for (Pin pin : all) {
            byId.put(pin.area().getId(), pin);
        }
        // Each link once; links to other acts (no pin) are left out.
        for (Pin pin : all) {
            for (AreaDefinition other : graph.getConnections(pin.area())) {
                Pin to = byId.get(other.getId());
                if (to == null || pin.area().getId().compareTo(other.getId()) >= 0) {
                    continue;
                }
                drawDashes(graphics, dash, pin, to, 0, 0);
                Overlay bright = linkOverlay(brightDash, pin, to);
                highlightedLinks.computeIfAbsent(pin.area().getId(), key -> new ArrayList<>()).add(bright);
                highlightedLinks.computeIfAbsent(other.getId(), key -> new ArrayList<>()).add(bright);
            }
        }
        graphics.dispose();
        for (PinState state : PinState.values()) {
            BufferedImage icon = loadScaled(state.picture, PIN_SCALE);
            pinIcons.put(state, state == PinState.REVEALED ? lit(icon, REVEALED_DIM) : icon);
            highlightedIcons.put(state, state.hasHighlightedTwin() ? loadScaled(state.highlighted, PIN_SCALE)
                    : lit(icon, BRIGHTER));
        }
        figure = loadScaled("PlayerIcon", FIGURE_SCALE);
        waypointIcon = loadScaled("WaypointIcon", PIN_SCALE);
        tabs = drawTabs();
        map = picture;
        UiPanel.countPicture();
    }

    // "Part 1" on its tab piece and "Act 1" on the tab pieces, in a picture as wide as the
    // panel and as tall as the tab rows' bottom, made once.
    private static BufferedImage drawTabs() {
        BufferedImage picture = ImageLoader.createCompatibleImage(WIDTH, ACT_TAB.y + ACT_TAB.height,
                Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        BufferedImage part = VendorBuyPanel.tinted(ImageLoader.scaled(ImageLoader.load(ART + "DifficultyTabLabel.png"),
                PART_TAB.width, PART_TAB.height), TAB_TINT);
        canvas.drawImage(part, PART_TAB.x, PART_TAB.y);
        UiPanel.drawRow(canvas, UiPanel.tabLabelPieces(ACT_TAB.height, TAB_TINT), ACT_TAB.x, ACT_TAB.y, ACT_TAB.width);
        tabName(canvas, PART, PART_TAB);
        tabName(canvas, ACT, ACT_TAB);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // A tab's name centred on it (Dialog's capitals are 0.72 of its size high).
    private static void tabName(Canvas canvas, String name, Rectangle tab) {
        int baseline = tab.y + (tab.height + (int) Math.round(TAB_TEXT_SIZE * 0.72)) / 2;
        GameFont.draw(canvas, tab.x + (tab.width - GameFont.width(canvas, name, TAB_TEXT_SIZE, false)) / 2, baseline,
                name, TAB_TEXT_SIZE, false, TAB_TEXT, UiText.SHADOW);
    }

    // The link's highlighted dashes in a picture just big enough for them.
    private static Overlay linkOverlay(BufferedImage dash, Pin from, Pin to) {
        int margin = dash.getWidth();
        int x = Math.min(from.x(), to.x()) - margin;
        int y = Math.min(from.y(), to.y()) - margin;
        int width = Math.abs(from.x() - to.x()) + 2 * margin;
        int height = Math.abs(from.y() - to.y()) + 2 * margin;
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        drawDashes(graphics, dash, from, to, x, y);
        graphics.dispose();
        return new Overlay(picture, x, y);
    }

    // The dash piece laid end to end along the line between two pins, from the rim of one
    // pin's ring to the rim of the other's. The pieces are stretched or squeezed a little so a
    // whole number of them (at least one) fills the line: a short link still shows.
    // (x0, y0): the picture's corner on the map.
    private static void drawDashes(Graphics2D graphics, BufferedImage dash, Pin from, Pin to, int x0, int y0) {
        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double length = Math.hypot(dx, dy);
        double start = PIN_SIZE * LINK_GAP;
        double end = length - PIN_SIZE * LINK_GAP;
        if (end <= start) {
            return;
        }
        AffineTransform kept = graphics.getTransform();
        graphics.translate(from.x() - x0, from.y() - y0);
        graphics.rotate(Math.atan2(dy, dx));
        int count = Math.max(1, (int) Math.round((end - start) / dash.getWidth()));
        double piece = (end - start) / count;
        for (int i = 0; i < count; i++) {
            int left = (int) Math.round(start + i * piece);
            int right = (int) Math.round(start + (i + 1) * piece);
            graphics.drawImage(dash, left, -dash.getHeight() / 2, right - left, dash.getHeight(), null);
        }
        graphics.setTransform(kept);
    }

    private static BufferedImage load(String piece, int width, int height) {
        UiPanel.countPicture();
        return ImageLoader.scaled(ImageLoader.load(ART + piece + ".png"), width, height);
    }

    // A piece at a share of its atlas size.
    private static BufferedImage loadScaled(String piece, double scale) {
        BufferedImage image = ImageLoader.load(ART + piece + ".png");
        UiPanel.countPicture();
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * scale),
                (int) Math.round(image.getHeight() * scale));
    }

    // The icon with its colours times a factor: 1.2 for a pin whose highlighted twin the atlas
    // lacks, 0.7 for a never-entered area's pin.
    private static BufferedImage lit(BufferedImage icon, float factor) {
        BufferedImage lit = ImageLoader.createCompatibleImage(icon.getWidth(), icon.getHeight(),
                Transparency.TRANSLUCENT);
        for (int y = 0; y < icon.getHeight(); y++) {
            for (int x = 0; x < icon.getWidth(); x++) {
                int argb = icon.getRGB(x, y);
                int red = Math.min(255, Math.round(((argb >> 16) & 0xFF) * factor));
                int green = Math.min(255, Math.round(((argb >> 8) & 0xFF) * factor));
                int blue = Math.min(255, Math.round((argb & 0xFF) * factor));
                lit.setRGB(x, y, (argb & 0xFF000000) | (red << 16) | (green << 8) | blue);
            }
        }
        return lit;
    }
}
