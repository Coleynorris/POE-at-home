package Exile;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Ground Slam's look, made of the game's own particle textures (resources/poe/skills/ground_slam, spec 082).
// The skill plays T:miscanimated r367 GroundSlamImpact = Metadata/Effects/Spells/ground_slam_02/groundslam_impact.ao
// (Metadata/Particles/ground_slam_2/wave.pet, ground_slam.pet, ground_slam_dust_ring.pet) and the rock spines of
// r2175-r2178 GroundSlamSpikeCluster..4 (ground_slam_02/clusterspines1-4.ao: skinned rock meshes, with
// Particle_burst.pet's dust and rubble along their line). How the files were unpacked:
// C:\Projects\poe-extract\out\skillfx082 (the .pet/.ao as JSON, the .mat files, the PNGs).
//
// The layers, with the game's numbers (.pet curves of 7 points over a particle's life; sizes and speeds in the
// game's world units, drawn at PX_PER_WORLD_UNIT):
// - on the ground: the shock wave (wave.pet, flash2: a fan of rays pointing forward, drawn in the colour of lit
//   dust) and the dust ring (ground_slam_dust_ring.pet, Dirt_Charge laid flat and pushed out all round);
//   then the dust burst (ground_slam.pet's Dirt_Charge, stretched along its flight) at the impact and along each
//   spine as the wave passes it, and the rock spines over it (drawn strips filled with the rubble decal of
//   Particle_burst.pet: the spine meshes have no picture), all under the creatures;
// - over the creatures: the specks of dirt (ground_slam.pet's dust_particles).
// Left out: the screen distortion (warp_cirlce_3d, fat_shimmer, caustics_weak), the 3D shock-wave curtain
// (round_shockwave.mat on the shieldbarrier.fmt mesh) and the debris rock meshes (debris_rock9.fmt).
// Pictures are prepared once (turned to DIRECTIONS directions), so a slam draws only plain image copies, except
// its shock wave (one turned picture for 12 updates).
public final class GroundSlamArt {
    private static final String FOLDER = "poe/skills/ground_slam/";
    // The .pet's world units in pixels: Player.PIXELS_PER_UNIT per game unit of distance, 10.87 world units to
    // the unit (the game's tile of 250 world units is 23 units; unverified, as PIXELS_PER_UNIT).
    public static final double PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT / 10.87;
    private static final double SECONDS_PER_UPDATE = 1 / 60.0;
    public static final int DIRECTIONS = 16;
    // The weapon meets the ground this far in front of the feet (the impact's "mid" and "cyl" bones).
    public static final double IMPACT_AHEAD = 35;
    // The wave runs from the feet to the spines' ends in this many updates: on the video the dust reaches the
    // cone's end one frame (0.1 s) after the weapon lands (YouTube EQYAeIBkVTA 3:43.2 -> 3:43.3).
    // 4 updates (67 ms): f044 already shows the whole cone, so the far dust must be well out by then.
    public static final int FRONT_UPDATES = 4;

    // A particle's alpha over its life (colour curves of the .pet).
    private static final double[] WAVE_ALPHA = {0, 1, 0.869565, 0.678261, 0.469565, 0.234783, 0};
    private static final double[] SPECK_ALPHA = {1, 0.721739, 0.495652, 0.33913, 0.217391, 0.113043, 0.0608696};
    // Speeds (world units a second) over a particle's life.
    private static final double[] DUST_SPEED = {651.592, 509.427, 225.095, 59.2356, 59.2357, 106.624, 65.1796};
    private static final double[] SPECK_SPEED = {1531.76, 972.338, 537.589, 347.041, 213.657, 137.438, 119.877};
    private static final double[] SPECK_SIZE = {70.2582, 99.8406, 107.236, 108.165, 114.928, 121.691, 125.38};

    // wave.pet (flash1.mat: flash2_DXT5, Col_RGB_Mult 2, 1.2547, 0.5714 x Multiplier 0.2919, additive): one
    // particle, 0.2 s, 291.6 -> 478.1 wide, stretched 0.466 -> 1.488 along its way (forward), flat on the ground.
    public static final int WAVE_UPDATES = 12;
    private static final double[] WAVE_SIZE = {291.587, 478.084};
    private static final double[] WAVE_STRETCH = {0.466403, 1.48781};
    private static final double[] WAVE_TINT = {2 * 0.2919, 1.2547 * 0.2919, 0.5714 * 0.2919};
    // Drawn a little brighter than its tint (see FireballArt.toGlow): the game adds its light to the sand. On the
    // video (f043-f044) the wave shows only as a pale flash of dust, never orange (an orange fan over our pale
    // sand read as fire), so its rays keep their shape but take the colour of lit dust (chosen by eye on f043).
    private static final double WAVE_GLOW = 1.2;
    private static final Color WAVE_COLOUR = new Color(214, 192, 158);
    private static final float WAVE_OPACITY = 0.55f;
    // ground_slam_dust_ring.pet (Dirt_Charge, flat, random turn): 217.5 a second over 0.1 s = 22 puffs (drawn: 8,
    // the same size), 286.4 wide (+-22.8), 0.5 s (+-20 %), pushed out at 169.8 a second all round.
    public static final int RING_PUFFS = 8;
    private static final int RING_EMIT_UPDATES = 6;
    private static final double RING_SIZE = 286.391;
    private static final double RING_SIZE_VARIANCE = 22.8061;
    private static final double RING_SECONDS = 0.5;
    private static final double RING_SPEED = 169.823;
    // ground_slam.pet's Dirt_Charge: 1124.7 a second over 0.01 s = 11 puffs (drawn: 8) in a cone of 0.597 rad
    // (34 degrees) round the aim, 133.8 -> 253.9 wide (+-22.8), stretched 1.04 -> 2.66 along their flight,
    // 0.32 s (+-20 %). Particle_burst.pet throws the same dust (0.25 s) along each spine.
    public static final int BURST_PUFFS = 8;
    private static final double BURST_CONE = 0.596903;
    private static final double[] BURST_SIZE = {133.847, 253.912};
    private static final double BURST_SIZE_VARIANCE = 22.82;
    private static final double[] BURST_STRETCH = {1.04041, 2.65882};
    private static final double BURST_SECONDS = 0.32;
    private static final double SPINE_BURST_SECONDS = 0.25;
    // ground_slam.pet's dust_particles (luminance as alpha, Col_RGB_Mult 0.1739, 0.1242, 0.0994): 461 a second
    // over 0.01 s = 5 sheets of specks in a cone of 0.565 rad, 0.5 s (+-30 %), emit scale 1.318.
    public static final int SPECK_SHEETS = 5;
    private static final double SPECK_CONE = 0.565487;
    private static final double SPECK_SECONDS = 0.5;
    private static final double SPECK_EMIT_SCALE = 1.31765;
    private static final double[] SPECK_TINT = {0.1739, 0.1242, 0.0994};
    // The spines: one line per spike cluster (four rows), spread over the wedge, from a fifth of the radius out
    // to the radius; Particle_burst.pet's rubble lies 0.75 s where the wave passed. Width: about a Drowned's
    // shoulders on the video's dark rock streaks (3:43.3-3:43.5).
    public static final int SPINES = 4;
    // The outer spines 31.5 degrees off the aim, near the edge of ground_slam.pet's dust cone (0.597 rad = 34
    // degrees): the video's cone is about 60 degrees across at its dense part and about 500 px wide at its end (f044).
    private static final double SPINE_SPREAD_DEGREES = 42;
    // Width at the thickest: the video's dark rock streaks (f045-f046) are about as wide as a monster's body.
    private static final double SPINE_WIDTH = 32;
    // Points along a spine: each a rock of its own width (some dipping in), so the strip reads as a row of broken
    // rock.
    private static final int SPINE_POINTS = 15;
    // The rubble texture is pale grey; the video's spines are dark rock, so it is darkened (chosen by eye on f045),
    // with a darker rim round it so the spine reads over the dust.
    private static final double[] SPINE_DARKEN = {0.36, 0.29, 0.22};
    private static final Color SPINE_RIM = new Color(22, 17, 12);
    private static final Color SPINE_BODY = new Color(40, 31, 23);
    // The lit ridge along the middle (light from above, as on the video's rocks), so the strip reads as raised rock.
    private static final Color SPINE_RIDGE = new Color(132, 112, 86);
    // The rubble stays solid for this share of its 0.75 s, then fades.
    private static final double SPINE_SOLID = 0.6;
    // The whole effect drawn this much larger than the .pet's sizes at PX_PER_WORLD_UNIT, and its spines this far
    // past the damage wedge's radius: on the video (f044, +100 ms) the dust cone reaches about 500 px from the
    // feet, 4 heights of the player, past the monsters it hit. Chosen by eye on that still, not a game number
    // (the world-unit scale is unverified); the damage wedge (ZoneScene) is unchanged.
    private static final double EFFECT_SCALE = 1.4;
    private static final double DRAWN = PX_PER_WORLD_UNIT * EFFECT_SCALE;
    public static final int RUBBLE_UPDATES = 45;
    // The dust's own grey, tinted to the brown of the video's dust (the material is lit by the scene): chosen by
    // eye on YouTube EQYAeIBkVTA 3:43.3 (219-226-0.1/f044), about (125, 95, 65) on the texture's grey of 200.
    // Not a game number. Drawn this much more opaque than the texture (the game's dust hides the ground on f044).
    private static final double[] DUST_TINT = {0.62, 0.48, 0.34};
    // The dust moves and grows over the .pet's life (0.32 s burst, 0.5 s ring) but stays on screen this many
    // times longer, fading by DUST_HOLD: on the video the cone stays thick for 200-300 ms (f044-f046, 3:43.3-3:43.5)
    // and a haze is left at +400-500 ms (f047-f048). Without it the dust was nearly gone at +250 ms. The game's
    // dust is lit and blended in ways Java2D can't copy, so this is chosen by eye on those stills. (The .pet's own
    // dust alpha is 1, 0.68, 0.45, 0.29, 0.16, 0.06, 0 over the shorter life.)
    private static final double DUST_LIFE_SCALE = 1.8;
    // The flat ring at the feet lingers as the haze (0.5 s x 1.4 = 0.7 s): the video's haze at +400-600 ms.
    private static final double RING_LIFE_SCALE = 1.4;
    private static final double[] DUST_HOLD = {1, 0.97, 0.9, 0.72, 0.45, 0.2, 0};
    private static final double DUST_GAIN = 2.0;
    // Prepared stretches of the flying dust (the drawn one is the nearest), and the base width of its pictures.
    private static final double[] STRETCH_STEPS = {1.0, 1.8, 2.6};
    private static final int DUST_BASE = 96;

    private static GroundSlamArt loaded;

    private BufferedImage wave;
    private BufferedImage[][] dustFlying;
    private BufferedImage[] dustHanging;
    private BufferedImage[] dustFlat;
    private BufferedImage[] specks;
    private TexturePaint rubble;
    private final Map<String, String> files = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private int pictures;
    private int slamsStarted;
    // Reused for the wave's placement each frame.
    private final AffineTransform wavePlace = new AffineTransform();

    private GroundSlamArt() {
        BufferedImage waveTexture = load("wave", "ground_slam_wave.png", "Art/particles/ground_slam_2/flash2_DXT5.dds");
        BufferedImage dustTexture = load("dust", "ground_slam_dust.png",
                "Art/Microtransactions/spell/shotgun_totem/textures/Dirt_Charge_DXT5.dds");
        BufferedImage speckTexture = load("specks", "ground_slam_specks.png",
                "Art/Microtransactions/spell/shotgun_totem/textures/dust_particles_DXT5.dds");
        BufferedImage rubbleTexture = load("spines", "ground_slam_rubble.png",
                "Art/particles/pom_cracks/rubble_01/rubble_01_RGBA_DXT5.dds (512 px of its 1024, halved)");
        if (waveTexture != null) {
            // Only the texture's top half holds the rays; the bottom half is black.
            wave = ImageLoader.tint(FireballArt.toGlow(waveTexture.getSubimage(0, 0, waveTexture.getWidth(),
                    waveTexture.getHeight() / 2), WAVE_TINT, true, WAVE_GLOW), WAVE_COLOUR);
            pictures++;
        }
        if (dustTexture != null) {
            BufferedImage dust = FireballArt.toGlow(dustTexture, DUST_TINT, false, DUST_GAIN);
            dustFlying = new BufferedImage[STRETCH_STEPS.length][DIRECTIONS];
            for (int s = 0; s < STRETCH_STEPS.length; s++) {
                for (int d = 0; d < DIRECTIONS; d++) {
                    dustFlying[s][d] = turned(dust, DUST_BASE, DUST_BASE * STRETCH_STEPS[s], d * 2 * Math.PI / DIRECTIONS);
                    pictures++;
                }
            }
            // The burst at its full size and stretch, where it hangs while it fades: drawn as a plain copy, as a
            // picture scaled every frame cost too much once the dust stayed longer (qa_skill_frame_time).
            double hangWidth = BURST_SIZE[1] * DRAWN;
            dustHanging = new BufferedImage[DIRECTIONS];
            for (int d = 0; d < DIRECTIONS; d++) {
                dustHanging[d] = turned(dust, hangWidth, hangWidth * BURST_STRETCH[1], d * 2 * Math.PI / DIRECTIONS);
                pictures++;
            }
            int ringBase = (int) Math.round(RING_SIZE * DRAWN);
            dustFlat = new BufferedImage[4];
            for (int q = 0; q < 4; q++) {
                dustFlat[q] = turned(dust, ringBase, ringBase, q * Math.PI / 2 - Math.PI / 2);
                pictures++;
            }
        }
        if (speckTexture != null) {
            BufferedImage speck = luminanceAlpha(speckTexture, SPECK_TINT);
            int base = (int) Math.round(SPECK_SIZE[SPECK_SIZE.length - 1] * SPECK_EMIT_SCALE * DRAWN);
            specks = new BufferedImage[]{turned(speck, base, base, -Math.PI / 2), turned(speck, base, base, Math.PI / 2)};
            pictures += 2;
        }
        if (rubbleTexture != null) {
            // Multiplied (not painted over), so the texture's light and dark rock faces stay.
            BufferedImage dark = FireballArt.toGlow(rubbleTexture, SPINE_DARKEN, false, 1.5);
            rubble = new TexturePaint(dark, new Rectangle(0, 0, dark.getWidth(), dark.getHeight()));
            pictures++;
        }
    }

    // The art, loaded the first time it is asked for and kept for the whole game.
    public static GroundSlamArt get() {
        if (loaded == null) {
            loaded = new GroundSlamArt();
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

    // dust_particles is drawn with its brightness as alpha (LuminanceAlpha) in the material's dark brown.
    private static BufferedImage luminanceAlpha(BufferedImage source, double[] tint) {
        BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int r = (int) Math.round(255 * Math.min(1, tint[0] * 2.5));
        int g = (int) Math.round(255 * Math.min(1, tint[1] * 2.5));
        int b = (int) Math.round(255 * Math.min(1, tint[2] * 2.5));
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int bright = Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255));
                int alpha = Math.min(255, bright * 2);
                out.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    // A picture resized to width x length, its top turned to point at `angle` (radians, x right, y down), in a
    // picture just large enough; drawn centred on the particle.
    private static BufferedImage turned(BufferedImage source, double width, double length, double angle) {
        AffineTransform turn = AffineTransform.getRotateInstance(angle + Math.PI / 2);
        Rectangle bounds = turn.createTransformedShape(new java.awt.geom.Rectangle2D.Double(-width / 2, -length / 2,
                width, length)).getBounds();
        BufferedImage image = ImageLoader.createCompatibleImage(bounds.width + 2, bounds.height + 2, Transparency.TRANSLUCENT);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.translate(image.getWidth() / 2.0, image.getHeight() / 2.0);
        g.transform(turn);
        g.drawImage(source, (int) Math.round(-width / 2), (int) Math.round(-length / 2), (int) Math.round(width),
                (int) Math.round(length), null);
        g.dispose();
        return image;
    }

    // Distance (world units) a particle has flown at a share of its life, its speed following a 7-point curve.
    static double travelled(double[] speed, double share, double seconds) {
        double total = 0;
        int segments = speed.length - 1;
        double end = Math.max(0, Math.min(1, share)) * segments;
        for (int i = 0; i < segments && i < end; i++) {
            double part = Math.min(1, end - i);
            double v0 = speed[i];
            double v1 = speed[i] + (speed[i + 1] - speed[i]) * part;
            total += (v0 + v1) / 2 * part;
        }
        return total * seconds / segments;
    }

    private static double lerp(double[] range, double share) {
        return range[0] + (range[1] - range[0]) * share;
    }

    // One particle of a slam. kind: RING (flat on the ground), BURST (flying dust), SPECKS. Its time starts after
    // `delay` updates and lasts `life`; it flies from (x, y) toward `angle`.
    private record Puff(int kind, double x, double y, double angle, int delay, int life, double sizeFactor,
                        double seconds, int variant) {
    }

    private static final int RING = 0;
    private static final int BURST = 1;
    private static final int SPECKS = 2;

    // One spine: its direction, where it starts and ends (px from the feet), its jagged half-widths, and the
    // corners of its outline (filled in place each frame, so drawing it makes no new arrays).
    private record Spine(double angle, double from, double to, double[] widths, int[] xs, int[] ys, int[] rimXs,
                         int[] rimYs, int[] ridgeXs, int[] ridgeYs) {
        Spine(double angle, double from, double to, double[] widths) {
            this(angle, from, to, widths, new int[widths.length * 2], new int[widths.length * 2],
                    new int[widths.length * 2], new int[widths.length * 2], new int[widths.length * 2],
                    new int[widths.length * 2]);
        }
    }

    // One slam: where the feet were, the aim, the wedge's radius, its particles and spines, its age in updates.
    public static final class Slam {
        private final double x;
        private final double y;
        private final double angle;
        private final double radius;
        private final List<Puff> puffs = new ArrayList<>();
        private final List<Spine> spines = new ArrayList<>();
        private final int life;
        private final long seed;
        private int age;

        private Slam(double x, double y, double angle, double radius, long seed) {
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.radius = radius;
            this.seed = seed;
            Random random = new Random(seed);
            double impactX = x + Math.cos(angle) * IMPACT_AHEAD;
            double impactY = y + Math.sin(angle) * IMPACT_AHEAD;
            for (int i = 0; i < RING_PUFFS; i++) {
                double turn = (i + random.nextDouble() * 0.6) * 2 * Math.PI / RING_PUFFS;
                double sizeFactor = 1 + (random.nextDouble() * 2 - 1) * RING_SIZE_VARIANCE / RING_SIZE;
                double seconds = RING_SECONDS * (1 + (random.nextDouble() * 2 - 1) * 0.2);
                puffs.add(new Puff(RING, impactX, impactY, turn, i * RING_EMIT_UPDATES / RING_PUFFS,
                        updates(seconds * RING_LIFE_SCALE), sizeFactor, seconds, random.nextInt(4)));
            }
            for (int i = 0; i < BURST_PUFFS; i++) {
                double turn = angle + ((i + 0.5) / BURST_PUFFS * 2 - 1) * BURST_CONE + (random.nextDouble() - 0.5) * 0.1;
                double seconds = BURST_SECONDS * (1 + (random.nextDouble() * 2 - 1) * 0.2);
                puffs.add(new Puff(BURST, impactX, impactY, turn, 0, updates(seconds * DUST_LIFE_SCALE),
                        1 + (random.nextDouble() * 2 - 1) * BURST_SIZE_VARIANCE / BURST_SIZE[0], seconds, 0));
            }
            for (int i = 0; i < SPECK_SHEETS; i++) {
                double turn = angle + ((i + 0.5) / SPECK_SHEETS * 2 - 1) * SPECK_CONE;
                double seconds = SPECK_SECONDS * (1 + (random.nextDouble() * 2 - 1) * 0.3);
                puffs.add(new Puff(SPECKS, impactX, impactY, turn, 0, updates(seconds), 1, seconds, random.nextInt(2)));
            }
            double spread = Math.toRadians(SPINE_SPREAD_DEGREES);
            for (int i = 0; i < SPINES; i++) {
                double turn = angle + ((i + 0.5) / SPINES * 2 - 1) * spread + (random.nextDouble() - 0.5) * Math.toRadians(8);
                double to = radius * EFFECT_SCALE * (0.88 + 0.12 * random.nextDouble());
                double from = radius * 0.2;
                double[] widths = new double[SPINE_POINTS];
                for (int k = 0; k < widths.length; k++) {
                    // Thick in the middle, pointed at both ends; every other point dips, so the edge is jagged.
                    double along = k / (widths.length - 1.0);
                    double rock = random.nextDouble() < 0.45 ? 0.3 + 0.35 * random.nextDouble()
                            : 0.7 + 0.3 * random.nextDouble();
                    widths[k] = SPINE_WIDTH * EFFECT_SCALE / 2 * Math.sin(Math.PI * along) * rock;
                }
                Spine spine = new Spine(turn, from, to, widths);
                spines.add(spine);
                // Particle_burst.pet's dust where the wave reaches the spine's middle and its end, flying outward.
                for (double share : new double[]{0.55, 0.95}) {
                    double at = from + (to - from) * share;
                    double seconds = SPINE_BURST_SECONDS * (1 + (random.nextDouble() * 2 - 1) * 0.2);
                    puffs.add(new Puff(BURST, x + Math.cos(turn) * at, y + Math.sin(turn) * at,
                            turn + (random.nextDouble() - 0.5) * 0.3, frontReaches(at, radius),
                            updates(seconds * DUST_LIFE_SCALE),
                            1 + (random.nextDouble() * 2 - 1) * BURST_SIZE_VARIANCE / BURST_SIZE[0], seconds, 0));
                }
            }
            int longest = WAVE_UPDATES;
            for (Puff puff : puffs) {
                longest = Math.max(longest, puff.delay() + puff.life());
            }
            for (Spine spine : spines) {
                longest = Math.max(longest, frontReaches(spine.to(), radius) + RUBBLE_UPDATES);
            }
            life = longest;
        }

        private static int updates(double seconds) {
            return Math.max(1, (int) Math.round(seconds / SECONDS_PER_UPDATE));
        }

        public int getAge() {
            return age;
        }

        public int getLife() {
            return life;
        }

        public boolean isOver() {
            return age >= life;
        }

        public void age() {
            age++;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getAngle() {
            return angle;
        }

        public double getRadius() {
            return radius;
        }
    }

    // The update (from the slam) at which the wave reaches this distance from the feet.
    private static int frontReaches(double distance, double radius) {
        return (int) Math.round(FRONT_UPDATES * Math.min(1, distance / Math.max(1, radius * EFFECT_SCALE)));
    }

    // A new slam at the feet (x, y) toward `angle`, its spines reaching the wedge's radius.
    public Slam start(double x, double y, double angle, double radius) {
        slamsStarted++;
        return new Slam(x, y, angle, radius, 7919L * slamsStarted);
    }

    public boolean isLoaded() {
        return wave != null || dustFlying != null || rubble != null;
    }

    // What lies under the creatures: the dust ring, the shock wave over it, the dust burst and the spines.
    public void drawGround(Canvas canvas, Slam slam) {
        if (dustFlat != null) {
            for (Puff puff : slam.puffs) {
                if (puff.kind() == RING) {
                    drawRingPuff(canvas, slam, puff);
                }
            }
        }
        if (wave != null && slam.age < WAVE_UPDATES) {
            double share = (slam.age + 0.5) / WAVE_UPDATES;
            float alpha = (float) FireballArt.along(WAVE_ALPHA, share);
            double width = lerp(WAVE_SIZE, share) * DRAWN;
            double stretch = lerp(WAVE_STRETCH, share);
            if (alpha > 0.01) {
                // The rays' foot (the texture's bottom middle) at the feet, the rays pointing along the aim.
                AffineTransform place = wavePlace;
                place.setToTranslation(slam.x, slam.y);
                place.rotate(slam.angle + Math.PI / 2);
                place.scale(width / wave.getWidth(), width / wave.getWidth() * stretch);
                place.translate(-wave.getWidth() / 2.0, -wave.getHeight());
                canvas.setOpacity(alpha * WAVE_OPACITY);
                canvas.drawImage(wave, place);
                canvas.resetOpacity();
            }
        }
        // The dust thrown forward, then the rock spines pushed up through it (over the dust so they read, as the
        // video's dark spines do on f045-f046). Both under the creatures: on the video (f044-f046) the monsters
        // stay plainly in sight over the dust and the rock.
        if (dustFlying != null) {
            for (Puff puff : slam.puffs) {
                if (puff.kind() == BURST) {
                    drawBurst(canvas, slam, puff);
                }
            }
        }
        if (rubble != null) {
            for (Spine spine : slam.spines) {
                drawSpine(canvas, slam, spine);
            }
        }
    }

    // What flies over the creatures: the specks of dirt.
    public void drawAir(Canvas canvas, Slam slam) {
        if (specks != null) {
            for (Puff puff : slam.puffs) {
                if (puff.kind() == SPECKS) {
                    drawSpecks(canvas, slam, puff);
                }
            }
        }
    }

    private static double share(Slam slam, Puff puff) {
        return (slam.age - puff.delay() + 0.5) / puff.life();
    }

    private void drawRingPuff(Canvas canvas, Slam slam, Puff puff) {
        double share = share(slam, puff);
        if (share < 0 || share > 1) {
            return;
        }
        double motion = Math.min(1, share * RING_LIFE_SCALE);
        double out = RING_SPEED * puff.seconds() * motion * DRAWN;
        double cx = puff.x() + Math.cos(puff.angle()) * out;
        double cy = puff.y() + Math.sin(puff.angle()) * out;
        // At its prepared size (the game's 286 +-23 units, the +-8 % dropped): a plain copy is far cheaper.
        drawCentred(canvas, dustFlat[puff.variant()], cx, cy, 1, FireballArt.along(DUST_HOLD, share));
    }

    private void drawBurst(Canvas canvas, Slam slam, Puff puff) {
        double share = share(slam, puff);
        if (share < 0 || share > 1) {
            return;
        }
        // Moves and grows over the game's life, then hangs where it got to while it fades (DUST_HOLD).
        double motion = Math.min(1, share * DUST_LIFE_SCALE);
        double out = travelled(DUST_SPEED, motion, puff.seconds()) * DRAWN;
        double alpha = FireballArt.along(DUST_HOLD, share);
        if (motion >= 1) {
            // Hanging at its full size: the prepared picture as it is (the puff's own +-9 % size is dropped).
            double reach = out + BURST_SIZE[1] * DRAWN * BURST_STRETCH[1] / 2;
            drawCentred(canvas, dustHanging[direction(puff.angle())], puff.x() + Math.cos(puff.angle()) * reach,
                    puff.y() + Math.sin(puff.angle()) * reach, 1, alpha);
            return;
        }
        double size = lerp(BURST_SIZE, motion) * DRAWN * puff.sizeFactor();
        double stretch = lerp(BURST_STRETCH, motion);
        // The puff's foot stays where it was thrown from (plus its flight); it grows and stretches outward.
        double reach = out + size * stretch / 2;
        double cx = puff.x() + Math.cos(puff.angle()) * reach;
        double cy = puff.y() + Math.sin(puff.angle()) * reach;
        int step = 0;
        for (int i = 1; i < STRETCH_STEPS.length; i++) {
            if (Math.abs(STRETCH_STEPS[i] - stretch) < Math.abs(STRETCH_STEPS[step] - stretch)) {
                step = i;
            }
        }
        BufferedImage picture = dustFlying[step][direction(puff.angle())];
        drawCentred(canvas, picture, cx, cy, size / DUST_BASE, alpha);
    }

    private void drawSpecks(Canvas canvas, Slam slam, Puff puff) {
        double share = share(slam, puff);
        if (share < 0 || share > 1) {
            return;
        }
        double out = travelled(SPECK_SPEED, share, puff.seconds()) * DRAWN;
        double size = FireballArt.along(SPECK_SIZE, share) * SPECK_EMIT_SCALE * DRAWN;
        BufferedImage picture = specks[puff.variant()];
        drawCentred(canvas, picture, puff.x() + Math.cos(puff.angle()) * out, puff.y() + Math.sin(puff.angle()) * out,
                size / picture.getWidth(), FireballArt.along(SPECK_ALPHA, share));
    }

    private static int direction(double angle) {
        return Math.floorMod((int) Math.round(angle / (2 * Math.PI / DIRECTIONS)), DIRECTIONS);
    }

    private static void drawCentred(Canvas canvas, BufferedImage picture, double x, double y, double scale, double alpha) {
        if (alpha <= 0.01 || scale <= 0) {
            return;
        }
        int width = (int) Math.round(picture.getWidth() * scale);
        int height = (int) Math.round(picture.getHeight() * scale);
        canvas.setOpacity((float) alpha);
        if (width == picture.getWidth() && height == picture.getHeight()) {
            // Unscaled: Java2D's plain copy, much cheaper than a scaled one.
            canvas.drawImage(picture, (int) Math.round(x - width / 2.0), (int) Math.round(y - height / 2.0));
        } else {
            canvas.drawImage(picture, (int) Math.round(x - width / 2.0), (int) Math.round(y - height / 2.0), width,
                    height);
        }
        canvas.resetOpacity();
    }

    // A spine: a jagged strip of dark rubble with a darker rim, from its start out to where the wave has reached,
    // solid for SPINE_SOLID of the rubble's 0.75 s, then fading.
    private void drawSpine(Canvas canvas, Slam slam, Spine spine) {
        double front = slam.radius * EFFECT_SCALE * Math.min(1, (slam.age + 1) / (double) FRONT_UPDATES);
        double to = Math.min(spine.to(), front);
        if (to <= spine.from()) {
            return;
        }
        int sinceEnd = slam.age - frontReaches(spine.to(), slam.radius);
        double solid = RUBBLE_UPDATES * SPINE_SOLID;
        double fade = sinceEnd < solid ? 1 : 1 - (sinceEnd - solid) / (RUBBLE_UPDATES - solid);
        if (fade <= 0.01) {
            return;
        }
        outline(slam, spine, to, 1, 0, spine.xs(), spine.ys());
        outline(slam, spine, to, 1.35, 0, spine.rimXs(), spine.rimYs());
        outline(slam, spine, to, 0.3, -3, spine.ridgeXs(), spine.ridgeYs());
        // The rim and a solid dark body (rock, not see-through), the rubble texture over it for its broken surface.
        canvas.setOpacity((float) (0.95 * fade));
        canvas.drawPolygon(spine.rimXs(), spine.rimYs(), SPINE_RIM);
        canvas.setOpacity((float) fade);
        canvas.drawPolygon(spine.xs(), spine.ys(), SPINE_BODY);
        canvas.drawPolygon(spine.xs(), spine.ys(), rubble);
        canvas.setOpacity((float) (0.6 * fade));
        canvas.drawPolygon(spine.ridgeXs(), spine.ridgeYs(), SPINE_RIDGE);
        canvas.resetOpacity();
    }

    // The spine's corners, its half-widths times `widen`, raised `lift` px on screen, into xs and ys.
    private static void outline(Slam slam, Spine spine, double to, double widen, int lift, int[] xs, int[] ys) {
        double cos = Math.cos(spine.angle());
        double sin = Math.sin(spine.angle());
        int points = spine.widths().length;
        for (int k = 0; k < points; k++) {
            double along = spine.from() + (spine.to() - spine.from()) * k / (points - 1.0);
            along = Math.min(along, to);
            double half = spine.widths()[k] * widen;
            double px = slam.x + cos * along;
            double py = slam.y + sin * along + lift;
            xs[k] = (int) Math.round(px - sin * half);
            ys[k] = (int) Math.round(py + cos * half);
            xs[points * 2 - 1 - k] = (int) Math.round(px + sin * half);
            ys[points * 2 - 1 - k] = (int) Math.round(py - cos * half);
        }
    }

    // Test hooks: the pictures held (all prepared at loading), the files and the game textures they came from,
    // the parts that could not be loaded.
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

    // How far the effect reaches at this age of the slam (in updates), measured on its drawn particles: {length
    // along the aim from the feet, width across it, angle between its outermost spines in degrees}, from the lit
    // parts only (alpha over a tenth), in world pixels.
    public double[] measure(Slam slam, int age) {
        BufferedImage probe = new BufferedImage(1400, 1400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = probe.createGraphics();
        Canvas canvas = new Canvas(g, probe);
        // The feet at the middle, aiming right.
        Slam turned = new Slam(700, 700, 0, slam.radius, slam.seed);
        turned.age = age;
        drawGround(canvas, turned);
        drawAir(canvas, turned);
        g.dispose();
        int far = 0;
        int top = Integer.MAX_VALUE;
        int bottom = -1;
        for (int y = 0; y < probe.getHeight(); y++) {
            for (int x = 700; x < probe.getWidth(); x++) {
                if ((probe.getRGB(x, y) >>> 24) > 25) {
                    far = Math.max(far, x - 700);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        double spread = 0;
        for (Spine spine : turned.spines) {
            spread = Math.max(spread, Math.abs(Math.toDegrees(spine.angle())));
        }
        return new double[]{far, bottom < 0 ? 0 : bottom - top + 1, 2 * spread};
    }
}
