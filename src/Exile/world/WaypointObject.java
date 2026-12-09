package Exile.world;

import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

// An area's waypoint: the round stone disc with its carved ring, standing where the map's
// "waypoint=x,y" mark is (ZoneScene). The player walks to it and clicks it to open the world
// panel; "Waypoint" shows over it on hover and it lights up like the stash. It is a floor
// 14 cm high, so it is drawn on the ground under the characters, but its ring blocks walking
// like the other solid objects. Every area whose map has the mark gets one.
public class WaypointObject extends Container {
    public static final String ID = "Waypoint";
    // The picture: the game's waypoint platform, mesh Art/Models/Terrain/Beach/
    // beach_waypoint_v01_01.fmt (2.49 x 2.50 x 0.14 m, its bounding box), with the colour
    // texture of the town's own waypoint material (Art/Textures/Environment/Act3/waypointc.mat
    // -> waypoint_colour_DXT5.dds, named by the town tile beachencampment_v01_01.tgt; the beach
    // mesh's material waypointbeachc.mat uses the same normal map, so the same UV layout).
    // Rendered like the beach objects (make_doodad_sprites.py, 80 px per metre, camera 45
    // degrees above the ground), turned 45 degrees as the game's camera sees the world grid.
    public static final String ART = "poe/doodads/waypoints/beach_waypoint_v01_01.png";
    // The pixel of the render on the platform's centre (sprites.txt of the render).
    private static final int[] RENDER_ANCHOR = {125, 88};
    private static final double RENDER_PIXELS_PER_METRE = 80;
    // The carved stone ring on the render: 170 px across (1.06 m radius) and 122 px deep (seen
    // from 45 degrees above), measured on the picture; with its raised rim, 174 x 124 px.
    private static final double RING_RADIUS_X = 85;
    private static final double RING_RADIUS_Y = 61;
    private static final double DISC_RADIUS_X = 87;
    private static final double DISC_RADIUS_Y = 62;
    // Only the round disc is kept: the beach mesh's square paving around it is not part of the
    // town's waypoint, which is a round stone (wiki Waypoint.png; review of attempt 1).
    // Drawn at the characters' scale, not the beach objects' 80 px per metre: the player's
    // sprite stands 107 px to the head, about 61 px per metre for a 1.75 m man (unverified),
    // so the disc is 0.76 of the render, 132 px across: about twice the player's width, as the
    // real waypoint next to a character (wiki Waypoint.png).
    public static final double SCALE = 0.76;
    // The glow ring of the town's own waypoint mesh, Art/Models/Terrain/Beach/BeachTown_v2/
    // beachencampment_v01_01_v2_waypoint1.fmt (shape wp_meshShape, material
    // transparentobjectsc.mat): a flat band from 0.48 to 0.56 m around the centre (its
    // vertices). The game lights it with an animated blue effect (Metadata/Terrain/Doodads/
    // Waypoints/Effects, not drawn); a still blue light on that band keeps the stone
    // recognisable. The blue is read from gameplay pictures (unverified).
    public static final double GLOW_INNER_METRES = 0.48;
    public static final double GLOW_OUTER_METRES = 0.56;
    private static final int[] GLOW = {70, 150, 255};
    // The pixel of the picture on the platform's centre, and the ground it blocks: the carved
    // ring, both at the drawn scale.
    private static final int[] ANCHOR = {(int) Math.round(DISC_RADIUS_X * SCALE), (int) Math.round(DISC_RADIUS_Y * SCALE)};
    public static final int FOOT_RADIUS_X = (int) Math.round(RING_RADIUS_X * SCALE);
    public static final int FOOT_RADIUS_Y = (int) Math.round(RING_RADIUS_Y * SCALE);
    // Mesh size in metres (its .fmt bounding box), for the capture notes.
    public static final double[] MODEL_SIZE_METRES = {2.49, 2.50, 0.14};
    public static final String MESH = "Art/Models/Terrain/Beach/beach_waypoint_v01_01.fmt";
    public static final String TEXTURE = "Art/Textures/Environment/Act3/waypoint_colour_DXT5.dds";
    public static final String GLOW_MESH = "Art/Models/Terrain/Beach/BeachTown_v2/beachencampment_v01_01_v2_waypoint1.fmt";

    // One set per zone light. Few lights exist (one per area with a waypoint), so it is never
    // cleared.
    private static final java.util.Map<Color, BufferedImage[]> PICTURES = new java.util.HashMap<>();

    private WaypointObject(int groundX, int groundY, BufferedImage[] pictures) {
        super(Kind.WAYPOINT, ID, "Waypoint", groundX, groundY, new BufferedImage[]{pictures[0], pictures[0]},
                new int[][]{ANCHOR, ANCHOR}, 0, 0, FOOT_RADIUS_X, FOOT_RADIUS_Y, List.of(), 0);
        setHoverLook(pictures[1]);
    }

    // The waypoint at a map mark (world pixels), in the zone's light.
    public static WaypointObject at(int groundX, int groundY, Color ambient) {
        return new WaypointObject(groundX, groundY, pictures(ambient));
    }

    // Loaded and tinted once per zone light; the second picture is the hovered one.
    private static synchronized BufferedImage[] pictures(Color ambient) {
        return PICTURES.computeIfAbsent(ambient == null ? Color.WHITE : ambient, light -> {
            BufferedImage plain = disc(lit(ImageLoader.load(ART), ambient));
            return new BufferedImage[]{plain, rescale(plain, HOVER_LIGHT)};
        });
    }

    // The round disc cut out of the render (soft 2 px edge), its glow band added after the
    // zone's light (a light of its own), then shrunk to the drawn scale.
    private static BufferedImage disc(BufferedImage render) {
        int width = (int) Math.round(2 * DISC_RADIUS_X);
        int height = (int) Math.round(2 * DISC_RADIUS_Y);
        int left = RENDER_ANCHOR[0] - (int) Math.round(DISC_RADIUS_X);
        int top = RENDER_ANCHOR[1] - (int) Math.round(DISC_RADIUS_Y);
        // The ground is seen squashed by the 45 degree camera: depth / width of the ring.
        double squash = RING_RADIUS_Y / RING_RADIUS_X;
        double glowMiddle = (GLOW_INNER_METRES + GLOW_OUTER_METRES) / 2 * RENDER_PIXELS_PER_METRE;
        double glowHalf = (GLOW_OUTER_METRES - GLOW_INNER_METRES) / 2 * RENDER_PIXELS_PER_METRE;
        BufferedImage cut = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                int sx = left + px;
                int sy = top + py;
                if (sx < 0 || sy < 0 || sx >= render.getWidth() || sy >= render.getHeight()) {
                    continue;
                }
                double dx = px + 0.5 - DISC_RADIUS_X;
                double dy = py + 0.5 - DISC_RADIUS_Y;
                double edge = Math.hypot(dx / DISC_RADIUS_X, dy / DISC_RADIUS_Y);
                double keep = Math.max(0, Math.min(1, (1 - edge) * DISC_RADIUS_X / 2));
                int argb = render.getRGB(sx, sy);
                int alpha = (int) Math.round((argb >>> 24) * keep);
                if (alpha == 0) {
                    continue;
                }
                // Distance from the centre on the ground, in render pixels across.
                double ground = Math.hypot(dx, dy / squash);
                double away = (ground - glowMiddle) / glowHalf;
                // A bright band with a faint halo around it.
                double glow = 0.6 * Math.exp(-away * away / 2) + 0.2 * Math.exp(-away * away / 18);
                int red = Math.min(255, (int) Math.round(((argb >> 16) & 255) + GLOW[0] * glow));
                int green = Math.min(255, (int) Math.round(((argb >> 8) & 255) + GLOW[1] * glow));
                int blue = Math.min(255, (int) Math.round((argb & 255) + GLOW[2] * glow));
                cut.setRGB(px, py, alpha << 24 | red << 16 | green << 8 | blue);
            }
        }
        int drawnWidth = (int) Math.round(width * SCALE);
        int drawnHeight = (int) Math.round(height * SCALE);
        BufferedImage drawn = ImageLoader.createCompatibleImage(drawnWidth, drawnHeight, Transparency.TRANSLUCENT);
        Graphics2D graphics = drawn.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(cut, 0, 0, drawnWidth, drawnHeight, null);
        graphics.dispose();
        return drawn;
    }

    // A floor: drawn before the characters, who stand around it.
    @Override
    public boolean isFlat() {
        return true;
    }

    // Under the mouse only where the platform is drawn (not the see-through corners of its
    // picture), or on its label.
    @Override
    public boolean isUnder(double worldX, double worldY) {
        if (labelBounds().contains(worldX, worldY)) {
            return true;
        }
        BufferedImage picture = currentPicture();
        int px = (int) Math.floor(worldX) - x;
        int py = (int) Math.floor(worldY) - y;
        if (px < 0 || py < 0 || px >= picture.getWidth() || py >= picture.getHeight()) {
            return false;
        }
        return (picture.getRGB(px, py) >>> 24) > 0;
    }

    public int getPictureWidth() {
        return width;
    }

    public int getPictureHeight() {
        return height;
    }
}
