package Exile.effects;

import Exile.actors.Monster;
import Engine.Canvas;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The looks of the ailments on monsters (bleeding, poisoned, ignited): starting one, following its
// monster, stopping it, and drawing them.
public final class AilmentLooks {
    private final SkillEffects effects;

    AilmentLooks(SkillEffects effects) {
        this.effects = effects;
    }

    final AilmentArt ailmentArt = AilmentArt.get();
    final List<SkillEffects.AilmentLook> ailmentLooks = new ArrayList<>();
    SkillEffects.AilmentLook lastBleedLook;
    SkillEffects.AilmentLook lastPoisonLook;
    SkillEffects.AilmentLook lastIgniteLook;
    int bleedLooksStarted;
    int poisonLooksStarted;
    int igniteLooksStarted;
    int bleedSwitches;
    int bleedsReplaced;
    int poisonStacksJoined;
    int ignitesReplaced;

    // Starts the looks a monster's ailments lack (each given its first update). Called by updateAilments for every
    // monster of the zone; a scenario hitting between the zone's updates calls it after its hit.
    public void startAilments(Monster monster) {
        if (monster.isBleeding() && findLook(monster, SkillEffects.BLEED_LOOK) == null) {
            int posture = monster.isMovingNow() ? AilmentArt.BLEED_WALKING : AilmentArt.BLEED_STANDING;
            if (ailmentArt.plays(posture)) {
                SkillEffects.AilmentLook look = new SkillEffects.AilmentLook(monster, SkillEffects.BLEED_LOOK);
                look.seen = monster.getBleedsTaken();
                startPosture(look, posture);
                updateLook(look);
                ailmentLooks.add(look);
                lastBleedLook = look;
                bleedLooksStarted++;
            }
        }
        if (monster.isPoisoned() && findLook(monster, SkillEffects.POISON_LOOK) == null && ailmentArt.plays(AilmentArt.POISON)) {
            SkillEffects.AilmentLook look = new SkillEffects.AilmentLook(monster, SkillEffects.POISON_LOOK);
            look.seen = monster.getPoisonStacksAdded();
            startPosture(look, AilmentArt.POISON);
            updateLook(look);
            ailmentLooks.add(look);
            lastPoisonLook = look;
            poisonLooksStarted++;
        }
        if (monster.isIgnited() && findLook(monster, SkillEffects.IGNITE_LOOK) == null && ailmentArt.plays(AilmentArt.IGNITE)) {
            SkillEffects.AilmentLook look = new SkillEffects.AilmentLook(monster, SkillEffects.IGNITE_LOOK);
            look.seen = monster.getIgnitesTaken();
            startPosture(look, AilmentArt.IGNITE);
            updateLook(look);
            ailmentLooks.add(look);
            lastIgniteLook = look;
            igniteLooksStarted++;
        }
    }

    // Each look follows its monster's feet; a bleed's posture follows its moving; on the update the ailment is gone the
    // look stops emitting. Called by ZoneScene once an update after the ailments have ticked (updateBleeding), with the
    // zone's monsters.
    public void updateAilments(List<Monster> inZone) {
        effects.updatePlays(effects.ailmentFading);
        for (int i = ailmentLooks.size() - 1; i >= 0; i--) {
            SkillEffects.AilmentLook look = ailmentLooks.get(i);
            Monster monster = look.monster;
            boolean ails = look.ailment == SkillEffects.POISON_LOOK ? monster.isPoisoned()
                    : look.ailment == SkillEffects.IGNITE_LOOK ? monster.isIgnited() : monster.isBleeding();
            boolean lasts = ails && inZone.contains(monster) && ailmentArt.plays(look.posture);
            if (!lasts) {
                stopLook(look);
                ailmentLooks.remove(i);
                continue;
            }
            if (look.ailment == SkillEffects.POISON_LOOK) {
                poisonStacksJoined += monster.getPoisonStacksAdded() - look.seen;
                look.seen = monster.getPoisonStacksAdded();
            } else if (look.ailment == SkillEffects.IGNITE_LOOK) {
                // A stronger ignite took the burning one's place: the same play goes on.
                ignitesReplaced += monster.getIgnitesTaken() - look.seen;
                look.seen = monster.getIgnitesTaken();
            } else {
                int posture = monster.isMovingNow() ? AilmentArt.BLEED_WALKING : AilmentArt.BLEED_STANDING;
                if (monster.getBleedsTaken() != look.seen) {
                    bleedsReplaced++;
                    look.seen = monster.getBleedsTaken();
                    stopLook(look);
                    startPosture(look, posture);
                } else if (posture != look.posture && ailmentArt.plays(posture)) {
                    bleedSwitches++;
                    stopLook(look);
                    startPosture(look, posture);
                }
            }
            // A one-shot part is played again once its round is over.
            if (look.round != null && look.round.getAge() >= ailmentArt.getRoundUpdates(look.posture)) {
                look.round.stop();
                effects.ailmentFading.add(look.round);
                look.round = ailmentArt.startRound(look.posture, monster.getFeetX(), monster.getFeetY(), effects.nextPlaySeed());
            }
            updateLook(look);
        }
        for (int i = 0; i < inZone.size(); i++) {
            startAilments(inZone.get(i));
        }
    }

    SkillEffects.AilmentLook findLook(Monster monster, int ailment) {
        for (SkillEffects.AilmentLook look : ailmentLooks) {
            if (look.monster == monster && look.ailment == ailment) {
                return look;
            }
        }
        return null;
    }

    void startPosture(SkillEffects.AilmentLook look, int posture) {
        Monster monster = look.monster;
        look.posture = posture;
        look.steady = ailmentArt.startSteady(posture, monster.getFeetX(), monster.getFeetY(), effects.nextPlaySeed());
        look.round = ailmentArt.startRound(posture, monster.getFeetX(), monster.getFeetY(), effects.nextPlaySeed());
    }

    static void updateLook(SkillEffects.AilmentLook look) {
        updateAt(look.steady, look.monster);
        updateAt(look.round, look.monster);
    }

    static void updateAt(ParticlePlayer.Play play, Monster monster) {
        if (play != null) {
            play.moveTo(monster.getFeetX(), monster.getFeetY());
            play.update();
        }
    }

    // The look's plays stop emitting (on this update) and live out their particles.
    void stopLook(SkillEffects.AilmentLook look) {
        if (look.steady != null) {
            look.steady.stop();
            look.steady.update();
            effects.ailmentFading.add(look.steady);
        }
        if (look.round != null) {
            look.round.stop();
            look.round.update();
            effects.ailmentFading.add(look.round);
        }
        look.steady = null;
        look.round = null;
    }

    // The area is left: its monsters' ailments go with it.
    public void clearAilments() {
        ailmentLooks.clear();
        effects.ailmentFading.clear();
    }

    // All the looks in one batch of the canvas (the same pictures in the same order): the screen's rows are shared out
    // to the cores once for the layer, not twice per play (spec 111 AC9: ten ignited monsters at once).
    void drawAilments(Canvas canvas, boolean onGround) {
        canvas.beginBlended();
        try {
            for (SkillEffects.AilmentLook look : ailmentLooks) {
                if (look.steady != null) {
                    look.steady.draw(canvas, onGround);
                }
                if (look.round != null) {
                    look.round.draw(canvas, onGround);
                }
            }
        } finally {
            canvas.endBlended();
        }
    }

    // Test hooks: the looks following a monster, every play (following and fading), their live particles, the newest
    // looks, the counts, the art.
    public List<SkillEffects.AilmentLook> getAilmentLooks() {
        return ailmentLooks;
    }

    public List<ParticlePlayer.Play> getAilmentPlays() {
        List<ParticlePlayer.Play> plays = new ArrayList<>();
        for (SkillEffects.AilmentLook look : ailmentLooks) {
            if (look.steady != null) {
                plays.add(look.steady);
            }
            if (look.round != null) {
                plays.add(look.round);
            }
        }
        plays.addAll(effects.ailmentFading);
        return plays;
    }

    public int countAilmentParticles() {
        return effects.countParticles(getAilmentPlays());
    }

    public SkillEffects.AilmentLook getLastBleedLook() {
        return lastBleedLook;
    }

    public SkillEffects.AilmentLook getLastPoisonLook() {
        return lastPoisonLook;
    }

    public SkillEffects.AilmentLook getLastIgniteLook() {
        return lastIgniteLook;
    }

    public int getIgniteLooksStarted() {
        return igniteLooksStarted;
    }

    public int getIgnitesReplaced() {
        return ignitesReplaced;
    }

    // The live particles of the ignite's looks only (following and fading), for its own counts.
    public int countIgniteParticles() {
        int count = 0;
        for (SkillEffects.AilmentLook look : ailmentLooks) {
            if (look.ailment == SkillEffects.IGNITE_LOOK) {
                count += look.steady == null ? 0 : look.steady.countParticles();
                count += look.round == null ? 0 : look.round.countParticles();
            }
        }
        for (ParticlePlayer.Play play : effects.ailmentFading) {
            ParticlePlayer.Phase part = play.getPhase();
            boolean ignite = part == ailmentArt.getSteady(AilmentArt.IGNITE) || part == ailmentArt.getRounds(AilmentArt.IGNITE);
            count += ignite ? play.countParticles() : 0;
        }
        return count;
    }

    public int getBleedLooksStarted() {
        return bleedLooksStarted;
    }

    public int getPoisonLooksStarted() {
        return poisonLooksStarted;
    }

    public int getBleedSwitches() {
        return bleedSwitches;
    }

    public int getBleedsReplaced() {
        return bleedsReplaced;
    }

    public int getPoisonStacksJoined() {
        return poisonStacksJoined;
    }

    public AilmentArt getAilmentArt() {
        return ailmentArt;
    }
}
