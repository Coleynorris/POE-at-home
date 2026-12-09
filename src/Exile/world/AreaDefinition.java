package Exile.world;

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
    // The town a portal from this area leads to (T:worldareas ParentTown_WorldAreasKey), or null.
    private final String parentTown;
    // The area forbids portals: the area mod MapNoPortals in T:worldareas ModsKeys (row 5, the
    // Strand; T:mods r12738).
    private final boolean noPortals;

    public AreaDefinition(String id, String name, int level, boolean town, boolean waypoint,
                          List<String> connections, String mapName) {
        this(id, name, level, town, waypoint, connections, mapName, null);
    }

    public AreaDefinition(String id, String name, int level, boolean town, boolean waypoint,
                          List<String> connections, String mapName, String loadingPicture) {
        this(id, name, level, town, waypoint, connections, mapName, loadingPicture, null, false);
    }

    public AreaDefinition(String id, String name, int level, boolean town, boolean waypoint,
                          List<String> connections, String mapName, String loadingPicture,
                          String parentTown, boolean noPortals) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.town = town;
        this.waypoint = waypoint;
        this.connections = List.copyOf(connections);
        this.mapName = mapName;
        this.loadingPicture = loadingPicture;
        this.parentTown = parentTown;
        this.noPortals = noPortals;
    }

    // The same area played on another map (capture scenarios: a test map standing in for an
    // area whose real map isn't built yet).
    public AreaDefinition withMap(String otherMap) {
        return new AreaDefinition(id, name, level, town, waypoint, connections, otherMap, loadingPicture,
                parentTown, noPortals);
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

    // The id of the town a portal opened here leads to, or null (a town has none).
    public String getParentTown() {
        return parentTown;
    }

    public boolean hasNoPortals() {
        return noPortals;
    }
}
