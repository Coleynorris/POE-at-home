package Exile.world;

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
    private String name = "";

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
        canvas.drawImage(rockMassImage == null || Terrain.invisibleWallsLook() ? image : rockMassImage, x, y);
    }

    // Spec 115: an object standing on an inner obstacle is part of its dark rock mass, drawn with
    // this copy of its picture (ZoneObjects); null for the others. The capture switch
    // Terrain.invisibleWallsLook shows the picture of before.
    private BufferedImage rockMassImage;

    BufferedImage getImage() {
        return image;
    }

    void setRockMassImage(BufferedImage rockMassImage) {
        this.rockMassImage = rockMassImage;
    }

    // Standing objects hide what is behind them and are hidden by what is in front.
    // Nothing can stand inside them, so the middle of their base is a safe dividing line.
    @Override
    public int getDepth() {
        return footY;
    }

    // True if a body of this radius at (worldX, worldY) would be inside a solid object.
    // trimmed (spec 115): only where the picture is drawn over the footprint point the body
    // touches (footDrawn); the footprint's ellipse reaches past an object's outline in places
    // (a boat seen at an angle), which stopped the player on open sand. Off: as before.
    public boolean blocks(double worldX, double worldY, double radius, boolean trimmed) {
        if (flat) {
            return false;
        }
        double dx = (worldX - footX) / (footRadiusX + radius);
        double dy = (worldY - footY) / (footRadiusY + radius);
        if (dx * dx + dy * dy >= 1) {
            return false;
        }
        return !trimmed || footDrawn == null || isFootDrawnAt(worldX, worldY);
    }

    // Spec 115: where the footprint lies under the picture, on a grid of FOOT_STEP px over the
    // footprint's box (row by row): true where an opaque pixel (alpha at least half) lies within
    // FOOT_REACH px (a square around the point). The same for every decoration of a sprite.
    static final int FOOT_STEP = 4;
    static final int FOOT_REACH = 12;
    private boolean[] footDrawn;

    static boolean[] drawnFootprint(BufferedImage image, int anchorX, int anchorY, int footX, int footY,
                                    int footRadiusX, int footRadiusY) {
        int width = image.getWidth();
        int height = image.getHeight();
        // Opaque pixels counted over every rectangle from the top-left corner (summed area).
        int[] sums = new int[(width + 1) * (height + 1)];
        for (int y = 0; y < height; y++) {
            int row = 0;
            for (int x = 0; x < width; x++) {
                row += (image.getRGB(x, y) >>> 24) >= 128 ? 1 : 0;
                sums[(y + 1) * (width + 1) + x + 1] = sums[y * (width + 1) + x + 1] + row;
            }
        }
        int radiusX = Math.max(1, footRadiusX);
        int radiusY = Math.max(1, footRadiusY);
        int columns = 2 * radiusX / FOOT_STEP + 1;
        int rows = 2 * radiusY / FOOT_STEP + 1;
        boolean[] grid = new boolean[columns * rows];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                // The grid point in picture pixels (the ground point sits on the anchor).
                int px = footX - radiusX + c * FOOT_STEP + anchorX;
                int py = footY - radiusY + r * FOOT_STEP + anchorY;
                int left = Math.max(0, px - FOOT_REACH);
                int top = Math.max(0, py - FOOT_REACH);
                int right = Math.min(width, px + FOOT_REACH + 1);
                int bottom = Math.min(height, py + FOOT_REACH + 1);
                if (left < right && top < bottom) {
                    int count = sums[bottom * (width + 1) + right] - sums[top * (width + 1) + right]
                            - sums[bottom * (width + 1) + left] + sums[top * (width + 1) + left];
                    grid[r * columns + c] = count > 0;
                }
            }
        }
        return grid;
    }

    void setFootDrawn(boolean[] grid) {
        footDrawn = grid;
    }

    // False when no part of the footprint lies under the picture.
    public boolean hasDrawnFootprint() {
        if (footDrawn == null) {
            return true;
        }
        for (boolean drawn : footDrawn) {
            if (drawn) {
                return true;
            }
        }
        return false;
    }

    // True if the picture is drawn over the footprint point nearest a world point (the point
    // itself when it is inside the footprint), read from footDrawn; true when it has none.
    public boolean isFootDrawnAt(double worldX, double worldY) {
        if (footDrawn == null) {
            return true;
        }
        double dx = (worldX - footX) / footRadiusX;
        double dy = (worldY - footY) / footRadiusY;
        double length = Math.sqrt(dx * dx + dy * dy);
        double touchX = length <= 1 ? worldX : footX + (worldX - footX) / length;
        double touchY = length <= 1 ? worldY : footY + (worldY - footY) / length;
        int columns = 2 * footRadiusX / FOOT_STEP + 1;
        int rows = 2 * footRadiusY / FOOT_STEP + 1;
        int column = (int) Math.round((touchX - (footX - footRadiusX)) / FOOT_STEP);
        int row = (int) Math.round((touchY - (footY - footRadiusY)) / FOOT_STEP);
        column = Math.max(0, Math.min(columns - 1, column));
        row = Math.max(0, Math.min(rows - 1, row));
        return footDrawn[row * columns + column];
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

    // The sprite's name in its set (for the blocked-cell audit's notes).
    public String getName() {
        return name;
    }

    void setName(String name) {
        this.name = name;
    }

    // True if the picture covers a world point: an opaque pixel (alpha at least half) within
    // `reach` world pixels of it (capture scenarios).
    public boolean isDrawnNear(double worldX, double worldY, int reach) {
        int centreX = (int) Math.floor(worldX) - x;
        int centreY = (int) Math.floor(worldY) - y;
        for (int py = Math.max(0, centreY - reach); py <= Math.min(image.getHeight() - 1, centreY + reach); py++) {
            for (int px = Math.max(0, centreX - reach); px <= Math.min(image.getWidth() - 1, centreX + reach); px++) {
                if ((px - centreX) * (px - centreX) + (py - centreY) * (py - centreY) <= reach * reach
                        && (image.getRGB(px, py) >>> 24) >= 128) {
                    return true;
                }
            }
        }
        return false;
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
