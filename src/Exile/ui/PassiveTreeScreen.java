package Exile.ui;

import Exile.actors.CharacterClass;
import Exile.actors.PassiveAllocation;
import Exile.actors.PassiveTree;
import Exile.actors.Player;
import Exile.audio.SoundEffects;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The passive skill tree screen (P), drawn full screen over the game with the game's own
// pictures: the points bar and the refund bar side by side at the top, group backgrounds, class start medallions, node frames (normal, notable,
// keystone, jewel socket; each plain / can be taken / taken), every node's icon, the links (the
// game's strand and ring pictures, in its three looks) and the player's attributes in the
// sockets of the class medallion.
//   left click a node:    takes it, and every node on the shortest way to it, if there are
//                         enough points (the way is shown while hovering)
//   right click a node:   gives it back for one refund point (if nothing taken depends on it)
//   drag:                 moves the tree        mouse wheel: zooms toward the cursor
// Speed: every picture is loaded and scaled to every zoom step once per game (preload,
// called during a zone's loading screen). The tree is drawn into 512 px tiles that are
// kept and only drawn again when the taken nodes change, so moving and zooming only copy
// tiles; the hovered way is drawn over them each frame.
public class PassiveTreeScreen {
    private static final String ART = "poe/ui/tree/";
    private static final String ICONS = "poe/tree/icons/";
    // Zoom steps (screen pixels per tree unit). The pictures are stored for the largest.
    private static final double[] ZOOMS = {0.05, 0.07, 0.1, 0.14, 0.2, 0.28, 0.38, 0.5};
    private static final int START_ZOOM = 5;
    // Tree pictures are saved at half size: 1 picture pixel = 2 tree units.
    public static final double ART_UNITS = 2;
    // Frame width / icon width of a small node, a notable and a keystone, read on the real game's
    // 1080p frames (YouTube idWoxpHbJ6g 2:42 and 3:42, spec 123): each icon is drawn that much
    // narrower than its kind's frame piece (PassiveFrame 51, NotableFrame 76, KeystoneFrame 109
    // picture pixels).
    public static final double SMALL_FRAME_TO_ICON = 1.38;
    public static final double NOTABLE_FRAME_TO_ICON = 1.45;
    public static final double KEYSTONE_FRAME_TO_ICON = 1.70;
    // The frame pieces' widths as saved (picture pixels; the atlas's 103, 152 and 218 halved).
    public static final int[] FRAME_PIECE_WIDTH = {51, 76, 109};
    // Node sizes on the tree (units), for hovering: half the frame pieces' widths.
    private static final double NORMAL_RADIUS = 50;
    private static final double BIG_RADIUS = 75;
    private static final double KEYSTONE_RADIUS = 108;
    // Tiles: size in screen pixels, how many are kept, and how far past a tile's edge a
    // picture can reach (the largest one, a class medallion, is ~640 units wide).
    private static final int TILE = 512;
    private static final int MAX_TILES = 160;
    private static final double TILE_MARGIN = 700;
    private static final String[] PICTURES = {"PassiveFrameNormal", "PassiveFrameCanAllocate", "PassiveFrameActive",
            "NotableFrameNormal", "NotableFrameCanAllocate", "NotableFrameActive",
            "KeystoneFrameNormal", "KeystoneFrameCanAllocate", "KeystoneFrameActive",
            "JewelSocketNormal", "JewelSocketCanAllocate", "JewelSocketActive",
            "GroupBackgroundSmall", "GroupBackgroundMedium", "GroupBackgroundLargeHalf",
            "StartNodeBackgroundInactive", "StartNode_str", "StartNode_dex", "StartNode_int",
            "StartNode_strdex", "StartNode_strint", "StartNode_dexint", "StartNode_strdexint",
            "LineNormal", "LineIntermediate", "LineActive", "LineActiveBlue",
            "CurvesNormal", "CurvesIntermediate", "CurvesActive", "CurvesActiveBlue"};
    // The looks of a link, as named in the game's pictures (PassiveSkillScreenLine<look> and
    // PassiveSkillScreenCurves<look>): not taken, one end taken and the other can be taken now,
    // both ends taken. The way to the hovered node uses the blue Active pictures (the brightest
    // blue strand, so the way reads clearly over the tree).
    public static final String NORMAL = "Normal";
    public static final String INTERMEDIATE = "Intermediate";
    public static final String ACTIVE = "Active";
    private static final String PATH = "ActiveBlue";
    // Links leave from under a class start: a straight link to a start begins this many tree units
    // from its centre (the medallion's rim, measured on StartNode_str.png: radius ~123 picture
    // pixels = 246 units). In the tiles the medallions are also drawn over the links.
    private static final double START_RIM = 240;
    // Shrunk to a few pixels across, the Active strand's thin light core and gold glow average out
    // and it reads close to the Intermediate one: below this height (pixels) it is brightened.
    private static final int SMALL_STRAND = 10;
    private static final float ACTIVE_BOOST = 1.3f;
    // The curve pictures are a quarter of the six orbit rings around their bottom right corner,
    // at 1 game pixel per tree unit (ring radii 82 ... 846 = PassiveTree.ORBIT_RADII). An arc is
    // the part of its ring between the two nodes: the picture turned to each quarter the arc
    // crosses, cut to a band this many tree units on each side of the ring (the next ring is at
    // least 80 units away).
    private static final double RING_BAND = 35;
    // Attributes: the medallion's own three sockets (red lower left, green lower right, blue at
    // the top), measured on StartNode_str.png, in tree units from the start node. As in the real
    // game (YouTube idWoxpHbJ6g 7:20) the number alone sits in the socket's dark middle, in the
    // socket's colour; the medallion's lit rings are the sockets (no disc drawn over them). The
    // number's size is in tree units (the frame's 8 px digits on a 208 px medallion, ours 250
    // picture pixels = 500 units across), so it scales with the zoom.
    public static final double[][] BUBBLES = {{-120, 58}, {107, 58}, {-12, -137}};
    public static final double BUBBLE_TEXT = 27;
    // The frame's numbers' brightest pixels.
    public static final Color[] BUBBLE_COLOURS = {new Color(165, 53, 48), new Color(109, 158, 99),
            new Color(101, 126, 212)};

    private static final Color BACKGROUND = new Color(9, 10, 13);
    private static final Color GREY = new Color(150, 150, 150);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final int TEXT_SIZE = 22;
    // The points bar and the refund bar, side by side at the top centre: each the game's
    // PassiveSkillScreenPointsBackground drawn at the frames' size (226 x 27, 7 px apart, top at
    // y 104; YouTube idWoxpHbJ6g 2:18), the text centred on it.
    public static final int BAR_TOP = 104;
    public static final int BAR_WIDTH = 226;
    public static final int BAR_HEIGHT = 27;
    public static final int BAR_GAP = 7;
    public static final int BAR_LEFT = (Config.GAME_WIDTH - 2 * BAR_WIDTH - BAR_GAP) / 2;
    private static final int BAR_BASELINE = 18;
    // The frame's letters are 14 px high: Dialog's at 18.
    public static final int BAR_TEXT_SIZE = 18;
    public static final Color BAR_TEXT = new Color(255, 254, 247);
    // The game's strings (clientstrings r135 / r136 PassiveTreePointLeft / PointsLeft, r133 /
    // r134 PassiveTreeRefundLeft / RefundsLeft): one for 1, the other for any other number.
    public static final String POINT_LEFT = "{0} Point Left";
    public static final String POINTS_LEFT = "{0} Points Left";
    public static final String REFUND_LEFT = "{0} Refund Point Left";
    public static final String REFUNDS_LEFT = "{0} Refund Points Left";
    // Footers (clientstrings r153 PassiveNodeAllocate, r154 PassiveNodeUnallocate, r5017
    // ClusterJewelRefundSubtreeConfirmationMessageNotEnoughPoints). The game unallocates with a
    // left click; here the right click refunds (a left click on a taken node does nothing), so
    // r154's "Click to unallocate" says which click.
    public static final String ALLOCATE_FOOTER = "Click to allocate";
    public static final String REFUND_FOOTER = "Right click to unallocate";
    public static final String NO_REFUND_POINTS = "Not enough refund points!";

    // Pictures per zoom step, shared by every screen (made once per game by preload).
    private static Map<String, BufferedImage[]> scaledArt;
    // Icons by name, then by node kind (Kind.ordinal(); null for a kind no node of that icon
    // has): [zoom * 2] darkened (not taken), [zoom * 2 + 1] bright (taken).
    private static Map<String, BufferedImage[][]> scaledIcons;
    private static BufferedImage pointsBar;

    private final PassiveTree tree = PassiveTree.get();
    private final Player player;
    private final PassiveAllocation passives;
    // Drawn tiles by zoom step, column and row (least recently used first).
    private final LinkedHashMap<Long, BufferedImage> tiles = new LinkedHashMap<>(16, 0.75f, true);
    private int tilesVersion;
    private boolean open;
    private int zoom = START_ZOOM;
    // Tree point at the centre of the screen.
    private double centreX;
    private double centreY;
    private boolean dragging;
    private boolean leftWasPressed;
    private boolean rightWasPressed;
    private int lastMouseX;
    private int lastMouseY;
    private int pressX;
    private int pressY;
    private PassiveTree.Node hovered;
    private List<PassiveTree.Node> hoveredPath = List.of();
    private int pathVersion = -1;
    // The two lines of the points bar as last drawn (the scenarios read them), made again only
    // when the numbers change.
    private List<String> lastBarLines = List.of();
    private int barPoints = -1;
    private int barRefunds = -1;
    private final PassiveTooltip tooltip = new PassiveTooltip();
    // The bubbles as last drawn: Strength, Dexterity, Intelligence, and the start node they were
    // drawn on (null: not drawn, the start out of view). The scenarios read them.
    private int[] lastBubbles = new int[0];
    private PassiveTree.Node lastBubbleNode;

    public PassiveTreeScreen(Player player) {
        this.player = player;
        this.passives = player.getPassives();
        preload();
        tilesVersion = passives.getVersion();
    }

    // Draws the tiles of the view the screen opens on (call during loading), so opening
    // it is instant. Also warms up the drawing code.
    public void prepare() {
        PassiveTree.Node start = passives.getStart();
        centreX = start.getX();
        centreY = start.getY();
        zoom = START_ZOOM;
        forEachVisibleTile((column, row, x, y) -> tile(column, row));
    }

    private interface TileVisitor {
        void visit(int column, int row, int screenX, int screenY);
    }

    private void forEachVisibleTile(TileVisitor visitor) {
        double z = ZOOMS[zoom];
        int originX = (int) Math.round(centreX * z - Config.GAME_WIDTH / 2.0);
        int originY = (int) Math.round(centreY * z - Config.GAME_HEIGHT / 2.0);
        int lastColumn = Math.floorDiv(originX + Config.GAME_WIDTH - 1, TILE);
        int lastRow = Math.floorDiv(originY + Config.GAME_HEIGHT - 1, TILE);
        for (int row = Math.floorDiv(originY, TILE); row <= lastRow; row++) {
            for (int column = Math.floorDiv(originX, TILE); column <= lastColumn; column++) {
                visitor.visit(column, row, column * TILE - originX, row * TILE - originY);
            }
        }
    }

    // Loads the tree, every picture and icon, and scales them to every zoom step. Takes a
    // moment the first time (call it while a loading screen shows); after that it is free.
    public static synchronized void preload() {
        if (scaledArt != null) {
            return;
        }
        PassiveTree tree = PassiveTree.get();
        Map<String, BufferedImage[]> art = new HashMap<>();
        for (String name : PICTURES) {
            BufferedImage source = ImageLoader.load(ART + name + ".png");
            if (name.startsWith("Line") || name.startsWith("Curves")) {
                BufferedImage[] steps = allZoomsSmooth(source);
                if (name.endsWith("Active")) {
                    // The strand's thickness at that zoom: the line piece's height.
                    BufferedImage line = ImageLoader.load(ART + "LineActive.png");
                    for (int z = 0; z < ZOOMS.length; z++) {
                        if (line.getHeight() * ART_UNITS * ZOOMS[z] < SMALL_STRAND) {
                            steps[z] = brightened(steps[z], ACTIVE_BOOST);
                        }
                    }
                }
                art.put(name, steps);
                continue;
            }
            art.put(name, allZooms(source, ART_UNITS));
            if (name.equals("GroupBackgroundLargeHalf")) {
                art.put(name + "Flipped", allZooms(flipped(source), ART_UNITS));
            }
        }
        Map<String, BufferedImage[][]> icons = new HashMap<>();
        for (PassiveTree.Node node : tree.getNodes()) {
            if (node.getIcon() == null || node.getKind() == PassiveTree.Kind.START) {
                continue;
            }
            BufferedImage[][] kinds = icons.computeIfAbsent(node.getIcon(),
                    name -> new BufferedImage[PassiveTree.Kind.values().length][]);
            int kind = node.getKind().ordinal();
            if (kinds[kind] != null) {
                continue;
            }
            BufferedImage source = ImageLoader.load(ICONS + node.getIcon() + ".png");
            double units = iconUnits(node.getKind());
            BufferedImage[] steps = new BufferedImage[ZOOMS.length * 2];
            for (int z = 0; z < ZOOMS.length; z++) {
                int size = Math.max(1, (int) Math.round(units * ZOOMS[z]));
                BufferedImage bright = ImageLoader.scaled(source, size, size);
                steps[z * 2 + 1] = bright;
                steps[z * 2] = darkened(bright);
            }
            kinds[kind] = steps;
        }
        pointsBar = ImageLoader.load(ART + "PointsBackground.png");
        PassiveTooltip.preload();
        scaledIcons = icons;
        scaledArt = art;
    }

    // An icon's width on the tree (units): its kind's frame piece width over the frames'
    // frame / icon ratio (a jewel socket has the notable's frame size and no icon).
    public static double iconUnits(PassiveTree.Kind kind) {
        return switch (kind) {
            case NOTABLE, JEWEL -> FRAME_PIECE_WIDTH[1] * ART_UNITS / NOTABLE_FRAME_TO_ICON;
            case KEYSTONE -> FRAME_PIECE_WIDTH[2] * ART_UNITS / KEYSTONE_FRAME_TO_ICON;
            default -> FRAME_PIECE_WIDTH[0] * ART_UNITS / SMALL_FRAME_TO_ICON;
        };
    }

    public boolean isOpen() {
        return open;
    }

    public void toggle() {
        open = !open;
        dragging = false;
        SoundEffects.fire("ui_click");
        // A press still held (the click that opened the tree) is not a click on the tree.
        leftWasPressed = true;
        rightWasPressed = true;
        if (open) {
            PassiveTree.Node start = passives.getStart();
            centreX = start.getX();
            centreY = start.getY();
            zoom = START_ZOOM;
        }
    }

    // Mouse handling while open: wheel zoom, drag, left click takes, right click refunds.
    public void update(int mouseX, int mouseY, boolean left, boolean right, int wheel) {
        if (!open) {
            return;
        }
        if (wheel != 0) {
            double treeX = toTreeX(mouseX);
            double treeY = toTreeY(mouseY);
            zoom = Math.max(0, Math.min(ZOOMS.length - 1, zoom - wheel));
            // Keep the point under the cursor where it is.
            centreX = treeX - (mouseX - Config.GAME_WIDTH / 2.0) / ZOOMS[zoom];
            centreY = treeY - (mouseY - Config.GAME_HEIGHT / 2.0) / ZOOMS[zoom];
            clampCentre();
        }
        PassiveTree.Node now = nodeAt(mouseX, mouseY);
        if (now != hovered || pathVersion != passives.getVersion()) {
            hovered = now;
            hoveredPath = hovered == null ? List.of() : passives.pathTo(hovered);
            pathVersion = passives.getVersion();
        }
        if (left && !leftWasPressed) {
            pressX = mouseX;
            pressY = mouseY;
            dragging = true;
        } else if (left && dragging) {
            centreX -= (mouseX - lastMouseX) / ZOOMS[zoom];
            centreY -= (mouseY - lastMouseY) / ZOOMS[zoom];
            clampCentre();
        } else if (!left && leftWasPressed && dragging) {
            dragging = false;
            // A click (not a drag) on a node takes it.
            if (Math.abs(mouseX - pressX) + Math.abs(mouseY - pressY) < 6 && hovered != null) {
                passives.allocate(hovered);
            }
        }
        if (right && !rightWasPressed && hovered != null) {
            passives.refund(hovered);
        }
        leftWasPressed = left;
        rightWasPressed = right;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!open) {
            return;
        }
        if (tilesVersion != passives.getVersion()) {
            tiles.clear();
            tilesVersion = passives.getVersion();
        }
        forEachVisibleTile((column, row, x, y) -> canvas.drawImage(tile(column, row), x, y));
        double z = ZOOMS[zoom];
        int originX = (int) Math.round(centreX * z - Config.GAME_WIDTH / 2.0);
        int originY = (int) Math.round(centreY * z - Config.GAME_HEIGHT / 2.0);
        drawHoveredPath(canvas, originX, originY);
        // Over the tiles (the attributes change with gear too, not only with the tree), under
        // the bar and the tooltip.
        drawBubbles(canvas, originX, originY);
        drawTopBar(canvas);
        if (hovered != null && hovered.getKind() != PassiveTree.Kind.START) {
            String footer = footer(hovered);
            Color footerColour = ALLOCATE_FOOTER.equals(footer) || REFUND_FOOTER.equals(footer)
                    ? PassiveTooltip.FOOTER : GREY;
            tooltip.draw(canvas, hovered, footer, footerColour, mouseX, mouseY);
        }
    }

    // A tile of the tree at the current zoom, drawn the first time it is needed.
    private BufferedImage tile(int column, int row) {
        long key = ((long) zoom << 48) ^ ((long) (column & 0xffffff) << 24) ^ (row & 0xffffff);
        BufferedImage image = tiles.get(key);
        if (image != null) {
            return image;
        }
        image = ImageLoader.createCompatibleImage(TILE, TILE, Transparency.OPAQUE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, TILE, TILE);
        drawTree(new Canvas(g), column * TILE, row * TILE);
        g.dispose();
        tiles.put(key, image);
        if (tiles.size() > MAX_TILES) {
            tiles.remove(tiles.keySet().iterator().next());
        }
        return image;
    }

    // Everything that only changes when nodes are taken, for the area starting at
    // (originX, originY) in zoomed pixels.
    private void drawTree(Canvas canvas, int originX, int originY) {
        double z = ZOOMS[zoom];
        double left = originX / z - TILE_MARGIN;
        double top = originY / z - TILE_MARGIN;
        double right = (originX + TILE) / z + TILE_MARGIN;
        double bottom = (originY + TILE) / z + TILE_MARGIN;

        for (PassiveTree.Group group : tree.getGroups()) {
            if (group.x() < left || group.x() > right || group.y() < top || group.y() > bottom) {
                continue;
            }
            switch (group.background()) {
                case 'S' -> drawCentred(canvas, "GroupBackgroundSmall", group.x(), group.y(), originX, originY);
                case 'M' -> drawCentred(canvas, "GroupBackgroundMedium", group.x(), group.y(), originX, originY);
                case 'L' -> {
                    BufferedImage upper = scaledArt.get("GroupBackgroundLargeHalf")[zoom];
                    BufferedImage lower = scaledArt.get("GroupBackgroundLargeHalfFlipped")[zoom];
                    int sx = px(group.x(), originX) - upper.getWidth() / 2;
                    int sy = px(group.y(), originY);
                    canvas.drawImage(upper, sx, sy - upper.getHeight());
                    canvas.drawImage(lower, sx, sy);
                }
                default -> { }
            }
        }
        // Links only need the tile itself plus half a strand's width around it.
        double tileLeft = originX / z;
        double tileTop = originY / z;
        double tileRight = (originX + TILE) / z;
        double tileBottom = (originY + TILE) / z;
        for (PassiveTree.Link link : tree.getLinks()) {
            if (crosses(link, tileLeft, tileTop, tileRight, tileBottom, 40)) {
                drawLink(canvas, link.a(), link.b(), linkLook(link.a(), link.b()), originX, originY);
            }
        }
        // The class medallions go over the links (which leave from under them, as in the game),
        // and under the node frames.
        for (PassiveTree.Node node : tree.getNodes()) {
            if (node.getKind() == PassiveTree.Kind.START && isInside(node, left, right, top, bottom)) {
                drawCentred(canvas, node == passives.getStart()
                        ? "StartNode_" + attributes(player.getCharacterClass()) : "StartNodeBackgroundInactive",
                        node.getX(), node.getY(), originX, originY);
            }
        }
        for (PassiveTree.Node node : tree.getNodes()) {
            if (node.getKind() != PassiveTree.Kind.START && isInside(node, left, right, top, bottom)) {
                drawNode(canvas, node, false, originX, originY);
            }
        }
    }

    // The way to the hovered node (blue links, "can take" frames) over the tiles.
    private void drawHoveredPath(Canvas canvas, int originX, int originY) {
        if (hoveredPath.isEmpty() || hoveredPath.size() > passives.getUnspentPoints()) {
            return;
        }
        Set<PassiveTree.Node> path = new HashSet<>(hoveredPath);
        Set<PassiveTree.Node> takenEnds = new HashSet<>();
        for (PassiveTree.Node node : hoveredPath) {
            for (PassiveTree.Node other : node.getNeighbours()) {
                // Each link once: between two path nodes, or from the path to a taken node.
                if ((path.contains(other) && other.getId() < node.getId()) || passives.isTaken(other)) {
                    drawLink(canvas, node, other, PATH, originX, originY);
                    if (passives.isTaken(other) && other.getKind() != PassiveTree.Kind.START) {
                        takenEnds.add(other);
                    }
                }
            }
        }
        // The links stay under the frames: the taken node the way leaves from is drawn again.
        for (PassiveTree.Node node : takenEnds) {
            drawNode(canvas, node, false, originX, originY);
        }
        for (PassiveTree.Node node : hoveredPath) {
            drawNode(canvas, node, true, originX, originY);
        }
    }

    // The look of the link between two nodes (NORMAL, INTERMEDIATE or ACTIVE). The class start
    // counts as taken.
    private String linkLook(PassiveTree.Node a, PassiveTree.Node b) {
        boolean takenA = passives.isTaken(a);
        boolean takenB = passives.isTaken(b);
        if (takenA && takenB) {
            return ACTIVE;
        }
        if ((takenA && passives.isReachable(b)) || (takenB && passives.isReachable(a))) {
            return INTERMEDIATE;
        }
        return NORMAL;
    }

    // Same group and same ring: an arc of the game's ring picture around the group's centre.
    // Otherwise the game's straight strand stretched from one node centre to the other (the
    // strand is the same all along, so stretching it looks like repeating it).
    private void drawLink(Canvas canvas, PassiveTree.Node a, PassiveTree.Node b, String look,
                          int originX, int originY) {
        double z = ZOOMS[zoom];
        if (isArc(a, b)) {
            PassiveTree.Group group = tree.getGroup(a.getGroup());
            // Angles as Graphics2D measures them: counter-clockwise from 3 o'clock.
            double angleA = Math.toDegrees(Math.atan2(-(a.getY() - group.y()), a.getX() - group.x()));
            double angleB = Math.toDegrees(Math.atan2(-(b.getY() - group.y()), b.getX() - group.x()));
            double extent = angleB - angleA;
            while (extent > 180) {
                extent -= 360;
            }
            while (extent < -180) {
                extent += 360;
            }
            double centreX = group.x() * z - originX;
            double centreY = group.y() * z - originY;
            double ring = PassiveTree.ORBIT_RADII[a.getOrbit()] * z;
            double outer = ring + RING_BAND * z;
            double inner = Math.max(0, ring - RING_BAND * z);
            Area band = new Area(new Arc2D.Double(centreX - outer, centreY - outer, outer * 2, outer * 2,
                    angleA, extent, Arc2D.PIE));
            band.subtract(new Area(new Ellipse2D.Double(centreX - inner, centreY - inner, inner * 2, inner * 2)));
            BufferedImage curves = scaledArt.get("Curves" + look)[zoom];
            // Quarter k of the circle is the picture turned k * 90 degrees clockwise; it covers
            // the angles 90 - 90k to 180 - 90k.
            double low = Math.min(angleA, angleA + extent);
            double high = Math.max(angleA, angleA + extent);
            for (int k = 0; k < 4; k++) {
                double quarter = 90 - 90 * k;
                if (!overlaps(low, high, quarter, quarter + 90)) {
                    continue;
                }
                AffineTransform place = AffineTransform.getTranslateInstance(centreX, centreY);
                place.rotate(k * Math.PI / 2);
                place.translate(-curves.getWidth(), -curves.getHeight());
                canvas.drawImage(curves, place, band);
            }
        } else {
            BufferedImage line = scaledArt.get("Line" + look)[zoom];
            // The piece's first and last columns fade out: only its middle is stretched.
            int inset = line.getWidth() > 4 ? 1 : 0;
            double[] ends = {a.getX(), a.getY(), b.getX(), b.getY()};
            trimAtStart(ends, a, 0);
            trimAtStart(ends, b, 2);
            canvas.drawImageAlong(line, new Rectangle(inset, 0, line.getWidth() - inset * 2, line.getHeight()),
                    ends[0] * z - originX, ends[1] * z - originY, ends[2] * z - originX, ends[3] * z - originY,
                    line.getHeight());
        }
    }

    // If the node is a class start, moves its end of the line (ends[at], ends[at + 1]) to the
    // medallion's rim, toward the other end. The hovered way is drawn over the tiles, so this is
    // what keeps it off the medallion.
    private static void trimAtStart(double[] ends, PassiveTree.Node node, int at) {
        if (node.getKind() != PassiveTree.Kind.START) {
            return;
        }
        int other = 2 - at;
        double dx = ends[other] - ends[at];
        double dy = ends[other + 1] - ends[at + 1];
        double length = Math.hypot(dx, dy);
        double cut = Math.min(START_RIM, length);
        if (length > 0) {
            ends[at] += dx / length * cut;
            ends[at + 1] += dy / length * cut;
        }
    }

    private static boolean isArc(PassiveTree.Node a, PassiveTree.Node b) {
        return a.getGroup() == b.getGroup() && a.getOrbit() == b.getOrbit() && a.getOrbit() > 0;
    }

    // True if the angle ranges (degrees) overlap, one turn either way included.
    private static boolean overlaps(double low, double high, double from, double to) {
        for (int turn = -720; turn <= 720; turn += 360) {
            if (low < to + turn && high > from + turn) {
                return true;
            }
        }
        return false;
    }

    // True if the link (its ring's box for an arc) comes within margin tree units of the box.
    private boolean crosses(PassiveTree.Link link, double left, double top, double right, double bottom,
                            double margin) {
        PassiveTree.Node a = link.a();
        PassiveTree.Node b = link.b();
        double minX = Math.min(a.getX(), b.getX());
        double maxX = Math.max(a.getX(), b.getX());
        double minY = Math.min(a.getY(), b.getY());
        double maxY = Math.max(a.getY(), b.getY());
        if (isArc(a, b)) {
            PassiveTree.Group group = tree.getGroup(a.getGroup());
            double radius = PassiveTree.ORBIT_RADII[a.getOrbit()];
            minX = Math.min(minX, group.x() - radius);
            maxX = Math.max(maxX, group.x() + radius);
            minY = Math.min(minY, group.y() - radius);
            maxY = Math.max(maxY, group.y() + radius);
        }
        return maxX >= left - margin && minX <= right + margin && maxY >= top - margin && minY <= bottom + margin;
    }

    // The player's Strength, Dexterity and Intelligence (the character panel's totals) in the
    // three sockets of the class medallion. Only on the player's own start.
    private void drawBubbles(Canvas canvas, int originX, int originY) {
        PassiveTree.Node start = passives.getStart();
        double z = ZOOMS[zoom];
        int x = px(start.getX(), originX);
        int y = px(start.getY(), originY);
        int reach = (int) Math.round(200 * z);
        if (x < -reach || y < -reach || x > Config.GAME_WIDTH + reach || y > Config.GAME_HEIGHT + reach) {
            lastBubbleNode = null;
            return;
        }
        Stats stats = player.getStats();
        int[] values = {stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE)};
        canvas.setFontSize(Math.max(1, (int) Math.round(BUBBLE_TEXT * z)));
        for (int i = 0; i < 3; i++) {
            int bx = x + (int) Math.round(BUBBLES[i][0] * z);
            int by = y + (int) Math.round(BUBBLES[i][1] * z);
            String text = String.valueOf(values[i]);
            int baseline = by + (canvas.getTextAscent() - canvas.getTextDescent()) / 2;
            shadowed(canvas, text, bx - canvas.getTextWidth(text) / 2, baseline, BUBBLE_COLOURS[i], 1);
        }
        lastBubbles = values;
        lastBubbleNode = start;
    }

    private void drawNode(Canvas canvas, PassiveTree.Node node, boolean onPath, int originX, int originY) {
        boolean taken = passives.isTaken(node);
        String state = taken ? "Active" : (onPath || passives.isReachable(node)) ? "CanAllocate" : "Normal";
        String frame = switch (node.getKind()) {
            case NOTABLE -> "NotableFrame";
            case KEYSTONE -> "KeystoneFrame";
            case JEWEL -> "JewelSocket";
            default -> "PassiveFrame";
        };
        if (node.getIcon() != null) {
            BufferedImage icon = scaledIcons.get(node.getIcon())[node.getKind().ordinal()][zoom * 2 + (taken ? 1 : 0)];
            canvas.drawImage(icon, px(node.getX(), originX) - icon.getWidth() / 2,
                    px(node.getY(), originY) - icon.getHeight() / 2);
        }
        drawCentred(canvas, frame + state, node.getX(), node.getY(), originX, originY);
    }

    // The game's two bars side by side: "N Point(s) Left" and "M Refund Point(s) Left"; and the
    // controls at the bottom.
    private void drawTopBar(Canvas canvas) {
        int points = passives.getUnspentPoints();
        int refunds = passives.getRefundPoints();
        if (points != barPoints || refunds != barRefunds) {
            barPoints = points;
            barRefunds = refunds;
            lastBarLines = List.of(barLine(points, POINT_LEFT, POINTS_LEFT), barLine(refunds, REFUND_LEFT, REFUNDS_LEFT));
        }
        canvas.setFontSize(BAR_TEXT_SIZE);
        for (int i = 0; i < 2; i++) {
            int x = BAR_LEFT + i * (BAR_WIDTH + BAR_GAP);
            canvas.drawImage(pointsBar, x, BAR_TOP, BAR_WIDTH, BAR_HEIGHT);
            String text = lastBarLines.get(i);
            shadowed(canvas, text, x + (BAR_WIDTH - canvas.getTextWidth(text)) / 2, BAR_TOP + BAR_BASELINE, BAR_TEXT, 1);
        }
        canvas.setFontSize(TEXT_SIZE);
        String help = "Left click: allocate    Right click: refund    Drag: move    Wheel: zoom    P: close";
        shadowed(canvas, help, (Config.GAME_WIDTH - canvas.getTextWidth(help)) / 2, Config.GAME_HEIGHT - 24, GREY);
    }

    // A bar's text: the game's string for 1, or for any other number, with the number filled in.
    public static String barLine(int number, String one, String many) {
        return (number == 1 ? one : many).replace("{0}", String.valueOf(number));
    }

    // The last line of a node's tooltip (what a click would do), or null. Public for the scenarios.
    public String footer(PassiveTree.Node node) {
        if (passives.isTaken(node)) {
            if (!passives.canRefund(node)) {
                return null;
            }
            return passives.getRefundPoints() > 0 ? REFUND_FOOTER : NO_REFUND_POINTS;
        }
        int cost = hoveredPath.size();
        if (cost == 0) {
            return null;
        }
        if (cost > passives.getUnspentPoints()) {
            return "Needs " + cost + (cost == 1 ? " point" : " points") + " (you have " + passives.getUnspentPoints() + ")";
        }
        // The game's line does not give the way's cost: the bar's number goes down by it.
        return ALLOCATE_FOOTER;
    }

    private PassiveTree.Node nodeAt(int mouseX, int mouseY) {
        double x = toTreeX(mouseX);
        double y = toTreeY(mouseY);
        PassiveTree.Node best = null;
        double bestDistance = Double.MAX_VALUE;
        for (PassiveTree.Node node : tree.getNodes()) {
            double radius = switch (node.getKind()) {
                case KEYSTONE -> KEYSTONE_RADIUS;
                case NOTABLE, JEWEL -> BIG_RADIUS;
                case START -> 0;
                default -> NORMAL_RADIUS;
            };
            double distance = Math.hypot(node.getX() - x, node.getY() - y);
            if (distance <= radius && distance < bestDistance) {
                best = node;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void drawCentred(Canvas canvas, String name, double treeX, double treeY, int originX, int originY) {
        BufferedImage image = scaledArt.get(name)[zoom];
        canvas.drawImage(image, px(treeX, originX) - image.getWidth() / 2, px(treeY, originY) - image.getHeight() / 2);
    }

    // A tree coordinate in pixels from an origin (zoomed pixels).
    private int px(double tree, int origin) {
        return (int) Math.round(tree * ZOOMS[zoom]) - origin;
    }

    private static BufferedImage[] allZooms(BufferedImage source, double unitsPerPixel) {
        BufferedImage[] steps = new BufferedImage[ZOOMS.length];
        for (int z = 0; z < ZOOMS.length; z++) {
            steps[z] = scale(source, unitsPerPixel * ZOOMS[z]);
        }
        return steps;
    }

    // Like allZooms, but shrunk by halves first: one bicubic step to a small zoom skips most
    // pixels of the thin rings and strands, and they come out dotted.
    private static BufferedImage[] allZoomsSmooth(BufferedImage source) {
        BufferedImage[] steps = new BufferedImage[ZOOMS.length];
        for (int z = 0; z < ZOOMS.length; z++) {
            int width = Math.max(1, (int) Math.round(source.getWidth() * ART_UNITS * ZOOMS[z]));
            int height = Math.max(1, (int) Math.round(source.getHeight() * ART_UNITS * ZOOMS[z]));
            BufferedImage image = source;
            while (image.getWidth() / 2 >= width && image.getHeight() / 2 >= height) {
                image = ImageLoader.scaled(image, image.getWidth() / 2, image.getHeight() / 2);
            }
            steps[z] = ImageLoader.scaled(image, width, height);
        }
        return steps;
    }

    private static BufferedImage scale(BufferedImage source, double factor) {
        return ImageLoader.scaled(source, Math.max(1, (int) Math.round(source.getWidth() * factor)),
                Math.max(1, (int) Math.round(source.getHeight() * factor)));
    }

    private static BufferedImage darkened(BufferedImage image) {
        return brightened(image, 0.42f);
    }

    // The colours times a factor (above 1 brighter, below 1 darker), alpha kept.
    private static BufferedImage brightened(BufferedImage image, float factor) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        RescaleOp op = new RescaleOp(new float[]{factor, factor, factor, 1f}, new float[4], null);
        return ImageLoader.toCompatibleImage(op.filter(copy, null));
    }

    private static BufferedImage flipped(BufferedImage image) {
        AffineTransform flip = AffineTransform.getScaleInstance(1, -1);
        flip.translate(0, -image.getHeight());
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return ImageLoader.toCompatibleImage(new AffineTransformOp(flip, AffineTransformOp.TYPE_NEAREST_NEIGHBOR)
                .filter(copy, null));
    }

    // The medallion picture of each class's start (by its attributes).
    private static String attributes(CharacterClass characterClass) {
        return switch (characterClass) {
            case MARAUDER -> "str";
            case RANGER -> "dex";
            case WITCH -> "int";
            case DUELIST -> "strdex";
            case TEMPLAR -> "strint";
            case SHADOW -> "dexint";
            case SCION -> "strdexint";
        };
    }

    private static boolean isInside(PassiveTree.Node node, double left, double right, double top, double bottom) {
        return node.getX() >= left && node.getX() <= right && node.getY() >= top && node.getY() <= bottom;
    }

    private void clampCentre() {
        centreX = Math.max(tree.getMinX(), Math.min(tree.getMaxX(), centreX));
        centreY = Math.max(tree.getMinY(), Math.min(tree.getMaxY(), centreY));
    }

    public List<String> getLastBarLines() {
        return lastBarLines;
    }

    // The hovered node's popup box as last drawn (title bar and body).
    public Rectangle getTooltipBounds() {
        return tooltip.getBounds();
    }

    // Where a node is on the screen at the current view (for scripted clicks).
    public Point screenPoint(PassiveTree.Node node) {
        return new Point((int) Math.round((node.getX() - centreX) * ZOOMS[zoom] + Config.GAME_WIDTH / 2.0),
                (int) Math.round((node.getY() - centreY) * ZOOMS[zoom] + Config.GAME_HEIGHT / 2.0));
    }

    private double toTreeX(int screenX) {
        return centreX + (screenX - Config.GAME_WIDTH / 2.0) / ZOOMS[zoom];
    }

    private double toTreeY(int screenY) {
        return centreY + (screenY - Config.GAME_HEIGHT / 2.0) / ZOOMS[zoom];
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        shadowed(canvas, text, x, y, colour, 2);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour, int offset) {
        canvas.drawString(x + offset, y + offset, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }

    // For the scenarios: the bubbles' numbers (Strength, Dexterity, Intelligence) as last drawn,
    // and the start node they were drawn on (null if they weren't drawn last frame).
    public int[] getLastBubbles() {
        return lastBubbles.clone();
    }

    public PassiveTree.Node getLastBubbleNode() {
        return lastBubbleNode;
    }

    // For the scenarios: shows the tree at a zoom step (0-7), centred on a tree point.
    public void showAt(int zoomStep, double treeX, double treeY) {
        zoom = Math.max(0, Math.min(ZOOMS.length - 1, zoomStep));
        centreX = treeX;
        centreY = treeY;
        clampCentre();
    }

    public double getZoom() {
        return ZOOMS[zoom];
    }

    // The links inside the current view, by look (the same rule the drawing uses), and the
    // links with both ends taken / exactly one end taken counted straight from the taken nodes.
    public Map<String, Integer> countLinksInView() {
        double z = ZOOMS[zoom];
        double left = centreX - Config.GAME_WIDTH / 2.0 / z;
        double right = centreX + Config.GAME_WIDTH / 2.0 / z;
        double top = centreY - Config.GAME_HEIGHT / 2.0 / z;
        double bottom = centreY + Config.GAME_HEIGHT / 2.0 / z;
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String look : List.of(ACTIVE, INTERMEDIATE, NORMAL, "both ends taken", "one end taken")) {
            counts.put(look, 0);
        }
        for (PassiveTree.Link link : tree.getLinks()) {
            if (!crosses(link, left, top, right, bottom, 0)) {
                continue;
            }
            counts.merge(linkLook(link.a(), link.b()), 1, Integer::sum);
            int ends = (passives.isTaken(link.a()) ? 1 : 0) + (passives.isTaken(link.b()) ? 1 : 0);
            if (ends == 2) {
                counts.merge("both ends taken", 1, Integer::sum);
            } else if (ends == 1) {
                counts.merge("one end taken", 1, Integer::sum);
            }
        }
        return counts;
    }
}
