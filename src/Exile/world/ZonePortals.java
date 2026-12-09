package Exile.world;

import Exile.actors.Creature;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Engine.Facing;
import java.awt.*;
import java.util.List;

// The town portals of a zone: casting a Portal Scroll, the portals standing in the zone, hovering and
// entering one.
public final class ZonePortals {
    private final ZoneScene zone;

    ZonePortals(ZoneScene zone) {
        this.zone = zone;
    }

    // Portal Scroll (spec 043): the portal opens this far from the player's feet, toward the
    // cursor, on open ground with this much room; a click on it walks the player until his feet
    // are this close, then he goes through. He arrives this far below the portal on the other side
    // (reference F6: 80-120 px, unverified). The refusal's line (wording unverified) shows in red
    // for 2 s where the closed exit's line goes.
    public static final double PORTAL_DISTANCE = 60;
    static final double PORTAL_ROOM = ZoneScene.BODY_RADIUS * 2;
    public static final double PORTAL_ENTER_REACH = 40;
    public static final double PORTAL_ARRIVAL_DISTANCE = 100;
    public static final String NO_PORTALS = "You cannot use portals here";
    // In the town the twin stands this far from the waypoint (not in the game data: unverified).
    static final double TWIN_FROM_WAYPOINT_X = -220;
    static final double TWIN_FROM_WAYPOINT_Y = 80;
    // How often the zone asks the cache to drop the instances that expired (updates).
    static final int EXPIRY_CHECK_UPDATES = 60;
    // The Portal cast: updates left (0: none running), its length, the stack right-clicked
    // (one scroll is taken from it when the portal opens) and where the cursor was.
    int portalCastLeft;
    int portalCastUpdates;
    Item castScroll;
    double castAimX;
    double castAimY;
    // The refusal's red line and the updates it still shows, and why the last cast was refused.
    String portalMessage;
    int portalMessageLeft;
    String lastPortalRefusal;
    TownPortal portalRequest;
    // The portal the player arrives beside (call before load), and whether the pair closes then
    // (its owner came back through the town's twin).
    TownPortal arrivalPortal;
    boolean closeOnArrival;
    String lastPortalLabel;
    int expiryCheckIn = EXPIRY_CHECK_UPDATES;

    // The player comes through a portal: he arrives beside its twin, which stands in this area
    // (call before load). Coming back through the town's twin closes both portals.
    public void arriveThroughPortal(TownPortal used) {
        arrivalPortal = used.getTwin();
        closeOnArrival = used.isTownSide();
    }

    // The player's portals of this area: one standing in an instance built since it opened (a
    // twin whose town wasn't entered yet, or a town built again) moves into this one, and one
    // without a spot gets one (a twin: near the town's waypoint, or its spawn).
    void placePortals() {
        TownPortal open = zone.cache.getPlayerPortal();
        if (open == null) {
            return;
        }
        for (TownPortal portal : List.of(open, open.getTwin())) {
            if (!portal.getAreaId().equals(zone.area.getId())) {
                continue;
            }
            if (portal.getHome() != zone.instance) {
                portal.moveInto(zone.instance);
            }
            if (!portal.isPlaced()) {
                String mark = zone.map.getSettings().getProperty("waypoint");
                double x = zone.map.getSpawnX();
                double y = zone.map.getSpawnY();
                if (mark != null && !mark.isBlank()) {
                    String[] parts = mark.split(",");
                    x = Double.parseDouble(parts[0].trim()) + TWIN_FROM_WAYPOINT_X;
                    y = Double.parseDouble(parts[1].trim()) + TWIN_FROM_WAYPOINT_Y;
                }
                double[] spot = zone.openGroundNear(x, y, PORTAL_ROOM);
                portal.placeAt(spot[0], spot[1]);
                System.out.printf(java.util.Locale.ROOT, "Portal to %s placed in %s at (%.0f, %.0f)%n",
                        portal.getTargetAreaId(), zone.area.getId(), spot[0], spot[1]);
            }
        }
        zone.portals = zone.cache.portalsIn(zone.instance);
    }

    // Through a portal: the player stands on open ground just below its twin. Its owner coming
    // back from the town closes the pair (reference F5: a portal is a return trip, unverified).
    void arriveAtPortal() {
        if (arrivalPortal == null) {
            return;
        }
        if (!arrivalPortal.isIn(zone.instance)) {
            System.out.println("The portal to " + arrivalPortal.getTargetAreaId() + " closed meanwhile: the player"
                    + " arrives where he left " + zone.area.getId());
            return;
        }
        double[] spot = zone.openGroundNear(arrivalPortal.getFeetX(), arrivalPortal.getFeetY() + PORTAL_ARRIVAL_DISTANCE);
        zone.instance.rememberPlayer(spot[0], spot[1]);
        zone.player.placeAt(spot[0], spot[1]);
        System.out.printf(java.util.Locale.ROOT, "Arrived in %s through a portal at (%.0f, %.0f), %.0f px from it%n",
                zone.area.getId(), spot[0], spot[1], Math.hypot(spot[0] - arrivalPortal.getFeetX(),
                        spot[1] - arrivalPortal.getFeetY()));
        if (closeOnArrival) {
            zone.cache.closePortal("its owner came back through it");
            zone.portals = zone.cache.portalsIn(zone.instance);
        }
    }

    // The portal the player reached after clicking it, once (the game takes him through), or null.
    public TownPortal takePortalRequest() {
        TownPortal request = portalRequest;
        portalRequest = null;
        return request;
    }

    // A right click on a Portal Scroll (or a capture scenario): starts the Portal cast, or
    // refuses it with the red line. True if the cast started.
    public boolean startPortalCast() {
        return startPortalCast(null);
    }

    boolean startPortalCast(Item scroll) {
        String refused = portalRefusal();
        if (refused != null) {
            lastPortalRefusal = refused;
            portalMessage = NO_PORTALS;
            portalMessageLeft = ZoneExits.CLOSED_LINE_UPDATES;
            System.out.println("Portal Scroll refused in " + zone.area.getId() + " (" + refused + "): \"" + NO_PORTALS + "\"");
            return false;
        }
        lastPortalRefusal = null;
        castScroll = scroll;
        portalCastUpdates = (int) Math.round(TownPortal.CAST_TIME_MILLIS * ZoneScene.UPDATES_PER_SECOND / 1000);
        portalCastLeft = portalCastUpdates;
        castAimX = zone.camera.toWorldX(zone.mouse.getX()) - zone.player.getFeetX();
        castAimY = zone.camera.toWorldY(zone.mouse.getY()) - zone.player.getFeetY();
        // The player stops where he is; a move order given while casting waits for its end.
        zone.hasTarget = false;
        zone.route = null;
        zone.attackTarget = null;
        zone.pickingUp = null;
        zone.talkTarget = null;
        zone.containerTarget = null;
        zone.getExits().exitTarget = null;
        zone.portalTarget = null;
        zone.player.stop();
        zone.player.face(Facing.fromVector(castAimX, castAimY));
        playCastAnimation();
        System.out.println("Portal cast started in " + zone.area.getId() + ": " + TownPortal.CAST_TIME_MILLIS + " ms ("
                + portalCastUpdates + " updates, T:grantedeffects r773), " + countPortalScrolls() + " Portal Scrolls");
        return true;
    }

    // Why a Portal cast can't start here now, or null.
    String portalRefusal() {
        if (zone.player.isDead()) {
            return "dead";
        }
        if (portalCastLeft > 0) {
            return "a cast is already running";
        }
        if (zone.area.isTown()) {
            return "a town";
        }
        if (zone.area.hasNoPortals()) {
            return "the area mod MapNoPortals";
        }
        if (zone.graph.parentTownOf(zone.area) == null) {
            return "no town with a map";
        }
        if (countPortalScrolls() == 0) {
            return "no Portal Scroll";
        }
        return null;
    }

    // The spell's animation (the one other spells play), stretched over the cast when it fits.
    void playCastAnimation() {
        zone.player.useBowShot(false);
        int duration = zone.player.getStateDuration(Creature.State.ATTACK);
        zone.player.playAttack((double) duration / Math.max(1, portalCastLeft));
    }

    // The cast runs on; it isn't broken by a hit or a click (unverified, spec 043). At its end
    // the portal opens and one scroll is taken.
    void updatePortalCast() {
        if (portalCastLeft <= 0) {
            return;
        }
        if (zone.player.isDead()) {
            portalCastLeft = 0;
            return;
        }
        if (zone.player.canAct() && portalCastLeft > 1) {
            playCastAnimation();
        }
        if (--portalCastLeft == 0) {
            openPortal();
        }
    }

    void openPortal() {
        Item scroll = castScroll != null && isInBag(castScroll) ? castScroll : findPortalScroll();
        castScroll = null;
        if (scroll == null) {
            System.out.println("Portal cast ended with no Portal Scroll left in the bag: no portal");
            return;
        }
        scroll.setStackSize(scroll.getStackSize() - 1);
        if (scroll.getStackSize() == 0) {
            zone.player.getInventory().remove(scroll);
        }
        double angle = Math.atan2(castAimY, castAimX);
        double[] spot = zone.openGroundNear(zone.player.getFeetX() + Math.cos(angle) * PORTAL_DISTANCE,
                zone.player.getFeetY() + Math.sin(angle) * PORTAL_DISTANCE, PORTAL_ROOM);
        AreaDefinition town = zone.graph.parentTownOf(zone.area);
        TownPortal portal = TownPortal.openPair(zone.instance, spot[0], spot[1], town.getId(), zone.player.getName());
        zone.cache.openPortal(portal);
        zone.portals = zone.cache.portalsIn(zone.instance);
        System.out.printf(java.util.Locale.ROOT, "Portal opened in %s at (%.0f, %.0f), %.0f px from the player, to %s;"
                        + " %d Portal Scrolls left%n", zone.area.getId(), spot[0], spot[1],
                Math.hypot(spot[0] - zone.player.getFeetX(), spot[1] - zone.player.getFeetY()), town.getId(), countPortalScrolls());
    }

    boolean isInBag(Item item) {
        for (Inventory.Placed placed : zone.player.getInventory().getItems()) {
            if (placed.item() == item) {
                return item.getStackSize() > 0;
            }
        }
        return false;
    }

    Item findPortalScroll() {
        for (Inventory.Placed placed : zone.player.getInventory().getItems()) {
            if (placed.item().getBase() == ItemBase.PORTAL_SCROLL && placed.item().getStackSize() > 0) {
                return placed.item();
            }
        }
        return null;
    }

    public int countPortalScrolls() {
        return zone.player.getInventory().count(ItemBase.PORTAL_SCROLL);
    }

    public boolean isCastingPortal() {
        return portalCastLeft > 0;
    }

    // How far the Portal cast has gone (0 to 1), or 0 with none running.
    public double getPortalCastProgress() {
        return portalCastLeft <= 0 ? 0 : 1 - (double) portalCastLeft / portalCastUpdates;
    }

    public int getPortalCastUpdates() {
        return portalCastUpdates;
    }

    // The refusal's line now shown (or null), and why the last cast was refused (null: it started).
    public String getPortalMessage() {
        return portalMessage;
    }

    public String getLastPortalRefusal() {
        return lastPortalRefusal;
    }

    // The player's portals standing in this zone.
    public List<TownPortal> getPortals() {
        return zone.portals;
    }

    // The portal under a screen point (the front one), or null; none over a window.
    public TownPortal portalAt(int screenX, int screenY) {
        if (zone.portals.isEmpty() || zone.isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = zone.camera.toWorldX(screenX);
        double y = zone.camera.toWorldY(screenY);
        TownPortal found = null;
        for (TownPortal portal : zone.portals) {
            if (portal.isUnder(x, y) && (found == null || portal.getDepth() > found.getDepth())) {
                found = portal;
            }
        }
        return found;
    }

    public TownPortal getPortalTarget() {
        return zone.portalTarget;
    }

    // The label a portal shows on hover: the area it leads to.
    public String portalLabel(TownPortal portal) {
        return zone.graph.contains(portal.getTargetAreaId()) ? zone.graph.get(portal.getTargetAreaId()).getName()
                : portal.getTargetAreaId();
    }

    // The portal label last drawn, or null (capture scenarios).
    public String getLastPortalLabel() {
        return lastPortalLabel;
    }

    // A click on a portal walks the player up to it, as a click on an exit does.
    void clickPortal(TownPortal portal) {
        zone.portalTarget = portal;
        zone.walkTo(portal.getFeetX(), portal.getFeetY());
        zone.route = null;
    }

    // Walking to a clicked portal: close enough, the game takes the player through. A walk that
    // ended short, or a portal that closed meanwhile, forgets it.
    void updatePortalTarget() {
        if (zone.portalTarget == null) {
            return;
        }
        if (zone.player.isDead() || !zone.portalTarget.isIn(zone.instance)) {
            zone.portalTarget = null;
            return;
        }
        if (Math.hypot(zone.portalTarget.getFeetX() - zone.player.getFeetX(), zone.portalTarget.getFeetY() - zone.player.getFeetY())
                <= PORTAL_ENTER_REACH) {
            portalRequest = zone.portalTarget;
            zone.portalTarget = null;
            zone.hasTarget = false;
            zone.route = null;
            zone.player.stop();
            System.out.println("Through the portal in " + zone.area.getId() + " to " + portalRequest.getTargetAreaId());
        } else if (!zone.hasTarget && !isCastingPortal()) {
            zone.portalTarget = null;
        }
    }

    // Once a second the cache drops what expired (a portal in a dropped area closes with its
    // twin here), then the portals of this zone are found again; their pulse moves on.
    void updatePortals() {
        if (--expiryCheckIn <= 0) {
            expiryCheckIn = EXPIRY_CHECK_UPDATES;
            zone.cache.dropExpired();
        }
        zone.portals = zone.cache.portalsIn(zone.instance);
        for (TownPortal portal : zone.portals) {
            portal.update();
        }
        if (portalMessageLeft > 0 && --portalMessageLeft == 0) {
            portalMessage = null;
        }
    }
}
