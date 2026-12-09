package Exile.effects;

import Engine.Canvas;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The Decoy Totem's ground effect. The skill's effect file Metadata/Effects/Spells/warcry_new/decoytotem.ao
// (named in TODO F18; which effect the skill plays is not in a table row: unverified) plays, at time 0 of its
// "warcry" animation, decoytotem_circ.pet on the bone group "circ" and decoytotem_midline.pet on "midline".
// Both were exported by export_particles.py into resources/poe/skills/decoy_totem/decoy_totem_particles.txt.
// Every emitter there that can be drawn as a flat picture is played, as the file says, by a timed ParticlePlayer
// (each emitter starts at its `start` time and spreads its births over its emitter_duration):
// - decoytotem_circ.pet #0: shockwave_DXT5 arcs laid on the ground (XYLock), leaving the totem's feet all round
//   and turned along their flight, so together they make a widening circle; drawn under the creatures.
// Not played (logged by the capture scenario): decoytotem_circ.pet #1 (distortion), decoytotem_midline.pet #0
// (mesh and distortion), #1 and #2 (ring meshes, Art/Models/Effects/template_models/for_prtcls/ring1_nDS.fmt):
// the "line" of the effect file is only these meshes, so no line is drawn.
// The effect is a one-shot (`infinite 0`): it starts with the totem's rise and is over when its last particle
// dies; it is not looped over the totem's life.
public final class DecoyTotemArt {
    public static final String FOLDER = "poe/skills/decoy_totem/";
    public static final String PARTICLE_FILE = FOLDER + "decoy_totem_particles.txt";

    private static DecoyTotemArt loaded;
    // Test hook: false hides every totem's effect (the effect still runs), for a picture without it.
    private static boolean shown = true;

    private final ParticleFile file;
    private final ParticlePlayer player;
    private final List<ParticleFile.Emitter> notPlayed = new ArrayList<>();
    private final List<String> missing = new ArrayList<>();
    private int started;

    private DecoyTotemArt() {
        ParticleFile read = null;
        try {
            read = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.add(e.getMessage());
        }
        file = read;
        List<ParticleFile.Emitter> emitters = new ArrayList<>();
        List<ParticlePlayer.Look> looks = new ArrayList<>();
        if (file != null) {
            for (ParticleFile.Emitter emitter : file.getEmitters()) {
                // A mesh or a distortion can't be drawn as a flat picture.
                if (emitter.isMesh() || emitter.isDistortion()) {
                    notPlayed.add(emitter);
                    continue;
                }
                emitters.add(emitter);
                looks.add(ParticlePlayer.Look.FILE);
            }
        }
        player = new ParticlePlayer(FOLDER, emitters, looks, true);
        missing.addAll(player.getMissing());
    }

    // The art, loaded the first time it is asked for (Totem.prepare, under the loading screen) and kept.
    public static DecoyTotemArt get() {
        if (loaded == null) {
            loaded = new DecoyTotemArt();
        }
        return loaded;
    }

    // A new effect at a totem's feet; each totem gets the next seed, so the same game plays the same circles.
    public ParticlePlayer.Effect start(double feetX, double feetY) {
        started++;
        return startSeeded(feetX, feetY, 7919L * started);
    }

    // The same with a chosen seed (test hook: the same seed plays the same particles).
    public ParticlePlayer.Effect startSeeded(double feetX, double feetY, long seed) {
        return player.start(feetX, feetY, 0, seed);
    }

    // The flat (XYLock) emitters, under the creatures.
    public void drawGround(Canvas canvas, ParticlePlayer.Effect effect) {
        if (shown && effect != null && !effect.isOver()) {
            player.drawGround(canvas, effect);
        }
    }

    // The ones facing the camera, over the creatures (none in this file; kept so a newer export draws right).
    public void drawAir(Canvas canvas, ParticlePlayer.Effect effect) {
        if (shown && effect != null && !effect.isOver()) {
            player.drawAir(canvas, effect);
        }
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    public boolean isLoaded() {
        return file != null && missing.isEmpty() && !player.getEmitters().isEmpty();
    }

    // Test hooks: the file read, the player, the emitters left out, what could not be loaded.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer getPlayer() {
        return player;
    }

    public List<ParticleFile.Emitter> getNotPlayed() {
        return notPlayed;
    }

    public List<String> getMissing() {
        return missing;
    }

    // The effect drawn alone off screen at an age (updates), its centre in the middle of the probe: {lit pixels
    // (alpha over a tenth), the farthest lit pixel from the centre (px), across the lit part (px)}.
    public double[] measure(long seed, int age) {
        int side = 900;
        BufferedImage probe = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = probe.createGraphics();
        Canvas canvas = new Canvas(g, probe);
        ParticlePlayer.Effect effect = startSeeded(side / 2.0, side / 2.0, seed);
        effect.setAge(age);
        player.drawGround(canvas, effect);
        player.drawAir(canvas, effect);
        g.dispose();
        int lit = 0;
        double far = 0;
        int left = side;
        int right = -1;
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                if ((probe.getRGB(x, y) >>> 24) > 25) {
                    lit++;
                    far = Math.max(far, Math.hypot(x - side / 2.0, y - side / 2.0));
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
            }
        }
        return new double[]{lit, far, right < 0 ? 0 : right - left + 1};
    }
}
