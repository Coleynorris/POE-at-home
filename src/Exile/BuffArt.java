package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The look of a buff on the player, played from the game's own particle data (spec 093): Steelskin's guard
// (steelskin_particles.txt, from T:buffvisuals r1069 quick_guard -> maneuver_mechanics/Iron_Skin.epk) and Fortify
// (fortify_particles.txt, from T:buffvisuals r423 fortify -> fortify/buff/fortifybuff.epk, and the hit flash
// T:miscanimated r572 FortifyHit -> fortify/hit/hit_fortify.ao), exported by export_particles.py, read by
// ParticleFile and played live by the one ParticlePlayer.
// Two parts, decided by the effect file a block's `start` line names: the buff (the buff's own .epk, or a file it
// attaches), started on the update the buff is gained and kept on the player's feet while it is up, its emission
// stopped on the update it ends; and the hit (hit_fortify.ao), started at the player's feet on the update a hit is
// taken while Fortified. The start lines of hit_fortify.ao name the effect's own animation (`once`) and bone group
// (`line`), which the player does not have: they are given to the hit part at their start time. Every number
// (lifetimes, rates, durations, speeds, sizes, colours, alpha, blends, the lock to the bone) comes from the file,
// scaled only by ParticlePlayer.PX_PER_WORLD_UNIT. An emitter loops when the file says so (`infinite 1`); one with
// an emitter_duration emits for that long from the start and stops (the player's own rule, spec 087).
// An emitter the file scales to its parent (`raw scale_duration_to_parent 1`: Steelskin's guard_fx.pet) emits over
// the buff's whole time instead of its own emitter_duration (startBuff; ParticlePlayer.Play.setParentDuration).
// A flat model the buff's .ao attaches (Fortify's fortifybuff.ao: a skinned mesh of two flat squares) is drawn from
// the game's own model, mesh and material files kept beside the particle file while the buff is up (Model).
// Mesh and distortion emitters are listed as not drawn (Phase.add, the file's `unread` reason). The pictures are
// drawn once at loading (warmUp()) so the first use costs no frame.
public final class BuffArt {
    public static final String STEELSKIN = "steelskin";
    public static final String FORTIFY = "fortify";
    public static final String BUFF = "buff";
    public static final String HIT = "hit";
    // The effect files whose emitters are the buff's own (named by T:buffvisuals, or attached by that .epk), and
    // the hit's (T:miscanimated r572 FortifyHit).
    public static final List<String> BUFF_FILES = List.of("iron_skin.epk", "fortifybuff.epk", "fortifybuff.ao");
    public static final List<String> HIT_FILES = List.of("hit_fortify.ao");

    private static final Map<String, BuffArt> loaded = new LinkedHashMap<>();
    // Test hook: false switches both effects off, for a picture with only the buff icons.
    private static boolean shown = true;

    private final String skill;
    private final String folder;
    private final String particleFile;
    private ParticleFile file;
    private ParticlePlayer player;
    // Part -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();

    private BuffArt(String skill) {
        this.skill = skill;
        folder = "poe/skills/" + skill + "/";
        particleFile = folder + skill + "_particles.txt";
        try {
            file = ParticleFile.load(particleFile);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(folder);
        phases.put(BUFF, player.newPhase());
        phases.put(HIT, player.newPhase());
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String part = BUFF_FILES.contains(effect) ? BUFF : HIT_FILES.contains(effect) ? HIT : null;
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (part == null) {
                given.put(block, "not played: started by " + effect + ", neither a buff nor a hit file: " + line);
                continue;
            }
            String why = part.equals(BUFF) ? " plays on the player while the buff is up"
                    : " plays at the player's feet when a hit is taken while Fortified";
            if (!start.animation().equals("-") || !start.boneGroup().equals("-")) {
                why += "; its animation `" + start.animation() + "` and bone group `" + start.boneGroup()
                        + "` are the effect's own, which the player does not have: given to the " + part
                        + " part at its start time " + start.time() + " s";
            }
            given.put(block, part + ": " + line + " (" + effect + why + ")");
            // `locked_to_bone 1` (`locked_to_parent 1` in the older .pet format) carries its particles with the
            // player; 0 leaves them where they were born.
            boolean follow = block.number("locked_to_bone", 0) != 0 || block.number("locked_to_parent", 0) != 0;
            phases.get(part).add(block, effect, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
        }
        missing.putAll(player.getMissingTextures());
        loadModels();
        warmUp();
    }

    // A flat model a buff file attaches, drawn as its pictures for as long as the buff is up: the skinned mesh
    // (`SkinMesh` `skin`, a .sm) of a visited buff .ao whose copy (`<name>.ao.json`, poe_data_tools translate) the
    // skill keeps. Each mesh shape (the .smd's `shape_extents`, translated) lying in one plane is one layer: its
    // bounding square (world units) at its height, drawn flat as the picture of its material (the .sm's
    // `Materials`, in shape order: the picture its BasicColour graph samples, laid as its ForceAdditive /
    // ForceMultiply graph says, times its Ambient graph's colour). Read from the game's own files kept next to the
    // particle file; nothing is typed in. Not read: the model's animation (the .amd names it and its length; its
    // keyframes are packed in the .ast) and the meshes' texture coordinates (the translation gives none that
    // read): the whole picture spans the square (unverified).
    public final class Model {
        private final String ao;
        private final String skin;
        private final String mesh;
        private final String animation;
        private final List<Layer> layers = new ArrayList<>();
        private final List<String> log = new ArrayList<>();
        // The mesh's shape count (0 until read).
        private int shapes;

        private Model(String ao, String skin, String mesh, String animation) {
            this.ao = ao;
            this.skin = skin;
            this.mesh = mesh;
            this.animation = animation;
        }

        // Each layer at the player's feet (x, y): multiplied ones first, then the added light (the file gives no
        // order; the particle player's rule: the see-through and darkening parts under the light).
        public void draw(Engine.Canvas canvas, double x, double y) {
            for (int pass = 0; pass < 2; pass++) {
                for (Layer layer : layers) {
                    if ((layer.blend.getMode() == Engine.ParticleBlend.Mode.ADD) == (pass == 1)) {
                        layer.draw(canvas, x, y);
                    }
                }
            }
        }

        public List<Layer> getLayers() {
            return layers;
        }

        public List<String> getLog() {
            return log;
        }

        public String getAo() {
            return ao;
        }

        public String getSkin() {
            return skin;
        }

        public String getMesh() {
            return mesh;
        }

        public String getAnimation() {
            return animation;
        }
    }

    // One flat shape of a model: its square (world units: x and y from the centre, z its height, the game's z
    // pointing down) and its prepared picture and blend.
    public record Layer(String shape, String material, String picture, double width, double depth, double height,
                        double[] tint, java.awt.image.BufferedImage image, Engine.ParticleBlend blend) {
        void draw(Engine.Canvas canvas, double x, double y) {
            double scale = ParticlePlayer.PX_PER_WORLD_UNIT;
            // The shared scratch transform and rectangle (drawing is on one thread): nothing made per frame.
            java.awt.geom.AffineTransform place = PLACE;
            place.setToIdentity();
            // Its height above the feet, and the ground's squash (as a flat emitter: ParticlePlayer.FLAT).
            place.translate(x, y - height * scale);
            place.scale(1, ParticlePlayer.FLAT);
            place.translate(-width * scale / 2, -depth * scale / 2);
            place.scale(width * scale / image.getWidth(), depth * scale / image.getHeight());
            WHOLE.setBounds(0, 0, image.getWidth(), image.getHeight());
            canvas.drawBlended(image, WHOLE, place, blend, blend);
        }
    }

    private static final java.awt.geom.AffineTransform PLACE = new java.awt.geom.AffineTransform();
    private static final java.awt.Rectangle WHOLE = new java.awt.Rectangle();

    private final List<Model> models = new ArrayList<>();

    private void loadModels() {
        for (String visited : file.getVisited()) {
            String[] words = visited.split(" ", 2);
            String name = words.length < 2 ? "" : words[1].substring(words[1].lastIndexOf('/') + 1);
            if (!words[0].equals("ao") || !BUFF_FILES.contains(name)) {
                continue;
            }
            String aoText = GameMaterial.readText(folder + name + ".json");
            if (aoText == null) {
                continue;
            }
            Object ao = GameMaterial.Json.parse(aoText);
            String skin = findValue(ao, "skin");
            if (skin == null) {
                continue;
            }
            String animation = findValue(ao, "default_animation");
            String smText = GameMaterial.readText(folder + GameMaterial.fileName(skin));
            java.util.regex.Matcher meshName = smText == null ? null
                    : java.util.regex.Pattern.compile("SkinnedMeshData\\s+\"([^\"]+)\"").matcher(smText);
            if (meshName == null || !meshName.find()) {
                Model model = new Model(name, skin, null, animation);
                model.log.add("not drawn: " + skin + " not kept beside the file, or no SkinnedMeshData in it");
                models.add(model);
                continue;
            }
            // The .sm's `Materials <n>` list: one quoted .mat path per shape, in order.
            List<String> materials = new ArrayList<>();
            int listed = smText.indexOf("Materials");
            java.util.regex.Matcher material = java.util.regex.Pattern.compile("\"([^\"]+\\.mat)\"")
                    .matcher(listed < 0 ? "" : smText.substring(listed));
            while (material.find()) {
                materials.add(material.group(1));
            }
            Model model = new Model(name, skin, meshName.group(1), animation);
            readLayers(model, meshName.group(1), materials);
            if (materials.size() != model.shapes) {
                model.log.add("WARNING: the .sm lists " + materials.size() + " materials for " + model.shapes
                        + " shapes of the mesh: a shape without its material is not drawn");
            } else {
                model.log.add("the .sm lists " + materials.size() + " materials for the mesh's " + model.shapes
                        + " shapes: one each, in order");
            }
            String amd = findValue(ao, "metadata");
            String amdText = amd == null ? null : GameMaterial.readText(folder + GameMaterial.fileName(amd));
            model.log.add("animation `" + animation + "` of " + amd + (amdText == null ? " (not kept)"
                    : ": " + amdText.replaceAll("\\s+", " ").trim()) + "; not played (its keyframes are packed in the "
                    + "skeleton .ast): the layers are drawn still");
            models.add(model);
        }
    }

    // The flat shapes of the mesh (its translated copy) with the material of the same rank.
    private void readLayers(Model model, String mesh, List<String> materials) {
        String meshText = GameMaterial.readText(folder + GameMaterial.fileName(mesh) + ".json");
        Object json = meshText == null ? null : GameMaterial.Json.parse(meshText);
        Map<String, Object> section = null;
        if (json instanceof Map<?, ?> map && map.get("section") instanceof Map<?, ?> sections && !sections.isEmpty()) {
            section = GameMaterial.cast((Map<?, ?>) sections.values().iterator().next());
        }
        if (section == null) {
            model.log.add("not drawn: " + mesh + ".json not kept beside the file");
            return;
        }
        List<double[]> points = new ArrayList<>();
        for (Object vertex : GameMaterial.list(section.get("vertex_buffer"))) {
            List<Object> pos = vertex instanceof Map<?, ?> v ? GameMaterial.list(v.get("pos")) : List.of();
            if (pos.size() == 3) {
                points.add(new double[]{(Double) pos.get(0), (Double) pos.get(1), (Double) pos.get(2)});
            }
        }
        List<Integer> corners = new ArrayList<>();
        if (section.get("index_buffer") instanceof Map<?, ?> indexes && !indexes.isEmpty()) {
            for (Object index : GameMaterial.list(indexes.values().iterator().next())) {
                corners.add(((Double) index).intValue());
            }
        }
        List<Object> shapes = GameMaterial.list(section.get("shape_extents"));
        model.shapes = shapes.size();
        for (int s = 0; s < shapes.size(); s++) {
            Map<String, Object> shape = GameMaterial.cast((Map<?, ?>) shapes.get(s));
            String shapeName = String.valueOf(shape.get("name"));
            int first = ((Double) shape.get("triangle_index")).intValue() * 3;
            int last = s + 1 < shapes.size()
                    ? ((Double) GameMaterial.cast((Map<?, ?>) shapes.get(s + 1)).get("triangle_index")).intValue() * 3
                    : corners.size();
            double[] box = {Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE,
                    -Double.MAX_VALUE};
            for (int i = first; i < Math.min(last, corners.size()); i++) {
                double[] p = points.get(corners.get(i));
                for (int c = 0; c < 3; c++) {
                    box[2 * c] = Math.min(box[2 * c], p[c]);
                    box[2 * c + 1] = Math.max(box[2 * c + 1], p[c]);
                }
            }
            String materialPath = s < materials.size() ? materials.get(s) : null;
            if (!GameMaterial.isFlat(box)) {
                model.log.add("shape " + shapeName + " not drawn: not in one plane " + java.util.Arrays.toString(box));
                continue;
            }
            GameMaterial mat = GameMaterial.load(folder, materialPath);
            String picture = mat == null ? null : mat.basicColourPicture();
            java.awt.image.BufferedImage texture = null;
            try {
                texture = picture == null ? null : Engine.ImageLoader.load(folder + picture);
            } catch (RuntimeException e) {
                texture = null;
            }
            if (texture == null) {
                model.log.add("shape " + shapeName + " not drawn: material " + materialPath + " or its picture "
                        + picture + " not kept beside the file");
                continue;
            }
            double[] ambient = mat.value("Ambient", "ambient");
            double[] tint = ambient == null || ambient.length < 3 ? new double[]{1, 1, 1}
                    : new double[]{ambient[0], ambient[1], ambient[2]};
            Engine.ParticleBlend.Mode mode = mat.blendMode();
            double width = box[1] - box[0];
            double depth = box[3] - box[2];
            // The game's z points down: a shape at z -61 is 61 units above the ground.
            double height = -(box[4] + box[5]) / 2;
            java.awt.image.BufferedImage image = prepare(texture, tint,
                    Math.max(width, depth) * ParticlePlayer.PX_PER_WORLD_UNIT * 2);
            model.layers.add(new Layer(shapeName, materialPath, picture, width, depth, height, tint, image,
                    new Engine.ParticleBlend(mode, 1, 1)));
            model.log.add(String.format(java.util.Locale.ROOT, "shape %s: a flat square %.2f x %.2f units at height "
                            + "%.3f units (z %.3f..%.3f), material %s (graphs %s): picture %s, laid %s, colour x %s",
                    shapeName, width, depth, height, box[4], box[5], materialPath, mat.graphNames(), picture, mode,
                    java.util.Arrays.toString(tint)));
        }
    }

    // The picture scaled once near twice the size it is drawn at, its colour times `tint`, premultiplied (the
    // screen's blend works on premultiplied colour, as the particle pictures).
    private static java.awt.image.BufferedImage prepare(java.awt.image.BufferedImage texture, double[] tint,
                                                        double side) {
        int size = (int) Math.max(8, Math.min(Math.max(texture.getWidth(), texture.getHeight()), Math.round(side)));
        java.awt.image.BufferedImage scaled = Engine.ImageLoader.scaled(texture, size, size);
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(size, size,
                java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int argb = scaled.getRGB(x, y);
                int r = (int) Math.round(Math.min(255, ((argb >> 16) & 255) * tint[0]));
                int g = (int) Math.round(Math.min(255, ((argb >> 8) & 255) * tint[1]));
                int b = (int) Math.round(Math.min(255, (argb & 255) * tint[2]));
                out.setRGB(x, y, (argb & 0xFF000000) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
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

    // Test hook: a play (or null) and, when `withModels`, this file's models, drawn alone on a mid-grey probe
    // centred on (x, y): the pixels changed by more than 25 of 255 in a channel, and the farthest of them (px).
    public int[] measure(ParticlePlayer.Play play, boolean withModels, double x, double y) {
        int side = 900;
        java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(side, side,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = probe.createGraphics();
        g.setColor(new java.awt.Color(128, 128, 128));
        g.fillRect(0, 0, side, side);
        g.translate(side / 2.0 - x, side / 2.0 - y);
        Engine.Canvas canvas = new Engine.Canvas(g, probe);
        if (withModels) {
            drawModels(canvas, x, y);
        }
        if (play != null) {
            play.draw(canvas, true);
            play.draw(canvas, false);
        }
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

    // The models this file's buff attaches (none for most files).
    public List<Model> getModels() {
        return models;
    }

    // Whether the buff part draws anything: a particle emitter or a model layer.
    public boolean drawsBuff() {
        if (!phases.get(BUFF).getSources().isEmpty()) {
            return true;
        }
        for (Model model : models) {
            if (!model.layers.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // The models drawn at the player's feet (x, y) (under the creatures: they lie flat).
    public void drawModels(Engine.Canvas canvas, double x, double y) {
        for (Model model : models) {
            model.draw(canvas, x, y);
        }
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame the buff
    // is gained (spec 093 AC9). Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            drawModels(canvas, Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0);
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

    // Updates a warm-up play runs at most (a looping emitter would never end on its own).
    private static final int WARM_UP_LIMIT = 200;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art of a buff (STEELSKIN or FORTIFY), loaded the first time it is asked for (with the zone's skill
    // effects) and kept.
    public static BuffArt get(String skill) {
        return loaded.computeIfAbsent(skill, BuffArt::new);
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether the effect plays at all (the file read, the effect not switched off).
    public boolean plays() {
        return shown && file != null;
    }

    // A play of the buff part at the player's feet, for a buff that lasts `buffSeconds` (it may have nothing to
    // draw: a file with no flat emitter in it). The emitters the file scales to their parent (`raw
    // scale_duration_to_parent 1`) emit over the buff's whole time. The caller moves it with the player and stops
    // it when the buff ends.
    public ParticlePlayer.Play startBuff(double x, double y, long seed, double buffSeconds) {
        ParticlePlayer.Play play = phases.get(BUFF).play(x, y, 0, seed);
        play.setParentDuration(buffSeconds);
        return play;
    }

    public ParticlePlayer.Play startHit(double x, double y, long seed) {
        return phases.get(HIT).play(x, y, 0, seed);
    }

    // Whether the hit part has anything to play.
    public boolean playsHit() {
        return plays() && !phases.get(HIT).getSources().isEmpty();
    }

    // Test hooks: the skill, its file and folder, a part's phase, the part each block was given, what could not be
    // loaded.
    public String getSkill() {
        return skill;
    }

    public String getParticleFile() {
        return particleFile;
    }

    public String getFolder() {
        return folder;
    }

    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String part) {
        return phases.get(part);
    }

    public Map<String, ParticlePlayer.Phase> getPhases() {
        return phases;
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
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
