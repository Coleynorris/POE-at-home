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
// in; under the map the quest list on the game's strip (WorldPanelQuestListBackground) and the
// selected quest's text beside its quest frame. It is the quest journal's panel with the map
// on top: the list follows the journal's rules (QuestJournalPanel).
// A pin's icon says what the character knows of the area: the town, an activated waypoint, a
// waypoint entered but not activated, an entered area, or one never entered. The mouse on a
// pin draws its highlighted icon, the links touching it in their highlighted dashes, and a
// label with the area's name and level.
// Opened by U it only shows (as in the game, a click on a pin does nothing); opened for travel
// (openForTravel, the waypoint stone in the next slice) a click on an activated waypoint's pin
// travels there through the loading screen.
// Docked to the left edge; the game's pieces are drawn at 68 % of their atlas size, as the
// other side panels. The map and the pins are read and scaled once per game (prepare), never
// on later opens or frames.
public class WorldPanel extends QuestJournalPanel {
    public static final String TITLE = "World";
    public static final String NOT_BUILT = "(not built yet)";
    public static final double PICTURE_SCALE = 0.68;
    private static final String ART = "poe/ui/world/WorldPanel";
    private static final String PINS = "areas/act1_pins.txt";
    // The map picture's atlas size (WorldPanelMapAct1).
    private static final int MAP_PICTURE_WIDTH = 903;
    private static final int MAP_PICTURE_HEIGHT = 571;
    private static final int MAP_WIDTH = scaled(MAP_PICTURE_WIDTH);
    private static final int MAP_HEIGHT = scaled(MAP_PICTURE_HEIGHT);
    // The strip under the map (WorldPanelQuestListBackground, 946 x 131).
    private static final int STRIP_WIDTH = scaled(946);
    private static final int STRIP_HEIGHT = scaled(131);
    // The strip's carved ends: the names start after the left one and stop before the right one.
    private static final int STRIP_END = scaled(60);
    // The quest frames (WorldPanelQuestFrame, WorldPanelOptionalQuestFrame, 104 x 107).
    private static final int FRAME_WIDTH = scaled(104);
    private static final int FRAME_HEIGHT = scaled(107);
    private static final int WIDTH = 680;
    private static final int GAP = 10;
    private static final int MAP_X = (WIDTH - MAP_WIDTH) / 2;
    private static final int MAP_Y = titleBarHeight(WIDTH) + GAP;
    private static final int STRIP_X = (WIDTH - STRIP_WIDTH) / 2;
    private static final int STRIP_Y = MAP_Y + MAP_HEIGHT + GAP;
    // Two names show on the strip's dark field; more scroll.
    private static final int LIST_LINES = 2;
    private static final int LIST_Y = STRIP_Y + (STRIP_HEIGHT - UiList.heightFor(LIST_LINES)) / 2;
    private static final int FRAME_Y = STRIP_Y + STRIP_HEIGHT + GAP;
    private static final int TEXT_X = MAP_X + FRAME_WIDTH + GAP;
    private static final int TEXT_LINES = 4;
    private static final int HEIGHT = FRAME_Y + UiList.heightFor(TEXT_LINES) + 2 * GAP;
    // Docked to the left edge; the bottom (825) stays above the life globe and its numbers.
    private static final int LEFT = 0;
    private static final int TOP = 40;
    private static final Layout LAYOUT = new Layout(STRIP_X + STRIP_END, LIST_Y, STRIP_WIDTH - 2 * STRIP_END,
            LIST_LINES, false, TEXT_X, FRAME_Y, WIDTH - MAP_X - TEXT_X, TEXT_LINES);
    // The pins (48 x 48 in the atlas) and the player's figure (26 x 45).
    private static final int PIN_SIZE = scaled(48);
    // A link starts and ends this share of a pin's size from the pins' centres: on the ring's
    // rim (the icons' outer pixels are see-through).
    private static final double LINK_GAP = 0.42;
    // A never-entered area's pin is drawn darker, as the game's unreached pins read as dark discs.
    private static final float REVEALED_DIM = 0.7f;
    // The quest emblem inside the selected quest's frame (the world panel's quest marker,
    // WorldPanelVisitedQuestLocationIcon 60 x 61), at the panel's 68 %.
    private static final String QUEST_EMBLEM = "VisitedQuestLocationIcon";
    // The figure stands on the top of the pin, overlapping it a little.
    private static final int FIGURE_OVERLAP = 6;
    // A pin twin the atlas lacks is the normal icon 20 % brighter (the spec's rule).
    private static final float BRIGHTER = 1.2f;
    // The refusal line shows 2 s (120 updates at 60 per second).
    private static final int MESSAGE_UPDATES = 120;
    private static final int MESSAGE_GAP = 16;
    // The hover label: like the item tooltips, a near-black box with a bronze rim.
    private static final int LABEL_PAD = 10;
    // Room between the mouse and the label: about a pin, so the label clears the hovered pin's
    // nearest neighbours.
    private static final int LABEL_FROM_MOUSE = 32;
    private static final Color LABEL_FILL = new Color(0, 0, 0, 225);
    private static final Color LABEL_RIM = new Color(132, 98, 52);
    private static final Color LABEL_NAME = new Color(240, 226, 196);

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
    private static BufferedImage mainFrame;
    private static BufferedImage optionalFrame;
    private static BufferedImage emblem;
    private static BufferedImage strip;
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

    // The hover label's lines for a pin: its name and its level; a town's shows no level
    // (its table row's level 13 is not shown in the game).
    public static List<String> labelOf(AreaDefinition area) {
        return area.isTown() ? List.of(area.getName()) : List.of(area.getName(), "Area level " + area.getLevel());
    }

    // The map picture's place on the screen.
    public Rectangle mapBounds() {
        return new Rectangle(left + MAP_X, top + MAP_Y, MAP_WIDTH, MAP_HEIGHT);
    }

    @Override
    protected void drawUnderControls(Canvas canvas, int mouseX, int mouseY) {
        int mapX = left + MAP_X;
        int mapY = top + MAP_Y;
        canvas.drawImage(map, mapX, mapY);
        canvas.drawImage(strip, left + STRIP_X, top + STRIP_Y);
        QuestLog.Quest selected = getSelected();
        if (selected != null) {
            // The quest marker inside the frame: the game puts the quest's own icon there,
            // which is not in the UI atlas.
            BufferedImage frame = selected.isOptional() ? optionalFrame : mainFrame;
            canvas.drawImage(emblem, left + MAP_X + (frame.getWidth() - emblem.getWidth()) / 2,
                    top + FRAME_Y + (frame.getHeight() - emblem.getHeight()) / 2);
            canvas.drawImage(frame, left + MAP_X, top + FRAME_Y);
        }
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
                    mapY + current.y() - PIN_SIZE / 2 - figure.getHeight() + FIGURE_OVERLAP);
        }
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

    // The area's name and level in a tooltip box next to the mouse: above and to the right
    // first, else the first other place round the mouse that hides no other pin.
    private void drawLabel(Canvas canvas, List<String> lines, Pin hovered, int mouseX, int mouseY) {
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, canvas.getTextWidth(line));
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
                    i == 0 ? LABEL_NAME : UiText.TEXT);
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
        int dashWidth = scaled(24);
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
        BufferedImage dash = loadScaled("Connection");
        BufferedImage brightDash = loadScaled("ConnectionHighlighted");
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
            BufferedImage icon = loadScaled(state.picture);
            pinIcons.put(state, state == PinState.REVEALED ? lit(icon, REVEALED_DIM) : icon);
            highlightedIcons.put(state, state.hasHighlightedTwin() ? loadScaled(state.highlighted) : lit(icon, BRIGHTER));
        }
        figure = loadScaled("PlayerIcon");
        mainFrame = loadScaled("QuestFrame");
        optionalFrame = loadScaled("OptionalQuestFrame");
        emblem = loadScaled(QUEST_EMBLEM);
        strip = load("QuestListBackground", STRIP_WIDTH, STRIP_HEIGHT);
        map = picture;
        UiPanel.countPicture();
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

    // A piece at the panel's 68 %.
    private static BufferedImage loadScaled(String piece) {
        BufferedImage image = ImageLoader.load(ART + piece + ".png");
        UiPanel.countPicture();
        return ImageLoader.scaled(image, scaled(image.getWidth()), scaled(image.getHeight()));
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
