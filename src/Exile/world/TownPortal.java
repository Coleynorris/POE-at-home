package Exile.world;

import Engine.Canvas;
import Engine.ImageLoader;
import Engine.StaticActor;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

// A town portal standing in a zone (spec 043): the one a Portal Scroll opens beside the player
// in an area, or its twin in the area's town. Walking into one leads to where the other
// stands. In the game it is a 3D particle effect (Metadata/MiscellaneousObjects/TownPortal.ot
// with .pet particle files), with no picture in the UI atlas that could be cut, so it is
// drawn here: a tall blue oval with a glow round it and a light on the ground, pulsing slowly.
// Its frames are drawn once (prepare, under a loading screen), never while playing.
public class TownPortal extends StaticActor {
    // T:grantedeffects r773 (Id Portal, CastTime 2500): the scroll's spell takes 2.5 s to cast.
    public static final int CAST_TIME_MILLIS = 2500;
    // About 1.5 times the player's height (spec 043, allowed differences); its width a third of that.
    public static final double HEIGHT_PER_PLAYER = 1.5;
    private static final double WIDTH_PER_HEIGHT = 0.36;
    // The glow reaches this far round the oval (share of its width), and the ground light under it.
    private static final double GLOW = 0.45;
    // One pulse every two seconds, in this many pictures.
    private static final int PULSE_FRAMES = 24;
    private static final int PULSE_UPDATES = 120;
    private static final Color CORE = new Color(235, 248, 255);
    private static final Color INNER = new Color(120, 190, 255);
    private static final Color OUTER = new Color(30, 80, 210);
    private static final Color RIM = new Color(170, 220, 255);
    private static final Color GLOW_COLOUR = new Color(70, 140, 255);

    private static BufferedImage[] frames;
    private static BufferedImage[] litFrames;
    private static int ovalWidth;
    private static int ovalHeight;
    private static int pictureWidth;
    private static int pictureHeight;

    private final String areaId;
    private final String targetAreaId;
    private final String ownerName;
    private final boolean townSide;
    private TownPortal twin;
    // The instance it stands in; null for a twin whose town hasn't been entered since it opened.
    private AreaInstance home;
    // False until the zone it stands in has found it a spot (a twin gets one when the town loads).
    private boolean placed;
    private double feetX;
    private double feetY;
    private boolean open = true;
    private int age;
    private boolean hovered;

    private TownPortal(String areaId, String targetAreaId, String ownerName, boolean townSide) {
        this.areaId = areaId;
        this.targetAreaId = targetAreaId;
        this.ownerName = ownerName;
        this.townSide = townSide;
    }

    // The portal opened in an area at (x, y) and its twin in the town, linked to each other.
    // The twin gets its instance and spot when the town's zone is built (ZoneScene.load).
    public static TownPortal openPair(AreaInstance area, double x, double y, String townId, String ownerName) {
        TownPortal portal = new TownPortal(area.getArea().getId(), townId, ownerName, false);
        portal.home = area;
        portal.placeAt(x, y);
        TownPortal twin = new TownPortal(townId, area.getArea().getId(), ownerName, true);
        portal.twin = twin;
        twin.twin = portal;
        return portal;
    }

    // Draws the pictures for a portal that tall (world pixels), once per game.
    public static synchronized void prepare(int playerHeight) {
        if (frames != null) {
            return;
        }
        ovalHeight = (int) Math.round(playerHeight * HEIGHT_PER_PLAYER);
        ovalWidth = (int) Math.round(ovalHeight * WIDTH_PER_HEIGHT);
        int glow = (int) Math.round(ovalWidth * GLOW);
        pictureWidth = ovalWidth + 2 * glow;
        pictureHeight = ovalHeight + 2 * glow;
        frames = new BufferedImage[PULSE_FRAMES];
        litFrames = new BufferedImage[PULSE_FRAMES];
        for (int i = 0; i < PULSE_FRAMES; i++) {
            double pulse = 0.5 + 0.5 * Math.sin(Math.PI * 2 * i / PULSE_FRAMES);
            frames[i] = drawFrame(glow, pulse, false);
            litFrames[i] = drawFrame(glow, pulse, true);
        }
    }

    private static BufferedImage drawFrame(int glow, double pulse, boolean lit) {
        BufferedImage picture = ImageLoader.createCompatibleImage(pictureWidth, pictureHeight, Transparency.TRANSLUCENT);
        Graphics2D graphics = picture.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double centreX = pictureWidth / 2.0;
        double centreY = pictureHeight / 2.0;
        // The light it casts on the ground round its foot: a flat oval.
        double groundWidth = pictureWidth * 1.1;
        double groundHeight = ovalWidth * 0.55;
        double groundY = pictureHeight - glow - groundHeight / 2;
        graphics.setPaint(new RadialGradientPaint(new Point.Double(centreX, groundY), (float) (groundWidth / 2),
                new float[]{0f, 1f}, new Color[]{alpha(GLOW_COLOUR, 0.30 + 0.15 * pulse), alpha(GLOW_COLOUR, 0)}));
        graphics.fill(new Ellipse2D.Double(centreX - groundWidth / 2, groundY - groundHeight / 2, groundWidth, groundHeight));
        // The glow round the oval, swelling with the pulse.
        double glowWidth = ovalWidth + glow * (1.2 + 0.8 * pulse);
        double glowHeight = ovalHeight + glow * (1.2 + 0.8 * pulse);
        java.awt.geom.AffineTransform before = graphics.getTransform();
        // A radial gradient stretched to the oval's shape.
        graphics.translate(centreX, centreY);
        graphics.scale(glowWidth / glowHeight, 1);
        graphics.setPaint(new RadialGradientPaint(new Point.Double(0, 0), (float) (glowHeight / 2), new float[]{0.55f, 1f},
                new Color[]{alpha(GLOW_COLOUR, Math.min(1, 0.45 + 0.2 * pulse + (lit ? 0.15 : 0))), alpha(GLOW_COLOUR, 0)}));
        graphics.fill(new Ellipse2D.Double(-glowHeight / 2, -glowHeight / 2, glowHeight, glowHeight));
        // The oval itself: white-blue in the middle to deep blue at the edge.
        graphics.setTransform(before);
        graphics.translate(centreX, centreY);
        graphics.scale((double) ovalWidth / ovalHeight, 1);
        Color core = lit ? Color.WHITE : CORE;
        graphics.setPaint(new RadialGradientPaint(new Point.Double(0, 0), ovalHeight / 2f, new float[]{0f, 0.45f, 1f},
                new Color[]{core, INNER, OUTER}));
        graphics.fill(new Ellipse2D.Double(-ovalHeight / 2.0, -ovalHeight / 2.0, ovalHeight, ovalHeight));
        // Swirling rings inside, turned a little from one picture to the next.
        graphics.setStroke(new BasicStroke(3f));
        for (int ring = 1; ring <= 3; ring++) {
            double size = ovalHeight * (0.25 + 0.22 * ring);
            int start = (int) Math.round(pulse * 90 + ring * 70);
            graphics.setPaint(alpha(RIM, 0.35 + 0.1 * ring));
            graphics.drawArc((int) Math.round(-size / 2), (int) Math.round(-size / 2), (int) Math.round(size),
                    (int) Math.round(size), start, 200);
        }
        // A bright rim.
        graphics.setStroke(new BasicStroke(lit ? 6f : 4f));
        graphics.setPaint(alpha(RIM, lit ? 1 : 0.85));
        graphics.draw(new Ellipse2D.Double(-ovalHeight / 2.0 + 2, -ovalHeight / 2.0 + 2, ovalHeight - 4, ovalHeight - 4));
        graphics.dispose();
        return picture;
    }

    private static Color alpha(Color colour, double share) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(),
                (int) Math.round(255 * Math.max(0, Math.min(1, share))));
    }

    public void placeAt(double x, double y) {
        feetX = x;
        feetY = y;
        placed = true;
        moveTo((int) Math.round(x) - ovalWidth / 2, (int) Math.round(y) - ovalHeight);
        setDimensions(ovalWidth, ovalHeight);
    }

    // The pulse moves on (called once per update by the zone it stands in).
    public void update() {
        age++;
    }

    // Drawn brighter while the mouse is on it (the zone sets it before drawing).
    public void setHovered(boolean hovered) {
        this.hovered = hovered;
    }

    @Override
    public void draw(Canvas canvas) {
        BufferedImage[] pictures = hovered ? litFrames : frames;
        BufferedImage picture = pictures[(age % PULSE_UPDATES) * PULSE_FRAMES / PULSE_UPDATES];
        // The oval's foot stands on the feet point.
        int left = (int) Math.round(feetX) - pictureWidth / 2;
        int top = (int) Math.round(feetY) - ovalHeight - (pictureHeight - ovalHeight) / 2;
        canvas.drawImage(picture, left, top);
    }

    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    // True if a world point is on the oval (or just below its foot).
    public boolean isUnder(double worldX, double worldY) {
        return open && placed && Math.abs(worldX - feetX) <= ovalWidth / 2.0 + 6
                && worldY >= feetY - ovalHeight && worldY <= feetY + 15;
    }

    public String getAreaId() {
        return areaId;
    }

    // The area walking into it leads to (where its twin stands).
    public String getTargetAreaId() {
        return targetAreaId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public TownPortal getTwin() {
        return twin;
    }

    // True for the twin standing in the town.
    public boolean isTownSide() {
        return townSide;
    }

    public AreaInstance getHome() {
        return home;
    }

    // The instance it stands in from now on; unplaced until that zone finds it a spot.
    void moveInto(AreaInstance instance) {
        home = instance;
        placed = false;
    }

    public boolean isIn(AreaInstance instance) {
        return open && home == instance;
    }

    public boolean isPlaced() {
        return placed;
    }

    public double getFeetX() {
        return feetX;
    }

    public double getFeetY() {
        return feetY;
    }

    public boolean isOpen() {
        return open;
    }

    // Closes it and its twin: both vanish from the world and from clicks.
    void close() {
        open = false;
        if (twin != null) {
            twin.open = false;
        }
    }

    public static int getOvalHeight() {
        return ovalHeight;
    }

    public static int getOvalWidth() {
        return ovalWidth;
    }

    public String describe() {
        return String.format(java.util.Locale.ROOT, "portal in %s at (%.0f, %.0f) to %s, open %b, placed %b", areaId,
                feetX, feetY, targetAreaId, open, placed);
    }
}
