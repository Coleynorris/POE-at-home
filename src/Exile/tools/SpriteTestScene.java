package Exile.tools;

import Exile.actors.Creature;
import Exile.ExileGamePad;
import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.DrawQueue;
import Engine.Facing;
import Engine.MouseController;
import Engine.Scene;

import java.awt.*;
import java.util.ArrayList;

// Test zone for the sprites, the camera and the mouse: a large empty ground, one zombie
// that walks to where the left mouse button is pressed (and keeps following the cursor
// while the button is held), and eight zombies walking on the spot, one per direction.
public class SpriteTestScene extends Scene {
    private static final int WORLD_WIDTH = 4800;
    private static final int WORLD_HEIGHT = 3600;
    private static final int GRID_SIZE = 120;
    private static final Color GROUND = new Color(104, 96, 78);
    private static final Color GROUND_LINE = new Color(96, 88, 71);
    private static final Color TARGET = new Color(255, 230, 120, 160);
    // Large enough to stay readable when the game is shrunk to the 1280x720 window.
    private static final int TEXT_SIZE = 28;
    // The zombie stops when it is this close to where it is going.
    private static final double ARRIVAL_DISTANCE = 6;

    private final ExileGamePad gamePad;
    private final MouseController mouse;
    private final Camera camera = new Camera();
    private final DrawQueue drawQueue = new DrawQueue();
    private final ArrayList<Creature> samples = new ArrayList<>();
    private Creature player;
    private boolean hasTarget;
    private double targetX;
    private double targetY;

    public SpriteTestScene(ExileGamePad gamePad, MouseController mouse) {
        this.gamePad = gamePad;
        this.mouse = mouse;
    }

    @Override
    public void load() {
        camera.setWorldSize(WORLD_WIDTH, WORLD_HEIGHT);
        player = new Creature(WORLD_WIDTH / 2.0, WORLD_HEIGHT / 2.0);
        player.load();

        Facing[] facings = Facing.values();
        int spacing = Config.GAME_WIDTH / (facings.length + 1);
        int left = WORLD_WIDTH / 2 - Config.GAME_WIDTH / 2;
        for (int i = 0; i < facings.length; i++) {
            Creature sample = new Creature(left + spacing * (i + 1), WORLD_HEIGHT / 2.0 - 300);
            sample.load();
            sample.setState(Creature.State.WALK);
            sample.face(facings[i]);
            samples.add(sample);
        }
        camera.centerOn(player.getFeetX(), player.getFeetY());
    }

    @Override
    public void update() {
        updateActions();
        updateMovement();
        player.update();
        for (Creature sample : samples) {
            sample.update();
        }
        camera.centerOn(player.getFeetX(), player.getFeetY());
    }

    @Override
    public void draw(Canvas canvas) {
        camera.apply(canvas);
        drawGround(canvas);
        if (hasTarget) {
            canvas.drawCircle((int) targetX - 8, (int) targetY - 8, 16, TARGET);
        }
        drawQueue.addAll(samples);
        drawQueue.add(player);
        drawQueue.draw(canvas);
        drawLabels(canvas);
        camera.reset(canvas);
        drawHud(canvas);
    }

    private void updateActions() {
        if (gamePad.isDiePressed()) {
            player.die();
        }
        if (gamePad.isRevivePressed()) {
            player.revive();
        }
        if (gamePad.isFlinchPressed()) {
            player.flinch();
        }
        if (gamePad.isAttackPressed() && player.canAct()) {
            // Attack toward the cursor, and stop walking.
            player.face(Facing.fromVector(cursorWorldX() - player.getFeetX(),
                    cursorWorldY() - player.getFeetY()));
            player.attack();
            hasTarget = false;
        }
    }

    // A press sets where to go; holding the button keeps moving that point with the cursor.
    private void updateMovement() {
        if (mouse.isLeftPressed()) {
            targetX = Math.max(0, Math.min(WORLD_WIDTH, cursorWorldX()));
            targetY = Math.max(0, Math.min(WORLD_HEIGHT, cursorWorldY()));
            hasTarget = true;
        }
        if (!hasTarget) {
            player.move(0, 0);
            return;
        }
        double dx = targetX - player.getFeetX();
        double dy = targetY - player.getFeetY();
        if (Math.hypot(dx, dy) <= ARRIVAL_DISTANCE) {
            hasTarget = false;
            player.move(0, 0);
            return;
        }
        player.move(dx, dy);
    }

    private double cursorWorldX() {
        return camera.toWorldX(mouse.getX());
    }

    private double cursorWorldY() {
        return camera.toWorldY(mouse.getY());
    }

    // Only the part of the ground that is on screen is drawn.
    private void drawGround(Canvas canvas) {
        int left = camera.getX();
        int top = camera.getY();
        canvas.drawRectangle(left, top, Config.GAME_WIDTH, Config.GAME_HEIGHT, GROUND);
        for (int x = left - left % GRID_SIZE; x < left + Config.GAME_WIDTH; x += GRID_SIZE) {
            canvas.drawRectangle(x, top, 2, Config.GAME_HEIGHT, GROUND_LINE);
        }
        for (int y = top - top % GRID_SIZE; y < top + Config.GAME_HEIGHT; y += GRID_SIZE) {
            canvas.drawRectangle(left, y, Config.GAME_WIDTH, 2, GROUND_LINE);
        }
    }

    private void drawLabels(Canvas canvas) {
        canvas.setFontSize(TEXT_SIZE);
        Facing[] facings = Facing.values();
        for (int i = 0; i < samples.size(); i++) {
            Creature sample = samples.get(i);
            canvas.drawString((int) sample.getFeetX() - 70, (int) sample.getFeetY() + 60,
                    facings[i].name(), Color.WHITE);
        }
    }

    private void drawHud(Canvas canvas) {
        canvas.setFontSize(TEXT_SIZE);
        canvas.drawString(20, 40, "Left click (hold): move    Space: attack    H: flinch    "
                + "K: die    R: revive", Color.WHITE);
        canvas.drawString(20, 80, "F: full screen    G: debug boxes    L: reload zone    Esc: quit", Color.WHITE);
        canvas.drawString(20, 120, "state " + player.getState() + "    facing " + player.getFacing()
                + "    position " + (int) player.getFeetX() + ", " + (int) player.getFeetY(), Color.WHITE);
    }
}
