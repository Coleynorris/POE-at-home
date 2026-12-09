package Exile.combat;

import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
import java.awt.*;
import java.util.List;

// Holy Strike's armaments: summoning one, what each attacks, their hits, and taking them away.
public final class HolyArmaments {
    private final PlayerCombat combat;

    HolyArmaments(PlayerCombat combat) {
        this.combat = combat;
    }

    // How far beside the monster an armament appears (px, toward the player, the second one on the other side),
    // and how close it stays to the player while it has no target. The look only.
    static final double ARMAMENT_GAP = 55;
    static final double ARMAMENT_WAIT_GAP = 70;
    // A dead target's replacement: the nearest living monster within this distance of it (px, spec 103).
    static final double ARMAMENT_RETARGET_RADIUS = 400;

    // Holy Strike's hit summons a copy of the main-hand weapon next to the monster: past the limit the oldest standing
    // one is taken away first. Its numbers are made now, once: the strike's with the minion damage change
    // (active_skill_minion_damage_+%_final), no flame and no summon of its own. No weapon of the allowed classes: none.
    void summonArmament(Monster target, SkillStats stats) {
        Item weapon = combat.zone.player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null || weapon.getBase().getAttackTimeMillis() <= 0
                || !GemType.HOLY_STRIKE.allowsWeaponClass(combat.zone.player.getWeaponClass())) {
            return;
        }
        int standing = countArmaments();
        for (int i = 0; i < combat.zone.armaments.size() && standing >= stats.armamentLimit; i++) {
            if (combat.zone.armaments.get(i).isActive()) {
                combat.zone.armaments.get(i).remove();
                standing--;
            }
        }
        SkillStats armamentStats = stats.withDamageTimes(1 + stats.armamentDamagePercent / 100);
        armamentStats.hallowingFlameMillis = 0;
        armamentStats.armamentLimit = 0;
        armamentStats.prismaticBurstLevel = 0;
        double reach = (combat.zone.player.getReachUnits() + stats.armamentReachUnits) * Player.PIXELS_PER_UNIT;
        // Beside the monster on the player's side, turned a little left or right so two don't stand on each other.
        double dx = combat.zone.player.getFeetX() - target.getFeetX();
        double dy = combat.zone.player.getFeetY() - target.getFeetY();
        double length = Math.hypot(dx, dy);
        double towardX = length > 0 ? dx / length : 0;
        double towardY = length > 0 ? dy / length : 1;
        double side = combat.log.armamentsMade % 2 == 0 ? 1 : -1;
        double angle = Math.atan2(towardY, towardX) + side * Math.toRadians(60);
        combat.log.armamentsMade++;
        HolyArmament armament = new HolyArmament(combat.log.armamentsMade, weapon.getBase(), armamentStats, reach,
                1000 / stats.usesPerSecond, GemType.HOLY_STRIKE_DURATION_MILLIS,
                target.getFeetX() + Math.cos(angle) * ARMAMENT_GAP, target.getFeetY() + Math.sin(angle) * ARMAMENT_GAP);
        combat.zone.armaments.add(armament);
        // The game's summon and standing effects on it (HolyStrikeArt, spec 106).
        combat.zone.effects.getHolyStrike().addArmamentSummon(armament);
        combat.log.peakArmaments = Math.max(combat.log.peakArmaments, countArmaments());
    }

    // Every armament: its time runs down; a standing one walks to the target (or stays by the player without one)
    // and attacks it when its timer is ready. Those whose fade is over are let go.
    public void updateArmaments() {
        if (combat.zone.armaments.isEmpty()) {
            return;
        }
        Monster target = armamentTarget();
        double speed = combat.zone.player.getSpeed();
        for (int i = 0; i < combat.zone.armaments.size(); i++) {
            HolyArmament armament = combat.zone.armaments.get(i);
            armament.update();
            if (!armament.isActive()) {
                continue;
            }
            if (target == null) {
                armament.walkToward(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), speed, ARMAMENT_WAIT_GAP);
            } else if (!armament.reaches(target)) {
                armament.walkToward(target.getFeetX(), target.getFeetY(), speed, ARMAMENT_GAP);
            } else if (armament.isReady()) {
                armament.swingAt(target);
                armamentAttack(armament, target);
            }
        }
        for (int i = combat.zone.armaments.size() - 1; i >= 0; i--) {
            if (combat.zone.armaments.get(i).isGone()) {
                combat.zone.armaments.remove(i);
            }
        }
    }

    // The armaments' target: the monster the player last hit with Holy Strike; if it is dead, the nearest living
    // monster within ARMAMENT_RETARGET_RADIUS of it (it becomes the target), else none.
    Monster armamentTarget() {
        if (combat.zone.holyStrikeTarget == null || !combat.zone.holyStrikeTarget.isDead()) {
            return combat.zone.holyStrikeTarget;
        }
        Monster best = null;
        double bestDistance = ARMAMENT_RETARGET_RADIUS;
        for (Monster monster : combat.zone.instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - combat.zone.holyStrikeTarget.getFeetX(),
                    monster.getFeetY() - combat.zone.holyStrikeTarget.getFeetY());
            if (!monster.isDead() && distance <= bestDistance) {
                bestDistance = distance;
                best = monster;
            }
        }
        if (best != null) {
            combat.zone.holyStrikeTarget = best;
        }
        return best;
    }

    // One armament attack: an attack hit, rolled with the player's accuracy against the monster's evasion, then the
    // armament's numbers through hitMonster (a kill is the player's: rewardKill).
    void armamentAttack(HolyArmament armament, Monster target) {
        combat.log.armamentAttacks++;
        if (!combat.hits(target, PlayerCombat.ATTACK_TAGS)) {
            combat.log.armamentMisses++;
            return;
        }
        combat.log.lastArmamentHit = armament.getStats().rollHit(combat.zone.damageRandom);
        combat.hitMonster(target, combat.log.lastArmamentHit, armament.getStats());
    }

    // The player's death: every standing armament stops and fades (also a test hook: the capture scenarios start a
    // test over with none).
    public void removeArmaments() {
        for (int i = 0; i < combat.zone.armaments.size(); i++) {
            combat.zone.armaments.get(i).remove();
        }
    }

    // Test hooks for Holy Strike's armaments: those standing now, every one still drawn (oldest first), the most
    // standing at once since the zone began (and starting that count over), the armaments made, their attacks and
    // misses, the last hit one rolled, and their target.
    public int countArmaments() {
        int standing = 0;
        for (int i = 0; i < combat.zone.armaments.size(); i++) {
            if (combat.zone.armaments.get(i).isActive()) {
                standing++;
            }
        }
        return standing;
    }

    public List<HolyArmament> getArmaments() {
        return List.copyOf(combat.zone.armaments);
    }

    public Monster getArmamentTarget() {
        return combat.zone.holyStrikeTarget;
    }

    // Test hook: one armament's hit on a monster through its own path (hit roll with the player's accuracy, then
    // hitMonster); the hit rolled, or null on a miss.
    public Damage armamentHitOnce(HolyArmament armament, Monster monster) {
        int misses = combat.log.armamentMisses;
        armamentAttack(armament, monster);
        return combat.log.armamentMisses > misses ? null : combat.log.lastArmamentHit;
    }
}
