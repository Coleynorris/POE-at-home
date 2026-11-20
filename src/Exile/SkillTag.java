package Exile;

// What kind of skill a gem gives, as the game's gem tags. Supports only apply to skills
// with the tags they support (e.g. Faster Attacks: attacks only).
public enum SkillTag {
    ATTACK, SPELL, MELEE, STRIKE, PROJECTILE, AREA, FIRE, SLAM, PHYSICAL;

    public String getDisplayName() {
        String name = name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
