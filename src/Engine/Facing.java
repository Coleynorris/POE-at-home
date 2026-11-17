package Engine;

// The 8 directions a sprite can face.
// The order is the order of the rows in a directional sprite sheet.
public enum Facing {
    DOWN,
    DOWN_LEFT,
    LEFT,
    UP_LEFT,
    UP,
    UP_RIGHT,
    RIGHT,
    DOWN_RIGHT;

    private static final Facing[] CLOCKWISE_FROM_RIGHT = {
            RIGHT, DOWN_RIGHT, DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT
    };

    // Closest facing for a movement of (dx, dy) pixels. On screen, y grows downward.
    public static Facing fromVector(double dx, double dy) {
        double angle = Math.toDegrees(Math.atan2(dy, dx));
        int index = (int) Math.round(angle / 45.0);
        return CLOCKWISE_FROM_RIGHT[Math.floorMod(index, 8)];
    }

    // Angle of this facing in degrees, clockwise from RIGHT (y grows downward).
    public double degrees() {
        for (int i = 0; i < CLOCKWISE_FROM_RIGHT.length; i++) {
            if (CLOCKWISE_FROM_RIGHT[i] == this) {
                return i * 45.0;
            }
        }
        return 0;
    }

    public static Facing from(Direction direction) {
        return switch (direction) {
            case UP -> UP;
            case DOWN -> DOWN;
            case LEFT -> LEFT;
            case RIGHT -> RIGHT;
        };
    }
}
