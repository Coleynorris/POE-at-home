package Exile.effects;

import Engine.Canvas;

import java.awt.Color;

// How a monster's shot looks in flight (placeholder looks, no game art): a ball at about mouth height with its
// shadow on the ground under it, so it reads as in the air. The Sand Spitter's spit is a ball of sand; the
// Cannibals' rock (spec 146) is a grey-brown stone of the same size, height and shadow.
public enum MonsterShotLook {
    SAND(new Color(140, 105, 60), new Color(205, 170, 115)),
    STONE(new Color(95, 86, 76), new Color(150, 138, 122));

    private static final int FLIGHT_HEIGHT = 30;
    private static final int SIZE = 20;
    private static final int CORE_SIZE = 12;
    private static final Color SHADOW = new Color(0, 0, 0, 70);

    private final Color outer;
    private final Color inner;

    MonsterShotLook(Color outer, Color inner) {
        this.outer = outer;
        this.inner = inner;
    }

    // Drawn in world coordinates: (x, groundY) is the shot's point on the ground.
    void draw(Canvas canvas, int x, int groundY) {
        canvas.drawArc(x - SIZE / 2, groundY - SIZE / 4, SIZE, SIZE / 2, 0, 360, SHADOW);
        int y = groundY - FLIGHT_HEIGHT;
        canvas.drawCircle(x - SIZE / 2, y - SIZE / 2, SIZE, outer);
        canvas.drawCircle(x - CORE_SIZE / 2 - 2, y - CORE_SIZE / 2 - 2, CORE_SIZE, inner);
    }
}
