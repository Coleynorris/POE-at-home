package Exile;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Prismatic Burst's look, played from the game's own particle data (spec 107): prismatic_burst_particles.txt, exported
// by export_particles.py from the three files of metadata/effects/spells/elemental_burst/, one per element:
// T:miscanimated r7144 PrismaticBurstFire -> fire_burst.ao, r7146 PrismaticBurstCold -> cold_burst.ao, r7145
// PrismaticBurstLightning -> lightning_burst.ao. Each names one emitter file (league_ritual/charges_ritual/pets/
// <element>_explote.pet) at time 0 of its `animate` animation, on its bone group `cyl` (aux_mid, aux_cylw).
// One part per element: a block is given to the element whose effect file its `start` line names. The mesh emitters
// on the template spheres (each element's core, power shell, and lightning's bolts) are drawn as their sphere seen
// from the camera (spherePainter: a disc, its material's graph read where kept); the distortion emitters (caustics)
// are not played (Phase.add lists them). The lava splash is hidden under the ground plane (setHidesBelowGround).
//
// The rig: the three .ao files name the same skeleton (Art/particles/monster_particles/League_Ritual/charges_ritual/
// boom.ast, read by EffectRig from the copies kept beside the file). The sphere and cylinder emitters are born on their
// shape round the bone group's first bone (aux_mid), its radius the distance between the group's two bones, both at
// the emitters' start time (ParticlePlayer.Source.setShape; UNVERIFIED reading). The burst has no direction: the play
// is started with angle 0, which no played emitter uses (their shapes send them all round).
// Every number comes from the files, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
public final class PrismaticBurstArt {
    public static final String FOLDER = "poe/skills/prismatic_burst/";
    static final String PARTICLE_FILE = FOLDER + "prismatic_burst_particles.txt";
    // In the order of PrismaticBurst.Element: fire, cold, lightning.
    public static final String[] EFFECT_FILES = {"fire_burst.ao", "cold_burst.ao", "lightning_burst.ao"};
    public static final String[] PICKED_BY = {"T:miscanimated r7144 PrismaticBurstFire",
            "T:miscanimated r7146 PrismaticBurstCold", "T:miscanimated r7145 PrismaticBurstLightning"};

    private static PrismaticBurstArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for it), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    private final ParticlePlayer.Phase[] parts = new ParticlePlayer.Phase[EFFECT_FILES.length];
    // Each block of the file -> the parts it was given, with the start line that gave it, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> rigNotes = new ArrayList<>();
    // How each mesh emitter was read and drawn (spherePainter), or why not.
    private final List<String> meshNotes = new ArrayList<>();
    private double warmUpMillis;

    private PrismaticBurstArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        // The smoke's materials draw another picture than the file's texture (a noise their graphs only distort the
        // picture by): lava_splash_2X2.mat's own graph samples lava_splash_2X2_DXT1.dds, its red channel as colour and
        // alpha; smoke_2X2.mat's shared Smoke graph samples smoke_BC7.dds by default. Read from the copies kept here.
        player.setReadsGraphs(true);
        // The lava splash's gravity takes it under the ground plane: hidden there, as the game's ground hides it.
        player.setHidesBelowGround(true);
        EffectRig[] rigs = new EffectRig[parts.length];
        for (int p = 0; p < parts.length; p++) {
            parts[p] = player.newPhase();
            rigs[p] = new EffectRig(FOLDER, EFFECT_FILES[p]);
            rigNotes.addAll(rigs[p].getLog());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                int part = java.util.Arrays.asList(EFFECT_FILES).indexOf(effect);
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (part < 0) {
                    lines.add("not played: started by " + effect + ", none of the three files: " + line);
                    continue;
                }
                int before = parts[part].getSources().size();
                ParticlePlayer.MeshPainter painter = spherePainter(block);
                if (painter != null) {
                    parts[part].addMesh(block, EFFECT_FILES[part], block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT,
                            painter);
                } else {
                    parts[part].add(block, EFFECT_FILES[part], 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT,
                            null, block.number("locked_to_bone", 0) != 0);
                }
                boolean played = parts[part].getSources().size() > before;
                if (played) {
                    ParticlePlayer.Source source = parts[part].getSources().get(before);
                    placeOnRig(source, block, rigs[part], start.time());
                    if (painter != null) {
                        source.setStanding(true);
                        source.setAlphaInPicture(block.graphs().contains(FLIPBOOK_GRAPH));
                    }
                    // The file's single-shot pattern (a rate x an emitter_duration of 0.01 s under half a particle:
                    // the power shell, 1.15484/s) rounds to none; it is its file's one picture of that emitter, so it
                    // births one at its start, as Shield Crush's slash and Flamewood's ring (the same unverified rule).
                    double count = block.curve("rate", 0).mean()
                            * block.number("emitter_duration", block.number("emitter_duration_max", 1));
                    if (block.number("infinite", 0) == 0 && Math.floor(count + 0.5) == 0) {
                        source.setAtLeastOne(true);
                        meshNotes.add(String.format(Locale.ROOT, "%s: rate x emitter_duration = %.4f particles, "
                                + "rounds to none: one born at its start (setAtLeastOne)", block.label(), count));
                    }
                }
                lines.add((played ? EFFECT_FILES[part] : "not played in " + EFFECT_FILES[part] + " ("
                        + parts[part].getNotDrawn().get(block) + ")") + ": " + line);
            }
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // A sphere or cylinder emitter's shape from the rig: round the bone group's first bone, its radius the distance
    // to the second, where they stand at the emitter's start time.
    private void placeOnRig(ParticlePlayer.Source source, ParticleFile.Emitter block, EffectRig rig, double seconds) {
        String type = block.type();
        if (!type.startsWith("Sphere") && !type.equals("CylinderEmitter") && !type.equals("PointEmitter")) {
            return;
        }
        String[] bones = block.text("bone", "").trim().split("\\s+");
        if (!rig.isLoaded() || bones.length < 3 || !rig.has(bones[1]) || !rig.has(bones[2])) {
            rigNotes.add(block.label() + ": its bones not on the rig: born at the play's point");
            return;
        }
        double[] centre = rig.point(bones[1], seconds);
        double[] edge = rig.point(bones[2], seconds);
        double radius = Math.hypot(Math.hypot(edge[0] - centre[0], edge[1] - centre[1]), edge[2] - centre[2]);
        // The game's z points down: the centre is -z above the rig's root.
        double up = -centre[2];
        String name = type.equals("PointEmitter")
                ? String.format(Locale.ROOT, "PointEmitter at %s (%.2f, %.2f, %.2f), %.2f units up, at %.2f s",
                bones[1], centre[0], centre[1], centre[2], up, seconds)
                : String.format(Locale.ROOT, "%s round %s (%.2f, %.2f, %.2f), radius to %s (%.2f, %.2f, %.2f) "
                        + "= %.2f world units, centre %.2f units up, at %.2f s", type, bones[1], centre[0], centre[1],
                centre[2], bones[2], edge[0], edge[1], edge[2], radius, up, seconds);
        source.setShape(radius, up, name);
        rigNotes.add(block.label() + ": " + name);
    }

    // The shared graph of the lightning bolts' material (lightning2.mat), kept beside the file: a flip-book sampled
    // once over the particle's life, its frame the vertex alpha.
    static final String FLIPBOOK_GRAPH = "LuminanceFB_Once_AlphaSmoothStep";

    // The painter of a mesh emitter whose mesh is a sphere (the template spheres mid_sphere.fmt and
    // low_sphere_nDS.fmt, kept beside the file: bounding box +-99.05 units on all three axes), or null: a picture
    // emitter, a distortion emitter (caustics: it only bends the picture behind it), another mesh, or a material this
    // code does not read. A sphere seen from any side is a disc: its picture is the half facing the camera, the
    // texture laid round it by its own shape (the translation's texture coordinates do not read: tiny increasing
    // numbers, as Shield Crush's meshes), u round the axis, v from the pole down (UNVERIFIED reading).
    private ParticlePlayer.MeshPainter spherePainter(ParticleFile.Emitter block) {
        String meshPath = block.text("mesh", null);
        if (meshPath == null || block.unread().stream().anyMatch(u -> u.startsWith("distortion"))) {
            return null;
        }
        MeshPicture mesh = MeshPicture.load(FOLDER, meshPath);
        double[] box = GameMaterial.meshBox(FOLDER, meshPath);
        BufferedImage texture = picture(block.text("texture", "-"));
        if (mesh == null || box == null || texture == null) {
            meshNotes.add(block.label() + ": not drawn (its mesh " + meshPath + " or its picture not kept)");
            return null;
        }
        double radius = (box[1] - box[0]) / 2;
        double depth = (box[3] - box[2]) / 2;
        double height = (box[5] - box[4]) / 2;
        if (Math.abs(depth - radius) > radius / 100 || Math.abs(height - radius) > radius / 100) {
            meshNotes.add(block.label() + ": not drawn (" + mesh.describe() + ": not a sphere)");
            return null;
        }
        List<String> graphs = block.graphs();
        String own = graphs.isEmpty() ? null : graphs.get(0);
        Object ownGraph = own == null ? null : graphJson(own);
        if (graphs.contains(FLIPBOOK_GRAPH)) {
            return bolt(block, mesh, radius, texture);
        }
        if (ownGraph != null && ShieldCrushArt.node(ownGraph, "ConstantFloat3", 0) != null) {
            return core(block, mesh, radius, texture, own, ownGraph);
        }
        if (graphs.contains("RGBMult_Albedo_HDR") && block.tint() != null) {
            return power(block, mesh, radius, texture);
        }
        meshNotes.add(block.label() + ": not drawn (graphs " + graphs + " not read by this code)");
        return null;
    }

    // Where a pixel of the sphere's picture (x, y world units round its centre) falls on its texture, the sphere
    // seen from its side (its axis across the picture, as it stands before the camera; the particle's own turn then
    // turns it): u = the angle round the axis (0..1, the half facing the camera 0.25..0.75), v = the angle from the
    // top pole (0..1): the texture's wrap round a sphere. False outside the disc.
    private static boolean onSphere(double x, double y, double radius, double[] uv) {
        double r2 = (x * x + y * y) / (radius * radius);
        if (r2 > 1) {
            return false;
        }
        double toward = Math.sqrt(1 - r2);
        uv[0] = Math.atan2(x / radius, toward) / (2 * Math.PI) + 0.5;
        uv[1] = Math.acos(Math.max(-1, Math.min(1, y / radius))) / Math.PI;
        return true;
    }

    // The core (fire_core.mat, cold_core.mat, lightning_core.mat: each its own graph, kept as <element>_core.fxgraph):
    // its emissive light, EmissiveColor = SmoothStep(1 - Luminance(texture), ConstantFloat2 0) x ConstantFloat3 0 x
    // MultiplyConst3 1. Luminance read as the brightest channel (the player's reading of LuminanceAlpha); SmoothStep
    // as Shield Crush's (0 at its centre, 1 at centre + steepness). Its albedo (the texture x MultiplyConst3 0, which
    // the graph gives no value) is not drawn: the core shows as its light, drawn with the light's HDR gain (the
    // player's convention: the colour divided by its brightest channel, the blend multiplying it back). UNVERIFIED.
    private ParticlePlayer.MeshPainter core(ParticleFile.Emitter block, MeshPicture mesh, double radius,
                                            BufferedImage texture, String own, Object graph) {
        double[] colour = ShieldCrushArt.node(graph, "ConstantFloat3", 0);
        double[] boost = ShieldCrushArt.node(graph, "MultiplyConst3", 1);
        double[] step = ShieldCrushArt.node(graph, "ConstantFloat2", 0);
        if (colour == null || colour.length < 3 || boost == null || step == null || step.length < 2) {
            meshNotes.add(block.label() + ": not drawn (" + own + ".fxgraph's constants not read)");
            return null;
        }
        double brightest = Math.max(colour[0], Math.max(colour[1], colour[2]));
        double gain = brightest * boost[0];
        meshNotes.add(String.format(Locale.ROOT, "%s: the core, %s drawn as a sphere of radius %.2f units (%s); "
                        + "%s.fxgraph: light = SmoothStep(1 - luminance of %s, centre %.2f, steepness %.2f) x "
                        + "ConstantFloat3 (%.4f, %.4f, %.4f) x MultiplyConst3 %.1f (HDR gain %.1f); its albedo not drawn "
                        + "(no value in the graph); UNVERIFIED reading", block.label(), block.text("mesh", "-"), radius,
                mesh.describe(), own, block.text("texture", "-"), step[0], step[1], colour[0], colour[1], colour[2],
                boost[0], gain));
        return painter(mesh, gain, (u, v, x, y, share, sample) -> {
            double lum = Math.max(sample[0], Math.max(sample[1], sample[2]));
            double light = ShieldCrushArt.smooth(1 - lum, step) * sample[3];
            return MeshPicture.argb(colour[0] / brightest, colour[1] / brightest, colour[2] / brightest, light);
        }, radius, texture, null, 1, 1);
    }

    // The power shell (fire_power.mat, cold_power.mat, lightning_power.mat: shared graphs only): the texture x the
    // file's tint (RGBMult_Albedo_HDR), drawn with the tint's HDR gain; its see-through the texture's luminance
    // (Mask_AlbedoLuminance, read by its name; the brightest channel as above). Its scrolling, muddle, sphere mask,
    // grit and glow edge are not read. UNVERIFIED.
    private ParticlePlayer.MeshPainter power(ParticleFile.Emitter block, MeshPicture mesh, double radius,
                                             BufferedImage texture) {
        double[] tint = block.tint();
        double brightest = Math.max(tint[0], Math.max(tint[1], tint[2]));
        meshNotes.add(String.format(Locale.ROOT, "%s: the power shell, %s drawn as a sphere of radius %.2f units; "
                        + "%s x the file's tint (%.4f, %.4f, %.4f) (HDR gain %.1f), its see-through the texture's "
                        + "luminance (Mask_AlbedoLuminance); UNVERIFIED reading", block.label(), block.text("mesh", "-"),
                radius, block.text("texture", "-"), tint[0], tint[1], tint[2], brightest));
        return painter(mesh, brightest, (u, v, x, y, share, sample) -> {
            double lum = Math.max(sample[0], Math.max(sample[1], sample[2]));
            return MeshPicture.argb(sample[0] * tint[0] / brightest, sample[1] * tint[1] / brightest,
                    sample[2] * tint[2] / brightest, lum * sample[3]);
        }, radius, texture, null, 1, 1);
    }

    // The lightning bolts (lightning2.mat: LuminanceFB_Once_AlphaSmoothStep, kept beside the file): the texture a
    // flip-book of `2.Flipbook_Frames` (6 x 6) frames sampled once (SampleFlipbookOnce2), its frame the vertex alpha
    // (the file's alpha curve, 0 at birth to 1 at death, so it is not an opacity: Source.setAlphaInPicture), its
    // colour the frame x the vertex colour (the file's colour curve), drawn with that curve's HDR gain. Its
    // see-through: SmoothStep(Luminance, One, FitRange(vertex alpha, 0..1 -> AlphaSS_Min 1 .. AlphaSS_Max -1)), read
    // as a dissolve: a pixel shows while its luminance is above the vertex alpha (UNVERIFIED), so the bolt thins out
    // as it ages. HDR: the graph's colour is not tone-mapped here beyond the player's gain.
    private ParticlePlayer.MeshPainter bolt(ParticleFile.Emitter block, MeshPicture mesh, double radius,
                                            BufferedImage texture) {
        double[] frames = ShieldCrushArt.node(graphJson(FLIPBOOK_GRAPH), "ConstantFloat2", 0);
        ParticleFile.Curve colour = block.curve("colour");
        ParticleFile.Curve alpha = block.curve("alpha");
        if (frames == null || frames.length < 2 || colour == null || alpha == null) {
            meshNotes.add(block.label() + ": not drawn (" + FLIPBOOK_GRAPH + ".fxgraph's frames or the file's curves "
                    + "not read)");
            return null;
        }
        int columns = (int) frames[0];
        int rows = (int) frames[1];
        double brightest = 0;
        for (int c = 0; c < 3; c++) {
            brightest = Math.max(brightest, colour.largest(c));
        }
        double gain = brightest;
        meshNotes.add(String.format(Locale.ROOT, "%s: the lightning bolts, %s drawn as a sphere of radius %.2f "
                        + "units; %s a flip-book of %d x %d frames (%s.fxgraph 2.Flipbook_Frames), the frame the file's "
                        + "alpha curve (0 -> 1 over the life), the colour the file's colour curve (HDR gain %.1f), a pixel "
                        + "shown while its luminance is above the alpha curve; UNVERIFIED reading", block.label(),
                block.text("mesh", "-"), radius, block.text("texture", "-"), columns, rows, FLIPBOOK_GRAPH, gain));
        return painter(mesh, gain, (u, v, x, y, share, sample) -> {
            double lum = Math.max(sample[0], Math.max(sample[1], sample[2]));
            double vertexAlpha = alpha.at(share);
            if (lum <= vertexAlpha) {
                return 0;
            }
            return MeshPicture.argb(sample[0] * colour.at(share, 0) / gain, sample[1] * colour.at(share, 1) / gain,
                    sample[2] * colour.at(share, 2) / gain, lum);
        }, radius, texture, alpha, columns, rows);
    }

    // A pixel's colour from the texture's sample there.
    private interface SphereShader {
        int argb(double u, double v, double x, double y, double share, double[] sample);
    }

    // A MeshPainter painting the sphere's picture with `shader`: the texture sampled at the pixel's place on the
    // sphere (wrapped); a flip-book's frame (`columns` x `rows`) chosen by the alpha curve when `flipbook`.
    private ParticlePlayer.MeshPainter painter(MeshPicture mesh, double gain, SphereShader shader, double radius,
                                               BufferedImage texture, ParticleFile.Curve frameCurve, int columns,
                                               int rows) {
        boolean flipbook = frameCurve != null;
        return new ParticlePlayer.MeshPainter() {
            @Override
            public BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                double[] uv = new double[2];
                double[] sample = new double[4];
                int frame = 0;
                if (flipbook) {
                    // SampleFlipbookOnce2: the frame the vertex alpha's share of all frames, the last one held.
                    double at = MeshPicture.clamp(frameCurve.at(share));
                    frame = Math.min(columns * rows - 1, (int) Math.floor(at * columns * rows));
                }
                int column = frame % columns;
                int row = frame / columns;
                return mesh.paint(pxPerUnit, (u0, v0, x, y) -> {
                    if (!onSphere(x, y, radius, uv)) {
                        return 0;
                    }
                    double u = flipbook ? (column + uv[0]) / columns : uv[0];
                    double v = flipbook ? (row + uv[1]) / rows : uv[1];
                    MeshPicture.sample(texture, u, v, true, sample);
                    return shader.argb(uv[0], uv[1], x, y, share, sample);
                }, origin);
            }

            @Override
            public double gain() {
                return gain;
            }

            @Override
            public boolean onGround() {
                return false;
            }
        };
    }

    // A graph kept beside the file (<name>.fxgraph, lower case), parsed; null when not kept.
    private static Object graphJson(String name) {
        String text = GameMaterial.readText(FOLDER + name.toLowerCase(Locale.ROOT) + ".fxgraph");
        return text == null || !text.contains("\"nodes\"") ? null : GameMaterial.Json.parse(text);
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

    // Plays each part once at loading, headless, on an off-screen picture of the screen's size: the first draw of
    // its pictures and blends would otherwise land in the frame of the first burst.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (ParticlePlayer.Phase part : parts) {
                if (part.getSources().isEmpty()) {
                    continue;
                }
                ParticlePlayer.Play play = part.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                        0, 1);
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

    // Updates a warm-up play runs at most (the other arts' value).
    private static final int WARM_UP_LIMIT = 120;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static PrismaticBurstArt get() {
        if (loaded == null) {
            loaded = new PrismaticBurstArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether an element's part plays (the file read, a drawn emitter in it, the effect not off).
    public boolean plays(PrismaticBurst.Element element) {
        ParticlePlayer.Phase part = parts[element.ordinal()];
        return shown && part != null && !part.getSources().isEmpty();
    }

    // The element's burst at (x, y): the monster's feet.
    public ParticlePlayer.Play start(PrismaticBurst.Element element, double x, double y, long seed) {
        return parts[element.ordinal()].play(x, y, 0, seed);
    }

    // Test hooks: the file, the parts, the parts each block was given, the rig's notes, what could not be loaded,
    // the warm-up time.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPart(PrismaticBurst.Element element) {
        return parts[element.ordinal()];
    }

    public Map<ParticleFile.Emitter, List<String>> getGiven() {
        return given;
    }

    public List<String> getRigNotes() {
        return rigNotes;
    }

    public List<String> getMeshNotes() {
        return meshNotes;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase part : parts) {
            count += part == null ? 0 : part.countPictures();
        }
        return count;
    }
}
