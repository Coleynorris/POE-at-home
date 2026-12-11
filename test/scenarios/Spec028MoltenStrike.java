package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.effects.MoltenEffects;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.combat.SupportedSkill;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 028-molten-strike:
// Molten Strike, a strike that turns part of its damage to fire and throws balls of magma around its target.
public final class Spec028MoltenStrike {
    private Spec028MoltenStrike() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("molten_strike_numbers", MoltenStrikeNumbers::new);
        registry.register("molten_strike_use", MoltenStrikeUse::new);
        registry.register("molten_strike_tooltip", MoltenStrikeTooltip::new);
        registry.register("molten_strike_frame_time", MoltenStrikeFrameTime::new);
    }

    // AC1, AC2, AC5, AC7: Molten Strike's levels, damage against Heavy Strike, the fire split,
    // fire resistance, and a support.
    static class MoltenStrikeNumbers extends MoltenScript {
        @Override
        protected String name() {
            return "molten_strike_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                GemType type = GemType.MOLTEN_STRIKE;
                int[] playerLevels = {1, 2, 4, 7, 11, 16};
                int[] mana = {6, 6, 6, 6, 6, 7};
                int[] table = {2650, 3240, 3890, 4600, 5370, 6200};
                double[] percent = {126.5, 132.4, 138.9, 146.0, 153.7, 162.0};
                note("AC1 Molten Strike: experience type " + GemLevels.experienceType(type) + " (expected GemProgression1), "
                        + "last level " + GemLevels.lastLevel(type) + "; tags \"" + type.tagLine() + "\"");
                for (int level = 1; level <= 6; level++) {
                    GemLevels.Row row = GemLevels.row(type, level);
                    int i = level - 1;
                    long read = Math.round((row.effectiveness() - 100) * 100);
                    boolean equal = type.getPlayerLevelFor(level) == playerLevels[i] && type.getManaCost(level) == mana[i]
                            && Math.abs(type.getEffectiveness(level) - percent[i]) < 1e-9
                            && type.getAttackSpeedChange(level) == 0 && read == table[i];
                    note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d (table %d), mana %d (table %d), "
                                    + "effectiveness %.1f%% (table DamageEffectiveness %d, read %d: 100 + %d / 100 = %.1f%%), "
                                    + "attack speed change %.0f%% (table 0): equal = %b (T:grantedeffectsperlevel r%d, "
                                    + "T:grantedeffectstatsetsperlevel r%d)",
                            level, type.getPlayerLevelFor(level), playerLevels[i], type.getManaCost(level), mana[i],
                            type.getEffectiveness(level), table[i], read, table[i], percent[i],
                            type.getAttackSpeedChange(level), equal, 15127 + level, 14997 + level));
                }
                molten.setGemLevelAndExperience(3, GemLevels.experienceFor(type, 3));
                java.util.List<String> lines = type.describe(molten.getGemLevel());
                note("AC1 tooltip lines of a level 3 gem: " + lines + "; \"Level: 3\" shown = " + lines.contains("Level: 3")
                        + ", \"Attack Damage: 138.9% of Base\" shown = " + lines.contains("Attack Damage: 138.9% of Base"));
                molten.setGemLevelAndExperience(1, 0);

                // AC2: the same club, no supports.
                heavyStrike.setGemLevelAndExperience(1, 0);
                SkillStats strike = new ActiveSkill(molten).computeStats(player);
                SkillStats heavy = new ActiveSkill(heavyStrike).computeStats(player);
                double ratio = strike.averageDamage() / heavy.averageDamage();
                note(String.format(java.util.Locale.ROOT, "AC2 weapon %s (%d-%d physical, attack time %d ms), no "
                                + "supports, before defences (SkillStats): Molten Strike level 1 %.3f-%.3f, average %.3f, "
                                + "%.3f uses/s; Heavy Strike level 1 %.3f-%.3f, average %.3f, %.3f uses/s; ratio %.4f, "
                                + "expected 126.5 / 224.3 = %.4f, within 1%% = %b",
                        club.getName(), player.getAttackMinDamage(), player.getAttackMaxDamage(),
                        player.getAttackTimeMillis(), strike.minPhysical + strike.minFire,
                        strike.maxPhysical + strike.maxFire, strike.averageDamage(), strike.usesPerSecond,
                        heavy.minPhysical, heavy.maxPhysical, heavy.averageDamage(), heavy.usesPerSecond, ratio,
                        126.5 / 224.3, Math.abs(ratio / (126.5 / 224.3) - 1) < 0.01));
                java.util.Random rolls = new java.util.Random(28);
                double physical = 0;
                double fire = 0;
                double worst = 0;
                for (int i = 0; i < 200; i++) {
                    Damage hit = strike.rollHit(rolls);
                    physical += hit.physical();
                    fire += hit.fire();
                    worst = Math.max(worst, Math.abs(hit.physical() / hit.total() - 0.4));
                }
                double physicalShare = physical / (physical + fire);
                note(String.format(java.util.Locale.ROOT, "AC2 split over 200 rolled hits (SkillStats.rollHit): physical "
                                + "share %.4f (target 0.40, within 0.01 = %b), fire share %.4f (target 0.60, within 0.01 = %b); "
                                + "largest gap of one hit from 0.40: %.6f; skill_physical_damage_%%_to_convert_to_fire = %d "
                                + "(T:grantedeffectstatsets r3773)",
                        physicalShare, Math.abs(physicalShare - 0.4) < 0.01, 1 - physicalShare,
                        Math.abs(1 - physicalShare - 0.6) < 0.01, worst, GemType.MOLTEN_STRIKE_FIRE_CONVERSION));

                // AC5: one hit on a Drowned with 50 % fire resistance, then 0 %.
                Monster target = placeBeside(zone, player, new StandingMonster(0, 0, 51), 0, 90);
                target.setMaximumLife(100000);
                target.refillLife();
                Damage hit = strike.rollHit(new java.util.Random(5));
                note(String.format(java.util.Locale.ROOT, "AC5 one rolled hit: %.3f physical (%.3f of the hit) + %.3f fire "
                                + "(%.3f) = %.3f; the Drowned (%s) has armour %.0f, fire resistance %.0f%% in this build",
                        hit.physical(), hit.physical() / hit.total(), hit.fire(), hit.fire() / hit.total(), hit.total(),
                        target.getName(), target.getArmour(), target.getResistances()[0]));
                for (double resistance : new double[]{50, 0}) {
                    target.setFireResistance(resistance);
                    target.refillLife();
                    double before = target.getLife();
                    target.takeHit(hit, new java.util.Random(1));
                    double lost = before - target.getLife();
                    double physicalAfter = target.afterDefences(new Damage(hit.physical(), 0, 0, 0));
                    double fireAfter = target.afterDefences(new Damage(0, hit.fire(), 0, 0));
                    note(String.format(java.util.Locale.ROOT, "AC5 fire resistance %.0f%%: life lost %.3f = physical part "
                                    + "%.3f (of %.3f: x%.4f, armour only) + fire part %.3f (of %.3f: x%.4f, expected x%.2f = %b); "
                                    + "whole hit equals the unresisted roll %.3f = %b",
                            resistance, lost, physicalAfter, hit.physical(), physicalAfter / hit.physical(), fireAfter,
                            hit.fire(), fireAfter / hit.fire(), 1 - resistance / 100,
                            Math.abs(fireAfter / hit.fire() - (1 - resistance / 100)) < 1e-9, hit.total(),
                            Math.abs(lost - hit.total()) < 1e-9));
                }
                zone.getInstance().removeMonstersNowIf(monster -> monster == target);

                // AC7: Added Fire Damage linked in the club (red socket), and Increased Area of
                // Effect (blue: logged from the skill's numbers) for the ball radius.
                socketMolten(addedFire);
                Skill linked = skillOf(GemType.MOLTEN_STRIKE);
                SkillStats withFire = linked.computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC7 Molten Strike linked to %s (level %d: %d%% of physical "
                                + "damage as extra fire, T:grantedeffectstatsetsperlevel r4697): supports \"%s\", average %.3f "
                                + "per use against %.3f unsupported (x%.4f; the extra fire counts the physical damage before "
                                + "its conversion, as in the game: x1.25 expected), higher = %b; cost %d (6 x 120%%)",
                        addedFire.getName(), addedFire.getGemLevel(), (int) GemType.ADDED_FIRE_DAMAGE.getValue(1),
                        linked.describeSupports(), withFire.averageDamage(), strike.averageDamage(),
                        withFire.averageDamage() / strike.averageDamage(), withFire.averageDamage() > strike.averageDamage(),
                        withFire.shownManaCost()));
                Item area = ItemGenerator.gem(GemType.INCREASED_AREA_OF_EFFECT);
                SkillStats bigger = SupportedSkill.wrap(new ActiveSkill(molten), area).computeStats(player);
                SkillEffects effects = new SkillEffects();
                ZoneMap map = zone.getInstance().getMap();
                double factor = 1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0;
                MoltenEffects.MagmaBall plainBall = effects.getMolten().throwBalls(player.getFeetX(), player.getFeetY(), 1, strike,
                        factor, map).get(0);
                double plainRadius = plainBall.getRadius();
                double biggerRadius = effects.getMolten().throwBalls(player.getFeetX(), player.getFeetY(), 1, bigger, factor, map)
                        .get(0).getRadius();
                note(String.format(java.util.Locale.ROOT, "AC7 Molten Strike with Increased Area of Effect (%d%% increased "
                                + "area): area multiplier %.2f, ball radius %.2f px against %.2f px unsupported (x%.4f = "
                                + "sqrt(%.2f) = %.4f), larger = %b; outer landing radius %.2f px against %.2f px (the inner "
                                + "one stays %.2f px)",
                        (int) GemType.INCREASED_AREA_OF_EFFECT.getValue(1), bigger.areaMultiplier, biggerRadius,
                        plainRadius, biggerRadius / plainRadius, bigger.areaMultiplier, Math.sqrt(bigger.areaMultiplier),
                        biggerRadius > plainRadius, MoltenEffects.outerLandingRadius(bigger.areaMultiplier),
                        MoltenEffects.outerLandingRadius(1), MoltenEffects.BALL_MIN_DISTANCE));
                SkillStats ball = plainBall.getStats();
                note(String.format(java.util.Locale.ROOT, "ball hit against strike hit (level 1, no supports): ball %.3f-%.3f "
                                + "(average %.3f), strike %.3f-%.3f (average %.3f): ratio %.4f (%d%% less, the wiki's 3.7.0 "
                                + "change; the tables have no such stat); the ball keeps the 60/40 split: physical to fire %.0f%%",
                        ball.minPhysical + ball.minFire, ball.maxPhysical + ball.maxFire, ball.averageDamage(),
                        strike.minPhysical + strike.minFire, strike.maxPhysical + strike.maxFire, strike.averageDamage(),
                        ball.averageDamage() / strike.averageDamage(), GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE,
                        ball.physicalToFire));
                note(String.format(java.util.Locale.ROOT, "ball geometry: inner landing radius %.1f px (17.5 units), outer %.1f "
                                + "px (32.5 units, spec 124), burst radius %.1f px (9 units), arc %.0f degrees, at %.1f px per unit "
                                + "(Player.PIXELS_PER_UNIT)", MoltenEffects.BALL_MIN_DISTANCE, MoltenEffects.BALL_MAX_DISTANCE,
                        MoltenEffects.BALL_RADIUS, MoltenEffects.BALL_ARC_DEGREES, Player.PIXELS_PER_UNIT));
                placeMouse(MOUSE_AWAY);
            });
            then(3, () -> FrameCapture.request("molten_strike_numbers"));
        }
    }

    // AC3, AC4, AC9: the Marauder strikes a Drowned 100 px away with two more beside it.
    static class MoltenStrikeUse extends MoltenScript {
        // Updates from the strike to the other shots: in flight (0.2 s), 0.1 s after the balls
        // land (they land at 0.4 s), and 0.8 s.
        private static final int IN_FLIGHT = 12;
        private static final int LANDED = MoltenEffects.BALL_FLIGHT_UPDATES + 6;
        private static final int AFTER = 48;
        private static final int REPEATS = 20;
        // Enough for a strike (about 10) and four balls (about 5 each) without dying.
        private static final double LIFE = 60;
        // The landing points are random; a fixed seed makes the run repeatable.
        private static final long SEED = 28;
        private Monster struck;
        private Monster left;
        private Monster right;
        private double standX;
        private double standY;
        // Shots of the first use: -1 before the strike, then updates since it.
        private int sinceStrike = -1;
        private boolean watching;
        private int attackUpdates;
        private int othersHurtUses;
        private int struckHurtUses;
        private int struckHurtBalls;
        private boolean playerHurt;
        // The struck Drowned's life just after the strike of the first use.
        private double lifeAtStrike;

        @Override
        protected String name() {
            return "molten_strike_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!watching) {
                return;
            }
            if (player.getState() == Creature.State.ATTACK) {
                attackUpdates++;
            }
            if (sinceStrike < 0 && zone.getCombat().countMagmaBallsInFlight() > 0) {
                sinceStrike = 0;
                lifeAtStrike = struck.getLife();
                FrameCapture.request("molten_strike_a");
                note("molten_strike_a: the strike frame (balls just thrown: " + zone.getCombat().countMagmaBallsInFlight()
                        + "; fire splash on the struck one: fire bursts drawn = " + zone.getCombat().countFireBursts()
                        + "; struck life " + f2(struck.getLife()) + " / " + f2(struck.getMaximumLife()) + ")");
            } else if (sinceStrike >= 0) {
                sinceStrike++;
                if (sinceStrike == IN_FLIGHT) {
                    FrameCapture.request("molten_strike_b");
                    note("molten_strike_b: " + IN_FLIGHT + " updates (0.2 s) after the strike, balls in the air = "
                            + zone.getCombat().countMagmaBallsInFlight());
                } else if (sinceStrike == LANDED) {
                    FrameCapture.request("molten_strike_landing");
                    note("molten_strike_landing: " + LANDED + " updates after the strike (0.1 s after the balls landed), "
                            + "balls in the air = " + zone.getCombat().countMagmaBallsInFlight() + ", fire bursts on the ground = "
                            + zone.getCombat().countFireBursts() + "; life " + lives());
                } else if (sinceStrike == AFTER) {
                    FrameCapture.request("molten_strike_c");
                    note("molten_strike_c: " + AFTER + " updates (0.8 s) after the strike, balls in the air = "
                            + zone.getCombat().countMagmaBallsInFlight() + "; life " + lives() + "; struck one " + f2(lifeAtStrike)
                            + " right after the strike, lower now = " + (struck.getLife() < lifeAtStrike));
                }
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                socketMolten(null);
                moveAwayFromSpawn();
                zone.getCombat().seedSkillEffects(SEED);
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] layout = {{100, 0}, {170, -50}, {170, 50}};
                double turn = openTurn(layout);
                double[] a = turned(layout[0], turn);
                double[] b = turned(layout[1], turn);
                double[] c = turned(layout[2], turn);
                struck = addDrowned(a[0], a[1], 61, LIFE);
                left = addDrowned(b[0], b[1], 62, LIFE);
                right = addDrowned(c[0], c[1], 63, LIFE);
                note(String.format(java.util.Locale.ROOT, "setup: club sockets %s; Molten Strike in skill slot %d (key %s; "
                                + "the skill bar's key, as the earlier skill scenarios use it); player at (%.0f, %.0f); three "
                                + "standing %s (life set to 60 so the bars show each hit): struck one at %.1f px, the others "
                                + "%.1f and %.1f px from it (%.1f and %.1f px from the player, past the reach of %d); "
                                + "accuracy raised so every attack roll hits; skill effects' random source seeded with "
                                + SEED + " (repeatable run; the landing points stay random draws)",
                        gemsOf(club), slotOf(GemType.MOLTEN_STRIKE), player.getSkillBar().getKeyName(
                                slotOf(GemType.MOLTEN_STRIKE)), standX, standY, struck.getName(), distance(struck, standX,
                                standY), distance(left, struck), distance(right, struck), distance(left, standX, standY),
                        distance(right, standX, standY), 130));
            });
            for (int use = 1; use <= REPEATS; use++) {
                useOnce(use);
            }
            missOnce();
            otherSkills();
        }

        // One use toward the struck Drowned (the first with pictures and AC4's numbers).
        private void useOnce(int number) {
            double[] mana = new double[3];
            double[] livesBefore = new double[3];
            then(1, () -> {
                player.respawn(standX, standY);
                for (Monster monster : java.util.List.of(struck, left, right)) {
                    monster.refillLife();
                }
                pointAtMonster(struck);
                // Below full, so the regeneration of the update is not cut by the maximum.
                player.spendMana(10);
                mana[0] = player.getMana();
                livesBefore[0] = player.getLife();
                if (number == 1) {
                    watching = true;
                    attackUpdates = 0;
                }
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(1, () -> mana[1] = player.getMana());
            then(1, () -> pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false));
            then(80, () -> {
            });
            then(1, () -> {
                watching = false;
                java.util.List<MoltenEffects.MagmaBall> balls = zone.getCombat().getLog().getLastMagmaBalls();
                boolean othersHurt = false;
                boolean struckHurt = false;
                StringBuilder each = new StringBuilder();
                for (MoltenEffects.MagmaBall ball : balls) {
                    boolean other = false;
                    boolean own = ball.getHurt().contains(struck);
                    for (Monster monster : ball.getHurt()) {
                        other |= monster != struck;
                    }
                    othersHurt |= other;
                    struckHurt |= own;
                    struckHurtBalls += own ? 1 : 0;
                    double from = distance(struck, ball.getLandX(), ball.getLandY());
                    each.append(String.format(java.util.Locale.ROOT, " [landed %.1f px from the struck one at %.0f "
                                    + "degrees (%.1f to %.1f: %b), hurt %d monster(s)%s%s%s]", from,
                            Math.toDegrees(Math.atan2(ball.getLandY() - struck.getFeetY(), ball.getLandX() - struck.getFeetX())),
                            MoltenEffects.BALL_MIN_DISTANCE, MoltenEffects.BALL_MAX_DISTANCE, within(from),
                            ball.getHurt().size(), own ? ", the struck one" : "", other ? ", another Drowned" : "",
                            hitsOf(ball)));
                }
                if (othersHurt) {
                    othersHurtUses++;
                }
                if (struckHurt) {
                    struckHurtUses++;
                }
                boolean hurt = player.getLife() < livesBefore[0];
                playerHurt |= hurt;
                note("use " + number + ": strike hit = " + zone.getCombat().getLog().didLastStrikeLand() + ", ball count = " + balls.size()
                        + ";" + each + "; struck one hurt by its own ball = " + struckHurt + "; another Drowned hurt by a "
                        + "ball = " + othersHurt + "; player hurt = " + hurt + "; life now " + lives());
                if (number == 1) {
                    SkillStats stats = skillOf(GemType.MOLTEN_STRIKE).computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "use 1: the strike took %.2f life from the struck one "
                                    + "(strike roll %.2f-%.2f); each ball rolls %.2f-%.2f (%d%% less), as logged per ball above",
                            LIFE - lifeAtStrike, stats.minPhysical + stats.minFire, stats.maxPhysical + stats.maxFire,
                            balls.isEmpty() ? 0 : balls.get(0).getStats().minPhysical + balls.get(0).getStats().minFire,
                            balls.isEmpty() ? 0 : balls.get(0).getStats().maxPhysical + balls.get(0).getStats().maxFire,
                            GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE));
                    double regenPerUpdate = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT)
                            / 100 / 60;
                    double spent = mana[0] - mana[1] + regenPerUpdate;
                    note(String.format(java.util.Locale.ROOT, "AC4 mana before the use %.3f, one update later %.3f "
                                    + "(difference %.3f; regenerated in that update %.3f, at %.0f%% of %d per second: "
                                    + "raised for the scenarios); cost %d (T:grantedeffectsperlevel r15128); mana spent %.3f: "
                                    + "mana spent = cost: %b",
                            mana[0], mana[1], mana[0] - mana[1], regenPerUpdate,
                            player.getStats().get(Stat.MANA_REGENERATION_PERCENT), player.getMaximumMana(),
                            stats.shownManaCost(), spent, Math.abs(spent - stats.shownManaCost()) < 1e-6));
                    double weapon = player.getAttackTimeMillis() * 60 / 1000.0;
                    note(String.format(java.util.Locale.ROOT, "AC4 use time: %d updates in the attack (%.0f ms at 60 "
                                    + "updates/s); the weapon's attack time %d ms = %.1f updates (attack speed change 0, "
                                    + "%.4f uses/s = %.0f ms); equal within one update = %b",
                            attackUpdates, attackUpdates * 1000 / 60.0, player.getAttackTimeMillis(), weapon,
                            stats.usesPerSecond, 1000 / stats.usesPerSecond, Math.abs(attackUpdates - weapon) <= 1));
                }
                if (number == REPEATS) {
                    note("AC3 uses in which a ball hurt a Drowned other than the struck one: " + othersHurtUses + " of "
                            + REPEATS + " (at least 15 = " + (othersHurtUses >= 15) + "); player hurt in any use = "
                            + playerHurt);
                    note("uses in which the struck one was hurt by its own ball: " + struckHurtUses + " of " + REPEATS
                            + "; balls that hurt it: " + struckHurtBalls + " of " + REPEATS * GemType.MOLTEN_STRIKE_BALLS);
                }
            });
        }

        // AC4: a use whose attack roll is forced to miss throws no ball.
        private void missOnce() {
            then(1, () -> {
                player.respawn(standX, standY);
                pointAtMonster(struck);
                zone.getCombat().forceAttackRolls(false);
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false));
            then(60, () -> {
            });
            then(1, () -> {
                note("AC4 a use that misses (ZoneScene.forceAttackRolls(false): every attack roll of the player "
                        + "misses): strike hit = " + zone.getCombat().getLog().didLastStrikeLand() + ", balls = " + zone.getCombat().getLog().getLastMagmaBalls().size()
                        + ", balls in the air = " + zone.getCombat().countMagmaBallsInFlight() + "; life " + lives());
                zone.getCombat().forceAttackRolls(null);
            });
        }

        // AC9: Heavy Strike, Ground Slam and Fireball once each, from a body armour.
        private void otherSkills() {
            then(1, () -> {
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.BLUE),
                        new boolean[]{false, false, false});
                vest.getSockets().get(0).setGem(heavyStrike);
                vest.getSockets().get(1).setGem(ItemGenerator.gem(GemType.GROUND_SLAM));
                vest.getSockets().get(2).setGem(ItemGenerator.gem(GemType.FIREBALL));
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                note("AC9 vest (unlinked): " + gemsOf(vest));
            });
            for (GemType type : java.util.List.of(GemType.HEAVY_STRIKE, GemType.GROUND_SLAM, GemType.FIREBALL)) {
                double[] before = new double[3];
                int[] projectiles = new int[1];
                then(1, () -> {
                    player.respawn(standX, standY);
                    java.util.List<Monster> three = java.util.List.of(struck, left, right);
                    for (int i = 0; i < 3; i++) {
                        three.get(i).refillLife();
                        before[i] = three.get(i).getLife();
                    }
                    pointAtMonster(struck);
                    pressKey(game, keyOf(type), true);
                });
                then(2, () -> pressKey(game, keyOf(type), false));
                thenEachUpdate(70, () -> projectiles[0] = Math.max(projectiles[0], zone.getCombat().countProjectilesInFlight()));
                then(1, () -> {
                    java.util.List<Monster> three = java.util.List.of(struck, left, right);
                    int hurt = 0;
                    StringBuilder lost = new StringBuilder();
                    for (int i = 0; i < 3; i++) {
                        double amount = before[i] - three.get(i).getLife();
                        hurt += amount > 0 ? 1 : 0;
                        lost.append(i == 0 ? "" : ", ").append(f2(amount));
                    }
                    SkillStats stats = skillOf(type).computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "AC9 %s once (hit %.2f-%.2f): life lost by the struck, "
                                    + "left and right Drowned %s -> %d monster(s) hurt; most projectiles in the air %d; balls "
                                    + "thrown %d, balls in the air %d",
                            type.getDisplayName(), stats.minPhysical + stats.minFire, stats.maxPhysical + stats.maxFire, lost,
                            hurt, projectiles[0], zone.getCombat().getLog().getLastMagmaBalls().size(), zone.getCombat().countMagmaBallsInFlight()));
                });
            }
        }

        // A step run on each of the next updates.
        private void thenEachUpdate(int updates, Runnable step) {
            for (int i = 0; i < updates; i++) {
                then(1, step);
            }
        }

        private String lives() {
            return "struck " + f2(struck.getLife()) + ", left " + f2(left.getLife()) + ", right " + f2(right.getLife())
                    + " of " + f2(struck.getMaximumLife());
        }

        private static boolean within(double distance) {
            return distance >= MoltenEffects.BALL_MIN_DISTANCE - 1e-6 && distance <= MoltenEffects.BALL_MAX_DISTANCE + 1e-6;
        }

        private static String hitsOf(MoltenEffects.MagmaBall ball) {
            StringBuilder text = new StringBuilder();
            for (Damage hit : ball.getHits()) {
                text.append(String.format(java.util.Locale.ROOT, "; hit %.2f physical + %.2f fire", hit.physical(),
                        hit.fire()));
            }
            return text.toString();
        }

        private static double distance(Monster monster, double x, double y) {
            return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
        }

        private static double distance(Monster a, Monster b) {
            return distance(a, b.getFeetX(), b.getFeetY());
        }
    }

    // AC6: the gem's tooltip in the open inventory.
    static class MoltenStrikeTooltip extends MoltenScript {
        @Override
        protected String name() {
            return "molten_strike_tooltip";
        }

        @Override
        protected void script() {
            then(1, () -> {
                put(molten, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("molten_strike_tooltip");
                java.util.List<String> lines = new java.util.ArrayList<>();
                lines.add(molten.getName());
                lines.add(GemType.MOLTEN_STRIKE.tagLine());
                lines.addAll(GemType.MOLTEN_STRIKE.describe(molten.getGemLevel()));
                note("AC6 inventory open = " + panel.isOpen() + ", mouse on the gem = "
                        + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == molten) + "; tooltip lines: "
                        + lines + "; picture poe/gems/" + GemType.MOLTEN_STRIKE.getPicture() + ".png (cut from "
                        + "Art/2DItems/Gems/MoltenStrike.dds), skill icon poe/skills/" + GemType.MOLTEN_STRIKE.getPicture()
                        + ".png (Art/2DArt/SkillIcons/MoltenStrike.dds)");
            });
        }
    }

    // AC8: Molten Strike held down at a pack of ten Drowned for 300 updates.
    static class MoltenStrikeFrameTime extends MoltenScript {
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int ballsThrown;
        private java.util.List<MoltenEffects.MagmaBall> lastSeen = java.util.List.of();

        @Override
        protected String name() {
            return "molten_strike_frame_time";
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
            if (zone.getCombat().getLog().getLastMagmaBalls() != lastSeen) {
                lastSeen = zone.getCombat().getLog().getLastMagmaBalls();
                ballsThrown += lastSeen.size();
            }
        }

        @Override
        protected void script() {
            java.util.List<Monster> pack = new java.util.ArrayList<>();
            then(1, () -> {
                hitsAndMana();
                socketMolten(null);
                moveAwayFromSpawn();
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{95 + (i / 5) * 60, (i % 5 - 2) * 45};
                }
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    pack.add(addDrowned(at[0], at[1], 70 + i, 100000));
                }
                pointAtMonster(pack.get(2));
                note("setup: ten standing Drowned 95 to 155 px in front of the player (life 100 000 so none dies); Molten "
                        + "Strike in slot " + slotOf(GemType.MOLTEN_STRIKE) + ", its key held down for the whole measure");
            });
            then(5, () -> {
                counting = true;
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(20, () -> FrameCapture.request("molten_strike_frame_time"));
            measureFrames("Molten Strike every attack time at ten Drowned, " + SAMPLE + " updates");
            then(1, () -> {
                counting = false;
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false);
                double weapon = player.getAttackTimeMillis() * 60 / 1000.0;
                note(String.format(java.util.Locale.ROOT, "AC8 uses while measured (with the 20 updates before): %d, "
                                + "expected about %d / %.1f = %.1f (one every attack time); balls thrown %d",
                        uses, SAMPLE + 23, weapon, (SAMPLE + 23) / weapon, ballsThrown));
            });
        }
    }
}
