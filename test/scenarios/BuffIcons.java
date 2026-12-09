package scenarios;

import Exile.combat.Buff;
import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.Minimap;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Stat;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.speedNote;

// The Quicksilver Flask's buff icon at the top left: drunk at DRINK_AT, followed to its
// end (shown seconds, speed, lifetime, frame times), then shown next to a test harmful
// entry, then removed by death.
public class BuffIcons implements CaptureScenario {
    private static final int SET_UP_AT = 30;
    private static final int DRINK_AT = 45;
    private static final int SAMPLE = 300;
    private static final int END_SHOT = 362;
    private static final int SECOND_DRINK = 370;
    private static final int TWO_SHOT = 380;
    private static final int DEATH = 382;
    private static final String TEST_PICTURE = "poe/skills/fireball.png";
    private Item quicksilver;
    private double speedBefore;
    private double statBefore;
    private double speedDuring;
    private double drinkMillis;
    private boolean drunk;
    private int lifetime = -1;
    private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();

    @Override
    public void update(ExileGame game, int updatesInZone) {
        ZoneScene zone = game.getCurrentZone();
        if (zone == null || updatesInZone < SET_UP_AT) {
            return;
        }
        Player player = game.getPlayer();
        if (updatesInZone == SET_UP_AT) {
            // Set up some updates before the drink, so the measured frames hold the drink only.
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            for (Monster monster : zone.getInstance().getMonsters()) {
                monster.setNoticeRange(0);
            }
            // Away from the HUD and the icons, so no tooltip shows.
            game.getMouse().placeAt(Engine.Config.GAME_WIDTH / 2, Engine.Config.GAME_HEIGHT / 2 - 200);
            quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
            quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
            player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
            // The notes' number formatting runs here once, so its first-use cost is not in
            // the measured frames (the drink frame writes notes too).
            FrameCapture.note("buff_icons: set up at update " + updatesInZone + ", monsters cleared, Quicksilver in "
                    + "slot 3; " + speedNote(player) + "; " + describeBuffs(player));
            return;
        }
        int t = updatesInZone - DRINK_AT;
        if (t < 0) {
            return;
        }
        if (t == 0) {
            speedBefore = player.getSpeed();
            statBefore = player.getStats().get(Stat.MOVEMENT_SPEED);
            long drinkStart = System.nanoTime();
            drunk = player.useFlask(EquipmentSlot.FLASK_3);
            drinkMillis = (System.nanoTime() - drinkStart) / 1e6;
            // The notes of the drink are written on the next update: writing a notes line takes
            // about 2 ms, which would count in the measured drink frame though the game never does it.
            return;
        }
        if (t == 1) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: before drinking: Movement Speed stat %.2f%%, getSpeed() %.4f px per update, buffs 0, "
                            + "Quicksilver charges 60 of 60", statBefore, speedBefore));
            FrameCapture.note("buff_icons: drink at update " + DRINK_AT + " (key 3 path, Player.useFlask): drunk = "
                    + drunk + ", charges now " + quicksilver.getCharges() + ", buffs (one update later) "
                    + describeBuffs(player));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: the drink frame (measured as update 1): Player.useFlask took %.3f ms, drawing the "
                            + "first icon %.3f ms, the whole update + draw %.2f ms",
                    drinkMillis, zone.getHud().getLastBuffDrawMillis(), game.getLastFrameMillis()));
        }
        if (t <= SAMPLE) {
            frameMillis.add(game.getLastFrameMillis());
        }
        if (lifetime < 0 && player.getBuffs().isEmpty()) {
            lifetime = t;
            FrameCapture.note("buff_icons: icon list empty " + lifetime + " updates after drinking (expected 360 +- 2) -> "
                    + (Math.abs(lifetime - 360) <= 2));
        }
        if (t == 30 || t == 120 || t == 330) {
            int[] expected = {6, 4, 1};
            int which = t == 30 ? 0 : t == 120 ? 1 : 2;
            int shown = player.getBuffs().isEmpty() ? -1
                    : player.getBuffs().get(0).getSecondsShown(Player.getUpdatesPerSecond());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: %.1f s after drinking: number shown %d (updates left %d, expected %d) -> %b",
                    t / 60.0, shown, player.getBuffs().isEmpty() ? 0 : player.getBuffs().get(0).getUpdatesLeft(),
                    expected[which], shown == expected[which]));
        }
        if (t == 60) {
            speedDuring = player.getSpeed();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: 1.0 s after drinking: %s; during/before stat %.4f, getSpeed %.4f (expected 1.40 within 1%%) -> %b",
                    speedNote(player), player.getStats().get(Stat.MOVEMENT_SPEED) / statBefore,
                    speedDuring / speedBefore, Math.abs(speedDuring / speedBefore - 1.4) <= 0.014));
        }
        if (t == 120) {
            FrameCapture.request("buff_icons_2s");
            java.awt.Rectangle box = zone.getHud().buffFrameBox(0);
            FrameCapture.note("buff_icons: shot buff_icons_2s, " + player.getBuffs().size() + " icon(s): "
                    + describeBuffs(player) + "; first frame at " + box.x + "," + box.y + " size " + box.width + "x"
                    + box.height + " (Buff frame, 98x96 at 62.5%)");
        }
        if (t == SAMPLE) {
            FrameCapture.note(frameTimeSummary("buff_icons: updates 1-300 after drinking (icon shown)", frameMillis));
            FrameCapture.note(frameLimits("buff_icons: icon shown", frameMillis));
            int slowest = 0;
            for (int i = 1; i < frameMillis.size(); i++) {
                if (frameMillis.get(i) > frameMillis.get(slowest)) {
                    slowest = i;
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: slowest frame %.2f ms at update %d after drinking; frames 1-5: %s",
                    frameMillis.get(slowest), slowest + 1, frameMillis.subList(0, 5)));
        }
        if (t == END_SHOT) {
            FrameCapture.request("buff_icons_end");
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: 6.0 s + 2 updates after drinking: shot buff_icons_end, buffs %d, %s; after equals "
                            + "before exactly = %b (before %.4f, after %.4f)",
                    player.getBuffs().size(), speedNote(player), player.getSpeed() == speedBefore, speedBefore,
                    player.getSpeed()));
        }
        if (t == SECOND_DRINK) {
            quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
            boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
            // Test only: a harmful entry, to show the red Debuff frame next to the buff.
            zone.getHud().prepareBuffPicture(TEST_PICTURE);
            player.addBuff(new Buff("Test harmful effect", TEST_PICTURE, true, 600));
            FrameCapture.note("buff_icons: charges refilled to 60, drunk again = " + drunk
                    + ", test harmful entry added: " + describeBuffs(player));
        }
        if (t == TWO_SHOT) {
            FrameCapture.request("buff_icons_two");
            java.awt.Rectangle first = zone.getHud().buffFrameBox(0);
            java.awt.Rectangle second = zone.getHud().buffFrameBox(1);
            java.awt.Rectangle minimap = new java.awt.Rectangle(Engine.Config.GAME_WIDTH - Minimap.MARGIN - Minimap.SIZE,
                    Minimap.TOP, Minimap.SIZE, Minimap.SIZE);
            int flaskTop = zone.getHud().flaskArchTop();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: shot buff_icons_two, %s; frames at %d,%d and %d,%d (%dx%d, gap %d px), frames overlap "
                            + "each other = %b, overlap the minimap (%d,%d %dx%d) = %b, reach the flask arches (top %d) = %b",
                    describeBuffs(player), first.x, first.y, second.x, second.y, first.width, first.height,
                    second.x - first.x - first.width, first.intersects(second), minimap.x, minimap.y, minimap.width,
                    minimap.height, first.intersects(minimap) || second.intersects(minimap), flaskTop,
                    second.y + second.height + 30 > flaskTop));
        }
        if (t == DEATH) {
            player.takeDamage(player.getLife() + 1_000_000);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "buff_icons: life set to 0: dead = %b, buffs after death = %d, %s, back at the base value = %b",
                    player.isDead(), player.getBuffs().size(), speedNote(player), player.getSpeed() == speedBefore));
        }
        if (t == DEATH + 4) {
            FrameCapture.request("buff_icons_dead");
            FrameCapture.note("buff_icons: shot buff_icons_dead, the death panel without buff icons, buffs "
                    + player.getBuffs().size());
        }
        if (t == DEATH + 6) {
            // Back alive, so the older scenarios played after this one start as usual.
            zone.resurrectAtCheckpoint();
            game.stop();
        }
    }

    private static String describeBuffs(Player player) {
        StringBuilder text = new StringBuilder("[");
        for (Buff buff : player.getBuffs()) {
            if (text.length() > 1) {
                text.append("; ");
            }
            text.append(buff.getName()).append(buff.isHarmful() ? " (harmful, Debuff frame)" : " (Buff frame)")
                    .append(", ").append(buff.getUpdatesLeft()).append(" updates left, shows ")
                    .append(buff.getSecondsShown(Player.getUpdatesPerSecond()));
        }
        return text.append("]").toString();
    }
}
