package Exile.world;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// What stops what, as a table rather than checks spread through the code. Three layers:
//   TERRAIN     the zone's solid ground: walls, cliffs, the map's edge;
//   CREATURE    what walks (the player, monsters);
//   PROJECTILE  what flies (Fireball). As in PoE it crosses water and low ground and is
//               stopped by walls and cliffs (https://www.poewiki.net/wiki/Projectile).
// Each layer lists the map tiles (ZoneMap) it can't enter; OUTSIDE stands for anything
// off the map. Creature against creature is not blocked yet (a later slice).
public final class CollisionRules {
    public enum Layer { TERRAIN, CREATURE, PROJECTILE }

    // Who fired a projectile: it can only hit the other side.
    public enum Side { PLAYER, MONSTER }

    // Not a tile of any map file: a position off the map.
    public static final char OUTSIDE = ' ';

    // Tile kinds in the order the notes print them.
    public static final List<Character> TILE_KINDS = List.of(ZoneMap.FLOOR, ZoneMap.SPAWN, ZoneMap.EXIT,
            ZoneMap.WATER, ZoneMap.ROCK, OUTSIDE);

    private static final Map<Layer, Set<Character>> BLOCKED_BY = new EnumMap<>(Layer.class);

    static {
        BLOCKED_BY.put(Layer.TERRAIN, Set.of(ZoneMap.ROCK, OUTSIDE));
        // The walking rule as it always was (ZoneMap.isWalkable): floor, spawn and exit only.
        BLOCKED_BY.put(Layer.CREATURE, Set.of(ZoneMap.ROCK, ZoneMap.WATER, OUTSIDE));
        BLOCKED_BY.put(Layer.PROJECTILE, Set.of(ZoneMap.ROCK, OUTSIDE));
    }

    private CollisionRules() {
    }

    // Does a tile of this kind (a ZoneMap tile, or OUTSIDE) stop something on this layer?
    public static boolean blocks(Layer layer, char tile) {
        return BLOCKED_BY.get(layer).contains(tile);
    }

    // The same at a world position of the zone (anything off the map is OUTSIDE).
    public static boolean blocksAt(Layer layer, ZoneMap map, double worldX, double worldY) {
        return blocks(layer, kindAt(map, worldX, worldY));
    }

    // The tile kind at a world position, OUTSIDE off the map.
    public static char kindAt(ZoneMap map, double worldX, double worldY) {
        if (worldX < 0 || worldY < 0 || worldX >= map.getWorldWidth() || worldY >= map.getWorldHeight()) {
            return OUTSIDE;
        }
        return map.tileAt(worldX, worldY);
    }

    // Does a projectile fired by `shooter` stop on (hit) a creature of side `target`?
    // Never its own side: the player's shots pass the player, monster shots pass monsters.
    public static boolean hits(Side shooter, Side target) {
        return shooter != target;
    }

    // A name for the notes.
    public static String kindName(char tile) {
        return switch (tile) {
            case ZoneMap.FLOOR -> "FLOOR";
            case ZoneMap.SPAWN -> "SPAWN";
            case ZoneMap.EXIT -> "EXIT";
            case ZoneMap.WATER -> "WATER";
            case ZoneMap.ROCK -> "ROCK";
            case OUTSIDE -> "outside the map";
            default -> "'" + tile + "'";
        };
    }
}
