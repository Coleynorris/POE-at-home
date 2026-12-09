package Exile.combat;

import Exile.items.Item;
import Exile.actors.Player;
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

    // The same with the gems' whole names ("Ruthless Support"), as the tooltip's "Supported by" line.
    default String describeSupportGems() {
        return "";
    }

    // True if this support gem is applied to the skill.
    default boolean hasSupport(GemType support) {
        return false;
    }

    // The skill is used now with these numbers (its mana spent): a support that counts uses
    // (Ruthless) changes this use's numbers.
    default void use(Player player, SkillStats stats) {
    }
}
