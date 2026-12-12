package Exile.world;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

// The character's waypoints (TODO D08): the areas whose waypoint it has activated, and the
// areas it has entered at least once. Kept with the quest flags (InstanceCache), so it lasts
// from zone to zone; two plain sets of area ids, kept in the save file (CharacterSave).
// A town's waypoint is activated the first time the character enters the town (W:Waypoint,
// unverified); every other waypoint is activated by a click on its stone (ZoneScene.useWaypoint).
public class WaypointState {
    private final Set<String> activated = new LinkedHashSet<>();
    private final Set<String> entered = new LinkedHashSet<>();
    // Read-only views made once, so callers always see the same objects.
    private final Set<String> activatedView = Collections.unmodifiableSet(activated);
    private final Set<String> enteredView = Collections.unmodifiableSet(entered);

    // The character enters an area (ExileGame.enter).
    public void enter(AreaDefinition area) {
        entered.add(area.getId());
        if (area.isTown() && area.hasWaypoint()) {
            activated.add(area.getId());
        }
    }

    // Loading a saved character (CharacterSave): an area it had entered.
    public void restoreEntered(String areaId) {
        entered.add(areaId);
    }

    // The area's waypoint is activated for good.
    public void activate(String areaId) {
        activated.add(areaId);
    }

    public boolean isActivated(String areaId) {
        return activated.contains(areaId);
    }

    public boolean hasEntered(String areaId) {
        return entered.contains(areaId);
    }

    // Ids of the activated waypoint areas, in the order they were activated.
    public Set<String> getActivated() {
        return activatedView;
    }

    // Ids of the areas entered, in the order they were first entered.
    public Set<String> getEntered() {
        return enteredView;
    }
}
