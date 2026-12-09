package Exile.items;

import Exile.combat.GemType;

// Item base types that the game can make and draw. Gear bases take their name, size and
// numbers (damage, speed, armour, block, requirements) from resources/item_bases.txt
// (BaseData, by BaseItemTypes Id); the picture is ours (ItemVisualIdentity art).
// The other Act 1 bases of that file exist as data only.
public enum ItemBase {
    DRIFTWOOD_CLUB("Metadata/Items/Weapons/OneHandWeapons/OneHandMaces/OneHandMace1", Item.Kind.ONE_HAND_WEAPON, "driftwood_club"),
    RUSTED_SWORD("Metadata/Items/Weapons/OneHandWeapons/OneHandSwords/OneHandSword1", Item.Kind.ONE_HAND_WEAPON, "rusted_sword"),
    DRIFTWOOD_MAUL("Metadata/Items/Weapons/TwoHandWeapons/TwoHandMaces/TwoHandMace1", Item.Kind.TWO_HAND_WEAPON, "driftwood_maul"),
    SPLINTERED_TOWER_SHIELD("Metadata/Items/Armours/Shields/ShieldStr1", Item.Kind.SHIELD, "splintered_tower_shield"),
    IRON_HAT("Metadata/Items/Armours/Helmets/HelmetStr1", Item.Kind.HELMET, "iron_hat"),
    PLATE_VEST("Metadata/Items/Armours/BodyArmours/BodyStr1", Item.Kind.BODY_ARMOUR, "plate_vest"),
    IRON_GAUNTLETS("Metadata/Items/Armours/Gloves/GlovesStr1", Item.Kind.GLOVES, "iron_gauntlets"),
    IRON_GREAVES("Metadata/Items/Armours/Boots/BootsStr1", Item.Kind.BOOTS, "iron_greaves"),
    RUSTIC_SASH("Metadata/Items/Belts/Belt1", Item.Kind.BELT, "rustic_sash"),
    CORAL_AMULET("Metadata/Items/Amulets/Amulet2", Item.Kind.AMULET, "coral_amulet"),
    IRON_RING("Metadata/Items/Rings/Ring1", Item.Kind.RING, "iron_ring"),
    // The other weapon and armour bases of item_bases.txt with DropLevel 1 to 3 (not the
    // not_for_sale or Royale ones): Tarkleigh's stock for a level 1 character (spec 045). They
    // are sold only, not dropped (the drop list stays as it was). Pictures: T:itemvisualidentity
    // DDSFile of the base's visual identity (rows 7785 Wand1, 7793 Dagger1, 7802 Claw1, 7811
    // OneHandAxe1, 7830 Rapier1, 7848 Sceptre1, 7857 Bow1, 7884 TwoHandSword1, 7978 ShieldDex1,
    // 7989 ShieldInt1, 8013 HelmetDex1, 8034 HelmetInt1, 8091 BodyDex1A, 8100 BodyInt1A, 8139
    // BootsDex1, 8143 BootsInt1, 8168 GlovesDex1, 8172 GlovesInt1), dumped with dump-art.
    GLASS_SHANK("Metadata/Items/Weapons/OneHandWeapons/Daggers/Dagger1", Item.Kind.ONE_HAND_WEAPON, "glass_shank", false),
    DRIFTWOOD_SCEPTRE("Metadata/Items/Weapons/OneHandWeapons/OneHandMaces/Sceptre1", Item.Kind.ONE_HAND_WEAPON, "driftwood_sceptre", false),
    DRIFTWOOD_WAND("Metadata/Items/Weapons/OneHandWeapons/Wands/Wand1", Item.Kind.ONE_HAND_WEAPON, "driftwood_wand", false),
    CRUDE_BOW("Metadata/Items/Weapons/TwoHandWeapons/Bows/Bow1", Item.Kind.TWO_HAND_WEAPON, "crude_bow", false),
    RUSTED_HATCHET("Metadata/Items/Weapons/OneHandWeapons/OneHandAxes/OneHandAxe1", Item.Kind.ONE_HAND_WEAPON, "rusted_hatchet", false),
    RUSTED_SPIKE("Metadata/Items/Weapons/OneHandWeapons/OneHandThrustingSwords/Rapier1", Item.Kind.ONE_HAND_WEAPON, "rusted_spike", false),
    NAILED_FIST("Metadata/Items/Weapons/OneHandWeapons/Claws/Claw1", Item.Kind.ONE_HAND_WEAPON, "nailed_fist", false),
    CORRODED_BLADE("Metadata/Items/Weapons/TwoHandWeapons/TwoHandSwords/TwoHandSword1", Item.Kind.TWO_HAND_WEAPON, "corroded_blade", false),
    SHABBY_JERKIN("Metadata/Items/Armours/BodyArmours/BodyDex1", Item.Kind.BODY_ARMOUR, "shabby_jerkin", false),
    SIMPLE_ROBE("Metadata/Items/Armours/BodyArmours/BodyInt1", Item.Kind.BODY_ARMOUR, "simple_robe", false),
    LEATHER_CAP("Metadata/Items/Armours/Helmets/HelmetDex1", Item.Kind.HELMET, "leather_cap", false),
    VINE_CIRCLET("Metadata/Items/Armours/Helmets/HelmetInt1", Item.Kind.HELMET, "vine_circlet", false),
    RAWHIDE_GLOVES("Metadata/Items/Armours/Gloves/GlovesDex1", Item.Kind.GLOVES, "rawhide_gloves", false),
    WOOL_GLOVES("Metadata/Items/Armours/Gloves/GlovesInt1", Item.Kind.GLOVES, "wool_gloves", false),
    RAWHIDE_BOOTS("Metadata/Items/Armours/Boots/BootsDex1", Item.Kind.BOOTS, "rawhide_boots", false),
    WOOL_SHOES("Metadata/Items/Armours/Boots/BootsInt1", Item.Kind.BOOTS, "wool_shoes", false),
    GOATHIDE_BUCKLER("Metadata/Items/Armours/Shields/ShieldDex1", Item.Kind.SHIELD, "goathide_buckler", false),
    TWIG_SPIRIT_SHIELD("Metadata/Items/Armours/Shields/ShieldInt1", Item.Kind.SHIELD, "twig_spirit_shield", false),
    // The first base that needs a level above 1 (T:baseitemtypes r899 DropLevel 2), for the
    // requirement scenarios (spec 050). Not dropped and not sold yet: the drop and vendor lists
    // stay as they were. Picture: T:itemvisualidentity r7966 Art/2DItems/Belts/Belt2.dds.
    CHAIN_BELT("Metadata/Items/Belts/Belt2", Item.Kind.BELT, "chain_belt", false),
    // Flasks: life and mana recovered, recovery time (seconds), charges held and used
    // per drink: the game's Flasks table (LifePerUse, ManaPerUse, RecoveryTime in tenths of a
    // second) and ComponentCharges (MaxCharges, PerCharge), rows 0-2 and 15-17.
    // Pictures (BaseItemTypes ItemVisualIdentity -> ItemVisualIdentity DDSFile): lifeflask1-3.dds,
    // manaflask1-3.dds, sprint.dds, each cut into <name>.png, <name>_liquid.png, <name>_empty.png
    // (_empty = sheet x 0-80, _liquid = x 156-236, <name> = liquid with the empty bottle on top).
    SMALL_LIFE_FLASK("Small Life Flask", "small_life_flask", 70, 0, 3.0, 21, 7),
    MEDIUM_LIFE_FLASK("Medium Life Flask", "medium_life_flask", 150, 0, 3.5, 28, 8),
    LARGE_LIFE_FLASK("Large Life Flask", "large_life_flask", 250, 0, 3.5, 30, 9),
    SMALL_MANA_FLASK("Small Mana Flask", "small_mana_flask", 0, 50, 3.0, 24, 6),
    MEDIUM_MANA_FLASK("Medium Mana Flask", "medium_mana_flask", 0, 70, 3.5, 30, 7),
    LARGE_MANA_FLASK("Large Mana Flask", "large_mana_flask", 0, 90, 4.0, 35, 8),
    // Flasks table row 38: no life or mana, buff flask_utility_sprint with value 40 (% increased
    // movement speed) for RecoveryTime 60 = 6.0 s; ComponentCharges 60 held, 30 per drink.
    QUICKSILVER_FLASK("Quicksilver Flask", "quicksilver_flask", 6.0, 60, 30, 40),
    // Currency (1 x 1, stackable): name, stack size, texts and picture come from
    // resources/currency.txt (CurrencyItems table), found by the BaseItemTypes id.
    SCROLL_OF_WISDOM("CurrencyIdentification"),
    PORTAL_SCROLL("CurrencyPortal"),
    ORB_OF_TRANSMUTATION("CurrencyUpgradeToMagic"),
    ORB_OF_AUGMENTATION("CurrencyAddModToMagic"),
    ORB_OF_ALTERATION("CurrencyRerollMagic"),
    ORB_OF_ALCHEMY("CurrencyUpgradeToRare"),
    ORB_OF_SCOURING("CurrencyConvertToNormal"),
    SCROLL_FRAGMENT("CurrencyIdentificationShard"),
    TRANSMUTATION_SHARD("CurrencyUpgradeToMagicShard"),
    // T:baseitemtypes r34, T:currencyitems r34 (20 make an Orb of Alteration); picture
    // T:itemvisualidentity r39 Art/2DItems/Currency/CurrencyRerollMagicShard.dds.
    ALTERATION_SHARD("CurrencyRerollMagicShard"),
    // Gems (1 x 1).
    HEAVY_STRIKE_GEM(GemType.HEAVY_STRIKE),
    GROUND_SLAM_GEM(GemType.GROUND_SLAM),
    FIREBALL_GEM(GemType.FIREBALL),
    // T:baseitemtypes r1889 Metadata/Items/Gems/SkillGemMoltenStrike.
    MOLTEN_STRIKE_GEM(GemType.MOLTEN_STRIKE),
    // T:baseitemtypes r2181 Metadata/Items/Gems/SkillGemShieldCrush.
    SHIELD_CRUSH_GEM(GemType.SHIELD_CRUSH),
    ADDED_FIRE_DAMAGE_GEM(GemType.ADDED_FIRE_DAMAGE),
    FASTER_ATTACKS_GEM(GemType.FASTER_ATTACKS),
    MULTIPLE_PROJECTILES_GEM(GemType.MULTIPLE_PROJECTILES),
    INCREASED_AREA_OF_EFFECT_GEM(GemType.INCREASED_AREA_OF_EFFECT),
    // T:baseitemtypes Metadata/Items/Gems/SupportGemRuthless, picture Art/2DItems/Gems/Support/Ruthless.dds.
    RUTHLESS_GEM(GemType.RUTHLESS),
    // Mercy Mission's support gems (T:questrewards r550-552): T:baseitemtypes r1976
    // SupportGemChanceToBleed (Art/2DItems/Gems/Support/ChanceToBleed.dds), r1988 SupportGemOnslaught
    // = Momentum Support (MomentumSupportGem.dds), r2000 SupportGemSpiritStrike = Ancestral Call
    // Support (MirageStrike.dds), pictures from T:itemvisualidentity r10098, r10109, r10114.
    CHANCE_TO_BLEED_GEM(GemType.CHANCE_TO_BLEED),
    MOMENTUM_GEM(GemType.MOMENTUM),
    ANCESTRAL_CALL_GEM(GemType.ANCESTRAL_CALL),
    // The Caged Brute's support gems (T:questrewards r96, r98): T:baseitemtypes r1819 SupportGemMeleeSplash
    // and r2168 SupportGemLifetap (DropLevel 8), pictures T:itemvisualidentity r9623
    // Art/2DItems/Gems/Support/Splash.dds and r9872 Art/2DItems/Gems/Support/LifeTap.dds.
    MELEE_SPLASH_GEM(GemType.MELEE_SPLASH),
    LIFETAP_GEM(GemType.LIFETAP),
    // The Caged Brute's last support gem (T:questrewards r99): T:baseitemtypes r2399 SupportGemFlamewood
    // (DropLevel 8), picture T:itemvisualidentity SupportFlamewood Art/2DItems/Gems/Support/Flamewood.dds.
    FLAMEWOOD_GEM(GemType.FLAMEWOOD),
    // The Witch's first support gem (T:characters r1 StartSupportGem 342): T:baseitemtypes r1989
    // SupportGemArcaneSurge, picture T:itemvisualidentity r10110 Art/2DItems/Gems/Support/ArcaneSurge.dds.
    ARCANE_SURGE_GEM(GemType.ARCANE_SURGE),
    // The Ranger's first skill gem (T:characters r3 StartSkillGem 139): T:baseitemtypes r1776
    // SkillGemBurningArrow, picture T:itemvisualidentity r9581 Art/2DItems/Gems/BurningArrow.dds.
    BURNING_ARROW_GEM(GemType.BURNING_ARROW),
    // The Duelist's first skill gem (T:characters r4 StartSkillGem 18): T:baseitemtypes r1662
    // SkillGemDoubleStrike, picture T:itemvisualidentity r9472 Art/2DItems/Gems/DoubleStrike.dds.
    DOUBLE_STRIKE_GEM(GemType.DOUBLE_STRIKE),
    // The Shadow's start gems (T:characters r5 StartSkillGem 80, StartSupportGem 330): T:baseitemtypes r1720
    // SkillGemViperStrike, picture T:itemvisualidentity r9531 Art/2DItems/Gems/ViperStrike.dds; T:baseitemtypes
    // r1977 SupportGemLesserPoison (Chance to Poison Support), picture T:itemvisualidentity r10099
    // Art/2DItems/Gems/Support/LesserPoison.dds.
    VIPER_STRIKE_GEM(GemType.VIPER_STRIKE),
    CHANCE_TO_POISON_GEM(GemType.CHANCE_TO_POISON),
    // The Templar's start gems (T:characters r6 StartSkillGem 744, StartSupportGem 854): T:baseitemtypes r2393
    // SkillGemHolyStrike, picture T:itemvisualidentity r9940 Art/2DItems/Gems/HolyStrikeGem.dds; T:baseitemtypes
    // r5344 SupportGemHallow, picture T:itemvisualidentity r15376 Art/2DItems/Gems/Support/HallowingFlame.dds.
    HOLY_STRIKE_GEM(GemType.HOLY_STRIKE),
    HALLOW_GEM(GemType.HALLOW),
    // The Scion's start gems (T:characters r2 StartSkillGem 209, StartSupportGem 735): Metadata/Items/Gems/
    // SkillGemThrownWeapon, picture T:itemvisualidentity r9641 Art/2DItems/Gems/GhostlyThrow.dds; Metadata/Items/Gems/
    // SupportGemPrismaticBurst, picture T:itemvisualidentity r9931 Art/2DItems/Gems/Support/ElementalBurstSupportGem.dds.
    SPECTRAL_THROW_GEM(GemType.SPECTRAL_THROW),
    PRISMATIC_BURST_GEM(GemType.PRISMATIC_BURST),
    // Breaking Some Eggs' reward (T:questrewards r48): T:baseitemtypes r2045 SkillGemSteelskin, picture
    // T:itemvisualidentity r9802 Art/2DItems/Gems/QuickGuardGem.dds.
    STEELSKIN_GEM(GemType.STEELSKIN),
    // Breaking Some Eggs' reward (T:questrewards r45, r49, r54, r69): T:baseitemtypes r1931
    // SkillGemVigilantStrike, picture T:itemvisualidentity r9720 Art/2DItems/Gems/VigilantStrikeGem.dds.
    VIGILANT_STRIKE_GEM(GemType.VIGILANT_STRIKE),
    // Breaking Some Eggs' reward (T:questrewards r47, r52, r68): T:baseitemtypes r1795
    // SkillGemDecoyTotem, picture T:itemvisualidentity r9602 Art/2DItems/Gems/DecoyTotem.dds.
    DECOY_TOTEM_GEM(GemType.DECOY_TOTEM),
    // Breaking Some Eggs' second reward (T:questrewards r73): T:baseitemtypes r1660 SkillGemShieldCharge,
    // picture T:itemvisualidentity r9468 Art/2DItems/Gems/ShieldCharge.dds.
    SHIELD_CHARGE_GEM(GemType.SHIELD_CHARGE),
    // The Caged Brute's reward from Tarkleigh (T:questrewards r158 for the Marauder): T:baseitemtypes
    // r1653 SkillGemLeapSlam, picture T:itemvisualidentity SkillGemLeapSlam Art/2DItems/Gems/LeapSlam.dds.
    LEAP_SLAM_GEM(GemType.LEAP_SLAM),
    // The Caged Brute's other reward from Tarkleigh (T:questrewards r159 for the Marauder): T:baseitemtypes
    // r1769 SkillGemVitality, picture T:itemvisualidentity r9574 Art/2DItems/Gems/Vitality.dds.
    VITALITY_GEM(GemType.VITALITY),
    // The Caged Brute's warcries from Tarkleigh (T:questrewards r160, r161 for the Marauder): T:baseitemtypes
    // r1661 SkillGemEnduringCry and r2137 SkillGemIntimidatingCry, pictures T:itemvisualidentity
    // SkillGemEnduringCry (Art/2DItems/Gems/EnduringCry.dds) and SkillGemIntimidatingCry (IntimidatingCry.dds).
    ENDURING_CRY_GEM(GemType.ENDURING_CRY),
    INTIMIDATING_CRY_GEM(GemType.INTIMIDATING_CRY),
    // Act 1 quest books (2 x 2 Quest Items, used by a right click in the bag). Ids, names and size:
    // T:baseitemtypes r1509 Book-a1q6, r1510 Book-a1q7, r1512 Book-a1q9 (Book of Skill) and r1511
    // Book-a1q8 (Book of Regrets); the names are read from the name lines of quest_rewards.txt.
    // Pictures: T:itemvisualidentity r8288 QuestSkillBook (Art/2DItems/QuestItems/SkillBook.dds) and
    // r8289 QuestRefundBook (RefundBookBandit.dds), dumped with dump-art.
    // What each gives (1 passive point, 2 refund points) lives in the item's script, not a table:
    // T:queststates r55 ("Use it to gain two Passive Respec Points") and poewiki Book_of_Skill.
    BOOK_OF_SKILL_A1Q6("QuestItems/SkillBooks/Book-a1q6", "book_of_skill", 1, 0),
    BOOK_OF_SKILL_A1Q7("QuestItems/SkillBooks/Book-a1q7", "book_of_skill", 1, 0),
    BOOK_OF_REGRETS_A1Q8("QuestItems/SkillBooks/Book-a1q8", "book_of_regrets", 0, 2),
    BOOK_OF_SKILL_A1Q9("QuestItems/SkillBooks/Book-a1q9", "book_of_skill", 1, 0);

    // T:baseitemtypes Width and Height of every quest book.
    private static final int BOOK_SIZE = 2;

    private final String displayName;
    private final Item.Kind kind;
    private final int width;
    private final int height;
    private final String picture;
    private final int lifePerUse;
    private final int manaPerUse;
    private final double recoverySeconds;
    private final int maxCharges;
    private final int chargesPerUse;
    // Utility flasks: % increased movement speed while the flask works (Quicksilver: 40).
    private final int movementSpeedPercent;
    private final GemType gem;
    private final Currency currency;
    // Gear: the BaseItemTypes Id of its line in item_bases.txt; null for anything else.
    private final String baseId;
    // False for a base only vendors sell (random drops never make it).
    private final boolean drops;
    // Quest books: the BaseItemTypes Id (null for anything else), and what a use gives.
    private final String questId;
    private final int passivePoints;
    private final int refundPoints;

    // A quest book: its BaseItemTypes Id without "Metadata/Items/", its picture, and the passive
    // skill points and refund points a use gives. Books never drop and never stack.
    ItemBase(String questId, String picture, int passivePoints, int refundPoints) {
        this.drops = false;
        this.questId = "Metadata/Items/" + questId;
        this.passivePoints = passivePoints;
        this.refundPoints = refundPoints;
        this.displayName = QuestRewards.get().nameOf(this.questId);
        this.kind = Item.Kind.QUEST;
        this.width = BOOK_SIZE;
        this.height = BOOK_SIZE;
        this.picture = picture;
        this.lifePerUse = 0;
        this.manaPerUse = 0;
        this.recoverySeconds = 0;
        this.maxCharges = 0;
        this.chargesPerUse = 0;
        this.movementSpeedPercent = 0;
        this.gem = null;
        this.currency = null;
        this.baseId = null;
    }

    // A currency base: its row of resources/currency.txt.
    ItemBase(String currencyId) {
        this.questId = null;
        this.passivePoints = 0;
        this.refundPoints = 0;
        this.drops = true;
        this.currency = Currency.get(currencyId);
        this.displayName = currency.name();
        this.kind = Item.Kind.OTHER;
        this.width = 1;
        this.height = 1;
        this.picture = currency.picture();
        this.lifePerUse = 0;
        this.manaPerUse = 0;
        this.recoverySeconds = 0;
        this.maxCharges = 0;
        this.chargesPerUse = 0;
        this.movementSpeedPercent = 0;
        this.gem = null;
        this.baseId = null;
    }

    // A gear base: name and size from its line of item_bases.txt.
    ItemBase(String baseId, Item.Kind kind, String picture) {
        this(baseId, kind, picture, true);
    }

    // drops: false for a base only vendors sell.
    ItemBase(String baseId, Item.Kind kind, String picture, boolean drops) {
        BaseData data = BaseData.get(baseId);
        this.questId = null;
        this.passivePoints = 0;
        this.refundPoints = 0;
        this.drops = drops;
        this.baseId = baseId;
        this.displayName = data.name();
        this.kind = kind;
        this.width = data.width();
        this.height = data.height();
        this.picture = picture;
        this.lifePerUse = 0;
        this.manaPerUse = 0;
        this.recoverySeconds = 0;
        this.maxCharges = 0;
        this.chargesPerUse = 0;
        this.movementSpeedPercent = 0;
        this.gem = null;
        this.currency = null;
    }

    // A gem base.
    ItemBase(GemType gem) {
        this.questId = null;
        this.passivePoints = 0;
        this.refundPoints = 0;
        this.drops = true;
        this.displayName = gem.getDisplayName();
        this.kind = Item.Kind.GEM;
        this.width = 1;
        this.height = 1;
        this.picture = "gems/" + gem.getPicture();
        this.lifePerUse = 0;
        this.manaPerUse = 0;
        this.recoverySeconds = 0;
        this.maxCharges = 0;
        this.chargesPerUse = 0;
        this.movementSpeedPercent = 0;
        this.gem = gem;
        this.currency = null;
        this.baseId = null;
    }

    // A life or mana flask base (1 x 2 cells).
    ItemBase(String displayName, String picture, int lifePerUse, int manaPerUse, double recoverySeconds,
             int maxCharges, int chargesPerUse) {
        this(displayName, picture, lifePerUse, manaPerUse, recoverySeconds, maxCharges, chargesPerUse, 0);
    }

    // A utility flask base (1 x 2 cells): no life or mana, an effect for its duration.
    ItemBase(String displayName, String picture, double durationSeconds, int maxCharges, int chargesPerUse,
             int movementSpeedPercent) {
        this(displayName, picture, 0, 0, durationSeconds, maxCharges, chargesPerUse, movementSpeedPercent);
    }

    private ItemBase(String displayName, String picture, int lifePerUse, int manaPerUse, double recoverySeconds,
                     int maxCharges, int chargesPerUse, int movementSpeedPercent) {
        this.questId = null;
        this.passivePoints = 0;
        this.refundPoints = 0;
        this.drops = true;
        this.movementSpeedPercent = movementSpeedPercent;
        this.displayName = displayName;
        this.kind = Item.Kind.FLASK;
        this.width = 1;
        this.height = 2;
        this.picture = picture;
        this.lifePerUse = lifePerUse;
        this.manaPerUse = manaPerUse;
        this.recoverySeconds = recoverySeconds;
        this.maxCharges = maxCharges;
        this.chargesPerUse = chargesPerUse;
        this.gem = null;
        this.currency = null;
        this.baseId = null;
    }

    // The numbers of a gear base (read from BaseData each time, so they follow the file),
    // or null for flasks, gems and currency.
    public BaseData getData() {
        return baseId == null ? null : BaseData.get(baseId);
    }

    // False for a base only vendors sell.
    public boolean drops() {
        return drops;
    }

    // The gear base made from this BaseItemTypes Id, or null when the game can't build it yet
    // (no picture: the base exists as data only).
    public static ItemBase ofBaseId(String id) {
        for (ItemBase base : values()) {
            if (id.equals(base.baseId)) {
                return base;
            }
        }
        return null;
    }

    // The quest book made from this BaseItemTypes Id (e.g. "Metadata/Items/QuestItems/SkillBooks/
    // Book-a1q8"), or null.
    public static ItemBase ofQuestId(String id) {
        for (ItemBase base : values()) {
            if (id.equals(base.questId)) {
                return base;
            }
        }
        return null;
    }

    // A quest book (right click in the bag to use it).
    public boolean isQuestBook() {
        return questId != null;
    }

    // Passive skill points a quest book gives (Book of Skill: 1).
    public int getPassivePoints() {
        return passivePoints;
    }

    // Refund points a quest book gives (Book of Regrets: 2).
    public int getRefundPoints() {
        return refundPoints;
    }

    // A quest book's line for what it does, in the project's wording (unverified in the game).
    public String getQuestEffect() {
        if (passivePoints > 0) {
            return "Grants " + passivePoints + (passivePoints == 1 ? " Passive Skill Point" : " Passive Skill Points");
        }
        return "Grants " + refundPoints + (refundPoints == 1 ? " Refund Passive Point" : " Refund Passive Points");
    }

    // The currency row of this base, or null if it is not currency.
    public Currency getCurrency() {
        return currency;
    }

    public boolean isCurrency() {
        return currency != null;
    }

    // How many of this base share one cell: the currency's stack size, else 1.
    public int getMaxStack() {
        return currency == null ? 1 : currency.stackSize();
    }

    // Shards and fragments: the currency a full stack turns into; else null.
    public ItemBase getFullStackBase() {
        if (currency == null || currency.becomes() == null) {
            return null;
        }
        for (ItemBase base : values()) {
            if (base.currency != null && base.currency.id().equals(currency.becomes())) {
                return base;
            }
        }
        throw new IllegalStateException("No base for currency " + currency.becomes());
    }

    // WeaponTypes DamageMin / DamageMax (0 for anything that is not a weapon).
    public int getMinDamage() {
        BaseData data = getData();
        return data == null ? 0 : data.damageMin();
    }

    public int getMaxDamage() {
        BaseData data = getData();
        return data == null ? 0 : data.damageMax();
    }

    // Milliseconds from the start of one attack to the next (WeaponTypes Speed); 0 for
    // anything that is not a weapon.
    public int getAttackTimeMillis() {
        BaseData data = getData();
        return data == null ? 0 : data.speed();
    }

    // 0 for anything that is not a weapon.
    public double getAttacksPerSecond() {
        int attackTime = getAttackTimeMillis();
        return attackTime > 0 ? 1000.0 / attackTime : 0;
    }

    // Critical strike chance in percent (WeaponTypes Critical 500 = 5.00 %).
    public double getCriticalChance() {
        BaseData data = getData();
        return data == null ? 0 : data.critical() / 100.0;
    }

    // WeaponTypes RangeMax in game units (Player.getReach turns it into pixels).
    public int getReach() {
        BaseData data = getData();
        return data == null ? 0 : data.rangeMax();
    }

    // The gem this base is, or null.
    public GemType getGem() {
        return gem;
    }

    // Most sockets this base can have: none for jewellery, flasks, gems; else as many as its
    // cells, up to 6 (as in PoE).
    public int getMaxSockets() {
        if (kind == Item.Kind.AMULET || kind == Item.Kind.RING || kind == Item.Kind.BELT
                || kind == Item.Kind.FLASK || kind == Item.Kind.GEM || kind == Item.Kind.OTHER
                || kind == Item.Kind.QUEST) {
            return 0;
        }
        return Math.min(6, width * height);
    }

    public int getLifePerUse() {
        return lifePerUse;
    }

    public int getManaPerUse() {
        return manaPerUse;
    }

    public double getRecoverySeconds() {
        return recoverySeconds;
    }

    public int getMaxCharges() {
        return maxCharges;
    }

    public int getChargesPerUse() {
        return chargesPerUse;
    }

    public int getMovementSpeedPercent() {
        return movementSpeedPercent;
    }

    // A flask without life or mana (Quicksilver): its time is how long its effect lasts.
    public boolean isUtilityFlask() {
        return kind == Item.Kind.FLASK && lifePerUse == 0 && manaPerUse == 0;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Item.Kind getKind() {
        return kind;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    // Picture in resources/poe/items (or a folder of resources/poe if it has one), without extension.
    public String getPicture() {
        return picture;
    }

    // True for gear that can roll modifiers (not flasks or currency).
    public boolean canHaveModifiers() {
        return kind != Item.Kind.FLASK && kind != Item.Kind.OTHER && kind != Item.Kind.GEM && kind != Item.Kind.QUEST;
    }
}
