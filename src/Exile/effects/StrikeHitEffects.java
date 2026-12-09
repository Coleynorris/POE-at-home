package Exile.effects;

import Exile.actors.Monster;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The looks of strike hits from the game's files: Melee Splash, Double Strike's slashes, Viper Strike's
// hit and orb.
public final class StrikeHitEffects {
    private final SkillEffects effects;

    StrikeHitEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Melee Splash's effect (MeleeSplashArt, spec 096): one play per splash centre, at the struck monster's feet,
    // started on the update the splash hits (ZoneScene.splash, before this update's update(): the play takes its
    // first update there, so the first frame shows its first particles). The plays going on, the newest (kept after
    // it ends), and how many were started. Seeded as the others (nextPlaySeed). Nothing is drawn when the effect is
    // switched off or its file gives nothing to draw.
    final MeleeSplashArt splashArt = MeleeSplashArt.get();
    ParticlePlayer.Play lastSplash;
    int splashesStarted;

    public ParticlePlayer.Play addSplash(double feetX, double feetY) {
        if (!splashArt.playsSplash()) {
            return null;
        }
        lastSplash = splashArt.start(feetX, feetY, effects.nextPlaySeed());
        effects.splashPlays.add(lastSplash);
        splashesStarted++;
        return lastSplash;
    }

    // Test hooks: the plays going on, their live particles, the newest play, how many were started, the art.
    public int countSplashPlays() {
        return effects.splashPlays.size();
    }

    public int countSplashParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : effects.splashPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<ParticlePlayer.Play> getSplashPlays() {
        return effects.splashPlays;
    }

    public ParticlePlayer.Play getLastSplash() {
        return lastSplash;
    }

    public int getSplashesStarted() {
        return splashesStarted;
    }

    public MeleeSplashArt getSplashArt() {
        return splashArt;
    }

    // Double Strike's hits (DoubleStrikeArt, spec 105): one play per strike that lands, at the struck monster's feet,
    // along the blow, started on the update the strike hits (ZoneScene.release, before this update's update(): the play
    // takes its first update there, so the first frame shows its first particles). The plays going on, the newest (kept
    // after it ends), and how many were started. Seeded as the others (nextPlaySeed).
    final DoubleStrikeArt doubleArt = DoubleStrikeArt.get();
    final List<ParticlePlayer.Play> doublePlays = new ArrayList<>();
    ParticlePlayer.Play lastDouble;
    int doublesStarted;

    // `strike`: 0 the first strike of the use, 1 the second; `bleeding`: the struck monster bled as it landed.
    public ParticlePlayer.Play addDoubleStrikeHit(double feetX, double feetY, double angle, int strike,
                                                  boolean bleeding) {
        int part = DoubleStrikeArt.partOf(strike, bleeding);
        if (!doubleArt.plays(part)) {
            return null;
        }
        lastDouble = doubleArt.start(part, feetX, feetY, angle, effects.nextPlaySeed());
        doublePlays.add(lastDouble);
        doublesStarted++;
        return lastDouble;
    }

    // Test hooks: the plays going on, their live particles, the newest play, how many were started, the art.
    public List<ParticlePlayer.Play> getDoublePlays() {
        return doublePlays;
    }

    public int countDoubleParticles() {
        return effects.countParticles(doublePlays);
    }

    public ParticlePlayer.Play getLastDouble() {
        return lastDouble;
    }

    public int getDoublesStarted() {
        return doublesStarted;
    }

    public DoubleStrikeArt getDoubleArt() {
        return doubleArt;
    }

    // Viper Strike (ViperStrikeArt, spec 105): the hit, one play per landing strike at the struck monster's feet,
    // started as Double Strike's; the poison orb, one per monster the strike poisoned, playing at its feet while its
    // poison ticks (updateViperOrbs), then the orb's end where it was. The hits and ends going on, the orbs, the newest
    // of each, and how many were started.
    final ViperStrikeArt viperArt = ViperStrikeArt.get();
    final List<ParticlePlayer.Play> viperPlays = new ArrayList<>();
    final List<ViperOrb> viperOrbs = new ArrayList<>();
    // An orb whose poison ended lives out its particles here.
    final List<ParticlePlayer.Play> viperOrbsFading = new ArrayList<>();
    ParticlePlayer.Play lastViperHit;
    ParticlePlayer.Play lastViperOrb;
    ParticlePlayer.Play lastViperOrbEnd;
    int viperHitsStarted;
    int viperOrbsStarted;
    int viperOrbEndsStarted;

    // A poisoned monster's orb play.
    record ViperOrb(Monster monster, ParticlePlayer.Play play) {
    }

    public ParticlePlayer.Play addViperHit(double feetX, double feetY, double angle) {
        if (!viperArt.plays(0)) {
            return null;
        }
        lastViperHit = viperArt.start(0, feetX, feetY, angle, effects.nextPlaySeed());
        viperPlays.add(lastViperHit);
        viperHitsStarted++;
        return lastViperHit;
    }

    // The orb on a monster the strike poisoned; none when it has one already (its poison only lasts longer).
    public ParticlePlayer.Play addViperOrb(Monster monster, double angle) {
        if (!viperArt.plays(1)) {
            return null;
        }
        for (ViperOrb orb : viperOrbs) {
            if (orb.monster() == monster) {
                return orb.play();
            }
        }
        lastViperOrb = viperArt.start(1, monster.getFeetX(), monster.getFeetY(), angle, effects.nextPlaySeed());
        viperOrbs.add(new ViperOrb(monster, lastViperOrb));
        viperOrbsStarted++;
        return lastViperOrb;
    }

    // Each orb follows its monster; once its poison is over (or it died), the orb's emitters stop, its particles live
    // out their life, and the orb's end plays there. Called by ZoneScene once a update after the monsters' poison has
    // ticked (not in update(), which runs before it), so the orb ends on the update the poison ends.
    public void updateViperOrbs() {
        for (int i = viperOrbs.size() - 1; i >= 0; i--) {
            ViperOrb orb = viperOrbs.get(i);
            Monster monster = orb.monster();
            orb.play().moveTo(monster.getFeetX(), monster.getFeetY());
            if (monster.isPoisoned() && !monster.isDead()) {
                orb.play().update();
                continue;
            }
            orb.play().stop();
            orb.play().update();
            viperOrbs.remove(i);
            viperOrbsFading.add(orb.play());
            if (viperArt.plays(2)) {
                lastViperOrbEnd = viperArt.start(2, monster.getFeetX(), monster.getFeetY(), 0, effects.nextPlaySeed());
                lastViperOrbEnd.update();
                viperPlays.add(lastViperOrbEnd);
                viperOrbEndsStarted++;
            }
        }
    }

    // Test hooks: the hit and end plays going on, the orbs going on and fading, their live particles, the newest of
    // each, how many were started, the art.
    public List<ParticlePlayer.Play> getViperPlays() {
        return viperPlays;
    }

    public List<ParticlePlayer.Play> getViperOrbPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (ViperOrb orb : viperOrbs) {
            plays.add(orb.play());
        }
        plays.addAll(viperOrbsFading);
        return plays;
    }

    public int countViperParticles() {
        int count = effects.countParticles(viperPlays) + effects.countParticles(viperOrbsFading);
        for (ViperOrb orb : viperOrbs) {
            count += orb.play().countParticles();
        }
        return count;
    }

    public int countViperOrbs() {
        return viperOrbs.size();
    }

    public ParticlePlayer.Play getLastViperHit() {
        return lastViperHit;
    }

    public ParticlePlayer.Play getLastViperOrb() {
        return lastViperOrb;
    }

    public ParticlePlayer.Play getLastViperOrbEnd() {
        return lastViperOrbEnd;
    }

    public int getViperHitsStarted() {
        return viperHitsStarted;
    }

    public int getViperOrbsStarted() {
        return viperOrbsStarted;
    }

    public int getViperOrbEndsStarted() {
        return viperOrbEndsStarted;
    }

    public ViperStrikeArt getViperArt() {
        return viperArt;
    }
}
