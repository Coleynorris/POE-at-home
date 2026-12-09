package scenarios;

import Exile.world.AreaInstance;
import Exile.world.InstanceCache;
import Exile.world.TownPortal;
import Exile.world.ZoneMap;
import Exile.world.ZonePortals;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.isWalkable;

// The capture scenarios of spec 043-town-portal:
// Portal Scroll opens a town portal and a matching portal back.
public final class Spec043TownPortal {
    private Spec043TownPortal() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("portal_cast", PortalCast::new);
        registry.register("portal_travel", PortalTravel::new);
        registry.register("portal_refused", PortalRefused::new);
    }

    // AC1, AC2: in the stand-in area, the right click on the Portal Scroll starts the cast; mid-cast
    // and after it, the portal beside the player with its label.
    static class PortalCast extends PortalScript {
        private int castUpdates;
        private double castStartX;
        private double castStartY;

        @Override
        protected String name() {
            return "portal_cast";
        }

        @Override
        protected void script() {
            goTo(STAND_IN);
            then(1, () -> {
                giveScrolls(SCROLLS);
                note("stand-in area " + zone.getArea().getId() + " \"" + zone.getArea().getName() + "\": town = "
                        + zone.getArea().isTown() + ", no portals = " + zone.getArea().hasNoPortals() + ", parent town "
                        + zone.getArea().getParentTown() + " (T:worldareas r6 ParentTown_WorldAreasKey 1_1_town, ModsKeys"
                        + " empty); Portal Scrolls in the bag = " + scrolls());
            });
            openInventory();
            rightClickScroll();
            then(1, () -> {
                castStartX = player.getFeetX();
                castStartY = player.getFeetY();
                note("AC1 right click on the Portal Scroll stack: cast started = " + zone.getZonePortals().isCastingPortal()
                        + ", refusal " + zone.getZonePortals().getLastPortalRefusal());
            });
            then(29, () -> {
            });
            then(1, () -> {
                castUpdates = zone.getZonePortals().getPortalCastUpdates();
                note(String.format(java.util.Locale.ROOT, "AC1 cast time = %d ms (TownPortal.CAST_TIME_MILLIS, "
                                + "T:grantedeffects r773 Portal CastTime 2500) = %d updates at 60 per second; 30 updates in:"
                                + " progress %.2f, casting = %b", TownPortal.CAST_TIME_MILLIS, castUpdates,
                        zone.getZonePortals().getPortalCastProgress(), zone.getZonePortals().isCastingPortal()));
                note("AC1 scroll count while casting = " + scrolls() + ", portal open = " + (portal() != null));
                note(String.format(java.util.Locale.ROOT, "AC1 player still: moved %.1f px since the click, state %s",
                        Math.hypot(player.getFeetX() - castStartX, player.getFeetY() - castStartY), player.getState()));
                FrameCapture.request("portal_cast");
            });
            thenWhen(() -> !zone.getZonePortals().isCastingPortal(), 2, () -> note("AC1 the cast ended; portal open = "
                    + (portal() != null)));
            then(2, () -> pointAtPortal(portal()));
            then(1, () -> {
                TownPortal open = portal();
                ZoneMap map = zone.getInstance().getMap();
                note(String.format(java.util.Locale.ROOT, "AC2 scroll count = %d, portal open = %b, %s; %.1f px from the"
                                + " player (within 100 = %b), on walkable ground = %b (open ground %b); oval %d x %d px, the"
                                + " player %d px tall (%.2f times)", scrolls(), open != null && open.isOpen(),
                        open.describe(), distanceTo(open), distanceTo(open) <= 100,
                        map.isWalkable(open.getFeetX(), open.getFeetY()), zone.isOpenGround(open.getFeetX(),
                                open.getFeetY()), TownPortal.getOvalWidth(), TownPortal.getOvalHeight(),
                        player.getHeadHeight(), (double) TownPortal.getOvalHeight() / player.getHeadHeight()));
                note("AC2 mouse on the portal at (" + game.getMouse().getX() + ", " + game.getMouse().getY()
                        + "): label \"" + zone.getZonePortals().getLastPortalLabel() + "\" (owner line \"" + open.getOwnerName()
                        + "\"), box " + box(zone.getRenderer().getLastExitPromptBox()) + "; twin " + open.getTwin().describe()
                        + " (it gets its spot when the town is built)");
                FrameCapture.request("portal_cast_done");
            });
        }
    }

    // AC3, AC4: through the portal to the town, beside the twin; through the twin back to the same
    // instance, beside the first portal; both closed after.
    static class PortalTravel extends PortalScript {
        private TownPortal first;
        private AreaInstance standIn;
        private boolean loadingNoted;

        @Override
        protected String name() {
            return "portal_travel";
        }

        @Override
        protected void script() {
            goTo(STAND_IN);
            then(1, () -> giveScrolls(SCROLLS));
            openInventory();
            rightClickScroll();
            thenWhen(() -> portal() != null && !zone.getZonePortals().isCastingPortal(), 2, () -> {
                first = portal();
                standIn = zone.getInstance();
                note("portal opened: " + describePortals() + "; scrolls " + scrolls());
            });
            closeInventory();
            clickPortal(() -> first);
            thenWhen(() -> zone == null, 10, () -> {
                Engine.LoadingScene loading = game.getLastLoadingScreen();
                note("AC3 the click on the portal (area before = " + STAND_IN + "): the loading screen shows the picture "
                        + loading.getPictureName() + " (resources/poe/ui/loading/" + loading.getPictureName()
                        + ".png, T:worldareas r4 LoadingScreens)");
                loadingNoted = true;
                FrameCapture.request("portal_travel_loading");
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                TownPortal twin = first.getTwin();
                boolean inTown = zone.getZonePortals().getPortals().contains(twin) && twin.isIn(zone.getInstance());
                note("AC3 area ids: before " + STAND_IN + ", after " + game.getCurrentAreaId() + " (" + zone.getArea().getName()
                        + "); loading picture noted = " + loadingNoted);
                note(String.format(java.util.Locale.ROOT, "AC3 twin portal in town = %b (%s); twin's distance to the"
                                + " player %.1f px (within 150 = %b), feet %s", inTown, twin.describe(), distanceTo(twin),
                        distanceTo(twin) <= 150, feet()));
                pointAtPortal(twin);
            });
            then(2, () -> {
                note("AC3 mouse on the twin: label \"" + zone.getZonePortals().getLastPortalLabel() + "\", box "
                        + box(zone.getRenderer().getLastExitPromptBox()));
                FrameCapture.request("portal_travel");
            });
            clickPortal(() -> first.getTwin());
            thenWhen(() -> zone != null && STAND_IN.equals(game.getCurrentAreaId()), 30, () -> {
                note(String.format(java.util.Locale.ROOT, "AC4 returned to %s = true; same instance = %b (D13: within"
                                + " 10 minutes); the player %.1f px from where the first portal stood (within 150 = %b),"
                                + " feet %s", STAND_IN, zone.getInstance() == standIn, distanceTo(first),
                        distanceTo(first) <= 150, feet()));
                note("AC4 portal gone after return = " + (!first.isOpen() && !first.getTwin().isOpen()
                        && cache().countOpenPortals() == 0 && zone.getZonePortals().getPortals().isEmpty()) + " (first open " + first.isOpen()
                        + ", twin open " + first.getTwin().isOpen() + ", portals in the world " + cache().countOpenPortals()
                        + ", in this zone " + zone.getZonePortals().getPortals().size() + "); scrolls " + scrolls());
                FrameCapture.request("portal_travel_back");
            });
        }
    }

    // AC5-AC7, AC9: refused on the Strand and in the town; a second right click during a cast;
    // two casts in a row; the expiry of the area holding the portal; frame times.
    static class PortalRefused extends PortalScript {
        private TownPortal firstOfTwo;
        private int scrollsBeforeTwo;
        private boolean secondRefused;
        private final java.util.List<Double> castFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> loadFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> viewFrames = new java.util.ArrayList<>();
        private int appearIndex = -1;
        private java.awt.Point twinOnScreen;

        @Override
        protected String name() {
            return "portal_refused";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            // The frame of the update where the portal opened, among the gathered ones.
            if (gathering == castFrames && appearIndex < 0 && game.getCurrentZone() != null
                    && game.getInstances().getPlayerPortal() != null) {
                appearIndex = castFrames.size();
            }
        }

        @Override
        protected void script() {
            then(1, () -> giveScrolls(SCROLLS));
            openInventory();
            rightClickScroll();
            then(2, () -> {
                boolean refused = !zone.getZonePortals().isCastingPortal() && scrolls() == SCROLLS && portal() == null
                        && ZonePortals.NO_PORTALS.equals(zone.getZonePortals().getPortalMessage());
                note("AC5 in " + game.getCurrentAreaId() + " (no portals = " + zone.getArea().hasNoPortals()
                        + ", T:worldareas r5 ModsKeys MapNoPortals): casting = " + zone.getZonePortals().isCastingPortal() + ", scrolls "
                        + scrolls() + ", " + describePortals() + ", reason \"" + zone.getZonePortals().getLastPortalRefusal() + "\", line \""
                        + zone.getZonePortals().getPortalMessage() + "\"");
                note("AC5 refused in 1_1_1 = " + refused);
                FrameCapture.request("portal_refused");
            });
            goTo(TOWN);
            openInventory();
            rightClickScroll();
            then(2, () -> {
                boolean refused = !zone.getZonePortals().isCastingPortal() && scrolls() == SCROLLS && portal() == null
                        && ZonePortals.NO_PORTALS.equals(zone.getZonePortals().getPortalMessage());
                note("AC5 in " + game.getCurrentAreaId() + " (town = " + zone.getArea().isTown() + "): casting = "
                        + zone.getZonePortals().isCastingPortal() + ", scrolls " + scrolls() + ", reason \"" + zone.getZonePortals().getLastPortalRefusal()
                        + "\", line \"" + zone.getZonePortals().getPortalMessage() + "\"");
                note("AC5 refused in town = " + refused);
                FrameCapture.request("portal_refused_town");
            });
            // A second right click during a running cast.
            goTo(STAND_IN);
            openInventory();
            rightClickScroll();
            then(20, () -> note("AC5 first cast started = " + zone.getZonePortals().isCastingPortal() + ", scrolls " + scrolls()));
            rightClickScroll();
            then(1, () -> {
                secondRefused = zone.getZonePortals().isCastingPortal() && "a cast is already running".equals(zone.getZonePortals().getLastPortalRefusal());
                note("AC5 second right click during the cast: reason \"" + zone.getZonePortals().getLastPortalRefusal() + "\", still"
                        + " casting = " + zone.getZonePortals().isCastingPortal() + ", progress " + String.format(java.util.Locale.ROOT,
                        "%.2f", zone.getZonePortals().getPortalCastProgress()));
            });
            thenWhen(() -> !zone.getZonePortals().isCastingPortal(), 2, () -> {
                note("AC5 second cast refused = " + secondRefused + "; count after both = " + scrolls() + " (6, not 5 = "
                        + (scrolls() == SCROLLS - 1) + ")");
                firstOfTwo = portal();
                scrollsBeforeTwo = SCROLLS;
            });
            // AC6: a second completed cast right after.
            rightClickScroll();
            thenWhen(() -> !zone.getZonePortals().isCastingPortal(), 2, () -> {
                TownPortal now = portal();
                note("AC6 two completed casts in a row: first " + firstOfTwo.describe() + " (twin open "
                        + firstOfTwo.getTwin().isOpen() + "); now " + now.describe() + "; same portal = " + (now == firstOfTwo));
                note("AC6 portals open = " + (cache().countOpenPortals() / 2) + " (a portal and its twin: "
                        + cache().countOpenPortals() + "; in this zone " + zone.getZonePortals().getPortals().size() + "), first closed with"
                        + " its twin = " + (!firstOfTwo.isOpen() && !firstOfTwo.getTwin().isOpen()) + "; scrolls "
                        + scrollsBeforeTwo + " -> " + scrolls() + " (down by 2 = " + (scrollsBeforeTwo - scrolls() == 2) + ")");
            });
            // AC7: to the town, then the cache's clock 11 minutes on.
            closeInventory();
            clickPortal(this::portal);
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                TownPortal twin = portal().getTwin();
                note("AC7 in the town through the portal: twin in town = " + zone.getZonePortals().getPortals().contains(twin) + " ("
                        + twin.describe() + ")");
                twinOnScreen = new java.awt.Point(zone.getCamera().toScreenX(twin.getFeetX()),
                        zone.getCamera().toScreenY(twin.getFeetY() - TownPortal.getOvalHeight() / 2.0));
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
                note("AC7 the cache's clock moved on 11 minutes (" + InstanceCache.EXPIRY_MILLIS / 60_000 + " minute"
                        + " expiry, D13)");
            });
            then(90, () -> {
            });
            then(1, () -> {
                note("AC7 after the next expiry check: " + describePortals() + ", portals in the town zone "
                        + zone.getZonePortals().getPortals().size() + ", stand-in kept in the cache = "
                        + cache().contains(game.getAct1().get(STAND_IN)));
                note("AC7 twin gone after expiry = " + (portal() == null && zone.getZonePortals().getPortals().isEmpty()));
                game.getMouse().placeAt(twinOnScreen.x, twinOnScreen.y);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(90, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> note("AC7 a click where the twin stood, 90 updates later: area still " + game.getCurrentAreaId()
                    + " (no travel = " + (zone != null && TOWN.equals(game.getCurrentAreaId())) + "), portal target "
                    + zone.getZonePortals().getPortalTarget()));
            // AC9: a portal opened again in the stand-in area (a new instance), then 300 updates with it in view.
            then(1, () -> {
                loadFrames.clear();
                gathering = loadFrames;
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                game.travelTo(STAND_IN);
            });
            thenWhen(() -> zone != null && STAND_IN.equals(game.getCurrentAreaId()), 30, () -> {
                gathering = null;
                note("AC9 " + frameLimits("frames from the travel to 30 updates after the stand-in area loaded",
                        loadFrames) + "; over 50 ms: " + slowFrames(loadFrames, 50));
                castFrames.clear();
                gathering = castFrames;
            });
            openInventory();
            rightClickScroll();
            thenWhen(() -> !zone.getZonePortals().isCastingPortal() && portal() != null, 1, () -> {
                note("AC9 portal opened again: " + portal().describe() + ", scrolls " + scrolls());
            });
            closeInventory();
            then(1, () -> {
                java.util.List<Double> cast = new java.util.ArrayList<>(castFrames);
                note("AC9 " + frameLimits("frames of the cast (the update where the portal appears is frame "
                        + appearIndex + ": " + (appearIndex >= 0 && appearIndex < cast.size()
                        ? String.format(java.util.Locale.ROOT, "%.2f ms", cast.get(appearIndex)) : "?") + ")", cast)
                        + "; over 50 ms: " + slowFrames(cast, 50));
                viewFrames.clear();
                gathering = viewFrames;
            });
            then(300, () -> {
            });
            then(1, () -> {
                gathering = null;
                TownPortal open = portal();
                int sx = zone.getCamera().toScreenX(open.getFeetX());
                int sy = zone.getCamera().toScreenY(open.getFeetY());
                note("AC9 " + frameLimits("300 updates with a portal open in view (its foot on screen at (" + sx + ", "
                        + sy + "))", viewFrames.subList(0, Math.min(300, viewFrames.size()))));
                FrameCapture.request("portal_refused_timing");
            });
        }
    }
}
