package Exile.actors;

import java.util.List;

// A group of monsters placed close together when an area instance is made. As in PoE 1,
// most packs are plain normal monsters, some are all magic, and some are normal monsters
// led by one rare. id: the game's pack Id (T:monsterpacks). plannedSize: the size rolled for it, its
// extra monsters included; members may be fewer when there was no room to stand around its centre.
// extras: how many extra monsters were rolled for it (the Coast's crabs: its large Savage Crab, 0 or 1);
// those placed are its last members.
public record MonsterPack(String id, Kind kind, double centreX, double centreY, List<Monster> members,
                          int plannedSize, int extras) {

    public enum Kind { NORMAL, MAGIC, RARE_LED }

    // One line describing the pack and its monsters as they were made (rarity, name,
    // modifiers, where they spawned), to compare two visits of the same instance.
    public String describe() {
        StringBuilder text = new StringBuilder(kind + " " + monsterKind() + " size " + members.size()
                + " at " + Math.round(centreX) + "," + Math.round(centreY) + ":");
        for (Monster monster : members) {
            text.append(" [").append(monster.getRarity()).append(' ').append(monster.getName())
                    .append(' ').append(monster.getModifierNames()).append(" @")
                    .append(Math.round(monster.getSpawnX())).append(',').append(Math.round(monster.getSpawnY()))
                    .append(']');
        }
        return text.toString();
    }

    // The kind of monster the pack is made of: "Drowned" or "Sand Spitter"; for a crab pack, whose members
    // may be of several kinds, its first member's.
    public String monsterKind() {
        return members.isEmpty() ? "" : members.get(0).getTypeName();
    }
}
