package Exile.world;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;

// Every area of an act and how they connect, read from a data file with one area per line:
// id;name;level;town;waypoint;connected ids (comma separated);map ("-" when there is none)
// and, optionally, the loading picture, then the parent town ("-" for none) and whether the
// area forbids portals (true / false)
public class AreaGraph {
    private static final int FIELD_COUNT = 7;
    private static final int WITH_PORTALS = FIELD_COUNT + 3;
    private static final String NO_MAP = "-";

    private final LinkedHashMap<String, AreaDefinition> areas = new LinkedHashMap<>();

    public static AreaGraph load(String path) {
        AreaGraph graph = new AreaGraph();
        for (String line : GameFiles.readLines(path)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split(";", -1);
            if (fields.length != FIELD_COUNT && fields.length != FIELD_COUNT + 1 && fields.length != WITH_PORTALS) {
                throw new RuntimeException("Bad area line in " + path + ": " + line);
            }
            List<String> connections = fields[5].isEmpty()
                    ? new ArrayList<>() : Arrays.asList(fields[5].split(","));
            String mapName = fields[6].equals(NO_MAP) ? null : fields[6];
            String picture = fields.length > FIELD_COUNT && !fields[FIELD_COUNT].equals(NO_MAP) ? fields[FIELD_COUNT] : null;
            String parentTown = fields.length == WITH_PORTALS && !fields[8].equals(NO_MAP) ? fields[8] : null;
            boolean noPortals = fields.length == WITH_PORTALS && Boolean.parseBoolean(fields[9].trim());
            graph.areas.put(fields[0], new AreaDefinition(fields[0], fields[1],
                    Integer.parseInt(fields[2]), Boolean.parseBoolean(fields[3]),
                    Boolean.parseBoolean(fields[4]), connections, mapName, picture, parentTown, noPortals));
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

    // Puts another definition in place of the area of the same id (capture scenarios: a test
    // map standing in for an area's map).
    public void replace(AreaDefinition area) {
        if (!areas.containsKey(area.getId())) {
            throw new IllegalArgumentException("Unknown area: " + area.getId());
        }
        areas.put(area.getId(), area);
    }

    // The town a portal opened in this area leads to, or null when it has none with a map.
    public AreaDefinition parentTownOf(AreaDefinition area) {
        String town = area.getParentTown();
        if (town == null || !areas.containsKey(town) || !areas.get(town).hasMap()) {
            return null;
        }
        return areas.get(town);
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
