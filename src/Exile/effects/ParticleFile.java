package Exile.effects;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

// One skill's particle file (resources/poe/skills/<skill>/<skill>_particles.txt, written by
// poe-extract's export_particles.py; format: tools/agent-loop/GAME_DATA.md "Particle effect files"),
// read into its emitters (`emitter` ... `end`) and trails (`trail` ... `end`). Not tied to one skill: every line
// of a block is kept by key; the lines it does not use are counted by name, never fatal, so a newer file with
// more fields still reads.
public final class ParticleFile {
    // The curves a ParticlePlayer plays, over a particle's life (or the emitter's, for emit_*).
    private static final Set<String> CURVES = Set.of("rate", "speed", "speed_up", "size", "alpha", "colour",
            "rotation_speed", "stretch", "gravity", "spread", "emit_scale", "emit_alpha", "emit_colour", "opacity");
    // One-value fields kept as text (numbers read through Emitter's getters).
    private static final Set<String> SINGLES = Set.of("source", "index", "material", "texture", "texture_game", "type",
            "blend", "rotation_lock", "face", "lifetime", "lifetime_variance", "size_variance", "speed_variance",
            "emitter_duration", "flip_x", "flip_y", "mesh", "gain");
    // Keys inside a block the players read (the burst player above, or the live one: frames, infinite, the other
    // variances, anim_speed, bone). Any other key is an unknown key: kept with the rest and counted.
    private static final Set<String> KNOWN = Set.of(
            "source", "index", "material", "texture", "texture_game", "tint", "graph", "unread", "mesh", "type",
            "start", "bone", "frames", "blend", "lifetime", "lifetime_variance", "infinite", "emitter_duration",
            "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up", "speed_up_variance", "spread",
            "gravity", "gravity_variance", "size", "size_variance", "rotation_speed", "rotation_speed_variance",
            "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_colour", "emit_alpha", "emit_scale", "face",
            "anim_speed", "flip_x", "flip_y", "gain",
            // `raw <name> <value>`: a field the exporter did not read, counted on its own
            "raw");

    // A newer .pet's / .trl's fields kept as `raw` graphs -> the curve each is (Emitter.readGraphFields): the
    // exporter's own names (export_particles.py PET_KEYS, TRAIL_KEYS).
    private static final Map<String, String> PET_GRAPH_CURVES = Map.of("particles_per_second", "rate",
            "velocity_along", "speed", "velocity_up", "speed_up", "scatter_cone_size", "spread",
            "up_acceleration_graph", "gravity", "scale", "size", "rotation_speed", "rotation_speed",
            "stretch", "stretch", "emit_scale", "emit_scale");
    private static final Map<String, String> TRAIL_GRAPH_CURVES = Map.of("scale", "size", "emit_scale", "emit_scale");

    // One field in the graph form `<n> <time> <value> <interpolation> ...` as a curve of one value, its times
    // divided by `timeScale`; null when the text is not that form.
    static Curve graphCurve(String text, double timeScale) {
        String[] words = text.trim().split("\\s+");
        int count;
        try {
            count = Integer.parseInt(words[0]);
        } catch (NumberFormatException e) {
            return null;
        }
        if (count < 1 || words.length != 1 + 3 * count) {
            return null;
        }
        Curve curve = new Curve();
        try {
            for (int k = 0; k < count; k++) {
                curve.add(Double.parseDouble(words[1 + 3 * k]) / timeScale,
                        new double[]{Double.parseDouble(words[2 + 3 * k])}, words[3 + 3 * k].equals("Smooth"));
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return curve;
    }

    // Three one-value curves (red, green, blue) as one colour curve: a key point at each time any of them has
    // one, each channel read there; eased when the channel holding that key is.
    static Curve joined(Curve r, Curve g, Curve b) {
        java.util.TreeMap<Double, Boolean> times = new java.util.TreeMap<>();
        for (Curve channel : new Curve[]{r, g, b}) {
            for (int i = 0; i < channel.points.size(); i++) {
                times.merge(channel.points.get(i)[0], channel.smooth.get(i), Boolean::logicalOr);
            }
        }
        Curve colour = new Curve();
        for (Map.Entry<Double, Boolean> time : times.entrySet()) {
            double t = time.getKey();
            colour.add(t, new double[]{r.at(t), g.at(t), b.at(t)}, time.getValue());
        }
        return colour;
    }

    // A curve: key points (time 0..1, one or more values), each reached from the one before by a straight line
    // (`Linear`) or an eased one (`Smooth`: smoothstep, an assumption; the file names the word, not the shape).
    public static final class Curve {
        private final List<double[]> points = new ArrayList<>();
        private final List<Boolean> smooth = new ArrayList<>();

        private void add(double time, double[] values, boolean eased) {
            double[] point = new double[values.length + 1];
            point[0] = time;
            System.arraycopy(values, 0, point, 1, values.length);
            // Kept in time order (the files write them in order; a stray one is put in place).
            int at = points.size();
            while (at > 0 && points.get(at - 1)[0] > time) {
                at--;
            }
            points.add(at, point);
            smooth.add(at, eased);
        }

        // A curve of one value from key points {time, value, 1 when eased} (a material's curve, GameMaterial.points).
        public static Curve of(double[][] keys) {
            Curve curve = new Curve();
            for (double[] key : keys) {
                curve.add(key[0], new double[]{key[1]}, key.length > 2 && key[2] != 0);
            }
            return curve;
        }

        // A curve of one value (or one colour) that does not change.
        public static Curve constant(double... values) {
            Curve flat = new Curve();
            flat.add(0, values, false);
            return flat;
        }

        // The first value at `share` (0..1), clamped to the curve's ends.
        public double at(double share) {
            return at(share, 0);
        }

        public double at(double share, int value) {
            if (points.isEmpty()) {
                return 0;
            }
            double[] first = points.get(0);
            if (share <= first[0]) {
                return first[1 + Math.min(value, first.length - 2)];
            }
            for (int i = 1; i < points.size(); i++) {
                double[] b = points.get(i);
                if (share <= b[0]) {
                    double[] a = points.get(i - 1);
                    int v = 1 + Math.min(value, Math.min(a.length, b.length) - 2);
                    double span = b[0] - a[0];
                    double part = span <= 0 ? 1 : (share - a[0]) / span;
                    if (smooth.get(i)) {
                        part = part * part * (3 - 2 * part);
                    }
                    return a[v] + (b[v] - a[v]) * part;
                }
            }
            double[] last = points.get(points.size() - 1);
            return last[1 + Math.min(value, last.length - 2)];
        }

        // The area under the first value from 0 to `share` (in share units): straight lines summed between the
        // key points (a Smooth piece has the same area as a straight one over its whole span).
        public double integral(double share) {
            double total = 0;
            double previousTime = 0;
            double previousValue = at(0);
            for (double[] point : points) {
                double time = Math.min(point[0], share);
                if (time > previousTime) {
                    double value = at(time);
                    total += (previousValue + value) / 2 * (time - previousTime);
                    previousTime = time;
                    previousValue = value;
                }
                if (point[0] >= share) {
                    break;
                }
            }
            if (share > previousTime) {
                total += (previousValue + at(share)) / 2 * (share - previousTime);
            }
            return total;
        }

        // The mean of the first value over 0..1.
        public double mean() {
            return integral(1);
        }

        public double min() {
            double low = Double.MAX_VALUE;
            for (double[] point : points) {
                low = Math.min(low, point[1]);
            }
            return points.isEmpty() ? 0 : low;
        }

        public double max() {
            double high = -Double.MAX_VALUE;
            for (double[] point : points) {
                high = Math.max(high, point[1]);
            }
            return points.isEmpty() ? 0 : high;
        }

        public int size() {
            return points.size();
        }

        // Value `column` at the first and last key point, and its largest over the key points.
        public double first(int column) {
            return at(-1, column);
        }

        public double last(int column) {
            return at(Double.MAX_VALUE, column);
        }

        public double largest(int column) {
            double most = Double.NEGATIVE_INFINITY;
            for (double[] point : points) {
                most = Math.max(most, point[1 + Math.min(column, point.length - 2)]);
            }
            return points.isEmpty() ? 0 : most;
        }

        // True if every key point holds the same values (the curve can be read once).
        public boolean isConstant() {
            for (double[] point : points) {
                if (!java.util.Arrays.equals(java.util.Arrays.copyOfRange(point, 1, point.length),
                        java.util.Arrays.copyOfRange(points.get(0), 1, points.get(0).length))) {
                    return false;
                }
            }
            return true;
        }
    }

    // When the effect file plays the emitter: `start <time s> <animation> <bone group> ... <file naming it>`.
    public record Start(double time, String animation, String boneGroup, String file) {
    }

    // A .pet's `blend_mode` (kept by the exporter as `raw blend_mode`, when the block has no `blend` line) -> the
    // blend name the player reads: the added-light name differs (Additive / AdditiveBlend); the others the player
    // reads (AlphaTest, Multiplicitive) or draws as see-through (AlphaBlend, DownScaledAlphaBlend,
    // ForegroundAlphaBlend, NoZWriteAlphaBlend) keep their own name.
    static final Map<String, String> PET_BLENDS = Map.of("Additive", "AdditiveBlend");

    // One emitter block (`emitter` ... `end`), or a trail (`trail` ... `end`, read the same way).
    public static final class Emitter {
        private final String kind;
        private final Map<String, String> singles = new LinkedHashMap<>();
        // Every line of the block by key, in the file's order (a curve's key has one line per point).
        private final Map<String, List<String>> lines = new LinkedHashMap<>();
        private final Map<String, Curve> curves = new LinkedHashMap<>();
        private final List<String> graphs = new ArrayList<>();
        private final List<String> unread = new ArrayList<>();
        private final List<Start> starts = new ArrayList<>();
        private double[] tint;

        private Emitter(String kind) {
            this.kind = kind;
        }

        public boolean isTrail() {
            return kind.equals("trail");
        }

        public String kind() {
            return kind;
        }

        // The first line of a key without its key ("" when the block has none).
        public String text(String key) {
            String single = singles.get(key);
            if (single != null) {
                return single;
            }
            List<String> values = lines.get(key);
            return values == null ? "" : values.get(0);
        }

        // The same, or `otherwise` when the block has no such line.
        public String text(String key, String otherwise) {
            return has(key) ? text(key) : otherwise;
        }

        public boolean has(String key) {
            return singles.containsKey(key) || lines.containsKey(key);
        }

        // Every line of a key (e.g. the `raw` lines), without the key.
        public List<String> all(String key) {
            return lines.getOrDefault(key, List.of());
        }

        public java.util.Set<String> keys() {
            return lines.keySet();
        }

        // The first word of a key's line as a number.
        public double number(String key, double fallback) {
            String value = text(key, null);
            if (value == null || value.isEmpty()) {
                return fallback;
            }
            try {
                return Double.parseDouble(value.trim().split("\\s+")[0]);
            } catch (NumberFormatException e) {
                return fallback;
            }
        }

        // A field the exporter keeps as `raw <name> <value>` (e.g. `raw scale_duration_to_parent 1`), its value
        // as a number, or `fallback` when the block has no such raw line.
        public double rawNumber(String name, double fallback) {
            for (String raw : all("raw")) {
                String[] words = raw.trim().split("\\s+");
                if (words.length >= 2 && words[0].equals(name)) {
                    try {
                        return Double.parseDouble(words[1]);
                    } catch (NumberFormatException e) {
                        return fallback;
                    }
                }
            }
            return fallback;
        }

        // Every word of a key's line as numbers (`frames 2 2`), or null.
        public double[] numbers(String key) {
            String value = text(key, null);
            if (value == null || value.isEmpty()) {
                return null;
            }
            String[] words = value.trim().split("\\s+");
            double[] numbers = new double[words.length];
            try {
                for (int i = 0; i < words.length; i++) {
                    numbers[i] = Double.parseDouble(words[i]);
                }
            } catch (NumberFormatException e) {
                return null;
            }
            return numbers;
        }

        // A curve of the block, or a flat one at `fallback` when the file has none.
        public Curve curve(String key, double fallback) {
            Curve curve = curves.get(key);
            if (curve != null) {
                return curve;
            }
            return Curve.constant(fallback, fallback, fallback);
        }

        // A curve of the block, or null when it has none.
        public Curve curve(String key) {
            return curves.get(key);
        }

        public boolean hasCurve(String key) {
            return curves.containsKey(key);
        }

        public String source() {
            return text("source");
        }

        public int index() {
            return (int) number("index", -1);
        }

        public String name() {
            String source = source();
            return source.substring(source.lastIndexOf('/') + 1) + " #" + index();
        }

        // The short name used in the notes ("point.pet #2").
        public String label() {
            return name();
        }

        public String texture() {
            return text("texture");
        }

        // The block's blend; a newer .pet that names it only in its `blend_mode` field (kept by the exporter as `raw
        // blend_mode Additive`, Shield Crush's) is read from there, its `Additive` as the older `AdditiveBlend`.
        public String blend() {
            String blend = text("blend");
            if (blend != null && !blend.isEmpty()) {
                return blend;
            }
            for (String raw : all("raw")) {
                String[] words = raw.trim().split("\\s+");
                if (words.length >= 2 && words[0].equals("blend_mode")) {
                    return PET_BLENDS.getOrDefault(words[1], words[1]);
                }
            }
            return blend;
        }

        public String type() {
            return text("type");
        }

        public String rotationLock() {
            return text("rotation_lock");
        }

        public String face() {
            return text("face");
        }

        public double lifetime() {
            return number("lifetime", 1);
        }

        public double lifetimeVariance() {
            return number("lifetime_variance", 0);
        }

        public double sizeVariance() {
            return number("size_variance", 0);
        }

        public double speedVariance() {
            return number("speed_variance", 0);
        }

        public double emitterDuration() {
            return number("emitter_duration", 0);
        }

        // The cone's half-angle round the aim (radians), at the emitter's start.
        public double spread() {
            return curve("spread", 0).at(0);
        }

        public double emitScale() {
            return curve("emit_scale", 1).at(0);
        }

        public boolean flipX() {
            return number("flip_x", 0) != 0;
        }

        public boolean flipY() {
            return number("flip_y", 0) != 0;
        }

        // The material's RGB multiplier (`tint`), or null when the file gives none.
        public double[] tint() {
            return tint == null ? null : tint.clone();
        }

        // A material intensity stated in the file (`gain`), 1 when it has none.
        public double gain() {
            return number("gain", 1);
        }

        public List<String> graphs() {
            return graphs;
        }

        // The `unread mesh|distortion ...` lines: why the emitter can't be drawn as a flat picture.
        public List<String> unread() {
            return unread;
        }

        public boolean isMesh() {
            return singles.containsKey("mesh") || unread.stream().anyMatch(u -> u.startsWith("mesh"));
        }

        public boolean isDistortion() {
            return unread.stream().anyMatch(u -> u.startsWith("distortion"));
        }

        public List<Start> starts() {
            return starts;
        }

        // The start lines' animation names.
        public List<String> animations() {
            List<String> names = new ArrayList<>();
            for (Start start : starts) {
                names.add(start.animation());
            }
            return names;
        }

        // Its first start line's time (s), 0 without one.
        public double startTime() {
            return starts.isEmpty() ? 0 : starts.get(0).time();
        }

        // The `raw` fields read as curves (readGraphFields), each as "<field> -> <curve> (<n> points)", for the notes.
        public List<String> readFromRaw() {
            return fromRaw;
        }

        private final List<String> fromRaw = new ArrayList<>();

        // A newer .pet / .trl (Flamewood's, spec 097) whose curves the exporter could not parse keeps them as
        // `raw <field> <n> <time> <value> <interpolation> ...` (n key points, the file's own graph form). Each is read
        // here as the curve the exporter's own name map gives that field (export_particles.py PET_KEYS and
        // TRAIL_KEYS), only when the block has no such curve already: the files the exporter did read stay as they
        // are. A colour is `raw colour` (or `raw emit_colour`) and the four lines after it, red, green, blue and
        // alpha; a trail's is four lines `raw color_r` ... `raw color_a` (`emit_color_*` over the emitter's life).
        // A trail's own curves count time in seconds of its segment's life and are divided by its `lifetime`, as the
        // exporter does for the newer trails it reads. A `Flat` key is read as Linear (unverified).
        private void readGraphFields() {
            List<String> raws = all("raw");
            Map<String, String> names = isTrail() ? TRAIL_GRAPH_CURVES : PET_GRAPH_CURVES;
            double lifeScale = isTrail() ? Math.max(1e-9, number("lifetime", 1)) : 1;
            Map<String, Curve> channels = new LinkedHashMap<>();
            for (int i = 0; i < raws.size(); i++) {
                String[] words = raws.get(i).trim().split("\\s+", 2);
                String field = words[0];
                String graph = words.length > 1 ? words[1] : "";
                if (!isTrail() && (field.equals("colour") || field.equals("emit_colour")) && graph.isEmpty()
                        && i + 4 < raws.size()) {
                    Curve[] rgba = new Curve[4];
                    for (int c = 0; c < 4; c++) {
                        rgba[c] = graphCurve(raws.get(i + 1 + c), 1);
                    }
                    if (rgba[0] != null && rgba[1] != null && rgba[2] != null && rgba[3] != null) {
                        String prefix = field.equals("emit_colour") ? "emit_" : "";
                        putFromRaw(field + " (4 lines)", prefix + "colour", joined(rgba[0], rgba[1], rgba[2]));
                        putFromRaw(field + " (4 lines)", prefix + "alpha", rgba[3]);
                        i += 4;
                    }
                    continue;
                }
                if (isTrail() && field.matches("(emit_)?color_[rgba]")) {
                    Curve curve = graphCurve(graph, field.startsWith("emit_") ? 1 : lifeScale);
                    if (curve != null) {
                        channels.put(field, curve);
                    }
                    continue;
                }
                String key = names.get(field);
                if (key != null) {
                    // A trail's per-life curve is in seconds; its emit_* curve runs over the emitter's life (0..1).
                    Curve curve = graphCurve(graph, key.startsWith("emit_") ? 1 : lifeScale);
                    if (curve != null) {
                        putFromRaw(field, key, curve);
                    }
                }
            }
            for (String prefix : new String[]{"", "emit_"}) {
                Curve r = channels.get(prefix + "color_r");
                Curve g = channels.get(prefix + "color_g");
                Curve b = channels.get(prefix + "color_b");
                Curve a = channels.get(prefix + "color_a");
                if (r != null && g != null && b != null) {
                    putFromRaw(prefix + "color_r/g/b", prefix + "colour", joined(r, g, b));
                }
                if (a != null) {
                    putFromRaw(prefix + "color_a", prefix + "alpha", a);
                }
            }
        }

        private void putFromRaw(String field, String key, Curve curve) {
            if (curves.containsKey(key)) {
                return;
            }
            curves.put(key, curve);
            fromRaw.add(field + " -> " + key + " (" + curve.size() + " points)");
        }

        // Particles it gives: its rate (mean over the emitter's life) times its duration.
        public double particlesExact() {
            return curve("rate", 0).mean() * emitterDuration();
        }

        // The same, rounded to the nearest whole number, at least 1 (all born at the start time).
        public int particles() {
            return Math.max(1, (int) Math.round(particlesExact()));
        }
    }

    private final String path;
    private final List<Emitter> emitters = new ArrayList<>();
    private final List<Emitter> trails = new ArrayList<>();
    private final Map<String, Integer> unused = new LinkedHashMap<>();
    private final Map<String, Integer> counted = new LinkedHashMap<>();
    private final Map<String, Integer> unknownKeys = new TreeMap<>();
    // The header's `visited` lines as `<kind> <path>`.
    private final List<String> visited = new ArrayList<>();
    private int countedEmitters = -1;
    private int lines;
    private int rawLines;
    private int unreadLines;

    private ParticleFile(String path) {
        this.path = path;
    }

    // Reads a file from the resources (e.g. "poe/skills/groundslam/groundslam_particles.txt").
    public static ParticleFile load(String path) {
        ParticleFile file = new ParticleFile(path);
        try (InputStream stream = ParticleFile.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Particle file not found in resources: " + path);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                file.read(line);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read particle file: " + path, e);
        }
        return file;
    }

    // Reads lines in the same format made by another reader (GpuEmitterReader's blocks of a .pet's GPU emitters),
    // named `path` in the notes.
    public static ParticleFile parse(String path, List<String> text) {
        ParticleFile file = new ParticleFile(path);
        for (String line : text) {
            file.read(line);
        }
        return file;
    }

    private Emitter current;

    private void read(String raw) {
        lines++;
        // '#' starts a comment (a whole line, or after a space).
        String line = raw.trim();
        int comment = line.indexOf(" #");
        if (comment >= 0) {
            line = line.substring(0, comment).trim();
        }
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        String[] parts = line.split("\\s+");
        String key = parts[0];
        if (key.equals("emitter") || key.equals("trail")) {
            current = new Emitter(key);
            return;
        }
        if (key.equals("end")) {
            if (current != null) {
                current.readGraphFields();
                (current.isTrail() ? trails : emitters).add(current);
            }
            current = null;
            return;
        }
        if (key.equals("raw")) {
            rawLines++;
        } else if (key.equals("unread")) {
            unreadLines++;
        }
        if (current == null) {
            // The header: the `count <what> <n>` lines are kept (the emitters' to check the blocks read).
            if (key.equals("count") && parts.length >= 3) {
                try {
                    counted.put(parts[1], Integer.parseInt(parts[2]));
                } catch (NumberFormatException e) {
                    unused.merge(key, 1, Integer::sum);
                }
                if (parts[1].equals("emitters")) {
                    countedEmitters = counted.get("emitters");
                }
            } else if (key.equals("visited") && parts.length >= 3) {
                // `visited <ao|epk|pet|trl|mat> <path>`: the game files the exporter followed.
                visited.add(parts[1] + " " + parts[2]);
            } else {
                unused.merge(key, 1, Integer::sum);
            }
            return;
        }
        current.lines.computeIfAbsent(key, k -> new ArrayList<>()).add(line.substring(key.length()).trim());
        if (!KNOWN.contains(key)) {
            unknownKeys.merge(key, 1, Integer::sum);
        }
        if (CURVES.contains(key) && parts.length >= 3) {
            double[] values = numbers(parts, 2);
            if (values != null) {
                current.curves.computeIfAbsent(key, k -> new Curve()).add(Double.parseDouble(parts[1]), values,
                        parts[parts.length - 1].equals("Smooth"));
                return;
            }
        }
        if (key.equals("tint") && parts.length >= 4) {
            current.tint = new double[]{Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3])};
        } else if (key.equals("graph") && parts.length >= 2) {
            current.graphs.add(parts[1]);
        } else if (key.equals("unread") && parts.length >= 2) {
            current.unread.add(line.substring("unread".length()).trim());
        } else if (key.equals("start") && parts.length >= 5) {
            current.starts.add(new Start(Double.parseDouble(parts[1]), parts[2], parts[3], parts[parts.length - 1]));
        } else if (SINGLES.contains(key) && parts.length >= 2) {
            current.singles.put(key, line.substring(key.length()).trim());
        } else {
            unused.merge(key, 1, Integer::sum);
        }
    }

    // The numbers of a curve line from `from` on: the trailing interpolation name ("Linear") dropped, an
    // older file's AARRGGBB colour turned into r g b (0..1). Null when a value is not a number.
    private static double[] numbers(String[] parts, int from) {
        int end = parts.length;
        if (end > from && !parts[end - 1].matches("[-0-9.eE+]+") && !parts[end - 1].matches("[0-9A-Fa-f]{8}")) {
            end--;
        }
        if (end - from == 1 && parts[from].matches("[0-9A-Fa-f]{8}") && !parts[from].matches("[-0-9.]+")) {
            long argb = Long.parseLong(parts[from], 16);
            return new double[]{((argb >> 16) & 255) / 255.0, ((argb >> 8) & 255) / 255.0, (argb & 255) / 255.0};
        }
        double[] values = new double[end - from];
        try {
            for (int i = from; i < end; i++) {
                values[i - from] = Double.parseDouble(parts[i]);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return values.length == 0 ? null : values;
    }

    public String getPath() {
        return path;
    }

    public List<Emitter> getEmitters() {
        return emitters;
    }

    public List<Emitter> getTrails() {
        return trails;
    }

    // The emitters, then the trails.
    public List<Emitter> getBlocks() {
        List<Emitter> blocks = new ArrayList<>(emitters);
        blocks.addAll(trails);
        return blocks;
    }

    // The emitter of `source` (its file name, e.g. "wave.pet") with this index, or null.
    public Emitter find(String fileName, int index) {
        for (Emitter emitter : emitters) {
            if (emitter.source().endsWith("/" + fileName) && emitter.index() == index) {
                return emitter;
            }
        }
        return null;
    }

    // The header's `count emitters` (-1 if missing), the lines read, and the lines not used, by key.
    public int getCountedEmitters() {
        return countedEmitters;
    }

    // The header's `count <what> <n>` line, or -1.
    public int declaredCount(String what) {
        return counted.getOrDefault(what, -1);
    }

    public int getLines() {
        return lines;
    }

    public Map<String, Integer> getUnused() {
        return unused;
    }

    public List<String> getVisited() {
        return visited;
    }

    public int getRawLines() {
        return rawLines;
    }

    public int getUnreadLines() {
        return unreadLines;
    }

    // Keys inside blocks no player knows, with how many lines each has (kept in the blocks).
    public Map<String, Integer> getUnknownKeys() {
        return unknownKeys;
    }
}
