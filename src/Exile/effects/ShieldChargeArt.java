package Exile.effects;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Shield Charge's look, played from the game's own particle data (spec 091): shieldcharge_particles.txt, exported by
// export_particles.py from the five effect files of metadata/effects/spells/shield_charge_003/ (no table names
// Shield Charge's effect; the folder is the newest of three generations, unverified), read by ParticleFile and played
// live by the one ParticlePlayer.
// The charge has two parts an emitter can be given, decided by the effect file its `start` line names (spec 091,
// scope 3): the dash (shield_charge.ao, started with the charge, and kickup.ao, the dust at the feet), which follows
// the player's feet from the charge's first update to its last (ZoneScene.startCharge, updateCharge), and the end
// (shield_impact.ao, impact_aoe.ao, circle_aoe.ao), at the player's final place when the charge ends with its slam
// (ZoneScene.finishCharge). Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the
// file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
// The dome (spec 127): the five shockwave.mat mesh emitters on shieldbarrier.fmt (shield_charge_start.pet #0 and #1,
// shield_charge.pet #0, #2 and #3) are drawn as their mesh seen from its side, its top forward (MeshPicture, from the
// kept translation shieldbarrier.fmt.json; shockwave()), standing round the body over the creatures, riding with the
// feet, born on the first bone of their `bone` line (aux_midcircle) on the effect's own rig (shield_charge.ao's
// shieldbarrier.ast, kept beside the file: EffectRig), lengthened along the charge by their `stretch` from their
// front edge, and cut (DASH_MESH_FADE_SECONDS) once the dash ends. shield_charge.pet #1 (shimmer.mat) bends the picture behind it and
// stays not drawn. Other mesh and distortion emitters are listed as not drawn (Phase.add, the file's `unread`
// reason); so are the two trails (trailReason()). The pictures are drawn once at loading (warmUp()) so their first use
// costs no frame.
public final class ShieldChargeArt extends ParticleArt {
    public static final String FOLDER = "poe/skills/shieldcharge/";
    public static final String PARTICLE_FILE = FOLDER + "shieldcharge_particles.txt";
    public static final String DASH = "dash";
    public static final String END = "end";
    // The effect files whose emitters play along the dash, and at its end.
    public static final List<String> DASH_FILES = List.of("shield_charge.ao", "kickup.ao");
    public static final List<String> END_FILES = List.of("shield_impact.ao", "impact_aoe.ao", "circle_aoe.ao");
    // The dome's material: its mesh emitters are drawn (shockwave()).
    public static final String DOME_MATERIAL = "shockwave.mat";
    // Spec 127 scope 4: one display scale per drawn dome emitter (its drawn size times this), set against the video's
    // dome and streaks (cmK_dLvMswc f012-f016; AC3). The domes at the file's size are already within a few percent
    // of the video's width (1). The streaks (shield_charge_start.pet #1, size 33.76, stretched up to 19.13 times),
    // a narrow shell seen from its side, reached 0.13 H behind the dome at the file's size, 1.74 H at 2.5; the
    // length grows with the scale from the bone ahead, so 3 reaches the video's 2.2 H.
    public static final double START_DOME_SCALE = 1.0;
    public static final double START_STREAK_SCALE = 3.0;
    public static final double DOME_SCALE = 1.0;
    public static final double WIDE_DOME_SCALE = 1.0;
    public static final double FAST_DOME_SCALE = 1.0;
    // The dash's mesh emitters fade out over this once the dash ends: 0, cut when it ends. The real dome still shows
    // on f016 and is gone on the impact frame f018 (cmK_dLvMswc, frames 0.1 s apart), where the end burst already
    // shows.
    public static final double DASH_MESH_FADE_SECONDS = 0;
    // The end part's lifetimes times this (the real end burst is gone within about 0.5 s: AC4).
    public static final double END_LIFE_SCALE = 0.6;
    // The end part drawn this many times the file's size (its sizes, speeds and gravity: the whole play scaled), set
    // against the video's end burst (f018; AC4).
    public static final double END_SCREEN_SCALE = 0.8;
    // Where the dome sits when the effect's rig cannot be read: this high above the feet (world units), hand-set.
    public static final double DOME_UP_WITHOUT_RIG = 81;

    private static ShieldChargeArt loaded;
    // Test hook: false switches the effect off (the old flash comes back), for a picture without it.
    private static boolean shown = true;

    // Part of the charge -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    // The dome's rig, and what was read for the dome's meshes (for the notes).
    private EffectRig domeRig;
    private final List<String> meshLog = new ArrayList<>();

    private ShieldChargeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        domeRig = new EffectRig(FOLDER, DASH_FILES.get(0));
        phases.put(DASH, player.newPhase());
        phases.put(END, player.newPhase());
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String part = DASH_FILES.contains(effect) ? DASH : END_FILES.contains(effect) ? END : null;
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (part == null) {
                given.put(block, "not played: started by " + effect + ", neither a dash nor an end file: " + line);
                continue;
            }
            given.put(block, part + ": " + line + " (" + effect + (part.equals(DASH)
                    ? " plays along the charge" : " plays where the charge ends") + ")");
            String trail = block.isTrail() ? trailReason(block) : null;
            ParticlePlayer.MeshPainter painter = part.equals(DASH) ? painter(block) : null;
            if (trail != null) {
                phases.get(part).leaveOut(block, trail);
            } else if (block.graphs().contains("Shimmer")) {
                phases.get(part).leaveOut(block, "mesh emitter " + block.text("mesh", "-") + " with "
                        + block.text("material", "-") + ": its Shimmer graph bends the picture behind it, not a colour");
            } else if (painter != null) {
                addDome(block, effect, painter);
            } else {
                // `locked_to_bone 1` would carry its particles with the player; every block here says 0, so the
                // dust stays where it was kicked up.
                boolean follow = block.number("locked_to_bone", 0) != 0;
                double scale = ParticlePlayer.PX_PER_WORLD_UNIT * (part.equals(END) ? END_SCREEN_SCALE : 1);
                phases.get(part).add(block, effect, 0, block.gain(), scale, null, follow);
            }
        }
        for (ParticlePlayer.Source source : phases.get(END).getSources()) {
            source.setLifeScale(END_LIFE_SCALE);
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // A dome emitter: riding with the feet, standing round the body, stretched from its front, scaled for the
    // screen, faded when the dash ends, born on its bone of the rig.
    private void addDome(ParticleFile.Emitter block, String effect, ParticlePlayer.MeshPainter painter) {
        ParticlePlayer.Source source = phases.get(DASH).addMesh(block, effect, block.gain(),
                ParticlePlayer.PX_PER_WORLD_UNIT, painter, true);
        if (source == null) {
            return;
        }
        source.setStanding(true);
        source.setMeshStretch(true);
        source.setMeshScale(domeScale(block.label()));
        source.setFadeOnStop(DASH_MESH_FADE_SECONDS);
        // Up to about 40 domes at once, each a soft light of up to 100,000 screen pixels: laid at half resolution
        // (qa_skill_charge_frame_time, spec 127 AC8).
        source.setHalfResolution(true);
        String[] words = block.text("bone", "").trim().split("\\s+");
        if (domeRig.isLoaded() && words.length >= 2 && domeRig.has(words[1])) {
            String bone = words[1];
            EffectRig rig = domeRig;
            source.setPath(seconds -> {
                double[] at = rig.point(bone, seconds);
                return new double[]{at[0], at[1]};
            }, words[0] + " / " + bone);
            // The rig's height is its -z (its bones stand at negative z: aux_mid at -106.5), read at the emitter's
            // start and kept (the bone's own keys move it along the ground, read by the path).
            double up = -domeRig.point(bone, block.startTime())[2];
            source.setShape(0, up, bone + " at " + Math.round(up) + " units up");
        } else {
            source.setShape(0, DOME_UP_WITHOUT_RIG, "hand-set " + DOME_UP_WITHOUT_RIG + " units up (no rig)");
        }
    }

    // The display scale of a dome emitter (scope 4), by its block's label.
    public static double domeScale(String label) {
        return switch (label) {
            case "shield_charge_start.pet #0" -> START_DOME_SCALE;
            case "shield_charge_start.pet #1" -> START_STREAK_SCALE;
            case "shield_charge.pet #0" -> DOME_SCALE;
            case "shield_charge.pet #2" -> WIDE_DOME_SCALE;
            case "shield_charge.pet #3" -> FAST_DOME_SCALE;
            default -> 1;
        };
    }

    // The painter of a dome mesh emitter (a shockwave.mat mesh), or null.
    private ParticlePlayer.MeshPainter painter(ParticleFile.Emitter block) {
        String meshPath = block.text("mesh", null);
        String materialPath = block.text("material", "-");
        if (meshPath == null || !GameMaterial.fileName(materialPath).equals(DOME_MATERIAL)) {
            return null;
        }
        MeshPicture mesh = MeshPicture.load(FOLDER, meshPath);
        GameMaterial material = GameMaterial.load(FOLDER, materialPath);
        if (mesh == null || material == null) {
            meshLog.add(block.label() + ": not drawn (mesh or material not kept)");
            return null;
        }
        return shockwave(block, mesh, material);
    }

    // shockwave.mat, read (unverified): its own graph (shockwave.fxgraph: SampleTexture x FromVertexColor ->
    // AlbedoColor) samples its texture (muddle_double, the material's texture) times the vertex colour (the file's
    // colour and alpha curves); the shared graphs read: LuminanceAlpha (the texture's brightness through a smooth step
    // of `Curve Center` / `Curve Steepness` is the see-through), HeightFade (a smooth step of the mesh's height over
    // `Height`, `Mask Center` / `Mask Steepness`: 0 at the dome's top, full at its rim), ScaleMoveUV's `UV_tiling`
    // (the texture laid twice round and twice out), Col_RGB_Mult (the tint 35 7.5 5) and DarkenTex_ByAlpha's
    // `Intensity`. The tint's hue is kept (divided by its brightest channel) and DarkenTex_ByAlpha's Intensity is its
    // gain: Java2D clips each channel, so the full HDR tint would add white, not the orange-red the game's tone mapping
    // shows. The translation's texture coordinates do not read (tiny increasing numbers), so the texture is laid by
    // the mesh's shape: round its axis z, and along it. The cap's axis lies along the dash, its top (z 0) forward:
    // the emitters turn with their way (`rotation_lock Velocity`) and are stretched along it (`stretch`), and the real
    // shell bulges ahead of the body and opens behind it (cmK_dLvMswc f012-f016). So it is painted from its side
    // (MeshPicture.paintSide), its top at the front edge. Not read: ScaleMoveUV's scrolling, UVOffset,
    // ScaleY_ByAlpha, MuddleTex (a distortion of the texture coordinates), ColorTransition_ByAlpha, the specular.
    private ParticlePlayer.MeshPainter shockwave(ParticleFile.Emitter block, MeshPicture mesh, GameMaterial material) {
        BufferedImage noise = picture(block.text("texture", "-"));
        double[] centre = material.value("LuminanceAlpha", "Curve Center");
        double[] steepness = material.value("LuminanceAlpha", "Curve Steepness");
        double[] height = material.value("HeightFade", "Height");
        double[] maskCentre = material.value("HeightFade", "Mask Center");
        double[] maskSteepness = material.value("HeightFade", "Mask Steepness");
        double[] tiling = material.value("ScaleMoveUV", "UV_tiling");
        double[] intensity = material.value("DarkenTex_ByAlpha", "Intensity");
        double[] tint = block.tint();
        if (noise == null || centre == null || steepness == null || height == null || maskCentre == null
                || maskSteepness == null || tiling == null || tiling.length < 2 || intensity == null || tint == null) {
            meshLog.add(block.label() + ": not drawn (a picture or a value of shockwave.mat not kept)");
            return null;
        }
        double top = Math.max(tint[0], Math.max(tint[1], tint[2]));
        double[] hue = {tint[0] / top, tint[1] / top, tint[2] / top};
        // The cap is part of a sphere: its rim radius `far` at its depth gives the sphere's radius (r^2 = d (2R - d)).
        double far = mesh.polarRange()[1];
        double depth = Math.max(1e-6, mesh.depth());
        double sphere = (far * far + depth * depth) / (2 * depth);
        double[] alphaStep = {centre[0], steepness[0]};
        double[] heightStep = {maskCentre[0], maskSteepness[0]};
        meshLog.add(String.format(Locale.ROOT, "%s: %s; graph values read (UNVERIFIED reading): LuminanceAlpha centre "
                        + "%.3f steepness %.3f, HeightFade height %.3f mask centre %.3f steepness %.3f, ScaleMoveUV tiling "
                        + "%.1f x %.1f, DarkenTex_ByAlpha intensity %.3f (the gain), tint %.1f %.1f %.1f -> hue %.3f %.3f "
                        + "%.3f, texture %s", block.label(), mesh.describe(), centre[0], steepness[0], height[0],
                maskCentre[0], maskSteepness[0], tiling[0], tiling[1], intensity[0], tint[0], tint[1], tint[2], hue[0],
                hue[1], hue[2], block.text("texture", "-")));
        return new ParticlePlayer.MeshPainter() {
            @Override
            public BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                double[] sample = new double[4];
                return mesh.paintSide(pxPerUnit, (u, v, x, y, z) -> {
                    double around = Math.atan2(x, y) / (2 * Math.PI) + 0.5;
                    double along = z / depth;
                    MeshPicture.sample(noise, around * tiling[0], along * tiling[1], true, sample);
                    double bright = Math.max(sample[0], Math.max(sample[1], sample[2]));
                    // Seen from above, the shell's face turned up to the eye is see-through and its edge, where the
                    // eye grazes it, solid: the part of its normal along the dropped axis y is |y| / R.
                    double edge = 1 - Math.min(1, Math.abs(y) / sphere);
                    double a = ShieldCrushArt.smooth(bright, alphaStep) * sample[3]
                            * ShieldCrushArt.smooth(z / height[0], heightStep) * edge;
                    return MeshPicture.argb(hue[0], hue[1], hue[2], a);
                }, origin);
            }

            @Override
            public double gain() {
                return intensity[0];
            }

            @Override
            public boolean onGround() {
                return false;
            }
        };
    }

    private static BufferedImage picture(String name) {
        return picture(FOLDER, name);
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends (and the drawing code's first runs) cost tens of milliseconds, which would
    // otherwise land in the frame the first charge starts or ends (spec 091 AC8). Changes nothing that is shown.
    private void warmUp() {
        warmUpOn(canvas -> {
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
        });
    }

    // Updates a warm-up play runs at most (a part lasts 89 at most: AC3).
    private static final int WARM_UP_LIMIT = 200;

    // Test hook: how long the warm-up took at loading.
    // Why a trail of the file is not played. shockwave.trl's two trails run through twelve bones of impact_aoe.ao's
    // `angle_aoe_02` animation (aux_trailpt1..6, 31..36), a sweep the rig moves in an arc; that rig's bones are not
    // exported, and a trail whose head stands still (the charge's end point) draws nothing. The second one is also a
    // bend of the picture (its material's Shimmer graph), not a colour.
    private static String trailReason(ParticleFile.Emitter block) {
        String bones = block.text("bone", "-");
        String why = "a trail through the bones of " + bones + " of the effect's rig (an arc the rig's animation "
                + "sweeps; the rig's bones are not exported, and a trail whose head stands still at the end point draws "
                + "nothing)";
        if (block.graphs().contains("Shimmer")) {
            why += "; its material " + block.text("material", "-") + " is also a bend of the picture behind it "
                    + "(Shimmer graph), not a colour";
        }
        return why;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static ShieldChargeArt get() {
        if (loaded == null) {
            loaded = new ShieldChargeArt();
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

    // Whether each part plays (the file read, its pictures loaded, the part has emitters, the effect not off).
    public boolean playsDash() {
        return shown && has(DASH);
    }

    public boolean playsEnd() {
        return shown && has(END);
    }

    public ParticlePlayer.Play start(String part, double x, double y, double angle, long seed) {
        return phases.get(part).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by part), the part each block was given, what could not be loaded.
    public ParticlePlayer.Phase getPhase(String part) {
        return phases.get(part);
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    // The dome's rig (EffectRig of shield_charge.ao), and what was read for the dome's meshes.
    public EffectRig getDomeRig() {
        return domeRig;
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
