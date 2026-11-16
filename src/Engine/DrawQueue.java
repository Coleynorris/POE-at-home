package Engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Draws actors from the back of the scene to the front, so an actor standing
// lower on the screen hides the ones behind it.
// Each frame: add every visible actor, then call draw once.
public class DrawQueue {
    private final ArrayList<StaticActor> actors = new ArrayList<>();

    public void add(StaticActor actor) {
        actors.add(actor);
    }

    public void addAll(List<? extends StaticActor> actors) {
        this.actors.addAll(actors);
    }

    public void draw(Canvas canvas) {
        actors.sort(Comparator.comparingInt(StaticActor::getDepth));
        for (StaticActor actor : actors) {
            actor.draw(canvas);
        }
        actors.clear();
    }
}
