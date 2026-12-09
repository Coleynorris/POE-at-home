package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec003KeyBindingScreen.KeyBindRebind;
import scenarios.Spec004CooldownClass.CooldownInGame;
import scenarios.SpecMisc.ZoneStart;

// The capture scenarios of spec 008-player-base-values:
// Player base life, mana, attributes and unarmed damage come from the game tables.
public final class Spec008PlayerBaseValues {
    private Spec008PlayerBaseValues() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("player_base_values", Spec008PlayerBaseValues::playerBaseValuesThenOlder);
    }

    // player_base_values, then the older scenarios where the player fights or its numbers
    // show, in the same run, so the notes show they still work (AC7).
    static CaptureScenario playerBaseValuesThenOlder() {
        return new Sequence(java.util.List.of("player_base_values", "safe_changes", "zone_start", "monster_packs",
                "cooldown_in_game", "keybind_rebind"),
                java.util.List.of(PlayerBaseValues::new, SafeChanges::new, ZoneStart::new, MonsterPacks::new,
                        CooldownInGame::new, KeyBindRebind::new));
    }

    // Every class's starting numbers as the code builds them, next to the Characters table
    // (T:characters rows 0-6, typed here from lookup.py so the check does not read the same
    // file the code reads); the Marauder's bare hands and Driftwood Club; then the character
    // panel of the game's new Marauder.
    static class PlayerBaseValues implements CaptureScenario {
        // Name, life, mana, Str, Dex, Int, min, max damage, attack time (ms), reach.
        private static final Object[][] TABLE = {
                {"Marauder", 38, 34, 32, 14, 14, 2, 8, 833, 8},
                {"Witch", 38, 34, 14, 14, 32, 2, 5, 833, 8},
                {"Scion", 38, 34, 20, 20, 20, 2, 6, 833, 8},
                {"Ranger", 38, 34, 14, 32, 14, 2, 5, 833, 8},
                {"Duelist", 38, 34, 23, 23, 14, 2, 6, 833, 8},
                {"Shadow", 38, 34, 14, 23, 23, 2, 5, 833, 8},
                {"Templar", 38, 34, 23, 14, 23, 2, 6, 833, 8}};
        private boolean allPassed = true;
        private int exceptions;

        private void step(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            switch (updatesInZone) {
                case 30 -> {
                    noteClasses();
                    noteMarauder();
                    FrameCapture.note("mana regeneration: " + game.getPlayer().getStats().get(Stat.MANA_REGENERATION_PERCENT)
                            + " % of maximum mana per second (kept: the wiki's 1.8 is not in the dumped tables,"
                            + " the base lives in the character's .ot file, which could not be read)");
                    game.getMouse().placeAt(1000, 650);
                }
                case 31 -> pad.press(KeyEvent.VK_C);
                case 32 -> pad.release(KeyEvent.VK_C);
                case 36 -> {
                    FrameCapture.request("player_base_values");
                    Player player = game.getPlayer();
                    Stats stats = player.getStats();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: character panel open = %b; %s level %d shows Strength %d, Dexterity %d,"
                                    + " Intelligence %d, life %.0f / %d, mana %.0f / %d",
                            zone.isCharacterOpen(), player.getCharacterClass().getDisplayName(), player.getLevel(),
                            stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE),
                            Math.ceil(player.getLife()), player.getMaximumLife(), Math.ceil(player.getMana()),
                            player.getMaximumMana()));
                    // The panel shows the level 1 totals, as the real game does (Marauder: 66 life,
                    // 47 mana); the class base inside them is the table's level 0 row.
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: maximum life %d = class base %.0f (table 38) + level 1 %.0f + Strength %d / 2"
                                    + " (the per-level and attribute parts are B02's, unchanged)",
                            player.getMaximumLife(), stats.flatFrom(Stat.MAXIMUM_LIFE, "base"),
                            stats.flatFrom(Stat.MAXIMUM_LIFE, "level"), stats.getInt(Stat.STRENGTH)));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: maximum mana %d = class base %.0f (table 34) + level 1 %.0f + Intelligence %d / 2"
                                    + " (the per-level and attribute parts are B02's, unchanged)",
                            player.getMaximumMana(), stats.flatFrom(Stat.MAXIMUM_MANA, "base"),
                            stats.flatFrom(Stat.MAXIMUM_MANA, "level"), stats.getInt(Stat.INTELLIGENCE)));
                }
                case 37 -> pad.press(KeyEvent.VK_C);
                case 38 -> pad.release(KeyEvent.VK_C);
                case 40 -> {
                    FrameCapture.note("player_base_values: character panel closed again = " + !zone.isCharacterOpen());
                    FrameCapture.note("player_base_values: exceptions = " + exceptions + " (caught around the"
                            + " scenario code run inside each update; one thrown anywhere else in the game's update"
                            + " would have ended the run before this update)");
                    FrameCapture.note("player_base_values: all checks passed = " + (allPassed && exceptions == 0));
                    game.stop();
                }
                default -> { }
            }
        }

        // The scenario's own code, with any exception counted and logged instead of ending the run.
        @Override
        public void update(ExileGame game, int updatesInZone) {
            try {
                step(game, updatesInZone);
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note("player_base_values: update " + updatesInZone + " threw " + e + "  <-- WRONG");
                if (updatesInZone >= 40) {
                    game.stop();
                }
            }
        }

        // AC1 and AC4: one line per class, the code's numbers next to the table's.
        private void noteClasses() {
            for (Object[] row : TABLE) {
                CharacterClass characterClass = classNamed((String) row[0]);
                Player player = new Player(characterClass, 0, 0);
                Stats stats = player.getStats();
                Object[] code = {characterClass.getDisplayName(),
                        (int) stats.flatFrom(Stat.MAXIMUM_LIFE, "base"), (int) stats.flatFrom(Stat.MAXIMUM_MANA, "base"),
                        stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE),
                        player.getAttackMinDamage(), player.getAttackMaxDamage(), player.getAttackTimeMillis(),
                        characterClass.getReach()};
                boolean equal = java.util.Arrays.equals(code, row);
                allPassed &= equal;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "class %-8s code: life %s mana %s str %s dex %s int %s unarmed %s-%s attack %s ms reach %s"
                                + " | table: life %s mana %s str %s dex %s int %s damage %s-%s speed %s ms reach %s"
                                + " | equal = %b%s",
                        code[0], code[1], code[2], code[3], code[4], code[5], code[6], code[7], code[8], code[9],
                        row[1], row[2], row[3], row[4], row[5], row[6], row[7], row[8], row[9],
                        equal, equal ? "" : "  <-- WRONG"));
            }
        }

        // AC2, AC3 and the 1 000 rolls: a Marauder with bare hands, then with a Driftwood Club.
        private void noteMarauder() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            boolean unarmed = marauder.getAttackMinDamage() == 2 && marauder.getAttackMaxDamage() == 8
                    && marauder.getAttackTimeMillis() == 833;
            allPassed &= unarmed;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder unarmed: damage %d-%d, attack time %d ms (%.2f attacks per second); expected 2-8, 833 ms -> %b",
                    marauder.getAttackMinDamage(), marauder.getAttackMaxDamage(), marauder.getAttackTimeMillis(),
                    marauder.getAttacksPerSecond(), unarmed));
            SkillStats strike = new ActiveSkill(ItemGenerator.gem(GemType.HEAVY_STRIKE)).computeStats(marauder);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder unarmed Heavy Strike (ActiveSkill, so the skill path reads the same row): %.2f-%.2f physical,"
                            + " %.3f uses per second (gem effectiveness and attack speed change, Strength's melee bonus)",
                    strike.minPhysical, strike.maxPhysical, strike.usesPerSecond));

            java.util.Random random = new java.util.Random(8);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double lowestHit = Double.MAX_VALUE;
            double highestHit = 0;
            for (int i = 0; i < 1000; i++) {
                double roll = marauder.rollBaseAttackDamage(random);
                lowest = Math.min(lowest, roll);
                highest = Math.max(highest, roll);
                double hit = roll * marauder.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
                lowestHit = Math.min(lowestHit, hit);
                highestHit = Math.max(highestHit, hit);
            }
            boolean inRange = lowest >= 2 && highest <= 8;
            allPassed &= inRange;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder 1000 unarmed rolls: lowest %.3f, highest %.3f (>= 2 and <= 8 -> %b); with Strength 32's"
                            + " 6%% increased melee physical damage the hits run %.3f to %.3f",
                    lowest, highest, inRange, lowestHit, highestHit));

            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            marauder.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
            ItemBase base = club.getBase();
            boolean armed = marauder.getAttackMinDamage() == 6 && marauder.getAttackMaxDamage() == 8
                    && marauder.getAttackTimeMillis() == 690 && base.getCriticalChance() == 5 && base.getReach() == 11;
            allPassed &= armed;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder with a Driftwood Club: damage %d-%d, attack time %d ms (%.3f attacks per second),"
                            + " critical %.2f %%, reach %d; expected 6-8, 690 ms, 5 %%, 11 (WeaponTypes row 173) -> %b",
                    marauder.getAttackMinDamage(), marauder.getAttackMaxDamage(), marauder.getAttackTimeMillis(),
                    marauder.getAttacksPerSecond(), base.getCriticalChance(), base.getReach(), armed));
        }

        private static CharacterClass classNamed(String name) {
            for (CharacterClass characterClass : CharacterClass.values()) {
                if (characterClass.getDisplayName().equals(name)) {
                    return characterClass;
                }
            }
            throw new IllegalArgumentException("No class " + name);
        }
    }
}
