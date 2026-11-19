package Exile;

import Engine.FrameCapture;

import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Every scripted screenshot run, by name (-Dcapture.scenario=<name>).
// Each feature built by the agent loop adds its own scenario here.
public final class CaptureScenarios {
    private static final Map<String, Supplier<CaptureScenario>> SCENARIOS = new TreeMap<>();

    static {
        SCENARIOS.put("zone_start", ZoneStart::new);
        SCENARIOS.put("target_normal", () -> new TargetMonster(Rarity.NORMAL));
        SCENARIOS.put("target_magic", () -> new TargetMonster(Rarity.MAGIC));
        SCENARIOS.put("target_rare", () -> new TargetMonster(Rarity.RARE));
        SCENARIOS.put("monster_packs", MonsterPacks::new);
        SCENARIOS.put("cooldown_in_game", CooldownInGame::new);
        SCENARIOS.put("cooldown_unit", CooldownUnit::new);
        SCENARIOS.put("minimap_start", MinimapStart::new);
        SCENARIOS.put("minimap_explored", MinimapExplored::new);
        SCENARIOS.put("keybind_open", KeyBindOpen::new);
        SCENARIOS.put("keybind_rebind", KeyBindRebind::new);
        SCENARIOS.put("keybind_conflict", KeyBindConflict::new);
        SCENARIOS.put("safe_changes", CaptureScenarios::safeChangesThenOlder);
        SCENARIOS.put("monster_values", CaptureScenarios::monsterValuesThenOlder);
        SCENARIOS.put("free_zone_resources", CaptureScenarios::olderThenFreeZoneResources);
        SCENARIOS.put("player_base_values", CaptureScenarios::playerBaseValuesThenOlder);
        SCENARIOS.put("life_bars", CaptureScenarios::zoneStartThenLifeBars);
    }

    private CaptureScenarios() {
    }

    public static CaptureScenario get(String name) {
        Supplier<CaptureScenario> scenario = SCENARIOS.get(name);
        if (scenario == null) {
            throw new IllegalArgumentException("Unknown capture scenario: " + name
                    + " (known: " + SCENARIOS.keySet() + ")");
        }
        return scenario.get();
    }

    // The first zone one second after it has loaded.
    private static class ZoneStart implements CaptureScenario {
        // Frame times of updates 1-60 (update and draw of the previous frame), to compare runs.
        private double frameMillis;
        private int frames;
        // The last average measured, for a scenario played after this one in the same run.
        static double lastAverageMillis = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone >= 1 && updatesInZone <= 60) {
                frameMillis += game.getLastFrameMillis();
                frames++;
            }
            if (updatesInZone == 60) {
                lastAverageMillis = frameMillis / frames;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "zone_start: average frame time over updates 1-60 = %.2f ms", lastAverageMillis));
                FrameCapture.request("zone_start");
                FrameCapture.note("zone " + game.getCurrentZone().getInstance().getArea().getName()
                        + ", player at " + Math.round(game.getPlayer().getFeetX())
                        + "," + Math.round(game.getPlayer().getFeetY())
                        + "; shot zone_start, FPS shown " + game.getFps()
                        + ", monsters left " + game.getCurrentZone().getInstance().countLivingMonsters());
            } else if (updatesInZone == 62) {
                game.stop();
            }
        }
    }

    // One monster of a rarity placed 250 px right of the player, idle (it doesn't notice
    // the player), the mouse on it: its name plate shows at the top of the screen.
    // The notes give its values next to those of a normal Drowned, to check the bonuses.
    private static class TargetMonster implements CaptureScenario {
        private final Rarity rarity;
        private Monster monster;

        TargetMonster(Rarity rarity) {
            this.rarity = rarity;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                monster = makeMonster(player.getFeetX() + 250, player.getFeetY());
                monster.noticeRange = 0;
                zone.prepare(monster);
                monster.face(Engine.Facing.LEFT);
                zone.getInstance().addMonsterNow(monster);
                pointAt(game, zone, monster);
            } else if (updatesInZone == 40) {
                String shot = "target_" + rarity.name().toLowerCase();
                FrameCapture.request(shot);
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(shot + ": mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + ", hovered monster is the placed one = " + (hovered == monster)
                        + ", its state " + monster.getState());
                FrameCapture.note(shot + ": " + describe(monster, player));
                if (rarity != Rarity.NORMAL) {
                    Monster normal = new Monster(0, 0, 1);
                    FrameCapture.note(shot + ": normal Drowned for comparison: " + describe(normal, player));
                    MonsterModifiers.RarityRules rules = MonsterModifiers.rules(rarity);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: checks: life %.0f = round(%.2f (with modifiers) x %.2f (+%.0f%% final)) -> %b; "
                                    + "experience %.1f = %.1f x %.2f (+%.0f%%) -> %b; "
                                    + "movement %.3f = %.3f x %.2f (+%.0f%%) -> %b",
                            shot, monster.getMaximumLife(), monster.getLifeBeforeRarity(), 1 + rules.lifeFinal() / 100,
                            rules.lifeFinal(),
                            close(monster.getMaximumLife(),
                                    Math.round(monster.getLifeBeforeRarity() * (1 + rules.lifeFinal() / 100))),
                            monster.getExperience(), normal.getExperience(), 1 + rules.experience() / 100,
                            rules.experience(),
                            close(monster.getExperience(), normal.getExperience() * (1 + rules.experience() / 100)),
                            monster.getSpeed(), normal.getSpeed(), 1 + rules.movement() / 100, rules.movement(),
                            close(monster.getSpeed(), normal.getSpeed() * (1 + rules.movement() / 100))));
                    if (monster.getModifierNames().contains("Fecund")) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: Fecund: life before the rarity bonus %.2f = normal %.2f x 1.40 -> %b",
                                shot, monster.getLifeBeforeRarity(), normal.getBaseLife(),
                                close(monster.getLifeBeforeRarity(), normal.getBaseLife() * 1.4)));
                    }
                }
            } else if (updatesInZone == 42) {
                // Taken away again, so a scenario that follows in the same run starts as usual.
                zone.getInstance().removeMonsterNow(monster);
                game.stop();
            }
        }

        // A monster of the scenario's rarity. A rare is rolled until it has Fecund, so the
        // notes can show that modifier's effect on life.
        private Monster makeMonster(double x, double y) {
            for (long seed = 1; ; seed++) {
                Monster made = new Monster(x, y, seed);
                MonsterModifiers.give(made, rarity, new java.util.Random(seed));
                if (rarity != Rarity.RARE || made.getModifierNames().contains("Fecund")) {
                    return made;
                }
            }
        }
    }

    // Monster numbers from the game tables: Drowned built outside the zone's list (normal,
    // magic and rare at level 1, normal at level 5) are logged with the values the tables
    // give, 1000 hits are rolled, the level table is checked row by row against the
    // reference; then a normal Drowned is placed 250 px right of the player and hovered.
    private static class MonsterValues implements CaptureScenario {
        // DefaultMonsterStats levels 1-13 as the reference (TODO.md rule R1) lists them:
        // level, Damage, MonsterLife, Experience, Evasion, Accuracy, Armour.
        private static final double[][] REFERENCE_LEVELS = {
                {1, 4.99, 22, 20, 67, 14, 16}, {2, 5.56, 26, 20, 86, 15, 23}, {3, 6.16, 31, 25, 104, 15, 30},
                {4, 6.81, 36, 38, 124, 16, 39}, {5, 7.5, 42, 51, 144, 17, 48}, {6, 8.23, 48, 67, 166, 18, 59},
                {7, 9.0, 55, 88, 188, 19, 71}, {8, 9.82, 62, 113, 211, 20, 84}, {9, 10.7, 70, 141, 234, 21, 99},
                {10, 11.62, 78, 173, 259, 23, 115}, {11, 12.6, 87, 211, 285, 24, 133},
                {12, 13.64, 97, 250, 311, 25, 152}, {13, 14.74, 107, 297, 339, 26, 174}};
        private Monster target;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                noteBuilt();
                noteHits();
                noteLevelTable();
                target = new Monster(player.getFeetX() + 250, player.getFeetY(), 1,
                        zone.getInstance().getArea().getLevel());
                target.noticeRange = 0;
                zone.prepare(target);
                target.face(Engine.Facing.LEFT);
                zone.getInstance().addMonsterNow(target);
                pointAt(game, zone, target);
            } else if (updatesInZone == 40) {
                FrameCapture.request("monster_values");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "monster_values: area %s level %d; placed a normal Drowned %.0f px right of the player, "
                                + "hovered it = %b, its life %.0f / %.0f",
                        zone.getInstance().getArea().getName(), zone.getInstance().getArea().getLevel(),
                        target.getFeetX() - player.getFeetX(), hovered == target, target.getLife(),
                        target.getMaximumLife()));
            } else if (updatesInZone == 42) {
                // Taken away again, so the scenarios that follow in the same run start as usual.
                zone.getInstance().removeMonsterNow(target);
                game.stop();
            }
        }

        // AC1-AC3: each built monster next to the numbers the spec works out by hand.
        private void noteBuilt() {
            Monster normal = new Monster(0, 0, 1, 1);
            noteMonster("normal level 1", normal);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check normal level 1: life %.0f (expected 24 = round(22 x 1.08 = 23.76)) -> %b; "
                            + "hit %.3f to %.3f, rolled to a tenth %.1f to %.1f (expected 3.1 to 5.8 = 4.49 +/- 30%%) -> %b; "
                            + "attack time %.0f ms (expected 2400) -> %b; experience %.1f (expected 18 = 20 x 0.90) -> %b",
                    normal.getMaximumLife(), normal.getMaximumLife() == 24,
                    normal.getMinDamage(), normal.getMaxDamage(),
                    MonsterStats.roundHit(normal.getMinDamage()), MonsterStats.roundHit(normal.getMaxDamage()),
                    close(MonsterStats.roundHit(normal.getMinDamage()), 3.1)
                            && close(MonsterStats.roundHit(normal.getMaxDamage()), 5.8),
                    normal.getAttackRestUpdates() * 1000.0 / 60, normal.getAttackRestUpdates() == 144,
                    normal.getExperience(), close(normal.getExperience(), 18)));

            MonsterModifiers.RarityRules magicRules = MonsterModifiers.rules(Rarity.MAGIC);
            MonsterModifiers.RarityRules rareRules = MonsterModifiers.rules(Rarity.RARE);
            boolean sameFactors = close(1 + magicRules.lifeFinal() / 100, 2.48) && close(1 + rareRules.lifeFinal() / 100, 4.90)
                    && close(1 + magicRules.experience() / 100, 3.5) && close(1 + rareRules.experience() / 100, 8.5);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "rarity factors in the code (spec 001, monster_mods.txt): life magic x%.2f rare x%.2f, "
                            + "experience magic x%.2f rare x%.2f; equal to the spec's x2.48 / x4.90 / x3.5 / x8.5 = %b",
                    1 + magicRules.lifeFinal() / 100, 1 + rareRules.lifeFinal() / 100,
                    1 + magicRules.experience() / 100, 1 + rareRules.experience() / 100, sameFactors));
            noteRarity(Rarity.MAGIC, 59, 63);
            noteRarity(Rarity.RARE, 116, 153);

            Monster level5 = new Monster(0, 0, 1, 5);
            noteMonster("normal level 5", level5);
            MonsterStats stats5 = MonsterStats.of("Drowned", 5, Rarity.NORMAL);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check normal level 5: life %.0f (expected 45 = round(42 x 1.08 = 45.36)) -> %b; "
                            + "hit mean %.2f (expected 6.75 = 7.5 x 0.90) -> %b; experience %.0f (expected 46 = round(51 x 0.90 = 45.9)) -> %b",
                    level5.getMaximumLife(), level5.getMaximumLife() == 45,
                    stats5.baseHit(), close(stats5.baseHit(), 6.75),
                    level5.getExperience(), close(level5.getExperience(), 46)));
        }

        // A magic or rare Drowned at level 1: the tables' value before any modifier, and the
        // built monster (whose modifiers may add life on top).
        private void noteRarity(Rarity rarity, double expectedLife, double expectedExperience) {
            MonsterStats stats = MonsterStats.of("Drowned", 1, rarity);
            Monster monster = new Monster(0, 0, 3, 1);
            MonsterModifiers.give(monster, rarity, new java.util.Random(3));
            String name = rarity.name().toLowerCase() + " level 1";
            noteMonster(name, monster);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check %s: life before any modifier %.0f (= round(23.76 x %.2f = %.2f), expected %.0f) -> %b; "
                            + "experience %.1f (expected %.0f) -> %b; this one's modifiers %s give it %.0f life",
                    name, stats.maximumLife(), stats.lifeFactor(), stats.baseLife() * stats.lifeFactor(), expectedLife,
                    stats.maximumLife() == expectedLife, monster.getExperience(), expectedExperience,
                    close(monster.getExperience(), expectedExperience), monster.getModifierNames(),
                    monster.getMaximumLife()));

            // The rarity's damage factor is applied once: 1000 rolled physical hits stay in the
            // table range times that factor (applied twice they would go past its top).
            MonsterModifiers.RarityRules rules = MonsterModifiers.rules(rarity);
            double factor = (1 + rules.damageFinal() / 100) * (1 - rules.attackSpeed() / 100);
            double low = MonsterStats.roundHit(stats.minHit() * factor);
            double high = MonsterStats.roundHit(stats.maxHit() * factor);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            for (int i = 0; i < 1000; i++) {
                double hit = monster.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "check %s hits: table range %.3f to %.3f x damage factor %.3f once "
                            + "(+%.0f%% final x (1 - %.0f%%) for its faster attacks), kept to a tenth = %.1f to %.1f; "
                            + "1000 rolled hits %.1f to %.1f, inside it -> %b; factor used by the monster x%.3f -> %b",
                    name, stats.minHit(), stats.maxHit(), factor, rules.damageFinal(), rules.attackSpeed(), low, high,
                    lowest, highest, lowest >= low - 1e-9 && highest <= high + 1e-9,
                    monster.getDamageMultiplier(), close(monster.getDamageMultiplier(), factor)));
        }

        private void noteMonster(String name, Monster monster) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s Drowned: level %d, maximum life %.0f (base %.2f), hit range %.2f to %.2f from the table, "
                            + "x%.3f rarity damage once = %.2f to %.2f per hit, attack time %d updates = %.0f ms, "
                            + "experience %.0f",
                    name, monster.getLevel(), monster.getMaximumLife(), monster.getBaseLife(),
                    monster.getMinDamage(), monster.getMaxDamage(), monster.getDamageMultiplier(),
                    monster.getMinDamage() * monster.getDamageMultiplier(),
                    monster.getMaxDamage() * monster.getDamageMultiplier(),
                    monster.getAttackRestUpdates(), monster.getAttackRestUpdates() * 1000.0 / 60,
                    monster.getExperience()));
        }

        // AC4: 1000 hits of a normal level 1 Drowned.
        private void noteHits() {
            Monster monster = new Monster(0, 0, 11, 1);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double total = 0;
            int count = 1000;
            for (int i = 0; i < count; i++) {
                double hit = monster.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
                total += hit;
            }
            double mean = total / count;
            // Each hit is kept to a tenth (MonsterStats.roundHit), so the literal bounds hold:
            // 3.144 rolls as 3.1 at the lowest, 5.838 as 5.8 at the highest.
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "1000 hits of a normal level 1 Drowned (each kept to a tenth; exact table range 3.144 to 5.838): "
                            + "lowest %.3f (>= 3.1: %b), highest %.3f (<= 5.8: %b), mean %.3f (within 0.1 of 4.49: %b)",
                    lowest, lowest >= 3.1 - 1e-9, highest, highest <= 5.8 + 1e-9,
                    mean, Math.abs(mean - 4.49) <= 0.1));
        }

        // AC5: every row of the level table next to the reference's numbers.
        private void noteLevelTable() {
            boolean all = MonsterStats.levels().size() == REFERENCE_LEVELS.length;
            for (double[] row : REFERENCE_LEVELS) {
                MonsterStats.Level level = MonsterStats.level((int) row[0]);
                boolean same = close(level.damage(), row[1]) && close(level.life(), row[2])
                        && close(level.experience(), row[3]) && close(level.evasion(), row[4])
                        && close(level.accuracy(), row[5]) && close(level.armour(), row[6]);
                all &= same;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "level table %d: Damage %.2f, MonsterLife %.0f, Experience %.0f, Evasion %.0f, Accuracy %.0f, "
                                + "Armour %.0f; equal to table = %b",
                        level.level(), level.damage(), level.life(), level.experience(), level.evasion(),
                        level.accuracy(), level.armour(), same));
            }
            FrameCapture.note("level table: " + MonsterStats.levels().size() + " rows (levels "
                    + MonsterStats.levels().keySet() + "), all equal to table = " + all);
        }
    }

    // Logs every pack of the Twilight Strand, shoots a magic pack and a rare-led pack
    // (the mouse on one of their monsters), then leaves and comes back as the L key does
    // and checks the instance still has the same packs.
    private static class MonsterPacks implements CaptureScenario {
        private boolean reloaded;
        private AreaInstance before;
        private String packsBefore;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            AreaInstance instance = zone.getInstance();
            if (!reloaded) {
                switch (updatesInZone) {
                    case 30 -> logPacks(instance);
                    case 31 -> goTo(game, pick(instance, MonsterPack.Kind.MAGIC));
                    case 32 -> pointAt(game, zone, pick(instance, MonsterPack.Kind.MAGIC).members().get(0));
                    case 38 -> shoot(game, zone, "monster_packs", pick(instance, MonsterPack.Kind.MAGIC));
                    case 40 -> goTo(game, pick(instance, MonsterPack.Kind.RARE_LED));
                    case 41 -> pointAt(game, zone, pick(instance, MonsterPack.Kind.RARE_LED).members().get(0));
                    case 47 -> shoot(game, zone, "monster_packs_rare", pick(instance, MonsterPack.Kind.RARE_LED));
                    // Not asked by the spec: a pack near Hillock, to check the plate goes under his bar.
                    case 48 -> {
                        if (nearBoss(instance) != null) {
                            goTo(game, nearBoss(instance));
                        }
                    }
                    case 49 -> {
                        if (nearBoss(instance) != null) {
                            pointAt(game, zone, nearBoss(instance).members().get(0));
                            FrameCapture.request("monster_packs_boss");
                        }
                    }
                    case 50 -> {
                        game.getMouse().release();
                        before = instance;
                        packsBefore = packsText(instance);
                        reloaded = true;
                        game.travelTo(instance.getArea().getId());
                    }
                    default -> { }
                }
            } else if (updatesInZone == 10) {
                boolean same = instance == before && packsText(instance).equals(packsBefore);
                FrameCapture.note("after reload: same instance = " + (instance == before)
                        + ", packs " + instance.getPacks().size());
                FrameCapture.note("after reload: same packs = " + same);
            } else if (updatesInZone == 12) {
                game.stop();
            }
        }

        private void logPacks(AreaInstance instance) {
            int[] counts = new int[MonsterPack.Kind.values().length];
            int monsters = 0;
            for (MonsterPack pack : instance.getPacks()) {
                counts[pack.kind().ordinal()]++;
                monsters += pack.members().size();
                FrameCapture.note("pack " + pack.describe());
            }
            int packs = instance.getPacks().size();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "packs: %d, monsters in packs: %d; normal %d (%.0f%%), magic %d (%.0f%%, reference 17%%), "
                            + "rare-led %d (%.0f%%, reference 8%%)",
                    packs, monsters, counts[0], 100.0 * counts[0] / packs, counts[1], 100.0 * counts[1] / packs,
                    counts[2], 100.0 * counts[2] / packs));
        }

        // Puts the player left of the pack, so the camera shows the pack right of the middle
        // of the screen (clear of the name plate). The pack stays where it is for the shot.
        private void goTo(ExileGame game, MonsterPack pack) {
            game.getPlayer().placeAt(pack.centreX() - 330, pack.centreY() + 40);
            for (Monster monster : pack.members()) {
                monster.noticeRange = 0;
            }
        }

        private void shoot(ExileGame game, ZoneScene zone, String shot, MonsterPack pack) {
            FrameCapture.request(shot);
            Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
            FrameCapture.note(shot + ": " + pack.kind() + " pack of " + pack.members().size() + " at "
                    + Math.round(pack.centreX()) + "," + Math.round(pack.centreY())
                    + ", hovered its first monster = " + (hovered == pack.members().get(0)));
            FrameCapture.note(shot + ": hovered " + (hovered == null ? "nothing" : describe(hovered, game.getPlayer())));
        }

        // A pack of this kind for a screenshot: with several monsters and away from the boss
        // (whose bar would show) if there is one, else the first of that kind.
        private MonsterPack pick(AreaInstance instance, MonsterPack.Kind kind) {
            MonsterPack fallback = null;
            for (MonsterPack pack : instance.getPacks()) {
                if (pack.kind() != kind) {
                    continue;
                }
                if (fallback == null) {
                    fallback = pack;
                }
                if (pack.members().size() >= 2 && distanceToBoss(instance, pack) > 1600) {
                    return pack;
                }
            }
            if (fallback == null) {
                throw new IllegalStateException("No " + kind + " pack in " + instance.getArea().getName());
            }
            return fallback;
        }

        private MonsterPack nearBoss(AreaInstance instance) {
            for (MonsterPack pack : instance.getPacks()) {
                if (distanceToBoss(instance, pack) < 1200) {
                    return pack;
                }
            }
            return null;
        }

        private double distanceToBoss(AreaInstance instance, MonsterPack pack) {
            for (Monster monster : instance.getMonsters()) {
                if (monster.isUnique()) {
                    return Math.hypot(monster.getFeetX() - pack.centreX(), monster.getFeetY() - pack.centreY());
                }
            }
            return Double.MAX_VALUE;
        }

        private String packsText(AreaInstance instance) {
            StringBuilder text = new StringBuilder();
            for (MonsterPack pack : instance.getPacks()) {
                text.append(pack.describe()).append('\n');
            }
            return text.toString();
        }
    }

    // The Cooldown class on its own: a script of calls, each with the expected result next
    // to the real one.
    private static class CooldownUnit implements CaptureScenario {
        private boolean allPassed = true;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 2) {
                game.stop();
            }
            if (updatesInZone != 0) {
                return;
            }
            // A shot only so the capture run has a picture; the notes are the result.
            FrameCapture.request("cooldown_unit");
            Engine.Cooldown timer = new Engine.Cooldown();
            timer.start(3);
            check("start(3) remaining", 3, timer.remaining());
            check("start(3) ready", false, timer.isReady());
            for (int i = 0; i < 3; i++) {
                timer.tick();
            }
            check("after 3 tick() ready", true, timer.isReady());
            check("after 3 tick() remaining", 0, timer.remaining());
            timer.tick();
            check("extra tick() remaining", 0, timer.remaining());
            check("Cooldown.seconds(1.65)", 99, Engine.Cooldown.seconds(1.65));
            timer.start(60);
            for (int i = 0; i < 30; i++) {
                timer.tick();
            }
            check("fraction() after start(60) and 30 ticks", 0.5, timer.fraction());
            for (int i = 0; i < 30; i++) {
                timer.tick();
            }
            check("fraction() when ready", 0.0, timer.fraction());
            timer.start(10);
            timer.reset();
            check("reset() ready", true, timer.isReady());

            Engine.Cooldown stored = new Engine.Cooldown(2);
            check("new Cooldown(2) uses()", 2, stored.uses());
            check("first tryUse(60)", true, stored.tryUse(60));
            check("uses() after first tryUse", 1, stored.uses());
            check("second tryUse(60)", true, stored.tryUse(60));
            check("uses() after second tryUse", 0, stored.uses());
            check("third tryUse(60)", false, stored.tryUse(60));
            for (int i = 0; i < 60; i++) {
                stored.tick();
            }
            check("uses() after 60 ticks", 1, stored.uses());
            for (int i = 0; i < 60; i++) {
                stored.tick();
            }
            check("uses() after 120 ticks", 2, stored.uses());
            check("new Cooldown() uses()", 1, new Engine.Cooldown().uses());
            FrameCapture.note("all checks passed = " + allPassed);
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            allPassed &= same;
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }

    // The minimap half a second after arriving: only the ground around the spawn is explored.
    // Then the inventory (I) and the passive tree (P) are opened with their keys and shot,
    // to show they still draw over the minimap as before.
    private static class MinimapStart implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            int inventory = java.awt.event.KeyEvent.VK_I;
            int tree = java.awt.event.KeyEvent.VK_P;
            switch (updatesInZone) {
                case 30 -> {
                    FrameCapture.request("minimap_start");
                    noteExplored(game, zone, "minimap_start");
                    noteDrawCost(game, zone);
                }
                case 32, 40 -> pressKey(game, inventory, true);
                case 34, 42 -> pressKey(game, inventory, false);
                case 37 -> {
                    FrameCapture.request("minimap_inventory");
                    noteExplored(game, zone, "minimap_inventory");
                }
                case 44, 52 -> pressKey(game, tree, true);
                case 46, 54 -> pressKey(game, tree, false);
                case 49 -> {
                    FrameCapture.request("minimap_tree");
                    noteExplored(game, zone, "minimap_tree");
                }
                case 56 -> FrameCapture.note("minimap_inventory / minimap_tree: opened with I and P, minimap visible = "
                        + game.getMinimap().isVisible() + "; both closed again");
                case 58 -> nearBoss(game, zone);
                case 60 -> pointAt(game, zone, target);
                case 63 -> {
                    FrameCapture.request("minimap_boss");
                    Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_boss: player %.0f,%.0f is %.0f px from %s (boss bar shows within 1400 px), "
                                    + "hovered the placed rare = %b (its name plate under the boss bar), item \"%s\" on the ground",
                            game.getPlayer().getFeetX(), game.getPlayer().getFeetY(),
                            Math.hypot(boss.getFeetX() - game.getPlayer().getFeetX(), boss.getFeetY() - game.getPlayer().getFeetY()),
                            boss.getName(), hovered == target, item.item().getName()));
                    noteExplored(game, zone, "minimap_boss");
                }
                case 65 -> {
                    // The mouse on the item's name label (drawn 34 px to 4 px above its spot).
                    zone.getCamera().centerOn(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
                    game.getMouse().placeAt(zone.getCamera().toScreenX(item.x()), zone.getCamera().toScreenY(item.y()) - 19);
                }
                case 68 -> {
                    FrameCapture.request("minimap_item");
                    FrameCapture.note("minimap_item: mouse on the label of \"" + item.item().getName()
                            + "\" (its tooltip shows)");
                    noteExplored(game, zone, "minimap_item");
                }
                // Two shots with the player 12 world px apart: the map must move by
                // 12 / 8 = 1.5 screen pixels (1 or 2 after rounding), not a whole 4 px tile.
                case 70 -> {
                    glideFromX = game.getPlayer().getFeetX();
                    FrameCapture.request("minimap_glide_a");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_glide_a: player at world x %.1f, map pixel %d",
                            glideFromX, Math.round(glideFromX / 8)));
                }
                case 71 -> game.getPlayer().placeAt(glideFromX + 12, game.getPlayer().getFeetY());
                case 74 -> {
                    double x = game.getPlayer().getFeetX();
                    FrameCapture.request("minimap_glide_b");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_glide_b: player at world x %.1f (moved %.1f px), map pixel %d, "
                                    + "so the map moved %d screen px (a tile is %d px)",
                            x, x - glideFromX, Math.round(x / 8), Math.round(x / 8) - Math.round(glideFromX / 8),
                            ExploredArea.PIXELS_PER_TILE));
                }
                case 76 -> game.stop();
                default -> { }
            }
        }

        private double glideFromX;
        private Monster boss;
        private Monster target;
        private GroundItem item;

        // Puts the player about 450 px from the boss (so its bar shows), with a rare monster
        // right of the player and an item on the ground left of it. Nothing attacks.
        private void nearBoss(ExileGame game, ZoneScene zone) {
            AreaInstance instance = zone.getInstance();
            ZoneMap map = instance.getMap();
            for (Monster monster : instance.getMonsters()) {
                monster.noticeRange = 0;
                if (monster.isUnique()) {
                    boss = monster;
                }
            }
            java.awt.Point best = null;
            double bestScore = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                double x = map.centerX(tile);
                double y = map.centerY(tile);
                double score = Math.abs(Math.hypot(boss.getFeetX() - x, boss.getFeetY() - y) - 450);
                boolean room = map.isWalkable(x + 250, y) && map.isWalkable(x - 200, y + 120) && y > boss.getFeetY();
                if (room && score < bestScore) {
                    bestScore = score;
                    best = tile;
                }
            }
            Player player = game.getPlayer();
            player.placeAt(map.centerX(best), map.centerY(best));
            for (long seed = 1; target == null || !target.getModifierNames().contains("Fecund"); seed++) {
                target = new Monster(player.getFeetX() + 250, player.getFeetY(), seed);
                MonsterModifiers.give(target, Rarity.RARE, new java.util.Random(seed));
            }
            target.noticeRange = 0;
            zone.prepare(target);
            target.face(Engine.Facing.LEFT);
            instance.addMonsterNow(target);
            item = new GroundItem(new ItemGenerator(new java.util.Random(7)).random(),
                    player.getFeetX() - 200, player.getFeetY() + 120);
            instance.addGroundItemNow(item);
        }
    }

    // The game's timers at work: a normal Drowned next to the player swings twice (the
    // updates between the two swing starts are logged), then the life flask is drunk (its
    // recovery is timed) and a level is gained (the message is timed and shot).
    private static class CooldownInGame implements CaptureScenario {
        // Extra maximum life for the flask test only, so all 70 life of the flask fits.
        private static final double EXTRA_LIFE = 100;
        private static final double LIFE_BEFORE_FLASK = 40;
        private Monster monster;
        private Creature.State lastState;
        private int firstSwing = -1;
        private int drankAt = -1;
        private double lifeBefore;
        private Item flask;
        private int levelUpAt = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                monster = new Monster(player.getFeetX() + 50, player.getFeetY(), 1);
                zone.prepare(monster);
                zone.getInstance().addMonsterNow(monster);
                lastState = monster.getState();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "monster: normal Drowned placed %.0f px right of the player (attack reach %.0f), rarity %s",
                        monster.getFeetX() - player.getFeetX(), monster.attackReach, monster.getRarity()));
                return;
            }
            if (monster == null || firstSwing != -2) {
                if (monster != null) {
                    watchSwings(updatesInZone, player, zone);
                }
                return;
            }
            if (drankAt == -1) {
                drinkFlask(updatesInZone, player);
            } else if (drankAt >= 0) {
                if (!player.isRecovering(flask)) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "flask: recovery ran %d updates (expected %d = 3.0 s x 60), life %.2f -> %.2f, "
                                    + "gained %.2f (expected 70)",
                            updatesInZone - drankAt, 180, lifeBefore, player.getLife(), player.getLife() - lifeBefore));
                    drankAt = -2;
                    player.getStats().removeSource("capture");
                }
            } else if (levelUpAt == -1) {
                int level = player.getLevel();
                player.gainLevel();
                levelUpAt = updatesInZone;
                FrameCapture.request("cooldown_in_game");
                FrameCapture.note("level up: " + level + " -> " + player.getLevel() + " at update " + updatesInZone
                        + ", message showing = " + player.isShowingLevelUp());
            } else if (!player.isShowingLevelUp()) {
                FrameCapture.note("level up: message ended at update " + updatesInZone + ", shown for "
                        + (updatesInZone - levelUpAt) + " updates (expected 240 = 4 s x 60)");
                game.stop();
            }
        }

        // A swing starts when the monster goes into its attack state.
        private void watchSwings(int updatesInZone, Player player, ZoneScene zone) {
            Creature.State state = monster.getState();
            if (state == Creature.State.ATTACK && lastState != Creature.State.ATTACK) {
                if (firstSwing < 0) {
                    firstSwing = updatesInZone;
                    FrameCapture.note("monster: first swing starts at update " + updatesInZone);
                } else {
                    int expected = (int) Math.round(monster.getAttackTime() / monster.getAttackSpeed());
                    FrameCapture.note("monster: second swing starts at update " + updatesInZone);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "monster: updates between swings %d, expected round(%d (AttackSpeed 2400 ms x 60 / 1000) "
                                    + "/ %.2f) = %d -> %b (the swing animation itself is %d updates)",
                            updatesInZone - firstSwing, monster.getAttackTime(), monster.getAttackSpeed(), expected,
                            updatesInZone - firstSwing == expected, monster.getStateDuration(Creature.State.ATTACK)));
                    // Done with it: taken away so nothing hits the player during the flask test.
                    zone.getInstance().removeMonsterNow(monster);
                    firstSwing = -2;
                }
            }
            lastState = state;
        }

        // As key 1 does; the life is lowered first (with extra maximum life) so the whole
        // flask is gained.
        private void drinkFlask(int updatesInZone, Player player) {
            player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, EXTRA_LIFE, "capture"));
            player.takeDamage(player.getLife() - LIFE_BEFORE_FLASK);
            flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
            lifeBefore = player.getLife();
            boolean drunk = player.useFlask(EquipmentSlot.FLASK_1);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask: %s drunk = %b at update %d, life %.2f of %d, life regeneration %.2f/s",
                    flask.getBase().getDisplayName(), drunk, updatesInZone, lifeBefore, player.getMaximumLife(),
                    player.getStats().get(Stat.LIFE_REGENERATION)));
            drankAt = updatesInZone;
        }
    }

    // Walks the player about 3000 px from the spawn along the beach toward the exit (the
    // shortest way over walkable tiles), with the monsters cleared so nothing fights.
    // Then leaves and comes back as the L key does, and hides and shows the minimap with M.
    // Last, goes on along the way to just before the exit, for a shot of the exit marker.
    private static class MinimapExplored implements CaptureScenario {
        private static final double WALK = 3000;
        // How far along the way the player is sent at each update (tiles).
        private static final int LOOK_AHEAD = 6;
        private static final int GIVE_UP = 1300;
        // At the end, the player goes on toward the exit this many way tiles per update and
        // stops this many tiles before it for the exit shot.
        private static final int HOP = 4;
        private static final int EXIT_SHOT_BEFORE = 18;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private double walked;
        private double lastX;
        private double lastY;
        private boolean shot;
        private boolean reloaded;
        private int countBefore;
        private AreaInstance before;
        // Frame times while walking, with the minimap shown and hidden (switched every
        // SWITCH_EVERY updates, after the first SETTLE updates of the zone).
        private static final int SWITCH_EVERY = 20;
        private static final int SETTLE = 60;
        private boolean shownLastFrame = true;
        private double shownMillis;
        private double hiddenMillis;
        private int shownFrames;
        private int hiddenFrames;

        private void noteFrameTimes() {
            double shown = shownMillis / Math.max(1, shownFrames);
            double hidden = hiddenMillis / Math.max(1, hiddenFrames);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "frame time (update + draw) while walking: minimap shown %.3f ms average over %d frames, "
                            + "minimap hidden (baseline) %.3f ms over %d frames, difference %+.3f ms, "
                            + "within 1 ms = %b",
                    shown, shownFrames, hidden, hiddenFrames, shown - hidden, shown - hidden <= 1.0));
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            AreaInstance instance = zone.getInstance();
            Player player = game.getPlayer();
            if (reloaded) {
                afterReload(game, zone, instance, updatesInZone);
                return;
            }
            if (updatesInZone == 1) {
                instance.removeMonstersNowIf(monster -> !monster.isUnique());
                way = wayToExit(instance.getMap(), player.getFeetX(), player.getFeetY());
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                FrameCapture.note("minimap_explored: way to the exit " + way.size() + " tiles, monsters cleared but the boss");
            } else if (updatesInZone > 1 && !shot) {
                // The frame just finished was drawn with the minimap as it was at the last update.
                if (updatesInZone > SETTLE) {
                    if (shownLastFrame) {
                        shownMillis += game.getLastFrameMillis();
                        shownFrames++;
                    } else {
                        hiddenMillis += game.getLastFrameMillis();
                        hiddenFrames++;
                    }
                }
                walked += Math.hypot(player.getFeetX() - lastX, player.getFeetY() - lastY);
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                boolean done = walked >= WALK || updatesInZone >= GIVE_UP;
                if (done && !game.getMinimap().isVisible()) {
                    // Show it again for the shot, on the next update.
                    game.getMinimap().toggle();
                } else if (done) {
                    shot = true;
                    noteFrameTimes();
                    FrameCapture.request("minimap_explored");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_explored: walked %.0f px in %d updates", walked, updatesInZone));
                    noteExplored(game, zone, "minimap_explored");
                    ExploredArea explored = instance.getExplored();
                    int eastColumn = explored.getMap().getColumns() - 5;
                    int eastRow = explored.getMap().getRows() / 2;
                    FrameCapture.note("minimap_explored: unexplored sample tile (far east) " + eastColumn + "," + eastRow
                            + " explored: " + explored.isExplored(eastColumn, eastRow));
                    FrameCapture.note("unexplored sample tile (far east): " + explored.isExplored(eastColumn, eastRow));
                    noteDrawCost(game, zone);
                } else {
                    // Baseline for the frame time: the minimap is shown and hidden in turns
                    // along the same walk.
                    if (updatesInZone % SWITCH_EVERY == 0) {
                        game.getMinimap().toggle();
                    }
                    followWay(zone, player);
                }
                shownLastFrame = game.getMinimap().isVisible();
            } else if (shot) {
                // The frame of the shot is drawn; leave and come back through the cache.
                before = instance;
                countBefore = instance.getExplored().getCount();
                reloaded = true;
                game.travelTo(instance.getArea().getId());
            }
        }

        private void afterReload(ExileGame game, ZoneScene zone, AreaInstance instance, int updatesInZone) {
            switch (updatesInZone) {
                case 10 -> {
                    int count = instance.getExplored().getCount();
                    FrameCapture.note("after reload: same instance = " + (instance == before) + ", explored count "
                            + count + " (before leaving " + countBefore + ")");
                    FrameCapture.note("after reload: same explored count = " + (count == countBefore));
                    pressKey(game, java.awt.event.KeyEvent.VK_M, true);
                }
                case 12 -> pressKey(game, java.awt.event.KeyEvent.VK_M, false);
                case 14 -> {
                    FrameCapture.request("minimap_hidden");
                    FrameCapture.note("minimap visible = " + game.getMinimap().isVisible());
                    noteExplored(game, zone, "minimap_hidden");
                    pressKey(game, java.awt.event.KeyEvent.VK_M, true);
                }
                case 16 -> pressKey(game, java.awt.event.KeyEvent.VK_M, false);
                case 18 -> {
                    FrameCapture.note("minimap visible = " + game.getMinimap().isVisible());
                    // Nothing fights on the way to the exit (the boss is still there).
                    for (Monster monster : instance.getMonsters()) {
                        monster.noticeRange = 0;
                    }
                }
                default -> {
                    if (updatesInZone > 18) {
                        towardExit(game, zone, updatesInZone);
                    }
                }
            }
        }

        // Moves the player along the rest of the way, a few tiles per update (each step
        // reveals the ground around it, as walking would), and stops short of the exit so
        // its marker shows inside the minimap; then shoots it.
        private int exitShotAt = -1;

        private void towardExit(ExileGame game, ZoneScene zone, int updatesInZone) {
            int stop = Math.max(0, way.size() - 1 - EXIT_SHOT_BEFORE);
            if (exitShotAt < 0 && progress < stop) {
                progress = Math.min(stop, progress + HOP);
                java.awt.Point tile = way.get(progress);
                int tileSize = zone.getInstance().getMap().getTileSize();
                game.getPlayer().placeAt((tile.x + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
            } else if (exitShotAt < 0) {
                exitShotAt = updatesInZone + 3;
            } else if (updatesInZone == exitShotAt) {
                ExploredArea explored = zone.getInstance().getExplored();
                Player player = game.getPlayer();
                int tileSize = explored.getMap().getTileSize();
                FrameCapture.request("minimap_exit");
                noteExplored(game, zone, "minimap_exit");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "minimap_exit: explored exit tiles = %b, their middle %.1f,%.1f is %.1f,%.1f tiles from the player "
                                + "(the panel shows about %d tiles each way, so the gold exit diamond is inside it)",
                        explored.hasExploredExit(), explored.getExitColumn(), explored.getExitRow(),
                        explored.getExitColumn() - player.getFeetX() / tileSize,
                        explored.getExitRow() - player.getFeetY() / tileSize,
                        Minimap.SIZE / 2 / ExploredArea.PIXELS_PER_TILE));
            } else if (updatesInZone == exitShotAt + 2) {
                game.stop();
            }
        }

        // Sends the player a few tiles further along the way than the nearest way tile.
        private void followWay(ZoneScene zone, Player player) {
            int tileSize = zone.getInstance().getMap().getTileSize();
            double best = Double.MAX_VALUE;
            int end = Math.min(way.size(), progress + 30);
            for (int i = progress; i < end; i++) {
                double d = Math.hypot((way.get(i).x + 0.5) * tileSize - player.getFeetX(),
                        (way.get(i).y + 0.5) * tileSize - player.getFeetY());
                if (d < best) {
                    best = d;
                    progress = i;
                }
            }
            java.awt.Point next = way.get(Math.min(way.size() - 1, progress + LOOK_AHEAD));
            zone.walkTo((next.x + 0.5) * tileSize, (next.y + 0.5) * tileSize);
        }

        // The shortest way over walkable tiles from a world point to the nearest exit tile.
        private static java.util.List<java.awt.Point> wayToExit(ZoneMap map, double x, double y) {
            int columns = map.getColumns();
            int rows = map.getRows();
            int[] from = new int[columns * rows];
            java.util.Arrays.fill(from, -2);
            int start = (int) (y / map.getTileSize()) * columns + (int) (x / map.getTileSize());
            java.util.ArrayDeque<Integer> open = new java.util.ArrayDeque<>();
            open.add(start);
            from[start] = -1;
            int found = -1;
            int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!open.isEmpty() && found < 0) {
                int cell = open.poll();
                int column = cell % columns;
                int row = cell / columns;
                if (map.tileAtCell(column, row) == ZoneMap.EXIT) {
                    found = cell;
                    break;
                }
                for (int[] step : steps) {
                    int c = column + step[0];
                    int r = row + step[1];
                    char tile = map.tileAtCell(c, r);
                    boolean walkable = tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
                    if (walkable && from[r * columns + c] == -2) {
                        from[r * columns + c] = cell;
                        open.add(r * columns + c);
                    }
                }
            }
            java.util.LinkedList<java.awt.Point> way = new java.util.LinkedList<>();
            for (int cell = found; cell >= 0; cell = from[cell]) {
                way.addFirst(new java.awt.Point(cell % columns, cell / columns));
            }
            return new java.util.ArrayList<>(way);
        }
    }

    // A key press or release, as the keyboard would send it to the game pad.
    private static void pressKey(ExileGame game, int keyCode, boolean pressed) {
        java.awt.event.KeyEvent event = new java.awt.event.KeyEvent(new java.awt.Label(),
                pressed ? java.awt.event.KeyEvent.KEY_PRESSED : java.awt.event.KeyEvent.KEY_RELEASED,
                System.currentTimeMillis(), 0, keyCode, java.awt.event.KeyEvent.CHAR_UNDEFINED);
        if (pressed) {
            game.getGamePad().keyPressed(event);
        } else {
            game.getGamePad().keyReleased(event);
        }
    }

    // The explored tile count next to what the zone has, and the player's tile.
    private static void noteExplored(ExileGame game, ZoneScene zone, String shot) {
        ZoneMap map = zone.getInstance().getMap();
        ExploredArea explored = zone.getInstance().getExplored();
        int walkable = 0;
        int border = 0;
        for (int row = 0; row < map.getRows(); row++) {
            for (int column = 0; column < map.getColumns(); column++) {
                if (isWalkable(map.tileAtCell(column, row))) {
                    walkable++;
                } else if (touchesWalkable(map, column, row)) {
                    border++;
                }
            }
        }
        Player player = game.getPlayer();
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "%s: explored tile count %d, player tile %d,%d (world %.0f,%.0f), zone walkable tiles %d, "
                        + "walkable plus border tiles %d, minimap visible = %b, reveal radius %d tiles",
                shot, explored.getCount(), (int) (player.getFeetX() / map.getTileSize()),
                (int) (player.getFeetY() / map.getTileSize()), player.getFeetX(), player.getFeetY(),
                walkable, walkable + border, game.getMinimap().isVisible(), ExploredArea.REVEAL_RADIUS));
    }

    private static boolean isWalkable(char tile) {
        return tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
    }

    private static boolean touchesWalkable(ZoneMap map, int column, int row) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && isWalkable(map.tileAtCell(column + dx, row + dy))) {
                    return true;
                }
            }
        }
        return false;
    }

    // What the minimap costs: its draw (averaged over many draws on a spare picture) and
    // one reveal step (a fresh mask, so every tile in the circle is new).
    private static void noteDrawCost(ExileGame game, ZoneScene zone) {
        java.awt.image.BufferedImage spare = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = spare.createGraphics();
        Engine.Canvas canvas = new Engine.Canvas(graphics);
        Player player = game.getPlayer();
        ExploredArea explored = zone.getInstance().getExplored();
        boolean visible = game.getMinimap().isVisible();
        if (!visible) {
            game.getMinimap().toggle();
        }
        // One draw per frame while walking at the player's speed (the map is made again each
        // time the player reaches a new tile), back and forth so it stays on explored ground.
        int draws = 300;
        for (int i = 0; i < 30; i++) {
            game.getMinimap().draw(canvas, explored, player.getFeetX() + walkOffset(i, player), player.getFeetY(),
                    player.getFacing());
        }
        long start = System.nanoTime();
        for (int i = 0; i < draws; i++) {
            game.getMinimap().draw(canvas, explored, player.getFeetX() + walkOffset(i, player), player.getFeetY(),
                    player.getFacing());
        }
        double drawMillis = (System.nanoTime() - start) / 1e6 / draws;
        if (!visible) {
            game.getMinimap().toggle();
        }
        graphics.dispose();
        ExploredArea fresh = new ExploredArea(explored.getMap());
        long revealStart = System.nanoTime();
        fresh.revealAround(player.getFeetX(), player.getFeetY());
        double revealMillis = (System.nanoTime() - revealStart) / 1e6;
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "minimap cost: draw %.3f ms per frame (average of %d frames while walking), reveal of a whole new circle %.3f ms "
                        + "(%d tiles; only on updates where the player enters a new tile), game FPS %d",
                drawMillis, draws, revealMillis, fresh.getCount(), game.getFps()));
    }

    // Where a walking player would be after i frames: up to 100 frames one way, then back.
    private static double walkOffset(int i, Player player) {
        int step = i % 200;
        return player.getSpeed() * (step < 100 ? step : 200 - step) - player.getSpeed() * 50;
    }

    // O opens the key binding screen; five updates later it is shot with its five rows.
    private static class KeyBindOpen implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            switch (updatesInZone) {
                case 30 -> game.getGamePad().press(KeyEvent.VK_O);
                case 31 -> game.getGamePad().release(KeyEvent.VK_O);
                case 36 -> {
                    FrameCapture.request("keybind_open");
                    FrameCapture.note("keybind_open: panel open = " + zone.getKeyBindingPanel().isOpen());
                    Player player = game.getPlayer();
                    SkillBar bar = player.getSkillBar();
                    for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                        Skill skill = bar.skillIn(slot, player.getSkills());
                        FrameCapture.note("keybind_open: slot" + (slot + 1) + " = "
                                + (skill == null ? "Empty slot" : skill.getType().getDisplayName())
                                + ", key " + bar.getKeyName(slot));
                    }
                }
                // The close button at the right end of the title bar still closes the panel.
                case 38 -> {
                    java.awt.Point close = zone.getKeyBindingPanel().closeButtonCentre();
                    FrameCapture.note("keybind_open: close button at " + close.x + "," + close.y
                            + " (panel " + 640 + "-" + (640 + Math.round(970 * 0.625)) + " wide)");
                    clickAt(game, close);
                }
                case 39 -> game.getMouse().setLeftPressed(false);
                case 41 -> {
                    FrameCapture.note("keybind_open: clicking the close button closed the panel = "
                            + !zone.getKeyBindingPanel().isOpen());
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // Slot 1 rebound to Z, then one press of Z and one of Q with the mana logged: only Z casts.
    private static class KeyBindRebind implements CaptureScenario {
        private double manaBefore;
        private boolean castOnZ;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            SkillBar bar = player.getSkillBar();
            KeyBindingPanel panel = zone.getKeyBindingPanel();
            switch (updatesInZone) {
                case 30 -> pad.press(KeyEvent.VK_O);
                case 31 -> pad.release(KeyEvent.VK_O);
                case 35 -> clickAt(game, panel.keyBoxCentre(0));
                case 36 -> game.getMouse().setLeftPressed(false);
                case 37 -> FrameCapture.request("keybind_waiting");
                case 38 -> {
                    FrameCapture.note("keybind_rebind: slot1 waiting for a key = " + (panel.getWaitingSlot() == 0)
                            + " (keybind_waiting.png)");
                    FrameCapture.note("keybind_rebind: slot1 key before = " + bar.getKeyName(0));
                    pad.press(KeyEvent.VK_Z);
                }
                case 39 -> pad.release(KeyEvent.VK_Z);
                case 42 -> {
                    FrameCapture.request("keybind_rebind");
                    FrameCapture.note("keybind_rebind: slot1 key before = Q, after = " + bar.getKeyName(0));
                    FrameCapture.note("keybind_rebind: pad watches Z = " + pad.isKeyBound(KeyEvent.VK_Z));
                    FrameCapture.note("keybind_rebind: pad watches Q = " + pad.isKeyBound(KeyEvent.VK_Q));
                }
                case 43 -> pad.press(KeyEvent.VK_O);
                case 44 -> {
                    pad.release(KeyEvent.VK_O);
                    game.getMouse().placeAt(1300, 500);
                }
                case 50 -> {
                    FrameCapture.note("keybind_rebind: panel closed = " + !panel.isOpen());
                    manaBefore = player.getMana();
                    pad.press(KeyEvent.VK_Z);
                }
                case 51 -> {
                    pad.release(KeyEvent.VK_Z);
                    noteCast("Z", manaBefore, player, bar);
                }
                // Long enough for the Z swing to end and the player to act again.
                case 150 -> {
                    FrameCapture.note("keybind_rebind: player can act before the Q press = " + player.canAct());
                    manaBefore = player.getMana();
                    pad.press(KeyEvent.VK_Q);
                }
                case 151 -> {
                    pad.release(KeyEvent.VK_Q);
                    noteCast("Q", manaBefore, player, bar);
                }
                case 152 -> {
                    FrameCapture.request("keybind_rebind_after");
                    game.stop();
                }
                default -> { }
            }
        }

        private void noteCast(String key, double before, Player player, SkillBar bar) {
            double cost = Math.floor(bar.skillIn(0, player.getSkills()).computeStats(player).manaCost);
            double after = player.getMana();
            // Mana regenerates a little during the update, so the drop is a bit under the cost.
            boolean cast = cost > 0 && before - after > cost / 2;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "keybind_rebind: press %s: mana before %.2f, after %.2f (slot1 skill costs %.0f), player state %s -> cast on %s = %b",
                    key, before, after, cost, player.getState(), key, cast));
            if (key.equals("Q")) {
                FrameCapture.note("keybind_rebind: cast on Z = " + castOnZ + ", cast on Q = " + cast);
            } else {
                castOnZ = cast;
            }
        }
    }

    // I refused (shot with the red message), Escape cancels, a click on a key box while
    // waiting neither walks nor casts, slot 2 takes slot 3's key (swap), then reset.
    private static class KeyBindConflict implements CaptureScenario {
        private double xBefore;
        private double yBefore;
        private double manaBefore;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            SkillBar bar = player.getSkillBar();
            KeyBindingPanel panel = zone.getKeyBindingPanel();
            switch (updatesInZone) {
                case 30 -> pad.press(KeyEvent.VK_O);
                case 31 -> pad.release(KeyEvent.VK_O);
                case 35 -> clickAt(game, panel.keyBoxCentre(0));
                case 36 -> game.getMouse().setLeftPressed(false);
                case 38 -> pad.press(KeyEvent.VK_I);
                case 39 -> pad.release(KeyEvent.VK_I);
                case 41 -> {
                    FrameCapture.request("keybind_conflict");
                    FrameCapture.note("keybind_conflict: message \"" + panel.getMessage() + "\"");
                    FrameCapture.note("keybind_conflict: refused I -> key kept = " + (bar.getKey(0) == KeyEvent.VK_Q)
                            + " (slot1 key " + bar.getKeyName(0) + "), inventory opened = " + zone.isInventoryOpen());
                }
                // Escape while waiting: no change, and the game doesn't quit.
                case 45 -> clickAt(game, panel.keyBoxCentre(0));
                case 46 -> game.getMouse().setLeftPressed(false);
                case 48 -> {
                    FrameCapture.note("keybind_conflict: before Escape: waiting = " + panel.isWaiting()
                            + ", keys " + keys(bar));
                    pad.press(KeyEvent.VK_ESCAPE);
                }
                case 49 -> pad.release(KeyEvent.VK_ESCAPE);
                case 51 -> FrameCapture.note("keybind_conflict: Escape while waiting cancels without a change = "
                        + (!panel.isWaiting() && keys(bar).equals("Q W E R T")) + " (waiting " + panel.isWaiting()
                        + ", keys " + keys(bar) + ", panel still open " + panel.isOpen() + ")");
                // A click on a key box while one waits: the player doesn't walk, no skill fires.
                case 55 -> clickAt(game, panel.keyBoxCentre(0));
                case 56 -> game.getMouse().setLeftPressed(false);
                case 58 -> {
                    xBefore = player.getFeetX();
                    yBefore = player.getFeetY();
                    manaBefore = player.getMana();
                    FrameCapture.note("keybind_conflict: waiting for slot1 = " + (panel.getWaitingSlot() == 0)
                            + ", clicking slot4's key box");
                    clickAt(game, panel.keyBoxCentre(3));
                }
                case 59 -> game.getMouse().setLeftPressed(false);
                case 75 -> {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "keybind_conflict: click while waiting: player at %.1f,%.1f before, %.1f,%.1f after -> unchanged = %b; "
                                    + "mana %.2f before, %.2f after -> no skill fired = %b; now waiting for slot %d",
                            xBefore, yBefore, player.getFeetX(), player.getFeetY(),
                            xBefore == player.getFeetX() && yBefore == player.getFeetY(),
                            manaBefore, player.getMana(), player.getMana() >= manaBefore, panel.getWaitingSlot() + 1));
                    pad.press(KeyEvent.VK_ESCAPE);
                }
                case 76 -> pad.release(KeyEvent.VK_ESCAPE);
                // Slot 2 (W) takes slot 3's key (E): they swap.
                case 80 -> clickAt(game, panel.keyBoxCentre(1));
                case 81 -> game.getMouse().setLeftPressed(false);
                case 83 -> pad.press(KeyEvent.VK_E);
                case 84 -> pad.release(KeyEvent.VK_E);
                case 86 -> {
                    FrameCapture.request("keybind_swap");
                    FrameCapture.note("keybind_conflict: swap: slot2 = " + bar.getKeyName(1) + ", slot3 = " + bar.getKeyName(2));
                    FrameCapture.note("keybind_conflict: pad watches W = " + pad.isKeyBound(KeyEvent.VK_W)
                            + ", E = " + pad.isKeyBound(KeyEvent.VK_E));
                }
                case 90 -> clickAt(game, panel.resetButtonCentre());
                case 91 -> game.getMouse().setLeftPressed(false);
                case 93 -> {
                    FrameCapture.request("keybind_reset");
                    FrameCapture.note("keybind_conflict: Reset to default gives " + keys(bar)
                            + " -> " + keys(bar).equals("Q W E R T"));
                }
                default -> normalPlay(game, zone, updatesInZone);
            }
        }

        // AC6: after the key binding changes, the panel closed, normal play still works:
        // I opens the inventory, C the character sheet, flask keys drink, P opens the tree.
        private void normalPlay(ExileGame game, ZoneScene zone, int update) {
            ExileGamePad pad = game.getGamePad();
            Player player = game.getPlayer();
            switch (update) {
                case 96 -> {
                    pad.press(KeyEvent.VK_O);
                    // Away from the windows that open next, so no tooltip covers them.
                    game.getMouse().placeAt(1000, 650);
                }
                case 97 -> pad.release(KeyEvent.VK_O);
                case 100 -> pad.press(KeyEvent.VK_I);
                case 101 -> pad.release(KeyEvent.VK_I);
                case 104 -> {
                    FrameCapture.request("ac6_inventory");
                    FrameCapture.note("ac6: key panel closed = " + !zone.getKeyBindingPanel().isOpen()
                            + ", inventory opened = " + zone.isInventoryOpen());
                }
                case 105 -> pad.press(KeyEvent.VK_I);
                case 106 -> pad.release(KeyEvent.VK_I);
                case 110 -> pad.press(KeyEvent.VK_C);
                case 111 -> pad.release(KeyEvent.VK_C);
                case 114 -> {
                    FrameCapture.request("ac6_character");
                    FrameCapture.note("ac6: inventory closed again = " + !zone.isInventoryOpen()
                            + ", character opened = " + zone.isCharacterOpen());
                }
                case 115 -> pad.press(KeyEvent.VK_C);
                case 116 -> pad.release(KeyEvent.VK_C);
                // H takes 20% of life, so the life flasks have something to give back.
                case 120 -> pad.press(KeyEvent.VK_H);
                case 121 -> pad.release(KeyEvent.VK_H);
                case 124 -> {
                    flaskCharges = new int[FLASK_KEYS.length];
                    for (int i = 0; i < FLASK_KEYS.length; i++) {
                        Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                        flaskCharges[i] = flask == null ? -1 : flask.getCharges();
                        pad.press(FLASK_KEYS[i]);
                    }
                    lifeBefore = player.getLife();
                }
                case 125 -> {
                    for (int key : FLASK_KEYS) {
                        pad.release(key);
                    }
                }
                case 127 -> {
                    FrameCapture.request("ac6_flasks");
                    for (int i = 0; i < FLASK_KEYS.length; i++) {
                        Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                        if (flask == null) {
                            FrameCapture.note("ac6: flask " + (i + 1) + ": no flask in that slot (starting kit), key pressed, nothing to drink");
                        } else {
                            boolean used = flask.getCharges() < flaskCharges[i] && player.isRecovering(flask);
                            FrameCapture.note("ac6: flask " + (i + 1) + " (" + flask.getBase().getDisplayName() + "): charges "
                                    + flaskCharges[i] + " -> " + flask.getCharges() + ", recovering " + player.isRecovering(flask)
                                    + " -> flask " + (i + 1) + " used = " + used);
                        }
                    }
                }
                case 160 -> FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ac6: life %.2f after H, %.2f half a second after the life flasks", lifeBefore, player.getLife()));
                case 162 -> pad.press(KeyEvent.VK_P);
                case 163 -> pad.release(KeyEvent.VK_P);
                case 168 -> {
                    FrameCapture.request("ac6_tree");
                    FrameCapture.note("ac6: tree opened = " + zone.isTreeOpen());
                }
                case 169 -> pad.press(KeyEvent.VK_P);
                case 170 -> pad.release(KeyEvent.VK_P);
                case 173 -> {
                    FrameCapture.request("ac6_hud");
                    FrameCapture.note("ac6: tree closed again = " + !zone.isTreeOpen() + ", game still running");
                }
                case 175 -> game.stop();
                default -> { }
            }
        }

        private static final int[] FLASK_KEYS = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5};
        private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
        private int[] flaskCharges;
        private double lifeBefore;

        private static String keys(SkillBar bar) {
            StringBuilder text = new StringBuilder();
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                text.append(slot == 0 ? "" : " ").append(bar.getKeyName(slot));
            }
            return text.toString();
        }
    }

    // Puts the mouse on a point and holds the left button (let it go on a later update).
    private static void clickAt(ExileGame game, java.awt.Point point) {
        game.getMouse().placeAt(point.x, point.y);
        game.getMouse().setLeftPressed(true);
    }

    // Puts the mouse on a monster's body: the first point above its feet where no other
    // monster stands in front of it.
    private static void pointAt(ExileGame game, ZoneScene zone, Monster monster) {
        zone.getCamera().centerOn(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
        int x = zone.getCamera().toScreenX(monster.getFeetX());
        int y = zone.getCamera().toScreenY(monster.getFeetY());
        int[][] offsets = {{0, -50}, {0, -90}, {0, -20}, {-20, -60}, {20, -60}, {-25, -100}, {25, -100}, {0, 5}};
        for (int[] offset : offsets) {
            if (zone.monsterAt(x + offset[0], y + offset[1]) == monster) {
                game.getMouse().placeAt(x + offset[0], y + offset[1]);
                return;
            }
        }
        game.getMouse().placeAt(x, y - 50);
    }

    // Everything a reviewer can't read from the picture: rarity, name, modifiers, life,
    // experience, speed, damage and defences.
    private static String describe(Monster monster, Player player) {
        double[] resist = monster.getResistances();
        double[] added = monster.getAddedElements();
        return String.format(java.util.Locale.ROOT,
                "rarity %s, name \"%s\", type %s, modifiers %s, maximum life %.2f (base %.2f, with modifiers %.2f), "
                        + "energy shield %.2f, experience %.1f (level %d monster) = %.1f per kill at player level %d, "
                        + "movement %.3f px/update, attack speed x%.2f, damage x%.3f (%.2f-%.2f), "
                        + "physical reduction %.0f%%, evasion %.0f (player hits %.0f%%), "
                        + "resistances fire/cold/lightning %.0f/%.0f/%.0f%%, added as fire/cold/lightning %.0f/%.0f/%.0f%%",
                monster.getRarity(), monster.getName(), monster.getTypeName(), monster.getModifierNames(),
                monster.getMaximumLife(), monster.getBaseLife(), monster.getLifeBeforeRarity(),
                monster.getMaximumEnergyShield(), monster.getExperience(), monster.getLevel(),
                Experience.forKill(monster.getExperience(), monster.getLevel(), player.getLevel()), player.getLevel(),
                monster.getSpeed(), monster.getAttackSpeed(), monster.getDamageMultiplier(),
                monster.getMinDamage() * monster.getDamageMultiplier(), monster.getMaxDamage() * monster.getDamageMultiplier(),
                monster.getPhysicalReduction(), monster.getEvasion(),
                100 * monster.chanceToBeHit(player.getStats().get(Stat.ACCURACY)),
                resist[0], resist[1], resist[2], added[0], added[1], added[2]);
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    // A zone's sprite sheets and map data are let go when its instance leaves the cache.
    // The game uses this scenario's cache, whose clock is moved by hand.
    // Warm-up: the game starts in the Strand as usual (so the HUD, tree and minimap pictures,
    // loaded once per game, are in memory for every heap reading); it is left for a black
    // screen and dropped by expiry. Then, out of every zone:
    // - before: counts and heap;
    // - expiry: enter the Strand, 60 updates, inside; leave, clock +10 min, the cache's own
    //   check (contains) drops it: after;
    // - overflow: six copies of the Strand under other ids built and left one minute apart;
    //   the sixth pushes out the first; the five others then expire;
    // - shared map: two ids on the same map, left five minutes apart; the first expires
    //   alone (counts unchanged), then the second (counts back to before);
    // - reload: enter the Strand again; at update 10, with the player in it, the clock jumps
    //   20 minutes and six more copies come and go (their overflow and expiry don't touch
    //   it); at update 30 the counts, the shot and reload ok;
    // - Hillock: his sword sheets, loading while his instance is dropped, go too;
    // - frame time: two more entries, the second after a drop with release off (AC7).
    private static class FreeZoneResources implements CaptureScenario {
        private static final long MINUTE = 60 * 1000;
        private static final int HEAP_READINGS = 5;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private int phase;
        private AreaDefinition strand;
        private int[] before;
        private int[] inside;
        private double heapBefore;
        private java.lang.ref.WeakReference<AreaInstance> firstInstance;
        private int exceptions;
        private Player player;
        // Hillock's sword loader test (phases 4 and 5).
        private static final String SWORD_IDLE = "poe/hillock/hillock_idle_sword";
        private java.awt.Color hillockLight;
        private Thread loader;
        private int hillockWait;
        private int mostSheetsAfterDrop;
        // Frame time of updates 1-60 of the Strand's entries (see timedEntryDone): entered
        // after a drop that let everything go (this build), or after one that let nothing go
        // (release off: the game before this feature).
        private double timedMillis;
        private int timedFrames;
        private boolean timedReleaseOff;
        private final java.util.List<Double> afterRelease = new java.util.ArrayList<>();
        private final java.util.List<Double> nothingReleased = new java.util.ArrayList<>();

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            try {
                step(game, updatesInZone);
            } catch (RuntimeException e) {
                exceptions++;
                ZoneResources.setReleasing(true);
                FrameCapture.note("phase " + phase + " threw " + e);
                game.stop();
            }
        }

        private void step(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            switch (phase) {
                case 0 -> {
                    if (zone == null) {
                        return;
                    }
                    player = game.getPlayer();
                    if (updatesInZone == 50) {
                        showNearestMonster(zone, "warm-up");
                    } else if (updatesInZone == 60) {
                        // The first instance (the one the older scenarios played in), to compare
                        // with free_zone_resources.png (the same zone built again after the drop).
                        strand = zone.getInstance().getArea();
                        FrameCapture.request("free_zone_resources_first");
                        FrameCapture.note("warm-up (the game's first instance of " + strand.getName()
                                + ", 60 updates into this part): shot free_zone_resources_first, FPS shown " + game.getFps()
                                + ", monsters left " + zone.getInstance().countLivingMonsters()
                                + ", loaded counts " + describe(ZoneResources.counts()));
                    } else if (updatesInZone == 62) {
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        FrameCapture.note("warm-up: left, clock +10 min, dropped = " + !cache.contains(strand)
                                + ", loaded counts " + describe(ZoneResources.counts()));
                        phase = 1;
                    }
                }
                case 1 -> {
                    before = ZoneResources.counts();
                    heapBefore = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                    FrameCapture.note("before (no zone built, player's sheets loaded = " + playerSheetsLoaded(game)
                            + "): loaded counts " + describe(before));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "before heap MB = %.1f (used heap after System.gc(), lowest of %d readings 100 ms apart)",
                            heapBefore, HEAP_READINGS));
                    game.travelTo(strand.getId());
                    phase = 2;
                }
                case 2 -> {
                    // Entered after the warm-up instance was dropped and let go: timed for AC7.
                    if (zone != null && updatesInZone >= 1 && updatesInZone <= 60) {
                        timedMillis += game.getLastFrameMillis();
                        timedFrames++;
                    }
                    if (zone != null && updatesInZone == 60) {
                        afterRelease.add(timedMillis / timedFrames);
                        FrameCapture.note(String.format(java.util.Locale.ROOT, "frame time, entry after a drop"
                                + " that let everything go (this build): average over updates 1-60 = %.2f ms",
                                timedMillis / timedFrames));
                        timedMillis = 0;
                        timedFrames = 0;
                        inside = ZoneResources.counts();
                        double heapInside = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                        firstInstance = new java.lang.ref.WeakReference<>(zone.getInstance());
                        FrameCapture.note("inside (" + strand.getName() + " built and drawn for 60 updates, "
                                + zone.getInstance().getMonsters().size() + " monsters): loaded counts "
                                + describe(inside));
                        FrameCapture.note(String.format(java.util.Locale.ROOT, "inside heap MB = %.1f", heapInside));
                        check("inside > before in sheets, terrain, objects, pathfinders and maps", true, allAbove(inside, before));
                        zone = null;
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        boolean dropped = !cache.contains(strand);
                        int[] after = ZoneResources.counts();
                        double heapAfter = ZoneResources.usedHeapMegabytes(HEAP_READINGS);
                        FrameCapture.note("expiry: left, clock +10 min, cache.contains (removeExpired): dropped = " + dropped);
                        FrameCapture.note("after: loaded counts " + describe(after));
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "after heap MB = %.1f (%+.1f%% from before; inside - before = %+.1f MB)",
                                heapAfter, 100 * (heapAfter - heapBefore) / heapBefore, heapInside - heapBefore));
                        check("after = before (every count)", java.util.Arrays.toString(before), java.util.Arrays.toString(after));
                        check("after heap within 5% of before", true, Math.abs(heapAfter - heapBefore) <= 0.05 * heapBefore);
                        check("inside heap > before heap", true, heapInside > heapBefore);
                        FrameCapture.note("player's sheets still loaded after the drop = " + playerSheetsLoaded(game));
                        overflow();
                        sharedMap();
                        game.travelTo(strand.getId());
                        phase = 3;
                    }
                }
                case 3 -> {
                    if (zone == null) {
                        return;
                    }
                    if (updatesInZone == 10) {
                        playerZoneUntouched(zone);
                    } else if (updatesInZone == 20) {
                        showNearestMonster(zone, "reload");
                    } else if (updatesInZone == 30) {
                        AreaInstance instance = zone.getInstance();
                        int[] counts = ZoneResources.counts();
                        boolean same = firstInstance.get() == instance;
                        boolean countsAsInside = java.util.Arrays.equals(counts, inside);
                        FrameCapture.request("free_zone_resources");
                        FrameCapture.note("reload (" + strand.getName() + " entered again, 30 updates, "
                                + instance.getMonsters().size() + " monsters): shot free_zone_resources, FPS shown "
                                + game.getFps() + ", monsters left " + instance.countLivingMonsters()
                                + ", loaded counts " + describe(counts));
                        FrameCapture.note("same instance = " + same + ", counts equal inside = " + countsAsInside
                                + ", exceptions = " + exceptions);
                        FrameCapture.note("reload ok = " + (exceptions == 0 && !same && countsAsInside));
                    } else if (updatesInZone == 32) {
                        startHillockChase(zone);
                        phase = 4;
                    }
                }
                case 4 -> {
                    // Waits for Hillock to notice the player and start loading his sword sheets,
                    // then drops the instance at once, with the loader most likely still running.
                    Thread running = findLoader();
                    boolean swordLoaded = ActorSprite.isLoaded(ActorSprite.sheetKey(SWORD_IDLE, hillockLight));
                    hillockWait++;
                    if (zone != null && (running != null || swordLoaded || hillockWait > 300)) {
                        loader = running;
                        FrameCapture.note("hillock: chasing after " + hillockWait + " updates, sword loader running = "
                                + (running != null) + ", loaded counts " + describe(ZoneResources.counts()));
                        game.leaveToBlankScreen();
                        now[0] += 10 * MINUTE;
                        boolean dropped = !cache.contains(strand);
                        FrameCapture.note("hillock: left, clock +10 min, dropped = " + dropped
                                + ", sword loader still running at the drop = " + (loader != null && loader.isAlive())
                                + ", loaded counts " + describe(ZoneResources.counts()));
                        hillockWait = 0;
                        phase = 5;
                    }
                }
                case 5 -> {
                    // Out of every zone: once the loader has ended, what it loaded after the
                    // drop must be gone too.
                    hillockWait++;
                    int[] seen = ZoneResources.counts();
                    mostSheetsAfterDrop = Math.max(mostSheetsAfterDrop, seen[0] + seen[1]);
                    if ((loader == null || !loader.isAlive()) || hillockWait > 600) {
                        int[] counts = ZoneResources.counts();
                        FrameCapture.note("hillock: while the loader ran after the drop, up to " + mostSheetsAfterDrop
                                + " sheets were loaded (its late sheets)");
                        FrameCapture.note("hillock: sword loader ended = " + (loader == null || !loader.isAlive())
                                + " (" + hillockWait + " updates after the drop), loaded counts " + describe(counts));
                        check("hillock: counts after the loader ended = before", java.util.Arrays.toString(before),
                                java.util.Arrays.toString(counts));
                        // The frame-time entries: this drop let everything go, so the first
                        // is again an entry after a release.
                        game.travelTo(strand.getId());
                        phase = 6;
                    }
                }
                case 6 -> {
                    if (zone == null) {
                        return;
                    }
                    if (updatesInZone >= 1 && updatesInZone <= 60) {
                        timedMillis += game.getLastFrameMillis();
                        timedFrames++;
                    }
                    if (updatesInZone == 60) {
                        timedEntryDone(game);
                    }
                }
                default -> {
                }
            }
        }

        // AC3, second run: six areas (copies of the Strand under other ids) left one minute
        // apart; entering the sixth pushes out the oldest.
        private void overflow() {
            java.util.List<AreaDefinition> copies = copies("overflow", 6);
            for (int i = 0; i < copies.size(); i++) {
                build(copies.get(i));
                if (i == copies.size() - 2) {
                    FrameCapture.note("overflow: five copies built and left, cache size " + cache.size()
                            + ": loaded counts " + describe(ZoneResources.counts()));
                }
            }
            boolean dropped = !cache.contains(copies.get(0));
            FrameCapture.note("overflow: sixth copy entered, cache size " + cache.size() + " (max "
                    + InstanceCache.MAX_INSTANCES + "), oldest copy dropped = " + dropped
                    + ", loaded counts " + describe(ZoneResources.counts())
                    + " (the five others share its map and sheets: kept)");
            now[0] += 10 * MINUTE;
            boolean rest = true;
            for (AreaDefinition copy : copies) {
                rest &= !cache.contains(copy);
            }
            int[] after = ZoneResources.counts();
            FrameCapture.note("overflow: clock +10 min, the five others dropped = " + rest
                    + ", loaded counts " + describe(after));
            check("overflow: after = before", java.util.Arrays.toString(before), java.util.Arrays.toString(after));
        }

        // AC4: two instances on the same map file; the first dropped alone keeps everything.
        private void sharedMap() {
            java.util.List<AreaDefinition> two = copies("shared", 2);
            build(two.get(0));
            now[0] += 5 * MINUTE;
            build(two.get(1));
            int[] both = ZoneResources.counts();
            FrameCapture.note("shared map: " + two.get(0).getId() + " and " + two.get(1).getId() + " (both map "
                    + strand.getMapName() + ") built and left 5 min apart: loaded counts " + describe(both));
            check("shared map: both built = inside", java.util.Arrays.toString(inside), java.util.Arrays.toString(both));
            now[0] += 5 * MINUTE;
            boolean firstDropped = !cache.contains(two.get(0));
            boolean secondKept = cache.contains(two.get(1));
            int[] one = ZoneResources.counts();
            FrameCapture.note("shared map: clock +5 min, first dropped = " + firstDropped + ", second kept = " + secondKept
                    + ", loaded counts " + describe(one));
            check("shared map: first dropped, counts unchanged from inside", java.util.Arrays.toString(inside),
                    java.util.Arrays.toString(one));
            now[0] += 5 * MINUTE;
            boolean secondDropped = !cache.contains(two.get(1));
            int[] none = ZoneResources.counts();
            FrameCapture.note("shared map: clock +5 min, second dropped = " + secondDropped
                    + ", loaded counts " + describe(none));
            check("shared map: second dropped, counts = before", java.util.Arrays.toString(before),
                    java.util.Arrays.toString(none));
        }

        // AC5: with the player in the Strand, the clock jumps far ahead and six copies come
        // and go (overflow, then expiry). The player's instance stays, with all it loaded.
        private void playerZoneUntouched(ZoneScene zone) {
            AreaInstance current = zone.getInstance();
            int[] counts = ZoneResources.counts();
            // Its sheets loaded so far (Hillock's sword set only loads during his fight).
            java.util.List<String> loaded = new java.util.ArrayList<>();
            for (String key : current.getSheetKeys()) {
                if (ActorSprite.isLoaded(key)) {
                    loaded.add(key);
                }
            }
            now[0] += 20 * MINUTE;
            java.util.List<AreaDefinition> copies = copies("while_inside", 6);
            for (AreaDefinition copy : copies) {
                build(copy);
            }
            now[0] += 10 * MINUTE;
            boolean copiesGone = true;
            for (AreaDefinition copy : copies) {
                copiesGone &= !cache.contains(copy);
            }
            boolean kept = cache.contains(strand) && cache.enter(strand) == current;
            boolean sheets = !loaded.isEmpty();
            for (String key : loaded) {
                sheets &= ActorSprite.isLoaded(key);
            }
            boolean sameCounts = java.util.Arrays.equals(counts, ZoneResources.counts());
            FrameCapture.note("while in " + strand.getName() + ": clock +30 min, six copies built, left and dropped = "
                    + copiesGone + "; current instance kept = " + kept + ", its " + loaded.size()
                    + " loaded sheets still loaded = " + sheets + ", counts unchanged = " + sameCounts
                    + ", player's sheets loaded = " + playerSheetsLoaded(zone.getPlayer()));
            FrameCapture.note("player zone untouched = " + (copiesGone && kept && sheets && sameCounts));
        }

        // Monsters stand at least 900 px from the spawn: the nearest normal one of the
        // instance is moved 250 px right of the player (idle), so the shot shows its sprite
        // (in the reloaded instance: loaded again after the drop).
        private void showNearestMonster(ZoneScene zone, String when) {
            Player player = zone.getPlayer();
            Monster nearest = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isUnique() && (nearest == null
                        || Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY())
                        < Math.hypot(nearest.getFeetX() - player.getFeetX(), nearest.getFeetY() - player.getFeetY()))) {
                    nearest = monster;
                }
            }
            if (nearest != null) {
                nearest.noticeRange = 0;
                nearest.placeAt(player.getFeetX() + 250, player.getFeetY());
                nearest.face(Engine.Facing.LEFT);
                FrameCapture.note(when + ": one of the instance's own monsters (" + nearest.getName()
                        + ") moved 250 px right of the player for the shot");
            }
        }

        // The player is put 300 px from Hillock (he notices within 600), so his chase starts
        // and with it the background loader of his sword sheets.
        private void startHillockChase(ZoneScene zone) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock hillock) {
                    hillockLight = hillock.getLight();
                    zone.getPlayer().placeAt(hillock.getFeetX() - 300, hillock.getFeetY());
                    FrameCapture.note("hillock: player put 300 px left of Hillock (sword sheets loaded = "
                            + ActorSprite.isLoaded(ActorSprite.sheetKey(SWORD_IDLE, hillockLight)) + ")");
                    return;
                }
            }
            FrameCapture.note("hillock: no Hillock in the instance  <-- WRONG");
        }

        // Hillock's sword loader thread, if it is running.
        private static Thread findLoader() {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.getName().equals(Hillock.LOADER_NAME) && thread.isAlive()) {
                    return thread;
                }
            }
            return null;
        }

        // AC7's frame-time clause, measured in this run. The feature adds no work to a frame
        // (it only runs when the cache drops an instance); what it changes is that entering a
        // dropped zone again loads and paints everything anew, where before the old pictures
        // were still in memory. So the Strand's entries are timed like zone_start (updates
        // 1-60): phase 2's and phase 6's first, each made after a drop that let everything
        // go (this build); then, with release off, the instance is dropped letting nothing go
        // (the game before this feature) and the Strand entered and timed again. This build
        // may not be more than 1 ms slower. Release is back on for the last drop, which lets
        // everything go: counts back to before.
        private void timedEntryDone(ExileGame game) {
            double average = timedMillis / timedFrames;
            timedMillis = 0;
            timedFrames = 0;
            (timedReleaseOff ? nothingReleased : afterRelease).add(average);
            ZoneResources.setReleasing(timedReleaseOff);
            game.leaveToBlankScreen();
            now[0] += 10 * MINUTE;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "frame time, entry after a drop that let %s: average over updates 1-60 = %.2f ms;"
                            + " then left, clock +10 min, dropped = %b (release %s), loaded counts %s",
                    timedReleaseOff ? "nothing go (release off, as before this feature)" : "everything go (this build)",
                    average, !cache.contains(strand), timedReleaseOff ? "on again" : "off",
                    describe(ZoneResources.counts())));
            if (!timedReleaseOff) {
                timedReleaseOff = true;
                game.travelTo(strand.getId());
                return;
            }
            double beforeMillis = mean(nothingReleased);
            double afterMillis = mean(afterRelease);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "zone_start frame time, measured in this run: before (entry after a drop that let nothing go,"
                            + " as before this feature) = %.2f ms %s, after (entries after a drop that let everything"
                            + " go, this build) = %.2f ms %s, difference %+.2f ms, limit +1 ms -> %s;"
                            + " zone_start part of this run: %.2f ms",
                    beforeMillis, list(nothingReleased), afterMillis, list(afterRelease), afterMillis - beforeMillis,
                    afterMillis - beforeMillis <= 1 ? "ok" : "WRONG", ZoneStart.lastAverageMillis));
            check("after the frame-time entries, counts = before", java.util.Arrays.toString(before),
                    java.util.Arrays.toString(ZoneResources.counts()));
            phase = 7;
            game.stop();
        }

        private static double mean(java.util.List<Double> values) {
            double sum = 0;
            for (double value : values) {
                sum += value;
            }
            return sum / values.size();
        }

        private static String list(java.util.List<Double> values) {
            java.util.List<String> shown = new java.util.ArrayList<>();
            for (double value : values) {
                shown.add(String.format(java.util.Locale.ROOT, "%.2f", value));
            }
            return shown.toString();
        }

        // The counts line, with the player's loaded sheets apart from the zone's.
        private String describe(int[] counts) {
            return ZoneResources.describe(counts, ZoneResources.loadedSheetsOf(player));
        }

        // Builds an instance as entering a zone does (ZoneScene.load: map, ground, objects,
        // path grid), then leaves it, a minute later on the clock.
        private void build(AreaDefinition area) {
            AreaInstance instance = cache.enter(area);
            ZoneMap map = instance.getMap();
            Terrain terrain = Terrain.load(map);
            PathFinder.load(map, new Ground(terrain, ZoneObjects.load(map)));
            cache.leave(instance);
            now[0] += MINUTE;
        }

        private java.util.List<AreaDefinition> copies(String name, int count) {
            java.util.List<AreaDefinition> copies = new java.util.ArrayList<>();
            for (int i = 1; i <= count; i++) {
                copies.add(new AreaDefinition(strand.getId() + "_" + name + i, strand.getName() + " (" + name + " " + i + ")",
                        strand.getLevel(), false, false, java.util.List.of(), strand.getMapName()));
            }
            return copies;
        }

        private static boolean allAbove(int[] a, int[] b) {
            // Sheets (plain + tinted) and each of the four map caches.
            boolean above = a[0] + a[1] > b[0] + b[1];
            for (int i = 2; i < a.length; i++) {
                above &= a[i] > b[i];
            }
            return above;
        }

        private static boolean playerSheetsLoaded(ExileGame game) {
            return playerSheetsLoaded(game.getPlayer());
        }

        private static boolean playerSheetsLoaded(Player player) {
            boolean loaded = true;
            for (String key : player.getSheetKeys()) {
                loaded &= ActorSprite.isLoaded(key);
            }
            return loaded;
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }

    // player_base_values, then the older scenarios where the player fights or its numbers
    // show, in the same run, so the notes show they still work (AC7).
    private static CaptureScenario playerBaseValuesThenOlder() {
        return new Sequence(java.util.List.of("player_base_values", "safe_changes", "zone_start", "monster_packs",
                "cooldown_in_game", "keybind_rebind"),
                java.util.List.of(PlayerBaseValues::new, SafeChanges::new, ZoneStart::new, MonsterPacks::new,
                        CooldownInGame::new, KeyBindRebind::new));
    }

    // Every class's starting numbers as the code builds them, next to the Characters table
    // (T:characters rows 0-6, typed here from lookup.py so the check does not read the same
    // file the code reads); the Marauder's bare hands and Driftwood Club; then the character
    // panel of the game's new Marauder.
    private static class PlayerBaseValues implements CaptureScenario {
        // Name, life, mana, Str, Dex, Int, min, max damage, attack time (ms), reach.
        private static final Object[][] TABLE = {
                {"Marauder", 38, 34, 32, 14, 14, 2, 8, 833, 8},
                {"Witch", 38, 34, 14, 14, 32, 2, 5, 833, 8},
                {"Scion", 38, 34, 20, 20, 20, 2, 6, 833, 8},
                {"Ranger", 38, 34, 14, 32, 14, 2, 5, 833, 8},
                {"Duelist", 38, 34, 23, 23, 14, 2, 6, 833, 8},
                {"Shadow", 38, 34, 14, 23, 23, 2, 5, 833, 8},
                {"Templar", 38, 34, 23, 14, 23, 2, 6, 833, 8}};
        private boolean allPassed = true;
        private int exceptions;

        private void step(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            ExileGamePad pad = game.getGamePad();
            switch (updatesInZone) {
                case 30 -> {
                    noteClasses();
                    noteMarauder();
                    FrameCapture.note("mana regeneration: " + game.getPlayer().getStats().get(Stat.MANA_REGENERATION_PERCENT)
                            + " % of maximum mana per second (kept: the wiki's 1.8 is not in the dumped tables,"
                            + " the base lives in the character's .ot file, which could not be read)");
                    game.getMouse().placeAt(1000, 650);
                }
                case 31 -> pad.press(KeyEvent.VK_C);
                case 32 -> pad.release(KeyEvent.VK_C);
                case 36 -> {
                    FrameCapture.request("player_base_values");
                    Player player = game.getPlayer();
                    Stats stats = player.getStats();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: character panel open = %b; %s level %d shows Strength %d, Dexterity %d,"
                                    + " Intelligence %d, life %.0f / %d, mana %.0f / %d",
                            zone.isCharacterOpen(), player.getCharacterClass().getDisplayName(), player.getLevel(),
                            stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE),
                            Math.ceil(player.getLife()), player.getMaximumLife(), Math.ceil(player.getMana()),
                            player.getMaximumMana()));
                    // The panel shows the level 1 totals, as the real game does (Marauder: 66 life,
                    // 47 mana); the class base inside them is the table's level 0 row.
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: maximum life %d = class base %.0f (table 38) + level 1 %.0f + Strength %d / 2"
                                    + " (the per-level and attribute parts are B02's, unchanged)",
                            player.getMaximumLife(), stats.flatFrom(Stat.MAXIMUM_LIFE, "base"),
                            stats.flatFrom(Stat.MAXIMUM_LIFE, "level"), stats.getInt(Stat.STRENGTH)));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "player_base_values: maximum mana %d = class base %.0f (table 34) + level 1 %.0f + Intelligence %d / 2"
                                    + " (the per-level and attribute parts are B02's, unchanged)",
                            player.getMaximumMana(), stats.flatFrom(Stat.MAXIMUM_MANA, "base"),
                            stats.flatFrom(Stat.MAXIMUM_MANA, "level"), stats.getInt(Stat.INTELLIGENCE)));
                }
                case 37 -> pad.press(KeyEvent.VK_C);
                case 38 -> pad.release(KeyEvent.VK_C);
                case 40 -> {
                    FrameCapture.note("player_base_values: character panel closed again = " + !zone.isCharacterOpen());
                    FrameCapture.note("player_base_values: exceptions = " + exceptions + " (caught around the"
                            + " scenario code run inside each update; one thrown anywhere else in the game's update"
                            + " would have ended the run before this update)");
                    FrameCapture.note("player_base_values: all checks passed = " + (allPassed && exceptions == 0));
                    game.stop();
                }
                default -> { }
            }
        }

        // The scenario's own code, with any exception counted and logged instead of ending the run.
        @Override
        public void update(ExileGame game, int updatesInZone) {
            try {
                step(game, updatesInZone);
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note("player_base_values: update " + updatesInZone + " threw " + e + "  <-- WRONG");
                if (updatesInZone >= 40) {
                    game.stop();
                }
            }
        }

        // AC1 and AC4: one line per class, the code's numbers next to the table's.
        private void noteClasses() {
            for (Object[] row : TABLE) {
                CharacterClass characterClass = classNamed((String) row[0]);
                Player player = new Player(characterClass, 0, 0);
                Stats stats = player.getStats();
                Object[] code = {characterClass.getDisplayName(),
                        (int) stats.flatFrom(Stat.MAXIMUM_LIFE, "base"), (int) stats.flatFrom(Stat.MAXIMUM_MANA, "base"),
                        stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE),
                        player.getAttackMinDamage(), player.getAttackMaxDamage(), player.getAttackTimeMillis(),
                        characterClass.getReach()};
                boolean equal = java.util.Arrays.equals(code, row);
                allPassed &= equal;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "class %-8s code: life %s mana %s str %s dex %s int %s unarmed %s-%s attack %s ms reach %s"
                                + " | table: life %s mana %s str %s dex %s int %s damage %s-%s speed %s ms reach %s"
                                + " | equal = %b%s",
                        code[0], code[1], code[2], code[3], code[4], code[5], code[6], code[7], code[8], code[9],
                        row[1], row[2], row[3], row[4], row[5], row[6], row[7], row[8], row[9],
                        equal, equal ? "" : "  <-- WRONG"));
            }
        }

        // AC2, AC3 and the 1 000 rolls: a Marauder with bare hands, then with a Driftwood Club.
        private void noteMarauder() {
            Player marauder = new Player(CharacterClass.MARAUDER, 0, 0);
            boolean unarmed = marauder.getAttackMinDamage() == 2 && marauder.getAttackMaxDamage() == 8
                    && marauder.getAttackTimeMillis() == 833;
            allPassed &= unarmed;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder unarmed: damage %d-%d, attack time %d ms (%.2f attacks per second); expected 2-8, 833 ms -> %b",
                    marauder.getAttackMinDamage(), marauder.getAttackMaxDamage(), marauder.getAttackTimeMillis(),
                    marauder.getAttacksPerSecond(), unarmed));
            SkillStats strike = new ActiveSkill(ItemGenerator.gem(GemType.HEAVY_STRIKE)).computeStats(marauder);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder unarmed Heavy Strike (ActiveSkill, so the skill path reads the same row): %.2f-%.2f physical,"
                            + " %.3f uses per second (gem effectiveness and attack speed change, Strength's melee bonus)",
                    strike.minPhysical, strike.maxPhysical, strike.usesPerSecond));

            java.util.Random random = new java.util.Random(8);
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double lowestHit = Double.MAX_VALUE;
            double highestHit = 0;
            for (int i = 0; i < 1000; i++) {
                double roll = marauder.rollBaseAttackDamage(random);
                lowest = Math.min(lowest, roll);
                highest = Math.max(highest, roll);
                double hit = roll * marauder.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
                lowestHit = Math.min(lowestHit, hit);
                highestHit = Math.max(highestHit, hit);
            }
            boolean inRange = lowest >= 2 && highest <= 8;
            allPassed &= inRange;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder 1000 unarmed rolls: lowest %.3f, highest %.3f (>= 2 and <= 8 -> %b); with Strength 32's"
                            + " 6%% increased melee physical damage the hits run %.3f to %.3f",
                    lowest, highest, inRange, lowestHit, highestHit));

            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            marauder.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
            ItemBase base = club.getBase();
            boolean armed = marauder.getAttackMinDamage() == 6 && marauder.getAttackMaxDamage() == 8
                    && marauder.getAttackTimeMillis() == 690 && base.getCriticalChance() == 5 && base.getReach() == 11;
            allPassed &= armed;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "Marauder with a Driftwood Club: damage %d-%d, attack time %d ms (%.3f attacks per second),"
                            + " critical %.2f %%, reach %d; expected 6-8, 690 ms, 5 %%, 11 (WeaponTypes row 173) -> %b",
                    marauder.getAttackMinDamage(), marauder.getAttackMaxDamage(), marauder.getAttackTimeMillis(),
                    marauder.getAttacksPerSecond(), base.getCriticalChance(), base.getReach(), armed));
        }

        private static CharacterClass classNamed(String name) {
            for (CharacterClass characterClass : CharacterClass.values()) {
                if (characterClass.getDisplayName().equals(name)) {
                    return characterClass;
                }
            }
            throw new IllegalArgumentException("No class " + name);
        }
    }

    // The older scenarios first (safe_changes, zone_start, monster_packs, cooldown_in_game:
    // their notes show they still run, and zone_start logs its frame time), then
    // free_zone_resources, all in one run on free_zone_resources' fake-clock cache (its clock
    // only moves in its own part, so the older ones play as with the normal cache).
    private static CaptureScenario olderThenFreeZoneResources() {
        FreeZoneResources free = new FreeZoneResources();
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game",
                "free_zone_resources"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new, () -> free),
                free.makeInstanceCache());
    }

    // safe_changes, then the older scenarios that use the changed lists, in the same run, so
    // the notes show they still work: zone_start, monster_packs, cooldown_in_game.
    private static CaptureScenario safeChangesThenOlder() {
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new));
    }

    // monster_values, then the older scenarios whose numbers it changes, in the same run, so
    // the notes show they still pass with the table values: target_normal / magic / rare,
    // then safe_changes with its own followers (zone_start, monster_packs, cooldown_in_game).
    private static CaptureScenario monsterValuesThenOlder() {
        return new Sequence(java.util.List.of("monster_values", "target_normal", "target_magic", "target_rare",
                "safe_changes", "zone_start", "monster_packs", "cooldown_in_game"),
                java.util.List.of(MonsterValues::new, () -> new TargetMonster(Rarity.NORMAL),
                        () -> new TargetMonster(Rarity.MAGIC), () -> new TargetMonster(Rarity.RARE),
                        SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new));
    }

    // The older scenarios whose screens the bars could change first, so their notes (checks,
    // exceptions) and shots (boss bar, name plate, HUD, ground labels) come with life_bars':
    // safe_changes, zone_start (its frame time, to compare with life_bars'), monster_packs
    // and target_normal; then life_bars, all in one run.
    private static CaptureScenario zoneStartThenLifeBars() {
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "target_normal", "life_bars"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new,
                        () -> new TargetMonster(Rarity.NORMAL), LifeBars::new));
    }

    // Small life bars over the monsters' heads. Three normal Drowned 150 px apart, right of
    // the player, that stand still: the left one untouched, the middle one at half life, the
    // right one untouched under the mouse. Then the middle one is killed, the right one put
    // at 1 life, and Hillock, hurt, is put in and out of his boss bar's range.
    private static class LifeBars implements CaptureScenario {
        private static final double[] COLUMNS = {150, 300, 450};
        private static final double ROW = 40;
        private static final double CLEAR_AROUND = 1300;
        private static final int SET_UP = 30;
        // Frame times measured while the three bars' monsters are on screen.
        private static final int MEASURE_FROM = SET_UP + 1;
        private static final int MEASURE_UPDATES = 60;
        private static final int SHOT = MEASURE_FROM + MEASURE_UPDATES;
        private static final int KILL = SHOT + 2;
        private static final int SHOT_DEAD = KILL + 10;
        private static final int ONE_LIFE = SHOT_DEAD + 2;
        private static final int HILLOCK = ONE_LIFE + 2;
        private static final double HILLOCK_IN_RANGE = 500;
        private static final double HILLOCK_OUT_OF_RANGE = 1600;
        private static final String[] NAMES = {"left (untouched)", "middle (half life)", "right (hovered)"};
        private final StandingMonster[] monsters = new StandingMonster[3];
        private double frameMillis;
        private int frames;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone >= MEASURE_FROM && updatesInZone < MEASURE_FROM + MEASURE_UPDATES) {
                frameMillis += game.getLastFrameMillis();
                frames++;
            }
            if (updatesInZone == SET_UP) {
                setUp(zone, player);
                pointAt(game, zone, monsters[2]);
            } else if (updatesInZone == SHOT) {
                FrameCapture.request("life_bars");
                java.awt.Rectangle size = zone.getHud().miniLifeBarBox(monsters[0]);
                FrameCapture.note("life_bars: bar frame " + size.width + "x" + size.height + " px on screen (MiniHealthBarBackground"
                        + " 108x13 at 62.5%), fill inside " + zone.getHud().miniLifeBarFill(monsters[0]) + " px wide at full life");
                FrameCapture.note("life_bars: mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + ", hovered monster = right one: " + (zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == monsters[2]));
                for (int i = 0; i < monsters.length; i++) {
                    FrameCapture.note("life_bars: " + NAMES[i] + ": " + describeBar(zone, monsters[i]));
                }
                double average = frameMillis / Math.max(1, frames);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "life_bars: average frame time over %d updates with the bars = %.2f ms (zone_start in this run: %.2f ms,"
                                + " difference %+.2f ms)", frames, average, ZoneStart.lastAverageMillis,
                        average - ZoneStart.lastAverageMillis));
            } else if (updatesInZone == KILL) {
                monsters[1].takeDamage(1e9);
                FrameCapture.note("life_bars: middle one killed, dead = " + monsters[1].isDead());
            } else if (updatesInZone == SHOT_DEAD) {
                FrameCapture.request("life_bars_dead");
                for (int i = 0; i < monsters.length; i++) {
                    FrameCapture.note("life_bars_dead: " + NAMES[i] + ": " + describeBar(zone, monsters[i]));
                }
            } else if (updatesInZone == ONE_LIFE) {
                setLife(monsters[2], 1);
                FrameCapture.note("one life: right one: " + describeBar(zone, monsters[2]));
            } else if (updatesInZone == HILLOCK) {
                checkHillock(zone, player);
                game.stop();
            }
        }

        // The zone's own monsters near the player are set aside, so only the three show.
        private void setUp(ZoneScene zone, Player player) {
            AreaInstance instance = zone.getInstance();
            double px = player.getFeetX();
            double py = player.getFeetY();
            java.util.List<Monster> setAside = new java.util.ArrayList<>();
            for (Monster monster : instance.getMonsters()) {
                if (!monster.isUnique() && Math.hypot(monster.getFeetX() - px, monster.getFeetY() - py) < CLEAR_AROUND) {
                    setAside.add(monster);
                }
            }
            for (Monster monster : setAside) {
                instance.removeMonsterNow(monster);
            }
            for (int i = 0; i < monsters.length; i++) {
                monsters[i] = new StandingMonster(px + COLUMNS[i], py + ROW, 200 + i);
                zone.prepare(monsters[i]);
                monsters[i].face(Engine.Facing.LEFT);
                instance.addMonsterNow(monsters[i]);
            }
            setLife(monsters[1], monsters[1].getMaximumLife() / 2);
            FrameCapture.note("life_bars set-up: player at " + Math.round(px) + "," + Math.round(py) + ", " + setAside.size()
                    + " of the zone's monsters set aside, three normal Drowned at +150/+300/+450 px right, +40 px down"
                    + " (they stand still); middle one put at half life");
        }

        // Life, whether the bar shows, its fill width and where it sits on screen.
        private String describeBar(ZoneScene zone, Monster monster) {
            boolean shown = zone.showsLifeBar(monster);
            int fill = shown ? zone.getHud().miniLifeBarFill(monster) : 0;
            java.awt.Rectangle box = zone.getHud().miniLifeBarBox(monster);
            int left = zone.getCamera().toScreenX(box.x);
            int top = zone.getCamera().toScreenY(box.y);
            int feetX = zone.getCamera().toScreenX(monster.getFeetX());
            int feetY = zone.getCamera().toScreenY(monster.getFeetY());
            String place = shown ? String.format(", bar on screen x %d-%d (middle %.1f, feet at x %d), y %d-%d,"
                            + " top of its tallest standing frame at y %d (gap %d px), feet at y %d",
                    left, left + box.width - 1, left + (box.width - 1) / 2.0, feetX, top, top + box.height - 1,
                    feetY - monster.getHeadHeight(), feetY - monster.getHeadHeight() - (top + box.height), feetY) : "";
            return String.format(java.util.Locale.ROOT, "life %.2f / %.0f, dead = %b, bar shown = %b, fill width = %d px%s",
                    monster.getLife(), monster.getMaximumLife(), monster.isDead(), shown, fill, place);
        }

        // Hillock hurt: no small bar while his boss bar shows (in range), one out of range.
        private void checkHillock(ZoneScene zone, Player player) {
            Monster hillock = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock) {
                    hillock = monster;
                }
            }
            if (hillock == null) {
                FrameCapture.note("hillock: not in the instance  <-- WRONG");
                return;
            }
            double homeX = hillock.getFeetX();
            double homeY = hillock.getFeetY();
            setLife(hillock, hillock.getMaximumLife() * 0.8);
            hillock.placeAt(player.getFeetX() + HILLOCK_IN_RANGE, player.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT, "hillock: life %.0f / %.0f, %.0f px from the player"
                            + " (boss bar range 1400): boss bar shows, hillock mini bar = %b",
                    hillock.getLife(), hillock.getMaximumLife(), HILLOCK_IN_RANGE, zone.showsLifeBar(hillock)));
            hillock.placeAt(player.getFeetX() + HILLOCK_OUT_OF_RANGE, player.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT, "hillock: life %.0f / %.0f, %.0f px from the player:"
                            + " no boss bar, hillock mini bar = %b",
                    hillock.getLife(), hillock.getMaximumLife(), HILLOCK_OUT_OF_RANGE, zone.showsLifeBar(hillock)));
            hillock.placeAt(homeX, homeY);
        }

        // Takes life away down to a value, without the flinch a big hit plays.
        private static void setLife(Monster monster, double life) {
            double lose = monster.getLife() - life;
            double kept = 1 - monster.getPhysicalReduction() / 100;
            monster.takeDamage(lose / kept);
            monster.setState(Creature.State.IDLE);
        }
    }

    // A Drowned that only stands (it doesn't notice, walk to or hit the player), for shots.
    private static class StandingMonster extends Monster {
        StandingMonster(double x, double y, long seed) {
            super(x, y, seed);
        }

        @Override
        public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
            if (!isDead()) {
                stop();
            }
        }
    }

    // Plays several scenarios one after the other in one run. Each sees its own update
    // count from 0; its game.stop() starts the next one (ExileGame.stop asks takeStop).
    private static class Sequence implements CaptureScenario {
        private final java.util.List<String> names;
        private final java.util.List<Supplier<CaptureScenario>> parts;
        private int index;
        private CaptureScenario current;
        private int start;
        private boolean inPart;
        // The instance cache one of the parts needs the game to use from the start, or null.
        private final InstanceCache cache;

        Sequence(java.util.List<String> names, java.util.List<Supplier<CaptureScenario>> parts) {
            this(names, parts, null);
        }

        Sequence(java.util.List<String> names, java.util.List<Supplier<CaptureScenario>> parts, InstanceCache cache) {
            this.names = names;
            this.parts = parts;
            this.cache = cache;
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (current == null) {
                current = parts.get(index).get();
                start = Math.max(0, updatesInZone);
                ZoneScene zone = game.getCurrentZone();
                if (index == 0) {
                    FrameCapture.note("=== " + names.get(0) + " (first of " + names + " in one run) ===");
                }
                if (index > 0 && zone != null) {
                    // Each part starts where a run of its own would: at the area's spawn.
                    ZoneMap map = zone.getInstance().getMap();
                    game.getPlayer().placeAt(map.getSpawnX(), map.getSpawnY());
                    FrameCapture.note("=== " + names.get(index) + " (same run, after " + names.get(index - 1)
                            + "; player back at the spawn) ===");
                }
            }
            if (updatesInZone < 0) {
                // A part travelled (the loading screen): the game counts from 0 again.
                start = 0;
            }
            inPart = true;
            try {
                current.update(game, updatesInZone < 0 ? -1 : updatesInZone - start);
            } finally {
                inPart = false;
            }
        }

        @Override
        public boolean takeStop() {
            // Only a part's own stop goes on; the safety stop or Escape still end the run.
            if (!inPart || index == parts.size() - 1) {
                return false;
            }
            index++;
            current = null;
            return true;
        }
    }

    // A monster nobody sees (not drawn, counted as dead, so it is never hit, hovered or
    // counted) whose think() runs the scenario's code. ZoneScene calls think() inside its
    // update, in the middle of its loop over the monsters: where a summon or a death would
    // change the lists in normal play.
    private static class ScriptMonster extends Monster {
        private final Runnable script;

        ScriptMonster(double x, double y, Runnable script) {
            super(x, y, 0);
            this.script = script;
        }

        @Override
        public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
            script.run();
        }

        @Override
        public void update() {
        }

        @Override
        public void draw(Engine.Canvas canvas) {
        }

        @Override
        public boolean isDead() {
            return true;
        }
    }

    // The zone's projectiles. Read from the private field, so ZoneScene keeps no method
    // that only capture runs would use.
    private static SkillEffects effectsOf(ZoneScene zone) {
        try {
            java.lang.reflect.Field field = ZoneScene.class.getDeclaredField("effects");
            field.setAccessible(true);
            return (SkillEffects) field.get(zone);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ZoneScene.effects not found", e);
        }
    }

    // Monsters, projectiles and ground items changed while the zone's update walks them.
    // Update 0: a unit script of Engine.ChangeList (each check with its expected value),
    // then the player is moved to open sand with 20 normal monsters in a grid around, one
    // more below for the "end of the update" check, 20 items on the ground and a
    // ScriptMonster whose code runs inside every update (set-up: immediate adds). Every
    // test monster drops an item when killed (dropChance 1).
    // A killing projectile hits the inner monster: in that update the hit callback drops
    // its item, and the ground item count is logged inside the update and after it; that
    // monster and its item are then cleared.
    // Then 20 steps, each inside one update (from the ScriptMonster): the grid monster
    // whose killing projectile arrives that update dies through the game's hit callback
    // (ZoneScene.damage, which drops its item); the step fires the projectile that kills
    // the next one, drops an item and removes a set-up item, while looping over those lists.
    // At update 600 the counts are logged and the zone is shot; then the zone is put back
    // as it was, for the scenarios played after it.
    private static class SafeChanges implements CaptureScenario {
        private static final int RING = 20;
        // Grid offsets from the player (world pixels = screen pixels at this camera).
        private static final double[] GRID_COLUMNS = {-775, -465, -155, 155, 465, 775};
        private static final double[] GRID_ROWS = {-360, -140, 80, 300};
        private static final double HALF_ROW = 110;
        // A kill drops its item at the monster's feet; the step's own item goes this far
        // below it, the set-up items (removed later) that far.
        private static final double DROPPED_BELOW = 60;
        private static final double ITEM_BELOW = 120;
        private static final double INNER_Y = 120;
        // More than the boss bar's range (ZoneScene.BOSS_BAR_RANGE, 1400).
        private static final double BOSS_AWAY = 1600;
        private static final double CLEAR_AROUND = 1300;
        private static final int FIRST_STEP = 60;
        private static final int STEP_EVERY = 20;
        private static final int SHOT_AT = 600;
        private static final double KILL = 1e9;
        // A killing projectile starts this far left of its victim: at 13 px per update
        // (SkillEffects.PROJECTILE_SPEED) it is within the 34 px hit distance
        // (PROJECTILE_HIT) at its 20th move, so it hits STEP_EVERY updates after it is fired.
        private static final double KILL_LEAD = 13 * STEP_EVERY + 30;
        private final java.util.List<Monster> ring = new java.util.ArrayList<>();
        private ScriptMonster script;
        // The last update the scenario saw (its code runs after each game update), so the
        // ScriptMonster knows which update it is running in.
        private int lastUpdate;
        private int projectilesFired;
        // How the zone was before the test, to put it back for the scenarios after it.
        private final java.util.List<Monster> setAside = new java.util.ArrayList<>();
        private final java.util.Map<Monster, Double> noticeRanges = new java.util.HashMap<>();
        private final java.util.List<GroundItem> itemsBeforeTest = new java.util.ArrayList<>();
        private double playerStartX;
        private double playerStartY;
        private final java.util.List<GroundItem> toRemove = new java.util.ArrayList<>();
        // Seeded: the step items' names are the same each run (chosen so no two long ones
        // sit side by side in a row).
        private final ItemGenerator items = new ItemGenerator(new java.util.Random(3));
        private boolean allPassed = true;
        private Monster inner;
        private int innerItemsDuring = -1;
        private int innerHitAt = -1;
        private boolean innerLogged;
        private int steps;
        private int exceptions;
        private int monstersBefore;
        private int livingBefore;
        private int projectilesBefore;
        private int itemsBefore;
        private int projectilesAfterLastStep = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            AreaInstance instance = zone.getInstance();
            lastUpdate = updatesInZone;
            if (updatesInZone == 0) {
                unitScript(instance);
                setUp(zone, game.getPlayer());
                return;
            }
            if (!innerLogged) {
                if (innerHitAt >= 0) {
                    int after = instance.getGroundItems().size();
                    FrameCapture.note("ground item dropped from the hit callback at update " + innerHitAt
                            + ": size during update = " + innerItemsDuring + ", size after update = " + after);
                    check("ground items after the update = during + 1", innerItemsDuring + 1, after);
                    innerLogged = true;
                } else if (updatesInZone > FIRST_STEP - STEP_EVERY - 2) {
                    FrameCapture.note("the killing projectile never hit the inner monster");
                    allPassed = false;
                    innerLogged = true;
                }
            }
            if (updatesInZone == FIRST_STEP - STEP_EVERY - 1) {
                // The inner check is done: its corpse and its drop are cleared (between two
                // updates, so immediately), to keep the grid's labels apart.
                instance.removeMonsterNow(inner);
                for (GroundItem item : java.util.List.copyOf(instance.getGroundItems())) {
                    if (!toRemove.contains(item)) {
                        instance.removeGroundItemNow(item);
                    }
                }
                monstersBefore = instance.getMonsters().size();
                livingBefore = instance.countLivingMonsters();
                projectilesBefore = effectsOf(zone).countProjectiles();
                itemsBefore = instance.getGroundItems().size();
                FrameCapture.note(String.format("before monsters=%d (living %d) projectiles=%d items=%d",
                        monstersBefore, livingBefore, projectilesBefore, itemsBefore));
            }
            if (steps == RING && projectilesAfterLastStep < 0) {
                projectilesAfterLastStep = effectsOf(zone).countProjectiles();
                FrameCapture.note("after the last step's update: projectiles in flight = " + projectilesAfterLastStep
                        + " (the last one fired at least; older ones have hit or ended)");
            }
            if (updatesInZone == SHOT_AT) {
                FrameCapture.request("safe_changes");
                logAfter(instance, zone);
            } else if (updatesInZone == SHOT_AT + 2) {
                putBack(instance, game.getPlayer());
                game.stop();
            }
        }

        // Runs inside every zone update, from the ScriptMonster's think(), that is inside
        // ZoneScene's loop over the monsters. Each change is asked through the deferred calls.
        private void insideUpdate(ZoneScene zone, Player player) {
            int update = lastUpdate + 1;
            AreaInstance instance = zone.getInstance();
            try {
                if (innerHitAt < 0 && inner.isDead()) {
                    // Killed earlier in this update by the projectile loop's hit callback.
                    innerHitAt = update;
                    innerItemsDuring = instance.getGroundItems().size();
                }
                if (update == FIRST_STEP - STEP_EVERY) {
                    fireAt(zone, ring.get(0));
                }
                int step = (update - FIRST_STEP) / STEP_EVERY;
                if (update >= FIRST_STEP && (update - FIRST_STEP) % STEP_EVERY == 0 && step < RING) {
                    step(zone, player, step);
                }
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note("update " + update + " threw " + e);
            }
        }

        // One step of the stress test. Its grid monster was killed earlier in this update by
        // the projectile fired at the last step (the game's hit callback, which drops its item).
        private void step(ZoneScene zone, Player player, int step) {
            AreaInstance instance = zone.getInstance();
            Monster victim = ring.get(step);
            GroundItem old = toRemove.get(step);
            int itemsAtStart = instance.getGroundItems().size();
            // All of this runs inside ZoneScene's loop over the monsters; the item changes are
            // also asked inside a loop over the ground items.
            if (step + 1 < RING) {
                fireAt(zone, ring.get(step + 1));
            } else {
                // The last step fires outward, through the corpse, until its range ends.
                double angle = Math.atan2(victim.getFeetY() - player.getFeetY(), victim.getFeetX() - player.getFeetX());
                effectsOf(zone).addProjectile(player.getFeetX(), player.getFeetY(), angle, new SkillStats());
                projectilesFired++;
            }
            for (GroundItem item : instance.getGroundItems()) {
                if (item == old) {
                    instance.removeGroundItem(item);
                    instance.addGroundItem(new GroundItem(items.random(),
                            victim.getFeetX(), victim.getFeetY() + DROPPED_BELOW));
                }
            }
            steps++;
            if (step == 0) {
                FrameCapture.note("step 1 inside update " + (lastUpdate + 1) + ": victim dead = " + victim.isDead()
                        + " (killed by the hit callback earlier in this update), items " + itemsAtStart + " -> "
                        + instance.getGroundItems().size() + " (its drop, the added and the removed item wait for"
                        + " the end of the update)");
            }
            if (!victim.isDead()) {
                FrameCapture.note("step " + (step + 1) + ": its monster is not dead  <-- WRONG");
                allPassed = false;
            }
        }

        // A killing projectile from KILL_LEAD px left of the monster, toward it (deferred:
        // it joins at the end of this update and hits STEP_EVERY updates later).
        private void fireAt(ZoneScene zone, Monster victim) {
            SkillStats killing = new SkillStats();
            killing.minPhysical = KILL;
            killing.maxPhysical = KILL;
            effectsOf(zone).addProjectile(victim.getFeetX() - KILL_LEAD, victim.getFeetY(), 0, killing);
            projectilesFired++;
        }

        // The zone as it was before the test: test monsters and items out, the zone's own
        // monsters back with their notice range, the player where it stood.
        private void putBack(AreaInstance instance, Player player) {
            instance.removeMonsterNow(script);
            for (Monster monster : ring) {
                instance.removeMonsterNow(monster);
            }
            for (GroundItem item : java.util.List.copyOf(instance.getGroundItems())) {
                if (!itemsBeforeTest.contains(item)) {
                    instance.removeGroundItemNow(item);
                }
            }
            for (Monster monster : setAside) {
                instance.addMonsterNow(monster);
            }
            for (java.util.Map.Entry<Monster, Double> entry : noticeRanges.entrySet()) {
                entry.getKey().noticeRange = entry.getValue();
            }
            player.placeAt(playerStartX, playerStartY);
            FrameCapture.note("safe_changes done: test monsters and items taken away, " + setAside.size()
                    + " monsters of the zone put back, player back at " + Math.round(playerStartX) + ","
                    + Math.round(playerStartY) + "; monsters " + instance.getMonsters().size() + ", items "
                    + instance.getGroundItems().size());
        }

        private void logAfter(AreaInstance instance, ZoneScene zone) {
            int monsters = instance.getMonsters().size();
            int living = instance.countLivingMonsters();
            int projectiles = effectsOf(zone).countProjectiles();
            int itemsNow = instance.getGroundItems().size();
            int killed = 0;
            for (Monster monster : ring) {
                killed += monster.isDead() ? 1 : 0;
            }
            FrameCapture.note("exceptions = " + exceptions + " (caught around the scenario code run inside each"
                    + " update; one thrown anywhere else in the game's update would have ended the run before this update)");
            FrameCapture.note(String.format("after monsters=%d (living %d) projectiles=%d items=%d",
                    monsters, living, projectiles, itemsNow));
            check("steps run", RING, steps);
            check("grid monsters dead", RING, killed);
            check("monsters in the list (corpses stay)", monstersBefore, monsters);
            check("living monsters = before - 20 kills", livingBefore - RING, living);
            check("projectiles fired inside updates (1 before step 1 + 1 per step)", RING + 1, projectilesFired);
            check("projectiles = before + 21 fired - 20 that hit - 1 that reached its range (1100 px / 13 px = 85 updates)",
                    projectilesBefore, projectiles);
            check("items = before + 20 kill drops + 20 dropped - 20 removed", itemsBefore + RING, itemsNow);
            boolean removedGone = true;
            for (GroundItem item : toRemove) {
                removedGone &= !instance.getGroundItems().contains(item);
            }
            check("set-up items removed", true, removedGone);
            FrameCapture.note("all checks passed = " + allPassed);
        }

        private void setUp(ZoneScene zone, Player player) {
            AreaInstance instance = zone.getInstance();
            Terrain terrain = Terrain.load(instance.getMap());
            playerStartX = player.getFeetX();
            playerStartY = player.getFeetY();
            itemsBeforeTest.addAll(instance.getGroundItems());
            for (Monster monster : instance.getMonsters()) {
                noticeRanges.put(monster, monster.noticeRange);
                monster.noticeRange = 0;
            }
            placeOnOpenSand(instance, terrain, player);
            double px = player.getFeetX();
            double py = player.getFeetY();
            // The zone's own monsters near the grid are set aside, so only the grid shows.
            for (Monster monster : instance.getMonsters()) {
                if (!monster.isUnique() && Math.hypot(monster.getFeetX() - px, monster.getFeetY() - py) < CLEAR_AROUND) {
                    setAside.add(monster);
                }
            }
            for (Monster monster : setAside) {
                instance.removeMonsterNow(monster);
            }
            for (double[] cell : cells()) {
                double[] spot = sandToward(terrain, px, py, cell[0], cell[1]);
                Monster monster = new Monster(spot[0], spot[1], 100 + ring.size());
                monster.noticeRange = 0;
                monster.dropChance = 1;
                zone.prepare(monster);
                instance.addMonsterNow(monster);
                ring.add(monster);
            }
            double[] innerSpot = sandToward(terrain, px, py, 0, INNER_Y);
            inner = new Monster(innerSpot[0], innerSpot[1], 99);
            inner.noticeRange = 0;
            inner.dropChance = 1;
            zone.prepare(inner);
            instance.addMonsterNow(inner);
            for (double[] cell : cells()) {
                double[] spot = sandToward(terrain, px, py, cell[0], cell[1] + ITEM_BELOW);
                GroundItem item = new GroundItem(items.random(), spot[0], spot[1]);
                instance.addGroundItemNow(item);
                toRemove.add(item);
            }
            script = new ScriptMonster(px, py, () -> insideUpdate(zone, player));
            instance.addMonsterNow(script);
            SkillStats killing = new SkillStats();
            killing.minPhysical = KILL;
            killing.maxPhysical = KILL;
            effectsOf(zone).addProjectile(px, py, Math.atan2(inner.getFeetY() - py, inner.getFeetX() - px), killing);
            FrameCapture.note(String.format("set-up: %d grid monsters, 1 inner monster below the player, %d set-up items,"
                    + " 1 script monster (not drawn, counted as dead), %d of the zone's monsters set aside, every test"
                    + " monster drops 1 item when killed; monsters %d, items %d", ring.size(), toRemove.size(),
                    setAside.size(), instance.getMonsters().size(), instance.getGroundItems().size()));
        }

        // Where the grid monsters stand, from the player: 6 columns, every other one half a
        // row lower, so the item labels of two neighbours are never on the same line; cells
        // that would put a label on the HUD, a globe or the zone's name are left out.
        private java.util.List<double[]> cells() {
            java.util.List<double[]> cells = new java.util.ArrayList<>();
            for (int column = 0; column < GRID_COLUMNS.length; column++) {
                boolean lower = column % 2 == 1;
                for (int row = 0; row < GRID_ROWS.length; row++) {
                    double y = GRID_ROWS[row] + (lower ? HALF_ROW : 0);
                    boolean last = row == GRID_ROWS.length - 1;
                    boolean keep = last ? column == 2 || column == 3 || column == 4
                            : !(row == 0 && column == GRID_COLUMNS.length - 1);
                    if (keep && cells.size() < RING) {
                        cells.add(new double[]{GRID_COLUMNS[column], y});
                    }
                }
            }
            return cells;
        }

        // Moves the player to the floor tile with the most grid cells on sand, so the
        // monsters and items lie in the open, not squeezed against the cliff. Far from the
        // boss, so his life bar doesn't cover the top row.
        private void placeOnOpenSand(AreaInstance instance, Terrain terrain, Player player) {
            ZoneMap map = instance.getMap();
            java.awt.Point best = null;
            int bestCount = -1;
            for (java.awt.Point tile : map.getFloorTiles()) {
                double x = map.centerX(tile);
                double y = map.centerY(tile);
                boolean nearBoss = false;
                for (Monster monster : instance.getMonsters()) {
                    nearBoss |= monster.isUnique() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < BOSS_AWAY;
                }
                if (nearBoss || !terrain.isSand(x, y) || !terrain.isSand(x, y + INNER_Y)) {
                    continue;
                }
                int count = 0;
                for (double[] cell : cells()) {
                    double cx = x + cell[0];
                    double cy = y + cell[1];
                    boolean sand = terrain.isSand(cx, cy) && terrain.isSand(cx, cy + ITEM_BELOW)
                            && terrain.isSand(cx, cy + DROPPED_BELOW);
                    // The killing projectile's way, which ends at a wall.
                    for (double back = 0; back <= KILL_LEAD && sand; back += 13) {
                        sand = terrain.isSand(cx - back, cy);
                    }
                    count += sand ? 1 : 0;
                }
                if (count > bestCount) {
                    bestCount = count;
                    best = tile;
                }
            }
            player.placeAt(map.centerX(best), map.centerY(best));
            FrameCapture.note("set-up: player moved to open sand at " + Math.round(player.getFeetX()) + ","
                    + Math.round(player.getFeetY()) + ", grid cells on sand " + bestCount + " of " + RING);
        }

        // The farthest point on sand from (x, y) toward (x + dx, y + dy), so a monster or
        // an item stands on the beach.
        private double[] sandToward(Terrain terrain, double x, double y, double dx, double dy) {
            for (double share = 1; share > 0.1; share -= 0.05) {
                double sx = x + dx * share;
                double sy = y + dy * share;
                if (terrain.isSand(sx, sy)) {
                    return new double[]{sx, sy};
                }
            }
            return new double[]{x + dx * 0.1, y + dy * 0.1};
        }

        // Engine.ChangeList on its own, then SkillEffects with a hit that fires a new projectile.
        private void unitScript(AreaInstance instance) {
            java.util.List<String> plain = new java.util.ArrayList<>(java.util.List.of("a", "b"));
            boolean plainThrew = false;
            try {
                for (String s : plain) {
                    if (s.equals("a")) {
                        plain.add("x");
                    }
                }
            } catch (java.util.ConcurrentModificationException e) {
                plainThrew = true;
            }
            check("plain ArrayList: add during for-each throws ConcurrentModificationException", true, plainThrew);

            Engine.ChangeList<String> list = new Engine.ChangeList<>();
            list.addNow("a");
            list.addNow("b");
            list.addNow("c");
            int visited = 0;
            boolean threw = false;
            try {
                for (String s : list.items()) {
                    visited++;
                    if (s.equals("a")) {
                        list.add("d");
                    }
                }
            } catch (RuntimeException e) {
                threw = true;
            }
            check("add during iteration throws", false, threw);
            check("items visited in that pass (new one not visited)", 3, visited);
            check("new item in items() before apply()", false, list.items().contains("d"));
            check("size before apply()", 3, list.size());
            list.apply();
            check("size after apply()", 4, list.size());

            threw = false;
            boolean stillThere = false;
            try {
                for (String s : list.items()) {
                    if (s.equals("b")) {
                        list.remove("b");
                        stillThere = list.items().contains("b");
                    }
                }
            } catch (RuntimeException e) {
                threw = true;
            }
            check("remove during iteration throws", false, threw);
            check("removed item still in items() until apply()", true, stillThere);
            list.apply();
            check("size after apply() of the remove", 3, list.size());
            check("removed item gone after apply()", false, list.items().contains("b"));

            list.add("x");
            list.add("y");
            list.add("z");
            list.apply();
            check("order of adds kept", "[a, c, d, x, y, z]", list.items().toString());

            list.add("w");
            list.remove("w");
            list.apply();
            check("add then remove before apply(): list unchanged", "[a, c, d, x, y, z]", list.items().toString());

            threw = false;
            try {
                list.remove("unknown");
                list.apply();
            } catch (RuntimeException e) {
                threw = true;
            }
            check("remove of an unknown item ignored (no throw)", false, threw);
            check("remove of an unknown item ignored (size)", 6, list.size());

            boolean readOnly = false;
            try {
                list.items().add("v");
            } catch (UnsupportedOperationException e) {
                readOnly = true;
            }
            check("items() is read-only", true, readOnly);

            // A projectile fired from inside a hit (a split): counted only after the update.
            SkillEffects effects = new SkillEffects();
            Terrain terrain = Terrain.load(instance.getMap());
            double x = instance.getPlayerX();
            double y = instance.getPlayerY();
            Monster target = new Monster(x + 20, y, 1);
            effects.addProjectile(x, y, 0, new SkillStats());
            effects.applyChanges();
            int[] during = {-1};
            effects.update(java.util.List.of(target), terrain, (monster, damage) -> {
                effects.addProjectile(monster.getFeetX(), monster.getFeetY(), Math.PI / 2, new SkillStats());
                during[0] = effects.countProjectiles();
            });
            check("projectiles during the update (the one that hit, ending)", 1, during[0]);
            effects.applyChanges();
            check("projectiles after the update (hit one gone, split one in)", 1, effects.countProjectiles());
            effects.update(java.util.List.of(), terrain, (monster, damage) -> { });
            effects.applyChanges();
            check("split projectile flies the next update (still 1)", 1, effects.countProjectiles());
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            allPassed &= same;
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }
}
