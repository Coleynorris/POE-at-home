package Exile.effects;

import Engine.Canvas;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Molten Strike's look, played from the game's own particle data (spec 089): moltenstrike_particles.txt, exported
// by export_particles.py from the four effect files the tables name, read by ParticleFile and played live by the
// one ParticlePlayer. Which effect file starts a block (its `start` lines) says when it plays:
// - the hit, heavy_molten_strike_hit.ao (T:miscanimated r374 MoltenStrikeMeleeImpact): at the struck monster's
//   feet, toward the swing;
// - the flight, chunks.ao (T:projectiles r107 MoltenStrikeChunk): riding on each ball along its arc;
// - the landing, moltenchunk_impact.ao (T:miscanimated r375 MoltenStrikeProjectileImpact) for a ball at area
//   scale 1, or moltenimpact.ao (r376 MoltenStrikeProjectileImpactScaled) when the strike's area is larger
//   (which one the skill plays is unverified).
// Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT. Some materials are read from the game's own files kept beside the particle
// file (GameMaterial): the landing's ring draws the picture its shader graph names, recoloured by its LUT, and its
// flash, a mesh emitter on a flat octagon, plays as its flat picture; so both landings (r375 and r376) play. Distortion
// emitters, the volumetric ground mesh, a trail with no texture and the hit's ground mask (inputOnly) are listed by
// each phase as not drawn. The ball's own rock (the skinned mesh chunks.sm of chunks.ao) is drawn from its mesh and
// material (loadRock); its rig's 0.6 s flight ("contact" event) is not played: the ball keeps the game's arc and
// flight time.
public final class MoltenStrikeArt extends ParticleArt {
    public static final String FOLDER = "poe/skills/moltenstrike/";
    public static final String PARTICLE_FILE = FOLDER + "moltenstrike_particles.txt";
    public static final String HIT_FILE = "heavy_molten_strike_hit.ao";
    public static final String FLIGHT_FILE = "chunks.ao";
    public static final String LANDING_FILE = "moltenchunk_impact.ao";
    public static final String LANDING_SCALED_FILE = "moltenimpact.ao";
    // The landings drawn smaller than the file's world units give at PX_PER_WORLD_UNIT (whose scale is unverified):
    // real footage (spec 124, YouTube lmklxPbpfRw 4:17.1, still 255-258-0.1/f022) shows the two fire rings 170 and
    // 148 px across for a character about 120 px high, 1.32 heights; the file's ring drew 210 px across our 123 px
    // Marauder, 1.71 heights: 1.32 / 1.71 = 0.77. Only the landings' size on screen changes, not their times.
    public static final double LANDING_SCREEN_SCALE = 0.77;

    private static MoltenStrikeArt loaded;
    // Test hook: false switches the effect off (the old drawing comes back), for a picture without it.
    private static boolean shown = true;

    // Effect file name -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // The ball's rock (loadRock), drawn once; null when not read.
    private BufferedImage rock;
    private final List<String> rockLog = new ArrayList<>();
    private int rockWidth;
    private int rockHeight;
    private double[] rockSize;

    private MoltenStrikeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        for (String name : List.of(HIT_FILE, FLIGHT_FILE, LANDING_FILE, LANDING_SCALED_FILE)) {
            phases.put(name, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            List<String> added = new ArrayList<>();
            for (ParticleFile.Start start : block.starts()) {
                String name = start.file().substring(start.file().lastIndexOf('/') + 1);
                ParticlePlayer.Phase phase = phases.get(name);
                if (phase == null || added.contains(name)) {
                    continue;
                }
                added.add(name);
                String inputOnly = inputOnly(block);
                if (inputOnly != null) {
                    phase.leaveOut(block, inputOnly);
                    continue;
                }
                // `locked_to_bone 1`: its particles ride with the bone (the ball); 0: they stay where born.
                boolean follow = block.number("locked_to_bone", 0) != 0;
                double scale = ParticlePlayer.PX_PER_WORLD_UNIT
                        * (name.equals(LANDING_FILE) || name.equals(LANDING_SCALED_FILE) ? LANDING_SCREEN_SCALE : 1);
                phase.add(block, name, 0, block.gain(), scale, null, follow);
            }
        }
        missing.putAll(player.getMissingTextures());
        loadRock();
    }

    // The ball's rock: chunks.ao's skinned mesh (its `SkinMesh` `skin`, chunks.sm), whose mesh data (the .smd,
    // translated by poe_data_tools) gives the triangles and whose one material (Rockc.mat) gives the colour: its own
    // graph's base picture (Rock_colour) and its GlowCenter graph's glow (`color` x `intensity`, strongest where the
    // rock faces the camera: dot(normal, toward the camera) ^ `power`, as GlowCenter.fxgraph computes it). Drawn
    // once into a picture, unlit, as the camera sees it (the ground squashed by ParticlePlayer.FLAT), at
    // PX_PER_WORLD_UNIT. Not read: the rig's spin, and Rockc.fxgraph's own emissive (it reads the
    // NormalAoGloss texture through the mesh's texture coordinates, which the translation does not give).
    private void loadRock() {
        String aoText = GameMaterial.readText(FOLDER + FLIGHT_FILE + ".json");
        String skin = aoText == null ? null : findValue(GameMaterial.Json.parse(aoText), "skin");
        if (skin == null) {
            rockLog.add("not drawn: " + FLIGHT_FILE + ".json (the effect file's SkinMesh) not found");
            return;
        }
        String smText = GameMaterial.readText(FOLDER + GameMaterial.fileName(skin));
        java.util.regex.Matcher meshName = smText == null ? null
                : java.util.regex.Pattern.compile("SkinnedMeshData\\s+\"([^\"]+)\"").matcher(smText);
        java.util.regex.Matcher materialName = smText == null ? null
                : java.util.regex.Pattern.compile("Materials\\s+\\d+\\s+\"([^\"]+)\"").matcher(smText);
        if (meshName == null || !meshName.find() || !materialName.find()) {
            rockLog.add("not drawn: " + skin + " not found or not read");
            return;
        }
        String meshText = GameMaterial.readText(FOLDER + GameMaterial.fileName(meshName.group(1)) + ".json");
        GameMaterial material = GameMaterial.load(FOLDER, materialName.group(1));
        String base = material == null ? null : material.basePicture();
        double[] glow = material == null ? null : material.value("GlowCenter", "color");
        double[] intensity = material == null ? null : material.value("GlowCenter", "intensity");
        double[] power = material == null ? null : material.value("GlowCenter", "power");
        if (meshText == null || base == null || glow == null || intensity == null || power == null) {
            rockLog.add("not drawn: the mesh " + meshName.group(1) + " or the material " + materialName.group(1)
                    + " (its base picture and GlowCenter) not found");
            return;
        }
        BufferedImage colourPicture;
        try {
            colourPicture = Engine.ImageLoader.load(FOLDER + base);
        } catch (RuntimeException e) {
            rockLog.add("not drawn: " + base + " not loaded");
            return;
        }
        Map<String, Object> section = null;
        Object mesh = GameMaterial.Json.parse(meshText);
        if (mesh instanceof Map<?, ?> map && map.get("section") instanceof Map<?, ?> sections && !sections.isEmpty()) {
            section = GameMaterial.cast((Map<?, ?>) sections.values().iterator().next());
        }
        List<double[]> points = new ArrayList<>();
        List<Integer> corners = new ArrayList<>();
        if (section != null) {
            for (Object vertex : GameMaterial.list(section.get("vertex_buffer"))) {
                List<Object> pos = vertex instanceof Map<?, ?> v ? GameMaterial.list(v.get("pos")) : List.of();
                if (pos.size() == 3) {
                    points.add(new double[]{(Double) pos.get(0), (Double) pos.get(1), (Double) pos.get(2)});
                }
            }
            if (section.get("index_buffer") instanceof Map<?, ?> indexes && !indexes.isEmpty()) {
                for (Object index : GameMaterial.list(indexes.values().iterator().next())) {
                    corners.add(((Double) index).intValue());
                }
            }
        }
        if (points.isEmpty() || corners.size() < 3) {
            rockLog.add("not drawn: no triangles read from " + meshName.group(1));
            return;
        }
        boolean srgb = material.isSrgb("GlowCenter", "color");
        double[] glowLinear = new double[3];
        for (int c = 0; c < 3; c++) {
            glowLinear[c] = (srgb ? linear(glow[c]) : glow[c]) * intensity[0];
        }
        double[] albedo = meanLinear(colourPicture);
        rock = drawMesh(points, corners, albedo, glowLinear, power[0]);
        rockSize = new double[]{rockWidth, rockHeight};
        rockLog.add(String.format(java.util.Locale.ROOT, "drawn: %s (%s, %d vertices, %d triangles) with %s: base picture "
                        + "%s (mean colour %.3f %.3f %.3f linear), GlowCenter color %s (%s) x intensity %s, power %s; "
                        + "a picture %d x %d px at %.4f px per world unit",
                skin, meshName.group(1), points.size(), corners.size() / 3, materialName.group(1), base, albedo[0],
                albedo[1], albedo[2], java.util.Arrays.toString(glow), srgb ? "sRGB" : "linear", intensity[0], power[0],
                rock.getWidth(), rock.getHeight(), ParticlePlayer.PX_PER_WORLD_UNIT));
    }

    // The first value of `key` anywhere in an effect file's JSON (its structs' entries are key / value pairs).
    private static String findValue(Object json, String key) {
        if (json instanceof Map<?, ?> map) {
            if (key.equals(map.get("key")) && map.get("value") instanceof String value) {
                return value;
            }
            for (Object child : map.values()) {
                String found = findValue(child, key);
                if (found != null) {
                    return found;
                }
            }
        } else if (json instanceof List<?> list) {
            for (Object child : list) {
                String found = findValue(child, key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // The mesh seen by the camera: x across, the ground (y) squashed by FLAT and the height (z, down on the
    // screen) by the rest; toward the camera is (0, rise, -FLAT). Each triangle facing the camera is filled, the
    // farthest first, in its colour: the base colour plus the glow times dot(normal, toward camera) ^ power.
    private BufferedImage drawMesh(List<double[]> points, List<Integer> corners, double[] albedo, double[] glow,
                                   double power) {
        double flat = ParticlePlayer.FLAT;
        double rise = Math.sqrt(1 - flat * flat);
        double[] toCamera = {0, rise, -flat};
        double scale = ParticlePlayer.PX_PER_WORLD_UNIT;
        double[] centre = new double[3];
        for (double[] p : points) {
            for (int c = 0; c < 3; c++) {
                centre[c] += p[c] / points.size();
            }
        }
        double left = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double top = Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        double[][] screen = new double[points.size()][];
        for (int i = 0; i < points.size(); i++) {
            double[] p = points.get(i);
            double sx = (p[0] - centre[0]) * scale;
            double sy = ((p[1] - centre[1]) * flat + (p[2] - centre[2]) * rise) * scale;
            screen[i] = new double[]{sx, sy};
            left = Math.min(left, sx);
            right = Math.max(right, sx);
            top = Math.min(top, sy);
            bottom = Math.max(bottom, sy);
        }
        // The picture's centre is the mesh's centre.
        double half = Math.ceil(Math.max(Math.max(-left, right), Math.max(-top, bottom))) + 1;
        int side = (int) (half * 2);
        rockWidth = side;
        rockHeight = side;
        List<double[]> faces = new ArrayList<>();
        for (int t = 0; t + 2 < corners.size(); t += 3) {
            double[] a = points.get(corners.get(t));
            double[] b = points.get(corners.get(t + 1));
            double[] c = points.get(corners.get(t + 2));
            double[] u = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
            double[] v = {c[0] - a[0], c[1] - a[1], c[2] - a[2]};
            double[] n = {u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]};
            double length = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
            if (length == 0) {
                continue;
            }
            double[] middle = {(a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3, (a[2] + b[2] + c[2]) / 3};
            // Outward: away from the rock's centre.
            double outward = n[0] * (middle[0] - centre[0]) + n[1] * (middle[1] - centre[1])
                    + n[2] * (middle[2] - centre[2]);
            double sign = outward < 0 ? -1 : 1;
            double facing = sign * (n[0] * toCamera[0] + n[1] * toCamera[1] + n[2] * toCamera[2]) / length;
            if (facing <= 0) {
                continue;
            }
            double depth = middle[0] * toCamera[0] + middle[1] * toCamera[1] + middle[2] * toCamera[2];
            faces.add(new double[]{depth, facing, t});
        }
        faces.sort((p, q) -> Double.compare(p[0], q[0]));
        BufferedImage picture = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(half, half);
        for (double[] face : faces) {
            int t = (int) face[2];
            java.awt.geom.Path2D.Double shape = new java.awt.geom.Path2D.Double();
            for (int k = 0; k < 3; k++) {
                double[] s = screen[corners.get(t + k)];
                if (k == 0) {
                    shape.moveTo(s[0], s[1]);
                } else {
                    shape.lineTo(s[0], s[1]);
                }
            }
            shape.closePath();
            double shine = Math.pow(face[1], power);
            int[] rgb = new int[3];
            for (int c = 0; c < 3; c++) {
                rgb[c] = (int) Math.round(srgb(Math.min(1, albedo[c] + glow[c] * shine)) * 255);
            }
            g.setColor(new Color(rgb[0], rgb[1], rgb[2]));
            g.fill(shape);
            // Its edge too, so neighbouring triangles leave no seam.
            g.draw(shape);
        }
        g.dispose();
        return picture;
    }

    private static double[] meanLinear(BufferedImage picture) {
        double[] sum = new double[3];
        int count = picture.getWidth() * picture.getHeight();
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int rgb = picture.getRGB(x, y);
                sum[0] += linear(((rgb >> 16) & 255) / 255.0);
                sum[1] += linear(((rgb >> 8) & 255) / 255.0);
                sum[2] += linear((rgb & 255) / 255.0);
            }
        }
        return new double[]{sum[0] / count, sum[1] / count, sum[2] / count};
    }

    // sRGB to linear light and back (the standard curve).
    static double linear(double s) {
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    static double srgb(double l) {
        return l <= 0.0031308 ? l * 12.92 : 1.055 * Math.pow(l, 1 / 2.4) - 0.055;
    }

    // Whether the ball's rock is drawn (read, and the effect not switched off).
    public boolean drawsRock() {
        return shown && rock != null;
    }

    // Draws the ball's rock centred on (x, y), where the ball is drawn on its arc.
    public void drawRock(Canvas canvas, double x, double y) {
        if (drawsRock()) {
            canvas.drawImage(rock, (int) Math.round(x - rock.getWidth() / 2.0),
                    (int) Math.round(y - rock.getHeight() / 2.0));
        }
    }

    // What was read for the rock, and its picture's size (px), for the notes.
    public List<String> getRockLog() {
        return rockLog;
    }

    public double[] getRockSize() {
        return rockSize;
    }

    // Why an emitter's texture is not a picture to draw but only an input of its material's shader, or null when
    // it is a picture. Read from the file's `graph` and `texture_game` lines:
    // - an AddMask graph: the texture is a mask (grd_decal2.mat reads its red channel), coloured by the material's
    //   GlowAlpha colour, a parameter the file does not hold; drawn plain it is an opaque black square;
    // - a texture of Art/particles/distortion/ on an emitter (not a trail): a noise the material's Muddle graph
    //   bends its own picture with (flash_ring_alpha.mat: muddle_double, shaped by its own fxgraph and coloured by a
    //   LUT texture the file does not name); drawn plain it is a rainbow noise square.
    //   When the skill keeps a copy of the material and its own graph names its colour picture
    //   (flash_ring_alpha.fxgraph: flash_ring_alpha_DXT5), that picture plays instead (ParticlePlayer.Source), and
    //   the noise is only the bend, which is not drawn.
    // A trail keeps such a texture: its ribbon is its shape, the noise only breaks it up.
    static String inputOnly(ParticleFile.Emitter block) {
        if (!block.unread().isEmpty()) {
            // A mesh or distortion emitter: the file's own reason is kept (Phase.add).
            return null;
        }
        if (block.graphs().contains("AddMask")) {
            return "its texture " + block.text("texture_game", "-") + " is a mask of its material (graph AddMask), "
                    + "coloured by the material's GlowAlpha colour, which the file does not hold; drawn as a picture it "
                    + "is an opaque black square";
        }
        if (!block.isTrail() && block.text("texture_game", "").startsWith("Art/particles/distortion/")
                && materialPicture(block) == null) {
            return "its texture " + block.text("texture_game", "-") + " is a distortion noise its material bends its "
                    + "picture with (graphs " + block.graphs() + "); the shape comes from the material's own shader "
                    + "graph and the colour from a lookup texture, neither in the file; drawn as a picture it is a "
                    + "rainbow noise square";
        }
        return null;
    }

    // The colour picture an emitter's material's own graph names (GameMaterial.basePicture), or null.
    static String materialPicture(ParticleFile.Emitter block) {
        GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
        return material == null ? null : material.basePicture();
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static MoltenStrikeArt get() {
        if (loaded == null) {
            loaded = new MoltenStrikeArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    private boolean has(String name) {
        ParticlePlayer.Phase phase = phases.get(name);
        return phase != null && !phase.getSources().isEmpty();
    }

    // Whether each part plays (the file read, its pictures loaded, and the effect not switched off).
    public boolean playsHit() {
        return shown && has(HIT_FILE);
    }

    public boolean playsFlight() {
        return shown && has(FLIGHT_FILE);
    }

    public boolean playsLanding(double areaMultiplier) {
        return shown && has(landingFile(areaMultiplier));
    }

    // r375 for a ball at area scale 1, r376 ("Scaled") when the strike's area is larger (unverified reading).
    public static String landingFile(double areaMultiplier) {
        return areaMultiplier > 1 ? LANDING_SCALED_FILE : LANDING_FILE;
    }

    public ParticlePlayer.Play startHit(double x, double y, double angle, long seed) {
        return phases.get(HIT_FILE).play(x, y, angle, seed);
    }

    public ParticlePlayer.Play startFlight(double x, double y, double angle, long seed) {
        return phases.get(FLIGHT_FILE).play(x, y, angle, seed);
    }

    public ParticlePlayer.Play startLanding(double x, double y, double angle, double areaMultiplier, long seed) {
        return phases.get(landingFile(areaMultiplier)).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by effect file name), what could not be loaded, the pictures held.
    public ParticlePlayer.Phase getPhase(String effectFile) {
        return phases.get(effectFile);
    }

    public Map<String, ParticlePlayer.Phase> getPhases() {
        return phases;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase phase : phases.values()) {
            count += phase.countPictures();
        }
        return count;
    }

    // Test hook: a play drawn alone (both layers) on a mid-grey probe, centred on (x, y): the pixels it changed by
    // more than 25 of 255 in a channel (added light, see-through and multiplied pictures all count), and the
    // farthest of them from the centre (px).
    public static int[] measure(ParticlePlayer.Play play, double x, double y) {
        int side = 900;
        BufferedImage probe = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = probe.createGraphics();
        Color grey = new Color(128, 128, 128);
        g.setColor(grey);
        g.fillRect(0, 0, side, side);
        g.translate(side / 2.0 - x, side / 2.0 - y);
        Canvas canvas = new Canvas(g, probe);
        play.draw(canvas, true);
        play.draw(canvas, false);
        g.dispose();
        int lit = 0;
        double far = 0;
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                int rgb = probe.getRGB(px, py);
                int change = Math.max(Math.abs(((rgb >> 16) & 255) - 128), Math.max(Math.abs(((rgb >> 8) & 255) - 128),
                        Math.abs((rgb & 255) - 128)));
                if (change > 25) {
                    lit++;
                    far = Math.max(far, Math.hypot(px - side / 2.0, py - side / 2.0));
                }
            }
        }
        return new int[]{lit, (int) Math.round(far)};
    }
}
