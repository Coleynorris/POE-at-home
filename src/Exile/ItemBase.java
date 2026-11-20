package Exile;

// Item base types, with the name, size (cells) and picture of the real game
// (BaseItemTypes + ItemVisualIdentity tables). More bases get added here.
public enum ItemBase {
    // Weapons: physical damage, milliseconds per attack, critical chance (hundredths of a
    // percent) and reach, as the game's WeaponTypes table has them (Damage, Speed, Critical,
    // RangeMax): rows 173 (Driftwood Club), 119 (Rusted Sword), 336 (Driftwood Maul).
    DRIFTWOOD_CLUB("Driftwood Club", Item.Kind.ONE_HAND_WEAPON, 1, 3, "driftwood_club", 6, 8, 690, 500, 11),
    RUSTED_SWORD("Rusted Sword", Item.Kind.ONE_HAND_WEAPON, 1, 3, "rusted_sword", 4, 9, 645, 500, 11),
    DRIFTWOOD_MAUL("Driftwood Maul", Item.Kind.TWO_HAND_WEAPON, 2, 4, "driftwood_maul", 10, 16, 769, 500, 13),
    SPLINTERED_TOWER_SHIELD("Splintered Tower Shield", Item.Kind.SHIELD, 2, 4, "splintered_tower_shield"),
    IRON_HAT("Iron Hat", Item.Kind.HELMET, 2, 2, "iron_hat"),
    PLATE_VEST("Plate Vest", Item.Kind.BODY_ARMOUR, 2, 3, "plate_vest"),
    IRON_GAUNTLETS("Iron Gauntlets", Item.Kind.GLOVES, 2, 2, "iron_gauntlets"),
    IRON_GREAVES("Iron Greaves", Item.Kind.BOOTS, 2, 2, "iron_greaves"),
    RUSTIC_SASH("Rustic Sash", Item.Kind.BELT, 2, 1, "rustic_sash"),
    CORAL_AMULET("Coral Amulet", Item.Kind.AMULET, 1, 1, "coral_amulet"),
    IRON_RING("Iron Ring", Item.Kind.RING, 1, 1, "iron_ring"),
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
    // Gems (1 x 1).
    HEAVY_STRIKE_GEM(GemType.HEAVY_STRIKE),
    GROUND_SLAM_GEM(GemType.GROUND_SLAM),
    FIREBALL_GEM(GemType.FIREBALL),
    // T:baseitemtypes r1889 Metadata/Items/Gems/SkillGemMoltenStrike.
    MOLTEN_STRIKE_GEM(GemType.MOLTEN_STRIKE),
    ADDED_FIRE_DAMAGE_GEM(GemType.ADDED_FIRE_DAMAGE),
    FASTER_ATTACKS_GEM(GemType.FASTER_ATTACKS),
    MULTIPLE_PROJECTILES_GEM(GemType.MULTIPLE_PROJECTILES),
    INCREASED_AREA_OF_EFFECT_GEM(GemType.INCREASED_AREA_OF_EFFECT),
    // T:baseitemtypes Metadata/Items/Gems/SupportGemRuthless, picture Art/2DItems/Gems/Support/Ruthless.dds.
    RUTHLESS_GEM(GemType.RUTHLESS);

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
    private final int minDamage;
    private final int maxDamage;
    private final int attackTimeMillis;
    private final int criticalChance;
    private final int reach;
    private final GemType gem;
    private final Currency currency;

    ItemBase(String displayName, Item.Kind kind, int width, int height, String picture) {
        this(displayName, kind, width, height, picture, 0, 0, 0, 0, 0);
    }

    // A currency base: its row of resources/currency.txt.
    ItemBase(String currencyId) {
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
        this.minDamage = 0;
        this.maxDamage = 0;
        this.attackTimeMillis = 0;
        this.criticalChance = 0;
        this.reach = 0;
        this.gem = null;
    }

    // A weapon base.
    ItemBase(String displayName, Item.Kind kind, int width, int height, String picture,
             int minDamage, int maxDamage, int attackTimeMillis, int criticalChance, int reach) {
        this.displayName = displayName;
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.picture = picture;
        this.lifePerUse = 0;
        this.manaPerUse = 0;
        this.recoverySeconds = 0;
        this.maxCharges = 0;
        this.chargesPerUse = 0;
        this.movementSpeedPercent = 0;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.attackTimeMillis = attackTimeMillis;
        this.criticalChance = criticalChance;
        this.reach = reach;
        this.gem = null;
        this.currency = null;
    }

    // A gem base.
    ItemBase(GemType gem) {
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
        this.minDamage = 0;
        this.maxDamage = 0;
        this.attackTimeMillis = 0;
        this.criticalChance = 0;
        this.reach = 0;
        this.gem = gem;
        this.currency = null;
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
        this.minDamage = 0;
        this.maxDamage = 0;
        this.attackTimeMillis = 0;
        this.criticalChance = 0;
        this.reach = 0;
        this.gem = null;
        this.currency = null;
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

    public int getMinDamage() {
        return minDamage;
    }

    public int getMaxDamage() {
        return maxDamage;
    }

    // Milliseconds from the start of one attack to the next; 0 for anything that is not a weapon.
    public int getAttackTimeMillis() {
        return attackTimeMillis;
    }

    // 0 for anything that is not a weapon.
    public double getAttacksPerSecond() {
        return attackTimeMillis > 0 ? 1000.0 / attackTimeMillis : 0;
    }

    // Critical strike chance in percent (WeaponTypes Critical 500 = 5.00 %).
    public double getCriticalChance() {
        return criticalChance / 100.0;
    }

    // WeaponTypes RangeMax in game units (Player.getReach turns it into pixels).
    public int getReach() {
        return reach;
    }

    // The gem this base is, or null.
    public GemType getGem() {
        return gem;
    }

    // Most sockets this base can have: none for jewellery, flasks, gems; else as many as its
    // cells, up to 6 (as in PoE).
    public int getMaxSockets() {
        if (kind == Item.Kind.AMULET || kind == Item.Kind.RING || kind == Item.Kind.BELT
                || kind == Item.Kind.FLASK || kind == Item.Kind.GEM || kind == Item.Kind.OTHER) {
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
        return kind != Item.Kind.FLASK && kind != Item.Kind.OTHER && kind != Item.Kind.GEM;
    }
}
