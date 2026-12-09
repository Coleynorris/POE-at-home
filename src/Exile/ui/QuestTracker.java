package Exile.ui;

import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The quest tracker on the right of the HUD and the banner that tells a new objective (C07).
// It reads the quest flags and the quest log of C06 and adds no quest data: each listed quest
// shows its name and the Message of its current state. When the flags change it looks at
// every quest's state again (a state with no Message shows its map pin's text, see
// QuestLog.State.objective); a quest whose state's Order changed was "updated": its entry
// flashes, and a new state with a Message asks for a banner. The first look only remembers
// the states, so a loaded game or a zone entered never shows old news.
// Kept by the game session with the flags (InstanceCache), so it lasts from zone to zone.
// Time goes on in update(seconds), so a test can step the clock.
public class QuestTracker {
    public static final double FLASH_SECONDS = 1.5;
    // The banner fades in, stays and fades out (spec 025, unverified against the game).
    public static final double BANNER_FADE_IN = 0.3;
    public static final double BANNER_HOLD_UNTIL = 4.0;
    public static final double BANNER_FADE_OUT = 0.5;
    public static final double BANNER_SECONDS = BANNER_HOLD_UNTIL + BANNER_FADE_OUT;
    // Banners waiting behind the one shown; beyond that the oldest waiting one is dropped.
    public static final int MAX_QUEUED = 3;
    // Messages are wrapped to this width (UiText's 28 px font).
    public static final int MESSAGE_WIDTH = 360;

    // One entry: the quest's name and its message, wrapped (no lines: name only).
    public record Line(String questId, String name, String message, List<String> messageLines) {
    }

    public record Banner(String name, String message) {
    }

    private final QuestFlags flags;
    private final QuestLog log = QuestLog.get();
    // The flags' change count last looked at.
    private int seenChanges;
    // The Order of each quest's state at the last look (absent: no state).
    private final Map<String, Integer> orders = new HashMap<>();
    // Seconds of flash left per quest.
    private final Map<String, Double> flashes = new HashMap<>();
    private List<Line> lines = List.of();
    private final ArrayDeque<Banner> queued = new ArrayDeque<>();
    private Banner banner;
    private double bannerTime;
    private int bannersShown;
    private boolean visible = true;

    public QuestTracker(QuestFlags flags) {
        this.flags = flags;
        look(false);
    }

    // Moves time on by seconds: flashes and the banner run down, a flag change is looked
    // at, and a waiting banner starts when none shows.
    public void update(double seconds) {
        for (Map.Entry<String, Double> flash : new ArrayList<>(flashes.entrySet())) {
            double left = flash.getValue() - seconds;
            if (left <= 0) {
                flashes.remove(flash.getKey());
            } else {
                flash.setValue(left);
            }
        }
        if (banner != null) {
            bannerTime += seconds;
            if (bannerTime >= BANNER_SECONDS) {
                banner = null;
            }
        }
        if (flags.getChanges() != seenChanges) {
            look(true);
        }
        if (banner == null && !queued.isEmpty()) {
            start(queued.poll());
        }
    }

    // Works out every quest's state; announce: raise flashes and banners for the changes.
    private void look(boolean announce) {
        seenChanges = flags.getChanges();
        List<Line> listed = new ArrayList<>();
        List<String> started = new ArrayList<>();
        for (QuestLog.Quest quest : log.active(flags)) {
            started.add(quest.getId());
            QuestLog.State state = quest.currentState(flags);
            Integer before = orders.get(quest.getId());
            if (announce && (before == null || before != state.order())) {
                flashes.put(quest.getId(), FLASH_SECONDS);
                if (!state.message().isEmpty()) {
                    request(new Banner(quest.getName(), state.message()));
                }
            }
            orders.put(quest.getId(), state.order());
            // A finished quest leaves the tracker. Its line is the state's objective: the Message,
            // or the map pin's text of a state with none (QuestLog.State).
            if (state.order() != 0) {
                List<String> wrapped = state.objective().isEmpty() ? List.of()
                        : UiText.wrap(state.objective(), MESSAGE_WIDTH);
                listed.add(new Line(quest.getId(), quest.getName(), state.objective(), wrapped));
            }
        }
        // Quests with no state any more (flags taken away by a test) are forgotten.
        orders.keySet().retainAll(started);
        lines = Collections.unmodifiableList(listed);
    }

    // A banner starts at once when none shows; else it waits its turn.
    private void request(Banner request) {
        if (banner == null) {
            start(request);
            return;
        }
        if (queued.size() == MAX_QUEUED) {
            queued.poll();
        }
        queued.add(request);
    }

    // Test hook: asks for a banner with this text, as a quest's new state would.
    public void showBanner(String name, String message) {
        request(new Banner(name, message));
    }

    private void start(Banner next) {
        banner = next;
        bannerTime = 0;
        bannersShown++;
    }

    // The tracker's switch (V): hides or shows the list; banners still show.
    public void toggle() {
        visible = !visible;
    }

    public boolean isVisible() {
        return visible;
    }

    // The entries drawn, in order: Normal quests, then Optional ones, each in table order.
    public List<Line> getLines() {
        return lines;
    }

    // Seconds of flash left for a quest (0: none).
    public double flashLeft(String questId) {
        return flashes.getOrDefault(questId, 0.0);
    }

    // The banner shown now, or null.
    public Banner getBanner() {
        return banner;
    }

    // How see-through the banner is now: rising over the fade in, full until the hold ends,
    // then falling to 0 (0 when none shows).
    public double getBannerAlpha() {
        if (banner == null) {
            return 0;
        }
        if (bannerTime < BANNER_FADE_IN) {
            return bannerTime / BANNER_FADE_IN;
        }
        if (bannerTime < BANNER_HOLD_UNTIL) {
            return 1;
        }
        return Math.max(0, 1 - (bannerTime - BANNER_HOLD_UNTIL) / BANNER_FADE_OUT);
    }

    // Seconds since the banner shown now started.
    public double getBannerTime() {
        return banner == null ? 0 : bannerTime;
    }

    // Banners started so far (one counts when it starts, not when it is asked for).
    public int getBannersShown() {
        return bannersShown;
    }

    public int getQueued() {
        return queued.size();
    }

    // The banners waiting, oldest first.
    public List<Banner> getQueuedBanners() {
        return List.copyOf(queued);
    }
}
