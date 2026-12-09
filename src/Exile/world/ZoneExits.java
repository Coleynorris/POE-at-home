package Exile.world;

import java.awt.*;
import java.util.List;

// The exits of a zone: which one is under the cursor, whether its lock is open, its label, and the
// click that travels through it.
public final class ZoneExits {
    private final ZoneScene zone;

    ZoneExits(ZoneScene zone) {
        this.zone = zone;
    }

    // Zone exits (spec 026): the mouse on an exit's tiles, or this close to them, points at
    // it and shows the area behind it in a label next to the cursor (ground label style).
    public static final double EXIT_HOVER_REACH = 40;
    // A click on a closed exit says why for 2 s in the middle of the screen (above the
    // player's head); a lock opening shows its line at the top middle for 4 s, above the
    // objective banner (BANNER_TOP).
    public static final int CLOSED_LINE_UPDATES = 120;
    public static final int OPEN_LINE_UPDATES = 240;
    public static final String GATE_CLOSED = "The gate is closed";
    public static final String NO_RETURN = "You cannot go back there";
    public static final String NOT_BUILT = "(not built yet)";
    // The objective banner's top, the same in every frame (spec 025: about 150; 170 keeps it
    // under the boss bar at the top edge and under the FPS line drawn at y 160 beside an open
    // inventory).
    public static final int BANNER_TOP = 170;
    String lastExitLabel;
    // The exit a click is walking the player to (it travels on reaching one of its tiles), or null.
    ZoneMap.Exit exitTarget;
    public int closedLineLeft;
    int openLineLeft;

    // The exit under a screen point (on its tiles or within EXIT_HOVER_REACH of them), or
    // null; none over a window.
    public ZoneMap.Exit exitAt(int screenX, int screenY) {
        if (zone.isOverWindow(screenX, screenY)) {
            return null;
        }
        return zone.map.exitNear(zone.camera.toWorldX(screenX), zone.camera.toWorldY(screenY), EXIT_HOVER_REACH);
    }

    // The exit's label: the name of the area behind it (from the area file), and "(not built
    // yet)" when that area has no map.
    public String exitLabel(ZoneMap.Exit exit) {
        String target = exit.getTarget();
        if (target == null || !zone.graph.contains(target)) {
            return NOT_BUILT;
        }
        AreaDefinition behind = zone.graph.get(target);
        return behind.hasMap() ? behind.getName() : behind.getName() + " " + NOT_BUILT;
    }

    // Why an exit can't be used now ("no map", "no return", "locked: <flag>"), or null when open.
    public String exitClosedReason(ZoneMap.Exit exit) {
        String target = exit.getTarget();
        if (target == null || !zone.graph.contains(target) || !zone.graph.get(target).hasMap()) {
            return "no map";
        }
        if (exit.isNoReturn()) {
            return "no return";
        }
        if (!isLockOpen(exit)) {
            return "locked: " + exit.getLock();
        }
        return null;
    }

    // "true", or "false (why)", for the notes.
    public String describeExitOpen(ZoneMap.Exit exit) {
        String closed = exitClosedReason(exit);
        return closed == null ? "true" : "false (" + closed + ")";
    }

    boolean isLockOpen(ZoneMap.Exit exit) {
        return exit.getLock() == null || zone.questFlags.has(exit.getLock());
    }

    // The line a click on a closed exit shows.
    static String closedLineFor(String reason) {
        if (reason.startsWith("locked")) {
            return GATE_CLOSED;
        }
        return reason.equals("no return") ? NO_RETURN : NOT_BUILT;
    }

    // A click on an exit: an open one walks the player to its tile nearest the click; a closed
    // one leaves him where he is and says why.
    void clickExit(ZoneMap.Exit exit, int screenX, int screenY) {
        String closed = exitClosedReason(exit);
        if (closed != null) {
            zone.hasTarget = false;
            zone.route = null;
            zone.player.stop();
            zone.closedLine = closedLineFor(closed);
            closedLineLeft = CLOSED_LINE_UPDATES;
            System.out.println("Exit to " + exitLabel(exit) + " closed (" + closed + "): \"" + zone.closedLine + "\"");
            return;
        }
        exitTarget = exit;
        double[] tile = zone.map.nearestTileCentre(exit, zone.camera.toWorldX(screenX), zone.camera.toWorldY(screenY));
        zone.walkTo(tile[0], tile[1]);
        zone.route = null;
    }

    // Walking to a clicked exit: on one of its tiles, the game is asked to travel. Standing
    // on an exit without having clicked it loads nothing. A walk that ended short forgets it.
    void updateExitTarget() {
        if (exitTarget == null) {
            return;
        }
        if (zone.player.isDead() || exitClosedReason(exitTarget) != null) {
            exitTarget = null;
            return;
        }
        if (zone.map.exitAtPoint(zone.player.getFeetX(), zone.player.getFeetY()) == exitTarget) {
            zone.travelRequest = exitTarget.getTarget();
            exitTarget = null;
            zone.hasTarget = false;
            zone.route = null;
            zone.player.stop();
        } else if (!zone.hasTarget) {
            exitTarget = null;
        }
    }

    // A lock opening (Hillock's death opens the Strand's gate) shows its line, and the timers.
    void updateExitLocks() {
        List<ZoneMap.Exit> exits = zone.map.getExits();
        for (int i = 0; i < exits.size(); i++) {
            boolean open = isLockOpen(exits.get(i));
            if (open && !zone.exitWasOpen[i] && exits.get(i).getOpenLine() != null) {
                zone.openLine = exits.get(i).getOpenLine();
                openLineLeft = OPEN_LINE_UPDATES;
                System.out.println("Exit to " + exitLabel(exits.get(i)) + " opened: \"" + zone.openLine
                        + "\" (W:Hillock, unverified: not in T:npctextaudio)");
            }
            zone.exitWasOpen[i] = open;
        }
        if (closedLineLeft > 0 && --closedLineLeft == 0) {
            zone.closedLine = null;
        }
        if (openLineLeft > 0 && --openLineLeft == 0) {
            zone.openLine = null;
        }
    }

    // The exit a click is walking to, or null (capture scenarios).
    public ZoneMap.Exit getExitTarget() {
        return exitTarget;
    }

    // The exit label last drawn, or null (capture scenarios).
    public String getLastExitLabel() {
        return lastExitLabel;
    }
}
