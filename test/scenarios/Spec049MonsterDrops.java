package scenarios;

import Exile.items.GroundItem;
import Exile.world.GroundLabels;
import Exile.actors.Hillock;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.items.MonsterDrops;
import Exile.actors.MonsterModifiers;
import Exile.items.Rarity;
import Exile.combat.SkillStats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 049-monster-drops:
// Monsters drop items and currency by their rarity and the area level, and act bosses always drop a rare.
public final class Spec049MonsterDrops {
    private Spec049MonsterDrops() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("monster_drops_values", MonsterDropsValues::new);
        registry.register("monster_drops_pictures", MonsterDropsPictures::new);
        registry.register("monster_drops_frame_time", MonsterDropsFrameTime::new);
    }

    // Shared by the monster drop scenarios (spec 049): counts over many simulated kills, a kill
    // through the scene's own hit path, and a monster of a rarity placed near the player.
    abstract static class MonsterDropsScript extends ModTiersScript {
        protected static final int KILLS = 5000;
        protected static final double KILL_DAMAGE = 1e9;

        // What many kills of one kind of monster dropped.
        protected static final class Tally {
            int kills;
            int drops;
            int currency;
            int gems;
            int gear;
            final int[] rarities = new int[3];
            int highestDropLevel;
            int lowestItemLevel = Integer.MAX_VALUE;
            int highestItemLevel;
            int killsWithRare;
            final java.util.Map<String, Integer> currencies = new java.util.TreeMap<>();

            void add(java.util.List<Item> items) {
                kills++;
                drops += items.size();
                boolean rare = false;
                for (Item item : items) {
                    ItemBase base = item.getBase();
                    lowestItemLevel = Math.min(lowestItemLevel, item.getItemLevel());
                    highestItemLevel = Math.max(highestItemLevel, item.getItemLevel());
                    highestDropLevel = Math.max(highestDropLevel, MonsterDrops.dropLevelOf(base));
                    rare |= item.getRarity() == Rarity.RARE;
                    if (base.getGem() != null) {
                        gems++;
                    } else if (base.isCurrency()) {
                        currency++;
                        currencies.merge(base.getDisplayName(), 1, Integer::sum);
                    } else if (base.canHaveModifiers()) {
                        gear++;
                        rarities[item.getRarity().ordinal()]++;
                    }
                }
                killsWithRare += rare ? 1 : 0;
            }

            double perKill() {
                return (double) drops / Math.max(1, kills);
            }

            double gearShare(Rarity rarity) {
                return 100.0 * rarities[rarity.ordinal()] / Math.max(1, gear);
            }

            double currencyShare() {
                return 100.0 * currency / Math.max(1, drops);
            }

            String split() {
                return String.format(java.util.Locale.ROOT, "%.1f / %.1f / %.1f %% of %d gear drops",
                        gearShare(Rarity.NORMAL), gearShare(Rarity.MAGIC), gearShare(Rarity.RARE), gear);
            }
        }

        protected static Tally simulate(Rarity rarity, int areaLevel, boolean boss, int kills, long seed) {
            MonsterDrops drops = new MonsterDrops(new java.util.Random(seed));
            Tally tally = new Tally();
            for (int i = 0; i < kills; i++) {
                tally.add(drops.roll(rarity, areaLevel, boss));
            }
            return tally;
        }

        protected static String within(String label, double actual, double expected, double tolerance) {
            return String.format(java.util.Locale.ROOT, "%s = %.3f (expected %.3f +- %.3f, equal = %b)", label, actual,
                    expected, tolerance, Math.abs(actual - expected) <= tolerance);
        }

        // The expected split of a gear drop (percent) from the file's weights.
        protected static double[] expectedSplit(MonsterDrops.Kind kind) {
            double[] weights = MonsterDrops.gearWeights(kind);
            double total = weights[0] + weights[1] + weights[2];
            return new double[]{100 * weights[0] / total, 100 * weights[1] / total, 100 * weights[2] / total};
        }

        protected String splitChecks(String label, Tally tally, MonsterDrops.Kind kind) {
            double[] expected = expectedSplit(kind);
            return label + " rarity split " + tally.split() + ": "
                    + within("normal %", tally.gearShare(Rarity.NORMAL), expected[0], 4) + "; "
                    + within("magic %", tally.gearShare(Rarity.MAGIC), expected[1], 4) + "; "
                    + within("rare %", tally.gearShare(Rarity.RARE), expected[2], 4);
        }

        // A Drowned of the rarity at a spot, idle, in the instance.
        protected Monster place(double x, double y, Rarity rarity, long seed) {
            Monster monster = new Monster(x, y, seed);
            if (rarity != Rarity.NORMAL) {
                MonsterModifiers.give(monster, rarity, new java.util.Random(seed));
            }
            monster.setNoticeRange(0);
            zone.prepare(monster);
            zone.getInstance().addMonsterNow(monster);
            return monster;
        }

        // One killing hit through the scene's hit path (ZoneScene.damage -> rewardKill).
        protected void kill(Monster monster) {
            SkillStats stats = new SkillStats();
            stats.minPhysical = KILL_DAMAGE;
            stats.maxPhysical = KILL_DAMAGE;
            zone.getCombat().hitOnce(monster, stats);
        }

        protected void clearGround() {
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                zone.getInstance().removeGroundItemNow(item);
            }
        }

        protected static String describe(Item item) {
            return "\"" + item.getName() + "\" (shown \"" + item.getShownName() + "\") " + item.getRarity()
                    + (item.getBase().isCurrency() ? " currency x" + item.getStackSize() : "") + ", item level "
                    + item.getItemLevel() + ", DropLevel " + MonsterDrops.dropLevelOf(item.getBase());
        }
    }

    // AC1-AC7: simulated kills from fixed seeds, then two real kills through ZoneScene.rewardKill.
    static class MonsterDropsValues extends MonsterDropsScript {
        private int groundBefore;
        private int afterFailed;
        private Monster first;
        private Monster second;

        @Override
        protected String name() {
            return "monster_drops_values";
        }

        @Override
        protected void script() {
            then(1, () -> {
                fileNumbers();
                Tally normal = simulate(Rarity.NORMAL, 1, false, KILLS, SEED);
                Tally magic = simulate(Rarity.MAGIC, 1, false, KILLS, SEED + 1);
                Tally rare = simulate(Rarity.RARE, 1, false, KILLS, SEED + 2);
                quantity(normal, magic, rare);
                levels(normal, SEED + 3);
                rarity(normal, magic, rare);
                gems(normal, magic, rare);
                boss();
                hungryCorpse();
            });
            then(1, () -> {
                clearGround();
                groundBefore = zone.getInstance().getGroundItems().size();
                first = place(player.getFeetX() + 150, player.getFeetY(), Rarity.NORMAL, 4901);
                zone.getCombat().forceDropRoll(1.0);
                kill(first);
                note("AC7 kill 1: Drowned killed by a hit with the drop roll forced to 1.0 (needs < 0.16): dead = "
                        + first.isDead() + ", drops rolled " + zone.getCombat().getLog().getLastDrops().size());
            });
            then(2, () -> {
                afterFailed = zone.getInstance().getGroundItems().size() - groundBefore;
                second = place(player.getFeetX() - 150, player.getFeetY(), Rarity.NORMAL, 4902);
                zone.getCombat().forceDropRoll(0.0);
                kill(second);
                note("AC7 kill 2: Drowned killed by a hit with the drop roll forced to 0.0: dead = " + second.isDead()
                        + ", drops rolled " + zone.getCombat().getLog().getLastDrops().size());
            });
            then(2, () -> {
                int afterSucceeded = zone.getInstance().getGroundItems().size() - groundBefore - afterFailed;
                zone.getCombat().forceDropRoll(null);
                note("AC7 ground items after: " + afterFailed + " then " + afterSucceeded + " (expected 0 then 1, equal = "
                        + (afterFailed == 0 && afterSucceeded == 1) + ")"
                        + (zone.getInstance().getGroundItems().isEmpty() ? ""
                        : "; the item: " + describe(zone.getInstance().getGroundItems().get(0).item())));
                FrameCapture.request("monster_drops_values");
            });
            then(2, () -> {
                clearGround();
                zone.getInstance().removeMonsterNow(first);
                zone.getInstance().removeMonsterNow(second);
            });
        }

        // The numbers read from the data file, with the table rows they come from.
        private void fileNumbers() {
            for (MonsterDrops.Kind kind : MonsterDrops.Kind.values()) {
                MonsterDrops.Bonus bonus = MonsterDrops.bonusOf(kind);
                double[] weights = MonsterDrops.gearWeights(kind);
                double[] split = expectedSplit(kind);
                note(String.format(java.util.Locale.ROOT, "file %s %s: item quantity +%.0f %% (x%.2f), item rarity +%.0f %%, "
                                + "higher level gear +%d, gear weights %.0f / %.0f / %.0f -> %.1f / %.1f / %.1f %%, "
                                + "items per kill %.3f", MonsterDrops.FILE, kind, bonus.quantity(), 1 + bonus.quantity() / 100,
                        bonus.rarity(), bonus.higherLevel(), weights[0], weights[1], weights[2], split[0], split[1], split[2],
                        MonsterDrops.expectedDrops(kind)));
            }
            StringBuilder currencies = new StringBuilder();
            for (MonsterDrops.CurrencyDrop currency : MonsterDrops.currencies()) {
                currencies.append(currencies.length() == 0 ? "" : ", ").append(currency.base().getDisplayName())
                        .append(" weight ").append(currency.weight()).append(" DropLevel ").append(currency.dropLevel());
            }
            note("file currency share " + MonsterDrops.currencyShare() + "; currencies: " + currencies);
            // The bases that dropped before this item, with their table DropLevel: the ones above 1
            // drop only from that item level on (F4).
            StringBuilder bases = new StringBuilder();
            StringBuilder above = new StringBuilder();
            for (ItemBase base : MonsterDrops.gearBaseList()) {
                int level = MonsterDrops.dropLevelOf(base);
                bases.append(bases.length() == 0 ? "" : ", ").append(base.getDisplayName()).append(' ').append(level);
                if (level > 1) {
                    above.append(above.length() == 0 ? "" : ", ").append(base.getDisplayName()).append(" (").append(level)
                            .append(')');
                }
            }
            note("gear bases and flasks that drop (" + MonsterDrops.gearBaseList().size() + "), DropLevel: " + bases);
            note("bases treated as droppable from item level 1 before, whose table DropLevel is above 1 (now drop "
                    + "only from that item level): " + above);
        }

        // AC1, AC2: items per kill and item levels at area level 1.
        private void quantity(Tally normal, Tally magic, Tally rare) {
            note("AC1 normal: " + KILLS + " kills, " + normal.drops + " drops: "
                    + within("items per kill", normal.perKill(), MonsterDrops.expectedDrops(MonsterDrops.Kind.NORMAL), 0.02));
            note("AC2 magic: " + KILLS + " kills, " + magic.drops + " drops: "
                    + within("items per kill", magic.perKill(), MonsterDrops.expectedDrops(MonsterDrops.Kind.MAGIC), 0.1));
            note("AC2 rare: " + KILLS + " kills, " + rare.drops + " drops: "
                    + within("items per kill", rare.perKill(), MonsterDrops.expectedDrops(MonsterDrops.Kind.RARE), 0.15));
            Object[][] rows = {{"normal", normal, 1}, {"magic", magic, 2}, {"rare", rare, 3}};
            for (Object[] row : rows) {
                Tally tally = (Tally) row[1];
                int expected = (int) row[2];
                note("AC2 " + row[0] + " item levels " + tally.lowestItemLevel + "-" + tally.highestItemLevel
                        + " (item level = area level 1 + bonus = " + expected + ", all = "
                        + (tally.lowestItemLevel == expected && tally.highestItemLevel == expected) + ")");
            }
        }

        // AC3: the split, the currency share and the base level limit at area levels 1, 10 and 12.
        private void levels(Tally levelOne, long seed) {
            Tally levelTen = simulate(Rarity.NORMAL, 10, false, KILLS, seed);
            Object[][] rows = {{1, levelOne}, {10, levelTen}};
            for (Object[] row : rows) {
                int level = (int) row[0];
                Tally tally = (Tally) row[1];
                note("AC3 area level " + level + ", " + KILLS + " normal kills: "
                        + splitChecks("", tally, MonsterDrops.Kind.NORMAL));
                note("AC3 area level " + level + ": currency " + tally.currency + " of " + tally.drops + " drops: "
                        + within("currency %", tally.currencyShare(), 100 * MonsterDrops.currencyShare(), 3)
                        + "; currencies seen " + tally.currencies);
                note("AC3 area level " + level + ": largest DropLevel seen " + tally.highestDropLevel + ", item level "
                        + tally.highestItemLevel + ": no base above the item level = "
                        + (tally.highestDropLevel <= tally.highestItemLevel));
            }
            boolean levelOneClean = !levelOne.currencies.containsKey("Orb of Scouring")
                    && !levelOne.currencies.containsKey("Orb of Alchemy") && !levelOne.currencies.containsKey("Portal Scroll");
            note("AC3 area level 1: no Orb of Scouring, Orb of Alchemy or Portal Scroll = " + levelOneClean
                    + "; area level 10: no Orb of Scouring = " + !levelTen.currencies.containsKey("Orb of Scouring")
                    + ", Orb of Alchemy " + levelTen.currencies.getOrDefault("Orb of Alchemy", 0) + ", Portal Scroll "
                    + levelTen.currencies.getOrDefault("Portal Scroll", 0));
            Tally levelTwelve = simulate(Rarity.NORMAL, 12, false, KILLS, seed + 1);
            int total = 0;
            int scouring = 0;
            for (MonsterDrops.CurrencyDrop currency : MonsterDrops.currencies()) {
                total += currency.dropLevel() <= 12 ? currency.weight() : 0;
                scouring += currency.base() == ItemBase.ORB_OF_SCOURING ? currency.weight() : 0;
            }
            note(String.format(java.util.Locale.ROOT, "AC3 area level 12: Orb of Scouring (DropLevel 12) can appear = "
                            + "true: weight %d of %d of a currency drop (%.2f %%), seen %d times in %d kills (%d currency "
                            + "drops); largest DropLevel seen %d, no base above the item level = %b", scouring, total,
                    100.0 * scouring / total, levelTwelve.currencies.getOrDefault("Orb of Scouring", 0), KILLS,
                    levelTwelve.currency, levelTwelve.highestDropLevel,
                    levelTwelve.highestDropLevel <= levelTwelve.highestItemLevel));
        }

        // AC4: the rarer monsters' drops are the more often magic or rare.
        private void rarity(Tally normal, Tally magic, Tally rare) {
            note("AC4 magic monster: " + splitChecks("", magic, MonsterDrops.Kind.MAGIC));
            note("AC4 rare monster: " + splitChecks("", rare, MonsterDrops.Kind.RARE));
            double normalBetter = normal.gearShare(Rarity.MAGIC) + normal.gearShare(Rarity.RARE);
            double magicBetter = magic.gearShare(Rarity.MAGIC) + magic.gearShare(Rarity.RARE);
            double rareBetter = rare.gearShare(Rarity.MAGIC) + rare.gearShare(Rarity.RARE);
            note(String.format(java.util.Locale.ROOT, "AC4 magic or rare gear: normal monster %.1f %%, magic monster "
                            + "%.1f %%, rare monster %.1f %% (magic monster better than normal = %b, rare better than magic = "
                            + "%b; rare items: %.1f / %.1f / %.1f %%)", normalBetter, magicBetter, rareBetter,
                    magicBetter > normalBetter, rareBetter > magicBetter && rare.gearShare(Rarity.RARE)
                            > magic.gearShare(Rarity.RARE), normal.gearShare(Rarity.RARE), magic.gearShare(Rarity.RARE),
                    rare.gearShare(Rarity.RARE)));
        }

        // AC5: no gem from a monster; the chest path still makes gems.
        private void gems(Tally normal, Tally magic, Tally rare) {
            int kills = normal.kills + magic.kills + rare.kills;
            int drops = normal.drops + magic.drops + rare.drops;
            note("AC5 gems among " + kills + " monster kills' " + drops + " drops = " + (normal.gems + magic.gems
                    + rare.gems) + " (gems among 15000 monster drops = 0: " + (normal.gems + magic.gems + rare.gems == 0)
                    + ")");
            ItemGenerator chest = new ItemGenerator(new java.util.Random(SEED + 9));
            int gems = 0;
            int count = 10000;
            for (int i = 0; i < count; i++) {
                gems += chest.random().getBase().getGem() != null ? 1 : 0;
            }
            double share = (double) gems / count;
            note(String.format(java.util.Locale.ROOT, "AC5 chest path ItemGenerator.random(): %d gems of %d items, chest "
                    + "gem share = %.3f (between 0.20 and 0.30 = %b)", gems, count, share, share >= 0.2 && share <= 0.3));
        }

        // AC6: Hillock's 200 kills: always a rare, about 4.7 drops, item level 3.
        private void boss() {
            Monster hillock = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock) {
                    hillock = monster;
                }
            }
            MonsterDrops drops = new MonsterDrops(new java.util.Random(SEED + 6));
            Tally tally = new Tally();
            for (int i = 0; i < 200; i++) {
                tally.add(hillock != null ? drops.rollFor(hillock, null) : drops.roll(Rarity.NORMAL, 1, true));
            }
            note("AC6 " + (hillock != null ? "the zone's Hillock (unique = " + hillock.isUnique() + ", level "
                    + hillock.getLevel() + ") through MonsterDrops.rollFor" : "no Hillock in the zone: roll(boss, level 1)")
                    + ": kills with a rare = " + tally.killsWithRare + " of " + tally.kills + "; "
                    + within("drops per kill", tally.perKill(), MonsterDrops.expectedDrops(MonsterDrops.Kind.UNIQUE), 0.4)
                    + "; item levels " + tally.lowestItemLevel + "-" + tally.highestItemLevel + " (all 3 = "
                    + (tally.lowestItemLevel == 3 && tally.highestItemLevel == 3) + "); " + tally.split()
                    + ", currency " + tally.currency);
        }

        // AC7: the Hungry Corpse's "drops nothing" flag.
        private void hungryCorpse() {
            HungryCorpse corpse = new HungryCorpse(0, 0, 1, 1, 0, 0);
            MonsterDrops drops = new MonsterDrops(new java.util.Random(SEED + 7));
            int count = 0;
            for (int i = 0; i < 1000; i++) {
                count += drops.rollFor(corpse, null).size();
            }
            note("AC7 hungry corpse drops = " + count + " over 1000 kills (drops nothing flag = " + corpse.dropsNothing()
                    + ", equal = " + (count == 0) + ")");
        }
    }

    // AC8: a normal, a magic and a rare Drowned in a row 120 px below the player, killed in turn
    // with the drop roll forced (each drops its whole number and the remainder), then the labels shot.
    static class MonsterDropsPictures extends MonsterDropsScript {
        private final java.util.List<Monster> killed = new java.util.ArrayList<>();
        private final java.util.List<java.util.List<Item>> dropped = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "monster_drops_pictures";
        }

        @Override
        protected void script() {
            Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
            then(1, () -> {
                clearGround();
                long seed = pictureSeed();
                zone.getCombat().seedDrops(seed);
                zone.getCombat().forceDropRoll(0.0);
                note("AC8 drop seed " + seed + " (the first whose rare monster drops a normal, a magic and a rare "
                        + "item and whose drops hold currency)");
            });
            for (int i = 0; i < rarities.length; i++) {
                int index = i;
                then(1, () -> {
                    Monster monster = place(player.getFeetX() + (index - 1) * 340, player.getFeetY() + 120,
                            rarities[index], 4910 + index);
                    kill(monster);
                    killed.add(monster);
                    dropped.add(zone.getCombat().getLog().getLastDrops());
                });
            }
            then(10, () -> zone.getCombat().forceDropRoll(null));
            then(1, () -> {
                FrameCapture.request("monster_drops_pictures");
                for (int i = 0; i < killed.size(); i++) {
                    Monster monster = killed.get(i);
                    note("AC8 " + monster.getRarity() + " Drowned at " + Math.round(monster.getFeetX()) + ","
                            + Math.round(monster.getFeetY()) + " (screen " + zone.getCamera().toScreenX(monster.getFeetX())
                            + "," + zone.getCamera().toScreenY(monster.getFeetY()) + "), dead = " + monster.isDead()
                            + ", " + dropped.get(i).size() + " drops:");
                    for (Item item : dropped.get(i)) {
                        note("AC8   " + describe(item) + ", label colour " + colour(GroundLabels.labelColour(item))
                                + ", label " + labelOf(item));
                    }
                }
            });
            then(2, () -> {
                clearGround();
                for (Monster monster : killed) {
                    zone.getInstance().removeMonsterNow(monster);
                }
            });
        }

        // The label box of a dropped item, as last drawn, and whether it overlaps another label.
        private String labelOf(Item item) {
            for (GroundItem ground : zone.getInstance().getGroundItems()) {
                if (ground.item() == item) {
                    java.awt.Rectangle box = zone.getGroundLabels().labelBoxOf(ground);
                    if (box == null) {
                        return "not drawn";
                    }
                    boolean overlaps = false;
                    for (GroundItem other : zone.getInstance().getGroundItems()) {
                        java.awt.Rectangle otherBox = other == ground ? null : zone.getGroundLabels().labelBoxOf(other);
                        overlaps |= otherBox != null && otherBox.intersects(box);
                    }
                    return "box x " + box.x + "-" + (box.x + box.width) + ", y " + box.y + "-" + (box.y + box.height)
                            + ", overlaps another label = " + overlaps;
                }
            }
            return "not on the ground";
        }

        private static String colour(java.awt.Color c) {
            return "rgb(" + c.getRed() + "," + c.getGreen() + "," + c.getBlue() + ")";
        }

        // The same rolls the scene will make (normal, magic, rare, the roll forced to 0), replayed
        // from seeds until the rare's drops show the three colours and currency is among them.
        private long pictureSeed() {
            Rarity[] rarities = {Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE};
            for (long seed = 1; ; seed++) {
                MonsterDrops drops = new MonsterDrops(new java.util.Random(seed));
                java.util.List<Item> all = new java.util.ArrayList<>();
                java.util.List<Item> rare = java.util.List.of();
                for (Rarity rarity : rarities) {
                    rare = drops.roll(rarity, 1, false, 0.0);
                    all.addAll(rare);
                }
                java.util.Set<Rarity> colours = java.util.EnumSet.noneOf(Rarity.class);
                for (Item item : rare) {
                    if (item.getBase().canHaveModifiers()) {
                        colours.add(item.getRarity());
                    }
                }
                boolean currency = all.stream().anyMatch(item -> item.getBase().isCurrency());
                if (colours.size() == 3 && currency) {
                    return seed;
                }
            }
        }
    }

    // AC9: 40 monsters of mixed rarity killed inside 10 updates (drop rolls timed), then 300
    // updates with their labels on the ground; then the frame times.
    static class MonsterDropsFrameTime extends MonsterDropsScript {
        private final java.util.List<Monster> placed = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;
        private double rollsBefore;

        @Override
        protected String name() {
            return "monster_drops_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                clearGround();
                for (int i = 0; i < 40; i++) {
                    Rarity rarity = i % 5 == 4 ? Rarity.RARE : i % 5 >= 2 ? Rarity.MAGIC : Rarity.NORMAL;
                    double angle = Math.PI * 2 * i / 40;
                    double radius = 220 + 160 * (i % 3);
                    placed.add(place(player.getFeetX() + Math.cos(angle) * radius * 1.6,
                            player.getFeetY() + Math.sin(angle) * radius * 0.8, rarity, 4950 + i));
                }
                rollsBefore = zone.getCombat().getDropRollMillis();
                note("AC9 setup: 40 Drowned placed around the player (16 normal, 16 magic, 8 rare)");
            });
            for (int step = 0; step < 10; step++) {
                int first = step * 4;
                then(1, () -> {
                    for (int i = first; i < first + 4; i++) {
                        kill(placed.get(i));
                    }
                });
            }
            then(2, () -> {
                int dead = 0;
                for (Monster monster : placed) {
                    dead += monster.isDead() ? 1 : 0;
                }
                double millis = zone.getCombat().getDropRollMillis() - rollsBefore;
                note(String.format(java.util.Locale.ROOT, "AC9 %d of 40 killed inside 10 updates, drop rolls took %.2f ms "
                                + "in all (under 100 = %b), %d ground items", dead, millis, millis < 100,
                        zone.getInstance().getGroundItems().size()));
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("monster_drops_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC9 300 updates with the drops' labels on the ground", measured));
                note(frameLimits("AC9", measured));
                clearGround();
                for (Monster monster : placed) {
                    zone.getInstance().removeMonsterNow(monster);
                }
            });
        }
    }
}
