package Exile.effects;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A game mesh (`<mesh>.json`, poe_data_tools translate of an .fmt, kept beside a skill's particle file) painted as a
// picture seen from straight above: x across, y down the picture (the mesh's -y, its forward, at the top), z (its
// height) dropped. Each triangle is filled pixel by pixel; a pixel's colour comes from a Shader given the mesh's
// texture coordinates (`uv`) and position there, read straight between the triangle's corners. Where two triangles
// cover one pixel, the more opaque one is kept.
public final class MeshPicture {
    // A pixel's colour (ARGB, not premultiplied) at texture coordinates (u, v) and mesh position (x, y) (world
    // units).
    public interface Shader {
        int argb(double u, double v, double x, double y);
    }

    // The same with the mesh's height z there (world units of the mesh, dropped from the picture), for a material
    // that fades by height (Shield Charge's dome: HeightFade).
    public interface HeightShader {
        int argb(double u, double v, double x, double y, double z);
    }

    private final String name;
    private final List<double[]> points = new ArrayList<>();
    private final List<double[]> uvs = new ArrayList<>();
    private final List<Integer> corners = new ArrayList<>();
    private final double[] box = {Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE,
            Double.MAX_VALUE, -Double.MAX_VALUE};

    private MeshPicture(String name) {
        this.name = name;
    }

    // The mesh of a game path, read from its kept translation; null when not kept or holding no triangle.
    public static MeshPicture load(String folder, String gamePath) {
        if (gamePath == null || gamePath.equals("-")) {
            return null;
        }
        String text = GameMaterial.readText(folder + GameMaterial.fileName(gamePath) + ".json");
        Object json = text == null ? null : GameMaterial.Json.parse(text);
        if (!(json instanceof Map<?, ?> map) || !(map.get("section") instanceof Map<?, ?> sections)
                || sections.isEmpty()) {
            return null;
        }
        Map<String, Object> section = GameMaterial.cast((Map<?, ?>) sections.values().iterator().next());
        // A version 9 mesh (shieldbarrier.fmt) keeps its vertices and indices per level of detail: the first, the
        // finest, read as an older mesh's buffers.
        List<Object> lods = GameMaterial.list(section.get("lods"));
        if (section.get("vertex_buffer") == null && !lods.isEmpty() && lods.get(0) instanceof Map<?, ?> finest) {
            Map<String, Object> lod = GameMaterial.cast(finest);
            section = new java.util.HashMap<>();
            section.put("vertex_buffer", lod.get("vertices"));
            section.put("index_buffer", lod.get("indices"));
        }
        MeshPicture mesh = new MeshPicture(GameMaterial.fileName(gamePath));
        for (Object vertex : GameMaterial.list(section.get("vertex_buffer"))) {
            if (!(vertex instanceof Map<?, ?> v)) {
                continue;
            }
            List<Object> pos = GameMaterial.list(v.get("pos"));
            List<Object> uv = GameMaterial.list(v.get(v.containsKey("uv") ? "uv" : "tex_coord0"));
            if (pos.size() != 3) {
                continue;
            }
            double[] p = {(Double) pos.get(0), (Double) pos.get(1), (Double) pos.get(2)};
            mesh.points.add(p);
            // A mesh whose translation gives no texture coordinates (null) gets 0, 0.
            mesh.uvs.add(uv.size() == 2 && uv.get(0) instanceof Double u && uv.get(1) instanceof Double w
                    ? new double[]{u, w} : new double[2]);
            for (int c = 0; c < 3; c++) {
                mesh.box[2 * c] = Math.min(mesh.box[2 * c], p[c]);
                mesh.box[2 * c + 1] = Math.max(mesh.box[2 * c + 1], p[c]);
            }
        }
        if (section.get("index_buffer") instanceof Map<?, ?> indexes && !indexes.isEmpty()) {
            for (Object index : GameMaterial.list(indexes.values().iterator().next())) {
                mesh.corners.add(((Double) index).intValue());
            }
        }
        return mesh.points.isEmpty() || mesh.corners.size() < 3 ? null : mesh;
    }

    // The picture at `pxPerUnit`, its pixels from the shader; `origin` is set to the mesh origin's place in it (px).
    public BufferedImage paint(double pxPerUnit, Shader shader, double[] origin) {
        return paint(pxPerUnit, (u, v, x, y, z) -> shader.argb(u, v, x, y), origin);
    }

    // The same, the shader also given the height.
    public BufferedImage paint(double pxPerUnit, HeightShader shader, double[] origin) {
        return paint(pxPerUnit, shader, origin, 1);
    }

    // The mesh seen from its side: x across, its z (its depth, 0 at the top row) down the picture, y dropped. A cap
    // whose axis is z (Shield Charge's dome) shows as its outline along that axis.
    public BufferedImage paintSide(double pxPerUnit, HeightShader shader, double[] origin) {
        return paint(pxPerUnit, shader, origin, 2);
    }

    // The deepest z of its vertices (world units of the mesh).
    public double depth() {
        return box[5];
    }

    // x across the picture, the axis `down` (1: y, 2: z) down it.
    private BufferedImage paint(double pxPerUnit, HeightShader shader, double[] origin, int down) {
        int left = (int) Math.floor(box[0] * pxPerUnit) - 1;
        int top = (int) Math.floor(box[2 * down] * pxPerUnit) - 1;
        int width = (int) Math.ceil(box[1] * pxPerUnit) + 2 - left;
        int height = (int) Math.ceil(box[2 * down + 1] * pxPerUnit) + 2 - top;
        origin[0] = -left;
        origin[1] = -top;
        int[] pixels = new int[width * height];
        for (int t = 0; t + 2 < corners.size(); t += 3) {
            int ia = corners.get(t);
            int ib = corners.get(t + 1);
            int ic = corners.get(t + 2);
            if (ia >= points.size() || ib >= points.size() || ic >= points.size()) {
                continue;
            }
            double[] a = points.get(ia);
            double[] b = points.get(ib);
            double[] c = points.get(ic);
            double ax = a[0] * pxPerUnit - left;
            double ay = a[down] * pxPerUnit - top;
            double bx = b[0] * pxPerUnit - left;
            double by = b[down] * pxPerUnit - top;
            double cx = c[0] * pxPerUnit - left;
            double cy = c[down] * pxPerUnit - top;
            double area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
            if (Math.abs(area) < 1e-9) {
                continue;
            }
            int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx))));
            int x1 = Math.min(width - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
            int y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy))));
            int y1 = Math.min(height - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
            double[] ua = uvs.get(ia);
            double[] ub = uvs.get(ib);
            double[] uc = uvs.get(ic);
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    double px = x + 0.5;
                    double py = y + 0.5;
                    double wa = ((bx - px) * (cy - py) - (cx - px) * (by - py)) / area;
                    double wb = ((cx - px) * (ay - py) - (ax - px) * (cy - py)) / area;
                    double wc = 1 - wa - wb;
                    if (wa < -1e-6 || wb < -1e-6 || wc < -1e-6) {
                        continue;
                    }
                    double u = wa * ua[0] + wb * ub[0] + wc * uc[0];
                    double v = wa * ua[1] + wb * ub[1] + wc * uc[1];
                    double mx = wa * a[0] + wb * b[0] + wc * c[0];
                    double my = wa * a[1] + wb * b[1] + wc * c[1];
                    double mz = wa * a[2] + wb * b[2] + wc * c[2];
                    int argb = shader.argb(u, v, mx, my, mz);
                    int at = y * width + x;
                    if ((argb >>> 24) > (pixels[at] >>> 24)) {
                        pixels[at] = argb;
                    }
                }
            }
        }
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        picture.setRGB(0, 0, width, height, pixels, 0, width);
        return picture;
    }

    // Samples a picture at texture coordinates, straight between its four nearest pixels: wrapped (`wrap`) or
    // transparent black outside 0..1 (a border sampler). Returns {r, g, b, a} in 0..1.
    public static double[] sample(BufferedImage picture, double u, double v, boolean wrap, double[] out) {
        if (!wrap && (u < 0 || u > 1 || v < 0 || v > 1)) {
            out[0] = 0;
            out[1] = 0;
            out[2] = 0;
            out[3] = 0;
            return out;
        }
        int w = picture.getWidth();
        int h = picture.getHeight();
        double fx = u * w - 0.5;
        double fy = v * h - 0.5;
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        double tx = fx - x0;
        double ty = fy - y0;
        java.util.Arrays.fill(out, 0);
        for (int k = 0; k < 4; k++) {
            int x = x0 + (k & 1);
            int y = y0 + (k >> 1);
            x = wrap ? Math.floorMod(x, w) : Math.max(0, Math.min(w - 1, x));
            y = wrap ? Math.floorMod(y, h) : Math.max(0, Math.min(h - 1, y));
            double weight = ((k & 1) == 0 ? 1 - tx : tx) * ((k >> 1) == 0 ? 1 - ty : ty);
            int argb = picture.getRGB(x, y);
            out[0] += ((argb >> 16) & 255) / 255.0 * weight;
            out[1] += ((argb >> 8) & 255) / 255.0 * weight;
            out[2] += (argb & 255) / 255.0 * weight;
            out[3] += (argb >>> 24) / 255.0 * weight;
        }
        return out;
    }

    public static int argb(double r, double g, double b, double a) {
        return ((int) Math.round(clamp(a) * 255) << 24) | ((int) Math.round(clamp(r) * 255) << 16)
                | ((int) Math.round(clamp(g) * 255) << 8) | (int) Math.round(clamp(b) * 255);
    }

    public static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    // Seen from above round the origin: {nearest distance, farthest distance (world units), widest angle off the
    // forward -y (radians)} of its vertices.
    public double[] polarRange() {
        double near = Double.MAX_VALUE;
        double far = 0;
        double widest = 0;
        for (double[] p : points) {
            double r = Math.hypot(p[0], p[1]);
            near = Math.min(near, r);
            far = Math.max(far, r);
            if (r > 1e-6) {
                widest = Math.max(widest, Math.abs(Math.atan2(p[0], -p[1])));
            }
        }
        return new double[]{near, far, widest};
    }

    // Round the origin in the mesh's own flat plane (its two widest axes: a ring built standing in x and z gives
    // those): {nearest distance, farthest distance (world units)} of its vertices, and the two axes.
    public double[] flatRadialRange() {
        double[] extent = {box[1] - box[0], box[3] - box[2], box[5] - box[4]};
        int thin = extent[0] <= extent[1] && extent[0] <= extent[2] ? 0 : extent[1] <= extent[2] ? 1 : 2;
        int a = thin == 0 ? 1 : 0;
        int b = thin == 2 ? 1 : 2;
        double near = Double.MAX_VALUE;
        double far = 0;
        for (double[] p : points) {
            double r = Math.hypot(p[a], p[b]);
            near = Math.min(near, r);
            far = Math.max(far, r);
        }
        return new double[]{near, far, a, b};
    }

    public String describe() {
        double[] uvMin = {Double.MAX_VALUE, Double.MAX_VALUE};
        double[] uvMax = {-Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] uv : uvs) {
            for (int c = 0; c < 2; c++) {
                uvMin[c] = Math.min(uvMin[c], uv[c]);
                uvMax[c] = Math.max(uvMax[c], uv[c]);
            }
        }
        return String.format(Locale.ROOT, "%s: %d vertices, %d triangles, x %.1f..%.1f, y %.1f..%.1f, z %.1f..%.1f "
                        + "units, uv %.3f..%.3f x %.3f..%.3f", name, points.size(), corners.size() / 3, box[0], box[1],
                box[2], box[3], box[4], box[5], uvMin[0], uvMax[0], uvMin[1], uvMax[1]);
    }
}
