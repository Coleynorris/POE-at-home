package Exile;

import java.util.List;

// What never changes about an area: its name, level, what it connects to and its map.
// The live content of an area (monsters, loot) is in AreaInstance.
public class AreaDefinition {
    private final String id;
    private final String name;
    private final int level;
    private final boolean town;
    private final boolean waypoint;
    private final List<String> connections;
    private final String mapName;
    // The loading screen's picture (T:worldareas LoadingScreens), or null.
    private final String loadingPicture;

    public AreaDefinition(String id, String name, int level, boolean town, boolean waypoint,
                          List<String> connections, String mapName) {
        this(id, name, level, town, waypoint, connections, mapName, null);
    }

    public AreaDefinition(String id, String name, int level, boolean town, boolean waypoint,
                          List<String> connections, String mapName, String loadingPicture) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.town = town;
        this.waypoint = waypoint;
        this.connections = List.copyOf(connections);
        this.mapName = mapName;
        this.loadingPicture = loadingPicture;
    }

    // Name of the loading picture in resources/poe/ui/loading, without extension, or null.
    public String getLoadingPicture() {
        return loadingPicture;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getLevel() {
        return level;
    }

    public boolean isTown() {
        return town;
    }

    public boolean hasWaypoint() {
        return waypoint;
    }

    // Ids of the areas this one leads to.
    public List<String> getConnections() {
        return connections;
    }

    // False for the areas whose map is not made yet.
    public boolean hasMap() {
        return mapName != null;
    }

    // Name of the map files in resources/maps, without extension.
    public String getMapName() {
        return mapName;
    }
}
