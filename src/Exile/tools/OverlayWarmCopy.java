package Exile.tools;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;

// Tool, not part of the game: a copy of a map overlay screenshot for overlay_to_map.py, for an
// overlay whose open sand the overlay darkens to grey (The Tidal Island's). The script reads grey
// as cliff, so on such a screenshot every seed lies "on a line or a cliff". The copy:
// - keeps the outline's pixels as they are (the script's own line test: blue > 95 and blue more
//   than 22 over the mean of red and green), and redraws its pale pixels in a full line colour;
// - lays a see-through warm colour over every other pixel, so the sand is no longer grey;
// - paints flat grey patches, given by hand, inside the outlined obstacles (the island, the
//   rocks), so the script still finds them grey and keeps them solid;
// - paints seals, given by hand, in the line's colour over a gap of the outline (under a door
//   icon), so the walkable area does not leak out there.
// Run once; the copy goes to poe-extract/out, the map the script makes from it is committed.
public final class OverlayWarmCopy {
    // The warm colour and how much of it covers a pixel: the sand, about (90, 80, 72) under the
    // overlay, becomes about (123, 90, 58), whose red and blue are 65 apart (grey: under 22).
    private static final Color WARM = new Color(255, 128, 0);
    private static final double WARM_SHARE = 0.2;
    private static final Color PATCH = new Color(110, 110, 110);
    // A pale outline pixel: bluer than the sand (about 13 less blue than its red and green) and the
    // cliff (about 3 less), redrawn in a full line colour. Where the outline crosses the light cliff
    // it pales under the script's test; the cliff's grey sealed those spots before the copy warmed it.
    private static final int FAINT_LINE_BLUE = 90;
    private static final double FAINT_LINE_MARGIN = 8;
    private static final Color LINE = new Color(150, 150, 230);

    private OverlayWarmCopy() {
    }

    // patches and seals: x0, y0, x1, y1 in screenshot pixels, each. Returns what was written.
    public static String write(Path screenshot, Path copy, int[][] patches, int[][] seals) throws IOException {
        BufferedImage shot = ImageIO.read(screenshot.toFile());
        BufferedImage out = new BufferedImage(shot.getWidth(), shot.getHeight(), BufferedImage.TYPE_INT_RGB);
        int kept = 0;
        int strengthened = 0;
        for (int y = 0; y < shot.getHeight(); y++) {
            for (int x = 0; x < shot.getWidth(); x++) {
                int rgb = shot.getRGB(x, y);
                int red = (rgb >> 16) & 255;
                int green = (rgb >> 8) & 255;
                int blue = rgb & 255;
                double blueOver = blue - (red + green) / 2.0;
                if (blue > 95 && blueOver > 22) {
                    out.setRGB(x, y, rgb & 0xFFFFFF);
                    kept++;
                } else if (blue > FAINT_LINE_BLUE && blueOver > FAINT_LINE_MARGIN) {
                    out.setRGB(x, y, LINE.getRGB());
                    strengthened++;
                } else {
                    out.setRGB(x, y, new Color(mix(red, WARM.getRed()), mix(green, WARM.getGreen()),
                            mix(blue, WARM.getBlue())).getRGB());
                }
            }
        }
        String grey = fill(out, patches, PATCH);
        String sealed = fill(out, seals, LINE);
        Files.createDirectories(copy.toAbsolutePath().getParent());
        ImageIO.write(out, "png", copy.toFile());
        return String.format(Locale.ROOT, "wrote %s: %d outline pixels kept, %d pale outline pixels redrawn, the"
                        + " rest warmed (%.0f %% of rgb %d, %d, %d); grey patches%s; seals%s", copy, kept, strengthened,
                WARM_SHARE * 100, WARM.getRed(), WARM.getGreen(), WARM.getBlue(), grey, sealed);
    }

    // Paints each rectangle in the colour; returns them as " (x0, y0)-(x1, y1)" each.
    private static String fill(BufferedImage picture, int[][] rectangles, Color colour) {
        StringBuilder report = new StringBuilder();
        for (int[] rectangle : rectangles) {
            for (int y = rectangle[1]; y < rectangle[3]; y++) {
                for (int x = rectangle[0]; x < rectangle[2]; x++) {
                    picture.setRGB(x, y, colour.getRGB());
                }
            }
            report.append(String.format(Locale.ROOT, " (%d, %d)-(%d, %d)", rectangle[0], rectangle[1], rectangle[2],
                    rectangle[3]));
        }
        return report.toString();
    }

    private static int mix(int value, int warm) {
        return (int) Math.round(value * (1 - WARM_SHARE) + warm * WARM_SHARE);
    }
}
