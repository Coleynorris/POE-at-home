package Exile.world;

import java.util.List;

// A way to a goal as a list of waypoints (from PathFinder), followed one after the other.
public class Route {
    // A waypoint counts as reached this close to it.
    private static final double REACHED = 10;

    private final List<double[]> waypoints;
    private double goalX;
    private double goalY;
    private int next;

    // goal: the point the route was asked for (it may end short of it).
    public Route(List<double[]> waypoints, double goalX, double goalY) {
        this.waypoints = waypoints;
        this.goalX = goalX;
        this.goalY = goalY;
    }

    // The waypoint to walk to from (x, y), or null when the route is done.
    public double[] next(double x, double y) {
        while (next < waypoints.size()
                && Math.hypot(waypoints.get(next)[0] - x, waypoints.get(next)[1] - y) <= REACHED) {
            next++;
        }
        return next < waypoints.size() ? waypoints.get(next) : null;
    }

    // Length of the way still to walk from (x, y).
    public double remaining(double x, double y) {
        double length = 0;
        for (int i = next; i < waypoints.size(); i++) {
            double[] point = waypoints.get(i);
            length += Math.hypot(point[0] - x, point[1] - y);
            x = point[0];
            y = point[1];
        }
        return length;
    }

    // True if the route was made for a goal within `tolerance` of (x, y).
    public boolean leadsTo(double x, double y, double tolerance) {
        return Math.hypot(goalX - x, goalY - y) <= tolerance;
    }

    // Moves the end of the route to a new goal if the route's last turn can see it in a
    // straight line: the same way around obstacles is kept (no switching sides while the
    // goal moves a little). Returns false if the route must be found again.
    public boolean retarget(PathFinder paths, double x, double y, double fromX, double fromY) {
        if (waypoints.isEmpty() || next >= waypoints.size()) {
            return false;
        }
        int last = waypoints.size() - 1;
        double[] turn = last > next ? waypoints.get(last - 1) : new double[]{fromX, fromY};
        if (!paths.isClear(turn[0], turn[1], x, y)) {
            return false;
        }
        waypoints.set(last, new double[]{x, y});
        goalX = x;
        goalY = y;
        return true;
    }

    public boolean isEmpty() {
        return waypoints.isEmpty();
    }
}
