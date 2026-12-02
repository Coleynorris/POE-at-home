package Engine;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Darkens the game's screen picture in place, as a black layer of some strength would.
// Made once for the screen picture (RenderingEngine keeps it): the pixel array is taken
// once, and the same few worker threads share out the work on every frame, so a frame
// pays for nothing but the multiplications.
// Taking the array makes Java2D stop managing the picture (no copy of it kept on the
// graphics card); the screen picture is redrawn whole every frame, so such a copy never
// helped. Measured in death_screen: the alive frames after a resurrection are as fast as
// the ones before the death.
final class ScreenDarkener {
    // The screen is cut in this many parts, one per worker (at most one per core).
    private static final int MAXIMUM_PARTS = 8;
    // Two pixels side by side in a long: red and blue of both, then green of both, each
    // in its own 16-bit lane, so one multiplication scales four channels at once.
    private static final long RED_BLUE = 0x00FF00FF00FF00FFL;
    private static final long GREEN = 0x0000FF000000FF00L;

    private final BufferedImage image;
    // Taken on the first darkening, then kept: before that the picture stays untouched.
    private int[] pixels;
    private ExecutorService workers;
    private final List<Callable<Void>> parts = new ArrayList<>();
    // Each channel is multiplied by keep / 256; set before the parts start.
    private volatile int keep;

    ScreenDarkener(BufferedImage image) {
        this.image = image;
    }

    // The picture it works on (Canvas.drawBlended writes particles into it the same way).
    BufferedImage image() {
        return image;
    }

    // True for a picture of plain RGB pixels in an int array, the only kind it can darken.
    boolean canDarken() {
        return image.getType() == BufferedImage.TYPE_INT_RGB && image.getRaster().getDataBuffer() instanceof DataBufferInt;
    }

    private void prepare() {
        pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        int count = Math.max(1, Math.min(MAXIMUM_PARTS, Runtime.getRuntime().availableProcessors()));
        workers = Executors.newFixedThreadPool(count, task -> {
            Thread thread = new Thread(task, "screen darkener");
            thread.setDaemon(true);
            return thread;
        });
        // Parts of an even number of pixels, so every pair stays in one part.
        int perPart = ((pixels.length / count) + 1) & ~1;
        for (int from = 0; from < pixels.length; from += perPart) {
            int start = from;
            int end = Math.min(pixels.length, from + perPart);
            parts.add(() -> {
                darkenPart(start, end, keep);
                return null;
            });
        }
    }

    // strength: 0 = unchanged, 1 = black.
    void darken(double strength) {
        if (pixels == null) {
            prepare();
        }
        keep = (int) Math.round(256 * (1 - strength));
        try {
            workers.invokeAll(parts);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // The light pool: each pixel keeps a share of its colour that falls with its distance
    // from (centreX, centreY): all of it within innerRadius, edgeKeep (0-1) from outerRadius
    // on, smoothly between. The shares are worked out once into a map twice the screen's size,
    // so a frame only reads the map at the centre's offset.
    void darkenAround(int centreX, int centreY, int innerRadius, int outerRadius, double edgeKeep) {
        if (pixels == null) {
            prepare();
        }
        int width = image.getWidth();
        int height = image.getHeight();
        if (poolMap == null || poolInner != innerRadius || poolOuter != outerRadius || poolEdge != edgeKeep) {
            poolMap = poolMap(width, height, innerRadius, outerRadius, edgeKeep);
            poolInner = innerRadius;
            poolOuter = outerRadius;
            poolEdge = edgeKeep;
        }
        // The map's middle is at (width, height); this offset puts it on the centre.
        int offsetX = width - Math.max(-width + 1, Math.min(2 * width - 1, centreX));
        int offsetY = height - Math.max(-height + 1, Math.min(2 * height - 1, centreY));
        List<Callable<Void>> rows = new ArrayList<>();
        int count = parts.size();
        int perPart = (height + count - 1) / count;
        byte[] map = poolMap;
        for (int from = 0; from < height; from += perPart) {
            int start = from;
            int end = Math.min(height, from + perPart);
            rows.add(() -> {
                poolRows(map, width, start, end, offsetX, offsetY);
                return null;
            });
        }
        try {
            workers.invokeAll(rows);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private byte[] poolMap;
    private int poolInner;
    private int poolOuter;
    private double poolEdge;

    // Share kept (0-255, 255 = all) at each offset from the centre, for offsets of up to the
    // screen's size each way.
    private static byte[] poolMap(int width, int height, int inner, int outer, double edgeKeep) {
        byte[] map = new byte[4 * width * height];
        for (int y = 0; y < 2 * height; y++) {
            for (int x = 0; x < 2 * width; x++) {
                double distance = Math.hypot(x - width, y - height);
                double t = Math.max(0, Math.min(1, (distance - inner) / Math.max(1, outer - inner)));
                t = t * t * (3 - 2 * t);
                map[y * 2 * width + x] = (byte) Math.round(255 * (1 - t * (1 - edgeKeep)));
            }
        }
        return map;
    }

    private void poolRows(byte[] map, int width, int startRow, int endRow, int offsetX, int offsetY) {
        int mapWidth = 2 * width;
        for (int y = startRow; y < endRow; y++) {
            int mapRow = (y + offsetY) * mapWidth + offsetX;
            int row = y * width;
            for (int x = 0; x < width; x++) {
                int share = (map[mapRow + x] & 0xFF) + 1;
                if (share == 256) {
                    continue;
                }
                int pixel = pixels[row + x];
                pixels[row + x] = ((pixel & 0xFF00FF) * share >>> 8 & 0xFF00FF) | ((pixel & 0x00FF00) * share >>> 8 & 0x00FF00);
            }
        }
    }

    private void darkenPart(int start, int end, int keep) {
        int i = start;
        for (; i + 1 < end; i += 2) {
            long two = (pixels[i] & 0xFFFFFFFFL) | ((long) pixels[i + 1] << 32);
            long scaled = ((two & RED_BLUE) * keep >>> 8 & RED_BLUE) | ((two & GREEN) * keep >>> 8 & GREEN);
            pixels[i] = (int) scaled;
            pixels[i + 1] = (int) (scaled >>> 32);
        }
        if (i < end) {
            int pixel = pixels[i];
            pixels[i] = ((pixel & 0xFF00FF) * keep >>> 8 & 0xFF00FF) | ((pixel & 0x00FF00) * keep >>> 8 & 0x00FF00);
        }
    }
}
