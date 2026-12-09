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

// Ground Slam's look. The skill plays T:miscanimated r367 GroundSlamImpact =
// Metadata/Effects/Spells/ground_slam_02/groundslam_impact.ao; its flat emitters are played as the game's
// particle file says (resources/poe/skills/groundslam/groundslam_particles.txt, exported by spec 085) by a
// ParticlePlayer (spec 087):
// - on the ground, under the creatures: wave.pet #0 (flash2, additive: a fan of rays pointing forward) and
//   ground_slam_dust_ring.pet #0 (Dirt_Charge laid flat, pushed out all round);
// - over the creatures: ground_slam.pet #3 (Dirt_Charge thrown forward, stretched along its flight) and #4
//   (dust_particles, the specks of dirt).
// Not played: ground_slam.pet #0 #1 #2 #5 (meshes: the warp spheres, the shock-wave curtain, the debris rocks),
// the distortion emitters, and the older rig.ao effect's emitters (groundslam.pet, shockwave_*,
// groundslammiddle*, ground_slam_shocksmoke.pet, groundslamsteam.pet).
// The project's own drawing: the rock spines of r2175-r2178 GroundSlamSpikeCluster..4 (ground_slam_02/
// clusterspines1-4.ao, skinned rock meshes) as strips filled with Particle_burst.pet's rubble decal, and the
// dust that file throws along them (Particle_burst.pet is not in the exported file: its Dirt_Charge is played
// with ground_slam.pet #3's numbers, the same material).
public final class GroundSlamArt {
    private static final String FOLDER = "poe/skills/ground_slam/";
    private static final String PARTICLES = "poe/skills/groundslam/";
    private static final String PARTICLE_FILE = PARTICLES + "groundslam_particles.txt";
    // The one world-unit scale, kept here for HeavyStrikeArt (ParticlePlayer holds it).
    public static final double PX_PER_WORLD_UNIT = ParticlePlayer.PX_PER_WORLD_UNIT;
    // The weapon meets the ground this far in front of the feet (the impact's "mid" and "cyl" bones).
    public static final double IMPACT_AHEAD = 35;
    // The emitters played, in drawing order: {file name, index}.
    static final String[][] PLAYED = {{"wave.pet", "0"}, {"ground_slam.pet", "3"}, {"ground_slam.pet", "4"},
            {"ground_slam_dust_ring.pet", "0"}};
    private static final int DUST = 1;

    // The wave's material intensity: flash1.mat's Col_RGB_Mult "Multiplier" 0.2919 (its colour 2 / 1.2547 / 0.5714
    // is the file's `tint`), read from C:/Projects/poe-extract/out/t02/groundslam/raw/art/particles/ground_slam_2/
    // flash1.mat; the exporter does not read the Multiplier, so it is held here and the export stays untouched.
    public static final double WAVE_GAIN = 0.2919;
    // The wave is added light (AdditiveBlend). Java2D can't add, so its picture is worked out over the ground it
    // lands on: the Strand's sand as it shows on screen, the mean of a 120 px box where particle_player_ground_slam
    // lands its lone slam (sand_before.png, logged with each run). On other ground the sum is close, not exact.
    public static final Color WAVE_GROUND = new Color(83, 83, 79);
    // Dirt_Charge has no tint in its material (the game lights it from the scene): its grey taken to the brown
    // of the video's dust, about (125, 95, 65) on the texture's grey of 200 (EQYAeIBkVTA 3:43.3, f044).
    public static final double[] DUST_TINT = {0.62, 0.48, 0.34};
    // The thrown dust's pictures (ground_slam.pet #3 only) drawn this much more opaque than the texture (up to
    // full): the game's dust cone hides the ground on f044 (its material's SmoothStep, Muddle and lighting graphs,
    // which Java2D can't copy, thicken it); with the texture's own alpha times the file's alpha curve the cone is
    // all but gone on the sand at +150 ms. The ring (22 puffs over each other) keeps the texture's alpha.
    public static final double DUST_GAIN = 2.0;

    // The wave runs from the feet to the spines' ends in this many updates: on the video the dust reaches the
    // cone's end one frame (0.1 s) after the weapon lands (YouTube EQYAeIBkVTA 3:43.2 -> 3:43.3).
    public static final int FRONT_UPDATES = 4;
    // The spines: one line per spike cluster (four rows), spread over the wedge, from a fifth of the radius out
    // to SPINE_REACH times it; Particle_burst.pet's rubble lies 0.75 s where the wave passed. They are the
    // project's drawing (the game's are rock meshes), sized by eye on the video (3:43.3-3:43.5).
    public static final int SPINES = 4;
    private static final double SPINE_SPREAD_DEGREES = 42;
    // The spines end at the wedge's edge (the hit area, ZoneScene.slamRadius): the file's dust is thrown past them
    // (1.4 matched the old dust, drawn x1.4; without that factor such spines outgrew the dust and hid it).
    public static final double SPINE_REACH = 1.0;
    private static final double SPINE_WIDTH = 32 * SPINE_REACH;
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
    public static final int RUBBLE_UPDATES = 45;

    private static GroundSlamArt loaded;

    private final ParticleFile file;
    private final ParticlePlayer player;
    private TexturePaint rubble;
    private final Map<String, String> files = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private int pictures;
    private int slamsStarted;

    private GroundSlamArt() {
        ParticleFile read = null;
        try {
            read = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("particles", e.getMessage());
        }
        file = read;
        List<ParticleFile.Emitter> emitters = new ArrayList<>();
        List<ParticlePlayer.Look> looks = new ArrayList<>();
        if (file != null) {
            for (String[] played : PLAYED) {
                ParticleFile.Emitter emitter = file.find(played[0], Integer.parseInt(played[1]));
                if (emitter == null) {
                    missing.put(played[0] + " #" + played[1], "not in " + PARTICLE_FILE);
                    continue;
                }
                emitters.add(emitter);
                looks.add(lookOf(emitter));
                files.put(emitter.name(), PARTICLES + emitter.texture() + " from " + emitter.text("texture_game"));
            }
        }
        player = new ParticlePlayer(PARTICLES, emitters, looks);
        for (String gone : player.getMissing()) {
            missing.put("texture", gone);
        }
        pictures += player.countPictures();
        files.put("spines", "ground_slam_rubble.png from "
                + "Art/particles/pom_cracks/rubble_01/rubble_01_RGBA_DXT5.dds (512 px of its 1024, halved)");
        try {
            BufferedImage rubbleTexture = ImageLoader.load(FOLDER + "ground_slam_rubble.png");
            // Multiplied (not painted over), so the texture's light and dark rock faces stay.
            BufferedImage dark = FireballArt.toGlow(rubbleTexture, SPINE_DARKEN, false, 1.5);
            rubble = new TexturePaint(dark, new Rectangle(0, 0, dark.getWidth(), dark.getHeight()));
            pictures++;
        } catch (RuntimeException e) {
            missing.put("spines", e.getMessage());
        }
    }

    // The eye-chosen colour of an emitter, or the file's own.
    private static ParticlePlayer.Look lookOf(ParticleFile.Emitter emitter) {
        if (emitter.name().equals("wave.pet #0")) {
            return new ParticlePlayer.Look(null, WAVE_GAIN, WAVE_GROUND, 1, false);
        }
        // The thrown dust hangs from its foot: Dirt_Charge's plume rises from the texture's bottom edge, so turned
        // along its flight it starts at the particle and goes forward (centred, half of each puff lay behind the
        // impact and the cone read as a bow-tie).
        if (emitter.name().equals("ground_slam.pet #3")) {
            return new ParticlePlayer.Look(DUST_TINT, 1, null, DUST_GAIN, true);
        }
        if (emitter.texture().startsWith("dirt_charge")) {
            return new ParticlePlayer.Look(DUST_TINT, 1, null, 1, false);
        }
        return ParticlePlayer.Look.FILE;
    }

    // The art, loaded the first time it is asked for and kept for the whole game.
    public static GroundSlamArt get() {
        if (loaded == null) {
            loaded = new GroundSlamArt();
        }
        return loaded;
    }

    // Distance (world units) a particle has flown at a share of its life, its speed following a 7-point curve
    // (used by HeavyStrikeArt).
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

    // One slam: where the feet were, the aim, the wedge's radius, the played effect, the spines and their dust,
    // its age in updates.
    public static final class Slam {
        private final double x;
        private final double y;
        private final double angle;
        private final double radius;
        private final ParticlePlayer.Effect impact;
        private final ParticlePlayer.Effect spineDust;
        private final List<Spine> spines = new ArrayList<>();
        private final int life;
        private final long seed;
        private int age;

        private Slam(ParticlePlayer player, double x, double y, double angle, double radius, long seed) {
            this.x = x;
            this.y = y;
            this.angle = angle;
            this.radius = radius;
            this.seed = seed;
            impact = player.start(x + Math.cos(angle) * IMPACT_AHEAD, y + Math.sin(angle) * IMPACT_AHEAD, angle, seed);
            spineDust = player.startEmpty(x, y, angle, seed);
            Random random = new Random(seed * 31 + 7);
            boolean dust = player.getEmitters().size() > DUST
                    && player.getEmitters().get(DUST).name().equals("ground_slam.pet #3");
            double spread = Math.toRadians(SPINE_SPREAD_DEGREES);
            for (int i = 0; i < SPINES; i++) {
                double turn = angle + ((i + 0.5) / SPINES * 2 - 1) * spread + (random.nextDouble() - 0.5) * Math.toRadians(8);
                double to = radius * SPINE_REACH * (0.88 + 0.12 * random.nextDouble());
                double from = radius * 0.2;
                double[] widths = new double[SPINE_POINTS];
                for (int k = 0; k < widths.length; k++) {
                    // Thick in the middle, pointed at both ends; every other point dips, so the edge is jagged.
                    double along = k / (widths.length - 1.0);
                    double rock = random.nextDouble() < 0.45 ? 0.3 + 0.35 * random.nextDouble()
                            : 0.7 + 0.3 * random.nextDouble();
                    widths[k] = SPINE_WIDTH / 2 * Math.sin(Math.PI * along) * rock;
                }
                spines.add(new Spine(turn, from, to, widths));
                // Particle_burst.pet's dust where the wave reaches the spine's middle and its end, flying outward.
                if (dust) {
                    for (double share : new double[]{0.55, 0.95}) {
                        double at = from + (to - from) * share;
                        player.addLater(spineDust, DUST, 1, x + Math.cos(turn) * at, y + Math.sin(turn) * at, turn,
                                frontReaches(at, radius), random);
                    }
                }
            }
            int longest = Math.max(impact.getLife(), spineDust.getLife());
            for (Spine spine : spines) {
                longest = Math.max(longest, frontReaches(spine.to(), radius) + RUBBLE_UPDATES);
            }
            life = longest;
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
            impact.update();
            spineDust.update();
        }

        private void setAge(int age) {
            this.age = age;
            impact.setAge(age);
            spineDust.setAge(age);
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

        // Test hooks: the four emitters played from the file, and the particles alive now (with the spines' dust).
        public ParticlePlayer.Effect getImpact() {
            return impact;
        }

        public int countLive() {
            return impact.countLive() + spineDust.countLive();
        }
    }

    // The update (from the slam) at which the wave reaches this distance from the feet.
    private static int frontReaches(double distance, double radius) {
        return (int) Math.round(FRONT_UPDATES * Math.min(1, distance / Math.max(1, radius * SPINE_REACH)));
    }

    // A new slam at the feet (x, y) toward `angle`, its spines reaching past the wedge's radius.
    public Slam start(double x, double y, double angle, double radius) {
        slamsStarted++;
        return new Slam(player, x, y, angle, radius, 7919L * slamsStarted);
    }

    // A slam with a chosen seed (test hook: the same seed plays the same particles).
    public Slam startSeeded(double x, double y, double angle, double radius, long seed) {
        return new Slam(player, x, y, angle, radius, seed);
    }

    public boolean isLoaded() {
        return file != null && player.isLoaded() && !player.getEmitters().isEmpty();
    }

    // What lies under the creatures: the rock spines, then the dust ring and the wave laid on the ground over
    // them (in the game the dust runs over the rocks; drawn under it, the spines' edges stood out as flat strips).
    public void drawGround(Canvas canvas, Slam slam) {
        if (rubble != null) {
            for (Spine spine : slam.spines) {
                drawSpine(canvas, slam, spine);
            }
        }
        player.drawGround(canvas, slam.impact);
    }

    // What is drawn over the creatures: the dust thrown forward (at the impact and along the spines) and the
    // specks (they face the camera).
    public void drawAir(Canvas canvas, Slam slam) {
        player.drawAir(canvas, slam.impact);
        // The spines' dust is the same FaceCamera emitter (#3): over the creatures too, and over the spines.
        player.drawAir(canvas, slam.spineDust);
    }

    // A spine: a jagged strip of dark rubble with a darker rim, from its start out to where the wave has reached,
    // solid for SPINE_SOLID of the rubble's 0.75 s, then fading.
    private void drawSpine(Canvas canvas, Slam slam, Spine spine) {
        double front = slam.radius * SPINE_REACH * Math.min(1, (slam.age + 1) / (double) FRONT_UPDATES);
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
    // the parts that could not be loaded, the file read and the player.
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

    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer getPlayer() {
        return player;
    }

    // How far the effect reaches at this age of the slam (in updates), drawn alone off screen: {length along the
    // aim from the feet, width across it, angle between its outermost spines in degrees, lit pixels}, from the lit
    // parts only (alpha over a tenth), in world pixels.
    public double[] measure(Slam slam, int age) {
        return measure(slam, age, true);
    }

    // The same, the particles only (`withSpines` false: no spines, no dust along them).
    public double[] measure(Slam slam, int age, boolean withSpines) {
        BufferedImage probe = new BufferedImage(1400, 1400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = probe.createGraphics();
        Canvas canvas = new Canvas(g, probe);
        // The feet at the middle, aiming right.
        Slam turned = new Slam(player, 700, 700, 0, slam.radius, slam.seed);
        turned.setAge(age);
        if (withSpines) {
            drawGround(canvas, turned);
        } else {
            player.drawGround(canvas, turned.impact);
        }
        drawAir(canvas, turned);
        g.dispose();
        int far = 0;
        int top = Integer.MAX_VALUE;
        int bottom = -1;
        int lit = 0;
        for (int y = 0; y < probe.getHeight(); y++) {
            for (int x = 0; x < probe.getWidth(); x++) {
                if ((probe.getRGB(x, y) >>> 24) > 25) {
                    lit++;
                    if (x >= 700) {
                        far = Math.max(far, x - 700);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
        }
        double spread = 0;
        for (Spine spine : turned.spines) {
            spread = Math.max(spread, Math.abs(Math.toDegrees(spine.angle())));
        }
        return new double[]{far, bottom < 0 ? 0 : bottom - top + 1, 2 * spread, lit};
    }
}
