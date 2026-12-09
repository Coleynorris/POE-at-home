package scenarios;

import Exile.world.InstanceCache;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Plays several scenarios one after the other in one run. Each sees its own update
// count from 0; its game.stop() starts the next one (ExileGame.stop asks takeStop).
public class Sequence implements CaptureScenario {
    private final java.util.List<String> names;
    private final java.util.List<Supplier<CaptureScenario>> parts;
    private int index;
    private CaptureScenario current;
    private int start;
    private boolean inPart;
    // The instance cache one of the parts needs the game to use from the start, or null.
    private final InstanceCache cache;
    // The kit the game starts with (the first part's choice; a later part needing the
    // other kit gets a step that gives it).
    private boolean testingKit = true;
    // True: every part after the first also writes "AC8 regression <name>: ran to the
    // end, no exception" when it ends (a feature's scenario re-running the older ones).
    private boolean regressionLines;

    Sequence(java.util.List<String> names, java.util.List<Supplier<CaptureScenario>> parts) {
        this(names, parts, null);
    }

    Sequence(java.util.List<String> names, java.util.List<Supplier<CaptureScenario>> parts, InstanceCache cache) {
        this.names = names;
        this.parts = parts;
        this.cache = cache;
    }

    @Override
    public InstanceCache makeInstanceCache() {
        return cache;
    }

    Sequence startingWithRealKit() {
        testingKit = false;
        return this;
    }

    Sequence withRegressionLines() {
        regressionLines = true;
        return this;
    }

    @Override
    public boolean startsWithTestingKit() {
        return testingKit;
    }

    @Override
    public void update(ExileGame game, int updatesInZone) {
        if (current == null) {
            current = parts.get(index).get();
            start = Math.max(0, updatesInZone);
            ZoneScene zone = game.getCurrentZone();
            if (index == 0) {
                FrameCapture.note("=== " + names.get(0) + " (first of " + names + " in one run) ===");
            }
            if (index > 0 && zone != null) {
                // Each part starts where a run of its own would: at the area's spawn.
                ZoneMap map = zone.getInstance().getMap();
                game.getPlayer().placeAt(map.getSpawnX(), map.getSpawnY());
                FrameCapture.note("=== " + names.get(index) + " (same run, after " + names.get(index - 1)
                        + "; player back at the spawn) ===");
            }
        }
        if (updatesInZone < 0) {
            // A part travelled (the loading screen): the game counts from 0 again.
            start = 0;
        }
        inPart = true;
        try {
            current.update(game, updatesInZone < 0 ? -1 : updatesInZone - start);
        } catch (RuntimeException e) {
            // Shown in the notes; the run still ends on it, as it would without a sequence.
            FrameCapture.note("=== " + names.get(index) + " threw " + e + " ===");
            throw e;
        } finally {
            inPart = false;
        }
    }

    @Override
    public boolean takeStop() {
        // Only a part's own stop goes on; the safety stop or Escape still end the run.
        if (!inPart) {
            return false;
        }
        // Any exception in a part would have ended the run before its own stop.
        FrameCapture.note("=== " + names.get(index) + " done: exceptions = 0 ===");
        if (regressionLines && index > 0) {
            FrameCapture.note("AC8 regression " + names.get(index) + ": ran to the end, no exception");
        }
        if (index == parts.size() - 1) {
            return false;
        }
        index++;
        current = null;
        return true;
    }
}
