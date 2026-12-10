package Exile.world;

import Exile.combat.Buff;
import Exile.actors.Creature;
import Exile.DevMode;
import Exile.items.EquipmentSlot;
import Exile.items.GoldPrices;
import Exile.items.GroundItem;
import Exile.combat.HolyArmament;
import Exile.items.Item;
import Exile.ui.ItemTooltip;
import Exile.ui.Minimap;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.combat.Skill;
import Exile.combat.SpectralThrow;
import Exile.combat.Totem;
import Engine.Canvas;
import Engine.Config;
import Engine.DrawQueue;
import java.awt.*;
import java.util.List;

// Draws a zone: the ground, everything standing on it in depth order, the light, then the HUD, the
// labels and the lines over the world.
public final class ZoneRenderer {
    private final ZoneScene zone;

    ZoneRenderer(ZoneScene zone) {
        this.zone = zone;
    }

    static final int TEXT_SIZE = 28;
    static final int TITLE_SIZE = 40;
    static final Color TARGET = new Color(255, 230, 120, 160);
    static final Color SHADOW = new Color(0, 0, 0, 170);
    static final Color FOOTPRINT = new Color(255, 60, 60, 110);
    static final int AIR_SHADOW_WIDTH = 44;
    static final int AIR_SHADOW_HEIGHT = 18;
    static final Color AIR_SHADOW = new Color(0, 0, 0, 90);
    // A boss's life bar shows while it is alive and the player is this close.
    static final double BOSS_BAR_RANGE = 1400;
    static final int LABEL_SIZE = 22;
    static final Color LABEL_BACK = new Color(0, 0, 0, 200);
    static final int PLATE_UNDER_BOSS_BAR = 12;
    // The zone's name and monster count, then the FPS counter (ExileGame), right-aligned
    // with the minimap. In the game the quest tracker sits right under the minimap (spec 080),
    // so these lines go under the tracker (the first baseline 56 px under its plate's bottom:
    // the 40 px name's capitals then stand clear of the plate by about 27 px), or under the
    // minimap while no quest shows. A tracker so tall that the lines would reach the right
    // frame (its top less CORNER_CLEAR) puts them beside it instead, left of its plate.
    // M doesn't move them.
    static final int CORNER_UNDER = 56;
    static final int LINE_GAP = 36;
    static final int CORNER_CLEAR = 16;
    static final int CORNER_BESIDE = 16;
    // The first corner line's baseline and the lines' right edge, as last drawn.
    int cornerLineY = Minimap.bottom() + CORNER_UNDER;
    int cornerRight = Config.GAME_WIDTH - Minimap.MARGIN;
    // The key help: entries wrapped to lines no wider than HELP_WIDTH, centred between the
    // HUD's left frame (ends near x 555) and right frame (starts near x 1360), the last line's
    // baseline just above the experience bar. PoE shows no key list on screen, so only the
    // main keys show (two short lines); the whole list shows while F1 is held.
    static final int HELP_WIDTH = 760;
    static final int HELP_LINE = 34;
    static final int HELP_LAST_BASELINE = 1040;
    static final String HELP_GAP = "    ";
    static final int EXIT_LABEL_SIZE = 28;
    static final Color EXIT_LABEL_EDGE = new Color(170, 160, 140);
    // The label's corner from the cursor: right of it and above, clear of the pointer.
    static final int EXIT_LABEL_FROM_CURSOR = 22;
    static final int CLOSED_LINE_BASELINE = 380;
    static final int OPEN_LINE_BASELINE = 135;
    static final int OPEN_LINE_SIZE = 36;
    // Room between the objective banner and a hovered monster's name plate under it.
    static final int PLATE_UNDER_BANNER = 12;
    // The FPS counter while the inventory is open: left of the panel, under the help text,
    // so it doesn't read as part of the help's first line.
    static final int FPS_BESIDE_WINDOW_Y = 160;
    // Room the "FPS 60" line takes left of its right end (28 px text, with a margin).
    static final int FPS_WIDTH = 110;
    // Room the zone's name and monster line take at the right edge (their longest line,
    // "Monster level: 1    Monsters left: 99", is about 440 px at 28 px).
    static final int CORNER_INFO_WIDTH = 460;
    // The quest tracker's plate top: 8 px under the minimap (y 285 on the real HUD, spec 080).
    public static final int QUEST_TRACKER_TOP = Minimap.bottom() + 8;
    // Room between the boss bar's frame and the level-up lines (its ornament hangs under it).
    static final int LEVEL_UP_UNDER_BOSS_BAR = 30;
    static final Color NO_PORTALS_COLOUR = new Color(230, 60, 50);
    static final Color CAST_GLOW = new Color(70, 150, 255, 90);
    static final Color CAST_RING = new Color(120, 190, 255, 120);

    Rectangle lastExitPromptBox;
    List<String> lastHelpLines = List.of();
    final DrawQueue drawQueue = new DrawQueue();
    // Totems put in the draw queue on the last frame (standing and sinking; test hook).
    public int totemsDrawn;
    TownPortal hoveredPortal;

    public void draw(Canvas canvas) {
        ItemTooltip.forgetDrawn();
        if (zone.treeScreen.isOpen()) {
            // The tree covers the whole screen: no need to draw the zone under it.
            zone.treeScreen.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
            return;
        }
        zone.stageStart = System.nanoTime();
        zone.camera.apply(canvas);
        zone.terrain.draw(canvas, zone.camera);
        zone.endStage(3);
        // Objects lying on the ground first; standing ones are sorted with the characters.
        for (Decoration decoration : zone.objects.visibleTo(zone.camera)) {
            if (decoration.isFlat()) {
                decoration.draw(canvas);
            } else {
                drawQueue.add(decoration);
            }
        }
        // The exits' ramps lie on the ground like those objects (exitGround).
        for (ExitArt art : zone.exitArts) {
            art.drawGround(canvas, zone.camera.getX(), zone.camera.getY(), Config.GAME_WIDTH, Config.GAME_HEIGHT);
        }
        // Broken barrels and the waypoint's stone floor lie flat like those objects; standing
        // barrels and chests are sorted with the characters. The stash or waypoint under the
        // mouse lights up.
        Container hoveredContainer = zone.containerAt(zone.mouse.getX(), zone.mouse.getY());
        for (Container container : zone.instance.getContainers()) {
            container.setMouseOver(container == hoveredContainer);
            if (!zone.isNearScreen(container.getFootX(), container.getFootY())) {
                continue;
            }
            if (container.isFlat()) {
                container.draw(canvas);
            } else {
                drawQueue.add(container);
            }
        }
        // The exits' objects: closed while the exit can't be used (the Strand's gate until
        // Hillock dies), open after; read from the quest flags, so a return visit or a kept
        // instance shows the right one.
        for (ExitArt art : zone.exitArts) {
            art.show(zone.getExits().exitClosedReason(art.getExit()) == null);
            // The whole picture against the screen: it stands far above its ground point.
            if (art.getBounds().intersects(zone.camera.getX(), zone.camera.getY(), Config.GAME_WIDTH, Config.GAME_HEIGHT)) {
                drawQueue.add(art);
            }
        }
        // Items lie on the ground under the characters, their name labels come later on top.
        zone.groundLabels.drawGroundItemPictures(canvas);
        // Fire bursts on the ground (Molten Strike), under the characters standing in them.
        zone.effects.drawGround(canvas);
        // The Decoy Totems' ground effect (DecoyTotemArt), under the totems and the characters.
        for (List<Totem> totems : List.of(zone.player.getTotems(), zone.player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (zone.isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    totem.drawGroundEffect(canvas);
                }
            }
        }
        // The walking point's marker; none on a monster being attacked.
        if (zone.hasTarget && zone.attackTarget == null) {
            canvas.drawCircle((int) zone.targetX - 8, (int) zone.targetY - 8, 16, TARGET);
        }
        // In the air (Leap Slam), a shadow stays on the ground under the player's feet.
        if (zone.player.isInTheAir()) {
            canvas.drawArc((int) zone.player.getFeetX() - AIR_SHADOW_WIDTH / 2, (int) zone.player.getFeetY() - AIR_SHADOW_HEIGHT / 2,
                    AIR_SHADOW_WIDTH, AIR_SHADOW_HEIGHT, 0, 360, AIR_SHADOW);
        }
        for (Creature monster : zone.instance.getMonsters()) {
            if (zone.isNearScreen(monster)) {
                drawQueue.add(monster);
            }
        }
        for (Npc npc : zone.npcs) {
            drawQueue.add(npc);
        }
        // The player's totems, sorted with the characters: the standing ones and those still sinking.
        totemsDrawn = 0;
        for (List<Totem> totems : List.of(zone.player.getTotems(), zone.player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (zone.isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    drawQueue.add(totem);
                    totemsDrawn++;
                }
            }
        }
        // Holy Strike's armaments, sorted with the characters (those fading out too).
        for (int i = 0; i < zone.armaments.size(); i++) {
            HolyArmament armament = zone.armaments.get(i);
            if (zone.isNearScreen(armament.getFeetX(), armament.getFeetY())) {
                drawQueue.add(armament);
            }
        }
        // The Portal cast's blue circle at the player's feet, filling as the cast goes on.
        if (zone.getZonePortals().isCastingPortal()) {
            drawCastCircle(canvas);
        }
        // The town portals, sorted with the characters; the one under the mouse brighter.
        hoveredPortal = zone.inventoryPanel.getHeld() == null ? zone.getZonePortals().portalAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        for (TownPortal portal : zone.portals) {
            if (zone.isNearScreen(portal.getFeetX(), portal.getFeetY())) {
                portal.setHovered(portal == hoveredPortal);
                drawQueue.add(portal);
            }
        }
        drawQueue.addAll(zone.figures);
        drawQueue.add(zone.player);
        drawQueue.draw(canvas);
        // In the air, over the characters: Spectral Throw's spinning weapons (Prismatic Burst's effect is drawn with
        // the other skills' plays, SkillEffects).
        for (int i = 0; i < zone.thrownWeapons.size(); i++) {
            SpectralThrow thrown = zone.thrownWeapons.get(i);
            if (zone.isNearScreen(thrown.getX(), thrown.getY())) {
                thrown.draw(canvas);
            }
        }
        // The camera-facing part of the totems' effect, over the characters.
        for (List<Totem> totems : List.of(zone.player.getTotems(), zone.player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (zone.isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    totem.drawAirEffect(canvas);
                }
            }
        }
        // The torches' flames (their light on the ground and objects is painted in already).
        if (zone.torchLight != null) {
            zone.torchLight.drawFlames(canvas, zone.camera);
        }
        zone.effects.draw(canvas, zone.camera);
        // The world's light, before the life bars, numbers and labels, which stay readable.
        // It works on the screen's pixels, so the camera's transform doesn't matter here.
        drawLightPool(canvas);
        drawLifeBars(canvas);
        zone.effects.drawNumbers(canvas, zone.camera);
        // The NPCs' names over their heads, the one under the mouse brighter. A label the
        // talk window covers is left out: through the window's see-through body it would read
        // as part of the window's text.
        // The same for the zone's name, monster count and FPS lines under the minimap.
        Npc hoveredNpc = zone.npcAt(zone.mouse.getX(), zone.mouse.getY());
        Rectangle window = zone.talkPanel.bounds();
        Rectangle corner = zone.inventoryPanel.isOpen() ? null : new Rectangle(cornerRight + Minimap.MARGIN - CORNER_INFO_WIDTH,
                Minimap.bottom(), CORNER_INFO_WIDTH, cornerLineY + 2 * LINE_GAP + 12 - Minimap.bottom());
        // And the quest tracker's lines (where the last frame drew them).
        Rectangle tracker = zone.inventoryPanel.isOpen() ? null : zone.hud.getLastTrackerBox();
        // And the FPS line left of the open inventory (fpsPlace), which a label would cross.
        Point fps = zone.inventoryPanel.isOpen() ? fpsPlace() : null;
        Rectangle fpsLine = fps == null ? null : new Rectangle(fps.x - FPS_WIDTH, fps.y - LINE_GAP, FPS_WIDTH, LINE_GAP + 8);
        for (Npc npc : zone.npcs) {
            Rectangle onScreen = labelOnScreen(npc.labelBounds());
            if ((window == null || !window.intersects(onScreen)) && (corner == null || !corner.intersects(onScreen))
                    && (tracker == null || !tracker.intersects(onScreen))
                    && (fpsLine == null || !fpsLine.intersects(onScreen))) {
                drawPinned(canvas, npc.labelBounds(), () -> npc.drawLabel(canvas, npc == hoveredNpc));
            }
        }
        // A chest's name while the mouse is over it (D02's labels); none under the talk window.
        if (hoveredContainer != null) {
            Rectangle onScreen = labelOnScreen(hoveredContainer.labelBounds());
            if (window == null || !window.intersects(onScreen)) {
                Container labelled = hoveredContainer;
                drawPinned(canvas, labelled.labelBounds(), () -> labelled.drawLabel(canvas));
            }
        }
        if (Config.DEBUG) {
            for (Decoration decoration : zone.objects.visibleTo(zone.camera)) {
                decoration.drawFootprint(canvas, FOOTPRINT);
            }
        }
        zone.camera.reset(canvas);
        zone.groundLabels.drawGroundItems(canvas);
        if (zone.player.isDead()) {
            // The world goes dark behind the death panel; the HUD stays bright.
            zone.deathPanel.drawDarkening(canvas);
        }
        zone.endStage(4);
        drawHud(canvas);
        // The menu over every window, the HUD and the tooltips (only the loading screen covers it).
        zone.escapeMenu.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.endStage(6);
    }

    // Where the FPS counter goes: its right end and its line, or null while the passive tree
    // covers the whole screen. Under the zone's name and monster line, right-aligned with
    // them; left of the inventory while it is open, so it never covers a window.
    public Point fpsPlace() {
        if (zone.treeScreen.isOpen()) {
            return null;
        }
        if (zone.inventoryPanel.isOpen()) {
            int x = zone.inventoryPanel.getLeft() - Minimap.MARGIN;
            // A tooltip drawn this frame over that place (a bag item's, which reaches left of the
            // panel): the counter goes under the tooltip.
            Rectangle tip = ItemTooltip.getLastDrawn();
            if (tip != null && tip.intersects(new Rectangle(x - FPS_WIDTH, FPS_BESIDE_WINDOW_Y - LINE_GAP, FPS_WIDTH,
                    LINE_GAP))) {
                return new Point(x, tip.y + tip.height + LINE_GAP);
            }
            // The talk window reaching that corner (it hangs at the top middle): the line goes
            // under it instead of over its rows.
            Rectangle window = zone.talkPanel.bounds();
            if (window != null && window.x + window.width > x - FPS_WIDTH && window.y < FPS_BESIDE_WINDOW_Y) {
                return new Point(x, window.y + window.height + LINE_GAP);
            }
            return new Point(x, FPS_BESIDE_WINDOW_Y);
        }
        return new Point(cornerRight, cornerLineY + 2 * LINE_GAP);
    }

    // The zone's light around the player (map setting lightPool), read on the first frame.
    double[] lightPool;
    boolean lightPoolRead;

    // The world darkens away from the player, as the real game's night zones do: the light
    // pool is centred on the middle of the player's body, after the world and before the HUD.
    void drawLightPool(Canvas canvas) {
        if (!lightPoolRead) {
            lightPool = zone.instance.getMap().getLightPool();
            lightPoolRead = true;
        }
        if (lightPool == null) {
            return;
        }
        int centreX = zone.camera.toScreenX(zone.player.getFeetX());
        int centreY = zone.camera.toScreenY(zone.player.getFeetY() - zone.player.getHeadHeight() / 2.0);
        canvas.darkenAround(centreX, centreY, (int) lightPool[0], (int) lightPool[1], lightPool[2]);
    }

    // Where a label given in world pixels lands on the screen: it hangs from its bottom middle
    // (labelAnchor), at its own size, whatever the zoom.
    Rectangle labelOnScreen(Rectangle label) {
        int middle = zone.camera.toScreenX(label.x + label.width / 2.0);
        int bottom = zone.camera.toScreenY(label.y + label.height);
        return new Rectangle(middle - label.width / 2, bottom - label.height, label.width, label.height);
    }

    // Draws a label (given in world pixels) at its own size, hung from its bottom middle.
    void drawPinned(Canvas canvas, Rectangle label, Runnable draw) {
        zone.camera.pinAt(canvas, label.x + label.width / 2.0, label.y + label.height);
        draw.run();
        zone.camera.unpin(canvas);
    }

    void drawHud(Canvas canvas) {
        // The minimap first: the windows are drawn over it.
        zone.minimap.draw(canvas, zone.instance.getExplored(), zone.player.getFeetX(), zone.player.getFeetY(), zone.player.getFacing(),
                zone.waypointX, zone.waypointY);
        // The overlay map next, under the HUD and every window, so they stay readable. It
        // leaves the minimap's corner alone, so the minimap isn't dimmed.
        zone.overlayMap.draw(canvas, zone.instance.getExplored(), zone.player.getFeetX(), zone.player.getFeetY(), zone.player.getFacing(),
                zone.npcs, zone.waypointX, zone.waypointY, zone.minimap.isVisible() ? Minimap.bounds() : null);
        zone.endStage(5);
        // The gems' "+" entries sit at the right edge (left of the inventory while it is open).
        zone.hud.setGemEntryRight(zone.inventoryPanel.isOpen() ? zone.inventoryPanel.getLeft() : Config.GAME_WIDTH);
        canvas.setFontSize(TEXT_SIZE);
        if (!zone.inventoryPanel.isOpen()) {
            // The quest tracker right under the minimap, as in the game; it hides while the
            // inventory covers the right of the screen. While gem entries show it moves left of
            // their column, so every quest stays whole beside them.
            Rectangle trackerBox = zone.hud.drawQuestTracker(canvas, zone.questTracker, QUEST_TRACKER_TOP,
                    zone.hud.trackerRight(zone.player));
            // The zone's name and monster line under it (and the FPS counter under those).
            cornerLineY = (trackerBox == null ? Minimap.bottom() : trackerBox.y + trackerBox.height) + CORNER_UNDER;
            int right = Math.min(Config.GAME_WIDTH - Minimap.MARGIN, zone.hud.trackerRight(zone.player));
            cornerRight = Config.GAME_WIDTH - Minimap.MARGIN;
            if (trackerBox != null && cornerLineY + 2 * LINE_GAP > zone.hud.rightFrameBox().y - CORNER_CLEAR) {
                cornerLineY = Minimap.bottom() + CORNER_UNDER;
                right = trackerBox.x - CORNER_BESIDE;
                cornerRight = right;
            }
            if (DevMode.isInfoShown()) {
                canvas.setFontSize(TITLE_SIZE);
                drawText(canvas, right - canvas.getTextWidth(zone.area.getName()), cornerLineY, zone.area.getName());
                canvas.setFontSize(TEXT_SIZE);
                String info = "Monster level: " + zone.area.getLevel() + "    Monsters left: " + zone.instance.countLivingMonsters();
                drawText(canvas, right - canvas.getTextWidth(info), cornerLineY + LINE_GAP, info);
            }
        }
        // The entries after the tracker: opaque art over the HUD, as in the game.
        zone.hud.drawGemLevelUps(canvas, zone.player, zone.mouse.getX(), zone.mouse.getY());
        // The top left corner belongs to the buff icons, as in PoE.
        zone.hud.drawBuffs(canvas, zone.player);
        canvas.setFontSize(TEXT_SIZE);
        // The key help sits at the bottom middle, between the HUD's two frames, so the top
        // strip is free for the boss bar (at the top edge, as in the game) and the objective
        // banner. Like the area name it hides while the inventory is open (it would run under
        // it), and while the talk window is open. It also hides while the mouse is on a skill
        // slot: a skill's tooltip (with its support lines) reaches down over it.
        if (DevMode.isInfoShown() && !zone.inventoryPanel.isOpen() && !zone.talkPanel.isOpen()
                && zone.hud.skillSlotAt(zone.mouse.getX(), zone.mouse.getY()) < 0) {
            drawHelp(canvas);
        }
        // The level-up lines go under the objective banner and the boss bar while they show.
        Monster boss = bossWithBar();
        boolean bannerShown = zone.questTracker.getBanner() != null;
        int levelUpBelow = bannerShown ? ZoneExits.BANNER_TOP + zone.hud.bannerHeight() : 0;
        if (boss != null) {
            levelUpBelow = Math.max(levelUpBelow, zone.hud.bossBarBottom() + LEVEL_UP_UNDER_BOSS_BAR);
        }
        zone.hud.setLevelUpBelow(levelUpBelow);
        // The area's name after an arrival: over the world and the overlay map, under the HUD's
        // frames and every window. It moves itself clear of the objective banner, never the
        // other way round. Under the see-through talk window it is left out (as the NPCs' labels).
        zone.areaBanner.draw(canvas, bannerShown ? objectiveBannerBox() : null, zone.talkPanel.bounds());
        // The objective banner stays at one place, as in the game: over the world, under the
        // HUD's frames and every window (the inventory too). Where the see-through talk window
        // hanging from the top edge covers it, it is left out (as the area's name), so its
        // letters don't show through the window's text.
        Rectangle talkBox = zone.talkPanel.bounds();
        if (!bannerShown || talkBox == null || !talkBox.intersects(objectiveBannerBox())) {
            zone.hud.drawQuestBanner(canvas, zone.questTracker, ZoneExits.BANNER_TOP);
        }
        // The inventory lies under the HUD (the mana globe covers its bottom, as in the game).
        zone.inventoryPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        // The mana number sits over the bag's last row while the inventory is open: left out then.
        zone.hud.setManaTextCovered(zone.inventoryPanel.isOpen());
        zone.hud.draw(canvas, zone.player, zone.mouse.getX(), zone.mouse.getY());
        int plateTop = 0;
        if (boss != null) {
            // At the top edge, above the banner's place (Hud.BOSS_BAR_TOP).
            plateTop = zone.hud.drawBossBar(canvas, boss) + PLATE_UNDER_BOSS_BAR;
        }
        // The hovered monster's name plate goes under the boss bar, and under the banner while
        // that shows: in the game the monster's bar never crosses the objective message.
        if (bannerShown) {
            plateTop = Math.max(plateTop, ZoneExits.BANNER_TOP + zone.hud.bannerHeight() + PLATE_UNDER_BANNER);
        }
        Monster target = zone.monsterAt(zone.mouse.getX(), zone.mouse.getY());
        Totem totemUnder = target == null ? zone.totemAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        if (target != null) {
            zone.hud.drawNamePlate(canvas, target, plateTop);
        } else if (totemUnder != null) {
            // The player's totem: its plate as a normal monster's, "Totem" and its life.
            zone.hud.drawNamePlate(canvas, totemUnder, plateTop);
        }
        // The sell window over the HUD's top left corner (the buff icons), as the game's.
        zone.vendorPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.buyPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.stashPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.characterPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.keyBindingPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.worldPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        zone.uiKitPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        // The talk window over the world, the HUD and the other windows.
        zone.talkPanel.draw(canvas, zone.mouse.getX(), zone.mouse.getY());
        if (zone.player.isDead()) {
            zone.deathPanel.draw(canvas, zone.player.getName(), zone.mouse.getX(), zone.mouse.getY(), zone.mouse.isLeftPressed());
        }
        drawExitLines(canvas);
        drawExitLabel(canvas);
        zone.inventoryPanel.drawHeld(canvas, zone.mouse.getX(), zone.mouse.getY());
        Item hovered = zone.inventoryPanel.itemAt(zone.mouse.getX(), zone.mouse.getY());
        if (hovered == null) {
            hovered = zone.vendorPanel.itemAt(zone.mouse.getX(), zone.mouse.getY());
        }
        // A stocked item of the purchase window: its tooltip ends with its price.
        Item forSale = hovered == null ? zone.buyPanel.itemAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        if (forSale != null) {
            ItemTooltip.drawForSale(canvas, forSale, zone.mouse.getX(), zone.buyPanel.tooltipBottom(zone.mouse.getX(), zone.mouse.getY()),
                    zone.player, GoldPrices.priceOf(forSale));
            return;
        }
        Item inStash = hovered == null ? zone.stashPanel.itemAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        if (inStash != null) {
            hovered = inStash;
        }
        // The tooltip's bottom goes just above this line (the mouse, or the flask arches).
        int tooltipBottom = hovered == null ? zone.mouse.getY() : inStash != null
                ? zone.stashPanel.tooltipBottom(zone.mouse.getX(), zone.mouse.getY())
                : zone.inventoryPanel.tooltipBottom(zone.mouse.getX(), zone.mouse.getY());
        if (hovered == null && zone.inventoryPanel.getHeld() == null && !zone.isOverWindow(zone.mouse.getX(), zone.mouse.getY())) {
            GroundItem onGround = zone.groundLabels.labelAt(zone.mouse.getX(), zone.mouse.getY());
            hovered = onGround == null ? null : onGround.item();
            // As in PoE, a flask in the HUD shows its tooltip above the flask slots.
            EquipmentSlot flaskSlot = hovered == null ? zone.hud.flaskSlotAt(zone.mouse.getX(), zone.mouse.getY()) : null;
            if (flaskSlot != null) {
                hovered = zone.player.getEquipment().get(flaskSlot);
                tooltipBottom = zone.hud.flaskArchTop();
            }
        }
        // A gem's "+" at the right edge: the gem's own tooltip, left of its entry, as in the game.
        Rectangle gemEntry = hovered == null && zone.inventoryPanel.getHeld() == null
                ? zone.hud.gemEntryUnderButton(zone.player, zone.mouse.getX(), zone.mouse.getY()) : null;
        if (gemEntry != null) {
            Item gem = zone.hud.gemButtonAt(zone.player, zone.mouse.getX(), zone.mouse.getY());
            ItemTooltip.draw(canvas, gem, gemEntry.x, gemEntry.y + gemEntry.height + 12, zone.player, true);
        } else if (hovered != null && inStash == null && zone.inventoryPanel.itemAt(zone.mouse.getX(), zone.mouse.getY()) == hovered
                && zone.inventoryPanel.itemBoxAt(zone.mouse.getX(), zone.mouse.getY()) != null) {
            // An item of the inventory (or a gem in one of its sockets): the tooltip centred above
            // the item, as in the game.
            ItemTooltip.drawOver(canvas, hovered, zone.inventoryPanel.itemBoxAt(zone.mouse.getX(), zone.mouse.getY()), zone.player);
        } else if (hovered != null) {
            ItemTooltip.draw(canvas, hovered, zone.mouse.getX(), tooltipBottom, zone.player);
        } else if (zone.inventoryPanel.getHeld() == null && !zone.isOverWindow(zone.mouse.getX(), zone.mouse.getY())) {
            // A skill of the skill bar: its tooltip with the cost a use takes now.
            int slot = zone.hud.skillSlotAt(zone.mouse.getX(), zone.mouse.getY());
            Skill skill = slot < 0 ? null : zone.player.getSkillBar().skillIn(slot, zone.player.getSkills());
            if (skill != null) {
                ItemTooltip.drawSkill(canvas, skill, zone.player, zone.mouse.getX(), zone.mouse.getY());
            }
            // A buff icon at the top left: its name and what it does.
            Buff buff = skill == null ? zone.hud.buffAt(zone.player, zone.mouse.getX(), zone.mouse.getY()) : null;
            if (buff != null) {
                ItemTooltip.drawBuff(canvas, buff, zone.mouse.getX(), zone.mouse.getY());
            }
        }
    }

    // The key help lines, centred in the bottom middle (see HELP_WIDTH). Returns the first
    // line's baseline.
    int drawHelp(Canvas canvas) {
        List<String> lines = helpLines(canvas);
        int first = HELP_LAST_BASELINE - (lines.size() - 1) * HELP_LINE;
        int y = first;
        for (String line : lines) {
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(line)) / 2, y, line);
            y += HELP_LINE;
        }
        lastHelpLines = lines;
        return first;
    }

    // The help entries put on lines, whole entries only, at the current font size: the main
    // keys, or every key while F1 is held.
    List<String> helpLines(Canvas canvas) {
        String[] entries = zone.gamePad.isHelpPressed() ? new String[] {
                "Left click (hold): move, or attack the monster clicked", "Shift: attack in place",
                "Space: attack", "H: hurt (test)", zone.skillKeyNames() + ": skills", "1-5: flasks", "C: character",
                "I: inventory", "P: passive tree", "M: minimap", "Tab: overlay map", "T / J: test item / kit", "Ctrl+J: every gem (test)", "N: +1 level (test)",
                "F: full screen", "G: debug boxes", "L: leave and come back", "O: key bindings", "Esc: close / menu",
                "U: world panel", "V: quest tracker", "Y: UI test panel"}
                : new String[] {"Click: move / attack", "Space: attack", zone.skillKeyNames() + ": skills",
                "1-5: flasks", "F1: all keys"};
        List<String> lines = new java.util.ArrayList<>();
        String line = "";
        for (String entry : entries) {
            String longer = line.isEmpty() ? entry : line + HELP_GAP + entry;
            if (!line.isEmpty() && canvas.getTextWidth(longer) > HELP_WIDTH) {
                lines.add(line);
                line = entry;
            } else {
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    // True while a boss bar shows (drawn at the top edge, above the banner), for capture scenarios.
    public boolean isBossBarShown() {
        return bossWithBar() != null;
    }

    // The objective banner's plate on the screen (it shows from BANNER_TOP, centred).
    public Rectangle objectiveBannerBox() {
        return new Rectangle((Config.GAME_WIDTH - zone.hud.bannerWidth()) / 2, ZoneExits.BANNER_TOP, zone.hud.bannerWidth(),
                zone.hud.bannerHeight());
    }

    // The exit label's box as last drawn (null: the mouse is not on an exit), and the key help
    // lines last drawn, for capture scenarios.
    public Rectangle getLastExitPromptBox() {
        return lastExitPromptBox;
    }

    public List<String> getLastHelpLines() {
        return lastHelpLines;
    }

    // The boss whose life bar shows at the top of the screen (alive and close), or null.
    Monster bossWithBar() {
        for (Monster monster : zone.instance.getMonsters()) {
            if (monster.isUnique() && !monster.isDead() && Math.hypot(monster.getFeetX() - zone.player.getFeetX(),
                    monster.getFeetY() - zone.player.getFeetY()) < BOSS_BAR_RANGE) {
                return monster;
            }
        }
        return null;
    }

    // The small life bars over the monsters' heads, after every actor (so no monster covers
    // another's bar) and before the HUD. Drawn with the camera on.
    void drawLifeBars(Canvas canvas) {
        Monster hovered = zone.monsterAt(zone.mouse.getX(), zone.mouse.getY());
        Monster boss = bossWithBar();
        // Bars and marks keep their own size under the zoom, hung from the top of the head.
        for (Monster monster : zone.instance.getMonsters()) {
            if (!zone.isNearScreen(monster)) {
                continue;
            }
            boolean bar = showsLifeBar(monster, hovered, boss);
            if (!bar && !monster.isBleeding() && !monster.isTauntedByWarcry() && !monster.hasHallowingFlame()) {
                // Nothing to draw (and some test monsters have no standing picture to measure).
                continue;
            }
            zone.camera.pinAt(canvas, monster.getFeetX(), monster.getFeetY() - monster.getHeadHeight());
            if (bar) {
                zone.hud.drawMiniLifeBar(canvas, monster);
            }
            if (monster.isBleeding()) {
                zone.hud.drawBleedMark(canvas, monster);
            }
            if (monster.isTauntedByWarcry()) {
                zone.hud.drawTauntMark(canvas, monster);
            }
            if (monster.hasHallowingFlame()) {
                zone.hud.drawHallowingFlameMark(canvas, monster);
            }
            zone.camera.unpin(canvas);
        }
        // A totem's bar as a monster's: while it is hurt or under the mouse; not once it sinks (the
        // bar would float over the sand where its head was).
        Totem hoveredTotem = hovered == null ? zone.totemAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        for (Totem totem : zone.player.getTotems()) {
            if (zone.isNearScreen(totem.getFeetX(), totem.getFeetY()) && !totem.isSinking()
                    && (totem == hoveredTotem || totem.getLife() < totem.getMaximumLife())) {
                zone.camera.pinAt(canvas, totem.getFeetX(), totem.getFeetY() - totem.getHeadHeight());
                zone.hud.drawMiniLifeBar(canvas, totem);
                zone.camera.unpin(canvas);
            }
        }
    }

    // True if a monster shows its small life bar now: alive, and hurt or under the mouse;
    // not a boss while its big bar shows at the top of the screen.
    public boolean showsLifeBar(Monster monster) {
        return showsLifeBar(monster, zone.monsterAt(zone.mouse.getX(), zone.mouse.getY()), bossWithBar());
    }

    boolean showsLifeBar(Monster monster, Monster hovered, Monster boss) {
        if (monster.isDead() || monster == boss) {
            return false;
        }
        return monster == hovered || monster.getLife() < monster.getMaximumLife();
    }

    // The name of the area behind the exit under the mouse, in a small dark box next to the
    // cursor (like the ground items' labels), kept on the screen.
    // A town portal under the mouse shows the same label: the area it leads to, with its owner's
    // name under it in grey.
    void drawExitLabel(Canvas canvas) {
        lastExitPromptBox = null;
        zone.getExits().lastExitLabel = null;
        zone.getZonePortals().lastPortalLabel = null;
        if (zone.inventoryPanel.getHeld() != null) {
            return;
        }
        TownPortal portal = hoveredPortal;
        ZoneMap.Exit exit = portal == null ? zone.getExits().exitAt(zone.mouse.getX(), zone.mouse.getY()) : null;
        if (exit == null && portal == null) {
            return;
        }
        String text = portal != null ? zone.getZonePortals().portalLabel(portal) : zone.getExits().exitLabel(exit);
        String owner = portal != null ? portal.getOwnerName() : null;
        canvas.setFontSize(EXIT_LABEL_SIZE);
        int lineHeight = canvas.getTextAscent() + canvas.getTextDescent();
        int ownerSize = LABEL_SIZE;
        int width = canvas.getTextWidth(text) + 20;
        int height = lineHeight + 10;
        if (owner != null) {
            canvas.setFontSize(ownerSize);
            width = Math.max(width, canvas.getTextWidth(owner) + 20);
            height += canvas.getTextAscent() + canvas.getTextDescent();
            canvas.setFontSize(EXIT_LABEL_SIZE);
        }
        // Above right of the cursor; else the first other corner clear of the lines at the top
        // (the opened lock's line, the closed exit's line, the objective banner).
        List<Rectangle> avoid = new java.util.ArrayList<>();
        if (bossWithBar() != null) {
            avoid.add(new Rectangle(0, 0, Config.GAME_WIDTH, zone.hud.bossBarBottom()));
        }
        if (zone.openLine != null) {
            avoid.add(new Rectangle(0, OPEN_LINE_BASELINE - OPEN_LINE_SIZE, Config.GAME_WIDTH, OPEN_LINE_SIZE + 12));
        }
        if (zone.closedLine != null || zone.getZonePortals().portalMessage != null) {
            int lines = zone.closedLine != null && zone.getZonePortals().portalMessage != null ? 2 : 1;
            avoid.add(new Rectangle(0, CLOSED_LINE_BASELINE - TITLE_SIZE, Config.GAME_WIDTH, lines * (TITLE_SIZE + 8) + 4));
        }
        if (zone.questTracker.getBanner() != null) {
            avoid.add(objectiveBannerBox());
        }
        if (zone.areaBanner.isVisible() && zone.areaBanner.getLastBox() != null && !zone.areaBanner.isLastHidden()) {
            avoid.add(zone.areaBanner.getLastBox());
        }
        int gap = EXIT_LABEL_FROM_CURSOR;
        int[][] corners = {{gap, -gap - height}, {gap, gap}, {-gap - width, -gap - height}, {-gap - width, gap}};
        Rectangle box = null;
        for (int[] corner : corners) {
            int x = Math.max(4, Math.min(Config.GAME_WIDTH - width - 4, zone.mouse.getX() + corner[0]));
            int y = Math.max(4, Math.min(Config.GAME_HEIGHT - height - 4, zone.mouse.getY() + corner[1]));
            Rectangle place = new Rectangle(x, y, width, height);
            boolean clear = true;
            for (Rectangle other : avoid) {
                clear &= !other.intersects(place);
            }
            if (box == null || clear) {
                box = place;
            }
            if (clear) {
                break;
            }
        }
        // No corner is clear (the cursor is among the top lines): just under them, at the cursor's side.
        boolean moved = true;
        while (moved) {
            moved = false;
            for (Rectangle other : avoid) {
                if (other.intersects(box)) {
                    box.y = other.y + other.height + 4;
                    moved = true;
                }
            }
        }
        // Not over the open inventory: the label moves left of it.
        if (zone.inventoryPanel.isOpen() && box.x + box.width > zone.inventoryPanel.getLeft() - 4) {
            box.x = Math.max(4, Math.min(box.x, zone.mouse.getX() - gap - width));
            box.x = Math.min(box.x, zone.inventoryPanel.getLeft() - 4 - width);
        }
        canvas.drawRectangle(box, LABEL_BACK);
        canvas.drawRectangleOutline(box.x, box.y, box.width, box.height, 1, EXIT_LABEL_EDGE);
        canvas.drawString(box.x + 10, box.y + 5 + canvas.getTextAscent(), text, Color.WHITE);
        lastExitPromptBox = box;
        if (owner != null) {
            int ownerTop = box.y + 5 + lineHeight;
            canvas.setFontSize(ownerSize);
            canvas.drawString(box.x + 10, ownerTop + canvas.getTextAscent(), owner, EXIT_LABEL_EDGE);
            zone.getZonePortals().lastPortalLabel = text;
        } else {
            zone.getExits().lastExitLabel = text;
        }
    }

    // A pulsing blue oval flat on the ground round the feet, a brighter slice of it filling as
    // the cast goes on (world pixels: the camera is applied).
    void drawCastCircle(Canvas canvas) {
        int x = (int) Math.round(zone.player.getFeetX());
        int y = (int) Math.round(zone.player.getFeetY());
        double pulse = 0.5 + 0.5 * Math.sin(zone.getZonePortals().portalCastLeft * Math.PI * 2 / 40);
        int width = (int) Math.round(96 + 12 * pulse);
        int height = width / 2;
        canvas.drawArc(x - width / 2, y - height / 2, width, height, 0, 360, CAST_GLOW);
        canvas.drawArc(x - width / 2, y - height / 2, width, height, 90,
                (int) Math.round(-zone.getZonePortals().getPortalCastProgress() * 360), CAST_RING);
    }

    // The closed exit's line in the middle of the screen, the opened lock's line at the top middle,
    // and a refused Portal Scroll's red line where the closed exit's goes.
    void drawExitLines(Canvas canvas) {
        if (zone.getZonePortals().portalMessage != null) {
            canvas.setFontSize(TITLE_SIZE);
            int x = (Config.GAME_WIDTH - canvas.getTextWidth(zone.getZonePortals().portalMessage)) / 2;
            int y = zone.closedLine != null ? CLOSED_LINE_BASELINE + TITLE_SIZE + 8 : CLOSED_LINE_BASELINE;
            canvas.drawString(x + 2, y + 2, zone.getZonePortals().portalMessage, SHADOW);
            canvas.drawString(x, y, zone.getZonePortals().portalMessage, NO_PORTALS_COLOUR);
        }
        if (zone.closedLine != null) {
            canvas.setFontSize(TITLE_SIZE);
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(zone.closedLine)) / 2, CLOSED_LINE_BASELINE, zone.closedLine);
        }
        if (zone.openLine != null) {
            canvas.setFontSize(OPEN_LINE_SIZE);
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(zone.openLine)) / 2, OPEN_LINE_BASELINE, zone.openLine);
        }
    }

    // White text with a dark copy behind it, readable on any ground.
    void drawText(Canvas canvas, int x, int y, String text) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, Color.WHITE);
    }
}
