package Exile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;

// Every area of an act and how they connect, read from a data file with one area per line:
// id;name;level;town;waypoint;connected ids (comma separated);map ("-" when there is none)
// and, optionally, the loading picture
public class AreaGraph {
    private static final int FIELD_COUNT = 7;
    private static final String NO_MAP = "-";

    private final LinkedHashMap<String, AreaDefinition> areas = new LinkedHashMap<>();

    public static AreaGraph load(String path) {
        AreaGraph graph = new AreaGraph();
        for (String line : GameFiles.readLines(path)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split(";", -1);
            if (fields.length != FIELD_COUNT && fields.length != FIELD_COUNT + 1) {
                throw new RuntimeException("Bad area line in " + path + ": " + line);
            }
            List<String> connections = fields[5].isEmpty()
                    ? new ArrayList<>() : Arrays.asList(fields[5].split(","));
            String mapName = fields[6].equals(NO_MAP) ? null : fields[6];
            graph.areas.put(fields[0], new AreaDefinition(fields[0], fields[1],
                    Integer.parseInt(fields[2]), Boolean.parseBoolean(fields[3]),
                    Boolean.parseBoolean(fields[4]), connections, mapName,
                    fields.length > FIELD_COUNT && !fields[FIELD_COUNT].equals(NO_MAP) ? fields[FIELD_COUNT] : null));
        }
        return graph;
    }

    public AreaDefinition get(String id) {
        AreaDefinition area = areas.get(id);
        if (area == null) {
            throw new IllegalArgumentException("Unknown area: " + id);
        }
        return area;
    }

    public boolean contains(String id) {
        return areas.containsKey(id);
    }

    public Collection<AreaDefinition> getAreas() {
        return areas.values();
    }

    // The areas reachable from this one (connections to other acts are left out).
    public List<AreaDefinition> getConnections(AreaDefinition area) {
        List<AreaDefinition> connected = new ArrayList<>();
        for (String id : area.getConnections()) {
            if (areas.containsKey(id)) {
                connected.add(areas.get(id));
            }
        }
        return connected;
    }
}
