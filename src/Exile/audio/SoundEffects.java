package Exile.audio;

import Exile.GameFiles;
import Exile.items.Item;
import Exile.items.ItemBase;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

// The short sounds of the game (S03): a swing, a hit landing, a footstep, an item falling or
// picked up, a flask drunk, a click on the interface. Each event names a line of sfx.txt; a play
// only notes the event (the game thread never waits on audio): update, once per game update,
// starts what was asked during that update, one clip per event however often it was asked, and
// writes each into the event log. The clips are read and decoded once on the audio thread
// (AudioPlayer.preload) and played from memory. Without a sound device, or with a missing file,
// nothing is heard but the event is logged the same way.
public class SoundEffects {
    // Every effect plays at this share of full volume (the music has its own, Music.MASTER_VOLUME).
    public static final double MASTER_VOLUME = 0.7;
    // At most this many effects play at once; a new one past it takes the quietest one's place.
    public static final int MAX_VOICES = 8;
    // A sound far from the player is quieter: full up to NEAR, nothing from FAR on, a straight
    // line between (world pixels; unverified against the game, which publishes no curve).
    public static final double NEAR = 400;
    public static final double FAR = 1400;
    private static final int UPDATES_PER_SECOND = 60;

    // The game's effects, for the hooks in monsters, items and panels that have no way to the game
    // (null: none, as in the tests that build those classes alone).
    private static SoundEffects current;

    // One event as logged: the update it was started in, the clip, its gain (table gain x master
    // x distance), how many plays of it that update merged, and whether it was started.
    public record Event(int update, String eventId, String file, double gain, int count, boolean played,
                        String reason) {
        public String line() {
            return String.format(Locale.ROOT, "%d;%s;%s;%.3f;count %d;played %b%s", update, eventId, file, gain, count,
                    played, reason == null ? "" : " (" + reason + ")");
        }
    }

    // A clip playing: its event, gain and the update it ends in (counted in updates, so a run
    // without a device keeps the same voices as one with a device).
    private record Voice(Event event, AudioPlayer.Track track, int endUpdate) {
    }

    // The plays of one event asked in the current update.
    private static final class Request {
        int count;
        double gain;
    }

    private final SfxTable table;
    private final AudioPlayer audio;
    private final Map<String, Integer> clipUpdates = new HashMap<>();
    private final Map<String, String> missing = new HashMap<>();
    private final Map<String, String> lastFile = new HashMap<>();
    private final Map<String, Request> pending = new LinkedHashMap<>();
    private final List<Voice> voices = new ArrayList<>();
    private final List<Event> log = new ArrayList<>();
    private final Map<String, Integer> fired = new HashMap<>();
    private final Random random = new Random(71);
    private double listenerX;
    private double listenerY;
    private int updates;
    private boolean paused;
    private int dropped;
    private List<Asked> requests;

    public SoundEffects(SfxTable table, boolean deviceAllowed) {
        this.table = table;
        audio = new AudioPlayer(deviceAllowed);
        for (SfxTable.Line line : table.getLines()) {
            for (String file : line.files()) {
                String path = line.resourcePath(file);
                if (!GameFiles.exists(path)) {
                    missing.put(file, "missing file resources/" + path);
                    continue;
                }
                clipUpdates.put(file, clipUpdates(path));
                audio.preload(path);
            }
        }
    }

    // The game's effects: the table of resources/sfx.txt, on the machine's sound device.
    public static SoundEffects forGame() {
        return new SoundEffects(SfxTable.load(), true);
    }

    public static void setCurrent(SoundEffects effects) {
        current = effects;
    }

    // An event of the game, heard at full volume (the player's own sounds, the interface).
    public static void fire(String eventId) {
        if (current != null) {
            current.play(eventId);
        }
    }

    // An event at a place of the world: quieter the farther it is from the player.
    public static void fire(String eventId, double worldX, double worldY) {
        if (current != null) {
            current.play(eventId, worldX, worldY);
        }
    }

    // The event an item makes when it is picked up: its T:itemvisualidentity InventorySoundEffect
    // (flasks FlaskLife1New / FlaskMana1New "Flask", skill gems "Gem", Scroll of Wisdom and Portal
    // Scroll "Scroll"); the other items fall back to the small drop sound.
    public static String pickUpSound(Item item) {
        if (item.getKind() == Item.Kind.FLASK) {
            return "flask";
        }
        if (item.getKind() == Item.Kind.GEM) {
            return "gem";
        }
        if (isScroll(item)) {
            return "scroll";
        }
        return "item_drop_small";
    }

    // The event an item makes landing on the ground: a gem its own, a currency stack the scroll's
    // or the coin's by type, a big item (three cells high or more) the large drop, the rest the small one.
    public static String dropSound(Item item) {
        if (item.getKind() == Item.Kind.GEM) {
            return "gem";
        }
        if (item.getBase().isCurrency()) {
            return isScroll(item) ? "scroll" : "gold_drop";
        }
        return item.getHeight() >= 3 ? "item_drop_large" : "item_drop_small";
    }

    private static boolean isScroll(Item item) {
        return item.getBase() == ItemBase.SCROLL_OF_WISDOM || item.getBase() == ItemBase.PORTAL_SCROLL;
    }

    // The clip's length in updates, from its WAV header (read once, when the table is loaded).
    private static int clipUpdates(String resourcePath) {
        try {
            java.net.URL url = SoundEffects.class.getClassLoader().getResource(resourcePath);
            javax.sound.sampled.AudioFileFormat header = javax.sound.sampled.AudioSystem.getAudioFileFormat(url);
            double seconds = header.getFrameLength() / header.getFormat().getFrameRate();
            return Math.max(1, (int) Math.ceil(seconds * UPDATES_PER_SECOND));
        } catch (Exception e) {
            return UPDATES_PER_SECOND;
        }
    }

    public void play(String eventId) {
        ask(eventId, 1);
    }

    public void play(String eventId, double worldX, double worldY) {
        ask(eventId, distanceFactor(Math.hypot(worldX - listenerX, worldY - listenerY)));
    }

    // The share of the volume left at that distance from the player.
    public static double distanceFactor(double distance) {
        if (distance <= NEAR) {
            return 1;
        }
        return Math.max(0, 1 - (distance - NEAR) / (FAR - NEAR));
    }

    // One play asked (test hook): the update it is started in, the event and its distance factor.
    public record Asked(int update, String eventId, double factor) {
    }

    // Test hook: the plays asked from now on are kept (null: not kept), to be asked again of
    // other effects (the run without a device) in the same order.
    public void recordRequests(boolean on) {
        requests = on ? new ArrayList<>() : null;
    }

    public List<Asked> getRequests() {
        return requests == null ? List.of() : List.copyOf(requests);
    }

    // A play at a distance factor already worked out (0-1).
    public void ask(String eventId, double factor) {
        if (paused) {
            return;
        }
        if (requests != null) {
            requests.add(new Asked(updates + 1, eventId, factor));
        }
        SfxTable.Line line = table.lineFor(eventId);
        double gain = (line == null ? 1 : line.gain()) * MASTER_VOLUME * factor;
        Request request = pending.computeIfAbsent(eventId, id -> new Request());
        request.count++;
        request.gain = Math.max(request.gain, gain);
    }

    // Where the player is (the sounds' distances are measured from there).
    public void setListener(double x, double y) {
        listenerX = x;
        listenerY = y;
    }

    // One game update: what ended is let go, then what was asked this update starts, the
    // loudest first, each event once.
    public void update() {
        updates++;
        if (paused) {
            // The voices wait with the game: their end moves on by the paused update.
            voices.replaceAll(voice -> new Voice(voice.event(), voice.track(), voice.endUpdate() + 1));
            return;
        }
        for (int i = voices.size() - 1; i >= 0; i--) {
            Voice voice = voices.get(i);
            if (voice.endUpdate() <= updates) {
                voice.track().stop();
                voices.remove(i);
            }
        }
        if (pending.isEmpty()) {
            return;
        }
        List<Map.Entry<String, Request>> asked = new ArrayList<>(pending.entrySet());
        pending.clear();
        asked.sort((a, b) -> Double.compare(b.getValue().gain, a.getValue().gain));
        for (Map.Entry<String, Request> entry : asked) {
            start(entry.getKey(), entry.getValue());
        }
    }

    private void start(String eventId, Request request) {
        fired.merge(eventId, 1, Integer::sum);
        SfxTable.Line line = table.lineFor(eventId);
        if (line == null) {
            log.add(new Event(updates, eventId, "-", request.gain, request.count, false, "no line in sfx.txt"));
            return;
        }
        String file = pickFile(line);
        if (missing.containsKey(file)) {
            log.add(new Event(updates, eventId, file, request.gain, request.count, false, missing.get(file)));
            return;
        }
        if (request.gain <= 0) {
            log.add(new Event(updates, eventId, file, 0, request.count, false, "too far to be heard"));
            return;
        }
        if (voices.size() >= MAX_VOICES) {
            Voice quietest = voices.get(0);
            for (Voice voice : voices) {
                if (voice.event().gain() < quietest.event().gain()) {
                    quietest = voice;
                }
            }
            dropped++;
            if (quietest.event().gain() >= request.gain) {
                log.add(new Event(updates, eventId, file, request.gain, request.count, false, "dropped: "
                        + MAX_VOICES + " louder effects play"));
                return;
            }
            quietest.track().stop();
            voices.remove(quietest);
            log.add(new Event(updates, quietest.event().eventId(), quietest.event().file(), quietest.event().gain(), 0,
                    false, "dropped: the quietest of " + (MAX_VOICES + 1)));
        }
        Event event = new Event(updates, eventId, file, request.gain, request.count, true, null);
        AudioPlayer.Track track = audio.startClip(line.resourcePath(file), request.gain);
        voices.add(new Voice(event, track, updates + clipUpdates.getOrDefault(file, UPDATES_PER_SECOND)));
        log.add(event);
    }

    // One of the line's variants at random, not the one it played last (when it has several).
    private String pickFile(SfxTable.Line line) {
        List<String> files = line.files();
        if (files.size() == 1) {
            return files.get(0);
        }
        String last = lastFile.get(line.eventId());
        String file;
        do {
            file = files.get(random.nextInt(files.size()));
        } while (file.equals(last));
        lastFile.put(line.eventId(), file);
        return file;
    }

    // The Escape menu: nothing new is asked or started, the clips playing wait.
    public void setPaused(boolean paused) {
        if (this.paused == paused) {
            return;
        }
        this.paused = paused;
        if (paused) {
            pending.clear();
        }
        for (Voice voice : voices) {
            voice.track().setPaused(paused);
        }
    }

    public boolean isPaused() {
        return paused;
    }

    // Stops every clip and the audio thread.
    public void stop() {
        for (Voice voice : voices) {
            voice.track().stop();
        }
        voices.clear();
        audio.shutDown();
    }

    // Test hooks.

    // One line per logged event: "update;event id;file;gain;count n;played b (reason)".
    public List<String> getEventLog() {
        List<String> lines = new ArrayList<>();
        for (Event event : log) {
            lines.add(event.line());
        }
        return lines;
    }

    public List<Event> getEvents() {
        return List.copyOf(log);
    }

    // How many times the event was fired (merged per update), whether or not it could play.
    public int getFiredCount(String eventId) {
        return fired.getOrDefault(eventId, 0);
    }

    // Effects that lost their place to a louder one, or found no place.
    public int getDropped() {
        return dropped;
    }

    public int getVoicesPlaying() {
        return voices.size();
    }

    // The game updates counted so far (the log's update numbers).
    public int getUpdates() {
        return updates;
    }

    public boolean isDevicePresent() {
        return audio.isDevicePresent();
    }

    public boolean isDeviceKnown() {
        return audio.isDeviceKnown();
    }

    public SfxTable getTable() {
        return table;
    }

    public AudioPlayer getAudio() {
        return audio;
    }

    // Starts the log, the counts and the variant picks over (a scenario compares two runs).
    public void clearLog() {
        log.clear();
        fired.clear();
        lastFile.clear();
        random.setSeed(71);
        dropped = 0;
    }
}
