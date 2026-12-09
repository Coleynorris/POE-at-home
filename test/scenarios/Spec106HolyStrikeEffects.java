package scenarios;

import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.combat.HolyArmament;
import Exile.effects.HolyStrikeArt;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Exile.items.SocketColour;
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

// The capture scenarios of spec 106-holy-strike-effects:
// Play Holy Strike's hit and its Holy Armament's summon from the game's particle data.
public final class Spec106HolyStrikeEffects {
    private Spec106HolyStrikeEffects() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("holy_strike_effect", HolyStrikeEffect::new);
        registry.register("holy_strike_effect_frame_time", HolyStrikeEffectFrameTime::new);
    }

    // Spec 106 AC1-AC8 for Holy Strike: a new Templar on the Strand with the beach's Driftwood Sceptre and a level 1
    // Holy Strike, one standing Drowned 40 px inside her reach, the seeds fixed (spec 103's g12_holy_strike set-up).
    // Runs: 1 the effect on (shots a, b, c, d: the armament followed to its end), 2 the effect off (no_effect, the same
    // length), 3 Hallow linked and two uses (a second armament, followed over its life), 4 every attack roll missing.
    static class HolyStrikeEffect extends StrikeEffectScript {
        private static final String[] SHOTS = {"holy_strike_effect_a", "holy_strike_effect_b", "holy_strike_effect_c",
                "holy_strike_effect_d", "holy_strike_effect_no_effect"};
        // Updates after the hit of shots a, b, c: 0, 250 ms, 1 s.
        private static final int[] SHOT_AT = {0, 15, 60};
        private int run;
        // Shot d: the update the armament's last particle is gone (its fade-out burst lived out), -1 until known.
        private int shotDTick = -1;
        private int pressTick = -1;
        private int mark;
        private int hitTick = -1;
        private int madeBefore;
        private int madeSeen;
        private int hitMomentsBefore;
        private int summonMomentsBefore;
        private int strikesBefore;
        private int summonsBefore;
        private int armamentPlaysBefore;
        private int attacksBefore;
        private int presses;
        private double manaAtHit;
        private String hitText = "none";
        private HolyArmament armament;
        private int summonTick = -1;
        private int goneTick = -1;
        private final java.util.List<String> samples = new java.util.ArrayList<>();
        private final String[] report = new String[5];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "holy_strike_effect";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                ZoneScene zone = zone();
                Player player = player();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                takeSceptre();
                player.getInventory().add(sceptre);
                // Holy Strike in the one red socket of gloves she wears, no weapon (AC7's refusal).
                gloves = new Item(ItemBase.RAWHIDE_GLOVES);
                gloves.setSockets(java.util.List.of(SocketColour.RED), new boolean[0]);
                gloves.getSockets().get(0).setGem(holyGem);
                player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
                player.refreshSkills();
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
                target = standing(PlayerCombat.ATTACK_REACH - 40, 3001, 1);
                target.setMaximumLife(LIFE);
                target.refillLife();
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                note(f("setup: the Strand, a new Templar; the beach's %s (%s) in the bag, Holy Strike level %d in a red "
                                + "socket of gloves she wears and no weapon (AC7's check); a standing Drowned (life %.0f) "
                                + "%.0f px away, the strike's reach %.0f px (40 inside, as spec 103's g12_holy_strike); "
                                + "the seeds of the skill effects and the damage rolls set to %d at the start of each run",
                        sceptre.getName(), sceptre.getBase(), holyGem.getGemLevel(), LIFE, distance(target, player),
                        PlayerCombat.ATTACK_REACH, SEED));
            });
            noWeapon();
            then(1, () -> {
                glovesOff();
                armSceptre(false);
                Player player = player();
                note(f("the Driftwood Sceptre equipped (weapon class %s), Holy Strike alone in its first socket (level %d); "
                                + "skill on key %s", player.getWeaponClass(), holyGem.getGemLevel(),
                        player.getSkillBar().getKeyName(slotOf(GemType.HOLY_STRIKE))));
                fileNotes();
                holyConstantNotes();
                holySizeNotes();
            });
            for (int r = 1; r <= 4; r++) {
                strike(r);
            }
            // Run 3's last armament's fade-out burst lives out (the armament parts' longest life).
            thenWhen(() -> zone().getEffects().getHolyStrike().countHolyParticles() == 0
                    && countLive(zone().getEffects().getHolyStrike().getArmamentPlays()) == 0, 1, () -> {
            });
            then(1, () -> {
                HolyStrikeArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (hit update after the press, damage, armaments made, "
                        + "the armament's place at its summon, its attacks, mana, the Drowned's life at the end) = "
                        + report[1].equals(report[2]));
                note(f("AC6 after the last effect: live Holy Strike particles %d, plays %d, armament plays %d (0 = %b)",
                        zone().getEffects().getHolyStrike().countHolyParticles(), zone().getEffects().getHolyStrike().getHolyPlays().size(),
                        zone().getEffects().getHolyStrike().getArmamentPlays().size(), zone().getEffects().getHolyStrike().countHolyParticles() == 0));
                game.getMouse().placeAt(AWAY.x, AWAY.y);
            });
        }

        // AC7: the key with no weapon: refused, no moment reached, no play.
        private void noWeapon() {
            then(3, () -> {
                aimAt(target);
                player().setManaForTesting(player().getMaximumMana());
                hitMomentsBefore = zone().getEffects().getHolyStrike().getHolyHitMoments();
                summonMomentsBefore = zone().getEffects().getHolyStrike().getSummonMoments();
                pressKey(game, holyKey(), true);
            });
            then(2, () -> pressKey(game, holyKey(), false));
            then(40, () -> {
            });
            then(1, () -> {
                SkillEffects effects = zone().getEffects();
                note(f("AC7 no weapon (weapon class %s): Holy Strike's key pressed with the Drowned in reach: middle line "
                                + "\"%s\"; strike moments %d, summon moments %d, plays started %d (0 = %b)",
                        player().getWeaponClass(), zone().getClosedLine(),
                        effects.getHolyStrike().getHolyHitMoments() - hitMomentsBefore, effects.getHolyStrike().getSummonMoments() - summonMomentsBefore,
                        effects.getHolyStrike().getHolyStrikesStarted() + effects.getHolyStrike().getSummonsStarted() + effects.getHolyStrike().getArmamentPlaysStarted(),
                        effects.getHolyStrike().getHolyHitMoments() == hitMomentsBefore && effects.getHolyStrike().getHolyStrikesStarted() == 0));
            });
            // The refusal's middle line gone before the pictures.
            then(ZoneExits.CLOSED_LINE_UPDATES + 10, () -> {
            });
        }

        // One run: the seeds reset, the key pressed (twice in run 3), then the run's report once its armament is gone.
        private void strike(int thisRun) {
            thenWhen(() -> player().getState() != Creature.State.ATTACK && zone().getCombat().getHolyArmaments().getArmaments().isEmpty(), 30, () -> {
                run = 0;
                ZoneScene zone = zone();
                HolyStrikeArt.setShown(thisRun != 2);
                if (thisRun == 3) {
                    armSceptre(true);
                }
                zone.getCombat().forceAttackRolls(thisRun != 4);
                if (thisRun == 2) {
                    // A summon puts the armament on the left or right of the monster by the zone's count of summons
                    // (spec 103, ZoneScene.summonArmament): one summon taken away at once before run 2, so its armament
                    // is an odd one as run 1's and stands on the same side.
                    zone.getCombat().strikeUseOnce(target, plainHoly(true), HOLY_TAGS);
                    zone.getCombat().getHolyArmaments().removeArmaments();
                    note(f("run 2 set-up: one summon through strikeUseOnce taken away at once (armaments made %d: run "
                            + "2's is number %d, odd as run 1's number 1)", zone.getCombat().getLog().getArmamentsMade(),
                            zone.getCombat().getLog().getArmamentsMade() + 1));
                }
                target.refillLife();
                aimAt(target);
            });
            if (thisRun == 2) {
                then(HolyArmament.FADE_OUT_UPDATES + 2, () -> target.refillLife());
            }
            press(thisRun, true);
            if (thisRun == 3) {
                // The second use once the first swing is over: a second armament, beside the Drowned on the other side.
                thenWhen(() -> hitTick >= 0 && player().getState() != Creature.State.ATTACK, 5, () -> {
                });
                press(thisRun, false);
            }
            if (thisRun == 4) {
                then(90, () -> {
                });
            } else if (thisRun == 1) {
                // Until shot d: the armament gone and its fade-out burst lived out.
                thenWhen(() -> armament != null && goneTick >= 0 && shotDTick >= 0 && ticks > shotDTick, 5, () -> {
                });
            } else {
                thenWhen(() -> armament != null && goneTick >= 0, 5, () -> {
                });
            }
            then(1, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                double cost = thisRun >= 3 ? 6.6 : 6;
                report[thisRun] = f("mana %.4f at the hit, use's cost %.1f (spec 103's log: 6 without the support, 6.6 "
                                + "with Hallow: %.1f = %b); hit on update +%d after the press (%s); armaments made %d; the "
                                + "armament's feet at its summon %s; its attacks %d; the Drowned's life now %.4f",
                        manaAtHit, zone.getCombat().getLastUseStats().manaCost, cost,
                        Math.abs(zone.getCombat().getLastUseStats().manaCost - cost) < 1e-9,
                        hitTick < 0 ? -1 : hitTick - pressTick, hitText, zone.getCombat().getLog().getArmamentsMade() - madeBefore,
                        samples.isEmpty() ? "-" : samples.get(0), zone.getCombat().getLog().getArmamentAttacks() - attacksBefore,
                        target.getLife());
                if (thisRun >= 3) {
                    note("run " + thisRun + ": " + report[thisRun]);
                }
                if (thisRun == 4) {
                    note(f("AC6 run 4: every attack roll forced to miss: %s; strike moments %d, strike plays started %d, "
                                    + "summons %d (0 strike plays = %b)", hitText,
                            effects.getHolyStrike().getHolyHitMoments() - hitMomentsBefore, effects.getHolyStrike().getHolyStrikesStarted() - strikesBefore,
                            effects.getHolyStrike().getSummonMoments() - summonMomentsBefore,
                            effects.getHolyStrike().getHolyStrikesStarted() == strikesBefore));
                }
                if (thisRun == 3) {
                    note("AC7 run 3: the second armament (Hallow linked) sampled over its life, 10 times (its feet; the "
                            + "centre of its fade-in play, which follows it until it is gone): "
                            + String.join(" | ", samples));
                }
                if (thisRun == 1) {
                    sameSeed();
                }
                zone.getCombat().forceAttackRolls(null);
                run = 0;
            });
        }

        private void press(int thisRun, boolean first) {
            then(1, () -> {
                ZoneScene zone = zone();
                SkillEffects effects = zone.getEffects();
                if (first) {
                    zone.getCombat().seedSkillEffects(SEED);
                    zone.getCombat().seedDamageRandom(SEED);
                    hitTick = -1;
                    summonTick = -1;
                    goneTick = -1;
                    shotDTick = -1;
                    armament = null;
                    hitText = "none";
                    samples.clear();
                    presses = 0;
                    madeBefore = zone.getCombat().getLog().getArmamentsMade();
                    madeSeen = madeBefore;
                    attacksBefore = zone.getCombat().getLog().getArmamentAttacks();
                    hitMomentsBefore = effects.getHolyStrike().getHolyHitMoments();
                    summonMomentsBefore = effects.getHolyStrike().getSummonMoments();
                    strikesBefore = effects.getHolyStrike().getHolyStrikesStarted();
                    summonsBefore = effects.getHolyStrike().getSummonsStarted();
                    armamentPlaysBefore = effects.getHolyStrike().getArmamentPlaysStarted();
                    note(f("run %d: the effect %s, attack rolls forced to %s%s; seeds %d; the Drowned's life %.1f",
                            thisRun, HolyStrikeArt.isShown() ? "on" : "off", thisRun == 4 ? "miss" : "hit",
                            thisRun == 3 ? ", Hallow Support linked, two uses" : "", SEED, target.getLife()));
                }
                player().setManaForTesting(player().getMaximumMana());
                java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
                mark = strikes.isEmpty() ? -1 : strikes.get(0);
                presses++;
                if (first) {
                    pressTick = ticks;
                }
                run = thisRun;
                aimAt(target);
                pressKey(game, holyKey(), true);
            });
            then(2, () -> pressKey(game, holyKey(), false));
        }

        @Override
        protected void watch() {
            if (run == 0) {
                return;
            }
            ZoneScene zone = zone();
            SkillEffects effects = zone.getEffects();
            java.util.List<Integer> strikes = zone.getCombat().getLog().getLastUseStrikeUpdates();
            if (!strikes.isEmpty() && strikes.get(0) != mark) {
                mark = strikes.get(0);
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                boolean landed = !struck.isEmpty() && struck.get(0).hit() != null;
                if (hitTick < 0) {
                    hitTick = ticks;
                    manaAtHit = player().getMana();
                    hitText = landed ? f("hit %.4f physical + %.4f lightning", struck.get(0).hit().physical(),
                            struck.get(0).hit().lightning()) : "missed";
                }
                game.getMouse().placeAt(AWAY.x, AWAY.y);
                ParticlePlayer.Play play = effects.getHolyStrike().getHolyStrikesStarted() > strikesBefore ? effects.getHolyStrike().getLastHolyStrike()
                        : null;
                StringBuilder trails = new StringBuilder();
                if (play != null) {
                    for (ParticlePlayer.Source source : play.getPhase().getSources()) {
                        trails.append(trails.length() == 0 ? "" : ", ").append(f("%s %.0f px long",
                                source.getBlock().label(), play.trailLength(source)));
                    }
                }
                note(f("AC7 run %d use %d: hit on update +%d after the press (%s); strike moments reached this run %d (on "
                                + "this update), strike plays started %d; %s", run, presses, ticks - pressTick,
                        landed ? "landed" : "missed", effects.getHolyStrike().getHolyHitMoments() - hitMomentsBefore,
                        effects.getHolyStrike().getHolyStrikesStarted() - strikesBefore, play == null
                                ? "no play: " + (HolyStrikeArt.isShown() ? "missed" : "the effect off")
                                : f("the play started on the hit's update = %b; its head (centre) (%.1f, %.1f), the "
                                        + "Drowned's feet (%.1f, %.1f): %.2f px apart (within 2 = %b); the swing swept "
                                        + "from her feet (%.1f, %.1f) over the attack's %d updates before the hit "
                                        + "(Player.getStateUpdates): %d trail points; trails %s", play.getAge() <= 1,
                                play.getX(), play.getY(), target.getFeetX(), target.getFeetY(),
                                Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY()),
                                Math.hypot(play.getX() - target.getFeetX(), play.getY() - target.getFeetY()) <= 2,
                                player().getFeetX(), player().getFeetY(), player().getStateUpdates(),
                                play.countTrailPoints(), trails)));
            }
            if (zone.getCombat().getLog().getArmamentsMade() > madeSeen) {
                madeSeen = zone.getCombat().getLog().getArmamentsMade();
                java.util.List<HolyArmament> all = zone.getCombat().getHolyArmaments().getArmaments();
                armament = all.get(all.size() - 1);
                summonTick = ticks;
                goneTick = -1;
                samples.clear();
                samples.add(f("(%.1f, %.1f)", armament.getFeetX(), armament.getFeetY()));
                ParticlePlayer.Play summon = effects.getHolyStrike().getSummonsStarted() > summonsBefore ? effects.getHolyStrike().getLastSummon() : null;
                ParticlePlayer.Play standing = effects.getHolyStrike().getArmamentPlaysStarted() > armamentPlaysBefore
                        ? effects.getHolyStrike().getLastArmamentPlay() : null;
                note(f("AC7 run %d: armament %d summoned on update +%d after the press (the hit's update = %b) at "
                                + "(%.1f, %.1f); summon moments this run %d; summon plays started %d, armament plays "
                                + "started %d; %s", run, armament.getId(), ticks - pressTick, ticks == hitTick
                                || presses > 1, armament.getFeetX(), armament.getFeetY(),
                        effects.getHolyStrike().getSummonMoments() - summonMomentsBefore, effects.getHolyStrike().getSummonsStarted() - summonsBefore,
                        effects.getHolyStrike().getArmamentPlaysStarted() - armamentPlaysBefore, summon == null && standing == null
                                ? "no play: the effect off"
                                : f("refresh (summon) play centre (%.1f, %.1f), %.2f px from its feet; holy_mace.ao "
                                        + "fade-in play centre (%.1f, %.1f), %.2f px from its feet (within 2 = %b)",
                                summon.getX(), summon.getY(), Math.hypot(summon.getX() - armament.getFeetX(),
                                        summon.getY() - armament.getFeetY()), standing.getX(), standing.getY(),
                                Math.hypot(standing.getX() - armament.getFeetX(), standing.getY() - armament.getFeetY()),
                                Math.hypot(summon.getX() - armament.getFeetX(), summon.getY() - armament.getFeetY()) <= 2
                                        && Math.hypot(standing.getX() - armament.getFeetX(),
                                        standing.getY() - armament.getFeetY()) <= 2)));
            }
            if (armament != null && goneTick < 0 && !zone.getCombat().getHolyArmaments().getArmaments().contains(armament)) {
                goneTick = ticks;
            }
            if (run == 3 && armament != null && summonTick >= 0 && goneTick < 0 && ticks > summonTick
                    && (ticks - summonTick) % 60 == 0 && samples.size() < 10) {
                ParticlePlayer.Play standing = effects.getHolyStrike().getArmamentPlaysStarted() > armamentPlaysBefore
                        ? effects.getHolyStrike().getLastArmamentPlay() : null;
                samples.add(f("+%d: feet (%.1f, %.1f), play %s", ticks - summonTick, armament.getFeetX(),
                        armament.getFeetY(), standing == null ? "none" : f("(%.1f, %.1f)", standing.getX(),
                                standing.getY())));
            }
            if (hitTick < 0) {
                return;
            }
            int since = ticks - hitTick;
            HolyStrikeArt art = effects.getHolyStrike().getHolyArt();
            if (run == 1) {
                for (int s = 0; s < 3; s++) {
                    if (since == SHOT_AT[s]) {
                        shot(s);
                    }
                }
                double armamentLife = Math.max(art.getPart(HolyStrikeArt.ARMAMENT).longestLife(),
                        art.getPart(HolyStrikeArt.SUMMON).longestLife());
                if (armament != null && armament.getEndAge() >= 0 && armament.getAge() == armament.getEndAge()) {
                    ParticlePlayer.Play fade = effects.getHolyStrike().getFadeOutPlaysStarted() > 0 ? effects.getHolyStrike().getLastFadeOutPlay() : null;
                    note(f("AC7 run 1: the armament's fade began (end age %d, its 10 s over) on update +%d after its "
                                    + "summon: fade-out moments %d, fade-out plays started %d; %s", armament.getEndAge(),
                            ticks - summonTick, effects.getHolyStrike().getFadeOutMoments(), effects.getHolyStrike().getFadeOutPlaysStarted(),
                            fade == null ? "no play" : f("centre (%.1f, %.1f), %.2f px from its feet (within 2 = %b)",
                                    fade.getX(), fade.getY(), Math.hypot(fade.getX() - armament.getFeetX(),
                                            fade.getY() - armament.getFeetY()), Math.hypot(fade.getX()
                                            - armament.getFeetX(), fade.getY() - armament.getFeetY()) <= 2)));
                }
                if (goneTick == ticks) {
                    int[] lit = litAround(effects.getHolyStrike().getArmamentPlays(), armament.getFeetX(), armament.getFeetY());
                    note(f("AC5 run 1: the armament gone (its 10 s and its %d-update fade over) on update +%d after its "
                                    + "summon: its fade-out burst still lives (the file's embers live 1 to 3 s): lit "
                                    + "pixels round it %d, live particles of its plays %d", HolyArmament.FADE_OUT_UPDATES,
                            ticks - summonTick, lit[0], countParticles(effects.getHolyStrike().getArmamentPlays())));
                    shotDTick = ticks + (int) Math.ceil(armamentLife / DT - 1e-9) + 2;
                }
                if (goneTick >= 0 && ticks == shotDTick) {
                    shot(3);
                    note(f("AC3 run 1: %d updates after the armament is gone (the armament parts' longest life %.3f s "
                                    + "from its fade's start, + 2 updates): live Holy Strike particles %d, plays alive %d "
                                    + "(0 = %b)", ticks - goneTick, armamentLife, effects.getHolyStrike().countHolyParticles(),
                            countLive(effects.getHolyStrike().getHolyPlays()) + countLive(effects.getHolyStrike().getArmamentPlays()),
                            effects.getHolyStrike().countHolyParticles() == 0));
                }
                double longest = art.getPart(HolyStrikeArt.STRIKE).getSources().get(0).getLifetime();
                int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                if (since == limit) {
                    java.util.List<ParticlePlayer.Play> hits = strikePlays(effects);
                    int[] lit = litAround(hits, target.getFeetX(), target.getFeetY());
                    int points = 0;
                    for (ParticlePlayer.Play play : hits) {
                        points += play.countTrailPoints();
                    }
                    note(f("AC3 / AC5 run 1, %d updates after the hit (the trails' lifetime %.3f s + 2 updates): lit "
                                    + "pixels of the strike round the Drowned %d, trail points left %d (0 = %b)", limit,
                            longest, lit[0], points, lit[0] == 0 && points == 0));
                }
            } else if (run == 2 && since == 0) {
                shot(4);
            }
        }

        // The strike plays going on (the hit's trails), out of the strike and summon plays.
        private java.util.List<ParticlePlayer.Play> strikePlays(SkillEffects effects) {
            java.util.List<ParticlePlayer.Play> strikes = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getHolyStrike().getHolyPlays()) {
                if (play.getPhase() == effects.getHolyStrike().getHolyArt().getPart(HolyStrikeArt.STRIKE)) {
                    strikes.add(play);
                }
            }
            return strikes;
        }

        // The armament plays and the summon plays going on.
        private java.util.List<ParticlePlayer.Play> armamentSide(SkillEffects effects) {
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>(effects.getHolyStrike().getArmamentPlays());
            for (ParticlePlayer.Play play : effects.getHolyStrike().getHolyPlays()) {
                if (play.getPhase() != effects.getHolyStrike().getHolyArt().getPart(HolyStrikeArt.STRIKE)) {
                    plays.add(play);
                }
            }
            return plays;
        }

        private static int countLive(java.util.List<ParticlePlayer.Play> plays) {
            int count = 0;
            for (ParticlePlayer.Play play : plays) {
                count += play.isOver() ? 0 : 1;
            }
            return count;
        }

        private static int countParticles(java.util.List<ParticlePlayer.Play> plays) {
            int count = 0;
            for (ParticlePlayer.Play play : plays) {
                count += play.countParticles();
            }
            return count;
        }

        private void shot(int s) {
            if (!taken.add(SHOTS[s])) {
                return;
            }
            FrameCapture.request(SHOTS[s]);
            SkillEffects effects = zone().getEffects();
            int[] atMonster = litAround(strikePlays(effects), target.getFeetX(), target.getFeetY());
            String atArmament = "-";
            if (armament != null) {
                int[] lit = litAround(armamentSide(effects), armament.getFeetX(), armament.getFeetY());
                atArmament = f("%d (farthest %d px) at (%.1f, %.1f), armament %s, opacity %.2f", lit[0], lit[1],
                        armament.getFeetX(), armament.getFeetY(), armament.isActive() ? "standing"
                                : zone().getCombat().getHolyArmaments().getArmaments().contains(armament) ? "fading" : "gone", armament.opacity());
            }
            note(f("AC5 %s: run %d, %d updates (%d ms) after the hit; strike and summon plays %d, armament plays %d, "
                            + "live particles %d; lit pixels of the strike's trails drawn alone round the Drowned %d "
                            + "(farthest %d px), of the armament's bursts (summon, fade-in, fade-out) round the armament "
                            + "%s; armaments standing %d; the Drowned's life %.1f", SHOTS[s], run,
                    ticks - hitTick, (ticks - hitTick) * 1000 / 60, effects.getHolyStrike().getHolyPlays().size(),
                    effects.getHolyStrike().getArmamentPlays().size(), effects.getHolyStrike().countHolyParticles(), atMonster[0], atMonster[1],
                    atArmament, zone().getCombat().getHolyArmaments().countArmaments(), target.getLife()));
        }

        // AC1, AC2: the files, what each part plays and what not, and why.
        private void fileNotes() {
            HolyStrikeArt art = zone().getEffects().getHolyStrike().getHolyArt();
            ParticleFile file = art.getFile();
            note("AC1 folder listing (poe_data_tools list \"metadata/effects/spells/holy_strike/*\"): holy_mace.ao, "
                    + "holy_mace_refresh.ao, holystrike_cl_unarmed.ao, holystrike_onehand.ao, holystrike_twohand.ao, "
                    + "holystrike_staff.ao, holystrike_staff_off.ao (7 files); the three the spec names all exist and "
                    + "were exported, none missing. Not exported: holystrike_twohand.ao, holystrike_staff.ao, "
                    + "holystrike_staff_off.ao (the strike's file for other weapon types: two-hand weapons, the staff's "
                    + "main and off swing) and holystrike_cl_unarmed.ao (the unarmed Cleric's variant)");
            for (int p = 0; p < 3; p++) {
                note("AC1 part \"" + HolyStrikeArt.PARTS[p] + "\" = " + HolyStrikeArt.EFFECT_FILES[p] + ", picked by "
                        + HolyStrikeArt.PICKED_BY[p]);
            }
            if (file == null) {
                note("AC1 Holy Strike particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            note(f("AC1 Holy Strike: resources/%s exists: %d lines; emitters read %d (header count %d), trails %d (header "
                            + "%d), mesh %d, distortion %d (header counts); `unread` lines %d, `raw` lines %d",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"), file.declaredCount("mesh"),
                    file.declaredCount("distortion"), file.getUnreadLines(), file.getRawLines()));
            note("AC1 Holy Strike visited " + file.getVisited().size() + ": " + String.join("; ", file.getVisited())
                    + " (no .epk reached)");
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
                present += ScenarioRegistry.class.getClassLoader().getResource(HolyStrikeArt.FOLDER + texture) != null
                        ? 1 : 0;
            }
            note(f("AC1 Holy Strike textures named (both files) %d, PNG present beside the file %d: all present %b (%s)",
                    textures.size(), present, present == textures.size(), textures));
            note("AC1 SPEC PROBLEM: export_particles.py writes nothing for mace_fadein.pet (visited, no block, no "
                    + "`unread` line): its `emitters` list is empty and its 3 emitters are in payload.gpu_emitters, "
                    + "which the script does not read. The spec's rule says such a feature goes in as `unread`; the "
                    + "script (an existing file of poe-extract) is not changed here. Instead GpuEmitterReader reads them "
                    + "from the tool's own translation of the .pet and the two armament .ao files, and of their update / "
                    + "render materials, kept beside the particle file (mace_fadein.pet.json, holy_mace.ao.json, "
                    + "holy_mace_refresh.ao.json, embers_01_u/r.mat, sparks_02_u/r.mat, rune_beam_u/r.mat): "
                    + gpuFile.getEmitters().size() + " blocks, " + gpuFile.getRawLines() + " `raw` lines (what it does "
                    + "not read), " + gpuFile.getUnreadLines() + " `unread` line (the mesh emitter)");
            for (String line : art.getGpuReader().getLog()) {
                note("AC1 GPU reader: " + line);
            }
            for (String line : art.getRigNotes()) {
                note("AC1 strike rig (EffectRig: holystrike_onehand.ao.json -> smiteweapon.ast.json, "
                        + "smiteweapon.ast.tracks.bin, smiteweapon.amd.json): " + line);
            }
            for (int p = 0; p < 3; p++) {
                ParticlePlayer.Phase phase = art.getPart(p);
                StringBuilder playing = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getSources()) {
                    playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
                }
                note(f("AC1 part \"%s\" (%s): played %d: %s", HolyStrikeArt.PARTS[p], HolyStrikeArt.EFFECT_FILES[p],
                        phase.getSources().size(), playing.length() == 0 ? "none" : playing));
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                    note("AC1 part \"" + HolyStrikeArt.PARTS[p] + "\": not played " + left.getKey().label() + " ("
                            + left.getKey().texture() + ", material " + left.getKey().text("material", "-") + "): "
                            + left.getValue());
                }
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, java.util.List<String>> each : art.getGiven().entrySet()) {
                note("AC1 Holy Strike block " + each.getKey().label() + ": " + String.join("; ", each.getValue()));
            }
            note("AC1 visited emitter files with no block in either file: " + art.visitedWithoutBlocks());
            java.util.Map<String, Integer> raws = new java.util.TreeMap<>();
            java.util.Map<String, Integer> keys = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : blocks) {
                for (String value : block.all("raw")) {
                    raws.merge(value.trim().split("\\s+")[0], 1, Integer::sum);
                }
                for (String k : block.keys()) {
                    if (!k.equals("raw")) {
                        keys.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
            }
            note("AC1 Holy Strike lines of the blocks (both files), by name (count): " + keys);
            note("AC1 Holy Strike `raw` lines, by name: " + raws + "; read: the trails' scale -> size and color_r/g/b/a "
                    + "-> colour, alpha (ParticleFile), circle_radius (HolyStrikeArt: the ring); the others not read");
            note("AC1 the trails' materials (kept: holy_trail_01.mat, holy_lightning_trail_01.mat, blur_trail_01_r.mat): "
                    + "read: Channel_LookUpColor's colour at full brightness and its Final Color Multiplier (the "
                    + "trail's tint and gain), VTX_TrailPhase_Scale and ALPHA_TrailPhase_Mask (width and alpha along "
                    + "the trail), ALPHA_TrailGradient_Mask (alpha across it), POSTFX_TrailPhase_Blur (the third trail "
                    + "is a blur: not drawn); a key of type Custom (with tangents) or Flat read as straight; not read: "
                    + "ALPHA_TrailWidth_Mask (its smoothstep), the second ALPHA_TrailGradient_Mask of "
                    + "holy_lightning_trail_01.mat, TRAIL_UVSelect's tiling, rotation and scrolling, VTX_CurlNoise, "
                    + "ChannelToChannel, ALPHA_EmitAlpha, Alpha_Multiply's intensity");
            note("AC1 Holy Strike header lines not used by the player, by name (count): " + file.getUnused()
                    + "; keys no player knows: " + file.getUnknownKeys() + ", in the GPU blocks: "
                    + gpuFile.getUnknownKeys());
            ParticlePlayer.Phase[] phases = {art.getPart(HolyStrikeArt.STRIKE), art.getPart(HolyStrikeArt.ARMAMENT),
                    art.getPart(HolyStrikeArt.SUMMON)};
            emitterNotes("Holy Strike", HolyStrikeArt.PARTS, phases, new String[]{
                    "the strike hit: drawn from the update the player's hit lands, its head at the struck monster's feet, "
                            + "its points swept back along the swing from her feet (a miss: none)",
                    "on the armament: its fade-in burst on the update it is summoned (`fadein`), its fade-out burst on "
                            + "the update its fade begins (`fadeout`), each following it until it is gone",
                    "the armament summon: at its feet on the update it is summoned (`teleport_in`; `teleport_out` not "
                            + "played: spec 103 never moves or renews an armament)"});
            for (ParticlePlayer.Source source : art.getPart(HolyStrikeArt.STRIKE).getSources()) {
                double[] tint = source.getTint();
                ParticleFile.Curve width = source.getSize();
                note(f("AC2 Holy Strike trail %s: drawn as a strip behind its head, width (the material's "
                                + "VTX_TrailPhase_Scale, %d keys) %.3f at the head, %.3f at the tail x emit_scale %.3f x "
                                + "span %.1f units (the rig's bone distance) x %.4f = %.1f px at the head, %.1f at the "
                                + "tail; alpha along it (ALPHA_TrailPhase_Mask, %d keys) %.3f at the head, largest %.3f, "
                                + "%.3f at the tail; across it (ALPHA_TrailGradient_Mask) %s; %.1f px above the ground "
                                + "(the bones' middle); tint %s x gain %.1f (the material's lookup colour and Final Color "
                                + "Multiplier); its points live its lifetime %.3f s; blend %s",
                        source.getBlock().label(), width.size(), width.first(0), width.last(0),
                        source.getBlock().emitScale(), source.getSpan(), K, width.first(0)
                                * source.getBlock().emitScale() * source.getSpan() * K, width.last(0)
                                * source.getBlock().emitScale() * source.getSpan() * K, source.getAlpha().size(),
                        source.getAlpha().first(0), source.getAlpha().largest(0), source.getAlpha().last(0),
                        source.getAcross() == null ? "even" : f("%d keys, %.3f at the edges, largest %.3f",
                                source.getAcross().size(), source.getAcross().first(0), source.getAcross().largest(0)),
                        art.getTrailHeight(),
                        tint == null ? "none" : f("%.3f %.3f %.3f", tint[0], tint[1], tint[2]),
                        source.getGain(), source.getLifetime(), source.isAdditive() ? "added light"
                                : "see-through, its brightness as alpha (LuminanceAlpha), colours past white kept (HDR)"));
            }
            note("AC2 direction: the strike's trails lie along the swing, player to monster (the blow's direction); "
                    + "the armament's bursts go out all round from their circle (CircleEmitter), no direction. No "
                    + "emitter plays that the files do not name (each source is a block of one of the two files). "
                    + "Armament swings and hits do not play the strike file (ZoneScene.armamentAttack starts no "
                    + "effect): they are not the player's Holy Strike");
            lifetimeNotes("Holy Strike", new String[]{HolyStrikeArt.PARTS[HolyStrikeArt.ARMAMENT],
                    HolyStrikeArt.PARTS[HolyStrikeArt.SUMMON]}, new ParticlePlayer.Phase[]{
                    art.getPart(HolyStrikeArt.ARMAMENT), art.getPart(HolyStrikeArt.SUMMON)}, 0);
            trailTiming(art);
            note(f("AC9 warm-up at loading %.2f ms; pictures prepared %d", art.getWarmUpMillis(), art.countPictures()));
        }

        // AC3 for the trails: a strike played headless, swept from 80 px away over 0.3 s: its points' oldest age, and
        // when its last point is gone against its lifetime + 2 updates.
        private void trailTiming(HolyStrikeArt art) {
            ParticlePlayer.Play play = art.startStrike(-80, 0, 0, 0, 0, 0.3, 1);
            int points = play.countTrailPoints();
            int updates = runToEnd(play, Integer.MAX_VALUE);
            double life = art.getPart(HolyStrikeArt.STRIKE).getSources().get(0).getLifetime();
            int limit = (int) Math.ceil(life / DT - 1e-9) + 2;
            note(f("AC3 Holy Strike trails: a strike swept over 0.3 s (18 updates) starts with %d points (both "
                            + "trails); the last point gone %d updates after the hit; the trails' lifetime %.3f s = %d "
                            + "updates (a point lives its lifetime from when the head passed), + 2 = %d: within = %b",
                    points, updates, life, (int) Math.ceil(life / DT - 1e-9), limit, updates <= limit));
        }

        private void holyConstantNotes() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the files' numbers", Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none that change the effect. HolyStrikeArt: the folder, file, effect "
                    + "file and part names, the table rows' names (text), WARM_UP_LIMIT = 120 updates (a warm-up play's "
                    + "longest run at loading, the other arts' value). GpuEmitterReader: the graph and parameter names it "
                    + "reads (text). The strike's swing time is the attack's own updates up to the hit "
                    + "(Player.getStateUpdates x ParticlePlayer.SECONDS_PER_UPDATE), its ends the player's and the "
                    + "monster's feet; the trails' height and span come from the rig; SkillEffects, ZoneScene: none");
            note("AC4 removed (scope 5): nothing. HolyArmament's hand-made glow (GLOW_SPREAD, GLOW, GROUND_GLOW) stays: "
                    + "holy_mace.ao's one emitter file (mace_fadein.pet) is the burst of its appearing (`fadein`) and "
                    + "vanishing (`fadeout`), not a glow that lasts while it stands (its weapon is a skinned mesh, "
                    + "Art/particles/holy_strike/mb/HolyMace.sm, the project draws the item picture instead). Holy "
                    + "Strike's hit drew nothing of its own before this change (ZoneScene.release draws HeavyStrikeArt's "
                    + "impact only for Heavy Strike, addStrikeMark only for Ancestral Call's spirit strikes): nothing "
                    + "to remove");
        }

        // Scope 4: the strike part's size against the sceptre's reach, its biggest emitter against the Drowned.
        private void holySizeNotes() {
            HolyStrikeArt art = zone().getEffects().getHolyStrike().getHolyArt();
            ParticlePlayer.Play play = art.startStrike(player().getFeetX(), player().getFeetY(), target.getFeetX(),
                    target.getFeetY(), 0, player().getStateDuration(Creature.State.ATTACK) * PlayerCombat.HIT_MOMENT * DT, 4242);
            int farthest = litAround(java.util.List.of(play), target.getFeetX(), target.getFeetY())[1];
            double reach = sceptre.getBase().getReach() * Player.PIXELS_PER_UNIT;
            note(f("scope 4 Holy Strike strike part: drawn at the hit (swept over half the attack's %d updates, its "
                            + "hit moment), the lit pixels end %d px from the monster's feet at their largest extent "
                            + "(the trails reach back to her: she stands %.1f px away); the Driftwood Sceptre's reach "
                            + "(%d units, T:weapontypes r201 Sceptre1 Range, x Player.PIXELS_PER_UNIT %.1f) = %.1f px; "
                            + "ratio %.2f. Not resized", player().getStateDuration(Creature.State.ATTACK), farthest,
                    distance(target, player()), sceptre.getBase().getReach(), Player.PIXELS_PER_UNIT, reach,
                    farthest / reach));
            int height = target.getSprite(Creature.State.IDLE).getShownHeight();
            double trail = art.getPart(HolyStrikeArt.STRIKE).getSources().isEmpty() ? 0
                    : art.getPart(HolyStrikeArt.STRIKE).getSources().get(0).getSpan() * K;
            double largest = 0;
            String which = "none";
            for (int p = HolyStrikeArt.ARMAMENT; p <= HolyStrikeArt.SUMMON; p++) {
                for (ParticlePlayer.Source source : art.getPart(p).getSources()) {
                    double size = source.getBlock().curve("size", 0).largest(0) * source.getBlock().emitScale() * K;
                    if (size > largest) {
                        largest = size;
                        which = source.getBlock().label() + ": size curve's largest x emit_scale x the scale";
                    }
                }
            }
            note(f("scope 4 Holy Strike: the trails' width %.1f px (the rig's span); the largest burst particle drawn "
                            + "%.1f px (%s); the Drowned's drawn height %d px; ratios %.2f and %.2f", trail, largest,
                    which, height, trail / height, largest / height));
        }

        // AC8: a hit's strike and the armament's summon headless from the same seed twice, positions 300 ms after the
        // hit (the bursts' particles; the trails have points, not particles).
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
            note(f("AC8 Holy Strike: a hit and its summon headless (a new SkillEffects seeded 4242, twice, the run 1 "
                            + "armament's feet), 300 ms (18 updates) after the hit: live particles %d and %d; %d of %d "
                            + "sampled values equal (32 of 32 = %b)", one.size(), two.size(), equal, sampled,
                    equal == sampled && sampled == 32));
        }

        private java.util.List<double[]> headless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            double angle = Math.atan2(target.getFeetY() - player().getFeetY(), target.getFeetX() - player().getFeetX());
            effects.getHolyStrike().addHolyStrikeHit(player().getFeetX(), player().getFeetY(), target.getFeetX(), target.getFeetY(),
                    angle, 0.3);
            effects.getHolyStrike().addArmamentSummon(armament);
            for (int i = 0; i < 18; i++) {
                effects.update(java.util.List.of(), player(), zone().getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
                effects.getHolyStrike().updateArmamentPlays();
            }
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (ParticlePlayer.Play play : effects.getHolyStrike().getHolyPlays()) {
                at.addAll(play.positions());
            }
            for (ParticlePlayer.Play play : effects.getHolyStrike().getArmamentPlays()) {
                at.addAll(play.positions());
            }
            return at;
        }
    }

    // Spec 106 AC9: the Templar using Holy Strike (key held, Hallow linked) on five standing Drowned for 300 updates with
    // the armaments up (spec 103's AC15 set-up): frame times, peak live particles against the bound the file gives,
    // new pictures made while drawing.
    static class HolyStrikeEffectFrameTime extends StrikeEffectScript {
        private static final int RUN = 300;
        private static final int EVERY = 40;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> made = new java.util.ArrayList<>();
        private int peak;
        private int lastMade;
        private int aimed;
        private int rollsBefore;
        private int armamentLimit;
        private double bound;
        private boolean shotTaken;

        @Override
        protected String name() {
            return "holy_strike_effect_frame_time";
        }

        @Override
        protected void script() {
            createCharacter(TEMPLAR_NAME, CharacterClass.TEMPLAR);
            thenWhen(() -> inArea(STRAND, 60), 10, () -> {
                FrameCapture.allowFrames(9000);
                zone().getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                takeSceptre();
                armSceptre(true);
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
                // Two armaments from the start: two hits forced to land (the summon's own path).
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().strikeUseOnce(pack.get(0), plainHoly(true), HOLY_TAGS);
                zone.getCombat().strikeUseOnce(pack.get(1), plainHoly(true), HOLY_TAGS);
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().resetPeaks();
                rollsBefore = zone.getCombat().getLog().getStrikeRolls();
                armamentLimit = hallowedHoly(true).armamentLimit;
                HolyStrikeArt art = zone.getEffects().getHolyStrike().getHolyArt();
                double strike = partBound(art.getPart(HolyStrikeArt.STRIKE));
                double burst = partBound(art.getPart(HolyStrikeArt.ARMAMENT));
                double summon = partBound(art.getPart(HolyStrikeArt.SUMMON));
                // At once: every hit summons an armament (spec 103), and each summon's bursts (the refresh file's and
                // holy_mace.ao's fade-in) live the armament parts' longest life; the armament it pushes past the
                // limit fades at once, with its fade-out burst. So the summons within that life, one per attack
                // time, each with three bursts.
                double life = Math.max(art.getPart(HolyStrikeArt.ARMAMENT).longestLife(),
                        art.getPart(HolyStrikeArt.SUMMON).longestLife());
                double attackSeconds = 1 / hallowedHoly(true).usesPerSecond;
                int summonsAtOnce = (int) Math.ceil(life / attackSeconds - 1e-9);
                bound = summonsAtOnce * (strike + summon + 2 * burst);
                note(f("AC9 setup: the Driftwood Sceptre with Holy Strike and Hallow Support, five standing Drowned (life "
                                + "%.0f), armaments standing %d; the key held, the aim on the next Drowned every %d updates",
                        LIFE, zone.getCombat().getHolyArmaments().countArmaments(), EVERY));
                note(f("AC9 bound from the files: per play (sum over its played emitters of rate x min(emitter_duration, "
                                + "lifetime + variance)) strike %.0f (trails: points, no particles), holy_mace.ao burst "
                                + "%.0f, refresh burst %.0f; the plays alive at once: the hits within the armament parts' "
                                + "longest life %.3f s at one per attack time %.3f s (rounded up: %d), each with its "
                                + "strike, its summon's refresh and fade-in bursts and the fade-out burst of the armament "
                                + "it pushes past the limit of %d (base_holy_strike_maximum_number_of_animated_weapons at "
                                + "gem level 1, spec 103): %d x (%.0f + %.0f + 2 x %.0f) = %.0f particles", strike, burst,
                        summon, life, attackSeconds, summonsAtOnce, armamentLimit, summonsAtOnce, strike, summon, burst,
                        bound));
            });
            for (int update = 0; update < RUN; update++) {
                int at = update;
                then(1, () -> step(at));
            }
            then(1, () -> {
                ZoneScene zone = zone();
                pressKey(game, holyKey(), false);
                SkillEffects effects = zone.getEffects();
                java.util.List<Double> measured = frames.subList(1, frames.size());
                int madeAfterFirst = 0;
                for (int i = 1; i < made.size(); i++) {
                    madeAfterFirst += made.get(i);
                }
                note(frameTimeSummary("AC9 " + RUN + " updates, the Templar using Holy Strike (" + (zone.getCombat().getLog().getStrikeRolls()
                        - rollsBefore) + " strike hit rolls, " + effects.getHolyStrike().getHolyHitMoments() + " strike moments, "
                        + effects.getHolyStrike().getSummonMoments() + " summons, " + zone.getCombat().getLog().getArmamentAttacks() + " armament attacks; plays "
                        + "started: strike " + effects.getHolyStrike().getHolyStrikesStarted() + ", summon " + effects.getHolyStrike().getSummonsStarted()
                        + ", armament " + effects.getHolyStrike().getArmamentPlaysStarted() + ")", measured));
                note(frameLimits("AC9", measured));
                note(f("AC9 peak live Holy Strike particles %d; the bound %.0f, 1.5 x = %.0f: peak under it = %b; peak "
                                + "armaments standing %d (limit %d); fade-out bursts started %d", peak, bound, 1.5 * bound,
                        peak < 1.5 * bound, zone.getCombat().getLog().getPeakArmaments(), armamentLimit, effects.getHolyStrike().getFadeOutPlaysStarted()));
                note(f("AC9 new BufferedImages made by the particle player: %d on the first frame, %d on the %d frames "
                        + "after it: 0 per frame after the first = %b", made.isEmpty() ? 0 : made.get(0), madeAfterFirst,
                        Math.max(0, made.size() - 1), madeAfterFirst == 0));
            });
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
            peak = Math.max(peak, effects.getHolyStrike().countHolyParticles());
            if (update % EVERY == 0) {
                player().setManaForTesting(player().getMaximumMana());
                aimAt(pack.get(aimed++ % pack.size()));
                if (update == 0) {
                    pressKey(game, holyKey(), true);
                }
            }
            if (update >= 150 && !shotTaken && zone().getCombat().getHolyArmaments().countArmaments() >= 2) {
                shotTaken = true;
                FrameCapture.request("holy_strike_effect_frame_time");
                note(f("AC9 shot holy_strike_effect_frame_time: update %d, armaments standing %d, strike plays %d, "
                                + "armament plays %d, live particles %d", update, zone().getCombat().getHolyArmaments().countArmaments(),
                        effects.getHolyStrike().getHolyPlays().size(), effects.getHolyStrike().getArmamentPlays().size(), effects.getHolyStrike().countHolyParticles()));
            }
        }
    }
}
