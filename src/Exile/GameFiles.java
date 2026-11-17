package Exile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// Reads the game's data files from the resources folder.
public final class GameFiles {

    private GameFiles() {
    }

    public static boolean exists(String path) {
        return GameFiles.class.getClassLoader().getResource(path) != null;
    }

    public static List<String> readLines(String path) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(open(path), StandardCharsets.UTF_8))) {
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            return lines;
        } catch (IOException e) {
            throw new RuntimeException("Unable to read file: " + path, e);
        }
    }

    public static Properties readProperties(String path) {
        try (InputStream stream = open(path)) {
            Properties properties = new Properties();
            properties.load(stream);
            return properties;
        } catch (IOException e) {
            throw new RuntimeException("Unable to read settings: " + path, e);
        }
    }

    public static int number(Properties properties, String key) {
        return (int) Math.round(decimal(properties, key));
    }

    public static double decimal(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new RuntimeException("Missing setting: " + key);
        }
        return Double.parseDouble(value.trim());
    }

    private static InputStream open(String path) {
        InputStream stream = GameFiles.class.getClassLoader().getResourceAsStream(path);
        if (stream == null) {
            throw new RuntimeException("File not found in resources: " + path);
        }
        return stream;
    }
}
