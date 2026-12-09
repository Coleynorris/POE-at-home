package scenarios;

import Exile.combat.ActiveSkill;
import Exile.combat.Buff;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.combat.PlayerCombat;
import Exile.items.QuestRewards;
import Exile.combat.Skill;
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
import scenarios.Spec031AttackSupportsBleedMomentumAncestral.AttackSupportScript;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 057-melee-splash-lifetap:
// Melee Splash and Lifetap supports.
public final class Spec057MeleeSplashLifetap {
    private Spec057MeleeSplashLifetap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("splash_lifetap_numbers", SplashLifetapNumbers::new);
        registry.register("melee_splash_use", MeleeSplashUse::new);
        registry.register("lifetap_use", LifetapUse::new);
        registry.register("splash_lifetap_tooltip", SplashLifetapTooltip::new);
        registry.register("splash_lifetap_frame_time", SplashLifetapFrameTime::new);
    }

    // Spec 057: Melee Splash and Lifetap. Both gems need player level 8: the scenarios make them with
    // ItemGenerator.gem and switch their requirements off (Item.ignoreRequirements, never set in play),
    // as the testing kit does for its Added Fire Damage.
    abstract static class SplashLifetapScript extends AttackSupportScript {
        protected Item splashGem;
        protected Item lifetapGem;
        protected Item ruthlessGem;
        protected int updates;

        @Override
        protected void setUp() {
            splashGem = ItemGenerator.gem(GemType.MELEE_SPLASH);
            lifetapGem = ItemGenerator.gem(GemType.LIFETAP);
            ruthlessGem = ItemGenerator.gem(GemType.RUTHLESS);
            splashGem.ignoreRequirements();
            lifetapGem.ignoreRequirements();
            FrameCapture.note(name() + ": Melee Splash and Lifetap Support made by ItemGenerator.gem (the quest reward "
                    + "window offers them: QuestRewards a1q2b r96, r98); both need player level "
                    + GemType.MELEE_SPLASH.getPlayerLevelFor(1) + " and " + GemType.LIFETAP.getPlayerLevelFor(1)
                    + ": their requirements switched off (Item.ignoreRequirements, as the kit's Added Fire Damage), "
                    + "player level " + game.getPlayer().getLevel());
            super.setUp();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            updates++;
        }

        // Heavy Strike linked to these red supports, in a body armour with one red socket more than
        // the supports, all linked; the club's sockets emptied.
        protected void linkHeavyWith(Item... supports) {
            club.getSockets().get(0).setGem(null);
            club.getSockets().get(1).setGem(null);
            for (Item support : supports) {
                bag.remove(support);
            }
            vest = new Item(ItemBase.PLATE_VEST);
            java.util.List<SocketColour> colours = new java.util.ArrayList<>();
            boolean[] links = new boolean[supports.length + 1];
            for (int i = 0; i <= supports.length; i++) {
                colours.add(SocketColour.RED);
                links[i] = i < supports.length;
            }
            vest.setSockets(colours, links);
            vest.getSockets().get(0).setGem(heavyStrike);
            for (int i = 0; i < supports.length; i++) {
                vest.getSockets().get(i + 1).setGem(supports[i]);
            }
            player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
            player.refreshSkills();
        }

        // The player moved onto open sand well away from the spawn and the Dying Exile, where every
        // point of the layout (offsets from the player) is open ground; else as moveAwayFromSpawn.
        protected void moveToOpenSand(double[][] layout) {
            double fromX = player.getFeetX();
            double fromY = player.getFeetY();
            double[][] tries = {{420, 160}, {380, 260}, {460, 40}, {300, 320}, {520, 220}, {260, 120}};
            for (double[] offset : tries) {
                double x = fromX + offset[0];
                double y = fromY + offset[1];
                boolean open = zone.isOpenGround(x, y);
                for (double[] point : layout) {
                    open &= zone.isOpenGround(x + point[0], y + point[1]);
                }
                if (open) {
                    player.respawn(x, y);
                    paintGroundAround(zone, player);
                    return;
                }
            }
            moveAwayFromSpawn();
        }
    }

    // AC1: both gems' levels 1 to 6 against the tables, Heavy Strike's cost with each, and the
    // supports that fit each skill of the build.
    static class SplashLifetapNumbers extends SplashLifetapScript {
        @Override
        protected String name() {
            return "splash_lifetap_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                int[] playerLevels = {8, 10, 13, 17, 21, 25};
                int[] area = {0, 3, 6, 9, 12, 15};
                int[] damage = {10, 10, 11, 11, 12, 12};
                int[] threshold = {23, 27, 31, 37, 44, 51};
                GemType splash = GemType.MELEE_SPLASH;
                GemType lifetap = GemType.LIFETAP;
                for (GemType type : java.util.List.of(splash, lifetap)) {
                    note("AC1 " + type.getDisplayName() + ": colour " + type.getColour() + ", tags \"" + type.tagLine()
                            + "\", cost multiplier " + type.getCostMultiplier() + "% (table " + (type == splash ? 130 : 300)
                            + "), experience type " + GemLevels.experienceType(type) + " (T:skillgems r"
                            + (type == splash ? 191 : 520) + " GemProgression8, equal = "
                            + "GemProgression8".equals(GemLevels.experienceType(type)) + "), last level "
                            + GemLevels.lastLevel(type) + ", picture poe/gems/" + type.getPicture() + ".png");
                }
                for (int level = 1; level <= 6; level++) {
                    int i = level - 1;
                    boolean equal = splash.getPlayerLevelFor(level) == playerLevels[i] && splash.getValue(level) == area[i]
                            && splash.getCostMultiplier() == 130 && GemType.MELEE_SPLASH_DAMAGE == -40;
                    note(String.format(java.util.Locale.ROOT, "AC1 Melee Splash level %d: player level %d (table %d), "
                                    + "melee_splash_area_of_effect_+%%_final %.0f (table %d), splash damage %d%% (table -40, "
                                    + "T:grantedeffectstatsets r2623), cost x%d%% (table 130), radius %.2f px: equal = %b "
                                    + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                            level, splash.getPlayerLevelFor(level), playerLevels[i], splash.getValue(level), area[i],
                            GemType.MELEE_SPLASH_DAMAGE, splash.getCostMultiplier(), GemType.meleeSplashRadius(level), equal,
                            24822 + level, 24663 + level));
                }
                for (int level = 1; level <= 6; level++) {
                    int i = level - 1;
                    boolean equal = lifetap.getPlayerLevelFor(level) == playerLevels[i] && lifetap.getValue(level) == damage[i]
                            && lifetap.lifetapThreshold(level) == threshold[i] && lifetap.getCostMultiplier() == 300
                            && GemType.LIFETAP_BUFF_MILLIS == 4000;
                    note(String.format(java.util.Locale.ROOT, "AC1 Lifetap level %d: player level %d (table %d), "
                                    + "support_lifetap_damage_+%%_final_while_buffed %.0f (table %d), "
                                    + "support_lifetap_spent_life_threshold %d (table %d), buff duration %d ms (table 4000, "
                                    + "T:grantedeffectstatsets r12223), cost x%d%% (table 300): equal = %b "
                                    + "(T:grantedeffectsperlevel r%d, T:grantedeffectstatsetsperlevel r%d)",
                            level, lifetap.getPlayerLevelFor(level), playerLevels[i], lifetap.getValue(level), damage[i],
                            lifetap.lifetapThreshold(level), threshold[i], GemType.LIFETAP_BUFF_MILLIS,
                            lifetap.getCostMultiplier(), equal, 70522 + level, 69784 + level));
                }
                note("AC1 tooltip lines at level 1: Melee Splash " + splash.describe(1) + "; Lifetap " + lifetap.describe(1));
                note("AC1 splash radius at level 1: " + GemType.MELEE_SPLASH_RADIUS + " px (not in the tables: reference "
                        + "F4, unverified; the spec's 90 px), level 6 " + f2(GemType.meleeSplashRadius(6)) + " px (x1.15)");

                // Heavy Strike's cost at level 1: alone, with each gem, with Lifetap and Ruthless.
                heavyStrike.setGemLevelAndExperience(1, 0);
                SkillStats alone = new ActiveSkill(heavyStrike).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC1 Heavy Strike level 1 unsupported: cost %.2f, shown \"%s\" "
                        + "(expected 7 Mana: %b)", alone.manaCost, alone.costText(), alone.costText().equals("7 Mana")));
                Object[][] cases = {{new Item[]{splashGem}, 9.1, "9 Mana"}, {new Item[]{lifetapGem}, 21.0, "21 Life"},
                        {new Item[]{lifetapGem, ruthlessGem}, 25.2, "25 Life"}};
                for (Object[] one : cases) {
                    Item[] supports = (Item[]) one[0];
                    linkHeavyWith(supports);
                    Skill linked = skillOf(GemType.HEAVY_STRIKE);
                    SkillStats stats = linked.computeStats(player);
                    note(String.format(java.util.Locale.ROOT, "AC1 Heavy Strike linked to \"%s\": cost %.2f (expected %.1f: "
                                    + "%b), shown \"%s\" (expected \"%s\": %b; Math.round), paid with life = %b, mana spent "
                                    + "by a use %d",
                            linked.describeSupports(), stats.manaCost, (double) one[1],
                            Math.abs(stats.manaCost - (double) one[1]) < 1e-9, stats.costText(), one[2],
                            stats.costText().equals(one[2]), stats.costsLife, stats.costsLife ? 0 : stats.shownManaCost()));
                }
                for (GemType type : java.util.List.of(GemType.HEAVY_STRIKE, GemType.GROUND_SLAM, GemType.FIREBALL,
                        GemType.MOLTEN_STRIKE, GemType.SHIELD_CRUSH, GemType.VIGILANT_STRIKE, GemType.STEELSKIN,
                        GemType.DECOY_TOTEM, GemType.SHIELD_CHARGE)) {
                    note("AC1 " + type.getDisplayName() + " (tags " + type.getTags() + "): Melee Splash "
                            + (splash.supports(type.getTags()) ? "yes" : "no") + ", Lifetap "
                            + (lifetap.supports(type.getTags()) ? "yes" : "no"));
                }
                StringBuilder offered = new StringBuilder();
                for (QuestRewards.Offered item : QuestRewards.get().offer("a1q2b").itemsFor(player.getCharacterClass())) {
                    offered.append(offered.length() == 0 ? "" : "; ").append(item.name()).append(" (T:questrewards r")
                            .append(item.reward().row()).append(", built = ").append(item.isBuilt()).append(')');
                }
                note("AC1 The Caged Brute, Nessa's reward offer a1q2b for the " + player.getCharacterClass() + ": " + offered);
                linkHeavy(addedFire);
                placeMouse(MOUSE_AWAY);
            });
            // The capture tool needs one picture: the player; the numbers are in the notes.
            then(3, () -> FrameCapture.request("splash_lifetap_numbers"));
        }
    }

    // AC2, AC3: Heavy Strike with Melee Splash at four Drowned; level 6, one monster, Molten Strike,
    // Ground Slam and Ancestral Call.
    static class MeleeSplashUse extends SplashLifetapScript {
        private static final double LIFE = 80;
        private static final String[] NAMES = {"main (100 px from the player)", "second (60 px from the main)",
                "third (140 px from the main)", "fourth (40 px from the player, 130 px from the main)"};
        private static final long SEED = 57;
        private final java.util.List<Monster> four = new java.util.ArrayList<>();
        private double[][] layout;
        private double standX;
        private double standY;
        private double turn;
        private boolean watching;
        private int sinceSwing = -1;
        private int attackUpdates;
        private double mainHit;

        @Override
        protected String name() {
            return "melee_splash_use";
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
            if (sinceSwing < 0 && zone.getCombat().countSplashPlays() > 0) {
                sinceSwing = 0;
                FrameCapture.request("melee_splash_b");
                note("melee_splash_b: the swing frame: splash effect plays " + zone.getCombat().countSplashPlays() + "; life "
                        + lives());
            } else if (sinceSwing >= 0 && ++sinceSwing == 50) {
                FrameCapture.request("melee_splash_c");
                note("melee_splash_c: 50 updates after the swing: life " + lives());
            }
        }

        private String lives() {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < four.size(); i++) {
                text.append(i == 0 ? "" : ", ").append(NAMES[i]).append(' ').append(f2(four.get(i).getLife()))
                        .append('/').append(f2(four.get(i).getMaximumLife()));
            }
            return text.toString();
        }

        private String nameOf(Monster monster) {
            int i = four.indexOf(monster);
            return i < 0 ? "another monster" : NAMES[i];
        }

        // The four Drowned again at their places, full life (the old ones taken away).
        private void placeFour() {
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            four.clear();
            for (int i = 0; i < layout.length; i++) {
                double[] at = turned(layout[i], turn);
                four.add(addDrowned(at[0], at[1], 101 + i, LIFE));
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                linkHeavy(splashGem);
                // The fourth: 40 px from the player, 130 px from the main (x = (40^2 - 130^2 + 100^2) / 200).
                double fourthX = (40 * 40 - 130 * 130 + 100 * 100) / 200.0;
                layout = new double[][]{{100, 0},
                        {100 + 60 * Math.cos(Math.toRadians(80)), 60 * Math.sin(Math.toRadians(80))},
                        {100 + 140 * Math.cos(Math.toRadians(-70)), 140 * Math.sin(Math.toRadians(-70))},
                        {fourthX, -Math.sqrt(40 * 40 - fourthX * fourthX)}};
                moveToOpenSand(new double[][]{layout[0], layout[1], layout[2], layout[3], {-51, -141}, {-101, -141}});
                standX = player.getFeetX();
                standY = player.getFeetY();
                turn = openTurn(layout);
                placeFour();
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                StringBuilder where = new StringBuilder();
                for (int i = 0; i < 4; i++) {
                    Monster monster = four.get(i);
                    double toMain = distanceFrom(monster, four.get(0).getFeetX(), four.get(0).getFeetY());
                    where.append(i == 0 ? "" : "; ").append(NAMES[i]).append(String.format(java.util.Locale.ROOT,
                            ": %.1f px from the player, %.1f px from the main target (inside the radius = %b), open "
                                    + "ground = %b", distanceFrom(monster, standX, standY), toMain,
                            i > 0 && toMain <= stats.splashRadius, zone.isOpenGround(monster.getFeetX(), monster.getFeetY())));
                }
                note("setup: club sockets " + gemsOf(club) + "; standing Drowned (life " + (int) LIFE + ", no attack): "
                        + where);
                note(String.format(java.util.Locale.ROOT, "AC2 splash radius used %.1f px at level 1 (60 to 150 = %b; "
                                + "GemType.MELEE_SPLASH_RADIUS, not in the tables: reference F4, unverified), centred on "
                                + "the struck monster; splash damage %.0f%% (T:grantedeffectstatsets r2623)",
                        stats.splashRadius, stats.splashRadius >= 60 && stats.splashRadius <= 150, stats.splashDamage));
            });
            then(1, () -> {
                pointAtMonster(four.get(0));
                FrameCapture.request("melee_splash_a");
                note("melee_splash_a: before the use: life " + lives());
            });
            useOnce(GemType.HEAVY_STRIKE, true);
            then(1, this::reportUse);
            withoutGem();
            levelSix();
            singleMonster();
            moltenStrike();
            groundSlam();
            withAncestralCall();
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        // One use of the skill at the main target (the random source seeded the same each time).
        private void useOnce(GemType type, boolean watch) {
            double[] mana = new double[2];
            then(1, () -> {
                player.respawn(standX, standY);
                pointAtMonster(four.get(0));
                player.spendMana(20);
                mana[0] = player.getMana();
                zone.getCombat().seedDamageRandom(SEED);
                watching = watch;
                sinceSwing = -1;
                attackUpdates = 0;
                pressKey(game, keyOf(type), true);
            });
            then(1, () -> {
                mana[1] = player.getMana();
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                SkillStats stats = skillOf(type).computeStats(player);
                double spent = mana[0] - mana[1] + regen;
                note(String.format(java.util.Locale.ROOT, "%s use: mana spent %.3f, the cost of one use %d: extra mana = "
                        + "%.3f", type.getDisplayName(), spent, stats.shownManaCost(), spent - stats.shownManaCost()));
            });
            then(1, () -> {
                pressKey(game, keyOf(type), false);
                placeMouse(MOUSE_AWAY);
            });
            then(80, () -> {
            });
        }

        private void reportUse() {
            watching = false;
            SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
            SkillStats plain = new ActiveSkill(heavyStrike).computeStats(player);
            SkillStats splashStats = stats.withDamageTimes(1 + stats.splashDamage / 100);
            java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
            java.util.List<PlayerCombat.Splashed> splashed = zone.getCombat().getLog().getLastSplashed();
            Monster main = four.get(0);
            mainHit = struck.isEmpty() || struck.get(0).hit() == null ? -1 : struck.get(0).hit().total();
            note(String.format(java.util.Locale.ROOT, "AC2 main strike on %s: hit %.2f (range %s, inside = %b)",
                    struck.isEmpty() ? "nothing" : nameOf(struck.get(0).monster()), mainHit, range(stats),
                    mainHit >= stats.minPhysical - 1e-9 && mainHit <= stats.maxPhysical + 1e-9));
            int mainSplashed = 0;
            for (int i = 1; i < 4; i++) {
                Monster monster = four.get(i);
                PlayerCombat.Splashed found = null;
                for (PlayerCombat.Splashed one : splashed) {
                    found = one.monster() == monster ? one : found;
                }
                note(String.format(java.util.Locale.ROOT, "AC2 %s: %.1f px from the main target, splashed = %b%s",
                        NAMES[i], distanceFrom(monster, main.getFeetX(), main.getFeetY()), found != null,
                        found == null || found.hit() == null ? "" : String.format(java.util.Locale.ROOT,
                                ", splash hit %.2f (splash range %s, inside = %b)", found.hit().total(), range(splashStats),
                                found.hit().total() >= splashStats.minPhysical - 1e-9
                                        && found.hit().total() <= splashStats.maxPhysical + 1e-9)));
            }
            for (PlayerCombat.Splashed one : splashed) {
                mainSplashed += one.monster() == main ? 1 : 0;
            }
            double ratioMin = splashStats.minPhysical / stats.minPhysical;
            double ratioMax = splashStats.maxPhysical / stats.maxPhysical;
            note(String.format(java.util.Locale.ROOT, "AC2 main hit range %s, splash range %s: x%.4f and x%.4f (40%% less: "
                            + "x0.60, within 1%% = %b); main range with the gem = unsupported range %s: %b",
                    range(stats), range(splashStats), ratioMin, ratioMax,
                    Math.abs(ratioMin / 0.6 - 1) < 0.01 && Math.abs(ratioMax / 0.6 - 1) < 0.01, range(plain),
                    range(plain).equals(range(stats))));
            note("AC2 main target splashed twice = " + (mainSplashed > 0) + " (it is in the splash list " + mainSplashed
                    + " times, struck " + struck.size() + " time(s))");
            double plainUpdates = 60 / plain.usesPerSecond;
            note(String.format(java.util.Locale.ROOT, "AC2 cost with Melee Splash %d mana (7 x 1.3 = 9.1); the attack "
                            + "lasted %d updates, one use of the unsupported skill lasts %.1f updates: extra time = %.1f "
                            + "updates (0 within one update = %b; uses/s with the gem %.4f, without %.4f)",
                    stats.shownManaCost(), attackUpdates, plainUpdates, attackUpdates - plainUpdates,
                    Math.abs(attackUpdates - plainUpdates) <= 1, stats.usesPerSecond, plain.usesPerSecond));
        }

        // AC2: the same layout, the gem unlinked: only the main target is hurt, by the same hit.
        private void withoutGem() {
            then(1, () -> {
                placeFour();
                linkHeavy(null);
            });
            useOnce(GemType.HEAVY_STRIKE, false);
            then(1, () -> {
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                double hit = struck.isEmpty() || struck.get(0).hit() == null ? -1 : struck.get(0).hit().total();
                StringBuilder hurt = new StringBuilder();
                for (Monster monster : four) {
                    if (monster.getLife() < monster.getMaximumLife()) {
                        hurt.append(hurt.length() == 0 ? "" : ", ").append(nameOf(monster));
                    }
                }
                note(String.format(java.util.Locale.ROOT, "AC2 Heavy Strike without the gem (club %s), the same layout "
                                + "and seed: monsters hurt: %s (only the main = %b); splashed %d; main hit %.2f, with the gem "
                                + "%.2f (equal = %b)", gemsOf(club), hurt, hurt.toString().equals(NAMES[0]),
                        zone.getCombat().getLog().getLastSplashed().size(), hit, mainHit, Math.abs(hit - mainHit) < 1e-9));
                linkHeavy(splashGem);
            });
        }

        // AC3: the radius at level 6.
        private void levelSix() {
            then(1, () -> {
                double one = skillOf(GemType.HEAVY_STRIKE).computeStats(player).splashRadius;
                splashGem.setGemLevelAndExperience(6, GemLevels.experienceFor(GemType.MELEE_SPLASH, 6));
                player.refreshSkills();
                double six = skillOf(GemType.HEAVY_STRIKE).computeStats(player).splashRadius;
                note(String.format(java.util.Locale.ROOT, "AC3 splash radius: level 1 %.2f px, level 6 %.2f px (15%% more "
                                + "area of effect: x%.4f, x1.15 within 1%% = %b)", one, six, six / one,
                        Math.abs(six / one / 1.15 - 1) < 0.01));
                splashGem.setGemLevelAndExperience(1, 0);
                player.refreshSkills();
            });
        }

        // AC3: only the main target in range.
        private void singleMonster() {
            then(1, () -> {
                placeFour();
                Monster main = four.get(0);
                zone.getInstance().removeMonstersNowIf(monster -> monster != main && !monster.isUnique());
            });
            useOnce(GemType.HEAVY_STRIKE, false);
            then(1, () -> note("AC3 a single monster in range: struck " + zone.getCombat().getLog().getLastStruck().size() + ", splashed "
                    + zone.getCombat().getLog().getLastSplashed().size() + " (no splash = " + zone.getCombat().getLog().getLastSplashed().isEmpty()
                    + "); no exception (the scenario went on)"));
        }

        // AC3: Molten Strike with Melee Splash splashes its strike and still throws four balls.
        private void moltenStrike() {
            then(1, () -> {
                placeFour();
                socketMolten(splashGem);
                zone.getCombat().seedSkillEffects(28);
                Skill molten = skillOf(GemType.MOLTEN_STRIKE);
                SkillStats stats = molten.computeStats(player);
                note("AC3 Molten Strike linked to Melee Splash: supports \"" + molten.describeSupports() + "\", splash "
                        + "radius " + f2(stats.splashRadius) + " px, balls " + stats.strikeBalls);
            });
            useOnce(GemType.MOLTEN_STRIKE, false);
            then(1, () -> {
                StringBuilder names = new StringBuilder();
                for (PlayerCombat.Splashed one : zone.getCombat().getLog().getLastSplashed()) {
                    names.append(names.length() == 0 ? "" : ", ").append(nameOf(one.monster())).append(" around ")
                            .append(nameOf(one.around()));
                }
                int balls = zone.getCombat().getLog().getLastMagmaBalls().size();
                note("AC3 Molten Strike with Melee Splash: struck " + zone.getCombat().getLog().getLastStruck().size() + " (" + (zone
                        .getCombat().getLog().getLastStruck().isEmpty() ? "none" : nameOf(zone.getCombat().getLog().getLastStruck().get(0).monster())) + "); splash "
                        + "hits " + zone.getCombat().getLog().getLastSplashed().size() + " (" + names + "); balls thrown " + balls + " (four = "
                        + (balls == GemType.MOLTEN_STRIKE_BALLS) + ")");
            });
        }

        // AC3: Ground Slam refuses Melee Splash (a support that does not fit is not applied).
        private void groundSlam() {
            then(1, () -> {
                Item slam = ItemGenerator.gem(GemType.GROUND_SLAM);
                club.getSockets().get(0).setGem(slam);
                club.getSockets().get(1).setGem(splashGem);
                player.refreshSkills();
                Skill slamSkill = skillOf(GemType.GROUND_SLAM);
                note("AC3 Ground Slam linked to Melee Splash (club " + gemsOf(club) + "): supports \""
                        + slamSkill.describeSupports() + "\", Melee Splash applied = "
                        + slamSkill.hasSupport(GemType.MELEE_SPLASH) + " (refused = " + !slamSkill.hasSupport(GemType.MELEE_SPLASH)
                        + ": Melee Splash supports " + GemType.MELEE_SPLASH.getTags() + " (MeleeSingleTarget), Ground Slam "
                        + "has " + GemType.GROUND_SLAM.getTags() + "); splash radius "
                        + slamSkill.computeStats(player).splashRadius);
            });
        }

        // AC3: Heavy Strike with both Melee Splash and Ancestral Call.
        private void withAncestralCall() {
            then(1, () -> {
                placeFour();
                // Two more: one where Ancestral Call strikes (150 px from the player), one next to it.
                double[] far = turned(new double[]{150 * Math.cos(Math.toRadians(-110)), 150 * Math.sin(Math.toRadians(-110))},
                        turn);
                double[] beside = turned(new double[]{150 * Math.cos(Math.toRadians(-110)) - 50,
                        150 * Math.sin(Math.toRadians(-110))}, turn);
                addDrowned(far[0], far[1], 111, LIFE);
                addDrowned(beside[0], beside[1], 112, LIFE);
                linkHeavyWith(splashGem, ancestralGem);
                note("AC3 Heavy Strike linked to \"" + skillOf(GemType.HEAVY_STRIKE).describeSupports() + "\" (vest "
                        + gemsOf(vest) + "), two more Drowned: one 150 px from the player, one 50 px beside it");
            });
            useOnce(GemType.HEAVY_STRIKE, false);
            then(1, () -> {
                StringBuilder struck = new StringBuilder();
                for (PlayerCombat.Struck one : zone.getCombat().getLog().getLastStruck()) {
                    struck.append(struck.length() == 0 ? "" : "; ").append(nameOf(one.monster()))
                            .append(one.spirit() ? " (extra strike)" : " (main strike)").append(String.format(
                                    java.util.Locale.ROOT, " at %.0f,%.0f", one.monster().getFeetX(), one.monster().getFeetY()));
                }
                StringBuilder splashed = new StringBuilder();
                for (PlayerCombat.Splashed one : zone.getCombat().getLog().getLastSplashed()) {
                    splashed.append(splashed.length() == 0 ? "" : "; ").append(nameOf(one.monster()))
                            .append(String.format(java.util.Locale.ROOT, " at %.0f,%.0f, %.1f px from ", one.monster()
                                    .getFeetX(), one.monster().getFeetY(), one.distance())).append(nameOf(one.around()))
                            .append(one.around() == four.get(0) ? "" : String.format(java.util.Locale.ROOT, " (at %.0f,%.0f)",
                                    one.around().getFeetX(), one.around().getFeetY()));
                }
                note("AC3 Melee Splash + Ancestral Call: struck " + zone.getCombat().getLog().getLastStruck().size() + ": " + struck
                        + " | splashed " + zone.getCombat().getLog().getLastSplashed().size() + ": " + splashed
                        + " | no exception (the scenario went on)");
                linkHeavy(addedFire);
            });
        }
    }

    // AC4, AC5, AC6: Heavy Strike with Lifetap at a tough Drowned.
    static class LifetapUse extends SplashLifetapScript {
        private static final long SEED = 11;
        private Monster dummy;
        private Item fireball;
        private Item fireVest;
        private double standX;
        private double standY;
        private double firstHit;
        private SkillStats firstStats;
        private int secondPaidAt = -1;
        private final double[] before = new double[4];

        @Override
        protected String name() {
            return "lifetap_use";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (secondPaidAt >= 0 && updates == secondPaidAt + 246) {
                note(String.format(java.util.Locale.ROOT, "AC5 %.2f s after the second use's payment: buff on = %b, time "
                                + "left %d ms (0 = %b), running total %.0f", (updates - secondPaidAt) / 60.0,
                        player.hasLifetap(), player.getLifetapUpdatesLeft() * 1000 / 60,
                        player.getLifetapUpdatesLeft() == 0, player.getLifetapSpent()));
                secondPaidAt = -1;
            }
        }

        private String buffIcon() {
            for (Buff buff : player.getBuffs()) {
                if (buff.getName().equals(GemType.LIFETAP_BUFF_NAME)) {
                    return "\"" + buff.getName() + "\" " + buff.getSecondsShown(60) + " s shown (" + buff.getPicture() + ")";
                }
            }
            return "none";
        }

        private String state() {
            return String.format(java.util.Locale.ROOT, "life %.2f / %d, mana %.2f / %d, running total %.0f, buff %s, "
                            + "time left %d ms, damage multiplier x%.2f", player.getLife(), player.getMaximumLife(),
                    player.getMana(), player.getMaximumMana(), player.getLifetapSpent(), buffIcon(),
                    player.getLifetapUpdatesLeft() * 1000 / 60, player.getLifetapMultiplier());
        }

        // Puts Fireball on another button: alone in a body armour's blue socket.
        private void fireballApart() {
            fireVest = new Item(ItemBase.PLATE_VEST);
            fireVest.setSockets(java.util.List.of(SocketColour.BLUE), new boolean[]{false});
            fireVest.getSockets().get(0).setGem(fireball);
            player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, fireVest);
            player.refreshSkills();
        }

        // One use of Heavy Strike at the dummy: before[] keeps life, mana, damage numbers shown and the
        // total before it; `after` runs one update after the press (the cost paid), `landed` after the swing.
        private void use(String label, Runnable after, Runnable landed) {
            then(1, () -> {
                pointAtMonster(dummy);
                zone.getCombat().seedDamageRandom(SEED);
                before[0] = player.getLife();
                before[1] = player.getMana();
                before[2] = zone.getCombat().countDamageNumbers();
                before[3] = player.getLifetapSpent();
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "%s: life %.2f -> %.2f (%.2f), mana %.2f -> %.2f (change %.2f), "
                                + "running total %.0f -> %.0f; buff after it: %s; player state %s (flinch = %b), damage numbers "
                                + "added %d", label, before[0], player.getLife(), player.getLife() - before[0], before[1],
                        player.getMana(), player.getMana() - before[1], before[3], player.getLifetapSpent(),
                        player.hasLifetap() ? "on, " + player.getLifetapUpdatesLeft() * 1000 / 60 + " ms left" : "off",
                        player.getState(), player.getState() == Creature.State.FLINCH,
                        zone.getCombat().countDamageNumbers() - (int) before[2]));
                if (after != null) {
                    after.run();
                }
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
            });
            then(80, () -> {
            });
            then(1, landed == null ? () -> {
            } : landed);
        }

        private double lastHit() {
            java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
            return struck.isEmpty() || struck.get(0).hit() == null ? -1 : struck.get(0).hit().total();
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                fireball = ItemGenerator.gem(GemType.FIREBALL);
                linkHeavy(lifetapGem);
                fireballApart();
                moveToOpenSand(new double[][]{{90, 0}});
                standX = player.getFeetX();
                standY = player.getFeetY();
                double turn = openTurn(new double[][]{{90, 0}});
                double[] at = turned(new double[]{90, 0}, turn);
                dummy = addDrowned(at[0], at[1], 57, 1000000);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "setup: club %s; Fireball alone in the body armour's blue socket "
                                + "(key %s); a standing %s (life 1 000 000, no attack) %.0f px away; Heavy Strike with "
                                + "Lifetap: cost \"%s\" (7 x 3.0), threshold %d, %.0f%% more damage while buffed; player "
                                + "armour %.0f", gemsOf(club), player.getSkillBar().getKeyName(slotOf(GemType.FIREBALL)),
                        dummy.getName(), distanceFrom(dummy, standX, standY), stats.costText(), stats.lifetapThreshold,
                        stats.lifetapDamage, player.getArmour()));
                note("rules: a use is refused when the life is not above the cost (life <= cost: equal refused; reference "
                        + "F7 unverified), with the line \"" + PlayerCombat.NOT_ENOUGH_LIFE + "\" in the middle of the screen and "
                        + "nothing spent; a cost is rounded as mana costs are (Math.round); the running total starts again "
                        + "from 0 when the buff runs out (the spec's AC5 reading, unverified)");
            });
            then(5, () -> {
                pointAtMonster(dummy);
                FrameCapture.request("lifetap_a");
                note("lifetap_a: before: " + state());
            });
            use("AC4 first use", () -> {
                firstStats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.request("lifetap_b");
                note("lifetap_b: right after the first use: " + state());
            }, () -> {
                firstHit = lastHit();
                note(String.format(java.util.Locale.ROOT, "AC4 first use's hit %.3f (unbuffed range %s)", firstHit,
                        range(firstStats)));
            });
            use("AC4 second use", () -> {
                secondPaidAt = updates;
                FrameCapture.request("lifetap_c");
                note("lifetap_c: right after the second use (life down by 42 from the start): " + state());
            }, () -> {
                double second = lastHit();
                SkillStats buffed = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC4 second use's hit %.3f, first %.3f (the same seeded roll): "
                                + "x%.4f (x1.10 within 1%% = %b); hit range unbuffed %s, buffed %s (x%.4f); damage taken = "
                                + "false (life paid is not a hit: no flinch, no number, no stun roll, no armour)",
                        second, firstHit, second / firstHit, Math.abs(second / firstHit / 1.1 - 1) < 0.01, range(firstStats),
                        range(buffed), buffed.maxPhysical / firstStats.maxPhysical));
            });
            then(170, () -> {
            });
            // AC5: the next use after the buff ran out.
            then(1, () -> player.setLifeForTesting(player.getMaximumLife()));
            use("AC5 use after the buff ran out", null, () -> {
                double hit = lastHit();
                note(String.format(java.util.Locale.ROOT, "AC5 its hit %.3f against the first (unbuffed) %.3f: unbuffed = "
                        + "%b; buff now %s", hit, firstHit, Math.abs(hit - firstHit) < 1e-9, buffIcon()));
            });
            then(1, () -> player.setLifeForTesting(player.getMaximumLife()));
            use("AC5 use that gives the buff again", null, null);
            then(40, () -> note("AC5 before the renewing use: " + state()));
            then(1, () -> player.setLifeForTesting(player.getMaximumLife()));
            use("AC5 use during the buff", () -> note(String.format(java.util.Locale.ROOT, "AC5 renewed: time left %d ms "
                            + "(4000 +- 100 = %b)", player.getLifetapUpdatesLeft() * 1000 / 60,
                    Math.abs(player.getLifetapUpdatesLeft() * 1000 / 60 - 4000) <= 100)), null);
            refusals();
            fireballTests();
            withoutGem();
            combination();
            death();
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        // AC5: refused with life 21 (equal to the cost) and 15.
        private void refusals() {
            for (double life : new double[]{21, 15}) {
                double[] was = new double[3];
                then(1, () -> {
                    player.setLifeForTesting(life);
                    pointAtMonster(dummy);
                    was[0] = player.getLife();
                    was[1] = player.getMana();
                    was[2] = zone.getCombat().getLog().getRefusedNoLife();
                    pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
                });
                then(1, () -> {
                    note(String.format(java.util.Locale.ROOT, "AC5 refused with life %.0f (cost 21): life %.2f -> %.2f (no "
                                    + "life spent = %b), mana %.2f -> %.2f (no mana spent = %b), swing started = %b (state %s), "
                                    + "refusals counted %d -> %d; rule: refused when life <= cost",
                            life, was[0], player.getLife(), player.getLife() == was[0], was[1], player.getMana(),
                            player.getMana() >= was[1], player.getState() == Creature.State.ATTACK, player.getState(),
                            (int) was[2], zone.getCombat().getLog().getRefusedNoLife()));
                    pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                });
                then(5, () -> {
                });
            }
        }

        // AC5: Fireball at the other button is not buffed and costs mana; with Lifetap it costs 15 life.
        private void fireballTests() {
            double[] was = new double[2];
            then(1, () -> {
                player.setLifeForTesting(player.getMaximumLife());
                player.spendMana(20);
                pointAtMonster(dummy);
                was[0] = player.getLife();
                was[1] = player.getMana();
                SkillStats fire = skillOf(GemType.FIREBALL).computeStats(player);
                SkillStats plain = new ActiveSkill(fireball).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC5 Fireball (unlinked) while the Lifetap buff is %s: damage %s, "
                                + "without any support %s (not buffed = %b), cost \"%s\"", player.hasLifetap() ? "on" : "off",
                        range(fire), range(plain), range(fire).equals(range(plain)), fire.costText()));
                pressKey(game, keyOf(GemType.FIREBALL), true);
            });
            then(1, () -> {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC5 Fireball used: mana spent %.2f (5 = %b), life %.2f -> %.2f "
                                + "(unchanged = %b)", was[1] - player.getMana() + regen,
                        Math.abs(was[1] - player.getMana() + regen - 5) < 0.01, was[0], player.getLife(),
                        player.getLife() == was[0]));
                pressKey(game, keyOf(GemType.FIREBALL), false);
            });
            then(60, () -> {
                Item linked = new Item(ItemBase.PLATE_VEST);
                linked.setSockets(java.util.List.of(SocketColour.BLUE, SocketColour.RED), new boolean[]{true, false});
                linked.getSockets().get(0).setGem(fireball);
                club.getSockets().get(1).setGem(null);
                linked.getSockets().get(1).setGem(lifetapGem);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, linked);
                player.refreshSkills();
                SkillStats fire = skillOf(GemType.FIREBALL).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC5 Fireball linked to Lifetap (body armour %s): supports \"%s\", "
                                + "cost %.2f shown \"%s\" (5 x 3.0 = 15 Life: %b)", gemsOf(linked),
                        skillOf(GemType.FIREBALL).describeSupports(), fire.manaCost, fire.costText(),
                        fire.costText().equals("15 Life")));
                linked.getSockets().get(1).setGem(null);
                club.getSockets().get(1).setGem(lifetapGem);
                fireballApart();
            });
        }

        // AC5: without the gem Heavy Strike's cost, damage and attack time are as before this item.
        private void withoutGem() {
            then(1, () -> {
                linkHeavy(null);
                fireballApart();
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                SkillStats plain = new ActiveSkill(heavyStrike).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC5 Lifetap unlinked (club %s): Heavy Strike cost \"%s\" (7 Mana "
                                + "= %b), damage %s (the gem alone: %s, equal = %b), attack time %.1f ms (%.4f uses/s; weapon "
                                + "%d ms with Heavy Strike's 15%% less attack speed: %d / 0.85 = %.1f ms)",
                        gemsOf(club), stats.costText(), stats.costText().equals("7 Mana"), range(stats), range(plain),
                        range(stats).equals(range(plain)), 1000 / stats.usesPerSecond, stats.usesPerSecond,
                        player.getAttackTimeMillis(), player.getAttackTimeMillis(), player.getAttackTimeMillis() / 0.85));
            });
        }

        // AC6: Lifetap with Chance to Bleed and Ruthless.
        private void combination() {
            then(1, () -> {
                linkHeavyWith(lifetapGem, bleedGem, ruthlessGem);
                player.setLifeForTesting(player.getMaximumLife());
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC6 Heavy Strike linked to \"%s\" (vest %s): cost %.3f shown "
                                + "\"%s\" (7 x 3.0 x 1.2 x 1.2 = 30.24)", skillOf(GemType.HEAVY_STRIKE).describeSupports(),
                        gemsOf(vest), stats.manaCost, stats.costText()));
            });
            use("AC6 use with Lifetap, Chance to Bleed and Ruthless", null, () -> note("AC6 its hit "
                    + f2(lastHit()) + "; no exception (the scenario went on); " + state()));
        }

        // AC6: the buff and the total end with the player's death.
        private void death() {
            then(1, () -> {
                player.setLifeForTesting(player.getMaximumLife());
            });
            use("AC6 use before the death", null, null);
            then(1, () -> {
                note("AC6 before the death: " + state());
                player.takeDamage(100000);
            });
            then(2, () -> note("AC6 dead = " + player.isDead() + ": running total " + player.getLifetapSpent()
                    + ", buff " + buffIcon() + " (both reset = " + (player.getLifetapSpent() == 0 && !player.hasLifetap())
                    + ")"));
            then(30, () -> {
                player.respawn(standX, standY);
                note("AC6 after the respawn: running total " + player.getLifetapSpent() + ", buff " + buffIcon()
                        + " (both reset = " + (player.getLifetapSpent() == 0 && !player.hasLifetap()) + ")");
            });
        }
    }

    // AC7: the two gems' tooltips in the open inventory, and Heavy Strike's with Lifetap linked.
    static class SplashLifetapTooltip extends SplashLifetapScript {
        @Override
        protected String name() {
            return "splash_lifetap_tooltip";
        }

        @Override
        protected void script() {
            then(1, () -> {
                put(splashGem, 3, 1);
                put(lifetapGem, 5, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            Item[] gems = {splashGem, lifetapGem};
            int[] columns = {3, 5};
            String[] shots = {"splash_lifetap_tooltip_splash", "splash_lifetap_tooltip_lifetap"};
            for (int i = 0; i < 2; i++) {
                int at = i;
                then(2, () -> placeMouse(panel.cellCentre(columns[at], 1)));
                then(3, () -> {
                    FrameCapture.request(shots[at]);
                    GemType type = gems[at].getBase().getGem();
                    note("AC7 " + shots[at] + ": inventory open = " + panel.isOpen() + ", mouse on the gem = "
                            + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == gems[at])
                            + "; colour " + type.getColour() + "; tooltip lines: " + ItemTooltip.textOf(gems[at], player)
                            + "; picture poe/gems/" + type.getPicture() + ".png");
                });
            }
            then(1, () -> {
                pressKey(game, KeyEvent.VK_I, true);
                bag.remove(lifetapGem);
                linkHeavy(lifetapGem);
            });
            then(3, () -> {
                pressKey(game, KeyEvent.VK_I, false);
                placeMouse(zone.getHud().skillSlotCentre(slotOf(GemType.HEAVY_STRIKE)));
            });
            then(4, () -> {
                FrameCapture.request("splash_lifetap_tooltip_heavy");
                Skill skill = skillOf(GemType.HEAVY_STRIKE);
                SkillStats stats = skill.computeStats(player);
                note(String.format(java.util.Locale.ROOT, "AC7 splash_lifetap_tooltip_heavy: the mouse on skill slot %d: "
                                + "Heavy Strike linked to \"%s\" (club %s); cost line \"Cost: %s\" (\"Cost: 21 Life\" = %b); "
                                + "hit %s; inventory open = %b", slotOf(GemType.HEAVY_STRIKE), skill.describeSupports(),
                        gemsOf(club), stats.costText(), ("Cost: " + stats.costText()).equals("Cost: 21 Life"), range(stats),
                        panel.isOpen()));
            });
        }
    }

    // AC8: Heavy Strike with Melee Splash and Lifetap, used every attack time at ten Drowned 40 px apart.
    static class SplashLifetapFrameTime extends SplashLifetapScript {
        private static final String TEST_LIFE = "lifetap frame test";
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private boolean measuring;
        private boolean wasAttacking;
        private int uses;
        private int splashHits;
        private java.util.List<PlayerCombat.Splashed> lastCounted;

        @Override
        protected String name() {
            return "splash_lifetap_frame_time";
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
            if (zone.getCombat().getLog().getLastSplashed() != lastCounted) {
                lastCounted = zone.getCombat().getLog().getLastSplashed();
                splashHits += lastCounted.size();
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                // Life comes back fast enough for a 27 life use every attack time.
                player.getStats().add(Modifier.flat(Stat.LIFE_REGENERATION, 1000, TEST_LIFE));
                zone.getCombat().forceAttackRolls(true);
                linkHeavyWith(splashGem, lifetapGem);
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{95 + (i / 5) * 40, (i % 5 - 2) * 40};
                }
                moveToOpenSand(layout);
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    pack.add(addDrowned(at[0], at[1], 120 + i, 100000));
                }
                lastCounted = zone.getCombat().getLog().getLastSplashed();
                note("setup: ten standing Drowned 40 px apart, 95 to 135 px in front (life 100 000); Heavy Strike linked "
                        + "to \"" + skillOf(GemType.HEAVY_STRIKE).describeSupports() + "\" (vest " + gemsOf(vest) + "), cost "
                        + skillOf(GemType.HEAVY_STRIKE).computeStats(player).costText() + ", its key held down; attack "
                        + "rolls forced to land; life regeneration +1000/s (test only) so every use can be paid");
            });
            then(5, () -> {
                pointAtMonster(pack.get(2));
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(20, () -> FrameCapture.request("splash_lifetap_frame_time"));
            then(1, () -> measuring = true);
            then(SAMPLE, () -> {
            });
            then(1, () -> {
                measuring = false;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                note(frameTimeSummary("AC8 Heavy Strike with Melee Splash and Lifetap, " + frames.size() + " updates", frames));
                note(frameLimits("AC8", frames));
                note("AC8 uses while measured " + uses + ", splash hits " + splashHits + " (" + f2(splashHits / (double)
                        Math.max(1, uses)) + " per use); Lifetap buff on at the end = " + player.hasLifetap());
                player.getStats().removeSource(TEST_LIFE);
                zone.getCombat().forceAttackRolls(null);
            });
        }
    }
}
