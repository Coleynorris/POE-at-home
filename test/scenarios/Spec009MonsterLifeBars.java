package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Creature;
import Exile.actors.Hillock;
import Exile.actors.Monster;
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
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec001MagicRareMonsters.TargetMonster;
import scenarios.SpecMisc.ZoneStart;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.pointAt;

// The capture scenarios of spec 009-monster-life-bars:
// Hurt or hovered monsters show a small life bar over their head.
public final class Spec009MonsterLifeBars {
    private Spec009MonsterLifeBars() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("life_bars", Spec009MonsterLifeBars::zoneStartThenLifeBars);
    }

    static CaptureScenario zoneStartThenLifeBars() {
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "target_normal", "life_bars"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new,
                        () -> new TargetMonster(Rarity.NORMAL), LifeBars::new));
    }

    // Small life bars over the monsters' heads. Three normal Drowned 150 px apart, right of
    // the player, that stand still: the left one untouched, the middle one at half life, the
    // right one untouched under the mouse. Then the middle one is killed, the right one put
    // at 1 life, and Hillock, hurt, is put in and out of his boss bar's range.
    static class LifeBars implements CaptureScenario {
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
            boolean shown = zone.getRenderer().showsLifeBar(monster);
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
                    hillock.getLife(), hillock.getMaximumLife(), HILLOCK_IN_RANGE, zone.getRenderer().showsLifeBar(hillock)));
            hillock.placeAt(player.getFeetX() + HILLOCK_OUT_OF_RANGE, player.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT, "hillock: life %.0f / %.0f, %.0f px from the player:"
                            + " no boss bar, hillock mini bar = %b",
                    hillock.getLife(), hillock.getMaximumLife(), HILLOCK_OUT_OF_RANGE, zone.getRenderer().showsLifeBar(hillock)));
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
}
