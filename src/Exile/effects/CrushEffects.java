package Exile.effects;

import Exile.combat.Damage;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Shield Crush: its waves (which hit as they go out) and their looks.
public final class CrushEffects {
    private final SkillEffects effects;

    CrushEffects(SkillEffects effects) {
        this.effects = effects;
    }

    ParticlePlayer.Play lastCrushSwipe;
    ParticlePlayer.Play lastCrushWave;
    int crushUses;
    int crushSwipesStarted;
    int crushWavesStarted;

    // Shield Crush's waves. Not in the game's tables (reference F7): the spec's guesses. Three
    // waves leave the player one after the other, 0.15 s apart, each a band of the same 100
    // degree arc, reaching 90, 150 and 210 px. Each band starts this far out (0, 60, 120), so
    // waves 1 and 2 overlap from 60 to 90 px and waves 2 and 3 from 120 to 150 px: a monster
    // there is hit twice, as the gem's text says. The level's extra radius lengthens each
    // reach by units x Player.PIXELS_PER_UNIT; a bigger area scales both edges by its root.
    public static final double[] WAVE_REACH = {90, 150, 210};
    public static final double[] WAVE_INNER = {0, 60, 120};
    public static final int WAVE_GAP_UPDATES = 9;

    // Shield Crush: three waves from (x, y) toward `angle`. The first hits at once (in this
    // update, through updateWaves), the others WAVE_GAP_UPDATES apart. The swipe's effect starts
    // here, at (x, y) facing `angle`; the use is released in ZoneScene.updateAttack, before this
    // update's update(), which plays its first update.
    public List<SkillEffects.Wave> sendWaves(double x, double y, double angle, SkillStats stats) {
        crushUses++;
        if (effects.crushArt.playsSwipe()) {
            lastCrushSwipe = effects.crushArt.start(ShieldCrushArt.SWIPE, x, y, angle, effects.nextPlaySeed());
            effects.crushPlays.add(lastCrushSwipe);
            crushSwipesStarted++;
        }
        List<SkillEffects.Wave> sent = new ArrayList<>();
        double scale = Math.sqrt(stats.areaMultiplier);
        double extra = stats.extraRadiusUnits * Player.PIXELS_PER_UNIT;
        for (int i = 0; i < WAVE_REACH.length; i++) {
            sent.add(new SkillEffects.Wave(i + 1, x, y, angle, WAVE_INNER[i] * scale, (WAVE_REACH[i] + extra) * scale,
                    i * WAVE_GAP_UPDATES, stats));
        }
        effects.waves.addAll(sent);
        return sent;
    }

    // A wave whose time has come hurts each living monster in its band once (through
    // hitMonster, which rolls the hit chance and says whether it hit). Waves never hurt the
    // player. On the update it hits, the wave's effect starts where the skill was used, facing
    // its angle (this runs after update(): the play takes its first update here, so the frame
    // shows its first update); the wave leaves the list as it hits, its play stays in crushPlays.
    public void updateWaves(List<Monster> monsters, SkillEffects.SkillHit hitMonster) {
        for (int i = effects.waves.size() - 1; i >= 0; i--) {
            SkillEffects.Wave wave = effects.waves.get(i);
            if (wave.delay > 0) {
                wave.delay--;
                continue;
            }
            if (wave.delay == 0) {
                wave.delay = -1;
                for (Monster monster : monsters) {
                    if (monster.isDead() || !wave.covers(monster.getFeetX(), monster.getFeetY())) {
                        continue;
                    }
                    Damage hit = wave.stats.rollHit(effects.random);
                    if (hitMonster.hit(monster, hit, wave.stats)) {
                        wave.hurt.add(monster);
                        wave.hits.add(hit);
                    }
                }
                if (effects.crushArt.playsWave()) {
                    wave.play = effects.crushArt.start(ShieldCrushArt.WAVE, wave.x, wave.y, wave.angle, effects.nextPlaySeed());
                    // The wave's rig laid out to its band: the rig's reach at the wave's.
                    wave.play.setPathScale(effects.crushArt.pathScale(wave.reach));
                    wave.play.update();
                    effects.crushPlays.add(wave.play);
                    lastCrushWave = wave.play;
                    crushWavesStarted++;
                }
                // Its gameplay is done: it leaves the list (its effect plays on in crushPlays).
                effects.waves.remove(i);
            }
        }
    }

    // Test hooks for Shield Crush's effect: uses (sendWaves calls), swipe and wave plays started, the newest of
    // each (kept after it ends), the plays going on and their live particles, where each is drawn now (in birth
    // order, oldest play first), the plays themselves, the art.
    public int countCrushUses() {
        return crushUses;
    }

    public int countCrushSwipesStarted() {
        return crushSwipesStarted;
    }

    public int countCrushWavesStarted() {
        return crushWavesStarted;
    }

    public ParticlePlayer.Play getLastCrushSwipe() {
        return lastCrushSwipe;
    }

    public ParticlePlayer.Play getLastCrushWave() {
        return lastCrushWave;
    }

    public int countCrushPlays() {
        return effects.crushPlays.size();
    }

    public int countCrushParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : effects.crushPlays) {
            count += play.countParticles();
        }
        return count;
    }

    public List<double[]> crushPositions() {
        List<double[]> at = new ArrayList<>();
        for (ParticlePlayer.Play play : effects.crushPlays) {
            at.addAll(play.positions());
        }
        return at;
    }

    public List<ParticlePlayer.Play> getCrushPlays() {
        return effects.crushPlays;
    }

    public ShieldCrushArt getCrushArt() {
        return effects.crushArt;
    }
}
