package Exile.effects;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Heavy Strike's hit on a monster, made of the game's own particle textures (resources/poe/skills/heavy_strike,
// spec 082). The hit plays T:miscanimated r66 HeavyStrikeEffect = Metadata/Effects/Spells/heavy_strike_02/
// heavy_strike_hit.ao on the target: Metadata/Particles/heavy_strike_02/core_impact.pet and impact_back.pet on its
// "aux_hit_back" bone (the body, at the back of the blow). Their layers, with the .pet's numbers (curves of 7
// points over a particle's life; world units drawn at GroundSlamArt.PX_PER_WORLD_UNIT):
// - glow_head_grad (additive orange-red glow): 0.4 s, 206.9 -> 293.9 wide;
// - flash (additive white-orange star): 0.1 s, 131.4 wide;
// - impact (white spray of chips, alpha-tested, turned to its flight): core_impact 742 a second over 0.01 s =
//   7 all round, 36.1 wide (+-5.2), stretched 1.70, 0.3 s; impact_back 581 a second = 6 in a cone of 0.534 rad out
//   of the back of the target, 60.1 x 0.93 wide (+-9.4), white turning yellow, orange and red;
// - spark (orange sparks, stretched 4.65 along their flight): 608 a second = 6 all round, 0.3 s, falling.
// Left out: warp_circle_multi (a darkening ring of screen distortion) and the 0.02 s screen shake.
public final class HeavyStrikeArt {
    private static final String FOLDER = "poe/skills/heavy_strike/";
    private static final double K = GroundSlamArt.PX_PER_WORLD_UNIT;
    private static final double SECONDS_PER_UPDATE = 1 / 60.0;

    private static final double[] FADE = {1, 0.678261, 0.452174, 0.269565, 0.121739, 0.0347826, 0};
    private static final double[] GLOW_SIZE = {206.935, 219.167, 234.11, 249.054, 259.016, 275.995, 293.883};
    public static final int GLOW_UPDATES = 24;
    private static final double FLASH_SIZE = 131.359;
    public static final int FLASH_UPDATES = 6;
    // Alpha gains over the textures' brightness (FireballArt.toGlow), chosen by eye on the video's f019-f020
    // (not game numbers): the glow is a see-through red haze over the target there, the flash and the chips
    // bright white.
    private static final double GLOW_GAIN = 0.45;
    private static final double FLASH_GAIN = 2.0;
    private static final double CHIP_GAIN = 1.8;
    public static final int CHIP_UPDATES = 18;
    private static final double[] CHIP_SPEED = {361.176, 113.077, 59.4133, 32.5815, 17.249, 9.58278, 9.58278};
    private static final double[] CHIP_OPACITY = {1, 0.86087, 0.747826, 0.643478, 0.565217, 0.521739, 0.513044};
    private static final double CHIP_STRETCH = 1.70435;
    public static final int CORE_CHIPS = 7;
    private static final double CORE_SIZE = 36.0693;
    private static final double CORE_SIZE_VARIANCE = 5.17516;
    public static final int BACK_CHIPS = 6;
    private static final double BACK_SIZE = 60.1209 * 0.930435;
    private static final double BACK_SIZE_VARIANCE = 9.41022;
    private static final double BACK_CONE = 0.534071;
    // impact_back's colour over its life (white, pale yellow, orange, red), and the alpha it keeps.
    private static final Color[] BACK_COLOURS = {new Color(0xffffff), new Color(0xffeebb), new Color(0xffcf77),
            new Color(0xffa542), new Color(0xf21800)};
    private static final double[] BACK_ALPHA = {1, 0.86, 0.75, 0.64, 0.56, 0.52, 0.51};
    public static final int SPARKS = 6;
    private static final double[] SPARK_SPEED = {1040.12, 381.984, 242.102, 177.542, 134.501, 134.501, 134.501};
    private static final double SPARK_STRETCH = 4.64655;
    private static final double SPARK_GRAVITY = 329.841;
    // A spark is 3 world units wide (2.4 px): drawn at least 2 px wide so it shows at all.
    private static final double SPARK_LENGTH = 3.04348 * SPARK_STRETCH * K;
    private static final double SPARK_WIDTH = 2;
    // The hit is drawn this share of the monster's height above its feet (impact_back's offset -0.45 of the
    // body, from the "aux_hit_back" bone at the chest).
    public static final double BODY_SHARE = 0.55;

    private static HeavyStrikeArt loaded;

    private BufferedImage glow;
    private BufferedImage flash;
    private BufferedImage[] chips;
    private BufferedImage spark;
    private final Map<String, String> files = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private int pictures;
    private int hitsStarted;

    private HeavyStrikeArt() {
        BufferedImage glowTexture = load("glow", "heavy_strike_glow.png", "Art/particles/heavy_strike_02/fx/glow_head_grad.dds");
        BufferedImage flashTexture = load("flash", "heavy_strike_flash.png", "Art/particles/heavy_strike_02/fx/flash.dds");
        BufferedImage chipTexture = load("chips", "heavy_strike_impact.png", "Art/particles/heavy_strike_02/fx/impact.dds");
        BufferedImage sparkTexture = load("sparks", "heavy_strike_spark.png", "Art/particles/heavy_strike_02/fx/spark.dds");
        if (glowTexture != null) {
            // Made at its largest size once; drawn smaller with a plain copy.
            int size = (int) Math.round(GLOW_SIZE[GLOW_SIZE.length - 1] * K);
            glow = ImageLoader.scaled(FireballArt.toGlow(glowTexture, new double[]{1, 1, 1}, true, GLOW_GAIN), size, size);
            pictures++;
        }
        if (flashTexture != null) {
            int size = (int) Math.round(FLASH_SIZE * K);
            flash = ImageLoader.scaled(FireballArt.toGlow(flashTexture, new double[]{1, 1, 1}, true, FLASH_GAIN), size, size);
            pictures++;
        }
        if (chipTexture != null) {
            // The spray points up in the texture: turned to point right (+x), the way drawImageAlong lays it.
            BufferedImage right = quarterTurn(chipTexture);
            chips = new BufferedImage[BACK_COLOURS.length];
            for (int i = 0; i < BACK_COLOURS.length; i++) {
                Color c = BACK_COLOURS[i];
                // The texture's own grey-green is laid over with the particle's colour (the game lights it
                // white-hot; the video's spikes are white), its shape (alpha) kept.
                chips[i] = FireballArt.toGlow(ImageLoader.tint(right, new Color(c.getRed(), c.getGreen(), c.getBlue(), 210)),
                        new double[]{1, 1, 1}, false, CHIP_GAIN);
                pictures++;
            }
        }
        if (sparkTexture != null) {
            spark = FireballArt.toGlow(sparkTexture, new double[]{1, 1, 1}, false, 1);
            pictures++;
        }
    }

    public static HeavyStrikeArt get() {
        if (loaded == null) {
            loaded = new HeavyStrikeArt();
        }
        return loaded;
    }

    private BufferedImage load(String part, String file, String from) {
        files.put(part, file + " from " + from);
        try {
            return ImageLoader.load(FOLDER + file);
        } catch (RuntimeException e) {
            missing.put(part, e.getMessage());
            return null;
        }
    }

    private static BufferedImage quarterTurn(BufferedImage source) {
        BufferedImage out = new BufferedImage(source.getHeight(), source.getWidth(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                // (x, y) -> (height - 1 - y, x): a clockwise quarter turn, so the texture's top ends on the right.
                out.setRGB(source.getHeight() - 1 - y, x, source.getRGB(x, y));
            }
        }
        return out;
    }

    // One flying chip or spark: its direction, size factor and life in updates.
    private record Bit(double angle, double size, int life) {
    }

    // One hit: the point on the monster's body, the blow's direction (from the player to the monster), its bits,
    // its age in updates.
    public static final class Impact {
        private final double x;
        private final double y;
        private final double blow;
        private final List<Bit> core = new ArrayList<>();
        private final List<Bit> back = new ArrayList<>();
        private final List<Bit> sparks = new ArrayList<>();
        private int age;

        private Impact(double x, double y, double blow, Random random) {
            this.x = x;
            this.y = y;
            this.blow = blow;
            for (int i = 0; i < CORE_CHIPS; i++) {
                core.add(new Bit((i + random.nextDouble()) * 2 * Math.PI / CORE_CHIPS,
                        (CORE_SIZE + (random.nextDouble() * 2 - 1) * CORE_SIZE_VARIANCE) * K, CHIP_UPDATES));
            }
            for (int i = 0; i < BACK_CHIPS; i++) {
                back.add(new Bit(blow + ((i + 0.5) / BACK_CHIPS * 2 - 1) * BACK_CONE,
                        (BACK_SIZE + (random.nextDouble() * 2 - 1) * BACK_SIZE_VARIANCE) * K, CHIP_UPDATES));
            }
            for (int i = 0; i < SPARKS; i++) {
                sparks.add(new Bit((i + random.nextDouble()) * 2 * Math.PI / SPARKS, 1,
                        (int) Math.round(0.3 * (1 + (random.nextDouble() * 2 - 1) * 0.15) / SECONDS_PER_UPDATE)));
            }
        }

        public int getAge() {
            return age;
        }

        public void age() {
            age++;
        }

        public boolean isOver() {
            return age >= GLOW_UPDATES;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }
    }

    public Impact start(double x, double y, double blowAngle) {
        hitsStarted++;
        return new Impact(x, y, blowAngle, new Random(104729L * hitsStarted));
    }

    public boolean isLoaded() {
        return glow != null || flash != null || chips != null;
    }

    // Drawn over the creatures: the glow, the chips flying out, the flash, the sparks.
    public void draw(Canvas canvas, Impact hit) {
        int age = hit.age;
        if (glow != null && age < GLOW_UPDATES) {
            double share = (age + 0.5) / GLOW_UPDATES;
            drawCentred(canvas, glow, hit.x, hit.y, FireballArt.along(GLOW_SIZE, share) * K,
                    FireballArt.along(FADE, share));
        }
        if (chips != null && age < CHIP_UPDATES) {
            double share = (age + 0.5) / CHIP_UPDATES;
            double out = GroundSlamArt.travelled(CHIP_SPEED, share, 0.3) * K;
            double opacity = FireballArt.along(CHIP_OPACITY, share);
            for (Bit bit : hit.core) {
                drawChip(canvas, chips[0], hit, bit, out, opacity);
            }
            int colour = Math.min(BACK_COLOURS.length - 1, (int) (share * BACK_COLOURS.length));
            for (Bit bit : hit.back) {
                drawChip(canvas, chips[colour], hit, bit, out, FireballArt.along(BACK_ALPHA, share) * opacity);
            }
        }
        if (flash != null && age < FLASH_UPDATES) {
            double share = (age + 0.5) / FLASH_UPDATES;
            drawCentred(canvas, flash, hit.x, hit.y, flash.getWidth(), FireballArt.along(FADE, share));
        }
        if (spark != null) {
            for (Bit bit : hit.sparks) {
                if (age >= bit.life()) {
                    continue;
                }
                double share = (age + 0.5) / bit.life();
                double seconds = bit.life() * SECONDS_PER_UPDATE;
                double out = GroundSlamArt.travelled(SPARK_SPEED, share, seconds) * K;
                double t = share * seconds;
                double cx = hit.x + Math.cos(bit.angle()) * out;
                double cy = hit.y + Math.sin(bit.angle()) * out + SPARK_GRAVITY * t * t / 2 * K;
                double dx = Math.cos(bit.angle()) * SPARK_LENGTH / 2;
                double dy = Math.sin(bit.angle()) * SPARK_LENGTH / 2;
                canvas.drawImageAlong(spark, new Rectangle(0, 0, spark.getWidth(), spark.getHeight()), cx - dx, cy - dy,
                        cx + dx, cy + dy, SPARK_WIDTH);
            }
        }
    }

    // A chip: its picture laid along its flight, its foot `out` px from the hit point.
    private static void drawChip(Canvas canvas, BufferedImage picture, Impact hit, Bit bit, double out, double alpha) {
        if (alpha <= 0.01) {
            return;
        }
        double length = bit.size() * CHIP_STRETCH;
        double x1 = hit.x + Math.cos(bit.angle()) * out;
        double y1 = hit.y + Math.sin(bit.angle()) * out;
        canvas.setOpacity((float) alpha);
        canvas.drawImageAlong(picture, new Rectangle(0, 0, picture.getWidth(), picture.getHeight()), x1, y1,
                x1 + Math.cos(bit.angle()) * length, y1 + Math.sin(bit.angle()) * length, bit.size());
        canvas.resetOpacity();
    }

    private static void drawCentred(Canvas canvas, BufferedImage picture, double x, double y, double size, double alpha) {
        if (alpha <= 0.01 || size < 1) {
            return;
        }
        int side = (int) Math.round(size);
        canvas.setOpacity((float) alpha);
        canvas.drawImage(picture, (int) Math.round(x - side / 2.0), (int) Math.round(y - side / 2.0), side, side);
        canvas.resetOpacity();
    }

    // Test hooks: pictures held, the files and the game textures they came from, what could not be loaded, and
    // the lit size (alpha over a tenth) of the glow and the flash at an age, in px.
    public int countPictures() {
        return pictures;
    }

    public List<String> describeParts() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, String> entry : files.entrySet()) {
            lines.add(entry.getKey() + " = " + entry.getValue() + (missing.containsKey(entry.getKey()) ? " (MISSING)" : ""));
        }
        return lines;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double[] sizesAt(int age) {
        double glowSize = age < GLOW_UPDATES ? FireballArt.along(GLOW_SIZE, (age + 0.5) / GLOW_UPDATES) * K : 0;
        double flashSize = flash != null && age < FLASH_UPDATES ? flash.getWidth() : 0;
        return new double[]{glowSize, flashSize};
    }
}
