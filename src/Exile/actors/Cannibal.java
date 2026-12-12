package Exile.actors;

import Exile.items.Rarity;

// The Cannibals of The Coast, male and female: they walk up to the player and strike him, a plain melee attack
// (the thrown weapon and the taunt come later). Each sex has its own table row (MonsterStats kind lines
// "Cannibal (male)" and "Cannibal (female)", both shown as "Cannibal") and its own sheets (specs 141 and 142).
// Everything else (notice range, chasing, rest between swings, stun, ailments, death, drops, body size) is the
// Monster's.
public class Cannibal extends Monster {

    public enum Sex {
        // MonsterVarieties r2964 CannibalMale (type r1174); cannibals/male rig.amd: attack1 1333 ms, event
        // "contact" at 766 ms.
        MALE("Cannibal (male)", "male", 766, 1333),
        // MonsterVarieties r2924 CannibalFemale (type r1175); cannibals/female rig.amd: attack1 1333 ms, event
        // "contact" at 699 ms.
        FEMALE("Cannibal (female)", "female", 699, 1333);

        private final String kind;
        private final String[] sheets;
        private final double contactMillis;
        private final double clipMillis;

        Sex(String kind, String sex, double contactMillis, double clipMillis) {
            this.kind = kind;
            String art = "poe/cannibal/cannibal_" + sex + "_";
            this.sheets = new String[]{art + "idle", art + "walk", art + "attack", art + "flinch", art + "death"};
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

        // The share of the swing at which the blow lands: the attack1 clip's contact over its length.
        public double hitMoment() {
            return contactMillis / clipMillis;
        }
    }

    private final Sex sex;

    // level: the area's level.
    public Cannibal(double feetX, double feetY, long seed, int level, Sex sex) {
        super(feetX, feetY, seed, level, sex.sheets);
        this.sex = sex;
        MonsterStats stats = MonsterStats.of(sex.kind, level, Rarity.NORMAL);
        useStats(stats);
        // MonsterTypes r1174 / r1175: Evasion 15 % of the level's (the Drowned keeps the level's).
        evasion = stats.evasion();
        useMovementAndReach(stats, sex.hitMoment());
    }

    public Sex getSex() {
        return sex;
    }
}
