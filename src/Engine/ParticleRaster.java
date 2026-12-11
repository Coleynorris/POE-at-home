package Engine;

import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.SinglePixelPackedSampleModel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

// Draws one part of a picture, placed by a transform (moved, turned, scaled), straight into the screen's pixels with
// a ParticleBlend: the same bilinear smoothing and blend Java2D gives through a Composite, without its per-tile
// rasters, and a large picture's rows shared out to the processor's cores (as ScreenDarkener does). Measured in
// leap_slam_effect_frame_time (spec 090): Java2D's turned, smoothed drawing cost 6 to 11 ns a pixel, through
// ParticleBlend or its own see-through blend, and three Leap Slam landings cover millions of pixels an update. As
// ScreenDarkener, it only works on a picture of plain RGB pixels in an int array; Canvas falls back to Java2D
// otherwise. Every screen pixel takes the pictures' blends in the drawing order (drawAll).
final class ParticleRaster {
    // Pictures covering fewer screen pixels than this together are drawn on the game's thread: handing out the
    // rows costs more than it saves.
    private static final int SHARED_FROM_PIXELS = 5000;
    // The rows are cut in at most this many bands, one per worker (at most one per core).
    private static final int MAXIMUM_PARTS = 8;

    private static ExecutorService workers;
    private static int parts;

    private ParticleRaster() {
    }

    // The int pixels of an ARGB picture (plain or premultiplied), or null when the picture is not one.
    static int[] pixels(BufferedImage picture) {
        int type = picture.getType();
        if (type != BufferedImage.TYPE_INT_ARGB && type != BufferedImage.TYPE_INT_ARGB_PRE) {
            return null;
        }
        Raster raster = picture.getRaster();
        if (!(raster.getDataBuffer() instanceof DataBufferInt data) || data.getOffset() != 0
                || raster.getSampleModelTranslateX() != 0 || raster.getSampleModelTranslateY() != 0
                || !(raster.getSampleModel() instanceof SinglePixelPackedSampleModel model)
                || model.getScanlineStride() != picture.getWidth()) {
            return null;
        }
        return data.getData();
    }

    // `region` of `picture` (its pixels `source`, a row `picture.getWidth()` long) to be drawn where `full` (picture
    // pixels to screen pixels) puts it, on `screen` (a row `width` long) inside `clip`; null when nothing of it
    // shows. A screen pixel whose centre falls inside the region takes the picture's colour there, smoothed between
    // the four nearest pixels (at the region's edge, its own edge pixels), as premultiplied colour, laid on by
    // `blend`.
    static Job prepare(int[] screen, int width, Rectangle clip, BufferedImage picture, int[] source, Rectangle region,
                       AffineTransform full, ParticleBlend blend) {
        AffineTransform inverse;
        try {
            inverse = full.createInverse();
        } catch (NoninvertibleTransformException e) {
            // Flattened to nothing: nothing to draw.
            return null;
        }
        double[] corners = {0, 0, region.width, 0, 0, region.height, region.width, region.height};
        full.transform(corners, 0, corners, 0, 4);
        double minX = Math.min(Math.min(corners[0], corners[2]), Math.min(corners[4], corners[6]));
        double maxX = Math.max(Math.max(corners[0], corners[2]), Math.max(corners[4], corners[6]));
        double minY = Math.min(Math.min(corners[1], corners[3]), Math.min(corners[5], corners[7]));
        double maxY = Math.max(Math.max(corners[1], corners[3]), Math.max(corners[5], corners[7]));
        int x0 = Math.max(clip.x, (int) Math.floor(minX));
        int x1 = Math.min(clip.x + clip.width, (int) Math.ceil(maxX));
        int y0 = Math.max(clip.y, (int) Math.floor(minY));
        int y1 = Math.min(clip.y + clip.height, (int) Math.ceil(maxY));
        if (x0 >= x1 || y0 >= y1) {
            return null;
        }
        return new Job(screen, width, picture.isAlphaPremultiplied(), picture.getWidth(), source, region, inverse,
                blend, x0, x1, y0, y1);
    }

    // One picture drawn at once (see prepare).
    static void draw(int[] screen, int width, Rectangle clip, BufferedImage picture, int[] source, Rectangle region,
                     AffineTransform full, ParticleBlend blend) {
        Job job = prepare(screen, width, clip, picture, source, region, full, blend);
        if (job != null) {
            drawAll(List.of(job));
        }
    }

    // Lays the pictures in their order. The screen rows they cover are cut in bands, one per worker (the game's
    // thread draws the first); a band lays each picture's rows inside it, picture after picture, so every pixel takes
    // the blends in the drawing order. Handing out the rows once for many pictures (a play's particles, Canvas'
    // batch) costs far less than once a picture: spec 090 AC8, Leap Slam's dust is hundreds of 100 px pictures.
    static void drawAll(List<Job> jobs) {
        if (jobs.isEmpty()) {
            return;
        }
        int top = Integer.MAX_VALUE;
        int bottom = Integer.MIN_VALUE;
        long covered = 0;
        for (Job job : jobs) {
            top = Math.min(top, job.y0);
            bottom = Math.max(bottom, job.y1);
            covered += (long) (job.y1 - job.y0) * (job.x1 - job.x0);
        }
        int rows = bottom - top;
        if (covered < SHARED_FROM_PIXELS || rows < 2 || !startWorkers()) {
            new Band(jobs, top, bottom).call();
            return;
        }
        int count = Math.min(parts, rows);
        int[] cuts = cuts(jobs, top, rows, covered, count);
        List<Future<Void>> futures = new ArrayList<>(count - 1);
        List<Band> bands = new ArrayList<>(count - 1);
        for (int p = 1; p < count; p++) {
            Band band = new Band(jobs, cuts[p], cuts[p + 1]);
            bands.add(band);
            try {
                futures.add(workers.submit(band));
            } catch (RejectedExecutionException e) {
                futures.add(null);
            }
        }
        new Band(jobs, cuts[0], cuts[1]).call();
        // A band a worker could not take, or did not finish (it failed, or was cancelled), is finished on the game's
        // thread from its first picture not done, so a failed worker costs time, not the frame.
        // An interrupt does not stop the wait: the workers write into the screen, so they must be done before it is
        // shown; the interrupt is passed on afterwards.
        boolean interrupted = false;
        for (int b = 0; b < bands.size(); b++) {
            Future<Void> future = futures.get(b);
            boolean done = false;
            while (future != null) {
                try {
                    future.get();
                    done = true;
                    break;
                } catch (InterruptedException e) {
                    interrupted = true;
                } catch (ExecutionException | CancellationException e) {
                    break;
                }
            }
            if (!done) {
                bands.get(b).takeOver();
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // Where to cut rows top to top + rows in `count` bands of about the same number of pixels to draw (each picture's
    // pixels counted evenly over its rows): count + 1 rows, the first `top`, the last top + rows. The pictures crowd
    // where the effects are, so bands of equal height would leave most workers idle.
    private static int[] cuts(List<Job> jobs, int top, int rows, long covered, int count) {
        double[] change = new double[rows + 1];
        for (Job job : jobs) {
            double perRow = (double) (job.x1 - job.x0);
            change[job.y0 - top] += perRow;
            change[job.y1 - top] -= perRow;
        }
        int[] cuts = new int[count + 1];
        cuts[0] = top;
        cuts[count] = top + rows;
        double perRow = 0;
        double sum = 0;
        int next = 1;
        for (int r = 0; r < rows && next < count; r++) {
            perRow += change[r];
            sum += perRow;
            while (next < count && sum >= (double) covered * next / count) {
                cuts[next] = Math.max(cuts[next - 1], top + r + 1);
                next++;
            }
        }
        for (; next < count; next++) {
            cuts[next] = top + rows;
        }
        return cuts;
    }

    // A band of screen rows: every picture's rows inside it, in the pictures' order. The count of pictures finished
    // is kept (written by the band's worker only), so the game's thread can take over from the first not done.
    private static final class Band implements Callable<Void> {
        private final List<Job> jobs;
        private final int from;
        private final int to;
        private volatile int done;
        private volatile boolean stopped;

        Band(List<Job> jobs, int from, int to) {
            this.jobs = jobs;
            this.from = from;
            this.to = to;
        }

        @Override
        public Void call() {
            lay();
            return null;
        }

        private void lay() {
            for (int k = done; k < jobs.size() && !stopped; k++) {
                Job job = jobs.get(k);
                int lo = Math.max(from, job.y0);
                int hi = Math.min(to, job.y1);
                if (lo < hi) {
                    job.rows(lo, hi);
                }
                done = k + 1;
            }
        }

        // The worker failed (or its task was cancelled, which this class never does): the game's thread lays the
        // rest from the first picture not finished. That picture's rows the worker had laid before failing are laid
        // again: one picture a little brighter for one frame, never a crash.
        void takeOver() {
            stopped = true;
            Band rest = new Band(jobs, from, to);
            rest.done = done;
            rest.lay();
        }
    }

    private static boolean startWorkers() {
        if (workers == null) {
            parts = Math.max(1, Math.min(MAXIMUM_PARTS, Runtime.getRuntime().availableProcessors()));
            if (parts > 1) {
                workers = Executors.newFixedThreadPool(parts, task -> {
                    Thread thread = new Thread(task, "particle raster");
                    thread.setDaemon(true);
                    return thread;
                });
            }
        }
        return workers != null;
    }

    // One picture's drawing: what every row needs.
    static final class Job {
        private final int[] screen;
        private final int width;
        private final boolean premultiplied;
        private final int stride;
        private final int[] source;
        private final int regionX;
        private final int regionY;
        private final int w;
        private final int h;
        private final AffineTransform inverse;
        private final ParticleBlend blend;
        private final int x0;
        private final int x1;
        // The screen rows it covers, y0 (included) to y1.
        private final int y0;
        private final int y1;
        // An opaque picture whose black adds nothing (Canvas' half layer): black pixels are passed over as empty.
        private boolean blackIsEmpty;

        Job(int[] screen, int width, boolean premultiplied, int stride, int[] source, Rectangle region,
            AffineTransform inverse, ParticleBlend blend, int x0, int x1, int y0, int y1) {
            this.y0 = y0;
            this.y1 = y1;
            this.screen = screen;
            this.width = width;
            this.premultiplied = premultiplied;
            this.stride = stride;
            this.source = source;
            this.regionX = region.x;
            this.regionY = region.y;
            this.w = region.width;
            this.h = region.height;
            this.inverse = inverse;
            this.blend = blend;
            this.x0 = x0;
            this.x1 = x1;
        }

        // Its picture's black pixels are passed over as empty (an opaque picture of added light).
        Job blackIsEmpty() {
            blackIsEmpty = true;
            return this;
        }

        // The screen pixels it may touch.
        Rectangle bounds() {
            return new Rectangle(x0, y0, x1 - x0, y1 - y0);
        }

        // Screen rows y0 (included) to y1.
        void rows(int y0, int y1) {
            int lastX = w - 1;
            int lastY = h - 1;
            double du = inverse.getScaleX();
            double dv = inverse.getShearY();
            // The picture point is followed in 16.16 fixed point along a row (half a pixel back: the sample point
            // between the four nearest pixel centres).
            long stepU = Math.round(du * 65536);
            long stepV = Math.round(dv * 65536);
            // A pixel with none of these bits, and its three neighbours, adds nothing: no alpha (no colour, as
            // premultiplied), or for an opaque picture of added light, black.
            int empty = blackIsEmpty ? 0x00FFFFFF : 0xFF000000;
            for (int y = y0; y < y1; y++) {
                // The picture point under the first pixel centre of the row.
                double u = du * (x0 + 0.5) + inverse.getShearX() * (y + 0.5) + inverse.getTranslateX();
                double v = dv * (x0 + 0.5) + inverse.getScaleY() * (y + 0.5) + inverse.getTranslateY();
                // The pixels of the row whose centre lies inside the picture: 0 <= u < w and 0 <= v < h.
                double first = x0 + Math.max(enters(u, du, w), enters(v, dv, h));
                double last = x0 + Math.min(leaves(u, du, w), leaves(v, dv, h));
                int from = Math.max(x0, (int) Math.ceil(first));
                int to = Math.min(x1, (int) Math.ceil(last));
                if (from >= to) {
                    continue;
                }
                long fu = Math.round((u + du * (from - x0) - 0.5) * 65536);
                long fv = Math.round((v + dv * (from - x0) - 0.5) * 65536);
                int at = y * width + from;
                for (int x = from; x < to; x++, at++, fu += stepU, fv += stepV) {
                    // Between the four nearest pixel centres (the shift floors a negative point too); at the edge,
                    // the edge pixel.
                    int ix = (int) (fu >> 16);
                    int iy = (int) (fv >> 16);
                    int fx = (int) ((fu >> 8) & 255);
                    int fy = (int) ((fv >> 8) & 255);
                    int left = ix < 0 ? 0 : ix > lastX ? lastX : ix;
                    int right = ix + 1 > lastX ? lastX : ix + 1 < 0 ? 0 : ix + 1;
                    int top = iy < 0 ? 0 : iy > lastY ? lastY : iy;
                    int bottom = iy + 1 > lastY ? lastY : iy + 1 < 0 ? 0 : iy + 1;
                    int rowTop = (regionY + top) * stride + regionX;
                    int rowBottom = (regionY + bottom) * stride + regionX;
                    int p00 = source[rowTop + left];
                    int p10 = source[rowTop + right];
                    int p01 = source[rowBottom + left];
                    int p11 = source[rowBottom + right];
                    if (((p00 | p10 | p01 | p11) & empty) == 0) {
                        continue;
                    }
                    if (!premultiplied) {
                        p00 = premultiply(p00);
                        p10 = premultiply(p10);
                        p01 = premultiply(p01);
                        p11 = premultiply(p11);
                    }
                    int colour = mix(mix(p00, p10, fx), mix(p01, p11, fx), fy);
                    screen[at] = blend.apply(colour, screen[at]);
                }
            }
        }
    }

    // The steps k (pixels from the row's first) where start + step x k lies in [0, size) run from enters() to
    // leaves() (not included): a coordinate of the picture that changes by `step` a pixel.
    private static double enters(double start, double step, double size) {
        if (Math.abs(step) < 1e-12) {
            return start < 0 || start >= size ? Double.MAX_VALUE : -Double.MAX_VALUE;
        }
        return step > 0 ? -start / step : (size - start) / step;
    }

    private static double leaves(double start, double step, double size) {
        if (Math.abs(step) < 1e-12) {
            return start < 0 || start >= size ? -Double.MAX_VALUE : Double.MAX_VALUE;
        }
        return step > 0 ? (size - start) / step : -start / step;
    }

    // a and b mixed, b's share f of 256, the four channels at once (two in each half of an int).
    private static int mix(int a, int b, int f) {
        if (a == b) {
            return a;
        }
        int keep = 256 - f;
        int redBlue = ((((a & 0xFF00FF) * keep) + ((b & 0xFF00FF) * f)) >>> 8) & 0xFF00FF;
        int alphaGreen = ((((a >>> 8) & 0xFF00FF) * keep) + (((b >>> 8) & 0xFF00FF) * f)) & 0xFF00FF00;
        return alphaGreen | redBlue;
    }

    private static int premultiply(int argb) {
        int alpha = argb >>> 24;
        if (alpha == 255) {
            return argb;
        }
        if (alpha == 0) {
            return 0;
        }
        int r = divide255(((argb >> 16) & 255) * alpha);
        int g = divide255(((argb >> 8) & 255) * alpha);
        int b = divide255((argb & 255) * alpha);
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    // v / 255 rounded to the nearest, for 0 <= v <= 255 x 255, without a division: equal to (v + 127) / 255 for
    // every such v but the halfway ones, which cannot occur (255 is odd).
    private static int divide255(int v) {
        v += 128;
        return (v + (v >> 8)) >> 8;
    }
}
