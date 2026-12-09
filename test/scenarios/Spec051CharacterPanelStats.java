package scenarios;

import Exile.ui.CharacterPanel;
import Exile.actors.CharacterSheet;
import Exile.combat.Defences;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.MonsterStats;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 051-character-panel-stats:
// The character panel shows offence and defence tabs with the full stat lists.
public final class Spec051CharacterPanelStats {
    private Spec051CharacterPanelStats() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("charpanel_values", CharPanelValues::new);
        registry.register("charpanel_pictures", CharPanelPictures::new);
        registry.register("charpanel_frame_time", CharPanelFrameTime::new);
    }

    // Spec 051: the character panel's Offence and Defence tabs. The Strand with the testing kit;
    // the spec's level 5 Marauder: a Driftwood Club holding Heavy Strike alone (no Added Fire
    // Damage, so the numbers are the club's), a Plate Vest whose armour roll is set to 27 (test
    // hook Item.setArmour), resistances added by Player.addResistanceForTesting.
    abstract static class CharPanelScript extends RequirementsScript {
        protected CharacterPanel sheet;
        protected Item strikeClub;
        protected Item vest;

        // The spec's character, the panel on the area's level (The Twilight Strand: 1).
        protected void build() {
            sheet = zone.getCharacterPanel();
            sheet.setAreaLevel(zone.getInstance().getArea().getLevel());
            strikeClub = clubWith(ItemGenerator.gem(GemType.HEAVY_STRIKE));
            vest = new Item(ItemBase.PLATE_VEST);
            vest.setArmour(27);
            player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
            player.clearResistancesForTesting();
            player.setLevel(5);
            wield(strikeClub);
        }

        protected void wearVest() {
            player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
            player.refreshSkills();
        }

        protected void takeOffVest() {
            player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
            player.refreshSkills();
        }

        protected void unarm() {
            player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
            player.refreshSkills();
        }

        protected void addResistances() {
            player.addResistanceForTesting(Stat.FIRE_RESISTANCE, 30);
            player.addResistanceForTesting(Stat.COLD_RESISTANCE, 45);
            player.addResistanceForTesting(Stat.LIGHTNING_RESISTANCE, -20);
            player.addResistanceForTesting(Stat.CHAOS_RESISTANCE, 80);
        }

        // The lines of a tab by their table Id.
        protected Map<String, CharacterPanel.ShownLine> lines(String tab) {
            Map<String, CharacterPanel.ShownLine> lines = new java.util.LinkedHashMap<>();
            for (CharacterPanel.ShownLine line : sheet.shownLines(tab)) {
                lines.put(line.id(), line);
            }
            return lines;
        }

        protected String shown(String tab, String id) {
            return lines(tab).get(id).text();
        }

        // Every line of a tab: "label: text".
        protected String texts(String tab) {
            StringBuilder text = new StringBuilder();
            for (CharacterPanel.ShownLine line : sheet.shownLines(tab)) {
                text.append(text.length() == 0 ? "" : " | ").append(line.label()).append(": ").append(line.text());
            }
            return text.toString();
        }

        protected static String check(String shown, String expected) {
            return "shown = \"" + shown + "\", expected \"" + expected + "\", equal = " + shown.equals(expected);
        }

        protected static String one(double value) {
            return String.format(java.util.Locale.ROOT, "%.1f", value);
        }

        protected static String two(double value) {
            return String.format(java.util.Locale.ROOT, "%.2f", value);
        }

        protected static String percent(double share) {
            return Math.round(100 * share) + "%";
        }

        protected String gear() {
            Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            Item body = player.getEquipment().get(EquipmentSlot.BODY_ARMOUR);
            return character() + ", main hand " + (weapon == null ? "none (bare hands)" : weapon.getName()) + ", body "
                    + (body == null ? "none" : body.getName() + " (armour " + body.getArmour() + ")");
        }
    }

    // AC1-AC9: the panel's lines next to the Stats / Player values they come from.
    static class CharPanelValues extends CharPanelScript {
        private Map<String, CharacterPanel.ShownLine> before;
        private String accuracyBefore;
        private double feetX;
        private double feetY;
        private int panelLeft;
        private int panelTop;

        @Override
        protected String name() {
            return "charpanel_values";
        }

        @Override
        protected void script() {
            then(1, () -> {
                build();
                sheet.toggle();
                note("setup: " + zone.getInstance().getArea().getName() + " (area level " + sheet.getAreaLevel()
                        + "), " + player.getCharacterClass().getDisplayName() + " " + gear() + ", main skill "
                        + (CharacterSheet.mainSkill(player) == null ? "basic attack" : CharacterSheet.mainSkill(player)
                        .getType()) + ", panel open = " + sheet.isOpen() + " on " + sheet.getSelectedTab());
                tables();
                offence();
                damage();
                hitChance();
                defence();
                evasion();
                resistances();
            });
            live();
            clicks();
        }

        // AC1: the data file's tabs and lines against the game's tables.
        private void tables() {
            java.util.List<Map<String, Object>> tabTable = GameTable.read("characterpaneltabs");
            java.util.List<Map<String, Object>> statTable = GameTable.read("characterpanelstats");
            java.util.List<CharacterSheet.Tab> tabs = CharacterSheet.tabs();
            for (int i = 0; i < tabs.size(); i++) {
                CharacterSheet.Tab tab = tabs.get(i);
                Map<String, Object> row = tabTable.get(i);
                note("AC1 tab " + i + ": file " + tab.id() + " \"" + tab.text() + "\" " + tab.tableRow()
                        + "; characterpaneltabs r" + i + " Id " + row.get("Id") + ", Text \"" + row.get("Text")
                        + "\"; equal = " + (tab.id().equals(row.get("Id")) && tab.text().equals(row.get("Text"))
                        && tab.tableRow().equals("r" + i)));
            }
            for (CharacterSheet.Tab tab : tabs) {
                java.util.List<CharacterPanel.ShownLine> shownLines = sheet.shownLines(tab.id());
                java.util.List<CharacterSheet.Row> rows = CharacterSheet.rows(tab.id());
                note("AC1 " + tab.id() + ": " + rows.size() + " lines (expected " + (tab.id().equals("Offence") ? 8 : 10)
                        + ")");
                for (int i = 0; i < rows.size(); i++) {
                    CharacterSheet.Row row = rows.get(i);
                    Map<String, Object> table = statTable.get(Integer.parseInt(row.tableRow().substring(1)));
                    Object mode = table.get("CharacterPanelDescriptionModesKey") instanceof Map<?, ?> key ? key.get("Id") : null;
                    Object tableTab = table.get("CharacterPanelTabsKey") instanceof Map<?, ?> key ? key.get("Id") : null;
                    String label = shownLines.get(i).label();
                    note("AC1   " + (i + 1) + ". " + row.id() + " " + row.tableRow() + ": shown label \"" + label
                            + "\", characterpanelstats " + row.tableRow() + " Id " + table.get("Id") + ", Text \""
                            + table.get("Text") + "\", mode " + mode + " (file " + row.mode() + "), table tab " + tableTab
                            + ", format " + row.format() + "; equal = " + (row.id().equals(table.get("Id"))
                            && label.equals(table.get("Text")) && row.mode().equals(mode)));
                }
            }
        }

        // AC2: every Offence line next to its source.
        private void offence() {
            Stats stats = player.getStats();
            Skill skill = CharacterSheet.mainSkill(player);
            SkillStats attack = CharacterSheet.mainAttack(player);
            int gemLevel = skill.getGem().getGemLevel();
            double change = skill.getType().getAttackSpeedChange(gemLevel);
            double plain = player.getAttacksPerSecond();
            double aps = plain * (1 + change / 100) * stats.get(Stat.ATTACK_SPEED) / 100;
            note("AC2 " + player.getCharacterClass().getDisplayName() + " " + character() + " (class Str "
                    + player.getCharacterClass().getStrength() + " / Dex " + player.getCharacterClass().getDexterity()
                    + " / Int " + player.getCharacterClass().getIntelligence() + "), weapon " + strikeClub.getName() + " "
                    + player.getAttackMinDamage() + "-" + player.getAttackMaxDamage() + " at " + player.getAttackTimeMillis()
                    + " ms, critical " + two(strikeClub.getCriticalChance()) + "%, main skill " + skill.getType() + " level "
                    + gemLevel + " (attack speed change " + change + "%, damage effectiveness "
                    + skill.getType().getEffectiveness(gemLevel) + "%)");
            Map<String, CharacterPanel.ShownLine> offence = lines("Offence");
            note("AC2 Attacks per Second: plain attack 1000 / " + player.getAttackTimeMillis() + " = " + two(plain)
                    + "; x (1 + " + change + " / 100) x attack speed stat " + stats.get(Stat.ATTACK_SPEED) + " / 100 = "
                    + aps + "; " + check(offence.get("APS").text(), two(aps)));
            double chance = CharacterSheet.criticalChance(player);
            note("AC2 Main Hand Critical Strike Chance: weapon " + strikeClub.getCriticalChance() + " x increased multiplier "
                    + stats.multiplier(Stat.CRITICAL_STRIKE_CHANCE) + " = " + chance + "; "
                    + check(offence.get("MH_CritChance").text(), two(chance) + "%"));
            note("AC2 Main Hand Critical Strike Multiplier: Stat.CRITICAL_STRIKE_MULTIPLIER "
                    + stats.get(Stat.CRITICAL_STRIKE_MULTIPLIER) + "; " + check(offence.get("MH_CritMulti").text(),
                    "+" + Math.round(stats.get(Stat.CRITICAL_STRIKE_MULTIPLIER)) + "%"));
            double multiplier = skill.getType().getEffectiveness(gemLevel) / 100
                    * stats.multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            note("AC2 Main Hand Physical Damage: getAttackMinDamage()-getAttackMaxDamage() " + player.getAttackMinDamage()
                    + "-" + player.getAttackMaxDamage() + " (exact " + player.getExactAttackMinDamage() + "-"
                    + player.getExactAttackMaxDamage() + ") x skill multiplier " + multiplier + " (effectiveness x "
                    + "physical and melee physical, Str " + stats.getInt(Stat.STRENGTH) + " gives "
                    + (int) Math.floor(stats.get(Stat.STRENGTH) / 5) + "% increased) = " + attack.minPhysical + "-"
                    + attack.maxPhysical + "; " + check(offence.get("MH_PhysicalDamage").text(),
                    Math.round(player.getExactAttackMinDamage() * multiplier) + "-"
                            + Math.round(player.getExactAttackMaxDamage() * multiplier)));
            note("AC2 Main Hand Accuracy Rating: Stat.ACCURACY " + stats.get(Stat.ACCURACY) + " (Dex "
                    + stats.getInt(Stat.DEXTERITY) + " x 2 + level " + player.getLevel() + " x 2); "
                    + check(offence.get("MH_Accuracy").text(), String.valueOf(stats.getInt(Stat.ACCURACY))));
            note("AC2 Main Hand Chance to Hit (area level " + sheet.getAreaLevel() + "): "
                    + check(offence.get("MH_HitChance").text(), percent(Defences.chanceToHit(stats.get(Stat.ACCURACY),
                    MonsterStats.level(sheet.getAreaLevel()).evasion()))));
        }

        // AC3: the arithmetic of Damage per Use and Damage per Second, with the club and bare-handed.
        private void damage() {
            note("AC3 with the club: " + arithmetic());
            unarm();
            note("AC3 bare hands (" + gear() + ", main skill " + (CharacterSheet.mainSkill(player) == null ? "basic attack"
                    : CharacterSheet.mainSkill(player).getType()) + ", " + player.getAttackMinDamage() + "-"
                    + player.getAttackMaxDamage() + " at " + player.getAttackTimeMillis() + " ms): " + arithmetic());
            String unarmed = shown("Offence", "DPS");
            wield(strikeClub);
            String club = shown("Offence", "DPS");
            note("AC3 DPS with the club " + club + ", bare hands " + unarmed + ": bare hands lower = "
                    + (Double.parseDouble(unarmed) < Double.parseDouble(club)));
        }

        private String arithmetic() {
            SkillStats attack = CharacterSheet.mainAttack(player);
            double average = (attack.minPhysical + attack.maxPhysical + attack.minFire + attack.maxFire) / 2;
            double chance = CharacterSheet.criticalChance(player);
            double multiplier = CharacterSheet.criticalMultiplier(player);
            double factor = 1 + chance / 100 * (multiplier / 100 - 1);
            double perUse = average * factor;
            double dps = perUse * attack.usesPerSecond;
            Map<String, CharacterPanel.ShownLine> offence = lines("Offence");
            return String.format(java.util.Locale.ROOT, "Damage per Use = average hit %.4f x (1 + %.2f%% x (%.0f%% - 1)) "
                            + "= %.4f x %.4f = %.4f; %s | Damage per Second = %.4f x attacks per second %.4f = %.4f; %s",
                    average, chance, multiplier, average, factor, perUse, check(offence.get("DamagePerUse").text(), one(perUse)),
                    perUse, attack.usesPerSecond, dps, check(offence.get("DPS").text(), one(dps)));
        }

        // AC4: the chance to hit a level 1 and a level 5 monster.
        private void hitChance() {
            double accuracy = player.getStats().get(Stat.ACCURACY);
            int[] shown = new int[2];
            int[] levels = {1, 5};
            for (int i = 0; i < 2; i++) {
                sheet.setAreaLevel(levels[i]);
                double evasion = MonsterStats.level(levels[i]).evasion();
                double chance = Defences.chanceToHit(accuracy, evasion);
                String text = shown("Offence", "MH_HitChance");
                shown[i] = Integer.parseInt(text.replace("%", ""));
                note("AC4 level " + levels[i] + " monster (defaultmonsterstats evasion " + evasion + "): accuracy " + accuracy
                        + ", chanceToHit " + chance + "; " + check(text, Math.round(100 * chance) + "%") + ", in 5-100 = "
                        + (shown[i] >= 5 && shown[i] <= 100));
            }
            sheet.setAreaLevel(1);
            note("AC4 level 5 value " + shown[1] + "% lower than or equal to level 1 value " + shown[0] + "% = "
                    + (shown[1] <= shown[0]));
        }

        // AC5: armour and its estimated reduction, plain and with the Plate Vest.
        private void defence() {
            for (int step = 0; step < 2; step++) {
                if (step == 1) {
                    wearVest();
                }
                Map<String, CharacterPanel.ShownLine> defence = lines("Defence");
                double armour = player.getArmour();
                double hit = CharacterSheet.estimateHit(1);
                note("AC5 " + (step == 0 ? "plain" : "Plate Vest worn (rolled armour " + vest.getArmour() + ")")
                        + ": Armour " + check(defence.get("Armour").text(), String.valueOf((int) Math.floor(armour)))
                        + " (Player.getArmour() " + armour + ")");
                double reduction = armour <= 0 ? 0 : Math.min(0.9, armour / (armour + 5 * hit));
                note(String.format(java.util.Locale.ROOT, "AC5   Estimated Physical Damage reduction: level 1 hit %.4f "
                                + "(defaultmonsterstats Damage %.2f x Drowned %.0f%%), %.0f / (%.0f + 5 x %.4f) = %.4f; %s",
                        hit, MonsterStats.level(1).damage(), MonsterStats.of("Drowned", 1, Rarity.NORMAL).kind().damagePercent(),
                        armour, armour, hit, reduction, check(defence.get("ArmourEstimateReduction").text(),
                                percent(reduction))));
                note("AC5   Life " + check(defence.get("Life").text(), String.valueOf(player.getMaximumLife()))
                        + ", Mana " + check(defence.get("Mana").text(), String.valueOf(player.getMaximumMana()))
                        + " (the maximum alone, as the game shows it)");
            }
            note("AC5 Plate Vest movement speed: Stat.MOVEMENT_SPEED " + player.getStats().get(Stat.MOVEMENT_SPEED)
                    + "; a Defence line for it = " + lines("Defence").containsKey("MovementSpeed"));
        }

        // AC6: evasion and the estimated chance to evade a level 1 and a level 5 monster.
        private void evasion() {
            double evasion = player.getEvasion();
            note("AC6 Evasion Rating: Player.getEvasion() " + evasion + "; "
                    + check(shown("Defence", "Evasion"), String.valueOf((int) Math.floor(evasion))));
            for (int level : new int[]{1, 5}) {
                sheet.setAreaLevel(level);
                double accuracy = MonsterStats.level(level).accuracy();
                double evade = 1 - Defences.chanceToHit(accuracy, evasion);
                String text = shown("Defence", "EvadeChance");
                note("AC6 Estimated chance to Evade Attacks, level " + level + " monster (accuracy " + accuracy + "): 1 - "
                        + "chanceToHit(" + accuracy + ", " + evasion + ") = " + evade + "; " + check(text, percent(evade))
                        + ", not above 95 = " + (Integer.parseInt(text.replace("%", "")) <= 95));
            }
            sheet.setAreaLevel(1);
        }

        // AC7: the four resistances at the start and with the hook's modifiers.
        private void resistances() {
            note("AC7 at the start: " + resistanceLines());
            addResistances();
            note("AC7 after +30% fire, +45% cold, -20% lightning, +80% chaos: " + resistanceLines());
        }

        private String resistanceLines() {
            Stats stats = player.getStats();
            Stat[][] pairs = {{Stat.FIRE_RESISTANCE, Stat.MAXIMUM_FIRE_RESISTANCE},
                    {Stat.COLD_RESISTANCE, Stat.MAXIMUM_COLD_RESISTANCE},
                    {Stat.LIGHTNING_RESISTANCE, Stat.MAXIMUM_LIGHTNING_RESISTANCE},
                    {Stat.CHAOS_RESISTANCE, Stat.MAXIMUM_CHAOS_RESISTANCE}};
            String[] ids = {"FireResist", "ColdResist", "LightningResist", "ChaosResist"};
            StringBuilder text = new StringBuilder();
            Map<String, CharacterPanel.ShownLine> defence = lines("Defence");
            for (int i = 0; i < 4; i++) {
                int kept = stats.getInt(pairs[i][0]);
                int max = stats.getInt(pairs[i][1]);
                String expected = kept > max ? max + "% (" + kept + "%)" : kept + "%";
                CharacterPanel.ShownLine line = defence.get(ids[i]);
                text.append(i == 0 ? "" : " | ").append(line.label()).append(": Stats keeps ").append(kept)
                        .append(" (uncapped), maximum ").append(max).append(" (Stat.").append(pairs[i][1]).append("), ")
                        .append(check(line.text(), expected)).append(", red = ")
                        .append(line.shade() == CharacterSheet.Shade.NEGATIVE).append(", blue = ")
                        .append(line.shade() == CharacterSheet.Shade.ABOVE_MAXIMUM);
            }
            return text.toString();
        }

        // AC8: the drawn lines follow a level, the club and the vest on the next frame.
        private void live() {
            then(1, () -> {
                player.clearResistancesForTesting();
                takeOffVest();
                unarm();
                player.setLevel(4);
                sheet.selectTab("Defence");
                note("AC8 start: " + gear());
            });
            then(2, () -> {
                before = drawn();
                accuracyBefore = shown("Offence", "MH_Accuracy");
                player.gainLevel();
            });
            then(2, () -> {
                liveStep("level gained (now " + player.getLevel() + ")", java.util.List.of("Life", "Mana", "Evasion"));
                sheet.selectTab("Offence");
            });
            then(2, () -> {
                before = drawn();
                // The level's accuracy is on the Offence tab, drawn now.
                String accuracy = before.get("MH_Accuracy").text();
                note("AC8 level gained: Main Hand Accuracy Rating \"" + accuracyBefore + "\" -> drawn \"" + accuracy
                        + "\", Stat.ACCURACY " + player.getStats().getInt(Stat.ACCURACY) + ": changed = "
                        + !accuracy.equals(accuracyBefore) + ", equal = "
                        + accuracy.equals(String.valueOf(player.getStats().getInt(Stat.ACCURACY))));
                wield(strikeClub);
            });
            then(2, () -> {
                liveStep("club equipped", java.util.List.of("MH_PhysicalDamage", "DPS", "APS"));
                sheet.selectTab("Defence");
            });
            then(2, () -> {
                before = drawn();
                wearVest();
            });
            then(2, () -> liveStep("Plate Vest put on", java.util.List.of("Armour", "ArmourEstimateReduction")));
            // One picture of the end state (the capture needs at least one): the Defence tab
            // with the club and the vest, as the AC8 lines above logged it.
            then(1, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request("charpanel_values");
                note("charpanel_values.png: tab " + sheet.getSelectedTab() + ", " + gear() + "; lines: "
                        + texts(sheet.getSelectedTab()));
            });
        }

        // The lines of the shown tab as the last frame drew them.
        private Map<String, CharacterPanel.ShownLine> drawn() {
            java.util.List<String> texts = sheet.drawnTexts();
            Map<String, CharacterPanel.ShownLine> lines = new java.util.LinkedHashMap<>();
            java.util.List<CharacterPanel.ShownLine> now = sheet.shownLines(sheet.getSelectedTab());
            for (int i = 0; i < now.size(); i++) {
                lines.put(now.get(i).id(), new CharacterPanel.ShownLine(now.get(i).id(), now.get(i).label(), texts.get(i),
                        now.get(i).shade()));
            }
            return lines;
        }

        private void liveStep(String step, java.util.List<String> ids) {
            Map<String, CharacterPanel.ShownLine> after = drawn();
            Map<String, CharacterPanel.ShownLine> fresh = lines(sheet.getSelectedTab());
            for (String id : ids) {
                String old = before.get(id).text();
                String now = after.get(id).text();
                note("AC8 " + step + ": " + after.get(id).label() + " drawn \"" + old + "\" -> \"" + now + "\", from Stats now \""
                        + fresh.get(id).text() + "\": changed = " + !old.equals(now) + ", equal = "
                        + now.equals(fresh.get(id).text()) + " (" + gear() + ")");
            }
        }

        // AC9: tab clicks, the title bar drag and the close button.
        private void clicks() {
            then(1, () -> {
                sheet.selectTab("Defence");
                feetX = player.getFeetX();
                feetY = player.getFeetY();
            });
            leftClick(() -> sheet.tabCentre("Offence"));
            then(1, () -> note("AC9 click on the Offence tab at " + sheet.tabCentre("Offence").x + ","
                    + sheet.tabCentre("Offence").y + ": selected = " + sheet.getSelectedTab()));
            leftClick(() -> sheet.tabCentre("Defence"));
            then(20, () -> note("AC9 click on the Defence tab at " + sheet.tabCentre("Defence").x + ","
                    + sheet.tabCentre("Defence").y + ": selected = " + sheet.getSelectedTab() + "; player at "
                    + Math.round(player.getFeetX()) + "," + Math.round(player.getFeetY()) + " (before " + Math.round(feetX)
                    + "," + Math.round(feetY) + "): moved = " + (player.getFeetX() != feetX || player.getFeetY() != feetY)));
            then(1, () -> {
                panelLeft = sheet.getLeft();
                panelTop = sheet.getTop();
                java.awt.Point grab = sheet.titleBarPoint();
                game.getMouse().placeAt(grab.x, grab.y);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                java.awt.Point grab = sheet.titleBarPoint();
                game.getMouse().placeAt(grab.x + 120, grab.y + 60);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(CLICK_GAP, () -> note("AC9 title bar drag by +120,+60: panel " + panelLeft + "," + panelTop + " -> "
                    + sheet.getLeft() + "," + sheet.getTop() + ": dragged = " + (sheet.getLeft() != panelLeft
                    || sheet.getTop() != panelTop) + "; the tabs follow: Offence tab centre " + sheet.tabCentre("Offence").x
                    + "," + sheet.tabCentre("Offence").y));
            leftClick(() -> sheet.closeButtonCentre());
            then(1, () -> note("AC9 click on the close button: open = " + sheet.isOpen() + "; player moved = "
                    + (player.getFeetX() != feetX || player.getFeetY() != feetY)));
        }
    }

    // AC10-AC11: the panel on Offence, on Defence with the Plate Vest, and with the resistances
    // next to the open inventory.
    static class CharPanelPictures extends CharPanelScript {
        @Override
        protected String name() {
            return "charpanel_pictures";
        }

        @Override
        protected void script() {
            then(1, () -> {
                build();
                sheet.selectTab("Offence");
                sheet.toggle();
                placeMouse(MOUSE_AWAY);
                note("setup: " + zone.getInstance().getArea().getName() + ", " + player.getCharacterClass().getDisplayName()
                        + " " + gear() + ", main skill " + CharacterSheet.mainSkill(player).getType() + " on skill bar slot "
                        + slotOf(CharacterSheet.mainSkill(player).getGem()));
            });
            then(3, () -> shot("charpanel_pictures_offence", "Offence"));
            then(1, this::wearVest);
            leftClick(() -> sheet.tabCentre("Defence"));
            then(1, () -> placeMouse(MOUSE_AWAY));
            then(3, () -> shot("charpanel_pictures_defence", "Defence"));
            then(1, () -> {
                addResistances();
                panel.toggle();
                placeMouse(new java.awt.Point(900, 700));
            });
            then(3, () -> {
                shot("charpanel_pictures_resist", "Defence");
                java.awt.Rectangle inventory = new java.awt.Rectangle(panel.getLeft(), panel.getTop(), panel.getWidth(),
                        panel.getHeight());
                note("AC11 inventory open = " + panel.isOpen() + " at x " + inventory.x + "-" + (inventory.x
                        + inventory.width) + "; character panel x " + sheet.getLeft() + "-" + (sheet.getLeft()
                        + sheet.getWidth()) + "; overlap = " + inventory.intersects(sheet.bounds()));
            });
        }

        private void shot(String name, String tab) {
            FrameCapture.request(name);
            java.awt.Rectangle box = sheet.bounds();
            java.awt.Rectangle last = sheet.lineBox(sheet.shownLines(tab).size() - 1);
            note(name + ": tab " + sheet.getSelectedTab() + " lit, " + sheet.shownLines(tab).size() + " lines: " + texts(tab));
            note(name + ": panel x " + box.x + "-" + (box.x + box.width) + ", y " + box.y + "-" + (box.y + box.height)
                    + " inside 1920x1080 = " + new java.awt.Rectangle(0, 0, 1920, 1080).contains(box) + "; lines "
                    + sheet.lineBox(0).y + "-" + (last.y + last.height) + ", " + sheet.lineBox(0).height
                    + " px each, text 28 px; last line inside the panel = " + box.contains(last));
        }
    }

    // AC12: 300 updates with the panel open, the tab switched every 30 and the stats changed
    // every 10 (vest on, vest off, a level gained in turn).
    static class CharPanelFrameTime extends CharPanelScript {
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "charpanel_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            if (updates % 30 == 0) {
                sheet.selectTab(sheet.getSelectedTab().equals("Offence") ? "Defence" : "Offence");
            }
            if (updates % 10 == 0) {
                switch (updates / 10 % 3) {
                    case 0 -> wearVest();
                    case 1 -> takeOffVest();
                    default -> player.gainLevel();
                }
            }
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                build();
                sheet.toggle();
                placeMouse(sheet.tabCentre("Offence"));
                note("AC12 setup: " + gear() + ", panel open = " + sheet.isOpen());
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("charpanel_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC12 300 updates, panel open, tab switched every 30, stats every 10", measured));
                note(frameLimits("AC12", measured));
                note("AC12 end: " + gear() + ", tab " + sheet.getSelectedTab() + ": " + texts(sheet.getSelectedTab()));
            });
        }
    }
}
