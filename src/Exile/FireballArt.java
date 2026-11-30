package Exile;

import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The Fireball's look, built once from the game's own particle textures (resources/poe/skills/fireball,
// described line by line in fireball_effect.txt): a flame head with a fire streak behind it, turned to the
// flight direction, and an explosion of layers: on the ground a ring of fire and a shock wave of fire
// crescents flying out, in the air a flash and smoke. Everything is prepared when the art is first asked
// for (a zone's loading): the head and trail turned to ROTATIONS directions, and one ground and one air
// picture per update of the explosion, so drawing is one drawImage each. A part whose picture is
// missing is left out, and with no head or no explosion picture at all the caller keeps its placeholder.
public final class FireballArt {
    private static final String FOLDER = "poe/skills/fireball/";
    private static final String SETTINGS = FOLDER + "fireball_effect.txt";
    // Directions the flying picture is prepared in (7.5 degrees apart).
    public static final int ROTATIONS = 48;
    // Fireball's area of effect: active_skill_base_area_of_effect_radius 10 at gem level 1
    // (T:grantedeffectstatsetsperlevel r0, AdditionalStatsValues [10]), in pixels as the melee reach.
    // The build's Fireball hits one target; this only sizes the explosion picture.
    public static final double AREA_RADIUS_UNITS = 10;
    public static final int AREA_DIAMETER = (int) Math.round(2 * AREA_RADIUS_UNITS * Player.PIXELS_PER_UNIT);

    private static FireballArt loaded;

    // One picture of the flight, turned to a direction, with the head's centre in it.
    public record Turned(BufferedImage image, int headX, int headY) {
    }

    // One line of fireball_effect.txt.
    private record Part(String name, String file, String from, int frames, boolean additive, double[] tint,
                        double[] tint2, String layer, Map<String, double[]> numbers) {
        double[] get(String key) {
            return numbers.get(key);
        }

        double one(String key, double otherwise) {
            return numbers.containsKey(key) ? numbers.get(key)[0] : otherwise;
        }
    }

    private static final List<String> EXPLOSION = List.of("ring", "shockwave", "smoke", "flash");

    private final Map<String, Part> parts = new LinkedHashMap<>();
    private final Map<String, BufferedImage> pictures = new HashMap<>();
    // A layer's picture in the colour it cools to (tint2), when it has one.
    private final Map<String, BufferedImage> cooled = new HashMap<>();
    // Parts that could not be loaded, with the reason.
    private final Map<String, String> missing = new LinkedHashMap<>();
    private Turned[] flight;
    private BufferedImage[] burst;
    private BufferedImage[] ring;
    private int headVisibleSize;
    private int flashLargest;

    private FireballArt() {
        if (!GameFiles.exists(SETTINGS)) {
            // Every part keeps its placeholder.
            missing.put("all", SETTINGS + " not found");
            return;
        }
        for (String line : GameFiles.readLines(SETTINGS)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            Part part = parse(trimmed);
            parts.put(part.name(), part);
        }
        for (Part part : parts.values()) {
            try {
                BufferedImage image = ImageLoader.load(FOLDER + part.file());
                double glow = part.one("glow", 1);
                pictures.put(part.name(), toGlow(image, part.tint(), part.additive(), glow));
                if (part.tint2() != null) {
                    cooled.put(part.name(), toGlow(image, part.tint2(), part.additive(), glow));
                }
            } catch (RuntimeException e) {
                missing.put(part.name(), e.getMessage());
            }
        }
        if (pictures.containsKey("head")) {
            flight = turnFlight();
        }
        ring = explosionFrames("ground");
        burst = explosionFrames("air");
    }

    // The art, loaded the first time it is asked for and kept for the whole game.
    public static FireballArt get() {
        if (loaded == null) {
            loaded = new FireballArt();
        }
        return loaded;
    }

    private static Part parse(String line) {
        String[] words = line.split("\\s+");
        Map<String, String> values = new HashMap<>();
        for (int i = 1; i < words.length; i++) {
            int equals = words[i].indexOf('=');
            values.put(words[i].substring(0, equals), words[i].substring(equals + 1));
        }
        Map<String, double[]> numbers = new HashMap<>();
        for (String key : List.of("size", "alpha", "updates", "spread", "rise", "count", "glow")) {
            if (values.containsKey(key)) {
                numbers.put(key, numbers(values.get(key)));
            }
        }
        return new Part(words[0], values.get("file"), values.get("from"),
                Integer.parseInt(values.getOrDefault("frames", "1")), "additive".equals(values.get("blend")),
                numbers(values.getOrDefault("tint", "1,1,1")),
                values.containsKey("tint2") ? numbers(values.get("tint2")) : null, values.get("layer"), numbers);
    }

    private static double[] numbers(String text) {
        String[] items = text.split(",");
        double[] values = new double[items.length];
        for (int i = 0; i < items.length; i++) {
            values[i] = Double.parseDouble(items[i].trim());
        }
        return values;
    }

    // The game draws these textures additively (or with their brightness as alpha) after multiplying
    // them by its material's tint, clipped to full brightness: a bright pixel turns white-yellow, a dim
    // one orange or red. Java2D has no additive blending, so the tinted brightness becomes the alpha and
    // the colour is kept at full strength: over the dark ground it reads the same, and the black around
    // it is fully see-through. A picture with its own alpha (smoke) is only tinted. Glow raises the alpha
    // (up to full): added light stays bright over the mid-grey sand, where a see-through colour fades out.
    // Also used for the other skills' effect pictures (GroundSlamArt, HeavyStrikeArt).
    static BufferedImage toGlow(BufferedImage source, double[] tint, boolean additive, double gain) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage glow = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                double a = (argb >>> 24) / 255.0;
                double r = Math.min(1, ((argb >> 16) & 255) / 255.0 * tint[0]);
                double g = Math.min(1, ((argb >> 8) & 255) / 255.0 * tint[1]);
                double b = Math.min(1, (argb & 255) / 255.0 * tint[2]);
                if (additive) {
                    double bright = Math.max(r, Math.max(g, b));
                    if (bright <= 0) {
                        glow.setRGB(x, y, 0);
                        continue;
                    }
                    a *= bright;
                    r /= bright;
                    g /= bright;
                    b /= bright;
                }
                a = Math.min(1, a * gain);
                glow.setRGB(x, y, ((int) Math.round(a * 255) << 24) | ((int) Math.round(r * 255) << 16)
                        | ((int) Math.round(g * 255) << 8) | (int) Math.round(b * 255));
            }
        }
        return glow;
    }

    // One frame of a strip.
    private BufferedImage frame(String part, int index) {
        BufferedImage strip = pictures.get(part);
        int frames = parts.get(part).frames();
        int width = strip.getWidth() / frames;
        return strip.getSubimage((index % frames) * width, 0, width, strip.getHeight());
    }

    private static Graphics2D smooth(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    private static void drawCentred(Graphics2D g, BufferedImage image, double x, double y, double width,
                                    double height, float alpha) {
        if (alpha <= 0 || width < 1 || height < 1) {
            return;
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        g.drawImage(image, (int) Math.round(x - width / 2), (int) Math.round(y - height / 2),
                (int) Math.round(width), (int) Math.round(height), null);
    }

    // The flying picture pointing right (+x), head centre at (headX, middle): the fire streak behind
    // (aoe_trail, its bright end at the head, as fire.trl draws it from the ball backwards), then the
    // flame bits the head sheds (point.pet's fire_bits, left behind as it flies and fading), then the
    // head: the four flame frames over each other, turned a quarter each (the emitter turns each one
    // at random), so the core is bright white-yellow and the edges orange.
    private BufferedImage flyingRight(int headX, int height, int width) {
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(picture);
        double middle = height / 2.0;
        double head = parts.get("head").get("size")[0];
        if (pictures.containsKey("trail")) {
            double[] size = parts.get("trail").get("size");
            BufferedImage trail = pictures.get("trail");
            // Flipped: the texture's bright end is on its left; the head is on the right here.
            g.setComposite(AlphaComposite.SrcOver);
            int left = (int) Math.round(headX + head * 0.2 - size[0]);
            g.drawImage(trail, left + (int) size[0], (int) Math.round(middle - size[1] / 2), left,
                    (int) Math.round(middle + size[1] / 2), 0, 0, trail.getWidth(), trail.getHeight(), null);
        }
        double[][] shed = {{-0.95, 0.75, 0.30}, {-0.6, 0.85, 0.45}, {-0.3, 0.95, 0.65}};
        for (int i = 0; i < shed.length; i++) {
            double size = head * shed[i][1];
            drawTurned(g, frame("head", i + 1), headX + head * shed[i][0], middle, size, i + 1, (float) shed[i][2]);
        }
        g.setComposite(AlphaComposite.SrcOver);
        BufferedImage ball = headOnly();
        g.drawImage(ball, (int) Math.round(headX - ball.getWidth() / 2.0), (int) Math.round(middle - ball.getHeight() / 2.0),
                null);
        g.dispose();
        return picture;
    }

    // The head alone: the flame frames over each other, a quarter turn apart.
    private BufferedImage headOnly() {
        int size = (int) Math.ceil(parts.get("head").get("size")[0]);
        BufferedImage ball = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(ball);
        int frames = parts.get("head").frames();
        for (int i = 0; i < frames; i++) {
            drawTurned(g, frame("head", i), size / 2.0, size / 2.0, size, i, i == 0 ? 1f : 0.8f);
        }
        g.dispose();
        return ball;
    }

    private static void drawTurned(Graphics2D g, BufferedImage image, double x, double y, double size, int quarters,
                                   float alpha) {
        AffineTransform before = g.getTransform();
        g.rotate(quarters * Math.PI / 2, x, y);
        drawCentred(g, image, x, y, size, size, alpha);
        g.setTransform(before);
    }

    // The flying picture turned to each of the ROTATIONS directions, in pictures just large enough.
    private Turned[] turnFlight() {
        double head = parts.get("head").get("size")[0];
        double trail = pictures.containsKey("trail") ? parts.get("trail").get("size")[0] : head;
        // The trail's far end at the picture's left edge, its bright end a little inside the head.
        int headX = (int) Math.ceil(trail - head * 0.2);
        int width = headX + (int) Math.ceil(head / 2) + 2;
        int height = (int) Math.ceil(head) + 2;
        BufferedImage right = flyingRight(headX, height, width);
        headVisibleSize = visibleSize(headOnly());
        Turned[] turned = new Turned[ROTATIONS];
        for (int i = 0; i < ROTATIONS; i++) {
            double angle = i * 2 * Math.PI / ROTATIONS;
            AffineTransform turn = AffineTransform.getRotateInstance(angle, headX, height / 2.0);
            Rectangle bounds = turn.createTransformedShape(new Rectangle(0, 0, width, height)).getBounds();
            BufferedImage image = ImageLoader.createCompatibleImage(bounds.width + 2, bounds.height + 2,
                    Transparency.TRANSLUCENT);
            Graphics2D g = smooth(image);
            g.translate(-bounds.x + 1, -bounds.y + 1);
            g.transform(turn);
            g.drawImage(right, 0, 0, null);
            g.dispose();
            turned[i] = new Turned(image, headX - bounds.x + 1, (int) Math.round(height / 2.0) - bounds.y + 1);
        }
        return turned;
    }

    // The larger side of the lit part (alpha over a tenth) of a picture.
    private static int visibleSize(BufferedImage picture) {
        int left = Integer.MAX_VALUE;
        int right = -1;
        int top = Integer.MAX_VALUE;
        int bottom = -1;
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                if ((picture.getRGB(x, y) >>> 24) > 25) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? 0 : Math.max(right - left, bottom - top) + 1;
    }

    // A 7-point curve read at a share (0 to 1) of the layer's life, straight between points.
    static double along(double[] curve, double share) {
        if (curve.length == 1) {
            return curve[0];
        }
        double at = Math.max(0, Math.min(1, share)) * (curve.length - 1);
        int i = Math.min(curve.length - 2, (int) at);
        return curve[i] + (curve[i + 1] - curve[i]) * (at - i);
    }

    // The explosion's layers drawn on the ground (the ring, the shock wave) or in the air (smoke, then
    // the flash over it), loaded, in drawing order.
    private List<Part> layersOn(String layer) {
        List<Part> layers = new ArrayList<>();
        for (String name : EXPLOSION) {
            Part part = parts.get(name);
            if (part != null && pictures.containsKey(name) && layer.equals(part.layer())) {
                layers.add(part);
            }
        }
        return layers;
    }

    // One picture per update of the ground's or the air's layers together, or null if none loaded.
    private BufferedImage[] explosionFrames(String layer) {
        List<Part> layers = layersOn(layer);
        if (layers.isEmpty()) {
            return null;
        }
        int life = 0;
        double reach = 0;
        for (Part part : layers) {
            life = Math.max(life, (int) part.one("updates", 0));
            double[] spread = part.get("spread");
            double[] rise = part.get("rise");
            for (double size : part.get("size")) {
                reach = Math.max(reach, size + 2 * (spread == null ? 0 : spread[spread.length - 1])
                        + 2 * (rise == null ? 0 : rise[rise.length - 1]));
            }
        }
        int side = (int) Math.ceil(reach * AREA_DIAMETER) + 4;
        BufferedImage[] frames = new BufferedImage[life];
        for (int i = 0; i < life; i++) {
            BufferedImage image = ImageLoader.createCompatibleImage(side, side, Transparency.TRANSLUCENT);
            Graphics2D g = smooth(image);
            for (Part part : layers) {
                int updates = (int) part.one("updates", 0);
                if (i < updates) {
                    drawLayer(g, part, (i + 0.5) / updates, side / 2.0);
                }
            }
            g.dispose();
            frames[i] = image;
        }
        return frames;
    }

    // A layer at a share of its life, around (centre, centre). Its particles (count) fly out evenly round
    // the circle (spread) and rise (rise); on the ground each is turned to face where it flies (the shock
    // wave's crescents, rotation locked to their velocity), in the air they face the camera and the circle
    // is flattened, as seen from above at an angle. A layer with a cooled colour fades from one to the other.
    private void drawLayer(Graphics2D g, Part part, double share, double centre) {
        double size = along(part.get("size"), share) * AREA_DIAMETER;
        float alpha = (float) along(part.get("alpha"), share);
        double out = part.get("spread") == null ? 0 : along(part.get("spread"), share) * AREA_DIAMETER;
        double up = part.get("rise") == null ? 0 : along(part.get("rise"), share) * AREA_DIAMETER;
        boolean ground = "ground".equals(part.layer());
        int count = (int) part.one("count", 1);
        if (part.name().equals("flash")) {
            flashLargest = Math.max(flashLargest, (int) Math.round(size));
        }
        for (int k = 0; k < count; k++) {
            double angle = (k + 0.3) * 2 * Math.PI / count;
            double x = centre + Math.cos(angle) * out;
            double y = centre + Math.sin(angle) * out * (ground ? 1 : 0.6) - up;
            BufferedImage picture = part.frames() > 1 ? frame(part.name(), k) : pictures.get(part.name());
            AffineTransform before = g.getTransform();
            if (ground && out > 0) {
                // The crescent's bulge is at the top of its picture: turned to point outward.
                g.rotate(angle + Math.PI / 2, x, y);
            }
            if (cooled.containsKey(part.name())) {
                drawCentred(g, picture, x, y, size, size, (float) (alpha * (1 - share)));
                drawCentred(g, cooled.get(part.name()), x, y, size, size, (float) (alpha * share));
            } else {
                drawCentred(g, picture, x, y, size, size, alpha);
            }
            g.setTransform(before);
        }
    }

    // The flying picture for a direction (radians, x right, y down), or null: keep the placeholder.
    public Turned flying(double angle) {
        if (flight == null) {
            return null;
        }
        double step = 2 * Math.PI / ROTATIONS;
        int index = (int) Math.round(angle / step);
        return flight[Math.floorMod(index, ROTATIONS)];
    }

    // The explosion's pictures at an age in updates: the burst in the air, the ring on the ground
    // (either null when that layer is over or missing).
    public BufferedImage burstAt(int age) {
        return burst != null && age >= 0 && age < burst.length ? burst[age] : null;
    }

    public BufferedImage ringAt(int age) {
        return ring != null && age >= 0 && age < ring.length ? ring[age] : null;
    }

    public boolean hasExplosion() {
        return burst != null || ring != null;
    }

    public boolean hasFlight() {
        return flight != null;
    }

    // How long the explosion plays, in updates (its longest layer).
    public int explosionUpdates() {
        return Math.max(burst == null ? 0 : burst.length, ring == null ? 0 : ring.length);
    }

    // The explosion's frame size: the ring picture's last size (its lit fire is ringFireSize).
    public int explosionSize() {
        return ring == null ? 0 : (int) Math.round(along(parts.get("ring").get("size"), 1) * AREA_DIAMETER);
    }

    // The ring's fire at its last size: the lit part of its picture (alpha over a tenth), scaled.
    public int ringFireSize() {
        BufferedImage picture = pictures.get("ring");
        return picture == null ? 0 : (int) Math.round(visibleSize(picture) * (double) explosionSize() / picture.getWidth());
    }

    // Test hook: the lit span (alpha over a tenth) of the explosion's ground and air pictures at an age, in px.
    public int[] litSpanAt(int age) {
        BufferedImage ground = ringAt(age);
        BufferedImage air = burstAt(age);
        return new int[]{ground == null ? 0 : visibleSize(ground), air == null ? 0 : visibleSize(air)};
    }

    public int flashLargestSize() {
        return flashLargest;
    }

    public int explosionLayers() {
        int layers = 0;
        for (String part : EXPLOSION) {
            layers += pictures.containsKey(part) ? 1 : 0;
        }
        return layers;
    }

    public int explosionFrames() {
        return (burst == null ? 0 : burst.length) + (ring == null ? 0 : ring.length);
    }

    // The head's size as drawn: the frame's square, and the width of its lit part.
    public int headSize() {
        return parts.containsKey("head") ? (int) parts.get("head").get("size")[0] : 0;
    }

    public int headVisibleSize() {
        return headVisibleSize;
    }

    public int trailLength() {
        return parts.containsKey("trail") && pictures.containsKey("trail") ? (int) parts.get("trail").get("size")[0] : 0;
    }

    // Test hooks: the pictures read from files, and all the pictures held (those plus the prepared ones).
    public int countLoadedFiles() {
        return pictures.size();
    }

    public int countPictures() {
        return pictures.size() + (flight == null ? 0 : flight.length) + explosionFrames();
    }

    public boolean allLoaded() {
        return missing.isEmpty();
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    // Each part: its file, the game texture it came from, and whether it loaded.
    public List<String> describeParts() {
        List<String> lines = new ArrayList<>();
        for (Part part : parts.values()) {
            lines.add(part.name() + " = " + part.file() + " from " + part.from() + " (" + part.frames() + " frame"
                    + (part.frames() == 1 ? "" : "s") + ", " + (part.additive() ? "additive" : "own alpha")
                    + ", tint " + java.util.Arrays.toString(part.tint()) + ", loaded " + pictures.containsKey(part.name())
                    + ")");
        }
        return lines;
    }

    // For a file of the folder: the part it is ("head", "trail", "explosion: ring"...) and the game texture
    // it came from, or null if fireball_effect.txt doesn't name it.
    public String[] partOfFile(String file) {
        for (Part part : parts.values()) {
            if (part.file().equals(file)) {
                String role = part.name().equals("head") || part.name().equals("trail") ? part.name()
                        : "explosion: " + part.name();
                return new String[]{role, part.from()};
            }
        }
        return null;
    }

    // The file names of the flight's pictures, for the notes ("placeholder" if the head is missing).
    public String flightFiles() {
        if (flight == null) {
            return "placeholder";
        }
        return parts.get("head").file() + (pictures.containsKey("trail") ? " + " + parts.get("trail").file()
                : " (trail: placeholder)");
    }
}
