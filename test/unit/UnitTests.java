package unit;

import Exile.actors.CharacterClass;
import Exile.CharacterSave;
import Exile.combat.Damage;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.world.PathFinder;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.world.AreaInstance;
import Exile.combat.PlayerCombat;
import Exile.items.Rarity;
import Exile.combat.Requirements;
import Exile.combat.SkillStats;
import Exile.items.Stash;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.world.WaypointState;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// The unit tests of the game's rules: plain checks with no window and no zone, run by
// tools/agent-loop/unit-tests.ps1 (and so by smoke.ps1) after every build. No test library: a check
// that fails is listed and the program ends with code 1. A new rule class gets a method here.
public final class UnitTests {

    private static int checks;
    private static final List<String> FAILURES = new ArrayList<>();
    private static String group = "";

    private UnitTests() {
    }

    public static void main(String[] args) {
        run("Stats", UnitTests::stats);
        run("Damage", UnitTests::damage);
        run("SkillStats", UnitTests::skillStats);
        run("Requirements", UnitTests::requirements);
        run("PathFinder", UnitTests::pathFinder);
        run("ItemGenerator", UnitTests::itemGenerator);
        run("CharacterSave", UnitTests::characterSave);
        run("BossKill", UnitTests::bossKill);
        run("VendorStock", UnitTests::vendorStock);
        run("VendorSell", UnitTests::vendorSell);
        run("WorldPanelLabel", UnitTests::worldPanelLabel);
        run("NpcTalkRows", UnitTests::npcTalkRows);
        run("PassiveTreeScreen", UnitTests::passiveTreeScreen);
        run("ExploredExits", UnitTests::exploredExits);
        run("MeleeEffectTiming", UnitTests::meleeEffectTiming);
        if (!FAILURES.isEmpty()) {
            System.out.println("UNIT TESTS FAILED: " + FAILURES.size() + " of " + checks + " checks");
            for (String failure : FAILURES) {
                System.out.println("  " + failure);
            }
            System.exit(1);
        }
        System.out.println("UNIT TESTS OK (" + checks + " checks)");
        System.exit(0);
    }

    // ---- MeleeEffectTiming: Leap Slam's jump and Molten Strike's landing size read on real footage (spec 124) ----
    // Leap Slam: 350 ms in the air = 21 updates at 60 a second, the feet lifted 0.95 of the standing Marauder's
    // 123 px (117 px) at the top; Molten Strike's landings drawn at 0.77 of the file's size (1.32 / 1.71), Leap
    // Slam's at 0.33 (0.87 / 2.62); Molten Strike's balls land 17.5 to 32.5 units away, a mean of 25 units = 1.77
    // heights of 123 px at 8.70 px a unit.
    private static void meleeEffectTiming() {
        check("leap lasts 21 updates", Exile.combat.MovementSkills.LEAP_UPDATES == 21);
        check("leap arc 0.95 of 123 px", Exile.combat.GemType.LEAP_ARC == Math.round(0.95 * 123));
        check("molten landing scale", Math.abs(Exile.effects.MoltenStrikeArt.LANDING_SCREEN_SCALE
                - Math.round(1.32 / 1.71 * 100) / 100.0) < 1e-9);
        check("leap landing scale", Math.abs(Exile.effects.LeapSlamArt.LANDING_SCREEN_SCALE
                - Math.round(0.87 / 2.62 * 100) / 100.0) < 1e-9);
        double unit = Exile.actors.Player.PIXELS_PER_UNIT;
        double meanUnits = (Exile.effects.MoltenEffects.BALL_MIN_DISTANCE + Exile.effects.MoltenEffects.BALL_MAX_DISTANCE)
                / 2 / unit;
        check("molten balls' mean landing 25 units", Math.abs(meanUnits - 25) < 1e-9);
        check("molten balls' mean landing within 20 % of 1.77 heights",
                Math.abs(meanUnits * unit / 123 - 1.77) <= 0.2 * 1.77);
        // A 250 px jump played out: in the air LEAP_UPDATES updates, the picture lifted LEAP_ARC at the middle.
        // A body with no sprites loaded: only its place matters here.
        Exile.actors.Creature body = new Exile.actors.Creature(0, 0) {
            @Override
            public void face(Engine.Facing facing) {
            }

            @Override
            public void setState(State state) {
            }
        };
        Exile.combat.Dash jump = Exile.combat.Dash.jump(0, 0, 250, 0, 250, Exile.combat.MovementSkills.LEAP_UPDATES,
                Exile.combat.GemType.LEAP_ARC);
        double highest = 0;
        while (!jump.isOver() && jump.getUpdates() < 100) {
            jump.take(body, jump.next(body, null, 0));
            highest = Math.max(highest, jump.getLift());
        }
        check("a jump lasts LEAP_UPDATES updates", jump.getUpdates() == Exile.combat.MovementSkills.LEAP_UPDATES);
        check("a jump lands at its length", Math.abs(body.getFeetX() - 250) < 1e-6);
        // 21 steps: the middle falls between two updates, so the top drawn is sin(10/21 pi) of the arc.
        check("a jump peaks at LEAP_ARC", Math.abs(highest - Exile.combat.GemType.LEAP_ARC
                * Math.sin(Math.PI * 10 / 21.0)) < 1e-6);
    }

    // ---- WorldPanelLabel: a pin's hover label (spec 121) ----
    // clientstrings r742 WorldPanelPinPopupMonsterLevel "Monster level: {0}" with the area's level
    // (T:worldareas AreaLevel: the Coast 2, the Mud Flats 4); r743 WorldPanelPinPopupTown "Town"
    // for the town, whose table level 13 is not shown.
    private static void worldPanelLabel() {
        Exile.world.AreaGraph act1 = Exile.world.AreaGraph.load("areas/act1.areas");
        check("the Coast's label", Exile.ui.WorldPanel.labelOf(act1.get("1_1_2"))
                .equals(List.of("The Coast", "Monster level: 2")));
        check("the Mud Flats' label", Exile.ui.WorldPanel.labelOf(act1.get("1_1_3"))
                .equals(List.of("The Mud Flats", "Monster level: 4")));
        check("the town's label", Exile.ui.WorldPanel.labelOf(act1.get("1_1_town"))
                .equals(List.of("Lioneye's Watch", "Town")));
    }

    // ---- NpcTalkRows: the talk list's rows (spec 122) ----
    // A new character's Nessa: "Introduction" (T:npctalk r0, Gossip) before "Lioneye's Watch" (r5,
    // Quests), the trade rows r20 r21, Goodbye; one row every 22 px from y 46, 16 px more between
    // two kinds, the window ending 8 px under the last: the rows of the 1080p frame (label middles
    // 57, 96, 133, 155, 193, the body's bottom 212).
    private static void npcTalkRows() {
        List<Exile.actors.NpcTalk.Option> options = new ArrayList<>(Exile.actors.NpcTalk.get()
                .optionsOf("Metadata/NPC/Act1/Nessa", new QuestFlags()));
        List<String> titles = new ArrayList<>();
        for (Exile.actors.NpcTalk.Option option : options) {
            titles.add(option.title());
        }
        check("Nessa's rows for a new character, talk before quest talk",
                titles.equals(List.of("Introduction", "Lioneye's Watch", "Purchase Items", "Sell Items")));
        options.add(Exile.actors.NpcTalk.Option.windowRow("Goodbye", options.size()));
        int[] tops = Exile.ui.NpcTalkPanel.OptionList.rowTops(options);
        check("row tops and height", java.util.Arrays.equals(tops, new int[]{46, 84, 122, 144, 182, 212}));
    }

    // ---- PassiveTreeScreen: the bars' wording and the icons' sizes (spec 123) ----
    // clientstrings r135 / r136 "{0} Point(s) Left", r133 / r134 "{0} Refund Point(s) Left": the
    // singular for 1 only (the frame writes "0 Refund Points Left"). Each icon is its frame piece's
    // width (51, 76, 109 picture px = 102, 152, 218 units) over the frames' frame / icon ratio.
    private static void passiveTreeScreen() {
        String[] expected = {"0 Points Left", "1 Point Left", "2 Points Left"};
        String[] refunds = {"0 Refund Points Left", "1 Refund Point Left", "2 Refund Points Left"};
        for (int n = 0; n <= 2; n++) {
            check("points bar for " + n, Exile.ui.PassiveTreeScreen.barLine(n, Exile.ui.PassiveTreeScreen.POINT_LEFT,
                    Exile.ui.PassiveTreeScreen.POINTS_LEFT).equals(expected[n]));
            check("refund bar for " + n, Exile.ui.PassiveTreeScreen.barLine(n, Exile.ui.PassiveTreeScreen.REFUND_LEFT,
                    Exile.ui.PassiveTreeScreen.REFUNDS_LEFT).equals(refunds[n]));
        }
        check("small icon", Math.abs(Exile.ui.PassiveTreeScreen.iconUnits(Exile.actors.PassiveTree.Kind.NORMAL)
                - 102 / 1.38) < 1e-9);
        check("notable icon", Math.abs(Exile.ui.PassiveTreeScreen.iconUnits(Exile.actors.PassiveTree.Kind.NOTABLE)
                - 152 / 1.45) < 1e-9);
        check("keystone icon", Math.abs(Exile.ui.PassiveTreeScreen.iconUnits(Exile.actors.PassiveTree.Kind.KEYSTONE)
                - 218 / 1.70) < 1e-9);
    }

    // ---- Stats: flat adds, increased sums, more multiplies; attributes feed other stats ----
    private static void stats() {
        Stats stats = new Stats();
        near("an empty stat is 0", 0, stats.get(Stat.MAXIMUM_LIFE));
        stats.add(Modifier.flat(Stat.MAXIMUM_LIFE, 100, "base"));
        stats.add(Modifier.increased(Stat.MAXIMUM_LIFE, 10, "ring"));
        stats.add(Modifier.increased(Stat.MAXIMUM_LIFE, 20, "tree"));
        near("increased modifiers add up before multiplying", 130, stats.get(Stat.MAXIMUM_LIFE));
        stats.add(Modifier.more(Stat.MAXIMUM_LIFE, 50, "buff"));
        near("a more modifier multiplies on its own", 195, stats.get(Stat.MAXIMUM_LIFE));
        stats.add(Modifier.more(Stat.MAXIMUM_LIFE, 100, "buff2"));
        near("two more modifiers multiply each other", 390, stats.get(Stat.MAXIMUM_LIFE));

        int version = stats.getVersion();
        stats.removeSource("buff");
        stats.removeSource("buff2");
        near("removing a source takes its modifiers away", 130, stats.get(Stat.MAXIMUM_LIFE));
        check("a change raises the version", stats.getVersion() > version);

        stats.add(Modifier.flat(Stat.STRENGTH, 20, "class"));
        near("2 strength give 1 life", 100 * 1.3 + 10 * 1.3, stats.get(Stat.MAXIMUM_LIFE));
        stats.add(Modifier.flat(Stat.ALL_ATTRIBUTES, 10, "amulet"));
        near("all attributes add to strength", 30, stats.get(Stat.STRENGTH));
        near("all attributes add to dexterity", 10, stats.get(Stat.DEXTERITY));
        near("each dexterity gives 2 accuracy", 20, stats.get(Stat.ACCURACY));
        near("5 strength give 1% melee physical damage", 1.06, stats.multiplier(Stat.MELEE_PHYSICAL_DAMAGE));

        Stats reduced = new Stats();
        reduced.add(Modifier.flat(Stat.ARMOUR, 50, "base"));
        reduced.add(Modifier.increased(Stat.ARMOUR, -150, "curse"));
        near("more than 100% reduced stops at 0", 0, reduced.get(Stat.ARMOUR));

        Stats rounded = new Stats();
        rounded.add(Modifier.flat(Stat.ARMOUR, 10, "base"));
        rounded.add(Modifier.increased(Stat.ARMOUR, 25, "tree"));
        equal("getInt rounds down", 12, rounded.getInt(Stat.ARMOUR));
        near("flatFrom counts one source's flat only", 10, rounded.flatFrom(Stat.ARMOUR, "base"));
        near("flatFrom ignores other sources", 0, rounded.flatFrom(Stat.ARMOUR, "tree"));
    }

    // ---- VendorStock: the 24 items fit the real window's 12 x 11 grid (spec 116) ----
    private static void vendorStock() {
        equal("the stock grid has the real window's 12 columns", 12, Exile.items.VendorStock.COLUMNS);
        equal("the stock grid has the real window's 11 rows", 11, Exile.items.VendorStock.ROWS);
        boolean allFit = true;
        String missing = "";
        for (int level = 1; level <= 12; level++) {
            for (long seed = 0; seed < 20; seed++) {
                Exile.items.VendorStock stock = new Exile.items.VendorStock(level, seed * 7919 + level);
                boolean fit = stock.getItems().size() == Exile.items.VendorStock.SIZE;
                for (String out : stock.getLeftOut()) {
                    fit &= !out.endsWith("(no room)");
                }
                if (!fit && missing.isEmpty()) {
                    missing = " (first miss: level " + level + ", seed " + seed + ": " + stock.getItems().size() + " items)";
                }
                allFit &= fit;
            }
        }
        check("24 items fit in 12 x 11 for levels 1-12, 20 seeds each" + missing, allFit);
    }

    // ---- VendorSell: the plaques' words (spec 118) and the barter rule (spec 041) ----
    private static void vendorSell() {
        equal("the upper plaque names the vendor", "Nessa's Offer", Exile.ui.VendorSellPanel.plaqueFor("Nessa"));
        equal("a vendor with no name gives Vendor's Offer", "Vendor's Offer", Exile.ui.VendorSellPanel.plaqueFor(""));
        equal("the lower plaque is the player's", "Your Offer", Exile.ui.VendorSellPanel.YOUR_OFFER);
        java.util.Map<ItemBase, Integer> two = Exile.ui.VendorSellPanel.offerFor(
                List.of(new Item(ItemBase.RUSTED_SWORD), new Item(ItemBase.IRON_HAT)));
        equal("two normal items give 2 Scroll Fragments",
                "{Scroll Fragment: 2, Transmutation Shard: 0, Alteration Shard: 0}", Exile.ui.VendorSellPanel.describe(two));
        check("nothing offered gives an empty offer", Exile.ui.VendorSellPanel.offerFor(List.of()).isEmpty());
    }

    // ---- Damage ----
    private static void damage() {
        Damage hit = new Damage(10, 5, 0, 2);
        near("total sums the types", 17, hit.total());
        Damage doubled = hit.times(2);
        near("times scales the physical part", 20, doubled.physical());
        near("times scales the fire part", 10, doubled.fire());
        near("times leaves the first hit alone", 10, hit.physical());
        near("physical() makes a physical hit", 8, Damage.physical(8).total());
    }

    // ---- SkillStats: damage rolls and the close-target bonus ----
    private static void skillStats() {
        SkillStats stats = new SkillStats();
        stats.minPhysical = 10;
        stats.maxPhysical = 20;
        Random random = new Random(7);
        boolean inRange = true;
        for (int i = 0; i < 500; i++) {
            double total = stats.rollHit(random).total();
            inRange &= total >= 10 && total <= 20;
        }
        check("500 hits roll between the minimum and the maximum", inRange);
        near("the same seed rolls the same hit", stats.rollHit(new Random(3)).total(),
                stats.rollHit(new Random(3)).total());

        SkillStats stronger = stats.withDamageTimes(2);
        near("withDamageTimes doubles the minimum of the copy", 20, stronger.minPhysical);
        near("withDamageTimes leaves the first one alone", 10, stats.minPhysical);
        stats.multiplyDamage(3);
        near("multiplyDamage scales the maximum", 60, stats.maxPhysical);

        SkillStats fire = new SkillStats();
        fire.minPhysical = 10;
        fire.maxPhysical = 10;
        fire.physicalToFire = 100;
        Damage burning = fire.rollHit(new Random(1));
        near("100% converted to fire leaves no physical", 0, burning.physical());
        near("100% converted to fire is all fire", 10, burning.fire());

        SkillStats slam = new SkillStats();
        near("no close-target bonus: x1", 1, slam.closeTargetMultiplier(0, 100));
        slam.closeTargetBonus = 50;
        near("at the player's feet: the whole bonus", 1.5, slam.closeTargetMultiplier(0, 100));
        near("half way: half the bonus", 1.25, slam.closeTargetMultiplier(50, 100));
        near("at the edge: none", 1, slam.closeTargetMultiplier(100, 100));
        near("beyond the edge: none", 1, slam.closeTargetMultiplier(180, 100));
        near("a radius of 0: none", 1, slam.closeTargetMultiplier(0, 0));
    }

    // ---- Requirements ----
    private static void requirements() {
        Requirements needs = new Requirements(10, 20, 0, 5);
        check("met exactly", needs.isMetBy(10, 20, 0, 5));
        check("met with more", needs.isMetBy(30, 50, 50, 50));
        check("one level short", !needs.isMetBy(9, 20, 0, 5));
        check("one strength short", !needs.isMetBy(10, 19, 0, 5));
        check("one intelligence short", !needs.isMetBy(10, 20, 0, 4));
        check("nothing asked is always met", new Requirements(0, 0, 0, 0).isMetBy(1, 0, 0, 0));

        Requirements low = Requirements.ofGem(Exile.combat.GemType.GROUND_SLAM, 1);
        Requirements high = Requirements.ofGem(Exile.combat.GemType.GROUND_SLAM, 5);
        equal("a gem's level 1 needs character level 1", 1, low.level());
        check("a gem's level 5 asks for a higher level than its level 1", high.level() > low.level());
        check("a gem's level 5 asks for more strength than its level 1", high.str() > low.str());
        check("a strength gem asks for no dexterity or intelligence", high.dex() == 0 && high.intelligence() == 0);
        Requirements spell = Requirements.ofGem(Exile.combat.GemType.FIREBALL, 5);
        check("an intelligence gem asks for intelligence only", spell.intelligence() > 0 && spell.str() == 0);
    }

    // ---- PathFinder on a hand-made grid ----
    private static void pathFinder() {
        int columns = 12;
        int rows = 9;
        int cell = PathFinder.CELL;
        // A wall down column 6 with one gap at row 7.
        boolean[] open = new boolean[columns * rows];
        java.util.Arrays.fill(open, true);
        for (int row = 0; row < rows; row++) {
            open[row * columns + 6] = row == 7;
        }
        PathFinder finder = PathFinder.ofGrid(columns, rows, open);
        double fromX = 2.5 * cell;
        double fromY = 1.5 * cell;
        double toX = 9.5 * cell;
        double toY = 1.5 * cell;
        List<double[]> path = finder.find(fromX, fromY, toX, toY, 10_000);
        check("a path is found through the gap", !path.isEmpty());
        boolean throughGap = false;
        boolean onOpenCells = true;
        for (double[] point : path) {
            int column = (int) (point[0] / cell);
            int row = (int) (point[1] / cell);
            throughGap |= column == 6 && row == 7;
            onOpenCells &= column >= 0 && column < columns && row >= 0 && row < rows && open[row * columns + column];
        }
        check("the path goes through the gap", throughGap);
        check("every point of the path is on open ground", onOpenCells);
        if (!path.isEmpty()) {
            double[] last = path.get(path.size() - 1);
            check("the path ends at the goal's cell",
                    (int) (last[0] / cell) == 9 && (int) (last[1] / cell) == 1);
        }
        check("the two sides connect", finder.connects(fromX, fromY, toX, toY));
        check("the straight line through the wall is not clear", !finder.isClear(fromX, fromY, toX, toY));
        check("a straight line on one side is clear", finder.isClear(fromX, fromY, 2.5 * cell, 6.5 * cell));

        open[7 * columns + 6] = false;
        PathFinder sealed = PathFinder.ofGrid(columns, rows, open);
        boolean staysLeft = true;
        for (double[] point : sealed.find(fromX, fromY, toX, toY, 10_000)) {
            staysLeft &= (int) (point[0] / cell) < 6;
        }
        check("with the gap closed the path stops on the near side of the wall", staysLeft);
        check("the two sides no longer connect", !sealed.connects(fromX, fromY, toX, toY));
    }

    // ---- ItemGenerator: seeded rolls, affix counts by rarity ----
    private static void itemGenerator() {
        ItemBase base = null;
        for (ItemBase candidate : ItemBase.values()) {
            try {
                if (!ItemGenerator.isOrb(candidate)
                        && !ItemGenerator.rolls(candidate, Rarity.RARE, 20, 1, 1).get(0).getAffixes().isEmpty()) {
                    base = candidate;
                    break;
                }
            } catch (RuntimeException e) {
                // Not a base that rolls modifiers (a gem, a quest item): try the next.
            }
        }
        check("a base that rolls modifiers exists", base != null);
        if (base == null) {
            return;
        }
        List<Item> first = ItemGenerator.rolls(base, Rarity.RARE, 20, 20, 42);
        List<Item> again = ItemGenerator.rolls(base, Rarity.RARE, 20, 20, 42);
        boolean same = true;
        boolean rareCounts = true;
        for (int i = 0; i < first.size(); i++) {
            same &= ItemGenerator.describeModifiers(first.get(i)).equals(ItemGenerator.describeModifiers(again.get(i)));
            int affixes = first.get(i).getAffixes().size();
            rareCounts &= affixes >= 1 && affixes <= 6;
            rareCounts &= first.get(i).getRarity() == Rarity.RARE;
        }
        check("the same seed rolls the same 20 rare items (" + base + ")", same);
        check("a rare item has 1 to 6 modifiers", rareCounts);
        boolean magicCounts = true;
        for (Item item : ItemGenerator.rolls(base, Rarity.MAGIC, 20, 20, 5)) {
            magicCounts &= item.getAffixes().size() >= 1 && item.getAffixes().size() <= 2;
        }
        check("a magic item has 1 or 2 modifiers", magicCounts);
        boolean normalCounts = true;
        for (Item item : ItemGenerator.rolls(base, Rarity.NORMAL, 20, 5, 5)) {
            normalCounts &= item.getAffixes().isEmpty();
        }
        check("a normal item has none", normalCounts);
    }

    // ---- CharacterSave: what is written reads back the same ----
    private static void characterSave() {
        Player player = new Player(CharacterClass.MARAUDER, 100, 100);
        String text = CharacterSave.write(player, new Stash(), new QuestFlags(), new WaypointState());
        check("a save is written", text != null && !text.isEmpty());
        try {
            CharacterSave.Loaded loaded = CharacterSave.read(text);
            check("the class reads back", loaded.player().getCharacterClass() == CharacterClass.MARAUDER);
            equal("the level reads back", player.getLevel(), loaded.player().getLevel());
            check("what was read describes the same character",
                    CharacterSave.describe(loaded).equals(
                            CharacterSave.describe(player, new Stash(), new QuestFlags(), new WaypointState())));
            near("the checksum of the same text is the same", CharacterSave.checksumOf(text),
                    CharacterSave.checksumOf(text));
        } catch (CharacterSave.BadFile e) {
            check("the save reads back (" + e.getMessage() + ")", false);
        }
        boolean refused = false;
        try {
            CharacterSave.read("this is not a save file");
        } catch (CharacterSave.BadFile e) {
            refused = true;
        }
        check("a file that is not a save is refused", refused);
    }

    // ---- BossKill: a new copy of the Strand places no Hillock once a1q1-KilledHillock is set ----
    private static void bossKill() {
        QuestFlags flags = new QuestFlags();
        check("Hillock is placed before he died", !AreaInstance.isBossKilled("hillock", flags));
        flags.set(PlayerCombat.KILLED_HILLOCK);
        check("Hillock is not placed again after he died", AreaInstance.isBossKilled("hillock", flags));
        check("no flags given: the boss is placed", !AreaInstance.isBossKilled("hillock", null));
        check("a map with no boss", !AreaInstance.isBossKilled(null, flags));
        String save = CharacterSave.write(new Player(CharacterClass.MARAUDER, 100, 100), new Stash(), flags,
                new WaypointState());
        try {
            check("the kill is still known after saving and loading", AreaInstance.isBossKilled("hillock",
                    CharacterSave.read(save).instances().getQuestFlags()));
        } catch (CharacterSave.BadFile e) {
            check("the save reads back (" + e.getMessage() + ")", false);
        }
    }

    // ---- ExploredExits: each exit of a zone is known on its own (spec 125) ----
    // Lioneye's Watch has two exits (maps/lioneyes_watch.properties exits=1_1_1,1_1_2, as T:worldareas r4
    // 1_1_town's connections); an exit counts as explored once any one of its tiles is.
    private static void exploredExits() {
        Exile.world.ZoneMap map = Exile.world.ZoneMap.load("lioneyes_watch");
        List<Exile.world.ZoneMap.Exit> exits = map.getExits();
        equal("the town's exits", 2, exits.size());
        equal("the left exit's target", "1_1_1", exits.get(0).getTarget());
        equal("the right exit's target", "1_1_2", exits.get(1).getTarget());
        Exile.world.ZoneMap.Exit first = exits.get(0);
        Exile.world.ZoneMap.Exit second = exits.get(1);
        Exile.world.ExploredArea explored = new Exile.world.ExploredArea(map);
        equal("no exit explored at first", 0, explored.getExploredExits().size());
        // One tile of the second exit, at the very edge of the reveal circle (REVEAL_RADIUS tiles to its left).
        java.awt.Point tile = second.getTiles().get(0);
        int tileSize = map.getTileSize();
        int radius = Exile.world.ExploredArea.REVEAL_RADIUS;
        explored.revealAround((tile.x - radius + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
        check("one explored tile makes the exit explored", explored.getExploredTiles(second) >= 1
                && explored.getExploredExits().equals(List.of(second)));
        check("the far exit stays unexplored", explored.getExploredTiles(first) == 0);
        explored.revealAround(first.getCentreX(), first.getCentreY());
        check("both exits, in the map's order", explored.getExploredExits().equals(List.of(first, second)));
        check("the exit walked to has its tiles explored", explored.getExploredTiles(first) == first.getTiles().size());
    }

    // ---- the small harness ----
    private static void run(String name, Runnable tests) {
        group = name;
        try {
            tests.run();
        } catch (RuntimeException | Error e) {
            checks++;
            FAILURES.add(group + ": stopped by " + e);
        }
    }

    private static void check(String what, boolean ok) {
        checks++;
        if (!ok) {
            FAILURES.add(group + ": " + what);
        }
    }

    private static void equal(String what, long expected, long actual) {
        check(what + " (expected " + expected + ", got " + actual + ")", expected == actual);
    }

    private static void equal(String what, String expected, String actual) {
        check(what + " (expected " + expected + ", got " + actual + ")", expected.equals(actual));
    }

    private static void near(String what, double expected, double actual) {
        check(what + " (expected " + expected + ", got " + actual + ")", Math.abs(expected - actual) < 1e-6);
    }
}
