package Exile.combat;

import Exile.actors.Creature;
import Exile.world.Ground;
import Engine.Facing;

// A forced run of a creature along a straight line, as movement skills make (Shield Charge, Leap
// Slam): a given length at a given speed, in the run pose, facing the way it goes. It knows
// nothing of the skill that started it. A run stops early at ground the creature can't stand on
// (rock, deep water, a standing object), never inside it; a jump (Dash.jump) goes over all of it,
// its landing point checked before it starts, and lifts the creature's picture along an arc. While
// it lasts, the skill using it keeps the creature from doing anything else (Player.canAct).
public class Dash {
    // How many halvings are tried to find the last open point before the ground it can't stand on.
    private static final int EDGE_SEARCHES = 12;

    // Why a dash is over.
    public enum End { NONE, DISTANCE, TERRAIN, BLOCKED, INTERRUPTED }

    // One update's move: where the creature gets to, and whether ground it can't stand on stopped it there.
    public record Step(double x, double y, boolean stoppedByTerrain) {
    }

    private final double startX;
    private final double startY;
    private final double directionX;
    private final double directionY;
    private final double length;
    private final double speed;
    // A jump's highest lift of the picture (px, at the middle); 0 for a run.
    private final double arcHeight;
    private double travelled;
    private int updates;
    private End end = End.NONE;

    // From (startX, startY) toward (toX, toY), at most `length` px, `speed` px per update.
    public Dash(double startX, double startY, double toX, double toY, double length, double speed) {
        this(startX, startY, toX, toY, length, speed, 0);
    }

    private Dash(double startX, double startY, double toX, double toY, double length, double speed, double arcHeight) {
        double distance = Math.hypot(toX - startX, toY - startY);
        this.startX = startX;
        this.startY = startY;
        this.directionX = distance == 0 ? 1 : (toX - startX) / distance;
        this.directionY = distance == 0 ? 0 : (toY - startY) / distance;
        this.length = length;
        this.speed = speed;
        this.arcHeight = arcHeight;
    }

    // A jump from (startX, startY) toward (toX, toY), `length` px in `updates` updates, its picture
    // lifted up to `arcHeight` px at the middle. Nothing on the way stops it: the caller picks a
    // landing point the creature can stand on.
    public static Dash jump(double startX, double startY, double toX, double toY, double length, int updates,
                            double arcHeight) {
        return new Dash(startX, startY, toX, toY, length, length / Math.max(1, updates), arcHeight);
    }

    // True for a jump (Dash.jump), false for a run.
    public boolean isJump() {
        return arcHeight > 0;
    }

    // How high the creature's picture is drawn above its feet now (px): a sine of the share of the
    // length gone, 0 at both ends; always 0 for a run.
    public double getLift() {
        if (arcHeight <= 0 || length <= 0 || isOver()) {
            return 0;
        }
        double share = Math.max(0, Math.min(1, travelled / length));
        return Math.max(0, arcHeight * Math.sin(Math.PI * share));
    }

    // Where a jump from (fromX, fromY) toward (toX, toY), `length` px long, can land: that point if
    // the creature can stand there; else the farthest point the creature can stand on at least
    // `back` px nearer the start, checked every `every` px; -1 when there is none.
    public static double landingLength(Ground ground, double fromX, double fromY, double toX, double toY,
                                       double length, double radius, double back, double every) {
        double distance = Math.hypot(toX - fromX, toY - fromY);
        double dx = distance == 0 ? 1 : (toX - fromX) / distance;
        double dy = distance == 0 ? 0 : (toY - fromY) / distance;
        if (ground.canStandAt(fromX + dx * length, fromY + dy * length, radius)) {
            return length;
        }
        for (double along = length - back; along > 0; along -= every) {
            if (ground.canStandAt(fromX + dx * along, fromY + dy * along, radius)) {
                return along;
            }
        }
        return -1;
    }

    // How far along the line from (fromX, fromY) the creature can go before ground it can't
    // stand on, checked every `every` px, up to `limit` px.
    public static double openLength(Ground ground, double fromX, double fromY, double toX, double toY,
                                    double limit, double radius, double every) {
        double distance = Math.hypot(toX - fromX, toY - fromY);
        if (distance == 0) {
            return 0;
        }
        double dx = (toX - fromX) / distance;
        double dy = (toY - fromY) / distance;
        double open = 0;
        for (double along = every; along <= limit + 1e-9; along += every) {
            if (!ground.canStandAt(fromX + dx * along, fromY + dy * along, radius)) {
                return open;
            }
            open = along;
        }
        return limit;
    }

    // The move this update would make from where the creature stands: `speed` px along the line,
    // less at the end of the length; cut short at the last open point before ground it can't
    // stand on (a jump is never cut short: it passes over that ground).
    public Step next(Creature creature, Ground ground, double radius) {
        double step = Math.min(speed, length - travelled);
        double x = creature.getFeetX() + directionX * step;
        double y = creature.getFeetY() + directionY * step;
        if (isJump() || ground.canStandAt(x, y, radius)) {
            return new Step(x, y, false);
        }
        double open = 0;
        double closed = step;
        for (int i = 0; i < EDGE_SEARCHES; i++) {
            double middle = (open + closed) / 2;
            if (ground.canStandAt(creature.getFeetX() + directionX * middle, creature.getFeetY() + directionY * middle,
                    radius)) {
                open = middle;
            } else {
                closed = middle;
            }
        }
        return new Step(creature.getFeetX() + directionX * open, creature.getFeetY() + directionY * open, true);
    }

    // Makes the move: the creature is put there, in the run pose facing the line. The dash is over
    // once its length is run or the ground stopped it.
    public void take(Creature creature, Step step) {
        travelled += Math.hypot(step.x() - creature.getFeetX(), step.y() - creature.getFeetY());
        creature.placeAt(step.x(), step.y());
        creature.face(Facing.fromVector(directionX, directionY));
        creature.setState(Creature.State.WALK);
        updates++;
        if (step.stoppedByTerrain()) {
            end = End.TERRAIN;
        } else if (travelled >= length - 1e-9) {
            end = End.DISTANCE;
        }
    }

    // Ends the dash early (something in the way, a stun).
    public void stop(End why) {
        if (end == End.NONE) {
            end = why;
        }
    }

    public boolean isOver() {
        return end != End.NONE;
    }

    public End getEnd() {
        return end;
    }

    public double getTravelled() {
        return travelled;
    }

    public double getLength() {
        return length;
    }

    public double getSpeed() {
        return speed;
    }

    public int getUpdates() {
        return updates;
    }

    public double getStartX() {
        return startX;
    }

    public double getStartY() {
        return startY;
    }

    public double getDirectionX() {
        return directionX;
    }

    public double getDirectionY() {
        return directionY;
    }
}
