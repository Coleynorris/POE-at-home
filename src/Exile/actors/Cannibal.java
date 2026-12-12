package Exile.actors;

import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.effects.MonsterShotLook;
import Exile.effects.SkillEffects;
import Exile.items.Rarity;
import Exile.world.Ground;
import Exile.world.PathFinder;
import Engine.Facing;

import java.util.List;

// The Cannibals of The Coast, male, female, the Fire-eater and the fire-throwing male and female: they walk up to the
// player and strike him, a plain melee attack (the taunt and the fire come later). Each variety has its own table row
// (MonsterStats kind lines "Cannibal (male)", "Cannibal (female)", "Cannibal fire-thrower (male)" and "Cannibal
// fire-thrower (female)", all shown as "Cannibal", and "Cannibal Fire-eater") and its own sheets (specs 141, 142,
// 143, 147 and 150). Everything else (notice range, chasing, rest between swings, stun, ailments,
// death, drops, body size) is the Monster's.
//
// The male and the female also throw a rock (spec 146, T:grantedeffects r803 ScavengerThrow): walking in, once the
// player is out of melee reach but within the throw distance with a clear line, they stop and throw it with their
// `throw` sheet; the rock is a monster projectile like the Sand Spitter's spit, an attack dealing 40 % less than
// their melee hit. The throw takes the same attack rest as a swing, so in practice they throw once on the way in.
// The Fire-eater and the fire-throwers have no ScavengerThrow (T:monstervarieties r2992, r2967, r2931).
public class Cannibal extends Monster {

    public enum Variety {
        // MonsterVarieties r2964 CannibalMale (type r1174); cannibals/male rig.amd: attack1 1333 ms, event
        // "contact" at 766 ms; throw 1166 ms, "contact" at 433 ms.
        MALE("Cannibal (male)", "male", 766, 1333, 433, 1166),
        // MonsterVarieties r2924 CannibalFemale (type r1175); cannibals/female rig.amd: attack1 1333 ms, event
        // "contact" at 699 ms; throw 1166 ms, "contact" at 466 ms.
        FEMALE("Cannibal (female)", "female", 699, 1333, 466, 1166),
        // MonsterVarieties r2992 CannibalMaleChampion (type r1183); MaleCannibalChampion.act swings
        // attack_torch_01 of the male rig.amd: 1333 ms, event "contact" at 766 ms. No ScavengerThrow.
        FIRE_EATER("Cannibal Fire-eater", "fireeater", 766, 1333, 0, 0),
        // MonsterVarieties r2967 CannibalMaleThrowFire (type r1174); swings attack_torch_01 of the male rig.amd:
        // 1333 ms, event "contact" at 766 ms. No ScavengerThrow (its ScavengerThrowFire comes later).
        FIRE_THROWER_MALE("Cannibal fire-thrower (male)", "firethrower_male", 766, 1333, 0, 0),
        // MonsterVarieties r2931 CannibalFemaleThrowFire (type r1175); swings attack_torch_01 of the female rig.amd:
        // 1333 ms, event "contact" at 699 ms. No ScavengerThrow.
        FIRE_THROWER_FEMALE("Cannibal fire-thrower (female)", "firethrower_female", 699, 1333, 0, 0);

        private final String kind;
        private final String[] sheets;
        private final double contactMillis;
        private final double clipMillis;
        // The throw's sheet and its clip's contact over its length; null and 0 for a variety that does not throw.
        private final String throwSheet;
        private final double throwMoment;

        Variety(String kind, String art, double contactMillis, double clipMillis, double throwContactMillis,
                double throwClipMillis) {
            this.kind = kind;
            String path = "poe/cannibal/cannibal_" + art + "_";
            this.sheets = new String[]{path + "idle", path + "walk", path + "attack", path + "flinch", path + "death"};
            this.contactMillis = contactMillis;
            this.clipMillis = clipMillis;
            this.throwSheet = throwClipMillis > 0 ? path + "throw" : null;
            this.throwMoment = throwClipMillis > 0 ? throwContactMillis / throwClipMillis : 0;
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

        // Whether it throws rocks (has ScavengerThrow).
        public boolean throwsRocks() {
            return throwSheet != null;
        }

        // Its throw's sheet, or null if it does not throw.
        public String throwSheet() {
            return throwSheet;
        }

        // The share of the throw at which the rock leaves: the throw clip's contact over its length (0: no throw).
        public double throwMoment() {
            return throwMoment;
        }

        // Every sheet it uses: the five state sheets, and the throw sheet if it throws.
        public String[] allSheets() {
            if (throwSheet == null) {
                return sheets.clone();
            }
            String[] all = java.util.Arrays.copyOf(sheets, sheets.length + 1);
            all[sheets.length] = throwSheet;
            return all;
        }
    }

    // How far it throws from: 70 % of the Monster's notice range (520 px). T:grantedeffectstatsets r810
    // ScavengerThrow: spell_maximum_action_distance_+% -30. No table gives the base distance the -30 % applies to;
    // the notice range is the project's choice (spec 146, unverified).
    public static final double THROW_DISTANCE = 520 * (1 - 0.30);
    // The rock's speed in world pixels per update: T:projectiles r13 Metadata/Projectiles/Scavenger ProjectileSpeed
    // 1000, x 1.50 (r810 base_projectile_speed_+% +50), at the project's Fireball scale: SkillEffects.PROJECTILE_SPEED
    // 13 px per update for T:projectiles r0 Fireball's ProjectileSpeed 1040 (unverified scale).
    public static final double ROCK_SPEED = 1000 * (1 + 0.50) * SkillEffects.PROJECTILE_SPEED / 1040;
    // The rock flies 1.2 times its throw distance (the Sand Spitter's rule for its spit).
    public static final double ROCK_RANGE = 1.2 * THROW_DISTANCE;
    // The rock's damage against the melee hit: r810 physical_damage_+% -40.
    public static final double ROCK_DAMAGE_FACTOR = 1 - 0.40;
    // The rock leaves this far in front of its feet (the Sand Spitter's mouth).
    private static final double HAND = 22;

    private final Variety variety;
    // Whether the attack being started is a throw (set by fight just before startAttack), and whether the current
    // or last attack is one.
    private boolean throwNext;
    private boolean throwing;
    // The rock thrown this update, waiting for releaseShots: x, y, angle; null when none.
    private double[] pendingRock;
    private int throwsMade;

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

    // Out of melee reach but within its throw distance, with a clear line and its rest over: it throws. Anything
    // else is the Monster's fight (swing in reach, else walk closer).
    @Override
    protected void fight(Damageable target, Ground ground, PathFinder paths, List<Monster> crowd,
                         double dx, double dy, double distance) {
        if (variety.throwsRocks() && distance > attackReach && distance <= THROW_DISTANCE && isRested()
                && paths.isClear(getFeetX(), getFeetY(), target.getFeetX(), target.getFeetY())) {
            face(Facing.fromVector(dx, dy));
            throwNext = true;
            startAttack();
            throwNext = false;
            return;
        }
        super.fight(target, ground, paths, crowd, dx, dy, distance);
    }

    // The throw or the swing: its sheet and its contact moment. The sheet changes only when the attack does.
    @Override
    protected void chooseAttack() {
        if (throwNext != throwing) {
            useSheet(State.ATTACK, throwNext ? variety.throwSheet : variety.sheet(State.ATTACK));
        }
        throwing = throwNext;
        hitMoment = throwing ? variety.throwMoment : variety.hitMoment();
    }

    // The contact moment: a throw lets the rock go toward where its target stands now; a swing is the melee blow.
    @Override
    public void landBlow(Damageable target, double dx, double dy, double distance) {
        if (!throwing) {
            super.landBlow(target, dx, dy, distance);
            return;
        }
        double angle = Math.atan2(dy, dx);
        pendingRock = new double[]{getFeetX() + Math.cos(angle) * HAND, getFeetY() + Math.sin(angle) * HAND, angle};
    }

    @Override
    public void releaseShots(SkillEffects effects) {
        if (pendingRock == null) {
            return;
        }
        effects.addMonsterShotNow(pendingRock[0], pendingRock[1], pendingRock[2], this, ROCK_SPEED, ROCK_RANGE,
                this::rollThrowHit, MonsterShotLook.STONE);
        pendingRock = null;
        throwsMade++;
    }

    // One rock's hit: the melee roll (in the table's range, then the rarity's damage factor) times
    // ROCK_DAMAGE_FACTOR, kept to a tenth once (MonsterStats.roundHit), and the elemental damage its modifiers add.
    public Damage rollThrowHit() {
        double physical = MonsterStats.roundHit((minDamage + getRandom().nextDouble() * (maxDamage - minDamage))
                * getDamageMultiplier() * ROCK_DAMAGE_FACTOR);
        double[] added = getAddedElements();
        return new Damage(physical, physical * added[0] / 100, physical * added[1] / 100, physical * added[2] / 100);
    }

    public Variety getVariety() {
        return variety;
    }

    // Rocks thrown since it was made.
    public int getThrowsMade() {
        return throwsMade;
    }

    // Whether its current attack (or its last one, between attacks) is a throw.
    public boolean isThrowing() {
        return throwing;
    }
}
