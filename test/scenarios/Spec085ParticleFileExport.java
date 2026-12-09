package scenarios;

import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// The capture scenarios of spec 085-particle-file-export:
// Export the game's particle effect files to plain text for the skill effects.
public final class Spec085ParticleFileExport {
    private Spec085ParticleFileExport() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("t02_particle_files", ParticleFiles::new);
    }

    // T02 (spec 085): where the particle files written by C:/Projects/poe-extract/scripts/export_particles.py are.
    // The start files and table rows of each skill are the script's arguments: see each file's `from` and `note`.
    static final class ParticleSkills {
        static final String FOLDER = "resources/poe/skills/";
        // The script's --trace-out file; its header holds the script's --check-doc and --read results.
        static final String TRACE = FOLDER + "particle_trace.txt";
        static final String GAME_DATA = "tools/agent-loop/GAME_DATA.md";
        static final String[] SKILLS = {"groundslam", "fireball", "heavystrike"};

        private ParticleSkills() {
        }

        static java.nio.file.Path file(String skill) {
            return java.nio.file.Path.of(FOLDER + skill + "/" + skill + "_particles.txt");
        }

        // {first line, last line, example lines} of the example in GAME_DATA.md's "Particle effect files" paragraph
        // (line numbers from 1), or null.
        static Object[] docExample() throws java.io.IOException {
            java.util.List<String> lines = java.nio.file.Files.readAllLines(java.nio.file.Path.of(GAME_DATA),
                    java.nio.charset.StandardCharsets.UTF_8);
            int start = -1;
            for (int i = 0; i < lines.size() && start < 0; i++) {
                if (lines.get(i).startsWith("#") && lines.get(i).contains("Particle effect files")) {
                    start = i;
                }
            }
            if (start < 0) {
                return null;
            }
            int end = lines.size();
            for (int i = start + 1; i < lines.size(); i++) {
                if (lines.get(i).startsWith("## ")) {
                    end = i;
                    break;
                }
            }
            java.util.List<Integer> fences = new java.util.ArrayList<>();
            for (int i = start; i < end; i++) {
                if (lines.get(i).startsWith("```")) {
                    fences.add(i);
                }
            }
            if (fences.size() < 2) {
                return null;
            }
            return new Object[]{start + 1, end, fences.get(0) + 2, fences.get(1),
                    lines.subList(fences.get(0) + 1, fences.get(1))};
        }
    }

    // T02 (spec 085) AC1-AC8: reads the three particle files with a few-line reader (as F19 will), logs what each
    // holds and was made from, compares the Fireball's values with what fireball_effect_notes.md read by hand
    // (AC4), pastes particle_trace.txt (AC3), and shoots a plain page listing the files and their counts.
    static class ParticleFiles implements CaptureScenario {
        private static final String NAME = "t02_particle_files";

        // One emitter or trail block of a particle file: its lines in order, keys repeated for curve points.
        private record ParticleBlock(String kind, java.util.List<String[]> lines) {
            String first(String key) {
                for (String[] line : lines) {
                    if (line[0].equals(key)) {
                        return line[1];
                    }
                }
                return null;
            }

            // For the log: a key a block doesn't have (a trail has no frames or blend) shows as "-".
            String shown(String key) {
                String value = first(key);
                return value == null ? "-" : value;
            }

            java.util.List<String> all(String key) {
                java.util.List<String> values = new java.util.ArrayList<>();
                for (String[] line : lines) {
                    if (line[0].equals(key)) {
                        values.add(line[1]);
                    }
                }
                return values;
            }

            // A curve's value (column 1 after the time) at its first and last point.
            String ends(String key, int columns) {
                java.util.List<String> points = all(key);
                if (points.isEmpty()) {
                    return "-";
                }
                return valuesOf(points.get(0), columns) + " -> " + valuesOf(points.get(points.size() - 1), columns);
            }

            // The highest value of a one-value curve and its time: fade-in / fade-out curves start and end at 0
            // (smoke waves: opacity 0 -> 0, peak 0.26), so the ends alone hide them.
            String peak(String key) {
                String best = null;
                double most = Double.NEGATIVE_INFINITY;
                for (String point : all(key)) {
                    String[] parts = point.split(" ");
                    if (parts.length > 1 && Double.parseDouble(parts[1]) > most) {
                        most = Double.parseDouble(parts[1]);
                        best = parts[1] + " at " + parts[0];
                    }
                }
                return best == null ? "-" : best;
            }

            private static String valuesOf(String point, int columns) {
                String[] parts = point.split(" ");
                StringBuilder text = new StringBuilder();
                for (int i = 1; i <= columns && i < parts.length; i++) {
                    text.append(i == 1 ? "" : ",").append(parts[i]);
                }
                return text.toString();
            }

            double firstValue(String key) {
                java.util.List<String> points = all(key);
                return points.isEmpty() ? Double.NaN : Double.parseDouble(points.get(0).split(" ")[1]);
            }

            double lastValue(String key) {
                java.util.List<String> points = all(key);
                return points.isEmpty() ? Double.NaN : Double.parseDouble(points.get(points.size() - 1).split(" ")[1]);
            }
        }

        // The few-line reader: `key value` lines; `emitter` / `trail` open a block, `end` closes it.
        private static java.util.List<ParticleBlock> read(java.util.List<String> lines, java.util.List<String[]> header) {
            java.util.List<ParticleBlock> blocks = new java.util.ArrayList<>();
            ParticleBlock open = null;
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                int space = line.indexOf(' ');
                String[] pair = {space < 0 ? line : line.substring(0, space), space < 0 ? "" : line.substring(space + 1)};
                if (pair[0].equals("emitter") || pair[0].equals("trail")) {
                    open = new ParticleBlock(pair[0], new java.util.ArrayList<>());
                    blocks.add(open);
                } else if (pair[0].equals("end")) {
                    open = null;
                } else if (open != null) {
                    open.lines().add(pair);
                } else {
                    header.add(pair);
                }
            }
            return blocks;
        }

        private java.util.List<String> page = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 2) {
                game.stop();
            }
            if (updatesInZone != 0) {
                return;
            }
            page.add("T02 particle effect files (spec 085), read by the game's few-line reader");
            page.add("Written by C:/Projects/poe-extract/scripts/export_particles.py");
            page.add("");
            for (String skill : ParticleSkills.SKILLS) {
                readSkill(skill);
            }
            pasteTrace();
            checkDoc();
            savePage();
        }

        private static void note(String text) {
            FrameCapture.note(NAME + ": " + text);
        }

        private void readSkill(String skill) {
            java.nio.file.Path path = ParticleSkills.file(skill);
            java.util.List<String> lines;
            try {
                lines = java.nio.file.Files.readAllLines(path, java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                note("AC1 " + skill + ": " + path + " missing (" + e + ")");
                page.add(skill + ": " + path + " missing");
                return;
            }
            java.util.List<String[]> header = new java.util.ArrayList<>();
            java.util.List<ParticleBlock> blocks = read(lines, header);
            int emitters = 0;
            int trails = 0;
            int raw = 0;
            int mesh = 0;
            int distortion = 0;
            int blockLines = 0;
            for (ParticleBlock block : blocks) {
                blockLines += block.lines().size();
                emitters += block.kind().equals("emitter") ? 1 : 0;
                trails += block.kind().equals("trail") ? 1 : 0;
                raw += block.all("raw").size();
                boolean isMesh = false;
                boolean isDistortion = false;
                for (String unread : block.all("unread")) {
                    isMesh |= unread.startsWith("mesh");
                    isDistortion |= unread.startsWith("distortion");
                }
                mesh += isMesh ? 1 : 0;
                distortion += isDistortion ? 1 : 0;
            }
            int valueLines = 0;
            for (String line : lines) {
                valueLines += line.isBlank() || line.startsWith("#") ? 0 : 1;
            }
            String headerEmitters = "-";
            String headerTrails = "-";
            note("AC1 " + skill + ": file " + path + ", " + lines.size() + " lines");
            for (String[] pair : header) {
                if (pair[0].equals("writer") || pair[0].equals("from") || pair[0].equals("note") || pair[0].equals("visited")
                        || pair[0].equals("unread") || pair[0].equals("count")) {
                    note("AC1 " + skill + ": " + pair[0] + " " + pair[1]);
                }
                if (pair[0].equals("count") && pair[1].startsWith("emitters ")) {
                    headerEmitters = pair[1].substring(9);
                }
                if (pair[0].equals("count") && pair[1].startsWith("trails ")) {
                    headerTrails = pair[1].substring(7);
                }
            }
            // The script's own reader (--read, its result kept in particle_trace.txt) against this few-line reader.
            String scriptRead = scriptLine("# export_particles.py --read " + skill + "/");
            String expected = String.format(java.util.Locale.ROOT, "{'emitter': %d, 'trail': %d, 'raw': %d, 'lines': %d}",
                    emitters, trails, raw, valueLines);
            note(String.format(java.util.Locale.ROOT, "AC2/AC8 %s: the Java reader counts %d emitters, %d trails, %d raw "
                            + "lines, %d value lines; the file's header (written by the script) says %s emitters, %s trails; "
                            + "equal = %b; the script's reader (export_particles.py --read) gave %s; equal = %b", skill,
                    emitters, trails, raw, valueLines, headerEmitters, headerTrails,
                    headerEmitters.equals(String.valueOf(emitters)) && headerTrails.equals(String.valueOf(trails)),
                    scriptRead == null ? "nothing (missing)" : scriptRead.substring(scriptRead.indexOf('{')),
                    scriptRead != null && scriptRead.endsWith(expected)));
            note(String.format(java.util.Locale.ROOT, "AC5 %s: raw lines %d, mesh emitters listed (not played) %d, "
                            + "distortion emitters %d, value lines %d; only raw lines = %b", skill, raw, mesh, distortion,
                    valueLines, raw == blockLines));
            int emptyTexture = 0;
            java.util.Set<String> named = new java.util.TreeSet<>();
            int found = 0;
            for (ParticleBlock block : blocks) {
                String texture = block.first("texture");
                boolean special = !block.all("unread").isEmpty();
                if (texture == null || texture.equals("-")) {
                    emptyTexture += special ? 0 : 1;
                } else if (named.add(texture)) {
                    found += java.nio.file.Files.isRegularFile(path.getParent().resolve(texture)) ? 1 : 0;
                }
                java.util.List<String> starts = block.all("start");
                note(String.format(java.util.Locale.ROOT, "AC2 %s %s %s#%s: texture %s (%s), frames %s, blend %s, "
                                + "lifetime %s s, rate %s /s, size %s, colour %s, alpha %s (peak %s), opacity %s (peak %s), "
                                + "start %s%s", skill,
                        block.kind(), block.shown("source"), block.shown("index"), texture, block.shown("texture_game"),
                        block.shown("frames"), block.shown("blend"), block.shown("lifetime"), block.ends("rate", 1),
                        block.ends("size", 1), block.ends("colour", 3), block.ends("alpha", 1), block.peak("alpha"),
                        block.ends("opacity", 1), block.peak("opacity"),
                        starts.isEmpty() ? "-" : String.join(" | ", starts),
                        special ? " [" + String.join("; ", block.all("unread")) + "]" : ""));
            }
            note(String.format(java.util.Locale.ROOT, "AC2 %s: emitters with an empty texture that are not mesh or "
                    + "distortion ones = %d", skill, emptyTexture));
            note(String.format(java.util.Locale.ROOT, "AC6 %s: texture PNGs named %d, found next to the file %d, equal = %b",
                    skill, named.size(), found, named.size() == found));
            if (skill.equals("fireball")) {
                compareFireball(blocks);
            }
            page.add(String.format(java.util.Locale.ROOT, "%-12s %s", skill, path.toString().replace('\\', '/')));
            page.add(String.format(java.util.Locale.ROOT, "             %d lines, %d emitters, %d trails, %d raw lines, "
                    + "%d mesh, %d distortion, textures %d/%d", lines.size(), emitters, trails, raw, mesh, distortion,
                    found, named.size()));
            for (String[] pair : header) {
                if (pair[0].equals("from")) {
                    page.add("             from " + pair[1]);
                }
            }
            page.add("");
        }

        // A header line of particle_trace.txt (the script's --check-doc and --read results), or null.
        private static String scriptLine(String prefix) {
            try {
                for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of(ParticleSkills.TRACE),
                        java.nio.charset.StandardCharsets.UTF_8)) {
                    if (line.startsWith(prefix)) {
                        return line;
                    }
                }
            } catch (java.io.IOException e) {
                return null;
            }
            return null;
        }

        // Six significant digits, no trailing zeros, as the script writes numbers.
        private static String number(double value) {
            return new java.math.BigDecimal(value).round(new java.math.MathContext(6)).stripTrailingZeros()
                    .toPlainString();
        }

        // AC4: the Fireball values fireball_effect_notes.md and fireball_effect.txt hold (read by hand, spec 062).
        private void compareFireball(java.util.List<ParticleBlock> blocks) {
            ParticleBlock flame = find(blocks, "ember/fire_bits_2x2.mat");
            ParticleBlock flash = find(blocks, "fireball/new2/geodite_flash.mat");
            ParticleBlock ring = find(blocks, "fireball/new2/aoe_ring.mat");
            compare("flame lifetime s", flame == null ? Double.NaN : Double.parseDouble(flame.first("lifetime")), 0.5);
            compare("flame size start", flame == null ? Double.NaN : flame.firstValue("size"), 23.495);
            compare("flame size end", flame == null ? Double.NaN : flame.lastValue("size"), 73.2492);
            compare("flame particles per second", flame == null ? Double.NaN : flame.firstValue("rate"), 43);
            compare("flash lifetime s", flash == null ? Double.NaN : Double.parseDouble(flash.first("lifetime")), 0.15);
            compare("flash size start", flash == null ? Double.NaN : flash.firstValue("size"), 409);
            compare("flash size end", flash == null ? Double.NaN : flash.lastValue("size"), 129);
            compare("ring lifetime s", ring == null ? Double.NaN : Double.parseDouble(ring.first("lifetime")), 0.22);
            compare("ring size start", ring == null ? Double.NaN : ring.firstValue("size"), 21);
            compare("ring size end", ring == null ? Double.NaN : ring.lastValue("size"), 555);
        }

        private static ParticleBlock find(java.util.List<ParticleBlock> blocks, String material) {
            for (ParticleBlock block : blocks) {
                String own = block.first("material");
                if (own != null && own.toLowerCase(java.util.Locale.ROOT).endsWith(material)) {
                    return block;
                }
            }
            return null;
        }

        private static void compare(String what, double now, double before) {
            boolean equal = Math.abs(now - before) <= 0.05 * Math.abs(before);
            note(String.format(java.util.Locale.ROOT, "AC4 fireball %s: new %s, old %s, equal within 5%% = %b", what,
                    Double.isNaN(now) ? "missing" : number(now), number(before), equal));
        }

        private static void pasteTrace() {
            try {
                for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of(ParticleSkills.TRACE),
                        java.nio.charset.StandardCharsets.UTF_8)) {
                    note("AC3 " + line);
                }
            } catch (java.io.IOException e) {
                note("AC3 " + ParticleSkills.TRACE + " missing (" + e + ")");
            }
        }

        private void checkDoc() {
            try {
                Object[] doc = ParticleSkills.docExample();
                if (doc == null) {
                    note("AC7 GAME_DATA.md has no \"Particle effect files\" paragraph with an example");
                    page.add("GAME_DATA.md: no \"Particle effect files\" paragraph");
                    return;
                }
                @SuppressWarnings("unchecked")
                java.util.List<String> example = (java.util.List<String>) doc[4];
                // The parse itself is the script's (--check-doc, kept in particle_trace.txt's header); the line range
                // found here is a check that the paragraph has not moved since.
                String script = scriptLine("# export_particles.py --check-doc");
                String result = script == null ? "the script's --check-doc result is missing from " + ParticleSkills.TRACE
                        : script.substring(script.indexOf(": ") + 2);
                String range = String.format(java.util.Locale.ROOT, "lines %d-%d; example lines %d-%d", doc[0], doc[1],
                        doc[2], doc[3]);
                note(String.format(java.util.Locale.ROOT, "AC7 GAME_DATA.md \"Particle effect files\" paragraph found by "
                        + "the scenario: %s (%d lines); export_particles.py --check-doc said: %s; same range = %b", range,
                        example.size(), result, script != null && script.contains(range)));
                page.add(String.format(java.util.Locale.ROOT, "GAME_DATA.md \"Particle effect files\": lines %d-%d; %s",
                        doc[0], doc[1], script != null && script.contains("format example parses = true")
                                ? "format example parses = true" : "format example check missing or false"));
                page.add("    (export_particles.py --check-doc, the script's own reader)");
            } catch (java.io.IOException e) {
                note("AC7 " + ParticleSkills.GAME_DATA + " unreadable (" + e + ")");
            }
        }

        private void savePage() {
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(1280, 40 + page.size() * 24,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), new java.awt.Color(16, 14, 12));
            graphics.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 16));
            for (int i = 0; i < page.size(); i++) {
                graphics.setColor(i == 0 ? new java.awt.Color(230, 200, 140) : java.awt.Color.WHITE);
                graphics.drawString(page.get(i), 16, 30 + i * 24);
            }
            graphics.dispose();
            FrameCapture.save(NAME, picture);
            note("shot " + NAME + ": a plain page listing the three files and their counts");
        }
    }
}
