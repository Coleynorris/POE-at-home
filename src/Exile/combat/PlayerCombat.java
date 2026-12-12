package Exile.combat;

import Exile.actors.Creature;
import Exile.actors.Experience;
import Exile.GameRandom;
import Exile.items.GroundItem;
import Exile.actors.Hillock;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.items.MonsterDrops;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.audio.SoundEffects;
import Exile.world.ZoneExits;
import Exile.world.ZoneScene;
import Engine.Facing;
import java.awt.*;
import java.util.List;
import java.util.Set;

// The player's fighting in a zone: using skills and attacks, what their hits do to the monsters,
// charges, leaps, totems and thrown weapons.
// It works on its zone's actors (the player, the monsters, the effects), which stay with the ZoneScene.
public final class PlayerCombat {
    final ZoneScene zone;
    // What happened in the fights (counters, last results): written here, read by the scenarios.
    final CombatLog log = new CombatLog();
    // The skills that move the player (charge, leap), Holy Strike's armaments, and the thrown weapons.
    final MovementSkills movement = new MovementSkills(this);
    final HolyArmaments armamentsOf = new HolyArmaments(this);
    final ThrownWeapons thrown = new ThrownWeapons(this);

    public PlayerCombat(ZoneScene zone) {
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
    // Ground Slam: a wedge in front of the player, this long at gem level 1 (the project's
    // value: the game's base radius is not in its tables); each level's extra radius
    // (active_skill_base_radius_+) adds Player.PIXELS_PER_UNIT per unit.
    public static final double SLAM_RADIUS = 230;
    public static final double SLAM_HALF_ANGLE_DEGREES = 40;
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
    boolean lastUseRefusedDisabled;
    boolean lastUseOnCooldown;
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
    // Test hooks (see forceAttackRolls, didLastStrikeLand).
    Boolean forcedAttackRoll;
    boolean forcedCritical;
    // Decoy Totem: where the totem of the cast going on goes, the last one put down, how many
    // were, and whether the last use was refused for its spot (with this line).
    public static final String NO_ROOM_FOR_TOTEM = "Cannot place a totem there";
    double totemX;
    double totemY;
    // Flamewood: the last Avenging Flames launched in this zone (test hook; one per second at most per totem).
    final List<SkillEffects.AvengingFlame> avengingFlames = new java.util.ArrayList<>();
    static final Color ENDURING_RING = new Color(255, 190, 90);
    static final Color INTIMIDATING_RING = new Color(225, 45, 35);
    // Shield Charge: the skill and numbers of the charge going on, its report (also the last one's,
    // a test hook), the uses refused for a way too short (with this line), and the clicks on the
    // world made during a charge (they do nothing).
    public static final String CHARGE_TOO_SHORT = "Too close to charge";
    // Leap Slam: the skill and numbers of the jump going on, its report (also the last one's, a test
    // hook), and the uses refused for want of open ground to land on (with this line).
    public static final String NO_LANDING = "No room to land there";
    Leap leap;
    MovementSkills.Charge charge;
    // Test hooks (see forceBleedRolls, getLastStruck, hitOnce).
    Boolean forcedBleedRoll;
    Boolean forcedPoisonRoll;
    // The same for the ignite roll (forceIgniteRolls); whether the last hit's roll ignited, and whether that
    // ignite took (a weaker one than the burning ignite is ignored).
    Boolean forcedIgniteRoll;
    public static final String NOT_ENOUGH_LIFE = "Not enough life";
    // An aura (Vitality): the skill bar slot whose key switched it and is still held (-1: none): a
    // held key does not switch it again (T:activeskills r241 InstantNoRepeatWhenHeld); the switches
    // refused for want of mana (Player.NOT_ENOUGH_MANA shows) and the switches made (test hooks).
    int heldAuraSlot = -1;
    // A bleeding monster near the screen lets a drop of blood fall about once in this many updates.
    static final int DRIP_EVERY = 5;

    // Space: a plain swing toward the cursor (no gem, no mana). Skill bar keys (Q W E R T by
    // default, see SkillBar): the skill in that slot, held to repeat, if there is mana.
    // The animation plays at the skill's speed; part-way through, the skill takes effect.
    // In a town neither is used (W:Town): the press is only counted (refusedInTown).
    public void updateAttack() {
        // First, so a skill key held down can't start something else over the ended cast.
        finishCast();
        boolean attackPressed = zone.gamePad.isAttackPressed();
        // Nothing else is used while Portal is cast (the cast goes on, spec 043).
        boolean free = zone.player.canAct() && !zone.getZonePortals().isCastingPortal();
        if (attackPressed && !attackWasPressed && free) {
            if (zone.area.isTown()) {
                log.refusedInTown++;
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
        if (!zone.getZonePortals().isCastingPortal()) {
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
                log.plainBlows++;
                hitMonsters();
            } else {
                log.lastUseStrikeUpdates.clear();
                log.lastUseStrikeUpdates.add(zone.updateCount);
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
        log.lastUseStrikeUpdates.add(zone.updateCount);
        SoundEffects.fire("swing");
        release(pendingSkill, pendingStats);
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
            result.add(new StrikeHit(rolled, before - monster.getLife(), log.lastHitBled));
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
            log.lastWarcry = zone.player.applyWarcry(pendingSkill.getGem(), zone.instance.getMonsters());
            log.warcriesCast++;
            // The game's cast effect at the feet (spec 092), or the old ring when it is off; the look only.
            zone.effects.addWarcryCast(pendingSkill.getType(), zone.player.getFeetX(), zone.player.getFeetY(), Warcry.RADIUS,
                    pendingSkill.getType() == GemType.INTIMIDATING_CRY ? INTIMIDATING_RING : ENDURING_RING);
        } else {
            log.lastTotem = zone.player.placeTotem(pendingSkill.getGem(), totemX, totemY);
            log.totemsPlaced++;
            // With Flamewood linked when the cast started, the totem answers enemy hits with Avenging Flame.
            if (pendingStats != null && pendingStats.flamewoodLevel > 0) {
                log.lastTotem.makeFlamewood(pendingStats.flamewoodLevel, this::launchAvengingFlame);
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
        SkillEffects.AvengingFlame flame = zone.effects.getFlamewood().launchFlame(totem, attacker.getFeetX(), attacker.getFeetY(),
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
        return zone.effects.getFlamewood().countFlames();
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

    public int getTotemsDrawn() {
        return zone.getRenderer().totemsDrawn;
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
    public void swing() {
        double wanted = ZoneScene.UPDATES_PER_SECOND * zone.player.getExactAttackTimeMillis() / 1000.0;
        zone.player.useBowShot(false);
        zone.player.playAttack(zone.player.getStateDuration(Creature.State.ATTACK) / wanted);
        pendingSkill = null;
        blowLanded = false;
        strikesLeft = 0;
        log.swingCount++;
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
            if (gone || (!held && zone.getInput().swungAtTarget)) {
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
                    log.refusedInTown++;
                } else if (zone.player.canAct()) {
                    zone.aimX = dx;
                    zone.aimY = dy;
                    zone.player.face(Facing.fromVector(dx, dy));
                    swing();
                    zone.getInput().swungAtTarget = true;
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
                log.refusedInTown++;
            } else if (zone.player.canAct() && zone.inventoryPanel.getHeld() == null) {
                zone.aimX = zone.camera.toWorldX(zone.mouse.getX()) - zone.player.getFeetX();
                zone.aimY = zone.camera.toWorldY(zone.mouse.getY()) - zone.player.getFeetY();
                zone.player.face(Facing.fromVector(zone.aimX, zone.aimY));
                swing();
            }
        }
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
                log.refusedInTown++;
                return;
            }
            // A gem whose requirements are not met is switched off: the key does nothing.
            if (!zone.player.isGemEnabled(skill.getGem())) {
                if (!lastUseRefusedDisabled) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: gem disabled ("
                            + Requirements.of(skill.getGem()).unmet(zone.player) + " not met)");
                }
                lastUseRefusedDisabled = true;
                log.refusedDisabled++;
                continue;
            }
            lastUseRefusedDisabled = false;
            // A skill that needs a shield (Shield Crush) is not used without one, nor one with a
            // weapon it doesn't allow (Ground Slam with a sword): no mana is spent, and the line
            // in the middle of the screen says why.
            String weaponLine = skill.getType().unmetWeaponLine(zone.player);
            if (weaponLine != null) {
                log.lastUseNeededShield |= weaponLine.equals(GemType.REQUIRES_SHIELD);
                log.lastUseRefusedWeapon |= !weaponLine.equals(GemType.REQUIRES_SHIELD);
                zone.closedLine = weaponLine;
                zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
                continue;
            }
            // A totem goes where the cursor is, at most the placement range away; on rock or
            // water nothing is cast and no mana is spent, and the line says why.
            double[] spot = null;
            if (skill.getType().summonsTotem() && !zone.player.getCooldowns().isOnCooldown(skill.getGem())) {
                spot = totemSpot();
                if (spot == null) {
                    log.lastTotemRefused = true;
                    zone.closedLine = NO_ROOM_FOR_TOTEM;
                    zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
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
                landing = movement.leapLanding();
                if (landing == null) {
                    log.leapsRefused++;
                    zone.closedLine = NO_LANDING;
                    zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
                    continue;
                }
            } else if (skill.getType().isMovement()) {
                chargeLength = movement.chargeLength();
                if (chargeLength <= 0) {
                    log.chargesRefusedShort++;
                    zone.closedLine = CHARGE_TOO_SHORT;
                    zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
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
                log.auraRefusedNoMana++;
                zone.closedLine = Player.NOT_ENOUGH_MANA;
                zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
                continue;
            }
            if (use == Player.SkillUse.ON_COOLDOWN) {
                // Nothing spent, nothing played: the line says why (once per press in the console).
                if (!lastUseOnCooldown) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: on cooldown ("
                            + String.format(java.util.Locale.ROOT, "%.1f", zone.player.getCooldowns().cooldownSecondsLeft(skill.getGem()))
                            + " s left)");
                }
                lastUseOnCooldown = true;
                log.refusedOnCooldown++;
                zone.closedLine = SkillCooldowns.ON_COOLDOWN;
                zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
                continue;
            }
            lastUseOnCooldown = false;
            if (use == Player.SkillUse.NO_LIFE) {
                // Lifetap: the life is not above the cost; nothing is spent, no swing, the line says why.
                log.refusedNoLife++;
                zone.closedLine = NOT_ENOUGH_LIFE;
                zone.getExits().closedLineLeft = ZoneExits.CLOSED_LINE_UPDATES;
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
                log.usedInstant++;
                log.auraSwitches += aura ? 1 : 0;
                return;
            }
            aim();
            if (stats.leap) {
                // No wind-up either: the jump starts in this update (updateMovement).
                movement.startLeap(skill, stats, landing);
                return;
            }
            if (stats.charge) {
                // No wind-up: the run starts in this update (updateMovement) and plays the run pose.
                movement.startCharge(skill, stats, chargeLength);
                return;
            }
            if (spot != null) {
                // The cast faces the spot; the totem appears when the cast ends (finishCast).
                log.lastTotemRefused = false;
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

    // The skill takes effect: what it does is its behaviour's job (SkillBehaviours picks it: a strike,
    // an area hit, projectiles...).
    void release(Skill skill, SkillStats stats) {
        log.lastStrikeLanded = false;
        log.lastMagmaBalls = List.of();
        SkillBehaviours.of(skill, stats).release(this, skill, stats, Math.atan2(zone.aimY, zone.aimX));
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
        public final List<LeapHit> hits = new java.util.ArrayList<>();
        public final List<LeapPush> pushedOut = new java.util.ArrayList<>();
        public int runUpdates;
        public double middleLift;
        public double highestLift;
        public double endX;
        public double endY;
        public boolean finished;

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
        log.lastUseFortified = false;
        if (stats.fortifyMillis <= 0) {
            return;
        }
        for (Struck struck : log.lastStruck) {
            if (struck.hit() != null) {
                zone.player.fortify(stats.fortifyMillis);
                log.lastUseFortified = true;
                return;
            }
        }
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
                log.lastStruck.add(new Struck(monster, hit, true));
            } else {
                log.lastStruck.add(new Struck(monster, null, true));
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
        for (Struck struck : log.lastStruck) {
            done.add(struck.monster());
        }
        for (Struck struck : List.copyOf(log.lastStruck)) {
            Monster centre = struck.monster();
            if (struck.hit() == null) {
                continue;
            }
            // The game's splash effect at the struck monster's feet (MeleeSplashArt), whatever it splashes.
            zone.effects.getStrikeHits().addSplash(centre.getFeetX(), centre.getFeetY());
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
                log.lastSplashed.add(new Splashed(monster, centre, distance, hit));
            }
        }
    }

    // Test hook: Melee Splash's effect plays going on (MeleeSplashArt).
    public int countSplashPlays() {
        return zone.effects.getStrikeHits().countSplashPlays();
    }

    // Test hook: the numbers of the last skill use that started a cast or swing (after its supports'
    // use-time changes, such as Arcane Surge's more damage), or null.
    public SkillStats getLastUseStats() {
        return pendingStats;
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
    public void hitMonster(Monster monster, Damage hit, SkillStats stats) {
        // Hallowing Flame: an attack hit (the player's or an armament's, not a spell's) uses up the monster's flame and
        // gains GemType.HALLOWING_FLAME_FIRE_PERCENT of its physical damage after armour as extra fire, which the
        // monster's fire resistance then lowers as any fire (Monster.takeHit).
        log.lastHallowExtraFire = 0;
        if (stats.attack && monster.consumeHallowingFlame()) {
            log.lastHallowExtraFire = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * monster.physicalAfterDefences(hit);
            hit = new Damage(hit.physical(), hit.fire() + log.lastHallowExtraFire, hit.cold(), hit.lightning(), hit.chaos());
            log.flamesConsumed++;
        }
        // What a poison takes its share of: the hit's physical and chaos parts as dealt (after armour and chaos
        // resistance), measured before the hit changes the monster.
        double poisonBase = stats.poisonChance > 0
                ? monster.physicalAfterDefences(hit) + monster.chaosAfterResistance(hit) : 0;
        damage(monster, hit, stats.stunThresholdReduction);
        // Prismatic Burst Support: every hit of the supported attack triggers its spell at the monster hit (its cooldown
        // allowing); the spell's own hits go through damage, not here, so a burst never triggers another.
        if (stats.prismaticBurstLevel > 0) {
            thrown.triggerPrismaticBurst(monster, stats.prismaticBurstLevel);
        }
        log.lastHitPoisoned = false;
        // Chance to Poison (Viper Strike's 60 %, the support's 40 %): rolled on every hit with physical or chaos
        // damage; a poison adds a stack of Monster.POISON_SHARE_PER_SECOND of that damage a second (Monster.poison).
        if (poisonBase > 0 && !monster.isDead()) {
            log.lastHitPoisoned = forcedPoisonRoll != null ? forcedPoisonRoll
                    : zone.damageRandom.nextDouble() * 100 < stats.poisonChance;
            if (log.lastHitPoisoned) {
                monster.poison(Monster.POISON_SHARE_PER_SECOND * poisonBase, stats.poisonSeconds);
            }
        }
        log.lastHitBled = false;
        log.lastHitIgnited = false;
        log.lastIgniteTook = false;
        // Chance to Ignite (Burning Arrow's 25 %): rolled on every hit that deals fire damage; the ignite burns
        // Monster.IGNITE_SHARE_PER_SECOND of the hit's fire damage a second (Monster.ignite).
        if (stats.igniteChance > 0 && hit.fire() > 0 && !monster.isDead()) {
            log.lastHitIgnited = forcedIgniteRoll != null ? forcedIgniteRoll
                    : zone.damageRandom.nextDouble() * 100 < stats.igniteChance;
            if (log.lastHitIgnited) {
                log.lastIgniteTook = monster.ignite(Monster.IGNITE_SHARE_PER_SECOND * hit.fire());
            }
        }
        if (stats.bleedChance <= 0 || hit.physical() <= 0 || monster.isDead()) {
            return;
        }
        boolean bleeds = forcedBleedRoll != null ? forcedBleedRoll : zone.damageRandom.nextDouble() * 100 < stats.bleedChance;
        if (bleeds) {
            log.lastHitBled = true;
            monster.bleed(Monster.BLEED_SHARE_PER_SECOND * hit.physical() * stats.bleedMultiplier);
        }
    }

    // Every bleeding monster loses life; a bleed can kill (a kill as any other). Its damage
    // shows as a floating number once a second; drops of blood fall from it.
    public void updateBleeding() {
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
        log.peakFlamed = Math.max(log.peakFlamed, flamed);
    }

    // After a strike's hit lands on its target (release, strikeUseOnce): Hallow Support's flame on the monster (the
    // hit that inflicts it has already been dealt, so it does not use it up), and Holy Strike's armament.
    void afterStrikeHit(Monster target, SkillStats stats) {
        if (stats.hallowingFlameMillis > 0 && !target.isDead()) {
            target.inflictHallowingFlame(stats.hallowingFlameMillis);
            log.flamesInflicted++;
            // Its look on the monster (spec 108): a new play, or the one it has goes on.
            zone.effects.getHallow().addHallowingFlame(target);
        }
        if (stats.armamentLimit > 0) {
            zone.holyStrikeTarget = target;
            armamentsOf.summonArmament(target, stats);
        }
    }

    public void resetPeaks() {
        log.peakArmaments = armamentsOf.countArmaments();
        log.peakFlamed = 0;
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

    public double getZoneMillis() {
        return zoneMillis();
    }

    // Test hooks: every poison roll of the player's hits succeeds (true), fails (false), or is rolled (null); and
    // whether the last hit's roll poisoned.
    public void forcePoisonRolls(Boolean poison) {
        forcedPoisonRoll = poison;
    }

    // An arrow reaching a monster (SkillEffects): an attack's hit, so it rolls against the monster's evasion; a
    // miss deals nothing, shows no number, and the arrow flies on (false). A hit is a skill's hit (hitMonster:
    // its damage, then its ignite roll).
    public boolean hitByArrow(Monster monster, Damage hit, SkillStats stats) {
        if (!hits(monster, ATTACK_TAGS)) {
            log.arrowMisses++;
            return false;
        }
        log.arrowHits++;
        hitMonster(monster, hit, stats);
        return true;
    }

    static final Set<SkillTag> ATTACK_TAGS = Set.of(SkillTag.ATTACK);

    // Test hooks: every ignite roll of the player's hits succeeds (true), fails (false), or is rolled (null);
    // whether the last hit's roll ignited, and whether that ignite took (not a weaker one ignored).
    public void forceIgniteRolls(Boolean ignite) {
        forcedIgniteRoll = ignite;
    }

    // Test hook: one hit of a skill's numbers on a monster through the same path as an arrow's (its hit roll
    // against the monster's evasion, then hitMonster); the hit rolled, or null on a miss.
    public Damage arrowHitOnce(Monster monster, SkillStats stats) {
        Damage hit = stats.rollHit(zone.damageRandom);
        return hitByArrow(monster, hit, stats) ? hit : null;
    }

    // A hit Steelskin's guard took part of: the absorbed part rises in blue-grey over the
    // player's head, and the life it still cost in red beside it (none when all was absorbed).
    public void showGuardedHits() {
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
        return log.lastHitBled;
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
    public boolean hits(Monster monster, Set<SkillTag> tags) {
        if (!tags.contains(SkillTag.ATTACK)) {
            return true;
        }
        boolean hit = forcedAttackRoll != null ? forcedAttackRoll
                : Defences.rolls(Defences.chanceToHit(zone.player.getStats().get(Stat.ACCURACY), monster.getEvasion()),
                zone.damageRandom);
        if (!hit) {
            log.attacksMissed++;
        }
        return hit;
    }

    public void forceCriticalStrikes(boolean critical) {
        forcedCritical = critical;
    }

    // Test hook: every attack roll of the player hits (true), misses (false), or is rolled (null).
    public void forceAttackRolls(Boolean hit) {
        forcedAttackRoll = hit;
    }

    public int countWaves() {
        return zone.effects.countWaves();
    }

    public int countWavesShown() {
        return zone.effects.countWavesShown();
    }

    // Ground Slam's wedge radius for a use's numbers: the level 1 radius plus the level's extra
    // units, all of it grown by the area multiplier's square root (Increased Area of Effect).
    public static double slamRadius(SkillStats stats) {
        return (SLAM_RADIUS + stats.extraRadiusUnits * Player.PIXELS_PER_UNIT) * Math.sqrt(stats.areaMultiplier);
    }

    // One monster in the wedge: its distance (px), the rolled hit and the hit it took after the
    // close-target multiplier (both null: the attack missed).
    public record Slammed(Monster monster, double distance, Damage rolled, Damage hit) {
    }

    public int countMagmaBallsInFlight() {
        return zone.effects.getMolten().countBalls();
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
    public void damage(Monster monster, Damage hit) {
        damage(monster, hit, 0);
    }

    // The same for a skill that lowers the stun threshold by this percent (Ground Slam: 25).
    public void damage(Monster monster, Damage hit, double stunThresholdReduction) {
        boolean wasAlive = !monster.isDead();
        // Every hit of the player that lands on a living monster sounds where the monster stands.
        if (wasAlive) {
            log.hitsLanded++;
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
        log.lastDrops = drops;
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

    public CombatLog getLog() {
        return log;
    }

    public MovementSkills getMovement() {
        return movement;
    }

    public HolyArmaments getHolyArmaments() {
        return armamentsOf;
    }

    public ThrownWeapons getThrown() {
        return thrown;
    }




}
