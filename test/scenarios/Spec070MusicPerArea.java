package scenarios;

import Exile.audio.AudioPlayer;
import Exile.tools.FmodBank;
import Exile.audio.Music;
import Exile.tools.MusicExtractor;
import Exile.audio.MusicTable;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import static scenarios.ScenarioSupport.describeWav;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 070-music-per-area:
// Play the area's music, with a cross-fade when the zone changes.
public final class Spec070MusicPerArea {
    private Spec070MusicPerArea() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("music_extract_check", MusicExtractCheck::new);
        registry.register("music_areas", MusicAreas::new);
        registry.register("music_frame_time", MusicFrameTime::new);
    }

    // S02 (spec 070): the music. The game's tracks are in resources/poe/music (music_extract_check
    // makes them); the loop and play-once checks use two generated 6 s test tones, and the area checks
    // fall back to them only if the tracks are missing (resources/test/test_tone_*.wav, written here).
    static final String TONE_FOLDER = "test/";

    static final String TONE_LOW = "test_tone_low.wav";

    static final String TONE_HIGH = "test_tone_high.wav";

    static final double TONE_SECONDS = 6;

    // A clip area for the loop test and one that plays the other tone once (not looping).
    static final String LOOP_AREA = "test_loop";

    static final String ONCE_AREA = "test_once";

    // The music the scenarios play: the game's table when its tracks exist, else the same areas on
    // the test tones (the Strand low, the town high), with the two test lines either way.
    static MusicTable musicScenarioTable() {
        writeTestTones();
        MusicTable game = MusicTable.load();
        boolean real = true;
        for (MusicTable.Line line : game.getLines()) {
            real &= line.fileExists();
        }
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (!real) {
            for (MusicTable.Line line : game.getLines()) {
                String file = line.areaId().equals("1_1_town") ? TONE_HIGH : TONE_LOW;
                lines.add(line.areaId() + ";" + line.trackId() + ";" + file + ";" + line.loop());
            }
        }
        lines.add(LOOP_AREA + ";TestLoop;" + TONE_LOW + ";true");
        lines.add(ONCE_AREA + ";TestOnce;" + TONE_HIGH + ";false");
        MusicTable tones = MusicTable.parse(lines, TONE_FOLDER);
        return real ? MusicTable.join(game, tones) : tones;
    }

    // The two 6 s tones (220 Hz and 330 Hz, a whole number of waves so a loop has no click),
    // 22 050 Hz mono 16-bit, written once into resources/test.
    static void writeTestTones() {
        writeTone(TONE_LOW, 220);
        writeTone(TONE_HIGH, 330);
    }

    static void writeTone(String name, double hertz) {
        java.nio.file.Path path = java.nio.file.Paths.get("resources", "test", name);
        if (java.nio.file.Files.exists(path)) {
            return;
        }
        float rate = 22050;
        int frames = (int) (rate * TONE_SECONDS);
        byte[] data = new byte[frames * 2];
        for (int i = 0; i < frames; i++) {
            int sample = (int) Math.round(Math.sin(2 * Math.PI * hertz * i / rate) * 0.3 * Short.MAX_VALUE);
            data[2 * i] = (byte) sample;
            data[2 * i + 1] = (byte) (sample >> 8);
        }
        javax.sound.sampled.AudioFormat format = new javax.sound.sampled.AudioFormat(rate, 16, 1, true, false);
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(
                    new java.io.ByteArrayInputStream(data), format, frames),
                    javax.sound.sampled.AudioFileFormat.Type.WAVE, path.toFile());
            System.out.println("Wrote the test tone " + path + " (" + hertz + " Hz, " + TONE_SECONDS + " s)");
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Unable to write " + path, e);
        }
    }

    static String trackName(String track) {
        return track == null ? "none" : track;
    }

    // AC1: the three T:music rows in scope against the converted files in the repo.
    static class MusicExtractCheck implements CaptureScenario {
        // T:music rows (lookup.py music, 2026-11-28): row, Id, SoundFile, BankFile, the wav of music.txt, and
        // the bank's sample: the bank names its samples after T:music Name, r6 Act1_SandBeach "Coast" (the
        // file r4 shares) and r5 Act1_Encampment "Lioneye's Watch (A1)".
        private static final String[][] ROWS = {
                {"4", "Act1_TwilightStrand", "Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg", "Music1.bank",
                        "act1_twilight_strand.wav", "Coast"},
                {"5", "Act1_Encampment", "Audio/Music/Act1_Encampment/Act1_Encampment.ogg", "Music1.bank",
                        "act1_encampment.wav", "LioneyesWatch_A1"},
                {"6", "Act1_SandBeach", "Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg", "Music1.bank",
                        "act1_twilight_strand.wav", "Coast"}};
        // The WAVs at 22 050 Hz stereo: at 44 100 Hz the Strand's 244 s would be 43 MB (spec: 30 MB at most).
        private static final int WAV_RATE = 22050;

        private static void note(String text) {
            FrameCapture.note("music_extract_check: " + text);
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 30) {
                FmodBank bank = null;
                try {
                    bank = FmodBank.open("Music1.bank");
                    note("Music1.bank (FMOD/Desktop, read-only) " + bank.size() + " bytes, " + bank.getBlocks());
                    for (FmodBank.Sample sample : bank.getSamples()) {
                        note(String.format(java.util.Locale.ROOT, "bank sample %s: %s, %d Hz, %d ch, %d frames (%.1f s),"
                                        + " %d bytes, Vorbis setup CRC-32 %08x", sample.name, sample.codec, sample.rate,
                                sample.channels, sample.frames, sample.seconds(), sample.dataSize, sample.vorbisCrc));
                    }
                } catch (java.io.IOException | RuntimeException e) {
                    note("Music1.bank unreadable: " + e);
                }
                // The tracks are made once; a run with the WAVs in the repo only reads them back.
                java.util.Set<String> done = new java.util.HashSet<>();
                for (String[] row : ROWS) {
                    String path = MusicTable.MUSIC_FOLDER + row[4];
                    if (!done.add(row[4])) {
                        continue;
                    }
                    if (GameFiles.exists(path)) {
                        note(row[5] + ": resources/" + path + " already extracted, not made again");
                        continue;
                    }
                    java.util.List<String> lines = new java.util.ArrayList<>();
                    try {
                        MusicExtractor.Result result = MusicExtractor.extract(row[3], row[5],
                                java.nio.file.Paths.get("resources", "poe", "music", row[4]), WAV_RATE, lines);
                        for (String line : lines) {
                            note(row[5] + ": " + line);
                        }
                        note(String.format(java.util.Locale.ROOT, "extracted %s (%d Hz, %d ch, %.1f s): setup header %s,"
                                        + " %d packets (%d not decoded), peak %.3f, %d samples clipped; written %s at %d Hz,"
                                        + " %d bytes, in %.0f ms", result.sample(), result.rate(), result.channels(),
                                result.seconds(), result.setup(), result.packets(), result.badPackets(), result.peak(),
                                result.clipped(), result.wav(), result.wavRate(), result.bytes(), result.millis()));
                    } catch (java.io.IOException | RuntimeException e) {
                        for (String line : lines) {
                            note(row[5] + ": " + line);
                        }
                        note(row[5] + ": extraction failed: " + e);
                    }
                }
                boolean all = true;
                for (String[] row : ROWS) {
                    String path = MusicTable.MUSIC_FOLDER + row[4];
                    boolean inBank = bank != null && bank.find(row[5]) != null;
                    boolean written = GameFiles.exists(path);
                    all &= inBank && written;
                    note("AC1 T:music r" + row[0] + " " + row[1] + ": bank " + row[3] + ", SoundFile " + row[2]
                            + ", bank sample " + row[5] + ", found = " + inBank + ", converted file " + describeWav(path));
                }
                note("AC1 r4 and r6 name the same SoundFile (" + ROWS[0][2] + "), the same bank sample " + ROWS[0][5]
                        + " and the same wav " + ROWS[0][4] + ": same file = " + (ROWS[0][2].equals(ROWS[2][2])
                        && ROWS[0][5].equals(ROWS[2][5]) && ROWS[0][4].equals(ROWS[2][4])));
                note("extracted = " + all);
                MusicTable table = MusicTable.load();
                for (MusicTable.Line line : table.getLines()) {
                    FrameCapture.note("music_extract_check: music.txt " + line.areaId() + " -> " + line.trackId() + ", "
                            + line.file() + ", loop " + line.loop() + ", file exists = " + line.fileExists());
                }
                FrameCapture.request("music_extract_check");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        @Override
        public MusicTable musicTable() {
            writeTestTones();
            return null;
        }
    }

    // AC2-AC10 in one run: the table, the Strand's fade-in, the cross-fade into the town, the same
    // track kept, a change during a fade, the silent area, the loop and the end of a clip, the Escape
    // menu's pause, and the same volumes again without a sound device.
    static class MusicAreas extends AreaBannerScript {
        private static final java.util.Set<Integer> STRAND_POINTS = java.util.Set.of(0, 30, 60, 120);
        private static final java.util.Set<Integer> TOWN_POINTS = java.util.Set.of(0, 30, 60, 90, 120, 121);
        private String strandTrack;
        private String townTrack;
        // The arrival whose volumes are logged (its area and label), and the logged lines' numbers
        // (compared with the run without a device).
        private String sampleArea = STRAND;
        private String sampleLabel = "AC3";
        private final java.util.List<String> sampled = new java.util.ArrayList<>();
        // AC6: volumes watched each update for a jump.
        private boolean watching;
        private int watchedUpdates;
        private double lastStrand;
        private double lastTown;
        private double biggestJump;
        private double positionMark;
        private int loopStart;

        @Override
        protected String name() {
            return "music_areas";
        }

        @Override
        public MusicTable musicTable() {
            return musicScenarioTable();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            Music music = game.getMusic();
            if (current != null && sampleArea != null && sampleArea.equals(current.getArea().getId())) {
                java.util.Set<Integer> points = sampleLabel.equals("AC3") ? STRAND_POINTS : TOWN_POINTS;
                if (points.contains(updatesInZone)) {
                    sampleVolumes(game, music, updatesInZone);
                }
            }
            if (watching) {
                double strand = music.getVolume(strandTrack);
                double town = music.getVolume(townTrack);
                biggestJump = Math.max(biggestJump, Math.max(Math.abs(strand - lastStrand), Math.abs(town - lastTown)));
                lastStrand = strand;
                lastTown = town;
                watchedUpdates++;
            }
            super.update(game, updatesInZone);
        }

        // One logged point of a fade: the tracks and their volumes against the straight line.
        private void sampleVolumes(ExileGame game, Music music, int update) {
            if (strandTrack == null) {
                strandTrack = music.getTable().lineFor(STRAND).file();
                townTrack = music.getTable().lineFor(TOWN).file();
            }
            String line = volumesLine(sampleLabel, music, update, strandTrack, townTrack);
            sampled.add(line);
            FrameCapture.note("music_areas: " + line + ", device present " + music.isDevicePresent());
            if (sampleLabel.equals("AC3") && update == 120 || sampleLabel.equals("AC4") && update == 121) {
                sampleArea = null;
            }
        }

        // The numbers of one fade point (the same text with and without a device).
        static String volumesLine(String label, Music music, int update, String strandTrack, String townTrack) {
            double strand = music.getVolume(strandTrack);
            double town = music.getVolume(townTrack);
            double line = Math.min(1, update / (double) Music.FADE_UPDATES);
            boolean straight;
            String extra = "";
            if (label.equals("AC3")) {
                straight = Math.abs(strand - line) <= 0.1;
            } else {
                straight = Math.abs(town - line) <= 0.1 && Math.abs(strand - (1 - line)) <= 0.1;
                extra = String.format(java.util.Locale.ROOT, ", sum %.3f (0.9-1.1 = %b)", strand + town,
                        strand + town >= 0.9 && strand + town <= 1.1);
            }
            return String.format(java.util.Locale.ROOT, "%s update %d after arrival: current %s, fading out %s, Strand"
                            + " volume %.3f, town volume %.3f%s, within 0.1 of the straight line (%.3f) = %b, fade updates"
                            + " left %d", label, update, trackName(music.getCurrentTrack()),
                    trackName(music.getFadingOutTrack()), strand, town, extra, line, straight, music.getFadeUpdatesLeft());
        }

        private Music music() {
            return game.getMusic();
        }

        // Steps: the step runs that many updates after the one before (then() waits after its step).
        private void after(int updates, Runnable step) {
            then(updates - 1, () -> {
            });
            then(1, step);
        }

        @Override
        protected void script() {
            Music music = game.getMusic();
            // Waits (without blocking the game) for the audio thread's device try, so its value is final.
            thenWhen(music::isDeviceKnown, 1, () -> {
                // AC2: the game's own table as loaded from music.txt.
                MusicTable table = MusicTable.load();
                note("AC2 music.txt: " + table.getLines().size() + " active lines (2 = " + (table.getLines().size() == 2)
                        + "), " + table.getSkipped() + " comment or blank lines skipped (at least 14 = "
                        + (table.getSkipped() >= 14) + ")");
                boolean exist = true;
                for (MusicTable.Line line : table.getLines()) {
                    exist &= line.fileExists();
                    note("AC2 line: area " + line.areaId() + ", track " + line.trackId() + ", file " + line.file()
                            + ", loop " + line.loop() + (line.fileExists() ? ", file exists = true"
                            : ", file exists = false: missing track (run music_extract_check)"));
                }
                note("AC2 files exist = " + exist + (exist ? "" : "; this run plays the test tones instead: "
                        + describeWav(TONE_FOLDER + TONE_LOW, false) + " for the Strand, "
                        + describeWav(TONE_FOLDER + TONE_HIGH, false)
                        + " for the town"));
                note("master volume " + Music.MASTER_VOLUME + ", fade " + Music.FADE_UPDATES + " updates; device present = "
                        + music.isDevicePresent() + " (the machine's real value)");
                note("AC3 at update " + updatesNow + ": current " + trackName(music.getCurrentTrack()) + " (the Strand's = "
                        + music.getTable().lineFor(STRAND).file().equals(music.getCurrentTrack()) + "), fading out "
                        + trackName(music.getFadingOutTrack()) + ", playFor in ZoneScene.load took "
                        + String.format(java.util.Locale.ROOT, "%.3f ms", zone.getMusicNanos() / 1e6));
            });
            thenWhen(() -> updatesNow >= 60, 1, () -> {
                FrameCapture.request("music_strand");
                note("AC13 music_strand: the Strand " + (updatesNow) + " updates after the load; the HUD and the zone are"
                        + " drawn as before (the music draws nothing)");
            });
            // AC4: Hillock killed, through the gate into the town.
            thenWhen(() -> updatesNow >= 125, 1, () -> {
                killHillock();
                exit = exitTo(TOWN);
                sampleArea = TOWN;
                sampleLabel = "AC4";
            });
            then(5, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> inArea(TOWN), 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> inArea(TOWN) && updatesNow >= 122, 1, () -> note("AC4 at update 121 the old track is "
                    + trackName(music.getFadingOutTrack()) + " (none = " + (music.getFadingOutTrack() == null)
                    + "), fade updates left " + music.getFadeUpdatesLeft() + ", current " + trackName(music.getCurrentTrack())
                    + "; playFor in the town's load took " + String.format(java.util.Locale.ROOT, "%.3f ms",
                    zone.getMusicNanos() / 1e6)));
            // AC5: back to the Strand's kept instance, then playFor asked for the track already playing.
            then(1, () -> game.travelTo(STRAND));
            // With the 6 s test tone the mark waits until at least 1 s is left before the clip's end, so the
            // 30 updates (0.5 s) of the check can't hold a wrap; a real track is minutes long.
            thenWhen(() -> inArea(STRAND) && updatesNow >= 130 && (!TONE_LOW.equals(strandTrack)
                    || music.getPosition(strandTrack) < TONE_SECONDS - 1), 1, () -> {
                positionMark = music.getPosition(strandTrack);
                note(String.format(java.util.Locale.ROOT, "AC5 back on the Strand (cached instance), fade over: current %s"
                                + " at volume %.3f, position %.3f s; playFor(%s) for the track already playing",
                        trackName(music.getCurrentTrack()), music.getVolume(strandTrack), positionMark, STRAND));
                music.playFor(STRAND);
                note("AC5 fade started = " + music.didLastPlayStartFade() + ", current " + trackName(music.getCurrentTrack())
                        + ", fade updates left " + music.getFadeUpdatesLeft());
            });
            after(30, () -> {
                double after = music.getPosition(strandTrack);
                note(String.format(java.util.Locale.ROOT, "AC5 position before %.3f s, 30 updates later %.3f s: it kept"
                        + " growing (no jump back to 0) = %b", positionMark, after, after > positionMark));
            });
            // AC6: into the town again, and the Strand asked for 60 updates into the town's fade-in.
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> inArea(TOWN) && updatesNow >= 59, 1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 %d updates into the town's fade-in: town volume %.3f, Strand"
                                + " volume %.3f (about 0.5 and 0.5); playFor(%s) now", updatesNow + 1, music.getVolume(townTrack),
                        music.getVolume(strandTrack), STRAND));
                music.playFor(STRAND);
                lastStrand = music.getVolume(strandTrack);
                lastTown = music.getVolume(townTrack);
                note(String.format(java.util.Locale.ROOT, "AC6 right after: current %s at %.3f, fading out %s at %.3f, fade"
                                + " updates left %d", trackName(music.getCurrentTrack()), lastStrand,
                        trackName(music.getFadingOutTrack()), lastTown, music.getFadeUpdatesLeft()));
                watching = true;
                watchedUpdates = 0;
                biggestJump = 0;
            });
            for (int step : new int[]{30, 30, 30, 31}) {
                after(step, () -> note(String.format(java.util.Locale.ROOT, "AC6 %d updates later: Strand %.3f, town %.3f,"
                                + " fade updates left %d", watchedUpdates, music.getVolume(strandTrack),
                        music.getVolume(townTrack), music.getFadeUpdatesLeft())));
            }
            then(1, () -> {
                watching = false;
                note(String.format(java.util.Locale.ROOT, "AC6 over %d updates the biggest change between two updates was"
                                + " %.4f (no jump above 0.1 = %b); current %s, fading out %s", watchedUpdates, biggestJump,
                        biggestJump <= 0.1, trackName(music.getCurrentTrack()), trackName(music.getFadingOutTrack())));
            });
            // AC10: an area with no line fades the track out to silence.
            then(1, () -> {
                // The Mud Flats: no line in music.txt (The Coast got its line with its map, spec 148).
                music.playFor("1_1_3");
                note("AC10 playFor(1_1_3) (no line in music.txt): fade started = " + music.didLastPlayStartFade()
                        + ", current " + trackName(music.getCurrentTrack()) + ", fading out "
                        + trackName(music.getFadingOutTrack()));
            });
            after(60, () -> note(String.format(java.util.Locale.ROOT, "AC10 60 updates later: Strand volume %.3f, fading"
                    + " out %s", music.getVolume(strandTrack), trackName(music.getFadingOutTrack()))));
            after(61, () -> note("AC10 121 updates later: current " + trackName(music.getCurrentTrack()) + " (none = "
                    + (music.getCurrentTrack() == null) + "), fading out " + trackName(music.getFadingOutTrack())
                    + ", fade updates left " + music.getFadeUpdatesLeft()));
            // AC7: the 6 s clip on loop for 7 s of game time, then the other tone once.
            then(1, () -> {
                music.playFor(LOOP_AREA);
                loopStart = updatesNow;
                note("AC7 the clip " + trackName(music.getCurrentTrack()) + " (" + TONE_SECONDS + " s, loop) starts");
            });
            after(420, () -> {
                AudioPlayer.Track clip = music.getTrackHandle(TONE_LOW);
                double position = music.getPosition(TONE_LOW);
                note(String.format(java.util.Locale.ROOT, "AC7 %d updates (7 s of game time) later: position %.3f s, less"
                                + " than the clip's %.1f s (it wrapped) = %b, wraps %d, loop gap %.4f s (under 0.5 = %b), file"
                                + " reopened in %.2f ms", updatesNow - loopStart, position, TONE_SECONDS, position < TONE_SECONDS,
                        clip.getLoops(), clip.getLastLoopGap(), clip.getLastLoopGap() >= 0 && clip.getLastLoopGap() < 0.5,
                        clip.getLastReopenMillis()));
                music.playFor(ONCE_AREA);
                note("AC7 the other tone " + trackName(music.getCurrentTrack()) + " plays once (loop false)");
            });
            thenWhen(() -> music.getLastFinished() != null, 1, () -> note("AC7 " + (updatesNow - loopStart - 420)
                    + " updates later: finished = true (" + music.getLastFinished() + "), current "
                    + trackName(music.getCurrentTrack())));
            // AC8: the Escape menu pauses the music; the inventory doesn't.
            then(1, () -> music.playFor(TOWN));
            after(130, () -> note("AC8 the town's track plays: " + trackName(music.getCurrentTrack()) + ", position "
                    + String.format(java.util.Locale.ROOT, "%.3f s", music.getPosition(townTrack))));
            tapKey(java.awt.event.KeyEvent.VK_ESCAPE);
            then(1, () -> {
                positionMark = music.getPosition(townTrack);
                note(String.format(java.util.Locale.ROOT, "AC8 Escape menu open = %b, music paused = %b, position %.3f s,"
                                + " volume %.3f", zone.getEscapeMenu().isOpen(), music.isPaused(), positionMark,
                        music.getVolume(townTrack)));
            });
            after(60, () -> {
                double after = music.getPosition(townTrack);
                note(String.format(java.util.Locale.ROOT, "AC8 60 updates with the menu open: position %.3f s (moved %.3f,"
                                + " within 0.1 = %b), volume %.3f", after, after - positionMark,
                        Math.abs(after - positionMark) <= 0.1, music.getVolume(townTrack)));
            });
            tapKey(java.awt.event.KeyEvent.VK_ESCAPE);
            then(1, () -> {
                positionMark = music.getPosition(townTrack);
                note("AC8 menu closed: open = " + zone.getEscapeMenu().isOpen() + ", paused = " + music.isPaused());
            });
            after(60, () -> {
                double after = music.getPosition(townTrack);
                note(String.format(java.util.Locale.ROOT, "AC8 60 updates after closing: position %.3f s (grew %.3f s,"
                        + " grows again = %b)", after, after - positionMark, after - positionMark > 0.5));
            });
            tapKey(java.awt.event.KeyEvent.VK_I);
            then(1, () -> {
                positionMark = music.getPosition(townTrack);
                note("AC8 inventory open = " + zone.isInventoryOpen() + ", paused = " + music.isPaused());
            });
            after(60, () -> {
                double after = music.getPosition(townTrack);
                note(String.format(java.util.Locale.ROOT, "AC8 60 updates with the inventory open: position grew %.3f s"
                        + " (about 1 s as without it = %b)", after - positionMark, after - positionMark > 0.5));
            });
            tapKey(java.awt.event.KeyEvent.VK_I);
            // AC9: the same fades on a music with the device forced absent.
            then(1, this::runWithoutDevice);
        }

        // AC9: a second music on the same table with no device: the Strand's fade-in and the
        // cross-fade into the town, updated by hand, give the same numbers as the run above.
        private void runWithoutDevice() {
            Music silent = new Music(music().getTable(), false);
            java.util.List<String> again = new java.util.ArrayList<>();
            boolean noException = true;
            try {
                silent.playFor(STRAND);
                for (int update = 0; update <= 121; update++) {
                    silent.update();
                    if (STRAND_POINTS.contains(update)) {
                        again.add(volumesLine("AC3", silent, update, strandTrack, townTrack));
                    }
                }
                silent.playFor(TOWN);
                for (int update = 0; update <= 121; update++) {
                    silent.update();
                    if (TOWN_POINTS.contains(update)) {
                        again.add(volumesLine("AC4", silent, update, strandTrack, townTrack));
                    }
                }
            } catch (RuntimeException e) {
                noException = false;
                note("AC9 exception: " + e + "  <-- WRONG");
            }
            for (String line : again) {
                note("AC9 no device: " + line);
            }
            note("AC9 device present = " + silent.isDevicePresent() + " (forced absent), ended without an exception = "
                    + noException + ", the same volumes as AC3 and AC4 = " + again.equals(sampled) + " (" + again.size()
                    + " points; the normal run's device present = " + music().isDevicePresent() + ")");
            silent.stop();
        }
    }

    // AC11: 300 updates of walking with a cross-fade through updates 60 to 180.
    static class MusicFrameTime extends AreaBannerScript {
        private static final int WALK_UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int walked;
        private boolean walking;
        private long firstLoadNanos = -1;

        @Override
        protected String name() {
            return "music_frame_time";
        }

        @Override
        public MusicTable musicTable() {
            return musicScenarioTable();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current != null && firstLoadNanos < 0) {
                firstLoadNanos = current.getMusicNanos();
            }
            if (current != null && walking) {
                frames.add(game.getLastFrameMillis());
                progress = MinimapExplored.followWay(current, game.getPlayer(), way, progress);
                walked++;
                Music music = game.getMusic();
                if (walked == 60) {
                    music.playFor(TOWN);
                    FrameCapture.note("music_frame_time: walk update 60: playFor(" + TOWN + ") starts the cross-fade to "
                            + music.getCurrentTrack() + " (its file is opened on the audio thread)");
                } else if (walked == 120 || walked == 181) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT, "music_frame_time: walk update %d: current %s"
                                    + " at %.3f, fading out %s, fade updates left %d", walked, music.getCurrentTrack(),
                            music.getVolume(music.getCurrentTrack()), trackName(music.getFadingOutTrack()),
                            music.getFadeUpdatesLeft()));
                }
                if (walked == WALK_UPDATES) {
                    walking = false;
                    game.getPlayer().stop();
                    current.walkTo(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
                }
            }
            super.update(game, updatesInZone);
        }

        @Override
        protected void script() {
            then(1, () -> {
                way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
                progress = 0;
                walking = true;
                note("walk starts on the Strand, current track " + game.getMusic().getCurrentTrack());
            });
            thenWhen(() -> !walking, 1, () -> {
                note(frameTimeSummary("AC11 frames of the 300-update walk", frames));
                note(frameLimits("AC11 walk with the cross-fade at updates 60-180", frames));
                note(String.format(java.util.Locale.ROOT, "AC11 ZoneScene.load spent %.3f ms in playFor (under 5 ms = %b);"
                        + " device present = %b", firstLoadNanos / 1e6, firstLoadNanos < 5_000_000,
                        game.getMusic().isDevicePresent()));
                FrameCapture.request("music_frame_time");
            });
        }
    }
}
