package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.GameFiles;
import Exile.actors.Cannibal;
import Exile.actors.Creature;
import Exile.tools.TableAudit;
import java.util.Locale;
import static scenarios.Spec134KelpShoreCrabMonsters.logHits;
import static scenarios.Spec134KelpShoreCrabMonsters.logKinds;
import static scenarios.Spec134KelpShoreCrabMonsters.logLevelTwo;
import static scenarios.Spec134KelpShoreCrabMonsters.logRolls;
import static scenarios.Spec134KelpShoreCrabMonsters.logTags;

// The capture scenarios of spec 151-cannibal-firethrower-monsters: the fire-throwing male Cannibal
// (T:monstervarieties r2967) and female Cannibal (r2931) of The Coast as melee monsters with their own numbers, shown on
// The Twilight Strand at level 2. The measuring is spec 134's (its logging helpers and its MonsterFight) and spec 144's
// (its object line).
public final class Spec151CannibalFireThrowerMonsters {
    private static final int COAST_LEVEL = 2;
    private static final Cannibal.Variety[] SEXES = {Cannibal.Variety.FIRE_THROWER_MALE,
            Cannibal.Variety.FIRE_THROWER_FEMALE};
    private static final String[] KEYS = {"Cannibal fire-thrower (male)", "Cannibal fire-thrower (female)"};

    private Spec151CannibalFireThrowerMonsters() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("firethrower_stats", FireThrowerStats::new);
        registry.register("firethrower_fight", FireThrowerFight::new);
    }

    // AC1, AC3 and AC4: the kind lines (and the unchanged male Cannibal and Fire-eater), the tags, the snapshot's lines
    // of the two kinds, the level 2 numbers and hits, and one fire-thrower of each sex and one plain male Cannibal
    // built at level 2 (not placed).
    static class FireThrowerStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logKinds(new String[]{KEYS[0], KEYS[1], "Cannibal (male)", "Cannibal Fire-eater"});
                logTags(KEYS);
                logSnapshot();
                logLevelTwo(KEYS);
                logHits(KEYS);
                for (Cannibal.Variety sex : SEXES) {
                    logRolls(sex.kind(), new Cannibal(0, 0, 1510 + sex.ordinal(), COAST_LEVEL, sex));
                }
                Cannibal.Variety[] objects = {SEXES[0], SEXES[1], Cannibal.Variety.MALE};
                Spec144CannibalMonsters.CannibalStats.logObjects(objects, 1515);
                for (Cannibal.Variety variety : objects) {
                    FrameCapture.note(String.format(Locale.ROOT, "AC4: %s: throwsRocks() %b, death sheet %s",
                            variety, variety.throwsRocks(), variety.sheet(Creature.State.DEATH)));
                }
                FrameCapture.request("firethrower_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC1: the lines of the committed table snapshot whose key is one of the two kinds.
        private static void logSnapshot() {
            for (String key : KEYS) {
                int count = 0;
                for (String line : GameFiles.readLines(TableAudit.SNAPSHOT)) {
                    if (line.startsWith("monster_kind;" + key + ";")) {
                        count++;
                        FrameCapture.note("AC1: snapshot line " + count + ": " + line);
                    }
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC1: table_snapshot.txt has %d lines of \"%s\"", count,
                        key));
            }
        }
    }

    // AC5 to AC8: the male, then the female fire-thrower walks to the standing Marauder, swings three times and is
    // killed; then 8 of them (4 of each sex) chase and swing at him for 300 updates. Shots: the female walking, the male
    // in his second swing, the dead male. On top of spec 134's measuring, AC5's rocks thrown from placement to the
    // first swing.
    static class FireThrowerFight extends Spec134KelpShoreCrabMonsters.MonsterFight {
        // The two fighters of the walk-in (the first two the maker makes; the crowd comes after), and whether each
        // one's first swing has been logged.
        private final Cannibal[] fighters;
        private final boolean[] logged = new boolean[SEXES.length];

        FireThrowerFight() {
            this(new Cannibal[SEXES.length], new int[1]);
        }

        // fighters: filled by the maker with the first two it makes; made: how many it has made.
        private FireThrowerFight(Cannibal[] fighters, int[] made) {
            super("firethrower", "fire-throwers", KEYS, (index, x, y, seed) -> {
                Cannibal one = new Cannibal(x, y, seed, COAST_LEVEL, SEXES[index]);
                if (made[0] < fighters.length) {
                    fighters[made[0]] = one;
                }
                made[0]++;
                return one;
            }, 1520, 1525, 1, 0, 0);
            this.fighters = fighters;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            for (int i = 0; i < fighters.length; i++) {
                Cannibal one = fighters[i];
                // Its first melee swing (since spec 152 a fire throw may come first on its way in).
                if (one != null && !logged[i] && one.getState() == Creature.State.ATTACK && !one.isThrowing()) {
                    logged[i] = true;
                    FrameCapture.note(String.format(Locale.ROOT, "firethrower_fight: AC5 %s rocks thrown "
                                    + "(getThrowsMade) from placement to its first swing: %d; throwsRocks() %b; burning "
                                    + "wood thrown (getFireThrowsMade, spec 152): %d", KEYS[i], one.getThrowsMade(),
                            one.getVariety().throwsRocks(), one.getFireThrowsMade()));
                }
            }
        }
    }
}
