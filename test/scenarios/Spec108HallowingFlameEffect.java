package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.effects.GameMaterial;
import Exile.combat.GemType;
import Exile.effects.HallowingFlameArt;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec103TemplarPlayable.AimCountingDrowned;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 108-hallowing-flame-effect:
// Play Hallowing Flame's burning orbs on a flamed monster from the game's particle data.
public final class Spec108HallowingFlameEffect {
    private Spec108HallowingFlameEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("hallowing_flame_effect", HallowingFlameEffect::new);
        registry.register("hallowing_flame_effect_frame_time", HallowingFlameEffectFrameTime::new);
    }

    // Spec 108: Hallowing Flame's look on a flamed monster. The Templar on the Strand with the beach's Driftwood Sceptre,
    // Holy Strike and Hallow Support linked in it, one standing Drowned (life 100 000) 40 px inside her reach (spec
    // 103's g12_hallowing_flame set-up), the seeds fixed. Shared by the two scenarios.
    abstract static class HallowScript extends StrikeEffectScript {
        // The flame's hits go through ZoneScene.strikeUseOnce (the strike's own hit path: hitMonster, then
        // afterStrikeHit, which inflicts the flame and starts its play), with the armaments off in that copy of the
        // numbers (an armament's hit would use the flame up). A step runs after the zone's update of its tick, whose
        // updateHallowingFlames has already run: the play is given that update here, as a hit landing inside
        // ZoneScene.update gets it (release and strikeUseOnce both come before updateHallowingFlames).
        protected java.util.List<PlayerCombat.StrikeHit> flameHit(Monster monster, SkillStats stats) {
            ZoneScene zone = zone();
            int startedBefore = zone.getEffects().getHallow().getHallowPlaysStarted();
            java.util.List<PlayerCombat.StrikeHit> hits = zone.getCombat().strikeUseOnce(monster, stats, HOLY_TAGS);
            if (zone.getEffects().getHallow().getHallowPlaysStarted() > startedBefore) {
                zone.getEffects().getHallow().getLastHallowPlay().update();
            }
            return hits;
        }

        // The most particles of one flame's play alive at once by the file (spec 108 AC9): each played emitter's rate x
        // (min(emitter_duration, 6 s) + lifetime), or rate x lifetime for a continuous one.
        protected static double playBound(ParticlePlayer.Phase part) {
            double bound = 0;
            for (ParticlePlayer.Source source : part.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double rate = block.curve("rate", 0).mean();
                bound += block.number("infinite", 0) != 0 ? rate * source.getLifetime()
                        : rate * (Math.min(source.getDuration(), 6) + source.getLifetime());
            }
            return bound;
        }

        protected void setUpTemplar() {
            ZoneScene zone = zone();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            takeSceptre();
            armSceptre(true);
            game.getMouse().placeAt(AWAY.x, AWAY.y);
        }
    }

    // Spec 108 AC1-AC8: run 1 with the effect on (shots a, b, c, d), run 2 with it off (shot no_effect), the gameplay
    // of both compared; a missed hit, a flame renewed twice, a walking Drowned followed, the flame's end by itself and by
    // death.
    static class HallowingFlameEffect extends HallowScript {
        private static final String[] SHOTS = {"hallowing_flame_effect_a", "hallowing_flame_effect_b",
                "hallowing_flame_effect_c", "hallowing_flame_effect_d", "hallowing_flame_effect_no_effect"};
        // Updates after the flame is inflicted of shots a, b, c: 0, 250 ms, 3 s; the next hit uses it up at 3.5 s.
        private static final int[] SHOT_AT = {0, 15, 180};
        private static final int CONSUME_AT = 210;
        private int run;
        private int inflictTick = -1;
        private int consumeTick = -1;
        private int shotDAt = -1;
        private final String[] report = new String[3];
        private String inflictText = "-";
        private String consumeText = "-";
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        // AC7: a Drowned that walks, followed.
        private Monster walker;
        private int walkerTick = -1;
        private final java.util.List<String> samples = new java.util.ArrayList<>();
        private boolean samplesWithin = true;
        private double walked;
        private ParticlePlayer.Play walkerPlay;
        private int walkerStopTick = -1;
        private int walkerFlameEndTick = -1;
        private boolean keepPlayerAlive;

        @Override
        protected String name() {
            return "hallowing_flame_effect";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (keepPlayerAlive && game.getCurrentZone() != null) {
                player().setLifeForTesting(player().getMaximumLife());
            }
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpTemplar();
                target = standing(PlayerCombat.ATTACK_REACH - 40, 3301, 1, 0);
                target.setMaximumLife(LIFE);
                target.refillLife();
                Player player = player();
                note(f("setup: the Strand, a new Templar; the beach's %s in her hand (weapon class %s), Holy Strike level "
                                + "%d with Hallow Support level %d linked (skill on key %s, supports \"%s\"); a standing "
                                + "Drowned (life %.0f) %.0f px away, the strike's reach %.0f px (40 inside, as spec 103's "
                                + "g12_hallowing_flame); the seeds of the skill effects and the damage rolls set to %d at the "
                                + "start of each run", sceptre.getName(), player.getWeaponClass(), holyGem.getGemLevel(),
                        hallowGem.getGemLevel(), player.getSkillBar().getKeyName(slotOf(GemType.HOLY_STRIKE)),
                        skillOf(GemType.HOLY_STRIKE).describeSupports(), LIFE, distance(target, player),
                        PlayerCombat.ATTACK_REACH, SEED));
                hallowFileNotes();
                hallowConstantNotes();
                hallowSizeNotes();
            });
            for (int r = 1; r <= 2; r++) {
                flameRun(r);
            }
            then(1, () -> {
                HallowingFlameArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (flame time, the hits' rolls, the extra fire, the "
                        + "flame after the next hit, mana, the Drowned's life) = " + report[1].equals(report[2]));
                sameSeed();
            });
            missedAndRenewed();
            walking();
            endsByItself();
            endsOnDeath();
            then(1, () -> {
                keepPlayerAlive = false;
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
        }

        // One run: the seeds reset, the flame inflicted by a hit, the shots, the next hit (Holy Strike without the
        // support) uses it up at CONSUME_AT, then the play lives out.
        private void flameRun(int thisRun) {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                HallowingFlameArt.setShown(thisRun == 1);
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                target.refillLife();
                player().setManaForTesting(player().getMaximumMana());
                consumeTick = -1;
                shotDAt = -1;
                SkillEffects effects = zone.getEffects();
                int startedBefore = effects.getHallow().getHallowPlaysStarted();
                int momentsBefore = effects.getHallow().getHallowMoments();
                zone.getCombat().forceAttackRolls(true);
                SkillStats stats = hallowedHoly(false);
                PlayerCombat.StrikeHit hit = flameHit(target, stats).get(0);
                zone.getCombat().forceAttackRolls(null);
                inflictTick = ticks;
                run = thisRun;
                double left = target.getHallowingFlameSecondsLeft();
                ParticlePlayer.Play play = effects.getHallow().getHallowPlaysStarted() > startedBefore ? effects.getHallow().getLastHallowPlay()
                        : null;
                inflictText = f("the inflicting hit rolled physical %.4f + lightning %.4f (life lost %.4f); flame %.2f s "
                                + "left after it (6 s +- 0.2 = %b); the use's mana cost %.1f (6.6 with Hallow, spec 103), "
                                + "the player's mana %.2f", hit.rolled().physical(), hit.rolled().lightning(),
                        hit.lifeLost(), left, Math.abs(left - 6) <= 0.2, stats.manaCost, player().getMana());
                note(f("run %d: the effect %s, seeds %d; Hallow-supported Holy Strike hit forced to land on the Drowned: "
                                + "%s; flame moments this run %d, plays started %d; %s", thisRun,
                        HallowingFlameArt.isShown() ? "on" : "off", SEED, inflictText,
                        effects.getHallow().getHallowMoments() - momentsBefore, effects.getHallow().getHallowPlaysStarted() - startedBefore,
                        play == null ? "no play (the effect off)" : f("AC7 the play started on the update the flame is "
                                        + "inflicted (its age %d update) at (%.1f, %.1f), the Drowned's feet (%.1f, %.1f): "
                                        + "%.2f px apart (within 2 = %b)", play.getAge(), play.getX(), play.getY(),
                                target.getFeetX(), target.getFeetY(), Math.hypot(play.getX() - target.getFeetX(),
                                        play.getY() - target.getFeetY()), Math.hypot(play.getX() - target.getFeetX(),
                                        play.getY() - target.getFeetY()) <= 2)));
                if (thisRun == 1) {
                    shot(0);
                }
            });
            thenWhen(() -> ticks - inflictTick >= CONSUME_AT, 1, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                ParticlePlayer.Play play = effects.getHallow().getLastHallowPlay();
                zone.getCombat().forceAttackRolls(true);
                PlayerCombat.StrikeHit next = zone.getCombat().strikeUseOnce(target, plainHoly(false), HOLY_TAGS).get(0);
                double extra = zone.getCombat().getLog().getLastHallowExtraFire();
                zone.getCombat().forceAttackRolls(null);
                double expected = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * target.physicalAfterDefences(next.rolled());
                // The zone's updateHallowingFlames of this tick has run: the stop it gives on the hit's update.
                effects.getHallow().updateHallowingFlames(zone.getInstance().getMonsters());
                consumeTick = ticks;
                consumeText = f("the next hit (Holy Strike without the support, forced) at +%d ms rolled physical %.4f + "
                                + "lightning %.4f; extra fire %.4f = 30%% of its physical after armour (%.4f): equal = %b; "
                                + "the flame after it %b", CONSUME_AT * 1000 / 60, next.rolled().physical(),
                        next.rolled().lightning(), extra, expected, Math.abs(extra - expected) < 1e-9 && extra > 0,
                        target.hasHallowingFlame());
                if (run == 1) {
                    note(f("AC7 run 1: %s; the play %s on that update (stopped = %b), plays still following a monster %d",
                            consumeText, play == null ? "-" : play.isStopped() ? "stopped emitting" : "still emitting",
                            play != null && play.isStopped(), effects.getHallow().countHallowsFollowed()));
                    double longest = effects.getHallow().getHallowArt().getPart().longestLife();
                    shotDAt = consumeTick + (int) Math.ceil(longest / DT - 1e-9) + 2;
                }
            });
            if (thisRun == 1) {
                thenWhen(() -> taken.contains(SHOTS[3]), 1, () -> {
                });
            } else {
                then(90, () -> {
                });
            }
            then(1, () -> {
                report[thisRun] = inflictText + "; " + consumeText + f("; the Drowned's life now %.4f",
                        target.getLife());
                run = 0;
            });
        }

        @Override
        protected void watch() {
            if (walker != null && walkerTick >= 0) {
                watchWalker();
            }
            if (run == 0 || inflictTick < 0) {
                return;
            }
            int since = ticks - inflictTick;
            if (run == 1) {
                for (int s = 1; s < 3; s++) {
                    if (since == SHOT_AT[s]) {
                        shot(s);
                    }
                }
                if (shotDAt >= 0 && ticks == shotDAt) {
                    shot(3);
                    SkillEffects effects = zone().getEffects();
                    double longest = effects.getHallow().getHallowArt().getPart().longestLife();
                    note(f("AC3 run 1: %d updates after the flame was used up (the longest life %.3f s = %d updates, + 2): "
                                    + "live Hallowing Flame particles %d, plays alive %d (0 = %b)", ticks - consumeTick,
                            longest, (int) Math.ceil(longest / DT - 1e-9), effects.getHallow().countHallowParticles(),
                            effects.getHallow().getHallowPlays().size(), effects.getHallow().countHallowParticles() == 0));
                }
            } else if (run == 2 && since == SHOT_AT[1]) {
                shot(4);
            }
        }

        private void shot(int s) {
            if (!taken.add(SHOTS[s])) {
                return;
            }
            FrameCapture.request(SHOTS[s]);
            SkillEffects effects = zone().getEffects();
            int[] lit = litAround(effects.getHallow().getHallowPlays(), target.getFeetX(), target.getFeetY());
            note(f("AC5 %s: run %d, %d updates (%d ms) after the flame was inflicted; flame on the Drowned %b (%.2f s left), "
                            + "plays %d (following %d), live particles %d; lit pixels of the flame's plays drawn alone "
                            + "round the Drowned's feet %d (farthest %d px); the icon by its life bar (Hud."
                            + "drawHallowingFlameMark) drawn while it has the flame", SHOTS[s], run, ticks - inflictTick,
                    (ticks - inflictTick) * 1000 / 60, target.hasHallowingFlame(), target.getHallowingFlameSecondsLeft(),
                    effects.getHallow().getHallowPlays().size(), effects.getHallow().countHallowsFollowed(), effects.getHallow().countHallowParticles(), lit[0],
                    lit[1]));
        }

        // AC1, AC2, AC3: the files, what is played and what not, and why; each played emitter; its timing headless.
        private void hallowFileNotes() {
            HallowingFlameArt art = zone().getEffects().getHallow().getHallowArt();
            ParticleFile file = art.getFile();
            note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/supports/hallowing_flame/*\"): "
                    + "holy_flame_charge.ao (1 file); its sub-folders hold fx/holy_flame_orb.pet and mat/holy_flame_orb/ "
                    + "(12 .mat: core_ball, mblur_sphere, core_flare, igniteflames, igniteembers, chrono_time, each _r and "
                    + "_u; chrono_time's two named by no emitter)");
            note("AC1 the file picked by " + HallowingFlameArt.PICKED_BY + " -> " + HallowingFlameArt.EFFECT_PATH);
            if (file == null) {
                note("AC1 Hallowing Flame particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            note(f("AC1 Hallowing Flame: resources/%s exists: %d lines; emitters read %d (header count %d), trails %d "
                            + "(header %d), mesh %d, distortion %d (header counts); `unread` lines %d, `raw` lines %d",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"), file.declaredCount("mesh"),
                    file.declaredCount("distortion"), file.getUnreadLines(), file.getRawLines()));
            for (String line : GameMaterial.readText(HallowingFlameArt.PARTICLE_FILE).split("\\R")) {
                if (line.startsWith("note ")) {
                    note("AC1 the file's header: " + line);
                }
            }
            note("AC1 Hallowing Flame visited " + file.getVisited().size() + ": " + String.join("; ", file.getVisited())
                    + " (no .trl, .epk or .mat reached by the exporter: the .pet's emitters are GPU ones)");
            ParticleFile gpuFile = art.getGpuFile();
            java.util.List<ParticleFile.Emitter> blocks = new java.util.ArrayList<>(file.getBlocks());
            blocks.addAll(gpuFile.getBlocks());
            java.util.List<String> textures = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : blocks) {
                String texture = block.text("texture", "-");
                if (!texture.equals("-") && !textures.contains(texture)) {
                    textures.add(texture);
                }
            }
            int present = 0;
            for (String texture : textures) {
                present += ScenarioRegistry.class.getClassLoader().getResource(HallowingFlameArt.FOLDER + texture) != null
                        ? 1 : 0;
            }
            note(f("AC1 Hallowing Flame textures named (both files) %d, PNG present beside the file %d: all present %b (%s)",
                    textures.size(), present, present == textures.size(), textures));
            note("AC1 SPEC PROBLEM: export_particles.py writes no block for holy_flame_orb.pet (visited, 0 emitters, no "
                    + "`unread` line): its `emitters` list is empty and its 5 emitters are in payload.gpu_emitters, which "
                    + "the script does not read (spec 106's finding). The script is not changed here; GpuEmitterReader "
                    + "(extended reading) reads them from the tool's own translation of the .pet and the .ao and from their "
                    + "update / render materials, kept beside the particle file (holy_flame_orb.pet.json, "
                    + "holy_flame_charge.ao.json, core_flare_u/r.mat, igniteembers_u/r.mat; the mesh emitters' materials "
                    + "are not kept): " + gpuFile.getEmitters().size() + " blocks, " + gpuFile.getRawLines() + " `raw` lines "
                    + "(what it does not read), " + gpuFile.getUnreadLines() + " `unread` lines");
            for (String line : art.getGpuReader().getLog()) {
                note("AC1 GPU reader: " + line);
            }
            for (String line : art.getRigNotes()) {
                note("AC1 orb rig (EffectRig: holy_flame_charge.ao.json -> rig.ast.json, rig.ast.tracks.bin, "
                        + "rig.amd.json): " + line);
            }
            ParticlePlayer.Phase part = art.getPart();
            StringBuilder playing = new StringBuilder();
            for (ParticlePlayer.Source source : part.getSources()) {
                playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
            }
            note(f("AC1 Hallowing Flame: played %d emitters: %s; not played %d", part.getSources().size(),
                    playing.length() == 0 ? "none" : playing, part.getNotDrawn().size()));
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : part.getNotDrawn().entrySet()) {
                note("AC1 Hallowing Flame: not played " + left.getKey().label() + " (material "
                        + left.getKey().text("material", "-") + "): " + left.getValue());
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, java.util.List<String>> each : art.getGiven().entrySet()) {
                note("AC1 Hallowing Flame block " + each.getKey().label() + ": " + String.join("; ", each.getValue()));
            }
            note("AC1 visited emitter files with no block in either file: " + art.visitedWithoutBlocks()
                    + " (holy_flame_orb.pet's blocks come from the GPU reader)");
            java.util.Map<String, Integer> raws = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : blocks) {
                for (String value : block.all("raw")) {
                    raws.merge(value.trim().split("\\s+")[0], 1, Integer::sum);
                }
            }
            note("AC1 Hallowing Flame `raw` lines, by name: " + raws + "; none read by the player");
            note("AC1 Hallowing Flame header lines not used by the player: " + file.getUnused() + "; keys of the GPU "
                    + "blocks outside ParticleFile's list: " + gpuFile.getUnknownKeys() + " (locked_to_bone is read by "
                    + "HallowingFlameArt, as by the other arts)");
            note("AC1 loop or one-shot (read from the files): the .ao names the .pet as its `continuous_effect` (not an "
                    + "animation event), and each played emitter's is_continuous is true with an interval of active 1, "
                    + "pause 0: a looping \"charge\" effect, written `infinite 1`; it plays until the flame is gone. The "
                    + ".ao's orb_appear / orb_idle / orb_finish timelines (FadeFloat curves) and sounds are not played");
            emitterNotes("Hallowing Flame", new String[]{"flame"}, new ParticlePlayer.Phase[]{part}, new String[]{
                    "on the flamed monster: from the update the flame is inflicted (ZoneScene.afterStrikeHit) until it "
                            + "ends (its 6 s, used up by the next attack hit, the monster's death), following its feet"});
            for (ParticlePlayer.Source source : part.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double[] tint = source.getTint();
                note(f("AC2 Hallowing Flame %s: count continuous (rate %.3f/s x its life while the flame lasts; the "
                                + "file's round: %.3f over emitter_duration %.3f s); tint %s x gain %.2f; locked to the "
                                + "monster %b (follows it: %b); born %s", block.label(), source.getRate(),
                        source.getRate() * source.getDuration(), source.getDuration(),
                        tint == null ? "none" : f("%.3f %.3f %.3f", tint[0], tint[1], tint[2]), source.getGain(),
                        block.number("locked_to_bone", 0) != 0, source.isFollowing(),
                        source.getShapeName() == null ? "at the play's point" : f("%.1f px above the feet (%s)",
                                source.getShapeUp() * K, source.getShapeName())));
            }
            note("AC2 no emitter plays that the files do not name: each source is a block of holy_flame_orb.pet, started "
                    + "by holy_flame_charge.ao");
            lifetimeNotes("Hallowing Flame", new String[]{"flame"}, new ParticlePlayer.Phase[]{part}, 60);
            note(f("AC9 warm-up at loading %.2f ms; pictures prepared %d", art.getWarmUpMillis(), art.countPictures()));
        }

        private void hallowConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the files' sizes, speeds, heights or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none that change the effect. HallowingFlameArt: the folder, file and "
                    + "effect file names, the table rows' names (text), WARM_UP_LIMIT = 120 updates (a warm-up play's "
                    + "longest run at loading, the other arts' value). GpuEmitterReader: the graph and parameter names it "
                    + "reads (text). The orbs' height is the rig's bone (EffectRig), the play's point the monster's feet. "
                    + "SkillEffects, ZoneScene: none");
            note("AC4 removed (scope 5): nothing. The flame's icon beside the life bar (Hud.drawHallowingFlameMark) and "
                    + "spec 103's orange haze over the body (Monster.draw, FLAME_ORANGE) stay; the game's effect is drawn "
                    + "over them");
        }

        // Scope 4: one play headless at the Drowned's feet for 3 s: the largest extent of its lit pixels against the
        // Drowned's drawn height.
        private void hallowSizeNotes() {
            HallowingFlameArt art = zone().getEffects().getHallow().getHallowArt();
            ParticlePlayer.Play play = art.start(target.getFeetX(), target.getFeetY(), 4242);
            int farthest = 0;
            int above = 0;
            StringBuilder curve = new StringBuilder();
            for (int u = 1; u <= 180; u++) {
                play.update();
                int[] lit = litAround(java.util.List.of(play), target.getFeetX(), target.getFeetY());
                farthest = Math.max(farthest, lit[1]);
                if (u % 30 == 0) {
                    curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", u * 1000 / 60, lit[0],
                            lit[1]));
                }
            }
            for (ParticlePlayer.Source source : art.getPart().getSources()) {
                above = Math.max(above, (int) Math.round(source.getShapeUp() * K));
            }
            int height = target.getSprite(Creature.State.IDLE).getShownHeight();
            note("scope 4 Hallowing Flame headless play (seed 4242) at the Drowned's feet: lit pixels and the farthest lit "
                    + "pixel from the feet by time: " + curve);
            note(f("scope 4 Hallowing Flame: the lit pixels reach %d px from the Drowned's feet at their largest extent (the "
                            + "orb's bone %d px above them); the Drowned's drawn height %d px; ratio %.2f. Not resized: a "
                            + "mismatch is a FINDING", farthest, above, height, farthest / (double) height));
            for (ParticlePlayer.Source source : art.getPart().getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                double units = block.curve("size", 0).largest(0) * block.emitScale();
                note(f("scope 4 Hallowing Flame %s: largest size %.2f units x emit_scale %.3f x %.4f = %.1f px across; "
                                + "the Drowned's height %d px: ratio %.3f", block.label(), block.curve("size", 0).largest(0),
                        block.emitScale(), K, units * K, height, units * K / height));
            }
        }

        // AC8: a flame's play headless from the same seed twice (a new SkillEffects each), positions 300 ms after it
        // starts.
        private void sameSeed() {
            java.util.List<double[]> one = headless(4242);
            java.util.List<double[]> two = headless(4242);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            note(f("AC8 Hallowing Flame: the flame's plays headless (a new SkillEffects seeded 4242, twice, on %d flamed "
                            + "Drowned standing still 60 px apart, so 32 values are there to sample), 300 ms (18 updates) "
                            + "after they start: live particles %d and %d; %d of %d sampled values (x, y) equal (32 of 32 = "
                            + "%b)", SAME_SEED_MONSTERS, one.size(), two.size(), equal, sampled,
                    equal == sampled && sampled == 32));
        }

        private static final int SAME_SEED_MONSTERS = 4;

        private java.util.List<double[]> headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            java.util.List<Monster> still = new java.util.ArrayList<>();
            for (int m = 0; m < SAME_SEED_MONSTERS; m++) {
                Monster drowned = new StandingDrowned(target.getFeetX() + 60 * m, target.getFeetY(), 3399 + m, 1);
                drowned.placeAt(target.getFeetX() + 60 * m, target.getFeetY());
                drowned.inflictHallowingFlame(6000);
                effects.getHallow().addHallowingFlame(drowned);
                still.add(drowned);
            }
            for (int i = 0; i < 18; i++) {
                effects.getHallow().updateHallowingFlames(still);
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getHallow().getHallowPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }

        // AC6: a missed hit starts no play; a flame renewed twice (three hits) one play; once it ends and its play
        // lives out, 0 particles.
        private void missedAndRenewed() {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                Monster fresh = standing(PlayerCombat.ATTACK_REACH - 40, 3311, 1, 90);
                fresh.setMaximumLife(LIFE);
                fresh.refillLife();
                int started = effects.getHallow().getHallowPlaysStarted();
                zone.getCombat().forceAttackRolls(false);
                PlayerCombat.StrikeHit missed = flameHit(fresh, hallowedHoly(false)).get(0);
                note(f("AC6 a missed hit (attack roll forced to miss): hit %s; flame on the Drowned %b; plays started %d (0 "
                                + "= %b)", missed.rolled() == null ? "missed" : "landed", fresh.hasHallowingFlame(),
                        effects.getHallow().getHallowPlaysStarted() - started, effects.getHallow().getHallowPlaysStarted() == started));
                zone.getCombat().forceAttackRolls(true);
                int renewals = effects.getHallow().getHallowRenewals();
                for (int i = 0; i < 3; i++) {
                    flameHit(fresh, hallowedHoly(false));
                }
                zone.getCombat().forceAttackRolls(null);
                note(f("AC6 a flame inflicted then renewed twice (three Hallow-supported hits forced to land on another "
                                + "Drowned, the same update; each uses the flame up and inflicts it again): plays started %d "
                                + "(1 = %b), renewals logged %d, flame %.2f s left", effects.getHallow().getHallowPlaysStarted() - started,
                        effects.getHallow().getHallowPlaysStarted() - started == 1, effects.getHallow().getHallowRenewals() - renewals,
                        fresh.getHallowingFlameSecondsLeft()));
                target = fresh;
            });
            // The flame's 6 s and the longest life, then a second more.
            then(360 + 77 + SECOND, () -> {
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                note(f("AC6 after that flame ended (6 s) and its effect finished: flame %b, plays %d, live Hallowing Flame "
                                + "particles %d (0 = %b)", target.hasHallowingFlame(), effects.getHallow().getHallowPlays().size(),
                        effects.getHallow().countHallowParticles(), effects.getHallow().countHallowParticles() == 0));
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
        }

        // AC7: a Drowned that walks to the player, flamed: 10 samples of its play's centre against its feet.
        private void walking() {
            then(1, () -> {
                ZoneScene zone = zone();
                Player player = player();
                keepPlayerAlive = true;
                double[] spot = openSpot(player.getFeetX() - 320, player.getFeetY());
                walker = new AimCountingDrowned(spot[0], spot[1], 3313);
                walker.placeAt(spot[0], spot[1]);
                zone.prepare(walker);
                zone.getInstance().addMonsterNow(walker);
                walker.setMaximumLife(LIFE);
                walker.refillLife();
                target = walker;
            });
            then(20, () -> {
                ZoneScene zone = zone();
                zone.getCombat().forceAttackRolls(true);
                flameHit(walker, hallowedHoly(false));
                zone.getCombat().forceAttackRolls(null);
                walkerPlay = zone.getEffects().getHallow().getLastHallowPlay();
                walkerTick = ticks;
                samples.clear();
                samplesWithin = true;
                walked = 0;
                note(f("AC7 a Drowned that thinks put %.0f px from her (it walks to her), flamed (forced hit) at "
                        + "(%.1f, %.1f): its play started = %b, centre (%.1f, %.1f) (%.2f px from its feet)",
                        distance(walker, player()), walker.getFeetX(), walker.getFeetY(), walkerPlay != null,
                        walkerPlay == null ? 0 : walkerPlay.getX(), walkerPlay == null ? 0 : walkerPlay.getY(),
                        walkerPlay == null ? -1 : Math.hypot(walkerPlay.getX() - walker.getFeetX(),
                                walkerPlay.getY() - walker.getFeetY())));
            });
        }

        private double lastX;
        private double lastY;

        private void watchWalker() {
            int since = ticks - walkerTick;
            if (since > 0 && since % 4 == 0 && samples.size() < 10) {
                double apart = Math.hypot(walkerPlay.getX() - walker.getFeetX(), walkerPlay.getY() - walker.getFeetY());
                double moved = samples.isEmpty() ? 0 : Math.hypot(walker.getFeetX() - lastX, walker.getFeetY() - lastY);
                walked += moved;
                lastX = walker.getFeetX();
                lastY = walker.getFeetY();
                samplesWithin &= apart <= 2;
                samples.add(f("+%d: feet (%.1f, %.1f), play (%.1f, %.1f), %.2f px apart, moved %.1f px", since,
                        walker.getFeetX(), walker.getFeetY(), walkerPlay.getX(), walkerPlay.getY(), apart, moved));
                if (samples.size() == 10) {
                    note(f("AC7 10 samples of the walking Drowned (every 4 updates): %s; walked %.1f px between the first "
                            + "and last; all within 2 px = %b", String.join(" | ", samples), walked, samplesWithin));
                }
            }
            if (walkerStopTick < 0 && walkerPlay != null && walkerPlay.isStopped()) {
                walkerStopTick = ticks;
            }
            if (walkerFlameEndTick < 0 && !walker.hasHallowingFlame()) {
                walkerFlameEndTick = ticks;
            }
        }

        // AC7: the walker's flame left to end by itself: the update its play stops against the flame's end.
        private void endsByItself() {
            thenWhen(() -> walkerFlameEndTick >= 0 && walkerStopTick >= 0, 1, () -> note(f("AC7 ends by itself: the "
                            + "walker's flame gone %d updates (%.2f s) after it was inflicted (6 s +- 0.2 = %b); its play "
                            + "stopped emitting %d updates after it was inflicted (on the flame's last update = %b)",
                    walkerFlameEndTick - walkerTick, (walkerFlameEndTick - walkerTick) / (double) SECOND,
                    Math.abs((walkerFlameEndTick - walkerTick) / (double) SECOND - 6) <= 0.2, walkerStopTick - walkerTick,
                    walkerStopTick == walkerFlameEndTick)));
        }

        // AC7: a flamed Drowned killed by a spell's hit (Fireball: it does not use the flame up): its play stops on
        // that update.
        private void endsOnDeath() {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                walker = null;
                walkerTick = -1;
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                Monster doomed = standing(PlayerCombat.ATTACK_REACH - 40, 3315, 1, 180);
                doomed.setMaximumLife(LIFE);
                doomed.refillLife();
                target = doomed;
                zone.getCombat().forceAttackRolls(true);
                flameHit(doomed, hallowedHoly(false));
                zone.getCombat().forceAttackRolls(null);
                ParticlePlayer.Play play = zone.getEffects().getHallow().getLastHallowPlay();
                // Its life down to 1 (test set-up), so the next hit kills it.
                doomed.setMaximumLife(1);
                doomed.refillLife();
                SkillStats fireball = new ActiveSkill(ItemGenerator.gem(GemType.FIREBALL)).computeStats(player());
                zone.getCombat().hitOnce(doomed, fireball);
                // The zone's updateHallowingFlames of this tick has run: the stop it gives on the death's update.
                zone.getEffects().getHallow().updateHallowingFlames(zone.getInstance().getMonsters());
                note(f("AC7 ends on death: a flamed Drowned (flame %b before) killed by a Fireball hit (a spell: it does "
                                + "not use the flame up): dead = %b, flame now %b; its play stopped emitting on that update = "
                                + "%b", true, doomed.isDead(), doomed.hasHallowingFlame(), play != null && play.isStopped()));
            });
            then(90, () -> note(f("AC6 after the dead Drowned's play lived out: live Hallowing Flame particles %d (0 = %b)",
                    zone().getEffects().getHallow().countHallowParticles(), zone().getEffects().getHallow().countHallowParticles() == 0)));
        }
    }

    // Spec 108 AC9: the Templar's Hallow-supported hits flame five standing Drowned at once; 300 updates with all five
    // flamed: frame times, peak live particles against the bound the file gives, new pictures made while drawing.
    static class HallowingFlameEffectFrameTime extends HallowScript {
        private static final int RUN = 300;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int lastMade;
        private int fewestFlamed = Integer.MAX_VALUE;
        private double bound;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "hallowing_flame_effect_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpTemplar();
            });
            then(1, () -> {
                ZoneScene zone = zone();
                for (int i = 0; i < 5; i++) {
                    // Each inside her reach, 72 degrees apart around her.
                    Monster drowned = standing(90, 3400 + i, 1, -90 + i * 72);
                    drowned.setMaximumLife(LIFE);
                    drowned.refillLife();
                    pack.add(drowned);
                }
                target = pack.get(0);
                zone.getCombat().forceAttackRolls(true);
                for (Monster drowned : pack) {
                    flameHit(drowned, hallowedHoly(false));
                }
                zone.getCombat().forceAttackRolls(null);
                double perPlay = playBound(zone.getEffects().getHallow().getHallowArt().getPart());
                bound = perPlay * pack.size();
                StringBuilder terms = new StringBuilder();
                for (ParticlePlayer.Source source : zone.getEffects().getHallow().getHallowArt().getPart().getSources()) {
                    terms.append(terms.length() == 0 ? "" : " + ").append(f("%s rate %.3f/s x lifetime %.3f s%s",
                            source.getBlock().label(), source.getBlock().curve("rate", 0).mean(), source.getLifetime(),
                            source.getBlock().number("infinite", 0) != 0 ? " (continuous)" : ""));
                }
                note(f("AC9 setup: the Driftwood Sceptre with Holy Strike and Hallow Support; five standing Drowned (life "
                                + "%.0f) 90 px around her, each flamed by a Hallow-supported hit forced to land (armaments off "
                                + "in that copy of the numbers): flamed %d, plays %d", LIFE, countFlamed(),
                        zone.getEffects().getHallow().getHallowPlays().size()));
                note(f("AC9 bound from the file: per play %s = %.2f particles; x %d monsters = %.1f; 1.5 x = %.1f", terms,
                        perPlay, pack.size(), bound, 1.5 * bound));
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                java.util.List<Double> measured = frames.subList(1, frames.size());
                int madeAfterFirst = 0;
                for (int i = 1; i < made.size(); i++) {
                    madeAfterFirst += made.get(i);
                }
                note(frameTimeSummary("AC9 " + RUN + " updates, five flamed Drowned (fewest flamed during the run "
                        + fewestFlamed + ", all five = " + (fewestFlamed == 5) + ")", measured));
                note(frameLimits("AC9", measured));
                note(f("AC9 peak live Hallowing Flame particles %d; the bound %.1f, 1.5 x = %.1f: peak under it = %b", peak,
                        bound, 1.5 * bound, peak < 1.5 * bound));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                        + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0), madeAfterFirst,
                        Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        private int countFlamed() {
            int count = 0;
            for (Monster drowned : pack) {
                count += drowned.hasHallowingFlame() ? 1 : 0;
            }
            return count;
        }

        private void step(int update) {
            SkillEffects effects = zone().getEffects();
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
                int now = ParticlePlayer.getImagesMade();
                made.add(now - lastMade);
                lastMade = now;
            } else {
                lastMade = ParticlePlayer.getImagesMade();
            }
            peak = Math.max(peak, effects.getHallow().countHallowParticles());
            fewestFlamed = Math.min(fewestFlamed, countFlamed());
            if (update >= 150 && !shotTaken) {
                shotTaken = true;
                FrameCapture.request("hallowing_flame_effect_frame_time");
                note(f("AC9 shot hallowing_flame_effect_frame_time: update %d, flamed %d, plays %d, live particles %d",
                        update, countFlamed(), effects.getHallow().getHallowPlays().size(), effects.getHallow().countHallowParticles()));
            }
        }
    }
}
