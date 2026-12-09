package scenarios;

import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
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
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 066-skill-bar-tooltips:
// Skill bar tooltips show the skill's description and the numbers of the skill as supported.
public final class Spec066SkillBarTooltips {
    private Spec066SkillBarTooltips() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("skill_tooltip_heavy_strike", SkillTooltipHeavyStrike::new);
        registry.register("skill_tooltip_numbers", SkillTooltipNumbers::new);
        registry.register("skill_tooltip_frame_time", SkillTooltipFrameTime::new);
    }

    // Spec 066: the skill bar's tooltips. The Strand with the testing kit (a level 1 Marauder);
    // the kit's club is swapped for one holding only the gems wanted, so the bar has just them.
    abstract static class SkillTooltipScript extends RequirementsScript {
        // The skills of AC3 with the T:activeskills row of their gem (its T:grantedeffects
        // ActiveSkill: Shield Charge's ShieldCharge r216 -> shield_charge r16, Ground Slam's
        // GroundSlam r9887 -> ground_slam r6, Leap Slam's LeapSlam r113 -> leap_slam r24).
        protected static final Map<GemType, Integer> ROWS = new java.util.LinkedHashMap<>();

        static {
            ROWS.put(GemType.HEAVY_STRIKE, 189);
            ROWS.put(GemType.GROUND_SLAM, 6);
            ROWS.put(GemType.MOLTEN_STRIKE, 453);
            ROWS.put(GemType.VIGILANT_STRIKE, 618);
            ROWS.put(GemType.SHIELD_CRUSH, 1747);
            ROWS.put(GemType.SHIELD_CHARGE, 16);
            ROWS.put(GemType.LEAP_SLAM, 24);
            ROWS.put(GemType.STEELSKIN, 1491);
            ROWS.put(GemType.DECOY_TOTEM, 281);
            ROWS.put(GemType.VITALITY, 241);
            ROWS.put(GemType.ENDURING_CRY, 20);
            ROWS.put(GemType.INTIMIDATING_CRY, 1278);
            ROWS.put(GemType.FIREBALL, 84);
        }

        protected Item strike;
        protected Item ruthless;
        protected Item strikeClub;

        // Heavy Strike linked to Ruthless Support in a Driftwood Club, wielded; its skill in slot 1.
        protected void heavyWithRuthless() {
            strike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
            ruthless = ItemGenerator.gem(GemType.RUTHLESS);
            strikeClub = clubWith(strike, ruthless);
            wield(strikeClub);
            player.getSkillBar().assign(0, strike);
        }

        protected void mouseOnSlot(int slot) {
            placeMouse(zone.getHud().skillSlotCentre(slot));
        }

        protected static boolean inside(java.awt.Rectangle box) {
            return box != null && box.x >= 0 && box.y >= 0 && box.x + box.width <= Engine.Config.GAME_WIDTH
                    && box.y + box.height <= Engine.Config.GAME_HEIGHT;
        }

        // The tooltip box drawn last (the frame before this update) and whether it covers the slot's centre.
        protected String box(int slot) {
            java.awt.Rectangle box = ItemTooltip.getLastDrawn();
            if (box == null) {
                return "no box drawn";
            }
            java.awt.Point centre = zone.getHud().skillSlotCentre(slot);
            return String.format(java.util.Locale.ROOT, "box x %d-%d, y %d-%d (%dx%d), inside the 1920x1080 screen = %b, "
                            + "left of the mouse (%d) = %b, covers the slot's centre (%d, %d) = %b", box.x,
                    box.x + box.width, box.y, box.y + box.height, box.width, box.height, inside(box),
                    game.getMouse().getX(), box.x + box.width <= game.getMouse().getX(), centre.x, centre.y,
                    box.contains(centre));
        }

        // The damage line of a tooltip (null: none).
        protected static String damageLine(java.util.List<String> lines) {
            for (String line : lines) {
                if (line.startsWith("Damage: ")) {
                    return line;
                }
            }
            return null;
        }

        protected static String damageOf(SkillStats stats) {
            return String.format(java.util.Locale.ROOT, "Damage: %.0f-%.0f", stats.minPhysical + stats.minFire,
                    stats.maxPhysical + stats.maxFire);
        }

        protected static String lines(java.util.List<String> lines) {
            return "[\"" + String.join("\" | \"", lines) + "\"]";
        }
    }

    // AC1, AC2: Heavy Strike with Ruthless linked, the mouse on slot 1; then Ruthless taken out.
    static class SkillTooltipHeavyStrike extends SkillTooltipScript {
        @Override
        protected String name() {
            return "skill_tooltip_heavy_strike";
        }

        @Override
        protected void script() {
            then(2, () -> {
                heavyWithRuthless();
                note("setup: " + player.getCharacterClass().getDisplayName() + " level " + player.getLevel() + ", "
                        + strikeClub.getName() + " in the main hand: " + gemsOf(strikeClub) + " (linked); slot 1 holds "
                        + player.getSkillBar().skillIn(0, player.getSkills()).getType().getDisplayName());
            });
            then(1, () -> mouseOnSlot(0));
            then(10, () -> {
                FrameCapture.request("skill_tooltip_heavy_strike");
                Skill skill = skillOf(strike);
                SkillStats stats = skill.computeStats(player);
                java.util.List<String> text = ItemTooltip.skillTextOf(skill, player);
                note(String.format(java.util.Locale.ROOT, "AC2 with Ruthless: cost shown = %d (exact %.2f = %d x %d%%), "
                                + "attacks per second %.2f, damage range shown \"%s\" (computeStats \"%s\")",
                        stats.shownManaCost(), stats.manaCost, GemType.HEAVY_STRIKE.getManaCost(1),
                        GemType.RUTHLESS.getCostMultiplier(), stats.usesPerSecond, damageLine(text), damageOf(stats)));
                note("AC2 tooltip lines in order (" + text.size() + "): " + lines(text));
                java.util.List<String> description = GemType.HEAVY_STRIKE.descriptionLines();
                boolean order = text.size() == 9 + description.size() && text.get(0).equals("Heavy Strike")
                        && text.get(1).equals("Attack, Melee, Strike") && text.get(2).equals("Level: 1")
                        && text.get(3).startsWith("Requires") && text.get(4).equals("Cost: 8 Mana")
                        && text.get(5).matches("Attacks per Second: \\d+\\.\\d\\d") && text.get(6).matches("Damage: \\d+-\\d+")
                        && text.subList(7, 7 + description.size()).equals(description)
                        && text.get(7 + description.size()).equals("Supported by: Ruthless Support")
                        && text.get(8 + description.size()).equals("Ruthless Blow in 3 uses");
                note("AC1 order as the spec lists it (header, tags, level, requires, cost, attacks per second, damage, "
                        + "description " + description.size() + " line(s), then the blue lines) = " + order
                        + "; blue lines " + lines(ItemTooltip.skillBlueLinesOf(skill, player)));
            });
            then(1, () -> note("AC1 " + box(0)));
            then(1, () -> {
                // Ruthless out of the linked socket: Heavy Strike alone.
                strikeClub.getSockets().get(1).setGem(null);
                player.refreshSkills();
                player.getSkillBar().assign(0, strike);
            });
            then(10, () -> {
                FrameCapture.request("skill_tooltip_heavy_strike_alone");
                Skill skill = skillOf(strike);
                SkillStats stats = skill.computeStats(player);
                java.util.List<String> text = ItemTooltip.skillTextOf(skill, player);
                note(String.format(java.util.Locale.ROOT, "AC2 without Ruthless (taken out of the linked socket): cost "
                                + "shown = %d (exact %.2f), attacks per second %.2f, damage range shown \"%s\"; supports \"%s\"",
                        stats.shownManaCost(), stats.manaCost, stats.usesPerSecond, damageLine(text),
                        skill.describeSupports()));
                note("AC2 tooltip lines without Ruthless (" + text.size() + "): " + lines(text));
            });
        }
    }

    // AC3-AC6: every skill of the spec alone on the bar, its bar tooltip against its gem's tooltip
    // and the table; Heavy Strike unarmed and with the club; Shield Charge's tall box.
    static class SkillTooltipNumbers extends SkillTooltipScript {
        private java.util.List<Map<String, Object>> table;
        private Item current;
        private int allGood;

        @Override
        protected String name() {
            return "skill_tooltip_numbers";
        }

        // A club holding only this gem (a socket of its colour), wielded, a shield in the off hand.
        private void wieldAlone(Item gem) {
            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            club.setSockets(java.util.List.of(gem.getBase().getGem().getColour()), new boolean[]{false});
            club.getSockets().get(0).setGem(gem);
            wield(club);
            player.getSkillBar().assign(0, gem);
        }

        @Override
        protected void script() {
            then(1, () -> {
                table = GameTable.read("activeskills");
                player.getEquipment().unequip(EquipmentSlot.OFF_HAND);
                player.getEquipment().equip(EquipmentSlot.OFF_HAND, new Item(ItemBase.SPLINTERED_TOWER_SHIELD));
                note("setup: Splintered Tower Shield in the off hand (Shield Crush, Shield Charge); each gem made by "
                        + "ItemGenerator.gem at level 1, requirements switched off (Item.ignoreRequirements, the testing "
                        + "kit's override), alone in a Driftwood Club; table read: activeskills (" + table.size() + " rows)");
            });
            for (GemType type : ROWS.keySet()) {
                then(1, () -> {
                    current = ItemGenerator.gem(type);
                    current.ignoreRequirements();
                    wieldAlone(current);
                });
                then(2, () -> check(type));
            }
            then(1, () -> note("AC3/AC4 skills checked " + ROWS.size() + ", all true = " + (allGood == ROWS.size())));
            // AC5: Heavy Strike in a worn vest, first with nothing in the hands, then with the club.
            then(1, () -> {
                strike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED), new boolean[]{false});
                vest.getSockets().get(0).setGem(strike);
                player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                player.getSkillBar().assign(0, strike);
            });
            String[] shown = new String[2];
            then(2, () -> shown[0] = weaponDamage("unarmed (" + player.getWeaponClass() + ")"));
            then(1, () -> {
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, new Item(ItemBase.DRIFTWOOD_CLUB));
                player.refreshSkills();
                player.getSkillBar().assign(0, strike);
            });
            then(2, () -> {
                shown[1] = weaponDamage("Driftwood Club (" + player.getWeaponClass() + ")");
                note("AC5 unarmed \"" + shown[0] + "\" vs club \"" + shown[1] + "\": differ = "
                        + !java.util.Objects.equals(shown[0], shown[1]));
            });
            // AC6: Shield Charge on slot 1, the mouse on it.
            then(1, () -> {
                current = ItemGenerator.gem(GemType.SHIELD_CHARGE);
                current.ignoreRequirements();
                player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                wieldAlone(current);
                mouseOnSlot(0);
            });
            then(10, () -> {
                FrameCapture.request("skill_tooltip_tall");
                java.util.List<String> text = ItemTooltip.skillTextOf(skillOf(current), player);
                note("AC6 Shield Charge's bar tooltip, " + text.size() + " lines, description on "
                        + GemType.SHIELD_CHARGE.descriptionLines().size() + " lines: " + lines(text));
            });
            then(1, () -> note("AC6 " + box(0)));
        }

        // AC3 and AC4 for the skill now alone on slot 1.
        private void check(GemType type) {
            Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
            if (skill == null || skill.getGem() != current) {
                note("AC3 " + type.getDisplayName() + ": slot 1 doesn't hold its skill  <-- WRONG");
                return;
            }
            java.util.List<String> bar = ItemTooltip.skillWhiteLinesOf(skill, player);
            java.util.List<String> all = ItemTooltip.skillTextOf(skill, player);
            java.util.List<String> description = type.descriptionLines();
            int at = java.util.Collections.indexOfSubList(bar, description);
            boolean present = !description.isEmpty() && at >= 0;
            boolean last = present && at + description.size() == bar.size();
            boolean duplicate = present && java.util.Collections.lastIndexOfSubList(bar, description) != at;
            String tableText = String.valueOf(table.get(ROWS.get(type)).get("Description"));
            boolean matches = String.join(" ", description).equals(tableText);
            java.util.List<String> gemText = ItemTooltip.textOf(current, player);
            int gemAt = java.util.Collections.indexOfSubList(gemText, description);
            boolean gemDuplicate = gemAt >= 0 && java.util.Collections.lastIndexOfSubList(gemText, description) != gemAt;
            boolean same = present && gemAt >= 0 && gemText.subList(gemAt, gemAt + description.size()).equals(
                    bar.subList(at, at + description.size()));
            boolean damage = damageLine(bar) != null;
            boolean timeLine = bar.stream().anyMatch(line -> line.startsWith("Cast Time: ")
                    || line.startsWith("Attacks per Second: "));
            boolean costLine = bar.stream().anyMatch(line -> line.startsWith("Cost: ") || line.startsWith("Mana Reserved: "));
            boolean parts = all.get(0).equals(type.getDisplayName()) && bar.get(0).equals(type.tagLine())
                    && bar.contains("Level: 1") && bar.stream().anyMatch(line -> line.startsWith("Requires")) && costLine
                    && timeLine;
            note("AC3 " + type.getDisplayName() + " bar tooltip lines (" + all.size() + "): " + lines(all));
            note("AC3 " + type.getDisplayName() + ": description present = " + present + ", description lines = "
                    + description.size() + ", last of the white lines = " + last + ", duplicate description = " + duplicate
                    + ", matches table row = " + matches + " (T:activeskills r" + ROWS.get(type) + "); name, tags, level, "
                    + "requires, cost and time lines present = " + parts + ", damage line = " + damage);
            note("AC4 " + type.getDisplayName() + ": gem tooltip description == bar tooltip description = " + same
                    + " (gem tooltip shows it once = " + (gemAt >= 0 && !gemDuplicate) + ")");
            if (present && last && !duplicate && matches && same && !gemDuplicate && parts) {
                allGood++;
            }
        }

        // AC5: Heavy Strike's damage line now and computeStats', side by side.
        private String weaponDamage(String label) {
            Skill skill = skillOf(strike);
            String line = damageLine(ItemTooltip.skillWhiteLinesOf(skill, player));
            String computed = damageOf(skill.computeStats(player));
            note("AC5 Heavy Strike " + label + ": tooltip \"" + line + "\", Skill.computeStats \"" + computed
                    + "\", equal = " + computed.equals(line));
            return line;
        }
    }

    // AC7: 300 updates with the mouse resting on Heavy Strike's slot (its tooltip drawn every frame).
    static class SkillTooltipFrameTime extends SkillTooltipScript {
        private java.util.List<Double> frames;
        private int updates;
        private int drawn;

        @Override
        protected String name() {
            return "skill_tooltip_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
                drawn += ItemTooltip.getLastDrawn() != null ? 1 : 0;
            }
            updates++;
        }

        @Override
        protected void script() {
            then(1, this::heavyWithRuthless);
            then(1, () -> mouseOnSlot(0));
            then(10, () -> {
                FrameCapture.request("skill_tooltip_frame_time");
                note("setup: Heavy Strike linked to " + skillOf(strike).describeSupports() + " on slot 1, the mouse on it; "
                        + box(0));
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(SAMPLE + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC7 " + measured.size() + " updates, the mouse resting on skill slot 1", measured));
                note(frameLimits("AC7", measured));
                note("AC7 frames with the tooltip drawn: " + drawn + " of " + measured.size());
            });
        }
    }
}
