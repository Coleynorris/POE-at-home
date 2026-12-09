package Exile;

import Engine.GamePad;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ExileGamePad extends GamePad {
    public static final int NO_KEY = KeyEvent.VK_UNDEFINED;

    private final int attackKey = KeyEvent.VK_SPACE;
    private final int flinchKey = KeyEvent.VK_H;
    private final int dieKey = KeyEvent.VK_K;
    private final int reviveKey = KeyEvent.VK_R;
    private final int fullScreenKey = KeyEvent.VK_F;
    private final int debugKey = KeyEvent.VK_G;
    private final int reloadKey = KeyEvent.VK_L;
    private final int characterMenuKey = KeyEvent.VK_C;
    private final int inventoryKey = KeyEvent.VK_I;
    private final int testItemKey = KeyEvent.VK_T;
    private final int passiveTreeKey = KeyEvent.VK_P;
    private final int levelUpKey = KeyEvent.VK_N;
    private final int minimapKey = KeyEvent.VK_M;
    // The overlay map, on Tab as in PoE (the window lets Tab through, see RenderingEngine).
    private final int overlayMapKey = KeyEvent.VK_TAB;
    private final int keyBindingKey = KeyEvent.VK_O;
    // Testing: adds the testing kit (StartingKit.giveTesting) on top of what the player has;
    // with Shift held, puts the stash's sample items in the stash (StartingKit.fillStash).
    private final int testingKitKey = KeyEvent.VK_J;
    // The world panel with the quest journal (WorldPanel). The key binding screen lists skill keys only,
    // so this one is fixed.
    private final int journalKey = KeyEvent.VK_U;
    // Testing: opens the UI kit's test panel (UiKitTestPanel); on Y since U is the journal.
    private final int uiKitKey = KeyEvent.VK_Y;
    // Hides or shows the quest tracker (QuestTracker). The key binding screen has no tracker
    // action, and K (the spec's choice) already kills the player for tests: V is free.
    private final int questTrackerKey = KeyEvent.VK_V;
    // Held: the whole key list shows (only the main keys show otherwise).
    private final int helpKey = KeyEvent.VK_F1;
    // Shows or hides the HUD's information text (DevMode): area and monster lines, FPS, key help.
    private final int infoKey = KeyEvent.VK_F3;
    // Held: a left click attacks toward the cursor without walking ("Stand Still" in PoE).
    private final int standStillKey = KeyEvent.VK_SHIFT;
    // Held: a click on an item moves it straight between the bag and an open vendor window.
    private final int moveItemKey = KeyEvent.VK_CONTROL;
    private final int[] flaskKeys = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5};
    // The keys the game itself watches; skill keys come and go, these stay.
    private final Set<Integer> fixedKeys;
    private List<Integer> skillKeys = new ArrayList<>();

    // The key binding screen asks for "the next key pressed": that press goes to it only
    // (it doesn't fire a skill, open a window or quit), and the key's auto-repeat is
    // ignored until it is let go.
    private volatile boolean waitingForKey;
    private volatile int caughtKey = NO_KEY;
    private volatile int swallowedKey = NO_KEY;

    public ExileGamePad() {
        bindKey(attackKey);
        bindKey(flinchKey);
        bindKey(dieKey);
        bindKey(reviveKey);
        bindKey(fullScreenKey);
        bindKey(debugKey);
        bindKey(reloadKey);
        bindKey(characterMenuKey);
        bindKey(inventoryKey);
        bindKey(testItemKey);
        bindKey(passiveTreeKey);
        bindKey(levelUpKey);
        bindKey(minimapKey);
        bindKey(overlayMapKey);
        bindKey(keyBindingKey);
        bindKey(testingKitKey);
        bindKey(journalKey);
        bindKey(uiKitKey);
        bindKey(questTrackerKey);
        bindKey(helpKey);
        bindKey(infoKey);
        bindKey(standStillKey);
        bindKey(moveItemKey);
        for (int key : flaskKeys) {
            bindKey(key);
        }
        fixedKeys = getBoundKeys();
    }

    // Watches the skill bar's keys (SkillBar.getKeys); call again after a key changes.
    // Old skill keys stop being watched unless the game uses them for something else.
    public synchronized void watchSkillKeys(List<Integer> keys) {
        for (int old : skillKeys) {
            if (!fixedKeys.contains(old) && !keys.contains(old)) {
                unbindKey(old);
            }
        }
        skillKeys = new ArrayList<>(keys);
        for (int key : skillKeys) {
            if (!isKeyBound(key)) {
                bindKey(key);
            }
        }
    }

    // What a fixed game key does, for "Key already used by ...", or null if it is free
    // for a skill. T (test item) and R (revive) are left out: they are default skill keys.
    public String useOf(int keyCode) {
        for (int i = 0; i < flaskKeys.length; i++) {
            if (keyCode == flaskKeys[i]) {
                return "Flask " + (i + 1);
            }
        }
        return switch (keyCode) {
            case KeyEvent.VK_C -> "Character";
            case KeyEvent.VK_I -> "Inventory";
            case KeyEvent.VK_P -> "Passive Skill Tree";
            case KeyEvent.VK_N -> "Level up (test)";
            case KeyEvent.VK_O -> "Key Bindings";
            case KeyEvent.VK_M -> "Minimap";
            case KeyEvent.VK_TAB -> "Overlay map";
            case KeyEvent.VK_F -> "Full screen";
            case KeyEvent.VK_G -> "Debug boxes";
            case KeyEvent.VK_L -> "Leave and come back";
            case KeyEvent.VK_H -> "Hurt (test)";
            case KeyEvent.VK_K -> "Die (test)";
            case KeyEvent.VK_J -> "Testing kit, Shift: stash items (test)";
            case KeyEvent.VK_U -> "World Panel";
            case KeyEvent.VK_Y -> "UI kit panel (test)";
            case KeyEvent.VK_V -> "Quest Tracker";
            case KeyEvent.VK_F1 -> "Key help";
            case KeyEvent.VK_F3 -> "Information text";
            case KeyEvent.VK_SPACE -> "Attack";
            case KeyEvent.VK_SHIFT -> "Stand still";
            case KeyEvent.VK_CONTROL -> "Move item (Ctrl + click)";
            case KeyEvent.VK_ESCAPE -> "Menu";
            default -> null;
        };
    }

    // The next key pressed is kept for takeCaughtKey instead of acting.
    public void waitForKey() {
        caughtKey = NO_KEY;
        waitingForKey = true;
    }

    public void stopWaitingForKey() {
        waitingForKey = false;
        caughtKey = NO_KEY;
    }

    public boolean isWaitingForKey() {
        return waitingForKey;
    }

    // The key caught since waitForKey, or NO_KEY (then forgets it).
    public int takeCaughtKey() {
        int key = caughtKey;
        caughtKey = NO_KEY;
        return key;
    }

    // Characters typed (the name field of the creation screen reads them); BackSpace comes as
    // '\b' and Enter as '\n', as the window gives them.
    private final java.util.concurrent.ConcurrentLinkedQueue<Character> typed = new java.util.concurrent.ConcurrentLinkedQueue<>();

    @Override
    public void keyTyped(KeyEvent e) {
        if (e.getKeyChar() != KeyEvent.CHAR_UNDEFINED) {
            typed.add(e.getKeyChar());
        }
    }

    // Scripted runs: a character typed, as the keyboard gives it.
    public void type(char character) {
        typed.add(character);
    }

    // The characters typed since the last call, in order.
    public String takeTyped() {
        StringBuilder text = new StringBuilder();
        Character next;
        while ((next = typed.poll()) != null) {
            text.append(next);
        }
        return text.toString();
    }

    @Override
    public synchronized void press(int keyCode) {
        if (keyCode == swallowedKey) {
            return;
        }
        if (waitingForKey) {
            caughtKey = keyCode;
            waitingForKey = false;
            swallowedKey = keyCode;
            return;
        }
        super.press(keyCode);
    }

    @Override
    public synchronized void release(int keyCode) {
        if (keyCode == swallowedKey) {
            swallowedKey = NO_KEY;
        }
        super.release(keyCode);
    }

    public boolean isAttackPressed() {
        return isKeyPressed(attackKey);
    }

    public boolean isStandStillPressed() {
        return isKeyPressed(standStillKey);
    }

    public boolean isMoveItemPressed() {
        return isKeyPressed(moveItemKey);
    }

    public boolean isInfoPressed() {
        return isKeyPressed(infoKey);
    }

    // The test keys below answer only in dev mode (DevMode).
    public boolean isFlinchPressed() {
        return DevMode.isOn() && isKeyPressed(flinchKey);
    }

    public boolean isDiePressed() {
        return DevMode.isOn() && isKeyPressed(dieKey);
    }

    public boolean isRevivePressed() {
        return isKeyPressed(reviveKey);
    }

    public boolean isFullScreenPressed() {
        return isKeyPressed(fullScreenKey);
    }

    public boolean isDebugPressed() {
        return DevMode.isOn() && isKeyPressed(debugKey);
    }

    public boolean isCharacterMenuPressed() {
        return isKeyPressed(characterMenuKey);
    }

    public boolean isInventoryPressed() {
        return isKeyPressed(inventoryKey);
    }

    public boolean isKeyBindingPressed() {
        return isKeyPressed(keyBindingKey);
    }

    // Testing: gain one level.
    public boolean isLevelUpPressed() {
        return DevMode.isOn() && isKeyPressed(levelUpKey);
    }

    public boolean isPassiveTreePressed() {
        return isKeyPressed(passiveTreeKey);
    }

    public boolean isTestItemPressed() {
        return DevMode.isOn() && isKeyPressed(testItemKey);
    }

    public boolean isTestingKitPressed() {
        return DevMode.isOn() && isKeyPressed(testingKitKey);
    }

    public boolean isJournalPressed() {
        return isKeyPressed(journalKey);
    }

    public boolean isUiKitPressed() {
        return DevMode.isOn() && isKeyPressed(uiKitKey);
    }

    public boolean isQuestTrackerPressed() {
        return isKeyPressed(questTrackerKey);
    }

    public boolean isHelpPressed() {
        return isKeyPressed(helpKey);
    }

    // Flask keys 1 to 5 (index 0 to 4).
    public boolean isFlaskPressed(int index) {
        return isKeyPressed(flaskKeys[index]);
    }

    public boolean isMinimapPressed() {
        return isKeyPressed(minimapKey);
    }

    public boolean isOverlayMapPressed() {
        return isKeyPressed(overlayMapKey);
    }

    // The overlay map's key, for the key binding screen.
    public int getOverlayMapKey() {
        return overlayMapKey;
    }

    public boolean isReloadPressed() {
        return DevMode.isOn() && isKeyPressed(reloadKey);
    }
}
