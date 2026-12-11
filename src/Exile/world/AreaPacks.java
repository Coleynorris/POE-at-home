package Exile.world;

import Exile.actors.Monster;
import java.util.Map;

// Which packs an area's instance is filled with (AreaInstance.spawnMonsters): the kind of Drowned,
// how many to a pack, and the share of Sand Spitter packs.
//   drownedKind:   the kind line of monster_stats.txt its Drowned are made of
//   min, max:      MonsterPacks MinCount, MaxCount of its Drowned pack (a rare-led pack gets its rare on top)
//   drownedWeight, spitterWeight: the packs' spawn weights (MonsterPacks unknown_2, read as the weight:
//                  unverified); spitterWeight 0: no Sand Spitter pack, and no roll for one
public record AreaPacks(String drownedKind, int min, int max, int drownedWeight, int spitterWeight) {

    // The Twilight Strand: MonsterPacks r0 Act1-ZombieDrownedStrand (MinCount 1, MaxCount 3, weight 100)
    // and r1 Act1-SandspitterStrand (weight 50), WorldAreasKeys 1_1_1 only.
    private static final AreaPacks STRAND = new AreaPacks(Monster.KIND, 1, 3, 100, 50);
    // The Coast and The Tidal Island: MonsterPacks r3 Act1-ZombieDrowned (WorldAreasKeys 1_1_2, 1_1_2a,
    // MinCount 3, MaxCount 4, unknown_2 [100, 50]: one weight per area). Their other packs are not made yet.
    private static final Map<String, AreaPacks> BY_AREA = Map.of(
            "1_1_1", STRAND,
            "1_1_2", new AreaPacks(Monster.COAST_KIND, 3, 4, 100, 0),
            "1_1_2a", new AreaPacks(Monster.COAST_KIND, 3, 4, 50, 0));
    // Any other area keeps the Strand's Drowned packs, without spitters.
    private static final AreaPacks OTHER = new AreaPacks(Monster.KIND, 1, 3, 100, 0);

    public static AreaPacks of(String areaId) {
        return BY_AREA.getOrDefault(areaId, OTHER);
    }

    public boolean hasSpitters() {
        return spitterWeight > 0;
    }
}
