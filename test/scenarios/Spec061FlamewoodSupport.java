package scenarios;

import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.items.QuestRewards;
import Exile.combat.Requirements;
import Exile.combat.Skill;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 061-flamewood-support:
// Flamewood Support makes a totem throw a fire bolt at whoever hits it.
public final class Spec061FlamewoodSupport {
    private Spec061FlamewoodSupport() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("flamewood_numbers", FlamewoodNumbers::new);
        registry.register("flamewood_use", FlamewoodUse::new);
        registry.register("flamewood_tooltip", FlamewoodTooltip::new);
        registry.register("flamewood_frame_time", FlamewoodFrameTime::new);
    }

    // Spec 061: Flamewood Support. The gem is made by ItemGenerator.gem; it needs player level 8, so its
    // requirements are switched off with the testing kit's override (Item.ignoreRequirements, as Melee
    // Splash and Lifetap in splash_lifetap_*).
    abstract static class FlamewoodScript extends DecoyScript {
        protected Item flamewood;

        @Override
        protected void setUp() {
            flamewood = ItemGenerator.gem(GemType.FLAMEWOOD);
            flamewood.ignoreRequirements();
            FrameCapture.note(name() + ": Flamewood Support made by ItemGenerator.gem (the reward window offers it: "
                    + "QuestRewards a1q2b r99); it needs player level " + GemType.FLAMEWOOD.getPlayerLevelFor(1)
                    + ": its requirements switched off (Item.ignoreRequirements, the testing kit's override that "
                    + "Melee Splash and Lifetap use)");
            super.setUp();
        }

        // A walking Drowned (it notices, chases and is taunted as any) with this much life.
        protected Monster addWalkingDrowned(double x, double y, long seed, double life) {
            Monster monster = new Monster(x, y, seed);
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - x, player.getFeetY() - y));
            zone.getInstance().addMonsterNow(monster);
            monster.setMaximumLife(life);
            monster.refillLife();
            return monster;
        }

        // A spot of open sand where every offset (along a turn) is open ground: the player is moved
        // there and the turn returned.
        protected double placeOnOpenSand(double[][] offsets) {
            double[][] starts = {{0, 0}, {420, 120}, {380, -160}, {300, 260}, {-380, 200}, {260, 0}, {-300, -200},
                    {600, 300}, {-600, 300}, {0, 400}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                for (int step = 0; step < 24; step++) {
                    double turn = step * Math.PI / 12;
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, turn);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        paintGroundAround(zone, player);
                        return turn;
                    }
                }
            }
            player.respawn(startX, startY);
            paintGroundAround(zone, player);
            return 0;
        }

        protected static double distanceFrom(Monster monster, double x, double y) {
            return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
        }

        protected static String flameText(SkillEffects.AvengingFlame flame) {
            return String.format(java.util.Locale.ROOT, "landing point (%.1f, %.1f), radius %.1f px, fire damage %.2f, "
                            + "from the totem at (%.1f, %.1f)", flame.getLandX(), flame.getLandY(), flame.getRadius(),
                    flame.getFireDamage(), flame.getTotem().getFeetX(), flame.getTotem().getFeetY());
        }
    }

    // AC1, AC6: the gem's levels 1 to 6 against the tables, the constants, the fit table, Decoy Totem's
    // cost alone and with Flamewood, and the reward window's gem.
    static class FlamewoodNumbers extends FlamewoodScript {
        @Override
        protected String name() {
            return "flamewood_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                levels();
                fitTable();
                costs();
                reward();
                placeMouse(MOUSE_AWAY);
            });
            // The capture tool needs one picture: the player; the numbers are in the notes.
            then(3, () -> FrameCapture.request("flamewood_numbers"));
        }

        private void levels() {
            GemType type = GemType.FLAMEWOOD;
            note("AC1 " + type.getDisplayName() + ": colour " + type.getColour() + " (T:skillgems r751 GemColour 1), tags \""
                    + type.tagLine() + "\" (T:gemeffects SupportFlamewood GemTags strength, support, totem, "
                    + "grants_active_skill, spell, area, fire, projectile, trigger), cost multiplier "
                    + type.getCostMultiplier() + "% (table 140), experience type " + GemLevels.experienceType(type)
                    + " (T:skillgems r751 GemProgression8, equal = " + "GemProgression8".equals(GemLevels.experienceType(type))
                    + "), last level " + GemLevels.lastLevel(type) + ", requirement split "
                    + Requirements.of(flamewood).line() + " (T:skillgems r751 Str 60 %, Int 40 %), picture poe/gems/"
                    + type.getPicture() + ".png (Art/2DItems/Gems/Support/Flamewood.dds)");
            int[] playerLevels = {8, 10, 13, 17, 21, 25};
            int[] damage = {80, 83, 86, 89, 92, 95};
            int[] extra = {0, 0, 0, 1, 1, 1};
            for (int level = 1; level <= 6; level++) {
                int i = level - 1;
                boolean equal = type.getPlayerLevelFor(level) == playerLevels[i] && type.getCostMultiplier() == 140
                        && GemType.flamewoodDamagePercent(level) == damage[i]
                        && GemType.flamewoodRadiusUnits(level) == 13 + extra[i];
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: player level %d (table %d), cost x%d%% (table "
                                + "140), Avenging Flame fire damage %.0f%% of the totem's maximum life (table %d), extra "
                                + "radius %d units (table %d) -> radius %d units = %.1f px: equal = %b "
                                + "(T:grantedeffectsperlevel SupportFlamewood r%d; T:grantedeffectstatsetsperlevel "
                                + "AvengingFlame r%d AdditionalStatsValues)", level, type.getPlayerLevelFor(level),
                        playerLevels[i], type.getCostMultiplier(), GemType.flamewoodDamagePercent(level), damage[i],
                        GemType.flamewoodRadiusUnits(level) - 13, extra[i], GemType.flamewoodRadiusUnits(level),
                        GemType.flamewoodRadius(level), equal, 77275 + level, 78312 + level));
            }
            note(String.format(java.util.Locale.ROOT, "AC1 constants: base radius %d units = %.1f px at %.1f px per unit "
                            + "(T:grantedeffectstatsets AvengingFlame ConstantStatsValues [13]; the px scale is TODO R1's, "
                            + "unverified), trigger cooldown %d ms (T:grantedeffectsperlevel AvengingFlame r78981 Cooldown), "
                            + "flight time %d ms = %d updates (NOT in the tables: the spec's 500 ms)",
                    GemType.FLAMEWOOD_RADIUS_UNITS, GemType.FLAMEWOOD_RADIUS_UNITS * Player.PIXELS_PER_UNIT,
                    Player.PIXELS_PER_UNIT, GemType.FLAMEWOOD_COOLDOWN_MILLIS, GemType.FLAMEWOOD_FLIGHT_MILLIS,
                    SkillEffects.FLAME_FLIGHT_UPDATES));
            for (int level = 1; level <= 6; level += 3) {
                note("AC1 tooltip lines at level " + level + ": " + type.tagLine() + " | " + type.describe(level));
            }
        }

        // Every skill of the build with the supports that fit it.
        private void fitTable() {
            java.util.List<String> fitsFlamewood = new java.util.ArrayList<>();
            for (GemType skill : GemType.values()) {
                if (skill.isSupport()) {
                    continue;
                }
                StringBuilder fits = new StringBuilder();
                for (GemType support : GemType.values()) {
                    if (support.isSupport() && support.supports(skill.getTags())) {
                        fits.append(fits.length() == 0 ? "" : ", ").append(support.getDisplayName().replace(" Support", ""));
                    }
                }
                if (GemType.FLAMEWOOD.supports(skill.getTags())) {
                    fitsFlamewood.add(skill.getDisplayName());
                }
                note("AC1 fit table: " + skill.getDisplayName() + " (tags " + skill.getTags() + ") <- "
                        + (fits.length() == 0 ? "none" : fits) + "; Flamewood fits = " + GemType.FLAMEWOOD.supports(skill.getTags()));
            }
            note("AC1 Flamewood fits " + fitsFlamewood + " (Decoy Totem only = " + fitsFlamewood.equals(
                    java.util.List.of(GemType.DECOY_TOTEM.getDisplayName())) + ")");
        }

        // Decoy Totem level 1 alone and linked to Flamewood, on a level 4 Marauder made for the numbers.
        private void costs() {
            Item alone = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Player who = totemPlayer(alone, 4);
            SkillStats plain = skillOfGem(who, alone).computeStats(who);
            Item linkedGem = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Item support = ItemGenerator.gem(GemType.FLAMEWOOD);
            support.ignoreRequirements();
            Player linkedPlayer = totemPlayer(linkedGem, 4);
            wearVigilant(linkedPlayer, linkedGem, support, null);
            Skill linked = skillOfGem(linkedPlayer, linkedGem);
            SkillStats stats = linked.computeStats(linkedPlayer);
            double mana = linkedPlayer.getMana();
            Player.SkillUse used = use(linkedPlayer, linkedGem);
            note(String.format(java.util.Locale.ROOT, "AC1 Decoy Totem level 1 alone: cost %.2f, shown \"%s\" (9 = %b); "
                            + "linked to \"%s\": cost %.2f (9 x 1.40 = 12.6: %b), shown \"%s\" (SkillStats.shownManaCost, "
                            + "Math.round: 13), flamewood level in the numbers %d; a use -> %s, mana %.2f -> %.2f (spent %.2f)",
                    plain.manaCost, plain.costText(), Math.abs(plain.manaCost - 9) < 1e-9, linked.describeSupports(),
                    stats.manaCost, Math.abs(stats.manaCost - 12.6) < 1e-9, stats.costText(), stats.flamewoodLevel, used,
                    mana, linkedPlayer.getMana(), mana - linkedPlayer.getMana()));
        }

        // AC6: the gem of the reward window's row, socketed with the testing kit's override.
        private void reward() {
            QuestRewards.Offer offer = QuestRewards.get().offer("a1q2b");
            StringBuilder list = new StringBuilder();
            Item rewardGem = null;
            int count = 0;
            for (QuestRewards.Offered offered : offer.itemsFor(CharacterClass.MARAUDER)) {
                list.append(list.length() == 0 ? "" : "; ").append(offered.name()).append(" (T:questrewards r")
                        .append(offered.reward().row()).append(", ").append(offered.reward().baseId()).append(", built = ")
                        .append(offered.isBuilt()).append(')');
                count++;
                if (offered.gem() == GemType.FLAMEWOOD) {
                    rewardGem = offered.makeItem();
                }
            }
            note("AC6 The Caged Brute, Nessa's offer a1q2b for the Marauder (" + count + " gems): " + list);
            if (rewardGem == null) {
                note("AC6 no Flamewood row in the offer");
                return;
            }
            note("AC6 the gem made from the Gems/SupportGemFlamewood row: " + gem(rewardGem) + ", base "
                    + rewardGem.getBase() + ", Flamewood = " + (rewardGem.getBase().getGem() == GemType.FLAMEWOOD)
                    + ", level 1 = " + (rewardGem.getGemLevel() == 1) + ", picture poe/" + rewardGem.getBase().getPicture()
                    + ".png");
            Item decoyGem = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Player who = totemPlayer(decoyGem, 4);
            wearVigilant(who, decoyGem, rewardGem, null);
            boolean before = skillOfGem(who, decoyGem).hasSupport(GemType.FLAMEWOOD);
            boolean enabledBefore = who.isGemEnabled(rewardGem);
            rewardGem.ignoreRequirements();
            who.refreshSkills();
            boolean after = skillOfGem(who, decoyGem).hasSupport(GemType.FLAMEWOOD);
            note("AC6 the reward gem socketed next to Decoy Totem in a Plate Vest on a level 4 Marauder: enabled "
                    + enabledBefore + " and applied " + before + " without the override (needs level 8: "
                    + Requirements.of(rewardGem).line() + "); with the testing kit's override (Item.ignoreRequirements): "
                    + "enabled " + who.isGemEnabled(rewardGem) + ", applied " + after + " (supports \""
                    + skillOfGem(who, decoyGem).describeSupports() + "\")");
        }
    }

    // AC2-AC4 in The Twilight Strand: Decoy Totem with a level 1 Flamewood cast 300 px away, two taunted
    // Drowned hitting it; then the same with no Flamewood, then with a level 4 one.
    static class FlamewoodUse extends FlamewoodScript {
        private static final double DROWNED_LIFE = 400;
        private static final int NO_GEM_UPDATES = 360;
        private static final int NEAR_DELAY = 12;
        private int tick;
        private int phase;
        private int releaseAt = -1;
        private boolean pressWhenReady;
        private double turn;
        private double standX;
        private double standY;
        private double manaBefore;
        private boolean wasOnCooldown;
        private int placedSeen;
        private Totem totem;
        private int sincePlaced = -1;
        private int hitsSeen;
        private int flamesSeen;
        private int phaseFlamesStart;
        private final java.util.List<Monster> attackers = new java.util.ArrayList<>();
        private Monster outside;
        private Monster weak;
        private final java.util.List<Integer> hitTicks = new java.util.ArrayList<>();
        private final java.util.List<Integer> boltTicks = new java.util.ArrayList<>();
        private final java.util.List<SkillEffects.AvengingFlame> phaseFlames = new java.util.ArrayList<>();
        private final java.util.Set<SkillEffects.AvengingFlame> reported = new java.util.HashSet<>();
        private int shotBAt = -1;
        private int shotCAt = -1;
        private double playerLifeBefore;
        private double experienceBefore;
        private double totemLifeBeforeLanding;
        private int totemHitsBeforeLanding;
        private boolean playerMoved;
        private int diedAt = -1;
        private int boltsAtDeath;
        private int boltsBeforeDeath;

        @Override
        protected String name() {
            return "flamewood_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                wearVigilant(player, decoy, flamewood, null);
                double[][] layout = {{0, 0}, {100, 0}, {200, 0}, {300, 0}, {360, 0}, {400, 0}, {450, 0}, {360, 160},
                        {360, -160}, {300, 120}, {300, -120}, {420, 120}, {420, -120}};
                turn = placeOnOpenSand(layout);
                standX = player.getFeetX();
                standY = player.getFeetY();
                Skill skill = skillOf(GemType.DECOY_TOTEM);
                SkillStats stats = skill.computeStats(player);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f), Decoy Totem "
                                + "linked in a Plate Vest: %s; skill \"%s\" supported by \"%s\", cost %.2f (shown \"%s\"), "
                                + "Flamewood level in its numbers %d; the player at (%.0f, %.0f), turn %.0f degrees",
                        player.getLevel(), player.getLife(), player.getMana(), gemsOf(player.getEquipment()
                                .get(EquipmentSlot.BODY_ARMOUR)), skill.getType().getDisplayName(), skill.describeSupports(),
                        stats.manaCost, stats.costText(), stats.flamewoodLevel, standX, standY, Math.toDegrees(turn)));
                linkResults();
                deathRule();
            });
            then(10, () -> {
                aimAt(300);
                manaBefore = player.getMana();
                phase = 1;
                press();
            });
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        // AC4: Flamewood linked to each skill on a Marauder made for the numbers (the existing rule:
        // Player.refreshSkills applies a support only when GemType.supports says it fits).
        private void linkResults() {
            for (GemType type : java.util.List.of(GemType.DECOY_TOTEM, GemType.HEAVY_STRIKE, GemType.VITALITY,
                    GemType.FIREBALL, GemType.GROUND_SLAM, GemType.MOLTEN_STRIKE, GemType.LEAP_SLAM,
                    GemType.ENDURING_CRY)) {
                Item gem = ItemGenerator.gem(type);
                gem.ignoreRequirements();
                Item support = ItemGenerator.gem(GemType.FLAMEWOOD);
                support.ignoreRequirements();
                // A Plate Vest with a socket of the skill's colour linked to a red one (Fireball is blue).
                Player who = new Player(CharacterClass.MARAUDER, 0, 0);
                who.setLevel(10);
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(type.getColour(), SocketColour.RED), new boolean[]{true, false});
                vest.getSockets().get(0).setGem(gem);
                vest.getSockets().get(1).setGem(support);
                who.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                who.refreshSkills();
                Skill skill = skillOfGem(who, gem);
                boolean applied = skill != null && skill.hasSupport(GemType.FLAMEWOOD);
                note("AC4 link: Flamewood linked to " + type.getDisplayName() + " -> " + (applied ? "accepted" : "refused")
                        + " (refused = " + !applied + "; supports \"" + (skill == null ? "" : skill.describeSupports())
                        + "\")");
            }
        }

        // AC4: the hit that kills a flamewood totem, on a totem made for the numbers (its trigger ready):
        // the same calls as a monster's landed blow (Totem.takeHit then Totem.struckBy).
        private void deathRule() {
            Totem test = new Totem(player, 0, 0, 4, 0, GemType.TOTEM_DURATION_MILLIS);
            int[] launched = {0};
            test.makeFlamewood(1, (t, m) -> launched[0]++);
            Monster hitter = new Monster(0, 0, 6101);
            test.takeHit(Damage.physical(1000), new java.util.Random(1));
            test.struckBy(hitter);
            note("AC4 death rule (reference F6, unverified; the rule chosen: the hit that kills the totem still "
                    + "triggers when the trigger is ready): a totem of " + f1(test.getMaximumLife()) + " life hit for 1000, "
                    + "died = " + test.hasDied() + ", bolts launched by that hit = " + launched[0] + " (triggers = "
                    + (launched[0] == 1) + ")");
        }

        private void aimAt(double distance) {
            double[] at = turned(new double[]{distance, 0}, turn);
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(at[0]), zone.getCamera().toScreenY(at[1])));
        }

        private void press() {
            pressKey(game, keyOf(GemType.DECOY_TOTEM), true);
            releaseAt = tick + 1;
        }

        // A point at this distance from (x, y) across the run's line, on the side that is open ground.
        private double[] across(double x, double y, double distance, int side) {
            double px = -Math.sin(turn);
            double py = Math.cos(turn);
            for (int sign : new int[]{side, -side}) {
                double[] at = {x + px * distance * sign, y + py * distance * sign};
                if (zone.isOpenGround(at[0], at[1])) {
                    return at;
                }
            }
            return new double[]{x + px * distance * side, y + py * distance * side};
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (phase == 0) {
                return;
            }
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, keyOf(GemType.DECOY_TOTEM), false);
                releaseAt = -1;
            }
            if (pressWhenReady && !player.getCooldowns().isOnCooldown(decoy) && player.getState() != Creature.State.ATTACK) {
                pressWhenReady = false;
                player.placeAt(standX, standY);
                aimAt(300);
                manaBefore = player.getMana();
                press();
            }
            boolean onCooldown = player.getCooldowns().isOnCooldown(decoy);
            if (onCooldown && !wasOnCooldown) {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                SkillStats stats = skillOf(GemType.DECOY_TOTEM).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC4 phase %d: Decoy Totem used (supports \"%s\"): cost %.2f "
                                + "before rounding, shown \"%s\"; mana %.2f -> %.2f, spent %.2f with this update's "
                                + "regeneration %.3f added back (= the shown %d: %b)", phase,
                        skillOf(GemType.DECOY_TOTEM).describeSupports(), stats.manaCost, stats.costText(), manaBefore,
                        player.getMana(), manaBefore - player.getMana() + regen, regen, stats.shownManaCost(),
                        Math.abs(manaBefore - player.getMana() + regen - stats.shownManaCost()) < 0.01));
            }
            wasOnCooldown = onCooldown;
            if (zone.getCombat().getLog().getTotemsPlaced() > placedSeen) {
                placedSeen = zone.getCombat().getLog().getTotemsPlaced();
                totem = zone.getCombat().getLog().getLastTotem();
                sincePlaced = 0;
                hitsSeen = 0;
                hitTicks.clear();
                boltTicks.clear();
                phaseFlames.clear();
                diedAt = -1;
                placed();
            } else if (sincePlaced >= 0) {
                sincePlaced++;
            }
            if (sincePlaced == NEAR_DELAY) {
                addNearDrowned();
            }
            followTotem();
            switch (phase) {
                case 1 -> levelOneRun();
                case 2 -> noGemRun();
                case 3 -> levelFourRun();
                default -> {
                }
            }
        }

        // A new totem: the old monsters go, two fresh Drowned about 40 px apart stand 60 and 100 px beyond
        // it. The far one stands 12 px off the line: straight behind the near one, the near one's body
        // keeps it out of reach for good (monsters keep 46 px apart, they swing from 70 px).
        private void placed() {
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            attackers.clear();
            outside = null;
            weak = null;
            double[] far = turned(new double[]{399.3, 12}, turn);
            attackers.add(null);
            attackers.add(addWalkingDrowned(far[0], far[1], 6120 + phase, DROWNED_LIFE));
        }

        // The near Drowned joins NEAR_DELAY updates after the far one (test only): the far one walks
        // into reach first, so its blows land about 55 updates after the near one's, inside the 1000 ms
        // cooldown that the near one's hits start.
        private void addNearDrowned() {
            double[] near = turned(new double[]{360, 0}, turn);
            double[] far = turned(new double[]{399.3, 12}, turn);
            attackers.set(0, addWalkingDrowned(near[0], near[1], 6110 + phase, DROWNED_LIFE));
            note(String.format(java.util.Locale.ROOT, "phase %d: totem placed at (%.1f, %.1f), %.1f px from the player; "
                            + "maximum life %.0f (43 = %b), Flamewood level %d, trigger ready %b; two Drowned (life %.0f, "
                            + "test only) %.1f and %.1f px from the totem, %.1f px apart (the near one added %d updates "
                            + "after the totem, the far one with it)", phase, totem.getFeetX(), totem.getFeetY(),
                    Math.hypot(totem.getFeetX() - standX, totem.getFeetY() - standY), totem.getMaximumLife(),
                    totem.getMaximumLife() == 43, totem.getFlamewoodLevel(), totem.isTriggerReady(), DROWNED_LIFE,
                    distanceFrom(attackers.get(0), totem.getFeetX(), totem.getFeetY()),
                    Math.hypot(far[0] - totem.getFeetX(), far[1] - totem.getFeetY()),
                    Math.hypot(near[0] - far[0], near[1] - far[1]), NEAR_DELAY));
        }

        // The hits that landed on the totem and the bolts launched since the last update.
        private void followTotem() {
            if (totem == null) {
                return;
            }
            while (hitsSeen < totem.getBlowsLanded()) {
                hitsSeen++;
                hitTicks.add(sincePlaced);
                note(String.format(java.util.Locale.ROOT, "phase %d: hit %d on the totem at update %d (%.2f s) after it "
                                + "was placed: totem life %.1f / %.0f, bolts launched %d, hits during the cooldown %d, "
                                + "trigger cooldown left %d ms", phase, hitsSeen, sincePlaced, sincePlaced / 60.0,
                        totem.getLife(), totem.getMaximumLife(), totem.getBoltsLaunched(), totem.getHitsDuringCooldown(),
                        totem.getTriggerMillisLeft()));
            }
            if (totem.hasDied() && diedAt < 0) {
                diedAt = sincePlaced;
                boltsAtDeath = totem.getBoltsLaunched();
            }
            java.util.List<SkillEffects.AvengingFlame> all = zone.getCombat().getAvengingFlames();
            while (flamesSeen < all.size()) {
                SkillEffects.AvengingFlame flame = all.get(flamesSeen++);
                phaseFlames.add(flame);
                boltTicks.add(sincePlaced);
                launched(flame);
            }
            for (SkillEffects.AvengingFlame flame : phaseFlames) {
                if (flame.hasLanded() && reported.add(flame)) {
                    landed(flame);
                }
            }
        }

        private void launched(SkillEffects.AvengingFlame flame) {
            int number = phaseFlames.size();
            Monster attacker = flame.getAttacker();
            note(String.format(java.util.Locale.ROOT, "phase %d: bolt %d launched at update %d (%.2f s) after the totem "
                            + "was placed, at the Drowned that hit it (%s); %s; landing point %.1f px from the attacker "
                            + "now; totem life now %.1f of %.0f (damage uses the maximum: %.0f%% x %.0f = %.2f)", phase,
                    number, sincePlaced, sincePlaced / 60.0, attacker == attackers.get(0) ? "the near one"
                            : attacker == attackers.get(1) ? "the far one" : "another", flameText(flame),
                    distanceFrom(attacker, flame.getLandX(), flame.getLandY()), totem.getLife(), totem.getMaximumLife(),
                    GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()), totem.getMaximumLife(),
                    GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()) / 100 * totem.getMaximumLife()));
            if (phase != 1) {
                return;
            }
            if (number == 1) {
                // A third Drowned, standing (test only), 150 px from the landing point across the line: outside.
                double[] at = across(flame.getLandX(), flame.getLandY(), 150, 1);
                outside = addDrowned(at[0], at[1], 6130, DROWNED_LIFE);
                shotBAt = tick + SkillEffects.FLAME_FLIGHT_UPDATES - 8;
                note(String.format(java.util.Locale.ROOT, "phase 1: a third Drowned (standing, life %.0f) put %.1f px "
                        + "from bolt 1's landing point", DROWNED_LIFE, distanceFrom(outside, flame.getLandX(), flame.getLandY())));
            } else if (number == 2) {
                // The player stands in the bolt's area; a weak Drowned (10 life) too, for the kill's experience.
                double[] me = across(flame.getLandX(), flame.getLandY(), 55, -1);
                player.placeAt(me[0], me[1]);
                playerMoved = true;
                double[] at = across(flame.getLandX(), flame.getLandY(), 45, 1);
                weak = addDrowned(at[0], at[1], 6140, 10);
                playerLifeBefore = player.getLife();
                experienceBefore = player.getExperience();
                totemLifeBeforeLanding = totem.getLife();
                totemHitsBeforeLanding = totem.getBlowsLanded();
                note(String.format(java.util.Locale.ROOT, "phase 1: for bolt 2 the player is put %.1f px from its landing "
                                + "point (inside the %.1f px radius), life %.1f; a weak Drowned (life 10, test only) %.1f px "
                                + "from it; player experience %.0f", Math.hypot(player.getFeetX() - flame.getLandX(),
                                player.getFeetY() - flame.getLandY()), flame.getRadius(), playerLifeBefore,
                        distanceFrom(weak, flame.getLandX(), flame.getLandY()), experienceBefore));
            }
        }

        private void landed(SkillEffects.AvengingFlame flame) {
            int number = phaseFlames.indexOf(flame) + 1;
            double expected = GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()) / 100 * totem.getMaximumLife();
            StringBuilder inside = new StringBuilder();
            boolean exact = true;
            for (Monster monster : zone.getInstance().getMonsters()) {
                double distance = distanceFrom(monster, flame.getLandX(), flame.getLandY());
                int at = flame.getBurned().indexOf(monster);
                boolean burned = at >= 0;
                exact &= burned == (distance <= flame.getRadius()) || (monster.isDead() && !burned);
                inside.append(String.format(java.util.Locale.ROOT, "%s %.1f px (%s the radius): burned = %b%s; ",
                        label(monster),
                        distance, distance <= flame.getRadius() ? "inside" : "outside", burned,
                        burned ? String.format(java.util.Locale.ROOT, ", life lost %.2f (now %.1f, dead %b)",
                                flame.getLifeLost().get(at), monster.getLife(), monster.isDead()) : ""));
            }
            note(String.format(java.util.Locale.ROOT, "phase %d: bolt %d landed at update %d: %s; damage per burned "
                            + "monster %.2f (level %d: %.0f%% x the totem's maximum life %.0f = %.2f, within 0.1 = %b; fire "
                            + "resistance of a normal Drowned %.0f%%); %s burned = exactly those inside = %b", phase, number,
                    sincePlaced, flameText(flame), flame.getFireDamage(), totem.getFlamewoodLevel(),
                    GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()), totem.getMaximumLife(), expected,
                    Math.abs(flame.getFireDamage() - expected) <= 0.1, fireResistance(), inside, exact));
            if (phase == 1 && number == 1) {
                // After the landing flash has faded (20 updates): the life bars show what it did.
                shotCAt = tick + 24;
            }
            if (phase == 1 && number == 2 && playerMoved) {
                note(String.format(java.util.Locale.ROOT, "AC3 bolt 2 and the player: life %.1f -> %.1f (unchanged = %b); "
                                + "totem life %.1f -> %.1f with %d Drowned hits in between (the bolt does not hurt it: "
                                + "only monsters are hit); weak Drowned dead = %b, burned = %b; player experience %.0f -> %.0f "
                                + "(gained %.0f: the kill is the player's)", playerLifeBefore, player.getLife(),
                        player.getLife() == playerLifeBefore, totemLifeBeforeLanding, totem.getLife(),
                        totem.getBlowsLanded() - totemHitsBeforeLanding, weak.isDead(), flame.getBurned().contains(weak),
                        experienceBefore, (double) player.getExperience(), player.getExperience() - experienceBefore));
                player.placeAt(standX, standY);
                playerMoved = false;
            }
            if (phase == 1 && number >= 2 && totem.getLife() < totem.getMaximumLife()) {
                note(String.format(java.util.Locale.ROOT, "AC3 bolt %d with the totem hurt (life %.1f of %.0f): damage "
                                + "%.2f = %.0f%% of the maximum %.0f (not of the current life: %.2f) = %b", number,
                        flame.getTotem().getLife(), totem.getMaximumLife(), flame.getFireDamage(),
                        GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()), totem.getMaximumLife(),
                        GemType.flamewoodDamagePercent(totem.getFlamewoodLevel()) / 100 * totem.getLife(),
                        Math.abs(flame.getFireDamage() - expected) < 1e-9));
            }
        }

        private String label(Monster monster) {
            return monster == outside ? "third Drowned" : monster == weak ? "weak Drowned"
                    : attackers.indexOf(monster) == 0 ? "near Drowned" : attackers.indexOf(monster) == 1 ? "far Drowned"
                    : monster.getTypeName() + " (far away, not part of the test)";
        }

        // The fire resistance a normal Drowned of this zone has (0 when it has none).
        private double fireResistance() {
            Monster probe = attackers.size() < 2 ? null : attackers.get(1);
            return probe == null ? 0 : probe.getResistances()[0];
        }

        private void levelOneRun() {
            if (sincePlaced == NEAR_DELAY + 3) {
                FrameCapture.request("flamewood_a");
                note("AC2 flamewood_a: the totem standing, the Drowned approaching; bolts launched "
                        + totem.getBoltsLaunched() + ", in the air " + zone.getCombat().countFlamesInFlight());
            }
            if (shotBAt >= 0 && tick == shotBAt) {
                FrameCapture.request("flamewood_b");
                note("AC2 flamewood_b: bolt 1 in the air (" + zone.getCombat().countFlamesInFlight() + " in flight), its landing ring "
                        + "drawn at its radius");
            }
            if (shotCAt >= 0 && tick == shotCAt) {
                FrameCapture.request("flamewood_c");
                StringBuilder lives = new StringBuilder();
                for (Monster monster : zone.getInstance().getMonsters()) {
                    lives.append(String.format(java.util.Locale.ROOT, "%s life %.1f / %.0f; ", label(monster),
                            monster.getLife(), monster.getMaximumLife()));
                }
                note("AC2 flamewood_c: after bolt 1: " + lives);
            }
            if (totem != null && totem.isDead() && zone.getCombat().countFlamesInFlight() == 0 && !playerMoved) {
                summary();
                // Phase 2: the same cast without Flamewood.
                wearVigilant(player, decoy, null, null);
                phase = 2;
                pressWhenReady = true;
                totem = null;
            }
        }

        private void summary() {
            int minGap = Integer.MAX_VALUE;
            for (int i = 1; i < boltTicks.size(); i++) {
                minGap = Math.min(minGap, boltTicks.get(i) - boltTicks.get(i - 1));
            }
            java.util.List<Integer> hitGaps = new java.util.ArrayList<>();
            for (int i = 1; i < hitTicks.size(); i++) {
                hitGaps.add(hitTicks.get(i) - hitTicks.get(i - 1));
            }
            note(String.format(java.util.Locale.ROOT, "AC3 phase 1 summary: totem maximum life %.0f; Drowned hits on it "
                            + "%d at updates %s (gaps %s updates); bolts launched %d at updates %s; hits during the "
                            + "cooldown %d (hits %d = bolts %d + hits during the cooldown %d: %b); shortest gap between "
                            + "two bolts %s updates = %s ms (at least 1000 ms = %b); the totem %s",
                    totem.getMaximumLife(), totem.getBlowsLanded(), hitTicks, hitGaps, totem.getBoltsLaunched(), boltTicks,
                    totem.getHitsDuringCooldown(), totem.getBlowsLanded(), totem.getBoltsLaunched(),
                    totem.getHitsDuringCooldown(),
                    totem.getBlowsLanded() == totem.getBoltsLaunched() + totem.getHitsDuringCooldown(),
                    minGap == Integer.MAX_VALUE ? "-" : String.valueOf(minGap),
                    minGap == Integer.MAX_VALUE ? "-" : String.valueOf(minGap * 1000 / 60),
                    minGap == Integer.MAX_VALUE || minGap >= 60, totem.hasDied() ? "died at update " + diedAt
                            + " (bolts launched by then " + boltsAtDeath + ")" : "ran out of time (expired)"));
        }

        private void noGemRun() {
            if (totem == null) {
                return;
            }
            if (sincePlaced == 0) {
                phaseFlamesStart = zone.getCombat().getAvengingFlames().size();
            }
            if (sincePlaced == NO_GEM_UPDATES || (totem.isDead() && sincePlaced > 0)) {
                note(String.format(java.util.Locale.ROOT, "AC3 phase 2 (Decoy Totem without Flamewood): %d updates, Drowned "
                                + "hits on the totem %d, Flamewood level %d, bolts launched by it %d, Avenging Flames in the "
                                + "zone %d -> %d (zero bolts = %b); totem life %.1f of %.0f", sincePlaced,
                        totem.getBlowsLanded(), totem.getFlamewoodLevel(), totem.getBoltsLaunched(), phaseFlamesStart,
                        zone.getCombat().getAvengingFlames().size(), zone.getCombat().getAvengingFlames().size() == phaseFlamesStart
                                && totem.getBoltsLaunched() == 0, totem.getLife(), totem.getMaximumLife()));
                // Phase 3: a level 4 Flamewood.
                flamewood.setGemLevelAndExperience(4, GemLevels.experienceFor(GemType.FLAMEWOOD, 4));
                wearVigilant(player, decoy, flamewood, null);
                note("phase 3: " + gem(flamewood) + " linked to Decoy Totem (supports \""
                        + skillOf(GemType.DECOY_TOTEM).describeSupports() + "\")");
                phase = 3;
                pressWhenReady = true;
                totem = null;
            }
        }

        private void levelFourRun() {
            if (totem == null || phaseFlames.isEmpty() || !phaseFlames.get(0).hasLanded() || !reported.contains(phaseFlames.get(0))) {
                if (totem != null && sincePlaced > 600) {
                    note("AC3 phase 3: no bolt within 10 s");
                    finish();
                }
                return;
            }
            SkillEffects.AvengingFlame flame = phaseFlames.get(0);
            note(String.format(java.util.Locale.ROOT, "AC3 gem level 4: radius %.1f px = %d units x %.1f (14 units = "
                            + "121.8 px, within 1 px of 122 = %b), damage %.2f = 89%% x %.0f = %.2f (= %b)",
                    flame.getRadius(), GemType.flamewoodRadiusUnits(4), Player.PIXELS_PER_UNIT,
                    Math.abs(flame.getRadius() - 122) <= 1, flame.getFireDamage(), totem.getMaximumLife(),
                    0.89 * totem.getMaximumLife(), Math.abs(flame.getFireDamage() - 0.89 * totem.getMaximumLife()) < 1e-9));
            finish();
        }

        private void finish() {
            phase = 0;
            pressKey(game, keyOf(GemType.DECOY_TOTEM), false);
            game.stop();
        }
    }

    // AC5: the gem's tooltip in the bag, then the supported Decoy Totem's on the skill bar.
    static class FlamewoodTooltip extends FlamewoodScript {
        @Override
        protected String name() {
            return "flamewood_tooltip";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                wearVigilant(player, decoy, null, null);
                put(flamewood, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> {
                FrameCapture.request("flamewood_tooltip_gem");
                note("AC5 flamewood_tooltip_gem: inventory open = " + panel.isOpen() + ", mouse on the gem = "
                        + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == flamewood) + "; colour "
                        + GemType.FLAMEWOOD.getColour() + "; tooltip lines: " + ItemTooltip.textOf(flamewood, player)
                        + "; picture poe/gems/" + GemType.FLAMEWOOD.getPicture() + ".png (its own item art, "
                        + "Art/2DItems/Gems/Support/Flamewood.dds)");
            });
            then(1, () -> {
                SkillStats alone = skillOf(GemType.DECOY_TOTEM).computeStats(player);
                note("AC5 Decoy Totem alone: cost line \"Cost: " + alone.costText() + "\"");
                bag.remove(flamewood);
                wearVigilant(player, decoy, flamewood, null);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> {
                pressKey(game, KeyEvent.VK_I, false);
                placeMouse(zone.getHud().skillSlotCentre(slotOf(GemType.DECOY_TOTEM)));
            });
            then(4, () -> {
                FrameCapture.request("flamewood_tooltip_totem");
                Skill skill = skillOf(GemType.DECOY_TOTEM);
                SkillStats stats = skill.computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC5 flamewood_tooltip_totem: the mouse on skill slot %d: "
                                + "Decoy Totem linked to \"%s\" (body armour %s); cost line \"Cost: %s\" (exact %.2f; "
                                + "higher than 9 = %b); inventory open = %b", slotOf(GemType.DECOY_TOTEM),
                        skill.describeSupports(), gemsOf(player.getEquipment().get(EquipmentSlot.BODY_ARMOUR)),
                        stats.costText(), stats.manaCost, stats.shownManaCost() > 9, panel.isOpen()));
            });
        }
    }

    // AC7: a flamewood totem with ten taunted Drowned hitting it, 300 updates of frame times.
    static class FlamewoodFrameTime extends FlamewoodScript {
        private static final int PLAYER_LEVEL = 30;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private boolean measuring;
        private int placedSeen;
        private double turn;
        private Totem totem;

        @Override
        protected String name() {
            return "flamewood_frame_time";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (zone.getCombat().getLog().getTotemsPlaced() > placedSeen) {
                placedSeen = zone.getCombat().getLog().getTotemsPlaced();
                totem = zone.getCombat().getLog().getLastTotem();
                // Ten Drowned (test only: 100 000 life) in two rings around the totem; taunted, they hit it.
                for (int i = 0; i < 10; i++) {
                    double angle = Math.PI * 2 * i / 10;
                    double distance = i % 2 == 0 ? 70 : 110;
                    pack.add(addWalkingDrowned(totem.getFeetX() + Math.cos(angle) * distance,
                            totem.getFeetY() + Math.sin(angle) * distance, 6150 + i, 100000));
                }
            }
            if (measuring) {
                frames.add(game.getLastFrameMillis());
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                // The totem's life is the player's level's (test only: level 30 so it stands 300 updates).
                player.setLevel(PLAYER_LEVEL);
                wearVigilant(player, decoy, flamewood, null);
                double[][] layout = {{0, 0}, {300, 0}, {190, 0}, {410, 0}, {300, 110}, {300, -110}};
                turn = placeOnOpenSand(layout);
                double[] at = turned(new double[]{300, 0}, turn);
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(at[0]), zone.getCamera().toScreenY(at[1])));
            });
            then(2, () -> pressKey(game, keyOf(GemType.DECOY_TOTEM), true));
            // The cast lasts 60 updates: measured once the totem stands and the Drowned are added.
            then(80, () -> pressKey(game, keyOf(GemType.DECOY_TOTEM), false));
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "setup: player level %d (test only), Decoy Totem with \"%s\"; "
                                + "totem placed = %b, life %.0f, ten Drowned (100 000 life, test only) around it",
                        PLAYER_LEVEL, skillOf(GemType.DECOY_TOTEM).describeSupports(), totem != null,
                        totem == null ? 0 : totem.getMaximumLife()));
                measuring = true;
            });
            then(150, () -> FrameCapture.request("flamewood_frame_time"));
            then(SAMPLE - 150, () -> {
            });
            then(1, () -> {
                measuring = false;
                note(frameTimeSummary("AC7 flamewood totem with ten Drowned, " + frames.size() + " updates", frames));
                note(frameLimits("AC7", frames));
                int taunted = 0;
                for (Monster monster : pack) {
                    taunted += monster.getTaunter() == totem ? 1 : 0;
                }
                note(String.format(java.util.Locale.ROOT, "AC7 the totem at the end: standing = %b, life %.1f of %.0f, "
                                + "hits taken %d, bolts launched %d, hits during the cooldown %d; Drowned taunted by it %d "
                                + "of 10", totem != null && !totem.isDead(), totem == null ? 0 : totem.getLife(),
                        totem == null ? 0 : totem.getMaximumLife(), totem == null ? 0 : totem.getBlowsLanded(),
                        totem == null ? 0 : totem.getBoltsLaunched(), totem == null ? 0 : totem.getHitsDuringCooldown(),
                        taunted));
            });
        }
    }
}
