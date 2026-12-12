package Exile.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Tool, not part of the game: puts the exits (E) and the player spawn (P) on a zone map that
// overlay_to_map.py made. The script marks only one exit (round the overlay's largest orange door
// icon); a zone with several doors gets them here, each where the overlay draws its icon. Run once;
// the result is committed.
//
//   java -cp out/agent Exile.tools.MapDoorStamp <file.map> [exit <column> <row> <radius>]... [spawn <column> <row>]
//
// Column and row may have decimals (an overlay pixel turned into tiles). First every E and P of
// the file goes back to floor. Then each exit: the floor tile nearest the point, and every floor
// tile within the radius (tiles) of it, become E, the same shape the script gives its exit. The
// spawn: the floor tile nearest the point that is not an exit.
public final class MapDoorStamp {
    private MapDoorStamp() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.out.println("usage: MapDoorStamp <file.map> [exit <column> <row> <radius>]... [spawn <column> <row>]");
            return;
        }
        String[] marks = new String[args.length - 1];
        System.arraycopy(args, 1, marks, 0, marks.length);
        System.out.println(stamp(Path.of(args[0]), marks));
    }

    // Rewrites the map file with the marks; returns one line per mark (where it went).
    public static String stamp(Path file, String... marks) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        char[][] grid = new char[lines.size()][];
        for (int row = 0; row < grid.length; row++) {
            grid[row] = lines.get(row).toCharArray();
            for (int column = 0; column < grid[row].length; column++) {
                if (grid[row][column] == 'E' || grid[row][column] == 'P') {
                    grid[row][column] = '.';
                }
            }
        }
        StringBuilder report = new StringBuilder();
        for (int i = 0; i < marks.length; ) {
            if (marks[i].equals("exit")) {
                double column = Double.parseDouble(marks[i + 1]);
                double row = Double.parseDouble(marks[i + 2]);
                int radius = Integer.parseInt(marks[i + 3]);
                int[] middle = nearestFloor(grid, column, row);
                double sumX = 0;
                double sumY = 0;
                int count = 0;
                for (int r = middle[1] - radius; r <= middle[1] + radius; r++) {
                    for (int c = middle[0] - radius; c <= middle[0] + radius; c++) {
                        boolean inside = r >= 0 && r < grid.length && c >= 0 && c < grid[r].length;
                        int dx = c - middle[0];
                        int dy = r - middle[1];
                        if (inside && grid[r][c] == '.' && dx * dx + dy * dy <= radius * radius) {
                            grid[r][c] = 'E';
                            sumX += c + 0.5;
                            sumY += r + 0.5;
                            count++;
                        }
                    }
                }
                report.append(String.format(Locale.ROOT, "exit at (%.1f, %.1f): nearest floor (%d, %d), %d tiles,"
                        + " centre tile (%.1f, %.1f)%n", column, row, middle[0], middle[1], count, sumX / count, sumY / count));
                i += 4;
            } else if (marks[i].equals("spawn")) {
                int[] spawn = nearestFloor(grid, Double.parseDouble(marks[i + 1]), Double.parseDouble(marks[i + 2]));
                grid[spawn[1]][spawn[0]] = 'P';
                report.append(String.format(Locale.ROOT, "spawn at (%d, %d)%n", spawn[0], spawn[1]));
                i += 3;
            } else {
                throw new IllegalArgumentException("unknown mark: " + marks[i]);
            }
        }
        List<String> out = new ArrayList<>();
        for (char[] row : grid) {
            out.add(new String(row));
        }
        Files.write(file, (String.join("\n", out) + "\n").getBytes(StandardCharsets.UTF_8));
        return report.toString().trim();
    }

    // The floor tile (column, row) whose index is nearest the point, as overlay_to_map.py picks it.
    private static int[] nearestFloor(char[][] grid, double column, double row) {
        int[] best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                double distance = (c - column) * (c - column) + (r - row) * (r - row);
                if (grid[r][c] == '.' && distance < bestDistance) {
                    bestDistance = distance;
                    best = new int[]{c, r};
                }
            }
        }
        if (best == null) {
            throw new IllegalStateException("the map has no floor");
        }
        return best;
    }
}
