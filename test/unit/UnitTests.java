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
        run("CoastMap", UnitTests::coastMap);
        run("TidalIslandMap", UnitTests::tidalIslandMap);
        run("MeleeEffectTiming", UnitTests::meleeEffectTiming);
        run("ShieldChargeDome", UnitTests::shieldChargeDome);
        run("HalfLight", UnitTests::halfLight);
        run("CoastDrowned", UnitTests::coastDrowned);
        run("CoastCrabs", UnitTests::coastCrabs);
        run("SavageCrab", UnitTests::savageCrab);
        run("GravelEater", UnitTests::gravelEater);
        run("Cannibals", UnitTests::cannibals);
        run("StrandPacks", UnitTests::strandPacks);
        run("CoastPackKinds", UnitTests::coastPackKinds);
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

    // ---- CoastDrowned: the Drowned of The Coast (spec 131) ----
    // T:monstervarieties r1207 ZombieDrowned1 (life 108 %, damage 180 %, experience 90 %, 2400 ms), type Zombie
    // (r91: spread 30, accuracy 100, armour 0) on T:defaultmonsterstats level 2 (damage 5.56, life 26,
    // experience 20, accuracy 15); rarity bonuses from monster_mods.txt. Packs: T:monsterpacks r3 (3-4) and r0 (1-3).
    private static void coastDrowned() {
        String coast = Exile.actors.Monster.COAST_KIND;
        Exile.actors.MonsterStats.Kind kind = Exile.actors.MonsterStats.of(coast, 2, Rarity.NORMAL).kind();
        equal("variety", "ZombieDrowned1", kind.variety());
        equal("shown name", "Drowned", kind.shownName());
        equal("type", "Zombie", kind.type());
        near("damage percent", 180, kind.damagePercent());
        equal("Strand Drowned unchanged: variety", "ZombieDrownedStrand1",
                Exile.actors.MonsterStats.of(Exile.actors.Monster.KIND, 2, Rarity.NORMAL).kind().variety());
        double[] lives = {28, 70, 138};
        double[] experience = {18, 63, 153};
        double[] millis = {2400, 2000, 1804.5};
        int[] updates = {144, 120, 108};
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        for (int i = 0; i < rarities.length; i++) {
            Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(coast, 2, rarities[i]);
            String r = rarities[i].name();
            near(r + " life", lives[i], stats.maximumLife());
            near(r + " experience", experience[i], stats.experience());
            check(r + " attack ms " + stats.attackTimeMillis(), Math.abs(stats.attackTimeMillis() - millis[i]) <= 1);
            equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
            near(r + " accuracy", 15, stats.accuracy());
            near(r + " armour", 0, stats.armour());
        }
        Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(coast, 2, Rarity.NORMAL);
        near("base hit 5.56 x 1.80", 10.008, normal.baseHit());
        check("range 7.01-13.01", Math.abs(normal.minHit() - 7.0056) < 1e-9 && Math.abs(normal.maxHit() - 13.0104) < 1e-9);
        double strand = Exile.actors.MonsterStats.of(Exile.actors.Monster.KIND, 2, Rarity.NORMAL).baseHit();
        near("twice the Strand's hit", 2, normal.baseHit() / strand);
        near("level 3 life 31 x 1.08", 33, Exile.actors.MonsterStats.of(coast, 3, Rarity.NORMAL).maximumLife());
        // A Coast Drowned made with its kind: its numbers and every rolled hit inside 7.0-13.0.
        Exile.actors.Monster drowned = new Exile.actors.Monster(0, 0, 7, 2, coast);
        equal("monster's kind", coast, drowned.getKind().name());
        equal("monster's name", "Drowned", drowned.getName());
        near("monster's life", 28, drowned.getMaximumLife());
        for (int i = 0; i < 200; i++) {
            double hit = drowned.rollHit().physical();
            check("rolled hit " + hit + " in 7.0-13.0", hit >= 7.0 && hit <= 13.0);
        }
        equal("old constructor makes the Strand's", Exile.actors.Monster.KIND,
                new Exile.actors.Monster(0, 0, 7, 2).getKind().name());
        // The packs by area: see strandPacks and coastPackKinds.
    }

    // ---- StrandPacks: The Twilight Strand's instance is the same for the same seed (BACKLOG 335, spec 136) ----
    // T:monsterpacks r0 Act1-ZombieDrownedStrand (1-3, weight 100) and r1 Act1-SandspitterStrand (1-3, weight 50).
    // The literals are what new AreaInstance(area, 136).getPacks() gave on the build before spec 136.
    private static void strandPacks() {
        java.util.List<Exile.world.AreaPacks.Pack> kinds = Exile.world.AreaPacks.of("1_1_1").packs();
        equal("Strand: two pack kinds", 2, kinds.size());
        checkPack(kinds.get(0), "Act1-SandspitterStrand", 50, 1, 3, Exile.actors.SandSpitter.KIND);
        checkPack(kinds.get(1), "Act1-ZombieDrownedStrand", 100, 1, 3, Exile.actors.Monster.KIND);
        Exile.world.AreaDefinition area = Exile.world.AreaGraph.load("areas/act1.areas").get("1_1_1");
        List<Exile.actors.MonsterPack> packs = new AreaInstance(area, 136).getPacks();
        String[] kind = {"NORMAL", "NORMAL", "RARE_LED"};
        String[] monster = {"Sand Spitter", "Drowned", "Sand Spitter"};
        int[] size = {1, 1, 4};
        long[][] centre = {{9328, 2320}, {3664, 6320}, {9296, 4880}};
        for (int i = 0; i < 3; i++) {
            Exile.actors.MonsterPack pack = packs.get(i);
            equal("pack " + i + " kind", kind[i], pack.kind().name());
            equal("pack " + i + " monsterKind", monster[i], pack.monsterKind());
            equal("pack " + i + " planned size", size[i], pack.plannedSize());
            equal("pack " + i + " centre x", centre[i][0], Math.round(pack.centreX()));
            equal("pack " + i + " centre y", centre[i][1], Math.round(pack.centreY()));
            equal("pack " + i + " no extra", 0, pack.extras());
        }
    }

    // ---- CoastPackKinds: The Coast's and The Tidal Island's packs (spec 136) ----
    // T:monsterpacks r2 Act1-CoastCrabs (2-4, unknown_2 [100], BossMonsterSpawnChance 80, BossMonsterCount 1,
    // boss r4621 CrabParasiteLargeCoast), entries T:monsterpackentries r4990-r4995 (50 / 20 / 10 / 10 / 10 / 10);
    // r3 Act1-ZombieDrowned (3-4, unknown_2 [100, 50]: Coast 100, Tidal Island 50). Tags: T:monstervarieties
    // r4607 / r4614 / r4621 TagsKeys. Spec 140: r4 Act1-SandspitterEmerge (1_1_2 only, 3-4, unknown_2 [100], no boss
    // monster), its one entry T:monsterpackentries r5000 (weight 100, SandSpitterEmergeStandard: the Gravel Eater).
    private static void coastPackKinds() {
        String[] crabs = {"Savage Crab (small)", "Savage Crab (medium)", "Kelp Crab", "Shore Crab", "Coconut Crab",
                "Spider Crab"};
        int[] weights = {50, 20, 10, 10, 10, 10};
        String[] areas = {"1_1_2", "1_1_2a"};
        int[] drownedWeights = {100, 50};
        int[] kindCounts = {3, 2};
        for (int a = 0; a < areas.length; a++) {
            java.util.List<Exile.world.AreaPacks.Pack> kinds = Exile.world.AreaPacks.of(areas[a]).packs();
            equal(areas[a] + ": pack kinds", kindCounts[a], kinds.size());
            Exile.world.AreaPacks.Pack crabPack = kinds.get(0);
            checkPack(kinds.get(1), "Act1-ZombieDrowned", drownedWeights[a], 3, 4, Exile.actors.Monster.COAST_KIND);
            equal(areas[a] + " crab id", "Act1-CoastCrabs", crabPack.id());
            check(areas[a] + " crab weight 100, 2-4", crabPack.weight() == 100 && crabPack.min() == 2
                    && crabPack.max() == 4);
            equal(areas[a] + " crab entries", crabs.length, crabPack.entries().size());
            for (int i = 0; i < crabs.length; i++) {
                equal(areas[a] + " entry " + i, crabs[i], crabPack.entries().get(i).kind());
                equal(areas[a] + " entry " + i + " weight", weights[i], crabPack.entries().get(i).weight());
            }
            check(areas[a] + " extra: large Savage Crab, 80 %, 1", crabPack.extra() != null
                    && crabPack.extra().kind().equals("Savage Crab (large)") && crabPack.extra().chance() == 80
                    && crabPack.extra().count() == 1);
        }
        Exile.world.AreaPacks.Pack eaters = Exile.world.AreaPacks.of("1_1_2").packs().get(2);
        checkPack(eaters, "Act1-SandspitterEmerge", 100, 3, 4, Exile.actors.GravelEater.KIND);
        equal("Gravel Eater entry weight", 100, eaters.entries().get(0).weight());
        for (String other : new String[]{"1_1_2a", "1_1_1"}) {
            for (Exile.world.AreaPacks.Pack pack : Exile.world.AreaPacks.of(other).packs()) {
                check(other + " has no Act1-SandspitterEmerge", !pack.id().equals("Act1-SandspitterEmerge"));
            }
        }
        check("Gravel Eater entry builds a GravelEater", Exile.actors.PackMonsters.make(Exile.actors.GravelEater.KIND,
                0, 0, 140, 2) instanceof Exile.actors.GravelEater);
        // A built Coast instance (on the Strand's map: the Coast has none yet) keeps its Gravel Eaters hidden, apart
        // from the monsters, and every other member among the monsters.
        Exile.world.AreaDefinition coast = Exile.world.AreaGraph.load("areas/act1.areas").get("1_1_2")
                .withMap("twilight_strand");
        AreaInstance built = new AreaInstance(coast, 140);
        int eaterMembers = 0;
        int misplaced = 0;
        for (Exile.actors.MonsterPack pack : built.getPacks()) {
            for (Exile.actors.Monster member : pack.members()) {
                boolean eater = member instanceof Exile.actors.GravelEater;
                eaterMembers += eater ? 1 : 0;
                boolean hidden = built.getHiddenMonsters().contains(member);
                misplaced += hidden == eater && built.getMonsters().contains(member) != eater ? 0 : 1;
            }
        }
        check("built Coast instance has Gravel Eaters", eaterMembers > 0);
        equal("built Coast: hidden count = Gravel Eater members", eaterMembers, built.getHiddenMonsters().size());
        equal("built Coast: members in the wrong list", 0, misplaced);
        // Every entry and the extra build as their own class.
        for (String crab : crabs) {
            Exile.actors.Monster made = Exile.actors.PackMonsters.make(crab, 0, 0, 136, 2);
            equal(crab + " built kind", crab, made.getKind().name());
        }
        check("large Savage Crab is a SavageCrab", Exile.actors.PackMonsters.make("Savage Crab (large)", 0, 0, 136, 2)
                instanceof Exile.actors.SavageCrab large && large.getSize() == Exile.actors.SavageCrab.Size.LARGE);
        // Tags by kind key: 12 / 13 / 13; the Drowned kinds keep the "Drowned" line.
        int[] tagCounts = {12, 13, 13};
        for (Exile.actors.SavageCrab.Size size : Exile.actors.SavageCrab.Size.values()) {
            java.util.Set<String> tags = Exile.actors.MonsterModifiers.tagsFor(
                    new Exile.actors.SavageCrab(0, 0, 136, 2, size));
            equal(size + " tag count", tagCounts[size.ordinal()], tags.size());
            check(size + " tags equal its line", tags.equals(Exile.actors.MonsterModifiers.tagsOf(size.kind())));
        }
        java.util.Set<String> drowned = Exile.actors.MonsterModifiers.tagsOf(Exile.actors.Monster.KIND);
        check("Coast Drowned uses the Drowned line", drowned.equals(Exile.actors.MonsterModifiers.tagsFor(
                new Exile.actors.Monster(0, 0, 136, 2, Exile.actors.Monster.COAST_KIND))));
        check("Strand Drowned uses the Drowned line", drowned.size() == 9 && drowned.equals(
                Exile.actors.MonsterModifiers.tagsFor(new Exile.actors.Monster(0, 0, 136, 1))));
    }

    // A pack kind with one entry and no extra.
    private static void checkPack(Exile.world.AreaPacks.Pack pack, String id, int weight, int min, int max,
                                  String entry) {
        check(id + " (got " + pack + ")", pack.id().equals(id) && pack.weight() == weight && pack.min() == min
                && pack.max() == max && pack.entries().size() == 1 && pack.entries().get(0).kind().equals(entry)
                && pack.extra() == null);
    }

    // ---- CoastCrabs: the Kelp, Shore, Coconut and Spider Crabs of The Coast (specs 134, 135) ----
    // T:monstervarieties r6586 CrabKelpCoast (life 85 %, damage 60 %, experience 50 %, 1500 ms, movement 29, reach 8),
    // r6587 CrabNimbleCoast (78 %, 65 %, 50 %, 1500 ms, 29, 7), r6588 CrabCoconutCoast (90 %, 50 %, 50 %, 1500 ms,
    // 29, 8) and r6589 CrabSpiderCoast (83 %, 75 %, 50 %, 1500 ms, 26, 11), types r1575 / r1577 / r1572 / r1579
    // (spread 20, accuracy 100, armour 50, evasion 0), on T:defaultmonsterstats level 2 (damage 5.56, life 26,
    // experience 20, accuracy 15, armour 23); attack clips' contact at 600 / 433 / 500 / 466 ms of 1000 (rig.amd).
    private static void coastCrabs() {
        Exile.actors.CoastCrab.Crab[] crabs = Exile.actors.CoastCrab.Crab.values();
        String[] names = {"Kelp Crab", "Shore Crab", "Coconut Crab", "Spider Crab"};
        double[][] lives = {{22, 55, 108}, {20, 50, 99}, {23, 58, 115}, {22, 54, 106}};
        double[] baseHits = {3.336, 3.614, 2.78, 4.17};
        double[] movements = {29, 29, 29, 26};
        double[] reaches = {69.6, 60.9, 69.6, 95.7};
        double[] moments = {0.600, 0.433, 0.500, 0.466};
        String[] walkSheets = {"poe/kelpcrab/kelpcrab_walk", "poe/shorecrab/shorecrab_walk",
                "poe/coconutcrab/coconutcrab_walk", "poe/spidercrab/spidercrab_walk"};
        // The Spider Crab's tags (r6589): extra_small_height and slow_movement where the others have
        // extra_extra_small_height and medium_movement.
        boolean[] spiderTags = {false, false, false, true};
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        double[] experience = {10, 35, 85};
        int[] updates = {90, 75, 68};
        for (int c = 0; c < crabs.length; c++) {
            String name = names[c];
            equal(name + " kind", name, crabs[c].kind());
            for (int i = 0; i < rarities.length; i++) {
                Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(name, 2, rarities[i]);
                String r = name + " " + rarities[i].name();
                near(r + " life", lives[c][i], stats.maximumLife());
                near(r + " experience", experience[i], stats.experience());
                equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
                near(r + " accuracy", 15, stats.accuracy());
                near(r + " armour 23 x 50 %", 11.5, stats.armour());
                near(r + " evasion", 0, stats.evasion());
            }
            Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(name, 2, Rarity.NORMAL);
            near(name + " base hit", baseHits[c], normal.baseHit());
            near(name + " smallest hit", baseHits[c] * 0.8, normal.minHit());
            near(name + " largest hit", baseHits[c] * 1.2, normal.maxHit());
            Exile.actors.CoastCrab crab = new Exile.actors.CoastCrab(0, 0, 134, 2, crabs[c]);
            equal(name + " getName", name, crab.getName());
            equal(name + " kind key", name, crab.getKind().name());
            equal(name + " walk sheet", walkSheets[c], crabs[c].sheet(Exile.actors.Creature.State.WALK));
            near(name + " speed 7 x movement / 37", 7.0 * movements[c] / 37, crab.getSpeed());
            near(name + " attackReach", reaches[c], crab.getAttackReach());
            near(name + " hitReach", reaches[c] + 25, crab.getHitReach());
            near(name + " hitMoment", moments[c], crab.getHitMoment());
            near(name + " evasion", 0, crab.getEvasion());
            near(name + " armour", 11.5, crab.getArmour());
            java.util.Set<String> tags = Exile.actors.MonsterModifiers.tagsOf(name);
            check(name + " 12 tags with not_dex", tags.size() == 12 && tags.contains("not_dex")
                    && tags.contains("crustacean_beast"));
            check(name + " height and movement tags", spiderTags[c]
                    ? tags.contains("extra_small_height") && tags.contains("slow_movement")
                    : tags.contains("extra_extra_small_height") && tags.contains("medium_movement"));
            for (int i = 0; i < 200; i++) {
                double hit = crab.rollHit().physical();
                check(name + " rolled hit " + hit, hit >= baseHits[c] * 0.8 - 0.06 && hit <= baseHits[c] * 1.2 + 0.06);
            }
        }
        equal("Drowned unchanged", "ZombieDrownedStrand1",
                Exile.actors.MonsterStats.of(Exile.actors.Monster.KIND, 2, Rarity.NORMAL).kind().variety());
        near("Sand Spitter unchanged", 990,
                Exile.actors.MonsterStats.of(Exile.actors.SandSpitter.KIND, 2, Rarity.NORMAL).kind().attackTime());
    }

    // ---- GravelEater: the Coast's Sand Spitter hidden in the sand (spec 139) ----
    // T:monstervarieties r531 SandSpitterEmergeStandard (70 / 120 / 65 %, 990 ms, MaximumAttackDistance 50, Minimum 6),
    // type r37 SandSpitterEmergeCoast (spread 20, accuracy 100, armour 0, evasion 0), on T:defaultmonsterstats level 2;
    // the Strand spitter r508 (MaximumAttackDistance 30) unchanged. 8.7 px a unit (Player.PIXELS_PER_UNIT).
    private static void gravelEater() {
        String key = Exile.actors.GravelEater.KIND;
        Exile.actors.MonsterStats.Kind kind = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL).kind();
        equal("Gravel Eater variety", "SandSpitterEmergeStandard", kind.variety());
        equal("Gravel Eater type", "SandSpitterEmergeCoast", kind.type());
        near("Gravel Eater MaximumAttackDistance", 50, kind.attackDistance());
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        double[] lives = {18, 45, 89};
        double[] experience = {13, 46, 111};
        for (int i = 0; i < rarities.length; i++) {
            Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(key, 2, rarities[i]);
            near("Gravel Eater " + rarities[i] + " life", lives[i], stats.maximumLife());
            check("Gravel Eater " + rarities[i] + " experience " + stats.experience(),
                    Math.abs(stats.experience() - experience[i]) <= 1);
        }
        Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL);
        equal("Gravel Eater attack updates", 59, normal.attackTimeUpdates());
        near("Gravel Eater accuracy", 15, normal.accuracy());
        near("Gravel Eater armour", 0, normal.armour());
        near("Gravel Eater evasion", 0, normal.evasion());
        near("Gravel Eater base hit", 5.56 * 1.2, normal.baseHit());
        Exile.actors.GravelEater eater = new Exile.actors.GravelEater(0, 0, 139, 2);
        Exile.actors.SandSpitter strand = new Exile.actors.SandSpitter(0, 0, 139, 1);
        equal("Gravel Eater getName", "Gravel Eater", eater.getName());
        equal("Gravel Eater kind key", key, eater.getKind().name());
        near("Gravel Eater minimum distance", 52.2, eater.getMinDistance());
        near("Gravel Eater maximum distance", 435, eater.getMaxDistance());
        near("Gravel Eater shot range", 522, eater.getShotRange());
        near("Gravel Eater wake distance", 435, eater.getWakeDistance());
        near("Gravel Eater hitMoment", 0.3745 / 1.1, eater.getHitMoment());
        near("Gravel Eater evasion object", 0, eater.getEvasion());
        near("Gravel Eater walking speed", Exile.actors.Creature.WALK_SPEED, eater.getSpeed());
        near("Strand spitter minimum distance", 52.2, strand.getMinDistance());
        near("Strand spitter maximum distance", 261, strand.getMaxDistance());
        near("Strand spitter shot range", 313.2, strand.getShotRange());
        near("Strand spitter MAX_DISTANCE", 261, Exile.actors.SandSpitter.MAX_DISTANCE);
        near("Strand spitter SHOT_RANGE", 313.2, Exile.actors.SandSpitter.SHOT_RANGE);
        equal("Strand spitter getName", "Sand Spitter", strand.getName());
        check("PackMonsters makes a Gravel Eater", Exile.actors.PackMonsters.make(key, 0, 0, 1, 2)
                instanceof Exile.actors.GravelEater);
    }

    // ---- SavageCrab: the Savage Crab of The Coast in three sizes (spec 133) ----
    // T:monstervarieties r4607 / r4614 / r4621 (life 55 / 83 / 120 %, damage 70 / 158 / 216 %, experience 50 / 75 / 120 %,
    // 1005 ms, movement 25 / 34 / 47, reach 8 / 11 / 15), types r1560 / r1564 / r1568 (spread 20, accuracy 100, armour
    // 0 / 0 / 50, evasion 50 / 50 / 0), on T:defaultmonsterstats level 2 (damage 5.56, life 26, experience 20, evasion
    // 86, accuracy 15, armour 23); the rig's attack clip: contact at 366 of 1000 ms.
    private static void savageCrab() {
        Exile.actors.SavageCrab.Size[] sizes = Exile.actors.SavageCrab.Size.values();
        String[] keys = {"Savage Crab (small)", "Savage Crab (medium)", "Savage Crab (large)"};
        double[][] lives = {{14, 35, 70}, {22, 54, 106}, {31, 77, 153}};
        double[][] experience = {{10, 35, 85}, {15, 53, 128}, {24, 84, 204}};
        double[] baseHits = {5.56 * 0.70, 5.56 * 1.58, 5.56 * 2.16};
        double[] speeds = {7.0 * 25 / 37, 7.0 * 34 / 37, 7.0 * 47 / 37};
        double[] reaches = {69.6, 95.7, 130.5};
        double[] armours = {0, 0, 11.5};
        double[] evasions = {43, 43, 0};
        String[] walkSheets = {"poe/savagecrab/savagecrab_small_walk", "poe/savagecrab/savagecrab_medium_walk",
                "poe/savagecrab/savagecrab_large_walk"};
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        int[] updates = {60, 50, 45};
        for (int s = 0; s < sizes.length; s++) {
            String key = keys[s];
            equal(key + " kind", key, sizes[s].kind());
            for (int i = 0; i < rarities.length; i++) {
                Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(key, 2, rarities[i]);
                String r = key + " " + rarities[i].name();
                near(r + " life", lives[s][i], stats.maximumLife());
                check(r + " experience " + stats.experience(), Math.abs(stats.experience() - experience[s][i]) <= 1);
                equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
                near(r + " accuracy", 15, stats.accuracy());
                near(r + " armour", armours[s], stats.armour());
                near(r + " evasion", evasions[s], stats.evasion());
            }
            Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL);
            near(key + " base hit", baseHits[s], normal.baseHit());
            near(key + " smallest hit", baseHits[s] * 0.8, normal.minHit());
            near(key + " largest hit", baseHits[s] * 1.2, normal.maxHit());
            equal(key + " shown name", "Savage Crab", normal.kind().shownName());
            Exile.actors.SavageCrab crab = new Exile.actors.SavageCrab(0, 0, 133, 2, sizes[s]);
            equal(key + " getName", "Savage Crab", crab.getName());
            equal(key + " kind key", key, crab.getKind().name());
            equal(key + " walk sheet", walkSheets[s], sizes[s].sheet(Exile.actors.Creature.State.WALK));
            near(key + " speed", speeds[s], crab.getSpeed());
            near(key + " attackReach", reaches[s], crab.getAttackReach());
            near(key + " hitReach", reaches[s] + 25, crab.getHitReach());
            near(key + " hitMoment", 0.366, crab.getHitMoment());
            near(key + " evasion", evasions[s], crab.getEvasion());
            near(key + " armour", armours[s], crab.getArmour());
            for (int i = 0; i < 200; i++) {
                double hit = crab.rollHit().physical();
                check(key + " rolled hit " + hit, hit >= baseHits[s] * 0.8 - 0.06 && hit <= baseHits[s] * 1.2 + 0.06);
            }
        }
        equal("Drowned unchanged", "ZombieDrownedStrand1",
                Exile.actors.MonsterStats.of(Exile.actors.Monster.KIND, 2, Rarity.NORMAL).kind().variety());
        near("Drowned of the Coast unchanged", 180,
                Exile.actors.MonsterStats.of("Drowned of the Coast", 2, Rarity.NORMAL).kind().damagePercent());
    }

    // ---- Cannibals: the male and female Cannibals of The Coast (spec 144) ----
    // T:monstervarieties r2964 / r2924 (life, damage, experience 100 %, 1995 ms, movement 38, reach 12 / 6), types
    // r1174 / r1175 (spread 20, accuracy 100, armour 0, evasion 15), on T:defaultmonsterstats level 2 (damage 5.56,
    // life 26, experience 20, evasion 86, accuracy 15, armour 23); the rigs' attack1 clips: contact at 766 / 699 of
    // 1333 ms.
    private static void cannibals() {
        Exile.actors.Cannibal.Variety[] sexes = {Exile.actors.Cannibal.Variety.MALE,
                Exile.actors.Cannibal.Variety.FEMALE};
        String[] keys = {"Cannibal (male)", "Cannibal (female)"};
        double[] reaches = {104.4, 52.2};
        double[] moments = {766.0 / 1333, 699.0 / 1333};
        String[] art = {"poe/cannibal/cannibal_male_", "poe/cannibal/cannibal_female_"};
        String[][] tags = {
                {"bludgeoning_weapon", "fast_movement", "has_one_hand_mace", "has_one_handed_melee", "human", "humanoid",
                        "light_armour", "medium_height", "melee", "not_int", "not_str", "physical_affinity", "ranged",
                        "red_blood"},
                {"fast_movement", "has_dagger", "has_one_handed_melee", "human", "humanoid", "light_armour",
                        "medium_height", "melee", "not_int", "not_str", "physical_affinity", "ranged", "red_blood",
                        "slashing_weapon"}};
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        double[] lives = {26, 64, 127};
        double[] experience = {20, 70, 170};
        int[] updates = {120, 100, 90};
        for (int s = 0; s < sexes.length; s++) {
            String key = keys[s];
            equal(key + " kind", key, sexes[s].kind());
            equal(key + " tags", new java.util.TreeSet<>(java.util.List.of(tags[s])).toString(),
                    new java.util.TreeSet<>(Exile.actors.MonsterModifiers.tagsOf(key)).toString());
            for (int i = 0; i < rarities.length; i++) {
                Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(key, 2, rarities[i]);
                String r = key + " " + rarities[i].name();
                near(r + " life", lives[i], stats.maximumLife());
                near(r + " experience", experience[i], stats.experience());
                equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
                near(r + " accuracy", 15, stats.accuracy());
                near(r + " armour", 0, stats.armour());
                near(r + " evasion", 12.9, stats.evasion());
            }
            Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL);
            near(key + " base hit", 5.56, normal.baseHit());
            near(key + " smallest hit", 5.56 * 0.8, normal.minHit());
            near(key + " largest hit", 5.56 * 1.2, normal.maxHit());
            equal(key + " shown name", "Cannibal", normal.kind().shownName());
            Exile.actors.Cannibal cannibal = new Exile.actors.Cannibal(0, 0, 144, 2, sexes[s]);
            equal(key + " getName", "Cannibal", cannibal.getName());
            equal(key + " kind key", key, cannibal.getKind().name());
            equal(key + " walk sheet", art[s] + "walk", sexes[s].sheet(Exile.actors.Creature.State.WALK));
            equal(key + " attack sheet", art[s] + "attack", sexes[s].sheet(Exile.actors.Creature.State.ATTACK));
            near(key + " speed", 7.0 * 38 / 37, cannibal.getSpeed());
            near(key + " attackReach", reaches[s], cannibal.getAttackReach());
            near(key + " hitReach", reaches[s] + 25, cannibal.getHitReach());
            near(key + " hitMoment", moments[s], cannibal.getHitMoment());
            near(key + " evasion", 12.9, cannibal.getEvasion());
            near(key + " armour", 0, cannibal.getArmour());
            for (int i = 0; i < 200; i++) {
                double hit = cannibal.rollHit().physical();
                check(key + " rolled hit " + hit, hit >= 4.3 && hit <= 6.8);
            }
        }
        cannibalFireEater();
        cannibalRocks();
        cannibalFireThrowers();
        cannibalFireEaterBreath();
    }

    // ---- The Cannibal Fire-eater's fire breath (spec 153) ----
    // Reference F6: E(L) = (3.885209 + 0.360246 (L - 1)) x 1.4 x 1.037^(L - 1) (T:gameconstants r11, r12;
    // T:grantedeffectstatsets r2391), minimum / maximum = round(0.3 / 0.6 x E) (T:grantedeffectstatsetsperlevel r22186,
    // whose BaseResolvedValues at level 3 are [2, 4]); x DamageMultiplier 1.20 (T:monstervarieties r2992). The breath's
    // numbers: 520 x (1 - 0.75) px, T:projectiles r53 ProjectileSpeed 750, CastTime 330 ms, skill_repeat_count 2,
    // number_of_additional_projectiles 3, Cooldown 2000 ms.
    private static void cannibalFireEaterBreath() {
        near("breath distance", 130.0, Exile.actors.Cannibal.BREATH_DISTANCE);
        near("flame range", 156.0, Exile.actors.Cannibal.FLAME_RANGE);
        near("flame speed", 9.375, Exile.actors.Cannibal.FLAME_SPEED);
        equal("updates per cast", 20, Exile.actors.Cannibal.CAST_UPDATES);
        equal("volleys", 3, Exile.actors.Cannibal.VOLLEYS);
        equal("flames per volley", 4, Exile.actors.Cannibal.FLAMES_PER_VOLLEY);
        double[] offsets = {-10, -10.0 / 3, 10.0 / 3, 10};
        for (int i = 0; i < offsets.length; i++) {
            near("flame " + i + " offset", offsets[i], Exile.actors.Cannibal.flameOffsetDegrees(i));
        }
        equal("release update", 2, Exile.actors.Cannibal.RELEASE_UPDATE);
        equal("breath cooldown", 120, Exile.actors.Cannibal.BREATH_COOLDOWN);
        check("E(2) " + Exile.actors.Cannibal.breathEffectiveness(2) + " is 6.1636",
                Math.abs(6.1636 - Exile.actors.Cannibal.breathEffectiveness(2)) < 0.001);
        near("breath minimum level 2", 2, Exile.actors.Cannibal.breathMinimum(2));
        near("breath maximum level 2", 4, Exile.actors.Cannibal.breathMaximum(2));
        near("breath minimum level 3 (BaseResolvedValues)", 2, Exile.actors.Cannibal.breathMinimum(3));
        near("breath maximum level 3 (BaseResolvedValues)", 4, Exile.actors.Cannibal.breathMaximum(3));
        Exile.actors.Cannibal.Variety eater = Exile.actors.Cannibal.Variety.FIRE_EATER;
        check("Fire-eater breathes", eater.breathes());
        equal("Fire-eater breath sheet", "poe/cannibal/cannibal_fireeater_breath", eater.breathSheet());
        for (Exile.actors.Cannibal.Variety other : Exile.actors.Cannibal.Variety.values()) {
            if (other != eater) {
                check(other + " does not breathe", !other.breathes() && other.breathSheet() == null);
            }
        }
        Exile.actors.Cannibal cannibal = new Exile.actors.Cannibal(0, 0, 153, 2, eater);
        for (int i = 0; i < 100; i++) {
            Damage hit = cannibal.rollBreathHit();
            check("breath hit all fire " + hit, hit.physical() == 0 && hit.cold() == 0 && hit.lightning() == 0
                    && hit.chaos() == 0);
            check("breath hit " + hit.fire() + " within 2.4-4.8", hit.fire() >= 2.4 - 1e-9 && hit.fire() <= 4.8 + 1e-9);
        }
    }

    // ---- The Cannibals' thrown rock (spec 146) ----
    // T:grantedeffectstatsets r810 ScavengerThrow: physical_damage_+% -40, spell_maximum_action_distance_+% -30 (of the
    // 520 px notice range, the project's choice), base_projectile_speed_+% +50 on T:projectiles r13 Scavenger's
    // ProjectileSpeed 1000 at 13 px per update for the Fireball's 1040; the rigs' throw clips: contact at 433 / 466 of
    // 1166 ms. Every sheet of each variety (the five state sheets and the male's and female's throw) is in the
    // resources as a picture and its settings.
    private static void cannibalRocks() {
        near("throw distance", 364.0, Exile.actors.Cannibal.THROW_DISTANCE);
        near("rock speed", 18.75, Exile.actors.Cannibal.ROCK_SPEED);
        near("rock range", 436.8, Exile.actors.Cannibal.ROCK_RANGE);
        near("rock damage factor", 0.60, Exile.actors.Cannibal.ROCK_DAMAGE_FACTOR);
        Exile.actors.Cannibal.Variety male = Exile.actors.Cannibal.Variety.MALE;
        Exile.actors.Cannibal.Variety female = Exile.actors.Cannibal.Variety.FEMALE;
        Exile.actors.Cannibal.Variety eater = Exile.actors.Cannibal.Variety.FIRE_EATER;
        near("male throw moment", 433.0 / 1166, male.throwMoment());
        near("female throw moment", 466.0 / 1166, female.throwMoment());
        equal("male throw sheet", "poe/cannibal/cannibal_male_throw", male.throwSheet());
        equal("female throw sheet", "poe/cannibal/cannibal_female_throw", female.throwSheet());
        check("Fire-eater does not throw", !eater.throwsRocks() && eater.throwSheet() == null);
        // The Fire-eater's sixth is his breath (spec 153); the fire-throwers' throw sheet is counted since spec 152.
        int[] sheetCounts = {6, 6, 6, 6, 6};
        Exile.actors.Cannibal.Variety[] varieties = Exile.actors.Cannibal.Variety.values();
        for (int v = 0; v < varieties.length; v++) {
            String[] sheets = varieties[v].allSheets();
            equal(varieties[v] + " sheet count", sheetCounts[v], sheets.length);
            for (String sheet : sheets) {
                check(sheet + ".properties found", Exile.GameFiles.exists(sheet + ".properties"));
                check(sheet + ".png found", Exile.GameFiles.exists(sheet + ".png"));
            }
        }
        for (Exile.actors.Cannibal.Variety sex : new Exile.actors.Cannibal.Variety[]{male, female}) {
            Exile.actors.Cannibal cannibal = new Exile.actors.Cannibal(0, 0, 146, 2, sex);
            for (int i = 0; i < 200; i++) {
                double hit = cannibal.rollThrowHit().physical();
                check(sex + " rock hit " + hit, hit >= 2.6 && hit <= 4.1);
                check(sex + " rock hit kept to a tenth " + hit, Math.abs(hit * 10 - Math.round(hit * 10)) < 1e-9);
            }
        }
    }

    // ---- The Cannibal Fire-eater of The Coast (spec 145) ----
    // T:monstervarieties r2992 (life 144 %, damage 120 %, experience 120 %, 1995 ms, movement 44, reach 12), type
    // r1183 (spread 20, accuracy 100, armour 0, evasion 15), on T:defaultmonsterstats level 2; the male rig's
    // attack_torch_01: contact at 766 of 1333 ms.
    private static void cannibalFireEater() {
        String key = "Cannibal Fire-eater";
        Exile.actors.Cannibal.Variety variety = Exile.actors.Cannibal.Variety.FIRE_EATER;
        equal("Fire-eater kind", key, variety.kind());
        equal("Fire-eater tags", "[bludgeoning_weapon, caster, fast_movement, fire_affinity, has_one_hand_mace, "
                        + "has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, "
                        + "physical_affinity, red_blood]",
                new java.util.TreeSet<>(Exile.actors.MonsterModifiers.tagsOf(key)).toString());
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        double[] lives = {37, 93, 183};
        double[] experience = {24, 84, 204};
        int[] updates = {120, 100, 90};
        for (int i = 0; i < rarities.length; i++) {
            Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(key, 2, rarities[i]);
            String r = key + " " + rarities[i].name();
            near(r + " life", lives[i], stats.maximumLife());
            near(r + " experience", experience[i], stats.experience());
            equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
            near(r + " accuracy", 15, stats.accuracy());
            near(r + " armour", 0, stats.armour());
            near(r + " evasion", 12.9, stats.evasion());
        }
        Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL);
        near("Fire-eater base hit", 5.56 * 1.2, normal.baseHit());
        near("Fire-eater smallest hit", 5.56 * 1.2 * 0.8, normal.minHit());
        near("Fire-eater largest hit", 5.56 * 1.2 * 1.2, normal.maxHit());
        equal("Fire-eater shown name", key, normal.kind().shownName());
        Exile.actors.Cannibal eater = new Exile.actors.Cannibal(0, 0, 145, 2, variety);
        equal("Fire-eater getName", key, eater.getName());
        equal("Fire-eater kind key", key, eater.getKind().name());
        equal("Fire-eater walk sheet", "poe/cannibal/cannibal_fireeater_walk",
                variety.sheet(Exile.actors.Creature.State.WALK));
        equal("Fire-eater attack sheet", "poe/cannibal/cannibal_fireeater_attack",
                variety.sheet(Exile.actors.Creature.State.ATTACK));
        near("Fire-eater speed", 7.0 * 44 / 37, eater.getSpeed());
        near("Fire-eater attackReach", 104.4, eater.getAttackReach());
        near("Fire-eater hitReach", 129.4, eater.getHitReach());
        near("Fire-eater hitMoment", 766.0 / 1333, eater.getHitMoment());
        near("Fire-eater evasion", 12.9, eater.getEvasion());
        near("Fire-eater armour", 0, eater.getArmour());
        for (int i = 0; i < 200; i++) {
            double hit = eater.rollHit().physical();
            check("Fire-eater rolled hit " + hit, hit >= 5.2 && hit <= 8.1);
        }
    }

    // ---- The fire-throwing Cannibals of The Coast as monsters (spec 151) ----
    // T:monstervarieties r2967 / r2931 (life, damage, experience 100 %, 1995 ms, movement 38, reach 12 / 6), types
    // r1174 / r1175 (spread 20, accuracy 100, armour 0, evasion 15), on T:defaultmonsterstats level 2; the rigs'
    // attack_torch_01: contact at 766 / 699 of 1333 ms. No ScavengerThrow.
    private static void cannibalFireThrowers() {
        Exile.actors.Cannibal.Variety[] varieties = {Exile.actors.Cannibal.Variety.FIRE_THROWER_MALE,
                Exile.actors.Cannibal.Variety.FIRE_THROWER_FEMALE};
        String[] keys = {"Cannibal fire-thrower (male)", "Cannibal fire-thrower (female)"};
        String[] arts = {"firethrower_male", "firethrower_female"};
        String[] tags = {"[bludgeoning_weapon, cannot_be_monolith, fast_movement, fire_affinity, has_one_hand_mace, "
                + "has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, "
                + "physical_affinity, ranged, red_blood]",
                "[cannot_be_monolith, fast_movement, fire_affinity, has_dagger, has_one_handed_melee, human, humanoid, "
                + "light_armour, medium_height, melee, not_int, not_str, physical_affinity, ranged, red_blood, "
                + "slashing_weapon]"};
        double[] reach = {104.4, 52.2};
        double[] moment = {766.0 / 1333, 699.0 / 1333};
        Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
        double[] lives = {26, 64, 127};
        double[] experience = {20, 70, 170};
        int[] updates = {120, 100, 90};
        for (int v = 0; v < varieties.length; v++) {
            String key = keys[v];
            Exile.actors.Cannibal.Variety variety = varieties[v];
            equal(key + " kind", key, variety.kind());
            equal(key + " tags", tags[v],
                    new java.util.TreeSet<>(Exile.actors.MonsterModifiers.tagsOf(key)).toString());
            for (int i = 0; i < rarities.length; i++) {
                Exile.actors.MonsterStats stats = Exile.actors.MonsterStats.of(key, 2, rarities[i]);
                String r = key + " " + rarities[i].name();
                near(r + " life", lives[i], stats.maximumLife());
                near(r + " experience", experience[i], stats.experience());
                equal(r + " attack updates", updates[i], stats.attackTimeUpdates());
                near(r + " accuracy", 15, stats.accuracy());
                near(r + " armour", 0, stats.armour());
                near(r + " evasion", 12.9, stats.evasion());
            }
            Exile.actors.MonsterStats normal = Exile.actors.MonsterStats.of(key, 2, Rarity.NORMAL);
            near(key + " base hit", 5.56, normal.baseHit());
            near(key + " smallest hit", 5.56 * 0.8, normal.minHit());
            near(key + " largest hit", 5.56 * 1.2, normal.maxHit());
            equal(key + " shown name", "Cannibal", normal.kind().shownName());
            Exile.actors.Cannibal made = new Exile.actors.Cannibal(0, 0, 151, 2, variety);
            equal(key + " getName", "Cannibal", made.getName());
            equal(key + " walk sheet", "poe/cannibal/cannibal_" + arts[v] + "_walk",
                    variety.sheet(Exile.actors.Creature.State.WALK));
            equal(key + " attack sheet", "poe/cannibal/cannibal_" + arts[v] + "_attack",
                    variety.sheet(Exile.actors.Creature.State.ATTACK));
            check(key + " does not throw rocks", !variety.throwsRocks());
            check(key + " throws fire (spec 152)", variety.throwsFire());
            near(key + " speed", 7.0 * 38 / 37, made.getSpeed());
            near(key + " attackReach", reach[v], made.getAttackReach());
            near(key + " hitReach", reach[v] + 25, made.getHitReach());
            near(key + " hitMoment", moment[v], made.getHitMoment());
            near(key + " evasion", 12.9, made.getEvasion());
            near(key + " armour", 0, made.getArmour());
            for (int i = 0; i < 200; i++) {
                double hit = made.rollHit().physical();
                check(key + " rolled hit " + hit, hit >= 4.3 && hit <= 6.8);
            }
        }
        cannibalFireThrow();
    }

    // ---- The fire-throwers' burning wood (spec 152) ----
    // T:grantedeffectstatsets r2287 ScavengerThrowFire: main_hand_base_maximum_attack_distance 70 and
    // projectile_minimum_range 15 units (8.7 px a unit), skill_physical_damage_%_to_convert_to_fire 75; T:projectiles
    // r568 ProjectileSpeed 500 at 13 px per update for the Fireball's 1040; the rigs' throw_torch: contact at 566 / 599
    // of 1166 ms. A normal level 2 fire-thrower's hit: the melee roll 4.4-6.7 kept to a tenth, 75 % of it fire.
    private static void cannibalFireThrow() {
        near("fire throw distance", 609.0, Exile.actors.Cannibal.FIRE_THROW_DISTANCE);
        near("fire minimum range", 130.5, Exile.actors.Cannibal.FIRE_MINIMUM_RANGE);
        near("fire wood speed", 6.25, Exile.actors.Cannibal.FIRE_WOOD_SPEED);
        near("fire impact radius", 87.0, Exile.actors.Cannibal.FIRE_IMPACT_RADIUS);
        near("fire share", 0.75, Exile.actors.Cannibal.FIRE_SHARE);
        near("wood lift at the start", 55, Exile.effects.FireMortars.liftAt(0));
        near("wood lift at the middle", 147.5, Exile.effects.FireMortars.liftAt(0.5));
        near("wood lift at the end", 0, Exile.effects.FireMortars.liftAt(1));
        Exile.actors.Cannibal.Variety[] varieties = {Exile.actors.Cannibal.Variety.FIRE_THROWER_MALE,
                Exile.actors.Cannibal.Variety.FIRE_THROWER_FEMALE};
        double[] moments = {566.0 / 1166, 599.0 / 1166};
        String[] sheets = {"poe/cannibal/cannibal_firethrower_male_throw", "poe/cannibal/cannibal_firethrower_female_throw"};
        for (int v = 0; v < varieties.length; v++) {
            Exile.actors.Cannibal.Variety variety = varieties[v];
            near(variety + " fire throw moment", moments[v], variety.throwMoment());
            equal(variety + " fire throw sheet", sheets[v], variety.throwSheet());
            Exile.actors.Cannibal made = new Exile.actors.Cannibal(0, 0, 152, 2, variety);
            for (int i = 0; i < 200; i++) {
                Exile.combat.Damage hit = made.rollFireThrowHit();
                double total = hit.total();
                check(variety + " fire throw hit " + total, total >= 4.3 && total <= 6.8);
                near(variety + " fire part of " + total, 0.75 * total, hit.fire());
                near(variety + " physical part of " + total, 0.25 * total, hit.physical());
                check(variety + " fire throw hit kept to a tenth " + total,
                        Math.abs(total * 10 - Math.round(total * 10)) < 1e-9);
            }
        }
        for (Exile.actors.Cannibal.Variety plain : new Exile.actors.Cannibal.Variety[]{Exile.actors.Cannibal.Variety.MALE,
                Exile.actors.Cannibal.Variety.FEMALE, Exile.actors.Cannibal.Variety.FIRE_EATER}) {
            check(plain + " does not throw fire", !plain.throwsFire());
        }
    }

    // ---- HalfLight: added light laid at half resolution (Canvas.beginHalfLight, spec 127 AC8) ----
    // The same soft added picture drawn straight and through the half layer adds about the same light at the same
    // place; another blend inside is drawn as usual; the layer is left clean for the next use.
    private static void halfLight() {
        java.awt.image.BufferedImage blob = new java.awt.image.BufferedImage(60, 60,
                java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < 60; y++) {
            for (int x = 0; x < 60; x++) {
                double r = Math.hypot(x - 29.5, y - 29.5) / 30;
                int a = (int) Math.round(255 * Math.max(0, 1 - r));
                blob.setRGB(x, y, (a << 24) | (200 << 16) | (60 << 8) | 40);
            }
        }
        java.awt.Rectangle whole = new java.awt.Rectangle(0, 0, 60, 60);
        java.awt.geom.AffineTransform place = new java.awt.geom.AffineTransform();
        place.translate(110, 70);
        place.rotate(0.3);
        place.scale(1.5, 0.8);
        place.translate(-30, -30);
        Engine.ParticleBlend add = new Engine.ParticleBlend(Engine.ParticleBlend.Mode.ADD, 0.8, 1.35);
        Engine.ParticleBlend over = new Engine.ParticleBlend(Engine.ParticleBlend.Mode.BLEND, 0.5, 1);
        java.awt.image.BufferedImage straight = greyScreen();
        Engine.Canvas a = new Engine.Canvas(straight.createGraphics(), straight);
        a.drawBlended(blob, whole, place, add, add);
        java.awt.image.BufferedImage[] halves = {greyScreen(), greyScreen()};
        for (java.awt.image.BufferedImage half : halves) {
            Engine.Canvas b = new Engine.Canvas(half.createGraphics(), half);
            b.beginHalfLight();
            b.drawBlended(blob, whole, place, add, add);
            b.endHalfLight();
        }
        double[] s = addedRed(straight);
        double[] h = addedRed(halves[0]);
        check("the half layer adds the same light within 5 % (" + s[0] + " / " + h[0] + ")",
                s[0] > 0 && Math.abs(h[0] - s[0]) <= 0.05 * s[0]);
        check("at the same place within 1 px", Math.hypot(h[1] - s[1], h[2] - s[2]) <= 1);
        check("the half layer is clean after use (a second use draws the same)",
                java.util.Arrays.equals(pixelsOf(halves[0]), pixelsOf(halves[1])));
        java.awt.image.BufferedImage plain = greyScreen();
        new Engine.Canvas(plain.createGraphics(), plain).drawBlended(blob, whole, place, over, over);
        java.awt.image.BufferedImage inside = greyScreen();
        Engine.Canvas c = new Engine.Canvas(inside.createGraphics(), inside);
        c.beginHalfLight();
        c.drawBlended(blob, whole, place, over, over);
        c.endHalfLight();
        check("another blend inside is drawn as usual", java.util.Arrays.equals(pixelsOf(plain), pixelsOf(inside)));
    }

    private static java.awt.image.BufferedImage greyScreen() {
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(240, 160,
                java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.util.Arrays.fill(pixelsOf(screen), 0x1E1E1E);
        return screen;
    }

    private static int[] pixelsOf(java.awt.image.BufferedImage image) {
        return ((java.awt.image.DataBufferInt) image.getRaster().getDataBuffer()).getData();
    }

    // The red added over the grey (30): the sum, and its centre (x, y).
    private static double[] addedRed(java.awt.image.BufferedImage screen) {
        double sum = 0;
        double sx = 0;
        double sy = 0;
        for (int y = 0; y < screen.getHeight(); y++) {
            for (int x = 0; x < screen.getWidth(); x++) {
                int red = ((screen.getRGB(x, y) >> 16) & 255) - 30;
                sum += red;
                sx += red * (x + 0.5);
                sy += red * (y + 0.5);
            }
        }
        return new double[]{sum, sum > 0 ? sx / sum : 0, sum > 0 ? sy / sum : 0};
    }

    // ---- ShieldChargeDome: Shield Charge's dome and end burst against real footage (spec 127) ----
    // The five shockwave.mat mesh emitters on shieldbarrier.fmt are drawn, standing, stretched from their front,
    // riding with the feet, on the rig's bone aux_midcircle (90 units ahead, 100 up: shieldbarrier.ast, aux_mid
    // (-2, -90, -106.5) + aux_midcircle (0, 0, 6.5)); they are cut when the dash stops (DASH_MESH_FADE_SECONDS 0); the end part lives END_LIFE_SCALE (0.6) of the file's lifetimes (impact_dust.pet #2: 1 s ->
    // 0.6 s); the streaks are drawn at 3 times their size.
    // (The art's pictures need a screen; here the rules are played on the file's own blocks with a plain painter.)
    private static void shieldChargeDome() {
        String folder = Exile.effects.ShieldChargeArt.FOLDER;
        Exile.effects.ParticleFile file = Exile.effects.ParticleFile.load(Exile.effects.ShieldChargeArt.PARTICLE_FILE);
        Exile.effects.ParticleFile.Emitter dome = null;
        Exile.effects.ParticleFile.Emitter dust = null;
        for (Exile.effects.ParticleFile.Emitter block : file.getBlocks()) {
            dome = block.label().equals("shield_charge.pet #0") ? block : dome;
            dust = block.label().equals("impact_dust.pet #2") ? block : dust;
        }
        check("the file holds the dome and the dust", dome != null && dust != null);
        if (dome == null || dust == null) {
            return;
        }
        near("the streaks' display scale", 3,
                Exile.effects.ShieldChargeArt.domeScale("shield_charge_start.pet #1"));
        near("a dome's display scale", 1, Exile.effects.ShieldChargeArt.domeScale("shield_charge.pet #0"));
        near("the dash's meshes cut when it ends", 0, Exile.effects.ShieldChargeArt.DASH_MESH_FADE_SECONDS);
        near("the end's time scale", 0.6, Exile.effects.ShieldChargeArt.END_LIFE_SCALE);
        Exile.effects.EffectRig rig = new Exile.effects.EffectRig(folder, "shield_charge.ao");
        double[] bone = rig.point("aux_midcircle", 0);
        check("aux_midcircle 90 units ahead", Math.abs(bone[1] + 90) < 1e-3);
        check("aux_midcircle 100 units up", Math.abs(bone[2] + 100) < 1e-3);
        // A plain painter: a 9 x 9 lit square, its origin in the middle.
        Exile.effects.ParticlePlayer.MeshPainter square = new Exile.effects.ParticlePlayer.MeshPainter() {
            @Override
            public java.awt.image.BufferedImage paint(double share, double pxPerUnit, double[] origin) {
                java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(9, 9,
                        java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 9; y++) {
                    for (int x = 0; x < 9; x++) {
                        picture.setRGB(x, y, 0xFFFF4020);
                    }
                }
                origin[0] = 4.5;
                origin[1] = 4.5;
                return picture;
            }

            @Override
            public double gain() {
                return 1;
            }

            @Override
            public boolean onGround() {
                return false;
            }
        };
        Exile.effects.ParticlePlayer player = new Exile.effects.ParticlePlayer(folder);
        Exile.effects.ParticlePlayer.Phase phase = player.newPhase();
        Exile.effects.ParticlePlayer.Source source = phase.addMesh(dome, "dash", 1,
                Exile.effects.ParticlePlayer.PX_PER_WORLD_UNIT, square, true);
        check("the dome's mesh source made", source != null);
        if (source == null) {
            return;
        }
        source.setFadeOnStop(Exile.effects.ShieldChargeArt.DASH_MESH_FADE_SECONDS);
        // Played 30 updates, moved, then stopped: its particles ride with the head, and are gone on the first update
        // after the stop though their lifetime is 1 s.
        Exile.effects.ParticlePlayer.Play play = phase.play(0, 0, 0, 127);
        for (int i = 0; i < 30; i++) {
            play.update();
        }
        int born = play.countParticles(source);
        check("the dome emits during the dash", born > 0);
        double firstX = play.positions().get(0)[0];
        play.moveTo(50, 0);
        near("the dome rides with the feet", firstX + 50, play.positions().get(0)[0]);
        play.stop();
        play.update();
        equal("cut on the first update after the stop", 0, play.countParticles(source));
        // A fade of 0.1 s (6 updates) instead: still there 5 updates after the stop, gone at 6.
        source.setFadeOnStop(0.1);
        Exile.effects.ParticlePlayer.Play fading = phase.play(0, 0, 0, 127);
        for (int i = 0; i < 30; i++) {
            fading.update();
        }
        fading.stop();
        int[] left = new int[7];
        for (int i = 1; i <= 6; i++) {
            fading.update();
            left[i] = fading.countParticles(source);
        }
        check("still fading 5 updates after the stop", left[5] > 0);
        equal("gone 6 updates after the stop", 0, left[6]);
        // The end's time scale: a 1 s lifetime lives 0.6 s, its variance scaled too.
        Exile.effects.ParticlePlayer.Phase end = player.newPhase();
        Exile.effects.ParticlePlayer.Source scaled = end.addMesh(dust, "end", 1,
                Exile.effects.ParticlePlayer.PX_PER_WORLD_UNIT, square, false);
        check("the dust's source made", scaled != null);
        if (scaled != null) {
            double variance = scaled.getLifetimeVariance();
            scaled.setLifeScale(Exile.effects.ShieldChargeArt.END_LIFE_SCALE);
            near("impact_dust.pet #2 lives 0.6 of its 1 s", 0.6, scaled.getLifetime());
            near("its variance scaled too", variance * 0.6, scaled.getLifetimeVariance());
        }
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

    // ---- CoastMap: The Coast's own map (spec 148) ----
    // T:worldareas r6 1_1_2 (level 2, waypoint, Connections 1_1_town, 1_1_3, 1_1_2a) plays on maps/the_coast; its exits
    // from left to right lead to those three areas; each arrival point is walkable, off the exit tiles and within
    // 250 px of its exit's centre (the town's new entrance.1_1_2 too); the waypoint stands on walkable ground; the
    // music line is T:music r6 Act1_SandBeach.
    private static void coastMap() {
        Exile.world.AreaGraph act1 = Exile.world.AreaGraph.load("areas/act1.areas");
        Exile.world.AreaDefinition coast = act1.get("1_1_2");
        check("The Coast has its map", coast.hasMap());
        equal("its map", "the_coast", coast.getMapName());
        equal("its level", 2, coast.getLevel());
        Exile.world.ZoneMap map = Exile.world.ZoneMap.load("the_coast");
        String[] targets = {"1_1_town", "1_1_3", "1_1_2a"};
        equal("three exits", 3, map.getExits().size());
        for (int i = 0; i < targets.length; i++) {
            Exile.world.ZoneMap.Exit exit = map.getExits().get(i);
            equal("exit " + i + " target", targets[i], exit.getTarget());
            check("exit to " + targets[i] + " unlocked", exit.getLock() == null);
            arrivalNear(map, targets[i], exit);
        }
        check("The Mud Flats has no map yet", !act1.get("1_1_3").hasMap());
        String[] waypoint = map.getSettings().getProperty("waypoint").split(",");
        check("the waypoint on walkable ground", map.isWalkable(Double.parseDouble(waypoint[0]),
                Double.parseDouble(waypoint[1])));
        Exile.world.ZoneMap town = Exile.world.ZoneMap.load("lioneyes_watch");
        for (Exile.world.ZoneMap.Exit exit : town.getExits()) {
            if ("1_1_2".equals(exit.getTarget())) {
                arrivalNear(town, "1_1_2", exit);
            }
        }
        Exile.audio.MusicTable.Line line = Exile.audio.MusicTable.load().lineFor("1_1_2");
        check("The Coast's music line", line != null && line.trackId().equals("Act1_SandBeach"));
    }

    // ---- TidalIslandMap: The Tidal Island's own map (spec 154) ----
    // T:worldareas r7 1_1_2a (level 3, no waypoint, Connections 1_1_2 only) plays on maps/tidal_island; its one
    // exit leads to The Coast, unlocked, with the arrival from it walkable, off the exit tiles and within 250 px of
    // its centre; the exit's centre lies within 6 tiles of the overlay's door (995, 244) through the map's formula
    // (column (x - 760) / 4, row (y - 110) / 2.832); no waypoint= line; the music line is T:music r7
    // Act1_TidalIsland; The Coast's arrival from the island is unchanged (441, 206).
    private static void tidalIslandMap() {
        Exile.world.AreaGraph act1 = Exile.world.AreaGraph.load("areas/act1.areas");
        Exile.world.AreaDefinition island = act1.get("1_1_2a");
        check("The Tidal Island has its map", island.hasMap());
        equal("its map", "tidal_island", island.getMapName());
        equal("its level", 3, island.getLevel());
        Exile.world.ZoneMap map = Exile.world.ZoneMap.load("tidal_island");
        equal("one exit", 1, map.getExits().size());
        Exile.world.ZoneMap.Exit exit = map.getExits().get(0);
        equal("the exit's target", "1_1_2", exit.getTarget());
        check("the exit unlocked", exit.getLock() == null);
        arrivalNear(map, "1_1_2", exit);
        double doorColumn = (995 - 760) / 4.0;
        double doorRow = (244 - 110) / (32 / 11.3);
        double off = Math.hypot(exit.getCentreX() / map.getTileSize() - doorColumn,
                exit.getCentreY() / map.getTileSize() - doorRow);
        check("the exit's centre within 6 tiles of the overlay's door (" + Math.round(off * 10) / 10.0 + ")", off <= 6);
        check("no waypoint", map.getSettings().getProperty("waypoint") == null);
        Exile.audio.MusicTable.Line line = Exile.audio.MusicTable.load().lineFor("1_1_2a");
        check("The Tidal Island's music line", line != null && line.trackId().equals("Act1_TidalIsland"));
        equal("its map names the same track", "Act1_TidalIsland", map.getSettings().getProperty("music"));
        equal("The Coast's arrival from the island", "441,206",
                Exile.world.ZoneMap.load("the_coast").getSettings().getProperty("entrance.1_1_2a"));
    }

    private static void arrivalNear(Exile.world.ZoneMap map, String from, Exile.world.ZoneMap.Exit exit) {
        check(map.getName() + " has an entrance from " + from, map.hasEntranceFrom(from));
        double[] arrival = map.entranceFrom(from);
        check(map.getName() + " arrival from " + from + " walkable, not an exit tile", map.isWalkable(arrival[0], arrival[1])
                && !map.isExit(arrival[0], arrival[1]));
        check(map.getName() + " arrival from " + from + " within 250 px of the exit's centre",
                Math.hypot(arrival[0] - exit.getCentreX(), arrival[1] - exit.getCentreY()) <= 250);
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
