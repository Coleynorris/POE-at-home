package Engine;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Controller implements KeyListener {
    // Keys are pressed on the window's thread and bound / read on the game's thread.
    private final Map<Integer, Boolean> pressedKeys = new ConcurrentHashMap<>();

    public void bindKey(int keyCode) {
        pressedKeys.put(keyCode, false);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        //do nothing
    }

    @Override
    public void keyPressed(KeyEvent e) {
        press(e.getKeyCode());
    }

    @Override
    public void keyReleased(KeyEvent e) {
        release(e.getKeyCode());
    }

    // A key goes down (from the keyboard, or from a scripted run).
    public void press(int keyCode) {
        pressedKeys.replace(keyCode, true);
    }

    public void release(int keyCode) {
        pressedKeys.replace(keyCode, false);
    }

    public boolean isKeyPressed(int keyCode) {
        return pressedKeys.getOrDefault(keyCode, false);
    }

    // True if this key is watched (bound).
    public boolean isKeyBound(int keyCode) {
        return pressedKeys.containsKey(keyCode);
    }

    public Set<Integer> getBoundKeys() {
        return Set.copyOf(pressedKeys.keySet());
    }

    public void unbindKey(int keyCode) {
        pressedKeys.remove(keyCode);
    }
}
