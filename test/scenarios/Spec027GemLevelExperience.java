package scenarios;

import Exile.combat.ActiveSkill;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Exile.items.SocketColour;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 027-gem-level-experience:
// Skill gems gain experience from kills and level up with a button at the right of the screen.
public final class Spec027GemLevelExperience {
    private Spec027GemLevelExperience() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("gem_xp_numbers", GemXpNumbers::new);
        registry.register("gem_levelup_button", GemLevelupButton::new);
        registry.register("gem_levelup_tooltip", GemLevelupTooltip::new);
        registry.register("gem_xp_frame_time", GemXpFrameTime::new);
    }

    // AC1-AC3: the experience table read by the game, the 10% share for a socketed gem (none
    // for one in the bag), and Heavy Strike's numbers at levels 1 and 2.
    static class GemXpNumbers extends GemScript {
        private Item loose;

        @Override
        protected String name() {
            return "gem_xp_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                java.util.List<Long> table = GemLevels.experienceTable("GemProgression1");
                java.util.List<Long> expected = java.util.List.of(70L, 378L, 1932L, 8599L, 34646L);
                java.util.List<Long> read = table.subList(1, Math.min(6, table.size()));
                note("AC1 GemProgression1 totals read from resources/gem_levels.txt: " + table + "; levels 2-6 = " + read
                        + ", expected " + expected + " (T:itemexperienceperlevel r1-r5): equal = " + read.equals(expected)
                        + "; Heavy Strike's experience type = " + GemLevels.experienceType(GemType.HEAVY_STRIKE)
                        + " (T:skillgems r101)");
                loose = ItemGenerator.gem(GemType.HEAVY_STRIKE);
                bag.add(loose);
                note("AC2 before: socketed " + gem(heavyStrike) + " (club socket 0); in the bag " + gem(loose)
                        + "; player level " + player.getLevel() + ", experience " + player.getExperience());
                player.gainExperience(700);
                note(String.format(java.util.Locale.ROOT, "AC2 after the player earns 700 (Player.gainExperience, the "
                                + "kill path): player level %d (level 2 at %d), experience %d; socketed Heavy Strike: level %d, "
                                + "experience %.1f (10%% = 70.0: %b); Heavy Strike in the bag: level %d, experience %.1f "
                                + "(0: %b); Added Fire Damage (club socket 1, linked): %s",
                        player.getLevel(), Experience.forLevel(2), player.getExperience(), heavyStrike.getGemLevel(),
                        heavyStrike.getGemExperience(), heavyStrike.getGemExperience() == 70.0, loose.getGemLevel(),
                        loose.getGemExperience(), loose.getGemExperience() == 0, gem(addedFire)));

                GemType strike = GemType.HEAVY_STRIKE;
                double[] average = new double[3];
                for (int level = 1; level <= 2; level++) {
                    heavyStrike.setGemLevelAndExperience(level, 70);
                    average[level] = new ActiveSkill(heavyStrike).computeStats(player).averageDamage();
                    GemLevels.Row row = GemLevels.row(strike, level);
                    SkillStats stats = new ActiveSkill(heavyStrike).computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "AC3 Heavy Strike level %d: mana cost %d (row %d), attack "
                                    + "speed change %.0f%% (row %.0f), DamageEffectiveness in the table %d, effectiveness used "
                                    + "%.1f%% (100 + %.1f), computed SkillStats: %.2f-%.2f physical, average %.3f, %.3f uses/s, "
                                    + "shown cost %d; player level needed %d",
                            level, strike.getManaCost(level), row.manaCost(), strike.getAttackSpeedChange(level),
                            row.attackSpeedChange(), Math.round((row.effectiveness() - 100) * 100), strike.getEffectiveness(level),
                            row.effectiveness() - 100, stats.minPhysical, stats.maxPhysical, stats.averageDamage(),
                            stats.usesPerSecond, stats.shownManaCost(), strike.getPlayerLevelFor(level)));
                }
                double ratio = average[2] / average[1];
                note(String.format(java.util.Locale.ROOT, "AC3 damage ratio level 2 / level 1 = %.4f; effectiveness ratio "
                                + "234.1 / 224.3 = %.4f, within 1%% = %b. (The spec's 134.1 / 124.3 = %.4f reads the table's "
                                + "value as the whole effectiveness; the game's value is above the base: Ground Slam's 3230 is "
                                + "its 132.3%%, and the game already deals 224.3%% at level 1, see the summary)",
                        ratio, 234.1 / 224.3, Math.abs(ratio / (234.1 / 224.3) - 1) < 0.01, 134.1 / 124.3));
                note("AC3 player level needed: gem level 2 = " + strike.getPlayerLevelFor(2) + ", gem level 3 = "
                        + strike.getPlayerLevelFor(3) + " (T:grantedeffectsperlevel r13219, r13220)");
                heavyStrike.setGemLevelAndExperience(1, 70);
                for (GemType type : java.util.List.of(GemType.GROUND_SLAM, GemType.FIREBALL, GemType.RUTHLESS,
                        GemType.ADDED_FIRE_DAMAGE, GemType.FASTER_ATTACKS, GemType.MULTIPLE_PROJECTILES,
                        GemType.INCREASED_AREA_OF_EFFECT)) {
                    StringBuilder levels = new StringBuilder();
                    for (int level = 1; level <= GemLevels.lastLevel(type); level++) {
                        levels.append(String.format(java.util.Locale.ROOT, " L%d: needs player %d, %s;", level,
                                type.getPlayerLevelFor(level), type.isSupport() ? "value " + (int) type.getValue(level)
                                        : type.getTags().contains(SkillTag.SPELL) ? "cost " + type.getManaCost(level) + ", "
                                        + type.getMinDamage(level) + "-" + type.getMaxDamage(level) + " fire"
                                        : "cost " + type.getManaCost(level) + ", " + type.getEffectiveness(level) + "%"));
                    }
                    note(type.getDisplayName() + ": experience type " + GemLevels.experienceType(type) + ", last level "
                            + GemLevels.lastLevel(type) + (GemLevels.lastLevel(type) == 1 ? " (no rows copied: stays at level 1)"
                            : ";" + levels));
                }
            });
            // The capture tool wants a picture: the screen with Heavy Strike's entry (level 1, 70).
            then(3, () -> FrameCapture.request("gem_xp_numbers"));
        }
    }

    // AC4, AC5, AC9: no entry, then the experience of AC2 makes Heavy Strike's entry show; the
    // hover, the click (the gem goes to level 2, the player stays), and the entry gone.
    static class GemLevelupButton extends GemScript {
        private String before;

        @Override
        protected String name() {
            return "gem_levelup_button";
        }

        @Override
        protected void script() {
            then(5, () -> {
                FrameCapture.request("gem_levelup_none");
                note("AC4 gem_levelup_none: " + entries() + "; " + gem(heavyStrike) + "; passive points to spend "
                        + player.getPassives().getUnspentPoints() + "; inventory open = " + panel.isOpen());
            });
            then(10, () -> player.gainExperience(700));
            then(1, () -> {
                FrameCapture.request("gem_levelup_button");
                note("AC4 gem_levelup_button (10 updates after the player earned 700): player level " + player.getLevel()
                        + "; " + gem(heavyStrike) + ", can level up = " + heavyStrike.canGemLevelUp(player.getLevel())
                        + "; " + entries() + "; mouse at " + MOUSE_AWAY.x + "," + MOUSE_AWAY.y + " (not on the entry); "
                        + "passive points to spend " + player.getPassives().getUnspentPoints()
                        + " (the level-up gives one: its button shows by the flasks as before)");
            });
            then(3, () -> placeMouse(firstButton()));
            then(1, () -> {
                FrameCapture.request("gem_levelup_hover");
                note("gem_levelup_hover: mouse on the button at " + firstButton().x + "," + firstButton().y);
                before = place();
            });
            then(1, () -> {
                game.getMouse().setLeftPressed(true);
            });
            then(20, () -> game.getMouse().setLeftPressed(false));
            then(10, () -> {
                placeMouse(MOUSE_AWAY);
            });
            then(3, () -> {
                String after = place();
                note("AC5 level before = 1, after the click = " + heavyStrike.getGemLevel() + "; experience "
                        + String.format(java.util.Locale.ROOT, "%.1f", heavyStrike.getGemExperience()) + " (unchanged 70.0 = "
                        + (heavyStrike.getGemExperience() == 70.0) + "); entries afterwards: " + entries()
                        + "; player position before " + before + ", after " + after + ", equal = " + before.equals(after)
                        + "; Heavy Strike's skill now: cost " + player.getSkills().get(0).computeStats(player).shownManaCost()
                        + ", average hit " + String.format(java.util.Locale.ROOT, "%.2f",
                        player.getSkills().get(0).computeStats(player).averageDamage()));
                FrameCapture.request("gem_levelup_after");
            });
        }
    }

    // AC6, AC7: the tooltip of Heavy Strike at level 2 in the inventory, then with 378
    // experience and the player at level 2 (locked: level 3 needs player level 4); then a gem
    // at the end of its table, and experience past a level's total kept.
    static class GemLevelupTooltip extends GemScript {
        @Override
        protected String name() {
            return "gem_levelup_tooltip";
        }

        @Override
        protected void script() {
            then(2, () -> player.gainExperience(700));
            click(this::firstButton);
            then(5, () -> note("before the inventory: " + gem(heavyStrike) + ", player level " + player.getLevel()));
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> placeMouse(overSocketed(heavyStrike, EquipmentSlot.MAIN_HAND)));
            then(3, () -> {
                FrameCapture.request("gem_levelup_tooltip");
                note("AC6 gem_levelup_tooltip: inventory open (I) = " + panel.isOpen() + ", mouse on the socketed gem: "
                        + "hovered = " + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == heavyStrike) + "; "
                        + gem(heavyStrike) + "; lines \"Level: " + heavyStrike.getGemLevel() + "\", \"Experience: "
                        + (long) Math.floor(heavyStrike.getGemExperience()) + " / " + heavyStrike.nextGemLevelExperience()
                        + "\"; red line shown = " + redLine(heavyStrike) + "; player level " + player.getLevel());
            });
            // The next step, so the picture above is drawn before the gem changes.
            then(3, () -> heavyStrike.setGemLevelAndExperience(2, 378));
            then(3, () -> {
                FrameCapture.request("gem_levelup_locked");
                note("AC6 gem_levelup_locked: " + gem(heavyStrike) + ", player level " + player.getLevel() + "; next level "
                        + (heavyStrike.getGemLevel() + 1) + " needs " + heavyStrike.nextGemLevelExperience()
                        + " experience and player level " + heavyStrike.nextGemLevelPlayerLevel() + "; can level up = "
                        + heavyStrike.canGemLevelUp(player.getLevel()) + "; " + entries() + "; red line shown = "
                        + redLine(heavyStrike) + " (\"Requires Level " + heavyStrike.nextGemLevelPlayerLevel() + "\")");
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                // A gem at the end of its table (level 6) gains nothing and shows no entry.
                heavyStrike.setGemLevelAndExperience(6, 34646);
                addedFire.setGemLevelAndExperience(1, 0);
                long playerBefore = player.getExperience();
                player.gainExperience(5000);
                note(String.format(java.util.Locale.ROOT, "AC7 last level: %s after the player earned 5000 (experience "
                                + "%d -> %d): unchanged = %b, at last level = %b, can level up = %b; %s",
                        gem(heavyStrike), playerBefore, player.getExperience(), heavyStrike.getGemExperience() == 34646,
                        heavyStrike.isGemAtLastLevel(), heavyStrike.canGemLevelUp(player.getLevel()), entries()));
                // Experience past a level's total is kept: a level 3 gem given 2 000.
                while (player.getLevel() < 7) {
                    player.gainLevel();
                }
                heavyStrike.setGemLevelAndExperience(3, 0);
                addedFire.setGemLevelAndExperience(1, 0);
                player.gainExperience(20000);
                java.util.List<Item> ready = player.gemsToLevelUp();
                note(String.format(java.util.Locale.ROOT, "AC7 kept: a level 3 Heavy Strike given 2 000 (10%% of the "
                                + "player's 20 000, player now level %d): %s (2 000 total = %b; level 4 needs %d and player "
                                + "level %d): level stays 3 = %b, can level up = %b; %s; Heavy Strike listed %d time(s)",
                        player.getLevel(), gem(heavyStrike), heavyStrike.getGemExperience() == 2000,
                        heavyStrike.nextGemLevelExperience(), heavyStrike.nextGemLevelPlayerLevel(),
                        heavyStrike.getGemLevel() == 3, heavyStrike.canGemLevelUp(player.getLevel()), entries(),
                        java.util.Collections.frequency(ready, heavyStrike)));
            });
            // Two quests in the tracker too: it moves left of the entry while it shows (AC10).
            then(1, () -> {
                game.getQuestFlags().set("a1q5-ReceivedQuest");
                game.getQuestFlags().set("a1q4-SeenGlyphWall");
            });
            then(10, () -> FrameCapture.request("gem_levelup_kept"));
            then(2, () -> {
                java.awt.Rectangle tracker = zone.getHud().getLastTrackerBox();
                note("gem_levelup_kept: " + entries() + "; quest tracker box " + (tracker == null ? "none"
                        : "x " + tracker.x + "-" + (tracker.x + tracker.width) + ", y " + tracker.y + "-"
                        + (tracker.y + tracker.height)) + ", " + zone.getHud().getTrackerLinesDrawn()
                        + " quest(s) drawn" + beside(tracker));
            });
            click(this::firstButton);
            then(3, () -> note("AC7 after the click: " + gem(heavyStrike) + " (2 000 kept, toward level 5 at "
                    + heavyStrike.nextGemLevelExperience() + "); " + entries()));
            then(3, () -> FrameCapture.request("gem_levelup_kept_after"));
            then(2, () -> note("gem_levelup_kept_after: " + entries() + "; "
                    + zone.getHud().getTrackerLinesDrawn() + " quest(s) drawn" + beside(zone.getHud().getLastTrackerBox())));
        }

        private boolean redLine(Item gem) {
            return !gem.isGemAtLastLevel() && gem.getGemExperience() >= gem.nextGemLevelExperience()
                    && player.getLevel() < gem.nextGemLevelPlayerLevel();
        }

        // A click held for 2 updates through the zone's mouse path.
        private void click(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                placeMouse(at.get());
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
        }
    }

    // AC8: four gems able to level up at once (Heavy Strike in the club; Ground Slam, Ruthless
    // and Fireball in a body armour), their four entries drawn for 300 updates. Four quests
    // are tracked first (the flags of quest_tracker_many): none of them is ever left out.
    static class GemXpFrameTime extends GemScript {
        @Override
        protected String name() {
            return "gem_xp_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                game.getQuestFlags().set(ZoneScene.SEEN_HILLOCK);
                game.getQuestFlags().set("a1q5-ReceivedQuest");
                game.getQuestFlags().set("a1q4-SeenGlyphWall");
                game.getQuestFlags().set("a1q8-SeenNecromancer");
                // One gem first: only the club is equipped (Added Fire Damage needs 3 231).
                player.gainExperience(700);
                note("four quest flags set (a1q1-SeenHillock, a1q5-ReceivedQuest, a1q4-SeenGlyphWall, "
                        + "a1q8-SeenNecromancer); club: " + gemsOf(club) + "; player level " + player.getLevel());
            });
            then(10, () -> FrameCapture.request("gem_xp_tracker_one"));
            then(2, () -> note("gem_xp_tracker_one: " + entries() + "; " + trackerDrawn()));
            then(1, () -> {
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.BLUE),
                        new boolean[]{true, false, false});
                vest.getSockets().get(0).setGem(ItemGenerator.gem(GemType.GROUND_SLAM));
                vest.getSockets().get(1).setGem(ItemGenerator.gem(GemType.RUTHLESS));
                vest.getSockets().get(2).setGem(ItemGenerator.gem(GemType.FIREBALL));
                // Their 70 each, as the club's gems got from the 700 above.
                for (Item.Socket socket : vest.getSockets()) {
                    socket.getGem().setGemLevelAndExperience(1, 70);
                }
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                note("vest: " + gemsOf(vest));
            });
            then(10, () -> FrameCapture.request("gem_xp_frame_time"));
            then(2, () -> note("AC8 gem_xp_frame_time: " + entries() + "; " + trackerDrawn()));
            measureFrames("300 updates with the gem entries and four tracked quests drawn");
            then(1, () -> note("AC8 after the measure: " + entries() + "; " + trackerDrawn()));
        }

        private String trackerDrawn() {
            java.awt.Rectangle tracker = zone.getHud().getLastTrackerBox();
            StringBuilder rows = new StringBuilder();
            for (java.awt.Rectangle entry : zone.getHud().getTrackerEntries()) {
                rows.append(rows.length() == 0 ? "" : ", ").append("x ").append(entry.x).append('-')
                        .append(entry.x + entry.width).append(" rows ").append(entry.y).append('-')
                        .append(entry.y + entry.height);
            }
            return zone.getHud().getTrackerLinesDrawn() + " quest(s) drawn" + (tracker == null ? ""
                    : " (box x " + tracker.x + "-" + (tracker.x + tracker.width) + ", y " + tracker.y + "-"
                    + (tracker.y + tracker.height) + "; quests " + rows + ")" + beside(tracker));
        }
    }
}
