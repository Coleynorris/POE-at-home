package Engine;

// One row of a sprite sheet played frame by frame.
public class Animation {
    private final SpriteSheet sheet;
    private final int row;
    private final int frameCount;
    private final int updatesPerFrame;
    private boolean looping = true;

    private int currentFrame;
    private int updatesOnFrame;
    private boolean finished;

    // updatesPerFrame: how many game updates each frame stays on screen
    // (the game runs at 60 updates per second, so 6 = 10 frames per second).
    public Animation(SpriteSheet sheet, int row, int frameCount, int updatesPerFrame) {
        if (frameCount <= 0 || updatesPerFrame <= 0) {
            throw new IllegalArgumentException("Frame count and updates per frame must be positive");
        }
        this.sheet = sheet;
        this.row = row;
        this.frameCount = frameCount;
        this.updatesPerFrame = updatesPerFrame;
    }

    public void update() {
        if (finished) {
            return;
        }
        updatesOnFrame++;
        if (updatesOnFrame < updatesPerFrame) {
            return;
        }
        updatesOnFrame = 0;
        if (currentFrame < frameCount - 1) {
            currentFrame++;
        } else if (looping) {
            currentFrame = 0;
        } else {
            finished = true;
        }
    }

    public void draw(Canvas canvas, int x, int y) {
        sheet.draw(canvas, currentFrame, row, x, y);
    }

    public void draw(Canvas canvas, int x, int y, int width, int height) {
        sheet.draw(canvas, currentFrame, row, x, y, width, height);
    }

    public void reset() {
        currentFrame = 0;
        updatesOnFrame = 0;
        finished = false;
    }

    // Starts the animation from this frame instead of the first (e.g. so several characters
    // playing the same loop don't move in step).
    public void startAt(int frame) {
        setCurrentFrame(Math.floorMod(frame, frameCount), 0, false);
    }

    // A non-looping animation (attack, death) stops on its last frame.
    public void setLooping(boolean looping) {
        this.looping = looping;
    }

    public boolean isFinished() {
        return finished;
    }

    public int getCurrentFrame() {
        return currentFrame;
    }

    void setCurrentFrame(int frame, int updatesOnFrame, boolean finished) {
        this.currentFrame = frame;
        this.updatesOnFrame = updatesOnFrame;
        this.finished = finished;
    }

    int getUpdatesOnFrame() {
        return updatesOnFrame;
    }
}
