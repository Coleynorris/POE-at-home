package Exile.effects;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A buff's skinned model moved by its own rig (spec 110: Arcane Surge's arcane_surge.ao, the rune circle and the runes
// and light strips that turn round the player), drawn each frame as the game's animation poses it. Read from the
// game's files kept beside the skill's particle file, nothing typed in:
// - `<ao>.json` (poe_data_tools translate of the .ao): its SkinMesh `skin` (the .sm), the rig through EffectRig
//   (skeleton .ast, its unpacked keyframes, the .amd's loop length);
// - the .sm: its `Materials` list, each quoted .mat followed by how many of the mesh's shapes take it, in shape order;
// - `<sm name>.gltf` and its .bin (poe-extract smd_to_gltf.py from the game's .smd): each shape's positions (world
//   units, the game's axes), texture coordinates, the bones each vertex is bound to (JOINTS_0, by the skin's `joints`
//   list of named nodes) with their weights (WEIGHTS_0), and the skin's inverse bind matrices;
// - each .mat: the picture its BasicColour graph samples, laid as its ForceAdditive / ForceAlphaTest graph says,
//   coloured by its DarkenTex `scale` (BuffArt.Colouring), its ScaleMoveUV `UV_tiling` and `UV_move` (u, v per
//   second), and its RotateUVOld `params` (the first read as radians per second round the picture's centre,
//   unverified).
// A vertex is where its bones carry it: the sum over its bones of weight x (the bone's pose at the time, EffectRig) x
// (the inverse bind matrix) x its rest position (linear blend skinning). The model's root is the player's feet, its
// axes laid as the particle player lays a rig's (ParticlePlayer.RigPath, a play aimed along the screen's x: the rig's
// forward -y to the right, its x down the screen, squashed by FLAT; unverified), so the emitters placed on its bones
// (BuffArt.placeOnRigs) are born where the model is: a point is drawn at -y K, (x FLAT + z) K from the feet
// (K = ParticlePlayer.PX_PER_WORLD_UNIT; the game's z points down). A triangle whose centre lies behind the feet
// (x < 0: up the screen) is drawn under the creatures, one in front over them. Each frame the triangles are laid on four pictures made once
// at loading (behind / in front, added light / alpha-tested), cleared where they were drawn the frame before: no
// picture is made per frame.
// Not read: the materials' MaskedAddTexAT second picture and FlipbookOld graph, and BasicColour's tint (none set).
public final class RigModel {
    private final String ao;
    private final EffectRig rig;
    private final List<String> log = new ArrayList<>();
    private boolean loaded;

    // The vertices: rest positions (3 each), texture coordinates (2 each), up to 4 bones (index into jointNames, -1
    // none) and weights each.
    private float[] positions;
    private float[] uvs;
    private int[] joints;
    private float[] weights;
    private String[] jointNames;
    // Each bone's inverse bind matrix (column-major, 16).
    private double[][] inverseBinds;
    // Each vertex's position in each of its bones' own space (inverse bind x rest), [vertex][slot] = {x, y, z}.
    private double[][][] locals;

    private final List<Shape> shapes = new ArrayList<>();

    // One shape of the mesh: its triangles (vertex indices), its picture as the material colours it (ARGB, not
    // premultiplied), and how the material lays it and moves its texture coordinates.
    private record Shape(String name, String material, String picture, int[] corners, int[] texels, int width,
                         int height, boolean add, double tileU, double tileV, double moveU, double moveV,
                         double turnPerSecond, String colouring) {
    }

    // The pictures laid on each frame: [0] behind and added, [1] behind and alpha-tested, [2] in front and added,
    // [3] in front and alpha-tested; their pixels and the box drawn last ({x0, y0, x1, y1}, empty when x1 < x0).
    private final BufferedImage[] layers = new BufferedImage[4];
    private final int[][] layerPixels = new int[4][];
    private final int[][] drawn = new int[4][];
    private final Engine.ParticleBlend[] blends = {
            new Engine.ParticleBlend(Engine.ParticleBlend.Mode.ADD, 1, 1),
            new Engine.ParticleBlend(Engine.ParticleBlend.Mode.BLEND, 1, 1),
            new Engine.ParticleBlend(Engine.ParticleBlend.Mode.ADD, 1, 1),
            new Engine.ParticleBlend(Engine.ParticleBlend.Mode.BLEND, 1, 1)};
    // Where the feet are on the pictures (px), and the pictures' size.
    private int originX;
    private int originY;
    private int side;
    private int sideY;
    // The time the pictures were last laid for (NaN: never).
    private double laidFor = Double.NaN;
    // Scratch, made once: each vertex's place on the pictures and how far toward the camera it is (the rig's x).
    private float[] screenX;
    private float[] screenY;
    private float[] towardCamera;
    // Each pose's box over the loop, for the notes: {seconds, x0, x1, y0, y1, z0, z1} in world units.
    private final List<double[]> frameBoxes = new ArrayList<>();

    private static final java.awt.geom.AffineTransform PLACE = new java.awt.geom.AffineTransform();
    private static final java.awt.Rectangle REGION = new java.awt.Rectangle();

    public RigModel(String folder, String aoName) {
        this.ao = aoName;
        rig = new EffectRig(folder, aoName);
        log.addAll(rig.getLog());
        String aoText = GameMaterial.readText(folder + aoName + ".json");
        Object aoJson = aoText == null ? null : GameMaterial.Json.parse(aoText);
        String skin = aoJson == null ? null : findValue(aoJson, "skin");
        if (!rig.isLoaded() || !rig.hasKeys() || skin == null) {
            log.add("not drawn as a rigged model: no rig with keyframes, or no SkinMesh, kept for " + aoName);
            return;
        }
        String smText = GameMaterial.readText(folder + GameMaterial.fileName(skin));
        if (smText == null) {
            log.add("not drawn: " + skin + " not kept beside the file");
            return;
        }
        // The .sm's `Materials <n>` list: a quoted .mat path, then how many shapes (in order) take it.
        List<String> materials = new ArrayList<>();
        int listed = smText.indexOf("Materials");
        java.util.regex.Matcher material = java.util.regex.Pattern.compile("\"([^\"]+\\.mat)\"\\s*(\\d+)?")
                .matcher(listed < 0 ? "" : smText.substring(listed));
        while (material.find()) {
            int count = material.group(2) == null ? 1 : Integer.parseInt(material.group(2));
            for (int i = 0; i < count; i++) {
                materials.add(material.group(1));
            }
        }
        String name = GameMaterial.fileName(skin).replaceAll("\\.sm$", "");
        if (!readMesh(folder, name, materials)) {
            return;
        }
        log.add(String.format(Locale.ROOT, "%s: mesh %s.gltf, %d vertices, %d shapes, bones %s; the .sm's Materials "
                        + "list gives %d shapes their material (a path, then how many shapes take it)", aoName, name,
                positions.length / 3, shapes.size(), java.util.Arrays.toString(jointNames), materials.size()));
        for (Shape shape : shapes) {
            log.add(String.format(Locale.ROOT, "shape %s: %d triangles, material %s: picture %s (%d x %d), laid %s, "
                            + "colour %s, UV_tiling %.3f, %.3f, UV_move %.3f, %.3f per second, RotateUVOld %.4f "
                            + "radians per second", shape.name, shape.corners.length / 3, shape.material,
                    shape.picture, shape.width, shape.height, shape.add ? "added (ForceAdditive)"
                            : "alpha-tested (ForceAlphaTest)", shape.colouring, shape.tileU, shape.tileV, shape.moveU,
                    shape.moveV, shape.turnPerSecond));
        }
        prepareLayers();
        loaded = true;
    }

    // Reads the mesh's glTF copy: vertices, bones, and each shape (a glTF mesh, in order) with its material.
    private boolean readMesh(String folder, String name, List<String> materials) {
        String text = GameMaterial.readText(folder + name + ".gltf");
        if (text == null) {
            log.add("not drawn: " + name + ".gltf not kept beside the file");
            return false;
        }
        Map<String, Object> gltf = GameMaterial.cast((Map<?, ?>) GameMaterial.Json.parse(text));
        String uri = String.valueOf(GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("buffers")).get(0))
                .get("uri"));
        byte[] bytes;
        try (java.io.InputStream stream = RigModel.class.getClassLoader().getResourceAsStream(folder + uri)) {
            if (stream == null) {
                log.add("not drawn: " + uri + " not kept beside the file");
                return false;
            }
            bytes = stream.readAllBytes();
        } catch (java.io.IOException e) {
            throw new RuntimeException("Unable to read " + folder + uri, e);
        }
        java.nio.ByteBuffer data = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        List<Object> nodes = GameMaterial.list(gltf.get("nodes"));
        Map<String, Object> skinJson = GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("skins")).get(0));
        List<Object> jointNodes = GameMaterial.list(skinJson.get("joints"));
        jointNames = new String[jointNodes.size()];
        for (int j = 0; j < jointNames.length; j++) {
            jointNames[j] = String.valueOf(GameMaterial.cast((Map<?, ?>) nodes.get(((Double) jointNodes.get(j))
                    .intValue())).get("name"));
        }
        double[] binds = read(gltf, data, ((Double) skinJson.get("inverseBindMatrices")).intValue());
        inverseBinds = new double[jointNames.length][16];
        for (int j = 0; j < jointNames.length; j++) {
            System.arraycopy(binds, 16 * j, inverseBinds[j], 0, 16);
        }
        List<Float> allPositions = new ArrayList<>();
        List<Float> allUvs = new ArrayList<>();
        List<Integer> allJoints = new ArrayList<>();
        List<Float> allWeights = new ArrayList<>();
        List<Object> meshes = GameMaterial.list(gltf.get("meshes"));
        for (int m = 0; m < meshes.size(); m++) {
            Map<String, Object> mesh = GameMaterial.cast((Map<?, ?>) meshes.get(m));
            Map<String, Object> primitive = GameMaterial.cast((Map<?, ?>) GameMaterial.list(mesh.get("primitives"))
                    .get(0));
            Map<String, Object> attributes = GameMaterial.cast((Map<?, ?>) primitive.get("attributes"));
            int first = allPositions.size() / 3;
            for (double value : read(gltf, data, ((Double) attributes.get("POSITION")).intValue())) {
                allPositions.add((float) value);
            }
            for (double value : read(gltf, data, ((Double) attributes.get("TEXCOORD_0")).intValue())) {
                allUvs.add((float) value);
            }
            for (double value : read(gltf, data, ((Double) attributes.get("JOINTS_0")).intValue())) {
                allJoints.add((int) value);
            }
            for (double value : read(gltf, data, ((Double) attributes.get("WEIGHTS_0")).intValue())) {
                allWeights.add((float) value);
            }
            double[] indices = read(gltf, data, ((Double) primitive.get("indices")).intValue());
            int[] corners = new int[indices.length];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = first + (int) indices[i];
            }
            String shapeName = String.valueOf(mesh.get("name"));
            String materialPath = m < materials.size() ? materials.get(m) : null;
            Shape shape = shape(folder, shapeName, materialPath, corners);
            if (shape != null) {
                shapes.add(shape);
            }
        }
        int count = allPositions.size() / 3;
        positions = new float[count * 3];
        uvs = new float[count * 2];
        joints = new int[count * 4];
        weights = new float[count * 4];
        for (int i = 0; i < positions.length; i++) {
            positions[i] = allPositions.get(i);
        }
        for (int i = 0; i < uvs.length; i++) {
            uvs[i] = allUvs.get(i);
        }
        for (int i = 0; i < joints.length; i++) {
            joints[i] = allJoints.get(i);
            weights[i] = allWeights.get(i);
        }
        locals = new double[count][4][];
        for (int v = 0; v < count; v++) {
            for (int k = 0; k < 4; k++) {
                if (weights[4 * v + k] > 0) {
                    locals[v][k] = transform(inverseBinds[joints[4 * v + k]], positions[3 * v], positions[3 * v + 1],
                            positions[3 * v + 2]);
                }
            }
        }
        screenX = new float[count];
        screenY = new float[count];
        towardCamera = new float[count];
        return true;
    }

    // A shape with its material read and its picture coloured once; null (logged) when either is not kept.
    private Shape shape(String folder, String shapeName, String materialPath, int[] corners) {
        GameMaterial mat = materialPath == null ? null : GameMaterial.load(folder, materialPath);
        String picture = mat == null ? null : mat.basicColourPicture();
        BufferedImage texture;
        try {
            texture = picture == null ? null : Engine.ImageLoader.load(folder + picture);
        } catch (RuntimeException e) {
            texture = null;
        }
        if (texture == null) {
            log.add("shape " + shapeName + " not drawn: material " + materialPath + " or its picture " + picture
                    + " not kept beside the file");
            return null;
        }
        BuffArt.Colouring colouring = BuffArt.Colouring.of(mat);
        int w = texture.getWidth();
        int h = texture.getHeight();
        int[] texels = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                texels[y * w + x] = colouring.apply(texture.getRGB(x, y));
            }
        }
        double[] tiling = mat.value("ScaleMoveUV", "UV_tiling");
        double[] move = mat.value("ScaleMoveUV", "UV_move");
        double[] rotate = mat.value("RotateUVOld", "params");
        return new Shape(shapeName, materialPath, picture, corners, texels, w, h,
                mat.blendMode() == Engine.ParticleBlend.Mode.ADD,
                tiling == null || tiling.length < 2 ? 1 : tiling[0], tiling == null || tiling.length < 2 ? 1 : tiling[1],
                move == null || move.length < 2 ? 0 : move[0], move == null || move.length < 2 ? 0 : move[1],
                rotate == null || rotate.length < 1 ? 0 : rotate[0], colouring.toString());
    }

    // An accessor's values as numbers (float, unsigned byte or unsigned short components), packed.
    private static double[] read(Map<String, Object> gltf, java.nio.ByteBuffer data, int index) {
        Map<String, Object> accessor = GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("accessors"))
                .get(index));
        Map<String, Object> view = GameMaterial.cast((Map<?, ?>) GameMaterial.list(gltf.get("bufferViews"))
                .get(((Double) accessor.get("bufferView")).intValue()));
        int offset = (view.get("byteOffset") instanceof Double o ? o.intValue() : 0)
                + (accessor.get("byteOffset") instanceof Double o ? o.intValue() : 0);
        int count = ((Double) accessor.get("count")).intValue();
        int width = switch (String.valueOf(accessor.get("type"))) {
            case "SCALAR" -> 1;
            case "VEC2" -> 2;
            case "VEC3" -> 3;
            case "VEC4" -> 4;
            case "MAT4" -> 16;
            default -> throw new IllegalStateException("glTF accessor type " + accessor.get("type"));
        };
        int component = ((Double) accessor.get("componentType")).intValue();
        double[] out = new double[count * width];
        for (int i = 0; i < out.length; i++) {
            out[i] = switch (component) {
                case 5126 -> data.getFloat(offset + 4 * i);
                case 5121 -> data.get(offset + i) & 0xFF;
                case 5123 -> data.getShort(offset + 2 * i) & 0xFFFF;
                case 5125 -> data.getInt(offset + 4 * i);
                default -> throw new IllegalStateException("glTF component type " + component);
            };
        }
        return out;
    }

    // A column-major 4 x 4 matrix times a point.
    private static double[] transform(double[] m, double x, double y, double z) {
        return new double[]{m[0] * x + m[4] * y + m[8] * z + m[12], m[1] * x + m[5] * y + m[9] * z + m[13],
                m[2] * x + m[6] * y + m[10] * z + m[14]};
    }

    // Poses every vertex at `seconds` into the loop: its world position (into `out`, 3 each).
    private void skin(double seconds, double[] out) {
        double[][][] poses = new double[jointNames.length][][];
        for (int j = 0; j < poses.length; j++) {
            poses[j] = rig.pose(jointNames[j], seconds);
        }
        for (int v = 0; v < locals.length; v++) {
            double x = 0;
            double y = 0;
            double z = 0;
            for (int k = 0; k < 4; k++) {
                double w = weights[4 * v + k];
                if (w <= 0) {
                    continue;
                }
                double[] p = EffectRig.apply(poses[joints[4 * v + k]], locals[v][k]);
                x += w * p[0];
                y += w * p[1];
                z += w * p[2];
            }
            out[3 * v] = x;
            out[3 * v + 1] = y;
            out[3 * v + 2] = z;
        }
    }

    // The loop's length (s), from the .amd; the rig's own keys when it gives none.
    public double getLoopSeconds() {
        return rig.getLengthSeconds();
    }

    // The pictures' size: the box of the pose at every key frame over the loop (the .ast's `framerate`), projected,
    // with two pixels to spare.
    private void prepareLayers() {
        double loop = getLoopSeconds() > 0 ? getLoopSeconds() : 1;
        double k = ParticlePlayer.PX_PER_WORLD_UNIT;
        double[] world = new double[positions.length];
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        int steps = Math.max(1, (int) Math.round(loop * rig.getFrameRate()));
        for (int f = 0; f <= steps; f++) {
            double seconds = loop * f / steps;
            skin(seconds, world);
            double[] box = {seconds, Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE,
                    Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int v = 0; v < world.length / 3; v++) {
                for (int c = 0; c < 3; c++) {
                    box[1 + 2 * c] = Math.min(box[1 + 2 * c], world[3 * v + c]);
                    box[2 + 2 * c] = Math.max(box[2 + 2 * c], world[3 * v + c]);
                }
                double sx = screenX(world, v) * k;
                double sy = screenY(world, v) * k;
                minX = Math.min(minX, sx);
                maxX = Math.max(maxX, sx);
                minY = Math.min(minY, sy);
                maxY = Math.max(maxY, sy);
            }
            frameBoxes.add(box);
        }
        originX = (int) Math.ceil(-minX) + 2;
        originY = (int) Math.ceil(-minY) + 2;
        side = (int) Math.ceil(maxX) + originX + 2;
        sideY = (int) Math.ceil(maxY) + originY + 2;
        for (int i = 0; i < 4; i++) {
            layers[i] = new BufferedImage(side, sideY, BufferedImage.TYPE_INT_ARGB_PRE);
            layerPixels[i] = ((DataBufferInt) layers[i].getRaster().getDataBuffer()).getData();
            drawn[i] = new int[]{0, 0, -1, -1};
        }
        log.add(String.format(Locale.ROOT, "posed every %.4f s over the %.3f s loop (%d poses): drawn on four "
                        + "pictures of %d x %d px made once (the feet at %d, %d on them): the model spans x %.1f..%.1f px, "
                        + "y %.1f..%.1f px from the feet", loop / steps, loop, steps + 1, side, sideY, originX, originY,
                minX, maxX, minY, maxY));
    }

    // Lays the model as it is `seconds` after it started (the rig's loop repeats; the materials' texture
    // coordinates move with the whole time).
    private void lay(double seconds) {
        if (seconds == laidFor) {
            return;
        }
        laidFor = seconds;
        for (int i = 0; i < 4; i++) {
            int[] box = drawn[i];
            int[] pixels = layerPixels[i];
            for (int y = Math.max(0, box[1]); y <= Math.min(sideY - 1, box[3]); y++) {
                java.util.Arrays.fill(pixels, y * side + Math.max(0, box[0]), y * side + Math.min(side - 1, box[2]) + 1,
                        0);
            }
            box[0] = Integer.MAX_VALUE;
            box[1] = Integer.MAX_VALUE;
            box[2] = -1;
            box[3] = -1;
        }
        double loop = getLoopSeconds() > 0 ? getLoopSeconds() : 1;
        double[] world = scratchWorld;
        skin(seconds % loop, world);
        double k = ParticlePlayer.PX_PER_WORLD_UNIT;
        for (int v = 0; v < screenX.length; v++) {
            screenX[v] = (float) (screenX(world, v) * k + originX);
            screenY[v] = (float) (screenY(world, v) * k + originY);
            towardCamera[v] = (float) world[3 * v];
        }
        for (Shape shape : shapes) {
            double turn = shape.turnPerSecond * seconds;
            double cos = Math.cos(turn);
            double sin = Math.sin(turn);
            double shiftU = shape.moveU * seconds;
            double shiftV = shape.moveV * seconds;
            for (int t = 0; t + 2 < shape.corners.length; t += 3) {
                int a = shape.corners[t];
                int b = shape.corners[t + 1];
                int c = shape.corners[t + 2];
                boolean front = towardCamera[a] + towardCamera[b] + towardCamera[c] > 0;
                int layer = (front ? 2 : 0) + (shape.add ? 0 : 1);
                triangle(shape, layer, a, b, c, cos, sin, shiftU, shiftV);
            }
        }
    }

    private double[] scratchWorld;

    // A posed vertex on the screen, in world units from the feet: the rig's forward (-y) to the right, its x down
    // the screen squashed by FLAT, its height (-z) up (ParticlePlayer.Play.spawn's RigPath for a play aimed along x).
    private static double screenX(double[] world, int v) {
        return -world[3 * v + 1];
    }

    private static double screenY(double[] world, int v) {
        return world[3 * v] * ParticlePlayer.FLAT + world[3 * v + 2];
    }

    // One triangle laid on a picture: each pixel whose centre is inside takes the picture at its texture
    // coordinates (turned round the picture's centre, tiled, moved; repeating). Added light adds up where triangles
    // overlap; an alpha-tested pixel replaces what is under it.
    private void triangle(Shape shape, int layer, int a, int b, int c, double cos, double sin, double shiftU,
                          double shiftV) {
        double x0 = screenX[a];
        double y0 = screenY[a];
        double x1 = screenX[b];
        double y1 = screenY[b];
        double x2 = screenX[c];
        double y2 = screenY[c];
        double area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (Math.abs(area) < 1e-6) {
            return;
        }
        int left = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2))));
        int right = Math.min(side - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        int top = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2))));
        int bottom = Math.min(sideY - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
        int[] pixels = layerPixels[layer];
        int[] box = drawn[layer];
        int[] texels = shape.texels;
        int w = shape.width;
        int h = shape.height;
        double[] u = new double[3];
        double[] v = new double[3];
        int[] corners = {a, b, c};
        for (int i = 0; i < 3; i++) {
            double cu = uvs[2 * corners[i]] - 0.5;
            double cv = uvs[2 * corners[i] + 1] - 0.5;
            u[i] = ((cu * cos - cv * sin) + 0.5) * shape.tileU + shiftU;
            v[i] = ((cu * sin + cv * cos) + 0.5) * shape.tileV + shiftV;
        }
        for (int py = top; py <= bottom; py++) {
            for (int px = left; px <= right; px++) {
                double cx = px + 0.5;
                double cy = py + 0.5;
                double b1 = ((cx - x0) * (y2 - y0) - (x2 - x0) * (cy - y0)) / area;
                double b2 = ((x1 - x0) * (cy - y0) - (cx - x0) * (y1 - y0)) / area;
                double b0 = 1 - b1 - b2;
                if (b0 < 0 || b1 < 0 || b2 < 0) {
                    continue;
                }
                double tu = b0 * u[0] + b1 * u[1] + b2 * u[2];
                double tv = b0 * v[0] + b1 * v[1] + b2 * v[2];
                int tx = Math.min(w - 1, (int) ((tu - Math.floor(tu)) * w));
                int ty = Math.min(h - 1, (int) ((tv - Math.floor(tv)) * h));
                int argb = texels[ty * w + tx];
                int alpha = argb >>> 24;
                if (alpha == 0) {
                    continue;
                }
                int at = py * side + px;
                int r = ((argb >> 16) & 255) * alpha / 255;
                int g = ((argb >> 8) & 255) * alpha / 255;
                int bl = (argb & 255) * alpha / 255;
                if (shape.add) {
                    int under = pixels[at];
                    r = Math.min(255, r + ((under >> 16) & 255));
                    g = Math.min(255, g + ((under >> 8) & 255));
                    bl = Math.min(255, bl + (under & 255));
                    int most = Math.max(r, Math.max(g, bl));
                    if (most == 0) {
                        continue;
                    }
                    pixels[at] = (most << 24) | (r << 16) | (g << 8) | bl;
                } else {
                    pixels[at] = (alpha << 24) | (r << 16) | (g << 8) | bl;
                }
                box[0] = Math.min(box[0], px);
                box[1] = Math.min(box[1], py);
                box[2] = Math.max(box[2], px);
                box[3] = Math.max(box[3], py);
            }
        }
    }

    // Draws the model at the feet (x, y) as it is `seconds` after it started: the part behind the feet (`front`
    // false, under the creatures) or in front (over them); alpha-tested under added light.
    public void draw(Engine.Canvas canvas, double x, double y, double seconds, boolean front) {
        if (!loaded) {
            return;
        }
        if (scratchWorld == null) {
            scratchWorld = new double[positions.length];
        }
        lay(seconds);
        for (int i : front ? FRONT : BEHIND) {
            int[] box = drawn[i];
            if (box[2] < box[0]) {
                continue;
            }
            REGION.setBounds(box[0], box[1], box[2] - box[0] + 1, box[3] - box[1] + 1);
            // Canvas.drawBlended lays the region's top left at the transform's origin.
            PLACE.setToIdentity();
            PLACE.translate(x - originX + box[0], y - originY + box[1]);
            canvas.drawBlended(layers[i], REGION, PLACE, blends[i], blends[i]);
        }
    }

    private static final int[] BEHIND = {1, 0};
    private static final int[] FRONT = {3, 2};

    // Test hooks.
    public boolean isLoaded() {
        return loaded;
    }

    public String getAo() {
        return ao;
    }

    public List<String> getLog() {
        return log;
    }

    public EffectRig getRig() {
        return rig;
    }

    // Each pose's box over the loop: {seconds, x0, x1, y0, y1, z0, z1} in world units.
    public List<double[]> getFrameBoxes() {
        return frameBoxes;
    }

    // The box of the pixels laid for the last time drawn, over the four pictures, from the feet:
    // {x0, y0, x1, y1} px, or null when nothing was laid.
    public int[] getLaidBox() {
        int[] out = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (int[] box : drawn) {
            if (box[2] < box[0]) {
                continue;
            }
            out[0] = Math.min(out[0], box[0] - originX);
            out[1] = Math.min(out[1], box[1] - originY);
            out[2] = Math.max(out[2], box[2] - originX);
            out[3] = Math.max(out[3], box[3] - originY);
        }
        return out[2] < out[0] ? null : out;
    }

    // The first value of `key` anywhere in an effect file's JSON (its structs' entries are key / value pairs).
    private static String findValue(Object json, String key) {
        if (json instanceof Map<?, ?> map) {
            if (key.equals(map.get("key")) && map.get("value") instanceof String value) {
                return value;
            }
            for (Object child : map.values()) {
                String found = findValue(child, key);
                if (found != null) {
                    return found;
                }
            }
        } else if (json instanceof List<?> list) {
            for (Object child : list) {
                String found = findValue(child, key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
