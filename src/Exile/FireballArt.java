package Exile;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The Fireball's look, played from the game's own particle data (spec 086): fireball_particles.txt (exported
// from the game's effect files by export_particles.py, spec 085) read by ParticleFile and played live by the one
// ParticlePlayer. fireball_effect.txt only says which of the file's emitters play when and where: in flight the
// emitters and trails the effect file starts with the `fireball` animation, at the Fireball's height; on impact
// those of `fireball_explode` (at that height) and of the area burst's `animate` (on the ground). Every number
// of the particles (lifetimes, rates, speeds, sizes, colours, alpha) comes from the particle file; the effect
// file adds each material's intensity gain (`gain` lines, copied from the game's .mat files). With no
// particle file or no picture at all the caller keeps its placeholder.
// Scales: the projectile's own effect (fireball_new2.ao: the flight and the flash and smoke of its impact) is
// drawn at the player's one world scale, ParticlePlayer.PX_PER_WORLD_UNIT, as Ground Slam's is; the area burst
// (explode_new2.ao, marked `area` in fireball_effect.txt) is drawn at the skill's area, AREA_SCALE.
public final class FireballArt {
    private static final String FOLDER = "poe/skills/fireball/";
    private static final String SETTINGS = FOLDER + "fireball_effect.txt";
    // Kept for the earlier scenarios' notes (spec 062 turned the flight picture to 48 directions); the
    // particle player turns the flight to the exact direction.
    public static final int ROTATIONS = 48;
    // Fireball's area of effect: active_skill_base_area_of_effect_radius 10 at gem level 1
    // (T:grantedeffectstatsetsperlevel r0, AdditionalStatsValues [10]), in pixels as the melee reach.
    // The build's Fireball hits one target; this only sizes the explosion picture.
    public static final double AREA_RADIUS_UNITS = 10;
    public static final int AREA_DIAMETER = (int) Math.round(2 * AREA_RADIUS_UNITS * Player.PIXELS_PER_UNIT);
    // The keys the old, eye-tuned explosion layers had in fireball_effect.txt (spec 062); none is read now.
    public static final List<String> OLD_KEYS = List.of("glow", "updates", "spread", "rise", "count", "size", "alpha",
            "tint", "tint2", "layer");
    // The play's random seed: fixed, so every Fireball's particles fall the same way (and two runs match).
    public static final long SEED = 86;
    // The area burst's px per world unit. The game's unit scale is unverified (reference F9); as the spec allows
    // (and as spec 062 did), it is chosen so the ring (splode.pet, 555.512 units at its end) has its lit edge
    // (79.5 % of aoe_ring_dxt5.png, alpha over a tenth) at the area's diameter: 174 / (555.512 x 0.795).
    // The game sizes an area skill's burst to the skill's area, so this is the burst's scale, not the world's.
    public static final double AREA_SCALE = 0.394;
    // The light of the Strand on a particle whose material the game lights from the scene (no NoLighting graph,
    // no brightness-as-alpha, not additive: of the Fireball's, only the smoke): the brown the dust of the video
    // shows on the sand, measured for Ground Slam's lit dust in spec 087 (GroundSlamArt.DUST_TINT).
    public static final double[] SCENE_LIGHT = GroundSlamArt.DUST_TINT;

    private static FireballArt loaded;

    private ParticleFile file;
    private ParticlePlayer player;
    private ParticlePlayer.Phase flight;
    private ParticlePlayer.Phase impact;
    // Parts that could not be loaded, with the reason.
    private final Map<String, String> missing = new LinkedHashMap<>();
    // What fireball_effect.txt was read for: each key and how many lines had it.
    private final Map<String, Integer> settingsRead = new LinkedHashMap<>();
    // Material (lower case) -> intensity gain, from fireball_effect.txt's `gain` lines (each from its .mat).
    private final Map<String, Double> gains = new LinkedHashMap<>();
    private int oldKeysRead;

    private FireballArt() {
        if (!GameFiles.exists(SETTINGS)) {
            missing.put("all", SETTINGS + " not found");
            return;
        }
        String particles = null;
        // animation name -> "flight air", "impact ground", ...
        Map<String, String[]> phases = new LinkedHashMap<>();
        for (String line : GameFiles.readLines(SETTINGS)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            String[] words = trimmed.split("\\s+");
            settingsRead.merge(words[0], 1, Integer::sum);
            for (String word : words) {
                int equals = word.indexOf('=');
                if (equals > 0 && OLD_KEYS.contains(word.substring(0, equals))) {
                    oldKeysRead++;
                }
            }
            if (words[0].equals("particles") && words.length > 1) {
                particles = words[1];
            } else if (words[0].equals("gain") && words.length > 2) {
                gains.put(words[1].toLowerCase(), Double.parseDouble(words[2]));
            } else if ((words[0].equals("flight") || words[0].equals("impact")) && words.length > 2) {
                // The words after the place: `area`, `follow` (see fireball_effect.txt).
                java.util.Set<String> flags = new java.util.HashSet<>(List.of(words).subList(3, words.length));
                phases.put(words[1], new String[]{words[0], words[2], flags.contains("area") ? "area" : "world",
                        flags.contains("follow") ? "follow" : "stay"});
            }
        }
        if (particles == null || !GameFiles.exists(FOLDER + particles)) {
            missing.put("particles", FOLDER + particles + " not found");
            return;
        }
        file = ParticleFile.load(FOLDER + particles);
        player = new ParticlePlayer(FOLDER);
        flight = player.newPhase();
        impact = player.newPhase();
        for (ParticleFile.Emitter block : file.getBlocks()) {
            for (String animation : block.animations()) {
                String[] phase = phases.get(animation);
                if (phase == null) {
                    continue;
                }
                double height = phase[1].equals("air") ? SkillEffects.getFlightHeight() : 0;
                double gain = gains.getOrDefault(block.text("material", "-").toLowerCase(), 1.0);
                double scale = phase[2].equals("area") ? AREA_SCALE : ParticlePlayer.PX_PER_WORLD_UNIT;
                (phase[0].equals("flight") ? flight : impact).add(block, phase[0], height, gain, scale,
                        litByScene(block) ? SCENE_LIGHT : null, phase[3].equals("follow"));
                break;
            }
        }
        missing.putAll(player.getMissingTextures());
    }

    // A material the game lights from the scene: no NoLighting graph, its brightness not its alpha (no
    // LuminanceAlpha: a glowing picture), not added light.
    static boolean litByScene(ParticleFile.Emitter block) {
        List<String> graphs = block.graphs();
        return !graphs.contains("NoLighting") && !graphs.contains("LuminanceAlpha")
                && !graphs.contains("LuminanceAlphaSmoothStep") && !graphs.contains("ForceAdditive")
                && !block.blend().equals("AdditiveBlend");
    }

    // The art, loaded the first time it is asked for and kept for the whole game.
    public static FireballArt get() {
        if (loaded == null) {
            loaded = new FireballArt();
        }
        return loaded;
    }

    // The game draws these textures additively (or with their brightness as alpha) after multiplying
    // them by its material's tint, clipped to full brightness: a bright pixel turns white-yellow, a dim
    // one orange or red. Java2D has no additive blending, so the tinted brightness becomes the alpha and
    // the colour is kept at full strength: over the dark ground it reads the same, and the black around
    // it is fully see-through. A picture with its own alpha (smoke) is only tinted. Glow raises the alpha
    // (up to full). Used for the other skills' effect pictures (GroundSlamArt, HeavyStrikeArt); the Fireball
    // itself is played by ParticlePlayer.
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

    // A 7-point curve read at a share (0 to 1) of the layer's life, straight between points (the other
    // skills' effects).
    static double along(double[] curve, double share) {
        if (curve.length == 1) {
            return curve[0];
        }
        double at = Math.max(0, Math.min(1, share)) * (curve.length - 1);
        int i = Math.min(curve.length - 2, (int) at);
        return curve[i] + (curve[i + 1] - curve[i]) * (at - i);
    }

    // A flight starting at (x, y) toward `angle`, and an impact at (x, y): plays to update and draw.
    public ParticlePlayer.Play startFlight(double x, double y, double angle) {
        return flight.play(x, y, angle, SEED);
    }

    public ParticlePlayer.Play startImpact(double x, double y, double angle) {
        return impact.play(x, y, angle, SEED);
    }

    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getFlight() {
        return flight;
    }

    public ParticlePlayer.Phase getImpact() {
        return impact;
    }

    public Map<String, Integer> getSettingsRead() {
        return settingsRead;
    }

    public Map<String, Double> getGains() {
        return gains;
    }

    // How many of the old explosion layers' keys (OLD_KEYS) fireball_effect.txt still gives: 0.
    public int countOldKeysRead() {
        return oldKeysRead;
    }

    public boolean hasExplosion() {
        return impact != null && !impact.getSources().isEmpty();
    }

    public boolean hasFlight() {
        return flight != null && !flight.getSources().isEmpty();
    }

    // How long the explosion plays, in updates: its longest-living particle's life.
    public int explosionUpdates() {
        return hasExplosion() ? (int) Math.ceil(impact.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE) : 0;
    }

    private ParticlePlayer.Source impactSource(String label) {
        return impact == null ? null : impact.find(label);
    }

    // The ring's (splode.pet) largest size in px, and its lit fire at that size.
    public int explosionSize() {
        ParticlePlayer.Source ring = impactSource("splode.pet #0");
        return ring == null ? 0 : (int) Math.round(ring.getSize().largest(0) * ring.getScale());
    }

    public int ringFireSize() {
        ParticlePlayer.Source ring = impactSource("splode.pet #0");
        return ring == null ? 0 : (int) Math.round(explosionSize() * ring.getLitShare());
    }

    // The flash's (point_impact.pet #1) size at its start, px.
    public int flashLargestSize() {
        ParticlePlayer.Source flash = impactSource("point_impact.pet #1");
        return flash == null ? 0 : (int) Math.round(flash.getSize().largest(0) * flash.getScale());
    }

    // Test hook: the lit span (px) of the impact's flat and standing particles `age` updates after it began,
    // from a play of its own.
    public int[] litSpanAt(int age) {
        if (!hasExplosion()) {
            return new int[]{0, 0};
        }
        ParticlePlayer.Play play = startImpact(0, 0, 0);
        for (int i = 0; i < age; i++) {
            play.update();
        }
        return new int[]{play.litSpan(true), play.litSpan(false)};
    }

    public int explosionLayers() {
        return impact == null ? 0 : impact.getSources().size();
    }

    // Explosion pictures prepared per update: none now (the particles are played live).
    public int explosionFrames() {
        return 0;
    }

    // The flame (point.pet #2) at its largest, px, and its lit part.
    public int headSize() {
        ParticlePlayer.Source flame = flight == null ? null : flight.find("point.pet #2");
        return flame == null ? 0 : (int) Math.round(flame.getSize().largest(0) * flame.getScale());
    }

    public int headVisibleSize() {
        ParticlePlayer.Source flame = flight == null ? null : flight.find("point.pet #2");
        return flame == null ? 0 : (int) Math.round(headSize() * flame.getLitShare());
    }

    // The longest trail's length behind a Fireball at its speed, px.
    public int trailLength() {
        double longest = 0;
        if (flight != null) {
            for (ParticlePlayer.Source source : flight.getSources()) {
                if (source.isTrail()) {
                    longest = Math.max(longest, source.getLifetime());
                }
            }
        }
        return (int) Math.round(longest / ParticlePlayer.SECONDS_PER_UPDATE * SkillEffects.PROJECTILE_SPEED);
    }

    // Test hooks: the game textures read, and all the pictures held (each emitter's prepared colours).
    public int countLoadedFiles() {
        return player == null ? 0 : player.countLoadedTextures();
    }

    public int countPictures() {
        return (flight == null ? 0 : flight.countPictures()) + (impact == null ? 0 : impact.countPictures());
    }

    public boolean allLoaded() {
        return missing.isEmpty();
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    // Each emitter and trail of the file: what it draws and when, or why it is left out.
    public List<String> describeParts() {
        List<String> lines = new ArrayList<>();
        for (ParticlePlayer.Phase effect : effects()) {
            for (ParticlePlayer.Source source : effect.getSources()) {
                lines.add(source.getPhase() + ": " + source.describe());
            }
            for (Map.Entry<ParticleFile.Emitter, String> left : effect.getNotDrawn().entrySet()) {
                lines.add("not drawn: " + left.getKey().label() + " (" + left.getKey().text("texture", "-") + "): "
                        + left.getValue());
            }
        }
        return lines;
    }

    private List<ParticlePlayer.Phase> effects() {
        List<ParticlePlayer.Phase> effects = new ArrayList<>();
        if (flight != null) {
            effects.add(flight);
            effects.add(impact);
        }
        return effects;
    }

    // For a file of the folder: the part it is ("head", "trail", "explosion: <emitter>", "not drawn: ...") and
    // the game texture it came from, or null if no emitter of the particle file uses it.
    public String[] partOfFile(String name) {
        for (ParticlePlayer.Phase effect : effects()) {
            for (ParticlePlayer.Source source : effect.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                if (name.equals(block.text("texture"))) {
                    String role = effect == impact ? "explosion: " + block.label()
                            : source.isTrail() ? "trail" : "head";
                    return new String[]{role, block.text("texture_game")};
                }
            }
        }
        for (ParticlePlayer.Phase effect : effects()) {
            for (ParticleFile.Emitter block : effect.getNotDrawn().keySet()) {
                if (name.equals(block.text("texture"))) {
                    return new String[]{"not drawn: " + block.label(), block.text("texture_game")};
                }
            }
        }
        return null;
    }

    // The textures of the flight, for the notes ("placeholder" if none).
    public String flightFiles() {
        if (!hasFlight()) {
            return "placeholder";
        }
        List<String> names = new ArrayList<>();
        for (ParticlePlayer.Source source : flight.getSources()) {
            names.add(source.getBlock().text("texture"));
        }
        return "particles: " + String.join(" + ", names);
    }
}
