package Exile.actors;

import Exile.combat.Ailment;
import Exile.world.AreaInstance;
import Exile.combat.Bleed;
import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.combat.Defences;
import Exile.world.Ground;
import Exile.combat.Ignite;
import Exile.world.PathFinder;
import Exile.combat.PlayerCombat;
import Exile.combat.Poison;
import Exile.items.Rarity;
import Exile.world.Route;
import Exile.effects.SkillEffects;
import Exile.combat.Totem;
import Exile.combat.Warcry;
import Engine.Cooldown;
import Engine.Facing;

import java.util.List;
import java.util.Random;

// A monster with simple behaviour:
//   idle   until the player comes within notice range,
//   chase  the player: straight at it when nothing is in the way, else along a route
//          around walls and objects (found again every half second),
//   attack when in reach: the blow lands part-way through the swing, and only hits if
//          the player is still in reach and in front; then waits before swinging again,
//   gives up the chase if the player gets far away.
// Big hits make it flinch (which interrupts its swing); at 0 life it dies.
// A monster can be normal, magic or rare (MonsterModifiers): magic and rare ones have
// modifiers and the bonuses of their rarity.
public class Monster extends Creature implements Damageable {
    // By default a Drowned zombie of the Twilight Strand: its life, damage, attack time and
    // experience come from the game's tables for its level (MonsterStats). A Drowned of another
    // kind line (the Drowned of the Coast) is made with its key; other monsters (Hillock) change
    // them in their constructor.
    public static final String KIND = "Drowned";
    // The Drowned of The Coast and The Tidal Island (MonsterVarieties r1207 ZombieDrowned1): the
    // Strand's model, twice its damage.
    public static final String COAST_KIND = "Drowned of the Coast";
    // Level of the Twilight Strand, for monsters a capture scenario places there.
    private static final int STRAND_LEVEL = 1;
    private final int level;
    protected double maximumLife;
    protected double minDamage;
    protected double maxDamage;
    protected double noticeRange = 520;
    protected double giveUpRange = 1100;
    protected double attackReach = 70;
    // How far in front the blow reaches when it lands (a little more than to start it).
    protected double hitReach = 95;
    // Fraction of the swing at which the blow lands.
    protected double hitMoment = 0.55;
    // Updates from the start of one swing to the next, for a normal monster.
    protected int attackTime;
    // Monsters keep this far apart from each other and from the player.
    protected double spacing = 46;
    // Experience a kill gives, before the penalty for a level far from the player's.
    protected double experience;
    // Evasion rating of a level 1 monster (DefaultMonsterStats level 1: Evasion 67).
    protected double evasion = 67;
    // Accuracy and armour from the tables (MonsterStats; a level 1 Drowned: 14 and 0).
    private double accuracy;
    private double armour;
    // Its kind line (MonsterStats): its numbers, and those its rarity's bonuses apply to.
    private MonsterStats.Kind kind;
    // The stun threshold reduction (percent) of the hit being taken (0 between hits).
    private double hitStunThresholdReduction;
    // True for a monster that never drops a random item (the Hungry Corpse); what the others
    // drop is MonsterDrops' roll.
    protected boolean dropsNothing;
    // Same as the path finder's grid, so every route it finds is wide enough.
    private static final double BODY_RADIUS = 12;
    private static final double UPDATES_PER_SECOND = 60;
    // Energy shield (Resplendent): starts recharging 2 s after the last hit, at 33.3% of
    // its maximum per second (PoE 1 base values, poewiki "Energy shield"; not in the tables).
    private static final double SHIELD_DELAY_SECONDS = 2;
    private static final double SHIELD_RECHARGE_PER_SECOND = 1 / 3.0;

    // Rarity and modifiers (normal monsters have none); see MonsterModifiers.
    private Rarity rarity = Rarity.NORMAL;
    private final List<MonsterMod> modifiers = new java.util.ArrayList<>();
    private String rareName;
    // Values before the rarity bonus, for checks (not rounded): base life, and life with
    // the modifiers.
    private double baseLife;
    private double lifeBeforeRarity;
    private double damageMultiplier = 1;
    private double attackSpeed = 1;
    // Defences from modifiers (percent).
    private double physicalReduction;
    private double fireResistance;
    private double coldResistance;
    private double lightningResistance;
    // Share of its physical damage added as each element (percent).
    private double addedFire;
    private double addedCold;
    private double addedLightning;
    private double maximumShield;
    private double shield;
    private int shieldDelayUpdates;
    private int updatesSinceHit;
    // Bleeding (Chance to Bleed). The numbers are not in the tables (reference F5: gameconstants
    // and stats hold none; T:buffdefinitions "bleeding" / "bleeding_moving" only say the damage is
    // higher while moving): poewiki's base values (https://www.poewiki.net/wiki/Bleeding),
    // unverified. Per second 70% of the hit's physical damage, for 5 s; +200% (x3) while the
    // target moves. Only the strongest bleed counts: a weaker one is ignored.
    public static final double BLEED_SHARE_PER_SECOND = 0.70;
    public static final double BLEED_SECONDS = 5;
    public static final double BLEED_MOVING_MULTIPLIER = 3;
    private final Bleed bleedAilment = new Bleed();
    private boolean movingNow;
    private double lastX;
    private double lastY;
    // Ignite (Burning Arrow's chance to ignite), the second damage over time. Not in the tables (T:buffdefinitions
    // r0 `ignited` holds only its text; gameconstants nothing): PoE 1's base from the wiki
    // (https://www.poewiki.net/wiki/Ignite, 3.19), unverified: per second 90% of the igniting hit's fire damage,
    // for 4 s, reduced by the monster's fire resistance as fire damage over time. As the bleed, only the strongest
    // ignite burns: a weaker one is ignored, a stronger one replaces it (its time starts again).
    public static final double IGNITE_SHARE_PER_SECOND = 0.90;
    public static final double IGNITE_SECONDS = 4;
    private final Ignite igniteAilment = new Ignite();
    // Poison (Viper Strike, Chance to Poison Support), the third damage over time and the first that stacks.
    // Not in the tables (reference F5: the stats only name the chance and the duration): poewiki's base
    // (https://www.poewiki.net/wiki/Poison), unverified: per second 20% of the poisoning hit's physical and chaos
    // damage as dealt; each poison runs on its own timer and the damage per second is the sum of the running ones
    // (no limit on their number). A skill with no duration of its own poisons for POISON_BASE_SECONDS.
    public static final double POISON_SHARE_PER_SECOND = 0.20;
    public static final double POISON_BASE_SECONDS = 2;
    private final Poison poisonAilment = new Poison();
    // Chaos resistance (percent): the Drowned's type has none (T:monstertypes r91 Zombie -> T:monsterresistances r2
    // Cold1, ChaosNormal 0); a rare's modifiers may add some (base_chaos_damage_resistance_%).
    private double chaosResistance;
    private final double spawnX;
    private final double spawnY;

    // Largest search for a route (cells): enough to go around a cliff, cheap enough
    // for many monsters.
    private static final int SEARCH_CELLS = 3000;
    private static final int REPATH_UPDATES = 30;

    private final Random random;
    private Route route;
    // The instance the monster was placed in (set by AreaInstance), or null.
    private AreaInstance home;
    // Updates until the route is searched again.
    private final Cooldown repath = new Cooldown();
    private double life;
    private boolean chasing;
    private boolean hitDone;
    // Blows that came down (at hitMoment of a swing, hit or miss), for capture scenarios.
    private int blowCount;
    // Rest between two swings (counted from the start of a swing).
    private final Cooldown attackRest = new Cooldown();
    // What taunted it: the player's totem (Decoy Totem), while that totem stands, or the player for a
    // warcry's time (tauntUpdatesLeft above 0); null otherwise. A warcry's taunt still running is not
    // taken over by a totem; a warcry takes a monster from its totem.
    private Damageable taunter;
    private int tauntUpdatesLeft;
    // Taunted by Intimidating Cry: it takes more physical damage while that taunt lasts.
    private boolean intimidated;
    // What it is after now: the player, or its taunter. Chosen when it is free to decide, so a
    // swing already started still lands on what it was aimed at.
    private Damageable target;

    // A Drowned of the Twilight Strand.
    public Monster(double feetX, double feetY, long seed) {
        this(feetX, feetY, seed, STRAND_LEVEL);
    }

    // A Drowned of the Twilight Strand of an area of this level.
    public Monster(double feetX, double feetY, long seed, int level) {
        this(feetX, feetY, seed, level, KIND);
    }

    // A Drowned of a kind line of monster_stats.txt (KIND, COAST_KIND) of an area of this level:
    // the same sprite sheets, that kind's numbers.
    public Monster(double feetX, double feetY, long seed, int level, String kind) {
        this(feetX, feetY, seed, level, ZOMBIE_SHEETS, kind);
    }

    // sheets: one sprite sheet per Creature.State. The subclass sets its own numbers (useStats).
    protected Monster(double feetX, double feetY, long seed, int level, String[] sheets) {
        this(feetX, feetY, seed, level, sheets, KIND);
    }

    private Monster(double feetX, double feetY, long seed, int level, String[] sheets, String kind) {
        super(feetX, feetY, sheets);
        this.level = level;
        spawnX = feetX;
        spawnY = feetY;
        useStats(MonsterStats.of(kind, level, Rarity.NORMAL));
        random = new Random(seed);
        // Spread the route searches of different monsters over different updates.
        repath.start(random.nextInt(REPATH_UPDATES));
    }

    // Takes its life, hit range, attack time and experience from the tables (another kind,
    // or a unique monster, calls this again in its constructor).
    protected void useStats(MonsterStats stats) {
        kind = stats.kind();
        baseLife = stats.baseLife();
        lifeBeforeRarity = baseLife;
        maximumLife = stats.maximumLife();
        minDamage = stats.minHit();
        maxDamage = stats.maxHit();
        damageMultiplier = stats.damageFactor();
        attackTime = stats.attackTimeUpdates();
        experience = stats.experience();
        accuracy = stats.accuracy();
        armour = stats.armour();
    }

    // The Drowned's blow reaches 25 px past where it starts its swing (70 / 95); the monsters with their own
    // reach keep that.
    private static final double BLOW_MARGIN = 25;

    // Takes its walking speed and reach from its kind line, and the share of its swing at which the blow lands
    // (its attack clip's contact over its length). Creature.WALK_SPEED's rule with its own MovementSpeed; a magic
    // monster's bonus goes on top later.
    protected void useMovementAndReach(MonsterStats stats, double blowMoment) {
        setSpeed(Player.BASE_SPEED * stats.kind().movementSpeed() / Player.BASE_SPEED_UNITS);
        attackReach = stats.kind().attackDistance() * Player.PIXELS_PER_UNIT;
        hitReach = attackReach + BLOW_MARGIN;
        hitMoment = blowMoment;
    }

    // One update of behaviour. crowd: the other monsters, to keep apart from.
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        fillLife();
        if (isDead()) {
            return;
        }
        rechargeShield();
        attackRest.tick();
        updateTaunt();
        if (getState() == State.ATTACK && target instanceof Totem && target.isDead()) {
            // A swing at a totem that is gone stops: there is nothing left to hit.
            setState(State.IDLE);
        }
        if (getState() == State.ATTACK) {
            Damageable aimed = target == null ? player : target;
            double dx = aimed.getFeetX() - getFeetX();
            double dy = aimed.getFeetY() - getFeetY();
            if (!hitDone && getStateProgress() >= hitMoment) {
                hitDone = true;
                blowCount++;
                landBlow(aimed, dx, dy, Math.hypot(dx, dy));
            }
            return;
        }
        if (!canAct()) {
            return;
        }
        // Free to decide: a taunted monster goes for its taunter (a totem, or the player after a
        // warcry), any other for the player.
        target = taunter != null ? taunter : player;
        double dx = target.getFeetX() - getFeetX();
        double dy = target.getFeetY() - getFeetY();
        double distance = Math.hypot(dx, dy);
        if (taunter != null && taunter != player) {
            chasing = true;
        } else {
            if (player.isDead()) {
                chasing = false;
                stop();
                return;
            }
            if (taunter == player) {
                // A warcry's taunt: it comes for the player however far it stands.
                chasing = true;
            } else if (!chasing && distance <= noticeRange) {
                chasing = true;
            } else if (chasing && distance > giveUpRange) {
                chasing = false;
            }
        }
        if (!chasing) {
            stop();
            return;
        }
        fight(target, ground, paths, crowd, dx, dy, distance);
    }

    // A standing totem near it taunts it (ZoneScene, each update): it attacks that totem until the
    // totem is gone. A monster already taunted keeps its taunter (another totem, or a warcry's).
    public void taunt(Damageable by) {
        if (!isDead() && (taunter == null || taunter.isDead())) {
            taunter = by;
            tauntUpdatesLeft = 0;
            intimidated = false;
        }
    }

    // A warcry taunts it for that many updates (Warcry.TAUNT_MILLIS): it attacks `by` (the player) for
    // that time, whatever held it before (a totem's taunt is replaced); intimidated: it takes more
    // physical damage meanwhile (Intimidating Cry).
    public void tauntFor(Damageable by, int updates, boolean intimidate) {
        if (isDead() || updates <= 0) {
            return;
        }
        taunter = by;
        tauntUpdatesLeft = updates;
        intimidated = intimidate;
        chasing = true;
    }

    // One update of the taunt: a warcry's runs out after its time, a totem's when the totem is gone.
    // Called by think; a capture scenario may call it alone.
    public void updateTaunt() {
        if (tauntUpdatesLeft > 0 && --tauntUpdatesLeft == 0) {
            endTaunt();
        }
        if (taunter != null && taunter.isDead()) {
            // The totem died or ran out (or the player taunting it died): back to the old rule.
            endTaunt();
        }
    }

    private void endTaunt() {
        taunter = null;
        tauntUpdatesLeft = 0;
        intimidated = false;
    }

    // What it is taunted by now (a totem, or the player during a warcry's taunt), or null.
    public Damageable getTaunter() {
        return taunter != null && !taunter.isDead() ? taunter : null;
    }

    // True while a warcry's taunt holds it (the marker over its head), and the updates it has left.
    public boolean isTauntedByWarcry() {
        return tauntUpdatesLeft > 0 && !isDead();
    }

    public int getTauntUpdatesLeft() {
        return isTauntedByWarcry() ? tauntUpdatesLeft : 0;
    }

    // True while Intimidating Cry's taunt holds it: physical damage it takes is raised.
    public boolean isIntimidated() {
        return intimidated && isTauntedByWarcry();
    }

    // What it went for at its last decision (the player, or a totem), or null before its first.
    public Damageable getTarget() {
        return target;
    }

    // What it does once it has noticed its target and is free to act: a melee monster swings
    // when in reach, else walks closer. (dx, dy): from its feet to the target's.
    protected void fight(Damageable target, Ground ground, PathFinder paths, List<Monster> crowd,
                         double dx, double dy, double distance) {
        if (distance <= attackReach) {
            face(Facing.fromVector(dx, dy));
            if (!startAttack()) {
                stop();
            }
            return;
        }
        walkToward(target.getFeetX(), target.getFeetY(), Math.min(getSpeed(), distance - attackReach + 1),
                ground, paths, crowd);
    }

    // True once its rest since the last attack is over (it may start another).
    protected boolean isRested() {
        return attackRest.isReady();
    }

    // Starts an attack if its rest since the last one is over; false if still resting.
    protected boolean startAttack() {
        if (!attackRest.isReady()) {
            return false;
        }
        chooseAttack();
        playAttack(attackAnimationRate());
        hitDone = false;
        attackRest.start(attackRestUpdates());
        return true;
    }

    // Speed of the attack animation: magic and rare monsters swing faster (their rarity's
    // attack speed bonus). A normal monster plays its swing at the game clip's own length
    // (the Drowned's: 1.2 s, 72 updates), then waits out the rest of its attack time
    // (MonsterVarieties r1219 AttackSpeed 2400 ms = 144 updates between two swings).
    public double attackAnimationRate() {
        return attackSpeed;
    }

    // One step toward a point: straight when nothing is in the way, else along a route around
    // walls and objects (searched again every half second). Stands still if every way is blocked.
    protected void walkToward(double x, double y, double step, Ground ground, PathFinder paths, List<Monster> crowd) {
        double stepX = x - getFeetX();
        double stepY = y - getFeetY();
        repath.tick();
        if (repath.isReady() && paths.takeSearch()) {
            repath.start(REPATH_UPDATES);
            route = paths.isClear(getFeetX(), getFeetY(), x, y) ? null
                    : new Route(paths.find(getFeetX(), getFeetY(), x, y, SEARCH_CELLS), x, y);
        }
        double[] waypoint = route == null ? null : route.next(getFeetX(), getFeetY());
        if (waypoint != null) {
            stepX = waypoint[0] - getFeetX();
            stepY = waypoint[1] - getFeetY();
            step = Math.min(getSpeed(), Math.hypot(stepX, stepY));
        }
        stepToward(stepX, stepY, step, ground, crowd);
    }

    // One step in a direction (gliding along what is in the way); stands still if blocked.
    protected boolean stepToward(double dx, double dy, double step, Ground ground, List<Monster> crowd) {
        if (ground.step(this, dx, dy, step, BODY_RADIUS, crowd, spacing)) {
            return true;
        }
        stop();
        return false;
    }

    // The moment the attack lands (hitMoment of the swing). A melee blow hits its target only
    // if still in reach and in front.
    public void landBlow(Damageable target, double dx, double dy, double distance) {
        // A totem gone during the swing takes nothing (the swing at the player keeps its old rule).
        if (target instanceof Totem && target.isDead()) {
            return;
        }
        double facingAngle = Math.toRadians(getFacing().degrees());
        boolean inFront = distance == 0
                || (dx * Math.cos(facingAngle) + dy * Math.sin(facingAngle)) / distance > 0.2;
        if (distance > hitReach || !inFront) {
            return;
        }
        // A player in the air (Leap Slam's jump) is out of a melee blow's way.
        if (target instanceof Player player && player.isInTheAir()) {
            player.dodgeBlowInTheAir();
            return;
        }
        // A blow in reach is an attack: it may miss (the target's evasion against its
        // accuracy). A miss does nothing at all. A totem can't evade: the blow always lands.
        boolean landed = attackLands(target);
        if (target instanceof Totem totem) {
            totem.countBlow(landed);
        }
        if (landed) {
            target.takeHit(rollHit(), random);
            // A flamewood totem answers the hit with Avenging Flame (Flamewood Support).
            if (target instanceof Totem totem) {
                totem.struckBy(this);
            }
        }
    }

    // Whether one of its attacks lands on this target: a totem is always hit (totems_cannot_evade),
    // anything else rolls against its evasion.
    public boolean attackLands(Damageable target) {
        return !target.canEvade() || rollsToHit(target);
    }

    // One roll of an attack of this monster against a target's evasion.
    public boolean rollsToHit(Damageable target) {
        return Defences.rolls(Defences.chanceToHit(accuracy, target.getEvasion()), random);
    }

    // One blow: its physical roll (in the table's range, then the rarity's damage factor, once,
    // kept to a tenth by MonsterStats.roundHit), and the elemental damage its modifiers add to it.
    public Damage rollHit() {
        double physical = MonsterStats.roundHit(
                (minDamage + random.nextDouble() * (maxDamage - minDamage)) * damageMultiplier);
        return new Damage(physical, physical * addedFire / 100, physical * addedCold / 100,
                physical * addedLightning / 100);
    }

    // A physical hit.
    public void takeDamage(double amount) {
        takeHit(Damage.physical(amount));
    }

    // A hit, its stun rolled with the monster's own random source.
    public void takeHit(Damage damage) {
        takeHit(damage, random);
    }

    // A hit whose skill lowers the stun threshold by this percent (Ground Slam: 25). Kept for
    // the one call, so a subclass's own takeHit (Hillock's) still runs.
    public void takeHit(Damage damage, Random random, double stunThresholdReduction) {
        hitStunThresholdReduction = stunThresholdReduction;
        try {
            takeHit(damage, random);
        } finally {
            hitStunThresholdReduction = 0;
        }
    }

    // Loses life after its defences (armour, physical damage reduction, resistances); its
    // energy shield, if any, is lost first. A hit may stun it by its share of the maximum
    // life (Defences.stunChance): it flinches, which interrupts a swing. At 0 it dies.
    @Override
    public void takeHit(Damage damage, Random random) {
        fillLife();
        double amount = afterDefences(damage);
        if (isDead() || amount <= 0) {
            return;
        }
        chasing = true;
        updatesSinceHit = 0;
        double absorbed = Math.min(shield, amount);
        shield -= absorbed;
        life -= amount - absorbed;
        if (life <= 0) {
            life = 0;
            die();
        } else if (canBeStunned() && Defences.rolls(Defences.stunChance(amount, maximumLife,
                hitStunThresholdReduction), random)) {
            setState(State.FLINCH);
        }
    }

    // Starts bleeding at this much damage per second (standing still) for BLEED_SECONDS, unless a
    // bleed at least as strong is running (no stacking: the strongest stays). True if it took.
    public boolean bleed(double perSecond) {
        if (isDead() || !bleedAilment.inflict(perSecond, (int) Math.round(BLEED_SECONDS * UPDATES_PER_SECOND))) {
            return false;
        }
        lastX = getFeetX();
        lastY = getFeetY();
        return true;
    }

    // The bleeds that took and the poison stacks added so far: the bleeding and poisoned looks (SkillEffects.
    // updateAilments) see a bleed replaced and a stack added by them. The look only.

    public int getBleedsTaken() {
        return bleedAilment.getTaken();
    }

    public int getPoisonStacksAdded() {
        return poisonAilment.getTaken();
    }

    // One update of bleeding, after the monster has moved: it moved if its feet changed place
    // since the last update. The damage ignores armour and resistances and never stuns; energy
    // shield goes first, as for a hit. Returns the life (and shield) lost.
    public double updateBleed() {
        if (!isBleeding()) {
            bleedAilment.end();
            return 0;
        }
        movingNow = getFeetX() != lastX || getFeetY() != lastY;
        lastX = getFeetX();
        lastY = getFeetY();
        return sufferFrom(bleedAilment);
    }

    // One update of a running ailment: its damage on this monster now is lost as damage over time
    // (loseOverTime), gathered for its floating number, and its time runs down; a monster it kills
    // carries it no more. Returns the life (and shield) lost.
    private double sufferFrom(Ailment ailment) {
        fillLife();
        double amount = ailment.damagePerSecondOn(this) / UPDATES_PER_SECOND;
        ailment.tick(amount);
        if (loseOverTime(amount)) {
            ailment.end();
        }
        return amount;
    }

    // One update's damage over time (a bleed's, an ignite's): energy shield first, as for a hit; no stun. True
    // when it killed.
    private boolean loseOverTime(double amount) {
        updatesSinceHit = 0;
        double absorbed = Math.min(shield, amount);
        shield -= absorbed;
        life -= amount - absorbed;
        if (life <= 0) {
            life = 0;
            die();
            return true;
        }
        return false;
    }

    // The bleed damage gathered for the floating number, once a second (or when the bleed
    // ends); 0 while it is still gathering.
    public double takeBleedNumber() {
        return bleedAilment.takeNumber(isBleeding());
    }

    // Starts burning at this much fire damage per second (before its fire resistance) for IGNITE_SECONDS, unless an
    // ignite at least as strong is burning (no stacking: the strongest stays). True if it took.
    public boolean ignite(double perSecond) {
        return !isDead() && igniteAilment.inflict(perSecond, (int) Math.round(IGNITE_SECONDS * UPDATES_PER_SECOND));
    }

    // The ignites that took so far: the ignited look (SkillEffects.updateAilments) sees a stronger one replacing the
    // burning one by it. The look only.

    public int getIgnitesTaken() {
        return igniteAilment.getTaken();
    }

    // One update of the ignite: its fire damage after the monster's fire resistance. Returns the life (and
    // shield) lost.
    public double updateIgnite() {
        if (!isIgnited()) {
            igniteAilment.end();
            return 0;
        }
        return sufferFrom(igniteAilment);
    }

    // The ignite's damage gathered for the floating number, once a second (or when it ends), as the bleed's.
    public double takeIgniteNumber() {
        return igniteAilment.takeNumber(isIgnited());
    }

    // Adds one poison stack of this much chaos damage per second for this many seconds; the stacks already
    // running go on unchanged (they add up). False on a dead monster or nothing to add.
    public boolean poison(double perSecond, double seconds) {
        return !isDead() && seconds > 0
                && poisonAilment.inflict(perSecond, (int) Math.round(seconds * UPDATES_PER_SECOND));
    }

    // One update of poison: the sum of the running stacks' damage (a stack's share was taken from the hit as
    // dealt, so no resistance again), lost as a bleed's is (energy shield first, no stun); then each stack's time
    // runs down and the ended ones are dropped. Returns the life (and shield) lost.
    public double updatePoison() {
        if (!isPoisoned()) {
            poisonAilment.end();
            return 0;
        }
        return sufferFrom(poisonAilment);
    }

    // The poison damage gathered for the floating number, once a second (or when the last stack ends), as the
    // bleed's.
    public double takePoisonNumber() {
        return poisonAilment.takeNumber(isPoisoned());
    }

    // A poisoned monster is drawn with a green haze over its body (the game tints the body green and puts a
    // poison icon on its life bar, reference F6; the project draws the haze, and the green tick numbers of
    // ZoneScene.updateBleeding). The haze is one soft oval made once and stretched over the standing body.
    // A monster carrying Hallowing Flame gets an orange haze the same way (its icon is by the life bar: Hud).
    @Override
    public void draw(Engine.Canvas canvas) {
        super.draw(canvas);
        if (!isPoisoned() && !hasHallowingFlame()) {
            return;
        }
        int height = getHeadHeight();
        int width = (int) Math.round(height * POISON_HAZE_WIDTH);
        int feetX = (int) Math.round(getFeetX());
        int feetY = (int) Math.round(getFeetY() - getLift());
        if (isPoisoned()) {
            canvas.drawImage(poisonHaze(), feetX - width / 2, feetY - height, width, height + POISON_HAZE_BELOW_FEET);
        }
        if (hasHallowingFlame()) {
            canvas.drawImage(flameHaze(), feetX - width / 2, feetY - height, width, height + POISON_HAZE_BELOW_FEET);
        }
    }

    // Hallowing Flame (Hallow Support; T:buffdefinitions r2705 hallowing_flame_debuff, its icon T:buffvisuals r2344): one
    // per monster, a new one starts its time again. The next attack hit it takes uses it up (ZoneScene.hitMonster);
    // death ends it (CancelOnDeath).
    public static final String HALLOWING_FLAME_PICTURE = "poe/skills/hallowing_flame.png";
    // The flame's orange (the game's flame is orange-gold, reference F6: the project's colour).
    private static final java.awt.Color FLAME_ORANGE = new java.awt.Color(255, 150, 40);
    private int hallowingFlameUpdatesLeft;
    private static java.awt.image.BufferedImage flameHazeImage;

    // Puts Hallowing Flame on it for this long (ms), or starts its time again. Nothing on a dead monster.
    public void inflictHallowingFlame(int millis) {
        if (isDead() || millis <= 0) {
            return;
        }
        hallowingFlameUpdatesLeft = (int) Math.round(millis * UPDATES_PER_SECOND / 1000);
    }

    // Uses the flame up (the attack hit it boosts); false when it had none.
    public boolean consumeHallowingFlame() {
        if (!hasHallowingFlame()) {
            return false;
        }
        hallowingFlameUpdatesLeft = 0;
        return true;
    }

    // One update of the flame's time (ZoneScene, every monster of the zone each update).
    public void updateHallowingFlame() {
        if (hallowingFlameUpdatesLeft > 0) {
            hallowingFlameUpdatesLeft--;
        }
    }

    public boolean hasHallowingFlame() {
        return hallowingFlameUpdatesLeft > 0 && !isDead();
    }

    public double getHallowingFlameSecondsLeft() {
        return hasHallowingFlame() ? hallowingFlameUpdatesLeft / UPDATES_PER_SECOND : 0;
    }

    private static java.awt.image.BufferedImage flameHaze() {
        if (flameHazeImage == null) {
            flameHazeImage = haze(FLAME_ORANGE);
        }
        return flameHazeImage;
    }

    // A soft oval of this colour, strongest in the middle (the haze over a poisoned or flamed body).
    private static java.awt.image.BufferedImage haze(java.awt.Color colour) {
        int size = 64;
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size, size,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        java.awt.Color middle = new java.awt.Color(colour.getRed(), colour.getGreen(), colour.getBlue(),
                POISON_HAZE_ALPHA);
        java.awt.Color edge = new java.awt.Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 0);
        graphics.setPaint(new java.awt.RadialGradientPaint(size / 2f, size / 2f, size / 2f,
                new float[]{0f, 1f}, new java.awt.Color[]{middle, edge}));
        graphics.fillRect(0, 0, size, size);
        graphics.dispose();
        return image;
    }

    // The haze's width as a share of the body's height, and how far it reaches below the feet (px).
    private static final double POISON_HAZE_WIDTH = 0.6;
    private static final int POISON_HAZE_BELOW_FEET = 8;
    // Poison's green (the project's colour, ZoneScene.POISON_TEXT), strongest in the middle of the oval.
    private static final java.awt.Color POISON_GREEN = PlayerCombat.POISON_TEXT;
    private static final int POISON_HAZE_ALPHA = 120;
    private static java.awt.image.BufferedImage poisonHazeImage;

    private static java.awt.image.BufferedImage poisonHaze() {
        if (poisonHazeImage == null) {
            poisonHazeImage = haze(POISON_GREEN);
        }
        return poisonHazeImage;
    }

    // A dead monster is no longer poisoned.
    public boolean isPoisoned() {
        return poisonAilment.isRunning() && !isDead();
    }

    // Test hooks: the running stacks, their summed damage per second, one stack's damage per second and seconds
    // left (in the order they were added, the oldest first).
    public int getPoisonStacks() {
        return isPoisoned() ? poisonAilment.getStacks() : 0;
    }

    public double getPoisonDamagePerSecond() {
        return isPoisoned() ? poisonAilment.damagePerSecondOn(this) : 0;
    }

    public double getPoisonStackPerSecond(int stack) {
        return stack < getPoisonStacks() ? poisonAilment.getStackPerSecond(stack) : 0;
    }

    public double getPoisonStackSecondsLeft(int stack) {
        return stack < getPoisonStacks() ? poisonAilment.getStackUpdatesLeft(stack) / UPDATES_PER_SECOND : 0;
    }

    // A dead monster no longer burns.
    public boolean isIgnited() {
        return igniteAilment.isRunning() && !isDead();
    }

    // Test hooks: the ignite's damage per second after fire resistance, before it, and the seconds left.
    public double getIgniteDamagePerSecond() {
        return isIgnited() ? igniteAilment.damagePerSecondOn(this) : 0;
    }

    public double getFireResistance() {
        return fireResistance;
    }

    public double getIgniteBasePerSecond() {
        return isIgnited() ? igniteAilment.perSecond() : 0;
    }

    public double getIgniteSecondsLeft() {
        return isIgnited() ? igniteAilment.getUpdatesLeft() / UPDATES_PER_SECOND : 0;
    }

    // A dead monster no longer bleeds.
    public boolean isBleeding() {
        return bleedAilment.isRunning() && !isDead();
    }

    // Test hooks: the bleed's damage per second now (x3 while moving), standing still, the
    // seconds left, and whether the monster moved in the last update.
    public double getBleedDamagePerSecond() {
        return isBleeding() ? bleedAilment.damagePerSecondOn(this) : 0;
    }

    public double getBleedBasePerSecond() {
        return isBleeding() ? bleedAilment.perSecond() : 0;
    }

    public double getBleedSecondsLeft() {
        return isBleeding() ? bleedAilment.getUpdatesLeft() / UPDATES_PER_SECOND : 0;
    }

    public boolean isMovingNow() {
        return movingNow;
    }

    // Test hook: an armour rating for a capture scenario.
    public void setArmour(double armour) {
        this.armour = armour;
    }

    // A stun that doesn't depend on the hit's size (Leap Slam's slam on a monster on full life), `times`
    // as long as the usual one (the flinch). True if it took (not while it can't be stunned, nor dead).
    public boolean stunFor(double times) {
        if (isDead() || !canBeStunned()) {
            return false;
        }
        playStun(times);
        return true;
    }

    // True while its life is full (before a hit: a slam's always-stun rule looks at it).
    public boolean isOnFullLife() {
        fillLife();
        return life >= maximumLife - 1e-9;
    }

    // False while a hit must not interrupt what it is doing (Hillock pulling his sword out).
    protected boolean canBeStunned() {
        return true;
    }

    // What is left of a hit after its defences: armour first, then the physical damage
    // reduction of its modifiers (Carapaced) on the physical part; resistances on the rest.
    // Intimidated (Intimidating Cry's taunt), the physical part is raised by 10 %.
    public double afterDefences(Damage damage) {
        return physicalAfterDefences(damage)
                + damage.fire() * (1 - fireResistance / 100)
                + damage.cold() * (1 - coldResistance / 100)
                + damage.lightning() * (1 - lightningResistance / 100)
                + chaosAfterResistance(damage);
    }

    // The physical part of a hit after armour, physical damage reduction and Intimidating Cry, and the chaos part
    // after chaos resistance (the two parts afterDefences adds up): what a poison takes its share of.
    public double physicalAfterDefences(Damage damage) {
        double physical = damage.physical() * (1 - Defences.armourReduction(armour, damage.physical()));
        if (isIntimidated()) {
            physical *= 1 + Warcry.INTIMIDATED_DAMAGE_TAKEN / 100.0;
        }
        return physical * (1 - physicalReduction / 100);
    }

    public double chaosAfterResistance(Damage damage) {
        return damage.chaos() * (1 - chaosResistance / 100);
    }

    public double getChaosResistance() {
        return chaosResistance;
    }

    // Chance (0 to 1) that an attack with this accuracy hits it (Defences.chanceToHit).
    public double chanceToBeHit(double accuracy) {
        return Defences.chanceToHit(accuracy, evasion);
    }

    // Makes it magic or rare (called once, when it spawns): its modifiers and the bonuses
    // of its rarity change its life, damage, speed, defences and experience.
    void becomeRarity(Rarity rarity, MonsterModifiers.RarityRules rules, List<MonsterMod> mods, String rareName) {
        this.rarity = rarity;
        this.rareName = rareName;
        modifiers.clear();
        modifiers.addAll(mods);
        MonsterStats stats = MonsterStats.of(kind.name(), level, rarity);
        double increasedLife = 0;
        double increasedEvasion = 0;
        double shieldShare = 0;
        double shieldDelayFaster = 0;
        for (MonsterMod mod : mods) {
            increasedLife += mod.get("maximum_life_+%");
            increasedEvasion += mod.get("evasion_rating_+%");
            physicalReduction += mod.get("base_additional_physical_damage_reduction_%");
            fireResistance += mod.get("base_fire_damage_resistance_%");
            coldResistance += mod.get("base_cold_damage_resistance_%");
            lightningResistance += mod.get("base_lightning_damage_resistance_%");
            chaosResistance += mod.get("base_chaos_damage_resistance_%");
            addedFire += mod.get("physical_damage_%_to_add_as_fire");
            addedCold += mod.get("physical_damage_%_to_add_as_cold");
            addedLightning += mod.get("physical_damage_%_to_add_as_lightning");
            shieldShare += mod.get("maximum_life_%_to_add_as_maximum_energy_shield");
            shieldDelayFaster += mod.get("energy_shield_delay_-%");
        }
        lifeBeforeRarity = baseLife * (1 + increasedLife / 100);
        maximumLife = stats.maximumLife(increasedLife);
        evasion *= 1 + increasedEvasion / 100;
        maximumShield = maximumLife * shieldShare / 100;
        shieldDelayUpdates = (int) Math.round(SHIELD_DELAY_SECONDS / (1 + shieldDelayFaster / 100) * UPDATES_PER_SECOND);
        experience = stats.experience();
        attackSpeed = stats.attackSpeed();
        damageMultiplier = stats.damageFactor();
        setSpeed(getSpeed() * (1 + rules.movement() / 100));
        if (!isDead()) {
            life = maximumLife;
            shield = maximumShield;
        }
    }

    private void rechargeShield() {
        if (maximumShield <= 0 || shield >= maximumShield) {
            return;
        }
        if (++updatesSinceHit >= shieldDelayUpdates) {
            shield = Math.min(maximumShield, shield + maximumShield * SHIELD_RECHARGE_PER_SECOND / UPDATES_PER_SECOND);
        }
    }

    // Updates until it may swing again, counted from the start of this swing.
    protected int attackRestUpdates() {
        return (int) Math.round(attackTime / attackSpeed);
    }

    // Called just before each swing: a monster with several attacks picks one here.
    protected void chooseAttack() {
    }

    // Puts the projectiles it fired this update into the zone (after it thinks). A melee
    // monster fires none.
    public void releaseShots(SkillEffects effects) {
    }

    // The life starts full once the kind has set its maximum (first update).
    private void fillLife() {
        if (life == 0 && !isDead()) {
            life = maximumLife;
        }
    }

    // Back to full life (Hillock once he has pulled his sword out).
    public void refillLife() {
        if (!isDead()) {
            life = maximumLife;
        }
    }

    // An act boss heals when the player dies (Mods BossHealOnPlayerDeath, row 4167, stat
    // heal_aura_owner_%_max_life_on_death; the table gives no amount, the wiki says to
    // full). Its energy shield, if any, comes back too. Nothing else about it changes.
    public void healOnPlayerDeath() {
        refillLife();
        if (!isDead()) {
            shield = maximumShield;
        }
    }

    // Set-up of scripted runs: a monster with a chosen life total, one that never notices the
    // player (range 0), one that drops nothing.
    public void setMaximumLife(double value) {
        maximumLife = value;
    }

    public void setNoticeRange(double value) {
        noticeRange = value;
    }

    public void setDropsNothing(boolean value) {
        dropsNothing = value;
    }

    public double getNoticeRange() {
        return noticeRange;
    }

    public double getAttackReach() {
        return attackReach;
    }

    public double getHitReach() {
        return hitReach;
    }

    public double getMaximumLife() {
        return maximumLife;
    }

    // Name shown on its name plate (rares: their own name) or over a boss's life bar.
    public String getName() {
        return rareName != null ? rareName : getTypeName();
    }

    // The kind of monster (MonsterVarieties.Name), shown under a rare's own name.
    public String getTypeName() {
        return kind.shownName();
    }

    // Its kind line of monster_stats.txt (key, variety, numbers): which Drowned it is, as the
    // shown name doesn't tell the Strand's from the Coast's.
    public MonsterStats.Kind getKind() {
        return kind;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public List<MonsterMod> getModifiers() {
        return java.util.Collections.unmodifiableList(modifiers);
    }

    public List<String> getModifierNames() {
        List<String> names = new java.util.ArrayList<>();
        for (MonsterMod mod : modifiers) {
            names.add(mod.name());
        }
        return names;
    }

    // Life from the tables before the rarity bonus and modifiers (not rounded).
    public double getBaseLife() {
        return baseLife;
    }

    // Maximum life with its modifiers but before the rarity bonus (not rounded).
    public double getLifeBeforeRarity() {
        return lifeBeforeRarity;
    }

    public int getLevel() {
        return level;
    }

    // Updates between the starts of two swings of a normal monster of its kind.
    public int getAttackTime() {
        return attackTime;
    }

    // Updates between the starts of two swings (with its rarity's attack speed).
    public int getAttackRestUpdates() {
        return attackRestUpdates();
    }

    public int getBlowCount() {
        return blowCount;
    }

    public double getHitMoment() {
        return hitMoment;
    }

    public double getEnergyShield() {
        return shield;
    }

    public double getMaximumEnergyShield() {
        return maximumShield;
    }

    @Override
    public double getEvasion() {
        return evasion;
    }

    @Override
    public double getArmour() {
        return armour;
    }

    public double getAccuracy() {
        return accuracy;
    }

    @Override
    public double getFullLife() {
        return maximumLife;
    }

    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    public double getAttackSpeed() {
        return attackSpeed;
    }

    public double getMinDamage() {
        return minDamage;
    }

    public double getMaxDamage() {
        return maxDamage;
    }

    public double getPhysicalReduction() {
        return physicalReduction;
    }

    // Fire, cold and lightning resistance (percent).
    public double[] getResistances() {
        return new double[]{fireResistance, coldResistance, lightningResistance};
    }

    // Test hook: a fire resistance (percent) for a capture scenario.
    public void setFireResistance(double percent) {
        fireResistance = percent;
    }

    // Share of its physical damage added as fire, cold and lightning (percent).
    public double[] getAddedElements() {
        return new double[]{addedFire, addedCold, addedLightning};
    }

    // Where it was placed when the instance was made.
    public double getSpawnX() {
        return spawnX;
    }

    public double getSpawnY() {
        return spawnY;
    }

    // Unique monsters (bosses): a life bar at the top of the screen, more loot.
    public boolean isUnique() {
        return false;
    }

    public boolean isChasing() {
        return chasing;
    }

    public void setHome(AreaInstance home) {
        this.home = home;
    }

    protected AreaInstance getHome() {
        return home;
    }

    public Random getRandom() {
        return random;
    }

    @Override
    public double getLife() {
        fillLife();
        return life;
    }

    public double getExperience() {
        return experience;
    }

    public boolean dropsNothing() {
        return dropsNothing;
    }
}
