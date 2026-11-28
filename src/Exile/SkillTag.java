package Exile;

// What kind of skill a gem gives, as the game's gem tags. Supports only apply to skills
// with the tags they support (e.g. Faster Attacks: attacks only).
public enum SkillTag {
    // The last five are Steelskin's (T:activeskills steelskin ActiveSkillTypes): a guard buff
    // used at once, with a duration and a cooldown. TOTEM: a skill that puts a totem on the ground
    // (Decoy Totem; T:activeskills decoy_totem SummonsTotem).
    ATTACK, SPELL, MELEE, STRIKE, PROJECTILE, AREA, FIRE, SLAM, PHYSICAL, BUFF, INSTANT, DURATION, GUARD, COOLDOWN,
    TOTEM;

    public String getDisplayName() {
        String name = name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
