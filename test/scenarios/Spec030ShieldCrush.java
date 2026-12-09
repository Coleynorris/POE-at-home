package scenarios;

import Exile.effects.CrushEffects;
import Exile.combat.ActiveSkill;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.combat.SupportedSkill;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 030-shield-crush:
// Shield Crush, a shield attack that sends three waves in front of the player with damage taken from the shield.
public final class Spec030ShieldCrush {
    private Spec030ShieldCrush() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("shield_crush_numbers", ShieldCrushNumbers::new);
        registry.register("shield_crush_use", ShieldCrushUse::new);
        registry.register("shield_crush_tooltip", ShieldCrushTooltip::new);
        registry.register("shield_crush_frame_time", ShieldCrushFrameTime::new);
    }

    // Spec 030: Shield Crush. The testing kit puts a Shield Crush gem and a Splintered Tower
    // Shield in the bag (StartingKit.giveTesting): the scenarios take those (and Molten Strike,
    // through MoltenScript), then empty the bag.
    abstract static class ShieldCrushScript extends MoltenScript {
        protected Item crush;
        protected Item shield;

        @Override
        protected void setUp() {
            for (Inventory.Placed placed : bag.getItems()) {
                ItemBase base = placed.item().getBase();
                if (crush == null && base == ItemBase.SHIELD_CRUSH_GEM) {
                    crush = placed.item();
                }
                if (shield == null && base == ItemBase.SPLINTERED_TOWER_SHIELD) {
                    shield = placed.item();
                }
            }
            note("the testing kit's bag held a Shield Crush gem = " + (crush != null) + " and a Splintered Tower "
                    + "Shield = " + (shield != null) + " (StartingKit.giveTesting)");
            if (crush == null) {
                crush = ItemGenerator.gem(GemType.SHIELD_CRUSH);
            }
            if (shield == null) {
                shield = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
            }
            super.setUp();
        }

        // The kit's shield in the off hand, or nothing there.
        protected void wearShield(boolean worn) {
            wear(worn ? shield : null);
        }

        protected void wear(Item offHand) {
            if (offHand == null) {
                player.getEquipment().unequip(EquipmentSlot.OFF_HAND);
            } else {
                player.getEquipment().equip(EquipmentSlot.OFF_HAND, offHand);
            }
            player.refreshSkills();
        }

        // Shield Crush in the club's first socket; the second (linked) holds this support or nothing.
        protected void socketCrush(Item support) {
            club.getSockets().get(0).setGem(crush);
            club.getSockets().get(1).setGem(support);
            player.refreshSkills();
        }

        // Mana spent by a use: the drop over one update plus what that update regenerated.
        protected double spent(double before, double after) {
            return before - after + player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT)
                    / 100 / 60;
        }

        protected static String range(double min, double max) {
            return f2(min) + "-" + f2(max);
        }
    }

    // AC1, AC2, AC3, AC7: Shield Crush's levels, its damage for several shield armours, the
    // shield requirement, and the supports.
    static class ShieldCrushNumbers extends ShieldCrushScript {
        @Override
        protected String name() {
            return "shield_crush_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                GemType type = GemType.SHIELD_CRUSH;
                int[] playerLevels = {1, 2, 4, 7, 11, 16};
                int[] mana = {7, 7, 7, 7, 8, 8};
                int[][] base = {{4, 6}, {5, 7}, {6, 9}, {8, 12}, {12, 17}, {17, 25}};
                int[][] perArmour = {{3, 5}, {3, 5}, {3, 5}, {5, 7}, {5, 7}, {5, 7}};
                int[] radius = {0, 0, 1, 1, 1, 2};
                note("AC1 Shield Crush: experience type " + GemLevels.experienceType(type) + " (T:skillgems r687 "
                        + "ItemExperienceType GemProgression1), last level " + GemLevels.lastLevel(type) + "; tags \""
                        + type.tagLine() + "\"; requires a shield = " + type.requiresShield());
                for (int level = 1; level <= 6; level++) {
                    int i = level - 1;
                    boolean equal = type.getPlayerLevelFor(level) == playerLevels[i] && type.getManaCost(level) == mana[i]
                            && type.getAttackSpeedChange(level) == 0 && type.getMinDamage(level) == base[i][0]
                            && type.getMaxDamage(level) == base[i][1] && type.getMinPerArmour(level) == perArmour[i][0]
                            && type.getMaxPerArmour(level) == perArmour[i][1] && type.getExtraRadius(level) == radius[i];
                    note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d (table %d), mana %d (table "
                                    + "%d), attack speed change %.0f (table 0), base damage %d-%d (table %d-%d), per 15 "
                                    + "armour %d-%d (table %d-%d), extra radius %d (table %d): equal = %b "
                                    + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                            level, type.getPlayerLevelFor(level), playerLevels[i], type.getManaCost(level), mana[i],
                            type.getAttackSpeedChange(level), type.getMinDamage(level), type.getMaxDamage(level),
                            base[i][0], base[i][1], type.getMinPerArmour(level), type.getMaxPerArmour(level),
                            perArmour[i][0], perArmour[i][1], type.getExtraRadius(level), radius[i], equal,
                            72026 + level, 71324 + level));
                }

                // AC2: a shield of each armour in the off hand (armour set by the test hook
                // Item.setArmour where no base rolls it), with the club and with bare hands.
                Item mainHand = club;
                double multiplier = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
                note(String.format(java.util.Locale.ROOT, "AC2 the player's melee physical damage multiplier is %.4f "
                                + "(%.0f Strength: 1%% increased per 5); the ranges below are the gem and shield's damage "
                                + "before it (and before defences), then with it", multiplier,
                        player.getStats().get(Stat.STRENGTH)));
                int[][] cases = {{1, 9, 4, 6}, {1, 14, 4, 6}, {1, 45, 13, 21}, {1, 60, 16, 26}, {4, 45, 23, 33}};
                for (int[] c : cases) {
                    crush.setGemLevelAndExperience(c[0], GemLevels.experienceFor(type, c[0]));
                    Item test = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
                    test.setArmour(c[1]);
                    wear(test);
                    StringBuilder hands = new StringBuilder();
                    boolean same = true;
                    double[] first = null;
                    for (Item hand : java.util.Arrays.asList((Item) null, mainHand)) {
                        if (hand == null) {
                            player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                        } else {
                            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, hand);
                        }
                        SkillStats stats = new ActiveSkill(crush).computeStats(player);
                        double[] now = {stats.minPhysical / multiplier, stats.maxPhysical / multiplier};
                        same &= first == null || (Math.abs(first[0] - now[0]) < 1e-9 && Math.abs(first[1] - now[1]) < 1e-9);
                        first = first == null ? now : first;
                        hands.append(String.format(java.util.Locale.ROOT, "; %s: %s (with the multiplier %s, %.3f uses/s)",
                                hand == null ? "no weapon" : hand.getName() + " (" + player.getAttackMinDamage() + "-"
                                        + player.getAttackMaxDamage() + ")", range(now[0], now[1]),
                                range(stats.minPhysical, stats.maxPhysical), stats.usesPerSecond));
                    }
                    int steps = (int) Math.floor(c[1] / 15.0);
                    int[] hook = ActiveSkill.shieldCrushRange(type, c[0], c[1]);
                    boolean expected = Math.abs(first[0] - c[2]) < 1e-9 && Math.abs(first[1] - c[3]) < 1e-9
                            && hook[0] == c[2] && hook[1] == c[3];
                    note(String.format(java.util.Locale.ROOT, "AC2 level %d gem, shield armour %d (shield's armour and "
                                    + "evasion after its own modifiers %.0f): %d steps of 15 -> %d-%d + %d x %d-%d = %d-%d "
                                    + "(expected %d-%d: %b)%s; unchanged by the main hand = %b",
                            c[0], c[1], test.getLocalArmourAndEvasion(), steps, type.getMinDamage(c[0]),
                            type.getMaxDamage(c[0]), steps, type.getMinPerArmour(c[0]), type.getMaxPerArmour(c[0]),
                            hook[0], hook[1], c[2], c[3], expected, hands, same));
                }
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, mainHand);
                crush.setGemLevelAndExperience(1, 0);
                wearShield(false);
                socketCrush(null);
                placeMouse(MOUSE_AWAY);
                note("AC2 the kit's Splintered Tower Shield rolled armour " + shield.getArmour() + " (item_bases.txt "
                        + "ShieldStr1 9-12): a level 1 gem with it deals " + java.util.Arrays.toString(
                        ActiveSkill.shieldCrushRange(type, 1, shield.getLocalArmourAndEvasion())));
            });
            // AC3: one use with no shield, then one with the shield.
            useOnce(false);
            useOnce(true);
            then(1, this::supports);
            // The capture needs at least one picture (as molten_strike_numbers): the player
            // after the uses, the numbers are in the notes.
            then(3, () -> {
                placeMouse(MOUSE_AWAY);
                FrameCapture.request("shield_crush_numbers");
            });
        }

        private void useOnce(boolean withShield) {
            double[] mana = new double[2];
            java.util.List<?>[] wavesBefore = new java.util.List<?>[1];
            then(1, () -> {
                wearShield(withShield);
                zone.getCombat().getLog().clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                wavesBefore[0] = zone.getCombat().getLog().getLastWaves();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(70, () -> {
                mana[1] = player.getMana();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), false);
            });
            then(1, () -> {
                int waves = zone.getCombat().getLog().getLastWaves() == wavesBefore[0] ? 0 : zone.getCombat().getLog().getLastWaves().size();
                note(String.format(java.util.Locale.ROOT, "AC3 %s: mana before %.3f, one update later %.3f -> spent "
                                + "%.3f (the gem's cost %d); waves created %d; requires shield = %b; line in the middle "
                                + "of the screen \"%s\"",
                        withShield ? "shield worn" : "no shield in the off hand", mana[0], mana[1],
                        spent(mana[0], mana[1]), GemType.SHIELD_CRUSH.getManaCost(1), waves, zone.getCombat().getLog().didUseNeedShield(),
                        zone.getClosedLine()));
            });
        }

        // AC7: Added Fire Damage linked in the club; which supports fit Shield Crush's tags.
        private void supports() {
            wearShield(true);
            socketCrush(null);
            SkillStats plain = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
            socketCrush(addedFire);
            Skill linked = skillOf(GemType.SHIELD_CRUSH);
            SkillStats withFire = linked.computeStats(player);
            note(String.format(java.util.Locale.ROOT, "AC7 Shield Crush linked to %s (%d%% of physical as extra fire): "
                            + "supports \"%s\"; hit %s physical + %s fire, average %.3f against %.3f unsupported (%s "
                            + "physical): higher = %b; cost %d (7 x 120%%)",
                    addedFire.getName(), (int) GemType.ADDED_FIRE_DAMAGE.getValue(addedFire.getGemLevel()),
                    linked.describeSupports(), range(withFire.minPhysical, withFire.maxPhysical),
                    range(withFire.minFire, withFire.maxFire), withFire.averageDamage(), plain.averageDamage(),
                    range(plain.minPhysical, plain.maxPhysical), withFire.averageDamage() > plain.averageDamage(),
                    withFire.shownManaCost()));
            Item area = ItemGenerator.gem(GemType.INCREASED_AREA_OF_EFFECT);
            SkillStats bigger = SupportedSkill.wrap(new ActiveSkill(crush), area).computeStats(player);
            java.util.List<SkillEffects.Wave> plainWaves = new SkillEffects().getCrush().sendWaves(0, 0, 0, plain);
            java.util.List<SkillEffects.Wave> biggerWaves = new SkillEffects().getCrush().sendWaves(0, 0, 0, bigger);
            note(String.format(java.util.Locale.ROOT, "AC7 with Increased Area of Effect: last wave reach %.1f px "
                            + "against %.1f px (x%.4f = sqrt(%.2f))",
                    biggerWaves.get(2).getReach(), plainWaves.get(2).getReach(),
                    biggerWaves.get(2).getReach() / plainWaves.get(2).getReach(), bigger.areaMultiplier));
            for (GemType support : java.util.List.of(GemType.ADDED_FIRE_DAMAGE, GemType.FASTER_ATTACKS,
                    GemType.INCREASED_AREA_OF_EFFECT, GemType.MULTIPLE_PROJECTILES, GemType.RUTHLESS)) {
                note("AC7 " + support.getDisplayName() + ": " + (support.supports(GemType.SHIELD_CRUSH.getTags())
                        ? "supported" : "not supported") + " (supports " + support.getTags() + ")");
            }
            // Levels 3 and 6 lengthen the waves.
            for (int level : new int[]{1, 3, 6}) {
                crush.setGemLevelAndExperience(level, GemLevels.experienceFor(GemType.SHIELD_CRUSH, level));
                socketCrush(null);
                SkillStats stats = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
                StringBuilder reaches = new StringBuilder();
                for (SkillEffects.Wave wave : new SkillEffects().getCrush().sendWaves(0, 0, 0, stats)) {
                    reaches.append(reaches.length() == 0 ? "" : ", ").append(f2(wave.getInner())).append('-')
                            .append(f2(wave.getReach()));
                }
                note(String.format(java.util.Locale.ROOT, "wave bands (inner-reach, px) at gem level %d (extra radius %d "
                                + "units x %.1f px): %s; arc %.0f degrees, %d updates (%.2f s) apart",
                        level, stats.extraRadiusUnits, Player.PIXELS_PER_UNIT, reaches,
                        SkillEffects.WAVE_ANGLE_DEGREES, CrushEffects.WAVE_GAP_UPDATES,
                        CrushEffects.WAVE_GAP_UPDATES / 60.0));
            }
            crush.setGemLevelAndExperience(1, 0);
            note("AttackTime of T:grantedeffectsperlevel r72027 is 800 ms; the use plays at the main hand's attack "
                    + "time as the spec asks (club " + player.getAttackTimeMillis() + " ms)");
        }
    }

    // AC4, AC5, AC9: the Marauder with a shield swipes at a line of Drowned (80, 140 and 200
    // px in front, one 140 px behind).
    static class ShieldCrushUse extends ShieldCrushScript {
        private static final int AFTER = 48;
        private static final double LIFE = 60;
        private Monster near;
        private Monster middle;
        private Monster far;
        private Monster behind;
        private java.util.List<Monster> line;
        private double standX;
        private double standY;
        private boolean watching;
        private int sinceSwipe = -1;
        private java.util.List<SkillEffects.Wave> seen;

        @Override
        protected String name() {
            return "shield_crush_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!watching) {
                return;
            }
            if (sinceSwipe < 0 && zone.getCombat().getLog().getLastWaves() != seen && zone.getCombat().countWavesShown() > 0) {
                sinceSwipe = 0;
                FrameCapture.request("shield_crush_a");
                note("shield_crush_a: the swipe frame, waves drawn = " + zone.getCombat().countWavesShown() + " of "
                        + zone.getCombat().countWaves() + " sent; life " + lives());
            } else if (sinceSwipe >= 0) {
                sinceSwipe++;
                if (sinceSwipe == CrushEffects.WAVE_GAP_UPDATES) {
                    FrameCapture.request("shield_crush_b");
                    note("shield_crush_b: " + sinceSwipe + " updates (0.15 s) after the swipe, waves drawn = "
                            + zone.getCombat().countWavesShown() + " (the second going out); life " + lives());
                } else if (sinceSwipe == AFTER) {
                    FrameCapture.request("shield_crush_c");
                    note("shield_crush_c: " + AFTER + " updates (0.8 s) after the swipe, waves left = " + zone.getCombat().countWaves()
                            + "; life " + lives());
                }
            }
        }

        @Override
        protected void script() {
            double[] before = new double[5];
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                wearShield(true);
                socketCrush(null);
                moveAwayFromSpawn();
                // Further onto the open sand, away from the Dying Exile, when that spot is open.
                if (zone.isOpenGround(player.getFeetX() + 250, player.getFeetY() + 250)) {
                    player.respawn(player.getFeetX() + 250, player.getFeetY() + 250);
                }
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] layout = {{80, 0}, {140, 0}, {200, 0}, {-140, 0}};
                double turn = openTurn(layout);
                near = addDrowned(turned(layout[0], turn)[0], turned(layout[0], turn)[1], 81, LIFE);
                middle = addDrowned(turned(layout[1], turn)[0], turned(layout[1], turn)[1], 82, LIFE);
                far = addDrowned(turned(layout[2], turn)[0], turned(layout[2], turn)[1], 83, LIFE);
                behind = addDrowned(turned(layout[3], turn)[0], turned(layout[3], turn)[1], 84, LIFE);
                line = java.util.List.of(near, middle, far, behind);
                pointAtMonster(middle);
                seen = zone.getCombat().getLog().getLastWaves();
                note(String.format(java.util.Locale.ROOT, "setup: %s (armour %d) in the off hand; club sockets %s; Shield "
                                + "Crush in skill slot %d (key %s: the skill bar's key, as the earlier skill scenarios use "
                                + "it; the bar has no mouse button binding); player at (%.0f, %.0f); standing Drowned "
                                + "(life %.0f) at %.1f, %.1f and %.1f px in front and %.1f px behind; every attack roll "
                                + "forced to hit (ZoneScene.forceAttackRolls(true))",
                        shield.getName(), shield.getArmour(), gemsOf(club), slotOf(GemType.SHIELD_CRUSH),
                        player.getSkillBar().getKeyName(slotOf(GemType.SHIELD_CRUSH)), standX, standY, LIFE,
                        distance(near), distance(middle), distance(far), distance(behind)));
            });
            then(1, () -> {
                for (int i = 0; i < 4; i++) {
                    before[i] = line.get(i).getLife();
                }
                before[4] = player.getLife();
                // Aimed now: the camera has followed the player's move of the step before.
                pointAtMonster(middle);
                watching = true;
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), false);
                // Off the monsters (the use is aimed already), so no name plate covers the shots.
                placeMouse(MOUSE_AWAY);
            });
            then(80, () -> {
            });
            then(1, () -> {
                watching = false;
                report(before);
            });
            noShield();
            otherSkills();
        }

        private void report(double[] before) {
            java.util.List<SkillEffects.Wave> waves = zone.getCombat().getLog().getLastWaves();
            StringBuilder bands = new StringBuilder();
            for (SkillEffects.Wave wave : waves) {
                bands.append(bands.length() == 0 ? "" : ", ").append("wave ").append(wave.getNumber()).append(' ')
                        .append(f2(wave.getInner())).append('-').append(f2(wave.getReach())).append(" px (hurt ")
                        .append(wave.getHurt().size()).append(')');
            }
            note("AC4 wave reaches (inner-reach): " + bands + "; arc " + SkillEffects.WAVE_ANGLE_DEGREES + " degrees, "
                    + CrushEffects.WAVE_GAP_UPDATES + " updates (0.15 s) apart");
            note(String.format(java.util.Locale.ROOT, "AC4 waves sent toward %.1f degrees; the line of Drowned in front "
                            + "lies at %.1f degrees from the player (y down)",
                    Math.toDegrees(waves.get(0).getAngle()),
                    Math.toDegrees(Math.atan2(far.getFeetY() - standY, far.getFeetX() - standX))));
            SkillStats stats = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
            int[] raw = ActiveSkill.shieldCrushRange(GemType.SHIELD_CRUSH, crush.getGemLevel(),
                    shield.getLocalArmourAndEvasion());
            String[] names = {"80 px in front", "140 px in front", "200 px in front", "140 px behind"};
            int[] expected = {2, 2, 1, 0};
            boolean allInRange = true;
            for (int i = 0; i < 4; i++) {
                Monster monster = line.get(i);
                int count = 0;
                StringBuilder hits = new StringBuilder();
                StringBuilder inWaves = new StringBuilder();
                for (SkillEffects.Wave wave : waves) {
                    if (wave.covers(monster.getFeetX(), monster.getFeetY())) {
                        inWaves.append(inWaves.length() == 0 ? "" : "+").append(wave.getNumber());
                    }
                    int at = wave.getHurt().indexOf(monster);
                    if (at >= 0) {
                        count++;
                        double hit = wave.getHits().get(at).total();
                        boolean inside = hit >= stats.minPhysical - 1e-9 && hit <= stats.maxPhysical + 1e-9;
                        allInRange &= inside;
                        hits.append(String.format(java.util.Locale.ROOT, " [wave %d: %.2f physical, inside %s = %b]",
                                wave.getNumber(), hit, range(stats.minPhysical, stats.maxPhysical), inside));
                    }
                }
                note(String.format(java.util.Locale.ROOT, "AC4/AC5 Drowned %s (%.1f px, in waves %s): hit %d time(s) "
                                + "(expected %d: %b), life %.2f -> %.2f%s",
                        names[i], distance(monster), inWaves.length() == 0 ? "none" : inWaves, count, expected[i],
                        count == expected[i], before[i], monster.getLife(), hits));
            }
            note(String.format(java.util.Locale.ROOT, "AC5 every hit inside the range = %b: the AC2 range for this shield "
                            + "(armour %d, %d steps) is %d-%d, times the player's melee physical multiplier %.4f = %s",
                    allInRange, shield.getArmour(), (int) Math.floor(shield.getLocalArmourAndEvasion() / 15), raw[0],
                    raw[1], stats.minPhysical / raw[0], range(stats.minPhysical, stats.maxPhysical)));
            note(String.format(java.util.Locale.ROOT, "AC4 player life %.2f -> %.2f: took no damage = %b",
                    before[4], player.getLife(), player.getLife() >= before[4]));
        }

        // The use refused without a shield: the line in the middle of the screen.
        private void noShield() {
            double[] mana = new double[2];
            then(1, () -> {
                player.respawn(standX, standY);
                wearShield(false);
                zone.getCombat().getLog().clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                pointAtMonster(middle);
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(1, () -> {
                mana[1] = player.getMana();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), false);
                placeMouse(MOUSE_AWAY);
            });
            then(3, () -> {
                FrameCapture.request("shield_crush_no_shield");
                note(String.format(java.util.Locale.ROOT, "shield_crush_no_shield: no shield, key pressed: requires "
                                + "shield = %b, line \"%s\", mana spent %.3f, waves going out %d, player attacking = %b",
                        zone.getCombat().getLog().didUseNeedShield(), zone.getClosedLine(), spent(mana[0], mana[1]), zone.getCombat().countWaves(),
                        player.getState() == Creature.State.ATTACK));
            });
            then(1, () -> wearShield(true));
        }

        // AC9: Heavy Strike, Ground Slam, Molten Strike and Fireball once each, from a body armour.
        private void otherSkills() {
            then(1, () -> {
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.RED,
                        SocketColour.BLUE), new boolean[]{false, false, false, false});
                vest.getSockets().get(0).setGem(heavyStrike);
                vest.getSockets().get(1).setGem(ItemGenerator.gem(GemType.GROUND_SLAM));
                vest.getSockets().get(2).setGem(molten);
                vest.getSockets().get(3).setGem(ItemGenerator.gem(GemType.FIREBALL));
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                note("AC9 vest (unlinked): " + gemsOf(vest));
            });
            for (GemType type : java.util.List.of(GemType.HEAVY_STRIKE, GemType.GROUND_SLAM, GemType.MOLTEN_STRIKE,
                    GemType.FIREBALL)) {
                double[] before = new double[4];
                then(1, () -> {
                    player.respawn(standX, standY);
                    for (int i = 0; i < 4; i++) {
                        line.get(i).refillLife();
                        before[i] = line.get(i).getLife();
                    }
                    pointAtMonster(near);
                    pressKey(game, keyOf(type), true);
                });
                then(70, () -> pressKey(game, keyOf(type), false));
                then(1, () -> {
                    StringBuilder lost = new StringBuilder();
                    int hurt = 0;
                    for (int i = 0; i < 4; i++) {
                        double amount = before[i] - line.get(i).getLife();
                        hurt += amount > 0 ? 1 : 0;
                        lost.append(i == 0 ? "" : ", ").append(f2(amount));
                    }
                    SkillStats stats = skillOf(type).computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "AC9 %s once (slot %d, hit %.2f-%.2f): life lost by the "
                                    + "Drowned at 80, 140, 200 px in front and 140 behind: %s -> %d monster(s) hurt",
                            type.getDisplayName(), slotOf(type), stats.minPhysical + stats.minFire,
                            stats.maxPhysical + stats.maxFire, lost, hurt));
                });
            }
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private String lives() {
            return "front 80 " + f2(near.getLife()) + ", front 140 " + f2(middle.getLife()) + ", front 200 "
                    + f2(far.getLife()) + ", behind 140 " + f2(behind.getLife()) + " of " + f2(LIFE);
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - standX, monster.getFeetY() - standY);
        }
    }

    // AC6: the gem's tooltip in the open inventory, without and with the shield worn.
    static class ShieldCrushTooltip extends ShieldCrushScript {
        @Override
        protected String name() {
            return "shield_crush_tooltip";
        }

        @Override
        protected void script() {
            then(1, () -> {
                wearShield(false);
                put(crush, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> shoot("shield_crush_tooltip"));
            then(1, () -> wearShield(true));
            then(3, () -> shoot("shield_crush_tooltip_b"));
        }

        private void shoot(String shot) {
            FrameCapture.request(shot);
            note("AC6 " + shot + ": shield worn = " + player.hasShield() + ", inventory open = " + panel.isOpen()
                    + ", mouse on the gem = " + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == crush)
                    + "; tooltip lines: " + ItemTooltip.textOf(crush, player) + "; red lines: "
                    + ItemTooltip.warningsOf(crush, player) + "; picture poe/gems/" + GemType.SHIELD_CRUSH.getPicture()
                    + ".png (cut from Art/2DItems/Gems/ShieldCrush.dds), skill icon poe/skills/"
                    + GemType.SHIELD_CRUSH.getPicture() + ".png (Art/2DArt/SkillIcons/ShieldCrush.dds)");
        }
    }

    // AC8: Shield Crush held down at a pack of ten Drowned for 300 updates.
    static class ShieldCrushFrameTime extends ShieldCrushScript {
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int wavesSent;
        private int hits;
        private java.util.List<SkillEffects.Wave> lastSeen;

        @Override
        protected String name() {
            return "shield_crush_frame_time";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting) {
                return;
            }
            boolean attacking = player.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                uses++;
            }
            wasAttacking = attacking;
            if (zone.getCombat().getLog().getLastWaves() != lastSeen) {
                if (lastSeen != null) {
                    for (SkillEffects.Wave wave : lastSeen) {
                        hits += wave.getHurt().size();
                    }
                }
                lastSeen = zone.getCombat().getLog().getLastWaves();
                wavesSent += lastSeen.size();
            }
        }

        @Override
        protected void script() {
            java.util.List<Monster> pack = new java.util.ArrayList<>();
            then(1, () -> {
                hitsAndMana();
                wearShield(true);
                socketCrush(null);
                moveAwayFromSpawn();
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{95 + (i / 5) * 60, (i % 5 - 2) * 45};
                }
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    pack.add(addDrowned(at[0], at[1], 90 + i, 100000));
                }
                lastSeen = zone.getCombat().getLog().getLastWaves();
                note("setup: ten standing Drowned 95 to 155 px in front of the player (life 100 000 so none dies); "
                        + "Shield Crush in slot " + slotOf(GemType.SHIELD_CRUSH) + " with the shield worn, its key held "
                        + "down for the whole measure");
            });
            then(5, () -> {
                // Aimed once the camera has followed the player's move.
                pointAtMonster(pack.get(2));
                counting = true;
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(20, () -> FrameCapture.request("shield_crush_frame_time"));
            measureFrames("Shield Crush every attack time at ten Drowned, " + SAMPLE + " updates");
            then(1, () -> {
                counting = false;
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), false);
                double weapon = player.getAttackTimeMillis() * 60 / 1000.0;
                note(String.format(java.util.Locale.ROOT, "AC8 uses while measured (with the 20 updates before): %d, "
                                + "expected about %d / %.1f = %.1f (one every attack time); waves sent %d, monster hits "
                                + "by the finished uses %d",
                        uses, SAMPLE + 23, weapon, (SAMPLE + 23) / weapon, wavesSent, hits));
            });
        }
    }
}
