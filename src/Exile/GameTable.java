package Exile;

import java.util.Map;

// Test only: a table dumped by poe_data_tools (JSON: one array of rows) read straight from
// the extraction folder, to check resources/item_bases.txt against the game's own data
// (and to write the table audit's snapshot, TableSnapshotExport).
public final class GameTable {
    public static final String FOLDER = "C:/Projects/poe-extract/out/tables/data/";
    private final String text;
    private int at;

    private GameTable(String text) {
        this.text = text;
    }

    @SuppressWarnings("unchecked")
    public static java.util.List<Map<String, Object>> read(String table) {
        try {
            String text = java.nio.file.Files.readString(java.nio.file.Path.of(FOLDER + table + ".datc64.json"));
            return (java.util.List<Map<String, Object>>) new GameTable(text).value();
        } catch (java.io.IOException e) {
            throw new RuntimeException("Unable to read table " + table, e);
        }
    }

    private Object value() {
        skipSpace();
        char c = text.charAt(at);
        switch (c) {
            case '{':
                return object();
            case '[':
                return array();
            case '"':
                return string();
            case 't':
                at += 4;
                return Boolean.TRUE;
            case 'f':
                at += 5;
                return Boolean.FALSE;
            case 'n':
                at += 4;
                return null;
            default:
                return number();
        }
    }

    private Map<String, Object> object() {
        Map<String, Object> row = new java.util.LinkedHashMap<>();
        at++;
        skipSpace();
        if (text.charAt(at) == '}') {
            at++;
            return row;
        }
        while (true) {
            skipSpace();
            String key = string();
            skipSpace();
            at++; // ':'
            row.put(key, value());
            skipSpace();
            if (text.charAt(at++) == '}') {
                return row;
            }
        }
    }

    private java.util.List<Object> array() {
        java.util.List<Object> list = new java.util.ArrayList<>();
        at++;
        skipSpace();
        if (text.charAt(at) == ']') {
            at++;
            return list;
        }
        while (true) {
            list.add(value());
            skipSpace();
            if (text.charAt(at++) == ']') {
                return list;
            }
        }
    }

    private String string() {
        StringBuilder out = new StringBuilder();
        at++;
        while (true) {
            char c = text.charAt(at++);
            if (c == '"') {
                return out.toString();
            }
            if (c != '\\') {
                out.append(c);
                continue;
            }
            char e = text.charAt(at++);
            switch (e) {
                case 'n' -> out.append('\n');
                case 't' -> out.append('\t');
                case 'r' -> out.append('\r');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case 'u' -> {
                    out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                    at += 4;
                }
                default -> out.append(e);
            }
        }
    }

    public Object number() {
        int start = at;
        while (at < text.length() && "+-0123456789.eE".indexOf(text.charAt(at)) >= 0) {
            at++;
        }
        String digits = text.substring(start, at);
        if (digits.contains(".") || digits.contains("e") || digits.contains("E")) {
            return Double.parseDouble(digits);
        }
        return Long.parseLong(digits);
    }

    private void skipSpace() {
        while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
            at++;
        }
    }

    // A reference is {"TableName": ..., "Id": ...}; ComponentAttributeRequirements gives the Id as text.
    public static String refId(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Map<?, ?> map ? (String) map.get("Id") : (String) value;
    }

    // A list of references is {"TableName": ..., "Ids": [...]}, or [] when empty.
    public static java.util.List<String> refIds(Object value) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        Object list = value instanceof Map<?, ?> map ? map.get("Ids") : value;
        if (list instanceof java.util.List<?> items) {
            for (Object item : items) {
                ids.add((String) item);
            }
        }
        return ids;
    }

    public static int number(Map<String, Object> row, String column) {
        Object value = row == null ? null : row.get(column);
        return value == null ? 0 : ((Number) value).intValue();
    }
}
