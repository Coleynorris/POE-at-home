package Exile;

import Engine.Canvas;
import Engine.StaticActor;

import java.awt.image.BufferedImage;

// An object lying or standing in a zone (plank, driftwood, barrel, boat wreck...).
// Its position is the point where it touches the ground; the picture is drawn around it.
public class Decoration extends StaticActor {
    private final BufferedImage image;
    private final int groundX;
    private final int groundY;
    private final boolean flat;
    private final int footX;
    private final int footY;
    private final int footRadiusX;
    private final int footRadiusY;
    // weed, rock or other (ZoneObjects.kindOf), for capture scenarios' counts.
    private String kind = "other";

    // anchor: the pixel of the picture that sits on the ground position.
    // flat: objects lying on the ground, which characters walk over. The others are
    //       solid: they block movement over the ground they cover (an ellipse centred
    //       at foot, relative to the ground position, with these two radii).
    public Decoration(BufferedImage image, int groundX, int groundY, int anchorX, int anchorY, boolean flat,
                      int footX, int footY, int footRadiusX, int footRadiusY) {
        this.image = image;
        this.groundX = groundX;
        this.groundY = groundY;
        this.flat = flat;
        this.footX = groundX + footX;
        this.footY = groundY + footY;
        this.footRadiusX = Math.max(1, footRadiusX);
        this.footRadiusY = Math.max(1, footRadiusY);
        moveTo(groundX - anchorX, groundY - anchorY);
        setDimensions(image.getWidth(), image.getHeight());
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.drawImage(image, x, y);
    }

    // Standing objects hide what is behind them and are hidden by what is in front.
    // Nothing can stand inside them, so the middle of their base is a safe dividing line.
    @Override
    public int getDepth() {
        return footY;
    }

    // True if a body of this radius at (worldX, worldY) would be inside a solid object.
    public boolean blocks(double worldX, double worldY, double radius) {
        if (flat) {
            return false;
        }
        double dx = (worldX - footX) / (footRadiusX + radius);
        double dy = (worldY - footY) / (footRadiusY + radius);
        return dx * dx + dy * dy < 1;
    }

    public void drawFootprint(Canvas canvas, java.awt.Paint paint) {
        if (!flat) {
            canvas.drawRectangle(footX - footRadiusX, footY - footRadiusY,
                    footRadiusX * 2, footRadiusY * 2, paint);
        }
    }

    public String getKind() {
        return kind;
    }

    void setKind(String kind) {
        this.kind = kind;
    }

    public boolean isFlat() {
        return flat;
    }

    // The footprint's centre and radii (world pixels), for capture scenarios.
    public int[] getFootprint() {
        return new int[]{footX, footY, footRadiusX, footRadiusY};
    }

    public int getGroundX() {
        return groundX;
    }

    public int getGroundY() {
        return groundY;
    }
}
