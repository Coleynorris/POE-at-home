package Exile.audio;

// The area's music (S02): each area plays the track its music.txt line names; a zone change
// cross-fades from the old track to the new one, and an area with no line fades to silence.
// Going to an area with the same track keeps it playing where it is. Fades count game updates
// (update is called once per game update), so they follow game time, not frame time.
public class Music {
    // The cross-fade's length: about 2 s (TODO S02; unverified against the game) at 60 updates a second.
    public static final int FADE_UPDATES = 120;
    // Every track plays at this share of full volume, leaving room for the sound effects (S03).
    public static final double MASTER_VOLUME = 0.5;

    // A track playing: its line of the table, its handle in the audio engine and its volume (0-1,
    // before the master volume).
    private static final class Playing {
        final MusicTable.Line line;
        final AudioPlayer.Track track;
        double volume;

        Playing(MusicTable.Line line, AudioPlayer.Track track) {
            this.line = line;
            this.track = track;
        }

        String name() {
            return line.file();
        }
    }

    private MusicTable table;
    private final AudioPlayer audio;
    private Playing current;
    private Playing fadingOut;
    // The fade going on: updates left, and the volumes it started from.
    private int fadeUpdatesLeft;
    private double currentFrom;
    private double fadingFrom;
    private boolean paused;
    private boolean lastFadeStarted;
    private String lastFinished;
    private long lastPlayForNanos;

    public Music(MusicTable table, boolean deviceAllowed) {
        this.table = table;
        audio = new AudioPlayer(deviceAllowed);
        lookUpFiles();
    }

    // The tracks' files are looked up once now (the first look into a resources folder takes
    // several ms), and the classes a track needs are loaded, so the zone loading's playFor stays short.
    private void lookUpFiles() {
        for (MusicTable.Line line : table.getLines()) {
            line.fileExists();
        }
        new Playing(null, AudioPlayer.idleTrack()).track.setGain(0);
    }

    // The game's music: the table of resources/music.txt, on the machine's sound device.
    public static Music forGame() {
        return new Music(MusicTable.load(), true);
    }

    // Plays the area's track: a cross-fade from what plays now, nothing when it already plays,
    // a fade to silence when the area has no line (or its file is missing). May be called from the
    // zone loader's thread: it only notes what to play; the audio thread opens the file.
    public synchronized void playFor(String areaId) {
        long start = System.nanoTime();
        MusicTable.Line line = table.lineFor(areaId);
        if (line != null && !line.fileExists()) {
            System.out.println("Music: missing track " + line.resourcePath() + " for " + areaId + " (" + line.trackId()
                    + "): the area stays silent");
            line = null;
        }
        String wanted = line == null ? null : line.file();
        lastFadeStarted = false;
        if (current != null && current.name().equals(wanted) || current == null && wanted == null) {
            lastPlayForNanos = System.nanoTime() - start;
            return;
        }
        Playing next;
        Playing out;
        if (fadingOut != null && fadingOut.name().equals(wanted)) {
            // Back to the track that was fading out: it rises again from where it is.
            next = fadingOut;
            out = current;
        } else {
            next = line == null ? null : new Playing(line, audio.start(line.resourcePath(), line.loop()));
            if (next != null) {
                next.track.setPaused(paused);
            }
            // Only one track fades out: the louder of the two playing now; the other stops.
            out = louder(current, fadingOut);
            Playing quieter = out == current ? fadingOut : current;
            if (quieter != null) {
                quieter.track.stop();
            }
        }
        current = next;
        fadingOut = out;
        currentFrom = current == null ? 0 : current.volume;
        fadingFrom = fadingOut == null ? 0 : fadingOut.volume;
        fadeUpdatesLeft = FADE_UPDATES;
        lastFadeStarted = true;
        pushGains();
        // Built by hand: a first string concatenation at a new place in the code costs about 1 ms.
        StringBuilder text = new StringBuilder("Music: ").append(areaId).append(" -> ");
        if (current == null) {
            text.append("silence");
        } else {
            text.append(current.line.trackId()).append(" (").append(current.name()).append(')');
        }
        if (fadingOut != null) {
            text.append(", fading out ").append(fadingOut.name());
        }
        System.out.println(text);
        lastPlayForNanos = System.nanoTime() - start;
    }

    private static Playing louder(Playing a, Playing b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return b.volume > a.volume ? b : a;
    }

    // One game update: the fade moves on (not while paused), a track that ended is let go.
    public synchronized void update() {
        if (current != null && current.track.isFinished()) {
            lastFinished = current.name();
            current.track.stop();
            current = null;
        }
        if (fadingOut != null && fadingOut.track.isFinished()) {
            fadingOut.track.stop();
            fadingOut = null;
        }
        if (paused || fadeUpdatesLeft == 0) {
            return;
        }
        fadeUpdatesLeft--;
        double done = 1 - fadeUpdatesLeft / (double) FADE_UPDATES;
        if (current != null) {
            current.volume = currentFrom + (1 - currentFrom) * done;
        }
        if (fadingOut != null) {
            fadingOut.volume = fadingFrom * (1 - done);
        }
        if (fadeUpdatesLeft == 0 && fadingOut != null) {
            fadingOut.track.stop();
            fadingOut = null;
        }
        pushGains();
    }

    private void pushGains() {
        if (current != null) {
            current.track.setGain(current.volume * MASTER_VOLUME);
        }
        if (fadingOut != null) {
            fadingOut.track.setGain(fadingOut.volume * MASTER_VOLUME);
        }
    }

    // The Escape menu pauses the music: volumes and positions are kept, the fade waits.
    public synchronized void setPaused(boolean paused) {
        if (this.paused == paused) {
            return;
        }
        this.paused = paused;
        for (Playing playing : new Playing[]{current, fadingOut}) {
            if (playing != null) {
                playing.track.setPaused(paused);
            }
        }
    }

    // Stops every track and the audio thread.
    public synchronized void stop() {
        current = null;
        fadingOut = null;
        fadeUpdatesLeft = 0;
        audio.shutDown();
    }

    // Test hooks.

    // The file of the track the area plays (or rises to), or null.
    public synchronized String getCurrentTrack() {
        return current == null ? null : current.name();
    }

    // The file of the track fading out, or null.
    public synchronized String getFadingOutTrack() {
        return fadingOut == null ? null : fadingOut.name();
    }

    // A track's volume (0-1, before the master volume); 0 when it doesn't play.
    public synchronized double getVolume(String track) {
        Playing playing = find(track);
        return playing == null ? 0 : playing.volume;
    }

    // A track's place in its file (seconds), or -1 when it doesn't play.
    public synchronized double getPosition(String track) {
        Playing playing = find(track);
        return playing == null ? -1 : playing.track.getPositionSeconds();
    }

    // The engine's handle of a playing track (its loops and wrap gap), or null.
    public synchronized AudioPlayer.Track getTrackHandle(String track) {
        Playing playing = find(track);
        return playing == null ? null : playing.track;
    }

    private Playing find(String track) {
        if (track == null) {
            return null;
        }
        if (current != null && current.name().equals(track)) {
            return current;
        }
        return fadingOut != null && fadingOut.name().equals(track) ? fadingOut : null;
    }

    public synchronized int getFadeUpdatesLeft() {
        return fadeUpdatesLeft;
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    // Whether the last playFor started a fade.
    public synchronized boolean didLastPlayStartFade() {
        return lastFadeStarted;
    }

    // The last track that ended by itself (not looping), or null.
    public synchronized String getLastFinished() {
        return lastFinished;
    }

    // Nanoseconds the last playFor took.
    public synchronized long getLastPlayForNanos() {
        return lastPlayForNanos;
    }

    // Never waits; false until the audio thread has tried the device (isDeviceKnown).
    public boolean isDevicePresent() {
        return audio.isDevicePresent();
    }

    public boolean isDeviceKnown() {
        return audio.isDeviceKnown();
    }

    public synchronized MusicTable getTable() {
        return table;
    }

    // Test hook: another table (the scenarios' test tones), from the next playFor on.
    public synchronized void useTable(MusicTable table) {
        this.table = table;
        lookUpFiles();
    }
}
