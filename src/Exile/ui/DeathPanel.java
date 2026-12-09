package Exile.ui;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// The panel PoE shows when the character dies: "You have died!" in the game's skull frame
// (SkullWindow) at the top middle of the screen, with two buttons made of the game's
// generic button pieces (ButtonGeneric{Normal,Hover,Pressed}{Left,Middle,Right}).
// "Resurrect in Town" is greyed: there is no town yet. While it shows, the world behind is
// darkened and the chat area says the character has been slain.
public class DeathPanel {
    public enum Button { NONE, TOWN, CHECKPOINT }

    private static final String ART = "poe/ui/hud/";
    // The game's UI pictures are made for 4K-ready screens: this is their size at 1080p
    // (the same factor as the HUD's).
    private static final double SCALE = 0.625;
    // Top of the panel on the 1920x1080 screen (the reference screenshot: about y 209).
    private static final int TOP = 209;
    // Where things sit inside the panel (screen pixels from its top-left corner), measured
    // on the reference screenshot scaled to 1080p. The title goes in the frame's flat dark
    // band: SkullWindow rows 27-64 (screen +17 to +40), under the top border (rows 22-26)
    // and above the band's lower edge (row 66); a baseline at +36 keeps size 17 inside it.
    private static final int TITLE_BASELINE = 36;
    private static final int TOWN_TOP = 51;
    private static final int CHECKPOINT_TOP = 90;
    private static final int BUTTON_WIDTH = 245;
    // The inside of the frame (picture pixels): the swirl there is dimmed, as in the game,
    // where it hardly shows behind the buttons.
    private static final Rectangle INSIDE = new Rectangle(58, 65, 394, 150);
    private static final Color INSIDE_SHADE = new Color(0, 0, 0, 170);
    // The title is smaller than the button labels, as in the game's death screen.
    private static final int TITLE_SIZE = 17;
    private static final int BUTTON_TEXT_SIZE = 15;
    private static final Color TITLE = new Color(167, 140, 92);
    private static final Color BUTTON_TEXT = new Color(232, 188, 128);
    private static final Color BUTTON_TEXT_HOVER = new Color(255, 222, 170);
    private static final Color DISABLED_TEXT = new Color(120, 116, 108);
    private static final Color DISABLED_SHADE = new Color(30, 30, 30, 150);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    // The world behind the panel loses this share of its brightness.
    private static final double DARKENING = 0.35;
    // The chat line, white, at the left (reference: about x 60, y 588).
    private static final int CHAT_X = 60;
    private static final int CHAT_Y = 588;
    private static final int CHAT_SIZE = 22;

    private final BufferedImage frame = load("SkullWindow");
    private final BufferedImage[] normal = button("Normal");
    private final BufferedImage[] hover = button("Hover");
    private final BufferedImage[] pressed = button("Pressed");
    private final int left = (Config.GAME_WIDTH - frame.getWidth()) / 2;
    private final Rectangle town = buttonBox(TOWN_TOP);
    private final Rectangle checkpoint = buttonBox(CHECKPOINT_TOP);
    private int townClicksIgnored;

    // The whole panel, drawn once for each look of the checkpoint button (normal, hover,
    // pressed): drawing the frame, the shade, the texts and the button pieces every frame
    // would cost far more than one picture.
    private final BufferedImage[] looks = new BufferedImage[3];

    // The looks are drawn now, with the zone, so the first hover costs no frame anything.
    public DeathPanel() {
        for (int look = 0; look < looks.length; look++) {
            looks[look] = drawLook(look);
        }
    }

    // The darkening over the world: drawn after the world and before the HUD, so the HUD
    // stays bright. Clearly visible but light enough to keep the body and the monsters
    // readable (the real death screen dims the world only a little).
    public void drawDarkening(Canvas canvas) {
        canvas.darken(DARKENING);
    }

    // The panel and the chat line. pressing: the left button is held (the pressed look).
    public void draw(Canvas canvas, String characterName, int mouseX, int mouseY, boolean pressing) {
        int look = checkpoint.contains(mouseX, mouseY) ? (pressing ? 2 : 1) : 0;
        canvas.drawImage(looks[look], left, TOP);
        canvas.setFontSize(CHAT_SIZE);
        drawText(canvas, CHAT_X, CHAT_Y, characterName + " has been slain.", Color.WHITE);
    }

    // look: 0 normal, 1 hover, 2 pressed (of the checkpoint button).
    private BufferedImage drawLook(int look) {
        BufferedImage picture = ImageLoader.createCompatibleImage(frame.getWidth(), frame.getHeight(),
                Transparency.TRANSLUCENT);
        Graphics2D graphics = picture.createGraphics();
        // As the game's screen draws (RenderingEngine): smooth text and edges.
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Drawn at its screen place, moved back to the picture's corner.
        graphics.translate(-left, -TOP);
        drawPanel(new Canvas(graphics), look);
        graphics.dispose();
        return picture;
    }

    private void drawPanel(Canvas canvas, int look) {
        canvas.drawImage(frame, left, TOP);
        canvas.drawRectangle((int) Math.round(left + INSIDE.x * SCALE), (int) Math.round(TOP + INSIDE.y * SCALE),
                (int) Math.round(INSIDE.width * SCALE), (int) Math.round(INSIDE.height * SCALE), INSIDE_SHADE);
        canvas.setFontSize(TITLE_SIZE);
        String title = "You have died!";
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(title)) / 2, TOP + TITLE_BASELINE, title, TITLE);

        // The town button never takes the hover look: it can't be used yet.
        drawButton(canvas, town, normal, "Resurrect in Town", DISABLED_TEXT);
        canvas.drawRectangle(town.x + 4, town.y + 4, town.width - 8, town.height - 8, DISABLED_SHADE);
        BufferedImage[] pieces = look == 2 ? pressed : look == 1 ? hover : normal;
        drawButton(canvas, checkpoint, pieces, "Resurrect at Checkpoint", look == 0 ? BUTTON_TEXT : BUTTON_TEXT_HOVER);
    }

    // The button under a screen point.
    public Button buttonAt(int x, int y) {
        if (town.contains(x, y)) {
            return Button.TOWN;
        }
        if (checkpoint.contains(x, y)) {
            return Button.CHECKPOINT;
        }
        return Button.NONE;
    }

    // True if (x, y) is on the panel (frame or buttons).
    public boolean contains(int x, int y) {
        return x >= left && x < left + frame.getWidth() && y >= TOP && y < TOP + frame.getHeight();
    }

    // A click on the town button: nothing happens until the town exists (Z01-MAP).
    public void ignoreTownClick() {
        townClicksIgnored++;
        System.out.println("Resurrect in Town: there is no town yet, click ignored");
    }

    public int getTownClicksIgnored() {
        return townClicksIgnored;
    }

    public Rectangle getTownBox() {
        return new Rectangle(town);
    }

    public Rectangle getCheckpointBox() {
        return new Rectangle(checkpoint);
    }

    private Rectangle buttonBox(int top) {
        return new Rectangle((Config.GAME_WIDTH - BUTTON_WIDTH) / 2, TOP + top, BUTTON_WIDTH, normal[0].getHeight());
    }

    // Left end, middle stretched to the width, right end; the label in gold small caps.
    private void drawButton(Canvas canvas, Rectangle box, BufferedImage[] pieces, String label, Color colour) {
        BufferedImage start = pieces[0];
        BufferedImage middle = pieces[1];
        BufferedImage end = pieces[2];
        canvas.drawImage(start, box.x, box.y);
        canvas.drawImage(middle, box.x + start.getWidth(), box.y,
                box.width - start.getWidth() - end.getWidth(), box.height);
        canvas.drawImage(end, box.x + box.width - end.getWidth(), box.y);
        // The game's small caps: every letter a capital of the same height.
        String text = label.toUpperCase(java.util.Locale.ROOT);
        int size = BUTTON_TEXT_SIZE;
        canvas.setFontSize(size);
        while (size > 10 && canvas.getTextWidth(text) > box.width - 24) {
            canvas.setFontSize(--size);
        }
        int x = box.x + (box.width - canvas.getTextWidth(text)) / 2;
        int baseline = box.y + box.height / 2 + (int) Math.round(size * 0.36);
        drawText(canvas, x, baseline, text, colour);
    }

    private static BufferedImage[] button(String look) {
        return new BufferedImage[]{load("ButtonGeneric" + look + "Left"), load("ButtonGeneric" + look + "Middle"),
                load("ButtonGeneric" + look + "Right")};
    }

    private static BufferedImage load(String name) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE),
                (int) Math.round(image.getHeight() * SCALE));
    }

    private static void drawText(Canvas canvas, int x, int y, String text, Color colour) {
        canvas.drawString(x + 1, y + 1, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
