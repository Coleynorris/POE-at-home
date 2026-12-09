package scenarios;

import Exile.combat.ActiveSkill;
import Exile.effects.AilmentArt;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.effects.GameMaterial;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 109-bleed-poison-ailment-effects:
// Play the bleeding and poisoned looks on a monster from the game's particle data.
public final class Spec109BleedPoisonAilmentEffects {
    private Spec109BleedPoisonAilmentEffects() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("ailment_effects", AilmentEffects::new);
        registry.register("ailment_effects_frame_time", AilmentEffectsFrameTime::new);
    }

    // Spec 109: the bleeding and poisoned looks (AilmentArt). The Marauder on the Strand with a Driftwood Club, Heavy
    // Strike linked to Chance to Bleed (spec 031's bleed_use), Drowned in reach, the seeds fixed. Shared by the two
    // scenarios.
    abstract static class AilmentScript extends StrikeEffectScript {
        protected static final String MARAUDER_NAME = "Brakka";
        protected Item club;

        // A Driftwood Club with Heavy Strike linked to Chance to Bleed (both level 1) in her hand; no other monster.
        protected void setUpMarauder() {
            ZoneScene zone = zone();
            Player player = player();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            club = new Item(ItemBase.DRIFTWOOD_CLUB);
            club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true});
            club.getSockets().get(0).setGem(ItemGenerator.gem(GemType.HEAVY_STRIKE));
            club.getSockets().get(1).setGem(ItemGenerator.gem(GemType.CHANCE_TO_BLEED));
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
            player.refreshSkills();
            game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            game.getMouse().placeAt(AWAY.x, AWAY.y);
        }

        protected SkillStats heavy() {
            return skillOf(GemType.HEAVY_STRIKE).computeStats(player());
        }

        // Viper Strike's numbers (spec 105) for her: its 60 % chance to poison for the skill's duration.
        protected SkillStats viper() {
            return new ActiveSkill(ItemGenerator.gem(GemType.VIPER_STRIKE)).computeStats(player());
        }

        // One hit of a skill on a monster (ZoneScene.hitOnce: hitMonster, the bleed or the poison roll forced to take),
        // then the looks it starts. A step runs after the zone's update of its tick, whose updateAilments has already
        // run: the look starts here on the hit's update, as for a hit landing inside ZoneScene.update.
        protected void ailingHit(Monster monster, SkillStats stats, boolean bleed) {
            ZoneScene zone = zone();
            zone.getCombat().forceBleedRolls(bleed);
            zone.getCombat().forcePoisonRolls(!bleed);
            zone.getCombat().hitOnce(monster, stats);
            zone.getCombat().forceBleedRolls(null);
            zone.getCombat().forcePoisonRolls(null);
            zone.getEffects().getAilmentEffects().startAilments(monster);
        }

        // The parts of the three postures that have a played emitter, and their names.
        protected java.util.List<ParticlePlayer.Phase> parts(AilmentArt art, java.util.List<String> names) {
            java.util.List<ParticlePlayer.Phase> phases = new java.util.ArrayList<>();
            for (int p = 0; p < 3; p++) {
                if (!art.getSteady(p).getSources().isEmpty()) {
                    phases.add(art.getSteady(p));
                    names.add(AilmentArt.NAMES[p] + ", steady");
                }
                if (!art.getRounds(p).getSources().isEmpty()) {
                    phases.add(art.getRounds(p));
                    names.add(AilmentArt.NAMES[p] + ", one-shot round");
                }
            }
            return phases;
        }

        // The most particles of one posture's play alive at once by the files (spec 109 AC9): each played emitter's
        // rate x (min(emitter_duration, the ailment's time) + lifetime), or rate x lifetime for a continuous one.
        protected static double playBound(AilmentArt art, int posture, double ailmentSeconds, StringBuilder terms) {
            double bound = 0;
            for (ParticlePlayer.Phase part : new ParticlePlayer.Phase[]{art.getSteady(posture), art.getRounds(posture)}) {
                for (ParticlePlayer.Source source : part.getSources()) {
                    ParticleFile.Emitter block = source.getBlock();
                    double rate = block.curve("rate", 0).mean();
                    boolean continuous = block.number("infinite", 0) != 0;
                    double term = continuous ? rate * source.getLifetime()
                            : rate * (Math.min(source.getDuration(), ailmentSeconds) + source.getLifetime());
                    bound += term;
                    terms.append(terms.length() == 0 ? "" : " + ").append(f("%s %.3f/s x %s = %.2f", block.label(), rate,
                            continuous ? f("lifetime %.3f s (continuous)", source.getLifetime())
                                    : f("(min(emitter_duration %.3f, %.1f) + lifetime %.3f) s", source.getDuration(),
                                    ailmentSeconds, source.getLifetime()), term));
                }
            }
            return bound;
        }
    }

    // Spec 109 AC1-AC8: run 1 with the effect on (the bleed shots a, b, walk, end; the poison shots a, b, end), run 2
    // with it off (shot no_effect at bleed_b's moment); the gameplay of both compared; a weaker bleed refused, three
    // poison stacks, the bleed's posture switches, a Drowned walking followed, the looks' end by the ailment and by death.
    static class AilmentEffects extends AilmentScript {
        private static final int BLEED = 1;
        private static final int POISON = 2;
        // Updates after the first poison stack of the second and third (100 ms apart, as g11_viper_strike).
        private static final int STACK_GAP = 6;
        // Updates after the bleed takes when the walker starts walking (bleed_b) and stops again (two switches).
        private static final int WALK_AT = 60;
        private static final int STOP_AT = 180;
        // When the life and mana are read for AC6 (5 s after the ailment starts).
        private static final int LIFE_AT = 300;
        // The Drowned stand on her left (degrees): the Dying Exile and his name lie on her right at the start.
        private static final double LEFT = 180;
        private int run;
        private int stage;
        private int startTick = -1;
        private int endTick = -1;
        private int endShotAt = -1;
        private boolean endShot;
        private int walkTick = -1;
        private int stopTick = -1;
        private int switchToWalk = -1;
        private int switchToStand = -1;
        private PacingDrowned walker;
        private SkillEffects.AilmentLook look;
        private ParticlePlayer.Play lookPlay;
        private int startedBefore;
        private int joinedBefore;
        private final java.util.List<String> samples = new java.util.ArrayList<>();
        private boolean samplesWithin = true;
        private double walked;
        private double lastX;
        private double lastY;
        private final String[] report = new String[3];
        private final StringBuilder runText = new StringBuilder();
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "ailment_effects";
        }

        @Override
        protected void script() {
            createCharacter(MARAUDER_NAME, CharacterClass.MARAUDER);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpMarauder();
                target = standing(PlayerCombat.ATTACK_REACH - 40, 3501, 1, LEFT);
                Player player = player();
                SkillStats heavy = heavy();
                SkillStats viper = viper();
                note(f("setup: the Strand, a new Marauder; a Driftwood Club with sockets %s in her hand (weapon class %s), "
                                + "Heavy Strike level 1 linked to Chance to Bleed level 1 (skill on key %s, supports \"%s\": "
                                + "bleed chance %.0f%%, bleed multiplier %.2f, as spec 031's bleed_use); Viper Strike's "
                                + "numbers for her (spec 105: poison chance %.0f%%, poison %.1f s); Drowned (life %.0f) put "
                                + "%.0f px from her, the strike's reach %.0f px (40 inside); the hits go through "
                                + "ZoneScene.hitOnce with the bleed or poison roll forced; the seeds of the skill effects and "
                                + "the damage rolls set to %d at the start of each run", sockets(club),
                        player.getWeaponClass(), player.getSkillBar().getKeyName(slotOf(GemType.HEAVY_STRIKE)),
                        skillOf(GemType.HEAVY_STRIKE).describeSupports(), heavy.bleedChance, heavy.bleedMultiplier,
                        viper.poisonChance, viper.poisonSeconds, LIFE, distance(target, player), PlayerCombat.ATTACK_REACH,
                        SEED));
                ailmentFileNotes();
                ailmentConstantNotes();
                ailmentSizeNotes();
                sameSeed();
            });
            for (int r = 1; r <= 2; r++) {
                bleedRun(r);
                poisonRun(r);
            }
            then(1, () -> {
                AilmentArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (bleed per second standing and walking, the bleed's "
                        + "and the poison's time, the stacks, the poison per second, the Drowned's life after 5 s, the "
                        + "mana) = " + report[1].equals(report[2]));
            });
            endsOnDeath();
            then(1, () -> game.getMouse().placeAt(AWAY.x, AWAY.y));
        }

        // A bleed on a Drowned that stands, then walks back and forth for 2 s, then stands until the bleed ends.
        private void bleedRun(int thisRun) {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                Player player = player();
                AilmentArt.setShown(thisRun == 1);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                player.setManaForTesting(player.getMaximumMana());
                double[] spot = openSpot(player.getFeetX() - (PlayerCombat.ATTACK_REACH - 40), player.getFeetY());
                walker = new PacingDrowned(spot[0], spot[1], 3502);
                walker.placeAt(spot[0], spot[1]);
                zone.prepare(walker);
                zone.getInstance().addMonsterNow(walker);
                walker.setMaximumLife(LIFE);
                walker.refillLife();
                // Up and down the screen, across the line to her.
                walker.directionX = 0;
                walker.directionY = 1;
                target = walker;
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                begin(thisRun, BLEED, effects.getAilmentEffects().getBleedLooksStarted());
                ailingHit(walker, heavy(), true);
                look = effects.getAilmentEffects().getBleedLooksStarted() > startedBefore ? effects.getAilmentEffects().getLastBleedLook() : null;
                lookPlay = look == null ? null : look.getSteady();
                runText.append(f("bleed %.4f/s standing; ", walker.getBleedBasePerSecond()));
                note(f("run %d: the effect %s, seeds %d; Heavy Strike's hit with the bleed forced on the standing Drowned: "
                                + "bleeding %b, %.4f per second, %.2f s left; bleed looks started %d; %s", thisRun,
                        AilmentArt.isShown() ? "on" : "off", SEED, walker.isBleeding(), walker.getBleedBasePerSecond(),
                        walker.getBleedSecondsLeft(), effects.getAilmentEffects().getBleedLooksStarted() - startedBefore, startText()));
                if (thisRun == 1) {
                    shot("ailment_bleed_a", walker);
                }
            });
            thenWhen(() -> endShot, 1, () -> {
            });
            then(1, () -> stage = 0);
        }

        // Three poison stacks 100 ms apart on a standing Drowned, until the last ends.
        private void poisonRun(int thisRun) {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                target = standing(PlayerCombat.ATTACK_REACH - 40, 3503, 1, LEFT);
                target.setMaximumLife(LIFE);
                target.refillLife();
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                begin(thisRun, POISON, effects.getAilmentEffects().getPoisonLooksStarted());
                joinedBefore = effects.getAilmentEffects().getPoisonStacksJoined();
                ailingHit(target, viper(), false);
                look = effects.getAilmentEffects().getPoisonLooksStarted() > startedBefore ? effects.getAilmentEffects().getLastPoisonLook() : null;
                lookPlay = look == null ? null : look.getSteady();
                note(f("run %d: the effect %s; Viper Strike's hit with the poison forced on a standing Drowned: stacks %d, "
                                + "%.4f per second, %.2f s left; poison looks started %d; %s", thisRun,
                        AilmentArt.isShown() ? "on" : "off", target.getPoisonStacks(), target.getPoisonDamagePerSecond(),
                        target.getPoisonStackSecondsLeft(0), effects.getAilmentEffects().getPoisonLooksStarted() - startedBefore, startText()));
                if (thisRun == 1) {
                    shot("ailment_poison_a", target);
                }
            });
            thenWhen(() -> endShot, 1, () -> {
            });
            then(1, () -> {
                stage = 0;
                report[thisRun] = runText.toString();
            });
        }

        private void begin(int thisRun, int thisStage, int started) {
            run = thisRun;
            stage = thisStage;
            // The step runs before this update's watch: counted from 0 there.
            startTick = ticks + 1;
            endTick = -1;
            endShotAt = -1;
            endShot = false;
            walkTick = -1;
            stopTick = -1;
            switchToWalk = -1;
            switchToStand = -1;
            samples.clear();
            samplesWithin = true;
            walked = 0;
            startedBefore = started;
            if (thisStage == BLEED) {
                runText.setLength(0);
            }
        }

        private String startText() {
            if (lookPlay == null) {
                return "no play (the effect off)";
            }
            double apart = Math.hypot(lookPlay.getX() - target.getFeetX(), lookPlay.getY() - target.getFeetY());
            return f("AC7 its play started on the ailment's update (age %d update, posture %s) at (%.1f, %.1f), the "
                            + "Drowned's feet (%.1f, %.1f): %.2f px apart (within 2 = %b)", lookPlay.getAge(),
                    AilmentArt.NAMES[look.getPosture()], lookPlay.getX(), lookPlay.getY(), target.getFeetX(),
                    target.getFeetY(), apart, apart <= 2);
        }

        @Override
        protected void watch() {
            if (stage == 0 || startTick < 0) {
                return;
            }
            int since = ticks - startTick;
            // The look's steady play now (a switch replaces it); kept once the look has stopped it.
            if (look != null && look.getSteady() != null) {
                lookPlay = look.getSteady();
            }
            if (stage == BLEED) {
                watchBleed(since);
            } else {
                watchPoison(since);
            }
            watchEnd(since);
        }

        private void watchBleed(int since) {
            SkillEffects effects = zone().getEffects();
            if (since == 30) {
                // AC6: a weaker bleed (half the running one) is refused and starts nothing.
                int before = effects.getAilmentEffects().getBleedLooksStarted();
                int replacedBefore = effects.getAilmentEffects().getBleedsReplaced();
                boolean took = walker.bleed(walker.getBleedBasePerSecond() / 2);
                effects.getAilmentEffects().startAilments(walker);
                note(f("run %d AC6 a weaker bleed (half the running %.4f/s) given at +500 ms: took %b; bleed looks started "
                                + "by it %d, replacements %d (0 plays = %b)", run, walker.getBleedBasePerSecond(), took,
                        effects.getAilmentEffects().getBleedLooksStarted() - before, effects.getAilmentEffects().getBleedsReplaced() - replacedBefore,
                        effects.getAilmentEffects().getBleedLooksStarted() == before && effects.getAilmentEffects().getBleedsReplaced() == replacedBefore));
            }
            if (since == WALK_AT) {
                runText.append(f("standing: %.4f/s now, moving %b; ", walker.getBleedDamagePerSecond(),
                        walker.isMovingNow()));
                shot(run == 1 ? "ailment_bleed_b" : "ailment_no_effect", walker);
                walker.walking = true;
            }
            if (since > WALK_AT && walkTick < 0 && walker.isMovingNow()) {
                walkTick = ticks;
                lastX = walker.getFeetX();
                lastY = walker.getFeetY();
            }
            if (walkTick >= 0 && switchToWalk < 0 && look != null && look.getPosture() == AilmentArt.BLEED_WALKING) {
                switchToWalk = ticks;
                note(f("run %d AC7 switch 1: isMovingNow() turned true on tick +%d, the look took the walking posture on "
                                + "tick +%d (within 1 update = %b); the standing play stopped emitting, the walking one "
                                + "started (switches counted %d)", run, walkTick - startTick, ticks - startTick,
                        ticks - walkTick <= 1, effects.getAilmentEffects().getBleedSwitches()));
            }
            if (walkTick >= 0 && ticks - walkTick == SECOND) {
                runText.append(f("walking: %.4f/s, moving %b; ", walker.getBleedDamagePerSecond(), walker.isMovingNow()));
                if (run == 1) {
                    shot("ailment_bleed_walk", walker);
                }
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
                    note(f("run %d AC7 10 samples of the walking bleeding Drowned (every 4 updates): %s; walked %.1f px; "
                            + "all within 2 px = %b", run, String.join(" | ", samples), walked, samplesWithin));
                }
            }
            if (since == STOP_AT) {
                walker.walking = false;
            }
            if (since > STOP_AT && stopTick < 0 && !walker.isMovingNow() && walker.isBleeding()) {
                stopTick = ticks;
            }
            if (stopTick >= 0 && switchToStand < 0 && look != null && look.getPosture() == AilmentArt.BLEED_STANDING
                    && walker.isBleeding()) {
                switchToStand = ticks;
                note(f("run %d AC7 switch 2: isMovingNow() turned false on tick +%d, the look took the standing posture on "
                                + "tick +%d (within 1 update = %b); switches counted %d", run, stopTick - startTick,
                        ticks - startTick, ticks - stopTick <= 1, effects.getAilmentEffects().getBleedSwitches()));
            }
            if (since == LIFE_AT) {
                runText.append(f("the bleeding Drowned's life after 5 s %.4f; mana %.2f; ", walker.getLife(),
                        player().getMana()));
            }
        }

        private void watchPoison(int since) {
            SkillEffects effects = zone().getEffects();
            if (since == STACK_GAP || since == 2 * STACK_GAP) {
                ailingHit(target, viper(), false);
            }
            if (since == SECOND) {
                int stacks = target.getPoisonStacks();
                runText.append(f("poison: %d stacks, %.4f/s; ", stacks, target.getPoisonDamagePerSecond()));
                note(f("run %d AC6 1 s after the first stack: %d stacks (3 = %b), poison %.4f/s; poison looks started by "
                                + "the three %d (1 = %b), stacks joined to it %d (no new play)", run, stacks, stacks == 3,
                        target.getPoisonDamagePerSecond(), effects.getAilmentEffects().getPoisonLooksStarted() - startedBefore,
                        effects.getAilmentEffects().getPoisonLooksStarted() - startedBefore == 1 || !AilmentArt.isShown(),
                        effects.getAilmentEffects().getPoisonStacksJoined() - joinedBefore));
                if (run == 1) {
                    shot("ailment_poison_b", target);
                }
            }
            if (since == LIFE_AT) {
                runText.append(f("the poisoned Drowned's life after 5 s %.4f; mana %.2f", target.getLife(),
                        player().getMana()));
            }
        }

        // The ailment's end: the update its look stops, then the end shot `longest lifetime + 2 updates` later.
        private void watchEnd(int since) {
            SkillEffects effects = zone().getEffects();
            boolean ails = stage == BLEED ? target.isBleeding() : target.isPoisoned();
            int posture = stage == BLEED ? AilmentArt.BLEED_STANDING : AilmentArt.POISON;
            if (endTick < 0 && !ails && since > 0) {
                endTick = ticks;
                boolean following = false;
                for (SkillEffects.AilmentLook each : effects.getAilmentEffects().getAilmentLooks()) {
                    following |= each.getMonster() == target;
                }
                double longest = effects.getAilmentEffects().getAilmentArt().longestLife(stage == BLEED ? AilmentArt.BLEED_WALKING : posture);
                longest = Math.max(longest, effects.getAilmentEffects().getAilmentArt().longestLife(posture));
                endShotAt = ticks + (int) Math.ceil(longest / DT - 1e-9) + 2;
                String what = stage == BLEED ? "bleed" : "poison";
                runText.append(f("%s time %.2f s; ", what, since / (double) SECOND));
                note(f("run %d AC7 the %s ended on tick +%d (%.2f s; %s +- 0.2 = %b); its look still following the "
                                + "Drowned %b; its plays stopped emitting on that update = %b", run, what, since,
                        since / (double) SECOND, stage == BLEED ? "5 s" : "the skill's 4 s + the third stack's 200 ms",
                        Math.abs(since / (double) SECOND - (stage == BLEED ? 5 : 4 + 2 * STACK_GAP / (double) SECOND))
                                <= 0.2, following, lookPlay == null ? !AilmentArt.isShown() : lookPlay.isStopped()));
            }
            if (endShotAt >= 0 && ticks == endShotAt) {
                if (run == 1) {
                    shot(stage == BLEED ? "ailment_bleed_end" : "ailment_poison_end", target);
                }
                note(f("run %d AC3 %d updates after the %s ended (the longest life + 2 updates): live ailment particles %d, "
                                + "plays alive %d (0 = %b)", run, ticks - endTick, stage == BLEED ? "bleed" : "poison",
                        effects.getAilmentEffects().countAilmentParticles(), effects.getAilmentEffects().getAilmentPlays().size(),
                        effects.getAilmentEffects().countAilmentParticles() == 0));
                endShot = true;
            }
        }

        private void shot(String name, Monster monster) {
            if (!taken.add(name)) {
                return;
            }
            FrameCapture.request(name);
            SkillEffects effects = zone().getEffects();
            int[] lit = litAround(effects.getAilmentEffects().getAilmentPlays(), monster.getFeetX(), monster.getFeetY());
            // From the hit's own step `ticks` is not counted yet for this update: that shot is the start's update.
            int since = Math.max(0, ticks - startTick);
            note(f("AC5 %s: run %d, %d updates (%d ms) after the ailment started; bleeding %b (%.2f s left, moving %b), "
                            + "poison stacks %d; looks following %d, plays %d, live particles %d; lit pixels of the "
                            + "ailment plays drawn alone round the Drowned's feet %d (farthest %d px); the bleed mark "
                            + "(Hud.drawBleedMark) and the floating numbers stay", name, run, since, since * 1000 / 60,
                    monster.isBleeding(), monster.getBleedSecondsLeft(),
                    monster.isMovingNow(), monster.getPoisonStacks(), effects.getAilmentEffects().getAilmentLooks().size(),
                    effects.getAilmentEffects().getAilmentPlays().size(), effects.getAilmentEffects().countAilmentParticles(), lit[0], lit[1]));
        }

        // AC1, AC2, AC3: the files, what is played and what not, and why; each played emitter; its timing headless.
        private void ailmentFileNotes() {
            AilmentArt art = zone().getEffects().getAilmentEffects().getAilmentArt();
            if (!art.getMissing().isEmpty()) {
                note("AC1 not loaded: " + art.getMissing() + "  <-- WRONG");
            }
            String[] labels = {"Bleed", "Poison"};
            String[] paths = {AilmentArt.BLEED_FILE, AilmentArt.POISON_FILE};
            String[] folders = {AilmentArt.BLEED_FOLDER, AilmentArt.POISON_FOLDER};
            int[] postures = {AilmentArt.BLEED_STANDING, AilmentArt.POISON};
            for (int f = 0; f < 2; f++) {
                ParticleFile file = art.getFile(postures[f]);
                if (file == null) {
                    note("AC1 " + labels[f] + " particle file not read  <-- WRONG");
                    continue;
                }
                note(f("AC1 %s: resources/%s exists: %d lines; emitters read %d (header count %d), trails %d (header %d), "
                                + "mesh %d, distortion %d (header counts %d, %d); `unread` lines %d, `raw` lines %d",
                        labels[f], file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                        file.getTrails().size(), file.declaredCount("trails"),
                        file.getEmitters().stream().filter(ParticleFile.Emitter::isMesh).count(),
                        file.getEmitters().stream().filter(ParticleFile.Emitter::isDistortion).count(),
                        file.declaredCount("mesh"), file.declaredCount("distortion"), file.getUnreadLines(),
                        file.getRawLines()));
                for (String line : GameMaterial.readText(paths[f]).split("\\R")) {
                    if (line.startsWith("note ") || line.startsWith("from ") || line.startsWith("unread ")
                            || line.startsWith("count ")) {
                        note("AC1 " + labels[f] + " file header: " + line);
                    }
                }
                note("AC1 " + labels[f] + " visited " + file.getVisited().size() + " (.epk, .pet, .ao, .mat; no .trl "
                        + "reached): " + String.join("; ", file.getVisited()));
                java.util.List<String> textures = new java.util.ArrayList<>();
                for (ParticleFile.Emitter block : file.getBlocks()) {
                    String texture = block.text("texture", "-");
                    if (!texture.equals("-") && !textures.contains(texture)) {
                        textures.add(texture);
                    }
                }
                int present = 0;
                for (String texture : textures) {
                    present += ScenarioRegistry.class.getClassLoader().getResource(folders[f] + texture) != null ? 1 : 0;
                }
                note(f("AC1 %s textures named %d, PNG present beside the file %d: all present %b (%s)", labels[f],
                        textures.size(), present, present == textures.size(), textures));
                for (ParticleFile.Emitter block : file.getBlocks()) {
                    java.util.List<String> given = art.getGiven().get(block);
                    note("AC1 " + labels[f] + " block " + block.label() + " (" + block.texture() + ", type " + block.type()
                            + ", face " + block.face() + "): " + (given == null || given.isEmpty() ? "no start line names "
                            + "a played .epk" : String.join("; ", given)));
                }
                java.util.Map<String, Integer> raws = new java.util.TreeMap<>();
                for (ParticleFile.Emitter block : file.getBlocks()) {
                    for (String value : block.all("raw")) {
                        raws.merge(value.trim().split("\\s+")[0], 1, Integer::sum);
                    }
                }
                note("AC1 " + labels[f] + " `raw` lines, by name: " + raws + "; none read by the player");
            }
            for (int p = 0; p < 3; p++) {
                for (ParticlePlayer.Phase part : new ParticlePlayer.Phase[]{art.getSteady(p), art.getRounds(p)}) {
                    for (java.util.Map.Entry<ParticleFile.Emitter, String> left : part.getNotDrawn().entrySet()) {
                        note("AC1 " + AilmentArt.NAMES[p] + ": not played " + left.getKey().label() + " ("
                                + left.getKey().texture() + "): " + left.getValue());
                    }
                }
            }
            note("AC1 the size ladder (logged by name, not exported): T:buffvisuals r145 puncture EPKFiles1 = standing.epk, "
                    + "standing.epk, mid_standing.epk, large_standing.epk; r146 puncture_moving = walking.epk, walking.epk, "
                    + "mid_walking.epk, large_walking.epk; r11 poison = poisoned_02.epk, poisoned_02.epk, "
                    + "monsters/mid_monsters/poisoned_02.epk, monsters/large_monsters/poisoned_02.epk (EPKFiles2 "
                    + "NoEffect.epk). The table names no size: the first entry read as the small monsters' file, the mid_ "
                    + "and large_ ones by their names (UNVERIFIED)");
            note("AC1 bone group: each .epk's ParticleEffect names a bone glob the exporter does not read (the files' "
                    + "`unread epk_feature ... ParticleEffect not read` lines; the tool's translation in "
                    + "C:/Projects/poe-extract/out/t02/<skill>/json gives `root` for standing.epk and walking.epk, "
                    + "`frameupper` for poisoned_02.epk); the project has no skeleton for the Drowned: every play at the "
                    + "monster's feet (UNVERIFIED, as spec 108)");
            for (String line : art.getRoundNotes()) {
                note("AC1 loop or one-shot: " + line);
            }
            note("AC1 loop or one-shot (read from the files): every played emitter but one is `infinite 1` (steady: it "
                    + "emits for as long as the ailment lasts); mid.pet#3 is `infinite 0` (one burst of rate x "
                    + "emitter_duration), played again each round while the bleed walks");
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<ParticlePlayer.Phase> phases = parts(art, names);
            String[] moments = new String[names.size()];
            for (int i = 0; i < moments.length; i++) {
                moments[i] = names.get(i).startsWith("poison") ? "on the poisoned monster from the update of its first "
                        + "stack until its last stack ends or it dies, following its feet" : names.get(i).contains("walking")
                        ? "on the bleeding monster while Monster.isMovingNow() is true" : "on the bleeding monster while "
                        + "it stands, from the update the bleed takes until it ends, is replaced or the monster dies";
            }
            emitterNotes("Ailment", names.toArray(new String[0]), phases.toArray(new ParticlePlayer.Phase[0]), moments);
            note("AC2 no emitter plays that the files do not name: each source is a block of up.pet / mid.pet "
                    + "(bleed_particles.txt) or poisoned_02.pet (poison_particles.txt), started by the posture's .epk");
            lifetimeNotes("Ailment", names.toArray(new String[0]), phases.toArray(new ParticlePlayer.Phase[0]), 60);
            note(f("AC9 warm-up at loading %.2f ms; pictures prepared %d", art.getWarmUpMillis(), art.countPictures()));
        }

        private void ailmentConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the files' sizes, speeds or times", Player.PIXELS_PER_UNIT,
                    K));
            note("AC4 constants the change adds: none that change the effect. AilmentArt: the folder, file and .epk names, "
                    + "the posture names and the table rows' names (text), WARM_UP_LIMIT = 120 updates (a warm-up play's "
                    + "longest run at loading, the other arts' value). Monster: two counters (bleeds taken, poison stacks "
                    + "added) the looks read. SkillEffects, ZoneScene: none");
            note("AC4 removed (scope 5): nothing. The bleed mark (Hud.drawBleedMark), the floating numbers, the blood drops "
                    + "and spec 105's green haze over a poisoned body (Monster.draw) stay; the game's effect is drawn with "
                    + "them");
        }

        // Scope 4: each posture played headless at the Drowned's feet for 2 s: the largest extent of its lit pixels
        // against the Drowned's drawn height.
        private void ailmentSizeNotes() {
            AilmentArt art = zone().getEffects().getAilmentEffects().getAilmentArt();
            int height = target.getSprite(Creature.State.IDLE).getShownHeight();
            for (int p = 0; p < 3; p++) {
                java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>();
                ParticlePlayer.Play steady = art.startSteady(p, target.getFeetX(), target.getFeetY(), 4242);
                ParticlePlayer.Play round = art.startRound(p, target.getFeetX(), target.getFeetY(), 4243);
                if (steady != null) {
                    plays.add(steady);
                }
                if (round != null) {
                    plays.add(round);
                }
                int farthest = 0;
                StringBuilder curve = new StringBuilder();
                for (int u = 1; u <= 120; u++) {
                    for (ParticlePlayer.Play play : plays) {
                        play.update();
                    }
                    if (u % 10 == 0) {
                        int[] lit = litAround(plays, target.getFeetX(), target.getFeetY());
                        farthest = Math.max(farthest, lit[1]);
                        curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", u * 1000 / 60, lit[0],
                                lit[1]));
                    }
                }
                note("scope 4 " + AilmentArt.NAMES[p] + " headless play (seed 4242) at the Drowned's feet: lit pixels and "
                        + "the farthest lit pixel from the feet by time: " + curve);
                note(f("scope 4 %s: the lit pixels reach %d px from the Drowned's feet at their largest extent; the "
                                + "Drowned's drawn height %d px; ratio %.2f. Not resized: a mismatch is a FINDING",
                        AilmentArt.NAMES[p], farthest, height, farthest / (double) height));
            }
        }

        // AC8: each ailment's plays headless from the same seed twice (a new SkillEffects each), positions 300 ms after
        // they start.
        private void sameSeed() {
            for (boolean poison : new boolean[]{false, true}) {
                java.util.List<double[]> one = headless(4242, poison);
                java.util.List<double[]> two = headless(4242, poison);
                int sampled = 0;
                int equal = 0;
                for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                    for (int c = 0; c < 2 && sampled < 32; c++) {
                        sampled++;
                        equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                    }
                }
                note(f("AC8 %s: the looks headless (a new SkillEffects seeded 4242, twice, on %d standing Drowned 60 px "
                                + "apart), 300 ms (18 updates) after they start: live particles %d and %d; %d of %d sampled "
                                + "values (x, y) equal (32 of 32 = %b)", poison ? "poison" : "bleed", SAME_SEED_MONSTERS,
                        one.size(), two.size(), equal, sampled, equal == sampled && sampled == 32));
            }
        }

        private static final int SAME_SEED_MONSTERS = 4;

        private java.util.List<double[]> headless(long seed, boolean poison) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            java.util.List<Monster> still = new java.util.ArrayList<>();
            for (int m = 0; m < SAME_SEED_MONSTERS; m++) {
                Monster drowned = new StandingDrowned(target.getFeetX() + 60 * m, target.getFeetY(), 3599 + m, 1);
                drowned.placeAt(target.getFeetX() + 60 * m, target.getFeetY());
                if (poison) {
                    drowned.poison(1, 4);
                } else {
                    drowned.bleed(1);
                }
                still.add(drowned);
            }
            for (int i = 0; i < 18; i++) {
                effects.getAilmentEffects().updateAilments(still);
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getAilmentEffects().getAilmentPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }

        // AC7: a bleeding and poisoned Drowned killed by a hit: its looks stop emitting on that update.
        private void endsOnDeath() {
            then(SECOND, () -> {
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                Monster doomed = standing(PlayerCombat.ATTACK_REACH - 40, 3505, 1, LEFT);
                doomed.setMaximumLife(LIFE);
                doomed.refillLife();
                target = doomed;
                SkillEffects effects = zone.getEffects();
                ailingHit(doomed, heavy(), true);
                ailingHit(doomed, viper(), false);
                SkillEffects.AilmentLook bleed = effects.getAilmentEffects().getLastBleedLook();
                SkillEffects.AilmentLook poison = effects.getAilmentEffects().getLastPoisonLook();
                ParticlePlayer.Play bleedPlay = bleed.getMonster() == doomed ? bleed.getSteady() : null;
                ParticlePlayer.Play poisonPlay = poison.getMonster() == doomed ? poison.getSteady() : null;
                // Its life down to 1 (test set-up), so the next hit kills it.
                doomed.setMaximumLife(1);
                doomed.refillLife();
                zone.getCombat().forceBleedRolls(false);
                zone.getCombat().hitOnce(doomed, heavy());
                zone.getCombat().forceBleedRolls(null);
                // The zone's updateAilments of this tick has run: the stop it gives on the death's update.
                effects.getAilmentEffects().updateAilments(zone.getInstance().getMonsters());
                note(f("AC7 ends on death: a bleeding and poisoned Drowned (looks started: bleed %b, poison %b) killed by "
                                + "a hit: dead = %b, bleeding %b, poisoned %b; its bleed play stopped emitting on that update "
                                + "= %b, its poison play = %b; looks still following it %d", bleedPlay != null,
                        poisonPlay != null, doomed.isDead(), doomed.isBleeding(), doomed.isPoisoned(),
                        bleedPlay != null && bleedPlay.isStopped(), poisonPlay != null && poisonPlay.isStopped(),
                        effects.getAilmentEffects().getAilmentLooks().size()));
            });
            then(90, () -> note(f("AC6 after both ailments ended and their effect finished: live ailment particles %d, "
                            + "plays %d (0 = %b)", zone().getEffects().getAilmentEffects().countAilmentParticles(),
                    zone().getEffects().getAilmentEffects().getAilmentPlays().size(), zone().getEffects().getAilmentEffects().countAilmentParticles() == 0)));
        }
    }

    // Spec 109 AC9: five standing Drowned each bleeding and five each poisoned with three stacks (ten looks at once);
    // 300 updates: frame times, peak live particles against the bound the files give, new pictures made while drawing.
    static class AilmentEffectsFrameTime extends AilmentScript {
        private static final int RUN = 300;
        // Each poison stack's time here (test set-up): longer than the run, so the five stay poisoned all through.
        private static final double STACK_SECONDS = 6;
        private final java.util.List<Monster> bleeding = new java.util.ArrayList<>();
        private final java.util.List<Monster> poisoned = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int lastMade;
        private int fewestAiling = Integer.MAX_VALUE;
        private double bound;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "ailment_effects_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(MARAUDER_NAME, CharacterClass.MARAUDER);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                setUpMarauder();
            });
            then(1, () -> {
                for (int i = 0; i < 10; i++) {
                    // Inside her reach, 36 degrees apart around her.
                    Monster drowned = standing(90, 3600 + i, 1, -90 + i * 36);
                    drowned.setMaximumLife(LIFE);
                    drowned.refillLife();
                    (i % 2 == 0 ? bleeding : poisoned).add(drowned);
                }
                target = bleeding.get(0);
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
                note(frameTimeSummary("AC9 " + RUN + " updates, ten ailing Drowned (fewest ailing during the run "
                        + fewestAiling + ", all ten = " + (fewestAiling == 10) + ")", measured));
                note(frameLimits("AC9", measured));
                note(f("AC9 peak live ailment particles %d; the bound %.1f, 1.5 x = %.1f: peak under it = %b", peak, bound,
                        1.5 * bound, peak < 1.5 * bound));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                        + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0), madeAfterFirst,
                        Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        // The run's first update: five bled by Heavy Strike's hit, five given three stacks by Viper Strike's hits (the
        // bleed's 5 s and the stacks' STACK_SECONDS outlast the 300 updates that follow), and the bound.
        private void ailAll() {
            ZoneScene zone = zone();
            SkillStats heavy = heavy();
            for (Monster drowned : bleeding) {
                ailingHit(drowned, heavy, true);
            }
            SkillStats viper = viper();
            viper.poisonSeconds = STACK_SECONDS;
            for (Monster drowned : poisoned) {
                for (int stack = 0; stack < 3; stack++) {
                    ailingHit(drowned, viper, false);
                }
            }
            AilmentArt art = zone.getEffects().getAilmentEffects().getAilmentArt();
            StringBuilder bleedTerms = new StringBuilder();
            StringBuilder poisonTerms = new StringBuilder();
            double perBleed = playBound(art, AilmentArt.BLEED_STANDING, 5, bleedTerms);
            double perPoison = playBound(art, AilmentArt.POISON, STACK_SECONDS, poisonTerms);
            bound = perBleed * bleeding.size() + perPoison * poisoned.size();
            note(f("AC9 setup: ten standing Drowned (life %.0f) 90 px around her: five bled by Heavy Strike's hit (bleed "
                            + "forced), five given three stacks by three Viper Strike hits (poison forced; the stacks' time "
                            + "set to %.0f s in that copy of the skill's numbers, test set-up so the poison lasts the run); "
                            + "bleeding %d, poisoned with 3 stacks %d; looks %d", LIFE, STACK_SECONDS, countBleeding(),
                    countPoisoned(), zone.getEffects().getAilmentEffects().getAilmentLooks().size()));
            note(f("AC9 bound from the files: a bleed (standing) play %s = %.2f; a poison play %s = %.2f; x 5 each = "
                    + "%.1f; 1.5 x = %.1f", bleedTerms, perBleed, poisonTerms, perPoison, bound, 1.5 * bound));
        }

        private int countBleeding() {
            int count = 0;
            for (Monster drowned : bleeding) {
                count += drowned.isBleeding() ? 1 : 0;
            }
            return count;
        }

        private int countPoisoned() {
            int count = 0;
            for (Monster drowned : poisoned) {
                count += drowned.getPoisonStacks() == 3 ? 1 : 0;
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
                ailAll();
                lastMade = ParticlePlayer.getImagesMade();
            }
            peak = Math.max(peak, effects.getAilmentEffects().countAilmentParticles());
            fewestAiling = Math.min(fewestAiling, countBleeding() + countPoisoned());
            if (update >= 150 && !shotTaken) {
                shotTaken = true;
                FrameCapture.request("ailment_effects_frame_time");
                note(f("AC9 shot ailment_effects_frame_time: update %d, bleeding %d, poisoned %d, looks %d, live "
                                + "particles %d", update, countBleeding(), countPoisoned(),
                        effects.getAilmentEffects().getAilmentLooks().size(), effects.getAilmentEffects().countAilmentParticles()));
            }
        }
    }
}
