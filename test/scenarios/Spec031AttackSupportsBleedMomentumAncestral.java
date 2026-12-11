package scenarios;

import Exile.combat.ActiveSkill;
import Exile.combat.Buff;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.combat.FlaskCharges;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.combat.PlayerCombat;
import Exile.combat.Skill;
import Exile.effects.MoltenEffects;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.speedNote;

// The capture scenarios of spec 031-attack-supports-bleed-momentum-ancestral:
// Chance to Bleed, Momentum and Ancestral Call supports, with bleeding on monsters.
public final class Spec031AttackSupportsBleedMomentumAncestral {
    private Spec031AttackSupportsBleedMomentumAncestral() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("attack_supports_numbers", AttackSupportsNumbers::new);
        registry.register("bleed_use", BleedUse::new);
        registry.register("momentum_use", MomentumUse::new);
        registry.register("ancestral_call_use", AncestralCallUse::new);
        registry.register("attack_supports_tooltip", AttackSupportsTooltip::new);
        registry.register("attack_supports_frame_time", AttackSupportsFrameTime::new);
    }

    // Spec 031: Chance to Bleed, Momentum and Ancestral Call. The testing kit puts one of each in
    // the bag (StartingKit.giveTesting): the scenarios take them (and Molten Strike, through
    // MoltenScript), then the bag is emptied.
    abstract static class AttackSupportScript extends MoltenScript {
        protected Item bleedGem;
        protected Item momentumGem;
        protected Item ancestralGem;
        // The body armour that links Heavy Strike to all three (linkAllThree).
        protected Item vest;

        @Override
        protected void setUp() {
            for (Inventory.Placed placed : bag.getItems()) {
                ItemBase base = placed.item().getBase();
                if (bleedGem == null && base == ItemBase.CHANCE_TO_BLEED_GEM) {
                    bleedGem = placed.item();
                } else if (momentumGem == null && base == ItemBase.MOMENTUM_GEM) {
                    momentumGem = placed.item();
                } else if (ancestralGem == null && base == ItemBase.ANCESTRAL_CALL_GEM) {
                    ancestralGem = placed.item();
                }
            }
            boolean fromKit = bleedGem != null && momentumGem != null && ancestralGem != null;
            bleedGem = bleedGem != null ? bleedGem : ItemGenerator.gem(GemType.CHANCE_TO_BLEED);
            momentumGem = momentumGem != null ? momentumGem : ItemGenerator.gem(GemType.MOMENTUM);
            ancestralGem = ancestralGem != null ? ancestralGem : ItemGenerator.gem(GemType.ANCESTRAL_CALL);
            FrameCapture.note(name() + ": the testing kit's bag held Chance to Bleed, Momentum and Ancestral Call "
                    + "Support = " + fromKit + " (StartingKit.giveTesting, made by ItemGenerator.gem(type))");
            super.setUp();
        }

        // Heavy Strike linked to this support (or alone): a red support in the club's second
        // socket; a green one (Momentum) in a body armour with a red and a green socket linked
        // and a blue one apart (vest), the club's sockets emptied.
        protected void linkHeavy(Item support) {
            player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
            vest = null;
            if (support != null && support.getBase().getGem().getColour() == SocketColour.GREEN) {
                club.getSockets().get(0).setGem(null);
                club.getSockets().get(1).setGem(null);
                vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.GREEN, SocketColour.BLUE),
                        new boolean[]{true, false, false});
                vest.getSockets().get(0).setGem(heavyStrike);
                vest.getSockets().get(1).setGem(support);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
            } else {
                club.getSockets().get(0).setGem(heavyStrike);
                club.getSockets().get(1).setGem(support);
            }
            player.refreshSkills();
        }

        // Where Heavy Strike and its supports are, for the notes.
        protected String heavySockets() {
            return "club " + gemsOf(club) + (vest == null ? "" : "; body armour " + gemsOf(vest));
        }

        // Heavy Strike linked to the three supports, in a body armour with four linked sockets
        // (red, red, green, red); the club's sockets emptied.
        protected void linkAllThree() {
            club.getSockets().get(0).setGem(null);
            club.getSockets().get(1).setGem(null);
            vest = new Item(ItemBase.PLATE_VEST);
            vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.GREEN, SocketColour.RED),
                    new boolean[]{true, true, true, false});
            vest.getSockets().get(0).setGem(heavyStrike);
            vest.getSockets().get(1).setGem(bleedGem);
            vest.getSockets().get(2).setGem(momentumGem);
            vest.getSockets().get(3).setGem(ancestralGem);
            player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
            player.refreshSkills();
        }

        protected static String range(SkillStats stats) {
            return f2(stats.minPhysical + stats.minFire) + "-" + f2(stats.maxPhysical + stats.maxFire);
        }

        protected double distanceFrom(Monster monster, double x, double y) {
            return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
        }
    }

    // AC1: the three gems' levels 1 to 6 against the tables, and Heavy Strike's cost with each.
    static class AttackSupportsNumbers extends AttackSupportScript {
        @Override
        protected String name() {
            return "attack_supports_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                int[][] playerLevels = {{1, 2, 4, 7, 11, 16}, {1, 2, 4, 7, 11, 16}, {4, 6, 9, 12, 16, 20}};
                double[][] values = {{10, 11, 12, 13, 14, 15}, {15, 15, 15, 15, 16, 16}, {-19, -18, -17, -16, -15, -14}};
                int[] costs = {120, 110, 130};
                String[] experience = {"GemProgression1", "GemProgression1", "GemProgression4"};
                int[] levelRows = {48563, 51169, 53083};
                int[] statRows = {48313, 50778, 52670};
                GemType[] types = {GemType.CHANCE_TO_BLEED, GemType.MOMENTUM, GemType.ANCESTRAL_CALL};
                String[] stat = {"support_chance_to_bleed_bleeding_damage_+%_final", "support_momentum_attack_speed_+%_per_stack",
                        "support_spirit_strike_damage_+%_final"};
                for (int g = 0; g < 3; g++) {
                    GemType type = types[g];
                    note("AC1 " + type.getDisplayName() + ": colour " + type.getColour() + ", tags \"" + type.tagLine()
                            + "\", cost multiplier " + type.getCostMultiplier() + "% (table " + costs[g]
                            + "), experience type " + GemLevels.experienceType(type) + " (T:skillgems: " + experience[g]
                            + ", equal = " + experience[g].equals(GemLevels.experienceType(type)) + "), last level "
                            + GemLevels.lastLevel(type) + ", picture poe/gems/" + type.getPicture() + ".png");
                    for (int level = 1; level <= 6; level++) {
                        int i = level - 1;
                        boolean equal = type.getPlayerLevelFor(level) == playerLevels[g][i]
                                && type.getValue(level) == values[g][i] && type.getCostMultiplier() == costs[g];
                        String extra = "";
                        if (type == GemType.MOMENTUM) {
                            equal &= type.momentumMaxStacks(level) == 3 && type.getThirdValue(level) == 700 - 10 * i;
                            extra = String.format(java.util.Locale.ROOT, ", max stacks %d (table 3), channelling %.0f ms "
                                    + "(table %d, read, unused)", type.momentumMaxStacks(level), type.getThirdValue(level),
                                    700 - 10 * i);
                        }
                        if (type == GemType.ANCESTRAL_CALL) {
                            extra = ", extra strikes " + GemType.SPIRIT_STRIKES + " (T:grantedeffectstatsets r9335 "
                                    + "melee_attack_number_of_spirit_strikes = 2)";
                        }
                        if (type == GemType.CHANCE_TO_BLEED) {
                            extra = ", chance to bleed " + GemType.BLEED_CHANCE + "% (T:grantedeffectstatsets r6976 "
                                    + "bleed_on_hit_with_attacks_% = 25)";
                        }
                        note(String.format(java.util.Locale.ROOT, "AC1 %s level %d: player level %d (table %d), %s %.0f "
                                        + "(table %.0f), cost x%d%% (table %d)%s: equal = %b (T:grantedeffectsperlevel r%d, "
                                        + "T:grantedeffectstatsetsperlevel r%d)",
                                type.getDisplayName(), level, type.getPlayerLevelFor(level), playerLevels[g][i], stat[g],
                                type.getValue(level), values[g][i], type.getCostMultiplier(), costs[g], extra, equal,
                                levelRows[g] + level, statRows[g] + level));
                    }
                    note("AC1 " + type.getDisplayName() + " tooltip lines at level 1: " + type.describe(1));
                }
                note("AC1 Momentum constants (T:grantedeffectstatsets r8758): stack time " + GemType.MOMENTUM_DURATION_MILLIS
                        + " ms, movement speed +" + GemType.MOMENTUM_MOVEMENT_PER_STACK + "% per stack removed");
                for (GemType type : java.util.List.of(GemType.HEAVY_STRIKE, GemType.MOLTEN_STRIKE, GemType.GROUND_SLAM,
                        GemType.SHIELD_CRUSH)) {
                    StringBuilder fits = new StringBuilder();
                    for (GemType support : types) {
                        fits.append(fits.length() == 0 ? "" : ", ").append(support.getDisplayName()).append(' ')
                                .append(support.supports(type.getTags()) ? "yes" : "no");
                    }
                    note("AC1 " + type.getDisplayName() + " (tags " + type.getTags() + "): " + fits);
                }

                // Heavy Strike's cost, level 1, alone and with each support.
                heavyStrike.setGemLevelAndExperience(1, 0);
                SkillStats alone = new ActiveSkill(heavyStrike).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC1 Heavy Strike level 1 unsupported: cost %.2f, shown %d "
                        + "(expected 7)", alone.manaCost, alone.shownManaCost()));
                double[] expected = {8.4, 7.7, 9.1};
                int[] shown = {8, 8, 9};
                Item[] gems = {bleedGem, momentumGem, ancestralGem};
                for (int g = 0; g < 3; g++) {
                    linkHeavy(gems[g]);
                    Skill linked = skillOf(GemType.HEAVY_STRIKE);
                    SkillStats stats = linked.computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "AC1 Heavy Strike linked to %s (supports \"%s\"): cost "
                                    + "%.2f (7 x %.2f = %.1f: %b), shown %d (expected %d: %b; Math.round)",
                            gems[g].getName(), linked.describeSupports(), stats.manaCost, costs[g] / 100.0, expected[g],
                            Math.abs(stats.manaCost - expected[g]) < 1e-9, stats.shownManaCost(), shown[g],
                            stats.shownManaCost() == shown[g]));
                }
                linkAllThree();
                SkillStats all = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "Heavy Strike linked to all three (supports \"%s\"): cost %.3f "
                                + "(7 x 1.2 x 1.1 x 1.3 = 12.012), shown %d",
                        skillOf(GemType.HEAVY_STRIKE).describeSupports(), all.manaCost, all.shownManaCost()));
                placeMouse(MOUSE_AWAY);
            });
            // The capture needs a picture: the player, the numbers are in the notes.
            then(3, () -> FrameCapture.request("attack_supports_numbers"));
        }
    }

    // AC2, AC3, AC4: Heavy Strike with Chance to Bleed on a Drowned, its bleed standing and
    // walking; the bleed chance over many hits, a stronger and a weaker bleed, a bleed that kills.
    static class BleedUse extends AttackSupportScript {
        private static final double LIFE = 80;
        private PacingDrowned walker;
        private Monster plain;
        private Monster armoured;
        private Monster stunWatch;
        private double[][] layout;
        private double turn;
        private boolean watching;
        private int sinceBleed = -1;
        private double physical;
        private double perSecond;
        private double secondsLeft;
        private double lifeA;
        private double lifeB;
        private int movingUpdates;
        private final StringBuilder stillAt = new StringBuilder();
        private boolean watchingStun;
        private boolean stunned;
        private int stunWatchUpdates;

        @Override
        protected String name() {
            return "bleed_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watchingStun && stunWatch.isBleeding()) {
                stunWatchUpdates++;
                stunned |= stunWatch.getState() == Creature.State.FLINCH;
            }
            if (!watching) {
                return;
            }
            if (sinceBleed < 0) {
                if (walker.isBleeding()) {
                    sinceBleed = 0;
                    PlayerCombat.Struck struck = zone.getCombat().getLog().getLastStruck().isEmpty() ? null : zone.getCombat().getLog().getLastStruck().get(0);
                    physical = struck == null || struck.hit() == null ? 0 : struck.hit().physical();
                    perSecond = walker.getBleedBasePerSecond();
                    secondsLeft = walker.getBleedSecondsLeft();
                    lifeA = walker.getLife();
                    FrameCapture.request("bleed_a");
                    note(String.format(java.util.Locale.ROOT, "bleed_a: just after the hit (the bleed's first update "
                                    + "done): life %.2f / %.0f, bleeding = %b, bleed per second %.3f, seconds left %.3f, "
                                    + "moving = %b, bleed mark drawn over the life bar, blood drops falling %d",
                            lifeA, walker.getMaximumLife(), walker.isBleeding(), walker.getBleedDamagePerSecond(),
                            secondsLeft, walker.isMovingNow(), zone.getCombat().countBloodDrips()));
                }
                return;
            }
            sinceBleed++;
            if (sinceBleed > 60 && sinceBleed <= 120) {
                movingUpdates += walker.isMovingNow() ? 1 : 0;
                if (!walker.isMovingNow()) {
                    stillAt.append(' ').append(sinceBleed).append(':').append(walker.getState());
                }
            }
            if (sinceBleed == 60) {
                lifeB = walker.getLife();
                FrameCapture.request("bleed_b");
                note(String.format(java.util.Locale.ROOT, "bleed_b: 1 s later, standing still: life %.2f, moving = %b, "
                                + "bleed per second now %.3f, seconds left %.3f, damage numbers shown %d",
                        lifeB, walker.isMovingNow(), walker.getBleedDamagePerSecond(), walker.getBleedSecondsLeft(),
                        zone.getCombat().countDamageNumbers()));
                walker.walking = true;
            } else if (sinceBleed == 120) {
                double lifeC = walker.getLife();
                FrameCapture.request("bleed_c");
                walker.walking = false;
                double standing = lifeA - lifeB;
                double moving = lifeB - lifeC;
                double expected = Monster.BLEED_SHARE_PER_SECOND * physical * (1 + GemType.CHANCE_TO_BLEED.getValue(1) / 100);
                note(String.format(java.util.Locale.ROOT, "bleed_c: 1 s later, walking: life %.2f, moving = %b, bleed "
                                + "per second now %.3f (x%.0f), seconds left %.3f; updates it moved in that second %d of 60",
                        lifeC, walker.isMovingNow(), walker.getBleedDamagePerSecond(), Monster.BLEED_MOVING_MULTIPLIER,
                        walker.getBleedSecondsLeft(), movingUpdates) + " (still at:" + stillAt + ")");
                note(String.format(java.util.Locale.ROOT, "AC2 physical part of the hit %.3f; bleed per second %.3f, "
                                + "expected 0.70 x %.3f x 1.10 = %.3f (within 1%% = %b)",
                        physical, perSecond, physical, expected, Math.abs(perSecond / expected - 1) < 0.01));
                note(String.format(java.util.Locale.ROOT, "AC2 duration: %.3f s left after its first update + 1/60 = "
                                + "%.3f s (5.0 +- 0.1 = %b)", secondsLeft, secondsLeft + 1 / 60.0,
                        Math.abs(secondsLeft + 1 / 60.0 - 5) <= 0.1));
                // An update where it couldn't move (still in the hit's flinch) bleeds x1: the
                // walking second is weighed by the updates it really moved in.
                double weighed = perSecond * (3 * movingUpdates + (60 - movingUpdates)) / 60.0;
                note(String.format(java.util.Locale.ROOT, "AC2 life lost in 1 s standing %.3f (per second %.3f, within "
                                + "1 life = %b); in 1 s walking %.3f (3 x %.3f = %.3f if it moved all 60 updates; it "
                                + "moved %d, so %.3f x (3 x %d + %d) / 60 = %.3f, within 1 life = %b; x3 per moving "
                                + "update = %b)",
                        standing, perSecond, Math.abs(standing - perSecond) <= 1, moving, perSecond, 3 * perSecond,
                        movingUpdates, perSecond, movingUpdates, 60 - movingUpdates, weighed,
                        Math.abs(moving - weighed) <= 1, Math.abs(moving - weighed) <= 0.01));
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceBleedRolls(true);
                linkHeavy(bleedGem);
                moveAwayFromSpawn();
                layout = new double[][]{{90, 0}, {90, 70}, {90, -70}, {-120, 0}, {-120, 70}, {-120, -70}};
                turn = openTurn(layout);
                double[] at = turned(layout[0], turn);
                walker = new PacingDrowned(at[0], at[1], 31);
                walker.placeAt(at[0], at[1]);
                zone.prepare(walker);
                walker.face(Engine.Facing.fromVector(player.getFeetX() - at[0], player.getFeetY() - at[1]));
                zone.getInstance().addMonsterNow(walker);
                walker.setMaximumLife(LIFE);
                walker.refillLife();
                double[] along = turned(new double[]{0, 1}, turn);
                walker.directionX = along[0] - player.getFeetX();
                walker.directionY = along[1] - player.getFeetY();
                note(String.format(java.util.Locale.ROOT, "setup: club sockets %s (Heavy Strike linked to Chance to "
                                + "Bleed level %d); a %s %.0f px in front (life %.0f, armour %.0f, standing; it walks back "
                                + "and forth for shot c); every attack roll forced to hit (forceAttackRolls(true)) and "
                                + "every bleed roll forced to succeed (ZoneScene.forceBleedRolls(true): the 25%% chance "
                                + "made 100%%; forceBleedRolls(false) makes it 0%%, null rolls it)",
                        gemsOf(club), bleedGem.getGemLevel(), walker.getName(), distanceFrom(walker, player.getFeetX(),
                                player.getFeetY()), LIFE, walker.getArmour()));
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "Heavy Strike with Chance to Bleed: hit %s physical, bleed "
                                + "chance %.0f%%, bleed multiplier %.2f, cost %d",
                        range(stats), stats.bleedChance, stats.bleedMultiplier, stats.shownManaCost()));
            });
            then(1, () -> {
                pointAtMonster(walker);
                watching = true;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                placeMouse(MOUSE_AWAY);
            });
            then(200, () -> {
            });
            then(1, () -> {
                watching = false;
                if (sinceBleed < 0) {
                    note("the Drowned never bled  <-- WRONG");
                }
            });
            armourAndStun();
            chanceOverManyHits();
            replaceTest();
            killTest();
        }

        // AC2: the same bleed on a Drowned with no armour and one with 1000 armour; a bleed
        // given straight to a third one, watched for a stun.
        private void armourAndStun() {
            double[] before = new double[2];
            then(1, () -> {
                double[] a = turned(layout[3], turn);
                double[] b = turned(layout[4], turn);
                double[] c = turned(layout[5], turn);
                plain = addDrowned(a[0], a[1], 41, 1000);
                armoured = addDrowned(b[0], b[1], 42, 1000);
                armoured.setArmour(1000);
                stunWatch = addDrowned(c[0], c[1], 43, 1000);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                double[] hitLost = new double[2];
                Monster[] two = {plain, armoured};
                for (int i = 0; i < 2; i++) {
                    zone.getCombat().seedDamageRandom(77);
                    double life = two[i].getLife();
                    zone.getCombat().hitOnce(two[i], stats);
                    hitLost[i] = life - two[i].getLife();
                    before[i] = two[i].getLife();
                }
                stunWatch.bleed(plain.getBleedBasePerSecond());
                watchingStun = true;
                note(String.format(java.util.Locale.ROOT, "armour: the same rolled hit (seed 77) on a Drowned with armour "
                                + "0 took %.3f life, on one with armour %.0f %.3f (armour lowers the hit); bleed per second "
                                + "%.3f and %.3f (from the hit's physical part before armour)",
                        hitLost[0], armoured.getArmour(), hitLost[1], plain.getBleedBasePerSecond(),
                        armoured.getBleedBasePerSecond()));
            });
            then(60, () -> {
            });
            then(1, () -> {
                double lostPlain = before[0] - plain.getLife();
                double lostArmoured = before[1] - armoured.getLife();
                note(String.format(java.util.Locale.ROOT, "AC2 bleed life lost in about 1 s: armour 0 %.3f, armour 1000 "
                                + "%.3f: armour ignored = %b", lostPlain, lostArmoured, Math.abs(lostPlain - lostArmoured) < 1e-6));
                watchingStun = false;
                note("AC2 a Drowned bleeding (no hit) for " + stunWatchUpdates + " updates: flinched (stunned) = " + stunned
                        + " -> stuns = " + stunned);
            });
        }

        // AC3: 400 hits with the natural 25% chance (fixed seed), then 400 with the gem unlinked.
        private void chanceOverManyHits() {
            then(1, () -> {
                zone.getCombat().forceBleedRolls(null);
                plain.setMaximumLife(1000000);
                plain.refillLife();
                zone.getCombat().seedDamageRandom(31);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                int bled = 0;
                for (int i = 0; i < 400; i++) {
                    bled += zone.getCombat().hitOnce(plain, stats) ? 1 : 0;
                }
                double share = bled / 400.0;
                note(String.format(java.util.Locale.ROOT, "AC3 400 hits (every hit forced to land: hitOnce, the bleed "
                                + "rolled with the natural %.0f%% chance, damage random source seeded with 31): %d caused "
                                + "bleeding = %.1f%% (between 20%% and 30%% = %b)",
                        stats.bleedChance, bled, share * 100, share >= 0.2 && share <= 0.3));
                linkHeavy(null);
                SkillStats unlinked = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                int none = 0;
                for (int i = 0; i < 400; i++) {
                    none += zone.getCombat().hitOnce(plain, unlinked) ? 1 : 0;
                }
                note("AC3 the gem unlinked (club sockets " + gemsOf(club) + ", bleed chance " + unlinked.bleedChance
                        + "%): 400 hits caused bleeding " + none + " times (0 = " + (none == 0) + ")");
                linkHeavy(bleedGem);
            });
        }

        // AC3: a stronger bleed replaces the running one, a weaker one doesn't.
        private void replaceTest() {
            then(1, () -> {
                zone.getCombat().forceBleedRolls(true);
                double[] at = turned(layout[1], turn);
                Monster fresh = addDrowned(at[0], at[1], 44, 100000);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                zone.getCombat().hitOnce(fresh, stats.withDamageTimes(0.5));
                double first = fresh.getBleedBasePerSecond();
                zone.getCombat().hitOnce(fresh, stats.withDamageTimes(2));
                double second = fresh.getBleedBasePerSecond();
                zone.getCombat().hitOnce(fresh, stats.withDamageTimes(0.5));
                double third = fresh.getBleedBasePerSecond();
                note(String.format(java.util.Locale.ROOT, "AC3 replace: a weak hit (x0.5) bleeds %.3f per second; a "
                                + "stronger hit (x2) then gives %.3f per second: the running bleed is now %.3f (the larger "
                                + "remains = %b); another weak hit (would be about %.3f): the bleed stays %.3f (unchanged = "
                                + "%b; bleeds don't stack: one bleed per monster)",
                        first, second, second, second > first, first, third, third == second));
            });
        }

        // AC4: a bleed that kills: experience and flask charges as for one kill, no bleed after.
        private void killTest() {
            double[] before = new double[3];
            Monster[] victim = new Monster[1];
            then(60, () -> {
                zone.getCombat().forceBleedRolls(null);
                double[] at = turned(layout[2], turn);
                victim[0] = addDrowned(at[0], at[1], 45, 3);
                Item flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
                if (flask != null) {
                    flask.useCharges();
                }
                before[0] = player.getExperience();
                before[1] = flask == null ? -1 : flask.getCharges();
                victim[0].bleed(5);
                note(String.format(java.util.Locale.ROOT, "AC4 a Drowned with life %.0f set bleeding at 5 per second "
                                + "(no hit); player experience %d, flask 1 charges %.0f", victim[0].getLife(),
                        player.getExperience(), before[1]));
            });
            then(60, () -> {
                Monster dead = victim[0];
                Item flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
                long gained = player.getExperience() - (long) before[0];
                long oneKill = Math.round(Experience.forKill(dead.getExperience(), dead.getLevel(), player.getLevel()));
                before[2] = player.getExperience();
                note(String.format(java.util.Locale.ROOT, "AC4 after 1 s: dead = %b, bleeding = %b, bleed per second "
                                + "%.1f (a dead monster has no bleed); experience %d -> %d (+%d; one kill of it gives %d: "
                                + "equal = %b); flask 1 charges %.0f -> %d (a kill gives %.3f by FlaskCharges.forKill)",
                        dead.isDead(), dead.isBleeding(), dead.getBleedDamagePerSecond(), (long) before[0],
                        player.getExperience(), gained, oneKill, gained == oneKill, before[1],
                        flask == null ? -1 : flask.getCharges(), FlaskCharges.forKill(dead)));
                note("AC4 player bleeding = false (the player has no bleed in this build: only monsters bleed, spec "
                        + "out of scope)");
            });
            then(1, () -> note("AC4 1 s later the experience is still " + player.getExperience() + " (counted once = "
                    + (player.getExperience() == (long) before[2]) + ")"));
            then(1, () -> {
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceBleedRolls(null);
            });
        }
    }

    // AC5, AC6: Heavy Strike with Momentum, four uses in a row at a tough Drowned.
    static class MomentumUse extends AttackSupportScript {
        private static final int USES = 4;
        private Monster dummy;
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int attackUpdates;
        private int updates;
        private int lastUseAt = -1;
        private final java.util.List<String> perUse = new java.util.ArrayList<>();
        private double baseSpeed;
        private double baseStat;

        @Override
        protected String name() {
            return "momentum_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            updates++;
            if (!counting) {
                return;
            }
            boolean attacking = player.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                if (uses > 0) {
                    perUse.set(uses - 1, perUse.get(uses - 1) + String.format(java.util.Locale.ROOT,
                            ", its attack lasted %d updates (%.0f ms)", attackUpdates, attackUpdates * 1000 / 60.0));
                }
                uses++;
                attackUpdates = 0;
                SkillStats next = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                perUse.add(String.format(java.util.Locale.ROOT, "use %d: stacks after it %d (icon \"%s\"), the next use's "
                                + "attack time %.1f ms (%.4f uses/s)", uses, player.getMomentumStacks(), momentumIcon(),
                        1000 / next.usesPerSecond, next.usesPerSecond));
                if (uses == 3) {
                    FrameCapture.request("momentum_a");
                    note("momentum_a: after the third use: stacks " + player.getMomentumStacks() + ", buffs " + buffs());
                }
                if (uses == USES) {
                    pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                    lastUseAt = updates;
                }
            }
            if (attacking) {
                attackUpdates++;
            }
            wasAttacking = attacking;
            if (lastUseAt < 0) {
                return;
            }
            int since = updates - lastUseAt;
            if (since == 89 || since == 91) {
                note(String.format(java.util.Locale.ROOT, "%d updates after the last use: stacks %d, %s, Momentum "
                                + "movement bonus %d%% (%d updates left)", since, player.getMomentumStacks(),
                        speedNote(player), player.getMomentumSpeedBonus(), player.getMomentumSpeedUpdatesLeft()));
            } else if (since == 96) {
                note("AC5 1.6 s after the last use: stacks " + player.getMomentumStacks() + " (0 = "
                        + (player.getMomentumStacks() == 0) + "); " + speedNote(player) + " against "
                        + f2(baseStat) + "% before the uses: +" + f2(player.getStats().get(Stat.MOVEMENT_SPEED) - baseStat)
                        + "% (expected +45% after three stacks removed)");
            } else if (since == 120) {
                FrameCapture.request("momentum_b");
                note("momentum_b: 2 s after the last use: buffs " + buffs() + "; Momentum icon gone = "
                        + momentumIcon().equals("none"));
            } else if (since == 96 + 96) {
                note("AC5 1.6 s after the stacks ended: " + speedNote(player) + " (back to " + f2(baseStat) + "% = "
                        + (Math.abs(player.getStats().get(Stat.MOVEMENT_SPEED) - baseStat) < 1e-9) + "), getSpeed "
                        + String.format(java.util.Locale.ROOT, "%.4f against %.4f before", player.getSpeed(), baseSpeed));
                counting = false;
            }
        }

        private String momentumIcon() {
            for (Buff buff : player.getBuffs()) {
                if (buff.getName().equals("Momentum")) {
                    return "Momentum " + buff.getStacks() + " stacks, " + buff.getSecondsShown(60) + " s";
                }
            }
            return "none";
        }

        private String buffs() {
            StringBuilder text = new StringBuilder();
            for (Buff buff : player.getBuffs()) {
                text.append(text.length() == 0 ? "" : "; ").append(buff.getName()).append(" (stacks ")
                        .append(buff.getStacks()).append(", ").append(buff.getSecondsShown(60)).append(" s)");
            }
            return text.length() == 0 ? "none" : text.toString();
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                linkHeavy(momentumGem);
                // Fireball on another button: in the body armour's blue socket, not linked to Momentum.
                vest.getSockets().get(2).setGem(ItemGenerator.gem(GemType.FIREBALL));
                player.refreshSkills();
                moveAwayFromSpawn();
                double turn = openTurn(new double[][]{{90, 0}});
                double[] at = turned(new double[]{90, 0}, turn);
                dummy = addDrowned(at[0], at[1], 51, 1000000);
                baseSpeed = player.getSpeed();
                baseStat = player.getStats().get(Stat.MOVEMENT_SPEED);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "setup: %s; Fireball unlinked in the body armour's blue socket "
                                + "(slot %d, key %s); a standing %s at %.0f px with life 1 000 000; before the uses: %s; "
                                + "Heavy Strike with Momentum, 0 stacks: %.4f uses/s = %.1f ms (weapon %d ms, Heavy Strike's "
                                + "%.0f%% attack speed: %d / 0.85 = %.1f ms)",
                        heavySockets(), slotOf(GemType.FIREBALL), player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL)),
                        dummy.getName(), distanceFrom(dummy, player.getFeetX(), player.getFeetY()), speedNote(player),
                        stats.usesPerSecond, 1000 / stats.usesPerSecond, player.getAttackTimeMillis(),
                        GemType.HEAVY_STRIKE.getAttackSpeedChange(1), player.getAttackTimeMillis(),
                        player.getAttackTimeMillis() / 0.85));
                note("rule used: attack time = weapon time / (1 + Heavy Strike's -15% (less, from "
                        + "T:grantedeffectsperlevel r13218 AttackSpeedMultiplier)) / (1 + 0.15 x stacks) (increased, "
                        + "added to the player's increased attack speed: 0 here) = 690 / 0.85 / (1 + 0.15 x stacks): "
                        + "812, 706, 625, 560 ms for 0 to 3 stacks. The spec's 690 / (1 + 0.15 x stacks) (600, 531, 476) "
                        + "leaves out Heavy Strike's own 15% less attack speed. Momentum speeds up only the skill it "
                        + "supports; the stacks share one 1.5 s time that every use renews (reference F6 unverified)");
            });
            then(5, () -> {
                pointAtMonster(dummy);
                counting = true;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(420, () -> {
            });
            then(1, () -> {
                for (String line : perUse) {
                    note("AC5 " + line);
                }
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
            });
            fireballTest();
            noGemTest();
        }

        // AC6: Fireball while Heavy Strike's stacks are held: no speed change, no stack.
        private void fireballTest() {
            int[] stacks = new int[2];
            double[] speed = new double[2];
            then(1, () -> {
                pointAtMonster(dummy);
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(55, () -> pressKey(game, keyOf(GemType.HEAVY_STRIKE), false));
            then(2, () -> {
                stacks[0] = player.getMomentumStacks();
                speed[0] = skillOf(GemType.FIREBALL).computeStats(player).usesPerSecond;
                pressKey(game, keyOf(GemType.FIREBALL), true);
            });
            then(1, () -> {
                pressKey(game, keyOf(GemType.FIREBALL), false);
                note("Fireball cast started = " + (player.getState() == Creature.State.ATTACK) + " (the player's state "
                        + player.getState() + ")");
                stacks[1] = player.getMomentumStacks();
                speed[1] = new ActiveSkill(ItemGenerator.gem(GemType.FIREBALL)).computeStats(player).usesPerSecond;
                note(String.format(java.util.Locale.ROOT, "AC6 Fireball (key %s, unsupported) used while Heavy Strike's "
                                + "Momentum held %d stack(s): Fireball %.4f uses/s with the stacks, %.4f without any "
                                + "support (not sped up = %b); stacks after the Fireball %d (no stack given = %b); "
                                + "Fireball's supports \"%s\"",
                        player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL)), stacks[0], speed[0], speed[1],
                        Math.abs(speed[0] - speed[1]) < 1e-9, stacks[1], stacks[1] <= stacks[0],
                        skillOf(GemType.FIREBALL).describeSupports()));
            });
        }

        // AC6: without the gem Heavy Strike keeps its time.
        private void noGemTest() {
            then(120, () -> {
                linkHeavy(null);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC6 Momentum unlinked (club %s): Heavy Strike %.4f uses/s = "
                                + "%.1f ms, the same as before this item (weapon %d ms with Heavy Strike's 15%% less attack "
                                + "speed; momentum stacks %d)", gemsOf(club), stats.usesPerSecond, 1000 / stats.usesPerSecond,
                        player.getAttackTimeMillis(), player.getMomentumStacks()));
                zone.getCombat().forceAttackRolls(null);
            });
        }
    }

    // AC7, AC8: Heavy Strike with Ancestral Call at five Drowned; Ground Slam and Molten Strike.
    static class AncestralCallUse extends AttackSupportScript {
        private static final double LIFE = 60;
        private static final String[] NAMES = {"main (100 px)", "extra (150 px)", "extra (200 px)", "too near (30 px)",
                "too far (600 px)"};
        private final java.util.List<Monster> five = new java.util.ArrayList<>();
        private double standX;
        private double standY;
        private double turn;
        private boolean watching;
        private int sinceSwing = -1;
        private int attackUpdates;
        private boolean wasAttacking;

        @Override
        protected String name() {
            return "ancestral_call_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!watching) {
                return;
            }
            boolean attacking = player.getState() == Creature.State.ATTACK;
            if (attacking) {
                attackUpdates++;
            }
            if (sinceSwing < 0 && zone.getCombat().countSpiritMarks() > 0) {
                sinceSwing = 0;
                FrameCapture.request("ancestral_call_b");
                note("ancestral_call_b: the swing frame: strike marks drawn " + zone.getCombat().countStrikeMarks() + " (spirit "
                        + zone.getCombat().countSpiritMarks() + "); life " + lives());
            } else if (sinceSwing >= 0 && ++sinceSwing == 50) {
                FrameCapture.request("ancestral_call_c");
                note("ancestral_call_c: 50 updates after the swing: life " + lives());
            }
            wasAttacking = attacking;
        }

        private String lives() {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < five.size(); i++) {
                text.append(i == 0 ? "" : ", ").append(NAMES[i]).append(' ').append(f2(five.get(i).getLife()));
            }
            return text.toString();
        }

        private String nameOf(Monster monster) {
            int i = five.indexOf(monster);
            return i < 0 ? "another monster" : NAMES[i];
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                linkHeavy(ancestralGem);
                moveAwayFromSpawn();
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] layout = {{100, 0}, {150 * Math.cos(Math.toRadians(70)), 150 * Math.sin(Math.toRadians(70))},
                        {200 * Math.cos(Math.toRadians(-65)), 200 * Math.sin(Math.toRadians(-65))}, {-30, 0},
                        {600 * Math.cos(Math.toRadians(150)), 600 * Math.sin(Math.toRadians(150))}};
                turn = openTurn(layout);
                for (int i = 0; i < 5; i++) {
                    double[] at = turned(layout[i], turn);
                    five.add(addDrowned(at[0], at[1], 61 + i, LIFE));
                }
                StringBuilder where = new StringBuilder();
                for (int i = 0; i < 5; i++) {
                    Monster monster = five.get(i);
                    where.append(i == 0 ? "" : "; ").append(NAMES[i]).append(String.format(java.util.Locale.ROOT,
                            " at %.1f px, %.0f degrees, open ground = %b", distanceFrom(monster, standX, standY),
                            Math.toDegrees(Math.atan2(monster.getFeetY() - standY, monster.getFeetX() - standX)),
                            zone.isOpenGround(monster.getFeetX(), monster.getFeetY())));
                }
                note("setup: club sockets " + gemsOf(club) + "; standing Drowned (life " + (int) LIFE + "): " + where
                        + "; extra targets: the nearest others from " + GemType.SPIRIT_STRIKE_MIN_DISTANCE + " to "
                        + GemType.SPIRIT_STRIKE_RANGE + " px of the player (unverified, reference F7)");
            });
            then(1, () -> {
                pointAtMonster(five.get(0));
                FrameCapture.request("ancestral_call_a");
                note("ancestral_call_a: before the use: life " + lives());
            });
            useOnce(true);
            singleMonster();
            groundSlamAndMolten();
        }

        // One use at the main target, with the notes of AC7 when `report`.
        private void useOnce(boolean report) {
            double[] mana = new double[2];
            then(1, () -> {
                player.respawn(standX, standY);
                pointAtMonster(five.get(0));
                player.spendMana(20);
                mana[0] = player.getMana();
                watching = report;
                attackUpdates = 0;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(1, () -> mana[1] = player.getMana());
            then(1, () -> {
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                placeMouse(MOUSE_AWAY);
            });
            then(80, () -> {
            });
            if (!report) {
                return;
            }
            then(1, () -> {
                watching = false;
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                SkillStats plain = new ActiveSkill(heavyStrike).computeStats(player);
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                StringBuilder list = new StringBuilder();
                boolean inRange = true;
                int extras = 0;
                for (PlayerCombat.Struck one : struck) {
                    double hit = one.hit() == null ? 0 : one.hit().total();
                    boolean inside = one.hit() != null && hit >= stats.minPhysical - 1e-9 && hit <= stats.maxPhysical + 1e-9;
                    inRange &= inside;
                    extras += one.spirit() ? 1 : 0;
                    list.append(list.length() == 0 ? "" : "; ").append(nameOf(one.monster()))
                            .append(one.spirit() ? " (extra strike)" : " (main strike)").append(": hit ")
                            .append(one.hit() == null ? "missed" : f2(hit)).append(" (inside ").append(range(stats))
                            .append(" = ").append(inside).append(')');
                }
                boolean nearStruck = false;
                boolean farStruck = false;
                for (PlayerCombat.Struck one : struck) {
                    nearStruck |= one.monster() == five.get(3);
                    farStruck |= one.monster() == five.get(4);
                }
                note("AC7 struck by the use: " + list + " -> " + struck.size() + " monsters (main + " + extras
                        + " extra; exactly 2 = " + (extras == 2) + "); too near struck = " + nearStruck
                        + ", too far struck = " + farStruck + "; every hit inside the range = " + inRange);
                double ratioMin = stats.minPhysical / plain.minPhysical;
                double ratioMax = stats.maxPhysical / plain.maxPhysical;
                note(String.format(java.util.Locale.ROOT, "AC7 hit range with Ancestral Call %s, unsupported %s: x%.4f "
                                + "and x%.4f (19%% less: x0.81, within 1%% = %b)",
                        range(stats), range(plain), ratioMin, ratioMax,
                        Math.abs(ratioMin / 0.81 - 1) < 0.01 && Math.abs(ratioMax / 0.81 - 1) < 0.01));
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                double spent = mana[0] - mana[1] + regen;
                note(String.format(java.util.Locale.ROOT, "AC7 mana spent by the use %.3f = the cost of one use %d "
                                + "(7 x 1.3 = 9.1): extra mana = %.3f", spent, stats.shownManaCost(),
                        spent - stats.shownManaCost()));
                double plainUpdates = 60 / plain.usesPerSecond;
                note(String.format(java.util.Locale.ROOT, "AC7 the use's attack lasted %d updates; one use of the "
                                + "unsupported skill lasts %.1f updates (%.1f ms): extra time = %.1f updates (within one "
                                + "update = %b)", attackUpdates, plainUpdates, 1000 / plain.usesPerSecond,
                        attackUpdates - plainUpdates, Math.abs(attackUpdates - plainUpdates) <= 1));
            });
        }

        // AC7: only the main target in range.
        private void singleMonster() {
            then(1, () -> {
                Monster main = five.get(0);
                zone.getInstance().removeMonstersNowIf(monster -> monster != main && !monster.isUnique());
                main.refillLife();
            });
            useOnce(false);
            then(1, () -> {
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                note("AC7 a single monster in range: struck " + struck.size() + " (" + (struck.isEmpty() ? "none"
                        : nameOf(struck.get(0).monster())) + "), only it = " + (struck.size() == 1
                        && struck.get(0).monster() == five.get(0)) + "; no exception (the scenario went on)");
            });
        }

        // AC8: Ground Slam refuses Ancestral Call; Molten Strike with it strikes two more and
        // throws its four balls from the main target only.
        private void groundSlamAndMolten() {
            then(1, () -> {
                Item slam = ItemGenerator.gem(GemType.GROUND_SLAM);
                club.getSockets().get(0).setGem(slam);
                club.getSockets().get(1).setGem(ancestralGem);
                player.refreshSkills();
                Skill slamSkill = skillOf(GemType.GROUND_SLAM);
                note("AC8 Ground Slam linked to Ancestral Call (club " + gemsOf(club) + "): supports \""
                        + slamSkill.describeSupports() + "\", Ancestral Call applied = "
                        + slamSkill.hasSupport(GemType.ANCESTRAL_CALL) + " (refused = "
                        + !slamSkill.hasSupport(GemType.ANCESTRAL_CALL) + ": Ancestral Call supports " + GemType.ANCESTRAL_CALL
                        .getTags() + " (MeleeSingleTarget), Ground Slam has " + GemType.GROUND_SLAM.getTags()
                        + "; T:activeskills ground_slam r6 has no MeleeSingleTarget); spirit strikes "
                        + slamSkill.computeStats(player).spiritStrikes);
                socketMolten(ancestralGem);
                // The five again, all alive with full life.
                for (int i = 1; i < 5; i++) {
                    Monster old = five.get(i);
                    five.set(i, addDrowned(old.getFeetX(), old.getFeetY(), 71 + i, LIFE));
                }
                five.get(0).refillLife();
                zone.getCombat().seedSkillEffects(28);
                Skill molten = skillOf(GemType.MOLTEN_STRIKE);
                note("AC8 Molten Strike linked to Ancestral Call: supports \"" + molten.describeSupports()
                        + "\", spirit strikes " + molten.computeStats(player).spiritStrikes + ", balls "
                        + molten.computeStats(player).strikeBalls);
                player.respawn(standX, standY);
                pointAtMonster(five.get(0));
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> {
            });
            then(80, () -> {
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false);
                placeMouse(MOUSE_AWAY);
            });
            then(1, () -> {
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                StringBuilder names = new StringBuilder();
                int extras = 0;
                for (PlayerCombat.Struck one : struck) {
                    names.append(names.length() == 0 ? "" : ", ").append(nameOf(one.monster()));
                    extras += one.spirit() ? 1 : 0;
                }
                java.util.List<MoltenEffects.MagmaBall> balls = zone.getCombat().getLog().getLastMagmaBalls();
                Monster main = five.get(0);
                boolean fromMain = true;
                for (MoltenEffects.MagmaBall ball : balls) {
                    double from = distanceFrom(main, ball.getLandX(), ball.getLandY());
                    fromMain &= from >= MoltenEffects.BALL_MIN_DISTANCE - 1e-6
                            && from <= MoltenEffects.BALL_MAX_DISTANCE + 1e-6;
                }
                note("AC8 Molten Strike with Ancestral Call: struck " + names + " (" + extras + " extra strikes); balls "
                        + "thrown " + balls.size() + " (four = " + (balls.size() == GemType.MOLTEN_STRIKE_BALLS)
                        + "), every ball landed 43.5 to 174 px from the main target (thrown from it only) = " + fromMain);
                zone.getCombat().forceAttackRolls(null);
            });
        }
    }

    // AC9: the three gems' tooltips in the open inventory, and Heavy Strike's with all three linked.
    static class AttackSupportsTooltip extends AttackSupportScript {
        @Override
        protected String name() {
            return "attack_supports_tooltip";
        }

        @Override
        protected void script() {
            then(1, () -> {
                put(bleedGem, 3, 1);
                put(momentumGem, 5, 1);
                put(ancestralGem, 7, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            Item[] gems = {bleedGem, momentumGem, ancestralGem};
            int[] columns = {3, 5, 7};
            String[] shots = {"attack_supports_tooltip_bleed", "attack_supports_tooltip_momentum",
                    "attack_supports_tooltip_ancestral"};
            for (int i = 0; i < 3; i++) {
                int at = i;
                then(2, () -> placeMouse(panel.cellCentre(columns[at], 1)));
                then(3, () -> {
                    FrameCapture.request(shots[at]);
                    GemType type = gems[at].getBase().getGem();
                    note("AC9 " + shots[at] + ": inventory open = " + panel.isOpen() + ", mouse on the gem = "
                            + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == gems[at])
                            + "; colour " + type.getColour() + "; tooltip lines: " + ItemTooltip.textOf(gems[at], player)
                            + "; picture poe/gems/" + type.getPicture() + ".png");
                });
            }
            then(1, () -> {
                pressKey(game, KeyEvent.VK_I, true);
                linkAllThree();
            });
            then(3, () -> {
                pressKey(game, KeyEvent.VK_I, false);
                placeMouse(zone.getHud().skillSlotCentre(slotOf(GemType.HEAVY_STRIKE)));
            });
            then(4, () -> {
                FrameCapture.request("attack_supports_tooltip");
                Skill skill = skillOf(GemType.HEAVY_STRIKE);
                SkillStats stats = skill.computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC9 attack_supports_tooltip: the mouse on skill slot %d: "
                                + "Heavy Strike linked to \"%s\" (vest %s); cost %.3f shown %d (7 x 1.2 x 1.1 x 1.3); "
                                + "hit %s; %.0f%% chance to bleed, bleeding x%.2f; %d extra strikes (%.0f%% less damage); "
                                + "%.0f%% attack speed per Momentum stack; inventory open = %b",
                        slotOf(GemType.HEAVY_STRIKE), skill.describeSupports(), gemsOf(vest), stats.manaCost,
                        stats.shownManaCost(), range(stats), stats.bleedChance, stats.bleedMultiplier, stats.spiritStrikes,
                        -stats.spiritStrikeDamage, stats.momentumSpeedPerStack, panel.isOpen()));
            });
        }
    }

    // AC10: Heavy Strike linked to all three, held down at a pack of ten bleeding Drowned.
    static class AttackSupportsFrameTime extends AttackSupportScript {
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private boolean measuring;
        private boolean wasAttacking;
        private int uses;
        private int mostBleeding;

        @Override
        protected String name() {
            return "attack_supports_frame_time";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!measuring) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            boolean attacking = player.getState() == Creature.State.ATTACK;
            uses += attacking && !wasAttacking ? 1 : 0;
            wasAttacking = attacking;
            int bleeding = 0;
            for (Monster monster : pack) {
                bleeding += monster.isBleeding() ? 1 : 0;
            }
            mostBleeding = Math.max(mostBleeding, bleeding);
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                zone.getCombat().forceBleedRolls(true);
                linkAllThree();
                moveAwayFromSpawn();
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{95 + (i / 5) * 60, (i % 5 - 2) * 45};
                }
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    Monster monster = addDrowned(at[0], at[1], 90 + i, 100000);
                    // Bleeding from the start (a weak bleed the strikes' stronger ones replace).
                    monster.bleed(1);
                    pack.add(monster);
                }
                note("setup: ten standing Drowned 95 to 155 px in front (life 100 000), all bleeding; Heavy Strike linked "
                        + "to " + skillOf(GemType.HEAVY_STRIKE).describeSupports() + " (vest " + gemsOf(vest) + "), its key "
                        + "held down; attack and bleed rolls forced to land");
            });
            then(5, () -> {
                pointAtMonster(pack.get(2));
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(20, () -> FrameCapture.request("attack_supports_frame_time"));
            then(1, () -> measuring = true);
            then(SAMPLE, () -> {
            });
            then(1, () -> {
                measuring = false;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                note(frameTimeSummary("AC10 Heavy Strike with the three supports, " + frames.size() + " updates", frames));
                note(frameLimits("AC10", frames));
                note("AC10 uses while measured " + uses + "; most Drowned bleeding at once " + mostBleeding
                        + "; momentum stacks at the end " + player.getMomentumStacks());
                zone.getCombat().forceAttackRolls(null);
                zone.getCombat().forceBleedRolls(null);
            });
        }
    }
}
