package Exile.effects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// An effect's own rig, read from the game's files kept beside a skill's particle file: where each bone and socket
// of an effect object (.ao) is, in world units, at a time of its animation. Read:
// - `<name>.ao.json` (poe_data_tools translate of the .ao): its ClientAnimationController's `skeleton`, and each
//   `socket` with its `parent` (root when none) and `translation`; its AnimationController's `default_animation`;
// - `<skeleton>.json` (translate of the .ast): the bones (name, first child, next sibling, rest transform, its
//   translation in the last row) and each animation's name, frame rate and byte range;
// - `<skeleton>.tracks.bin`: the .ast's keyframes, unpacked from its Oodle bundle by
//   C:/Projects/poe-extract/scripts/ast_tracks.py (the bytes as the game packs them, nothing typed in). One track per
//   animated bone: a byte, uint32 bone, six uint32 key counts (a version 11 or later skeleton has one more uint32,
//   33 bytes in all; 29 before), then the keys as float32: scale (frame, x, y, z), rotation (frame, x, y, z, w),
//   position (frame, x, y, z), and three more sets, empty in the files seen;
// - `<animation>.amd.json` (translate of the .amd): the animation's length (`animation_time`, ms).
// A key between two frames is read straight between them (linear); after the last key, the last. Positions are
// relative to the parent bone, scaled by its scale and turned by its rotation; a socket the same on its parent.
// Not read: a socket's own `scale` entry (the side sockets' "0 0 0").
public final class EffectRig {
    private final List<String> names = new ArrayList<>();
    private final List<Integer> parents = new ArrayList<>();
    private final List<double[]> restPositions = new ArrayList<>();
    // Bone index -> its keys: [0] scale, [1] rotation, [2] position (each key: frame, then its values).
    private final Map<Integer, double[][][]> tracks = new HashMap<>();
    // Socket name -> {parent bone name, x, y, z}.
    private final Map<String, Object[]> sockets = new LinkedHashMap<>();
    private double frameRate = 30;
    private double lengthSeconds;
    private String animation;
    private final List<String> log = new ArrayList<>();
    private boolean loaded;

    // Reads the rig of `aoName` (the .ao's file name) from `folder`; a missing file leaves it unloaded (isLoaded).
    public EffectRig(String folder, String aoName) {
        String aoText = GameMaterial.readText(folder + aoName + ".json");
        if (aoText == null) {
            log.add("not read: " + aoName + ".json not kept");
            return;
        }
        Object ao = GameMaterial.Json.parse(aoText);
        String skeleton = null;
        String amd = null;
        String current = null;
        for (Map<String, Object> entry : entries(ao)) {
            String key = String.valueOf(entry.get("key"));
            String value = String.valueOf(entry.get("value"));
            switch (key) {
                case "skeleton" -> skeleton = value;
                case "metadata" -> amd = value;
                case "default_animation" -> animation = value;
                case "socket" -> {
                    current = value;
                    sockets.put(current, new Object[]{"root", 0.0, 0.0, 0.0});
                }
                case "parent" -> {
                    if (current != null) {
                        sockets.get(current)[0] = value;
                    }
                }
                case "translation" -> {
                    if (current != null) {
                        String[] xyz = value.trim().split("\\s+");
                        Object[] socket = sockets.get(current);
                        for (int c = 0; c < 3 && c < xyz.length; c++) {
                            socket[c + 1] = Double.parseDouble(xyz[c]);
                        }
                    }
                }
                default -> {
                }
            }
        }
        if (skeleton == null) {
            log.add("not read: no skeleton named in " + aoName);
            return;
        }
        String skeletonFile = GameMaterial.fileName(skeleton);
        String astText = GameMaterial.readText(folder + skeletonFile + ".json");
        byte[] trackBytes = readBytes(folder + skeletonFile + ".tracks.bin");
        if (astText == null) {
            log.add("not read: " + skeletonFile + ".json not kept");
            return;
        }
        Map<String, Object> ast = GameMaterial.cast((Map<?, ?>) GameMaterial.Json.parse(astText));
        int version = ((Double) GameMaterial.cast((Map<?, ?>) ast.get("header")).get("version")).intValue();
        List<Object> bones = GameMaterial.list(ast.get("bones"));
        for (int i = 0; i < bones.size(); i++) {
            names.add(null);
            parents.add(-1);
            restPositions.add(new double[3]);
        }
        for (int i = 0; i < bones.size(); i++) {
            Map<String, Object> bone = GameMaterial.cast((Map<?, ?>) bones.get(i));
            names.set(i, String.valueOf(bone.get("name")));
            List<Object> rows = GameMaterial.list(bone.get("transform"));
            List<Object> last = GameMaterial.list(rows.get(3));
            restPositions.set(i, new double[]{(Double) last.get(0), (Double) last.get(1), (Double) last.get(2)});
            // A bone's first child, and that child's siblings, have it as their parent.
            Object child = bone.get("child");
            while (child instanceof Double index) {
                int c = index.intValue();
                parents.set(c, i);
                child = GameMaterial.cast((Map<?, ?>) bones.get(c)).get("sibling");
            }
        }
        List<Object> animations = GameMaterial.list(ast.get("animations"));
        Map<String, Object> chosen = null;
        for (Object a : animations) {
            Map<String, Object> map = GameMaterial.cast((Map<?, ?>) a);
            if (chosen == null || String.valueOf(map.get("name")).equals(animation)) {
                chosen = map;
            }
        }
        if (chosen != null && trackBytes != null) {
            frameRate = (Double) chosen.get("framerate");
            Map<String, Object> location = GameMaterial.cast((Map<?, ?>) chosen.get("data_location"));
            readTracks(trackBytes, ((Double) location.get("offset")).intValue(),
                    ((Double) location.get("length")).intValue(), ((Double) chosen.get("num_tracks")).intValue(),
                    version >= 11 ? 33 : 29);
        } else {
            log.add("keyframes not read: " + skeletonFile + ".tracks.bin not kept, or no animation in the skeleton");
        }
        String amdText = amd == null ? null : GameMaterial.readText(folder + GameMaterial.fileName(amd) + ".json");
        if (amdText != null) {
            for (Object group : GameMaterial.list(GameMaterial.cast((Map<?, ?>) GameMaterial.Json.parse(amdText))
                    .get("groups"))) {
                Map<String, Object> map = GameMaterial.cast((Map<?, ?>) group);
                if (String.valueOf(map.get("name")).equals(animation) && map.get("animation_time") instanceof Double ms) {
                    lengthSeconds = ms / 1000;
                }
            }
        }
        loaded = true;
        log.add(String.format(Locale.ROOT, "%s: skeleton %s (version %d, %d bones: %s), animation `%s` at %.0f frames/s, "
                        + "%s long (%s), %d animated bones, %d sockets", aoName, skeletonFile, version, names.size(),
                names, animation, frameRate, lengthSeconds > 0 ? lengthSeconds + " s" : "length not read",
                amd == null ? "no .amd named" : GameMaterial.fileName(amd), tracks.size(), sockets.size()));
    }

    private void readTracks(byte[] bytes, int offset, int length, int count, int head) {
        ByteBuffer data = ByteBuffer.wrap(bytes, offset, length).slice().order(ByteOrder.LITTLE_ENDIAN);
        int p = 0;
        int[] widths = {4, 5, 4, 4, 5, 4};
        for (int t = 0; t < count; t++) {
            int bone = data.getInt(p + 1);
            int[] counts = new int[6];
            for (int k = 0; k < 6; k++) {
                counts[k] = data.getInt(p + 5 + 4 * k);
            }
            p += head;
            double[][][] sets = new double[3][][];
            for (int k = 0; k < 6; k++) {
                double[][] keys = new double[counts[k]][widths[k]];
                for (int n = 0; n < counts[k]; n++) {
                    for (int w = 0; w < widths[k]; w++) {
                        keys[n][w] = data.getFloat(p);
                        p += 4;
                    }
                }
                if (k < 3) {
                    sets[k] = keys;
                }
            }
            tracks.put(bone, sets);
        }
        if (p != length) {
            log.add("WARNING: the tracks read " + p + " bytes of the animation's " + length);
        }
    }

    private static byte[] readBytes(String path) {
        try (InputStream stream = EffectRig.class.getClassLoader().getResourceAsStream(path)) {
            return stream == null ? null : stream.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException("Unable to read " + path, e);
        }
    }

    // Every key / value entry of the .ao's structs, in order.
    private static List<Map<String, Object>> entries(Object json) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (json instanceof Map<?, ?> map) {
            if (map.containsKey("key") && map.containsKey("value")) {
                out.add(GameMaterial.cast(map));
            }
            for (Object child : map.values()) {
                out.addAll(entries(child));
            }
        } else if (json instanceof List<?> list) {
            for (Object child : list) {
                out.addAll(entries(child));
            }
        }
        return out;
    }

    public boolean isLoaded() {
        return loaded;
    }

    public List<String> getLog() {
        return log;
    }

    public double getLengthSeconds() {
        return lengthSeconds;
    }

    // The animation's key frames per second (its `framerate` in the .ast).
    public double getFrameRate() {
        return frameRate;
    }

    public boolean has(String name) {
        return names.contains(name) || sockets.containsKey(name);
    }

    // Where a bone or socket is at `seconds` into the animation: {x, y, z} in world units from the rig's root.
    public double[] point(String name, double seconds) {
        Object[] socket = sockets.get(name);
        if (socket != null) {
            double[][] parent = bone(names.indexOf((String) socket[0]), seconds);
            return place(parent, new double[]{(Double) socket[1], (Double) socket[2], (Double) socket[3]});
        }
        double[][] bone = bone(names.indexOf(name), seconds);
        return bone[0];
    }

    // Whether the animation's keyframes were read (the .tracks.bin kept), not only the rest pose.
    public boolean hasKeys() {
        return !tracks.isEmpty();
    }

    // A bone's {position, scale, rotation (x, y, z, w)} in the rig at `seconds` into the animation (none for a name
    // the rig does not have): what a skinned mesh's vertex bound to it is carried by (RigModel).
    public double[][] pose(String name, double seconds) {
        return bone(names.indexOf(name), seconds);
    }

    // A point given in a bone's own space (the pose of `pose`), in the rig's.
    public static double[] apply(double[][] pose, double[] local) {
        return place(pose, local);
    }

    // A bone's {position, scale, rotation (x, y, z, w)} in the rig, at a time.
    private double[][] bone(int index, double seconds) {
        if (index < 0) {
            return new double[][]{{0, 0, 0}, {1, 1, 1}, {0, 0, 0, 1}};
        }
        double[][][] keys = tracks.get(index);
        double frame = seconds * frameRate;
        double[] position = keys == null || keys[2].length == 0 ? restPositions.get(index) : at(keys[2], frame);
        double[] scale = keys == null || keys[0].length == 0 ? new double[]{1, 1, 1} : at(keys[0], frame);
        double[] rotation = keys == null || keys[1].length == 0 ? new double[]{0, 0, 0, 1} : at(keys[1], frame);
        int parent = parents.get(index);
        if (parent < 0) {
            return new double[][]{position, scale, rotation};
        }
        double[][] up = bone(parent, seconds);
        double[] worldScale = {up[1][0] * scale[0], up[1][1] * scale[1], up[1][2] * scale[2]};
        return new double[][]{place(up, position), worldScale, multiply(up[2], rotation)};
    }

    // A point given in a bone's own space, in the rig's.
    private static double[] place(double[][] bone, double[] local) {
        double[] scaled = {local[0] * bone[1][0], local[1] * bone[1][1], local[2] * bone[1][2]};
        double[] turned = rotate(bone[2], scaled);
        return new double[]{bone[0][0] + turned[0], bone[0][1] + turned[1], bone[0][2] + turned[2]};
    }

    // The values of a key set at a frame: straight between the two keys around it, the last after the end.
    private static double[] at(double[][] keys, double frame) {
        int width = keys[0].length - 1;
        if (frame <= keys[0][0]) {
            return java.util.Arrays.copyOfRange(keys[0], 1, width + 1);
        }
        for (int k = 1; k < keys.length; k++) {
            if (frame <= keys[k][0]) {
                double share = (frame - keys[k - 1][0]) / (keys[k][0] - keys[k - 1][0]);
                double[] out = new double[width];
                for (int c = 0; c < width; c++) {
                    out[c] = keys[k - 1][c + 1] + (keys[k][c + 1] - keys[k - 1][c + 1]) * share;
                }
                return out;
            }
        }
        return java.util.Arrays.copyOfRange(keys[keys.length - 1], 1, width + 1);
    }

    private static double[] rotate(double[] q, double[] v) {
        double x = q[0];
        double y = q[1];
        double z = q[2];
        double w = q[3];
        double length = Math.sqrt(x * x + y * y + z * z + w * w);
        if (length == 0) {
            return v;
        }
        x /= length;
        y /= length;
        z /= length;
        w /= length;
        // v + 2w (q x v) + 2 q x (q x v)
        double cx = y * v[2] - z * v[1];
        double cy = z * v[0] - x * v[2];
        double cz = x * v[1] - y * v[0];
        double ddx = y * cz - z * cy;
        double ddy = z * cx - x * cz;
        double ddz = x * cy - y * cx;
        return new double[]{v[0] + 2 * (w * cx + ddx), v[1] + 2 * (w * cy + ddy), v[2] + 2 * (w * cz + ddz)};
    }

    private static double[] multiply(double[] a, double[] b) {
        return new double[]{
                a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
                a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
                a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
                a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]};
    }
}
