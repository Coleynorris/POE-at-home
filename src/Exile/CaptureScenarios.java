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
