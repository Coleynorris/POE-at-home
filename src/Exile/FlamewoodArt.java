package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Flamewood Support's Avenging Flame (the game's Infernal Bolt), played from the game's own particle data
// (spec 097): flamewood_particles.txt, exported by export_particles.py from the four effect files of T:miscanimated
// r7204 to r7207 (metadata/effects/spells/monsters_effects/totems/flamewood/), read by ParticleFile and played live
// by the one ParticlePlayer. Which effect file starts a block (its `start` line) says when it plays:
// - the surge, surge_cast.ao (r7204 InfernalBoltSurge, its `cast` animation): at the totem's feet, on the update
//   the bolt is triggered;
// - the flight, fire_mortar.ao (r7206 InfernalBoltProjectile, its `fire_mortar_up` and `fire_mortar_down`
//   animations): riding on the bolt along the build's arc (SkillEffects.AvengingFlame), from the trigger to the
//   landing;
// - the impact, fire_mortar_impact.ao (r7207 InfernalBoltImpact): at the landing point, on the update it lands;
// - the aura, fire_aura.ao (r7205 InfernalBoltAura): its one flat emitter is a ring 205.92 units across (165 px, near
//   the bolt's 113 px radius) lying on the ground, so it is read as the fiery ring on the ground where the bolt
//   fell (reference F9): one round of its file (emitter_duration 1 s, one loop of its `idle_active` view of the
//   rig's `idle`, 1000 ms in rig.amd) at the landing point, started with the impact. Where the game plays it is
//   not in the files (reference F10: unverified); a ring kept on the totem the whole time it stands was the other
//   reading (attempt 1), and the surge already marks the totem as it fires.
// The bolt's own body is fire_mortar.ao's skinned mesh (fire_mortar.sm), which the player cannot draw; nothing else
// shows the bolt's body in flight, so it keeps a plain stand-in (spec scope 3): the projectile file's own flame
// (cast.pet #0, started by fire_mortar.ao's `fire_mortar_up`: the first camera-facing emitter of the flight) drawn
// at the bolt's head as it is born (its texture, alpha and colour at age 0), at the body's own size (fire_mortar.sm's
// bounding box, its translation kept beside the file: drawHead).
// The impact's ground ring (impact_mid.pet #0, the mesh ring3_nDS) is drawn flat as a ring from its mesh's own radii
// and its material's colour (ringPainter); the other meshes are not played.
// Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT. A block whose file gives no tint takes its material's colour from its
// Vibrance_Albedo_PreLight graph (the .mat kept beside the file): Hue x RGB Channel Boost as the tint and Intensity
// as the gain (the graph multiplies them after its Vibrance node, whose own formula is not in the files:
// unverified). Mesh emitters, the Shimmer bend and the scorch decal (its picture is its lit material's own texture,
// not the file's) are listed as not played with the reason. The pictures are drawn once at loading (warmUp()) so
// the first bolt costs no frame.
public final class FlamewoodArt {
    public static final String FOLDER = "poe/skills/flamewood/";
    static final String PARTICLE_FILE = FOLDER + "flamewood_particles.txt";
    public static final String SURGE_FILE = "surge_cast.ao";
    public static final String FLIGHT_FILE = "fire_mortar.ao";
    public static final String IMPACT_FILE = "fire_mortar_impact.ao";
    public static final String AURA_FILE = "fire_aura.ao";
    public static final String SURGE = "surge";
    public static final String FLIGHT = "flight";
    public static final String IMPACT = "impact";
    public static final String AURA = "aura";
    // Effect file -> the moment it plays.
    private static final Map<String, String> MOMENTS = Map.of(SURGE_FILE, SURGE, FLIGHT_FILE, FLIGHT, IMPACT_FILE,
            IMPACT, AURA_FILE, AURA);
    private static final String VIBRANCE = "Vibrance_Albedo_PreLight";

    private static FlamewoodArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for the bolt), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    // Moment -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the moment it was given and why (its start line), or why it is not played.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    // Each played block -> how its colour was read.
    private final Map<ParticleFile.Emitter, String> colours = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    // The flight's source drawn as the bolt's body at its head (drawHead).
    private ParticlePlayer.Source head;
    // The played blocks whose first particle is born on their start update (setAtLeastOne).
    private final List<ParticleFile.Emitter> firstAtStart = new ArrayList<>();
    // How the impact's ground ring was read (ringPainter).
    private String ringLog = "no ring block";
    // The bolt's body across (world units; 0: not read): fire_mortar.sm's bounding box, and how it was read.
    private double bodyUnits;
    private String bodyLog = "not read";
    // The aura's loop length (s; 0 when not read: it plays one round only) and how it was read.
    private double auraLoopSeconds;
    private String auraLoopLog = "not read";

    private FlamewoodArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        for (String moment : List.of(SURGE, FLIGHT, IMPACT, AURA)) {
            phases.put(moment, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String moment = MOMENTS.get(effect);
            StringBuilder line = new StringBuilder();
            for (ParticleFile.Start s : block.starts()) {
                line.append(line.length() == 0 ? "" : ", ").append("`start ").append(s.time()).append(' ')
                        .append(s.animation()).append(' ').append(s.boneGroup()).append(' ').append(s.file())
                        .append('`');
            }
            if (moment == null) {
                given.put(block, "not played: started by " + effect + ", none of the four files: " + line);
                continue;
            }
            ParticlePlayer.Phase phase = phases.get(moment);
            ParticlePlayer.MeshPainter painter = ringPainter(block);
            if (painter != null) {
                int was = phase.getSources().size();
                phase.addMesh(block, moment, 1, ParticlePlayer.PX_PER_WORLD_UNIT, painter);
                if (phase.getSources().size() > was) {
                    // Its rate x emitter_duration (10/s x 0.01 s) adds to 0.1 ring, which the player's rounding
                    // gives none: the ring is its file's one picture, born at its start (as Shield Crush's slash).
                    phase.getSources().get(was).setAtLeastOne(true);
                    firstAtStart.add(block);
                    given.put(block, moment + ": " + line + " (" + effect + " plays " + where(moment) + "; its mesh "
                            + "drawn flat as a ring: " + ringLog + ")");
                    continue;
                }
            }
            String notPicture = notPicture(block);
            if (notPicture != null) {
                phase.leaveOut(block, notPicture);
                given.put(block, "not played (" + moment + "): " + notPicture + "; " + line);
                continue;
            }
            int before = phase.getSources().size();
            double[] tint = null;
            double gain = block.gain();
            GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
            double[] hue = material == null ? null : material.value(VIBRANCE, "- Hue");
            double[] boost = material == null ? null : material.value(VIBRANCE, "- RGB Channel Boost");
            double[] intensity = material == null ? null : material.value(VIBRANCE, "- Intensity");
            if (block.tint() != null) {
                colours.put(block, String.format(Locale.ROOT, "the file's tint %s x gain %.3f",
                        java.util.Arrays.toString(block.tint()), gain));
            } else if (hue != null && hue.length == 3 && boost != null && boost.length == 3 && intensity != null) {
                tint = new double[]{hue[0] * boost[0], hue[1] * boost[1], hue[2] * boost[2]};
                gain *= intensity[0];
                colours.put(block, String.format(Locale.ROOT, "%s %s: Hue %s x RGB Channel Boost %s = %.3f %.3f %.3f, "
                                + "x Intensity %.1f (unverified reading)", GameMaterial.fileName(block.text("material", "-")),
                        VIBRANCE, java.util.Arrays.toString(hue), java.util.Arrays.toString(boost), tint[0], tint[1],
                        tint[2], intensity[0]));
            } else {
                colours.put(block, "no tint in the file and no " + VIBRANCE + " colour in its material: white");
            }
            // `locked_to_bone 1` would carry its particles with the bolt; every block here says 0, so they stay
            // where they were born (the trails follow the bolt as trails do).
            boolean follow = block.number("locked_to_bone", 0) != 0;
            phase.add(block, moment, 0, gain, ParticlePlayer.PX_PER_WORLD_UNIT, null, follow, tint);
            if (phase.getSources().size() == before) {
                given.put(block, "not played (" + moment + "): " + phase.getNotDrawn().get(block) + "; " + line);
                continue;
            }
            ParticlePlayer.Source source = phase.getSources().get(before);
            double perUpdate = block.curve("rate", 0).at(0) * ParticlePlayer.SECONDS_PER_UPDATE;
            if (!source.isTrail() && block.number("infinite", 0) == 0 && perUpdate < 0.5) {
                // Its rate gives less than half a particle an update (the aura ring: 2.65 a second, the first due
                // 0.19 s in): the first of its particles is born on its start update, so the ring shows on the
                // update the bolt lands; the count over its emitter_duration stays the file's (the player counts
                // the ones born). Unverified: the game's rule for an emitter's first particle is not read.
                source.setAtLeastOne(true);
                firstAtStart.add(block);
            }
            given.put(block, moment + ": " + line + " (" + effect + " plays " + where(moment) + ")");
        }
        missing.putAll(player.getMissingTextures());
        for (ParticlePlayer.Source source : phases.get(FLIGHT).getSources()) {
            if (head == null && !source.isTrail() && !source.isFlat()) {
                head = source;
            }
        }
        readAuraLoop();
        readBody();
        warmUp();
    }

    // The bolt's body across: fire_mortar.ao's SkinMesh fire_mortar.sm (its poe_data_tools translation kept beside
    // the file), whose bounding box gives its size; the wider of its two ground axes.
    private void readBody() {
        String text = GameMaterial.readText(FOLDER + BODY_FILE);
        Object json = text == null ? null : GameMaterial.Json.parse(text);
        if (json instanceof Map<?, ?> map) {
            List<Object> box = GameMaterial.list(map.get("bbox"));
            if (box.size() == 6) {
                double x = (Double) box.get(3) - (Double) box.get(0);
                double y = (Double) box.get(4) - (Double) box.get(1);
                double z = (Double) box.get(5) - (Double) box.get(2);
                bodyUnits = Math.max(x, y);
                bodyLog = String.format(Locale.ROOT, "fire_mortar.sm (fire_mortar.ao's SkinMesh) bbox %s: %.1f x %.1f "
                        + "x %.1f units; the body %.1f units across = %.1f px", box, x, y, z, bodyUnits,
                        bodyUnits * ParticlePlayer.PX_PER_WORLD_UNIT);
                return;
            }
        }
        bodyLog = "not read: " + BODY_FILE + " not kept; the head is drawn at its flame's birth size";
    }

    private static final String BODY_FILE = "fire_mortar.sm.json";

    // The bolt's body stood in for at a flight play's head (see the class comment), when the effect is shown: the
    // flame picture at the body's size (fire_mortar.sm's bounding box).
    public void drawHead(Engine.Canvas canvas, ParticlePlayer.Play flight) {
        if (shown && head != null) {
            flight.drawStill(canvas, head, bodyUnits);
        }
    }

    public String getBodyLog() {
        return bodyLog;
    }

    public String getRingLog() {
        return ringLog;
    }

    // The flight's source drawn as the bolt's body (null: none).
    public ParticlePlayer.Source getHead() {
        return head;
    }

    // Test hook: the blocks born at their start (setAtLeastOne).
    public List<ParticleFile.Emitter> getFirstAtStart() {
        return firstAtStart;
    }

    private static String where(String moment) {
        return switch (moment) {
            case SURGE -> "at the totem's feet on the update the bolt is triggered";
            case FLIGHT -> "riding on the bolt from the trigger to the landing";
            case IMPACT -> "at the landing point on the update the bolt lands";
            default -> "on the ground at the landing point, one round (one loop of its idle_active animation), "
                    + "started with the impact";
        };
    }

    // The painter of the impact's ground ring (impact_mid.pet #0: the mesh ring3_nDS, shockwave.mat's
    // influence_ringwave graph, face XYLock: lying on the ground), or null for any other block or when its mesh or
    // material is not kept. Read: the mesh's own inner and outer radius in its flat plane (its vertices), a band
    // between them faded across its width (a half sine, as Shield Crush's slash is read), coloured by the
    // material's Vibrance Hue x RGB Channel Boost. Not read: influence_ringwave's own textures and nodes (the ring's
    // pattern, its scrolling grit) and the Intensity, which on a plain band would turn it white. Its growth (size
    // curve) and fade (the colour's alpha) are the file's, drawn by the player. Unverified reading.
    private ParticlePlayer.MeshPainter ringPainter(ParticleFile.Emitter block) {
        if (block.text("mesh", null) == null || !block.graphs().contains("influence_ringwave")) {
            return null;
        }
        MeshPicture mesh = MeshPicture.load(FOLDER, block.text("mesh", null));
        GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
        double[] hue = material == null ? null : material.value(VIBRANCE, "- Hue");
        double[] boost = material == null ? null : material.value(VIBRANCE, "- RGB Channel Boost");
        if (mesh == null || hue == null || hue.length != 3 || boost == null || boost.length != 3) {
            ringLog = "not drawn: its mesh or material is not kept";
            return null;
        }
        double[] range = mesh.flatRadialRange();
        double near = range[0];
        double far = range[1];
        double[] tint = {hue[0] * boost[0], hue[1] * boost[1], hue[2] * boost[2]};
        double top = Math.max(tint[0], Math.max(tint[1], tint[2]));
        double[] colour = {tint[0] / top, tint[1] / top, tint[2] / top};
        ringLog = String.format(Locale.ROOT, "%s; its flat plane (axes %d and %d) %.3f..%.3f units round its origin, "
                        + "x the file's size %.2f at its largest = %.1f..%.1f units = %.1f..%.1f px; colour %s Hue %s x "
                        + "Boost %s = %.3f %.3f %.3f (drawn as %.3f %.3f %.3f x gain %.2f; Intensity not applied); a "
                        + "half-sine band across it (UNVERIFIED reading of influence_ringwave)", mesh.describe(),
                (int) range[2], (int) range[3], near, far, block.curve("size", 0).largest(0),
                near * block.curve("size", 0).largest(0), far * block.curve("size", 0).largest(0),
                near * block.curve("size", 0).largest(0) * ParticlePlayer.PX_PER_WORLD_UNIT,
                far * block.curve("size", 0).largest(0) * ParticlePlayer.PX_PER_WORLD_UNIT,
                GameMaterial.fileName(block.text("material", "-")), java.util.Arrays.toString(hue),
                java.util.Arrays.toString(boost), tint[0], tint[1], tint[2], colour[0], colour[1], colour[2], top);
        colours.put(block, String.format(Locale.ROOT, "%s %s: Hue x RGB Channel Boost = %.3f %.3f %.3f (Intensity "
                + "not applied: see the ring's line)", GameMaterial.fileName(block.text("material", "-")), VIBRANCE,
                tint[0], tint[1], tint[2]));
        return new ParticlePlayer.MeshPainter() {
            @Override
            public java.awt.image.BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                int half = (int) Math.ceil(far * pxPerUnit) + 1;
                java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(2 * half, 2 * half,
                        java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 2 * half; y++) {
                    for (int x = 0; x < 2 * half; x++) {
                        double r = Math.hypot(x + 0.5 - half, y + 0.5 - half) / pxPerUnit;
                        double across = (r - near) / (far - near);
                        if (across > 0 && across < 1) {
                            picture.setRGB(x, y, MeshPicture.argb(colour[0], colour[1], colour[2],
                                    Math.sin(Math.PI * across)));
                        }
                    }
                }
                origin[0] = half;
                origin[1] = half;
                return picture;
            }

            @Override
            public double gain() {
                return top;
            }

            @Override
            public boolean onGround() {
                return true;
            }
        };
    }

    // Why a block that the file gives as a flat picture is not one, or null when it is:
    // - its material bends the screen through the Shimmer graph (a heat haze, as Leap Slam's and Shield Charge's
    //   Shimmer blocks): its texture is the bend's input, not a colour;
    // - its material is a lit model material (DielectricSpecGloss) whose colour is its own albedo picture, not the
    //   file's texture (decal.mat: the scorch nova_scorch, which the exporter does not dump; the file's
    //   noise_perlin03 is only its noise), coloured near black (Col_RGB_Mult) and lit by its AO_Glow emissive, which
    //   the player does not draw: drawn as the file's texture it would be a dark noise square.
    static String notPicture(ParticleFile.Emitter block) {
        if (!block.unread().isEmpty()) {
            // A mesh or distortion emitter: Phase.add keeps the file's own reason.
            return null;
        }
        if (block.graphs().contains("Shimmer")) {
            return "a bend of the picture behind it (its material's Shimmer graph), not a colour; texture "
                    + block.text("texture_game", "-") + " is the bend's input";
        }
        GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
        String albedo = material == null ? null : material.picture("DielectricSpecGloss", "AlbedoTransparency_TEX");
        if (albedo != null && !albedo.equals(block.text("texture", "-"))) {
            double[] mult = material.value("Col_RGB_Mult", "Col_RGB_Mult");
            double[] glow = material.value("AO_Glow", "01. Glow Color");
            return "its material " + material.getName() + " is a lit model material (DielectricSpecGloss) whose "
                    + "colour is its own picture " + albedo + " (not exported), not the file's texture "
                    + block.text("texture", "-") + "; coloured x " + java.util.Arrays.toString(mult)
                    + " (Col_RGB_Mult) and lit by its AO_Glow emissive " + java.util.Arrays.toString(glow)
                    + ", which the player does not draw: drawn as the file's texture it would be a dark noise square";
        }
        return null;
    }

    // The aura's loop: fire_aura.ao's default animation (`idle_active`) is a `view_name` of the rig's group named
    // by the `view_of` before it (`idle`); that group's animation_time in rig.amd.json (both kept beside the file,
    // poe_data_tools translations) is one round. Only a group whose animation_type is `loop` repeats.
    private void readAuraLoop() {
        String aoText = GameMaterial.readText(FOLDER + AURA_FILE + ".json");
        String amdText = GameMaterial.readText(FOLDER + "rig.amd.json");
        if (aoText == null || amdText == null) {
            auraLoopLog = "not read: " + AURA_FILE + ".json or rig.amd.json not kept; the aura plays one round";
            return;
        }
        List<String[]> entries = new ArrayList<>();
        collect(GameMaterial.Json.parse(aoText), entries);
        String viewOf = null;
        String defaultAnimation = null;
        Map<String, String> views = new LinkedHashMap<>();
        for (String[] entry : entries) {
            switch (entry[0]) {
                case "view_of" -> viewOf = entry[1];
                case "view_name" -> views.put(entry[1], viewOf);
                case "default_animation" -> defaultAnimation = entry[1];
                default -> {
                }
            }
        }
        String group = defaultAnimation == null ? null : views.getOrDefault(defaultAnimation, defaultAnimation);
        Object amd = GameMaterial.Json.parse(amdText);
        if (group != null && amd instanceof Map<?, ?> map) {
            for (Object g : GameMaterial.list(map.get("groups"))) {
                Map<String, Object> entry = GameMaterial.cast((Map<?, ?>) g);
                if (group.equals(entry.get("name")) && entry.get("animation_time") instanceof Double ms) {
                    boolean loops = "loop".equals(entry.get("animation_type"));
                    auraLoopSeconds = loops ? ms / 1000 : 0;
                    auraLoopLog = String.format(Locale.ROOT, "%s default_animation `%s` = view of rig group `%s`; "
                                    + "rig.amd (Art/Microtransactions/template/rig.amd) `%s`: animation_type %s, "
                                    + "animation_time %.0f ms -> %s", AURA_FILE, defaultAnimation, group, group,
                            entry.get("animation_type"), ms, loops ? "a round every " + ms / 1000 + " s"
                                    : "not a loop: one round");
                    return;
                }
            }
        }
        auraLoopLog = "not read: default animation " + defaultAnimation + " / group " + group
                + " not found in rig.amd.json; the aura plays one round";
    }

    // Every key / value entry of an effect file's JSON, in order.
    private static void collect(Object json, List<String[]> out) {
        if (json instanceof Map<?, ?> map) {
            if (map.get("key") instanceof String key && map.get("value") instanceof String value) {
                out.add(new String[]{key, value});
            }
            for (Object child : map.values()) {
                collect(child, out);
            }
        } else if (json instanceof List<?> list) {
            for (Object child : list) {
                collect(child, out);
            }
        }
    }

    // Plays each moment once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first bolt. Changes nothing that is shown.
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
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                        0, 1);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    if (update == WARM_UP_FLIGHT) {
                        play.stop();
                    }
                    play.moveTo(Engine.Config.GAME_WIDTH / 2.0 + update, Engine.Config.GAME_HEIGHT / 2.0);
                    play.update();
                    play.draw(canvas, true);
                    play.draw(canvas, false);
                    if (phase == phases.get(FLIGHT) && head != null) {
                        play.drawStill(canvas, head, bodyUnits);
                    }
                }
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most, and when its emitters are stopped (a moving flight emits until then).
    private static final int WARM_UP_LIMIT = 240;
    private static final int WARM_UP_FLIGHT = 30;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static FlamewoodArt get() {
        if (loaded == null) {
            loaded = new FlamewoodArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a moment plays (the file read, its pictures loaded, a drawn emitter, the effect not off).
    public boolean plays(String moment) {
        ParticlePlayer.Phase phase = phases.get(moment);
        return shown && phase != null && !phase.getSources().isEmpty();
    }

    // A play of a moment at (x, y), aimed at `angle` (the bolt's way on the ground).
    public ParticlePlayer.Play start(String moment, double x, double y, double angle, long seed) {
        return phases.get(moment).play(x, y, angle, seed);
    }

    // The aura's loop length (s; 0: one round only), and how it was read.
    public double getAuraLoopSeconds() {
        return auraLoopSeconds;
    }

    public String getAuraLoopLog() {
        return auraLoopLog;
    }

    // Test hooks: the file, the phases (by moment), the part each block was given, how each played block's colour
    // was read, what could not be loaded, the pictures held.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String moment) {
        return phases.get(moment);
    }

    public Map<String, ParticlePlayer.Phase> getPhases() {
        return phases;
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public Map<ParticleFile.Emitter, String> getColours() {
        return colours;
    }

    public Map<String, String> getMissing() {
        return missing;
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
