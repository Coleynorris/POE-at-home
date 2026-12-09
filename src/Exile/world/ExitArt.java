package Exile.world;

import Exile.GameFiles;
import Engine.Canvas;
import Engine.ImageLoader;
import Engine.StaticActor;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

// A zone exit drawn in the world: the game's object at the exit (a gate, a door), standing on
// the middle of the exit's tiles. The map names its pictures ("exitArt.<area id>=<closed>[,<open>]",
// each "<folder>/<name>" under poe/doodads, whose exits.txt gives the anchor). It is sorted with
// the characters by its ground point and blocks nothing: walking stays as the exit's tiles allow.
public class ExitArt extends StaticActor {
    private static final String FOLDER = "poe/doodads/";
    // Pictures loaded and tinted once per zone light, like the barrels'.
    private static final Map<String, BufferedImage> PICTURES = new HashMap<>();
    // Anchors by "<folder>/<name>", read once per folder's exits.txt.
    private static final Map<String, int[]> ANCHORS = new HashMap<>();
    private static final java.util.Set<String> READ_FOLDERS = new java.util.HashSet<>();

    private final ZoneMap.Exit exit;
    private final int groundX;
    private final int groundY;
    private final BufferedImage closed;
    private final BufferedImage open;
    private final int[] closedAnchor;
    private final int[] openAnchor;
    private final String closedName;
    private final String openName;
    // The picture lying on the ground there (exitGround: a ramp), drawn under the characters, or
    // null; its top left corner in the world.
    private final BufferedImage ground;
    private final String groundName;
    private final int groundLeft;
    private final int groundTop;
    private boolean showingOpen;
    private boolean placed;

    private ExitArt(ZoneMap.Exit exit, String closedName, String openName, Color ambient, TorchLight torchLight) {
        this.exit = exit;
        this.closedName = closedName;
        this.openName = openName;
        groundX = (int) Math.round(exit.getCentreX());
        groundY = (int) Math.round(exit.getCentreY());
        // Lit like the objects near a torch (the flames by the gate), by its ground point.
        double light = torchLight == null ? 0 : torchLight.objectAmountAt(groundX, groundY);
        closed = picture(closedName, ambient, torchLight, light);
        open = picture(openName, ambient, torchLight, light);
        closedAnchor = anchor(closedName);
        openAnchor = anchor(openName);
        groundName = exit.getGround();
        if (groundName == null) {
            ground = null;
            groundLeft = 0;
            groundTop = 0;
        } else {
            int[] groundAnchor = anchor(groundName);
            groundLeft = groundX - groundAnchor[0];
            groundTop = groundY - groundAnchor[1];
            // Lit pixel by pixel like the ground it lies on (the fire at the ramp's foot).
            ground = groundPicture(groundName, ambient, torchLight, groundLeft, groundTop);
        }
        show(false);
    }

    // The exit's picture, or null when its map names none (it then stays invisible, as before).
    // torchLight: the zone's torch light, or null.
    public static ExitArt forExit(ZoneMap.Exit exit, Color ambient, TorchLight torchLight) {
        String names = exit.getArt();
        if (names == null) {
            return null;
        }
        String[] parts = names.split(",");
        String closedName = parts[0].trim();
        String openName = parts.length > 1 && !parts[1].isBlank() ? parts[1].trim() : closedName;
        return new ExitArt(exit, closedName, openName, ambient, torchLight);
    }

    // Shows the open or the closed picture; both stand on the same ground point. Only a change
    // of state moves the picture.
    public void show(boolean open) {
        if (placed && open == showingOpen) {
            return;
        }
        placed = true;
        showingOpen = open;
        int[] anchor = open ? openAnchor : closedAnchor;
        BufferedImage picture = open ? this.open : closed;
        moveTo(groundX - anchor[0], groundY - anchor[1]);
        setDimensions(picture.getWidth(), picture.getHeight());
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.drawImage(showingOpen ? open : closed, x, y);
    }

    // The picture lying on the ground (if any), drawn by the scene before the characters and the
    // standing pictures, when the camera's view (left, top, width, height) reaches it.
    public void drawGround(Canvas canvas, int left, int top, int width, int height) {
        if (ground != null && groundLeft < left + width && groundLeft + ground.getWidth() > left
                && groundTop < top + height && groundTop + ground.getHeight() > top) {
            canvas.drawImage(ground, groundLeft, groundTop);
        }
    }

    public BufferedImage getGround() {
        return ground;
    }

    public String getGroundName() {
        return groundName;
    }

    public int getGroundLeft() {
        return groundLeft;
    }

    public int getGroundTop() {
        return groundTop;
    }

    // A character whose feet are above the exit's middle on screen stands behind the object.
    @Override
    public int getDepth() {
        return groundY;
    }

    public ZoneMap.Exit getExit() {
        return exit;
    }

    public boolean isShowingOpen() {
        return showingOpen;
    }

    public int getGroundX() {
        return groundX;
    }

    public int getGroundY() {
        return groundY;
    }

    // The picture shown now, and its name (for the capture notes).
    public BufferedImage getPicture() {
        return showingOpen ? open : closed;
    }

    public String getPictureName() {
        return showingOpen ? openName : closedName;
    }

    public BufferedImage getPicture(boolean open) {
        return open ? this.open : closed;
    }

    public String getPictureName(boolean open) {
        return open ? openName : closedName;
    }

    private static synchronized BufferedImage picture(String name, Color ambient, TorchLight torchLight, double light) {
        String key = name + "@" + (ambient == null ? "none" : ambient.getRGB() + "/" + ambient.getAlpha()) + "@" + light;
        return PICTURES.computeIfAbsent(key, k -> {
            BufferedImage picture = ImageLoader.load(FOLDER + name + ".png");
            BufferedImage tinted = ambient == null ? picture : ImageLoader.tint(picture, ambient);
            return light > 0 ? torchLight.lit(tinted, light) : tinted;
        });
    }

    private static synchronized BufferedImage groundPicture(String name, Color ambient, TorchLight torchLight,
                                                            int left, int top) {
        String key = name + "@" + (ambient == null ? "none" : ambient.getRGB() + "/" + ambient.getAlpha())
                + "@" + (torchLight == null ? "dark" : left + "," + top);
        return PICTURES.computeIfAbsent(key, k -> {
            BufferedImage picture = ImageLoader.load(FOLDER + name + ".png");
            BufferedImage tinted = ambient == null ? picture : ImageLoader.tint(picture, ambient);
            return torchLight == null ? tinted : torchLight.litOnGround(tinted, left, top);
        });
    }

    private static synchronized int[] anchor(String name) {
        int slash = name.lastIndexOf('/');
        String folder = slash < 0 ? "" : name.substring(0, slash);
        if (READ_FOLDERS.add(folder)) {
            String prefix = folder.isEmpty() ? "" : folder + "/";
            for (String line : GameFiles.readLines(FOLDER + prefix + "exits.txt")) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    String[] fields = line.split(";");
                    ANCHORS.put(prefix + fields[0].trim(), new int[]{Integer.parseInt(fields[1].trim()),
                            Integer.parseInt(fields[2].trim())});
                }
            }
        }
        int[] anchor = ANCHORS.get(name);
        if (anchor == null) {
            throw new RuntimeException("No anchor for exit picture " + name + " in " + FOLDER + folder + "/exits.txt");
        }
        return anchor;
    }
}
