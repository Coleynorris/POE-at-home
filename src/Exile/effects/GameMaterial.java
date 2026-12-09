package Exile.effects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A game material (.mat) and the files it leads to, read from the copies kept next to a skill's particle file
// (the game's own bytes, as poe_data_tools extracts them: a .mat is UTF-16 JSON, a shader graph .fxgraph and a
// translated mesh .json are UTF-8 JSON). The particle file names each emitter's material and its first texture;
// a material whose own shader graph samples another picture as its colour (`base_color_texture`) draws that
// picture, and the first texture is only an input of the graph (a noise or a mask). A skill without such copies
// reads nothing here, and its emitters play the particle file's texture as before.
public final class GameMaterial {
    private final String folder;
    private final String name;
    // The material's graph instances in order: the shader graph file each comes from and its custom parameters.
    private final List<Map<String, Object>> graphs = new ArrayList<>();

    private GameMaterial(String folder, String name, Map<String, Object> json) {
        this.folder = folder;
        this.name = name;
        for (Object graph : list(json.get("graphinstances"))) {
            if (graph instanceof Map<?, ?> map) {
                graphs.add(cast(map));
            }
        }
    }

    // The material of a game path (`Art/particles/.../flash_ring_alpha.mat`) from its copy in `folder`, or null
    // when the skill keeps no copy of it.
    public static GameMaterial load(String folder, String gamePath) {
        if (gamePath == null || gamePath.equals("-")) {
            return null;
        }
        String file = fileName(gamePath);
        String text = readText(folder + file);
        if (text == null) {
            return null;
        }
        Object json = Json.parse(text);
        return json instanceof Map<?, ?> map ? new GameMaterial(folder, file, cast(map)) : null;
    }

    public String getName() {
        return name;
    }

    // The shader graph files of its graph instances, by name (`flash_ring_alpha`, `LUT`, ...).
    public List<String> graphNames() {
        List<String> names = new ArrayList<>();
        for (Map<String, Object> graph : graphs) {
            String parent = String.valueOf(graph.get("parent"));
            names.add(parent.substring(parent.lastIndexOf('/') + 1).replace(".fxgraph", ""));
        }
        return names;
    }

    // The material's own shader graph (its first, not one of the game's shared `Effects/Graphs/General` ones),
    // read from its copy next to the material, or null.
    public Map<String, Object> ownGraph() {
        if (graphs.isEmpty()) {
            return null;
        }
        String parent = String.valueOf(graphs.get(0).get("parent"));
        if (parent.toLowerCase(Locale.ROOT).contains("/effects/graphs/general/")) {
            return null;
        }
        String text = readText(folder + fileName(parent));
        Object json = text == null ? null : Json.parse(text);
        return json instanceof Map<?, ?> map ? cast(map) : null;
    }

    // The picture the material's own shader graph samples as its colour (its SampleTexture node whose custom
    // parameter is `base_color_texture`), as the PNG name the exporter gives it, or null.
    public String basePicture() {
        Map<String, Object> graph = ownGraph();
        if (graph == null) {
            return null;
        }
        for (Object node : list(graph.get("nodes"))) {
            if (node instanceof Map<?, ?> map && "SampleTexture".equals(map.get("type"))
                    && "base_color_texture".equals(map.get("custom_parameter"))) {
                List<Object> parameters = list(map.get("parameters"));
                if (!parameters.isEmpty() && parameters.get(0) instanceof Map<?, ?> first
                        && first.get("path") instanceof String path) {
                    return pictureName(path);
                }
            }
        }
        return null;
    }

    // The picture its shared `BasicColour` graph samples as its colour (`base_color_texture`), as the PNG name the
    // exporter gives it, or null: the colour of a material with no own graph (a model's, such as fortify_buffc.mat).
    public String basicColourPicture() {
        Map<String, Object> parameter = parameter("BasicColour", "base_color_texture");
        return parameter != null && parameter.get("path") instanceof String path ? pictureName(path) : null;
    }

    // How the material lays its colour: added light (its `ForceAdditive` graph), multiplied (`ForceMultiply`), or
    // see-through.
    public Engine.ParticleBlend.Mode blendMode() {
        List<String> names = graphNames();
        return names.contains("ForceAdditive") ? Engine.ParticleBlend.Mode.ADD
                : names.contains("ForceMultiply") ? Engine.ParticleBlend.Mode.MULTIPLY : Engine.ParticleBlend.Mode.BLEND;
    }

    // The lookup picture of its `LUT` graph (`LUT_tex`), which recolours the picture by its brightness, or null.
    public String lutPicture() {
        Map<String, Object> parameter = parameter("LUT", "LUT_tex");
        return parameter != null && parameter.get("path") instanceof String path ? pictureName(path) : null;
    }

    // A number or colour a graph instance of the material sets (`GlowCenter`, `color`), or null.
    public double[] value(String graph, String parameterName) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        if (parameter == null) {
            return null;
        }
        Object value = parameter.get("value");
        if (value instanceof Double number) {
            return new double[]{number};
        }
        List<Object> values = list(value);
        double[] out = new double[values.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = values.get(i) instanceof Double number ? number : 0;
        }
        return out;
    }

    // A curve a graph instance of the material sets (`Wind Velocity`, `Over-Life Multiplier`): its key points as
    // {time, value, 1 when `Smooth`}, in the file's order, or null when it has none. A curve of one channel is kept
    // under that channel's name (Scale_OverLife's `A`): read from there.
    public double[][] points(String graph, String parameterName) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        if (parameter != null && !(parameter.get("points") instanceof List<?>) && parameter.size() == 1
                && parameter.values().iterator().next() instanceof Map<?, ?> channel) {
            parameter = cast(channel);
        }
        if (parameter == null || !(parameter.get("points") instanceof List<?>)) {
            return null;
        }
        List<Object> keys = list(parameter.get("points"));
        double[][] out = new double[keys.size()][];
        for (int i = 0; i < out.length; i++) {
            Map<String, Object> key = cast((Map<?, ?>) keys.get(i));
            out[i] = new double[]{key.get("time") instanceof Double t ? t : 0, key.get("value") instanceof Double v ? v : 0,
                    "Smooth".equals(key.get("type")) ? 1 : 0};
        }
        return out;
    }

    // A colour curve a graph instance sets as one curve per channel (Channel_LookUpColor's `Color Look Up RGB`: R, G
    // and B), read at `time` (straight between its keys), or null when it has none.
    public double[] colourAt(String graph, String parameterName, double time) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        if (parameter == null) {
            return null;
        }
        double[] out = new double[3];
        String[] channels = {"R", "G", "B"};
        for (int c = 0; c < 3; c++) {
            if (!(parameter.get(channels[c]) instanceof Map<?, ?> channel)) {
                return null;
            }
            List<Object> keys = list(channel.get("points"));
            double value = 0;
            for (int i = 0; i < keys.size(); i++) {
                Map<String, Object> key = cast((Map<?, ?>) keys.get(i));
                double t = key.get("time") instanceof Double d ? d : 0;
                double v = key.get("value") instanceof Double d ? d : 0;
                if (i == 0 || t <= time) {
                    value = v;
                }
                if (i > 0 && t > time) {
                    Map<String, Object> before = cast((Map<?, ?>) keys.get(i - 1));
                    double t0 = before.get("time") instanceof Double d ? d : 0;
                    double v0 = before.get("value") instanceof Double d ? d : 0;
                    value = time <= t0 ? v0 : v0 + (v - v0) * (time - t0) / (t - t0);
                    break;
                }
            }
            out[c] = value;
        }
        return out;
    }

    // The `variance` a curve parameter states (0 when none).
    public double variance(String graph, String parameterName) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        if (parameter != null && !parameter.containsKey("variance") && parameter.size() == 1
                && parameter.values().iterator().next() instanceof Map<?, ?> channel) {
            parameter = cast(channel);
        }
        return parameter != null && parameter.get("variance") instanceof Double v ? v : 0;
    }

    // The flip-book grid a graph instance of the material sets (its `Number of Frames X & Y` parameter, such as
    // Basic_FlipbookSmoke's `03. Number of Frames X & Y`): {columns, rows}, or null. The grid of a picture the
    // material's graph cuts into frames itself, where the particle file says `frames 1 1`.
    public int[] flipbookGrid() {
        for (Map<String, Object> instance : graphs) {
            for (Object custom : list(instance.get("custom_parameters"))) {
                if (custom instanceof Map<?, ?> map && map.get("name") instanceof String name
                        && name.endsWith("Number of Frames X & Y")) {
                    List<Object> parameters = list(map.get("parameters"));
                    if (!parameters.isEmpty() && parameters.get(0) instanceof Map<?, ?> first) {
                        List<Object> values = list(first.get("value"));
                        if (values.size() == 2 && values.get(0) instanceof Double x && values.get(1) instanceof Double y) {
                            return new int[]{Math.max(1, (int) Math.round(x)), Math.max(1, (int) Math.round(y))};
                        }
                    }
                }
            }
        }
        return null;
    }

    // Whether the material's own graph plays its flip-book once over the particle's life, from the first frame (a
    // SampleFlipbookOnce node), read from its copy.
    public boolean playsFlipbookOnce() {
        Map<String, Object> graph = ownGraph();
        if (graph == null) {
            return false;
        }
        for (Object node : list(graph.get("nodes"))) {
            if (node instanceof Map<?, ?> map && map.get("type") instanceof String type
                    && type.startsWith("SampleFlipbookOnce")) {
                return true;
            }
        }
        return false;
    }

    // The channel of its picture the material's own graph takes as the whole colour (a link from one channel of a
    // sampled picture, `swizzle` x / y / z, into AlbedoColor's `xyz`): 0 red, 1 green, 2 blue; -1 when the graph
    // takes the picture's colour as it is (or the skill keeps no copy of the graph).
    public int albedoChannel() {
        Map<String, Object> graph = ownGraph();
        if (graph == null) {
            return -1;
        }
        for (Object link : list(graph.get("links"))) {
            if (link instanceof Map<?, ?> map && map.get("src") instanceof Map<?, ?> src
                    && map.get("dst") instanceof Map<?, ?> dst && "AlbedoColor".equals(dst.get("type"))
                    && "xyz".equals(dst.get("swizzle")) && src.get("type") instanceof String type
                    && type.startsWith("Sample") && src.get("swizzle") instanceof String swizzle) {
                int channel = "xyz".indexOf(swizzle);
                if (swizzle.length() == 1 && channel >= 0) {
                    return channel;
                }
            }
        }
        return -1;
    }

    // The channel of its picture the material's own graph takes as the alpha: a link from one channel of a sampled
    // picture into AlbedoColor's `w`, straight or through one Multiply (lava_splash_2X2.fxgraph: the picture's red
    // times the particle's alpha); 0 red, 1 green, 2 blue, 3 alpha; -1 when none (or no copy of the graph).
    public int alphaChannel() {
        Map<String, Object> graph = ownGraph();
        if (graph == null) {
            return -1;
        }
        List<Object> links = list(graph.get("links"));
        for (Object link : links) {
            if (!(link instanceof Map<?, ?> map) || !(map.get("src") instanceof Map<?, ?> src)
                    || !(map.get("dst") instanceof Map<?, ?> dst) || !"AlbedoColor".equals(dst.get("type"))
                    || !"w".equals(dst.get("swizzle"))) {
                continue;
            }
            int channel = sampledChannel(src);
            if (channel >= 0) {
                return channel;
            }
            if ("Multiply".equals(src.get("type"))) {
                for (Object into : links) {
                    if (into instanceof Map<?, ?> other && other.get("dst") instanceof Map<?, ?> to
                            && other.get("src") instanceof Map<?, ?> from && "Multiply".equals(to.get("type"))
                            && String.valueOf(to.get("index")).equals(String.valueOf(src.get("index")))
                            && sampledChannel(from) >= 0) {
                        return sampledChannel(from);
                    }
                }
            }
        }
        return -1;
    }

    // One channel of a sampled picture a link starts from (its `swizzle` x / y / z / w), or -1.
    private static int sampledChannel(Map<?, ?> src) {
        if (src.get("type") instanceof String type && type.startsWith("Sample")
                && src.get("swizzle") instanceof String swizzle && swizzle.length() == 1) {
            return "xyzw".indexOf(swizzle);
        }
        return -1;
    }

    // The picture a shared graph of the material samples by default, read from that graph's copy kept beside the
    // material (Smoke.fxgraph's `01.Smoke_tex`: smoke_BC7.dds): the first texture node of the first kept graph that
    // has one, unless the material sets that parameter itself; as the PNG name the exporter gives it, or null.
    public String sharedGraphPicture() {
        for (Map<String, Object> instance : graphs) {
            String parent = String.valueOf(instance.get("parent"));
            String text = readText(folder + fileName(parent));
            Object json = text == null ? null : Json.parse(text);
            if (!(json instanceof Map<?, ?> graph)) {
                continue;
            }
            for (Object node : list(graph.get("nodes"))) {
                if (node instanceof Map<?, ?> map && map.get("type") instanceof String type
                        && (type.equals("InputTexture") || type.equals("SampleTexture"))
                        && map.get("custom_parameter") instanceof String custom) {
                    String graphName = parent.substring(parent.lastIndexOf('/') + 1).replace(".fxgraph", "");
                    Map<String, Object> set = parameter(graphName, custom);
                    if (set != null && set.get("path") instanceof String path) {
                        return pictureName(path);
                    }
                    List<Object> parameters = list(map.get("parameters"));
                    if (!parameters.isEmpty() && parameters.get(0) instanceof Map<?, ?> first
                            && first.get("path") instanceof String path) {
                        return pictureName(path);
                    }
                }
            }
        }
        return null;
    }

    // Whether that colour is given in sRGB (the game's `"srgb": true`).
    // The mask picture its AddMask_TexFinal graph multiplies the final picture by (its `Mask_tex`, as the PNG name
    // the exporter gives it), or null. Its `Use_R_channel` 1 takes the mask's red channel.
    public String finalMaskPicture() {
        Map<String, Object> parameter = parameter("AddMask_TexFinal", "Mask_tex");
        return parameter != null && parameter.get("path") instanceof String path ? pictureName(path) : null;
    }

    // The picture a graph instance of the material samples (`DielectricSpecGloss`, `AlbedoTransparency_TEX`), as the
    // PNG name the exporter gives it, or null.
    public String picture(String graph, String parameterName) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        return parameter != null && parameter.get("path") instanceof String path ? pictureName(path) : null;
    }

    public boolean isSrgb(String graph, String parameterName) {
        Map<String, Object> parameter = parameter(graph, parameterName);
        return parameter != null && Boolean.TRUE.equals(parameter.get("srgb"));
    }

    private Map<String, Object> parameter(String graph, String parameterName) {
        for (Map<String, Object> instance : graphs) {
            String parent = String.valueOf(instance.get("parent"));
            if (!parent.toLowerCase(Locale.ROOT).endsWith("/" + graph.toLowerCase(Locale.ROOT) + ".fxgraph")) {
                continue;
            }
            for (Object custom : list(instance.get("custom_parameters"))) {
                if (custom instanceof Map<?, ?> map && parameterName.equals(map.get("name"))) {
                    List<Object> parameters = list(map.get("parameters"));
                    if (!parameters.isEmpty() && parameters.get(0) instanceof Map<?, ?> first) {
                        return cast(first);
                    }
                }
            }
        }
        return null;
    }

    // A mesh's bounding box from its translated copy (`<mesh file>.json`, poe_data_tools translate): min and max
    // of x, y and z, or null when the skill keeps no copy.
    public static double[] meshBox(String folder, String gamePath) {
        if (gamePath == null || gamePath.equals("-")) {
            return null;
        }
        String text = readText(folder + fileName(gamePath) + ".json");
        Object json = text == null ? null : Json.parse(text);
        if (!(json instanceof Map<?, ?> map)) {
            return null;
        }
        List<Object> box = list(map.get("bbox"));
        if (box.size() != 6) {
            return null;
        }
        double[] out = new double[6];
        for (int i = 0; i < 6; i++) {
            out[i] = box.get(i) instanceof Double number ? number : 0;
        }
        return out;
    }

    // Whether a mesh lies in one plane (an extent of its bounding box is 0): a flat shape, the same as a flat
    // picture cut to its outline.
    public static boolean isFlat(double[] box) {
        return box != null && (box[1] - box[0] == 0 || box[3] - box[2] == 0 || box[5] - box[4] == 0);
    }

    // The PNG name the exporter gives a game texture: its file name in lower case, .dds as .png.
    public static String pictureName(String gamePath) {
        return fileName(gamePath).replaceAll("\\.dds$", ".png");
    }

    public static String fileName(String gamePath) {
        return gamePath.substring(gamePath.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
    }

    // A resource's text: UTF-16 (little end first) when it holds zero bytes, as the game's .mat and .sm files do,
    // otherwise UTF-8; null when the resource is missing.
    public static String readText(String path) {
        try (InputStream stream = GameMaterial.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                return null;
            }
            byte[] bytes = stream.readAllBytes();
            boolean wide = false;
            for (int i = 0; i < Math.min(bytes.length, 64); i++) {
                wide |= bytes[i] == 0;
            }
            String text = new String(bytes, wide ? StandardCharsets.UTF_16LE : StandardCharsets.UTF_8);
            return text.startsWith("﻿") ? text.substring(1) : text;
        } catch (IOException e) {
            throw new RuntimeException("Unable to read " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> cast(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    @SuppressWarnings("unchecked")
    static List<Object> list(Object value) {
        return value instanceof List<?> list ? (List<Object>) list : List.of();
    }

    // Plain JSON: objects as maps (keys in order), arrays as lists, numbers as Double, true/false, null, strings.
    static final class Json {
        private final String text;
        private int at;

        private Json(String text) {
            this.text = text;
        }

        static Object parse(String text) {
            Json json = new Json(text);
            json.space();
            return json.value();
        }

        private Object value() {
            space();
            char c = text.charAt(at);
            if (c == '{') {
                at++;
                Map<String, Object> map = new LinkedHashMap<>();
                space();
                if (text.charAt(at) == '}') {
                    at++;
                    return map;
                }
                while (true) {
                    space();
                    String key = string();
                    space();
                    at++; // ':'
                    map.put(key, value());
                    space();
                    if (text.charAt(at++) == '}') {
                        return map;
                    }
                }
            }
            if (c == '[') {
                at++;
                List<Object> list = new ArrayList<>();
                space();
                if (text.charAt(at) == ']') {
                    at++;
                    return list;
                }
                while (true) {
                    list.add(value());
                    space();
                    if (text.charAt(at++) == ']') {
                        return list;
                    }
                }
            }
            if (c == '"') {
                return string();
            }
            if (text.startsWith("true", at)) {
                at += 4;
                return Boolean.TRUE;
            }
            if (text.startsWith("false", at)) {
                at += 5;
                return Boolean.FALSE;
            }
            if (text.startsWith("null", at)) {
                at += 4;
                return null;
            }
            int start = at;
            while (at < text.length() && "+-0123456789.eE".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
            return Double.parseDouble(text.substring(start, at));
        }

        private String string() {
            StringBuilder out = new StringBuilder();
            at++; // opening quote
            while (true) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return out.toString();
                }
                if (c == '\\') {
                    char escaped = text.charAt(at++);
                    switch (escaped) {
                        case 'n' -> out.append('\n');
                        case 't' -> out.append('\t');
                        case 'r' -> out.append('\r');
                        case 'b' -> out.append('\b');
                        case 'f' -> out.append('\f');
                        case 'u' -> {
                            out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                            at += 4;
                        }
                        default -> out.append(escaped);
                    }
                } else {
                    out.append(c);
                }
            }
        }

        private void space() {
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
                at++;
            }
        }
    }
}
