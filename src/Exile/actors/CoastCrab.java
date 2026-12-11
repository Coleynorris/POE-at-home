package Exile.actors;

import Exile.items.Rarity;

// The small crabs of The Coast: they walk up to the player and pinch him, a plain melee attack.
// Their numbers are their own table rows (MonsterStats kind lines "Kelp Crab" and "Shore Crab");
// their sheets were rendered from the game's crab models (spec 129). Everything else (notice
// range, chasing, rest between swings, stun, ailments, death, drops, body size) is the Monster's.
public class CoastCrab extends Monster {

    // One value per crab of The Coast. The Coconut and Spider Crabs come with their own slice.
    public enum Crab {
        // MonsterVarieties r6586 CrabKelpCoast (type r1575); crab-kelp rig.amd: attack_01 1000 ms,
        // event "contact" at 600 ms.
        KELP("Kelp Crab", "poe/kelpcrab/kelpcrab_", 600, 1000),
        // MonsterVarieties r6587 CrabNimbleCoast (type r1577); crab-nimble rig.amd: attack_01 1000 ms,
        // event "contact" at 433 ms.
        SHORE("Shore Crab", "poe/shorecrab/shorecrab_", 433, 1000);

        private final String kind;
        private final String[] sheets;
        private final double contactMillis;
        private final double clipMillis;

        Crab(String kind, String art, double contactMillis, double clipMillis) {
            this.kind = kind;
            this.sheets = new String[]{art + "idle", art + "walk", art + "attack", art + "flinch", art + "death"};
            this.contactMillis = contactMillis;
            this.clipMillis = clipMillis;
        }

        // Its kind line in monster_stats.txt, which is also the game's Name.
        public String kind() {
            return kind;
        }

        // Its sprite sheet of a state (IDLE, WALK, ATTACK, FLINCH, DEATH).
        public String sheet(State state) {
            return sheets[state.ordinal()];
        }

        // The share of the swing at which the blow lands: the clip's contact over its length.
        public double hitMoment() {
            return contactMillis / clipMillis;
        }
    }

    // The Drowned's blow reaches 25 px past where it starts its swing (70 / 95); the crabs keep that.
    private static final double BLOW_MARGIN = 25;

    private final Crab crab;

    // level: the area's level.
    public CoastCrab(double feetX, double feetY, long seed, int level, Crab crab) {
        super(feetX, feetY, seed, level, crab.sheets);
        this.crab = crab;
        MonsterStats stats = MonsterStats.of(crab.kind, level, Rarity.NORMAL);
        useStats(stats);
        // MonsterTypes r1575 / r1577: Evasion 0 (the Drowned keeps the level's).
        evasion = stats.evasion();
        // Creature.WALK_SPEED's rule with its own MovementSpeed (29); a magic crab's bonus goes on top later.
        setSpeed(Player.BASE_SPEED * stats.kind().movementSpeed() / Player.BASE_SPEED_UNITS);
        attackReach = stats.kind().attackDistance() * Player.PIXELS_PER_UNIT;
        hitReach = attackReach + BLOW_MARGIN;
        hitMoment = crab.hitMoment();
    }

    public Crab getCrab() {
        return crab;
    }

    @Override
    public String getTypeName() {
        return crab.kind;
    }
}
