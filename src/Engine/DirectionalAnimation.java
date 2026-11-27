package Engine;

// The same animation in 8 directions: 8 consecutive rows of a sprite sheet,
// in the order of the Facing enum (DOWN first).
public class DirectionalAnimation {
    private final Animation[] animations;
    private Facing facing = Facing.DOWN;

    public DirectionalAnimation(SpriteSheet sheet, int firstRow, int frameCount, int updatesPerFrame) {
        Facing[] facings = Facing.values();
        animations = new Animation[facings.length];
        for (Facing each : facings) {
            animations[each.ordinal()] = new Animation(
                    sheet, firstRow + each.ordinal(), frameCount, updatesPerFrame);
        }
    }

    public void update() {
        current().update();
    }

    public void draw(Canvas canvas, int x, int y) {
        current().draw(canvas, x, y);
    }

    public void draw(Canvas canvas, int x, int y, int width, int height) {
        current().draw(canvas, x, y, width, height);
    }

    // Turning keeps the animation at the same frame, so walking doesn't restart.
    public void setFacing(Facing facing) {
        if (facing == this.facing) {
            return;
        }
        Animation previous = current();
        this.facing = facing;
        current().setCurrentFrame(previous.getCurrentFrame(),
                previous.getUpdatesOnFrame(), previous.isFinished());
    }

    public Facing getFacing() {
        return facing;
    }

    public void reset() {
        current().reset();
    }

    public void setLooping(boolean looping) {
        for (Animation animation : animations) {
            animation.setLooping(looping);
        }
    }

    public boolean isFinished() {
        return current().isFinished();
    }

    public int getCurrentFrame() {
        return current().getCurrentFrame();
    }

    private Animation current() {
        return animations[facing.ordinal()];
    }
}
