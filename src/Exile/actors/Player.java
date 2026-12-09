package Exile.actors;

import Exile.combat.ActiveSkill;
import Exile.items.BaseData;
import Exile.combat.Buff;
import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.combat.Dash;
import Exile.combat.Defences;
import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.GameRandom;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.combat.Modifier;
import Exile.effects.ParticlePlayer;
import Exile.combat.PlayerCombat;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Exile.audio.SoundEffects;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.combat.SupportedSkill;
import Exile.combat.Totem;
import Exile.items.VendorStock;
import Exile.combat.Warcry;
import Exile.world.ZoneScene;
import Engine.Cooldown;
import Engine.Facing;

import java.util.List;

// The player's character: a class, a level and a full set of stats, plus current life
// and mana. Every stat of the game is there (see Stat) so the skill tree and items can
// change any of them; the character panel shows the offence and defence ones (CharacterSheet).
public class Player extends Creature implements Damageable {
    private static final int UPDATES_PER_SECOND = 60;
    // World pixels per update at 100% movement speed: 420 px/s, 3.5 of the Marauder's
    // standing heights (120 px) a second, as the level 1 Marauder walks in gameplay video
    // (spec 079: YouTube EQYAeIBkVTA, about 440 px/s at 125 px tall). Was 4.5 (2.25 heights/s).
    public static final double BASE_SPEED = 7.0;
    // The player's base speed in the game files (metadata/characters/character.ot,
    // Pathfinding base_speed); a monster's is its MonsterVarieties MovementSpeed (the
    // Drowned's 8, row 1219), in the same unit: monsters walk at BASE_SPEED x theirs / 37.
    public static final int BASE_SPEED_UNITS = 37;
    // Base values every character has (PoE 1). Starting life, mana and attributes come
    // from the class's row of the Characters table (CharacterClass).
    private static final double LIFE_PER_LEVEL = 12;
    private static final double MANA_PER_LEVEL = 6;
    private static final double ACCURACY_PER_LEVEL = 2;
    private static final double BASE_EVASION = 15;
    private static final double EVASION_PER_LEVEL = 3;
    // Percent of maximum mana per second. The wiki gives 1.8, but the base is not in the
    // dumped tables (it lives in the character's .ot file), so the old value stays.
    private static final double MANA_REGENERATION = 1.75;
    private static final double MAXIMUM_RESISTANCE = 75;
    private static final double CRITICAL_MULTIPLIER = 150;
    // World pixels per game unit of distance (TODO rule R1, unverified: the tables don't give
    // the screen scale). Chosen so a Drowned's 8 units are its 70 px reach (Monster).
    public static final double PIXELS_PER_UNIT = 8.7;
    // Builds the skills from the gems socketed in equipped gear: every active gem with the
    // support gems linked to it that can support it (Decorator: each support wraps the
    // skill). The skill bar then follows (new skills get a free slot by themselves).
    // A gem whose requirements the character doesn't meet is switched off: an active gem keeps
    // its skill and skill bar slot but can't be used (isGemEnabled), a support isn't applied.
    public void refreshSkills() {
        skills.clear();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item == null) {
                continue;
            }
            for (java.util.List<Item.Socket> group : item.linkGroups()) {
                for (Item.Socket socket : group) {
                    Item gem = socket.getGem();
                    if (gem == null || gem.getBase().getGem().isSupport()) {
                        continue;
                    }
                    Skill skill = new ActiveSkill(gem);
                    for (Item.Socket other : group) {
                        Item support = other.getGem();
                        if (support != null && support.getBase().getGem().supports(skill.getTags())
                                && meetsGemRequirements(support)) {
                            skill = SupportedSkill.wrap(skill, support);
                        }
                    }
                    skills.add(skill);
                }
            }
        }
        followSkills();
        // After the auras: switching one on or off changes the stats.
        builtEquipment = equipment.getVersion();
        builtGems = Item.getGemChanges();
        builtStats = stats.getVersion();
        builtLevel = level;
    }

    // What follows the skills: the skill bar's slots, Ruthless's count and the auras.
    private void followSkills() {
        skillBar.refresh(skills);
        if (ruthlessGem != null && !hasRuthlessLinked(ruthlessGem)) {
            resetRuthless("Ruthless Support unlinked");
        }
        checkAuras();
    }

    // Called on every update: the skills are built again only if what they are built from has
    // changed since the last time (worn items, sockets and gems, the stats and level that gem
    // requirements are checked against). The skill bar, Ruthless and the auras are checked
    // every time, as they also follow the skill bar.
    public void refreshSkillsIfChanged() {
        if (builtEquipment != equipment.getVersion() || builtGems != Item.getGemChanges()
                || builtStats != stats.getVersion() || builtLevel != level) {
            refreshSkills();
        } else {
            followSkills();
        }
    }

    // The change counters refreshSkills last built the skills from.
    private int builtEquipment = -1;
    private int builtGems = -1;
    private int builtStats = -1;
    private int builtLevel = -1;

    // True if the gem works: always for a gem in the bag or on the ground; for a gem in a
    // socket of worn gear, when the character meets its level and attribute requirements.
    public boolean isGemEnabled(Item gem) {
        return !isSocketedInWornGear(gem) || meetsGemRequirements(gem);
    }

    private boolean meetsGemRequirements(Item gem) {
        return gem.areRequirementsIgnored() || Requirements.of(gem).isMetBy(this);
    }

    public boolean isSocketedInWornGear(Item gem) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item == null) {
                continue;
            }
            for (Item.Socket socket : item.getSockets()) {
                if (socket.getGem() == gem) {
                    return true;
                }
            }
        }
        return false;
    }

    // Testing: sets Strength, Dexterity and Intelligence to these totals (a "testing" flat
    // modifier makes up the difference from class, tree and gear); clearAttributes takes it off.
    public void setAttributesForTesting(int strength, int dexterity, int intelligence) {
        stats.removeSource(TESTING_ATTRIBUTES);
        stats.addAll(List.of(
                Modifier.flat(Stat.STRENGTH, strength - stats.getInt(Stat.STRENGTH), TESTING_ATTRIBUTES),
                Modifier.flat(Stat.DEXTERITY, dexterity - stats.getInt(Stat.DEXTERITY), TESTING_ATTRIBUTES),
                Modifier.flat(Stat.INTELLIGENCE, intelligence - stats.getInt(Stat.INTELLIGENCE), TESTING_ATTRIBUTES)));
        refreshSkills();
    }

    public void clearAttributesForTesting() {
        stats.removeSource(TESTING_ATTRIBUTES);
        refreshSkills();
    }

    // Testing: a flat resistance modifier (+30 % fire...); clearResistancesForTesting takes them off.
    public void addResistanceForTesting(Stat resistance, double percent) {
        stats.add(Modifier.flat(resistance, percent, TESTING_RESISTANCES));
    }

    public void clearResistancesForTesting() {
        stats.removeSource(TESTING_RESISTANCES);
    }

    private boolean hasRuthlessLinked(Item gem) {
        for (Skill skill : skills) {
            if (skill.getGem() == gem && skill.hasSupport(GemType.RUTHLESS)) {
                return true;
            }
        }
        return false;
    }

    // Ruthless Support's count: uses of the skill it is linked to (its active gem). Using
    // another skill, or unlinking the support, starts it again (spec 023).
    public void noteSkillUsed(Item gem) {
        if (ruthlessGem != null && gem != ruthlessGem) {
            resetRuthless("changed skill");
        }
    }

    // One more use of the skill of this gem; true if it is a ruthless blow (every third).
    public boolean countRuthlessUse(Item gem) {
        if (gem != ruthlessGem) {
            ruthlessGem = gem;
            ruthlessUses = 0;
        }
        ruthlessUses++;
        lastUseRuthless = ruthlessUses % GemType.RUTHLESS_EVERY == 0;
        return lastUseRuthless;
    }

    private void resetRuthless(String why) {
        System.out.println("Ruthless: counter reset from " + ruthlessUses + " to 0 (" + why + ")");
        ruthlessGem = null;
        ruthlessUses = 0;
        lastUseRuthless = false;
    }

    public int getRuthlessUses() {
        return ruthlessUses;
    }

    // True if the last use counted by Ruthless Support was a ruthless blow.
    public boolean wasLastUseRuthless() {
        return lastUseRuthless;
    }

    // Momentum Support: one more stack (up to `maxStacks`). The stacks are one buff: each use
    // renews its time for every stack held, so they end together `updates` after the last use
    // (the tables give the 1500 ms, not whether each stack keeps its own end: reference F6,
    // unverified; this reading lets a 0.8 s swing reach the 3 stacks). The buff's icon shows them.
    public void gainMomentumStack(int maxStacks, int updates) {
        momentumStacks = Math.min(maxStacks, momentumStacks + 1);
        momentumUpdatesLeft = updates;
        if (momentumBuff == null) {
            momentumBuff = new Buff(MOMENTUM_NAME, MOMENTUM_PICTURE, false, updates);
            addBuff(momentumBuff);
        }
        momentumBuff.setUpdatesLeft(updates);
        momentumBuff.setStacks(momentumStacks);
    }

    public int getMomentumStacks() {
        return momentumStacks;
    }

    // Test hooks: the updates until the stacks end, and the movement speed bonus running
    // after they ended (percent, 0 when none) with its updates left.
    public int getMomentumUpdatesLeft() {
        return momentumUpdatesLeft;
    }

    public int getMomentumSpeedBonus() {
        return momentumSpeedBuff == null ? 0 : momentumSpeedBonus;
    }

    public int getMomentumSpeedUpdatesLeft() {
        return momentumSpeedBuff == null ? 0 : momentumSpeedBuff.getUpdatesLeft();
    }

    // The stacks' time runs out: they all end, and the player gains increased movement speed
    // per stack removed (support_momentum_movement_speed_+%_per_stack_removed = 15) for the same
    // 1500 ms (the bonus's time is not in the rows: unverified reading).
    private void updateMomentum() {
        if (momentumStacks == 0 || --momentumUpdatesLeft > 0) {
            return;
        }
        removeBuff(momentumBuff);
        removeBuff(momentumSpeedBuff);
        momentumSpeedBonus = GemType.MOMENTUM_MOVEMENT_PER_STACK * momentumStacks;
        momentumSpeedBuff = new Buff(MOMENTUM_SPEED_NAME, MOMENTUM_SPEED_PICTURE, false,
                GemType.MOMENTUM_DURATION_MILLIS * UPDATES_PER_SECOND / 1000)
                .with(Stat.MOVEMENT_SPEED, Modifier.Type.INCREASED, momentumSpeedBonus);
        momentumSpeedBuff.setStacks(momentumStacks);
        addBuff(momentumSpeedBuff);
        momentumStacks = 0;
        momentumBuff = null;
    }

    private void removeBuff(Buff buff) {
        if (buff != null && buffs.remove(buff)) {
            stats.removeSource(buff.getSource());
        }
    }

    public java.util.List<Skill> getSkills() {
        return skills;
    }

    public SkillBar getSkillBar() {
        return skillBar;
    }

    // The name of a character made without the creation screen (capture runs that start in a zone).
    private static final String DEFAULT_NAME = "Exile";
    private String name = DEFAULT_NAME;
    private static final String TESTING_ATTRIBUTES = "testing:attributes";
    private static final String TESTING_RESISTANCES = "testing:resistances";
    private static final int LEVEL_UP_MESSAGE_UPDATES = 4 * UPDATES_PER_SECOND;
    // Share of the player's experience each socketed gem gets (poewiki Skill_gem; not in the
    // game's tables: unverified).
    public static final double GEM_EXPERIENCE_SHARE = 0.1;

    private final CharacterClass characterClass;
    private final Stats stats = new Stats();
    private final Inventory inventory = new Inventory();
    private final Equipment equipment = new Equipment(stats, this::getLevel);
    private final SkillBar skillBar = new SkillBar();
    // The skills given by the gems in equipped gear (rebuilt by refreshSkills).
    private final java.util.List<Skill> skills = new java.util.ArrayList<>();
    // Ruthless Support's count of uses, and the gem of the skill counted (null: none).
    private Item ruthlessGem;
    private int ruthlessUses;
    private boolean lastUseRuthless;
    // Momentum Support: the stacks held and the updates until they end, the movement speed
    // bonus after they ended; the two buffs that show them at the top left.
    private static final String MOMENTUM_NAME = "Momentum";
    private static final String MOMENTUM_SPEED_NAME = "Momentum Movement Speed";
    // The gem's support icon (T:grantedeffects r8770 SupportIcon GenericSupportEffectGreen.dds), and
    // the gem's own picture for the movement speed after the stacks end.
    private static final String MOMENTUM_PICTURE = "poe/skills/momentum.png";
    private static final String MOMENTUM_SPEED_PICTURE = "poe/gems/momentum.png";
    private int momentumStacks;
    private int momentumUpdatesLeft;
    private int momentumSpeedBonus;
    private Buff momentumBuff;
    private Buff momentumSpeedBuff;
    // Skills with a cooldown: one timer per skill (its active gem), made at its first use. A
    // skill whose cooldown does not recover during its buff (Steelskin) holds its timer while
    // that buff runs. A skill that just became ready flashes on the skill bar for a few updates.
    public static final String ON_COOLDOWN = "Skill is on cooldown";
    public static final int READY_FLASH_UPDATES = 6;
    private final java.util.Map<Item, Cooldown> cooldowns = new java.util.IdentityHashMap<>();
    private final java.util.Map<Item, Buff> cooldownHeldBy = new java.util.IdentityHashMap<>();
    private final java.util.Map<Item, Integer> readyFlashes = new java.util.IdentityHashMap<>();
    // Steelskin's guard: its buff (null when none is up), the damage it can still take, and the
    // share of each hit it takes. Each guarded hit is kept for ZoneScene's floating numbers.
    private static final String GUARD_PICTURE = "poe/skills/steelskin.png";
    private Buff guardBuff;
    private double guardLeft;
    private double guardShare;
    private double lastHitAbsorbed;
    private double lastHitLifeLost;
    private final java.util.List<double[]> guardedHits = new java.util.ArrayList<>();
    // Fortify (T:buffdefinitions r407 fortify: Name, Description; icon T:buffvisuals r423
    // Art/2DArt/BuffIcons/Fortify.dds): while it is up, each hit taken is multiplied by this
    // (fortify_damage_taken_when_hit_+%_final: the amount is not in the tables; 20% less is
    // poewiki's, unverified). A new Fortify renews the one up, it does not stack.
    public static final String FORTIFY_NAME = "Fortify";
    public static final String FORTIFY_DESCRIPTION = "You take less damage when hit";
    public static final String FORTIFY_PICTURE = "poe/skills/fortify.png";
    public static final double FORTIFY_DAMAGE_TAKEN = 0.80;
    private Buff fortifyBuff;
    // Hits taken while Fortified (their damage lowered by FORTIFY_DAMAGE_TAKEN), ever: each starts the hit flash.
    private int fortifiedHits;
    // Lifetap Support: the life spent by its skills since the last buff, the buff (T:buffdefinitions
    // r1853 lifetap_buff, CancelOnDeath; icon T:buffvisuals r1588 Art/2DArt/BuffIcons/LifeTapBuff.dds)
    // and the more damage (%) it gives. Its flask bonus (flask_life_to_recover_+%) is left out: the
    // amount is not in the tables. Neither is kept by the instance or the save.
    private static final String LIFETAP_PICTURE = "poe/skills/lifetap.png";
    private static final String LIFETAP_DESCRIPTION = "Skills supported by Lifetap deal more Damage";
    private double lifetapSpent;
    private double lifetapMoreDamage;
    private Buff lifetapBuff;
    // Arcane Surge Support: the mana paid for its spells since the last threshold, the buff
    // (T:buffdefinitions r895 arcane_surge: Name, Description, CancelOnDeath; icon T:buffvisuals r744
    // Art/2DArt/BuffIcons/ArcaneSurge.dds) and the more damage (%) its spells deal while it is on. The
    // game keeps the count per spell (r914 arcane_surge_mana_spent); this build keeps one total.
    private static final String ARCANE_SURGE_NAME = "Arcane Surge";
    private static final String ARCANE_SURGE_PICTURE = "poe/skills/arcane_surge.png";
    private static final String ARCANE_SURGE_DESCRIPTION =
            "You have increased Cast Speed and have increased Mana Regeneration rate.";
    private double arcaneSurgeSpent;
    private double arcaneSurgeMoreDamage;
    private Buff arcaneSurgeBuff;
    // The auras switched on (Vitality), by their active gem, in the order they went on: each one's
    // buff (lasting, with its life regeneration) and the gem level its buff was made for. Their
    // reservations add up (getReservedMana). A new aura only needs a gem type with reserve rows.
    public static final String NOT_ENOUGH_MANA = "Not enough mana";
    private final java.util.Map<Item, Aura> auras = new java.util.LinkedHashMap<>();
    // The totems the player has put down and still standing (Decoy Totem). One at a time: a new
    // one takes the oldest away (W:Totem, reference F6, unverified in the tables).
    public static final int TOTEM_LIMIT = 1;
    private final java.util.List<Totem> totems = new java.util.ArrayList<>();
    // Totems gone (killed, out of time, replaced) while their sink into the ground still plays.
    private final java.util.List<Totem> sinkingTotems = new java.util.ArrayList<>();
    // Endurance charges (gained from Enduring Cry here): how many the player holds, at most
    // MAX_ENDURANCE_CHARGES (3), all lost ENDURANCE_CHARGE_MILLIS after the last one gained (each gain
    // renews the time); each takes ENDURANCE_PHYSICAL_REDUCTION % off the physical damage of hits. The
    // three numbers are poewiki's (W:Endurance_charge; unverified: max_endurance_charges' base is not in
    // the rows read); their elemental resistances are left out (no resistance from charges yet). The
    // buff's name and icon: T:buffdefinitions endurance_charge "Endurance Charges", T:buffvisuals
    // endurance_charge Art/2DArt/BuffIcons/chargestr.dds. Kept while changing zones, not saved.
    public static final int MAX_ENDURANCE_CHARGES = 3;
    public static final int ENDURANCE_CHARGE_MILLIS = 10000;
    public static final int ENDURANCE_PHYSICAL_REDUCTION = 4;
    public static final String ENDURANCE_NAME = "Endurance Charges";
    public static final String ENDURANCE_PICTURE = "poe/skills/endurance_charge.png";
    private static final String ENDURANCE_DESCRIPTION = "Players gain additional Physical and Elemental Damage "
            + "Reduction for each Endurance Charge they have";
    private int enduranceCharges;
    private Buff enduranceBuff;
    // The warcries' buffs up now (null: none), and Intimidating Cry's empowered melee attacks left with
    // the updates until they are lost.
    private Buff enduringCryBuff;
    private Buff intimidatingCryBuff;
    private int empoweredAttacks;
    private int empowerUpdatesLeft;
    // The movement skill's run going on now, or null (startDash).
    private Dash dash;
    // How much further down the screen the player counts for the draw order while in the air, and
    // the melee blows that came then (they did nothing).
    private static final int AIR_DEPTH = 200;
    private int blowsPassedInTheAir;
    // Flask effects running.
    private final java.util.List<Recovery> recoveries = new java.util.ArrayList<>();
    // Timed effects running, in the order they started (their icons show in that order).
    private final java.util.List<Buff> buffs = new java.util.ArrayList<>();
    private final PassiveAllocation passives;
    private int level = 1;
    // Gold (TODO OD10): what vendors are paid with. Not an item: it takes no cell. A new
    // character has none; the save file keeps it (CharacterSave).
    private int gold;
    // Tarkleigh's stock for this character, made the first time his shop opens, then kept.
    private VendorStock weaponStock;
    // Total experience earned (the level follows it, see Experience).
    private long experience;
    // How long the "level up" message still shows.
    private final Cooldown levelUpMessage = new Cooldown();
    private double life;
    private double mana;
    // Stun rolls of the hits that come without a random source of their own.
    private final java.util.Random stunRandom = GameRandom.create("player stun");

    // The bow shot (spec 100): the class's attack1_bow animation of its model's rig.ast, rendered as
    // poe/<class>/<class>_attack_bow (only the Ranger's is rendered). Its timing is the game's: rig.amd's
    // attack1_bow lasts 1066 ms with its `contact` stage (the arrow leaving the bow) at 399 ms; the sheet keeps one
    // frame of every three of the 30 per second animation (100 ms a frame), so frame 4 shows the release. The
    // contact's position, in the model's units: 59.8 in front of the feet and 127.5 up (rig.amd's floats
    // [-6.29, -59.84, -127.50]; the model is 157.3 units tall, hunter.sm's bounding box -156.733..0.552).
    public static final double BOW_SHOT_MILLIS = 1066;
    public static final double BOW_RELEASE_MILLIS = 399;
    public static final double BOW_RELEASE_SHARE = BOW_RELEASE_MILLIS / BOW_SHOT_MILLIS;
    public static final int BOW_RELEASE_FRAME = 4;
    public static final double BOW_RELEASE_FORWARD_UNITS = 59.84;
    public static final double BOW_RELEASE_UP_UNITS = 127.50;
    public static final double MODEL_HEIGHT_UNITS = 157.285;
    // The weapon throw (spec 104, Spectral Throw): the Scion's throwfast_sword animation of adventurer/rig.ast, rendered
    // as poe/<class>/<class>_attack_throw (only the Scion's is rendered). rig.amd's throwfast_sword lasts 1000 ms with
    // its `contact` stage (the weapon leaving the hand) at 266 ms; at 100 ms a sheet frame, frame 3 shows the release
    // (2.66 rounded, as the bow's 3.99 is frame 4). The contact's position, in the model's units: 78.1 in front of
    // the feet and 108.4 up (rig.amd's floats [3.20, -78.10, -108.40]; adventurer.sm is 159.9 units tall, its bounding
    // box -159.923..0.006).
    public static final double THROW_MILLIS = 1000;
    public static final double THROW_RELEASE_MILLIS = 266;
    public static final double THROW_RELEASE_SHARE = THROW_RELEASE_MILLIS / THROW_MILLIS;
    public static final int THROW_RELEASE_FRAME = 3;
    public static final double THROW_RELEASE_FORWARD_UNITS = 78.10;
    public static final double THROW_RELEASE_UP_UNITS = 108.40;
    public static final double THROW_MODEL_HEIGHT_UNITS = 159.923;
    // The swing's animation, the bow shot's and the throw's (null: the class has no such sheet), and which one plays
    // now.
    private ActorSprite swingSprite;
    private ActorSprite bowShotSprite;
    private ActorSprite throwSprite;
    private boolean bowShot;
    private boolean throwShot;

    public Player(CharacterClass characterClass, double feetX, double feetY) {
        super(feetX, feetY, characterClass.getSheets());
        this.characterClass = characterClass;
        setAttackContact(ZoneScene.HIT_FRAME, PlayerCombat.HIT_MOMENT);
        stats.addAll(List.of(
                Modifier.flat(Stat.STRENGTH, characterClass.getStrength(), "class"),
                Modifier.flat(Stat.DEXTERITY, characterClass.getDexterity(), "class"),
                Modifier.flat(Stat.INTELLIGENCE, characterClass.getIntelligence(), "class"),
                Modifier.flat(Stat.MAXIMUM_LIFE, characterClass.getBaseLife(), "base"),
                Modifier.flat(Stat.MAXIMUM_MANA, characterClass.getBaseMana(), "base"),
                Modifier.flat(Stat.EVASION, BASE_EVASION, "base"),
                Modifier.flat(Stat.MANA_REGENERATION_PERCENT, MANA_REGENERATION, "base"),
                Modifier.flat(Stat.MAXIMUM_FIRE_RESISTANCE, MAXIMUM_RESISTANCE, "base"),
                Modifier.flat(Stat.MAXIMUM_COLD_RESISTANCE, MAXIMUM_RESISTANCE, "base"),
                Modifier.flat(Stat.MAXIMUM_LIGHTNING_RESISTANCE, MAXIMUM_RESISTANCE, "base"),
                Modifier.flat(Stat.MAXIMUM_CHAOS_RESISTANCE, MAXIMUM_RESISTANCE, "base"),
                Modifier.flat(Stat.CRITICAL_STRIKE_MULTIPLIER, CRITICAL_MULTIPLIER, "base"),
                Modifier.flat(Stat.ATTACK_SPEED, 100, "base"),
                Modifier.flat(Stat.CAST_SPEED, 100, "base"),
                Modifier.flat(Stat.MOVEMENT_SPEED, 100, "base")));
        passives = new PassiveAllocation(characterClass, stats);
        applyLevel();
        life = getMaximumLife();
        mana = getMaximumMana();
    }

    // Adds experience (from a kill); every level reached gives a passive skill point and,
    // as in PoE 1, fills life and mana.
    public void gainExperience(double amount) {
        if (amount <= 0) {
            return;
        }
        giveGemsExperience(amount * GEM_EXPERIENCE_SHARE);
        if (level >= Experience.MAXIMUM_LEVEL) {
            return;
        }
        experience += Math.round(amount);
        int reached = level;
        while (reached < Experience.MAXIMUM_LEVEL && experience >= Experience.forLevel(reached + 1)) {
            reached++;
        }
        if (reached > level) {
            passives.addPoints(reached - level);
            setLevel(reached);
            life = getMaximumLife();
            mana = getUnreservedMaximumMana();
            levelUpMessage.start(LEVEL_UP_MESSAGE_UPDATES);
            SoundEffects.fire("level_up");
        }
    }

    // Every gem in a socket of an equipped item (supports too) gets its share of a gain;
    // gems in the bag or on the ground get nothing.
    private void giveGemsExperience(double amount) {
        for (Item gem : socketedGems()) {
            gem.addGemExperience(amount);
        }
    }

    // The gems in the sockets of the equipped items, in slot and socket order.
    public java.util.List<Item> socketedGems() {
        java.util.List<Item> gems = new java.util.ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item == null) {
                continue;
            }
            for (Item.Socket socket : item.getSockets()) {
                if (socket.getGem() != null) {
                    gems.add(socket.getGem());
                }
            }
        }
        return gems;
    }

    // The socketed gems that can level up now (their "+" shows at the right of the screen).
    public java.util.List<Item> gemsToLevelUp() {
        java.util.List<Item> gems = socketedGems();
        gems.removeIf(gem -> !gem.canGemLevelUp(level));
        return gems;
    }

    // The click on a gem's "+": the gem goes up one level and the skills follow its numbers.
    public void levelUpGem(Item gem) {
        if (gem.canGemLevelUp(level)) {
            gem.levelUpGem();
            refreshSkills();
        }
    }

    // Testing: jumps straight to the next level (with its passive point).
    public void gainLevel() {
        if (level < Experience.MAXIMUM_LEVEL) {
            gainExperience(Experience.forLevel(level + 1) - experience);
        }
    }

    public long getExperience() {
        return experience;
    }

    // How far through the current level the character is, from 0 to 1.
    public double getLevelProgress() {
        if (level >= Experience.MAXIMUM_LEVEL) {
            return 1;
        }
        long from = Experience.forLevel(level);
        long to = Experience.forLevel(level + 1);
        return Math.max(0, Math.min(1, (double) (experience - from) / (to - from)));
    }

    public PassiveAllocation getPassives() {
        return passives;
    }

    // True while the "You have reached level N" message should show.
    public boolean isShowingLevelUp() {
        return !levelUpMessage.isReady();
    }

    @Override
    public void update() {
        super.update();
        levelUpMessage.tick();
        if (isDead()) {
            return;
        }
        recover();
        updateBuffs();
        updateLifetap();
        updateCooldowns();
        updateMomentum();
        updateTotems();
        updateWarcryBuffs();
        checkAuras();
        double perUpdate = 1.0 / UPDATES_PER_SECOND;
        life = Math.min(getMaximumLife(), life + (stats.get(Stat.LIFE_REGENERATION)
                + getMaximumLife() * stats.get(Stat.LIFE_REGENERATION_PERCENT) / 100) * perUpdate);
        // Mana comes back up to the unreserved part only (the reserved part can't be filled).
        mana = Math.min(getUnreservedMaximumMana(),
                mana + getMaximumMana() * stats.get(Stat.MANA_REGENERATION_PERCENT) / 100 * perUpdate);
    }

    // A hit, its stun rolled with the player's own random source.
    public void takeHit(Damage damage) {
        takeHit(damage, stunRandom);
    }

    // A blow that has landed: armour lowers the physical part, each element is reduced by
    // the player's resistance to it (up to its maximum), then the rest is lost as life.
    // Fortified, the player takes 20% less of what is left (a final multiplier). While a guard is
    // up (Steelskin), it takes its share of the rest, up to what it can still take.
    @Override
    public void takeHit(Damage damage, java.util.Random random) {
        // A blow that lands on the player sounds too (a miss never gets here).
        if (!isDead()) {
            SoundEffects.fire("hit_flesh", getFeetX(), getFeetY());
        }
        double amount = afterDefences(damage) * hitDamageTakenMultiplier();
        if (isFortified() && !isDead()) {
            // Counted for the look only: SkillEffects plays Fortify's hit flash (spec 093).
            fortifiedHits++;
        }
        double absorbed = absorbByGuard(amount);
        double lifeBefore = life;
        loseLife(amount - absorbed, random);
        lastHitAbsorbed = absorbed;
        lastHitLifeLost = lifeBefore - life;
        if (absorbed > 0) {
            guardedHits.add(new double[]{absorbed, lastHitLifeLost});
        }
    }

    // The guard's part of a hit (after armour and resistances): 70% of it, no more than the
    // guard can still take. All damage types alike (W:Steelskin; the stat says "Damage from Hits").
    // The guard ends once it has taken its limit.
    private double absorbByGuard(double amount) {
        if (guardBuff == null || isDead() || amount <= 0) {
            return 0;
        }
        double absorbed = Math.min(amount * guardShare, guardLeft);
        guardLeft -= absorbed;
        if (guardLeft <= 1e-9) {
            System.out.println("Guard: limit reached, the buff ends");
            removeBuff(guardBuff);
            guardBuff = null;
            guardLeft = 0;
        }
        return absorbed;
    }

    // What is left of a hit after the player's armour and resistances. Each endurance charge takes 4 %
    // more off the physical part after armour (additional physical damage reduction).
    public double afterDefences(Damage damage) {
        return damage.physical() * (1 - Defences.armourReduction(getArmour(), damage.physical()))
                * (1 - getEnduranceCharges() * ENDURANCE_PHYSICAL_REDUCTION / 100.0)
                + damage.fire() * (1 - resistance(Stat.FIRE_RESISTANCE, Stat.MAXIMUM_FIRE_RESISTANCE) / 100)
                + damage.cold() * (1 - resistance(Stat.COLD_RESISTANCE, Stat.MAXIMUM_COLD_RESISTANCE) / 100)
                + damage.lightning() * (1 - resistance(Stat.LIGHTNING_RESISTANCE, Stat.MAXIMUM_LIGHTNING_RESISTANCE) / 100);
    }

    private double resistance(Stat resistance, Stat maximum) {
        return Math.min(stats.get(resistance), stats.get(maximum));
    }

    // Loses life (no defences); at 0 the player dies.
    public void takeDamage(double amount) {
        loseLife(amount, stunRandom);
    }

    // A hit may stun by its share of the maximum life (Defences.stunChance): the flinch,
    // which stops the player for a moment.
    private void loseLife(double amount, java.util.Random random) {
        if (isDead() || amount <= 0) {
            return;
        }
        life = Math.max(0, life - amount);
        if (life == 0) {
            die();
        } else if (Defences.rolls(Defences.stunChance(amount, getMaximumLife()), random) && !isInTheAir()) {
            flinch();
        }
    }

    @Override
    public double getEvasion() {
        return stats.get(Stat.EVASION);
    }

    @Override
    public double getArmour() {
        return stats.get(Stat.ARMOUR);
    }

    @Override
    public double getFullLife() {
        return getMaximumLife();
    }

    // The extracted death animation facing straight down never falls (its row in
    // marauder_death.png stays upright to the last frame; the seven other directions end
    // lying flat), so a death facing down plays the down-left one: the body lies down.
    @Override
    public void die() {
        if (!isDead() && getFacing() == Facing.DOWN) {
            face(Facing.DOWN_LEFT);
        }
        super.die();
        // The flask buff is cancelled by death (BuffDefinitions flask_utility_sprint:
        // CancelOnDeath); no buff of this game outlives it. Auras go off too (reference F9).
        if (!auras.isEmpty()) {
            System.out.println("Aura: " + auraNames() + " switched off: the player died");
        }
        clearBuffs();
    }

    public String getName() {
        return name;
    }

    // The name typed on the creation screen.
    public void setName(String name) {
        this.name = name;
    }

    // Comes back to life at (x, y) with full life and mana. Flask charges and experience
    // stay as they are (no experience is lost on death in Acts 1 to 5).
    public void respawn(double x, double y) {
        dash = null;
        placeAt(x, y);
        revive();
        recoveries.clear();
        clearBuffs();
        life = getMaximumLife();
        mana = getUnreservedMaximumMana();
    }

    // Damage of one melee hit: the weapon's roll (or bare hands) times the player's
    // physical and melee physical damage modifiers.
    public double rollMeleeDamage(java.util.Random random) {
        return rollBaseAttackDamage(random) * stats.multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
    }

    // The weapon's (or bare hands') roll alone, before any of the player's modifiers (the
    // weapon's own local modifiers and quality are in it).
    public double rollBaseAttackDamage(java.util.Random random) {
        double min = getExactAttackMinDamage();
        double max = getExactAttackMaxDamage();
        return min + random.nextDouble() * (max - min);
    }

    // The main hand weapon, or null when the player fights with bare hands.
    private Item mainHandWeapon() {
        Item weapon = equipment.get(EquipmentSlot.MAIN_HAND);
        return weapon != null && weapon.getBase().getAttackTimeMillis() > 0 ? weapon : null;
    }

    // The main hand's item class (T:itemclasses Id, as item_bases.txt has it: "One Hand Mace"),
    // or "Unarmed" with bare hands, for skills that only work with some weapons.
    public static final String UNARMED_CLASS = "Unarmed";

    public String getWeaponClass() {
        Item weapon = mainHandWeapon();
        BaseData data = weapon == null ? null : weapon.getBase().getData();
        return data == null ? UNARMED_CLASS : data.itemClass();
    }

    // The bow shot's sheet is loaded with the others, so the first shot loads nothing.
    @Override
    public void load(java.awt.Color light) {
        super.load(light);
        swingSprite = getSprite(State.ATTACK);
        String sheet = characterClass.getBowShotSheet();
        bowShotSprite = sheet == null ? null : new ActorSprite(sheet, light);
        String throwSheet = characterClass.getThrowSheet();
        throwSprite = throwSheet == null ? null : new ActorSprite(throwSheet, light);
        bowShot = false;
        throwShot = false;
    }

    @Override
    public java.util.Set<String> getSheetKeys() {
        java.util.Set<String> keys = super.getSheetKeys();
        for (String sheet : new String[]{characterClass.getBowShotSheet(), characterClass.getThrowSheet()}) {
            if (sheet != null) {
                keys.add(ActorSprite.sheetKey(sheet, getLight()));
            }
        }
        return keys;
    }

    // The next attack plays the bow shot (true; only when the class has its sheet) or the swing: its animation and
    // the moment its blow lands or its arrow leaves.
    public void useBowShot(boolean bow) {
        useAttackSheet(bow, false);
    }

    // The next attack plays the bow shot, the weapon throw (each only when the class has its sheet) or the swing: its
    // animation and the moment its blow lands, its arrow leaves or its weapon is thrown.
    public void useAttackSheet(boolean bow, boolean thrown) {
        boolean wantBow = bow && bowShotSprite != null;
        boolean wantThrow = !wantBow && thrown && throwSprite != null;
        if ((wantBow == bowShot && wantThrow == throwShot) || swingSprite == null || getState() == State.ATTACK) {
            return;
        }
        bowShot = wantBow;
        throwShot = wantThrow;
        useSprite(State.ATTACK, bowShot ? bowShotSprite : throwShot ? throwSprite : swingSprite);
        if (bowShot) {
            setAttackContact(BOW_RELEASE_FRAME, BOW_RELEASE_SHARE);
        } else if (throwShot) {
            setAttackContact(THROW_RELEASE_FRAME, THROW_RELEASE_SHARE);
        } else {
            setAttackContact(ZoneScene.HIT_FRAME, PlayerCombat.HIT_MOMENT);
        }
    }

    public boolean isBowShot() {
        return bowShot;
    }

    public boolean hasBowShotSheet() {
        return bowShotSprite != null;
    }

    public boolean isThrowShot() {
        return throwShot;
    }

    public boolean hasThrowSheet() {
        return throwSprite != null;
    }

    // The share of the attack's time at which its blow lands (or its arrow leaves the bow, or its weapon the hand).
    public double getAttackMoment() {
        return bowShot ? BOW_RELEASE_SHARE : throwShot ? THROW_RELEASE_SHARE : PlayerCombat.HIT_MOMENT;
    }

    // How far above the feet the thrown weapon leaves the hand, world px (the contact's height as a share of the model's
    // height, times the standing picture's height, as the bow's).
    public double getThrowReleaseLift() {
        return THROW_RELEASE_UP_UNITS / THROW_MODEL_HEIGHT_UNITS * getHeadHeight();
    }

    // How far above the feet the arrow leaves the bow, in world px: the contact's height as a share of the model's
    // height, times the standing picture's height (getHeadHeight), so it sits on the drawn hand at any scale.
    public double getBowReleaseLift() {
        return BOW_RELEASE_UP_UNITS / MODEL_HEIGHT_UNITS * getHeadHeight();
    }

    // How far in front of the feet the bow is at the release, world px (the file's units at the particles' scale).
    public static double bowReleaseForward() {
        return BOW_RELEASE_FORWARD_UNITS * ParticlePlayer.PX_PER_WORLD_UNIT;
    }

    // The shield in the off hand, or null (none, or a second weapon there).
    public Item getShield() {
        Item item = equipment.get(EquipmentSlot.OFF_HAND);
        return item != null && item.getKind() == Item.Kind.SHIELD ? item : null;
    }

    public boolean hasShield() {
        return getShield() != null;
    }

    // The base attack before the player's modifiers: the weapon's final damage (its local
    // modifiers and quality in it), or the class's bare hands. With decimals (9.6-14.4).
    public double getExactAttackMinDamage() {
        Item weapon = mainHandWeapon();
        return weapon != null ? weapon.getPhysicalDamageMin() : characterClass.getUnarmedMinDamage();
    }

    public double getExactAttackMaxDamage() {
        Item weapon = mainHandWeapon();
        return weapon != null ? weapon.getPhysicalDamageMax() : characterClass.getUnarmedMaxDamage();
    }

    // The same rounded to whole numbers, as the tooltip shows them (a plain weapon's own numbers).
    public int getAttackMinDamage() {
        return (int) Math.round(getExactAttackMinDamage());
    }

    public int getAttackMaxDamage() {
        return (int) Math.round(getExactAttackMaxDamage());
    }

    // Milliseconds from the start of one attack to the next, with decimals: the weapon's base
    // time shortened by its local attack speed.
    public double getExactAttackTimeMillis() {
        Item weapon = mainHandWeapon();
        return weapon != null ? weapon.getAttackTimeMillis() : characterClass.getUnarmedAttackTimeMillis();
    }

    // Rounded to a whole millisecond (a plain weapon's own WeaponTypes Speed).
    public int getAttackTimeMillis() {
        return (int) Math.round(getExactAttackTimeMillis());
    }

    public double getAttacksPerSecond() {
        return 1000.0 / getExactAttackTimeMillis();
    }

    // Melee reach in game units: the weapon's (WeaponTypes RangeMax), or the class's bare
    // hands (Characters MaxAttackDistance).
    public int getReachUnits() {
        Item weapon = mainHandWeapon();
        return weapon != null && weapon.getBase().getReach() > 0 ? weapon.getBase().getReach() : characterClass.getReach();
    }

    // Melee reach in world pixels, from the player's feet to a monster's feet.
    public double getReach() {
        return getReachUnits() * PIXELS_PER_UNIT;
    }

    // Drinks the flask in a flask slot (if it has enough charges and is not already
    // working): its life and mana come back over its recovery time. A utility flask
    // (Quicksilver) gives none: it only works for its duration.
    public boolean useFlask(EquipmentSlot slot) {
        Item flask = equipment.get(slot);
        if (flask == null || isDead() || isRecovering(flask) || !flask.useCharges()) {
            return false;
        }
        ItemBase base = flask.getBase();
        int updates = Math.max(1, (int) Math.round(base.getRecoverySeconds() * UPDATES_PER_SECOND));
        recoveries.add(new Recovery(flask, (double) base.getLifePerUse() / updates,
                (double) base.getManaPerUse() / updates, updates));
        // The flasks' use sound, T:soundeffects r28 UseFlask (its SoundFile_2D flaskdrink.ogg).
        SoundEffects.fire("flask_drink");
        // A Quicksilver Flask: its buff (flask_utility_sprint) gives increased movement speed
        // for the flask's time, with its icon at the top left.
        if (base.getMovementSpeedPercent() > 0) {
            addBuff(new Buff(base.getDisplayName(), flaskBuffPicture(base), false, updates)
                    .with(Stat.MOVEMENT_SPEED, Modifier.Type.INCREASED, base.getMovementSpeedPercent()));
        }
        return true;
    }

    // A flask buff's icon picture: the flask's own inventory picture.
    public static String flaskBuffPicture(ItemBase base) {
        return "poe/items/" + base.getPicture() + ".png";
    }

    // Starts a timed effect: its stat changes apply until it ends.
    public void addBuff(Buff buff) {
        buffs.add(buff);
        stats.addAll(buff.getModifiers());
    }

    public java.util.List<Buff> getBuffs() {
        return java.util.Collections.unmodifiableList(buffs);
    }

    public static int getUpdatesPerSecond() {
        return UPDATES_PER_SECOND;
    }

    // Each buff loses one update; an ended one takes its stat changes with it.
    private void updateBuffs() {
        for (int i = buffs.size() - 1; i >= 0; i--) {
            Buff buff = buffs.get(i);
            if (buff.tick()) {
                stats.removeSource(buff.getSource());
                buffs.remove(i);
            }
        }
    }

    private void clearBuffs() {
        for (Buff buff : buffs) {
            stats.removeSource(buff.getSource());
        }
        buffs.clear();
        auras.clear();
        guardBuff = null;
        guardLeft = 0;
        fortifyBuff = null;
        momentumStacks = 0;
        momentumUpdatesLeft = 0;
        momentumBuff = null;
        momentumSpeedBuff = null;
        lifetapBuff = null;
        lifetapSpent = 0;
        arcaneSurgeBuff = null;
        arcaneSurgeSpent = 0;
        enduranceCharges = 0;
        enduranceBuff = null;
        enduringCryBuff = null;
        intimidatingCryBuff = null;
        empoweredAttacks = 0;
        empowerUpdatesLeft = 0;
    }

    // True while this flask is still giving back life or mana.
    public boolean isRecovering(Item flask) {
        for (Recovery recovery : recoveries) {
            if (recovery.flask == flask) {
                return true;
            }
        }
        return false;
    }

    // Entering a town: full life and mana, and every equipped flask full of charges (W:Town,
    // W:Flask; full life and mana on entry is the project's rule, unverified in the game).
    public void refillInTown() {
        life = getMaximumLife();
        mana = getUnreservedMaximumMana();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item != null && item.getKind() == Item.Kind.FLASK) {
                item.setCharges(item.getBase().getMaxCharges());
            }
        }
    }

    // Every equipped flask gains charges (on killing a monster), parts of a charge included.
    public void gainFlaskCharges(double amount) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item != null && item.getKind() == Item.Kind.FLASK) {
                item.addCharges(amount);
            }
        }
    }

    private void recover() {
        for (int i = recoveries.size() - 1; i >= 0; i--) {
            Recovery recovery = recoveries.get(i);
            life = Math.min(getMaximumLife(), life + recovery.lifePerUpdate);
            mana = Math.min(getUnreservedMaximumMana(), mana + recovery.manaPerUpdate);
            recovery.left.tick();
            if (recovery.left.isReady()) {
                recoveries.remove(i);
            }
        }
    }

    // One flask effect running: the life and mana it gives each update, for its recovery time.
    private static final class Recovery {
        private final Item flask;
        private final double lifePerUpdate;
        private final double manaPerUpdate;
        private final Cooldown left = new Cooldown();

        Recovery(Item flask, double lifePerUpdate, double manaPerUpdate, int updates) {
            this.flask = flask;
            this.lifePerUpdate = lifePerUpdate;
            this.manaPerUpdate = manaPerUpdate;
            left.start(updates);
        }
    }

    // Why a use of a skill was refused, or USED.
    public enum SkillUse { USED, GEM_DISABLED, ON_COOLDOWN, NO_MANA, NO_LIFE, BUSY }

    // One use of a skill, paid here: refused (nothing spent) while its gem is switched off, during a
    // movement skill's run or jump, while its cooldown runs, or without the mana (with Lifetap: the
    // life); else the cost is paid, its cooldown starts, and an instant skill takes effect at once
    // (Steelskin: the guard). ZoneScene plays the animation of the others.
    public SkillUse useSkill(Skill skill, SkillStats stats) {
        Item gem = skill.getGem();
        if (!isGemEnabled(gem)) {
            return SkillUse.GEM_DISABLED;
        }
        if (dash != null) {
            return SkillUse.BUSY;
        }
        if (isOnCooldown(gem)) {
            return SkillUse.ON_COOLDOWN;
        }
        if (skill.getType().isAura()) {
            return useAura(gem);
        }
        if (stats.costsLife) {
            if (!payLife(stats)) {
                return SkillUse.NO_LIFE;
            }
        } else if (!spendMana(stats.shownManaCost())) {
            return SkillUse.NO_MANA;
        } else if (stats.arcaneSurgeThreshold > 0) {
            payArcaneSurge(stats);
        }
        GemType type = skill.getType();
        int level = gem.getGemLevel();
        int cooldown = Cooldown.seconds(type.getCooldownMillis(level) / 1000.0);
        if (cooldown > 0) {
            GemLevels.CooldownRow row = GemLevels.cooldown(type, level);
            cooldowns.computeIfAbsent(gem, g -> new Cooldown(row.storedUses())).tryUse(cooldown);
            readyFlashes.remove(gem);
        }
        if (type.getTags().contains(SkillTag.GUARD)) {
            useGuard(gem);
        }
        if (skill.getTags().contains(SkillTag.ATTACK) && skill.getTags().contains(SkillTag.MELEE)) {
            // An attack Intimidating Cry empowered: this use deals double damage, whether it hits or not.
            stats.multiplyDamage(takeEmpoweredAttack());
        }
        return SkillUse.USED;
    }

    // A warcry's cast has ended (ZoneScene.finishCast): the monster power in its radius is counted, every
    // living monster there is taunted to the player for Warcry.TAUNT_MILLIS (intimidated by Intimidating
    // Cry), and the gem's buff starts with the numbers of that power and of the gem's level.
    public WarcryUse applyWarcry(Item gem, List<Monster> monsters) {
        GemType type = gem.getBase().getGem();
        int level = gem.getGemLevel();
        int power = Warcry.power(this, monsters);
        boolean intimidate = type == GemType.INTIMIDATING_CRY;
        int tauntUpdates = Warcry.TAUNT_MILLIS * UPDATES_PER_SECOND / 1000;
        java.util.List<Monster> taunted = new java.util.ArrayList<>();
        for (Monster monster : monsters) {
            if (Warcry.reaches(this, monster)) {
                monster.tauntFor(this, tauntUpdates, intimidate);
                taunted.add(monster);
            }
        }
        int updates = type.getWarcryDurationMillis(level) * UPDATES_PER_SECOND / 1000;
        int charges = 0;
        double regeneration = 0;
        int speed = 0;
        if (type == GemType.ENDURING_CRY) {
            charges = Warcry.enduranceChargesFor(power);
            gainEnduranceCharges(charges);
            regeneration = Warcry.enduringRegenerationPercent(power);
            removeBuff(enduringCryBuff);
            enduringCryBuff = new Buff(type.getDisplayName(), "poe/skills/" + type.getPicture() + ".png", false, updates)
                    .with(Stat.LIFE_REGENERATION_PERCENT, Modifier.Type.FLAT, regeneration)
                    .describedAs(Warcry.ENDURING_DESCRIPTION);
            addBuff(enduringCryBuff);
        } else if (type == GemType.INTIMIDATING_CRY) {
            speed = Warcry.intimidatingSpeedPercent(power);
            removeBuff(intimidatingCryBuff);
            intimidatingCryBuff = new Buff(type.getDisplayName(), "poe/skills/" + type.getPicture() + ".png", false,
                    updates).with(Stat.MOVEMENT_SPEED, Modifier.Type.INCREASED, speed)
                    .describedAs(Warcry.INTIMIDATING_DESCRIPTION);
            empoweredAttacks = Warcry.EMPOWERED_ATTACKS;
            empowerUpdatesLeft = Warcry.EMPOWER_MILLIS * UPDATES_PER_SECOND / 1000;
            intimidatingCryBuff.setStacks(empoweredAttacks);
            addBuff(intimidatingCryBuff);
        }
        WarcryUse use = new WarcryUse(type, level, power, taunted, charges, regeneration, speed, updates);
        System.out.println(String.format(java.util.Locale.ROOT, "Warcry: %s (level %d) at the end of its cast: power %d, "
                        + "%d monsters taunted for %d ms, endurance charges +%d (now %d), life regeneration %.1f%% a second, "
                        + "movement speed +%d%%, buff %d ms", type.getDisplayName(), level, power, taunted.size(),
                Warcry.TAUNT_MILLIS, charges, enduranceCharges, regeneration, speed,
                type.getWarcryDurationMillis(level)));
        return use;
    }

    // What one warcry did, for the logs: its power, the monsters it taunted, the endurance charges gained,
    // its life regeneration (% of maximum life a second), its movement speed (%) and its buff's updates.
    public record WarcryUse(GemType type, int level, int power, java.util.List<Monster> taunted, int charges,
                            double regenerationPercent, int speedPercent, int buffUpdates) {
    }

    // Gains endurance charges, up to the maximum. Any gain (even at the maximum) renews the charges' time
    // to its whole 10 s; a gain of none changes nothing.
    public void gainEnduranceCharges(int count) {
        if (count <= 0 || isDead()) {
            return;
        }
        enduranceCharges = Math.min(MAX_ENDURANCE_CHARGES, enduranceCharges + count);
        int updates = ENDURANCE_CHARGE_MILLIS * UPDATES_PER_SECOND / 1000;
        if (enduranceBuff == null || !buffs.contains(enduranceBuff)) {
            enduranceBuff = new Buff(ENDURANCE_NAME, ENDURANCE_PICTURE, false, updates)
                    .describedAs(ENDURANCE_DESCRIPTION);
            addBuff(enduranceBuff);
        }
        enduranceBuff.setUpdatesLeft(updates);
        enduranceBuff.setStacks(enduranceCharges);
    }

    // The endurance charges held now (0 once their time ran out).
    public int getEnduranceCharges() {
        return enduranceBuff != null && buffs.contains(enduranceBuff) ? enduranceCharges : 0;
    }

    public Buff getEnduranceBuff() {
        return getEnduranceCharges() > 0 ? enduranceBuff : null;
    }

    // The warcry buffs up now, or null.
    public Buff getEnduringCryBuff() {
        return enduringCryBuff != null && buffs.contains(enduringCryBuff) ? enduringCryBuff : null;
    }

    public Buff getIntimidatingCryBuff() {
        return intimidatingCryBuff != null && buffs.contains(intimidatingCryBuff) ? intimidatingCryBuff : null;
    }

    // Intimidating Cry's empowered attacks left, and the updates until they are lost (0: none).
    public int getEmpoweredAttacks() {
        return empoweredAttacks;
    }

    public int getEmpowerUpdatesLeft() {
        return empoweredAttacks > 0 ? empowerUpdatesLeft : 0;
    }

    // A melee attack is made: if Intimidating Cry empowered it, one empowered attack is used up and its
    // damage multiplier (2) is returned; else 1. The buff icon's count follows.
    public double takeEmpoweredAttack() {
        if (empoweredAttacks <= 0) {
            return 1;
        }
        empoweredAttacks--;
        if (intimidatingCryBuff != null) {
            intimidatingCryBuff.setStacks(empoweredAttacks);
        }
        if (empoweredAttacks == 0) {
            empowerUpdatesLeft = 0;
        }
        return Warcry.EMPOWERED_DAMAGE;
    }

    // The charges whose time ran out are gone; unused empowered attacks are lost after their 10 s.
    private void updateWarcryBuffs() {
        if (enduranceBuff != null && !buffs.contains(enduranceBuff)) {
            enduranceBuff = null;
            enduranceCharges = 0;
        }
        if (empoweredAttacks > 0 && --empowerUpdatesLeft <= 0) {
            System.out.println("Warcry: " + empoweredAttacks + " empowered attacks lost (10 s after the cast)");
            empoweredAttacks = 0;
            empowerUpdatesLeft = 0;
            if (intimidatingCryBuff != null) {
                intimidatingCryBuff.setStacks(0);
            }
        }
    }

    // An aura's use switches it: off -> on when the mana not reserved yet covers its reservation (else
    // NO_MANA, nothing changes), on -> off at once. Nothing is spent either way: the reservation is
    // its cost. Each switch starts its cooldown (1200 ms for Vitality).
    private SkillUse useAura(Item gem) {
        if (auras.containsKey(gem)) {
            switchAuraOff(gem, "used again");
        } else {
            GemType type = gem.getBase().getGem();
            int reservation = type.getManaReservation(gem.getGemLevel());
            if (mana < reservation) {
                return SkillUse.NO_MANA;
            }
            switchAuraOn(gem);
        }
        int level = gem.getGemLevel();
        GemType type = gem.getBase().getGem();
        int cooldown = Cooldown.seconds(type.getCooldownMillis(level) / 1000.0);
        if (cooldown > 0) {
            GemLevels.CooldownRow row = GemLevels.cooldown(type, level);
            cooldowns.computeIfAbsent(gem, g -> new Cooldown(row.storedUses())).tryUse(cooldown);
            readyFlashes.remove(gem);
        }
        return SkillUse.USED;
    }

    // The aura goes on: its lasting buff (the life regeneration of its level, flat, added to the
    // other regeneration), and the mana above the new unreserved maximum is cut to it.
    private void switchAuraOn(Item gem) {
        GemType type = gem.getBase().getGem();
        int level = gem.getGemLevel();
        Buff buff = new Buff(type.getDisplayName(), "poe/skills/" + type.getPicture() + ".png", false, 1).lasting()
                .with(Stat.LIFE_REGENERATION, Modifier.Type.FLAT, type.getLifeRegenerationPerSecond(level));
        auras.put(gem, new Aura(buff, level));
        addBuff(buff);
        mana = Math.min(mana, getUnreservedMaximumMana());
        System.out.println(String.format(java.util.Locale.ROOT, "Aura: %s on (level %d): %d mana reserved, "
                        + "unreserved maximum %d, regenerate %.1f life per second (radius +%d, no allies: unused)",
                type.getDisplayName(), level, type.getManaReservation(level), getUnreservedMaximumMana(),
                type.getLifeRegenerationPerSecond(level), type.getAuraRadiusBonus(level)));
    }

    // The aura goes off: its buff is taken away and its reservation is released at once.
    private void switchAuraOff(Item gem, String why) {
        Aura aura = auras.remove(gem);
        if (aura == null) {
            return;
        }
        removeBuff(aura.buff);
        System.out.println("Aura: " + gem.getBase().getGem().getDisplayName() + " off (" + why + "), "
                + getReservedMana() + " mana reserved, unreserved maximum " + getUnreservedMaximumMana());
    }

    // An aura whose gem no longer gives a usable skill on the skill bar goes off: its gem taken out of
    // its socket (no skill), its skill taken off the bar, or its gem switched off (requirements no
    // longer met). One whose gem changed level keeps going with that level's numbers.
    private void checkAuras() {
        if (auras.isEmpty()) {
            return;
        }
        for (Item gem : new java.util.ArrayList<>(auras.keySet())) {
            if (!hasSkillOf(gem)) {
                switchAuraOff(gem, "its gem was taken out of its socket");
            } else if (!skillBar.contains(gem)) {
                switchAuraOff(gem, "its skill was taken off the skill bar");
            } else if (!isGemEnabled(gem)) {
                switchAuraOff(gem, "its gem's requirements are not met");
            } else if (auras.get(gem).level != gem.getGemLevel()) {
                removeBuff(auras.remove(gem).buff);
                switchAuraOn(gem);
            }
        }
    }

    private boolean hasSkillOf(Item gem) {
        for (Skill skill : skills) {
            if (skill.getGem() == gem) {
                return true;
            }
        }
        return false;
    }

    // True while the aura of this gem is switched on.
    public boolean isAuraOn(Item gem) {
        return auras.containsKey(gem);
    }

    // The gems whose aura is on, in the order they went on (read-only).
    public java.util.Set<Item> getAurasOn() {
        return java.util.Collections.unmodifiableSet(auras.keySet());
    }

    // The buff of this gem's aura while it is on, or null.
    public Buff getAuraBuff(Item gem) {
        Aura aura = auras.get(gem);
        return aura == null ? null : aura.buff;
    }

    // The mana reserved by the auras on: the sum of their flat reservations at their gem's level.
    public int getReservedMana() {
        int reserved = 0;
        for (Item gem : auras.keySet()) {
            reserved += gem.getBase().getGem().getManaReservation(gem.getGemLevel());
        }
        return reserved;
    }

    // The most mana the player can hold and spend: the maximum less the reserved part, never below 0.
    public int getUnreservedMaximumMana() {
        return Math.max(0, getMaximumMana() - getReservedMana());
    }

    private String auraNames() {
        StringBuilder names = new StringBuilder();
        for (Item gem : auras.keySet()) {
            names.append(names.length() == 0 ? "" : ", ").append(gem.getBase().getGem().getDisplayName());
        }
        return names.toString();
    }

    // One aura switched on: its buff and the gem level that buff was made for.
    private static final class Aura {
        private final Buff buff;
        private final int level;

        Aura(Buff buff, int level) {
            this.buff = buff;
            this.level = level;
        }
    }

    // Steelskin: a guard buff for its duration that takes 70% of each hit until it has taken the
    // level's limit (the limit counts over the whole buff: reference F4, unverified). A new guard
    // replaces one still up. Its cooldown is held while the buff runs.
    private void useGuard(Item gem) {
        GemType type = gem.getBase().getGem();
        removeBuff(guardBuff);
        guardBuff = new Buff(type.getDisplayName(), GUARD_PICTURE, false,
                GemType.STEELSKIN_DURATION_MILLIS * UPDATES_PER_SECOND / 1000);
        guardLeft = type.getGuardLimit(gem.getGemLevel());
        guardShare = GemType.STEELSKIN_ABSORBED_PERCENT / 100.0;
        addBuff(guardBuff);
        cooldownHeldBy.put(gem, guardBuff);
    }

    // Each cooldown runs one update, except one held by its skill's buff still running. One that
    // finishes starts its skill's ready flash. A guard whose buff ran out is gone.
    private void updateCooldowns() {
        if (guardBuff != null && !buffs.contains(guardBuff)) {
            guardBuff = null;
            guardLeft = 0;
        }
        readyFlashes.replaceAll((gem, left) -> left - 1);
        readyFlashes.values().removeIf(left -> left <= 0);
        for (java.util.Map.Entry<Item, Cooldown> entry : cooldowns.entrySet()) {
            Item gem = entry.getKey();
            Cooldown cooldown = entry.getValue();
            if (isCooldownHeld(gem) || cooldown.isReady()) {
                continue;
            }
            cooldown.tick();
            if (cooldown.isReady()) {
                readyFlashes.put(gem, READY_FLASH_UPDATES);
            }
        }
    }

    private boolean isCooldownHeld(Item gem) {
        Buff holder = cooldownHeldBy.get(gem);
        if (holder != null && !buffs.contains(holder)) {
            cooldownHeldBy.remove(gem);
            return false;
        }
        return holder != null;
    }

    // True while the skill of this gem can't be used again: its cooldown runs or is held by its buff.
    public boolean isOnCooldown(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        return cooldown != null && cooldown.uses() == 0;
    }

    // The cooldown's timer of this gem's skill, or null before its first use (or without one).
    public Cooldown getCooldown(Item gem) {
        return cooldowns.get(gem);
    }

    // What the skill bar shows of a skill's wait: the share of the icon the dark sweep covers
    // (1 just after the use, 0 when ready) and the seconds left. While the buff holds the
    // cooldown, the wait is the buff's time left plus the whole cooldown, over the buff's
    // length plus the cooldown; once the cooldown runs, its own share (remaining / cooldown).
    public double cooldownShare(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        if (cooldown == null || !isOnCooldown(gem)) {
            return 0;
        }
        Buff holder = cooldownHeldBy.get(gem);
        if (holder != null && buffs.contains(holder)) {
            int whole = GemType.STEELSKIN_DURATION_MILLIS * UPDATES_PER_SECOND / 1000 + cooldown.remaining();
            return Math.min(1, (double) (holder.getUpdatesLeft() + cooldown.remaining()) / whole);
        }
        return cooldown.fraction();
    }

    public double cooldownSecondsLeft(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        if (cooldown == null || !isOnCooldown(gem)) {
            return 0;
        }
        Buff holder = cooldownHeldBy.get(gem);
        int held = holder != null && buffs.contains(holder) ? holder.getUpdatesLeft() : 0;
        return (double) (held + cooldown.remaining()) / UPDATES_PER_SECOND;
    }

    // Updates left of the flash of a skill that just became ready (0: none).
    public int readyFlashLeft(Item gem) {
        return readyFlashes.getOrDefault(gem, 0);
    }

    // A movement skill's run (Shield Charge): while it lasts the player does nothing else (no
    // skill, swing or walk: canAct is false) and keeps the run pose (stop does nothing). It is not
    // a protection: hits land as always, and a stun ends it (ZoneScene.updateCharge).
    public void startDash(Dash dash) {
        this.dash = dash;
    }

    public Dash getDash() {
        return dash;
    }

    public boolean isDashing() {
        return dash != null;
    }

    public void endDash() {
        dash = null;
    }

    // Leap Slam's jump going on: the player is in the air. Monsters' melee blows don't reach it
    // (Monster.landBlow; reference F6, unverified reading of leap_slam_cannot_die_during_action), and
    // a hit that still lands (a spit) can't stop it with a flinch.
    public boolean isInTheAir() {
        return dash != null && dash.isJump();
    }

    // How high the picture is drawn above the feet (the jump's arc; 0 on the ground).
    @Override
    public double getLift() {
        return dash == null ? 0 : dash.getLift();
    }

    // In the air the player is drawn over what stands near it on the ground (the monsters it jumps over).
    @Override
    public int getDepth() {
        return isInTheAir() ? super.getDepth() + AIR_DEPTH : super.getDepth();
    }

    // A monster's melee blow that came while the player was in the air, and so did nothing.
    public void dodgeBlowInTheAir() {
        blowsPassedInTheAir++;
    }

    // Test hook: the melee blows that came while the player was in the air.
    public int getBlowsPassedInTheAir() {
        return blowsPassedInTheAir;
    }

    @Override
    public boolean canAct() {
        return dash == null && super.canAct();
    }

    @Override
    public void stop() {
        if (dash == null) {
            super.stop();
        }
    }

    // Decoy Totem: a totem of this player's level and the gem's life bonus, at that spot. The
    // oldest totems past the limit are taken away.
    public Totem placeTotem(Item gem, double x, double y) {
        GemType type = gem.getBase().getGem();
        Totem totem = new Totem(this, x, y, level, type.getTotemLifeBonus(gem.getGemLevel()),
                GemType.TOTEM_DURATION_MILLIS);
        totems.add(totem);
        while (totems.size() > TOTEM_LIMIT) {
            totems.get(0).remove();
            dropGoneTotems();
        }
        return totem;
    }

    // Each totem's time runs; the ones gone (killed, out of time, replaced) leave the list, and
    // only sink (drawn, no longer a target) until their sink is over.
    private void updateTotems() {
        for (Totem totem : sinkingTotems) {
            totem.update();
        }
        sinkingTotems.removeIf(Totem::isSinkOver);
        for (Totem totem : totems) {
            totem.update();
        }
        dropGoneTotems();
    }

    // Moves the totems gone since the last look from the standing list to the sinking one.
    private void dropGoneTotems() {
        for (Totem totem : totems) {
            if (totem.isDead() && !totem.isSinkOver()) {
                sinkingTotems.add(totem);
            }
        }
        totems.removeIf(Totem::isDead);
    }

    // Every totem is taken away at once, sinking ones too (the player left the area, or died).
    public void removeTotems() {
        for (Totem totem : totems) {
            totem.remove();
        }
        totems.clear();
        sinkingTotems.clear();
    }

    // The totems standing now, oldest first.
    public java.util.List<Totem> getTotems() {
        dropGoneTotems();
        return java.util.Collections.unmodifiableList(totems);
    }

    // The totems gone whose sink still plays: only drawn.
    public java.util.List<Totem> getSinkingTotems() {
        dropGoneTotems();
        return java.util.Collections.unmodifiableList(sinkingTotems);
    }

    // Fortifies the player for this long (Vigilant Strike's hit): a Fortify still up is replaced,
    // so its time starts over and there is never more than one.
    public void fortify(int millis) {
        removeBuff(fortifyBuff);
        fortifyBuff = new Buff(FORTIFY_NAME, FORTIFY_PICTURE, false, millis * UPDATES_PER_SECOND / 1000)
                .describedAs(FORTIFY_DESCRIPTION);
        addBuff(fortifyBuff);
    }

    public int getFortifiedHits() {
        return fortifiedHits;
    }

    public boolean isFortified() {
        return fortifyBuff != null && buffs.contains(fortifyBuff);
    }

    // The Fortify buff up now, or null.
    public Buff getFortifyBuff() {
        return isFortified() ? fortifyBuff : null;
    }

    // What a hit's damage (after armour and resistances) is multiplied by now: 0.80 Fortified, else 1.
    public double hitDamageTakenMultiplier() {
        return isFortified() ? FORTIFY_DAMAGE_TAKEN : 1;
    }

    // Steelskin's guard now: up or not, and the damage it can still take.
    public boolean isGuarded() {
        return guardBuff != null;
    }

    public double getGuardLeft() {
        return guardLeft;
    }

    public Buff getGuardBuff() {
        return guardBuff;
    }

    // The last hit taken: the part the guard took and the life it cost.
    public double getLastHitAbsorbed() {
        return lastHitAbsorbed;
    }

    public double getLastHitLifeLost() {
        return lastHitLifeLost;
    }

    // The hits the guard took part of since the last call ({absorbed, life lost} each), for the
    // floating numbers.
    public java.util.List<double[]> takeGuardedHits() {
        if (guardedHits.isEmpty()) {
            return java.util.List.of();
        }
        java.util.List<double[]> hits = new java.util.ArrayList<>(guardedHits);
        guardedHits.clear();
        return hits;
    }

    // True if a skill paid with life (Lifetap) can be paid now: the life must be above its cost
    // (at exactly the cost it is refused: the wiki's rule, reference F7, unverified).
    public boolean canPayLife(SkillStats stats) {
        return life > stats.shownManaCost();
    }

    // Lifetap: pays a use's cost with life, false (nothing paid) when the life is not above it. The
    // life paid is a plain loss (not a hit: no armour, no stun, no number). It adds up toward the
    // skill's threshold: reaching it gives the Lifetap buff, and the total starts again from what is
    // left over. A use while the buff is on renews it to its full time.
    private boolean payLife(SkillStats stats) {
        if (isDead() || !canPayLife(stats)) {
            return false;
        }
        int cost = stats.shownManaCost();
        life -= cost;
        lifetapSpent += cost;
        boolean reached = false;
        while (stats.lifetapThreshold > 0 && lifetapSpent >= stats.lifetapThreshold) {
            lifetapSpent -= stats.lifetapThreshold;
            reached = true;
        }
        if (reached || hasLifetap()) {
            startLifetap(stats.lifetapDamage);
        }
        return true;
    }

    // The Lifetap buff for its full 4000 ms, started or renewed (its icon keeps its place).
    private void startLifetap(double moreDamage) {
        int updates = GemType.LIFETAP_BUFF_MILLIS * UPDATES_PER_SECOND / 1000;
        lifetapMoreDamage = moreDamage;
        if (hasLifetap()) {
            lifetapBuff.setUpdatesLeft(updates);
            return;
        }
        lifetapBuff = new Buff(GemType.LIFETAP_BUFF_NAME, LIFETAP_PICTURE, false, updates)
                .describedAs(LIFETAP_DESCRIPTION);
        addBuff(lifetapBuff);
    }

    // The buff has run out: the running total starts again from nothing (what is left over only
    // carries while the buff is renewed). Not in the tables (reference F7): the spec's reading, so a
    // use after the buff ended is not buffed (spec 057 AC5).
    private void updateLifetap() {
        if (lifetapBuff != null && !buffs.contains(lifetapBuff)) {
            lifetapBuff = null;
            lifetapSpent = 0;
        }
    }

    // Arcane Surge: the use's cost (after every multiplier: 5 x 130% = 6.5 for Fireball at level 1)
    // adds up toward the threshold. Reaching it takes the threshold off the total (the rest carries
    // over) and starts the buff, or renews it to its full time if it is on; a use that does not reach
    // the threshold leaves the buff's time as it is (spec 098's reading, unverified in play).
    private void payArcaneSurge(SkillStats stats) {
        arcaneSurgeSpent += stats.manaCost;
        boolean reached = false;
        while (arcaneSurgeSpent >= stats.arcaneSurgeThreshold) {
            arcaneSurgeSpent -= stats.arcaneSurgeThreshold;
            reached = true;
        }
        if (reached) {
            startArcaneSurge(stats.arcaneSurgeDamage);
        }
    }

    // The Arcane Surge buff for its full 4000 ms (T:grantedeffectstatsets r8759), started or renewed
    // (its icon keeps its place): increased cast speed for every spell and increased mana regeneration.
    private void startArcaneSurge(double moreDamage) {
        int updates = GemType.ARCANE_SURGE_DURATION_MILLIS * UPDATES_PER_SECOND / 1000;
        arcaneSurgeMoreDamage = moreDamage;
        if (hasArcaneSurge()) {
            arcaneSurgeBuff.setUpdatesLeft(updates);
            return;
        }
        arcaneSurgeBuff = new Buff(ARCANE_SURGE_NAME, ARCANE_SURGE_PICTURE, false, updates)
                .with(Stat.CAST_SPEED, Modifier.Type.INCREASED, GemType.ARCANE_SURGE_CAST_SPEED)
                .with(Stat.MANA_REGENERATION_PERCENT, Modifier.Type.INCREASED, GemType.ARCANE_SURGE_MANA_REGENERATION)
                .describedAs(ARCANE_SURGE_DESCRIPTION);
        addBuff(arcaneSurgeBuff);
    }

    // True while the Arcane Surge buff is on.
    public boolean hasArcaneSurge() {
        return arcaneSurgeBuff != null && buffs.contains(arcaneSurgeBuff);
    }

    // Test hooks: the mana paid toward the next Arcane Surge, the buff's updates left (0: off), and what
    // it multiplies the supported spells' damage by (1 when off).
    public double getArcaneSurgeSpent() {
        return arcaneSurgeSpent;
    }

    // The Arcane Surge buff while it is on (a renewal keeps the same Buff), or null: its look follows it
    // (SkillEffects.updateBuffEffects).
    public Buff getArcaneSurgeBuff() {
        return hasArcaneSurge() ? arcaneSurgeBuff : null;
    }

    public int getArcaneSurgeUpdatesLeft() {
        return hasArcaneSurge() ? arcaneSurgeBuff.getUpdatesLeft() : 0;
    }

    public double getArcaneSurgeMultiplier() {
        return hasArcaneSurge() ? 1 + arcaneSurgeMoreDamage / 100 : 1;
    }

    // Testing: sets the current life (at most the maximum), as no flask or regeneration would in time.
    public void setLifeForTesting(double amount) {
        life = Math.max(1, Math.min(getMaximumLife(), amount));
    }

    // Testing: any life from 0 to the maximum, for one frame of the HUD's globe (the empty globe):
    // only a hit kills, so 0 set here does not; the next update's regeneration lifts it again.
    public void setLifeShownForTesting(double amount) {
        life = Math.max(0, Math.min(getMaximumLife(), amount));
    }

    // Testing: the current mana (0 to the unreserved maximum).
    public void setManaForTesting(double amount) {
        mana = Math.max(0, Math.min(getUnreservedMaximumMana(), amount));
    }

    // True while the Lifetap buff is on.
    public boolean hasLifetap() {
        return lifetapBuff != null && buffs.contains(lifetapBuff);
    }

    // Test hooks: the life spent toward the next Lifetap buff, the buff's updates left (0: off), and
    // what it multiplies the supported skills' damage by (1 when off).
    public double getLifetapSpent() {
        return lifetapSpent;
    }

    public int getLifetapUpdatesLeft() {
        return hasLifetap() ? lifetapBuff.getUpdatesLeft() : 0;
    }

    public double getLifetapMultiplier() {
        return hasLifetap() ? 1 + lifetapMoreDamage / 100 : 1;
    }

    public Buff getLifetapBuff() {
        return hasLifetap() ? lifetapBuff : null;
    }

    // Spends mana; false (and nothing spent) if there is not enough.
    public boolean spendMana(double amount) {
        if (mana < amount) {
            return false;
        }
        mana -= amount;
        return true;
    }

    // A new level may switch socketed gems on (or off): the skills are built again at once.
    public void setLevel(int level) {
        this.level = Math.max(1, Math.min(100, level));
        applyLevel();
        life = Math.min(life, getMaximumLife());
        refreshSkills();
        mana = Math.min(mana, getUnreservedMaximumMana());
    }

    // Movement per update, from the movement speed stat.
    @Override
    public double getSpeed() {
        return BASE_SPEED * stats.get(Stat.MOVEMENT_SPEED) / 100;
    }

    public CharacterClass getCharacterClass() {
        return characterClass;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public Stats getStats() {
        return stats;
    }

    public int getLevel() {
        return level;
    }

    public int getGold() {
        return gold;
    }

    // Testing (a key or a capture scenario): the gold count, never below 0.
    public void setGold(int amount) {
        gold = Math.max(0, amount);
    }

    // Pays a price: false (nothing taken) when the gold is short.
    public boolean spendGold(int price) {
        if (price > gold) {
            return false;
        }
        gold -= price;
        return true;
    }

    // Tarkleigh's stock: made from this character the first time (its level then, a seed from
    // its name and class), the same every time after.
    public VendorStock getWeaponStock() {
        if (weaponStock == null) {
            restoreWeaponStock(level);
        }
        return weaponStock;
    }

    // The save file (CharacterSave) keeps the level the stock was made at: with the seed taken
    // from the character, that makes the same stock again after a load.
    public boolean hasWeaponStock() {
        return weaponStock != null;
    }

    public int getWeaponStockLevel() {
        return weaponStock == null ? 0 : weaponStock.getHighestLevel() - VendorStock.LEVELS_ABOVE;
    }

    public void restoreWeaponStock(int madeAtLevel) {
        weaponStock = new VendorStock(madeAtLevel, (name + "|" + characterClass.name()).hashCode());
    }

    // Loading a saved character (CharacterSave): its total experience and the level it gives.
    // Passive points are restored by the loader, not given here.
    public void restoreProgress(int savedLevel, long savedExperience) {
        experience = Math.max(0, savedExperience);
        setLevel(savedLevel);
    }

    // Loading a saved character: the saved life and mana, kept within the maxima the restored
    // level, passives and gear give (at least 1 life).
    public void restoreLifeAndMana(double savedLife, double savedMana) {
        life = Math.max(1, Math.min(getMaximumLife(), savedLife));
        mana = Math.max(0, Math.min(getUnreservedMaximumMana(), savedMana));
    }

    @Override
    public double getLife() {
        return life;
    }

    public double getMana() {
        return mana;
    }

    public int getMaximumLife() {
        return stats.getInt(Stat.MAXIMUM_LIFE);
    }

    public int getMaximumMana() {
        return stats.getInt(Stat.MAXIMUM_MANA);
    }

    // Life, mana, accuracy and evasion grow with each level.
    private void applyLevel() {
        stats.removeSource("level");
        int extra = level - 1;
        stats.addAll(List.of(
                Modifier.flat(Stat.MAXIMUM_LIFE, LIFE_PER_LEVEL * level, "level"),
                Modifier.flat(Stat.MAXIMUM_MANA, MANA_PER_LEVEL * level, "level"),
                Modifier.flat(Stat.ACCURACY, ACCURACY_PER_LEVEL * level, "level"),
                Modifier.flat(Stat.EVASION, EVASION_PER_LEVEL * extra, "level")));
    }
}
