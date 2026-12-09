package scenarios;

import Exile.actors.ActorSprite;
import Exile.ui.AreaBanner;
import Exile.actors.Creature;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.percentile;

// Spec 079 (QA04, first slice): the Marauder and the normal Drowned against stills of a real
// game video, YouTube EQYAeIBkVTA (a level 1 Marauder on the Twilight Strand, 1080p), saved by
// tools/agent-loop/video-frames.py under runs/.web-cache/video. Times are the speedrun timer
// shown in the video; video time = timer + 12.77 s (the timer reads 23.23 at 0:36 and 29.23 at
// 0:42). Heights and distances on the stills were read by eye on the full 1920x1080 frame.
public final class QaActors {
    static final String VIDEO = "EQYAeIBkVTA";
    static final double TIMER_TO_VIDEO = 12.77;
    // Update the scenarios start at: after the area's name banner is gone
    // (AreaBanner.LIFE_UPDATES), so no name plate is drawn over it in the shots.
    static final int START = AreaBanner.LIFE_UPDATES + 20;
    // Frame 38-48-0.5/f010 (timer 26.98): the Marauder head y 352 to feet y 477; the two
    // Drowned 117 px (x 1300, y 550-667) and 124 px (x 1130, y 593-717).
    static final double REF_PLAYER_HEIGHT = 125;
    static final double REF_DROWNED_HEIGHT = 120.5;
    // The camera follows the player, so the ground moves by the distance walked. A clump of
    // weed beside the player, frames 42-45-0.2/f001 -> f006 (timer 26.32 -> 27.32, 1.00 s):
    // (1052,390) -> (690,615) = 426 px. Cross-check, the torch on the wreck, 38-48-0.5/f011 ->
    // f014 (timer 27.48 -> 28.97, 1.49 s): (770,75) -> (175,400) = 678 px = 455 px/s.
    static final double REF_PLAYER_PX_PER_SECOND = (426 + 455) / 2.0;
    // A Drowned walking in the surf over the same second: (1420,560) -> (985,770) on screen,
    // less the camera's (-362,+225): 77 px of its own (low confidence: it turns, the surf hides
    // its feet).
    static final double REF_DROWNED_PX_PER_SECOND = 77;

    private QaActors() {
    }

    static String videoTime(double timer) {
        double seconds = timer + TIMER_TO_VIDEO;
        return String.format(java.util.Locale.ROOT, "%d:%05.2f", (int) (seconds / 60), seconds % 60);
    }

    static String reference(String file, double timer) {
        return String.format(java.util.Locale.ROOT, "YouTube %s at %s (in-game timer %.2f s), still %s",
                VIDEO, videoTime(timer), timer, file);
    }

    // Height in pixels of what is drawn now (highest to lowest mostly opaque row of the
    // frame shown), and the same rows for the notes.
    static int drawnHeight(Creature creature) {
        int[] rows = drawnRows(creature);
        return rows == null ? 0 : rows[1] - rows[0] + 1;
    }

    static int[] drawnRows(Creature creature) {
        return creature.getSprite(creature.getState()).getOpaqueRows(creature.getFacing(), creature.getCurrentFrame());
    }

    // Standing height seen from the side: the first idle frame facing right.
    static int standingHeight(Creature creature) {
        int[] rows = creature.getSprite(Creature.State.IDLE).getOpaqueRows(Engine.Facing.RIGHT, 0);
        return rows == null ? 0 : rows[1] - rows[0] + 1;
    }

    // Step length of a walk sheet seen from the side (facing right): the largest distance
    // between the centres of the two feet near the ground line over the cycle (the feet are
    // furthest apart when both are down). One cycle of the sheet is two steps.
    static double stepLength(ActorSprite walk) {
        double best = 0;
        int low = Math.max(0, walk.getAnchorY() - 12);
        int high = Math.min(walk.getFrameHeight() - 1, walk.getAnchorY() + 12);
        for (int frame = 0; frame < walk.getFrameCount(); frame++) {
            boolean[] feet = new boolean[walk.getFrameWidth()];
            for (int x = 0; x < feet.length; x++) {
                for (int y = low; y <= high && !feet[x]; y++) {
                    feet[x] = walk.isOpaque(Engine.Facing.RIGHT, frame, x, y);
                }
            }
            java.util.List<double[]> runs = new java.util.ArrayList<>();
            int x = 0;
            while (x < feet.length) {
                if (!feet[x]) {
                    x++;
                    continue;
                }
                int start = x;
                while (x < feet.length && feet[x]) {
                    x++;
                }
                // A gap of 2 columns or less is the same foot.
                if (!runs.isEmpty() && start - runs.get(runs.size() - 1)[1] <= 3) {
                    runs.get(runs.size() - 1)[1] = x;
                } else {
                    runs.add(new double[]{start, x});
                }
            }
            if (runs.size() >= 2) {
                double first = (runs.get(0)[0] + runs.get(0)[1]) / 2;
                double last = (runs.get(runs.size() - 1)[0] + runs.get(runs.size() - 1)[1]) / 2;
                best = Math.max(best, last - first);
            }
        }
        return best;
    }

    // A real frame: the video, the file under runs/.web-cache/video/<video>/, when in the
    // video, and the rectangle (x, y, w, h on the 1920x1080 frame) around the actors that
    // the compare image shows enlarged.
    record Still(String video, String file, String when, int[] box) {
        String reference() {
            return "YouTube " + video + " " + when + ", still " + file;
        }
    }

    // A still of the main video (EQYAeIBkVTA), timed by its in-game timer.
    static Still still(String file, double timer, int[] box) {
        return new Still(VIDEO, file, String.format(java.util.Locale.ROOT, "at %s (in-game timer %.2f s)",
                videoTime(timer), timer), box);
    }

    // The rectangle on screen around the given actors (feet, with room for their heads),
    // for the enlarged view of ours in the compare image.
    static int[] screenBox(ZoneScene zone, Creature... actors) {
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Creature actor : actors) {
            int x = zone.getCamera().toScreenX(actor.getFeetX());
            int y = zone.getCamera().toScreenY(actor.getFeetY());
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        int left = Math.max(0, minX - 110);
        int top = Math.max(0, minY - 200);
        int right = Math.min(1920, maxX + 110);
        int bottom = Math.min(1080, maxY + 50);
        return new int[]{left, top, Math.max(1, right - left), Math.max(1, bottom - top)};
    }

    // Ours on the left, the real still on the right, 1920x1080 each, a caption under each;
    // under them the actors of each, enlarged (the real one brightened, the video being
    // dark), and the UNVERIFIED line when the real frame can't confirm what is compared.
    // Written as <scenario>_compare.png.
    static void writeCompare(String scenario, String ours, int[] oursBox, Still still, String unverified) {
        String folder = System.getProperty("capture.dir");
        if (folder == null) {
            return;
        }
        java.awt.image.BufferedImage left = readImage(new java.io.File(folder, ours + ".png"));
        java.io.File stillFile = findStill(folder, still.video(), still.file());
        java.awt.image.BufferedImage right = stillFile == null ? null : readImage(stillFile);
        String caption;
        if (right != null) {
            caption = "Real game: " + still.reference();
        } else {
            caption = "no usable frame (" + still.file() + " not found)";
            unverified = unverified == null ? caption : caption + "; " + unverified;
        }
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(3840, 1920,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(java.awt.Color.BLACK);
        g.fillRect(0, 0, 3840, 1920);
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 28));
        if (left != null) {
            g.drawImage(left, 0, 0, 1920, 1080, null);
        }
        if (right != null) {
            g.drawImage(right, 1920, 0, 1920, 1080, null);
        }
        String oursZoom = inset(g, left, oursBox, 0, false);
        String realZoom = inset(g, right, still.box(), 1920, true);
        g.setColor(java.awt.Color.WHITE);
        g.drawLine(1920, 0, 1920, 1920);
        g.drawLine(0, 1132, 3840, 1132);
        g.drawString("Ours: " + ours + ".png", 20, 1115);
        g.drawString(caption, 1940, 1115);
        g.drawString("Ours enlarged: " + oursZoom, 20, 1800);
        g.drawString("Real frame enlarged: " + realZoom, 1940, 1800);
        if (unverified != null) {
            g.setColor(new java.awt.Color(255, 200, 60));
            drawWrapped(g, "UNVERIFIED: " + unverified, 20, 1845, 3800, 34);
        }
        g.dispose();
        FrameCapture.save(scenario + "_compare", out);
        FrameCapture.note(scenario + "_compare: ours " + ours + ".png on the left (enlarged: " + oursZoom
                + "), right: " + caption + " (enlarged: " + realZoom + ")"
                + (unverified == null ? "" : "; UNVERIFIED: " + unverified));
    }

    // Draws the box of the image enlarged into the panel under its half (x0 = 0 or 1920),
    // frames the box on the full picture above, and says what was done.
    private static String inset(java.awt.Graphics2D g, java.awt.image.BufferedImage image, int[] box, int x0,
                                boolean brighten) {
        if (image == null || box == null) {
            return "none";
        }
        double sx = image.getWidth() / 1920.0;
        double sy = image.getHeight() / 1080.0;
        int bx = Math.max(0, Math.min(image.getWidth() - 1, (int) Math.round(box[0] * sx)));
        int by = Math.max(0, Math.min(image.getHeight() - 1, (int) Math.round(box[1] * sy)));
        int bw = Math.max(1, Math.min(image.getWidth() - bx, (int) Math.round(box[2] * sx)));
        int bh = Math.max(1, Math.min(image.getHeight() - by, (int) Math.round(box[3] * sy)));
        java.awt.image.BufferedImage part = image.getSubimage(bx, by, bw, bh);
        double gain = brighten ? brightnessGain(part) : 1;
        java.awt.image.BufferedImage shown = gain > 1 ? brightened(part, gain) : part;
        double scale = Math.min(1880.0 / bw, 620.0 / bh);
        int w = (int) Math.round(bw * scale);
        int h = (int) Math.round(bh * scale);
        int x = x0 + (1920 - w) / 2;
        int y = 1145 + (620 - h) / 2;
        g.drawImage(shown, x, y, w, h, null);
        g.setColor(new java.awt.Color(255, 200, 60));
        g.drawRect(x, y, w - 1, h - 1);
        g.drawRect(x0 + (int) Math.round(bx / sx), (int) Math.round(by / sy), (int) Math.round(bw / sx),
                (int) Math.round(bh / sy));
        return String.format(java.util.Locale.ROOT, "%d,%d %dx%d of the frame, x%.1f%s", box[0], box[1], box[2],
                box[3], scale, gain > 1 ? String.format(java.util.Locale.ROOT, ", brightened x%.1f", gain) : "");
    }

    // Gain that puts the 99th percentile of the brightness at 220 (at most x4).
    private static double brightnessGain(java.awt.image.BufferedImage image) {
        int[] histogram = new int[256];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int r = (rgb >> 16) & 255;
                int gr = (rgb >> 8) & 255;
                int b = rgb & 255;
                histogram[(r * 299 + gr * 587 + b * 114) / 1000]++;
            }
        }
        int limit = (int) (0.99 * image.getWidth() * image.getHeight());
        int seen = 0;
        int level = 255;
        for (int i = 0; i < 256; i++) {
            seen += histogram[i];
            if (seen >= limit) {
                level = i;
                break;
            }
        }
        return Math.max(1, Math.min(4, 220.0 / Math.max(1, level)));
    }

    private static java.awt.image.BufferedImage brightened(java.awt.image.BufferedImage image, double gain) {
        java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(image.getWidth(), image.getHeight(),
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y);
                int r = Math.min(255, (int) (((rgb >> 16) & 255) * gain));
                int gr = Math.min(255, (int) (((rgb >> 8) & 255) * gain));
                int b = Math.min(255, (int) ((rgb & 255) * gain));
                out.setRGB(x, y, (r << 16) | (gr << 8) | b);
            }
        }
        return out;
    }

    static void drawWrapped(java.awt.Graphics2D g, String text, int x, int y, int width, int lineHeight) {
        java.awt.FontMetrics metrics = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String tried = line.length() == 0 ? word : line + " " + word;
            if (metrics.stringWidth(tried) > width && line.length() > 0) {
                g.drawString(line.toString(), x, y);
                y += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(tried);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, y);
        }
    }

    static java.awt.image.BufferedImage readImage(java.io.File file) {
        try {
            return file.isFile() ? javax.imageio.ImageIO.read(file) : null;
        } catch (java.io.IOException e) {
            return null;
        }
    }

    // The still in the video cache: runs/.web-cache/video/<id>/<still>, looked for from the
    // capture folder up (it sits under runs/), then from the working folder.
    static java.io.File findStill(String folder, String video, String still) {
        String inCache = ".web-cache/video/" + video + "/" + still;
        for (java.io.File dir = new java.io.File(folder).getAbsoluteFile(); dir != null; dir = dir.getParentFile()) {
            java.io.File file = new java.io.File(dir, inCache);
            if (file.isFile()) {
                return file;
            }
        }
        java.io.File fromHere = new java.io.File("tools/agent-loop/runs/" + inCache);
        return fromHere.isFile() ? fromHere : null;
    }

    static String f2(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    static String pct(double ours, double real) {
        return String.format(java.util.Locale.ROOT, "%+.1f %%", 100 * (ours - real) / real);
    }
}
