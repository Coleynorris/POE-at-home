package Exile.effects;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// The GPU emitters of a newer .pet (mace_fadein.pet: its `emitters` list is empty, its emitters are in
// `payload.gpu_emitters`), which export_particles.py does not write, read into particle-file blocks the
// ParticlePlayer plays (ParticleFile.parse). Read from copies kept beside the skill's particle file:
// - `<effect>.ao.json` (poe_data_tools translate of each .ao): its ParticleEffects events (animation, time, .pet,
//   bone group), which become the blocks' `start` lines;
// - `<file>.pet.json` (translate of the .pet): each GPU emitter's particle life (min, max), count (Fixed, or Random
//   min to max), emitter duration, interval start, face lock, particle mesh, and its update and render materials;
// - the update material (`_U.mat`): CircleEmitter's Radius and Filled Emitter, ObjectPreset's Size, EmitScale's
//   Emit Scale, the wind curves (CustomWindAlong's Wind Velocity: out from the circle; CustomWindLocalXYZ's Z Axis:
//   up, the game's z pointing down) and WindVelocityMultiplier's range;
// - the render material (`_R.mat`): its texture (MASK_TextureStatic_Atlas's Texture and Number of Frames), its
//   blend (ForceAddablend / ForceAdditive: added light), Scale_OverLife (its Over-Life Multiplier curve times its
//   Scale), the colour (Col_RGB_Mult times its Multiplier) and the albedo curves over life
//   (COLOR_Lifetime_AlbedoMulti_PreLighting times COLOR_Lifetime_AlbedoMulti_Texturing).
// Each reading is a guess at what the GPU graph does (UNVERIFIED), logged per emitter (getLog). What is not read is
// kept as a `raw` line (turbulence, collision, gravity and drag graphs, the burst share, the velocity stretch, the
// alpha erosion mask, the emit scale's variance); a mesh emitter gets an `unread mesh emitter` line, so the player
// lists it as not drawn.
// Also read (Hallowing Flame's holy_flame_charge.ao, spec 108): an .ao's `continuous_effect` entry ("<bone group>
// <.pet>": the emitters play for as long as the effect object lives), its start line's animation written as
// `continuous_effect`, and a GPU emitter it starts whose `is_continuous` is true written `infinite 1` (it emits at its
// rate until the play is stopped); BoneLineEmitter as the type; a render material without MASK_TextureStatic_Atlas:
// BasicColour's base_color_texture as the texture; one without Col_RGB_Mult: Channel_LookUpColor's colour at full
// brightness as the tint and its Final Color Multiplier as the gain (as HolyStrikeArt reads a trail's). With
// `extended` (a reader made for a skill that asks for it, so Holy Strike's blocks stay as they were): the .ao's
// BoneGroups as `bone <group> <bones>` lines, ALPHA_Lifetime_Mask_Texturing's Alpha Mask Curve as the alpha over
// life, and every graph not read listed in the block's `raw gpu_graphs_not_read` line.
public final class GpuEmitterReader {
    private final List<String> lines = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    // Bone group name -> its `bone` line (the .ao's BoneGroups).
    private final Map<String, String> boneLines = new LinkedHashMap<>();
    private final boolean extended;
    private int emitters;
    private int played;

    // `folder`: the resource folder of the copies; `effects`: the game paths of the .ao files to follow.
    public GpuEmitterReader(String folder, String... effects) {
        this(folder, false, effects);
    }

    // The same, also reading the alpha over life and listing every render graph not read (`extended`).
    public GpuEmitterReader(String folder, boolean extended, String... effects) {
        this.extended = extended;
        // .pet (game path, lower case) -> its start lines, in the effect files' order.
        Map<String, List<String>> starts = new LinkedHashMap<>();
        for (String effect : effects) {
            String text = GameMaterial.readText(folder + GameMaterial.fileName(effect) + ".json");
            if (text == null) {
                log.add("not read: " + GameMaterial.fileName(effect) + ".json not kept");
                continue;
            }
            Object ao = GameMaterial.Json.parse(text);
            readBoneGroups(ao);
            for (Map<String, Object> event : particleEvents(ao)) {
                String pet = String.valueOf(event.get("filename")).toLowerCase(Locale.ROOT);
                starts.computeIfAbsent(pet, k -> new ArrayList<>()).add(String.format(Locale.ROOT,
                        "start %s %s %s %s", number((Double) event.get("time")), event.get("animation"),
                        event.get("bone_group"), effect.toLowerCase(Locale.ROOT)));
            }
        }
        for (Map.Entry<String, List<String>> pet : starts.entrySet()) {
            String text = GameMaterial.readText(folder + GameMaterial.fileName(pet.getKey()) + ".json");
            if (text == null) {
                log.add("not read: " + GameMaterial.fileName(pet.getKey()) + ".json not kept");
                continue;
            }
            Map<String, Object> json = GameMaterial.cast((Map<?, ?>) GameMaterial.Json.parse(text));
            Object payload = json.get("payload");
            List<Object> gpu = payload instanceof Map<?, ?> map ? GameMaterial.list(map.get("gpu_emitters")) : List.of();
            log.add(String.format(Locale.ROOT, "%s: %d CPU emitters, %d GPU emitters, started by %s",
                    GameMaterial.fileName(pet.getKey()), GameMaterial.list(json.get("emitters")).size(), gpu.size(),
                    pet.getValue()));
            for (int i = 0; i < gpu.size(); i++) {
                block(folder, pet.getKey(), i, GameMaterial.cast((Map<?, ?>) gpu.get(i)), pet.getValue());
            }
        }
    }

    // Every ParticleEffects event of a translated .ao: {animation, time, filename, bone_group}.
    private static List<Map<String, Object>> particleEvents(Object ao) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (!(ao instanceof Map<?, ?> root)) {
            return out;
        }
        for (Object struct : GameMaterial.list(root.get("client_structs"))) {
            Map<String, Object> map = GameMaterial.cast((Map<?, ?>) struct);
            if (!"ParticleEffects".equals(map.get("name"))) {
                continue;
            }
            for (Object entry : GameMaterial.list(map.get("entries"))) {
                Map<String, Object> e = GameMaterial.cast((Map<?, ?>) entry);
                if ("continuous_effect".equals(e.get("key"))) {
                    // "<bone group> <.pet>": played from the effect's start for as long as it lives.
                    String[] words = String.valueOf(e.get("value")).trim().split("\\s+");
                    if (words.length >= 2 && words[1].toLowerCase(Locale.ROOT).endsWith(".pet")) {
                        Map<String, Object> ev = new LinkedHashMap<>();
                        ev.put("time", 0.0);
                        ev.put("animation", "continuous_effect");
                        ev.put("bone_group", words[0]);
                        ev.put("filename", words[1]);
                        out.add(ev);
                    }
                    continue;
                }
                if (!"animations".equals(e.get("key"))) {
                    continue;
                }
                for (Object animation : GameMaterial.list(GameMaterial.Json.parse(String.valueOf(e.get("value"))))) {
                    Map<String, Object> a = GameMaterial.cast((Map<?, ?>) animation);
                    for (Object event : GameMaterial.list(a.get("events"))) {
                        Map<String, Object> ev = new LinkedHashMap<>(GameMaterial.cast((Map<?, ?>) event));
                        if (String.valueOf(ev.get("filename")).toLowerCase(Locale.ROOT).endsWith(".pet")) {
                            ev.put("animation", a.get("name"));
                            out.add(ev);
                        }
                    }
                }
            }
        }
        return out;
    }

    // The .ao's BoneGroups entries ("<name> <true|false> <bones...>"; the yes/no word not read) as `bone` lines.
    private void readBoneGroups(Object ao) {
        if (!(ao instanceof Map<?, ?> root)) {
            return;
        }
        for (Object struct : GameMaterial.list(root.get("client_structs"))) {
            Map<String, Object> map = GameMaterial.cast((Map<?, ?>) struct);
            if (!"BoneGroups".equals(map.get("name"))) {
                continue;
            }
            for (Object entry : GameMaterial.list(map.get("entries"))) {
                Map<String, Object> e = GameMaterial.cast((Map<?, ?>) entry);
                if (!"bone_group".equals(e.get("key"))) {
                    continue;
                }
                List<String> words = new ArrayList<>(List.of(String.valueOf(e.get("value")).trim().split("\\s+")));
                if (words.size() < 2) {
                    continue;
                }
                String name = words.remove(0);
                words.removeIf(word -> word.equals("true") || word.equals("false"));
                boneLines.putIfAbsent(name, "bone " + name + " " + String.join(" ", words));
            }
        }
    }

    private void block(String folder, String pet, int index, Map<String, Object> e, List<String> startLines) {
        emitters++;
        String updatePath = String.valueOf(e.get("update_material"));
        List<Object> passes = GameMaterial.list(e.get("render_passes"));
        Map<String, Object> pass = passes.isEmpty() ? Map.of() : GameMaterial.cast((Map<?, ?>) passes.get(0));
        String renderPath = String.valueOf(pass.get("render_material"));
        GameMaterial update = GameMaterial.load(folder, updatePath);
        GameMaterial render = GameMaterial.load(folder, renderPath);
        String label = GameMaterial.fileName(pet) + " GPU #" + index;
        List<String> block = new ArrayList<>();
        List<String> read = new ArrayList<>();
        block.add("emitter");
        block.add("source " + pet);
        block.add("index " + index);
        block.add("material " + renderPath);
        String mesh = String.valueOf(e.getOrDefault("particle_mesh", ""));
        double lifeMin = (Double) e.get("particle_duration_min");
        double lifeMax = (Double) e.get("particle_duration_max");
        double duration = (Double) e.get("emitter_duration_min");
        // A `PPS` emitter gives its rate (particles_per_second, its first key) instead of a count.
        double[][] perSecond = rateKeys(e.get("particles_per_second"));
        double count = e.get("particles_count") instanceof Double fixed ? fixed
                : e.get("particles_count_min") instanceof Double min && e.get("particles_count_max") instanceof Double max
                ? (min + max) / 2 : perSecond != null ? perSecond[0][1] * duration : 0;
        Map<String, Object> interval = e.get("interval") instanceof Map<?, ?> m ? GameMaterial.cast(m) : Map.of();
        double start = interval.get("min_start") instanceof Double s ? s : 0;
        block.add("lifetime " + number((lifeMin + lifeMax) / 2));
        block.add("lifetime_variance " + number((lifeMax - lifeMin) / 2));
        block.add("emitter_duration " + number(duration));
        block.add("rate 0 " + number(count / duration));
        read.add(String.format(Locale.ROOT, "life %s to %s s -> lifetime %s +- %s; count %s (%s) over emitter_duration "
                        + "%s s -> rate %s/s", number(lifeMin), number(lifeMax), number((lifeMin + lifeMax) / 2),
                number((lifeMax - lifeMin) / 2), e.get("particles_count") instanceof Double ? number(count)
                        : e.get("particles_count_min") != null ? e.get("particles_count_min") + " to "
                        + e.get("particles_count_max") + ", mean " + number(count)
                        : perSecond != null ? "particles_per_second " + keys(perSecond) + " x the duration = "
                        + number(count) : "none", e.get("count_type"), number(duration), number(count / duration)));
        for (String line : startLines) {
            // Its interval's start shifts it into its effect's animation.
            String[] words = line.split(" ", 3);
            block.add("start " + number(Double.parseDouble(words[1]) + start) + " " + words[2]);
        }
        if (start > 0) {
            read.add("interval min_start " + number(start) + " s added to the start lines' time");
        }
        // Started by a continuous effect and continuous itself: its round (count over emitter_duration) again and
        // again while the effect lives, read as its rate without end (UNVERIFIED reading of is_continuous).
        boolean continuousStart = startLines.stream().anyMatch(line -> line.split(" ")[2].equals("continuous_effect"));
        if (continuousStart && Boolean.TRUE.equals(e.get("is_continuous"))) {
            block.add("infinite 1");
            read.add("is_continuous true, started by the .ao's continuous_effect -> infinite 1 (emits at its rate until "
                    + "the play stops)");
        }
        if (extended) {
            // lock_translation: its particles ride with the effect's point (the flamed monster as it walks).
            boolean locked = Boolean.TRUE.equals(e.get("lock_translation"));
            block.add("locked_to_bone " + (locked ? 1 : 0));
            read.add("lock_translation " + locked + " -> locked_to_bone " + (locked ? 1 : 0)
                    + (locked ? " (its particles follow the play's point)" : " (left where they were born)"));
            for (String line : startLines) {
                String bone = boneLines.get(line.split(" ")[3]);
                if (bone != null && !block.contains(bone)) {
                    block.add(bone);
                }
            }
        }
        block.add("raw emit_burst " + number((Double) e.getOrDefault("emit_burst", 0.0)));
        if (!mesh.isEmpty()) {
            block.add("mesh " + mesh);
            block.add("unread mesh emitter: particle mesh " + mesh + " (a 3D model per particle)");
            read.add("a mesh emitter (" + mesh + "): not drawn");
        }
        if (update == null || render == null) {
            block.add("unread materials not kept: " + GameMaterial.fileName(updatePath) + ", "
                    + GameMaterial.fileName(renderPath));
            read.add("materials not kept: not drawn");
            finish(label, block, read);
            return;
        }
        for (String graph : render.graphNames()) {
            block.add("graph " + graph);
        }
        // Where it is born and which way it goes.
        List<String> updateGraphs = update.graphNames();
        if (updateGraphs.contains("CircleEmitter")) {
            block.add("type CircleEmitter");
            double radius = largest(update.points("CircleEmitter", "Radius"));
            double[] filled = update.value("CircleEmitter", "Filled Emitter");
            double[][] filledCurve = update.points("CircleEmitter", "Filled Emitter");
            boolean inside = first(filled, 0) != 0 || filledCurve != null && largest(filledCurve) != 0;
            block.add("raw circle_radius " + number(radius));
            block.add("raw filled_emitter " + (inside ? 1 : 0));
            read.add("CircleEmitter: Radius " + number(radius) + " (its curve's largest key), Filled Emitter "
                    + (inside ? "1 (born on the circle's edge here: the inside is not read)" : "0 (on its edge)")
                    + ", sent straight out from its centre");
        } else if (updateGraphs.contains("BonePointEmitter")) {
            block.add("type BonePointEmitter");
            read.add("BonePointEmitter: born at the play's point");
        } else if (updateGraphs.contains("BoneLineEmitter")) {
            block.add("type BoneLineEmitter");
            read.add("BoneLineEmitter: born on the line between its bone group's bones (where on it: not read)");
        }
        String faceLock = String.valueOf(pass.getOrDefault("face_lock", ""));
        if (faceLock.contains("Velocity")) {
            block.add("rotation_lock Velocity");
            read.add("face_lock " + faceLock + " -> facing the camera, turned along its motion");
        }
        if (render.graphNames().contains("ForceAddablend") || render.graphNames().contains("ForceAdditive")) {
            block.add("blend AdditiveBlend");
            read.add("ForceAddablend / ForceAdditive -> AdditiveBlend");
        }
        double[] multiplier = update.value("WindVelocityMultiplier", "Velocity Multiplier");
        double windShare = multiplier != null && multiplier.length >= 2 ? (multiplier[0] + multiplier[1]) / 2
                : first(multiplier, 1);
        double[][] along = update.points("CustomWindAlong", "Wind Velocity");
        if (along != null) {
            curve(block, "speed", along, windShare, 1);
            read.add("speed = CustomWindAlong Wind Velocity " + keys(along) + " x WindVelocityMultiplier's mean "
                    + number(windShare) + (multiplier == null ? "" : " (range " + keys(multiplier) + ", not rolled)"));
        }
        double[][] upward = update.points("CustomWindLocalXYZ", "Z Axis (Local)");
        if (upward != null) {
            curve(block, "speed_up", upward, -windShare, 1);
            read.add("speed_up = - CustomWindLocalXYZ Z Axis (Local) " + keys(upward) + " x WindVelocityMultiplier's "
                    + "mean " + number(windShare) + " (the game's z points down)");
        }
        // Its size: ObjectPreset's Size x Scale_OverLife's curve x its Scale; Emit Scale as the emitter's scale.
        double[] sizeValue = update.value("ObjectPreset", "Size");
        double size = first(sizeValue, 1);
        double[] scale = render.value("Scale_OverLife", "Scale");
        double scaleMean = scale != null && scale.length >= 2 ? (scale[0] + scale[1]) / 2 : first(scale, 1);
        double[][] overLife = render.points("Scale_OverLife", "Over-Life Multiplier");
        if (overLife == null) {
            overLife = new double[][]{{0, 1, 0}};
        }
        curve(block, "size", overLife, size * scaleMean, 1);
        double[][] emitScale = update.points("EmitScale", "Emit Scale");
        double emit = emitScale == null ? 1 : largest(emitScale);
        block.add("emit_scale 0 " + number(emit));
        read.add("size = ObjectPreset Size " + number(size) + (sizeValue == null ? " (no ObjectPreset: 1)" : "")
                + " x Scale_OverLife Over-Life Multiplier " + keys(overLife)
                + " x its Scale's mean " + number(scaleMean) + "; emit_scale = Emit Scale " + number(emit)
                + " (variance " + number(update.variance("EmitScale", "Emit Scale")) + " not rolled)");
        // Its picture and colour.
        String texture = render.picture("MASK_TextureStatic_Atlas", "Texture");
        if (texture != null) {
            block.add("texture " + texture);
            double[] frames = render.value("MASK_TextureStatic_Atlas", "Number of Frames");
            if (frames != null && frames.length >= 2) {
                block.add("frames " + (int) Math.round(frames[0]) + " " + (int) Math.round(frames[1]));
            }
            read.add("texture = MASK_TextureStatic_Atlas Texture " + texture + ", frames "
                    + (frames == null ? "1 1" : keys(frames)) + " (a frame picked at random per particle)");
        } else if (render.picture("BasicColour", "base_color_texture") != null) {
            texture = render.picture("BasicColour", "base_color_texture");
            block.add("texture " + texture);
            read.add("texture = BasicColour base_color_texture " + texture + " (one frame)");
        }
        double[] tint = render.value("Col_RGB_Mult", "Col_RGB_Mult");
        double[] gain = render.value("Col_RGB_Mult", "Multiplier");
        String colourFrom = "Col_RGB_Mult";
        if (tint == null && render.colourAt("Channel_LookUpColor", "Color Look Up RGB", 1) != null) {
            // Its colour a lookup by the picture's brightness: read at full brightness (as a trail's, HolyStrikeArt).
            tint = render.colourAt("Channel_LookUpColor", "Color Look Up RGB", 1);
            gain = render.value("Channel_LookUpColor", "Final Color Multiplier");
            colourFrom = "Channel_LookUpColor (Color Look Up RGB at full brightness; gain its Final Color Multiplier)";
        }
        if (tint == null && extended && render.value("Vibrance_Albedo", "- Hue") != null) {
            // The only colour such a material names: its vibrance's hue, read as a plain tint (UNVERIFIED: the
            // graph's mix by its Intensity, Range and RGB Channel Boost is not read).
            tint = render.value("Vibrance_Albedo", "- Hue");
            colourFrom = "Vibrance_Albedo (its - Hue as the tint; its Intensity, Range, RGB Channel Boost not read)";
        }
        if (tint != null && tint.length >= 3) {
            block.add("tint " + number(tint[0]) + " " + number(tint[1]) + " " + number(tint[2]));
        }
        if (gain != null && gain.length > 0) {
            block.add("gain " + number(gain[0]));
        }
        double[][] alphaMask = extended ? render.points("ALPHA_Lifetime_Mask_Texturing", "Alpha Mask Curve") : null;
        if (alphaMask != null) {
            curve(block, "alpha", alphaMask, 1, 1);
            read.add("alpha over life = ALPHA_Lifetime_Mask_Texturing Alpha Mask Curve " + keys(alphaMask)
                    + " (its Erosion Intensity not read)");
        }
        double[][] preLight = render.points("COLOR_Lifetime_AlbedoMulti_PreLighting", "Albedo Multiplier Curve");
        double[][] texturing = render.points("COLOR_Lifetime_AlbedoMulti_Texturing", "Albedo Multiplier Curve");
        double[][] colour = product(preLight, texturing);
        if (colour != null) {
            for (double[] key : colour) {
                block.add("colour " + number(key[0]) + " " + number(key[1]) + " " + number(key[1]) + " "
                        + number(key[1]) + (key[2] != 0 ? " Smooth" : ""));
            }
        }
        read.add("tint = " + colourFrom + " " + (tint == null ? "none" : keys(tint)) + ", gain = its Multiplier "
                + (gain == null || gain.length == 0 ? "none" : number(gain[0])) + "; colour over life = AlbedoMulti_PreLighting "
                + (preLight == null ? "none" : keys(preLight)) + " x AlbedoMulti_Texturing "
                + (texturing == null ? "none" : keys(texturing)) + " (read at the two curves' key times)");
        // What is not read.
        List<String> left = new ArrayList<>();
        for (String graph : updateGraphs) {
            if (!List.of("CircleEmitter", "BonePointEmitter", "BoneLineEmitter", "ObjectPreset", "EmitScale",
                    "CustomWindAlong", "CustomWindLocalXYZ", "WindVelocityMultiplier").contains(graph)) {
                left.add(graph);
            }
        }
        for (String graph : render.graphNames()) {
            boolean listed = extended
                    // Every graph not read above (the switches that only name a blend or turn something off aside).
                    ? !List.of("ForceAddablend", "ForceAdditive", "DisableLighting", "DisableZWrites", "HDR",
                    "DisableAlphaTesting", "Scale_OverLife", "MASK_TextureStatic_Atlas", "BasicColour", "Col_RGB_Mult",
                    "Channel_LookUpColor", "ALPHA_Lifetime_Mask_Texturing", "COLOR_Lifetime_AlbedoMulti_PreLighting",
                    "COLOR_Lifetime_AlbedoMulti_Texturing").contains(graph)
                    && !(graph.equals("Vibrance_Albedo") && colourFrom.startsWith("Vibrance_Albedo"))
                    : List.of("VelocityScale_XYZ", "ALPHA_Lifetime_Mask_Texturing", "MASK_TextureStatic",
                    "ChannelToChannel", "Scale_XYZ_OverLife").contains(graph);
            if (listed) {
                left.add(graph);
            }
        }
        if (!left.isEmpty()) {
            block.add("raw gpu_graphs_not_read " + String.join(",", left));
            read.add("not read: " + left + ", the burst share (emit_burst " + number((Double) e.getOrDefault(
                    "emit_burst", 0.0)) + ": the count is spread over the emitter's duration)");
        }
        finish(label, block, read);
    }

    // A `{points: [{time, value}, ...]}` curve's keys ({time, value, 0}), or null.
    private static double[][] rateKeys(Object curve) {
        if (!(curve instanceof Map<?, ?> map)) {
            return null;
        }
        List<Object> points = GameMaterial.list(map.get("points"));
        if (points.isEmpty()) {
            return null;
        }
        double[][] out = new double[points.size()][];
        for (int i = 0; i < out.length; i++) {
            Map<String, Object> point = GameMaterial.cast((Map<?, ?>) points.get(i));
            out[i] = new double[]{(Double) point.get("time"), (Double) point.get("value"), 0};
        }
        return out;
    }

    private void finish(String label, List<String> block, List<String> read) {
        block.add("end");
        lines.addAll(block);
        boolean drawn = block.stream().noneMatch(line -> line.startsWith("unread"));
        played += drawn ? 1 : 0;
        log.add(label + (drawn ? "" : " (not drawn)") + ": " + String.join("; ", read));
    }

    // A curve's key points as `<key> <time> <value x factor> [Smooth]` lines, its times x `timeScale`.
    private static void curve(List<String> block, String key, double[][] points, double factor, double timeScale) {
        for (double[] point : points) {
            block.add(key + " " + number(point[0] * timeScale) + " " + number(point[1] * factor)
                    + (point[2] != 0 ? " Smooth" : ""));
        }
    }

    // Two curves multiplied, read at every key time of either (null when both are missing).
    private static double[][] product(double[][] a, double[][] b) {
        if (a == null && b == null) {
            return null;
        }
        java.util.TreeMap<Double, Double> times = new java.util.TreeMap<>();
        for (double[][] curve : new double[][][]{a, b}) {
            if (curve != null) {
                for (double[] key : curve) {
                    times.merge(key[0], key[2], Math::max);
                }
            }
        }
        double[][] out = new double[times.size()][];
        int i = 0;
        for (Map.Entry<Double, Double> time : times.entrySet()) {
            double t = time.getKey();
            out[i++] = new double[]{t, at(a, t) * at(b, t), time.getValue()};
        }
        return out;
    }

    // A key-point curve's value at a time (straight between keys; 1 for a missing curve). Two keys at one time (the
    // Radius curve's first) take the later one.
    private static double at(double[][] curve, double t) {
        if (curve == null || curve.length == 0) {
            return 1;
        }
        if (t <= curve[0][0]) {
            double value = curve[0][1];
            for (double[] key : curve) {
                if (key[0] == curve[0][0]) {
                    value = key[1];
                }
            }
            return value;
        }
        for (int k = 1; k < curve.length; k++) {
            if (t <= curve[k][0]) {
                double span = curve[k][0] - curve[k - 1][0];
                double part = span <= 0 ? 1 : (t - curve[k - 1][0]) / span;
                return curve[k - 1][1] + (curve[k][1] - curve[k - 1][1]) * part;
            }
        }
        return curve[curve.length - 1][1];
    }

    // A plain value's first number, or `otherwise` when it has none (a curve read as a plain value gives none).
    private static double first(double[] value, double otherwise) {
        return value == null || value.length == 0 ? otherwise : value[0];
    }

    private static double largest(double[][] curve) {
        double most = 0;
        for (double[] key : curve == null ? new double[0][] : curve) {
            most = Math.max(most, key[1]);
        }
        return most;
    }

    private static String keys(double[][] curve) {
        StringBuilder text = new StringBuilder("[");
        for (double[] key : curve) {
            text.append(text.length() == 1 ? "" : ", ").append(number(key[0])).append(": ").append(number(key[1]));
        }
        return text.append("]").toString();
    }

    private static String keys(double[] values) {
        StringBuilder text = new StringBuilder("[");
        for (double value : values) {
            text.append(text.length() == 1 ? "" : ", ").append(number(value));
        }
        return text.append("]").toString();
    }

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.6f", value);
        text = text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
        return text.equals("-0") ? "0" : text;
    }

    // The blocks, in the particle-file format.
    public List<String> getLines() {
        return lines;
    }

    // How each emitter was read, and what was not.
    public List<String> getLog() {
        return log;
    }

    public int getEmitters() {
        return emitters;
    }

    // The emitters given a drawable block (not a mesh, materials kept).
    public int getPlayed() {
        return played;
    }
}
