package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Cannibal;
import Exile.actors.Creature;
import Exile.actors.Monster;
import java.util.Locale;
import static scenarios.Spec134KelpShoreCrabMonsters.logHits;
import static scenarios.Spec134KelpShoreCrabMonsters.logKinds;
import static scenarios.Spec134KelpShoreCrabMonsters.logLevelTwo;
import static scenarios.Spec134KelpShoreCrabMonsters.logRolls;
import static scenarios.Spec134KelpShoreCrabMonsters.logTags;

// The capture scenarios of spec 144-cannibal-monsters: the male Cannibal (T:monstervarieties r2964) and the female
// Cannibal (r2924) of The Coast as melee monsters with their own numbers, shown on The Twilight Strand at level 2.
// The measuring is spec 134's (its logging helpers and its MonsterFight).
public final class Spec144CannibalMonsters {
    private static final int COAST_LEVEL = 2;
    private static final Cannibal.Variety[] SEXES = {Cannibal.Variety.MALE, Cannibal.Variety.FEMALE};
    private static final String[] KEYS = {"Cannibal (male)", "Cannibal (female)"};

    private Spec144CannibalMonsters() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_stats", CannibalStats::new);
        registry.register("cannibal_fight", CannibalFight::new);
    }

    // AC1 to AC4: the kind lines, the tags, the level 2 numbers, the hits, and one Cannibal of each sex built at
    // level 2 (not placed).
    static class CannibalStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logKinds(new String[]{KEYS[0], KEYS[1], Monster.KIND, "Kelp Crab"});
                logTags(KEYS);
                logLevelTwo(KEYS);
                logHits(KEYS);
                for (Cannibal.Variety sex : SEXES) {
                    logRolls(sex.kind(), new Cannibal(0, 0, 1440 + sex.ordinal(), COAST_LEVEL, sex));
                }
                logObjects(SEXES, 1442);
                FrameCapture.request("cannibal_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC4: one Cannibal of each variety built at level 2 (seed: the first one's seed, plus the variety's
        // ordinal). Spec 145 calls it too.
        static void logObjects(Cannibal.Variety[] varieties, long seed) {
            for (Cannibal.Variety sex : varieties) {
                Cannibal made = new Cannibal(0, 0, seed + sex.ordinal(), COAST_LEVEL, sex);
                FrameCapture.note(String.format(Locale.ROOT, "AC4: %s: getName() \"%s\", kind key \"%s\", walk sheet %s, "
                                + "attack sheet %s, speed %.3f px per update, attackReach %.1f, hitReach %.1f, hitMoment "
                                + "%.3f, evasion %.1f, armour %.1f, accuracy %.1f, maximum life %.0f, experience %.0f, "
                                + "attack time %d updates", sex, made.getName(), made.getKind().name(),
                        sex.sheet(Creature.State.WALK), sex.sheet(Creature.State.ATTACK), made.getSpeed(),
                        made.getAttackReach(), made.getHitReach(), made.getHitMoment(), made.getEvasion(),
                        made.getArmour(), made.getAccuracy(), made.getMaximumLife(), made.getExperience(),
                        made.getAttackRestUpdates()));
            }
        }
    }

    // AC5 to AC8: the male, then the female, walks to the standing Marauder, swings three times and is killed; then 8
    // Cannibals (4 of each sex) chase and swing at him for 300 updates. Shots: the female walking, the male in his
    // second swing, the dead male.
    static class CannibalFight extends Spec134KelpShoreCrabMonsters.MonsterFight {
        CannibalFight() {
            super("cannibal", "Cannibals", KEYS,
                    (index, x, y, seed) -> new Cannibal(x, y, seed, COAST_LEVEL, SEXES[index]), 1444, 1450, 1, 0, 0);
        }
    }
}
