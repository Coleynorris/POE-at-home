package Exile.actors;

import java.util.List;

// A group of monsters placed close together when an area instance is made. As in PoE 1,
// most packs are plain normal monsters, some are all magic, and some are normal monsters
// led by one rare. plannedSize: the size rolled for it; members may be fewer when there was no
// room to stand around its centre.
public record MonsterPack(Kind kind, double centreX, double centreY, List<Monster> members, int plannedSize) {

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

    // The kind of monster the pack is made of (every member is the same kind): "Drowned" or
    // "Sand Spitter".
    public String monsterKind() {
        return members.isEmpty() ? "" : members.get(0).getTypeName();
    }
}
