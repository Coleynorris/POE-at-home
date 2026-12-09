package scenarios;

import Exile.effects.AilmentArt;
import Exile.effects.BurningArrowArt;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.effects.GameMaterial;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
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
import scenarios.Spec109BleedPoisonAilmentEffects.AilmentScript;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 111-ignited-ailment-effect:
// Play the burning look on an ignited monster from the game's particle data.
public final class Spec111IgnitedAilmentEffect {
    private Spec111IgnitedAilmentEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("ignited_effect", IgnitedEffect::new);
        registry.register("ignited_effect_frame_time", IgnitedEffectFrameTime::new);
    }

    // Spec 111: the ignited look (AilmentArt.IGNITE). The Ranger on the Strand with the beach's bow, Burning Arrow and
    // Momentum Support in it (spec 100's g09b_burning_arrow set-up), Drowned in reach ignited by Burning Arrow's hit
    // through the arrow's hit path with the hit and the ignite forced, the seeds fixed. Shared by the two scenarios.
    abstract static class IgnitedScript extends AilmentScript {
        // The beach's bow taken off the ground (test set-up) and equipped with Burning Arrow and Momentum Support.
        protected void setUpRanger() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            GroundItem ground = zone.getInstance().getGroundItems().get(0);
            zone.getInstance().removeGroundItemNow(ground);
            bow = ground.item();
            player.getInventory().add(bow);
            arrowGem = ItemGenerator.gem(GemType.BURNING_ARROW);
            momentumGem = ItemGenerator.gem(GemType.MOMENTUM);
            armBow();
            game.getMouse().placeAt(AWAY.x, AWAY.y);
        }

        protected SkillStats arrow() {
            return skillOf(GemType.BURNING_ARROW).computeStats(player());
        }

        // One Burning Arrow hit on a monster through the arrow's hit path (ZoneScene.arrowHitOnce), the hit and the
        // ignite rolls forced to take (as g09b_burning_arrow), then the looks it starts: a step runs after the zone's
        // update of its tick, so the look starts here on the hit's update, as for an arrow landing inside the update.
        protected Damage ignitingHit(Monster monster, SkillStats stats) {
            ZoneScene zone = zone();
            zone.getCombat().forceAttackRolls(true);
            zone.getCombat().forceIgniteRolls(true);
            Damage hit = zone.getCombat().arrowHitOnce(monster, stats);
            zone.getCombat().forceAttackRolls(null);
            zone.getCombat().forceIgniteRolls(null);
            zone.getEffects().getAilmentEffects().startAilments(monster);
            return hit;
        }

        // The ignite's plays (following and fading) of a SkillEffects.
        protected static java.util.List<ParticlePlayer.Play> ignitePlays(SkillEffects effects) {
            AilmentArt art = effects.getAilmentEffects().getAilmentArt();
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getAilmentEffects().getAilmentPlays()) {
                if (play.getPhase() == art.getSteady(AilmentArt.IGNITE) || play.getPhase() == art.getRounds(AilmentArt.IGNITE)) {
                    plays.add(play);
                }
            }
            return plays;
        }

        // The ignite's parts that have a played emitter, and their names.
        protected static java.util.List<ParticlePlayer.Phase> igniteParts(AilmentArt art, java.util.List<String> names) {
            java.util.List<ParticlePlayer.Phase> phases = new java.util.ArrayList<>();
            if (!art.getSteady(AilmentArt.IGNITE).getSources().isEmpty()) {
                phases.add(art.getSteady(AilmentArt.IGNITE));
                names.add("ignite, steady");
            }
            if (!art.getRounds(AilmentArt.IGNITE).getSources().isEmpty()) {
                phases.add(art.getRounds(AilmentArt.IGNITE));
                names.add("ignite, one-shot round");
            }
            return phases;
        }
    }

    // Spec 111 AC1-AC8: run 1 with the ignited look on (shots a, b, c, end), run 2 with it off (no_effect at b's
    // moment); the gameplay of both compared; a weaker ignite refused, the Drowned walking followed, the look's end by
    // the ignite's time; then a stronger ignite replacing one (one play), and the look's end by death.
    static class IgnitedEffect extends IgnitedScript {
        // Updates after the ignite takes: the weaker ignite, shot b (1 s), the walk, shot c (3.5 s), the life read (5 s).
        private static final int WEAKER_AT = 30;
        private static final int B_AT = 60;
        private static final int WALK_AT = 70;
        private static final int STOP_AT = 190;
        private static final int C_AT = 210;
        private static final int LIFE_AT = 300;
        // The Drowned stand on her left (degrees): the Dying Exile lies on her right at the start.
        private static final double LEFT = 180;
        private static final double REACH = 220;
        private boolean active;
        private int run;
        private int startTick = -1;
        private int endTick = -1;
        private int endShotAt = -1;
        private boolean endShot;
        private boolean lifeRead;
        private int walkTick = -1;
        private PacingDrowned walker;
        private SkillEffects.AilmentLook look;
        private ParticlePlayer.Play lookPlay;
        private double lifeAfterHit;
        private final java.util.List<String> samples = new java.util.ArrayList<>();
        private boolean samplesWithin = true;
        private double walked;
        private double lastX;
        private double lastY;
        private final String[] report = new String[3];
        private final StringBuilder runText = new StringBuilder();
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        // The stronger-ignite check.
        private Monster replaced;
        private int startedBefore;
        private int replacedBefore;
        private ParticlePlayer.Play firstPlay;
        private double weakPerSecond;
        // The weaker-ignite check.
        private int weakerLooks;
        private int weakerReplaced;
        private boolean weakerTook;
        private boolean moving;
        private double prevX;
        private double prevY;

        @Override
        protected String name() {
            return "ignited_effect";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpRanger();
                target = standing(REACH, 3701, 1, LEFT);
                Player player = player();
                SkillStats stats = arrow();
                note(f("setup: the Strand, a new Ranger; the beach's %s equipped (weapon class %s) with Burning Arrow level "
                                + "%d and Momentum Support in its linked sockets (skill \"%s\", ignite chance %.0f%%); a "
                                + "Drowned %.0f px from her; the hits go through ZoneScene.arrowHitOnce (the arrow's hit "
                                + "path) with the hit and the ignite forced (forceAttackRolls, forceIgniteRolls, as "
                                + "g09b_burning_arrow); the seeds of the skill effects and the damage rolls set to %d at the "
                                + "start of each run", bow.getName(), player.getWeaponClass(), arrowGem.getGemLevel(),
                        skillOf(GemType.BURNING_ARROW).describeSupports(), stats.igniteChance, distance(target, player),
                        SEED));
                igniteFileNotes();
                igniteConstantNotes();
                igniteSizeNotes();
                sameSeed();
                zone().getInstance().removeMonstersNowIf(monster -> monster == target);
            });
            for (int r = 1; r <= 2; r++) {
                igniteRun(r);
            }
            then(1, () -> {
                AilmentArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (the hit, the ignite per second before and after fire "
                        + "resistance, the ignite's time, the total burn damage, the Drowned's life after 5 s, the mana) = "
                        + report[1].equals(report[2]));
            });
            stronger();
            endsOnDeath();
            then(1, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        // An ignite on a Drowned that stands, walks up and down for 2 s, then stands until the ignite ends.
        private void igniteRun(int thisRun) {
            // Run 1 waits for the area's title to fade (shot a would show it over the Drowned).
            then(thisRun == 1 ? 5 * SECOND : SECOND, () -> {
                ZoneScene zone = zone();
                Player player = player();
                AilmentArt.setShown(thisRun == 1);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                player.setManaForTesting(player.getMaximumMana());
                double[] spot = openSpot(player.getFeetX() - REACH, player.getFeetY());
                walker = new PacingDrowned(spot[0], spot[1], 3702);
                walker.placeAt(spot[0], spot[1]);
                zone.prepare(walker);
                zone.getInstance().addMonsterNow(walker);
                walker.setMaximumLife(LIFE);
                walker.refillLife();
                // Up and down the screen.
                walker.directionX = 0;
                walker.directionY = 1;
                target = walker;
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                begin(thisRun);
                int started = effects.getAilmentEffects().getIgniteLooksStarted();
                int burnsBefore = effects.getBurnPlaysStarted();
                double life = walker.getLife();
                Damage hit = ignitingHit(walker, arrow());
                lifeAfterHit = walker.getLife();
                look = effects.getAilmentEffects().getIgniteLooksStarted() > started ? effects.getAilmentEffects().getLastIgniteLook() : null;
                lookPlay = look == null ? null : look.getSteady();
                double resistance = walker.getResistances()[0];
                runText.append(f("hit fire %.4f (life %.4f -> %.4f); ignite %.4f/s before fire resistance (90%% of the "
                                + "hit's fire = %b), %.4f/s after it (fire resistance %.0f%%); ", hit == null ? 0 : hit.fire(),
                        life, lifeAfterHit, walker.getIgniteBasePerSecond(), hit != null
                                && Math.abs(walker.getIgniteBasePerSecond() - Monster.IGNITE_SHARE_PER_SECOND * hit.fire()) < 1e-9,
                        walker.getIgniteDamagePerSecond(), resistance));
                note(f("run %d: the effect %s, seeds %d; Burning Arrow's hit with the ignite forced on the standing Drowned: "
                                + "ignited %b, %.4f per second, %.2f s left; ignite looks started %d (Burning Arrow's own burn "
                                + "starts at the zone's next updateBurns: burn plays started so far %d); %s", thisRun,
                        AilmentArt.isShown() ? "on" : "off", SEED, walker.isIgnited(), walker.getIgniteBasePerSecond(),
                        walker.getIgniteSecondsLeft(), effects.getAilmentEffects().getIgniteLooksStarted() - started,
                        effects.getBurnPlaysStarted() - burnsBefore, startText()));
                if (thisRun == 1) {
                    shot("ignited_effect_a");
                }
            });
            thenWhen(() -> endShot && lifeRead, 1, () -> {
            });
            then(1, () -> {
                active = false;
                report[thisRun] = runText.toString();
            });
        }

        private void begin(int thisRun) {
            run = thisRun;
            active = true;
            // The step runs before this update's watch: counted from 0 there.
            startTick = ticks + 1;
            endTick = -1;
            endShotAt = -1;
            endShot = false;
            lifeRead = false;
            walkTick = -1;
            samples.clear();
            samplesWithin = true;
            walked = 0;
            runText.setLength(0);
        }

        private String startText() {
            if (lookPlay == null) {
                return "no play (the effect off)";
            }
            double apart = Math.hypot(lookPlay.getX() - target.getFeetX(), lookPlay.getY() - target.getFeetY());
            return f("AC7 its play started on the ignite's update (age %d update) at (%.1f, %.1f), the Drowned's feet "
                            + "(%.1f, %.1f): %.2f px apart (within 2 = %b)", lookPlay.getAge(), lookPlay.getX(),
                    lookPlay.getY(), target.getFeetX(), target.getFeetY(), apart, apart <= 2);
        }

        @Override
        protected void watch() {
            if (!active || startTick < 0) {
                return;
            }
            int since = ticks - startTick;
            SkillEffects effects = zone().getEffects();
            if (since == WEAKER_AT) {
                // AC6: a weaker ignite (half the burning one) is refused and starts nothing (read on the next update,
                // after the zone's updateAilments has seen it).
                weakerLooks = effects.getAilmentEffects().getIgniteLooksStarted();
                weakerReplaced = effects.getAilmentEffects().getIgnitesReplaced();
                weakerTook = walker.ignite(walker.getIgniteBasePerSecond() / 2);
                effects.getAilmentEffects().startAilments(walker);
            }
            if (since == WEAKER_AT + 1) {
                note(f("run %d AC6 a weaker ignite (half the burning %.4f/s) given at +500 ms: took %b; ignite looks "
                                + "started by it %d, replacements %d (0 plays = %b)", run, walker.getIgniteBasePerSecond(),
                        weakerTook, effects.getAilmentEffects().getIgniteLooksStarted() - weakerLooks,
                        effects.getAilmentEffects().getIgnitesReplaced() - weakerReplaced, effects.getAilmentEffects().getIgniteLooksStarted() == weakerLooks
                                && effects.getAilmentEffects().getIgnitesReplaced() == weakerReplaced));
            }
            if (since == B_AT) {
                shot(run == 1 ? "ignited_effect_b" : "ignited_effect_no_effect");
            }
            if (since == WALK_AT) {
                walker.walking = true;
            }
            // Moving: its feet changed place since the last update (Monster.isMovingNow is the bleed's and is only
            // kept while the monster bleeds).
            moving = since > 0 && (walker.getFeetX() != prevX || walker.getFeetY() != prevY);
            prevX = walker.getFeetX();
            prevY = walker.getFeetY();
            if (since > WALK_AT && walkTick < 0 && moving) {
                walkTick = ticks;
                lastX = walker.getFeetX();
                lastY = walker.getFeetY();
            }
            if (walkTick >= 0 && look != null && look.getSteady() != null && ticks > walkTick
                    && (ticks - walkTick) % 4 == 0 && samples.size() < 10) {
                ParticlePlayer.Play play = look.getSteady();
                double apart = Math.hypot(play.getX() - walker.getFeetX(), play.getY() - walker.getFeetY());
                double moved = Math.hypot(walker.getFeetX() - lastX, walker.getFeetY() - lastY);
                walked += moved;
                lastX = walker.getFeetX();
                lastY = walker.getFeetY();
                samplesWithin &= apart <= 2;
                samples.add(f("+%d: feet (%.1f, %.1f), play (%.1f, %.1f), %.2f px apart, moved %.1f px",
                        ticks - walkTick, walker.getFeetX(), walker.getFeetY(), play.getX(), play.getY(), apart, moved));
                if (samples.size() == 10) {
                    note(f("run %d AC7 10 samples of the walking ignited Drowned (every 4 updates): %s; walked %.1f px; "
                            + "all within 2 px = %b", run, String.join(" | ", samples), walked, samplesWithin));
                }
            }
            if (since == STOP_AT) {
                walker.walking = false;
            }
            if (since == C_AT && run == 1) {
                shot("ignited_effect_c");
            }
            if (since == LIFE_AT) {
                runText.append(f("the ignited Drowned's life after 5 s %.4f; mana %.2f", walker.getLife(),
                        player().getMana()));
                lifeRead = true;
            }
            if (endTick < 0 && !walker.isIgnited() && since > 0) {
                endTick = ticks;
                boolean following = false;
                for (SkillEffects.AilmentLook each : effects.getAilmentEffects().getAilmentLooks()) {
                    following |= each.getMonster() == walker && each.isIgnite();
                }
                double longest = effects.getAilmentEffects().getAilmentArt().longestLife(AilmentArt.IGNITE);
                endShotAt = ticks + (int) Math.ceil(longest / DT - 1e-9) + 2;
                double burned = lifeAfterHit - walker.getLife();
                runText.append(f("ignite time %.2f s (4.0 +- 0.1 = %b); total burn damage %.4f; ", since / (double) SECOND,
                        Math.abs(since / (double) SECOND - Monster.IGNITE_SECONDS) <= 0.1, burned));
                note(f("run %d AC7 the ignite ended on tick +%d (%.2f s; Monster.IGNITE_SECONDS %.0f s +- 0.1 = %b); its "
                                + "look still following the Drowned %b; its play stopped emitting on that update = %b; "
                                + "Burning Arrow's burn plays now %d", run, since, since / (double) SECOND,
                        Monster.IGNITE_SECONDS, Math.abs(since / (double) SECOND - Monster.IGNITE_SECONDS) <= 0.1, following,
                        lookPlay == null ? !AilmentArt.isShown() : lookPlay.isStopped(), effects.countBurns()));
            }
            if (endShotAt >= 0 && ticks == endShotAt) {
                if (run == 1) {
                    shot("ignited_effect_end");
                }
                note(f("run %d AC3 %d updates after the ignite ended (the longest life %.3f s + 2 updates): live ignite "
                                + "particles %d, ignite plays alive %d (0 = %b)", run, ticks - endTick,
                        effects.getAilmentEffects().getAilmentArt().longestLife(AilmentArt.IGNITE), effects.getAilmentEffects().countIgniteParticles(),
                        ignitePlays(effects).size(), effects.getAilmentEffects().countIgniteParticles() == 0));
                endShot = true;
            }
        }

        private void shot(String name) {
            if (!taken.add(name)) {
                return;
            }
            FrameCapture.request(name);
            SkillEffects effects = zone().getEffects();
            int[] lit = litAround(ignitePlays(effects), walker.getFeetX(), walker.getFeetY());
            int since = Math.max(0, ticks - startTick);
            note(f("AC5 %s: run %d, %d updates (%d ms) after the ignite started; ignited %b (%.2f s left), moving %b; "
                            + "ignite plays %d, live ignite particles %d; lit pixels of the ignite plays drawn alone round the "
                            + "Drowned's feet %d (farthest %d px); scope 4 Burning Arrow's own burn: plays on monsters %d, "
                            + "its live particles %d (art shown %b); the floating numbers stay (on screen %d)", name, run,
                    since, since * 1000 / 60, walker.isIgnited(), walker.getIgniteSecondsLeft(), moving,
                    ignitePlays(effects).size(), effects.getAilmentEffects().countIgniteParticles(), lit[0], lit[1], effects.countBurns(),
                    effects.countBurnParticles(), BurningArrowArt.isShown(), zone().getCombat().countDamageNumbers()));
        }

        // AC1, AC2, AC3: the file, what is played and what not, and why; each played emitter; its timing headless.
        private void igniteFileNotes() {
            AilmentArt art = zone().getEffects().getAilmentEffects().getAilmentArt();
            if (!art.getMissing().isEmpty()) {
                note("AC1 not loaded: " + art.getMissing() + "  <-- WRONG");
            }
            ParticleFile file = art.getFile(AilmentArt.IGNITE);
            if (file == null) {
                note("AC1 ignite particle file not read  <-- WRONG");
                return;
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails %d (header %d), mesh %d, "
                            + "distortion %d (header counts %d, %d); `unread` lines %d, `raw` lines %d", file.getPath(),
                    file.getLines(), file.getEmitters().size(), file.getCountedEmitters(), file.getTrails().size(),
                    file.declaredCount("trails"), file.getEmitters().stream().filter(ParticleFile.Emitter::isMesh).count(),
                    file.getEmitters().stream().filter(ParticleFile.Emitter::isDistortion).count(),
                    file.declaredCount("mesh"), file.declaredCount("distortion"), file.getUnreadLines(),
                    file.getRawLines()));
            for (String line : GameMaterial.readText(AilmentArt.IGNITE_FILE).split("\\R")) {
                if (line.startsWith("note ") || line.startsWith("from ") || line.startsWith("unread ")
                        || line.startsWith("count ") || line.startsWith("visited ")) {
                    note("AC1 file header: " + line);
                }
            }
            note("AC1 the tables that picked the file: " + AilmentArt.PICKED_BY[AilmentArt.IGNITE] + " (lookup.py "
                    + "buffdefinitions Id==ignited prints _row 0, BuffVisualsKey ignited; lookup.py buffvisuals Id==ignited "
                    + "prints _row 2)");
            java.util.List<String> textures = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                String texture = block.text("texture", "-");
                if (!texture.equals("-") && !textures.contains(texture)) {
                    textures.add(texture);
                }
            }
            int present = 0;
            for (String texture : textures) {
                present += ScenarioRegistry.class.getClassLoader().getResource(AilmentArt.IGNITE_FOLDER + texture) != null
                        ? 1 : 0;
            }
            note(f("AC1 textures named by the file %d, PNG present beside the file %d: all present %b (%s)",
                    textures.size(), present, present == textures.size(), textures));
            for (ParticleFile.Emitter block : file.getBlocks()) {
                java.util.List<String> given = art.getGiven().get(block);
                note("AC1 block " + block.label() + " (" + block.texture() + ", material " + block.text("material", "-")
                        + ", type " + block.type() + ", face " + block.face() + "): " + (given == null || given.isEmpty()
                        ? "no start line names ignited.epk" : String.join("; ", given)));
            }
            for (ParticlePlayer.Phase part : new ParticlePlayer.Phase[]{art.getSteady(AilmentArt.IGNITE),
                    art.getRounds(AilmentArt.IGNITE)}) {
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : part.getNotDrawn().entrySet()) {
                    note("AC1 not played " + left.getKey().label() + " (" + left.getKey().texture() + "): "
                            + left.getValue() + " (the player draws no distortion)");
                }
            }
            for (ParticlePlayer.Source source : art.getSteady(AilmentArt.IGNITE).getSources()) {
                String base = source.getBasePicture();
                String lut = source.getLutPicture();
                boolean basePresent = base != null && ScenarioRegistry.class.getClassLoader()
                        .getResource(AilmentArt.IGNITE_FOLDER + base) != null;
                note(f("AC1 material of %s (%s): drawn picture %s (its own shader graph's base_color_texture, read from "
                                + "the copy %s beside the file; present %b) in place of the file's texture %s; alpha from "
                                + "channel %s of it (the graph's link into AlbedoColor w); recoloured by %s",
                        source.getBlock().label(), source.getBlock().text("material", "-"), base,
                        GameMaterial.fileName(source.getBlock().text("material", "-")).replace(".mat", ".fxgraph"),
                        basePresent, source.getBlock().texture(), source.getAlphaChannel() < 0 ? "none (the picture's own)"
                                : "RGBA".charAt(source.getAlphaChannel()) + "", lut == null ? "no LUT"
                                : lut + " (its LUT graph's LUT_tex; looked up by the alpha along the ramp row, spec 089's "
                                + "reading, unverified)"));
            }
            note("AC1 material parts not read (the player draws no shader graph): DarkenTex `scale` (fire 2.3625, "
                    + "light_grad 0.5), MuddleTexVariance (the muddle_double.png noise bend of the fire's picture: the "
                    + "file's own `texture` line names that noise, which is only an input of the graph), the LUT graph's two "
                    + "numbers, fire_bits_2x2.fxgraph's Texturing_Final SmoothStep on the alpha (centre 0.25, steepness 0.5), "
                    + "light_grad's `expand` (expand_scale 50), SoftAlphaParticle_PreLight, DisableLighting");
            note("AC1 the .epk's other parts: RenderPasses (Ignited_epk_pass1.mat, a pass over the monster's own mesh) and "
                    + "AttachedObject audio/fire.ao (a sound) are not played (`unread epk_feature` lines; sounds are out of "
                    + "scope). Its ParticleEffect names the bone glob `frameupper` (the tool's translation in "
                    + "C:/Projects/poe-extract/out/t02/ignited/json/metadata/effects/statusailments/ignited.epk.json); the "
                    + "project has no skeleton for the Drowned: the play is at the monster's feet (UNVERIFIED, as spec 109)");
            note("AC1 the size ladder (logged by name, not exported): T:buffvisuals r2 ignited EPKFiles1 = "
                    + "Metadata/Effects/StatusAilments/Ignited.epk, the same again, monsters/large_monsters/Ignited.epk "
                    + "(the first entry read as the small monsters' file: UNVERIFIED); EPKFiles2 = "
                    + "Metadata/Effects/Spells/supports/aurafy/fire.epk twice, aurafy/large_fire.epk (the skin's look: "
                    + "out of scope); EPKFile (the player's own) Ignited_player.epk not used");
            for (String line : art.getRoundNotes()) {
                note("AC1 loop or one-shot: " + line);
            }
            note("AC1 loop or one-shot (read from the file): every played emitter of burning.pet is `infinite 1` (steady: "
                    + "it emits for as long as the ignite burns), so no one-shot round plays (the round length is not "
                    + "used here)");
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<ParticlePlayer.Phase> phases = igniteParts(art, names);
            String[] moments = new String[names.size()];
            java.util.Arrays.fill(moments, "on the ignited monster from the update the ignite takes until it ends or the "
                    + "monster dies, following its feet");
            emitterNotes("Ignite", names.toArray(new String[0]), phases.toArray(new ParticlePlayer.Phase[0]), moments);
            note("AC2 no emitter plays that the file does not name: each source is a block of burning.pet "
                    + "(ignited_particles.txt), started by ignited.epk");
            for (ParticlePlayer.Phase phase : phases) {
                for (ParticlePlayer.Source source : phase.getSources()) {
                    note(f("scope 8 draw order: %s face %s -> %s", source.getBlock().label(), source.getBlock().face(),
                            source.isFlat() ? "flat, under the creatures" : "over the creatures (FaceCamera)"));
                }
            }
            lifetimeNotes("Ignite", names.toArray(new String[0]), phases.toArray(new ParticlePlayer.Phase[0]), 60);
            note(f("AC9 AilmentArt warm-up at loading %.2f ms (all four postures); pictures prepared %d",
                    art.getWarmUpMillis(), art.countPictures()));
        }

        private void igniteConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds or times", Player.PIXELS_PER_UNIT,
                    K));
            note("AC4 constants the change adds: none that change the effect. AilmentArt: the posture number IGNITE, the "
                    + "count POSTURES, the ignite's folder, file and .epk names and table rows (text), FILE_OF (which file "
                    + "each posture reads). SkillEffects: the three look kinds (BLEED_LOOK, POISON_LOOK, IGNITE_LOOK). "
                    + "Monster: one counter (ignites taken) the look reads. ZoneScene: none");
            note("AC4 removed (scope 6): nothing. The floating ignite numbers (orange, ZoneScene.updateBleeding) and "
                    + "Burning Arrow's own burn (burning_debuff.ao, SkillEffects.updateBurns) stay; the game's ignite look "
                    + "is drawn with them");
        }

        // Scope 5: the ignite played headless at the Drowned's feet for 2 s: the largest extent of its lit pixels
        // against the Drowned's drawn height.
        private void igniteSizeNotes() {
            AilmentArt art = zone().getEffects().getAilmentEffects().getAilmentArt();
            int height = target.getSprite(Creature.State.IDLE).getShownHeight();
            ParticlePlayer.Play play = art.startSteady(AilmentArt.IGNITE, target.getFeetX(), target.getFeetY(), 4242);
            if (play == null) {
                note("scope 5 the ignite has no steady play: nothing drawable  <-- WRONG");
                return;
            }
            int farthest = 0;
            StringBuilder curve = new StringBuilder();
            for (int u = 1; u <= 120; u++) {
                play.update();
                if (u % 10 == 0) {
                    int[] lit = litAround(java.util.List.of(play), target.getFeetX(), target.getFeetY());
                    farthest = Math.max(farthest, lit[1]);
                    curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", u * 1000 / 60, lit[0],
                            lit[1]));
                }
            }
            note("scope 5 the ignite's headless play (seed 4242) at the Drowned's feet: lit pixels and the farthest lit "
                    + "pixel from the feet by time: " + curve);
            note(f("scope 5 the ignite: the lit pixels reach %d px from the Drowned's feet at their largest extent; the "
                    + "Drowned's drawn height %d px; ratio %.2f. Not resized: a mismatch is a FINDING", farthest, height,
                    farthest / (double) height));
        }

        // AC8: the ignite's plays headless from the same seed twice (a new SkillEffects each), positions 300 ms after
        // they start.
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
            note(f("AC8 the ignite's looks headless (a new SkillEffects seeded 4242, twice, on %d standing Drowned 60 px "
                            + "apart), 300 ms (18 updates) after they start: live particles %d and %d; %d of %d sampled "
                            + "values (x, y) equal (32 of 32 = %b)", SAME_SEED_MONSTERS, one.size(), two.size(), equal,
                    sampled, equal == sampled && sampled == 32));
        }

        private static final int SAME_SEED_MONSTERS = 4;

        private java.util.List<double[]> headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            java.util.List<Monster> still = new java.util.ArrayList<>();
            for (int m = 0; m < SAME_SEED_MONSTERS; m++) {
                Monster drowned = new StandingDrowned(target.getFeetX() + 60 * m, target.getFeetY(), 3799 + m, 1);
                drowned.placeAt(target.getFeetX() + 60 * m, target.getFeetY());
                drowned.ignite(1);
                still.add(drowned);
            }
            for (int i = 0; i < 18; i++) {
                effects.getAilmentEffects().updateAilments(still);
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : ignitePlays(effects)) {
                at.addAll(play.positions());
            }
            return at;
        }

        // AC6: a weaker Burning Arrow ignite, then a stronger one replacing it 500 ms later: one play in all.
        private void stronger() {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                replaced = standing(REACH, 3706, 1, LEFT);
                replaced.setMaximumLife(LIFE);
                replaced.refillLife();
                target = replaced;
                SkillEffects effects = zone.getEffects();
                startedBefore = effects.getAilmentEffects().getIgniteLooksStarted();
                replacedBefore = effects.getAilmentEffects().getIgnitesReplaced();
                ignitingHit(replaced, arrow().withDamageTimes(0.3));
                weakPerSecond = replaced.getIgniteBasePerSecond();
                firstPlay = effects.getAilmentEffects().getLastIgniteLook() != null && effects.getAilmentEffects().getLastIgniteLook().getMonster() == replaced
                        ? effects.getAilmentEffects().getLastIgniteLook().getSteady() : null;
            });
            then(30, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                ignitingHit(replaced, arrow());
                boolean took = zone.getCombat().getLog().didLastIgniteTake();
                note(f("AC6 a stronger ignite replacing one: Burning Arrow's hit x 0.3 ignited a Drowned (%.4f/s), 500 ms "
                                + "later a full hit: took = %b, now %.4f/s (stronger = %b), %.2f s left (renewed to 4 = %b)",
                        weakPerSecond, took, replaced.getIgniteBasePerSecond(),
                        replaced.getIgniteBasePerSecond() > weakPerSecond, replaced.getIgniteSecondsLeft(),
                        Math.abs(replaced.getIgniteSecondsLeft() - Monster.IGNITE_SECONDS) < 0.05));
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                SkillEffects.AilmentLook now = effects.getAilmentEffects().getLastIgniteLook();
                int plays = effects.getAilmentEffects().getIgniteLooksStarted() - startedBefore;
                note(f("AC6 the replacement: ignite looks started by the two ignites %d (1 = %b); replacements counted %d; "
                                + "the look still plays its first play = %b",
                        plays, plays == 1, effects.getAilmentEffects().getIgnitesReplaced() - replacedBefore,
                        now != null && now.getMonster() == replaced && now.getSteady() == firstPlay && firstPlay != null));
                zone().getInstance().removeMonstersNowIf(monster -> monster == replaced);
            });
        }

        // AC7: an ignited Drowned killed by a hit: its look stops emitting on that update.
        private void endsOnDeath() {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                Monster doomed = standing(REACH, 3705, 1, LEFT);
                doomed.setMaximumLife(LIFE);
                doomed.refillLife();
                target = doomed;
                SkillEffects effects = zone.getEffects();
                ignitingHit(doomed, arrow());
                SkillEffects.AilmentLook ignite = effects.getAilmentEffects().getLastIgniteLook();
                ParticlePlayer.Play play = ignite != null && ignite.getMonster() == doomed ? ignite.getSteady() : null;
                // Its life down to 1 (test set-up), so the next hit kills it.
                doomed.setMaximumLife(1);
                doomed.refillLife();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceIgniteRolls(false);
                zone.getCombat().arrowHitOnce(doomed, arrow());
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceIgniteRolls(null);
                // The zone's updateAilments of this tick has run: the stop it gives on the death's update.
                effects.getAilmentEffects().updateAilments(zone.getInstance().getMonsters());
                note(f("AC7 ends on death: an ignited Drowned (look started %b) killed by a hit: dead = %b, ignited %b; its "
                                + "ignite play stopped emitting on that update = %b; ignite looks still following it %d",
                        play != null, doomed.isDead(), doomed.isIgnited(), play != null && play.isStopped(),
                        effects.getAilmentEffects().getAilmentLooks().stream().filter(SkillEffects.AilmentLook::isIgnite).count()));
            });
            then(90, () -> {
                SkillEffects effects = zone().getEffects();
                note(f("AC6 after the ignites ended and the effect finished: live ignite particles %d, ignite plays %d "
                                + "(0 = %b)", effects.getAilmentEffects().countIgniteParticles(), ignitePlays(effects).size(),
                        effects.getAilmentEffects().countIgniteParticles() == 0 && ignitePlays(effects).isEmpty()));
            });
        }
    }

    // Spec 111 AC9: ten standing Drowned each ignited by Burning Arrow's hit for 300 updates: frame times, peak live
    // ignite particles against the bound the file gives, new pictures made while drawing.
    static class IgnitedEffectFrameTime extends IgnitedScript {
        private static final int RUN = 300;
        // The update a stronger ignite renews each one (4 s, 240 updates, would end inside the run): twice the burning
        // one's damage per second given through Monster.ignite (test set-up), which replaces the burning ignite and
        // starts no new play.
        private static final int RENEW_AT = 180;
        private final java.util.List<Monster> drowned = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int lastMade;
        private int fewestIgnited = Integer.MAX_VALUE;
        private double bound;
        private boolean shotTaken;
        private int renewStarted;
        private int renewReplaced;

        @Override
        protected String name() {
            return "ignited_effect_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(RANGER_NAME, CharacterClass.RANGER);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpRanger();
                zone().getCombat().seedSkillEffects(SEED);
                zone().getCombat().seedDamageRandom(SEED);
            });
            then(1, () -> {
                for (int i = 0; i < 10; i++) {
                    // 36 degrees apart around her.
                    Monster each = standing(90, 3800 + i, 1, -90 + i * 36);
                    each.setMaximumLife(LIFE);
                    each.refillLife();
                    drowned.add(each);
                }
                target = drowned.get(0);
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
                note(frameTimeSummary("AC9 " + RUN + " updates, ten ignited Drowned (fewest ignited during the run "
                        + fewestIgnited + ", all ten = " + (fewestIgnited == 10) + ")", measured));
                note(frameLimits("AC9", measured));
                note(f("AC9 peak live ignite particles %d; the bound %.1f, 1.5 x = %.1f: peak under it = %b", peak, bound,
                        1.5 * bound, peak < 1.5 * bound));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                                + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0),
                        madeAfterFirst, Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        private int countIgnited() {
            int count = 0;
            for (Monster each : drowned) {
                count += each.isIgnited() ? 1 : 0;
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
                SkillStats stats = arrow();
                for (Monster each : drowned) {
                    ignitingHit(each, stats);
                }
                StringBuilder terms = new StringBuilder();
                double perPlay = playBound(effects.getAilmentEffects().getAilmentArt(), AilmentArt.IGNITE, Monster.IGNITE_SECONDS, terms);
                bound = perPlay * drowned.size();
                note(f("AC9 setup: ten standing Drowned (life %.0f) 90 px around her, each hit once by Burning Arrow (hit "
                                + "and ignite forced): ignited %d; ignite looks %d; Burning Arrow's burns start at the next "
                                + "update", LIFE, countIgnited(), effects.getAilmentEffects().getIgniteLooksStarted()));
                note(f("AC9 bound from the file: one ignite play %s = %.2f; x 10 plays = %.1f; 1.5 x = %.1f", terms, perPlay,
                        bound, 1.5 * bound));
                lastMade = ParticlePlayer.getImagesMade();
            }
            if (update == RENEW_AT) {
                renewStarted = effects.getAilmentEffects().getIgniteLooksStarted();
                renewReplaced = effects.getAilmentEffects().getIgnitesReplaced();
                for (Monster each : drowned) {
                    each.ignite(2 * each.getIgniteBasePerSecond());
                }
            }
            if (update == RENEW_AT + 1) {
                note(f("AC9 at update %d each Drowned given an ignite twice as strong as its burning one (Monster.ignite, "
                                + "test set-up, so the ignites last the run): ignite looks started by it %d, replacements "
                                + "%d (no new play)",
                        RENEW_AT, effects.getAilmentEffects().getIgniteLooksStarted() - renewStarted,
                        effects.getAilmentEffects().getIgnitesReplaced() - renewReplaced));
            }
            peak = Math.max(peak, effects.getAilmentEffects().countIgniteParticles());
            fewestIgnited = Math.min(fewestIgnited, countIgnited());
            if (update >= 150 && !shotTaken) {
                shotTaken = true;
                FrameCapture.request("ignited_effect_frame_time");
                note(f("AC9 shot ignited_effect_frame_time: update %d, ignited %d, ignite plays %d, live ignite particles "
                                + "%d; Burning Arrow's burns %d (%d particles)", update, countIgnited(),
                        ignitePlays(effects).size(), effects.getAilmentEffects().countIgniteParticles(), effects.countBurns(),
                        effects.countBurnParticles()));
            }
        }
    }
}
