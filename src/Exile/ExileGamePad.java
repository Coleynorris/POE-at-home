package Exile;

import Engine.GamePad;

import java.awt.event.KeyEvent;

public class ExileGamePad extends GamePad {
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
    private final int[] flaskKeys = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5};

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
        for (int key : flaskKeys) {
            bindKey(key);
        }
    }

    public boolean isAttackPressed() {
        return isKeyPressed(attackKey);
    }

    public boolean isFlinchPressed() {
        return isKeyPressed(flinchKey);
    }

    public boolean isDiePressed() {
        return isKeyPressed(dieKey);
    }

    public boolean isRevivePressed() {
        return isKeyPressed(reviveKey);
    }

    public boolean isFullScreenPressed() {
        return isKeyPressed(fullScreenKey);
    }

    public boolean isDebugPressed() {
        return isKeyPressed(debugKey);
    }

    public boolean isCharacterMenuPressed() {
        return isKeyPressed(characterMenuKey);
    }

    public boolean isInventoryPressed() {
        return isKeyPressed(inventoryKey);
    }

    // Testing: gain one level.
    public boolean isLevelUpPressed() {
        return isKeyPressed(levelUpKey);
    }

    public boolean isPassiveTreePressed() {
        return isKeyPressed(passiveTreeKey);
    }

    public boolean isTestItemPressed() {
        return isKeyPressed(testItemKey);
    }

    // Flask keys 1 to 5 (index 0 to 4).
    public boolean isFlaskPressed(int index) {
        return isKeyPressed(flaskKeys[index]);
    }

    public boolean isMinimapPressed() {
        return isKeyPressed(minimapKey);
    }

    public boolean isReloadPressed() {
        return isKeyPressed(reloadKey);
    }
}
