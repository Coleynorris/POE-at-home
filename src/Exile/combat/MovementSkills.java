package Exile.combat;

import Exile.actors.Creature;
import Exile.actors.Monster;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.world.ZoneInput;
import Exile.world.ZoneScene;
import java.awt.*;
import java.util.List;

// The skills that move the player: Shield Charge's run (what it pushes aside and hits on the way and at
// its end) and Leap Slam's jump (where it may land, its landing hit and push).
public final class MovementSkills {
    private final PlayerCombat combat;

    MovementSkills(PlayerCombat combat) {
        this.combat = combat;
    }

    // Shield Charge: a monster whose feet are this close to the player's is touched by the charge
    // (the distance the player keeps from monsters when walking: their bodies meet there). A monster
    // pushed aside moves at least CHARGE_PUSH_LEAST px (else it is not pushed: it stops the charge);
    // its way is checked every CHARGE_PUSH_CHECK px, so it never crosses rock.
    static final double CHARGE_CONTACT = ZoneInput.MONSTER_SPACING;
    static final double CHARGE_PUSH_LEAST = 24;
    static final double CHARGE_PUSH_CHECK = 6;
    // A monster's feet need this much room from a wall (Monster's body radius).
    static final double MONSTER_RADIUS = 12;
    // The way a charge would take is checked for rock every this many px.
    static final double CHARGE_WAY_CHECK = 4;
    // Leap Slam's jump in updates (GemType.LEAP_MILLIS at 60 updates a second), and the shadow left
    // on the ground under the player meanwhile.
    public static final int LEAP_UPDATES = (int) Math.round(GemType.LEAP_MILLIS * 60 / 1000.0);
    Skill chargeSkill;
    SkillStats chargeStats;
    // A side to push a monster standing right on the charge's line to (it changes each time).
    int pushSide = 1;
    Skill leapSkill;
    SkillStats leapStats;
    // The jump's takeoff effect, ended by its landing (SkillEffects.addLeapSlam); the look only.
    ParticlePlayer.Play leapTakeoff;
    // The charge's dash effect, moved with the feet and stopped when the charge ends; the look only.
    ParticlePlayer.Play chargeDashPlay;

    // How long a charge used now would be: the cursor's distance, at most the maximum distance; 0 when
    // its open way (before rock, deep water or a standing object) is shorter than CHARGE_SHORTEST.
    double chargeLength() {
        double toX = combat.zone.camera.toWorldX(combat.zone.mouse.getX());
        double toY = combat.zone.camera.toWorldY(combat.zone.mouse.getY());
        double length = Math.min(Math.hypot(toX - combat.zone.player.getFeetX(), toY - combat.zone.player.getFeetY()),
                GemType.CHARGE_MAXIMUM_DISTANCE);
        double open = Dash.openLength(combat.zone.ground, combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), toX, toY, length, ZoneScene.BODY_RADIUS,
                CHARGE_WAY_CHECK);
        return length < GemType.CHARGE_SHORTEST || open < GemType.CHARGE_SHORTEST ? 0 : length;
    }

    // Shield Charge: the player runs toward the cursor at the movement speed raised by the gem's
    // bonus (90% at level 1). Mana was spent by the use; no cooldown.
    void startCharge(Skill skill, SkillStats stats, double length) {
        double toX = combat.zone.camera.toWorldX(combat.zone.mouse.getX());
        double toY = combat.zone.camera.toWorldY(combat.zone.mouse.getY());
        double speed = combat.zone.player.getSpeed() * (1 + stats.chargeSpeedBonus / 100);
        Dash dash = new Dash(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), toX, toY, length, speed);
        // The game's charge effect (shield_charge_003) at the player's feet as the run starts (spec 091); the look
        // only.
        chargeDashPlay = combat.zone.effects.getMovement().addChargeDash(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        combat.zone.player.startDash(dash);
        chargeSkill = skill;
        chargeStats = stats;
        combat.charge = new Charge(dash, toX, toY);
        combat.zone.hasTarget = false;
        combat.zone.route = null;
        combat.zone.attackTarget = null;
        combat.zone.pickingUp = null;
        // The table's attack time is not used by the charge (spec 056): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s charge of %.0f px at %.2f px per update "
                        + "(attack time %d ms in the table, not used)", skill.getType().getDisplayName(), length, speed,
                GemType.CHARGE_ATTACK_TIME_MILLIS));
    }

    // One update of the charge going on: each living monster the body would touch at the next point
    // is pushed aside and takes the charge's hit (once per monster per charge); a unique monster,
    // or one with no room to be pushed to, stops the charge there. A stun (or death) ends it with
    // nothing more. Clicks and skill keys do nothing meanwhile (Player.canAct, updateKeys).
    public void updateCharge() {
        Dash dash = combat.zone.player.getDash();
        combat.zone.hasTarget = false;
        combat.zone.route = null;
        combat.zone.attackTarget = null;
        combat.zone.pickingUp = null;
        Creature.State state = combat.zone.player.getState();
        if (state != Creature.State.WALK && state != Creature.State.IDLE) {
            dash.stop(Dash.End.INTERRUPTED);
            finishCharge(false);
            return;
        }
        Dash.Step step = dash.next(combat.zone.player, combat.zone.ground, ZoneScene.BODY_RADIUS);
        double travelledThere = dash.getTravelled() + Math.hypot(step.x() - combat.zone.player.getFeetX(), step.y() - combat.zone.player.getFeetY());
        for (Monster monster : combat.zone.instance.getMonsters()) {
            if (monster.isDead() || combat.charge.wasHit(monster)
                    || Math.hypot(monster.getFeetX() - step.x(), monster.getFeetY() - step.y()) >= CHARGE_CONTACT) {
                continue;
            }
            double[] from = {monster.getFeetX(), monster.getFeetY()};
            if (monster.isUnique() || !pushAside(monster, dash, step)) {
                combat.charge.blockedBy = monster;
                dash.stop(Dash.End.BLOCKED);
                break;
            }
            chargeHit(monster, travelledThere, from, false);
        }
        if (!dash.isOver()) {
            dash.take(combat.zone.player, step);
            combat.charge.runUpdates += combat.zone.player.getState() == Creature.State.WALK ? 1 : 0;
            // The dash part's emitters follow the feet.
            if (chargeDashPlay != null) {
                chargeDashPlay.moveTo(combat.zone.player.getFeetX(), combat.zone.player.getFeetY());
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
            if (!combat.zone.ground.canStandAt(x + dx * at, y + dy * at, MONSTER_RADIUS)) {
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
        if (combat.hits(monster, chargeSkill.getTags())) {
            hit = hitStats.rollHit(combat.zone.damageRandom);
            combat.hitMonster(monster, hit, hitStats);
        }
        ChargeHit record = new ChargeHit(monster, travelled, GemType.chargeDamageMultiplier(travelled),
                hitStats.stunThresholdReduction, hit, from[0], from[1], monster.getFeetX(), monster.getFeetY(), slam);
        (slam ? combat.charge.slamHits : combat.charge.hits).add(record);
    }

    // The charge is over: at its end (its length run, rock reached, or a monster too big to push) a
    // slam hits every living monster within CHARGE_SLAM_RADIUS of the player once, with the whole
    // distance's bonus; a stun ends it with no slam. The player stands in place, facing the same way.
    void finishCharge(boolean slam) {
        Dash dash = combat.zone.player.getDash();
        combat.zone.player.endDash();
        combat.charge.endX = combat.zone.player.getFeetX();
        combat.charge.endY = combat.zone.player.getFeetY();
        double radius = GemType.CHARGE_SLAM_RADIUS * Math.sqrt(chargeStats.areaMultiplier);
        // The dash part stops emitting; with the slam, the file's end part plays here (or the old flash when the
        // effect is off).
        combat.zone.effects.getMovement().addChargeEnd(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), radius, Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()), slam, chargeDashPlay);
        chargeDashPlay = null;
        if (slam) {
            for (Monster monster : combat.zone.instance.getMonsters()) {
                if (!monster.isDead() && Math.hypot(monster.getFeetX() - combat.zone.player.getFeetX(),
                        monster.getFeetY() - combat.zone.player.getFeetY()) <= radius) {
                    chargeHit(monster, dash.getTravelled(), new double[]{monster.getFeetX(), monster.getFeetY()}, true);
                }
            }
        }
        if (combat.zone.player.getState() == Creature.State.WALK) {
            combat.zone.player.stop();
        }
        combat.charge.finished = true;
        chargeSkill = null;
        chargeStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: charge over (%s) after %.1f px in %d updates; "
                + "%d pushed and hit, %d hit by the slam", dash.getEnd(), dash.getTravelled(), dash.getUpdates(),
                combat.charge.hits.size(), combat.charge.slamHits.size()));
    }

    // Test hooks: the charge going on or the last one, the uses refused for a way too short, and
    // the clicks on the world made during a combat.charge.
    public Charge getCharge() {
        return combat.charge;
    }

    public int getClicksDuringCharge() {
        return combat.zone.getInput().clicksDuringCharge;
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
        double toX = combat.zone.camera.toWorldX(combat.zone.mouse.getX());
        double toY = combat.zone.camera.toWorldY(combat.zone.mouse.getY());
        if (Math.hypot(toX - combat.zone.player.getFeetX(), toY - combat.zone.player.getFeetY()) < 1) {
            // The cursor on the player's feet: the jump goes the way the player faces.
            double angle = Math.toRadians(combat.zone.player.getFacing().degrees());
            toX = combat.zone.player.getFeetX() + Math.cos(angle);
            toY = combat.zone.player.getFeetY() + Math.sin(angle);
        }
        double wanted = Math.max(GemType.LEAP_SHORTEST, Math.min(GemType.LEAP_LONGEST,
                Math.hypot(toX - combat.zone.player.getFeetX(), toY - combat.zone.player.getFeetY())));
        double landed = Dash.landingLength(combat.zone.ground, combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), toX, toY, wanted, ZoneScene.BODY_RADIUS,
                GemType.LEAP_LANDING_BACK, CHARGE_WAY_CHECK);
        return landed <= 0 ? null : new double[]{toX, toY, wanted, landed};
    }

    // Leap Slam: the player jumps toward the cursor, over monsters, totems, rock and water, to the
    // landing point, in LEAP_UPDATES whatever the length. Mana was spent by the use; no cooldown.
    void startLeap(Skill skill, SkillStats stats, double[] landing) {
        Dash dash = Dash.jump(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), landing[0], landing[1], landing[3], LEAP_UPDATES,
                GemType.LEAP_ARC);
        // The game's leap effect (leapslam rig.ao) at the player's feet as the jump starts (spec 090).
        leapTakeoff = combat.zone.effects.getMovement().addLeapTakeoff(combat.zone.player.getFeetX(), combat.zone.player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        combat.zone.player.startDash(dash);
        leapSkill = skill;
        leapStats = stats;
        combat.leap = new PlayerCombat.Leap(dash, landing[0], landing[1], landing[2], landing[3] < landing[2] - 1e-9);
        combat.zone.hasTarget = false;
        combat.zone.route = null;
        combat.zone.attackTarget = null;
        combat.zone.pickingUp = null;
        // The table's cast time and extra weapon time are not used by the jump (spec 058): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s jump of %.0f px (wanted %.0f) in %d updates "
                        + "(cast time %d ms and +%d ms weapon attack time in the tables, not used)",
                skill.getType().getDisplayName(), landing[3], landing[2], LEAP_UPDATES, GemType.LEAP_CAST_TIME_MILLIS,
                GemType.LEAP_EXTRA_ATTACK_TIME_MILLIS));
    }

    // One update of the jump going on: the player moves along its line, over everything; nothing on
    // the way stops it (only death does). Clicks and skill keys do nothing meanwhile.
    public void updateLeap() {
        Dash dash = combat.zone.player.getDash();
        combat.zone.hasTarget = false;
        combat.zone.route = null;
        combat.zone.attackTarget = null;
        combat.zone.pickingUp = null;
        if (combat.zone.player.isDead()) {
            dash.stop(Dash.End.INTERRUPTED);
            combat.zone.player.endDash();
            combat.leap.finished = true;
            leapSkill = null;
            leapStats = null;
            return;
        }
        dash.take(combat.zone.player, dash.next(combat.zone.player, combat.zone.ground, ZoneScene.BODY_RADIUS));
        combat.leap.runUpdates += combat.zone.player.getState() == Creature.State.WALK ? 1 : 0;
        combat.leap.highestLift = Math.max(combat.leap.highestLift, combat.zone.player.getLift());
        if (dash.getUpdates() == LEAP_UPDATES / 2) {
            combat.leap.middleLift = combat.zone.player.getLift();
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
        Dash dash = combat.zone.player.getDash();
        combat.zone.player.endDash();
        double x = combat.zone.player.getFeetX();
        double y = combat.zone.player.getFeetY();
        combat.leap.endX = x;
        combat.leap.endY = y;
        double radius = leapRadius(leapStats);
        // The file's landing part at the landing point (rig.ao: its whole effect again), the takeoff's ended; or the
        // old flash when the effect is off.
        combat.zone.effects.getMovement().addLeapSlam(x, y, radius, Math.atan2(dash.getDirectionY(), dash.getDirectionX()), leapTakeoff);
        leapTakeoff = null;
        for (Monster monster : combat.zone.instance.getMonsters()) {
            if (!monster.isDead() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < GemType.LEAP_PUSH_OUT) {
                double[] from = {monster.getFeetX(), monster.getFeetY()};
                pushOut(monster, dash, x, y);
                combat.leap.pushedOut.add(new PlayerCombat.LeapPush(monster, from[0], from[1], monster.getFeetX(), monster.getFeetY()));
            }
        }
        double stunTimes = 1 + leapStats.fullLifeStunBonus / 100;
        for (Monster monster : combat.zone.instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
            if (monster.isDead() || distance > radius) {
                continue;
            }
            double fromX = monster.getFeetX();
            double fromY = monster.getFeetY();
            boolean full = monster.isOnFullLife();
            Damage hit = null;
            boolean stunned = false;
            if (combat.hits(monster, leapSkill.getTags())) {
                double lifeBefore = monster.getLife();
                hit = leapStats.rollHit(combat.zone.damageRandom);
                combat.hitMonster(monster, hit, leapStats);
                if (full && monster.getLife() < lifeBefore && !monster.isDead()) {
                    stunned = monster.stunFor(stunTimes);
                }
            }
            if (!monster.isDead() && !monster.isUnique()) {
                knockBack(monster, x, y, radius + GemType.LEAP_KNOCKBACK_PAST);
            }
            combat.leap.hits.add(new PlayerCombat.LeapHit(monster, distance, full, hit, stunned, fromX, fromY, monster.getFeetX(),
                    monster.getFeetY()));
        }
        combat.zone.hitBarrelsInFront(radius, 0, 0, leapStats.rollHit(combat.zone.damageRandom), false);
        if (combat.zone.player.getState() == Creature.State.WALK) {
            combat.zone.player.stop();
        }
        combat.leap.finished = true;
        leapSkill = null;
        leapStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: leap over after %.1f px in %d updates; %d pushed "
                + "out, %d in the slam's %.0f px", dash.getTravelled(), dash.getUpdates(), combat.leap.pushedOut.size(),
                combat.leap.hits.size(), radius));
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
            if (combat.zone.ground.canStandAt(toX, toY, MONSTER_RADIUS)) {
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
            if (!combat.zone.ground.canStandAt(monster.getFeetX() + awayX * at, monster.getFeetY() + awayY * at, MONSTER_RADIUS)) {
                break;
            }
            open = at;
        }
        monster.placeAt(monster.getFeetX() + awayX * open, monster.getFeetY() + awayY * open);
    }

    // Test hooks: the jump going on or the last one, and the uses refused for want of open ground to land on.
    public PlayerCombat.Leap getLeap() {
        return combat.leap;
    }
}
