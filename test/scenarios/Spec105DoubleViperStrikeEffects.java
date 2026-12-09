package scenarios;

import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.effects.DoubleStrikeArt;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.effects.ViperStrikeArt;
import Exile.world.ZoneExits;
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
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 105-double-viper-strike-effects:
// Play Double Strike's slashes and Viper Strike's poison strike from the game's particle data.
public final class Spec105DoubleViperStrikeEffects {
    private Spec105DoubleViperStrikeEffects() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("double_strike_effect", DoubleStrikeEffect::new);
        registry.register("viper_strike_effect", ViperStrikeEffect::new);
        registry.register("strike_effects_frame_time", StrikeEffectsFrameTime::new);
    }

    // Spec 105 AC1-AC5, AC7-AC9 for Double Strike: a new Duelist on the Strand with the beach's Rusted Sword and a level
    // 1 Double Strike, one standing Drowned 40 px inside his reach, the seeds fixed. Runs: 1 the effect on (shots a, b,
    // c), 2 the effect off (no_effect), 3 the Drowned bleeding (d, the bleedslash files), 4 every attack roll missing.
    static class DoubleStrikeEffect extends StrikeEffectScript {
        private static final String[] SHOTS = {"double_strike_effect_a", "double_strike_effect_b",
                "double_strike_effect_c", "double_strike_effect_d", "double_strike_effect_no_effect"};
        private int run;
        private int pressTick = -1;
        private int mark;
        private int seen;
        private int startedBefore;
        private double manaBefore;
        private final java.util.List<Integer> strikeTicks = new java.util.ArrayList<>();
        private final java.util.List<Integer> playTicks = new java.util.ArrayList<>();
        private final java.util.List<String> hitTexts = new java.util.ArrayList<>();
        private final String[] report = new String[5];
        private int goneTick;
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "double_strike_effect";
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                sword = ground.item();
                player.getInventory().add(sword);
                strikeGem = ItemGenerator.gem(GemType.DOUBLE_STRIKE);
                bleedGem = ItemGenerator.gem(GemType.CHANCE_TO_BLEED);
                gemInGloves(strikeGem);
                target = standing(PlayerCombat.ATTACK_REACH - 40, 2001, 1);
                target.setMaximumLife(LIFE);
                target.refillLife();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("setup: the Strand, a new Duelist; the beach's %s (%s) in the bag, Double Strike level %d in a "
                                + "green socket of gloves he wears and no weapon (AC8's check); a standing Drowned (life "
                                + "%.0f) %.0f px away, the strike's reach %.0f px (40 inside = %b); the seeds of the "
                                + "skill effects and the damage rolls set to %d at the start of each run", sword.getName(),
                        sword.getBase(), strikeGem.getGemLevel(), LIFE, distance(target, player), PlayerCombat.ATTACK_REACH,
                        Math.abs(distance(target, player) - (PlayerCombat.ATTACK_REACH - 40)) < 1, SEED));
            });
            noWeapon();
            then(1, () -> {
                glovesOff();
                armSword(false);
                Player player = player();
                note(f("the Rusted Sword equipped (weapon class %s), Double Strike alone in its first socket (level %d); "
                                + "skill on key %s", player.getWeaponClass(), strikeGem.getGemLevel(),
                        player.getSkillBar().getKeyName(slotOf(GemType.DOUBLE_STRIKE))));
                DoubleStrikeArt art = zone().getEffects().getStrikeHits().getDoubleArt();
                ParticlePlayer.Phase[] phases = new ParticlePlayer.Phase[4];
                for (int p = 0; p < 4; p++) {
                    phases[p] = art.getPart(p);
                }
                note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/double_strike_02/*\"): "
                        + "melee_trail_test.ao, ds_claw.ao, ds_one_hand.ao, ds_two_hand.ao, ds_staff.ao, "
                        + "ds_staff_offhand.ao, double_strike_claw.epk, double_strike_onehand.epk, "
                        + "double_strike_twohand.epk, double_strike_staffmain.epk, double_strike_staffoff.epk, "
                        + "doubleslash_01.ao, doubleslash_02.ao, bleedslash_01.ao, bleedslash_02.ao (15 files); the four "
                        + "the spec names all exist and were exported, none missing; the others (weapon trails per "
                        + "weapon, a test trail) no table row of the spec names: not exported");
                for (int p = 0; p < 4; p++) {
                    note("AC1 part \"" + DoubleStrikeArt.EFFECT_FILES[p] + "\" picked by " + DoubleStrikeArt.PICKED_BY[p]
                            + " (its row's file; T:grantedeffects r280 Animation null: the picking by miscanimated ids "
                            + "is UNVERIFIED, and that 1 is the first strike too)");
                }
                fileNotes("Double Strike", art.getFile(), DoubleStrikeArt.FOLDER, DoubleStrikeArt.EFFECT_FILES, phases,
                        art.getGiven());
                emitterNotes("Double Strike", DoubleStrikeArt.EFFECT_FILES, phases, new String[]{
                        "at the first strike's hit, at the struck monster's feet, along the blow",
                        "at the second strike's hit (9 updates after the first), at the struck monster's feet, along "
                                + "the blow",
                        "instead of doubleslash_01 when the struck monster bleeds as the first strike lands",
                        "instead of doubleslash_02 when the struck monster bleeds as the second strike lands"});
                note("AC2 direction: every played emitter of slash_impact.pet and slash_impact_bleeding.pet sends its "
                        + "particles along its play's direction (spread 0.22 to 0.47 rad round it, or 0; speeds up to "
                        + "2000 units/s, negative ones backward): the emitters use a direction, so each play is turned "
                        + "along the blow (player to monster). The game turns them along bone group slash_01 "
                        + "(aux_slash_direction01 -> aux_slash) for file 1 and slash_02 (aux_slash_direction02 -> "
                        + "aux_slash) for file 2, bones of doubleslash.ast not read: both read as the blow's direction "
                        + "(UNVERIFIED; the second slash's own angle is not shown)");
                note("AC2 no emitter plays that the file does not name: the sources are the file's blocks, each in the "
                        + "parts its own start lines name");
                lifetimeNotes("Double Strike", DoubleStrikeArt.EFFECT_FILES, phases, 0);
                constantNotes();
                sizeNotes("Double Strike", DoubleStrikeArt.EFFECT_FILES[0], phases[0], target.getFeetX(),
                        target.getFeetY(), Integer.MAX_VALUE);
                sizeNotes("Double Strike", DoubleStrikeArt.EFFECT_FILES[2], phases[2], target.getFeetX(),
                        target.getFeetY(), Integer.MAX_VALUE);
                sameSeed();
            });
            for (int r = 1; r <= 4; r++) {
                strike(r);
            }
            then(1, () -> {
                DoubleStrikeArt.setShown(true);
                note("AC7 effect on:  " + report[1]);
                note("AC7 effect off: " + report[2]);
                note("AC7 gameplay equal with the effect on and off (strike updates after the press, each strike's "
                        + "damage, bleed, mana, life after) = " + report[1].equals(report[2]));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
        }

        // AC8: the key with no weapon: refused, no play.
        private void noWeapon() {
            then(3, () -> {
                aimAt(target);
                player().setManaForTesting(player().getMaximumMana());
                startedBefore = zone().getEffects().getStrikeHits().getDoublesStarted();
                pressKey(game, strikeKey(), true);
            });
            then(2, () -> pressKey(game, strikeKey(), false));
            then(40, () -> {
            });
            then(1, () -> note(f("AC8 no weapon (weapon class %s): Double Strike's key pressed with the Drowned in reach: "
                            + "middle line \"%s\"; effect plays started %d (0 = %b)", player().getWeaponClass(),
                    zone().getClosedLine(), zone().getEffects().getStrikeHits().getDoublesStarted() - startedBefore,
                    zone().getEffects().getStrikeHits().getDoublesStarted() == startedBefore)));
            // The refusal's middle line gone before the pictures.
            then(ZoneExits.CLOSED_LINE_UPDATES + 10, () -> {
            });
        }

        // One use of the key, the seeds reset, then the run's report.
        private void strike(int thisRun) {
            thenWhen(() -> player().getState() != Creature.State.ATTACK, 30, () -> {
                run = 0;
                ZoneScene zone = zone();
                DoubleStrikeArt.setShown(thisRun != 2);
                zone.getCombat().forceAttackRolls(thisRun != 4);
                // The strike's own bleed roll forced to fail: runs 1 and 2 play the plain files on both strikes.
                zone.getCombat().forceBleedRolls(false);
                target.refillLife();
                if (thisRun == 3) {
                    zone.getCombat().forceBleedRolls(true);
                    zone.getCombat().hitOnce(target, skillOf(GemType.DOUBLE_STRIKE).computeStats(player()));
                    zone.getCombat().forceBleedRolls(false);
                }
                aimAt(target);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                player().setManaForTesting(player().getMaximumMana());
                manaBefore = player().getMana();
                java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
                mark = strikes.isEmpty() ? -1 : strikes.get(0);
                seen = 0;
                strikeTicks.clear();
                playTicks.clear();
                hitTexts.clear();
                goneTick = -1;
                startedBefore = zone.getEffects().getStrikeHits().getDoublesStarted();
                pressTick = ticks;
                run = thisRun;
                note(f("run %d: the effect %s, attack rolls forced to %s, the strike's bleed roll forced to fail%s; seeds "
                                + "%d; the Drowned's life %.1f, bleeding %b", thisRun, DoubleStrikeArt.isShown() ? "on"
                                : "off", thisRun == 4 ? "miss" : "hit", thisRun == 3 ? " (the Drowned made bleeding "
                                + "before by one forced hit)" : "", SEED, target.getLife(), target.isBleeding()));
                pressKey(game, strikeKey(), true);
            });
            then(2, () -> pressKey(game, strikeKey(), false));
            then(150, () -> {
            });
            then(1, () -> {
                report[thisRun] = runReport();
                if (thisRun >= 3) {
                    note("run " + thisRun + ": " + report[thisRun]);
                }
                run = 0;
            });
        }

        private String runReport() {
            StringBuilder text = new StringBuilder(f("mana %.4f before the press, use's cost %.1f (spec 101's log: 7 "
                            + "without the support = %b)", manaBefore, zone().getCombat().getLastUseStats().manaCost,
                    zone().getCombat().getLastUseStats().manaCost == 7));
            text.append("; strikes at updates after the press ");
            for (int i = 0; i < strikeTicks.size(); i++) {
                text.append(i == 0 ? "" : ", ").append("+").append(strikeTicks.get(i) - pressTick).append(" (")
                        .append(hitTexts.get(i)).append(")");
            }
            text.append(f("; gap %s updates (9 = 150 ms at 60 a second); the Drowned's life after %.4f, bleeding %b",
                    strikeTicks.size() == 2 ? String.valueOf(strikeTicks.get(1) - strikeTicks.get(0)) : "-",
                    target.getLife(), target.isBleeding()));
            return text.toString();
        }

        @Override
        protected void watch() {
            if (run == 0) {
                return;
            }
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
            if (!strikes.isEmpty() && strikes.get(0) != mark && strikes.size() > seen) {
                seen++;
                strikeTicks.add(ticks);
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                hitTexts.add(struck.isEmpty() || struck.get(0).hit() == null ? "missed"
                        : f("hit %.4f physical", struck.get(0).hit().total()));
                if (seen == 1) {
                    game.getMouse().placeAt(AWAY.x, AWAY.y);
                }
            }
            int started = effects.getStrikeHits().getDoublesStarted() - startedBefore;
            if (started > playTicks.size()) {
                playTicks.add(ticks);
                ParticlePlayer.Play play = effects.getStrikeHits().getLastDouble();
                int part = -1;
                for (int p = 0; p < 4; p++) {
                    part = play.getPhase() == effects.getStrikeHits().getDoubleArt().getPart(p) ? p : part;
                }
                double angle = Math.atan2(target.getFeetY() - player().getFeetY(),
                        target.getFeetX() - player().getFeetX());
                note(f("AC8 run %d play %d started on update +%d after the press (strike %d's update +%d: same = %b); "
                                + "part %s (%s); centre (%.1f, %.1f), the Drowned's feet (%.1f, %.1f): %.2f px apart "
                                + "(within 2 = %b); blow direction %.1f degrees%s", run, playTicks.size(), ticks - pressTick,
                        strikeTicks.size(), strikeTicks.isEmpty() ? -1 : strikeTicks.get(strikeTicks.size() - 1)
                                - pressTick, !strikeTicks.isEmpty() && strikeTicks.get(strikeTicks.size() - 1) == ticks,
                        part < 0 ? "?" : DoubleStrikeArt.EFFECT_FILES[part], part < 0 ? "?"
                                : DoubleStrikeArt.PICKED_BY[part], play.getX(), play.getY(), target.getFeetX(),
                        target.getFeetY(), Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY()),
                        Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY()) <= 2,
                        Math.toDegrees(angle), playTicks.size() == 2 ? f("; the two plays %d updates apart (9 = %b)",
                                playTicks.get(1) - playTicks.get(0), playTicks.get(1) - playTicks.get(0) == 9) : ""));
                for (ParticlePlayer.Source source : play.getPhase().getSources()) {
                    ParticleFile.Start start = source.getBlock().starts().get(0);
                    for (ParticleFile.Start each : source.getBlock().starts()) {
                        start = each.file().endsWith(DoubleStrikeArt.EFFECT_FILES[Math.max(0, part)]) ? each : start;
                    }
                    note(f("AC2 run %d play %d emitter %s plays: file %s, `start %s %s %s`, at (%.1f, %.1f) on update +%d",
                            run, playTicks.size(), source.getBlock().label(), start.file(), start.time(),
                            start.animation(), start.boneGroup(), play.getX(), play.getY(), ticks - pressTick));
                }
            }
            if (strikeTicks.isEmpty()) {
                return;
            }
            int sinceFirst = ticks - strikeTicks.get(0);
            int sinceSecond = strikeTicks.size() > 1 ? ticks - strikeTicks.get(1) : -1;
            double x = target.getFeetX();
            double y = target.getFeetY();
            if (run == 1) {
                shot(0, sinceFirst == 0);
                shot(1, sinceSecond == 0);
                shot(2, sinceSecond == 18);
                double longest = effects.getStrikeHits().getDoubleArt().getPart(1).longestLife();
                int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                if (sinceSecond == limit) {
                    int[] lit = litAround(effects.getStrikeHits().getDoublePlays(), x, y);
                    note(f("AC5 run 1, %d updates after the second strike (its longest life %.3f s + 2 updates): lit "
                                    + "pixels %d, live particles %d, plays %d (all 0 = %b)", limit, longest, lit[0],
                            effects.getStrikeHits().countDoubleParticles(), effects.getStrikeHits().getDoublePlays().size(), lit[0] == 0
                                    && effects.getStrikeHits().countDoubleParticles() == 0));
                }
                if (goneTick < 0 && playTicks.size() == 2 && effects.getStrikeHits().getDoublePlays().isEmpty()) {
                    goneTick = ticks;
                    note(f("AC3 run 1: the second play's last particle gone %d updates after its start (its longest life "
                                    + "+ 2 = %d: within = %b); AC7 live Double Strike particles now %d (0 = %b)",
                            ticks - playTicks.get(1), limit, ticks - playTicks.get(1) <= limit,
                            effects.getStrikeHits().countDoubleParticles(), effects.getStrikeHits().countDoubleParticles() == 0));
                }
            } else if (run == 2) {
                shot(4, sinceFirst == 0);
            } else if (run == 3) {
                shot(3, sinceFirst == 0);
                if (sinceSecond == 0 || sinceSecond == 18) {
                    int[] lit = litAround(effects.getStrikeHits().getDoublePlays(), x, y);
                    note(f("AC5 run 3 (bleeding), %s: lit pixels %d, live particles %d", sinceSecond == 0
                            ? "the second strike's update" : "300 ms after the second strike", lit[0],
                            effects.getStrikeHits().countDoubleParticles()));
                }
            } else if (run == 4 && sinceFirst == 30) {
                note(f("AC7 run 4: every attack roll forced to miss: strikes %d (%s), plays started %d (0 = %b)",
                        strikeTicks.size(), hitTexts, effects.getStrikeHits().getDoublesStarted() - startedBefore,
                        effects.getStrikeHits().getDoublesStarted() == startedBefore));
            }
        }

        private void shot(int s, boolean now) {
            if (!now || !taken.add(SHOTS[s])) {
                return;
            }
            FrameCapture.request(SHOTS[s]);
            SkillEffects effects = zone().getEffects();
            int[] lit = litAround(effects.getStrikeHits().getDoublePlays(), target.getFeetX(), target.getFeetY());
            note(f("AC5 %s: run %d, %d updates after the press, strikes so far %d, plays going on %d, live particles %d; "
                            + "lit pixels of the effect drawn alone round the Drowned %d (farthest %d px from its feet); "
                            + "the Drowned bleeding %b; life %.1f", SHOTS[s], run, ticks - pressTick, strikeTicks.size(),
                    effects.getStrikeHits().getDoublePlays().size(), effects.getStrikeHits().countDoubleParticles(), lit[0], lit[1],
                    target.isBleeding(), target.getLife()));
        }

        // AC9: one use's two plays headless from the same seed twice (a new SkillEffects each, the second strike's play
        // 9 updates after the first), every particle's position 300 ms after the first hit.
        private void sameSeed() {
            java.util.List<double[]> one = headless(4242);
            java.util.List<double[]> two = headless(4242);
            java.util.List<double[]> other = headless(4243);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            boolean differs = other.size() != one.size();
            for (int i = 0; i < Math.min(one.size(), other.size()) && !differs; i++) {
                differs = one.get(i)[0] != other.get(i)[0] || one.get(i)[1] != other.get(i)[1];
            }
            note(f("AC9 Double Strike: uses' two plays headless (a new SkillEffects seeded 4242, twice), every particle "
                            + "alive 300 ms (18 updates) after a use's first hit, uses until 16: particles %d and %d; %d "
                            + "of %d sampled values equal (x and y of the first %d particles): all equal %b; seed 4243 "
                            + "differs: %b", one.size(), two.size(), equal, sampled,
                    sampled / 2, equal == sampled && sampled == 32, differs));
        }

        // Uses one after another (each its two hits 9 updates apart, then 60 updates for the plays to end) until 16
        // particles were alive 300 ms after a use's first hit: one use leaves about 8 then.
        private java.util.List<double[]> headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            double angle = Math.atan2(target.getFeetY() - player().getFeetY(), target.getFeetX() - player().getFeetX());
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (int use = 0; use < 6 && at.size() < 16; use++) {
                effects.getStrikeHits().addDoubleStrikeHit(target.getFeetX(), target.getFeetY(), angle, 0, false);
                for (int i = 1; i <= 78; i++) {
                    effects.update(java.util.List.of(), player(), zone().getInstance().getMap(), (monster, hit) -> { },
                            hit -> { });
                    if (i == 9) {
                        effects.getStrikeHits().addDoubleStrikeHit(target.getFeetX(), target.getFeetY(), angle, 1, false);
                    }
                    // Its first update on the hit's own update (as in the game): 18 updates after it is its 19th.
                    if (i == 19) {
                        for (ParticlePlayer.Play play : effects.getStrikeHits().getDoublePlays()) {
                            at.addAll(play.positions());
                        }
                    }
                }
            }
            return at;
        }
    }

    // Spec 105 AC1-AC4, AC6-AC9 for Viper Strike: a new Shadow on the Strand with the beach's Glass Shank and a level 1
    // Viper Strike, one standing Drowned 40 px inside his reach, the seeds fixed. Runs: 1 the effect on (shots a, b, c,
    // d), 2 the effect off (no_effect), 3 every attack roll missing.
    static class ViperStrikeEffect extends StrikeEffectScript {
        private static final String[] SHOTS = {"viper_strike_effect_a", "viper_strike_effect_b", "viper_strike_effect_c",
                "viper_strike_effect_d", "viper_strike_effect_no_effect"};
        // Updates after the hit of shots a to d: 0, 250 ms, 1 s, 4.5 s.
        private static final int[] SHOT_AT = {0, 15, 60, 270};
        private int run;
        private int pressTick = -1;
        private int mark;
        private int hitTick = -1;
        private int hitsBefore;
        private int orbsBefore;
        private int endsBefore;
        private int poisonEndTick = -1;
        private int endTick = -1;
        private int goneTick = -1;
        private double manaBefore;
        private String hitText = "none";
        private boolean poisoned;
        private double lifeAt60;
        private final String[] report = new String[4];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "viper_strike_effect";
        }

        private java.util.List<ParticlePlayer.Play> allPlays() {
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>(zone().getEffects().getStrikeHits().getViperPlays());
            plays.addAll(zone().getEffects().getStrikeHits().getViperOrbPlays());
            return plays;
        }

        @Override
        protected void script() {
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                dagger = ground.item();
                player.getInventory().add(dagger);
                viperGem = ItemGenerator.gem(GemType.VIPER_STRIKE);
                poisonGem = ItemGenerator.gem(GemType.CHANCE_TO_POISON);
                gemInGloves(viperGem);
                target = standing(PlayerCombat.ATTACK_REACH - 40, 2001, 1);
                target.setMaximumLife(LIFE);
                target.refillLife();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("setup: the Strand, a new Shadow; the beach's %s (%s) in the bag, Viper Strike level %d in a green "
                                + "socket of gloves he wears and no weapon (AC8's check); a standing Drowned (life %.0f) "
                                + "%.0f px away, the strike's reach %.0f px; seeds %d at the start of each run",
                        dagger.getName(), dagger.getBase(), viperGem.getGemLevel(), LIFE, distance(target, player),
                        PlayerCombat.ATTACK_REACH, SEED));
            });
            noWeapon();
            then(1, () -> {
                glovesOff();
                armDagger(false);
                note(f("the Glass Shank equipped (weapon class %s), Viper Strike alone in its first socket (level %d)",
                        player().getWeaponClass(), viperGem.getGemLevel()));
                ViperStrikeArt art = zone().getEffects().getStrikeHits().getViperArt();
                ParticlePlayer.Phase[] phases = new ParticlePlayer.Phase[3];
                for (int p = 0; p < 3; p++) {
                    phases[p] = art.getPart(p);
                }
                note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/viper_strike/*\"): no_proc.ao, "
                        + "rig.ao, rig_quiet.ao (3 files): rig.ao exported (T:miscanimated r28 ViperStrikeEffect); "
                        + "rig_quiet.ao is r2615 ViperStrikeEffectQuiet, the quiet copy: logged, not exported, not "
                        + "played; no_proc.ao no row of the spec names: not exported. \"metadata/effects/spells/orbs/*\": "
                        + "frenzy_blooddance.ao, purple_charge.ao, void.ao, white_spine_charge.ao, rig_charge.ao, "
                        + "rig_dominus_bloodcharge.ao, rig_frenzy.ao, rig_poisonstrikes.ao, rig_endurance.ao, "
                        + "rig_explodingarrow.ao, corrputedblood.ao, corrputedblood_minion.ao (12 files): "
                        + "rig_poisonstrikes.ao exported (T:miscanimated r27 ViperStrikeOrb); none of the spec's files "
                        + "missing");
                for (int p = 0; p < 3; p++) {
                    note("AC1 part \"" + ViperStrikeArt.PARTS[p] + "\" = " + ViperStrikeArt.EFFECT_FILES[p]
                            + " animation " + ViperStrikeArt.ANIMATIONS[p] + ", picked by " + ViperStrikeArt.PICKED_BY[p]
                            + " (T:grantedeffects r1096 Animation null: the picking by miscanimated ids is UNVERIFIED)");
                }
                note("AC1 when rig_poisonstrikes.ao plays, decided from the file (UNVERIFIED): its default animation is "
                        + "orb_idle, whose emitters are all `infinite 1` (they never stop by themselves), and orb_finish "
                        + "plays counter_orbs/frenzy/discharge.pet (the frenzy charge's end); its skeleton "
                        + "Art/Models/Effects/orbs/rig.ast is the charge orbs' rig. So it is a lasting state, not a hit: "
                        + "read as the mark of the poison the strike put on the monster: orb_idle from the hit that "
                        + "poisons it while its poison ticks, orb_finish where it was when the poison ends");
                fileNotes("Viper Strike", art.getFile(), ViperStrikeArt.FOLDER, ViperStrikeArt.PARTS, phases,
                        art.getGiven());
                emitterNotes("Viper Strike", ViperStrikeArt.PARTS, phases, new String[]{
                        "on the hit's update, at the struck monster's feet, along the blow",
                        "from the hit that poisons the monster, at its feet, while its poison ticks (then stopped)",
                        "once, where the orb was, on the update the monster's poison ends"});
                note("AC2 read in a generic way: a `Subtractive` blend (mid.pet #3, #4 glow_out; bas.pet #2, suckin.pet "
                        + "#0 bits_sub_01) is drawn as subtracted light, ParticleBlend.SUBTRACT, under - colour x alpha "
                        + "(the game's reverse-subtract reading, UNVERIFIED), read for this skill only "
                        + "(ParticlePlayer.setReadsSubtractive). Not played as the file says: `CylinderEmitter` "
                        + "(hit/cyl.pet, cyl.pet) read as a point emitter (its cylinder spans its bone group, joint2 -> "
                        + "the_rest, spinny_joiner -> spinny_03, bones not read); a block started on four bone groups "
                        + "(spinners.pet, hit/spinners.pet: spinner1-4 / spin1-4) plays four times at the play's point "
                        + "(the bones' places not read); hit/cyl.pet #1 and #2, hit/mid.pet #6 and spinners.pet #0 have a "
                        + "size curve of 0 in the file (0.0000024 at most): born and counted, nothing drawn");
                note("AC2 no emitter plays that the file does not name: the sources are the file's blocks, each in the "
                        + "parts its own start lines name");
                lifetimeNotes("Viper Strike", ViperStrikeArt.PARTS, phases, 60);
                constantNotes();
                sizeNotes("Viper Strike", ViperStrikeArt.PARTS[0], phases[0], target.getFeetX(), target.getFeetY(),
                        Integer.MAX_VALUE);
                sizeNotes("Viper Strike", ViperStrikeArt.PARTS[1], phases[1], target.getFeetX(), target.getFeetY(), 60);
                sameSeed();
            });
            for (int r = 1; r <= 3; r++) {
                strike(r);
            }
            then(1, () -> {
                ViperStrikeArt.setShown(true);
                zone().getCombat().forcePoisonRolls(null);
                note("AC7 effect on:  " + report[1]);
                note("AC7 effect off: " + report[2]);
                note("AC7 gameplay equal with the effect on and off (hit update after the press, damage, poison, "
                        + "stacks, mana, life after 1 s and 4.5 s) = " + report[1].equals(report[2]));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
        }

        private void noWeapon() {
            then(3, () -> {
                aimAt(target);
                player().setManaForTesting(player().getMaximumMana());
                hitsBefore = zone().getEffects().getStrikeHits().getViperHitsStarted();
                pressKey(game, viperKey(), true);
            });
            then(2, () -> pressKey(game, viperKey(), false));
            then(40, () -> {
            });
            then(1, () -> note(f("AC8 no weapon (weapon class %s): Viper Strike's key pressed with the Drowned in reach: "
                            + "middle line \"%s\"; effect plays started %d (0 = %b), orbs %d", player().getWeaponClass(),
                    zone().getClosedLine(), zone().getEffects().getStrikeHits().getViperHitsStarted() - hitsBefore,
                    zone().getEffects().getStrikeHits().getViperHitsStarted() == hitsBefore, zone().getEffects().getStrikeHits().countViperOrbs())));
            // The refusal's middle line gone before the pictures.
            then(ZoneExits.CLOSED_LINE_UPDATES + 10, () -> {
            });
        }

        private void strike(int thisRun) {
            thenWhen(() -> player().getState() != Creature.State.ATTACK && !target.isPoisoned(), 30, () -> {
                run = 0;
                ZoneScene zone = zone();
                ViperStrikeArt.setShown(thisRun != 2);
                zone.getCombat().forceAttackRolls(thisRun != 3);
                // The 60 % poison roll forced to land in runs 1 and 2, so the orb plays (logged).
                zone.getCombat().forcePoisonRolls(true);
                target.refillLife();
                aimAt(target);
            });
            then(1, () -> {
                ZoneScene zone = zone();
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                player().setManaForTesting(player().getMaximumMana());
                manaBefore = player().getMana();
                java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
                mark = strikes.isEmpty() ? -1 : strikes.get(0);
                hitTick = -1;
                poisonEndTick = -1;
                endTick = -1;
                goneTick = -1;
                hitText = "none";
                hitsBefore = zone.getEffects().getStrikeHits().getViperHitsStarted();
                orbsBefore = zone.getEffects().getStrikeHits().getViperOrbsStarted();
                endsBefore = zone.getEffects().getStrikeHits().getViperOrbEndsStarted();
                pressTick = ticks;
                run = thisRun;
                note(f("run %d: the effect %s, attack rolls forced to %s, the poison roll forced to land; seeds %d; the "
                                + "Drowned's life %.1f", thisRun, ViperStrikeArt.isShown() ? "on" : "off",
                        thisRun == 3 ? "miss" : "hit", SEED, target.getLife()));
                pressKey(game, viperKey(), true);
            });
            then(2, () -> pressKey(game, viperKey(), false));
            then(thisRun == 3 ? 90 : 340, () -> {
            });
            then(1, () -> {
                report[thisRun] = f("mana %.4f before the press, use's cost %.1f (spec 102's log: 6 without the support "
                                + "= %b); hit on update +%d after the press (%s); poisoned %b; life 1 s after the hit "
                                + "%.4f, now %.4f; poisoned now %b", manaBefore, zone().getCombat().getLastUseStats().manaCost,
                        zone().getCombat().getLastUseStats().manaCost == 6, hitTick < 0 ? -1 : hitTick - pressTick, hitText, poisoned,
                        lifeAt60, target.getLife(), target.isPoisoned());
                if (thisRun == 3) {
                    note(f("AC7 run 3: every attack roll forced to miss: %s; hit plays started %d, orbs %d (0 = %b)",
                            hitText, zone().getEffects().getStrikeHits().getViperHitsStarted() - hitsBefore,
                            zone().getEffects().getStrikeHits().getViperOrbsStarted() - orbsBefore,
                            zone().getEffects().getStrikeHits().getViperHitsStarted() == hitsBefore
                                    && zone().getEffects().getStrikeHits().getViperOrbsStarted() == orbsBefore));
                }
                run = 0;
            });
        }

        @Override
        protected void watch() {
            if (run == 0) {
                return;
            }
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
            if (hitTick < 0 && !strikes.isEmpty() && strikes.get(0) != mark) {
                hitTick = ticks;
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                hitText = struck.isEmpty() || struck.get(0).hit() == null ? "missed"
                        : f("hit %.4f physical + %.4f chaos", struck.get(0).hit().physical(), struck.get(0).hit().chaos());
                poisoned = !struck.isEmpty() && zone.getCombat().getLog().didLastHitPoison();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                if (run != 3) {
                    ParticlePlayer.Play play = effects.getStrikeHits().getLastViperHit();
                    boolean started = effects.getStrikeHits().getViperHitsStarted() > hitsBefore;
                    note(f("AC8 run %d: hit on update +%d after the press; hit plays started this update %d, orbs %d; %s",
                            run, ticks - pressTick, effects.getStrikeHits().getViperHitsStarted() - hitsBefore,
                            effects.getStrikeHits().getViperOrbsStarted() - orbsBefore, !started ? "no play (the effect off)"
                                    : f("the hit's play started on the hit's update = %b; centre (%.1f, %.1f), the "
                                            + "Drowned's feet (%.1f, %.1f): %.2f px apart (within 2 = %b)",
                                    play.getAge() == 1, play.getX(), play.getY(), target.getFeetX(),
                                    target.getFeetY(), Math.hypot(play.getX() - target.getFeetX(),
                                            play.getY() - target.getFeetY()),
                                    Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY()) <= 2)));
                    if (started) {
                        ViperStrikeArt art = effects.getStrikeHits().getViperArt();
                        for (ParticlePlayer.Play each : java.util.List.of(play, effects.getStrikeHits().getLastViperOrb())) {
                            int part = each.getPhase() == art.getPart(0) ? 0 : 1;
                            java.util.Map<ParticleFile.Emitter, Integer> copies = new java.util.LinkedHashMap<>();
                            for (ParticlePlayer.Source source : each.getPhase().getSources()) {
                                copies.merge(source.getBlock(), 1, Integer::sum);
                            }
                            for (java.util.Map.Entry<ParticleFile.Emitter, Integer> block : copies.entrySet()) {
                                StringBuilder lines = new StringBuilder();
                                for (ParticleFile.Start start : block.getKey().starts()) {
                                    if (start.file().endsWith(ViperStrikeArt.EFFECT_FILES[part])
                                            && start.animation().equals(ViperStrikeArt.ANIMATIONS[part])) {
                                        lines.append(lines.length() == 0 ? "" : " | ").append(f("`start %s %s %s`",
                                                start.time(), start.animation(), start.boneGroup()));
                                    }
                                }
                                note(f("AC2 run %d emitter %s plays %d time(s) in part \"%s\": file %s, %s, at (%.1f, "
                                                + "%.1f) on update +%d", run, block.getKey().label(), block.getValue(),
                                        ViperStrikeArt.PARTS[part], ViperStrikeArt.EFFECT_FILES[part], lines,
                                        each.getX(), each.getY(), ticks - pressTick));
                            }
                        }
                    }
                }
            }
            if (hitTick < 0) {
                return;
            }
            int since = ticks - hitTick;
            if (since == 60) {
                lifeAt60 = target.getLife();
            }
            if (poisonEndTick < 0 && since > 0 && !target.isPoisoned() && poisoned) {
                poisonEndTick = ticks;
            }
            if (endTick < 0 && effects.getStrikeHits().getViperOrbEndsStarted() > endsBefore) {
                endTick = ticks;
                ParticlePlayer.Play end = effects.getStrikeHits().getLastViperOrbEnd();
                note(f("AC6 run %d: the poison ended %d updates (%.2f s) after the hit; the orb's emitters stopped and "
                                + "its end (orb_finish) started on update +%d after the hit (the poison's end = %b), at "
                                + "(%.1f, %.1f), the Drowned's feet (%.1f, %.1f)", run, poisonEndTick - hitTick,
                        (poisonEndTick - hitTick) * DT, ticks - hitTick, ticks == poisonEndTick, end.getX(), end.getY(),
                        target.getFeetX(), target.getFeetY()));
            }
            if (run == 1) {
                for (int s = 0; s < 4; s++) {
                    if (since == SHOT_AT[s]) {
                        shot(s);
                    }
                }
                if (goneTick < 0 && endTick >= 0 && effects.getStrikeHits().countViperParticles() == 0) {
                    goneTick = ticks;
                    double longest = Math.max(effects.getStrikeHits().getViperArt().getPart(1).longestLife(),
                            effects.getStrikeHits().getViperArt().getPart(2).longestLife());
                    int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                    note(f("AC3 run 1: the last Viper Strike particle (the orb's and its end's) gone %d updates after "
                                    + "the poison's end (the longer of the orb's and the end's longest life %.3f s + 2 "
                                    + "updates = %d: within = %b); AC7 live particles now %d, plays %d, orbs %d (0 = %b)",
                            ticks - endTick, longest, limit, ticks - endTick <= limit, effects.getStrikeHits().countViperParticles(),
                            effects.getStrikeHits().getViperPlays().size(), effects.getStrikeHits().countViperOrbs(), effects.getStrikeHits().countViperParticles() == 0));
                }
            } else if (run == 2 && since == 0) {
                shot(4);
            }
        }

        private void shot(int s) {
            if (!taken.add(SHOTS[s])) {
                return;
            }
            FrameCapture.request(SHOTS[s]);
            SkillEffects effects = zone().getEffects();
            int[] lit = litAround(allPlays(), target.getFeetX(), target.getFeetY());
            note(f("AC6 %s: run %d, +%d ms after the hit (%d updates): hit/end plays %d, orbs %d, live particles %d; lit "
                            + "pixels of the effect drawn alone round the Drowned %d (farthest %d px from its feet); the "
                            + "Drowned poisoned %b (%d stacks), life %.1f", SHOTS[s], run,
                    (ticks - hitTick) * 1000 / 60, ticks - hitTick, effects.getStrikeHits().getViperPlays().size(),
                    effects.getStrikeHits().countViperOrbs(), effects.getStrikeHits().countViperParticles(), lit[0], lit[1], target.isPoisoned(),
                    target.getPoisonStacks(), target.getLife()));
        }

        private void sameSeed() {
            java.util.List<double[]> one = headless(4242);
            java.util.List<double[]> two = headless(4242);
            java.util.List<double[]> other = headless(4243);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            boolean differs = other.size() != one.size();
            for (int i = 0; i < Math.min(one.size(), other.size()) && !differs; i++) {
                differs = one.get(i)[0] != other.get(i)[0] || one.get(i)[1] != other.get(i)[1];
            }
            note(f("AC9 Viper Strike: the hit's play headless (seed 4242 twice), 300 ms (18 updates) after the hit: live "
                            + "particles %d and %d; %d of %d sampled values equal (x and y of the first %d particles): "
                            + "all equal %b; seed 4243 differs: %b", one.size(), two.size(), equal, sampled, sampled / 2,
                    equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            double angle = Math.atan2(target.getFeetY() - player().getFeetY(), target.getFeetX() - player().getFeetX());
            effects.getStrikeHits().addViperHit(target.getFeetX(), target.getFeetY(), angle);
            for (int i = 0; i <= 18; i++) {
                effects.update(java.util.List.of(), player(), zone().getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getStrikeHits().getViperPlays()) {
                at.addAll(play.positions());
            }
            // More hits, one after another, if one left fewer than 16 particles alive then.
            for (int hit = 1; hit < 6 && at.size() < 16; hit++) {
                for (int i = 0; i < 120; i++) {
                    effects.update(java.util.List.of(), player(), zone().getInstance().getMap(), (monster, h) -> { },
                            h -> { });
                }
                effects.getStrikeHits().addViperHit(target.getFeetX(), target.getFeetY(), angle);
                for (int i = 0; i <= 18; i++) {
                    effects.update(java.util.List.of(), player(), zone().getInstance().getMap(), (monster, h) -> { },
                            h -> { });
                }
                for (ParticlePlayer.Play play : effects.getStrikeHits().getViperPlays()) {
                    at.addAll(play.positions());
                }
            }
            return at;
        }
    }

    // Spec 105 AC10: the Duelist using Double Strike on ten standing Drowned for 300 updates, then (back to the list, a
    // new character) the Shadow using Viper Strike on ten for 300: frame times, peak live particles against the bound
    // the files give for the plays alive at once, new pictures made while drawing.
    static class StrikeEffectsFrameTime extends StrikeEffectScript {
        private static final int RUN = 300;
        private static final int EVERY = 30;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private final java.util.Map<ParticlePlayer.Phase, Double> bounds = new java.util.HashMap<>();
        private int peak;
        private double boundAtPeak;
        private double peakBound;
        private int peakPlays;
        private int over;
        private int lastMade;
        private int aimed;
        private int rollsBefore;

        @Override
        protected String name() {
            return "strike_effects_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(DUELIST_NAME, CharacterClass.DUELIST);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                ZoneScene zone = zone();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                sword = ground.item();
                strikeGem = ItemGenerator.gem(GemType.DOUBLE_STRIKE);
                bleedGem = ItemGenerator.gem(GemType.CHANCE_TO_BLEED);
                armSword(false);
                ringOfTen();
                DoubleStrikeArt art = zone.getEffects().getStrikeHits().getDoubleArt();
                for (int p = 0; p < 4; p++) {
                    bounds.put(art.getPart(p), partBound(art.getPart(p)));
                }
                note(f("AC10 bound per play from the file (sum over its played emitters of rate x min(emitter_duration, "
                                + "lifetime + variance), rounded up): doubleslash_01 %.0f, doubleslash_02 %.0f, "
                                + "bleedslash_01 %.0f, bleedslash_02 %.0f particles", bounds.get(art.getPart(0)),
                        bounds.get(art.getPart(1)), bounds.get(art.getPart(2)), bounds.get(art.getPart(3))));
            });
            measure("the Duelist using Double Strike", true);
            then(1, () -> {
                pressKey(game, strikeKey(), false);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            });
            exitToList();
            createCharacter(SHADOW_NAME, CharacterClass.SHADOW);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                GroundItem ground = zone.getInstance().getGroundItems().get(0);
                zone.getInstance().removeGroundItemNow(ground);
                dagger = ground.item();
                player.getInventory().add(dagger);
                viperGem = ItemGenerator.gem(GemType.VIPER_STRIKE);
                poisonGem = ItemGenerator.gem(GemType.CHANCE_TO_POISON);
                armDagger(false);
                ringOfTen();
                ViperStrikeArt art = zone.getEffects().getStrikeHits().getViperArt();
                for (int p = 0; p < 3; p++) {
                    bounds.put(art.getPart(p), partBound(art.getPart(p)));
                }
                note(f("AC10 bound per play from the file (as above; the orb's emitters are continuous: rate x (lifetime "
                                + "+ variance)): hit %.0f, orb %.0f, orb end %.0f particles", bounds.get(art.getPart(0)),
                        bounds.get(art.getPart(1)), bounds.get(art.getPart(2))));
            });
            measure("the Shadow using Viper Strike", false);
            then(1, () -> pressKey(game, viperKey(), false));
        }

        // Ten standing Drowned (life 100 000) round the player inside his reach, 36 degrees apart.
        private void ringOfTen() {
            pack.clear();
            for (int i = 0; i < 10; i++) {
                Monster drowned = standing(90, 2100 + i, 1, -90 + i * 36);
                drowned.setMaximumLife(LIFE);
                drowned.refillLife();
                pack.add(drowned);
            }
            target = pack.get(0);
        }

        private void measure(String label, boolean duelist) {
            then(5, () -> {
                frames.clear();
                made.clear();
                peak = 0;
                boundAtPeak = 0;
                peakBound = 0;
                peakPlays = 0;
                over = 0;
                aimed = 0;
                lastMade = ParticlePlayer.getImagesMade();
                rollsBefore = zone().getCombat().getLog().getStrikeRolls();
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at, duelist));
            }
            then(1, () -> {
                java.util.List<Double> measured = frames.subList(1, frames.size());
                int madeAfterFirst = 0;
                for (int i = 1; i < made.size(); i++) {
                    madeAfterFirst += made.get(i);
                }
                SkillEffects effects = zone().getEffects();
                note(frameTimeSummary("AC10 " + label + " on ten Drowned (" + (zone().getCombat().getLog().getStrikeRolls() - rollsBefore)
                        + " strike hit rolls, " + (duelist ? effects.getStrikeHits().getDoublesStarted() + " Double Strike plays"
                        : effects.getStrikeHits().getViperHitsStarted() + " Viper Strike hits, " + effects.getStrikeHits().getViperOrbsStarted()
                        + " orbs, " + effects.getStrikeHits().getViperOrbEndsStarted() + " orb ends") + " since the zone began)", measured));
                note(frameLimits("AC10 " + label, measured));
                note(f("AC10 %s: peak live particles %d, the bound of the plays alive then %.0f (ratio %.2f); the largest "
                                + "bound of plays alive at once %.0f (at most %d plays); peak under 1.5 x that bound "
                                + "(%.0f) = %b; updates whose live particles passed 1.5 x their own bound: %d", label,
                        peak, boundAtPeak, boundAtPeak > 0 ? peak / boundAtPeak : 0, peakBound, peakPlays,
                        1.5 * peakBound, peak < 1.5 * peakBound, over));
                note(f("AC10 %s: new BufferedImages made by the particle player: %d on the first frame, %d on the %d "
                        + "frames after it: 0 per frame after the first = %b", label, made.isEmpty() ? 0 : made.get(0),
                        madeAfterFirst, Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
        }

        private void step(int update, boolean duelist) {
            SkillEffects effects = zone().getEffects();
            if (update > 0) {
                frames.add(game.getLastFrameMillis());
                int now = ParticlePlayer.getImagesMade();
                made.add(now - lastMade);
                lastMade = now;
            } else {
                lastMade = ParticlePlayer.getImagesMade();
            }
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>(duelist ? effects.getStrikeHits().getDoublePlays()
                    : effects.getStrikeHits().getViperPlays());
            if (!duelist) {
                plays.addAll(effects.getStrikeHits().getViperOrbPlays());
            }
            double bound = 0;
            int live = 0;
            for (ParticlePlayer.Play play : plays) {
                bound += bounds.getOrDefault(play.getPhase(), 0.0);
                live += play.countParticles();
            }
            if (live > peak) {
                peak = live;
                boundAtPeak = bound;
            }
            if (bound > peakBound) {
                peakBound = bound;
                peakPlays = plays.size();
            }
            if (live > 1.5 * bound) {
                over++;
            }
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, duelist ? strikeKey() : viperKey(), true);
                }
            }
            // The picture on the update a strike's play starts (its flash lasts 0.3 s, most of it in the first updates).
            if (duelist && update >= 150 && effects.getStrikeHits().getLastDouble() != null && effects.getStrikeHits().getLastDouble().getAge() == 1
                    && !taken) {
                taken = true;
                FrameCapture.request("strike_effects_frame_time");
                note(f("AC10 shot strike_effects_frame_time: the Duelist's run, update %d: Double Strike plays %d, live "
                        + "particles %d", update, effects.getStrikeHits().getDoublePlays().size(), effects.getStrikeHits().countDoubleParticles()));
            }
        }

        private boolean taken;
    }
}
