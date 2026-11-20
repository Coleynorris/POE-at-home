package Exile;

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
    RUTHLESS("Ruthless Support", SocketColour.RED, "ruthless", 120, tags(SkillTag.STRIKE, SkillTag.SLAM), 70);

    // Ruthless Support's other level 1 numbers. Every this many uses is a ruthless blow
    // (T:grantedeffectstatsets r8757 support_ruthless_big_hit_max_count = 3); a ruthless blow
    // deals this much more damage with ailments (r50739
    // support_ruthless_blow_ailment_damage_from_melee_hits_+%_final = 70) and stuns for this
    // long (r8757 support_ruthless_big_hit_stun_base_duration_override_ms = 800). There is no
    // bleeding yet: those two are only noted on the blow.
    public static final int RUTHLESS_EVERY = 3;
    public static final int RUTHLESS_AILMENT_DAMAGE = 70;
    public static final int RUTHLESS_STUN_MILLIS = 800;

    private final String displayName;
    private final SocketColour colour;
    private final String picture;
    private final boolean support;
    private final Set<SkillTag> tags;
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
        this.displayName = displayName;
        this.colour = colour;
        this.picture = picture;
        this.support = true;
        this.tags = supports;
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
        if (!support) {
            return false;
        }
        for (SkillTag tag : tags) {
            if (skillTags.contains(tag)) {
                return true;
            }
        }
        return false;
    }

    // Lines of the gem's tooltip (after the tags line).
    public List<String> describe() {
        if (support) {
            String effect = switch (this) {
                case ADDED_FIRE_DAMAGE -> "Supported Skills gain " + (int) value + "% of Physical Damage as Extra Fire Damage";
                case FASTER_ATTACKS -> "Supported Skills have " + (int) value + "% more Attack Speed";
                case MULTIPLE_PROJECTILES -> "Supported Skills fire " + (int) value + " additional Projectiles, 15% less Projectile Damage";
                case INCREASED_AREA_OF_EFFECT -> "Supported Skills have " + (int) value + "% increased Area of Effect";
                default -> "";
            };
            if (this == RUTHLESS) {
                return List.of("Level: 1", "Cost & Reservation Multiplier: " + costMultiplier + "%",
                        "Every " + ordinal(RUTHLESS_EVERY) + " use of Supported Skills is a Ruthless Blow",
                        "Ruthless Blows deal " + (int) value + "% more Melee Damage",
                        "Ruthless Blows deal " + RUTHLESS_AILMENT_DAMAGE + "% more Damage with Ailments");
            }
            return List.of("Level: 1", "Cost & Reservation Multiplier: " + costMultiplier + "%", effect);
        }
        if (tags.contains(SkillTag.SPELL)) {
            return List.of("Level: 1", "Cost: " + manaCost + " Mana", String.format("Cast Time: %.2f sec", castTime),
                    "Deals " + minDamage + " to " + maxDamage + " Fire Damage");
        }
        return List.of("Level: 1", "Cost: " + manaCost + " Mana", "Attack Damage: " + effectiveness + "% of Base",
                (int) -attackSpeedChange + "% less Attack Speed");
    }

    public String tagLine() {
        StringBuilder line = new StringBuilder();
        for (SkillTag tag : tags) {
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

    private static String ordinal(int number) {
        return number == 2 ? "second" : number == 3 ? "third" : number + "th";
    }

    private static Set<SkillTag> tags(SkillTag first, SkillTag... rest) {
        return EnumSet.of(first, rest);
    }
}
