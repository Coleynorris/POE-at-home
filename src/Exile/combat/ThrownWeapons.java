package Exile.combat;

import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.effects.SkillEffects;
import Engine.Cooldown;
import java.awt.*;
import java.util.List;

// Spectral Throw's flying weapons and the Prismatic Burst they can trigger: throwing, their hits on the
// way out and back, the burst's cooldown and element.
public final class ThrownWeapons {
    private final PlayerCombat combat;

    ThrownWeapons(PlayerCombat combat) {
        this.combat = combat;
    }

    // Prismatic Burst Support (spec 104): when its spell was last triggered (zone time, ms; it waits out its cooldown
    // after that; its look is the game's effect, SkillEffects.addPrismaticBurst), and test hooks: the bursts triggered
    // and those its cooldown held back, the most burst plays at once, the last burst, and a forced element (null:
    // chosen at random by the attributes).
    double lastBurstMillis = Double.NEGATIVE_INFINITY;
    PrismaticBurst.Element forcedBurstElement;

    // Spectral Throw's use: one spectral copy of the main-hand weapon per projectile (one without Multiple
    // Projectiles, fanned as the Fireball's otherwise) leaves the player's hand toward the aim, out to the cursor or
    // SpectralThrow.RANGE, whichever is nearer. The use was refused before (unmetWeaponLine) without a weapon of the
    // gem's classes.
    void throwWeapons(double angle, SkillStats stats) {
        Item weapon = combat.zone.player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null) {
            return;
        }
        double distance = Math.max(SpectralThrow.SPEED, Math.min(SpectralThrow.RANGE, Math.hypot(combat.zone.aimX, combat.zone.aimY)));
        double spread = Math.toRadians(ProjectileBehaviour.PROJECTILE_SPREAD_DEGREES);
        for (int i = 0; i < stats.projectiles; i++) {
            double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
            combat.log.throwsMade++;
            SpectralThrow thrown = new SpectralThrow(combat.log.throwsMade, weapon.getBase(), stats, combat.zone.player.getFeetX(),
                    combat.zone.player.getFeetY(), angle + offset, distance, combat.zone.player.getThrowReleaseLift());
            combat.zone.thrownWeapons.add(thrown);
            // Its effect (spec 112): the look only, riding on it until it vanishes (no actor, no collision).
            combat.zone.effects.getThrowEffects().addThrowFlight(thrown);
        }
        combat.log.peakThrown = Math.max(combat.log.peakThrown, combat.zone.thrownWeapons.size());
    }

    // Every thrown weapon flies one update; each living monster it touches that it may hit now (not rolled against in
    // the last 225 ms) takes an attack roll; one back at the player is gone.
    public void updateThrownWeapons() {
        for (int i = combat.zone.thrownWeapons.size() - 1; i >= 0; i--) {
            SpectralThrow thrown = combat.zone.thrownWeapons.get(i);
            thrown.update(combat.zone.map, combat.zone.player.getFeetX(), combat.zone.player.getFeetY());
            if (thrown.isOver()) {
                keepLast(combat.log.throwsReturned, new int[]{thrown.getId(), thrown.getAge(), thrown.getTurnAge()});
                combat.zone.thrownWeapons.remove(i);
                continue;
            }
            for (Monster monster : combat.zone.instance.getMonsters()) {
                if (!monster.isDead() && thrown.touches(monster) && thrown.canHit(monster)) {
                    thrown.remember(monster);
                    throwHit(thrown, monster);
                }
            }
        }
    }

    // A thrown weapon reaching a monster: an attack, so it rolls against the monster's evasion; a miss deals nothing and
    // shows no number (the weapon flies on). A hit is the skill's hit (hitMonster: armour, then Prismatic Burst).
    void throwHit(SpectralThrow thrown, Monster monster) {
        Damage hit = null;
        if (combat.hits(monster, PlayerCombat.ATTACK_TAGS)) {
            hit = thrown.getStats().rollHit(combat.zone.damageRandom);
            combat.hitMonster(monster, hit, thrown.getStats());
            // The impact's effect at its feet (spec 112), only for a hit that lands.
            combat.zone.effects.getThrowEffects().addThrowImpact(monster.getFeetX(), monster.getFeetY(), thrown.getHeading());
        }
        keepLast(combat.log.throwHits, new PlayerCombat.ThrowHit(thrown.getId(), monster, combat.zone.updateCount, thrown.getAge(), thrown.isReturning(), hit));
    }

    // The test logs keep only their last THROW_LOG_LIMIT entries, so a long game does not fill them up.
    static final int THROW_LOG_LIMIT = 2000;

    static <T> void keepLast(List<T> log, T entry) {
        if (log.size() >= THROW_LOG_LIMIT) {
            log.remove(0);
        }
        log.add(entry);
    }

    // Prismatic Burst at the monster a supported attack hit: refused while its cooldown runs (one stored use, the
    // level's Cooldown since the last burst); else it chooses its element by the player's attributes and hits every
    // living monster in its radius once with that element's damage. A spell: it never misses, armour does not touch
    // it (Monster.takeHit lowers only physical damage with armour), each monster's resistance to the element does; it
    // costs no mana, and its kills are the player's (damage, rewardKill).
    void triggerPrismaticBurst(Monster target, int level) {
        GemLevels.BurstRow row = GemLevels.burst(GemType.PRISMATIC_BURST, level);
        if (row == null) {
            return;
        }
        double now = combat.zoneMillis();
        if (now - lastBurstMillis < row.cooldownMillis()) {
            combat.log.burstsOnCooldown++;
            return;
        }
        lastBurstMillis = now;
        combat.log.burstsTriggered++;
        Stats stats = combat.zone.player.getStats();
        PrismaticBurst.Element element = forcedBurstElement != null ? forcedBurstElement
                : PrismaticBurst.chooseElement(combat.zone.damageRandom, stats.get(Stat.STRENGTH), stats.get(Stat.DEXTERITY),
                stats.get(Stat.INTELLIGENCE));
        Stat elementDamage = element == PrismaticBurst.Element.FIRE ? Stat.FIRE_DAMAGE
                : element == PrismaticBurst.Element.COLD ? Stat.COLD_DAMAGE : Stat.LIGHTNING_DAMAGE;
        double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, elementDamage, Stat.ELEMENTAL_DAMAGE, Stat.AREA_DAMAGE);
        double radius = PrismaticBurst.radius(row);
        double x = target.getFeetX();
        double y = target.getFeetY();
        List<Monster> hit = new java.util.ArrayList<>();
        List<Damage> rolled = new java.util.ArrayList<>();
        List<Double> lost = new java.util.ArrayList<>();
        for (Monster monster : combat.zone.instance.getMonsters()) {
            if (monster.isDead() || Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) > radius) {
                continue;
            }
            Damage damage = PrismaticBurst.roll(row, element, combat.zone.damageRandom, multiplier);
            double before = monster.getLife();
            combat.damage(monster, damage);
            hit.add(monster);
            rolled.add(damage);
            lost.add(before - monster.getLife());
        }
        combat.log.lastBurst = new PlayerCombat.Burst(target, element, radius, now, hit, rolled, lost);
        // The chosen element's effect at the hit monster's feet (the look only: no actor, no collision).
        combat.zone.effects.getThrowEffects().addPrismaticBurst(element, x, y);
        combat.log.peakBurstPlays = Math.max(combat.log.peakBurstPlays, combat.zone.effects.getThrowEffects().getBurstPlays().size());
    }

    // Test hooks for Spectral Throw: the weapons in flight (oldest first), the throws made, the most in the air at once
    // (and starting that count over), each roll on a monster, and each weapon that came back ({id, updates of flight,
    // update it turned}).
    public List<SpectralThrow> getThrownWeapons() {
        return List.copyOf(combat.zone.thrownWeapons);
    }

    // Starts the peaks and the logs of the thrown weapons and bursts over (a capture scenario's next test).
    public void resetThrowAndBurstLogs() {
        combat.log.peakThrown = combat.zone.thrownWeapons.size();
        combat.log.peakBurstPlays = combat.zone.effects.getThrowEffects().getBurstPlays().size();
        combat.log.throwHits.clear();
        combat.log.throwsReturned.clear();
    }

    public int countBurstPlays() {
        return combat.zone.effects.getThrowEffects().getBurstPlays().size();
    }

    public double getLastBurstMillis() {
        return lastBurstMillis;
    }

    public void readyPrismaticBurst() {
        lastBurstMillis = Double.NEGATIVE_INFINITY;
    }

    public void forceBurstElement(PrismaticBurst.Element element) {
        forcedBurstElement = element;
    }

    // Test hook: one supported attack hit on a monster through the thrown weapon's own path (the attack roll, then
    // hitMonster, which triggers the burst); the hit rolled, or null on a miss.
    public Damage throwHitOnce(Monster monster, SkillStats stats) {
        if (!combat.hits(monster, PlayerCombat.ATTACK_TAGS)) {
            return null;
        }
        Damage hit = stats.rollHit(combat.zone.damageRandom);
        combat.hitMonster(monster, hit, stats);
        return hit;
    }
}
