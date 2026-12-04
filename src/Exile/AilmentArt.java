package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// The bleeding and poisoned looks on a monster, played from the game's own particle data (spec 109). The game gives each
// ailment a body effect through T:buffdefinitions -> T:buffvisuals:
// - bleeding: T:buffdefinitions r140 `bleeding` -> T:buffvisuals r145 `puncture`, EPKFiles1 rupturing_strike/epk/
//   standing.epk; r141 `bleeding_moving` -> r146 `puncture_moving`, .../walking.epk (the game switches to it while the
//   bleeding monster moves, the rule that triples the bleed);
// - poison: T:buffdefinitions r10 `poison` -> T:buffvisuals r11 `poison`, statusailments/poisoned_02.epk.
// The first entry of each EPKFiles1 list is taken (the small monsters' file: UNVERIFIED reading of the order and the
// folder names). export_particles.py wrote both start files of the bleed into poe/skills/bleed/bleed_particles.txt and
// the poison's into poe/skills/poison/poison_particles.txt; each block's `start` line names the .epk that plays it.
// Three postures, each played in two parts: the emitters the file marks `infinite 1` (steady, for as long as the
// ailment lasts) and the others (one-shot: played again each round, a round being the longest emitter_duration +
// lifetime of the part: UNVERIFIED reading of a one-shot file under a lasting buff). Distortion and mesh emitters are
// listed, not played. The .epk's bone group is not in the exported file (its `unread epk_feature` line): every play
// is at the monster's feet. Every number comes from the files, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
public final class AilmentArt {
    public static final int BLEED_STANDING = 0;
    public static final int BLEED_WALKING = 1;
    public static final int POISON = 2;
    public static final String[] NAMES = {"bleed standing", "bleed walking", "poison"};
    static final String BLEED_FOLDER = "poe/skills/bleed/";
    static final String POISON_FOLDER = "poe/skills/poison/";
    public static final String BLEED_FILE = BLEED_FOLDER + "bleed_particles.txt";
    public static final String POISON_FILE = POISON_FOLDER + "poison_particles.txt";
    // The .epk that starts each posture's emitters (the file's `start` lines name it).
    public static final String[] START_FILES = {"standing.epk", "walking.epk", "poisoned_02.epk"};
    public static final String[] PICKED_BY = {
            "T:buffdefinitions r140 bleeding -> T:buffvisuals r145 puncture EPKFiles1[0]",
            "T:buffdefinitions r141 bleeding_moving -> T:buffvisuals r146 puncture_moving EPKFiles1[0]",
            "T:buffdefinitions r10 poison -> T:buffvisuals r11 poison EPKFiles1[0]"};

    private static AilmentArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for it), for a picture without it.
    private static boolean shown = true;

    // [0] the bleed's file, [1] the poison's.
    private final ParticleFile[] files = new ParticleFile[2];
    private final ParticlePlayer[] players = new ParticlePlayer[2];
    private final ParticlePlayer.Phase[] steady = new ParticlePlayer.Phase[3];
    private final ParticlePlayer.Phase[] rounds = new ParticlePlayer.Phase[3];
    private final int[] roundUpdates = new int[3];
    // Each block -> how it was given to a part (or why not), with its start line, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> roundNotes = new ArrayList<>();
    private double warmUpMillis;

    private AilmentArt() {
        String[] paths = {BLEED_FILE, POISON_FILE};
        String[] folders = {BLEED_FOLDER, POISON_FOLDER};
        for (int f = 0; f < 2; f++) {
            try {
                files[f] = ParticleFile.load(paths[f]);
            } catch (RuntimeException e) {
                missing.put(paths[f], e.getMessage());
                continue;
            }
            players[f] = new ParticlePlayer(folders[f]);
        }
        for (int p = 0; p < 3; p++) {
            int f = p == POISON ? 1 : 0;
            if (files[f] == null) {
                continue;
            }
            steady[p] = players[f].newPhase();
            rounds[p] = players[f].newPhase();
            for (ParticleFile.Emitter block : files[f].getBlocks()) {
                give(block, p);
            }
            roundUpdates[p] = roundLength(p);
        }
        for (ParticlePlayer player : players) {
            if (player != null) {
                missing.putAll(player.getMissingTextures());
            }
        }
        warmUp();
    }

    // Gives a block to posture p's steady or one-shot part when one of its start lines names p's .epk.
    private void give(ParticleFile.Emitter block, int p) {
        List<String> lines = given.computeIfAbsent(block, b -> new ArrayList<>());
        if (block.starts().isEmpty() && p == POISON) {
            lines.add("not played: no start line");
        }
        for (ParticleFile.Start start : block.starts()) {
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            if (!effect.equals(START_FILES[p])) {
                continue;
            }
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            boolean infinite = block.number("infinite", 0) != 0;
            ParticlePlayer.Phase part = infinite ? steady[p] : rounds[p];
            if (part.getSources().stream().anyMatch(s -> s.getBlock() == block) || part.getNotDrawn().containsKey(block)) {
                lines.add("also: " + line);
                continue;
            }
            int before = part.getSources().size();
            boolean follows = block.number("locked_to_bone", 0) != 0 || block.number("locked_to_parent", 0) != 0;
            part.add(block, NAMES[p], 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follows);
            boolean played = part.getSources().size() > before;
            lines.add((played ? "played (" + NAMES[p] + ", " + (infinite ? "steady: infinite 1"
                    : "one-shot: infinite 0, played again each round") + ")"
                    : "not played (" + part.getNotDrawn().get(block) + ")") + ": " + line);
        }
    }

    // A one-shot part's round in updates: its longest start + emitter_duration + lifetime (0: no one-shot emitter).
    private int roundLength(int p) {
        double longest = 0;
        for (ParticlePlayer.Source source : rounds[p].getSources()) {
            longest = Math.max(longest, source.getStartTime() + ParticlePlayer.cycle(source));
        }
        if (longest <= 0) {
            return 0;
        }
        int updates = (int) Math.ceil(longest / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9);
        roundNotes.add(String.format(Locale.ROOT, "%s: one-shot part played again every %d updates (its longest start "
                + "+ emitter_duration + lifetime %.3f s; UNVERIFIED reading)", NAMES[p], updates, longest));
        return updates;
    }

    // Plays each posture once at loading, headless, on an off-screen picture of the screen's size (the emitters
    // stopped after their longest life): the first draw of its pictures and blends would otherwise land in the frame
    // of the first bleed or poison.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (int p = 0; p < 3; p++) {
                for (ParticlePlayer.Phase part : new ParticlePlayer.Phase[]{steady[p], rounds[p]}) {
                    if (part == null || part.getSources().isEmpty()) {
                        continue;
                    }
                    ParticlePlayer.Play play = part.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                            0, 1);
                    int stopAt = (int) Math.ceil(part.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE);
                    for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                        if (update == stopAt) {
                            play.stop();
                        }
                        play.update();
                        play.draw(canvas, true);
                        play.draw(canvas, false);
                    }
                }
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most (the other arts' value).
    private static final int WARM_UP_LIMIT = 120;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static AilmentArt get() {
        if (loaded == null) {
            loaded = new AilmentArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a posture plays (its file read, a drawn emitter in it, the effect not off).
    public boolean plays(int posture) {
        return shown && steady[posture] != null
                && (!steady[posture].getSources().isEmpty() || !rounds[posture].getSources().isEmpty());
    }

    // A posture's steady play at the monster's feet (x, y), emitting until it is stopped; null when it has none.
    public ParticlePlayer.Play startSteady(int posture, double x, double y, long seed) {
        return steady[posture].getSources().isEmpty() ? null : steady[posture].play(x, y, 0, seed);
    }

    // A posture's one-shot play (one round), or null when it has none.
    public ParticlePlayer.Play startRound(int posture, double x, double y, long seed) {
        return rounds[posture].getSources().isEmpty() ? null : rounds[posture].play(x, y, 0, seed);
    }

    public int getRoundUpdates(int posture) {
        return roundUpdates[posture];
    }

    // The longest a posture's particles live once its plays stop (s).
    public double longestLife(int posture) {
        if (steady[posture] == null) {
            return 0;
        }
        return Math.max(steady[posture].longestLife(), rounds[posture].longestLife());
    }

    // Test hooks: the files ([0] bleed, [1] poison), the parts, how each block was given, the rounds, what could not
    // be loaded, the warm-up time.
    public ParticleFile getFile(int posture) {
        return files[posture == POISON ? 1 : 0];
    }

    public ParticlePlayer.Phase getSteady(int posture) {
        return steady[posture];
    }

    public ParticlePlayer.Phase getRounds(int posture) {
        return rounds[posture];
    }

    public Map<ParticleFile.Emitter, List<String>> getGiven() {
        return given;
    }

    public List<String> getRoundNotes() {
        return roundNotes;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    public int countPictures() {
        int count = 0;
        for (int p = 0; p < 3; p++) {
            count += steady[p] == null ? 0 : steady[p].countPictures() + rounds[p].countPictures();
        }
        return count;
    }
}
