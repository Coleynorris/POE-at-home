package Exile.actors;

import Engine.Canvas;
import Engine.Config;
import Engine.Facing;
import Engine.StaticActor;

import java.awt.*;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;

// A character drawn with sprite sheets rendered from the game's models (a zombie by default).
// Its position (feetX, feetY) is the point on the ground between its feet.
public class Creature extends StaticActor {

    // SPECIAL: a creature's own action played once (Hillock pulling the sword out of his
    // shoulder); creatures with no sheet for it use their idle one.
    public enum State { IDLE, WALK, ATTACK, FLINCH, DEATH, SPECIAL }

    // Sprite sheets of each state, in State order (IDLE, WALK, ATTACK, FLINCH, DEATH[, SPECIAL]).
    public static final String[] ZOMBIE_SHEETS = {"poe/zombie/zombie_idle", "poe/zombie/zombie_walk1",
            "poe/zombie/zombie_attack1", "poe/zombie/zombie_flinch", "poe/zombie/zombie_death"};
    // World pixels per update of a Drowned: the player's base speed scaled by the game
    // files' speeds (MonsterVarieties r1219 MovementSpeed 8 against the player's
    // Pathfinding base_speed 37, Player.BASE_SPEED_UNITS). Other kinds set their own.
    public static final int DROWNED_SPEED_UNITS = 8;
    public static final double WALK_SPEED = Player.BASE_SPEED * DROWNED_SPEED_UNITS / Player.BASE_SPEED_UNITS;
    // A stun lasts 350 ms (TODO rule R2, poewiki "Stun"): the flinch sheet is played at the
    // speed that fits it in that time, whatever its frame count (the Drowned's 11 frames
    // would last 1.1 s as rendered, the Marauder's 5 frames 0.5 s).
    public static final int STUN_UPDATES = 21;
    // How fast the facing follows a change of direction (1 = at once).
    private static final double TURN_RATE = 0.15;
    // The facing only changes once the heading is this many degrees past the middle
    // between two facings, so a heading close to that middle doesn't flip back and forth.
    private static final double TURN_MARGIN = 12;
    // Size of the ground area the zombie stands on, used for its bounds and draw order.
    private static final int FOOTPRINT_WIDTH = 44;
    private static final int FOOTPRINT_HEIGHT = 22;

    private final EnumMap<State, ActorSprite> sprites = new EnumMap<>(State.class);
    private final String[] sheets;
    private Color light;
    private State state = State.IDLE;
    private Facing facing = Facing.DOWN;
    private double feetX;
    private double feetY;
    private double speed = WALK_SPEED;
    // Recent direction of movement, averaged, so the facing doesn't flicker when the
    // direction changes a little from one update to the next (sliding along a wall).
    private double headingX;
    private double headingY;
    // Updates spent in the current state.
    private int stateUpdates;
    // Speed of the current animation (1 = as rendered); attacks play faster or slower to
    // match the attack or cast speed of the skill.
    private double animationRate = 1;
    private double animationCarry;
    // A swing played unevenly (the player's): the attack sheet's frame on which the blow is down,
    // and the share of the swing's time the blow lands at; -1 = the sheet plays evenly. Steps
    // the attack sheet has taken since the swing began.
    private int contactFrame = -1;
    private double contactTimeShare;
    private int sheetSteps;
    // Which way (1 or -1) the creature last turned to glide along an obstacle.
    private int slideSide = 1;

    public Creature(double feetX, double feetY) {
        this(feetX, feetY, ZOMBIE_SHEETS);
    }

    // sheets: one sprite sheet per state, in State order.
    public Creature(double feetX, double feetY, String[] sheets) {
        this.sheets = sheets;
        setDimensions(FOOTPRINT_WIDTH, FOOTPRINT_HEIGHT);
        placeAt(feetX, feetY);
    }

    public void load() {
        load(null);
    }

    // light: the zone's ambient tint, or null.
    public void load(Color light) {
        this.light = light;
        for (State each : State.values()) {
            String sheet = each.ordinal() < sheets.length ? sheets[each.ordinal()] : sheets[State.IDLE.ordinal()];
            sprites.put(each, new ActorSprite(sheet, light));
        }
    }

    public Color getLight() {
        return light;
    }

    // Keys (ActorSprite.sheetKey) of every sheet this creature loads or may load later,
    // so the zone it lives in knows what to let go when it is dropped. Call after load().
    public Set<String> getSheetKeys() {
        Set<String> keys = new HashSet<>();
        for (String sheet : sheets) {
            keys.add(ActorSprite.sheetKey(sheet, light));
        }
        return keys;
    }

    // Changes the sprite sheet of one state (another attack, another form). Sheets are
    // loaded once and shared, so this is cheap after the first time.
    protected void useSheet(State state, String sheet) {
        ActorSprite sprite = new ActorSprite(sheet, light);
        sprite.setFacing(facing);
        sprites.put(state, sprite);
    }

    // Puts an animation already made in place of a state's (the player's bow shot over its swing): nothing is
    // loaded or made, so it can be switched before every use.
    protected void useSprite(State state, ActorSprite sprite) {
        sprite.setFacing(facing);
        sprites.put(state, sprite);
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
        placeAt(feetX + dx / length * getSpeed(), feetY + dy / length * getSpeed());
        if (state != State.WALK) {
            headingX = dx / length;
            headingY = dy / length;
        } else {
            headingX += (dx / length - headingX) * TURN_RATE;
            headingY += (dy / length - headingY) * TURN_RATE;
        }
        if (state != State.WALK || isClearlyPast(headingX, headingY)) {
            face(Facing.fromVector(headingX, headingY));
        }
        setState(State.WALK);
    }

    // True if the heading is far enough from the current facing to turn to another one.
    private boolean isClearlyPast(double x, double y) {
        double angle = Math.toDegrees(Math.atan2(y, x));
        double away = Math.abs(((angle - facing.degrees()) % 360 + 540) % 360 - 180);
        return away > 22.5 + TURN_MARGIN;
    }

    // Stands still (unless attacking, flinching or dead).
    public void stop() {
        if (!isBusy()) {
            setState(State.IDLE);
        }
    }

    public void setSpeed(double speed) {
        this.speed = speed;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isDead() {
        return state == State.DEATH;
    }

    public void attack() {
        playOnce(State.ATTACK);
    }

    public void flinch() {
        playOnce(State.FLINCH);
    }

    // A stun played from its start even over a swing or a flinch already playing, `times` as long as
    // the flinch animation (1: the usual stun). Not when dead.
    protected void playStun(double times) {
        if (isDead()) {
            return;
        }
        // Through IDLE, so a flinch already playing starts over.
        setState(State.IDLE);
        setState(State.FLINCH);
        animationRate = flinchRate() / Math.max(1, times);
    }

    // Speed of the flinch animation that makes it last one stun (STUN_UPDATES).
    private double flinchRate() {
        return sprites.get(State.FLINCH).getDuration() / (double) STUN_UPDATES;
    }

    public void special() {
        playOnce(State.SPECIAL);
    }

    // Plays the special action at a given speed (0.5 = half as fast), if free to act.
    public void special(double rate) {
        if (!isBusy()) {
            setState(State.SPECIAL);
            animationRate = Math.max(0.2, rate);
        }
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

    // The swing lands its blow at `timeShare` of its time with `frame` of the attack sheet shown:
    // the wind-up (the frames before it) plays over that share, the follow-through over the rest.
    protected void setAttackContact(int frame, double timeShare) {
        contactFrame = frame;
        contactTimeShare = timeShare;
    }

    public void update() {
        stateUpdates++;
        ActorSprite sprite = sprites.get(state);
        if (state == State.ATTACK && contactFrame > 0 && contactFrame < sprite.getFrameCount()) {
            // The sheet is stepped to where this share of the swing's time puts it, so the frame
            // with the blow down starts on the very update the blow lands.
            int duration = sprite.getDuration();
            double time = Math.min(1, stateUpdates * animationRate / duration);
            double frameShare = contactFrame / (double) sprite.getFrameCount();
            double shown = time < contactTimeShare ? time / contactTimeShare * frameShare
                    : frameShare + (time - contactTimeShare) / (1 - contactTimeShare) * (1 - frameShare);
            int wanted = (int) Math.floor(shown * duration + 1e-9);
            while (sheetSteps < wanted) {
                sprite.update();
                sheetSteps++;
            }
        } else {
            animationCarry += animationRate;
            while (animationCarry >= 1) {
                sprite.update();
                animationCarry -= 1;
            }
        }
        boolean playedOnce = state == State.ATTACK || state == State.FLINCH || state == State.SPECIAL;
        if (playedOnce && sprite.isFinished()) {
            setState(State.IDLE);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        ActorSprite sprite = sprites.get(state);
        int drawX = (int) Math.round(feetX);
        int drawY = (int) Math.round(feetY - getLift());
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

    // How high above its feet the picture is drawn (px): 0, unless it is in the air (a jump).
    public double getLift() {
        return 0;
    }

    // How far above the feet the top of its standing picture is (world pixels): the tallest
    // frame of its idle animation, the same whatever it is doing, so a bar over its head
    // doesn't bob with the walk or the swing.
    public int getHeadHeight() {
        return sprites.get(State.IDLE).getTallestHeadHeight();
    }

    // How tall the picture drawn now is, feet to top of head (world pixels).
    public int getShownHeight() {
        return sprites.get(state).getShownHeight();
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
        stateUpdates = 0;
        animationRate = state == State.FLINCH ? flinchRate() : 1;
        animationCarry = 0;
        sheetSteps = 0;
        ActorSprite sprite = sprites.get(state);
        sprite.reset();
        sprite.setFacing(facing);
    }

    // Plays the attack animation at a given speed (2 = twice as fast), if free to act.
    public void playAttack(double rate) {
        if (!isBusy()) {
            setState(State.ATTACK);
            animationRate = Math.max(0.2, rate);
        }
    }

    // How far the current animation has played (0 to 1), taking its speed into account.
    public double getStateProgress() {
        return stateUpdates * animationRate / sprites.get(state).getDuration();
    }

    public int getStateUpdates() {
        return stateUpdates;
    }

    // Updates the animation of a state takes to play once.
    public int getStateDuration(State state) {
        return sprites.get(state).getDuration();
    }

    // The frame of the current animation shown now, and the frame count of a state's sheet.
    public int getCurrentFrame() {
        return sprites.get(state).getCurrentFrame();
    }

    public int getFrameCount(State state) {
        return sprites.get(state).getFrameCount();
    }

    // The animation a state plays (capture scenarios measure its frames).
    public ActorSprite getSprite(State state) {
        return sprites.get(state);
    }

    public int getSlideSide() {
        return slideSide;
    }

    public void setSlideSide(int slideSide) {
        this.slideSide = slideSide;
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
        return state == State.ATTACK || state == State.FLINCH || state == State.DEATH || state == State.SPECIAL;
    }
}
