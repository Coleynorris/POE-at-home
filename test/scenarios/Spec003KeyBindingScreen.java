package scenarios;

import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.ui.KeyBindingPanel;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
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
import static scenarios.ScenarioSupport.close;

// The capture scenarios of spec 003-key-binding-screen:
// Key binding screen for the five skill slots.
public final class Spec003KeyBindingScreen {
    private Spec003KeyBindingScreen() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("keybind_open", KeyBindOpen::new);
        registry.register("keybind_rebind", KeyBindRebind::new);
        registry.register("keybind_conflict", KeyBindConflict::new);
    }

    // O opens the key binding screen; five updates later it is shot with its five rows.
    static class KeyBindOpen implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            switch (updatesInZone) {
                case 30 -> game.getGamePad().press(KeyEvent.VK_O);
                case 31 -> game.getGamePad().release(KeyEvent.VK_O);
                case 36 -> {
                    FrameCapture.request("keybind_open");
                    FrameCapture.note("keybind_open: panel open = " + zone.getKeyBindingPanel().isOpen());
                    Player player = game.getPlayer();
                    SkillBar bar = player.getSkillBar();
                    for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                        Skill skill = bar.skillIn(slot, player.getSkills());
                        FrameCapture.note("keybind_open: slot" + (slot + 1) + " = "
                                + (skill == null ? "Empty slot" : skill.getType().getDisplayName())
                                + ", key " + bar.getKeyName(slot));
                    }
                }
                // The close button at the right end of the title bar still closes the panel.
                case 38 -> {
                    java.awt.Point close = zone.getKeyBindingPanel().closeButtonCentre();
                    FrameCapture.note("keybind_open: close button at " + close.x + "," + close.y
                            + " (panel " + 640 + "-" + (640 + Math.round(970 * 0.625)) + " wide)");
                    clickAt(game, close);
                }
                case 39 -> game.getMouse().setLeftPressed(false);
                case 41 -> {
                    FrameCapture.note("keybind_open: clicking the close button closed the panel = "
                            + !zone.getKeyBindingPanel().isOpen());
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // Slot 1 rebound to Z, then one press of Z and one of Q with the mana logged: only Z casts.
    static class KeyBindRebind implements CaptureScenario {
        private double manaBefore;
        private boolean castOnZ;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            SkillBar bar = player.getSkillBar();
            KeyBindingPanel panel = zone.getKeyBindingPanel();
            switch (updatesInZone) {
                case 30 -> pad.press(KeyEvent.VK_O);
                case 31 -> pad.release(KeyEvent.VK_O);
                case 35 -> clickAt(game, panel.keyBoxCentre(0));
                case 36 -> game.getMouse().setLeftPressed(false);
                case 37 -> FrameCapture.request("keybind_waiting");
                case 38 -> {
                    FrameCapture.note("keybind_rebind: slot1 waiting for a key = " + (panel.getWaitingSlot() == 0)
                            + " (keybind_waiting.png)");
                    FrameCapture.note("keybind_rebind: slot1 key before = " + bar.getKeyName(0));
                    pad.press(KeyEvent.VK_Z);
                }
                case 39 -> pad.release(KeyEvent.VK_Z);
                case 42 -> {
                    FrameCapture.request("keybind_rebind");
                    FrameCapture.note("keybind_rebind: slot1 key before = Q, after = " + bar.getKeyName(0));
                    FrameCapture.note("keybind_rebind: pad watches Z = " + pad.isKeyBound(KeyEvent.VK_Z));
                    FrameCapture.note("keybind_rebind: pad watches Q = " + pad.isKeyBound(KeyEvent.VK_Q));
                }
                case 43 -> pad.press(KeyEvent.VK_O);
                case 44 -> {
                    pad.release(KeyEvent.VK_O);
                    game.getMouse().placeAt(1300, 500);
                }
                case 50 -> {
                    FrameCapture.note("keybind_rebind: panel closed = " + !panel.isOpen());
                    manaBefore = player.getMana();
                    pad.press(KeyEvent.VK_Z);
                }
                case 51 -> {
                    pad.release(KeyEvent.VK_Z);
                    noteCast("Z", manaBefore, player, bar);
                }
                // Long enough for the Z swing to end and the player to act again.
                case 150 -> {
                    FrameCapture.note("keybind_rebind: player can act before the Q press = " + player.canAct());
                    manaBefore = player.getMana();
                    pad.press(KeyEvent.VK_Q);
                }
                case 151 -> {
                    pad.release(KeyEvent.VK_Q);
                    noteCast("Q", manaBefore, player, bar);
                }
                case 152 -> {
                    FrameCapture.request("keybind_rebind_after");
                    game.stop();
                }
                default -> { }
            }
        }

        private void noteCast(String key, double before, Player player, SkillBar bar) {
            double cost = Math.floor(bar.skillIn(0, player.getSkills()).computeStats(player).manaCost);
            double after = player.getMana();
            // Mana regenerates a little during the update, so the drop is a bit under the cost.
            boolean cast = cost > 0 && before - after > cost / 2;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "keybind_rebind: press %s: mana before %.2f, after %.2f (slot1 skill costs %.0f), player state %s -> cast on %s = %b",
                    key, before, after, cost, player.getState(), key, cast));
            if (key.equals("Q")) {
                FrameCapture.note("keybind_rebind: cast on Z = " + castOnZ + ", cast on Q = " + cast);
            } else {
                castOnZ = cast;
            }
        }
    }

    // I refused (shot with the red message), Escape cancels, a click on a key box while
    // waiting neither walks nor casts, slot 2 takes slot 3's key (swap), then reset.
    static class KeyBindConflict implements CaptureScenario {
        private double xBefore;
        private double yBefore;
        private double manaBefore;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            SkillBar bar = player.getSkillBar();
            KeyBindingPanel panel = zone.getKeyBindingPanel();
            switch (updatesInZone) {
                case 30 -> pad.press(KeyEvent.VK_O);
                case 31 -> pad.release(KeyEvent.VK_O);
                case 35 -> clickAt(game, panel.keyBoxCentre(0));
                case 36 -> game.getMouse().setLeftPressed(false);
                case 38 -> pad.press(KeyEvent.VK_I);
                case 39 -> pad.release(KeyEvent.VK_I);
                case 41 -> {
                    FrameCapture.request("keybind_conflict");
                    FrameCapture.note("keybind_conflict: message \"" + panel.getMessage() + "\"");
                    FrameCapture.note("keybind_conflict: refused I -> key kept = " + (bar.getKey(0) == KeyEvent.VK_Q)
                            + " (slot1 key " + bar.getKeyName(0) + "), inventory opened = " + zone.isInventoryOpen());
                }
                // Escape while waiting: no change, and the game doesn't quit.
                case 45 -> clickAt(game, panel.keyBoxCentre(0));
                case 46 -> game.getMouse().setLeftPressed(false);
                case 48 -> {
                    FrameCapture.note("keybind_conflict: before Escape: waiting = " + panel.isWaiting()
                            + ", keys " + keys(bar));
                    pad.press(KeyEvent.VK_ESCAPE);
                }
                case 49 -> pad.release(KeyEvent.VK_ESCAPE);
                case 51 -> FrameCapture.note("keybind_conflict: Escape while waiting cancels without a change = "
                        + (!panel.isWaiting() && keys(bar).equals("Q W E R T")) + " (waiting " + panel.isWaiting()
                        + ", keys " + keys(bar) + ", panel still open " + panel.isOpen() + ")");
                // A click on a key box while one waits: the player doesn't walk, no skill fires.
                case 55 -> clickAt(game, panel.keyBoxCentre(0));
                case 56 -> game.getMouse().setLeftPressed(false);
                case 58 -> {
                    xBefore = player.getFeetX();
                    yBefore = player.getFeetY();
                    manaBefore = player.getMana();
                    FrameCapture.note("keybind_conflict: waiting for slot1 = " + (panel.getWaitingSlot() == 0)
                            + ", clicking slot4's key box");
                    clickAt(game, panel.keyBoxCentre(3));
                }
                case 59 -> game.getMouse().setLeftPressed(false);
                case 75 -> {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "keybind_conflict: click while waiting: player at %.1f,%.1f before, %.1f,%.1f after -> unchanged = %b; "
                                    + "mana %.2f before, %.2f after -> no skill fired = %b; now waiting for slot %d",
                            xBefore, yBefore, player.getFeetX(), player.getFeetY(),
                            xBefore == player.getFeetX() && yBefore == player.getFeetY(),
                            manaBefore, player.getMana(), player.getMana() >= manaBefore, panel.getWaitingSlot() + 1));
                    pad.press(KeyEvent.VK_ESCAPE);
                }
                case 76 -> pad.release(KeyEvent.VK_ESCAPE);
                // Slot 2 (W) takes slot 3's key (E): they swap.
                case 80 -> clickAt(game, panel.keyBoxCentre(1));
                case 81 -> game.getMouse().setLeftPressed(false);
                case 83 -> pad.press(KeyEvent.VK_E);
                case 84 -> pad.release(KeyEvent.VK_E);
                case 86 -> {
                    FrameCapture.request("keybind_swap");
                    FrameCapture.note("keybind_conflict: swap: slot2 = " + bar.getKeyName(1) + ", slot3 = " + bar.getKeyName(2));
                    FrameCapture.note("keybind_conflict: pad watches W = " + pad.isKeyBound(KeyEvent.VK_W)
                            + ", E = " + pad.isKeyBound(KeyEvent.VK_E));
                }
                case 90 -> clickAt(game, panel.resetButtonCentre());
                case 91 -> game.getMouse().setLeftPressed(false);
                case 93 -> {
                    FrameCapture.request("keybind_reset");
                    FrameCapture.note("keybind_conflict: Reset to default gives " + keys(bar)
                            + " -> " + keys(bar).equals("Q W E R T"));
                }
                default -> normalPlay(game, zone, updatesInZone);
            }
        }

        // AC6: after the key binding changes, the panel closed, normal play still works:
        // I opens the inventory, C the character sheet, flask keys drink, P opens the tree.
        private void normalPlay(ExileGame game, ZoneScene zone, int update) {
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            switch (update) {
                case 96 -> {
                    pad.press(KeyEvent.VK_O);
                    // Away from the windows that open next, so no tooltip covers them.
                    game.getMouse().placeAt(1000, 650);
                }
                case 97 -> pad.release(KeyEvent.VK_O);
                case 100 -> pad.press(KeyEvent.VK_I);
                case 101 -> pad.release(KeyEvent.VK_I);
                case 104 -> {
                    FrameCapture.request("ac6_inventory");
                    FrameCapture.note("ac6: key panel closed = " + !zone.getKeyBindingPanel().isOpen()
                            + ", inventory opened = " + zone.isInventoryOpen());
                }
                case 105 -> pad.press(KeyEvent.VK_I);
                case 106 -> pad.release(KeyEvent.VK_I);
                case 110 -> pad.press(KeyEvent.VK_C);
                case 111 -> pad.release(KeyEvent.VK_C);
                case 114 -> {
                    FrameCapture.request("ac6_character");
                    FrameCapture.note("ac6: inventory closed again = " + !zone.isInventoryOpen()
                            + ", character opened = " + zone.isCharacterOpen());
                }
                case 115 -> pad.press(KeyEvent.VK_C);
                case 116 -> pad.release(KeyEvent.VK_C);
                // H takes 20% of life, so the life flasks have something to give back.
                case 120 -> pad.press(KeyEvent.VK_H);
                case 121 -> pad.release(KeyEvent.VK_H);
                case 124 -> {
                    flaskCharges = new int[FLASK_KEYS.length];
                    for (int i = 0; i < FLASK_KEYS.length; i++) {
                        Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                        flaskCharges[i] = flask == null ? -1 : flask.getCharges();
                        pad.press(FLASK_KEYS[i]);
                    }
                    lifeBefore = player.getLife();
                }
                case 125 -> {
                    for (int key : FLASK_KEYS) {
                        pad.release(key);
                    }
                }
                case 127 -> {
                    FrameCapture.request("ac6_flasks");
                    for (int i = 0; i < FLASK_KEYS.length; i++) {
                        Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                        if (flask == null) {
                            FrameCapture.note("ac6: flask " + (i + 1) + ": no flask in that slot (starting kit), key pressed, nothing to drink");
                        } else {
                            boolean used = flask.getCharges() < flaskCharges[i] && player.isRecovering(flask);
                            FrameCapture.note("ac6: flask " + (i + 1) + " (" + flask.getBase().getDisplayName() + "): charges "
                                    + flaskCharges[i] + " -> " + flask.getCharges() + ", recovering " + player.isRecovering(flask)
                                    + " -> flask " + (i + 1) + " used = " + used);
                        }
                    }
                }
                case 160 -> FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ac6: life %.2f after H, %.2f half a second after the life flasks", lifeBefore, player.getLife()));
                case 162 -> pad.press(KeyEvent.VK_P);
                case 163 -> pad.release(KeyEvent.VK_P);
                case 168 -> {
                    FrameCapture.request("ac6_tree");
                    FrameCapture.note("ac6: tree opened = " + zone.isTreeOpen());
                }
                case 169 -> pad.press(KeyEvent.VK_P);
                case 170 -> pad.release(KeyEvent.VK_P);
                case 173 -> {
                    FrameCapture.request("ac6_hud");
                    FrameCapture.note("ac6: tree closed again = " + !zone.isTreeOpen() + ", game still running");
                }
                case 175 -> game.stop();
                default -> { }
            }
        }

        private static final int[] FLASK_KEYS = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5};
        private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
        private int[] flaskCharges;
        private double lifeBefore;

        private static String keys(SkillBar bar) {
            StringBuilder text = new StringBuilder();
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                text.append(slot == 0 ? "" : " ").append(bar.getKeyName(slot));
            }
            return text.toString();
        }
    }
}
