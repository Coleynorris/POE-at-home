package scenarios;

import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Stat;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// The capture scenarios of spec 004-cooldown-class:
// Reusable Cooldown class for the game's timers.
public final class Spec004CooldownClass {
    private Spec004CooldownClass() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cooldown_in_game", CooldownInGame::new);
        registry.register("cooldown_unit", CooldownUnit::new);
    }

    // The Cooldown class on its own: a script of calls, each with the expected result next
    // to the real one.
    static class CooldownUnit implements CaptureScenario {
        private boolean allPassed = true;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 2) {
                game.stop();
            }
            if (updatesInZone != 0) {
                return;
            }
            // A shot only so the capture run has a picture; the notes are the result.
            FrameCapture.request("cooldown_unit");
            Engine.Cooldown timer = new Engine.Cooldown();
            timer.start(3);
            check("start(3) remaining", 3, timer.remaining());
            check("start(3) ready", false, timer.isReady());
            for (int i = 0; i < 3; i++) {
                timer.tick();
            }
            check("after 3 tick() ready", true, timer.isReady());
            check("after 3 tick() remaining", 0, timer.remaining());
            timer.tick();
            check("extra tick() remaining", 0, timer.remaining());
            check("Cooldown.seconds(1.65)", 99, Engine.Cooldown.seconds(1.65));
            timer.start(60);
            for (int i = 0; i < 30; i++) {
                timer.tick();
            }
            check("fraction() after start(60) and 30 ticks", 0.5, timer.fraction());
            for (int i = 0; i < 30; i++) {
                timer.tick();
            }
            check("fraction() when ready", 0.0, timer.fraction());
            timer.start(10);
            timer.reset();
            check("reset() ready", true, timer.isReady());

            Engine.Cooldown stored = new Engine.Cooldown(2);
            check("new Cooldown(2) uses()", 2, stored.uses());
            check("first tryUse(60)", true, stored.tryUse(60));
            check("uses() after first tryUse", 1, stored.uses());
            check("second tryUse(60)", true, stored.tryUse(60));
            check("uses() after second tryUse", 0, stored.uses());
            check("third tryUse(60)", false, stored.tryUse(60));
            for (int i = 0; i < 60; i++) {
                stored.tick();
            }
            check("uses() after 60 ticks", 1, stored.uses());
            for (int i = 0; i < 60; i++) {
                stored.tick();
            }
            check("uses() after 120 ticks", 2, stored.uses());
            check("new Cooldown() uses()", 1, new Engine.Cooldown().uses());
            FrameCapture.note("all checks passed = " + allPassed);
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            allPassed &= same;
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }

    // The game's timers at work: a normal Drowned next to the player swings twice (the
    // updates between the two swing starts are logged), then the life flask is drunk (its
    // recovery is timed) and a level is gained (the message is timed and shot).
    static class CooldownInGame implements CaptureScenario {
        // Extra maximum life for the flask test only, so all 70 life of the flask fits.
        private static final double EXTRA_LIFE = 100;
        private static final double LIFE_BEFORE_FLASK = 40;
        private Monster monster;
        private Creature.State lastState;
        private int firstSwing = -1;
        private int drankAt = -1;
        private double lifeBefore;
        private Item flask;
        private int levelUpAt = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                monster = new Monster(player.getFeetX() + 50, player.getFeetY(), 1);
                zone.prepare(monster);
                zone.getInstance().addMonsterNow(monster);
                lastState = monster.getState();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "monster: normal Drowned placed %.0f px right of the player (attack reach %.0f), rarity %s",
                        monster.getFeetX() - player.getFeetX(), monster.getAttackReach(), monster.getRarity()));
                return;
            }
            if (monster == null || firstSwing != -2) {
                if (monster != null) {
                    watchSwings(updatesInZone, player, zone);
                }
                return;
            }
            if (drankAt == -1) {
                drinkFlask(updatesInZone, player);
            } else if (drankAt >= 0) {
                if (!player.isRecovering(flask)) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "flask: recovery ran %d updates (expected %d = 3.0 s x 60), life %.2f -> %.2f, "
                                    + "gained %.2f (expected 70)",
                            updatesInZone - drankAt, 180, lifeBefore, player.getLife(), player.getLife() - lifeBefore));
                    drankAt = -2;
                    player.getStats().removeSource("capture");
                }
            } else if (levelUpAt == -1) {
                int level = player.getLevel();
                player.gainLevel();
                levelUpAt = updatesInZone;
                FrameCapture.request("cooldown_in_game");
                FrameCapture.note("level up: " + level + " -> " + player.getLevel() + " at update " + updatesInZone
                        + ", message showing = " + player.isShowingLevelUp());
            } else if (!player.isShowingLevelUp()) {
                FrameCapture.note("level up: message ended at update " + updatesInZone + ", shown for "
                        + (updatesInZone - levelUpAt) + " updates (expected 240 = 4 s x 60)");
                game.stop();
            }
        }

        // A swing starts when the monster goes into its attack state.
        private void watchSwings(int updatesInZone, Player player, ZoneScene zone) {
            Creature.State state = monster.getState();
            if (state == Creature.State.ATTACK && lastState != Creature.State.ATTACK) {
                if (firstSwing < 0) {
                    firstSwing = updatesInZone;
                    FrameCapture.note("monster: first swing starts at update " + updatesInZone);
                } else {
                    int expected = (int) Math.round(monster.getAttackTime() / monster.getAttackSpeed());
                    FrameCapture.note("monster: second swing starts at update " + updatesInZone);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "monster: updates between swings %d, expected round(%d (AttackSpeed 2400 ms x 60 / 1000) "
                                    + "/ %.2f) = %d -> %b (the swing animation itself is %d updates)",
                            updatesInZone - firstSwing, monster.getAttackTime(), monster.getAttackSpeed(), expected,
                            updatesInZone - firstSwing == expected, monster.getStateDuration(Creature.State.ATTACK)));
                    // Done with it: taken away so nothing hits the player during the flask test.
                    zone.getInstance().removeMonsterNow(monster);
                    firstSwing = -2;
                }
            }
            lastState = state;
        }

        // As key 1 does; the life is lowered first (with extra maximum life) so the whole
        // flask is gained.
        private void drinkFlask(int updatesInZone, Player player) {
            player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, EXTRA_LIFE, "capture"));
            player.takeDamage(player.getLife() - LIFE_BEFORE_FLASK);
            flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
            lifeBefore = player.getLife();
            boolean drunk = player.useFlask(EquipmentSlot.FLASK_1);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask: %s drunk = %b at update %d, life %.2f of %d, life regeneration %.2f/s",
                    flask.getBase().getDisplayName(), drunk, updatesInZone, lifeBefore, player.getMaximumLife(),
                    player.getStats().get(Stat.LIFE_REGENERATION)));
            drankAt = updatesInZone;
        }
    }
}
