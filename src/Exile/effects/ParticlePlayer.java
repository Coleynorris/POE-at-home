package Exile.effects;

import Exile.actors.Player;
import Engine.Canvas;
import Engine.ImageLoader;
import Engine.ParticleBlend;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

// The one particle player. It plays a skill's particle file in two ways:
// - a burst (Ground Slam, the Decoy Totem: the constructor with emitters and looks, `start`, Effect below): every
//   particle of an emitter born at once (or, timed, over its emitter_duration);
// - live (the Fireball: `newPhase`, Phase / Source / Play at the end): each emitter spawns at its `rate` over
//   time, follows a moving head (a projectile), and trails are drawn as strips behind it.
// Both read the same file the same way and turn world units into pixels with PX_PER_WORLD_UNIT (a live source may
// be given its own scale: an area burst drawn at the skill's area). The burst way in detail:
//
// Plays emitters of a particle file (ParticleFile) as the file says: every particle is born at the effect's
// start (a `timed` player: over its emitter's time, below), ages one update (1/60 s) at a time, and is drawn with its curves at its share of its life (0 at birth,
// 1 at death). One scale turns the file's world units into pixels (PX_PER_WORLD_UNIT); nothing else changes
// the file's numbers. What it reads:
// - count: rate (mean over the emitter's life) x emitter_duration, rounded to the nearest whole, at least 1;
// - flight: `spread` is the cone's half-angle round the aim (pi = all round); `speed` (+- speed_variance) along
//   the ground, `speed_up` and `gravity` up from it (drawn as lifting the picture on screen);
// - life: lifetime x (1 +- lifetime_variance), the variance read as a share of the lifetime (unverified);
// - look: size x emit_scale (+- size_variance), stretch (the picture's length over its width), alpha x
//   emit_alpha, colour x the material's tint (baked into the picture at loading), flip_x / flip_y as a random
//   mirror (flip_y not on pictures turned along their flight); `rotation_lock Velocity` turns the picture's top
//   along the flight, `Random` one of RANDOM_TURNS turns;
//   `blend`: AdditiveBlend adds its light to the ground (worked out over the ground's colour the caller gives,
//   else brightness as alpha), AlphaBlend / AlphaTest keep the texture's alpha, a LuminanceAlpha graph takes the
//   texture's brightness as alpha.
// - layers: `face XYLock` (laid on the ground) is drawn under the creatures, the rest over them; in each layer
//   the additive emitters over the others.
// - `type CircleEmitter`: each particle leaves the effect's centre at its own random angle all round (the aim and
//   `spread` unused); the circle's radius, set by the effect's bones, is not in the file and is taken as 0
//   (unverified), unless the caller reads it from the effect's rig (live player: Source.setRing). `rotation_lock 1`
//   (an older file's yes/no lock) is read as Velocity (unverified).
// - timing, only for a player made `timed` (Ground Slam's keeps every particle born at the start, as spec 087):
//   an emitter starts at its first `start` line's time, and its particles are born evenly over its
//   emitter_duration (one every duration / count s), not all at once.
// Pictures are prepared at loading (turned to DIRECTIONS directions and a few stretches), so drawing makes no
// new pictures and no new arrays: each particle is one copy, scaled to its size (or, for a size that does not change over the life,
// the nearest of a ladder of prepared sizes 4 % apart, copied unscaled: within 2 % of its size).
// Not played: rotation_speed (the turn at birth is kept for its whole life), the colour curve's change over a life
// (its value at birth is baked), the alpha test's cut-off, mesh and distortion emitters.
public final class ParticlePlayer {
    // The file's world units in pixels: Player.PIXELS_PER_UNIT per game unit of distance, 10.87 world units to
    // the unit (the game's tile of 250 world units is 23 units). Unverified, as PIXELS_PER_UNIT.
    public static final double PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT / 10.87;
    public static final double SECONDS_PER_UPDATE = 1 / 60.0;
    // Prepared directions for pictures turned along their flight, and stretches between the curve's ends.
    public static final int DIRECTIONS = 16;
    private static final int STRETCH_STEPS = 3;
    // Prepared pictures are at most this wide (px); drawn scaled to the particle's size.
    private static final int MAX_BASE = 160;
    private static final int MIN_BASE = 24;
    private static final double SIZE_STEP = 1.04;
    // Prepared turns for `rotation_lock Random`: 4 made a visible cross of Ground Slam's dust ring and 8 a
    // regular star; with 24 the 22 puffs no longer line up.
    private static final int RANDOM_TURNS = 24;
    // Points of the height-from-gravity table (an acceleration curve integrated twice, over a life's share).
    private static final int GRAVITY_STEPS = 64;

    // Pictures made by every player since the game started: drawing must not add to it.
    private static int imagesMade;

    // What the caller knows about an emitter's material that the file does not hold (each logged by the caller):
    // - `tint` replaces the material's tint (null: the file's), for a material the game lights from the scene;
    // - `gain` multiplies the tint: the material's Col_RGB_Mult "Multiplier", which the exporter does not read
    //   (1: none);
    // - `ground`: for an additive emitter, the colour of the ground its light is added to (null: the tinted
    //   brightness becomes the alpha, as FireballArt does). Java2D has no additive blending: the picture is made
    //   so that blending it over that colour gives the sum the game draws, min(1, ground + light);
    // - `alphaGain` multiplies its pixels' alpha (up to full) at loading;
    // - `foot`: the picture hangs from its bottom edge instead of its centre (a texture whose plume rises from
    //   its bottom edge, turned along its flight: the plume starts where the particle is).
    // The picture of a mesh emitter (Phase.addMesh): its mesh seen from above at `pxPerUnit`, its forward (the
    // mesh's -y) up, painted at a share of the particle's life (0..1); `origin` is set to the mesh origin's place in
    // the picture (px). Null when it cannot be painted. `gain`: its colour's HDR gain (1: none). `onGround`: drawn
    // under the creatures.
    public interface MeshPainter {
        BufferedImage paint(double share, double pxPerUnit, double[] origin);

        double gain();

        boolean onGround();
    }

    // Where an emitter sits on its effect's rig at a time of the play (s): {x, y} in world units, the rig's forward
    // being -y and x to its side (EffectRig).
    public interface RigPath {
        double[] at(double seconds);
    }

    // The circle a circle emitter births on, from its effect's rig: the point at `around` (radians) round it at a
    // time of the play (s), {x, y} in world units from the play's point, in the rig's axes as RigPath.
    public interface RigRing {
        double[] at(double seconds, double around);
    }

    public record Look(double[] tint, double gain, Color ground, double alphaGain, boolean foot) {
        public static final Look FILE = new Look(null, 1, null, 1, false);
    }

    // A prepared picture cut to its visible pixels, and where its top-left corner lies from the particle's centre
    // (px, at the prepared size): the see-through border is never drawn.
    private record Prepared(BufferedImage image, double left, double top) {
    }

    // One emitter with its prepared pictures: [mirror variant][turn][stretch step][width step]. A particle whose
    // size changes over its life is drawn scaled from the one width prepared (`widths[0]`); one whose size curve
    // is flat is drawn as a plain copy of the nearest of a ladder of widths covering its size_variance, SIZE_STEP
    // apart (within 2 % of its size): a scaled copy of a large see-through picture costs several times a plain one.
    private static final class Played {
        final ParticleFile.Emitter emitter;
        final boolean ground;
        final boolean additive;
        final boolean velocity;
        final boolean circle;
        final boolean fixedSize;
        final boolean flipY;
        final int count;
        final double[] widths;
        final double[] stretches;
        final Prepared[][][][] pictures;
        // The height gravity gives (world units) at share i / GRAVITY_STEPS of a life of 1 s; a life of L s
        // gives L squared times it (the share is time over life, so the double integral scales by L^2).
        final double[] fall;
        final ParticleFile.Curve speed;
        final ParticleFile.Curve speedUp;
        final ParticleFile.Curve gravity;
        final ParticleFile.Curve size;
        final ParticleFile.Curve alpha;
        final ParticleFile.Curve stretch;
        final double emitAlpha;
        final double emitScale;

        Played(ParticleFile.Emitter emitter, BufferedImage texture, Look look) {
            this.emitter = emitter;
            ground = emitter.face().equals("XYLock");
            additive = emitter.blend().equals("AdditiveBlend");
            velocity = emitter.rotationLock().equals("Velocity") || emitter.rotationLock().equals("1");
            circle = emitter.type().equals("CircleEmitter");
            count = emitter.particles();
            speed = emitter.curve("speed", 0);
            speedUp = emitter.curve("speed_up", 0);
            gravity = emitter.curve("gravity", 0);
            size = emitter.curve("size", 0);
            alpha = emitter.curve("alpha", 1);
            stretch = emitter.curve("stretch", 1);
            emitAlpha = emitter.curve("emit_alpha", 1).at(0);
            emitScale = emitter.emitScale();
            fall = new double[GRAVITY_STEPS + 1];
            double rising = 0;
            double step = 1.0 / GRAVITY_STEPS;
            for (int i = 0; i < GRAVITY_STEPS; i++) {
                double acceleration = gravity.at((i + 0.5) * step);
                fall[i + 1] = fall[i] + rising * step + acceleration * step * step / 2;
                rising += acceleration * step;
            }
            fixedSize = size.max() - size.min() < 0.01 && size.max() > 0;
            if (fixedSize) {
                double smallest = Math.max(1, (size.max() - emitter.sizeVariance()) * emitScale * PX_PER_WORLD_UNIT);
                double largest = (size.max() + emitter.sizeVariance()) * emitScale * PX_PER_WORLD_UNIT;
                int count = 1 + (int) Math.ceil(Math.log(largest / smallest) / Math.log(SIZE_STEP));
                widths = new double[count];
                for (int k = 0; k < count; k++) {
                    widths[k] = smallest * Math.pow(SIZE_STEP, k);
                }
            } else {
                // Prepared at about the particle's size in the middle of its life, so most draws scale little.
                widths = new double[]{Math.max(MIN_BASE, Math.min(MAX_BASE,
                        Math.round(size.at(0.5) * emitScale * PX_PER_WORLD_UNIT)))};
            }
            double low = stretch.min();
            double high = stretch.max();
            int steps = high - low < 0.05 ? 1 : STRETCH_STEPS;
            stretches = new double[steps];
            for (int s = 0; s < steps; s++) {
                stretches[s] = steps == 1 ? (low + high) / 2 : low + (high - low) * s / (steps - 1);
            }
            int turns = velocity ? DIRECTIONS : RANDOM_TURNS;
            // flip_y on a picture turned along its flight would point it backward (Ground Slam's dust cone then
            // flew both ways): only flip_x, the mirror across the flight line, is kept for those (unverified).
            flipY = emitter.flipY() && !velocity;
            int mirrors = (emitter.flipX() ? 2 : 1) * (flipY ? 2 : 1);
            pictures = new Prepared[mirrors][turns][steps][widths.length];
            if (texture == null) {
                return;
            }
            BufferedImage plain = colour(texture, emitter, look);
            for (int m = 0; m < mirrors; m++) {
                boolean mirrorX = emitter.flipX() && (m & 1) != 0;
                boolean mirrorY = flipY && (emitter.flipX() ? (m & 2) != 0 : (m & 1) != 0);
                for (int t = 0; t < turns; t++) {
                    double angle = t * 2 * Math.PI / turns;
                    for (int s = 0; s < steps; s++) {
                        for (int k = 0; k < widths.length; k++) {
                            pictures[m][t][s][k] = turned(plain, widths[k], widths[k] * stretches[s], angle, mirrorX,
                                    mirrorY, look.foot() && velocity);
                        }
                    }
                }
            }
        }

        boolean drawable() {
            return pictures.length > 0 && pictures[0].length > 0 && pictures[0][0][0][0] != null;
        }

        int widthOf(double value) {
            int best = 0;
            for (int k = 1; k < widths.length; k++) {
                if (Math.abs(widths[k] - value) < Math.abs(widths[best] - value)) {
                    best = k;
                }
            }
            return best;
        }

        int stepOf(double value) {
            int best = 0;
            for (int s = 1; s < stretches.length; s++) {
                if (Math.abs(stretches[s] - value) < Math.abs(stretches[best] - value)) {
                    best = s;
                }
            }
            return best;
        }
    }

    // One particle: its emitter, where it is born (px), flight direction (radians, on the ground), life (s), the
    // random parts of its size and speed (world units), its mirror variant and turn, and when it is born
    // (updates after the effect's start).
    public record Particle(int emitter, double x, double y, double direction, double life, double sizeOffset,
                           double speedOffset, int mirror, int turn, int born) {
    }

    private final List<Played> played = new ArrayList<>();
    private final List<String> missing = new ArrayList<>();
    // The live phases' textures, each read once from the folder and shared by every source using it, and the
    // ones that could not be read (file -> reason).
    private final String folder;
    private final Map<String, BufferedImage> textures = new HashMap<>();
    private final Map<String, String> missingTextures = new LinkedHashMap<>();
    // Births follow the file's start time and emitter_duration (see the top).
    private final boolean timed;
    // Where the particle being drawn is (drawing happens on the game's one thread).
    private final double[] drawAt = new double[3];
    // The live sources added from now on read a `Subtractive` blend as taking their light away (ParticleBlend
    // SUBTRACT) instead of drawing it see-through (setReadsSubtractive; off: the other skills keep their look).
    private boolean readsSubtractive;

    // Sources added after this read the file's `Subtractive` blend as subtracted light (spec 105: Viper Strike's).
    public void setReadsSubtractive(boolean reads) {
        readsSubtractive = reads;
    }

    // The live sources added from now on also read, from the copies kept beside the file: the channel the material's
    // own graph takes as the alpha (GameMaterial.alphaChannel), and, for a material with no own graph, the picture its
    // kept shared graph samples by default (GameMaterial.sharedGraphPicture). Off: the other skills keep their look.
    private boolean readsGraphs;

    // Spec 107: Prismatic Burst's smoke and lava splash.
    public void setReadsGraphs(boolean reads) {
        readsGraphs = reads;
    }

    // The particles that fall under the ground plane (below the height of the play's point) are not drawn: the
    // game's ground hides them. Off: the other skills draw as before.
    private boolean hidesBelowGround;

    // Spec 107: Prismatic Burst's lava splash, which falls (its gravity) below the ground.
    public void setHidesBelowGround(boolean hides) {
        hidesBelowGround = hides;
    }

    public boolean hidesBelowGround() {
        return hidesBelowGround;
    }

    // The emitters to play, each with its texture (from `folder`, the file's PNG name) and look; every particle
    // born at the effect's start.
    public ParticlePlayer(String folder, List<ParticleFile.Emitter> emitters, List<Look> looks) {
        this(folder, emitters, looks, false);
    }

    // A player for live phases only (newPhase): textures from `folder`, read when a source asks for them.
    public ParticlePlayer(String folder) {
        this(folder, List.of(), List.of(), false);
    }

    // The same; `timed`: each emitter starts at its `start` time and spreads its births over its emitter_duration.
    public ParticlePlayer(String folder, List<ParticleFile.Emitter> emitters, List<Look> looks, boolean timed) {
        this.folder = folder;
        this.timed = timed;
        for (int i = 0; i < emitters.size(); i++) {
            ParticleFile.Emitter emitter = emitters.get(i);
            BufferedImage texture = null;
            try {
                texture = ImageLoader.load(folder + emitter.texture());
            } catch (RuntimeException e) {
                missing.add(emitter.name() + ": " + e.getMessage());
            }
            played.add(new Played(emitter, texture, looks.get(i)));
        }
    }

    // The texture in the emitter's colour: tint baked in, alpha by its blend.
    private static BufferedImage colour(BufferedImage texture, ParticleFile.Emitter emitter, Look look) {
        double[] tint = look.tint() != null ? look.tint() : emitter.tint();
        if (tint == null) {
            tint = new double[]{1, 1, 1};
        }
        // The colour at birth times the tint times the material's intensity (Col_RGB_Mult's Multiplier: a `gain`
        // line of the file, or the caller's).
        ParticleFile.Curve colour = emitter.curve("colour", 1);
        double gain = emitter.gain() * look.gain();
        tint = new double[]{tint[0] * colour.at(0, 0) * gain, tint[1] * colour.at(0, 1) * gain,
                tint[2] * colour.at(0, 2) * gain};
        boolean additive = emitter.blend().equals("AdditiveBlend");
        BufferedImage out;
        if (emitter.graphs().contains("LuminanceAlpha")) {
            out = luminanceAlpha(texture, tint);
        } else if (additive && look.ground() != null) {
            out = addedOver(texture, tint, look.ground());
        } else {
            out = FireballArt.toGlow(texture, tint, additive, look.alphaGain());
            imagesMade++;
        }
        return out;
    }

    // Light added to a ground of colour `ground`, as a picture blended over it: the game draws
    // min(1, ground + texture x tint) per channel (scaled by the texture's alpha); blending a colour C at alpha a
    // over the ground gives ground + a (C - ground), so a is the largest share of the room left above the ground
    // that the light fills, and C the colour that fills it. Over that ground the sum is exact; over a darker or
    // lighter one it is close. The alpha curve then scales the added light, as it does in the game.
    private static BufferedImage addedOver(BufferedImage source, double[] tint, Color ground) {
        BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        imagesMade++;
        double[] g = {ground.getRed() / 255.0, ground.getGreen() / 255.0, ground.getBlue() / 255.0};
        double[] added = new double[3];
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                double coverage = (argb >>> 24) / 255.0;
                double[] texel = {((argb >> 16) & 255) / 255.0, ((argb >> 8) & 255) / 255.0, (argb & 255) / 255.0};
                double alpha = 0;
                for (int c = 0; c < 3; c++) {
                    added[c] = Math.min(1, g[c] + texel[c] * tint[c] * coverage) - g[c];
                    if (g[c] < 1) {
                        alpha = Math.max(alpha, added[c] / (1 - g[c]));
                    }
                }
                if (alpha <= 0.004) {
                    out.setRGB(x, y, 0);
                    continue;
                }
                int[] rgb = new int[3];
                for (int c = 0; c < 3; c++) {
                    rgb[c] = (int) Math.round(255 * Math.min(1, g[c] + added[c] / alpha));
                }
                out.setRGB(x, y, ((int) Math.round(255 * Math.min(1, alpha)) << 24) | (rgb[0] << 16) | (rgb[1] << 8)
                        | rgb[2]);
            }
        }
        return out;
    }

    // The texture's brightness as alpha, in the tint's colour (the game's LuminanceAlpha graph).
    private static BufferedImage luminanceAlpha(BufferedImage source, double[] tint) {
        BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        imagesMade++;
        int r = (int) Math.round(255 * Math.min(1, tint[0]));
        int g = (int) Math.round(255 * Math.min(1, tint[1]));
        int b = (int) Math.round(255 * Math.min(1, tint[2]));
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int bright = Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255));
                int alpha = bright * (argb >>> 24) / 255;
                out.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    // A picture resized to width x length, its top turned to point at `angle` (radians, x right, y down),
    // mirrored if asked, centred on the particle (or, `foot`, its bottom edge on it), cut to its visible pixels.
    private static Prepared turned(BufferedImage source, double width, double length, double angle,
                                   boolean mirrorX, boolean mirrorY, boolean foot) {
        // The top points along `angle`: hung from its foot, the picture's centre lies half its length that way.
        double shiftX = foot ? Math.cos(angle) * length / 2 : 0;
        double shiftY = foot ? Math.sin(angle) * length / 2 : 0;
        AffineTransform turn = AffineTransform.getRotateInstance(angle + Math.PI / 2);
        Rectangle bounds = turn.createTransformedShape(new Rectangle2D.Double(-width / 2, -length / 2, width, length))
                .getBounds();
        BufferedImage image = ImageLoader.createCompatibleImage(bounds.width + 2, bounds.height + 2,
                Transparency.TRANSLUCENT);
        imagesMade++;
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.translate(image.getWidth() / 2.0, image.getHeight() / 2.0);
        g.transform(turn);
        g.scale(mirrorX ? -1 : 1, mirrorY ? -1 : 1);
        g.drawImage(source, (int) Math.round(-width / 2), (int) Math.round(-length / 2), (int) Math.round(width),
                (int) Math.round(length), null);
        g.dispose();
        // Cut to the pixels that show (alpha over 3 of 255).
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 3) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        double centreX = image.getWidth() / 2.0;
        double centreY = image.getHeight() / 2.0;
        if (maxX < 0) {
            return new Prepared(image, -centreX + shiftX, -centreY + shiftY);
        }
        BufferedImage cut = ImageLoader.createCompatibleImage(maxX - minX + 1, maxY - minY + 1, Transparency.TRANSLUCENT);
        imagesMade++;
        Graphics2D c = cut.createGraphics();
        c.setComposite(AlphaComposite.Src);
        c.drawImage(image, -minX, -minY, null);
        c.dispose();
        return new Prepared(cut, minX - centreX + shiftX, minY - centreY + shiftY);
    }

    // One playing effect: where it started, toward where, its particles and its age in updates.
    public final class Effect {
        private final double x;
        private final double y;
        private final double aim;
        private final long seed;
        private final List<Particle> particles = new ArrayList<>();
        private int age;
        private int lastDeath;

        private Effect(double x, double y, double aim, long seed) {
            this.x = x;
            this.y = y;
            this.aim = aim;
            this.seed = seed;
        }

        public int getAge() {
            return age;
        }

        // Test hook: the age the effect is drawn at.
        public void setAge(int age) {
            this.age = age;
        }

        public void update() {
            age++;
        }

        public boolean isOver() {
            return age >= lastDeath;
        }

        // Updates from the start until the last particle is gone.
        public int getLife() {
            return lastDeath;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getAim() {
            return aim;
        }

        public long getSeed() {
            return seed;
        }

        public List<Particle> getParticles() {
            return particles;
        }

        // Particles alive at the effect's age, of every emitter (or of one: its index in the player).
        public int countLive() {
            return countLive(-1);
        }

        public int countLive(int emitter) {
            int live = 0;
            for (Particle particle : particles) {
                if ((emitter < 0 || particle.emitter() == emitter) && isLive(particle)) {
                    live++;
                }
            }
            return live;
        }

        public boolean isLive(Particle particle) {
            int lived = age - particle.born();
            return lived >= 0 && lived * SECONDS_PER_UPDATE < particle.life();
        }

        // The particle's share of its life at the effect's age (0 at birth).
        public double share(Particle particle) {
            return (age - particle.born()) * SECONDS_PER_UPDATE / particle.life();
        }

        // Where it is drawn (px): {x, y on screen (lifted by its height), height in px}.
        public double[] position(Particle particle) {
            return position(particle, new double[3]);
        }

        // The same, written into `at` (drawing reuses one array: no new one per particle per frame).
        double[] position(Particle particle, double[] at) {
            Played p = played.get(particle.emitter());
            double share = Math.max(0, Math.min(1, share(particle)));
            double seconds = share * particle.life();
            double along = (p.speed.integral(share) * particle.life() + particle.speedOffset() * seconds)
                    * PX_PER_WORLD_UNIT;
            double up = (p.speedUp.integral(share) * particle.life() + fall(p.fall, share, particle.life()))
                    * PX_PER_WORLD_UNIT;
            at[0] = particle.x() + Math.cos(particle.direction()) * along;
            at[1] = particle.y() + Math.sin(particle.direction()) * along - up;
            at[2] = up;
            return at;
        }

        // Its width in px (the length is the width times its stretch).
        public double size(Particle particle) {
            Played p = played.get(particle.emitter());
            double share = Math.max(0, Math.min(1, share(particle)));
            return Math.max(0, (p.size.at(share) + particle.sizeOffset()) * p.emitScale * PX_PER_WORLD_UNIT);
        }

        public double alpha(Particle particle) {
            Played p = played.get(particle.emitter());
            return p.alpha.at(Math.max(0, Math.min(1, share(particle)))) * p.emitAlpha;
        }
    }

    // Height (world units) gained from gravity over the first `share` of a life of `life` s: the emitter's table
    // (a life of 1 s) read between its points, times life squared.
    private static double fall(double[] table, double share, double life) {
        if (share <= 0) {
            return 0;
        }
        double at = Math.min(1, share) * GRAVITY_STEPS;
        int i = Math.min(GRAVITY_STEPS - 1, (int) at);
        double height = table[i] + (table[i + 1] - table[i]) * (at - i);
        return height * life * life;
    }

    // A new effect at (x, y) toward `aim` (radians), every particle of every emitter born now.
    public Effect start(double x, double y, double aim, long seed) {
        Effect effect = new Effect(x, y, aim, seed);
        Random random = new Random(seed);
        for (int e = 0; e < played.size(); e++) {
            add(effect, e, played.get(e).count, x, y, aim, 0, random);
        }
        return effect;
    }

    // An effect with no particles yet, for addLater.
    public Effect startEmpty(double x, double y, double aim, long seed) {
        return new Effect(x, y, aim, seed);
    }

    // `count` particles of emitter `e` added to an effect at (x, y), born `delay` updates after its start, flying
    // toward `aim` (for a drawing that reuses an emitter elsewhere, as Ground Slam's spines do).
    public void addLater(Effect effect, int e, int count, double x, double y, double aim, int delay, Random random) {
        add(effect, e, count, x, y, aim, delay, random);
    }

    private void add(Effect effect, int e, int count, double x, double y, double aim, int delay, Random random) {
        Played p = played.get(e);
        ParticleFile.Emitter emitter = p.emitter;
        int mirrors = p.pictures.length;
        // A timed player: the emitter's first `start` line, then one birth every emitter_duration / count s.
        int first = timed ? (int) Math.round(startSeconds(emitter) / SECONDS_PER_UPDATE) : 0;
        double every = timed && count > 0 ? emitter.emitterDuration() / count : 0;
        for (int i = 0; i < count; i++) {
            int born = delay + first + (int) Math.floor(i * every / SECONDS_PER_UPDATE + 1e-9);
            // A circle emitter's particles leave its centre all round; a point emitter's within the cone round the aim.
            double direction = p.circle ? random.nextDouble() * 2 * Math.PI
                    : aim + (random.nextDouble() * 2 - 1) * emitter.spread();
            double life = emitter.lifetime() * (1 + (random.nextDouble() * 2 - 1) * emitter.lifetimeVariance());
            double sizeOffset = (random.nextDouble() * 2 - 1) * emitter.sizeVariance();
            double speedOffset = (random.nextDouble() * 2 - 1) * emitter.speedVariance();
            int mirror = random.nextInt(mirrors);
            int turn = random.nextInt(RANDOM_TURNS);
            Particle particle = new Particle(e, x, y, direction, Math.max(SECONDS_PER_UPDATE, life), sizeOffset,
                    speedOffset, mirror, turn, born);
            effect.particles.add(particle);
            effect.lastDeath = Math.max(effect.lastDeath,
                    born + (int) Math.ceil(particle.life() / SECONDS_PER_UPDATE - 1e-9));
        }
    }

    // When the effect file plays the emitter (s): its first `start` line, 0 when it has none.
    public static double startSeconds(ParticleFile.Emitter emitter) {
        return emitter.starts().isEmpty() ? 0 : emitter.starts().get(0).time();
    }

    public boolean isTimed() {
        return timed;
    }

    // The particles laid on the ground (face XYLock), drawn before the creatures.
    public void drawGround(Canvas canvas, Effect effect) {
        draw(canvas, effect, true);
    }

    // The rest (facing the camera), drawn after the creatures.
    public void drawAir(Canvas canvas, Effect effect) {
        draw(canvas, effect, false);
    }

    // Every particle, whatever its layer.
    public void drawAll(Canvas canvas, Effect effect) {
        draw(canvas, effect, true);
        draw(canvas, effect, false);
    }

    // Within a layer the see-through emitters first, then the additive ones over them (as a renderer draws
    // added light after the blended pictures: otherwise Ground Slam's dust ring hides its wave).
    private void draw(Canvas canvas, Effect effect, boolean ground) {
        draw(canvas, effect, ground, false, -1);
        draw(canvas, effect, ground, true, -1);
    }

    // Test hook: one emitter's particles alone (its index in the player).
    public void drawEmitter(Canvas canvas, Effect effect, int emitter) {
        Played p = played.get(emitter);
        draw(canvas, effect, p.ground, p.additive, emitter);
    }

    private void draw(Canvas canvas, Effect effect, boolean ground, boolean additive, int only) {
        for (Particle particle : effect.particles) {
            Played p = played.get(particle.emitter());
            if (p.ground != ground || p.additive != additive || !p.drawable() || !effect.isLive(particle)
                    || (only >= 0 && particle.emitter() != only)) {
                continue;
            }
            double alpha = effect.alpha(particle);
            double size = effect.size(particle);
            if (alpha <= 0.01 || size < 1) {
                continue;
            }
            double share = Math.max(0, Math.min(1, effect.share(particle)));
            int step = p.stepOf(p.stretch.at(share));
            int turn = p.velocity ? Math.floorMod((int) Math.round(particle.direction() / (2 * Math.PI / DIRECTIONS)),
                    DIRECTIONS) : particle.turn();
            int k = p.fixedSize ? p.widthOf(size) : 0;
            Prepared prepared = p.pictures[particle.mirror()][turn][step][k];
            BufferedImage picture = prepared.image();
            double[] at = effect.position(particle, drawAt);
            double scale = p.fixedSize ? 1 : size / p.widths[0];
            int x = (int) Math.round(at[0] + prepared.left() * scale);
            int y = (int) Math.round(at[1] + prepared.top() * scale);
            canvas.setOpacity((float) alpha);
            if (p.fixedSize) {
                // Prepared at its size already: a plain copy, much cheaper than a resized one.
                canvas.drawImage(picture, x, y);
            } else {
                canvas.drawImage(picture, x, y, (int) Math.round(picture.getWidth() * scale),
                        (int) Math.round(picture.getHeight() * scale));
            }
            canvas.resetOpacity();
        }
    }

    // Test hooks: the emitters played (in order), the textures that could not be loaded, the pictures held and
    // made since the game started.
    public List<ParticleFile.Emitter> getEmitters() {
        List<ParticleFile.Emitter> list = new ArrayList<>();
        for (Played p : played) {
            list.add(p.emitter);
        }
        return list;
    }

    public List<String> getMissing() {
        return missing;
    }

    public boolean isLoaded() {
        return missing.isEmpty();
    }

    public int countPictures() {
        int count = 0;
        for (Played p : played) {
            for (Prepared[][][] mirror : p.pictures) {
                for (Prepared[][] turn : mirror) {
                    for (Prepared[] stretch : turn) {
                        for (Prepared picture : stretch) {
                            count += picture == null ? 0 : 1;
                        }
                    }
                }
            }
        }
        return count;
    }

    public static int getImagesMade() {
        return imagesMade;
    }

    // The prepared stretches and widths (px) of emitter `e`, and whether it is drawn unscaled from the widths.
    public double[] getStretches(int e) {
        return played.get(e).stretches.clone();
    }

    public double[] getWidths(int e) {
        return played.get(e).widths.clone();
    }

    public boolean isFixedSize(int e) {
        return played.get(e).fixedSize;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Live phases (the Fireball). Each emitter spawns particles at its `rate` (per second, a fraction carried over
    // between updates) for its `emitter_duration`, or for as long as the play lasts when `infinite`; each particle
    // gets its lifetime, speed, size, gravity and turn from the file's curves and `*_variance` (rolled uniformly
    // inside +-variance with a fixed seed per play, so two plays match: unverified distribution), moves (`speed`
    // along its direction, `speed_up` and `gravity` up the screen) and is drawn at the size, colour, alpha and
    // flip-book frame its curves give at its age. A trail is a strip behind the moving head, its width, colour and
    // alpha read along its points' ages.
    // Pictures are prepared once per source (the texture times its material tint and intensity gain, in
    // COLOUR_STEPS colours of its colour curve, scaled near the largest size it is drawn at), so playing allocates
    // no image. Colours past white (HDR) are kept as a gain the blend applies (ParticleBlend), not clipped before
    // blending. Distortion and mesh emitters are not drawable as a flat picture: a Phase lists them with the
    // file's `unread` reason.

    // Flat on the ground (`face XYLock`): drawn squashed to an oval, as the build draws circles on the ground
    // (ZoneScene's cast circle is half as high as it is wide).
    public static final double FLAT = 0.5;
    // A trail is a ribbon spanned between two bones (fire.trl: bone group `trl trail_01 trail_03`); its `size` is a
    // share of that span. The span in the rig's bind pose (rig.ast of fireball_new2, poe_data_tools translate:
    // trail_01 at 7.4888,-9.3764, trail_03 at -7.4888,9.3764): 24.0 world units. Which length the game multiplies
    // `size` by is unverified.
    public static final double TRAIL_SPAN = 24.0;
    // Colours a picture is prepared in along a colour curve that changes.
    private static final int COLOUR_STEPS = 12;
    // AlphaTest drops the pixels under this alpha.
    public static final double ALPHA_TEST = 0.5;
    // Opacity steps the blends are made in (once per picture), so drawing a particle allocates nothing.
    private static final int OPACITY_STEPS = 64;

    // An emitter or trail of the file, ready to play live: its numbers read once, its pictures prepared.
    public final class Source {
        private final ParticleFile.Emitter block;
        private final String phase;
        private final double height;
        // World units to pixels for its sizes, speeds and gravity.
        private final double scale;
        // Its particles ride with the head while it moves (an emitter on the projectile's bones), and stay where
        // they are once it stops.
        private final boolean follow;
        private final boolean trail;
        private final boolean flat;
        private final boolean additive;
        // A `Multiplicitive` material: its colour multiplies the picture under it (ParticleBlend.MULTIPLY).
        private final boolean multiply;
        // A `Subtractive` material, read so only when the player was told to (setReadsSubtractive).
        private final boolean subtract;
        private final boolean alphaTest;
        private final boolean circle;
        // `type SphereSurfaceEmitter`, `SphereEmitter`, `CylinderEmitter`: born on or in their shape only when the
        // caller gives the shape from its effect's rig (setShape); else played as a point emitter, as before.
        private final boolean sphereSurface;
        private final boolean sphere;
        // A sphere mesh's picture drawn standing (setStanding).
        private boolean standing;
        // Its alpha curve read by its painter, not as its opacity (setAlphaInPicture).
        private boolean alphaInPicture;
        // Its particles under the ground plane are not drawn (the player's setHidesBelowGround when it was added).
        private final boolean hiddenBelowGround = hidesBelowGround;
        private final boolean cylinder;
        // The shape on the rig: its radius and its centre's height above the play's point (world units), and its
        // name for the notes; shapeName null: none given.
        private double shapeRadius;
        private double shapeUp;
        private String shapeName;
        private final String rotationLock;
        // A trail's `size` is a share of the span between the two bones of its bone group (TRAIL_SPAN); a trail on
        // one bone (Molten Strike's chunk trail: `bone midpt jnt_moltenChunk`) has no span, its size is read as
        // world units (span 1, unverified). A skill that reads the span from its own rig sets it (setSpan).
        private double span;
        // Its lifetime and variance, times the caller's time scale (setLifeScale; 1: the file's).
        private double lifetime;
        private double lifetimeVariance;
        private double lifeScale = 1;
        // A mesh emitter's drawn size times this (setMeshScale; 1: the file's), and whether its `stretch` lengthens
        // it along its forward from its front edge (setMeshStretch; off: the mesh drawn unstretched, as before).
        private double meshScale = 1;
        private boolean meshStretch;
        // Once the play stops, its particles fade out over this many seconds and are gone (setFadeOnStop; 0: gone
        // at once; below 0, the default: they live their whole life).
        private double fadeOnStop = -1;
        // Its added light is laid at half the screen's resolution (setHalfResolution, Canvas.beginHalfLight).
        private boolean halfResolution;
        private final double duration;
        private final boolean infinite;
        // `raw scale_duration_to_parent 1`: its emitter_duration is stretched to its parent effect's length (a
        // buff's), when the play is given one (Play.setParentDuration); unverified reading of the field's name.
        private final boolean scaleToParent;
        private final double startTime;
        private final ParticleFile.Curve rate;
        private final ParticleFile.Curve speed;
        private final ParticleFile.Curve speedUp;
        private final ParticleFile.Curve gravity;
        // A trail's size and alpha may be replaced by its material's curves along the trail (setTrailShape).
        private ParticleFile.Curve size;
        private final ParticleFile.Curve rotationSpeed;
        private final ParticleFile.Curve stretch;
        private final ParticleFile.Curve colour;
        private ParticleFile.Curve alpha;
        // A trail's alpha across its width (0 one edge, 1 the other; null: even), from its material (setTrailShape).
        private ParticleFile.Curve across;
        private final ParticleFile.Curve opacity;
        private final ParticleFile.Curve emitAlpha;
        private final ParticleFile.Curve emitScale;
        private final double spread;
        private final double speedVariance;
        private final double speedUpVariance;
        private final double gravityVariance;
        private final double sizeVariance;
        private final double rotationSpeedVariance;
        private final double animSpeed;
        private final int columns;
        private final int rows;
        // The material's graph plays its flip-book once over the life from the first frame (SampleFlipbookOnce),
        // instead of the file's random first frame; and the picture's channel its graph takes as the colour (-1:
        // the picture's own colour). Both read from the material's copies (GameMaterial).
        private boolean flipbookOnce;
        private final int albedoChannel;
        // The picture's channel its graph takes as the alpha (-1: the picture's own alpha; read only when the player
        // reads graphs, setReadsGraphs).
        private final int alphaChannel;
        // The material's intensity gain (fireball_effect.txt `gain`, from the game's .mat: Final Intensity or
        // Multiplier), multiplying its colour as the tint does.
        private final double gain;
        // The light of the scene on a material the game lights (no NoLighting graph), multiplying its colour; null
        // for a material that gives its own light.
        private final double[] sceneLight;
        // [colour step]: the prepared picture (colour divided by its brightest channel, so it fits 0..1) and
        // that brightest channel, which the blend multiplies back (HDR); frames are regions of the picture.
        private BufferedImage[] pictures;
        private double[] pictureGain;
        // [colour step][opacity step]: the blends, made once (for Java2D, and for the screen's own pixels).
        private Composite[][] blends;
        private ParticleBlend[][] screenBlends;
        private Rectangle[] frames;
        // Each frame's part that changes the picture under it (cut): the only part drawn.
        private Rectangle[] cuts;
        private double litShare;
        // Gives light (glows): drawn after the plain see-through particles (smoke) of its phase.
        private boolean light;
        // The picture its material's own shader graph names as its colour (drawn instead of the file's texture),
        // and the lookup picture its LUT graph recolours it with (by brightness); null when none.
        private String basePicture;
        private BufferedImage lut;
        private String lutPicture;
        private int lutRow;
        // A mesh emitter whose mesh is flat (GameMaterial.isFlat): drawn as its flat picture.
        private String flatMesh;
        // A mesh emitter drawn as its mesh seen from above (Phase.addMesh): the painter of its picture, the picture's
        // px per world unit at size 1 and the mesh origin's place in it (px); null for a picture emitter.
        private MeshPainter painter;
        private double meshPxPerUnit;
        private double[] meshOrigin;
        // Where it sits on its effect's rig over the play (setPath; null: at the play's point).
        private RigPath path;
        private String pathName;
        // A circle emitter's circle on its effect's rig (setRing; null: born at its centre).
        private RigRing ring;
        private String ringName;
        // Births one particle at its start when its rate x emitter_duration rounds to none (setAtLeastOne).
        private boolean atLeastOne;
        // The colour the caller read from the material, used in place of the file's tint (null: the file's).
        private final double[] tintOverride;

        Source(ParticleFile.Emitter block, String phase, double height, double gain, double scale,
               double[] sceneLight, boolean follow) {
            this(block, phase, height, gain, scale, sceneLight, follow, null);
        }

        Source(ParticleFile.Emitter block, String phase, double height, double gain, double scale,
               double[] sceneLight, boolean follow, MeshPainter painter) {
            this(block, phase, height, gain, scale, sceneLight, follow, painter, null);
        }

        // `tint`: the material's colour as the caller read it from the material (Phase.add), for a block whose file
        // gives none; null: the file's tint (or white).
        Source(ParticleFile.Emitter block, String phase, double height, double gain, double scale,
               double[] sceneLight, boolean follow, MeshPainter painter, double[] tint) {
            this.tintOverride = tint == null ? null : tint.clone();
            this.painter = painter;
            this.block = block;
            this.phase = phase;
            this.height = height;
            this.gain = gain;
            this.scale = scale;
            this.sceneLight = sceneLight;
            trail = block.isTrail();
            this.follow = follow && !trail;
            flat = painter == null ? "XYLock".equals(block.face()) : painter.onGround();
            List<String> graphs = block.graphs();
            additive = "AdditiveBlend".equals(block.blend()) || graphs.contains("ForceAdditive");
            multiply = !additive && "Multiplicitive".equals(block.blend());
            subtract = !additive && readsSubtractive && "Subtractive".equals(block.blend());
            alphaTest = "AlphaTest".equals(block.blend());
            circle = "CircleEmitter".equals(block.type());
            sphereSurface = "SphereSurfaceEmitter".equals(block.type());
            sphere = sphereSurface || "SphereEmitter".equals(block.type());
            cylinder = "CylinderEmitter".equals(block.type());
            // `rotation_lock 1`, an older file's yes/no lock, is read as Velocity, as the burst player does
            // (unverified).
            String lock = block.text("rotation_lock", "Random");
            rotationLock = lock.equals("1") ? "Velocity" : lock;
            String[] bones = block.text("bone", "").trim().split("\\s+");
            span = trail && bones.length >= 3 ? TRAIL_SPAN : 1;
            lifetime = block.number("lifetime", 1);
            lifetimeVariance = block.number("lifetime_variance", 0);
            duration = block.number("emitter_duration", block.number("emitter_duration_max", 1));
            infinite = block.number("infinite", 0) != 0;
            scaleToParent = block.rawNumber("scale_duration_to_parent", 0) != 0;
            startTime = block.startTime();
            rate = block.curve("rate", 0);
            speed = block.curve("speed", 0);
            speedUp = block.curve("speed_up", 0);
            gravity = block.curve("gravity", 0);
            size = block.curve("size", 0);
            rotationSpeed = block.curve("rotation_speed", 0);
            stretch = block.curve("stretch", 1);
            colour = block.curve("colour", 1);
            alpha = block.curve("alpha", 1);
            opacity = block.curve("opacity", 1);
            emitAlpha = block.curve("emit_alpha", 1);
            emitScale = block.curve("emit_scale", 1);
            spread = block.spread();
            speedVariance = block.number("speed_variance", 0);
            speedUpVariance = block.number("speed_up_variance", 0);
            gravityVariance = block.number("gravity_variance", 0);
            sizeVariance = block.number("size_variance", 0);
            rotationSpeedVariance = block.number("rotation_speed_variance", 0);
            animSpeed = block.number("anim_speed", 0);
            double[] grid = block.numbers("frames");
            int fileColumns = grid == null ? 1 : Math.max(1, (int) grid[0]);
            int fileRows = grid == null || grid.length < 2 ? 1 : Math.max(1, (int) grid[1]);
            // A file saying one frame whose material's graph cuts the picture into a flip-book itself (Shield Crush's
            // smoke: Basic_FlipbookSmoke, 5 x 5): the material's grid, read from its copy beside the file.
            GameMaterial material = GameMaterial.load(folder, block.text("material", null));
            int[] materialGrid = material == null ? null : material.flipbookGrid();
            boolean fromMaterial = fileColumns * fileRows == 1 && materialGrid != null;
            columns = fromMaterial ? materialGrid[0] : fileColumns;
            rows = fromMaterial ? materialGrid[1] : fileRows;
            flipbookOnce = fromMaterial && material.playsFlipbookOnce();
            albedoChannel = material == null ? -1 : material.albedoChannel();
            alphaChannel = material == null || !readsGraphs ? -1 : material.alphaChannel();
            prepare();
        }

        // The texture times the material's tint, its intensity gain, the scene's light (a lit material) and the
        // colour curve (kept past white: the game's HDR colours light the blend up), AlphaTest's pixels under
        // alpha 0.5 dropped, its brightness made its alpha where the material's graph says LuminanceAlpha; one
        // picture per colour step, scaled near the largest size it is drawn at.
        private void prepare() {
            if (painter != null) {
                prepareMesh();
                return;
            }
            // A material whose own shader graph samples another picture as its colour draws that picture (the
            // file's texture is then only an input of the graph), recoloured by its LUT graph's lookup picture
            // (GameMaterial; read only when the skill keeps a copy of the material).
            GameMaterial material = GameMaterial.load(folder, block.text("material", null));
            basePicture = material == null ? null : material.basePicture();
            if (basePicture == null && material != null && readsGraphs) {
                basePicture = material.sharedGraphPicture();
            }
            String lutName = material == null ? null : material.lutPicture();
            BufferedImage texture = texture(basePicture != null ? basePicture : block.text("texture", "-"));
            if (texture == null) {
                return;
            }
            // A final mask (AddMask_TexFinal, beam_grad.mat's radial gradient): the picture times the mask's red
            // channel, stretched over it (the glow's dim square edge, x 25 HDR, fades to nothing).
            String maskName = material == null ? null : material.finalMaskPicture();
            BufferedImage mask = maskName == null ? null : texture(maskName);
            if (mask != null) {
                texture = masked(texture, mask);
            }
            lut = lutName == null ? null : texture(lutName);
            lutPicture = lut == null ? null : lutName;
            if (lut != null) {
                long best = -1;
                for (int y = 0; y < lut.getHeight(); y++) {
                    long sum = 0;
                    for (int x = 0; x < lut.getWidth(); x++) {
                        sum += lut.getRGB(x, y) >>> 24;
                    }
                    if (sum > best) {
                        best = sum;
                        lutRow = y;
                    }
                }
            }
            double[] tint = getTint();
            if (tint == null) {
                tint = new double[]{1, 1, 1};
            }
            if (sceneLight != null) {
                tint = new double[]{tint[0] * sceneLight[0], tint[1] * sceneLight[1], tint[2] * sceneLight[2]};
            }
            List<String> graphs = block.graphs();
            // Mask_AlbedoLuminance_ByAlphaFix (Shield Crush's smoke) makes the alpha from the colour's brightness
            // through a smooth step, as LuminanceAlphaSmoothStep does (its own centre and width are not read).
            // LuminanceAlphaSmoothStep2 (Shield Crush's sparks and ring) is read as LuminanceAlphaSmoothStep: its
            // own centre and width are not read either.
            boolean albedoMask = graphs.contains("Mask_AlbedoLuminance_ByAlphaFix");
            boolean smoothStep = graphs.contains("LuminanceAlphaSmoothStep")
                    || graphs.contains("LuminanceAlphaSmoothStep2") || albedoMask;
            boolean luminance = graphs.contains("LuminanceAlpha") || smoothStep;
            light = !multiply && !subtract && (additive || luminance || gain > 1 || Math.max(tint[0], Math.max(tint[1], tint[2])) > 1);
            int frameWidth = texture.getWidth() / columns;
            int frameHeight = texture.getHeight() / rows;
            // Twice the largest drawn size is enough for smooth scaling; never larger than the texture.
            double largest = trail ? largestTrailWidth() * 2 : (size.largest(0) + sizeVariance) * scale * 2;
            double shrink = trail ? 1 : Math.min(1, Math.max(8.0 / Math.min(frameWidth, frameHeight),
                    largest / Math.max(frameWidth, frameHeight)));
            int width = Math.max(columns, (int) Math.round(frameWidth * shrink) * columns);
            int heightPx = Math.max(rows, (int) Math.round(frameHeight * shrink) * rows);
            BufferedImage scaled = shrink < 1 ? ImageLoader.scaled(texture, width, heightPx) : texture;
            int steps = colour.isConstant() ? 1 : COLOUR_STEPS;
            pictures = new BufferedImage[steps];
            pictureGain = new double[steps];
            blends = new Composite[steps][OPACITY_STEPS + 1];
            screenBlends = new ParticleBlend[steps][OPACITY_STEPS + 1];
            for (int step = 0; step < steps; step++) {
                double share = steps == 1 ? 0 : (step + 0.5) / steps;
                double[] multiply = {tint[0] * gain * colour.at(share, 0), tint[1] * gain * colour.at(share, 1),
                        tint[2] * gain * colour.at(share, 2)};
                double[] brightest = new double[1];
                pictures[step] = colourPicture(scaled, multiply, luminance, smoothStep, brightest);
                pictureGain[step] = brightest[0];
                makeBlends(step);
            }
            makeFrames();
        }

        // The picture's colour and alpha times the mask's red channel (the mask stretched to the picture's size).
        private BufferedImage masked(BufferedImage texture, BufferedImage mask) {
            int w = texture.getWidth();
            int h = texture.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = texture.getRGB(x, y);
                    double m = ((mask.getRGB(x * mask.getWidth() / w, y * mask.getHeight() / h) >> 16) & 255) / 255.0;
                    int a = (int) Math.round((argb >>> 24) * m);
                    int r = (int) Math.round(((argb >> 16) & 255) * m);
                    int g = (int) Math.round(((argb >> 8) & 255) * m);
                    int b = (int) Math.round((argb & 255) * m);
                    out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
                }
            }
            return out;
        }

        // The blends of a colour step at each opacity step.
        private void makeBlends(int step) {
            for (int o = 0; o <= OPACITY_STEPS; o++) {
                // A see-through picture with no colour past white (the smoke) is Java2D's own SrcOver: the
                // same result as ParticleBlend's BLEND at gain 1, drawn by the fast built-in loops.
                blends[step][o] = !additive && !this.multiply && !subtract && pictureGain[step] <= 1 + 1e-9
                        ? AlphaComposite.getInstance(AlphaComposite.SRC_OVER, o / (float) OPACITY_STEPS)
                        : new ParticleBlend(additive ? ParticleBlend.Mode.ADD : this.multiply
                        ? ParticleBlend.Mode.MULTIPLY : subtract ? ParticleBlend.Mode.SUBTRACT : ParticleBlend.Mode.BLEND,
                        o / (double) OPACITY_STEPS, pictureGain[step]);
                // The same blend for the screen's own pixels (Canvas.drawBlended); for the plain see-through
                // picture, ParticleBlend's BLEND at gain 1 is SrcOver's sum.
                screenBlends[step][o] = blends[step][o] instanceof ParticleBlend same ? same
                        : new ParticleBlend(ParticleBlend.Mode.BLEND, o / (double) OPACITY_STEPS, pictureGain[step]);
            }
        }

        // A mesh emitter's pictures: its mesh seen from above, painted once per colour step at the middle of the
        // step's share of the life (MeshPainter), at the largest size it is drawn at.
        private void prepareMesh() {
            int steps = colour.isConstant() ? 1 : COLOUR_STEPS;
            pictures = new BufferedImage[steps];
            pictureGain = new double[steps];
            blends = new Composite[steps][OPACITY_STEPS + 1];
            screenBlends = new ParticleBlend[steps][OPACITY_STEPS + 1];
            meshPxPerUnit = Math.max(1e-6, size.largest(0) * emitScale.largest(0) * scale);
            for (int step = 0; step < steps; step++) {
                double share = steps == 1 ? 0 : (step + 0.5) / steps;
                double[] origin = new double[2];
                BufferedImage painted = painter.paint(share, meshPxPerUnit, origin);
                if (painted == null) {
                    pictures = null;
                    return;
                }
                meshOrigin = origin;
                BufferedImage picture = new BufferedImage(painted.getWidth(), painted.getHeight(),
                        BufferedImage.TYPE_INT_ARGB_PRE);
                imagesMade++;
                int[] row = new int[painted.getWidth()];
                for (int y = 0; y < painted.getHeight(); y++) {
                    painted.getRGB(0, y, row.length, 1, row, 0, row.length);
                    picture.setRGB(0, y, row.length, 1, row, 0, row.length);
                }
                pictures[step] = picture;
                pictureGain[step] = Math.max(1, painter.gain());
                makeBlends(step);
            }
            light = additive || painter.gain() > 1;
            makeFrames();
        }

        // The frames of the flip-book (one for a mesh), each one's cut, and the lit share of the first.
        private void makeFrames() {
            int fw = pictures[0].getWidth() / columns;
            int fh = pictures[0].getHeight() / rows;
            frames = new Rectangle[columns * rows];
            cuts = new Rectangle[frames.length];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = new Rectangle((i % columns) * fw, (i / columns) * fh, fw, fh);
                cuts[i] = cut(frames[i]);
            }
            litShare = litShare(pictures[0], frames[0], additive || subtract);
        }

        // The part of a frame whose pixels change what is under them, in any colour step, one pixel wider on each
        // side (inside the frame) so the smoothing at its edge reads the same neighbours. A pixel changes the
        // picture when, at the emitter's highest opacity (the largest alpha x opacity x emit_alpha of its curves),
        // it moves a channel of 255 by half a step or more: added light (colour x gain x alpha), a multiplying
        // colour away from white (x gain), a see-through pixel's alpha. Less rounds to no change, so drawing only
        // this part gives the same picture with fewer pixels to blend (Leap Slam's rings are dark or empty over much
        // of their square, its dust a near-white picture multiplied at a third of its strength).
        private Rectangle cut(Rectangle frame) {
            int left = Integer.MAX_VALUE;
            int right = -1;
            int top = Integer.MAX_VALUE;
            int bottom = -1;
            int[] row = new int[frame.width];
            double peak = Math.min(1, alpha.largest(0) * opacity.largest(0) * emitAlpha.largest(0));
            for (int step = 0; step < pictures.length; step++) {
                BufferedImage picture = pictures[step];
                double gainHere = pictureGain[step];
                for (int y = frame.y; y < frame.y + frame.height; y++) {
                    picture.getRGB(frame.x, y, frame.width, 1, row, 0, frame.width);
                    for (int x = 0; x < frame.width; x++) {
                        int argb = row[x];
                        double strength = (argb >>> 24) / 255.0 * peak;
                        double change;
                        if (additive || subtract) {
                            int brightest = Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255));
                            change = brightest * gainHere * strength;
                        } else if (multiply) {
                            change = 0;
                            for (int c = 0; c < 3; c++) {
                                change = Math.max(change, Math.abs(255 - ((argb >> (16 - 8 * c)) & 255) * gainHere)
                                        * strength);
                            }
                        } else {
                            change = 255 * strength;
                        }
                        boolean changes = change >= 0.5;
                        if (changes) {
                            left = Math.min(left, frame.x + x);
                            right = Math.max(right, frame.x + x);
                            top = Math.min(top, y);
                            bottom = Math.max(bottom, y);
                        }
                    }
                }
            }
            if (right < 0) {
                return new Rectangle(frame.x, frame.y, 0, 0);
            }
            left = Math.max(frame.x, left - 1);
            top = Math.max(frame.y, top - 1);
            right = Math.min(frame.x + frame.width - 1, right + 1);
            bottom = Math.min(frame.y + frame.height - 1, bottom + 1);
            return new Rectangle(left, top, right - left + 1, bottom - top + 1);
        }

        private double largestTrailWidth() {
            return size.largest(0) * emitScale.largest(0) * span * scale;
        }

        // The picture, its colours divided by `brightest[0]` (set here: the brightest channel any pixel reaches,
        // at least 1), so the blend multiplies them back past white.
        private BufferedImage colourPicture(BufferedImage source, double[] multiply, boolean luminance,
                                            boolean smoothStep, double[] brightest) {
            int width = source.getWidth();
            int heightPx = source.getHeight();
            // Premultiplied once here: the screen's blend (ParticleRaster) works on premultiplied colour, and would
            // otherwise premultiply the four smoothing neighbours of every pixel drawn (spec 090 AC8: the cost of
            // Leap Slam's takeoff and landing together). setRGB below does the multiplying.
            BufferedImage picture = new BufferedImage(width, heightPx, BufferedImage.TYPE_INT_ARGB_PRE);
            imagesMade++;
            int[] row = new int[width];
            double top = 1;
            for (int y = 0; y < heightPx; y++) {
                source.getRGB(0, y, width, 1, row, 0, width);
                for (int x = 0; x < width; x++) {
                    int argb = row[x];
                    for (int c = 0; c < 3; c++) {
                        top = Math.max(top, ((argb >> (16 - 8 * c)) & 255) / 255.0 * multiply[c]);
                    }
                }
            }
            brightest[0] = top;
            for (int y = 0; y < heightPx; y++) {
                source.getRGB(0, y, width, 1, row, 0, width);
                for (int x = 0; x < width; x++) {
                    int argb = row[x];
                    double a = (argb >>> 24) / 255.0;
                    double r = ((argb >> 16) & 255) / 255.0;
                    double g = ((argb >> 8) & 255) / 255.0;
                    double b = (argb & 255) / 255.0;
                    if (alphaChannel >= 0) {
                        // The graph's alpha is one channel of the picture (lava_splash_2X2: red; a DXT1 picture has
                        // no alpha of its own).
                        a = alphaChannel == 0 ? r : alphaChannel == 1 ? g : alphaChannel == 2 ? b : a;
                    }
                    if (albedoChannel >= 0) {
                        // The graph's colour is one channel of the picture, grey (Basic_FlipbookSmoke: green).
                        double only = albedoChannel == 0 ? r : albedoChannel == 1 ? g : b;
                        r = only;
                        g = only;
                        b = only;
                    }
                    // AlphaTest cuts on the picture's own alpha (the texture's cut-out); the material's
                    // LuminanceAlpha then makes the brightness the see-through for blending.
                    if (alphaTest && a < ALPHA_TEST) {
                        a = 0;
                    }
                    if (luminance) {
                        double bright = Math.max(r, Math.max(g, b));
                        a *= smoothStep ? bright * bright * (3 - 2 * bright) : bright;
                    }
                    if (across != null) {
                        // A trail's picture is laid with its height across the strip (drawTrails).
                        a *= Math.max(0, Math.min(1, across.at((y + 0.5) / heightPx)));
                    }
                    if (lut != null) {
                        // The LUT graph looks the picture up along its lookup picture (left 0, right 1; along the
                        // row that holds the ramp: the most opaque one) by its alpha, the channel that holds the
                        // shape of a `_alpha` picture (unverified: the graph passes the whole colour), keeping
                        // the picture's own alpha.
                        int lx = (int) Math.round(a * (lut.getWidth() - 1));
                        int looked = lut.getRGB(lx, lutRow);
                        r = ((looked >> 16) & 255) / 255.0;
                        g = ((looked >> 8) & 255) / 255.0;
                        b = (looked & 255) / 255.0;
                    }
                    r = Math.min(1, r * multiply[0] / top);
                    g = Math.min(1, g * multiply[1] / top);
                    b = Math.min(1, b * multiply[2] / top);
                    row[x] = a <= 0 ? 0 : ((int) Math.round(a * 255) << 24) | ((int) Math.round(r * 255) << 16)
                            | ((int) Math.round(g * 255) << 8) | (int) Math.round(b * 255);
                }
                picture.setRGB(0, y, width, 1, row, 0, width);
            }
            return picture;
        }

        public ParticleFile.Emitter getBlock() {
            return block;
        }

        public String getPhase() {
            return phase;
        }

        public boolean isTrail() {
            return trail;
        }

        public boolean isFlat() {
            return flat;
        }

        public boolean isAdditive() {
            return additive;
        }

        public boolean isSubtract() {
            return subtract;
        }

        public boolean isMultiply() {
            return multiply;
        }

        // A trail's span (world units its `size` is multiplied by): TRAIL_SPAN, or 1 on one bone.
        public double getSpan() {
            return span;
        }

        // The span between its two bones as the effect's own rig gives it (world units), in place of TRAIL_SPAN.
        public void setSpan(double span) {
            this.span = span;
        }

        // A trail's shape as its material's graphs give it, for a file whose own curves are flat: its width (x the
        // file's size) and alpha along the trail, head to tail (null: the file's), and its alpha across its width
        // (null: even). Its pictures are prepared again (at loading).
        public void setTrailShape(ParticleFile.Curve width, ParticleFile.Curve alongAlpha,
                                  ParticleFile.Curve acrossAlpha) {
            if (!trail) {
                return;
            }
            if (width != null) {
                size = width;
            }
            if (alongAlpha != null) {
                alpha = alongAlpha;
            }
            across = acrossAlpha;
            prepare();
        }

        public double getLifetimeVariance() {
            return lifetimeVariance;
        }

        // Its particles live `scale` times the file's lifetime (and variance); the curves, read over the share of a
        // life, play faster. Set at loading, before any play.
        public void setLifeScale(double scale) {
            lifetime = lifetime / lifeScale * scale;
            lifetimeVariance = lifetimeVariance / lifeScale * scale;
            lifeScale = scale;
        }

        public double getLifeScale() {
            return lifeScale;
        }

        // A mesh emitter drawn `scale` times its size (its picture is not painted again: scaled when drawn).
        public void setMeshScale(double scale) {
            meshScale = scale;
        }

        public double getMeshScale() {
            return meshScale;
        }

        // A mesh emitter lengthened by its `stretch` curve along its forward, its front edge kept where it is: the
        // rest of the mesh drawn behind it (a picture's stretch along its flight, rotation_lock Velocity; read so for a
        // mesh, unverified).
        public void setMeshStretch(boolean stretch) {
            meshStretch = stretch;
        }

        public boolean isMeshStretch() {
            return meshStretch;
        }

        // Its particles fade out over `seconds` once their play stops, and are gone then (0: gone, not drawn, from
        // the stop).
        public void setFadeOnStop(double seconds) {
            fadeOnStop = seconds;
        }

        public double getFadeOnStop() {
            return fadeOnStop;
        }

        // Its pictures, when added light, are laid at half the screen's resolution and added smoothed: a quarter of
        // the pixels to blend, for a large soft light (Shield Charge's domes). Drawn first in its pass.
        public void setHalfResolution(boolean half) {
            halfResolution = half;
        }

        public boolean isHalfResolution() {
            return halfResolution;
        }

        // The colour channel its material's graph takes as the alpha (0..3: R, G, B, A), or -1 (setReadsGraphs).
        public int getAlphaChannel() {
            return alphaChannel;
        }

        // The picture drawn in place of the file's texture (its material's own graph names it), or null.
        public String getBasePicture() {
            return basePicture;
        }

        // The lookup picture that recolours it (its material's LUT graph), or null.
        public String getLutPicture() {
            return lutPicture;
        }

        // The flat mesh it is drawn as a picture of, or null.
        public String getFlatMesh() {
            return flatMesh;
        }

        // Places its births on its effect's rig (a bone or socket's path over the play, named for the notes).
        public void setPath(RigPath path, String name) {
            this.path = path;
            this.pathName = name;
        }

        public RigPath getPath() {
            return path;
        }

        public String getPathName() {
            return pathName;
        }

        // A circle emitter: births on its circle on the effect's rig (named for the notes), each sent straight out
        // from the circle's centre through its birth point.
        public void setRing(RigRing ring, String name) {
            this.ring = circle ? ring : null;
            this.ringName = circle ? name : null;
        }

        public RigRing getRing() {
            return ring;
        }

        public String getRingName() {
            return ringName;
        }

        // A sphere, sphere-surface or cylinder emitter: its shape on the effect's rig, `radius` world units round a
        // centre `up` world units above the play's point (named for the notes). Ignored for other types. Read as
        // (unverified): a sphere's particle leaves its centre in a direction uniform over the sphere and is born along
        // it on the surface (SphereSurfaceEmitter) or anywhere inside, uniform in volume (SphereEmitter), sent along
        // it (a negative speed: toward the centre); `spread` unused. A cylinder's is born on its rim at the centre's
        // height, sent within the cone of `spread` round its axis (up), tilted any way. A point emitter's is its
        // centre only: born there, `up` above the play's point (its radius unused); so is a GPU emitter on a bone
        // (BonePointEmitter, and BoneLineEmitter born at its line's first bone: where along the line is not read).
        public void setShape(double radius, double up, String name) {
            String type = block.type();
            if (sphere || cylinder || "PointEmitter".equals(type) || "BonePointEmitter".equals(type)
                    || "BoneLineEmitter".equals(type)) {
                shapeRadius = radius;
                shapeUp = up;
                shapeName = name;
            }
        }

        public String getShapeName() {
            return shapeName;
        }

        public double getShapeRadius() {
            return shapeRadius;
        }

        public double getShapeUp() {
            return shapeUp;
        }

        // A mesh emitter whose material reads its alpha curve (the vertex alpha) as something else than its
        // opacity (a flip-book's frame, a dissolve): its painter uses the curve, and it is drawn at full opacity.
        public void setAlphaInPicture(boolean alphaInPicture) {
            this.alphaInPicture = alphaInPicture;
        }

        public boolean isAlphaInPicture() {
            return alphaInPicture;
        }

        // A mesh emitter whose mesh is a sphere: seen from any side its outline is a circle, so its picture (painted
        // seen from above) is drawn standing, not squashed onto the ground by FLAT.
        public void setStanding(boolean standing) {
            this.standing = standing;
        }

        public boolean isStanding() {
            return standing;
        }

        // Births one particle at its start when its rate x emitter_duration rounds to none.
        public void setAtLeastOne(boolean atLeastOne) {
            this.atLeastOne = atLeastOne;
        }

        public boolean isAtLeastOne() {
            return atLeastOne;
        }

        // Plays its flip-book once over each particle's life from the first frame (the file's `anim_play_once 1`,
        // read by the caller), instead of from a random frame. Off unless a caller sets it: the other skills' files
        // say the same and keep their look.
        public void setPlayOnce(boolean once) {
            flipbookOnce = flipbookOnce || once && frames != null && frames.length > 1;
        }

        public boolean isPlayOnce() {
            return flipbookOnce;
        }

        public boolean isMesh() {
            return painter != null;
        }

        // The colour its pictures are multiplied by: the caller's (read from the material), else the file's tint;
        // null when neither gives one (white).
        public double[] getTint() {
            return tintOverride != null ? tintOverride.clone() : block.tint();
        }

        // A mesh emitter's picture at its largest size (px): {width, height, farthest pixel from the mesh origin};
        // null for a picture emitter.
        public double[] getMeshDrawnSize() {
            if (painter == null || pictures == null) {
                return null;
            }
            double w = pictures[0].getWidth();
            double h = pictures[0].getHeight();
            double far = 0;
            for (double cx : new double[]{0, w}) {
                for (double cy : new double[]{0, h}) {
                    far = Math.max(far, Math.hypot(cx - meshOrigin[0], cy - meshOrigin[1]));
                }
            }
            return new double[]{w, h, far};
        }

        public double getMeshPxPerUnit() {
            return meshPxPerUnit;
        }

        public double getDuration() {
            return duration;
        }

        public boolean isScaledToParent() {
            return scaleToParent;
        }

        public boolean isLoaded() {
            return pictures != null;
        }

        public double getLifetime() {
            return lifetime;
        }

        public double getStartTime() {
            return startTime;
        }

        // World units to pixels for this source.
        public double getScale() {
            return scale;
        }

        public boolean isFollowing() {
            return follow;
        }

        public double[] getSceneLight() {
            return sceneLight == null ? null : sceneLight.clone();
        }

        // Particles per second at the emitter's start.
        public double getRate() {
            return rate.at(0);
        }

        public ParticleFile.Curve getAlpha() {
            return alpha;
        }

        public ParticleFile.Curve getAcross() {
            return across;
        }

        public ParticleFile.Curve getSize() {
            return size;
        }

        // The share (0..1) of the picture's side that is lit (alpha over a tenth), for the ring's lit edge.
        public double getLitShare() {
            return litShare;
        }

        public int countPictures() {
            return pictures == null ? 0 : pictures.length;
        }

        public double getGain() {
            return gain;
        }

        // The brightest HDR gain its pictures carry (colour x tint x gain at its brightest channel, at least 1).
        public double getPictureGain() {
            double top = 0;
            for (double g : pictureGain == null ? new double[0] : pictureGain) {
                top = Math.max(top, g);
            }
            return top;
        }

        public boolean isLight() {
            return light;
        }

        public String describe() {
            return String.format(Locale.ROOT, "%s (%s) texture %s, blend %s%s, gain %s, lifetime %s s "
                            + "(variance ± %s s), rate %.2f per second%s, start %.2f s (%s), %s, drawn %s, "
                            + "%.3f px per world unit%s",
                    block.label(), block.source(), block.text("texture", "-"), trail ? "trail" : block.blend(),
                    additive ? " (drawn additively)" : multiply ? " (drawn multiplied)"
                            : subtract ? " (drawn subtracted)" : "", fmt(gain), fmt(lifetime), fmt(lifetimeVariance),
                    trail ? 0 : rate.at(0), trail ? "" : infinite ? ", infinite" : ", for " + fmt(duration) + " s",
                    startTime, String.join(",", block.animations()), trail ? "a strip behind the head"
                            : flat ? "flat on the ground" : "facing the camera",
                    light ? "with the light (after the smoke)" : "first (see-through, no light)", scale,
                    (follow ? ", its particles ride with the head while it flies" : "")
                            + (shapeName == null ? "" : ", born on its shape " + shapeName)
                            + (basePicture == null ? "" : ", picture " + basePicture + " (its material's own graph)")
                            + (lutPicture == null ? "" : ", recoloured by " + lutPicture + " (LUT)")
                            + (flatMesh == null ? "" : ", the flat mesh " + flatMesh + " drawn as its picture")
                            + (sceneLight == null ? ""
                            : String.format(Locale.ROOT, ", lit by the scene x %s %s %s",
                            fmt(sceneLight[0]), fmt(sceneLight[1]), fmt(sceneLight[2]))));
        }
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.3f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private BufferedImage texture(String file) {
        if (file == null || file.equals("-")) {
            missingTextures.put(String.valueOf(file), "no texture named");
            return null;
        }
        if (!textures.containsKey(file)) {
            try {
                textures.put(file, ImageLoader.load(folder + file));
            } catch (RuntimeException e) {
                missingTextures.put(file, e.getMessage());
                textures.put(file, null);
            }
        }
        return textures.get(file);
    }

    // The lit share of one frame: the larger side of its pixels lit over a tenth (their alpha; for added light
    // their alpha times their brightness, as black adds nothing), over the frame's side.
    private static double litShare(BufferedImage picture, Rectangle frame, boolean additive) {
        int left = Integer.MAX_VALUE;
        int right = -1;
        int top = Integer.MAX_VALUE;
        int bottom = -1;
        for (int y = frame.y; y < frame.y + frame.height; y++) {
            for (int x = frame.x; x < frame.x + frame.width; x++) {
                int argb = picture.getRGB(x, y);
                int light = additive ? Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255)) : 255;
                if ((argb >>> 24) * light / 255 > 25) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? 0 : Math.max(right - left + 1.0, bottom - top + 1.0) / Math.max(frame.width, frame.height);
    }

    // A set of emitters and trails that play together (the Fireball's flight, or its impact), and the ones of the
    // file it leaves out with the reason.
    public final class Phase {
        private final List<Source> sources = new ArrayList<>();
        private final Map<ParticleFile.Emitter, String> notDrawn = new LinkedHashMap<>();

        // Adds a block of the file: played at `height` px above the ground at `scale` px per world unit, or listed
        // as not drawn when the file says it is a distortion or mesh emitter (its `unread` line) or its texture is
        // missing. `sceneLight`, `follow`: see Source (null, false: none).
        public void add(ParticleFile.Emitter block, String phase, double height, double gain, double scale,
                        double[] sceneLight, boolean follow) {
            add(block, phase, height, gain, scale, sceneLight, follow, null);
        }

        // The same with the material's colour the caller read (`tint`, in place of the file's; null: the file's).
        public void add(ParticleFile.Emitter block, String phase, double height, double gain, double scale,
                        double[] sceneLight, boolean follow, double[] tint) {
            // A mesh emitter on a flat mesh (an octagon lying on the ground: its bounding box 0 high, read from the
            // skill's copy of the mesh) is the same shape as its flat picture, and plays as one.
            String mesh = block.text("mesh", null);
            boolean flatMesh = mesh != null && block.unread().size() == 1
                    && block.unread().get(0).startsWith("mesh emitter")
                    && GameMaterial.isFlat(GameMaterial.meshBox(folder, mesh));
            if (!block.unread().isEmpty() && !flatMesh) {
                notDrawn.put(block, block.unread().get(0));
                return;
            }
            Source source = new Source(block, phase, height, gain, scale, sceneLight, follow, null, tint);
            if (flatMesh) {
                source.flatMesh = mesh;
            }
            if (!source.isLoaded()) {
                notDrawn.put(block, "texture " + block.text("texture", "-") + " not loaded");
                return;
            }
            sources.add(source);
        }

        // Adds a mesh emitter drawn as its mesh seen from above (MeshPainter), at `scale` px per world unit; the
        // added source, or null (listed as not drawn) when its picture cannot be painted.
        public Source addMesh(ParticleFile.Emitter block, String phase, double gain, double scale,
                              MeshPainter painter) {
            return addMesh(block, phase, gain, scale, painter, false);
        }

        // The same; `follow`: its particles ride with the play's head while it moves (Source).
        public Source addMesh(ParticleFile.Emitter block, String phase, double gain, double scale,
                              MeshPainter painter, boolean follow) {
            Source source = new Source(block, phase, 0, gain, scale, null, follow, painter);
            if (!source.isLoaded()) {
                notDrawn.put(block, "mesh " + block.text("mesh", "-") + ": its picture could not be painted");
                return null;
            }
            sources.add(source);
            return source;
        }

        // Lists a block of the file as not drawn, for a reason the caller found (it is not played).
        public void leaveOut(ParticleFile.Emitter block, String reason) {
            notDrawn.put(block, reason);
        }

        public List<Source> getSources() {
            return sources;
        }

        public Map<ParticleFile.Emitter, String> getNotDrawn() {
            return notDrawn;
        }

        public Source find(String label) {
            for (Source source : sources) {
                if (source.block.label().equals(label)) {
                    return source;
                }
            }
            return null;
        }

        public int countPictures() {
            int count = 0;
            for (Source source : sources) {
                count += source.countPictures();
            }
            return count;
        }

        // The longest a play of it lasts once its emitters stop (the longest lifetime with its variance), s.
        public double longestLife() {
            return longestLife(0);
        }

        // The same for a play given this parent length (s; 0: none), which the sources scaled to their parent
        // emit over (Play.setParentDuration).
        public double longestLife(double parentDuration) {
            double longest = 0;
            for (Source source : sources) {
                double duration = source.duration;
                if (repeats(source, parentDuration)) {
                    // Its last round is the last one begun before the parent ends.
                    double round = cycle(source);
                    double lastStart = Math.floor(parentDuration / round) * round;
                    if (lastStart >= parentDuration) {
                        lastStart -= round;
                    }
                    duration = Math.min(lastStart + source.duration, parentDuration);
                }
                double emitting = source.trail || source.infinite ? 0 : source.startTime + duration;
                longest = Math.max(longest, emitting + source.lifetime + source.lifetimeVariance);
            }
            return longest;
        }

        public Play play(double x, double y, double angle, long seed) {
            return new Play(this, x, y, angle, seed);
        }
    }

    // Whether a source repeats its own play over a parent length (s; 0: none): one the file scales to its parent
    // (`scale_duration_to_parent 1`) is read as a loop flag (spec 093 scope 3: the loop reading is unverified):
    // its own timeline, emitter_duration then its particles' lifetime, played again and again while the parent
    // lasts, each time with the file's own count, lifetime and curves (so at most one round of its particles
    // alive at a time when its lifetime is shorter than the cycle).
    public static boolean repeats(Source source, double parentDuration) {
        return source.scaleToParent && parentDuration > 0 && !source.infinite && !source.trail
                && source.duration + source.lifetime > 0;
    }

    // The length of one round of a repeating source: its emitter_duration and then its lifetime (s).
    static double cycle(Source source) {
        return source.duration + source.lifetime;
    }

    public Phase newPhase() {
        return new Phase();
    }

    public int countLoadedTextures() {
        int count = 0;
        for (BufferedImage texture : textures.values()) {
            count += texture == null ? 0 : 1;
        }
        return count;
    }

    public Map<String, String> getMissingTextures() {
        return missingTextures;
    }

    // One live particle: where it was born (world px on the ground), how far it went from there (on the ground,
    // and up), its rolls, and its age.
    private static final class Live {
        Source source;
        double bornX;
        double bornY;
        double outX;
        double outY;
        double up;
        double dirX;
        double dirY;
        double dirUp;
        double speedRoll;
        double gravity;
        double rise;
        double sizeRoll;
        double rotation;
        double rotationSpeed;
        int frame;
        double lifetime;
        double age;
        // Its last motion (px per second): on the ground, and up; and the upward speed gravity gave it.
        double moveX;
        double moveY;
        double moveUp;
        double climb;
    }

    // A trail's point: where the head was, and since when.
    private static final class TrailPoint {
        double x;
        double y;
        double up;
        double age;
    }

    // What a play measured of one source, for the capture scenarios: particles born (and in the emitter's first
    // second), and their ages at death against the lifetimes rolled for them.
    public static final class Measured {
        public int born;
        // Due but not born: the play's shared Budget was full.
        public int skipped;
        public int bornFirstSecond;
        public int died;
        public double ageAtDeathSum;
        public double rolledLifetimeSum;
        public double worstDeathError;
        public double largestDrawn;
        // The live particles' own sizes (game units, their size roll included), as the player draws them: at
        // birth (age 0) and on the update they died; summed, divide by `born` and `died`.
        public double birthSizeSum;
        public double deathSizeSum;
        public double deathShareSum;
    }

    // A live particle's size in game units at its age now (size curve at its share of life, its own size roll,
    // the emitter's emit_scale), the number the player turns into pixels.
    private static double unitSize(Live p) {
        Source s = p.source;
        double share = Math.min(1, p.age / p.lifetime);
        return Math.max(0, s.size.at(share) + p.sizeRoll) * s.emitScale.at(0);
    }

    // A cap on the live particles of the plays that share it (several effects of one skill at once): a particle due
    // when the cap is reached is not born (counted as skipped), so the file's rates stay as they are and a single
    // effect, under the cap, plays all of them.
    public static final class Budget {
        private final int most;
        private int live;
        private int skipped;
        private int peak;

        public Budget(int most) {
            this.most = most;
        }

        // Room for one more: taken, or false when the cap is reached.
        boolean take() {
            if (live >= most) {
                skipped++;
                return false;
            }
            live++;
            peak = Math.max(peak, live);
            return true;
        }

        void give() {
            live--;
        }

        public int getMost() {
            return most;
        }

        public int getLive() {
            return live;
        }

        public int getSkipped() {
            return skipped;
        }

        public int getPeak() {
            return peak;
        }
    }

    // One play of a phase at a place and a direction.
    public static final class Play {
        private final Phase phase;
        private final Random random;
        // The cap it shares with other plays (null: none).
        private Budget budget;
        private double x;
        private double y;
        private final double dirX;
        private final double dirY;
        private double age;
        private boolean stopped;
        // Its age when it stopped (s).
        private double stoppedAge;
        private double parentDuration;
        private final double[] emitted;
        private final int[] bornCount;
        private final List<Live> particles = new ArrayList<>();
        private final List<List<TrailPoint>> trails = new ArrayList<>();
        private final Map<Source, Measured> measured = new LinkedHashMap<>();
        private int updates;
        // The rig's distances times this (setPathScale; 1: the rig's own).
        private double pathScale = 1;
        // How high above the play's point its particles are born, px (setLift; 0: on it).
        private double lift;
        // The particle drawStill lays at the head (kept: nothing made per frame).
        private final Live still = new Live();

        Play(Phase phase, double x, double y, double angle, long seed) {
            this.phase = phase;
            this.random = new Random(seed);
            this.x = x;
            this.y = y;
            this.dirX = Math.cos(angle);
            this.dirY = Math.sin(angle);
            emitted = new double[phase.sources.size()];
            bornCount = new int[phase.sources.size()];
            for (Source source : phase.sources) {
                trails.add(source.trail ? new ArrayList<>() : null);
                measured.put(source, new Measured());
            }
            addTrailPoints();
        }

        // The head moved (a Fireball in flight): emitters spawn there from now on, and the particles of the
        // sources that follow it move with it.
        public void moveTo(double x, double y) {
            double dx = x - this.x;
            double dy = y - this.y;
            if (!stopped) {
                for (Live p : particles) {
                    if (p.source.follow) {
                        p.bornX += dx;
                        p.bornY += dy;
                    }
                }
            }
            this.x = x;
            this.y = y;
        }

        // The head came straight from (fromX, fromY) to the play's point over the last `seconds` (a swing that ends
        // as the play starts): each trail gets the points it would have taken on the way, one per update, aged by
        // how long ago the head passed there (those past their lifetime are not added). Call once, before the
        // first update; made once, not per frame.
        public void sweep(double fromX, double fromY, double seconds) {
            int steps = (int) Math.round(seconds / SECONDS_PER_UPDATE);
            for (int s = 0; s < phase.sources.size(); s++) {
                List<TrailPoint> points = trails.get(s);
                Source source = phase.sources.get(s);
                for (int k = 1; points != null && k <= steps; k++) {
                    double ago = k * SECONDS_PER_UPDATE;
                    if (ago >= source.lifetime) {
                        break;
                    }
                    double share = (double) k / steps;
                    TrailPoint point = new TrailPoint();
                    point.x = x + (fromX - x) * share;
                    point.y = y + (fromY - y) * share;
                    point.up = source.height;
                    point.age = ago;
                    points.add(point);
                }
            }
        }

        // Scales the rig's distances of the sources placed on it (Source.setPath): where on the rig they are born,
        // not their sizes or speeds. Set before its first update.
        public void setPathScale(double pathScale) {
            this.pathScale = pathScale;
        }

        public double getPathScale() {
            return pathScale;
        }

        // Its particles (and trail points) born `lift` px above its point, which stays on the ground: a thing that
        // flies at its own height over the ground point it follows (Spectral Throw's weapon). Set before its first
        // update.
        public void setLift(double lift) {
            this.lift = lift;
        }

        public double getLift() {
            return lift;
        }

        // Shares a cap on live particles with the other plays given the same budget (set before its first update).
        public void setBudget(Budget budget) {
            this.budget = budget;
        }

        // The length of the effect this play belongs to (a buff's whole time, s): the sources the file scales to
        // their parent (`scale_duration_to_parent 1`) repeat their own round over it (ParticlePlayer.repeats).
        // Set before its first update; 0 (the default) plays every emitter once, as the file gives it.
        public void setParentDuration(double seconds) {
            parentDuration = seconds;
        }

        public double getParentDuration() {
            return parentDuration;
        }

        // Whether a source repeats its round in this play.
        public boolean repeats(Source source) {
            return ParticlePlayer.repeats(source, parentDuration);
        }

        // How long a source may emit in this play (s): the parent's length for a repeating one.
        public double duration(Source source) {
            return repeats(source) ? parentDuration : source.duration;
        }

        // The emitters stop (the Fireball ended); what was spawned lives its life out.
        public void stop() {
            if (!stopped) {
                stoppedAge = age;
            }
            stopped = true;
        }

        // Seconds since the play stopped (0 while it plays).
        private double sinceStop() {
            return stopped ? age - stoppedAge : 0;
        }

        public boolean isStopped() {
            return stopped;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        // Updates since it started.
        public int getAge() {
            return updates;
        }

        public boolean isOver() {
            if (!particles.isEmpty()) {
                return false;
            }
            for (List<TrailPoint> points : trails) {
                if (points != null && !points.isEmpty()) {
                    return false;
                }
            }
            if (stopped) {
                return true;
            }
            for (Source source : phase.sources) {
                if (!source.trail && (source.infinite || age < source.startTime + duration(source))) {
                    return false;
                }
            }
            return true;
        }

        public int countParticles() {
            return particles.size();
        }

        public int countParticles(Source source) {
            int count = 0;
            for (Live particle : particles) {
                count += particle.source == source ? 1 : 0;
            }
            return count;
        }

        // Test hook: how long a trail is drawn now (px along its points, as drawn: each point's height taken off).
        public double trailLength(Source source) {
            int s = phase.sources.indexOf(source);
            List<TrailPoint> points = s < 0 ? null : trails.get(s);
            double length = 0;
            for (int i = 0; points != null && i + 1 < points.size(); i++) {
                TrailPoint a = points.get(i);
                TrailPoint b = points.get(i + 1);
                length += Math.hypot(b.x - a.x, (b.y - b.up) - (a.y - a.up));
            }
            return length;
        }

        public int countTrailPoints() {
            int count = 0;
            for (List<TrailPoint> points : trails) {
                count += points == null ? 0 : points.size();
            }
            return count;
        }

        // Test hook: each live particle of a source: its share of life, size (units), the file's alpha and the
        // colour curve's brightest channel there (x tint x gain), and the two multiplied (the light it adds).
        public String describeAlive(Source source) {
            StringBuilder text = new StringBuilder();
            double[] tint = source.getTint();
            double tintTop = tint == null ? 1 : Math.max(tint[0], Math.max(tint[1], tint[2]));
            for (Live p : particles) {
                if (p.source != source) {
                    continue;
                }
                double share = Math.min(1, p.age / p.lifetime);
                double alpha = source.alpha.at(share) * source.opacity.at(share) * source.emitAlpha.at(0);
                double colour = Math.max(source.colour.at(share, 0), Math.max(source.colour.at(share, 1),
                        source.colour.at(share, 2))) * tintTop * source.gain;
                text.append(text.length() == 0 ? "" : "; ").append(String.format(Locale.ROOT,
                        "age %.3f s of %.3f (%.0f %%), size %.1f units, alpha %.3f, colour %.3f, light %.3f", p.age,
                        p.lifetime, 100 * share, unitSize(p), alpha, colour, alpha * colour));
            }
            return text.length() == 0 ? "none alive" : text.toString();
        }

        public Measured measured(Source source) {
            return measured.get(source);
        }

        // Test hook: where each live particle is drawn now ({x, y} in world px), in the order they were born.
        public List<double[]> positions() {
            List<double[]> at = new ArrayList<>();
            for (Live p : particles) {
                at.add(new double[]{p.bornX + p.outX, p.bornY + p.outY * FLAT - p.up});
            }
            return at;
        }

        public Phase getPhase() {
            return phase;
        }

        // One update: particles age and move (dying ones leave), then the emitters spawn, then the trails take a
        // point where the head is.
        public void update() {
            double dt = SECONDS_PER_UPDATE;
            for (int i = particles.size() - 1; i >= 0; i--) {
                Live particle = particles.get(i);
                particle.age += dt;
                // Gone on the update nearest to the end of its life (not the first one past it), so its age at
                // death is its lifetime within half an update.
                // A source that fades once the play stops: gone when its fade is over (setFadeOnStop).
                boolean faded = particle.source.fadeOnStop >= 0 && stopped
                        && sinceStop() + dt >= particle.source.fadeOnStop - dt / 2;
                if (particle.age >= particle.lifetime - dt / 2 || faded) {
                    Measured m = measured.get(particle.source);
                    m.died++;
                    m.ageAtDeathSum += particle.age;
                    m.rolledLifetimeSum += particle.lifetime;
                    m.worstDeathError = Math.max(m.worstDeathError, Math.abs(particle.age - particle.lifetime));
                    m.deathSizeSum += unitSize(particle);
                    m.deathShareSum += Math.min(1, particle.age / particle.lifetime);
                    particles.remove(i);
                    if (budget != null) {
                        budget.give();
                    }
                    continue;
                }
                move(particle, dt);
            }
            for (int s = 0; s < phase.sources.size(); s++) {
                Source source = phase.sources.get(s);
                List<TrailPoint> points = trails.get(s);
                if (points != null) {
                    for (int i = points.size() - 1; i >= 0; i--) {
                        points.get(i).age += dt;
                        if (points.get(i).age >= source.lifetime) {
                            points.remove(i);
                        }
                    }
                    continue;
                }
                emit(s, source, dt);
            }
            age += dt;
            updates++;
            addTrailPoints();
        }

        private void addTrailPoints() {
            if (stopped) {
                return;
            }
            for (int s = 0; s < phase.sources.size(); s++) {
                List<TrailPoint> points = trails.get(s);
                if (points != null && age >= phase.sources.get(s).startTime) {
                    TrailPoint point = new TrailPoint();
                    point.x = x;
                    point.y = y;
                    point.up = phase.sources.get(s).height + lift;
                    points.add(0, point);
                }
            }
        }

        // Spawns what the rate gives over this update: the count born by now is the rate added up over the
        // emitter's time, rounded (so a 0.01 s burst of 275 per second gives 3, and 43 per second gives one about
        // every 1.4 updates, the fraction carried over).
        private void emit(int s, Source source, double dt) {
            if (stopped || age + dt <= source.startTime) {
                return;
            }
            double from = Math.max(0, age - source.startTime);
            double to = age + dt - source.startTime;
            double duration = duration(source);
            if (!source.infinite) {
                to = Math.min(to, duration);
            }
            if (to <= from) {
                return;
            }
            if (repeats(source)) {
                // Its rounds: the count born by `to` is the file's own burst for every round begun, the part of
                // the round's emitter_duration gone by counted for the round under way.
                double round = cycle(source);
                int rounds = (int) Math.floor(to / round);
                double into = Math.min(to - rounds * round, source.duration);
                emitted[s] = source.rate.mean() * (rounds * source.duration + into);
            } else {
                double share = source.infinite ? (from / duration) % 1 : from / duration;
                emitted[s] += source.rate.at(share) * (to - from);
            }
            int due = (int) Math.floor(emitted[s] + 0.5) - bornCount[s];
            if (source.atLeastOne && bornCount[s] == 0 && due <= 0) {
                // Its first emitting update: one particle, though its count rounds to none (Source.setAtLeastOne).
                due = 1;
            }
            Measured m = measured.get(source);
            for (int i = 0; i < due; i++) {
                if (budget != null && !budget.take()) {
                    // Over the shared cap: counted as due, not born (no later catch-up burst).
                    bornCount[s]++;
                    m.skipped++;
                    continue;
                }
                Live born = spawn(source);
                particles.add(born);
                m.birthSizeSum += unitSize(born);
                bornCount[s]++;
                m.born++;
                if (from < 1) {
                    m.bornFirstSecond++;
                }
            }
        }

        private Live spawn(Source source) {
            Live p = new Live();
            p.source = source;
            p.bornX = x;
            p.bornY = y;
            if (source.path != null) {
                // Its place on the rig at the end of this update: the rig's forward (-y) along the aim, its x to the
                // aim's side (turned a quarter right on the screen; unverified), the ground squashed by FLAT.
                double[] at = source.path.at(age + SECONDS_PER_UPDATE);
                double forward = -at[1] * pathScale * source.scale;
                double side = at[0] * pathScale * source.scale;
                p.bornX += dirX * forward - dirY * side;
                p.bornY += (dirY * forward + dirX * side) * FLAT;
            }
            p.up = source.height + lift;
            // lifetime_variance is seconds either way (reference F7: "lifetime 0.7 ± 0.1"), uniform (unverified);
            // a roll under one update lives one update.
            p.lifetime = Math.max(SECONDS_PER_UPDATE, source.lifetime + roll() * source.lifetimeVariance);
            p.speedRoll = roll() * source.speedVariance;
            p.gravity = roll() * source.gravityVariance;
            p.rise = roll() * source.speedUpVariance;
            p.sizeRoll = roll() * source.sizeVariance;
            p.rotationSpeed = source.rotationSpeed.at(0) + roll() * source.rotationSpeedVariance;
            p.rotation = random.nextDouble() * Math.PI * 2;
            int frames = source.frames.length;
            p.frame = frames > 1 && !source.flipbookOnce ? random.nextInt(frames) : 0;
            if (source.shapeName != null && !source.sphere && !source.cylinder) {
                // A point emitter given its centre on the rig (setShape): born that high, sent as any other.
                p.up += source.shapeUp * source.scale;
            }
            if (source.shapeName != null && (source.sphere || source.cylinder)) {
                bornOnShape(p, source);
            } else if (source.circle) {
                // A circle emitter sends its particles straight out from its centre, all round.
                double around = random.nextDouble() * Math.PI * 2;
                p.dirX = Math.cos(around);
                p.dirY = Math.sin(around);
                if (source.ring != null) {
                    // Born on its circle on the rig (on the ground: drawn squashed as it moves), sent out through
                    // that point; the rig's axes laid along the aim as a RigPath's.
                    double[] at = source.ring.at(age + SECONDS_PER_UPDATE, around);
                    double forward = -at[1] * pathScale * source.scale;
                    double side = at[0] * pathScale * source.scale;
                    p.outX = dirX * forward - dirY * side;
                    p.outY = dirY * forward + dirX * side;
                    double out = Math.hypot(p.outX, p.outY);
                    if (out > 1e-9) {
                        p.dirX = p.outX / out;
                        p.dirY = p.outY / out;
                    }
                }
            } else {
                // A cone of half-angle `spread` round the play's direction (on the ground), tilted any way.
                double tilt = random.nextDouble() * Math.min(Math.PI, source.spread);
                double around = random.nextDouble() * Math.PI * 2;
                double side = Math.sin(tilt) * Math.cos(around);
                p.dirX = dirX * Math.cos(tilt) - dirY * side;
                p.dirY = dirY * Math.cos(tilt) + dirX * side;
                p.dirUp = Math.sin(tilt) * Math.sin(around);
            }
            return p;
        }

        // A particle of a source given its shape (Source.setShape): where it is born round the play's point and the
        // way it is sent.
        private void bornOnShape(Live p, Source source) {
            double radius = source.shapeRadius * source.scale;
            double around = random.nextDouble() * Math.PI * 2;
            p.up += source.shapeUp * source.scale;
            if (source.cylinder) {
                p.outX = Math.cos(around) * radius;
                p.outY = Math.sin(around) * radius;
                double tilt = random.nextDouble() * Math.min(Math.PI, source.spread);
                double turn = random.nextDouble() * Math.PI * 2;
                p.dirX = Math.sin(tilt) * Math.cos(turn);
                p.dirY = Math.sin(tilt) * Math.sin(turn);
                p.dirUp = Math.cos(tilt);
                return;
            }
            double z = random.nextDouble() * 2 - 1;
            double ring = Math.sqrt(1 - z * z);
            p.dirX = ring * Math.cos(around);
            p.dirY = ring * Math.sin(around);
            p.dirUp = z;
            double r = source.sphereSurface ? radius : radius * Math.cbrt(random.nextDouble());
            p.outX = p.dirX * r;
            p.outY = p.dirY * r;
            p.up += p.dirUp * r;
        }

        private double roll() {
            return random.nextDouble() * 2 - 1;
        }

        private void move(Live p, double dt) {
            Source s = p.source;
            double share = p.age / p.lifetime;
            double speed = (s.speed.at(share) + p.speedRoll) * s.scale;
            p.moveX = p.dirX * speed;
            p.moveY = p.dirY * speed;
            double lift = p.dirUp * speed + (s.speedUp.at(share) + p.rise) * s.scale;
            // Gravity is an upward acceleration (GAME_DATA.md): the smoke rises.
            p.climb += (s.gravity.at(share) + p.gravity) * s.scale * dt;
            p.moveUp = lift + p.climb;
            p.outX += p.moveX * dt;
            p.outY += p.moveY * dt;
            p.up += p.moveUp * dt;
            p.rotation += p.rotationSpeed * dt;
        }

        // Each particle drawn flat on the ground (onGround) or in the air facing the camera, and the trails (in
        // the air pass). Plain see-through particles (the smoke) go first, the light-giving ones (glows, the
        // flash, the fire) after, so the smoke darkens what is under it and never hides the light (the file gives
        // no order; the game's own sorting is unverified).
        public void draw(Canvas canvas, boolean onGround) {
            draw(canvas, onGround, null);
        }

        // The same, drawing only the sources `only` accepts (all when null): for the scenarios' pixel counts.
        public void draw(Canvas canvas, boolean onGround, Predicate<Source> only) {
            for (int pass = 0; pass < 2; pass++) {
                boolean light = pass == 1;
                if (light && !onGround) {
                    // The trails under the flame bits: the streak behind, the flames over it at the head.
                    drawTrails(canvas, only);
                }
                // One batch for the pass: the particles' pictures are laid in this order, the screen's rows shared
                // out to the cores once for all of them (Canvas.beginBlended), not once a picture.
                canvas.beginBlended();
                try {
                    // The half-resolution lights first, laid together (Canvas.beginHalfLight), then the rest.
                    if (hasHalfResolution()) {
                        canvas.beginHalfLight();
                        try {
                            drawPass(canvas, onGround, light, only, Boolean.TRUE);
                        } finally {
                            canvas.endHalfLight();
                        }
                        drawPass(canvas, onGround, light, only, Boolean.FALSE);
                    } else {
                        drawPass(canvas, onGround, light, only, null);
                    }
                } finally {
                    canvas.endBlended();
                }
            }
        }

        // The particles of one pass; `half`: only the half-resolution sources (TRUE), only the others (FALSE), all
        // (null).
        private void drawPass(Canvas canvas, boolean onGround, boolean light, Predicate<Source> only, Boolean half) {
            for (Live p : particles) {
                if (p.source.flat == onGround && p.source.light == light && (only == null || only.test(p.source))
                        && (half == null || p.source.halfResolution == half)) {
                    drawParticle(canvas, p);
                }
            }
        }

        private boolean hasHalfResolution() {
            for (Source s : phase.sources) {
                if (s.halfResolution) {
                    return true;
                }
            }
            return false;
        }

        // One picture of a source at the play's head as it is born (its alpha and colour at the start of its life,
        // unturned), `sizeUnits` across (world units; 0 or less: its own size at birth), its flip-book frames run
        // once per lifetime while the play goes on: a stand-in for a part the player cannot draw that rides on the
        // head (Flamewood's bolt body, a 3D model). Uses the source's prepared pictures and one kept particle, so
        // nothing is made per frame.
        public void drawStill(Canvas canvas, Source source, double sizeUnits) {
            int frames = source.frames.length;
            still.source = source;
            still.bornX = x;
            still.bornY = y;
            still.up = source.height;
            still.lifetime = source.lifetime;
            still.sizeRoll = sizeUnits > 0 ? sizeUnits / Math.max(1e-9, source.emitScale.at(0)) - source.size.at(0) : 0;
            still.frame = frames > 1 ? (int) (updates * SECONDS_PER_UPDATE / source.lifetime * frames) % frames : 0;
            canvas.beginBlended();
            try {
                drawParticle(canvas, still);
            } finally {
                canvas.endBlended();
            }
        }

        private void drawParticle(Canvas canvas, Live p) {
            Source s = p.source;
            double share = Math.min(1, p.age / p.lifetime);
            double size = Math.max(0, s.size.at(share) + p.sizeRoll) * s.emitScale.at(0) * s.scale;
            double opacity = (s.alphaInPicture ? 1 : s.alpha.at(share)) * s.opacity.at(share) * s.emitAlpha.at(0);
            if (s.fadeOnStop >= 0 && stopped) {
                opacity *= s.fadeOnStop <= 0 ? 0 : Math.max(0, 1 - sinceStop() / s.fadeOnStop);
            }
            if (size < 0.5 || opacity <= 0.004) {
                return;
            }
            // Below the ground plane (its height under the play's ground): hidden, not drawn through the ground; it
            // still lives its whole life (setHidesBelowGround).
            if (s.hiddenBelowGround && p.up < 0 && p != still) {
                return;
            }
            double length = size * s.stretch.at(share);
            Measured m = measured.get(s);
            if (m != null && p != still) {
                m.largestDrawn = Math.max(m.largestDrawn, Math.max(size, length));
            }
            double screenX = p.bornX + p.outX;
            double screenY = p.bornY + p.outY * FLAT - p.up;
            if (s.painter != null) {
                drawMesh(canvas, p, s, share, size, opacity, screenX, screenY);
                return;
            }
            double turn;
            if ("Velocity".equals(s.rotationLock)) {
                // The picture's top points the way it flies (the shock wave's crescent, a spark's streak). On the
                // screen y grows downward: going up is going toward the top.
                double vx = p.moveX;
                double vy = s.flat ? p.moveY : p.moveY * FLAT - p.moveUp;
                if (Math.abs(vx) + Math.abs(vy) < 1e-9) {
                    // Not moving (yet): the way it was sent.
                    vx = p.dirX;
                    vy = s.flat ? p.dirY : p.dirY * FLAT - p.dirUp;
                }
                turn = Math.atan2(vy, vx) + Math.PI / 2;
            } else {
                turn = p.rotation;
            }
            int step = s.pictures.length == 1 ? 0 : Math.min(s.pictures.length - 1, (int) (share * s.pictures.length));
            int frame = p.frame;
            if (s.flipbookOnce) {
                // Once over the life, first frame to last, held on the last (SampleFlipbookOnce).
                frame = Math.min(s.frames.length - 1, (int) (share * Math.max(1, s.animSpeed) * s.frames.length));
            } else if (s.animSpeed > 0 && s.frames.length > 1) {
                // anim_speed: times the flip-book plays over the particle's life (unverified reading).
                frame = (p.frame + (int) (share * s.animSpeed * s.frames.length)) % s.frames.length;
            }
            Rectangle region = s.frames[frame];
            Rectangle cut = s.cuts[frame];
            // Nothing that changes the picture, or an opacity that rounds to the blend of opacity 0.
            if (cut.width == 0 || Math.round(Math.min(1, opacity) * OPACITY_STEPS) == 0) {
                return;
            }
            AffineTransform place = new AffineTransform();
            place.translate(screenX, screenY);
            if (s.flat) {
                place.scale(1, FLAT);
            }
            place.rotate(turn);
            place.translate(-size / 2, -length / 2);
            place.scale(size / region.width, length / region.height);
            // Only the part that changes the picture, where it lies in the frame.
            place.translate(cut.x - region.x, cut.y - region.y);
            int o = (int) Math.round(Math.max(0, Math.min(1, opacity)) * OPACITY_STEPS);
            canvas.drawBlended(s.pictures[step], cut, place, s.screenBlends[step][o], s.blends[step][o]);
        }

        // A mesh emitter's particle: its picture (the mesh seen from above) with the mesh origin on the particle, its
        // forward along the way it was sent (the aim: its spread is 0), lying on the ground (squashed by FLAT), at
        // its size curve's scale of the mesh (`size` px per world unit, the picture painted at meshPxPerUnit).
        private void drawMesh(Canvas canvas, Live p, Source s, double share, double size, double opacity,
                              double screenX, double screenY) {
            int step = s.pictures.length == 1 ? 0 : Math.min(s.pictures.length - 1, (int) (share * s.pictures.length));
            Rectangle cut = s.cuts[0];
            if (cut.width == 0 || Math.round(Math.min(1, opacity) * OPACITY_STEPS) == 0) {
                return;
            }
            // A mesh on the effect's rig is laid along it: scaled with the rig (setPathScale).
            double k = size / s.meshPxPerUnit * (s.path != null ? pathScale : 1) * s.meshScale;
            // Stretched from its front edge (the picture's top row, the mesh's forward): that row stays, the rest
            // lies `stretch` times as far behind it.
            double stretch = s.meshStretch ? Math.max(1e-3, s.stretch.at(share)) : 1;
            AffineTransform place = new AffineTransform();
            place.translate(screenX, screenY);
            if (!s.standing) {
                place.scale(1, FLAT);
            }
            // A standing stretched mesh lies along its way on the ground as the screen shows it (squashed by FLAT).
            double way = s.meshStretch && s.standing ? Math.atan2(p.dirY * FLAT, p.dirX) : Math.atan2(p.dirY, p.dirX);
            place.rotate(way + Math.PI / 2);
            place.scale(k, k * stretch);
            place.translate(-s.meshOrigin[0] + cut.x, -s.meshOrigin[1] / stretch + cut.y);
            int o = (int) Math.round(Math.max(0, Math.min(1, opacity)) * OPACITY_STEPS);
            canvas.drawBlended(s.pictures[step], cut, place, s.screenBlends[step][o], s.blends[step][o]);
        }

        // A trail: from the head back along its points, one piece of the texture per gap between two points, its
        // width, colour and alpha read at the points' age (0 at the head, 1 at the end of the life).
        private void drawTrails(Canvas canvas, Predicate<Source> only) {
            for (int t = 0; t < trails.size(); t++) {
                List<TrailPoint> points = trails.get(t);
                if (points == null || points.size() < 2) {
                    continue;
                }
                Source s = phase.sources.get(t);
                if (only != null && !only.test(s)) {
                    continue;
                }
                for (int i = 0; i + 1 < points.size(); i++) {
                    TrailPoint a = points.get(i);
                    TrailPoint b = points.get(i + 1);
                    double shareA = Math.min(1, a.age / s.lifetime);
                    double shareB = Math.min(1, b.age / s.lifetime);
                    double middle = (shareA + shareB) / 2;
                    double width = s.size.at(middle) * s.emitScale.at(0) * s.span * s.scale;
                    double opacity = s.alpha.at(middle) * s.emitAlpha.at(0);
                    double ax = a.x;
                    double ay = a.y - a.up;
                    double bx = b.x;
                    double by = b.y - b.up;
                    double length = Math.hypot(bx - ax, by - ay);
                    if (width < 0.5 || opacity <= 0.004 || length < 0.5) {
                        continue;
                    }
                    int step = s.pictures.length == 1 ? 0
                            : Math.min(s.pictures.length - 1, (int) (middle * s.pictures.length));
                    BufferedImage picture = s.pictures[step];
                    int u0 = (int) Math.floor(shareA * picture.getWidth());
                    int u1 = Math.max(u0 + 1, (int) Math.ceil(shareB * picture.getWidth()));
                    u1 = Math.min(picture.getWidth(), u1);
                    u0 = Math.min(u0, u1 - 1);
                    Rectangle region = new Rectangle(u0, 0, u1 - u0, picture.getHeight());
                    AffineTransform place = new AffineTransform();
                    place.translate(ax, ay);
                    place.rotate(Math.atan2(by - ay, bx - ax));
                    place.translate(0, -width / 2);
                    // A see-through piece a hair longer than the gap, so the pieces meet without a seam; an added
                    // one exactly as long (an overlap adds its light twice: a bright band at every joint).
                    place.scale((length + (s.additive ? 0 : 0.75)) / region.width, width / region.height);
                    canvas.drawImage(picture, region, place, composite(s, step, opacity));
                }
            }
        }

        // The blend for a colour step at an opacity: added light (AdditiveBlend, ForceAdditive) or see-through,
        // both with the picture's HDR gain (made once per step and opacity step).
        private static Composite composite(Source s, int step, double opacity) {
            int o = (int) Math.round(Math.max(0, Math.min(1, opacity)) * OPACITY_STEPS);
            return s.blends[step][o];
        }

        // Test hooks: the widest drawn particle of a source alive now (px, as drawn, before the squash of a flat
        // one), and the lit span (px) of the flat or the standing particles round the play's centre.
        public double widestNow(Source source) {
            double widest = 0;
            for (Live p : particles) {
                if (p.source == source) {
                    double share = Math.min(1, p.age / p.lifetime);
                    widest = Math.max(widest, Math.max(0, source.size.at(share) + p.sizeRoll) * source.emitScale.at(0)
                            * source.scale);
                }
            }
            return widest;
        }

        public int litSpan(boolean onGround) {
            double reach = 0;
            for (Live p : particles) {
                if (p.source.flat != onGround) {
                    continue;
                }
                double share = Math.min(1, p.age / p.lifetime);
                double half = Math.max(0, p.source.size.at(share) + p.sizeRoll) * p.source.scale * p.source.litShare / 2;
                reach = Math.max(reach, Math.hypot(p.outX, p.outY) + half);
            }
            return (int) Math.round(reach * 2);
        }
    }
}
