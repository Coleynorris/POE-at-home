package Engine;

import java.awt.Composite;
import java.awt.CompositeContext;
import java.awt.RenderingHints;
import java.awt.image.ColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.DirectColorModel;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

// How game effects lay their light on the picture, which Java2D's own composites can't do: colours brighter than
// white (a material's intensity gain, HDR) and added light. A pixel drawn carries a colour (0..1) and an alpha;
// `gain` scales its colour past 1, as the game's HDR colours do, before it is clipped on the screen.
//   ADD:   under + colour x gain x alpha x opacity (additive blending: black adds nothing)
//   BLEND: under x (1 - alpha x opacity) + colour x gain x alpha x opacity (alpha blending with an HDR colour)
//   MULTIPLY: under x (1 - alpha x opacity + colour x gain x alpha x opacity) (a `Multiplicitive` material: white
//             leaves the picture as it is, darker colours darken it)
//   SUBTRACT: under - colour x gain x alpha x opacity (a `Subtractive` material: its light taken away, black takes
//             nothing; the game's reverse-subtract reading, unverified)
// With gain 1, BLEND is the usual see-through drawing.
public final class ParticleBlend implements Composite {
    public enum Mode { ADD, BLEND, MULTIPLY, SUBTRACT }

    private final Mode mode;
    private final float opacity;
    private final float gain;

    // The same numbers in 16-bit fixed point (x 65536), so a pixel costs integer multiplications only: opacity x
    // gain, which scales a colour channel; and per step of 255 (x 256 more, so a shift stands for the division by
    // 255), the opacity and opacity x gain.
    private final long lightFixed;
    private final long opacityPerStep;
    private final long lightPerStep;

    public ParticleBlend(Mode mode, double opacity, double gain) {
        this.mode = mode;
        this.opacity = (float) Math.max(0, Math.min(1, opacity));
        this.gain = (float) gain;
        lightFixed = Math.round(this.opacity * (double) this.gain * 65536.0);
        opacityPerStep = Math.round(this.opacity * 65536.0 * 256 / 255);
        lightPerStep = Math.round(this.opacity * (double) this.gain * 65536.0 * 256 / 255);
    }

    public Mode getMode() {
        return mode;
    }

    // One pixel: a premultiplied ARGB colour laid on `base` (its alpha kept), by this blend's mode, opacity and
    // gain. Integer arithmetic in 16-bit fixed point: the result is within one step of 255 of the exact sum. Used by
    // the composite below and by ParticleRaster, which writes into the screen's pixels directly.
    public int apply(int premultiplied, int base) {
        // The alpha's share x opacity, x 65536 (a shift instead of a division by 255).
        long a = ((premultiplied >>> 24) * opacityPerStep) >> 8;
        if (a <= 0) {
            return base;
        }
        int br = (base >> 16) & 255;
        int bg = (base >> 8) & 255;
        int bb = base & 255;
        long r;
        long g;
        long b;
        if (mode == Mode.MULTIPLY) {
            // under x (1 - a + light / 255)
            long rest = 65536 - a;
            r = (br * (rest + ((((premultiplied >> 16) & 255) * lightPerStep) >> 8)) + 32768) >> 16;
            g = (bg * (rest + ((((premultiplied >> 8) & 255) * lightPerStep) >> 8)) + 32768) >> 16;
            b = (bb * (rest + (((premultiplied & 255) * lightPerStep) >> 8)) + 32768) >> 16;
        } else if (mode == Mode.SUBTRACT) {
            // under - light, never below black
            r = Math.max(0, (br * 65536L - ((premultiplied >> 16) & 255) * lightFixed + 32768) >> 16);
            g = Math.max(0, (bg * 65536L - ((premultiplied >> 8) & 255) * lightFixed + 32768) >> 16);
            b = Math.max(0, (bb * 65536L - (premultiplied & 255) * lightFixed + 32768) >> 16);
        } else {
            long keep = mode == Mode.ADD ? 65536 : 65536 - a;
            r = (br * keep + ((premultiplied >> 16) & 255) * lightFixed + 32768) >> 16;
            g = (bg * keep + ((premultiplied >> 8) & 255) * lightFixed + 32768) >> 16;
            b = (bb * keep + (premultiplied & 255) * lightFixed + 32768) >> 16;
        }
        return (base & 0xFF000000) | ((int) Math.min(255, r) << 16) | ((int) Math.min(255, g) << 8)
                | (int) Math.min(255, b);
    }

    // The last context made, reused while the two colour models stay the same (drawing happens on the game's one
    // thread), so a draw makes no new context nor row buffers.
    private Blending last;

    @Override
    public CompositeContext createContext(ColorModel sourceModel, ColorModel targetModel, RenderingHints hints) {
        if (last == null || last.sourceModel != sourceModel || last.targetModel != targetModel) {
            last = new Blending(sourceModel, targetModel);
        }
        return last;
    }

    private final class Blending implements CompositeContext {
        private final ColorModel sourceModel;
        private final ColorModel targetModel;
        // Rows read as whole int arrays when both pictures are packed ints (the screen and the prepared
        // particle pictures are), so a pixel costs a few multiplications and no call per pixel.
        private final boolean packed;
        // The source's ints are already ARGB (plain, or premultiplied by its alpha), read without a call to the
        // colour model per pixel: the large added-light pictures (Molten Strike's landing rings) cost too much
        // otherwise.
        private final boolean plainArgb;
        private final boolean premultipliedArgb;
        // The row buffers, grown to the widest row drawn.
        private int[] from = new int[0];
        private int[] base = new int[0];

        Blending(ColorModel sourceModel, ColorModel targetModel) {
            this.sourceModel = sourceModel;
            this.targetModel = targetModel;
            packed = sourceModel instanceof DirectColorModel && isPlainRgb(targetModel)
                    && sourceModel.getTransferType() == DataBuffer.TYPE_INT;
            boolean argb = sourceModel instanceof DirectColorModel direct && direct.getAlphaMask() == 0xFF000000
                    && direct.getRedMask() == 0xFF0000 && direct.getGreenMask() == 0xFF00
                    && direct.getBlueMask() == 0xFF;
            plainArgb = packed && argb && !sourceModel.isAlphaPremultiplied();
            premultipliedArgb = packed && argb && sourceModel.isAlphaPremultiplied();
        }

        private static boolean isPlainRgb(ColorModel model) {
            return model instanceof DirectColorModel direct && model.getTransferType() == DataBuffer.TYPE_INT
                    && direct.getRedMask() == 0xFF0000 && direct.getGreenMask() == 0xFF00 && direct.getBlueMask() == 0xFF
                    && !direct.isAlphaPremultiplied();
        }

        @Override
        public void compose(Raster source, Raster under, WritableRaster out) {
            int width = Math.min(source.getWidth(), under.getWidth());
            int height = Math.min(source.getHeight(), under.getHeight());
            if (packed) {
                if (from.length < width) {
                    from = new int[width];
                    base = new int[width];
                }
                for (int y = 0; y < height; y++) {
                    source.getDataElements(source.getMinX(), source.getMinY() + y, width, 1, from);
                    under.getDataElements(under.getMinX(), under.getMinY() + y, width, 1, base);
                    if (plainArgb) {
                        for (int x = 0; x < width; x++) {
                            if ((from[x] >>> 24) != 0) {
                                base[x] = mix(from[x], base[x]);
                            }
                        }
                    } else if (premultipliedArgb) {
                        for (int x = 0; x < width; x++) {
                            if ((from[x] >>> 24) != 0) {
                                base[x] = mixPremultiplied(from[x], base[x]);
                            }
                        }
                    } else {
                        for (int x = 0; x < width; x++) {
                            base[x] = mix(sourceModel.getRGB(from[x]), base[x]);
                        }
                    }
                    out.setDataElements(out.getMinX(), out.getMinY() + y, width, 1, base);
                }
                return;
            }
            Object sourcePixel = null;
            Object underPixel = null;
            Object outPixel = null;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    sourcePixel = source.getDataElements(source.getMinX() + x, source.getMinY() + y, sourcePixel);
                    underPixel = under.getDataElements(under.getMinX() + x, under.getMinY() + y, underPixel);
                    int mixed = mix(sourceModel.getRGB(sourcePixel), targetModel.getRGB(underPixel));
                    outPixel = targetModel.getDataElements(mixed, outPixel);
                    out.setDataElements(out.getMinX() + x, out.getMinY() + y, outPixel);
                }
            }
        }

        // One pixel: argb drawn (not premultiplied) over `base` (its alpha kept). The colour times its alpha is the
        // premultiplied colour (rounded to the nearest of 255 steps), drawn as below.
        private int mix(int argb, int base) {
            int alpha = argb >>> 24;
            if (alpha == 0) {
                return base;
            }
            int r = (((argb >> 16) & 255) * alpha + 127) / 255;
            int g = (((argb >> 8) & 255) * alpha + 127) / 255;
            int b = ((argb & 255) * alpha + 127) / 255;
            return mixPremultiplied((alpha << 24) | (r << 16) | (g << 8) | b, base);
        }

        // The same for a premultiplied pixel: its channels are already colour x alpha, so colour x alpha x
        // opacity is the channel x opacity (no division back to the colour).
        private int mixPremultiplied(int premultiplied, int base) {
            return apply(premultiplied, base);
        }

        @Override
        public void dispose() {
        }
    }
}
