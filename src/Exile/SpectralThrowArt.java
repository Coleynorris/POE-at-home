package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Spectral Throw's look, played from the game's own particle data (spec 112): spectral_throw_particles.txt, exported by
// export_particles.py from the two effect files of metadata/effects/spells/spectral_weapon_throw/, read by ParticleFile
// and played live by ParticlePlayer. The effect file that starts a block (its `start` line) says when it plays:
// - the flight, rig.ao (T:projectiles r94 Metadata/Projectiles/ThrownWeapon, AOFiles; the gem names its granted
//   effect ThrownWeapon, T:activeskills r367: the link is that name, UNVERIFIED): its emitters ride on the thrown
//   weapon from the update it leaves the hand until it vanishes at the player, out and back as one play. They sit on
//   the bone group `mid` of the effect's own skeleton (rig.ast, not read here): born at the weapon's point, the
//   weapon's height over its ground point;
// - the impact, spectralweaponthrow_impact.ao (T:miscanimated r271 ThrownWeaponMeleeImpact): at the feet of a monster
//   a thrown weapon hits, its emitters born at the height of their bone group's first socket on the impact's rig
//   (spectralweaponthrow.ast, read by EffectRig).
// Mesh and distortion emitters are listed as not drawn (Phase.add keeps the file's `unread` reason). Every number comes
// from the file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT. The pictures are drawn once at loading (warmUp()) so
// the first throw costs no frame.
public final class SpectralThrowArt {
    public static final String FOLDER = "poe/skills/spectral_throw/";
    public static final String PARTICLE_FILE = FOLDER + "spectral_throw_particles.txt";
    public static final String FLIGHT = "flight";
    public static final String IMPACT = "impact";
    public static final String FLIGHT_FILE = "rig.ao";
    public static final String IMPACT_FILE = "spectralweaponthrow_impact.ao";
    public static final String[] PICKED_BY = {
            "T:projectiles r94 Metadata/Projectiles/ThrownWeapon AOFiles = metadata/effects/spells/spectral_weapon_throw/"
                    + "rig.ao (LoopAnimationIds 1h_axe_throw); T:activeskills r367 GrantedEffect ThrownWeapon",
            "T:miscanimated r271 ThrownWeaponMeleeImpact AOFile = metadata/effects/spells/spectral_weapon_throw/"
                    + "spectralweaponthrow_impact.ao"};
    // Effect file -> the moment it plays.
    private static final Map<String, String> MOMENTS = Map.of(FLIGHT_FILE, FLIGHT, IMPACT_FILE, IMPACT);

    private static SpectralThrowArt loaded;
    // Test hook: false switches the effect off (only the weapon's picture is drawn), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    // Moment -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block -> how it was given to a moment (or why not), with its start lines, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> rigNotes = new ArrayList<>();
    private double warmUpMillis;

    private SpectralThrowArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        EffectRig impactRig = new EffectRig(FOLDER, IMPACT_FILE);
        rigNotes.addAll(impactRig.getLog());
        player = new ParticlePlayer(FOLDER);
        for (String moment : List.of(FLIGHT, IMPACT)) {
            phases.put(moment, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
                continue;
            }
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                String moment = MOMENTS.get(effect);
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (moment == null) {
                    lines.add("not played: started by " + effect + ", neither of the two files: " + line);
                    continue;
                }
                ParticlePlayer.Phase phase = phases.get(moment);
                // The flight's emitter is started once per weapon animation (1h_axe_throw ... 2h_sword_throw), each
                // at the same time on the same bone group: one play of it.
                if (phase.getSources().stream().anyMatch(s -> s.getBlock() == block)
                        || phase.getNotDrawn().containsKey(block)) {
                    lines.add("also: " + line);
                    continue;
                }
                int before = phase.getSources().size();
                phase.add(block, moment, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null,
                        block.number("locked_to_bone", 0) != 0);
                boolean played = phase.getSources().size() > before;
                if (played && moment.equals(IMPACT)) {
                    placeOnRig(phase.getSources().get(before), block, impactRig, start.time());
                }
                if (played && moment.equals(FLIGHT)) {
                    rigNotes.add(block.label() + ": bone group " + start.boneGroup() + " (" + block.text("bone", "")
                            + ") of rig.ao's skeleton, not read: born at the thrown weapon's point");
                }
                lines.add((played ? "played (" + moment + ")" : "not played (" + moment + "): "
                        + phase.getNotDrawn().get(block)) + ": " + line + (played ? " -> " + where(moment) : ""));
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    private static String where(String moment) {
        return moment.equals(FLIGHT) ? "on the thrown weapon from the update it leaves the hand until it vanishes"
                : "at the feet of a monster a thrown weapon hits, on the update of the hit";
    }

    // Born at its bone group's first socket (or bone) on the impact's rig, at the emitter's start time: that point's
    // height above the rig's root (the play's point, the monster's feet). Nothing when it is missing (born at the
    // point).
    private void placeOnRig(ParticlePlayer.Source source, ParticleFile.Emitter block, EffectRig rig, double seconds) {
        String[] bones = block.text("bone", "").trim().split("\\s+");
        if (!rig.isLoaded() || bones.length < 2 || !rig.has(bones[1])) {
            rigNotes.add(block.label() + ": its bone group's points not on the impact's rig: born at the feet");
            return;
        }
        double[] at = rig.point(bones[1], seconds);
        // The game's z points down: the point is -z above the rig's root.
        double up = -at[2];
        String name = String.format(Locale.ROOT, "%s at %s (%.2f, %.2f, %.2f) of bone group %s, %.2f units up, at %.2f s%s",
                block.type(), bones[1], at[0], at[1], at[2], bones[0], up, seconds,
                bones.length > 2 ? " (the group's other points " + String.join(", ", java.util.Arrays.asList(bones)
                        .subList(2, bones.length)) + ": the line to them not read)" : "");
        source.setShape(0, up, name);
        rigNotes.add(block.label() + ": " + name);
    }

    // Plays each moment once at loading, headless, on an off-screen picture of the screen's size (the emitters
    // stopped after their longest life, a moving flight moved along): the first draw of its pictures and blends would
    // otherwise land in the frame of the first throw. Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (ParticlePlayer.Phase phase : phases.values()) {
                if (phase.getSources().isEmpty()) {
                    continue;
                }
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                        0, 1);
                int stopAt = (int) Math.ceil(phase.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    if (update == stopAt) {
                        play.stop();
                    }
                    play.moveTo(Engine.Config.GAME_WIDTH / 2.0 + update, Engine.Config.GAME_HEIGHT / 2.0);
                    play.update();
                    play.draw(canvas, true);
                    play.draw(canvas, false);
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
    public static SpectralThrowArt get() {
        if (loaded == null) {
            loaded = new SpectralThrowArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a moment plays (the file read, a drawn emitter in it, the effect not off).
    public boolean plays(String moment) {
        ParticlePlayer.Phase phase = phases.get(moment);
        return shown && phase != null && !phase.getSources().isEmpty();
    }

    // A play of a moment at (x, y) on the ground, aimed at `angle`.
    public ParticlePlayer.Play start(String moment, double x, double y, double angle, long seed) {
        return phases.get(moment).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by moment), how each block was given, the rig's notes, what could not be
    // loaded, the warm-up time, the pictures held.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String moment) {
        return phases.get(moment);
    }

    public Map<ParticleFile.Emitter, List<String>> getGiven() {
        return given;
    }

    public List<String> getRigNotes() {
        return rigNotes;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase phase : phases.values()) {
            count += phase.countPictures();
        }
        return count;
    }
}
