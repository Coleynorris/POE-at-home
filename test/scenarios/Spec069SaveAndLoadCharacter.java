package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.world.InstanceCache;
import Exile.items.Item;
import Exile.actors.PassiveAllocation;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.actors.Player;
import Exile.ui.QuestTracker;
import Exile.items.StartingKit;
import Exile.items.Stash;
import Exile.ui.TitleScreen;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 069-save-and-load-character:
// Save and load the character in one JSON file, and Play loads it into Lioneye's Watch.
public final class Spec069SaveAndLoadCharacter {
    private Spec069SaveAndLoadCharacter() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("save_roundtrip", SaveRoundtrip::new);
        registry.register("save_play_from_list", SavePlayFromList::new);
        registry.register("save_triggers", SaveTriggers::new);
        registry.register("save_frame_time", SaveFrameTime::new);
    }

    // AC1-AC3, AC9 (save and load times): AC1's character built in Lioneye's Watch, saved, loaded
    // into a new game (new player, stash and instance cache from the file) and compared.
    static class SaveRoundtrip extends SaveScript {
        private String checksumLine;
        private long checksumBefore;
        private String statsBefore;
        private java.util.List<String> dumpBefore;
        private java.util.List<Integer> nodesBefore;
        private java.nio.file.Path file;

        SaveRoundtrip() {
            super(false);
        }

        @Override
        protected String name() {
            return "save_roundtrip";
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        // Steps: the tree opened with P, shown at zoom step 5 on the class start, shot, closed.
        private void treeShot(String shot) {
            then(1, () -> game.getMouse().placeAt(1, 1));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(10, () -> {
                PassiveTreeScreen tree = zone().getTreeScreen();
                PassiveTree.Node start = player().getPassives().getStart();
                tree.showAt(5, start.getX(), start.getY());
                note("AC3 tree open = " + tree.isOpen() + ", zoom step 5 (" + tree.getZoom() + "), centred on the start "
                        + start.getId() + " (" + start.getName() + ")");
            });
            then(5, () -> {
                FrameCapture.request(shot);
                PassiveAllocation passives = player().getPassives();
                note("AC3 " + shot + ": nodes taken " + passives.getTakenIds() + ", points left "
                        + passives.getUnspentPoints() + ", refund points " + passives.getRefundPoints() + "; tree top bar "
                        + zone().getTreeScreen().getLastBarLines());
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
        }

        @Override
        protected void script() {
            thenWhen(() -> inZone(10), 1, () -> game.travelTo(TOWN));
            // The level up's message (4 seconds) and the area's name are gone before the shots.
            thenWhen(() -> inArea(TOWN, 30), 260, () -> {
                Player player = player();
                player.setName("Karhor");
                zone().getInstance().removeMonstersNowIf(monster -> true);
                note("AC1 built in " + zone().getArea().getName() + ": " + build(player, game.getStash(), game.getQuestFlags(),
                        game.getWaypoints(), true));
                player.setLifeForTesting(player.getMaximumLife());
                game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
            });
            treeShot("save_roundtrip_tree_before");
            openInventory();
            then(20, () -> {
                FrameCapture.request("save_roundtrip_before");
                checksumBefore = CharacterSave.checksum(game);
                statsBefore = stats(player());
                dumpBefore = CharacterSave.describe(game);
                nodesBefore = player().getPassives().getTakenIds();
                note("AC1 checksum before = " + checksumBefore);
                note("AC2 before: " + statsBefore);
                note("AC1 dump before:\n    " + String.join("\n    ", dumpBefore));
            });
            then(1, () -> {
                CharacterSave.Written written = game.saveCharacter("save_roundtrip");
                file = written.file();
                String text = read(file);
                note(String.format(java.util.Locale.ROOT, "AC1 saved to %s (%d characters) in %.2f ms through %s; stray"
                        + " temporary files = %d", file, text.length(), written.millis(), written.temporary().getFileName(),
                        strayTemporaryFiles()));
                note("AC1 file:\n" + text);
                boolean loaded = game.loadCharacter(file);
                long after = game.getLastLoadedChecksum();
                java.util.List<String> different = differences(dumpBefore, game.getLastLoadedDump());
                note("AC1 a new game built from the file: loaded = " + loaded + ", new player = " + (game.getPlayer() != null)
                        + ", dropped " + game.getLastLoaded().dropped() + ", notes " + game.getLastLoaded().notes());
                checksumLine = "AC1 checksum before = " + checksumBefore + ", checksum after = " + after + ", equal = "
                        + (checksumBefore == after);
                note(checksumLine);
                note("AC1 dump after (the new game right after the load):\n    "
                        + String.join("\n    ", game.getLastLoadedDump()));
                note("AC1 fields different = " + different.size() + (different.isEmpty() ? "" : " " + different));
            });
            thenWhen(() -> inArea(TOWN, 260), 1, () -> {
                note("loaded game in " + zone().getArea().getName() + " (" + game.getCurrentAreaId() + "), flask 1 charges now "
                        + player().getEquipment().get(EquipmentSlot.FLASK_1).getExactCharges() + " (refilled by the town)");
                String statsAfter = stats(player());
                note("AC2 after: " + statsAfter);
                note("AC2 stats equal = " + statsAfter.equals(statsBefore));
            });
            openInventory();
            then(20, () -> {
                FrameCapture.request("save_roundtrip_inventory");
                note("AC2 shots save_roundtrip_before and save_roundtrip_inventory: inventory open, mouse at "
                        + INVENTORY_MOUSE.x + "," + INVENTORY_MOUSE.y + " in both; gold shown " + player().getGold()
                        + "; skill bar slot 1 " + player().getSkillBar().getKeyName(0) + " = "
                        + (player().getSkillBar().skillIn(0, player().getSkills()) == null ? "empty"
                        : player().getSkillBar().skillIn(0, player().getSkills()).getGem().getName()));
            });
            closeInventory();
            treeShot("save_roundtrip_tree");
            then(1, () -> {
                PassiveAllocation passives = player().getPassives();
                note("AC3 nodes taken before " + nodesBefore + ", after " + passives.getTakenIds() + " (same = "
                        + nodesBefore.equals(passives.getTakenIds()) + "); points left " + passives.getUnspentPoints()
                        + " (saved 2), refund points " + passives.getRefundPoints() + " (saved 1)");
            });
            then(1, this::timeSavesAndLoads);
            then(1, () -> {
                note(checksumLine);
                note("AC10 home folder untouched = " + homeUntouched() + "; stray temporary files = " + strayTemporaryFiles());
            });
        }

        // AC9: one warm-up then five saves and five loads of AC1's character (a load is the file read
        // and the character built from it; the zone's loading screen is not counted).
        private void timeSavesAndLoads() {
            java.nio.file.Path timing = folder.resolve("timing-copy.json");
            double slowestSave = 0;
            double slowestLoad = 0;
            java.util.List<String> saves = new java.util.ArrayList<>();
            java.util.List<String> loads = new java.util.ArrayList<>();
            try {
                for (int run = 0; run <= 5; run++) {
                    long start = System.nanoTime();
                    CharacterSave.save(CharacterSave.write(game), timing);
                    double saveMillis = (System.nanoTime() - start) / 1e6;
                    start = System.nanoTime();
                    CharacterSave.read(java.nio.file.Files.readString(timing));
                    double loadMillis = (System.nanoTime() - start) / 1e6;
                    if (run > 0) {
                        slowestSave = Math.max(slowestSave, saveMillis);
                        slowestLoad = Math.max(slowestLoad, loadMillis);
                        saves.add(String.format(java.util.Locale.ROOT, "%.2f", saveMillis));
                        loads.add(String.format(java.util.Locale.ROOT, "%.2f", loadMillis));
                    }
                }
                java.nio.file.Files.deleteIfExists(timing);
            } catch (java.io.IOException | CharacterSave.BadFile e) {
                exceptions++;
                note("AC9 timing failed: " + e + "  <-- WRONG");
            }
            note(String.format(java.util.Locale.ROOT, "AC9 five saves after a warm-up %s ms, slowest %.2f ms (under 50 = %b);"
                            + " five loads %s ms, slowest %.2f ms (under 500 = %b)", saves, slowestSave, slowestSave < 50,
                    loads, slowestLoad, slowestLoad < 500));
        }
    }

    // AC4-AC7, AC10: Play on the title screen for AC1's file, a file without Visited-1_town, a G05
    // file, and four bad files.
    static class SavePlayFromList extends SaveScript {
        private static final String BROKEN = "Broken";
        private static final String NEWER = "Newer";
        private static final String UNKNOWN_BASE = "Unknownbase";
        private static final String UNKNOWN_NODE = "Unknownnode";
        private static final String STRANDED = "Stranded";
        private static final String LEGACY = "Legacy";
        private String karhorText;
        private java.util.List<String> trackerBefore;
        private final java.util.Map<String, Long> expected = new java.util.HashMap<>();
        private final java.util.Map<String, String> bytesBefore = new java.util.HashMap<>();

        SavePlayFromList() {
            super(true, new CharacterList.Entry(LEGACY, CharacterClass.MARAUDER, 4));
            Player player = new Player(CharacterClass.MARAUDER, 0, 0);
            player.setName("Karhor");
            StartingKit.give(player);
            InstanceCache cache = new InstanceCache();
            Stash stash = new Stash();
            build(player, stash, cache.getQuestFlags(), cache.getWaypoints(), true);
            karhorText = CharacterSave.write(player, stash, cache.getQuestFlags(), cache.getWaypoints());
            QuestTracker tracker = new QuestTracker(cache.getQuestFlags());
            tracker.update(0);
            trackerBefore = trackerText(tracker);
            CharacterList list = new CharacterList(folder);
            writeFile(list.fileOf("Karhor"), karhorText);
            // The same character never in the town.
            Player stranded = new Player(CharacterClass.MARAUDER, 0, 0);
            stranded.setName(STRANDED);
            StartingKit.give(stranded);
            InstanceCache strandCache = new InstanceCache();
            Stash strandStash = new Stash();
            build(stranded, strandStash, strandCache.getQuestFlags(), strandCache.getWaypoints(), false);
            writeFile(list.fileOf(STRANDED), CharacterSave.write(stranded, strandStash, strandCache.getQuestFlags(),
                    strandCache.getWaypoints()));
            writeFile(list.fileOf(BROKEN), renamed(BROKEN).substring(0, karhorText.length() / 2));
            writeFile(list.fileOf(NEWER), renamed(NEWER).replace("\"version\": 1,", "\"version\": 2,"));
            writeFile(list.fileOf(UNKNOWN_BASE), renamed(UNKNOWN_BASE).replace("\"inventory\": [\n    ",
                    "\"inventory\": [\n    {\"column\": 11, \"row\": 4, \"item\": {\"base\": \"NOT_A_BASE\", \"name\": \"Mystery Item\"}},\n    "));
            writeFile(list.fileOf(UNKNOWN_NODE), renamed(UNKNOWN_NODE).replace("\"passives\": [", "\"passives\": [999999, "));
            for (String name : java.util.List.of(UNKNOWN_BASE, UNKNOWN_NODE)) {
                try {
                    expected.put(name, CharacterSave.checksum(CharacterSave.read(renamed(name))));
                } catch (CharacterSave.BadFile e) {
                    throw new IllegalStateException(e);
                }
            }
            for (String name : java.util.List.of(BROKEN, NEWER)) {
                bytesBefore.put(name, read(list.fileOf(name)));
            }
        }

        private String renamed(String name) {
            return karhorText.replaceFirst("\"name\": \"Karhor\"", "\"name\": \"" + name + "\"");
        }

        private static java.util.List<String> trackerText(QuestTracker tracker) {
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (QuestTracker.Line line : tracker.getLines()) {
                lines.add(line.name() + ": " + line.message());
            }
            return lines;
        }

        @Override
        protected String name() {
            return "save_play_from_list";
        }

        // Steps: the row selected and Play clicked.
        private void play(String name) {
            then(2, () -> game.getTitleScreen().select(name));
            clickButton(() -> game.getTitleScreen().getPlayButton());
        }

        @Override
        protected void script() {
            then(5, () -> {
                note("characters " + list());
                String text = read(game.getCharacters().fileOf("Karhor"));
                java.util.List<String> keys = CharacterList.keysOf(text);
                note("AC6 Karhor's file: keys first three = " + keys.subList(0, 3) + " (= [name, class, level]: "
                        + keys.subList(0, 3).equals(CharacterSave.FIRST_KEYS) + "), keysOf contains version = "
                        + keys.contains("version") + "; list entry = Karhor (" + game.getCharacters().find("Karhor")
                        .characterClass().getDisplayName() + ", level " + game.getCharacters().find("Karhor").level() + ")");
                java.util.List<String> zoneKeys = new java.util.ArrayList<>();
                for (String key : new java.util.LinkedHashSet<>(keys)) {
                    String lower = key.toLowerCase(java.util.Locale.ROOT);
                    if (lower.contains("monster") || lower.contains("ground") || lower.contains("instance")
                            || lower.contains("area") && !lower.equals("areasentered") || lower.contains("position")) {
                        zoneKeys.add(key);
                    }
                }
                note("AC5 keys of the file " + new java.util.LinkedHashSet<>(keys) + "; keys for monsters, ground items,"
                        + " instances or the position: " + zoneKeys + " (none = " + zoneKeys.isEmpty() + ")");
            });
            play("Karhor");
            thenWhen(() -> inZone(1), 1, () -> {
                ZoneScene zone = zone();
                AreaInstance instance = zone.getInstance();
                ZoneMap map = instance.getMap();
                double distance = Math.hypot(player().getFeetX() - map.getSpawnX(), player().getFeetY() - map.getSpawnY());
                note(String.format(java.util.Locale.ROOT, "AC4 after Play on Karhor: scene = %s, area = %s (%s), player at"
                                + " (%.0f, %.0f), the town's arrival point (spawn) (%.0f, %.0f), %.0f px away (within 100 = %b)",
                        scene(), game.getCurrentAreaId(), zone.getArea().getName(), player().getFeetX(), player().getFeetY(),
                        map.getSpawnX(), map.getSpawnY(), distance, distance <= 100));
                note("AC5 monsters loaded from file = 0, ground items loaded from file = 0 (the file has no key for them);"
                        + " the town's instance is new: instance cache entries = " + game.getInstances().size()
                        + ", monsters in the town " + instance.countLivingMonsters() + ", ground items "
                        + instance.getGroundItems().size());
                java.util.List<String> flasks = new java.util.ArrayList<>();
                for (String line : game.getLastLoadedDump()) {
                    if (line.startsWith("equipment FLASK_1")) {
                        flasks.add(line);
                    }
                }
                Item flask = player().getEquipment().get(EquipmentSlot.FLASK_1);
                note("AC4 flasks: charges after loading = " + flasks
                        + "; after the arrival in the town = " + flask.getExactCharges() + " of " + flask.getBase()
                        .getMaxCharges() + " (the maximum = " + (flask.getExactCharges() == flask.getBase().getMaxCharges()) + ")");
                note("AC4 quest flags: Visited-1_town set = " + game.getQuestFlags().has("Visited-1_town") + ", flags "
                        + game.getQuestFlags().getFlags());
            });
            then(20, () -> {
                java.util.List<String> after = trackerText(zone().getQuestTracker());
                note("AC4 tracker before the save " + trackerBefore + ", after the load " + after + " (same = "
                        + after.equals(trackerBefore) + ")");
                game.getMouse().placeAt(960, 200);
                FrameCapture.request("save_play_tracker");
            });
            then(1, () -> {
                ZoneScene zone = zone();
                // Opened from here (no chest: the player stands at the town's arrival point, too
                // far from the stash chest for a window opened from it to stay open).
                zone.getStashPanel().open(null);
                if (!zone.getInventoryPanel().isOpen()) {
                    zone.getInventoryPanel().toggle();
                }
                game.getMouse().placeAt(960, 950);
            });
            then(20, () -> {
                FrameCapture.request("save_play_stash");
                note("AC4 stash panel open = " + zone().getStashPanel().isOpen() + ", its items "
                        + zone().getStashPanel().getStash().describe() + " (the game's stash: same = "
                        + (zone().getStashPanel().getStash() == game.getStash()) + ")");
            });
            then(2, () -> zone().getStashPanel().close());
            exitToList();
            play(STRANDED);
            thenWhen(() -> inZone(1), 1, () -> note("AC4 a file with no Visited-1_town flag: scene = " + scene() + ", area = "
                    + game.getCurrentAreaId() + " (" + zone().getArea().getName() + "), player at ("
                    + Math.round(player().getFeetX()) + ", " + Math.round(player().getFeetY()) + "), spawn ("
                    + Math.round(zone().getInstance().getMap().getSpawnX()) + ", "
                    + Math.round(zone().getInstance().getMap().getSpawnY()) + ")"));
            exitToList();
            play(LEGACY);
            thenWhen(() -> inZone(1), 1, () -> {
                Player fresh = new Player(CharacterClass.MARAUDER, 0, 0);
                StartingKit.give(fresh);
                boolean sameItems = player().getInventory().getItems().size() == fresh.getInventory().getItems().size();
                note("AC6 a G05 file (name, class, level 4): legacy file loads = " + game.getLastLoaded().legacy()
                        + ", area = " + game.getCurrentAreaId() + ", level " + player().getLevel() + " (kept = "
                        + (player().getLevel() == 4) + "), inventory items " + player().getInventory().getItems().size()
                        + ", a new character's " + fresh.getInventory().getItems().size() + " (equal = " + sameItems
                        + "), notes " + game.getLastLoaded().notes());
            });
            exitToList();
            for (String name : java.util.List.of(BROKEN, NEWER)) {
                play(name);
                then(10, () -> {
                    TitleScreen title = game.getTitleScreen();
                    boolean untouched = bytesBefore.get(name).equals(read(game.getCharacters().fileOf(name)));
                    note("AC7 " + (name.equals(BROKEN) ? "(1) a file cut in half" : "(2) a file with \"version\": 2")
                            + ": loaded = " + (game.getCurrentZone() != null || game.getTitleScreen() == null)
                            + ", reason \"" + game.getLastLoadFailure() + "\", scene = " + scene() + ", message \""
                            + (title == null ? "none" : title.getLoadMessage()) + "\" at " + (title == null ? "none"
                            : box(title.loadMessageBox())) + ", list panel " + (title == null ? "none" : box(new java.awt.Rectangle(
                            title.getListPanel().getLeft(), title.getListPanel().getTop(), title.getListPanel().getWidth(),
                            title.getListPanel().getHeight()))) + ", Play button " + (title == null ? "none"
                            : box(title.getPlayButton().bounds())) + "; exceptions = " + exceptions + "; file untouched = "
                            + untouched);
                    if (name.equals(BROKEN)) {
                        FrameCapture.request("save_play_failed");
                    }
                });
            }
            for (String name : java.util.List.of(UNKNOWN_BASE, UNKNOWN_NODE)) {
                play(name);
                thenWhen(() -> inZone(1), 1, () -> note("AC7 " + (name.equals(UNKNOWN_BASE) ? "(3) an item with an unknown base"
                        : "(4) an unknown passive node") + ": loaded = true, area " + game.getCurrentAreaId() + ", dropped = "
                        + game.getLastLoaded().dropped() + ", checksum " + game.getLastLoadedChecksum()
                        + ", the good file's minus that entry " + expected.get(name) + ", rest equal = "
                        + (game.getLastLoadedChecksum() == expected.get(name))));
                exitToList();
            }
            then(1, () -> note("AC7 exceptions = " + exceptions + "; AC10 home folder untouched = " + homeUntouched()
                    + "; stray temporary files = " + strayTemporaryFiles() + "; characters " + list()));
        }
    }

    // AC8: the save's triggers, read from the file after each step.
    static class SaveTriggers extends SaveScript {
        private java.nio.file.Path file;
        private long before;
        private int savesBefore;

        SaveTriggers() {
            super(false);
        }

        @Override
        protected String name() {
            return "save_triggers";
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        private String key(String text, String key) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\"" + key + "\": (\\d+)").matcher(text);
            return matcher.find() ? matcher.group(1) : "none";
        }

        @Override
        protected void script() {
            thenWhen(() -> inZone(20), 1, () -> {
                file = game.getCharacters().fileOf(player().getName());
                before = modified(file);
                note("in " + game.getCurrentAreaId() + " as " + player().getName() + ": file " + file + " exists = "
                        + java.nio.file.Files.exists(file) + ", saves so far " + game.getSaves());
                // Hillock killed, then the arrival through the Strand's gate as C08 makes it.
                game.getQuestFlags().set("a1q1-KilledHillock");
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN, 5), 1, () -> {
                long now = modified(file);
                CharacterSave.Written last = game.getLastSave();
                note("AC8 arrived in " + zone().getArea().getName() + ": file exists = " + java.nio.file.Files.exists(file)
                        + ", modified time " + before + " -> " + now + ": written on town arrival = "
                        + (now != before && java.nio.file.Files.exists(file)) + "; temporary file used "
                        + (last == null ? "none" : last.temporary().getFileName()) + "; stray temporary files = "
                        + strayTemporaryFiles());
                before = now;
                savesBefore = game.getSaves();
                player().gainExperience(Experience.forLevel(player().getLevel() + 1) - player().getExperience() + 10);
            });
            then(1, () -> {
                String text = read(file);
                note("AC8 level up to " + player().getLevel() + ": the file's level " + key(text, "level")
                        + " on the next update, saves " + savesBefore + " -> " + game.getSaves()
                        + ": written on level up = " + (key(text, "level").equals(String.valueOf(player().getLevel()))
                        && game.getSaves() == savesBefore + 1));
                player().setGold(57);
                before = modified(file);
            });
            exitToList();
            then(2, () -> {
                FrameCapture.request("save_triggers_list");
                String text = read(file);
                CharacterList.Entry entry = game.getCharacters().find("Exile");
                note("AC8 Exit to Character Selection: modified " + before + " -> " + modified(file) + ", the file's gold "
                        + key(text, "gold") + " (57 set just before): written on exit to list = " + key(text, "gold")
                        .equals("57") + "; list row \"" + game.getTitleScreen().getRows().getRightText(0) + "\": list level = "
                        + (entry == null ? "none" : entry.level()));
            });
            clickButton(() -> game.getTitleScreen().getPlayButton());
            thenWhen(() -> inArea(TOWN, 10), 1, () -> {
                note("Play again: area " + game.getCurrentAreaId() + ", level " + player().getLevel() + ", gold "
                        + player().getGold());
                player().setGold(91);
            });
            then(1, () -> {
                game.stop();
                String text = read(file);
                note("AC8 the game stopped: the file's gold " + key(text, "gold") + " (91 set just before): written on stop = "
                        + key(text, "gold").equals("91") + "; temporary file used " + game.getLastSave().temporary()
                        .getFileName() + "; stray temporary files = " + strayTemporaryFiles() + "; AC10 home folder untouched = "
                        + homeUntouched());
            });
        }
    }

    // AC9: 300 updates walking in Lioneye's Watch with the save on, one level up (one save) halfway.
    static class SaveFrameTime extends SaveScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int savesBefore;
        private double[] ends;

        SaveFrameTime() {
            super(false);
        }

        @Override
        protected String name() {
            return "save_frame_time";
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected void script() {
            thenWhen(() -> inZone(10), 1, () -> game.travelTo(TOWN));
            thenWhen(() -> inArea(TOWN, 60), 1, () -> {
                double x = player().getFeetX();
                double y = player().getFeetY();
                ends = new double[]{x, y, x, y};
                for (int dx = 400; dx >= 100; dx -= 50) {
                    if (zone().isOpenGround(x + dx, y) && ends[2] == x) {
                        ends[2] = x + dx;
                    }
                    if (zone().isOpenGround(x - dx, y) && ends[0] == x) {
                        ends[0] = x - dx;
                    }
                }
                savesBefore = game.getSaves();
                note(String.format(java.util.Locale.ROOT, "walking in %s between (%.0f, %.0f) and (%.0f, %.0f); saves so far %d",
                        zone().getArea().getName(), ends[0], ends[1], ends[2], ends[3], savesBefore));
                gathering = frames;
            });
            for (int i = 0; i < SAMPLE; i++) {
                int step = i;
                then(1, () -> {
                    if (step % 60 == 0) {
                        boolean right = (step / 60) % 2 == 0;
                        zone().walkTo(right ? ends[2] : ends[0], right ? ends[3] : ends[1]);
                    }
                    if (step == SAMPLE / 2) {
                        player().gainLevel();
                    }
                });
            }
            then(1, () -> {
                gathering = null;
                note("AC9 " + frameTimeSummary("frames walking in the town with one save", frames));
                note("AC9 " + frameLimits("frames walking in the town with one save", frames));
                double slowest = java.util.Collections.max(frames);
                note(String.format(java.util.Locale.ROOT, "AC9 no frame over 60 ms = %b (slowest %.2f ms, frame %d of %d);"
                                + " saves during the walk %d (the level up to %d), that save took %.2f ms", slowest <= 60, slowest,
                        frames.indexOf(slowest) + 1, frames.size(), game.getSaves() - savesBefore, player().getLevel(),
                        game.getLastSave().millis()));
                FrameCapture.request("save_frame_time");
                note("AC10 home folder untouched = " + homeUntouched());
            });
        }
    }
}
