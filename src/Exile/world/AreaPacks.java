package Exile.world;

import Exile.actors.CoastCrab;
import Exile.actors.GravelEater;
import Exile.actors.Monster;
import Exile.actors.SandSpitter;
import Exile.actors.SavageCrab;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Which packs an area's instance is filled with (AreaInstance.spawnMonsters): the area's pack kinds
// (T:monsterpacks rows), one picked by weight for each pack spot.
public record AreaPacks(List<Pack> packs) {

    // One kind of monster a pack may hold: a kind line of monster_stats.txt and its weight
    // (T:monsterpackentries Weight).
    public record Entry(String kind, int weight) {
    }

    // The monster a pack may get on top of its members (T:monsterpacks BossMonster_MonsterVarietiesKeys):
    // its kind line, the chance in % it comes (BossMonsterSpawnChance) and how many (BossMonsterCount).
    public record Extra(String kind, int chance, int count) {
    }

    // One pack kind (a T:monsterpacks row):
    //   id:        its Id
    //   weight:    its spawn weight in this area (unknown_2, read as the weight: unverified)
    //   min, max:  MinCount, MaxCount (a rare-led pack gets its rare on top)
    //   entries:   the kinds its members are picked from, by weight
    //   extra:     its extra monster, or null
    public record Pack(String id, int weight, int min, int max, List<Entry> entries, Extra extra) {

        // A member's kind, by the entries' weights; no draw when there is one entry, so the Strand's and
        // the Drowned packs' draws stay as they were.
        public String pickKind(Random random) {
            if (entries.size() == 1) {
                return entries.get(0).kind();
            }
            int total = 0;
            for (Entry entry : entries) {
                total += entry.weight();
            }
            int pick = random.nextInt(total);
            for (Entry entry : entries) {
                pick -= entry.weight();
                if (pick < 0) {
                    return entry.kind();
                }
            }
            throw new IllegalStateException("No entry picked in " + id);
        }
    }

    // T:monsterpacks r1 Act1-SandspitterStrand (MinCount 1, MaxCount 3, unknown_2 [50]), 1_1_1 only.
    private static final Pack STRAND_SPITTERS = new Pack("Act1-SandspitterStrand", 50, 1, 3,
            List.of(new Entry(SandSpitter.KIND, 1)), null);
    // T:monsterpacks r0 Act1-ZombieDrownedStrand (1-3, [100]), 1_1_1 only.
    private static final Pack STRAND_DROWNED = new Pack("Act1-ZombieDrownedStrand", 100, 1, 3,
            List.of(new Entry(Monster.KIND, 1)), null);
    // T:monsterpacks r2 Act1-CoastCrabs (1_1_2 and 1_1_2a; 2-4, unknown_2 [100]: one value read as its
    // weight in both areas, unverified); entries T:monsterpackentries r4990-r4995; BossMonsterSpawnChance 80,
    // BossMonsterCount 1, BossMonster_MonsterVarietiesKeys r4621 CrabParasiteLargeCoast.
    private static final Pack COAST_CRABS = new Pack("Act1-CoastCrabs", 100, 2, 4, List.of(
            new Entry(SavageCrab.Size.SMALL.kind(), 50),   // r4990 CrabParasiteSmallCoast_
            new Entry(SavageCrab.Size.MEDIUM.kind(), 20),  // r4991 CrabParasiteMediumCoast
            new Entry(CoastCrab.Crab.KELP.kind(), 10),     // r4992 CrabKelpCoast
            new Entry(CoastCrab.Crab.SHORE.kind(), 10),    // r4993 CrabNimbleCoast
            new Entry(CoastCrab.Crab.COCONUT.kind(), 10),  // r4994 CrabCoconutCoast
            new Entry(CoastCrab.Crab.SPIDER.kind(), 10)),  // r4995 CrabSpiderCoast
            new Extra(SavageCrab.Size.LARGE.kind(), 80, 1));

    // The Coast and The Tidal Island's Drowned: T:monsterpacks r3 Act1-ZombieDrowned (3-4, unknown_2
    // [100, 50]: one weight per area, Coast 100, Tidal Island 50).
    private static Pack coastDrowned(int weight) {
        return new Pack("Act1-ZombieDrowned", weight, 3, 4, List.of(new Entry(Monster.COAST_KIND, 1)), null);
    }

    // T:monsterpacks r4 Act1-SandspitterEmerge (1_1_2 only; 3-4, unknown_2 [100]; no boss monster), its one
    // entry T:monsterpackentries r5000 (weight 100, SandSpitterEmergeStandard). Its members are placed hidden
    // in the sand (AreaInstance.spawnMember).
    private static final Pack COAST_GRAVEL_EATERS = new Pack("Act1-SandspitterEmerge", 100, 3, 4,
            List.of(new Entry(GravelEater.KIND, 100)), null);

    // The Strand lists its spitters first: a spot rolls nextInt(150) and below 50 is a spitter pack, the
    // roll the Strand had before this list, so its instances stay the same for the same seed. The Coast
    // keeps its crabs and Drowned first and adds its Gravel Eaters after them; its cannibals and the Tidal
    // Island's water elementals are not made yet.
    private static final Map<String, AreaPacks> BY_AREA = Map.of(
            "1_1_1", new AreaPacks(List.of(STRAND_SPITTERS, STRAND_DROWNED)),
            "1_1_2", new AreaPacks(List.of(COAST_CRABS, coastDrowned(100), COAST_GRAVEL_EATERS)),
            "1_1_2a", new AreaPacks(List.of(COAST_CRABS, coastDrowned(50))));
    // Any other area keeps the Strand's Drowned packs, without spitters.
    private static final AreaPacks OTHER = new AreaPacks(List.of(STRAND_DROWNED));

    public static AreaPacks of(String areaId) {
        return BY_AREA.getOrDefault(areaId, OTHER);
    }

    // The pack kind of one pack spot, by the packs' weights; no draw in an area with one pack kind.
    public Pack pick(Random random) {
        if (packs.size() == 1) {
            return packs.get(0);
        }
        int total = 0;
        for (Pack pack : packs) {
            total += pack.weight();
        }
        int pick = random.nextInt(total);
        for (Pack pack : packs) {
            pick -= pack.weight();
            if (pick < 0) {
                return pack;
            }
        }
        throw new IllegalStateException("No pack picked");
    }
}
