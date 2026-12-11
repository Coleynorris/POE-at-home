package Exile.effects;

import Engine.Canvas;

import java.util.ArrayList;
import java.util.List;

// The movement skills' effects: Leap Slam's takeoffs and landings (LeapSlamArt) and Shield Charge's dashes and ends
// (ShieldChargeArt), played from the game's particle files, or the old flash of the slam's radius without them.
// Both are started by Exile.combat.MovementSkills. The plays' seeds come from SkillEffects' nextPlaySeed, in the
// order they start, so a seeded run plays the same; the fallback flash is SkillEffects' (other skills add it too).
public final class MovementEffects {
    private final SkillEffects effects;

    MovementEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Leap Slam's effect (LeapSlamArt): the takeoffs and landings playing, and the newest of each (kept after it
    // ends). Seeded as Molten Strike's plays (nextPlaySeed).
    private final LeapSlamArt leapArt = LeapSlamArt.get();
    private final List<ParticlePlayer.Play> leapPlays = new ArrayList<>();
    private ParticlePlayer.Play lastLeapTakeoff;
    private ParticlePlayer.Play lastLeapLanding;

    // Shield Charge's effect (ShieldChargeArt): the dashes and ends playing, and the newest of each (kept after it
    // ends). Seeded as the others (nextPlaySeed).
    private final ShieldChargeArt chargeArt = ShieldChargeArt.get();
    private final List<ParticlePlayer.Play> chargePlays = new ArrayList<>();
    private ParticlePlayer.Play lastChargeDash;
    private ParticlePlayer.Play lastChargeEnd;
    // The most live particles Shield Charge's plays hold together (spec 091 AC8: under 600). One charge (its dash and
    // its end, under 400 together) is under it and plays every particle the file gives; several charges at once share
    // it, and the particles past it are not born. A cap for drawing speed, not a number of the effect.
    public static final int CHARGE_PARTICLE_BUDGET = 599;
    private final ParticlePlayer.Budget chargeBudget = new ParticlePlayer.Budget(CHARGE_PARTICLE_BUDGET);

    // Leap Slam's takeoff at the player's feet (x, y), the jump going `angle`: the file's takeoff part (LeapSlamArt;
    // for rig.ao the whole effect), or nothing without it. The jump starts in ZoneScene's update, after this
    // update's update(): the takeoff plays its first update here, so the first frame shows its first particles.
    // The play started, for addLeapSlam to end (null when nothing plays).
    public ParticlePlayer.Play addLeapTakeoff(double x, double y, double angle) {
        if (!leapArt.playsTakeoff()) {
            return null;
        }
        lastLeapTakeoff = leapArt.start(LeapSlamArt.TAKEOFF, x, y, angle, effects.nextPlaySeed());
        lastLeapTakeoff.update();
        leapPlays.add(lastLeapTakeoff);
        return lastLeapTakeoff;
    }

    // Leap Slam's landing at (x, y), the jump going `angle`: the file's landing part (LeapSlamArt; for rig.ao the
    // whole effect again), or the old flash of the slam's radius when the file gives the landing nothing or the
    // effect is off. Its first update is played here too. The jump's `takeoff` play (null: none) ends here: its
    // effect is the landing's too, and its dust left at the old feet read as a stain after the slam.
    public void addLeapSlam(double x, double y, double radius, double angle, ParticlePlayer.Play takeoff) {
        if (takeoff != null) {
            leapPlays.remove(takeoff);
        }
        if (!leapArt.playsLanding()) {
            effects.addFlash(x, y, radius, 0, Math.PI);
            return;
        }
        lastLeapLanding = leapArt.start(LeapSlamArt.LANDING, x, y, angle, effects.nextPlaySeed());
        lastLeapLanding.update();
        leapPlays.add(lastLeapLanding);
    }

    // Test hooks: the newest Leap Slam takeoff and landing played (kept after they end), the plays going on and
    // their live particles, where each is drawn now (in birth order, oldest play first), the art.
    public ParticlePlayer.Play getLastLeapTakeoff() {
        return lastLeapTakeoff;
    }

    public ParticlePlayer.Play getLastLeapLanding() {
        return lastLeapLanding;
    }

    public boolean isLeapPlaying(ParticlePlayer.Play play) {
        return leapPlays.contains(play);
    }

    public int countLeapPlays() {
        return leapPlays.size();
    }

    public int countLeapParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : leapPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> leapPositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : leapPlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    public LeapSlamArt getLeapArt() {
        return leapArt;
    }

    // Shield Charge's dash part at the player's feet (x, y), the charge going `angle`, or nothing without it. The
    // charge starts in ZoneScene's update, after this update's update(): the play takes its first update here, so the
    // first frame shows its first particles. The play, for the charge to move (Play.moveTo, each of its updates) and
    // to end (addChargeEnd); null when nothing plays.
    public ParticlePlayer.Play addChargeDash(double x, double y, double angle) {
        if (!chargeArt.playsDash()) {
            return null;
        }
        lastChargeDash = chargeArt.start(ShieldChargeArt.DASH, x, y, angle, effects.nextPlaySeed());
        lastChargeDash.setBudget(chargeBudget);
        lastChargeDash.update();
        chargePlays.add(lastChargeDash);
        return lastChargeDash;
    }

    // The charge is over at (x, y): its `dash` play (null: none) stops emitting, what it kicked up lives out its
    // lifetime. With the slam (`slam`), the file's end part plays there, or the old flash of the slam's radius when
    // the effect is off or the file gives the end nothing; its first update is played here too.
    public void addChargeEnd(double x, double y, double radius, double angle, boolean slam,
                             ParticlePlayer.Play dash) {
        if (dash != null) {
            dash.stop();
        }
        if (!slam) {
            return;
        }
        if (!chargeArt.playsEnd()) {
            effects.addFlash(x, y, radius, 0, Math.PI);
            return;
        }
        lastChargeEnd = chargeArt.start(ShieldChargeArt.END, x, y, angle, effects.nextPlaySeed());
        lastChargeEnd.setBudget(chargeBudget);
        lastChargeEnd.update();
        chargePlays.add(lastChargeEnd);
    }

    // Test hooks: the newest Shield Charge dash and end played (kept after they end), the plays going on and their
    // live particles, where each is drawn now (in birth order, oldest play first), the art.
    public ParticlePlayer.Play getLastChargeDash() {
        return lastChargeDash;
    }

    public ParticlePlayer.Play getLastChargeEnd() {
        return lastChargeEnd;
    }

    public int countChargePlays() {
        return chargePlays.size();
    }

    public int countChargeParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : chargePlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> chargePositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : chargePlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    public ParticlePlayer.Budget getChargeBudget() {
        return chargeBudget;
    }

    public ShieldChargeArt getChargeArt() {
        return chargeArt;
    }

    // One update of the plays going on: Leap Slam's, then Shield Charge's (SkillEffects.update calls it after the
    // Fireball's fading flights, before Shield Crush's plays, the order they had there).
    void update() {
        SkillEffects.updatePlays(leapPlays);
        SkillEffects.updatePlays(chargePlays);
    }

    // The parts facing the camera, over the creatures: Leap Slam's dust cloud and standing (ZLock) pictures, then
    // Shield Charge's dust, flash and sparks.
    void drawAir(Canvas canvas) {
        for (ParticlePlayer.Play play : leapPlays) {
            play.draw(canvas, false);
        }
        for (ParticlePlayer.Play play : chargePlays) {
            play.draw(canvas, false);
        }
    }

    // The flat (XYLock) parts, under the creatures: Leap Slam's rings, shock waves and light, then Shield Charge's.
    void drawGround(Canvas canvas) {
        for (ParticlePlayer.Play play : leapPlays) {
            play.draw(canvas, true);
        }
        for (ParticlePlayer.Play play : chargePlays) {
            play.draw(canvas, true);
        }
    }
}
