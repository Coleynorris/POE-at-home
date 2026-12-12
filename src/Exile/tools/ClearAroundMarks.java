package Exile.tools;

import Exile.world.ZoneMap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Tool, not part of the game: after place_doodads.py, comments out the decoration lines of a zone's
// .objects file whose ground point lies within a reach of the map's marks: each exit's centre, each
// arrival point (entrance.<area id> of every exit's target) and the waypoint, so nothing stands on
// a way out, where a player arrives or by the stone (D15). The lines stay in the file, marked
// CLEARED, so a second run finds the same ones. Run once; the result is committed.
//
//   java -cp out/agent;resources Exile.tools.ClearAroundMarks <map name> <file.objects> <reach px>
public final class ClearAroundMarks {
    public static final String CLEARED = "#clear of the marks ";

    private ClearAroundMarks() {
    }

    public static void main(String[] args) throws IOException {
        System.out.println(clear(ZoneMap.load(args[0]), Path.of(args[1]), Double.parseDouble(args[2])));
    }

    // The map's marks (world px): exit centres, arrival points, waypoint.
    public static List<double[]> marks(ZoneMap map) {
        List<double[]> marks = new ArrayList<>();
        for (ZoneMap.Exit exit : map.getExits()) {
            marks.add(new double[]{exit.getCentreX(), exit.getCentreY()});
            if (exit.getTarget() != null && map.hasEntranceFrom(exit.getTarget())) {
                marks.add(map.entranceFrom(exit.getTarget()));
            }
        }
        String waypoint = map.getSettings().getProperty("waypoint");
        if (waypoint != null && !waypoint.isBlank()) {
            String[] parts = waypoint.split(",");
            marks.add(new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())});
        }
        return marks;
    }

    // Rewrites the file; returns how many lines were cleared and how many pieces are left.
    public static String clear(ZoneMap map, Path objects, double reach) throws IOException {
        List<double[]> marks = marks(map);
        List<String> out = new ArrayList<>();
        int cleared = 0;
        int left = 0;
        for (String line : Files.readAllLines(objects, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                out.add(line);
                continue;
            }
            String[] fields = line.split(";");
            double x = Double.parseDouble(fields[1]);
            double y = Double.parseDouble(fields[2]);
            boolean near = false;
            for (double[] mark : marks) {
                near |= Math.hypot(x - mark[0], y - mark[1]) < reach;
            }
            if (near) {
                out.add(CLEARED + line);
                cleared++;
            } else {
                out.add(line);
                left++;
            }
        }
        Files.write(objects, (String.join("\n", out) + "\n").getBytes(StandardCharsets.UTF_8));
        return cleared + " lines within " + Math.round(reach) + " px of the " + marks.size() + " marks commented out, "
                + left + " pieces left";
    }
}
