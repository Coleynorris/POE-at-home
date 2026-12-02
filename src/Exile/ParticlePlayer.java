package Exile;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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
//   (unverified). `rotation_lock 1` (an older file's yes/no lock) is read as Velocity (unverified).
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
    // Births follow the file's start time and emitter_duration (see the top).
    private final boolean timed;
    // Where the particle being drawn is (drawing happens on the game's one thread).
    private final double[] drawAt = new double[3];

    // The emitters to play, each with its texture (from `folder`, the file's PNG name) and look; every particle
    // born at the effect's start.
    public ParticlePlayer(String folder, List<ParticleFile.Emitter> emitters, List<Look> looks) {
        this(folder, emitters, looks, false);
    }

    // The same; `timed`: each emitter starts at its `start` time and spreads its births over its emitter_duration.
    public ParticlePlayer(String folder, List<ParticleFile.Emitter> emitters, List<Look> looks, boolean timed) {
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
}
