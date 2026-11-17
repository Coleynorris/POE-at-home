package Exile;

import java.util.Set;

// A skill the player can use: the active gem's skill, possibly wrapped by support gems
// (Decorator pattern: each SupportedSkill wraps a Skill and changes its numbers).
public interface Skill {

    // The active gem that gives this skill (it identifies the skill on the skill bar).
    Item getGem();

    GemType getType();

    Set<SkillTag> getTags();

    // The numbers of one use right now, for this player (weapon, stats).
    SkillStats computeStats(Player player);

    // Names of the supports applied, outermost first (for display).
    String describeSupports();
}
