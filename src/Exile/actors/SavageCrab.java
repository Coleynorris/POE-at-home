package Exile.actors;

import Exile.items.Rarity;

// The Savage Crab of The Coast, in three sizes: it walks up to the player and strikes him, a plain
// melee attack. Each size has its own table row (MonsterStats kind lines "Savage Crab (small)",
// "(medium)" and "(large)", all shown as "Savage Crab") and its own sheets (spec 132). Everything else
// (notice range, chasing, rest between swings, stun, ailments, death, drops, body size) is the Monster's.
public class SavageCrab extends Monster {

    public enum Size {
        // MonsterVarieties r4607 CrabParasiteSmallCoast_ (type r1560).
        SMALL("Savage Crab (small)", "small"),
        // MonsterVarieties r4614 CrabParasiteMediumCoast (type r1564).
        MEDIUM("Savage Crab (medium)", "medium"),
        // MonsterVarieties r4621 CrabParasiteLargeCoast (type r1568).
        LARGE("Savage Crab (large)", "large");

        private final String kind;
        private final String[] sheets;

        Size(String kind, String size) {
            this.kind = kind;
            String art = "poe/savagecrab/savagecrab_" + size + "_";
            this.sheets = new String[]{art + "idle", art + "walk", art + "attack", art + "flinch", art + "death"};
        }

        // Its kind line in monster_stats.txt.
        public String kind() {
            return kind;
        }

        // Its sprite sheet of a state (IDLE, WALK, ATTACK, FLINCH, DEATH).
        public String sheet(State state) {
            return sheets[state.ordinal()];
        }
    }

    // The three sizes share one rig: its attack clip lasts 1000 ms, event "contact" at 366 ms.
    public static final double HIT_MOMENT = 366.0 / 1000;
    // The Drowned's blow reaches 25 px past where it starts its swing (70 / 95); the crabs keep that.
    private static final double BLOW_MARGIN = 25;

    private final Size size;

    // level: the area's level.
    public SavageCrab(double feetX, double feetY, long seed, int level, Size size) {
        super(feetX, feetY, seed, level, size.sheets);
        this.size = size;
        MonsterStats stats = MonsterStats.of(size.kind, level, Rarity.NORMAL);
        useStats(stats);
        // MonsterTypes r1560 / r1564: Evasion 50 %, r1568: 0 (the Drowned keeps the level's).
        evasion = stats.evasion();
        // Creature.WALK_SPEED's rule with its own MovementSpeed; a magic crab's bonus goes on top later.
        setSpeed(Player.BASE_SPEED * stats.kind().movementSpeed() / Player.BASE_SPEED_UNITS);
        attackReach = stats.kind().attackDistance() * Player.PIXELS_PER_UNIT;
        hitReach = attackReach + BLOW_MARGIN;
        hitMoment = HIT_MOMENT;
    }

    public Size getSize() {
        return size;
    }
}
