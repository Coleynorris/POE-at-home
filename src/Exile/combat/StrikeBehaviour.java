package Exile.combat;

import Exile.actors.Monster;
import Exile.world.ZoneScene;
import java.util.Set;

// A strike: one hit roll on the nearest monster in front, then what the linked supports add to a hit
// that landed (Ancestral Call's spirit strikes, Melee Splash). A strike skill with an effect of its
// own extends this class and draws it in showHit (or afterSupports).
class StrikeBehaviour implements SkillBehaviour {

    @Override
    public final void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        Set<SkillTag> tags = skill.getTags();
        Monster target = combat.strikeTarget();
        combat.log.lastStruck = new java.util.ArrayList<>();
        combat.log.lastSplashed = new java.util.ArrayList<>();
        combat.log.strikeRolls += target != null ? 1 : 0;
        if (target != null && combat.hits(target, tags)) {
            combat.log.lastStrikeLanded = true;
            // Bleeding as this strike lands, before its own bleed roll (Double Strike's effect).
            boolean bledBefore = target.isBleeding();
            Damage hit = stats.rollHit(zone.damageRandom);
            combat.hitMonster(target, hit, stats);
            combat.log.lastStruck.add(new PlayerCombat.Struck(target, hit, false));
            combat.afterStrikeHit(target, stats);
            double blow = Math.atan2(target.getFeetY() - zone.player.getFeetY(), target.getFeetX() - zone.player.getFeetX());
            showHit(combat, target, blow, bledBefore);
            if (stats.spiritStrikes > 0) {
                // Ancestral Call: the same swing strikes other monsters at once.
                zone.effects.addStrikeMark(target.getFeetX(), target.getFeetY(), false);
                combat.spiritStrikes(target, stats, tags);
            }
            if (stats.splashRadius > 0) {
                // Melee Splash: each monster the swing hit splashes the ones around it.
                combat.splash(stats, tags);
            }
            afterSupports(combat, target, stats, blow);
        } else if (target == null) {
            zone.hitBarrelsInFront(PlayerCombat.ATTACK_REACH, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), true);
        }
        combat.fortifyIfStruck(stats);
    }

    // The skill's own effect on the monster its strike just hit; `blow` is the direction from the
    // player to it. A plain strike has none.
    void showHit(PlayerCombat combat, Monster target, double blow, boolean bledBefore) {
    }

    // What the skill does after the supports' extra hits (Molten Strike's balls). Nothing by default.
    void afterSupports(PlayerCombat combat, Monster target, SkillStats stats, double blow) {
    }
}
