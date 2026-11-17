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
    // The player moves faster than its (zombie) walk animation: its feet slide for now.
    private static final double PLAYER_SPEED = 4.5;
    private static final double ARRIVAL_DISTANCE = 6;
    // The player's feet need this much room from a wall.
    private static final double BODY_RADIUS = 12;
    private static final double ATTACK_REACH = 130;
    // Directions tried, in degrees away from the wanted one, when the way is blocked.
    private static final double[] SLIDE_TURNS = {0, 15, 30, 45, 60, 75, 88};
    // Points around the feet (in body radii) that must all be on walkable ground.
    private static final double[][] BODY_POINTS = {
            {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}, {-0.7, -0.7}};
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
    private Zombie player;
    private boolean hasTarget;
    private double targetX;
    private double targetY;
    private boolean attackWasPressed;
    private int slideSide = 1;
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
        camera.setWorldSize(map.getWorldWidth(), map.getWorldHeight());

        player = new Zombie(instance.getPlayerX(), instance.getPlayerY());
        player.load(map.getAmbient());
        player.setSpeed(PLAYER_SPEED);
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
        updateAttack();
        updateMovement();
        player.update();
        for (Zombie monster : instance.getMonsters()) {
            if (isNearScreen(monster)) {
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
        for (Zombie monster : instance.getMonsters()) {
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

    public Zombie getPlayer() {
        return player;
    }

    // Space: swing toward the cursor; monsters in reach on that side die.
    private void updateAttack() {
        boolean attackPressed = gamePad.isAttackPressed();
        if (attackPressed && !attackWasPressed && player.canAct()) {
            double aimX = camera.toWorldX(mouse.getX()) - player.getFeetX();
            double aimY = camera.toWorldY(mouse.getY()) - player.getFeetY();
            player.face(Facing.fromVector(aimX, aimY));
            player.attack();
            hasTarget = false;
            hitMonsters(aimX, aimY);
        }
        attackWasPressed = attackPressed;
    }

    private void hitMonsters(double aimX, double aimY) {
        double aimLength = Math.hypot(aimX, aimY);
        for (Zombie monster : instance.getMonsters()) {
            double dx = monster.getFeetX() - player.getFeetX();
            double dy = monster.getFeetY() - player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0
                    || (dx * aimX + dy * aimY) / (distance * aimLength) > 0.3;
            if (distance <= ATTACK_REACH && inFront) {
                monster.die();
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
        // After a click (button released), give up when a wall keeps the player from
        // getting any closer, instead of rubbing against it forever.
        if (distance < bestDistance - 1) {
            bestDistance = distance;
            updatesWithoutProgress = 0;
        } else if (!held && ++updatesWithoutProgress > GIVE_UP_AFTER) {
            hasTarget = false;
            player.stop();
            return;
        }
        if (!stepToward(dx, dy, Math.min(player.getSpeed(), distance))) {
            player.stop();
            if (!held) {
                hasTarget = false;
            }
        }
    }

    // Takes one step toward (dx, dy). If the way is blocked, tries directions turned a
    // little more to one side, then the other: the player glides along walls and around
    // objects instead of stopping. Returns false when every direction is blocked.
    private boolean stepToward(double dx, double dy, double step) {
        double wanted = Math.atan2(dy, dx);
        for (double turn : SLIDE_TURNS) {
            // Try the side used last time first, so the player does not wobble.
            for (int side = 0; side < 2; side++) {
                double angle = wanted + Math.toRadians(turn) * (side == 0 ? slideSide : -slideSide);
                double stepX = Math.cos(angle) * step;
                double stepY = Math.sin(angle) * step;
                if (canStandAt(player.getFeetX() + stepX, player.getFeetY() + stepY)) {
                    if (turn != 0 && side == 1) {
                        slideSide = -slideSide;
                    }
                    player.move(stepX, stepY);
                    return true;
                }
                if (turn == 0) {
                    break;
                }
            }
        }
        return false;
    }

    // The feet need room on every side: the ground must be sand all around,
    // with no solid object in the way.
    private boolean canStandAt(double x, double y) {
        for (double[] offset : BODY_POINTS) {
            if (!terrain.isSand(x + offset[0] * BODY_RADIUS, y + offset[1] * BODY_RADIUS)) {
                return false;
            }
        }
        return !objects.isBlocked(x, y, BODY_RADIUS);
    }

    private boolean isNearScreen(Zombie actor) {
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
        drawText(canvas, 20, 80, "F: full screen    G: debug boxes    L: leave and come back    Esc: quit");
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
