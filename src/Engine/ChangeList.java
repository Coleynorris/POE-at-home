package Engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

// A list of things in the world (monsters, projectiles, items on the ground) that can be
// changed while it is being walked through. During an update, add and remove only write
// down what is asked; apply, called once at the end of the update, does it, in the order
// asked. So a loop over items() never sees the list change under it (no
// ConcurrentModificationException), and a change asked in update N shows from update N+1.
public class ChangeList<T> {
    private record Change<T>(T item, boolean adding) {
    }

    private final List<T> live = new ArrayList<>();
    private final List<T> view = Collections.unmodifiableList(live);
    private final List<Change<T>> pending = new ArrayList<>();

    // Read-only: changes go through add / remove (or addNow / removeNow outside an update).
    public List<T> items() {
        return view;
    }

    public int size() {
        return live.size();
    }

    // Changes asked and not applied yet.
    public int pendingCount() {
        return pending.size();
    }

    // Added at the next apply().
    public void add(T item) {
        pending.add(new Change<>(item, true));
    }

    // Removed at the next apply(); stays in items() until then. Something not in the list
    // by then is ignored.
    public void remove(T item) {
        pending.add(new Change<>(item, false));
    }

    // Does the recorded changes, in order: an add then a remove of the same item leaves it out.
    public void apply() {
        // Taken out first, so a change asked while applying waits for the next apply.
        List<Change<T>> changes = new ArrayList<>(pending);
        pending.clear();
        for (Change<T> change : changes) {
            if (change.adding()) {
                live.add(change.item());
            } else {
                live.remove(change.item());
            }
        }
    }

    // Immediate changes, only for code outside an update (building a zone, test set-up).
    public void addNow(T item) {
        live.add(item);
    }

    public void removeNow(T item) {
        live.remove(item);
    }

    public void removeNowIf(Predicate<T> test) {
        live.removeIf(test);
    }
}
