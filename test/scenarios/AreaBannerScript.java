package scenarios;

import Exile.ui.AreaBanner;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.ui.UiText;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.pressKey;

// Spec 064: the area's name shown large on arrival. A new game with the real kit; the steps
// run one after the other (ExitScript) and go on across zone changes. Each update it
// watches the banner of the zone being played: a rise of its updates left in the same zone
// would be a restart (a panel or a checkpoint resurrection must never cause one).
public abstract class AreaBannerScript extends TownScript {
    protected int updatesNow;
    private ZoneScene watched;
    private int lastLeft;
    protected int restarts;
    // Frame times being gathered (null: not gathering).
    protected java.util.List<Double> gathering;

    @Override
    public void update(ExileGame game, int updatesInZone) {
        updatesNow = updatesInZone;
        ZoneScene current = game.getCurrentZone();
        if (current != null) {
            int left = current.getAreaBanner().getUpdatesLeft();
            if (current == watched && left > lastLeft) {
                restarts++;
            }
            watched = current;
            lastLeft = left;
            if (gathering != null) {
                gathering.add(game.getLastFrameMillis());
            }
        }
        super.update(game, updatesInZone);
    }

    protected AreaBanner banner() {
        return zone.getAreaBanner();
    }

    protected boolean inArea(String areaId) {
        return zone != null && areaId.equals(game.getCurrentAreaId());
    }

    // The banner of the zone being played: text, visibility, opacity, updates left, age.
    protected String describe() {
        AreaBanner banner = banner();
        return String.format(java.util.Locale.ROOT, "area %s, banner text \"%s\", visible = %b, alpha %.3f, updates"
                        + " left %d (age %d updates), updates since the zone loaded %d",
                zone.getArea().getId(), banner.getText(), banner.isVisible(), banner.getAlpha(),
                banner.getUpdatesLeft(), AreaBanner.LIFE_UPDATES - banner.getUpdatesLeft(), updatesNow + 1);
    }

    protected static String box(java.awt.Rectangle box) {
        return box == null ? "none" : String.format(java.util.Locale.ROOT, "x %d, y %d, w %d, h %d (x %d-%d, y %d-%d)",
                box.x, box.y, box.width, box.height, box.x, box.x + box.width, box.y, box.y + box.height);
    }

    // The drawn text: its ink box, centre, height and baseline, against AC1's limits.
    protected void noteLook(String label) {
        AreaBanner banner = banner();
        java.awt.Rectangle text = banner.getLastTextBox();
        if (text == null) {
            note(label + ": banner not drawn yet  <-- WRONG");
            return;
        }
        double centre = text.getCenterX();
        note(String.format(java.util.Locale.ROOT, "%s: text \"%s\" at %d px (font %s), colour rgb(%d, %d, %d) with a"
                        + " dark rim and shadow, gold line under it; letters' ink box %s; centre x %.1f (within 6 of 960"
                        + " = %b); text height %d px (at least 40 = %b); baseline y %d (150-330 = %b); whole drawn box"
                        + " (letters, rim, line) %s; alpha %.3f (at least 0.95 = %b)", label, banner.getText(),
                AreaBanner.TEXT_SIZE, UiText.fontName(), AreaBanner.TEXT.getRed(), AreaBanner.TEXT.getGreen(),
                AreaBanner.TEXT.getBlue(), box(text), centre, Math.abs(centre - 960) <= 6, text.height,
                text.height >= 40, banner.getLastBaseline(), banner.getLastBaseline() >= 150
                        && banner.getLastBaseline() <= 330, box(banner.getLastBox()), banner.getAlpha(),
                banner.getAlpha() >= 0.95));
    }

    protected void tapKey(int key) {
        then(2, () -> pressKey(game, key, true));
        then(2, () -> pressKey(game, key, false));
    }

    // Steps: a blow as big as the life left, then the wait for the body to lie still.
    protected void killPlayer(String label) {
        then(1, () -> {
            player.takeHit(Damage.physical(player.getLife()));
            note(label + ": player killed (dead = " + player.isDead() + "); " + describe());
        });
        thenWhen(() -> zone != null && player.isDead()
                && player.getStateUpdates() >= player.getStateDuration(Creature.State.DEATH), 1, () -> {
        });
    }

    // Steps: a click on a button of the death panel (press, then release).
    protected void clickDeathButton(java.util.function.Supplier<java.awt.Rectangle> button) {
        then(1, () -> {
            java.awt.Rectangle box = button.get();
            clickAt(game, new java.awt.Point((int) box.getCenterX(), (int) box.getCenterY()));
        });
        then(2, () -> game.getMouse().setLeftPressed(false));
    }
}
