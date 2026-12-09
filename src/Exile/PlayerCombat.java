package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.Cooldown;
import Engine.DrawQueue;
import Engine.Facing;
import Engine.MouseController;
import Engine.Scene;
import java.awt.*;
import java.util.List;
import java.util.Set;

// The player's fighting in a zone: using skills and attacks, what their hits do to the monsters, charges, leaps, totems and thrown weapons.
// It works on its zone's actors (the player, the monsters, the effects), which stay with the ZoneScene.
public final class PlayerCombat {
    private final ZoneScene zone;

    PlayerCombat(ZoneScene zone) {
        this.zone = zone;
    }

    // How far the plain swing reaches when its blow lands: more than the longest reach a
    // swing starts at (Player.getReach, a Driftwood Club's 96 px), so a target can't step
    // out of a started blow by a few pixels.
    public static final double ATTACK_REACH = 130;
    // Fraction of the player's swing at which the blow lands, and the frame of the Marauder's
    // 9-frame swing (marauder_attack1_unarmed) shown then: frame 7, where the fist comes down on
    // the target (spec 079: before it the blow landed with the fist still going up). The game's
    // blow lands half way through the swing (spec 082: YouTube EQYAeIBkVTA, the Heavy Strike at
    // 1:07.4-1:07.8, wind-up start to the weapon down, of a 0.8 s swing; reference F8: 40-60 %),
    // so the sheet plays its wind-up (frames 0-6) over the first half and its follow-through
    // over the second (Creature.setAttackContact). Before spec 082 the blow landed at 7/9.
    public static final double HIT_MOMENT = 0.5;
    // Fraction of a spell's animation at which it is released.
    static final double CAST_MOMENT = 0.55;
    public static final double PROJECTILE_SPREAD_DEGREES = 12;
    // Ground Slam: a wedge in front of the player, this long at gem level 1 (the project's
    // value: the game's base radius is not in its tables); each level's extra radius
    // (active_skill_base_radius_+) adds Player.PIXELS_PER_UNIT per unit.
    public static final double SLAM_RADIUS = 230;
    public static final double SLAM_HALF_ANGLE_DEGREES = 40;
    // Shield Charge: a monster whose feet are this close to the player's is touched by the charge
    // (the distance the player keeps from monsters when walking: their bodies meet there). A monster
    // pushed aside moves at least CHARGE_PUSH_LEAST px (else it is not pushed: it stops the charge);
    // its way is checked every CHARGE_PUSH_CHECK px, so it never crosses rock.
    static final double CHARGE_CONTACT = ZoneScene.MONSTER_SPACING;
    static final double CHARGE_PUSH_LEAST = 24;
    static final double CHARGE_PUSH_CHECK = 6;
    // A monster's feet need this much room from a wall (Monster's body radius).
    static final double MONSTER_RADIUS = 12;
    // The way a charge would take is checked for rock every this many px.
    static final double CHARGE_WAY_CHECK = 4;
    // Leap Slam's jump in updates (GemType.LEAP_MILLIS at 60 updates a second), and the shadow left
    // on the ground under the player meanwhile.
    public static final int LEAP_UPDATES = (int) Math.round(GemType.LEAP_MILLIS * 60 / 1000.0);
    // Drops spread this far around a monster's feet when it drops more than one item.
    static final double DROP_SPREAD = 50;
    // A guarded hit's two numbers over the player (the project's colours): the absorbed part
    // blue-grey, the life lost red, this far left and right of the head's middle.
    public static final Color ABSORBED_TEXT = new Color(150, 175, 200);
    // An ignite's burning damage, summed once a second as the bleed's, in orange (the project's colour, as the
    // spec asks: the game shows no damage numbers by default), beside a bleed's number when both run.
    public static final Color IGNITE_TEXT = new Color(255, 145, 30);
    static final int IGNITE_NUMBER_GAP = 30;
    // Poison's damage, summed once a second as the bleed's, in green (the project's colour: the game's poison is
    // green, reference F6), left of a bleed's number when both run.
    public static final Color POISON_TEXT = new Color(110, 220, 70);
    public static final Color LIFE_LOST_TEXT = new Color(225, 60, 50);
    static final int GUARD_NUMBER_GAP = 22;
    public static final String KILLED_HILLOCK = "a1q1-KilledHillock";
    // What killed monsters drop (their rarity, level, and the act boss's rare).
    final java.util.Random dropRandom = GameRandom.create("drops");
    final MonsterDrops monsterDrops = new MonsterDrops(dropRandom);
    // Time spent in the drop rolls of kills, for capture scenarios.
    long dropRollNanos;
    // Test hook: replaces the chance roll of a kill's last drop (0: it drops, 1: it doesn't), or null.
    Double forcedDropRoll;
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
    boolean lastUseRefusedDisabled;
    // Burning Arrow (spec 100): arrows launched, and arrow hits rolled against a monster's evasion that hit or
    // missed (a missed arrow flies on), since the zone was made.
    int arrowsLaunched;
    int arrowHits;
    int arrowMisses;
    // Updates in which a skill key was pressed while its cooldown ran, whether the last press was
    // already logged, and the instant skills used (capture scenarios).
    int refusedOnCooldown;
    boolean lastUseOnCooldown;
    int usedInstant;
    boolean attackWasPressed;

    // The skill being used (null: the plain Space attack) and its numbers for this use.
    Skill pendingSkill;
    SkillStats pendingStats;
    boolean blowLanded = true;
    // Double Strike: the use's hits still to come after the first (SkillStats.additionalHits) and the updates
    // until the next one (GemType.DOUBLE_STRIKE_GAP_MILLIS at 60 updates a second: 9). Test hooks: the update
    // of each strike of the last use, and the hits rolled (landed or missed) by strikes since the scene began.
    static final int STRIKE_GAP_UPDATES = (int) Math.round(GemType.DOUBLE_STRIKE_GAP_MILLIS
            * ZoneScene.UPDATES_PER_SECOND / 1000);
    int strikesLeft;
    int nextStrikeIn;
    final List<Integer> lastUseStrikeUpdates = new java.util.ArrayList<>();
    int strikeRolls;
    // Test hooks (see forceAttackRolls, didLastStrikeLand).
    Boolean forcedAttackRoll;
    // Test hooks (see getHitsLanded, forceCriticalStrikes).
    int hitsLanded;
    int attacksMissed;
    boolean forcedCritical;
    boolean lastStrikeLanded;
    boolean lastUseFortified;
    // Decoy Totem: where the totem of the cast going on goes, the last one put down, how many
    // were, and whether the last use was refused for its spot (with this line).
    public static final String NO_ROOM_FOR_TOTEM = "Cannot place a totem there";
    double totemX;
    double totemY;
    Totem lastTotem;
    int totemsPlaced;
    boolean lastTotemRefused;
    // Flamewood: the last Avenging Flames launched in this zone (test hook; one per second at most per totem).
    final List<SkillEffects.AvengingFlame> avengingFlames = new java.util.ArrayList<>();
    // Warcries: what the last one did at the end of its cast (a test hook), how many ended, and the old
    // ring's colours (warm for Enduring Cry, red for Intimidating Cry: a guess), drawn only when the game's
    // cast effect (WarcryArt) is switched off.
    Player.WarcryUse lastWarcry;
    int warcriesCast;
    static final Color ENDURING_RING = new Color(255, 190, 90);
    static final Color INTIMIDATING_RING = new Color(225, 45, 35);
    // Shield Charge: the skill and numbers of the charge going on, its report (also the last one's,
    // a test hook), the uses refused for a way too short (with this line), and the clicks on the
    // world made during a charge (they do nothing).
    public static final String CHARGE_TOO_SHORT = "Too close to charge";
    Skill chargeSkill;
    SkillStats chargeStats;
    int chargesRefusedShort;
    // A side to push a monster standing right on the charge's line to (it changes each time).
    int pushSide = 1;
    // Leap Slam: the skill and numbers of the jump going on, its report (also the last one's, a test
    // hook), and the uses refused for want of open ground to land on (with this line).
    public static final String NO_LANDING = "No room to land there";
    Skill leapSkill;
    SkillStats leapStats;
    Leap leap;
    Charge charge;
    // The jump's takeoff effect, ended by its landing (SkillEffects.addLeapSlam); the look only.
    ParticlePlayer.Play leapTakeoff;
    // The charge's dash effect, moved with the feet and stopped when the charge ends; the look only.
    ParticlePlayer.Play chargeDashPlay;
    int leapsRefused;
    List<SkillEffects.MagmaBall> lastMagmaBalls = List.of();
    List<SkillEffects.Wave> lastWaves = List.of();
    boolean lastUseNeededShield;
    boolean lastUseRefusedWeapon;
    // Ground Slam's last use: each monster in its wedge, how far it stood, the hit before and
    // after the close-target multiplier (null: the attack missed). Test hook.
    List<Slammed> lastSlammed = List.of();
    // Test hooks (see forceBleedRolls, getLastStruck, hitOnce).
    Boolean forcedBleedRoll;
    boolean lastHitBled;
    Boolean forcedPoisonRoll;
    boolean lastHitPoisoned;
    // The same for the ignite roll (forceIgniteRolls); whether the last hit's roll ignited, and whether that
    // ignite took (a weaker one than the burning ignite is ignored).
    Boolean forcedIgniteRoll;
    boolean lastHitIgnited;
    boolean lastIgniteTook;
    java.util.List<Struck> lastStruck = List.of();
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
    final java.util.List<ThrowHit> throwHits = new java.util.ArrayList<>();
    final java.util.List<int[]> throwsReturned = new java.util.ArrayList<>();
    // Prismatic Burst Support (spec 104): when its spell was last triggered (zone time, ms; it waits out its cooldown
    // after that; its look is the game's effect, SkillEffects.addPrismaticBurst), and test hooks: the bursts triggered
    // and those its cooldown held back, the most burst plays at once, the last burst, and a forced element (null:
    // chosen at random by the attributes).
    double lastBurstMillis = Double.NEGATIVE_INFINITY;
    int burstsTriggered;
    int burstsOnCooldown;
    int peakBurstPlays;
    Burst lastBurst;
    PrismaticBurst.Element forcedBurstElement;
    // Melee Splash: the monsters the last strike use splashed (test hook), and Lifetap: the uses
    // refused because the life was not above the cost, with the line that says why.
    java.util.List<Splashed> lastSplashed = List.of();
    public static final String NOT_ENOUGH_LIFE = "Not enough life";
    int refusedNoLife;
    // An aura (Vitality): the skill bar slot whose key switched it and is still held (-1: none): a
    // held key does not switch it again (T:activeskills r241 InstantNoRepeatWhenHeld); the switches
    // refused for want of mana (Player.NOT_ENOUGH_MANA shows) and the switches made (test hooks).
    int heldAuraSlot = -1;
    int auraRefusedNoMana;
    int auraSwitches;
    // A bleeding monster near the screen lets a drop of blood fall about once in this many updates.
    static final int DRIP_EVERY = 5;

    // Space: a plain swing toward the cursor (no gem, no mana). Skill bar keys (Q W E R T by
    // default, see SkillBar): the skill in that slot, held to repeat, if there is mana.
    // The animation plays at the skill's speed; part-way through, the skill takes effect.
    // In a town neither is used (W:Town): the press is only counted (refusedInTown).
    void updateAttack() {
        // First, so a skill key held down can't start something else over the ended cast.
        finishCast();
        boolean attackPressed = zone.gamePad.isAttackPressed();
        // Nothing else is used while Portal is cast (the cast goes on, spec 043).
        boolean free = zone.player.canAct() && !zone.isCastingPortal();
        if (attackPressed && !attackWasPressed && free) {
            if (zone.area.isTown()) {
                refusedInTown++;
            } else {
                aim();
                swing();
            }
        }
        attackWasPressed = attackPressed;
        // No skill while the key binding screen waits for a key.
        if (free && zone.inventoryPanel.getHeld() == null && !zone.keyBindingPanel.isWaiting()) {
            useSkillFromBar();
        }
        if (!zone.isCastingPortal()) {
            updateClickAttack();
        }
        // A bow shot's arrow leaves at its own moment (Player.BOW_RELEASE_SHARE, the game's contact stage).
        double moment = pendingSkill != null && pendingSkill.getTags().contains(SkillTag.SPELL) ? CAST_MOMENT
                : zone.player.getAttackMoment();
        // A totem's or a warcry's cast has no moment part-way: finishCast places the totem, or lets
        // out the warcry, at the end.
        boolean wholeCast = pendingSkill != null && takesEffectAtCastEnd(pendingSkill.getType());
        updateFollowingStrikes();
        if (wholeCast) {
            if (zone.player.getState() != Creature.State.ATTACK) {
                blowLanded = true;
            }
        } else if (!blowLanded && zone.player.getState() == Creature.State.ATTACK && zone.player.getStateProgress() >= moment) {
            blowLanded = true;
            // The weapon's swing at the moment the blow lands, hit or miss (the club or bare hands:
            // a blunt swing). A spell's cast makes none (skill sounds are a later item).
            if (moment == HIT_MOMENT) {
                SoundEffects.fire("swing");
            }
            if (pendingSkill == null) {
                plainBlows++;
                hitMonsters();
            } else {
                lastUseStrikeUpdates.clear();
                lastUseStrikeUpdates.add(zone.updateCount);
                release(pendingSkill, pendingStats);
                // Double Strike: its other hit follows on the same swing (updateFollowingStrikes).
                strikesLeft = pendingStats.additionalHits;
                nextStrikeIn = STRIKE_GAP_UPDATES;
            }
        } else if (zone.player.getState() != Creature.State.ATTACK) {
            blowLanded = true;
        }
    }

    // Double Strike's next hit: STRIKE_GAP_UPDATES after the one before, on the same swing, at the monster in
    // front then, with its own hit roll, damage roll, number, stun check and bleed roll (release). A swing cut
    // off (a stun, death) loses the hits still to come; nothing more is spent for them.
    void updateFollowingStrikes() {
        if (strikesLeft <= 0) {
            return;
        }
        if (zone.player.getState() != Creature.State.ATTACK || pendingSkill == null) {
            strikesLeft = 0;
            return;
        }
        nextStrikeIn--;
        if (nextStrikeIn > 0) {
            return;
        }
        strikesLeft--;
        nextStrikeIn = STRIKE_GAP_UPDATES;
        lastUseStrikeUpdates.add(zone.updateCount);
        SoundEffects.fire("swing");
        release(pendingSkill, pendingStats);
    }

    // Test hooks: the update of each strike of the last strike use with more than one hit (Double Strike), the
    // strikes' hit rolls (a monster in reach, landed or missed) since the scene began, and the gap between two
    // strikes in updates.
    public List<Integer> getLastUseStrikeUpdates() {
        return lastUseStrikeUpdates;
    }

    public int getStrikeRolls() {
        return strikeRolls;
    }

    public static int strikeGapUpdates() {
        return STRIKE_GAP_UPDATES;
    }

    // Test hook: one use of a strike skill's numbers on a monster through the same path as release's strike
    // (for each of its 1 + additionalHits hits: the hit roll against the monster's evasion, the damage roll,
    // hitMonster with its bleed roll). Each hit's result: the damage rolled (null on a miss), the life the
    // monster lost, and whether it was made to bleed.
    public List<StrikeHit> strikeUseOnce(Monster monster, SkillStats stats, Set<SkillTag> tags) {
        List<StrikeHit> result = new java.util.ArrayList<>();
        for (int hit = 0; hit <= stats.additionalHits; hit++) {
            if (monster.isDead()) {
                break;
            }
            if (!hits(monster, tags)) {
                result.add(new StrikeHit(null, 0, false));
                continue;
            }
            double before = monster.getLife();
            Damage rolled = stats.rollHit(zone.damageRandom);
            hitMonster(monster, rolled, stats);
            result.add(new StrikeHit(rolled, before - monster.getLife(), lastHitBled));
            afterStrikeHit(monster, stats);
        }
        return result;
    }

    // One hit of strikeUseOnce.
    public record StrikeHit(Damage rolled, double lifeLost, boolean bled) {
    }

    // The skills whose cast takes effect at its very end: Decoy Totem and the warcries.
    static boolean takesEffectAtCastEnd(GemType type) {
        return type.summonsTotem() || type.isWarcry();
    }

    // The end of a whole cast: Decoy Totem puts the totem down where the cast aimed; a warcry taunts the
    // monsters around the player and gives its buff (Player.applyWarcry), and its ring shows on the
    // ground. A cast cut off (a stun, death) does nothing; its mana and cooldown are spent, as any skill's.
    void finishCast() {
        if (blowLanded || pendingSkill == null || !takesEffectAtCastEnd(pendingSkill.getType())) {
            return;
        }
        Creature.State state = zone.player.getState();
        if (state == Creature.State.ATTACK && zone.player.getStateProgress() < 1) {
            return;
        }
        blowLanded = true;
        if (state != Creature.State.ATTACK && state != Creature.State.IDLE && state != Creature.State.WALK) {
            if (pendingSkill.getType().isWarcry()) {
                System.out.println("Warcry: " + pendingSkill.getType().getDisplayName() + " cut off (" + state
                        + "): no taunt, no buff");
            }
            return;
        }
        if (pendingSkill.getType().isWarcry()) {
            lastWarcry = zone.player.applyWarcry(pendingSkill.getGem(), zone.instance.getMonsters());
            warcriesCast++;
            // The game's cast effect at the feet (spec 092), or the old ring when it is off; the look only.
            zone.effects.addWarcryCast(pendingSkill.getType(), zone.player.getFeetX(), zone.player.getFeetY(), Warcry.RADIUS,
                    pendingSkill.getType() == GemType.INTIMIDATING_CRY ? INTIMIDATING_RING : ENDURING_RING);
        } else {
            lastTotem = zone.player.placeTotem(pendingSkill.getGem(), totemX, totemY);
            totemsPlaced++;
            // With Flamewood linked when the cast started, the totem answers enemy hits with Avenging Flame.
            if (pendingStats != null && pendingStats.flamewoodLevel > 0) {
                lastTotem.makeFlamewood(pendingStats.flamewoodLevel, this::launchAvengingFlame);
            }
        }
    }

    // Flamewood: a totem hit by `attacker` launches Avenging Flame at the point the attacker stands on
    // now (the tables only say "on a target": reference F5, unverified). Its fire damage is the gem
    // level's share of the totem's maximum life (not its current life), the same for every monster in
    // the radius (the stat has no spread); its radius is 13 units plus the level's extra units.
    void launchAvengingFlame(Totem totem, Monster attacker) {
        int level = totem.getFlamewoodLevel();
        double fire = GemType.flamewoodDamagePercent(level) / 100 * totem.getMaximumLife();
        SkillEffects.AvengingFlame flame = zone.effects.launchFlame(totem, attacker.getFeetX(), attacker.getFeetY(),
                GemType.flamewoodRadius(level), fire, attacker);
        avengingFlames.add(flame);
        // Only the recent ones are kept for the hooks.
        if (avengingFlames.size() > 100) {
            avengingFlames.remove(0);
        }
    }

    // Test hook: every Avenging Flame launched in this zone, oldest first (where each lands, its radius,
    // its damage, and once landed the monsters it burned with the life each lost).
    public List<SkillEffects.AvengingFlame> getAvengingFlames() {
        return avengingFlames;
    }

    public int countFlamesInFlight() {
        return zone.effects.countFlames();
    }

    // Test hooks: what the last warcry did at the end of its cast (null before the first), and how
    // many warcry casts have ended.
    public Player.WarcryUse getLastWarcry() {
        return lastWarcry;
    }

    public int getWarcriesCast() {
        return warcriesCast;
    }

    // Where a use of a totem skill now would put the totem: the cursor, or the point at the
    // placement range on the line to it; null if that point is not open ground (rock, deep water,
    // a standing object). The game walks the player into range first (reference F7): here the
    // simple version (spec 055).
    public double[] totemSpot() {
        double dx = zone.camera.toWorldX(zone.mouse.getX()) - zone.player.getFeetX();
        double dy = zone.camera.toWorldY(zone.mouse.getY()) - zone.player.getFeetY();
        double distance = Math.hypot(dx, dy);
        double scale = distance > Totem.PLACEMENT_RANGE ? Totem.PLACEMENT_RANGE / distance : 1;
        double x = zone.player.getFeetX() + dx * scale;
        double y = zone.player.getFeetY() + dy * scale;
        return zone.isOpenGround(x, y) ? new double[]{x, y} : null;
    }

    // Test hooks: the last totem put down, how many were, and whether the last totem use was
    // refused for its spot.
    public Totem getLastTotem() {
        return lastTotem;
    }

    public int getTotemsPlaced() {
        return totemsPlaced;
    }

    public int getTotemsDrawn() {
        return zone.totemsDrawn;
    }

    // The live particles of every totem's ground effect (standing and sinking totems; a gone totem has none).
    public int countTotemEffectParticles() {
        int live = 0;
        for (List<Totem> totems : List.of(zone.player.getTotems(), zone.player.getSinkingTotems())) {
            for (Totem totem : totems) {
                live += totem.countEffectParticles();
            }
        }
        return live;
    }

    public boolean wasLastTotemRefused() {
        return lastTotemRefused;
    }

    void aim() {
        zone.aimX = zone.camera.toWorldX(zone.mouse.getX()) - zone.player.getFeetX();
        zone.aimY = zone.camera.toWorldY(zone.mouse.getY()) - zone.player.getFeetY();
        zone.player.face(Facing.fromVector(zone.aimX, zone.aimY));
        zone.hasTarget = false;
        zone.attackTarget = null;
    }

    // The plain swing (no gem, no mana) toward the aim. The animation is played so it lasts
    // the weapon's attack time (WeaponTypes Speed, or the class's bare hands: 690 ms for the
    // Driftwood Club, 833 ms unarmed), as skills play at their own speed.
    void swing() {
        double wanted = ZoneScene.UPDATES_PER_SECOND * zone.player.getExactAttackTimeMillis() / 1000.0;
        zone.player.useBowShot(false);
        zone.player.playAttack(zone.player.getStateDuration(Creature.State.ATTACK) / wanted);
        pendingSkill = null;
        blowLanded = false;
        strikesLeft = 0;
        swingCount++;
    }

    // The left button as the attack button. A target from a click: walk until its feet are
    // within the player's reach, then face it and swing whenever the swing is ready; walk
    // after it again if it leaves the reach. Shift held with the button down: swing toward
    // the cursor where the player stands, with no target.
    void updateClickAttack() {
        boolean held = zone.mouse.isLeftPressed() && !zone.clickTaken;
        if (zone.attackTarget != null) {
            boolean gone = zone.attackTarget.isDead() || zone.player.isDead() || !zone.instance.getMonsters().contains(zone.attackTarget);
            // Released: the lock ends (the swing in progress finishes), unless a quick click
            // hasn't swung at it yet.
            if (gone || (!held && zone.swungAtTarget)) {
                zone.attackTarget = null;
                zone.hasTarget = false;
                zone.route = null;
                if (gone && held) {
                    // The press was spent on that monster: no walking to the cursor until it
                    // is released.
                    zone.clickTaken = true;
                }
                return;
            }
            double dx = zone.attackTarget.getFeetX() - zone.player.getFeetX();
            double dy = zone.attackTarget.getFeetY() - zone.player.getFeetY();
            if (Math.hypot(dx, dy) <= zone.player.getReach()) {
                zone.hasTarget = false;
                zone.route = null;
                if (zone.player.canAct() && zone.area.isTown()) {
                    refusedInTown++;
                } else if (zone.player.canAct()) {
                    zone.aimX = dx;
                    zone.aimY = dy;
                    zone.player.face(Facing.fromVector(dx, dy));
                    swing();
                    zone.swungAtTarget = true;
                }
            } else {
                // Out of reach: its feet are the walking point (updateMovement walks there).
                zone.targetX = zone.attackTarget.getFeetX();
                zone.targetY = zone.attackTarget.getFeetY();
                zone.hasTarget = true;
            }
            return;
        }
        if (held && zone.gamePad.isStandStillPressed() && !zone.player.isDead()) {
            zone.hasTarget = false;
            zone.route = null;
            zone.pickingUp = null;
            if (zone.player.canAct() && zone.inventoryPanel.getHeld() == null && zone.area.isTown()) {
                refusedInTown++;
            } else if (zone.player.canAct() && zone.inventoryPanel.getHeld() == null) {
                zone.aimX = zone.camera.toWorldX(zone.mouse.getX()) - zone.player.getFeetX();
                zone.aimY = zone.camera.toWorldY(zone.mouse.getY()) - zone.player.getFeetY();
                zone.player.face(Facing.fromVector(zone.aimX, zone.aimY));
                swing();
            }
        }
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

    // The monster a left click is attacking, or null (capture scenarios).
    public Monster getAttackTarget() {
        return zone.attackTarget;
    }

    void useSkillFromBar() {
        SkillBar bar = zone.player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            if (!zone.gamePad.isKeyPressed(bar.getKey(slot))) {
                if (heldAuraSlot == slot) {
                    heldAuraSlot = -1;
                }
                continue;
            }
            Skill skill = bar.skillIn(slot, zone.player.getSkills());
            if (skill == null) {
                continue;
            }
            boolean aura = skill.getType().isAura();
            if (aura && heldAuraSlot == slot) {
                continue;
            }
            // No skill can be used in a town: nothing is cast and no mana is spent.
            if (zone.area.isTown()) {
                refusedInTown++;
                return;
            }
            // A gem whose requirements are not met is switched off: the key does nothing.
            if (!zone.player.isGemEnabled(skill.getGem())) {
                if (!lastUseRefusedDisabled) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: gem disabled ("
                            + Requirements.of(skill.getGem()).unmet(zone.player) + " not met)");
                }
                lastUseRefusedDisabled = true;
                refusedDisabled++;
                continue;
            }
            lastUseRefusedDisabled = false;
            // A skill that needs a shield (Shield Crush) is not used without one, nor one with a
            // weapon it doesn't allow (Ground Slam with a sword): no mana is spent, and the line
            // in the middle of the screen says why.
            String weaponLine = skill.getType().unmetWeaponLine(zone.player);
            if (weaponLine != null) {
                lastUseNeededShield |= weaponLine.equals(GemType.REQUIRES_SHIELD);
                lastUseRefusedWeapon |= !weaponLine.equals(GemType.REQUIRES_SHIELD);
                zone.closedLine = weaponLine;
                zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                continue;
            }
            // A totem goes where the cursor is, at most the placement range away; on rock or
            // water nothing is cast and no mana is spent, and the line says why.
            double[] spot = null;
            if (skill.getType().summonsTotem() && !zone.player.isOnCooldown(skill.getGem())) {
                spot = totemSpot();
                if (spot == null) {
                    lastTotemRefused = true;
                    zone.closedLine = NO_ROOM_FOR_TOTEM;
                    zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                    continue;
                }
            }
            // A charge runs toward the cursor, at most its maximum distance; one whose open way
            // (before rock or deep water) is shorter than CHARGE_SHORTEST is refused: no mana is
            // spent, and the line says why.
            double chargeLength = 0;
            // A jump goes toward the cursor, kept between its shortest and longest length; one with
            // no open ground to land on (on the line, toward the start) is refused the same way.
            double[] landing = null;
            if (skill.getType().isJump()) {
                landing = leapLanding();
                if (landing == null) {
                    leapsRefused++;
                    zone.closedLine = NO_LANDING;
                    zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                    continue;
                }
            } else if (skill.getType().isMovement()) {
                chargeLength = chargeLength();
                if (chargeLength <= 0) {
                    chargesRefusedShort++;
                    zone.closedLine = CHARGE_TOO_SHORT;
                    zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                    continue;
                }
            }
            SkillStats stats = skill.computeStats(zone.player);
            Player.SkillUse use = zone.player.useSkill(skill, stats);
            if (aura) {
                // One switch (or refusal) per press: the key must be let go before the next.
                heldAuraSlot = slot;
            }
            if (aura && use == Player.SkillUse.NO_MANA) {
                // Not enough mana left to reserve: the aura stays off, the line says why.
                System.out.println("Skill: " + skill.getType().getDisplayName() + " not switched on: not enough mana ("
                        + String.format(java.util.Locale.ROOT, "%.1f", zone.player.getMana()) + " of "
                        + skill.getType().getManaReservation(skill.getGem().getGemLevel()) + ")");
                auraRefusedNoMana++;
                zone.closedLine = Player.NOT_ENOUGH_MANA;
                zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                continue;
            }
            if (use == Player.SkillUse.ON_COOLDOWN) {
                // Nothing spent, nothing played: the line says why (once per press in the console).
                if (!lastUseOnCooldown) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: on cooldown ("
                            + String.format(java.util.Locale.ROOT, "%.1f", zone.player.cooldownSecondsLeft(skill.getGem()))
                            + " s left)");
                }
                lastUseOnCooldown = true;
                refusedOnCooldown++;
                zone.closedLine = Player.ON_COOLDOWN;
                zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                continue;
            }
            lastUseOnCooldown = false;
            if (use == Player.SkillUse.NO_LIFE) {
                // Lifetap: the life is not above the cost; nothing is spent, no swing, the line says why.
                refusedNoLife++;
                zone.closedLine = NOT_ENOUGH_LIFE;
                zone.closedLineLeft = ZoneScene.CLOSED_LINE_UPDATES;
                continue;
            }
            if (use != Player.SkillUse.USED) {
                continue;
            }
            zone.player.noteSkillUsed(skill.getGem());
            skill.use(zone.player, stats);
            if (skill.getType().isInstant()) {
                // An instant skill (Steelskin, an aura's switch) has taken effect: no swing, the player
                // keeps walking.
                usedInstant++;
                auraSwitches += aura ? 1 : 0;
                return;
            }
            aim();
            if (stats.leap) {
                // No wind-up either: the jump starts in this update (updateMovement).
                startLeap(skill, stats, landing);
                return;
            }
            if (stats.charge) {
                // No wind-up: the run starts in this update (updateMovement) and plays the run pose.
                startCharge(skill, stats, chargeLength);
                return;
            }
            if (spot != null) {
                // The cast faces the spot; the totem appears when the cast ends (finishCast).
                lastTotemRefused = false;
                totemX = spot[0];
                totemY = spot[1];
                if (Math.hypot(totemX - zone.player.getFeetX(), totemY - zone.player.getFeetY()) >= 1) {
                    zone.aimX = totemX - zone.player.getFeetX();
                    zone.aimY = totemY - zone.player.getFeetY();
                    zone.player.face(Facing.fromVector(zone.aimX, zone.aimY));
                }
            }
            double wanted = ZoneScene.UPDATES_PER_SECOND / Math.max(0.1, stats.usesPerSecond);
            // An arrow skill plays the bow shot, Spectral Throw the weapon throw (each with its own release moment), any
            // other the swing.
            zone.player.useAttackSheet(skill.getType().firesArrows(), stats.thrownWeapon);
            zone.player.playAttack(zone.player.getStateDuration(Creature.State.ATTACK) / wanted);
            pendingSkill = skill;
            pendingStats = stats;
            blowLanded = false;
            strikesLeft = 0;
            return;
        }
    }

    // The skill takes effect: a strike hits the nearest monster in front, an area skill
    // every monster in its wedge, a projectile skill fires its projectiles. A strike is
    // tested first: Molten Strike's Projectile and Area tags are for its balls, thrown from
    // the monster its strike hit (none on a miss).
    void release(Skill skill, SkillStats stats) {
        double angle = Math.atan2(zone.aimY, zone.aimX);
        Set<SkillTag> tags = skill.getTags();
        lastStrikeLanded = false;
        lastMagmaBalls = List.of();
        if (stats.shieldWaves) {
            // Shield Crush: the swipe sends its three waves toward the aim; each hits when it
            // goes out (SkillEffects.updateWaves, later in this update for the first).
            lastWaves = zone.effects.sendWaves(zone.player.getFeetX(), zone.player.getFeetY(), angle, stats);
            zone.hitBarrelsInFront(lastWaves.get(lastWaves.size() - 1).getReach(), zone.aimX, zone.aimY,
                    stats.rollHit(zone.damageRandom), false);
        } else if (tags.contains(SkillTag.STRIKE)) {
            Monster target = strikeTarget();
            lastStruck = new java.util.ArrayList<>();
            lastSplashed = new java.util.ArrayList<>();
            strikeRolls += target != null ? 1 : 0;
            if (target != null && hits(target, tags)) {
                lastStrikeLanded = true;
                // Double Strike's effect against a bleeding monster: bleeding as this strike lands (before its own
                // bleed roll).
                boolean bledBefore = target.isBleeding();
                Damage hit = stats.rollHit(zone.damageRandom);
                hitMonster(target, hit, stats);
                lastStruck.add(new Struck(target, hit, false));
                afterStrikeHit(target, stats);
                double blow = Math.atan2(target.getFeetY() - zone.player.getFeetY(), target.getFeetX() - zone.player.getFeetX());
                if (skill.getType() == GemType.DOUBLE_STRIKE) {
                    // The game's slash at the struck monster's feet (DoubleStrikeArt, spec 105): the first strike's
                    // file, or the second's (its place in this use's strikes).
                    zone.effects.addDoubleStrikeHit(target.getFeetX(), target.getFeetY(), blow,
                            lastUseStrikeUpdates.size() - 1, bledBefore);
                } else if (skill.getType() == GemType.VIPER_STRIKE) {
                    // The game's poison strike at the struck monster's feet, and its orb while the poison this hit
                    // put on it ticks (ViperStrikeArt, spec 105).
                    zone.effects.addViperHit(target.getFeetX(), target.getFeetY(), blow);
                    if (lastHitPoisoned) {
                        zone.effects.addViperOrb(target, blow);
                    }
                } else if (skill.getType() == GemType.HOLY_STRIKE
                        && GemType.HOLY_STRIKE.allowsWeaponClass(zone.player.getWeaponClass())) {
                    // The game's strike (HolyStrikeArt, spec 106): its trails swept along the swing that just ended,
                    // from her feet to the struck monster's, over the attack's updates so far.
                    zone.effects.addHolyStrikeHit(zone.player.getFeetX(), zone.player.getFeetY(), target.getFeetX(), target.getFeetY(),
                            blow, zone.player.getStateUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                }
                if (skill.getType() == GemType.HEAVY_STRIKE) {
                    // The game's hit on the body (HeavyStrikeArt, spec 082), the blow going from the player.
                    zone.effects.addStrikeImpact(target.getFeetX(),
                            target.getFeetY() - HeavyStrikeArt.BODY_SHARE * target.getHeadHeight(),
                            Math.atan2(target.getFeetY() - zone.player.getFeetY(), target.getFeetX() - zone.player.getFeetX()));
                }
                if (stats.spiritStrikes > 0) {
                    // Ancestral Call: the same swing strikes other monsters at once.
                    zone.effects.addStrikeMark(target.getFeetX(), target.getFeetY(), false);
                    spiritStrikes(target, stats, tags);
                }
                if (stats.splashRadius > 0) {
                    // Melee Splash: each monster the swing hit splashes the ones around it.
                    splash(stats, tags);
                }
                if (stats.strikeBalls > 0) {
                    // The molten strike's hit on the monster it hits (the game's heavy_molten_strike_hit effect at
                    // its feet, facing along the swing).
                    zone.effects.addMoltenHit(target.getFeetX(), target.getFeetY(),
                            Math.atan2(target.getFeetY() - zone.player.getFeetY(), target.getFeetX() - zone.player.getFeetX()));
                    // Multiple Projectiles' extra projectiles are extra balls, as in the game.
                    lastMagmaBalls = zone.effects.throwBalls(target.getFeetX(), target.getFeetY(),
                            stats.strikeBalls + stats.projectiles - 1, stats,
                            1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0, zone.map);
                }
            } else if (target == null) {
                zone.hitBarrelsInFront(ATTACK_REACH, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), true);
            }
            fortifyIfStruck(stats);
        } else if (skill.getType().firesArrows()) {
            // Burning Arrow: one arrow (more with Multiple Projectiles, fanned as the Fireball's) from her feet
            // toward the aim, drawn at the bow's height, and the muzzle flash at the bow. Its hits are attack hits
            // (arrowHit: they roll against the monster's evasion, and may ignite).
            double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
            double lift = zone.player.getBowReleaseLift();
            zone.effects.addMuzzleFlash(zone.player.getFeetX() + Math.cos(angle) * Player.bowReleaseForward(),
                    zone.player.getFeetY() + Math.sin(angle) * Player.bowReleaseForward(), lift, angle);
            for (int i = 0; i < stats.projectiles; i++) {
                double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
                zone.effects.addArrowNow(zone.player.getFeetX(), zone.player.getFeetY(), angle + offset, stats, lift);
                arrowsLaunched++;
            }
        } else if (stats.thrownWeapon) {
            // Spectral Throw: a spectral copy of the weapon flies toward the aim and back (updateThrownWeapons).
            throwWeapons(angle, stats);
        } else if (tags.contains(SkillTag.PROJECTILE)) {
            double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
            for (int i = 0; i < stats.projectiles; i++) {
                double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
                // Fired before the projectiles move (no loop over them is running), so it
                // joins at once and flies in this same update, as it always did.
                zone.effects.addProjectileNow(zone.player.getFeetX(), zone.player.getFeetY(), angle + offset, stats);
            }
        } else if (tags.contains(SkillTag.AREA)) {
            // Ground Slam: every monster in the wedge rolls its own hit, raised the more the
            // closer it stands (SkillStats.closeTargetMultiplier).
            double radius = slamRadius(stats);
            double half = Math.toRadians(SLAM_HALF_ANGLE_DEGREES);
            if (skill.getType() == GemType.GROUND_SLAM) {
                // The game's dust, shock wave and rubble (GroundSlamArt, spec 082).
                zone.effects.addSlam(zone.player.getFeetX(), zone.player.getFeetY(), radius, angle, half);
            } else {
                zone.effects.addFlash(zone.player.getFeetX(), zone.player.getFeetY(), radius, angle, half);
            }
            List<Slammed> slammed = new java.util.ArrayList<>();
            for (Monster monster : zone.instance.getMonsters()) {
                double dx = monster.getFeetX() - zone.player.getFeetX();
                double dy = monster.getFeetY() - zone.player.getFeetY();
                double distance = Math.hypot(dx, dy);
                double off = Math.abs(Math.atan2(Math.sin(Math.atan2(dy, dx) - angle), Math.cos(Math.atan2(dy, dx) - angle)));
                if (distance > radius || off > half || monster.isDead()) {
                    continue;
                }
                if (hits(monster, tags)) {
                    Damage rolled = stats.rollHit(zone.damageRandom);
                    Damage hit = rolled.times(stats.closeTargetMultiplier(distance, radius));
                    hitMonster(monster, hit, stats);
                    slammed.add(new Slammed(monster, distance, rolled, hit));
                } else {
                    slammed.add(new Slammed(monster, distance, null, null));
                }
            }
            lastSlammed = slammed;
            zone.hitBarrelsInFront(radius, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), false);
        } else {
            Monster target = strikeTarget();
            if (target != null && hits(target, tags)) {
                hitMonster(target, stats.rollHit(zone.damageRandom), stats);
                afterStrikeHit(target, stats);
            } else if (target == null) {
                zone.hitBarrelsInFront(ATTACK_REACH, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), true);
            }
        }
    }

    // How long a charge used now would be: the cursor's distance, at most the maximum distance; 0 when
    // its open way (before rock, deep water or a standing object) is shorter than CHARGE_SHORTEST.
    double chargeLength() {
        double toX = zone.camera.toWorldX(zone.mouse.getX());
        double toY = zone.camera.toWorldY(zone.mouse.getY());
        double length = Math.min(Math.hypot(toX - zone.player.getFeetX(), toY - zone.player.getFeetY()),
                GemType.CHARGE_MAXIMUM_DISTANCE);
        double open = Dash.openLength(zone.ground, zone.player.getFeetX(), zone.player.getFeetY(), toX, toY, length, ZoneScene.BODY_RADIUS,
                CHARGE_WAY_CHECK);
        return length < GemType.CHARGE_SHORTEST || open < GemType.CHARGE_SHORTEST ? 0 : length;
    }

    // Shield Charge: the player runs toward the cursor at the movement speed raised by the gem's
    // bonus (90% at level 1). Mana was spent by the use; no cooldown.
    void startCharge(Skill skill, SkillStats stats, double length) {
        double toX = zone.camera.toWorldX(zone.mouse.getX());
        double toY = zone.camera.toWorldY(zone.mouse.getY());
        double speed = zone.player.getSpeed() * (1 + stats.chargeSpeedBonus / 100);
        Dash dash = new Dash(zone.player.getFeetX(), zone.player.getFeetY(), toX, toY, length, speed);
        // The game's charge effect (shield_charge_003) at the player's feet as the run starts (spec 091); the look
        // only.
        chargeDashPlay = zone.effects.addChargeDash(zone.player.getFeetX(), zone.player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        zone.player.startDash(dash);
        chargeSkill = skill;
        chargeStats = stats;
        charge = new Charge(dash, toX, toY);
        zone.hasTarget = false;
        zone.route = null;
        zone.attackTarget = null;
        zone.pickingUp = null;
        // The table's attack time is not used by the charge (spec 056): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s charge of %.0f px at %.2f px per update "
                        + "(attack time %d ms in the table, not used)", skill.getType().getDisplayName(), length, speed,
                GemType.CHARGE_ATTACK_TIME_MILLIS));
    }

    // One update of the charge going on: each living monster the body would touch at the next point
    // is pushed aside and takes the charge's hit (once per monster per charge); a unique monster,
    // or one with no room to be pushed to, stops the charge there. A stun (or death) ends it with
    // nothing more. Clicks and skill keys do nothing meanwhile (Player.canAct, updateKeys).
    void updateCharge() {
        Dash dash = zone.player.getDash();
        zone.hasTarget = false;
        zone.route = null;
        zone.attackTarget = null;
        zone.pickingUp = null;
        Creature.State state = zone.player.getState();
        if (state != Creature.State.WALK && state != Creature.State.IDLE) {
            dash.stop(Dash.End.INTERRUPTED);
            finishCharge(false);
            return;
        }
        Dash.Step step = dash.next(zone.player, zone.ground, ZoneScene.BODY_RADIUS);
        double travelledThere = dash.getTravelled() + Math.hypot(step.x() - zone.player.getFeetX(), step.y() - zone.player.getFeetY());
        for (Monster monster : zone.instance.getMonsters()) {
            if (monster.isDead() || charge.wasHit(monster)
                    || Math.hypot(monster.getFeetX() - step.x(), monster.getFeetY() - step.y()) >= CHARGE_CONTACT) {
                continue;
            }
            double[] from = {monster.getFeetX(), monster.getFeetY()};
            if (monster.isUnique() || !pushAside(monster, dash, step)) {
                charge.blockedBy = monster;
                dash.stop(Dash.End.BLOCKED);
                break;
            }
            chargeHit(monster, travelledThere, from, false);
        }
        if (!dash.isOver()) {
            dash.take(zone.player, step);
            charge.runUpdates += zone.player.getState() == Creature.State.WALK ? 1 : 0;
            // The dash part's emitters follow the feet.
            if (chargeDashPlay != null) {
                chargeDashPlay.moveTo(zone.player.getFeetX(), zone.player.getFeetY());
            }
        }
        if (dash.isOver()) {
            finishCharge(true);
        }
    }

    // Moves a monster off the charge's line, to the side it stands on (a monster right on the line:
    // each side in turn): CHARGE_PUSH px, or less down to CHARGE_PUSH_LEAST where rock is closer, the
    // other side when that side has no room. False when neither side has room.
    boolean pushAside(Monster monster, Dash dash, Dash.Step step) {
        double sideX = -dash.getDirectionY();
        double sideY = dash.getDirectionX();
        double offset = (monster.getFeetX() - step.x()) * sideX + (monster.getFeetY() - step.y()) * sideY;
        int first = offset > 1e-6 ? 1 : offset < -1e-6 ? -1 : (pushSide = -pushSide);
        for (int side : new int[]{first, -first}) {
            for (double amount = GemType.CHARGE_PUSH; amount >= CHARGE_PUSH_LEAST - 1e-9; amount -= CHARGE_PUSH_CHECK) {
                if (isClearWay(monster.getFeetX(), monster.getFeetY(), sideX * side, sideY * side, amount)) {
                    monster.placeAt(monster.getFeetX() + sideX * side * amount, monster.getFeetY() + sideY * side * amount);
                    return true;
                }
            }
        }
        return false;
    }

    // True if a monster can stand at every point of the way from (x, y), `length` px along (dx, dy).
    boolean isClearWay(double x, double y, double dx, double dy, double length) {
        for (double along = CHARGE_PUSH_CHECK; along < length + CHARGE_PUSH_CHECK; along += CHARGE_PUSH_CHECK) {
            double at = Math.min(along, length);
            if (!zone.ground.canStandAt(x + dx * at, y + dy * at, MONSTER_RADIUS)) {
                return false;
            }
        }
        return true;
    }

    // One hit of the charge on a monster: the shield's damage times the distance bonus, and the
    // monster's stun threshold lowered by the distance share (GemType.chargeDamageMultiplier,
    // chargeStunReduction), through the usual hit path (the attack roll, the stun roll, bleeding).
    void chargeHit(Monster monster, double travelled, double[] from, boolean slam) {
        SkillStats hitStats = chargeStats.withDamageTimes(GemType.chargeDamageMultiplier(travelled));
        hitStats.stunThresholdReduction = GemType.chargeStunReduction(travelled);
        Damage hit = null;
        if (hits(monster, chargeSkill.getTags())) {
            hit = hitStats.rollHit(zone.damageRandom);
            hitMonster(monster, hit, hitStats);
        }
        ChargeHit record = new ChargeHit(monster, travelled, GemType.chargeDamageMultiplier(travelled),
                hitStats.stunThresholdReduction, hit, from[0], from[1], monster.getFeetX(), monster.getFeetY(), slam);
        (slam ? charge.slamHits : charge.hits).add(record);
    }

    // The charge is over: at its end (its length run, rock reached, or a monster too big to push) a
    // slam hits every living monster within CHARGE_SLAM_RADIUS of the player once, with the whole
    // distance's bonus; a stun ends it with no slam. The player stands in place, facing the same way.
    void finishCharge(boolean slam) {
        Dash dash = zone.player.getDash();
        zone.player.endDash();
        charge.endX = zone.player.getFeetX();
        charge.endY = zone.player.getFeetY();
        double radius = GemType.CHARGE_SLAM_RADIUS * Math.sqrt(chargeStats.areaMultiplier);
        // The dash part stops emitting; with the slam, the file's end part plays here (or the old flash when the
        // effect is off).
        zone.effects.addChargeEnd(zone.player.getFeetX(), zone.player.getFeetY(), radius, Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()), slam, chargeDashPlay);
        chargeDashPlay = null;
        if (slam) {
            for (Monster monster : zone.instance.getMonsters()) {
                if (!monster.isDead() && Math.hypot(monster.getFeetX() - zone.player.getFeetX(),
                        monster.getFeetY() - zone.player.getFeetY()) <= radius) {
                    chargeHit(monster, dash.getTravelled(), new double[]{monster.getFeetX(), monster.getFeetY()}, true);
                }
            }
        }
        if (zone.player.getState() == Creature.State.WALK) {
            zone.player.stop();
        }
        charge.finished = true;
        chargeSkill = null;
        chargeStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: charge over (%s) after %.1f px in %d updates; "
                + "%d pushed and hit, %d hit by the slam", dash.getEnd(), dash.getTravelled(), dash.getUpdates(),
                charge.hits.size(), charge.slamHits.size()));
    }

    // Test hooks: the charge going on or the last one, the uses refused for a way too short, and
    // the clicks on the world made during a charge.
    public Charge getCharge() {
        return charge;
    }

    public int getChargesRefusedShort() {
        return chargesRefusedShort;
    }

    public int getClicksDuringCharge() {
        return zone.clicksDuringCharge;
    }

    // One hit of a charge: the monster, how far the charge had gone, the damage multiplier and the
    // stun threshold reduction (%) of that distance, the hit (null: the attack missed), where the
    // monster stood before and after its push (the same for the slam's hits).
    public record ChargeHit(Monster monster, double travelled, double multiplier, double stunReduction, Damage hit,
                            double fromX, double fromY, double toX, double toY, boolean slam) {
    }

    // What one charge did: its run (Dash), the cursor point it went for, the monsters pushed and hit
    // on the way, the ones hit by the end slam, the monster that stopped it (or null), the updates
    // in the run pose, and where it ended.
    public static final class Charge {
        private final Dash dash;
        private final double targetX;
        private final double targetY;
        private final List<ChargeHit> hits = new java.util.ArrayList<>();
        private final List<ChargeHit> slamHits = new java.util.ArrayList<>();
        private Monster blockedBy;
        private int runUpdates;
        private double endX;
        private double endY;
        private boolean finished;

        Charge(Dash dash, double targetX, double targetY) {
            this.dash = dash;
            this.targetX = targetX;
            this.targetY = targetY;
        }

        boolean wasHit(Monster monster) {
            for (ChargeHit hit : hits) {
                if (hit.monster() == monster) {
                    return true;
                }
            }
            return false;
        }

        public Dash getDash() {
            return dash;
        }

        public double getTargetX() {
            return targetX;
        }

        public double getTargetY() {
            return targetY;
        }

        public List<ChargeHit> getHits() {
            return java.util.Collections.unmodifiableList(hits);
        }

        public List<ChargeHit> getSlamHits() {
            return java.util.Collections.unmodifiableList(slamHits);
        }

        public Monster getBlockedBy() {
            return blockedBy;
        }

        public int getRunUpdates() {
            return runUpdates;
        }

        public double getEndX() {
            return endX;
        }

        public double getEndY() {
            return endY;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    // Where a jump used now would land: {cursor x, cursor y, wanted length, landing length}. The
    // wanted length is the cursor's distance kept between GemType.LEAP_SHORTEST and LEAP_LONGEST; the
    // landing length is that, or (no open ground there) the farthest open point at least
    // LEAP_LANDING_BACK px nearer. Null when no point of the line is open ground.
    double[] leapLanding() {
        double toX = zone.camera.toWorldX(zone.mouse.getX());
        double toY = zone.camera.toWorldY(zone.mouse.getY());
        if (Math.hypot(toX - zone.player.getFeetX(), toY - zone.player.getFeetY()) < 1) {
            // The cursor on the player's feet: the jump goes the way the player faces.
            double angle = Math.toRadians(zone.player.getFacing().degrees());
            toX = zone.player.getFeetX() + Math.cos(angle);
            toY = zone.player.getFeetY() + Math.sin(angle);
        }
        double wanted = Math.max(GemType.LEAP_SHORTEST, Math.min(GemType.LEAP_LONGEST,
                Math.hypot(toX - zone.player.getFeetX(), toY - zone.player.getFeetY())));
        double landed = Dash.landingLength(zone.ground, zone.player.getFeetX(), zone.player.getFeetY(), toX, toY, wanted, ZoneScene.BODY_RADIUS,
                GemType.LEAP_LANDING_BACK, CHARGE_WAY_CHECK);
        return landed <= 0 ? null : new double[]{toX, toY, wanted, landed};
    }

    // Leap Slam: the player jumps toward the cursor, over monsters, totems, rock and water, to the
    // landing point, in LEAP_UPDATES whatever the length. Mana was spent by the use; no cooldown.
    void startLeap(Skill skill, SkillStats stats, double[] landing) {
        Dash dash = Dash.jump(zone.player.getFeetX(), zone.player.getFeetY(), landing[0], landing[1], landing[3], LEAP_UPDATES,
                GemType.LEAP_ARC);
        // The game's leap effect (leapslam rig.ao) at the player's feet as the jump starts (spec 090).
        leapTakeoff = zone.effects.addLeapTakeoff(zone.player.getFeetX(), zone.player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        zone.player.startDash(dash);
        leapSkill = skill;
        leapStats = stats;
        leap = new Leap(dash, landing[0], landing[1], landing[2], landing[3] < landing[2] - 1e-9);
        zone.hasTarget = false;
        zone.route = null;
        zone.attackTarget = null;
        zone.pickingUp = null;
        // The table's cast time and extra weapon time are not used by the jump (spec 058): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s jump of %.0f px (wanted %.0f) in %d updates "
                        + "(cast time %d ms and +%d ms weapon attack time in the tables, not used)",
                skill.getType().getDisplayName(), landing[3], landing[2], LEAP_UPDATES, GemType.LEAP_CAST_TIME_MILLIS,
                GemType.LEAP_EXTRA_ATTACK_TIME_MILLIS));
    }

    // One update of the jump going on: the player moves along its line, over everything; nothing on
    // the way stops it (only death does). Clicks and skill keys do nothing meanwhile.
    void updateLeap() {
        Dash dash = zone.player.getDash();
        zone.hasTarget = false;
        zone.route = null;
        zone.attackTarget = null;
        zone.pickingUp = null;
        if (zone.player.isDead()) {
            dash.stop(Dash.End.INTERRUPTED);
            zone.player.endDash();
            leap.finished = true;
            leapSkill = null;
            leapStats = null;
            return;
        }
        dash.take(zone.player, dash.next(zone.player, zone.ground, ZoneScene.BODY_RADIUS));
        leap.runUpdates += zone.player.getState() == Creature.State.WALK ? 1 : 0;
        leap.highestLift = Math.max(leap.highestLift, zone.player.getLift());
        if (dash.getUpdates() == LEAP_UPDATES / 2) {
            leap.middleLift = zone.player.getLift();
        }
        if (dash.isOver()) {
            landLeap();
        }
    }

    // The landing: a monster the player would land on is pushed out to GemType.LEAP_PUSH_OUT px, then
    // every living monster within the slam's radius takes one hit of the skill's numbers through the
    // usual hit path (the attack roll, armour, the stun roll, bleeding). One on full life before the
    // hit is always stunned by a damaging hit, for (1 + the level's bonus / 100) times the usual stun;
    // every one in the radius but a unique is knocked back away from the landing point to
    // LEAP_KNOCKBACK_PAST px past the radius. Barrels in the radius break.
    void landLeap() {
        Dash dash = zone.player.getDash();
        zone.player.endDash();
        double x = zone.player.getFeetX();
        double y = zone.player.getFeetY();
        leap.endX = x;
        leap.endY = y;
        double radius = leapRadius(leapStats);
        // The file's landing part at the landing point (rig.ao: its whole effect again), the takeoff's ended; or the
        // old flash when the effect is off.
        zone.effects.addLeapSlam(x, y, radius, Math.atan2(dash.getDirectionY(), dash.getDirectionX()), leapTakeoff);
        leapTakeoff = null;
        for (Monster monster : zone.instance.getMonsters()) {
            if (!monster.isDead() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < GemType.LEAP_PUSH_OUT) {
                double[] from = {monster.getFeetX(), monster.getFeetY()};
                pushOut(monster, dash, x, y);
                leap.pushedOut.add(new LeapPush(monster, from[0], from[1], monster.getFeetX(), monster.getFeetY()));
            }
        }
        double stunTimes = 1 + leapStats.fullLifeStunBonus / 100;
        for (Monster monster : zone.instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
            if (monster.isDead() || distance > radius) {
                continue;
            }
            double fromX = monster.getFeetX();
            double fromY = monster.getFeetY();
            boolean full = monster.isOnFullLife();
            Damage hit = null;
            boolean stunned = false;
            if (hits(monster, leapSkill.getTags())) {
                double lifeBefore = monster.getLife();
                hit = leapStats.rollHit(zone.damageRandom);
                hitMonster(monster, hit, leapStats);
                if (full && monster.getLife() < lifeBefore && !monster.isDead()) {
                    stunned = monster.stunFor(stunTimes);
                }
            }
            if (!monster.isDead() && !monster.isUnique()) {
                knockBack(monster, x, y, radius + GemType.LEAP_KNOCKBACK_PAST);
            }
            leap.hits.add(new LeapHit(monster, distance, full, hit, stunned, fromX, fromY, monster.getFeetX(),
                    monster.getFeetY()));
        }
        zone.hitBarrelsInFront(radius, 0, 0, leapStats.rollHit(zone.damageRandom), false);
        if (zone.player.getState() == Creature.State.WALK) {
            zone.player.stop();
        }
        leap.finished = true;
        leapSkill = null;
        leapStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: leap over after %.1f px in %d updates; %d pushed "
                + "out, %d in the slam's %.0f px", dash.getTravelled(), dash.getUpdates(), leap.pushedOut.size(),
                leap.hits.size(), radius));
    }

    // Leap Slam's slam radius for a use's numbers: 15 units, grown by the area multiplier's square
    // root (Increased Area of Effect).
    public static double leapRadius(SkillStats stats) {
        return GemType.LEAP_RADIUS * Math.sqrt(stats.areaMultiplier);
    }

    // Moves a monster the player lands on out to GemType.LEAP_PUSH_OUT px from the landing point:
    // straight away from it, or (one right on the point) off the jump's line to a side; the other way
    // when that place is not open ground (it stays where it is when neither is).
    void pushOut(Monster monster, Dash dash, double x, double y) {
        double dx = monster.getFeetX() - x;
        double dy = monster.getFeetY() - y;
        double distance = Math.hypot(dx, dy);
        double awayX;
        double awayY;
        if (distance < 1) {
            int side = pushSide = -pushSide;
            awayX = -dash.getDirectionY() * side;
            awayY = dash.getDirectionX() * side;
        } else {
            awayX = dx / distance;
            awayY = dy / distance;
        }
        for (int way : new int[]{1, -1}) {
            double toX = x + awayX * way * GemType.LEAP_PUSH_OUT;
            double toY = y + awayY * way * GemType.LEAP_PUSH_OUT;
            if (zone.ground.canStandAt(toX, toY, MONSTER_RADIUS)) {
                monster.placeAt(toX, toY);
                return;
            }
        }
    }

    // Moves a monster straight away from (x, y) until it is `to` px from it, at most GemType.LEAP_RADIUS
    // px in all, stopping at the last open point before rock or deep water (checked every
    // CHARGE_PUSH_CHECK px).
    void knockBack(Monster monster, double x, double y, double to) {
        double dx = monster.getFeetX() - x;
        double dy = monster.getFeetY() - y;
        double distance = Math.hypot(dx, dy);
        if (distance >= to) {
            return;
        }
        double awayX = distance < 1e-6 ? 1 : dx / distance;
        double awayY = distance < 1e-6 ? 0 : dy / distance;
        double move = Math.min(to - distance, GemType.LEAP_RADIUS);
        double open = 0;
        for (double along = CHARGE_PUSH_CHECK; along < move + CHARGE_PUSH_CHECK; along += CHARGE_PUSH_CHECK) {
            double at = Math.min(along, move);
            if (!zone.ground.canStandAt(monster.getFeetX() + awayX * at, monster.getFeetY() + awayY * at, MONSTER_RADIUS)) {
                break;
            }
            open = at;
        }
        monster.placeAt(monster.getFeetX() + awayX * open, monster.getFeetY() + awayY * open);
    }

    // Test hooks: the jump going on or the last one, and the uses refused for want of open ground to land on.
    public Leap getLeap() {
        return leap;
    }

    public int getLeapsRefused() {
        return leapsRefused;
    }

    // One monster in a leap's slam: how far from the landing point it stood when the slam came, whether
    // it was on full life, the hit (null: the attack missed), whether the full-life rule stunned it,
    // and where it stood before and after the knock back.
    public record LeapHit(Monster monster, double distance, boolean fullLife, Damage hit, boolean stunned,
                          double fromX, double fromY, double toX, double toY) {
    }

    // One monster pushed out from under the landing point: where it stood before and after.
    public record LeapPush(Monster monster, double fromX, double fromY, double toX, double toY) {
    }

    // What one jump did: its Dash, the cursor point and the length it went for, whether the landing was
    // moved back (no open ground at the wanted point), the monsters pushed out and slammed, the
    // updates in the run pose, the lift at the middle and the highest, and where it landed.
    public static final class Leap {
        private final Dash dash;
        private final double targetX;
        private final double targetY;
        private final double wanted;
        private final boolean landingMoved;
        private final List<LeapHit> hits = new java.util.ArrayList<>();
        private final List<LeapPush> pushedOut = new java.util.ArrayList<>();
        private int runUpdates;
        private double middleLift;
        private double highestLift;
        private double endX;
        private double endY;
        private boolean finished;

        Leap(Dash dash, double targetX, double targetY, double wanted, boolean landingMoved) {
            this.dash = dash;
            this.targetX = targetX;
            this.targetY = targetY;
            this.wanted = wanted;
            this.landingMoved = landingMoved;
        }

        public Dash getDash() {
            return dash;
        }

        public double getTargetX() {
            return targetX;
        }

        public double getTargetY() {
            return targetY;
        }

        public double getWanted() {
            return wanted;
        }

        public boolean isLandingMoved() {
            return landingMoved;
        }

        public List<LeapHit> getHits() {
            return java.util.Collections.unmodifiableList(hits);
        }

        public List<LeapPush> getPushedOut() {
            return java.util.Collections.unmodifiableList(pushedOut);
        }

        public int getRunUpdates() {
            return runUpdates;
        }

        public double getMiddleLift() {
            return middleLift;
        }

        public double getHighestLift() {
            return highestLift;
        }

        public double getEndX() {
            return endX;
        }

        public double getEndY() {
            return endY;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    // Vigilant Strike: a use whose strike hit at least one monster Fortifies the player once,
    // however many it hit (Ancestral Call's extra strikes); a miss or a swing at nothing gives none.
    void fortifyIfStruck(SkillStats stats) {
        lastUseFortified = false;
        if (stats.fortifyMillis <= 0) {
            return;
        }
        for (Struck struck : lastStruck) {
            if (struck.hit() != null) {
                zone.player.fortify(stats.fortifyMillis);
                lastUseFortified = true;
                return;
            }
        }
    }

    // Test hook: whether the last strike use Fortified the player.
    public boolean didLastUseFortify() {
        return lastUseFortified;
    }

    // Ancestral Call's extra strikes: the nearest other living monsters at least
    // SPIRIT_STRIKE_MIN_DISTANCE and at most SPIRIT_STRIKE_RANGE from the player (any side),
    // as many as the skill's spirit strikes. Each rolls its own hit chance and damage, with
    // the skill's numbers (its less damage included); no extra mana or time.
    void spiritStrikes(Monster main, SkillStats stats, Set<SkillTag> tags) {
        java.util.List<Monster> near = new java.util.ArrayList<>();
        for (Monster monster : zone.instance.getMonsters()) {
            double distance = distanceToPlayer(monster);
            if (monster != main && !monster.isDead() && distance >= GemType.SPIRIT_STRIKE_MIN_DISTANCE
                    && distance <= GemType.SPIRIT_STRIKE_RANGE) {
                near.add(monster);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(this::distanceToPlayer));
        for (Monster monster : near.subList(0, Math.min(stats.spiritStrikes, near.size()))) {
            zone.effects.addStrikeMark(monster.getFeetX(), monster.getFeetY(), true);
            if (hits(monster, tags)) {
                Damage hit = stats.rollHit(zone.damageRandom);
                hitMonster(monster, hit, stats);
                lastStruck.add(new Struck(monster, hit, true));
            } else {
                lastStruck.add(new Struck(monster, null, true));
            }
        }
    }

    // Melee Splash: around each monster the swing hit (the main target, then Ancestral Call's extra
    // ones), every other living monster within the splash radius of it (centre: that monster) is hit
    // once by the same swing for the splash's less damage. Each rolls its own hit chance and damage;
    // a monster the swing struck itself, or one already splashed, is not splashed again. No extra
    // mana or time: it is part of the same release.
    void splash(SkillStats stats, Set<SkillTag> tags) {
        SkillStats splashStats = stats.withDamageTimes(1 + stats.splashDamage / 100);
        java.util.Set<Monster> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Struck struck : lastStruck) {
            done.add(struck.monster());
        }
        for (Struck struck : List.copyOf(lastStruck)) {
            Monster centre = struck.monster();
            if (struck.hit() == null) {
                continue;
            }
            // The game's splash effect at the struck monster's feet (MeleeSplashArt), whatever it splashes.
            zone.effects.addSplash(centre.getFeetX(), centre.getFeetY());
            for (Monster monster : zone.instance.getMonsters()) {
                if (monster.isDead() || done.contains(monster)) {
                    continue;
                }
                double distance = Math.hypot(monster.getFeetX() - centre.getFeetX(), monster.getFeetY() - centre.getFeetY());
                if (distance > stats.splashRadius) {
                    continue;
                }
                done.add(monster);
                Damage hit = null;
                if (hits(monster, tags)) {
                    hit = splashStats.rollHit(zone.damageRandom);
                    hitMonster(monster, hit, splashStats);
                }
                lastSplashed.add(new Splashed(monster, centre, distance, hit));
            }
        }
    }

    // Test hook: the monsters the last strike use splashed (Melee Splash), in order.
    public java.util.List<Splashed> getLastSplashed() {
        return lastSplashed;
    }

    // Test hook: Melee Splash's effect plays going on (MeleeSplashArt).
    public int countSplashPlays() {
        return zone.effects.countSplashPlays();
    }

    // Test hook: the numbers of the last skill use that started a cast or swing (after its supports'
    // use-time changes, such as Arcane Surge's more damage), or null.
    public SkillStats getLastUseStats() {
        return pendingStats;
    }

    // Test hook: the skill uses refused because the life was not above a Lifetap skill's cost.
    public int getRefusedNoLife() {
        return refusedNoLife;
    }

    // One monster splashed by a strike: the monster struck at the centre, how far from it, and the
    // hit (null: the hit missed).
    public record Splashed(Monster monster, Monster around, double distance, Damage hit) {
    }

    double distanceToPlayer(Monster monster) {
        return Math.hypot(monster.getFeetX() - zone.player.getFeetX(), monster.getFeetY() - zone.player.getFeetY());
    }

    // A hit of a skill on a monster: its damage, then (Chance to Bleed) the roll to make it
    // bleed, once per hit, for a hit with physical damage. The bleed deals 70% of the hit's
    // physical part per second, times the skill's bleeding multipliers (Monster.bleed).
    void hitMonster(Monster monster, Damage hit, SkillStats stats) {
        // Hallowing Flame: an attack hit (the player's or an armament's, not a spell's) uses up the monster's flame and
        // gains GemType.HALLOWING_FLAME_FIRE_PERCENT of its physical damage after armour as extra fire, which the
        // monster's fire resistance then lowers as any fire (Monster.takeHit).
        lastHallowExtraFire = 0;
        if (stats.attack && monster.consumeHallowingFlame()) {
            lastHallowExtraFire = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * monster.physicalAfterDefences(hit);
            hit = new Damage(hit.physical(), hit.fire() + lastHallowExtraFire, hit.cold(), hit.lightning(), hit.chaos());
            flamesConsumed++;
        }
        // What a poison takes its share of: the hit's physical and chaos parts as dealt (after armour and chaos
        // resistance), measured before the hit changes the monster.
        double poisonBase = stats.poisonChance > 0
                ? monster.physicalAfterDefences(hit) + monster.chaosAfterResistance(hit) : 0;
        damage(monster, hit, stats.stunThresholdReduction);
        // Prismatic Burst Support: every hit of the supported attack triggers its spell at the monster hit (its cooldown
        // allowing); the spell's own hits go through damage, not here, so a burst never triggers another.
        if (stats.prismaticBurstLevel > 0) {
            triggerPrismaticBurst(monster, stats.prismaticBurstLevel);
        }
        lastHitPoisoned = false;
        // Chance to Poison (Viper Strike's 60 %, the support's 40 %): rolled on every hit with physical or chaos
        // damage; a poison adds a stack of Monster.POISON_SHARE_PER_SECOND of that damage a second (Monster.poison).
        if (poisonBase > 0 && !monster.isDead()) {
            lastHitPoisoned = forcedPoisonRoll != null ? forcedPoisonRoll
                    : zone.damageRandom.nextDouble() * 100 < stats.poisonChance;
            if (lastHitPoisoned) {
                monster.poison(Monster.POISON_SHARE_PER_SECOND * poisonBase, stats.poisonSeconds);
            }
        }
        lastHitBled = false;
        lastHitIgnited = false;
        lastIgniteTook = false;
        // Chance to Ignite (Burning Arrow's 25 %): rolled on every hit that deals fire damage; the ignite burns
        // Monster.IGNITE_SHARE_PER_SECOND of the hit's fire damage a second (Monster.ignite).
        if (stats.igniteChance > 0 && hit.fire() > 0 && !monster.isDead()) {
            lastHitIgnited = forcedIgniteRoll != null ? forcedIgniteRoll
                    : zone.damageRandom.nextDouble() * 100 < stats.igniteChance;
            if (lastHitIgnited) {
                lastIgniteTook = monster.ignite(Monster.IGNITE_SHARE_PER_SECOND * hit.fire());
            }
        }
        if (stats.bleedChance <= 0 || hit.physical() <= 0 || monster.isDead()) {
            return;
        }
        boolean bleeds = forcedBleedRoll != null ? forcedBleedRoll : zone.damageRandom.nextDouble() * 100 < stats.bleedChance;
        if (bleeds) {
            lastHitBled = true;
            monster.bleed(Monster.BLEED_SHARE_PER_SECOND * hit.physical() * stats.bleedMultiplier);
        }
    }

    // Every bleeding monster loses life; a bleed can kill (a kill as any other). Its damage
    // shows as a floating number once a second; drops of blood fall from it.
    void updateBleeding() {
        int flamed = 0;
        for (Monster monster : zone.instance.getMonsters()) {
            // Hallowing Flame's time runs down (a debuff, not damage over time: it deals nothing by itself).
            monster.updateHallowingFlame();
            if (monster.hasHallowingFlame()) {
                flamed++;
            }
            if (monster.isBleeding()) {
                boolean wasAlive = !monster.isDead();
                monster.updateBleed();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
                if (monster.isBleeding() && zone.isNearScreen(monster) && zone.damageRandom.nextInt(DRIP_EVERY) == 0) {
                    zone.effects.addDrip(monster.getFeetX() + zone.damageRandom.nextInt(25) - 12,
                            monster.getFeetY() - 25 - zone.damageRandom.nextInt(45), monster.getFeetY());
                }
            }
            double shown = monster.takeBleedNumber();
            if (shown > 0 && zone.isNearScreen(monster)) {
                zone.effects.addNumber(monster.getFeetX(), monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(shown))));
            }
            // Ignite: the second damage over time, burning as the bleed bleeds (a kill as any other).
            if (monster.isIgnited()) {
                boolean wasAlive = !monster.isDead();
                monster.updateIgnite();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
            }
            double burned = monster.takeIgniteNumber();
            if (burned > 0 && zone.isNearScreen(monster)) {
                zone.effects.addNumber(monster.getFeetX() + (monster.isBleeding() ? IGNITE_NUMBER_GAP : 0),
                        monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(burned))), IGNITE_TEXT);
            }
            // Poison: the stacks' summed damage, as the bleed's (a kill as any other), its number in green on the
            // other side of the bleed's.
            if (monster.isPoisoned()) {
                boolean wasAlive = !monster.isDead();
                monster.updatePoison();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
            }
            double poisoned = monster.takePoisonNumber();
            if (poisoned > 0 && zone.isNearScreen(monster)) {
                zone.effects.addNumber(monster.getFeetX() - (monster.isBleeding() ? IGNITE_NUMBER_GAP : 0),
                        monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(poisoned))), POISON_TEXT);
            }
        }
        peakFlamed = Math.max(peakFlamed, flamed);
    }

    // How far beside the monster an armament appears (px, toward the player, the second one on the other side),
    // and how close it stays to the player while it has no target. The look only.
    static final double ARMAMENT_GAP = 55;
    static final double ARMAMENT_WAIT_GAP = 70;
    // A dead target's replacement: the nearest living monster within this distance of it (px, spec 103).
    static final double ARMAMENT_RETARGET_RADIUS = 400;

    // After a strike's hit lands on its target (release, strikeUseOnce): Hallow Support's flame on the monster (the
    // hit that inflicts it has already been dealt, so it does not use it up), and Holy Strike's armament.
    void afterStrikeHit(Monster target, SkillStats stats) {
        if (stats.hallowingFlameMillis > 0 && !target.isDead()) {
            target.inflictHallowingFlame(stats.hallowingFlameMillis);
            flamesInflicted++;
            // Its look on the monster (spec 108): a new play, or the one it has goes on.
            zone.effects.addHallowingFlame(target);
        }
        if (stats.armamentLimit > 0) {
            zone.holyStrikeTarget = target;
            summonArmament(target, stats);
        }
    }

    // Holy Strike's hit summons a copy of the main-hand weapon next to the monster: past the limit the oldest standing
    // one is taken away first. Its numbers are made now, once: the strike's with the minion damage change
    // (active_skill_minion_damage_+%_final), no flame and no summon of its own. No weapon of the allowed classes: none.
    void summonArmament(Monster target, SkillStats stats) {
        Item weapon = zone.player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null || weapon.getBase().getAttackTimeMillis() <= 0
                || !GemType.HOLY_STRIKE.allowsWeaponClass(zone.player.getWeaponClass())) {
            return;
        }
        int standing = countArmaments();
        for (int i = 0; i < zone.armaments.size() && standing >= stats.armamentLimit; i++) {
            if (zone.armaments.get(i).isActive()) {
                zone.armaments.get(i).remove();
                standing--;
            }
        }
        SkillStats armamentStats = stats.withDamageTimes(1 + stats.armamentDamagePercent / 100);
        armamentStats.hallowingFlameMillis = 0;
        armamentStats.armamentLimit = 0;
        armamentStats.prismaticBurstLevel = 0;
        double reach = (zone.player.getReachUnits() + stats.armamentReachUnits) * Player.PIXELS_PER_UNIT;
        // Beside the monster on the player's side, turned a little left or right so two don't stand on each other.
        double dx = zone.player.getFeetX() - target.getFeetX();
        double dy = zone.player.getFeetY() - target.getFeetY();
        double length = Math.hypot(dx, dy);
        double towardX = length > 0 ? dx / length : 0;
        double towardY = length > 0 ? dy / length : 1;
        double side = armamentsMade % 2 == 0 ? 1 : -1;
        double angle = Math.atan2(towardY, towardX) + side * Math.toRadians(60);
        armamentsMade++;
        HolyArmament armament = new HolyArmament(armamentsMade, weapon.getBase(), armamentStats, reach,
                1000 / stats.usesPerSecond, GemType.HOLY_STRIKE_DURATION_MILLIS,
                target.getFeetX() + Math.cos(angle) * ARMAMENT_GAP, target.getFeetY() + Math.sin(angle) * ARMAMENT_GAP);
        zone.armaments.add(armament);
        // The game's summon and standing effects on it (HolyStrikeArt, spec 106).
        zone.effects.addArmamentSummon(armament);
        peakArmaments = Math.max(peakArmaments, countArmaments());
    }

    // Every armament: its time runs down; a standing one walks to the target (or stays by the player without one)
    // and attacks it when its timer is ready. Those whose fade is over are let go.
    void updateArmaments() {
        if (zone.armaments.isEmpty()) {
            return;
        }
        Monster target = armamentTarget();
        double speed = zone.player.getSpeed();
        for (int i = 0; i < zone.armaments.size(); i++) {
            HolyArmament armament = zone.armaments.get(i);
            armament.update();
            if (!armament.isActive()) {
                continue;
            }
            if (target == null) {
                armament.walkToward(zone.player.getFeetX(), zone.player.getFeetY(), speed, ARMAMENT_WAIT_GAP);
            } else if (!armament.reaches(target)) {
                armament.walkToward(target.getFeetX(), target.getFeetY(), speed, ARMAMENT_GAP);
            } else if (armament.isReady()) {
                armament.swingAt(target);
                armamentAttack(armament, target);
            }
        }
        for (int i = zone.armaments.size() - 1; i >= 0; i--) {
            if (zone.armaments.get(i).isGone()) {
                zone.armaments.remove(i);
            }
        }
    }

    // The armaments' target: the monster the player last hit with Holy Strike; if it is dead, the nearest living
    // monster within ARMAMENT_RETARGET_RADIUS of it (it becomes the target), else none.
    Monster armamentTarget() {
        if (zone.holyStrikeTarget == null || !zone.holyStrikeTarget.isDead()) {
            return zone.holyStrikeTarget;
        }
        Monster best = null;
        double bestDistance = ARMAMENT_RETARGET_RADIUS;
        for (Monster monster : zone.instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - zone.holyStrikeTarget.getFeetX(),
                    monster.getFeetY() - zone.holyStrikeTarget.getFeetY());
            if (!monster.isDead() && distance <= bestDistance) {
                bestDistance = distance;
                best = monster;
            }
        }
        if (best != null) {
            zone.holyStrikeTarget = best;
        }
        return best;
    }

    // One armament attack: an attack hit, rolled with the player's accuracy against the monster's evasion, then the
    // armament's numbers through hitMonster (a kill is the player's: rewardKill).
    void armamentAttack(HolyArmament armament, Monster target) {
        armamentAttacks++;
        if (!hits(target, ATTACK_TAGS)) {
            armamentMisses++;
            return;
        }
        lastArmamentHit = armament.getStats().rollHit(zone.damageRandom);
        hitMonster(target, lastArmamentHit, armament.getStats());
    }

    // The player's death: every standing armament stops and fades (also a test hook: the capture scenarios start a
    // test over with none).
    public void removeArmaments() {
        for (int i = 0; i < zone.armaments.size(); i++) {
            zone.armaments.get(i).remove();
        }
    }

    // Test hooks for Holy Strike's armaments: those standing now, every one still drawn (oldest first), the most
    // standing at once since the zone began (and starting that count over), the armaments made, their attacks and
    // misses, the last hit one rolled, and their target.
    public int countArmaments() {
        int standing = 0;
        for (int i = 0; i < zone.armaments.size(); i++) {
            if (zone.armaments.get(i).isActive()) {
                standing++;
            }
        }
        return standing;
    }

    public List<HolyArmament> getArmaments() {
        return List.copyOf(zone.armaments);
    }

    public int getPeakArmaments() {
        return peakArmaments;
    }

    public void resetPeaks() {
        peakArmaments = countArmaments();
        peakFlamed = 0;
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

    public Monster getArmamentTarget() {
        return zone.holyStrikeTarget;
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

    // Test hook: one armament's hit on a monster through its own path (hit roll with the player's accuracy, then
    // hitMonster); the hit rolled, or null on a miss.
    public Damage armamentHitOnce(HolyArmament armament, Monster monster) {
        int misses = armamentMisses;
        armamentAttack(armament, monster);
        return armamentMisses > misses ? null : lastArmamentHit;
    }

    // One roll a thrown weapon made on a monster: the weapon's id, the zone update and the weapon's age it happened
    // on, whether the weapon was on its way back, and the hit (null: it missed, no number shown, it flew on).
    public record ThrowHit(int throwId, Monster monster, int update, int age, boolean returning, Damage hit) {
    }

    // One Prismatic Burst: the monster it was centred on, the element chosen, its radius, the zone time (ms), and each
    // monster it hit with the damage rolled for it (before the monster's resistances) and the life that cost it.
    public record Burst(Monster centre, PrismaticBurst.Element element, double radius, double millis,
                        List<Monster> hit, List<Damage> rolled, List<Double> lifeLost) {
    }

    // The zone's clock: updates since it began, in milliseconds.
    double zoneMillis() {
        return zone.updateCount * 1000.0 / ZoneScene.UPDATES_PER_SECOND;
    }

    // Spectral Throw's use: one spectral copy of the main-hand weapon per projectile (one without Multiple
    // Projectiles, fanned as the Fireball's otherwise) leaves the player's hand toward the aim, out to the cursor or
    // SpectralThrow.RANGE, whichever is nearer. The use was refused before (unmetWeaponLine) without a weapon of the
    // gem's classes.
    void throwWeapons(double angle, SkillStats stats) {
        Item weapon = zone.player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null) {
            return;
        }
        double distance = Math.max(SpectralThrow.SPEED, Math.min(SpectralThrow.RANGE, Math.hypot(zone.aimX, zone.aimY)));
        double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
        for (int i = 0; i < stats.projectiles; i++) {
            double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
            throwsMade++;
            SpectralThrow thrown = new SpectralThrow(throwsMade, weapon.getBase(), stats, zone.player.getFeetX(),
                    zone.player.getFeetY(), angle + offset, distance, zone.player.getThrowReleaseLift());
            zone.thrownWeapons.add(thrown);
            // Its effect (spec 112): the look only, riding on it until it vanishes (no actor, no collision).
            zone.effects.addThrowFlight(thrown);
        }
        peakThrown = Math.max(peakThrown, zone.thrownWeapons.size());
    }

    // Every thrown weapon flies one update; each living monster it touches that it may hit now (not rolled against in
    // the last 225 ms) takes an attack roll; one back at the player is gone.
    void updateThrownWeapons() {
        for (int i = zone.thrownWeapons.size() - 1; i >= 0; i--) {
            SpectralThrow thrown = zone.thrownWeapons.get(i);
            thrown.update(zone.map, zone.player.getFeetX(), zone.player.getFeetY());
            if (thrown.isOver()) {
                keepLast(throwsReturned, new int[]{thrown.getId(), thrown.getAge(), thrown.getTurnAge()});
                zone.thrownWeapons.remove(i);
                continue;
            }
            for (Monster monster : zone.instance.getMonsters()) {
                if (!monster.isDead() && thrown.touches(monster) && thrown.canHit(monster)) {
                    thrown.remember(monster);
                    throwHit(thrown, monster);
                }
            }
        }
    }

    // A thrown weapon reaching a monster: an attack, so it rolls against the monster's evasion; a miss deals nothing and
    // shows no number (the weapon flies on). A hit is the skill's hit (hitMonster: armour, then Prismatic Burst).
    void throwHit(SpectralThrow thrown, Monster monster) {
        Damage hit = null;
        if (hits(monster, ATTACK_TAGS)) {
            hit = thrown.getStats().rollHit(zone.damageRandom);
            hitMonster(monster, hit, thrown.getStats());
            // The impact's effect at its feet (spec 112), only for a hit that lands.
            zone.effects.addThrowImpact(monster.getFeetX(), monster.getFeetY(), thrown.getHeading());
        }
        keepLast(throwHits, new ThrowHit(thrown.getId(), monster, zone.updateCount, thrown.getAge(), thrown.isReturning(), hit));
    }

    // The test logs keep only their last THROW_LOG_LIMIT entries, so a long game does not fill them up.
    static final int THROW_LOG_LIMIT = 2000;

    static <T> void keepLast(List<T> log, T entry) {
        if (log.size() >= THROW_LOG_LIMIT) {
            log.remove(0);
        }
        log.add(entry);
    }

    // Prismatic Burst at the monster a supported attack hit: refused while its cooldown runs (one stored use, the
    // level's Cooldown since the last burst); else it chooses its element by the player's attributes and hits every
    // living monster in its radius once with that element's damage. A spell: it never misses, armour does not touch
    // it (Monster.takeHit lowers only physical damage with armour), each monster's resistance to the element does; it
    // costs no mana, and its kills are the player's (damage, rewardKill).
    void triggerPrismaticBurst(Monster target, int level) {
        GemLevels.BurstRow row = GemLevels.burst(GemType.PRISMATIC_BURST, level);
        if (row == null) {
            return;
        }
        double now = zoneMillis();
        if (now - lastBurstMillis < row.cooldownMillis()) {
            burstsOnCooldown++;
            return;
        }
        lastBurstMillis = now;
        burstsTriggered++;
        Stats stats = zone.player.getStats();
        PrismaticBurst.Element element = forcedBurstElement != null ? forcedBurstElement
                : PrismaticBurst.chooseElement(zone.damageRandom, stats.get(Stat.STRENGTH), stats.get(Stat.DEXTERITY),
                stats.get(Stat.INTELLIGENCE));
        Stat elementDamage = element == PrismaticBurst.Element.FIRE ? Stat.FIRE_DAMAGE
                : element == PrismaticBurst.Element.COLD ? Stat.COLD_DAMAGE : Stat.LIGHTNING_DAMAGE;
        double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, elementDamage, Stat.ELEMENTAL_DAMAGE, Stat.AREA_DAMAGE);
        double radius = PrismaticBurst.radius(row);
        double x = target.getFeetX();
        double y = target.getFeetY();
        List<Monster> hit = new java.util.ArrayList<>();
        List<Damage> rolled = new java.util.ArrayList<>();
        List<Double> lost = new java.util.ArrayList<>();
        for (Monster monster : zone.instance.getMonsters()) {
            if (monster.isDead() || Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) > radius) {
                continue;
            }
            Damage damage = PrismaticBurst.roll(row, element, zone.damageRandom, multiplier);
            double before = monster.getLife();
            damage(monster, damage);
            hit.add(monster);
            rolled.add(damage);
            lost.add(before - monster.getLife());
        }
        lastBurst = new Burst(target, element, radius, now, hit, rolled, lost);
        // The chosen element's effect at the hit monster's feet (the look only: no actor, no collision).
        zone.effects.addPrismaticBurst(element, x, y);
        peakBurstPlays = Math.max(peakBurstPlays, zone.effects.getBurstPlays().size());
    }

    // Test hooks for Spectral Throw: the weapons in flight (oldest first), the throws made, the most in the air at once
    // (and starting that count over), each roll on a monster, and each weapon that came back ({id, updates of flight,
    // update it turned}).
    public List<SpectralThrow> getThrownWeapons() {
        return List.copyOf(zone.thrownWeapons);
    }

    public int getThrowsMade() {
        return throwsMade;
    }

    public int getPeakThrown() {
        return peakThrown;
    }

    public List<ThrowHit> getThrowHits() {
        return List.copyOf(throwHits);
    }

    public List<int[]> getThrowsReturned() {
        return List.copyOf(throwsReturned);
    }

    // Starts the peaks and the logs of the thrown weapons and bursts over (a capture scenario's next test).
    public void resetThrowAndBurstLogs() {
        peakThrown = zone.thrownWeapons.size();
        peakBurstPlays = zone.effects.getBurstPlays().size();
        throwHits.clear();
        throwsReturned.clear();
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

    public int countBurstPlays() {
        return zone.effects.getBurstPlays().size();
    }

    public Burst getLastBurst() {
        return lastBurst;
    }

    public double getLastBurstMillis() {
        return lastBurstMillis;
    }

    public double getZoneMillis() {
        return zoneMillis();
    }

    public void readyPrismaticBurst() {
        lastBurstMillis = Double.NEGATIVE_INFINITY;
    }

    public void forceBurstElement(PrismaticBurst.Element element) {
        forcedBurstElement = element;
    }

    // Test hook: one supported attack hit on a monster through the thrown weapon's own path (the attack roll, then
    // hitMonster, which triggers the burst); the hit rolled, or null on a miss.
    public Damage throwHitOnce(Monster monster, SkillStats stats) {
        if (!hits(monster, ATTACK_TAGS)) {
            return null;
        }
        Damage hit = stats.rollHit(zone.damageRandom);
        hitMonster(monster, hit, stats);
        return hit;
    }

    // Test hooks: every poison roll of the player's hits succeeds (true), fails (false), or is rolled (null); and
    // whether the last hit's roll poisoned.
    public void forcePoisonRolls(Boolean poison) {
        forcedPoisonRoll = poison;
    }

    public boolean didLastHitPoison() {
        return lastHitPoisoned;
    }

    // An arrow reaching a monster (SkillEffects): an attack's hit, so it rolls against the monster's evasion; a
    // miss deals nothing, shows no number, and the arrow flies on (false). A hit is a skill's hit (hitMonster:
    // its damage, then its ignite roll).
    boolean hitByArrow(Monster monster, Damage hit, SkillStats stats) {
        if (!hits(monster, ATTACK_TAGS)) {
            arrowMisses++;
            return false;
        }
        arrowHits++;
        hitMonster(monster, hit, stats);
        return true;
    }

    static final Set<SkillTag> ATTACK_TAGS = Set.of(SkillTag.ATTACK);

    // Test hooks: every ignite roll of the player's hits succeeds (true), fails (false), or is rolled (null);
    // whether the last hit's roll ignited, and whether that ignite took (not a weaker one ignored).
    public void forceIgniteRolls(Boolean ignite) {
        forcedIgniteRoll = ignite;
    }

    public boolean didLastHitIgnite() {
        return lastHitIgnited;
    }

    public boolean didLastIgniteTake() {
        return lastIgniteTook;
    }

    // Test hook: one hit of a skill's numbers on a monster through the same path as an arrow's (its hit roll
    // against the monster's evasion, then hitMonster); the hit rolled, or null on a miss.
    public Damage arrowHitOnce(Monster monster, SkillStats stats) {
        Damage hit = stats.rollHit(zone.damageRandom);
        return hitByArrow(monster, hit, stats) ? hit : null;
    }

    // A hit Steelskin's guard took part of: the absorbed part rises in blue-grey over the
    // player's head, and the life it still cost in red beside it (none when all was absorbed).
    void showGuardedHits() {
        for (double[] hit : zone.player.takeGuardedHits()) {
            double y = zone.player.getFeetY() - zone.player.getHeadHeight() - 30;
            boolean lost = hit[1] > 0;
            zone.effects.addNumber(zone.player.getFeetX() - (lost ? GUARD_NUMBER_GAP : 0), y,
                    String.valueOf(Math.max(1, Math.round(hit[0]))), ABSORBED_TEXT);
            if (lost) {
                zone.effects.addNumber(zone.player.getFeetX() + GUARD_NUMBER_GAP, y,
                        String.valueOf(Math.max(1, Math.round(hit[1]))), LIFE_LOST_TEXT);
            }
        }
    }

    // Test hooks: every bleed roll of the player's hits succeeds (true), fails (false), or is
    // rolled (null); the random source of hits and rolls starts over from a seed; one hit of a
    // skill's numbers on a monster, through the same path as a use (no hit chance roll), true
    // if its bleed roll succeeded.
    public void forceBleedRolls(Boolean bleed) {
        forcedBleedRoll = bleed;
    }

    public void seedDamageRandom(long seed) {
        zone.damageRandom.setSeed(seed);
    }

    // Test hook: every random source of the zone (hits, drops, barrels and chests, the skills'
    // effects) starts over from one seed, so a scripted run repeats.
    public void seedRandoms(long seed) {
        zone.damageRandom.setSeed(seed);
        dropRandom.setSeed(seed + 1);
        zone.itemRandom.setSeed(seed + 2);
        zone.effects.seed(seed + 3);
    }

    public boolean hitOnce(Monster monster, SkillStats stats) {
        hitMonster(monster, stats.rollHit(zone.damageRandom), stats);
        return lastHitBled;
    }

    // Test hook: the monsters the last strike use struck (the main target first, then
    // Ancestral Call's extra ones; a missed extra strike has no hit).
    public java.util.List<Struck> getLastStruck() {
        return lastStruck;
    }

    public int countStrikeMarks() {
        return zone.effects.countStrikeMarks();
    }

    public int countSpiritMarks() {
        return zone.effects.countSpiritMarks();
    }

    public int countBloodDrips() {
        return zone.effects.countDrips();
    }

    public int countDamageNumbers() {
        return zone.effects.countNumbers();
    }

    // One monster struck by a strike use, and its hit (null: the hit missed).
    public record Struck(Monster monster, Damage hit, boolean spirit) {
    }

    // The living monster nearest the player within reach in front of the aim, or null.
    Monster strikeTarget() {
        Monster target = null;
        double best = Double.MAX_VALUE;
        double aimLength = Math.hypot(zone.aimX, zone.aimY);
        for (Monster monster : zone.instance.getMonsters()) {
            double dx = monster.getFeetX() - zone.player.getFeetX();
            double dy = monster.getFeetY() - zone.player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0 || (dx * zone.aimX + dy * zone.aimY) / (distance * aimLength) > 0.3;
            if (!monster.isDead() && distance <= ATTACK_REACH && inFront && distance < best) {
                best = distance;
                target = monster;
            }
        }
        return target;
    }

    // Attacks can be evaded (the monster's evasion against the player's accuracy); spells always hit.
    // A capture scenario may force the roll (forceAttackRolls).
    boolean hits(Monster monster, Set<SkillTag> tags) {
        if (!tags.contains(SkillTag.ATTACK)) {
            return true;
        }
        boolean hit = forcedAttackRoll != null ? forcedAttackRoll
                : Defences.rolls(Defences.chanceToHit(zone.player.getStats().get(Stat.ACCURACY), monster.getEvasion()),
                zone.damageRandom);
        if (!hit) {
            attacksMissed++;
        }
        return hit;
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

    public void forceCriticalStrikes(boolean critical) {
        forcedCritical = critical;
    }

    // Test hook: every attack roll of the player hits (true), misses (false), or is rolled (null).
    public void forceAttackRolls(Boolean hit) {
        forcedAttackRoll = hit;
    }

    // Test hooks: whether the last skill use's strike hit a monster, and Molten Strike's last
    // thrown balls (where each landed, the monsters it hurt and each hit).
    public boolean didLastStrikeLand() {
        return lastStrikeLanded;
    }

    public List<SkillEffects.MagmaBall> getLastMagmaBalls() {
        return lastMagmaBalls;
    }

    // Test hooks: Shield Crush's last waves (reach, the monsters each hurt and each hit), the
    // waves still going out or drawn, and whether a use was refused for want of a shield
    // since the flag was last cleared.
    public List<SkillEffects.Wave> getLastWaves() {
        return lastWaves;
    }

    public int countWaves() {
        return zone.effects.countWaves();
    }

    public int countWavesShown() {
        return zone.effects.countWavesShown();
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

    // Ground Slam's wedge radius for a use's numbers: the level 1 radius plus the level's extra
    // units, all of it grown by the area multiplier's square root (Increased Area of Effect).
    public static double slamRadius(SkillStats stats) {
        return (SLAM_RADIUS + stats.extraRadiusUnits * Player.PIXELS_PER_UNIT) * Math.sqrt(stats.areaMultiplier);
    }

    // Test hook: the monsters in Ground Slam's wedge at its last use.
    public List<Slammed> getLastSlammed() {
        return lastSlammed;
    }

    // One monster in the wedge: its distance (px), the rolled hit and the hit it took after the
    // close-target multiplier (both null: the attack missed).
    public record Slammed(Monster monster, double distance, Damage rolled, Damage hit) {
    }

    public int countMagmaBallsInFlight() {
        return zone.effects.countBalls();
    }

    public int countFireBursts() {
        return zone.effects.countBursts();
    }

    // Test hook: seeds the skill effects' random source (Molten Strike's landing points).
    public void seedSkillEffects(long seed) {
        zone.effects.seed(seed);
    }

    public int countProjectilesInFlight() {
        return zone.effects.countProjectiles();
    }

    // Deals damage to a monster; a kill fills the flasks (by the monster's rarity) and may drop an item.
    // Called during the update (a hit can come from inside the projectile loop), so the
    // dropped items join the ground at the end of the update.
    void damage(Monster monster, Damage hit) {
        damage(monster, hit, 0);
    }

    // The same for a skill that lowers the stun threshold by this percent (Ground Slam: 25).
    void damage(Monster monster, Damage hit, double stunThresholdReduction) {
        boolean wasAlive = !monster.isDead();
        // Every hit of the player that lands on a living monster sounds where the monster stands.
        if (wasAlive) {
            hitsLanded++;
            SoundEffects.fire(forcedCritical ? "hit_crit" : "hit_flesh", monster.getFeetX(), monster.getFeetY());
        }
        monster.takeHit(hit, zone.damageRandom, stunThresholdReduction);
        if (wasAlive && monster.isDead()) {
            rewardKill(monster);
        }
    }

    // What a kill gives, by a hit or by bleeding: the quest flag of a boss, flask charges,
    // experience and what it drops (MonsterDrops).
    void rewardKill(Monster monster) {
        if (monster instanceof Hillock) {
            zone.questFlags.set(KILLED_HILLOCK);
            System.out.println("Quest flag set: " + KILLED_HILLOCK);
        }
        zone.player.gainFlaskCharges(FlaskCharges.forKill(monster));
        zone.player.gainExperience(Experience.forKill(monster.getExperience(), monster.getLevel(), zone.player.getLevel()));
        // Several drops are spread in a ring around where it fell.
        long start = System.nanoTime();
        List<Item> drops = monsterDrops.rollFor(monster, forcedDropRoll);
        dropRollNanos += System.nanoTime() - start;
        lastDrops = drops;
        for (int i = 0; i < drops.size(); i++) {
            double angle = Math.PI * 2 * i / drops.size();
            double spread = drops.size() > 1 ? DROP_SPREAD : 0;
            zone.instance.addGroundItem(new GroundItem(drops.get(i),
                    monster.getFeetX() + Math.cos(angle) * spread, monster.getFeetY() + Math.sin(angle) * spread * 0.6));
        }
    }

    // Test hooks: the chance roll of each kill's last drop (0: it drops, 1: it doesn't; null:
    // rolled), the drops' random source started over from a seed, the time spent in drop
    // rolls so far, and the items the last kill dropped.
    public void forceDropRoll(Double roll) {
        forcedDropRoll = roll;
    }

    public void seedDrops(long seed) {
        dropRandom.setSeed(seed);
    }

    public double getDropRollMillis() {
        return dropRollNanos / 1e6;
    }

    public List<Item> getLastDrops() {
        return lastDrops;
    }

    void hitMonsters() {
        // The plain swing is a melee attack too: Intimidating Cry's empower doubles it (and is used up
        // by it, hit or miss).
        double times = zone.player.takeEmpoweredAttack();
        double aimLength = Math.hypot(zone.aimX, zone.aimY);
        for (Monster monster : zone.instance.getMonsters()) {
            double dx = monster.getFeetX() - zone.player.getFeetX();
            double dy = monster.getFeetY() - zone.player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0
                    || (dx * zone.aimX + dy * zone.aimY) / (distance * aimLength) > 0.3;
            if (distance <= ATTACK_REACH && inFront && hits(monster, Set.of(SkillTag.ATTACK))) {
                damage(monster, Damage.physical(zone.player.rollMeleeDamage(zone.damageRandom) * times));
            }
        }
        zone.hitBarrelsInFront(ATTACK_REACH, zone.aimX, zone.aimY, Damage.physical(zone.player.rollMeleeDamage(zone.damageRandom) * times), false);
    }
}
