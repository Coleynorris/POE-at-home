package Exile;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Shield Crush's look, played from the game's own particle data (spec 095): shield_crush_particles.txt, exported by
// export_particles.py from metadata/effects/spells/shield_waves/ (T:miscanimated r5703 ShieldWaveSwipe ->
// shield_swipe.ao, with its shield_swipe.epk; r5698 ShieldWaveCone -> wave.ao), read by ParticleFile and played live
// by the one ParticlePlayer.
// Two parts, decided by the effect file a block's `start` line names (spec 095, scope 3): the swipe
// (shield_swipe.ao / .epk), started on the update the skill is used (SkillEffects.sendWaves), and the wave (wave.ao),
// played once per wave on the update that wave hits (SkillEffects.updateWaves), from the point the skill was used,
// facing the aim. Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends, start times) comes from the
// file, scaled by ParticlePlayer.PX_PER_WORLD_UNIT.
// Where on the effect each emitter sits comes from the wave's own rig (EffectRig: wave.ao's sockets, wave.ast's bones
// and keyframes, wave.amd's length, kept beside the file): an emitter is born on the first bone of its `bone` line
// (its bone group) at the play's time, the rig's forward along the aim. The dust and ring ride aux_move_midpt, which
// wave.ast moves from 0 to 350 units out over its first 20 frames (60 per second); the end burst sits on
// aux_end_midpt, 340 units out. A wave's rig is scaled to its band (pathScale): its ground band's end
// (aux_grd_endpt, 350 units) at the wave's reach.
// Two mesh emitters are drawn as their mesh seen from above (MeshPicture, from the kept mesh translations): the
// swipe's slash (cleaveGeo01.fmt, swipe.mat's Basic_Slash) and the wave's scratched ground band (60_cone.fmt,
// grd_cone_scratch.mat's own graph). The translation's texture coordinates do not read (tiny increasing numbers), so
// both are mapped by the mesh's own shape round the origin (unverified reading). Other mesh and distortion emitters
// are listed as not drawn. The pictures are drawn once at loading (warmUp()) so the first use costs no frame.
public final class ShieldCrushArt {
    public static final String FOLDER = "poe/skills/shield_crush/";
    public static final String PARTICLE_FILE = FOLDER + "shield_crush_particles.txt";
    public static final String SWIPE = "swipe";
    public static final String WAVE = "wave";
    // The effect files whose emitters play with the swipe, and with each wave.
    public static final List<String> SWIPE_FILES = List.of("shield_swipe.ao", "shield_swipe.epk");
    public static final List<String> WAVE_FILES = List.of("wave.ao");

    private static ShieldCrushArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for the waves), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    private EffectRig waveRig;
    // The rig's reach: the end of the ground band's bone group (world units), which a wave's band is scaled to.
    private double rigReach;
    private String rigReachBone;
    // Part of the skill -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> meshLog = new ArrayList<>();

    private ShieldCrushArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        waveRig = new EffectRig(FOLDER, WAVE_FILES.get(0));
        phases.put(SWIPE, player.newPhase());
        phases.put(WAVE, player.newPhase());
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String part = SWIPE_FILES.contains(effect) ? SWIPE : WAVE_FILES.contains(effect) ? WAVE : null;
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (part == null) {
                given.put(block, "not played: started by " + effect + ", neither a swipe nor a wave file: " + line);
                continue;
            }
            String why = part.equals(SWIPE) ? " plays when the skill is used" : " plays when each wave hits";
            given.put(block, part + ": " + line + " (" + effect + why + ")");
            ParticlePlayer.Phase phase = phases.get(part);
            int before = phase.getSources().size();
            ParticlePlayer.MeshPainter painter = painter(block);
            if (painter != null) {
                phase.addMesh(block, effect, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, painter);
            } else {
                // `locked_to_bone 1` would carry its particles with the play's point; the point of a use never moves.
                boolean follow = block.number("locked_to_bone", 0) != 0;
                phase.add(block, effect, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
            }
            if (phase.getSources().size() == before) {
                continue;
            }
            ParticlePlayer.Source source = phase.getSources().get(before);
            // The file's single-shot pattern (rate 10/s over an emitter_duration of 0.01 s: the swipe's slash, the
            // end glow) adds to 0.1 particle, which the player's rounding gives none; the slash is the swipe's one
            // picture, so such an emitter births one at its start. Unverified: the game's rule for such a count is
            // not read; the rule is this skill's, the other skills' rounding is unchanged.
            double count = block.curve("rate", 0).mean()
                    * block.number("emitter_duration", block.number("emitter_duration_max", 1));
            if (block.number("infinite", 0) == 0 && Math.floor(count + 0.5) == 0) {
                source.setAtLeastOne(true);
            }
            if (part.equals(WAVE)) {
                placeOnRig(source, block);
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Births on the first bone of the block's bone group (its `bone` line: group, then bones), on the wave's rig.
    private void placeOnRig(ParticlePlayer.Source source, ParticleFile.Emitter block) {
        String[] words = block.text("bone", "").trim().split("\\s+");
        if (!waveRig.isLoaded() || words.length < 2 || !waveRig.has(words[1])) {
            return;
        }
        String bone = words[1];
        EffectRig rig = waveRig;
        source.setPath(seconds -> {
            double[] at = rig.point(bone, seconds);
            return new double[]{at[0], at[1]};
        }, words[0] + " / " + bone);
        if (block.text("mesh", null) != null && words.length >= 3 && waveRig.has(words[2])) {
            // The ground band's bone group: its end is the rig's reach.
            rigReachBone = words[2];
            rigReach = Math.abs(waveRig.point(words[2], waveRig.getLengthSeconds())[1]);
        }
    }

    // A wave's rig scale for a band reaching `reachPx` (px): the rig's reach there. 1 when the rig was not read.
    public double pathScale(double reachPx) {
        return rigReach <= 0 ? 1 : reachPx / (rigReach * ParticlePlayer.PX_PER_WORLD_UNIT);
    }

    // The painter of a mesh emitter drawn as its mesh seen from above, or null (a picture emitter, or a mesh this
    // skill does not draw: listed as not drawn by Phase.add).
    private ParticlePlayer.MeshPainter painter(ParticleFile.Emitter block) {
        String meshPath = block.text("mesh", null);
        if (meshPath == null || block.unread().stream().anyMatch(u -> u.startsWith("distortion"))) {
            return null;
        }
        MeshPicture mesh = MeshPicture.load(FOLDER, meshPath);
        GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
        if (mesh == null || material == null) {
            return null;
        }
        List<String> graphs = block.graphs();
        if (graphs.contains("Basic_Slash")) {
            return slash(block, mesh, material);
        }
        if (graphs.contains("grd_cone_scratch")) {
            return cone(block, mesh, material);
        }
        return null;
    }

    // swipe.mat's Basic_Slash, read: its `Texture (Grayscale)` (noise_caustic_05) as the see-through, round the
    // ring (cleaveGeo01: a ring of radius 70..102 units round the origin), on the arc of `Slash Angle` (0.739 of the
    // circle, centred on the forward), faded over its last 1/`Angle Feather` (4) at both ends and across the ring's
    // width (U and V masks on: a half sine); its colour the file's tint (RGBMult_Albedo_HDR's Albedo Multiplier).
    // Not read: the graph's scrolling, sharp fade and emissive (Vibrance x 20). Unverified reading.
    private ParticlePlayer.MeshPainter slash(ParticleFile.Emitter block, MeshPicture mesh, GameMaterial material) {
        double[] angle = material.value("Basic_Slash", "00. Slash Angle & Angle Feather");
        BufferedImage noise = picture(block.text("texture", "-"));
        if (angle == null || angle.length < 2 || noise == null) {
            return null;
        }
        double[] polar = mesh.polarRange();
        double[] tint = block.tint() == null ? new double[]{1, 1, 1} : block.tint();
        double arc = angle[0];
        double feather = Math.max(1e-6, angle[1]);
        meshLog.add(String.format(Locale.ROOT, "swipe slash (Basic_Slash read by this code, UNVERIFIED): %s; read as a ring %.1f..%.1f units round the origin, "
                        + "arc %.3f of the circle centred forward, ends faded over 1/%.1f of it, picture %s, colour %.3f "
                        + "%.3f %.3f", mesh.describe(), polar[0], polar[1], arc, feather, block.text("texture", "-"),
                tint[0], tint[1], tint[2]));
        return new ParticlePlayer.MeshPainter() {
            @Override
            public BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                double[] sample = new double[4];
                return mesh.paint(pxPerUnit, (u, v, x, y) -> {
                    double around = Math.abs(Math.atan2(x, -y)) / Math.PI;
                    double ends = MeshPicture.clamp((arc - around) / (arc / feather));
                    double across = MeshPicture.clamp((Math.hypot(x, y) - polar[0]) / (polar[1] - polar[0]));
                    MeshPicture.sample(noise, Math.atan2(x, -y) / (2 * Math.PI) + 0.5, across, true, sample);
                    double a = sample[0] * ends * Math.sin(Math.PI * across);
                    return MeshPicture.argb(tint[0], tint[1], tint[2], a);
                }, origin);
            }

            @Override
            public double gain() {
                return 1;
            }

            @Override
            public boolean onGround() {
                return false;
            }
        };
    }

    // grd_cone_scratch.mat's own graph (grd_cone_scratch.fxgraph, kept), read: the colour picture
    // (grd_scratch_colour) at the turned texture coordinates (RotateUV by ConstantFloat 0) x MultiplyConst3 0; the
    // see-through the product of three smooth steps of the masks picture (grd_scratch_masks): its red at the turned
    // coordinates moved along u by (vertex red - 1) x MultiplyConst 0 + ConstantFloat 3 (a border sampler: nothing
    // outside the picture), x the colour's alpha (SmoothStep 1); its green at the world position x MultiplyConst2 0
    // (SmoothStep 0); its blue at the own coordinates (SmoothStep 2); x its alpha there; then the material's
    // Alpha_SmoothStep. The vertex red is the file's colour curve: the band wipes in and out over the life. A smooth
    // step is read as 0 at its `center` and 1 at center + `steepness` (unverified). Texture coordinates: u from the
    // band's near edge to its far edge, v across its fan (60_cone: 81.8..350 units, +-30 degrees). Its lighting
    // (SpecGlossPbrMaterial, normal map) is not drawn; the colour is drawn as the albedo times 1.
    private ParticlePlayer.MeshPainter cone(ParticleFile.Emitter block, MeshPicture mesh, GameMaterial material) {
        Object graph = graphJson(material);
        BufferedImage colour = picture("grd_scratch_colour_dxt5.png");
        BufferedImage masks = picture("grd_scratch_masks_dxt5.png");
        double[] turn = node(graph, "ConstantFloat", 0);
        double[] darken = node(graph, "MultiplyConst3", 0);
        double[] wipeScale = node(graph, "MultiplyConst", 0);
        double[] wipeAdd = node(graph, "ConstantFloat", 3);
        double[] worldScale = node(graph, "MultiplyConst2", 0);
        double[] step1 = node(graph, "ConstantFloat2", 1);
        double[] step0 = node(graph, "ConstantFloat2", 0);
        double[] step2 = node(graph, "ConstantFloat2", 2);
        double[] alphaCentre = material.value("Alpha_SmoothStep", "Center_value");
        double[] alphaSteep = material.value("Alpha_SmoothStep", "Steepness_value");
        if (graph == null || colour == null || masks == null || turn == null || darken == null || wipeScale == null
                || wipeAdd == null || worldScale == null || step1 == null || step0 == null || step2 == null
                || alphaCentre == null || alphaSteep == null) {
            meshLog.add("ground band: not drawn (its graph, pictures or constants not kept)");
            return null;
        }
        double[] polar = mesh.polarRange();
        ParticleFile.Curve red = block.curve("colour", 1);
        meshLog.add(String.format(Locale.ROOT, "ground band: %s; read as a fan %.1f..%.1f units, +-%.1f degrees; turn "
                        + "%.4f rad, colour x %.3f, wipe (red - 1) x %.1f + %.1f, world x %.4f, smooth steps %s %s %s, "
                        + "alpha step %.3f / %.3f (a smooth step read as 0 at its centre and 1 at centre + steepness: "
                        + "UNVERIFIED)", mesh.describe(), polar[0], polar[1], Math.toDegrees(polar[2]),
                turn[0], darken[0], wipeScale[0], wipeAdd[0], worldScale[0], java.util.Arrays.toString(step1),
                java.util.Arrays.toString(step0), java.util.Arrays.toString(step2), alphaCentre[0], alphaSteep[0]));
        return new ParticlePlayer.MeshPainter() {
            @Override
            public BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                double vertexRed = MeshPicture.clamp(red.at(share, 0));
                double shift = (vertexRed - 1) * wipeScale[0] + wipeAdd[0];
                double cos = Math.cos(turn[0]);
                double sin = Math.sin(turn[0]);
                double[] c = new double[4];
                double[] m1 = new double[4];
                double[] m0 = new double[4];
                double[] m2 = new double[4];
                return mesh.paint(pxPerUnit, (u0, v0, x, y) -> {
                    double u = (Math.hypot(x, y) - polar[0]) / (polar[1] - polar[0]);
                    double v = (Math.atan2(x, -y) + polar[2]) / (2 * polar[2]);
                    double tu = cos * (u - 0.5) - sin * (v - 0.5) + 0.5;
                    double tv = sin * (u - 0.5) + cos * (v - 0.5) + 0.5;
                    MeshPicture.sample(colour, tu, tv, true, c);
                    MeshPicture.sample(masks, tu + shift, tv, false, m1);
                    MeshPicture.sample(masks, x * worldScale[0], y * worldScale[0], true, m0);
                    MeshPicture.sample(masks, u, v, false, m2);
                    double a = smooth(m1[0] * c[3], step1) * smooth(m0[1], step0) * smooth(m2[2], step2) * m2[3];
                    a = smooth(MeshPicture.clamp(a), new double[]{alphaCentre[0], alphaSteep[0]});
                    return MeshPicture.argb(c[0] * darken[0], c[1] * darken[0], c[2] * darken[0], a);
                }, origin);
            }

            @Override
            public double gain() {
                return 1;
            }

            @Override
            public boolean onGround() {
                return true;
            }
        };
    }

    // A SmoothStep node of the graph: 0 at its centre, 1 at centre + steepness (unverified reading; also read by
    // PrismaticBurstArt).
    static double smooth(double value, double[] centreSteepness) {
        double t = MeshPicture.clamp((value - centreSteepness[0]) / Math.max(1e-6, centreSteepness[1]));
        return t * t * (3 - 2 * t);
    }

    // The material's own graph (its kept copy, named by the graph instance that is not a shared one), parsed.
    private static Object graphJson(GameMaterial material) {
        for (String name : material.graphNames()) {
            String text = GameMaterial.readText(FOLDER + name.toLowerCase(Locale.ROOT) + ".fxgraph");
            if (text != null && text.contains("\"nodes\"")) {
                return GameMaterial.Json.parse(text);
            }
        }
        return null;
    }

    // The first parameter value of the graph's node of this type and index, or null (also read by
    // PrismaticBurstArt).
    static double[] node(Object graph, String type, int index) {
        if (!(graph instanceof Map<?, ?> map)) {
            return null;
        }
        for (Object node : GameMaterial.list(map.get("nodes"))) {
            if (node instanceof Map<?, ?> n && type.equals(n.get("type")) && n.get("index") instanceof Double i
                    && i.intValue() == index) {
                List<Object> parameters = GameMaterial.list(n.get("parameters"));
                if (parameters.isEmpty() || !(parameters.get(0) instanceof Map<?, ?> first)) {
                    return null;
                }
                Object value = first.get("value");
                if (value instanceof Double number) {
                    return new double[]{number};
                }
                List<Object> values = GameMaterial.list(value);
                double[] out = new double[values.size()];
                for (int k = 0; k < out.length; k++) {
                    out[k] = values.get(k) instanceof Double number ? number : 0;
                }
                return out;
            }
        }
        return null;
    }

    private static BufferedImage picture(String name) {
        if (name == null || name.equals("-")) {
            return null;
        }
        try {
            return Engine.ImageLoader.load(FOLDER + name);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first use. Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (ParticlePlayer.Phase phase : phases.values()) {
                if (phase.getSources().isEmpty()) {
                    continue;
                }
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0,
                        Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    play.update();
                    play.draw(canvas, true);
                    play.draw(canvas, false);
                }
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most (a wave lasts under 3.5 s: AC3).
    private static final int WARM_UP_LIMIT = 220;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static ShieldCrushArt get() {
        if (loaded == null) {
            loaded = new ShieldCrushArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    private boolean has(String part) {
        ParticlePlayer.Phase phase = phases.get(part);
        return phase != null && !phase.getSources().isEmpty();
    }

    // Whether each part plays (the file read, its pictures loaded, the part has a drawn emitter, the effect not off).
    public boolean playsSwipe() {
        return shown && has(SWIPE);
    }

    public boolean playsWave() {
        return shown && has(WAVE);
    }

    public ParticlePlayer.Play start(String part, double x, double y, double angle, long seed) {
        return phases.get(part).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by part), the part each block was given, what could not be loaded, the
    // wave's rig and its reach, what was read for the meshes.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String part) {
        return phases.get(part);
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public EffectRig getWaveRig() {
        return waveRig;
    }

    public double getRigReach() {
        return rigReach;
    }

    public String getRigReachBone() {
        return rigReachBone;
    }

    public List<String> getMeshLog() {
        return meshLog;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase phase : phases.values()) {
            count += phase.countPictures();
        }
        return count;
    }

    // The blocks of the file in no part (none expected: listed by the scenario).
    public List<ParticleFile.Emitter> ungiven() {
        List<ParticleFile.Emitter> left = new ArrayList<>();
        if (file != null) {
            for (ParticleFile.Emitter block : file.getBlocks()) {
                if (!given.containsKey(block)) {
                    left.add(block);
                }
            }
        }
        return left;
    }
}
