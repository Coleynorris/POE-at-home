package scenarios;

import Exile.actors.Creature;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Damage;
import Exile.combat.PlayerCombat;
import Exile.world.AreaInstance;
import Exile.world.InstanceCache;
import Exile.*;

// "Play like a player" scenarios for the smoke set: each plays a short session the way a player
// does (kill, leave, come back, save, reload, die, level up) and checks what must still be true
// afterwards. The feature scenarios check one feature each and only write notes; the bugs found
// by hand on 2026-12-09 (Hillock back after a reload or after ten minutes away, no level-up
// sound) sat between features. A check that fails here throws, so the run ends with an error
// and smoke.ps1 reports the scenario as failed: no baseline or reviewer is needed to see it.
public final class PlayerSessions {
    private static final String STRAND = "1_1_1";

    private PlayerSessions() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("player_reload_boss_dead", ReloadBossDead::new);
        registry.register("player_leave_and_return", LeaveAndReturn::new);
        registry.register("player_die_and_respawn", DieAndRespawn::new);
        registry.register("player_level_up", LevelUp::new);
    }

    // What the four sessions share: a new character with the real starting kit in The Twilight
    // Strand, the save triggers on, its own temporary characters folder (SaveScript).
    abstract static class Session extends SaveScript {
        private int checks;

        Session() {
            super(false);
        }

        // One thing a player would notice. A false one ends the run with an error.
        protected void check(boolean ok, String what) {
            checks++;
            note((ok ? "ok: " : "WRONG: ") + what);
            if (!ok) {
                throw new IllegalStateException(name() + ": " + what);
            }
        }

        protected void done() {
            // One picture of how the session ends (a capture run must write at least one).
            then(5, () -> {
                Engine.FrameCapture.request(name());
                note("session over: " + checks + " checks, all ok");
            });
        }

        protected Hillock hillock() {
            for (Monster monster : zone().getInstance().getMonsters()) {
                if (monster instanceof Hillock found) {
                    return found;
                }
            }
            return null;
        }

        protected int living() {
            int count = 0;
            for (Monster monster : zone().getInstance().getMonsters()) {
                if (!monster.isDead()) {
                    count++;
                }
            }
            return count;
        }

        // Kills through the player's hit path, as a blow of the player would: the kill gives its
        // experience, its flask charges, its drops and, for a boss, its quest flag.
        protected void kill(Monster monster) {
            for (int blow = 0; blow < 5 && !monster.isDead(); blow++) {
                zone().strike(monster, Damage.physical(1e7));
            }
        }

        // Kills that many ordinary monsters, the nearest first. Returns how many died.
        protected int killOrdinary(int wanted) {
            Player player = player();
            java.util.List<Monster> monsters = new java.util.ArrayList<>(zone().getInstance().getMonsters());
            monsters.removeIf(monster -> monster.isDead() || monster instanceof Hillock);
            monsters.sort(java.util.Comparator.comparingDouble(monster -> Math.hypot(monster.getFeetX()
                    - player.getFeetX(), monster.getFeetY() - player.getFeetY())));
            int killed = 0;
            for (Monster monster : monsters) {
                if (killed == wanted) {
                    break;
                }
                kill(monster);
                if (monster.isDead()) {
                    killed++;
                }
            }
            return killed;
        }

        protected boolean hillockFlag() {
            return game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK);
        }

        // Steps: Hillock killed in the Strand the run starts in.
        protected void killHillockStep() {
            thenWhen(() -> inArea(STRAND, 20), 5, () -> {
                Hillock hillock = hillock();
                check(hillock != null && !hillock.isDead(), "a new character's Twilight Strand has Hillock, alive");
                check(!hillockFlag(), "the quest flag " + PlayerCombat.KILLED_HILLOCK + " is not set before the kill");
                kill(hillock);
                check(hillock.isDead(), "Hillock dies from the player's blows");
            });
            then(1, () -> check(hillockFlag(), "killing Hillock sets " + PlayerCombat.KILLED_HILLOCK));
        }

        // Steps: Exit to Character Selection from the Escape menu, then Play on the title screen.
        protected void exitAndPlayAgain() {
            exitToList();
            clickButton(() -> game.getTitleScreen().getPlayButton());
        }
    }

    // Kill Hillock, walk into town, exit to the character list, play again, go back to the
    // Strand: the character is the same and Hillock is not there (the bug fixed by e67342f).
    static class ReloadBossDead extends Session {
        private Player before;
        private int level;
        private long experience;
        private int gold;
        private int bagItems;

        @Override
        protected String name() {
            return "player_reload_boss_dead";
        }

        @Override
        protected void script() {
            killHillockStep();
            then(1, () -> {
                check(killOrdinary(2) == 2, "two more monsters die from the player's blows");
                player().setGold(player().getGold() + 37);
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN, 30), 1, () -> {
                before = player();
                level = before.getLevel();
                experience = before.getExperience();
                gold = before.getGold();
                bagItems = before.getInventory().getItems().size();
                note("in town before the exit: level " + level + ", experience " + experience + ", gold " + gold + ", "
                        + bagItems + " items in the bag, saves so far " + game.getSaves());
                check(experience > 0, "the kills gave experience");
            });
            exitAndPlayAgain();
            thenWhen(() -> inArea(TOWN, 10), 1, () -> {
                Player now = player();
                check(now != before, "Play built a new game from the file");
                check(now.getLevel() == level && now.getExperience() == experience, "level and experience are the same"
                        + " after the reload (" + now.getLevel() + ", " + now.getExperience() + ")");
                check(now.getGold() == gold, "gold is the same after the reload (" + now.getGold() + ")");
                check(now.getInventory().getItems().size() == bagItems, "the bag holds the same number of items ("
                        + now.getInventory().getItems().size() + ")");
                check(hillockFlag(), PlayerCombat.KILLED_HILLOCK + " is still set after the reload");
                game.travelTo(STRAND);
            });
            thenWhen(() -> inArea(STRAND, 10), 1, () -> {
                check(hillock() == null, "the Strand built after the reload has no Hillock");
                check(living() > 0, "the Strand built after the reload has its other monsters (" + living() + ")");
                check(!player().isDead() && player().getLife() > 0, "the player is alive in the Strand");
            });
            done();
        }
    }

    // Kill Hillock and a few monsters, go to town and come straight back (the same Strand, the
    // dead stay dead), then come back eleven minutes later (a new Strand, still no Hillock).
    static class LeaveAndReturn extends Session {
        private long clock = 1_000_000;
        private final InstanceCache cache = new InstanceCache(() -> clock);
        private AreaInstance first;
        private int livingBefore;

        @Override
        protected String name() {
            return "player_leave_and_return";
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        protected void script() {
            killHillockStep();
            then(1, () -> {
                check(killOrdinary(3) == 3, "three more monsters die from the player's blows");
                first = zone().getInstance();
                livingBefore = living();
                note("leaving the Strand with " + livingBefore + " monsters alive");
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN, 10), 1, () -> game.travelTo(STRAND));
            thenWhen(() -> inArea(STRAND, 10), 1, () -> {
                check(zone().getInstance() == first, "back within ten minutes: the same Strand");
                check(living() == livingBefore, "the monsters killed before stay dead (" + living() + " alive, "
                        + livingBefore + " when leaving)");
                Hillock hillock = hillock();
                check(hillock == null || hillock.isDead(), "Hillock is still dead");
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN, 10), 1, () -> {
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
                note("eleven minutes pass in town");
                game.travelTo(STRAND);
            });
            thenWhen(() -> inArea(STRAND, 10), 1, () -> {
                check(zone().getInstance() != first, "back after eleven minutes: a new Strand");
                check(hillock() == null, "the new Strand has no Hillock");
                check(living() > 0, "the new Strand has monsters again (" + living() + ")");
                check(hillockFlag(), PlayerCombat.KILLED_HILLOCK + " is still set");
                check(!player().isDead() && player().getLife() > 0, "the player is alive in the new Strand");
            });
            done();
        }
    }

    // Kill two monsters, die, resurrect at the checkpoint: alive with full life in the same
    // Strand, the level and the bag as before, the dead monsters still dead, and the player can
    // go on killing.
    static class DieAndRespawn extends Session {
        private AreaInstance instance;
        private int level;
        private int bagItems;
        private int livingBefore;
        private long experienceAfterRespawn;

        @Override
        protected String name() {
            return "player_die_and_respawn";
        }

        @Override
        protected void script() {
            thenWhen(() -> inArea(STRAND, 30), 1, () -> {
                // The monsters stay where they are: this session is about the death, not the fight.
                for (Monster monster : zone().getInstance().getMonsters()) {
                    monster.setNoticeRange(0);
                }
                check(killOrdinary(2) == 2, "two monsters die from the player's blows");
                Player player = player();
                instance = zone().getInstance();
                level = player.getLevel();
                bagItems = player.getInventory().getItems().size();
                livingBefore = living();
                player.takeHit(Damage.physical(player.getLife() + 1));
                check(player.isDead(), "a blow for all the player's life kills the player");
            });
            thenWhen(() -> player().isDead() && player().getStateUpdates() >= player().getStateDuration(Creature.State.DEATH),
                    5, () -> check(zone().getDeathPanel().getCheckpointBox() != null, "the death panel offers the checkpoint"));
            clickOn(() -> centre(zone().getDeathPanel().getCheckpointBox()));
            then(10, () -> {
                Player player = player();
                check(!player.isDead(), "Resurrect at Checkpoint brings the player back");
                check(player.getLife() == player.getMaximumLife(), "with full life (" + player.getLife() + " of "
                        + player.getMaximumLife() + ")");
                check(STRAND.equals(game.getCurrentAreaId()) && zone().getInstance() == instance, "in the same Strand");
                check(player.getLevel() == level, "at the same level (" + player.getLevel() + ")");
                check(player.getInventory().getItems().size() == bagItems, "with the same bag (" + bagItems + " items)");
                check(living() == livingBefore, "the monsters killed before the death stay dead (" + living()
                        + " alive, " + livingBefore + " at the death)");
                experienceAfterRespawn = player.getExperience();
                check(killOrdinary(1) == 1, "the player can kill again after the respawn");
            });
            then(1, () -> check(player().getExperience() > experienceAfterRespawn, "and the kill gives experience ("
                    + experienceAfterRespawn + " -> " + player().getExperience() + ")"));
            done();
        }
    }

    // Kill until the character levels up: one more level, a passive point, more life, the
    // level-up sound (929a197), the save file written with the new level, and the same level
    // after a reload.
    static class LevelUp extends Session {
        private int level;
        private int points;
        private int maximumLife;
        private int soundsBefore;
        private long experience;

        @Override
        protected String name() {
            return "player_level_up";
        }

        @Override
        protected void script() {
            thenWhen(() -> inArea(STRAND, 20), 1, () -> {
                Player player = player();
                int levelBefore = player.getLevel();
                int pointsBefore = player.getPassives().getUnspentPoints();
                int lifeBefore = player.getMaximumLife();
                soundsBefore = game.getSoundEffects().getFiredCount("level_up");
                int kills = 0;
                while (player.getLevel() == levelBefore && killOrdinary(1) == 1) {
                    kills++;
                }
                if (player.getLevel() == levelBefore && hillock() != null) {
                    kill(hillock());
                    kills++;
                }
                level = player.getLevel();
                points = player.getPassives().getUnspentPoints();
                maximumLife = player.getMaximumLife();
                check(level == levelBefore + 1, "the kills (" + kills + ") take the character from level " + levelBefore
                        + " to " + level);
                check(points == pointsBefore + 1, "the level gives one passive point (" + pointsBefore + " -> " + points + ")");
                check(maximumLife > lifeBefore, "and more maximum life (" + lifeBefore + " -> " + maximumLife + ")");
            });
            then(2, () -> {
                check(game.getSoundEffects().getFiredCount("level_up") == soundsBefore + 1, "the level-up sound is fired once");
                java.nio.file.Path file = game.getCharacters().fileOf(player().getName());
                java.util.regex.Matcher saved = java.util.regex.Pattern.compile("\"level\": (\\d+)").matcher(read(file));
                check(saved.find() && saved.group(1).equals(String.valueOf(level)), "the save file is written with level "
                        + level);
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN, 30), 1, () -> experience = player().getExperience());
            exitAndPlayAgain();
            thenWhen(() -> inArea(TOWN, 10), 1, () -> {
                Player now = player();
                check(now.getLevel() == level && now.getExperience() == experience, "level " + level + " and its experience"
                        + " are kept by the reload");
                check(now.getPassives().getUnspentPoints() == points, "the passive point is kept (" + points + ")");
                check(now.getMaximumLife() == maximumLife, "maximum life is the same (" + now.getMaximumLife() + ")");
            });
            done();
        }
    }
}
