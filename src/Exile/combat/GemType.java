package Exile.combat;

import Exile.actors.Player;
import Exile.items.SocketColour;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// The skill and support gems, with their level 1 values from the game's tables
// (SkillGems, GrantedEffects, GrantedEffectsPerLevel, GrantedEffectStatSetsPerLevel).
// Increased Area of Effect's cost multiplier is not in those rows: 130% is an estimate.
public enum GemType {
    // Active skills: name, colour, tags, mana cost, then for attacks the damage
    // effectiveness (% of base attack damage) and attack speed change (%), for spells the
    // cast time (seconds) and base damage.
    HEAVY_STRIKE("Heavy Strike", SocketColour.RED, "heavy_strike", tags(SkillTag.ATTACK, SkillTag.MELEE, SkillTag.STRIKE),
            7, 224.3, -15, 0, 0, 0),
    GROUND_SLAM("Ground Slam", SocketColour.RED, "ground_slam",
            tags(SkillTag.ATTACK, SkillTag.MELEE, SkillTag.AREA, SkillTag.SLAM), 6, 132.3, -10, 0, 0, 0),
    FIREBALL("Fireball", SocketColour.BLUE, "fireball", tags(SkillTag.SPELL, SkillTag.PROJECTILE, SkillTag.FIRE),
            5, 0, 0, 0.75, 9, 14),
    // The Marauder's first quest gem (T:activeskills r453 molten_strike; T:grantedeffects r3765,
    // T:grantedeffectsperlevel r15128 mana 6, attack speed 0; T:grantedeffectstatsetsperlevel
    // r14998 DamageEffectiveness 2650 = 126.5%). Its strike throws balls of magma (ZoneScene).
    MOLTEN_STRIKE("Molten Strike", SocketColour.RED, "molten_strike", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.STRIKE, SkillTag.PROJECTILE, SkillTag.AREA, SkillTag.FIRE), 6, 126.5, 0, 0, 0, 0),
    // The Marauder's third quest gem (T:activeskills shield_crush, ActiveSkillTypes Attack,
    // RequiresShield, Melee, Area, Multistrikeable, Physical; T:skillgems r687; T:grantedeffects
    // r12392). Its damage is not the weapon's: the gem's own plus some per 15 of the shield's
    // armour (T:grantedeffectstatsetsperlevel r71325, DamageEffectiveness 0). Three waves (ZoneScene).
    SHIELD_CRUSH("Shield Crush", SocketColour.RED, "shield_crush", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.AREA, SkillTag.PHYSICAL), 7, 100, 0, 0, 4, 6),
    // Breaking Some Eggs' second reward (T:questrewards r73; T:skillgems r16, strength; T:grantedeffects
    // r216 ShieldCharge; T:activeskills r16 shield_charge, ActiveSkillTypes Attack, RequiresShield, Melee,
    // Area, Movement, Travel, Physical). The player rushes toward the cursor (Dash, ZoneScene.startCharge),
    // pushing and hitting monsters on the way with the shield's damage, as Shield Crush's
    // (T:grantedeffectstatsetsperlevel r2540, DamageEffectiveness 0). Numbers per level in gem_levels.txt.
    SHIELD_CHARGE("Shield Charge", SocketColour.RED, "shield_charge", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.AREA, SkillTag.MOVEMENT, SkillTag.TRAVEL, SkillTag.PHYSICAL), 6, 100, 0, 0, 9, 13),
    // The Caged Brute's reward from Tarkleigh (T:questrewards r158; T:skillgems r5, strength; T:grantedeffects
    // r113 LeapSlam, CastTime 1400; T:activeskills r24 leap_slam, ActiveSkillTypes Attack, Area, Melee,
    // Movement, Travel, Slam, Totemable). The player jumps to the cursor over what is in the way (Dash,
    // ZoneScene.startLeap) and slams the ground where it lands with the weapon's damage. Numbers per
    // level in gem_levels.txt (its effectiveness read as Ground Slam's: 3640 = 136.4%).
    LEAP_SLAM("Leap Slam", SocketColour.RED, "leap_slam", tags(SkillTag.ATTACK, SkillTag.AREA, SkillTag.MELEE,
            SkillTag.MOVEMENT, SkillTag.TRAVEL, SkillTag.SLAM, SkillTag.TOTEMABLE), 6, 136.4, 0, 1.4, 0, 0),
    // The Marauder's reward of Breaking Some Eggs (T:questrewards r48; T:skillgems r395, strength;
    // T:grantedeffects r10973 QuickGuard, CastTime 0; T:activeskills r1491 steelskin). A guard
    // buff used at once: it deals no damage (base_deal_no_damage), and takes part of the hits'
    // damage for the player (Player.useGuard). Its cooldown and limit are per level (gem_levels.txt).
    STEELSKIN("Steelskin", SocketColour.RED, "steelskin", tags(SkillTag.SPELL, SkillTag.BUFF, SkillTag.INSTANT,
            SkillTag.DURATION, SkillTag.GUARD, SkillTag.COOLDOWN), 4, 0, 0, 0, 0, 0),
    // Another reward of Breaking Some Eggs (T:questrewards r45, r49, r54, r69; T:skillgems r280,
    // red; T:grantedeffects r5087 VigilantStrike, animation HeavyStrike; T:activeskills
    // vigilant_strike). A single-target strike (its MeleeSingleTarget type is our Strike tag) with a
    // cooldown that Fortifies the player when it hits (Player.fortify). Numbers per level in gem_levels.txt.
    VIGILANT_STRIKE("Vigilant Strike", SocketColour.RED, "vigilant_strike", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.STRIKE, SkillTag.BUFF, SkillTag.COOLDOWN), 7, 190.2, -15, 0, 0, 0),
    // A third reward of Breaking Some Eggs (T:questrewards r47, r52, r68; T:skillgems r161, red;
    // T:grantedeffects r2197 DecoyTotem, CastTime 1000; T:activeskills r281 decoy_totem). A spell
    // that puts a totem at the cursor which nearby monsters attack instead of the player (Totem,
    // ZoneScene.placeTotem). It deals no damage (base_deal_no_damage). Numbers per level in gem_levels.txt.
    DECOY_TOTEM("Decoy Totem", SocketColour.RED, "decoy_totem", tags(SkillTag.SPELL, SkillTag.TOTEM,
            SkillTag.DURATION, SkillTag.AREA, SkillTag.COOLDOWN), 9, 0, 0, 1.0, 0, 0),
    // The Caged Brute's other reward from Tarkleigh (T:questrewards r159 for the Marauder; T:skillgems
    // r130, strength 75%; T:grantedeffects r1990 Vitality, CastTime 0; T:activeskills r241 vitality). An
    // aura: switched on and off from the skill bar, it costs nothing but reserves mana while on, and
    // regenerates life (Player.useAura). Numbers per level in gem_levels.txt (reserve lines).
    VITALITY("Vitality", SocketColour.RED, "vitality", tags(SkillTag.SPELL, SkillTag.AREA, SkillTag.BUFF,
            SkillTag.HAS_RESERVATION, SkillTag.AURA, SkillTag.INSTANT, SkillTag.COOLDOWN, SkillTag.TOTEMABLE,
            SkillTag.AREA_SPELL), 0, 0, 0, 0, 0, 0),
    // The Caged Brute's warcries from Tarkleigh (T:questrewards r160, r161 for the Marauder; T:skillgems r17
    // and r487, strength 100%; T:grantedeffects r268 EnduringCry and r9692 IntimidatingCry, CastTime 800;
    // T:activeskills r20 enduring_cry and r1278 intimidating_cry). A cast that taunts the monsters around the
    // player and gives a buff by their power (Warcry, Player.applyWarcry, ZoneScene.finishCast). No damage
    // (base_deal_no_attack_damage, base_deal_no_spell_damage). Numbers per level in gem_levels.txt.
    ENDURING_CRY("Enduring Cry", SocketColour.RED, "enduring_cry", tags(SkillTag.BUFF, SkillTag.AREA,
            SkillTag.DURATION, SkillTag.WARCRY, SkillTag.COOLDOWN), 13, 0, 0, 0.8, 0, 0),
    INTIMIDATING_CRY("Intimidating Cry", SocketColour.RED, "intimidating_cry", tags(SkillTag.AREA, SkillTag.BUFF,
            SkillTag.DURATION, SkillTag.WARCRY, SkillTag.COOLDOWN, SkillTag.PHYSICAL), 13, 0, 0, 0.8, 0, 0),
    // The Ranger's first skill gem (T:characters r3 StartSkillGem -> T:skillgems r139 SkillGemBurningArrow,
    // Dexterity 100%, GemColour 2 = green; T:gemeffects r254 GemTags attack, projectile, fire, bow;
    // T:grantedeffects BurningArrow, CastTime 1000; T:activeskills r254 burning_arrow). Level 1: mana 8,
    // attack speed -30% (T:grantedeffectsperlevel r18238). Its damage effectiveness: BaseMultiplier 18000
    // (T:grantedeffectstatsetsperlevel r18081), read as Heavy Strike's 12430 is (100% + value / 100 = 280%;
    // the reading is unverified, spec 100). It fires one burning arrow from a bow (ZoneScene.release).
    BURNING_ARROW("Burning Arrow", SocketColour.GREEN, "burning_arrow", tags(SkillTag.ATTACK, SkillTag.PROJECTILE,
            SkillTag.FIRE, SkillTag.BOW), 8, 280, -30, 0, 0, 0),
    // The Duelist's first skill gem (T:characters r4 StartSkillGem -> T:skillgems r18 SkillGemDoubleStrike,
    // Dexterity 100%, GemColour 2 = green; T:gemeffects r42 GemTags attack, melee, strike, physical;
    // T:grantedeffects DoubleStrike; T:activeskills r29 double_strike, ActiveSkillTypes Attack,
    // MeleeSingleTarget = our Strike tag, Melee, Physical). Level 1: mana 7, attack speed -20%
    // (T:grantedeffectsperlevel r3103); BaseMultiplier 4380 (T:grantedeffectstatsetsperlevel r3081), read as
    // Heavy Strike's 12430 is (100% + value / 100 = 143.8%; unverified, spec 101). Each use strikes twice
    // (ZoneScene.release, secondStrike).
    DOUBLE_STRIKE("Double Strike", SocketColour.GREEN, "double_strike", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.STRIKE, SkillTag.PHYSICAL), 7, 143.8, -20, 0, 0, 0),
    // The Shadow's first skill gem (T:characters r5 StartSkillGem -> T:skillgems r80 SkillGemViperStrike,
    // Dexterity 100%, GemColour 2 = green; T:gemeffects r164 GemTags attack, duration, melee, strike, chaos;
    // T:grantedeffects r1096 ViperStrike; T:activeskills r149 viper_strike, ActiveSkillTypes Attack, Duration,
    // Melee, MeleeSingleTarget = our Strike tag, Chaos). Level 1: mana 6, no attack speed change
    // (T:grantedeffectsperlevel r10095); BaseMultiplier 5530 (T:grantedeffectstatsetsperlevel r9972), read as
    // Heavy Strike's 12430 is (100% + value / 100 = 155.3%; unverified, spec 102). Its hit turns 60% of its
    // physical damage into chaos and may poison (ActiveSkill, ZoneScene.hitMonster).
    VIPER_STRIKE("Viper Strike", SocketColour.GREEN, "viper_strike", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.STRIKE, SkillTag.DURATION, SkillTag.CHAOS), 6, 155.3, 0, 0, 0, 0),
    // The Templar's first skill gem (T:characters r6 StartSkillGem -> T:skillgems r744 SkillGemHolyStrike, Strength
    // 60% / Intelligence 40%, GemColour 1 = red; T:gemeffects r1186 GemTags minion, attack, melee, strike, lightning,
    // duration; T:grantedeffects r11443 HolyStrike; T:activeskills r1606 holy_strike, ActiveSkillTypes Attack,
    // MeleeSingleTarget = our Strike tag, Melee, Lightning, Duration, Minion). Level 1: mana 6, AttackSpeedMultiplier
    // +15 (T:grantedeffectsperlevel r76988: 15% more attack speed, the sign as stored); BaseMultiplier 5530
    // (T:grantedeffectstatsetsperlevel r76322), read as Heavy Strike's (155.3%; unverified, spec 103). Half its
    // physical damage becomes lightning, and a hit summons a Holy Armament (ActiveSkill, ZoneScene.summonArmament).
    HOLY_STRIKE("Holy Strike", SocketColour.RED, "holy_strike", tags(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.STRIKE, SkillTag.LIGHTNING, SkillTag.DURATION, SkillTag.MINION), 6, 155.3, 15, 0, 0, 0),
    // The Scion's first skill gem (T:characters r2 StartSkillGem -> T:skillgems r209 SkillGemThrownWeapon, Strength 40% /
    // Dexterity 60%, GemColour 2 = green; T:gemeffects SpectralThrow GemTags attack, projectile; T:grantedeffects r2881
    // SpectralThrow; T:activeskills r367 spectral_throw, ActiveSkillTypes Attack, RangedAttack, Projectile,
    // ProjectilesFromUser). Level 1: mana 5, AttackSpeedMultiplier +20 (T:grantedeffectsperlevel r27124: 20% more
    // attack speed, the sign as stored, as Holy Strike's); BaseMultiplier 0 (T:grantedeffectstatsetsperlevel r26961),
    // read as Heavy Strike's (100%; unverified, spec 104). It throws a spectral copy of the weapon that flies out and
    // returns, hitting every monster on its way (ZoneScene.release, SpectralThrow).
    SPECTRAL_THROW("Spectral Throw", SocketColour.GREEN, "spectral_throw", tags(SkillTag.ATTACK, SkillTag.PROJECTILE),
            5, 100, 20, 0, 0, 0),

    // Supports: name, colour, cost multiplier (%), the tags of the skills they support
    // (any of them), and their value.
    ADDED_FIRE_DAMAGE("Added Fire Damage Support", SocketColour.RED, "added_fire_damage", 120,
            tags(SkillTag.ATTACK, SkillTag.SPELL), 25),
    FASTER_ATTACKS("Faster Attacks Support", SocketColour.GREEN, "faster_attacks", 110, tags(SkillTag.ATTACK), 20),
    MULTIPLE_PROJECTILES("Multiple Projectiles Support", SocketColour.GREEN, "multiple_projectiles", 130,
            tags(SkillTag.PROJECTILE), 2),
    INCREASED_AREA_OF_EFFECT("Increased Area of Effect Support", SocketColour.BLUE, "increased_area_of_effect", 130,
            tags(SkillTag.AREA), 30),
    // The Marauder's first support gem (T:characters r0 StartSupportGem -> T:skillgems r340,
    // Strength 100%). T:grantedeffects r8769 SupportRuthless: allowed types MeleeSingleTarget
    // (our Strike) and Slam; its excluded types (Channel, NoRuthless, Triggered) are on no skill
    // of this game. Cost multiplier 120 (T:grantedeffectsperlevel r51130). Its value: the
    // ruthless blow's damage, +70% final (T:grantedeffectstatsetsperlevel r50739,
    // support_ruthless_big_hit_damage_+%_final).
    RUTHLESS("Ruthless Support", SocketColour.RED, "ruthless", 120, tags(SkillTag.STRIKE, SkillTag.SLAM), 70),
    // The second reward of Mercy Mission (T:questrewards r550-552). Chance to Bleed: T:grantedeffects
    // r6972 SupportChanceToBleed, Attribute STRENGTH, allowed types Attack; its value is
    // support_chance_to_bleed_bleeding_damage_+%_final (more bleeding damage).
    CHANCE_TO_BLEED("Chance to Bleed Support", SocketColour.RED, "chance_to_bleed", 120, tags(SkillTag.ATTACK),
            tags(SkillTag.ATTACK), 10),
    // Momentum: T:grantedeffects r8770 SupportMomentum, DEXTERITY, allowed types Attack (excluded
    // Triggered: no triggered skill here). Value: attack speed per stack; second value: max
    // stacks; third: the channelling stack time (read, unused).
    MOMENTUM("Momentum Support", SocketColour.GREEN, "momentum", 110, tags(SkillTag.ATTACK), tags(SkillTag.ATTACK), 15),
    // Ancestral Call: T:grantedeffects r9351 SupportAncestralCall, STRENGTH, allowed types
    // MeleeSingleTarget (our Strike tag: T:activeskills gives it to heavy_strike r189 and
    // molten_strike r453, not to ground_slam r6 or shield_crush r1747). Value:
    // support_spirit_strike_damage_+%_final (negative: less damage). Its tags as the gem shows them.
    ANCESTRAL_CALL("Ancestral Call Support", SocketColour.RED, "ancestral_call", 130, tags(SkillTag.STRIKE),
            tags(SkillTag.MELEE, SkillTag.STRIKE), -19),
    // Melee Splash: T:grantedeffects r2614 SupportMeleeSplash, STRENGTH, allowed types MeleeSingleTarget
    // (our Strike tag, as Ancestral Call); cost multiplier 130 (T:grantedeffectsperlevel r24823). Value:
    // melee_splash_area_of_effect_+%_final (more splash area). Tags as T:gemeffects r337 shows them.
    MELEE_SPLASH("Melee Splash Support", SocketColour.RED, "melee_splash", 130, tags(SkillTag.STRIKE),
            tags(SkillTag.MELEE, SkillTag.ATTACK, SkillTag.STRIKE, SkillTag.AREA), 0),
    // Lifetap: T:grantedeffects r12274 SupportLifetap, STRENGTH, no allowed types (any skill; its only
    // excluded type, Blessing, is on no skill here); cost multiplier 300 (T:grantedeffectsperlevel
    // r70523). Value: support_lifetap_damage_+%_final_while_buffed; second value:
    // support_lifetap_spent_life_threshold. Tags as T:gemeffects r891 shows them.
    LIFETAP("Lifetap Support", SocketColour.RED, "lifetap", 300, tags(SkillTag.ATTACK, SkillTag.SPELL),
            tags(SkillTag.DURATION), 10),
    // Flamewood: T:grantedeffects r12638 SupportFlamewood, allowed types SummonsTotem (our Totem tag: Decoy
    // Totem; not Totemable skills such as Leap Slam or Vitality); cost multiplier 140 at every level
    // (T:grantedeffectsperlevel from r77276). A supported totem hit by an enemy launches Avenging Flame
    // at it (Totem.struckBy, SkillEffects.launchFlame). Value: the bolt's fire damage as a % of the
    // totem's maximum life; second value: its extra radius in units (T:grantedeffectstatsetsperlevel
    // AvengingFlame r78313-r78318). Tags as T:gemeffects SupportFlamewood shows them.
    FLAMEWOOD("Flamewood Support", SocketColour.RED, "flamewood", 140, tags(SkillTag.TOTEM),
            tags(SkillTag.TOTEM, SkillTag.SPELL, SkillTag.AREA, SkillTag.FIRE, SkillTag.PROJECTILE, SkillTag.TRIGGER), 80),
    // The Witch's first support gem (T:characters r1 StartSupportGem -> T:skillgems r342
    // SupportGemArcaneSurge, Intelligence 100%, GemColour 3 = blue). T:gemeffects r605 SupportArcaneSurge ->
    // T:grantedeffects r8771: allowed types Spell (its excluded types: totems, traps, mines, reservation
    // skills, none of which is a spell here). Cost multiplier 130 at every level (T:grantedeffectsperlevel
    // r51210-r51215). Value: support_arcane_surge_spell_damage_+%_final_while_you_have_arcane_surge; second
    // value: support_arcane_surge_gain_buff_on_mana_use_threshold (T:grantedeffectstatsetsperlevel
    // r50819-r50824). The mana paid for linked spells adds up toward the threshold, which gives the
    // Arcane Surge buff (Player.payArcaneSurge, SupportedSkill.ArcaneSurge).
    ARCANE_SURGE("Arcane Surge Support", SocketColour.BLUE, "arcane_surge", 130, tags(SkillTag.SPELL),
            tags(SkillTag.ARCANE, SkillTag.SPELL, SkillTag.DURATION), 14),
    // The Shadow's first support gem (T:characters r5 StartSupportGem -> T:skillgems r330 SupportGemLesserPoison,
    // GemColour 2 = green; T:grantedeffects r6974 SupportChanceToPoison, letter O, Attribute DEXTERITY, allowed
    // types Damage and Attack, none excluded; T:gemeffects r593 GemTags chaos, dexterity, support). Cost
    // multiplier 120 (T:grantedeffectsperlevel r48614). Value: base_chance_to_poison_on_hit_% (T:grantedeffectstatsets
    // r6978 = 40); second and third values: its added chaos damage per level (T:grantedeffectstatsetsperlevel
    // r48364-r48369 BaseResolvedValues). Which skills it takes: supports.
    CHANCE_TO_POISON("Chance to Poison Support", SocketColour.GREEN, "chance_to_poison", 120,
            tags(SkillTag.ATTACK, SkillTag.SPELL), tags(SkillTag.CHAOS), 40),
    // The Templar's first support gem (T:characters r6 StartSupportGem -> T:skillgems r854 SupportGemHallow, Strength
    // 60% / Intelligence 40%, GemColour 1 = red; T:grantedeffects r13080 SupportHallow, letter ★, allowed type Melee,
    // excluded SummonsTotem, RemoteMined, OtherThingUsesSkill, Trapped (no mine or trap here; totems are refused by
    // supports); T:gemeffects r1299 GemTags physical, fire, support, melee, attack). Cost multiplier 110
    // (T:grantedeffectsperlevel r80961). Value: hallowing_flame_duration_ms (T:grantedeffectstatsets r13016 = 6000);
    // second value: hallowing_flame_magnitude_+% (T:grantedeffectstatsetsperlevel r80257-r80262). The supported
    // skill's melee hits inflict Hallowing Flame (Monster.inflictHallowingFlame, ZoneScene.hitMonster).
    HALLOW("Hallow Support", SocketColour.RED, "hallow", 110, tags(SkillTag.MELEE),
            tags(SkillTag.PHYSICAL, SkillTag.FIRE, SkillTag.MELEE, SkillTag.ATTACK), 6000),
    // The Scion's first support gem (T:characters r2 StartSupportGem -> T:skillgems r735 SupportGemPrismaticBurst,
    // Dexterity 40% / Intelligence 60%, GemColour 3 = blue; T:grantedeffects r12766 SupportPrismaticBurst, letter J,
    // allowed type Attack, excluded Triggered, RemoteMined, Trapped, DisallowTriggerSupports (no such skill here);
    // T:gemeffects SupportPrismaticBurst GemTags spell, area, fire, cold, lightning, random_element, trigger). Cost
    // multiplier 130 (T:grantedeffectsperlevel r76148). Value: trigger_prismatic_burst_on_hit_%_chance
    // (T:grantedeffectstatsets r12707 = 100). The supported attack's hits trigger the Prismatic Burst spell
    // (ZoneScene.triggerPrismaticBurst; its numbers are the burst lines of gem_levels.txt).
    PRISMATIC_BURST("Prismatic Burst Support", SocketColour.BLUE, "prismatic_burst", 130, tags(SkillTag.ATTACK),
            tags(SkillTag.SPELL, SkillTag.AREA, SkillTag.FIRE, SkillTag.COLD, SkillTag.LIGHTNING, SkillTag.RANDOM_ELEMENT,
                    SkillTag.TRIGGER), 100);

    // Avenging Flame's constants: its base radius (T:grantedeffectstatsets AvengingFlame ConstantStatsValues
    // [13], active_skill_base_area_of_effect_radius, units) and the cooldown between two bolts of one totem
    // (T:grantedeffectsperlevel AvengingFlame r78981 Cooldown). How long a bolt flies is not in the tables
    // (reference F5): 500 ms, the spec's guess.
    public static final int FLAMEWOOD_RADIUS_UNITS = 13;
    public static final int FLAMEWOOD_COOLDOWN_MILLIS = 1000;
    public static final int FLAMEWOOD_FLIGHT_MILLIS = 500;
    // Its tag line's order (T:gemeffects SupportFlamewood GemTags: totem, spell, area, fire, projectile,
    // trigger; strength and grants_active_skill are not shown).
    private static final List<SkillTag> FLAMEWOOD_TAG_ORDER = List.of(SkillTag.TOTEM, SkillTag.SPELL, SkillTag.AREA,
            SkillTag.FIRE, SkillTag.PROJECTILE, SkillTag.TRIGGER);

    // Arcane Surge's constant stats (T:grantedeffectstatsets r8759 SupportArcaneSurge ConstantStatsValues
    // [4000, 20, 30]: support_arcane_surge_base_duration_ms, support_arcane_surge_cast_speed_+%,
    // support_arcane_surge_mana_regeneration_rate_+%), and its level 1 mana threshold (r50819). The buff
    // (T:buffdefinitions r895 arcane_surge) lasts the duration and gives the cast speed and mana
    // regeneration to the player (Player.startArcaneSurge).
    public static final int ARCANE_SURGE_DURATION_MILLIS = 4000;
    public static final int ARCANE_SURGE_CAST_SPEED = 20;
    public static final int ARCANE_SURGE_MANA_REGENERATION = 30;
    public static final int ARCANE_SURGE_THRESHOLD = 15;
    // Its tag line's order (T:gemeffects r605 GemTags: arcane, intelligence, support, spell, duration;
    // the attribute and "support" are not shown as tags).
    private static final List<SkillTag> ARCANE_SURGE_TAG_ORDER = List.of(SkillTag.ARCANE, SkillTag.SPELL,
            SkillTag.DURATION);

    // Burning Arrow's constant stats (T:grantedeffectstatsets r2065 BurningArrow ConstantStatsValues [25, 100]:
    // base_chance_to_ignite_%, skill_physical_damage_%_to_convert_to_fire).
    public static final int BURNING_ARROW_IGNITE_CHANCE = 25;
    public static final int BURNING_ARROW_FIRE_CONVERSION = 100;
    // The item classes it can be used with (T:activeskills r254 burning_arrow WeaponRestriction_ItemClassesKeys:
    // Bow), and the line saying so, built from the class as the game's "Requires a ..." lines are.
    private static final Set<String> BOW_WEAPONS = Set.of("Bow");
    public static final String REQUIRES_BOW = requiresLine("Bow");

    // Double Strike's constant stats (T:grantedeffectstatsets r280 DoubleStrike ConstantStatsValues [1, 25]:
    // base_skill_number_of_additional_hits, bleed_on_hit_with_attacks_%): one more hit per use, and a
    // chance to cause bleeding with each hit. The second hit comes this long after the first: not in the
    // tables (reference, worked numbers), the spec's 150 ms (unverified).
    public static final int DOUBLE_STRIKE_ADDITIONAL_HITS = 1;
    public static final int DOUBLE_STRIKE_BLEED_CHANCE = 25;
    public static final int DOUBLE_STRIKE_GAP_MILLIS = 150;
    // The item classes it can be used with (T:activeskills r29 double_strike WeaponRestriction_ItemClassesKeys;
    // no Unarmed entry), and the line saying so, built from that list (requiresLine).
    private static final Set<String> DOUBLE_STRIKE_WEAPONS = Set.of("Claw", "Dagger", "One Hand Sword",
            "Thrusting One Hand Sword", "One Hand Axe", "One Hand Mace", "Sceptre", "Staff", "Two Hand Sword",
            "Two Hand Axe", "Two Hand Mace", "Warstaff", "Rune Dagger");
    // The game's stat text of bleed_on_hit_with_attacks_% (metadata/statdescriptions/skill_stat_descriptions.csd:
    // "{0}% chance to cause Bleeding"), and Double Strike's description (T:activeskills r29), whole.
    private static final String BLEED_CHANCE_LINE = "%d%% chance to cause Bleeding";
    public static final String DOUBLE_STRIKE_DESCRIPTION = "Performs two fast strikes with a melee weapon.";
    // The weapon classes that are melee weapons: every weapon class but the ranged ones (Bow, Wand). A
    // weapon list made only of these reads "Requires a Melee Weapon" (requiresLine).
    private static final Set<String> MELEE_WEAPON_CLASSES = Set.of("Claw", "Dagger", "One Hand Sword",
            "Thrusting One Hand Sword", "One Hand Axe", "One Hand Mace", "Sceptre", "Staff", "Two Hand Sword",
            "Two Hand Axe", "Two Hand Mace", "Warstaff", "Rune Dagger");
    public static final String REQUIRES_DOUBLE_STRIKE_WEAPON = requiresLine(DOUBLE_STRIKE_WEAPONS);

    // Viper Strike's constant stats (T:grantedeffectstatsets r1103 ViperStrike ConstantStatsValues [60, 60, 4000,
    // -20, -30]: skill_physical_damage_%_to_convert_to_chaos, base_chance_to_poison_on_hit_%,
    // base_skill_effect_duration; the last two are its dual-wield changes, out of scope with one weapon).
    public static final int VIPER_STRIKE_CHAOS_CONVERSION = 60;
    public static final int VIPER_STRIKE_POISON_CHANCE = 60;
    public static final int VIPER_STRIKE_DURATION_MILLIS = 4000;
    // The item classes it can be used with (T:activeskills r149 viper_strike WeaponRestriction_ItemClassesKeys, in
    // the table's order; no Unarmed entry), and the line saying so, built from that list (requiresLine).
    private static final List<String> VIPER_STRIKE_WEAPONS = List.of("Claw", "Dagger", "One Hand Sword",
            "Thrusting One Hand Sword", "Two Hand Sword", "Rune Dagger");
    public static final String REQUIRES_VIPER_STRIKE_WEAPON = requiresLine(VIPER_STRIKE_WEAPONS);
    // T:activeskills r149 Description, whole; and the game's stat text of base_chance_to_poison_on_hit_%
    // (metadata/statdescriptions/skill_stat_descriptions.csd: "{0}% chance to Poison on Hit").
    public static final String VIPER_STRIKE_DESCRIPTION = "Hits enemies, converting some of your physical damage to "
            + "chaos damage and inflicting poison which will be affected by modifiers to skill duration. If dual "
            + "wielding, will strike with both weapons. Requires a claw, dagger or sword.";
    public static final String POISON_CHANCE_LINE = "%d%% chance to Poison on Hit";
    // Its tag line's order (T:gemeffects r164 GemTags: attack, duration, melee, strike, chaos; dexterity and
    // grants_active_skill are not shown).
    private static final List<SkillTag> VIPER_STRIKE_TAG_ORDER = List.of(SkillTag.ATTACK, SkillTag.DURATION,
            SkillTag.MELEE, SkillTag.STRIKE, SkillTag.CHAOS);

    // Holy Strike's constant stats (T:grantedeffectstatsets r11402 HolyStrike ConstantStatsValues [10000, 50, 2]:
    // base_skill_effect_duration, skill_physical_damage_%_to_convert_to_lightning, base_from_skill_shock_art_variation
    // (a look only, not used)). The duration is how long each Holy Armament lives (HolyArmament).
    public static final int HOLY_STRIKE_LIGHTNING_CONVERSION = 50;
    public static final int HOLY_STRIKE_DURATION_MILLIS = 10000;
    // The item classes it can be used with (T:activeskills r1606 holy_strike WeaponRestriction_ItemClassesKeys, in the
    // table's order; no Unarmed entry), and the line saying so, built from that list (requiresLine).
    private static final List<String> HOLY_STRIKE_WEAPONS = List.of("One Hand Mace", "Two Hand Mace", "Staff",
            "Warstaff", "Sceptre");
    public static final String REQUIRES_HOLY_STRIKE_WEAPON = requiresLine(HOLY_STRIKE_WEAPONS);
    // T:activeskills r1606 Description, whole.
    public static final String HOLY_STRIKE_DESCRIPTION = "Infuse your weapon with holy energy and swing. Successfully "
            + "hitting an enemy will summon forth a copy of your Main Hand weapon as a Holy Armament. These Holy "
            + "Armaments are undamageable minions, and will attack the enemies you target with Holy Strike. Requires a "
            + "Mace, Sceptre or Staff.";
    // Its tag line's order (T:gemeffects r1186 GemTags: minion, attack, melee, strike, lightning, duration; strength
    // and grants_active_skill are not shown).
    private static final List<SkillTag> HOLY_STRIKE_TAG_ORDER = List.of(SkillTag.MINION, SkillTag.ATTACK,
            SkillTag.MELEE, SkillTag.STRIKE, SkillTag.LIGHTNING, SkillTag.DURATION);

    // Hallowing Flame (T:buffdefinitions r2705 hallowing_flame_debuff, stat self_attack_physical_damage_%_to_add_as_fire):
    // the next attack hit on the monster gains this much of its physical damage as extra fire. Its size is in no
    // dumped table (reference F5): the spec's 30%, unverified.
    public static final int HALLOWING_FLAME_FIRE_PERCENT = 30;
    // The buff's own text (T:buffdefinitions r2705 Description) and the support's (T:grantedeffects r13080
    // SupportDescription).
    public static final String HALLOWING_FLAME_TEXT = "The next attack hit against you will gain a portion of physical "
            + "damage as extra fire.";
    public static final String HALLOW_DESCRIPTION = "Supports melee attacks you use yourself. Does not modify skills "
            + "used by minions.";
    // Its tag line's order (T:gemeffects r1299 GemTags: physical, fire, support, melee, attack).
    private static final List<SkillTag> HALLOW_TAG_ORDER = List.of(SkillTag.PHYSICAL, SkillTag.FIRE, SkillTag.MELEE,
            SkillTag.ATTACK);

    // Spectral Throw's constant stat (T:grantedeffectstatsets r2889 spectral_throw_forget_hit_list_time_override): a
    // monster the thrown weapon hit is forgotten after this long, so it can be hit again (on the way back).
    public static final int SPECTRAL_THROW_FORGET_HIT_MILLIS = 225;
    // The item classes it can be used with (T:activeskills r367 spectral_throw WeaponRestriction_ItemClassesKeys, in the
    // table's order; no Bow, Wand or Unarmed entry), and the line saying so, built from that list (requiresLine: every
    // melee class, so "Requires a Melee Weapon").
    private static final List<String> SPECTRAL_THROW_WEAPONS = List.of("Claw", "Dagger", "One Hand Sword",
            "Thrusting One Hand Sword", "One Hand Axe", "One Hand Mace", "Sceptre", "Staff", "Two Hand Sword",
            "Two Hand Axe", "Two Hand Mace", "Warstaff", "Rune Dagger");
    public static final String REQUIRES_SPECTRAL_THROW_WEAPON = requiresLine(SPECTRAL_THROW_WEAPONS);
    // T:activeskills r367 Description, whole.
    public static final String SPECTRAL_THROW_DESCRIPTION = "Throws a spectral copy of your melee weapon. It flies out "
            + "and then returns to you, in a spinning attack that damages enemies in its path.";

    // Prismatic Burst's spell (T:grantedeffects r12767 PrismaticBurst, T:activeskills r1827 prismatic_burst): its name,
    // its critical strike chance (T:grantedeffectstatsetsperlevel r75482 SpellCritChance 500 = 5.00%; shown only: the
    // game has no critical strikes yet), and its description, whole.
    public static final String PRISMATIC_BURST_SPELL = "Prismatic Burst";
    public static final double PRISMATIC_BURST_CRIT_CHANCE = 5;
    public static final String PRISMATIC_BURST_SPELL_DESCRIPTION = "Chooses an element at random and deals damage of "
            + "that type in an area. Having higher strength makes it more likely to choose fire, higher dexterity makes "
            + "it more likely to choose cold, and higher intelligence makes it more likely to choose lightning.";
    // Its radius around the monster hit, px: the base is not in the dumped tables (only active_skill_base_radius_+, 0
    // at level 1, reference F6): the spec's 100 px (unverified); each extra unit adds Player.PIXELS_PER_UNIT.
    public static final double PRISMATIC_BURST_RADIUS = 100;
    // The support's line (worded from trigger_prismatic_burst_on_hit_%_chance; the stat texts are not dumped) and its
    // description (T:grantedeffects r12766 SupportDescription), whole.
    public static final String PRISMATIC_BURST_TRIGGER_LINE = "Supported Skills Trigger Prismatic Burst on Hit, %d%% chance";
    public static final String PRISMATIC_BURST_DESCRIPTION = "Supports attacks, causing them to trigger the Prismatic "
            + "Burst spell. Cannot support triggered attacks or attacks used by things other than you. Cannot modify the "
            + "skills of minions.";
    // Its tag line's order (T:gemeffects SupportPrismaticBurst GemTags: intelligence, support, grants_active_skill, spell,
    // area, fire, cold, lightning, random_element, trigger; the attribute, support and grants_active_skill not shown).
    private static final List<SkillTag> PRISMATIC_BURST_TAG_ORDER = List.of(SkillTag.SPELL, SkillTag.AREA, SkillTag.FIRE,
            SkillTag.COLD, SkillTag.LIGHTNING, SkillTag.RANDOM_ELEMENT, SkillTag.TRIGGER);

    // Melee Splash's constant stat (T:grantedeffectstatsets r2623
    // support_melee_splash_damage_+%_final_for_splash): the splash hits deal this much less.
    public static final int MELEE_SPLASH_DAMAGE = -40;
    // The splash's radius around the struck monster at level 1, in px: not in the tables (the base
    // area comes from the skill's own area stat, which a single-target strike lacks; reference F4,
    // unverified: the spec's 90 px). Each level's area of effect % multiplies it.
    public static final double MELEE_SPLASH_RADIUS = 90;
    // Lifetap's constant stat (T:grantedeffectstatsets r12223 support_base_lifetap_buff_duration), and
    // its buff's name (T:buffdefinitions r1853 lifetap_buff). The buff's flask bonus is left out: its
    // size is not in the tables.
    public static final int LIFETAP_BUFF_MILLIS = 4000;
    public static final String LIFETAP_BUFF_NAME = "Lifetap";
    // Its tag line's order (T:gemeffects r337: melee, attack, strike, area).
    private static final List<SkillTag> MELEE_SPLASH_TAG_ORDER = List.of(SkillTag.MELEE, SkillTag.ATTACK,
            SkillTag.STRIKE, SkillTag.AREA);

    // Chance to Bleed's constant chance to cause bleeding with attack hits (T:grantedeffectstatsets
    // r6976 bleed_on_hit_with_attacks_% = 25).
    public static final int BLEED_CHANCE = 25;
    // Momentum's constants (T:grantedeffectstatsets r8758): each stack lasts this long
    // (support_momentum_base_buff_duration_ms), and a stack that ends gives this much increased
    // movement speed (support_momentum_movement_speed_+%_per_stack_removed), for the same time
    // (that time is not in the rows: unverified reading, reference F6).
    public static final int MOMENTUM_DURATION_MILLIS = 1500;
    public static final int MOMENTUM_MOVEMENT_PER_STACK = 15;
    // Ancestral Call's extra strikes (T:grantedeffectstatsets r9335 melee_attack_number_of_spirit_strikes
    // = 2). Where its extra targets may stand is not in the tables (reference F7, unverified): the
    // spec's numbers, from the player's feet.
    public static final int SPIRIT_STRIKES = 2;
    public static final double SPIRIT_STRIKE_RANGE = 250;
    public static final double SPIRIT_STRIKE_MIN_DISTANCE = 60;

    // Ruthless Support's other level 1 numbers. Every this many uses is a ruthless blow
    // (T:grantedeffectstatsets r8757 support_ruthless_big_hit_max_count = 3); a ruthless blow
    // deals this much more damage with ailments (r50739
    // support_ruthless_blow_ailment_damage_from_melee_hits_+%_final = 70) and stuns for this
    // long (r8757 support_ruthless_big_hit_stun_base_duration_override_ms = 800). There is no
    // bleeding yet: those two are only noted on the blow.
    public static final int RUTHLESS_EVERY = 3;
    public static final int RUTHLESS_AILMENT_DAMAGE = 70;
    public static final int RUTHLESS_STUN_MILLIS = 800;

    // Molten Strike's constant stats (T:grantedeffectstatsets r3773 MoltenStrike):
    // skill_physical_damage_%_to_convert_to_fire = 60, base_number_of_projectiles = 4.
    public static final int MOLTEN_STRIKE_FIRE_CONVERSION = 60;
    public static final int MOLTEN_STRIKE_BALLS = 4;
    // Its balls deal 50% less damage than the strike: not in the tables (StatSet2 of
    // T:grantedeffects r3765 is empty); the wiki's 3.7.0 change
    // (https://pathofexile.fandom.com/wiki/Molten_Strike), unverified.
    public static final int MOLTEN_STRIKE_BALL_LESS_DAMAGE = 50;

    // Shield Crush adds its per-15 damage for each full this much of the shield's armour and
    // evasion (the stat's name: ..._per_15_shield_armour_and_evasion_rating; floor, unverified).
    public static final int SHIELD_CRUSH_ARMOUR_STEP = 15;
    // Its attack critical strike chance, percent (T:grantedeffectstatsetsperlevel r71325
    // AttackCritChance 500). Kept for the tooltip: the game has no critical strikes yet.
    public static final double SHIELD_CRUSH_CRIT_CHANCE = 5;
    public static final String REQUIRES_SHIELD = "Requires a Shield";

    // Ground Slam's constant stat: base_stun_threshold_reduction_+% = 25
    // (T:grantedeffectstatsets r9871 ConstantStatsValues).
    public static final int GROUND_SLAM_STUN_THRESHOLD_REDUCTION = 25;
    // The item classes it can be used with (T:activeskills r6 ground_slam
    // WeaponRestriction_ItemClassesKeys; "Unarmed" is no weapon at all), and its description's
    // line for them.
    private static final Set<String> GROUND_SLAM_WEAPONS = Set.of("One Hand Mace", "Sceptre", "Staff",
            "Two Hand Mace", "One Hand Axe", "Two Hand Axe", Player.UNARMED_CLASS, "Warstaff");
    public static final String REQUIRES_SLAM_WEAPON = "Requires an Axe, Mace, Sceptre, Staff or Unarmed";

    // Steelskin's constant stats (T:grantedeffectstatsets r10932 QuickGuard): the share of each
    // hit the guard takes (quick_guard_damage_absorbed_%) and how long it lasts
    // (base_skill_effect_duration, ms). Its implicit display_this_skill_cooldown_does_not_recover_during_buff
    // holds the cooldown while the buff is up (T:grantedeffects r10973's CooldownNotRecoverDuringActive
    // flag is false: the stat is followed).
    public static final int STEELSKIN_ABSORBED_PERCENT = 70;
    public static final int STEELSKIN_DURATION_MILLIS = 1500;
    // The lines of the game's stat descriptions (metadata/statdescriptions/skill_stat_descriptions.csd:
    // quick_guard_damage_absorbed_% with quick_guard_damage_absorb_limit, and
    // display_this_skill_cooldown_does_not_recover_during_buff).
    private static final String GUARD_ABSORB_LINE = "%d%% of Damage from Hits is taken from the Buff before Life or Energy Shield";
    private static final String GUARD_LIMIT_LINE = "Buff can take %d Damage";
    private static final String GUARD_COOLDOWN_LINE = "This Skill's Cooldown does not recover during its effect";

    // Vigilant Strike's constant stat gain_fortify_on_melee_hit_ms (T:grantedeffectstatsets r5094):
    // how long the Fortify of a hit lasts, and its line in the game's stat descriptions
    // (metadata/statdescriptions/skill_stat_descriptions.csd, gain_fortify_on_melee_hit_ms).
    public static final int VIGILANT_STRIKE_FORTIFY_MILLIS = 8000;
    private static final String FORTIFY_LINE = "Melee Hits Fortify for %d seconds";
    // The weapons it allows: "Requires a Melee Weapon" (T:activeskills vigilant_strike Description).
    // The table lists no classes for it: the project reads it as every melee class and bare hands,
    // so only a bow or a wand is refused.
    private static final Set<String> NOT_MELEE_WEAPONS = Set.of("Bow", "Wand");
    public static final String REQUIRES_MELEE_WEAPON = "Requires a Melee Weapon";

    // Decoy Totem's constant stats (T:grantedeffectstatsets r2206 DecoyTotem, ConstantStatsValues):
    // how long its totem stands (base_totem_duration, ms) and how far from the player it can be put
    // (base_totem_range, units), and the game's description (T:activeskills r281).
    public static final int TOTEM_DURATION_MILLIS = 8000;
    public static final int TOTEM_RANGE_UNITS = 60;
    public static final String DECOY_TOTEM_DESCRIPTION = "Summons a totem that taunts nearby monsters to attack it.";
    // Its tag line's order (spec 055; T:gemeffects r288 lists totem, spell, area).
    private static final List<SkillTag> DECOY_TOTEM_TAG_ORDER = List.of(SkillTag.SPELL, SkillTag.TOTEM,
            SkillTag.DURATION, SkillTag.AREA, SkillTag.COOLDOWN);

    // Shield Charge's constant stats (T:grantedeffectstatsets r216 ConstantStatsValues [75, 100]): up
    // to this much more damage (shield_charge_damage_+%_maximum) and this much lower stun threshold
    // (shield_charge_scaling_stun_threshold_reduction_+%_at_maximum_range) at the maximum distance, in
    // a straight line from none at the start (the line is the spec's reading, unverified).
    public static final int CHARGE_DAMAGE_AT_MAXIMUM = 100;
    public static final int CHARGE_STUN_REDUCTION_AT_MAXIMUM = 75;
    // Its attack time (T:grantedeffectsperlevel r2562-r2567 AttackTime 500, every level): only logged,
    // the charge lasts as long as its run takes.
    public static final int CHARGE_ATTACK_TIME_MILLIS = 500;
    // How far a charge goes at most: not in the rows read (reference F5): the spec's 60 units, which
    // at 8.7 px a unit make 522 px, rounded to the spec's 520 px (unverified). A use that would move
    // less than CHARGE_SHORTEST px is refused (spec 056).
    public static final int CHARGE_MAXIMUM_UNITS = 60;
    public static final double CHARGE_MAXIMUM_DISTANCE = 520;
    public static final double CHARGE_SHORTEST = 40;
    // How far a monster in the way is pushed aside, and the radius of the slam at the end (spec 056,
    // unverified: not in the tables).
    public static final double CHARGE_PUSH = 60;
    public static final double CHARGE_SLAM_RADIUS = 70;
    // The game's description (T:activeskills r16 shield_charge Description, the row of the gem's
    // T:grantedeffects r216), whole.
    public static final String SHIELD_CHARGE_DESCRIPTION = "Charges at a targeted location or enemy, pushing away "
            + "enemies in your path and repeatedly dealing off-hand damage in a small area in front of you. You deal "
            + "damage in a larger area when you reach the target. The further you travel, the more damage you deal, "
            + "and the greater your chance of stunning enemies.";
    // Its tag line's order (T:gemeffects r38 GemTags: attack, melee, area, movement, travel, physical).
    private static final List<SkillTag> SHIELD_CHARGE_TAG_ORDER = List.of(SkillTag.ATTACK, SkillTag.MELEE,
            SkillTag.AREA, SkillTag.MOVEMENT, SkillTag.TRAVEL, SkillTag.PHYSICAL);

    // Leap Slam's cast time (T:grantedeffects r113 CastTime 1400) and its constant
    // additional_weapon_base_attack_time_ms (T:grantedeffectstatsets r113 ConstantStatsValues 550):
    // the tooltip shows the first, both are only logged (the jump lasts LEAP_MILLIS).
    public static final int LEAP_CAST_TIME_MILLIS = 1400;
    public static final int LEAP_EXTRA_ATTACK_TIME_MILLIS = 550;
    // Its slam's radius (active_skill_base_area_of_effect_radius 15, same row), in units and in px
    // at Player.PIXELS_PER_UNIT (130.5, the spec's 130).
    public static final int LEAP_RADIUS_UNITS = 15;
    public static final double LEAP_RADIUS = 130;
    // The jump's geometry is not in the rows read (reference F4, F5; unverified, the spec's numbers):
    // a cursor closer than LEAP_SHORTEST px is moved out to it, one further than LEAP_LONGEST px (60
    // units, as Shield Charge) is brought in to it; the jump lasts LEAP_MILLIS whatever its length and
    // lifts the picture up to LEAP_ARC px at its middle. A landing point that is not open ground is
    // moved back toward the start, at least LEAP_LANDING_BACK px.
    // LEAP_MILLIS and LEAP_ARC are read on real footage (spec 124, YouTube EQYAeIBkVTA 24:43.0-24:43.4, stills
    // 1481-1484-0.1 f011-f015): the feet leave the ground between f011 and f012 and are down by f015, about
    // 0.35 s in the air (was 500 ms); the body rises about 0.95 of the character's height at the top (0.8 to
    // 1.2 read by eye), 0.95 x our standing Marauder's 123 px = 117 px (was 60).
    public static final double LEAP_SHORTEST = 70;
    public static final double LEAP_LONGEST = 520;
    public static final int LEAP_LONGEST_UNITS = 60;
    public static final int LEAP_MILLIS = 350;
    public static final double LEAP_ARC = 117;
    public static final double LEAP_LANDING_BACK = 40;
    // The slam's knock back (leap_slam_always_knockback_within_range) throws each monster in the radius
    // out to LEAP_KNOCKBACK_PAST px past its edge, and a monster closer than LEAP_PUSH_OUT px to the
    // landing point is first pushed out to it ("Enemies you would land on are pushed out of the way").
    // Both distances are the spec's (unverified).
    public static final double LEAP_KNOCKBACK_PAST = 20;
    public static final double LEAP_PUSH_OUT = 30;
    // The item classes it can be used with (T:activeskills r24 leap_slam WeaponRestriction_ItemClassesKeys:
    // no Unarmed), and the last sentence of its description for them.
    private static final Set<String> LEAP_SLAM_WEAPONS = Set.of("One Hand Sword", "Thrusting One Hand Sword",
            "One Hand Axe", "One Hand Mace", "Sceptre", "Staff", "Two Hand Sword", "Two Hand Axe", "Two Hand Mace",
            "Warstaff");
    public static final String REQUIRES_LEAP_WEAPON = "Requires an Axe, Mace, Sceptre, Sword or Staff";
    // The game's description (T:activeskills r24 Description), whole.
    public static final String LEAP_SLAM_DESCRIPTION = "Jump through the air, damaging and knocking back enemies with "
            + "your weapon where you land. Enemies you would land on are pushed out of the way. " + REQUIRES_LEAP_WEAPON + ".";
    // Its stat lines in the game's words (as poedb.tw/us/Leap_Slam shows them: the stat descriptions of
    // stun_duration_+%_vs_enemies_that_are_on_full_life and always_stun_enemies_that_are_on_full_life).
    private static final String FULL_LIFE_STUN_LINE = "%d%% increased Stun Duration against Enemies that are on Full Life";
    private static final String ALWAYS_STUN_LINE = "Damaging Hits always Stun Enemies that are on Full Life";
    // Its tag line's order (T:gemeffects r13 GemTags: attack, area, melee, movement, travel, slam). Totemable
    // is a skill type, not a gem tag: it is not shown.
    private static final List<SkillTag> LEAP_SLAM_TAG_ORDER = List.of(SkillTag.ATTACK, SkillTag.AREA,
            SkillTag.MELEE, SkillTag.MOVEMENT, SkillTag.TRAVEL, SkillTag.SLAM);

    // Vitality's description (T:activeskills r241 Description, whole) and its tag line's order
    // (T:gemeffects r245 GemTags: aura, strength, grants_active_skill, spell, area).
    public static final String VITALITY_DESCRIPTION = "Casts an aura that grants life regeneration to you and your allies.";
    private static final List<SkillTag> VITALITY_TAG_ORDER = List.of(SkillTag.AURA, SkillTag.SPELL, SkillTag.AREA);

    // The warcries' descriptions (T:activeskills r20 and r1278 Description, whole) and their tag lines' order
    // (T:gemeffects r41 EnduringCry GemTags: warcry, strength, grants_active_skill, area, duration; r832
    // IntimidatingCry: the same and physical). Buff and Cooldown are skill types, not gem tags: not shown.
    public static final String ENDURING_CRY_DESCRIPTION = "Performs a warcry, taunting all nearby enemies to attack "
            + "the user and granting a buff to the user and nearby allies. The user and allied players also gain "
            + "endurance charges.";
    public static final String INTIMIDATING_CRY_DESCRIPTION = "Performs a warcry, taunting nearby enemies to attack "
            + "the user and exerting subsequent attacks. The user and nearby allies gain a buff that grants movement "
            + "speed.";
    private static final List<SkillTag> ENDURING_CRY_TAG_ORDER = List.of(SkillTag.WARCRY, SkillTag.AREA,
            SkillTag.DURATION);

    // The other skills' descriptions, whole (T:activeskills Description of heavy_strike r189,
    // ground_slam r6, molten_strike r453, vigilant_strike r618, steelskin r1491, shield_crush r1747,
    // fireball r84).
    public static final String HEAVY_STRIKE_DESCRIPTION = "Attacks enemies with a forceful blow. Requires a Mace, "
            + "Sceptre, Axe, Sword or Staff.";
    public static final String GROUND_SLAM_DESCRIPTION = "Slams the ground in front of you, creating a wave that "
            + "travels forward and damages enemies with an increased chance to stun. The wave deals more damage to "
            + "closer enemies. " + REQUIRES_SLAM_WEAPON + ".";
    public static final String MOLTEN_STRIKE_DESCRIPTION = "Infuses your melee weapon with molten energies to attack "
            + "with physical and fire damage. This attack causes balls of molten magma to launch forth from the "
            + "enemies you hit, divided amongst all enemies hit by the strike. These will deal area attack damage to "
            + "enemies where they land.";
    public static final String VIGILANT_STRIKE_DESCRIPTION = "Attacks enemies with a powerful melee strike which "
            + "grants Fortification, reducing damage you take from hits. The cooldown can be bypassed by expending "
            + "an Endurance Charge. " + REQUIRES_MELEE_WEAPON + ".";
    public static final String STEELSKIN_DESCRIPTION = "Applies a buff which can take some of the damage from hits "
            + "for you before being depleted. Shares a cooldown with other Guard skills.";
    public static final String SHIELD_CRUSH_DESCRIPTION = "Swipe your shield, dealing area damage in three waves in "
            + "front of you. Enemies can be hit by two of the waves where they overlap.";
    public static final String FIREBALL_DESCRIPTION = "Unleashes a ball of fire towards a target which explodes, "
            + "damaging nearby foes.";
    // T:activeskills r254 burning_arrow Description, whole.
    public static final String BURNING_ARROW_DESCRIPTION = "Fires a burning arrow that deals fire damage and has a "
            + "chance to ignite.";
    // The tooltip box doesn't wrap its lines: a description is cut into lines of at most this
    // many characters.
    public static final int DESCRIPTION_WIDTH = 68;
    private static final List<SkillTag> INTIMIDATING_CRY_TAG_ORDER = List.of(SkillTag.WARCRY, SkillTag.AREA,
            SkillTag.DURATION, SkillTag.PHYSICAL);

    private final String displayName;
    private final SocketColour colour;
    private final String picture;
    private final boolean support;
    private final Set<SkillTag> tags;
    // The tags the gem's tooltip shows (a support: when they differ from the tags it supports).
    private final Set<SkillTag> shownTags;
    private final int manaCost;
    private final double effectiveness;
    private final double attackSpeedChange;
    private final double castTime;
    private final int minDamage;
    private final int maxDamage;
    private final int costMultiplier;
    private final double value;

    GemType(String displayName, SocketColour colour, String picture, Set<SkillTag> tags, int manaCost,
            double effectiveness, double attackSpeedChange, double castTime, int minDamage, int maxDamage) {
        this.displayName = displayName;
        this.colour = colour;
        this.picture = picture;
        this.support = false;
        this.tags = tags;
        this.shownTags = tags;
        this.manaCost = manaCost;
        this.effectiveness = effectiveness;
        this.attackSpeedChange = attackSpeedChange;
        this.castTime = castTime;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.costMultiplier = 100;
        this.value = 0;
    }

    GemType(String displayName, SocketColour colour, String picture, int costMultiplier, Set<SkillTag> supports, double value) {
        this(displayName, colour, picture, costMultiplier, supports, supports, value);
    }

    GemType(String displayName, SocketColour colour, String picture, int costMultiplier, Set<SkillTag> supports,
            Set<SkillTag> shownTags, double value) {
        this.displayName = displayName;
        this.colour = colour;
        this.picture = picture;
        this.support = true;
        this.tags = supports;
        this.shownTags = shownTags;
        this.manaCost = 0;
        this.effectiveness = 0;
        this.attackSpeedChange = 0;
        this.castTime = 0;
        this.minDamage = 0;
        this.maxDamage = 0;
        this.costMultiplier = costMultiplier;
        this.value = value;
    }

    // True if this support gem can support a skill with these tags.
    public boolean supports(Set<SkillTag> skillTags) {
        // An aura takes no support here: it deals no damage (Added Fire Damage would match its Spell tag,
        // Increased Area of Effect its Area tag, which only sizes its effect on allies), and it costs no
        // mana for Lifetap to turn into life (a life reservation is out of scope, spec 059).
        if (skillTags.contains(SkillTag.AURA)) {
            return false;
        }
        // Lifetap supports any skill that is not a blessing (none here): Steelskin and Decoy Totem too.
        if (this == LIFETAP) {
            return true;
        }
        // Flamewood supports only the skills that summon a totem (SummonsTotem): its bolt is the
        // totem's, so the totem's "no damage" doesn't matter.
        if (this == FLAMEWOOD) {
            return skillTags.contains(SkillTag.TOTEM);
        }
        // A guard skill or a totem deals no damage (base_deal_no_damage): none of the supports here,
        // all made for damage, works on it (Added Fire Damage would otherwise match its Spell tag,
        // Increased Area of Effect Decoy Totem's Area tag, which only sizes its taunt in the game).
        // A warcry deals no damage either (and its area scaling is out of scope, spec 060).
        if (!support || skillTags.contains(SkillTag.GUARD) || skillTags.contains(SkillTag.TOTEM)
                || skillTags.contains(SkillTag.WARCRY)) {
            return false;
        }
        // Chance to Poison takes the Damage and Attack types: every attack, and every spell left after the rules
        // above (the guard, totem, aura and warcry spells deal no damage), which here is Fireball (T:activeskills
        // r84 fireball has the Damage type). Its supported tags are Attack and Spell for that.
        for (SkillTag tag : tags) {
            if (skillTags.contains(tag)) {
                return true;
            }
        }
        return false;
    }

    // Lines of the gem's tooltip at level 1 (after the tags line).
    public List<String> describe() {
        return describe(1);
    }

    // Lines of the gem's tooltip at that level (after the tags line).
    public List<String> describe(int level) {
        String levelLine = "Level: " + level;
        if (support) {
            int value = (int) getValue(level);
            String effect = switch (this) {
                case ADDED_FIRE_DAMAGE -> "Supported Skills gain " + value + "% of Physical Damage as Extra Fire Damage";
                case FASTER_ATTACKS -> "Supported Skills have " + value + "% more Attack Speed";
                case MULTIPLE_PROJECTILES -> "Supported Skills fire " + value + " additional Projectiles, 15% less Projectile Damage";
                case INCREASED_AREA_OF_EFFECT -> "Supported Skills have " + value + "% increased Area of Effect";
                default -> "";
            };
            if (this == RUTHLESS) {
                return List.of(levelLine, "Cost & Reservation Multiplier: " + costMultiplier + "%",
                        "Every " + ordinal(RUTHLESS_EVERY) + " use of Supported Skills is a Ruthless Blow",
                        "Ruthless Blows deal " + value + "% more Melee Damage",
                        "Ruthless Blows deal " + ruthlessAilmentDamage(level) + "% more Damage with Ailments");
            }
            // The game's stat texts are not dumped: wording close to poewiki's (unverified).
            String cost = "Cost & Reservation Multiplier: " + costMultiplier + "%";
            if (this == CHANCE_TO_BLEED) {
                return List.of(levelLine, cost, "Supported Skills have " + BLEED_CHANCE + "% chance to cause Bleeding on Hit",
                        "Supported Skills deal " + value + "% more Bleeding Damage");
            }
            if (this == CHANCE_TO_POISON) {
                // The chance line is the game's text for base_chance_to_poison_on_hit_%; the added damage line is
                // worded as the game's "Adds {0} to {1} Chaos Damage" lines.
                return List.of(levelLine, cost, "Supported Skills have " + String.format(POISON_CHANCE_LINE, value),
                        "Supported Skills: Adds " + (int) getSecondValue(level) + " to " + (int) getThirdValue(level)
                                + " Chaos Damage");
            }
            if (this == HALLOW) {
                // The game's stat texts are not dumped: each fact in words close to the buff's own text (T:buffdefinitions
                // r2705); the 30% is the spec's (unverified). Then the support's description (T:grantedeffects r13080).
                List<String> lines = new java.util.ArrayList<>(List.of(levelLine, cost,
                        String.format(java.util.Locale.ROOT, "Supported Skills inflict Hallowing Flame on Melee Hit "
                                + "for %.2f seconds", getValue(level) / 1000.0),
                        "The next Attack Hit against an enemy with Hallowing Flame gains "
                                + HALLOWING_FLAME_FIRE_PERCENT + "% of its Physical Damage as Extra Fire Damage"));
                if (getSecondValue(level) > 0) {
                    lines.add((int) getSecondValue(level) + "% increased Hallowing Flame Magnitude");
                }
                lines.addAll(wrapped(HALLOW_DESCRIPTION, DESCRIPTION_WIDTH));
                return lines;
            }
            if (this == PRISMATIC_BURST) {
                // The trigger line from its stat; then the spell's own numbers at this level (cooldown as Steelskin's
                // line, the damage worded as Fireball's, the critical chance as Shield Crush's), then the support's
                // description (T:grantedeffects r12766).
                GemLevels.BurstRow burst = GemLevels.burst(this, level);
                List<String> lines = new java.util.ArrayList<>(List.of(levelLine, cost,
                        String.format(PRISMATIC_BURST_TRIGGER_LINE, value)));
                if (burst != null) {
                    lines.add(String.format(java.util.Locale.ROOT, "%s: Cooldown Time %.2f sec, Critical Strike Chance "
                                    + "%.2f%%", PRISMATIC_BURST_SPELL, burst.cooldownMillis() / 1000.0,
                            PRISMATIC_BURST_CRIT_CHANCE));
                    lines.add("Deals " + burst.minFire() + " to " + burst.maxFire() + " Fire, " + burst.minCold() + " to "
                            + burst.maxCold() + " Cold or " + burst.minLightning() + " to " + burst.maxLightning()
                            + " Lightning Damage");
                }
                lines.addAll(wrapped(PRISMATIC_BURST_DESCRIPTION, DESCRIPTION_WIDTH));
                return lines;
            }
            if (this == MOMENTUM) {
                return List.of(levelLine, cost,
                        "Supported Skills gain a Momentum stack on use, up to " + momentumMaxStacks(level) + " stacks",
                        value + "% increased Attack Speed per Momentum stack",
                        "Each stack lasts " + MOMENTUM_DURATION_MILLIS / 1000.0 + " seconds",
                        MOMENTUM_MOVEMENT_PER_STACK + "% increased Movement Speed per stack removed");
            }
            if (this == ANCESTRAL_CALL) {
                return List.of(levelLine, cost, "Supported Skills strike " + SPIRIT_STRIKES + " additional enemies",
                        "Supported Skills deal " + -value + "% less Damage");
            }
            if (this == MELEE_SPLASH) {
                return List.of(levelLine, cost, "Supported Skills deal splash damage around each target hit",
                        -MELEE_SPLASH_DAMAGE + "% less Damage with splash", value + "% more Area of Effect");
            }
            if (this == LIFETAP) {
                return List.of(levelLine, cost, "Supported Skills cost Life instead of Mana",
                        "Gain Lifetap for " + LIFETAP_BUFF_MILLIS / 1000 + " seconds when you spend "
                                + lifetapThreshold(level) + " Life",
                        value + "% more Damage while you have Lifetap");
            }
            if (this == FLAMEWOOD) {
                // The game's stat texts are not dumped: each fact of the stats in words close to
                // poewiki's (unverified wording); the radius in the game's units.
                return List.of(levelLine, cost, "Supported Skills' Totems trigger Avenging Flame when hit by an Enemy",
                        "Avenging Flame deals " + value + "% of the Totem's maximum Life as Fire Damage",
                        String.format(java.util.Locale.ROOT, "Avenging Flame has a %.2f second Cooldown",
                                FLAMEWOOD_COOLDOWN_MILLIS / 1000.0),
                        "Avenging Flame Area of Effect Radius: " + flamewoodRadiusUnits(level));
            }
            if (this == ARCANE_SURGE) {
                // The threshold, duration and buff lines are the game's texts
                // (metadata/statdescriptions/skill_stat_descriptions.csd: support_arcane_surge_chance,
                // support_arcane_surge_duration, support_arcane_surge_damage); the more spell damage line's
                // stat has no text there: poewiki's wording (unverified).
                return List.of(levelLine, cost, "Gain Arcane Surge after Spending a total of " + arcaneSurgeThreshold(level)
                                + " Mana on Upfront Costs and Effects of this Spell",
                        "Arcane Surge grants " + value + "% more Spell Damage",
                        "Arcane Surge lasts " + ARCANE_SURGE_DURATION_MILLIS / 1000 + " seconds",
                        "Arcane Surge grants " + ARCANE_SURGE_CAST_SPEED + "% increased Cast Speed",
                        "Arcane Surge grants " + ARCANE_SURGE_MANA_REGENERATION + "% increased Mana Regeneration rate");
            }
            return List.of(levelLine, "Cost & Reservation Multiplier: " + costMultiplier + "%", effect);
        }
        if (this == STEELSKIN) {
            // The header lines as PoE's gem tooltips write them (the duration's wording is
            // poewiki's, unverified); the three stat lines are the game's own texts.
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Cooldown Time: %.2f sec", getCooldownMillis(level) / 1000.0),
                    "Cast Time: Instant",
                    String.format(java.util.Locale.ROOT, "Base duration is %.2f seconds", STEELSKIN_DURATION_MILLIS / 1000.0),
                    String.format(GUARD_ABSORB_LINE, STEELSKIN_ABSORBED_PERCENT),
                    String.format(GUARD_LIMIT_LINE, getGuardLimit(level)), GUARD_COOLDOWN_LINE));
            lines.addAll(descriptionLines());
            return lines;
        }
        if (this == VITALITY) {
            // The header lines as poewiki writes an aura's (W:Vitality; unverified wording), the
            // regeneration as the level row's life per minute / 60 with one decimal, then the game's
            // description (T:activeskills r241).
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Mana Reserved: " + getManaReservation(level),
                    String.format(java.util.Locale.ROOT, "Cooldown Time: %.2f sec", getCooldownMillis(level) / 1000.0),
                    "Cast Time: Instant",
                    String.format(java.util.Locale.ROOT, "Regenerate %.1f Life per second", getLifeRegenerationPerSecond(level))));
            lines.addAll(descriptionLines());
            return lines;
        }
        if (isWarcry()) {
            // The header lines as Decoy Totem's, the cast time shortened by the level's warcry speed; the
            // duration line in the game's words for base_skill_effect_duration (as Steelskin's); the
            // power lines' wording is close to poewiki's (the stat texts are not dumped: unverified).
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Cooldown Time: %.2f sec", getCooldownMillis(level) / 1000.0),
                    String.format(java.util.Locale.ROOT, "Cast Time: %.2f sec", getWarcryCastMillis(level) / 1000.0),
                    String.format(java.util.Locale.ROOT, "Base duration is %.2f seconds",
                            getWarcryDurationMillis(level) / 1000.0)));
            if (getWarcrySpeed(level) > 0) {
                lines.add(getWarcrySpeed(level) + "% increased Warcry Speed");
            }
            if (this == ENDURING_CRY) {
                lines.add("Gain 1 Endurance Charge per " + Warcry.POWER_PER_ENDURANCE_CHARGE + " Power");
                lines.add(String.format(java.util.Locale.ROOT, "Regenerate %.0f%% of Life per second per 5 Power, "
                        + "up to %d Power", Warcry.ENDURING_REGENERATION_PER_MINUTE / 60.0, Warcry.ENDURING_POWER_CAP));
            } else {
                lines.add(Warcry.INTIMIDATING_SPEED_PER_5_POWER + "% increased Movement Speed per 5 Power, up to "
                        + Warcry.INTIMIDATING_POWER_CAP + " Power");
                lines.add("Empowers your next " + Warcry.EMPOWERED_ATTACKS + " Melee Attacks to deal Double Damage");
            }
            lines.addAll(descriptionLines());
            return lines;
        }
        if (this == DECOY_TOTEM) {
            // The header lines as Steelskin's; the totem lines' wording is poewiki's (the game's
            // stat texts are not dumped: unverified), the range in the game's units.
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Cooldown Time: %.2f sec", getCooldownMillis(level) / 1000.0),
                    String.format(java.util.Locale.ROOT, "Cast Time: %.2f sec", castTime),
                    String.format(java.util.Locale.ROOT, "Totem Duration: %.2f sec", TOTEM_DURATION_MILLIS / 1000.0),
                    "Totem Placement Range: " + TOTEM_RANGE_UNITS));
            if (getTotemLifeBonus(level) > 0) {
                lines.add("+" + getTotemLifeBonus(level) + "% to Totem Life");
            }
            lines.addAll(descriptionLines());
            return lines;
        }
        if (tags.contains(SkillTag.SPELL)) {
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format("Cast Time: %.2f sec", castTime),
                    "Deals " + getMinDamage(level) + " to " + getMaxDamage(level) + " Fire Damage"));
            lines.addAll(descriptionLines());
            return lines;
        }
        if (this == SHIELD_CRUSH) {
            // The game's stat texts are not dumped: wording close to poewiki's (unverified).
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Critical Strike Chance: %.2f%%", SHIELD_CRUSH_CRIT_CHANCE),
                    "Deals " + getMinDamage(level) + " to " + getMaxDamage(level) + " Base Physical Damage",
                    "Adds " + getMinPerArmour(level) + " to " + getMaxPerArmour(level)
                            + " Physical Damage per 15 Armour or Evasion Rating on Shield"));
            if (getExtraRadius(level) > 0) {
                lines.add("+" + getExtraRadius(level) + " to radius");
            }
            lines.addAll(descriptionLines());
            return lines;
        }
        if (this == SHIELD_CHARGE) {
            // The header lines as Shield Crush's (wording close to poewiki's, unverified); the shield
            // line in Shield Crush's words.
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Attack Time: %.2f sec", CHARGE_ATTACK_TIME_MILLIS / 1000.0),
                    String.format(java.util.Locale.ROOT, "Critical Strike Chance: %.2f%%", SHIELD_CRUSH_CRIT_CHANCE),
                    "Movement Speed: +" + getMovementSpeedBonus(level) + "%",
                    "Added Physical Damage: " + getMinDamage(level) + "-" + getMaxDamage(level) + " (shield)",
                    "Adds " + getMinPerArmour(level) + " to " + getMaxPerArmour(level)
                            + " Physical Damage per 15 Armour or Evasion Rating on Shield"));
            lines.addAll(descriptionLines());
            return lines;
        }
        String damageLine = String.format(java.util.Locale.ROOT, "Attack Damage: %.1f%% of Base", getEffectiveness(level));
        if (this == LEAP_SLAM) {
            // The header lines as the other attacks write them; the attack time is the table's cast
            // time (spec 058), the radius in the game's units; the stun lines are the game's texts.
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Attack Time: %.2f sec", LEAP_CAST_TIME_MILLIS / 1000.0),
                    damageLine, "Area of Effect Radius: " + LEAP_RADIUS_UNITS,
                    String.format(FULL_LIFE_STUN_LINE, getFullLifeStunBonus(level)), ALWAYS_STUN_LINE));
            lines.addAll(descriptionLines());
            return lines;
        }
        if (this == GROUND_SLAM) {
            // The stat lines' wording is the game's (metadata/statdescriptions/
            // skill_stat_descriptions.csd: base_stun_threshold_reduction_+%,
            // groundslam_damage_to_close_targets_+%_final, active_skill_base_radius_+ with 10
            // units to the metre).
            List<String> lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    damageLine, (int) -getAttackSpeedChange(level) + "% less Attack Speed",
                    GROUND_SLAM_STUN_THRESHOLD_REDUCTION + "% reduced Enemy Stun Threshold",
                    "Deals up to " + getCloseTargetBonus(level) + "% more Damage with Hits to closer targets"));
            if (getExtraRadius(level) > 0) {
                lines.add(String.format(java.util.Locale.ROOT, "+%.1f metres to radius", getExtraRadius(level) / 10.0));
            }
            lines.addAll(descriptionLines());
            return lines;
        }
        List<String> lines;
        if (this == VIGILANT_STRIKE) {
            // The header lines as the other gems write them ("Cooldown Time" as Steelskin's,
            // unverified wording); the Fortify line is the game's own text.
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana",
                    String.format(java.util.Locale.ROOT, "Cooldown Time: %.2f sec", getCooldownMillis(level) / 1000.0),
                    damageLine, (int) -getAttackSpeedChange(level) + "% less Attack Speed",
                    String.format(FORTIFY_LINE, VIGILANT_STRIKE_FORTIFY_MILLIS / 1000)));
        } else if (this == BURNING_ARROW) {
            // The ignite line is the game's text for base_chance_to_ignite_% ("{0}% chance to Ignite"); the
            // conversion line is worded as Molten Strike's (poewiki's wording, unverified); the damage line as
            // the other attacks write theirs.
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    (int) -getAttackSpeedChange(level) + "% less Attack Speed",
                    BURNING_ARROW_IGNITE_CHANCE + "% chance to Ignite",
                    BURNING_ARROW_FIRE_CONVERSION + "% of Physical Damage Converted to Fire Damage"));
        } else if (this == DOUBLE_STRIKE) {
            // The header lines as Heavy Strike's; the bleed line is the game's text for bleed_on_hit_with_attacks_%.
            // Its extra hit (base_skill_number_of_additional_hits) has no line in the game's stat texts.
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    (int) -getAttackSpeedChange(level) + "% less Attack Speed",
                    String.format(BLEED_CHANCE_LINE, DOUBLE_STRIKE_BLEED_CHANCE)));
        } else if (this == VIPER_STRIKE) {
            // The header lines as Heavy Strike's (no attack speed line: the level changes none); the poison line is the
            // game's text for base_chance_to_poison_on_hit_%, the conversion line worded as Molten Strike's, the
            // duration line as Steelskin's (base_skill_effect_duration).
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    String.format(POISON_CHANCE_LINE, VIPER_STRIKE_POISON_CHANCE),
                    VIPER_STRIKE_CHAOS_CONVERSION + "% of Physical Damage Converted to Chaos Damage",
                    String.format(java.util.Locale.ROOT, "Base duration is %.2f seconds",
                            VIPER_STRIKE_DURATION_MILLIS / 1000.0)));
        } else if (this == HOLY_STRIKE) {
            // The header lines as Heavy Strike's, its faster attack written as the other attacks write their slower
            // one; the conversion line worded as Molten Strike's, the duration line as Steelskin's
            // (base_skill_effect_duration), the armament line from base_holy_strike_maximum_number_of_animated_weapons
            // (wording unverified: the stat texts are not dumped).
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    (int) getAttackSpeedChange(level) + "% more Attack Speed",
                    HOLY_STRIKE_LIGHTNING_CONVERSION + "% of Physical Damage Converted to Lightning Damage",
                    String.format(java.util.Locale.ROOT, "Base duration is %.2f seconds",
                            HOLY_STRIKE_DURATION_MILLIS / 1000.0),
                    "Maximum " + getMinionMaximum(level) + " Holy Armaments"));
        } else if (this == SPECTRAL_THROW) {
            // The header lines as Holy Strike's (its faster attack the same way); the projectile itself has no stat line
            // at level 1 (its hit memory is a constant of the skill, not shown in the game).
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    (int) getAttackSpeedChange(level) + "% more Attack Speed"));
        } else if (this == MOLTEN_STRIKE) {
            // The game's stat texts are not dumped: the wording follows poewiki (unverified).
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    MOLTEN_STRIKE_FIRE_CONVERSION + "% of Physical Damage Converted to Fire Damage",
                    "Fires " + MOLTEN_STRIKE_BALLS + " Projectiles"));
        } else {
            lines = new java.util.ArrayList<>(List.of(levelLine, "Cost: " + getManaCost(level) + " Mana", damageLine,
                    (int) -getAttackSpeedChange(level) + "% less Attack Speed"));
        }
        lines.addAll(descriptionLines());
        return lines;
    }

    // The game's description of an active skill (T:activeskills Description, rows in the
    // constants' comments), or null for a support.
    public String getDescription() {
        return switch (this) {
            case HEAVY_STRIKE -> HEAVY_STRIKE_DESCRIPTION;
            case GROUND_SLAM -> GROUND_SLAM_DESCRIPTION;
            case FIREBALL -> FIREBALL_DESCRIPTION;
            case BURNING_ARROW -> BURNING_ARROW_DESCRIPTION;
            case DOUBLE_STRIKE -> DOUBLE_STRIKE_DESCRIPTION;
            case VIPER_STRIKE -> VIPER_STRIKE_DESCRIPTION;
            case HOLY_STRIKE -> HOLY_STRIKE_DESCRIPTION;
            case SPECTRAL_THROW -> SPECTRAL_THROW_DESCRIPTION;
            case MOLTEN_STRIKE -> MOLTEN_STRIKE_DESCRIPTION;
            case SHIELD_CRUSH -> SHIELD_CRUSH_DESCRIPTION;
            case SHIELD_CHARGE -> SHIELD_CHARGE_DESCRIPTION;
            case LEAP_SLAM -> LEAP_SLAM_DESCRIPTION;
            case STEELSKIN -> STEELSKIN_DESCRIPTION;
            case VIGILANT_STRIKE -> VIGILANT_STRIKE_DESCRIPTION;
            case DECOY_TOTEM -> DECOY_TOTEM_DESCRIPTION;
            case VITALITY -> VITALITY_DESCRIPTION;
            case ENDURING_CRY -> ENDURING_CRY_DESCRIPTION;
            case INTIMIDATING_CRY -> INTIMIDATING_CRY_DESCRIPTION;
            default -> null;
        };
    }

    // The description cut into the tooltip's lines (none for a support): the gem's tooltip and
    // the skill bar's end their white lines with these.
    public List<String> descriptionLines() {
        String description = getDescription();
        return description == null ? List.of() : wrapped(description, DESCRIPTION_WIDTH);
    }

    // The numbers at a gem level: the level's row of resources/gem_levels.txt, or the level 1
    // values above for a gem (or level) the file has no row for.
    public int getManaCost(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || support ? manaCost : row.manaCost();
    }

    public double getEffectiveness(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || row.effectiveness() == 0 ? effectiveness : row.effectiveness();
    }

    public double getAttackSpeedChange(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || support ? attackSpeedChange : row.attackSpeedChange();
    }

    public int getMinDamage(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || row.maxDamage() == 0 ? minDamage : row.minDamage();
    }

    public int getMaxDamage(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || row.maxDamage() == 0 ? maxDamage : row.maxDamage();
    }

    // Shield Crush and Shield Charge: the damage added per 15 of the shield's armour; Shield Crush:
    // the units added to the waves' radius (0 for any other gem).
    public int getMinPerArmour(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.minPerArmour();
    }

    public int getMaxPerArmour(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.maxPerArmour();
    }

    public int getExtraRadius(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.extraRadius();
    }

    // Ground Slam: more damage (percent) to a monster at the player's feet (0 for any other gem).
    public int getCloseTargetBonus(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.closeTargetBonus();
    }

    // The skill's cooldown at a level in milliseconds (0: none, the skill can be used again at once).
    public int getCooldownMillis(int level) {
        GemLevels.CooldownRow row = GemLevels.cooldown(this, level);
        return row == null ? 0 : row.millis();
    }

    // The cooldown group (skills of one group share their cooldown: 10 for the Guard skills, 36 for
    // Vigilant Strike, Decoy Totem and Crushing Fist); 0 for none. Only stored: each skill keeps its
    // own timer (spec 055 keeps Decoy Totem's apart from Vigilant Strike's).
    public int getCooldownGroup(int level) {
        GemLevels.CooldownRow row = GemLevels.cooldown(this, level);
        return row == null ? 0 : row.group();
    }

    // A guard skill's damage limit at a level (0 for any other skill).
    public int getGuardLimit(int level) {
        return GemLevels.guardLimit(this, level);
    }

    // A totem skill's more totem life at a level, percent (0 for any other skill).
    public int getTotemLifeBonus(int level) {
        return GemLevels.totemLifeBonus(this, level);
    }

    // A skill that summons minions (Holy Strike's Holy Armaments): the most at once, their more or less damage
    // (percent, active_skill_minion_damage_+%_final) and their extra melee range (units, minion_melee_range_+) at a
    // level, from its minion lines in gem_levels.txt (0 for any other skill).
    public int getMinionMaximum(int level) {
        GemLevels.MinionRow row = GemLevels.minion(this, level);
        return row == null ? 0 : row.maximum();
    }

    public int getMinionDamagePercent(int level) {
        GemLevels.MinionRow row = GemLevels.minion(this, level);
        return row == null ? 0 : row.damagePercent();
    }

    public int getMinionMeleeRangeUnits(int level) {
        GemLevels.MinionRow row = GemLevels.minion(this, level);
        return row == null ? 0 : row.meleeRangeUnits();
    }

    // A skill that puts a totem on the ground at the end of its cast (Decoy Totem).
    public boolean summonsTotem() {
        return !support && tags.contains(SkillTag.TOTEM);
    }

    // Shield Charge: the more movement speed of its charge at a level, percent (base_movement_velocity_+%;
    // 0 for any other skill).
    public int getMovementSpeedBonus(int level) {
        return GemLevels.movementSpeedBonus(this, level);
    }

    // Shield Charge's damage multiplier for a hit after the charge has gone this far (px): 1 at the
    // start, 1 + 100 / 100 = 2 at the maximum distance (and beyond), in a straight line.
    public static double chargeDamageMultiplier(double travelled) {
        return 1 + CHARGE_DAMAGE_AT_MAXIMUM / 100.0 * chargeShare(travelled);
    }

    // ... and how much lower (percent) the struck monster's stun threshold is: 0 to 75.
    public static double chargeStunReduction(double travelled) {
        return CHARGE_STUN_REDUCTION_AT_MAXIMUM * chargeShare(travelled);
    }

    private static double chargeShare(double travelled) {
        return Math.max(0, Math.min(1, travelled / CHARGE_MAXIMUM_DISTANCE));
    }

    // A skill that moves the player along a line when used (Shield Charge, Leap Slam: Dash).
    public boolean isMovement() {
        return !support && tags.contains(SkillTag.MOVEMENT);
    }

    // A movement skill that jumps over what is in the way instead of running (Leap Slam).
    public boolean isJump() {
        return this == LEAP_SLAM;
    }

    // Leap Slam: the longer stun against enemies on full life at a level, percent
    // (stun_duration_+%_vs_enemies_that_are_on_full_life; 0 for any other skill).
    public int getFullLifeStunBonus(int level) {
        return GemLevels.fullLifeStunBonus(this, level);
    }

    // A skill switched on and off that reserves mana while on (Vitality).
    public boolean isAura() {
        return !support && tags.contains(SkillTag.AURA);
    }

    // An aura's flat mana reservation at a level (0 for any other skill).
    public int getManaReservation(int level) {
        GemLevels.ReserveRow row = GemLevels.reserve(this, level);
        return row == null ? 0 : row.manaReserved();
    }

    // An aura's life regenerated per minute at a level (base_life_regeneration_rate_per_minute), and
    // per second as the player gets it (0 for any other skill).
    public int getLifeRegenerationPerMinute(int level) {
        GemLevels.ReserveRow row = GemLevels.reserve(this, level);
        return row == null ? 0 : row.lifePerMinute();
    }

    public double getLifeRegenerationPerSecond(int level) {
        return getLifeRegenerationPerMinute(level) / 60.0;
    }

    // An aura's radius bonus at a level, units (active_skill_base_radius_+; only logged: no allies).
    public int getAuraRadiusBonus(int level) {
        GemLevels.ReserveRow row = GemLevels.reserve(this, level);
        return row == null ? 0 : row.radiusBonus();
    }

    // A warcry (Enduring Cry, Intimidating Cry): a cast that taunts and buffs at its end (Warcry).
    public boolean isWarcry() {
        return !support && tags.contains(SkillTag.WARCRY);
    }

    // A warcry's faster cast at a level, percent (warcry_speed_+%; 0 for any other skill).
    public int getWarcrySpeed(int level) {
        GemLevels.WarcryRow row = GemLevels.warcry(this, level);
        return row == null ? 0 : row.speedPercent();
    }

    // A warcry's cast time at a level, ms: 800 / (1 + warcry speed / 100) (727 at level 6's 10%).
    public double getWarcryCastMillis(int level) {
        return Warcry.CAST_MILLIS / (1 + getWarcrySpeed(level) / 100.0);
    }

    // A warcry's buff duration at a level, ms (base_skill_effect_duration; 0 for any other skill).
    public int getWarcryDurationMillis(int level) {
        GemLevels.WarcryRow row = GemLevels.warcry(this, level);
        return row == null ? 0 : row.durationMillis();
    }

    // False for a gem whose skill is not built yet (ZoneScene refuses it: nothing spent, nothing played). Every
    // gem has its effect since Burning Arrow's arrow (spec 100).
    public boolean hasEffect() {
        return true;
    }

    // A skill that fires arrows (its granted effect's implicit stat skill_can_fire_arrows, T:grantedeffectstatsets
    // r2065 BurningArrow): the bow shot is played and the arrow flies (ZoneScene.release, SkillEffects.addArrowNow).
    public boolean firesArrows() {
        return this == BURNING_ARROW;
    }

    // A skill that takes effect the moment it is used: no animation, the player keeps walking.
    public boolean isInstant() {
        return !support && tags.contains(SkillTag.INSTANT);
    }

    // Skills that can only be used with a shield in the off hand (ActiveSkillTypes RequiresShield).
    public boolean requiresShield() {
        return this == SHIELD_CRUSH || this == SHIELD_CHARGE;
    }

    // True if the skill can be used with a main hand of this item class (Player.getWeaponClass;
    // "Unarmed" for none). Only Ground Slam, Vigilant Strike and Leap Slam restrict it.
    public boolean allowsWeaponClass(String itemClass) {
        return switch (this) {
            case GROUND_SLAM -> GROUND_SLAM_WEAPONS.contains(itemClass);
            case LEAP_SLAM -> LEAP_SLAM_WEAPONS.contains(itemClass);
            case VIGILANT_STRIKE -> !NOT_MELEE_WEAPONS.contains(itemClass);
            case BURNING_ARROW -> BOW_WEAPONS.contains(itemClass);
            case DOUBLE_STRIKE -> DOUBLE_STRIKE_WEAPONS.contains(itemClass);
            case VIPER_STRIKE -> VIPER_STRIKE_WEAPONS.contains(itemClass);
            case HOLY_STRIKE -> HOLY_STRIKE_WEAPONS.contains(itemClass);
            case SPECTRAL_THROW -> SPECTRAL_THROW_WEAPONS.contains(itemClass);
            default -> true;
        };
    }

    // The red line saying why the player can't use this skill now (no shield, a weapon it
    // doesn't allow), or null when it can be used.
    public String unmetWeaponLine(Player player) {
        if (requiresShield() && !player.hasShield()) {
            return REQUIRES_SHIELD;
        }
        if (!allowsWeaponClass(player.getWeaponClass())) {
            return switch (this) {
                case VIGILANT_STRIKE -> REQUIRES_MELEE_WEAPON;
                case LEAP_SLAM -> REQUIRES_LEAP_WEAPON;
                case BURNING_ARROW -> REQUIRES_BOW;
                case DOUBLE_STRIKE -> REQUIRES_DOUBLE_STRIKE_WEAPON;
                case VIPER_STRIKE -> REQUIRES_VIPER_STRIKE_WEAPON;
                case HOLY_STRIKE -> REQUIRES_HOLY_STRIKE_WEAPON;
                case SPECTRAL_THROW -> REQUIRES_SPECTRAL_THROW_WEAPON;
                default -> REQUIRES_SLAM_WEAPON;
            };
        }
        return null;
    }

    // "Requires a Bow", "Requires an Axe": the game's wording of a weapon rule for one item class.
    static String requiresLine(String itemClass) {
        boolean vowel = "AEIOU".indexOf(Character.toUpperCase(itemClass.charAt(0))) >= 0;
        return "Requires " + (vowel ? "an " : "a ") + itemClass;
    }

    // The line of a weapon rule allowing several item classes: one class reads as above; a list made only of
    // melee weapon classes (no Bow, Wand or bare hands) reads "Requires a Melee Weapon", as Vigilant Strike's
    // description writes it. Any other list is named by kind of weapon, the last word of each class ("Rune Dagger"
    // is a Dagger, "Two Hand Sword" a Sword), in the list's order: Viper Strike's six classes read "Requires a
    // Claw, Dagger or Sword", as its description in the game ends.
    static String requiresLine(java.util.Collection<String> itemClasses) {
        if (itemClasses.size() == 1) {
            return requiresLine(itemClasses.iterator().next());
        }
        if (itemClasses.containsAll(MELEE_WEAPON_CLASSES)) {
            return requiresLine("Melee Weapon");
        }
        java.util.LinkedHashSet<String> kinds = new java.util.LinkedHashSet<>();
        for (String itemClass : itemClasses) {
            kinds.add(itemClass.substring(itemClass.lastIndexOf(' ') + 1));
        }
        List<String> names = new java.util.ArrayList<>(kinds);
        String last = names.remove(names.size() - 1);
        String list = names.isEmpty() ? last : String.join(", ", names) + " or " + last;
        return requiresLine(list);
    }

    public double getValue(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null || !support ? value : row.value();
    }

    // A support's second and third number at that level (Momentum: its max stacks and its
    // channelling stack time), 0 when the file has none.
    public double getSecondValue(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.secondValue();
    }

    public double getThirdValue(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 0 : row.thirdValue();
    }

    // Momentum's most stacks at a level (3 at levels 1 to 6; 3 when the file has no row).
    public int momentumMaxStacks(int level) {
        int stacks = (int) getSecondValue(level);
        return stacks > 0 ? stacks : 3;
    }

    // Arcane Surge's mana to spend for its buff at a level (15 at level 1, and when the file has no row).
    public int arcaneSurgeThreshold(int level) {
        int threshold = (int) getSecondValue(level);
        return threshold > 0 ? threshold : ARCANE_SURGE_THRESHOLD;
    }

    // Lifetap's life to spend for its buff at a level (23 at level 1, and when the file has no row).
    public int lifetapThreshold(int level) {
        int threshold = (int) getSecondValue(level);
        return threshold > 0 ? threshold : 23;
    }

    // Flamewood's Avenging Flame radius at a level: 13 units plus the level's extra units (0 at levels 1
    // to 3, 1 at 4 to 6), and in px at Player.PIXELS_PER_UNIT (TODO R1's scale, unverified).
    public static int flamewoodRadiusUnits(int level) {
        return FLAMEWOOD_RADIUS_UNITS + (int) FLAMEWOOD.getSecondValue(level);
    }

    public static double flamewoodRadius(int level) {
        return flamewoodRadiusUnits(level) * Player.PIXELS_PER_UNIT;
    }

    // Its damage share at a level, percent of the totem's maximum life (80 when the file has no row).
    public static double flamewoodDamagePercent(int level) {
        return FLAMEWOOD.getValue(level);
    }

    // Melee Splash's radius at a level, px: the level 1 radius times (1 + the level's more area %).
    public static double meleeSplashRadius(int level) {
        return MELEE_SPLASH_RADIUS * (1 + MELEE_SPLASH.getValue(level) / 100);
    }

    // Ruthless Blows' more damage with ailments: the same number as its more melee damage in
    // the table at every level (T:grantedeffectstatsetsperlevel r50739-r50744).
    public int ruthlessAilmentDamage(int level) {
        return GemLevels.row(this, level) == null ? RUTHLESS_AILMENT_DAMAGE : (int) getValue(level);
    }

    // The player level a gem level needs (1 when the file has no row for it).
    public int getPlayerLevelFor(int level) {
        GemLevels.Row row = GemLevels.row(this, level);
        return row == null ? 1 : row.playerLevel();
    }

    public String tagLine() {
        StringBuilder line = new StringBuilder();
        // The tags in the gem's own order where it differs from the enum's (Decoy Totem).
        Iterable<SkillTag> ordered = this == DECOY_TOTEM ? DECOY_TOTEM_TAG_ORDER
                : this == SHIELD_CHARGE ? SHIELD_CHARGE_TAG_ORDER
                : this == LEAP_SLAM ? LEAP_SLAM_TAG_ORDER
                : this == VITALITY ? VITALITY_TAG_ORDER
                : this == ENDURING_CRY ? ENDURING_CRY_TAG_ORDER
                : this == INTIMIDATING_CRY ? INTIMIDATING_CRY_TAG_ORDER
                : this == MELEE_SPLASH ? MELEE_SPLASH_TAG_ORDER
                : this == FLAMEWOOD ? FLAMEWOOD_TAG_ORDER
                : this == VIPER_STRIKE ? VIPER_STRIKE_TAG_ORDER
                : this == HOLY_STRIKE ? HOLY_STRIKE_TAG_ORDER
                : this == HALLOW ? HALLOW_TAG_ORDER
                : this == PRISMATIC_BURST ? PRISMATIC_BURST_TAG_ORDER
                : this == ARCANE_SURGE ? ARCANE_SURGE_TAG_ORDER : shownTags;
        for (SkillTag tag : ordered) {
            if (line.length() > 0) {
                line.append(", ");
            }
            line.append(tag.getDisplayName());
        }
        return support ? "Support, " + line : line.toString();
    }

    public String getDisplayName() {
        return displayName;
    }

    public SocketColour getColour() {
        return colour;
    }

    // Picture of the gem item (poe/gems) and of the skill (poe/skills, active gems).
    public String getPicture() {
        return picture;
    }

    public boolean isSupport() {
        return support;
    }

    public Set<SkillTag> getTags() {
        return tags;
    }

    public int getManaCost() {
        return manaCost;
    }

    public double getEffectiveness() {
        return effectiveness;
    }

    public double getAttackSpeedChange() {
        return attackSpeedChange;
    }

    public double getCastTime() {
        return castTime;
    }

    public int getMinDamage() {
        return minDamage;
    }

    public int getMaxDamage() {
        return maxDamage;
    }

    public int getCostMultiplier() {
        return costMultiplier;
    }

    public double getValue() {
        return value;
    }

    // A long text cut at spaces into lines of at most `width` characters (the tooltip box doesn't
    // wrap its lines itself).
    private static List<String> wrapped(String text, int width) {
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.length() == 0 ? "" : " ").append(word);
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    private static String ordinal(int number) {
        return number == 2 ? "second" : number == 3 ? "third" : number + "th";
    }

    private static Set<SkillTag> tags(SkillTag first, SkillTag... rest) {
        return EnumSet.of(first, rest);
    }
}
