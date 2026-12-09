package scenarios;

import Exile.ui.UiButton;
import Exile.ui.UiElement;
import Exile.ui.UiKitTestPanel;
import Exile.ui.UiList;
import Exile.ui.UiPanel;
import Exile.ui.UiText;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.xy;

// The capture scenarios of spec 020-ui-kit:
// A shared UI kit: panel, buttons, scrolling list, wrapped text and click hit-testing.
public final class Spec020UiKit {
    private Spec020UiKit() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("ui_kit_panel", UiKitPanelShot::new);
        registry.register("ui_kit_clicks", UiKitClicks::new);
        registry.register("ui_kit_scroll", UiKitScroll::new);
    }

    // UI kit scenarios (spec 020): the inventory closed, the test panel opened with its key (U)
    // through the game pad, then steps through the real mouse path of the zone.
    abstract static class UiKitScript extends CurrencyScript {
        protected UiKitTestPanel kit;

        @Override
        protected void setUp() {
            panel.close();
            kit = zone.getUiKitPanel();
            game.getMouse().placeAt(250, 600);
            // Y: U opens the quest journal since spec 024.
            then(1, () -> pressKey(game, KeyEvent.VK_Y, true));
            then(3, () -> pressKey(game, KeyEvent.VK_Y, false));
            then(1, () -> FrameCapture.note(name() + ": test panel opened with Y = " + kit.isOpen() + ", at ("
                    + kit.getLeft() + ", " + kit.getTop() + ") size " + kit.getWidth() + " x " + kit.getHeight()
                    + ", centre (" + (kit.getLeft() + kit.getWidth() / 2) + ", " + (kit.getTop() + kit.getHeight() / 2)
                    + ") on the 1920x1080 screen; pieces at scale " + UiPanel.KIT_SCALE));
            script();
        }

        protected abstract String name();

        protected abstract void script();

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        protected static java.awt.Point centre(java.awt.Rectangle box) {
            return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
        }

        protected static String xy(java.awt.Point point) {
            return "(" + point.x + ", " + point.y + ")";
        }

        protected String walkTarget() {
            java.awt.geom.Point2D target = zone.getWalkTarget();
            return target == null ? "none" : "(" + Math.round(target.getX()) + ", " + Math.round(target.getY()) + ")";
        }

        protected String playerPlace() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }
    }

    // AC1, AC2, AC6: the test panel with the mouse on "Hover" (ui_kit_panel.png), then the left
    // button held on "Pressed" (ui_kit_panel_pressed.png); the looks read from the buttons; the
    // text block and font; frame times over 300 updates while the wheel scrolls the list.
    static class UiKitPanelShot extends UiKitScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private boolean measuring;
        private int measured;
        private int picturesBefore;

        @Override
        protected String name() {
            return "ui_kit_panel";
        }

        @Override
        protected void script() {
            then(4, () -> placeMouse(centre(kit.getHoverButton().bounds())));
            then(4, () -> {
                noteLooks("mouse on Hover, left button up");
                FrameCapture.request("ui_kit_panel");
                UiText text = kit.getText();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_panel: text block: words = %d, lines = %d, max line width = %d px, block width = %d px, "
                                + "W <= block width = %b, panel width %d px",
                        UiKitTestPanel.getParagraph().split("\\s+").length, text.getLines().size(), text.maxLineWidth(),
                        text.getBlockWidth(), text.maxLineWidth() <= text.getBlockWidth(), kit.getWidth()));
                FrameCapture.note("ui_kit_panel: font = " + UiText.fontName() + " (Java's default font, the one the "
                        + "inventory and the death screen draw with), size " + UiText.TEXT_SIZE + " px, font height "
                        + UiText.fontHeight() + " px >= 28 = " + (UiText.fontHeight() >= 28 && UiText.TEXT_SIZE >= 28)
                        + "; line height " + UiText.LINE_HEIGHT + " px");
                int cut = 200;
                java.util.List<String> pieces = UiText.wrap("Unbelievablylongwordwithoutanyspacesinside short", cut);
                StringBuilder widths = new StringBuilder();
                boolean fit = true;
                for (String piece : pieces) {
                    widths.append(widths.length() == 0 ? "" : ", ").append('"').append(piece).append("\" ")
                            .append(UiText.width(piece)).append(" px");
                    fit &= UiText.width(piece) <= cut;
                }
                FrameCapture.note("ui_kit_panel: long word wrapped to " + cut + " px -> " + pieces.size() + " lines: "
                        + widths + "; all <= " + cut + " = " + fit);
                java.awt.Rectangle bar = kit.titleBarBounds();
                FrameCapture.note("ui_kit_panel: title bar = the game's PanelTitleBar (969 x 123, the inventory's bar) "
                        + "scaled to " + bar.width + " x " + bar.height + " px at (" + bar.x + ", " + bar.y
                        + "), stone body from y " + (bar.y + bar.height) + "; title \"" + kit.getTitle()
                        + "\" in dark (60,40,20) on its winged gold plate, centred at x " + (bar.x + bar.width * 484 / 969)
                        + "; close button centre " + xy(kit.closeButtonCentre()));
                UiList list = kit.getList();
                FrameCapture.note("ui_kit_panel: list shows lines " + list.getFirstVisible() + "-" + list.getLastVisible()
                        + " of " + list.getLineCount() + ", first line \"" + list.getLine(list.getFirstVisible())
                        + "\"; scrollbar track " + list.trackBounds() + ", thumb " + list.thumbBounds());
            });
            then(1, () -> {
                placeMouse(centre(kit.getPressedButton().bounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(4, () -> {
                noteLooks("mouse on Pressed, left button held (pressed there)");
                FrameCapture.request("ui_kit_panel_pressed");
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> FrameCapture.note("ui_kit_panel: released over Pressed: its clicks = "
                    + kit.getPressedButton().getClicks() + ", look now " + kit.getPressedButton().getLook()));
            then(1, () -> {
                placeMouse(kit.getList().textPoint(3));
                picturesBefore = UiPanel.getPicturesMade();
                measuring = true;
            });
            then(SAMPLE + 1, () -> {
            });
            then(1, () -> {
                measuring = false;
                FrameCapture.note(frameTimeSummary("ui_kit_panel: AC6 test panel open, wheel scrolling the list "
                        + "every 3rd update", frameMillis));
                FrameCapture.note(frameLimits("ui_kit_panel: AC6", frameMillis));
                FrameCapture.note("ui_kit_panel: kit pictures made during the " + frameMillis.size() + " updates = "
                        + (UiPanel.getPicturesMade() - picturesBefore) + " (all scaled and drawn when the panel is made)"
                        + "; list first visible at the end = " + kit.getList().getFirstVisible());
            });
        }

        @Override
        protected void everyUpdate() {
            if (!measuring) {
                return;
            }
            if (measured > 0) {
                frameMillis.add(game.getLastFrameMillis());
            }
            // Down for 60 updates, up for 60, one notch every third update.
            if (measured % 3 == 0) {
                game.getMouse().turnWheel((measured / 60) % 2 == 0 ? 1 : -1);
            }
            measured++;
        }

        private void noteLooks(String situation) {
            for (UiButton button : new UiButton[]{kit.getNormalButton(), kit.getHoverButton(), kit.getPressedButton()}) {
                FrameCapture.note("ui_kit_panel: " + situation + ": " + button.describe() + " look=" + button.getLook());
            }
        }
    }

    // AC3, AC5: five clicks through the zone's click path (normal button, title bar, list text,
    // empty stone, ground), a press on a button let go elsewhere, then the inventory's cell.
    static class UiKitClicks extends UiKitScript {
        private static final int SETTLE = 20;
        private String targetBefore;
        private String placeBefore;
        private int callbacksBefore;
        private String what;
        private String during;

        @Override
        protected String name() {
            return "ui_kit_clicks";
        }

        @Override
        protected void script() {
            click(1, () -> centre(kit.getNormalButton().bounds()));
            click(2, () -> new java.awt.Point(kit.getLeft() + 150, kit.getTop() + kit.titleBarBounds().height / 2));
            click(3, () -> kit.getList().textPoint(2));
            click(4, () -> kit.emptyStonePoint());
            then(2, () -> {
                FrameCapture.request("ui_kit_clicks");
                // The winged gold plate in the middle of the bar is part of the title bar too.
                java.awt.Rectangle bar = kit.titleBarBounds();
                java.awt.Point onPlate = new java.awt.Point(bar.x + bar.width / 2, bar.y + bar.height - 20);
                FrameCapture.note("ui_kit_clicks: hit test at " + xy(onPlate) + " (the title's gold plate) -> "
                        + describe(kit.hit(onPlate.x, onPlate.y)) + ", over a window = "
                        + zone.isOverWindow(onPlate.x, onPlate.y));
            });

            // A press on "Normal" let go over the stone: no callback.
            then(1, () -> {
                callbacksBefore = kit.getNormalCallbacks();
                placeMouse(centre(kit.getNormalButton().bounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> {
                during = "look while held on it = " + kit.getNormalButton().getLook();
                placeMouse(kit.emptyStonePoint());
            });
            then(3, () -> {
                during += ", look after moving off it while held = " + kit.getNormalButton().getLook();
                game.getMouse().setLeftPressed(false);
            });
            then(3, () -> {
                boolean cancelled = kit.getNormalCallbacks() == callbacksBefore;
                FrameCapture.note("ui_kit_clicks: press on button Normal, release at " + xy(kit.emptyStonePoint())
                        + " (stone) -> " + (cancelled ? "cancelled release" : "CLICKED  <-- WRONG") + "; callback count "
                        + callbacksBefore + " -> " + kit.getNormalCallbacks() + ", cancelled releases = "
                        + kit.getNormalButton().getCancelledReleases() + "; " + during);
            });

            click(5, () -> new java.awt.Point(250, 600));
            // The player is stopped where it is for the inventory's check.
            then(SETTLE, () -> zone.walkTo(player.getFeetX(), player.getFeetY()));

            // The close button, then the inventory (I) and a click on one of its cells.
            then(1, () -> {
                java.awt.Point close = kit.closeButtonCentre();
                placeMouse(close);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                java.awt.Point close = kit.closeButtonCentre();
                FrameCapture.note("ui_kit_clicks: click at " + xy(close) + " -> " + describe(kit.getLastHit())
                        + ", panel open after = " + kit.isOpen());
                game.getMouse().setLeftPressed(false);
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> {
                targetBefore = walkTarget();
                placeBefore = playerPlace();
                placeMouse(panel.cellCentre(3, 1));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                during = "consumed = " + zone.isClickTaken();
                game.getMouse().setLeftPressed(false);
            });
            then(SETTLE, () -> {
                boolean moved = !placeBefore.equals(playerPlace());
                FrameCapture.request("ui_kit_clicks_inventory");
                FrameCapture.note("ui_kit_clicks: AC5 inventory open = " + panel.isOpen() + ", click on inventory cell (3,1) at "
                        + xy(panel.cellCentre(3, 1)) + " -> " + during + ", item on the cursor = "
                        + (panel.getHeld() == null ? "none" : panel.getHeld().getName()) + "; walk target " + targetBefore
                        + " -> " + walkTarget() + ", player " + placeBefore + " -> " + playerPlace()
                        + ", player moved = " + moved);
            });
        }

        // A click at a point: pressed for a few updates, then let go; logged once the player
        // had time to start walking.
        private void click(int number, java.util.function.Supplier<java.awt.Point> at) {
            java.awt.Point[] point = new java.awt.Point[1];
            then(1, () -> {
                point[0] = at.get();
                targetBefore = walkTarget();
                placeBefore = playerPlace();
                callbacksBefore = kit.getNormalCallbacks();
                placeMouse(point[0]);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                UiElement hit = kit.getLastHit();
                what = describe(hit);
                if (hit instanceof UiList list) {
                    what = list.describe(point[0].x, point[0].y);
                }
                during = "consumed = " + zone.isClickTaken() + ", walk target while held = " + walkTarget();
                if (hit == UiPanel.TITLE) {
                    during += ", title bar drag started = " + kit.isDragging() + " (the panel is movable)";
                }
                game.getMouse().setLeftPressed(false);
            });
            then(SETTLE, () -> {
                boolean moved = !placeBefore.equals(playerPlace());
                String callbacks = number == 1 ? ", Normal callback count " + callbacksBefore + " -> "
                        + kit.getNormalCallbacks() : "";
                FrameCapture.note("ui_kit_clicks: click " + number + " at " + xy(point[0]) + " -> " + what + "; " + during
                        + callbacks + "; walk target " + targetBefore + " -> " + walkTarget() + ", player " + placeBefore
                        + " -> " + playerPlace() + ", player moved = " + moved + ", panel at (" + kit.getLeft() + ", "
                        + kit.getTop() + ")");
            });
        }

        private static String describe(UiElement hit) {
            return hit == null ? "none (world)" : hit.describe();
        }
    }

    // AC4: the list scrolled by the wheel (5 notches, 100 down, 100 up), by dragging the thumb
    // to the middle of the track and by a click on the down arrow.
    static class UiKitScroll extends UiKitScript {
        private int thumbTopBefore;
        private int firstBefore;

        @Override
        protected String name() {
            return "ui_kit_scroll";
        }

        @Override
        protected void script() {
            then(2, () -> placeMouse(kit.getList().textPoint(3)));
            then(2, () -> {
                UiList list = kit.getList();
                thumbTopBefore = list.thumbBounds().y;
                FrameCapture.note("ui_kit_scroll: start: first visible = " + list.getFirstVisible() + ", visible lines = "
                        + list.getVisibleLines() + ", lines = " + list.getLineCount() + ", thumb top = " + thumbTopBefore
                        + "; " + UiList.LINES_PER_NOTCH + " lines per wheel notch");
            });
            for (int i = 0; i < 5; i++) {
                then(2, () -> game.getMouse().turnWheel(1));
            }
            then(3, () -> {
                UiList list = kit.getList();
                FrameCapture.request("ui_kit_scroll");
                FrameCapture.note("ui_kit_scroll: after 5 wheel steps down: first visible = " + list.getFirstVisible()
                        + " (k > 1 = " + (list.getFirstVisible() > 1) + "), top line of the list \""
                        + list.getLine(list.getFirstVisible()) + "\"; thumb top " + thumbTopBefore + " -> "
                        + list.thumbBounds().y + ", moved down = " + (list.thumbBounds().y > thumbTopBefore));
            });
            for (int i = 0; i < 100; i++) {
                then(1, () -> game.getMouse().turnWheel(1));
            }
            then(3, () -> {
                UiList list = kit.getList();
                int expected = list.getLineCount() - list.getVisibleLines() + 1;
                FrameCapture.request("ui_kit_scroll_end");
                FrameCapture.note("ui_kit_scroll: after 100 wheel steps down: first visible = " + list.getFirstVisible()
                        + ", last visible = " + list.getLastVisible() + " (\"" + list.getLine(list.getLastVisible())
                        + "\"); 30 - visible + 1 = " + expected + ", equal = " + (list.getFirstVisible() == expected));
            });
            for (int i = 0; i < 100; i++) {
                then(1, () -> game.getMouse().turnWheel(-1));
            }
            then(3, () -> FrameCapture.note("ui_kit_scroll: after 100 wheel steps up: first visible = "
                    + kit.getList().getFirstVisible() + " (= 1: " + (kit.getList().getFirstVisible() == 1) + ")"));

            // The thumb grabbed in its middle and carried so its middle is at the track's middle.
            then(1, () -> {
                placeMouse(centre(kit.getList().thumbBounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> FrameCapture.note("ui_kit_scroll: press on the thumb at " + xy(game.getMouse().getX(),
                    game.getMouse().getY()) + " -> " + kit.getLastHit().describe() + " ("
                    + kit.getList().describe(game.getMouse().getX(), game.getMouse().getY()) + "), dragging = "
                    + kit.getList().isDraggingThumb()));
            for (int step = 1; step <= 10; step++) {
                int share = step;
                then(1, () -> {
                    java.awt.Rectangle track = kit.getList().trackBounds();
                    int startY = track.y + kit.getList().thumbHeight() / 2;
                    int middleY = track.y + track.height / 2;
                    placeMouse(new java.awt.Point(track.x + track.width / 2, startY + (middleY - startY) * share / 10));
                });
            }
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> {
                UiList list = kit.getList();
                double halfWay = 1 + (list.getLineCount() - list.getVisibleLines()) / 2.0;
                java.awt.Rectangle track = list.trackBounds();
                java.awt.Rectangle thumb = list.thumbBounds();
                FrameCapture.request("ui_kit_scroll_drag");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_scroll: thumb dragged to the middle of the track (mouse y %d, track %d-%d): first visible "
                                + "= %d, half way = %.1f, within 1 = %b; thumb middle %d, track middle %d",
                        game.getMouse().getY(), track.y, track.y + track.height, list.getFirstVisible(), halfWay,
                        Math.abs(list.getFirstVisible() - halfWay) <= 1, thumb.y + thumb.height / 2,
                        track.y + track.height / 2));
            });
            then(1, () -> {
                firstBefore = kit.getList().getFirstVisible();
                placeMouse(centre(kit.getList().downArrowBounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> {
                UiList list = kit.getList();
                FrameCapture.note("ui_kit_scroll: click on the down arrow at " + xy(centre(list.downArrowBounds())) + " -> "
                        + list.describe(centre(list.downArrowBounds()).x, centre(list.downArrowBounds()).y)
                        + ": first visible " + firstBefore + " -> " + list.getFirstVisible() + ", moved by "
                        + (list.getFirstVisible() - firstBefore) + " line (= 1: " + (list.getFirstVisible() - firstBefore == 1)
                        + ")");
                double share = (double) list.thumbHeight() / list.trackHeight();
                double wanted = (double) list.getVisibleLines() / list.getLineCount();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_scroll: thumb height = %d px, track height = %d px, thumb smaller than the track = %b; "
                                + "thumb / track = %.3f, visible / 30 = %d / %d = %.3f, within 10%% = %b",
                        list.thumbHeight(), list.trackHeight(), list.thumbHeight() < list.trackHeight(), share,
                        list.getVisibleLines(), list.getLineCount(), wanted, Math.abs(share - wanted) <= wanted * 0.1));
            });
        }

        private static String xy(int x, int y) {
            return "(" + x + ", " + y + ")";
        }
    }
}
