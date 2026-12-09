package scenarios;

import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec001MagicRareMonsters.TargetMonster;
import scenarios.Spec004CooldownClass.CooldownInGame;
import scenarios.SpecMisc.ZoneStart;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.pointAt;

// The capture scenarios of spec 007-monster-values-from-tables:
// Monster life, damage, experience and attack time come from the game tables by area level.
public final class Spec007MonsterValuesFromTables {
    private Spec007MonsterValuesFromTables() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("monster_values", Spec007MonsterValuesFromTables::monsterValuesThenOlder);
    }

    // Monster numbers from the game tables: Drowned built outside the zone's list (normal,
    // magic and rare at level 1, normal at level 5) are logged with the values the tables
    // give, 1000 hits are rolled, the level table is checked row by row against the
    // reference; then a normal Drowned is placed 250 px right of the player and hovered.
    static class MonsterValues implements CaptureScenario {
        // DefaultMonsterStats levels 1-13 as the reference (TODO.md rule R1) lists them:
        // level, Damage, MonsterLife, Experience, Evasion, Accuracy, Armour.
        private static final double[][] REFERENCE_LEVELS = {
                {1, 4.99, 22, 20, 67, 14, 16}, {2, 5.56, 26, 20, 86, 15, 23}, {3, 6.16, 31, 25, 104, 15, 30},
                {4, 6.81, 36, 38, 124, 16, 39}, {5, 7.5, 42, 51, 144, 17, 48}, {6, 8.23, 48, 67, 166, 18, 59},
                {7, 9.0, 55, 88, 188, 19, 71}, {8, 9.82, 62, 113, 211, 20, 84}, {9, 10.7, 70, 141, 234, 21, 99},
                {10, 11.62, 78, 173, 259, 23, 115}, {11, 12.6, 87, 211, 285, 24, 133},
                {12, 13.64, 97, 250, 311, 25, 152}, {13, 14.74, 107, 297, 339, 26, 174}};
        private Monster target;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                noteBuilt();
                noteHits();
                noteLevelTable();
                target = new Monster(player.getFeetX() + 250, player.getFeetY(), 1,
                        zone.getInstance().getArea().getLevel());
                target.setNoticeRange(0);
                zone.prepare(target);
                target.face(Engine.Facing.LEFT);
                zone.getInstance().addMonsterNow(target);
                pointAt(game, zone, target);
            } else if (updatesInZone == 40) {
                FrameCapture.request("monster_values");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "monster_values: area %s level %d; placed a normal Drowned %.0f px right of the player, "
                                + "hovered it = %b, its life %.0f / %.0f",
                        zone.getInstance().getArea().getName(), zone.getInstance().getArea().getLevel(),
                        target.getFeetX() - player.getFeetX(), hovered == target, target.getLife(),
                        target.getMaximumLife()));
            } else if (updatesInZone == 42) {
                // Taken away again, so the scenarios that follow in the same run start as usual.
                zone.getInstance().removeMonsterNow(target);
                game.stop();
            }
        }

        // AC1-AC3: each built monster next to the numbers the spec works out by hand.
        private void noteBuilt() {
            Monster normal = new Monster(0, 0, 1, 1);
            noteMonster("normal level 1", normal);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check normal level 1: life %.0f (expected 24 = round(22 x 1.08 = 23.76)) -> %b; "
                            + "hit %.3f to %.3f, rolled to a tenth %.1f to %.1f (expected 3.1 to 5.8 = 4.49 +/- 30%%) -> %b; "
                            + "attack time %.0f ms (expected 2400) -> %b; experience %.1f (expected 18 = 20 x 0.90) -> %b",
                    normal.getMaximumLife(), normal.getMaximumLife() == 24,
                    normal.getMinDamage(), normal.getMaxDamage(),
                    MonsterStats.roundHit(normal.getMinDamage()), MonsterStats.roundHit(normal.getMaxDamage()),
                    close(MonsterStats.roundHit(normal.getMinDamage()), 3.1)
                            && close(MonsterStats.roundHit(normal.getMaxDamage()), 5.8),
                    normal.getAttackRestUpdates() * 1000.0 / 60, normal.getAttackRestUpdates() == 144,
                    normal.getExperience(), close(normal.getExperience(), 18)));

            MonsterModifiers.RarityRules magicRules = MonsterModifiers.rules(Rarity.MAGIC);
            MonsterModifiers.RarityRules rareRules = MonsterModifiers.rules(Rarity.RARE);
            boolean sameFactors = close(1 + magicRules.lifeFinal() / 100, 2.48) && close(1 + rareRules.lifeFinal() / 100, 4.90)
                    && close(1 + magicRules.experience() / 100, 3.5) && close(1 + rareRules.experience() / 100, 8.5);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "rarity factors in the code (spec 001, monster_mods.txt): life magic x%.2f rare x%.2f, "
                            + "experience magic x%.2f rare x%.2f; equal to the spec's x2.48 / x4.90 / x3.5 / x8.5 = %b",
                    1 + magicRules.lifeFinal() / 100, 1 + rareRules.lifeFinal() / 100,
                    1 + magicRules.experience() / 100, 1 + rareRules.experience() / 100, sameFactors));
            noteRarity(Rarity.MAGIC, 59, 63);
            noteRarity(Rarity.RARE, 116, 153);

            Monster level5 = new Monster(0, 0, 1, 5);
            noteMonster("normal level 5", level5);
            MonsterStats stats5 = MonsterStats.of("Drowned", 5, Rarity.NORMAL);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check normal level 5: life %.0f (expected 45 = round(42 x 1.08 = 45.36)) -> %b; "
                            + "hit mean %.2f (expected 6.75 = 7.5 x 0.90) -> %b; experience %.0f (expected 46 = round(51 x 0.90 = 45.9)) -> %b",
                    level5.getMaximumLife(), level5.getMaximumLife() == 45,
                    stats5.baseHit(), close(stats5.baseHit(), 6.75),
                    level5.getExperience(), close(level5.getExperience(), 46)));
        }

        // A magic or rare Drowned at level 1: the tables' value before any modifier, and the
        // built monster (whose modifiers may add life on top).
        private void noteRarity(Rarity rarity, double expectedLife, double expectedExperience) {
            MonsterStats stats = MonsterStats.of("Drowned", 1, rarity);
            Monster monster = new Monster(0, 0, 3, 1);
            MonsterModifiers.give(monster, rarity, new java.util.Random(3));
            String name = rarity.name().toLowerCase() + " level 1";
            noteMonster(name, monster);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check %s: life before any modifier %.0f (= round(23.76 x %.2f = %.2f), expected %.0f) -> %b; "
                            + "experience %.1f (expected %.0f) -> %b; this one's modifiers %s give it %.0f life",
                    name, stats.maximumLife(), stats.lifeFactor(), stats.baseLife() * stats.lifeFactor(), expectedLife,
                    stats.maximumLife() == expectedLife, monster.getExperience(), expectedExperience,
                    close(monster.getExperience(), expectedExperience), monster.getModifierNames(),
                    monster.getMaximumLife()));

            // The rarity's damage factor is applied once: 1000 rolled physical hits stay in the
            // table range times that factor (applied twice they would go past its top).
            MonsterModifiers.RarityRules rules = MonsterModifiers.rules(rarity);
            double factor = (1 + rules.damageFinal() / 100) * (1 - rules.attackSpeed() / 100);
            double low = MonsterStats.roundHit(stats.minHit() * factor);
            double high = MonsterStats.roundHit(stats.maxHit() * factor);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            for (int i = 0; i < 1000; i++) {
                double hit = monster.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check %s hits: table range %.3f to %.3f x damage factor %.3f once "
                            + "(+%.0f%% final x (1 - %.0f%%) for its faster attacks), kept to a tenth = %.1f to %.1f; "
                            + "1000 rolled hits %.1f to %.1f, inside it -> %b; factor used by the monster x%.3f -> %b",
                    name, stats.minHit(), stats.maxHit(), factor, rules.damageFinal(), rules.attackSpeed(), low, high,
                    lowest, highest, lowest >= low - 1e-9 && highest <= high + 1e-9,
                    monster.getDamageMultiplier(), close(monster.getDamageMultiplier(), factor)));
        }

        private void noteMonster(String name, Monster monster) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s Drowned: level %d, maximum life %.0f (base %.2f), hit range %.2f to %.2f from the table, "
                            + "x%.3f rarity damage once = %.2f to %.2f per hit, attack time %d updates = %.0f ms, "
                            + "experience %.0f",
                    name, monster.getLevel(), monster.getMaximumLife(), monster.getBaseLife(),
                    monster.getMinDamage(), monster.getMaxDamage(), monster.getDamageMultiplier(),
                    monster.getMinDamage() * monster.getDamageMultiplier(),
                    monster.getMaxDamage() * monster.getDamageMultiplier(),
                    monster.getAttackRestUpdates(), monster.getAttackRestUpdates() * 1000.0 / 60,
                    monster.getExperience()));
        }

        // AC4: 1000 hits of a normal level 1 Drowned.
        private void noteHits() {
            Monster monster = new Monster(0, 0, 11, 1);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double total = 0;
            int count = 1000;
            for (int i = 0; i < count; i++) {
                double hit = monster.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
                total += hit;
            }
            double mean = total / count;
            // Each hit is kept to a tenth (MonsterStats.roundHit), so the literal bounds hold:
            // 3.144 rolls as 3.1 at the lowest, 5.838 as 5.8 at the highest.
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "1000 hits of a normal level 1 Drowned (each kept to a tenth; exact table range 3.144 to 5.838): "
                            + "lowest %.3f (>= 3.1: %b), highest %.3f (<= 5.8: %b), mean %.3f (within 0.1 of 4.49: %b)",
                    lowest, lowest >= 3.1 - 1e-9, highest, highest <= 5.8 + 1e-9,
                    mean, Math.abs(mean - 4.49) <= 0.1));
        }

        // AC5: every row of the level table next to the reference's numbers.
        private void noteLevelTable() {
            boolean all = MonsterStats.levels().size() == REFERENCE_LEVELS.length;
            for (double[] row : REFERENCE_LEVELS) {
                MonsterStats.Level level = MonsterStats.level((int) row[0]);
                boolean same = close(level.damage(), row[1]) && close(level.life(), row[2])
                        && close(level.experience(), row[3]) && close(level.evasion(), row[4])
                        && close(level.accuracy(), row[5]) && close(level.armour(), row[6]);
                all &= same;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "level table %d: Damage %.2f, MonsterLife %.0f, Experience %.0f, Evasion %.0f, Accuracy %.0f, "
                                + "Armour %.0f; equal to table = %b",
                        level.level(), level.damage(), level.life(), level.experience(), level.evasion(),
                        level.accuracy(), level.armour(), same));
            }
            FrameCapture.note("level table: " + MonsterStats.levels().size() + " rows (levels "
                    + MonsterStats.levels().keySet() + "), all equal to table = " + all);
        }
    }

    // monster_values, then the older scenarios whose numbers it changes, in the same run, so
    // the notes show they still pass with the table values: target_normal / magic / rare,
    // then safe_changes with its own followers (zone_start, monster_packs, cooldown_in_game).
    static CaptureScenario monsterValuesThenOlder() {
        return new Sequence(java.util.List.of("monster_values", "target_normal", "target_magic", "target_rare",
                "safe_changes", "zone_start", "monster_packs", "cooldown_in_game"),
                java.util.List.of(MonsterValues::new, () -> new TargetMonster(Rarity.NORMAL),
                        () -> new TargetMonster(Rarity.MAGIC), () -> new TargetMonster(Rarity.RARE),
                        SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new));
    }
}
