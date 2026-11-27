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
        SCENARIOS.put("ground_walk", CaptureScenarios::olderThenGroundWalk);
        SCENARIOS.put("hillock_values", HillockValues::new);
        SCENARIOS.put("death_screen", DeathScreen::new);
        SCENARIOS.put("death_checkpoint", DeathCheckpoint::new);
        SCENARIOS.put("death_boss_heal", DeathBossHeal::new);
        SCENARIOS.put("flask_charges", FlaskChargesByRarity::new);
        SCENARIOS.put("flask_list", FlaskList::new);
        SCENARIOS.put("buff_icons", CaptureScenarios::buffIconsThenOlder);
        SCENARIOS.put("buff_speed", BuffSpeed::new);
        SCENARIOS.put("combat_hit_chance", CombatHitChance::new);
        SCENARIOS.put("combat_armour", CombatArmour::new);
        SCENARIOS.put("combat_stun", CombatStun::new);
        SCENARIOS.put("projectile_over_water", () -> new ProjectileAlongRun(true));
        SCENARIOS.put("projectile_cliff", () -> new ProjectileAlongRun(false));
        SCENARIOS.put("projectile_allies", ProjectileAllies::new);
        SCENARIOS.put("attack_click", AttackClick::new);
        SCENARIOS.put("attack_hold", AttackHold::new);
        SCENARIOS.put("attack_shift", AttackShift::new);
        SCENARIOS.put("currency_stacks", CurrencyStacks::new);
        SCENARIOS.put("currency_use", CurrencyUse::new);
        SCENARIOS.put("currency_shards", CurrencyShards::new);
        SCENARIOS.put("starting_kit_new_game", StartingKitNewGame::new);
        SCENARIOS.put("starting_kit_pickup", StartingKitPickup::new);
        SCENARIOS.put("starting_kit_testing", StartingKitTesting::new);
        SCENARIOS.put("ui_kit_panel", UiKitPanelShot::new);
        SCENARIOS.put("ui_kit_clicks", UiKitClicks::new);
        SCENARIOS.put("ui_kit_scroll", UiKitScroll::new);
        SCENARIOS.put("npc_menu", NpcMenu::new);
        SCENARIOS.put("npc_speech", NpcSpeech::new);
        SCENARIOS.put("npc_walk_talk", NpcWalkTalk::new);
        SCENARIOS.put("exile_no_weapon", ExileNoWeapon::new);
        SCENARIOS.put("exile_weapon_corpse", ExileWeaponCorpse::new);
        SCENARIOS.put("exile_gem_drop", ExileGemDrop::new);
        SCENARIOS.put("barrel_break", BarrelBreak::new);
        SCENARIOS.put("large_chest_open", LargeChestOpen::new);
        SCENARIOS.put("ruthless_cost", RuthlessCost::new);
        SCENARIOS.put("quest_flags_hillock", QuestFlagsHillock::new);
        SCENARIOS.put("quest_journal_panel", CaptureScenarios::questJournalThenOlder);
        SCENARIOS.put("quest_tracker_hillock", QuestTrackerHillock::new);
        SCENARIOS.put("quest_tracker_many", QuestTrackerMany::new);
        SCENARIOS.put("zone_exit_gate", ZoneExitGate::new);
        SCENARIOS.put("zone_exit_hover", ZoneExitHover::new);
        SCENARIOS.put("zone_exit_travel", ZoneExitTravel::new);
        SCENARIOS.put("town_map_overview", TownMapOverview::new);
        SCENARIOS.put("town_arrival", TownArrival::new);
        SCENARIOS.put("town_rules", TownRules::new);
        SCENARIOS.put("town_npcs_placed", TownNpcsPlaced::new);
        SCENARIOS.put("town_npc_talk", TownNpcTalk::new);
        SCENARIOS.put("town_enemy_at_the_gate", TownEnemyAtTheGate::new);
        SCENARIOS.put("gem_xp_numbers", GemXpNumbers::new);
        SCENARIOS.put("gem_levelup_button", GemLevelupButton::new);
        SCENARIOS.put("gem_levelup_tooltip", GemLevelupTooltip::new);
        SCENARIOS.put("gem_xp_frame_time", GemXpFrameTime::new);
        SCENARIOS.put("molten_strike_numbers", MoltenStrikeNumbers::new);
        SCENARIOS.put("molten_strike_use", MoltenStrikeUse::new);
        SCENARIOS.put("molten_strike_tooltip", MoltenStrikeTooltip::new);
        SCENARIOS.put("molten_strike_frame_time", MoltenStrikeFrameTime::new);
        SCENARIOS.put("shield_crush_numbers", ShieldCrushNumbers::new);
        SCENARIOS.put("shield_crush_use", ShieldCrushUse::new);
        SCENARIOS.put("shield_crush_tooltip", ShieldCrushTooltip::new);
        SCENARIOS.put("shield_crush_frame_time", ShieldCrushFrameTime::new);
        SCENARIOS.put("item_bases_numbers", ItemBasesNumbers::new);
        SCENARIOS.put("item_bases_tooltips", ItemBasesTooltips::new);
        SCENARIOS.put("item_bases_frame_time", ItemBasesFrameTime::new);
        SCENARIOS.put("attack_supports_numbers", AttackSupportsNumbers::new);
        SCENARIOS.put("bleed_use", BleedUse::new);
        SCENARIOS.put("momentum_use", MomentumUse::new);
        SCENARIOS.put("ancestral_call_use", AncestralCallUse::new);
        SCENARIOS.put("attack_supports_tooltip", AttackSupportsTooltip::new);
        SCENARIOS.put("attack_supports_frame_time", AttackSupportsFrameTime::new);
        SCENARIOS.put("dialogue_flags_options", DialogueFlagsOptions::new);
        SCENARIOS.put("dialogue_flags_panel", DialogueFlagsPanel::new);
        SCENARIOS.put("reward_window_logic", RewardWindowLogic::new);
        SCENARIOS.put("reward_window_panel", RewardWindowPanel::new);
        SCENARIOS.put("npc_sprites_facings", NpcSpritesFacings::new);
        SCENARIOS.put("npc_sprites_in_zone", NpcSpritesInZone::new);
        SCENARIOS.put("sand_spitter_facings", SandSpitterFacings::new);
        SCENARIOS.put("sand_spitter_in_zone", SandSpitterInZone::new);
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

    // Frame count, average, 95th percentile and slowest of a list of frame times (ms),
    // as one line for the notes.
    static String frameTimeSummary(String label, java.util.List<Double> millis) {
        java.util.List<Double> sorted = new java.util.ArrayList<>(millis);
        java.util.Collections.sort(sorted);
        int count = sorted.size();
        double total = 0;
        for (double value : sorted) {
            total += value;
        }
        return String.format(java.util.Locale.ROOT,
                "%s: %d frames, average %.2f ms, p95 %.2f ms, slowest %.2f ms",
                label, count, total / Math.max(1, count), percentile(sorted, 95), count == 0 ? 0 : sorted.get(count - 1));
    }

    // After a scenario puts the player far away, the ground of the new view is painted at
    // once, as the loading screen does, so a shot a few updates later shows the real ground
    // and not the painter's flat placeholders (normal walking never jumps a screen at once).
    // The view is centred as the zone will centre it (stopped at the map's edges).
    static void paintGroundAround(ZoneScene zone, Player player) {
        Engine.Camera camera = zone.getCamera();
        camera.centerOn(player.getFeetX(), player.getFeetY());
        Terrain.load(zone.getInstance().getMap()).prepareAround(camera.getX() + Engine.Config.GAME_WIDTH / 2.0,
                camera.getY() + Engine.Config.GAME_HEIGHT / 2.0);
    }

    // The value below which the given percent of a sorted list falls (nearest rank).
    static double percentile(java.util.List<Double> sorted, int percent) {
        if (sorted.isEmpty()) {
            return 0;
        }
        int rank = (int) Math.ceil(percent / 100.0 * sorted.size());
        return sorted.get(Math.max(0, rank - 1));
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
            paintGroundAround(game.getCurrentZone(), game.getPlayer());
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
            paintGroundAround(zone, player);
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
                paintGroundAround(zone, game.getPlayer());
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
            progress = followWay(zone, player, way, progress);
        }

        // Returns the index of the way tile nearest the player (searching on from progress).
        static int followWay(ZoneScene zone, Player player, java.util.List<java.awt.Point> way, int progress) {
            int tileSize = zone.getInstance().getMap().getTileSize();
            double best = Double.MAX_VALUE;
            int nearest = progress;
            int end = Math.min(way.size(), progress + 30);
            for (int i = progress; i < end; i++) {
                double d = Math.hypot((way.get(i).x + 0.5) * tileSize - player.getFeetX(),
                        (way.get(i).y + 0.5) * tileSize - player.getFeetY());
                if (d < best) {
                    best = d;
                    nearest = i;
                }
            }
            java.awt.Point next = way.get(Math.min(way.size() - 1, nearest + LOOK_AHEAD));
            zone.walkTo((next.x + 0.5) * tileSize, (next.y + 0.5) * tileSize);
            return nearest;
        }

        // The shortest way over walkable tiles from a world point to the nearest exit tile.
        static java.util.List<java.awt.Point> wayToExit(ZoneMap map, double x, double y) {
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

    // Walks the whole beach to Hillock's gate with every ground piece forgotten at the
    // start, so each one is painted on the way: frame times, which thread painted, and how
    // long placeholders showed. Then the first part of the same walk with the old painting
    // on the game thread, to compare. Then: the ground filling in after the pieces are
    // forgotten, walking back through the cache, the painter's pieces against the old
    // painting, and a released ground that stops being painted.
    //
    // The whole walk takes about 4000 updates, more than a capture run's 90 s at 60 frames a
    // second, so frames run without the wait for the next sixtieth of a second
    // (FrameCapture.setUnpaced). The player still moves the normal 4.5 px each update, and
    // the frame times (update + draw) don't include the wait; the painter only gets less
    // real time per update than in play, which makes placeholders more likely, not less.
    private static class GroundWalk implements CaptureScenario {
        // Frame times are kept from this many updates into a walk.
        private static final int SKIP_FIRST = 5;
        // The walk ends this many way tiles before the exit (the gate would load the town).
        private static final int STOP_BEFORE_EXIT = 18;
        // Safety stop for a walk that gets stuck.
        private static final int GIVE_UP = 7000;
        // The comparison with the old painting covers the first updates of the same walk.
        private static final int SYNC_SEGMENT = 900;
        private static final int LAST_FRAMES = 30;
        // Screen points checked for black, per side.
        private static final int GRID = 20;
        private static final int CAMERA_SHIFT = 600;
        private static final long READY_AFTER_MILLIS = 2000;
        private static final long RELEASE_WAIT_MILLIS = 500;
        // Way tiles per update when going back to the start.
        private static final int BACK_HOP = 4;
        // The ground the zone doesn't draw, for the pixel check and the release check.
        private static final String CHECK_NAME = "ground_walk_check";

        private enum Step { WALK, SYNC_WALK, FILL_IN, BACK, SAME_PIXELS, RELEASE }

        private Step step = Step.WALK;
        private int stepStart;
        private Terrain terrain;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int stopAt;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private final java.util.List<Integer> placeholdersPerFrame = new java.util.ArrayList<>();
        // Pieces painted so far (either thread), read at the same updates as frameMillis.
        private final java.util.List<Integer> paintedSoFar = new java.util.ArrayList<>();
        // The painter walk's first SYNC_SEGMENT frames, to compare with the old painting.
        private java.util.List<Double> painterSegment = java.util.List.of();
        // Whether Hillock stood in (or just around) the view, at the same updates.
        private final java.util.List<Boolean> bossShown = new java.util.ArrayList<>();
        private int walkUpdates;
        private long walkStartNanos;
        private long[] garbageBefore;
        private int placeholdersBefore;
        // The camera of the frame being drawn, to look at what it showed on the next update.
        private int cameraX;
        private int cameraY;
        private int shotCheckAt = -1;
        private int shotTile;
        private double startX;
        private double startY;
        private long stepStartMillis;
        private boolean readyRequested;
        // Walk back.
        private int backFrames;
        private int backBlack;
        private int backPlaceholderFrames;
        // Pixel check and release check.
        private Terrain check;
        private int[][] chosen;
        private String[] chosenKinds;
        private int paintedAtRelease;
        private int rowsAtRelease;
        private boolean released;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone == 1) {
                start(zone, game.getPlayer());
                stepStart = updatesInZone;
                return;
            }
            if (updatesInZone < 1) {
                return;
            }
            // Placeholders drawn by the frame finished since the last update.
            int placeholders = terrain.placeholdersDrawn.get() - placeholdersBefore;
            placeholdersBefore = terrain.placeholdersDrawn.get();
            switch (step) {
                case WALK, SYNC_WALK -> walk(game, zone, updatesInZone, placeholders);
                case FILL_IN -> fillIn(game, zone, updatesInZone - stepStart, placeholders);
                case BACK -> back(game, zone, updatesInZone, placeholders);
                case SAME_PIXELS -> samePixels(game, updatesInZone - stepStart);
                case RELEASE -> release(game, zone, updatesInZone - stepStart);
            }
        }

        private void next(Step next, int updatesInZone) {
            step = next;
            stepStart = updatesInZone;
            stepStartMillis = System.currentTimeMillis();
        }

        private void start(ZoneScene zone, Player player) {
            FrameCapture.allowFrames(20_000);
            FrameCapture.setUnpaced(true);
            AreaInstance instance = zone.getInstance();
            instance.removeMonstersNowIf(monster -> !monster.isUnique());
            for (Monster monster : instance.getMonsters()) {
                monster.noticeRange = 0;
            }
            way = MinimapExplored.wayToExit(instance.getMap(), player.getFeetX(), player.getFeetY());
            stopAt = Math.max(0, way.size() - 1 - STOP_BEFORE_EXIT);
            startX = player.getFeetX();
            startY = player.getFeetY();
            terrain = Terrain.load(instance.getMap());
            shotTile = chooseShotTile(instance.getMap());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: way to Hillock's gate %d tiles from the spawn %.0f,%.0f (MinimapExplored.wayToExit; "
                            + "the walk stops %d tiles before the exit), monsters cleared but the boss, player speed "
                            + "%.1f px per update, frames run without waiting (capture only), %d processors",
                    way.size(), startX, startY, STOP_BEFORE_EXIT, player.getSpeed(),
                    Runtime.getRuntime().availableProcessors()));
            beginWalk(zone, player);
        }

        // From the spawn, as if the zone were entered for the first time: nothing stored, then
        // the loading screen's pieces only, and the counters start at 0.
        private void beginWalk(ZoneScene zone, Player player) {
            player.placeAt(startX, startY);
            // The frame drawn after this update already looks at the start.
            zone.getCamera().centerOn(startX, startY);
            progress = 0;
            walkUpdates = 0;
            frameMillis.clear();
            placeholdersPerFrame.clear();
            paintedSoFar.clear();
            bossShown.clear();
            terrain.clearPieces();
            int emptied = terrain.storedCount();
            terrain.prepareAround(startX, startY);
            FrameCapture.note("ground_walk: " + (Terrain.paintOnCallingThread ? "old synchronous painting" : "painter thread")
                    + " walk begins at the spawn: stored pieces after forgetting = " + emptied
                    + ", after the loading-screen paint = " + terrain.storedCount() + " (not counted)");
            terrain.paintedByPainter.set(0);
            terrain.paintedOnCallingThread.set(0);
            terrain.placeholdersDrawn.set(0);
            placeholdersBefore = 0;
            garbageBefore = garbageCollection();
            walkStartNanos = System.nanoTime();
        }

        // Garbage collections so far: {count, milliseconds}.
        private static long[] garbageCollection() {
            long[] total = new long[2];
            for (java.lang.management.GarbageCollectorMXBean collector
                    : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
                total[0] += Math.max(0, collector.getCollectionCount());
                total[1] += Math.max(0, collector.getCollectionTime());
            }
            return total;
        }

        private String garbageDuringWalk() {
            long[] now = garbageCollection();
            return "garbage collections during the walk: " + (now[0] - garbageBefore[0]) + ", "
                    + (now[1] - garbageBefore[1]) + " ms in total";
        }

        private void walk(ExileGame game, ZoneScene zone, int updatesInZone, int placeholders) {
            Player player = game.getPlayer();
            walkUpdates++;
            placeholdersPerFrame.add(placeholders);
            if (walkUpdates > SKIP_FIRST) {
                frameMillis.add(game.getLastFrameMillis());
                paintedSoFar.add(terrain.paintedByPainter.get() + terrain.paintedOnCallingThread.get());
                bossShown.add(bossOnScreen(zone));
            }
            if (updatesInZone == shotCheckAt) {
                noteShot(placeholders);
            }
            progress = MinimapExplored.followWay(zone, player, way, progress);
            if (step == Step.WALK) {
                if (shotCheckAt < 0 && progress >= shotTile) {
                    FrameCapture.request("ground_walk");
                    cameraX = zone.getCamera().getX();
                    cameraY = zone.getCamera().getY();
                    shotCheckAt = updatesInZone + 1;
                    int[] grounds = groundPoints(cameraX, cameraY);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "ground_walk: shot while walking, walk update %d (way tile %d of %d, %d tiles from half way "
                                    + "%d: the tile nearest half way whose view has sand, rock and water), player at "
                                    + "%.0f,%.0f; points of a %dx%d screen grid that are sand %d, rock %d, water %d",
                            walkUpdates, progress, stopAt, Math.abs(progress - stopAt / 2), stopAt / 2,
                            player.getFeetX(), player.getFeetY(), GRID, GRID, grounds[0], grounds[1], grounds[2]));
                }
                if (progress >= stopAt || walkUpdates >= GIVE_UP) {
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    noteWalk(player);
                    noteSavedShot();
                    next(Step.BACK, updatesInZone);
                }
            } else if (walkUpdates >= SYNC_SEGMENT) {
                zone.walkTo(player.getFeetX(), player.getFeetY());
                noteSynchronousWalk(player);
                Terrain.paintOnCallingThread = false;
                next(Step.FILL_IN, updatesInZone);
            }
        }

        // What the shot's frame showed: placeholders, and black where the ground is sand or water.
        private void noteShot(int placeholders) {
            int[] drawn = blackOnSandAndWater(cameraX, cameraY);
            FrameCapture.note("ground_walk: placeholder pieces drawn in the shot's frame = " + placeholders
                    + "; queue " + terrain.queueLength());
            FrameCapture.note("ground_walk: black pixels in the last shot = " + drawn[0] + " (colours the ground was "
                    + "drawn with, " + drawn[1] + " points of a " + GRID + "x" + GRID + " screen grid on sand and water)");
        }

        // The same grid read from the saved ground_walk.png. Done after the walk, so reading the
        // file doesn't count in a walk frame.
        private void noteSavedShot() {
            java.io.File file = new java.io.File(System.getProperty("capture.dir"), "ground_walk.png");
            try {
                java.awt.image.BufferedImage picture = javax.imageio.ImageIO.read(file);
                int[] saved = pureBlackInPicture(picture, cameraX, cameraY);
                FrameCapture.note("ground_walk.png: pure black (0x000000) pixels = " + saved[0] + " (" + saved[1]
                        + " points of the same grid on sand and water, read from the saved picture, HUD areas left out)");
            } catch (java.io.IOException | RuntimeException e) {
                FrameCapture.note("ground_walk.png: could not read the saved picture: " + e);
            }
        }

        // Pure black points of the same grid in the saved picture, on sand and water, away from
        // the HUD (help text at the top, minimap and zone plate top right, globes and bars at
        // the bottom), which has black of its own: {black, checked}.
        private int[] pureBlackInPicture(java.awt.image.BufferedImage picture, int x, int y) {
            int black = 0;
            int checked = 0;
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    int screenX = (int) ((column + 0.5) * Engine.Config.GAME_WIDTH / GRID);
                    int screenY = (int) ((row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    boolean hud = screenY < 140 || screenY > 840 || (screenX > 1440 && screenY < 380);
                    if (hud || terrain.sharesAt(x + screenX, y + screenY)[1] > 0.5) {
                        continue;
                    }
                    checked++;
                    if ((picture.getRGB(screenX, screenY) & 0xFFFFFF) == 0) {
                        black++;
                    }
                }
            }
            return new int[]{black, checked};
        }

        private void noteSynchronousWalk(Player player) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk (old synchronous painting, test switch on): first %d updates of the same walk, ended at "
                            + "way tile %d, player at %.0f,%.0f, %.1f s",
                    walkUpdates, progress, player.getFeetX(), player.getFeetY(),
                    (System.nanoTime() - walkStartNanos) / 1e9));
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), old synchronous painting, first "
                    + SYNC_SEGMENT + " updates", frameMillis));
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), painter thread, same first "
                    + SYNC_SEGMENT + " updates", painterSegment));
            noteSplit("old synchronous painting", "a piece was painted on the game thread");
            noteSlowest("old synchronous painting");
            FrameCapture.note(garbageDuringWalk());
            FrameCapture.note("pieces painted on the game thread during the old synchronous walk = "
                    + terrain.paintedOnCallingThread.get() + ", on the worker = " + terrain.paintedByPainter.get());
        }

        // The walk's frames in two groups: those during which a piece was painted (on either
        // thread) and those during which nothing was, so the ground's own cost shows apart from
        // the rest of the frame.
        private void noteSplit(String label, String paintedWhat) {
            java.util.List<Double> painted = new java.util.ArrayList<>();
            java.util.List<Double> nothing = new java.util.ArrayList<>();
            for (int i = 0; i < frameMillis.size(); i++) {
                boolean any = i > 0 && paintedSoFar.get(i) > paintedSoFar.get(i - 1);
                (any ? painted : nothing).add(frameMillis.get(i));
            }
            FrameCapture.note("frame split, " + label + ": " + frameTimeSummary(paintedWhat + " during the frame", painted)
                    + " | " + frameTimeSummary("nothing painted during the frame", nothing));
        }

        // The five slowest frames, with the pieces painted (on any thread) while each ran.
        private void noteSlowest(String label) {
            java.util.List<Integer> order = new java.util.ArrayList<>();
            for (int i = 0; i < frameMillis.size(); i++) {
                order.add(i);
            }
            order.sort((a, b) -> Double.compare(frameMillis.get(b), frameMillis.get(a)));
            StringBuilder line = new StringBuilder("slowest frames, " + label + ":");
            for (int i = 0; i < Math.min(5, order.size()); i++) {
                int index = order.get(i);
                // Both lists are filled at the update after a frame: the difference with the
                // update before is what was painted while that frame ran.
                int painted = index > 0 ? paintedSoFar.get(index) - paintedSoFar.get(index - 1) : 0;
                line.append(String.format(java.util.Locale.ROOT,
                        " %.2f ms (walk update %d, %d pieces painted during it, Hillock in view %b);",
                        frameMillis.get(index), index + SKIP_FIRST + 1, painted, bossShown.get(index)));
            }
            int firstBoss = bossShown.indexOf(true);
            line.append(" Hillock first in view at walk update ")
                    .append(firstBoss < 0 ? "never" : String.valueOf(firstBoss + SKIP_FIRST + 1));
            FrameCapture.note(line.toString());
        }

        // Hillock's feet within the view or 300 px around it (his sprite is that big).
        private static boolean bossOnScreen(ZoneScene zone) {
            int left = zone.getCamera().getX();
            int top = zone.getCamera().getY();
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster.isUnique() && monster.getFeetX() > left - 300
                        && monster.getFeetX() < left + Engine.Config.GAME_WIDTH + 300
                        && monster.getFeetY() > top - 300 && monster.getFeetY() < top + Engine.Config.GAME_HEIGHT + 300) {
                    return true;
                }
            }
            return false;
        }

        private void noteWalk(Player player) {
            double seconds = (System.nanoTime() - walkStartNanos) / 1e9;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: walk ended at way tile %d of %d (reached the gate = %b) after %d updates at the "
                            + "normal speed (%.1f px per update), player at %.0f,%.0f (%.0f px from the start), "
                            + "%.1f s (%.0f updates per second)",
                    progress, stopAt, progress >= stopAt, walkUpdates, player.getSpeed(), player.getFeetX(),
                    player.getFeetY(), Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY), seconds,
                    walkUpdates / Math.max(0.001, seconds)));
            painterSegment = new java.util.ArrayList<>(frameMillis.subList(0,
                    Math.min(frameMillis.size(), SYNC_SEGMENT - SKIP_FIRST)));
            java.util.List<Double> sorted = new java.util.ArrayList<>(frameMillis);
            java.util.Collections.sort(sorted);
            double p95 = percentile(sorted, 95);
            double slowest = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1);
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), painter thread, whole walk",
                    frameMillis));
            // The same p95 over the frames during which no piece was painted: what the rest of
            // the frame costs on this machine, without the ground's work.
            // Frames over 16 ms are counted with those of them during which a piece was stored.
            java.util.List<Double> nothing = new java.util.ArrayList<>();
            int over16 = 0;
            int over16Painting = 0;
            for (int i = 0; i < frameMillis.size(); i++) {
                boolean painted = i > 0 && !paintedSoFar.get(i).equals(paintedSoFar.get(i - 1));
                if (!painted) {
                    nothing.add(frameMillis.get(i));
                }
                if (frameMillis.get(i) > 16) {
                    over16++;
                    over16Painting += painted ? 1 : 0;
                }
            }
            java.util.Collections.sort(nothing);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: p95 within 4 ms = %b (%.2f ms), no frame over 16 ms = %b (slowest %.2f ms); "
                            + "p95 of the frames that painted nothing = %.2f ms (the machine's baseline without the ground); "
                            + "frames over 16 ms = %d, of which a piece was stored during %d",
                    p95 <= 4, p95, slowest <= 16, slowest, percentile(nothing, 95), over16, over16Painting));
            noteSplit("painter thread", "the painter stored a piece");
            noteSlowest("painter thread");
            FrameCapture.note(garbageDuringWalk());
            int onGameThread = terrain.paintedOnCallingThread.get();
            int onWorker = terrain.paintedByPainter.get();
            FrameCapture.note("pieces painted on the game thread during the walk = " + onGameThread);
            FrameCapture.note("pieces painted on the worker = " + onWorker + " (at least 20 = " + (onWorker >= 20) + ")");

            int total = 0;
            int lastFrames = 0;
            int run = 0;
            int longest = 0;
            int framesWithPlaceholders = 0;
            for (int i = 0; i < placeholdersPerFrame.size(); i++) {
                int count = placeholdersPerFrame.get(i);
                total += count;
                if (i >= placeholdersPerFrame.size() - LAST_FRAMES) {
                    lastFrames += count;
                }
                run = count > 0 ? run + 1 : 0;
                longest = Math.max(longest, run);
                framesWithPlaceholders += count > 0 ? 1 : 0;
            }
            FrameCapture.note("placeholder pieces drawn during the walk = " + total + " (in " + framesWithPlaceholders
                    + " of " + placeholdersPerFrame.size() + " frames), in the last " + LAST_FRAMES + " frames = " + lastFrames);
            FrameCapture.note("longest run of frames with a placeholder = " + longest + " frames (under 60 = "
                    + (longest < 60) + "), PIECES_AHEAD_PER_FRAME = " + Terrain.piecesAheadPerFrame());
            FrameCapture.note("stored pieces after the walk = " + terrain.storedCount() + " (MAX_PIECES "
                    + Terrain.maxPieces() + ", within = " + (terrain.storedCount() <= Terrain.maxPieces()) + ")");
        }

        // The camera 600 px west of the player over a forgotten ground: the first frame shows
        // placeholders, the frame 2 s later (real time) the painted ground.
        private void fillIn(ExileGame game, ZoneScene zone, int updates, int placeholders) {
            Player player = game.getPlayer();
            if (updates == 1) {
                terrain.clearPieces();
                FrameCapture.request("ground_walk_start");
                stepStartMillis = System.currentTimeMillis();
            }
            zone.getCamera().centerOn(player.getFeetX() - CAMERA_SHIFT, player.getFeetY());
            long waited = System.currentTimeMillis() - stepStartMillis;
            if (updates == 2) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ground_walk_start: camera centre %d px west of the player (asked %d), %d pieces on screen, "
                                + "placeholders drawn in the first frame after the pieces were forgotten = %d, queue now %d",
                        Math.round(player.getFeetX()) - (zone.getCamera().getX() + Engine.Config.GAME_WIDTH / 2),
                        CAMERA_SHIFT, piecesOnScreen(zone), placeholders, terrain.queueLength()));
            } else if (updates > 2 && !readyRequested && waited >= READY_AFTER_MILLIS) {
                FrameCapture.request("ground_walk_ready");
                readyRequested = true;
                FrameCapture.note("ground_walk_ready: shot " + waited + " ms after ground_walk_start (" + updates
                        + " updates later)");
            } else if (readyRequested) {
                FrameCapture.note("ground_walk_ready: placeholders left = " + placeholders
                        + ", queue " + terrain.queueLength() + ", stored pieces " + terrain.storedCount());
                notePlaceholderBrightness(zone);
                next(Step.SAME_PIXELS, stepStart + updates);
            }
        }

        // Each flat placeholder square of ground_walk_start.png against the same square once
        // painted in ground_walk_ready.png (same camera): mean colour of a 64x64 patch in the
        // middle of every whole piece on screen away from the HUD.
        private void notePlaceholderBrightness(ZoneScene zone) {
            java.io.File folder = new java.io.File(System.getProperty("capture.dir"));
            try {
                java.awt.image.BufferedImage start = javax.imageio.ImageIO.read(new java.io.File(folder, "ground_walk_start.png"));
                java.awt.image.BufferedImage ready = javax.imageio.ImageIO.read(new java.io.File(folder, "ground_walk_ready.png"));
                int size = Terrain.pieceSize();
                int cameraLeft = zone.getCamera().getX();
                int cameraTop = zone.getCamera().getY();
                int patches = 0;
                double total = 0;
                double worst = 0;
                String worstAt = "";
                for (int top = -(cameraTop % size); top + size <= Engine.Config.GAME_HEIGHT; top += size) {
                    for (int left = -(cameraLeft % size); left + size <= Engine.Config.GAME_WIDTH; left += size) {
                        int x = left + size / 2 - 32;
                        int y = top + size / 2 - 32;
                        boolean hud = y < 140 || y + 64 > 840 || (x + 64 > 1440 && y < 380);
                        if (left < 0 || top < 0 || hud) {
                            continue;
                        }
                        double[] flat = patchMean(start, x, y);
                        double[] painted = patchMean(ready, x, y);
                        double difference = 0;
                        for (int channel = 0; channel < 3; channel++) {
                            difference = Math.max(difference, Math.abs(flat[channel] - painted[channel]));
                        }
                        patches++;
                        total += difference;
                        if (difference >= worst) {
                            worst = difference;
                            worstAt = String.format(java.util.Locale.ROOT, "screen %d,%d: flat (%.0f,%.0f,%.0f) vs "
                                            + "painted (%.0f,%.0f,%.0f)", x, y, flat[0], flat[1], flat[2],
                                    painted[0], painted[1], painted[2]);
                        }
                    }
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "placeholder brightness: %d whole pieces compared (64x64 patch in each, ground_walk_start.png "
                                + "vs ground_walk_ready.png), largest channel difference %.1f levels on average, "
                                + "%.1f at most (%s); within 5 levels on average = %b",
                        patches, total / Math.max(1, patches), worst, worstAt, total / Math.max(1, patches) <= 5));
            } catch (java.io.IOException | RuntimeException e) {
                FrameCapture.note("placeholder brightness: could not read the shots: " + e);
            }
        }

        private static double[] patchMean(java.awt.image.BufferedImage picture, int x, int y) {
            double[] sum = new double[3];
            for (int dy = 0; dy < 64; dy++) {
                for (int dx = 0; dx < 64; dx++) {
                    int rgb = picture.getRGB(x + dx, y + dy);
                    sum[0] += (rgb >> 16) & 0xFF;
                    sum[1] += (rgb >> 8) & 0xFF;
                    sum[2] += rgb & 0xFF;
                }
            }
            for (int channel = 0; channel < 3; channel++) {
                sum[channel] /= 64 * 64;
            }
            return sum;
        }

        private int piecesOnScreen(ZoneScene zone) {
            int size = Terrain.pieceSize();
            int x = zone.getCamera().getX();
            int y = zone.getCamera().getY();
            int columns = (x + Engine.Config.GAME_WIDTH) / size - x / size + 1;
            int rows = (y + Engine.Config.GAME_HEIGHT) / size - y / size + 1;
            return columns * rows;
        }

        // Back to the start along the same way, a little faster than walking, looking at
        // every frame for black ground.
        private void back(ExileGame game, ZoneScene zone, int updatesInZone, int placeholders) {
            Player player = game.getPlayer();
            if (updatesInZone > stepStart + 1) {
                backFrames++;
                backBlack += blackOnSandAndWater(cameraX, cameraY)[0];
                backPlaceholderFrames += placeholders > 0 ? 1 : 0;
            }
            if (progress > 0) {
                progress = Math.max(0, progress - BACK_HOP);
                int tileSize = zone.getInstance().getMap().getTileSize();
                java.awt.Point tile = way.get(progress);
                player.placeAt((tile.x + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
                zone.walkTo(player.getFeetX(), player.getFeetY());
                zone.getCamera().centerOn(player.getFeetX(), player.getFeetY());
                cameraX = zone.getCamera().getX();
                cameraY = zone.getCamera().getY();
            } else {
                FrameCapture.note("walk back from the gate to the start (" + BACK_HOP + " way tiles per update): " + backFrames
                        + " frames, black pixels seen = " + backBlack + " (" + GRID + "x" + GRID
                        + " grid on sand and water, every frame), frames with a placeholder = " + backPlaceholderFrames
                        + ", stored pieces " + terrain.storedCount() + " (MAX_PIECES " + Terrain.maxPieces() + ")");
                // The first part of the same walk again, with the old painting.
                Terrain.paintOnCallingThread = true;
                beginWalk(zone, player);
                next(Step.SYNC_WALK, updatesInZone);
            }
        }

        // The way tile nearest half way whose view (camera on it, as the zone puts it) shows
        // sand, rock and water, or half way itself if none does.
        private int chooseShotTile(ZoneMap map) {
            int best = stopAt / 2;
            int bestDistance = Integer.MAX_VALUE;
            for (int i = 0; i <= stopAt; i++) {
                int[] view = viewAt(map, i);
                int distance = Math.abs(i - stopAt / 2);
                if (distance < bestDistance && showsAllGrounds(view[0], view[1])) {
                    best = i;
                    bestDistance = distance;
                }
            }
            // Why the shot is not at half way: what the views there show.
            StringBuilder line = new StringBuilder("ground_walk: views around half way (way tile: sand/rock/water "
                    + "points of the " + GRID + "x" + GRID + " grid; the shot needs " + MIN_POINTS[0] + "/" + MIN_POINTS[1]
                    + "/" + MIN_POINTS[2] + "; chosen "
                    + best + ", " + Math.abs(best - stopAt / 2) + " tiles from half way " + stopAt / 2 + "):");
            for (int i = Math.max(0, stopAt / 2 - 60); i <= Math.min(stopAt, stopAt / 2 + 60); i += 10) {
                int[] view = viewAt(map, i);
                int[] seen = groundPoints(view[0], view[1]);
                line.append(' ').append(i).append(": ").append(seen[0]).append('/').append(seen[1])
                        .append('/').append(seen[2]).append(';');
            }
            FrameCapture.note(line.toString());
            return best;
        }

        // The camera's top left corner when the player stands on way tile i (clamped to the map).
        private int[] viewAt(ZoneMap map, int i) {
            int tileSize = map.getTileSize();
            double x = (way.get(i).x + 0.5) * tileSize;
            double y = (way.get(i).y + 0.5) * tileSize;
            int left = (int) Math.max(0, Math.min(Math.round(x) - Engine.Config.GAME_WIDTH / 2,
                    map.getWorldWidth() - Engine.Config.GAME_WIDTH));
            int top = (int) Math.max(0, Math.min(Math.round(y) - Engine.Config.GAME_HEIGHT / 2,
                    map.getWorldHeight() - Engine.Config.GAME_HEIGHT));
            return new int[]{left, top};
        }

        // Points of a screen grid with this camera that must be sand, rock and water. The
        // middle of the beach shows only a thin rock edge, so a few rock points are enough;
        // the sea needs more, or it only shows in a corner behind the HUD.
        private static final int[] MIN_POINTS = {10, 3, 10};

        private boolean showsAllGrounds(int x, int y) {
            int[] seen = groundPoints(x, y);
            return seen[0] >= MIN_POINTS[0] && seen[1] >= MIN_POINTS[1] && seen[2] >= MIN_POINTS[2];
        }

        // Points of a screen grid with this camera that are mostly sand, rock and water.
        private int[] groundPoints(int x, int y) {
            int[] seen = new int[3];
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    double[] shares = terrain.sharesAt(x + (column + 0.5) * Engine.Config.GAME_WIDTH / GRID,
                            y + (row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    for (int kind = 0; kind < 3; kind++) {
                        seen[kind] += shares[kind] > 0.8 ? 1 : 0;
                    }
                }
            }
            return seen;
        }

        // Black (or missing) points of a screen grid where the ground is sand or water, as the
        // frame with that camera drew them: {black, checked}.
        private int[] blackOnSandAndWater(int x, int y) {
            int black = 0;
            int checked = 0;
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    int worldX = x + (int) ((column + 0.5) * Engine.Config.GAME_WIDTH / GRID);
                    int worldY = y + (int) ((row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    if (terrain.sharesAt(worldX, worldY)[1] > 0.5) {
                        continue;
                    }
                    checked++;
                    int colour = terrain.shownColourAt(worldX, worldY);
                    if (colour <= 0) {
                        black++;
                    }
                }
            }
            return new int[]{black, checked};
        }

        // Three pieces (all sand, some rock, some water) painted by the painter on a ground
        // the zone doesn't draw, compared pixel by pixel with the same pieces painted directly.
        private void samePixels(ExileGame game, int updates) {
            if (updates == 1) {
                ZoneMap map = game.getCurrentZone().getInstance().getMap();
                check = Terrain.loadSeparate(CHECK_NAME, map);
                choosePieces(map, game.getPlayer());
                for (int[] piece : chosen) {
                    check.request(piece[0], piece[1]);
                }
                return;
            }
            boolean ready = true;
            for (int[] piece : chosen) {
                ready &= check.storedPiece(piece[0], piece[1]) != null;
            }
            if (!ready && System.currentTimeMillis() - stepStartMillis < 5000) {
                return;
            }
            FrameCapture.note("pixel check: waited " + (updates - 1) + " updates for the painter, all stored = " + ready
                    + ", painted by the painter " + check.paintedByPainter.get() + ", on the calling thread "
                    + check.paintedOnCallingThread.get());
            for (int i = 0; i < chosen.length; i++) {
                int column = chosen[i][0];
                int row = chosen[i][1];
                java.awt.image.BufferedImage stored = check.storedPiece(column, row);
                java.awt.image.BufferedImage direct = check.paintForCheck(column, row);
                int size = Terrain.pieceSize();
                boolean identical = stored != null
                        && java.util.Arrays.equals(stored.getRGB(0, 0, size, size, null, 0, size),
                        direct.getRGB(0, 0, size, size, null, 0, size));
                FrameCapture.note("piece " + column + "," + row + " (" + chosenKinds[i] + ") identical = " + identical);
            }
            next(Step.RELEASE, stepStart + updates);
        }

        // The pieces nearest the player that are all sand, have the most rock, have the most water.
        private void choosePieces(ZoneMap map, Player player) {
            int size = Terrain.pieceSize();
            int columns = map.getWorldWidth() / size;
            int rows = map.getWorldHeight() / size;
            chosen = new int[3][];
            chosenKinds = new String[]{"sand", "rock", "water"};
            double[] bestDistance = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    double sand = 1;
                    double rock = 0;
                    double water = 0;
                    for (int y = 0; y < 8; y++) {
                        for (int x = 0; x < 8; x++) {
                            double[] shares = check.sharesAt(column * size + x * 32 + 16, row * size + y * 32 + 16);
                            sand = Math.min(sand, shares[0]);
                            rock = Math.max(rock, shares[1]);
                            water = Math.max(water, shares[2]);
                        }
                    }
                    boolean[] kinds = {sand >= 0.99, rock >= 0.9 && water < 0.1, water >= 0.9 && rock < 0.1};
                    double distance = Math.hypot((column + 0.5) * size - player.getFeetX(),
                            (row + 0.5) * size - player.getFeetY());
                    for (int kind = 0; kind < 3; kind++) {
                        if (kinds[kind] && distance < bestDistance[kind]) {
                            bestDistance[kind] = distance;
                            chosen[kind] = new int[]{column, row};
                        }
                    }
                }
            }
        }

        // A ground with many pieces waiting is released while the painter works on one of
        // them: the painter stops that piece half way and paints nothing more for it.
        private void release(ExileGame game, ZoneScene zone, int updates) {
            if (updates == 1) {
                Player player = game.getPlayer();
                int size = Terrain.pieceSize();
                int column = (int) (player.getFeetX() / size);
                int row = (int) (player.getFeetY() / size);
                for (int r = Math.max(0, row - 5); r <= row + 5; r++) {
                    for (int c = Math.max(0, column - 5); c <= column + 5; c++) {
                        check.request(c, r);
                    }
                }
                stepStartMillis = System.currentTimeMillis();
            } else if (!released && (paintingHalfWay() || System.currentTimeMillis() - stepStartMillis >= 2000)) {
                // Released while the painter is in the middle of a piece.
                int queued = check.queueLength();
                int rowsBefore = check.rowsPainted.get();
                Terrain.release(CHECK_NAME);
                released = true;
                paintedAtRelease = check.paintedByPainter.get();
                rowsAtRelease = check.rowsPainted.get();
                stepStartMillis = System.currentTimeMillis();
                FrameCapture.note("release: queue before release = " + queued + ", pieces painted so far "
                        + paintedAtRelease + ", the piece being painted was " + (rowsBefore % Terrain.pieceSize())
                        + " rows of " + Terrain.pieceSize() + " in, queue right after release = " + check.queueLength());
            } else if (released && System.currentTimeMillis() - stepStartMillis >= RELEASE_WAIT_MILLIS) {
                int rowsAfter = check.rowsPainted.get() - rowsAtRelease;
                FrameCapture.note("queue after release = " + check.queueLength());
                FrameCapture.note("painted after release = " + (check.paintedByPainter.get() - paintedAtRelease)
                        + " (over " + (System.currentTimeMillis() - stepStartMillis) + " ms)");
                FrameCapture.note("release: rows painted after release = " + rowsAfter + " (at most the row in "
                        + "progress), pieces stopped half way = " + check.stoppedWhilePainting.get()
                        + ", stopped within one row = " + (rowsAfter <= 1));
                FrameCapture.note("release: the zone's own ground still loaded = "
                        + (Terrain.load(zone.getInstance().getMap()) == terrain) + ", painter thread is a daemon = "
                        + painterIsDaemon());
                FrameCapture.note("ground_walk: last step done, painter thread daemon = " + painterIsDaemon()
                        + ", live threads that are not daemons: " + liveUserThreads() + "; scenario ends");
                game.stop();
            }
        }

        // True while the painter is well inside a piece of the check ground (not between two).
        private boolean paintingHalfWay() {
            int rowsIn = check.rowsPainted.get() % Terrain.pieceSize();
            return check.paintedByPainter.get() > 0 && rowsIn >= 16 && rowsIn <= Terrain.pieceSize() - 16;
        }

        // Names of the live threads that would keep the program running.
        private static String liveUserThreads() {
            java.util.List<String> names = new java.util.ArrayList<>();
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.isAlive() && !thread.isDaemon()) {
                    names.add(thread.getName());
                }
            }
            java.util.Collections.sort(names);
            return names.toString();
        }

        private static boolean painterIsDaemon() {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.getName().equals("terrain-painter")) {
                    return thread.isDaemon();
                }
            }
            return false;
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

    // buff_icons, then the older flask and death scenarios in the same run, so the notes show
    // each still reaches its stop without an exception (Sequence notes "done: exceptions = 0").
    private static CaptureScenario buffIconsThenOlder() {
        return new Sequence(java.util.List.of("buff_icons", "flask_charges", "flask_list", "close_windows",
                        "death_screen"),
                java.util.List.of(BuffIcons::new, FlaskChargesByRarity::new, FlaskList::new, CloseWindows::new,
                        DeathScreen::new));
    }

    // Between two scenarios of a sequence: closes the inventory a scenario left open (flask_list
    // does), takes the earlier kills' loot off the ground and moves the mouse onto open ground,
    // so the next one starts as in a run of its own.
    private static class CloseWindows implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone == 1) {
                game.getMouse().placeAt(300, 300);
                // The loot of the earlier parts' kills: a run of its own has none on the ground.
                for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                    zone.getInstance().removeGroundItemNow(item);
                }
                if (zone.isInventoryOpen()) {
                    game.getGamePad().press(KeyEvent.VK_I);
                }
            } else if (updatesInZone == 2) {
                game.getGamePad().release(KeyEvent.VK_I);
            } else if (updatesInZone == 4) {
                FrameCapture.note("close_windows: inventory open = " + zone.isInventoryOpen() + ", mouse at "
                        + game.getMouse().getX() + "," + game.getMouse().getY() + ", items on the ground "
                        + zone.getInstance().getGroundItems().size());
                game.stop();
            }
        }
    }

    // quest_journal_panel (spec 024) on a new game with the real kit, then, in the same run,
    // the older scenarios AC8 names, each with an "AC8 regression" line in the notes when it
    // ends: exile_gem_drop and large_chest_open (real kit; the run uses large_chest_open's
    // clock-driven cache, as its own run does), then zone_start, ui_kit_panel (now on Y),
    // npc_menu, death_screen and attack_click with the testing kit given first, as their own
    // runs start. Frames run without waiting so the whole run fits the capture's 90 s (frame
    // times never included the wait); the journal's own part runs at the normal pace, so its
    // pictures show the real FPS.
    private static CaptureScenario questJournalThenOlder() {
        FrameCapture.allowFrames(40_000);
        LargeChestOpen chest = new LargeChestOpen();
        return new Sequence(java.util.List.of("quest_journal_panel", "exile_gem_drop", "large_chest_open", "zone_start",
                "ui_kit_panel", "npc_menu", "death_screen", "attack_click"),
                java.util.List.of(QuestJournalShots::new, () -> new FreshStart(new ExileGemDrop(), false, false),
                        () -> new FreshStart(chest, false, true), () -> new FreshStart(new ZoneStart(), true, true),
                        () -> new FreshStart(new UiKitPanelShot(), false, true),
                        () -> new FreshStart(new NpcMenu(), false, true),
                        () -> new FreshStart(new DeathScreen(), false, true),
                        () -> new FreshStart(new AttackClick(), false, true)),
                chest.makeInstanceCache()).startingWithRealKit().withRegressionLines();
    }

    // A part of a sequence started as in a run of its own: the windows an earlier part left
    // open (the UI kit test panel, the journal, the talk window) are closed first; with
    // clearGround the earlier parts' loot is taken off the ground (a run of its own has none;
    // exile_gem_drop keeps it, it needs the new game's club lying there); for a part whose own
    // run starts with the testing kit, the kit is given (StartingKit.giveTesting, the J key).
    // From the first of these parts on, frames run without waiting.
    private static class FreshStart implements CaptureScenario {
        private final CaptureScenario part;
        private final boolean giveTestingKit;
        private final boolean clearGround;
        private boolean started;

        FreshStart(CaptureScenario part, boolean giveTestingKit, boolean clearGround) {
            this.part = part;
            this.giveTestingKit = giveTestingKit;
            this.clearGround = clearGround;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (!started && zone != null) {
                started = true;
                FrameCapture.setUnpaced(true);
                zone.getUiKitPanel().close();
                zone.getJournalPanel().close();
                zone.getTalkPanel().close();
                if (clearGround) {
                    for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                        zone.getInstance().removeGroundItemNow(item);
                    }
                }
                if (giveTestingKit) {
                    StartingKit.giveTesting(game.getPlayer());
                    game.getPlayer().refreshSkills();
                    FrameCapture.note("(testing kit given: the next scenarios' own runs start with it)");
                }
            }
            part.update(game, updatesInZone);
        }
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
    // The older scenarios first, in the same run, so their notes (exceptions, zone_start's
    // frame time) and pictures sit next to ground_walk's: safe_changes, zone_start,
    // monster_packs, cooldown_in_game and free_zone_resources (on its fake-clock cache, as in
    // its own run), back to the Strand, life_bars, minimap_explored, then ground_walk. All
    // of it fits the capture's 90 s only with frames run without waiting (each update still
    // moves the world by the same amount; frame times never included the wait).
    private static CaptureScenario olderThenGroundWalk() {
        FrameCapture.allowFrames(40_000);
        FrameCapture.setUnpaced(true);
        FreeZoneResources free = new FreeZoneResources();
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game",
                "free_zone_resources", "back_to_the_strand", "life_bars", "minimap_explored", "ground_walk"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new, () -> free,
                        BackToStrand::new, LifeBars::new, MinimapExplored::new, GroundWalk::new),
                free.makeInstanceCache());
    }

    // free_zone_resources ends on a blank screen: enters the Strand again for the next part.
    private static class BackToStrand implements CaptureScenario {
        private boolean travelled;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null && !travelled) {
                travelled = true;
                game.travelTo("1_1_1");
            } else if (zone != null && updatesInZone >= 5) {
                FrameCapture.note("back in " + zone.getInstance().getArea().getName());
                game.stop();
            }
        }
    }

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

    // Hillock's numbers from the tables and his sword phase. Hillocks of level 1 and 3 are
    // built outside the zone's list and logged, 1000 hits rolled. Then the zone's own Hillock
    // and the monsters near the player are taken away and a new Hillock is put 300 px right
    // of the player (who stands still and gets his life back after each blow) at 55% life:
    // 6 swings timed, life to 45% (the extract), 3 test hits in its first second, the end of
    // the extract, 6 sword swings timed, below half life again (no second extract), the kill.
    private static class HillockValues implements CaptureScenario {
        private static final int SET_UP = 30;
        private static final int SWINGS = 6;
        private static final double CLEAR_AROUND = 1300;
        private static final double TEST_HIT = 20;
        private static final int HITS_FROM = 15;
        private static final int GIVE_UP = 3000;

        private enum Phase { BEFORE, SWINGS_BEFORE, WAIT_EXTRACT, EXTRACT, WAIT_SWORD, SWINGS_AFTER, AGAIN, KILL, DONE }

        private Phase phase = Phase.BEFORE;
        private Hillock hillock;
        private int phaseStart;
        private Creature.State lastState;
        private int lastStateUpdates;
        private final java.util.List<Integer> swingStarts = new java.util.ArrayList<>();
        private double lifeBeforeHits;
        private int ignoredBeforeHits;
        private int extractStart;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone < SET_UP) {
                return;
            }
            if (updatesInZone == SET_UP) {
                noteBuilt(1, 316, 8.57, 165);
                noteBuilt(3, 445, 10.58, -1);
                noteRolls();
                setUp(zone, player);
                phaseStart = updatesInZone;
                return;
            }
            // The player stands still and can't die: his life comes back after each blow.
            if (player.getLife() < player.getMaximumLife()) {
                player.respawn(player.getFeetX(), player.getFeetY());
            }
            boolean swingStarted = hillock.getState() == Creature.State.ATTACK
                    && (lastState != Creature.State.ATTACK || hillock.getStateUpdates() < lastStateUpdates);
            lastState = hillock.getState();
            lastStateUpdates = hillock.getStateUpdates();
            int inPhase = updatesInZone - phaseStart;
            if (updatesInZone > GIVE_UP && phase != Phase.DONE) {
                FrameCapture.note("hillock_values: gave up in phase " + phase + " at update " + updatesInZone + "  <-- WRONG");
                phase = Phase.DONE;
                game.stop();
                return;
            }
            switch (phase) {
                case BEFORE -> {
                    if (inPhase == 10) {
                        FrameCapture.request("hillock_before");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_before: life %.1f / %.0f (%.1f%%), %.0f px from the player, state %s, sword %b",
                                hillock.getLife(), hillock.getMaximumLife(), 100 * hillock.getLife() / hillock.getMaximumLife(),
                                distance(hillock, player), hillock.getState(), hillock.hasSword()));
                        noteBar(zone, "hillock_before");
                        next(Phase.SWINGS_BEFORE, updatesInZone);
                    }
                }
                case SWINGS_BEFORE -> {
                    if (swingStarted) {
                        swingStarts.add(updatesInZone);
                    }
                    // 7 starts give 6 intervals; his life is lowered between two swings.
                    if (swingStarts.size() > SWINGS && hillock.getState() != Creature.State.ATTACK) {
                        noteIntervals("before the sword (unarmed)", 1650);
                        setLife(hillock, hillock.getMaximumLife() * 0.45);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: life lowered to %.1f / %.0f (45%%)", hillock.getLife(), hillock.getMaximumLife()));
                        next(Phase.WAIT_EXTRACT, updatesInZone);
                    }
                }
                case WAIT_EXTRACT -> {
                    if (hillock.isExtracting()) {
                        extractStart = updatesInZone;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: extract started %d updates after the life was lowered; life when it starts "
                                        + "%.1f / %.0f (%.1f%%, <= 50%% = %b)", inPhase, hillock.getLife(), hillock.getMaximumLife(),
                                100 * hillock.getLife() / hillock.getMaximumLife(),
                                hillock.getLife() <= hillock.getMaximumLife() * 0.5));
                        lifeBeforeHits = hillock.getLife();
                        ignoredBeforeHits = hillock.getHitsIgnored();
                        next(Phase.EXTRACT, updatesInZone);
                    }
                }
                case EXTRACT -> {
                    if (inPhase >= HITS_FROM && inPhase < HITS_FROM + 3) {
                        zone.strike(hillock, Damage.physical(TEST_HIT));
                    }
                    if (inPhase == HITS_FROM + 2) {
                        double taken = lifeBeforeHits - hillock.getLife();
                        int ignored = hillock.getHitsIgnored() - ignoredBeforeHits;
                        FrameCapture.request("hillock_extract");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_extract: 3 test hits of %.0f at updates %d-%d of the extract (first %d updates = 1 s"
                                        + " unhurtable): damage taken during the first second of the extract = %.1f; hits ignored = %d;"
                                        + " life %.1f / %.0f; still extracting %b, state %s (the game draws no damage numbers)",
                                TEST_HIT, HITS_FROM, HITS_FROM + 2, 60, taken, ignored, hillock.getLife(),
                                hillock.getMaximumLife(), hillock.isExtracting(), hillock.getState()));
                        noteBar(zone, "hillock_extract");
                        next(Phase.WAIT_SWORD, updatesInZone);
                    }
                }
                case WAIT_SWORD -> {
                    if (hillock.getStateUpdates() == 61 && hillock.isExtracting()) {
                        FrameCapture.note("hillock_values: 1 s into the extract, unhurtable now = " + hillock.isUnhurtable());
                    }
                    if (hillock.hasSword()) {
                        FrameCapture.request("hillock_after");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_after: extract over after %d updates (%.0f ms, CastTime 3000); life right after the "
                                        + "extract = %.1f / %.0f (%.0f%%), sword %b, state %s",
                                updatesInZone - extractStart, (updatesInZone - extractStart) * 1000.0 / 60, hillock.getLife(),
                                hillock.getMaximumLife(), 100 * hillock.getLife() / hillock.getMaximumLife(),
                                hillock.hasSword(), hillock.getState()));
                        noteBar(zone, "hillock_after");
                        swingStarts.clear();
                        next(Phase.SWINGS_AFTER, updatesInZone);
                    }
                }
                case SWINGS_AFTER -> {
                    if (swingStarted) {
                        swingStarts.add(updatesInZone);
                    }
                    if (swingStarts.size() > SWINGS && hillock.getState() != Creature.State.ATTACK) {
                        noteIntervals("with the sword", 1320);
                        setLife(hillock, hillock.getMaximumLife() * 0.4);
                        next(Phase.AGAIN, updatesInZone);
                    }
                }
                case AGAIN -> {
                    if (inPhase == 60) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: life lowered to %.1f / %.0f (40%%) after the sword, 60 updates later: "
                                        + "extracts = %d (expected 1), extracting now %b, state %s",
                                hillock.getLife(), hillock.getMaximumLife(), hillock.getExtracts(), hillock.isExtracting(),
                                hillock.getState()));
                        next(Phase.KILL, updatesInZone);
                    }
                }
                case KILL -> {
                    long before = player.getExperience();
                    zone.strike(hillock, Damage.physical(1e6));
                    long gained = player.getExperience() - before;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "hillock_values: killed through the player's hit path, dead = %b; experience gained = %d "
                                    + "(player level %d before; Hillock's experience %.0f, expected 165)",
                            hillock.isDead(), gained, player.getLevel(), hillock.getExperience()));
                    phase = Phase.DONE;
                    game.stop();
                }
                default -> {
                }
            }
        }

        private void next(Phase phase, int updatesInZone) {
            this.phase = phase;
            phaseStart = updatesInZone;
        }

        // The zone's Hillock and the monsters near the player go; a new Hillock comes in view.
        private void setUp(ZoneScene zone, Player player) {
            AreaInstance instance = zone.getInstance();
            java.util.List<Monster> setAside = new java.util.ArrayList<>();
            for (Monster monster : instance.getMonsters()) {
                if (monster.isUnique() || distance(monster, player) < CLEAR_AROUND) {
                    setAside.add(monster);
                }
            }
            for (Monster monster : setAside) {
                instance.removeMonsterNow(monster);
            }
            hillock = new Hillock(player.getFeetX() + 300, player.getFeetY(), 7, instance.getArea().getLevel());
            zone.prepare(hillock);
            hillock.face(Engine.Facing.LEFT);
            instance.addMonsterNow(hillock);
            setLife(hillock, hillock.getMaximumLife() * 0.55);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock_values set-up: area %s level %d, %d monsters set aside (the zone's Hillock among them); "
                            + "Hillock placed 300 px right of the player, life set to %.1f / %.0f (55%%)",
                    instance.getArea().getName(), instance.getArea().getLevel(), setAside.size(), hillock.getLife(),
                    hillock.getMaximumLife()));
        }

        // AC1 / AC2: a Hillock of a level against the numbers the spec works out by hand.
        private void noteBuilt(int level, double expectedLife, double expectedMean, double expectedExperience) {
            Hillock built = new Hillock(0, 0, 1, level);
            MonsterStats stats = MonsterStats.unique("Hillock", level);
            MonsterStats.Level row = MonsterStats.level(level);
            MonsterStats.UniqueBonus bonus = MonsterStats.uniqueBonus();
            double mean = stats.meanHitAfterRarity();
            String experience = expectedExperience < 0 ? String.format(java.util.Locale.ROOT, "experience %.0f",
                    built.getExperience()) : String.format(java.util.Locale.ROOT, "experience %.0f (expected %.0f = 20 x 1.5 x 5.5) -> %b",
                    built.getExperience(), expectedExperience, built.getExperience() == expectedExperience);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock level %d: maximum life %.0f = round(%.0f x %.2f x %.2f = %.2f) (expected %.0f) -> %b; "
                            + "hit range %.3f to %.3f (rolled to a tenth %.1f to %.1f), mean %.3f = %.2f x %.2f x %.2f"
                            + " (expected %.2f) -> %b, spread +/- %.0f%%; %s; attack time %.0f ms (%d updates)",
                    level, built.getMaximumLife(), row.life(), stats.kind().lifePercent() / 100, 1 + bonus.lifeFinal() / 100,
                    stats.baseLife() * stats.lifeFactor(), expectedLife, built.getMaximumLife() == expectedLife,
                    stats.minHitAfterRarity(), stats.maxHitAfterRarity(),
                    MonsterStats.roundHit(stats.minHitAfterRarity()), MonsterStats.roundHit(stats.maxHitAfterRarity()),
                    mean, row.damage(), stats.kind().damagePercent() / 100, 1 + bonus.damageFinal() / 100,
                    expectedMean, Math.abs(mean - expectedMean) < 0.005, stats.kind().damageSpread(), experience,
                    built.getAttackRestUpdates() * 1000.0 / 60, built.getAttackRestUpdates()));
        }

        // AC3: 1000 hits of a level 1 Hillock, through the same roll as his blows.
        private void noteRolls() {
            Hillock built = new Hillock(0, 0, 11, 1);
            MonsterStats stats = MonsterStats.unique("Hillock", 1);
            double low = MonsterStats.roundHit(stats.minHitAfterRarity());
            double high = MonsterStats.roundHit(stats.maxHitAfterRarity());
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double total = 0;
            for (int i = 0; i < 1000; i++) {
                double hit = built.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
                total += hit;
            }
            double mean = total / 1000;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock level 1, 1000 rolled hits: lowest %.1f (>= low end %.1f) -> %b; highest %.1f (<= high end %.1f) -> %b;"
                            + " mean %.3f (within 0.15 of 8.57) -> %b",
                    lowest, low, lowest >= low, highest, high, highest <= high, mean, Math.abs(mean - 8.57) <= 0.15));
        }

        // AC5: the time from one swing start to the next.
        private void noteIntervals(String when, double expectedMillis) {
            StringBuilder list = new StringBuilder();
            double total = 0;
            for (int i = 1; i < swingStarts.size(); i++) {
                double millis = (swingStarts.get(i) - swingStarts.get(i - 1)) * 1000.0 / 60;
                total += millis;
                list.append(i == 1 ? "" : ", ").append(Math.round(millis));
            }
            double average = total / (swingStarts.size() - 1);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock swings %s: %d intervals [%s] ms, average %.1f ms (expected %.0f +/- 100) -> %b",
                    when, swingStarts.size() - 1, list, average, expectedMillis, Math.abs(average - expectedMillis) <= 100));
        }

        // How much of the boss bar is red in the shot.
        private void noteBar(ZoneScene zone, String shot) {
            int fill = zone.getHud().bossBarFill(hillock);
            int width = zone.getHud().bossBarWidth();
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: boss bar red part %d of %d px (%.1f%%)",
                    shot, fill, width, 100.0 * fill / width));
        }

        private static double distance(Monster monster, Player player) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // Takes life away down to a value, without the flinch a big hit plays.
        private static void setLife(Monster monster, double life) {
            monster.takeDamage(monster.getLife() - life);
            monster.setState(Creature.State.IDLE);
        }
    }

    // What the death scenarios share: killing the player through the hit path monsters use,
    // waiting for the end of the death animation, and clicking a death panel button.
    private abstract static class DeathScenario implements CaptureScenario {
        // Safety stop for a step that never comes.
        private static final int GIVE_UP = 4000;
        // A step happens at this update (relative to the scenario's start), or -1.
        protected int stepAt = -1;
        protected int step;
        protected double lifeBefore;
        protected double manaBefore;
        protected long experienceBefore;

        protected abstract void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone);

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone > GIVE_UP) {
                FrameCapture.note("gave up at step " + step + "  <-- WRONG");
                game.stop();
                return;
            }
            run(game, zone, game.getPlayer(), updatesInZone);
        }

        protected void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }

        protected void noteBefore(String shot, Player player) {
            lifeBefore = player.getLife();
            manaBefore = player.getMana();
            experienceBefore = player.getExperience();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: before death: life %.1f / %d, mana %.1f / %d, experience %d, level %d",
                    shot, lifeBefore, player.getMaximumLife(), manaBefore, player.getMaximumMana(), experienceBefore,
                    player.getLevel()));
        }

        // A blow as big as the life left, through Player.takeHit (the path monster blows take).
        protected void kill(String shot, Player player) {
            player.takeHit(Damage.physical(player.getLife()));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: at death: life %.1f / %d, mana %.1f / %d, dead = %b, state %s, experience %d",
                    shot, player.getLife(), player.getMaximumLife(), player.getMana(), player.getMaximumMana(),
                    player.isDead(), player.getState(), player.getExperience()));
        }

        // True once the body lies still (the death animation has played to its end).
        protected static boolean deathAnimationOver(Player player) {
            return player.isDead() && player.getStateUpdates() >= player.getStateDuration(Creature.State.DEATH);
        }

        protected static java.awt.Point centre(java.awt.Rectangle box) {
            return new java.awt.Point((int) box.getCenterX(), (int) box.getCenterY());
        }

        protected static double fromSpawn(ZoneScene zone, Player player) {
            ZoneMap map = zone.getInstance().getMap();
            return Math.hypot(player.getFeetX() - map.getSpawnX(), player.getFeetY() - map.getSpawnY());
        }

        // A walkable tile centre about this far from a point.
        protected static java.awt.Point tileAbout(ZoneMap map, double x, double y, double distance) {
            java.awt.Point best = null;
            double bestScore = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                double score = Math.abs(Math.hypot(map.centerX(tile) - x, map.centerY(tile) - y) - distance);
                if (score < bestScore) {
                    bestScore = score;
                    best = tile;
                }
            }
            return best;
        }

        // The living monster nearest the player and where it stands, for the notes.
        protected static String nearestMonster(ZoneScene zone, Player player) {
            Monster nearest = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isDead() && (nearest == null || distance(monster, player) < distance(nearest, player))) {
                    nearest = monster;
                }
            }
            return nearest == null ? "none" : String.format(java.util.Locale.ROOT, "%s at %.0f,%.0f",
                    nearest.getName(), nearest.getFeetX(), nearest.getFeetY());
        }

        protected static double distance(Monster monster, Player player) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // The monsters near the player don't notice it, so no blow changes the numbers.
        protected static void calmMonsters(ZoneScene zone) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isUnique()) {
                    monster.noticeRange = 0;
                }
            }
        }
    }

    // AC1-AC4, AC6: the death panel right after the death animation, then hovered, then
    // 10 s later still up, then clicks on the town button and on the panel's title.
    private static class DeathScreen extends DeathScenario {
        private static final String SHOT = "death_screen";
        private int deadAt;
        private double clickX;
        private double clickY;
        private int ignoredBefore;
        // Frame times (update + draw) in the 60 updates just before the death, dead with the
        // panel up, and in 60 updates just after the resurrection, at the same spot (the
        // spawn) with the same calm monsters around (AC8: the death screen must not cost
        // more than 1 ms a frame, and must leave nothing slower behind it).
        private final java.util.List<Double> alive = new java.util.ArrayList<>();
        private final java.util.List<Double> dead = new java.util.ArrayList<>();
        private final java.util.List<Double> aliveAfter = new java.util.ArrayList<>();
        private static final int WINDOW = 60;
        private static final int DEATH_UPDATE = 150;
        // Updates left out after the resurrection: its jump paints the ground once.
        private static final int SETTLE = 10;
        private double zoneStartMillis;
        private int zoneStartFrames;
        // The death screen's own work per frame, measured once the body lies still.
        private double darkeningMillis;
        private double panelMillis;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            if (step == 0 && updatesInZone >= 1 && updatesInZone <= 60) {
                // The older scenario zone_start's own measurement, taken the same way here.
                zoneStartMillis += game.getLastFrameMillis();
                zoneStartFrames++;
            }
            if (step == 0 && updatesInZone == 60) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: zone_start's measurement in this run (average frame time over updates 1-60, "
                                + "nothing of the death screen runs yet) = %.2f ms", zoneStartMillis / zoneStartFrames));
            }
            if (step == 0 && updatesInZone == 1) {
                calmMonsters(zone);
                game.getMouse().placeAt(1300, 750);
            } else if (step == 0 && updatesInZone >= DEATH_UPDATE - WINDOW && updatesInZone < DEATH_UPDATE) {
                alive.add(game.getLastFrameMillis());
            } else if (step == 4 && updatesInZone > stepAt - 480) {
                dead.add(game.getLastFrameMillis());
                if (dead.size() % 120 == 0 && dead.size() < 480) {
                    // So far, in case a slow run ends before the wait does.
                    FrameCapture.note(frameTimeSummary("death_screen: frame time dead so far", dead));
                }
            } else if (step == 13 && updatesInZone > stepAt - WINDOW) {
                aliveAfter.add(game.getLastFrameMillis());
            }
            if (step == 1 && deathAnimationOver(player)) {
                double[] cost = noteDeathDrawCost(zone, player);
                darkeningMillis = cost[0];
                panelMillis = cost[1];
            }
            if (step == 0 && updatesInZone == DEATH_UPDATE) {
                FrameCapture.note(frameTimeSummary("death_screen: frame time alive just before the death (updates "
                        + (DEATH_UPDATE - WINDOW) + "-" + (DEATH_UPDATE - 1) + ", at the spawn)", alive));
                noteBefore(SHOT, player);
                kill(SHOT, player);
                deadAt = updatesInZone;
                next(updatesInZone, 0);
            } else if (step == 1 && deathAnimationOver(player)) {
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: death animation over %d updates after the blow (its length %d updates), state %s; "
                                + "life orb %.1f / %d; panel shown = %b; town button %s, checkpoint button %s; "
                                + "chat line \"%s has been slain.\"; world darkened by 35%% (HUD not)",
                        SHOT, updatesInZone - deadAt, player.getStateDuration(Creature.State.DEATH), player.getState(),
                        player.getLife(), player.getMaximumLife(), player.isDead(), panel.getTownBox(),
                        panel.getCheckpointBox(), player.getName()));
                next(updatesInZone, 2);
            } else if (step == 2 && updatesInZone == stepAt) {
                // Moved after the first shot is drawn, so that one shows no hover.
                java.awt.Point over = centre(panel.getCheckpointBox());
                game.getMouse().placeAt(over.x, over.y);
                next(updatesInZone, 5);
            } else if (step == 3 && updatesInZone == stepAt) {
                FrameCapture.request("death_screen_hover");
                FrameCapture.note("death_screen_hover: mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + ", button under it " + panel.buttonAt(game.getMouse().getX(), game.getMouse().getY())
                        + " (hover look), the town button keeps its normal (greyed) look");
                next(updatesInZone, 600);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.note("death_screen: waited 600 updates (10 s): dead after 10 s = " + player.isDead()
                        + ", panel still open = " + player.isDead());
                FrameCapture.note(frameTimeSummary("death_screen: frame time dead, panel up (last 480 updates of the wait)", dead));
                java.awt.Point town = centre(panel.getTownBox());
                clickX = player.getFeetX();
                clickY = player.getFeetY();
                ignoredBefore = panel.getTownClicksIgnored();
                clickAt(game, town);
                next(updatesInZone, 1);
            } else if (step == 5 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 6 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: town click ignored = %b (clicks ignored %d -> %d, still dead %b); "
                                + "the click moved the player %.1f px, attack started = %b (state %s)",
                        panel.getTownClicksIgnored() == ignoredBefore + 1 && player.isDead(), ignoredBefore,
                        panel.getTownClicksIgnored(), player.isDead(),
                        Math.hypot(player.getFeetX() - clickX, player.getFeetY() - clickY),
                        player.getState() == Creature.State.ATTACK, player.getState()));
                // A click on the panel's title, then one on the world, held for a while.
                clickAt(game, new java.awt.Point(Engine.Config.GAME_WIDTH / 2, 230));
                next(updatesInZone, 10);
            } else if (step == 7 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 2);
            } else if (step == 8 && updatesInZone == stepAt) {
                clickAt(game, new java.awt.Point(500, 800));
                next(updatesInZone, 30);
            } else if (step == 9 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: after a click held 10 updates on the panel's title and one held 30 updates "
                                + "on the world: the player moved %.1f px, attack started = %b (state %s), still dead %b",
                        Math.hypot(player.getFeetX() - clickX, player.getFeetY() - clickY),
                        player.getState() == Creature.State.ATTACK, player.getState(), player.isDead()));
                next(updatesInZone, 2);
            } else if (step == 10 && updatesInZone == stepAt) {
                // Back to life, for the frame times after the death screen. The button was
                // released for two updates first, or this would not count as a new click.
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 11 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(1300, 750);
                next(updatesInZone, SETTLE);
            } else if (step == 12 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: Resurrect at Checkpoint clicked: alive again = %b, state %s, %.1f px from the "
                                + "spawn", !player.isDead(), player.getState(), fromSpawn(zone, player)));
                next(updatesInZone, WINDOW);
            } else if (step == 13 && updatesInZone == stepAt) {
                if (player.isDead()) {
                    FrameCapture.note("death_screen: the player is still dead, the alive-after frames are not alive  <-- WRONG");
                }
                FrameCapture.note(frameTimeSummary("death_screen: frame time alive just after Resurrect at Checkpoint ("
                        + WINDOW + " updates from " + SETTLE + " updates after the click, at the spawn as before the "
                        + "death)", aliveAfter));
                noteFrameTimes("average", average(alive), average(dead), average(aliveAfter));
                // The median is not moved by the odd very slow frame of a busy computer.
                noteFrameTimes("median", median(alive), median(dead), median(aliveAfter));
                double own = darkeningMillis + panelMillis;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: AC8 the dead frame's own work: darkening %.2f ms + panel and chat line %.2f ms "
                                + "= %.2f ms (under 1 ms = %b)", darkeningMillis, panelMillis, own, own < 1));
                game.stop();
            }
        }

        // Alive before, dead, alive after, and the deltas between dead and each alive window
        // that brackets it, then between the two alive windows (a cost the death screen
        // would leave behind).
        private static void noteFrameTimes(String kind, double before, double whileDead, double after) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "death_screen: AC8 frame times (%s): alive before the death %.2f ms; dead with the panel up "
                            + "%.2f ms; alive after the resurrection %.2f ms",
                    kind, before, whileDead, after));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "death_screen: AC8 deltas (%s): dead - alive before %+.2f ms (within 1 ms = %b); dead - alive "
                            + "after %+.2f ms (within 1 ms = %b); alive after - alive before %+.2f ms (within 1 ms = %b)"
                            + " (within 1 ms = not slower by more than 1 ms)",
                    kind, whileDead - before, whileDead - before <= 1, whileDead - after, whileDead - after <= 1,
                    after - before, after - before <= 1));
        }

        private static double average(java.util.List<Double> values) {
            double total = 0;
            for (double value : values) {
                total += value;
            }
            return total / Math.max(1, values.size());
        }

        private static double median(java.util.List<Double> values) {
            java.util.List<Double> sorted = new java.util.ArrayList<>(values);
            java.util.Collections.sort(sorted);
            return percentile(sorted, 50);
        }
    }

    // The death screen's own drawing work on a spare screen-sized picture made like the
    // game's: the darkening and the panel with its chat line, each averaged over 30 draws.
    // Returns the two times (ms) too.
    private static double[] noteDeathDrawCost(ZoneScene zone, Player player) {
        int runs = 30;
        java.awt.image.BufferedImage screen = Engine.ImageLoader.createCompatibleImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.Transparency.OPAQUE);
        java.awt.Graphics2D graphics = screen.createGraphics();
        graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        Engine.Canvas canvas = new Engine.Canvas(graphics, screen);
        DeathPanel panel = zone.getDeathPanel();
        panel.drawDarkening(canvas);
        long start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            panel.drawDarkening(canvas);
        }
        double darkening = (System.nanoTime() - start) / 1e6 / runs;
        start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            panel.draw(canvas, player.getName(), 0, 0, false);
        }
        double panelOnly = (System.nanoTime() - start) / 1e6 / runs;
        graphics.dispose();
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "death_screen: draw time of the death screen's own work (average of %d draws on a %dx%d picture of "
                        + "type %d, 1 = plain RGB): darkening %.2f ms; panel and chat line %.2f ms",
                runs, screen.getWidth(), screen.getHeight(), screen.getType(), darkening, panelOnly));
        return new double[] {darkening, panelOnly};
    }

    // AC5: the player 600 px from the spawn dies, then "Resurrect at Checkpoint" is clicked.
    private static class DeathCheckpoint extends DeathScenario {
        private static final String SHOT = "death_checkpoint";
        private int chargesBefore;
        private String monsterAtDeath;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            Item flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
            if (step == 0 && updatesInZone == 30) {
                calmMonsters(zone);
                ZoneMap map = zone.getInstance().getMap();
                java.awt.Point tile = tileAbout(map, map.getSpawnX(), map.getSpawnY(), 600);
                player.placeAt(map.centerX(tile), map.centerY(tile));
                paintGroundAround(zone, player);
                game.getMouse().placeAt(1300, 750);
                next(updatesInZone, 10);
            } else if (step == 1 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: player moved to %.0f,%.0f, %.1f px from the spawn",
                        SHOT, player.getFeetX(), player.getFeetY(), fromSpawn(zone, player)));
                noteBefore(SHOT, player);
                chargesBefore = flask == null ? -1 : flask.getCharges();
                kill(SHOT, player);
                monsterAtDeath = nearestMonster(zone, player);
                next(updatesInZone, 0);
            } else if (step == 2 && deathAnimationOver(player)) {
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 3 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.request(SHOT);
                long experienceAfter = player.getExperience();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after the click: panel gone = %b, state %s; life %.1f / %d (max = %b), mana %.1f / %d (max = %b)",
                        SHOT, !player.isDead(), player.getState(), player.getLife(), player.getMaximumLife(),
                        player.getLife() == player.getMaximumLife(), player.getMana(), player.getMaximumMana(),
                        player.getMana() == player.getMaximumMana()));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: life before death %.1f, at death 0, after %.1f; mana before %.1f, after %.1f",
                        SHOT, lifeBefore, player.getLife(), manaBefore, player.getMana()));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player at %.1f,%.1f, distance from the spawn point %.1f px (<= 5 = %b)",
                        SHOT, player.getFeetX(), player.getFeetY(), fromSpawn(zone, player), fromSpawn(zone, player) <= 5));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: experience before %d, after %d, xp lost = %d; flask 1 charges before %d, after %d",
                        SHOT, experienceBefore, experienceAfter, experienceBefore - experienceAfter, chargesBefore,
                        flask == null ? -1 : flask.getCharges()));
                FrameCapture.note(SHOT + ": nearest monster at the death " + monsterAtDeath + ", now "
                        + nearestMonsterTo(zone, monsterAtDeath));
                next(updatesInZone, ALIVE_WINDOW);
            } else if (step == 5) {
                aliveAfter.add(game.getLastFrameMillis());
                if (updatesInZone == stepAt) {
                    // To set beside death_screen's window after its resurrection.
                    FrameCapture.note(frameTimeSummary(SHOT + ": frame time alive after Resurrect at Checkpoint ("
                            + ALIVE_WINDOW + " updates from 10 updates after the click, at the spawn)", aliveAfter));
                    game.stop();
                }
            }
        }

        private static final int ALIVE_WINDOW = 60;
        private final java.util.List<Double> aliveAfter = new java.util.ArrayList<>();

        // The same monster as noted at the death, if still there (monsters stay where they are).
        private static String nearestMonsterTo(ZoneScene zone, String noted) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                String text = String.format(java.util.Locale.ROOT, "%s at %.0f,%.0f",
                        monster.getName(), monster.getFeetX(), monster.getFeetY());
                if (text.equals(noted)) {
                    return text + " (same place)";
                }
            }
            return "not at the same place";
        }
    }

    // AC7: the player fights the zone's Hillock down to half life, then dies: Hillock heals
    // to full and his bar shows full under the death panel.
    private static class DeathBossHeal extends DeathScenario {
        private static final String SHOT = "death_boss_heal";
        // Each strike takes this share of his maximum life (under his flinch share of 40%).
        private static final double STRIKE = 0.1;
        private static final int STRIKE_EVERY = 10;
        private Hillock hillock;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            if (step == 0 && updatesInZone == 30) {
                for (Monster monster : zone.getInstance().getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillock = found;
                    }
                }
                calmMonsters(zone);
                ZoneMap map = zone.getInstance().getMap();
                java.awt.Point tile = tileAbout(map, hillock.getFeetX(), hillock.getFeetY(), 300);
                player.placeAt(map.centerX(tile), map.centerY(tile));
                paintGroundAround(zone, player);
                game.getMouse().placeAt(1300, 750);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player placed %.0f px from the zone's Hillock (life %.1f / %.0f)",
                        SHOT, distance(hillock, player), hillock.getLife(), hillock.getMaximumLife()));
                next(updatesInZone, STRIKE_EVERY);
            } else if (step == 1 && updatesInZone == stepAt) {
                // The player's hits, through the zone's hit path.
                zone.strike(hillock, Damage.physical(hillock.getMaximumLife() * STRIKE));
                stepAt = updatesInZone + STRIKE_EVERY;
                if (hillock.getLife() <= hillock.getMaximumLife() * 0.5) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Hillock at the moment of death %.1f / %.0f (%.1f%%, < maximum = %b), sword %b, "
                                    + "%.0f px from the player",
                            SHOT, hillock.getLife(), hillock.getMaximumLife(),
                            100 * hillock.getLife() / hillock.getMaximumLife(),
                            hillock.getLife() < hillock.getMaximumLife(), hillock.hasSword(), distance(hillock, player)));
                    noteBefore(SHOT, player);
                    kill(SHOT, player);
                    next(updatesInZone, 0);
                }
            } else if (step == 2 && deathAnimationOver(player)) {
                FrameCapture.request(SHOT);
                int fill = zone.getHud().bossBarFill(hillock);
                int width = zone.getHud().bossBarWidth();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after the death: Hillock %.1f / %.0f (= maximum %b), sword %b, extracting %b; "
                                + "boss bar red part %d of %d px",
                        SHOT, hillock.getLife(), hillock.getMaximumLife(), hillock.getLife() == hillock.getMaximumLife(),
                        hillock.hasSword(), hillock.isExtracting(), fill, width));
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 3 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after Resurrect at Checkpoint: player dead %b, %.1f px from the spawn; Hillock %.1f / %.0f "
                                + "(= maximum %b), still at %.0f,%.0f",
                        SHOT, player.isDead(), fromSpawn(zone, player), hillock.getLife(), hillock.getMaximumLife(),
                        hillock.getLife() == hillock.getMaximumLife(), hillock.getFeetX(), hillock.getFeetY()));
                game.stop();
            }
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
        // The kit the game starts with (the first part's choice; a later part needing the
        // other kit gets a step that gives it).
        private boolean testingKit = true;
        // True: every part after the first also writes "AC8 regression <name>: ran to the
        // end, no exception" when it ends (a feature's scenario re-running the older ones).
        private boolean regressionLines;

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

        Sequence startingWithRealKit() {
            testingKit = false;
            return this;
        }

        Sequence withRegressionLines() {
            regressionLines = true;
            return this;
        }

        @Override
        public boolean startsWithTestingKit() {
            return testingKit;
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
            } catch (RuntimeException e) {
                // Shown in the notes; the run still ends on it, as it would without a sequence.
                FrameCapture.note("=== " + names.get(index) + " threw " + e + " ===");
                throw e;
            } finally {
                inPart = false;
            }
        }

        @Override
        public boolean takeStop() {
            // Only a part's own stop goes on; the safety stop or Escape still end the run.
            if (!inPart) {
                return false;
            }
            // Any exception in a part would have ended the run before its own stop.
            FrameCapture.note("=== " + names.get(index) + " done: exceptions = 0 ===");
            if (regressionLines && index > 0) {
                FrameCapture.note("AC8 regression " + names.get(index) + ": ran to the end, no exception");
            }
            if (index == parts.size() - 1) {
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
                unitScript(instance, game.getPlayer());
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
        private void unitScript(AreaInstance instance, Player player) {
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
            ZoneMap map = instance.getMap();
            double x = instance.getPlayerX();
            double y = instance.getPlayerY();
            Monster target = new Monster(x + 20, y, 1);
            effects.addProjectile(x, y, 0, new SkillStats());
            effects.applyChanges();
            int[] during = {-1};
            effects.update(java.util.List.of(target), player, map, (monster, damage) -> {
                effects.addProjectile(monster.getFeetX(), monster.getFeetY(), Math.PI / 2, new SkillStats());
                during[0] = effects.countProjectiles();
            }, damage -> { });
            check("projectiles during the update (the one that hit, ending)", 1, during[0]);
            effects.applyChanges();
            check("projectiles after the update (hit one gone, split one in)", 1, effects.countProjectiles());
            effects.update(java.util.List.of(), player, map, (monster, damage) -> { }, damage -> { });
            effects.applyChanges();
            check("split projectile flies the next update (still 1)", 1, effects.countProjectiles());
        }

        private void check(String what, Object expected, Object got) {
            boolean same = expected.equals(got);
            allPassed &= same;
            FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
        }
    }

    // Flask charges by the killed monster's rarity: one kill of each rarity (Hillock for the
    // unique) through the zone's own kill path, with flask 1 (Small Life) and flask 3
    // (Quicksilver) emptied before each; then two magic kills in a row, a rare kill on a full
    // flask, and a drink.
    private static class FlaskChargesByRarity implements CaptureScenario {
        private Item life;
        private Item quicksilver;
        private long seed = 1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                life = new Item(ItemBase.SMALL_LIFE_FLASK);
                quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                player.getEquipment().equip(EquipmentSlot.FLASK_1, life);
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                // Monsters near the player are taken away so none of them dies or hits by chance.
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                FrameCapture.note("flask_charges: charges per kill in the code (FlaskCharges): normal "
                        + FlaskCharges.forRarity(Rarity.NORMAL) + ", magic " + FlaskCharges.forRarity(Rarity.MAGIC)
                        + ", rare " + FlaskCharges.forRarity(Rarity.RARE) + ", unique " + FlaskCharges.forUnique());
            } else if (updatesInZone == 31) {
                killOne(zone, player, Rarity.NORMAL, 1.0, 1);
            } else if (updatesInZone == 32) {
                killOne(zone, player, Rarity.MAGIC, 3.5, 3);
            } else if (updatesInZone == 33) {
                killOne(zone, player, Rarity.RARE, 6.0, 6);
            } else if (updatesInZone == 34) {
                killOne(zone, player, null, 11.0, 11);
            } else if (updatesInZone == 35) {
                empty();
                kill(zone, player, Rarity.MAGIC);
                kill(zone, player, Rarity.MAGIC);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: two magic kills in a row: Small Life exact %.1f shown %d (expected 7.0 / 7) -> %b; "
                                + "Quicksilver exact %.1f shown %d",
                        life.getExactCharges(), life.getCharges(), life.getExactCharges() == 7.0 && life.getCharges() == 7,
                        quicksilver.getExactCharges(), quicksilver.getCharges()));
            } else if (updatesInZone == 36) {
                life.setCharges(21);
                kill(zone, player, Rarity.RARE);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: full Small Life Flask (21) after a rare kill: exact %.1f shown %d of %d "
                                + "(expected 21, never above the maximum) -> %b",
                        life.getExactCharges(), life.getCharges(), ItemBase.SMALL_LIFE_FLASK.getMaxCharges(),
                        life.getExactCharges() == 21.0));
            } else if (updatesInZone == 37) {
                double before = life.getExactCharges();
                boolean drunk = player.useFlask(EquipmentSlot.FLASK_1);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: Small Life Flask drunk = %b: exact charges %.1f -> %.1f, dropped by %.1f "
                                + "(chargesPerUse %d) -> %b; shown %d; liquid level %d/%d of the bottle",
                        drunk, before, life.getExactCharges(), before - life.getExactCharges(),
                        ItemBase.SMALL_LIFE_FLASK.getChargesPerUse(),
                        before - life.getExactCharges() == ItemBase.SMALL_LIFE_FLASK.getChargesPerUse(),
                        life.getCharges(), life.getCharges(), ItemBase.SMALL_LIFE_FLASK.getMaxCharges()));
            } else if (updatesInZone == 45) {
                FrameCapture.request("flask_charges");
                FrameCapture.note("flask_charges: shot flask_charges, the HUD with flask 1 at " + life.getCharges()
                        + " of 21 and the Quicksilver in slot 3 at " + quicksilver.getCharges() + " of 60");
            } else if (updatesInZone == 47) {
                game.stop();
            }
        }

        // Empties both flasks, kills one monster of the rarity (null: Hillock) and logs both flasks.
        private void killOne(ZoneScene zone, Player player, Rarity rarity, double expected, int expectedShown) {
            empty();
            String what = kill(zone, player, rarity);
            boolean right = life.getExactCharges() == expected && life.getCharges() == expectedShown
                    && quicksilver.getExactCharges() == expected && quicksilver.getCharges() == expectedShown;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_charges: empty flasks, one %s killed: Small Life exact %.1f shown %d, Quicksilver exact %.1f "
                            + "shown %d (expected %.1f / %d) -> %b",
                    what, life.getExactCharges(), life.getCharges(), quicksilver.getExactCharges(),
                    quicksilver.getCharges(), expected, expectedShown, right));
        }

        private void empty() {
            life.setCharges(0);
            quicksilver.setCharges(0);
        }

        // A monster of the rarity (null: the zone's Hillock) killed by one hit through the
        // zone's damage path (ZoneScene.strike -> damage), as the player's blows do.
        private String kill(ZoneScene zone, Player player, Rarity rarity) {
            Monster monster = null;
            if (rarity == null) {
                for (Monster each : zone.getInstance().getMonsters()) {
                    if (each.isUnique() && !each.isDead()) {
                        monster = each;
                    }
                }
                if (monster == null) {
                    return "unique (no living Hillock found!)";
                }
            } else {
                monster = new Monster(player.getFeetX() + 200, player.getFeetY() + 60, seed);
                if (rarity != Rarity.NORMAL) {
                    MonsterModifiers.give(monster, rarity, new java.util.Random(seed));
                }
                seed++;
                monster.noticeRange = 0;
                zone.prepare(monster);
                zone.getInstance().addMonsterNow(monster);
            }
            boolean alive = !monster.isDead();
            zone.strike(monster, Damage.physical(1_000_000));
            return String.format(java.util.Locale.ROOT, "%s %s (rarity %s, unique %b, killed by the hit %b)",
                    rarity == null ? "unique" : rarity.name().toLowerCase(), monster.getName(), monster.getRarity(),
                    monster.isUnique(), alive && monster.isDead());
        }
    }

    // The Act 1 flasks: the seven bases' numbers next to the game's, the Quicksilver Flask
    // drunk twice, its tooltip over HUD slot 3 (with 300 frame times), then the Medium and
    // Large flasks in the inventory.
    private static class FlaskList implements CaptureScenario {
        // The game's numbers (Flasks rows 0-2, 15-17, 38: LifePerUse, ManaPerUse, RecoveryTime / 10;
        // ComponentCharges MaxCharges, PerCharge; BuffStatValues of flask_utility_sprint).
        private static final Object[][] GAME = {
                {ItemBase.SMALL_LIFE_FLASK, "Small Life Flask", 70, 0, 3.0, 21, 7, 0},
                {ItemBase.MEDIUM_LIFE_FLASK, "Medium Life Flask", 150, 0, 3.5, 28, 8, 0},
                {ItemBase.LARGE_LIFE_FLASK, "Large Life Flask", 250, 0, 3.5, 30, 9, 0},
                {ItemBase.SMALL_MANA_FLASK, "Small Mana Flask", 0, 50, 3.0, 24, 6, 0},
                {ItemBase.MEDIUM_MANA_FLASK, "Medium Mana Flask", 0, 70, 3.5, 30, 7, 0},
                {ItemBase.LARGE_MANA_FLASK, "Large Mana Flask", 0, 90, 4.0, 35, 8, 0},
                {ItemBase.QUICKSILVER_FLASK, "Quicksilver Flask", 0, 0, 6.0, 60, 30, 40}};
        private static final int TOOLTIP_AT = 40;
        private static final int SAMPLE = 300;
        private Item quicksilver;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            // Frame times of the SAMPLE updates after the mouse goes on the slot.
            int sampleEnd = TOOLTIP_AT + SAMPLE;
            if (updatesInZone == 30) {
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                noteTable();
                quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                drink(player, "first");
                drink(player, "second (right after)");
            } else if (updatesInZone == 35) {
                drink(player, "third (5 updates later, recovery still running " + player.isRecovering(quicksilver) + ")");
            } else if (updatesInZone == TOOLTIP_AT) {
                java.awt.Point slot = zone.getHud().flaskSlotCentre(EquipmentSlot.FLASK_3);
                game.getMouse().placeAt(slot.x, slot.y);
                FrameCapture.note("flask_list: mouse on HUD flask slot 3 at " + slot.x + "," + slot.y
                        + ", slot under the mouse " + zone.getHud().flaskSlotAt(slot.x, slot.y));
            } else if (updatesInZone > TOOLTIP_AT && updatesInZone <= sampleEnd) {
                frameMillis.add(game.getLastFrameMillis());
                if (updatesInZone == TOOLTIP_AT + 10) {
                    FrameCapture.request("flask_list");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "flask_list: shot flask_list, tooltip of %s open: \"Lasts %.2f Seconds\", \"%d%% increased "
                                    + "Movement Speed\", \"Consumes %d of %d Charges on use\", \"Currently has %d Charges\"",
                            quicksilver.getName(), quicksilver.getBase().getRecoverySeconds(),
                            quicksilver.getBase().getMovementSpeedPercent(), quicksilver.getBase().getChargesPerUse(),
                            quicksilver.getBase().getMaxCharges(), quicksilver.getCharges()));
                    // What each HUD slot really holds in the shot, and the picture it is drawn with.
                    EquipmentSlot[] slots = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2, EquipmentSlot.FLASK_3,
                            EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
                    for (int i = 0; i < slots.length; i++) {
                        Item flask = player.getEquipment().get(slots[i]);
                        FrameCapture.note("flask_list: HUD slot " + (i + 1) + ": " + (flask == null ? "empty"
                                : flask.getBase().getDisplayName() + ", " + pictureNote(flask.getBase())));
                    }
                }
                if (updatesInZone == sampleEnd) {
                    noteFrames();
                }
            } else if (updatesInZone == sampleEnd + 1) {
                for (ItemBase base : new ItemBase[]{ItemBase.MEDIUM_LIFE_FLASK, ItemBase.LARGE_LIFE_FLASK,
                        ItemBase.MEDIUM_MANA_FLASK, ItemBase.LARGE_MANA_FLASK}) {
                    Item flask = new Item(base);
                    boolean added = player.getInventory().add(flask);
                    for (Inventory.Placed placed : player.getInventory().getItems()) {
                        if (placed.item() == flask) {
                            FrameCapture.note("flask_list: " + base.getDisplayName() + " added to the inventory = " + added
                                    + " at column " + placed.column() + ", row " + placed.row() + ", " + flask.getWidth()
                                    + "x" + flask.getHeight() + " cells, " + pictureNote(base));
                        }
                    }
                }
                // Away from the inventory and the HUD, so no tooltip covers the flasks.
                game.getMouse().placeAt(300, 300);
                game.getGamePad().press(KeyEvent.VK_I);
            } else if (updatesInZone == sampleEnd + 2) {
                game.getGamePad().release(KeyEvent.VK_I);
            } else if (updatesInZone == sampleEnd + 6) {
                FrameCapture.request("flask_list_inventory");
                FrameCapture.note("flask_list: shot flask_list_inventory, inventory open = " + zone.isInventoryOpen());
            } else if (updatesInZone == sampleEnd + 8) {
                game.stop();
            }
        }

        // Which picture a flask is drawn with (each flask has its own three, cut from the game's sheet).
        private static String pictureNote(ItemBase base) {
            return "own picture " + base.getPicture() + ".png (+ _liquid / _empty)";
        }

        // AC1: each base's numbers in the code next to the game's.
        private void noteTable() {
            FrameCapture.note("flask_list: flask | life | mana | seconds | max charges | per use | movement speed "
                    + "(code / game, equal)");
            for (Object[] row : GAME) {
                ItemBase base = (ItemBase) row[0];
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_list: %s / %s equal = %b | life %d / %d equal = %b | mana %d / %d equal = %b | "
                                + "seconds %.2f / %.2f equal = %b | max %d / %d equal = %b | per use %d / %d equal = %b | "
                                + "speed %d%% / %d%% equal = %b",
                        base.getDisplayName(), row[1], base.getDisplayName().equals(row[1]),
                        base.getLifePerUse(), row[2], base.getLifePerUse() == (int) row[2],
                        base.getManaPerUse(), row[3], base.getManaPerUse() == (int) row[3],
                        base.getRecoverySeconds(), row[4], base.getRecoverySeconds() == (double) row[4],
                        base.getMaxCharges(), row[5], base.getMaxCharges() == (int) row[5],
                        base.getChargesPerUse(), row[6], base.getChargesPerUse() == (int) row[6],
                        base.getMovementSpeedPercent(), row[7], base.getMovementSpeedPercent() == (int) row[7]));
            }
        }

        // AC8: a drink as key 3 does; logs the charges, life and mana around it.
        private void drink(Player player, String which) {
            double lifeBefore = player.getLife();
            double manaBefore = player.getMana();
            double before = quicksilver.getExactCharges();
            boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_list: Quicksilver %s drink: drunk = %b, charges %.1f -> %.1f, recovering %b "
                            + "(lock %.2f s), life %.2f -> %.2f, mana %.2f -> %.2f, life and mana unchanged = %b",
                    which, drunk, before, quicksilver.getExactCharges(), player.isRecovering(quicksilver),
                    quicksilver.getBase().getRecoverySeconds(), lifeBefore, player.getLife(), manaBefore,
                    player.getMana(), lifeBefore == player.getLife() && manaBefore == player.getMana()));
        }

        // AC10: frame times while the tooltip is open.
        private void noteFrames() {
            double total = 0;
            double slowest = 0;
            for (double millis : frameMillis) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frameMillis.size());
            FrameCapture.note(frameTimeSummary("flask_list: tooltip open", frameMillis));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_list: average %.2f ms under 16.7 = %b, slowest %.2f ms under 50 = %b",
                    average, average < 16.7, slowest, slowest < 50));
        }
    }

    // Average and slowest of a list of frame times against the 16.7 ms / 50 ms limits.
    private static String frameLimits(String label, java.util.List<Double> millis) {
        double total = 0;
        double slowest = 0;
        for (double value : millis) {
            total += value;
            slowest = Math.max(slowest, value);
        }
        double average = total / Math.max(1, millis.size());
        return String.format(java.util.Locale.ROOT, "%s: average %.2f ms under 16.7 = %b, slowest %.2f ms under 50 = %b",
                label, average, average < 16.7, slowest, slowest < 50);
    }

    // The player's movement speed as a line for the notes: the stat (%) and px per update.
    private static String speedNote(Player player) {
        return String.format(java.util.Locale.ROOT, "Movement Speed stat %.2f%%, getSpeed() %.4f px per update",
                player.getStats().get(Stat.MOVEMENT_SPEED), player.getSpeed());
    }

    // The Quicksilver Flask's buff icon at the top left: drunk at DRINK_AT, followed to its
    // end (shown seconds, speed, lifetime, frame times), then shown next to a test harmful
    // entry, then removed by death.
    private static class BuffIcons implements CaptureScenario {
        private static final int SET_UP_AT = 30;
        private static final int DRINK_AT = 45;
        private static final int SAMPLE = 300;
        private static final int END_SHOT = 362;
        private static final int SECOND_DRINK = 370;
        private static final int TWO_SHOT = 380;
        private static final int DEATH = 382;
        private static final String TEST_PICTURE = "poe/skills/fireball.png";
        private Item quicksilver;
        private double speedBefore;
        private double statBefore;
        private double speedDuring;
        private double drinkMillis;
        private boolean drunk;
        private int lifetime = -1;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < SET_UP_AT) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == SET_UP_AT) {
                // Set up some updates before the drink, so the measured frames hold the drink only.
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    monster.noticeRange = 0;
                }
                // Away from the HUD and the icons, so no tooltip shows.
                game.getMouse().placeAt(Engine.Config.GAME_WIDTH / 2, Engine.Config.GAME_HEIGHT / 2 - 200);
                quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                // The notes' number formatting runs here once, so its first-use cost is not in
                // the measured frames (the drink frame writes notes too).
                FrameCapture.note("buff_icons: set up at update " + updatesInZone + ", monsters cleared, Quicksilver in "
                        + "slot 3; " + speedNote(player) + "; " + describeBuffs(player));
                return;
            }
            int t = updatesInZone - DRINK_AT;
            if (t < 0) {
                return;
            }
            if (t == 0) {
                speedBefore = player.getSpeed();
                statBefore = player.getStats().get(Stat.MOVEMENT_SPEED);
                long drinkStart = System.nanoTime();
                drunk = player.useFlask(EquipmentSlot.FLASK_3);
                drinkMillis = (System.nanoTime() - drinkStart) / 1e6;
                // The notes of the drink are written on the next update: writing a notes line takes
                // about 2 ms, which would count in the measured drink frame though the game never does it.
                return;
            }
            if (t == 1) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: before drinking: Movement Speed stat %.2f%%, getSpeed() %.4f px per update, buffs 0, "
                                + "Quicksilver charges 60 of 60", statBefore, speedBefore));
                FrameCapture.note("buff_icons: drink at update " + DRINK_AT + " (key 3 path, Player.useFlask): drunk = "
                        + drunk + ", charges now " + quicksilver.getCharges() + ", buffs (one update later) "
                        + describeBuffs(player));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: the drink frame (measured as update 1): Player.useFlask took %.3f ms, drawing the "
                                + "first icon %.3f ms, the whole update + draw %.2f ms",
                        drinkMillis, zone.getHud().getLastBuffDrawMillis(), game.getLastFrameMillis()));
            }
            if (t <= SAMPLE) {
                frameMillis.add(game.getLastFrameMillis());
            }
            if (lifetime < 0 && player.getBuffs().isEmpty()) {
                lifetime = t;
                FrameCapture.note("buff_icons: icon list empty " + lifetime + " updates after drinking (expected 360 +- 2) -> "
                        + (Math.abs(lifetime - 360) <= 2));
            }
            if (t == 30 || t == 120 || t == 330) {
                int[] expected = {6, 4, 1};
                int which = t == 30 ? 0 : t == 120 ? 1 : 2;
                int shown = player.getBuffs().isEmpty() ? -1
                        : player.getBuffs().get(0).getSecondsShown(Player.getUpdatesPerSecond());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: %.1f s after drinking: number shown %d (updates left %d, expected %d) -> %b",
                        t / 60.0, shown, player.getBuffs().isEmpty() ? 0 : player.getBuffs().get(0).getUpdatesLeft(),
                        expected[which], shown == expected[which]));
            }
            if (t == 60) {
                speedDuring = player.getSpeed();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: 1.0 s after drinking: %s; during/before stat %.4f, getSpeed %.4f (expected 1.40 within 1%%) -> %b",
                        speedNote(player), player.getStats().get(Stat.MOVEMENT_SPEED) / statBefore,
                        speedDuring / speedBefore, Math.abs(speedDuring / speedBefore - 1.4) <= 0.014));
            }
            if (t == 120) {
                FrameCapture.request("buff_icons_2s");
                java.awt.Rectangle box = zone.getHud().buffFrameBox(0);
                FrameCapture.note("buff_icons: shot buff_icons_2s, " + player.getBuffs().size() + " icon(s): "
                        + describeBuffs(player) + "; first frame at " + box.x + "," + box.y + " size " + box.width + "x"
                        + box.height + " (Buff frame, 98x96 at 62.5%)");
            }
            if (t == SAMPLE) {
                FrameCapture.note(frameTimeSummary("buff_icons: updates 1-300 after drinking (icon shown)", frameMillis));
                FrameCapture.note(frameLimits("buff_icons: icon shown", frameMillis));
                int slowest = 0;
                for (int i = 1; i < frameMillis.size(); i++) {
                    if (frameMillis.get(i) > frameMillis.get(slowest)) {
                        slowest = i;
                    }
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: slowest frame %.2f ms at update %d after drinking; frames 1-5: %s",
                        frameMillis.get(slowest), slowest + 1, frameMillis.subList(0, 5)));
            }
            if (t == END_SHOT) {
                FrameCapture.request("buff_icons_end");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: 6.0 s + 2 updates after drinking: shot buff_icons_end, buffs %d, %s; after equals "
                                + "before exactly = %b (before %.4f, after %.4f)",
                        player.getBuffs().size(), speedNote(player), player.getSpeed() == speedBefore, speedBefore,
                        player.getSpeed()));
            }
            if (t == SECOND_DRINK) {
                quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
                boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
                // Test only: a harmful entry, to show the red Debuff frame next to the buff.
                zone.getHud().prepareBuffPicture(TEST_PICTURE);
                player.addBuff(new Buff("Test harmful effect", TEST_PICTURE, true, 600));
                FrameCapture.note("buff_icons: charges refilled to 60, drunk again = " + drunk
                        + ", test harmful entry added: " + describeBuffs(player));
            }
            if (t == TWO_SHOT) {
                FrameCapture.request("buff_icons_two");
                java.awt.Rectangle first = zone.getHud().buffFrameBox(0);
                java.awt.Rectangle second = zone.getHud().buffFrameBox(1);
                java.awt.Rectangle minimap = new java.awt.Rectangle(Engine.Config.GAME_WIDTH - Minimap.MARGIN - Minimap.SIZE,
                        Minimap.TOP, Minimap.SIZE, Minimap.SIZE);
                int flaskTop = zone.getHud().flaskArchTop();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: shot buff_icons_two, %s; frames at %d,%d and %d,%d (%dx%d, gap %d px), frames overlap "
                                + "each other = %b, overlap the minimap (%d,%d %dx%d) = %b, reach the flask arches (top %d) = %b",
                        describeBuffs(player), first.x, first.y, second.x, second.y, first.width, first.height,
                        second.x - first.x - first.width, first.intersects(second), minimap.x, minimap.y, minimap.width,
                        minimap.height, first.intersects(minimap) || second.intersects(minimap), flaskTop,
                        second.y + second.height + 30 > flaskTop));
            }
            if (t == DEATH) {
                player.takeDamage(player.getLife() + 1_000_000);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_icons: life set to 0: dead = %b, buffs after death = %d, %s, back at the base value = %b",
                        player.isDead(), player.getBuffs().size(), speedNote(player), player.getSpeed() == speedBefore));
            }
            if (t == DEATH + 4) {
                FrameCapture.request("buff_icons_dead");
                FrameCapture.note("buff_icons: shot buff_icons_dead, the death panel without buff icons, buffs "
                        + player.getBuffs().size());
            }
            if (t == DEATH + 6) {
                // Back alive, so the older scenarios played after this one start as usual.
                zone.resurrectAtCheckpoint();
                game.stop();
            }
        }

        private static String describeBuffs(Player player) {
            StringBuilder text = new StringBuilder("[");
            for (Buff buff : player.getBuffs()) {
                if (text.length() > 1) {
                    text.append("; ");
                }
                text.append(buff.getName()).append(buff.isHarmful() ? " (harmful, Debuff frame)" : " (Buff frame)")
                        .append(", ").append(buff.getUpdatesLeft()).append(" updates left, shows ")
                        .append(buff.getSecondsShown(Player.getUpdatesPerSecond()));
            }
            return text.append("]").toString();
        }
    }

    // The Quicksilver Flask's speed on the ground: the same straight walk of WALK updates on
    // open ground before, during and after the buff, from the same start point.
    private static class BuffSpeed implements CaptureScenario {
        private static final int WALK = 60;
        // How far ahead the straight line must be open (more than the fastest walk covers).
        private static final int LINE = 600;
        private static final int FIRST_WALK = 40;
        private static final int DRINK = 110;
        private static final int SECOND_WALK = 115;
        private static final int THIRD_WALK = DRINK + 370;
        private double startX;
        private double startY;
        private double directionX;
        private double directionY;
        private int walkStart = -1;
        private final double[] distances = new double[3];
        private int walks;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    monster.noticeRange = 0;
                }
                game.getMouse().placeAt(Engine.Config.GAME_WIDTH / 2, Engine.Config.GAME_HEIGHT / 2 - 200);
                Item quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                if (!findOpenLine(zone, player.getFeetX(), player.getFeetY())) {
                    FrameCapture.note("buff_speed: no open straight line found near the spawn");
                    game.stop();
                    return;
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_speed: monsters cleared; open straight line of %d px from %.0f,%.0f towards (%.2f, %.2f)",
                        LINE, startX, startY, directionX, directionY));
                backToStart(zone, player);
            } else if (updatesInZone == FIRST_WALK || updatesInZone == SECOND_WALK || updatesInZone == THIRD_WALK) {
                FrameCapture.note("buff_speed: walk " + (walks + 1) + " starts, buffs " + player.getBuffs().size() + ", "
                        + speedNote(player));
                zone.walkTo(startX + directionX * LINE, startY + directionY * LINE);
                walkStart = updatesInZone;
            } else if (walkStart >= 0 && updatesInZone == walkStart + WALK) {
                double distance = Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY);
                distances[walks] = distance;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_speed: walk %d (%s): %.1f px in %d updates (%.4f px per update, getSpeed %.4f), buffs %d",
                        walks + 1, walks == 0 ? "before" : walks == 1 ? "during the buff" : "after the buff",
                        distance, WALK, distance / WALK, player.getSpeed(), player.getBuffs().size()));
                walks++;
                walkStart = -1;
                // Stops where it is (a target at its own feet), then goes back to the start.
                zone.walkTo(player.getFeetX(), player.getFeetY());
                if (walks == 3) {
                    double during = distances[1] / distances[0];
                    double after = distances[2] / distances[0];
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "buff_speed: during/before %.4f (expected 1.40 +- 0.04) -> %b; after/before %.4f "
                                    + "(expected 1.00 +- 0.02) -> %b",
                            during, Math.abs(during - 1.4) <= 0.04, after, Math.abs(after - 1) <= 0.02));
                    FrameCapture.request("buff_speed");
                }
            } else if (updatesInZone == FIRST_WALK + WALK + 5) {
                backToStart(zone, player);
            } else if (updatesInZone == DRINK) {
                boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
                FrameCapture.note("buff_speed: Quicksilver drunk at update " + updatesInZone + " = " + drunk + ", "
                        + speedNote(player));
            } else if (updatesInZone == SECOND_WALK + WALK + 5) {
                backToStart(zone, player);
            } else if (updatesInZone == THIRD_WALK - 1) {
                FrameCapture.note("buff_speed: before the third walk, buffs " + player.getBuffs().size()
                        + " (the buff ended at update " + (DRINK + 360) + "), " + speedNote(player));
            } else if (updatesInZone == THIRD_WALK + WALK + 3) {
                game.stop();
            }
        }

        // Puts the player back at the start, with the ground there painted.
        private void backToStart(ZoneScene zone, Player player) {
            player.placeAt(startX, startY);
            paintGroundAround(zone, player);
        }

        // A start near (x, y) and one of eight directions with LINE pixels of open ground
        // ahead (the player's body fits all along, and a little to each side).
        private boolean findOpenLine(ZoneScene zone, double x, double y) {
            for (int ring = 0; ring <= 15; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double sx = x + dx * 100;
                        double sy = y + dy * 100;
                        for (int direction = 0; direction < 8; direction++) {
                            double angle = direction * Math.PI / 4;
                            double ux = Math.cos(angle);
                            double uy = Math.sin(angle);
                            if (isOpen(zone, sx, sy, ux, uy)) {
                                startX = sx;
                                startY = sy;
                                directionX = ux;
                                directionY = uy;
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }

        private static boolean isOpen(ZoneScene zone, double sx, double sy, double ux, double uy) {
            for (int step = 0; step <= LINE; step += 6) {
                for (int side = -10; side <= 10; side += 10) {
                    if (!zone.isOpenGround(sx + ux * step - uy * side, sy + uy * step + ux * side)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    // What the three combat scenarios share (Defences: hit chance, armour, stun).
    private static final String COMBAT_SOURCE = "combat test";

    // The zone's normal monsters taken away and the boss calm, so only the placed ones fight.
    private static void clearForCombat(ZoneScene zone) {
        zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
        for (Monster monster : zone.getInstance().getMonsters()) {
            monster.noticeRange = 0;
        }
    }

    // Puts a monster at an open spot about this far from the player, in this direction
    // (turned a little further round until the ground is open), loaded with the zone's light.
    private static <T extends Monster> T placeBeside(ZoneScene zone, Player player, T monster, double angle,
                                                     double distance) {
        for (int turn = 0; turn < 24; turn++) {
            double a = angle + turn * Math.PI / 12;
            double x = player.getFeetX() + Math.cos(a) * distance;
            double y = player.getFeetY() + Math.sin(a) * distance;
            if (zone.isOpenGround(x, y)) {
                monster.placeAt(x, y);
                break;
            }
        }
        zone.prepare(monster);
        monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                player.getFeetY() - monster.getFeetY()));
        zone.getInstance().addMonsterNow(monster);
        return monster;
    }

    // Sets a player stat to a value through one flat modifier of the combat source. The
    // stat may also have increases (the total is (flat) x (1 + increased)), so the flat
    // part needed is found from how much one more flat point adds.
    private static void setStat(Player player, Stat stat, double value) {
        Stats stats = player.getStats();
        stats.removeSource(COMBAT_SOURCE);
        double without = stats.get(stat);
        stats.add(Modifier.flat(stat, 1000, COMBAT_SOURCE));
        double perPoint = (stats.get(stat) - without) / 1000;
        stats.removeSource(COMBAT_SOURCE);
        stats.add(Modifier.flat(stat, (value - without) / perPoint, COMBAT_SOURCE));
    }

    // A Drowned that counts its blows: how many reached the player and rolled to hit, how
    // many landed, and the damage of those that landed (landBlow rolls the damage only then).
    private static class CountingMonster extends Monster {
        private int swung;
        private int landed;
        private int missed;
        private double dealt;

        CountingMonster(long seed) {
            super(0, 0, seed);
        }

        @Override
        public boolean rollsToHit(Damageable target) {
            boolean hit = super.rollsToHit(target);
            swung++;
            if (hit) {
                landed++;
            } else {
                missed++;
            }
            return hit;
        }

        @Override
        public Damage rollHit() {
            Damage hit = super.rollHit();
            dealt += hit.physical() + hit.fire() + hit.cold() + hit.lightning();
            return hit;
        }
    }

    // AC1-AC3, AC6, AC7: the chance to hit from Defences.chanceToHit against the worked
    // values; 1 000 rolls of a real Drowned's attack (Monster.rollsToHit) on the player
    // with 200 evasion, and 1 000 rolls of the player's attack on a Drowned as ZoneScene
    // rolls it; then six Drowned fight the player (evasion 5000) for 300 updates. The shot
    // is the frame right after the first missed blow.
    private static class CombatHitChance implements CaptureScenario {
        private static final String SHOT = "combat_hit_chance";
        private static final int SETUP = 30;
        private static final int RUN = 300;
        private final java.util.List<CountingMonster> drowned = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private double lifeStart;
        private double lifeLastUpdate;
        private int missesSeen;
        private int landedSeen;
        private int missesWithFlinch;
        private boolean shot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == SETUP) {
                clearForCombat(zone);
                noteFormula(14, 15, 100);
                noteFormula(14, 67, 71.9);
                noteFormula(14, 200, 42.0);
                noteFormula(1, 5000, 5);
                simulate(player);
                setStat(player, Stat.EVASION, 5000);
                for (int i = 0; i < 6; i++) {
                    drowned.add(placeBeside(zone, player, new CountingMonster(100 + i), i * Math.PI / 3, 55));
                }
                lifeStart = player.getLife();
                lifeLastUpdate = lifeStart;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: six Drowned placed beside the player (accuracy %.0f each); player evasion %.0f, life %.1f / %d",
                        SHOT, drowned.get(0).getAccuracy(), player.getEvasion(), lifeStart, player.getMaximumLife()));
            } else if (updatesInZone > SETUP && updatesInZone <= SETUP + RUN) {
                // The time of the frame before this update (its update and draw).
                if (updatesInZone > SETUP + 1) {
                    frames.add(game.getLastFrameMillis());
                }
                int misses = 0;
                int landed = 0;
                for (CountingMonster monster : drowned) {
                    misses += monster.missed;
                    landed += monster.landed;
                }
                if (misses > missesSeen) {
                    boolean flinching = player.getState() == Creature.State.FLINCH;
                    if (flinching) {
                        missesWithFlinch++;
                    }
                    // The shot shows an update with misses only (no other blow landing too).
                    if (!shot && landed == landedSeen) {
                        shot = true;
                        FrameCapture.request(SHOT);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: miss = true at update %d: life %.1f before this update, %.1f after (unchanged = %b), "
                                        + "player state %s (flinch = %b)",
                                SHOT, updatesInZone, lifeLastUpdate, player.getLife(),
                                Math.abs(lifeLastUpdate - player.getLife()) < 1e-9, player.getState(), flinching));
                    }
                    missesSeen = misses;
                }
                landedSeen = landed;
                lifeLastUpdate = player.getLife();
            } else if (updatesInZone == SETUP + RUN + 1) {
                frames.add(game.getLastFrameMillis());
                noteRun(player);
                for (Monster monster : drowned) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                player.getStats().removeSource(COMBAT_SOURCE);
            } else if (updatesInZone == SETUP + RUN + 3) {
                game.stop();
            }
        }

        private static void noteFormula(double accuracy, double evasion, double expectedPercent) {
            double chance = 100 * Defences.chanceToHit(accuracy, evasion);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "chanceToHit(accuracy %.0f, evasion %.0f) = %.2f %%, worked value %.1f %% -> equal = %b",
                    accuracy, evasion, chance, expectedPercent, Math.abs(chance - expectedPercent) <= 0.1));
        }

        private static void simulate(Player player) {
            setStat(player, Stat.EVASION, 200);
            Monster attacker = new Monster(0, 0, 41);
            int landed = 0;
            for (int i = 0; i < 1000; i++) {
                if (attacker.rollsToHit(player)) {
                    landed++;
                }
            }
            noteRate("1000 Drowned blows (Monster.rollsToHit, accuracy " + fmt(attacker.getAccuracy())
                    + ") on the player with evasion " + fmt(player.getEvasion()), landed,
                    Defences.chanceToHit(attacker.getAccuracy(), player.getEvasion()));
            player.getStats().removeSource(COMBAT_SOURCE);

            // The player's attack as ZoneScene.hits rolls it, with the player's real accuracy.
            Monster target = new Monster(0, 0, 12);
            double accuracy = player.getStats().get(Stat.ACCURACY);
            java.util.Random random = new java.util.Random(13);
            landed = 0;
            for (int i = 0; i < 1000; i++) {
                if (Defences.rolls(Defences.chanceToHit(accuracy, target.getEvasion()), random)) {
                    landed++;
                }
            }
            noteRate("1000 player attacks (accuracy " + fmt(accuracy) + ") on a level 1 Drowned (evasion "
                    + fmt(target.getEvasion()) + ")", landed, target.chanceToBeHit(accuracy));
        }

        // Also gives the spread a 1 000-roll rate has by chance alone (one standard deviation).
        private static void noteRate(String what, int landed, double chance) {
            double rate = landed / 10.0;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: rate = %.1f %%, formula = %.1f %%, within 2 = %b (one standard deviation of 1000 rolls: %.1f points)",
                    what, rate, 100 * chance, Math.abs(rate - 100 * chance) <= 2,
                    100 * Math.sqrt(chance * (1 - chance) / 1000)));
        }

        private static String fmt(double value) {
            return String.format(java.util.Locale.ROOT, "%.0f", value);
        }

        private void noteRun(Player player) {
            int swung = 0;
            int landed = 0;
            double dealt = 0;
            for (CountingMonster monster : drowned) {
                swung += monster.swung;
                landed += monster.landed;
                dealt += monster.dealt;
            }
            double lost = lifeStart - player.getLife();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: %d updates, evasion %.0f: blows swung (in reach, rolled) %d, landed %d (%.1f %% of swings, "
                            + "formula %.1f %%), landed <= swung = %b, at least one miss = %b%s",
                    SHOT, RUN, player.getEvasion(), swung, landed, swung == 0 ? 0 : 100.0 * landed / swung,
                    100 * Defences.chanceToHit(drowned.get(0).getAccuracy(), player.getEvasion()),
                    landed <= swung, landed < swung, swung >= 20 ? "" : " (fewer than 20 swung)"));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: life %.2f -> %.2f, lost %.2f; damage of the landed blows %.2f -> equal (within 0.01) = %b; "
                            + "misses while the player flinched %d (no flinch on a miss = %b)",
                    SHOT, lifeStart, player.getLife(), lost, dealt, Math.abs(lost - dealt) <= 0.01, missesWithFlinch,
                    missesWithFlinch == 0));
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frames.size());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: frame time over %d frames: average %.2f ms (under 16.7 = %b), slowest %.2f ms (under 50 = %b)",
                    SHOT, frames.size(), average, average < 16.7, slowest, slowest < 50));
            FrameCapture.note(frameTimeSummary(SHOT + " frame time (update + draw)", frames));
        }
    }

    // AC4, AC6: armour from Defences.armourReduction, then a 10-damage physical hit and a
    // 10-damage fire hit on the player with 27 armour, through Player.takeHit. The shot is
    // right after the reduced hit, with a Drowned in reach and the life orb in view.
    private static class CombatArmour implements CaptureScenario {
        private static final String SHOT = "combat_armour";
        private Monster drowned;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            java.util.Random random = new java.util.Random(21);
            if (updatesInZone == 30) {
                clearForCombat(zone);
                drowned = placeBeside(zone, player, new StandingMonster(0, 0, 22), 0, 60);
                noteReduction(27, 10, 35.1);
                noteReduction(0, 10, 0);
                noteReduction(1000, 5, 97.6);
                setStat(player, Stat.ARMOUR, 27);
                double before = player.getLife();
                player.takeHit(Damage.physical(10), random);
                double lost = before - player.getLife();
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: armour %.0f, 10 physical through Player.takeHit: life %.2f -> %.2f, reduced hit = %.2f "
                                + "(expected 6.49 -> %b), player state %s",
                        SHOT, player.getArmour(), before, player.getLife(), lost, Math.abs(lost - 6.49) <= 0.01,
                        player.getState()));
            } else if (updatesInZone == 32) {
                double resistance = Math.min(player.getStats().get(Stat.FIRE_RESISTANCE),
                        player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE));
                double expected = 10 * (1 - resistance / 100);
                double before = player.getLife();
                player.takeHit(new Damage(0, 10, 0, 0), random);
                double lost = before - player.getLife();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: armour %.0f, 10 fire through Player.takeHit: life %.2f -> %.2f, lost %.2f = 10 x (1 - %.0f %% "
                                + "fire resistance) = %.2f, unchanged by armour = %b",
                        SHOT, player.getArmour(), before, player.getLife(), lost, resistance, expected,
                        Math.abs(lost - expected) <= 0.01));
            } else if (updatesInZone == 34) {
                player.getStats().removeSource(COMBAT_SOURCE);
                zone.getInstance().removeMonsterNow(drowned);
                game.stop();
            }
        }

        private static void noteReduction(double armour, double damage, double expectedPercent) {
            double reduction = 100 * Defences.armourReduction(armour, damage);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "armourReduction(armour %.0f, damage %.0f) = %.2f %%, expected %.1f %% -> equal = %b",
                    armour, damage, reduction, expectedPercent, Math.abs(reduction - expectedPercent) <= 0.1));
        }
    }

    // AC5, AC6: stun counts of 1 000 hits of each size on a fresh Player and a fresh Drowned,
    // both with 100 maximum life (life and pose reset after each hit), through their own
    // takeHit. Then a Drowned in reach takes half its life through ZoneScene's hit path and
    // is shot in its flinch pose.
    private static class CombatStun implements CaptureScenario {
        private static final String SHOT = "combat_stun";
        private static final double[] HITS = {5, 15, 50, 10, 20};
        private Monster drowned;
        private int shotAt = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                clearForCombat(zone);
                Player fresh = new Player(CharacterClass.MARAUDER, 0, 0);
                // Its sheets (the flinch's too) are the game's player's, already loaded.
                fresh.load(player.getLight());
                fresh.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 100 - fresh.getMaximumLife(), COMBAT_SOURCE));
                fresh.respawn(0, 0);
                Monster monster = new Monster(0, 0, 31);
                zone.prepare(monster);
                monster.maximumLife = 100;
                monster.refillLife();
                java.util.Random random = new java.util.Random(32);
                boolean holds = true;
                for (double hit : HITS) {
                    int playerStuns = 0;
                    int monsterStuns = 0;
                    for (int i = 0; i < 1000; i++) {
                        fresh.takeHit(Damage.physical(hit), random);
                        if (fresh.getState() == Creature.State.FLINCH) {
                            playerStuns++;
                        }
                        fresh.setState(Creature.State.IDLE);
                        fresh.respawn(0, 0);
                        monster.takeHit(Damage.physical(hit), random);
                        if (monster.getState() == Creature.State.FLINCH) {
                            monsterStuns++;
                        }
                        monster.setState(Creature.State.IDLE);
                        monster.refillLife();
                    }
                    boolean expected = expected(hit, playerStuns) && expected(hit, monsterStuns);
                    holds &= expected;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: 1000 hits of %.0f life on 100 maximum life (stunChance %.0f %%): player stunned %d, "
                                    + "monster stunned %d -> as expected (%s) = %b",
                            SHOT, hit, 100 * Defences.stunChance(hit, 100), playerStuns, monsterStuns, rule(hit), expected));
                }
                FrameCapture.note(SHOT + ": player maximum life " + fresh.getMaximumLife() + ", monster maximum life "
                        + fmt(monster.getMaximumLife()) + "; old fixed shares removed = " + holds);

                drowned = placeBeside(zone, player, new StandingMonster(0, 0, 33), 0, 60);
                drowned.face(Engine.Facing.LEFT);
            } else if (updatesInZone == 34) {
                double before = drowned.getLife();
                double hit = drowned.getMaximumLife() / 2;
                zone.strike(drowned, Damage.physical(hit));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: Drowned (maximum life %.0f) hit for %.1f through ZoneScene's hit path: life %.1f -> %.1f, "
                                + "stunChance %.0f %%, state %s",
                        SHOT, drowned.getMaximumLife(), hit, before, drowned.getLife(),
                        100 * Defences.stunChance(drowned.afterDefences(Damage.physical(hit)), drowned.getMaximumLife()),
                        drowned.getState()));
                shotAt = updatesInZone + 8;
            } else if (updatesInZone == shotAt) {
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: stunned = %b (state %s, update %d of a %d-update flinch)",
                        SHOT, drowned.getState() == Creature.State.FLINCH, drowned.getState(), drowned.getStateUpdates(),
                        drowned.getStateDuration(Creature.State.FLINCH)));
            } else if (shotAt > 0 && updatesInZone == shotAt + 2) {
                zone.getInstance().removeMonsterNow(drowned);
                game.stop();
            }
        }

        // 5 life (10 %) never stuns, 15 (30 %) stuns 240 to 360 times, 50 (100 %) always;
        // 10 (20 %) never, 20 (40 %) some but not every time.
        private static boolean expected(double hit, int stuns) {
            if (hit == 5 || hit == 10) {
                return stuns == 0;
            }
            if (hit == 15) {
                return stuns >= 240 && stuns <= 360;
            }
            if (hit == 50) {
                return stuns == 1000;
            }
            return stuns > 0 && stuns < 1000;
        }

        private static String rule(double hit) {
            if (hit == 5 || hit == 10) {
                return "0";
            }
            if (hit == 15) {
                return "240 to 360";
            }
            if (hit == 50) {
                return "1000";
            }
            return "between 1 and 999";
        }

        private static String fmt(double value) {
            return String.format(java.util.Locale.ROOT, "%.0f", value);
        }
    }

    // A horizontal run on one map row: `length` tiles of one kind from `column`, with at
    // least the asked number of plain floor tiles before and after it.
    private record TileRun(int row, int column, int length) {
    }

    // The run of `middle` tiles (at least minLength long, at most maxLength) with floor
    // before and after, read from the map. Preferred: the run with the most columns that
    // have the same kind just above and below it (a stream or a cliff band crossed, not a
    // shore edge, so the picture shows it too); then the one nearest the player's spawn.
    // Null if the map has none.
    private static TileRun findRun(ZoneMap map, char middle, int minLength, int maxLength, int floorBefore,
                                   int floorAfter) {
        TileRun best = null;
        double bestDistance = Double.MAX_VALUE;
        double bestCovered = -1;
        int size = map.getTileSize();
        for (int row = 0; row < map.getRows(); row++) {
            int column = 0;
            while (column < map.getColumns()) {
                if (map.tileAtCell(column, row) != middle) {
                    column++;
                    continue;
                }
                int start = column;
                while (column < map.getColumns() && map.tileAtCell(column, row) == middle) {
                    column++;
                }
                int length = column - start;
                if (length >= minLength && length <= maxLength
                        && floorRun(map, row, start - floorBefore, floorBefore)
                        && floorRun(map, row, column, floorAfter)) {
                    double distance = Math.hypot((start + length / 2.0) * size - map.getSpawnX(),
                            (row + 0.5) * size - map.getSpawnY());
                    double covered = 0;
                    for (int c = start; c < column; c++) {
                        if (map.tileAtCell(c, row - 1) == middle && map.tileAtCell(c, row + 1) == middle) {
                            covered++;
                        }
                    }
                    covered /= length;
                    if (covered > bestCovered || covered == bestCovered && distance < bestDistance) {
                        bestCovered = covered;
                        bestDistance = distance;
                        best = new TileRun(row, start, length);
                    }
                }
            }
        }
        return best;
    }

    private static boolean floorRun(ZoneMap map, int row, int from, int count) {
        for (int column = from; column < from + count; column++) {
            if (map.tileAtCell(column, row) != ZoneMap.FLOOR) {
                return false;
            }
        }
        return true;
    }

    // How far a point is from the nearest tile that isn't plain floor (the closest edge of
    // that tile), looking up to 4 tiles around it.
    private static double distanceToNonFloor(ZoneMap map, double x, double y) {
        int size = map.getTileSize();
        int column = (int) Math.floor(x / size);
        int row = (int) Math.floor(y / size);
        double nearest = Double.MAX_VALUE;
        for (int r = row - 4; r <= row + 4; r++) {
            for (int c = column - 4; c <= column + 4; c++) {
                if (map.tileAtCell(c, r) == ZoneMap.FLOOR) {
                    continue;
                }
                double dx = Math.max(Math.max(c * size - x, 0), x - (c + 1) * size);
                double dy = Math.max(Math.max(r * size - y, 0), y - (r + 1) * size);
                nearest = Math.min(nearest, Math.hypot(dx, dy));
            }
        }
        return nearest;
    }

    // AC1: one line per (layer, tile kind) of CollisionRules.
    private static void noteRuleTable() {
        for (CollisionRules.Layer layer : CollisionRules.Layer.values()) {
            for (char tile : CollisionRules.TILE_KINDS) {
                FrameCapture.note("rule: layer " + layer + ", tile " + CollisionRules.kindName(tile) + " -> blocks = "
                        + CollisionRules.blocks(layer, tile));
            }
        }
        FrameCapture.note("rule: PROJECTILE fired by PLAYER hits MONSTER = "
                + CollisionRules.hits(CollisionRules.Side.PLAYER, CollisionRules.Side.MONSTER) + ", hits PLAYER = "
                + CollisionRules.hits(CollisionRules.Side.PLAYER, CollisionRules.Side.PLAYER)
                + "; fired by MONSTER hits PLAYER = "
                + CollisionRules.hits(CollisionRules.Side.MONSTER, CollisionRules.Side.PLAYER) + ", hits MONSTER = "
                + CollisionRules.hits(CollisionRules.Side.MONSTER, CollisionRules.Side.MONSTER));
    }

    // The player's Fireball as the skill bar would cast it (gem level 1, the player's stats).
    private static SkillStats fireballStats(Player player) {
        return new ActiveSkill(ItemGenerator.gem(GemType.FIREBALL)).computeStats(player);
    }

    private static String xy(double[] at) {
        return at == null ? "none" : String.format(java.util.Locale.ROOT, "%.1f,%.1f", at[0], at[1]);
    }

    // projectile_over_water (water = true): a Fireball fired along a run of at least 4 water
    // tiles with floor on both sides, the player on the floor before it and a standing
    // Drowned 200 px past it. Logged each update: the tile kind under the projectile. Then
    // 300 updates with a Fireball always in the air, for the frame times (AC6).
    // projectile_cliff (water = false): the same along floor, at least 2 rock tiles, floor;
    // the Drowned stands 100 px past the rock and the Fireball must end in the first rock tile.
    private static class ProjectileAlongRun implements CaptureScenario {
        private static final int SETUP = 30;
        private static final int SPEED_UPDATES = 300;
        private static final int SETTLE = 120;
        private final boolean water;
        private final String shotName;
        private TileRun run;
        private ZoneMap map;
        private Monster drowned;
        private SkillStats fireball;
        private double lifeBefore;
        private int stoppedBefore;
        private final java.util.Set<Integer> waterColumns = new java.util.TreeSet<>();
        // One line per update of the first flight: the tile kind under the projectile.
        private final java.util.List<String> flight = new java.util.ArrayList<>();
        private boolean flying;
        private boolean shot;
        private int speedStart = -1;
        private int updatesWithProjectile;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        ProjectileAlongRun(boolean water) {
            this.water = water;
            shotName = water ? "projectile_over_water" : "projectile_cliff";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            SkillEffects effects = effectsOf(zone);
            if (updatesInZone == SETUP) {
                setUp(zone, player, effects);
                if (run == null) {
                    game.stop();
                }
                return;
            }
            if (updatesInZone < SETUP || run == null) {
                return;
            }
            if (updatesInZone == SETUP + SETTLE) {
                fire(player, effects);
            } else if (flying) {
                follow(game, effects, updatesInZone);
            } else if (speedStart >= 0) {
                speed(game, player, effects, updatesInZone);
            }
        }

        private void setUp(ZoneScene zone, Player player, SkillEffects effects) {
            clearForCombat(zone);
            map = zone.getInstance().getMap();
            if (water) {
                noteRuleTable();
            }
            char middle = water ? ZoneMap.WATER : ZoneMap.ROCK;
            int minimum = water ? 4 : 2;
            // Floor after the run: room for the Drowned 200 px (water) or 100 px (cliff) past it.
            int after = water ? 8 : 5;
            // At most 16 tiles, so the player and the Drowned past it are both on screen.
            run = findRun(map, middle, minimum, 16, 3, after);
            if (run == null) {
                FrameCapture.note(shotName + ": no run of " + minimum + " " + CollisionRules.kindName(middle)
                        + " tiles between floor on this map");
                return;
            }
            int size = map.getTileSize();
            double y = (run.row() + 0.5) * size;
            double runStart = run.column() * size;
            double runEnd = (run.column() + run.length()) * size;
            // The player on the middle of the third floor tile before the run (80 px before it).
            player.placeAt(runStart - 2.5 * size, y);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            drowned = new StandingMonster(runEnd + (water ? 200 : 100), y, 171);
            zone.prepare(drowned);
            drowned.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            double margin = distanceToNonFloor(map, drowned.getFeetX(), drowned.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: run found on map %s, row %d, columns %d to %d: %d %s tiles (x %.0f to %.0f), floor before "
                            + "and after; player at %.0f,%.0f (%s); Drowned at %.0f,%.0f (%s, life %.1f, dead %b), "
                            + "%.0f px past the run, 0 px off the line (hit reach 34 px), %.1f px from the nearest "
                            + "non-floor tile (margin >= 15 px = %b)",
                    shotName, map.getName(), run.row(), run.column(), run.column() + run.length() - 1, run.length(),
                    CollisionRules.kindName(middle), runStart, runEnd, player.getFeetX(), player.getFeetY(),
                    CollisionRules.kindName(CollisionRules.kindAt(map, player.getFeetX(), player.getFeetY())),
                    drowned.getFeetX(), drowned.getFeetY(),
                    CollisionRules.kindName(CollisionRules.kindAt(map, drowned.getFeetX(), drowned.getFeetY())),
                    drowned.getLife(), drowned.isDead(), drowned.getFeetX() - runEnd, margin, margin >= 15));
        }

        // Fired SETTLE updates after the set-up: the jump there paints a screen of new ground
        // at once, and the FPS shown in the shot counts the frames of the second before it.
        private void fire(Player player, SkillEffects effects) {
            fireball = fireballStats(player);
            lifeBefore = drowned.getLife();
            stoppedBefore = effects.getStoppedByTerrain();
            effects.addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireball);
            flying = true;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: Fireball fired with SkillEffects.addProjectileNow from %.0f,%.0f, angle 0 (along the run), "
                            + "fire %.1f to %.1f, physical %.1f to %.1f; projectiles flying = %d",
                    shotName, player.getFeetX(), player.getFeetY(), fireball.minFire, fireball.maxFire,
                    fireball.minPhysical, fireball.maxPhysical, effects.countProjectiles()));
        }

        // Called after each update while the first Fireball flies.
        private void follow(ExileGame game, SkillEffects effects, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            java.util.List<double[]> positions = effects.getProjectilePositions();
            int size = map.getTileSize();
            if (!positions.isEmpty()) {
                double[] at = positions.get(0);
                char kind = CollisionRules.kindAt(map, at[0], at[1]);
                int column = (int) Math.floor(at[0] / size);
                if (kind == ZoneMap.WATER) {
                    waterColumns.add(column);
                }
                // Kept and written in one note when the projectile ends: each note opens and
                // closes notes.txt, which would slow the frames shown in the shot.
                flight.add(String.format(java.util.Locale.ROOT,
                        "%s: update %d: projectile at %s, tile %d,%d %s (frame before: %.2f ms)",
                        shotName, updatesInZone, xy(at), column, run.row(), CollisionRules.kindName(kind),
                        game.getLastFrameMillis()));
                boolean shootNow;
                if (water) {
                    // Over the middle of the water strip.
                    shootNow = kind == ZoneMap.WATER && column >= run.column() + run.length() / 2;
                } else {
                    // The next step's middle or end point is rock: this is its last update.
                    shootNow = CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, at[0] + 6.5, at[1])
                            || CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, at[0] + 13, at[1]);
                }
                if (shootNow && !shot) {
                    shot = true;
                    FrameCapture.request(shotName);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: shot at update %d: %s, projectile at %s over %s, Drowned life %.1f / %.1f, "
                                    + "FPS shown %d",
                            shotName, updatesInZone, water ? "the Fireball in the air above the water strip"
                                    : "the Fireball the update before it ends at the rock",
                            xy(at), CollisionRules.kindName(kind), drowned.getLife(), drowned.getMaximumLife(),
                            game.getFps()));
                }
                return;
            }
            flying = false;
            FrameCapture.note(String.join(System.lineSeparator(), flight));
            double[] end = effects.getLastEnd();
            int stopped = effects.getStoppedByTerrain() - stoppedBefore;
            boolean hit = drowned.getLife() < lifeBefore;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: projectile ended at update %d at %s (tile %s); countProjectiles = %d right after",
                    shotName, updatesInZone, xy(end), CollisionRules.kindName(CollisionRules.kindAt(map, end[0], end[1])),
                    effects.countProjectiles()));
            if (water) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: water tiles crossed = %d (columns %s, need >= 4 -> %b), stoppedByTerrain = %d, hit = %b, "
                                + "Drowned life before %.2f, after %.2f (after < before = %b)",
                        shotName, waterColumns.size(), waterColumns, waterColumns.size() >= 4, stopped, hit, lifeBefore,
                        drowned.getLife(), drowned.getLife() < lifeBefore));
                // AC6: from now on a Fireball is always in the air (fired again as soon as one
                // ends); the Drowned is taken away so the shots fly their whole range.
                zone.getInstance().removeMonsterNow(drowned);
                speedStart = updatesInZone;
            } else {
                double edge = run.column() * size;
                boolean inFirstRock = end[0] >= edge && end[0] < edge + size;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: stoppedByTerrain = %d, hit = %b, Drowned life before %.2f, after %.2f (unchanged = %b); "
                                + "end x %.1f, first rock tile x %.0f to %.0f: inside it = %b, %.1f px past its edge "
                                + "(within 14 px = %b)",
                        shotName, stopped, hit, lifeBefore, drowned.getLife(), drowned.getLife() == lifeBefore, end[0],
                        edge, edge + size, inFirstRock, end[0] - edge, end[0] - edge <= 14));
                speedStart = updatesInZone;
            }
        }

        private void speed(ExileGame game, Player player, SkillEffects effects, int updatesInZone) {
            if (!water) {
                if (updatesInZone == speedStart + 3) {
                    zone(game).getInstance().removeMonsterNow(drowned);
                    game.stop();
                }
                return;
            }
            int done = updatesInZone - speedStart;
            if (done > 1) {
                // The frame before this update (its update and draw), with a projectile flying.
                frames.add(game.getLastFrameMillis());
            }
            if (done <= SPEED_UPDATES) {
                if (effects.countProjectiles() == 0) {
                    effects.addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireball);
                }
                updatesWithProjectile++;
                return;
            }
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frames.size());
            FrameCapture.note(frameTimeSummary(shotName + ": frame times with a Fireball in the air", frames));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: %d updates with a projectile in the air; average %.2f ms < 16.7 = %b, slowest %.2f ms < 50 = %b",
                    shotName, updatesWithProjectile, average, average < 16.7, slowest, slowest < 50));
            game.stop();
        }

        private static ZoneScene zone(ExileGame game) {
            return game.getCurrentZone();
        }
    }

    // projectile_allies, one case after the other on a straight run of floor near the spawn:
    // (a) a PLAYER Fireball from 100 px behind the player through its position (shot here);
    // (b) a MONSTER projectile at the player from 200 px; (c) the same with a living Drowned
    // halfway; (d) a PLAYER Fireball reaching two Drowned 20 px apart in the same update, the
    // farther one first in the monster list. Each case waits for its projectile to end.
    private static class ProjectileAllies implements CaptureScenario {
        private static final String SHOT = "projectile_allies";
        private static final int SETUP = 30;
        // A monster's shot with a fixed hit, so the life it takes can be checked exactly.
        private static final double MONSTER_HIT = 5;
        private int phase;
        private int phaseStart;
        private double lifeBefore;
        private boolean playerHitSeen;
        private Monster blocker;
        private Monster near;
        private Monster far;
        private double nearBefore;
        private double farBefore;
        private boolean shot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < SETUP) {
                return;
            }
            Player player = game.getPlayer();
            SkillEffects effects = effectsOf(zone);
            int since = updatesInZone - phaseStart;
            switch (phase) {
                case 0 -> {
                    clearForCombat(zone);
                    ZoneMap map = zone.getInstance().getMap();
                    TileRun run = findRun(map, ZoneMap.FLOOR, 14, Integer.MAX_VALUE, 0, 0);
                    if (run == null) {
                        FrameCapture.note(SHOT + ": no straight run of 14 floor tiles on this map");
                        game.stop();
                        return;
                    }
                    int size = map.getTileSize();
                    player.placeAt((run.column() + 5.5) * size, (run.row() + 0.5) * size);
                    player.face(Engine.Facing.DOWN);
                    paintGroundAround(zone, player);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: floor run row %d, columns %d to %d; player at %.0f,%.0f, life %.2f / %d",
                            SHOT, run.row(), run.column(), run.column() + run.length() - 1, player.getFeetX(),
                            player.getFeetY(), player.getLife(), player.getMaximumLife()));
                    // (a)
                    lifeBefore = player.getLife();
                    effects.addProjectileNow(player.getFeetX() - 100, player.getFeetY(), 0, fireballStats(player));
                    next(updatesInZone);
                }
                case 1 -> {
                    java.util.List<double[]> positions = effects.getProjectilePositions();
                    double[] at = positions.isEmpty() ? null : positions.get(0);
                    if (at != null && !shot && Math.abs(at[0] - player.getFeetX()) <= 6.5) {
                        shot = true;
                        FrameCapture.request(SHOT);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: shot during case (a), update %d: PLAYER projectile at %s passing the player at "
                                        + "%.1f,%.1f; player life %.2f (before %.2f)",
                                SHOT, since, xy(at), player.getFeetX(), player.getFeetY(), player.getLife(), lifeBefore));
                    }
                    if (since == 10) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (a) PLAYER projectile from 100 px behind the player: 10 updates later "
                                        + "projectile at %s (still flying = %b, %.1f px past the player), player life "
                                        + "%.2f -> %.2f, player hit = %b",
                                SHOT, xy(at), at != null, at == null ? 0 : at[0] - player.getFeetX(), lifeBefore,
                                player.getLife(), player.getLife() < lifeBefore));
                    }
                    if (since >= 10 && at == null) {
                        // (b)
                        lifeBefore = player.getLife();
                        effects.addProjectileNow(player.getFeetX() + 200, player.getFeetY(), Math.PI, monsterShot(),
                                CollisionRules.Side.MONSTER);
                        next(updatesInZone);
                    }
                }
                case 2 -> {
                    if (effects.countProjectiles() == 0) {
                        double expected = player.afterDefences(Damage.physical(MONSTER_HIT));
                        double lost = lifeBefore - player.getLife();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (b) MONSTER projectile from 200 px at the player (%d updates): damage %.1f "
                                        + "physical, %.2f after armour %.0f; player life %.2f -> %.2f (lost %.2f), "
                                        + "player hit = %b, lost = logged damage after armour: %b",
                                SHOT, since, MONSTER_HIT, expected, player.getArmour(), lifeBefore, player.getLife(),
                                lost, lost > 0, Math.abs(lost - expected) <= 0.01));
                        // (c)
                        blocker = new StandingMonster(player.getFeetX() + 100, player.getFeetY(), 172);
                        addMonster(zone, blocker);
                        nearBefore = blocker.getLife();
                        lifeBefore = player.getLife();
                        effects.addProjectileNow(player.getFeetX() + 200, player.getFeetY(), Math.PI, monsterShot(),
                                CollisionRules.Side.MONSTER);
                        next(updatesInZone);
                    }
                }
                case 3 -> {
                    if (effects.countProjectiles() == 0) {
                        double lost = lifeBefore - player.getLife();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (c) MONSTER projectile from 200 px with a living Drowned at 100 px on its "
                                        + "path: Drowned life %.2f -> %.2f, monster hit = %b; player life %.2f -> %.2f, "
                                        + "player hit afterwards = %b",
                                SHOT, nearBefore, blocker.getLife(), blocker.getLife() < nearBefore, lifeBefore,
                                player.getLife(), lost > 0));
                        zone.getInstance().removeMonsterNow(blocker);
                        // (d): the projectile's first step brings it 10 px before the nearer
                        // Drowned and 30 px before the farther one, both within the 34 px reach.
                        double nearX = player.getFeetX() + 150;
                        double y = player.getFeetY();
                        far = new StandingMonster(nearX + 20, y, 173);
                        near = new StandingMonster(nearX, y, 174);
                        addMonster(zone, far);
                        addMonster(zone, near);
                        nearBefore = near.getLife();
                        farBefore = far.getLife();
                        java.util.List<Monster> list = zone.getInstance().getMonsters();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (d) two Drowned 20 px apart at x %.0f (nearer) and %.0f (farther); monster "
                                        + "list index: farther %d, nearer %d (farther first = %b)",
                                SHOT, near.getFeetX(), far.getFeetX(), list.indexOf(far), list.indexOf(near),
                                list.indexOf(far) < list.indexOf(near)));
                        effects.addProjectileNow(nearX - 23, y, 0, fireballStats(player));
                        next(updatesInZone);
                    }
                }
                case 4 -> {
                    if (effects.countProjectiles() == 0) {
                        boolean nearHit = near.getLife() < nearBefore;
                        boolean farHit = far.getLife() < farBefore;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (d) PLAYER Fireball ended at %s after %d update(s): nearer life %.2f -> %.2f, "
                                        + "farther life %.2f -> %.2f; first hit = %s, other's life unchanged = %b",
                                SHOT, xy(effects.getLastEnd()), since, nearBefore, near.getLife(), farBefore,
                                far.getLife(), nearHit && !farHit ? "nearer" : farHit ? "farther" : "none", !farHit));
                        zone.getInstance().removeMonsterNow(near);
                        zone.getInstance().removeMonsterNow(far);
                        // (e): a Drowned 5 px behind the projectile's start. After the first
                        // 13 px step it is 18 px from the projectile (inside the 34 px reach)
                        // but behind it, so not on its path.
                        double behindX = player.getFeetX() + 150;
                        blocker = new StandingMonster(behindX, player.getFeetY(), 175);
                        addMonster(zone, blocker);
                        nearBefore = blocker.getLife();
                        effects.addProjectileNow(behindX + 5, player.getFeetY(), 0, fireballStats(player));
                        next(updatesInZone);
                    }
                }
                case 5 -> {
                    if (since == 1) {
                        java.util.List<double[]> positions = effects.getProjectilePositions();
                        double[] at = positions.isEmpty() ? null : positions.get(0);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (e) PLAYER Fireball fired 5 px in front of a Drowned: after its first step it "
                                        + "is at %s, %.1f px from the Drowned (reach 34 px), still flying = %b",
                                SHOT, xy(at), at == null ? 0 : Math.hypot(at[0] - blocker.getFeetX(),
                                        at[1] - blocker.getFeetY()), at != null));
                    }
                    if (effects.countProjectiles() == 0) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (e) projectile ended at %s; Drowned behind its start life %.2f -> %.2f, "
                                        + "hit = %b (a monster behind the projectile is not on its path)",
                                SHOT, xy(effects.getLastEnd()), nearBefore, blocker.getLife(),
                                blocker.getLife() < nearBefore));
                        zone.getInstance().removeMonsterNow(blocker);
                        next(updatesInZone);
                    }
                }
                default -> {
                    if (since == 2) {
                        game.stop();
                    }
                }
            }
        }

        private void next(int updatesInZone) {
            phase++;
            phaseStart = updatesInZone;
        }

        private static SkillStats monsterShot() {
            SkillStats stats = new SkillStats();
            stats.minPhysical = MONSTER_HIT;
            stats.maxPhysical = MONSTER_HIT;
            return stats;
        }

        private static void addMonster(ZoneScene zone, Monster monster) {
            zone.prepare(monster);
            monster.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(monster);
        }
    }

    // What the three attack-by-clicking scenarios share.

    // A direction from the player with open ground all along a straight line this long (the
    // player's body fits every 8 px), trying sideways directions first so the far end stays
    // on screen; NaN if none.
    private static double openDirection(ZoneScene zone, Player player, double length) {
        double[] tries = {0, Math.PI, Math.PI / 12, -Math.PI / 12, Math.PI * 11 / 12, -Math.PI * 11 / 12,
                Math.PI / 6, -Math.PI / 6, Math.PI * 5 / 6, -Math.PI * 5 / 6, Math.PI / 4, -Math.PI / 4,
                Math.PI * 3 / 4, -Math.PI * 3 / 4};
        for (double angle : tries) {
            boolean open = true;
            for (double step = 0; step <= length && open; step += 8) {
                open = zone.isOpenGround(player.getFeetX() + Math.cos(angle) * step,
                        player.getFeetY() + Math.sin(angle) * step);
            }
            if (open) {
                return angle;
            }
        }
        return Double.NaN;
    }

    // Moves the player to open ground near where it is from which a line of this length is
    // open, and returns that line's direction (NaN if no place was found).
    private static double placeForLine(ZoneScene zone, Player player, double length) {
        double startX = player.getFeetX();
        double startY = player.getFeetY();
        for (int ring = 0; ring <= 12; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dy = -ring; dy <= ring; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != ring
                            || !zone.isOpenGround(startX + dx * 100, startY + dy * 100)) {
                        continue;
                    }
                    player.placeAt(startX + dx * 100, startY + dy * 100);
                    double angle = openDirection(zone, player, length);
                    if (!Double.isNaN(angle)) {
                        paintGroundAround(zone, player);
                        return angle;
                    }
                }
            }
        }
        player.placeAt(startX, startY);
        return Double.NaN;
    }

    // A standing Drowned this far from the player in this direction, loaded and facing it.
    private static StandingMonster standingAt(ZoneScene zone, Player player, double angle, double distance,
                                              long seed) {
        StandingMonster monster = new StandingMonster(0, 0, seed);
        monster.placeAt(player.getFeetX() + Math.cos(angle) * distance, player.getFeetY() + Math.sin(angle) * distance);
        zone.prepare(monster);
        monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                player.getFeetY() - monster.getFeetY()));
        zone.getInstance().addMonsterNow(monster);
        return monster;
    }

    // The mouse over a world point (the camera as the zone centres it on the player).
    private static void pointAtWorld(ExileGame game, ZoneScene zone, double x, double y) {
        zone.getCamera().centerOn(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
        game.getMouse().placeAt(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y));
    }

    private static double feetDistance(Creature a, Creature b) {
        return Math.hypot(a.getFeetX() - b.getFeetX(), a.getFeetY() - b.getFeetY());
    }

    private static String f1(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    // AC1-AC3, AC7: the reach from the tables; a click on a Drowned 400 px away walks into
    // reach and swings (bare hands, then the Driftwood Club); a click on the ground walks
    // without a swing; a click on the open inventory neither walks nor attacks.
    private static class AttackClick implements CaptureScenario {
        private static final String NAME = "attack_click";
        private static final int GIVE_UP = 400;
        private int step;
        private int stepAt;
        private double angle;
        private double lineX;
        private double lineY;
        private Item club;
        private StandingMonster drowned;
        private int swingsBefore;
        private int pressedAt;
        private double groundX;
        private double groundY;
        private double startX;
        private double startY;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            boolean armed = player.getEquipment().get(EquipmentSlot.MAIN_HAND) != null;
            String weapon = armed ? "Driftwood Club" : "bare hands";
            if (step == 0) {
                if (updatesInZone == 30) {
                    clearForCombat(zone);
                    noteReach();
                    angle = placeForLine(zone, player, 420);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 420 px found near the spawn");
                        game.stop();
                        return;
                    }
                    lineX = player.getFeetX();
                    lineY = player.getFeetY();
                    club = player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: player at %.0f,%.0f, open line towards %.0f degrees; main hand emptied (bare hands), "
                                    + "player reach %d units = %s px", NAME, lineX, lineY, Math.toDegrees(angle),
                            player.getReachUnits(), f1(player.getReach())));
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1, 5 -> {
                    backToLine(zone, player);
                    drowned = standingAt(zone, player, angle, 400, step == 1 ? 51 : 52);
                    next(updatesInZone, 2);
                }
                case 2, 6 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getSwingCount();
                    pressedAt = updatesInZone;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: %s: Drowned placed %s px away (feet to feet), mouse pressed on its body at %d,%d",
                            NAME, weapon, f1(feetDistance(player, drowned)), game.getMouse().getX(), game.getMouse().getY()));
                    next(updatesInZone, 1);
                }
                case 3, 7 -> {
                    if (updatesInZone == pressedAt + 1) {
                        if (step == 3) {
                            FrameCapture.request("attack_click_start");
                        }
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s%s: one update after the click: target = %s, player state %s, %s px from the Drowned, "
                                        + "swings %d", step == 3 ? "attack_click_start" : NAME, step == 3 ? "" : " (club)",
                                zone.getAttackTarget() == drowned ? "the Drowned" : "none", player.getState(),
                                f1(feetDistance(player, drowned)), zone.getSwingCount() - swingsBefore));
                    }
                    if (zone.getSwingCount() > swingsBefore) {
                        double distance = feetDistance(player, drowned);
                        if (step == 3) {
                            FrameCapture.request("attack_click_swing");
                        }
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: %s: started swing at %s px, reach = %s, in reach = %b, at least 40 = %b; %d updates "
                                        + "after the click; player state %s facing %s (towards the Drowned = %b)",
                                NAME, weapon, f1(distance), f1(player.getReach()), distance <= player.getReach(),
                                distance >= 40, updatesInZone - pressedAt, player.getState(), player.getFacing(),
                                Engine.Facing.fromVector(drowned.getFeetX() - player.getFeetX(),
                                        drowned.getFeetY() - player.getFeetY()) == player.getFacing()));
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": " + weapon + ": no swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 1);
                    }
                }
                case 4, 8 -> {
                    FrameCapture.note(NAME + ": " + weapon + ": button released, target after release = "
                            + (zone.getAttackTarget() == null ? "none" : "the Drowned"));
                    zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 10));
                    if (step == 4) {
                        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                    }
                    next(updatesInZone, 60);
                }
                case 9 -> {
                    zone.getInstance().removeMonstersNowIf(Monster::isDead);
                    backToLine(zone, player);
                    groundX = lineX + Math.cos(angle) * 300;
                    groundY = lineY + Math.sin(angle) * 300;
                    pointAtWorld(game, zone, groundX, groundY);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getSwingCount();
                    next(updatesInZone, 1);
                }
                case 10 -> {
                    game.getMouse().setLeftPressed(false);
                    next(updatesInZone, 120);
                }
                case 11 -> {
                    double left = Math.hypot(groundX - player.getFeetX(), groundY - player.getFeetY());
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: click on empty ground 300 px away (Driftwood Club): player arrived %s px from it "
                                    + "(within 6 = %b), swings = %d, target = %s", NAME, f1(left), left <= 6,
                            zone.getSwingCount() - swingsBefore, zone.getAttackTarget() == null ? "none" : "a monster"));
                    game.getGamePad().press(KeyEvent.VK_I);
                    next(updatesInZone, 1);
                }
                case 12 -> {
                    game.getGamePad().release(KeyEvent.VK_I);
                    next(updatesInZone, 3);
                }
                case 13 -> {
                    // A Drowned stands right under the click point inside the inventory.
                    int sx = zone.getInventoryLeft() + 40;
                    int sy = 600;
                    drowned = new StandingMonster(zone.getCamera().toWorldX(sx), zone.getCamera().toWorldY(sy) + 50, 53);
                    zone.prepare(drowned);
                    zone.getInstance().addMonsterNow(drowned);
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    swingsBefore = zone.getSwingCount();
                    game.getMouse().placeAt(sx, sy);
                    game.getMouse().setLeftPressed(true);
                    FrameCapture.note(NAME + ": inventory open = " + zone.isInventoryOpen() + "; pressed at " + sx + ","
                            + sy + " inside it, over a Drowned behind the window");
                    next(updatesInZone, 30);
                }
                case 14 -> {
                    double moved = Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: click taken by the open inventory, held 30 updates: moved %s px (walked = %b), "
                                    + "target = %s, swings = %d", NAME, f1(moved), moved >= 2,
                            zone.getAttackTarget() == null ? "none" : "a monster", zone.getSwingCount() - swingsBefore));
                    game.getMouse().setLeftPressed(false);
                    game.getMouse().release();
                    zone.getInstance().removeMonsterNow(drowned);
                    next(updatesInZone, 2);
                }
                default -> game.stop();
            }
        }

        // Back at the start of the open line, standing, with nowhere to walk; the items the
        // killed Drowned dropped are taken away so no label is under a later click.
        private void backToLine(ZoneScene zone, Player player) {
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                zone.getInstance().removeGroundItemNow(item);
            }
            player.placeAt(lineX, lineY);
            zone.walkTo(lineX, lineY);
            paintGroundAround(zone, player);
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }

        // AC3: the reach in units from the tables and in pixels from the code.
        private static void noteReach() {
            Player bare = new Player(CharacterClass.MARAUDER, 0, 0);
            int bareUnits = bare.getReachUnits();
            double barePixels = bare.getReach();
            bare.getEquipment().equip(EquipmentSlot.MAIN_HAND, new Item(ItemBase.DRIFTWOOD_CLUB));
            int clubUnits = bare.getReachUnits();
            double clubPixels = bare.getReach();
            boolean equal = bareUnits == 8 && clubUnits == 11 && Math.abs(barePixels - 69.6) <= 0.5
                    && Math.abs(clubPixels - 95.7) <= 0.5;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "reach: unarmed %d units (Characters r0 MaxAttackDistance 8), Driftwood Club %d units "
                            + "(WeaponTypes r173 RangeMax 11), scale %.1f px per unit -> %.1f px and %.1f px "
                            + "(expected 69.6 and 95.7 within 0.5) -> equal = %b",
                    bareUnits, clubUnits, Player.PIXELS_PER_UNIT, barePixels, clubPixels, equal));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "reach: the blow lands up to ZoneScene's swing reach (130 px) >= the longest start reach %.1f = %b",
                    clubPixels, 130 >= clubPixels));
        }
    }

    // AC4, AC5, AC8: the button held on a Drowned with plenty of life, then the cursor moved
    // 300 px away onto the ground: the player keeps swinging at it and doesn't walk; after
    // it dies the swings stop although the button is still down. Then a second Drowned:
    // released mid-swing, the swing ends and no new one starts. Then a quick click (one
    // update down) on a third: the player walks up and swings once. Frame times of the
    // first 300 updates.
    private static class AttackHold implements CaptureScenario {
        private static final String NAME = "attack_hold";
        private static final int SETUP = 30;
        private static final int FRAMES = 300;
        private static final int GIVE_UP = 300;
        // The cursor slides off the Drowned this many updates into the first swing, as it does in
        // play while the character is already hitting; that swing is still under way when it leaves.
        private static final int CURSOR_LEAVES_AFTER = 30;
        // AC4's window: 60 updates with the cursor off the Drowned and the button held.
        private static final int SPEC_WINDOW = 60;
        // The button stays down this long after the cursor left, before the Drowned is killed.
        private static final int HOLD_WINDOW = 120;
        private static final double UPDATES_PER_MILLI = 60 / 1000.0;
        private int cursorLeftAt;
        private int swingsAtLeave;
        private boolean swingUnderWayAtLeave;
        private int step;
        private int stepAt;
        private double angle;
        private double lineX;
        private double lineY;
        private StandingMonster drowned;
        private int pressedAt;
        private int swingsBefore;
        private int firstSwingAt;
        private int secondSwingAt;
        private int swingsAtFirst;
        private double swingX;
        private double swingY;
        private double farthest;
        private boolean keptEveryUpdate;
        private int killedAt;
        private int swingsAtKill;
        private boolean finishedSwing;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone > SETUP + 1 && frames.size() < FRAMES) {
                frames.add(game.getLastFrameMillis());
                if (frames.size() == FRAMES) {
                    noteFrames();
                }
            }
            if (step == 0) {
                if (updatesInZone == SETUP) {
                    clearForCombat(zone);
                    angle = placeForLine(zone, player, 200);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 200 px found near the spawn");
                        game.stop();
                        return;
                    }
                    lineX = player.getFeetX();
                    lineY = player.getFeetY();
                    drowned = sturdyDrowned(zone, player, 150, 61);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Driftwood Club (reach %s px, %d ms per attack; swing animation %d updates at rate 1); "
                                    + "Drowned with %.0f life, not attacking, placed %s px away",
                            NAME, f1(player.getReach()), player.getAttackTimeMillis(),
                            player.getStateDuration(Creature.State.ATTACK), drowned.getMaximumLife(),
                            f1(feetDistance(player, drowned))));
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getSwingCount();
                    next(updatesInZone, 1);
                }
                case 2 -> {
                    if (zone.getSwingCount() > swingsBefore) {
                        firstSwingAt = updatesInZone;
                        swingsAtFirst = zone.getSwingCount() - 1;
                        swingX = player.getFeetX();
                        swingY = player.getFeetY();
                        keptEveryUpdate = true;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: first swing %d updates after the press, at %s px from the Drowned",
                                NAME, updatesInZone - pressedAt, f1(feetDistance(player, drowned))));
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": no swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.stop();
                    }
                }
                case 3 -> {
                    keptEveryUpdate &= zone.getAttackTarget() == drowned;
                    farthest = Math.max(farthest, Math.hypot(player.getFeetX() - swingX, player.getFeetY() - swingY));
                    if (secondSwingAt == 0 && zone.getSwingCount() - swingsAtFirst == 2) {
                        secondSwingAt = updatesInZone;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: second swing %d updates after the first = %.0f ms (the club's attack time %d ms, "
                                        + "WeaponTypes r173 Speed 690)", NAME, secondSwingAt - firstSwingAt,
                                (secondSwingAt - firstSwingAt) * 1000.0 / 60, player.getAttackTimeMillis()));
                    }
                    if (updatesInZone == firstSwingAt + CURSOR_LEAVES_AFTER) {
                        // 300 px from the Drowned, on the far side of the player.
                        double cursorX = drowned.getFeetX() - Math.cos(angle) * 300;
                        double cursorY = drowned.getFeetY() - Math.sin(angle) * 300;
                        pointAtWorld(game, zone, cursorX, cursorY);
                        cursorLeftAt = updatesInZone;
                        swingsAtLeave = zone.getSwingCount();
                        swingUnderWayAtLeave = player.getState() == Creature.State.ATTACK;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: %d updates into the first swing (still swinging = %b) the cursor moved to %d,%d: "
                                        + "%s px from the Drowned, open ground there = %b, monster under it = %s",
                                NAME, CURSOR_LEAVES_AFTER, swingUnderWayAtLeave, game.getMouse().getX(),
                                game.getMouse().getY(),
                                f1(Math.hypot(cursorX - drowned.getFeetX(), cursorY - drowned.getFeetY())),
                                zone.isOpenGround(cursorX, cursorY),
                                zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == null ? "none" : "one"));
                    }
                    if (cursorLeftAt > 0 && updatesInZone == cursorLeftAt + 30) {
                        FrameCapture.request("attack_hold");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "attack_hold.png: 30 updates after the cursor left the Drowned: target kept = %b, player "
                                        + "state %s, cursor at %d,%d", zone.getAttackTarget() == drowned,
                                player.getState(), game.getMouse().getX(), game.getMouse().getY()));
                    }
                    if (cursorLeftAt > 0 && updatesInZone == cursorLeftAt + SPEC_WINDOW - 1) {
                        // The 60 updates with the cursor off (0 to 59 after it left): the swing that was
                        // under way when it left, plus the ones started inside, at the club's own pace.
                        int started = zone.getSwingCount() - swingsAtLeave;
                        int swings = started + (swingUnderWayAtLeave ? 1 : 0);
                        double perAttack = player.getAttackTimeMillis() * UPDATES_PER_MILLI;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: AC4: button held, cursor 300 px off the Drowned for %d updates: swings = %d "
                                        + "(at least 3 = %b: 1 under way when the cursor left = %b, %d started inside, one "
                                        + "every %d ms = %.1f updates, WeaponTypes r173 Speed 690); target kept = %b; player "
                                        + "moved at most %s px from where it first swung -> player walked toward cursor = %b; "
                                        + "Drowned life %.0f / %.0f",
                                NAME, SPEC_WINDOW, swings, swings >= 3, swingUnderWayAtLeave, started,
                                player.getAttackTimeMillis(), perAttack, keptEveryUpdate, f1(farthest), farthest >= 20,
                                drowned.getLife(), drowned.getMaximumLife()));
                    }
                    if (cursorLeftAt > 0 && updatesInZone >= cursorLeftAt + HOLD_WINDOW) {
                        int started = zone.getSwingCount() - swingsAtLeave;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: still held after %d updates with the cursor off: %d more swings started, target "
                                        + "kept = %b, player walked toward cursor = %b",
                                NAME, HOLD_WINDOW, started, keptEveryUpdate, farthest >= 20));
                        zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 10));
                        killedAt = updatesInZone;
                        swingsAtKill = zone.getSwingCount();
                        swingX = player.getFeetX();
                        swingY = player.getFeetY();
                        next(updatesInZone, 1);
                    }
                }
                case 4 -> {
                    if (updatesInZone == killedAt + 1) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: Drowned killed with a strike (dead = %b), one update later: target cleared = %b",
                                NAME, drowned.isDead(), zone.getAttackTarget() == null));
                    }
                    if (updatesInZone >= killedAt + 30) {
                        double moved = Math.hypot(player.getFeetX() - swingX, player.getFeetY() - swingY);
                        int swings = zone.getSwingCount() - swingsAtKill;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: button still held 30 updates after the kill: target = %s, swings started = %d "
                                        + "(stopped swinging = %b), player moved %s px, player state %s",
                                NAME, zone.getAttackTarget() == null ? "none" : "a monster", swings, swings == 0,
                                f1(moved), player.getState()));
                        game.getMouse().setLeftPressed(false);
                        next(updatesInZone, 2);
                    }
                }
                case 5 -> {
                    // A second Drowned, to let the button go while it still lives.
                    zone.getInstance().removeMonstersNowIf(Monster::isDead);
                    backToLine(zone, player);
                    drowned = sturdyDrowned(zone, player, 150, 62);
                    next(updatesInZone, 2);
                }
                case 6 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getSwingCount();
                    next(updatesInZone, 1);
                }
                case 7 -> {
                    // Two swings, then let go 10 updates into the second.
                    if (zone.getSwingCount() >= swingsBefore + 2 && player.getState() == Creature.State.ATTACK
                            && player.getStateUpdates() >= 10) {
                        game.getMouse().setLeftPressed(false);
                        swingsAtKill = zone.getSwingCount();
                        killedAt = updatesInZone;
                        finishedSwing = false;
                        next(updatesInZone, 1);
                    } else if (updatesInZone > pressedAt + GIVE_UP) {
                        FrameCapture.note(NAME + ": no second swing within " + GIVE_UP + " updates  <-- WRONG");
                        game.stop();
                    }
                }
                case 8 -> {
                    if (updatesInZone == killedAt + 1) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: second Drowned (alive, %.0f life): button released 10 updates into a swing: target "
                                        + "after release = %s, swing in progress still playing = %b",
                                NAME, drowned.getLife(), zone.getAttackTarget() == null ? "none" : "the Drowned",
                                player.getState() == Creature.State.ATTACK));
                    }
                    finishedSwing |= player.getState() != Creature.State.ATTACK;
                    if (updatesInZone >= killedAt + 90) {
                        int swings = zone.getSwingCount() - swingsAtKill;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: 90 updates after the release: the swing in progress ended = %b, new swings = %d "
                                        + "(no new swing = %b), Drowned alive = %b",
                                NAME, finishedSwing, swings, swings == 0, !drowned.isDead()));
                        next(updatesInZone, 1);
                    }
                }
                case 9 -> {
                    // A quick click (one update down) on a third Drowned, 200 px away.
                    zone.getInstance().removeMonsterNow(drowned);
                    backToLine(zone, player);
                    drowned = sturdyDrowned(zone, player, 200, 63);
                    next(updatesInZone, 2);
                }
                case 10 -> {
                    pointAt(game, zone, drowned);
                    game.getMouse().setLeftPressed(true);
                    swingsBefore = zone.getSwingCount();
                    pressedAt = updatesInZone;
                    next(updatesInZone, 1);
                }
                case 11 -> {
                    game.getMouse().setLeftPressed(false);
                    next(updatesInZone, 200);
                }
                case 12 -> {
                    int swings = zone.getSwingCount() - swingsBefore;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: quick click (button down 1 update) on a Drowned 200 px away: 200 updates later the "
                                    + "player is %s px from it, swings = %d (one = %b), target = %s",
                            NAME, f1(feetDistance(player, drowned)), swings, swings == 1,
                            zone.getAttackTarget() == null ? "none" : "the Drowned"));
                    zone.getInstance().removeMonsterNow(drowned);
                    game.getMouse().release();
                    next(updatesInZone, 2);
                }
                default -> {
                    if (frames.size() >= FRAMES) {
                        game.stop();
                    }
                }
            }
        }

        // A standing Drowned that doesn't fight back, with life for many blows.
        private StandingMonster sturdyDrowned(ZoneScene zone, Player player, double distance, long seed) {
            StandingMonster monster = standingAt(zone, player, angle, distance, seed);
            monster.maximumLife = 100000;
            monster.refillLife();
            return monster;
        }

        private void backToLine(ZoneScene zone, Player player) {
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                zone.getInstance().removeGroundItemNow(item);
            }
            player.placeAt(lineX, lineY);
            zone.walkTo(lineX, lineY);
            paintGroundAround(zone, player);
        }

        private void noteFrames() {
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / frames.size();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: frame time over %d updates: average %.2f ms (under 16.7 = %b), slowest %.2f ms (under 50 = %b)",
                    NAME, frames.size(), average, average < 16.7, slowest, slowest < 50));
            FrameCapture.note(frameTimeSummary(NAME + " frame time (update + draw)", frames));
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }
    }

    // AC6: Shift held and the button down on empty ground 400 px away: the player swings
    // toward the cursor where it stands, a Drowned out of reach keeps its life. Then a Drowned
    // placed in reach toward the cursor loses life to those swings.
    private static class AttackShift implements CaptureScenario {
        private static final String NAME = "attack_shift";
        private static final String SHOT = "attack_shift";
        private int step;
        private int stepAt;
        private double angle;
        private double cursorX;
        private double cursorY;
        private double startX;
        private double startY;
        private double farthest;
        private int pressedAt;
        private int swingsBefore;
        private StandingMonster far;
        private StandingMonster near;
        private double nearLife;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (step == 0) {
                if (updatesInZone == 30) {
                    clearForCombat(zone);
                    angle = placeForLine(zone, player, 420);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 420 px found near the spawn");
                        game.stop();
                        return;
                    }
                    cursorX = player.getFeetX() + Math.cos(angle) * 400;
                    cursorY = player.getFeetY() + Math.sin(angle) * 400;
                    // Out of reach, to one side, where the swing toward the cursor can't touch it.
                    far = standingAt(zone, player, angle - Math.PI / 2, 260, 71);
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    next(updatesInZone, 2);
                }
                return;
            }
            if (updatesInZone < stepAt) {
                return;
            }
            switch (step) {
                case 1 -> {
                    pointAtWorld(game, zone, cursorX, cursorY);
                    game.getGamePad().press(KeyEvent.VK_SHIFT);
                    game.getMouse().setLeftPressed(true);
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    pressedAt = updatesInZone;
                    swingsBefore = zone.getSwingCount();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Shift held, button pressed on empty ground at %d,%d: %s px from the player (open ground "
                                    + "= %b, monster under it = %s); a Drowned stands %s px away to the side (reach %s px)",
                            NAME, game.getMouse().getX(), game.getMouse().getY(),
                            f1(Math.hypot(cursorX - startX, cursorY - startY)), zone.isOpenGround(cursorX, cursorY),
                            zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == null ? "none" : "one",
                            f1(feetDistance(player, far)), f1(player.getReach())));
                    next(updatesInZone, 1);
                }
                case 2 -> {
                    farthest = Math.max(farthest, Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY));
                    if (updatesInZone >= pressedAt + 60) {
                        int swings = zone.getSwingCount() - swingsBefore;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: 60 updates with Shift and the button held: player moved at most %s px -> moved = %b; "
                                        + "swings = %d (at least 2 = %b); target = %s; Drowned out of reach %.1f / %.0f "
                                        + "(full life = %b)",
                                NAME, f1(farthest), farthest >= 2, swings, swings >= 2,
                                zone.getAttackTarget() == null ? "none" : "a monster", far.getLife(), far.getMaximumLife(),
                                far.getLife() == far.getMaximumLife()));
                        next(updatesInZone, 0);
                    }
                }
                case 3 -> {
                    // The shot in the middle of a swing.
                    if (player.getState() == Creature.State.ATTACK && player.getStateProgress() >= 0.3) {
                        FrameCapture.request(SHOT);
                        Engine.Facing towards = Engine.Facing.fromVector(cursorX - player.getFeetX(),
                                cursorY - player.getFeetY());
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: player state %s, facing %s, towards the cursor = %b; moved %s px since the press; "
                                        + "Drowned out of reach %.1f / %.0f (full life = %b)",
                                SHOT, player.getState(), player.getFacing(), towards == player.getFacing(),
                                f1(Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY)), far.getLife(),
                                far.getMaximumLife(), far.getLife() == far.getMaximumLife()));
                        next(updatesInZone, 2);
                    } else if (updatesInZone > pressedAt + 200) {
                        FrameCapture.note(SHOT + ": no swing pose found  <-- WRONG");
                        next(updatesInZone, 2);
                    }
                }
                case 4 -> {
                    // In reach and in the swing's cone: toward the cursor, 60 px away.
                    near = standingAt(zone, player, angle, 60, 72);
                    near.maximumLife = 1000;
                    near.refillLife();
                    nearLife = near.getLife();
                    swingsBefore = zone.getSwingCount();
                    next(updatesInZone, 60);
                }
                case 5 -> {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: a Drowned placed %s px away toward the cursor (in reach and in the cone), 60 more updates "
                                    + "with Shift held: swings %d, its life %.1f -> %.1f (dropped = %b); player moved at "
                                    + "most %s px in all; target = %s",
                            NAME, f1(feetDistance(player, near)), zone.getSwingCount() - swingsBefore, nearLife,
                            near.getLife(), near.getLife() < nearLife,
                            f1(Math.max(farthest, Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY))),
                            zone.getAttackTarget() == null ? "none" : "a monster"));
                    game.getMouse().setLeftPressed(false);
                    game.getGamePad().release(KeyEvent.VK_SHIFT);
                    game.getMouse().release();
                    next(updatesInZone, 2);
                }
                default -> game.stop();
            }
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }
    }

    // Currency scenarios: a list of steps run one after the other once the zone has loaded
    // (monsters cleared, the bag emptied, the inventory open). Clicks go through the real
    // mouse path: the button is held for one update, then let go.
    private abstract static class CurrencyScript implements CaptureScenario {
        // Clicks at the same place closer than the double click time would count as one.
        protected static final int CLICK_GAP = 30;
        protected ExileGame game;
        protected ZoneScene zone;
        protected Player player;
        protected InventoryPanel panel;
        protected Inventory bag;
        private final java.util.List<Runnable> steps = new java.util.ArrayList<>();
        private final java.util.List<Integer> waits = new java.util.ArrayList<>();
        private int index;
        private int nextAt;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < 30) {
                return;
            }
            if (zone == null) {
                this.game = game;
                zone = current;
                player = game.getPlayer();
                panel = zone.getInventoryPanel();
                bag = player.getInventory();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                if (clearsBag()) {
                    for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                        bag.remove(placed.item());
                    }
                }
                if (!panel.isOpen()) {
                    panel.toggle();
                }
                game.getMouse().placeAt(300, 300);
                setUp();
                nextAt = updatesInZone + 2;
            }
            everyUpdate();
            if (updatesInZone < nextAt) {
                return;
            }
            if (index >= steps.size()) {
                game.stop();
                return;
            }
            int wait = waits.get(index);
            steps.get(index++).run();
            nextAt = updatesInZone + wait;
        }

        // Fills the bag and lists the steps.
        protected abstract void setUp();

        // False for a scenario of the real start: the kit's bag (3 Scrolls of Wisdom) stays.
        protected boolean clearsBag() {
            return true;
        }

        protected void everyUpdate() {
        }

        protected void then(int wait, Runnable step) {
            steps.add(step);
            waits.add(wait);
        }

        protected void leftClick(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                game.getMouse().placeAt(point.x, point.y);
                game.getMouse().setLeftPressed(true);
            });
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
        }

        protected void rightClick(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                game.getMouse().placeAt(point.x, point.y);
                game.getMouse().setRightPressed(true);
            });
            then(2, () -> game.getMouse().setRightPressed(false));
        }

        protected java.util.function.Supplier<java.awt.Point> cell(int column, int row) {
            return () -> panel.cellCentre(column, row);
        }

        protected void put(Item item, int column, int row) {
            if (!bag.place(item, column, row)) {
                FrameCapture.note("could not place " + item.getName() + " at " + column + "," + row + "  <-- WRONG");
            }
        }

        protected Item stackAt(int column, int row) {
            Inventory.Placed placed = bag.at(column, row);
            return placed == null ? null : placed.item();
        }

        protected static String count(Item item) {
            return item == null ? "none" : String.valueOf(item.getStackSize());
        }

        // Name, rarity, modifiers (P: prefix, S: suffix) and sockets ("R-G B": "-" is a link).
        protected static String describe(Item item) {
            StringBuilder text = new StringBuilder(item.getName() + " (" + item.getRarity() + ", "
                    + item.getAffixes().size() + " modifiers: ");
            for (int i = 0; i < item.getAffixes().size(); i++) {
                Item.Affix affix = item.getAffixes().get(i);
                text.append(i == 0 ? "" : "; ").append(affix.prefix() ? "P " : "S ").append(affix.text());
            }
            return text.append("; sockets ").append(sockets(item)).append(")").toString();
        }

        protected static String sockets(Item item) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < item.getSockets().size(); i++) {
                text.append(item.getSockets().get(i).getColour().name().charAt(0));
                if (i + 1 < item.getSockets().size()) {
                    text.append(item.isLinkedToNext(i) ? "-" : " ");
                }
            }
            return text.isEmpty() ? "none" : text.toString();
        }

        protected static int count(Item item, boolean prefix) {
            int found = 0;
            for (Item.Affix affix : item.getAffixes()) {
                if (affix.prefix() == prefix) {
                    found++;
                }
            }
            return found;
        }
    }

    // AC1-AC3, AC9: stacks of 3 Scrolls of Wisdom, 12 Orbs of Transmutation and 1 Orb of
    // Alteration in the open bag; the Transmutation tooltip; adding, dropping and Shift + click
    // through the real click path; frame times with 10 stacks in the bag.
    private static class CurrencyStacks extends CurrencyScript {
        private static final String NAME = "currency_stacks";
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private boolean measuring;

        @Override
        protected void setUp() {
            put(new Item(ItemBase.SCROLL_OF_WISDOM, 3), 0, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 12), 1, 0);
            put(new Item(ItemBase.ORB_OF_ALTERATION), 2, 0);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: shot %s, inventory open = %b; cell (0,0) %s x%s, cell (1,0) %s x%s, cell (2,0) %s x%s; "
                                + "each 1x1 = %b; count drawn white, %d px, top left of the cell; cell is %d px",
                        NAME, NAME, panel.isOpen(), stackAt(0, 0).getName(), count(stackAt(0, 0)),
                        stackAt(1, 0).getName(), count(stackAt(1, 0)), stackAt(2, 0).getName(), count(stackAt(2, 0)),
                        stackAt(0, 0).getWidth() == 1 && stackAt(1, 0).getWidth() == 1 && stackAt(2, 0).getHeight() == 1,
                        22, panel.cellCentre(1, 0).x - panel.cellCentre(0, 0).x));
            });
            then(1, () -> {
                java.awt.Point over = panel.cellCentre(1, 0);
                game.getMouse().placeAt(over.x, over.y);
            });
            then(6, () -> {
                FrameCapture.request(NAME + "_tooltip");
                Currency row = ItemBase.ORB_OF_TRANSMUTATION.getCurrency();
                FrameCapture.note(NAME + "_tooltip: hovered " + panel.itemAt(game.getMouse().getX(), game.getMouse().getY())
                        .getName() + ": \"Stack Size: " + count(stackAt(1, 0)) + " / " + stackAt(1, 0).getMaxStackSize()
                        + "\", \"" + row.description() + "\", \"" + row.directions() + "\" (CurrencyItems row 9)");
            });
            then(1, () -> game.getMouse().placeAt(300, 300));
            // Adding 5 Scrolls to a bag holding a stack of 38.
            then(2, () -> {
                stackAt(0, 0).setStackSize(38);
                Item five = new Item(ItemBase.SCROLL_OF_WISDOM, 5);
                boolean added = bag.add(five);
                java.util.List<Integer> sizes = bag.stackSizes(ItemBase.SCROLL_OF_WISDOM);
                FrameCapture.note(NAME + ": 5 Scrolls of Wisdom added to a stack of 38: added = " + added
                        + ", stack sizes after add = " + sizes + " (expected [40, 3] = " + sizes.equals(java.util.List.of(40, 3)) + ")");
                // A stack of 30 Transmutation next to the stack (now 20), to be dropped on it.
                stackAt(1, 0).setStackSize(20);
                put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 30), 4, 0);
            });
            leftClick(cell(4, 0));
            then(1, () -> FrameCapture.note(NAME + ": clicked the stack of 30: on the cursor " + count(panel.getHeld())));
            leftClick(cell(1, 0));
            then(1, () -> FrameCapture.note(NAME + ": dropped the 30 on the stack of 20 Transmutation: bag stack "
                    + count(stackAt(1, 0)) + ", left on the cursor " + count(panel.getHeld()) + " (expected 40 and 10 = "
                    + ("40".equals(count(stackAt(1, 0))) && "10".equals(count(panel.getHeld()))) + ")"));
            // The 10 left on the cursor dropped on the now full stack: nothing changes, no swap.
            leftClick(cell(1, 0));
            then(1, () -> FrameCapture.note(NAME + ": the 10 dropped on the full stack of 40: bag stack " + count(stackAt(1, 0))
                    + ", cursor " + count(panel.getHeld()) + " (unchanged, no swap = "
                    + ("40".equals(count(stackAt(1, 0))) && "10".equals(count(panel.getHeld()))) + ")"));
            leftClick(cell(5, 0));
            // Shift + click on a stack of 4.
            then(2, () -> {
                stackAt(2, 0).setStackSize(4);
                game.getGamePad().press(KeyEvent.VK_SHIFT);
            });
            leftClick(cell(2, 0));
            then(1, () -> FrameCapture.note(NAME + ": Shift + click on a stack of 4 Alteration: bag " + count(stackAt(2, 0))
                    + ", cursor " + count(panel.getHeld()) + " (expected 3 and 1 = "
                    + ("3".equals(count(stackAt(2, 0))) && "1".equals(count(panel.getHeld()))) + ")"));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            then(2, () -> game.getGamePad().press(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            then(1, () -> FrameCapture.note(NAME + ": Shift + click on a stack of 1 at (6,0): cell now " + count(stackAt(6, 0))
                    + ", cursor " + (panel.getHeld() == null ? "empty" : panel.getHeld().getName() + " x" + count(panel.getHeld()))
                    + " (picked up whole, no split = " + (stackAt(6, 0) == null && panel.getHeld() != null
                    && panel.getHeld().getStackSize() == 1) + ")"));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            // AC9: 10 stacks in the bag, a stack hovered (its tooltip open), SAMPLE frame times.
            then(2, () -> {
                bag.add(new Item(ItemBase.PORTAL_SCROLL, 7));
                bag.add(new Item(ItemBase.ORB_OF_AUGMENTATION, 5));
                bag.add(new Item(ItemBase.ORB_OF_ALCHEMY, 2));
                bag.add(new Item(ItemBase.ORB_OF_SCOURING, 9));
                bag.add(new Item(ItemBase.SCROLL_FRAGMENT, 3));
                java.awt.Point over = panel.cellCentre(1, 0);
                game.getMouse().placeAt(over.x, over.y);
                FrameCapture.note(NAME + ": stacks in the bag for the frame times: " + bag.getItems().size());
                measuring = true;
            });
            then(SAMPLE, () -> {
            });
            then(2, () -> {
                measuring = false;
                FrameCapture.request(NAME + "_ten");
                FrameCapture.note(frameTimeSummary(NAME + ": inventory open, " + bag.getItems().size() + " stacks", frameMillis));
                FrameCapture.note(frameLimits(NAME + ": AC9", frameMillis));
            });
        }

        @Override
        protected void everyUpdate() {
            if (measuring) {
                frameMillis.add(game.getLastFrameMillis());
            }
        }
    }

    // AC4-AC7: a Rusted Sword with sockets and stacks of 3 of each orb; each orb used through
    // the real click path (right click the stack, left click the item).
    private static class CurrencyUse extends CurrencyScript {
        private static final String NAME = "currency_use";
        // Stack cells: Transmutation, Augmentation, Alteration, Alchemy, Scouring.
        private static final int TRANS = 2;
        private static final int AUG = 3;
        private static final int ALT = 4;
        private static final int ALCH = 5;
        private static final int SCOUR = 6;
        private final ItemGenerator setup = new ItemGenerator(new java.util.Random(11));
        private Item sword;
        private Item hat;
        private Item shield;
        private String swordSockets;
        private String before;
        private int stackBefore;
        private int lifeBefore;
        private final java.util.Set<String> alterationSets = new java.util.HashSet<>();
        private boolean alterationCountsOk = true;

        @Override
        protected void setUp() {
            sword = new Item(ItemBase.RUSTED_SWORD);
            sword.setSockets(java.util.List.of(SocketColour.RED, SocketColour.GREEN, SocketColour.RED), new boolean[]{true, false, false});
            swordSockets = sockets(sword);
            put(sword, 0, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 3), TRANS, 0);
            put(new Item(ItemBase.ORB_OF_AUGMENTATION, 3), AUG, 0);
            put(new Item(ItemBase.ORB_OF_ALTERATION, 3), ALT, 0);
            put(new Item(ItemBase.ORB_OF_ALCHEMY, 3), ALCH, 0);
            put(new Item(ItemBase.ORB_OF_SCOURING, 3), SCOUR, 0);
            // Test items: a magic Iron Hat with one modifier (bag), a magic shield with one
            // suffix (worn; a shield's only prefix is +life, so Augmentation gives life).
            do {
                hat = setup.make(ItemBase.IRON_HAT, Rarity.MAGIC);
            } while (hat.getAffixes().size() != 1);
            put(hat, 8, 0);
            do {
                shield = setup.make(ItemBase.SPLINTERED_TOWER_SHIELD, Rarity.MAGIC);
            } while (shield.getAffixes().size() != 1 || shield.getAffixes().get(0).prefix());
            player.getEquipment().equip(EquipmentSlot.OFF_HAND, shield);

            // AC4: Transmutation on the normal sword.
            use(TRANS, () -> panel.cellCentre(0, 1), sword, "Transmutation on the normal sword");
            then(1, () -> FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC4: sword now %s; modifiers 1-2 = %b, prefixes %d <= 1 and suffixes %d <= 1 = %b; stack %d -> %s "
                            + "(3 -> 2 = %b); sockets %s -> %s unchanged = %b",
                    NAME, describe(sword), sword.getAffixes().size() >= 1 && sword.getAffixes().size() <= 2,
                    count(sword, true), count(sword, false), count(sword, true) <= 1 && count(sword, false) <= 1,
                    stackBefore, count(stackAt(TRANS, 0)), "2".equals(count(stackAt(TRANS, 0))), swordSockets,
                    sockets(sword), swordSockets.equals(sockets(sword)))));
            // The same orb on the now magic sword: nothing happens, the orb stays in use.
            use(TRANS, () -> panel.cellCentre(0, 1), sword, "Transmutation on the magic sword");
            then(1, () -> FrameCapture.note(NAME + ": AC4: Transmutation on a magic item: item " + describe(sword)
                    + ", unchanged = " + before.equals(describe(sword)) + ", stack " + count(stackAt(TRANS, 0))
                    + " (still 2 = " + "2".equals(count(stackAt(TRANS, 0))) + "), use mode still on = " + panel.isUsing()
                    + " -> invalid target = " + (before.equals(describe(sword)) && "2".equals(count(stackAt(TRANS, 0)))
                    ? "no change" : "CHANGED  <-- WRONG")));
            rightClick(() -> panel.cellCentre(0, 1));
            then(1, () -> FrameCapture.note(NAME + ": a second right click: use mode on = " + panel.isUsing()
                    + ", stack " + count(stackAt(TRANS, 0)) + " (nothing spent)"));
            rightClick(cell(TRANS, 0));
            then(1, () -> {
                FrameCapture.note(NAME + ": right click on Transmutation again: use mode on = " + panel.isUsing()
                        + "; Escape pressed");
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> FrameCapture.note(NAME + ": after Escape: use mode on = " + panel.isUsing() + ", stack "
                    + count(stackAt(TRANS, 0)) + ", game still running"));

            // AC5: Augmentation on the hat with one modifier, then again with two.
            use(AUG, () -> panel.cellCentre(8, 0), hat, "Augmentation on the hat with one modifier");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Augmentation: hat " + before + " -> " + describe(hat)
                    + "; 2 modifiers = " + (hat.getAffixes().size() == 2) + ", one prefix and one suffix = "
                    + (count(hat, true) == 1 && count(hat, false) == 1) + "; stack " + stackBefore + " -> "
                    + count(stackAt(AUG, 0))));
            use(AUG, () -> panel.cellCentre(8, 0), hat, "Augmentation on the hat with two modifiers");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Augmentation on a magic item with two modifiers: unchanged = "
                    + before.equals(describe(hat)) + ", stack " + stackBefore + " -> " + count(stackAt(AUG, 0))
                    + " (unchanged = " + String.valueOf(stackBefore).equals(count(stackAt(AUG, 0))) + ")"));
            // A second right click puts the orb away.
            rightClick(cell(8, 0));

            // AC6: Augmentation on the worn shield (one suffix): its new prefix is +life.
            then(1, () -> lifeBefore = player.getMaximumLife());
            use(AUG, () -> panel.slotCentre(EquipmentSlot.OFF_HAND), shield, "Augmentation on the worn shield");
            then(1, () -> {
                int value = 0;
                for (Item.Affix affix : shield.getAffixes()) {
                    if (affix.modifier().stat() == Stat.MAXIMUM_LIFE) {
                        value += (int) affix.modifier().value();
                    }
                }
                FrameCapture.note(NAME + ": AC6: worn shield " + before + " -> " + describe(shield));
                FrameCapture.note(NAME + ": AC6: max life before = " + lifeBefore + ", after = " + player.getMaximumLife()
                        + " (" + lifeBefore + " + " + value + "), equal = " + (player.getMaximumLife() == lifeBefore + value
                        && value > 0));
            });

            // AC7: Alteration in use over the magic sword (shot), then applied (shot).
            rightClick(cell(ALT, 0));
            then(1, () -> {
                java.awt.Point over = panel.cellCentre(0, 1);
                game.getMouse().placeAt(over.x, over.y);
                before = describe(sword);
                stackBefore = stackAt(ALT, 0).getStackSize();
            });
            then(4, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": shot " + NAME + ": use mode on = " + panel.isUsing() + " with "
                        + panel.getUsing().getName() + " (drawn at the cursor), cursor over " + describe(sword)
                        + "; Alteration stack " + stackBefore);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
            then(4, () -> {
                FrameCapture.request(NAME + "_after");
                FrameCapture.note(NAME + ": shot " + NAME + "_after: sword " + before + " -> " + describe(sword)
                        + "; Alteration stack " + stackBefore + " -> " + count(stackAt(ALT, 0)) + "; use mode on = "
                        + panel.isUsing());
            });
            // AC5: 20 Alterations on the sword (the stack is topped up for the test).
            then(1, () -> stackAt(ALT, 0).setStackSize(20));
            for (int i = 0; i < 20; i++) {
                rightClick(cell(ALT, 0));
                leftClick(() -> panel.cellCentre(0, 1));
                then(1, () -> {
                    alterationSets.add(describe(sword));
                    int mods = sword.getAffixes().size();
                    alterationCountsOk &= mods >= 1 && mods <= 2 && count(sword, true) <= 1 && count(sword, false) <= 1;
                });
            }
            then(1, () -> FrameCapture.note(NAME + ": AC5: 20 Alterations: " + alterationSets.size()
                    + " different modifier sets (at least 3 = " + (alterationSets.size() >= 3) + "), always 1-2 modifiers = "
                    + alterationCountsOk + ", stack 20 -> " + (stackAt(ALT, 0) == null ? "0 (used up: the cell is empty)"
                    : count(stackAt(ALT, 0))) + ", sockets " + sockets(sword)));

            // AC5: Scouring, Alchemy, Scouring on the sword.
            use(SCOUR, () -> panel.cellCentre(0, 1), sword, "Scouring on the magic sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Scouring: " + before + " -> " + describe(sword)
                    + "; 0 modifiers = " + sword.getAffixes().isEmpty() + ", base name again = "
                    + sword.getName().equals("Rusted Sword") + ", normal = " + (sword.getRarity() == Rarity.NORMAL)));
            use(ALCH, () -> panel.cellCentre(0, 1), sword, "Alchemy on the normal sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Alchemy: " + describe(sword) + "; rare = "
                    + (sword.getRarity() == Rarity.RARE) + ", 4-6 modifiers = " + (sword.getAffixes().size() >= 4
                    && sword.getAffixes().size() <= 6) + ", prefixes <= 3 and suffixes <= 3 = "
                    + (count(sword, true) <= 3 && count(sword, false) <= 3) + "; stack " + stackBefore + " -> "
                    + count(stackAt(ALCH, 0))));
            use(SCOUR, () -> panel.cellCentre(0, 1), sword, "Scouring on the rare sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Scouring on the rare: " + describe(sword) + "; 0 modifiers = "
                    + sword.getAffixes().isEmpty() + ", base name again = " + sword.getName().equals("Rusted Sword")
                    + "; stack " + stackBefore + " -> " + count(stackAt(SCOUR, 0)) + "; sockets " + swordSockets + " -> "
                    + sockets(sword) + " unchanged = " + swordSockets.equals(sockets(sword))));
            then(1, () -> FrameCapture.note(NAME + ": right click on a Scroll of Wisdom: see the console "
                    + "(\"Scroll of Wisdom: no use yet\")"));
            then(1, () -> put(new Item(ItemBase.SCROLL_OF_WISDOM, 2), 7, 3));
            rightClick(cell(7, 3));
            then(1, () -> FrameCapture.note(NAME + ": after the right click on the Scroll of Wisdom: use mode on = "
                    + panel.isUsing() + ", stack " + count(stackAt(7, 3)) + " (nothing happens)"));

            // AC9 regression: the older inventory and socketing actions still work after the change
            // (a gem into the sword's red socket and out again, then a double click equips the sword).
            then(1, () -> put(ItemGenerator.gem(GemType.GROUND_SLAM), 10, 3));
            leftClick(cell(10, 3));
            leftClick(() -> panel.cellCentre(0, 0));
            then(1, () -> FrameCapture.note(NAME + ": regression: Ground Slam clicked onto the sword's first (red) socket: "
                    + "socketed = " + (sword.getSockets().get(0).getGem() != null) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName())));
            rightClick(() -> panel.cellCentre(0, 0));
            then(1, () -> FrameCapture.note(NAME + ": regression: right click on the socketed gem: socket empty = "
                    + (sword.getSockets().get(0).getGem() == null) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName())));
            leftClick(cell(10, 3));
            then(1, () -> game.getMouse().placeAt(panel.cellCentre(0, 1).x, panel.cellCentre(0, 1).y));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> FrameCapture.note(NAME + ": regression: double click on the sword: worn in "
                    + player.getEquipment().slotOf(sword) + ", main hand now "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty"
                    : player.getEquipment().get(EquipmentSlot.MAIN_HAND).getName()) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName()) + ", bag items " + bag.getItems().size()));
        }

        // Right click on the orb stack in that bag column (row 0), then a left click on the target.
        private void use(int column, java.util.function.Supplier<java.awt.Point> target, Item item, String what) {
            then(1, () -> {
                before = describe(item);
                stackBefore = stackAt(column, 0).getStackSize();
            });
            rightClick(cell(column, 0));
            then(1, () -> FrameCapture.note(NAME + ": " + what + ": right click on " + stackAt(column, 0).getName()
                    + " -> use mode on = " + panel.isUsing()));
            leftClick(target);
        }
    }

    // AC8: 4 Scroll Fragments and 19 Transmutation Shards (and a stack of 5 Transmutation);
    // one of each added.
    private static class CurrencyShards extends CurrencyScript {
        private static final String NAME = "currency_shards";

        @Override
        protected void setUp() {
            put(new Item(ItemBase.SCROLL_FRAGMENT, 4), 0, 0);
            put(new Item(ItemBase.TRANSMUTATION_SHARD, 19), 1, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 5), 3, 0);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": before: fragments = " + bag.count(ItemBase.SCROLL_FRAGMENT) + ", scrolls = "
                        + bag.count(ItemBase.SCROLL_OF_WISDOM) + ", shards = " + bag.count(ItemBase.TRANSMUTATION_SHARD)
                        + ", Transmutation stacks " + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION)
                        + " (4 fragments stay 4 = " + (bag.count(ItemBase.SCROLL_FRAGMENT) == 4)
                        + ", 19 shards stay 19 = " + (bag.count(ItemBase.TRANSMUTATION_SHARD) == 19) + ")");
            });
            then(2, () -> {
                int scrolls = bag.count(ItemBase.SCROLL_OF_WISDOM);
                bag.add(new Item(ItemBase.SCROLL_FRAGMENT));
                Inventory.Placed cell = bag.at(0, 0);
                FrameCapture.note(NAME + ": a fifth Scroll Fragment added: fragments = " + bag.count(ItemBase.SCROLL_FRAGMENT)
                        + ", scrolls +" + (bag.count(ItemBase.SCROLL_OF_WISDOM) - scrolls) + " (" + scrolls + " -> "
                        + bag.count(ItemBase.SCROLL_OF_WISDOM) + "); cell (0,0) now holds "
                        + (cell == null ? "nothing" : cell.item().getName() + " x" + cell.item().getStackSize()));
            });
            then(2, () -> {
                java.util.List<Integer> before = bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION);
                bag.add(new Item(ItemBase.TRANSMUTATION_SHARD));
                Inventory.Placed cell = bag.at(1, 0);
                FrameCapture.note(NAME + ": the 20th Transmutation Shard added: shards = "
                        + bag.count(ItemBase.TRANSMUTATION_SHARD) + ", Transmutation stacks " + before + " -> "
                        + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION) + " (merged into the existing stack, count +1 = "
                        + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION).equals(java.util.List.of(before.get(0) + 1))
                        + "); cell (1,0) now holds " + (cell == null ? "nothing" : cell.item().getName()));
            });
            then(6, () -> FrameCapture.request(NAME + "_after"));
        }
    }

    // --- The real starting kit (C03) ---

    private static final EquipmentSlot[] KIT_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5, EquipmentSlot.MAIN_HAND};

    // "FLASK_1=Small Life Flask, ..., MAIN_HAND=empty".
    static String kitEquipment(Player player) {
        StringBuilder text = new StringBuilder();
        for (EquipmentSlot slot : KIT_SLOTS) {
            Item item = player.getEquipment().get(slot);
            text.append(text.length() == 0 ? "" : ", ").append(slot).append('=')
                    .append(item == null ? "empty" : item.getName());
        }
        return text.toString();
    }

    // "[Scroll of Wisdom x3, Plate Vest]" (stacks with their count).
    static String kitBag(Player player) {
        StringBuilder text = new StringBuilder("[");
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            Item item = placed.item();
            text.append(text.length() == 1 ? "" : ", ").append(item.getName())
                    .append(item.getBase().isCurrency() ? " x" + item.getStackSize() : "");
        }
        return text.append(']').toString();
    }

    // Gems in the bag, socketed in the bag's items and in every equipped item.
    static int gemsAnywhere(Player player) {
        int gems = 0;
        java.util.List<Item> items = new java.util.ArrayList<>();
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            items.add(placed.item());
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (player.getEquipment().get(slot) != null) {
                items.add(player.getEquipment().get(slot));
            }
        }
        for (Item item : items) {
            gems += item.getBase().getGem() != null ? 1 : 0;
            for (Item.Socket socket : item.getSockets()) {
                gems += socket.getGem() != null ? 1 : 0;
            }
        }
        return gems;
    }

    static String kitAttack(Player player) {
        return "attack damage " + player.getAttackMinDamage() + "-" + player.getAttackMaxDamage()
                + ", attack time " + player.getAttackTimeMillis() + " ms";
    }

    // "sockets = 2, colours RED RED, linked = true, gems null null".
    static String kitSockets(Item item) {
        StringBuilder colours = new StringBuilder();
        StringBuilder gems = new StringBuilder();
        for (Item.Socket socket : item.getSockets()) {
            colours.append(' ').append(socket.getColour());
            gems.append(' ').append(socket.getGem() == null ? "null" : socket.getGem().getName());
        }
        return "sockets = " + item.getSockets().size() + ", colours" + colours
                + ", linked = " + (item.getSockets().size() == 2 && item.isLinkedToNext(0)) + ", gems" + gems;
    }

    static int countClubs(Player player) {
        int clubs = 0;
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            clubs += placed.item().getBase() == ItemBase.DRIFTWOOD_CLUB ? 1 : 0;
        }
        return clubs;
    }

    // A new game with the real kit: the inventory open (AC1, AC2), then closed with the club
    // on the ground (AC3), then 300 updates timed (AC7).
    private static class StartingKitNewGame implements CaptureScenario {
        private static final int TIMED_FROM = 61;
        private static final int TIMED_UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            int inventory = java.awt.event.KeyEvent.VK_I;
            if (updatesInZone >= TIMED_FROM && updatesInZone < TIMED_FROM + TIMED_UPDATES) {
                frames.add(game.getLastFrameMillis());
            }
            switch (updatesInZone) {
                // The mouse away from the windows, the labels and the HUD.
                case 5 -> game.getMouse().placeAt(1100, 250);
                case 20 -> pressKey(game, inventory, true);
                case 22 -> pressKey(game, inventory, false);
                case 28 -> {
                    FrameCapture.request("starting_kit_new_game");
                    FrameCapture.note("starting_kit_new_game: inventory open = " + zone.isInventoryOpen());
                    FrameCapture.note("equipment: " + kitEquipment(player));
                    FrameCapture.note("bag = " + kitBag(player) + " (" + player.getInventory().getItems().size()
                            + " item); a Scroll of Wisdom stack holds up to " + ItemBase.SCROLL_OF_WISDOM.getMaxStack());
                    FrameCapture.note("gems anywhere = " + gemsAnywhere(player) + ", skills = " + player.getSkills().size()
                            + ", skill bar slot 1 = " + player.getSkillBar().skillIn(0, player.getSkills()));
                    for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                            EquipmentSlot.FLASK_5}) {
                        Item flask = player.getEquipment().get(slot);
                        FrameCapture.note(slot + " charges " + flask.getCharges() + " (full = "
                                + (flask.getCharges() == flask.getBase().getMaxCharges()) + ")");
                    }
                    FrameCapture.note("bare hands: " + kitAttack(player) + " (B03 / Characters row 0: 2-8, 833 ms)");
                }
                case 32 -> pressKey(game, inventory, true);
                case 34 -> pressKey(game, inventory, false);
                case 40 -> {
                    FrameCapture.request("starting_kit_ground");
                    java.util.List<GroundItem> items = zone.getInstance().getGroundItems();
                    FrameCapture.note("starting_kit_ground: inventory open = " + zone.isInventoryOpen()
                            + ", ground items = " + items.size());
                    for (GroundItem item : items) {
                        ZoneMap map = zone.getInstance().getMap();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "ground: %s at %.0f,%.0f, distance = %.0f px from the player's feet (%.0f,%.0f),"
                                        + " %.0f px from the spawn point, open ground = %b",
                                item.item().getName(), item.x(), item.y(),
                                Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                                player.getFeetX(), player.getFeetY(),
                                Math.hypot(item.x() - map.getSpawnX(), item.y() - map.getSpawnY()),
                                zone.isOpenGround(item.x(), item.y())));
                    }
                }
                case TIMED_FROM + TIMED_UPDATES -> {
                    FrameCapture.note(frameTimeSummary("frame time over updates " + TIMED_FROM + "-"
                            + (TIMED_FROM + TIMED_UPDATES - 1), frames));
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // The club on the ground: its sockets, a click on its label (the real click path) that
    // walks to it and picks it up, equipping it (AC4); then leaving and coming back through
    // the cache (AC5): picked up -> 0 items; a new game whose club stays -> 1 item; a zone
    // built again as a new game on the kept instance -> still 1.
    private static class StartingKitPickup implements CaptureScenario {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private int phase;
        private int wait;
        private GroundItem club;
        private AreaInstance first;
        private double startX;
        private double startY;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            Player player = game.getPlayer();
            switch (phase) {
                case 0 -> {
                    if (zone == null || updatesInZone < 20) {
                        return;
                    }
                    first = zone.getInstance();
                    club = first.getGroundItems().get(0);
                    FrameCapture.note("ground items = " + first.getGroundItems().size() + ": " + club.item().getName()
                            + ", " + kitSockets(club.item()));
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    // The label is drawn from 34 to 4 px above the item's spot.
                    int x = zone.getCamera().toScreenX(club.x());
                    int y = zone.getCamera().toScreenY(club.y()) - 19;
                    clickAt(game, new java.awt.Point(x, y));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "click on the label at screen %d,%d; player at %.0f,%.0f, %.0f px from the club",
                            x, y, startX, startY, Math.hypot(club.x() - startX, club.y() - startY)));
                    phase = 1;
                }
                case 1 -> {
                    if (++wait == 3) {
                        game.getMouse().setLeftPressed(false);
                        game.getMouse().placeAt(1100, 250);
                    }
                    if (wait == 6) {
                        FrameCapture.request("starting_kit_pickup_walk");
                    }
                    if (!first.getGroundItems().isEmpty() && wait < 300) {
                        return;
                    }
                    boolean inBag = player.getInventory().getItems().stream().anyMatch(p -> p.item() == club.item());
                    boolean onCursor = zone.getInventoryPanel().getHeld() == club.item();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "after %d updates: ground items = %d, player walked %.0f px (now %.0f px from where the club"
                                    + " lay), club in the bag = %b, on the cursor = %b",
                            wait, first.getGroundItems().size(), Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY),
                            Math.hypot(player.getFeetX() - club.x(), player.getFeetY() - club.y()), inBag, onCursor));
                    FrameCapture.note("before equipping: " + kitAttack(player));
                    wait = 0;
                    phase = 2;
                }
                case 2 -> {
                    // Equipped through the inventory window, as a player does it: open it,
                    // click the club in the bag (it goes on the cursor), click the weapon slot.
                    InventoryPanel panel = zone.getInventoryPanel();
                    ++wait;
                    if (wait == 1 || wait == 3) {
                        pressKey(game, java.awt.event.KeyEvent.VK_I, wait == 1);
                    } else if (wait == 6) {
                        Inventory.Placed placed = player.getInventory().getItems().stream()
                                .filter(p -> p.item() == club.item()).findFirst().orElse(null);
                        if (placed == null) {
                            FrameCapture.note("the club is not in the bag: cannot equip it");
                            game.stop();
                            return;
                        }
                        clickAt(game, panel.cellCentre(placed.column(), placed.row()));
                    } else if (wait == 8 || wait == 12) {
                        game.getMouse().setLeftPressed(false);
                    } else if (wait == 10) {
                        FrameCapture.note("clicked the club in the bag: on the cursor = " + (panel.getHeld() == club.item()));
                        clickAt(game, panel.slotCentre(EquipmentSlot.MAIN_HAND));
                    } else if (wait == 14) {
                        game.getMouse().placeAt(1100, 250);
                        Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                        FrameCapture.note("clicked the weapon slot: MAIN_HAND = " + (hand == null ? "empty" : hand.getName())
                                + " (the picked-up club = " + (hand == club.item()) + "), cursor empty = "
                                + (panel.getHeld() == null) + ", bag = " + kitBag(player));
                        FrameCapture.note("club equipped in MAIN_HAND: " + kitAttack(player)
                                + " (WeaponTypes row 173: 6-8, 690 ms)");
                    } else if (wait == 18) {
                        FrameCapture.request("starting_kit_pickup");
                    } else if (wait == 20) {
                        // Run 1: the club was picked up; out and back within 10 minutes.
                        game.leaveToBlankScreen();
                        now[0] += 2 * MINUTE;
                        phase = 3;
                    }
                }
                case 3 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelTo("1_1_1");
                        phase = 4;
                    }
                }
                case 4 -> {
                    // The shot is written after the next drawn frame: the zone is left 10
                    // updates later, so the picture shows the Strand and not the blank screen.
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    if (updatesInZone == 5) {
                        FrameCapture.note("run 1 (club picked up), back after 2 min: same instance = "
                                + (zone.getInstance() == first) + ", ground items = " + zone.getInstance().getGroundItems().size());
                        FrameCapture.request("starting_kit_return_picked_up");
                    }
                    if (updatesInZone < 15) {
                        return;
                    }
                    // Run 2 needs a new game whose club stays on the ground: the kept instance
                    // expires (clock +11 min) and the Strand is entered as a new game.
                    game.leaveToBlankScreen();
                    now[0] += 11 * MINUTE;
                    phase = 5;
                }
                case 5 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelToAsNewGame("1_1_1");
                        phase = 6;
                    }
                }
                case 6 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    FrameCapture.note("run 2, entered as a new game after the old instance expired: fresh instance = "
                            + (zone.getInstance() != first) + ", ground items = "
                            + zone.getInstance().getGroundItems().size() + " (this club is not picked up)");
                    first = zone.getInstance();
                    game.leaveToBlankScreen();
                    now[0] += 2 * MINUTE;
                    phase = 7;
                }
                case 7 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelTo("1_1_1");
                        phase = 8;
                    }
                }
                case 8 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    if (updatesInZone == 5) {
                        GroundItem lying = zone.getInstance().getGroundItems().isEmpty() ? null
                                : zone.getInstance().getGroundItems().get(0);
                        FrameCapture.note("run 2 (club left on the ground), back after 2 min: same instance = "
                                + (zone.getInstance() == first) + ", ground items = " + zone.getInstance().getGroundItems().size()
                                + (lying == null ? "" : String.format(java.util.Locale.ROOT,
                                " (%s %.0f px from the player's feet)", lying.item().getName(),
                                Math.hypot(lying.x() - player.getFeetX(), lying.y() - player.getFeetY()))));
                        FrameCapture.request("starting_kit_return");
                    }
                    if (updatesInZone < 15) {
                        return;
                    }
                    game.leaveToBlankScreen();
                    now[0] += MINUTE;
                    phase = 9;
                }
                case 9 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        // A second new ZoneScene asking for the starting items, on the kept instance.
                        game.travelToAsNewGame("1_1_1");
                        phase = 10;
                    }
                }
                case 10 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    FrameCapture.note("a second new ZoneScene built as a new game on the same instance = "
                            + (zone.getInstance() == first) + ": ground items = " + zone.getInstance().getGroundItems().size()
                            + ", clubs on the ground = " + zone.getInstance().getGroundItems().stream()
                            .filter(g -> g.item().getBase() == ItemBase.DRIFTWOOD_CLUB).count());
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // The testing key (J) once: inventory shot and the gear (AC6); then once more: one club
    // equipped, the second in the bag.
    private static class StartingKitTesting implements CaptureScenario {
        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            int testing = java.awt.event.KeyEvent.VK_J;
            int inventory = java.awt.event.KeyEvent.VK_I;
            switch (updatesInZone) {
                case 5 -> game.getMouse().placeAt(1100, 250);
                case 10 -> FrameCapture.note("before the key: " + kitEquipment(player) + "; bag = " + kitBag(player));
                case 20 -> pressKey(game, testing, true);
                case 22 -> pressKey(game, testing, false);
                case 24 -> pressKey(game, inventory, true);
                case 26 -> pressKey(game, inventory, false);
                case 32 -> {
                    FrameCapture.request("starting_kit_testing");
                    Item club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                    Item vest = null;
                    int bagGems = 0;
                    for (Inventory.Placed placed : player.getInventory().getItems()) {
                        if (placed.item().getBase() == ItemBase.PLATE_VEST) {
                            vest = placed.item();
                        }
                        bagGems += placed.item().getBase().getGem() != null ? 1 : 0;
                    }
                    FrameCapture.note("after the testing key once: " + kitEquipment(player));
                    FrameCapture.note("MAIN_HAND " + (club == null ? "empty" : club.getName() + ", " + kitSockets(club)));
                    FrameCapture.note("bag = " + kitBag(player) + "; Plate Vest sockets = "
                            + (vest == null ? "none" : vest.getSockets().size()) + ", gems in the bag = " + bagGems);
                    StringBuilder skills = new StringBuilder();
                    for (Skill skill : player.getSkills()) {
                        skills.append(skills.length() == 0 ? "" : ", ").append(skill.getGem().getName())
                                .append(" supported by ").append(skill.describeSupports());
                    }
                    FrameCapture.note("skills = [" + skills + "], " + kitAttack(player));
                }
                case 36 -> pressKey(game, testing, true);
                case 38 -> pressKey(game, testing, false);
                case 42 -> {
                    Item club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                    FrameCapture.note("after the testing key twice: equipped clubs = "
                            + (club != null && club.getBase() == ItemBase.DRIFTWOOD_CLUB ? 1 : 0)
                            + ", bag clubs = " + countClubs(player) + "; " + kitEquipment(player));
                    FrameCapture.note("bag = " + kitBag(player));
                    FrameCapture.request("starting_kit_testing_twice");
                }
                case 46 -> game.stop();
                default -> { }
            }
        }
    }

    // UI kit scenarios (spec 020): the inventory closed, the test panel opened with its key (U)
    // through the game pad, then steps through the real mouse path of the zone.
    private abstract static class UiKitScript extends CurrencyScript {
        protected UiKitTestPanel kit;

        @Override
        protected void setUp() {
            panel.close();
            kit = zone.getUiKitPanel();
            game.getMouse().placeAt(250, 600);
            // Y: U opens the quest journal since spec 024.
            then(1, () -> pressKey(game, KeyEvent.VK_Y, true));
            then(3, () -> pressKey(game, KeyEvent.VK_Y, false));
            then(1, () -> FrameCapture.note(name() + ": test panel opened with Y = " + kit.isOpen() + ", at ("
                    + kit.getLeft() + ", " + kit.getTop() + ") size " + kit.getWidth() + " x " + kit.getHeight()
                    + ", centre (" + (kit.getLeft() + kit.getWidth() / 2) + ", " + (kit.getTop() + kit.getHeight() / 2)
                    + ") on the 1920x1080 screen; pieces at scale " + UiPanel.KIT_SCALE));
            script();
        }

        protected abstract String name();

        protected abstract void script();

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        protected static java.awt.Point centre(java.awt.Rectangle box) {
            return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
        }

        protected static String xy(java.awt.Point point) {
            return "(" + point.x + ", " + point.y + ")";
        }

        protected String walkTarget() {
            java.awt.geom.Point2D target = zone.getWalkTarget();
            return target == null ? "none" : "(" + Math.round(target.getX()) + ", " + Math.round(target.getY()) + ")";
        }

        protected String playerPlace() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }
    }

    // AC1, AC2, AC6: the test panel with the mouse on "Hover" (ui_kit_panel.png), then the left
    // button held on "Pressed" (ui_kit_panel_pressed.png); the looks read from the buttons; the
    // text block and font; frame times over 300 updates while the wheel scrolls the list.
    private static class UiKitPanelShot extends UiKitScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private boolean measuring;
        private int measured;
        private int picturesBefore;

        @Override
        protected String name() {
            return "ui_kit_panel";
        }

        @Override
        protected void script() {
            then(4, () -> placeMouse(centre(kit.getHoverButton().bounds())));
            then(4, () -> {
                noteLooks("mouse on Hover, left button up");
                FrameCapture.request("ui_kit_panel");
                UiText text = kit.getText();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_panel: text block: words = %d, lines = %d, max line width = %d px, block width = %d px, "
                                + "W <= block width = %b, panel width %d px",
                        UiKitTestPanel.getParagraph().split("\\s+").length, text.getLines().size(), text.maxLineWidth(),
                        text.getBlockWidth(), text.maxLineWidth() <= text.getBlockWidth(), kit.getWidth()));
                FrameCapture.note("ui_kit_panel: font = " + UiText.fontName() + " (Java's default font, the one the "
                        + "inventory and the death screen draw with), size " + UiText.TEXT_SIZE + " px, font height "
                        + UiText.fontHeight() + " px >= 28 = " + (UiText.fontHeight() >= 28 && UiText.TEXT_SIZE >= 28)
                        + "; line height " + UiText.LINE_HEIGHT + " px");
                int cut = 200;
                java.util.List<String> pieces = UiText.wrap("Unbelievablylongwordwithoutanyspacesinside short", cut);
                StringBuilder widths = new StringBuilder();
                boolean fit = true;
                for (String piece : pieces) {
                    widths.append(widths.length() == 0 ? "" : ", ").append('"').append(piece).append("\" ")
                            .append(UiText.width(piece)).append(" px");
                    fit &= UiText.width(piece) <= cut;
                }
                FrameCapture.note("ui_kit_panel: long word wrapped to " + cut + " px -> " + pieces.size() + " lines: "
                        + widths + "; all <= " + cut + " = " + fit);
                java.awt.Rectangle bar = kit.titleBarBounds();
                FrameCapture.note("ui_kit_panel: title bar = the game's PanelTitleBar (969 x 123, the inventory's bar) "
                        + "scaled to " + bar.width + " x " + bar.height + " px at (" + bar.x + ", " + bar.y
                        + "), stone body from y " + (bar.y + bar.height) + "; title \"" + kit.getTitle()
                        + "\" in dark (60,40,20) on its winged gold plate, centred at x " + (bar.x + bar.width * 484 / 969)
                        + "; close button centre " + xy(kit.closeButtonCentre()));
                UiList list = kit.getList();
                FrameCapture.note("ui_kit_panel: list shows lines " + list.getFirstVisible() + "-" + list.getLastVisible()
                        + " of " + list.getLineCount() + ", first line \"" + list.getLine(list.getFirstVisible())
                        + "\"; scrollbar track " + list.trackBounds() + ", thumb " + list.thumbBounds());
            });
            then(1, () -> {
                placeMouse(centre(kit.getPressedButton().bounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(4, () -> {
                noteLooks("mouse on Pressed, left button held (pressed there)");
                FrameCapture.request("ui_kit_panel_pressed");
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> FrameCapture.note("ui_kit_panel: released over Pressed: its clicks = "
                    + kit.getPressedButton().getClicks() + ", look now " + kit.getPressedButton().getLook()));
            then(1, () -> {
                placeMouse(kit.getList().textPoint(3));
                picturesBefore = UiPanel.getPicturesMade();
                measuring = true;
            });
            then(SAMPLE + 1, () -> {
            });
            then(1, () -> {
                measuring = false;
                FrameCapture.note(frameTimeSummary("ui_kit_panel: AC6 test panel open, wheel scrolling the list "
                        + "every 3rd update", frameMillis));
                FrameCapture.note(frameLimits("ui_kit_panel: AC6", frameMillis));
                FrameCapture.note("ui_kit_panel: kit pictures made during the " + frameMillis.size() + " updates = "
                        + (UiPanel.getPicturesMade() - picturesBefore) + " (all scaled and drawn when the panel is made)"
                        + "; list first visible at the end = " + kit.getList().getFirstVisible());
            });
        }

        @Override
        protected void everyUpdate() {
            if (!measuring) {
                return;
            }
            if (measured > 0) {
                frameMillis.add(game.getLastFrameMillis());
            }
            // Down for 60 updates, up for 60, one notch every third update.
            if (measured % 3 == 0) {
                game.getMouse().turnWheel((measured / 60) % 2 == 0 ? 1 : -1);
            }
            measured++;
        }

        private void noteLooks(String situation) {
            for (UiButton button : new UiButton[]{kit.getNormalButton(), kit.getHoverButton(), kit.getPressedButton()}) {
                FrameCapture.note("ui_kit_panel: " + situation + ": " + button.describe() + " look=" + button.getLook());
            }
        }
    }

    // AC3, AC5: five clicks through the zone's click path (normal button, title bar, list text,
    // empty stone, ground), a press on a button let go elsewhere, then the inventory's cell.
    private static class UiKitClicks extends UiKitScript {
        private static final int SETTLE = 20;
        private String targetBefore;
        private String placeBefore;
        private int callbacksBefore;
        private String what;
        private String during;

        @Override
        protected String name() {
            return "ui_kit_clicks";
        }

        @Override
        protected void script() {
            click(1, () -> centre(kit.getNormalButton().bounds()));
            click(2, () -> new java.awt.Point(kit.getLeft() + 150, kit.getTop() + kit.titleBarBounds().height / 2));
            click(3, () -> kit.getList().textPoint(2));
            click(4, () -> kit.emptyStonePoint());
            then(2, () -> {
                FrameCapture.request("ui_kit_clicks");
                // The winged gold plate in the middle of the bar is part of the title bar too.
                java.awt.Rectangle bar = kit.titleBarBounds();
                java.awt.Point onPlate = new java.awt.Point(bar.x + bar.width / 2, bar.y + bar.height - 20);
                FrameCapture.note("ui_kit_clicks: hit test at " + xy(onPlate) + " (the title's gold plate) -> "
                        + describe(kit.hit(onPlate.x, onPlate.y)) + ", over a window = "
                        + zone.isOverWindow(onPlate.x, onPlate.y));
            });

            // A press on "Normal" let go over the stone: no callback.
            then(1, () -> {
                callbacksBefore = kit.getNormalCallbacks();
                placeMouse(centre(kit.getNormalButton().bounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> {
                during = "look while held on it = " + kit.getNormalButton().getLook();
                placeMouse(kit.emptyStonePoint());
            });
            then(3, () -> {
                during += ", look after moving off it while held = " + kit.getNormalButton().getLook();
                game.getMouse().setLeftPressed(false);
            });
            then(3, () -> {
                boolean cancelled = kit.getNormalCallbacks() == callbacksBefore;
                FrameCapture.note("ui_kit_clicks: press on button Normal, release at " + xy(kit.emptyStonePoint())
                        + " (stone) -> " + (cancelled ? "cancelled release" : "CLICKED  <-- WRONG") + "; callback count "
                        + callbacksBefore + " -> " + kit.getNormalCallbacks() + ", cancelled releases = "
                        + kit.getNormalButton().getCancelledReleases() + "; " + during);
            });

            click(5, () -> new java.awt.Point(250, 600));
            // The player is stopped where it is for the inventory's check.
            then(SETTLE, () -> zone.walkTo(player.getFeetX(), player.getFeetY()));

            // The close button, then the inventory (I) and a click on one of its cells.
            then(1, () -> {
                java.awt.Point close = kit.closeButtonCentre();
                placeMouse(close);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                java.awt.Point close = kit.closeButtonCentre();
                FrameCapture.note("ui_kit_clicks: click at " + xy(close) + " -> " + describe(kit.getLastHit())
                        + ", panel open after = " + kit.isOpen());
                game.getMouse().setLeftPressed(false);
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> {
                targetBefore = walkTarget();
                placeBefore = playerPlace();
                placeMouse(panel.cellCentre(3, 1));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                during = "consumed = " + zone.isClickTaken();
                game.getMouse().setLeftPressed(false);
            });
            then(SETTLE, () -> {
                boolean moved = !placeBefore.equals(playerPlace());
                FrameCapture.request("ui_kit_clicks_inventory");
                FrameCapture.note("ui_kit_clicks: AC5 inventory open = " + panel.isOpen() + ", click on inventory cell (3,1) at "
                        + xy(panel.cellCentre(3, 1)) + " -> " + during + ", item on the cursor = "
                        + (panel.getHeld() == null ? "none" : panel.getHeld().getName()) + "; walk target " + targetBefore
                        + " -> " + walkTarget() + ", player " + placeBefore + " -> " + playerPlace()
                        + ", player moved = " + moved);
            });
        }

        // A click at a point: pressed for a few updates, then let go; logged once the player
        // had time to start walking.
        private void click(int number, java.util.function.Supplier<java.awt.Point> at) {
            java.awt.Point[] point = new java.awt.Point[1];
            then(1, () -> {
                point[0] = at.get();
                targetBefore = walkTarget();
                placeBefore = playerPlace();
                callbacksBefore = kit.getNormalCallbacks();
                placeMouse(point[0]);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> {
                UiElement hit = kit.getLastHit();
                what = describe(hit);
                if (hit instanceof UiList list) {
                    what = list.describe(point[0].x, point[0].y);
                }
                during = "consumed = " + zone.isClickTaken() + ", walk target while held = " + walkTarget();
                if (hit == UiPanel.TITLE) {
                    during += ", title bar drag started = " + kit.isDragging() + " (the panel is movable)";
                }
                game.getMouse().setLeftPressed(false);
            });
            then(SETTLE, () -> {
                boolean moved = !placeBefore.equals(playerPlace());
                String callbacks = number == 1 ? ", Normal callback count " + callbacksBefore + " -> "
                        + kit.getNormalCallbacks() : "";
                FrameCapture.note("ui_kit_clicks: click " + number + " at " + xy(point[0]) + " -> " + what + "; " + during
                        + callbacks + "; walk target " + targetBefore + " -> " + walkTarget() + ", player " + placeBefore
                        + " -> " + playerPlace() + ", player moved = " + moved + ", panel at (" + kit.getLeft() + ", "
                        + kit.getTop() + ")");
            });
        }

        private static String describe(UiElement hit) {
            return hit == null ? "none (world)" : hit.describe();
        }
    }

    // AC4: the list scrolled by the wheel (5 notches, 100 down, 100 up), by dragging the thumb
    // to the middle of the track and by a click on the down arrow.
    private static class UiKitScroll extends UiKitScript {
        private int thumbTopBefore;
        private int firstBefore;

        @Override
        protected String name() {
            return "ui_kit_scroll";
        }

        @Override
        protected void script() {
            then(2, () -> placeMouse(kit.getList().textPoint(3)));
            then(2, () -> {
                UiList list = kit.getList();
                thumbTopBefore = list.thumbBounds().y;
                FrameCapture.note("ui_kit_scroll: start: first visible = " + list.getFirstVisible() + ", visible lines = "
                        + list.getVisibleLines() + ", lines = " + list.getLineCount() + ", thumb top = " + thumbTopBefore
                        + "; " + UiList.LINES_PER_NOTCH + " lines per wheel notch");
            });
            for (int i = 0; i < 5; i++) {
                then(2, () -> game.getMouse().turnWheel(1));
            }
            then(3, () -> {
                UiList list = kit.getList();
                FrameCapture.request("ui_kit_scroll");
                FrameCapture.note("ui_kit_scroll: after 5 wheel steps down: first visible = " + list.getFirstVisible()
                        + " (k > 1 = " + (list.getFirstVisible() > 1) + "), top line of the list \""
                        + list.getLine(list.getFirstVisible()) + "\"; thumb top " + thumbTopBefore + " -> "
                        + list.thumbBounds().y + ", moved down = " + (list.thumbBounds().y > thumbTopBefore));
            });
            for (int i = 0; i < 100; i++) {
                then(1, () -> game.getMouse().turnWheel(1));
            }
            then(3, () -> {
                UiList list = kit.getList();
                int expected = list.getLineCount() - list.getVisibleLines() + 1;
                FrameCapture.request("ui_kit_scroll_end");
                FrameCapture.note("ui_kit_scroll: after 100 wheel steps down: first visible = " + list.getFirstVisible()
                        + ", last visible = " + list.getLastVisible() + " (\"" + list.getLine(list.getLastVisible())
                        + "\"); 30 - visible + 1 = " + expected + ", equal = " + (list.getFirstVisible() == expected));
            });
            for (int i = 0; i < 100; i++) {
                then(1, () -> game.getMouse().turnWheel(-1));
            }
            then(3, () -> FrameCapture.note("ui_kit_scroll: after 100 wheel steps up: first visible = "
                    + kit.getList().getFirstVisible() + " (= 1: " + (kit.getList().getFirstVisible() == 1) + ")"));

            // The thumb grabbed in its middle and carried so its middle is at the track's middle.
            then(1, () -> {
                placeMouse(centre(kit.getList().thumbBounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> FrameCapture.note("ui_kit_scroll: press on the thumb at " + xy(game.getMouse().getX(),
                    game.getMouse().getY()) + " -> " + kit.getLastHit().describe() + " ("
                    + kit.getList().describe(game.getMouse().getX(), game.getMouse().getY()) + "), dragging = "
                    + kit.getList().isDraggingThumb()));
            for (int step = 1; step <= 10; step++) {
                int share = step;
                then(1, () -> {
                    java.awt.Rectangle track = kit.getList().trackBounds();
                    int startY = track.y + kit.getList().thumbHeight() / 2;
                    int middleY = track.y + track.height / 2;
                    placeMouse(new java.awt.Point(track.x + track.width / 2, startY + (middleY - startY) * share / 10));
                });
            }
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> {
                UiList list = kit.getList();
                double halfWay = 1 + (list.getLineCount() - list.getVisibleLines()) / 2.0;
                java.awt.Rectangle track = list.trackBounds();
                java.awt.Rectangle thumb = list.thumbBounds();
                FrameCapture.request("ui_kit_scroll_drag");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_scroll: thumb dragged to the middle of the track (mouse y %d, track %d-%d): first visible "
                                + "= %d, half way = %.1f, within 1 = %b; thumb middle %d, track middle %d",
                        game.getMouse().getY(), track.y, track.y + track.height, list.getFirstVisible(), halfWay,
                        Math.abs(list.getFirstVisible() - halfWay) <= 1, thumb.y + thumb.height / 2,
                        track.y + track.height / 2));
            });
            then(1, () -> {
                firstBefore = kit.getList().getFirstVisible();
                placeMouse(centre(kit.getList().downArrowBounds()));
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(2, () -> {
                UiList list = kit.getList();
                FrameCapture.note("ui_kit_scroll: click on the down arrow at " + xy(centre(list.downArrowBounds())) + " -> "
                        + list.describe(centre(list.downArrowBounds()).x, centre(list.downArrowBounds()).y)
                        + ": first visible " + firstBefore + " -> " + list.getFirstVisible() + ", moved by "
                        + (list.getFirstVisible() - firstBefore) + " line (= 1: " + (list.getFirstVisible() - firstBefore == 1)
                        + ")");
                double share = (double) list.thumbHeight() / list.trackHeight();
                double wanted = (double) list.getVisibleLines() / list.getLineCount();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ui_kit_scroll: thumb height = %d px, track height = %d px, thumb smaller than the track = %b; "
                                + "thumb / track = %.3f, visible / 30 = %d / %d = %.3f, within 10%% = %b",
                        list.thumbHeight(), list.trackHeight(), list.thumbHeight() < list.trackHeight(), share,
                        list.getVisibleLines(), list.getLineCount(), wanted, Math.abs(share - wanted) <= wanted * 0.1));
            });
        }

        private static String xy(int x, int y) {
            return "(" + x + ", " + y + ")";
        }
    }

    // NPC talk scenarios (spec 021): the monsters cleared, the inventory closed, the player
    // put at a distance from an NPC of the Twilight Strand (the map settings place them), then
    // clicks through the zone's real mouse path.
    private abstract static class NpcScript extends CurrencyScript {
        protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
        protected static final String DYING_EXILE = "Metadata/NPC/Act1/WoundedExile";
        protected static final int SAMPLE = 300;
        protected NpcTalkPanel talk;
        protected Npc tarkleigh;
        protected Npc exile;
        // Frame times being measured (null: not measuring).
        protected java.util.List<Double> measuring;
        private int measured;
        // The acceptance criterion the frame time notes are for.
        protected String frameCriterion = "AC8";
        // The update count of the script (for "same update" notes).
        protected int updates;

        // These scenarios were written when Tarkleigh stood on the Strand (before the town was
        // built): a stand-in of him is put there again, where the Strand's map had him.
        @Override
        public String extraNpcs(String areaId) {
            return "1_1_1".equals(areaId) ? TARKLEIGH + "@480,-260" : "";
        }

        @Override
        protected void setUp() {
            panel.close();
            talk = zone.getTalkPanel();
            tarkleigh = npc(TARKLEIGH);
            exile = npc(DYING_EXILE);
            FrameCapture.note(name() + ": NPCs in the zone: " + describeNpc(tarkleigh) + "; " + describeNpc(exile)
                    + "; talk range " + ZoneScene.TALK_RANGE + " px, closes beyond " + ZoneScene.TALK_CLOSE_DISTANCE + " px");
            script();
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        protected void everyUpdate() {
            updates++;
            if (measuring != null) {
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                }
                measured++;
            }
        }

        // SAMPLE updates of frame times with the window as it is, then a note.
        protected void measureFrames(String label) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            int[] picturesBefore = new int[1];
            then(1, () -> {
                picturesBefore[0] = UiPanel.getPicturesMade();
                measured = 0;
                measuring = frames;
            });
            then(SAMPLE + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                FrameCapture.note(frameTimeSummary(name() + ": " + frameCriterion + " " + label, frames));
                FrameCapture.note(frameLimits(name() + ": " + frameCriterion + " " + label, frames));
                FrameCapture.note(name() + ": " + frameCriterion + " pictures made during those updates = "
                        + (UiPanel.getPicturesMade() - picturesBefore[0]) + " (menu pictures scaled once, when loaded)");
            });
        }

        protected Npc npc(String id) {
            for (Npc npc : zone.getNpcs()) {
                if (npc.getId().equals(id)) {
                    return npc;
                }
            }
            throw new IllegalStateException("No NPC " + id + " in the zone");
        }

        protected static String describeNpc(Npc npc) {
            return npc.getName() + " (" + npc.getId() + ") at (" + Math.round(npc.getFeetX()) + ", "
                    + Math.round(npc.getFeetY()) + ")";
        }

        // Puts the player on open ground that far from the NPC, with open ground all the way
        // to it (a straight walk), as sideways as possible so the NPC is on the screen; stopped.
        protected void standAt(Npc npc, double distance) {
            standAt(npc, distance, new double[]{180, 0, 160, 200, 20, 340, 140, 220, 40, 320, 120, 240, 60, 300, 90, 270});
        }

        // The same, trying the directions (degrees from the NPC, screen axes) in that order.
        protected void standAt(Npc npc, double distance, double[] angles) {
            for (double degrees : angles) {
                double angle = Math.toRadians(degrees);
                double x = npc.getFeetX() + Math.cos(angle) * distance;
                double y = npc.getFeetY() + Math.sin(angle) * distance;
                if (clearLine(x, y, npc.getFeetX(), npc.getFeetY())) {
                    placePlayer(x, y);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from " + npc.getName());
        }

        protected void placePlayer(double x, double y) {
            player.placeAt(x, y);
            player.stop();
            zone.walkTo(x, y);
            paintGroundAround(zone, player);
        }

        protected boolean clearLine(double fromX, double fromY, double toX, double toY) {
            double length = Math.hypot(toX - fromX, toY - fromY);
            for (double at = 0; at <= length - Npc.CLICK_RADIUS; at += 16) {
                double t = at / Math.max(1, length);
                if (!zone.isOpenGround(fromX + (toX - fromX) * t, fromY + (toY - fromY) * t)) {
                    return false;
                }
            }
            return true;
        }

        // The middle of the NPC's body on the screen (a lying one: its feet point, the middle
        // of the body lying along the ground).
        protected java.awt.Point onNpc(Npc npc) {
            return new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                    zone.getCamera().toScreenY(npc.getFeetY() - (npc.isLying() ? 0 : 50)));
        }

        protected static java.awt.Point centre(java.awt.Rectangle box) {
            return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
        }

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        // A press held for one update, then let go (the click path reads the press).
        protected void click(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                placeMouse(point);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
        }

        protected String playerPlace() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }

        protected String distance(Npc npc) {
            return String.format(java.util.Locale.ROOT, "%.1f", zone.distanceTo(npc));
        }

        protected String rowsOf(NpcTalkPanel.OptionList list) {
            StringBuilder titles = new StringBuilder();
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                titles.append(titles.length() == 0 ? "" : ", ").append(row.getOption().title());
            }
            return titles.toString();
        }
    }

    // AC1-AC3, AC8: Tarkleigh about 300 px away clicked through the click path, the player
    // walks up, the mouse on "Introduction"; the rows, their looks and the frame times.
    private static class NpcMenu extends NpcScript {
        private String before;
        private int swingsBefore;

        @Override
        protected String name() {
            return "npc_menu";
        }

        @Override
        protected void script() {
            // From the north: he ends up below the player, his label clear of the list.
            then(1, () -> standAt(tarkleigh, 300, new double[]{270, 255, 285, 240, 300, 180, 0}));
            then(4, () -> {
                before = playerPlace();
                swingsBefore = zone.getSwingCount();
                FrameCapture.note("npc_menu: player at " + before + ", " + distance(tarkleigh) + " px from Tarkleigh");
            });
            click(() -> onNpc(tarkleigh));
            then(1, () -> FrameCapture.note("npc_menu: clicked Tarkleigh at " + game.getMouse().getX() + ", "
                    + game.getMouse().getY() + " (his body): talk window open = " + talk.isOpen() + ", walking to him = "
                    + (zone.getTalkTarget() == tarkleigh)));
            then(120, () -> {
            });
            then(1, () -> {
                NpcTalkPanel.OptionList list = talk.getList();
                FrameCapture.note("npc_menu: after the walk: player " + before + " -> " + playerPlace() + ", distance "
                        + distance(tarkleigh) + " px (<= 150 = " + (zone.distanceTo(tarkleigh) <= 150)
                        + "), talk window open = " + talk.isOpen() + ", list of " + (list == null ? "none" : list.getName())
                        + ", attacks started = " + (zone.getSwingCount() - swingsBefore));
                placeMouse(centre(list.row("Introduction").bounds()));
            });
            then(4, () -> {
                NpcTalkPanel.OptionList list = talk.getList();
                FrameCapture.request("npc_menu");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_menu: list at (%d, %d) size %d x %d: centre x = %d (|centre - 960| = %d <= 40: %b), top y = %d "
                                + "(100..220: %b); name \"%s\" in gold (UiText.GOLD), %d px, centred on the title bar %s "
                                + "(an NPCMenuBar%s piece); one dark see-through body (15,12,10 at 200/255, 1 px bronze "
                                + "rim) behind the title bar and every row",
                        list.getLeft(), list.getTop(), list.getWidth(), list.getHeight(),
                        list.getLeft() + list.getWidth() / 2, Math.abs(list.getLeft() + list.getWidth() / 2 - 960),
                        Math.abs(list.getLeft() + list.getWidth() / 2 - 960) <= 40, list.getTop(),
                        list.getTop() >= 100 && list.getTop() <= 220, list.getName(), UiText.TEXT_SIZE,
                        list.titleBarBounds(), list.isWide() ? "Wide" : ""));
                FrameCapture.note("npc_menu: rows on " + (list.isWide() ? "NPCMenuBarWide (642x71 atlas px)"
                        : "NPCMenuBar (396x71 atlas px)") + " at " + NpcTalkPanel.PICTURE_SCALE + " scale, "
                        + list.getRows().get(0).bounds().width + " x " + list.getRows().get(0).bounds().height
                        + " px, NPCDivider (257x4) between rows; widest label " + widestLabel(list) + " px; label font "
                        + UiText.TEXT_SIZE + " px (font height " + UiText.fontHeight() + " px >= 28 = "
                        + (UiText.fontHeight() >= 28) + "); quest marker = a gold diamond before the label");
                int k = 1;
                int lastRank = -1;
                boolean ordered = true;
                for (NpcTalkPanel.MenuRow row : list.getRows()) {
                    NpcTalk.Option option = row.getOption();
                    FrameCapture.note("npc_menu: option " + k++ + ": " + option.title() + " category=" + option.category()
                            + " marked=" + row.isMarked() + " (row " + row.bounds() + ")");
                    ordered &= option.category().getRank() >= lastRank;
                    lastRank = option.category().getRank();
                }
                FrameCapture.note("npc_menu: categories ordered = " + ordered
                        + " (QuestReward, Quests, Gossip, BuyItems, SellItems, IdentifyItems, Goodbye)");
                for (NpcTalkPanel.MenuRow row : list.getRows()) {
                    FrameCapture.note("npc_menu: row " + row.getOption().title() + " look=" + row.getLook());
                }
                FrameCapture.note("npc_menu: mouse at (" + game.getMouse().getX() + ", " + game.getMouse().getY()
                        + "), the middle of row Introduction; Tarkleigh's label hovered = "
                        + (zone.npcAt(game.getMouse().getX(), game.getMouse().getY()) != null));
                java.awt.Rectangle label = tarkleigh.labelBounds();
                int labelTop = zone.getCamera().toScreenY(label.y);
                FrameCapture.note("npc_menu: Tarkleigh's label \"" + tarkleigh.getName() + "\" on the screen at ("
                        + zone.getCamera().toScreenX(label.x) + ", " + labelTop + ") size " + label.width + " x " + label.height
                        + ", below the list's bottom (" + (list.getTop() + list.getHeight()) + ") = "
                        + (labelTop >= list.getTop() + list.getHeight()));
            });
            measureFrames("option list open, mouse on Introduction");
        }

        private static int widestLabel(NpcTalkPanel.OptionList list) {
            int widest = 0;
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                widest = Math.max(widest, UiText.width(row.getOption().title()));
            }
            return widest;
        }
    }

    // The town NPCs' own sheets (spec 034), in this order on the pictures.
    private static final String[][] TOWN_NPCS = {
            {"Metadata/NPC/Act1/Nessa", "Nessa"},
            {"Metadata/NPC/Act1/Tarkleigh", "Tarkleigh"},
            {"Metadata/NPC/Act1/Bestel", "Bestel"},
    };
    private static final String MARAUDER_IDLE = "poe/marauder/marauder_idle_unarmed";
    private static final String DROWNED_IDLE = "poe/zombie/zombie_idle";

    // Feet to the top of the tallest frame of a sheet's DOWN row (the facing NPCs stand in),
    // in pixels: the "opaque height" the NPCs are compared by (alpha >= 128, as ActorSprite).
    static int downRowHeight(String path) {
        java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
        int width = ActorSprite.number(settings, "frameWidth");
        int height = ActorSprite.number(settings, "frameHeight");
        int count = ActorSprite.number(settings, "frameCount");
        Engine.SpriteSheet row = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                new java.awt.Rectangle(0, 0, width * count, height)), width, height);
        int top = height;
        for (int column = 0; column < count; column++) {
            top = Math.min(top, row.getTopRow(column, 0, 128));
        }
        return ActorSprite.number(settings, "anchorY") - top;
    }

    // The same over all 8 rows (read one row at a time, so a long sheet never sits whole in
    // memory): feet to the top of the tallest frame in any facing.
    static int allRowsHeight(String path) {
        java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
        int width = ActorSprite.number(settings, "frameWidth");
        int height = ActorSprite.number(settings, "frameHeight");
        int count = ActorSprite.number(settings, "frameCount");
        int top = height;
        for (int facing = 0; facing < Engine.Facing.values().length; facing++) {
            Engine.SpriteSheet row = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                    new java.awt.Rectangle(0, facing * height, width * count, height)), width, height);
            for (int column = 0; column < count; column++) {
                top = Math.min(top, row.getTopRow(column, 0, 128));
            }
        }
        return ActorSprite.number(settings, "anchorY") - top;
    }

    // A resource file's size on disk in bytes (-1 if it can't be read as a file).
    static long fileBytes(String path) {
        try {
            java.net.URL url = CaptureScenarios.class.getClassLoader().getResource(path);
            return url == null ? -1 : new java.io.File(url.toURI()).length();
        } catch (java.net.URISyntaxException e) {
            return -1;
        }
    }

    // A PNG's size read from its header (the picture itself isn't decoded).
    static java.awt.Dimension pngSize(String path) {
        try (java.io.InputStream stream = CaptureScenarios.class.getClassLoader().getResourceAsStream(path);
             javax.imageio.stream.ImageInputStream input = javax.imageio.ImageIO.createImageInputStream(stream)) {
            javax.imageio.ImageReader reader = javax.imageio.ImageIO.getImageReaders(input).next();
            reader.setInput(input, true, true);
            java.awt.Dimension size = new java.awt.Dimension(reader.getWidth(0), reader.getHeight(0));
            reader.dispose();
            return size;
        } catch (java.io.IOException e) {
            throw new RuntimeException("Unable to read " + path, e);
        }
    }

    // AC1-AC4: the first frame of each of the 8 rows of Nessa's, Tarkleigh's and Bestel's idle
    // sheets side by side at the game's scale (1 px = 1 px) on a dark background, a line at
    // the feet; each sheet's settings, rows, and opaque heights against the Marauder's idle.
    private static class NpcSpritesFacings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int NAME_WIDTH = 130;
        private static final int HEADER = 40;
        private static final int ROW_GAP = 30;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(22, 22, 26);
        private static final java.awt.Color GROUND = new java.awt.Color(70, 70, 80);
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            int marauder = downRowHeight(MARAUDER_IDLE);
            int drowned = downRowHeight(DROWNED_IDLE);
            java.util.Properties marauderSettings = ActorSprite.loadSettings(MARAUDER_IDLE + ".properties");
            Engine.SpriteSheet marauderSheet = new Engine.SpriteSheet(Engine.ImageLoader.load(MARAUDER_IDLE + ".png"),
                    ActorSprite.number(marauderSettings, "frameWidth"), ActorSprite.number(marauderSettings, "frameHeight"));
            int marauderFrameZero = ActorSprite.number(marauderSettings, "anchorY") - marauderSheet.getTopRow(0, 0, 128);
            int marauderAllRows = allRowsHeight(MARAUDER_IDLE);
            FrameCapture.note("npc_sprites_facings: AC4 Marauder idle (" + MARAUDER_IDLE + ") opaque height = " + marauder
                    + " px; Drowned idle (" + DROWNED_IDLE + ") = " + drowned + " px (feet to the top of the tallest frame"
                    + " of the DOWN row, alpha >= 128); Marauder frame 0 facing DOWN " + marauderFrameZero
                    + " px, tallest frame in any facing " + marauderAllRows + " px");
            FrameCapture.note("npc_sprites_facings: AC4 model heights in the game files (BoundingBox of the .sm, units "
                    + "~cm): Marauder warrior.sm 190.75, Tarkleigh TarkleighV2.sm 189.98 (0.996 x), Bestel Bester.sm 185.42 "
                    + "(0.972 x), Nessa Nessa.sm 159.39 (0.836 x); all rendered at the same 80 px per metre and 45 degrees. "
                    + "The Marauder's idle is a crouched combat stance, and Bestel's hat and Tarkleigh's quiver reach back "
                    + "behind the head (higher on screen from a camera 45 degrees up), so their sprites stand taller than it");
            int[][] sizes = new int[TOWN_NPCS.length][];
            int tallest = 0;
            for (int i = 0; i < TOWN_NPCS.length; i++) {
                java.util.Properties settings = NpcSprite.settingsOf(NpcSprite.pathFor(TOWN_NPCS[i][0]));
                sizes[i] = new int[]{ActorSprite.number(settings, "frameWidth"), ActorSprite.number(settings, "frameHeight"),
                        ActorSprite.number(settings, "anchorX"), ActorSprite.number(settings, "anchorY")};
                tallest = Math.max(tallest, sizes[i][1]);
            }
            int rowHeight = tallest + ROW_GAP;
            int facings = Engine.Facing.values().length;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(NAME_WIDTH + facings * CELL_WIDTH,
                    HEADER + TOWN_NPCS.length * rowHeight, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(18);
            for (Engine.Facing facing : Engine.Facing.values()) {
                canvas.drawString(NAME_WIDTH + facing.ordinal() * CELL_WIDTH + 6, 26, facing.name(), java.awt.Color.WHITE);
            }
            for (int i = 0; i < TOWN_NPCS.length; i++) {
                String path = NpcSprite.pathFor(TOWN_NPCS[i][0]);
                java.util.Properties settings = NpcSprite.settingsOf(path);
                int width = sizes[i][0];
                int height = sizes[i][1];
                int anchorX = sizes[i][2];
                int anchorY = sizes[i][3];
                java.awt.Dimension png = pngSize(path + ".png");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC3 %s file size %.2f MB (PNG); the loop lasts %.1f s (%d frames x %d "
                                + "updates at 60 per second)",
                        TOWN_NPCS[i][1], fileBytes(path + ".png") / (1024.0 * 1024.0),
                        ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame") / 60.0,
                        ActorSprite.number(settings, "frameCount"), ActorSprite.number(settings, "updatesPerFrame")));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC3 %s (%s.png + .properties): frameWidth=%d frameHeight=%d frameCount=%d "
                                + "(>= 6: %b) updatesPerFrame=%d looping=%s anchor=(%d, %d); PNG %d x %d = %d columns x %d rows "
                                + "(height = 8 x frameHeight: %b, width = frameCount x frameWidth: %b)",
                        TOWN_NPCS[i][1], path, width, height, ActorSprite.number(settings, "frameCount"),
                        ActorSprite.number(settings, "frameCount") >= 6, ActorSprite.number(settings, "updatesPerFrame"),
                        settings.getProperty("looping"), anchorX, anchorY, png.width, png.height, png.width / width,
                        png.height / height, png.height == 8 * height,
                        png.width == ActorSprite.number(settings, "frameCount") * width));
                // Column 0 of every row (the loop's frame 0 in each facing), read in one pass.
                long start = System.nanoTime();
                Engine.SpriteSheet firsts = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                        new java.awt.Rectangle(0, 0, width, facings * height)), width, height);
                double columnMillis = (System.nanoTime() - start) / 1e6;
                // Timed on a fresh read (the zone loading at the same time may already have
                // shared the row through NpcSprite).
                start = System.nanoTime();
                Engine.ImageLoader.loadRegion(path + ".png", new java.awt.Rectangle(0, 0,
                        width * ActorSprite.number(settings, "frameCount"), height));
                double rowMillis = (System.nanoTime() - start) / 1e6;
                NpcSprite down = new NpcSprite(path, Engine.Facing.DOWN);
                int opaque = down.getTallestHeadHeight();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC4 %s opaque height %d px (DOWN row, whole loop) = %.3f x the Marauder's %d px "
                                + "(0.85..1.15: %b%s); %.3f x the Drowned's %d px",
                        TOWN_NPCS[i][1], opaque, opaque / (double) marauder, marauder,
                        opaque >= 0.85 * marauder && opaque <= 1.15 * marauder,
                        i == 0 ? ", Nessa not over 1.0: " + (opaque <= marauder) : "", opaque / (double) drowned, drowned));
                int frameZero = anchorY - firsts.getTopRow(0, 0, 128);
                int allRows = allRowsHeight(path);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC4 %s other measures: frame 0 facing DOWN %d px = %.3f x the Marauder's "
                                + "frame 0 %d; tallest frame in any of the 8 facings %d px = %.3f x the Marauder's %d "
                                + "(0.85..1.15: %b)",
                        TOWN_NPCS[i][1], frameZero, frameZero / (double) marauderFrameZero, marauderFrameZero, allRows,
                        allRows / (double) marauderAllRows, marauderAllRows,
                        allRows >= 0.85 * marauderAllRows && allRows <= 1.15 * marauderAllRows));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC7 %s: reading the DOWN row the game uses (%d frames) took %.1f ms, the first "
                                + "column of the 8 rows %.1f ms (the zone does this on its loading thread, not the game's)",
                        TOWN_NPCS[i][1], down.getFrameCount(), rowMillis, columnMillis));
                int rowTop = HEADER + i * rowHeight;
                int feetY = rowTop + tallest - (height - anchorY);
                canvas.drawString(8, feetY - height / 2, TOWN_NPCS[i][1], java.awt.Color.WHITE);
                StringBuilder heights = new StringBuilder();
                for (Engine.Facing facing : Engine.Facing.values()) {
                    int feetX = NAME_WIDTH + facing.ordinal() * CELL_WIDTH + CELL_WIDTH / 2;
                    canvas.drawRectangle(feetX - CELL_WIDTH / 2 + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
                    firsts.draw(canvas, 0, facing.ordinal(), feetX - anchorX, feetY - anchorY);
                    heights.append(heights.length() == 0 ? "" : ", ").append(facing.name()).append(' ')
                            .append(anchorY - firsts.getTopRow(0, facing.ordinal(), 128));
                }
                FrameCapture.note("npc_sprites_facings: " + TOWN_NPCS[i][1] + " frame 0 opaque height per facing: " + heights);
            }
            graphics.dispose();
            FrameCapture.save("npc_sprites_facings", picture);
            FrameCapture.note("npc_sprites_facings: shot npc_sprites_facings.png: rows Nessa, Tarkleigh, Bestel; columns in "
                    + "Facing order (DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT); grey line = the feet");
        }
    }

    // AC4-AC8 in the Twilight Strand: Nessa, Tarkleigh (the zone's own) and Bestel in a row,
    // the player 250 px below them facing up, a standing Drowned at the end of the row; the
    // idle frames at update 0 and 30, the heights, the frame times over 300 updates, then a
    // real click on each one's head and feet (walk up, talk window) and clicks 150 px away.
    private static class NpcSpritesInZone extends NpcScript {
        private static final double SPACING = 130;
        private final java.util.List<Npc> row = new java.util.ArrayList<>();
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private double startX;
        private double startY;
        private int[] framesAtZero;

        @Override
        protected String name() {
            return "npc_sprites_in_zone";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watchingLoad) {
                slowestWhileLoading = Math.max(slowestWhileLoading, game.getLastFrameMillis());
                framesWhileLoading++;
            }
        }

        @Override
        protected void script() {
            frameCriterion = "AC7";
            // Eight walks to an NPC and back take longer than the usual safety stop.
            FrameCapture.allowFrames(5000);
            Npc nessa = new Npc(TOWN_NPCS[0][0], tarkleigh.getFeetX() - SPACING, tarkleigh.getFeetY());
            Npc bestel = new Npc(TOWN_NPCS[2][0], tarkleigh.getFeetX() + SPACING, tarkleigh.getFeetY());
            row.add(nessa);
            row.add(tarkleigh);
            row.add(bestel);
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: Tarkleigh was loaded with the zone (ZoneScene.load, on the "
                        + "scene-loader thread); his sheet in use = " + !tarkleigh.usesPlaceholder());
                // As the zone does: the sheets are read off the game thread.
                watchingLoad = true;
                long start = System.nanoTime();
                loader = new Thread(() -> {
                    nessa.load();
                    bestel.load();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC7 Nessa's and Bestel's sheets loaded on a background thread in %.1f ms",
                            (System.nanoTime() - start) / 1e6));
                }, "npc-sheets");
                loader.start();
            });
            then(240, () -> {
            });
            then(1, () -> {
                try {
                    loader.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                watchingLoad = false;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_in_zone: AC7 while the two sheets loaded: %d frames, slowest game frame %.2f ms "
                                + "(under 50: %b)", framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                zone.getNpcs().add(nessa);
                zone.getNpcs().add(bestel);
                for (Npc npc : row) {
                    FrameCapture.note("npc_sprites_in_zone: " + describeNpc(npc) + " on open ground = "
                            + zone.isOpenGround(npc.getFeetX(), npc.getFeetY()));
                }
                standAt(tarkleigh, 250, new double[]{90, 80, 100, 70, 110, 60, 120});
                player.face(Engine.Facing.UP);
                startX = player.getFeetX();
                startY = player.getFeetY();
                StandingMonster drowned = new StandingMonster(bestel.getFeetX() + SPACING, bestel.getFeetY(), 7);
                zone.prepare(drowned);
                drowned.face(Engine.Facing.DOWN);
                zone.getInstance().addMonsterNow(drowned);
                placeMouse(new java.awt.Point(160, 900));
                FrameCapture.note("npc_sprites_in_zone: player (the Marauder) at " + playerPlace() + ", "
                        + distance(tarkleigh) + " px below Tarkleigh, facing UP; a standing Drowned at ("
                        + Math.round(drowned.getFeetX()) + ", " + Math.round(drowned.getFeetY()) + "), right of Bestel");
            });
            then(1, () -> {
                framesAtZero = new int[row.size()];
                for (int i = 0; i < row.size(); i++) {
                    framesAtZero[i] = row.get(i).getOwnSprite().getCurrentFrame();
                }
            });
            then(30, () -> {
            });
            then(1, () -> {
                for (int i = 0; i < row.size(); i++) {
                    Npc npc = row.get(i);
                    int now = npc.getOwnSprite().getCurrentFrame();
                    FrameCapture.note("npc_sprites_in_zone: AC5 " + npc.getName() + " idle frame at update 0 = "
                            + framesAtZero[i] + ", at update 30 = " + now + " (of " + npc.getOwnSprite().getFrameCount()
                            + ", " + npc.getOwnSprite().getUpdatesPerFrame() + " updates each): different = "
                            + (now != framesAtZero[i]));
                }
            });
            then(1, () -> {
                FrameCapture.request("npc_sprites_in_zone");
                int marauder = downRowHeight(MARAUDER_IDLE);
                for (Npc npc : row) {
                    java.awt.Rectangle label = npc.labelBounds();
                    int headTop = (int) Math.round(npc.getFeetY()) - npc.getHeadHeight();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC4/AC5 %s: opaque height %d px = %.3f x the Marauder's %d; own sheet "
                                    + "(no brown placeholder tint) = %b; label \"%s\" from y %d to %d, head top at y %d: label "
                                    + "clear of the head = %b",
                            npc.getName(), npc.getHeadHeight(), npc.getHeadHeight() / (double) marauder, marauder,
                            !npc.usesPlaceholder(), npc.getName(), label.y, label.y + label.height, headTop,
                            label.y + label.height <= headTop));
                }
            });
            measureFrames("three NPCs, the player and a Drowned on screen");
            for (Npc npc : row) {
                clickAndTalk(npc, "head", () -> new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                        zone.getCamera().toScreenY(npc.getFeetY() - npc.getHeadHeight() + 4)));
                clickAndTalk(npc, "feet", () -> new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                        zone.getCamera().toScreenY(npc.getFeetY() - 2)));
            }
            // The click area's sides follow the drawn figure: points at knee height 3 px inside
            // the widest reach of the loop, left and right of the feet.
            then(1, () -> {
                for (Npc npc : row) {
                    java.awt.Point left = edge(npc, true);
                    java.awt.Point right = edge(npc, false);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC6 %s reaches %.0f px left and %.0f px right of the feet (widest frame "
                                    + "of the loop; the placeholder's box was 34 px each side): knee-height edge points "
                                    + "(%d, %d) on this NPC = %b, (%d, %d) on this NPC = %b",
                            npc.getName(), npc.getReachLeft(), npc.getReachRight(), left.x, left.y,
                            zone.npcAt(left.x, left.y) == npc, right.x, right.y, zone.npcAt(right.x, right.y) == npc));
                }
            });
            clickAndTalk(tarkleigh, "left edge at knee height", () -> edge(tarkleigh, true));
            clickAndTalk(bestel, "right edge at knee height", () -> edge(bestel, false));
            then(1, () -> {
                for (Npc npc : row) {
                    int x = zone.getCamera().toScreenX(npc.getFeetX());
                    int y = zone.getCamera().toScreenY(npc.getFeetY() + 150);
                    FrameCapture.note("npc_sprites_in_zone: AC6 " + npc.getName() + ": point 150 px below the feet ("
                            + x + ", " + y + ") is on no NPC = " + (zone.npcAt(x, y) == null));
                }
            });
            click(() -> new java.awt.Point(zone.getCamera().toScreenX(tarkleigh.getFeetX()),
                    zone.getCamera().toScreenY(tarkleigh.getFeetY() + 150)));
            then(90, () -> {
            });
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: AC6 click 150 px below Tarkleigh's feet: hit = "
                        + (talk.isOpen() || zone.getTalkTarget() != null) + " (talk window open = " + talk.isOpen()
                        + ", walking to an NPC = " + (zone.getTalkTarget() != null) + ")");
                FrameCapture.note("npc_sprites_in_zone: AC6 exile uses placeholder = " + exile.usesPlaceholder()
                        + ", lying = " + exile.isLying());
            });
        }

        // A screen point at knee height (a quarter of the way up), 3 px inside the NPC's
        // reach on one side.
        private java.awt.Point edge(Npc npc, boolean left) {
            double x = left ? npc.getFeetX() - npc.getReachLeft() + 3 : npc.getFeetX() + npc.getReachRight() - 3;
            return new java.awt.Point(zone.getCamera().toScreenX(x),
                    zone.getCamera().toScreenY(npc.getFeetY() - npc.getHeadHeight() / 4.0));
        }

        // A real click on a point of the NPC: the player walks up and the talk window opens
        // for that NPC; then it is closed and the player put back.
        private void clickAndTalk(Npc npc, String part, java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                FrameCapture.note("npc_sprites_in_zone: AC6 " + npc.getName() + " " + part + " at (" + point.x + ", "
                        + point.y + "): under the mouse = " + (zone.npcAt(point.x, point.y) == npc));
            });
            click(at);
            then(150, () -> {
            });
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: AC6 click on " + npc.getName() + "'s " + part + ": hit = "
                        + (talk.isOpen() && talk.getNpc() == npc) + " (talk window open = " + talk.isOpen() + " for "
                        + (talk.getNpc() == null ? "nobody" : talk.getNpc().getName()) + ")");
                talk.close();
                placePlayer(startX, startY);
                player.face(Engine.Facing.UP);
            });
        }
    }

    // The Sand Spitter's sheets (spec 037), made from the game's SandSpitter1 model; the
    // clip each comes from (sandspitter1.act) is in the name list below.
    private static final String SAND_SPITTER = "poe/sandspitter/sandspitter_";
    private static final String[][] SAND_SPITTER_SHEETS = {
            {"idle", "idle (Idle)", "6"},
            {"walk", "run (Run)", "6"},
            {"attack", "attack1 (SpellProjectile)", "8"},
            {"flinch", "flinch (TakeHit)", "3"},
            {"death", "death (Death), first 24 kept frames", "8"},
    };
    private static final String DROWNED_WALK = "poe/zombie/zombie_walk1";

    // One Sand Spitter sheet drawn standing in a zone (not a monster: no life, no AI), sorted
    // with the characters by its feet.
    private static class SandSpitterFigure extends Engine.StaticActor {
        private ActorSprite sprite;
        private final double feetX;
        private final double feetY;
        // The zone's ambient light, as the zone's monsters are tinted (null: none).
        private final java.awt.Color light;

        SandSpitterFigure(String sheet, double feetX, double feetY, Engine.Facing facing, java.awt.Color light) {
            this.feetX = feetX;
            this.feetY = feetY;
            this.light = light;
            moveTo((int) Math.round(feetX), (int) Math.round(feetY));
            show(sheet, facing);
        }

        // Plays another of the sheets from its first frame.
        void show(String sheet, Engine.Facing facing) {
            sprite = new ActorSprite(SAND_SPITTER + sheet, light);
            sprite.setFacing(facing);
            sprite.reset();
        }

        void update() {
            sprite.update();
        }

        ActorSprite getSprite() {
            return sprite;
        }

        @Override
        public void draw(Engine.Canvas canvas) {
            sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        }

        @Override
        public int getDepth() {
            return (int) Math.round(feetY);
        }
    }

    // Average colour of the mostly opaque pixels of one frame, as "r,g,b" (to show it is
    // textured, not white, grey or black).
    private static String averageColour(java.awt.image.BufferedImage image, int x, int y, int width, int height) {
        long r = 0;
        long g = 0;
        long b = 0;
        long count = 0;
        for (int py = y; py < y + height; py++) {
            for (int px = x; px < x + width; px++) {
                int argb = image.getRGB(px, py);
                if ((argb >>> 24) >= 128) {
                    r += (argb >> 16) & 255;
                    g += (argb >> 8) & 255;
                    b += argb & 255;
                    count++;
                }
            }
        }
        return count == 0 ? "none" : (r / count) + "," + (g / count) + "," + (b / count) + " over " + count + " px";
    }

    // AC1-AC3: the first frame of each of the 8 rows of the Sand Spitter's walk sheet side by
    // side at the game's scale (1 px = 1 px) on a dark background, a line at the feet, a
    // Drowned (walk, frame 0, DOWN) at the end for scale; the five sheets' settings.
    private static class SandSpitterFacings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int HEADER = 40;
        private static final int TOP_GAP = 30;
        private static final int FOOTER = 40;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(22, 22, 26);
        private static final java.awt.Color GROUND = new java.awt.Color(70, 70, 80);
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            for (String[] sheet : SAND_SPITTER_SHEETS) {
                String path = SAND_SPITTER + sheet[0];
                java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
                int width = ActorSprite.number(settings, "frameWidth");
                int height = ActorSprite.number(settings, "frameHeight");
                int count = ActorSprite.number(settings, "frameCount");
                java.awt.Dimension png = pngSize(path + ".png");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_facings: AC3 %s (%s.png + .properties, clip %s): frameWidth=%d frameHeight=%d "
                                + "frameCount=%d (>= %s: %b) updatesPerFrame=%d looping=%s anchor=(%d, %d); PNG %d x %d "
                                + "(height = 8 x frameHeight: %b, width = frameCount x frameWidth: %b); %.2f MB; plays "
                                + "%.2f s; tallest opaque height in any facing %d px",
                        sheet[0], path, sheet[1], width, height, count, sheet[2], count >= Integer.parseInt(sheet[2]),
                        ActorSprite.number(settings, "updatesPerFrame"), settings.getProperty("looping"),
                        ActorSprite.number(settings, "anchorX"), ActorSprite.number(settings, "anchorY"), png.width,
                        png.height, png.height == 8 * height, png.width == count * width,
                        fileBytes(path + ".png") / (1024.0 * 1024.0),
                        count * ActorSprite.number(settings, "updatesPerFrame") / 60.0, allRowsHeight(path)));
            }

            String walk = SAND_SPITTER + "walk";
            java.util.Properties settings = ActorSprite.loadSettings(walk + ".properties");
            int width = ActorSprite.number(settings, "frameWidth");
            int height = ActorSprite.number(settings, "frameHeight");
            int anchorX = ActorSprite.number(settings, "anchorX");
            int anchorY = ActorSprite.number(settings, "anchorY");
            java.awt.image.BufferedImage walkImage = Engine.ImageLoader.load(walk + ".png");
            Engine.SpriteSheet sheet = new Engine.SpriteSheet(walkImage, width, height);
            java.util.Properties drownedSettings = ActorSprite.loadSettings(DROWNED_WALK + ".properties");
            int drownedWidth = ActorSprite.number(drownedSettings, "frameWidth");
            int drownedHeight = ActorSprite.number(drownedSettings, "frameHeight");
            int drownedAnchorX = ActorSprite.number(drownedSettings, "anchorX");
            int drownedAnchorY = ActorSprite.number(drownedSettings, "anchorY");
            Engine.SpriteSheet drowned = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(DROWNED_WALK + ".png",
                    new java.awt.Rectangle(0, 0, drownedWidth, drownedHeight)), drownedWidth, drownedHeight);

            int facings = Engine.Facing.values().length;
            int aboveFeet = Math.max(anchorY, drownedAnchorY);
            int feetY = HEADER + TOP_GAP + aboveFeet;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage((facings + 1) * CELL_WIDTH,
                    feetY + Math.max(height - anchorY, drownedHeight - drownedAnchorY) + FOOTER,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(16);
            StringBuilder heights = new StringBuilder();
            for (Engine.Facing facing : Engine.Facing.values()) {
                int left = facing.ordinal() * CELL_WIDTH;
                int feetX = left + CELL_WIDTH / 2;
                canvas.drawString(left + 6, 26, facing.name(), java.awt.Color.WHITE);
                canvas.drawRectangle(left + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
                sheet.draw(canvas, 0, facing.ordinal(), feetX - anchorX, feetY - anchorY);
                int[] sides = sheet.getOpaqueSides(0, facing.ordinal(), 128);
                heights.append(heights.length() == 0 ? "" : "; ").append(facing.name()).append(' ')
                        .append(anchorY - sheet.getTopRow(0, facing.ordinal(), 128)).append(" px high, ")
                        .append(sides[1] - sides[0] + 1).append(" px wide, colour ")
                        .append(averageColour(walkImage, 0, facing.ordinal() * height, width, height));
            }
            int left = facings * CELL_WIDTH;
            canvas.drawString(left + 6, 26, "Drowned", java.awt.Color.GRAY);
            canvas.drawRectangle(left + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
            drowned.draw(canvas, 0, 0, left + CELL_WIDTH / 2 - drownedAnchorX, feetY - drownedAnchorY);
            canvas.drawString(6, picture.getHeight() - 14, "Sand Spitter, walk sheet frame 0 in each facing (1:1); "
                    + "grey line = the feet; right: a Drowned (walk, frame 0, DOWN) for scale", java.awt.Color.GRAY);
            graphics.dispose();
            FrameCapture.save("sand_spitter_facings", picture);

            int spitterTallest = allRowsHeight(walk);
            int drownedTallest = allRowsHeight(DROWNED_WALK);
            int drownedFrameZero = drownedAnchorY - drowned.getTopRow(0, 0, 128);
            FrameCapture.note("sand_spitter_facings: AC1 walk frame 0 per facing (opaque: alpha >= 128; colour = "
                    + "average r,g,b of the opaque pixels): " + heights);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "sand_spitter_facings: AC2/AC4 opaque height: Sand Spitter walk tallest frame in any facing %d px, "
                            + "Drowned walk %d px (ratio %.3f, 0.3..1.1: %b); Drowned walk frame 0 DOWN %d px",
                    spitterTallest, drownedTallest, spitterTallest / (double) drownedTallest,
                    spitterTallest >= 0.3 * drownedTallest && spitterTallest <= 1.1 * drownedTallest, drownedFrameZero));
            FrameCapture.note("sand_spitter_facings: shot sand_spitter_facings.png: columns in Facing order (DOWN, "
                    + "DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT), then a Drowned for scale");
        }
    }

    // AC4-AC6 in the Twilight Strand: the player (the Marauder), a standing Drowned and a
    // Sand Spitter (walk, facing the player) in a row; eight Sand Spitters, one per facing,
    // for 300 updates of frame times; then the attack and death sheets played on the row's
    // spitter, their frame indexes logged, and a shot on the death's last frame.
    private static class SandSpitterInZone extends CurrencyScript {
        private static final double SPACING = 125;
        private final java.util.List<SandSpitterFigure> ring = new java.util.ArrayList<>();
        private SandSpitterFigure spitter;
        private StandingMonster drowned;
        private java.awt.Color light;
        // Opaque heights of the Marauder's idle, the Drowned's walk and the spitter's walk.
        private int[] heights;
        private java.util.List<Double> measuring;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private int[] sequence;

        @Override
        protected void setUp() {
            panel.close();
            FrameCapture.allowFrames(3000);
            FrameCapture.note("sand_spitter_in_zone: zone " + zone.getInstance().getArea().getName() + " ("
                    + zone.getInstance().getArea().getId() + ")");
            // The five sheets are read off the game thread, as a zone loads its monsters.
            light = zone.getInstance().getMap().getAmbient();
            then(1, () -> {
                watchingLoad = true;
                loader = new Thread(() -> {
                    for (String[] sheet : SAND_SPITTER_SHEETS) {
                        long start = System.nanoTime();
                        ActorSprite.preload(SAND_SPITTER + sheet[0], light);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "sand_spitter_in_zone: AC6 sheet %s read (and tinted with the zone's light, as its "
                                        + "monsters are) on a background thread in %.1f ms",
                                sheet[0], (System.nanoTime() - start) / 1e6));
                    }
                    // Measured here too, so the reads stay off the game thread.
                    heights = new int[]{allRowsHeight(MARAUDER_IDLE), allRowsHeight(DROWNED_WALK),
                            allRowsHeight(SAND_SPITTER + "walk")};
                }, "sand-spitter-sheets");
                loader.start();
            });
            then(120, () -> {
            });
            then(1, () -> {
                try {
                    loader.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                watchingLoad = false;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC6 while the five sheets loaded: %d frames, slowest game frame %.2f ms "
                                + "(under 50: %b); on the game thread a figure only wraps the loaded sheet",
                        framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request("sand_spitter_in_zone");
                int marauder = heights[0];
                int drownedHeight = heights[1];
                int spitterHeight = heights[2];
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC4 opaque heights (feet to the top of the tallest frame in any facing, "
                                + "alpha >= 128): Marauder idle %d px, Drowned walk %d px, Sand Spitter walk %d px = %.3f x "
                                + "the Drowned's (0.3..1.1: %b), %.3f x the Marauder's",
                        marauder, drownedHeight, spitterHeight, spitterHeight / (double) drownedHeight,
                        spitterHeight >= 0.3 * drownedHeight && spitterHeight <= 1.1 * drownedHeight,
                        spitterHeight / (double) marauder));
            });
            then(1, this::placeRing);
            then(1, () -> measuring = new java.util.ArrayList<>());
            then(301, () -> {
            });
            then(1, () -> {
                FrameCapture.request("sand_spitter_eight");
                java.util.List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary("sand_spitter_in_zone: AC6 eight Sand Spitters (one per facing) "
                        + "walking on the spot, a ninth, a Drowned and the Marauder on screen", frames));
                FrameCapture.note(frameLimits("sand_spitter_in_zone: AC6", frames));
            });
            // The ring stays drawn until the shot above is taken.
            then(1, () -> {
                for (SandSpitterFigure figure : ring) {
                    zone.getFigures().remove(figure);
                }
                ring.clear();
            });
            playOnce("attack", false);
            playOnce("death", true);
        }

        // Plays a sheet once on the row's spitter: the frame at the start, the middle and
        // after the end (a few updates later, to show it stays on the last frame).
        private void playOnce(String sheet, boolean shoot) {
            then(1, () -> {
                long start = System.nanoTime();
                spitter.show(sheet, Engine.Facing.LEFT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC6 switching the spitter to the %s sheet on the game thread took %.2f ms "
                                + "(under 50: %b)", sheet, (System.nanoTime() - start) / 1e6,
                        (System.nanoTime() - start) / 1e6 < 50));
                sequence = new int[]{spitter.getSprite().getCurrentFrame(), -1, -1};
            });
            then(1, () -> {
            });
            // From the settings only: the picture is read later, by the background loader.
            java.util.Properties settings = ActorSprite.loadSettings(SAND_SPITTER + sheet + ".properties");
            int duration = ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame");
            then(duration / 2 - 1, () -> {
            });
            then(1, () -> sequence[1] = spitter.getSprite().getCurrentFrame());
            then(duration / 2 + 30, () -> {
            });
            then(1, () -> {
                ActorSprite sprite = spitter.getSprite();
                sequence[2] = sprite.getCurrentFrame();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "sand_spitter_in_zone: AC5 %s (%d frames x %d updates = %d updates): frame at the start %d, at "
                                + "the middle (update %d) %d, %d updates after the start %d; forward (start < middle < end): "
                                + "%b; ends on its last frame (%d) and stays: %b; finished = %b",
                        sheet, sprite.getFrameCount(), sprite.getUpdatesPerFrame(), sprite.getDuration(), sequence[0],
                        duration / 2, sequence[1], duration + 30, sequence[2],
                        sequence[0] < sequence[1] && sequence[1] < sequence[2], sprite.getFrameCount() - 1,
                        sequence[2] == sprite.getFrameCount() - 1, sprite.isFinished()));
                if (shoot) {
                    FrameCapture.request("sand_spitter_death");
                    FrameCapture.note("sand_spitter_in_zone: shot sand_spitter_death.png: the row's Sand Spitter on the "
                            + "death sheet's last frame (" + sequence[2] + "), next to the Drowned and the Marauder");
                }
            });
        }

        @Override
        protected void everyUpdate() {
            if (watchingLoad) {
                slowestWhileLoading = Math.max(slowestWhileLoading, game.getLastFrameMillis());
                framesWhileLoading++;
            }
            if (measuring != null) {
                measuring.add(game.getLastFrameMillis());
            }
            if (spitter != null) {
                spitter.update();
            }
            for (SandSpitterFigure figure : ring) {
                figure.update();
            }
        }

        // The player stopped facing right; a Drowned and the Sand Spitter to his right on the
        // same line (the spitter about 250 px away), on open ground.
        private void placeRow() {
            double[] place = openRow();
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Engine.Facing.RIGHT);
            drowned = new StandingMonster(place[0] + SPACING, place[1], 7);
            zone.prepare(drowned);
            drowned.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            spitter = new SandSpitterFigure("walk", place[0] + 2 * SPACING, place[1], Engine.Facing.LEFT, light);
            zone.getFigures().add(spitter);
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "sand_spitter_in_zone: player (the Marauder) at (%.0f, %.0f) facing RIGHT; a standing Drowned at "
                            + "(%.0f, %.0f) facing LEFT; the Sand Spitter (walk sheet, facing LEFT, toward the player) at "
                            + "(%.0f, %.0f), %.0f px from the player; all on open ground: %b",
                    player.getFeetX(), player.getFeetY(), drowned.getFeetX(), drowned.getFeetY(), place[0] + 2 * SPACING,
                    place[1], 2 * SPACING, zone.isOpenGround(place[0] + 2 * SPACING, place[1])));
        }

        // Open ground for the row, away from the NPCs (their labels would cover it): the
        // nearest such spot around the player's start.
        private double[] openRow() {
            double x0 = player.getFeetX();
            double y0 = player.getFeetY();
            for (int ring = 0; ring <= 2000; ring += 40) {
                for (int step = 0; step < Math.max(1, ring / 10); step++) {
                    double angle = 2 * Math.PI * step / Math.max(1, ring / 10);
                    double x = x0 + Math.cos(angle) * ring;
                    double y = y0 + Math.sin(angle) * ring;
                    if (rowIsOpen(x, y)) {
                        return new double[]{x, y};
                    }
                }
            }
            throw new IllegalStateException("No open ground for the Sand Spitter row");
        }

        private boolean rowIsOpen(double x, double y) {
            for (Npc npc : zone.getNpcs()) {
                if (Math.hypot(npc.getFeetX() - (x + SPACING), npc.getFeetY() - y) < 450) {
                    return false;
                }
            }
            for (double dx = -40; dx <= 2 * SPACING + 60; dx += 20) {
                for (double dy = -40; dy <= 40; dy += 40) {
                    if (!zone.isOpenGround(x + dx, y + dy)) {
                        return false;
                    }
                }
            }
            return true;
        }

        // Eight more spitters, one per facing, in a ring below the row (all on screen).
        private void placeRing() {
            double centreX = player.getFeetX() + SPACING;
            double centreY = player.getFeetY() + 230;
            for (Engine.Facing facing : Engine.Facing.values()) {
                double angle = Math.PI * 2 * facing.ordinal() / Engine.Facing.values().length;
                SandSpitterFigure figure = new SandSpitterFigure("walk", centreX + Math.cos(angle) * 250,
                        centreY + Math.sin(angle) * 110, facing, light);
                ring.add(figure);
                zone.getFigures().add(figure);
            }
            FrameCapture.note("sand_spitter_in_zone: AC6 eight Sand Spitters placed (one per facing, walk sheet, not "
                    + "moving) around (" + Math.round(centreX) + ", " + Math.round(centreY) + "); figures drawn = "
                    + zone.getFigures().size());
        }
    }

    // AC4, AC5, AC8: "Introduction" picked (speech text against the table), Continue, then
    // the Hillock reward text (two paragraphs; since D03 the r23 "Introduction" says it while
    // the reward isn't taken) scrolled by the wheel; frame times with the speech open.
    private static class NpcSpeech extends NpcScript {
        private static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        private int firstBefore;

        @Override
        protected String name() {
            return "npc_speech";
        }

        @Override
        protected void script() {
            // Since D03 the flags pick Tarkleigh's "Introduction": r24 (TarkleighIntroduction) once
            // the Hillock reward is taken, r23 (the two-paragraph TarkleighHillockReward) before.
            then(1, () -> {
                standAt(tarkleigh, 100);
                game.getQuestFlags().set(REWARD_TAKEN);
            });
            then(4, () -> {
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> FrameCapture.note("npc_speech: clicked Tarkleigh from " + distance(tarkleigh)
                    + " px: talk window open = " + talk.isOpen()));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(new java.awt.Point(960, 1000)));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("npc_speech");
                noteSpeech(speech, NpcTalk.get().text("TarkleighIntroduction"), "T:npctextaudio r21 TarkleighIntroduction");
            });
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            then(2, () -> FrameCapture.note("npc_speech: Continue -> list open = " + (talk.getList() != null)
                    + ", speech open = " + (talk.getSpeech() != null)));
            // The reward not taken: "Introduction" is r23, the two-paragraph text.
            then(1, () -> game.getQuestFlags().clear(REWARD_TAKEN));
            then(2, () -> {
            });
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                noteSpeech(speech, NpcTalk.get().text("TarkleighHillockReward"), "T:npctextaudio r20 TarkleighHillockReward");
                FrameCapture.note("npc_speech: Hillock Reward paragraphs = " + speech.paragraphs()
                        + " (a blank line between them: line " + blankLine(speech.getLines()) + " is empty)");
                placeMouse(speech.getLines().textPoint(2));
            });
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                firstBefore = lines.getFirstVisible();
                FrameCapture.request("npc_speech_reward");
                FrameCapture.note("npc_speech: Hillock Reward needs scrolling = " + (lines.getLineCount() > lines.getVisibleLines())
                        + " (" + lines.getLineCount() + " lines, " + lines.getVisibleLines() + " shown); first visible before = "
                        + firstBefore);
            });
            for (int i = 0; i < 3; i++) {
                then(2, () -> game.getMouse().turnWheel(1));
            }
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                FrameCapture.request("npc_speech_scrolled");
                FrameCapture.note("npc_speech: after 3 wheel steps: first visible = " + lines.getFirstVisible()
                        + " (greater than " + firstBefore + " = " + (lines.getFirstVisible() > firstBefore) + "), last visible "
                        + lines.getLastVisible() + " of " + lines.getLineCount());
            });
            measureFrames("speech panel open (Hillock Reward), mouse on its text");
            // The scrolled text left with Continue and picked again starts at its first line.
            then(1, () -> FrameCapture.note("npc_speech: before Continue: Hillock Reward first visible = "
                    + talk.getSpeech().getLines().getFirstVisible()));
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(new java.awt.Point(960, 1000)));
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                FrameCapture.request("npc_speech_reopen");
                FrameCapture.note("npc_speech: Continue, then Hillock Reward picked again: first visible after reopen = "
                        + lines.getFirstVisible() + " (= 1: " + (lines.getFirstVisible() == 1) + "), first line \""
                        + lines.getLine(lines.getFirstVisible()) + "\"");
            });
        }

        private void noteSpeech(NpcTalkPanel.Speech speech, String table, String source) {
            UiList lines = speech.getLines();
            StringBuilder shown = new StringBuilder();
            int widest = 0;
            for (String line : lines.getLines()) {
                shown.append(shown.length() == 0 ? "" : line.isEmpty() ? "\n" : " ").append(line);
                widest = Math.max(widest, UiText.width(line));
            }
            // A blank line stands for the table's paragraph break.
            String fromList = shown.toString().replace(" \n ", NpcTalk.PARAGRAPH_BREAK).replace("\n ", NpcTalk.PARAGRAPH_BREAK);
            boolean equal = fromList.equals(table);
            FrameCapture.note("npc_speech: speech \"" + speech.getTitle() + "\" open = " + (talk.getSpeech() == speech)
                    + ", list open = " + (talk.getList() != null) + "; text from " + source);
            FrameCapture.note("npc_speech: speech text equals table = " + equal + "; number of lines = " + lines.getLineCount()
                    + ", shown " + lines.getVisibleLines() + "; widest line = " + widest + " px, block width = "
                    + lines.textWidth() + " px (<= : " + (widest <= lines.textWidth()) + "); panel " + speech.getLeft() + ", "
                    + speech.getTop() + " size " + speech.getWidth() + " x " + speech.getHeight()
                    + "; buttons \"" + speech.getContinueButton().getLabel() + "\" " + speech.getContinueButton().bounds()
                    + " and \"" + speech.getGoodbyeButton().getLabel() + "\" " + speech.getGoodbyeButton().bounds());
            for (int i = 1; i <= lines.getLineCount(); i++) {
                FrameCapture.note("npc_speech:   line " + i + ": \"" + lines.getLine(i) + "\" (" + UiText.width(lines.getLine(i))
                        + " px)");
            }
        }

        private static int blankLine(UiList lines) {
            for (int i = 1; i <= lines.getLineCount(); i++) {
                if (lines.getLine(i).isEmpty()) {
                    return i;
                }
            }
            return -1;
        }
    }

    // Spec 032 (TODO D03), shared by the two dialogue scenarios: the NPC ids, the flag sets and
    // the table's texts (T:npctextaudio Text, copied here to check resources/npc_talk.txt).
    private abstract static class DialogueScript extends NpcScript {
        protected static final String NESSA = "Metadata/NPC/Act1/Nessa";
        protected static final String BESTEL = "Metadata/NPC/Act1/Bestel";
        protected static final String FAIRGRAVES = "Metadata/NPC/Act1/Fairgraves";
        protected static final String TOWN = "Visited-1_town";
        protected static final String KILLED_HILLOCK = "a1q1-KilledHillock";
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(960, 1000);
        // T:npctextaudio r21 TarkleighIntroduction.
        protected static final String TARKLEIGH_INTRODUCTION = "Fine work with Hillock. Where'd you learn to fight like "
                + "that? No, forget I asked. We exiles have no history. Dominus took it from us when he had his "
                + "Blackguards dump us in the water out there.";
        // T:npctextaudio r1 NessaIntro2 (Characters Metadata/Characters/Str/Str: the Marauder's).
        protected static final String NESSA_MARAUDER = "Tala moana, Marauder of Ngamakanui. No need to be surprised, "
                + "Karui. My father and I were amongst those who tried to save your people from ignorance and "
                + "damnation. My father paid for his arrogance with his life. I'm still paying for mine.\n\nI'm Nessa. "
                + "And I suppose I should thank you ridding us of Hillock, that putrid giant you felled out there.\n\n"
                + "Be careful in the days to come. Karui savagery is nothing when compared to the ferocity that is "
                + "Wraeclast.";
        // T:npctextaudio r156 WoundedExileBeachNoWeapon and r154 WoundedExileBeachWeapon.
        protected static final String EXILE_NO_WEAPON = "You and I, we're the only ones that made it to shore... Alive, "
                + "anyway.\n\nThis place is crawling with criminals. Find something you can defend yourself with.";
        protected static final String EXILE_WEAPON = "You and I, we're the only ones that made it to shore... Alive, "
                + "anyway.\n\nLooks like you found something you can defend yourself with. Good, this place is crawling "
                + "with criminals. There's smoke rising just east of here. Could be worth checking if there's-";

        protected static QuestFlags flagsOf(String... set) {
            QuestFlags flags = new QuestFlags();
            for (String flag : set) {
                flags.set(flag);
            }
            return flags;
        }

        protected static NpcTalk.Option row(String npcId, int row) {
            for (NpcTalk.Option option : NpcTalk.get().rowsOf(npcId)) {
                if (option.row() == row) {
                    return option;
                }
            }
            throw new IllegalStateException("No T:npctalk r" + row + " for " + npcId);
        }

        // "Introduction (r23), Lioneye's Watch (r29), ..."
        protected static String described(java.util.List<NpcTalk.Option> options) {
            StringBuilder text = new StringBuilder();
            for (NpcTalk.Option option : options) {
                text.append(text.length() == 0 ? "" : ", ").append(option.title()).append(" (r").append(option.row())
                        .append(' ').append(option.category()).append(')');
            }
            return text.toString();
        }

        protected static java.util.List<String> titles(java.util.List<NpcTalk.Option> options) {
            java.util.List<String> titles = new java.util.ArrayList<>();
            for (NpcTalk.Option option : options) {
                titles.add(option.title());
            }
            return titles;
        }
    }

    // AC1-AC6, AC8: the dialogue data with no window: the rows loaded, the options the flag
    // sets A-D show (each on a fresh QuestFlags), the texts per class, the three introductions
    // read through NpcTalk.read (what a click on a row of the window calls) and the Dying
    // Exile's two texts.
    private static class DialogueFlagsOptions extends DialogueScript {
        @Override
        protected String name() {
            return "dialogue_flags_options";
        }

        @Override
        protected void script() {
            then(1, this::noteLoad);
            then(1, this::noteSetA);
            then(1, this::noteSetB);
            then(1, this::noteSetC);
            then(1, this::noteSetD);
            then(1, this::noteTexts);
            then(1, this::noteReading);
            // Near the exile (the window closes beyond ZoneScene.TALK_CLOSE_DISTANCE), the
            // mouse off the window.
            then(4, () -> {
                standAt(exile, 150);
                placeMouse(MOUSE_AWAY);
            });
            then(4, this::noteDyingExile);
            then(2, () -> FrameCapture.request("dialogue_flags_exile"));
            then(2, () -> {
                talk.close();
                note("AC8 the zone's talk window closed again: open = " + talk.isOpen());
            });
        }

        private void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        // AC1: options per NPC and their rows against the table's ranges.
        private void noteLoad() {
            NpcTalk data = NpcTalk.get();
            Object[][] table = {{NESSA, 23, 0, 22}, {TARKLEIGH, 35, 23, 57}, {BESTEL, 22, 58, 79},
                    {FAIRGRAVES, 9, 164, 172}, {DYING_EXILE, 4, 173, 176}};
            for (Object[] npc : table) {
                String id = (String) npc[0];
                java.util.List<NpcTalk.Option> rows = data.rowsOf(id);
                int first = rows.get(0).row();
                int last = rows.get(rows.size() - 1).row();
                boolean contiguous = last - first + 1 == rows.size();
                note("AC1 " + data.nameOf(id) + " (" + id + "): " + rows.size() + " options loaded, rows r" + first + "-r"
                        + last + " (one per row: " + contiguous + "); table T:npctalk: " + npc[1] + " (r" + npc[2] + "-r"
                        + npc[3] + ") -> equal = " + (rows.size() == (int) npc[1] && first == (int) npc[2]
                        && last == (int) npc[3] && contiguous));
            }
            note("AC1 texts loaded = " + data.textCount() + " (T:npctextaudio r0-67 and r145-156 but r153, which no "
                    + "option names: 79 expected -> " + (data.textCount() == 79) + "); missing keys = "
                    + data.missingTextKeys().size() + " " + data.missingTextKeys());
        }

        private void noteTitles(String set, String npcId, QuestFlags flags, java.util.List<String> byHand) {
            java.util.List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(npcId, flags);
            note(set + " " + NpcTalk.get().nameOf(npcId) + " visible: " + described(shown) + "; worked out by hand "
                    + "from the table: " + byHand + " -> equal = " + titles(shown).equals(byHand));
        }

        private void noteRow(String set, String npcId, int number, QuestFlags flags) {
            NpcTalk.Option option = row(npcId, number);
            note(set + " r" + number + " " + option.title() + " present " + option.present() + " missing "
                    + option.missing() + " -> visible = " + option.fits(flags));
        }

        // AC2: a new character in town.
        private void noteSetA() {
            QuestFlags flags = flagsOf(TOWN);
            note("AC2 set A flags " + flags.getFlags());
            noteTitles("AC2 A", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Purchase Items",
                    "Sell Items"));
            noteTitles("AC2 A", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC2 A", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Gamble for Items",
                    "Sell Items", "Respecialisation"));
            boolean brutus = false;
            int introductions = 0;
            for (String npc : new String[]{NESSA, TARKLEIGH, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().optionsOf(npc, flags)) {
                    brutus |= option.title().equals("Brutus");
                    if (npc.equals(TARKLEIGH) && option.title().equals("Introduction")) {
                        introductions++;
                        note("AC2 A Tarkleigh's Introduction shown is r" + option.row() + " (r23 expected: "
                                + (option.row() == 23) + ")");
                    }
                }
            }
            note("AC2 A Tarkleigh shows " + introductions + " Introduction (1 expected: " + (introductions == 1)
                    + "); a Brutus option shown by any of the three = " + brutus + " (needs Visited-1_7)");
            for (String npc : new String[]{NESSA, TARKLEIGH, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().rowsOf(npc)) {
                    noteRow("AC2 A", npc, option.row(), flags);
                }
            }
        }

        // AC3: the Hillock reward, before and after it is taken; reading r23.
        private void noteSetB() {
            QuestFlags flags = flagsOf(TOWN, KILLED_HILLOCK);
            note("AC3 set B1 flags " + flags.getFlags());
            noteTitles("AC3 B1", TARKLEIGH, flags, java.util.List.of("Hillock Reward", "Introduction", "Lioneye's Watch",
                    "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            for (int number : new int[]{23, 24, 25}) {
                noteRow("AC3 B1", TARKLEIGH, number, flags);
            }
            java.util.List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(TARKLEIGH, flags);
            note("AC3 B1 first option = " + shown.get(0).title() + " (r" + shown.get(0).row() + ", "
                    + shown.get(0).category() + ", offer " + shown.get(0).offer() + ") -> Hillock Reward r25 first = "
                    + (shown.get(0).row() == 25));
            boolean before = flags.has("TarkleighIntroduced");
            NpcTalk.get().read(row(TARKLEIGH, 23), flags);
            note("AC3 B1 read r23 Introduction: TarkleighIntroduced before = " + before + ", after = "
                    + flags.has("TarkleighIntroduced") + "; flags now " + flags.getFlags());
            noteTitles("AC3 B1 (Tarkleigh introduced)", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction",
                    "Tarkleigh", "Purchase Items", "Sell Items"));
            noteTitles("AC3 B1 (Tarkleigh introduced)", BESTEL, flags, java.util.List.of("Introduction", "Tarkleigh",
                    "Drowned Dead", "Gamble for Items", "Sell Items", "Respecialisation"));
            flags.set(REWARD_TAKEN);
            note("AC3 set B2 flags " + flags.getFlags());
            noteTitles("AC3 B2", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            for (int number : new int[]{23, 24, 25}) {
                noteRow("AC3 B2", TARKLEIGH, number, flags);
            }
            for (NpcTalk.Option option : NpcTalk.get().optionsOf(TARKLEIGH, flags)) {
                if (option.title().equals("Introduction")) {
                    note("AC3 B2 Introduction now resolves to r" + option.row() + " (r24 expected: " + (option.row() == 24)
                            + "), text key " + option.textKeys());
                }
            }
        }

        // AC4: the Mercy Mission received; then the prison reached and Brutus' quest, then
        // Brutus killed.
        private void noteSetC() {
            QuestFlags flags = flagsOf(TOWN, "a1q5-ReceivedQuest");
            note("AC4 set C flags " + flags.getFlags());
            noteTitles("AC4 C", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Purchase Items",
                    "Sell Items"));
            noteTitles("AC4 C", BESTEL, flags, java.util.List.of("The Medicine Chest", "Introduction", "Drowned Dead",
                    "Gamble for Items", "Sell Items", "Respecialisation"));
            noteTitles("AC4 C", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            // Every row of Nessa and Bestel that names a Mercy Mission (a1q5) flag.
            for (String npc : new String[]{NESSA, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().rowsOf(npc)) {
                    if (String.join(",", option.present()).contains("a1q5-")
                            || String.join(",", option.missing()).contains("a1q5-")) {
                        noteRow("AC4 C", npc, option.row(), flags);
                    }
                }
            }
        }

        private void noteSetD() {
            QuestFlags flags = flagsOf(TOWN, "Visited-1_7", "a1q2-ReceivedQuest");
            note("AC4 set D1 flags " + flags.getFlags());
            noteTitles("AC4 D1", NESSA, flags, java.util.List.of("Lioneye's Watch", "Brutus", "Introduction",
                    "Purchase Items", "Sell Items"));
            noteTitles("AC4 D1", TARKLEIGH, flags, java.util.List.of("Brutus", "Introduction", "Lioneye's Watch",
                    "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC4 D1", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Brutus",
                    "Gamble for Items", "Sell Items", "Respecialisation"));
            noteBrutusRows("AC4 D1", flags);
            flags.set("a1q2-KilledBrutus");
            note("AC4 set D2 flags " + flags.getFlags());
            noteTitles("AC4 D2", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Brutus",
                    "Purchase Items", "Sell Items"));
            noteTitles("AC4 D2", TARKLEIGH, flags, java.util.List.of("Brutus Reward", "Brutus", "Introduction",
                    "Lioneye's Watch", "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC4 D2", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Gamble for Items",
                    "Sell Items", "Respecialisation"));
            noteBrutusRows("AC4 D2", flags);
        }

        private void noteBrutusRows(String set, QuestFlags flags) {
            noteRow(set, NESSA, 10, flags);
            noteRow(set, NESSA, 12, flags);
            noteRow(set, TARKLEIGH, 26, flags);
            noteRow(set, TARKLEIGH, 27, flags);
            noteRow(set, BESTEL, 66, flags);
        }

        // AC5: the Marauder's texts, the class pick and the fallback.
        private void noteTexts() {
            NpcTalk data = NpcTalk.get();
            NpcTalk.Option introduction = row(TARKLEIGH, 24);
            String tarkleigh = data.textFor(introduction.textKeys(), CharacterClass.MARAUDER);
            note("AC5 Tarkleigh r24 Introduction, keys " + introduction.textKeys() + ": the Marauder's text equals "
                    + "T:npctextaudio r21 word for word = " + TARKLEIGH_INTRODUCTION.equals(tarkleigh));
            for (int number : new int[]{0, 58}) {
                String npc = number == 0 ? NESSA : BESTEL;
                NpcTalk.Option option = row(npc, number);
                for (String key : option.textKeys()) {
                    note("AC5 " + data.nameOf(npc) + " r" + number + " key " + key + ": Characters " + data.classOf(key));
                }
                String picked = data.textFor(option.textKeys(), CharacterClass.MARAUDER);
                String pickedKey = null;
                int place = 0;
                for (int i = 0; i < option.textKeys().size(); i++) {
                    if (data.text(option.textKeys().get(i)).equals(picked)) {
                        pickedKey = option.textKeys().get(i);
                        place = i + 1;
                    }
                }
                note("AC5 " + data.nameOf(npc) + "'s Introduction for the Marauder: text " + place + " of "
                        + option.textKeys().size() + ", " + pickedKey + " (Characters " + data.classOf(pickedKey)
                        + ", the Marauder's = " + CharacterClass.MARAUDER.getCharactersId().equals(data.classOf(pickedKey))
                        + "): \"" + picked.replace("\n", "\\n") + "\"");
            }
            String nessa = data.textFor(row(NESSA, 0).textKeys(), CharacterClass.MARAUDER);
            note("AC5 Nessa's picked text equals the table's Marauder row (T:npctextaudio r1 NessaIntro2) = "
                    + NESSA_MARAUDER.equals(nessa));
            String town = data.textFor("TarkleighOnTown", CharacterClass.MARAUDER);
            note("AC5 key TarkleighOnTown (T:npctextaudio r24) has no class-specific text (Characters empty: "
                    + (data.classOf("TarkleighOnTown") == null) + "): fallback to the text for every class = "
                    + (town != null && town.equals(data.text("TarkleighOnTown"))));
            String witch = data.textFor("NessaIntro1", CharacterClass.MARAUDER);
            note("AC5 key NessaIntro1 alone (the Witch's text) for the Marauder: " + (witch == null ? "none fits (null)"
                    : "a text"));
            note("AC5 missing keys = " + data.missingTextKeys().size());
        }

        // AC6: the three introductions read twice each.
        private void noteReading() {
            QuestFlags flags = flagsOf(TOWN);
            Object[][] reads = {{NESSA, 0, "NessaIntroduced"}, {TARKLEIGH, 23, "TarkleighIntroduced"},
                    {BESTEL, 58, "BestelIntroduced"}};
            for (Object[] read : reads) {
                NpcTalk.Option option = row((String) read[0], (int) read[1]);
                java.util.Set<String> before = new java.util.LinkedHashSet<>(flags.getFlags());
                NpcTalk.get().read(option, flags);
                java.util.Set<String> after = new java.util.LinkedHashSet<>(flags.getFlags());
                java.util.Set<String> added = new java.util.LinkedHashSet<>(after);
                added.removeAll(before);
                note("AC6 read " + NpcTalk.get().nameOf((String) read[0]) + " r" + read[1] + " " + option.title()
                        + ": flags before " + before + " -> after " + after + "; added " + added + " (= [" + read[2]
                        + "]: " + added.equals(java.util.Set.of(read[2])) + ")");
                NpcTalk.get().read(option, flags);
                java.util.Set<String> again = new java.util.LinkedHashSet<>(flags.getFlags());
                note("AC6 read r" + read[1] + " a second time: flags " + again + " -> no flag added or lost = "
                        + again.equals(after));
            }
        }

        // AC8: the Dying Exile's speech through DyingExileScene.talk on a fresh scene (the
        // zone's scene is left as it is): unarmed in the zone's own talk window, shot as
        // dialogue_flags_exile; armed in a window of its own.
        private void noteDyingExile() {
            Player unarmed = new Player(CharacterClass.MARAUDER, exile.getFeetX(), exile.getFeetY());
            new DyingExileScene(1, 1).talk(exile, unarmed, talk);
            String first = talk.getSpeech() == null ? null : talk.getSpeech().getText();
            note("AC8 Dying Exile without a weapon: speech \"" + (talk.getSpeech() == null ? "none"
                    : talk.getSpeech().getTitle()) + "\", option list shown = " + (talk.getList() != null)
                    + ", first text equals T:npctextaudio r156 = " + EXILE_NO_WEAPON.equals(first)
                    + " (shot dialogue_flags_exile)");
            NpcTalkPanel window = new NpcTalkPanel(new QuestFlags(), CharacterClass.MARAUDER);
            Player armed = new Player(CharacterClass.MARAUDER, exile.getFeetX(), exile.getFeetY());
            armed.getEquipment().equip(EquipmentSlot.MAIN_HAND, new Item(ItemBase.DRIFTWOOD_CLUB));
            new DyingExileScene(1, 1).talk(exile, armed, window);
            String weapon = window.getSpeech() == null ? null : window.getSpeech().getText();
            note("AC8 Dying Exile with a weapon: first text equals T:npctextaudio r154 = " + EXILE_WEAPON.equals(weapon)
                    + "; his third text (r176 _have_weapon2_, WoundedExileBeachWeaponCont, T:npctextaudio r155) loaded = "
                    + (NpcTalk.get().text("WoundedExileBeachWeaponCont") != null));
            window.close();
        }
    }

    // AC7, AC9: Tarkleigh's window opened through the click path in set A, after Hillock is
    // killed and after his reward is taken ("Introduction" picked: r24's text); frame times
    // with the list open, its options checked against the flags every update.
    private static class DialogueFlagsPanel extends DialogueScript {
        // Updates (60 a second) a flag's tracker banner takes to go, with a margin.
        private static final int BANNER_WAIT = (int) Math.ceil(QuestTracker.BANNER_SECONDS * 60) + 60;

        @Override
        protected String name() {
            return "dialogue_flags_panel";
        }

        @Override
        protected void script() {
            frameCriterion = "AC9";
            then(1, () -> {
                QuestFlags flags = game.getQuestFlags();
                flags.clearAll();
                flags.set(TOWN);
                standAt(tarkleigh, 100);
                FrameCapture.note(name() + ": set A: flags " + flags.getFlags() + "; Tarkleigh's options (debug hook, "
                        + "no window) " + game.visibleOptionTitles(TARKLEIGH));
            });
            then(4, () -> {
            });
            openAndShoot("dialogue_tarkleigh_1", "A");
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            // The flag starts the quest tracker's banner and message (QuestTracker.BANNER_SECONDS,
            // 4.5 s) at the top of the screen: they are let fade before the window opens again.
            then(BANNER_WAIT, () -> {
                game.getQuestFlags().set(KILLED_HILLOCK);
                FrameCapture.note(name() + ": Goodbye: window open = " + talk.isOpen() + "; set " + KILLED_HILLOCK
                        + ": flags " + game.getQuestFlags().getFlags() + "; options (debug hook) "
                        + game.visibleOptionTitles(TARKLEIGH));
            });
            openAndShoot("dialogue_tarkleigh_2", "B (Hillock killed)");
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            then(BANNER_WAIT, () -> {
                game.getQuestFlags().set(REWARD_TAKEN);
                FrameCapture.note(name() + ": Goodbye; set " + REWARD_TAKEN + ": flags " + game.getQuestFlags().getFlags()
                        + "; options (debug hook) " + game.visibleOptionTitles(TARKLEIGH));
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                noteList("B (reward taken)");
                FrameCapture.note(name() + ": TarkleighIntroduced before picking Introduction = "
                        + game.getQuestFlags().has("TarkleighIntroduced"));
            });
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("dialogue_tarkleigh_3");
                FrameCapture.note(name() + ": AC7 dialogue_tarkleigh_3: speech open = " + (speech != null) + ", title \""
                        + (speech == null ? "" : speech.getTitle()) + "\", text equals T:npctextaudio r21 "
                        + "TarkleighIntroduction (the r24 row's text) = " + (speech != null
                        && TARKLEIGH_INTRODUCTION.equals(speech.getText())) + ", equals r20 TarkleighHillockReward (r23's) = "
                        + (speech != null && speech.getText().equals(NpcTalk.get().text("TarkleighHillockReward")))
                        + "; panel " + (speech == null ? "" : speech.getLeft() + ", " + speech.getTop() + " size "
                        + speech.getWidth() + " x " + speech.getHeight()) + "; text " + UiText.TEXT_SIZE + " px");
                FrameCapture.note(name() + ": AC6 picking Introduction through the window set TarkleighIntroduced = "
                        + game.getQuestFlags().has("TarkleighIntroduced"));
            });
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                noteList("after Continue");
            });
            measureFrames("Tarkleigh's option list open, its options checked against the flags every update");
        }

        private void openAndShoot(String shot, String set) {
            click(() -> onNpc(tarkleigh));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request(shot);
                noteList(set + ", " + shot);
            });
        }

        private void noteList(String label) {
            NpcTalkPanel.OptionList list = talk.getList();
            if (list == null) {
                FrameCapture.note(name() + ": AC7 " + label + ": no option list open");
                return;
            }
            FrameCapture.note(name() + ": AC7 " + label + ": list of " + list.getName() + " at (" + list.getLeft() + ", "
                    + list.getTop() + ") size " + list.getWidth() + " x " + list.getHeight() + " (on the 1920x1080 screen: "
                    + (list.getLeft() >= 0 && list.getTop() >= 0 && list.getLeft() + list.getWidth() <= 1920
                    && list.getTop() + list.getHeight() <= 1080) + "); labels " + UiText.TEXT_SIZE + " px (font height "
                    + UiText.fontHeight() + " px, >= 28: " + (UiText.fontHeight() >= 28) + ")");
            FrameCapture.note(name() + ": AC7 " + label + ": options shown " + described(list.getOptions())
                    + "; the flags show " + titles(NpcTalk.get().optionsOf(TARKLEIGH, game.getQuestFlags()))
                    + " -> equal = " + titles(list.getOptions()).equals(game.visibleOptionTitles(TARKLEIGH)));
            int k = 1;
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                FrameCapture.note(name() + ": AC7 " + label + ": row " + k++ + " \"" + row.getLabel() + "\" category "
                        + row.getOption().category() + (row.getOption().row() >= 0 ? " r" + row.getOption().row() : "")
                        + ", gold marker = " + row.isMarked() + " at " + row.bounds());
            }
        }
    }

    // Spec 033 (TODO D04), shared by the two reward window scenarios: the offers, what the
    // table says of each (copied here from T:questrewardoffers and T:questrewards to check
    // resources/quest_rewards.txt), and notes on the window.
    private abstract static class RewardScript extends DialogueScript {
        // Offer id, its T:questrewardoffers row, its QuestFlag (null: none), its rows in
        // T:questrewards, its Marauder rows.
        protected static final Object[][] OFFERS = {
                {"a1q1", 0, "a1q1-QuestRewardTaken", "r0-35", "r13-15"},
                {"a1q5", 1, "a1q5-QuestRewardTaken", "r535-537", "r535-537 (every class)"},
                {"a1q5b", 2, "a1q5-QuestReward2Taken", "r538-581", "r550-552"},
                {"a1q4", 3, "a1q4-QuestRewardTaken", "r36-69", "r47-50"},
                {"a1q4b", 4, "a1q4-QuestReward2Taken", "r70-81", "r73"},
                {"a1q8", 5, null, "r686", "r686 (every class)"},
                {"a1q7", 6, null, "r675", "r675 (every class)"},
                {"a1q2", 7, "a1q2-QuestRewardTaken", "r148-188", "r158-161"},
                {"a1q2b", 8, "a1q2-NessaRewardTaken", "r82-126 (gems; r127-147 body armours left out)", "r95-99"},
                {"a1q6", 9, null, "r682", "r682 (every class)"},
                {"a1q3", 10, "a1q3-QuestRewardTaken", "r189-245", "r209-215"},
                {"a1q9", 11, null, "r683", "r683 (every class)"},
        };
        // T:queststates r0 Text (a1q1, Order 0), copied from the table.
        protected static final String QUEST_COMPLETE = "Quest Complete - You have killed Hillock and received a reward "
                + "from Tarkleigh.";
        // T:queststates r1 and r3 Text.
        protected static final String TALK_TO_TARKLEIGH = "You have killed Hillock, the zombie attacking the town. Talk "
                + "to Tarkleigh for a reward.";
        protected static final String ENTER_THE_GATE = "You have killed Hillock, the zombie attacking the town. Enter "
                + "through the gate for a reward.";

        protected int gemCount() {
            int count = 0;
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getKind() == Item.Kind.GEM) {
                    count++;
                }
            }
            return count;
        }

        protected String gemsInBag() {
            StringBuilder names = new StringBuilder();
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getKind() == Item.Kind.GEM) {
                    names.append(names.length() == 0 ? "" : ", ").append(placed.item().getName()).append(" level ")
                            .append(placed.item().getGemLevel()).append(" at cell (").append(placed.column()).append(", ")
                            .append(placed.row()).append(')');
                }
            }
            return names.length() == 0 ? "none" : names.toString();
        }

        // "Ground Slam (available), Molten Strike (available), ..."
        protected static String cellsOf(QuestRewardWindow window) {
            StringBuilder text = new StringBuilder();
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                text.append(text.length() == 0 ? "" : ", ").append(cell.getName()).append(cell.isAvailable() ? " (available)"
                        : " (not built: " + cell.getOffered().reason() + ")");
            }
            return text.toString();
        }

        protected String journalLine() {
            QuestLog.State state = QuestLog.get().quest("a1q1").currentState(game.getQuestFlags());
            return state == null ? "not started" : "T:queststates r" + state.row() + " \"" + state.text() + "\"";
        }

        protected void noteWindow(String label, QuestRewardWindow window) {
            if (window == null) {
                FrameCapture.note(name() + ": " + label + ": no reward window open");
                return;
            }
            boolean onScreen = window.getLeft() >= 0 && window.getTop() >= 0 && window.getLeft() + window.getWidth() <= 1920
                    && window.getTop() + window.getHeight() <= 1080;
            FrameCapture.note(name() + ": " + label + ": reward window of " + window.getOffer().getId() + " \""
                    + window.getWindowTitle() + "\" at (" + window.getLeft() + ", " + window.getTop() + ") size "
                    + window.getWidth() + " x " + window.getHeight() + "; centred = " + (window.getLeft() * 2
                    + window.getWidth() == 1920) + " (middle x " + (window.getLeft() + window.getWidth() / 2)
                    + "), on the screen = " + onScreen + "; background GenericRewardBackground 849 x 393 at "
                    + QuestRewardWindow.PICTURE_SCALE + "; text " + UiText.TEXT_SIZE + " px (font height "
                    + UiText.fontHeight() + " px)");
            int k = 1;
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                FrameCapture.note(name() + ": " + label + ":   cell " + k++ + " \"" + cell.getName() + "\" (T:questrewards r"
                        + cell.getOffered().reward().row() + ", " + cell.getOffered().reward().baseId() + ") available = "
                        + cell.isAvailable() + ", name lines " + cell.getNameLines() + ", slot " + cell.slotBounds()
                        + ", cell " + cell.bounds() + " (inside the window: " + new java.awt.Rectangle(window.getLeft(),
                        window.getTop(), window.getWidth(), window.getHeight()).contains(cell.bounds()) + ")");
            }
            FrameCapture.note(name() + ": " + label + ":   button \"" + window.getCloseButton().getLabel() + "\" "
                    + window.getCloseButton().bounds());
        }
    }

    // AC1-AC6, AC10: the reward data, the items shown for the Marauder, taking Molten Strike
    // through the debug hook (no NPC panel), the refused takes, the journal text and the frame
    // times with a reward window open.
    private static class RewardWindowLogic extends RewardScript {
        private QuestRewardWindow taken;

        @Override
        protected String name() {
            return "reward_window_logic";
        }

        @Override
        protected void script() {
            frameCriterion = "AC10";
            then(1, this::noteData);
            then(1, this::noteItems);
            then(1, this::takeMoltenStrike);
            then(1, this::takeAgain);
            then(1, this::takeIntoFullBag);
            then(1, this::takeNotBuilt);
            then(1, this::noteJournal);
            // AC10: the a1q5 window open (its flag is not set), the mouse on a cell: its tooltip
            // is drawn every frame.
            then(2, () -> {
                talk.openReward("a1q5");
                placeMouse(centre(talk.getReward().getCells().get(1).slotBounds()));
            });
            measureFrames("reward window a1q5 open, the mouse on a cell (its tooltip drawn)");
            then(1, () -> {
                // One shot so the capture run has a picture (the spec asks for none): the window
                // the frame times were measured with.
                FrameCapture.request("reward_window_logic");
                FrameCapture.note(name() + ": AC10 window still open after the frames = " + (talk.getReward() != null)
                        + "; shot reward_window_logic (the a1q5 window of the frame times)");
            });
            then(2, () -> {
            });
        }

        // AC1: per offer the rows loaded, the table rows, the Marauder's rows and the taken flag.
        private void noteData() {
            QuestRewards rewards = QuestRewards.get();
            FrameCapture.note(name() + ": AC1 resources/quest_rewards.txt loaded: " + rewards.getOffers().size()
                    + " offers");
            for (Object[] expected : OFFERS) {
                QuestRewards.Offer offer = rewards.offer((String) expected[0]);
                java.util.List<QuestRewards.Reward> rows = offer.getRewards();
                StringBuilder marauder = new StringBuilder();
                for (QuestRewards.Reward reward : rows) {
                    if (reward.isFor(CharacterClass.MARAUDER)) {
                        marauder.append(marauder.length() == 0 ? "" : ", ").append('r').append(reward.row()).append(' ')
                                .append(rewards.nameOf(reward.baseId()));
                    }
                }
                boolean flagEqual = java.util.Objects.equals(offer.takenFlag(), expected[2]);
                FrameCapture.note(name() + ": AC1 offer " + offer.getId() + " (T:questrewardoffers r" + expected[1]
                        + ", quest " + offer.getQuestId() + "): " + rows.size() + " rows loaded, T:questrewards "
                        + rowSpan(rows) + " (table: " + expected[3] + "); Marauder rows: " + marauder + " (table: "
                        + expected[4] + "); taken flag " + offer.takenFlag() + " equals the table (" + expected[2] + ") = "
                        + flagEqual);
            }
            QuestRewards.Offer a1q1 = rewards.offer("a1q1");
            java.util.List<QuestRewards.Offered> mine = a1q1.itemsFor(CharacterClass.MARAUDER);
            FrameCapture.note(name() + ": AC1 a1q1 has 36 rows = " + (a1q1.getRewards().size() == 36) + ", 3 for the Marauder = "
                    + (mine.size() == 3) + ": " + mine.get(0).name() + " r" + mine.get(0).reward().row() + ", "
                    + mine.get(1).name() + " r" + mine.get(1).reward().row() + ", " + mine.get(2).name() + " r"
                    + mine.get(2).reward().row());
        }

        // "r0-35" for a run of rows, else the runs joined.
        private static String rowSpan(java.util.List<QuestRewards.Reward> rows) {
            StringBuilder text = new StringBuilder();
            int start = -1;
            int last = -2;
            for (QuestRewards.Reward reward : rows) {
                if (reward.row() != last + 1) {
                    if (start >= 0) {
                        text.append(text.length() == 0 ? "" : ", ").append('r').append(start)
                                .append(start == last ? "" : "-" + last);
                    }
                    start = reward.row();
                }
                last = reward.row();
            }
            if (start >= 0) {
                text.append(text.length() == 0 ? "" : ", ").append('r').append(start).append(start == last ? "" : "-" + last);
            }
            return text.toString();
        }

        // AC2: the items the windows show for the Marauder (opened by the debug hook).
        private void noteItems() {
            game.getQuestFlags().clearAll();
            talk.openReward("a1q1");
            QuestRewardWindow window = talk.getReward();
            FrameCapture.note(name() + ": AC2 a1q1 for the Marauder: " + cellsOf(window) + " -> \"Ground Slam, Molten "
                    + "Strike, Shield Crush\" all available = " + (cellsOf(window).equals("Ground Slam (available), "
                    + "Molten Strike (available), Shield Crush (available)")));
            talk.close();
            talk.openReward("a1q5");
            window = talk.getReward();
            boolean noneBuilt = true;
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                noneBuilt &= !cell.isAvailable();
            }
            FrameCapture.note(name() + ": AC2 a1q5 for the Marauder: " + cellsOf(window) + "; " + window.getCells().size()
                    + " items, all not built = " + noneBuilt);
            talk.close();
            for (String id : new String[]{"a1q5b", "a1q4", "a1q4b", "a1q2b", "a1q2", "a1q3", "a1q6", "a1q7", "a1q8", "a1q9"}) {
                talk.openReward(id);
                FrameCapture.note(name() + ": AC2 (other offers, debug hook) " + id + ": " + cellsOf(talk.getReward()));
                talk.close();
            }
        }

        // AC3, AC6 before: Molten Strike taken from a1q1 through the debug hook.
        private void takeMoltenStrike() {
            QuestFlags flags = game.getQuestFlags();
            flags.clearAll();
            flags.set(TOWN);
            flags.set(KILLED_HILLOCK);
            FrameCapture.note(name() + ": AC6 before the take (flags " + flags.getFlags() + "): journal a1q1 = "
                    + journalLine() + "; equals r1 \"Talk to Tarkleigh\" = " + journalLine().contains(TALK_TO_TARKLEIGH)
                    + ", equals r3 \"Enter through the gate\" = " + journalLine().contains(ENTER_THE_GATE));
            int gemsBefore = gemCount();
            boolean flagBefore = flags.has(REWARD_TAKEN);
            java.util.List<String> optionsBefore = game.visibleOptionTitles(TARKLEIGH);
            talk.openReward("a1q1");
            taken = talk.getReward();
            QuestRewardWindow.Result result = taken.take(1);
            FrameCapture.note(name() + ": AC3 take item 2 of a1q1 (" + taken.getCells().get(1).getName() + "): result "
                    + result + "; window open after = " + (talk.getReward() != null));
            FrameCapture.note(name() + ": AC3 inventory gems before " + gemsBefore + ", after " + gemCount() + " (+1 = "
                    + (gemCount() == gemsBefore + 1) + "); the gem taken: " + taken.getLastTaken().getName() + " level "
                    + taken.getLastTaken().getGemLevel() + " (Molten Strike level 1 = " + (taken.getLastTaken().getBase()
                    == ItemBase.MOLTEN_STRIKE_GEM && taken.getLastTaken().getGemLevel() == 1) + "); bag gems: " + gemsInBag());
            FrameCapture.note(name() + ": AC3 flag " + REWARD_TAKEN + " before " + (flagBefore ? "set" : "unset") + ", after "
                    + (flags.has(REWARD_TAKEN) ? "set" : "unset"));
            java.util.List<String> optionsAfter = game.visibleOptionTitles(TARKLEIGH);
            FrameCapture.note(name() + ": AC3 Tarkleigh's visible options before " + optionsBefore + " (Hillock Reward present = "
                    + optionsBefore.contains("Hillock Reward") + "), after " + optionsAfter + " (Hillock Reward present = "
                    + optionsAfter.contains("Hillock Reward") + ")");
        }

        // AC4: a second take on a1q1 (the hook again, and the old window), then a full bag.
        private void takeAgain() {
            QuestFlags flags = game.getQuestFlags();
            int gemsBefore = gemCount();
            java.util.Set<String> flagsBefore = new java.util.TreeSet<>(flags.getFlags());
            boolean reopened = talk.openReward("a1q1");
            QuestRewardWindow.Result again = taken.take(0);
            boolean refused = !reopened && again == QuestRewardWindow.Result.ALREADY_TAKEN;
            FrameCapture.note(name() + ": AC4 second take on a1q1: open again by the hook = " + reopened + " (window shown = "
                    + (talk.getReward() != null) + "), take on the old window = " + again + " -> second take refused = "
                    + refused);
            FrameCapture.note(name() + ": AC4 inventory gems " + gemsBefore + " -> " + gemCount() + " (unchanged = "
                    + (gemCount() == gemsBefore) + "); flags unchanged = " + flagsBefore.equals(new java.util.TreeSet<>(
                    flags.getFlags())) + " " + flags.getFlags());
        }

        private void takeIntoFullBag() {
            QuestFlags flags = game.getQuestFlags();
            // Test hook: the flag taken away, the bag filled with gems, so a1q1 opens again.
            flags.clear(REWARD_TAKEN);
            java.util.List<Inventory.Placed> kept = new java.util.ArrayList<>(bag.getItems());
            int filler = 0;
            while (bag.add(new Item(ItemBase.HEAVY_STRIKE_GEM))) {
                filler++;
            }
            talk.openReward("a1q1");
            QuestRewardWindow window = talk.getReward();
            QuestRewardWindow.Result result = window.take(0);
            FrameCapture.note(name() + ": AC4 bag filled (" + filler + " Heavy Strike gems added, " + bag.getItems().size()
                    + " items): take Ground Slam from a1q1 -> " + result + "; inventory full: refused, offer still open = "
                    + (result == QuestRewardWindow.Result.INVENTORY_FULL && talk.getReward() == window) + "; flag "
                    + REWARD_TAKEN + " unset = " + !flags.has(REWARD_TAKEN));
            talk.close();
            for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                if (!kept.contains(placed)) {
                    bag.remove(placed.item());
                }
            }
            flags.set(REWARD_TAKEN);
            FrameCapture.note(name() + ": AC4 filler taken out (bag gems: " + gemsInBag() + "), " + REWARD_TAKEN
                    + " set back (the Molten Strike take)");
        }

        // AC5: a not built item of a1q5 refused; the offer stays open.
        private void takeNotBuilt() {
            QuestFlags flags = game.getQuestFlags();
            talk.openReward("a1q5");
            QuestRewardWindow window = talk.getReward();
            int gemsBefore = bag.getItems().size();
            QuestRewardWindow.Result result = window.take(0);
            FrameCapture.note(name() + ": AC5 take " + window.getCells().get(0).getName() + " from a1q5 -> " + result
                    + " (not built: refused = " + (result == QuestRewardWindow.Result.NOT_BUILT) + "); offer still open = "
                    + (talk.getReward() == window) + "; a1q5-QuestRewardTaken unset = " + !flags.has("a1q5-QuestRewardTaken")
                    + "; bag items " + gemsBefore + " -> " + bag.getItems().size());
            talk.close();
        }

        // AC6: the journal with the three flags.
        private void noteJournal() {
            QuestFlags flags = game.getQuestFlags();
            QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
            FrameCapture.note(name() + ": AC6 flags " + flags.getFlags() + ": journal a1q1 = " + journalLine()
                    + "; equals T:queststates r0 word for word = " + (state != null && QUEST_COMPLETE.equals(state.text()))
                    + "; quest complete = " + QuestLog.get().quest("a1q1").isComplete(flags));
        }
    }

    // AC7-AC9: Tarkleigh's list opened through the click path after Hillock's kill, "Hillock
    // Reward" clicked, Ground Slam hovered then clicked, the inventory open with it; then the
    // a1q5 window (debug hook) with a not built item hovered.
    private static class RewardWindowPanel extends RewardScript {
        // Updates (60 a second) a flag's tracker banner takes to go, with a margin.
        private static final int BANNER_WAIT = (int) Math.ceil(QuestTracker.BANNER_SECONDS * 60) + 60;
        // A ground point left of the window, away from Tarkleigh and the HUD.
        private static final java.awt.Point GROUND = new java.awt.Point(420, 760);
        private String placeBefore;
        private int gemsBefore;

        @Override
        protected String name() {
            return "reward_window_panel";
        }

        @Override
        protected void script() {
            then(1, () -> {
                QuestFlags flags = game.getQuestFlags();
                flags.clearAll();
                flags.set(TOWN);
                flags.set(KILLED_HILLOCK);
                standAt(tarkleigh, 100);
                FrameCapture.note(name() + ": flags " + flags.getFlags() + " (the town stands in the first zone: Lioneye's "
                        + "Watch's map is not built, M01); Tarkleigh's options " + game.visibleOptionTitles(TARKLEIGH));
            });
            then(BANNER_WAIT, () -> {
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                FrameCapture.note(name() + ": clicked Tarkleigh: list open = " + (talk.getList() != null) + ", rows "
                        + rowsOf(talk.getList()));
            });
            click(() -> centre(talk.getList().row("Hillock Reward").bounds()));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request("reward_window_open");
                FrameCapture.note(name() + ": AC7 reward_window_open: \"Hillock Reward\" clicked: list open = "
                        + (talk.getList() != null) + ", reward window open = " + (talk.getReward() != null)
                        + "; flag a1q1-QuestRewardSeen set by the row = " + game.getQuestFlags().has("a1q1-QuestRewardSeen"));
                noteWindow("AC7 reward_window_open", talk.getReward());
            });
            // AC9: a click outside the window while it is open.
            then(1, () -> {
                placeBefore = playerPlace();
                placeMouse(GROUND);
            });
            click(() -> GROUND);
            then(20, () -> {
            });
            then(1, () -> FrameCapture.note(name() + ": AC9 click on the ground outside the open window " + GROUND
                    + ": window still open = " + (talk.getReward() != null) + ", player " + placeBefore + " -> "
                    + playerPlace() + " (equal = " + placeBefore.equals(playerPlace()) + "), walk target "
                    + zone.getWalkTarget() + " (the click did nothing)"));
            then(1, () -> placeMouse(centre(talk.getReward().getCells().get(0).slotBounds())));
            then(2, () -> {
                QuestRewardWindow.Cell cell = talk.getReward().getCells().get(0);
                FrameCapture.request("reward_window_tooltip");
                FrameCapture.note(name() + ": AC7 reward_window_tooltip: mouse on \"" + cell.getName() + "\" "
                        + centre(cell.slotBounds()) + "; tooltip lines " + ItemTooltip.textOf(cell.getOffered().makeItem(),
                        player));
            });
            // AC9: the click on Ground Slam takes it and never moves the player.
            then(1, () -> {
                placeBefore = playerPlace();
                gemsBefore = gemCount();
            });
            click(() -> centre(talk.getReward().getCells().get(0).slotBounds()));
            then(10, () -> {
            });
            then(1, () -> {
                FrameCapture.note(name() + ": AC9 click on the Ground Slam cell: player " + placeBefore + " -> " + playerPlace()
                        + " (equal = " + placeBefore.equals(playerPlace()) + "), walk target " + zone.getWalkTarget());
                FrameCapture.note(name() + ": AC7 taken: reward window open = " + (talk.getReward() != null) + ", talk open = "
                        + talk.isOpen() + "; gems " + gemsBefore + " -> " + gemCount() + "; bag gems: " + gemsInBag()
                        + "; flag " + REWARD_TAKEN + " set = " + game.getQuestFlags().has(REWARD_TAKEN));
            });
            // AC9: after it closed, a click on the ground is not swallowed: it walks.
            click(() -> GROUND);
            then(1, () -> {
                FrameCapture.note(name() + ": AC9 click on the ground after the window closed: walk target "
                        + zone.getWalkTarget() + " (not swallowed = " + (zone.getWalkTarget() != null) + ")");
                standAt(tarkleigh, 100);
                placeMouse(MOUSE_AWAY);
            });
            // The take completes the quest: the tracker's "Quest Complete" banner shows at the top
            // (QuestTracker.BANNER_SECONDS); it is let fade before the next shots.
            then(BANNER_WAIT, () -> {
            });
            // AC7: the inventory open (the I key's toggle), then Tarkleigh's list again.
            then(4, () -> {
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request("reward_window_taken");
                FrameCapture.note(name() + ": AC7 reward_window_taken: inventory open = " + panel.isOpen() + ", bag gems: "
                        + gemsInBag() + "; Tarkleigh's list open = " + (talk.getList() != null) + " with rows "
                        + (talk.getList() == null ? "-" : rowsOf(talk.getList())) + " (Hillock Reward gone = "
                        + !game.visibleOptionTitles(TARKLEIGH).contains("Hillock Reward") + "); player " + playerPlace()
                        + ", " + distance(tarkleigh) + " px from Tarkleigh; journal a1q1 = " + journalLine());
            });
            // AC8: the a1q5 window by the debug hook, a not built item hovered.
            then(1, () -> {
                talk.close();
                panel.close();
                boolean opened = talk.openReward("a1q5");
                FrameCapture.note(name() + ": AC8 a1q5 opened by the debug hook = " + opened);
                noteWindow("AC8 reward_window_notbuilt", talk.getReward());
                placeMouse(centre(talk.getReward().getCells().get(0).slotBounds()));
            });
            then(2, () -> {
                QuestRewardWindow.Cell cell = talk.getReward().getCells().get(0);
                FrameCapture.request("reward_window_notbuilt");
                FrameCapture.note(name() + ": AC8 reward_window_notbuilt: mouse on \"" + cell.getName() + "\": greyed = "
                        + !cell.isAvailable() + ", tooltip \"" + cell.getName() + "\" / \"" + cell.getOffered().reason() + "\"");
            });
            // Escape closes it (the game's quit key goes to the windows first).
            then(1, () -> FrameCapture.note(name() + ": Escape taken by the window = " + zone.takeEscape()
                    + ", reward window open after = " + (talk.getReward() != null)));
        }
    }

    // AC6, AC7: the seven cases of the walk-and-talk path, the Dying Exile's list, no attack
    // on NPC clicks, and the inventory closing the window.
    private static class NpcWalkTalk extends NpcScript {
        private String before;
        private int swingsBefore;
        private int swingsAtStart;
        // Update at which the window opened during case 1 (-1: not yet), and what was seen then.
        private int openedAt = -1;
        private String atOpening;
        private boolean watchOpening;
        private int pressAt;
        // Where the player was when the window closed during case 4.
        private boolean watchClosing;
        private String atClosing = "never";

        @Override
        protected String name() {
            return "npc_walk_talk";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watchOpening && openedAt < 0 && talk.isOpen()) {
                openedAt = updates;
                atOpening = "player " + playerPlace() + ", distance " + distance(tarkleigh) + " px (<= 150 = "
                        + (zone.distanceTo(tarkleigh) <= 150) + "), walk stopped = " + (zone.getWalkTarget() == null);
            }
            if (watchClosing && atClosing.equals("never") && !talk.isOpen()) {
                atClosing = "at player " + playerPlace() + ", " + distance(tarkleigh) + " px from Tarkleigh (> 400 = "
                        + (zone.distanceTo(tarkleigh) > 400) + ")";
            }
        }

        @Override
        protected void script() {
            then(1, () -> swingsAtStart = zone.getSwingCount());

            // (1) From 600 px: closed right after the click, open once within 150 px.
            then(1, () -> standAt(tarkleigh, 600));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(1, () -> {
                watchOpening = true;
                FrameCapture.note("npc_walk_talk: case 1: click on Tarkleigh from " + before + " (" + distance(tarkleigh)
                        + " px): right after the click talk window open = " + talk.isOpen() + ", walking to him = "
                        + (zone.getTalkTarget() == tarkleigh));
            });
            then(200, () -> {
            });
            then(1, () -> {
                watchOpening = false;
                FrameCapture.note("npc_walk_talk: case 1: talk window open = " + talk.isOpen() + " at update " + openedAt
                        + ": " + atOpening + "; player " + before + " -> " + playerPlace() + ", attacks started = "
                        + (zone.getSwingCount() - swingsBefore));
            });

            // (3) A click inside the open window (the name band, no row): consumed, no walk.
            then(1, () -> {
                remember();
                NpcTalkPanel.OptionList list = talk.getList();
                placeMouse(new java.awt.Point(list.getLeft() + 20, list.getTop() + 20));
                game.getMouse().setLeftPressed(true);
            });
            // (A step's wait comes after it: the next step runs that many updates later.)
            then(20, () -> {
                FrameCapture.note("npc_walk_talk: case 3: press inside the window at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): over the window = " + zone.isOverWindow(game.getMouse().getX(),
                        game.getMouse().getY()) + ", consumed = " + zone.isClickTaken());
                game.getMouse().setLeftPressed(false);
            });
            then(1, () -> FrameCapture.note("npc_walk_talk: case 3: 20 updates later: player " + before + " -> "
                    + playerPlace() + ", player moved = " + !before.equals(playerPlace()) + ", talk window still open = "
                    + talk.isOpen()));

            // (4) The player walks 450 px away: the window closes on the way.
            then(150, () -> {
                remember();
                double[] away = awayFrom(tarkleigh, 450);
                zone.walkTo(away[0], away[1]);
                watchClosing = true;
                FrameCapture.note("npc_walk_talk: case 4: walking to (" + Math.round(away[0]) + ", " + Math.round(away[1])
                        + "), 450 px from Tarkleigh; talk window open = " + talk.isOpen());
            });
            then(1, () -> {
                watchClosing = false;
                FrameCapture.note("npc_walk_talk: case 4: closed " + atClosing + "; at the end of the walk: player " + before
                        + " -> " + playerPlace() + ", distance " + distance(tarkleigh) + " px, walk target "
                        + (zone.getWalkTarget() == null ? "none (arrived)" : "still set") + ": talk window open = "
                        + talk.isOpen());
            });

            // (2) From 80 px: open in the update that reads the click.
            then(1, () -> standAt(tarkleigh, 80));
            then(4, this::remember);
            then(1, () -> {
                placeMouse(onNpc(tarkleigh));
                game.getMouse().setLeftPressed(true);
                pressAt = updates;
            });
            then(1, () -> FrameCapture.note("npc_walk_talk: case 2: click on Tarkleigh from " + before + " ("
                    + distance(tarkleigh) + " px): talk window open = " + talk.isOpen() + " after " + (updates - pressAt)
                    + " update (the one that read the press); player " + before + " -> " + playerPlace()
                    + ", attacks started = " + (zone.getSwingCount() - swingsBefore)));
            then(2, () -> game.getMouse().setLeftPressed(false));

            // (7) "Goodbye" closes it.
            then(1, this::remember);
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 7: click on the Goodbye row: talk window open = "
                    + talk.isOpen() + "; player " + before + " -> " + playerPlace() + ", player moved = "
                    + !before.equals(playerPlace())));

            // (6) Escape closes the speech and the list in one press.
            click(() -> onNpc(tarkleigh));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(1, () -> {
                remember();
                FrameCapture.note("npc_walk_talk: case 6: before Escape: speech open = " + (talk.getSpeech() != null)
                        + ", list open = " + (talk.getList() != null) + ", player " + before);
                pressKey(game, KeyEvent.VK_ESCAPE, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 6: one Escape press: speech open = "
                    + (talk.getSpeech() != null) + ", list open = " + (talk.getList() != null) + ", talk window open = "
                    + talk.isOpen() + " (the game still runs); player " + before + " -> " + playerPlace()
                    + ", player moved = " + !before.equals(playerPlace())));

            // (7, again) the speech's own Goodbye button.
            click(() -> onNpc(tarkleigh));
            // "Lioneye's Watch" (T:npctalk r29) shows for any flags; since D03 "Brutus" needs Visited-1_7.
            click(() -> centre(talk.getList().row("Lioneye's Watch").bounds()));
            then(1, this::remember);
            click(() -> centre(talk.getSpeech().getGoodbyeButton().bounds()));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 7: Goodbye button of the speech: talk window open = "
                    + talk.isOpen() + "; player " + before + " -> " + playerPlace() + ", player moved = "
                    + !before.equals(playerPlace())));

            // (5) A click on empty ground while walking to the NPC cancels the talk.
            then(1, () -> standAt(tarkleigh, 600));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(10, () -> {
            });
            click(() -> {
                double[] ground = awayFrom(tarkleigh, zone.distanceTo(tarkleigh) + 150);
                return new java.awt.Point(zone.getCamera().toScreenX(ground[0]), zone.getCamera().toScreenY(ground[1]));
            });
            then(150, () -> FrameCapture.note("npc_walk_talk: case 5: clicked empty ground at (" + game.getMouse().getX()
                    + ", " + game.getMouse().getY() + ") while walking to Tarkleigh: walking to him = "
                    + (zone.getTalkTarget() == tarkleigh)));
            then(1, () -> FrameCapture.note("npc_walk_talk: case 5: at arrival (walk target "
                    + (zone.getWalkTarget() == null ? "none, arrived" : "still set") + "): player " + before + " -> "
                    + playerPlace() + ", distance " + distance(tarkleigh) + " px, open = " + talk.isOpen()));

            // The Dying Exile has no list (spec 022): his speech opens at once. This scenario
            // starts with the testing kit's club in hand, so it is his weapon speech.
            then(1, () -> standAt(exile, 80));
            then(4, this::remember);
            click(() -> onNpc(exile));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("npc_walk_talk_exile_speech");
                FrameCapture.note("npc_walk_talk: Dying Exile clicked from " + distance(exile) + " px: talk window open = "
                        + talk.isOpen() + ", option list shown = " + (talk.getList() != null) + ", speech text equals "
                        + "T:npctextaudio r154 WoundedExileBeachWeapon = " + (speech != null
                        && speech.getText().equals(NpcTalk.get().text("WoundedExileBeachWeapon")))
                        + ", attacks started = " + (zone.getSwingCount() - swingsBefore));
            });

            // AC7: the inventory opened while the window is open closes it (with Tarkleigh:
            // the exile's scene goes on once his speech is closed).
            then(1, () -> {
                talk.close();
                FrameCapture.note("npc_walk_talk: AC7 attacks started over every NPC click = "
                        + (zone.getSwingCount() - swingsAtStart));
            });
            then(1, () -> standAt(tarkleigh, 80));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(1, () -> {
                FrameCapture.note("npc_walk_talk: AC7 before I: talk window open = " + talk.isOpen() + ", inventory open = "
                        + zone.isInventoryOpen());
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> {
                FrameCapture.request("npc_walk_talk_inventory");
                FrameCapture.note("npc_walk_talk: AC7 after I: talk window open = " + talk.isOpen() + ", inventory open = "
                        + zone.isInventoryOpen());
            });
        }

        private void remember() {
            before = playerPlace();
            swingsBefore = zone.getSwingCount();
        }

        // A point on open ground that far from the NPC, on the player's side (straight on
        // from the NPC through the player), or the nearest such point found around it.
        private double[] awayFrom(Npc npc, double distance) {
            double base = Math.atan2(player.getFeetY() - npc.getFeetY(), player.getFeetX() - npc.getFeetX());
            for (int step = 0; step < 12; step++) {
                double angle = base + Math.toRadians(step % 2 == 0 ? step * 10 : -step * 10);
                double x = npc.getFeetX() + Math.cos(angle) * distance;
                double y = npc.getFeetY() + Math.sin(angle) * distance;
                if (clearLine(x, y, player.getFeetX(), player.getFeetY())) {
                    return new double[]{x, y};
                }
            }
            return new double[]{npc.getFeetX() + Math.cos(base) * distance, npc.getFeetY() + Math.sin(base) * distance};
        }
    }

    // The Dying Exile's scene (spec 022): a new game with the real kit (C03), the monsters
    // cleared, the exile clicked through the zone's real click path. The moments of the
    // scene (his speech opening, the corpse rising, his death) are caught as they happen.
    private abstract static class ExileScript extends NpcScript {
        // Where the mouse rests for the shots: open sand, away from the windows, the HUD
        // and the exile's label.
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1500, 700);
        // The player walks up from the north, so the exile and his label end up below the
        // talk window (a label the window covers isn't drawn).
        protected static final double[] FROM_ABOVE = {270, 250, 290, 230, 310, 210, 330};
        protected DyingExileScene scene;
        // Update at which the speech first opened, the corpse appeared, the exile died (-1: not yet).
        protected int speechAt = -1;
        protected int corpseAt = -1;
        protected int diedAt = -1;
        protected boolean listEverShown;
        private java.util.List<Double> frames;
        private String framesLabel;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected void script() {
            scene = zone.getExileScene();
            exileScript();
        }

        protected abstract void exileScript();

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            listEverShown |= talk.getList() != null;
            if (speechAt < 0 && talk.getSpeech() != null) {
                speechAt = updates;
                onSpeech();
            }
            if (corpseAt < 0 && scene.getCorpse() != null && zone.getInstance().getMonsters().contains(scene.getCorpse())) {
                corpseAt = updates;
            }
            if (diedAt < 0 && scene.isExileDead()) {
                diedAt = updates;
            }
            if (frames != null) {
                frames.add(game.getLastFrameMillis());
                if (frames.size() == SAMPLE) {
                    FrameCapture.note(frameTimeSummary(name() + ": AC8 " + framesLabel, frames));
                    FrameCapture.note(frameLimits(name() + ": AC8 " + framesLabel, frames));
                    frames = null;
                }
            }
        }

        protected void onSpeech() {
        }

        // SAMPLE frame times from the next update on, noted when done.
        protected void startMeasuring(String label) {
            frames = new java.util.ArrayList<>();
            framesLabel = label;
        }

        protected boolean isMeasuring() {
            return frames != null;
        }

        // The C03 club lying by the spawn, picked up and put in the weapon slot (test set-up:
        // the player can do the same with a click on its label and the inventory).
        protected void equipGroundClub() {
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                if (item.item().getBase() == ItemBase.DRIFTWOOD_CLUB) {
                    zone.getInstance().removeGroundItemNow(item);
                    player.getEquipment().equip(EquipmentSlot.MAIN_HAND, item.item());
                    player.refreshSkills();
                    return;
                }
            }
            throw new IllegalStateException("No Driftwood Club on the ground");
        }

        protected String weaponNote() {
            Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            return "weapon equipped = " + DyingExileScene.hasWeapon(player) + " (" + (hand == null ? "empty weapon slot"
                    : hand.getName()) + ")";
        }

        // The speech's text as its list shows it (lines joined, a blank line read back as the
        // table's paragraph break), against the table's text.
        protected static boolean showsText(NpcTalkPanel.Speech speech, String table) {
            StringBuilder shown = new StringBuilder();
            for (String line : speech.getLines().getLines()) {
                shown.append(shown.length() == 0 ? "" : line.isEmpty() ? "\n" : " ").append(line);
            }
            String fromList = shown.toString().replace(" \n ", NpcTalk.PARAGRAPH_BREAK).replace("\n ", NpcTalk.PARAGRAPH_BREAK);
            return fromList.equals(table) && speech.getText().equals(table);
        }

        protected void noteSpeech(String key, String source) {
            NpcTalkPanel.Speech speech = talk.getSpeech();
            String table = NpcTalk.get().text(key);
            FrameCapture.note(name() + ": speech open = " + (speech != null) + ", title \"" + (speech == null ? ""
                    : speech.getTitle()) + "\", option list shown = " + listEverShown + ", text key " + key + " (" + source
                    + ")");
            if (speech == null) {
                return;
            }
            FrameCapture.note(name() + ": speech text equals table = " + showsText(speech, table) + "; rows under it: "
                    + (speech.getContinueButton() == null ? "" : "\"Continue\" ") + "\"" + speech.getGoodbyeButton().getLabel()
                    + "\"; panel " + speech.getLeft() + ", " + speech.getTop() + " size " + speech.getWidth() + " x "
                    + speech.getHeight() + " (bottom y = " + (speech.getTop() + speech.getHeight()) + "); scrollbar shown = "
                    + speech.getLines().isBarShown() + " (" + speech.getLines().getLineCount() + " lines, "
                    + speech.getLines().getVisibleLines() + " shown)");
            FrameCapture.note(name() + ": text shown (resources/npc_talk.txt, copied from the game's row; a line break "
                    + "written \\n): \"" + table.replace("\n", "\\n") + "\"");
            java.awt.Rectangle label = exile.labelBounds();
            int labelTop = zone.getCamera().toScreenY(label.y);
            FrameCapture.note(name() + ": exile's name label on the screen from y = " + labelTop + " to "
                    + (labelTop + label.height) + ", below the window's bottom (" + (speech.getTop() + speech.getHeight())
                    + ") so it is drawn = " + (labelTop >= speech.getTop() + speech.getHeight() && !exile.isDead()));
            UiList lines = speech.getLines();
            for (int i = 1; i <= lines.getLineCount(); i++) {
                FrameCapture.note(name() + ":   line " + i + ": \"" + lines.getLine(i) + "\"");
            }
        }

        protected double distance(double x1, double y1, double x2, double y2) {
            return Math.hypot(x2 - x1, y2 - y1);
        }

        protected String exileState() {
            return "exile alive = " + !exile.isDead() + ", exile clickable = " + exile.isClickable() + ", label drawn = "
                    + !exile.isDead() + ", flag " + DyingExileScene.TALKED_FLAG + " = " + scene.hasFlag(DyingExileScene.TALKED_FLAG)
                    + ", flag " + DyingExileScene.DIED_FLAG + " = " + scene.hasFlag(DyingExileScene.DIED_FLAG)
                    + ", state sequence = " + scene.getHistory();
        }

        // The weapon speech, the corpse and the exile's death: the club equipped, the player
        // that far from the exile, a click on him. True once his speech has been shown.
        protected void startWeaponScene(double distance) {
            then(1, () -> {
                equipGroundClub();
                standAt(exile, distance, FROM_ABOVE);
            });
            then(4, () -> FrameCapture.note(name() + ": " + weaponNote() + "; player at " + playerPlace() + ", "
                    + distance(exile) + " px from the exile"));
            click(() -> onNpc(exile));
            then(1, () -> placeMouse(MOUSE_AWAY));
        }
    }

    // AC1, AC2: no weapon; the exile clicked from 300 px (the player walks up), his no-weapon
    // speech at once (no list), the flag; Goodbye, then a second click: the same text.
    private static class ExileNoWeapon extends ExileScript {
        private String firstText;

        @Override
        protected String name() {
            return "exile_no_weapon";
        }

        @Override
        protected void exileScript() {
            then(1, () -> {
                ZoneMap map = zone.getInstance().getMap();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_no_weapon: AC2 exile at (%.0f, %.0f), spawn point (%.0f, %.0f): distance from the spawn = "
                                + "%.0f px (100..350: %b); lying = %b",
                        exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY(),
                        distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()),
                        distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()) >= 100
                                && distance(exile.getFeetX(), exile.getFeetY(), map.getSpawnX(), map.getSpawnY()) <= 350,
                        exile.isLying()));
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "exile_no_weapon: on the ground: %s, %.0f px from the exile", item.item().getName(),
                            distance(item.x(), item.y(), exile.getFeetX(), exile.getFeetY())));
                }
                standAt(exile, 300, FROM_ABOVE);
            });
            then(4, () -> FrameCapture.note("exile_no_weapon: " + weaponNote() + "; player at " + playerPlace() + ", "
                    + distance(exile) + " px from the exile; flag " + DyingExileScene.TALKED_FLAG + " before = "
                    + scene.hasFlag(DyingExileScene.TALKED_FLAG)));
            click(() -> onNpc(exile));
            then(1, () -> {
                FrameCapture.note("exile_no_weapon: clicked the exile at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): walking to him = " + (zone.getTalkTarget() == exile)
                        + ", talk window open = " + talk.isOpen());
                placeMouse(MOUSE_AWAY);
            });
            then(180, () -> {
            });
            then(1, () -> {
                FrameCapture.request("exile_no_weapon");
                FrameCapture.note("exile_no_weapon: AC1 after the walk: player " + playerPlace() + ", " + distance(exile)
                        + " px from the exile; " + weaponNote() + "; option list shown = " + listEverShown);
                noteSpeech(DyingExileScene.NO_WEAPON_TEXT, "T:npctextaudio r156, T:npctalk r174");
                FrameCapture.note("exile_no_weapon: exile's label drawn = " + !exile.isDead() + " (\"" + exile.getName()
                        + "\" at " + exile.labelBounds() + "); AC2 flag " + DyingExileScene.TALKED_FLAG + " = "
                        + scene.hasFlag(DyingExileScene.TALKED_FLAG) + "; scene state " + scene.getState()
                        + ", sequence " + scene.getHistory());
                firstText = talk.getSpeech() == null ? null : talk.getSpeech().getText();
            });
            click(() -> centre(talk.getSpeech().getGoodbyeButton().bounds()));
            then(2, () -> FrameCapture.note("exile_no_weapon: Goodbye clicked: talk window open = " + talk.isOpen()));
            click(() -> onNpc(exile));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                placeMouse(MOUSE_AWAY);
                FrameCapture.note("exile_no_weapon: AC2 clicked again: speech open = " + (speech != null)
                        + ", option list shown = " + listEverShown + ", second talk text equals first = "
                        + (speech != null && speech.getText().equals(firstText)) + ", corpse risen = "
                        + (scene.getCorpse() != null));
                pressKey(game, KeyEvent.VK_ESCAPE, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(2, () -> FrameCapture.note("exile_no_weapon: Escape: talk window open = " + talk.isOpen()
                    + "; flag " + DyingExileScene.TALKED_FLAG + " = " + scene.hasFlag(DyingExileScene.TALKED_FLAG)
                    + ", exile alive = " + !exile.isDead() + ", state " + scene.getState()));
        }
    }

    // AC3-AC5, AC8: the club equipped, the weapon speech; the corpse rising 2 s later, its
    // numbers; the exile dead and the corpse after the player.
    private static class ExileWeaponCorpse extends ExileScript {
        private double playerLifeAtDeath;
        private double corpseToPlayerAtDeath;

        @Override
        protected String name() {
            return "exile_weapon_corpse";
        }

        @Override
        protected void onSpeech() {
            startMeasuring("300 updates from the weapon speech opening (speech open, corpse rising, killing the exile, "
                    + "then fighting the player)");
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (speechAt >= 0 && updates == speechAt + 10) {
                FrameCapture.request("exile_weapon_corpse_1");
                FrameCapture.note("exile_weapon_corpse: AC3 " + weaponNote() + "; shot 10 updates after the speech opened");
                noteSpeech(DyingExileScene.WEAPON_TEXT, "T:npctextaudio r154, T:npctalk r175");
                String text = talk.getSpeech() == null ? "" : talk.getSpeech().getText();
                FrameCapture.note("exile_weapon_corpse: AC3 ends on \"...if there's-\" = " + text.endsWith("if there's-")
                        + ", Continue offered = " + (talk.getSpeech() != null && talk.getSpeech().getContinueButton() != null));
            }
            if (corpseAt >= 0 && updates == corpseAt) {
                FrameCapture.note("exile_weapon_corpse: corpse appeared " + (corpseAt - speechAt)
                        + " updates after the speech opened (" + DyingExileScene.RISE_AFTER_UPDATES / 60.0
                        + " s); speech still open = " + (talk.getSpeech() != null));
            }
            if (corpseAt >= 0 && updates == corpseAt + 30) {
                noteCorpse();
            }
            if (diedAt >= 0 && updates == diedAt) {
                HungryCorpse corpse = scene.getCorpse();
                playerLifeAtDeath = player.getLife();
                corpseToPlayerAtDeath = distance(corpse.getFeetX(), corpse.getFeetY(), player.getFeetX(), player.getFeetY());
                FrameCapture.note("exile_weapon_corpse: exile died " + (diedAt - corpseAt) + " updates after the corpse "
                        + "appeared (rise " + HungryCorpse.RISE_UPDATES + " + attack " + HungryCorpse.KILL_UPDATES
                        + " updates); talk window open = " + talk.isOpen());
            }
            if (diedAt >= 0 && updates == diedAt + 25) {
                HungryCorpse corpse = scene.getCorpse();
                FrameCapture.request("exile_weapon_corpse_3");
                double toPlayer = distance(corpse.getFeetX(), corpse.getFeetY(), player.getFeetX(), player.getFeetY());
                FrameCapture.note("exile_weapon_corpse: AC5 " + exileState());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_weapon_corpse: AC5 corpse %s, facing %s, state %s, distance to the player %.0f px (%.0f px when "
                                + "the exile died: moving to the player = %b); corpse life %.0f / %.0f (life was 16 = %b); "
                                + "player life %.0f / %d (still full = %b)",
                        corpse.getName(), corpse.getFacing(), corpse.getState(), toPlayer, corpseToPlayerAtDeath,
                        toPlayer < corpseToPlayerAtDeath, corpse.getLife(), corpse.getMaximumLife(),
                        corpse.getMaximumLife() == 16, player.getLife(), player.getMaximumLife(),
                        player.getLife() >= player.getMaximumLife() && playerLifeAtDeath >= player.getMaximumLife()));
            }
        }

        private void noteCorpse() {
            HungryCorpse corpse = scene.getCorpse();
            MonsterStats stats = MonsterStats.of(corpse.getTypeName(), corpse.getLevel(), Rarity.NORMAL);
            FrameCapture.request("exile_weapon_corpse_2");
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 %d updates (%.2f s) after the corpse appeared: %s (MonsterVarieties %s), level %d, "
                            + "drawn with the Drowned's sheets (%s), rise opacity %.2f (idle sheet fading in over %.1f s), state %s",
                    updates - corpseAt, (updates - corpseAt) / 60.0, corpse.getName(), stats.kind().variety(), corpse.getLevel(),
                    String.join(", ", Creature.ZOMBIE_SHEETS), corpse.riseOpacity(), HungryCorpse.RISE_UPDATES / 60.0,
                    corpse.getState()));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 life = %.0f (22 x 72%% = %.2f), hit range %.2f-%.2f (mean %.2f = 4.99 x 90%%, "
                            + "+/- %.0f%%; rolled hits kept to a tenth: %.1f-%.1f), attack time %.0f ms (%d updates), reach %.0f, "
                            + "speed %.0f, experience %.0f (level 1, 20 x 90%%), armour %.0f, evasion %.0f, accuracy %.0f",
                    corpse.getMaximumLife(), stats.baseLife(), stats.minHit(), stats.maxHit(), stats.baseHit(),
                    stats.kind().damageSpread(), MonsterStats.roundHit(stats.minHit()), MonsterStats.roundHit(stats.maxHit()),
                    stats.attackTimeMillis(), corpse.getAttackTime(), stats.kind().attackDistance(), stats.kind().movementSpeed(),
                    corpse.getExperience(), corpse.getArmour(), corpse.getEvasion(), corpse.getAccuracy()));
            NpcTalkPanel.Speech speech = talk.getSpeech();
            if (speech != null) {
                int labelTop = zone.getCamera().toScreenY(exile.labelBounds().y);
                FrameCapture.note("exile_weapon_corpse: AC4 speech still open (bottom y = " + (speech.getTop() + speech.getHeight())
                        + "), exile's label from y = " + labelTop + ": drawn = "
                        + (labelTop >= speech.getTop() + speech.getHeight() && !exile.isDead()));
            }
            double toExile = distance(corpse.getFeetX(), corpse.getFeetY(), exile.getFeetX(), exile.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_weapon_corpse: AC4 corpse at (%.0f, %.0f), distance to the exile = %.0f px (40..90: %b); exile alive = %b",
                    corpse.getFeetX(), corpse.getFeetY(), toExile, toExile >= 40 && toExile <= 90, !exile.isDead()));
        }

        @Override
        protected void exileScript() {
            startWeaponScene(300);
            then(600, () -> {
            });
            then(1, () -> FrameCapture.note("exile_weapon_corpse: end: " + exileState() + "; measuring done = "
                    + !isMeasuring()));
        }
    }

    // AC6-AC8: the scene played through, the corpse killed by holding the left button on it
    // (the real attack path), the gem on the ground; a second Drowned killed; then the Strand
    // left and entered again within 10 minutes (the cache's clock moved by hand).
    private static class ExileGemDrop extends ExileScript {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private boolean attacking;
        private int hits;
        private double lastLife;
        private long experienceBefore;
        private double deathX;
        private double deathY;
        private int killedAt = -1;
        private int roundTrip;
        private int wait;
        private AreaInstance first;

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        protected String name() {
            return "exile_gem_drop";
        }

        @Override
        protected void onSpeech() {
            startMeasuring("300 updates from the weapon speech opening (speech, corpse, the player's fight with it)");
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (roundTrip == 0) {
                super.update(game, updatesInZone);
                return;
            }
            ZoneScene current = game.getCurrentZone();
            if (roundTrip == 1) {
                if (current == null && wait++ > 10) {
                    game.travelTo("1_1_1");
                    roundTrip = 2;
                }
                return;
            }
            if (current == null || updatesInZone < 5) {
                return;
            }
            if (updatesInZone == 5) {
                DyingExileScene again = current.getExileScene();
                Npc exileAgain = current.exileNpc();
                long corpses = current.getInstance().getMonsters().stream().filter(m -> m instanceof HungryCorpse).count();
                FrameCapture.note("exile_gem_drop: AC7 back after 2 min (fake clock): same instance = "
                        + (current.getInstance() == first) + ", exile alive = " + !exileAgain.isDead() + ", exile clickable = "
                        + exileAgain.isClickable() + ", gems dropped = " + again.getGemsDropped() + ", Hungry Corpses in the "
                        + "zone = " + corpses + " (dead: " + current.getInstance().getMonsters().stream()
                        .filter(m -> m instanceof HungryCorpse && m.isDead()).count() + "), Heavy Strike gems on the ground = "
                        + heavyStrikesOn(current.getInstance()) + ", state " + again.getState());
            }
            if (updatesInZone == 70) {
                DyingExileScene again = current.getExileScene();
                FrameCapture.request("exile_gem_drop_return");
                FrameCapture.note("exile_gem_drop: AC7 one second later: gems dropped = " + again.getGemsDropped()
                        + ", Hungry Corpses = " + current.getInstance().getMonsters().stream()
                        .filter(m -> m instanceof HungryCorpse).count() + ", state sequence = " + again.getHistory());
            }
            if (updatesInZone == 75) {
                game.stop();
            }
        }

        private static long heavyStrikesOn(AreaInstance instance) {
            return instance.getGroundItems().stream().filter(g -> g.item().getBase().getGem() == GemType.HEAVY_STRIKE).count();
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            HungryCorpse corpse = scene.getCorpse();
            if (diedAt >= 0 && updates == diedAt + 5 && !attacking && killedAt < 0) {
                // The left button held on the corpse: the click attacks it and the name lock
                // keeps swinging at it while the button is down.
                attacking = true;
                lastLife = corpse.getLife();
                experienceBefore = player.getExperience();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "exile_gem_drop: the exile died; the left button held on the corpse (life %.0f / %.0f), %.0f px "
                                + "from the player; player experience before = %d",
                        corpse.getLife(), corpse.getMaximumLife(), distance(corpse.getFeetX(), corpse.getFeetY(),
                                player.getFeetX(), player.getFeetY()), experienceBefore));
            }
            if (attacking) {
                if (corpse.getLife() < lastLife) {
                    hits++;
                    FrameCapture.note(String.format(java.util.Locale.ROOT, "exile_gem_drop: hit %d: corpse life %.1f -> %.1f",
                            hits, lastLife, corpse.getLife()));
                    lastLife = corpse.getLife();
                }
                if (corpse.isDead()) {
                    attacking = false;
                    killedAt = updates;
                    deathX = corpse.getFeetX();
                    deathY = corpse.getFeetY();
                    game.getMouse().setLeftPressed(false);
                    placeMouse(MOUSE_AWAY);
                } else {
                    placeMouse(new java.awt.Point(zone.getCamera().toScreenX(corpse.getFeetX()),
                            zone.getCamera().toScreenY(corpse.getFeetY() - 50)));
                    game.getMouse().setLeftPressed(true);
                }
            }
            if (killedAt >= 0 && updates == killedAt + 20) {
                noteGem();
            }
            if (killedAt >= 0 && updates == killedAt + 21) {
                // A second, ordinary Drowned by the player, killed through the zone's own hit path.
                Monster drowned = new Monster(player.getFeetX() + 120, player.getFeetY(), 7);
                zone.prepare(drowned);
                zone.getInstance().addMonsterNow(drowned);
                zone.strike(drowned, Damage.physical(1000));
                FrameCapture.note("exile_gem_drop: AC6 a second ordinary " + drowned.getName() + " killed: dead = "
                        + drowned.isDead());
            }
            if (killedAt >= 0 && updates == killedAt + 24) {
                java.util.List<String> lying = new java.util.ArrayList<>();
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    lying.add(item.item().getName() + (item == scene.getGem() ? " (the scene's gem)" : ""));
                }
                FrameCapture.note("exile_gem_drop: AC6 after the second Drowned: gems dropped = " + scene.getGemsDropped()
                        + "; ground items = " + lying + " (the Drowned's own random drop, if any, is an ordinary loot roll)");
            }
            // Once the frame times are noted.
            if (killedAt >= 0 && updates >= killedAt + 30 && !isMeasuring() && roundTrip == 0) {
                leaveForRoundTrip();
            }
        }

        private void noteGem() {
            GroundItem gem = scene.getGem();
            FrameCapture.request("exile_gem_drop");
            FrameCapture.note("exile_gem_drop: AC6 corpse killed with " + hits + " hits (3 or fewer = " + (hits <= 3)
                    + ") by the left button held on it; experience gained = " + (player.getExperience() - experienceBefore)
                    + "; player life " + Math.round(player.getLife()) + " / " + player.getMaximumLife());
            if (gem == null) {
                FrameCapture.note("exile_gem_drop: AC6 no gem dropped  <-- WRONG");
                return;
            }
            GemType type = gem.item().getBase().getGem();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "exile_gem_drop: AC6 gems dropped = %d: \"%s\" at (%.0f, %.0f), %.0f px from where the corpse died "
                            + "(%.0f, %.0f) (within 60 = %b); %s, mana cost %d; ground label text \"%s\"; state %s, sequence %s",
                    scene.getGemsDropped(), gem.item().getName(), gem.x(), gem.y(), distance(gem.x(), gem.y(), deathX, deathY),
                    deathX, deathY, distance(gem.x(), gem.y(), deathX, deathY) <= 60, type.describe().get(0),
                    type.getManaCost(), gem.item().getName(), scene.getState(), scene.getHistory()));
        }

        private void leaveForRoundTrip() {
            first = zone.getInstance();
            FrameCapture.note("exile_gem_drop: AC7 leaving the Strand (kept by the cache), the clock moved 2 minutes");
            game.leaveToBlankScreen();
            now[0] += 2 * MINUTE;
            roundTrip = 1;
        }

        @Override
        protected void exileScript() {
            startWeaponScene(120);
            // The scene and the round trip run from everyUpdate; this only stops a run that hangs.
            then(3000, () -> {
            });
            then(1, () -> FrameCapture.note("exile_gem_drop: timed out  <-- WRONG"));
        }
    }

    // Spec 023: barrels and chests. The beach barrel and the Large Chest of the instance, the
    // player placed near them, clicks through the zone's real click path.
    private abstract static class ContainerScript extends NpcScript {
        // Open sand, away from the HUD and the windows.
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1500, 700);
        protected static final double[] SIDEWAYS = {180, 0, 200, 160, 340, 20, 220, 140, 320, 40, 270, 90};
        protected int exceptions;

        protected Container find(String id) {
            for (Container container : zone.getInstance().getContainers()) {
                if (container.getId().equals(id)) {
                    return container;
                }
            }
            throw new IllegalStateException("No " + id + " in the zone");
        }

        // The player stopped on open ground that far from the container's middle (its foot).
        protected void standNear(Container container, double distance) {
            for (double degrees : SIDEWAYS) {
                double angle = Math.toRadians(degrees);
                double x = container.getFootX() + Math.cos(angle) * distance;
                double y = container.getFootY() + Math.sin(angle) * distance;
                if (zone.isOpenGround(x, y)) {
                    placePlayer(x, y);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from " + container.getName());
        }

        // The middle of its picture on the screen.
        protected java.awt.Point onContainer(Container container) {
            return new java.awt.Point(zone.getCamera().toScreenX(container.getX() + container.getWidth() / 2.0),
                    zone.getCamera().toScreenY(container.getY() + container.getHeight() / 2.0));
        }

        protected String distances(Container container) {
            return String.format(java.util.Locale.ROOT, "%.1f px from its middle, %.1f px from its edge",
                    Math.hypot(container.getFootX() - player.getFeetX(), container.getFootY() - player.getFeetY()),
                    container.edgeDistance(player.getFeetX(), player.getFeetY()));
        }

        protected boolean blocksMiddle(Container container) {
            return !zone.isOpenGround(container.getFootX(), container.getFootY());
        }
    }

    // AC1, AC2, AC8: the beach barrel hit through the click path, 200 more built and broken,
    // then the frame times with 20 barrels and the Large Chest on the screen.
    private static class BarrelBreak extends ContainerScript {
        private static final int BUILT = 200;
        private Container barrel;
        private boolean blockedBefore;
        private final java.util.List<Container> built = new java.util.ArrayList<>();
        private double testX;
        private double testY;

        @Override
        protected String name() {
            return "barrel_break";
        }

        @Override
        protected void script() {
            barrel = find(Container.BARREL_ID);
            then(1, () -> {
                FrameCapture.note("barrel_break: barrels in the instance = " + zone.getInstance().getContainers().stream()
                        .filter(c -> c.getKind() == Container.Kind.BARREL).count() + " (map sprites named barrel_*); "
                        + "this one " + barrel.getName() + " (" + barrel.getId() + ", T:chests r8) at ("
                        + barrel.getGroundX() + ", " + barrel.getGroundY() + "), state " + barrel.getState());
                standNear(barrel, 100);
                placeMouse(MOUSE_AWAY);
            });
            then(6, () -> {
                blockedBefore = blocksMiddle(barrel);
                FrameCapture.request("barrel_break_1");
                FrameCapture.note("barrel_break: AC1 shot 1: player at " + playerPlace() + ", " + distances(barrel)
                        + "; state " + barrel.getState() + "; blocks movement before = " + blockedBefore
                        + "; player reach " + f1(player.getReach()) + " px");
            });
            click(() -> onContainer(barrel));
            then(1, () -> {
                FrameCapture.note("barrel_break: clicked the barrel at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): swings so far " + zone.getSwingCount());
                placeMouse(MOUSE_AWAY);
            });
            then(70, () -> {
            });
            then(1, () -> {
                FrameCapture.request("barrel_break_2");
                FrameCapture.note("barrel_break: AC1 shot 2: player at " + playerPlace() + "; state " + barrel.getState()
                        + "; barrel hits to break = " + barrel.getHitsTaken() + "; swings = " + zone.getSwingCount());
                FrameCapture.note("barrel_break: AC1 blocks movement before = " + blockedBefore + ", blocks movement after = "
                        + blocksMiddle(barrel) + "; items dropped = " + barrel.getItemsDropped() + " ("
                        + Math.round(Container.BARREL_DROP_CHANCE * 100) + "% roll, spec 023 / W:Barrel, unverified)");
                ZoneMap map = zone.getInstance().getMap();
                testX = map.getSpawnX();
                testY = map.getSpawnY() - 600;
            });
            for (int round = 0; round < BUILT / 10; round++) {
                then(1, () -> buildAndBreak(10));
            }
            then(5, () -> {
            });
            then(1, this::noteDrops);
            then(1, this::surroundChest);
            then(30, () -> FrameCapture.request("barrel_break_frames"));
            measureFrames("300 updates with 20 barrels and the Large Chest on the screen");
            then(1, () -> FrameCapture.note("barrel_break: exceptions = " + exceptions));
        }

        // Barrels like the beach one, built far from the player, each broken at once by a hit
        // through the zone's damage path (in the update loop: a scenario step runs every update).
        private void buildAndBreak(int count) {
            ZoneObjects.BarrelSpot spot = ZoneObjects.load(zone.getInstance().getMap()).getBarrelSpots().get(0);
            for (int i = 0; i < count; i++) {
                try {
                    Container test = spot.at((int) testX, (int) testY).build();
                    zone.getInstance().addContainerNow(test);
                    built.add(test);
                    zone.strike(test, Damage.physical(10));
                } catch (RuntimeException e) {
                    exceptions++;
                    FrameCapture.note("barrel_break: exception " + e);
                }
            }
        }

        private void noteDrops() {
            int dropped = 0;
            int broken = 0;
            int hits = 0;
            for (Container test : built) {
                dropped += test.getItemsDropped();
                broken += test.getState() == Container.State.BROKEN ? 1 : 0;
                hits += test.getHitsTaken();
            }
            java.util.List<String> names = new java.util.ArrayList<>();
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                if (Math.hypot(item.x() - testX, item.y() - testY) < 120) {
                    names.add(item.item().getName());
                    zone.getInstance().removeGroundItemNow(item);
                }
            }
            zone.getInstance().removeContainersNowIf(built::contains);
            FrameCapture.note("barrel_break: AC2 " + built.size() + " barrels built and broken in the update loop: broken = "
                    + broken + ", hits = " + hits + ", items dropped = " + dropped + " (15..45 = " + (dropped >= 15
                    && dropped <= 45) + "; expected 30 at " + Math.round(Container.BARREL_DROP_CHANCE * 100)
                    + "%), ground items found there = " + names.size() + ", exceptions = " + exceptions);
            FrameCapture.note("barrel_break: AC2 dropped items: " + names);
        }

        // The player beside the Large Chest, 20 barrels around on open ground, all on the screen.
        private void surroundChest() {
            Container chest = find(Container.LARGE_CHEST_ID);
            standNear(chest, 230);
            ZoneObjects.BarrelSpot spot = ZoneObjects.load(zone.getInstance().getMap()).getBarrelSpots().get(0);
            Engine.Camera camera = zone.getCamera();
            int placed = 0;
            for (int row = 0; row < 8 && placed < 20; row++) {
                for (int column = 0; column < 10 && placed < 20; column++) {
                    double x = camera.getX() + 140 + column * 180;
                    double y = camera.getY() + 140 + row * 110;
                    boolean nearPeople = Math.hypot(x - player.getFeetX(), y - player.getFeetY()) < 160
                            || Math.hypot(x - chest.getFootX(), y - chest.getFootY()) < 180;
                    if (nearPeople || !zone.isOpenGround(x, y + 40) || !zone.isOpenGround(x, y - 40)) {
                        continue;
                    }
                    Container test = spot.at((int) x, (int) y).build();
                    zone.getInstance().addContainerNow(test);
                    placed++;
                }
            }
            placeMouse(MOUSE_AWAY);
            FrameCapture.note("barrel_break: AC8 player at " + playerPlace() + ", " + distances(chest) + " (the chest); "
                    + placed + " barrels placed on the screen, " + zone.getInstance().getContainers().size()
                    + " containers in the instance");
        }
    }

    // AC3-AC5: a new game; the Large Chest half way along the beach, the player 150 px from
    // it with the mouse over it; a click opens it; a second click; the Strand left and entered
    // again 2 minutes later (the cache's clock moved by hand); the gem picked up by its label.
    private static class LargeChestOpen extends ContainerScript {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private Container chest;
        private AreaInstance first;
        private int openedAt = -1;
        private int roundTrip;
        private int wait;
        private String openNote;

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected String name() {
            return "large_chest_open";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (chest != null && openedAt < 0 && chest.getState() == Container.State.OPEN) {
                openedAt = updates;
                openNote = "large_chest_open: opened by the click path with the player at " + playerPlace() + ", "
                        + distances(chest) + " (open range " + ZoneScene.CHEST_OPEN_RANGE + " px from its edge)";
            }
        }

        @Override
        protected void script() {
            chest = find(Container.LARGE_CHEST_ID);
            then(1, () -> {
                java.util.List<double[]> route = zone.routeToExit();
                ZoneMap map = zone.getInstance().getMap();
                double share = ZoneScene.shareAlong(route, chest.getFootX(), chest.getFootY());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "large_chest_open: AC3 %s, id %s (T:chests r39), at (%d, %d); route spawn (%.0f, %.0f) -> exit "
                                + "(%.0f, %.0f), %d points; place along the beach route = %.3f (0.35..0.65 = %b); state = %s",
                        chest.getName(), chest.getId(), chest.getGroundX(), chest.getGroundY(), map.getSpawnX(),
                        map.getSpawnY(), map.getExitX(), map.getExitY(), route.size(), share, share >= 0.35 && share <= 0.65,
                        chest.getState()));
                standNear(chest, 150);
            });
            then(4, () -> placeMouse(onContainer(chest)));
            then(4, () -> {
                FrameCapture.request("large_chest_open_1");
                FrameCapture.note("large_chest_open: AC3 shot 1: player at " + playerPlace() + ", " + distances(chest)
                        + "; mouse at (" + game.getMouse().getX() + ", " + game.getMouse().getY() + ") over the chest = "
                        + (zone.containerAt(game.getMouse().getX(), game.getMouse().getY()) == chest) + ", label \""
                        + chest.getName() + "\" drawn at " + chest.labelBounds() + "; state = " + chest.getState()
                        + "; gems dropped = " + chest.getItemsDropped());
            });
            click(() -> onContainer(chest));
            then(1, () -> {
                FrameCapture.note("large_chest_open: clicked the chest: walking to it = " + (zone.getContainerTarget() == chest)
                        + ", state " + chest.getState());
                placeMouse(MOUSE_AWAY);
            });
            then(90, () -> {
            });
            then(1, () -> {
                FrameCapture.request("large_chest_open_2");
                FrameCapture.note(openNote == null ? "large_chest_open: never opened  <-- WRONG" : openNote);
                noteGem("AC4 shot 2");
            });
            click(() -> onContainer(chest));
            then(30, () -> placeMouse(MOUSE_AWAY));
            then(1, () -> FrameCapture.note("large_chest_open: AC5 clicked the open chest again: clickable = "
                    + chest.isClickable() + ", state = " + chest.getState() + ", gems dropped = " + chest.getItemsDropped()
                    + ", Ruthless Support gems on the ground = " + ruthlessOn(zone.getInstance()) + " -> chest opened twice = "
                    + (chest.getItemsDropped() == 1 && ruthlessOn(zone.getInstance()) == 1 ? "no second drop" : "SECOND DROP  <-- WRONG")));
            then(1, () -> {
                first = zone.getInstance();
                FrameCapture.note("large_chest_open: AC5 leaving the Strand (kept by the cache), the clock moved 2 minutes");
                game.leaveToBlankScreen();
                now[0] += 2 * MINUTE;
                roundTrip = 1;
            });
        }

        private static long ruthlessOn(AreaInstance instance) {
            return instance.getGroundItems().stream().filter(g -> g.item().getBase().getGem() == GemType.RUTHLESS).count();
        }

        private GroundItem ruthlessGem(AreaInstance instance) {
            for (GroundItem item : instance.getGroundItems()) {
                if (item.item().getBase().getGem() == GemType.RUTHLESS) {
                    return item;
                }
            }
            return null;
        }

        private void noteGem(String label) {
            GroundItem gem = ruthlessGem(zone.getInstance());
            if (gem == null) {
                FrameCapture.note("large_chest_open: " + label + " no Ruthless Support on the ground  <-- WRONG");
                return;
            }
            GemType type = gem.item().getBase().getGem();
            double distance = Math.hypot(gem.x() - chest.getFootX(), gem.y() - chest.getFootY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "large_chest_open: %s state = %s; gems dropped = %d; ground label \"%s\" at (%.0f, %.0f), %.0f px from "
                            + "the chest (within %.0f = %b); gem %s, support = %b, colour %s, cost multiplier %d, tags \"%s\" "
                            + "(T:skillgems r340, T:grantedeffects r8769, T:grantedeffectsperlevel r51130)",
                    label, chest.getState(), chest.getItemsDropped(), gem.item().getName(), gem.x(), gem.y(), distance,
                    ZoneScene.CHEST_DROP_REACH, distance <= ZoneScene.CHEST_DROP_REACH, type.getDisplayName(),
                    type.isSupport(), type.getColour(), type.getCostMultiplier(), type.tagLine()));
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (roundTrip == 0) {
                super.update(game, updatesInZone);
                return;
            }
            ZoneScene current = game.getCurrentZone();
            if (roundTrip == 1) {
                if (current == null && wait++ > 10) {
                    game.travelTo("1_1_1");
                    roundTrip = 2;
                }
                return;
            }
            if (current == null || updatesInZone < 5) {
                return;
            }
            AreaInstance instance = current.getInstance();
            Container again = null;
            for (Container container : instance.getContainers()) {
                if (container.getId().equals(Container.LARGE_CHEST_ID)) {
                    again = container;
                }
            }
            GroundItem gem = ruthlessGem(instance);
            if (updatesInZone == 5) {
                FrameCapture.note("large_chest_open: AC5 back after 2 min (fake clock): same instance = " + (instance == first)
                        + ", same chest = " + (again == chest) + ", state = " + (again == null ? "none" : again.getState())
                        + ", gems dropped = " + (again == null ? 0 : again.getItemsDropped()) + ", Ruthless Support on the ground = "
                        + ruthlessOn(instance) + ", chest clickable = " + (again != null && again.isClickable()));
            }
            if (updatesInZone == 10 && gem != null) {
                // A click on the gem's ground label (drawn 34 px above its spot, 30 px high).
                game.getMouse().placeAt(current.getCamera().toScreenX(gem.x()), current.getCamera().toScreenY(gem.y()) - 19);
                game.getMouse().setLeftPressed(true);
            }
            if (updatesInZone == 12) {
                game.getMouse().setLeftPressed(false);
            }
            if (updatesInZone == 14) {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            }
            if (updatesInZone == 90) {
                boolean inBag = false;
                for (Inventory.Placed placed : game.getPlayer().getInventory().getItems()) {
                    inBag |= placed.item().getBase().getGem() == GemType.RUTHLESS;
                }
                FrameCapture.note("large_chest_open: pick-up by a click on its label: player at ("
                        + Math.round(game.getPlayer().getFeetX()) + ", " + Math.round(game.getPlayer().getFeetY())
                        + "); Ruthless Support in the bag = " + inBag
                        + ", still on the ground = " + ruthlessOn(instance) + ", gems dropped by the chest = "
                        + (again == null ? 0 : again.getItemsDropped()) + "; exceptions = " + exceptions);
            }
            if (updatesInZone == 92) {
                game.stop();
            }
        }
    }

    // AC6, AC7: Heavy Strike in a club, alone then linked to Ruthless Support; Ruthless refused
    // by Fireball; 9 uses of the linked skill (its key) on a standing monster; unlinked; the
    // skill bar's tooltip of the linked skill.
    private static class RuthlessCost extends ContainerScript {
        private Item club;
        private Item heavyStrike;
        private Item ruthless;
        private Monster dummy;
        private double standX;
        private double standY;
        private final java.util.List<Integer> blows = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "ruthless_cost";
        }

        private Skill skillOf(GemType type) {
            for (Skill skill : player.getSkills()) {
                if (skill.getType() == type) {
                    return skill;
                }
            }
            return null;
        }

        private int slotOf(GemType type) {
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                Skill skill = player.getSkillBar().skillIn(slot, player.getSkills());
                if (skill != null && skill.getType() == type) {
                    return slot;
                }
            }
            return -1;
        }

        @Override
        protected void script() {
            then(1, () -> {
                club = new Item(ItemBase.DRIFTWOOD_CLUB);
                club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
                heavyStrike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
                ruthless = ItemGenerator.gem(GemType.RUTHLESS);
                club.getSockets().get(0).setGem(heavyStrike);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                player.refreshSkills();
                SkillStats alone = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC6 Heavy Strike alone in the club: mana cost %.1f exact, %d shown (T:grantedeffectsperlevel "
                                + "HeavyStrike level 1: 7)", alone.manaCost, alone.shownManaCost()));
                club.getSockets().get(1).setGem(ruthless);
                player.refreshSkills();
                Skill linked = skillOf(GemType.HEAVY_STRIKE);
                SkillStats stats = linked.computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC6 linked with Ruthless (sockets %s): supports \"%s\", mana cost %s exact, %d shown "
                                + "(7 x %d%% = 8.4, rounded to the nearest whole number with Math.round: the game's rule is "
                                + "unverified)", sockets(club), linked.describeSupports(), f1(stats.manaCost), stats.shownManaCost(),
                        GemType.RUTHLESS.getCostMultiplier()));
                // Fireball linked to a second Ruthless in a body armour (blue - red): Ruthless
                // doesn't support it.
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.BLUE, SocketColour.RED), new boolean[]{true, false});
                vest.getSockets().get(0).setGem(ItemGenerator.gem(GemType.FIREBALL));
                vest.getSockets().get(1).setGem(ItemGenerator.gem(GemType.RUTHLESS));
                Item vestBefore = player.getEquipment().get(EquipmentSlot.BODY_ARMOUR);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                Skill fireball = skillOf(GemType.FIREBALL);
                boolean refused = fireball != null && !fireball.hasSupport(GemType.RUTHLESS);
                FrameCapture.note("ruthless_cost: AC6 Fireball linked to Ruthless: supports \"" + (fireball == null ? "?"
                        : fireball.describeSupports()) + "\", cost " + (fireball == null ? "?" : f1(fireball.computeStats(player)
                        .manaCost)) + " (5 alone); link refused = " + refused + " (Ruthless supports tags "
                        + GemType.RUTHLESS.getTags() + ", Fireball has " + GemType.FIREBALL.getTags() + "); Ground Slam would be "
                        + "supported = " + GemType.RUTHLESS.supports(GemType.GROUND_SLAM.getTags()));
                player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                if (vestBefore != null) {
                    player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vestBefore);
                }
                player.refreshSkills();
                setStat(player, Stat.ACCURACY, 100000);
                standX = player.getFeetX();
                standY = player.getFeetY();
                Monster standing = new StandingMonster(player.getFeetX() + 90, player.getFeetY(), 23);
                dummy = placeBeside(zone, player, standing, 0, 90);
                dummy.maximumLife = 100000;
                dummy.refillLife();
                SkillStats now = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: dummy %s at %.0f px, life %.0f, armour %.0f; Heavy Strike in slot %d (key %s), hit "
                                + "%.1f-%.1f, ruthless blow x%.2f = %.1f-%.1f (T:grantedeffectstatsetsperlevel r50739 "
                                + "support_ruthless_big_hit_damage_+%%_final = %d); accuracy raised so no use misses",
                        dummy.getName(), Math.hypot(dummy.getFeetX() - standX, dummy.getFeetY() - standY), dummy.getLife(),
                        dummy.getArmour(), slotOf(GemType.HEAVY_STRIKE), player.getSkillBar().getKeyName(
                                slotOf(GemType.HEAVY_STRIKE)), now.minPhysical, now.maxPhysical, 1 + GemType.RUTHLESS.getValue()
                                / 100, now.minPhysical * (1 + GemType.RUTHLESS.getValue() / 100), now.maxPhysical
                                * (1 + GemType.RUTHLESS.getValue() / 100), (int) GemType.RUTHLESS.getValue()));
            });
            for (int use = 1; use <= 9; use++) {
                int number = use;
                double[] before = new double[2];
                then(1, () -> {
                    player.respawn(standX, standY);
                    placeMouse(new java.awt.Point(zone.getCamera().toScreenX(dummy.getFeetX()),
                            zone.getCamera().toScreenY(dummy.getFeetY() - 40)));
                    before[0] = dummy.getLife();
                    before[1] = player.getMana();
                    pressKey(game, player.getSkillBar().getKey(slotOf(GemType.HEAVY_STRIKE)), true);
                });
                then(2, () -> {
                    // Two updates after the press: the use has started, its mana is spent.
                    before[1] -= player.getMana();
                    pressKey(game, player.getSkillBar().getKey(slotOf(GemType.HEAVY_STRIKE)), false);
                });
                then(75, () -> {
                });
                then(1, () -> {
                    if (player.wasLastUseRuthless()) {
                        blows.add(number);
                    }
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "ruthless_cost: use %d: counter %d, ruthless blow = %b, mana spent about %.1f (with 2 updates of "
                                    + "regeneration), dummy life lost %.1f",
                            number, player.getRuthlessUses(), player.wasLastUseRuthless(), before[1],
                            before[0] - dummy.getLife()));
                });
            }
            then(1, () -> {
                FrameCapture.note("ruthless_cost: AC7 uses that were ruthless blows: " + blows + " (expected [3, 6, 9] = "
                        + blows.equals(java.util.List.of(3, 6, 9)) + "); damage multiplier used "
                        + (1 + GemType.RUTHLESS.getValue() / 100) + " (T:grantedeffectstatsetsperlevel r50739, "
                        + "support_ruthless_big_hit_damage_+%_final = " + (int) GemType.RUTHLESS.getValue() + "); every "
                        + GemType.RUTHLESS_EVERY + " (T:grantedeffectstatsets r8757 support_ruthless_big_hit_max_count); ailment "
                        + "damage +" + GemType.RUTHLESS_AILMENT_DAMAGE + "% (r50739) and stun " + GemType.RUTHLESS_STUN_MILLIS
                        + " ms (r8757) only logged: no bleeding yet");
                FrameCapture.note("ruthless_cost: counter before unlink = " + player.getRuthlessUses());
                club.getSockets().get(1).setGem(null);
                player.refreshSkills();
                FrameCapture.note("ruthless_cost: AC7 Ruthless taken out of the club: counter after unlink = "
                        + player.getRuthlessUses() + "; Heavy Strike supports now \"" + skillOf(GemType.HEAVY_STRIKE)
                        .describeSupports() + "\", cost " + skillOf(GemType.HEAVY_STRIKE).computeStats(player).shownManaCost());
                club.getSockets().get(1).setGem(ruthless);
                player.refreshSkills();
                player.respawn(standX, standY);
                placeMouse(zone.getHud().skillSlotCentre(slotOf(GemType.HEAVY_STRIKE)));
            });
            then(4, () -> {
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.request("ruthless_cost");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC7 shot: the mouse on skill slot %d (%s): tooltip of Heavy Strike linked to %s, "
                                + "\"Cost: %d Mana\" (exact %.1f); counter %d",
                        slotOf(GemType.HEAVY_STRIKE), player.getSkillBar().getKeyName(slotOf(GemType.HEAVY_STRIKE)),
                        skillOf(GemType.HEAVY_STRIKE).describeSupports(), stats.shownManaCost(), stats.manaCost,
                        player.getRuthlessUses()));
            });
        }
    }

    // Spec 024: quest flags and the journal. The Strand without its other monsters (Hillock
    // stays), the bag as the new game gives it.
    private abstract static class QuestScript extends CurrencyScript {
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        protected QuestFlags flags;
        protected QuestLog log;
        protected Hillock hillock;
        protected QuestJournalPanel journal;
        // Frame times being measured (null: not measuring).
        private java.util.List<Double> measuring;
        private int measured;

        // A new game, with the real starting kit.
        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected void setUp() {
            panel.close();
            flags = game.getQuestFlags();
            log = QuestLog.get();
            journal = zone.getJournalPanel();
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock found) {
                    hillock = found;
                }
            }
            if (hillock == null) {
                throw new IllegalStateException("No Hillock on the Strand");
            }
            placeMouse(MOUSE_AWAY);
            script();
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        protected void everyUpdate() {
            if (measuring != null) {
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                }
                measured++;
            }
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        // Puts the player, stopped, on open ground that far from Hillock's feet.
        protected void standFromHillock(double distance) {
            for (int degrees = 0; degrees < 360; degrees += 10) {
                double angle = Math.toRadians(180 + degrees);
                double x = hillock.getFeetX() + Math.cos(angle) * distance;
                double y = hillock.getFeetY() + Math.sin(angle) * distance;
                if (zone.isOpenGround(x, y)) {
                    player.placeAt(x, y);
                    player.stop();
                    zone.walkTo(x, y);
                    paintGroundAround(zone, player);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from Hillock");
        }

        protected String hillockDistance() {
            return String.format(java.util.Locale.ROOT, "%.1f",
                    Math.hypot(hillock.getFeetX() - player.getFeetX(), hillock.getFeetY() - player.getFeetY()));
        }

        // A quest's current state for the notes: "a1q1 state = Order 4 (r4), text "...", message "..."".
        protected String state(String questId) {
            QuestLog.Quest quest = log.quest(questId);
            QuestLog.State state = quest.currentState(flags);
            if (state == null) {
                return questId + " state = none (not started, not listed)";
            }
            return questId + " state = Order " + state.order() + " (T:queststates r" + state.row() + "), text \""
                    + state.text() + "\", message \"" + state.message() + "\", isComplete = " + quest.isComplete(flags);
        }

        protected static String flagsOf(QuestLog.State state) {
            return "present " + state.present() + " missing " + state.missing();
        }

        // Kills Hillock through the player's hit path (ZoneScene.strike, as a blow does).
        protected void killHillock() {
            zone.strike(hillock, Damage.physical(1e7));
        }

        protected void pressU(String why) {
            then(1, () -> pressKey(game, KeyEvent.VK_U, true));
            then(3, () -> pressKey(game, KeyEvent.VK_U, false));
            then(1, () -> note("U pressed (" + why + "): open = " + journal.isOpen()));
        }

        protected void noteJournal(String shot) {
            note(shot + ": journal \"" + journal.getTitle() + "\" open = " + journal.isOpen() + " at (" + journal.getLeft()
                    + ", " + journal.getTop() + ") size " + journal.getWidth() + " x " + journal.getHeight()
                    + "; list lines " + journal.getListLines() + "; selected "
                    + (journal.getSelected() == null ? "none" : "\"" + journal.getSelected().getName() + "\"")
                    + "; text lines " + journal.getTextLines() + "; text size " + UiText.TEXT_SIZE + " px");
            for (QuestLog.Quest quest : journal.getListed()) {
                QuestLog.State state = quest.currentState(flags);
                note(shot + ":   listed " + quest.getId() + " \"" + quest.getName() + "\" T:quest r" + quest.getRow()
                        + " Type " + quest.getType() + " -> suffix " + (quest.isOptional() ? "\"(Optional)\"" : "none")
                        + (quest.isComplete(flags) ? ", gold \"" + QuestJournalPanel.COMPLETE + "\"" : "")
                        + "; state Order " + state.order() + " (r" + state.row() + "), message \"" + state.message() + "\"");
            }
        }

        // SAMPLE updates of frame times as things are, then a note.
        protected void measureFrames(String label, int sample) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            then(1, () -> {
                measured = 0;
                measuring = frames;
            });
            then(sample + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                note(frameTimeSummary("AC8 " + label, frames));
                note(frameLimits("AC8 " + label, frames));
            });
        }
    }

    // AC1-AC5: the data file's load, Enemy at the Gate through its flags on the Strand (Hillock
    // seen at 1300 px but not at 1500 px, killed through the hit path), the town and reward
    // flags, clearing, and the first-fit rule on The Siren's Cadence.
    private static class QuestFlagsHillock extends QuestScript {
        @Override
        protected String name() {
            return "quest_flags_hillock";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("AC1 data file resources/quests.txt loaded: quests = " + log.getQuests().size() + ", states = "
                        + log.getStateCount());
                for (QuestLog.Quest quest : log.getQuests()) {
                    note("AC6 T:quest r" + quest.getRow() + " " + quest.getId() + " \"" + quest.getName() + "\" Type "
                            + quest.getType() + " (read from the table)");
                }
                note("AC3 flags treated as set in this build (no tutorials): " + QuestFlags.TREATED_AS_SET);
            });
            then(1, () -> {
                note("AC1 a1q1 states in table order:");
                for (QuestLog.State state : log.quest("a1q1").getStates()) {
                    note("AC1   r" + state.row() + " Order " + state.order() + " " + flagsOf(state) + " message \""
                            + state.message() + "\"");
                }
            });
            then(1, () -> {
                int total = 0;
                for (QuestLog.Quest quest : log.getQuests()) {
                    java.util.List<QuestLog.State> states = quest.getStates();
                    total += states.size();
                    note("AC5 " + quest.getId() + " " + states.size() + " states (r" + states.get(0).row() + "-r"
                            + states.get(states.size() - 1).row() + ")");
                }
                note("AC5 sum of all nine = " + total + " (expected 73), a1q7 + a1q8 = "
                        + (log.quest("a1q7").getStates().size() + log.quest("a1q8").getStates().size())
                        + " rows (expected 17, r48-r64)");
            });
            then(1, () -> {
                note("AC2 new game: flags set " + flags.getFlags() + " (entering the Strand set its Visited- flag, "
                        + "WorldAreas 1_1_1 -> " + QuestFlags.visitedFlag("1_1_1") + "); Hillock at ("
                        + Math.round(hillock.getFeetX()) + ", " + Math.round(hillock.getFeetY()) + "), player "
                        + hillockDistance() + " px from him");
                note("AC2 " + state("a1q1"));
            });
            // Each step's wait comes after it: 90 updates (the check runs once a second).
            then(90, () -> standFromHillock(1500));
            then(1, () -> note("AC2 player placed " + hillockDistance() + " px from Hillock, 90 updates later: flag "
                    + "SeenHillock = " + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1")));
            then(90, () -> standFromHillock(1300));
            then(1, () -> {
                note("AC2 player moved " + hillockDistance() + " px from Hillock (range "
                        + ZoneScene.SEEN_HILLOCK_RANGE + " px), 90 updates later: flag SeenHillock = "
                        + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1"));
                FrameCapture.request("quest_flags_hillock_1300px");
            });
            then(5, this::killHillock);
            then(1, () -> {
                note("AC3 Hillock hit through ZoneScene.strike: dead = " + hillock.isDead() + "; flag KilledHillock = "
                        + flags.has(ZoneScene.KILLED_HILLOCK) + "; " + state("a1q1"));
                QuestLog.State tutorial = log.quest("a1q1").getStates().get(2);
                note("AC3 r2 (Order 2, " + flagsOf(tutorial) + ") fits = " + tutorial.fits(flags)
                        + ": CompletedPassivePointTutorial and CompletedAllTutorials are treated as set");
            });
            then(1, () -> {
                flags.visited("1_1_town");
                note("AC4 QuestFlags.visited(\"1_1_town\") set " + QuestFlags.visitedFlag("1_1_town")
                        + " (T:queststates r1 uses Visited-1_town): has = " + flags.has("Visited-1_town") + "; "
                        + state("a1q1"));
            });
            then(1, () -> {
                flags.set(REWARD_TAKEN);
                note("AC4 debug call set " + REWARD_TAKEN + ": " + state("a1q1"));
            });
            then(1, () -> {
                flags.clearAll();
                note("AC4 every flag cleared: flags " + flags.getFlags() + "; " + state("a1q1"));
            });
            then(1, () -> {
                flags.set("a1q3-SeenMerveil");
                note("AC5 only a1q3-SeenMerveil set: " + state("a1q3"));
                flags.set("a1q3-QuestRewardTaken");
                note("AC5 a1q3-SeenMerveil and a1q3-QuestRewardTaken set: " + state("a1q3")
                        + " (first fitting state wins, by lowest Order)");
                flags.clearAll();
                note("AC5 cleared again: " + state("a1q3") + "; change counter = " + flags.getChanges());
            });
        }
    }

    // AC6-AC8: the journal opened with U through the key events, its four pictures between the
    // flag changes, a click inside it, U and Escape closing it, frame times with it open.
    private static class QuestJournalShots extends QuestScript {
        private String targetBefore;
        private String placeBefore;

        @Override
        protected String name() {
            return "quest_journal_panel";
        }

        private String walkTarget() {
            java.awt.geom.Point2D target = zone.getWalkTarget();
            return target == null ? "none" : "(" + Math.round(target.getX()) + ", " + Math.round(target.getY()) + ")";
        }

        private String playerPlace() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }

        @Override
        protected void script() {
            then(1, () -> note("new game: " + state("a1q1")));
            pressU("new game");
            // Each step's wait comes after it.
            then(2, () -> {
                noteJournal("quest_journal_1");
                FrameCapture.request("quest_journal_1");
            });
            then(90, () -> standFromHillock(1300));
            then(2, () -> {
                note("player " + hillockDistance() + " px from Hillock, 90 updates later: flag SeenHillock = "
                        + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1"));
                noteJournal("quest_journal_2");
                FrameCapture.request("quest_journal_2");
            });
            then(5, () -> {
                killHillock();
                flags.visited("1_1_town");
            });
            then(2, () -> {
                note("Hillock dead = " + hillock.isDead() + ", flags " + flags.getFlags() + "; " + state("a1q1"));
                noteJournal("quest_journal_3");
                FrameCapture.request("quest_journal_3");
            });
            then(5, () -> {
                flags.set(REWARD_TAKEN);
                flags.set("a1q5-ReceivedQuest");
            });
            then(2, () -> {
                note(state("a1q1"));
                note(state("a1q5"));
                noteJournal("quest_journal_4");
                FrameCapture.request("quest_journal_4");
            });
            // A click on the list's second line (Mercy Mission), through the real click path.
            then(1, () -> {
                targetBefore = walkTarget();
                placeBefore = playerPlace();
            });
            java.util.function.Supplier<java.awt.Point> secondLine = () -> journal.getList().textPoint(2);
            then(20, () -> {
                java.awt.Point point = secondLine.get();
                placeMouse(point);
                game.getMouse().setLeftPressed(true);
            });
            then(10, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> {
                java.awt.Point point = secondLine.get();
                String after = walkTarget();
                note("AC7 left click at (" + point.x + ", " + point.y + ") inside the journal (held 20 updates): "
                        + "over window = " + zone.isOverWindow(point.x, point.y) + ", click taken by the panel, last hit "
                        + journal.getLastHit().describe() + "; walk target before " + targetBefore + ", after " + after
                        + "; player " + placeBefore + " -> " + playerPlace() + "; player target unchanged = "
                        + (targetBefore.equals(after) && placeBefore.equals(playerPlace())));
                noteJournal("quest_journal_5");
                FrameCapture.request("quest_journal_5");
                placeMouse(MOUSE_AWAY);
            });
            then(1, () -> note("AC8 measuring with the journal open = " + journal.isOpen()
                    + " and the once-a-second flag check running"));
            measureFrames("300 updates, journal open", 300);
            pressU("again, to close");
            pressU("again, to open");
            then(1, () -> pressKey(game, KeyEvent.VK_ESCAPE, true));
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(1, () -> note("AC7 Escape pressed: open = " + journal.isOpen() + " (the game goes on)"));
        }
    }

    // Spec 025: the quest tracker and the objective banner. A new game on the Strand with the
    // real kit, the other monsters taken away (Hillock stays). Steps run one after the other;
    // a step may wait for a condition first (the flag check runs once a second, a banner waits
    // its turn), and the steps go on after the zone is left and entered again.
    private abstract static class TrackerScript implements CaptureScenario {
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        // Longest wait for a condition (updates) before the step runs anyway, marked WRONG.
        private static final int WAIT_LIMIT = 900;
        protected ExileGame game;
        protected ZoneScene zone;
        protected Player player;
        protected QuestFlags flags;
        protected QuestTracker tracker;
        protected Hillock hillock;
        private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
        private final java.util.List<Integer> waits = new java.util.ArrayList<>();
        private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
        private boolean started;
        private int index;
        private int waitLeft;
        private int waited;
        // Frame times being measured (null: not measuring); the frames of a banner's fade in.
        private java.util.List<Double> measuring;
        private java.util.List<Double> fadingIn;
        private int measured;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null) {
                return;
            }
            zone = current;
            tracker = zone.getQuestTracker();
            if (!started) {
                if (updatesInZone < 30) {
                    return;
                }
                started = true;
                this.game = game;
                player = game.getPlayer();
                flags = game.getQuestFlags();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillock = found;
                    }
                }
                if (hillock == null) {
                    throw new IllegalStateException("No Hillock on the Strand");
                }
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                script();
            }
            if (measuring != null) {
                // The first one is the frame before measuring started.
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                    if (tracker.getBanner() != null && tracker.getBannerTime() <= QuestTracker.BANNER_FADE_IN + 1 / 60.0) {
                        fadingIn.add(game.getLastFrameMillis());
                    }
                }
                measured++;
            }
            if (waitLeft > 0) {
                waitLeft--;
                return;
            }
            if (index >= actions.size()) {
                game.stop();
                return;
            }
            java.util.function.BooleanSupplier condition = conditions.get(index);
            if (condition != null && !condition.getAsBoolean()) {
                if (++waited < WAIT_LIMIT) {
                    return;
                }
                note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
            }
            waited = 0;
            waitLeft = waits.get(index) - 1;
            actions.get(index++).run();
        }

        // Runs the step, then waits that many updates before the next.
        protected void then(int wait, Runnable step) {
            thenWhen(null, wait, step);
        }

        // Runs the step once the condition holds (checked every update).
        protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
            actions.add(step);
            waits.add(wait);
            conditions.add(condition);
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected void pressV(String why) {
            then(1, () -> pressKey(game, KeyEvent.VK_V, true));
            then(3, () -> pressKey(game, KeyEvent.VK_V, false));
            then(2, () -> note("V pressed (" + why + "): tracker visible = " + tracker.isVisible()));
        }

        // Puts the player, stopped, on open ground that far from Hillock's feet.
        protected void standFromHillock(double distance) {
            for (int degrees = 0; degrees < 360; degrees += 10) {
                double angle = Math.toRadians(180 + degrees);
                double x = hillock.getFeetX() + Math.cos(angle) * distance;
                double y = hillock.getFeetY() + Math.sin(angle) * distance;
                if (zone.isOpenGround(x, y)) {
                    player.placeAt(x, y);
                    player.stop();
                    zone.walkTo(x, y);
                    paintGroundAround(zone, player);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from Hillock");
        }

        protected String hillockDistance() {
            return String.format(java.util.Locale.ROOT, "%.1f",
                    Math.hypot(hillock.getFeetX() - player.getFeetX(), hillock.getFeetY() - player.getFeetY()));
        }

        // The tracker's lines ("quest id | name | message"), its banners and what was drawn.
        protected void noteTracker(String label, QuestTracker shown) {
            note(label + ": tracker lines = " + shown.getLines().size() + ", tracker visible = " + shown.isVisible());
            for (QuestTracker.Line line : shown.getLines()) {
                note(label + ":   " + line.questId() + " | " + line.name() + " | "
                        + (line.message().isEmpty() ? "(no message)" : line.message()) + "   (message lines drawn "
                        + line.messageLines() + ", flash left " + seconds(shown.flashLeft(line.questId())) + " s)");
            }
            QuestTracker.Banner banner = shown.getBanner();
            note(label + ": banners shown = " + shown.getBannersShown() + ", queued = " + shown.getQueued()
                    + ", banner text " + (banner == null ? "none" : "\"" + banner.name() + "\" / \"" + banner.message()
                    + "\" (" + seconds(shown.getBannerTime()) + " s in, alpha " + seconds(shown.getBannerAlpha()) + ")"));
        }

        // What the HUD drew last frame for the zone's tracker, and where the banner is.
        protected void noteDrawn(String label) {
            java.awt.Rectangle box = zone.getHud().getLastTrackerBox();
            note(label + ": drawn quests = " + zone.getHud().getTrackerLinesDrawn() + ", tracker box "
                    + (box == null ? "none (nothing drawn)" : "x " + box.x + "-" + (box.x + box.width - 1) + ", rows "
                    + box.y + "-" + (box.y + box.height - 1)) + "; banner plate " + zone.getHud().bannerWidth() + " x "
                    + zone.getHud().bannerHeight() + " centred at x 960, top y " + ZoneScene.BANNER_TOP
                    + " (fixed), drawn on top of it: nothing; " + (zone.isBossBarShown()
                    ? "the boss bar is in the top strip above the plate (frame from y " + zone.getHud().bossBarTop()
                    + " to " + zone.getHud().bossBarBottom() + "), no overlap" : "no boss bar")
                    + "; minimap visible = " + game.getMinimap().isVisible() + " (rows " + Minimap.TOP + "-"
                    + (Minimap.bottom() - 1) + ")");
        }

        protected static String seconds(double value) {
            return String.format(java.util.Locale.ROOT, "%.2f", value);
        }

        // SAMPLE updates of frame times as things are, then the notes.
        protected void measureFrames(String label, int sample) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            java.util.List<Double> fade = new java.util.ArrayList<>();
            then(1, () -> {
                measured = 0;
                fadingIn = fade;
                measuring = frames;
            });
            then(sample + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                note(frameTimeSummary("AC10 " + label, frames));
                note(frameLimits("AC10 " + label, frames));
                note(frameTimeSummary("AC10 frames while a banner faded in (first "
                        + QuestTracker.BANNER_FADE_IN + " s of each)", fade));
                note(frameLimits("AC10 banner fade in", fade));
            });
        }
    }

    // AC1-AC6, AC8-AC10: Enemy at the Gate through the tracker and its banners.
    private static class QuestTrackerHillock extends TrackerScript {
        private ZoneScene before;
        private Monster drowned;
        private QuestTracker trackerBefore;
        private int shownBefore;
        private double exitFromX;
        private double exitFromY;

        @Override
        protected String name() {
            return "quest_tracker_hillock";
        }

        @Override
        protected void script() {
            FrameCapture.allowFrames(8000);
            then(1, () -> {
                note("AC1 new game, flags " + flags.getFlags() + ", Hillock " + hillockDistance() + " px away");
                noteTracker("AC1", tracker);
            });
            then(1, () -> {
                standFromHillock(1300);
                note("AC2 player put " + hillockDistance() + " px from Hillock (flag range "
                        + ZoneScene.SEEN_HILLOCK_RANGE + " px)");
            });
            // The flag check runs once a second; the tracker sees the flag in the same update.
            thenWhen(() -> tracker.getBannersShown() >= 1, 30, () -> note("AC2 flag SeenHillock = "
                    + flags.has(ZoneScene.SEEN_HILLOCK) + ": the banner started this update; the shot comes 30 "
                    + "updates (0.5 s) later, after its 0.3 s fade in"));
            then(1, () -> {
                noteTracker("AC2", tracker);
                noteDrawn("AC2 quest_tracker_1");
                FrameCapture.request("quest_tracker_1");
            });
            // The mouse on a Drowned while the banner shows: its name plate goes under the banner
            // (a boss has no name plate, its bar is the big one at the top).
            then(3, () -> {
                drowned = new Monster(player.getFeetX() + 250, player.getFeetY(), 1);
                drowned.noticeRange = 0;
                zone.prepare(drowned);
                drowned.face(Engine.Facing.LEFT);
                zone.getInstance().addMonsterNow(drowned);
            });
            then(3, () -> pointAt(game, zone, drowned));
            then(1, () -> {
                pointAt(game, zone, drowned);
                note("plate check: mouse on the Drowned = " + (zone.monsterAt(game.getMouse().getX(),
                        game.getMouse().getY()) == drowned) + ", banner \"" + tracker.getBanner().name() + "\" / \""
                        + tracker.getBanner().message() + "\" on rows " + ZoneScene.BANNER_TOP + "-"
                        + (ZoneScene.BANNER_TOP + zone.getHud().bannerHeight() - 1) + ", boss bar frame from y "
                        + zone.getHud().bossBarTop() + " to " + (zone.getHud().bossBarBottom() - 1)
                        + " (top strip, under 130 = " + (zone.getHud().bossBarBottom() < 130) + ")");
                FrameCapture.request("quest_tracker_7_plate");
            });
            then(1, () -> note("plate check quest_tracker_7_plate: name plate top y " + zone.getHud().getLastPlateTop()
                    + " (>= " + (ZoneScene.BANNER_TOP + zone.getHud().bannerHeight() + 12) + ", under the banner = "
                    + (zone.getHud().getLastPlateTop() >= ZoneScene.BANNER_TOP + zone.getHud().bannerHeight()) + ")"));
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                Monster placed = drowned;
                zone.getInstance().removeMonstersNowIf(monster -> monster == placed);
            });
            then(1, () -> zone.strike(hillock, Damage.physical(1e7)));
            then(1, () -> {
                note("AC3 Hillock hit through ZoneScene.strike: dead = " + hillock.isDead() + ", flag KilledHillock = "
                        + flags.has(ZoneScene.KILLED_HILLOCK));
                note("AC5 a banner asked for while another shows waits: banners shown = " + tracker.getBannersShown()
                        + ", queued = " + tracker.getQueued() + " " + tracker.getQueuedBanners() + ", shown now \""
                        + tracker.getBanner().message() + "\"");
            });
            thenWhen(() -> tracker.getBannersShown() >= 2, 30, () -> note("AC5 the first banner ended and the queued "
                    + "one started: banners shown = " + tracker.getBannersShown() + ", queued = " + tracker.getQueued()
                    + " (the count went up when it started)"));
            then(1, () -> {
                noteTracker("AC3", tracker);
                noteDrawn("AC3 quest_tracker_2");
                FrameCapture.request("quest_tracker_2");
            });
            // Hillock dead, the player walks onto the town exit while the "Enter town for your
            // reward" banner shows: the "Exit to ..." line stays clear of the banner.
            then(1, () -> {
                ZoneMap map = zone.getInstance().getMap();
                exitFromX = player.getFeetX();
                exitFromY = player.getFeetY();
                player.stop();
                player.placeAt(map.getExitX(), map.getExitY());
                paintGroundAround(zone, player);
                // Since spec 026 the exit's name shows next to the cursor while it points at the exit.
                game.getMouse().placeAt(zone.getCamera().toScreenX(map.getExitX()),
                        zone.getCamera().toScreenY(map.getExitY()));
                note("exit check: player put on the zone exit at " + Math.round(map.getExitX()) + ","
                        + Math.round(map.getExitY()) + ", on an exit tile = " + map.isExit(player.getFeetX(),
                        player.getFeetY()));
            });
            then(30, () -> {
                note("exit check: banner \"" + tracker.getBanner().name() + "\" / \"" + tracker.getBanner().message()
                        + "\", alpha " + seconds(tracker.getBannerAlpha()));
                FrameCapture.request("quest_tracker_9_exit");
            });
            then(1, () -> {
                java.awt.Rectangle exit = zone.getLastExitPromptBox();
                java.awt.Rectangle banner = new java.awt.Rectangle(960 - zone.getHud().bannerWidth() / 2,
                        ZoneScene.BANNER_TOP, zone.getHud().bannerWidth(), zone.getHud().bannerHeight());
                note("exit check quest_tracker_9_exit: exit label \"" + zone.getLastExitLabel() + "\", box " + (exit == null ? "none"
                        : "x " + exit.x + "-" + (exit.x + exit.width - 1) + ", rows " + exit.y + "-"
                        + (exit.y + exit.height - 1)) + "; banner box x " + banner.x + "-"
                        + (banner.x + banner.width - 1) + ", rows " + banner.y + "-" + (banner.y + banner.height - 1)
                        + "; they intersect = " + (exit != null && exit.intersects(banner)));
                note("key help lines drawn (" + zone.getLastHelpLines().size() + "): " + zone.getLastHelpLines());
            });
            then(1, () -> {
                player.placeAt(exitFromX, exitFromY);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("exit check: player back where Hillock fell, on an exit tile = "
                        + zone.getInstance().getMap().isExit(player.getFeetX(), player.getFeetY()));
            });
            // The inventory (I) opened while the banner shows: the window covers the banner.
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> {
                note("window check quest_tracker_8_inventory: inventory open = " + zone.isInventoryOpen()
                        + ", banner shown = " + (tracker.getBanner() != null) + " on rows " + ZoneScene.BANNER_TOP + "-"
                        + (ZoneScene.BANNER_TOP + zone.getHud().bannerHeight() - 1) + " x "
                        + (960 - zone.getHud().bannerWidth() / 2) + "-" + (960 + zone.getHud().bannerWidth() / 2 - 1)
                        + "; draw order: banner, then the inventory panel, then the HUD frames, the boss bar, the name"
                        + " plate, the other windows and the death screen (the inventory is drawn after the banner)");
                FrameCapture.request("quest_tracker_8_inventory");
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> note("inventory closed again: open = " + zone.isInventoryOpen()));
            // AC8 with a quest listed and no banner left.
            thenWhen(() -> tracker.getBanner() == null && tracker.getQueued() == 0, 2,
                    () -> note("AC8 the banners are over: lines drawn = " + zone.getHud().getTrackerLinesDrawn()));
            pressV("hide");
            then(1, () -> {
                noteDrawn("AC8 quest_tracker_6");
                FrameCapture.request("quest_tracker_6");
            });
            pressV("show again");
            then(1, () -> noteDrawn("AC8 shown again"));
            // AC6: out of the zone and back in through the instance cache.
            then(1, () -> {
                before = zone;
                trackerBefore = tracker;
                shownBefore = tracker.getBannersShown();
                note("AC6 leaving the Strand and entering it again (the instance cache keeps it): banners shown "
                        + shownBefore);
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != before, 60, () -> note("AC6 back in the Strand: same instance = "
                    + (zone.getInstance() == before.getInstance()) + ", same tracker = " + (tracker == trackerBefore)));
            then(1, () -> {
                noteTracker("AC6 after re-entry", tracker);
                note("AC6 banners shown unchanged = " + (tracker.getBannersShown() == shownBefore) + ", no banner now = "
                        + (tracker.getBanner() == null));
            });
            then(10, () -> {
                flags.visited("1_1_town");
                note("AC4 QuestFlags.visited(\"1_1_town\") set " + QuestFlags.visitedFlag("1_1_town"));
            });
            then(1, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
                note("AC4 a1q1 state Order " + state.order() + " (T:queststates r" + state.row() + "), message \""
                        + state.message() + "\": the tracker shows the name only (what the real tracker shows for an "
                        + "empty message is unverified)");
                noteTracker("AC4", tracker);
                note("AC4 banners shown unchanged = " + (tracker.getBannersShown() == shownBefore));
                noteDrawn("AC4 quest_tracker_3");
                FrameCapture.request("quest_tracker_3");
            });
            then(20, () -> {
                flags.set(REWARD_TAKEN);
                note("AC4 debug call set " + REWARD_TAKEN);
            });
            then(1, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
                note("AC4 a1q1 state Order " + state.order() + " (r" + state.row() + "), isComplete = "
                        + QuestLog.get().quest("a1q1").isComplete(flags) + ": it leaves the tracker; its Message \""
                        + state.message() + "\" is not empty, so a banner tells it");
                noteTracker("AC4", tracker);
                noteDrawn("AC4 quest_tracker_4");
                FrameCapture.request("quest_tracker_4");
            });
            then(1, this::bannerTimings);
            then(1, this::loadedGame);
            then(1, () -> {
                note("AC9 font sizes: tracker quest names " + Hud.TRACKER_NAME_SIZE + " px, tracker objectives "
                        + UiText.TEXT_SIZE + " px, banner quest name " + Hud.BANNER_NAME_SIZE + " px, banner objective "
                        + UiText.TEXT_SIZE + " px (all >= 28)");
                java.awt.Dimension glow = zone.getHud().trackerGlowSize();
                java.awt.image.BufferedImage glowPiece = Engine.ImageLoader.load("poe/ui/hud/" + Hud.GLOW_PIECE + ".png");
                java.awt.image.BufferedImage bannerPiece = Engine.ImageLoader.load("poe/ui/hud/" + Hud.BANNER_PIECE + ".png");
                note("AC9 resources loaded: poe/ui/hud/" + Hud.GLOW_PIECE + ".png (" + glowPiece.getWidth() + " x "
                        + glowPiece.getHeight() + " in the file; the picture the HUD draws is "
                        + glow.width + " x " + glow.height + ": the piece at " + Math.round(Hud.TRACKER_GLOW_SCALE * 100)
                        + " % with a blurred rim, glow alpha at most " + Hud.TRACKER_GLOW_ALPHA
                        + ", centred behind the name's first letters), poe/ui/hud/"
                        + Hud.BANNER_PIECE + ".png (" + bannerPiece.getWidth() + " x " + bannerPiece.getHeight()
                        + ", drawn at " + Math.round(Hud.BANNER_SCALE * 100) + " %, twice: mirrored left half + right half = "
                        + zone.getHud().bannerWidth()
                        + " x " + zone.getHud().bannerHeight() + ")");
            });
            // AC10: four quests listed and their banners one after the other, from no banner.
            thenWhen(() -> tracker.getBanner() == null, 5, () -> {
                flags.clear(REWARD_TAKEN);
                flags.clear("Visited-1_town");
                flags.set("a1q5-ReceivedQuest");
                flags.set("a1q4-SeenGlyphWall");
                flags.set("a1q8-SeenNecromancer");
            });
            then(1, () -> {
                noteTracker("AC10 before measuring", tracker);
                noteDrawn("AC10 before measuring");
            });
            measureFrames("300 updates, 4 tracker lines and a banner", 300);
            then(1, () -> noteTracker("AC10 after measuring", tracker));
        }

        // AC5 on a tracker of its own, its clock stepped by hand.
        private void bannerTimings() {
            QuestFlags test = new QuestFlags();
            QuestTracker timed = new QuestTracker(test);
            test.set(ZoneScene.SEEN_HILLOCK);
            timed.update(0);
            note("AC5 own tracker, SeenHillock set: banners shown = " + timed.getBannersShown() + ", alpha at 0 s = "
                    + seconds(timed.getBannerAlpha()));
            timed.update(0.15);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha())
                    + " (rising: between 0.1 and 0.9 = " + (timed.getBannerAlpha() > 0.1 && timed.getBannerAlpha() < 0.9)
                    + ")");
            timed.update(1.85);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha()));
            timed.update(2.25);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha())
                    + " (fading out over " + QuestTracker.BANNER_FADE_OUT + " s from " + QuestTracker.BANNER_HOLD_UNTIL
                    + " s)");
            timed.update(0.25);
            note("AC5 alpha at 4.50 s = " + seconds(timed.getBannerAlpha()) + ", banner gone = "
                    + (timed.getBanner() == null));

            QuestFlags queue = new QuestFlags();
            QuestTracker queued = new QuestTracker(queue);
            queue.set(ZoneScene.SEEN_HILLOCK);
            queued.update(0);
            queued.update(1);
            queue.set("a1q5-ReceivedQuest");
            queued.update(0);
            note("AC5 queue: at 1 s into the first banner a second is asked for: banners shown = "
                    + queued.getBannersShown() + ", queued = " + queued.getQueued() + ", shown \""
                    + queued.getBanner().message() + "\"");
            queued.update(3.5);
            note("AC5 queue: at 4.5 s the first is over and the second starts: banners shown = "
                    + queued.getBannersShown() + ", queued = " + queued.getQueued() + ", shown \""
                    + queued.getBanner().name() + "\" / \"" + queued.getBanner().message() + "\", alpha "
                    + seconds(queued.getBannerAlpha()));

            QuestFlags many = new QuestFlags();
            QuestTracker full = new QuestTracker(many);
            many.set(ZoneScene.SEEN_HILLOCK);
            full.update(0);
            many.set("a1q5-ReceivedQuest");
            full.update(0);
            many.set("a1q4-SeenGlyphWall");
            full.update(0);
            many.set("a1q8-SeenNecromancer");
            full.update(0);
            many.set("a1q2-ReceivedQuest");
            full.update(0);
            java.util.List<String> waiting = new java.util.ArrayList<>();
            for (QuestTracker.Banner banner : full.getQueuedBanners()) {
                waiting.add(banner.name());
            }
            note("AC5 queue limit: one banner shown and four more asked for one by one: queued = " + full.getQueued()
                    + " (at most " + QuestTracker.MAX_QUEUED + ") " + waiting + "; Mercy Mission, the oldest waiting, was "
                    + "dropped = " + !waiting.contains("Mercy Mission"));
        }

        // AC6: a new tracker made on flags that already hold KilledHillock (a loaded game).
        private void loadedGame() {
            QuestFlags loaded = new QuestFlags();
            loaded.visited("1_1_1");
            loaded.set(ZoneScene.SEEN_HILLOCK);
            loaded.set(ZoneScene.KILLED_HILLOCK);
            QuestTracker fresh = new QuestTracker(loaded);
            for (int i = 0; i < 60; i++) {
                fresh.update(1 / 60.0);
            }
            note("AC6 loaded game: new tracker on flags " + loaded.getFlags() + ", one second of updates later:");
            noteTracker("AC6 loaded game", fresh);
        }
    }

    // AC7: four quests at once, stacked under the minimap.
    private static class QuestTrackerMany extends TrackerScript {
        @Override
        protected String name() {
            return "quest_tracker_many";
        }

        @Override
        protected void script() {
            then(1, () -> noteTracker("AC7 new game", tracker));
            then(40, () -> {
                flags.set(ZoneScene.SEEN_HILLOCK);
                flags.set("a1q5-ReceivedQuest");
                flags.set("a1q4-SeenGlyphWall");
                flags.set("a1q8-SeenNecromancer");
                note("AC7 four flags set in one update: a1q1-SeenHillock, a1q5-ReceivedQuest, a1q4-SeenGlyphWall, "
                        + "a1q8-SeenNecromancer");
            });
            then(1, () -> {
                for (String id : java.util.List.of("a1q1", "a1q5", "a1q4", "a1q8")) {
                    QuestLog.Quest quest = QuestLog.get().quest(id);
                    QuestLog.State state = quest.currentState(flags);
                    note("AC7 " + id + " \"" + quest.getName() + "\" Type " + quest.getType() + ", T:quest r"
                            + quest.getRow() + ", state Order " + state.order() + " (T:queststates r" + state.row() + ")");
                }
                noteTracker("AC7", tracker);
                noteDrawn("AC7 quest_tracker_5");
                java.util.List<java.awt.Rectangle> entries = zone.getHud().getTrackerEntries();
                boolean apart = true;
                for (int i = 0; i < entries.size(); i++) {
                    java.awt.Rectangle entry = entries.get(i);
                    note("AC7 entry " + (i + 1) + " text box x " + entry.x + "-" + (entry.x + entry.width - 1) + " (right edge "
                            + (entry.x + entry.width) + ", 1920 - Minimap.MARGIN = " + (1920 - Minimap.MARGIN) + "), rows "
                            + entry.y + "-" + (entry.y + entry.height - 1));
                    if (i > 0) {
                        java.awt.Rectangle above = entries.get(i - 1);
                        apart &= entry.y >= above.y + above.height;
                    }
                }
                note("AC7 entries do not overlap = " + apart + "; each name is drawn at " + Hud.TRACKER_NAME_SIZE
                        + " px over its objective lines at " + UiText.TEXT_SIZE + " px");
                java.util.List<String> waiting = new java.util.ArrayList<>();
                for (QuestTracker.Banner banner : tracker.getQueuedBanners()) {
                    waiting.add(banner.name());
                }
                note("AC7 banners: the first quest's shows, the other three wait in order " + waiting);
                for (QuestTracker.Line line : tracker.getLines()) {
                    int widest = 0;
                    for (String part : line.messageLines()) {
                        widest = Math.max(widest, UiText.width(part));
                    }
                    note("AC7 " + line.questId() + " message in " + line.messageLines().size() + " line(s), widest "
                            + widest + " px (<= " + QuestTracker.MESSAGE_WIDTH + " = "
                            + (widest <= QuestTracker.MESSAGE_WIDTH) + ")");
                }
                java.awt.Rectangle box = zone.getHud().getLastTrackerBox();
                note("AC7 tracker top row " + box.y + " (below 270 = " + (box.y >= 270) + "), bottom row "
                        + (box.y + box.height - 1) + " (above 760 = " + (box.y + box.height - 1 <= Hud.TRACKER_LOWEST)
                        + "); shadow included");
                FrameCapture.request("quest_tracker_5");
            });
        }
    }

    // Spec 026: zone exits. Steps run on every update, the loading screen's too (zone is null
    // then), so a shot can be taken during the transition. The other monsters of the Strand
    // are taken out and Hillock doesn't notice the player, so nothing walks into the shots.
    private abstract static class ExitScript implements CaptureScenario {
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
        private static final int WAIT_LIMIT = 1200;
        protected ExileGame game;
        protected ZoneScene zone;
        protected Player player;
        protected Hillock hillock;
        protected ZoneMap.Exit exit;
        // The instance cache's clock (milliseconds), moved by hand for the expiry check.
        protected long clock = 1_000_000;
        private final InstanceCache cache = new InstanceCache(() -> clock);
        private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
        private final java.util.List<Integer> waits = new java.util.ArrayList<>();
        private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
        private boolean started;
        private int index;
        private int waitLeft;
        private int waited;
        // Frame times while the mouse hovers or clicks an exit (AC7: none over 50 ms).
        protected boolean timingHover;
        protected final java.util.List<Double> hoverFrames = new java.util.ArrayList<>();

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            zone = game.getCurrentZone();
            if (!started) {
                if (zone == null || updatesInZone < 30) {
                    return;
                }
                started = true;
                this.game = game;
                player = game.getPlayer();
                FrameCapture.allowFrames(9000);
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillock = found;
                        found.noticeRange = 0;
                    }
                }
                exit = zone.getInstance().getMap().getExits().get(0);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("exits of " + zone.getArea().getId() + ": " + describeExits(zone));
                script();
            }
            if (timingHover) {
                hoverFrames.add(game.getLastFrameMillis());
            }
            if (waitLeft > 0) {
                waitLeft--;
                return;
            }
            if (index >= actions.size()) {
                game.stop();
                return;
            }
            java.util.function.BooleanSupplier condition = conditions.get(index);
            if (condition != null && !condition.getAsBoolean()) {
                if (++waited < WAIT_LIMIT) {
                    return;
                }
                note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
            }
            waited = 0;
            waitLeft = waits.get(index) - 1;
            actions.get(index++).run();
        }

        protected void then(int wait, Runnable step) {
            thenWhen(null, wait, step);
        }

        protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
            actions.add(step);
            waits.add(wait);
            conditions.add(condition);
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected static String describeExits(ZoneScene zone) {
            ZoneMap map = zone.getInstance().getMap();
            StringBuilder text = new StringBuilder();
            for (ZoneMap.Exit each : map.getExits()) {
                text.append(text.length() == 0 ? "" : "; ").append(each.getTiles().size()).append(" tiles around (")
                        .append(Math.round(each.getCentreX())).append(", ").append(Math.round(each.getCentreY()))
                        .append(") -> ").append(each.getTarget()).append(" \"").append(zone.exitLabel(each))
                        .append("\", lock ").append(each.getLock()).append(", no return ").append(each.isNoReturn())
                        .append(", open = ").append(zone.describeExitOpen(each));
            }
            return text.toString();
        }

        // Puts the player, stopped, on open ground about that far from the exit's nearest tile.
        protected void standFromExit(double distance) {
            ZoneMap map = zone.getInstance().getMap();
            for (double extra = 0; extra < 400; extra += 10) {
                for (int degrees = 0; degrees < 360; degrees += 10) {
                    double angle = Math.toRadians(180 + degrees);
                    double x = exit.getCentreX() + Math.cos(angle) * (distance + extra);
                    double y = exit.getCentreY() + Math.sin(angle) * (distance + extra);
                    double away = map.distanceTo(exit, x, y);
                    if (zone.isOpenGround(x, y) && Math.abs(away - distance) <= 20) {
                        player.placeAt(x, y);
                        player.stop();
                        paintGroundAround(zone, player);
                        note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from the exit's"
                                + " nearest tile", x, y, away));
                        return;
                    }
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from the exit");
        }

        // The mouse on a world point (the camera centred on the player first, as the zone does).
        protected void pointAtWorld(double x, double y) {
            zone.getCamera().centerOn(player.getFeetX(), player.getFeetY());
            game.getMouse().placeAt(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y));
        }

        protected void pointAtExit(ZoneMap.Exit which) {
            pointAtWorld(which.getCentreX(), which.getCentreY());
        }

        protected String exitDistance() {
            return String.format(java.util.Locale.ROOT, "%.1f",
                    zone.getInstance().getMap().distanceTo(exit, player.getFeetX(), player.getFeetY()));
        }

        protected String feet() {
            return Math.round(player.getFeetX()) + "," + Math.round(player.getFeetY());
        }

        // Kills Hillock through the player's hit path (it sets a1q1-KilledHillock).
        protected void killHillock() {
            zone.strike(hillock, Damage.physical(1e7));
        }

        protected void noteLabel(String label) {
            String text = zone.getLastExitLabel();
            note(label + ": exit label = " + (text == null ? "(none)" : text) + ", label box "
                    + (zone.getLastExitPromptBox() == null ? "none" : zone.getLastExitPromptBox().toString()
                    .replace("java.awt.Rectangle", "")) + ", mouse " + game.getMouse().getX() + ","
                    + game.getMouse().getY());
        }

        protected void noteHoverFrames() {
            note(frameTimeSummary("AC7 frames while hovering or clicking an exit", hoverFrames));
            note(frameLimits("AC7 hover/click", hoverFrames));
        }
    }

    // AC2, AC5: the Strand's gate with Hillock alive, then after his death.
    private static class ZoneExitGate extends ExitScript {
        private double beforeX;
        private double beforeY;
        private String distanceBefore;

        @Override
        protected String name() {
            return "zone_exit_gate";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("Hillock alive = " + !hillock.isDead() + ", flag " + ZoneScene.KILLED_HILLOCK + " = "
                        + game.getQuestFlags().has(ZoneScene.KILLED_HILLOCK));
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("AC2 hover");
                note("AC2 exit open = " + zone.describeExitOpen(exit));
                note("gate locked while Hillock alive = " + String.valueOf(zone.exitClosedReason(exit)).startsWith("locked"));
                FrameCapture.request("zone_exit_gate_label");
            });
            then(2, () -> {
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                note("AC5 click on the closed exit: area " + game.getCurrentAreaId() + ", feet " + feet());
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(30, () -> {
            });
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC5 33 updates after the click: moved = %b (%.1f px), feet %s,"
                        + " area %s (unchanged = %b), walking = %b, line \"%s\" (shown %d updates = 2 s)", moved > 0.5,
                        moved, feet(), game.getCurrentAreaId(), "1_1_1".equals(game.getCurrentAreaId()),
                        zone.getWalkTarget() != null, zone.getClosedLine(), ZoneScene.CLOSED_LINE_UPDATES));
                FrameCapture.request("zone_exit_gate");
            });
            thenWhen(() -> zone.getClosedLine() == null, 1, () -> note("the closed-gate line is gone again"));
            then(1, () -> {
                timingHover = false;
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                killHillock();
            });
            then(40, () -> note("AC5 Hillock killed: dead = " + hillock.isDead() + ", flag "
                    + ZoneScene.KILLED_HILLOCK + " = " + game.getQuestFlags().has(ZoneScene.KILLED_HILLOCK)
                    + "; gate locked = " + String.valueOf(zone.exitClosedReason(exit)).startsWith("locked")
                    + ", exit open = " + zone.describeExitOpen(exit) + ", gatekeeper's line \"" + zone.getOpenLine()
                    + "\" (shown " + ZoneScene.OPEN_LINE_UPDATES + " updates = 4 s)"));
            then(2, () -> {
                note("AC5 41 updates after the kill the line still shows: \"" + zone.getOpenLine() + "\"");
                FrameCapture.request("zone_exit_gate_open");
            });
            then(2, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                distanceBefore = exitDistance();
                note("AC5 click on the open exit: distance to the exit before = " + distanceBefore + " px, area "
                        + game.getCurrentAreaId());
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(25, () -> {
            });
            then(1, () -> {
                timingHover = false;
                if (zone == null) {
                    note("AC5 the player already reached the exit (loading)");
                    return;
                }
                note("AC5 28 updates after the click: distance to the exit after = " + exitDistance()
                        + " px (before " + distanceBefore + "), walking to the exit = " + (zone.getExitTarget() == exit)
                        + ", line \"" + zone.getOpenLine() + "\" left");
                noteHoverFrames();
            });
        }
    }

    // AC1: the exit's label with Hillock dead, and none once the mouse leaves it.
    private static class ZoneExitHover extends ExitScript {
        @Override
        protected String name() {
            return "zone_exit_hover";
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            // After the gatekeeper's line and the quest banner are over (zone_exit_gate shows them).
            thenWhen(() -> zone.getOpenLine() == null && zone.getQuestTracker().getBanner() == null
                    && zone.getQuestTracker().getQueued() == 0, 1, () -> {
                note("Hillock dead = " + hillock.isDead() + ", flag " + ZoneScene.KILLED_HILLOCK + " = "
                        + game.getQuestFlags().has(ZoneScene.KILLED_HILLOCK) + "; the gatekeeper's line and the quest"
                        + " banner are over");
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("AC1 hover");
                note("AC1 exit open = " + zone.describeExitOpen(exit));
                FrameCapture.request("zone_exit_hover");
            });
            then(2, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(2, () -> {
                timingHover = false;
                noteLabel("AC1 mouse moved off the exit");
                FrameCapture.request("zone_exit_hover_off");
                noteHoverFrames();
            });
        }
    }

    // AC3, AC4, AC6, AC7: through the open gate to the test map standing in for the town, its
    // two closed exits, then the Strand again through the instance cache.
    private static class ZoneExitTravel extends ExitScript {
        private AreaInstance strand;
        private java.util.List<MonsterPack> packsBefore;
        private boolean hillockDeadBefore;
        private boolean loadingShot;
        private int loadingUpdatesSeen;
        private final java.util.List<Double> afterArrival = new java.util.ArrayList<>();
        private boolean measuring;
        private ZoneMap.Exit leftExit;
        private ZoneMap.Exit rightExit;
        private double beforeX;
        private double beforeY;

        @Override
        protected String name() {
            return "zone_exit_travel";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (measuring) {
                afterArrival.add(game.getLastFrameMillis());
            }
            // The loading screen as it shows: one shot 10 updates in, and its updates counted.
            if (game != null && this.game != null && game.getCurrentZone() == null && strand != null) {
                Engine.LoadingScene loading = game.getLastLoadingScreen();
                loadingUpdatesSeen = Math.max(loadingUpdatesSeen, loading.getUpdates());
                if (!loadingShot && loading.getUpdates() == 10) {
                    loadingShot = true;
                    FrameCapture.request("zone_exit_loading");
                }
            }
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            then(1, () -> {
                strand = zone.getInstance();
                packsBefore = new java.util.ArrayList<>(strand.getPacks());
                hillockDeadBefore = hillock.isDead();
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("hover before the click");
                note("AC3 area before = " + game.getCurrentAreaId() + ", exit open = " + zone.describeExitOpen(exit)
                        + ", distance to the exit " + exitDistance() + " px");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> {
                timingHover = false;
                note("AC3 the player reached the exit tile: the loading screen shows (standing on it without a"
                        + " click loads nothing: the zone only travels for a clicked exit)");
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            thenWhen(() -> zone != null, 30, () -> {
                Engine.LoadingScene loading = game.getLastLoadingScreen();
                note("AC3 area after = " + game.getCurrentAreaId() + " (" + zone.getArea().getName() + ")");
                note("AC3 loading picture = " + (loading.getPictureName() == null ? "none" : loading.getPictureName()
                        + " (resources/poe/ui/loading/" + loading.getPictureName() + ".png, T:worldareas r4 LoadingScreens"
                        + " LionEyesWatch.dds)") + ", loading screen shown " + loadingUpdatesSeen + " updates (>= "
                        + ExileGame.LOADING_MIN_UPDATES + " = " + (loadingUpdatesSeen >= ExileGame.LOADING_MIN_UPDATES)
                        + "), shot zone_exit_loading taken at update 10 = " + loadingShot);
                note("exits of " + zone.getArea().getId() + ": " + describeExits(zone));
            });
            then(301, () -> {
                ZoneMap map = zone.getInstance().getMap();
                double[] entrance = map.entranceFrom("1_1_1");
                Engine.Camera camera = zone.getCamera();
                note(String.format(java.util.Locale.ROOT, "AC4 feet (%.0f, %.0f); the map's entrance from 1_1_1 is"
                                + " (%.0f, %.0f) (entrance.1_1_1=P, the spawn at tile 32,67), %.0f px away; walkable = %b (tile '%c', open"
                                + " ground %b); on screen at (%d, %d), camera at (%d, %d) on a %d x %d world (centred on him,"
                                + " held at the map's edges)", player.getFeetX(), player.getFeetY(), entrance[0], entrance[1],
                        Math.hypot(player.getFeetX() - entrance[0], player.getFeetY() - entrance[1]),
                        map.isWalkable(player.getFeetX(), player.getFeetY()) && zone.isOpenGround(player.getFeetX(),
                                player.getFeetY()), map.tileAt(player.getFeetX(), player.getFeetY()),
                        zone.isOpenGround(player.getFeetX(), player.getFeetY()), camera.toScreenX(player.getFeetX()),
                        camera.toScreenY(player.getFeetY()), camera.getX(), camera.getY(), map.getWorldWidth(),
                        map.getWorldHeight()));
                FrameCapture.request("zone_exit_arrived");
                measuring = true;
            });
            then(1, () -> {
                measuring = false;
                // The first is the frame before measuring started.
                java.util.List<Double> frames = afterArrival.subList(1, afterArrival.size());
                note(frameTimeSummary("AC7 300 updates after arrival", frames));
                note(frameLimits("AC7 after arrival", frames));
                java.util.List<ZoneMap.Exit> exits = zone.getInstance().getMap().getExits();
                leftExit = exits.get(0);
                rightExit = exits.get(exits.size() - 1);
                timingHover = true;
                pointAtExit(leftExit);
            });
            then(1, () -> {
                noteLabel("AC6 left exit hover");
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(20, () -> {
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 left exit (to %s): line \"%s\", moved %.1f px, area %s;"
                                + " no return = %b", leftExit.getTarget(), zone.getClosedLine(),
                        Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY), game.getCurrentAreaId(),
                        "no return".equals(zone.exitClosedReason(leftExit))));
                FrameCapture.request("zone_exit_town_left");
            });
            // Lioneye's Watch is wider than the screen: the player is put 300 px from the right
            // exit (The Coast) first, so it is on screen. That jump paints the new view's ground at
            // once (a test set-up, not play), so its frame is left out of the hover timing.
            then(2, () -> {
                timingHover = false;
                exit = rightExit;
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(rightExit);
            });
            then(1, () -> {
                noteLabel("AC6 right exit hover");
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(20, () -> {
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 right exit (to %s): line \"%s\", moved %.1f px, area %s"
                                + " (stays 1_1_town = %b)", rightExit.getTarget(), zone.getClosedLine(),
                        Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY), game.getCurrentAreaId(),
                        "1_1_town".equals(game.getCurrentAreaId())));
                FrameCapture.request("zone_exit_town_right");
                timingHover = false;
                noteHoverFrames();
            });
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != null && "1_1_1".equals(game.getCurrentAreaId()), 1, () -> {
                AreaInstance now = zone.getInstance();
                boolean hillockDead = false;
                for (Monster monster : now.getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillockDead = found.isDead();
                    }
                }
                note("AC6 travelTo(\"1_1_1\") within 10 minutes: same instance = " + (now == strand) + ", same pack list = "
                        + now.getPacks().equals(packsBefore) + " (" + now.getPacks().size() + " packs), Hillock dead = "
                        + hillockDead + " (before: " + hillockDeadBefore + ")");
            });
            then(1, () -> game.travelTo("1_1_town"));
            thenWhen(() -> zone != null && "1_1_town".equals(game.getCurrentAreaId()), 1, () -> {
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
                note("back in the town; the cache's clock moved on 11 minutes");
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != null && "1_1_1".equals(game.getCurrentAreaId()), 1, () -> {
                AreaInstance now = zone.getInstance();
                note("AC6 travelTo(\"1_1_1\") 11 minutes after leaving: same instance = " + (now == strand)
                        + ", Hillock dead in the new one = " + (now.getMonsters().stream()
                        .anyMatch(monster -> monster instanceof Hillock && monster.isDead())));
            });
        }
    }

    // Spec 035: Lioneye's Watch. Like the exit scenarios they start on the Strand (its monsters
    // gone but Hillock) and travel to the town.
    private abstract static class TownScript extends ExitScript {
        protected static final String TOWN = "1_1_town";
        protected static final String STRAND = "1_1_1";
        protected static final String[] MARKS = {"waypoint", "stash", "npc.nessa", "npc.bestel", "npc.tarkleigh"};
        private static final EquipmentSlot[] FLASKS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};

        // A place the map's settings give ("x,y", world pixels), or null.
        protected static double[] mark(ZoneMap map, String key) {
            String value = map.getSettings().getProperty(key);
            if (value == null || value.isBlank()) {
                return null;
            }
            String[] parts = value.split(",");
            return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
        }

        protected static double distance(double[] a, double[] b) {
            return Math.hypot(a[0] - b[0], a[1] - b[1]);
        }

        // "index: ms" of the frames slower than a limit.
        protected static String slowFrames(java.util.List<Double> millis, double limit) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < millis.size(); i++) {
                if (millis.get(i) > limit) {
                    text.append(text.length() == 0 ? "" : ", ").append(i).append(": ")
                            .append(String.format(java.util.Locale.ROOT, "%.1f", millis.get(i)));
                }
            }
            return text.length() == 0 ? "none" : text.toString();
        }

        protected static boolean walkable(char tile) {
            return tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
        }

        protected java.util.List<Item> flasks() {
            java.util.List<Item> list = new java.util.ArrayList<>();
            for (EquipmentSlot slot : FLASKS) {
                Item flask = player.getEquipment().get(slot);
                if (flask != null) {
                    list.add(flask);
                }
            }
            return list;
        }

        // Life, mana and every flask's charges with their maximum.
        protected String values() {
            StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "life %.1f / %d, mana %.1f / %d",
                    player.getLife(), player.getMaximumLife(), player.getMana(), player.getMaximumMana()));
            for (Item flask : flasks()) {
                text.append(String.format(java.util.Locale.ROOT, ", %s %.1f / %d charges", flask.getName(),
                        flask.getExactCharges(), flask.getBase().getMaxCharges()));
            }
            return text.toString();
        }

        protected boolean allFull() {
            boolean full = player.getLife() >= player.getMaximumLife() && player.getMana() >= player.getMaximumMana();
            for (Item flask : flasks()) {
                full &= flask.getExactCharges() >= flask.getBase().getMaxCharges();
            }
            return full;
        }

        // Life to 40%, mana to 30%, every flask down to one charge.
        protected void lowerValues() {
            player.takeDamage(player.getLife() - player.getMaximumLife() * 0.4);
            player.spendMana(player.getMana() - player.getMaximumMana() * 0.3);
            for (Item flask : flasks()) {
                flask.setCharges(1);
            }
        }

        protected ZoneMap.Exit exitTo(String areaId) {
            for (ZoneMap.Exit each : zone.getInstance().getMap().getExits()) {
                if (areaId.equals(each.getTarget())) {
                    return each;
                }
            }
            throw new IllegalStateException("No exit to " + areaId);
        }
    }

    // AC1-AC3: the whole town map (the ground as the game paints it, shrunk, beside the tile
    // grid) with the marks, its size, walkable share and connectedness, and the marks' relations.
    private static class TownMapOverview extends TownScript {
        private static final int SHRINK = 4;
        private static final int GRID_CELL = 4;
        private static final int GAP = 20;
        private static final int HEADER = 50;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(20, 20, 24);

        @Override
        protected String name() {
            return "town_map_overview";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 5, this::measure);
            then(1, this::picture);
        }

        private void measure() {
            ZoneMap map = zone.getInstance().getMap();
            int columns = map.getColumns();
            int rows = map.getRows();
            int walkableCount = 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    walkableCount += walkable(map.tileAtCell(column, row)) ? 1 : 0;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC2 map %s: %d x %d tiles of %d px (%d x %d world px); width 60-200 = %b,"
                            + " height 40-200 = %b; walkable %d of %d tiles = %.1f %% (20-70 = %b)", map.getName(), columns,
                    rows, map.getTileSize(), map.getWorldWidth(), map.getWorldHeight(), columns >= 60 && columns <= 200,
                    rows >= 40 && rows <= 200, walkableCount, columns * rows, 100.0 * walkableCount / (columns * rows),
                    walkableCount >= 0.2 * columns * rows && walkableCount <= 0.7 * columns * rows));

            // Every walkable tile reached from the spawn, through the four sides of each tile.
            boolean[][] reached = new boolean[rows][columns];
            java.util.ArrayDeque<java.awt.Point> open = new java.util.ArrayDeque<>();
            java.awt.Point spawn = new java.awt.Point((int) (map.getSpawnX() / map.getTileSize()),
                    (int) (map.getSpawnY() / map.getTileSize()));
            reached[spawn.y][spawn.x] = true;
            open.add(spawn);
            int reachedCount = 0;
            while (!open.isEmpty()) {
                java.awt.Point tile = open.poll();
                reachedCount++;
                int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] side : sides) {
                    int c = tile.x + side[0];
                    int r = tile.y + side[1];
                    if (c >= 0 && r >= 0 && c < columns && r < rows && !reached[r][c] && walkable(map.tileAtCell(c, r))) {
                        reached[r][c] = true;
                        open.add(new java.awt.Point(c, r));
                    }
                }
            }
            int stray = walkableCount - reachedCount;
            note(String.format(java.util.Locale.ROOT, "AC2 connected = %b: %d of %d walkable tiles reached from the spawn;"
                            + " stray pockets %d tiles = %.2f %% (under 2 %% = %b)", stray < 0.02 * walkableCount,
                    reachedCount, walkableCount, stray, 100.0 * stray / walkableCount, stray < 0.02 * walkableCount));

            double[] strand = map.entranceFrom(STRAND);
            ZoneMap.Exit coast = exitTo("1_1_2");
            ZoneMap.Exit back = exitTo(STRAND);
            double[] coastCentre = {coast.getCentreX(), coast.getCentreY()};
            note(placeLine(map, "spawn (P, entrance.1_1_1)", new double[]{map.getSpawnX(), map.getSpawnY()}));
            note(placeLine(map, "exit to The Coast (1_1_2), " + coast.getTiles().size() + " tiles, centre", coastCentre));
            note(placeLine(map, "exit to The Twilight Strand (1_1_1), " + back.getTiles().size() + " tiles, centre",
                    new double[]{back.getCentreX(), back.getCentreY()}));
            for (String key : MARKS) {
                double[] spot = mark(map, key);
                note(spot == null ? "AC2 " + key + " missing  <-- WRONG" : placeLine(map, key, spot));
            }

            // AC3: the relations read from the overlay.
            double farthest = 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    if (reached[row][column]) {
                        farthest = Math.max(farthest, Math.hypot((column + 0.5) * map.getTileSize() - strand[0],
                                (row + 0.5) * map.getTileSize() - strand[1]));
                    }
                }
            }
            double coastFromStrand = distance(coastCentre, strand);
            note(String.format(java.util.Locale.ROOT, "AC3 the Coast exit lies at the end away from the Strand entrance = %b"
                            + " (%.0f px from the entrance, %.0f %% of the farthest walkable tile's %.0f px; at least 75 %%;"
                            + " the Strand exit is %.0f px from it)", coastFromStrand >= 0.75 * farthest, coastFromStrand,
                    100 * coastFromStrand / farthest, farthest, Math.hypot(back.getCentreX() - strand[0],
                            back.getCentreY() - strand[1])));
            double[] nessa = mark(map, "npc.nessa");
            double[] bestel = mark(map, "npc.bestel");
            double[] tarkleigh = mark(map, "npc.tarkleigh");
            double[] waypoint = mark(map, "waypoint");
            note(String.format(java.util.Locale.ROOT, "AC3 Nessa's and Bestel's marks within 400 px = %b (%.0f px)",
                    distance(nessa, bestel) <= 400, distance(nessa, bestel)));
            note(String.format(java.util.Locale.ROOT, "AC3 Tarkleigh's mark nearer the Coast exit than Nessa's and Bestel's"
                            + " = %b (Tarkleigh %.0f px, Nessa %.0f px, Bestel %.0f px)",
                    distance(tarkleigh, coastCentre) < Math.min(distance(nessa, coastCentre), distance(bestel, coastCentre)),
                    distance(tarkleigh, coastCentre), distance(nessa, coastCentre), distance(bestel, coastCentre)));
            double strandToTarkleigh = distance(strand, tarkleigh);
            double along = ((waypoint[0] - strand[0]) * (tarkleigh[0] - strand[0])
                    + (waypoint[1] - strand[1]) * (tarkleigh[1] - strand[1])) / (strandToTarkleigh * strandToTarkleigh);
            note(String.format(java.util.Locale.ROOT, "AC3 the waypoint lies between the Strand entrance and Tarkleigh's"
                            + " mark = %b (nearer each of them than they are to each other: %.0f and %.0f px < %.0f px;"
                            + " %.2f of the way along the line between them)",
                    distance(waypoint, strand) < strandToTarkleigh && distance(waypoint, tarkleigh) < strandToTarkleigh,
                    distance(waypoint, strand), distance(waypoint, tarkleigh), strandToTarkleigh, along));
            note("AC2 the map's settings were read without error: exits " + describeExits(zone) + "; npcs made in the"
                    + " zone = " + zone.getNpcs().size() + " (from the npc.* marks), monsters = "
                    + zone.getInstance().countLivingMonsters());
        }

        // "<name> at (x, y), tile (c, r), inside = .., walkable = ..", or the nearest open
        // ground with its distance when the spot itself is not walkable.
        private String placeLine(ZoneMap map, String name, double[] spot) {
            boolean inside = spot[0] >= 0 && spot[1] >= 0 && spot[0] < map.getWorldWidth() && spot[1] < map.getWorldHeight();
            boolean onFloor = map.isWalkable(spot[0], spot[1]);
            String line = String.format(java.util.Locale.ROOT, "AC2 %s at (%.0f, %.0f), tile (%d, %d), inside = %b,"
                            + " walkable = %b, open ground for the body = %b", name, spot[0], spot[1],
                    (int) (spot[0] / map.getTileSize()), (int) (spot[1] / map.getTileSize()), inside, onFloor,
                    zone.isOpenGround(spot[0], spot[1]));
            if (onFloor) {
                return line;
            }
            double best = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                best = Math.min(best, Math.hypot(map.centerX(tile) - spot[0], map.centerY(tile) - spot[1]));
            }
            return line + String.format(java.util.Locale.ROOT, "; nearest open ground %.0f px away", best);
        }

        // The ground painted whole (on this thread), shrunk 4 times, and the tile grid beside it.
        private void picture() {
            ZoneMap map = zone.getInstance().getMap();
            Terrain terrain = Terrain.load(map);
            long start = System.nanoTime();
            java.awt.image.BufferedImage world = new java.awt.image.BufferedImage(map.getWorldWidth(), map.getWorldHeight(),
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D worldGraphics = world.createGraphics();
            Engine.Canvas worldCanvas = new Engine.Canvas(worldGraphics);
            Engine.Camera camera = new Engine.Camera();
            Terrain.paintOnCallingThread = true;
            try {
                for (int y = 0; y < map.getWorldHeight(); y += Engine.Config.GAME_HEIGHT) {
                    for (int x = 0; x < map.getWorldWidth(); x += Engine.Config.GAME_WIDTH) {
                        camera.centerOn(x + Engine.Config.GAME_WIDTH / 2.0, y + Engine.Config.GAME_HEIGHT / 2.0);
                        terrain.draw(worldCanvas, camera);
                    }
                }
            } finally {
                Terrain.paintOnCallingThread = false;
            }
            worldGraphics.dispose();
            note(String.format(java.util.Locale.ROOT, "the whole ground painted for the picture in %.0f ms (this scenario"
                    + " only, not in play)", (System.nanoTime() - start) / 1e6));

            int groundWidth = map.getWorldWidth() / SHRINK;
            int groundHeight = map.getWorldHeight() / SHRINK;
            int gridWidth = map.getColumns() * GRID_CELL;
            int gridHeight = map.getRows() * GRID_CELL;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(groundWidth + GAP + gridWidth + GAP,
                    HEADER + Math.max(groundHeight, gridHeight) + GAP, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(22);
            canvas.drawString(10, 32, "Lioneye's Watch: the ground as painted (1/4 size)", java.awt.Color.WHITE);
            canvas.drawString(groundWidth + GAP, 32, "Tiles: floor, rock, water, exits, spawn", java.awt.Color.WHITE);
            graphics.drawImage(world, 0, HEADER, groundWidth, groundHeight, null);

            int left = groundWidth + GAP;
            for (int row = 0; row < map.getRows(); row++) {
                for (int column = 0; column < map.getColumns(); column++) {
                    char tile = map.tileAtCell(column, row);
                    java.awt.Color colour = switch (tile) {
                        case ZoneMap.FLOOR -> new java.awt.Color(200, 185, 150);
                        case ZoneMap.ROCK -> new java.awt.Color(90, 85, 80);
                        case ZoneMap.EXIT -> new java.awt.Color(255, 140, 0);
                        case ZoneMap.SPAWN -> new java.awt.Color(0, 255, 0);
                        default -> new java.awt.Color(40, 70, 110);
                    };
                    canvas.drawRectangle(left + column * GRID_CELL, HEADER + row * GRID_CELL, GRID_CELL, GRID_CELL, colour);
                }
            }
            // The marks on both halves.
            canvas.setFontSize(16);
            java.util.List<Object[]> marks = new java.util.ArrayList<>();
            marks.add(new Object[]{"Strand exit", new double[]{exitTo(STRAND).getCentreX(), exitTo(STRAND).getCentreY()}});
            marks.add(new Object[]{"Coast exit", new double[]{exitTo("1_1_2").getCentreX(), exitTo("1_1_2").getCentreY()}});
            marks.add(new Object[]{"arrival", map.entranceFrom(STRAND)});
            for (String key : MARKS) {
                marks.add(new Object[]{key.replace("npc.", ""), mark(map, key)});
            }
            double gridScale = (double) GRID_CELL / map.getTileSize();
            for (Object[] each : marks) {
                String label = (String) each[0];
                double[] spot = (double[]) each[1];
                int[][] places = {{(int) (spot[0] / SHRINK), HEADER + (int) (spot[1] / SHRINK)},
                        {left + (int) (spot[0] * gridScale), HEADER + (int) (spot[1] * gridScale)}};
                // The Strand exit and the arrival point are close: that one label goes under its dot.
                int textDrop = label.equals("Strand exit") ? 22 : -7;
                for (int[] place : places) {
                    canvas.drawCircle(place[0] - 5, place[1] - 5, 10, java.awt.Color.RED);
                    canvas.drawString(place[0] + 7, place[1] + textDrop + 1, label, java.awt.Color.BLACK);
                    canvas.drawString(place[0] + 6, place[1] + textDrop, label, java.awt.Color.WHITE);
                }
            }
            graphics.dispose();
            FrameCapture.save("town_map_overview", picture);
            note("AC1 town_map_overview.png: left the ground at 1/4 size, right the tiles at " + GRID_CELL + " px each;"
                    + " red dots are the exits, the arrival point and the marks");
        }
    }

    // AC4, AC8: from the Strand through its gate (Hillock dead) to the town's arrival point,
    // then a walk towards The Coast; the frame times of the loading and of the walk.
    private static class TownArrival extends TownScript {
        private static final int WALK_SAMPLE = 300;
        private final java.util.List<Double> loadingFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> walkFrames = new java.util.ArrayList<>();
        private boolean timingLoad;
        private boolean timingWalk;
        private int readyAt = -1;
        private double startX;
        private double startY;

        @Override
        protected String name() {
            return "town_arrival";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (timingLoad) {
                loadingFrames.add(game.getLastFrameMillis());
                if (readyAt < 0 && game.getCurrentZone() != null && TOWN.equals(game.getCurrentAreaId())) {
                    readyAt = loadingFrames.size() - 1;
                }
            }
            if (timingWalk) {
                walkFrames.add(game.getLastFrameMillis());
            }
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            then(1, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                note("in " + game.getCurrentAreaId() + ", Hillock dead = " + hillock.isDead() + "; click on the gate ("
                        + zone.exitLabel(exit) + ")");
                timingLoad = true;
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null, 30, () -> {
            });
            then(1, () -> {
                timingLoad = false;
                note(frameTimeSummary("AC8 game-thread frames from the click to 30 updates in the town (loading included)",
                        loadingFrames));
                note("AC8 loading frames over 30 ms (index from the click): " + slowFrames(loadingFrames, 30)
                        + "; the zone was ready at index " + readyAt);
                double slowest = loadingFrames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC8 loading the town: slowest game-thread frame %.2f ms (under"
                        + " 100 = %b)", slowest, slowest < 100));
                ZoneMap map = zone.getInstance().getMap();
                double[] entrance = map.entranceFrom(STRAND);
                Engine.Camera camera = zone.getCamera();
                AreaDefinition area = zone.getArea();
                note(String.format(java.util.Locale.ROOT, "AC4 area id %s, name \"%s\", level %d, town = %b, map %s",
                        area.getId(), area.getName(), area.getLevel(), area.isTown(), map.getName()));
                note(String.format(java.util.Locale.ROOT, "AC4 feet (%.0f, %.0f), the entrance from 1_1_1 (%.0f, %.0f) is %.0f px"
                                + " away; walkable = %b (tile '%c'), open ground = %b; on screen at (%d, %d) of %d x %d,"
                                + " camera (%d, %d) on a %d x %d world", player.getFeetX(), player.getFeetY(), entrance[0],
                        entrance[1], Math.hypot(player.getFeetX() - entrance[0], player.getFeetY() - entrance[1]),
                        map.isWalkable(player.getFeetX(), player.getFeetY()), map.tileAt(player.getFeetX(), player.getFeetY()),
                        zone.isOpenGround(player.getFeetX(), player.getFeetY()), camera.toScreenX(player.getFeetX()),
                        camera.toScreenY(player.getFeetY()), Engine.Config.GAME_WIDTH, Engine.Config.GAME_HEIGHT,
                        camera.getX(), camera.getY(), map.getWorldWidth(), map.getWorldHeight()));
                int offX = camera.toScreenX(player.getFeetX()) - Engine.Config.GAME_WIDTH / 2;
                int offY = camera.toScreenY(player.getFeetY()) - Engine.Config.GAME_HEIGHT / 2;
                note(String.format(java.util.Locale.ROOT, "AC4 arrival tile %d,%d; feet %d, %d px from the screen's"
                                + " centre (centred = %b)", (int) (player.getFeetX() / map.getTileSize()),
                        (int) (player.getFeetY() / map.getTileSize()), offX, offY,
                        Math.abs(offX) <= 2 && Math.abs(offY) <= 2));
                note("AC4 " + QuestFlags.visitedFlag(TOWN) + " = " + game.getQuestFlags().has(QuestFlags.visitedFlag(TOWN))
                        + ", monsters = " + zone.getInstance().getMonsters().size() + ", packs = "
                        + zone.getInstance().getPacks().size() + ", music = " + map.getSettings().getProperty("music")
                        + " (T:music r5; logged only, no sound yet)");
                FrameCapture.request("town_arrival");
            });
            then(2, () -> {
                noteExplored(game, zone, "AC8 minimap in town");
                // About 600 px from the arrival towards the Coast exit, clicked on the ground.
                ZoneMap.Exit coast = exitTo("1_1_2");
                double dx = coast.getCentreX() - player.getFeetX();
                double dy = coast.getCentreY() - player.getFeetY();
                double length = Math.hypot(dx, dy);
                startX = player.getFeetX();
                startY = player.getFeetY();
                pointAtWorld(startX + dx / length * 600, startY + dy / length * 600);
                timingWalk = true;
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone.getWalkTarget() == null || walkFrames.size() >= 200, 1, () -> {
                note(String.format(java.util.Locale.ROOT, "walked %.0f px towards the Coast exit in %d updates, feet %s,"
                                + " walkable = %b", Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY),
                        walkFrames.size(), feet(), zone.getInstance().getMap().isWalkable(player.getFeetX(),
                                player.getFeetY())));
                FrameCapture.request("town_arrival_walk");
                // On across the town to the waypoint's place, for the rest of the sample.
                double[] waypoint = mark(zone.getInstance().getMap(), "waypoint");
                zone.walkTo(waypoint[0], waypoint[1]);
            });
            thenWhen(() -> walkFrames.size() >= WALK_SAMPLE, 1, () -> {
                timingWalk = false;
                java.util.List<Double> sample = walkFrames.subList(0, WALK_SAMPLE);
                note(frameTimeSummary("AC8 " + WALK_SAMPLE + " updates walking across the town", sample));
                note("AC8 walk frames over 30 ms: " + slowFrames(sample, 30));
                note(frameLimits("AC8 walking in town", sample));
                note("after the walk: feet " + feet() + ", " + Math.round(Math.hypot(player.getFeetX() - startX,
                        player.getFeetY() - startY)) + " px from the arrival point");
                noteExplored(game, zone, "AC8 minimap after the walk");
            });
        }
    }

    // AC5-AC7: the refill on entering the town (twice, same instance), skills refused in the
    // town and allowed on the Strand, and the town's two exits. The testing kit: Heavy Strike
    // on the skill bar (Q) and three flasks.
    private static class TownRules extends TownScript {
        private AreaInstance town;
        private double manaBefore;
        private int refusedBefore;
        private int swingsBefore;
        private int effectsBefore;
        private double beforeX;
        private double beforeY;

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        @Override
        protected String name() {
            return "town_rules";
        }

        private int effects() {
            SkillEffects effects = zone.getEffects();
            return effects.countProjectiles() + effects.countBursts() + effects.countWaves() + effects.countBalls()
                    + effects.countStrikeMarks();
        }

        private String skillOnQ() {
            Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
            return skill == null ? "none" : skill.getGem().getName() + " (key "
                    + player.getSkillBar().getKeyName(0) + ")";
        }

        @Override
        protected void script() {
            then(1, () -> {
                lowerValues();
                note("AC5 on the Strand, lowered: " + values() + "; all full = " + allFull());
                game.travelTo(TOWN);
            });
            // (Each step's wait comes after it.) The lowered life may have stunned the player:
            // the test starts once he can act.
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()) && player.canAct(), 10, () -> {
            });
            then(40, () -> {
                town = zone.getInstance();
                note("AC5 entered " + zone.getArea().getName() + ": " + values() + "; all at their maximum = " + allFull());
                note("monsters = " + town.getMonsters().size() + "; skill on the bar: " + skillOnQ());
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(30, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> castTestEnd("AC6 skill key Q held 40 updates in town", "town"));
            // The left mouse button is the game's attack button (the skill bar has keys only):
            // Shift + left click attacks in place.
            then(20, () -> {
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, true);
                game.getMouse().placeAt(1100, 450);
                game.getMouse().setLeftPressed(true);
            });
            then(30, () -> {
                game.getMouse().setLeftPressed(false);
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, false);
            });
            then(1, () -> castTestEnd("AC6 Shift + left click (the mouse's attack) held 20 updates in town", "town"));
            then(3, () -> {
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                pointAtWorld(beforeX + 250, beforeY - 120);
                note("click on open ground at (" + Math.round(beforeX + 250) + ", " + Math.round(beforeY - 120)
                        + "): walkable = " + zone.getInstance().getMap().isWalkable(beforeX + 250, beforeY - 120));
                game.getMouse().setLeftPressed(true);
            });
            then(60, () -> game.getMouse().setLeftPressed(false));
            then(5, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC6 a click on open ground in town: moved = %b (%.0f px)",
                        moved > 20, moved));
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(2, () -> {
                note("town_rules.png: Q held in town, " + zone.getRefusedInTown() + " refused uses so far, skill effects "
                        + effects() + ", player state " + player.getState() + ", mana " + Math.round(player.getMana())
                        + " / " + player.getMaximumMana());
                FrameCapture.request("town_rules");
            });
            then(1, () -> {
                pressKey(game, java.awt.event.KeyEvent.VK_Q, false);
                game.travelTo(STRAND);
            });
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()) && player.canAct(), 10, () -> {
            });
            then(40, () -> {
                // Mana back to full first (test set-up), so a use shows how much it took.
                player.refillInTown();
                castTestStart();
                note("on the Strand: skill on the bar: " + skillOnQ() + ", " + values());
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(30, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> castTestEnd("AC6 skill key Q held 40 updates on the Strand", "strand"));
            then(20, () -> {
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, true);
                game.getMouse().placeAt(1100, 450);
                game.getMouse().setLeftPressed(true);
            });
            then(30, () -> {
                game.getMouse().setLeftPressed(false);
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, false);
            });
            then(1, () -> castTestEnd("AC6 Shift + left click held 20 updates on the Strand", "strand"));
            then(1, () -> {
                lowerValues();
                note("AC5 on the Strand again, lowered: " + values() + "; all full = " + allFull());
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> {
                note("AC5 back in town: same instance = " + (zone.getInstance() == town) + "; " + values()
                        + "; all at their maximum = " + allFull());
                exit = exitTo("1_1_2");
                standFromExit(300);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Coast exit hover");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            // The shots wait a second after the click (the closed line stays two), so the FPS
            // counter no longer counts the scenario's jump next to the exit.
            then(60, () -> note("AC7 click on the Coast exit: line \"" + zone.getClosedLine() + "\", area "
                    + game.getCurrentAreaId() + " (stays 1_1_town = " + TOWN.equals(game.getCurrentAreaId()) + ")"));
            // The click walked him on, so the camera moved: the mouse goes back over the exit,
            // and the shot shows its label together with the "(not built yet)" line.
            then(2, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Coast exit hovered for the shot, line \"" + zone.getClosedLine() + "\"");
                FrameCapture.request("town_rules_coast_exit");
            });
            then(1, () -> {
                exit = exitTo(STRAND);
                standFromExit(300);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Strand exit hover");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(60, () -> note("AC7 click on the Strand exit: line \"" + zone.getClosedLine() + "\", area "
                    + game.getCurrentAreaId() + ", no return = " + ("no return".equals(zone.exitClosedReason(exit))
                    && TOWN.equals(game.getCurrentAreaId()))));
            then(2, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Strand exit hovered for the shot, line \"" + zone.getClosedLine() + "\"");
                FrameCapture.request("town_rules_strand_exit");
            });
        }

        private void castTestStart() {
            note("before the test: player state " + player.getState() + ", can act = " + player.canAct() + ", feet " + feet()
                    + ", walking = " + (zone.getWalkTarget() != null));
            manaBefore = player.getMana();
            refusedBefore = zone.getRefusedInTown();
            swingsBefore = zone.getSwingCount();
            effectsBefore = effects();
        }

        private void castTestEnd(String label, String where) {
            int refused = zone.getRefusedInTown() - refusedBefore;
            boolean used = player.getMana() < manaBefore || zone.getSwingCount() > swingsBefore;
            note(String.format(java.util.Locale.ROOT, "%s: skill use in %s = %s (refused updates %d); mana %.1f -> %.1f"
                            + " (unchanged = %b); plain swings %d; skill effects %d -> %d (none added = %b)", label, where,
                    used ? "allowed" : refused > 0 ? "refused" : "nothing happened", refused, manaBefore, player.getMana(),
                    player.getMana() == manaBefore, zone.getSwingCount() - swingsBefore, effectsBefore, effects(),
                    effects() <= effectsBefore));
        }
    }

    // Spec 036: Nessa, Tarkleigh and Bestel in Lioneye's Watch. Like the town scenarios they
    // start on the Strand and travel to the town.
    private abstract static class TownNpcScript extends TownScript {
        protected static final String NESSA = "Metadata/NPC/Act1/Nessa";
        protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
        protected static final String BESTEL = "Metadata/NPC/Act1/Bestel";
        // Each NPC's id and the map's mark it stands on (T:npcs r1, r0, r2).
        protected static final String[][] PEOPLE = {{TARKLEIGH, "npc.tarkleigh"}, {NESSA, "npc.nessa"},
                {BESTEL, "npc.bestel"}};
        // The zone's name, monster count and FPS lines under the minimap (screen pixels, with a
        // margin): an NPC label there is not drawn.
        private static final int CORNER_LEFT = 1380;
        private static final int CORNER_BOTTOM = 430;
        // Frame times being gathered (null: not gathering).
        protected java.util.List<Double> gathering;
        // Updates counted by the script (for "opened after n updates").
        protected int updates;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            updates++;
            if (gathering != null) {
                gathering.add(game.getLastFrameMillis());
            }
            super.update(game, updatesInZone);
        }

        protected Npc npc(String id) {
            for (Npc npc : zone.getNpcs()) {
                if (npc.getId().equals(id)) {
                    return npc;
                }
            }
            throw new IllegalStateException("No NPC " + id + " in " + game.getCurrentAreaId());
        }

        protected String npcIds() {
            StringBuilder text = new StringBuilder();
            for (Npc npc : zone.getNpcs()) {
                text.append(text.length() == 0 ? "" : ", ").append(npc.getName()).append(" (").append(npc.getId())
                        .append(')');
            }
            return text.toString();
        }

        // Puts the player, stopped, on the open ground nearest a point.
        protected void placeNear(double x, double y) {
            for (int distance = 0; distance <= 400; distance += 10) {
                for (int degrees = 0; degrees < 360; degrees += 15) {
                    double px = x + Math.cos(Math.toRadians(degrees)) * distance;
                    double py = y + Math.sin(Math.toRadians(degrees)) * distance;
                    if (zone.isOpenGround(px, py)) {
                        placePlayer(px, py);
                        return;
                    }
                }
            }
            throw new IllegalStateException("No open ground near " + Math.round(x) + ", " + Math.round(y));
        }

        protected void placePlayer(double x, double y) {
            player.placeAt(x, y);
            player.stop();
            zone.walkTo(x, y);
            paintGroundAround(zone, player);
        }

        // Puts the player on open ground about that far left or right of the NPC (so both are on
        // the screen), from where his route reaches the NPC's talking range, and where the NPC's
        // name label is on the screen clear of the zone's name lines in the top right corner
        // (a label there is left out, ZoneScene.draw).
        protected void standFrom(Npc npc, double distance) {
            // Left and right first, then turning up and down from them in 5 degree steps.
            java.util.List<Double> angles = new java.util.ArrayList<>();
            for (int turn = 0; turn <= 60; turn += 5) {
                angles.addAll(java.util.List.of(180.0 + turn, 180.0 - turn, (double) turn, 360.0 - turn));
            }
            for (double degrees : angles) {
                double x = npc.getFeetX() + Math.cos(Math.toRadians(degrees)) * distance;
                double y = npc.getFeetY() + Math.sin(Math.toRadians(degrees)) * distance;
                if (!zone.isOpenGround(x, y) || zone.routeShortfall(x, y, npc.getFeetX(), npc.getFeetY())
                        > ZoneScene.TALK_RANGE) {
                    continue;
                }
                placePlayer(x, y);
                Engine.Camera camera = zone.getCamera();
                java.awt.Rectangle label = npc.labelBounds();
                int left = camera.toScreenX(label.x);
                int top = camera.toScreenY(label.y);
                boolean shown = left >= 0 && top >= 0 && left + label.width <= Engine.Config.GAME_WIDTH
                        && !(left + label.width > CORNER_LEFT && top < CORNER_BOTTOM);
                if (shown) {
                    note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from %s; the NPC's"
                            + " label on the screen at (%d, %d)", x, y, zone.distanceTo(npc), npc.getName(), left, top));
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from " + npc.getName());
        }

        // The middle of a standing NPC's body on the screen (the camera on the player).
        protected void pointAtNpc(Npc npc) {
            pointAtWorld(npc.getFeetX(), npc.getFeetY() - npc.getHeadHeight() / 2.0);
        }

        protected void click() {
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
        }

        protected String hovered() {
            Npc under = zone.npcAt(game.getMouse().getX(), game.getMouse().getY());
            return under == null ? "none" : under.getName();
        }

        // The option names of the open list, Goodbye included.
        protected String options() {
            NpcTalkPanel.OptionList list = zone.getTalkPanel().getList();
            if (list == null) {
                return "(no list)";
            }
            StringBuilder text = new StringBuilder();
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                text.append(text.length() == 0 ? "" : ", ").append(row.getLabel());
            }
            return text.toString();
        }

        protected int gemCount() {
            int count = 0;
            for (Inventory.Placed placed : player.getInventory().getItems()) {
                if (placed.item().getKind() == Item.Kind.GEM) {
                    count++;
                }
            }
            return count;
        }

        protected String journal() {
            QuestLog.Quest quest = QuestLog.get().quest("a1q1");
            QuestLog.State state = quest.currentState(game.getQuestFlags());
            return state == null ? "a1q1 not started" : "a1q1 journal T:queststates r" + state.row() + " \"" + state.text()
                    + "\" (message \"" + state.message() + "\", complete = " + quest.isComplete(game.getQuestFlags()) + ")";
        }

        // The rows of the NPC's list the data shows now (NpcTalk, without opening the window).
        protected String dataOptions(String id) {
            return game.visibleOptionTitles(id).toString();
        }
    }

    // AC1, AC2, AC8, AC9: the three NPCs placed from the town's marks, two shots, the frame
    // times with all three on screen, and a second visit on the same instance.
    private static class TownNpcsPlaced extends TownNpcScript {
        private final java.util.List<Double> buildFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> sample = new java.util.ArrayList<>();
        private AreaInstance town;
        private final java.util.Map<String, double[]> placed = new java.util.HashMap<>();
        private final java.util.Map<String, Npc> firstVisit = new java.util.HashMap<>();

        @Override
        protected String name() {
            return "town_npcs_placed";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("AC1 npcs in strand = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                gathering = buildFrames;
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            });
            then(1, () -> {
                gathering = null;
                double slowest = buildFrames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC9 building the town with its NPCs: %d game-thread frames from"
                                + " travelTo to 30 updates in, slowest %.2f ms (under 100 = %b); over 30 ms: %s",
                        buildFrames.size(), slowest, slowest < 100, slowFrames(buildFrames, 30)));
                town = zone.getInstance();
                ZoneMap map = town.getMap();
                double[] arrival = {player.getFeetX(), player.getFeetY()};
                note("AC1 npcs in town = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                for (String[] person : PEOPLE) {
                    Npc npc = npc(person[0]);
                    double[] mark = mark(map, person[1]);
                    double moved = Math.hypot(npc.getFeetX() - mark[0], npc.getFeetY() - mark[1]);
                    double shortfall = zone.routeShortfall(arrival[0], arrival[1], npc.getFeetX(), npc.getFeetY());
                    placed.put(person[0], new double[]{npc.getFeetX(), npc.getFeetY()});
                    firstVisit.put(person[0], npc);
                    java.awt.Rectangle label = npc.labelBounds();
                    int headTop = (int) Math.round(npc.getFeetY()) - npc.getHeadHeight();
                    note(String.format(java.util.Locale.ROOT, "AC1 %s: id %s, name \"%s\", mark %s (%.0f, %.0f), placed"
                                    + " (%.0f, %.0f), distance moved %.0f px (at most 100 = %b), walkable = %b (tile '%c', open"
                                    + " ground for the body %b), usesPlaceholder = %b; reachable = %b from the arrival point"
                                    + " (%.0f, %.0f): the route ends %.0f px from the feet (talking range %.0f)",
                            npc.getName(), npc.getId(), npc.getName(), person[1], mark[0], mark[1], npc.getFeetX(),
                            npc.getFeetY(), moved, moved <= 100, map.isWalkable(npc.getFeetX(), npc.getFeetY())
                                    && zone.isOpenGround(npc.getFeetX(), npc.getFeetY()),
                            map.tileAt(npc.getFeetX(), npc.getFeetY()), zone.isOpenGround(npc.getFeetX(), npc.getFeetY()),
                            npc.usesPlaceholder(), shortfall <= ZoneScene.TALK_RANGE, arrival[0], arrival[1], shortfall,
                            ZoneScene.TALK_RANGE));
                    note(String.format(java.util.Locale.ROOT, "AC2 %s: figure %s (own sheet %s), %d px from feet to head,"
                                    + " reach %.0f left / %.0f right; label \"%s\" y %d to %d, head top y %d: label above the"
                                    + " head and clear of the sprite = %b", npc.getName(),
                            npc.usesPlaceholder() ? "placeholder" : "own", NpcSprite.pathFor(npc.getId()),
                            npc.getHeadHeight(), npc.getReachLeft(), npc.getReachRight(), npc.getName(), label.y,
                            label.y + label.height, headTop, label.y + label.height <= headTop));
                }
                Npc nessa = npc(NESSA);
                Npc bestel = npc(BESTEL);
                Npc tarkleigh = npc(TARKLEIGH);
                double together = Math.hypot(nessa.getFeetX() - bestel.getFeetX(), nessa.getFeetY() - bestel.getFeetY());
                note(String.format(java.util.Locale.ROOT, "AC2 distance Nessa-Bestel = %.0f px (under 400 = %b);"
                                + " Tarkleigh-Nessa %.0f px, Tarkleigh-Bestel %.0f px (apart)", together, together < 400,
                        Math.hypot(tarkleigh.getFeetX() - nessa.getFeetX(), tarkleigh.getFeetY() - nessa.getFeetY()),
                        Math.hypot(tarkleigh.getFeetX() - bestel.getFeetX(), tarkleigh.getFeetY() - bestel.getFeetY())));
                // The camera on Nessa and Bestel: the player below the middle of the two.
                placeNear((nessa.getFeetX() + bestel.getFeetX()) / 2, Math.max(nessa.getFeetY(), bestel.getFeetY()) + 260);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(10, () -> {
                note("town_npcs_placed.png: player at " + feet() + ", camera (" + zone.getCamera().getX() + ", "
                        + zone.getCamera().getY() + "); Nessa on screen at " + onScreen(npc(NESSA)) + ", Bestel at "
                        + onScreen(npc(BESTEL)));
                FrameCapture.request("town_npcs_placed");
            });
            then(2, () -> {
                Npc tarkleigh = npc(TARKLEIGH);
                placeNear(tarkleigh.getFeetX() - 220, tarkleigh.getFeetY() + 200);
            });
            then(10, () -> {
                note("town_npcs_tarkleigh.png: player at " + feet() + "; Tarkleigh on screen at " + onScreen(npc(TARKLEIGH))
                        + ", Nessa at " + onScreen(npc(NESSA)) + ", Bestel at " + onScreen(npc(BESTEL)));
                FrameCapture.request("town_npcs_tarkleigh");
            });
            // AC9: the three on screen together (the player between Bestel and Tarkleigh).
            then(2, () -> {
                Npc nessa = npc(NESSA);
                Npc tarkleigh = npc(TARKLEIGH);
                placeNear((nessa.getFeetX() + tarkleigh.getFeetX()) / 2, (nessa.getFeetY() + tarkleigh.getFeetY()) / 2 + 150);
            });
            then(10, () -> {
                note("AC9 player at " + feet() + "; on screen: Nessa " + onScreen(npc(NESSA)) + ", Bestel "
                        + onScreen(npc(BESTEL)) + ", Tarkleigh " + onScreen(npc(TARKLEIGH)));
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC9 300 updates with the three NPCs on screen", frames));
                note(frameLimits("AC9 three NPCs on screen", frames));
                FrameCapture.request("town_npcs_all_three");
            });
            // AC8: away to the Strand (the town's Strand exit never leads back: the debug hook,
            // as town_rules does) and back.
            then(2, () -> game.travelTo(STRAND));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 10, () -> {
                note("AC8 on the Strand again: npcs in strand = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> {
                boolean samePlaces = true;
                boolean samePeople = true;
                for (String[] person : PEOPLE) {
                    Npc npc = npc(person[0]);
                    double[] before = placed.get(person[0]);
                    samePlaces &= npc.getFeetX() == before[0] && npc.getFeetY() == before[1];
                    samePeople &= npc == firstVisit.get(person[0]);
                }
                note("AC8 back in town: same instance = " + (zone.getInstance() == town) + ", npcs in town = "
                        + zone.getNpcs().size() + " (" + npcIds() + "), the same three NPCs = " + samePeople
                        + ", same positions = " + samePlaces);
            });
        }

        private String onScreen(Npc npc) {
            Engine.Camera camera = zone.getCamera();
            int x = camera.toScreenX(npc.getFeetX());
            int y = camera.toScreenY(npc.getFeetY());
            boolean inside = x >= 0 && x < Engine.Config.GAME_WIDTH && y - npc.getHeadHeight() >= 0
                    && y < Engine.Config.GAME_HEIGHT;
            return "(" + x + ", " + y + ") inside = " + inside;
        }
    }

    // AC3-AC5: a click on each NPC from 600 px walks the player up and opens the NPC's list;
    // the town's rules while talking (no skill use, the click talks, the ground still walks).
    // The testing kit: Heavy Strike on the skill bar (Q).
    private static class TownNpcTalk extends TownNpcScript {
        private static final int OPEN_LIMIT = 600;
        private int clickedAt;
        private double manaBefore;
        private int refusedBefore;
        private int swingsBefore;
        private double beforeX;
        private double beforeY;

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        @Override
        protected String name() {
            return "town_npc_talk";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note("in "
                    + zone.getArea().getName() + ", npcs " + npcIds() + "; talking range " + ZoneScene.TALK_RANGE + " px"));
            talkTo(TARKLEIGH, "town_npc_talk", "AC3");
            talkTo(NESSA, "town_npc_talk_nessa", "AC4");
            talkTo(BESTEL, "town_npc_talk_bestel", "AC4");
            // AC5: Q (Heavy Strike) held with the mouse on Tarkleigh, then a click on him.
            then(5, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                standFrom(npc(TARKLEIGH), 400);
            });
            then(30, () -> {
                pointAtNpc(npc(TARKLEIGH));
                manaBefore = player.getMana();
                refusedBefore = zone.getRefusedInTown();
                swingsBefore = zone.getSwingCount();
                note("AC5 skill on Q: " + describeQ() + "; mouse on " + hovered() + ", mana " + Math.round(manaBefore));
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> {
                int refused = zone.getRefusedInTown() - refusedBefore;
                boolean used = player.getMana() < manaBefore || zone.getSwingCount() > swingsBefore;
                note(String.format(java.util.Locale.ROOT, "AC5 Q held 30 updates over Tarkleigh: skill use in town = %s"
                                + " (refused updates %d), mana %.1f -> %.1f (unchanged = %b), talk panel open = %b",
                        used ? "allowed" : refused > 0 ? "refused" : "nothing happened", refused, manaBefore,
                        player.getMana(), player.getMana() == manaBefore, zone.getTalkPanel().isOpen()));
                pointAtNpc(npc(TARKLEIGH));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > OPEN_LIMIT, 1, () -> {
                int refused = zone.getRefusedInTown() - refusedBefore;
                boolean used = player.getMana() < manaBefore || zone.getSwingCount() > swingsBefore;
                note(String.format(java.util.Locale.ROOT, "AC5 left click on Tarkleigh: skill use in town = %s, mana %.1f ->"
                                + " %.1f (unchanged = %b), plain swings %d; talk panel open = %b, npc = %s, after %d"
                                + " updates, distance %.1f px", used ? "allowed" : "refused", manaBefore, player.getMana(),
                        player.getMana() == manaBefore, zone.getSwingCount() - swingsBefore, zone.getTalkPanel().isOpen(),
                        zone.getTalkPanel().getNpc() == null ? "none" : zone.getTalkPanel().getNpc().getName(),
                        updates - clickedAt, zone.distanceTo(npc(TARKLEIGH))));
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(5, () -> {
                note("Escape: talk panel open = " + zone.getTalkPanel().isOpen());
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                // Open ground on the side away from Tarkleigh.
                double side = player.getFeetX() < npc(TARKLEIGH).getFeetX() ? -1 : 1;
                double x = beforeX + side * 250;
                double y = beforeY + 60;
                pointAtWorld(x, y);
                note("AC5 click on open ground at (" + Math.round(x) + ", " + Math.round(y) + "): open ground = "
                        + zone.isOpenGround(x, y) + ", NPC under the mouse = " + hovered());
                game.getMouse().setLeftPressed(true);
            });
            then(60, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC5 a click on open ground in town: moved = %b (%.0f px), talk"
                        + " panel open = %b", moved > 20, moved, zone.getTalkPanel().isOpen()));
            });
        }

        private String describeQ() {
            Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
            return skill == null ? "none" : skill.getGem().getName() + " (key " + player.getSkillBar().getKeyName(0) + ")";
        }

        // 600 px from the NPC, the mouse on him (the hover), a click, the walk, the list.
        private void talkTo(String id, String shot, String criterion) {
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                standFrom(npc(id), 600);
            });
            then(5, () -> pointAtNpc(npc(id)));
            then(2, () -> {
                Npc npc = npc(id);
                note(String.format(java.util.Locale.ROOT, "%s hover: mouse (%d, %d) on %s's body: hovered = %s (label"
                                + " drawn brighter: white text on a lighter plate with a white rim)", criterion,
                        game.getMouse().getX(), game.getMouse().getY(), npc.getName(), hovered()));
                if (TARKLEIGH.equals(id)) {
                    FrameCapture.request("town_npc_hover");
                }
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "%s click on %s from %.0f px", criterion, npc(id).getName(),
                        zone.distanceTo(npc(id))));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > OPEN_LIMIT, 1, () -> {
                Npc npc = npc(id);
                NpcTalkPanel talk = zone.getTalkPanel();
                double distance = zone.distanceTo(npc);
                note(String.format(java.util.Locale.ROOT, "%s %s: list opened after %d updates (at most %d = %b), distance"
                                + " when it opened %.1f px (at most TALK_RANGE %.0f = %b), talk panel open = %b, npc = %s,"
                                + " list title \"%s\", visible options: %s; the data's rows (NpcTalk) now: %s",
                        criterion, npc.getName(), updates - clickedAt, OPEN_LIMIT, updates - clickedAt <= OPEN_LIMIT,
                        distance, ZoneScene.TALK_RANGE, distance <= ZoneScene.TALK_RANGE, talk.isOpen(),
                        talk.getNpc() == null ? "none" : talk.getNpc().getName(),
                        talk.getList() == null ? "-" : talk.getList().getName(), options(), dataOptions(id)));
                if (TARKLEIGH.equals(id)) {
                    note("AC3 Tarkleigh's list: \"Introduction\" shown = " + options().contains("Introduction")
                            + ", \"Hillock Reward\" shown = " + options().contains("Hillock Reward") + " (Hillock alive: "
                            + ZoneScene.KILLED_HILLOCK + " = " + game.getQuestFlags().has(ZoneScene.KILLED_HILLOCK) + ")");
                }
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(2, () -> {
                note(shot + ".png: player at " + feet() + ", " + Math.round(zone.distanceTo(npc(id))) + " px from "
                        + npc(id).getName());
                FrameCapture.request(shot);
            });
            then(1, () -> game.getGamePad().press(KeyEvent.VK_ESCAPE));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> note("Escape: talk panel open = " + zone.getTalkPanel().isOpen()));
        }
    }

    // AC6, AC7: "Enemy at the Gate" from end to end: Hillock seen and killed on the Strand, the
    // gate to the town, Tarkleigh's reward, a gem taken, the journal reading "Quest Complete".
    private static class TownEnemyAtTheGate extends TownNpcScript {
        private int clickedAt;
        private int gemsBefore;

        @Override
        protected String name() {
            return "town_enemy_at_the_gate";
        }

        // The quest tracker's banners (one per new quest state, QuestTracker.BANNER_SECONDS each)
        // queue up when the steps come fast: the shots wait until they are gone, as they would
        // be after a few seconds of play, so no banner lies over the windows.
        private void waitForBanners() {
            thenWhen(() -> zone.getQuestTracker().getBanner() == null && zone.getQuestTracker().getQueued() == 0, 2,
                    () -> note("the quest tracker's banners are gone"));
        }

        private String flags() {
            QuestFlags flags = game.getQuestFlags();
            return ZoneScene.SEEN_HILLOCK + " " + flags.has(ZoneScene.SEEN_HILLOCK) + ", " + ZoneScene.KILLED_HILLOCK + " "
                    + flags.has(ZoneScene.KILLED_HILLOCK) + ", " + QuestFlags.visitedFlag(TOWN) + " "
                    + flags.has(QuestFlags.visitedFlag(TOWN)) + ", a1q1-QuestRewardTaken "
                    + flags.has("a1q1-QuestRewardTaken");
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("step 0 start on " + game.getCurrentAreaId() + ": flags " + flags() + "; " + journal()
                        + "; Tarkleigh's rows by the data: " + dataOptions(TARKLEIGH));
                // About 1200 px from Hillock (within the 1400 px of a1q1-SeenHillock).
                placeNear(hillock.getFeetX() - 1200, hillock.getFeetY() + 100);
                note(String.format(java.util.Locale.ROOT, "player %.0f px from Hillock (seen within %.0f)",
                        Math.hypot(hillock.getFeetX() - player.getFeetX(), hillock.getFeetY() - player.getFeetY()),
                        ZoneScene.SEEN_HILLOCK_RANGE));
            });
            thenWhen(() -> game.getQuestFlags().has(ZoneScene.SEEN_HILLOCK), 1, () -> note("step 1 Hillock seen (in the"
                    + " Strand): flags " + flags() + "; " + journal()));
            then(1, this::killHillock);
            then(5, () -> note("step 2 Hillock killed: dead = " + hillock.isDead() + ", flags " + flags() + "; " + journal()
                    + "; Tarkleigh's rows by the data before the town visit: " + dataOptions(TARKLEIGH)
                    + " (T:npctalk r25 \"Hillock Reward\" needs only a1q1-KilledHillock; Tarkleigh stands in the town, so"
                    + " his list can only be opened after the visit)"));
            then(40, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("the gate to the town");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note("step 3 entered the town"
                    + " through the exit: area " + game.getCurrentAreaId() + ", flags " + flags() + "; " + journal()));
            waitForBanners();
            then(1, () -> {
                standFrom(npc(TARKLEIGH), 400);
                pointAtNpc(npc(TARKLEIGH));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > 600, 1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("step 4 talking to Tarkleigh: list open = " + (zone.getTalkPanel().getList() != null) + " after "
                        + (updates - clickedAt) + " updates, " + Math.round(zone.distanceTo(npc(TARKLEIGH))) + " px; options "
                        + options() + "; \"Hillock Reward\" present = " + options().contains("Hillock Reward") + "; flags "
                        + flags() + "; " + journal());
            });
            then(2, () -> {
                NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Hillock Reward");
                game.getMouse().placeAt(row.bounds().x + row.bounds().width / 2, row.bounds().y + row.bounds().height / 2);
            });
            click();
            then(3, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                QuestRewardWindow window = zone.getTalkPanel().getReward();
                StringBuilder cells = new StringBuilder();
                if (window != null) {
                    for (QuestRewardWindow.Cell cell : window.getCells()) {
                        cells.append(cells.length() == 0 ? "" : ", ").append(cell.getName())
                                .append(cell.isAvailable() ? "" : " (not built)");
                    }
                }
                note("step 5 \"Hillock Reward\" chosen: reward window open = " + (window != null) + (window == null ? ""
                        : " \"" + window.getWindowTitle() + "\" offer " + window.getOffer().getId() + ", items " + cells)
                        + "; flags " + flags() + "; " + journal());
            });
            then(2, () -> {
                QuestRewardWindow window = zone.getTalkPanel().getReward();
                // Molten Strike (the second cell, T:questrewards r14); on it for the shot.
                java.awt.Rectangle slot = window.getCells().get(1).slotBounds();
                game.getMouse().placeAt(slot.x + slot.width / 2, slot.y + slot.height / 2);
                gemsBefore = gemCount();
            });
            then(2, () -> FrameCapture.request("town_enemy_at_the_gate"));
            click();
            then(10, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("step 6 took a gem: inventory gems " + gemsBefore + " -> " + gemCount() + " (+1 = "
                        + (gemCount() == gemsBefore + 1) + "); reward window open = "
                        + (zone.getTalkPanel().getReward() != null) + "; flags " + flags() + "; " + journal());
                note("step 7 flag a1q1-QuestRewardTaken set = " + game.getQuestFlags().has("a1q1-QuestRewardTaken")
                        + "; Tarkleigh's rows now: " + dataOptions(TARKLEIGH));
                zone.getTalkPanel().close();
            });
            // The tracker's "Quest Complete" banner shows for a while; then the journal (U).
            waitForBanners();
            then(2, () -> pressKey(game, KeyEvent.VK_U, true));
            then(3, () -> pressKey(game, KeyEvent.VK_U, false));
            then(5, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(game.getQuestFlags());
                boolean equal = state != null && state.row() == 0
                        && "Quest Complete - You have killed Hillock and received a reward from Tarkleigh.".equals(state.text());
                note("step 8 journal open = " + zone.getJournalPanel().isOpen() + "; " + journal()
                        + "; equals T:queststates r0 word for word = " + equal);
                FrameCapture.request("town_enemy_at_the_gate_journal");
                note("enemy at the gate = " + (equal && game.getQuestFlags().has("a1q1-QuestRewardTaken")
                        ? "complete" : "NOT complete  <-- WRONG"));
            });
        }
    }

    // Spec 027: gem levels and experience. The testing kit (the club holds Heavy Strike linked
    // to Added Fire Damage), the bag emptied, the inventory closed, no monsters but Hillock.
    private abstract static class GemScript extends CurrencyScript {
        // Open sand right of the player, away from the HUD and the gem entries.
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1250, 420);
        protected static final int SAMPLE = 300;
        protected Item club;
        protected Item heavyStrike;
        protected Item addedFire;
        private java.util.List<Double> measuring;
        private int measured;

        @Override
        protected void setUp() {
            panel.close();
            club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            heavyStrike = club.getSockets().get(0).getGem();
            addedFire = club.getSockets().get(1).getGem();
            placeMouse(MOUSE_AWAY);
            note("setup: " + club.getName() + " in the main hand, sockets: " + gemsOf(club) + "; player level "
                    + player.getLevel() + ", experience " + player.getExperience());
            script();
        }

        protected abstract String name();

        protected abstract void script();

        // AC10: where the quest tracker's box ends next to the gem entries' column.
        protected String beside(java.awt.Rectangle tracker) {
            java.util.List<Item> gems = player.gemsToLevelUp();
            int textEdge = zone.getHud().trackerRight(player);
            if (tracker == null) {
                return "; no tracker";
            }
            if (gems.isEmpty()) {
                return "; no entry: tracker text edge " + textEdge + " (usual place 1920 - Minimap.MARGIN = "
                        + (Engine.Config.GAME_WIDTH - Minimap.MARGIN) + "), box right " + (tracker.x + tracker.width);
            }
            java.awt.Rectangle column = zone.getHud().gemEntryBox(gems.size() - 1).union(zone.getHud().gemEntryBox(0));
            return "; entries' column x " + column.x + "-" + (column.x + column.width) + ", y " + column.y + "-"
                    + (column.y + column.height) + "; tracker text edge " + textEdge + " (" + (column.x - textEdge)
                    + " px left of the entries), box right " + (tracker.x + tracker.width)
                    + "; tracker and entries overlap = " + tracker.intersects(column);
        }

        @Override
        protected void everyUpdate() {
            if (measuring != null) {
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                }
                measured++;
            }
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        // SAMPLE updates of frame times, then the average and the slowest in the notes.
        protected void measureFrames(String label) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            then(1, () -> {
                measured = 0;
                measuring = frames;
            });
            then(SAMPLE + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                note(frameTimeSummary("AC8 " + label, frames));
                note(frameLimits("AC8 " + label, frames));
            });
        }

        protected static String gem(Item gem) {
            return String.format(java.util.Locale.ROOT, "%s level %d, experience %.1f", gem.getName(), gem.getGemLevel(),
                    gem.getGemExperience());
        }

        protected static String gemsOf(Item item) {
            StringBuilder text = new StringBuilder();
            for (Item.Socket socket : item.getSockets()) {
                text.append(text.length() == 0 ? "" : ", ").append(socket.getColour()).append(": ")
                        .append(socket.getGem() == null ? "empty" : gem(socket.getGem()));
            }
            return text.toString();
        }

        protected String entries() {
            java.util.List<Item> gems = player.gemsToLevelUp();
            StringBuilder text = new StringBuilder(gems.size() + " entr" + (gems.size() == 1 ? "y" : "ies"));
            for (int i = 0; i < gems.size(); i++) {
                java.awt.Rectangle box = zone.getHud().gemEntryBox(i);
                java.awt.Rectangle button = zone.getHud().gemButtonBox(i);
                text.append(String.format(" [%s: entry x %d-%d, y %d-%d (bottom %d, centre x %d); button %dx%d at (%d, %d)]",
                        gems.get(i).getName(), box.x, box.x + box.width, box.y, box.y + box.height, box.y + box.height,
                        box.x + box.width / 2, button.width, button.height, button.x, button.y));
            }
            return text.toString();
        }

        protected String place() {
            return String.format(java.util.Locale.ROOT, "(%.1f, %.1f)", player.getFeetX(), player.getFeetY());
        }

        // The middle of the first "+" button.
        protected java.awt.Point firstButton() {
            java.awt.Rectangle button = zone.getHud().gemButtonBox(0);
            return new java.awt.Point(button.x + button.width / 2, button.y + button.height / 2);
        }

        // A point over the gem in the open inventory (its socket on the equipped item).
        protected java.awt.Point overSocketed(Item gem, EquipmentSlot slot) {
            java.awt.Point centre = panel.slotCentre(slot);
            for (int dy = -120; dy <= 120; dy += 3) {
                for (int dx = -80; dx <= 80; dx += 3) {
                    if (panel.itemAt(centre.x + dx, centre.y + dy) == gem) {
                        return new java.awt.Point(centre.x + dx + 4, centre.y + dy + 4);
                    }
                }
            }
            throw new IllegalStateException("The gem's socket was not found on the screen");
        }
    }

    // AC1-AC3: the experience table read by the game, the 10% share for a socketed gem (none
    // for one in the bag), and Heavy Strike's numbers at levels 1 and 2.
    private static class GemXpNumbers extends GemScript {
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
    private static class GemLevelupButton extends GemScript {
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
    private static class GemLevelupTooltip extends GemScript {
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
    private static class GemXpFrameTime extends GemScript {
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

    // Spec 028: Molten Strike. The testing kit puts a Molten Strike gem in the bag
    // (StartingKit.giveTesting): the scenarios take that one, then empty the bag.
    private abstract static class MoltenScript extends GemScript {
        private static final String TEST_SOURCE = "molten strike test";
        protected Item molten;
        protected boolean kitHadGem;

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected void setUp() {
            for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                if (molten == null && placed.item().getBase() == ItemBase.MOLTEN_STRIKE_GEM) {
                    molten = placed.item();
                }
                bag.remove(placed.item());
            }
            kitHadGem = molten != null;
            if (molten == null) {
                molten = ItemGenerator.gem(GemType.MOLTEN_STRIKE);
            }
            super.setUp();
            note("the testing kit's bag held a Molten Strike gem = " + kitHadGem
                    + " (StartingKit.giveTesting; taken out, then the bag emptied)");
        }

        protected Skill skillOf(GemType type) {
            for (Skill skill : player.getSkills()) {
                if (skill.getType() == type) {
                    return skill;
                }
            }
            return null;
        }

        protected int slotOf(GemType type) {
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                Skill skill = player.getSkillBar().skillIn(slot, player.getSkills());
                if (skill != null && skill.getType() == type) {
                    return slot;
                }
            }
            return -1;
        }

        protected int keyOf(GemType type) {
            return player.getSkillBar().getKey(slotOf(type));
        }

        // Molten Strike in the club's first socket; the second (linked) holds this support or nothing.
        protected void socketMolten(Item support) {
            club.getSockets().get(0).setGem(molten);
            club.getSockets().get(1).setGem(support);
            player.refreshSkills();
        }

        // Every attack of the player hits (accuracy far above any evasion here), and mana
        // comes back quickly enough for a use every attack time.
        protected void hitsAndMana() {
            setStat(player, Stat.ACCURACY, 100000);
            player.getStats().removeSource(TEST_SOURCE);
            player.getStats().add(Modifier.flat(Stat.MANA_REGENERATION_PERCENT, 100, TEST_SOURCE));
        }

        // A Drowned that only stands, with this much life.
        protected Monster addDrowned(double x, double y, long seed, double life) {
            Monster monster = new StandingMonster(x, y, seed);
            monster.placeAt(x, y);
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - x, player.getFeetY() - y));
            zone.getInstance().addMonsterNow(monster);
            monster.maximumLife = life;
            monster.refillLife();
            return monster;
        }

        // A turn (radians) for a layout of points around the player (offsets, x right, y
        // down) with every point on open ground; 0 if none is found.
        protected double openTurn(double[][] offsets) {
            for (int step = 0; step < 24; step++) {
                double turn = step * Math.PI / 12;
                boolean open = true;
                for (double[] offset : offsets) {
                    double[] at = turned(offset, turn);
                    open &= zone.isOpenGround(at[0], at[1]);
                }
                if (open) {
                    return turn;
                }
            }
            return 0;
        }

        protected double[] turned(double[] offset, double turn) {
            return new double[]{player.getFeetX() + offset[0] * Math.cos(turn) - offset[1] * Math.sin(turn),
                    player.getFeetY() + offset[0] * Math.sin(turn) + offset[1] * Math.cos(turn)};
        }

        // The mouse on a monster's feet: skills aim at the mouse, so a Fireball flies at it.
        protected void pointAtMonster(Monster monster) {
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(monster.getFeetX()),
                    zone.getCamera().toScreenY(monster.getFeetY())));
        }

        // The player moved onto the open sand right of the spawn (away from the Dying Exile and
        // the rock edge), or left where it is when that spot isn't open.
        protected void moveAwayFromSpawn() {
            double x = player.getFeetX() + 260;
            double y = player.getFeetY() + 120;
            if (zone.isOpenGround(x, y)) {
                player.respawn(x, y);
            }
        }

        protected static String f2(double value) {
            return String.format(java.util.Locale.ROOT, "%.2f", value);
        }
    }

    // AC1, AC2, AC5, AC7: Molten Strike's levels, damage against Heavy Strike, the fire split,
    // fire resistance, and a support.
    private static class MoltenStrikeNumbers extends MoltenScript {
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
                target.maximumLife = 100000;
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
                SkillEffects.MagmaBall plainBall = effects.throwBalls(player.getFeetX(), player.getFeetY(), 1, strike,
                        factor, map).get(0);
                double plainRadius = plainBall.getRadius();
                double biggerRadius = effects.throwBalls(player.getFeetX(), player.getFeetY(), 1, bigger, factor, map)
                        .get(0).getRadius();
                note(String.format(java.util.Locale.ROOT, "AC7 Molten Strike with Increased Area of Effect (%d%% increased "
                                + "area): area multiplier %.2f, ball radius %.2f px against %.2f px unsupported (x%.4f = "
                                + "sqrt(%.2f) = %.4f), larger = %b; outer landing radius %.2f px against %.2f px (the inner "
                                + "one stays %.2f px)",
                        (int) GemType.INCREASED_AREA_OF_EFFECT.getValue(1), bigger.areaMultiplier, biggerRadius,
                        plainRadius, biggerRadius / plainRadius, bigger.areaMultiplier, Math.sqrt(bigger.areaMultiplier),
                        biggerRadius > plainRadius, SkillEffects.outerLandingRadius(bigger.areaMultiplier),
                        SkillEffects.outerLandingRadius(1), SkillEffects.BALL_MIN_DISTANCE));
                SkillStats ball = plainBall.getStats();
                note(String.format(java.util.Locale.ROOT, "ball hit against strike hit (level 1, no supports): ball %.3f-%.3f "
                                + "(average %.3f), strike %.3f-%.3f (average %.3f): ratio %.4f (%d%% less, the wiki's 3.7.0 "
                                + "change; the tables have no such stat); the ball keeps the 60/40 split: physical to fire %.0f%%",
                        ball.minPhysical + ball.minFire, ball.maxPhysical + ball.maxFire, ball.averageDamage(),
                        strike.minPhysical + strike.minFire, strike.maxPhysical + strike.maxFire, strike.averageDamage(),
                        ball.averageDamage() / strike.averageDamage(), GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE,
                        ball.physicalToFire));
                note(String.format(java.util.Locale.ROOT, "ball geometry: inner landing radius %.1f px (5 units), outer %.1f "
                                + "px (20 units), burst radius %.1f px (9 units), arc %.0f degrees, at %.1f px per unit "
                                + "(Player.PIXELS_PER_UNIT)", SkillEffects.BALL_MIN_DISTANCE, SkillEffects.BALL_MAX_DISTANCE,
                        SkillEffects.BALL_RADIUS, SkillEffects.BALL_ARC_DEGREES, Player.PIXELS_PER_UNIT));
                placeMouse(MOUSE_AWAY);
            });
            then(3, () -> FrameCapture.request("molten_strike_numbers"));
        }
    }

    // AC3, AC4, AC9: the Marauder strikes a Drowned 100 px away with two more beside it.
    private static class MoltenStrikeUse extends MoltenScript {
        // Updates from the strike to the other shots: in flight (0.2 s), 0.1 s after the balls
        // land (they land at 0.4 s), and 0.8 s.
        private static final int IN_FLIGHT = 12;
        private static final int LANDED = SkillEffects.BALL_FLIGHT_UPDATES + 6;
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
            if (sinceStrike < 0 && zone.countMagmaBallsInFlight() > 0) {
                sinceStrike = 0;
                lifeAtStrike = struck.getLife();
                FrameCapture.request("molten_strike_a");
                note("molten_strike_a: the strike frame (balls just thrown: " + zone.countMagmaBallsInFlight()
                        + "; fire splash on the struck one: fire bursts drawn = " + zone.countFireBursts()
                        + "; struck life " + f2(struck.getLife()) + " / " + f2(struck.getMaximumLife()) + ")");
            } else if (sinceStrike >= 0) {
                sinceStrike++;
                if (sinceStrike == IN_FLIGHT) {
                    FrameCapture.request("molten_strike_b");
                    note("molten_strike_b: " + IN_FLIGHT + " updates (0.2 s) after the strike, balls in the air = "
                            + zone.countMagmaBallsInFlight());
                } else if (sinceStrike == LANDED) {
                    FrameCapture.request("molten_strike_landing");
                    note("molten_strike_landing: " + LANDED + " updates after the strike (0.1 s after the balls landed), "
                            + "balls in the air = " + zone.countMagmaBallsInFlight() + ", fire bursts on the ground = "
                            + zone.countFireBursts() + "; life " + lives());
                } else if (sinceStrike == AFTER) {
                    FrameCapture.request("molten_strike_c");
                    note("molten_strike_c: " + AFTER + " updates (0.8 s) after the strike, balls in the air = "
                            + zone.countMagmaBallsInFlight() + "; life " + lives() + "; struck one " + f2(lifeAtStrike)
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
                zone.seedSkillEffects(SEED);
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
                java.util.List<SkillEffects.MagmaBall> balls = zone.getLastMagmaBalls();
                boolean othersHurt = false;
                boolean struckHurt = false;
                StringBuilder each = new StringBuilder();
                for (SkillEffects.MagmaBall ball : balls) {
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
                            SkillEffects.BALL_MIN_DISTANCE, SkillEffects.BALL_MAX_DISTANCE, within(from),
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
                note("use " + number + ": strike hit = " + zone.didLastStrikeLand() + ", ball count = " + balls.size()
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
                zone.forceAttackRolls(false);
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false));
            then(60, () -> {
            });
            then(1, () -> {
                note("AC4 a use that misses (ZoneScene.forceAttackRolls(false): every attack roll of the player "
                        + "misses): strike hit = " + zone.didLastStrikeLand() + ", balls = " + zone.getLastMagmaBalls().size()
                        + ", balls in the air = " + zone.countMagmaBallsInFlight() + "; life " + lives());
                zone.forceAttackRolls(null);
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
                thenEachUpdate(70, () -> projectiles[0] = Math.max(projectiles[0], zone.countProjectilesInFlight()));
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
                            hurt, projectiles[0], zone.getLastMagmaBalls().size(), zone.countMagmaBallsInFlight()));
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
            return distance >= SkillEffects.BALL_MIN_DISTANCE - 1e-6 && distance <= SkillEffects.BALL_MAX_DISTANCE + 1e-6;
        }

        private static String hitsOf(SkillEffects.MagmaBall ball) {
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
    private static class MoltenStrikeTooltip extends MoltenScript {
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
    private static class MoltenStrikeFrameTime extends MoltenScript {
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int ballsThrown;
        private java.util.List<SkillEffects.MagmaBall> lastSeen = java.util.List.of();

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
            if (zone.getLastMagmaBalls() != lastSeen) {
                lastSeen = zone.getLastMagmaBalls();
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

    // Spec 030: Shield Crush. The testing kit puts a Shield Crush gem and a Splintered Tower
    // Shield in the bag (StartingKit.giveTesting): the scenarios take those (and Molten Strike,
    // through MoltenScript), then empty the bag.
    private abstract static class ShieldCrushScript extends MoltenScript {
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
    private static class ShieldCrushNumbers extends ShieldCrushScript {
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
                zone.clearUseNeededShield();
                player.spendMana(10);
                mana[0] = player.getMana();
                wavesBefore[0] = zone.getLastWaves();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(70, () -> {
                mana[1] = player.getMana();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), false);
            });
            then(1, () -> {
                int waves = zone.getLastWaves() == wavesBefore[0] ? 0 : zone.getLastWaves().size();
                note(String.format(java.util.Locale.ROOT, "AC3 %s: mana before %.3f, one update later %.3f -> spent "
                                + "%.3f (the gem's cost %d); waves created %d; requires shield = %b; line in the middle "
                                + "of the screen \"%s\"",
                        withShield ? "shield worn" : "no shield in the off hand", mana[0], mana[1],
                        spent(mana[0], mana[1]), GemType.SHIELD_CRUSH.getManaCost(1), waves, zone.didUseNeedShield(),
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
            java.util.List<SkillEffects.Wave> plainWaves = new SkillEffects().sendWaves(0, 0, 0, plain);
            java.util.List<SkillEffects.Wave> biggerWaves = new SkillEffects().sendWaves(0, 0, 0, bigger);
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
                for (SkillEffects.Wave wave : new SkillEffects().sendWaves(0, 0, 0, stats)) {
                    reaches.append(reaches.length() == 0 ? "" : ", ").append(f2(wave.getInner())).append('-')
                            .append(f2(wave.getReach()));
                }
                note(String.format(java.util.Locale.ROOT, "wave bands (inner-reach, px) at gem level %d (extra radius %d "
                                + "units x %.1f px): %s; arc %.0f degrees, %d updates (%.2f s) apart",
                        level, stats.extraRadiusUnits, Player.PIXELS_PER_UNIT, reaches,
                        SkillEffects.WAVE_ANGLE_DEGREES, SkillEffects.WAVE_GAP_UPDATES,
                        SkillEffects.WAVE_GAP_UPDATES / 60.0));
            }
            crush.setGemLevelAndExperience(1, 0);
            note("AttackTime of T:grantedeffectsperlevel r72027 is 800 ms; the use plays at the main hand's attack "
                    + "time as the spec asks (club " + player.getAttackTimeMillis() + " ms)");
        }
    }

    // AC4, AC5, AC9: the Marauder with a shield swipes at a line of Drowned (80, 140 and 200
    // px in front, one 140 px behind).
    private static class ShieldCrushUse extends ShieldCrushScript {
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
            if (sinceSwipe < 0 && zone.getLastWaves() != seen && zone.countWavesShown() > 0) {
                sinceSwipe = 0;
                FrameCapture.request("shield_crush_a");
                note("shield_crush_a: the swipe frame, waves drawn = " + zone.countWavesShown() + " of "
                        + zone.countWaves() + " sent; life " + lives());
            } else if (sinceSwipe >= 0) {
                sinceSwipe++;
                if (sinceSwipe == SkillEffects.WAVE_GAP_UPDATES) {
                    FrameCapture.request("shield_crush_b");
                    note("shield_crush_b: " + sinceSwipe + " updates (0.15 s) after the swipe, waves drawn = "
                            + zone.countWavesShown() + " (the second going out); life " + lives());
                } else if (sinceSwipe == AFTER) {
                    FrameCapture.request("shield_crush_c");
                    note("shield_crush_c: " + AFTER + " updates (0.8 s) after the swipe, waves left = " + zone.countWaves()
                            + "; life " + lives());
                }
            }
        }

        @Override
        protected void script() {
            double[] before = new double[5];
            then(1, () -> {
                hitsAndMana();
                zone.forceAttackRolls(true);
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
                seen = zone.getLastWaves();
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
            java.util.List<SkillEffects.Wave> waves = zone.getLastWaves();
            StringBuilder bands = new StringBuilder();
            for (SkillEffects.Wave wave : waves) {
                bands.append(bands.length() == 0 ? "" : ", ").append("wave ").append(wave.getNumber()).append(' ')
                        .append(f2(wave.getInner())).append('-').append(f2(wave.getReach())).append(" px (hurt ")
                        .append(wave.getHurt().size()).append(')');
            }
            note("AC4 wave reaches (inner-reach): " + bands + "; arc " + SkillEffects.WAVE_ANGLE_DEGREES + " degrees, "
                    + SkillEffects.WAVE_GAP_UPDATES + " updates (0.15 s) apart");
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
                zone.clearUseNeededShield();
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
                        zone.didUseNeedShield(), zone.getClosedLine(), spent(mana[0], mana[1]), zone.countWaves(),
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
            then(1, () -> zone.forceAttackRolls(null));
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
    private static class ShieldCrushTooltip extends ShieldCrushScript {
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
    private static class ShieldCrushFrameTime extends ShieldCrushScript {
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
            if (zone.getLastWaves() != lastSeen) {
                if (lastSeen != null) {
                    for (SkillEffects.Wave wave : lastSeen) {
                        hits += wave.getHurt().size();
                    }
                }
                lastSeen = zone.getLastWaves();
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
                lastSeen = zone.getLastWaves();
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

    // Spec 031: Chance to Bleed, Momentum and Ancestral Call. The testing kit puts one of each in
    // the bag (StartingKit.giveTesting): the scenarios take them (and Molten Strike, through
    // MoltenScript), then the bag is emptied.
    private abstract static class AttackSupportScript extends MoltenScript {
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

    // A Drowned that stands, or walks back and forth along one line when told to (it never
    // notices or hits the player), for bleed_use's moving bleed.
    private static class PacingDrowned extends Monster {
        private static final int TURN_UPDATES = 40;
        private boolean walking;
        private double directionX;
        private double directionY;
        private int turnIn = TURN_UPDATES / 2;

        PacingDrowned(double x, double y, long seed) {
            super(x, y, seed);
        }

        @Override
        public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
            if (isDead()) {
                return;
            }
            if (!walking) {
                stop();
                return;
            }
            if (--turnIn <= 0) {
                directionX = -directionX;
                directionY = -directionY;
                turnIn = TURN_UPDATES;
            }
            move(directionX, directionY);
        }
    }

    // AC1: the three gems' levels 1 to 6 against the tables, and Heavy Strike's cost with each.
    private static class AttackSupportsNumbers extends AttackSupportScript {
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
    private static class BleedUse extends AttackSupportScript {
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
                    ZoneScene.Struck struck = zone.getLastStruck().isEmpty() ? null : zone.getLastStruck().get(0);
                    physical = struck == null || struck.hit() == null ? 0 : struck.hit().physical();
                    perSecond = walker.getBleedBasePerSecond();
                    secondsLeft = walker.getBleedSecondsLeft();
                    lifeA = walker.getLife();
                    FrameCapture.request("bleed_a");
                    note(String.format(java.util.Locale.ROOT, "bleed_a: just after the hit (the bleed's first update "
                                    + "done): life %.2f / %.0f, bleeding = %b, bleed per second %.3f, seconds left %.3f, "
                                    + "moving = %b, bleed mark drawn over the life bar, blood drops falling %d",
                            lifeA, walker.getMaximumLife(), walker.isBleeding(), walker.getBleedDamagePerSecond(),
                            secondsLeft, walker.isMovingNow(), zone.countBloodDrips()));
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
                        zone.countDamageNumbers()));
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
                zone.forceAttackRolls(true);
                zone.forceBleedRolls(true);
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
                walker.maximumLife = LIFE;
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
                    zone.seedDamageRandom(77);
                    double life = two[i].getLife();
                    zone.hitOnce(two[i], stats);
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
                zone.forceBleedRolls(null);
                plain.maximumLife = 1000000;
                plain.refillLife();
                zone.seedDamageRandom(31);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                int bled = 0;
                for (int i = 0; i < 400; i++) {
                    bled += zone.hitOnce(plain, stats) ? 1 : 0;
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
                    none += zone.hitOnce(plain, unlinked) ? 1 : 0;
                }
                note("AC3 the gem unlinked (club sockets " + gemsOf(club) + ", bleed chance " + unlinked.bleedChance
                        + "%): 400 hits caused bleeding " + none + " times (0 = " + (none == 0) + ")");
                linkHeavy(bleedGem);
            });
        }

        // AC3: a stronger bleed replaces the running one, a weaker one doesn't.
        private void replaceTest() {
            then(1, () -> {
                zone.forceBleedRolls(true);
                double[] at = turned(layout[1], turn);
                Monster fresh = addDrowned(at[0], at[1], 44, 100000);
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                zone.hitOnce(fresh, stats.withDamageTimes(0.5));
                double first = fresh.getBleedBasePerSecond();
                zone.hitOnce(fresh, stats.withDamageTimes(2));
                double second = fresh.getBleedBasePerSecond();
                zone.hitOnce(fresh, stats.withDamageTimes(0.5));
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
                zone.forceBleedRolls(null);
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
                zone.forceAttackRolls(null);
                zone.forceBleedRolls(null);
            });
        }
    }

    // AC5, AC6: Heavy Strike with Momentum, four uses in a row at a tough Drowned.
    private static class MomentumUse extends AttackSupportScript {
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
                zone.forceAttackRolls(true);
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
                zone.forceAttackRolls(null);
            });
        }
    }

    // AC7, AC8: Heavy Strike with Ancestral Call at five Drowned; Ground Slam and Molten Strike.
    private static class AncestralCallUse extends AttackSupportScript {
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
            if (sinceSwing < 0 && zone.countSpiritMarks() > 0) {
                sinceSwing = 0;
                FrameCapture.request("ancestral_call_b");
                note("ancestral_call_b: the swing frame: strike marks drawn " + zone.countStrikeMarks() + " (spirit "
                        + zone.countSpiritMarks() + "); life " + lives());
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
                zone.forceAttackRolls(true);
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
                java.util.List<ZoneScene.Struck> struck = zone.getLastStruck();
                StringBuilder list = new StringBuilder();
                boolean inRange = true;
                int extras = 0;
                for (ZoneScene.Struck one : struck) {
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
                for (ZoneScene.Struck one : struck) {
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
                java.util.List<ZoneScene.Struck> struck = zone.getLastStruck();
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
                zone.seedSkillEffects(28);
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
                java.util.List<ZoneScene.Struck> struck = zone.getLastStruck();
                StringBuilder names = new StringBuilder();
                int extras = 0;
                for (ZoneScene.Struck one : struck) {
                    names.append(names.length() == 0 ? "" : ", ").append(nameOf(one.monster()));
                    extras += one.spirit() ? 1 : 0;
                }
                java.util.List<SkillEffects.MagmaBall> balls = zone.getLastMagmaBalls();
                Monster main = five.get(0);
                boolean fromMain = true;
                for (SkillEffects.MagmaBall ball : balls) {
                    double from = distanceFrom(main, ball.getLandX(), ball.getLandY());
                    fromMain &= from >= SkillEffects.BALL_MIN_DISTANCE - 1e-6
                            && from <= SkillEffects.BALL_MAX_DISTANCE + 1e-6;
                }
                note("AC8 Molten Strike with Ancestral Call: struck " + names + " (" + extras + " extra strikes); balls "
                        + "thrown " + balls.size() + " (four = " + (balls.size() == GemType.MOLTEN_STRIKE_BALLS)
                        + "), every ball landed 43.5 to 174 px from the main target (thrown from it only) = " + fromMain);
                zone.forceAttackRolls(null);
            });
        }
    }

    // AC9: the three gems' tooltips in the open inventory, and Heavy Strike's with all three linked.
    private static class AttackSupportsTooltip extends AttackSupportScript {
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
    private static class AttackSupportsFrameTime extends AttackSupportScript {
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
                zone.forceAttackRolls(true);
                zone.forceBleedRolls(true);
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
                zone.forceAttackRolls(null);
                zone.forceBleedRolls(null);
            });
        }
    }

    // Test only: a table dumped by poe_data_tools (JSON: one array of rows) read straight from
    // the extraction folder, to check resources/item_bases.txt against the game's own data.
    private static final class GameTable {
        private static final String FOLDER = "C:/Projects/poe-extract/out/tables/data/";
        private final String text;
        private int at;

        private GameTable(String text) {
            this.text = text;
        }

        @SuppressWarnings("unchecked")
        static java.util.List<Map<String, Object>> read(String table) {
            try {
                String text = java.nio.file.Files.readString(java.nio.file.Path.of(FOLDER + table + ".datc64.json"));
                return (java.util.List<Map<String, Object>>) new GameTable(text).value();
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to read table " + table, e);
            }
        }

        private Object value() {
            skipSpace();
            char c = text.charAt(at);
            switch (c) {
                case '{':
                    return object();
                case '[':
                    return array();
                case '"':
                    return string();
                case 't':
                    at += 4;
                    return Boolean.TRUE;
                case 'f':
                    at += 5;
                    return Boolean.FALSE;
                case 'n':
                    at += 4;
                    return null;
                default:
                    return number();
            }
        }

        private Map<String, Object> object() {
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            at++;
            skipSpace();
            if (text.charAt(at) == '}') {
                at++;
                return row;
            }
            while (true) {
                skipSpace();
                String key = string();
                skipSpace();
                at++; // ':'
                row.put(key, value());
                skipSpace();
                if (text.charAt(at++) == '}') {
                    return row;
                }
            }
        }

        private java.util.List<Object> array() {
            java.util.List<Object> list = new java.util.ArrayList<>();
            at++;
            skipSpace();
            if (text.charAt(at) == ']') {
                at++;
                return list;
            }
            while (true) {
                list.add(value());
                skipSpace();
                if (text.charAt(at++) == ']') {
                    return list;
                }
            }
        }

        private String string() {
            StringBuilder out = new StringBuilder();
            at++;
            while (true) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                char e = text.charAt(at++);
                switch (e) {
                    case 'n' -> out.append('\n');
                    case 't' -> out.append('\t');
                    case 'r' -> out.append('\r');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                        at += 4;
                    }
                    default -> out.append(e);
                }
            }
        }

        private Object number() {
            int start = at;
            while (at < text.length() && "+-0123456789.eE".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
            String digits = text.substring(start, at);
            if (digits.contains(".") || digits.contains("e") || digits.contains("E")) {
                return Double.parseDouble(digits);
            }
            return Long.parseLong(digits);
        }

        private void skipSpace() {
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
                at++;
            }
        }

        // A reference is {"TableName": ..., "Id": ...}; ComponentAttributeRequirements gives the Id as text.
        static String refId(Object value) {
            if (value == null) {
                return null;
            }
            return value instanceof Map<?, ?> map ? (String) map.get("Id") : (String) value;
        }

        // A list of references is {"TableName": ..., "Ids": [...]}, or [] when empty.
        static java.util.List<String> refIds(Object value) {
            java.util.List<String> ids = new java.util.ArrayList<>();
            Object list = value instanceof Map<?, ?> map ? map.get("Ids") : value;
            if (list instanceof java.util.List<?> items) {
                for (Object item : items) {
                    ids.add((String) item);
                }
            }
            return ids;
        }

        static int number(Map<String, Object> row, String column) {
            Object value = row == null ? null : row.get(column);
            return value == null ? 0 : ((Number) value).intValue();
        }
    }

    // Test only: resources/item_bases.txt as tools/export_item_bases.py writes it, rebuilt here
    // from the same tables (same classes, drop levels, columns and header), to compare with the
    // file the game reads, line by line.
    private static final class ItemBaseTables {
        static final java.util.List<String> WEAPON_CLASSES = java.util.List.of("One Hand Sword",
                "Thrusting One Hand Sword", "One Hand Axe", "One Hand Mace", "Dagger", "Rune Dagger", "Claw", "Sceptre",
                "Wand", "Bow", "Staff", "Warstaff", "Two Hand Sword", "Two Hand Axe", "Two Hand Mace");
        static final java.util.List<String> OTHER_CLASSES = java.util.List.of("Body Armour", "Helmet", "Gloves", "Boots",
                "Shield", "Belt", "Ring", "Amulet", "Quiver");
        final java.util.List<Map<String, Object>> bases = GameTable.read("baseitemtypes");
        final java.util.List<Map<String, Object>> weaponRows = GameTable.read("weapontypes");
        final java.util.List<Map<String, Object>> armourRows = GameTable.read("armourtypes");
        final java.util.List<Map<String, Object>> shieldRows = GameTable.read("shieldtypes");
        final java.util.List<Map<String, Object>> requirementRows = GameTable.read("componentattributerequirements");
        // BaseItemTypes Id -> row number in each table.
        final Map<String, Integer> weapons = byBase(weaponRows);
        final Map<String, Integer> armours = byBase(armourRows);
        final Map<String, Integer> shields = byBase(shieldRows);
        final Map<String, Integer> requirements = byBase(requirementRows);
        // Id -> line, in the order of the file; class -> count.
        final Map<String, String> lines = new java.util.LinkedHashMap<>();
        final Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        // Bases left out of the amulets for being talismans.
        int talismans;

        ItemBaseTables() {
            java.util.List<String> classes = new java.util.ArrayList<>(WEAPON_CLASSES);
            classes.addAll(OTHER_CLASSES);
            for (String itemClass : classes) {
                int count = 0;
                for (int number = 0; number < bases.size(); number++) {
                    Map<String, Object> row = bases.get(number);
                    if (!itemClass.equals(GameTable.refId(row.get("ItemClassesKey")))) {
                        continue;
                    }
                    int dropLevel = GameTable.number(row, "DropLevel");
                    if (dropLevel < 1 || dropLevel > 13) {
                        continue;
                    }
                    if (itemClass.equals("Amulet") && ((String) row.get("Id")).contains("Talisman")) {
                        talismans++;
                        continue;
                    }
                    count++;
                    lines.put((String) row.get("Id"), line(number, row, itemClass));
                }
                counts.put(itemClass, count);
            }
        }

        private String line(int number, Map<String, Object> row, String itemClass) {
            String id = (String) row.get("Id");
            Map<String, Object> w = rowOf(weaponRows, weapons.get(id));
            Map<String, Object> a = rowOf(armourRows, armours.get(id));
            Map<String, Object> s = rowOf(shieldRows, shields.get(id));
            Map<String, Object> r = rowOf(requirementRows, requirements.get(id));
            String visual = GameTable.refId(row.get("ItemVisualIdentity"));
            java.util.List<Object> fields = java.util.List.of("base", id, row.get("Name"), itemClass,
                    GameTable.number(row, "Width"), GameTable.number(row, "Height"), GameTable.number(row, "DropLevel"),
                    listed(GameTable.refIds(row.get("Implicit_ModsKeys"))), listed(GameTable.refIds(row.get("TagsKeys"))),
                    visual == null ? "-" : visual,
                    GameTable.number(w, "DamageMin"), GameTable.number(w, "DamageMax"), GameTable.number(w, "Speed"),
                    GameTable.number(w, "Critical"), GameTable.number(w, "RangeMax"),
                    GameTable.number(a, "ArmourMin"), GameTable.number(a, "ArmourMax"), GameTable.number(a, "EvasionMin"),
                    GameTable.number(a, "EvasionMax"), GameTable.number(a, "EnergyShieldMin"),
                    GameTable.number(a, "EnergyShieldMax"), GameTable.number(a, "IncreasedMovementSpeed"),
                    GameTable.number(s, "Block"), GameTable.number(r, "ReqStr"), GameTable.number(r, "ReqDex"),
                    GameTable.number(r, "ReqInt"),
                    "r" + number + "," + rowName(weapons.get(id)) + "," + rowName(armours.get(id)) + ","
                            + rowName(shields.get(id)) + "," + rowName(requirements.get(id)));
            StringBuilder text = new StringBuilder();
            for (Object field : fields) {
                text.append(text.length() == 0 ? "" : "\t").append(field);
            }
            return text.toString();
        }

        // The whole file, header included, as the export script writes it.
        String fileText() {
            java.util.List<String> header = new java.util.ArrayList<>(java.util.List.of(
                    "# Act 1 gear bases of PoE 1: every base of the item classes below with DropLevel 1 to 13",
                    "# (talismans left out of the amulets). Written by tools/export_item_bases.py from the tables dumped",
                    "# by poe_data_tools; do not edit by hand. Fields are separated by tabs; \"-\" is an empty list.",
                    "#",
                    "# base <Id> <Name> <class> <Width> <Height> <DropLevel> <implicit mods> <tags> <visual identity>",
                    "#      <DamageMin> <DamageMax> <Speed ms> <Critical /100 %> <RangeMax>",
                    "#      <ArmourMin> <ArmourMax> <EvasionMin> <EvasionMax> <EnergyShieldMin> <EnergyShieldMax>",
                    "#      <IncreasedMovementSpeed> <Block> <ReqStr> <ReqDex> <ReqInt> <source rows>",
                    "#   Id, Name, class (ItemClassesKey), Width, Height, DropLevel, implicit mods (Implicit_ModsKeys, T:mods Ids),",
                    "#     tags (TagsKeys, T:tags Ids), visual identity (ItemVisualIdentity): T:baseitemtypes",
                    "#   DamageMin, DamageMax, Speed, Critical, RangeMax: T:weapontypes (0 for anything not a weapon)",
                    "#   ArmourMin .. IncreasedMovementSpeed: T:armourtypes (0 when the base has no row)",
                    "#   Block: T:shieldtypes",
                    "#   ReqStr, ReqDex, ReqInt: T:componentattributerequirements",
                    "#   source rows: baseitemtypes row, then the weapontypes, armourtypes, shieldtypes and",
                    "#     componentattributerequirements rows (\"-\" when the base has none)",
                    "#"));
            java.util.List<String> perClass = new java.util.ArrayList<>();
            int total = 0;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                perClass.add(entry.getKey() + " " + entry.getValue());
                total += entry.getValue();
            }
            header.add("# Bases per class: " + String.join(", ", perClass));
            header.add("# Total: " + total);
            header.addAll(lines.values());
            return String.join("\n", header) + "\n";
        }

        private static Map<String, Integer> byBase(java.util.List<Map<String, Object>> rows) {
            Map<String, Integer> found = new java.util.HashMap<>();
            for (int i = 0; i < rows.size(); i++) {
                found.put(GameTable.refId(rows.get(i).get("BaseItemTypesKey")), i);
            }
            return found;
        }

        private static Map<String, Object> rowOf(java.util.List<Map<String, Object>> rows, Integer number) {
            return number == null ? null : rows.get(number);
        }

        private static String rowName(Integer number) {
            return number == null ? "-" : "r" + number;
        }

        private static String listed(java.util.List<String> values) {
            return values.isEmpty() ? "-" : String.join(",", values);
        }
    }

    // Shared by the item base scenarios: the testing kit (club in the hand), notes named after the scenario.
    private abstract static class ItemBaseScript extends GemScript {
        // The 11 gear bases of the enum with the numbers ItemBase had typed in before the file:
        // damage, attack time, critical (hundredths of %), reach, width, height.
        protected static final Object[][] TYPED_BEFORE = {
                {ItemBase.DRIFTWOOD_CLUB, 6, 8, 690, 500, 11, 1, 3},
                {ItemBase.RUSTED_SWORD, 4, 9, 645, 500, 11, 1, 3},
                {ItemBase.DRIFTWOOD_MAUL, 10, 16, 769, 500, 13, 2, 4},
                {ItemBase.SPLINTERED_TOWER_SHIELD, 0, 0, 0, 0, 0, 2, 4},
                {ItemBase.IRON_HAT, 0, 0, 0, 0, 0, 2, 2},
                {ItemBase.PLATE_VEST, 0, 0, 0, 0, 0, 2, 3},
                {ItemBase.IRON_GAUNTLETS, 0, 0, 0, 0, 0, 2, 2},
                {ItemBase.IRON_GREAVES, 0, 0, 0, 0, 0, 2, 2},
                {ItemBase.RUSTIC_SASH, 0, 0, 0, 0, 0, 2, 1},
                {ItemBase.CORAL_AMULET, 0, 0, 0, 0, 0, 1, 1},
                {ItemBase.IRON_RING, 0, 0, 0, 0, 0, 1, 1}};

        protected java.util.List<String> tooltip(Item item) {
            return ItemTooltip.textOf(item, player);
        }

        protected static String lineStarting(java.util.List<String> lines, String start) {
            for (String line : lines) {
                if (line.startsWith(start)) {
                    return line;
                }
            }
            return "(none)";
        }
    }

    // AC1-AC4, AC6, AC8: the data file against the game's tables, the enum bases against the
    // file, rolled armour, and the tooltip following the loaded numbers.
    private static class ItemBasesNumbers extends ItemBaseScript {
        @Override
        protected String name() {
            return "item_bases_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "file %s read once at start in %.2f ms (under 200 = %b), %d bases",
                        BaseData.FILE, BaseData.loadMillis(), BaseData.loadMillis() < 200, BaseData.all().size()));
                long start = System.nanoTime();
                ItemBaseTables tables = new ItemBaseTables();
                note(String.format(java.util.Locale.ROOT, "tables read from %s in %.0f ms (test only): baseitemtypes %d "
                                + "rows, weapontypes %d, armourtypes %d, shieldtypes %d, componentattributerequirements %d",
                        GameTable.FOLDER, (System.nanoTime() - start) / 1e6, tables.bases.size(), tables.weaponRows.size(),
                        tables.armourRows.size(), tables.shieldRows.size(), tables.requirementRows.size()));
                writeRebuilt(tables);
                countsByClass(tables);
                everyLine(tables);
                samples(tables);
                enumBases();
                rolledArmour();
                dataDriven();
                attacks();
            });
            then(2, () -> FrameCapture.request("item_bases_numbers"));
        }

        // The file as the export script writes it, rebuilt from the tables, next to the notes.
        private void writeRebuilt(ItemBaseTables tables) {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of(folder, "item_bases_from_tables.txt"),
                        tables.fileText());
            } catch (java.io.IOException e) {
                note("could not write item_bases_from_tables.txt: " + e.getMessage());
            }
        }

        // AC1.
        private void countsByClass(ItemBaseTables tables) {
            Map<String, Integer> inFile = new java.util.LinkedHashMap<>();
            for (BaseData base : BaseData.all()) {
                inFile.merge(base.itemClass(), 1, Integer::sum);
            }
            int fileTotal = 0;
            int tableTotal = 0;
            int fileWeapons = 0;
            int weaponClasses = 0;
            boolean allEqual = true;
            for (Map.Entry<String, Integer> entry : tables.counts.entrySet()) {
                int file = inFile.getOrDefault(entry.getKey(), 0);
                boolean equal = file == entry.getValue();
                allEqual &= equal;
                fileTotal += file;
                tableTotal += entry.getValue();
                if (ItemBaseTables.WEAPON_CLASSES.contains(entry.getKey())) {
                    fileWeapons += file;
                    weaponClasses += file > 0 ? 1 : 0;
                }
                note("AC1 class " + entry.getKey() + ": file " + file + ", T:baseitemtypes DropLevel 1-13 " + entry.getValue()
                        + (entry.getKey().equals("Amulet") ? " (" + tables.talismans + " talismans removed)" : "")
                        + ": equal = " + equal);
            }
            note("AC1 total: file " + fileTotal + ", table " + tableTotal + ": equal = " + (fileTotal == tableTotal)
                    + "; every class equal = " + allEqual + "; classes in the file that are not kept: "
                    + notKept(inFile.keySet()));
            Object[][] todo = {{"Helmet", 14}, {"Body Armour", 13}, {"Gloves", 13}, {"Boots", 13}, {"Shield", 13},
                    {"Belt", 8}, {"Ring", 12}, {"Quiver", 10}};
            for (Object[] row : todo) {
                int file = inFile.getOrDefault((String) row[0], 0);
                note("AC1 TODO count " + row[0] + ": TODO " + row[1] + ", file " + file + ", difference "
                        + (file - (int) row[1]));
            }
            note("AC1 TODO count weapons: TODO 47 of 15 classes, file " + fileWeapons + " of " + weaponClasses
                    + " classes with a base, difference " + (fileWeapons - 47) + "; per weapon class: "
                    + perClass(inFile, ItemBaseTables.WEAPON_CLASSES));
            int fishingRods = 0;
            for (Map<String, Object> row : tables.bases) {
                int level = GameTable.number(row, "DropLevel");
                if ("FishingRod".equals(GameTable.refId(row.get("ItemClassesKey"))) && level >= 1 && level <= 13) {
                    fishingRods++;
                }
            }
            note("AC1 the 15th weapon class: Rune Dagger has " + inFile.getOrDefault("Rune Dagger", 0)
                    + " base(s) of DropLevel 1-13, FishingRod " + fishingRods + " (not kept)");
            StringBuilder special = new StringBuilder();
            int count = 0;
            for (BaseData base : BaseData.all()) {
                if (base.tags().contains("not_for_sale") || base.id().contains("Royale")) {
                    count++;
                    special.append(special.length() == 0 ? "" : "; ").append(base.name()).append(" (")
                            .append(base.itemClass()).append(", ").append(base.id()).append(", tags ")
                            .append(base.tags()).append(')');
                }
            }
            note("AC1 bases of the file tagged not_for_sale or from the Royale mode (kept: the spec keeps every "
                    + "DropLevel 1-13 base; they explain the weapon difference): " + count + ": " + special);
        }

        private static String notKept(java.util.Set<String> classes) {
            java.util.List<String> other = new java.util.ArrayList<>(classes);
            other.removeAll(ItemBaseTables.WEAPON_CLASSES);
            other.removeAll(ItemBaseTables.OTHER_CLASSES);
            return other.isEmpty() ? "none" : other.toString();
        }

        private static String perClass(Map<String, Integer> counts, java.util.List<String> classes) {
            StringBuilder text = new StringBuilder();
            for (String itemClass : classes) {
                text.append(text.length() == 0 ? "" : ", ").append(itemClass).append(' ')
                        .append(counts.getOrDefault(itemClass, 0));
            }
            return text.toString();
        }

        // Every line of the file against the line rebuilt from the tables.
        private void everyLine(ItemBaseTables tables) {
            int mismatches = 0;
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (BaseData base : BaseData.all()) {
                seen.add(base.id());
                String expected = tables.lines.get(base.id());
                if (!base.toLine().equals(expected)) {
                    mismatches++;
                    if (mismatches <= 5) {
                        note("line differs: file \"" + base.toLine() + "\" tables \"" + expected + "\"");
                    }
                }
            }
            int missing = 0;
            for (String id : tables.lines.keySet()) {
                missing += seen.contains(id) ? 0 : 1;
            }
            note("AC1/AC2 every line of " + BaseData.FILE + " rebuilt from the tables: " + BaseData.all().size()
                    + " lines checked, mismatches = " + mismatches + ", bases of the tables missing from the file = "
                    + missing + ": equal = " + (mismatches == 0 && missing == 0));
        }

        // AC2: five bases with every column.
        private void samples(ItemBaseTables tables) {
            // The pure evasion and pure energy shield bodies of the lowest DropLevel (the tables
            // have none of DropLevel 1: Shabby Jerkin is 2, Simple Robe 3).
            BaseData evasion = null;
            BaseData energyShield = null;
            int dropLevelOne = 0;
            for (BaseData base : BaseData.all()) {
                if (!base.itemClass().equals("Body Armour")) {
                    continue;
                }
                boolean pureEvasion = base.evasionMin() > 0 && base.armourMin() == 0 && base.energyShieldMin() == 0;
                boolean pureEnergyShield = base.energyShieldMin() > 0 && base.armourMin() == 0 && base.evasionMin() == 0;
                if ((pureEvasion || pureEnergyShield) && base.dropLevel() == 1) {
                    dropLevelOne++;
                }
                if (pureEvasion && (evasion == null || base.dropLevel() < evasion.dropLevel())) {
                    evasion = base;
                }
                if (pureEnergyShield && (energyShield == null || base.dropLevel() < energyShield.dropLevel())) {
                    energyShield = base;
                }
            }
            note("AC2 evasion or energy shield body armours of DropLevel 1 in the file: " + dropLevelOne
                    + "; samples are the lowest: " + (evasion == null ? "none" : evasion.name() + " (DropLevel "
                    + evasion.dropLevel() + ")") + " and " + (energyShield == null ? "none" : energyShield.name()
                    + " (DropLevel " + energyShield.dropLevel() + ")"));
            java.util.List<BaseData> five = new java.util.ArrayList<>(java.util.List.of(BaseData.byName("Driftwood Club"),
                    BaseData.byName("Plate Vest"), BaseData.byName("Splintered Tower Shield")));
            five.add(evasion);
            five.add(energyShield);
            String[] columns = {"Id", "Name", "class", "Width", "Height", "DropLevel", "Implicit_ModsKeys", "TagsKeys",
                    "ItemVisualIdentity", "DamageMin", "DamageMax", "Speed", "Critical", "RangeMax", "ArmourMin",
                    "ArmourMax", "EvasionMin", "EvasionMax", "EnergyShieldMin", "EnergyShieldMax",
                    "IncreasedMovementSpeed", "Block", "ReqStr", "ReqDex", "ReqInt", "rows"};
            for (BaseData base : five) {
                if (base == null) {
                    note("AC2 sample missing  <-- WRONG");
                    continue;
                }
                String[] file = base.toLine().split("\t");
                String[] table = tables.lines.getOrDefault(base.id(), "").split("\t");
                StringBuilder text = new StringBuilder();
                boolean equal = file.length == table.length;
                for (int i = 1; i < file.length; i++) {
                    String fromTable = i < table.length ? table[i] : "?";
                    equal &= file[i].equals(fromTable);
                    text.append(i == 1 ? "" : "; ").append(columns[i - 1]).append(' ').append(file[i])
                            .append(file[i].equals(fromTable) ? "" : " (table " + fromTable + ")");
                }
                note(String.format(java.util.Locale.ROOT, "AC2 %s: %s; critical %.2f %%, %.2f attacks/s: equal = %b",
                        base.name(), text, base.critical() / 100.0, base.speed() > 0 ? 1000.0 / base.speed() : 0, equal));
            }
        }

        // AC3: the 11 gear bases of the enum against the file and the numbers typed before.
        private void enumBases() {
            int mismatches = 0;
            for (Object[] typed : TYPED_BEFORE) {
                ItemBase base = (ItemBase) typed[0];
                BaseData data = base.getData();
                int[] mine = {base.getMinDamage(), base.getMaxDamage(), base.getAttackTimeMillis(),
                        (int) Math.round(base.getCriticalChance() * 100), base.getReach(), base.getWidth(), base.getHeight()};
                int[] file = {data.damageMin(), data.damageMax(), data.speed(), data.critical(), data.rangeMax(),
                        data.width(), data.height()};
                boolean sameAsFile = java.util.Arrays.equals(mine, file) && base.getDisplayName().equals(data.name());
                boolean sameAsTyped = true;
                for (int i = 0; i < 7; i++) {
                    sameAsTyped &= mine[i] == (int) typed[i + 1];
                }
                mismatches += (sameAsFile ? 0 : 1) + (sameAsTyped ? 0 : 1);
                note("AC3 " + base + " \"" + base.getDisplayName() + "\" (" + data.id() + "): damage " + mine[0] + "-"
                        + mine[1] + ", speed " + mine[2] + " ms, critical " + mine[3] + ", reach " + mine[4] + ", size "
                        + mine[5] + "x" + mine[6] + "; file " + file[0] + "-" + file[1] + ", " + file[2] + ", " + file[3]
                        + ", " + file[4] + ", " + file[5] + "x" + file[6] + ": equal = " + sameAsFile
                        + "; same as the numbers typed before = " + sameAsTyped + "; armour " + data.armourMin() + "-"
                        + data.armourMax() + ", block " + data.block() + ", requires level " + data.dropLevel() + ", "
                        + data.reqStr() + " Str, " + data.reqDex() + " Dex, " + data.reqInt() + " Int");
            }
            note("AC3 enum gear bases against the file: mismatches = " + mismatches);
        }

        // AC4: 1000 Plate Vests, then one of armour 25 worn.
        private void rolledArmour() {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            long total = 0;
            int outside = 0;
            int[] seen = new int[28];
            for (int i = 0; i < 1000; i++) {
                int armour = new Item(ItemBase.PLATE_VEST).getArmour();
                min = Math.min(min, armour);
                max = Math.max(max, armour);
                total += armour;
                if (armour < 19 || armour > 27) {
                    outside++;
                } else {
                    seen[armour]++;
                }
            }
            double mean = total / 1000.0;
            note(String.format(java.util.Locale.ROOT, "AC4 1000 Plate Vests (ArmourMin 19, ArmourMax 27, rolled when "
                            + "made: Item.armour): min %d (19 or 20 = %b), max %d (26 or 27 = %b), mean %.3f (within 1 of 23 "
                            + "= %b), outside 19-27: %d; count of each value 19..27: %s",
                    min, min == 19 || min == 20, max, max == 26 || max == 27, mean, Math.abs(mean - 23) <= 1, outside,
                    java.util.Arrays.toString(java.util.Arrays.copyOfRange(seen, 19, 28))));
            Item vest = new Item(ItemBase.PLATE_VEST);
            int tries = 1;
            while (vest.getArmour() != 25) {
                vest = new Item(ItemBase.PLATE_VEST);
                tries++;
            }
            Equipment equipment = player.getEquipment();
            Item wornBefore = equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            double before = player.getArmour();
            StringBuilder sources = new StringBuilder();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                double flat = player.getStats().flatFrom(Stat.ARMOUR, "item:" + slot.name());
                if (flat != 0) {
                    sources.append(slot).append(' ').append(flat).append("; ");
                }
            }
            equipment.equip(EquipmentSlot.BODY_ARMOUR, vest);
            double after = player.getArmour();
            note(String.format(java.util.Locale.ROOT, "AC4 level %d %s: armour before %.1f (body slot emptied, was %s; "
                            + "other item sources: %s; no armour from the class or passives), vest of rolled armour %d "
                            + "(made after %d tries) worn: after %.1f, raised by %.1f (25 = %b); tooltip line \"%s\"",
                    player.getLevel(), player.getCharacterClass().getDisplayName(), before,
                    wornBefore == null ? "empty" : wornBefore.getName(), sources.length() == 0 ? "none" : sources,
                    vest.getArmour(), tries, after, after - before, Math.abs(after - before - 25) < 1e-9,
                    lineStarting(tooltip(vest), "Armour")));
            equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            if (wornBefore != null) {
                equipment.equip(EquipmentSlot.BODY_ARMOUR, wornBefore);
            }
        }

        // AC6: the club's damage changed in the loaded data shows in the tooltip, then put back.
        private void dataDriven() {
            BaseData original = BaseData.get(ItemBase.DRIFTWOOD_CLUB.getData().id());
            String before = lineStarting(tooltip(club), "Physical Damage");
            BaseData.replace(original.withDamage(20, 30));
            String changed = lineStarting(tooltip(club), "Physical Damage");
            int changedMin = player.getAttackMinDamage();
            int changedMax = player.getAttackMaxDamage();
            BaseData.restore();
            String after = lineStarting(tooltip(club), "Physical Damage");
            note("AC6 club tooltip line before \"" + before + "\"; after BaseData.replace(club damage 20-30) \"" + changed
                    + "\" (reads \"Physical Damage: 20-30\" = " + changed.equals("Physical Damage: 20-30")
                    + "; the player's attack then rolls " + changedMin + "-" + changedMax + "); after BaseData.restore() \""
                    + after + "\" (6-8 again = " + after.equals("Physical Damage: 6-8") + ")");
        }

        // AC8: the club in the hand still attacks for 6-8 every 690 ms.
        private void attacks() {
            note("AC8 " + club.getName() + " in the main hand: attack damage " + player.getAttackMinDamage() + "-"
                    + player.getAttackMaxDamage() + ", attack time " + player.getAttackTimeMillis() + " ms, reach "
                    + player.getReachUnits() + " units: 6-8 at 690 ms = " + (player.getAttackMinDamage() == 6
                    && player.getAttackMaxDamage() == 8 && player.getAttackTimeMillis() == 690));
        }
    }

    // AC5: the tooltips of a club, a Plate Vest and a Splintered Tower Shield in the bag.
    private static class ItemBasesTooltips extends ItemBaseScript {
        @Override
        protected String name() {
            return "item_bases_tooltips";
        }

        @Override
        protected void script() {
            Item clubInBag = new Item(ItemBase.DRIFTWOOD_CLUB);
            Item vest = new Item(ItemBase.PLATE_VEST);
            Item shield = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
            then(1, () -> {
                put(clubInBag, 0, 0);
                put(vest, 2, 0);
                put(shield, 5, 0);
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            Object[][] shots = {{clubInBag, 0, 0, "item_bases_tooltips"}, {vest, 2, 0, "item_bases_tooltips_b"},
                    {shield, 5, 0, "item_bases_tooltips_c"}};
            for (Object[] shot : shots) {
                Item item = (Item) shot[0];
                then(2, () -> placeMouse(panel.cellCentre((int) shot[1], (int) shot[2])));
                then(3, () -> {
                    FrameCapture.request((String) shot[3]);
                    note("AC5 " + shot[3] + ": inventory open = " + panel.isOpen() + ", mouse on the "
                            + item.getName() + " = " + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == item)
                            + " (rolled armour " + item.getArmour() + "); tooltip lines: " + tooltip(item));
                });
            }
        }
    }

    // AC7: 40 gear items of the enum bases in the open bag, the mouse moved over each in turn.
    private static class ItemBasesFrameTime extends ItemBaseScript {
        private final java.util.List<java.awt.Point> spots = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "item_bases_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            // A new item every 7 updates: all 42 are visited in the 300 updates.
            placeMouse(spots.get(updates / 7 % spots.size()));
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                java.util.List<ItemBase> bases = new java.util.ArrayList<>(java.util.List.of(ItemBase.DRIFTWOOD_CLUB,
                        ItemBase.RUSTED_SWORD, ItemBase.IRON_HAT, ItemBase.IRON_GAUNTLETS, ItemBase.IRON_GREAVES,
                        ItemBase.RUSTIC_SASH, ItemBase.RUSTIC_SASH));
                for (int i = 0; i < 33; i++) {
                    bases.add(i % 2 == 0 ? ItemBase.IRON_RING : ItemBase.CORAL_AMULET);
                }
                int placed = 0;
                for (ItemBase base : bases) {
                    placed += bag.add(new Item(base)) ? 1 : 0;
                }
                for (Inventory.Placed item : bag.getItems()) {
                    spots.add(panel.cellCentre(item.column(), item.row()));
                }
                // The three bases too big for a full bag are worn and pointed at too.
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, new Item(ItemBase.PLATE_VEST));
                player.getEquipment().equip(EquipmentSlot.OFF_HAND, new Item(ItemBase.SPLINTERED_TOWER_SHIELD));
                spots.add(panel.slotCentre(EquipmentSlot.BODY_ARMOUR));
                spots.add(panel.slotCentre(EquipmentSlot.OFF_HAND));
                if (!panel.isOpen()) {
                    panel.toggle();
                }
                note(String.format(java.util.Locale.ROOT, "setup: %d of %d gear items placed in the bag (%d in it), Plate "
                                + "Vest and Splintered Tower Shield worn (the Driftwood Maul's 2x4 does not fit beside them); "
                                + "%d spots pointed at in turn; %s read in %.2f ms at start (under 200 = %b)",
                        placed, bases.size(), bag.getItems().size(), spots.size(), BaseData.FILE, BaseData.loadMillis(),
                        BaseData.loadMillis() < 200));
            });
            then(5, () -> {
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("item_bases_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC7 inventory open, 40 gear items, mouse over a new one every 7 updates", measured));
                note(frameLimits("AC7", measured));
            });
        }
    }
}
