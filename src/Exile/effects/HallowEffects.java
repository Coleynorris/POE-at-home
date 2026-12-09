package Exile.effects;

import Exile.actors.Monster;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Hallowing Flame's look on the monsters that carry it.
public final class HallowEffects {
    private final SkillEffects effects;

    HallowEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Hallowing Flame (HallowingFlameArt, spec 108): one play per flamed monster, started on the update the flame is
    // inflicted (ZoneScene.afterStrikeHit), following its feet while the flame lasts (updateHallowingFlames); once the
    // flame is gone (its time over, used up by a hit, the monster dead or no longer in the zone) the play stops emitting
    // and its particles live out their life. A hit renewing the flame starts no second play. The moments reached
    // (counted whether or not the effect is shown), the plays started, the renewals, the newest play.
    final HallowingFlameArt hallowArt = HallowingFlameArt.get();
    ParticlePlayer.Play lastHallowPlay;
    int hallowMoments;
    int hallowPlaysStarted;
    int hallowRenewals;

    public ParticlePlayer.Play addHallowingFlame(Monster monster) {
        hallowMoments++;
        for (SkillEffects.HallowPlay each : effects.hallowPlays) {
            if (each.monster() == monster) {
                hallowRenewals++;
                return each.play();
            }
        }
        if (!hallowArt.plays()) {
            return null;
        }
        lastHallowPlay = hallowArt.start(monster.getFeetX(), monster.getFeetY(), effects.nextPlaySeed());
        effects.hallowPlays.add(new SkillEffects.HallowPlay(monster, lastHallowPlay));
        hallowPlaysStarted++;
        return lastHallowPlay;
    }

    // Each play follows its monster's feet; on the update its flame is gone it stops emitting. Called by ZoneScene once
    // an update after the flames' time has run down (updateBleeding), with the zone's monsters.
    public void updateHallowingFlames(List<Monster> inZone) {
        for (int i = effects.hallowPlays.size() - 1; i >= 0; i--) {
            SkillEffects.HallowPlay each = effects.hallowPlays.get(i);
            Monster monster = each.monster();
            each.play().moveTo(monster.getFeetX(), monster.getFeetY());
            if (monster.hasHallowingFlame() && inZone.contains(monster)) {
                each.play().update();
                continue;
            }
            each.play().stop();
            each.play().update();
            effects.hallowPlays.remove(i);
            effects.hallowPlaysFading.add(each.play());
        }
    }

    // The area is left: its monsters' flames go with it.
    public void clearHallowingFlames() {
        effects.hallowPlays.clear();
        effects.hallowPlaysFading.clear();
    }

    // Test hooks: the plays (following and fading), their live particles, the newest, the counts, the art.
    public List<ParticlePlayer.Play> getHallowPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (SkillEffects.HallowPlay each : effects.hallowPlays) {
            plays.add(each.play());
        }
        plays.addAll(effects.hallowPlaysFading);
        return plays;
    }

    public int countHallowParticles() {
        int count = effects.countParticles(effects.hallowPlaysFading);
        for (SkillEffects.HallowPlay each : effects.hallowPlays) {
            count += each.play().countParticles();
        }
        return count;
    }

    // The plays still following a flamed monster.
    public int countHallowsFollowed() {
        return effects.hallowPlays.size();
    }

    public ParticlePlayer.Play getLastHallowPlay() {
        return lastHallowPlay;
    }

    public int getHallowMoments() {
        return hallowMoments;
    }

    public int getHallowPlaysStarted() {
        return hallowPlaysStarted;
    }

    public int getHallowRenewals() {
        return hallowRenewals;
    }

    public HallowingFlameArt getHallowArt() {
        return hallowArt;
    }
}
