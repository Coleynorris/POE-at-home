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
// With gain 1, BLEND is the usual see-through drawing.
public final class ParticleBlend implements Composite {
    public enum Mode { ADD, BLEND }

    private final Mode mode;
    private final float opacity;
    private final float gain;

    public ParticleBlend(Mode mode, double opacity, double gain) {
        this.mode = mode;
        this.opacity = (float) Math.max(0, Math.min(1, opacity));
        this.gain = (float) gain;
    }

    public Mode getMode() {
        return mode;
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
        // The row buffers, grown to the widest row drawn.
        private int[] from = new int[0];
        private int[] base = new int[0];

        Blending(ColorModel sourceModel, ColorModel targetModel) {
            this.sourceModel = sourceModel;
            this.targetModel = targetModel;
            packed = sourceModel instanceof DirectColorModel && isPlainRgb(targetModel)
                    && sourceModel.getTransferType() == DataBuffer.TYPE_INT;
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
                    for (int x = 0; x < width; x++) {
                        base[x] = mix(sourceModel.getRGB(from[x]), base[x]);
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

        // One pixel: argb drawn (not premultiplied) over `base` (its alpha kept).
        private int mix(int argb, int base) {
            float a = (argb >>> 24) / 255f * opacity;
            if (a <= 0) {
                return base;
            }
            float light = a * gain;
            float keep = mode == Mode.ADD ? 1 : 1 - a;
            int r = Math.min(255, Math.round(((base >> 16) & 255) * keep + ((argb >> 16) & 255) * light));
            int g = Math.min(255, Math.round(((base >> 8) & 255) * keep + ((argb >> 8) & 255) * light));
            int b = Math.min(255, Math.round((base & 255) * keep + (argb & 255) * light));
            return (base & 0xFF000000) | (r << 16) | (g << 8) | b;
        }

        @Override
        public void dispose() {
        }
    }
}
