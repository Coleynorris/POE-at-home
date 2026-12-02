package Exile;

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

// One skill's particle file (resources/poe/skills/<skill>/<skill>_particles.txt, written by
// poe-extract's export_particles.py; format: tools/agent-loop/GAME_DATA.md "Particle effect files"),
// read into its emitters. Not tied to one skill: the lines it does not use are counted by name, never
// fatal, so a newer file with more fields still reads.
public final class ParticleFile {
    // The curves a ParticlePlayer plays, over a particle's life (or the emitter's, for emit_*).
    private static final Set<String> CURVES = Set.of("rate", "speed", "speed_up", "size", "alpha", "colour",
            "rotation_speed", "stretch", "gravity", "spread", "emit_scale", "emit_alpha", "emit_colour", "opacity");
    // One-value fields kept as text (numbers read through Emitter's getters).
    private static final Set<String> SINGLES = Set.of("source", "index", "material", "texture", "texture_game", "type",
            "blend", "rotation_lock", "face", "lifetime", "lifetime_variance", "size_variance", "speed_variance",
            "emitter_duration", "flip_x", "flip_y", "mesh", "gain");

    // A curve: key points (time 0..1, one or more values), straight lines between them.
    public static final class Curve {
        private final List<double[]> points = new ArrayList<>();

        private void add(double time, double[] values) {
            double[] point = new double[values.length + 1];
            point[0] = time;
            System.arraycopy(values, 0, point, 1, values.length);
            // Kept in time order (the files write them in order; a stray one is put in place).
            int at = points.size();
            while (at > 0 && points.get(at - 1)[0] > time) {
                at--;
            }
            points.add(at, point);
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
                return first[1 + value];
            }
            for (int i = 1; i < points.size(); i++) {
                double[] b = points.get(i);
                if (share <= b[0]) {
                    double[] a = points.get(i - 1);
                    double span = b[0] - a[0];
                    double part = span <= 0 ? 1 : (share - a[0]) / span;
                    return a[1 + value] + (b[1 + value] - a[1 + value]) * part;
                }
            }
            return points.get(points.size() - 1)[1 + value];
        }

        // The area under the first value from 0 to `share` (in share units): the straight lines summed exactly.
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
    }

    // When the effect file plays the emitter: `start <time s> <animation> <bone group> ... <file naming it>`.
    public record Start(double time, String animation, String boneGroup, String file) {
    }

    // One emitter block (`emitter` ... `end`).
    public static final class Emitter {
        private final Map<String, String> singles = new LinkedHashMap<>();
        private final Map<String, Curve> curves = new LinkedHashMap<>();
        private final List<String> graphs = new ArrayList<>();
        private final List<String> unread = new ArrayList<>();
        private final List<Start> starts = new ArrayList<>();
        private double[] tint;

        public String text(String key) {
            return singles.getOrDefault(key, "");
        }

        public double number(String key, double fallback) {
            String value = singles.get(key);
            if (value == null) {
                return fallback;
            }
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                return fallback;
            }
        }

        // A curve of the block, or a flat one at `fallback` when the file has none.
        public Curve curve(String key, double fallback) {
            Curve curve = curves.get(key);
            if (curve != null) {
                return curve;
            }
            Curve flat = new Curve();
            flat.add(0, new double[]{fallback, fallback, fallback});
            return flat;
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

        public String texture() {
            return text("texture");
        }

        public String blend() {
            return text("blend");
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
    private final Map<String, Integer> unused = new LinkedHashMap<>();
    private int countedEmitters = -1;
    private int lines;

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
        if (key.equals("emitter")) {
            current = new Emitter();
            return;
        }
        if (key.equals("end")) {
            if (current != null) {
                emitters.add(current);
            }
            current = null;
            return;
        }
        if (current == null) {
            // The header: only the emitter count is used (to check the blocks read against it).
            if (key.equals("count") && parts.length >= 3 && parts[1].equals("emitters")) {
                countedEmitters = Integer.parseInt(parts[2]);
            } else {
                unused.merge(key, 1, Integer::sum);
            }
            return;
        }
        if (CURVES.contains(key) && parts.length >= 3) {
            double[] values = numbers(parts, 2);
            if (values != null) {
                current.curves.computeIfAbsent(key, k -> new Curve()).add(Double.parseDouble(parts[1]), values);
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

    public int getLines() {
        return lines;
    }

    public Map<String, Integer> getUnused() {
        return unused;
    }
}
