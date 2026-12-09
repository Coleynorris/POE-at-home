package Exile.audio;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Which track each area plays (resources/music.txt, copied from T:music): one line per area,
// "area id;table row id;wav file;loop". Comment lines (#) and blank lines are skipped; an area
// with no line plays nothing.
public final class MusicTable {
    public static final String FILE = "music.txt";
    // Where the game's converted tracks are (resources folder).
    public static final String MUSIC_FOLDER = "poe/music/";

    // One area's track: its T:music row id, the wav file, the folder it is read from and whether
    // it starts over at its end.
    public record Line(String areaId, String trackId, String file, String folder, boolean loop) {
        public String resourcePath() {
            return folder + file;
        }

        public boolean fileExists() {
            return GameFiles.exists(resourcePath());
        }
    }

    private final Map<String, Line> lines = new LinkedHashMap<>();
    private int skipped;

    private MusicTable() {
    }

    public static MusicTable load() {
        return parse(GameFiles.readLines(FILE), MUSIC_FOLDER);
    }

    // Lines in the music.txt format, their files read from that resources folder.
    public static MusicTable parse(List<String> text, String folder) {
        MusicTable table = new MusicTable();
        for (String raw : text) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                table.skipped++;
                continue;
            }
            String[] parts = line.split(";");
            if (parts.length < 4) {
                throw new IllegalArgumentException("Bad line in " + FILE + ": " + raw);
            }
            Line entry = new Line(parts[0].trim(), parts[1].trim(), parts[2].trim(), folder,
                    Boolean.parseBoolean(parts[3].trim()));
            table.lines.put(entry.areaId(), entry);
        }
        return table;
    }

    // The lines of both tables (the second wins for an area in both), each read from its own folder.
    public static MusicTable join(MusicTable first, MusicTable second) {
        MusicTable table = new MusicTable();
        table.lines.putAll(first.lines);
        table.lines.putAll(second.lines);
        table.skipped = first.skipped + second.skipped;
        return table;
    }

    // The area's line, or null when it plays nothing.
    public Line lineFor(String areaId) {
        return areaId == null ? null : lines.get(areaId);
    }

    public List<Line> getLines() {
        return new ArrayList<>(lines.values());
    }

    // Comment and blank lines the loader skipped.
    public int getSkipped() {
        return skipped;
    }
}
