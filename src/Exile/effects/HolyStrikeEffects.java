package Exile.effects;

import Exile.combat.HolyArmament;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Holy Strike's looks: the strike's trails, an armament being summoned, standing and fading out.
public final class HolyStrikeEffects {
    private final SkillEffects effects;

    HolyStrikeEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Holy Strike (HolyStrikeArt, spec 106): the strike's trails along the swing, drawn from the update its hit lands
    // (started as Double Strike's); at a new armament's summon the refresh file's burst at its feet (SUMMON) and
    // holy_mace.ao's `fadein` burst on it (ARMAMENT), and when its fade begins holy_mace.ao's `fadeout` burst on it;
    // the armament's plays follow it until it is gone (updateArmamentPlays). The moments reached (counted whether or
    // not a part has anything to play), the plays started, the newest of each.
    final HolyStrikeArt holyArt = HolyStrikeArt.get();
    ParticlePlayer.Play lastHolyStrike;
    ParticlePlayer.Play lastSummon;
    ParticlePlayer.Play lastArmamentPlay;
    ParticlePlayer.Play lastFadeOutPlay;
    int holyHitMoments;
    int summonMoments;
    int fadeOutMoments;
    int holyStrikesStarted;
    int summonsStarted;
    int armamentPlaysStarted;
    int fadeOutPlaysStarted;

    // The strike's hit: its trails swept along the swing that just ended, from the player's feet (`fromX`, `fromY`)
    // to the struck monster's (`feetX`, `feetY`) over `swingSeconds` (HolyStrikeArt.start).
    public ParticlePlayer.Play addHolyStrikeHit(double fromX, double fromY, double feetX, double feetY, double angle,
                                                double swingSeconds) {
        holyHitMoments++;
        if (!holyArt.plays(HolyStrikeArt.STRIKE)) {
            return null;
        }
        lastHolyStrike = holyArt.startStrike(fromX, fromY, feetX, feetY, angle, swingSeconds, effects.nextPlaySeed());
        effects.holyPlays.add(lastHolyStrike);
        holyStrikesStarted++;
        return lastHolyStrike;
    }

    // A new armament: the refresh file's burst at its feet, and holy_mace.ao's fade-in burst on it.
    public void addArmamentSummon(HolyArmament armament) {
        summonMoments++;
        if (holyArt.plays(HolyStrikeArt.SUMMON)) {
            lastSummon = holyArt.start(HolyStrikeArt.SUMMON, armament.getFeetX(), armament.getFeetY(), 0,
                    effects.nextPlaySeed());
            effects.holyPlays.add(lastSummon);
            summonsStarted++;
        }
        if (holyArt.plays(HolyStrikeArt.ARMAMENT)) {
            lastArmamentPlay = holyArt.start(HolyStrikeArt.ARMAMENT, armament.getFeetX(), armament.getFeetY(), 0,
                    effects.nextPlaySeed());
            effects.armamentPlays.add(new SkillEffects.ArmamentPlay(armament, lastArmamentPlay, false));
            armamentPlaysStarted++;
        }
    }

    // Each armament's plays follow it; on the update its fade begins (its end age set) holy_mace.ao's fade-out burst
    // starts on it; once it is gone its plays stop and their particles live out their life. Called by ZoneScene once
    // an update after the armaments have moved (not in update(), which runs before).
    public void updateArmamentPlays() {
        for (int i = effects.armamentPlays.size() - 1; i >= 0; i--) {
            SkillEffects.ArmamentPlay each = effects.armamentPlays.get(i);
            HolyArmament armament = each.armament();
            if (!each.fadeOut() && !armament.isActive() && !each.fadeSeen) {
                // Its fade began (on this update: this runs every update after the armaments have moved).
                each.fadeSeen = true;
                fadeOutMoments++;
                if (holyArt.plays(HolyStrikeArt.ARMAMENT)) {
                    lastFadeOutPlay = holyArt.start(HolyStrikeArt.ARMAMENT, armament.getFeetX(), armament.getFeetY(),
                            0, effects.nextPlaySeed());
                    lastFadeOutPlay.update();
                    effects.armamentPlays.add(new SkillEffects.ArmamentPlay(armament, lastFadeOutPlay, true));
                    fadeOutPlaysStarted++;
                }
            }
            each.play().moveTo(armament.getFeetX(), armament.getFeetY());
            if (armament.isGone()) {
                // No longer following it; its emitters run out as the file gives them (SkillEffects.update).
                effects.armamentPlays.remove(i);
                effects.armamentPlaysFading.add(each.play());
                continue;
            }
            each.play().update();
        }
    }


    // The area is left: the armaments go with it (ZoneScene.unload), so do their plays.
    public void clearArmamentPlays() {
        effects.armamentPlays.clear();
        effects.armamentPlaysFading.clear();
    }

    // Test hooks: holy_mace.ao's fade-out moments reached and plays started, the newest.
    public int getFadeOutMoments() {
        return fadeOutMoments;
    }

    public int getFadeOutPlaysStarted() {
        return fadeOutPlaysStarted;
    }

    public ParticlePlayer.Play getLastFadeOutPlay() {
        return lastFadeOutPlay;
    }

    // Test hooks: the strike and summon plays going on, the armaments' plays (standing and fading), their live
    // particles, the newest of each, the moments reached and the plays started, the art.
    public List<ParticlePlayer.Play> getHolyPlays() {
        return effects.holyPlays;
    }

    public List<ParticlePlayer.Play> getArmamentPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (SkillEffects.ArmamentPlay each : effects.armamentPlays) {
            plays.add(each.play());
        }
        plays.addAll(effects.armamentPlaysFading);
        return plays;
    }

    public int countHolyParticles() {
        int count = effects.countParticles(effects.holyPlays) + effects.countParticles(effects.armamentPlaysFading);
        for (SkillEffects.ArmamentPlay each : effects.armamentPlays) {
            count += each.play().countParticles();
        }
        return count;
    }

    public ParticlePlayer.Play getLastHolyStrike() {
        return lastHolyStrike;
    }

    public ParticlePlayer.Play getLastSummon() {
        return lastSummon;
    }

    public ParticlePlayer.Play getLastArmamentPlay() {
        return lastArmamentPlay;
    }

    public int getHolyHitMoments() {
        return holyHitMoments;
    }

    public int getSummonMoments() {
        return summonMoments;
    }

    public int getHolyStrikesStarted() {
        return holyStrikesStarted;
    }

    public int getSummonsStarted() {
        return summonsStarted;
    }

    public int getArmamentPlaysStarted() {
        return armamentPlaysStarted;
    }

    public HolyStrikeArt getHolyArt() {
        return holyArt;
    }
}
