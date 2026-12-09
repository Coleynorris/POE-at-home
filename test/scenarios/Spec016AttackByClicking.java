package scenarios;

import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.pointAtWorld;
import static scenarios.ScenarioSupport.standingAt;

// The capture scenarios of spec 016-attack-by-clicking:
// Click a monster to walk into reach and attack it, hold to keep attacking, Shift attacks in place.
public final class Spec016AttackByClicking {
    private Spec016AttackByClicking() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("attack_click", AttackClick::new);
        registry.register("attack_hold", AttackHold::new);
        registry.register("attack_shift", AttackShift::new);
    }

    // What the three attack-by-clicking scenarios share.

    // A direction from the player with open ground all along a straight line this long (the
    // player's body fits every 8 px), trying sideways directions first so the far end stays
    // on screen; NaN if none.
    static double openDirection(ZoneScene zone, Player player, double length) {
        double[] tries = {0, Math.PI, Math.PI / 12, -Math.PI / 12, Math.PI * 11 / 12, -Math.PI * 11 / 12,
                Math.PI / 6, -Math.PI / 6, Math.PI * 5 / 6, -Math.PI * 5 / 6, Math.PI / 4, -Math.PI / 4,
                Math.PI * 3 / 4, -Math.PI * 3 / 4};
        for (double angle : tries) {
            boolean open = true;
            for (double step = 0; step <= length && open; step += 8) {
                open = zone.isOpenGround(player.getFeetX() + Math.cos(angle) * step,
                        player.getFeetY() + Math.sin(angle) * step);
            }
            if (open) {
                return angle;
            }
        }
        return Double.NaN;
    }

    // Moves the player to open ground near where it is from which a line of this length is
    // open, and returns that line's direction (NaN if no place was found).
    static double placeForLine(ZoneScene zone, Player player, double length) {
        double startX = player.getFeetX();
        double startY = player.getFeetY();
        for (int ring = 0; ring <= 12; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dy = -ring; dy <= ring; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != ring
                            || !zone.isOpenGround(startX + dx * 100, startY + dy * 100)) {
                        continue;
                    }
                    player.placeAt(startX + dx * 100, startY + dy * 100);
                    double angle = openDirection(zone, player, length);
                    if (!Double.isNaN(angle)) {
                        paintGroundAround(zone, player);
                        return angle;
                    }
                }
            }
        }
        player.placeAt(startX, startY);
        return Double.NaN;
    }

    static double feetDistance(Creature a, Creature b) {
        return Math.hypot(a.getFeetX() - b.getFeetX(), a.getFeetY() - b.getFeetY());
    }

    // AC1-AC3, AC7: the reach from the tables; a click on a Drowned 400 px away walks into
    // reach and swings (bare hands, then the Driftwood Club); a click on the ground walks
    // without a swing; a click on the open inventory neither walks nor attacks.
    static class AttackClick implements CaptureScenario {
        private static final String NAME = "attack_click";
        private static final int GIVE_UP = 400;
        private int step;
        private int stepAt;
        private double angle;
        private double lineX;
        private double lineY;
        private Item club;
        private StandingMonster drowned;
        private int swingsBefore;
        private int pressedAt;
        private double groundX;
        private double groundY;
        private double startX;
        private double startY;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            boolean armed = player.getEquipment().get(EquipmentSlot.MAIN_HAND) != null;
            String weapon = armed ? "Driftwood Club" : "bare hands";
            if (step == 0) {
                if (updatesInZone == 30) {
                    clearForCombat(zone);
                    noteReach();
                    angle = placeForLine(zone, player, 420);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 420 px found near the spawn");
                        game.stop();
                        return;
                    }
                    lineX = player.getFeetX();
                    lineY = player.getFeetY();
                    club = player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: player at %.0f,%.0f, open line towards %.0f degrees; main hand emptied (bare hands), "
                                    + "player reach %d units = %s px", NAME, lineX, lineY, Math.toDegrees(angle),
                            player.getReachUnits(), f1(player.getReach())));
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1, 5 -> {
                    backToLine(zone, player);
                    drowned = standingAt(zone, player, angle, 400, step == 1 ? 51 : 52);
                    next(updatesInZone, 2);
                }
                case 2, 6 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    pressedAt = updatesInZone;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: %s: Drowned placed %s px away (feet to feet), mouse pressed on its body at %d,%d",
                            NAME, weapon, f1(feetDistance(player, drowned)), game.getMouse().getX(), game.getMouse().getY()));
                    next(updatesInZone, 1);
                }
                case 3, 7 -> {
                    if (updatesInZone == pressedAt + 1) {
                        if (step == 3) {
                            FrameCapture.request("attack_click_start");
                        }
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s%s: one update after the click: target = %s, player state %s, %s px from the Drowned, "
                                        + "swings %d", step == 3 ? "attack_click_start" : NAME, step == 3 ? "" : " (club)",
                                zone.getCombat().getAttackTarget() == drowned ? "the Drowned" : "none", player.getState(),
                                f1(feetDistance(player, drowned)), zone.getCombat().getLog().getSwingCount() - swingsBefore));
                    }
                    if (zone.getCombat().getLog().getSwingCount() > swingsBefore) {
                        double distance = feetDistance(player, drowned);
                        if (step == 3) {
                            FrameCapture.request("attack_click_swing");
                        }
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: %s: started swing at %s px, reach = %s, in reach = %b, at least 40 = %b; %d updates "
                                        + "after the click; player state %s facing %s (towards the Drowned = %b)",
                                NAME, weapon, f1(distance), f1(player.getReach()), distance <= player.getReach(),
                                distance >= 40, updatesInZone - pressedAt, player.getState(), player.getFacing(),
                                Engine.Facing.fromVector(drowned.getFeetX() - player.getFeetX(),
                                        drowned.getFeetY() - player.getFeetY()) == player.getFacing()));
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": " + weapon + ": no swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 1);
                    }
                }
                case 4, 8 -> {
                    FrameCapture.note(NAME + ": " + weapon + ": button released, target after release = "
                            + (zone.getCombat().getAttackTarget() == null ? "none" : "the Drowned"));
                    zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 10));
                    if (step == 4) {
                        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                    }
                    next(updatesInZone, 60);
                }
                case 9 -> {
                    zone.getInstance().removeMonstersNowIf(Monster::isDead);
                    backToLine(zone, player);
                    groundX = lineX + Math.cos(angle) * 300;
                    groundY = lineY + Math.sin(angle) * 300;
                    pointAtWorld(game, zone, groundX, groundY);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    next(updatesInZone, 1);
                }
                case 10 -> {
                    game.getMouse().setLeftPressed(false);
                    next(updatesInZone, 120);
                }
                case 11 -> {
                    double left = Math.hypot(groundX - player.getFeetX(), groundY - player.getFeetY());
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: click on empty ground 300 px away (Driftwood Club): player arrived %s px from it "
                                    + "(within 6 = %b), swings = %d, target = %s", NAME, f1(left), left <= 6,
                            zone.getCombat().getLog().getSwingCount() - swingsBefore, zone.getCombat().getAttackTarget() == null ? "none" : "a monster"));
                    game.getGamePad().press(KeyEvent.VK_I);
                    next(updatesInZone, 1);
                }
                case 12 -> {
                    game.getGamePad().release(KeyEvent.VK_I);
                    next(updatesInZone, 3);
                }
                case 13 -> {
                    // A Drowned stands right under the click point inside the inventory.
                    int sx = zone.getInventoryLeft() + 40;
                    int sy = 600;
                    drowned = new StandingMonster(zone.getCamera().toWorldX(sx), zone.getCamera().toWorldY(sy) + 50, 53);
                    zone.prepare(drowned);
                    zone.getInstance().addMonsterNow(drowned);
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    game.getMouse().placeAt(sx, sy);
                    game.getMouse().setLeftPressed(true);
                    FrameCapture.note(NAME + ": inventory open = " + zone.isInventoryOpen() + "; pressed at " + sx + ","
                            + sy + " inside it, over a Drowned behind the window");
                    next(updatesInZone, 30);
                }
                case 14 -> {
                    double moved = Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: click taken by the open inventory, held 30 updates: moved %s px (walked = %b), "
                                    + "target = %s, swings = %d", NAME, f1(moved), moved >= 2,
                            zone.getCombat().getAttackTarget() == null ? "none" : "a monster", zone.getCombat().getLog().getSwingCount() - swingsBefore));
                    game.getMouse().setLeftPressed(false);
                    game.getMouse().release();
                    zone.getInstance().removeMonsterNow(drowned);
                    next(updatesInZone, 2);
                }
                default -> game.stop();
            }
        }

        // Back at the start of the open line, standing, with nowhere to walk; the items the
        // killed Drowned dropped are taken away so no label is under a later click.
        private void backToLine(ZoneScene zone, Player player) {
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                zone.getInstance().removeGroundItemNow(item);
            }
            player.placeAt(lineX, lineY);
            zone.walkTo(lineX, lineY);
            paintGroundAround(zone, player);
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }

        // AC3: the reach in units from the tables and in pixels from the code.
        private static void noteReach() {
            Player bare = new Player(CharacterClass.MARAUDER, 0, 0);
            int bareUnits = bare.getReachUnits();
            double barePixels = bare.getReach();
            bare.getEquipment().equip(EquipmentSlot.MAIN_HAND, new Item(ItemBase.DRIFTWOOD_CLUB));
            int clubUnits = bare.getReachUnits();
            double clubPixels = bare.getReach();
            boolean equal = bareUnits == 8 && clubUnits == 11 && Math.abs(barePixels - 69.6) <= 0.5
                    && Math.abs(clubPixels - 95.7) <= 0.5;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "reach: unarmed %d units (Characters r0 MaxAttackDistance 8), Driftwood Club %d units "
                            + "(WeaponTypes r173 RangeMax 11), scale %.1f px per unit -> %.1f px and %.1f px "
                            + "(expected 69.6 and 95.7 within 0.5) -> equal = %b",
                    bareUnits, clubUnits, Player.PIXELS_PER_UNIT, barePixels, clubPixels, equal));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "reach: the blow lands up to ZoneScene's swing reach (130 px) >= the longest start reach %.1f = %b",
                    clubPixels, 130 >= clubPixels));
        }
    }

    // AC4, AC5, AC8: the button held on a Drowned with plenty of life, then the cursor moved
    // 300 px away onto the ground: the player keeps swinging at it and doesn't walk; after
    // it dies the swings stop although the button is still down. Then a second Drowned:
    // released mid-swing, the swing ends and no new one starts. Then a quick click (one
    // update down) on a third: the player walks up and swings once. Frame times of the
    // first 300 updates.
    static class AttackHold implements CaptureScenario {
        private static final String NAME = "attack_hold";
        private static final int SETUP = 30;
        private static final int FRAMES = 300;
        private static final int GIVE_UP = 300;
        // The cursor slides off the Drowned this many updates into the first swing, as it does in
        // play while the character is already hitting; that swing is still under way when it leaves.
        private static final int CURSOR_LEAVES_AFTER = 30;
        // AC4's window: 60 updates with the cursor off the Drowned and the button held.
        private static final int SPEC_WINDOW = 60;
        // The button stays down this long after the cursor left, before the Drowned is killed.
        private static final int HOLD_WINDOW = 120;
        private static final double UPDATES_PER_MILLI = 60 / 1000.0;
        private int cursorLeftAt;
        private int swingsAtLeave;
        private boolean swingUnderWayAtLeave;
        private int step;
        private int stepAt;
        private double angle;
        private double lineX;
        private double lineY;
        private StandingMonster drowned;
        private int pressedAt;
        private int swingsBefore;
        private int firstSwingAt;
        private int secondSwingAt;
        private int swingsAtFirst;
        private double swingX;
        private double swingY;
        private double farthest;
        private boolean keptEveryUpdate;
        private int killedAt;
        private int swingsAtKill;
        private boolean finishedSwing;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone > SETUP + 1 && frames.size() < FRAMES) {
                frames.add(game.getLastFrameMillis());
                if (frames.size() == FRAMES) {
                    noteFrames();
                }
            }
            if (step == 0) {
                if (updatesInZone == SETUP) {
                    clearForCombat(zone);
                    angle = placeForLine(zone, player, 200);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 200 px found near the spawn");
                        game.stop();
                        return;
                    }
                    lineX = player.getFeetX();
                    lineY = player.getFeetY();
                    drowned = sturdyDrowned(zone, player, 150, 61);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Driftwood Club (reach %s px, %d ms per attack; swing animation %d updates at rate 1); "
                                    + "Drowned with %.0f life, not attacking, placed %s px away",
                            NAME, f1(player.getReach()), player.getAttackTimeMillis(),
                            player.getStateDuration(Creature.State.ATTACK), drowned.getMaximumLife(),
                            f1(feetDistance(player, drowned))));
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    next(updatesInZone, 1);
                }
                case 2 -> {
                    if (zone.getCombat().getLog().getSwingCount() > swingsBefore) {
                        firstSwingAt = updatesInZone;
                        swingsAtFirst = zone.getCombat().getLog().getSwingCount() - 1;
                        swingX = player.getFeetX();
                        swingY = player.getFeetY();
                        keptEveryUpdate = true;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: first swing %d updates after the press, at %s px from the Drowned",
                                NAME, updatesInZone - pressedAt, f1(feetDistance(player, drowned))));
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": no swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.stop();
                    }
                }
                case 3 -> {
                    keptEveryUpdate &= zone.getCombat().getAttackTarget() == drowned;
                    farthest = Math.max(farthest, Math.hypot(player.getFeetX() - swingX, player.getFeetY() - swingY));
                    if (secondSwingAt == 0 && zone.getCombat().getLog().getSwingCount() - swingsAtFirst == 2) {
                        secondSwingAt = updatesInZone;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: second swing %d updates after the first = %.0f ms (the club's attack time %d ms, "
                                        + "WeaponTypes r173 Speed 690)", NAME, secondSwingAt - firstSwingAt,
                                (secondSwingAt - firstSwingAt) * 1000.0 / 60, player.getAttackTimeMillis()));
                    }
                    if (updatesInZone == firstSwingAt + CURSOR_LEAVES_AFTER) {
                        // 300 px from the Drowned, on the far side of the player.
                        double cursorX = drowned.getFeetX() - Math.cos(angle) * 300;
                        double cursorY = drowned.getFeetY() - Math.sin(angle) * 300;
                        pointAtWorld(game, zone, cursorX, cursorY);
                        cursorLeftAt = updatesInZone;
                        swingsAtLeave = zone.getCombat().getLog().getSwingCount();
                        swingUnderWayAtLeave = player.getState() == Creature.State.ATTACK;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: %d updates into the first swing (still swinging = %b) the cursor moved to %d,%d: "
                                        + "%s px from the Drowned, open ground there = %b, monster under it = %s",
                                NAME, CURSOR_LEAVES_AFTER, swingUnderWayAtLeave, game.getMouse().getX(),
                                game.getMouse().getY(),
                                f1(Math.hypot(cursorX - drowned.getFeetX(), cursorY - drowned.getFeetY())),
                                zone.isOpenGround(cursorX, cursorY),
                                zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == null ? "none" : "one"));
                    }
                    if (cursorLeftAt > 0 && updatesInZone == cursorLeftAt + 30) {
                        FrameCapture.request("attack_hold");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "attack_hold.png: 30 updates after the cursor left the Drowned: target kept = %b, player "
                                        + "state %s, cursor at %d,%d", zone.getCombat().getAttackTarget() == drowned,
                                player.getState(), game.getMouse().getX(), game.getMouse().getY()));
                    }
                    if (cursorLeftAt > 0 && updatesInZone == cursorLeftAt + SPEC_WINDOW - 1) {
                        // The 60 updates with the cursor off (0 to 59 after it left): the swing that was
                        // under way when it left, plus the ones started inside, at the club's own pace.
                        int started = zone.getCombat().getLog().getSwingCount() - swingsAtLeave;
                        int swings = started + (swingUnderWayAtLeave ? 1 : 0);
                        double perAttack = player.getAttackTimeMillis() * UPDATES_PER_MILLI;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: AC4: button held, cursor 300 px off the Drowned for %d updates: swings = %d "
                                        + "(at least 3 = %b: 1 under way when the cursor left = %b, %d started inside, one "
                                        + "every %d ms = %.1f updates, WeaponTypes r173 Speed 690); target kept = %b; player "
                                        + "moved at most %s px from where it first swung -> player walked toward cursor = %b; "
                                        + "Drowned life %.0f / %.0f",
                                NAME, SPEC_WINDOW, swings, swings >= 3, swingUnderWayAtLeave, started,
                                player.getAttackTimeMillis(), perAttack, keptEveryUpdate, f1(farthest), farthest >= 20,
                                drowned.getLife(), drowned.getMaximumLife()));
                    }
                    if (cursorLeftAt > 0 && updatesInZone >= cursorLeftAt + HOLD_WINDOW) {
                        int started = zone.getCombat().getLog().getSwingCount() - swingsAtLeave;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: still held after %d updates with the cursor off: %d more swings started, target "
                                        + "kept = %b, player walked toward cursor = %b",
                                NAME, HOLD_WINDOW, started, keptEveryUpdate, farthest >= 20));
                        zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 10));
                        killedAt = updatesInZone;
                        swingsAtKill = zone.getCombat().getLog().getSwingCount();
                        swingX = player.getFeetX();
                        swingY = player.getFeetY();
                        next(updatesInZone, 1);
                    }
                }
                case 4 -> {
                    if (updatesInZone == killedAt + 1) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: Drowned killed with a strike (dead = %b), one update later: target cleared = %b",
                                NAME, drowned.isDead(), zone.getCombat().getAttackTarget() == null));
                    }
                    if (updatesInZone >= killedAt + 30) {
                        double moved = Math.hypot(player.getFeetX() - swingX, player.getFeetY() - swingY);
                        int swings = zone.getCombat().getLog().getSwingCount() - swingsAtKill;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: button still held 30 updates after the kill: target = %s, swings started = %d "
                                        + "(stopped swinging = %b), player moved %s px, player state %s",
                                NAME, zone.getCombat().getAttackTarget() == null ? "none" : "a monster", swings, swings == 0,
                                f1(moved), player.getState()));
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 2);
                    }
                }
                case 5 -> {
                    // A second Drowned, to let the button go while it still lives.
                    zone.getInstance().removeMonstersNowIf(Monster::isDead);
                    backToLine(zone, player);
                    drowned = sturdyDrowned(zone, player, 150, 62);
                    next(updatesInZone, 2);
                }
                case 6 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    next(updatesInZone, 1);
                }
                case 7 -> {
                    // Two swings, then let go 10 updates into the second.
                    if (zone.getCombat().getLog().getSwingCount() >= swingsBefore + 2 && player.getState() == Creature.State.ATTACK
                            && player.getStateUpdates() >= 10) {
                        game.getMouse().setLeftPressed(false);
                        swingsAtKill = zone.getCombat().getLog().getSwingCount();
                        killedAt = updatesInZone;
                        finishedSwing = false;
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": no second swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.stop();
                    }
                }
                case 8 -> {
                    if (updatesInZone == killedAt + 1) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: second Drowned (alive, %.0f life): button released 10 updates into a swing: target "
                                        + "after release = %s, swing in progress still playing = %b",
                                NAME, drowned.getLife(), zone.getCombat().getAttackTarget() == null ? "none" : "the Drowned",
                                player.getState() == Creature.State.ATTACK));
                    }
                    finishedSwing |= player.getState() != Creature.State.ATTACK;
                    if (updatesInZone >= killedAt + 90) {
                        int swings = zone.getCombat().getLog().getSwingCount() - swingsAtKill;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: 90 updates after the release: the swing in progress ended = %b, new swings = %d "
                                        + "(no new swing = %b), Drowned alive = %b",
                                NAME, finishedSwing, swings, swings == 0, !drowned.isDead()));
                        next(updatesInZone, 1);
                    }
                }
                case 9 -> {
                    // A quick click (one update down) on a third Drowned, 200 px away.
                    zone.getInstance().removeMonsterNow(drowned);
                    backToLine(zone, player);
                    drowned = sturdyDrowned(zone, player, 200, 63);
                    next(updatesInZone, 2);
                }
                case 10 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    pressedAt = updatesInZone;
                    next(updatesInZone, 1);
                }
                case 11 -> {
                    game.getMouse().setLeftPressed(false);
                    next(updatesInZone, 200);
                }
                case 12 -> {
                    int swings = zone.getCombat().getLog().getSwingCount() - swingsBefore;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: quick click (button down 1 update) on a Drowned 200 px away: 200 updates later the "
                                    + "player is %s px from it, swings = %d (one = %b), target = %s",
                            NAME, f1(feetDistance(player, drowned)), swings, swings == 1,
                            zone.getCombat().getAttackTarget() == null ? "none" : "the Drowned"));
                    zone.getInstance().removeMonsterNow(drowned);
                    game.getMouse().release();
                    next(updatesInZone, 2);
                }
                default -> {
                    if (frames.size() >= FRAMES) {
                        game.stop();
                    }
                }
            }
        }

        // A standing Drowned that doesn't fight back, with life for many blows.
        private StandingMonster sturdyDrowned(ZoneScene zone, Player player, double distance, long seed) {
            StandingMonster monster = standingAt(zone, player, angle, distance, seed);
            monster.setMaximumLife(100000);
            monster.refillLife();
            return monster;
        }

        private void backToLine(ZoneScene zone, Player player) {
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                zone.getInstance().removeGroundItemNow(item);
            }
            player.placeAt(lineX, lineY);
            zone.walkTo(lineX, lineY);
            paintGroundAround(zone, player);
        }

        private void noteFrames() {
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / frames.size();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: frame time over %d updates: average %.2f ms (under 16.7 = %b), slowest %.2f ms (under 50 = %b)",
                    NAME, frames.size(), average, average < 16.7, slowest, slowest < 50));
            FrameCapture.note(frameTimeSummary(NAME + " frame time (update + draw)", frames));
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }
    }

    // AC6: Shift held and the button down on empty ground 400 px away: the player swings
    // toward the cursor where it stands, a Drowned out of reach keeps its life. Then a Drowned
    // placed in reach toward the cursor loses life to those swings.
    static class AttackShift implements CaptureScenario {
        private static final String NAME = "attack_shift";
        private static final String SHOT = "attack_shift";
        private int step;
        private int stepAt;
        private double angle;
        private double cursorX;
        private double cursorY;
        private double startX;
        private double startY;
        private double farthest;
        private int pressedAt;
        private int swingsBefore;
        private StandingMonster far;
        private StandingMonster near;
        private double nearLife;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (step == 0) {
                if (updatesInZone == 30) {
                    clearForCombat(zone);
                    angle = placeForLine(zone, player, 420);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 420 px found near the spawn");
                        game.stop();
                        return;
                    }
                    cursorX = player.getFeetX() + Math.cos(angle) * 400;
                    cursorY = player.getFeetY() + Math.sin(angle) * 400;
                    // Out of reach, to one side, where the swing toward the cursor can't touch it.
                    far = standingAt(zone, player, angle - Math.PI / 2, 260, 71);
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1 -> {
                    pointAtWorld(game, zone, cursorX, cursorY);
                    game.getGamePad().press(KeyEvent.VK_SHIFT);
                    game.getMouse().setLeftPressed(true);
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Shift held, button pressed on empty ground at %d,%d: %s px from the player (open ground "
                                    + "= %b, monster under it = %s); a Drowned stands %s px away to the side (reach %s px)",
                            NAME, game.getMouse().getX(), game.getMouse().getY(),
                            f1(Math.hypot(cursorX - startX, cursorY - startY)), zone.isOpenGround(cursorX, cursorY),
                            zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == null ? "none" : "one",
                            f1(feetDistance(player, far)), f1(player.getReach())));
                    next(updatesInZone, 1);
                }
                case 2 -> {
                    farthest = Math.max(farthest, Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY));
                    if (updatesInZone >= pressedAt + 60) {
                        int swings = zone.getCombat().getLog().getSwingCount() - swingsBefore;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: 60 updates with Shift and the button held: player moved at most %s px -> moved = %b; "
                                        + "swings = %d (at least 2 = %b); target = %s; Drowned out of reach %.1f / %.0f "
                                        + "(full life = %b)",
                                NAME, f1(farthest), farthest >= 2, swings, swings >= 2,
                                zone.getCombat().getAttackTarget() == null ? "none" : "a monster", far.getLife(), far.getMaximumLife(),
                                far.getLife() == far.getMaximumLife()));
                        next(updatesInZone, 0);
                    }
                }
                case 3 -> {
                    // The shot in the middle of a swing.
                    if (player.getState() == Creature.State.ATTACK && player.getStateProgress() >= 0.3) {
                        FrameCapture.request(SHOT);
                        Engine.Facing towards = Engine.Facing.fromVector(cursorX - player.getFeetX(),
                                cursorY - player.getFeetY());
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: player state %s, facing %s, towards the cursor = %b; moved %s px since the press; "
                                        + "Drowned out of reach %.1f / %.0f (full life = %b)",
                                SHOT, player.getState(), player.getFacing(), towards == player.getFacing(),
                                f1(Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY)), far.getLife(),
                                far.getMaximumLife(), far.getLife() == far.getMaximumLife()));
                        next(updatesInZone, 2);
                    } else if (updatesInZone > pressedAt + 200) {
                        FrameCapture.note(SHOT + ": no swing pose found  <-- WRONG");
                        next(updatesInZone, 2);
                    }
                }
                case 4 -> {
                    // In reach and in the swing's cone: toward the cursor, 60 px away.
                    near = standingAt(zone, player, angle, 60, 72);
                    near.setMaximumLife(1000);
                    near.refillLife();
                    nearLife = near.getLife();
                    swingsBefore = zone.getCombat().getLog().getSwingCount();
                    next(updatesInZone, 60);
                }
                case 5 -> {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: a Drowned placed %s px away toward the cursor (in reach and in the cone), 60 more updates "
                                    + "with Shift held: swings %d, its life %.1f -> %.1f (dropped = %b); player moved at "
                                    + "most %s px in all; target = %s",
                            NAME, f1(feetDistance(player, near)), zone.getCombat().getLog().getSwingCount() - swingsBefore, nearLife,
                            near.getLife(), near.getLife() < nearLife,
                            f1(Math.max(farthest, Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY))),
                            zone.getCombat().getAttackTarget() == null ? "none" : "a monster"));
                    game.getMouse().setLeftPressed(false);
                    game.getGamePad().release(KeyEvent.VK_SHIFT);
                    game.getMouse().release();
                    next(updatesInZone, 2);
                }
                default -> game.stop();
            }
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }
    }
}
