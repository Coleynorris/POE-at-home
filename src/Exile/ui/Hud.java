package Exile.ui;

import Exile.combat.Buff;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillCooldowns;
import Exile.combat.SkillStats;
import Exile.combat.Totem;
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
    // The two bottom frames (and the globes, flasks, skill slots and XP bar drawn with them) are
    // larger in the game: measured on the real HUD (C:\Projects\poe-extract\HUD screenshot.png
    // scaled to 1080p, and YouTube Sg2dehWquGg at 2:50, native 1080p), the flask arches are
    // 46.4 px apart where the picture has 68.5, and the skill slots 56.9 px where it has 83.3:
    // 0.677 of the picture (spec 080; it was SCALE, 0.625, 8 % smaller).
    private static final double FRAME_SCALE = 0.677;
    // The left frame starts 40 px left of the screen (its statue is cut by the edge, as in the
    // game) and the right frame ends 46 px past the right edge (the same measures).
    private static final int LEFT_FRAME_X = -40;
    private static final int RIGHT_FRAME_PAST_EDGE = 46;
    // The game's key digits and letters (Fontin, a white serif; GameFont): digits 8 px high under
    // the flask's left side (x 312 for the arch at 328, baseline 1066), letters 10 px high in the
    // skill slot's bottom-left corner (x 1420 for the slot at 1410, baseline 3 px over its bottom).
    private static final int FLASK_DIGIT_SIZE = 13;
    private static final int FLASK_DIGIT_LEFT_OF_CENTRE = 16;
    private static final int FLASK_DIGIT_ABOVE_BOTTOM = 6;
    private static final Color KEY_TEXT = new Color(240, 236, 226);
    private static final Color KEY_SHADOW = new Color(0, 0, 0, 200);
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
    // Skill hotkey letters (Q W E R T): the game's white serif, 10 px capitals (see KEY_TEXT).
    private static final int SKILL_KEY_SIZE = 15;
    private static final int SKILL_KEY_LEFT = 9;
    private static final int SKILL_KEY_ABOVE_BOTTOM = 4;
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
    // An arch's inside at FRAME_SCALE (61 picture px).
    private static final int FLASK_GLOW_WIDTH = 41;
    private static final Color FLASK_GLOW = new Color(255, 230, 150, 200);
    private final java.util.EnumMap<ItemBase, BufferedImage[]> flaskPictures = new java.util.EnumMap<>(ItemBase.class);

    private final BufferedImage leftFrame = loadAt("MainLeft", FRAME_SCALE);
    private final BufferedImage rightFrame = loadAt("MainRight", FRAME_SCALE);
    private final int globeSize = (int) Math.round(GLOBE_PICTURE_SIZE * FRAME_SCALE);
    private final BufferedImage[] life = globe("OrbLife");
    private final BufferedImage[] mana = globe("OrbMana");
    // The reserved part of the mana globe (auras): the game's grey globe (OrbReserved) shown over the
    // top share reserved / maximum, with its edge line (OrbReservedTrim) where the band ends.
    private final BufferedImage reservedGlobe = loadAt("OrbReserved", FRAME_SCALE * GLOBE_PICTURE_SIZE / 314.0);
    private final BufferedImage reservedTrim = loadAt("OrbReservedTrim", FRAME_SCALE * GLOBE_PICTURE_SIZE / 314.0);
    // True while a panel lies where the mana number goes (the inventory's bag): the number is left out.
    private boolean manaTextCovered;

    public void setManaTextCovered(boolean covered) {
        manaTextCovered = covered;
    }

    // The life and mana numbers over the globes: the game's "Life: 69/78" in its white serif
    // (shown always with the game's option on; YouTube _by-r2rX5WY at 6:30), 8 px over the globe.
    private static final int GLOBE_TEXT_SIZE = TEXT_SIZE;
    private static final int GLOBE_TEXT_ABOVE = 14;
    private static final Color GLOBE_TEXT = new Color(235, 230, 220);
    // The height in px of the reserved band last drawn (capture scenarios).
    private int lastReservedHeight;
    // An aura switched on lights its skill bar slot: a warm frame around the icon (the project's look,
    // close to the game's lit slot; no atlas piece was found for it).
    private static final Color AURA_ON_FRAME = new Color(255, 214, 120, 235);
    private static final Color AURA_ON_GLOW = new Color(255, 236, 190, 110);
    private final int frameTop = Config.GAME_HEIGHT - leftFrame.getHeight();
    private final int rightFrameX = Config.GAME_WIDTH + RIGHT_FRAME_PAST_EDGE - rightFrame.getWidth();

    // Experience bar between the two frames: the game's bar pictures, tiled and stretched, at the
    // frames' scale. The real bar shows from x 552 to 1370 with 19 beads, one every 5 % (20 parts;
    // HUD screenshot.png and YouTube Sg2dehWquGg at 0:56): where the left frame's picture ends at
    // its x 874 and the right frame's begins at its x 44.
    private static final int XP_MARKERS = 20;
    private static final int XP_LEFT_IN_FRAME = 874;
    private static final int XP_RIGHT_IN_FRAME = 44;
    private static final Color XP_TEXT = new Color(230, 220, 190);
    private final BufferedImage xpBackground = loadAt("ExperienceBarBackground", FRAME_SCALE);
    private final BufferedImage xpFill = loadAt("ExperienceBarFill", FRAME_SCALE);
    private final BufferedImage xpMarker = loadAt("ExperienceBarMarker", FRAME_SCALE);
    private final int xpLeft = LEFT_FRAME_X + (int) Math.round(XP_LEFT_IN_FRAME * FRAME_SCALE);
    private final int xpRight = rightFrameX + (int) Math.round(XP_RIGHT_IN_FRAME * FRAME_SCALE);
    private final int xpTop = Config.GAME_HEIGHT - xpBackground.getHeight();
    // The square slot left of the flasks (picture pixels): the "passive points to spend"
    // button shows there, as in the game.
    private static final int POINTS_SLOT_X = 447;
    private static final int POINTS_SLOT_Y = 214;
    private static final int POINTS_SLOT_WIDTH = 68;
    private final BufferedImage[] pointsButton = gemLevelupButton((int) Math.round(POINTS_SLOT_WIDTH * FRAME_SCALE));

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
    // it. Start corner measured on a real 1080p frame (YouTube Sg2dehWquGg at 2:50: the frame's
    // corner at x 12, y 7); the gap between two icons is an estimate (no frame shows two).
    private static final int BUFF_LEFT = 12;
    private static final int BUFF_TOP = 7;
    private static final int BUFF_GAP = 6;
    // The number plate keeps the game's shape (BuffNumber 84x28 at 62.5% = 53x18), centred
    // under the frame with its top 1 px over the frame's bottom edge, so the frame's corner
    // wings still show. The seconds are the game's small white text (9 px digits, the same frame).
    private static final int BUFF_NUMBER_OVERLAP = 1;
    private static final int BUFF_TEXT_SIZE = 15;
    // Where the digits' baseline sits under the plate's top: centred on the 18 px plate.
    private static final int BUFF_NUMBER_BASELINE = 14;
    private static final Color BUFF_BACK = new Color(0, 0, 0, 200);
    // The bleed mark over a bleeding monster's life bar.
    private static final Color BLEED_DARK = new Color(70, 0, 0);
    private static final Color BLEED_RED = new Color(165, 10, 10);
    private static final Color TAUNT_EDGE = new Color(40, 0, 0);
    private static final Color TAUNT_RED = new Color(230, 40, 30);
    private static final Color BLEED_SHINE = new Color(255, 120, 120, 200);
    // The Hallowing Flame icon beside a monster's small bar (px), scaled once from the game's 64 px icon.
    private static final int HALLOWING_FLAME_ICON = 30;
    private final BufferedImage hallowingFlameIcon = ImageLoader.scaled(
            ImageLoader.load(Monster.HALLOWING_FLAME_PICTURE), HALLOWING_FLAME_ICON, HALLOWING_FLAME_ICON);
    private final BufferedImage buffFrame = load("Buff", 1);
    private final BufferedImage debuffFrame = load("Debuff", 1);
    private final BufferedImage buffNumber = load("BuffNumber", 1);
    // The frame's see-through middle, where the effect's picture goes (measured on the frame).
    private final int buffInset = measureInset(buffFrame);

    // The level-up lines' first baseline, and the room under a quest banner when one shows.
    private static final int LEVEL_UP_Y = 260;
    private static final int LEVEL_UP_UNDER_BANNER = 44;
    private int levelUpBelow;

    // The quest tracker (C07), laid out as the game's (spec 080, measured on HUD screenshot.png
    // scaled to 1080p and on YouTube Sg2dehWquGg at 2:50, native 1080p): a dark plate right under
    // the minimap reaching the screen's right edge, the quest's name in gold small capitals
    // (capitals 12.5 px high), under it each objective after the game's bullet in white (capitals
    // 11.6 px), one every 20 px, the "!" button at the plate's top right. The name's baseline is
    // 27 px under the plate's top, its left 13 px in from the plate's left; the objective text
    // starts 25 px right of the name with the bullet in between; the plate ends 13 px under the
    // last baseline and 63 px right of the widest line. No quest goes below y 760 (spec 025).
    public static final int TRACKER_NAME_SIZE = 19;
    // The objective's size: the serif stand-in is narrower than Fontin, so the size is set by the
    // line's width, "Enter town for your reward" 212 px in the game (x 1645-1857), 210 px at 19.
    public static final int TRACKER_MESSAGE_SIZE = 19;
    public static final int TRACKER_LOWEST = 760;
    private static final int TRACKER_NAME_BASELINE = 27;
    private static final int TRACKER_MESSAGE_LINE = 20;
    private static final int TRACKER_BOTTOM_PAD = 13;
    private static final int TRACKER_TEXT_LEFT = 13;
    private static final int TRACKER_MESSAGE_INDENT = 25;
    private static final int TRACKER_BULLET_INDENT = 2;
    private static final int TRACKER_RIGHT_PAD = 63;
    // Objectives wrap to this width (the game's longest Act 1 objectives fit on one line).
    private static final int TRACKER_TEXT_WIDTH = 300;
    // Between two quests: the next name's baseline this far under the last objective's.
    private static final int TRACKER_QUEST_GAP = 28;
    // The "!" button's middle: this far left of the plate's right edge, and under its top.
    private static final int TRACKER_BUTTON_FROM_RIGHT = 22;
    private static final int TRACKER_BUTTON_FROM_TOP = 23;
    private static final Color TRACKER_SHADOW = new Color(0, 0, 0, 200);
    // The plate: the game's quest list backing (WorldPanelQuestListBackground, 946 x 131; the
    // tracker's own backing is not in the atlas index) cut to its body and right ornament at the
    // plate's height, its left side fading in over this many px, as the real plate does.
    public static final String TRACKER_PLATE_PIECE = "WorldPanelQuestListBackground";
    public static final String TRACKER_BUTTON_PIECE = "QuestTrackerButtonNormal";
    public static final String TRACKER_BULLET_PIECE = "BulletPoint";
    private static final int PLATE_BODY_FROM = 70;
    private static final int PLATE_ORNAMENT_FROM = 886;
    private static final int TRACKER_PLATE_FADE = 40;
    // The game's tracker backing lets the ground read through (HUD screenshot.png and YouTube
    // Sg2dehWquGg at 2:50: the sand and the minimap's edge show under it); the world panel's
    // piece is opaque, so the plate is drawn at this share of its alpha (set by eye on those).
    private static final double TRACKER_PLATE_OPACITY = 0.6;
    private final BufferedImage trackerPlatePiece = ImageLoader.load(ART + TRACKER_PLATE_PIECE + ".png");
    private final BufferedImage trackerButton = load(TRACKER_BUTTON_PIECE, 1);
    private final BufferedImage trackerBullet = load(TRACKER_BULLET_PIECE, 1);
    private final java.util.Map<Long, BufferedImage> trackerPlates = new java.util.HashMap<>();
    // The glow is a faint halo behind the start of the name, not a dot beside it: the piece at
    // 125 % (61 x 61), its rim softened by a blur, at most this opaque, fading to nothing over
    // the flash.
    public static final double TRACKER_GLOW_ALPHA = 0.2;
    public static final double TRACKER_GLOW_SCALE = 1.25;
    private static final int TRACKER_GLOW_BLUR = 8;
    // The halo's centre: this far right of the name's first letter.
    private static final int TRACKER_GLOW_INTO_NAME = 14;
    // Gold names and near-white objectives, read off the same frames.
    private static final Color TRACKER_NAME = new Color(228, 180, 112);
    private static final Color TRACKER_MESSAGE = new Color(236, 234, 228);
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
        int x = BUFF_LEFT;
        for (Buff buff : buffs) {
            drawBuffIcon(canvas, buff, x, BUFF_TOP);
            x += buffFrame.getWidth() + BUFF_GAP;
        }
        lastBuffDrawNanos = System.nanoTime() - start;
        return x - BUFF_GAP;
    }

    // How long the last drawBuffs with icons took (capture scenarios check the first one).
    public double getLastBuffDrawMillis() {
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
            GameFont.draw(canvas, x + frameWidth - buffInset - GameFont.width(canvas, stacks, BUFF_TEXT_SIZE, true) - 2,
                    y + buffInset + BUFF_TEXT_SIZE, stacks, BUFF_TEXT_SIZE, true, Color.WHITE, KEY_SHADOW);
        }
        // A lasting buff (an aura) has no time left to show: no number plate.
        if (buff.isLasting()) {
            return;
        }
        canvas.drawImage(buffNumber, x + (frameWidth - buffNumber.getWidth()) / 2, numberTop);
        String seconds = String.valueOf(buff.getSecondsShown(Player.getUpdatesPerSecond()));
        GameFont.draw(canvas, x + (frameWidth - GameFont.width(canvas, seconds, BUFF_TEXT_SIZE, true)) / 2,
                numberTop + BUFF_NUMBER_BASELINE, seconds, BUFF_TEXT_SIZE, true, Color.WHITE, KEY_SHADOW);
    }

    // The seconds' text size and the number plate's box under the i-th icon (capture scenarios).
    public int buffTextSize() {
        return BUFF_TEXT_SIZE;
    }

    public Rectangle buffNumberBox(int index) {
        Rectangle frame = buffFrameBox(index);
        return new Rectangle(frame.x + (frame.width - buffNumber.getWidth()) / 2,
                frame.y + frame.height - BUFF_NUMBER_OVERLAP, buffNumber.getWidth(), buffNumber.getHeight());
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

    // A monster carrying Hallowing Flame (Hallow Support): the game's icon of the debuff (T:buffvisuals r2344
    // hallowing_flame_debuff_visual, Art/2DArt/BuffIcons/HallowingFlameDebuff.dds), small, just right of its small
    // life bar. World pixels.
    public void drawHallowingFlameMark(Canvas canvas, Monster monster) {
        Rectangle box = hallowingFlameMarkBox(monster);
        canvas.drawImage(hallowingFlameIcon, box.x, box.y);
    }

    // Where that icon is, in world pixels (right of the small bar frame, centred on it).
    public Rectangle hallowingFlameMarkBox(Monster monster) {
        Rectangle bar = miniLifeBarBox(monster);
        return new Rectangle(bar.x + bar.width + 4, bar.y + bar.height / 2 - HALLOWING_FLAME_ICON / 2,
                HALLOWING_FLAME_ICON, HALLOWING_FLAME_ICON);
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
            // No monster has the item rarity Unique (Rarity); a unique boss's plate is its rare one.
            case RARE, UNIQUE -> "Rare";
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
        Rectangle lifeBox = lifeGlobeBox();
        Rectangle manaBox = manaGlobeBox();
        drawGlobe(canvas, lifeBox.x, lifeBox.y, life, "Life", player.getLife(), player.getMaximumLife(), 0);
        drawGlobe(canvas, manaBox.x, manaBox.y, mana, "Mana", player.getMana(), player.getMaximumMana(),
                player.getReservedMana());
        canvas.drawImage(leftFrame, LEFT_FRAME_X, frameTop);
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

    // The bar's background runs on under the frames' ends (they are drawn over it), so no gap
    // shows where they meet; the fill and the beads use the part between them.
    private void drawExperienceBar(Canvas canvas, Player player) {
        int under = 20;
        for (int x = xpLeft - under; x < xpRight + under; x += xpBackground.getWidth()) {
            int width = Math.min(xpBackground.getWidth(), xpRight + under - x);
            canvas.drawImage(xpBackground, new Rectangle(0, 0, width, xpBackground.getHeight()), x, xpTop);
        }
        int inside = xpRight - xpLeft;
        int filled = (int) Math.round(inside * player.getLevelProgress());
        if (filled > 0) {
            canvas.drawImage(xpFill, xpLeft, xpTop + 1, filled, xpBackground.getHeight() - 2);
        }
        for (int i = 1; i < XP_MARKERS; i++) {
            canvas.drawImage(xpMarker, xpLeft + inside * i / XP_MARKERS - xpMarker.getWidth() / 2, xpTop);
        }
    }

    // The experience bar's box between the frames, and the share filled (capture scenarios).
    public Rectangle experienceBarBox() {
        return new Rectangle(xpLeft, xpTop, xpRight - xpLeft, xpBackground.getHeight());
    }

    public int experienceBarMarkers() {
        return XP_MARKERS;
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

    // The quest tracker (QuestTracker) right under the minimap, as in the game (see
    // TRACKER_NAME_SIZE): per quest its name in gold small capitals and its objective after the
    // game's bullet, wrapped to TRACKER_TEXT_WIDTH, all on one plate that ends at the right
    // edge given, with the game's "!" button at its top right. A quest just updated has the
    // game's glow (QuestTrackerGlow, softened) as a faint halo behind the name's first letters,
    // fading out over its flash. Quests that would reach below TRACKER_LOWEST (the flasks and
    // the chat are under it) are left out. Returns the plate's box (null if nothing).
    public Rectangle drawQuestTracker(Canvas canvas, QuestTracker tracker, int top) {
        return drawQuestTracker(canvas, tracker, top, Config.GAME_WIDTH);
    }

    // The same with the plate ending on another edge (left of the gem entries).
    public Rectangle drawQuestTracker(Canvas canvas, QuestTracker tracker, int top, int right) {
        lastTrackerBox = null;
        trackerEntries.clear();
        trackerLinesDrawn = 0;
        if (!tracker.isVisible() || tracker.getLines().isEmpty()) {
            return null;
        }
        // First what fits and how wide it is, so the plate goes under the text.
        java.util.List<QuestTracker.Line> shown = new java.util.ArrayList<>();
        java.util.List<java.util.List<String>> wrapped = new java.util.ArrayList<>();
        int widest = 0;
        int lastBaseline = top + TRACKER_NAME_BASELINE;
        int baseline = lastBaseline;
        for (QuestTracker.Line line : tracker.getLines()) {
            java.util.List<String> lines = wrapTracker(canvas, line.message());
            int last = baseline + lines.size() * TRACKER_MESSAGE_LINE;
            if (last + TRACKER_BOTTOM_PAD > TRACKER_LOWEST) {
                break;
            }
            shown.add(line);
            wrapped.add(lines);
            widest = Math.max(widest, GameFont.smallCapsWidth(canvas, line.name(), TRACKER_NAME_SIZE));
            for (String text : lines) {
                widest = Math.max(widest, TRACKER_MESSAGE_INDENT
                        + GameFont.width(canvas, text, TRACKER_MESSAGE_SIZE, false));
            }
            lastBaseline = last;
            baseline = last + TRACKER_QUEST_GAP;
        }
        if (shown.isEmpty()) {
            return null;
        }
        int left = right - TRACKER_RIGHT_PAD - widest - TRACKER_TEXT_LEFT;
        int plateHeight = lastBaseline + TRACKER_BOTTOM_PAD - top;
        canvas.drawImage(trackerPlate(right - left, plateHeight), left, top);
        canvas.drawImage(trackerButton, right - TRACKER_BUTTON_FROM_RIGHT - trackerButton.getWidth() / 2,
                top + TRACKER_BUTTON_FROM_TOP - trackerButton.getHeight() / 2);
        int textLeft = left + TRACKER_TEXT_LEFT;
        int boxTop = top;
        baseline = top + TRACKER_NAME_BASELINE;
        for (int i = 0; i < shown.size(); i++) {
            QuestTracker.Line line = shown.get(i);
            int nameTop = baseline - TRACKER_NAME_SIZE;
            double flash = tracker.flashLeft(line.questId());
            if (flash > 0) {
                // A soft patch behind the name's first letters (drawn before the text).
                canvas.setOpacity((float) (TRACKER_GLOW_ALPHA * flash / QuestTracker.FLASH_SECONDS));
                int glowY = baseline - TRACKER_NAME_SIZE / 2 - trackerGlow.getHeight() / 2;
                canvas.drawImage(trackerGlow, textLeft + TRACKER_GLOW_INTO_NAME - trackerGlow.getWidth() / 2, glowY);
                canvas.resetOpacity();
                boxTop = Math.min(boxTop, glowY);
            }
            GameFont.drawSmallCaps(canvas, textLeft, baseline, line.name(), TRACKER_NAME_SIZE, TRACKER_NAME,
                    TRACKER_SHADOW);
            int entryRight = textLeft + GameFont.smallCapsWidth(canvas, line.name(), TRACKER_NAME_SIZE);
            java.util.List<String> lines = wrapped.get(i);
            for (int row = 0; row < lines.size(); row++) {
                baseline += TRACKER_MESSAGE_LINE;
                if (row == 0) {
                    // The game's bullet before the objective, its middle on the letters' middle.
                    canvas.drawImage(trackerBullet, textLeft + TRACKER_BULLET_INDENT,
                            baseline - TRACKER_MESSAGE_SIZE / 3 - trackerBullet.getHeight() / 2);
                }
                GameFont.draw(canvas, textLeft + TRACKER_MESSAGE_INDENT, baseline, lines.get(row), TRACKER_MESSAGE_SIZE,
                        false, TRACKER_MESSAGE, TRACKER_SHADOW);
                entryRight = Math.max(entryRight, textLeft + TRACKER_MESSAGE_INDENT
                        + GameFont.width(canvas, lines.get(row), TRACKER_MESSAGE_SIZE, false));
            }
            trackerEntries.add(new Rectangle(textLeft, nameTop, entryRight - textLeft, baseline + 5 - nameTop));
            trackerLinesDrawn++;
            baseline += TRACKER_QUEST_GAP;
        }
        lastTrackerBox = new Rectangle(left, boxTop, right - left, top + plateHeight - boxTop);
        return lastTrackerBox;
    }

    // An objective cut into lines no wider than TRACKER_TEXT_WIDTH in the tracker's font.
    private static java.util.List<String> wrapTracker(Canvas canvas, String text) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        // A map pin's text can hold two objectives, one per line (T:queststates MapPinsTexts).
        for (String part : text.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : part.split(" ")) {
                String tried = line.length() == 0 ? word : line + " " + word;
                if (line.length() > 0 && GameFont.width(canvas, tried, TRACKER_MESSAGE_SIZE, false) > TRACKER_TEXT_WIDTH) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(tried);
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    // The tracker's plate at a size, made once per size: the backing piece's body stretched and
    // its right ornament, both at the plate's height, the left side fading in.
    private BufferedImage trackerPlate(int width, int height) {
        long key = (long) width << 32 | height;
        BufferedImage cached = trackerPlates.get(key);
        if (cached != null) {
            return cached;
        }
        if (trackerPlates.size() > 32) {
            trackerPlates.clear();
        }
        BufferedImage piece = trackerPlatePiece;
        double scale = (double) height / piece.getHeight();
        int ornamentWidth = Math.min(width, (int) Math.round((piece.getWidth() - PLATE_ORNAMENT_FROM) * scale));
        BufferedImage plate = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = plate.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(piece, 0, 0, width - ornamentWidth, height,
                PLATE_BODY_FROM, 0, PLATE_ORNAMENT_FROM, piece.getHeight(), null);
        graphics.drawImage(piece, width - ornamentWidth, 0, width, height,
                PLATE_ORNAMENT_FROM, 0, piece.getWidth(), piece.getHeight(), null);
        graphics.dispose();
        int fade = Math.min(TRACKER_PLATE_FADE, width / 2);
        for (int x = 0; x < width; x++) {
            double share = TRACKER_PLATE_OPACITY * (x < fade ? (x + 0.5) / fade : 1);
            for (int y = 0; y < height; y++) {
                int argb = plate.getRGB(x, y);
                int alpha = (int) Math.round((argb >>> 24) * share);
                plate.setRGB(x, y, alpha << 24 | (argb & 0xFFFFFF));
            }
        }
        trackerPlates.put(key, plate);
        return plate;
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
        int centreX = leftFrameX(POINTS_SLOT_X);
        int centreY = frameY(POINTS_SLOT_Y);
        return new Rectangle(centreX - size / 2, centreY - pointsButton[0].getHeight() / 2, size, pointsButton[0].getHeight());
    }

    // Screen places of picture pixels of the bottom frames (at FRAME_SCALE).
    private static int leftFrameX(int pictureX) {
        return LEFT_FRAME_X + (int) Math.round(pictureX * FRAME_SCALE);
    }

    private int rightFrameX(int pictureX) {
        return rightFrameX + (int) Math.round(pictureX * FRAME_SCALE);
    }

    private int frameY(int pictureY) {
        return frameTop + (int) Math.round(pictureY * FRAME_SCALE);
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

    // The quest tracker plate's right edge: the screen's edge, as in the game, or left of the gem
    // entries while any shows (the two share the right of the screen).
    public int trackerRight(Player player) {
        if (player.gemsToLevelUp().isEmpty()) {
            return Config.GAME_WIDTH;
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
        int top = frameY(FLASK_TOP);
        int bottom = frameY(FLASK_BOTTOM);
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            int centreX = leftFrameX(FLASK_CENTRE_X[i]);
            if (Math.abs(x - centreX) <= FLASK_GLOW_WIDTH / 2 && y >= top && y <= bottom) {
                return FLASK_SLOTS[i];
            }
        }
        return null;
    }

    // The top of the flask arches on the screen: a flask's tooltip sits above it.
    public int flaskArchTop() {
        return frameY(FLASK_TOP);
    }

    // The middle of a flask slot's arch on the screen (to point the mouse at it).
    public Point flaskSlotCentre(EquipmentSlot slot) {
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            if (FLASK_SLOTS[i] == slot) {
                return new Point(leftFrameX(FLASK_CENTRE_X[i]), (frameY(FLASK_TOP) + frameY(FLASK_BOTTOM)) / 2);
            }
        }
        throw new IllegalArgumentException(slot + " is not a flask slot");
    }

    // A flask slot's arch on the screen (capture scenarios), and where its key digit is drawn.
    public Rectangle flaskSlotBox(int index) {
        int top = frameY(FLASK_TOP);
        return new Rectangle(leftFrameX(FLASK_CENTRE_X[index]) - FLASK_GLOW_WIDTH / 2, top, FLASK_GLOW_WIDTH,
                frameY(FLASK_BOTTOM) - top);
    }

    public Point flaskDigitPlace(int index) {
        return new Point(leftFrameX(FLASK_CENTRE_X[index]) - FLASK_DIGIT_LEFT_OF_CENTRE,
                frameY(FLASK_BOTTOM) - FLASK_DIGIT_ABOVE_BOTTOM);
    }

    public int flaskDigitSize() {
        return FLASK_DIGIT_SIZE;
    }

    // The flasks in the five arches of the left frame: the liquid up to the flask's charges,
    // the glass bottle over it, a glow while it is working, and the key that drinks it.
    private void drawFlasks(Canvas canvas, Player player) {
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            int centreX = leftFrameX(FLASK_CENTRE_X[i]);
            int top = frameY(FLASK_TOP);
            int bottom = frameY(FLASK_BOTTOM);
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
            // The key under the flask's left side, as in the game (FLASK_DIGIT_SIZE).
            Point digit = flaskDigitPlace(i);
            GameFont.draw(canvas, digit.x, digit.y, String.valueOf(i + 1), FLASK_DIGIT_SIZE, true, KEY_TEXT, KEY_SHADOW);
        }
    }

    // The skill bar in the bottom row of the right frame: each slot shows its skill's icon
    // (dimmed when there is not enough mana, grey and darkened when its gem is switched off)
    // and its key.
    private void drawSkillBar(Canvas canvas, Player player) {
        SkillBar bar = player.getSkillBar();
        int size = (int) Math.round(SKILL_SLOT_SIZE * FRAME_SCALE);
        int y = frameY(SKILL_SLOT_Y);
        canvas.setFontSize(FLASK_KEY_SIZE);
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            int x = rightFrameX(SKILL_SLOT_X[slot]);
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
            // As in PoE: a small white serif letter inside the slot's bottom-left corner.
            GameFont.draw(canvas, x + SKILL_KEY_LEFT, y + size - SKILL_KEY_ABOVE_BOTTOM, bar.getKeyName(slot),
                    SKILL_KEY_SIZE, true, KEY_TEXT, KEY_SHADOW);
        }
    }

    // A skill slot's box on the screen, and its key letter's size (capture scenarios).
    public Rectangle skillSlotBox(int slot) {
        int size = (int) Math.round(SKILL_SLOT_SIZE * FRAME_SCALE);
        return new Rectangle(rightFrameX(SKILL_SLOT_X[slot]), frameY(SKILL_SLOT_Y), size, size);
    }

    public Point skillKeyPlace(int slot) {
        Rectangle box = skillSlotBox(slot);
        return new Point(box.x + SKILL_KEY_LEFT, box.y + box.height - SKILL_KEY_ABOVE_BOTTOM);
    }

    public int skillKeySize() {
        return SKILL_KEY_SIZE;
    }

    public Color keyTextColour() {
        return KEY_TEXT;
    }

    // The bottom frames' boxes on the screen (capture scenarios).
    public Rectangle leftFrameBox() {
        return new Rectangle(LEFT_FRAME_X, frameTop, leftFrame.getWidth(), leftFrame.getHeight());
    }

    public Rectangle rightFrameBox() {
        return new Rectangle(rightFrameX, frameTop, rightFrame.getWidth(), rightFrame.getHeight());
    }

    // A skill on cooldown: a dark clock-style sweep over its icon, the uncovered part growing
    // clockwise from the top as the wait runs out (cover = what is left of it), and the seconds
    // left with one decimal in the middle. A skill that just became ready flashes once.
    private void drawCooldown(Canvas canvas, Player player, Item gem, int slot, int x, int y, int size) {
        SkillCooldowns cooldowns = player.getCooldowns();
        double share = cooldowns.cooldownShare(gem);
        sweepDrawn[slot] = share;
        if (share > 0) {
            canvas.drawSquareSweep(x, y, size, share, COOLDOWN_SWEEP);
            String seconds = String.format(java.util.Locale.ROOT, "%.1f", cooldowns.cooldownSecondsLeft(gem));
            canvas.setFontSize(COOLDOWN_TEXT_SIZE);
            int textX = x + (size - canvas.getTextWidth(seconds)) / 2;
            int textY = y + (size + canvas.getTextAscent()) / 2 - 2;
            canvas.drawString(textX + 1, textY + 1, seconds, SHADOW);
            canvas.drawString(textX, textY, seconds, COOLDOWN_TEXT);
        }
        int flash = cooldowns.readyFlashLeft(gem);
        if (flash > 0) {
            int alpha = READY_FLASH_ALPHA * flash / SkillCooldowns.READY_FLASH_UPDATES;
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
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            if (skillSlotBox(slot).contains(x, y)) {
                return slot;
            }
        }
        return -1;
    }

    // The middle of a skill bar slot on the screen (to point the mouse at it).
    public Point skillSlotCentre(int slot) {
        Rectangle box = skillSlotBox(slot);
        return new Point(box.x + box.width / 2, box.y + box.height / 2);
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
            int height = (int) Math.round((FLASK_BOTTOM - FLASK_TOP) * FRAME_SCALE);
            int width = (int) Math.round(full.getWidth() * (double) height / full.getHeight());
            return new BufferedImage[]{ImageLoader.scaled(empty, width, height), ImageLoader.scaled(full, width, height)};
        });
    }

    // An empty globe, the liquid up to the current level, the reserved band at the top (mana with an
    // aura on: its height is the reserved share of the maximum, whatever the current mana), then the
    // glass highlight. The number is the current over the unreserved maximum, as the game writes it.
    // The number reads as the game's: "Life: 69/78", in its white serif, centred over the globe.
    private void drawGlobe(Canvas canvas, int x, int y, BufferedImage[] layers, String label, double value,
                           int maximum, int reserved) {
        canvas.drawImage(layers[0], x, y);
        double fraction = maximum == 0 ? 0 : Math.max(0, Math.min(1, value / maximum));
        int height = (int) Math.round(globeSize * fraction);
        if (height > 0) {
            canvas.drawImage(layers[1], new Rectangle(0, globeSize - height, globeSize, height),
                    x, y + globeSize - height);
            // The liquid's bright surface line (the game's OrbLifeTrim / OrbManaTrim), as in the
            // game where the liquid has a flat top with a light edge.
            if (height < globeSize) {
                drawChordTrim(canvas, layers[3], x, y, globeSize - height);
            }
        }
        if (layers == mana) {
            lastReservedHeight = reservedHeight(reserved, maximum);
            drawReservedBand(canvas, x, y, lastReservedHeight);
            lastManaLiquidTop = height > 0 ? y + globeSize - height : -1;
        } else {
            lastLifeLiquidTop = height > 0 ? y + globeSize - height : -1;
        }
        canvas.drawImage(layers[2], x, y);
        if (layers == mana && manaTextCovered) {
            return;
        }
        String text = label + ": " + (int) Math.ceil(value) + "/" + Math.max(0, maximum - reserved);
        int width = GameFont.width(canvas, text, GLOBE_TEXT_SIZE, false);
        GameFont.draw(canvas, x + (globeSize - width) / 2, y - GLOBE_TEXT_ABOVE, text, GLOBE_TEXT_SIZE, false,
                GLOBE_TEXT, KEY_SHADOW);
    }

    // The liquid's top line last drawn in the life and mana globes (-1: no liquid; capture scenarios).
    private int lastLifeLiquidTop = -1;
    private int lastManaLiquidTop = -1;

    public int getLastLifeLiquidTop() {
        return lastLifeLiquidTop;
    }

    public int getLastManaLiquidTop() {
        return lastManaLiquidTop;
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
        if (height < globeSize) {
            drawChordTrim(canvas, reservedTrim, x, y, height);
        }
    }

    // A trim line (a straight piece) across the globe at lineY under its top, cut to the globe's
    // width at that height (the globe is round).
    private void drawChordTrim(Canvas canvas, BufferedImage trim, int x, int y, int lineY) {
        double radius = globeSize / 2.0;
        double fromCentre = Math.abs(radius - lineY);
        int half = (int) Math.floor(Math.sqrt(Math.max(0, radius * radius - fromCentre * fromCentre)));
        int width = Math.min(trim.getWidth(), 2 * half);
        if (width > 0) {
            int from = (trim.getWidth() - width) / 2;
            canvas.drawImage(trim, new Rectangle(from, 0, width, trim.getHeight()),
                    x + globeSize / 2 - width / 2, y + lineY - trim.getHeight() / 2);
        }
    }

    // The reserved band's height last drawn, and the mana globe's box on the screen (capture scenarios).
    public int getLastReservedHeight() {
        return lastReservedHeight;
    }

    public Rectangle manaGlobeBox() {
        return new Rectangle(rightFrameX(MANA_CENTRE_X) - globeSize / 2, frameY(GLOBE_CENTRE_Y) - globeSize / 2,
                globeSize, globeSize);
    }

    public Rectangle lifeGlobeBox() {
        return new Rectangle(leftFrameX(LIFE_CENTRE_X) - globeSize / 2, frameY(GLOBE_CENTRE_Y) - globeSize / 2,
                globeSize, globeSize);
    }

    private BufferedImage[] globe(String name) {
        double scale = FRAME_SCALE * GLOBE_PICTURE_SIZE / 314.0;
        return new BufferedImage[]{loadAt(name + "Background", scale), loadAt(name + "Content", scale),
                loadAt(name + "Foreground", scale), loadAt(name + "Trim", scale)};
    }

    // Loads a UI picture at 1080p size; extra: further scaling of this picture.
    private static BufferedImage load(String name, double extra) {
        return loadAt(name, SCALE * extra);
    }

    // Loads a UI picture scaled to a share of its atlas size.
    private static BufferedImage loadAt(String name, double scale) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * scale),
                (int) Math.round(image.getHeight() * scale));
    }

    private void drawText(Canvas canvas, int x, int y, String text, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
