package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// What is drawn over the zone for the player: the game's own bottom frame (statues,
// flask and skill slots) with the life and mana globes.
// The pictures come from PoE's UI files (resources/poe/ui/hud) and are scaled once.
public class Hud {
    private static final String ART = "poe/ui/hud/";
    // Size of the game's UI pictures at 1080p (they are made for 4K-ready screens).
    private static final double SCALE = 0.625;
    // Where the globe sits inside each frame picture (picture pixels): centre and size.
    private static final int LIFE_CENTRE_X = 218;
    private static final int MANA_CENTRE_X = 692;
    private static final int GLOBE_CENTRE_Y = 166;
    private static final int GLOBE_PICTURE_SIZE = 322;
    private static final int TEXT_SIZE = 28;
    private static final Color SHADOW = new Color(0, 0, 0, 170);
    // The flask arches in the left frame picture (picture pixels): centres and top/bottom.
    private static final int[] FLASK_CENTRE_X = {544, 613, 681, 750, 818};
    private static final int FLASK_TOP = 184;
    private static final int FLASK_BOTTOM = 318;
    private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
    private static final int FLASK_KEY_SIZE = 18;
    // The skill slots in the right frame picture: left edges, top and size (picture pixels).
    private static final int[] SKILL_SLOT_X = {102, 184, 268, 350, 435};
    private static final int SKILL_SLOT_Y = 241;
    private static final int SKILL_SLOT_SIZE = 78;
    private static final Color NO_MANA = new Color(20, 30, 90, 150);
    // Skill hotkey letters: PoE's small cream letters (compared with the game's skill bar in
    // https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/238960/6d65ee65891d3e467ee0318a75db3591329d6ef5/ss_6d65ee65891d3e467ee0318a75db3591329d6ef5.1920x1080.jpg).
    private static final int SKILL_KEY_SIZE = 13;
    private static final Color SKILL_KEY = new Color(230, 220, 190);
    private final java.util.EnumMap<GemType, BufferedImage> skillIcons = new java.util.EnumMap<>(GemType.class);
    // The same icons in grey, for a skill whose gem is switched off (requirements not met).
    private final java.util.EnumMap<GemType, BufferedImage> greyIcons = new java.util.EnumMap<>(GemType.class);
    private static final Color GEM_DISABLED = new Color(0, 0, 0, 120);
    // A skill on cooldown (the project's look: PoE draws a dark clock-style sweep with the
    // seconds on it): the sweep's dark see-through cover, the seconds in the flask keys' small
    // HUD size (the slot is 49 px: a 28 px number would fill it), and the ready flash's brightest.
    private static final Color COOLDOWN_SWEEP = new Color(0, 0, 0, 205);
    private static final int COOLDOWN_TEXT_SIZE = FLASK_KEY_SIZE;
    private static final Color COOLDOWN_TEXT = new Color(255, 250, 235);
    private static final int READY_FLASH_ALPHA = 150;
    private final double[] sweepDrawn = new double[SkillBar.SLOTS];
    // Where the liquid is in the full flask picture (fraction of its height).
    private static final double LIQUID_TOP = 0.335;
    private static final double LIQUID_BOTTOM = 0.915;
    private static final int FLASK_GLOW_WIDTH = 38;
    private static final Color FLASK_GLOW = new Color(255, 230, 150, 200);
    private final java.util.EnumMap<ItemBase, BufferedImage[]> flaskPictures = new java.util.EnumMap<>(ItemBase.class);

    private final BufferedImage leftFrame = load("MainLeft", 1);
    private final BufferedImage rightFrame = load("MainRight", 1);
    private final int globeSize = (int) Math.round(GLOBE_PICTURE_SIZE * SCALE);
    private final BufferedImage[] life = globe("OrbLife");
    private final BufferedImage[] mana = globe("OrbMana");
    // The reserved part of the mana globe (auras): the game's grey globe (OrbReserved) shown over the
    // top share reserved / maximum, with its edge line (OrbReservedTrim) where the band ends.
    private final BufferedImage reservedGlobe = load("OrbReserved", GLOBE_PICTURE_SIZE / 314.0);
    private final BufferedImage reservedTrim = load("OrbReservedTrim", GLOBE_PICTURE_SIZE / 314.0);
    // The height in px of the reserved band last drawn (capture scenarios).
    private int lastReservedHeight;
    // An aura switched on lights its skill bar slot: a warm frame around the icon (the project's look,
    // close to the game's lit slot; no atlas piece was found for it).
    private static final Color AURA_ON_FRAME = new Color(255, 214, 120, 235);
    private static final Color AURA_ON_GLOW = new Color(255, 236, 190, 110);
    private final int frameTop = Config.GAME_HEIGHT - leftFrame.getHeight();
    private final int rightFrameX = Config.GAME_WIDTH - rightFrame.getWidth();

    // Experience bar between the two frames: the game's bar pictures, tiled and stretched.
    private static final int XP_MARKERS = 10;
    private static final Color XP_TEXT = new Color(230, 220, 190);
    private final BufferedImage xpBackground = load("ExperienceBarBackground", 1);
    private final BufferedImage xpFill = load("ExperienceBarFill", 1);
    private final BufferedImage xpMarker = load("ExperienceBarMarker", 1);
    private final int xpLeft = leftFrame.getWidth() - 12;
    private final int xpRight = rightFrameX + 12;
    private final int xpTop = Config.GAME_HEIGHT - xpBackground.getHeight();
    // The square slot left of the flasks (picture pixels): the "passive points to spend"
    // button shows there, as in the game.
    private static final int POINTS_SLOT_X = 447;
    private static final int POINTS_SLOT_Y = 214;
    private static final int POINTS_SLOT_WIDTH = 68;
    private final BufferedImage[] pointsButton = gemLevelupButton((int) Math.round(POINTS_SLOT_WIDTH * SCALE));

    // A gem that can level up gets an entry at the right edge, as in the game: the game's
    // GemLevelupBackground (60 x 100 in the 1080p atlas) with the gem's picture in its upper
    // part and the "+" button (GemLevelupButtonNormal / Hover, 46 x 45) in its lower part, all at
    // their atlas size. Entries stack upward from GEM_ENTRY_BOTTOM; position unverified (spec 027).
    private static final int GEM_ENTRY_CENTRE_X = 1850;
    // A 3 px seam keeps each entry a piece of its own; the column starts at y 770 (about the
    // spec's 760) so four entries still end at y 361, clear of the FPS line (baseline y 354).
    private static final int GEM_ENTRY_BOTTOM = 770;
    // While entries show, the quest tracker's right edge moves this far left of the column.
    private static final int TRACKER_BESIDE_GEM_ENTRIES = 12;
    private static final int GEM_ENTRY_GAP = 3;
    private static final int GEM_PICTURE_SIZE = 40;
    // Where the gem's picture and the button sit inside the background (from its top).
    private static final int GEM_PICTURE_TOP = 6;
    private static final int GEM_BUTTON_BOTTOM_INSET = 4;
    private final BufferedImage gemEntryBackground = ImageLoader.load(ART + "GemLevelupBackground.png");
    private final BufferedImage[] gemButton = gemLevelupButton(0);
    private final java.util.EnumMap<GemType, BufferedImage> gemPictures = new java.util.EnumMap<>(GemType.class);
    // The right edge of the free screen: the entries move left of the inventory while it is open.
    private int gemEntryRight = Config.GAME_WIDTH;

    // The act boss life bar at the top of the screen: the game's frame, ornament and fill.
    private final BufferedImage bossMiddle = load("ActBossFrameMiddle", 1);
    private final BufferedImage bossLeft = load("ActBossFrameLeft", 1);
    private final BufferedImage bossRight = load("ActBossFrameRight", 1);
    private final BufferedImage bossFill = load("ActBossHealthBarFill", 1);
    private final BufferedImage bossOrnament = load("ActBossOrnament", 1);
    // In the top strip, as in the game (its bar at the screen's top edge): the boss's name
    // about 40 px above the frame, the frame's lower ornament ending near y 135, above the
    // quest banner's fixed place (from y 170, ZoneScene.BANNER_TOP).
    private static final int BOSS_BAR_TOP = 70;

    // The name plate of the hovered monster: the game's frame pictures at their 1080p size
    // (EntityFrame<Rarity>..., EntityLifeBar), at the top of the screen (lower while the boss
    // bar or the quest banner shows, see ZoneScene.drawHud).
    private static final int PLATE_TOP = 140;
    private static final int PLATE_NAME_SIZE = 30;
    private static final int PLATE_LINE_SIZE = 22;
    private static final int PLATE_FRAME_GAP = 2;
    private static final int PLATE_NAME_MARGIN = 80;
    private static final int SEE_THROUGH = 100;
    private static final Color PLATE_KIND = new Color(200, 200, 200);
    private static final Color PLATE_MODIFIER = new Color(136, 136, 255);
    private static final Color PLATE_BAR_BACK = new Color(0, 0, 0, 200);
    private final java.util.EnumMap<Rarity, BufferedImage[]> plateFrames = new java.util.EnumMap<>(Rarity.class);
    private final BufferedImage lifeBar = ImageLoader.load(ART + "EntityLifeBar.png");
    private PlateWindow plateWindow;
    // Where the last name plate drawn started (capture scenarios).
    private int lastPlateTop = -1;

    public int getLastPlateTop() {
        return lastPlateTop;
    }

    // The small life bar over a hurt or hovered monster's head: the game's frame
    // (MiniHealthBarBackground, 108x13) with its red fill (MiniHealthBarFillEnemy, 7x13)
    // stretched in it. Where the frame's inside is, in the piece's pixels: columns 3-105 and
    // rows 2-11, the same rows as the fill piece's colour (its rows 0-1 and 12 are clear).
    private static final int MINI_INSIDE_X = 3;
    private static final int MINI_INSIDE_WIDTH = 103;
    private static final int MINI_INSIDE_Y = 2;
    private static final int MINI_INSIDE_HEIGHT = 10;
    // Gap between the top of the monster's picture and the bar's bottom edge.
    private static final int MINI_ABOVE_HEAD = 10;
    private final BufferedImage miniFrame = load("MiniHealthBarBackground", 1);
    private final BufferedImage miniFill = ImageLoader.load(ART + "MiniHealthBarFillEnemy.png");
    private final Rectangle miniFillColour = new Rectangle(0, MINI_INSIDE_Y, miniFill.getWidth(), MINI_INSIDE_HEIGHT);
    private final int miniInsideX = (int) Math.round(MINI_INSIDE_X * SCALE);
    private final int miniInsideY = (int) Math.round(MINI_INSIDE_Y * SCALE);
    private final int miniInsideWidth = (int) Math.round(MINI_INSIDE_WIDTH * SCALE);
    private final int miniInsideHeight = (int) Math.round(MINI_INSIDE_HEIGHT * SCALE);

    // The player's timed effects at the top left, one icon each in the order they started,
    // as in PoE: the game's Buff frame (Debuff, red, for a harmful one) at 1080p size with
    // the effect's picture inside, and the seconds left on the game's BuffNumber plate under
    // it. Start corner and gap are estimates (no table gives the UI layout).
    private static final int BUFF_LEFT = 10;
    private static final int BUFF_TOP = 10;
    private static final int BUFF_GAP = 6;
    // The number plate keeps the game's shape (BuffNumber 84x28 at 62.5% = 53x18), centred
    // under the frame with its top 1 px over the frame's bottom edge, so the frame's corner
    // wings still show. The number keeps the project's 28 px text and overhangs the plate a little.
    private static final int BUFF_NUMBER_OVERLAP = 1;
    // Where the 28 px digits' baseline sits under the plate's top, so they look centred on
    // the 18 px plate (as much above it as below) and leave the frame's bottom ornament clear.
    private static final int BUFF_NUMBER_BASELINE = 22;
    private static final Color BUFF_BACK = new Color(0, 0, 0, 200);
    // The bleed mark over a bleeding monster's life bar.
    private static final Color BLEED_DARK = new Color(70, 0, 0);
    private static final Color BLEED_RED = new Color(165, 10, 10);
    private static final Color TAUNT_EDGE = new Color(40, 0, 0);
    private static final Color TAUNT_RED = new Color(230, 40, 30);
    private static final Color BLEED_SHINE = new Color(255, 120, 120, 200);
    private final BufferedImage buffFrame = load("Buff", 1);
    private final BufferedImage debuffFrame = load("Debuff", 1);
    private final BufferedImage buffNumber = load("BuffNumber", 1);
    // The frame's see-through middle, where the effect's picture goes (measured on the frame).
    private final int buffInset = measureInset(buffFrame);

    // The level-up lines' first baseline, and the room under a quest banner when one shows.
    private static final int LEVEL_UP_Y = 260;
    private static final int LEVEL_UP_UNDER_BANNER = 44;
    private int levelUpBelow;

    // The quest tracker (C07): positions are estimates (spec 025: under the minimap, no lower
    // than y 760 so it keeps clear of the flasks and the chat). Text 28 px or larger (the
    // Phase 1 rule): names at 30 px, objectives at UiText's 28 px (the width they wrap to is
    // measured in that font).
    // The quest name clearly larger than its objective (34 px over 28 px), as in the game where
    // the name leads and the objective is a smaller grey line under it.
    public static final int TRACKER_NAME_SIZE = 34;
    public static final int TRACKER_LOWEST = 760;
    private static final int TRACKER_NAME_LINE = 38;
    private static final int TRACKER_MESSAGE_LINE = 30;
    // From a line's bottom up to the text's baseline (the font's descent).
    private static final int TRACKER_NAME_DESCENT = 6;
    private static final int TRACKER_DESCENT = 7;
    private static final int TRACKER_GAP = 12;
    // The glow is a faint halo behind the start of the name, not a dot beside it: the piece at
    // 125 % (61 x 61), its rim softened by a blur, at most this opaque, fading to nothing over
    // the flash.
    public static final double TRACKER_GLOW_ALPHA = 0.2;
    public static final double TRACKER_GLOW_SCALE = 1.25;
    private static final int TRACKER_GLOW_BLUR = 8;
    // The halo's centre: this far right of the name's first letter.
    private static final int TRACKER_GLOW_INTO_NAME = 14;
    private static final Color TRACKER_NAME = new Color(240, 226, 190);
    private static final Color TRACKER_MESSAGE = new Color(190, 188, 182);
    public static final String GLOW_PIECE = "QuestTrackerGlow";
    public static final String BANNER_PIECE = "QuestMessageBackgroundHalf";
    // 49 x 49 in the atlas, scaled and softened once.
    private final BufferedImage trackerGlow = softened(scaledPiece(GLOW_PIECE, TRACKER_GLOW_SCALE), TRACKER_GLOW_BLUR);
    private Rectangle lastTrackerBox;
    private final java.util.List<Rectangle> trackerEntries = new java.util.ArrayList<>();
    private int trackerLinesDrawn;
    // The banner: two pieces side by side (the piece is half of the plate) at the atlas's own
    // size, 1168 x 108. At its fixed top (y 170) its right ornament ends at x 1544, left of the
    // zone's name under the minimap (from x 1558).
    public static final double BANNER_SCALE = 1.0;
    public static final int BANNER_NAME_SIZE = 30;
    private static final int BANNER_NAME_BASELINE = 47;
    private static final int BANNER_MESSAGE_BASELINE = 83;
    private final BufferedImage bannerPlate = makeBannerPlate();
    private final java.util.Map<String, BufferedImage> buffPictures = new java.util.HashMap<>();
    private long lastBuffDrawNanos;

    {
        // Loading and scaling a picture takes tens of milliseconds: the flask buffs' pictures
        // are ready before the first one is drunk, so that frame does not stutter.
        for (ItemBase base : ItemBase.values()) {
            if (base.getMovementSpeedPercent() > 0) {
                prepareBuffPicture(Player.flaskBuffPicture(base));
            }
        }
        // Fortify's too: it comes in the middle of a fight.
        prepareBuffPicture(Player.FORTIFY_PICTURE);
        warmUpBuffIcons();
        // The gem pictures of the level-up entries too, so the first entry doesn't stutter.
        for (GemType type : GemType.values()) {
            gemPictures.put(type, ImageLoader.scaled(ImageLoader.load("poe/gems/" + type.getPicture() + ".png"),
                    GEM_PICTURE_SIZE, GEM_PICTURE_SIZE));
        }
    }

    // Makes a buff picture ready to draw (loaded and cut to the frame's middle). ZoneScene
    // calls it in its update for any new buff, so drawing never loads anything.
    public void prepareBuffPicture(String path) {
        if (path == null || buffPictures.containsKey(path)) {
            return;
        }
        int width = buffFrame.getWidth() - 2 * buffInset;
        int height = buffFrame.getHeight() - 2 * buffInset;
        buffPictures.put(path, cover(ImageLoader.load(path), width, height));
    }

    public void prepareBuffPictures(Player player) {
        for (Buff buff : player.getBuffs()) {
            prepareBuffPicture(buff.getPicture());
        }
    }

    // Draws the buff icons; returns the right edge of the row (0 when there is none).
    public int drawBuffs(Canvas canvas, Player player) {
        java.util.List<Buff> buffs = player.getBuffs();
        if (buffs.isEmpty()) {
            return 0;
        }
        long start = System.nanoTime();
        canvas.setFontSize(TEXT_SIZE);
        int x = BUFF_LEFT;
        for (Buff buff : buffs) {
            drawBuffIcon(canvas, buff, x, BUFF_TOP);
            x += buffFrame.getWidth() + BUFF_GAP;
        }
        lastBuffDrawNanos = System.nanoTime() - start;
        return x - BUFF_GAP;
    }

    // How long the last drawBuffs with icons took (capture scenarios check the first one).
    double getLastBuffDrawMillis() {
        return lastBuffDrawNanos / 1e6;
    }

    // One icon: the dark middle, the effect's picture, the frame, the plate and the seconds left.
    private void drawBuffIcon(Canvas canvas, Buff buff, int x, int y) {
        int frameWidth = buffFrame.getWidth();
        int frameHeight = buffFrame.getHeight();
        int numberTop = y + frameHeight - BUFF_NUMBER_OVERLAP;
        canvas.drawRectangle(x + buffInset, y + buffInset, frameWidth - 2 * buffInset,
                frameHeight - 2 * buffInset, BUFF_BACK);
        BufferedImage picture = buff.getPicture() == null ? null : buffPictures.get(buff.getPicture());
        if (picture != null) {
            canvas.drawImage(picture, x + buffInset, y + buffInset);
        }
        canvas.drawImage(buff.isHarmful() ? debuffFrame : buffFrame, x, y);
        // A buff with stacks (Momentum) shows their count in its top right corner, as in PoE.
        if (buff.getStacks() > 0) {
            String stacks = String.valueOf(buff.getStacks());
            drawText(canvas, x + frameWidth - buffInset - canvas.getTextWidth(stacks) - 2,
                    y + buffInset + canvas.getTextAscent(), stacks, Color.WHITE);
        }
        // A lasting buff (an aura) has no time left to show: no number plate.
        if (buff.isLasting()) {
            return;
        }
        canvas.drawImage(buffNumber, x + (frameWidth - buffNumber.getWidth()) / 2, numberTop);
        String seconds = String.valueOf(buff.getSecondsShown(Player.getUpdatesPerSecond()));
        drawText(canvas, x + (frameWidth - canvas.getTextWidth(seconds)) / 2, numberTop + BUFF_NUMBER_BASELINE,
                seconds, Color.WHITE);
    }

    // Draws every kind of icon once on a throw-away picture, so the first real icon in play
    // does not pay for the first run of this drawing code (it made that frame several times slower).
    private void warmUpBuffIcons() {
        BufferedImage scratch = new BufferedImage(buffFrame.getWidth(), buffFrame.getHeight() + 2 * TEXT_SIZE,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scratch.createGraphics();
        Canvas canvas = new Canvas(graphics);
        canvas.setFontSize(TEXT_SIZE);
        java.util.List<String> pictures = new java.util.ArrayList<>(buffPictures.keySet());
        pictures.add(null);
        for (String picture : pictures) {
            for (int seconds = 1; seconds <= 10; seconds++) {
                drawBuffIcon(canvas, new Buff("warm-up", picture, seconds % 2 == 0,
                        seconds * Player.getUpdatesPerSecond()), 0, 0);
            }
        }
        graphics.dispose();
    }

    // The buff whose icon (frame and number plate) is under the mouse, or null.
    public Buff buffAt(Player player, int x, int y) {
        java.util.List<Buff> buffs = player.getBuffs();
        for (int i = 0; i < buffs.size(); i++) {
            Rectangle box = buffFrameBox(i);
            box.height += buffNumber.getHeight();
            if (box.contains(x, y)) {
                return buffs.get(i);
            }
        }
        return null;
    }

    // Where the i-th buff icon's frame is on the screen (for the capture scenarios).
    public Rectangle buffFrameBox(int index) {
        return new Rectangle(BUFF_LEFT + index * (buffFrame.getWidth() + BUFF_GAP), BUFF_TOP,
                buffFrame.getWidth(), buffFrame.getHeight());
    }

    // An effect's picture covering the frame's whole middle, as the game's icon art does:
    // scaled until both sides are filled, then the overflow cut off. A tall picture (a flask)
    // keeps its lower part, the bottle's body, rather than the neck.
    private static BufferedImage cover(BufferedImage image, int width, int height) {
        double scale = Math.max((double) width / image.getWidth(), (double) height / image.getHeight());
        int scaledWidth = Math.max(width, (int) Math.ceil(image.getWidth() * scale));
        int scaledHeight = Math.max(height, (int) Math.ceil(image.getHeight() * scale));
        BufferedImage scaled = ImageLoader.scaled(image, scaledWidth, scaledHeight);
        int x = (scaledWidth - width) / 2;
        int y = scaledHeight > height ? (int) Math.round((scaledHeight - height) * 0.7) : 0;
        return scaled.getSubimage(x, y, width, height);
    }

    // How far in from the left the frame's see-through middle starts, on its middle row.
    private static int measureInset(BufferedImage frame) {
        int row = frame.getHeight() / 2;
        int x = 0;
        while (x < frame.getWidth() / 2 && alpha(frame, x, row) < SEE_THROUGH) {
            x++;
        }
        while (x < frame.getWidth() / 2 && alpha(frame, x, row) >= SEE_THROUGH) {
            x++;
        }
        // A frame without a see-through middle: about the game frame's border width.
        return x >= frame.getWidth() / 2 ? frame.getWidth() / 7 : x;
    }

    // Draws a boss's name and life bar at the top middle of the screen; returns the
    // bottom of the bar, so a name plate can go under it.
    public int drawBossBar(Canvas canvas, Monster boss) {
        int width = bossMiddle.getWidth();
        int x = (Config.GAME_WIDTH - width) / 2;
        int y = BOSS_BAR_TOP;
        int fillTop = y + (bossMiddle.getHeight() - bossFill.getHeight()) / 2;
        int filled = bossBarFill(boss);
        canvas.drawRectangle(x, fillTop, width, bossFill.getHeight(), new Color(0, 0, 0, 200));
        if (filled > 0) {
            canvas.drawImage(bossFill, x, fillTop, filled, bossFill.getHeight());
        }
        canvas.drawImage(bossMiddle, x, y);
        canvas.drawImage(bossLeft, x - bossLeft.getWidth() + 6, y);
        canvas.drawImage(bossRight, x + width - 6, y);
        // The ornament's art is in the top third of its picture: it sits on the bar's top edge.
        canvas.drawImage(bossOrnament, (Config.GAME_WIDTH - bossOrnament.getWidth()) / 2, y - bossOrnament.getHeight() / 3 + 4);
        canvas.setFontSize(TEXT_SIZE);
        String name = boss.getName();
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(name)) / 2, y - bossOrnament.getHeight() / 3 - 4,
                name, new Color(175, 96, 37));
        canvas.setFontSize(FLASK_KEY_SIZE + 2);
        String life = (int) Math.ceil(boss.getLife()) + " / " + (int) boss.getMaximumLife();
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(life)) / 2, fillTop + bossFill.getHeight() / 2 + 8,
                life, Color.WHITE);
        return y + bossMiddle.getHeight();
    }

    // Width in pixels of the red part of the boss bar, and of the whole bar.
    public int bossBarFill(Monster boss) {
        return (int) Math.round(bossBarWidth() * Math.max(0, boss.getLife() / boss.getMaximumLife()));
    }

    public int bossBarWidth() {
        return bossMiddle.getWidth();
    }

    // The small life bar over a monster, in world pixels (draw it with the camera on): the
    // frame centred over its feet, its bottom edge a little above the top of its picture,
    // the fill from the left to the share of life left.
    public void drawMiniLifeBar(Canvas canvas, Monster monster) {
        drawMiniLifeBar(canvas, miniLifeBarBox(monster), miniLifeBarFill(monster));
    }

    // The same bar over the player's totem (Decoy Totem).
    public void drawMiniLifeBar(Canvas canvas, Totem totem) {
        drawMiniLifeBar(canvas, miniLifeBarBox(totem.getFeetX(), totem.getFeetY(), totem.getHeadHeight()),
                miniLifeBarFill(totem.isDead(), totem.getLife(), totem.getMaximumLife()));
    }

    private void drawMiniLifeBar(Canvas canvas, Rectangle box, int filled) {
        canvas.drawImage(miniFrame, box.x, box.y);
        if (filled > 0) {
            canvas.drawImage(miniFill, miniFillColour, box.x + miniInsideX, box.y + miniInsideY, filled, miniInsideHeight);
        }
    }

    // A bleeding monster's mark: a dark red drop of blood just left of its small life bar
    // (the game's look is not in the tables: an allowed difference). World pixels.
    public void drawBleedMark(Canvas canvas, Monster monster) {
        Rectangle box = bleedMarkBox(monster);
        int round = box.width;
        int roundTop = box.y + box.height - round;
        int middle = box.x + round / 2;
        // A drop: circles getting smaller toward the pointed top, dark edge first, then the red
        // inside, then a small shine.
        double[] shares = {0.78, 0.58, 0.4, 0.24};
        for (int pass = 0; pass < 2; pass++) {
            int inset = pass == 0 ? 0 : 3;
            Color colour = pass == 0 ? BLEED_DARK : BLEED_RED;
            for (int i = 0; i < shares.length; i++) {
                int size = Math.max(2, (int) Math.round(round * shares[i]) - 2 * inset);
                int centreY = roundTop + round / 2 - (int) Math.round((roundTop + round / 2 - box.y - size / 2.0)
                        * (i + 1) / shares.length);
                canvas.drawCircle(middle - size / 2, centreY - size / 2, size, colour);
            }
            canvas.drawCircle(box.x + inset, roundTop + inset, round - 2 * inset, colour);
        }
        canvas.drawCircle(box.x + round / 4, roundTop + round / 4, round / 4, BLEED_SHINE);
    }

    // A monster a warcry taunted: a small red arrow pointing down at it, over its small life bar's place
    // (the game's taunt look is not in the tables: an allowed difference, spec 060). World pixels.
    public void drawTauntMark(Canvas canvas, Monster monster) {
        Rectangle box = tauntMarkBox(monster);
        int middle = box.x + box.width / 2;
        int shaftWidth = box.width / 3;
        int headTop = box.y + box.height * 2 / 5;
        for (int pass = 0; pass < 2; pass++) {
            // A dark edge first, then the red inside 2 px smaller.
            int in = pass * 2;
            Color colour = pass == 0 ? TAUNT_EDGE : TAUNT_RED;
            canvas.drawRectangle(middle - shaftWidth / 2 + in, box.y + in, shaftWidth - 2 * in, headTop - box.y + 1,
                    colour);
            canvas.drawPolygon(new int[]{box.x + in * 2, box.x + box.width - in * 2, middle},
                    new int[]{headTop + in, headTop + in, box.y + box.height - in * 2}, colour);
        }
    }

    // Where a taunted monster's arrow is, in world pixels (centred over its small bar frame).
    public Rectangle tauntMarkBox(Monster monster) {
        Rectangle bar = miniLifeBarBox(monster);
        int width = 22;
        int height = 26;
        return new Rectangle(bar.x + bar.width / 2 - width / 2, bar.y - height - 4, width, height);
    }

    // Where a monster's bleed mark is, in world pixels (left of its small bar frame).
    public Rectangle bleedMarkBox(Monster monster) {
        Rectangle bar = miniLifeBarBox(monster);
        int width = 20;
        int height = 30;
        return new Rectangle(bar.x - width - 4, bar.y + bar.height / 2 - height / 2 - 2, width, height);
    }

    // Where a monster's small bar frame is now, in world pixels.
    public Rectangle miniLifeBarBox(Monster monster) {
        return miniLifeBarBox(monster.getFeetX(), monster.getFeetY(), monster.getHeadHeight());
    }

    // The bar frame over feet at (feetX, feetY) whose picture is headHeight tall.
    public Rectangle miniLifeBarBox(double feetX, double feetY, int headHeight) {
        int x = (int) Math.round(feetX) - miniFrame.getWidth() / 2;
        int bottom = (int) Math.round(feetY) - headHeight - MINI_ABOVE_HEAD;
        return new Rectangle(x, bottom - miniFrame.getHeight(), miniFrame.getWidth(), miniFrame.getHeight());
    }

    // Width in pixels of the red part of a monster's small bar: its share of life of the
    // frame's inside, at least 1 pixel while it lives (an empty bar would read as dead).
    public int miniLifeBarFill(Monster monster) {
        return miniLifeBarFill(monster.isDead(), monster.getLife(), monster.getMaximumLife());
    }

    public int miniLifeBarFill(boolean dead, double life, double maximumLife) {
        if (dead || life <= 0) {
            return 0;
        }
        double share = Math.min(1, life / maximumLife);
        return Math.max(1, (int) Math.round(miniInsideWidth * share));
    }

    // The name plate of the monster under the mouse, at the top middle of the screen as in
    // PoE: its name in the colour of its rarity (a rare's own name, then its kind), the
    // game's frame for that rarity (EntityFrame<Rarity>, left / repeat / middle / repeat /
    // right) with the life bar in its window, and a magic or rare monster's modifiers under it.
    public void drawNamePlate(Canvas canvas, Monster monster) {
        drawNamePlate(canvas, monster, PLATE_TOP);
    }

    // top: where the plate starts (lower than usual while a boss bar shows).
    public void drawNamePlate(Canvas canvas, Monster monster, int top) {
        drawNamePlate(canvas, monster.getRarity(), monster.getName(), monster.getTypeName(),
                monster.getLife() / monster.getMaximumLife(), monster.getModifierNames(), top);
    }

    // The player's totem under the mouse: a normal plate with its name "Totem" (T:monstervarieties
    // r2344 Name) and its life.
    public void drawNamePlate(Canvas canvas, Totem totem, int top) {
        drawNamePlate(canvas, Rarity.NORMAL, Totem.NAME, Totem.NAME, totem.getLife() / totem.getMaximumLife(),
                java.util.List.of(), top);
    }

    private void drawNamePlate(Canvas canvas, Rarity rarity, String name, String kind, double lifeShare,
                               java.util.List<String> modifiers, int top) {
        BufferedImage[] frame = plateFrames.computeIfAbsent(rarity, Hud::loadPlateFrame);
        BufferedImage left = frame[0];
        BufferedImage middle = frame[1];
        BufferedImage right = frame[2];
        BufferedImage repeat = frame[3];
        if (plateWindow == null) {
            plateWindow = measureWindow(left, middle, repeat, right);
        }
        int y = Math.max(PLATE_TOP, top);
        lastPlateTop = y;
        canvas.setFontSize(PLATE_NAME_SIZE);
        int nameWidth = canvas.getTextWidth(name);
        y += PLATE_NAME_SIZE;
        drawText(canvas, (Config.GAME_WIDTH - nameWidth) / 2, y, name, plateColour(rarity));
        if (rarity == Rarity.RARE) {
            canvas.setFontSize(PLATE_LINE_SIZE);
            y += PLATE_LINE_SIZE + 4;
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(kind)) / 2, y, kind, PLATE_KIND);
        }
        // Enough repeat pieces on each side for the frame to be wider than the name.
        int fixed = left.getWidth() + middle.getWidth() + right.getWidth();
        int repeats = Math.max(1, (int) Math.ceil((nameWidth + PLATE_NAME_MARGIN - fixed) / (2.0 * repeat.getWidth())));
        int width = fixed + 2 * repeats * repeat.getWidth();
        int x = (Config.GAME_WIDTH - width) / 2;
        int frameTop = y + PLATE_FRAME_GAP;
        // Life bar: a dark back, then the game's bar picture stretched to the share of life left.
        int barX = x + plateWindow.x;
        int barY = frameTop + plateWindow.y;
        int barWidth = width - plateWindow.x - plateWindow.width;
        canvas.drawRectangle(barX, barY, barWidth, plateWindow.height, PLATE_BAR_BACK);
        int filled = (int) Math.round(barWidth * Math.max(0, Math.min(1, lifeShare)));
        if (filled > 0) {
            canvas.drawImage(lifeBar, barX, barY, filled, plateWindow.height);
        }
        int pieceX = x;
        canvas.drawImage(left, pieceX, frameTop);
        pieceX += left.getWidth();
        for (int i = 0; i < repeats; i++, pieceX += repeat.getWidth()) {
            canvas.drawImage(repeat, pieceX, frameTop);
        }
        canvas.drawImage(middle, pieceX, frameTop);
        pieceX += middle.getWidth();
        for (int i = 0; i < repeats; i++, pieceX += repeat.getWidth()) {
            canvas.drawImage(repeat, pieceX, frameTop);
        }
        canvas.drawImage(right, pieceX, frameTop);
        // Modifiers, one per line, under the frame.
        canvas.setFontSize(PLATE_LINE_SIZE);
        y = frameTop + plateWindow.bottom;
        for (String modifier : modifiers) {
            y += PLATE_LINE_SIZE + 2;
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(modifier)) / 2, y, modifier, PLATE_MODIFIER);
        }
    }

    // Normal names are white (the game's Rarity table: Normal #FFFFFF); magic and rare use
    // this project's rarity colours (PoE's item text colours, easier to read than the
    // table's #4040FF / #FFFF30 on a dark frame).
    private static Color plateColour(Rarity rarity) {
        return rarity == Rarity.NORMAL ? Color.WHITE : rarity.getColour();
    }

    private static BufferedImage[] loadPlateFrame(Rarity rarity) {
        String kind = switch (rarity) {
            case NORMAL -> "Normal";
            case MAGIC -> "Magic";
            case RARE -> "Rare";
        };
        String[] parts = {"Left", "Middle", "Right", "Repeat"};
        BufferedImage[] pictures = new BufferedImage[parts.length];
        for (int i = 0; i < parts.length; i++) {
            pictures[i] = ImageLoader.load(ART + "EntityFrame" + kind + parts[i] + ".png");
        }
        return pictures;
    }

    // Where the see-through window for the life bar is in the frame pictures: its left
    // inset (x), top (y), right inset (width), height, and where the frame's art ends at
    // the bottom (bottom). Measured on the pictures, so it follows the game's art.
    private record PlateWindow(int x, int y, int width, int height, int bottom) {
    }

    private static PlateWindow measureWindow(BufferedImage left, BufferedImage middle, BufferedImage repeat,
                                             BufferedImage right) {
        int column = repeat.getWidth() / 2;
        int top = -1;
        int bottom = -1;
        int bestTop = 0;
        int bestHeight = 0;
        for (int row = 0; row <= repeat.getHeight(); row++) {
            boolean clear = row < repeat.getHeight() && alpha(repeat, column, row) < SEE_THROUGH;
            if (clear && top < 0) {
                top = row;
            } else if (!clear && top >= 0) {
                if (row - top > bestHeight) {
                    bestTop = top;
                    bestHeight = row - top;
                }
                top = -1;
            }
        }
        // The middle piece's ornament hangs lowest: the modifier lines start under it.
        for (int row = middle.getHeight() - 1; row >= 0 && bottom < 0; row--) {
            if (alpha(middle, middle.getWidth() / 2, row) >= SEE_THROUGH) {
                bottom = row + 1;
            }
        }
        int middleRow = bestTop + bestHeight / 2;
        int leftInset = left.getWidth();
        while (leftInset > 0 && alpha(left, leftInset - 1, middleRow) < SEE_THROUGH) {
            leftInset--;
        }
        int rightInset = 0;
        while (rightInset < right.getWidth() && alpha(right, rightInset, middleRow) < SEE_THROUGH) {
            rightInset++;
        }
        rightInset = right.getWidth() - rightInset;
        return new PlateWindow(leftInset, bestTop, rightInset, bestHeight, bottom);
    }

    private static int alpha(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 24;
    }

    public void draw(Canvas canvas, Player player) {
        draw(canvas, player, -1, -1);
    }

    public void draw(Canvas canvas, Player player, int mouseX, int mouseY) {
        drawExperienceBar(canvas, player);
        int globeTop = frameTop + (int) Math.round(GLOBE_CENTRE_Y * SCALE) - globeSize / 2;
        drawGlobe(canvas, (int) Math.round(LIFE_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                life, player.getLife(), player.getMaximumLife(), 0);
        drawGlobe(canvas, rightFrameX + (int) Math.round(MANA_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                mana, player.getMana(), player.getMaximumMana(), player.getReservedMana());
        canvas.drawImage(leftFrame, 0, frameTop);
        canvas.drawImage(rightFrame, rightFrameX, frameTop);
        drawFlasks(canvas, player);
        drawSkillBar(canvas, player);
        drawPointsButton(canvas, player, mouseX, mouseY);
        drawLevelUp(canvas, player);
        if (mouseY >= xpTop && mouseX >= xpLeft && mouseX < xpRight) {
            drawExperienceTooltip(canvas, player, mouseX);
        }
    }

    // True if (x, y) is on the passive points button while it shows.
    public boolean isOverPointsButton(Player player, int x, int y) {
        if (player.getPassives().getUnspentPoints() == 0) {
            return false;
        }
        Rectangle box = pointsButtonBox();
        return box.contains(x, y);
    }

    private void drawExperienceBar(Canvas canvas, Player player) {
        for (int x = xpLeft; x < xpRight; x += xpBackground.getWidth()) {
            int width = Math.min(xpBackground.getWidth(), xpRight - x);
            canvas.drawImage(xpBackground, new Rectangle(0, 0, width, xpBackground.getHeight()), x, xpTop);
        }
        int inside = xpRight - xpLeft - 8;
        int filled = (int) Math.round(inside * player.getLevelProgress());
        if (filled > 0) {
            canvas.drawImage(xpFill, xpLeft + 4, xpTop + 1, filled, xpBackground.getHeight() - 2);
        }
        for (int i = 1; i < XP_MARKERS; i++) {
            int x = xpLeft + 4 + inside * i / XP_MARKERS - xpMarker.getWidth() / 2;
            canvas.drawImage(xpMarker, x, xpTop + 1, xpMarker.getWidth(), xpBackground.getHeight() - 2);
        }
    }

    private void drawExperienceTooltip(Canvas canvas, Player player, int mouseX) {
        canvas.setFontSize(FLASK_KEY_SIZE + 4);
        long from = Experience.forLevel(player.getLevel());
        long to = Experience.forLevel(player.getLevel() + 1);
        String text = player.getLevel() >= Experience.MAXIMUM_LEVEL ? "Level 100"
                : String.format("Experience: %,d / %,d (%d%%)    Level %d", player.getExperience(), to,
                (int) Math.floor(100.0 * (player.getExperience() - from) / Math.max(1, to - from)), player.getLevel());
        int width = canvas.getTextWidth(text) + 20;
        int x = Math.max(4, Math.min(Config.GAME_WIDTH - width - 4, mouseX - width / 2));
        int y = xpTop - 40;
        canvas.drawRectangle(x, y, width, 32, new Color(0, 0, 0, 220));
        canvas.drawRectangleOutline(x, y, width, 32, 1, new Color(110, 90, 50));
        drawText(canvas, x + 10, y + 24, text, XP_TEXT);
    }

    private void drawPointsButton(Canvas canvas, Player player, int mouseX, int mouseY) {
        int points = player.getPassives().getUnspentPoints();
        if (points == 0) {
            return;
        }
        Rectangle box = pointsButtonBox();
        canvas.drawImage(pointsButton[box.contains(mouseX, mouseY) ? 1 : 0], box.x, box.y);
        canvas.setFontSize(FLASK_KEY_SIZE);
        String count = String.valueOf(points);
        drawText(canvas, box.x + box.width - canvas.getTextWidth(count) - 1, box.y + box.height - 2, count, Color.WHITE);
        if (box.contains(mouseX, mouseY)) {
            canvas.setFontSize(FLASK_KEY_SIZE + 4);
            String text = points + (points == 1 ? " passive skill point" : " passive skill points") + " to spend (P)";
            int width = canvas.getTextWidth(text) + 20;
            canvas.drawRectangle(box.x, box.y - 42, width, 32, new Color(0, 0, 0, 220));
            drawText(canvas, box.x + 10, box.y - 18, text, XP_TEXT);
        }
    }

    // "You have reached level N" in the middle of the screen for a few seconds after levelling.
    // While a quest banner shows there, the two lines go under it (see setLevelUpBelow).
    private void drawLevelUp(Canvas canvas, Player player) {
        if (!player.isShowingLevelUp()) {
            return;
        }
        int y = Math.max(LEVEL_UP_Y, levelUpBelow + LEVEL_UP_UNDER_BANNER);
        canvas.setFontSize(TEXT_SIZE + 8);
        String text = "You have reached level " + player.getLevel() + "!";
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(text)) / 2, y, text, new Color(240, 210, 140));
        canvas.setFontSize(TEXT_SIZE - 4);
        String hint = "Passive skill point gained: press P to open the passive skill tree";
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(hint)) / 2, y + 40, hint, XP_TEXT);
    }

    // The bottom of something drawn in the level-up lines' place (the quest banner), or 0.
    public void setLevelUpBelow(int bottom) {
        levelUpBelow = bottom;
    }

    // The quest tracker (QuestTracker) on the right, under the minimap's corner lines (the
    // zone's name, monster level and FPS: in PoE too the tracker is under the area's details):
    // per quest its name right aligned in gold-white (34 px), and under it its objective in
    // light grey (28 px), wrapped to 360 px; 12 px between two quests. A quest just updated has
    // the game's glow (QuestTrackerGlow, softened) as a faint halo behind the name's first
    // letters, fading out over its flash. Quests that
    // would reach below TRACKER_LOWEST (the flasks and the chat are under it) are left out.
    // Returns the box drawn (null if nothing).
    public Rectangle drawQuestTracker(Canvas canvas, QuestTracker tracker, int top) {
        return drawQuestTracker(canvas, tracker, top, Config.GAME_WIDTH - Minimap.MARGIN);
    }

    // The same with the text right-aligned on another edge (left of the gem entries).
    public Rectangle drawQuestTracker(Canvas canvas, QuestTracker tracker, int top, int right) {
        lastTrackerBox = null;
        trackerEntries.clear();
        if (!tracker.isVisible() || tracker.getLines().isEmpty()) {
            return null;
        }
        int y = top;
        int left = right;
        int bottom = top;
        int boxTop = top;
        int glowBottom = top;
        trackerLinesDrawn = 0;
        for (QuestTracker.Line line : tracker.getLines()) {
            int height = TRACKER_NAME_LINE + line.messageLines().size() * TRACKER_MESSAGE_LINE;
            if (y + height > TRACKER_LOWEST) {
                break;
            }
            canvas.setFontSize(TRACKER_NAME_SIZE);
            int nameWidth = canvas.getTextWidth(line.name());
            int nameBaseline = y + TRACKER_NAME_LINE - TRACKER_NAME_DESCENT;
            double flash = tracker.flashLeft(line.questId());
            if (flash > 0) {
                // A soft patch behind the name's first letters (drawn before the text).
                canvas.setOpacity((float) (TRACKER_GLOW_ALPHA * flash / QuestTracker.FLASH_SECONDS));
                int glowX = right - nameWidth + TRACKER_GLOW_INTO_NAME - trackerGlow.getWidth() / 2;
                int glowY = y + (TRACKER_NAME_LINE - trackerGlow.getHeight()) / 2;
                canvas.drawImage(trackerGlow, glowX, glowY);
                canvas.resetOpacity();
                left = Math.min(left, glowX);
                boxTop = Math.min(boxTop, glowY);
                glowBottom = Math.max(glowBottom, glowY + trackerGlow.getHeight());
            }
            drawText(canvas, right - nameWidth, nameBaseline, line.name(), TRACKER_NAME);
            int entryLeft = right - nameWidth;
            y += TRACKER_NAME_LINE;
            canvas.setFontSize(UiText.TEXT_SIZE);
            for (String message : line.messageLines()) {
                int width = canvas.getTextWidth(message);
                drawText(canvas, right - width, y + TRACKER_MESSAGE_LINE - TRACKER_DESCENT, message, TRACKER_MESSAGE);
                entryLeft = Math.min(entryLeft, right - width);
                y += TRACKER_MESSAGE_LINE;
            }
            left = Math.min(left, entryLeft);
            bottom = y;
            trackerEntries.add(new Rectangle(entryLeft, bottom - height, right - entryLeft, height));
            trackerLinesDrawn++;
            y += TRACKER_GAP;
        }
        if (trackerLinesDrawn == 0) {
            return null;
        }
        // The text's shadow reaches 2 px further right and down; the first quest's glow may
        // reach a little above the top.
        bottom = Math.max(bottom + 2, glowBottom);
        lastTrackerBox = new Rectangle(left, boxTop, right + 2 - left, bottom - boxTop);
        return lastTrackerBox;
    }

    // The box of the tracker last drawn (null: none), and how many quests it held.
    public Rectangle getLastTrackerBox() {
        return lastTrackerBox;
    }

    // Each quest's text box as last drawn (name and objective lines, without the glow).
    public java.util.List<Rectangle> getTrackerEntries() {
        return java.util.List.copyOf(trackerEntries);
    }

    public int getTrackerLinesDrawn() {
        return lastTrackerBox == null ? 0 : trackerLinesDrawn;
    }

    // The banner of a new objective in the middle of the screen: the game's plate (two
    // QuestMessageBackgroundHalf pieces, one mirrored, see BANNER_SCALE), the quest's
    // name in gold and the objective in white, the whole fading in and out with the banner.
    public void drawQuestBanner(Canvas canvas, QuestTracker tracker, int top) {
        QuestTracker.Banner banner = tracker.getBanner();
        if (banner == null) {
            return;
        }
        canvas.setOpacity((float) tracker.getBannerAlpha());
        canvas.drawImage(bannerPlate, (Config.GAME_WIDTH - bannerPlate.getWidth()) / 2, top);
        canvas.setFontSize(BANNER_NAME_SIZE);
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(banner.name())) / 2, top + BANNER_NAME_BASELINE,
                banner.name(), UiText.GOLD);
        canvas.setFontSize(UiText.TEXT_SIZE);
        drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(banner.message())) / 2,
                top + BANNER_MESSAGE_BASELINE, banner.message(), Color.WHITE);
        canvas.resetOpacity();
    }

    // A UI piece scaled once to a share of its atlas size.
    private static BufferedImage scaledPiece(String name, double scale) {
        BufferedImage piece = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(piece, (int) Math.round(piece.getWidth() * scale),
                (int) Math.round(piece.getHeight() * scale));
    }

    // The picture with room around it and its edges blurred (a box blur run three times, which
    // is close to a Gaussian), so a hard-rimmed piece reads as a soft halo.
    private static BufferedImage softened(BufferedImage piece, int radius) {
        int size = radius + 1;
        // Three passes spread it by three half kernels on each side.
        int room = 3 * (size / 2);
        int width = piece.getWidth() + 2 * room;
        int height = piece.getHeight() + 2 * room;
        // Premultiplied, so the see-through pixels blurred in don't darken the rim.
        BufferedImage padded = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D graphics = padded.createGraphics();
        graphics.drawImage(piece, room, room, null);
        graphics.dispose();
        float[] weights = new float[size * size];
        java.util.Arrays.fill(weights, 1f / weights.length);
        java.awt.image.ConvolveOp blur = new java.awt.image.ConvolveOp(new java.awt.image.Kernel(size, size, weights),
                java.awt.image.ConvolveOp.EDGE_ZERO_FILL, null);
        BufferedImage soft = padded;
        for (int pass = 0; pass < 3; pass++) {
            soft = blur.filter(soft, null);
        }
        return soft;
    }

    // The glow's size on the screen: the scaled picture drawImage gets (capture scenarios).
    public Dimension trackerGlowSize() {
        return new Dimension(trackerGlow.getWidth(), trackerGlow.getHeight());
    }

    public int bannerHeight() {
        return bannerPlate.getHeight();
    }

    public int bannerWidth() {
        return bannerPlate.getWidth();
    }

    // The lowest line of the boss bar's frame (it shows from BOSS_BAR_TOP while a boss is near).
    public int bossBarBottom() {
        return BOSS_BAR_TOP + bossMiddle.getHeight();
    }

    public int bossBarTop() {
        return BOSS_BAR_TOP;
    }

    // The plate: the half piece mirrored on the left, then the piece itself (its ornament
    // ends the right side), made once.
    private static BufferedImage makeBannerPlate() {
        BufferedImage half = scaledPiece(BANNER_PIECE, BANNER_SCALE);
        BufferedImage plate = new BufferedImage(2 * half.getWidth(), half.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D graphics = plate.createGraphics();
        graphics.drawImage(half, half.getWidth(), 0, -half.getWidth(), half.getHeight(), null);
        graphics.drawImage(half, half.getWidth(), 0, null);
        graphics.dispose();
        return plate;
    }

    private Rectangle pointsButtonBox() {
        int size = pointsButton[0].getWidth();
        int centreX = (int) Math.round(POINTS_SLOT_X * SCALE);
        int centreY = frameTop + (int) Math.round(POINTS_SLOT_Y * SCALE);
        return new Rectangle(centreX - size / 2, centreY - pointsButton[0].getHeight() / 2, size, pointsButton[0].getHeight());
    }

    // The game's "+" button, normal and hovered, at a width (0: the atlas size). The passive
    // points button and the gem entries both use it.
    private static BufferedImage[] gemLevelupButton(int width) {
        BufferedImage normal = ImageLoader.load(ART + "GemLevelupButtonNormal.png");
        BufferedImage hover = ImageLoader.load(ART + "GemLevelupButtonHover.png");
        if (width == 0) {
            return new BufferedImage[]{normal, hover};
        }
        int height = (int) Math.round(normal.getHeight() * (double) width / normal.getWidth());
        return new BufferedImage[]{ImageLoader.scaled(normal, width, height), ImageLoader.scaled(hover, width, height)};
    }

    // The gem entries, one per gem that can level up, from the bottom one upward; a hovered
    // button lights up and names the gem.
    // ZoneScene draws them after the quest tracker (opaque art over the HUD, as in the game),
    // and moves the tracker left of them (trackerRight) so no quest is covered or left out.
    public void drawGemLevelUps(Canvas canvas, Player player, int mouseX, int mouseY) {
        java.util.List<Item> gems = player.gemsToLevelUp();
        for (int i = 0; i < gems.size(); i++) {
            Item gem = gems.get(i);
            Rectangle entry = gemEntryBox(i);
            canvas.drawImage(gemEntryBackground, entry.x, entry.y);
            BufferedImage picture = gemPictures.get(gem.getBase().getGem());
            canvas.drawImage(picture, entry.x + (entry.width - GEM_PICTURE_SIZE) / 2, entry.y + GEM_PICTURE_TOP);
            Rectangle button = gemButtonBox(i);
            // Hovered: the game's lit button (the gem's own tooltip shows beside it, ZoneScene).
            canvas.drawImage(gemButton[button.contains(mouseX, mouseY) ? 1 : 0], button.x, button.y);
        }
    }

    // The screen box of the i-th gem entry (0 is the lowest): one column, as in the game,
    // each entry right on top of the one under it.
    public Rectangle gemEntryBox(int index) {
        int width = gemEntryBackground.getWidth();
        int height = gemEntryBackground.getHeight();
        int bottom = GEM_ENTRY_BOTTOM - index * (height + GEM_ENTRY_GAP);
        int centreX = gemEntryRight - (Config.GAME_WIDTH - GEM_ENTRY_CENTRE_X);
        return new Rectangle(centreX - width / 2, bottom - height, width, height);
    }

    // The quest tracker's right edge: at the minimap's edge, or left of the gem entries while
    // any shows (the two share the right of the screen).
    public int trackerRight(Player player) {
        if (player.gemsToLevelUp().isEmpty()) {
            return Config.GAME_WIDTH - Minimap.MARGIN;
        }
        return gemEntryBox(0).x - TRACKER_BESIDE_GEM_ENTRIES;
    }

    // Where the free screen ends on the right (the inventory's left edge while it is open).
    public void setGemEntryRight(int right) {
        gemEntryRight = right;
    }

    // The screen box of the i-th gem entry's "+" button.
    public Rectangle gemButtonBox(int index) {
        Rectangle entry = gemEntryBox(index);
        int width = gemButton[0].getWidth();
        int height = gemButton[0].getHeight();
        return new Rectangle(entry.x + (entry.width - width) / 2, entry.y + entry.height - GEM_BUTTON_BOTTOM_INSET - height,
                width, height);
    }

    // The entry whose "+" button is under the point, or null.
    public Rectangle gemEntryUnderButton(Player player, int x, int y) {
        int count = player.gemsToLevelUp().size();
        for (int i = 0; i < count; i++) {
            if (gemButtonBox(i).contains(x, y)) {
                return gemEntryBox(i);
            }
        }
        return null;
    }

    // The gem whose "+" button is under the point, or null.
    public Item gemButtonAt(Player player, int x, int y) {
        java.util.List<Item> gems = player.gemsToLevelUp();
        for (int i = 0; i < gems.size(); i++) {
            if (gemButtonBox(i).contains(x, y)) {
                return gems.get(i);
            }
        }
        return null;
    }

    // The flask slot (FLASK_1 to FLASK_5) whose arch is under the point, or null.
    public EquipmentSlot flaskSlotAt(int x, int y) {
        int top = frameTop + (int) Math.round(FLASK_TOP * SCALE);
        int bottom = frameTop + (int) Math.round(FLASK_BOTTOM * SCALE);
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            int centreX = (int) Math.round(FLASK_CENTRE_X[i] * SCALE);
            if (Math.abs(x - centreX) <= FLASK_GLOW_WIDTH / 2 && y >= top && y <= bottom) {
                return FLASK_SLOTS[i];
            }
        }
        return null;
    }

    // The top of the flask arches on the screen: a flask's tooltip sits above it.
    public int flaskArchTop() {
        return frameTop + (int) Math.round(FLASK_TOP * SCALE);
    }

    // The middle of a flask slot's arch on the screen (to point the mouse at it).
    public Point flaskSlotCentre(EquipmentSlot slot) {
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            if (FLASK_SLOTS[i] == slot) {
                int top = frameTop + (int) Math.round(FLASK_TOP * SCALE);
                int bottom = frameTop + (int) Math.round(FLASK_BOTTOM * SCALE);
                return new Point((int) Math.round(FLASK_CENTRE_X[i] * SCALE), (top + bottom) / 2);
            }
        }
        throw new IllegalArgumentException(slot + " is not a flask slot");
    }

    // The flasks in the five arches of the left frame: the liquid up to the flask's charges,
    // the glass bottle over it, a glow while it is working, and the key that drinks it.
    private void drawFlasks(Canvas canvas, Player player) {
        canvas.setFontSize(FLASK_KEY_SIZE);
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            int centreX = (int) Math.round(FLASK_CENTRE_X[i] * SCALE);
            int top = frameTop + (int) Math.round(FLASK_TOP * SCALE);
            int bottom = frameTop + (int) Math.round(FLASK_BOTTOM * SCALE);
            Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
            if (flask != null) {
                BufferedImage[] pictures = flaskPictures(flask.getBase());
                int x = centreX - pictures[0].getWidth() / 2;
                int y = bottom - pictures[0].getHeight();
                // The liquid fills only the body of the bottle: charges map onto that part.
                double fraction = (double) flask.getCharges() / flask.getBase().getMaxCharges();
                if (fraction > 0) {
                    int height = pictures[1].getHeight();
                    int from = (int) Math.round(height * (LIQUID_TOP + (1 - fraction) * (LIQUID_BOTTOM - LIQUID_TOP)));
                    canvas.drawImage(pictures[1], new Rectangle(0, from, pictures[1].getWidth(), height - from), x, y + from);
                }
                canvas.drawImage(pictures[0], x, y);
                if (player.isRecovering(flask)) {
                    canvas.drawRectangleOutline(centreX - FLASK_GLOW_WIDTH / 2, top, FLASK_GLOW_WIDTH, bottom - top,
                            2, FLASK_GLOW);
                }
            }
            String key = String.valueOf(i + 1);
            canvas.drawString(centreX - FLASK_GLOW_WIDTH / 2 + 3, bottom - 1, key, SHADOW);
            canvas.drawString(centreX - FLASK_GLOW_WIDTH / 2 + 2, bottom - 2, key, Color.WHITE);
        }
    }

    // The skill bar in the bottom row of the right frame: each slot shows its skill's icon
    // (dimmed when there is not enough mana, grey and darkened when its gem is switched off)
    // and its key.
    private void drawSkillBar(Canvas canvas, Player player) {
        SkillBar bar = player.getSkillBar();
        int size = (int) Math.round(SKILL_SLOT_SIZE * SCALE);
        int y = frameTop + (int) Math.round(SKILL_SLOT_Y * SCALE);
        canvas.setFontSize(FLASK_KEY_SIZE);
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            int x = rightFrameX + (int) Math.round(SKILL_SLOT_X[slot] * SCALE);
            Skill skill = bar.skillIn(slot, player.getSkills());
            sweepDrawn[slot] = 0;
            if (skill != null) {
                BufferedImage icon = skillIcons.computeIfAbsent(skill.getType(), type -> ImageLoader.scaled(
                        ImageLoader.load("poe/skills/" + type.getPicture() + ".png"), size - 6, size - 6));
                if (!player.isGemEnabled(skill.getGem())) {
                    canvas.drawImage(greyIcons.computeIfAbsent(skill.getType(), type -> grey(icon)), x + 3, y + 3);
                    canvas.drawRectangle(x + 3, y + 3, size - 6, size - 6, GEM_DISABLED);
                } else {
                    canvas.drawImage(icon, x + 3, y + 3);
                    SkillStats costs = skill.computeStats(player);
                    // A skill paid with life (Lifetap) is dimmed when the life is not above its cost; an
                    // aura that is off, when the mana can't cover its reservation.
                    Item gem = skill.getGem();
                    boolean aura = skill.getType().isAura();
                    boolean dimmed = aura ? !player.isAuraOn(gem)
                            && player.getMana() < skill.getType().getManaReservation(gem.getGemLevel())
                            : costs.costsLife ? !player.canPayLife(costs) : player.getMana() < costs.shownManaCost();
                    if (dimmed) {
                        canvas.drawRectangle(x + 3, y + 3, size - 6, size - 6, NO_MANA);
                    }
                    drawCooldown(canvas, player, gem, slot, x + 3, y + 3, size - 6);
                    if (aura && player.isAuraOn(gem)) {
                        // The aura is on: its slot is lit.
                        canvas.drawRectangleOutline(x + 1, y + 1, size - 2, size - 2, 3, AURA_ON_FRAME);
                        canvas.drawRectangleOutline(x + 4, y + 4, size - 8, size - 8, 2, AURA_ON_GLOW);
                    }
                }
            }
            // As in PoE: a small cream letter inside the slot's bottom-left corner.
            canvas.setFontSize(SKILL_KEY_SIZE);
            String key = bar.getKeyName(slot);
            canvas.drawString(x + 7, y + size - 6, key, SHADOW);
            canvas.drawString(x + 6, y + size - 7, key, SKILL_KEY);
        }
    }

    // A skill on cooldown: a dark clock-style sweep over its icon, the uncovered part growing
    // clockwise from the top as the wait runs out (cover = what is left of it), and the seconds
    // left with one decimal in the middle. A skill that just became ready flashes once.
    private void drawCooldown(Canvas canvas, Player player, Item gem, int slot, int x, int y, int size) {
        double share = player.cooldownShare(gem);
        sweepDrawn[slot] = share;
        if (share > 0) {
            canvas.drawSquareSweep(x, y, size, share, COOLDOWN_SWEEP);
            String seconds = String.format(java.util.Locale.ROOT, "%.1f", player.cooldownSecondsLeft(gem));
            canvas.setFontSize(COOLDOWN_TEXT_SIZE);
            int textX = x + (size - canvas.getTextWidth(seconds)) / 2;
            int textY = y + (size + canvas.getTextAscent()) / 2 - 2;
            canvas.drawString(textX + 1, textY + 1, seconds, SHADOW);
            canvas.drawString(textX, textY, seconds, COOLDOWN_TEXT);
        }
        int flash = player.readyFlashLeft(gem);
        if (flash > 0) {
            int alpha = READY_FLASH_ALPHA * flash / Player.READY_FLASH_UPDATES;
            canvas.drawRectangle(x, y, size, size, new Color(255, 250, 230, alpha));
        }
    }

    // The sweep's cover last drawn on a slot (0: none), for the capture scenarios.
    public double sweepDrawnOn(int slot) {
        return sweepDrawn[slot];
    }

    // A grey copy of an icon (its brightness kept, its colour taken out; see-through stays).
    private static BufferedImage grey(BufferedImage icon) {
        BufferedImage grey = new BufferedImage(icon.getWidth(), icon.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < icon.getHeight(); py++) {
            for (int px = 0; px < icon.getWidth(); px++) {
                int argb = icon.getRGB(px, py);
                int light = (int) Math.round(0.299 * (argb >> 16 & 0xff) + 0.587 * (argb >> 8 & 0xff)
                        + 0.114 * (argb & 0xff));
                grey.setRGB(px, py, (argb & 0xff000000) | light << 16 | light << 8 | light);
            }
        }
        return grey;
    }

    // The skill bar slot under a screen point, or -1.
    public int skillSlotAt(int x, int y) {
        int size = (int) Math.round(SKILL_SLOT_SIZE * SCALE);
        int top = frameTop + (int) Math.round(SKILL_SLOT_Y * SCALE);
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            int left = rightFrameX + (int) Math.round(SKILL_SLOT_X[slot] * SCALE);
            if (x >= left && x < left + size && y >= top && y < top + size) {
                return slot;
            }
        }
        return -1;
    }

    // The middle of a skill bar slot on the screen (to point the mouse at it).
    public Point skillSlotCentre(int slot) {
        int size = (int) Math.round(SKILL_SLOT_SIZE * SCALE);
        return new Point(rightFrameX + (int) Math.round(SKILL_SLOT_X[slot] * SCALE) + size / 2,
                frameTop + (int) Math.round(SKILL_SLOT_Y * SCALE) + size / 2);
    }

    // An empty skill slot as the HUD shows it (cut from the right frame picture), at a size
    // in screen pixels: the key binding screen draws its rows' slots with it.
    public static BufferedImage skillSlotPicture(int size) {
        BufferedImage frame = ImageLoader.load(ART + "MainRight.png");
        BufferedImage slot = frame.getSubimage(SKILL_SLOT_X[1], SKILL_SLOT_Y, SKILL_SLOT_SIZE, SKILL_SLOT_SIZE);
        return ImageLoader.scaled(slot, size, size);
    }

    // The glass bottle and the liquid of a flask (the game draws one over the other), scaled to fit the arches.
    private BufferedImage[] flaskPictures(ItemBase base) {
        return flaskPictures.computeIfAbsent(base, b -> {
            BufferedImage empty = ImageLoader.load("poe/items/" + b.getPicture() + "_empty.png");
            BufferedImage full = ImageLoader.load("poe/items/" + b.getPicture() + "_liquid.png");
            int height = (int) Math.round((FLASK_BOTTOM - FLASK_TOP) * SCALE);
            int width = (int) Math.round(full.getWidth() * (double) height / full.getHeight());
            return new BufferedImage[]{ImageLoader.scaled(empty, width, height), ImageLoader.scaled(full, width, height)};
        });
    }

    // An empty globe, the liquid up to the current level, the reserved band at the top (mana with an
    // aura on: its height is the reserved share of the maximum, whatever the current mana), then the
    // glass highlight. The number is the current over the unreserved maximum, as the game writes it.
    private void drawGlobe(Canvas canvas, int x, int y, BufferedImage[] layers, double value, int maximum,
                           int reserved) {
        canvas.drawImage(layers[0], x, y);
        double fraction = maximum == 0 ? 0 : Math.max(0, Math.min(1, value / maximum));
        int height = (int) Math.round(globeSize * fraction);
        if (height > 0) {
            canvas.drawImage(layers[1], new Rectangle(0, globeSize - height, globeSize, height),
                    x, y + globeSize - height);
        }
        if (layers == mana) {
            lastReservedHeight = reservedHeight(reserved, maximum);
            drawReservedBand(canvas, x, y, lastReservedHeight);
        }
        canvas.drawImage(layers[2], x, y);
        canvas.setFontSize(TEXT_SIZE);
        String text = (int) Math.ceil(value) + " / " + Math.max(0, maximum - reserved);
        drawText(canvas, x + (globeSize - canvas.getTextWidth(text)) / 2, y - 14, text, Color.WHITE);
    }

    // The reserved band's height in px: the share reserved / maximum of the globe's height.
    private int reservedHeight(int reserved, int maximum) {
        return maximum <= 0 || reserved <= 0 ? 0 : (int) Math.round(globeSize * Math.min(1.0, (double) reserved / maximum));
    }

    // The grey globe's top rows down to the band's height, and the trim line along its lower edge,
    // cut to the globe's width at that height (the trim is a straight line; the globe is round).
    private void drawReservedBand(Canvas canvas, int x, int y, int height) {
        if (height <= 0) {
            return;
        }
        int rows = Math.min(height, reservedGlobe.getHeight());
        canvas.drawImage(reservedGlobe, new Rectangle(0, 0, Math.min(globeSize, reservedGlobe.getWidth()), rows), x, y);
        double radius = globeSize / 2.0;
        double fromCentre = Math.abs(radius - height);
        int half = (int) Math.floor(Math.sqrt(Math.max(0, radius * radius - fromCentre * fromCentre)));
        int width = Math.min(reservedTrim.getWidth(), 2 * half);
        if (width > 0 && height < globeSize) {
            int from = (reservedTrim.getWidth() - width) / 2;
            canvas.drawImage(reservedTrim, new Rectangle(from, 0, width, reservedTrim.getHeight()),
                    x + globeSize / 2 - width / 2, y + height - reservedTrim.getHeight() / 2);
        }
    }

    // The reserved band's height last drawn, and the mana globe's box on the screen (capture scenarios).
    public int getLastReservedHeight() {
        return lastReservedHeight;
    }

    public Rectangle manaGlobeBox() {
        int globeTop = frameTop + (int) Math.round(GLOBE_CENTRE_Y * SCALE) - globeSize / 2;
        return new Rectangle(rightFrameX + (int) Math.round(MANA_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                globeSize, globeSize);
    }

    private BufferedImage[] globe(String name) {
        return new BufferedImage[]{load(name + "Background", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Content", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Foreground", GLOBE_PICTURE_SIZE / 314.0)};
    }

    // Loads a UI picture at 1080p size; extra: further scaling of this picture.
    private static BufferedImage load(String name, double extra) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE * extra),
                (int) Math.round(image.getHeight() * SCALE * extra));
    }

    private void drawText(Canvas canvas, int x, int y, String text, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
