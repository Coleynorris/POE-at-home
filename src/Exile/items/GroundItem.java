package Exile.items;

// An item lying in a zone, at a world position. It belongs to the area instance, so it
// is still there when the player comes back (while the instance is cached).
public record GroundItem(Item item, double x, double y) {
}
