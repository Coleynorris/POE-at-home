package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterPack;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAt;

// The capture scenarios of spec 001-magic-rare-monsters:
// Magic and rare monsters, monster packs and the target name plate.
public final class Spec001MagicRareMonsters {
    private Spec001MagicRareMonsters() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("target_normal", () -> new TargetMonster(Rarity.NORMAL));
        registry.register("target_magic", () -> new TargetMonster(Rarity.MAGIC));
        registry.register("target_rare", () -> new TargetMonster(Rarity.RARE));
        registry.register("monster_packs", MonsterPacks::new);
    }

    // One monster of a rarity placed 250 px right of the player, idle (it doesn't notice
    // the player), the mouse on it: its name plate shows at the top of the screen.
    // The notes give its values next to those of a normal Drowned, to check the bonuses.
    static class TargetMonster implements CaptureScenario {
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
                monster.setNoticeRange(0);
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

    // Logs every pack of the Twilight Strand, shoots a magic pack and a rare-led pack
    // (the mouse on one of their monsters), then leaves and comes back as the L key does
    // and checks the instance still has the same packs.
    static class MonsterPacks implements CaptureScenario {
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
                monster.setNoticeRange(0);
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
}
