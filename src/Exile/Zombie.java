package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.Facing;
import Engine.StaticActor;

import java.awt.*;
import java.util.EnumMap;

// A zombie drawn with the sprite sheets rendered from the game's model.
// Its position (feetX, feetY) is the point on the ground between its feet.
public class Zombie extends StaticActor {

    public enum State { IDLE, WALK, ATTACK, FLINCH, DEATH }

    private static final String SPRITES = "poe/zombie/zombie_";
    private static final double WALK_SPEED = 1.0;
    // Size of the ground area the zombie stands on, used for its bounds and draw order.
    private static final int FOOTPRINT_WIDTH = 44;
    private static final int FOOTPRINT_HEIGHT = 22;

    private final EnumMap<State, ActorSprite> sprites = new EnumMap<>(State.class);
    private State state = State.IDLE;
    private Facing facing = Facing.DOWN;
    private double feetX;
    private double feetY;

    public Zombie(double feetX, double feetY) {
        setDimensions(FOOTPRINT_WIDTH, FOOTPRINT_HEIGHT);
        placeAt(feetX, feetY);
    }

    public void load() {
        sprites.put(State.IDLE, new ActorSprite(SPRITES + "idle"));
        sprites.put(State.WALK, new ActorSprite(SPRITES + "walk1"));
        sprites.put(State.ATTACK, new ActorSprite(SPRITES + "attack1"));
        sprites.put(State.FLINCH, new ActorSprite(SPRITES + "flinch"));
        sprites.put(State.DEATH, new ActorSprite(SPRITES + "death"));
    }

    // Moves toward (dx, dy), any angle. Does nothing while attacking, flinching or dead.
    public void move(double dx, double dy) {
        if (isBusy()) {
            return;
        }
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            setState(State.IDLE);
            return;
        }
        placeAt(feetX + dx / length * WALK_SPEED, feetY + dy / length * WALK_SPEED);
        face(Facing.fromVector(dx, dy));
        setState(State.WALK);
    }

    public void attack() {
        playOnce(State.ATTACK);
    }

    public void flinch() {
        playOnce(State.FLINCH);
    }

    public void die() {
        if (state != State.DEATH) {
            setState(State.DEATH);
        }
    }

    public void revive() {
        if (state == State.DEATH) {
            setState(State.IDLE);
        }
    }

    public void update() {
        ActorSprite sprite = sprites.get(state);
        sprite.update();
        boolean playedOnce = state == State.ATTACK || state == State.FLINCH;
        if (playedOnce && sprite.isFinished()) {
            setState(State.IDLE);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        ActorSprite sprite = sprites.get(state);
        int drawX = (int) Math.round(feetX);
        int drawY = (int) Math.round(feetY);
        if (Config.DEBUG) {
            canvas.drawRectangle(drawX - sprite.getAnchorX(), drawY - sprite.getAnchorY(),
                    sprite.getFrameWidth(), sprite.getFrameHeight(), new Color(255, 255, 255, 30));
            canvas.drawRectangle(this, new Color(0, 120, 255, 90));
        }
        sprite.draw(canvas, drawX, drawY);
        if (Config.DEBUG) {
            canvas.drawCircle(drawX - 3, drawY - 3, 6, Color.RED);
        }
    }

    public void face(Facing facing) {
        this.facing = facing;
        sprites.get(state).setFacing(facing);
    }

    public void placeAt(double feetX, double feetY) {
        this.feetX = feetX;
        this.feetY = feetY;
        moveTo((int) Math.round(feetX) - FOOTPRINT_WIDTH / 2,
                (int) Math.round(feetY) - FOOTPRINT_HEIGHT / 2);
    }

    public void setState(State state) {
        if (state == this.state) {
            return;
        }
        this.state = state;
        ActorSprite sprite = sprites.get(state);
        sprite.reset();
        sprite.setFacing(facing);
    }

    public State getState() {
        return state;
    }

    public Facing getFacing() {
        return facing;
    }

    public double getFeetX() {
        return feetX;
    }

    public double getFeetY() {
        return feetY;
    }

    // Draw order follows the feet, not the top of the picture.
    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    // False while an attack or flinch is playing, or when dead.
    public boolean canAct() {
        return !isBusy();
    }

    private void playOnce(State state) {
        if (!isBusy()) {
            setState(state);
        }
    }

    private boolean isBusy() {
        return state == State.ATTACK || state == State.FLINCH || state == State.DEATH;
    }
}
