package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Defences;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.SupportedSkill;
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
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 052-ground-slam-rows:
// Ground Slam uses its game rows: closer enemies take more damage, bigger stun chance, weapon restriction.
public final class Spec052GroundSlamRows {
    private Spec052GroundSlamRows() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("ground_slam_numbers", GroundSlamNumbers::new);
        registry.register("ground_slam_use", GroundSlamUse::new);
    }

    // AC1-AC6: the six levels, the wedge radius, the close-target damage, the stun chances, the
    // weapon check, and the tooltip at levels 1 and 4.
    static class GroundSlamNumbers extends GroundSlamScript {
        @Override
        protected String name() {
            return "ground_slam_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                levels();
                radius();
                closeTargets();
                stun();
            });
            // The tooltips first (the gem in the bag), before any refused use puts its line on the screen.
            then(1, () -> {
                put(slam, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> shoot("ground_slam_tooltip"));
            then(1, () -> setSlamLevel(4));
            then(3, () -> shoot("ground_slam_tooltip_l4"));
            // The red weapon line in the tooltip, with the sword in the main hand.
            then(1, () -> {
                setSlamLevel(1);
                wield(sword);
            });
            then(3, () -> shoot("ground_slam_tooltip_sword"));
            then(1, () -> {
                wield(club);
                bag.remove(slam);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            weaponCheck(club, "Driftwood Club (One Hand Mace)");
            weaponCheck(null, "unarmed");
            weaponCheck(sword, "Rusted Sword (One Hand Sword)");
            then(1, () -> wield(club));
        }

        private void levels() {
            GemType type = GemType.GROUND_SLAM;
            int[] mana = {6, 6, 6, 7, 7, 7};
            int[] playerLevels = {1, 2, 4, 7, 11, 16};
            int[] effectiveness = {3230, 3880, 4580, 5350, 6180, 7100};
            int[] radius = {0, 1, 1, 2, 2, 3};
            int[] close = {40, 40, 41, 41, 42, 42};
            note("AC1 Ground Slam: tags \"" + type.tagLine() + "\", experience type " + GemLevels.experienceType(type)
                    + ", last level " + GemLevels.lastLevel(type));
            for (int level = 1; level <= 6; level++) {
                int i = level - 1;
                long table = Math.round((type.getEffectiveness(level) - 100) * 100);
                boolean equal = type.getManaCost(level) == mana[i] && type.getAttackSpeedChange(level) == -10
                        && type.getPlayerLevelFor(level) == playerLevels[i] && table == effectiveness[i]
                        && type.getExtraRadius(level) == radius[i] && type.getCloseTargetBonus(level) == close[i];
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: mana %d / attack speed %.0f%% / player level %d "
                                + "/ damage effectiveness %d (%.1f%% of base) / extra radius %d units / close-target bonus "
                                + "%d%% -> %d/%.0f/%d/%d/%d/%d (rows %d/-10/%d/%d/%d/%d): equal = %b "
                                + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                        level, type.getManaCost(level), type.getAttackSpeedChange(level), type.getPlayerLevelFor(level),
                        table, type.getEffectiveness(level), type.getExtraRadius(level), type.getCloseTargetBonus(level),
                        type.getManaCost(level), type.getAttackSpeedChange(level), type.getPlayerLevelFor(level), table,
                        type.getExtraRadius(level), type.getCloseTargetBonus(level), mana[i], playerLevels[i],
                        effectiveness[i], radius[i], close[i], equal, 55845 + level, 55307 + level));
            }
        }

        private void radius() {
            for (int level : new int[]{1, 3, 6}) {
                setSlamLevel(level);
                SkillStats stats = slamStats();
                double radius = PlayerCombat.slamRadius(stats);
                note(String.format(java.util.Locale.ROOT, "AC2 level %d: wedge radius %.0f px (%.2f = %.0f + %d units x "
                                + "%.1f px)", level, radius, radius, PlayerCombat.SLAM_RADIUS, stats.extraRadiusUnits,
                        Player.PIXELS_PER_UNIT));
            }
            setSlamLevel(1);
            Item area = ItemGenerator.gem(GemType.INCREASED_AREA_OF_EFFECT);
            SkillStats bigger = SupportedSkill.wrap(new ActiveSkill(slam), area).computeStats(player);
            double radius = PlayerCombat.slamRadius(bigger);
            note(String.format(java.util.Locale.ROOT, "AC2 level 1 with Increased Area of Effect linked (area x%.2f): "
                            + "wedge radius %.0f px (%.2f = 230 x sqrt(%.2f))", bigger.areaMultiplier, radius, radius,
                    bigger.areaMultiplier));
        }

        private void closeTargets() {
            SkillStats stats = slamStats();
            double radius = PlayerCombat.slamRadius(stats);
            Damage rolled = Damage.physical(10);
            double[] after = new double[3];
            int i = 0;
            for (double share : new double[]{0, 0.5, 1}) {
                double distance = share * radius;
                after[i] = rolled.times(stats.closeTargetMultiplier(distance, radius)).total();
                note(String.format(java.util.Locale.ROOT, "AC3 level 1, a hit rolled at %.1f, monster %.0f%% of the "
                                + "radius away (%.1f of %.1f px): multiplier %.3f -> damage %.1f",
                        rolled.total(), share * 100, distance, radius, stats.closeTargetMultiplier(distance, radius),
                        after[i]));
                i++;
            }
            note("AC3 closer = more damage = " + (after[0] > after[1] && after[1] > after[2]) + " (bonus "
                    + stats.closeTargetBonus + "% at the feet, straight-line fall-off to 0 at the edge: unverified)");
        }

        private void stun() {
            Monster drowned = new StandingMonster(player.getFeetX(), player.getFeetY(), 1);
            zone.prepare(drowned);
            double life = drowned.getMaximumLife();
            SkillStats stats = slamStats();
            for (double damage : new double[]{5, 1}) {
                double plain = Defences.stunChance(damage, life);
                double slammed = Defences.stunChance(damage, life, stats.stunThresholdReduction);
                note(String.format(java.util.Locale.ROOT, "AC4 a %.0f damage hit on a level %d Drowned (%.0f life): "
                                + "plain strike %.1f%%, Ground Slam (stun threshold reduced by %.0f%%: life x %.2f) %.1f%%; "
                                + "ratio %s; neither above 100%% = %b",
                        damage, drowned.getLevel(), life, plain * 100, stats.stunThresholdReduction,
                        1 - stats.stunThresholdReduction / 100, slammed * 100,
                        plain > 0 ? String.format(java.util.Locale.ROOT, "%.3f (1 / 0.75 = 1.333)", slammed / plain)
                                : "- (both 0: at or below the 20% minimum)", plain <= 1 && slammed <= 1));
            }
            SkillStats strike = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
            note("AC4 Heavy Strike's stun threshold reduction = " + strike.stunThresholdReduction
                    + " (other skills unchanged)");
        }

        // One use through the skill bar key with this main hand: allowed or refused, and the mana.
        private void weaponCheck(Item weapon, String label) {
            double[] mana = new double[2];
            boolean[] wasAttacking = new boolean[1];
            then(1, () -> {
                hitsAndMana();
                normalMana();
                wield(weapon);
                wearSlamVest();
                player.respawn(player.getFeetX(), player.getFeetY());
                zone.getCombat().getLog().clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                placeMouse(MOUSE_AWAY);
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(1, () -> {
                mana[1] = player.getMana();
                wasAttacking[0] = player.getState() == Creature.State.ATTACK;
                pressKey(game, keyOf(GemType.GROUND_SLAM), false);
            });
            then(60, () -> {
                boolean refused = zone.getCombat().getLog().didUseRefuseWeapon();
                note(String.format(java.util.Locale.ROOT, "AC5 %s: weapon class \"%s\", allowed = %b; key pressed -> "
                                + "%s; mana before %.3f, one update later %.3f (spent %.3f, the cost is %d)%s; attacking = %b%s",
                        label, player.getWeaponClass(), GemType.GROUND_SLAM.allowsWeaponClass(player.getWeaponClass()),
                        refused ? "refused" : "used", mana[0], mana[1], spent(mana[0], mana[1]),
                        GemType.GROUND_SLAM.getManaCost(1),
                        refused ? ", mana before = mana after = " + (Math.abs(mana[0] - mana[1]) < 0.05) : "",
                        wasAttacking[0], refused ? "; refusal line \"" + zone.getClosedLine() + "\"" : ""));
            });
        }

        private double spent(double before, double after) {
            return before - after + player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT)
                    / 100 / 60;
        }

        private void shoot(String shot) {
            FrameCapture.request(shot);
            note("AC6 " + shot + ": " + gem(slam) + ", main hand " + player.getWeaponClass() + ", mouse on the gem = "
                    + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == slam) + "; tooltip lines: "
                    + ItemTooltip.textOf(slam, player) + "; red lines: " + ItemTooltip.warningsOf(slam, player));
        }
    }

    // AC7-AC9: one use at three Drowned in the wedge and one behind, ten uses at eight Drowned
    // for the frame times, then the use refused with a sword.
    static class GroundSlamUse extends GroundSlamScript {
        private java.util.List<Monster> line;
        private double standX;
        private double standY;
        private boolean watching;
        private java.util.List<PlayerCombat.Slammed> seen;
        private java.util.List<Double> frames;
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int slamsSeen;
        private final java.util.Set<Monster> flinched = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "ground_slam_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watching && zone.getCombat().getLog().getLastSlammed() != seen) {
                watching = false;
                seen = zone.getCombat().getLog().getLastSlammed();
                FrameCapture.request("ground_slam_use");
                for (Monster monster : line) {
                    if (monster.getState() == Creature.State.FLINCH) {
                        flinched.add(monster);
                    }
                }
                note("ground_slam_use: the update of the slam (the wedge's flash starts), monsters in the wedge "
                        + seen.size() + ", flinching now " + flinched.size());
            }
            if (counting) {
                frames.add(game.getLastFrameMillis());
                boolean attacking = player.getState() == Creature.State.ATTACK;
                if (attacking && !wasAttacking) {
                    uses++;
                }
                wasAttacking = attacking;
                if (zone.getCombat().getLog().getLastSlammed() != seen) {
                    seen = zone.getCombat().getLog().getLastSlammed();
                    slamsSeen++;
                }
            }
        }

        @Override
        protected void script() {
            double[] before = new double[4];
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                wearSlamVest();
                moveAwayFromSpawn();
                if (zone.isOpenGround(player.getFeetX() + 250, player.getFeetY() + 250)) {
                    player.respawn(player.getFeetX() + 250, player.getFeetY() + 250);
                }
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] layout = {{60, 0}, {140, 0}, {210, 0}, {-140, 0}};
                double turn = openTurn(layout);
                line = new java.util.ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    double[] at = turned(layout[i], turn);
                    line.add(addDrowned(at[0], at[1], 120 + i, drownedLife()));
                }
                seen = zone.getCombat().getLog().getLastSlammed();
                note(String.format(java.util.Locale.ROOT, "setup: %s in the main hand (class %s), a Plate Vest holding %s "
                                + "(skill slot %d, key %s: the bar has no mouse button binding); player at (%.0f, %.0f); "
                                + "standing Drowned (their own life %.0f, they never attack) at %.1f, %.1f, %.1f px in front and "
                                + "%.1f px behind; attack rolls forced to hit; wedge radius %.0f px, half angle 40 degrees",
                        club.getName(), player.getWeaponClass(), gem(slam), slotOf(GemType.GROUND_SLAM),
                        player.getSkillBar().getKeyName(slotOf(GemType.GROUND_SLAM)), standX, standY, drownedLife(),
                        distance(line.get(0)), distance(line.get(1)), distance(line.get(2)), distance(line.get(3)),
                        PlayerCombat.slamRadius(slamStats())));
            });
            then(1, () -> {
                for (int i = 0; i < 4; i++) {
                    before[i] = line.get(i).getLife();
                }
                zone.getCombat().seedDamageRandom(52);
                pointAtMonster(line.get(1));
                watching = true;
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.GROUND_SLAM), false);
                placeMouse(MOUSE_AWAY);
            });
            then(70, () -> {
            });
            then(1, () -> report(before));
            tenUses();
            withSword();
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private void report(double[] before) {
            String[] names = {"60 px in front", "140 px in front", "210 px in front", "140 px behind"};
            SkillStats stats = slamStats();
            double radius = PlayerCombat.slamRadius(stats);
            double[] taken = new double[4];
            for (int i = 0; i < 4; i++) {
                Monster monster = line.get(i);
                PlayerCombat.Slammed entry = null;
                for (PlayerCombat.Slammed slammed : seen) {
                    if (slammed.monster() == monster) {
                        entry = slammed;
                    }
                }
                taken[i] = before[i] - monster.getLife();
                note(String.format(java.util.Locale.ROOT, "AC7 Drowned %s: distance %.1f px, hit = %b%s, damage taken "
                                + "%.2f (life %.2f -> %.2f), stunned (flinching) after the hit = %b",
                        names[i], distance(monster), entry != null && entry.hit() != null,
                        entry == null || entry.hit() == null ? "" : String.format(java.util.Locale.ROOT,
                                " (rolled %.2f x %.3f close-target multiplier = %.2f)", entry.rolled().total(),
                                stats.closeTargetMultiplier(entry.distance(), radius), entry.hit().total()),
                        taken[i], before[i], monster.getLife(), flinched.contains(monster)));
            }
            note(String.format(java.util.Locale.ROOT, "AC7 the three in front hit = %b, damage growing as they get "
                            + "closer = %b, the one behind hit = %b",
                    taken[0] > 0 && taken[1] > 0 && taken[2] > 0, taken[0] > taken[1] && taken[1] > taken[2],
                    taken[3] > 0));
        }

        // AC9: the key held until ten uses have gone off at eight Drowned, every frame time kept.
        private void tenUses() {
            then(1, () -> {
                for (Monster monster : line) {
                    zone.getInstance().removeMonstersNowIf(m -> m == monster);
                }
                player.respawn(standX, standY);
                double[][] layout = new double[8][];
                for (int i = 0; i < 8; i++) {
                    layout[i] = new double[]{80 + (i / 4) * 70, (i % 4 - 1.5) * 40};
                }
                double turn = openTurn(layout);
                line = new java.util.ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    double[] at = turned(layout[i], turn);
                    line.add(addDrowned(at[0], at[1], 130 + i, 100000));
                }
            });
            then(5, () -> {
            });
            // Held long enough for ten uses (about 1.3 a second with the club) and 300 updates.
            then(SAMPLE + 200, () -> {
                pointAtMonster(line.get(1));
                frames = new java.util.ArrayList<>();
                uses = 0;
                slamsSeen = 0;
                wasAttacking = false;
                seen = zone.getCombat().getLog().getLastSlammed();
                counting = true;
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(1, () -> {
                counting = false;
                pressKey(game, keyOf(GemType.GROUND_SLAM), false);
                java.util.List<Double> measured = frames.subList(1, frames.size());
                note(String.format(java.util.Locale.ROOT, "AC9 key held %d updates at eight Drowned (life 100 000): "
                                + "uses started %d, slams landed %d (ten or more = %b)",
                        frames.size(), uses, slamsSeen, slamsSeen >= 10));
                note(frameTimeSummary("AC9 Ground Slam held at eight Drowned", measured));
                note(frameLimits("AC9 Ground Slam held at eight Drowned", measured));
                note(frameLimits("AC9 first 300 updates", measured.subList(0, Math.min(SAMPLE, measured.size()))));
            });
        }

        // AC8: the sword in the main hand, the key pressed with the mouse on a Drowned in reach.
        private void withSword() {
            double[] mana = new double[2];
            int[] swings = new int[2];
            Monster[] target = new Monster[1];
            then(5, () -> {
                // One Drowned 60 px in front, inside the sword's reach.
                zone.getInstance().removeMonstersNowIf(m -> line.contains(m));
                player.respawn(standX, standY);
                double[][] layout = {{60, 0}};
                double[] at = turned(layout[0], openTurn(layout));
                target[0] = addDrowned(at[0], at[1], 140, drownedLife());
                line = java.util.List.of(target[0]);
                normalMana();
                wield(sword);
            });
            then(1, () -> {
                zone.getCombat().getLog().clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                swings[0] = zone.getCombat().getLog().getSwingCount();
                pointAtMonster(target[0]);
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(29, () -> mana[1] = player.getMana());
            then(1, () -> pressKey(game, keyOf(GemType.GROUND_SLAM), false));
            then(1, () -> {
                FrameCapture.request("ground_slam_use_sword");
                note(String.format(java.util.Locale.ROOT, "AC8 the key was held 30 updates; mana at the shot %.3f (only "
                        + "regeneration since: %.3f a second)", player.getMana(),
                        player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100));
                note(String.format(java.util.Locale.ROOT, "AC8 ground_slam_use_sword: main hand %s (%s), Drowned %.1f "
                                + "px away (reach %.0f px), mouse on it; key pressed: refused = %b, attacking now = %b, plain swings %d; "
                                + "mana before %.3f, one update later %.3f: mana before = mana after = %b; line \"%s\"",
                        sword.getName(), player.getWeaponClass(), distance(line.get(0)), player.getReach(),
                        zone.getCombat().getLog().didUseRefuseWeapon(), player.getState() == Creature.State.ATTACK,
                        zone.getCombat().getLog().getSwingCount() - swings[0], mana[0], mana[1], Math.abs(mana[0] - mana[1]) < 0.05,
                        zone.getClosedLine()));
            });
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - standX, monster.getFeetY() - standY);
        }
    }
}
