package scenarios;

import Exile.items.BaseData;
import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec048LocalModifiersAndQuality.LocalModsScript;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 050-equip-requirements:
// Items and gems need a character level and attributes, unmet parts show in red and an unmet item cannot be worn.
public final class Spec050EquipRequirements {
    private Spec050EquipRequirements() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("requirements_values", RequirementsValues::new);
        registry.register("requirements_pictures", RequirementsPictures::new);
        registry.register("requirements_frame_time", RequirementsFrameTime::new);
    }

    // AC1-AC8: the rule against the tables, canEquip, the inventory's refusal, gems switched off.
    static class RequirementsValues extends RequirementsScript {
        private Item strike5;
        private Item strikeClub;
        private Item strike1;
        private Item ruthless5;
        private Item ruthlessClub;
        private final double[] use = new double[2];
        private final java.util.List<Integer> blows = new java.util.ArrayList<>();
        private Item belt;

        @Override
        protected String name() {
            return "requirements_values";
        }

        @Override
        protected void script() {
            then(1, () -> {
                bases();
                canEquipChecks();
                gemRule();
            });
            inventoryPath();
            switchedOff();
            ruthless();
            levelling();
            // No picture is needed; one is shot for the capture tool (the level 11 skill bar).
            then(2, () -> FrameCapture.request("requirements_values"));
        }

        // AC1 and AC4: five bases against item_bases.txt and the spec's numbers.
        private void bases() {
            note("character at start: " + player.getCharacterClass().getDisplayName() + ", " + character()
                    + " (T:characters r0: Str 32, Dex 14, Int 14); attributes read from Stats (Stat.STRENGTH, "
                    + "DEXTERITY, INTELLIGENCE: class + passive tree + worn gear), level from Player.getLevel()");
            for (Object[] sample : SAMPLES) {
                ItemBase base = (ItemBase) sample[0];
                BaseData data = base.getData();
                Requirements read = Requirements.of(new Item(base));
                Requirements expected = new Requirements((int) sample[1], (int) sample[2], (int) sample[3], (int) sample[4]);
                note("AC1 " + data.name() + ": Requirements " + read + " (\"" + read.line() + "\"); table (item_bases.txt "
                        + data.sourceRows() + ": DropLevel " + data.dropLevel() + ", ReqStr " + data.reqStr() + ", ReqDex "
                        + data.reqDex() + ", ReqInt " + data.reqInt() + "); spec " + expected + ": equal = "
                        + (read.equals(expected) && read.equals(Requirements.ofBase(data))));
            }
            BaseData top = highestStrength();
            Requirements topRead = Requirements.ofBase(top);
            note("AC1 highest ReqStr of the " + BaseData.all().size() + " bases of item_bases.txt: " + top.name() + " ("
                    + top.id() + ", " + top.sourceRows() + "): Requirements " + topRead + " (\"" + topRead.line()
                    + "\"); table DropLevel " + top.dropLevel() + ", ReqStr " + top.reqStr() + ", ReqDex " + top.reqDex()
                    + ", ReqInt " + top.reqInt() + ": equal = " + (topRead.level() == top.dropLevel()
                    && topRead.str() == top.reqStr() && topRead.dex() == top.reqDex() && topRead.intelligence() == top.reqInt()));
            Item rare = LocalModsScript.build(ItemBase.DRIFTWOOD_CLUB, 20, "LocalIncreasedPhysicalDamagePercent1",
                    LocalModsScript.values(20));
            note("AC1 an item's quality, modifiers and rarity don't change it: a " + rare.getRarity() + " quality "
                    + rare.getQuality() + " Driftwood Club needs " + Requirements.of(rare) + ", same as the plain club = "
                    + Requirements.of(rare).equals(Requirements.of(new Item(ItemBase.DRIFTWOOD_CLUB))));
        }

        // AC2 and AC4: canEquip and unmet for a level 1 Marauder.
        private void canEquipChecks() {
            Equipment equipment = player.getEquipment();
            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            Item vest = new Item(ItemBase.PLATE_VEST);
            belt = new Item(ItemBase.CHAIN_BELT);
            player.setLevel(1);
            note("AC2 " + character() + ": canEquip(MAIN_HAND, Driftwood Club) = " + equipment.canEquip(EquipmentSlot.MAIN_HAND, club)
                    + " (expected true), canEquip(BODY_ARMOUR, Plate Vest) = " + equipment.canEquip(EquipmentSlot.BODY_ARMOUR, vest)
                    + " (expected true), canEquip(BELT, Chain Belt) = " + equipment.canEquip(EquipmentSlot.BELT, belt)
                    + " (expected false)");
            note("AC4 unmet at " + character() + ": Chain Belt unmet = " + Requirements.of(belt).unmet(player)
                    + " (expected [level]: " + Requirements.of(belt).unmet(player).equals(java.util.List.of(Requirements.Part.LEVEL))
                    + "), Driftwood Club unmet = " + Requirements.of(club).unmet(player) + " (expected []: "
                    + Requirements.of(club).unmet(player).isEmpty() + ")");
            boolean atOne = equipment.canEquip(EquipmentSlot.BELT, belt);
            player.setLevel(2);
            boolean atTwo = equipment.canEquip(EquipmentSlot.BELT, belt);
            note("AC2 equip result at level 1 = " + atOne + ", at level 2 = " + atTwo + " (expected false, true: "
                    + (!atOne && atTwo) + "); Chain Belt unmet at level 2 = " + Requirements.of(belt).unmet(player));
            player.setLevel(1);
            // The club with Strength 10 (hook), then 14 (its ReqStr).
            player.setAttributesForTesting(10, 14, 14);
            boolean weak = equipment.canEquip(EquipmentSlot.MAIN_HAND, club);
            java.util.List<Requirements.Part> clubUnmet = Requirements.of(club).unmet(player);
            BaseData top = highestStrength();
            java.util.List<Requirements.Part> topUnmet = Requirements.ofBase(top).unmet(player);
            java.util.List<Requirements.Part> topExpected = new java.util.ArrayList<>();
            if (top.dropLevel() > player.getLevel()) {
                topExpected.add(Requirements.Part.LEVEL);
            }
            topExpected.add(Requirements.Part.STR);
            player.setAttributesForTesting(14, 14, 14);
            boolean strongEnough = equipment.canEquip(EquipmentSlot.MAIN_HAND, club);
            note("AC2 Driftwood Club (14 Str) with the Strength hook at 10: canEquip = " + weak + ", unmet = " + clubUnmet
                    + "; with Strength 14: canEquip = " + strongEnough + " (expected false, true: " + (!weak && strongEnough) + ")");
            note("AC4 " + top.name() + " (" + Requirements.ofBase(top) + ") at level 1 with Strength 10: unmet = " + topUnmet
                    + " (expected " + topExpected + ": " + topUnmet.equals(topExpected) + "); a Marauder with Str 32 meets it = "
                    + (top.reqStr() <= 32));
            player.clearAttributesForTesting();
            note("AC2 hook cleared: " + character());
        }

        // AC5: the gem rule against T:grantedeffectsperlevel and the data file's guess.
        private void gemRule() {
            int[] tableLevels = {1, 2, 4, 7, 11};
            int[] guessed = {0, 3, 8, 16, 27};
            int[] shares = Requirements.gemShares(GemType.HEAVY_STRIKE);
            note("AC5 data file gem_requirements.txt: per_level " + Requirements.gemAttributePerLevel()
                    + " (guess, unverified: base = round(2.7 x (PlayerLevelReq - 1))); Heavy Strike shares Str/Dex/Int "
                    + shares[0] + "/" + shares[1] + "/" + shares[2] + " (T:skillgems r101: 100/0/0)");
            for (int level = 1; level <= 5; level++) {
                Requirements read = Requirements.ofGem(GemType.HEAVY_STRIKE, level);
                int i = level - 1;
                note("AC5 Heavy Strike gem level " + level + ": \"" + read.line() + "\"; level " + read.level() + " (table "
                        + tableLevels[i] + ", T:grantedeffectsperlevel r" + (13217 + level) + "), Str " + read.str()
                        + " (formula round(2.7 x " + (tableLevels[i] - 1) + ") = " + guessed[i] + ", file base "
                        + Requirements.gemAttributeBase(read.level()) + "), Dex " + read.dex() + ", Int " + read.intelligence()
                        + ": equal = " + (read.level() == tableLevels[i] && read.str() == guessed[i] && read.dex() == 0
                        && read.intelligence() == 0));
            }
            int[] momentum = Requirements.gemShares(GemType.MOMENTUM);
            note("AC5 Momentum Support: T:skillgems r341 (SupportGemOnslaught) gives Str/Dex/Int " + momentum[0] + "/"
                    + momentum[1] + "/" + momentum[2] + ", not the spec's 100 % Dexterity: the table's shares are used");
            for (int level = 1; level <= 5; level++) {
                Requirements read = Requirements.ofGem(GemType.MOMENTUM, level);
                int i = level - 1;
                int dexAt100 = (int) Math.round(100 / 100.0 * Requirements.gemAttributeBase(read.level()));
                note("AC5 Momentum gem level " + level + ": \"" + read.line() + "\"; level " + read.level() + " (table "
                        + tableLevels[i] + ", T:grantedeffectsperlevel r" + (51169 + level) + ": equal = "
                        + (read.level() == tableLevels[i]) + "), Str " + read.str() + " (40 % of " + guessed[i] + " = "
                        + Math.round(0.4 * guessed[i]) + "), Dex " + read.dex() + " (60 % of " + guessed[i] + " = "
                        + Math.round(0.6 * guessed[i]) + "); a 100 % Dexterity gem at this level would need Dex "
                        + dexAt100 + " (expected " + guessed[i] + ": " + (dexAt100 == guessed[i]) + ")");
            }
            int[] faster = Requirements.gemShares(GemType.FASTER_ATTACKS);
            note("AC5 a 100 % Dexterity support of the project: Faster Attacks (T:skillgems r33, Str/Dex/Int " + faster[0]
                    + "/" + faster[1] + "/" + faster[2] + "), gem level 1: \"" + Requirements.ofGem(GemType.FASTER_ATTACKS, 1)
                    .line() + "\" (gem_levels.txt has no rows for it: level 1 only)");
            note("AC5 Added Fire Damage gem level 1: \"" + Requirements.ofGem(GemType.ADDED_FIRE_DAMAGE, 1).line()
                    + "\" (T:grantedeffectsperlevel r4818 PlayerLevelReq 8); the testing kit's copy ignores it (test only) = "
                    + player.getEquipment().get(EquipmentSlot.MAIN_HAND).getSockets().get(1).getGem().areRequirementsIgnored());
        }

        // AC3: the Chain Belt through the real inventory clicks at level 1, then at level 2.
        private void inventoryPath() {
            then(1, () -> {
                player.setLevel(1);
                put(belt, 0, 0);
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            doubleClick(cell(0, 0));
            then(1, () -> note("AC3 double click on the Chain Belt at level 1: bestSlotFor = "
                    + player.getEquipment().bestSlotFor(belt) + " (expected null), belt slot = "
                    + slotText(EquipmentSlot.BELT) + ", belt back in the bag = " + (stackAt(0, 0) == belt) + ", cursor "
                    + heldText() + ", refusal message = " + panel.isShowingRefusal()));
            leftClick(cell(0, 0));
            leftClick(() -> panel.slotCentre(EquipmentSlot.BELT));
            then(1, () -> note("AC3 Chain Belt picked up and clicked onto the belt slot: item still held = "
                    + (panel.getHeld() == belt) + ", belt slot = " + slotText(EquipmentSlot.BELT) + ", refusal message = "
                    + panel.isShowingRefusal() + " (\"" + InventoryPanel.refusalText() + "\")"));
            leftClick(cell(0, 0));
            then(1, () -> {
                note("AC3 belt put back in the bag = " + (stackAt(0, 0) == belt) + ", cursor " + heldText());
                player.setLevel(2);
            });
            doubleClick(cell(0, 0));
            then(1, () -> {
                note("AC3 double click at level 2: belt slot = " + slotText(EquipmentSlot.BELT) + " (expected Chain Belt: "
                        + (player.getEquipment().get(EquipmentSlot.BELT) == belt) + "), cursor " + heldText());
                player.getEquipment().unequip(EquipmentSlot.BELT);
                panel.close();
            });
        }

        // AC6: a level 5 Heavy Strike in a worn club, switched off by the level, then by Strength.
        private void switchedOff() {
            then(1, () -> {
                strike5 = gemAt(GemType.HEAVY_STRIKE, 5);
                strikeClub = clubWith(strike5);
                wield(strikeClub);
                player.setLevel(5);
                note("AC6 Heavy Strike gem level 5 (\"" + Requirements.of(strike5).line() + "\") in the worn club at "
                        + character() + ": enabled = " + player.isGemEnabled(strike5) + " (expected false), unmet = "
                        + Requirements.of(strike5).unmet(player) + " (expected [level]); skill still on the bar = "
                        + (slotOf(strike5) >= 0) + " (slot " + slotOf(strike5) + ", key "
                        + player.getSkillBar().getKeyName(Math.max(0, slotOf(strike5))) + ")");
            });
            useSkill(() -> strike5, use);
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC6 using the skill at level 5: %s (mana spent %.1f, "
                            + "presses refused as gem disabled %.0f)", use[0] < 1 && use[1] > 0 ? "refused (gem disabled)"
                            : "USED", use[0], use[1])));
            then(1, () -> {
                player.setLevel(11);
                note("AC6 at " + character() + ": enabled = " + player.isGemEnabled(strike5) + " (expected true), unmet = "
                        + Requirements.of(strike5).unmet(player));
            });
            useSkill(() -> strike5, use);
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 using the skill at level 11: %s (mana spent %.1f, cost %d)",
                        use[0] > 1 && use[1] == 0 ? "works" : "REFUSED", use[0],
                        skillOf(strike5).computeStats(player).shownManaCost()));
                player.setAttributesForTesting(20, 14, 14);
                note("AC6 Strength hook 20 at " + character() + ": enabled = " + player.isGemEnabled(strike5)
                        + " (expected false), unmet = " + Requirements.of(strike5).unmet(player) + " (expected [str])");
                player.clearAttributesForTesting();
                Item loose = gemAt(GemType.HEAVY_STRIKE, 5);
                bag.add(loose);
                player.setLevel(5);
                note("AC6 a level 5 Heavy Strike in the bag at " + character() + ": enabled = " + player.isGemEnabled(loose)
                        + " (expected true), socketed = " + player.isSocketedInWornGear(loose) + "; unmet shown in its "
                        + "tooltip = " + ItemTooltip.unmetOf(loose, player));
                bag.remove(loose);
            });
        }

        // AC7: Ruthless Support switched off (gem level 5 needs player level 11) and on.
        private void ruthless() {
            then(1, () -> {
                strike1 = gemAt(GemType.HEAVY_STRIKE, 1);
                ruthless5 = gemAt(GemType.RUTHLESS, 5);
                ruthlessClub = clubWith(strike1, ruthless5);
                wield(ruthlessClub);
                player.setLevel(5);
                Skill skill = skillOf(strike1);
                SkillStats stats = skill.computeStats(player);
                note("AC7 Heavy Strike level 1 linked to Ruthless Support gem level 5 (\"" + Requirements.of(ruthless5).line()
                        + "\", T:skillgems r340, T:grantedeffectsperlevel r51134 PlayerLevelReq 11) at " + character()
                        + ": Ruthless enabled = " + player.isGemEnabled(ruthless5) + ", supports \"" + skill.describeSupports()
                        + "\", mana cost " + f1(stats.manaCost) + " shown " + stats.shownManaCost() + " (expected 7: "
                        + (stats.shownManaCost() == 7) + ")");
                blows.clear();
            });
            for (int swing = 1; swing <= 3; swing++) {
                int number = swing;
                useSkill(() -> strike1, use);
                then(1, () -> {
                    if (player.wasLastUseRuthless()) {
                        blows.add(number);
                    }
                    note(String.format(java.util.Locale.ROOT, "AC7 swing %d with Ruthless off: mana spent %.1f, ruthless "
                            + "blow = %b, counter %d", number, use[0], player.wasLastUseRuthless(), player.getRuthlessUses()));
                });
            }
            then(1, () -> {
                note("AC7 Ruthless off: ruthless blows = " + blows.size() + " (expected 0: " + blows.isEmpty() + ")");
                player.setLevel(11);
                SkillStats stats = skillOf(strike1).computeStats(player);
                note("AC7 at " + character() + ": Ruthless enabled = " + player.isGemEnabled(ruthless5) + ", supports \""
                        + skillOf(strike1).describeSupports() + "\", mana cost " + f1(stats.manaCost) + " shown "
                        + stats.shownManaCost() + " (7 x 1.2 = 8.4 shown 8: " + (stats.shownManaCost() == 8) + ")");
                blows.clear();
            });
            for (int swing = 1; swing <= 3; swing++) {
                int number = swing;
                useSkill(() -> strike1, use);
                then(1, () -> {
                    if (player.wasLastUseRuthless()) {
                        blows.add(number);
                    }
                    note(String.format(java.util.Locale.ROOT, "AC7 swing %d with Ruthless on: mana spent %.1f, ruthless "
                            + "blow = %b, counter %d", number, use[0], player.wasLastUseRuthless(), player.getRuthlessUses()));
                });
            }
            then(1, () -> note("AC7 Ruthless on: ruthless blows on swings " + blows + " (expected [3]: "
                    + blows.equals(java.util.List.of(3)) + ")"));
        }

        // AC8: a level up switches the AC6 gem on with nothing else done.
        private void levelling() {
            then(1, () -> {
                wield(strikeClub);
                player.setLevel(10);
                note("AC8 the level 5 Heavy Strike worn at " + character() + ": enabled = " + player.isGemEnabled(strike5)
                        + " (expected false)");
                player.gainLevel();
                note("AC8 after gainLevel(): " + character() + ", enabled = " + player.isGemEnabled(strike5)
                        + " (expected true), skill in the list = " + (skillOf(strike5) != null) + ", on the skill bar in slot "
                        + slotOf(strike5) + ", unmet = " + Requirements.of(strike5).unmet(player));
            });
        }

        private String slotText(EquipmentSlot slot) {
            Item item = player.getEquipment().get(slot);
            return item == null ? "empty" : item.getName();
        }

        private String heldText() {
            return panel.getHeld() == null ? "empty" : "holding " + panel.getHeld().getName();
        }
    }

    // AC9 and AC10: the tooltips with the red parts, the refusal over the belt slot, the
    // switched-off gem and its greyed skill, then the same gem on at level 11.
    static class RequirementsPictures extends RequirementsScript {
        private Item belt;
        private Item club;
        private Item strike5;

        @Override
        protected String name() {
            return "requirements_pictures";
        }

        @Override
        protected void script() {
            belt = new Item(ItemBase.CHAIN_BELT);
            club = new Item(ItemBase.DRIFTWOOD_CLUB);
            club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
            strike5 = gemAt(GemType.HEAVY_STRIKE, 5);
            then(1, () -> {
                player.setLevel(1);
                put(belt, 0, 0);
                put(club, 3, 0);
                panel.toggle();
                note("setup: The Twilight Strand = " + zone.getInstance().getArea().getName() + ", inventory open = "
                        + panel.isOpen() + ", " + player.getCharacterClass().getDisplayName() + " " + character());
            });
            then(2, () -> placeMouse(panel.cellCentre(0, 0)));
            then(3, () -> {
                FrameCapture.request("requirements_pictures_tooltip_belt");
                note("AC9 requirements_pictures_tooltip_belt: hovered " + panel.itemAt(game.getMouse().getX(),
                        game.getMouse().getY()).getName() + " at " + character() + "; unmet = " + ItemTooltip.unmetOf(belt, player)
                        + "; lines: " + redLines(belt));
            });
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("requirements_pictures_tooltip_ok");
                note("AC9 requirements_pictures_tooltip_ok: hovered " + panel.itemAt(game.getMouse().getX(),
                        game.getMouse().getY()).getName() + "; unmet = " + ItemTooltip.unmetOf(club, player) + "; lines: "
                        + redLines(club));
            });
            leftClick(cell(0, 0));
            leftClick(() -> panel.slotCentre(EquipmentSlot.BELT));
            then(3, () -> {
                FrameCapture.request("requirements_pictures_refusal");
                java.awt.Rectangle box = panel.getLastRefusalBox();
                note("AC9 requirements_pictures_refusal: held = " + (panel.getHeld() == null ? "nothing"
                        : panel.getHeld().getName()) + ", mouse over the belt slot = " + game.getMouse().getX() + ","
                        + game.getMouse().getY() + " (slot centre " + panel.slotCentre(EquipmentSlot.BELT).x + ","
                        + panel.slotCentre(EquipmentSlot.BELT).y + "), slot frame drawn as cannot place = "
                        + !player.getEquipment().canEquip(EquipmentSlot.BELT, belt) + ", belt slot empty = "
                        + (player.getEquipment().get(EquipmentSlot.BELT) == null) + ", refusal message = "
                        + panel.isShowingRefusal() + " \"" + InventoryPanel.refusalText() + "\""
                        + (box == null ? "" : " at x " + box.x + "-" + (box.x + box.width) + ", y " + box.y + "-"
                        + (box.y + box.height)));
            });
            leftClick(cell(0, 0));
            then(1, () -> {
                // The level 5 Heavy Strike put in the club (hook), the club worn.
                bag.remove(club);
                club.getSockets().get(0).setGem(strike5);
                wield(club);
                note("AC10 level 5 Heavy Strike socketed in the worn club at " + character() + ": enabled = "
                        + player.isGemEnabled(strike5) + ", skill bar slot " + slotOf(strike5));
            });
            then(2, () -> placeMouse(overSocketed(strike5, EquipmentSlot.MAIN_HAND)));
            then(3, () -> {
                FrameCapture.request("requirements_pictures_gem");
                note("AC10 requirements_pictures_gem: hovered " + panel.itemAt(game.getMouse().getX(), game.getMouse().getY())
                        .getName() + "; enabled = " + player.isGemEnabled(strike5) + ", unmet = "
                        + ItemTooltip.unmetOf(strike5, player) + "; lines: " + redLines(strike5) + "; skill bar slot "
                        + slotOf(strike5) + " drawn greyed = " + !player.isGemEnabled(strike5) + skillBarPlace());
            });
            then(1, () -> {
                panel.close();
                placeMouse(zone.getHud().skillSlotCentre(Math.max(0, slotOf(strike5))));
            });
            then(3, () -> {
                FrameCapture.request("requirements_pictures_skillbar");
                note("AC10 requirements_pictures_skillbar: inventory closed, mouse on skill slot " + slotOf(strike5) + " (key "
                        + player.getSkillBar().getKeyName(Math.max(0, slotOf(strike5))) + "): Heavy Strike icon greyed, its "
                        + "skill tooltip with \"" + Requirements.of(strike5).line() + "\", unmet " + Requirements.of(strike5)
                        .unmet(player) + " in red");
            });
            then(1, () -> {
                while (player.getLevel() < 11) {
                    player.gainLevel();
                }
                note("AC10 levels gained (Player.gainLevel): " + character() + ", enabled = " + player.isGemEnabled(strike5));
            });
            then(3, () -> {
                FrameCapture.request("requirements_pictures_skillbar_enabled");
                note("AC10 requirements_pictures_skillbar_enabled: the same slot at level 11, icon in colour, no red part");
                panel.toggle();
            });
            then(2, () -> placeMouse(overSocketed(strike5, EquipmentSlot.MAIN_HAND)));
            then(3, () -> {
                FrameCapture.request("requirements_pictures_gem_enabled");
                note("AC10 requirements_pictures_gem_enabled: " + character() + ", enabled = " + player.isGemEnabled(strike5)
                        + ", unmet = " + ItemTooltip.unmetOf(strike5, player) + "; lines: " + redLines(strike5));
            });
        }

        // Where the skill slot is: the HUD's bottom frame is drawn over the open inventory's
        // bottom strip, so the slot shows in the same picture.
        private String skillBarPlace() {
            java.awt.Point slot = zone.getHud().skillSlotCentre(Math.max(0, slotOf(strike5)));
            return "; skill slot centre " + slot.x + "," + slot.y + " (bottom right, the HUD frame drawn over the "
                    + "inventory's bottom strip)";
        }
    }

    // AC11: 5 000 requirement checks in one update, then 300 updates of hovering 40 bag items
    // with four socketed gems worn.
    static class RequirementsFrameTime extends RequirementsScript {
        private final java.util.List<java.awt.Point> spots = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "requirements_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            if (!spots.isEmpty()) {
                java.awt.Point spot = spots.get(updates % spots.size());
                game.getMouse().placeAt(spot.x, spot.y);
            }
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                // Four socketed gems: Heavy Strike (level 5, off at level 1) and Ruthless in the club,
                // Ground Slam and Chance to Bleed in a worn Plate Vest.
                Item club = clubWith(gemAt(GemType.HEAVY_STRIKE, 5), gemAt(GemType.RUTHLESS, 1));
                wield(club);
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
                vest.getSockets().get(0).setGem(gemAt(GemType.GROUND_SLAM, 3));
                vest.getSockets().get(1).setGem(gemAt(GemType.CHANCE_TO_BLEED, 1));
                player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                // 40 bag items: rows 0-2 rings, amulets and gems; row 3 two Chain Belts and two rings.
                ItemBase[] small = {ItemBase.IRON_RING, ItemBase.CORAL_AMULET, ItemBase.HEAVY_STRIKE_GEM};
                int placed = 0;
                for (int row = 0; row < 3; row++) {
                    for (int column = 0; column < 12; column++) {
                        ItemBase base = small[(row * 12 + column) % 3];
                        Item item = base.getGem() != null ? gemAt(base.getGem(), 1 + column % 5) : new Item(base);
                        placed += bag.place(item, column, row) ? 1 : 0;
                    }
                }
                placed += bag.place(new Item(ItemBase.CHAIN_BELT), 0, 3) ? 1 : 0;
                placed += bag.place(new Item(ItemBase.CHAIN_BELT), 2, 3) ? 1 : 0;
                placed += bag.place(new Item(ItemBase.IRON_RING), 4, 3) ? 1 : 0;
                placed += bag.place(new Item(ItemBase.IRON_RING), 5, 3) ? 1 : 0;
                for (Inventory.Placed item : bag.getItems()) {
                    spots.add(panel.cellCentre(item.column(), item.row()));
                }
                note("AC11 setup: " + placed + " items in the bag, " + player.socketedGems().size() + " socketed gems worn ("
                        + gemsOf(club) + "; " + gemsOf(vest) + "), " + character());

                // 5 000 checks inside this update: items and gems mixed, canEquip and the rule.
                java.util.List<Item> sample = new java.util.ArrayList<>();
                for (Inventory.Placed item : bag.getItems()) {
                    sample.add(item.item());
                }
                sample.addAll(player.socketedGems());
                Equipment equipment = player.getEquipment();
                long start = System.nanoTime();
                int met = 0;
                for (int i = 0; i < 5000; i++) {
                    Item item = sample.get(i % sample.size());
                    if (i % 2 == 0) {
                        met += Requirements.of(item).isMetBy(player) ? 1 : 0;
                    } else if (item.getKind() == Item.Kind.GEM) {
                        met += player.isGemEnabled(item) ? 1 : 0;
                    } else {
                        EquipmentSlot slot = equipment.bestSlotFor(item);
                        met += slot != null && equipment.canEquip(slot, item) ? 1 : 0;
                    }
                }
                double millis = (System.nanoTime() - start) / 1e6;
                note(String.format(java.util.Locale.ROOT, "AC11 5000 requirement checks (%d items and gems, rule / "
                                + "isGemEnabled / bestSlotFor + canEquip in turn) in one update: %.2f ms (under 50 = %b), "
                                + "%d met", sample.size(), millis, millis < 50, met));
                panel.toggle();
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("requirements_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC11 300 updates, inventory open, cursor on a new bag item each update", measured));
                note(frameLimits("AC11", measured));
            });
        }
    }
}
