package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.DrawQueue;
import Engine.Facing;
import Engine.MouseController;
import Engine.Scene;

import java.awt.*;
import java.util.List;

// A zone the player walks in: its ground, its monsters, and the player moved with the
// mouse (a left click sets where to go; holding the button keeps following the cursor).
public class ZoneScene extends Scene {
    private static final int TEXT_SIZE = 28;
    private static final int TITLE_SIZE = 40;
    private static final Color TARGET = new Color(255, 230, 120, 160);
    private static final Color SHADOW = new Color(0, 0, 0, 170);
    private static final Color FOOTPRINT = new Color(255, 60, 60, 110);
    private static final double ARRIVAL_DISTANCE = 6;
    // The player's feet need this much room from a wall.
    private static final double BODY_RADIUS = 12;
    private static final double ATTACK_REACH = 130;
    // Fraction of the player's swing at which the blow lands.
    private static final double HIT_MOMENT = 0.45;
    // The player can't walk closer than this to a monster.
    private static final double MONSTER_SPACING = 40;
    // Largest search for the player's path (cells), and how often it is found again
    // while the target moves with the cursor.
    private static final int PLAYER_SEARCH_CELLS = 6000;
    private static final int REPATH_UPDATES = 10;
    private static final int MONSTER_SEARCHES_PER_UPDATE = 2;
    // Updates without getting closer to a clicked point before the player gives up.
    private static final int GIVE_UP_AFTER = 45;
    // Actors further than this outside the screen are not drawn.
    private static final int DRAW_MARGIN = 300;

    private final AreaGraph graph;
    private final AreaDefinition area;
    private final InstanceCache cache;
    private final ExileGamePad gamePad;
    private final MouseController mouse;
    private final Camera camera = new Camera();
    private final DrawQueue drawQueue = new DrawQueue();
    private AreaInstance instance;
    private ZoneMap map;
    private Terrain terrain;
    private ZoneObjects objects;
    private Player player;
    private final Hud hud = new Hud();
    private boolean menuWasPressed;
    private boolean hurtWasPressed;
    private boolean hasTarget;
    private double targetX;
    private double targetY;
    private boolean attackWasPressed;
    private Ground ground;
    private PathFinder pathFinder;
    // The way to the target when it can't be walked to in a straight line, or null.
    private Route route;
    private int repathIn;
    private final java.util.Random damageRandom = new java.util.Random();
    private double aimX;
    private double aimY;
    private boolean blowLanded = true;
    private double bestDistance;
    private int updatesWithoutProgress;

    public ZoneScene(AreaGraph graph, AreaDefinition area, InstanceCache cache,
                     ExileGamePad gamePad, MouseController mouse) {
        this.graph = graph;
        this.area = area;
        this.cache = cache;
        this.gamePad = gamePad;
        this.mouse = mouse;
    }

    @Override
    public void load() {
        instance = cache.enter(area);
        map = instance.getMap();
        terrain = Terrain.load(map);
        objects = ZoneObjects.load(map);
        ground = new Ground(terrain, objects);
        pathFinder = PathFinder.load(map, ground);
        camera.setWorldSize(map.getWorldWidth(), map.getWorldHeight());

        player = new Player(CharacterClass.MARAUDER, instance.getPlayerX(), instance.getPlayerY());
        player.load(map.getAmbient());
        camera.centerOn(player.getFeetX(), player.getFeetY());
        terrain.prepareAround(player.getFeetX(), player.getFeetY());
    }

    @Override
    public void unload() {
        instance.rememberPlayer(player.getFeetX(), player.getFeetY());
        cache.leave(instance);
    }

    @Override
    public void update() {
        updateKeys();
        if (player.isReadyToRespawn()) {
            player.respawn(map.getSpawnX(), map.getSpawnY());
            hasTarget = false;
        }
        updateAttack();
        updateMovement();
        player.update();
        pathFinder.startUpdate(MONSTER_SEARCHES_PER_UPDATE);
        for (Monster monster : instance.getMonsters()) {
            if (isNearScreen(monster)) {
                monster.think(player, ground, pathFinder, instance.getMonsters());
                monster.update();
            }
        }
        camera.centerOn(player.getFeetX(), player.getFeetY());
    }

    @Override
    public void draw(Canvas canvas) {
        camera.apply(canvas);
        terrain.draw(canvas, camera);
        // Objects lying on the ground first; standing ones are sorted with the characters.
        for (Decoration decoration : objects.visibleTo(camera)) {
            if (decoration.isFlat()) {
                decoration.draw(canvas);
            } else {
                drawQueue.add(decoration);
            }
        }
        if (hasTarget) {
            canvas.drawCircle((int) targetX - 8, (int) targetY - 8, 16, TARGET);
        }
        for (Creature monster : instance.getMonsters()) {
            if (isNearScreen(monster)) {
                drawQueue.add(monster);
            }
        }
        drawQueue.add(player);
        drawQueue.draw(canvas);
        if (Config.DEBUG) {
            for (Decoration decoration : objects.visibleTo(camera)) {
                decoration.drawFootprint(canvas, FOOTPRINT);
            }
        }
        camera.reset(canvas);
        drawHud(canvas);
    }

    public AreaInstance getInstance() {
        return instance;
    }

    public Player getPlayer() {
        return player;
    }

    // C opens or closes the character menu; H hurts the player (to test the life globe).
    private void updateKeys() {
        boolean menuPressed = gamePad.isCharacterMenuPressed();
        if (menuPressed && !menuWasPressed) {
            hud.toggleCharacterMenu();
        }
        menuWasPressed = menuPressed;
        boolean hurtPressed = gamePad.isFlinchPressed();
        if (hurtPressed && !hurtWasPressed) {
            player.takeDamage(player.getMaximumLife() * 0.2);
        }
        hurtWasPressed = hurtPressed;
    }

    // Space: swing toward the cursor. Part-way through the swing, monsters in reach on
    // that side take a hit.
    private void updateAttack() {
        boolean attackPressed = gamePad.isAttackPressed();
        if (attackPressed && !attackWasPressed && player.canAct()) {
            aimX = camera.toWorldX(mouse.getX()) - player.getFeetX();
            aimY = camera.toWorldY(mouse.getY()) - player.getFeetY();
            player.face(Facing.fromVector(aimX, aimY));
            player.attack();
            hasTarget = false;
            blowLanded = false;
        }
        attackWasPressed = attackPressed;
        if (!blowLanded && player.getState() == Creature.State.ATTACK
                && player.getStateUpdates() >= player.getStateDuration(Creature.State.ATTACK) * HIT_MOMENT) {
            blowLanded = true;
            hitMonsters();
        } else if (player.getState() != Creature.State.ATTACK) {
            blowLanded = true;
        }
    }

    private void hitMonsters() {
        double aimLength = Math.hypot(aimX, aimY);
        for (Monster monster : instance.getMonsters()) {
            double dx = monster.getFeetX() - player.getFeetX();
            double dy = monster.getFeetY() - player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0
                    || (dx * aimX + dy * aimY) / (distance * aimLength) > 0.3;
            if (distance <= ATTACK_REACH && inFront) {
                monster.takeDamage(player.rollMeleeDamage(damageRandom));
            }
        }
    }

    // A press sets where to go; holding the button keeps moving that point with the cursor.
    private void updateMovement() {
        boolean held = mouse.isLeftPressed();
        if (held) {
            targetX = camera.toWorldX(mouse.getX());
            targetY = camera.toWorldY(mouse.getY());
            hasTarget = true;
            bestDistance = Double.MAX_VALUE;
        }
        if (!hasTarget || !player.canAct()) {
            player.stop();
            return;
        }
        double dx = targetX - player.getFeetX();
        double dy = targetY - player.getFeetY();
        double distance = Math.hypot(dx, dy);
        if (distance <= ARRIVAL_DISTANCE) {
            hasTarget = false;
            player.stop();
            return;
        }
        // Around walls: follow a route found by the path finder. While the button is held
        // the target moves with the cursor, so the route is found again now and then.
        double goalX = targetX;
        double goalY = targetY;
        double left = distance;
        if (pathFinder.isClear(player.getFeetX(), player.getFeetY(), targetX, targetY)) {
            route = null;
        } else {
            if (repathIn > 0) {
                repathIn--;
            }
            boolean keep = route != null && (route.leadsTo(targetX, targetY, PathFinder.CELL * 2)
                    || route.retarget(pathFinder, targetX, targetY, player.getFeetX(), player.getFeetY()));
            if (route == null || (!keep && repathIn == 0)) {
                route = new Route(pathFinder.find(player.getFeetX(), player.getFeetY(), targetX, targetY,
                        PLAYER_SEARCH_CELLS), targetX, targetY);
                repathIn = REPATH_UPDATES;
            }
            double[] waypoint = route.next(player.getFeetX(), player.getFeetY());
            if (waypoint != null) {
                goalX = waypoint[0];
                goalY = waypoint[1];
                left = route.remaining(player.getFeetX(), player.getFeetY());
            }
        }
        dx = goalX - player.getFeetX();
        dy = goalY - player.getFeetY();
        // After a click (button released), give up when nothing brings the player any
        // closer (the target can't be reached), instead of rubbing against a wall forever.
        if (left < bestDistance - 1) {
            bestDistance = left;
            updatesWithoutProgress = 0;
        } else if (!held && ++updatesWithoutProgress > GIVE_UP_AFTER) {
            hasTarget = false;
            player.stop();
            return;
        }
        if (!ground.step(player, dx, dy, Math.min(player.getSpeed(), Math.hypot(dx, dy)), BODY_RADIUS,
                instance.getMonsters(), MONSTER_SPACING)) {
            player.stop();
            if (!held) {
                hasTarget = false;
            }
        }
    }

    private boolean isNearScreen(Creature actor) {
        int x = camera.toScreenX(actor.getFeetX());
        int y = camera.toScreenY(actor.getFeetY());
        return x > -DRAW_MARGIN && x < Config.GAME_WIDTH + DRAW_MARGIN
                && y > -DRAW_MARGIN && y < Config.GAME_HEIGHT + DRAW_MARGIN;
    }

    private void drawHud(Canvas canvas) {
        canvas.setFontSize(TITLE_SIZE);
        drawText(canvas, Config.GAME_WIDTH - 520, 90, area.getName());
        canvas.setFontSize(TEXT_SIZE);
        drawText(canvas, Config.GAME_WIDTH - 520, 130, "Monster level: " + area.getLevel()
                + "    Monsters left: " + instance.countLivingMonsters());
        drawText(canvas, 20, 40, "Left click (hold): move    Space: attack toward the cursor");
        drawText(canvas, 20, 80, "C: character    H: hurt yourself (test)    F: full screen");
        drawText(canvas, 20, 120, "G: debug boxes    L: leave and come back    Esc: quit");
        hud.draw(canvas, player);
        if (player.isDead()) {
            canvas.setFontSize(TITLE_SIZE);
            drawText(canvas, Config.GAME_WIDTH / 2 - 180, Config.GAME_HEIGHT / 2 - 160, "You have died");
        }
        if (map.isExit(player.getFeetX(), player.getFeetY())) {
            canvas.setFontSize(TITLE_SIZE);
            drawText(canvas, Config.GAME_WIDTH / 2 - 330, 220, "Exit to " + exitName() + " (not built yet)");
        }
    }

    private String exitName() {
        List<AreaDefinition> exits = graph.getConnections(area);
        return exits.isEmpty() ? "the next area" : exits.get(0).getName();
    }

    // White text with a dark copy behind it, readable on any ground.
    private void drawText(Canvas canvas, int x, int y, String text) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, Color.WHITE);
    }
}
