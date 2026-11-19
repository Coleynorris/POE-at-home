package Exile;

import Engine.FrameCapture;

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
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 60) {
                FrameCapture.request("zone_start");
                FrameCapture.note("zone " + game.getCurrentZone().getInstance().getArea().getName()
                        + ", player at " + Math.round(game.getPlayer().getFeetX())
                        + "," + Math.round(game.getPlayer().getFeetY()));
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
                zone.getInstance().getMonsters().add(monster);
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
                            "%s: checks: life %.2f = %.2f (with modifiers) x %.2f (+%.0f%% final) -> %b; "
                                    + "experience %.1f%% = %.0f%% x %.2f (+%.0f%%) -> %b; "
                                    + "movement %.3f = %.3f x %.2f (+%.0f%%) -> %b",
                            shot, monster.getMaximumLife(), monster.getLifeBeforeRarity(), 1 + rules.lifeFinal() / 100,
                            rules.lifeFinal(),
                            close(monster.getMaximumLife(), monster.getLifeBeforeRarity() * (1 + rules.lifeFinal() / 100)),
                            monster.getExperiencePercent(), normal.getExperiencePercent(), 1 + rules.experience() / 100,
                            rules.experience(),
                            close(monster.getExperiencePercent(), normal.getExperiencePercent() * (1 + rules.experience() / 100)),
                            monster.getSpeed(), normal.getSpeed(), 1 + rules.movement() / 100, rules.movement(),
                            close(monster.getSpeed(), normal.getSpeed() * (1 + rules.movement() / 100))));
                    if (monster.getModifierNames().contains("Fecund")) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: Fecund: life before the rarity bonus %.2f = normal %.2f x 1.40 -> %b",
                                shot, monster.getLifeBeforeRarity(), normal.getMaximumLife(),
                                close(monster.getLifeBeforeRarity(), normal.getMaximumLife() * 1.4)));
                    }
                }
            } else if (updatesInZone == 42) {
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
            instance.getMonsters().add(target);
            item = new GroundItem(new ItemGenerator(new java.util.Random(7)).random(),
                    player.getFeetX() - 200, player.getFeetY() + 120);
            instance.getGroundItems().add(item);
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
                zone.getInstance().getMonsters().add(monster);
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
                    int expected = (int) Math.round((monster.attackCooldown
                            + monster.getStateDuration(Creature.State.ATTACK)) / monster.getAttackSpeed());
                    FrameCapture.note("monster: second swing starts at update " + updatesInZone);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "monster: updates between swings %d, expected round((%d + %d) / %.2f) = %d -> %b",
                            updatesInZone - firstSwing, monster.attackCooldown,
                            monster.getStateDuration(Creature.State.ATTACK), monster.getAttackSpeed(), expected,
                            updatesInZone - firstSwing == expected));
                    // Done with it: taken away so nothing hits the player during the flask test.
                    zone.getInstance().getMonsters().remove(monster);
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
                instance.getMonsters().removeIf(monster -> !monster.isUnique());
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
                        + "energy shield %.2f, experience %.1f%% of a level 1 monster = %.1f per kill at player level %d, "
                        + "movement %.3f px/update, attack speed x%.2f, damage x%.3f (%.2f-%.2f), "
                        + "physical reduction %.0f%%, evasion %.0f (player hits %.0f%%), "
                        + "resistances fire/cold/lightning %.0f/%.0f/%.0f%%, added as fire/cold/lightning %.0f/%.0f/%.0f%%",
                monster.getRarity(), monster.getName(), monster.getTypeName(), monster.getModifierNames(),
                monster.getMaximumLife(), monster.getBaseLife(), monster.getLifeBeforeRarity(),
                monster.getMaximumEnergyShield(), monster.getExperiencePercent(),
                Experience.forKill(1, player.getLevel(), monster.getExperiencePercent()), player.getLevel(),
                monster.getSpeed(), monster.getAttackSpeed(), monster.getDamageMultiplier(),
                monster.getMinDamage() * monster.getDamageMultiplier(), monster.getMaxDamage() * monster.getDamageMultiplier(),
                monster.getPhysicalReduction(), monster.getEvasion(),
                100 * monster.chanceToBeHit(player.getStats().get(Stat.ACCURACY)),
                resist[0], resist[1], resist[2], added[0], added[1], added[2]);
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }
}
