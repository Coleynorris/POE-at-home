package Exile.items;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// One gear base of Act 1 with its numbers, as resources/item_bases.txt has it (written by
// tools/export_item_bases.py from the game's BaseItemTypes, WeaponTypes, ArmourTypes,
// ShieldTypes and ComponentAttributeRequirements tables). The file is read once, the first
// time a base is asked for.
//   speed: milliseconds per attack; critical: hundredths of a percent (500 = 5.00 %);
//   rangeMax: reach in game units; movementSpeed: IncreasedMovementSpeed (-3 = 3 % slower);
//   sourceRows: the table rows the line came from.
public record BaseData(String id, String name, String itemClass, int width, int height, int dropLevel,
                       List<String> implicits, List<String> tags, String visualIdentity,
                       int damageMin, int damageMax, int speed, int critical, int rangeMax,
                       int armourMin, int armourMax, int evasionMin, int evasionMax,
                       int energyShieldMin, int energyShieldMax, int movementSpeed, int block,
                       int reqStr, int reqDex, int reqInt, String sourceRows) {
    public static final String FILE = "item_bases.txt";
    private static final int FIELDS = 27;
    // By Id, in the order of the file.
    private static final Map<String, BaseData> BY_ID = new LinkedHashMap<>();
    private static final Map<String, BaseData> BY_NAME = new HashMap<>();
    // Testing: bases whose numbers were swapped (the ones from the file, to put back).
    private static final Map<String, BaseData> REPLACED = new HashMap<>();
    private static double loadMillis = -1;

    static {
        long start = System.nanoTime();
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            BaseData base = parse(line);
            BY_ID.put(base.id, base);
            // Two bases may share a name; the first one in the table is the one named.
            BY_NAME.putIfAbsent(base.name, base);
        }
        loadMillis = (System.nanoTime() - start) / 1e6;
    }

    // The base with this BaseItemTypes Id (e.g. "Metadata/Items/Armours/BodyArmours/BodyStr1").
    public static BaseData get(String id) {
        BaseData base = BY_ID.get(id);
        if (base == null) {
            throw new IllegalStateException("No base " + id + " in " + FILE);
        }
        return base;
    }

    // The base with this name (e.g. "Plate Vest"), or null.
    public static BaseData byName(String name) {
        BaseData base = BY_NAME.get(name);
        return base == null ? null : BY_ID.get(base.id);
    }

    public static List<BaseData> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }

    // How long reading the file took, in milliseconds.
    public static double loadMillis() {
        return loadMillis;
    }

    // Testing: gives a base other numbers until restore() (shows the game reads them from here).
    public static void replace(BaseData changed) {
        REPLACED.putIfAbsent(changed.id, get(changed.id));
        BY_ID.put(changed.id, changed);
    }

    public static void restore() {
        BY_ID.putAll(REPLACED);
        REPLACED.clear();
    }

    // The same base with other damage (for replace).
    public BaseData withDamage(int min, int max) {
        return new BaseData(id, name, itemClass, width, height, dropLevel, implicits, tags, visualIdentity, min, max,
                speed, critical, rangeMax, armourMin, armourMax, evasionMin, evasionMax, energyShieldMin,
                energyShieldMax, movementSpeed, block, reqStr, reqDex, reqInt, sourceRows);
    }

    public boolean isWeapon() {
        return speed > 0;
    }

    // The line as it stands in the file.
    public String toLine() {
        return String.join("\t", "base", id, name, itemClass, "" + width, "" + height, "" + dropLevel,
                listed(implicits), listed(tags), visualIdentity, "" + damageMin, "" + damageMax, "" + speed,
                "" + critical, "" + rangeMax, "" + armourMin, "" + armourMax, "" + evasionMin, "" + evasionMax,
                "" + energyShieldMin, "" + energyShieldMax, "" + movementSpeed, "" + block, "" + reqStr,
                "" + reqDex, "" + reqInt, sourceRows);
    }

    private static BaseData parse(String line) {
        String[] f = line.split("\t");
        if (f.length != FIELDS || !f[0].equals("base")) {
            throw new IllegalStateException("Bad line in " + FILE + ": " + line);
        }
        return new BaseData(f[1], f[2], f[3], number(f[4]), number(f[5]), number(f[6]), list(f[7]), list(f[8]), f[9],
                number(f[10]), number(f[11]), number(f[12]), number(f[13]), number(f[14]), number(f[15]),
                number(f[16]), number(f[17]), number(f[18]), number(f[19]), number(f[20]), number(f[21]),
                number(f[22]), number(f[23]), number(f[24]), number(f[25]), f[26]);
    }

    private static int number(String field) {
        return Integer.parseInt(field);
    }

    private static List<String> list(String field) {
        return field.equals("-") ? List.of() : List.of(field.split(","));
    }

    private static String listed(List<String> values) {
        return values.isEmpty() ? "-" : String.join(",", values);
    }
}
