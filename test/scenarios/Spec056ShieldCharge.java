package scenarios;

import Exile.combat.MovementSkills;
import Exile.combat.ActiveSkill;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Dash;
import Exile.combat.Defences;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.ui.QuestRewardWindow;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 056-shield-charge:
// Shield Charge rushes the player to the clicked point, hurting and pushing what is in the way.
public final class Spec056ShieldCharge {
    private Spec056ShieldCharge() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("shield_charge_numbers", ShieldChargeNumbers::new);
        registry.register("shield_charge_use", ShieldChargeUse::new);
    }

    // Spec 056: Shield Charge. Players made for the numbers wear the gem in a Plate Vest and a
    // Splintered Tower Shield in the off hand; the real player for the tooltip and the runs.
    abstract static class ChargeScript extends VigilantScript {
        protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
        protected Item charge;
        protected Item shield;

        @Override
        protected void setUp() {
            charge = ItemGenerator.gem(GemType.SHIELD_CHARGE);
            shield = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
            super.setUp();
        }

        // A Marauder of that level made for the numbers, with the gem in a Plate Vest and this shield
        // (or none) in the off hand.
        protected static Player chargePlayer(Item gem, Item shield, int level) {
            Player who = new Player(CharacterClass.MARAUDER, 0, 0);
            who.load();
            who.setLevel(level);
            wearVigilant(who, gem, null, null);
            if (shield != null) {
                who.getEquipment().equip(EquipmentSlot.OFF_HAND, shield);
            }
            who.refreshSkills();
            who.respawn(0, 0);
            return who;
        }

        protected void wearShield(boolean worn) {
            if (worn) {
                player.getEquipment().equip(EquipmentSlot.OFF_HAND, shield);
            } else {
                player.getEquipment().unequip(EquipmentSlot.OFF_HAND);
            }
            player.refreshSkills();
        }

        // A spot of open sand where a charge of `length` px, a monster in its path and its push fit, the charge
        // nearly level on screen (spec 091's search): the player is moved there and the charge's turn (radians)
        // returned; NaN when no spot was found (the player left at the last open start tried).
        protected double placeForCharge(double length) {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= length + 160; along += 30) {
                for (double side : new double[]{-160, -80, 0, 80, 160}) {
                    offsets.add(new double[]{along, side});
                }
            }
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double[] turns = {0, Math.PI, Math.PI / 18, -Math.PI / 18, Math.PI - Math.PI / 18, Math.PI + Math.PI / 18,
                    Math.PI / 9, -Math.PI / 9};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] start : starts) {
                if (!zone.isOpenGround(startX + start[0], startY + start[1])) {
                    continue;
                }
                player.respawn(startX + start[0], startY + start[1]);
                for (double candidate : turns) {
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, candidate);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        return candidate;
                    }
                }
            }
            return Double.NaN;
        }
    }

    // AC1, AC2, AC5, AC8 on players made for the numbers and through the reward window, then the
    // gem's tooltip in the open inventory (AC6).
    static class ShieldChargeNumbers extends ChargeScript {
        private static final int[] PLAYER_LEVELS = {4, 6, 9, 12, 16, 20};
        private static final int[] MANA = {6, 6, 6, 6, 7, 7};
        private static final int[][] DAMAGE = {{9, 13}, {11, 16}, {13, 20}, {17, 25}, {22, 33}, {28, 42}};
        private static final int[][] PER_15 = {{3, 5}, {3, 5}, {4, 6}, {4, 7}, {5, 7}, {5, 7}};
        private static final int[] MOVEMENT = {90, 91, 92, 93, 94, 95};

        @Override
        protected String name() {
            return "shield_charge_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                levels();
                damageRule();
                refusals();
                reward();
            });
            then(1, () -> {
                wearShield(true);
                put(charge, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("shield_charge_tooltip");
                note("AC6 shield_charge_tooltip: " + gem(charge) + ", player level " + player.getLevel() + ", shield worn = "
                        + player.hasShield() + ", mouse on the gem = " + (panel.itemAt(game.getMouse().getX(),
                        game.getMouse().getY()) == charge) + "; tooltip lines: " + ItemTooltip.textOf(charge, player)
                        + "; red lines: " + ItemTooltip.warningsOf(charge, player));
            });
            then(1, () -> {
                bag.remove(charge);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
        }

        // AC1: the numbers of gem levels 1 to 6 against the table rows, and the constants.
        private void levels() {
            GemType type = GemType.SHIELD_CHARGE;
            note("AC1 Shield Charge: tags \"" + type.tagLine() + "\" (T:gemeffects r38 GemTags strength, grants_active_skill, "
                    + "attack, melee, area, movement, travel, physical; the attribute tag is shown by the red colour, as "
                    + "on the other gems), colour " + type.getColour() + ", requires a shield = " + type.requiresShield()
                    + ", movement skill = " + type.isMovement() + ", experience type " + GemLevels.experienceType(type)
                    + " (T:skillgems r16 GemProgression4: " + "GemProgression4".equals(GemLevels.experienceType(type))
                    + "), last level " + GemLevels.lastLevel(type) + ", gem picture poe/gems/" + type.getPicture()
                    + ".png (cut from Art/2DItems/Gems/ShieldCharge.dds), skill picture poe/skills/" + type.getPicture()
                    + ".png (Art/2DArt/SkillIcons/iconshieldcharge.dds)");
            for (int level = 1; level <= 6; level++) {
                int i = level - 1;
                boolean equal = type.getPlayerLevelFor(level) == PLAYER_LEVELS[i] && type.getManaCost(level) == MANA[i]
                        && type.getMinDamage(level) == DAMAGE[i][0] && type.getMaxDamage(level) == DAMAGE[i][1]
                        && type.getMinPerArmour(level) == PER_15[i][0] && type.getMaxPerArmour(level) == PER_15[i][1]
                        && type.getMovementSpeedBonus(level) == MOVEMENT[i] && type.getCooldownMillis(level) == 0;
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d / mana %d / added physical %d-%d "
                                + "(off hand local) / shield bonus %d-%d per 15 armour / movement speed +%d%% (expected "
                                + "%d/%d/%d-%d/%d-%d/%d): equal = %b (T:grantedeffectsperlevel r%d, "
                                + "T:grantedeffectstatsetsperlevel r%d)", level, type.getPlayerLevelFor(level),
                        type.getManaCost(level), type.getMinDamage(level), type.getMaxDamage(level),
                        type.getMinPerArmour(level), type.getMaxPerArmour(level), type.getMovementSpeedBonus(level),
                        PLAYER_LEVELS[i], MANA[i], DAMAGE[i][0], DAMAGE[i][1], PER_15[i][0], PER_15[i][1], MOVEMENT[i],
                        equal, 2561 + level, 2539 + level));
            }
            note(String.format(java.util.Locale.ROOT, "AC1 attack time %d ms (T:grantedeffectsperlevel r2562 AttackTime "
                            + "500: only logged, the charge lasts its run), cooldown %d ms (Cooldown 0, no cooldown "
                            + "line in gem_levels.txt), critical strike chance %.2f%% (AttackCritChance 500); maximum "
                            + "distance %d units = %.1f px (%.1f px per unit gives 522, rounded to the spec's 520; "
                            + "unverified scale and value, reference F5); shortest use %.0f px; push %.0f px; end slam radius %.0f px (unverified); "
                            + "experience type %s", GemType.CHARGE_ATTACK_TIME_MILLIS, type.getCooldownMillis(1),
                    GemType.SHIELD_CRUSH_CRIT_CHANCE, GemType.CHARGE_MAXIMUM_UNITS, GemType.CHARGE_MAXIMUM_DISTANCE,
                    Player.PIXELS_PER_UNIT, GemType.CHARGE_SHORTEST, GemType.CHARGE_PUSH, GemType.CHARGE_SLAM_RADIUS,
                    GemLevels.experienceType(type)));
            note("AC1 supports that fit its tags: Added Fire Damage " + GemType.ADDED_FIRE_DAMAGE.supports(type.getTags())
                    + ", Faster Attacks " + GemType.FASTER_ATTACKS.supports(type.getTags()) + ", Increased Area of Effect "
                    + GemType.INCREASED_AREA_OF_EFFECT.supports(type.getTags()) + " (its end slam), Ruthless "
                    + GemType.RUTHLESS.supports(type.getTags()));
        }

        // AC2: one hit's damage at gem level 1 with the Splintered Tower Shield, after 0, 260 and 520 px
        // of charge, and the stun threshold reduction there.
        private void damageRule() {
            Item gem = ItemGenerator.gem(GemType.SHIELD_CHARGE);
            Item kitShield = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
            Player who = chargePlayer(gem, kitShield, 4);
            SkillStats stats = skillOfGem(who, gem).computeStats(who);
            double multiplier = who.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            int[] raw = ActiveSkill.shieldCrushRange(GemType.SHIELD_CHARGE, 1, kitShield.getLocalArmourAndEvasion());
            note(String.format(java.util.Locale.ROOT, "AC2 %s armour %d (item_bases.txt ShieldStr1 9-12): %d full steps of "
                            + "15 -> gem and shield damage %d-%d (expected 9-13: %b); the main hand's weapon is not used; "
                            + "the player's own melee physical multiplier %.4f (%.0f Strength) makes the skill's range %s",
                    kitShield.getName(), kitShield.getArmour(), (int) Math.floor(kitShield.getLocalArmourAndEvasion() / 15),
                    raw[0], raw[1], raw[0] == 9 && raw[1] == 13, multiplier, who.getStats().get(Stat.STRENGTH),
                    range(stats.minPhysical, stats.maxPhysical)));
            java.util.Random random = new java.util.Random(56);
            for (double distance : new double[]{0, 260, 520}) {
                double times = GemType.chargeDamageMultiplier(distance);
                double expectedMin = 9 * (1 + 1.0 * distance / 520);
                double expectedMax = 13 * (1 + 1.0 * distance / 520);
                SkillStats hitStats = stats.withDamageTimes(times);
                double low = Double.MAX_VALUE;
                double high = 0;
                for (int i = 0; i < 200; i++) {
                    double rolled = hitStats.rollHit(random).physical() / multiplier;
                    low = Math.min(low, rolled);
                    high = Math.max(high, rolled);
                }
                double reduction = GemType.chargeStunReduction(distance);
                note(String.format(java.util.Locale.ROOT, "AC2 after %.0f px: damage multiplier %.4f -> range %s before the "
                                + "player's multiplier (formula 9-13 x (1 + 1.0 x %.0f / 520) = %s: within rounding = %b); "
                                + "200 hits rolled (divided by the player's multiplier) %s; with it %s; stun threshold "
                                + "reduction %.1f%% (expected %.1f%%: %b); a 10 damage hit on a 50 life target: stun chance "
                                + "%.3f (B02, threshold 50 x (1 - %.3f))", distance, times,
                        range(raw[0] * times, raw[1] * times), distance, range(expectedMin, expectedMax),
                        Math.abs(raw[0] * times - expectedMin) < 0.1 && Math.abs(raw[1] * times - expectedMax) < 0.1,
                        range(low, high), range(hitStats.minPhysical, hitStats.maxPhysical), reduction,
                        75 * distance / 520, Math.abs(reduction - 75 * distance / 520) < 0.2,
                        Defences.stunChance(10, 50, reduction), reduction / 100));
            }
            note(String.format(java.util.Locale.ROOT, "AC2 the maximum distance is %.1f px (60 units x 8.7 = 522, the "
                    + "spec's 520), so the full +100%% and 75%% come at %.1f px; at 520 px the multiplier is %.4f",
                    GemType.CHARGE_MAXIMUM_DISTANCE, GemType.CHARGE_MAXIMUM_DISTANCE, GemType.chargeDamageMultiplier(520)));
        }

        // AC5: the refusals on players made for them.
        private void refusals() {
            Item noShieldGem = ItemGenerator.gem(GemType.SHIELD_CHARGE);
            Player bare = chargePlayer(noShieldGem, null, 4);
            double mana = bare.getMana();
            String line = GemType.SHIELD_CHARGE.unmetWeaponLine(bare);
            note(String.format(java.util.Locale.ROOT, "AC5 no shield worn: the skill's refusal line \"%s\" (needs a shield "
                            + "= %b); the skill bar refuses the use on that line before anything is spent "
                            + "(ZoneScene.useSkillFromBar, as Shield Crush): mana %.0f -> %.0f (unchanged = %b), dashing = "
                            + "%b; the same refusal through the key is in shield_charge_use", line,
                    GemType.REQUIRES_SHIELD.equals(line), mana, bare.getMana(), mana == bare.getMana(), bare.isDashing()));
            Item lowGem = ItemGenerator.gem(GemType.SHIELD_CHARGE);
            Player low = chargePlayer(lowGem, new Item(ItemBase.SPLINTERED_TOWER_SHIELD), 3);
            mana = low.getMana();
            Player.SkillUse refused = use(low, lowGem);
            note(String.format(java.util.Locale.ROOT, "AC5 level too low: player level %d with the level 1 gem (needs %d; "
                            + "unmet: %s): use -> %s (level too low = %b), mana %.0f -> %.0f (unchanged = %b), dashing = %b",
                    low.getLevel(), GemType.SHIELD_CHARGE.getPlayerLevelFor(1), Requirements.of(lowGem).unmet(low), refused,
                    refused == Player.SkillUse.GEM_DISABLED, mana, low.getMana(), mana == low.getMana(), low.isDashing()));
            Item poorGem = ItemGenerator.gem(GemType.SHIELD_CHARGE);
            Player poor = chargePlayer(poorGem, new Item(ItemBase.SPLINTERED_TOWER_SHIELD), 4);
            poor.spendMana(poor.getMana() - 5);
            mana = poor.getMana();
            double x = poor.getFeetX();
            double y = poor.getFeetY();
            Player.SkillUse broke = use(poor, poorGem);
            note(String.format(java.util.Locale.ROOT, "AC5 not enough mana (%.0f of 6): use -> %s (refused = %b), mana "
                            + "after %.0f, dashing = %b, moved %.1f px (no movement = %b)", mana, broke,
                    broke == Player.SkillUse.NO_MANA, poor.getMana(), poor.isDashing(),
                    Math.hypot(poor.getFeetX() - x, poor.getFeetY() - y), !poor.isDashing() && poor.getFeetX() == x
                            && poor.getFeetY() == y));
        }

        // AC8: Breaking Some Eggs' first reward taken through the reward window, then its second one
        // (a1q4b), Shield Charge; the gem goes into a Marauder's shield set-up.
        private void reward() {
            QuestFlags flags = game.getQuestFlags();
            java.util.Set<String> kept = new java.util.TreeSet<>(flags.getFlags());
            NpcTalkPanel talk = zone.getTalkPanel();
            flags.set("a1q4-PlacedGlyphs");
            java.util.List<String> before = game.visibleOptionTitles(TARKLEIGH);
            talk.openReward("a1q4");
            QuestRewardWindow first = talk.getReward();
            int steelskin = -1;
            StringBuilder firstCells = new StringBuilder();
            for (int i = 0; i < first.getCells().size(); i++) {
                QuestRewardWindow.Cell cell = first.getCells().get(i);
                firstCells.append(i == 0 ? "" : ", ").append(cell.getName());
                steelskin = cell.getOffered().gem() == GemType.STEELSKIN ? i : steelskin;
            }
            QuestRewardWindow.Result firstTaken = first.take(steelskin);
            Item firstItem = first.getLastTaken();
            java.util.List<String> after = game.visibleOptionTitles(TARKLEIGH);
            note("AC8 Breaking Some Eggs first reward (a1q4) for the Marauder: " + firstCells + "; took "
                    + first.getCells().get(steelskin).getName() + " -> " + firstTaken + ", flag a1q4-QuestRewardTaken set = "
                    + flags.has("a1q4-QuestRewardTaken") + "; Tarkleigh's options before " + before + ", after " + after
                    + " (the game's npctalk r41 \"Glyph Reward 2\" needs a1q4-PlacedGlyphs and not a1q4-QuestReward2Taken: "
                    + "the data is kept as it is)");
            talk.close();
            boolean opened = talk.openReward("a1q4b");
            QuestRewardWindow second = talk.getReward();
            int at = -1;
            StringBuilder cells = new StringBuilder();
            for (int i = 0; second != null && i < second.getCells().size(); i++) {
                QuestRewardWindow.Cell cell = second.getCells().get(i);
                cells.append(i == 0 ? "" : ", ").append(cell.getName()).append(cell.isAvailable() ? " (available)"
                        : " (not built)").append(" T:questrewards r").append(cell.getOffered().reward().row());
                at = cell.getOffered().gem() == GemType.SHIELD_CHARGE ? i : at;
            }
            QuestRewardWindow.Result result = second == null || at < 0 ? null : second.take(at);
            Item got = second == null ? null : second.getLastTaken();
            boolean inBag = false;
            for (Inventory.Placed placed : bag.getItems()) {
                inBag |= placed.item() == got;
            }
            note("AC8 after the first choice, the a1q4b window opened = " + opened + ", it offers " + cells
                    + "; offers Shield Charge = " + (at >= 0) + "; take -> " + result + ", taken = "
                    + (result == QuestRewardWindow.Result.TAKEN) + ", item \"" + (got == null ? "none" : got.getName())
                    + "\" level " + (got == null ? 0 : got.getGemLevel()) + " in the inventory = " + inBag
                    + ", flag a1q4-QuestReward2Taken set = " + flags.has("a1q4-QuestReward2Taken"));
            if (got != null) {
                bag.remove(got);
                Player who = chargePlayer(got, new Item(ItemBase.SPLINTERED_TOWER_SHIELD), 4);
                who.getSkillBar().refresh(who.getSkills());
                int slot = -1;
                for (int s = 0; s < SkillBar.SLOTS; s++) {
                    Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                    if (skill != null && skill.getGem() == got) {
                        slot = s;
                    }
                }
                double mana = who.getMana();
                Player.SkillUse used = use(who, got);
                note(String.format(java.util.Locale.ROOT, "AC8 the reward gem socketed in a Plate Vest of a level 4 Marauder "
                                + "with a %s in the off hand: skill made = %b, on the skill bar in slot %d, enabled = %b, "
                                + "refusal line %s; a use -> %s, mana spent %.0f", who.getShield().getName(),
                        skillOfGem(who, got) != null, slot, who.isGemEnabled(got), GemType.SHIELD_CHARGE.unmetWeaponLine(who),
                        used, mana - who.getMana()));
            }
            if (firstItem != null) {
                bag.remove(firstItem);
            }
            talk.close();
            flags.clearAll();
            for (String flag : kept) {
                flags.set(flag);
            }
        }

        private static String range(double min, double max) {
            return f2(min) + "-" + f2(max);
        }
    }

    // AC3, AC4, AC5 (no shield, live), AC7, AC9 in The Twilight Strand: the Marauder at level 4 with a
    // Splintered Tower Shield, Shield Charge (Plate Vest) and Heavy Strike (club) on the skill bar.
    static class ShieldChargeUse extends ChargeScript {
        private static final double LIFE = 400;
        private static final double MAIN_DISTANCE = 450;
        private static final int SPEED_CHARGES = 5;
        private static final int END_SHOT_AFTER = 16;
        // The Drowned in a line ahead (px along the charge, px to the side), the one off the line, the
        // one at the end point and the one 200 px from it.
        private static final double[][] LINE = {{150, 0}, {290, 8}, {380, -8}};
        private static final double[] OFF_LINE = {250, 150};
        private static final double[] AT_END = {MAIN_DISTANCE, 0};
        private static final double[] FROM_END = {MAIN_DISTANCE, 200};
        private int phase;
        private int tick;
        private int releaseAt = -1;
        private int key;
        private int slot;
        private double turn;
        private double standX;
        private double standY;
        private double cursorX;
        private double cursorY;
        private double fromX;
        private double fromY;
        private double manaBefore;
        private double manaAtStart;
        private int startedAt;
        private MovementSkills.Charge seen;
        private MovementSkills.Charge watched;
        private int pressedAt = -1;
        private int endedAt = -1;
        private int phaseAt;
        private boolean midShot;
        private int clicksBefore;
        private int clickReleaseAt = -1;
        private int refusedBefore;
        private double[] rock;
        private final java.util.List<Monster> line = new java.util.ArrayList<>();
        private Monster offLine;
        private Monster atEnd;
        private Monster fromEnd;
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private final java.util.Map<Monster, double[]> places = new java.util.HashMap<>();
        private int speedCharges;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private String slowest = "";

        @Override
        protected String name() {
            return "shield_charge_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                zone.getCombat().forceAttackRolls(true);
                wearVigilant(player, charge, null, null);
                wearShield(true);
                placeForTheRun();
                buildLine();
                slot = slotOf(GemType.SHIELD_CHARGE);
                key = keyOf(GemType.SHIELD_CHARGE);
                aimAt(MAIN_DISTANCE, turn);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f, movement speed "
                                + "%.2f px per update = %.0f px/s), %s (armour %d) in the off hand, %s in a Plate Vest, %s in "
                                + "the main hand; skill bar: Heavy Strike in slot %d, Shield Charge in slot %d (key %s), "
                                + "enabled = %b; the player at (%.0f, %.0f), the charge's line at %.0f degrees; every attack "
                                + "roll forced to hit; the cursor %.0f px ahead at (%.0f, %.0f); %s", player.getLevel(),
                        player.getLife(), player.getMana(), player.getSpeed(), player.getSpeed() * 60, shield.getName(),
                        shield.getArmour(), gem(charge), player.getWeaponClass(), slotOf(GemType.HEAVY_STRIKE), slot,
                        player.getSkillBar().getKeyName(slot), player.isGemEnabled(charge), standX, standY,
                        Math.toDegrees(turn), MAIN_DISTANCE, cursorX, cursorY, monsterPlaces()));
            });
            then(20, () -> {
                // Aimed again: the camera has settled on the player.
                aimAt(MAIN_DISTANCE, turn);
            });
            then(2, () -> {
                FrameCapture.request("shield_charge_use_ready");
                note(String.format(java.util.Locale.ROOT, "AC7 shield_charge_use_ready: the player at (%.1f, %.1f) with the "
                                + "shield worn = %b, state %s, the cursor %.0f px away at (%.0f, %.0f)", player.getFeetX(),
                        player.getFeetY(), player.hasShield(), player.getState(),
                        Math.hypot(cursorX - player.getFeetX(), cursorY - player.getFeetY()), cursorX, cursorY));
            });
            then(1, () -> {
                phase = 1;
                press();
            });
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        // A spot of open sand where the whole set-up fits (the line, the monsters, the end slam's
        // two), with the charge's line nearly level on the screen.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= 600; along += 30) {
                for (double side : new double[]{-100, 0, 100}) {
                    offsets.add(new double[]{along, side});
                }
            }
            offsets.add(OFF_LINE);
            offsets.add(FROM_END);
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double[] turns = {0, Math.PI, Math.PI / 18, -Math.PI / 18, Math.PI - Math.PI / 18, Math.PI + Math.PI / 18,
                    Math.PI / 9, -Math.PI / 9, Math.PI - Math.PI / 9, Math.PI + Math.PI / 9};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            search:
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                for (double candidate : turns) {
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, candidate);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        turn = candidate;
                        break search;
                    }
                }
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void buildLine() {
            for (int i = 0; i < LINE.length; i++) {
                line.add(addStanding(turned(LINE[i], turn), 5600 + i));
            }
            offLine = addStanding(turned(OFF_LINE, turn), 5610);
            atEnd = addStanding(turned(AT_END, turn), 5611);
            fromEnd = addStanding(turned(FROM_END, turn), 5612);
        }

        private Monster addStanding(double[] at, long seed) {
            Monster monster = addDrowned(at[0], at[1], seed, LIFE);
            places.put(monster, new double[]{at[0], at[1]});
            return monster;
        }

        private String monsterPlaces() {
            StringBuilder text = new StringBuilder("standing Drowned (life " + (int) LIFE + "): ");
            String[] names = {"line 1", "line 2", "line 3"};
            for (int i = 0; i < line.size(); i++) {
                text.append(names[i]).append(' ').append(alongAndSide(line.get(i))).append("; ");
            }
            text.append("off the line ").append(alongAndSide(offLine)).append("; at the end point ")
                    .append(alongAndSide(atEnd)).append("; 200 px from the end point ").append(alongAndSide(fromEnd));
            return text.toString();
        }

        // Where a monster stands from the start of the main charge: px along its line and to the side.
        private String alongAndSide(Monster monster) {
            double dx = monster.getFeetX() - standX;
            double dy = monster.getFeetY() - standY;
            return String.format(java.util.Locale.ROOT, "%.0f px along, %.0f px aside", dx * Math.cos(turn)
                    + dy * Math.sin(turn), -dx * Math.sin(turn) + dy * Math.cos(turn));
        }

        // The cursor this far from the player along this angle.
        private void aimAt(double distance, double angle) {
            cursorX = player.getFeetX() + Math.cos(angle) * distance;
            cursorY = player.getFeetY() + Math.sin(angle) * distance;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(cursorX), zone.getCamera().toScreenY(cursorY)));
        }

        private void press() {
            fromX = player.getFeetX();
            fromY = player.getFeetY();
            manaBefore = player.getMana();
            pressedAt = tick;
            endedAt = -1;
            watched = null;
            pressKey(game, key, true);
            releaseAt = tick + 1;
        }

        // A charge from where the player stands, the cursor this far along this angle.
        private void chargeAt(double distance, double angle) {
            aimAt(distance, angle);
            press();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, key, false);
                releaseAt = -1;
            }
            if (clickReleaseAt >= 0 && tick >= clickReleaseAt) {
                game.getMouse().setLeftPressed(false);
                clickReleaseAt = -1;
            }
            MovementSkills.Charge now = zone.getCombat().getMovement().getCharge();
            boolean started = now != null && now != seen;
            if (started) {
                seen = now;
                watched = now;
                manaAtStart = player.getMana();
                startedAt = tick;
            }
            if (watched != null && watched.isFinished() && endedAt < 0) {
                endedAt = tick;
            }
            switch (phase) {
                case 1 -> mainRun(started);
                case 2 -> clickRun(started);
                case 3 -> farRun();
                case 4 -> shortRun();
                case 5 -> rockRun();
                case 6 -> noShieldRun();
                case 7 -> speedRun(started);
                default -> {
                }
            }
        }

        // Mana a use spent: the drop from the press to the charge's start, plus the regeneration of
        // the updates between.
        private double spent() {
            double perUpdate = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
            return manaBefore - manaAtStart + perUpdate * Math.max(1, startedAt - pressedAt);
        }

        // AC4, AC7: the charge through the line of Drowned.
        private void mainRun(boolean started) {
            if (started) {
                note(String.format(java.util.Locale.ROOT, "AC4 charge started %d update(s) after the press: mana %.2f -> %.2f "
                                + "(spent %.2f), length %.1f px, speed %.3f px per update (normal %.3f x 1.90)",
                        tick - pressedAt, manaBefore, manaAtStart, spent(), watched.getDash().getLength(),
                        watched.getDash().getSpeed(), player.getSpeed()));
                // Off the monsters, so no name plate covers the shots (the charge's way is set).
                placeMouse(MOUSE_AWAY);
            }
            if (watched != null && !midShot && !watched.isFinished() && watched.getDash().getTravelled() >= 225) {
                midShot = true;
                FrameCapture.request("shield_charge_use_mid");
                StringBuilder pushed = new StringBuilder();
                for (int i = 0; i < line.size(); i++) {
                    pushed.append(i == 0 ? "" : ", ").append("line ").append(i + 1).append(" pushed = ")
                            .append(movedBy(line.get(i)) > 1);
                }
                note(String.format(java.util.Locale.ROOT, "AC7 shield_charge_use_mid: %.1f px of %.1f run (%d updates), "
                                + "player at (%.1f, %.1f), state %s (run pose = %b), facing %s; %s",
                        watched.getDash().getTravelled(), watched.getDash().getLength(), watched.getDash().getUpdates(),
                        player.getFeetX(), player.getFeetY(), player.getState(),
                        player.getState() == Creature.State.WALK, player.getFacing(), pushed));
            }
            // Once the end slam's fading disc (14 updates) is gone, so it doesn't hide the player.
            if (endedAt >= 0 && tick == endedAt + END_SHOT_AFTER) {
                FrameCapture.request("shield_charge_use_end");
                boolean noneInRock = true;
                for (Monster monster : allMonsters()) {
                    noneInRock &= zone.isOpenGround(monster.getFeetX(), monster.getFeetY());
                }
                note(String.format(java.util.Locale.ROOT, "AC7 shield_charge_use_end: the player at (%.1f, %.1f), %.1f px "
                                + "from the ready shot's place, state %s, facing %s (the charge's facing %s); no one inside "
                                + "rock = %b (player on open ground = %b); lives: %s", player.getFeetX(), player.getFeetY(),
                        Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY), player.getState(),
                        player.getFacing(), Engine.Facing.fromVector(Math.cos(turn), Math.sin(turn)), noneInRock,
                        zone.isOpenGround(player.getFeetX(), player.getFeetY()), lives()));
                reportMain();
            }
            if (endedAt >= 0 && tick == endedAt + END_SHOT_AFTER + 2) {
                for (Monster monster : allMonsters()) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                phase = 2;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        private void reportMain() {
            MovementSkills.Charge done = watched;
            note(String.format(java.util.Locale.ROOT, "AC4 the charge ended by %s after %.1f px in %d updates; blocked by %s; "
                            + "%d pushed hits, %d slam hits", done.getDash().getEnd(), done.getDash().getTravelled(),
                    done.getDash().getUpdates(), done.getBlockedBy() == null ? "nothing" : done.getBlockedBy().getTypeName(),
                    done.getHits().size(), done.getSlamHits().size()));
            String[] names = {"line 1", "line 2", "line 3"};
            boolean allOnce = true;
            for (int i = 0; i < line.size(); i++) {
                allOnce &= reportPushed(names[i], line.get(i), done) == 1;
            }
            note("AC4 hits per monster = 1 for all three in the line = " + allOnce);
            int offHits = count(done.getHits(), offLine) + count(done.getSlamHits(), offLine);
            note(String.format(java.util.Locale.ROOT, "AC4 the Drowned off the line (%s at the start, %.0f px from the line): "
                            + "hits %d (not hit = %b), moved %.1f px", alongAndSide(offLine), Math.abs(OFF_LINE[1]), offHits,
                    offHits == 0, movedBy(offLine)));
            int pushedEnd = reportPushed("at the end point", atEnd, done);
            int slamEnd = count(done.getSlamHits(), atEnd);
            note(String.format(java.util.Locale.ROOT, "AC4 the Drowned standing at the end point: pushed hits %d, slam hits %d "
                            + "(slam hit once = %b; \"pushed hit + slam\" = %b), %.1f px from the end point after its push "
                            + "(slam radius %.0f)", pushedEnd, slamEnd, slamEnd == 1, pushedEnd == 1 && slamEnd == 1,
                    Math.hypot(atEnd.getFeetX() - done.getEndX(), atEnd.getFeetY() - done.getEndY()),
                    GemType.CHARGE_SLAM_RADIUS));
            int fromEndHits = count(done.getHits(), fromEnd) + count(done.getSlamHits(), fromEnd);
            note(String.format(java.util.Locale.ROOT, "AC4 the Drowned %.1f px from the end point: hits %d (not hit by the "
                            + "slam = %b)", Math.hypot(fromEnd.getFeetX() - done.getEndX(), fromEnd.getFeetY() - done.getEndY()),
                    fromEndHits, fromEndHits == 0));
            for (MovementSkills.ChargeHit hit : done.getSlamHits()) {
                note(String.format(java.util.Locale.ROOT, "AC4 slam hit: %s after %.1f px, multiplier %.3f, stun threshold "
                                + "reduction %.1f%%, damage %s", nameOf(hit.monster()), hit.travelled(), hit.multiplier(),
                        hit.stunReduction(), hit.hit() == null ? "missed" : f2(hit.hit().total())));
            }
        }

        // One monster's pushed hits in the charge: how many, how far it went, rock at its place.
        private int reportPushed(String name, Monster monster, MovementSkills.Charge done) {
            int hits = count(done.getHits(), monster);
            for (MovementSkills.ChargeHit hit : done.getHits()) {
                if (hit.monster() == monster) {
                    double moved = Math.hypot(hit.toX() - hit.fromX(), hit.toY() - hit.fromY());
                    note(String.format(java.util.Locale.ROOT, "AC4 Drowned %s: pushed at %.1f px of the charge, from (%.1f, "
                                    + "%.1f) to (%.1f, %.1f): displaced %.1f px (20 to 70 = %b), inside rock = %b; hit with "
                                    + "multiplier %.3f (stun threshold reduction %.1f%%): %s; life now %.1f of %.0f",
                            name, hit.travelled(), hit.fromX(), hit.fromY(), hit.toX(), hit.toY(), moved,
                            moved >= 20 && moved <= 70, !zone.isOpenGround(hit.toX(), hit.toY()), hit.multiplier(),
                            hit.stunReduction(), hit.hit() == null ? "missed" : f2(hit.hit().total()) + " damage",
                            monster.getLife(), monster.getMaximumLife()));
                }
            }
            note("AC4 Drowned " + name + ": hits per monster = " + hits);
            return hits;
        }

        private static int count(java.util.List<MovementSkills.ChargeHit> hits, Monster monster) {
            int count = 0;
            for (MovementSkills.ChargeHit hit : hits) {
                count += hit.monster() == monster ? 1 : 0;
            }
            return count;
        }

        private String nameOf(Monster monster) {
            int i = line.indexOf(monster);
            return i >= 0 ? "line " + (i + 1) : monster == atEnd ? "at the end point" : monster == offLine ? "off the line"
                    : monster == fromEnd ? "200 px from the end" : "another";
        }

        private double movedBy(Monster monster) {
            double[] at = places.get(monster);
            return at == null ? 0 : Math.hypot(monster.getFeetX() - at[0], monster.getFeetY() - at[1]);
        }

        private java.util.List<Monster> allMonsters() {
            java.util.List<Monster> all = new java.util.ArrayList<>(line);
            all.add(offLine);
            all.add(atEnd);
            all.add(fromEnd);
            return all;
        }

        private String lives() {
            StringBuilder text = new StringBuilder();
            for (Monster monster : allMonsters()) {
                text.append(text.length() == 0 ? "" : ", ").append(nameOf(monster)).append(' ')
                        .append(f2(monster.getLife()));
            }
            return text.toString();
        }

        // AC3: the cursor 400 px away on open ground, with a click on the ground during the run.
        private void clickRun(boolean started) {
            if (tick == phaseAt + 4) {
                chargeAt(400, turn);
                return;
            }
            if (watched != null && !watched.isFinished() && watched.getDash().getUpdates() == 10 && clickReleaseAt < 0) {
                // A click 200 px to the side of the run: it would walk the player there.
                clicksBefore = zone.getCombat().getMovement().getClicksDuringCharge();
                double x = player.getFeetX() - Math.sin(turn) * 200;
                double y = player.getFeetY() + Math.cos(turn) * 200;
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
                game.getMouse().setLeftPressed(true);
                clickReleaseAt = tick + 2;
            }
            if (endedAt >= 0 && tick == endedAt + 20) {
                Dash dash = watched.getDash();
                double expected = dash.getTravelled() / (player.getSpeed() * 60 * 1.9);
                double seconds = dash.getUpdates() / 60.0;
                boolean stayed = Math.hypot(player.getFeetX() - watched.getEndX(), player.getFeetY() - watched.getEndY()) < 0.5;
                note(String.format(java.util.Locale.ROOT, "AC3 cursor %.0f px away on open ground: used = %b, mana spent %.2f "
                                + "(6 = %b), final position %.2f px from the cursor (within 6 = %b), ended by %s; duration "
                                + "%d updates = %.3f s, distance %.1f / (normal speed %.0f px/s x 1.9) = %.3f s (+-0.05 = "
                                + "%b); run pose in %d of %d updates (pose \"run\" = %b)",
                        Math.hypot(cursorX - fromX, cursorY - fromY), watched != null, spent(),
                        Math.abs(spent() - 6) < 0.05, Math.hypot(watched.getEndX() - cursorX, watched.getEndY() - cursorY),
                        Math.hypot(watched.getEndX() - cursorX, watched.getEndY() - cursorY) <= 6, dash.getEnd(),
                        dash.getUpdates(), seconds, dash.getTravelled(), player.getSpeed() * 60, expected,
                        Math.abs(seconds - expected) <= 0.05, watched.getRunUpdates(), dash.getUpdates(),
                        watched.getRunUpdates() == dash.getUpdates()));
                note(String.format(java.util.Locale.ROOT, "AC3 a left click on the ground 200 px to the side during the run "
                                + "(update 10 of it): clicks taken by the charge %d, the player 20 updates after the end at "
                                + "(%.1f, %.1f), %.2f px from the end point, walking = %b: input ignored = %b",
                        zone.getCombat().getMovement().getClicksDuringCharge() - clicksBefore, player.getFeetX(), player.getFeetY(),
                        Math.hypot(player.getFeetX() - watched.getEndX(), player.getFeetY() - watched.getEndY()),
                        player.getState() == Creature.State.WALK,
                        zone.getCombat().getMovement().getClicksDuringCharge() > clicksBefore && stayed));
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                phase = 3;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // AC3: the cursor 900 px away: the charge stops at its maximum distance.
        private void farRun() {
            if (tick == phaseAt + 4) {
                chargeAt(900, turn);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                double run = Math.hypot(watched.getEndX() - fromX, watched.getEndY() - fromY);
                note(String.format(java.util.Locale.ROOT, "AC3 cursor %.0f px away: final distance %.1f px from the start "
                                + "(520 +-10 = %b), ended by %s, in %d updates", Math.hypot(cursorX - fromX, cursorY - fromY),
                        run, Math.abs(run - 520) <= 10, watched.getDash().getEnd(), watched.getDash().getUpdates()));
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                phase = 4;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // AC3: the cursor 20 px away: refused, nothing spent.
        private void shortRun() {
            if (tick == phaseAt + 4) {
                refusedBefore = zone.getCombat().getLog().getChargesRefusedShort();
                chargeAt(20, turn);
                return;
            }
            if (tick == pressedAt + 5 && pressedAt > phaseAt) {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC3 cursor 20 px away: refused = %b (refused uses %d), line \"%s\", "
                                + "charge started = %b, mana %.3f -> %.3f (unchanged but for %d updates of regeneration "
                                + "%.3f: %b), moved %.2f px", zone.getCombat().getLog().getChargesRefusedShort() > refusedBefore,
                        zone.getCombat().getLog().getChargesRefusedShort() - refusedBefore, zone.getClosedLine(), watched != null, manaBefore,
                        player.getMana(), tick - pressedAt, regen, player.getMana() >= manaBefore - 1e-9,
                        Math.hypot(player.getFeetX() - fromX, player.getFeetY() - fromY)));
                rock = findRock();
                if (rock != null) {
                    player.respawn(rock[0], rock[1]);
                    paintGroundAround(zone, player);
                } else {
                    note("AC3 no rock face found near the start for the rock run  <-- WRONG");
                }
                phase = 5;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // A start on open sand and an angle with rock 150 to 380 px ahead: {x, y, angle, open length}.
        private double[] findRock() {
            ZoneMap map = zone.getInstance().getMap();
            for (int ring = 0; ring <= 8; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double x = standX + dx * 200;
                        double y = standY + dy * 200;
                        if (!zone.isOpenGround(x, y)) {
                            continue;
                        }
                        for (int k = 0; k < 16; k++) {
                            double angle = k * Math.PI / 8;
                            double open = 0;
                            while (open < 460 && zone.isOpenGround(x + Math.cos(angle) * (open + 4),
                                    y + Math.sin(angle) * (open + 4))) {
                                open += 4;
                            }
                            double edgeX = x + Math.cos(angle) * (open + 30);
                            double edgeY = y + Math.sin(angle) * (open + 30);
                            if (open >= 150 && open <= 380 && map.tileAt(edgeX, edgeY) == ZoneMap.ROCK) {
                                return new double[]{x, y, angle, open};
                            }
                        }
                    }
                }
            }
            return null;
        }

        // AC3: the cursor beyond a rock face: the player stops at the rock, not inside it.
        private void rockRun() {
            if (rock == null) {
                phase = 6;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
                return;
            }
            if (tick == phaseAt + 4) {
                chargeAt(450, rock[2]);
                return;
            }
            if (endedAt >= 0 && tick == endedAt + 3) {
                double endX = watched.getEndX();
                double endY = watched.getEndY();
                double gap = 0;
                while (gap < 100 && zone.isOpenGround(endX + Math.cos(rock[2]) * (gap + 1), endY + Math.sin(rock[2]) * (gap + 1))) {
                    gap += 1;
                }
                ZoneMap map = zone.getInstance().getMap();
                double aheadX = endX + Math.cos(rock[2]) * (gap + 20);
                double aheadY = endY + Math.sin(rock[2]) * (gap + 20);
                note(String.format(java.util.Locale.ROOT, "AC3 cursor 450 px away beyond a rock face (start (%.0f, %.0f), "
                                + "%.0f degrees, open way %.0f px, tile ahead of the stop '%c' = rock %b): ended by %s "
                                + "(\"stopped by terrain\" = %b) after %.1f px; the player at (%.1f, %.1f) on open ground = %b "
                                + "(not inside the rock), %.0f px of open ground left before the closed ground ahead",
                        rock[0], rock[1], Math.toDegrees(rock[2]), rock[3], map.tileAt(aheadX, aheadY),
                        map.tileAt(aheadX, aheadY) == ZoneMap.ROCK, watched.getDash().getEnd(),
                        watched.getDash().getEnd() == Dash.End.TERRAIN, watched.getDash().getTravelled(), endX, endY,
                        zone.isOpenGround(endX, endY), gap));
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                phase = 6;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // AC5 through the key: no shield worn.
        private void noShieldRun() {
            if (tick == phaseAt + 4) {
                wearShield(false);
                zone.getCombat().getLog().clearUseNeededShield();
                chargeAt(300, turn);
                return;
            }
            if (tick == pressedAt + 5 && pressedAt > phaseAt) {
                note(String.format(java.util.Locale.ROOT, "AC5 the key pressed with no shield worn: refused for want of a "
                                + "shield = %b, line \"%s\" (needs a shield), charge started = %b, mana %.3f -> %.3f "
                                + "(unchanged = %b), moved %.2f px", zone.getCombat().getLog().didUseNeedShield(), zone.getClosedLine(),
                        watched != null, manaBefore, player.getMana(), player.getMana() >= manaBefore - 1e-9,
                        Math.hypot(player.getFeetX() - fromX, player.getFeetY() - fromY)));
                wearShield(true);
                for (int i = 0; i < 8; i++) {
                    double[] at = turned(new double[]{90 + (i % 4) * 100, i < 4 ? -30 : 30}, turn);
                    pack.add(addDrowned(at[0], at[1], 5620 + i, 100000));
                }
                phase = 7;
                phaseAt = tick;
                endedAt = -1;
                watched = null;
            }
        }

        // AC9: five charges back and forth through eight Drowned; the frame times all along.
        private void speedRun(boolean started) {
            if (tick < phaseAt + 4) {
                return;
            }
            double millis = game.getLastFrameMillis();
            if (frames.isEmpty() || millis > java.util.Collections.max(frames)) {
                slowest = String.format(java.util.Locale.ROOT, "%.2f ms at update %d of the measure, charge %d, dashing = "
                        + "%b; its stages: %s", millis, frames.size() + 1, speedCharges, player.isDashing(),
                        zone.describeStages());
            }
            frames.add(millis);
            if (started) {
                speedCharges++;
            }
            boolean idle = !player.isDashing() && releaseAt < 0 && (watched == null || watched.isFinished());
            if (speedCharges < SPEED_CHARGES && idle && tick > pressedAt + 3) {
                // Out along the line, then back to the start.
                chargeAt(MAIN_DISTANCE, speedCharges % 2 == 0 ? turn : turn + Math.PI);
            }
            if (speedCharges >= SPEED_CHARGES && idle && frames.size() >= SAMPLE) {
                note(frameTimeSummary("AC9 all " + frames.size() + " updates, " + speedCharges + " charges among 8 Drowned",
                        frames));
                note(frameLimits("AC9 all " + frames.size() + " updates", frames));
                java.util.List<Double> first = frames.subList(0, SAMPLE);
                note(frameTimeSummary("AC9 first " + first.size() + " updates", first));
                note(frameLimits("AC9 first " + first.size() + " updates", first));
                int hurt = 0;
                for (Monster monster : pack) {
                    hurt += monster.getLife() < monster.getMaximumLife() ? 1 : 0;
                }
                note("AC9 Drowned hurt by the charges: " + hurt + " of " + pack.size() + "; slowest frame " + slowest);
                zone.getCombat().forceAttackRolls(null);
                phase = 8;
                game.stop();
            }
        }
    }
}
