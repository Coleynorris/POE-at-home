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
// Vitality's aura (spec 094; vitality_particles.txt from T:buffvisuals r172 player_aura_life_regen) has two lasting
// parts instead of buff and hit: `aura` (life_regen.epk and its aura_in.ao) and `affected` (affected_player.epk and
// its affected_player.ao), both on the player for as long as the aura is on (startAura). Both .ao files are skinned
// models with no particle: the rune circle's flat shapes are drawn as Fortify's are, aura_in.ao's red cylinder bands
// as rings seen from above, turning as their material scrolls (Model, bandLayer).
// Arcane Surge (spec 110) plays its buff part like Fortify's; its .ao's skinned model (the rune circle and the runes
// and light strips round it) moves by its own rig, so it is posed each frame from the game's keyframes and drawn
// half under, half over the creatures (RigModel), and loop_midline.pet's two emitters are born at the rig bone the
// .ao attaches their effect to (placeOnRigs).
public final class BuffArt {
    public static final String STEELSKIN = "steelskin";
    public static final String FORTIFY = "fortify";
    public static final String VITALITY = "vitality";
    // Arcane Surge Support's buff (spec 110; arcane_surge_particles.txt from T:buffdefinitions r895 arcane_surge ->
    // T:buffvisuals r744 arcane_surge -> support_gem_buff/arcane_surge/arcane_surge.epk).
    public static final String ARCANE_SURGE = "arcane_surge";
    public static final String BUFF = "buff";
    public static final String HIT = "hit";
    // Vitality's two lasting parts (spec 094): the aura's own look and the look of a character it reaches.
    public static final String AURA = "aura";
    public static final String AFFECTED = "affected";
    // The effect files whose emitters are the buff's own (named by T:buffvisuals, or attached by that .epk), and
    // the hit's (T:miscanimated r572 FortifyHit).
    public static final List<String> BUFF_FILES = List.of("iron_skin.epk", "fortifybuff.epk", "fortifybuff.ao");
    // Arcane Surge's own (kept apart: attachrig.ao is a generic name another skill's file could use): its .epk
    // attaches arcane_surge.ao (the rune circle, a skinned model moved by its own rig: RigModel), which attaches
    // attachrig.ao at its bone aux_runecircle_mid (the rig whose continuous_effect is loop_midline.pet).
    public static final List<String> ARCANE_SURGE_FILES = List.of("arcane_surge.epk", "arcane_surge.ao",
            "attachrig.ao");
    public static final List<String> HIT_FILES = List.of("hit_fortify.ao");
    // Vitality's (T:buffvisuals r172 player_aura_life_regen): EPKFiles2 life_regen.epk and the .ao it attaches,
    // EPKFiles1 affected_player.epk and the .ao it attaches. Which list is the caster's look is unverified.
    public static final List<String> AURA_FILES = List.of("life_regen.epk", "aura_in.ao");
    public static final List<String> AFFECTED_FILES = List.of("affected_player.epk", "affected_player.ao");
    // The parts that last as long as their buff or aura, in the order they are drawn.
    public static final List<String> LASTING = List.of(BUFF, AURA, AFFECTED);
    // The lasting parts drawn on the player herself. Not AFFECTED: affected_player.epk is EPKFiles1 of every player
    // aura row of T:buffvisuals (r149..r165 and r172 alike), the shared look of a character an aura reaches, while
    // EPKFiles2 is each aura's own; the game's Life Regen Aura picture (poewiki Life_Regen_Aura_screenshot.png) shows
    // the red slashes round the caster and no rune circle. It is loaded and logged, and would be drawn on an ally
    // the aura reaches (the game has none here).
    public static final List<String> ON_CASTER = List.of(BUFF, AURA);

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
        for (String part : skill.equals(VITALITY) ? List.of(AURA, AFFECTED) : List.of(BUFF, HIT)) {
            phases.put(part, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String part = partOf(skill, effect);
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (part == null || !phases.containsKey(part)) {
                given.put(block, "not played: started by " + effect + ", in no part of " + skill + ": " + line);
                continue;
            }
            String why = part.equals(HIT) ? " plays at the player's feet when a hit is taken while Fortified"
                    : part.equals(BUFF) ? " plays on the player while the buff is up"
                    : " plays on the player while the aura is on";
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
        placeOnRigs();
        warmUp();
    }

    // The part an effect file's emitters and models belong to (by its file name), or null.
    public static String partOf(String effect) {
        return BUFF_FILES.contains(effect) ? BUFF : HIT_FILES.contains(effect) ? HIT
                : AURA_FILES.contains(effect) ? AURA : AFFECTED_FILES.contains(effect) ? AFFECTED : null;
    }

    // The same for one skill's file: Arcane Surge's own names give its buff part, and only in its own file.
    public static String partOf(String skill, String effect) {
        if (ARCANE_SURGE.equals(skill)) {
            return ARCANE_SURGE_FILES.contains(effect) ? BUFF : null;
        }
        return partOf(effect);
    }

    // A flat model a buff file attaches, drawn as its pictures for as long as the buff is up: the skinned mesh
    // (`SkinMesh` `skin`, a .sm) of a visited buff .ao whose copy (`<name>.ao.json`, poe_data_tools translate) the
    // skill keeps. Each mesh shape (the .smd's `shape_extents`, translated) lying in one plane is one layer: its
    // bounding square (world units) at its height, drawn flat as the picture of its material (the .sm's
    // `Materials`, in shape order: the picture its BasicColour graph samples, laid as its ForceAdditive /
    // ForceMultiply graph says, times its DarkenTex graph's `scale`). A shape that is a band standing round the
    // centre (Vitality's aura_in.ao: open cylinders round the feet) is drawn as its ring seen from above (bandLayer).
    // Read from the game's own files kept next to the particle file; nothing is typed in. Not read: the model's
    // animation (the .amd names it and its length; its keyframes are packed in the .ast) and the meshes' texture
    // coordinates (the translation gives none that read): the whole picture spans the square, or wraps once round
    // the band (unverified).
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

        // Each layer at the player's feet (x, y), `seconds` after the model started: multiplied ones first, then the
        // added light (the file gives no order; the particle player's rule: the see-through and darkening parts
        // under the light).
        public void draw(Engine.Canvas canvas, double x, double y, double seconds) {
            for (int pass = 0; pass < 2; pass++) {
                for (Layer layer : layers) {
                    if ((layer.blend.getMode() == Engine.ParticleBlend.Mode.ADD) == (pass == 1)) {
                        layer.draw(canvas, x, y, seconds);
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

        // The part it belongs to (BUFF, or Vitality's AURA or AFFECTED), by the .ao that names it.
        public String getPart() {
            return partOf(skill, ao);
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

    // One shape of a model drawn flat: its square (world units: x and y from the centre, z its height, the game's z
    // pointing down) and its prepared picture and blend. A band (a ring standing round the centre, bandLayer) is its
    // ring seen from above in that square (from radius `inner` to half its width), turning `turnsPerSecond` round
    // the centre (both 0 for a flat square).
    public record Layer(String shape, String material, String picture, double width, double depth, double height,
                        double[] tint, java.awt.image.BufferedImage image, Engine.ParticleBlend blend,
                        double turnsPerSecond, double inner) {
        void draw(Engine.Canvas canvas, double x, double y, double seconds) {
            double scale = ParticlePlayer.PX_PER_WORLD_UNIT;
            // The shared scratch transform and rectangle (drawing is on one thread): nothing made per frame.
            java.awt.geom.AffineTransform place = PLACE;
            place.setToIdentity();
            // Its height above the feet, and the ground's squash (as a flat emitter: ParticlePlayer.FLAT).
            place.translate(x, y - height * scale);
            place.scale(1, ParticlePlayer.FLAT);
            if (turnsPerSecond != 0) {
                place.rotate(turnsPerSecond * seconds * 2 * Math.PI);
            }
            place.translate(-width * scale / 2, -depth * scale / 2);
            place.scale(width * scale / image.getWidth(), depth * scale / image.getHeight());
            WHOLE.setBounds(0, 0, image.getWidth(), image.getHeight());
            canvas.drawBlended(image, WHOLE, place, blend, blend);
        }
    }

    private static final java.awt.geom.AffineTransform PLACE = new java.awt.geom.AffineTransform();
    private static final java.awt.Rectangle WHOLE = new java.awt.Rectangle();

    private final List<Model> models = new ArrayList<>();
    // The skinned models moved by their own rig (Arcane Surge's rune circle), and what placing the emitters on them
    // found (for the notes).
    private final List<RigModel> rigModels = new ArrayList<>();
    private final List<String> rigNotes = new ArrayList<>();

    // An emitter whose start line names an effect a rigged model attaches at one of its bones (the .ao's
    // AttachedAnimatedObject `attached_object`: "<bone> <.ao>"; Arcane Surge: attachrig.ao at aux_runecircle_mid) is
    // born where that bone is, plus its bone group's first bone on the attached effect's own rig (EffectRig: aux_mid
    // of attachrig.ast), at the emitter's start time: that point's height above the feet (Source.setShape, as
    // HallowingFlameArt does). Its offset along the ground (x, y) is logged, not used: the player has one point per
    // emitter, the play's.
    private void placeOnRigs() {
        for (RigModel rigged : rigModels) {
            String aoText = GameMaterial.readText(folder + rigged.getAo() + ".json");
            java.util.regex.Matcher attached = java.util.regex.Pattern.compile(
                    "\"attached_object\"\\s*,\\s*\"value\"\\s*:\\s*\"(\\S+)\\s+([^\"]+)\"").matcher(aoText);
            while (attached.find()) {
                String bone = attached.group(1);
                String effect = attached.group(2).substring(attached.group(2).lastIndexOf('/') + 1);
                EffectRig own = new EffectRig(folder, effect);
                rigNotes.addAll(own.getLog());
                for (ParticlePlayer.Phase phase : phases.values()) {
                    for (ParticlePlayer.Source source : phase.getSources()) {
                        ParticleFile.Emitter block = source.getBlock();
                        if (block.starts().isEmpty()) {
                            continue;
                        }
                        ParticleFile.Start start = block.starts().get(0);
                        if (!start.file().endsWith("/" + effect)) {
                            continue;
                        }
                        String[] bones = block.text("bone", "").trim().split("\\s+");
                        double[] local = bones.length > 1 && own.isLoaded() && own.has(bones[1])
                                ? own.point(bones[1], start.time()) : new double[3];
                        double[][] pose = rigged.getRig().pose(bone, start.time());
                        double[] at = EffectRig.apply(pose, local);
                        // The game's z points down: the point is -z above the feet.
                        double up = -at[2];
                        String name = String.format(java.util.Locale.ROOT, "%s at %s of %s (%.2f, %.2f, %.2f on it) "
                                        + "on bone %s of %s, at (%.2f, %.2f, %.2f) at %.2f s: %.2f units up", block.type(),
                                bones.length > 1 ? bones[1] : "-", effect, local[0], local[1], local[2], bone,
                                rigged.getAo(), at[0], at[1], at[2], start.time(), up);
                        source.setShape(0, up, name);
                        // Along the ground, each particle is born where the bone is at that moment of the model's
                        // loop (the model and the play start together).
                        EffectRig rig = rigged.getRig();
                        double loop = rig.getLengthSeconds();
                        source.setPath(seconds -> {
                            double[] there = EffectRig.apply(rig.pose(bone, loop > 0 ? seconds % loop : seconds),
                                    local);
                            return new double[]{there[0], there[1]};
                        }, bone + " of " + rigged.getAo() + " over its " + loop + " s loop");
                        given.computeIfPresent(block, (b, text) -> text + "; then placed on the rig " + bone + " of "
                                + rigged.getAo() + " attaches " + effect + " at (BuffArt.placeOnRigs)");
                        rigNotes.add(block.label() + ": " + name + "; along the ground born where " + bone + " is "
                                + "at the time of the loop (Source.setPath, the model's axes); its height kept from "
                                + "the start time (the bone's z is the same over the loop: see the poses); a particle "
                                + "once born stays where it was born round the feet (the player has no bone to carry "
                                + "it, locked_to_parent read as following the play's point), so they trail the bone");
                    }
                }
            }
        }
    }

    public List<RigModel> getRigModels() {
        return rigModels;
    }

    public List<String> getRigNotes() {
        return rigNotes;
    }

    private void loadModels() {
        for (String visited : file.getVisited()) {
            String[] words = visited.split(" ", 2);
            String name = words.length < 2 ? "" : words[1].substring(words[1].lastIndexOf('/') + 1);
            String part = partOf(skill, name);
            if (!words[0].equals("ao") || part == null || !LASTING.contains(part)) {
                continue;
            }
            String aoText = GameMaterial.readText(folder + name + ".json");
            if (aoText == null) {
                continue;
            }
            // A skinned model moved by its own rig, when the skill keeps the rig's keyframes and the mesh's glTF
            // copy (Arcane Surge's rune circle): posed and drawn each frame.
            if (ON_CASTER.contains(part) && aoText.contains("\"skeleton\"")) {
                RigModel rigged = new RigModel(folder, name);
                if (rigged.isLoaded()) {
                    rigModels.add(rigged);
                    continue;
                }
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
            boolean flat = GameMaterial.isFlat(box);
            double[] ring = flat ? null : band(points, corners, first, Math.min(last, corners.size()), box);
            if (!flat && ring == null) {
                model.log.add("shape " + shapeName + " not drawn: not in one plane and not a ring round the centre "
                        + java.util.Arrays.toString(box));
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
            // The colour: the picture's own, times the material's DarkenTex `scale` (Colouring). Its Ambient graph is a
            // lighting term (Ambient.fxgraph: AddAmbientLighting at the Lighting_Calc stage), not the colour: not read
            // here (the game's lighting is out of scope).
            Colouring colouring = Colouring.of(mat);
            double[] tint = {colouring.scale, colouring.scale, colouring.scale};
            Engine.ParticleBlend.Mode mode = mat.blendMode();
            if (ring != null) {
                Layer band = bandLayer(model, shapeName, materialPath, mat, picture, texture, tint, colouring, mode,
                        ring);
                if (band != null) {
                    model.layers.add(band);
                }
                continue;
            }
            double width = box[1] - box[0];
            double depth = box[3] - box[2];
            // The game's z points down: a shape at z -61 is 61 units above the ground.
            double height = -(box[4] + box[5]) / 2;
            java.awt.image.BufferedImage image = prepare(texture, colouring,
                    Math.max(width, depth) * ParticlePlayer.PX_PER_WORLD_UNIT * 2);
            model.layers.add(new Layer(shapeName, materialPath, picture, width, depth, height, tint, image,
                    new Engine.ParticleBlend(mode, 1, 1), 0, 0));
            model.log.add(String.format(java.util.Locale.ROOT, "shape %s: a flat square %.2f x %.2f units at height "
                            + "%.3f units (z %.3f..%.3f), material %s (graphs %s): picture %s, laid %s, colour %s",
                    shapeName, width, depth, height, box[4], box[5], materialPath, mat.graphNames(), picture, mode,
                    colouring));
        }
    }

    // A shape that is a band round the model's centre (its bounding box centred on the origin in x and y, no
    // corner on the axis): {inner radius, outer radius, height at the inner edge, height at the outer edge}, in
    // world units (heights up), from its own corners; null for any other shape.
    private static double[] band(List<double[]> points, List<Integer> corners, int from, int to, double[] box) {
        double width = box[1] - box[0];
        double depth = box[3] - box[2];
        if (Math.abs(box[0] + box[1]) > width / 100 || Math.abs(box[2] + box[3]) > depth / 100) {
            return null;
        }
        double[] inner = null;
        double[] outer = null;
        for (int i = from; i < to; i++) {
            double[] p = points.get(corners.get(i));
            double r = Math.hypot(p[0], p[1]);
            if (inner == null || r < Math.hypot(inner[0], inner[1])) {
                inner = p;
            }
            if (outer == null || r > Math.hypot(outer[0], outer[1])) {
                outer = p;
            }
        }
        if (inner == null || Math.hypot(inner[0], inner[1]) <= 0) {
            return null;
        }
        // The game's z points down.
        return new double[]{Math.hypot(inner[0], inner[1]), Math.hypot(outer[0], outer[1]), -inner[2], -outer[2]};
    }

    // A band drawn flat: its ring seen from above, each triangle laid with the mesh's own texture coordinates, at
    // the mean of its two edges' heights, turning as its material's ScaleMoveUV moves u (UV_move per second, over
    // UV_tiling, over how far u runs per turn); null (logged) when the mesh's glTF copy is not kept.
    private Layer bandLayer(Model model, String shapeName, String materialPath, GameMaterial mat, String picture,
                            java.awt.image.BufferedImage texture, double[] tint, Colouring colouring,
                            Engine.ParticleBlend.Mode mode, double[] ring) {
        double inner = ring[0];
        double outer = ring[1];
        double[] move = mat.value("ScaleMoveUV", "UV_move");
        double[] tiling = mat.value("ScaleMoveUV", "UV_tiling");
        double tileU = tiling == null || tiling.length < 2 ? 1 : tiling[0];
        double tileV = tiling == null || tiling.length < 2 ? 1 : tiling[1];
        double height = (ring[2] + ring[3]) / 2;
        // The mesh's own texture coordinates, from its glTF copy (poe-extract smd_to_gltf.py, which reads them as
        // half floats from the raw .smd; the poe_data_tools translation garbles them).
        MeshShape own = MeshShape.read(folder, model.skin, shapeName);
        if (own == null) {
            model.log.add("shape " + shapeName + " not drawn: a band round the centre, but no glTF copy of the mesh "
                    + "is kept beside the file, so its texture coordinates are not known");
            return null;
        }
        // Twice the size it is drawn at, at most the picture's own width.
        int size = (int) Math.max(8, Math.min(texture.getWidth(), Math.round(outer * 2
                * ParticlePlayer.PX_PER_WORLD_UNIT * 2)));
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size, size,
                java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
        double perRadian = own.uPerRadian();
        double ownTurns = move == null || move.length < 1 || perRadian == 0 || tileU == 0 ? 0
                : -move[0] / (tileU * perRadian * 2 * Math.PI);
        own.bake(image, outer, texture, colouring, tileU, tileV);
        model.log.add(String.format(java.util.Locale.ROOT, "shape %s: a band round the centre from radius %.2f "
                        + "(%.2f units up) to %.2f (%.2f units up), drawn flat as its ring seen from above, %.2f units "
                        + "across at their mean height %.2f units, each of its %d triangles laid with the mesh's own "
                        + "texture coordinates (%s: u %.3f..%.3f, v %.3f..%.3f; u runs %.3f per turn round the ring, "
                        + "so the picture repeats %.2f times round it) x UV_tiling %.1f, %.1f; material %s (graphs %s): "
                        + "picture %s, laid %s, colour %s; turning %.4f turns per second (ScaleMoveUV UV_move %s over "
                        + "%.3f u per turn)", shapeName, inner, ring[2], outer, ring[3], outer * 2, height,
                own.triangles(), own.source(), own.uMin(), own.uMax(), own.vMin(), own.vMax(), perRadian * 2 * Math.PI,
                Math.abs(perRadian * 2 * Math.PI * tileU), tileU, tileV, materialPath, mat.graphNames(), picture,
                mode, colouring, ownTurns,
                move == null ? "-" : java.util.Arrays.toString(move), perRadian * 2 * Math.PI));
        return new Layer(shapeName, materialPath, picture, outer * 2, outer * 2, height, tint, image,
                new Engine.ParticleBlend(mode, 1, 1), ownTurns, inner);
    }

    // How a material colours its picture, read once at loading. DarkenTex.fxgraph multiplies the albedo's rgb by its
    // `scale` (a ConstantPixel into Multiply3 at the Texturing stage); the shader works in linear light, so a picture
    // given as sRGB (BasicColour's `"srgb": true`) is turned to linear, scaled, and shown back in sRGB (the standard
    // curve, MoltenStrikeArt.linear / srgb). ForceAlphaTest.fxgraph sets `overriden_blend_mode` AlphaTest: a pixel is
    // drawn whole or not at all, cut where the particle player cuts AlphaTest (ParticlePlayer.ALPHA_TEST). The 256
    // values of a channel are worked out once.
    static final class Colouring {
        final double scale;
        final boolean srgb;
        final boolean alphaTest;
        private final int[] channel = new int[256];

        private Colouring(double scale, boolean srgb, boolean alphaTest) {
            this.scale = scale;
            this.srgb = srgb;
            this.alphaTest = alphaTest;
            for (int c = 0; c < 256; c++) {
                double s = c / 255.0;
                double out = srgb ? MoltenStrikeArt.srgb(Math.min(1, MoltenStrikeArt.linear(s) * scale))
                        : Math.min(1, s * scale);
                channel[c] = (int) Math.round(out * 255);
            }
        }

        static Colouring of(GameMaterial mat) {
            double[] darken = mat.value("DarkenTex", "scale");
            return new Colouring(darken == null || darken.length < 1 ? 1 : darken[0],
                    mat.isSrgb("BasicColour", "base_color_texture"), mat.graphNames().contains("ForceAlphaTest"));
        }

        // A picture's pixel (ARGB, not premultiplied) as the material shows it: 0 where the alpha test cuts it.
        int apply(int argb) {
            int alpha = (argb >>> 24) & 255;
            if (alphaTest) {
                alpha = alpha >= ParticlePlayer.ALPHA_TEST * 255 ? 255 : 0;
            }
            if (alpha == 0) {
                return 0;
            }
            return (alpha << 24) | (channel[(argb >> 16) & 255] << 16) | (channel[(argb >> 8) & 255] << 8)
                    | channel[argb & 255];
        }

        @Override
        public String toString() {
            return String.format(java.util.Locale.ROOT, "x DarkenTex %.4f (%s)%s", scale,
                    srgb ? "in linear light: the picture is sRGB" : "on the picture's values",
                    alphaTest ? ", cut by ForceAlphaTest at alpha " + ParticlePlayer.ALPHA_TEST : "");
        }
    }

    // One shape of a mesh as its glTF copy holds it (`<skin name>.gltf` and its .bin, written by poe-extract's
    // smd_to_gltf.py from the game's .smd: positions in world units, as the .smd; texture coordinates decoded from the
    // raw .smd's half floats, which the poe_data_tools translation garbles), or null when not kept.
    record MeshShape(String source, float[] positions, float[] uvs, int[] corners) {
        static MeshShape read(String folder, String skin, String shape) {
            if (skin == null) {
                return null;
            }
            String name = GameMaterial.fileName(skin).replaceAll("\\.sm$", "");
            String text = GameMaterial.readText(folder + name + ".gltf");
            if (text == null) {
                return null;
            }
            Map<String, Object> gltf = GameMaterial.cast((Map<?, ?>) GameMaterial.Json.parse(text));
            List<Object> buffers = GameMaterial.list(gltf.get("buffers"));
            if (buffers.isEmpty()) {
                return null;
            }
            String uri = String.valueOf(GameMaterial.cast((Map<?, ?>) buffers.get(0)).get("uri"));
            byte[] bytes;
            try (java.io.InputStream stream = BuffArt.class.getClassLoader().getResourceAsStream(folder + uri)) {
                if (stream == null) {
                    return null;
                }
                bytes = stream.readAllBytes();
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to read " + folder + uri, e);
            }
            java.nio.ByteBuffer data = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for (Object each : GameMaterial.list(gltf.get("meshes"))) {
                Map<String, Object> mesh = GameMaterial.cast((Map<?, ?>) each);
                if (!shape.equals(mesh.get("name"))) {
                    continue;
                }
                Map<String, Object> primitive = GameMaterial.cast((Map<?, ?>) GameMaterial.list(mesh.get("primitives"))
                        .get(0));
                Map<String, Object> attributes = GameMaterial.cast((Map<?, ?>) primitive.get("attributes"));
                float[] positions = floats(gltf, data, ((Double) attributes.get("POSITION")).intValue());
                float[] uvs = attributes.get("TEXCOORD_0") instanceof Double uv ? floats(gltf, data, uv.intValue())
                        : null;
                int[] corners = shorts(gltf, data, ((Double) primitive.get("indices")).intValue());
                return uvs == null ? null : new MeshShape(name + ".gltf", positions, uvs, corners);
            }
            return null;
        }

        private static Map<String, Object> accessor(Map<String, Object> gltf, int index, java.nio.ByteBuffer data,
                                                    int[] place) {
            Map<String, Object> accessor = GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("accessors"))
                    .get(index));
            Map<String, Object> view = GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("bufferViews"))
                    .get(((Double) accessor.get("bufferView")).intValue()));
            place[0] = view.get("byteOffset") instanceof Double offset ? offset.intValue() : 0;
            place[1] = ((Double) accessor.get("count")).intValue();
            return accessor;
        }

        // A float accessor's values (VEC2 or VEC3, packed).
        private static float[] floats(Map<String, Object> gltf, java.nio.ByteBuffer data, int index) {
            int[] place = new int[2];
            Map<String, Object> accessor = accessor(gltf, index, data, place);
            int width = "VEC3".equals(accessor.get("type")) ? 3 : 2;
            float[] out = new float[place[1] * width];
            for (int i = 0; i < out.length; i++) {
                out[i] = data.getFloat(place[0] + 4 * i);
            }
            return out;
        }

        // An unsigned short index accessor's values.
        private static int[] shorts(Map<String, Object> gltf, java.nio.ByteBuffer data, int index) {
            int[] place = new int[2];
            accessor(gltf, index, data, place);
            int[] out = new int[place[1]];
            for (int i = 0; i < out.length; i++) {
                out[i] = data.getShort(place[0] + 2 * i) & 0xFFFF;
            }
            return out;
        }

        int triangles() {
            return corners.length / 3;
        }

        double uMin() {
            return range(0)[0];
        }

        double uMax() {
            return range(0)[1];
        }

        double vMin() {
            return range(1)[0];
        }

        double vMax() {
            return range(1)[1];
        }

        private double[] range(int c) {
            double[] r = {Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int i = c; i < uvs.length; i += 2) {
                r[0] = Math.min(r[0], uvs[i]);
                r[1] = Math.max(r[1], uvs[i]);
            }
            return r;
        }

        // How far u moves per radian round the centre along the shape's edges (the median over its edges, signed,
        // so a seam where u jumps back does not count): a cylinder's u runs with the angle.
        double uPerRadian() {
            List<Double> rates = new ArrayList<>();
            for (int t = 0; t + 2 < corners.length; t += 3) {
                for (int e = 0; e < 3; e++) {
                    int a = corners[t + e];
                    int b = corners[t + (e + 1) % 3];
                    double angle = Math.atan2(positions[3 * b + 1], positions[3 * b])
                            - Math.atan2(positions[3 * a + 1], positions[3 * a]);
                    angle = Math.IEEEremainder(angle, 2 * Math.PI);
                    if (Math.abs(angle) > 1e-6) {
                        rates.add((uvs[2 * b] - uvs[2 * a]) / angle);
                    }
                }
            }
            if (rates.isEmpty()) {
                return 0;
            }
            java.util.Collections.sort(rates);
            return rates.get(rates.size() / 2);
        }

        // Lays each triangle flat on `image` (a square from -outer to +outer world units, seen from above), its
        // pixels sampled from `texture` at the triangle's own coordinates x tiling (repeating), coloured as the
        // material says, premultiplied; where two walls overlap the stronger alpha is kept.
        void bake(java.awt.image.BufferedImage image, double outer, java.awt.image.BufferedImage texture,
                  Colouring colouring, double tileU, double tileV) {
            int size = image.getWidth();
            int w = texture.getWidth();
            int h = texture.getHeight();
            double perUnit = size / (2 * outer);
            for (int t = 0; t + 2 < corners.length; t += 3) {
                double[] x = new double[3];
                double[] y = new double[3];
                for (int k = 0; k < 3; k++) {
                    x[k] = (positions[3 * corners[t + k]] + outer) * perUnit;
                    y[k] = (positions[3 * corners[t + k] + 1] + outer) * perUnit;
                }
                double area = (x[1] - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (y[1] - y[0]);
                if (Math.abs(area) < 1e-9) {
                    continue;
                }
                int left = Math.max(0, (int) Math.floor(Math.min(x[0], Math.min(x[1], x[2]))));
                int right = Math.min(size - 1, (int) Math.ceil(Math.max(x[0], Math.max(x[1], x[2]))));
                int top = Math.max(0, (int) Math.floor(Math.min(y[0], Math.min(y[1], y[2]))));
                int bottom = Math.min(size - 1, (int) Math.ceil(Math.max(y[0], Math.max(y[1], y[2]))));
                for (int py = top; py <= bottom; py++) {
                    for (int px = left; px <= right; px++) {
                        double cx = px + 0.5;
                        double cy = py + 0.5;
                        double b1 = ((cx - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (cy - y[0])) / area;
                        double b2 = ((x[1] - x[0]) * (cy - y[0]) - (cx - x[0]) * (y[1] - y[0])) / area;
                        double b0 = 1 - b1 - b2;
                        if (b0 < 0 || b1 < 0 || b2 < 0) {
                            continue;
                        }
                        double u = 0;
                        double v = 0;
                        double[] weights = {b0, b1, b2};
                        for (int k = 0; k < 3; k++) {
                            u += weights[k] * uvs[2 * corners[t + k]];
                            v += weights[k] * uvs[2 * corners[t + k] + 1];
                        }
                        u *= tileU;
                        v *= tileV;
                        int tx = Math.min(w - 1, (int) ((u - Math.floor(u)) * w));
                        int ty = Math.min(h - 1, (int) ((v - Math.floor(v)) * h));
                        int argb = colouring.apply(texture.getRGB(tx, ty));
                        if ((argb >>> 24) <= (image.getRGB(px, py) >>> 24)) {
                            continue;
                        }
                        image.setRGB(px, py, argb);
                    }
                }
            }
        }
    }

    // The picture scaled once near twice the size it is drawn at, coloured as its material says, premultiplied (the
    // screen's blend works on premultiplied colour, as the particle pictures).
    private static java.awt.image.BufferedImage prepare(java.awt.image.BufferedImage texture, Colouring colouring,
                                                        double side) {
        int size = (int) Math.max(8, Math.min(Math.max(texture.getWidth(), texture.getHeight()), Math.round(side)));
        java.awt.image.BufferedImage scaled = Engine.ImageLoader.scaled(texture, size, size);
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(size, size,
                java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                out.setRGB(x, y, colouring.apply(scaled.getRGB(x, y)));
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
        double seconds = play == null ? 0 : play.getAge() * ParticlePlayer.SECONDS_PER_UPDATE;
        if (withModels) {
            drawModels(canvas, x, y, seconds);
        }
        if (play != null) {
            play.draw(canvas, true);
            play.draw(canvas, false);
        }
        if (withModels) {
            drawFrontModels(canvas, x, y, seconds);
        }
        g.dispose();
        lastProbe = probe;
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
        for (String part : LASTING) {
            if (phases.containsKey(part) && !phases.get(part).getSources().isEmpty()) {
                return true;
            }
        }
        for (Model model : models) {
            if (!model.layers.isEmpty()) {
                return true;
            }
        }
        return !rigModels.isEmpty();
    }

    // Test hook: the probe picture measure() drew last (its centre is the point measured).
    private java.awt.image.BufferedImage lastProbe;

    public java.awt.image.BufferedImage getLastProbe() {
        return lastProbe;
    }

    // The models drawn at the player's feet (x, y) (under the creatures: they lie flat), as they are at their start.
    public void drawModels(Engine.Canvas canvas, double x, double y) {
        drawModels(canvas, x, y, 0);
    }

    // The same `seconds` after they started (a band turns as its material says). Only the parts the player shows on
    // herself (ON_CASTER): an aura's AFFECTED model is the look of the characters it reaches.
    public void drawModels(Engine.Canvas canvas, double x, double y, double seconds) {
        for (Model model : models) {
            if (ON_CASTER.contains(model.getPart())) {
                model.draw(canvas, x, y, seconds);
            }
        }
        // A rigged model's part behind the feet, under the creatures too.
        for (RigModel rigged : rigModels) {
            rigged.draw(canvas, x, y, seconds, false);
        }
    }

    // A rigged model's part in front of the feet (Arcane Surge's rune circle as it turns past the player), over the
    // creatures: drawn after them.
    public void drawFrontModels(Engine.Canvas canvas, double x, double y, double seconds) {
        for (RigModel rigged : rigModels) {
            rigged.draw(canvas, x, y, seconds, true);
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
            drawFrontModels(canvas, Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0);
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

    // Vitality: a play of each of its lasting parts (AURA, AFFECTED) at the player's feet, for an aura on since
    // this update. An aura has no end of its own until it is switched off, so its parent length is unbounded: an
    // emitter scaled to its parent (`scale_duration_to_parent 1`) repeats until the play is stopped. The caller
    // moves the plays with the player and stops them on the update the aura goes off.
    public List<ParticlePlayer.Play> startAura(double x, double y, long seed) {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (String part : List.of(AURA, AFFECTED)) {
            if (phases.containsKey(part)) {
                ParticlePlayer.Play play = phases.get(part).play(x, y, 0, seed + plays.size());
                play.setParentDuration(Double.MAX_VALUE);
                plays.add(play);
            }
        }
        return plays;
    }

    public ParticlePlayer.Play startHit(double x, double y, long seed) {
        return phases.get(HIT).play(x, y, 0, seed);
    }

    // Whether the hit part has anything to play.
    public boolean playsHit() {
        return plays() && phases.containsKey(HIT) && !phases.get(HIT).getSources().isEmpty();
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
