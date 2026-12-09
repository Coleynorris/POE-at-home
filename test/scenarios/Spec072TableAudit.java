package scenarios;

import Exile.world.AreaGraph;
import Exile.items.BaseData;
import Exile.items.ItemMod;
import Exile.actors.NpcTalk;
import Exile.actors.PassiveTree;
import Exile.actors.Player;
import Exile.world.QuestLog;
import Exile.items.QuestRewards;
import Exile.tools.TableAudit;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 072-table-audit:
// Check the game's numbers against the game tables in one audit scenario.
public final class Spec072TableAudit {
    private Spec072TableAudit() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("table_audit", TableAuditRun::new);
        registry.register("table_audit_frame_time", TableAuditFrameTime::new);
    }

    // Spec 072 AC1-AC6, AC9: the Strand of a new game with the normal kit; the shot first (nothing new
    // is drawn), then the audit of the game's loaded numbers against the committed snapshot, its lines,
    // the self-test, and table_audit.txt (every line) next to the notes.
    static class TableAuditRun implements CaptureScenario {
        private static final String SCRIPT = "python -X utf8 tools/export_table_snapshot.py "
                + "C:/Projects/poe-extract/out/tables/data";
        private int step;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        private static void note(String text) {
            FrameCapture.note("table_audit: " + text);
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone < 60) {
                return;
            }
            if (step == 0) {
                note("AC9 the Strand at the start of a new game with the normal kit, HUD on: shot table_audit");
                FrameCapture.request("table_audit");
            } else if (step == 1) {
                audit(game);
            } else {
                game.stop();
            }
            step++;
        }

        private static int valueLines(java.util.List<String> lines) {
            int count = 0;
            for (String line : lines) {
                count += line.isBlank() || line.startsWith("#") ? 0 : 1;
            }
            return count;
        }

        private void audit(ExileGame game) {
            java.util.List<String> snapshot = TableAudit.readSnapshot();
            java.util.List<String> exceptions = TableAudit.readExceptions();
            String writer = snapshot.isEmpty() ? "" : snapshot.get(0);
            note("AC1 snapshot lines = " + valueLines(snapshot) + " (" + TableAudit.SNAPSHOT + "); its header names the "
                    + "writer: \"" + writer.substring(Math.min(2, writer.length())) + "\" (written by TableSnapshotExport = "
                    + writer.contains("TableSnapshotExport") + "); the script it ports would be run as: " + SCRIPT
                    + ", but the script itself was not run here (the loop refuses Python outside poe-extract/scripts), "
                    + "so its own output is untested; exceptions list lines = " + valueLines(exceptions) + " ("
                    + TableAudit.EXCEPTIONS + ")");
            long start = System.nanoTime();
            TableAudit.Report report = TableAudit.run(snapshot, exceptions, game.getAct1());
            double millis = (System.nanoTime() - start) / 1e6;
            note(String.format(java.util.Locale.ROOT, "AC7 the audit took %.0f ms of wall time (under 15 s = %b)", millis,
                    millis < 15000));
            writeAll(report);
            for (TableAudit.Line line : report.lines()) {
                if (!line.ok()) {
                    note("not ok: " + line.text());
                }
            }
            for (String unused : report.unusedExceptions()) {
                note("AC4 unused exception: " + unused);
            }
            note("AC4 unused exceptions = " + report.unusedExceptions().size());
            spotValues(report);
            note("AC6 values fixed by this item = " + TableAudit.FIXES.size());
            for (String fix : TableAudit.FIXES) {
                note("AC6 fix: " + fix);
            }
            selfTest(snapshot, exceptions, game.getAct1(), report);
            // Values no table gives (table value "none", game-only): counted in "checked" as the spec's
            // output line asks, and also apart, so the table values checked can be read on their own.
            Map<String, Integer> gameOnly = new java.util.LinkedHashMap<>();
            for (TableAudit.Line line : report.lines()) {
                if (TableAudit.NONE.equals(line.table())) {
                    gameOnly.merge(line.group(), 1, Integer::sum);
                }
            }
            int gameOnlyTotal = 0;
            for (Map.Entry<String, int[]> group : report.counts().entrySet()) {
                int[] c = group.getValue();
                int own = gameOnly.getOrDefault(group.getKey(), 0);
                gameOnlyTotal += own;
                note(String.format(java.util.Locale.ROOT, "AC2 %s: checked %d, ok %d, exceptions %d, mismatches %d "
                                + "(of them game-only values with no table row %d, table values %d)",
                        group.getKey(), c[0], c[1], c[2], c[3], own, c[0] - own));
            }
            note(String.format(java.util.Locale.ROOT, "game-only values (table value none, each one an exception) = %d; "
                    + "table values checked = %d", gameOnlyTotal, report.checked() - gameOnlyTotal));
            note(String.format(java.util.Locale.ROOT, "table audit: checked %d values, ok %d, exceptions %d, mismatches %d",
                    report.checked(), report.count(1), report.count(2), report.mismatches()));
        }

        private static void writeAll(TableAudit.Report report) {
            java.util.List<String> text = new java.util.ArrayList<>();
            text.add("# group;key;field;game value;table value;table;row;result   (spec 072, scenario table_audit)");
            for (TableAudit.Line line : report.lines()) {
                text.add(line.text());
            }
            for (String unused : report.unusedExceptions()) {
                text.add("# unused exception: " + unused);
            }
            java.io.File out = new java.io.File(System.getProperty("capture.dir"), "table_audit.txt");
            try {
                java.nio.file.Files.writeString(out.toPath(), String.join("\n", text) + "\n",
                        java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to write " + out, e);
            }
            note("table_audit.txt written: " + report.lines().size() + " lines (ok ones included)");
        }

        // AC3: values the spec names, both sides.
        private static void spotValues(TableAudit.Report report) {
            String club = "Metadata/Items/Weapons/OneHandWeapons/OneHandMaces/OneHandMace1";
            String[][] spots = {{"monster_kind", "Drowned", "LifeMultiplier"}, {"monster_level", "1", "MonsterLife"},
                    {"player_class", "Marauder", "BaseStrength"}, {"flask", "Medium Life Flask", "LifePerUse"},
                    {"flask", "Medium Life Flask", "RecoverySeconds"}, {"experience", "player_level_2", "Experience"},
                    {"quest", "state_r0", "Quest"}, {"quest", "state_r0", "Text"}, {"item_base", club, "DamageMin"},
                    {"item_base", club, "DamageMax"}, {"item_base", club, "Speed"},
                    {"item_base", "ItemBase.DRIFTWOOD_CLUB", "DamageMin"}, {"item_base", "ItemBase.DRIFTWOOD_CLUB", "DamageMax"},
                    {"item_base", "ItemBase.DRIFTWOOD_CLUB", "Speed"}};
            for (String[] spot : spots) {
                TableAudit.Line line = report.find(spot[0], spot[1], spot[2]);
                note(line == null ? "AC3 " + String.join(";", spot) + ": no audit line  <-- WRONG"
                        : "AC3 " + spot[0] + " " + spot[1] + " " + spot[2] + ": game " + line.game() + ", table "
                        + line.table() + " (T:" + line.tableName() + " " + line.row() + "), equal = "
                        + TableAudit.same(line.game(), line.table()) + ", result " + line.result());
            }
        }

        // AC5: the compare made to fail on purpose, on copies of the two lists (the real run's report is
        // kept as it is).
        private static void selfTest(java.util.List<String> snapshot, java.util.List<String> exceptions, AreaGraph areas,
                                     TableAudit.Report real) {
            String life = "monster_level;3;MonsterLife;31;";
            java.util.List<String> changed = new java.util.ArrayList<>();
            boolean found = false;
            for (String line : snapshot) {
                if (line.startsWith(life)) {
                    changed.add("monster_level;3;MonsterLife;32;" + line.substring(life.length()));
                    found = true;
                } else {
                    changed.add(line);
                }
            }
            TableAudit.Report one = TableAudit.run(changed, exceptions, areas);
            note("AC5 self-test 1, the snapshot's level 3 monster life changed from 31 to 32 (line found = " + found
                    + "): self-test: mismatches = " + mismatchLines(one) + " (real run: " + mismatchLines(real) + "), "
                    + "unused exceptions = " + one.unusedExceptions().size() + "; the changed line: "
                    + describe(one.find("monster_level", "3", "MonsterLife")));
            // An exception line taken out of the list: the value it excused is counted as a mismatch.
            String removed = null;
            java.util.List<String> shorter = new java.util.ArrayList<>();
            for (String line : exceptions) {
                if (removed == null && line.startsWith("music_sfx;sfx_gold_drop;SoundFile;")) {
                    removed = line;
                } else {
                    shorter.add(line);
                }
            }
            TableAudit.Report two = TableAudit.run(snapshot, shorter, areas);
            note("AC5 self-test 2, the exception line \"" + removed + "\" removed from the list: self-test: mismatches = "
                    + mismatchLines(two) + ", unused exceptions = " + two.unusedExceptions().size() + "; the value: "
                    + describe(two.find("music_sfx", "sfx_gold_drop", "SoundFile")));
            // The value an exception names taken out of the snapshot: the exception matches nothing.
            java.util.List<String> without = new java.util.ArrayList<>();
            for (String line : snapshot) {
                if (!line.startsWith("music_sfx;sfx_gold_drop;SoundFile;")) {
                    without.add(line);
                }
            }
            TableAudit.Report three = TableAudit.run(without, exceptions, areas);
            note("AC5 self-test 3, the snapshot line that exception names removed: self-test: mismatches = "
                    + mismatchLines(three) + ", self-test: unused exceptions = " + three.unusedExceptions().size()
                    + " (" + String.join(" | ", three.unusedExceptions()) + ")");
            note("AC5 the real run afterwards: mismatches " + real.mismatches() + ", unused exceptions "
                    + real.unusedExceptions().size() + " (its report is not touched by the self-tests)");
        }

        private static int mismatchLines(TableAudit.Report report) {
            int count = 0;
            for (TableAudit.Line line : report.lines()) {
                count += line.result().equals("MISMATCH") ? 1 : 0;
            }
            return count;
        }

        private static String describe(TableAudit.Line line) {
            return line == null ? "no line" : line.text();
        }
    }

    // Spec 072 AC7: the audit run once, a forced collection and the heap before and after it, then 300
    // updates of walking on the Strand with their frame times.
    static class TableAuditFrameTime implements CaptureScenario {
        private static final int UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int step;
        private int settled;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        private static void note(String text) {
            FrameCapture.note("table_audit_frame_time: " + text);
        }

        private static long usedHeap() {
            Runtime runtime = Runtime.getRuntime();
            for (int i = 0; i < 3; i++) {
                System.gc();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            return runtime.totalMemory() - runtime.freeMemory();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone < 60) {
                return;
            }
            ZoneScene zone = game.getCurrentZone();
            Player player = game.getPlayer();
            if (step == 0) {
                // The game's own data the audit asks for, loaded first as play loads it (the tree screen,
                // the NPCs, the quest log), so the heap after shows only what the audit itself kept.
                PassiveTree.get();
                NpcTalk.get();
                QuestLog.get();
                QuestRewards.get();
                BaseData.all();
                ItemMod.all();
                long before = usedHeap();
                long start = System.nanoTime();
                TableAudit.Report report = TableAudit.run(TableAudit.readSnapshot(), TableAudit.readExceptions(),
                        game.getAct1());
                double millis = (System.nanoTime() - start) / 1e6;
                int checked = report.checked();
                int mismatches = report.mismatches();
                report = null;
                long after = usedHeap();
                double change = 100.0 * (after - before) / before;
                note(String.format(java.util.Locale.ROOT, "AC7 TableAudit ran once in %.0f ms: %d values checked, %d"
                        + " mismatches", millis, checked, mismatches));
                note(String.format(java.util.Locale.ROOT, "AC7 used heap after a forced collection: before the audit %.1f"
                                + " MB, after it %.1f MB, change %+.2f %% (within 5 %% = %b)", before / 1048576.0,
                        after / 1048576.0, change, Math.abs(change) <= 5));
                java.util.List<String> statics = new java.util.ArrayList<>();
                for (java.lang.reflect.Field field : TableAudit.class.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                        statics.add(field.getName() + " (" + field.getType().getSimpleName()
                                + (java.lang.reflect.Modifier.isFinal(field.getModifiers()) ? ", final constant" : "") + ")");
                    }
                }
                note("AC7 static fields of TableAudit: " + statics + " (none holds the snapshot or a report)");
                way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
                step = 1;
                return;
            }
            if (step == 1) {
                // The first two frames still hold the update the audit ran in: the 300 start after them.
                if (++settled <= 2) {
                    return;
                }
                frames.add(game.getLastFrameMillis());
                progress = MinimapExplored.followWay(zone, player, way, progress);
                if (frames.size() == UPDATES) {
                    player.stop();
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    note(frameTimeSummary("AC7 the 300 updates of walking on the Strand after the audit", frames));
                    note(frameLimits("AC7 300 updates after the audit", frames));
                    FrameCapture.request("table_audit_frame_time");
                    step = 2;
                }
                return;
            }
            game.stop();
        }
    }
}
