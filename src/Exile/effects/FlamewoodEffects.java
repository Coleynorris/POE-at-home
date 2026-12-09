package Exile.effects;

import Exile.combat.Damage;
import Exile.actors.Monster;
import Exile.combat.Totem;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

// Flamewood's Avenging Flame: the flames a totem launches, their flight, their landing and their looks.
public final class FlamewoodEffects {
    private final SkillEffects effects;

    FlamewoodEffects(SkillEffects effects) {
        this.effects = effects;
    }

    int flameSurgesStarted;
    int flameFlightsStarted;
    int flameImpactsStarted;
    int flameAurasStarted;

    // A flamewood totem launches a bolt at (toX, toY). The surge starts at the totem's feet and the flight at the
    // bolt's first point (over the totem's head), both aimed along the bolt's way; this runs after the update's
    // updateFlames (a monster's blow), so each takes its first update here and the frame shows it.
    public SkillEffects.AvengingFlame launchFlame(Totem totem, double toX, double toY, double radius, double fireDamage,
                                     Monster attacker) {
        SkillEffects.AvengingFlame flame = new SkillEffects.AvengingFlame(totem.getFeetX(), totem.getFeetY(), toX, toY, radius, fireDamage,
                totem, attacker);
        effects.flames.add(flame);
        double aim = Math.atan2(toY - flame.fromY, toX - flame.fromX);
        if (effects.flamewoodArt.plays(FlamewoodArt.SURGE)) {
            flame.surge = effects.flamewoodArt.start(FlamewoodArt.SURGE, flame.fromX, flame.fromY, aim, effects.nextPlaySeed());
            flame.surge.update();
            effects.flameSurges.add(flame.surge);
            flameSurgesStarted++;
        }
        if (effects.flamewoodArt.plays(FlamewoodArt.FLIGHT)) {
            double[] at = flame.at(0);
            flame.flight = effects.flamewoodArt.start(FlamewoodArt.FLIGHT, at[0], at[1], aim, effects.nextPlaySeed());
            flame.flight.update();
            flameFlightsStarted++;
        }
        return flame;
    }

    // Moves the bolts; one landing burns each living monster whose feet are within its radius once,
    // for its fixed fire damage (a spell: it always hits; hitMonster deals it through the monster's
    // defences). The player and the totems are never hit. The bolt's flight rides on it along its arc; on the
    // update it lands the flight stops emitting there (its trails and sparks live their lives out) and the
    // impact and one round of the aura start at the landing point (their first update here, so the frame shows
    // them).
    public void updateFlames(List<Monster> monsters, BiConsumer<Monster, Damage> hitMonster) {
        effects.updatePlays(effects.flameSurges);
        effects.updatePlays(effects.flameFading);
        effects.updatePlays(effects.flameImpacts);
        effects.updatePlays(effects.flameAuras);
        effects.flightsJustLanded.clear();
        for (int i = effects.flames.size() - 1; i >= 0; i--) {
            SkillEffects.AvengingFlame flame = effects.flames.get(i);
            if (--flame.updatesLeft > 0) {
                if (flame.flight != null) {
                    double[] at = flame.at(flame.progress());
                    flame.flight.moveTo(at[0], at[1]);
                    flame.flight.update();
                }
                continue;
            }
            effects.flames.remove(i);
            if (flame.flight != null) {
                flame.flight.moveTo(flame.toX, flame.toY);
                flame.flight.update();
                flame.flight.stop();
                effects.flameFading.add(flame.flight);
                effects.flightsJustLanded.add(flame.flight);
            }
            if (effects.flamewoodArt.plays(FlamewoodArt.IMPACT)) {
                flame.impact = effects.flamewoodArt.start(FlamewoodArt.IMPACT, flame.toX, flame.toY,
                        Math.atan2(flame.toY - flame.fromY, flame.toX - flame.fromX), effects.nextPlaySeed());
                flame.impact.update();
                effects.flameImpacts.add(flame.impact);
                flameImpactsStarted++;
            }
            if (effects.flamewoodArt.plays(FlamewoodArt.AURA)) {
                // One round of its file (emitter_duration), aimed nowhere in particular (0): the fiery ring on
                // the ground where the bolt fell (FlamewoodArt says why it is read so).
                flame.aura = effects.flamewoodArt.start(FlamewoodArt.AURA, flame.toX, flame.toY, 0, effects.nextPlaySeed());
                flame.aura.update();
                effects.flameAuras.add(flame.aura);
                flameAurasStarted++;
            }
            for (Monster monster : monsters) {
                if (monster.isDead()
                        || Math.hypot(monster.getFeetX() - flame.toX, monster.getFeetY() - flame.toY) > flame.radius) {
                    continue;
                }
                double before = monster.getLife();
                hitMonster.accept(monster, new Damage(0, flame.fireDamage, 0, 0));
                flame.burned.add(monster);
                flame.lifeLost.add(before - monster.getLife());
            }
        }
    }

    public int countFlames() {
        return effects.flames.size();
    }

    // Test hooks for Flamewood's effect: the plays started of each moment, the plays going on (surges, landed
    // bolts' fading flights, impacts, aura rounds, and the flights of the bolts in the air), their live particles,
    // where each is drawn now, the art.
    public int countFlameSurgesStarted() {
        return flameSurgesStarted;
    }

    public int countFlameFlightsStarted() {
        return flameFlightsStarted;
    }

    public int countFlameImpactsStarted() {
        return flameImpactsStarted;
    }

    public int countFlameAurasStarted() {
        return flameAurasStarted;
    }

    public List<ParticlePlayer.Play> flamePlays() {
        List<ParticlePlayer.Play> all = new ArrayList<>(effects.flameSurges);
        for (SkillEffects.AvengingFlame flame : effects.flames) {
            if (flame.flight != null) {
                all.add(flame.flight);
            }
        }
        all.addAll(effects.flameFading);
        all.addAll(effects.flameImpacts);
        all.addAll(effects.flameAuras);
        return all;
    }

    // The same (every play now belongs to a bolt: the aura's round is started by its landing).
    public List<ParticlePlayer.Play> boltPlays() {
        return flamePlays();
    }

    public List<ParticlePlayer.Play> getFlameAuras() {
        return effects.flameAuras;
    }

    public int countFlameParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : flamePlays()) {
            count += play.countParticles() + play.countTrailPoints();
        }
        return count;
    }

    public FlamewoodArt getFlamewoodArt() {
        return effects.flamewoodArt;
    }
}
