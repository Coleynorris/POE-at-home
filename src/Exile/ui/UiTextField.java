package Exile.ui;

import Engine.Canvas;

import java.awt.*;

// A one-line text box of the UI kit: the kit's dark inset with a bronze rim, the text in the
// kit's font and a blinking caret after it. It takes the characters it is given (type) and keeps
// only the ones its rule allows, up to its longest length; BackSpace takes the last one away.
public class UiTextField extends UiControl {
    // The caret shows half of every second (60 updates).
    private static final int BLINK_UPDATES = 30;
    private static final int TEXT_LEFT = 14;

    public interface Rule {
        boolean allows(char character);
    }

    private final int longest;
    private final Rule rule;
    private final StringBuilder text = new StringBuilder();
    private int updates;

    public UiTextField(UiPanel panel, int x, int y, int width, int height, int longest, Rule rule) {
        super(panel, x, y, width, height);
        this.longest = longest;
        this.rule = rule;
    }

    @Override
    public String describe() {
        return "text field";
    }

    public String getText() {
        return text.toString();
    }

    public void clear() {
        text.setLength(0);
    }

    // One character typed: BackSpace ('\b') takes the last one away; another is added when the
    // rule allows it and the text is not at its longest. True if the text changed.
    public boolean type(char character) {
        if (character == '\b') {
            if (text.isEmpty()) {
                return false;
            }
            text.setLength(text.length() - 1);
            return true;
        }
        if (text.length() >= longest || !rule.allows(character)) {
            return false;
        }
        text.append(character);
        return true;
    }

    @Override
    protected void update(int mouseX, int mouseY, boolean held) {
        updates++;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        int left = screenX();
        int top = screenY();
        UiPanel.drawInset(canvas, left, top, width, height);
        canvas.setFontSize(UiText.TEXT_SIZE);
        int baseline = top + (height - UiText.LINE_HEIGHT) / 2 + UiText.baseline(0);
        String shown = text.toString();
        UiText.drawShadowed(canvas, shown, left + TEXT_LEFT, baseline, UiText.TEXT);
        if ((updates / BLINK_UPDATES) % 2 == 0) {
            int caretX = left + TEXT_LEFT + UiText.width(shown) + 2;
            canvas.drawRectangle(caretX, top + 10, 2, height - 20, UiText.GOLD);
        }
    }

    // The box on the screen, for the notes.
    public Rectangle box() {
        return bounds();
    }
}
