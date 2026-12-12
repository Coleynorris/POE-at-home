package scenarios;

import Exile.actors.ActorSprite;
import Exile.combat.Buff;
import Exile.effects.BuffArt;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 093-steelskin-fortify-buff-effect:
// Play Steelskin's and Fortify's buff effects from the game's particle data.
public final class Spec093SteelskinFortifyBuffEffect {
    private Spec093SteelskinFortifyBuffEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("buff_effect", BuffEffect::new);
        registry.register("buff_effect_frame_time", BuffEffectFrameTime::new);
    }

    // Spec 093: Steelskin's and Fortify's buff effects (BuffArt) on the Strand: the Marauder (level 10, Vigilant
    // Strike and Steelskin in a Plate Vest, as steelskin_use and vigilant_strike_use) between two Drowned. Each run:
    // Steelskin; Vigilant Strike on the standing Drowned (Fortify); the other Drowned, now an attacking one, hits her
    // (Fortify's hit flash); Steelskin again after its cooldown (both buffs up); Vigilant Strike again (a renewed
    // Fortify); then Fortify ends. Run 1 with the effects on (the shots), run 2 the same from the same seeds with the
    // effects off (buff_no_effect, and the gameplay of both runs compared).
    static class BuffEffect extends WarcryScript {
        private static final long SEED = 93;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final double MONSTER_LIFE = 100000;
        // Shot times in updates: 150 ms, 1 s, the middle of Steelskin's buff, 300 ms after a buff ends.
        private static final int AT_150 = 9;
        private static final int AT_1S = 60;
        private static final int GUARD_UPDATES = GemType.STEELSKIN_DURATION_MILLIS * 60 / 1000;
        private static final int MID_GUARD = GUARD_UPDATES / 2;
        private static final int AFTER_END = 18;
        private static final int TITLE_WAIT = 360;
        // The Drowned round the player: the standing one Vigilant Strike hits, and the other.
        private static final double[] TARGET_AT = {75, 0};
        private static final double[] OTHER_AT = {-55, 45};
        // The block keys the live player (ParticlePlayer.Source, Phase.add, GameMaterial) and BuffArt read.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "locked_to_parent", "material", "mesh");
        private int run = -1;
        private int tick;
        private int step;
        private int releaseAt = -1;
        private int heldKey;
        private Monster target;
        private Monster other;
        private double standX;
        private double standY;
        private int guards;
        private int guardAt;
        private int guardEnd;
        private int guard2At;
        private int fortAt;
        private int renewAt;
        private int fortEnd;
        private int firstHitAt;
        private int guardGoneAt;
        private int lastHitAt;
        private static final int GUARD_HIT_WAIT = 80;
        private Buff guardSeen;
        private Buff fortifySeen;
        private int hitsSeen;
        private double lastLife;
        private StringBuilder trace;
        private StringBuilder events;
        private final java.util.List<String> hits = new java.util.ArrayList<>();
        private final String[] traces = new String[2];
        private final String[] summaries = new String[2];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "buff_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(9000);
                player.setLevel(10);
                wearVigilant(player, vigil, null, steel);
                setStat(player, Stat.ACCURACY, 100000);
                // The attacking Drowned's blows land (no evasion), and the Marauder outlives eight seconds of them.
                setStat(player, Stat.EVASION, 0);
                player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, "buff effect test"));
                placeForTheRun();
                note(f("setup: the Strand, Marauder level %d (life %.0f with +2000 for the test, mana %.0f), %s and %s "
                                + "in a Plate Vest (skill slots %d and %d); the player at (%.0f, %.0f) on open sand; two "
                                + "Drowned near her: a standing one (life %.0f) %s px away that Vigilant Strike hits, and "
                                + "another %s px away, standing until Fortify's second shot, then an attacking Drowned in "
                                + "its place (seed 9302 every run); evasion 0 so its blows land; skill effects and damage "
                                + "rolls seeded with %d at each run's start; run 1 with the effects on, run 2 the same "
                                + "with them off (BuffArt.setShown(false))", player.getLevel(),
                        (double) player.getMaximumLife(), (double) player.getMana(), gem(vigil), gem(steel), slotOf(GemType.VIGILANT_STRIKE),
                        slotOf(GemType.STEELSKIN), standX, standY, MONSTER_LIFE,
                        java.util.Arrays.toString(TARGET_AT), java.util.Arrays.toString(OTHER_AT), SEED));
                for (BuffArt art : new BuffArt[]{zone.getEffects().getBuffEffects().steelskinArt(), zone.getEffects().getBuffEffects().fortifyArt()}) {
                    fileLines(art);
                    emitterLines(art);
                    lifetimes(art);
                    sizes(art);
                }
                constants();
                sameSeed();
            });
            // The zone's name over the screen fades out first (the shots are taken after it).
            then(TITLE_WAIT, () -> { });
            then(1, () -> startRun(0));
            // The runs follow the updates (everyUpdate) and stop the game themselves.
            then(100000, () -> {
            });
        }

        // A spot of open sand where the player and both Drowned fit, well away from the Dying Exile.
        private void placeForTheRun() {
            double[][] offsets = {{420, 120}, {380, -160}, {300, 260}, {-380, 200}, {260, 0}, {0, 0}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] offset : offsets) {
                double x = startX + offset[0];
                double y = startY + offset[1];
                if (zone.isOpenGround(x, y) && zone.isOpenGround(x + TARGET_AT[0], y + TARGET_AT[1])
                        && zone.isOpenGround(x + OTHER_AT[0], y + OTHER_AT[1]) && zone.isOpenGround(x + 170, y)
                        && zone.isOpenGround(x - 170, y)) {
                    player.respawn(x, y);
                    break;
                }
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        // Every run starts the same: the player respawned on the stand (full life and mana, no buff), both Drowned
        // made again from the same seeds, the seeds reset, the mouse on the standing Drowned.
        private void startRun(int which) {
            run = which;
            BuffArt.setShown(run == 0);
            player.respawn(standX, standY);
            paintGroundAround(zone, player);
            if (target != null) {
                zone.getInstance().removeMonsterNow(target);
            }
            if (other != null) {
                zone.getInstance().removeMonsterNow(other);
            }
            target = addDrowned(standX + TARGET_AT[0], standY + TARGET_AT[1], 9301, MONSTER_LIFE);
            other = addDrowned(standX + OTHER_AT[0], standY + OTHER_AT[1], 9302, MONSTER_LIFE);
            // The mouse off the Drowned (its name and life bar would cover the top of the shots), on it only for
            // Vigilant Strike.
            placeMouse(MOUSE_AWAY);
            zone.getCombat().seedSkillEffects(SEED);
            zone.getCombat().seedDamageRandom(SEED);
            tick = 0;
            step = 0;
            guards = 0;
            guardAt = guardEnd = guard2At = fortAt = renewAt = fortEnd = firstHitAt = guardGoneAt = lastHitAt = -1;
            guardSeen = null;
            fortifySeen = null;
            hitsSeen = player.getFortifiedHits();
            lastLife = player.getLife();
            trace = new StringBuilder();
            events = new StringBuilder();
            hits.clear();
            note(f("run %d: effects %s; on cooldown at the start: Steelskin %b, Vigilant Strike %b (false expected)",
                    run + 1, run == 0 ? "on" : "off", player.getCooldowns().isOnCooldown(steel), player.getCooldowns().isOnCooldown(vigil)));
        }

        private void press(GemType type) {
            heldKey = keyOf(type);
            pressKey(game, heldKey, true);
            releaseAt = tick + 1;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (zone == null || run < 0 || step >= 8) {
                return;
            }
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, heldKey, false);
                releaseAt = -1;
            }
            SkillEffects effects = zone.getEffects();
            // The buffs as the game has them after this update.
            Buff guard = player.getGuardBuff();
            if (guard != null && !player.getBuffs().contains(guard)) {
                guard = null;
            }
            if (guard != guardSeen) {
                if (guard != null) {
                    guards++;
                    if (guards == 1) {
                        guardAt = tick;
                    } else {
                        guard2At = tick;
                    }
                    event("Steelskin's guard gained (use " + guards + ")");
                    if (guards == 2 && run == 0) {
                        note(f("AC7 Steelskin used again after its cooldown (%d updates after the first guard ended): a "
                                        + "new play: guard plays started %d (2 expected), live guard plays %d (1 expected: the "
                                        + "first one's emission stopped when its guard ended), the new play is not the "
                                        + "first = %b", guard2At - guardEnd, effects.getBuffEffects().countBuffPlaysStarted(BuffArt.STEELSKIN),
                                effects.getBuffEffects().countLiveBuffPlays(BuffArt.STEELSKIN), effects.getBuffEffects().countBuffPlaysStarted(BuffArt.STEELSKIN) == 2));
                    }
                } else {
                    if (guards == 1) {
                        guardEnd = tick;
                    }
                    event("Steelskin's guard ended");
                    if (run == 0 && effects.getBuffEffects().getLastGuardPlay() != null) {
                        ParticlePlayer.Play play = effects.getBuffEffects().getLastGuardPlay();
                        note(f("AC3 Steelskin's guard %d ended at update %d of the run (%d after it was gained): its play "
                                        + "stopped = %b, live particles %d, live guard plays %d", guards, tick,
                                tick - (guards == 1 ? guardAt : guard2At), play.isStopped(), play.countParticles(),
                                effects.getBuffEffects().countLiveBuffPlays(BuffArt.STEELSKIN)));
                    }
                }
                guardSeen = guard;
            }
            Buff fortify = player.getFortifyBuff();
            if (fortify != fortifySeen) {
                if (fortify != null) {
                    // The strike has landed: the mouse off the Drowned again.
                    placeMouse(MOUSE_AWAY);
                }
                if (fortify != null && fortifySeen == null) {
                    fortAt = tick;
                    drawsAtFortify = effects.getBuffEffects().getFortifyModelDraws();
                    event("Fortify gained");
                } else if (fortify != null) {
                    renewAt = tick;
                    event("Fortify renewed while up");
                    if (run == 0) {
                        note(f("AC7 a second Fortify while one is up (Vigilant Strike again, %d updates after the first): "
                                        + "Fortify buffs on the player %d, live Fortify buff plays %d (1 expected), Fortify "
                                        + "plays started %d (1 expected: the one up goes on), its play is still the first = %b",
                                renewAt - fortAt, fortifyCount(player), effects.getBuffEffects().countLiveBuffPlays(BuffArt.FORTIFY),
                                effects.getBuffEffects().countBuffPlaysStarted(BuffArt.FORTIFY),
                                effects.getBuffEffects().countBuffPlaysStarted(BuffArt.FORTIFY) == 1));
                    }
                } else {
                    fortEnd = tick;
                    event("Fortify ended");
                }
                fortifySeen = fortify;
            }
            if (player.getFortifiedHits() > hitsSeen) {
                hitsSeen = player.getFortifiedHits();
                if (firstHitAt < 0) {
                    firstHitAt = tick;
                }
            }
            if (player.getLife() < lastLife - 1e-9) {
                lastHitAt = tick;
                hits.add(f("update %d: absorbed by the guard %.4f, life lost %.4f, fortified %b", tick,
                        player.getLastHitAbsorbed(), player.getLastHitLifeLost(), player.isFortified()));
            }
            lastLife = player.getLife();
            trace.append(f("%d %.4f %.4f %b %.4f %s %s;", tick, player.getLife(), player.getGuardLeft(),
                    player.isFortified(), player.getMana(), cooldown(steel), cooldown(vigil)));
            if (run == 0 && guards == 1 && guardEnd >= 0 && tick >= guardEnd && guardGoneAt < 0
                    && effects.getBuffEffects().getLastGuardPlay() != null
                    && effects.getBuffEffects().getLastGuardPlay().countParticles() == 0) {
                guardGoneAt = tick;
            }
            shots(effects);
            steps(effects);
        }

        private String cooldown(Item gem) {
            // Never used yet reads as ready (0), as after a cooldown that has run out.
            Engine.Cooldown cooldown = player.getCooldowns().getCooldown(gem);
            return cooldown == null ? "0" : String.valueOf(cooldown.remaining());
        }

        private void event(String what) {
            events.append(f("%s at update %d (mana %.4f, life %.4f, cooldowns: Steelskin %s, Vigilant Strike %s); ",
                    what, tick, player.getMana(), player.getLife(), cooldown(steel), cooldown(vigil)));
        }

        // The run's steps, each when the last is done.
        private void steps(SkillEffects effects) {
            switch (step) {
                case 0 -> {
                    if (tick == 2) {
                        press(GemType.STEELSKIN);
                        step = 1;
                    }
                }
                case 1 -> {
                    if (guardEnd >= 0 && tick >= guardEnd + AFTER_END + 2 && !player.getCooldowns().isOnCooldown(vigil)) {
                        pointAtMonster(target);
                        press(GemType.VIGILANT_STRIKE);
                        step = 2;
                    }
                }
                case 2 -> {
                    if (fortAt >= 0 && tick >= fortAt + AT_1S + 1) {
                        // The other Drowned now attacks: an attacking Drowned in its place, from the same seed.
                        zone.getInstance().removeMonsterNow(other);
                        double x = standX + OTHER_AT[0];
                        double y = standY + OTHER_AT[1];
                        other = new Monster(x, y, 9302);
                        zone.prepare(other);
                        other.face(Engine.Facing.fromVector(standX - x, standY - y));
                        zone.getInstance().addMonsterNow(other);
                        step = 3;
                    }
                }
                case 3 -> {
                    // Steelskin again once ready, timed a while after a blow so the Drowned's next one (about 2.4 s
                    // apart) lands on the 1.5 s guard: AC6 compares damage absorbed.
                    if (firstHitAt >= 0 && tick >= firstHitAt + AT_150 + 1 && !player.getCooldowns().isOnCooldown(steel)
                            && tick - lastHitAt >= GUARD_HIT_WAIT && player.getState() != Creature.State.ATTACK) {
                        press(GemType.STEELSKIN);
                        step = 4;
                    }
                }
                case 4 -> {
                    if (guard2At >= 0 && tick >= guard2At + AT_150 + 1 && !player.getCooldowns().isOnCooldown(vigil)
                            && player.getState() != Creature.State.ATTACK) {
                        pointAtMonster(target);
                        press(GemType.VIGILANT_STRIKE);
                        step = 5;
                    }
                }
                case 5 -> {
                    if (fortEnd >= 0 && tick >= fortEnd + AFTER_END + 1) {
                        zone.getInstance().removeMonsterNow(other);
                        step = 6;
                    }
                }
                case 6 -> {
                    if (tick >= fortEnd + 90) {
                        endRun(effects);
                        step = 7;
                    }
                }
                case 7 -> {
                    if (run == 0) {
                        startRun(1);
                    } else {
                        finish();
                        step = 8;
                    }
                }
                default -> {
                }
            }
        }

        private void endRun(SkillEffects effects) {
            traces[run] = trace.toString();
            summaries[run] = f("Steelskin: guards %d, the first from update %d to %d (%d updates), the second from %d; "
                            + "Fortify from %d, renewed at %d, ended at %d (%d updates after the renewal); hits taken %d: %s; "
                            + "events: %s", guards, guardAt, guardEnd, guardEnd - guardAt, guard2At, fortAt, renewAt, fortEnd,
                    fortEnd - renewAt, hits.size(), String.join(" | ", hits), events);
            note(f("AC6 run %d (effects %s): %s", run + 1, run == 0 ? "on" : "off", summaries[run]));
            note(f("AC6 run %d: after the last effect ended (%d updates after Fortify ended): live buff particles %d, buff "
                            + "plays going on %d: 0 = %b", run + 1, tick - fortEnd, effects.getBuffEffects().countBuffParticles(),
                    effects.getBuffEffects().countBuffPlays(), effects.getBuffEffects().countBuffParticles() == 0 && effects.getBuffEffects().countBuffPlays() == 0));
            if (run == 0) {
                double longest = effects.getBuffEffects().steelskinArt().getPhase(BuffArt.BUFF).getSources().stream()
                        .mapToDouble(s -> s.getLifetime() + s.getLifetimeVariance())
                        .max().orElse(0);
                int afterEnd = Math.max(0, guardGoneAt - guardEnd);
                note(f("AC3 Steelskin: the first guard from update %d to %d (%.2f s); its flash repeats its own round "
                                + "while the guard is up (`scale_duration_to_parent 1`) and starts no round after it ends; "
                                + "its play's last particle was gone at update %d, %d updates after the guard ended; the "
                                + "longest lifetime %.2f s + 2 updates = %d updates: within = %b. Fortify's buff part has no particle: its "
                                + "model is drawn while Fortified and not after (fortify_buff_c)", guardAt, guardEnd,
                        GUARD_UPDATES * DT, guardGoneAt, afterEnd, longest, (int) Math.round(longest / DT) + 2,
                        guardGoneAt >= 0 && afterEnd <= (int) Math.round(longest / DT) + 2));
            }
        }

        private void finish() {
            BuffArt.setShown(true);
            note("AC6 the per-update gameplay trace (life, guard left, fortified, mana, both cooldowns) is the same with "
                    + "the effects on and off = " + traces[0].equals(traces[1]) + " (" + traces[0].split(";").length
                    + " updates compared)");
            note("AC6 the hits, absorbed and reduced damage, buff start / end updates, cooldowns and mana are the same with "
                    + "the effects on and off = " + summaries[0].equals(summaries[1]));
            game.stop();
        }

        // The AC5 shots of run 1 and buff_no_effect of run 2.
        private void shots(SkillEffects effects) {
            if (run == 0) {
                if (guards == 1 && guardAt >= 0) {
                    shotAt(effects, "steelskin_buff_a", guardAt + AT_150, "150 ms after Steelskin's guard was gained");
                    shotAt(effects, "steelskin_buff_c", guardAt + MID_GUARD, f("%d ms after the guard was gained "
                            + "(the middle of its %d ms)", MID_GUARD * 1000 / 60, GemType.STEELSKIN_DURATION_MILLIS));
                    shotAt(effects, "steelskin_buff_b", guardAt + AT_1S, "1 s after the guard was gained");
                }
                if (guardEnd >= 0 && guards == 1) {
                    shotAt(effects, "steelskin_buff_d", guardEnd + AFTER_END, "300 ms after the guard ended");
                }
                if (fortAt >= 0 && renewAt < 0) {
                    shotAt(effects, "fortify_buff_a", fortAt + AT_150, "150 ms after Vigilant Strike's hit gave Fortify");
                    shotAt(effects, "fortify_buff_b", fortAt + AT_1S, "1 s after Vigilant Strike's hit gave Fortify");
                }
                if (firstHitAt >= 0) {
                    shotAt(effects, "fortify_hit_a", firstHitAt, "0 ms after the attacking Drowned's hit landed while "
                            + "Fortified (the update the reduced damage was taken)");
                    shotAt(effects, "fortify_hit_b", firstHitAt + AT_150, "150 ms after the Drowned's hit landed");
                }
                if (fortEnd >= 0) {
                    shotAt(effects, "fortify_buff_c", fortEnd + AFTER_END, "300 ms after Fortify ended");
                }
                if (guard2At >= 0 && tick == guard2At + AT_150) {
                    note(f("AC5 (effects on, no shot) both buffs up, 150 ms after the second Steelskin: guarded %b, "
                                    + "fortified %b; %s", player.isGuarded(), player.isFortified(), lit(effects)));
                }
            } else if (guard2At >= 0) {
                shotAt(effects, "buff_no_effect", guard2At + AT_150, "the effects off (BuffArt.setShown(false)), both "
                        + "buffs up: 150 ms after the second Steelskin, while Fortified");
            }
        }

        private void shotAt(SkillEffects effects, String shot, int at, String when) {
            if (tick != at || !taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            StringBuilder icons = new StringBuilder();
            for (Buff buff : player.getBuffs()) {
                icons.append(icons.length() == 0 ? "" : ", ").append(buff.getName());
            }
            note(f("AC5 %s: %s (update %d of run %d); the player at (%.0f, %.0f); guarded %b, fortified %b; buff icons: "
                            + "%s; Drowned near her %d; %s", shot, when, tick, run + 1, player.getFeetX(), player.getFeetY(),
                    player.isGuarded(), player.isFortified(), icons, countNear(), lit(effects)));
            // A buff up whose effect is not lit fails the spec (AC5): the capture stops with an error.
            if (BuffArt.isShown() && ((player.isGuarded() && litNow[0] == 0)
                    || (player.isFortified() && litNow[1] == 0))) {
                note("AC5 " + shot + ": a buff is up and its effect is not lit  <-- WRONG");
                throw new IllegalStateException("spec 093 AC5: " + shot + ": a buff is up and its effect is not lit");
            }
            // The model's lit count is measured on a probe: the game's own draw (SkillEffects.drawGround) must have
            // drawn it too since Fortify was gained.
            if (player.isFortified() && fortAt >= 0) {
                int draws = effects.getBuffEffects().getFortifyModelDraws() - drawsAtFortify;
                note(f("AC5 %s: frames SkillEffects.drawGround drew Fortify's model in since Fortify was gained: %d "
                        + "(%s)", shot, draws, BuffArt.isShown() ? "more than 0 expected" : "0 expected: effects off"));
                if (BuffArt.isShown() == (draws == 0)) {
                    note("AC5 " + shot + ": drawGround's model draws do not match the effects being shown  <-- WRONG");
                    throw new IllegalStateException("spec 093 AC5: " + shot + ": drawGround's model draws " + draws);
                }
            }
        }

        // SkillEffects.getFortifyModelDraws when Fortify was last gained.
        private int drawsAtFortify;

        // The lit pixels lit() measured last: Steelskin's buff, Fortify's buff, Fortify's hit.
        private int[] litNow = new int[3];

        private int countNear() {
            int count = 0;
            for (Monster monster : zone.getInstance().getMonsters()) {
                count += Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY()) < 200
                        ? 1 : 0;
            }
            return count;
        }

        // The lit pixels of each effect drawn alone round its point (MoltenStrikeArt.measure: changed by more than
        // 25 of 255 on a grey probe), with its state.
        private String lit(SkillEffects effects) {
            StringBuilder text = new StringBuilder(BuffArt.isShown() ? "lit pixels of each effect drawn alone: "
                    : "effects off: no play is started in this run (the newest plays below are run 1's, over); lit "
                    + "pixels of each effect drawn alone: ");
            String[] names = {"Steelskin's buff (newest play)", "Fortify's buff (newest play, with its model while up)",
                    "Fortify's hit (newest play)"};
            ParticlePlayer.Play[] plays = {effects.getBuffEffects().getLastGuardPlay(), effects.getBuffEffects().getLastFortifyPlay(),
                    effects.getBuffEffects().getLastFortifyHit()};
            BuffArt[] arts = {effects.getBuffEffects().steelskinArt(), effects.getBuffEffects().fortifyArt(), effects.getBuffEffects().fortifyArt()};
            litNow = new int[3];
            for (int i = 0; i < plays.length; i++) {
                ParticlePlayer.Play play = plays[i];
                text.append(i == 0 ? "" : "; ").append(names[i]).append(' ');
                if (play == null) {
                    text.append(BuffArt.isShown() ? "no play yet: 0" : "off: 0");
                    continue;
                }
                // A buff's model is drawn while its play goes on (its buff up): SkillEffects.drawGround.
                boolean withModels = i < 2 && !play.isStopped();
                int[] m = arts[i].measure(play, withModels, play.getX(), play.getY());
                litNow[i] = m[0];
                text.append(f("%d (farthest %d px; play age %d updates, stopped %b, live particles %d, sources %d, "
                                + "model layers drawn %d)", m[0], m[1], play.getAge(), play.isStopped(),
                        play.countParticles(), play.getPhase().getSources().size(), withModels
                                ? arts[i].getModels().stream().mapToInt(model -> model.getLayers().size()).sum() : 0));
                if (m[0] == 0 && play.isStopped() && play.countParticles() == 0) {
                    text.append(" (its buff is over and its last particles are gone)");
                } else if (m[0] == 0 && play.countParticles() == 0) {
                    text.append(" (no live particle now)");
                }
            }
            text.append(f("; buff particles live in all %d", effects.getBuffEffects().countBuffParticles()));
            return text.toString();
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        protected void fileLines(BuffArt art) {
            String name = art.getSkill();
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 " + name + ": particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> header = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(art.getParticleFile())) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                boolean inBlock = false;
                while ((line = reader.readLine()) != null) {
                    if (line.equals("emitter") || line.equals("trail")) {
                        inBlock = true;
                    } else if (line.equals("end")) {
                        inBlock = false;
                    }
                    if (line.startsWith("visited ")) {
                        visited.add(line.substring("visited ".length()));
                    } else if (line.startsWith("texture ") && !line.trim().equals("texture -")
                            && !textures.contains(line.substring("texture ".length()).trim())) {
                        textures.add(line.substring("texture ".length()).trim());
                    } else if (!inBlock && (line.startsWith("note ") || line.startsWith("from ")
                            || line.startsWith("unread "))) {
                        header.add(line);
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 " + name + ": could not read " + art.getParticleFile() + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 %s: resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d), meshes %d (header %d), distortion %d (header %d): read = counted %b", name,
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"), countMeshes(file), file.declaredCount("mesh"),
                    countDistortion(file), file.declaredCount("distortion"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 " + name + ": the file's from, note and unread lines: " + String.join(" | ", header));
            note("AC1 " + name + ": visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(art.getFolder() + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 %s: textures named %d, PNG present beside the file %d: all present %b (%s)", name,
                    textures.size(), present, present == textures.size(), list));
            int played = 0;
            int notPlayed = 0;
            for (java.util.Map.Entry<String, ParticlePlayer.Phase> part : art.getPhases().entrySet()) {
                ParticlePlayer.Phase phase = part.getValue();
                StringBuilder playing = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getSources()) {
                    playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
                }
                played += phase.getSources().size();
                note(f("AC1 %s: part %s: played %d%s", name, part.getKey(), phase.getSources().size(),
                        phase.getSources().isEmpty() ? " (no flat or camera-facing emitter of the file is in it)"
                                : ": " + playing));
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                    ParticleFile.Emitter block = left.getKey();
                    notPlayed++;
                    note(f("AC1 %s: %s part, not played: %s (texture %s, mesh %s, blend %s, face %s, lifetime %.2f s, "
                                    + "size %.2f -> %.2f units x emit_scale %.3f = %.1f -> %.1f px): %s", name, part.getKey(),
                            block.label(), block.text("texture", "-"), block.text("mesh", "-"), block.text("blend", "-"),
                            block.text("face", "-"), block.lifetime(), block.curve("size", 0).first(0),
                            block.curve("size", 0).last(0), block.emitScale(),
                            block.curve("size", 0).first(0) * block.emitScale() * K,
                            block.curve("size", 0).last(0) * block.emitScale() * K, left.getValue()));
                }
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    note("AC1 " + name + ": not played (no part): " + each.getKey().label() + ": " + each.getValue());
                }
            }
            java.util.List<String> meshes = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getEmitters()) {
                if (block.isMesh() || block.isDistortion()) {
                    meshes.add(block.label() + " (" + block.text("mesh", "no mesh") + (block.isDistortion()
                            ? ", distortion" : "") + ")");
                }
            }
            note(f("AC1 %s: blocks: %d emitters + %d trails read; played %d; not played %d (each with its reason "
                            + "above); mesh or distortion emitters %d, not played (a 3D model or a bend of the picture "
                            + "behind, not a flat picture): %s; trails %d; blocks in no part %d", name,
                    file.getEmitters().size(), file.getTrails().size(), played, notPlayed, meshes.size(),
                    String.join(", ", meshes), file.getTrails().size(), art.ungiven().size()));
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String k : block.keys()) {
                    if (!USED.contains(k)) {
                        notUsed.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
            }
            note("AC1 " + name + ": lines of the blocks the code does not use, by name (count): " + notUsed
                    + "; of these: texture_game (the game path, a name only), stretch_variance (stretch read without a "
                    + "roll), offset (the bone's offset; the rigs' bones are not exported, every emitter starts at the "
                    + "player's feet), rotation_direction, anim_play_once, flip_x / flip_y (the picture's mirror rolls), "
                    + "`raw` (fields the exporter writes raw); unknown to every player: " + file.getUnknownKeys());
            note("AC1 " + name + ": header lines not used by the player, by name (count): " + file.getUnused());
        }

        private static int countDistortion(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isDistortion() ? 1 : 0;
            }
            return count;
        }

        private static int countMeshes(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isMesh() ? 1 : 0;
            }
            return count;
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        protected void emitterLines(BuffArt art) {
            String name = art.getSkill();
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 " + name + ": part of " + each.getKey().label() + ": " + each.getValue());
            }
            for (java.util.Map.Entry<String, ParticlePlayer.Phase> part : art.getPhases().entrySet()) {
                ParticlePlayer.Phase phase = part.getValue();
                ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
                double parent = parentSeconds(art, part.getKey());
                play.setParentDuration(parent);
                runToEnd(play);
                for (ParticlePlayer.Source source : phase.getSources()) {
                    ParticleFile.Emitter block = source.getBlock();
                    ParticleFile.Curve size = block.curve("size", 0);
                    ParticleFile.Curve alpha = block.curve("alpha", 1);
                    ParticleFile.Curve opacity = block.curve("opacity", 1);
                    ParticleFile.Start start = block.starts().get(0);
                    ParticlePlayer.Measured m = play.measured(source);
                    boolean loops = block.number("infinite", 0) != 0;
                    double exact = block.curve("rate", 0).mean() * source.getDuration();
                    double[] tint = block.tint();
                    note(f("AC2 %s: %s, source %s, index %d, texture %s, tint %s, blend %s%s (graphs %s), type %s, face "
                                    + "%s (drawn %s); lifetime %.3f s (lifetime_variance %.3f s); %s; size %.3f at 0, %.3f at "
                                    + "1 (x emit_scale %.5f x %.4f px per unit = %.1f -> %.1f px across, size_variance %.2f "
                                    + "units); alpha %.3f at 0, %.3f at 1 (opacity %.3f at 0, %.3f at 1); lock to the bone "
                                    + "%s (locked_to_bone %s, locked_to_parent %s); start `%s %s %s %s`; part %s",
                            name, block.label(), block.source(), block.index(), block.texture(),
                            tint == null ? "-" : f("%s %s %s", tint[0], tint[1], tint[2]), block.blend(),
                            source.isAdditive() ? " (added light)" : source.isMultiply() ? " (multiplied)" : "",
                            block.graphs(), block.type(), block.face(), source.isFlat() ? "flat, under the creatures"
                                    : "facing the camera, over the creatures", block.lifetime(), block.lifetimeVariance(),
                            loops ? "continuous (`infinite 1`: emits while the buff is up)"
                                    : source.isScaledToParent() && parent > 0
                                    ? f("repeated over the buff: `raw scale_duration_to_parent 1` read as a loop flag "
                                    + "(scope 3): its own round, emitter_duration %.3f s then lifetime %.3f s = %.3f s, "
                                    + "played again while the buff (%s, %.3f s) is up, each round the file's own burst, "
                                    + "rate %.3f/s x %.3f s = %.3f particles, living %.3f s (so one round's flash alive at "
                                    + "a time, never stacked); %.0f rounds begun in the buff's time, born in one headless "
                                    + "play of the whole buff %d; no round starts after the buff ends",
                                    source.getDuration(), source.getLifetime(), source.getDuration() + source.getLifetime(),
                                    art.getSkill(), parent, block.curve("rate", 0).mean(), source.getDuration(), exact,
                                    source.getLifetime(), Math.ceil(parent / (source.getDuration() + source.getLifetime())),
                                    m.born)
                                    : f("played once at the start: rate %.3f/s x emitter_duration %.3f s = %.3f particles "
                                    + "(born in one play %d)", block.curve("rate", 0).mean(), source.getDuration(), exact,
                                    m.born), size.first(0), size.last(0), block.emitScale(), K,
                            size.first(0) * block.emitScale() * K, size.last(0) * block.emitScale() * K,
                            block.sizeVariance(), alpha.first(0), alpha.last(0), opacity.first(0), opacity.last(0),
                            source.isFollowing() ? "on: its particles ride with the player" : "off: they stay where born",
                            block.text("locked_to_bone", "-"), block.text("locked_to_parent", "-"), start.time(),
                            start.animation(), start.boneGroup(), start.file(), part.getKey()));
                }
            }
            note("AC2 " + name + ": no emitter is played that the file does not name: the sources are the file's blocks "
                    + (name.equals(BuffArt.VITALITY)
                    ? "whose start line names an aura file (" + BuffArt.AURA_FILES + ") or an affected file ("
                            + BuffArt.AFFECTED_FILES + ")"
                    : "whose start line names a buff file (" + BuffArt.BUFF_FILES + ") or the hit file ("
                            + BuffArt.HIT_FILES + ")")
                    + ", minus the mesh and distortion ones; loops: no block of the file says "
                    + "`infinite 1` or emitter_duration 0; a block with `raw scale_duration_to_parent 1` in the buff part "
                    + "is read as a loop flag: it repeats its own round (emitter_duration + lifetime, the file's count "
                    + "and lifetime each time) while the buff is up (ParticlePlayer.repeats, the buff's length given by "
                    + "SkillEffects.updateBuffEffects through Play.setParentDuration; unverified reading of the field); "
                    + "every other one plays once at its part's start as the file gives it");
        }

        // The parent length a part's plays are given: a buff part the buff's whole time (Steelskin's guard 1.5 s,
        // Fortify 8 s), the hit part none.
        private static double parentSeconds(BuffArt art, String part) {
            if (!part.equals(BuffArt.BUFF)) {
                return 0;
            }
            return (art.getSkill().equals(BuffArt.STEELSKIN) ? GemType.STEELSKIN_DURATION_MILLIS
                    : GemType.VIGILANT_STRIKE_FORTIFY_MILLIS) / 1000.0;
        }

        private static int runToEnd(ParticlePlayer.Play play) {
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                play.update();
                updates++;
            }
            return updates;
        }

        // AC3: 400 plays of each part headless: each emitter's mean age at death against its lifetime (or the mean
        // of its rolled lifetimes clamped to one update), and the part's length.
        protected void lifetimes(BuffArt art) {
            for (java.util.Map.Entry<String, ParticlePlayer.Phase> part : art.getPhases().entrySet()) {
                String name = art.getSkill() + " " + part.getKey();
                ParticlePlayer.Phase phase = part.getValue();
                java.util.List<ParticlePlayer.Source> sources = phase.getSources();
                if (sources.isEmpty()) {
                    note("AC3 " + name + ": no emitter played, nothing to time");
                    continue;
                }
                int runs = 400;
                int[] died = new int[sources.size()];
                double[] ageSum = new double[sources.size()];
                double[] rolledSum = new double[sources.size()];
                int lengthMax = 0;
                double lengthSum = 0;
                for (int s = 0; s < runs; s++) {
                    // Seeds far apart: java.util.Random's first draws of neighbouring seeds are close together.
                    ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                    play.setParentDuration(parentSeconds(art, part.getKey()));
                    int length = runToEnd(play);
                    lengthMax = Math.max(lengthMax, length);
                    lengthSum += length;
                    for (int k = 0; k < sources.size(); k++) {
                        ParticlePlayer.Measured m = play.measured(sources.get(k));
                        died[k] += m.died;
                        ageSum[k] += m.ageAtDeathSum;
                        rolledSum[k] += m.rolledLifetimeSum;
                    }
                }
                double parent = parentSeconds(art, part.getKey());
                double longest = phase.longestLife(parent);
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    double life = source.getLifetime();
                    double variance = source.getLifetimeVariance();
                    boolean repeats = ParticlePlayer.repeats(source, parent);
                    // The expected mean of the rolls max(one update, lifetime + u x variance), u uniform in -1..1.
                    double expected = 0;
                    int points = 10000;
                    for (int i = 0; i < points; i++) {
                        double u = -1 + 2 * (i + 0.5) / points;
                        expected += Math.max(DT, life + u * variance);
                    }
                    expected /= points;
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f s (read as "
                                    + "seconds either way, uniform, as spec 087's player; the shortest roll %.3f s, %s)%s; "
                                    + "expected mean %.4f s; mean rolled lifetime %.4f s; mean age at death %.4f s (%+.1f ms "
                                    + "off the expected mean: within one update, 17 ms = %b)", name,
                            source.getBlock().label(), died[k], runs, life, variance, life - variance,
                            life - variance >= DT ? "over one update: no clamp" : "under one update: clamped to one",
                            repeats ? f(", its round (emitter_duration + lifetime %.3f s) repeated over the buff's "
                                    + "%.3f s (`scale_duration_to_parent 1`), each particle living the file's lifetime",
                                    source.getDuration() + life, parent) : "",
                            expected, rolledSum[k] / Math.max(1, died[k]), mean, (mean - expected) * 1000,
                            Math.abs(mean - expected) <= 0.017));
                }
                note(f("AC3 %s length (updates from the start until its last particle is gone) over %d plays: mean "
                                + "%.1f, longest %d; the file's longest start + emitter_duration (%s) + lifetime + variance "
                                + "= %.3f s = %d updates: the longest within 2 updates of it = %b", name, runs,
                        lengthSum / runs, lengthMax, parent > 0 ? f("the buff's %.3f s where a block says "
                                + "`scale_duration_to_parent 1`: its last round may start until then", parent)
                                : "the file's", longest,
                        (int) Math.round(longest / DT),
                        Math.abs(lengthMax - Math.round(longest / DT)) <= 2));
            }
        }

        // AC4 / scope 7: the biggest emitter played of each file, at its largest size, next to the player's height.
        protected void sizes(BuffArt art) {
            ActorSprite sprite = player.getSprite(Creature.State.IDLE);
            int frameHeight = sprite.getFrameHeight();
            int body = sprite.getTallestHeadHeight();
            for (java.util.Map.Entry<String, ParticlePlayer.Phase> part : art.getPhases().entrySet()) {
                ParticleFile.Emitter biggest = null;
                for (ParticlePlayer.Source source : part.getValue().getSources()) {
                    if (biggest == null || largest(source.getBlock()) > largest(biggest)) {
                        biggest = source.getBlock();
                    }
                }
                if (biggest == null) {
                    note(f("AC4 scope 7 %s %s: no emitter played in this part; the player's sprite frame is %d px high "
                            + "(her body %d px from the feet to the top of the head)", art.getSkill(), part.getKey(),
                            frameHeight, body));
                    continue;
                }
                double px = largest(biggest) * K;
                double withRoll = (biggest.curve("size", 0).largest(0) + biggest.sizeVariance()) * biggest.emitScale() * K;
                note(f("AC4 scope 7 %s %s: the biggest emitter played, %s (%s, face %s): its largest size %.3f units x "
                                + "emit_scale %.5f x %.4f = %.1f px across (%.1f px with the largest size roll +%.2f units); "
                                + "the player's sprite frame height %d px: ratio %.2f (her drawn body, feet to head, %d px: "
                                + "ratio %.2f); the picture is not resized", art.getSkill(), part.getKey(), biggest.label(),
                        biggest.text("texture", "-"), biggest.face(), biggest.curve("size", 0).largest(0),
                        biggest.emitScale(), K, px, withRoll, biggest.sizeVariance(), frameHeight, px / frameHeight, body,
                        px / body));
            }
        }

        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // AC4: the constants the change adds, and what the files hold that is not drawn.
        private void constants() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the files' sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note(f("AC4 constants the change adds: none that change the effect. BuffArt: the names of its two files and "
                            + "parts (STEELSKIN, FORTIFY, BUFF, HIT), the effect file names that pick a part (BUFF_FILES = "
                            + "%s, HIT_FILES = %s: names read from T:buffvisuals r1069 / r423, the .epk's attached .ao, and "
                            + "T:miscanimated r572), and WARM_UP_LIMIT = 200 updates (a warm-up play's longest run at "
                            + "loading; for drawing speed only). Warm-up at loading took %.0f ms (Steelskin) and %.0f ms "
                            + "(Fortify). SkillEffects: none (the plays' seeds come from the existing nextPlaySeed). Player: "
                            + "a count of hits taken while Fortified (no number). ZoneScene: none. Every emitter is played "
                            + "at the player's feet (height 0, as every earlier effect: the player's bones, such as "
                            + "Iron_Skin.epk's `chest_fx`, are not exported)", BuffArt.BUFF_FILES, BuffArt.HIT_FILES,
                    zone.getEffects().getBuffEffects().steelskinArt().getWarmUpMillis(), zone.getEffects().getBuffEffects().fortifyArt().getWarmUpMillis()));
            note("AC1 left out (not exported): Metadata/Effects/Spells/fortify/surge/* (fortify_weapon_cl_unarm.ao, "
                    + "fortify_weapon_oneh.ao, fortify_weapon_twoh.ao, fortify_weapon_staff_main.ao, "
                    + "fortify_weapon_staff_off.ao, fortify_unarmed_l/_r.epk, fortify_two_hand_l/_r.epk, fortify_surge.epk, "
                    + "fortify_staff_main/_off.epk, fortify_one_hand_l/_r.epk: the weapon's effects per weapon type) and "
                    + "fortify/onhit/* (fortressbuff.ao, fortressbuff2.ao, fortify_onhit.epk, fortify_onhit2.epk: the "
                    + "attacker's effects): not named by T:buffvisuals r423 (fortify, EPKFiles1 = fortify/buff/"
                    + "fortifybuff.epk) nor by T:miscanimated r572 (FortifyHit); the file list is the game's "
                    + "(poe_data_tools list metadata/effects/spells/fortify/**)");
            note("AC1 what the buff files hold and how it is drawn: fortifybuff.epk only attaches fortifybuff.ao, whose "
                    + "only look is a skinned model (AnimationController metadata fortifybuff.amd, default_animation "
                    + "`loop`; SkinMesh skin fortifybuff.sm) and no particle. Its two shapes are flat squares (the mesh's "
                    + "bounding box is 0.19 units deep), so they are drawn as flat pictures, as a flat emitter is: "
                    + "BuffArt.Model, read from the game's .ao, .sm, .mat and translated mesh copies (lines below). Not "
                    + "drawn of it: its animation `loop` (keyframes packed in the .ast, not exported: the rings stand "
                    + "still) and its texture coordinates (the translation gives none that read: the whole picture spans "
                    + "the square, unverified). Iron_Skin.epk's own RenderPasses (Iron_Skin_epk_pass0.mat, an `Append` "
                    + "pass drawn over the character's own 3D model: by its name the steel skin itself; the character is "
                    + "a 2D sprite here, so there is no model to draw it on) and PlayMiscEffectPackOnEnd "
                    + "(QuickGuardFadeOut) are not read by the exporter (its `unread epk_feature` lines; the exporter "
                    + "lives in C:\\Projects\\poe-extract and is not changed); its ParticleEffect (guard_fx.pet on the "
                    + "`chest_fx` bone group, drawn at the feet: the bones are not exported) is read: one flash "
                    + "(blink_holy_shine) played, one distortion mesh (caustics on low_sphere.fmt) not; quickguardaudio.ao "
                    + "is sound only. guard_fx.pet's blocks carry `raw scale_duration_to_parent 1`, read by "
                    + "ParticleFile.Emitter.rawNumber from the exporter's `raw` line and read as a loop flag (scope 3): "
                    + "the block's own round (emitter_duration 0.01 s + lifetime 0.7 s) is played again while the guard "
                    + "is up, each time the file's one-particle burst, so one flash is alive at a time and none stack "
                    + "(ParticlePlayer.repeats; the reading of the field is unverified). Readings tried and dropped: "
                    + "emitting at the file's rate for the whole guard (attempt 2: ~80 flashes stacked into a white disc "
                    + "hiding the player) and stretching the one burst's life to the guard (0 lit pixels at 1 s: its "
                    + "alpha x opacity curves fade it out). Iron_Skin_epk_pass0.mat (extracted to "
                    + "poe-extract/out/t03/steelskin) is a 3D lighting pass: Metal_Skin.fxgraph (TimeScale 1.5), "
                    + "VertexTremble, NormalLerp and FresnelGlow_Flash (Emissive Color 1.0 0.85 0.4) on the character's "
                    + "model; not drawn (rendering 3D parts is out of scope, the character is a sprite)");
            for (BuffArt art : arts()) {
                for (BuffArt.Model model : art.getModels()) {
                    note("AC1 " + art.getSkill() + " model " + model.getAo() + ": skin " + model.getSkin() + ", mesh "
                            + model.getMesh() + ", animation " + model.getAnimation() + " (not played)");
                    for (String line : model.getLog()) {
                        note("AC1 " + art.getSkill() + " model: " + line);
                    }
                    for (BuffArt.Layer layer : model.getLayers()) {
                        note(f("AC4 scope 7 %s model layer %s: material %s, picture %s, blend %s, tint %s, square %.2f x "
                                        + "%.2f units at %.2f units up x %.4f = %.1f px across (squashed to %.1f px), %.1f px "
                                        + "above the feet", art.getSkill(), layer.shape(), layer.material(), layer.picture(),
                                layer.blend().getMode(), java.util.Arrays.toString(layer.tint()), layer.width(),
                                layer.depth(), layer.height(), K, layer.width() * K,
                                layer.depth() * K * ParticlePlayer.FLAT, layer.height() * K));
                    }
                }
            }
        }

        private BuffArt[] arts() {
            return new BuffArt[]{zone.getEffects().getBuffEffects().steelskinArt(), zone.getEffects().getBuffEffects().fortifyArt()};
        }

        // AC8: the buffs and a Fortify hit played headless from the same seed (a player made for the numbers:
        // Steelskin used, Fortify given, one hit taken), the positions of their particles every 6 updates over the
        // first second compared.
        private void sameSeed() {
            java.util.List<double[]> one = positionsHeadless(4242);
            oneAtSecond = lastAtSecond;
            java.util.List<double[]> two = positionsHeadless(4242);
            twoAtSecond = lastAtSecond;
            java.util.List<double[]> other = positionsHeadless(4243);
            otherAtSecond = lastAtSecond;
            int sampled = 0;
            int equal = 0;
            int step = Math.max(1, one.size() / 16);
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i += step) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            note(f("AC8 headless from seed 4242 twice: the particles of Steelskin's buff and Fortify's hit (Fortify's buff "
                            + "has no particle: its model has no random part) at every 6th update of the first second "
                            + "after the buffs started, %d and %d positions in all; %d of %d sampled values equal (x and y "
                            + "of %d particles spread over the second): all equal %b; seed 4243 gives other positions = %b",
                    one.size(), two.size(), equal, sampled, sampled / 2, equal == sampled && sampled == 32,
                    !samePositions(one, other)));
            int atOne = Math.min(oneAtSecond.size(), twoAtSecond.size());
            int equalAtOne = 0;
            for (int i = 0; i < atOne; i++) {
                equalAtOne += oneAtSecond.get(i)[0] == twoAtSecond.get(i)[0]
                        && oneAtSecond.get(i)[1] == twoAtSecond.get(i)[1] ? 1 : 0;
            }
            note(f("AC8 at exactly 1 s (update 60, Steelskin's second round alive): %d and %d live "
                            + "particles from seed 4242 twice, %d of %d at the same x and y: all equal %b; seed 4243 at "
                            + "1 s: %d live, other positions = %b", oneAtSecond.size(), twoAtSecond.size(), equalAtOne,
                    atOne, atOne > 0 && equalAtOne == atOne && oneAtSecond.size() == twoAtSecond.size(),
                    otherAtSecond.size(), !samePositions(oneAtSecond, otherAtSecond)));
            if (atOne == 0) {
                note("AC8 at 1 s: no particle alive  <-- WRONG");
            }
        }

        private java.util.List<double[]> oneAtSecond = java.util.List.of();
        private java.util.List<double[]> twoAtSecond = java.util.List.of();
        private java.util.List<double[]> otherAtSecond = java.util.List.of();

        private java.util.List<double[]> lastAtSecond = java.util.List.of();

        private static boolean samePositions(java.util.List<double[]> a, java.util.List<double[]> b) {
            if (a.size() != b.size()) {
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                if (a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1]) {
                    return false;
                }
            }
            return true;
        }

        private java.util.List<double[]> positionsHeadless(long seed) {
            BuffArt.setShown(true);
            Player who = fortifyPlayer(ItemGenerator.gem(GemType.VIGILANT_STRIKE), ItemGenerator.gem(GemType.STEELSKIN));
            Item gem = who.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(2).getGem();
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            effects.getBuffEffects().updateBuffEffects(who);
            use(who, gem);
            who.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            who.takeHit(Damage.physical(10), new java.util.Random(seed));
            java.util.List<double[]> at = new java.util.ArrayList<>();
            for (int update = 1; update <= 60; update++) {
                effects.getBuffEffects().updateBuffEffects(who);
                if (update % 6 == 0) {
                    at.addAll(effects.getBuffEffects().buffPositions());
                }
            }
            lastAtSecond = effects.getBuffEffects().buffPositions();
            return at;
        }
    }

    // Spec 093 AC9: Steelskin's guard and Fortify up together, and a hit taken while Fortified, over 300 measured
    // updates (test set-up: Fortify given directly, Steelskin's cooldown reset and the guard used again each time it
    // ends, a 1-damage hit on the player every time the hit flash is over), so both effects play all through.
    static class BuffEffectFrameTime extends WarcryScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private final java.util.Random hitRandom = new java.util.Random(93);
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int guards;
        private int hitsGiven;
        private int lastHitAt;

        @Override
        protected String name() {
            return "buff_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                BuffArt.setShown(true);
                player.setLevel(10);
                wearVigilant(player, vigil, null, steel);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(93);
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: Steelskin used (its guard used again each time it "
                                + "ends, the cooldown reset: test set-up), Fortify given for 8 s, and a 1-damage hit on the "
                                + "player each time the hit flash is over (every %d updates); pictures made by the particle "
                                + "player before %d (prepared at loading: %d and %d)", hitCycle(), lastMade,
                        zone.getEffects().getBuffEffects().steelskinArt().countPictures(), zone.getEffects().getBuffEffects().fortifyArt().countPictures()));
                player.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
                guard();
                hit();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
            then(1, () -> game.stop());
        }

        // Updates from one hit to the next: the hit part's longest life.
        private int hitCycle() {
            return (int) Math.ceil(zone.getEffects().getBuffEffects().fortifyArt().getPhase(BuffArt.HIT).longestLife()
                    / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9);
        }

        private void guard() {
            Engine.Cooldown cooldown = player.getCooldowns().getCooldown(steel);
            if (cooldown != null) {
                cooldown.reset();
            }
            if (use(player, steel) == Player.SkillUse.USED) {
                guards++;
            }
        }

        private void hit() {
            player.takeHit(Damage.physical(1), hitRandom);
            hitsGiven++;
            lastHitAt = counted;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting || counted >= SAMPLE) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            SkillEffects effects = zone.getEffects();
            peak = Math.max(peak, effects.getBuffEffects().countBuffParticles());
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d: %.1f ms, %d live", counted,
                        game.getLastFrameMillis(), effects.getBuffEffects().countBuffParticles()));
            }
            counted++;
            if (counted == 9) {
                FrameCapture.request("buff_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC9 shot buff_effect_frame_time 150 ms after both buffs and "
                                + "the first hit: guarded %b, fortified %b, buff plays %d, live particles %d",
                        player.isGuarded(), player.isFortified(), effects.getBuffEffects().countBuffPlays(), effects.getBuffEffects().countBuffParticles()));
            }
            if (!player.isGuarded()) {
                guard();
            }
            if (counted - lastHitAt >= hitCycle()) {
                hit();
            }
            if (!player.isFortified()) {
                player.fortify(GemType.VIGILANT_STRIKE_FORTIFY_MILLIS);
            }
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int madeAfterFirst = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
            }
            note(frameTimeSummary("AC9 both buffs and the hit flash", measured));
            note("AC9 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            note(String.format(java.util.Locale.ROOT, "AC9 %d updates measured (the first left out); guards used %d, hits "
                            + "taken while Fortified %d: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over "
                            + "50 = %b); peak live particles %d (under 600 = %b); warm-up at loading %.0f ms and %.0f ms",
                    measured.size(), guards, hitsGiven, average, average < 16.7, worst, worst <= 50, peak, peak < 600,
                    zone.getEffects().getBuffEffects().steelskinArt().getWarmUpMillis(), zone.getEffects().getBuffEffects().fortifyArt().getWarmUpMillis()));
            note(String.format(java.util.Locale.ROOT, "AC9 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
