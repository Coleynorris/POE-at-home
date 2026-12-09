package Exile.world;

import Exile.items.EquipmentSlot;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.items.StartingKit;
import Engine.Cooldown;
import java.awt.*;

// The keys and the mouse in a zone: the panel keys, the flasks, Escape, and the clicks that send the
// player walking, talking or picking up.
public final class ZoneInput {
    private final ZoneScene zone;

    ZoneInput(ZoneScene zone) {
        this.zone = zone;
    }

    static final double ARRIVAL_DISTANCE = 6;
    // The player can't walk closer than this to a monster.
    public static final double MONSTER_SPACING = 40;
    static final int REPATH_UPDATES = 10;
    // Updates without getting closer to a clicked point before the player gives up.
    static final int GIVE_UP_AFTER = 45;
    boolean menuWasPressed;
    boolean hurtWasPressed;
    boolean inventoryWasPressed;
    boolean testItemWasPressed;
    boolean testingKitWasPressed;
    final boolean[] flaskWasPressed = new boolean[5];
    static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
    boolean keyBindingWasPressed;
    boolean uiKitWasPressed;
    boolean journalWasPressed;
    boolean questTrackerWasPressed;
    public boolean swungAtTarget;
    // Updates before a route that no longer fits may be searched again.
    final Cooldown repath = new Cooldown();
    public int clicksDuringCharge;

    // While the player is dead a new left click goes to the death panel only: it never
    // moves the player or attacks (the click is kept until the button is released).
    void clickWhileDead(int x, int y) {
        zone.clickTaken = true;
        zone.hasTarget = false;
        zone.attackTarget = null;
        switch (zone.deathPanel.buttonAt(x, y)) {
            case TOWN -> zone.deathPanel.ignoreTownClick();
            case CHECKPOINT -> zone.resurrectAtCheckpoint();
            default -> { }
        }
    }

    // A new Escape press, as in PoE 1: it stops a currency orb in use, else closes one open
    // panel (the topmost kind first, the inventory last), else opens the menu. It never quits
    // the game. Returns true if it closed something, false if it opened the menu or did
    // nothing (the player is dead: the death panel stays, alone).
    public boolean takeEscape() {
        if (zone.player.isDead()) {
            return false;
        }
        // Escape stops using a currency orb first (nothing is spent).
        if (zone.inventoryPanel.isUsing()) {
            zone.inventoryPanel.stopUsing();
            return true;
        }
        if (zone.escapeMenu.isOpen()) {
            zone.escapeMenu.close();
            return true;
        }
        // The sell window and the inventory beside it close together.
        if (zone.vendorPanel.isOpen()) {
            zone.vendorPanel.close();
            return true;
        }
        if (zone.buyPanel.isOpen()) {
            zone.buyPanel.close();
            return true;
        }
        // The stash window too, with the inventory.
        if (zone.stashPanel.isOpen()) {
            zone.stashPanel.close();
            return true;
        }
        // The talk window closes whole: the speech and the list in one press.
        if (zone.talkPanel.isOpen()) {
            zone.talkPanel.close();
            return true;
        }
        if (zone.keyBindingPanel.isOpen()) {
            zone.keyBindingPanel.close();
            return true;
        }
        if (zone.worldPanel.isOpen()) {
            zone.worldPanel.close();
            return true;
        }
        if (zone.uiKitPanel.isOpen()) {
            zone.uiKitPanel.close();
            return true;
        }
        if (zone.treeScreen.isOpen()) {
            zone.treeScreen.toggle();
            return true;
        }
        if (zone.characterPanel.isOpen()) {
            zone.characterPanel.close();
            return true;
        }
        if (zone.inventoryPanel.isOpen()) {
            zone.inventoryPanel.toggle();
            return true;
        }
        zone.escapeMenu.open();
        return false;
    }

    // C opens or closes the character screen, I the inventory; H hurts the player (to
    // test the life globe); T adds a random item to the bag (to test the inventory);
    // O opens or closes the key binding screen, U the world panel, Y the UI kit's test
    // panel. wheel: notches
    // turned since the last update.
    void updateKeys(int wheel) {
        zone.keyBindingPanel.update();
        boolean keyBindingPressed = zone.gamePad.isKeyBindingPressed();
        if (keyBindingPressed && !keyBindingWasPressed) {
            zone.keyBindingPanel.toggle();
        }
        keyBindingWasPressed = keyBindingPressed;
        boolean uiKitPressed = zone.gamePad.isUiKitPressed();
        if (uiKitPressed && !uiKitWasPressed) {
            zone.uiKitPanel.toggle();
        }
        uiKitWasPressed = uiKitPressed;
        boolean journalPressed = zone.gamePad.isJournalPressed();
        if (journalPressed && !journalWasPressed) {
            zone.worldPanel.toggle();
            if (zone.worldPanel.isOpen()) {
                zone.closeBesideWorldPanel();
            }
        }
        journalWasPressed = journalPressed;
        boolean questTrackerPressed = zone.gamePad.isQuestTrackerPressed();
        if (questTrackerPressed && !questTrackerWasPressed) {
            zone.questTracker.toggle();
        }
        questTrackerWasPressed = questTrackerPressed;
        boolean menuPressed = zone.gamePad.isCharacterMenuPressed();
        if (menuPressed && !menuWasPressed) {
            zone.characterPanel.toggle();
            // As in the game, opening a panel closes the talk window; the world panel, docked
            // to the same left edge, gives its place.
            if (zone.characterPanel.isOpen()) {
                zone.talkPanel.close();
                zone.worldPanel.close();
                zone.stashPanel.closeAlone();
            }
        }
        menuWasPressed = menuPressed;
        boolean hurtPressed = zone.gamePad.isFlinchPressed();
        if (hurtPressed && !hurtWasPressed) {
            // Test key: a fifth of the life, and the flinch it showed before stun was
            // rolled (a 20% hit can no longer stun by itself, see Defences.stunChance).
            zone.player.takeDamage(zone.player.getMaximumLife() * 0.2);
            if (!zone.player.isDead()) {
                zone.player.flinch();
            }
        }
        hurtWasPressed = hurtPressed;
        boolean inventoryPressed = zone.gamePad.isInventoryPressed();
        if (inventoryPressed && !inventoryWasPressed) {
            zone.inventoryPanel.toggle();
            if (zone.inventoryPanel.isOpen()) {
                zone.talkPanel.close();
            }
        }
        inventoryWasPressed = inventoryPressed;
        boolean testItemPressed = zone.gamePad.isTestItemPressed();
        if (testItemPressed && !testItemWasPressed) {
            zone.player.getInventory().add(zone.itemGenerator.random());
        }
        testItemWasPressed = testItemPressed;
        boolean testingKitPressed = zone.gamePad.isTestingKitPressed();
        if (testingKitPressed && !testingKitWasPressed) {
            // Shift + J (testing): the scenarios' sample items into the stash instead.
            if (zone.gamePad.isStandStillPressed()) {
                StartingKit.fillStash(zone.stash);
            } else if (zone.gamePad.isMoveItemPressed()) {
                // Ctrl + J (testing): one of every skill and support gem; what doesn't fit the bag
                // lands at the player's feet.
                for (Item gem : StartingKit.allGems()) {
                    if (!zone.player.getInventory().add(gem)) {
                        zone.dropAtFeet(gem);
                    }
                }
            } else {
                StartingKit.giveTesting(zone.player);
            }
        }
        testingKitWasPressed = testingKitPressed;
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            boolean flaskPressed = zone.gamePad.isFlaskPressed(i);
            if (flaskPressed && !flaskWasPressed[i]) {
                zone.player.useFlask(FLASK_SLOTS[i]);
            }
            flaskWasPressed[i] = flaskPressed;
        }

        // A new left click goes to the open windows first (the inventory is drawn on top),
        // then drops the item on the cursor, then picks up a ground item; if any of
        // these uses it, the player doesn't walk until the button is released.
        boolean left = zone.mouse.isLeftPressed();
        int mx = zone.mouse.getX();
        int my = zone.mouse.getY();
        // Shift + click on a stack in the bag takes one off it.
        zone.inventoryPanel.setSplitKeyHeld(zone.gamePad.isStandStillPressed());
        // Ctrl + click moves an item between the bag and an open sell window.
        zone.vendorPanel.setMoveKeyHeld(zone.gamePad.isMoveItemPressed());
        // Ctrl + click buys straight into the bag from the purchase window.
        zone.buyPanel.setMoveKeyHeld(zone.gamePad.isMoveItemPressed());
        // ... and between the bag and the open stash; Shift takes one off a stack there too.
        zone.stashPanel.setMoveKeyHeld(zone.gamePad.isMoveItemPressed());
        zone.stashPanel.setSplitKeyHeld(zone.gamePad.isStandStillPressed());
        if (left && !zone.leftWasPressed && zone.player.isDead()) {
            clickWhileDead(mx, my);
        } else if (left && !zone.leftWasPressed) {
            // Every new click ends the old attack target: a window, an item label or the
            // ground takes it, or it picks a new monster below.
            zone.attackTarget = null;
            // ... and the walk to an NPC (unless the click is on an NPC again, below), a barrel
            // or a chest.
            zone.talkTarget = null;
            zone.containerTarget = null;
            zone.getExits().exitTarget = null;
            zone.portalTarget = null;
            long now = System.currentTimeMillis();
            // The windows are asked from the top one down (the NPC talk window, the UI kit's
            // test panel, then the key binding screen); a click anywhere on an open window is
            // used up by it, even on its empty stone, so it never walks the player.
            // The sell window comes before the inventory: its Ctrl + click takes a bag item.
            // The escape menu is drawn over everything, so it is asked first; a click beside it
            // is a normal world click and leaves it open.
            zone.clickTaken = zone.escapeMenu.press(mx, my, now) || zone.talkPanel.press(mx, my, now) || zone.worldPanel.press(mx, my, now) || zone.uiKitPanel.press(mx, my, now)
                    || zone.keyBindingPanel.press(mx, my, now) || zone.vendorPanel.press(mx, my, now) || zone.buyPanel.press(mx, my, now)
                    || zone.stashPanel.press(mx, my, now) || zone.inventoryPanel.press(mx, my, now) || zone.characterPanel.press(mx, my, now)
                    || zone.isOverWindow(mx, my);
            // A pin of the world panel opened for travel: the game goes there.
            String waypoint = zone.worldPanel.takeTravel();
            if (waypoint != null) {
                zone.waypointRequest = waypoint;
            }
            if (!zone.clickTaken && zone.hud.isOverPointsButton(zone.player, mx, my)) {
                zone.treeScreen.toggle();
                zone.clickTaken = true;
            }
            // A gem's "+" at the right edge: the gem levels up and the click never walks.
            Item gemToLevel = zone.clickTaken ? null : zone.hud.gemButtonAt(zone.player, mx, my);
            if (gemToLevel != null) {
                zone.player.levelUpGem(gemToLevel);
                zone.clickTaken = true;
            }
            // A click on the world during a charge or a jump does nothing (it can't be steered or cut
            // short); the press stays spent until the button is let go.
            if (!zone.clickTaken && zone.player.isDashing()) {
                zone.clickTaken = true;
                clicksDuringCharge++;
            }
            if (!zone.clickTaken && zone.inventoryPanel.getHeld() != null) {
                zone.dropHeldItem();
                zone.clickTaken = true;
            }
            // A click outside the windows while an orb is in use puts the orb away.
            if (!zone.clickTaken && zone.inventoryPanel.isUsing()) {
                zone.inventoryPanel.stopUsing();
                zone.clickTaken = true;
            }
            if (!zone.clickTaken) {
                GroundItem item = zone.groundLabels.labelAt(mx, my);
                zone.pickingUp = item;
                if (item != null) {
                    zone.targetX = item.x();
                    zone.targetY = item.y();
                    zone.hasTarget = true;
                    zone.bestDistance = Double.MAX_VALUE;
                    zone.clickTaken = true;
                }
            }
            // A click on an NPC walks up to it (or talks at once if it is near); the press is
            // spent on it, so it never also attacks or walks past it.
            Npc npc = zone.clickTaken ? null : zone.npcAt(mx, my);
            if (npc != null) {
                zone.clickTaken = true;
                if (zone.distanceTo(npc) <= ZoneScene.TALK_RANGE) {
                    zone.startTalk(npc);
                } else {
                    zone.talkTarget = npc;
                    zone.walkTo(npc.getFeetX(), npc.getFeetY());
                    zone.route = null;
                }
            }
            // A click on a monster attacks it (with Shift held the click swings in place
            // instead, see updateClickAttack).
            Monster clicked = zone.clickTaken || zone.gamePad.isStandStillPressed() ? null : zone.monsterUnder(mx, my, true);
            if (clicked != null) {
                zone.attackTarget = clicked;
                swungAtTarget = false;
                zone.hasTarget = false;
                zone.route = null;
                zone.bestDistance = Double.MAX_VALUE;
                zone.updatesWithoutProgress = 0;
            }
            // A click on a standing barrel walks up to it and attacks it; on a closed chest,
            // walks up to it and opens it; on the waypoint, walks to its ring's edge and opens the
            // world panel (updateContainerTarget). The press is spent on it.
            Container container = zone.clickTaken || clicked != null || zone.gamePad.isStandStillPressed() ? null
                    : zone.containerAt(mx, my);
            if (container != null) {
                zone.clickTaken = true;
                zone.containerTarget = container;
                zone.walkTo(container.getFootX(), container.getFootY());
                zone.route = null;
            }
            // A click on a town portal walks into it (updatePortalTarget); the press is spent on it.
            TownPortal portal = zone.clickTaken || clicked != null || zone.gamePad.isStandStillPressed() ? null : zone.getZonePortals().portalAt(mx, my);
            if (portal != null) {
                zone.clickTaken = true;
                zone.getZonePortals().clickPortal(portal);
            }
            // A click on a zone exit walks to it (open) or says why not (closed); the press is
            // spent on it either way, so holding the button doesn't walk on.
            ZoneMap.Exit exit = zone.clickTaken || clicked != null || zone.gamePad.isStandStillPressed() ? null : zone.getExits().exitAt(mx, my);
            if (exit != null) {
                zone.clickTaken = true;
                zone.getExits().clickExit(exit, mx, my);
            }
        } else if (!left) {
            zone.clickTaken = false;
        }
        zone.leftWasPressed = left;
        boolean right = zone.mouse.isRightPressed();
        if (right && !zone.rightWasPressed) {
            zone.inventoryPanel.rightPress(mx, my);
        }
        zone.rightWasPressed = right;
        zone.inventoryPanel.drag(mx, my, left);
        // The "requirements not met" line's time.
        zone.inventoryPanel.update();
        zone.characterPanel.drag(mx, my, left);
        zone.keyBindingPanel.drag(mx, my, left);
        // The menu's button looks and releases (Resume, Options and Exit Game act on release).
        zone.escapeMenu.update(mx, my, left);
        // Its buttons' looks and releases, its list's thumb drag and wheel, its title bar drag.
        zone.uiKitPanel.update(mx, my, left, wheel);
        // The world panel's quest list selection and refusal line; its content follows the flags.
        zone.worldPanel.update(mx, my, left, wheel);
        // Its rows' and buttons' looks and releases, the speech's scrolling.
        zone.talkPanel.update(mx, my, left, wheel);
        // The sell window's button and tab looks and releases. It goes with the inventory: the
        // inventory closed (I, its X) closes it too, giving the offered items back.
        zone.vendorPanel.update(mx, my, left, wheel);
        if (zone.vendorPanel.isOpen() && !zone.inventoryPanel.isOpen()) {
            zone.vendorPanel.close();
        }
        // The purchase window goes with the inventory the same way.
        zone.buyPanel.update(mx, my, left, wheel);
        if (zone.buyPanel.isOpen() && !zone.inventoryPanel.isOpen()) {
            zone.buyPanel.close();
        }
        // The stash window goes with the inventory the same way.
        zone.stashPanel.update(mx, my, left, wheel);
        if (zone.stashPanel.isOpen() && !zone.inventoryPanel.isOpen()) {
            zone.stashPanel.close();
        }
    }

    // A press sets where to go; holding the button keeps moving that point with the cursor.
    // Not while it attacks a monster (the walking point is the monster) or Shift holds the
    // player in place.
    void updateMovement() {
        // A charge or a jump moves the player by itself; the mouse is read again once it is over.
        if (zone.player.isDashing()) {
            if (zone.player.getDash().isJump()) {
                zone.combat.getMovement().updateLeap();
            } else {
                zone.combat.getMovement().updateCharge();
            }
            return;
        }
        boolean pressed = zone.mouse.isLeftPressed() && !zone.clickTaken;
        boolean held = pressed && zone.attackTarget == null && !zone.gamePad.isStandStillPressed();
        if (held) {
            zone.targetX = zone.camera.toWorldX(zone.mouse.getX());
            zone.targetY = zone.camera.toWorldY(zone.mouse.getY());
            zone.hasTarget = true;
            zone.bestDistance = Double.MAX_VALUE;
        }
        // While casting Portal the player stands still; a click's walk starts when it ends.
        if (!zone.hasTarget || !zone.player.canAct() || zone.getZonePortals().isCastingPortal()) {
            zone.player.stop();
            return;
        }
        double dx = zone.targetX - zone.player.getFeetX();
        double dy = zone.targetY - zone.player.getFeetY();
        double distance = Math.hypot(dx, dy);
        if (distance <= ARRIVAL_DISTANCE) {
            zone.hasTarget = false;
            zone.player.stop();
            return;
        }
        // Around walls: follow a route found by the path finder. While the button is held
        // the target moves with the cursor, so the route is found again now and then.
        double goalX = zone.targetX;
        double goalY = zone.targetY;
        double left = distance;
        if (zone.pathFinder.isClear(zone.player.getFeetX(), zone.player.getFeetY(), zone.targetX, zone.targetY)) {
            zone.route = null;
        } else {
            repath.tick();
            boolean keep = zone.route != null && (zone.route.leadsTo(zone.targetX, zone.targetY, PathFinder.CELL * 2)
                    || zone.route.retarget(zone.pathFinder, zone.targetX, zone.targetY, zone.player.getFeetX(), zone.player.getFeetY()));
            if (zone.route == null || (!keep && repath.isReady())) {
                zone.route = new Route(zone.pathFinder.find(zone.player.getFeetX(), zone.player.getFeetY(), zone.targetX, zone.targetY,
                        ZoneScene.PLAYER_SEARCH_CELLS), zone.targetX, zone.targetY);
                repath.start(REPATH_UPDATES);
            }
            double[] waypoint = zone.route.next(zone.player.getFeetX(), zone.player.getFeetY());
            if (waypoint != null) {
                goalX = waypoint[0];
                goalY = waypoint[1];
                left = zone.route.remaining(zone.player.getFeetX(), zone.player.getFeetY());
            }
        }
        dx = goalX - zone.player.getFeetX();
        dy = goalY - zone.player.getFeetY();
        // After a click (button released), give up when nothing brings the player any
        // closer (the target can't be reached), instead of rubbing against a wall forever.
        if (left < zone.bestDistance - 1) {
            zone.bestDistance = left;
            zone.updatesWithoutProgress = 0;
        } else if (!pressed && ++zone.updatesWithoutProgress > GIVE_UP_AFTER) {
            zone.hasTarget = false;
            // A monster clicked once that can't be reached is let go too.
            zone.attackTarget = null;
            zone.player.stop();
            return;
        }
        if (!zone.ground.step(zone.player, dx, dy, Math.min(zone.player.getSpeed(), Math.hypot(dx, dy)), ZoneScene.BODY_RADIUS,
                zone.instance.getMonsters(), MONSTER_SPACING)) {
            zone.player.stop();
            if (!pressed) {
                zone.hasTarget = false;
            }
        }
    }
}
