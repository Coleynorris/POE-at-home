package Exile.tools;

import Exile.world.AreaDefinition;
import Exile.world.AreaGraph;
import Exile.items.BaseData;
import Exile.actors.CharacterClass;
import Exile.items.Currency;
import Exile.actors.Experience;
import Exile.combat.FlaskCharges;
import Exile.GameFiles;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.GoldPrices;
import Exile.actors.Hillock;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemMod;
import Exile.items.MonsterDrops;
import Exile.actors.MonsterMod;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterStats;
import Exile.audio.MusicTable;
import Exile.actors.NpcTalk;
import Exile.actors.PassiveTree;
import Exile.actors.Player;
import Exile.world.QuestLog;
import Exile.items.QuestRewards;
import Exile.items.Rarity;
import Exile.combat.Requirements;
import Exile.actors.SandSpitter;
import Exile.actors.GravelEater;
import Exile.audio.SfxTable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Test only (the game never loads it; the table_audit capture scenarios do): checks the numbers
// the running game holds against PoE 1's tables (spec 072). It reads the table values from the
// snapshot that tools/export_table_snapshot.py writes (resources/test/table_snapshot.txt, one line
// group;key;field;value;table;row), asks the game's own loaded objects for each one through their
// getters, and returns one result line per value:
//   group;key;field;game value;table value;table;row;result
// result: "ok", "MISMATCH" or "exception: <reason>" (resources/test/table_audit_exceptions.txt,
// group;key;field;reason, a "*" at the end of a key or field matching any rest). Values the game
// holds that no table gives are lines with table value "none": each must be an exception, or it is
// a MISMATCH. A value the game cannot give is "missing" (a MISMATCH). An exception line that matches
// no audit line is an "unused exception", counted as a mismatch. Nothing is kept after a run: the
// snapshot is the caller's list, and the class has no static state.
public final class TableAudit {
    public static final String SNAPSHOT = "test/table_snapshot.txt";
    public static final String EXCEPTIONS = "test/table_audit_exceptions.txt";
    // Numbers compare within this (integers and texts exactly: a difference of 1 is past it).
    static final double TOLERANCE = 0.001;
    // The groups of spec 072, in the order the notes list them.
    static final List<String> GROUPS = List.of("monster_level", "monster_kind", "rarity", "monster_mod", "player_class",
            "experience", "flask", "flask_charges", "item_base", "item_mod", "currency", "gem", "quest", "npc_talk",
            "vendor", "drops", "music_sfx", "area", "passive");
    static final String MISSING = "missing";
    public static final String NONE = "none";

    // Values the audit found different from the tables and this item changed in the game's files
    // (group;key;field;old;new;table;row). The "area" tag shows as "AoE" (T:gemtags r14, SkillTag) and
    // Vitality's CooldownGroup is the table's 36 (gem_levels.txt).
    public static final List<String> FIXES = List.of(
            "gem;GROUND_SLAM;GemTags;Area,Attack,Melee,Slam;AoE,Attack,Melee,Slam;gemeffects;r29",
            "gem;MOLTEN_STRIKE;GemTags;Area,Attack,Fire,Melee,Projectile,Strike;AoE,Attack,Fire,Melee,Projectile,Strike;gemeffects;r426",
            "gem;SHIELD_CRUSH;GemTags;Area,Attack,Melee,Physical;AoE,Attack,Melee,Physical;gemeffects;r1074",
            "gem;SHIELD_CHARGE;GemTags;Area,Attack,Melee,Movement,Physical,Travel;AoE,Attack,Melee,Movement,Physical,Travel;gemeffects;r38",
            "gem;LEAP_SLAM;GemTags;Area,Attack,Melee,Movement,Slam,Travel;AoE,Attack,Melee,Movement,Slam,Travel;gemeffects;r13",
            "gem;VITALITY;GemTags;Area,Aura,Spell;AoE,Aura,Spell;gemeffects;r245",
            "gem;ENDURING_CRY;GemTags;Area,Duration,Warcry;AoE,Duration,Warcry;gemeffects;r41",
            "gem;INTIMIDATING_CRY;GemTags;Area,Duration,Physical,Warcry;AoE,Duration,Physical,Warcry;gemeffects;r832",
            "gem;MELEE_SPLASH;GemTags;Area,Attack,Melee,Strike,Support;AoE,Attack,Melee,Strike,Support;gemeffects;r337",
            "gem;FLAMEWOOD;GemTags;Area,Fire,Projectile,Spell,Support,Totem,Trigger;AoE,Fire,Projectile,Spell,Support,Totem,Trigger;gemeffects;r1194",
            "gem;VITALITY;CooldownGroup_1;0;36;grantedeffectsperlevel;r17223",
            "gem;VITALITY;CooldownGroup_2;0;36;grantedeffectsperlevel;r17224",
            "gem;VITALITY;CooldownGroup_3;0;36;grantedeffectsperlevel;r17225",
            "gem;VITALITY;CooldownGroup_4;0;36;grantedeffectsperlevel;r17226",
            "gem;VITALITY;CooldownGroup_5;0;36;grantedeffectsperlevel;r17227",
            "gem;VITALITY;CooldownGroup_6;0;36;grantedeffectsperlevel;r17228");

    // One compared value.
    public record Line(String group, String key, String field, String game, String table, String tableName, String row,
                String result) {
        public String text() {
            return String.join(";", group, key, field, game, table, tableName, row, result);
        }

        public boolean ok() {
            return result.equals("ok");
        }

        boolean isException() {
            return result.startsWith("exception: ");
        }
    }

    // What a run found: every line, the exception lines that matched nothing, and counts per group
    // ({checked, ok, exceptions, mismatches}).
    public record Report(List<Line> lines, List<String> unusedExceptions, Map<String, int[]> counts, int snapshotLines) {
        public int checked() {
            return lines.size();
        }

        public int count(int column) {
            int total = 0;
            for (int[] group : counts.values()) {
                total += group[column];
            }
            return total;
        }

        public int mismatches() {
            return count(3);
        }

        public Line find(String group, String key, String field) {
            for (Line line : lines) {
                if (line.group.equals(group) && line.key.equals(key) && line.field.equals(field)) {
                    return line;
                }
            }
            return null;
        }
    }

    // One line of the exceptions list.
    private record Listed(String group, String key, String field, String reason, String text) {
        boolean matches(Line line) {
            return group.equals(line.group) && fits(key, line.key) && fits(field, line.field);
        }

        private static boolean fits(String pattern, String value) {
            return pattern.endsWith("*") ? value.startsWith(pattern.substring(0, pattern.length() - 1))
                    : pattern.equals(value);
        }
    }

    private final AreaGraph areas;
    private final List<Line> lines = new ArrayList<>();
    // group;key;field -> the snapshot's {value, table, row}.
    private final Map<String, String[]> snapshot = new LinkedHashMap<>();
    private final Map<String, Set<String>> keysByGroup = new HashMap<>();

    private TableAudit(AreaGraph areas) {
        this.areas = areas;
    }

    public static List<String> readSnapshot() {
        return GameFiles.readLines(SNAPSHOT);
    }

    public static List<String> readExceptions() {
        return GameFiles.readLines(EXCEPTIONS);
    }

    // Compares the game with the snapshot. areas: the game's loaded area graph (ExileGame.getAct1).
    public static Report run(List<String> snapshotLines, List<String> exceptionLines, AreaGraph areas) {
        TableAudit audit = new TableAudit(areas);
        int count = audit.readLines(snapshotLines);
        audit.compareSnapshot();
        audit.compareEnumBases();
        audit.checkCoverage();
        audit.gameOnlyValues();
        return audit.finish(exceptionLines, count);
    }

    private int readLines(List<String> text) {
        int count = 0;
        for (String line : text) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            // The value may hold ";": three fields from the left, two from the right.
            int first = line.indexOf(';');
            int second = line.indexOf(';', first + 1);
            int third = line.indexOf(';', second + 1);
            int last = line.lastIndexOf(';');
            int beforeLast = line.lastIndexOf(';', last - 1);
            String group = line.substring(0, first);
            String key = line.substring(first + 1, second);
            String field = line.substring(second + 1, third);
            snapshot.put(group + ";" + key + ";" + field, new String[]{line.substring(third + 1, beforeLast),
                    line.substring(beforeLast + 1, last), line.substring(last + 1)});
            keysByGroup.computeIfAbsent(group, g -> new LinkedHashSet<>()).add(key);
            count++;
        }
        return count;
    }

    // ------------------------------------------------------------ comparing

    private void compareSnapshot() {
        for (Map.Entry<String, String[]> entry : snapshot.entrySet()) {
            String[] id = entry.getKey().split(";", 3);
            String[] table = entry.getValue();
            String game = gameValue(id[0], id[1], id[2]);
            String tableValue = table[0];
            if (id[0].equals("npc_talk") && id[2].equals("Text")) {
                // The game keeps the text without the table's markup (NpcTalk): compare it so.
                tableValue = NpcTalk.withoutMarkup(tableValue);
            }
            add(id[0], id[1], id[2], game == null ? MISSING : game, tableValue, table[1], table[2]);
        }
    }

    private void add(String group, String key, String field, String game, String table, String tableName, String row) {
        lines.add(new Line(group, key, field, game, table, tableName, row, same(game, table) ? "ok" : "MISMATCH"));
    }

    // A value no table gives: an exception must name it.
    private void addGameOnly(String group, String key, String field, Object game) {
        lines.add(new Line(group, key, field, text(game), NONE, "-", "-", "MISMATCH"));
    }

    public static boolean same(String game, String table) {
        if (game.equals(MISSING) || table.equals(MISSING)) {
            return false;
        }
        if (game.equals(table)) {
            return true;
        }
        try {
            return Math.abs(Double.parseDouble(game) - Double.parseDouble(table)) <= TOLERANCE;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private Report finish(List<String> exceptionLines, int snapshotCount) {
        List<Listed> exceptions = new ArrayList<>();
        for (String text : exceptionLines) {
            if (text.isBlank() || text.startsWith("#")) {
                continue;
            }
            String[] f = text.split(";", 4);
            exceptions.add(new Listed(f[0], f[1], f[2], f.length > 3 ? f[3] : "", text));
        }
        Set<Listed> used = new java.util.HashSet<>();
        List<Line> results = new ArrayList<>();
        for (Line line : lines) {
            Listed found = null;
            for (Listed exception : exceptions) {
                if (exception.matches(line)) {
                    found = exception;
                    break;
                }
            }
            if (found != null) {
                used.add(found);
                line = new Line(line.group, line.key, line.field, line.game, line.table, line.tableName, line.row,
                        "exception: " + found.reason);
            }
            results.add(line);
        }
        Map<String, int[]> counts = new LinkedHashMap<>();
        for (String group : GROUPS) {
            counts.put(group, new int[4]);
        }
        for (Line line : results) {
            int[] group = counts.computeIfAbsent(line.group, g -> new int[4]);
            group[0]++;
            group[line.ok() ? 1 : line.isException() ? 2 : 3]++;
        }
        List<String> unused = new ArrayList<>();
        for (Listed exception : exceptions) {
            if (!used.contains(exception)) {
                unused.add(exception.text);
                counts.computeIfAbsent(exception.group, g -> new int[4])[3]++;
            }
        }
        return new Report(results, unused, counts, snapshotCount);
    }

    // ------------------------------------------------------------ the game's values

    public static String text(Object value) {
        if (value == null) {
            return MISSING;
        }
        if (value instanceof Double number) {
            return TableSnapshotExport.fmt(number);
        }
        if (value instanceof Float number) {
            return TableSnapshotExport.fmt(number.doubleValue());
        }
        if (value instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (Object item : list) {
                parts.add(String.valueOf(item));
            }
            return parts.isEmpty() ? "-" : String.join(",", parts);
        }
        return TableSnapshotExport.fmt(value);
    }

    private static String sorted(java.util.Collection<String> values) {
        return text(new ArrayList<>(new TreeSet<>(values)));
    }

    private static String orDash(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    // The value the game holds for one snapshot line, or null when it has none.
    private String gameValue(String group, String key, String field) {
        Object value = switch (group) {
            case "monster_level" -> monsterLevel(key, field);
            case "monster_kind" -> monsterKind(key, field);
            case "rarity" -> rarity(key, field);
            case "monster_mod" -> monsterMod(key, field);
            case "player_class" -> playerClass(key, field);
            case "experience" -> experience(key);
            case "flask" -> flask(key, field);
            case "item_base" -> itemBase(key, field);
            case "item_mod" -> itemMod(key, field);
            case "currency" -> currency(key, field);
            case "gem" -> gem(key, field);
            case "quest" -> quest(key, field);
            case "npc_talk" -> npcTalk(key, field);
            case "vendor" -> field.equals("unknown_0") ? GoldPrices.forLevel(Integer.parseInt(key)) : null;
            case "drops" -> drops(key, field);
            case "music_sfx" -> musicSfx(key, field);
            case "area" -> area(key, field);
            case "passive" -> passive(key, field);
            default -> null;
        };
        return value == null ? null : value instanceof String s ? s : text(value);
    }

    private static Object monsterLevel(String key, String field) {
        MonsterStats.Level level = MonsterStats.levels().get(Integer.parseInt(key));
        if (level == null) {
            return null;
        }
        return switch (field) {
            case "Damage" -> level.damage();
            case "MonsterLife" -> level.life();
            case "Experience" -> level.experience();
            case "Evasion" -> level.evasion();
            case "Accuracy" -> level.accuracy();
            case "Armour" -> level.armour();
            default -> null;
        };
    }

    private static MonsterStats.Kind kind(String name) {
        try {
            return MonsterStats.of(name, 1, Rarity.NORMAL).kind();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Object monsterKind(String key, String field) {
        if (field.equals("MinimumAttackDistance") && (key.equals(SandSpitter.KIND) || key.equals(GravelEater.KIND))) {
            return SandSpitter.MIN_DISTANCE / Player.PIXELS_PER_UNIT;
        }
        if (field.equals("TagsKeys")) {
            Set<String> tags = MonsterModifiers.tagsOf(key);
            return tags.isEmpty() ? null : sorted(tags);
        }
        MonsterStats.Kind kind = kind(key);
        if (kind == null) {
            return null;
        }
        return switch (field) {
            case "Name" -> kind.shownName();
            case "Variety" -> kind.variety();
            case "LifeMultiplier" -> kind.lifePercent();
            case "DamageMultiplier" -> kind.damagePercent();
            case "ExperienceMultiplier" -> kind.experiencePercent();
            case "AttackSpeed" -> kind.attackTime();
            case "MovementSpeed" -> kind.movementSpeed();
            case "MaximumAttackDistance" -> kind.attackDistance();
            case "MonsterTypesKey" -> kind.type();
            case "DamageSpread" -> kind.damageSpread();
            case "Accuracy" -> kind.accuracy();
            case "Armour" -> kind.armour();
            case "Evasion" -> kind.evasion();
            default -> null;
        };
    }

    private static Object rarity(String key, String field) {
        if (key.startsWith("item_")) {
            Rarity rarity = Rarity.valueOf(key.substring(5));
            return field.equals("MinMods") ? rarity.getMinModifiers() : rarity.getMaxModifiers();
        }
        if (key.equals("UNIQUE")) {
            MonsterStats.UniqueBonus bonus = MonsterStats.uniqueBonus();
            return switch (field) {
                case "life" -> bonus.lifeFinal();
                case "experience" -> bonus.experience();
                case "damage" -> bonus.damageFinal();
                default -> null;
            };
        }
        MonsterModifiers.RarityRules rules = MonsterModifiers.rules(Rarity.valueOf(key));
        return switch (field) {
            case "life" -> rules.lifeFinal();
            case "experience" -> rules.experience();
            case "damage" -> rules.damageFinal();
            case "movement" -> rules.movement();
            case "attack_speed" -> rules.attackSpeed();
            case "MinMods" -> rules.minMods();
            case "MaxMods" -> rules.maxMods();
            case "MaxPrefix" -> rules.maxPrefixes();
            case "MaxSuffix" -> rules.maxSuffixes();
            default -> null;
        };
    }

    private static Object monsterMod(String key, String field) {
        MonsterMod mod = null;
        for (MonsterMod each : MonsterModifiers.all()) {
            if (each.id().equals(key)) {
                mod = each;
            }
        }
        if (mod == null) {
            return null;
        }
        if (field.startsWith("stat:")) {
            Double value = mod.stats().get(field.substring(5));
            return value;
        }
        return switch (field) {
            case "Name" -> mod.name();
            case "GenerationType" -> mod.prefix() ? "PREFIX" : "SUFFIX";
            case "Level" -> MonsterModifiers.MOD_LEVEL;
            case "Weight" -> mod.weight();
            case "NeverOn" -> sorted(mod.neverOn());
            default -> null;
        };
    }

    private static Object playerClass(String key, String field) {
        CharacterClass found = null;
        for (CharacterClass each : CharacterClass.values()) {
            if (each.getDisplayName().equals(key)) {
                found = each;
            }
        }
        if (found == null) {
            return null;
        }
        return switch (field) {
            case "Id" -> found.getCharactersId();
            case "BaseMaxLife" -> found.getBaseLife();
            case "BaseMaxMana" -> found.getBaseMana();
            case "BaseStrength" -> found.getStrength();
            case "BaseDexterity" -> found.getDexterity();
            case "BaseIntelligence" -> found.getIntelligence();
            case "MinDamage" -> found.getUnarmedMinDamage();
            case "MaxDamage" -> found.getUnarmedMaxDamage();
            case "WeaponSpeed" -> found.getUnarmedAttackTimeMillis();
            case "MaxAttackDistance" -> found.getReach();
            default -> null;
        };
    }

    private static Object experience(String key) {
        if (key.startsWith("player_level_")) {
            int level = Integer.parseInt(key.substring("player_level_".length()));
            return level >= 1 && level <= Experience.MAXIMUM_LEVEL ? Experience.forLevel(level) : null;
        }
        int split = key.lastIndexOf('_');
        List<Long> totals = GemLevels.experienceTable(key.substring(0, split));
        int level = Integer.parseInt(key.substring(split + 1));
        return level <= totals.size() ? totals.get(level - 1) : null;
    }

    private static ItemBase byDisplayName(String name, Item.Kind kind) {
        for (ItemBase base : ItemBase.values()) {
            if (base.getKind() == kind && base.getDisplayName().equals(name)) {
                return base;
            }
        }
        return null;
    }

    private static Object flask(String key, String field) {
        ItemBase base = byDisplayName(key, Item.Kind.FLASK);
        if (base == null) {
            return null;
        }
        return switch (field) {
            case "LifePerUse" -> base.getLifePerUse();
            case "ManaPerUse" -> base.getManaPerUse();
            case "RecoverySeconds" -> base.getRecoverySeconds();
            case "BuffStatValue" -> base.getMovementSpeedPercent();
            case "MaxCharges" -> base.getMaxCharges();
            case "PerCharge" -> base.getChargesPerUse();
            case "Width" -> base.getWidth();
            case "Height" -> base.getHeight();
            default -> null;
        };
    }

    private static BaseData baseData(String id) {
        try {
            return BaseData.get(id);
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private static Object itemBase(String key, String field) {
        BaseData base = baseData(key);
        if (base == null) {
            return null;
        }
        return switch (field) {
            case "Name" -> base.name();
            case "ItemClass" -> base.itemClass();
            case "Width" -> base.width();
            case "Height" -> base.height();
            case "DropLevel" -> base.dropLevel();
            case "Implicit_ModsKeys" -> text(base.implicits());
            case "TagsKeys" -> text(base.tags());
            case "ItemVisualIdentity" -> base.visualIdentity();
            case "DamageMin" -> base.damageMin();
            case "DamageMax" -> base.damageMax();
            case "Speed" -> base.speed();
            case "Critical" -> base.critical();
            case "RangeMax" -> base.rangeMax();
            case "ArmourMin" -> base.armourMin();
            case "ArmourMax" -> base.armourMax();
            case "EvasionMin" -> base.evasionMin();
            case "EvasionMax" -> base.evasionMax();
            case "EnergyShieldMin" -> base.energyShieldMin();
            case "EnergyShieldMax" -> base.energyShieldMax();
            case "IncreasedMovementSpeed" -> base.movementSpeed();
            case "Block" -> base.block();
            case "ReqStr" -> base.reqStr();
            case "ReqDex" -> base.reqDex();
            case "ReqInt" -> base.reqInt();
            default -> null;
        };
    }

    private static Object itemMod(String key, String field) {
        ItemMod mod = ItemMod.get(key);
        if (mod == null) {
            return null;
        }
        if (field.startsWith("stat:")) {
            for (ItemMod.StatRange range : mod.stats()) {
                if (range.stat().equals(field.substring(5))) {
                    return range.min() + ":" + range.max();
                }
            }
            return null;
        }
        return switch (field) {
            case "Name" -> mod.name();
            case "Level" -> mod.level();
            case "GenerationType" -> mod.prefix() ? "prefix" : "suffix";
            case "Families" -> text(mod.families());
            case "SpawnWeight_TagsKeys" -> text(mod.spawnTags());
            case "SpawnWeight_Values" -> text(mod.spawnWeights());
            default -> null;
        };
    }

    private static Object currency(String key, String field) {
        Currency currency;
        try {
            currency = Currency.get(key);
        } catch (IllegalStateException e) {
            return null;
        }
        return switch (field) {
            case "StackSize" -> currency.stackSize();
            case "Name" -> currency.name();
            case "Description" -> currency.description();
            case "Directions" -> currency.directions();
            case "FullStack_BaseItemTypesKey" -> orDash(currency.becomes());
            default -> null;
        };
    }

    private static Object gem(String key, String field) {
        GemType gem;
        try {
            gem = GemType.valueOf(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
        switch (field) {
            case "Name":
                return gem.getDisplayName();
            case "ItemExperienceType":
                return GemLevels.experienceType(gem);
            case "StrengthRequirementPercent":
                return Requirements.gemShares(gem)[0];
            case "DexterityRequirementPercent":
                return Requirements.gemShares(gem)[1];
            case "IntelligenceRequirementPercent":
                return Requirements.gemShares(gem)[2];
            case "GemTags":
                return sorted(Arrays.asList(gem.tagLine().split(", ")));
            case "CastTime":
                return Math.round(gem.getCastTime() * 1000);
            case "CostMultiplier":
                return gem.getCostMultiplier();
            default:
                break;
        }
        int split = field.lastIndexOf('_');
        String name = field.substring(0, split);
        int level = Integer.parseInt(field.substring(split + 1));
        GemLevels.CooldownRow cooldown = GemLevels.cooldown(gem, level);
        return switch (name) {
            case "PlayerLevelReq" -> gem.getPlayerLevelFor(level);
            case "Mana" -> gem.getManaCost(level);
            case "AttackSpeedMultiplier" -> gem.getAttackSpeedChange(level);
            case "Cooldown" -> gem.getCooldownMillis(level);
            case "CooldownGroup" -> gem.getCooldownGroup(level);
            case "StoredUses" -> cooldown == null ? 0 : cooldown.storedUses();
            case "ManaReservationFlat" -> gem.getManaReservation(level);
            // The game keeps the percentage it deals (224.3); the table how far above 100 % it goes x 100.
            case "DamageEffectiveness" -> Math.round((gem.getEffectiveness(level) - 100) * 100);
            case "extra_radius" -> gem.getExtraRadius(level);
            case "close_target_bonus" -> gem.getCloseTargetBonus(level);
            case "min_damage" -> gem.getMinDamage(level);
            case "max_damage" -> gem.getMaxDamage(level);
            case "min_per_armour" -> gem.getMinPerArmour(level);
            case "max_per_armour" -> gem.getMaxPerArmour(level);
            case "movement_speed" -> gem.getMovementSpeedBonus(level);
            case "full_life_stun" -> gem.getFullLifeStunBonus(level);
            case "guard_limit" -> gem.getGuardLimit(level);
            case "totem_life" -> gem.getTotemLifeBonus(level);
            case "life_regeneration" -> gem.getLifeRegenerationPerMinute(level);
            case "radius_bonus" -> gem.getAuraRadiusBonus(level);
            case "warcry_speed" -> gem.getWarcrySpeed(level);
            case "duration" -> gem.getWarcryDurationMillis(level);
            case "value" -> gem.getValue(level);
            case "second_value" -> gem.getSecondValue(level);
            case "third_value" -> gem.getThirdValue(level);
            default -> null;
        };
    }

    private static Object quest(String key, String field) {
        if (key.startsWith("state_r")) {
            int row = Integer.parseInt(key.substring(7));
            for (QuestLog.Quest quest : QuestLog.get().getQuests()) {
                for (QuestLog.State state : quest.getStates()) {
                    if (state.row() == row) {
                        return switch (field) {
                            case "Quest" -> state.questId();
                            case "Order" -> state.order();
                            case "FlagsPresent" -> text(state.present());
                            case "FlagsMissing" -> text(state.missing());
                            case "Text" -> TableSnapshotExport.fmt(state.text());
                            case "Message" -> orDash(state.message());
                            default -> null;
                        };
                    }
                }
            }
            return null;
        }
        QuestRewards rewards = QuestRewards.get();
        if (key.startsWith("offer_")) {
            QuestRewards.Offer offer = rewards.offer(key.substring(6));
            if (offer == null) {
                return null;
            }
            return field.equals("QuestFlag") ? orDash(offer.takenFlag()) : offer.getQuestId();
        }
        if (key.startsWith("reward_r")) {
            int row = Integer.parseInt(key.substring(8));
            for (QuestRewards.Offer offer : rewards.getOffers()) {
                for (QuestRewards.Reward reward : offer.getRewards()) {
                    if (reward.row() == row) {
                        return switch (field) {
                            case "RewardOffer" -> reward.offerId();
                            case "Characters" -> orDash(reward.characters());
                            case "Reward" -> reward.baseId();
                            case "RewardLevel" -> reward.level();
                            case "RewardStack" -> reward.stack();
                            default -> null;
                        };
                    }
                }
            }
            return null;
        }
        if (key.startsWith("name_")) {
            String baseId = key.substring(5);
            return rewards.hasTableName(baseId) ? rewards.nameOf(baseId) : null;
        }
        QuestLog.Quest quest;
        try {
            quest = QuestLog.get().quest(key);
        } catch (RuntimeException e) {
            return null;
        }
        return switch (field) {
            case "Name" -> quest.getName();
            case "Type" -> quest.getType();
            case "Row" -> quest.getRow();
            default -> null;
        };
    }

    private static Object npcTalk(String key, String field) {
        NpcTalk talk = NpcTalk.get();
        if (key.startsWith("npc_")) {
            return talk.npcIds().contains(key.substring(4)) ? talk.nameOf(key.substring(4)) : null;
        }
        if (key.startsWith("text_")) {
            String textKey = key.substring(5);
            String text = talk.text(textKey);
            if (text == null) {
                return null;
            }
            return field.equals("Text") ? TableSnapshotExport.fmt(text) : orDash(talk.classOf(textKey));
        }
        int row = Integer.parseInt(key.substring("option_r".length()));
        for (String npc : talk.npcIds()) {
            for (NpcTalk.Option option : talk.rowsOf(npc)) {
                if (option.row() == row) {
                    return switch (field) {
                        case "NPCKey" -> npc;
                        case "DialogueOption" -> option.title();
                        case "QuestFlag1" -> text(option.present());
                        case "QuestFlag2" -> text(option.missing());
                        case "QuestFlag3" -> text(option.sets());
                        case "QuestFlag4" -> orDash(option.flag4());
                        case "QuestFlag5" -> orDash(option.flag5());
                        case "Category" -> option.category().name();
                        case "NPCTextAudioKeys" -> text(option.textKeys());
                        case "QuestRewardOffersKey" -> orDash(option.offer());
                        default -> null;
                    };
                }
            }
        }
        return null;
    }

    private static Object drops(String key, String field) {
        if (key.startsWith("Metadata/Items/Currency/")) {
            String id = key.substring("Metadata/Items/Currency/".length());
            for (MonsterDrops.CurrencyDrop drop : MonsterDrops.currencies()) {
                if (drop.base().getCurrency().id().equals(id)) {
                    return drop.dropLevel();
                }
            }
            return null;
        }
        if (field.equals("DropLevel")) {
            ItemBase flask = byDisplayName(key, Item.Kind.FLASK);
            return flask == null ? null : MonsterDrops.dropLevelOf(flask);
        }
        MonsterDrops.Bonus bonus = MonsterDrops.bonusOf(MonsterDrops.Kind.valueOf(key.toUpperCase(Locale.ROOT)));
        return switch (field) {
            case "quantity" -> bonus.quantity();
            case "rarity" -> bonus.rarity();
            case "higher_level" -> bonus.higherLevel();
            default -> null;
        };
    }

    private static String withoutExtension(String file) {
        return file.endsWith(".wav") ? file.substring(0, file.length() - 4) : file;
    }

    private static Object musicSfx(String key, String field) {
        if (key.startsWith("music_")) {
            MusicTable.Line line = MusicTable.load().lineFor(key.substring(6));
            if (line == null) {
                return null;
            }
            return field.equals("Id") ? line.trackId() : withoutExtension(line.file());
        }
        SfxTable.Line line = SfxTable.load().lineFor(key.substring(4));
        if (line == null) {
            return null;
        }
        if (field.equals("Id")) {
            int space = line.rowId().indexOf(' ');
            return space < 0 ? line.rowId() : line.rowId().substring(space + 1);
        }
        return line.files().size() == 1 ? withoutExtension(line.files().get(0)) : text(line.files());
    }

    private Object area(String key, String field) {
        AreaDefinition area = areas.contains(key) ? areas.get(key) : null;
        if (area == null) {
            return null;
        }
        return switch (field) {
            case "Name" -> area.getName();
            case "AreaLevel" -> area.getLevel();
            case "IsTown" -> area.isTown();
            case "HasWaypoint" -> area.hasWaypoint();
            case "Connections_WorldAreasKeys" -> sorted(area.getConnections());
            case "ParentTown_WorldAreasKey" -> orDash(area.getParentTown());
            default -> null;
        };
    }

    private static Object passive(String key, String field) {
        PassiveTree tree = PassiveTree.get();
        if (key.equals("tree")) {
            return field.equals("Nodes") ? tree.getNodes().size() : tree.getLinks().size();
        }
        PassiveTree.Node node = tree.getNode(Integer.parseInt(key));
        if (node == null) {
            return null;
        }
        return switch (field) {
            case "Name" -> node.getName();
            case "Kind" -> node.getKind().name();
            case "Lines" -> node.getLines().isEmpty() ? "-" : String.join("|", node.getLines());
            default -> null;
        };
    }

    // ------------------------------------------------------------ lines the snapshot alone doesn't make

    // The enum bases the game builds items from (ItemBase), against the table line of their base:
    // the size kept in the enum, and the numbers its getters give.
    private void compareEnumBases() {
        for (ItemBase base : ItemBase.values()) {
            String key = "ItemBase." + base.name();
            BaseData data = base.getData();
            if (data != null) {
                String id = data.id();
                Object[][] fields = {{"Name", base.getDisplayName()}, {"Width", base.getWidth()},
                        {"Height", base.getHeight()}, {"DamageMin", base.getMinDamage()},
                        {"DamageMax", base.getMaxDamage()}, {"Speed", base.getAttackTimeMillis()},
                        {"Critical", base.getCriticalChance() * 100}, {"RangeMax", base.getReach()}};
                for (Object[] field : fields) {
                    addFromSnapshot("item_base", key, (String) field[0], text(field[1]),
                            "item_base;" + id + ";" + field[0]);
                }
            } else if (base.isCurrency()) {
                String id = base.getCurrency().id();
                addFromSnapshot("currency", key, "StackSize", text(base.getMaxStack()), "currency;" + id + ";StackSize");
                addFromSnapshot("currency", key, "Name", base.getDisplayName(), "currency;" + id + ";Name");
            }
        }
        // The vendor's table row for each level (GoldPrices.rowFor), against the snapshot's row.
        for (int level = 1; level <= 13; level++) {
            String[] entry = snapshot.get("vendor;" + level + ";unknown_0");
            if (entry != null) {
                add("vendor", String.valueOf(level), "row", GoldPrices.rowFor(level), entry[2], entry[1], entry[2]);
            }
        }
        // The sound lines' table rows (the r<n> of sfx.txt), against the snapshot's row.
        for (SfxTable.Line line : SfxTable.load().getLines()) {
            String[] entry = snapshot.get("music_sfx;sfx_" + line.eventId() + ";Id");
            if (entry != null) {
                add("music_sfx", "sfx_" + line.eventId(), "row", line.rowId().split(" ")[0], entry[2], entry[1], entry[2]);
            }
        }
    }

    private void addFromSnapshot(String group, String key, String field, String game, String snapshotKey) {
        String[] entry = snapshot.get(snapshotKey);
        if (entry == null) {
            add(group, key, field, game, MISSING, "-", "-");
        } else {
            add(group, key, field, game, entry[0], entry[1], entry[2]);
        }
    }

    // Objects the game has that the snapshot has no line for: they were never checked.
    private void checkCoverage() {
        Set<String> mods = keysByGroup.getOrDefault("monster_mod", Set.of());
        for (MonsterMod mod : MonsterModifiers.all()) {
            if (!mods.contains(mod.id())) {
                add("monster_mod", mod.id(), "in_table", "true", MISSING, "mods", "-");
            }
        }
        Set<String> bases = keysByGroup.getOrDefault("item_base", Set.of());
        for (BaseData base : BaseData.all()) {
            if (!bases.contains(base.id())) {
                add("item_base", base.id(), "in_table", "true", MISSING, "baseitemtypes", "-");
            }
        }
        Set<String> itemMods = keysByGroup.getOrDefault("item_mod", Set.of());
        for (ItemMod mod : ItemMod.all()) {
            if (!itemMods.contains(mod.id())) {
                add("item_mod", mod.id(), "in_table", "true", MISSING, "mods", "-");
            }
        }
    }

    // What the game holds that no table gives (the exceptions list must name each one).
    private void gameOnlyValues() {
        addGameOnly("flask_charges", "normal", "charges_per_kill", FlaskCharges.forRarity(Rarity.NORMAL));
        addGameOnly("flask_charges", "magic", "charges_per_kill", FlaskCharges.forRarity(Rarity.MAGIC));
        addGameOnly("flask_charges", "rare", "charges_per_kill", FlaskCharges.forRarity(Rarity.RARE));
        addGameOnly("flask_charges", "unique", "charges_per_kill", FlaskCharges.forUnique());
        addGameOnly("monster_kind", "all", "pixels_per_unit", Player.PIXELS_PER_UNIT);
        addGameOnly("monster_kind", "Hillock", "sword_attack_time_share", Hillock.swordAttackTimeShare());
        addGameOnly("monster_kind", "Hillock", "unhurt_updates_at_extract", Hillock.unhurtUpdates());
        addGameOnly("monster_kind", SandSpitter.KIND, "shot_speed_px_per_update", SandSpitter.SHOT_SPEED);
        addGameOnly("vendor", "rule", "price_of_a_normal_base", "gold_prices.txt at the base's DropLevel (Driftwood Club "
                + GoldPrices.priceOf(new Item(ItemBase.DRIFTWOOD_CLUB)) + ")");
        addGameOnly("vendor", "rule", "price_column", "unknown_0");
        addGameOnly("gem", "all", "attribute_points_per_level", Requirements.gemAttributePerLevel());
        for (GemType gem : GemType.values()) {
            Requirements needs = Requirements.ofGem(gem, 5);
            addGameOnly("gem", gem.name(), "attributes_at_level_5", needs.str() + "/" + needs.dex() + "/"
                    + needs.intelligence());
        }
        addGameOnly("drops", "normal", "drop_chance", MonsterDrops.expectedDrops(MonsterDrops.Kind.NORMAL));
        addGameOnly("drops", "all", "currency_share", MonsterDrops.currencyShare());
        double[] gear = MonsterDrops.gearWeights(MonsterDrops.Kind.NORMAL);
        addGameOnly("drops", "normal", "gear_weights", TableSnapshotExport.fmt(gear[0]) + "/"
                + TableSnapshotExport.fmt(gear[1]) + "/" + TableSnapshotExport.fmt(gear[2]));
        for (MonsterDrops.Kind kind : MonsterDrops.Kind.values()) {
            MonsterDrops.Bonus bonus = MonsterDrops.bonusOf(kind);
            String key = kind.name().toLowerCase(Locale.ROOT);
            addGameOnly("drops", key, "magic_factor", bonus.magicFactor());
            addGameOnly("drops", key, "rare_factor", bonus.rareFactor());
        }
        for (MonsterDrops.CurrencyDrop drop : MonsterDrops.currencies()) {
            addGameOnly("drops", drop.base().name(), "currency_weight", drop.weight());
        }
        for (SfxTable.Line line : SfxTable.load().getLines()) {
            addGameOnly("music_sfx", "sfx_" + line.eventId(), "gain", line.gain());
            if (line.table().equals("-")) {
                addGameOnly("music_sfx", "sfx_" + line.eventId(), "table_row", "-");
            }
        }
    }
}
