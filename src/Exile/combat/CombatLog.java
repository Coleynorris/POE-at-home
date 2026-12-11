package Exile.combat;

import Exile.items.Item;
import Exile.actors.Player;
import Exile.effects.MoltenEffects;
import Exile.effects.SkillEffects;
import java.util.List;

// What happened in the player's fights: the counters and the last results that the combat code
// writes as it goes, and that the capture scenarios (and a few effects) read. Nothing here changes
// how a fight goes.
public final class CombatLog {

    // The items the last kill dropped, for capture scenarios.
    List<Item> lastDrops = List.of();
    // Plain swings started (Space, a click on a monster, Shift + click), for capture scenarios.
    int swingCount;
    // Their blows that came down (at HIT_MOMENT of the swing), for capture scenarios.
    int plainBlows;
    // Skill and attack uses refused because the zone is a town, for capture scenarios.
    int refusedInTown;
    // Updates in which a skill key was pressed for a switched-off gem (capture scenarios), and
    // whether the last such press was already logged.
    int refusedDisabled;
    // Burning Arrow (spec 100): arrows launched, and arrow hits rolled against a monster's evasion that hit or
    // missed (a missed arrow flies on), since the zone was made.
    int arrowsLaunched;
    int arrowHits;
    int arrowMisses;
    // Updates in which a skill key was pressed while its cooldown ran, whether the last press was
    // already logged, and the instant skills used (capture scenarios).
    int refusedOnCooldown;
    int usedInstant;
    final List<Integer> lastUseStrikeUpdates = new java.util.ArrayList<>();
    int strikeRolls;
    // Test hooks (see getHitsLanded, forceCriticalStrikes).
    int hitsLanded;
    int attacksMissed;
    boolean lastStrikeLanded;
    boolean lastUseFortified;
    Totem lastTotem;
    int totemsPlaced;
    boolean lastTotemRefused;
    // Warcries: what the last one did at the end of its cast (a test hook), how many ended, and the old
    // ring's colours (warm for Enduring Cry, red for Intimidating Cry: a guess), drawn only when the game's
    // cast effect (WarcryArt) is switched off.
    Player.WarcryUse lastWarcry;
    int warcriesCast;
    int chargesRefusedShort;
    int leapsRefused;
    List<MoltenEffects.MagmaBall> lastMagmaBalls = List.of();
    List<SkillEffects.Wave> lastWaves = List.of();
    boolean lastUseNeededShield;
    boolean lastUseRefusedWeapon;
    // Ground Slam's last use: each monster in its wedge, how far it stood, the hit before and
    // after the close-target multiplier (null: the attack missed). Test hook.
    List<PlayerCombat.Slammed> lastSlammed = List.of();
    boolean lastHitBled;
    boolean lastHitPoisoned;
    boolean lastHitIgnited;
    boolean lastIgniteTook;
    java.util.List<PlayerCombat.Struck> lastStruck = List.of();
    int armamentsMade;
    int peakArmaments;
    int armamentAttacks;
    int armamentMisses;
    Damage lastArmamentHit;
    // Hallow Support: the extra fire the last hit gained by using up a Hallowing Flame (0: none), the flames
    // inflicted and used up since the zone began, and the most monsters carrying one at once.
    double lastHallowExtraFire;
    int flamesInflicted;
    int flamesConsumed;
    int peakFlamed;
    int throwsMade;
    int peakThrown;
    final java.util.List<PlayerCombat.ThrowHit> throwHits = new java.util.ArrayList<>();
    final java.util.List<int[]> throwsReturned = new java.util.ArrayList<>();
    int burstsTriggered;
    int burstsOnCooldown;
    int peakBurstPlays;
    PlayerCombat.Burst lastBurst;
    // Melee Splash: the monsters the last strike use splashed (test hook), and Lifetap: the uses
    // refused because the life was not above the cost, with the line that says why.
    java.util.List<PlayerCombat.Splashed> lastSplashed = List.of();
    int refusedNoLife;
    int auraRefusedNoMana;
    int auraSwitches;

    // Test hooks: the update of each strike of the last strike use with more than one hit (Double Strike), the
    // strikes' hit rolls (a monster in reach, landed or missed) since the scene began, and the gap between two
    // strikes in updates.
    public List<Integer> getLastUseStrikeUpdates() {
        return lastUseStrikeUpdates;
    }

    public int getStrikeRolls() {
        return strikeRolls;
    }

    // Test hooks: what the last warcry did at the end of its cast (null before the first), and how
    // many warcry casts have ended.
    public Player.WarcryUse getLastWarcry() {
        return lastWarcry;
    }

    public int getWarcriesCast() {
        return warcriesCast;
    }

    // Test hooks: the last totem put down, how many were, and whether the last totem use was
    // refused for its spot.
    public Totem getLastTotem() {
        return lastTotem;
    }

    public int getTotemsPlaced() {
        return totemsPlaced;
    }

    public boolean wasLastTotemRefused() {
        return lastTotemRefused;
    }

    // Plain swings started since the zone was made (capture scenarios count them).
    public int getSwingCount() {
        return swingCount;
    }

    // Blows of plain swings that came down (hit or miss) since the zone was made.
    public int getPlainBlowCount() {
        return plainBlows;
    }

    // Updates in which a skill or attack was asked for in a town and refused (capture scenarios).
    public int getRefusedInTown() {
        return refusedInTown;
    }

    // Updates in which a skill key was pressed but its gem is switched off (requirements).
    public int getRefusedDisabled() {
        return refusedDisabled;
    }

    // Test hooks: Burning Arrow's arrows launched, and the arrow hit rolls that hit and missed.
    public int getArrowsLaunched() {
        return arrowsLaunched;
    }

    public int getArrowHits() {
        return arrowHits;
    }

    public int getArrowMisses() {
        return arrowMisses;
    }

    // Updates in which a skill key was pressed while that skill's cooldown ran, and the instant
    // skills used (capture scenarios).
    public int getRefusedOnCooldown() {
        return refusedOnCooldown;
    }

    public int getUsedInstant() {
        return usedInstant;
    }

    // Aura switches made from the skill bar, and the ones refused for want of mana (capture scenarios).
    public int getAuraSwitches() {
        return auraSwitches;
    }

    public int getAuraRefusedNoMana() {
        return auraRefusedNoMana;
    }

    public int getChargesRefusedShort() {
        return chargesRefusedShort;
    }

    public int getLeapsRefused() {
        return leapsRefused;
    }

    // Test hook: whether the last strike use Fortified the player.
    public boolean didLastUseFortify() {
        return lastUseFortified;
    }

    // Test hook: the monsters the last strike use splashed (Melee Splash), in order.
    public java.util.List<PlayerCombat.Splashed> getLastSplashed() {
        return lastSplashed;
    }

    // Test hook: the skill uses refused because the life was not above a Lifetap skill's cost.
    public int getRefusedNoLife() {
        return refusedNoLife;
    }

    public int getPeakArmaments() {
        return peakArmaments;
    }

    public int getArmamentsMade() {
        return armamentsMade;
    }

    public int getArmamentAttacks() {
        return armamentAttacks;
    }

    public int getArmamentMisses() {
        return armamentMisses;
    }

    public Damage getLastArmamentHit() {
        return lastArmamentHit;
    }

    // Test hooks for Hallow Support: the extra fire the last hit gained from a flame (0: none), the flames inflicted
    // and used up since the zone began, and the most monsters carrying one at once.
    public double getLastHallowExtraFire() {
        return lastHallowExtraFire;
    }

    public int getFlamesInflicted() {
        return flamesInflicted;
    }

    public int getFlamesConsumed() {
        return flamesConsumed;
    }

    public int getPeakFlamed() {
        return peakFlamed;
    }

    public int getThrowsMade() {
        return throwsMade;
    }

    public int getPeakThrown() {
        return peakThrown;
    }

    public List<PlayerCombat.ThrowHit> getThrowHits() {
        return List.copyOf(throwHits);
    }

    public List<int[]> getThrowsReturned() {
        return List.copyOf(throwsReturned);
    }

    // Test hooks for Prismatic Burst: the bursts triggered and held back by the cooldown, the most burst plays at once
    // and those going on now, the last burst, when it was (zone ms), its cooldown made ready (a test's next burst), and
    // a forced element (null: chosen by the attributes).
    public int getBurstsTriggered() {
        return burstsTriggered;
    }

    public int getBurstsOnCooldown() {
        return burstsOnCooldown;
    }

    public int getPeakBurstPlays() {
        return peakBurstPlays;
    }

    public PlayerCombat.Burst getLastBurst() {
        return lastBurst;
    }

    public boolean didLastHitPoison() {
        return lastHitPoisoned;
    }

    public boolean didLastHitIgnite() {
        return lastHitIgnited;
    }

    public boolean didLastIgniteTake() {
        return lastIgniteTook;
    }

    // Test hook: the monsters the last strike use struck (the main target first, then
    // Ancestral Call's extra ones; a missed extra strike has no hit).
    public java.util.List<PlayerCombat.Struck> getLastStruck() {
        return lastStruck;
    }

    // Test hooks: the player's hits that landed on a living monster and the player's attack rolls
    // that missed, since the zone was made; and every hit from now on made a critical strike
    // (true) or not (false). The game has no critical strikes yet (GemType), so only a forced one
    // plays the critical impact.
    public int getHitsLanded() {
        return hitsLanded;
    }

    public int getAttacksMissed() {
        return attacksMissed;
    }

    // Test hooks: whether the last skill use's strike hit a monster, and Molten Strike's last
    // thrown balls (where each landed, the monsters it hurt and each hit).
    public boolean didLastStrikeLand() {
        return lastStrikeLanded;
    }

    public List<MoltenEffects.MagmaBall> getLastMagmaBalls() {
        return lastMagmaBalls;
    }

    // Test hooks: Shield Crush's last waves (reach, the monsters each hurt and each hit), the
    // waves still going out or drawn, and whether a use was refused for want of a shield
    // since the flag was last cleared.
    public List<SkillEffects.Wave> getLastWaves() {
        return lastWaves;
    }

    public boolean didUseNeedShield() {
        return lastUseNeededShield;
    }

    public void clearUseNeededShield() {
        lastUseNeededShield = false;
        lastUseRefusedWeapon = false;
    }

    // Test hook: whether a use was refused for a weapon the skill doesn't allow (Ground Slam
    // with a sword) since clearUseNeededShield.
    public boolean didUseRefuseWeapon() {
        return lastUseRefusedWeapon;
    }

    // Test hook: the monsters in Ground Slam's wedge at its last use.
    public List<PlayerCombat.Slammed> getLastSlammed() {
        return lastSlammed;
    }

    public List<Item> getLastDrops() {
        return lastDrops;
    }
}
