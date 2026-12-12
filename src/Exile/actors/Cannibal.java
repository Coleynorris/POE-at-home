package Exile.actors;

import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.effects.MonsterShotLook;
import Exile.effects.SkillEffects;
import Exile.items.Rarity;
import Exile.world.Ground;
import Exile.world.PathFinder;
import Engine.Cooldown;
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
// The fire-throwers lob burning wood instead (spec 152, ScavengerThrowFire): from 130.5 to 609 px of the player, with a
// clear line and their rest over, they throw it with their own `throw` sheet to the spot where he stands at the
// release, where it bursts (FireMortars): their melee hit, 75 % of it turned to fire.
//
// The Fire-eater breathes fire (spec 153, GTCannibalFlameBreathe with MonsterFlameRedCannibal): with the player
// within the breath distance, a clear line, no swing going on and his breath's 2 s cooldown over, he stands on his
// `breath` sheet for 3 casts and spits a volley of 4 flames in each (BreathEffects), a fire spell that cannot be
// evaded. The breath leaves his attack rest alone: between breaths he swings as before.
public class Cannibal extends Monster {

    public enum Variety {
        // MonsterVarieties r2964 CannibalMale (type r1174); cannibals/male rig.amd: attack1 1333 ms, event
        // "contact" at 766 ms; throw 1166 ms, "contact" at 433 ms.
        MALE("Cannibal (male)", "male", 766, 1333, 433, 1166, false),
        // MonsterVarieties r2924 CannibalFemale (type r1175); cannibals/female rig.amd: attack1 1333 ms, event
        // "contact" at 699 ms; throw 1166 ms, "contact" at 466 ms.
        FEMALE("Cannibal (female)", "female", 699, 1333, 466, 1166, false),
        // MonsterVarieties r2992 CannibalMaleChampion (type r1183); MaleCannibalChampion.act swings
        // attack_torch_01 of the male rig.amd: 1333 ms, event "contact" at 766 ms. No ScavengerThrow. He breathes
        // fire (GTCannibalFlameBreathe, spec 153) with his `breath` sheet (spec 143), his SPECIAL state's.
        FIRE_EATER("Cannibal Fire-eater", "fireeater", 766, 1333, 0, 0, false),
        // MonsterVarieties r2967 CannibalMaleThrowFire (type r1174); swings attack_torch_01 of the male rig.amd:
        // 1333 ms, event "contact" at 766 ms. Throws fire (ScavengerThrowFire) with throw_torch of the male rig.amd:
        // 1166 ms, event "contact" at 566 ms.
        FIRE_THROWER_MALE("Cannibal fire-thrower (male)", "firethrower_male", 766, 1333, 566, 1166, true),
        // MonsterVarieties r2931 CannibalFemaleThrowFire (type r1175); swings attack_torch_01 of the female rig.amd:
        // 1333 ms, event "contact" at 699 ms. Throws fire with throw_torch of the female rig.amd: 1166 ms, event
        // "contact" at 599 ms.
        FIRE_THROWER_FEMALE("Cannibal fire-thrower (female)", "firethrower_female", 699, 1333, 599, 1166, true);

        private final String kind;
        private final String[] sheets;
        private final double contactMillis;
        private final double clipMillis;
        // The throw's sheet and its clip's contact over its length; null and 0 for a variety that does not throw.
        private final String throwSheet;
        private final double throwMoment;
        // Whether its throw is the burning wood (ScavengerThrowFire) rather than the rock (ScavengerThrow).
        private final boolean fire;

        Variety(String kind, String art, double contactMillis, double clipMillis, double throwContactMillis,
                double throwClipMillis, boolean fire) {
            this.kind = kind;
            String path = "poe/cannibal/cannibal_" + art + "_";
            // In Creature.State order; the Fire-eater's breath sheet is his SPECIAL (the others have none: their
            // SPECIAL falls back to the idle sheet, Creature.load).
            this.sheets = art.equals("fireeater")
                    ? new String[]{path + "idle", path + "walk", path + "attack", path + "flinch", path + "death",
                            path + "breath"}
                    : new String[]{path + "idle", path + "walk", path + "attack", path + "flinch", path + "death"};
            this.contactMillis = contactMillis;
            this.clipMillis = clipMillis;
            this.throwSheet = throwClipMillis > 0 ? path + "throw" : null;
            this.throwMoment = throwClipMillis > 0 ? throwContactMillis / throwClipMillis : 0;
            this.fire = fire;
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
            return throwSheet != null && !fire;
        }

        // Whether it lobs burning wood (has ScavengerThrowFire): the fire-throwers.
        public boolean throwsFire() {
            return throwSheet != null && fire;
        }

        // Its throw's sheet, or null if it does not throw.
        public String throwSheet() {
            return throwSheet;
        }

        // The share of the throw at which the rock or the wood leaves: the throw clip's contact over its length (0: no
        // throw).
        public double throwMoment() {
            return throwMoment;
        }

        // Whether it breathes fire (has GTCannibalFlameBreathe): the Fire-eater only.
        public boolean breathes() {
            return sheets.length > State.SPECIAL.ordinal();
        }

        // Its breath's sheet, or null if it does not breathe.
        public String breathSheet() {
            return breathes() ? sheets[State.SPECIAL.ordinal()] : null;
        }

        // Every sheet it uses: the state sheets (the breath's included), and the throw sheet if it throws.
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
    // The rock (and the burning wood) leaves this far in front of its feet (the Sand Spitter's mouth).
    private static final double HAND = 22;

    // The Fire-eater's breath (spec 153): T:grantedeffects r10566 GTCannibalFlameBreathe casts T:grantedeffects
    // r2382 MonsterFlameRedCannibal (the fire spray). How far he breathes from: the throw's rule, the notice range
    // (520 px) with T:grantedeffectstatsets r2391 spell_maximum_action_distance_+% -75 (unverified base, spec 146).
    public static final double BREATH_DISTANCE = 520 * (1 - 0.75);
    // A flame flies 1.2 times the breath distance (the Sand Spitter's rule for its spit).
    public static final double FLAME_RANGE = 1.2 * BREATH_DISTANCE;
    // T:projectiles r53 TotemFireSpray ProjectileSpeed 750 at the Fireball's scale (13 px per update for r0's 1040;
    // the link to r53 is the planner's, reference F7).
    public static final double FLAME_SPEED = 750 * SkillEffects.PROJECTILE_SPEED / 1040;
    // One cast: r10566 CastTime 330 ms = 19.8 updates, kept to whole updates: one loop of the breath sheet (10 x 2).
    public static final int CAST_UPDATES = (int) Math.round(330 * 60 / 1000.0);
    // A breath is 1 cast and T:grantedeffectstatsets r10548 skill_repeat_count 2 more.
    public static final int VOLLEYS = 1 + 2;
    // Each cast spits 1 flame and r2391 number_of_additional_projectiles 3 more, fanned over 20 degrees (the
    // project's fan, reference F12).
    public static final int FLAMES_PER_VOLLEY = 1 + 3;
    private static final double FAN_DEGREES = 20;
    // The flames leave on the update of each cast where its clip's contact falls: MaleCannibalChampion.act `channel`
    // contact 33 ms of 333 ms, x 20 updates = 1.98, the first whole update at or after it.
    public static final int RELEASE_UPDATE = (int) Math.ceil(33.0 / 333 * CAST_UPDATES - 1e-9);
    // T:grantedeffectsperlevel r59053 Cooldown 2000 ms, counted from a breath's start.
    public static final int BREATH_COOLDOWN = 2000 * 60 / 1000;
    // The flames fly this high above their ground point: the mouth on the breath sheet (read by eye, reference F12).
    public static final double MOUTH_HEIGHT = 95;
    // The breath's fire damage at a monster level (reference F6, unverified formula that gives r22186's
    // BaseResolvedValues [2, 4] at level 3): E = (T:gameconstants r11 SkillDamageBaseEffectiveness + r12
    // SkillDamageIncrementalEffectiveness x (level - 1)) x r2391 BaseEffectiveness 1.4 x (1 + IncrementalEffectiveness
    // 0.037)^(level - 1); minimum and maximum = T:grantedeffectstatsetsperlevel r22186 spell_minimum_base_fire_damage
    // 0.3 and spell_maximum_base_fire_damage 0.6 of E, rounded.
    private static final double DAMAGE_BASE_EFFECTIVENESS = 3.885209;
    private static final double DAMAGE_INCREMENTAL_EFFECTIVENESS = 0.360246;
    private static final double BREATH_BASE_EFFECTIVENESS = 1.4;
    private static final double BREATH_INCREMENTAL_EFFECTIVENESS = 0.037;
    private static final double BREATH_MINIMUM_SHARE = 0.3;
    private static final double BREATH_MAXIMUM_SHARE = 0.6;

    // The fire-throwers' burning wood (spec 152, T:grantedeffects r2278 ScavengerThrowFire, stat set
    // T:grantedeffectstatsets r2287). How far it throws from: main_hand_base_maximum_attack_distance 70 units, and
    // how near it may stand: projectile_minimum_range 15 units (Player.PIXELS_PER_UNIT 8.7 px a unit, unverified).
    public static final double FIRE_THROW_DISTANCE = 70 * Player.PIXELS_PER_UNIT;
    public static final double FIRE_MINIMUM_RANGE = 15 * Player.PIXELS_PER_UNIT;
    // Its speed along the ground: T:projectiles r568 ScavengerFireMortar ProjectileSpeed 500, at the Fireball's scale
    // (SkillEffects.PROJECTILE_SPEED 13 px per update for r0's 1040, unverified).
    public static final double FIRE_WOOD_SPEED = 500 * SkillEffects.PROJECTILE_SPEED / 1040;
    // The burst's radius where it lands: 10 units. No table row gives it (r2287 has no radius stat); the planner's
    // choice near Molten Strike's 9-unit balls (reference 152 F9, unverified).
    public static final double FIRE_IMPACT_RADIUS = 10 * Player.PIXELS_PER_UNIT;
    // The part of its hit turned to fire: r2287 skill_physical_damage_%_to_convert_to_fire 75.
    public static final double FIRE_SHARE = 0.75;

    private final Variety variety;
    // Whether the attack being started is a throw (set by fight just before startAttack), and whether the current
    // or last attack is one.
    private boolean throwNext;
    private boolean throwing;
    // The rock or wood thrown this update, waiting for releaseShots: x, y, angle, and the spot its target stood on;
    // null when none.
    private double[] pendingThrow;
    private int throwsMade;
    private int fireThrowsMade;
    // The breath: its rest since the last one started (ready at the start), whether one is going on, the volley to
    // let go this update (x, y, aim; null when none) and how many breaths it has started.
    private final Cooldown breathRest = new Cooldown();
    private boolean breathing;
    private double[] pendingVolley;
    private int breathsMade;
    // The breath's fire range at its level, before DamageMultiplier and the rarity, and its DamageMultiplier.
    private final double breathMinimum;
    private final double breathMaximum;
    private final double damagePercent;

    // level: the area's level.
    public Cannibal(double feetX, double feetY, long seed, int level, Variety variety) {
        super(feetX, feetY, seed, level, variety.sheets);
        this.variety = variety;
        MonsterStats stats = MonsterStats.of(variety.kind, level, Rarity.NORMAL);
        useStats(stats);
        // MonsterTypes r1174 / r1175 / r1183: Evasion 15 % of the level's (the Drowned keeps the level's).
        evasion = stats.evasion();
        useMovementAndReach(stats, variety.hitMoment());
        breathMinimum = breathMinimum(level);
        breathMaximum = breathMaximum(level);
        damagePercent = stats.kind().damagePercent();
    }

    // The breath's base fire damage at a monster level, before its 0.3 / 0.6 shares (reference F6).
    public static double breathEffectiveness(int level) {
        return (DAMAGE_BASE_EFFECTIVENESS + DAMAGE_INCREMENTAL_EFFECTIVENESS * (level - 1)) * BREATH_BASE_EFFECTIVENESS
                * Math.pow(1 + BREATH_INCREMENTAL_EFFECTIVENESS, level - 1);
    }

    public static double breathMinimum(int level) {
        return Math.round(BREATH_MINIMUM_SHARE * breathEffectiveness(level));
    }

    public static double breathMaximum(int level) {
        return Math.round(BREATH_MAXIMUM_SHARE * breathEffectiveness(level));
    }

    // The flame `index` (0 to FLAMES_PER_VOLLEY - 1) of a volley leaves this many degrees off the aim: evenly over the
    // fan, -10, -3.33, +3.33, +10.
    public static double flameOffsetDegrees(int index) {
        return -FAN_DEGREES / 2 + FAN_DEGREES * index / (FLAMES_PER_VOLLEY - 1);
    }

    // The breath's rest runs down every update; a breath going on lets its volleys go and ends after its casts.
    @Override
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        breathRest.tick();
        super.think(player, ground, paths, crowd);
        if (breathing) {
            breathe(player);
        }
    }

    // One update of a breath, counted from its start (0): a volley at RELEASE_UPDATE of each cast, aimed at the
    // player's feet then, and the end after VOLLEYS casts. A stun or death (another state) cuts it short.
    private void breathe(Player player) {
        if (getState() != State.SPECIAL) {
            breathing = false;
            return;
        }
        int elapsed = getStateUpdates();
        if (elapsed >= VOLLEYS * CAST_UPDATES) {
            breathing = false;
            setState(State.IDLE);
            return;
        }
        if (elapsed % CAST_UPDATES == RELEASE_UPDATE) {
            double aim = Math.atan2(player.getFeetY() - getFeetY(), player.getFeetX() - getFeetX());
            pendingVolley = new double[]{getFeetX() + Math.cos(aim) * HAND, getFeetY() + Math.sin(aim) * HAND, aim};
        }
    }

    // The Fire-eater breathes at the player (not a totem) within the breath distance with a clear line, his
    // breath's rest over (fight is only called when no swing is going on). Within its throw's distances (throwsFrom),
    // with a clear line and its rest over, a thrower throws. Anything else is the Monster's fight (swing in reach, else
    // walk closer).
    @Override
    protected void fight(Damageable target, Ground ground, PathFinder paths, List<Monster> crowd,
                         double dx, double dy, double distance) {
        if (variety.breathes() && target instanceof Player && distance <= BREATH_DISTANCE && breathRest.isReady()
                && paths.isClear(getFeetX(), getFeetY(), target.getFeetX(), target.getFeetY())) {
            face(Facing.fromVector(dx, dy));
            // Looping (20 updates a loop) until breathe ends it; the attack rest is left as it is.
            setState(State.SPECIAL);
            breathing = true;
            breathRest.start(BREATH_COOLDOWN);
            breathsMade++;
            return;
        }
        if (throwsFrom(target, distance) && isRested()
                && paths.isClear(getFeetX(), getFeetY(), target.getFeetX(), target.getFeetY())) {
            face(Facing.fromVector(dx, dy));
            throwNext = true;
            startAttack();
            throwNext = false;
            return;
        }
        super.fight(target, ground, paths, crowd, dx, dy, distance);
    }

    // The rock: out of melee reach, within THROW_DISTANCE. The burning wood: at the player only (not a totem), from
    // FIRE_MINIMUM_RANGE to FIRE_THROW_DISTANCE.
    private boolean throwsFrom(Damageable target, double distance) {
        if (variety.throwsRocks()) {
            return distance > attackReach && distance <= THROW_DISTANCE;
        }
        return variety.throwsFire() && target instanceof Player && distance >= FIRE_MINIMUM_RANGE
                && distance <= FIRE_THROW_DISTANCE;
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

    // The contact moment: a throw lets the rock (or the wood) go toward where its target stands now; a swing is the
    // melee blow.
    @Override
    public void landBlow(Damageable target, double dx, double dy, double distance) {
        if (!throwing) {
            super.landBlow(target, dx, dy, distance);
            return;
        }
        double angle = Math.atan2(dy, dx);
        pendingThrow = new double[]{getFeetX() + Math.cos(angle) * HAND, getFeetY() + Math.sin(angle) * HAND, angle,
                target.getFeetX(), target.getFeetY()};
    }

    // The breath's volley flies as flames; the rock flies as a monster shot; the burning wood is lobbed to the spot the player stood on (UseTargetLocation:
    // it does not follow him) and bursts there.
    @Override
    public void releaseShots(SkillEffects effects) {
        if (pendingVolley != null) {
            effects.getBreaths().release(this, pendingVolley[0], pendingVolley[1], pendingVolley[2], FLAMES_PER_VOLLEY,
                    Cannibal::flameOffsetDegrees, FLAME_SPEED, FLAME_RANGE, MOUTH_HEIGHT, this::rollBreathHit);
            pendingVolley = null;
        }
        if (pendingThrow == null) {
            return;
        }
        if (variety.throwsFire()) {
            effects.getFireMortars().launch(this, pendingThrow[0], pendingThrow[1], pendingThrow[3], pendingThrow[4],
                    FIRE_WOOD_SPEED, FIRE_IMPACT_RADIUS, this::rollFireThrowHit);
            fireThrowsMade++;
        } else {
            effects.addMonsterShotNow(pendingThrow[0], pendingThrow[1], pendingThrow[2], this, ROCK_SPEED, ROCK_RANGE,
                    this::rollThrowHit, MonsterShotLook.STONE);
            throwsMade++;
        }
        pendingThrow = null;
    }

    // One burning wood's hit: the melee roll (in the table's range, then the rarity's damage factor), kept to a tenth
    // once (MonsterStats.roundHit); FIRE_SHARE of it is fire and the rest physical (not rounded again), and the
    // elemental damage its modifiers add comes on the physical part (as rollThrowHit's).
    public Damage rollFireThrowHit() {
        double total = MonsterStats.roundHit((minDamage + getRandom().nextDouble() * (maxDamage - minDamage))
                * getDamageMultiplier());
        double physical = total * (1 - FIRE_SHARE);
        double[] added = getAddedElements();
        return new Damage(physical, total * FIRE_SHARE + physical * added[0] / 100, physical * added[1] / 100,
                physical * added[2] / 100);
    }

    // One rock's hit: the melee roll (in the table's range, then the rarity's damage factor) times
    // ROCK_DAMAGE_FACTOR, kept to a tenth once (MonsterStats.roundHit), and the elemental damage its modifiers add.
    public Damage rollThrowHit() {
        double physical = MonsterStats.roundHit((minDamage + getRandom().nextDouble() * (maxDamage - minDamage))
                * getDamageMultiplier() * ROCK_DAMAGE_FACTOR);
        double[] added = getAddedElements();
        return new Damage(physical, physical * added[0] / 100, physical * added[1] / 100, physical * added[2] / 100);
    }

    // One flame's hit (the breath is a spell: SkillEffects rolls no accuracy for it): fire only, rolled evenly in the
    // level's range (breathMinimum to breathMaximum) times DamageMultiplier (r2992: 120 for the Fire-eater) and the
    // rarity's damage factor, kept to a tenth once (MonsterStats.roundHit).
    public Damage rollBreathHit() {
        double fire = MonsterStats.roundHit((breathMinimum + getRandom().nextDouble() * (breathMaximum - breathMinimum))
                * damagePercent / 100 * getDamageMultiplier());
        return new Damage(0, fire, 0, 0);
    }

    public Variety getVariety() {
        return variety;
    }

    // Breaths started since it was made, and whether one is going on now.
    public int getBreathsMade() {
        return breathsMade;
    }

    public boolean isBreathing() {
        return breathing;
    }

    // Rocks thrown since it was made.
    public int getThrowsMade() {
        return throwsMade;
    }

    // Burning wood lobbed since it was made.
    public int getFireThrowsMade() {
        return fireThrowsMade;
    }

    // Whether its current attack (or its last one, between attacks) is a throw.
    public boolean isThrowing() {
        return throwing;
    }
}
