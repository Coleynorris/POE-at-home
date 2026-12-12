package Exile.actors;

import Exile.items.Rarity;

// The Cannibals of The Coast, male, female and the Fire-eater: they walk up to the player and strike him, a plain
// melee attack (the thrown weapon, the taunt and the Fire-eater's fire come later). Each variety has its own table
// row (MonsterStats kind lines "Cannibal (male)" and "Cannibal (female)", both shown as "Cannibal", and "Cannibal
// Fire-eater") and its own sheets (specs 141, 142 and 143). Everything else (notice range, chasing, rest between
// swings, stun, ailments, death, drops, body size) is the Monster's.
public class Cannibal extends Monster {

    public enum Variety {
        // MonsterVarieties r2964 CannibalMale (type r1174); cannibals/male rig.amd: attack1 1333 ms, event
        // "contact" at 766 ms.
        MALE("Cannibal (male)", "male", 766, 1333),
        // MonsterVarieties r2924 CannibalFemale (type r1175); cannibals/female rig.amd: attack1 1333 ms, event
        // "contact" at 699 ms.
        FEMALE("Cannibal (female)", "female", 699, 1333),
        // MonsterVarieties r2992 CannibalMaleChampion (type r1183); MaleCannibalChampion.act swings
        // attack_torch_01 of the male rig.amd: 1333 ms, event "contact" at 766 ms.
        FIRE_EATER("Cannibal Fire-eater", "fireeater", 766, 1333);

        private final String kind;
        private final String[] sheets;
        private final double contactMillis;
        private final double clipMillis;

        Variety(String kind, String art, double contactMillis, double clipMillis) {
            this.kind = kind;
            String path = "poe/cannibal/cannibal_" + art + "_";
            this.sheets = new String[]{path + "idle", path + "walk", path + "attack", path + "flinch", path + "death"};
            this.contactMillis = contactMillis;
            this.clipMillis = clipMillis;
        }

        // Its kind line in monster_stats.txt.
        public String kind() {
            return kind;
        }

        // Its sprite sheet of a state (IDLE, WALK, ATTACK, FLINCH, DEATH).
        public String sheet(State state) {
            return sheets[state.ordinal()];
        }

        // The share of the swing at which the blow lands: the swing clip's contact over its length.
        public double hitMoment() {
            return contactMillis / clipMillis;
        }
    }

    private final Variety variety;

    // level: the area's level.
    public Cannibal(double feetX, double feetY, long seed, int level, Variety variety) {
        super(feetX, feetY, seed, level, variety.sheets);
        this.variety = variety;
        MonsterStats stats = MonsterStats.of(variety.kind, level, Rarity.NORMAL);
        useStats(stats);
        // MonsterTypes r1174 / r1175 / r1183: Evasion 15 % of the level's (the Drowned keeps the level's).
        evasion = stats.evasion();
        useMovementAndReach(stats, variety.hitMoment());
    }

    public Variety getVariety() {
        return variety;
    }
}
