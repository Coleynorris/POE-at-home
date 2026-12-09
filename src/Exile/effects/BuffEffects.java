package Exile.effects;

import Exile.combat.Buff;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.actors.Player;
import Engine.Canvas;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// The looks of the player's buffs and auras: Steelskin, Fortify, Arcane Surge, Vitality.
public final class BuffEffects {
    private final SkillEffects effects;

    BuffEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // The buffs' looks on the player (BuffArt, spec 093): Steelskin's guard and Fortify. A buff play starts on the
    // update its buff is gained and follows the player's feet; on the update the buff ends its emitters stop and
    // its particles live their life out. One play per buff up: a Fortify renewed while up keeps its play, a new
    // guard (Steelskin used again after its cooldown) is a new play. Fortify's hit flash plays at the player's
    // feet on the update a hit is taken while Fortified. Seeded as the others (nextPlaySeed).
    final BuffArt steelskinArt = BuffArt.get(BuffArt.STEELSKIN);
    final BuffArt fortifyArt = BuffArt.get(BuffArt.FORTIFY);
    final List<ParticlePlayer.Play> guardPlays = new ArrayList<>();
    final List<ParticlePlayer.Play> fortifyPlays = new ArrayList<>();
    final List<ParticlePlayer.Play> fortifyHitPlays = new ArrayList<>();
    // The buff each play shows (the guard's own Buff), and whether Fortify was up, as seen last update.
    Buff guardSeen;
    boolean fortifiedSeen;
    int fortifiedHitsSeen = -1;
    ParticlePlayer.Play lastGuardPlay;
    ParticlePlayer.Play lastFortifyPlay;
    ParticlePlayer.Play lastFortifyHit;
    int guardPlaysStarted;
    int fortifyPlaysStarted;
    // Arcane Surge Support's buff (spec 110), played as Steelskin's guard is: a play from the update the buff is
    // gained, following the feet, stopped on the update it ends (or the player dies). A renewal keeps the same Buff
    // (Player.startArcaneSurge), so it keeps its play.
    final BuffArt arcaneSurgeArt = BuffArt.get(BuffArt.ARCANE_SURGE);
    final List<ParticlePlayer.Play> arcaneSurgePlays = new ArrayList<>();
    Buff arcaneSurgeSeen;
    ParticlePlayer.Play lastArcaneSurgePlay;
    int arcaneSurgePlaysStarted;

    // Vitality's aura on the player (BuffArt VITALITY, spec 094): its plays (one per lasting part) start on the
    // update the aura goes on and follow the player's feet while it is on; on the update it goes off (used again,
    // death, its gem taken out: whatever ends it) they stop and their particles live their life out. Keyed by the
    // aura's gem, so a level change that remakes its buff keeps the same plays. A new zone's effects start them on
    // their first update when the aura is already on (it stays on through a zone change, spec 059).
    final BuffArt vitalityArt = BuffArt.get(BuffArt.VITALITY);
    final List<ParticlePlayer.Play> auraPlays = new ArrayList<>();
    // Every list of buff plays, in the order they are drawn (made once: nothing made per frame).
    final List<List<ParticlePlayer.Play>> allBuffPlays = List.of(guardPlays, fortifyPlays, arcaneSurgePlays,
            auraPlays, fortifyHitPlays);
    boolean auraSeenOnce;
    int auraPlaysStarted;

    // Once an update, after the player and the monsters (ZoneScene.update): a buff gained this update starts its
    // play, one that ended stops it, a hit taken while Fortified starts the hit flash; then every buff play takes
    // its update (a new one its first, so the next frame shows its first particles). The look only: it reads the
    // player and changes nothing of it.
    public void updateBuffEffects(Player player) {
        double x = player.getFeetX();
        double y = player.getFeetY();
        // Steelskin: a guard is its own Buff, so a new guard is a new play.
        Buff guard = player.getGuardBuff();
        if (guard != null && !player.getBuffs().contains(guard)) {
            guard = null;
        }
        if (guard != guardSeen) {
            if (effects.guardPlay != null) {
                effects.guardPlay.stop();
                effects.guardPlay = null;
            }
            if (guard != null && steelskinArt.plays()) {
                effects.guardPlay = steelskinArt.startBuff(x, y, effects.nextPlaySeed(), guard.getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                guardPlays.add(effects.guardPlay);
                lastGuardPlay = effects.guardPlay;
                guardPlaysStarted++;
            }
            guardSeen = guard;
        }
        // Fortify: a renewal replaces the buff while it is up (spec 054), so only being up or not counts.
        boolean fortified = player.isFortified();
        if (fortified != fortifiedSeen) {
            if (effects.fortifyPlay != null) {
                effects.fortifyPlay.stop();
                effects.fortifyPlay = null;
            }
            if (fortified && fortifyArt.plays()) {
                effects.fortifyPlay = fortifyArt.startBuff(x, y, effects.nextPlaySeed(),
                        player.getFortifyBuff().getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                fortifyPlays.add(effects.fortifyPlay);
                lastFortifyPlay = effects.fortifyPlay;
                fortifyPlaysStarted++;
            }
            fortifiedSeen = fortified;
        }
        // Arcane Surge: a renewal keeps its Buff, so only a buff gained anew (or gone) changes the play.
        Buff surge = player.getArcaneSurgeBuff();
        if (surge != arcaneSurgeSeen) {
            if (effects.arcaneSurgePlay != null) {
                effects.arcaneSurgePlay.stop();
                effects.arcaneSurgePlay = null;
            }
            if (surge != null && arcaneSurgeArt.plays()) {
                effects.arcaneSurgePlay = arcaneSurgeArt.startBuff(x, y, effects.nextPlaySeed(),
                        surge.getUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                arcaneSurgePlays.add(effects.arcaneSurgePlay);
                lastArcaneSurgePlay = effects.arcaneSurgePlay;
                arcaneSurgePlaysStarted++;
            }
            arcaneSurgeSeen = surge;
        }
        // The hits taken while Fortified since last update (counted from the first look, not from the game's start).
        int hits = player.getFortifiedHits();
        if (fortifiedHitsSeen >= 0 && fortifyArt.playsHit()) {
            for (int i = fortifiedHitsSeen; i < hits; i++) {
                lastFortifyHit = fortifyArt.startHit(x, y, effects.nextPlaySeed());
                fortifyHitPlays.add(lastFortifyHit);
            }
        }
        fortifiedHitsSeen = hits;
        if (effects.guardPlay != null) {
            effects.guardPlay.moveTo(x, y);
        }
        if (effects.fortifyPlay != null) {
            effects.fortifyPlay.moveTo(x, y);
        }
        if (effects.arcaneSurgePlay != null) {
            effects.arcaneSurgePlay.moveTo(x, y);
        }
        for (ParticlePlayer.Play play : fortifyHitPlays) {
            play.moveTo(x, y);
        }
        updateAuraEffects(player, x, y);
        updateBuffPlays(guardPlays);
        updateBuffPlays(fortifyPlays);
        updateBuffPlays(arcaneSurgePlays);
        updateBuffPlays(auraPlays);
        effects.updatePlays(fortifyHitPlays);
    }

    // Vitality: an aura gone off stops its plays, one gone on starts them; then they move to the feet.
    void updateAuraEffects(Player player, double x, double y) {
        for (Item gem : new ArrayList<>(effects.auraOn.keySet())) {
            if (!player.isAuraOn(gem)) {
                for (ParticlePlayer.Play play : effects.auraOn.remove(gem)) {
                    play.stop();
                }
                System.out.println("Aura effect: " + gem.getBase().getGem().getDisplayName()
                        + " stopped (the aura went off), live plays " + countLiveAuraPlays());
            }
        }
        for (Item gem : player.getAurasOn()) {
            if (effects.auraOn.containsKey(gem) || gem.getBase().getGem() != GemType.VITALITY || !vitalityArt.plays()) {
                continue;
            }
            List<ParticlePlayer.Play> plays = vitalityArt.startAura(x, y, effects.nextPlaySeed());
            effects.auraOn.put(gem, plays);
            auraPlays.addAll(plays);
            auraPlaysStarted++;
            System.out.println("Aura effect: " + gem.getBase().getGem().getDisplayName() + " started ("
                    + (auraSeenOnce ? "the aura went on" : "the aura was already on at this zone's first update")
                    + "), live plays " + countLiveAuraPlays());
        }
        auraSeenOnce = true;
        for (List<ParticlePlayer.Play> plays : effects.auraOn.values()) {
            for (ParticlePlayer.Play play : plays) {
                play.moveTo(x, y);
            }
        }
    }

    public BuffArt vitalityArt() {
        return vitalityArt;
    }

    // Test hooks: the auras whose effect plays now (one per aura on), the plays started, the frames drawGround drew
    // the aura's models in.
    public int countLiveAuraPlays() {
        return effects.auraOn.size();
    }

    public int countAuraPlaysStarted() {
        return auraPlaysStarted;
    }

    public int getAuraModelDraws() {
        return effects.auraModelDraws;
    }

    public int countAuraParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : auraPlays) {
            count += play.countParticles();
        }
        return count;
    }

    // The plays of the aura on (empty while off), and all aura plays still going (also those finishing).
    public List<ParticlePlayer.Play> getLiveAuraPlays() {
        List<ParticlePlayer.Play> live = new ArrayList<>();
        for (List<ParticlePlayer.Play> plays : effects.auraOn.values()) {
            live.addAll(plays);
        }
        return live;
    }

    public List<ParticlePlayer.Play> getAuraPlays() {
        return auraPlays;
    }

    // A buff play stays while its buff is up (not stopped), even with nothing alive (an emitter played once at the
    // start, or none drawable); once stopped, until its last particle is gone.
    static void updateBuffPlays(List<ParticlePlayer.Play> plays) {
        for (int i = plays.size() - 1; i >= 0; i--) {
            ParticlePlayer.Play play = plays.get(i);
            play.update();
            if (play.isStopped() && play.isOver()) {
                plays.remove(i);
            }
        }
    }

    public BuffArt steelskinArt() {
        return steelskinArt;
    }

    public BuffArt fortifyArt() {
        return fortifyArt;
    }

    // Test hooks: the newest play of each (kept after it ends); the buff plays whose buff is up now; all the plays
    // going on (also those finishing); the plays started; live particles; where each is drawn now.
    public ParticlePlayer.Play getLastGuardPlay() {
        return lastGuardPlay;
    }

    public ParticlePlayer.Play getLastFortifyPlay() {
        return lastFortifyPlay;
    }

    public ParticlePlayer.Play getLastFortifyHit() {
        return lastFortifyHit;
    }

    public int countLiveBuffPlays(String skill) {
        int count = 0;
        for (ParticlePlayer.Play play : skill.equals(BuffArt.STEELSKIN) ? guardPlays : fortifyPlays) {
            count += play.isStopped() ? 0 : 1;
        }
        return count;
    }

    public int countBuffPlays() {
        int count = 0;
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            count += plays.size();
        }
        return count;
    }

    public int countBuffPlaysStarted(String skill) {
        return skill.equals(BuffArt.STEELSKIN) ? guardPlaysStarted : fortifyPlaysStarted;
    }

    public BuffArt arcaneSurgeArt() {
        return arcaneSurgeArt;
    }

    // Test hooks for Arcane Surge (spec 110): its newest play (kept after it ends), the plays started, its plays
    // still going (also one finishing), the plays whose buff is up now, its live particles.
    public ParticlePlayer.Play getLastArcaneSurgePlay() {
        return lastArcaneSurgePlay;
    }

    public int countArcaneSurgePlaysStarted() {
        return arcaneSurgePlaysStarted;
    }

    // Frames drawGround drew the rune circle in (the real draw path), and whether it is drawn now (the buff up).
    public int countArcaneSurgeModelDraws() {
        return effects.arcaneSurgeModelDraws;
    }

    public boolean drawsArcaneSurgeModel() {
        return effects.arcaneSurgePlay != null && !arcaneSurgeArt.getRigModels().isEmpty();
    }

    public List<ParticlePlayer.Play> getArcaneSurgePlays() {
        return arcaneSurgePlays;
    }

    public int countLiveArcaneSurgePlays() {
        int count = 0;
        for (ParticlePlayer.Play play : arcaneSurgePlays) {
            count += play.isStopped() ? 0 : 1;
        }
        return count;
    }

    public int countArcaneSurgeParticles() {
        int count = 0;
        for (ParticlePlayer.Play play : arcaneSurgePlays) {
            count += play.countParticles();
        }
        return count;
    }

    // Test hook: how many frames drawGround has drawn Fortify's model in (the real draw path, not a test probe).
    int fortifyModelDraws;

    public int getFortifyModelDraws() {
        return fortifyModelDraws;
    }

    public int countBuffParticles() {
        int count = 0;
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                count += play.countParticles();
            }
        }
        return count;
    }

    public List<double[]> buffPositions() {
        List<double[]> at = new ArrayList<>();
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                at.addAll(play.positions());
            }
        }
        return at;
    }

    void drawBuffPlays(Canvas canvas, boolean onGround) {
        for (List<ParticlePlayer.Play> plays : allBuffPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, onGround);
            }
        }
    }
}
