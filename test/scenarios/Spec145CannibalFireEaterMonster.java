package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Cannibal;
import Exile.actors.Monster;
import static scenarios.Spec134KelpShoreCrabMonsters.logHits;
import static scenarios.Spec134KelpShoreCrabMonsters.logKinds;
import static scenarios.Spec134KelpShoreCrabMonsters.logLevelTwo;
import static scenarios.Spec134KelpShoreCrabMonsters.logRolls;
import static scenarios.Spec134KelpShoreCrabMonsters.logTags;

// The capture scenarios of spec 145-cannibal-fire-eater-monster: the Cannibal Fire-eater of The Coast
// (T:monstervarieties r2992, type r1183) as a melee monster with his own numbers, shown on The Twilight Strand at
// level 2. The measuring is spec 134's (its logging helpers and its MonsterFight) and spec 144's (its object line).
public final class Spec145CannibalFireEaterMonster {
    private static final int COAST_LEVEL = 2;
    private static final String KEY = "Cannibal Fire-eater";

    private Spec145CannibalFireEaterMonster() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("fireeater_stats", FireEaterStats::new);
        registry.register("fireeater_fight", FireEaterFight::new);
    }

    // AC1 to AC4: his kind line and the unchanged male Cannibal and Drowned, his tags, his level 2 numbers and hits,
    // and one Fire-eater and one male Cannibal built at level 2 (not placed).
    static class FireEaterStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logKinds(new String[]{KEY, "Cannibal (male)", Monster.KIND});
                logTags(new String[]{KEY});
                logLevelTwo(new String[]{KEY});
                logHits(new String[]{KEY});
                logRolls(KEY, new Cannibal(0, 0, 1450, COAST_LEVEL, Cannibal.Variety.FIRE_EATER));
                Spec144CannibalMonsters.CannibalStats.logObjects(
                        new Cannibal.Variety[]{Cannibal.Variety.FIRE_EATER, Cannibal.Variety.MALE}, 1452);
                FrameCapture.request("fireeater_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }
    }

    // AC5 to AC8: one Fire-eater walks to the standing Marauder, swings three times and is killed; then 8 Fire-eaters
    // chase and swing at him for 300 updates. Shots: him walking, in his second swing, and dead.
    static class FireEaterFight extends Spec134KelpShoreCrabMonsters.MonsterFight {
        FireEaterFight() {
            super("fireeater", "Fire-eaters", new String[]{KEY},
                    (index, x, y, seed) -> new Cannibal(x, y, seed, COAST_LEVEL, Cannibal.Variety.FIRE_EATER),
                    1455, 1460, 0, 0, 0);
        }
    }
}
