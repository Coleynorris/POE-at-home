package Exile.audio;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Which clips each sound event plays (resources/sfx.txt, S03): one line per event,
// "event id;table;row id;file(s);gain", the files separated by commas (the variants of one sound
// group). Comment lines (#) and blank lines are skipped.
public final class SfxTable {
    public static final String FILE = "sfx.txt";
    // Where the game's converted clips are (resources folder).
    public static final String SFX_FOLDER = "poe/sfx/";

    // One event: the game table and row it was copied from, its clips and its gain (0-1).
    public record Line(String eventId, String table, String rowId, List<String> files, String folder, double gain) {
        public String resourcePath(String file) {
            return folder + file;
        }

        public boolean filesExist() {
            for (String file : files) {
                if (!GameFiles.exists(resourcePath(file))) {
                    return false;
                }
            }
            return !files.isEmpty();
        }
    }

    private final Map<String, Line> lines = new LinkedHashMap<>();
    private int skipped;

    private SfxTable() {
    }

    public static SfxTable load() {
        return parse(GameFiles.readLines(FILE), SFX_FOLDER);
    }

    // Lines in the sfx.txt format, their files read from that resources folder.
    public static SfxTable parse(List<String> text, String folder) {
        SfxTable table = new SfxTable();
        for (String raw : text) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                table.skipped++;
                continue;
            }
            String[] parts = line.split(";");
            if (parts.length < 5) {
                throw new IllegalArgumentException("Bad line in " + FILE + ": " + raw);
            }
            List<String> files = new ArrayList<>();
            for (String file : parts[3].split(",")) {
                if (!file.isBlank()) {
                    files.add(file.trim());
                }
            }
            Line entry = new Line(parts[0].trim(), parts[1].trim(), parts[2].trim(), List.copyOf(files), folder,
                    Double.parseDouble(parts[4].trim()));
            table.lines.put(entry.eventId(), entry);
        }
        return table;
    }

    // The event's line, or null when sfx.txt has none.
    public Line lineFor(String eventId) {
        return lines.get(eventId);
    }

    public List<Line> getLines() {
        return new ArrayList<>(lines.values());
    }

    // Comment and blank lines the loader skipped.
    public int getSkipped() {
        return skipped;
    }
}
