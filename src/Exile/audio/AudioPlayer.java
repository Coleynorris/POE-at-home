package Exile.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// The small audio engine: plays WAV files from the resources folder through javax.sound.sampled,
// each on its own output line, all fed by one background thread. The game thread only sets each
// track's gain, pause and stop: opening a line, reading the file and writing samples happen on the
// audio thread, so the game never waits on audio. Without a sound device (none on the machine, Java
// refuses one, or it is switched off) the thread still reads each track at its own speed, so a
// track's position and end behave the same; nothing is heard. Later sound effects (S03) use it too.
public final class AudioPlayer {
    // Set to "none" to play without a device (capture runs check the bookkeeping is the same).
    public static final String DEVICE_PROPERTY = "audio.device";
    // Set to "true" to keep the device and every line open but write silence (capture runs pass it,
    // so tests aren't heard while the device path, positions, gains and events stay the same).
    public static final String MUTE_PROPERTY = "audio.mute";
    private static final boolean MUTED = Boolean.getBoolean(MUTE_PROPERTY);
    // Samples are written in pieces this long; the line holds a quarter of a second ahead, so a
    // gain change or a pause is heard within about that time.
    private static final int CHUNK_FRAMES = 1024;
    private static final double LINE_BUFFER_SECONDS = 0.25;
    private static final long IDLE_SLEEP_MILLIS = 5;

    private final boolean deviceAllowed;
    private final List<Track> tracks = new CopyOnWriteArrayList<>();
    // Short clips (the sound effects, S03): each file is read and decoded once, on the audio
    // thread, and kept in memory; every play of it reads from there.
    private final java.util.Map<String, Clip> clips = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Queue<String> clipsToLoad = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final List<String> clipLoads = new CopyOnWriteArrayList<>();

    // A clip in memory: its 16-bit samples and their format.
    private record Clip(byte[] data, AudioFormat format) {
    }
    // Null until the audio thread has tried to open a line.
    private volatile Boolean devicePresent;
    private volatile boolean running = true;
    private final Thread thread;

    public AudioPlayer(boolean deviceAllowed) {
        this.deviceAllowed = deviceAllowed && !"none".equalsIgnoreCase(System.getProperty(DEVICE_PROPERTY, ""));
        thread = new Thread(this::run, "audio");
        thread.setDaemon(true);
        thread.start();
    }

    // Starts a track (silent until its gain is raised); the audio thread opens it.
    public Track start(String resourcePath, boolean loop) {
        Track track = new Track(resourcePath, loop);
        tracks.add(track);
        return track;
    }

    // Plays a short clip once from memory (loaded there first if it isn't yet).
    public Track startClip(String resourcePath, double gain) {
        Track track = new Track(resourcePath, false);
        track.clip = true;
        track.setGain(gain);
        tracks.add(track);
        return track;
    }

    // Asks the audio thread to load a clip into memory before its first play.
    public void preload(String resourcePath) {
        clipsToLoad.add(resourcePath);
    }

    // Test hooks: whether a clip is in memory, and one line per clip load (file, thread, time).
    public boolean isClipLoaded(String resourcePath) {
        return clips.containsKey(resourcePath);
    }

    public List<String> getClipLoads() {
        return List.copyOf(clipLoads);
    }

    // A track that is never played (loads the class before the first real one is needed).
    static Track idleTrack() {
        return new Track("", false);
    }

    // True once a line could be opened; false when there is no device (or it was switched off), and
    // also before the audio thread's first try. Never waits: see isDeviceKnown.
    public boolean isDevicePresent() {
        return Boolean.TRUE.equals(devicePresent);
    }

    // True once the audio thread has tried to open a line (its first action), so isDevicePresent is final.
    public boolean isDeviceKnown() {
        return devicePresent != null;
    }

    // Stops every track and the thread.
    public void shutDown() {
        for (Track track : tracks) {
            track.stop();
        }
        running = false;
    }

    // One playing file. Gain, pause and stop are set by the game; the rest is kept by the audio thread.
    public static final class Track {
        private final String resourcePath;
        private final boolean loop;
        // Played from the clip memory rather than read from the file.
        private volatile boolean clip;
        private volatile double gain;
        private volatile boolean paused;
        private volatile boolean stopped;
        private volatile boolean finished;
        private volatile String error;
        // Frames given out since the start of this pass through the file, and the rate.
        private volatile long framesInPass;
        private volatile float rate;
        private volatile int loops;
        // The last wrap's time without samples (seconds), -1 before the first wrap.
        private volatile double lastLoopGap = -1;
        private volatile double lastReopenMillis;
        private volatile long firstSampleNanos;
        // Kept by the audio thread only.
        private AudioInputStream stream;
        private SourceDataLine line;
        private AudioFormat format;
        private boolean opened;
        private double appliedGain;
        private double credit;
        private long lastNanos;
        private long endNanos;

        private Track(String resourcePath, boolean loop) {
            this.resourcePath = resourcePath;
            this.loop = loop;
        }

        public void setGain(double gain) {
            this.gain = Math.max(0, Math.min(1, gain));
        }

        public void setPaused(boolean paused) {
            this.paused = paused;
        }

        public void stop() {
            stopped = true;
        }

        public String getResourcePath() {
            return resourcePath;
        }

        public boolean isLooping() {
            return loop;
        }

        public boolean isStopped() {
            return stopped;
        }

        // A track that doesn't loop reached its end, or its file couldn't be read.
        public boolean isFinished() {
            return finished;
        }

        public String getError() {
            return error;
        }

        // Seconds from the start of the file (back to 0 at each wrap of a looping track).
        public double getPositionSeconds() {
            return rate <= 0 ? 0 : framesInPass / (double) rate;
        }

        public int getLoops() {
            return loops;
        }

        public double getLastLoopGap() {
            return lastLoopGap;
        }

        public double getLastReopenMillis() {
            return lastReopenMillis;
        }

        // When its first samples went out (System.nanoTime), 0 before.
        public long getFirstSampleNanos() {
            return firstSampleNanos;
        }
    }

    private void run() {
        devicePresent = deviceAllowed && probeDevice();
        while (running) {
            for (String path = clipsToLoad.poll(); path != null; path = clipsToLoad.poll()) {
                try {
                    clip(path);
                } catch (IOException | RuntimeException e) {
                    System.out.println("Audio: clip " + path + " not loaded: " + e);
                }
            }
            for (Track track : tracks) {
                try {
                    if (track.stopped) {
                        close(track);
                        tracks.remove(track);
                    } else if (!track.finished) {
                        if (!track.opened) {
                            open(track);
                        }
                        feed(track);
                    }
                } catch (IOException | RuntimeException e) {
                    track.error = e.toString();
                    track.finished = true;
                    close(track);
                    System.out.println("Audio: " + track.resourcePath + " stopped: " + e);
                }
            }
            try {
                Thread.sleep(IDLE_SLEEP_MILLIS);
            } catch (InterruptedException e) {
                return;
            }
        }
        for (Track track : tracks) {
            close(track);
        }
    }

    // Opens and closes one line to see whether the machine has a device Java can play on.
    private static boolean probeDevice() {
        try {
            AudioFormat format = new AudioFormat(22050, 16, 2, true, false);
            SourceDataLine line = AudioSystem.getSourceDataLine(format);
            line.open(format);
            line.close();
            return true;
        } catch (Exception | LinkageError e) {
            System.out.println("Audio: no sound device (" + e + "); tracks run silent");
            return false;
        }
    }

    // The clip in memory, read and decoded now if it is not there yet (audio thread only).
    private Clip clip(String resourcePath) throws IOException {
        Clip clip = clips.get(resourcePath);
        if (clip != null) {
            return clip;
        }
        long start = System.nanoTime();
        try (AudioInputStream stream = openStream(resourcePath)) {
            clip = new Clip(stream.readAllBytes(), stream.getFormat());
        }
        clips.put(resourcePath, clip);
        clipLoads.add(String.format(java.util.Locale.ROOT, "%s loaded on thread \"%s\" in %.2f ms (%d bytes of samples)",
                resourcePath, Thread.currentThread().getName(), (System.nanoTime() - start) / 1e6, clip.data().length));
        return clip;
    }

    private void open(Track track) throws IOException {
        track.opened = true;
        if (track.clip) {
            Clip clip = clip(track.resourcePath);
            track.stream = new AudioInputStream(new java.io.ByteArrayInputStream(clip.data()), clip.format(),
                    clip.data().length / clip.format().getFrameSize());
        } else {
            track.stream = openStream(track.resourcePath);
        }
        track.format = track.stream.getFormat();
        track.rate = track.format.getFrameRate();
        track.lastNanos = System.nanoTime();
        if (Boolean.TRUE.equals(devicePresent)) {
            try {
                SourceDataLine line = AudioSystem.getSourceDataLine(track.format);
                int frameSize = track.format.getFrameSize();
                int buffer = (int) (track.rate * LINE_BUFFER_SECONDS) * frameSize;
                line.open(track.format, buffer);
                line.start();
                track.line = line;
            } catch (Exception | LinkageError e) {
                System.out.println("Audio: no line for " + track.resourcePath + " (" + e + "); it runs silent");
            }
        }
    }

    // The file as 16-bit signed little-endian PCM (the format the gain is applied in).
    private static AudioInputStream openStream(String resourcePath) throws IOException {
        URL url = AudioPlayer.class.getClassLoader().getResource(resourcePath);
        if (url == null) {
            throw new IOException("missing track " + resourcePath);
        }
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(url);
            AudioFormat from = stream.getFormat();
            if (from.getEncoding() == AudioFormat.Encoding.PCM_SIGNED && from.getSampleSizeInBits() == 16
                    && !from.isBigEndian()) {
                return stream;
            }
            AudioFormat to = new AudioFormat(from.getSampleRate(), 16, from.getChannels(), true, false);
            return AudioSystem.getAudioInputStream(to, stream);
        } catch (javax.sound.sampled.UnsupportedAudioFileException e) {
            throw new IOException("not a WAV Java can read: " + resourcePath, e);
        }
    }

    // Writes what the line has room for (or, without a line, what the time since the last feed
    // asks for), wrapping a looping track at its end.
    private void feed(Track track) throws IOException {
        long now = System.nanoTime();
        SourceDataLine line = track.line;
        if (track.paused) {
            if (line != null && line.isRunning()) {
                line.stop();
            }
            track.lastNanos = now;
            return;
        }
        if (line != null && !line.isRunning()) {
            line.start();
        }
        int frameSize = track.format.getFrameSize();
        long wanted;
        if (line != null) {
            wanted = line.available() / frameSize;
        } else {
            // A quarter of a second at most, as a line would hold.
            track.credit = Math.min(track.credit + (now - track.lastNanos) / 1e9 * track.rate,
                    track.rate * LINE_BUFFER_SECONDS + CHUNK_FRAMES);
            wanted = (long) track.credit;
        }
        track.lastNanos = now;
        byte[] buffer = new byte[CHUNK_FRAMES * frameSize];
        while (wanted > 0 && !track.stopped) {
            int frames = (int) Math.min(wanted, CHUNK_FRAMES);
            int bytes = readFully(track.stream, buffer, frames * frameSize);
            int got = bytes / frameSize;
            if (got == 0) {
                if (!track.loop) {
                    // Finished once the line has played what it still held (a second at most).
                    if (track.endNanos == 0) {
                        track.endNanos = now;
                    }
                    track.finished = line == null || line.available() >= line.getBufferSize()
                            || now - track.endNanos > 1_000_000_000L;
                    return;
                }
                wrap(track, line, frameSize);
                continue;
            }
            if (track.firstSampleNanos == 0) {
                track.firstSampleNanos = System.nanoTime();
            }
            double target = track.gain;
            if (line != null) {
                // Muted, the samples are scaled to silence on the way out; the track's own gain is kept.
                applyGain(buffer, got, track.format.getChannels(), MUTED ? 0 : track.appliedGain, MUTED ? 0 : target);
                line.write(buffer, 0, got * frameSize);
            }
            track.appliedGain = target;
            track.framesInPass += got;
            track.credit -= got;
            wanted -= got;
        }
    }

    // Starts the file over. The time without samples is how long reopening took beyond what the
    // line still had to play.
    private static void wrap(Track track, SourceDataLine line, int frameSize) throws IOException {
        long start = System.nanoTime();
        double queued = line == null ? 0
                : (line.getBufferSize() - line.available()) / (double) frameSize / track.rate;
        track.stream.close();
        track.stream = openStream(track.resourcePath);
        double reopen = (System.nanoTime() - start) / 1e9;
        track.lastReopenMillis = reopen * 1000;
        track.lastLoopGap = Math.max(0, reopen - queued);
        track.framesInPass = 0;
        track.loops++;
    }

    private static int readFully(AudioInputStream stream, byte[] buffer, int length) throws IOException {
        int total = 0;
        while (total < length) {
            int read = stream.read(buffer, total, length - total);
            if (read < 0) {
                break;
            }
            total += read;
        }
        return total;
    }

    // Scales 16-bit little-endian samples by a gain going from one value to the next over the
    // piece (no step heard when a fade moves it).
    private static void applyGain(byte[] buffer, int frames, int channels, double from, double to) {
        for (int frame = 0; frame < frames; frame++) {
            double gain = from + (to - from) * frame / frames;
            for (int channel = 0; channel < channels; channel++) {
                int at = (frame * channels + channel) * 2;
                int sample = (short) ((buffer[at] & 0xFF) | (buffer[at + 1] << 8));
                int scaled = (int) Math.round(sample * gain);
                scaled = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, scaled));
                buffer[at] = (byte) scaled;
                buffer[at + 1] = (byte) (scaled >> 8);
            }
        }
    }

    private static void close(Track track) {
        try {
            if (track.line != null) {
                track.line.stop();
                track.line.flush();
                track.line.close();
                track.line = null;
            }
            if (track.stream != null) {
                track.stream.close();
                track.stream = null;
            }
        } catch (IOException | RuntimeException e) {
            System.out.println("Audio: closing " + track.resourcePath + ": " + e);
        }
    }
}
