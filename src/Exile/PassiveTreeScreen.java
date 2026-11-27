package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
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
// pictures: the points bar (unspent passive points, and refund points on a second bar under it),
// group backgrounds, class start medallions, node frames (normal, notable,
// keystone, jewel socket; each plain / can be taken / taken) and every node's icon.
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
    private static final double ART_UNITS = 2;
    // Icons are saved at their size at the largest zoom.
    private static final double ICON_ZOOM = 0.5;
    // Node sizes on the tree (units), for hovering.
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
            "StartNode_strdex", "StartNode_strint", "StartNode_dexint", "StartNode_strdexint"};

    private static final Color BACKGROUND = new Color(9, 10, 13);
    private static final Color LINK_NORMAL = new Color(62, 54, 40);
    private static final Color LINK_REACHABLE = new Color(120, 104, 70);
    private static final Color LINK_TAKEN = new Color(214, 170, 82);
    private static final Color LINK_PATH = new Color(110, 190, 255);
    private static final Color TEXT = new Color(200, 200, 200);
    private static final Color GOLD = new Color(220, 190, 130);
    private static final Color MOD = new Color(136, 136, 255);
    private static final Color GREY = new Color(150, 150, 150);
    private static final Color TOOLTIP_BACK = new Color(0, 0, 0, 225);
    private static final Color TOOLTIP_EDGE = new Color(110, 90, 50);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final int TEXT_SIZE = 22;
    private static final int TITLE_SIZE = 28;
    // Top of the points bar (game pixels); the refund bar sits right under it.
    private static final int BAR_TOP = 18;
    public static final String REFUND_FOOTER = "Right click to refund (1 refund point)";
    public static final String NO_REFUND_POINTS = "No refund points";

    // Pictures per zoom step, shared by every screen (made once per game by preload).
    private static Map<String, BufferedImage[]> scaledArt;
    // Icons: [zoom * 2] darkened (not taken), [zoom * 2 + 1] bright (taken).
    private static Map<String, BufferedImage[]> scaledIcons;
    private static BufferedImage pointsBackground;
    private static BufferedImage separator;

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
    // The two lines of the points bar as last drawn (the scenarios read them).
    private List<String> lastBarLines = List.of();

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
            art.put(name, allZooms(source, ART_UNITS));
            if (name.equals("GroupBackgroundLargeHalf")) {
                art.put(name + "Flipped", allZooms(flipped(source), ART_UNITS));
            }
        }
        Map<String, BufferedImage[]> icons = new HashMap<>();
        for (PassiveTree.Node node : tree.getNodes()) {
            if (node.getIcon() == null || icons.containsKey(node.getIcon())) {
                continue;
            }
            BufferedImage source = ImageLoader.load(ICONS + node.getIcon() + ".png");
            BufferedImage[] steps = new BufferedImage[ZOOMS.length * 2];
            for (int z = 0; z < ZOOMS.length; z++) {
                BufferedImage bright = scale(source, ZOOMS[z] / ICON_ZOOM);
                steps[z * 2 + 1] = bright;
                steps[z * 2] = darkened(bright);
            }
            icons.put(node.getIcon(), steps);
        }
        pointsBackground = ImageLoader.load(ART + "PointsBackground.png");
        separator = ImageLoader.load(ART + "PassivePopupSeparator.png");
        scaledIcons = icons;
        scaledArt = art;
    }

    public boolean isOpen() {
        return open;
    }

    public void toggle() {
        open = !open;
        dragging = false;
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
        drawTopBar(canvas);
        if (hovered != null && hovered.getKind() != PassiveTree.Kind.START) {
            drawTooltip(canvas, hovered, mouseX, mouseY);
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
        for (PassiveTree.Node node : tree.getNodes()) {
            if (node.getKind() == PassiveTree.Kind.START && isInside(node, left, right, top, bottom)) {
                drawCentred(canvas, node == passives.getStart()
                        ? "StartNode_" + attributes(player.getCharacterClass()) : "StartNodeBackgroundInactive",
                        node.getX(), node.getY(), originX, originY);
            }
        }
        float thickness = (float) Math.max(2, 9 * z);
        for (PassiveTree.Link link : tree.getLinks()) {
            PassiveTree.Node a = link.a();
            PassiveTree.Node b = link.b();
            if ((a.getX() < left && b.getX() < left) || (a.getX() > right && b.getX() > right)
                    || (a.getY() < top && b.getY() < top) || (a.getY() > bottom && b.getY() > bottom)) {
                continue;
            }
            boolean takenA = passives.isTaken(a);
            boolean takenB = passives.isTaken(b);
            Color colour = takenA && takenB ? LINK_TAKEN : takenA || takenB ? LINK_REACHABLE : LINK_NORMAL;
            drawLink(canvas, a, b, thickness, colour, originX, originY);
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
        float thickness = (float) Math.max(2, 9 * ZOOMS[zoom]);
        for (PassiveTree.Node node : hoveredPath) {
            for (PassiveTree.Node other : node.getNeighbours()) {
                // Each link once: between two path nodes, or from the path to a taken node.
                if ((path.contains(other) && other.getId() < node.getId()) || passives.isTaken(other)) {
                    drawLink(canvas, node, other, thickness, LINK_PATH, originX, originY);
                }
            }
        }
        for (PassiveTree.Node node : hoveredPath) {
            drawNode(canvas, node, true, originX, originY);
        }
    }

    // Same group and same ring: an arc around the group's centre, as in the game.
    // Otherwise a straight line.
    private void drawLink(Canvas canvas, PassiveTree.Node a, PassiveTree.Node b, float thickness, Color colour,
                          int originX, int originY) {
        if (a.getGroup() == b.getGroup() && a.getOrbit() == b.getOrbit() && a.getOrbit() > 0) {
            PassiveTree.Group group = tree.getGroup(a.getGroup());
            double angleA = Math.toDegrees(Math.atan2(-(a.getY() - group.y()), a.getX() - group.x()));
            double angleB = Math.toDegrees(Math.atan2(-(b.getY() - group.y()), b.getX() - group.x()));
            double extent = angleB - angleA;
            while (extent > 180) {
                extent -= 360;
            }
            while (extent < -180) {
                extent += 360;
            }
            double z = ZOOMS[zoom];
            canvas.drawArcOutline(group.x() * z - originX, group.y() * z - originY,
                    PassiveTree.ORBIT_RADII[a.getOrbit()] * z, angleA, extent, thickness, colour);
        } else {
            canvas.drawLine(px(a.getX(), originX), px(a.getY(), originY), px(b.getX(), originX), px(b.getY(), originY),
                    thickness, colour);
        }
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
            BufferedImage icon = scaledIcons.get(node.getIcon())[zoom * 2 + (taken ? 1 : 0)];
            canvas.drawImage(icon, px(node.getX(), originX) - icon.getWidth() / 2,
                    px(node.getY(), originY) - icon.getHeight() / 2);
        }
        drawCentred(canvas, frame + state, node.getX(), node.getY(), originX, originY);
    }

    // "N Passive Skill Points Left" on the game's bar, "M Refund Points" on a second one under
    // it, and the controls.
    private void drawTopBar(Canvas canvas) {
        int x = (Config.GAME_WIDTH - pointsBackground.getWidth()) / 2;
        canvas.setFontSize(TEXT_SIZE);
        int points = passives.getUnspentPoints();
        String text = points + (points == 1 ? " Passive Skill Point Left" : " Passive Skill Points Left");
        canvas.drawImage(pointsBackground, x, BAR_TOP);
        shadowed(canvas, text, (Config.GAME_WIDTH - canvas.getTextWidth(text)) / 2, BAR_TOP + 33, GOLD);
        int refunds = passives.getRefundPoints();
        String refundText = refunds + (refunds == 1 ? " Refund Point" : " Refund Points");
        lastBarLines = List.of(text, refundText);
        int refundTop = BAR_TOP + pointsBackground.getHeight() + 2;
        canvas.drawImage(pointsBackground, x, refundTop);
        shadowed(canvas, refundText, (Config.GAME_WIDTH - canvas.getTextWidth(refundText)) / 2, refundTop + 33, GOLD);
        String help = "Left click: allocate    Right click: refund    Drag: move    Wheel: zoom    P: close";
        shadowed(canvas, help, (Config.GAME_WIDTH - canvas.getTextWidth(help)) / 2, Config.GAME_HEIGHT - 24, GREY);
    }

    private void drawTooltip(Canvas canvas, PassiveTree.Node node, int mouseX, int mouseY) {
        canvas.setFontSize(TITLE_SIZE);
        String title = node.getKind() == PassiveTree.Kind.JEWEL ? "Jewel Socket" : node.getName();
        int width = canvas.getTextWidth(title) + 40;
        canvas.setFontSize(TEXT_SIZE);
        List<String> lines = node.getKind() == PassiveTree.Kind.JEWEL
                ? List.of("Jewels can't be socketed yet") : node.getLines();
        for (String line : lines) {
            width = Math.max(width, canvas.getTextWidth(line) + 40);
        }
        String footer = footer(node);
        if (footer != null) {
            width = Math.max(width, canvas.getTextWidth(footer) + 40);
        }
        int lineHeight = TEXT_SIZE + 6;
        int height = 50 + 14 + lines.size() * lineHeight + (footer != null ? lineHeight + 10 : 0) + 10;
        int x = Math.min(mouseX + 24, Config.GAME_WIDTH - width - 4);
        int y = Math.min(mouseY + 24, Config.GAME_HEIGHT - height - 4);
        canvas.drawRectangle(x, y, width, height, TOOLTIP_BACK);
        canvas.drawRectangleOutline(x, y, width, height, 1, TOOLTIP_EDGE);
        canvas.setFontSize(TITLE_SIZE);
        Color titleColour = node.getKind() == PassiveTree.Kind.NORMAL ? TEXT : GOLD;
        shadowed(canvas, title, x + (width - canvas.getTextWidth(title)) / 2, y + 36, titleColour);
        canvas.drawImage(separator, x + (width - Math.min(width - 10, separator.getWidth())) / 2, y + 48,
                Math.min(width - 10, separator.getWidth()), separator.getHeight());
        canvas.setFontSize(TEXT_SIZE);
        int lineY = y + 50 + 14 + TEXT_SIZE;
        for (String line : lines) {
            shadowed(canvas, line, x + (width - canvas.getTextWidth(line)) / 2, lineY, MOD);
            lineY += lineHeight;
        }
        if (footer != null) {
            // A refund that can be paid reads brighter than the greyed "No refund points".
            Color footerColour = footer.equals(REFUND_FOOTER) ? TEXT : GREY;
            shadowed(canvas, footer, x + (width - canvas.getTextWidth(footer)) / 2, lineY + 8, footerColour);
        }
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
        return "Click to allocate (" + cost + (cost == 1 ? " point)" : " points)");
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

    private static BufferedImage scale(BufferedImage source, double factor) {
        return ImageLoader.scaled(source, Math.max(1, (int) Math.round(source.getWidth() * factor)),
                Math.max(1, (int) Math.round(source.getHeight() * factor)));
    }

    private static BufferedImage darkened(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        RescaleOp op = new RescaleOp(new float[]{0.42f, 0.42f, 0.42f, 1f}, new float[4], null);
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
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
