package Exile.effects;

import Exile.combat.PrismaticBurst;
import Exile.combat.SpectralThrow;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The looks of Spectral Throw's flying weapons and impacts, and of the Prismatic Bursts they trigger.
public final class ThrowEffects {
    private final SkillEffects effects;

    ThrowEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Prismatic Burst (PrismaticBurstArt, spec 107): the chosen element's burst at the hit monster's feet, started on
    // the update ZoneScene.triggerPrismaticBurst places it and updated by ZoneScene after the bursts of that update are
    // placed (updateBurstPlays), so the first frame shows its first particles. The plays going on, the newest, how many
    // bursts asked for one and how many plays were started.
    final PrismaticBurstArt burstArt = PrismaticBurstArt.get();
    ParticlePlayer.Play lastBurstPlay;
    int burstMoments;
    int burstPlaysStarted;

    public ParticlePlayer.Play addPrismaticBurst(PrismaticBurst.Element element, double feetX, double feetY) {
        burstMoments++;
        if (!burstArt.plays(element)) {
            return null;
        }
        lastBurstPlay = burstArt.start(element, feetX, feetY, effects.nextPlaySeed());
        effects.burstPlays.add(lastBurstPlay);
        burstPlaysStarted++;
        return lastBurstPlay;
    }

    public void updateBurstPlays() {
        effects.updatePlays(effects.burstPlays);
    }

    // The area is left: its bursts' effects go with it.
    public void clearBurstPlays() {
        effects.burstPlays.clear();
    }

    // Test hooks: the plays going on, their live particles, the newest, the bursts and plays counted, the art.
    public List<ParticlePlayer.Play> getBurstPlays() {
        return effects.burstPlays;
    }

    public int countBurstParticles() {
        return effects.countParticles(effects.burstPlays);
    }

    public ParticlePlayer.Play getLastBurstPlay() {
        return lastBurstPlay;
    }

    public int getBurstMoments() {
        return burstMoments;
    }

    public int getBurstPlaysStarted() {
        return burstPlaysStarted;
    }

    public PrismaticBurstArt getBurstArt() {
        return burstArt;
    }

    // Spectral Throw (SpectralThrowArt, spec 112): one flight play per thrown weapon, started on the update the weapon
    // leaves the hand (ZoneScene.throwWeapons) and moved to its ground point every update, out and back
    // (updateThrowPlays), its particles born at the weapon's height; on the update the weapon vanishes at the player it
    // stops emitting and its particles live out their life (throwFading). An impact play at a monster's feet on each
    // hit that lands (ZoneScene.throwHit). Each weapon's play is its own: the plays share nothing. The plays started
    // and the newest of each, for the scenarios.
    record ThrowPlay(SpectralThrow thrown, ParticlePlayer.Play play) {
    }

    final SpectralThrowArt throwArt = SpectralThrowArt.get();
    final List<ThrowPlay> throwFlights = new ArrayList<>();
    final List<ParticlePlayer.Play> throwFading = new ArrayList<>();
    final List<ParticlePlayer.Play> throwImpacts = new ArrayList<>();
    ParticlePlayer.Play lastThrowFlight;
    ParticlePlayer.Play lastThrowImpact;
    int throwFlightsStarted;
    int throwImpactsStarted;

    public ParticlePlayer.Play addThrowFlight(SpectralThrow thrown) {
        if (!throwArt.plays(SpectralThrowArt.FLIGHT)) {
            return null;
        }
        lastThrowFlight = throwArt.start(SpectralThrowArt.FLIGHT, thrown.getX(), thrown.getY(), thrown.getHeading(),
                effects.nextPlaySeed());
        lastThrowFlight.setLift(thrown.getLift());
        throwFlights.add(new ThrowPlay(thrown, lastThrowFlight));
        throwFlightsStarted++;
        return lastThrowFlight;
    }

    // At the feet of the monster hit, along the way the weapon flies.
    public ParticlePlayer.Play addThrowImpact(double feetX, double feetY, double angle) {
        if (!throwArt.plays(SpectralThrowArt.IMPACT)) {
            return null;
        }
        lastThrowImpact = throwArt.start(SpectralThrowArt.IMPACT, feetX, feetY, angle, effects.nextPlaySeed());
        throwImpacts.add(lastThrowImpact);
        throwImpactsStarted++;
        return lastThrowImpact;
    }

    // After the weapons have flown this update: each flight follows its weapon's ground point; a weapon gone (back at
    // the player, or no longer among `inFlight`: taken away without returning, as on the player's death) stops its
    // play's emitters on this update, and its particles live out their life.
    public void updateThrowPlays(List<SpectralThrow> inFlight) {
        for (int i = throwFlights.size() - 1; i >= 0; i--) {
            ThrowPlay each = throwFlights.get(i);
            each.play().moveTo(each.thrown().getX(), each.thrown().getY());
            if (each.thrown().isOver() || !inFlight.contains(each.thrown())) {
                each.play().stop();
                throwFlights.remove(i);
                throwFading.add(each.play());
                continue;
            }
            each.play().update();
        }
        effects.updatePlays(throwFading);
        effects.updatePlays(throwImpacts);
    }

    // Every weapon in the air vanished at once (the player died): their flights stop emitting now and their particles
    // live out their life where they are.
    public void endThrowFlights() {
        for (ThrowPlay each : throwFlights) {
            each.play().stop();
            throwFading.add(each.play());
        }
        throwFlights.clear();
    }

    // The area is left: the throws' effects go with it.
    public void clearThrowPlays() {
        throwFlights.clear();
        throwFading.clear();
        throwImpacts.clear();
    }

    // Test hooks: the flights of the weapons in the air (in the order thrown), the plays living out their particles,
    // the impacts, the live particles of all, the newest of each, the plays started, the art.
    public List<ParticlePlayer.Play> getThrowFlights() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (ThrowPlay each : throwFlights) {
            plays.add(each.play());
        }
        return plays;
    }

    public List<ParticlePlayer.Play> getThrowFading() {
        return throwFading;
    }

    public List<ParticlePlayer.Play> getThrowImpacts() {
        return throwImpacts;
    }

    public int countThrowParticles() {
        int count = effects.countParticles(throwFading) + effects.countParticles(throwImpacts);
        for (ThrowPlay each : throwFlights) {
            count += each.play().countParticles();
        }
        return count;
    }

    public ParticlePlayer.Play getLastThrowFlight() {
        return lastThrowFlight;
    }

    public ParticlePlayer.Play getLastThrowImpact() {
        return lastThrowImpact;
    }

    public int getThrowFlightsStarted() {
        return throwFlightsStarted;
    }

    public int getThrowImpactsStarted() {
        return throwImpactsStarted;
    }

    public SpectralThrowArt getThrowArt() {
        return throwArt;
    }
}
