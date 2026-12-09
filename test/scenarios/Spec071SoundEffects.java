package scenarios;

import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.SandSpitter;
import Exile.tools.SfxExtractor;
import Exile.audio.SfxTable;
import Exile.audio.SoundEffects;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import scenarios.Spec015DamagePathHitArmourStun.CountingMonster;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.percentile;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;
import static scenarios.ScenarioSupport.standingAt;

// The capture scenarios of spec 071-sound-effects:
// Play sound effects for hits, swings, footsteps, item pick-up and UI clicks.
public final class Spec071SoundEffects {
    private Spec071SoundEffects() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("sfx_extract_check", SfxExtractCheck::new);
        registry.register("sfx_events_fight", SfxEventsFight::new);
        registry.register("sfx_frame_time", SfxFrameTime::new);
    }

    // S03 (spec 071): the sound effects. AC1 and AC2: the banks, the clips in resources/poe/sfx and
    // sfx.txt. The clips are cut from the banks here (in Java, as the music: the loop can't run new
    // Python scripts) when they are missing; a run with the clips in the repo only reads them back.
    static class SfxExtractCheck implements CaptureScenario {
        // The banks tried (FMOD/Desktop, by the names of spec 071; ItemDrops.bank is the one whose samples
        // are named after T:soundeffects' ItemSounds files, item_drop_small among them).
        static final String[] BANKS = {"WeaponImpacts.bank", "WeaponSwinging.bank", "Footstep.bank",
                "UI_General.bank", "ItemDrops.bank", "CopperChests.bank", "_Chests_Chests.bank",
                "_Monsters_ZombieBoss.bank"};
        // wav file, bank, sample: the clips of sfx.txt and where each comes from.
        static final String[][] SOURCES = {
                {"hit_flesh_1.wav", "WeaponImpacts.bank", "flesh_hit_01"},
                {"hit_flesh_2.wav", "WeaponImpacts.bank", "flesh_hit_02"},
                {"hit_flesh_3.wav", "WeaponImpacts.bank", "flesh_hit_03"},
                {"hit_crit_1.wav", "WeaponImpacts.bank", "Critical_Flesh_01"},
                {"hit_crit_2.wav", "WeaponImpacts.bank", "Critical_Flesh_02"},
                {"hit_crit_3.wav", "WeaponImpacts.bank", "Critical_Flesh_03"},
                {"swing_1.wav", "WeaponSwinging.bank", "2H_Blunt_Swing_1"},
                {"swing_2.wav", "WeaponSwinging.bank", "2H_Blunt_Swing_2"},
                {"swing_3.wav", "WeaponSwinging.bank", "2H_Blunt_Swing_3"},
                {"footstep_1.wav", "Footstep.bank", "DrySand_01"},
                {"footstep_2.wav", "Footstep.bank", "DrySand_02"},
                {"footstep_3.wav", "Footstep.bank", "DrySand_03"},
                {"item_drop_small.wav", "ItemDrops.bank", "item_drop_small"},
                {"item_drop_large.wav", "ItemDrops.bank", "item_drop_large"},
                {"gem.wav", "ItemDrops.bank", "gem"},
                {"scroll.wav", "ItemDrops.bank", "scroll"},
                {"flask.wav", "ItemDrops.bank", "flask"},
                {"gold_drop.wav", "ItemDrops.bank", "PCoin"},
                {"flask_drink.wav", "ItemDrops.bank", "flaskdrink"},
                {"ui_click.wav", "UI_General.bank", "Click"},
                {"chest_open_1.wav", "CopperChests.bank", "Copper_Typeone_01"},
                {"chest_open_2.wav", "CopperChests.bank", "Copper_Typeone_02"},
                {"chest_open_3.wav", "CopperChests.bank", "Copper_Typeone_03"},
                {"chest_open_4.wav", "CopperChests.bank", "Copper_Typeone_04"},
                {"hillock_extract_vocal.wav", "_Monsters_ZombieBoss.bank", "ExtractVocal"},
                {"hillock_extract_sword.wav", "_Monsters_ZombieBoss.bank", "ExtractSword"}};
        // The short events (footstep, click, swing, hits) are kept under 1.5 s, the others under 3 s
        // (spec 071 AC1): a longer sample is cut there with a short fade.
        private static final java.util.Set<String> SHORT = java.util.Set.of("hit_flesh", "hit_crit", "swing",
                "footstep", "ui_click");
        private static final double SHORT_LIMIT = 1.5;
        private static final double LIMIT = 3;
        private static final double CUT_MARGIN = 0.05;
        private static final long FOLDER_LIMIT = 6L * 1024 * 1024;
        private static final long FILE_LIMIT = 300L * 1024;

        private static void note(String text) {
            FrameCapture.note("sfx_extract_check: " + text);
        }

        static String[] sourceOf(String file) {
            for (String[] source : SOURCES) {
                if (source[0].equals(file)) {
                    return source;
                }
            }
            return null;
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 30) {
                listBanks();
                SfxTable table = SfxTable.load();
                extractMissing(table);
                checkClips(table);
                FrameCapture.request("sfx_extract_check");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // Every sample of every bank tried, into sfx_bank_lists.txt beside the notes; the count here.
        private static void listBanks() {
            java.util.List<String> all = new java.util.ArrayList<>();
            for (String bank : BANKS) {
                java.util.List<String> lines = new java.util.ArrayList<>();
                SfxExtractor.list(bank, lines);
                all.addAll(lines);
                note("list " + bank + ": " + lines.get(0) + "; " + (lines.size() - 1) + " sample lines in"
                        + " sfx_bank_lists.txt");
            }
            String folder = System.getProperty("capture.dir");
            try {
                java.nio.file.Files.write(java.nio.file.Paths.get(folder, "sfx_bank_lists.txt"), all);
            } catch (java.io.IOException e) {
                note("sfx_bank_lists.txt not written: " + e);
            }
            // Where the item sounds are: the banks with a sample named item_drop_small.
            StringBuilder holders = new StringBuilder();
            for (String bank : BANKS) {
                try {
                    if (SfxExtractor.find(bank, "item_drop_small") != null) {
                        holders.append(holders.length() == 0 ? "" : ", ").append(bank);
                    }
                } catch (java.io.IOException e) {
                    holders.append(" (").append(bank).append(" unreadable)");
                }
            }
            note("banks with a sample named item_drop_small (T:soundeffects r13 SoundFile"
                    + " Audio/Sound Effects/ItemSounds/item_drop_small.ogg): " + holders);
        }

        private static void extractMissing(SfxTable table) {
            for (SfxTable.Line line : table.getLines()) {
                double limit = (SHORT.contains(line.eventId()) ? SHORT_LIMIT : LIMIT) - CUT_MARGIN;
                for (String file : line.files()) {
                    String path = line.resourcePath(file);
                    String[] source = sourceOf(file);
                    if (GameFiles.exists(path) || source == null) {
                        continue;
                    }
                    java.util.List<String> lines = new java.util.ArrayList<>();
                    try {
                        SfxExtractor.Result result = SfxExtractor.extract(source[1], source[2],
                                java.nio.file.Paths.get("resources", "poe", "sfx", file), limit, lines);
                        for (String text : lines) {
                            note(file + ": " + text);
                        }
                        note(String.format(java.util.Locale.ROOT, "extracted %s: %s sample #%d %s (%d of that name in the"
                                        + " bank), %d Hz, %d ch, %.3f s, %d packets (%d not decoded), peak %.3f; kept"
                                        + " %.3f s, written %s, %d bytes", file, result.bank(), result.index(),
                                result.sample(), result.sameName(), result.rate(), result.channels(), result.seconds(),
                                result.packets(), result.badPackets(), result.peak(), result.kept(), result.wav(),
                                result.bytes()));
                    } catch (java.io.IOException | RuntimeException e) {
                        for (String text : lines) {
                            note(file + ": " + text);
                        }
                        note(file + ": extraction failed: " + e);
                    }
                }
            }
        }

        // AC1 and AC2: each event of sfx.txt against the banks and the files in the repo.
        private static void checkClips(SfxTable table) {
            note("AC2 sfx.txt: " + table.getLines().size() + " active lines, " + table.getSkipped()
                    + " comment or blank lines skipped");
            int found = 0;
            boolean allUnder = true;
            boolean filesUnder = true;
            for (SfxTable.Line line : table.getLines()) {
                boolean lineFound = !line.files().isEmpty();
                double limit = SHORT.contains(line.eventId()) ? SHORT_LIMIT : LIMIT;
                for (String file : line.files()) {
                    String path = line.resourcePath(file);
                    String[] source = sourceOf(file);
                    String bank = source == null ? "-" : source[1];
                    String sample = source == null ? "-" : source[2];
                    boolean inBank = false;
                    try {
                        inBank = source != null && SfxExtractor.find(bank, sample) != null;
                    } catch (java.io.IOException e) {
                        note(bank + " unreadable: " + e);
                    }
                    String clip = clipFacts(path, limit);
                    boolean exists = GameFiles.exists(path);
                    lineFound &= inBank && exists;
                    allUnder &= !clip.contains("= false");
                    long size = exists ? fileSize(path) : 0;
                    filesUnder &= size < FILE_LIMIT;
                    note("AC1 " + line.eventId() + ": T:" + line.table() + " " + line.rowId() + ", bank " + bank
                            + ", sample " + sample + ", found = " + inBank + ", file " + clip);
                }
                found += lineFound ? 1 : 0;
                note("AC2 " + line.eventId() + ": files " + String.join(",", line.files()) + ", gain " + line.gain()
                        + (line.filesExist() ? ", files exist = true"
                        : ", missing sample (" + missingReason(line) + ")"));
            }
            java.io.File folder = new java.io.File("resources/poe/sfx");
            long total = 0;
            int count = 0;
            java.io.File[] files = folder.listFiles();
            if (files != null) {
                for (java.io.File file : files) {
                    total += file.length();
                    count++;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC1 %d of %d events found (at least 8 = %b); every clip under its"
                            + " length limit = %b; every file under 300 KB = %b", found, table.getLines().size(), found >= 8,
                    allUnder, filesUnder));
            note(String.format(java.util.Locale.ROOT, "AC1 resources/poe/sfx: %d files, %d bytes (%.2f MB), under 6 MB = %b",
                    count, total, total / 1048576.0, total < FOLDER_LIMIT));
        }

        private static String missingReason(SfxTable.Line line) {
            StringBuilder reason = new StringBuilder();
            for (String file : line.files()) {
                if (!GameFiles.exists(line.resourcePath(file))) {
                    String[] source = sourceOf(file);
                    reason.append(reason.length() == 0 ? "" : "; ").append(file).append(source == null
                            ? ": no bank sample chosen" : ": not extracted from " + source[1] + " " + source[2]);
                }
            }
            return reason.toString();
        }

        private static long fileSize(String resourcePath) {
            return new java.io.File("resources", resourcePath).length();
        }

        // The clip's path, size, length and rate read back from its WAV header, against the limit.
        static String clipFacts(String resourcePath, double limit) {
            java.net.URL url = ScenarioRegistry.class.getClassLoader().getResource(resourcePath);
            if (url == null) {
                return "resources/" + resourcePath + " missing";
            }
            try {
                java.io.File file = new java.io.File(url.toURI());
                javax.sound.sampled.AudioFileFormat header = javax.sound.sampled.AudioSystem.getAudioFileFormat(file);
                javax.sound.sampled.AudioFormat format = header.getFormat();
                double seconds = header.getFrameLength() / format.getFrameRate();
                return String.format(java.util.Locale.ROOT, "resources/%s, %d bytes, %.3f s (under %.1f s = %b), %.0f Hz,"
                                + " %d ch, %d-bit %s", resourcePath, file.length(), seconds, limit, seconds < limit,
                        format.getSampleRate(), format.getChannels(), format.getSampleSizeInBits(), format.getEncoding());
            } catch (Exception e) {
                return "resources/" + resourcePath + " unreadable: " + e;
            }
        }
    }

    // A Sand Spitter that counts its attack rolls (its shots and blows), landed or missed, as
    // CountingMonster does the Drowned's.
    static class CountingSpitter extends SandSpitter {
        private int landed;
        private int missed;

        CountingSpitter(long seed) {
            super(0, 0, seed, 1);
        }

        @Override
        public boolean rollsToHit(Damageable target) {
            boolean hit = super.rollsToHit(target);
            if (hit) {
                landed++;
            } else {
                missed++;
            }
            return hit;
        }
    }

    // AC3-AC12: a 60 s fight on the Strand (five Drowned and a Sand Spitter around the player, a
    // dead one replaced by a new one), the player walking a square and swinging (Space, aimed at the
    // nearest monster) in turns; then the forced cases, and the fight's plays asked again of effects
    // without a sound device. The run is unpaced (each update moves the game as much, it just doesn't
    // wait for the next sixtieth of a second), so it fits in the capture's time limit.
    static class SfxEventsFight extends ExitScript {
        private static final int FIGHT_UPDATES = 3600;
        private static final int CYCLE = 120;
        private static final int WALK_PART = 40;
        private static final int SWING_EVERY = 20;
        private static final int SIDE = 160;
        private static final int MONSTERS = 6;
        private static final int[][] CORNERS = {{SIDE, 0}, {SIDE, SIDE}, {0, SIDE}, {0, 0}};
        private final java.util.List<Monster> fighters = new java.util.ArrayList<>();
        private long nextSeed = 300;
        private boolean fighting;
        private int fightUpdate;
        private double startX;
        private double startY;
        private int fightStart;
        private int fightEnd;
        // The damage log: the counters at the last update, those of monsters taken away, and per
        // sound update {hits landed, attacks missed}.
        private int lastPlayerLanded;
        private int lastPlayerMissed;
        private int lastMonsterLanded;
        private int lastMonsterMissed;
        private int retiredLanded;
        private int retiredMissed;
        private final java.util.Map<Integer, int[]> damageLog = new java.util.LinkedHashMap<>();
        private java.util.List<SoundEffects.Asked> fightRequests;
        private int mark;
        private Monster target;
        private GroundItem lying;
        private int droppedBefore;

        @Override
        protected String name() {
            return "sfx_events_fight";
        }

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        private SoundEffects sounds() {
            return game.getSoundEffects();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (fighting && zone != null) {
                fightTick();
            }
        }

        // The events logged in sound updates from..to (both included), of one id or of any (null).
        private java.util.List<SoundEffects.Event> events(int from, int to, String id) {
            java.util.List<SoundEffects.Event> found = new java.util.ArrayList<>();
            for (SoundEffects.Event event : sounds().getEvents()) {
                if (event.update() >= from && event.update() <= to && (id == null || id.equals(event.eventId()))) {
                    found.add(event);
                }
            }
            return found;
        }

        private static String lines(java.util.List<SoundEffects.Event> events) {
            StringBuilder text = new StringBuilder();
            for (SoundEffects.Event event : events) {
                text.append(text.length() == 0 ? "" : " | ").append(event.line());
            }
            return text.length() == 0 ? "none" : text.toString();
        }

        private Monster spawn(int index) {
            Monster monster = index < MONSTERS - 1 ? new CountingMonster(nextSeed++) : new CountingSpitter(nextSeed++);
            return placeBeside(zone, player, monster, index * Math.PI / 3, index < MONSTERS - 1 ? 140 : 260);
        }

        private int monsterLanded() {
            int total = retiredLanded;
            for (Monster monster : fighters) {
                total += monster instanceof CountingMonster counting ? counting.landed
                        : monster instanceof CountingSpitter spitter ? spitter.landed : 0;
            }
            return total;
        }

        private int monsterMissed() {
            int total = retiredMissed;
            for (Monster monster : fighters) {
                total += monster instanceof CountingMonster counting ? counting.missed
                        : monster instanceof CountingSpitter spitter ? spitter.missed : 0;
            }
            return total;
        }

        // The update's landed hits and misses (the player's on the monsters, theirs on the player),
        // under the sound update that started what they asked for.
        private void countDamage() {
            int playerLanded = zone.getCombat().getLog().getHitsLanded();
            int playerMissed = zone.getCombat().getLog().getAttacksMissed();
            int landed = monsterLanded();
            int missed = monsterMissed();
            int newLanded = playerLanded - lastPlayerLanded + landed - lastMonsterLanded;
            int newMissed = playerMissed - lastPlayerMissed + missed - lastMonsterMissed;
            if (newLanded > 0 || newMissed > 0) {
                damageLog.put(sounds().getUpdates(), new int[]{newLanded, newMissed});
            }
            lastPlayerLanded = playerLanded;
            lastPlayerMissed = playerMissed;
            lastMonsterLanded = landed;
            lastMonsterMissed = missed;
        }

        private void fightTick() {
            countDamage();
            int t = fightUpdate++;
            if (t >= FIGHT_UPDATES) {
                fighting = false;
                fightEnd = sounds().getUpdates();
                pressKey(game, java.awt.event.KeyEvent.VK_SPACE, false);
                return;
            }
            int cycle = t % CYCLE;
            if (cycle == 0) {
                int[] corner = CORNERS[(t / CYCLE) % CORNERS.length];
                zone.walkTo(startX + corner[0], startY + corner[1]);
            }
            if (cycle >= WALK_PART && (cycle - WALK_PART) % SWING_EVERY == 0) {
                Monster nearest = nearestLiving();
                if (nearest != null) {
                    pointAt(game, zone, nearest);
                }
                pressKey(game, java.awt.event.KeyEvent.VK_SPACE, true);
            } else if (cycle >= WALK_PART && (cycle - WALK_PART) % SWING_EVERY == 2) {
                pressKey(game, java.awt.event.KeyEvent.VK_SPACE, false);
            }
            if (t % 60 == 59) {
                replaceDead();
            }
        }

        private Monster nearestLiving() {
            Monster best = null;
            double bestDistance = Double.MAX_VALUE;
            for (Monster monster : fighters) {
                double distance = Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
                if (!monster.isDead() && distance < bestDistance) {
                    best = monster;
                    bestDistance = distance;
                }
            }
            return best;
        }

        private void retire(Monster monster) {
            if (monster instanceof CountingMonster counting) {
                retiredLanded += counting.landed;
                retiredMissed += counting.missed;
            } else if (monster instanceof CountingSpitter spitter) {
                retiredLanded += spitter.landed;
                retiredMissed += spitter.missed;
            }
            zone.getInstance().removeMonsterNow(monster);
        }

        private void replaceDead() {
            for (int i = 0; i < fighters.size(); i++) {
                if (fighters.get(i).isDead()) {
                    retire(fighters.get(i));
                    fighters.set(i, spawn(i));
                }
            }
        }

        private void removeFighters() {
            for (Monster monster : fighters) {
                retire(monster);
            }
            fighters.clear();
        }

        // A monster that stands still, put exactly that far to the right of the player.
        private Monster standingAt(double distance) {
            Monster monster = new StandingMonster(player.getFeetX() + distance, player.getFeetY(), nextSeed++);
            zone.prepare(monster);
            zone.getInstance().addMonsterNow(monster);
            return monster;
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.setUnpaced(true);
                FrameCapture.allowFrames(12000);
                clearForCombat(zone);
                setStat(player, Stat.LIFE_REGENERATION, 400);
                zone.getCombat().forceDropRoll(0.0);
                zone.getCombat().seedDrops(71);
                startX = player.getFeetX();
                startY = player.getFeetY();
                for (int i = 0; i < MONSTERS; i++) {
                    fighters.add(spawn(i));
                }
                note(String.format(java.util.Locale.ROOT, "the Twilight Strand, testing kit (weapon %s); five Drowned"
                                + " (seeds 300-304) and a Sand Spitter (seed 305) around the player at (%.0f, %.0f); a dead"
                                + " one is replaced each second; every kill drops (forceDropRoll 0); life regeneration 400/s"
                                + " so the player lives the minute; device present = %b", weaponName(), startX, startY,
                        sounds().isDevicePresent()));
            });
            // The fight starts with no clip playing, so the replay without a device starts the same.
            thenWhen(() -> sounds().getVoicesPlaying() == 0, 1, () -> {
                sounds().clearLog();
                sounds().recordRequests(true);
                fightStart = sounds().getUpdates();
                lastPlayerLanded = zone.getCombat().getLog().getHitsLanded();
                lastPlayerMissed = zone.getCombat().getLog().getAttacksMissed();
                lastMonsterLanded = monsterLanded();
                lastMonsterMissed = monsterMissed();
                fighting = true;
                note("fight starts at sound update " + fightStart + ": " + FIGHT_UPDATES + " updates, walk " + WALK_PART
                        + " updates to the next corner of a " + SIDE + " px square, then a swing every " + SWING_EVERY
                        + " updates for " + (CYCLE - WALK_PART) + " updates");
            });
            // The step runner waits at most 1 200 updates for a condition: the minute is waited for in parts.
            for (int part = 1000; part < FIGHT_UPDATES; part += 1000) {
                int reached = part;
                thenWhen(() -> !fighting || fightUpdate >= reached, 1, () -> {
                });
            }
            thenWhen(() -> !fighting, 1, this::reportFight);
            then(1, () -> {
                removeFighters();
                player.stop();
                zone.walkTo(player.getFeetX(), player.getFeetY());
                target = placeBeside(zone, player, new StandingMonster(0, 0, 22), 0, 100);
            });
            // AC4: twenty hits in one update.
            then(1, () -> {
                mark = sounds().getUpdates() + 1;
                for (int i = 0; i < 20; i++) {
                    zone.strike(target, Damage.physical(0.01));
                }
            });
            then(1, () -> {
                java.util.List<SoundEffects.Event> hits = events(mark, mark, "hit_flesh");
                note("AC4 forced burst: 20 hits through ZoneScene.strike in one update -> " + hits.size()
                        + " hit_flesh event(s) (one = " + (hits.size() == 1) + "), count " + (hits.isEmpty() ? 0
                        : hits.get(0).count()) + " (20 = " + (!hits.isEmpty() && hits.get(0).count() == 20) + "): "
                        + lines(hits));
            });
            // AC6: a forced critical strike, then a normal hit.
            then(1, () -> {
                mark = sounds().getUpdates() + 1;
                zone.getCombat().forceCriticalStrikes(true);
                zone.strike(target, Damage.physical(0.01));
                zone.getCombat().forceCriticalStrikes(false);
            });
            then(1, () -> {
                note("AC6 forced critical strike: " + lines(events(mark, mark, null)));
                mark = sounds().getUpdates() + 1;
                zone.strike(target, Damage.physical(0.01));
            });
            then(1, () -> note("AC6 normal hit: " + lines(events(mark, mark, null)) + "; hit_crit and hit_flesh are two"
                    + " separate events = " + (!events(mark - 1, mark - 1, "hit_crit").isEmpty()
                    && !events(mark, mark, "hit_flesh").isEmpty())));
            // AC7: the same hit 200, 1 000 and 1 500 px from the player.
            then(1, () -> zone.getInstance().removeMonsterNow(target));
            for (double distance : new double[]{200, 1000, 1500}) {
                then(1, () -> {
                    target = standingAt(distance);
                    mark = sounds().getUpdates() + 1;
                    zone.strike(target, Damage.physical(0.01));
                });
                then(1, () -> {
                    double full = sounds().getTable().lineFor("hit_flesh").gain() * SoundEffects.MASTER_VOLUME;
                    java.util.List<SoundEffects.Event> hits = events(mark, mark, "hit_flesh");
                    double gain = hits.isEmpty() ? -1 : hits.get(0).gain();
                    double measured = Math.hypot(target.getFeetX() - player.getFeetX(), target.getFeetY() - player.getFeetY());
                    String check = distance == 200 ? "within 0.05 of full = " + (Math.abs(gain - full) <= 0.05)
                            : distance == 1000 ? "between 0.2 and 0.6 of full = " + (gain >= 0.2 * full && gain <= 0.6 * full)
                            : "0 = " + (gain == 0);
                    note(String.format(java.util.Locale.ROOT, "AC7 hit %.0f px from the player (measured %.1f): gain %.3f,"
                                    + " full %.3f (table gain %.2f x master %.2f), ratio %.3f, %s: %s", distance, measured, gain,
                            full, sounds().getTable().lineFor("hit_flesh").gain(), SoundEffects.MASTER_VOLUME, gain / full,
                            check, lines(hits)));
                    zone.getInstance().removeMonsterNow(target);
                });
            }
            // AC8: 120 updates standing, then 120 walking in a straight line.
            then(1, () -> {
                player.stop();
                zone.walkTo(player.getFeetX(), player.getFeetY());
            });
            then(120, () -> mark = sounds().getUpdates() + 1);
            then(1, () -> {
                int steps = events(mark, sounds().getUpdates(), "footstep").size();
                note("AC8 standing still for 120 updates (sound updates " + mark + "-" + sounds().getUpdates()
                        + "): footsteps " + steps + " (0 = " + (steps == 0) + "), player state " + player.getState());
                double[] end = straightLine();
                zone.walkTo(end[0], end[1]);
                mark = sounds().getUpdates() + 1;
                note(String.format(java.util.Locale.ROOT, "AC8 walking from (%.0f, %.0f) to (%.0f, %.0f), open ground all"
                                + " the way (%.0f px at %.2f px/update)", player.getFeetX(), player.getFeetY(), end[0], end[1],
                        end[2], player.getSpeed()));
            });
            then(120, () -> {
            });
            then(1, () -> {
                int last = mark + 119;
                java.util.List<SoundEffects.Event> steps = events(mark, last, "footstep");
                java.util.List<Integer> gaps = new java.util.ArrayList<>();
                for (int i = 1; i < steps.size(); i++) {
                    gaps.add(steps.get(i).update() - steps.get(i - 1).update());
                }
                int shortest = gaps.isEmpty() ? 0 : java.util.Collections.min(gaps);
                int longest = gaps.isEmpty() ? 0 : java.util.Collections.max(gaps);
                double mean = gaps.stream().mapToInt(Integer::intValue).average().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC8 walking 120 updates (sound updates %d-%d): footsteps %d"
                                + " (4-12 = %b), at updates %s, intervals %s (shortest %d, longest %d, mean %.1f; within 30%%"
                                + " of each other = %b); the walk sheet has %d frames of %d updates: a step every %d updates",
                        mark, last, steps.size(), steps.size() >= 4 && steps.size() <= 12, updatesOf(steps), gaps, shortest,
                        longest, mean, !gaps.isEmpty() && (longest - shortest) <= 0.3 * mean,
                        player.getFrameCount(Creature.State.WALK), player.getStateDuration(Creature.State.WALK)
                                / player.getFrameCount(Creature.State.WALK),
                        player.getStateDuration(Creature.State.WALK) / 2));
                player.stop();
                zone.walkTo(player.getFeetX(), player.getFeetY());
            });
            // AC9: twelve different events in one update, each farther (quieter) than the one before.
            thenWhen(() -> sounds().getVoicesPlaying() == 0, 1, () -> {
                mark = sounds().getUpdates() + 1;
                java.util.List<SfxTable.Line> table = sounds().getTable().getLines();
                for (int i = 0; i < table.size(); i++) {
                    sounds().play(table.get(i).eventId(), player.getFeetX() + 400 + 70 * i, player.getFeetY());
                }
                note("AC9 burst: " + table.size() + " different events asked in one update, 400 + 70 x i px away");
                droppedBefore = sounds().getDropped();
            });
            then(1, () -> {
                java.util.List<SoundEffects.Event> burst = events(mark, mark, null);
                double quietestPlayed = Double.MAX_VALUE;
                double loudestDropped = 0;
                int played = 0;
                int dropped = 0;
                for (SoundEffects.Event event : burst) {
                    if (event.played()) {
                        played++;
                        quietestPlayed = Math.min(quietestPlayed, event.gain());
                    } else if (event.reason() != null && event.reason().startsWith("dropped")) {
                        dropped++;
                        loudestDropped = Math.max(loudestDropped, event.gain());
                    }
                }
                note(String.format(java.util.Locale.ROOT, "AC9 started %d, playing at once %d (at most %d = %b), dropped = %d"
                                + " (4 = %b, the voice count says %d), loudest dropped gain %.3f <= quietest played %.3f = %b: %s",
                        played, sounds().getVoicesPlaying(), SoundEffects.MAX_VOICES,
                        sounds().getVoicesPlaying() <= SoundEffects.MAX_VOICES, dropped, dropped == 4,
                        sounds().getDropped() - droppedBefore, loudestDropped, quietestPlayed,
                        loudestDropped <= quietestPlayed, lines(burst)));
            });
            // AC10: the Escape menu open for 120 updates, plays asked all along; then a swing.
            tapKey(java.awt.event.KeyEvent.VK_ESCAPE);
            then(1, () -> {
                mark = sounds().getUpdates() + 1;
                note("AC10 Escape menu open = " + zone.getEscapeMenu().isOpen() + ", effects paused = "
                        + sounds().isPaused());
            });
            for (int i = 0; i < 120; i++) {
                then(1, () -> {
                    SoundEffects.fire("swing");
                    SoundEffects.fire("hit_flesh", player.getFeetX(), player.getFeetY());
                });
            }
            then(1, () -> {
                int logged = events(mark, sounds().getUpdates(), null).size();
                note("AC10 120 updates with the menu open (sound updates " + mark + "-" + sounds().getUpdates()
                        + "), a swing and a hit asked each update: events logged " + logged + " (0 = " + (logged == 0)
                        + "), menu still open = " + zone.getEscapeMenu().isOpen());
            });
            tapKey(java.awt.event.KeyEvent.VK_ESCAPE);
            then(1, () -> {
                note("AC10 menu closed: open = " + zone.getEscapeMenu().isOpen() + ", paused = " + sounds().isPaused());
                mark = sounds().getUpdates() + 1;
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            tapKey(java.awt.event.KeyEvent.VK_SPACE);
            thenWhen(() -> !events(mark, sounds().getUpdates(), "swing").isEmpty(), 1, () -> note("AC10 the next"
                    + " attack after closing: " + lines(events(mark, sounds().getUpdates(), "swing"))));
            // AC12: the inventory's close button, a flask and a gem picked up, a Scroll dropped.
            tapKey(java.awt.event.KeyEvent.VK_I);
            then(5, () -> note("AC12 inventory open = " + zone.isInventoryOpen()));
            then(1, () -> {
                mark = sounds().getUpdates() + 1;
                clickAt(game, zone.getInventoryPanel().closeButtonCentre());
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> note("AC12 one click on the inventory's close button: inventory open = "
                    + zone.isInventoryOpen() + ", events " + lines(events(mark, sounds().getUpdates(), null))
                    + ", ui_click = " + !events(mark, sounds().getUpdates(), "ui_click").isEmpty()));
            pickUp(new Item(ItemBase.SMALL_LIFE_FLASK), "flask");
            pickUp(ItemGenerator.gem(GemType.HEAVY_STRIKE), "gem");
            then(1, () -> {
                mark = sounds().getUpdates() + 1;
                Item scroll = new Item(ItemBase.SCROLL_OF_WISDOM, 1);
                zone.getInstance().addGroundItem(new GroundItem(scroll, player.getFeetX() + 40, player.getFeetY()));
            });
            then(1, () -> note("AC12 a Scroll of Wisdom dropped (AreaInstance.addGroundItem, the path every drop takes):"
                    + " " + lines(events(mark, sounds().getUpdates(), null)) + ", scroll = "
                    + !events(mark, sounds().getUpdates(), "scroll").isEmpty()));
            // AC11: the fight's plays asked again, in the same updates, of effects with no sound device.
            then(1, this::replayWithoutDevice);
            then(2, () -> {
                FrameCapture.setUnpaced(false);
                FrameCapture.request("sfx_fight");
                note("AC15 sfx_fight: the Strand and the HUD as before (the effects draw nothing)");
            });
        }

        private void tapKey(int key) {
            then(2, () -> pressKey(game, key, true));
            then(2, () -> pressKey(game, key, false));
        }

        // An item laid beside the player, its label clicked: the player picks it up.
        private void pickUp(Item item, String expected) {
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                lying = new GroundItem(item, player.getFeetX() + 70, player.getFeetY() + 20);
                zone.getInstance().addGroundItemNow(lying);
            });
            thenWhen(() -> zone.getGroundLabels().labelBoxOf(lying) != null, 1, () -> {
                java.awt.Rectangle label = zone.getGroundLabels().labelBoxOf(lying);
                mark = sounds().getUpdates() + 1;
                clickAt(game, new java.awt.Point((int) label.getCenterX(), (int) label.getCenterY()));
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> !zone.getInstance().getGroundItems().contains(lying), 2, () -> note("AC12 " + item.getName()
                    + " picked up: " + lines(events(mark, sounds().getUpdates(), null)) + ", " + expected + " = "
                    + !events(mark, sounds().getUpdates(), expected).isEmpty()));
        }

        private String weaponName() {
            Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            return weapon == null ? "none (bare hands)" : weapon.getName();
        }

        private static String updatesOf(java.util.List<SoundEffects.Event> events) {
            java.util.List<Integer> updates = new java.util.ArrayList<>();
            for (SoundEffects.Event event : events) {
                updates.add(event.update());
            }
            return updates.toString();
        }

        // A point in a straight line from the player with open ground all the way, far enough for
        // 130 updates of walking: {x, y, length}.
        private double[] straightLine() {
            double length = player.getSpeed() * 130 + 40;
            double[] best = null;
            double bestOpen = -1;
            for (int degrees = 0; degrees < 360; degrees += 15) {
                double angle = Math.toRadians(degrees);
                double open = 0;
                while (open < length && zone.isOpenGround(player.getFeetX() + Math.cos(angle) * (open + 10),
                        player.getFeetY() + Math.sin(angle) * (open + 10))) {
                    open += 10;
                }
                if (open > bestOpen) {
                    bestOpen = open;
                    best = new double[]{player.getFeetX() + Math.cos(angle) * open,
                            player.getFeetY() + Math.sin(angle) * open, open};
                }
                if (open >= length) {
                    break;
                }
            }
            return best;
        }

        // AC3-AC5: the fight's events, their counts, the merge per update and the damage log.
        private void reportFight() {
            fightRequests = new java.util.ArrayList<>();
            for (SoundEffects.Asked asked : sounds().getRequests()) {
                if (asked.update() <= fightEnd) {
                    fightRequests.add(asked);
                }
            }
            sounds().recordRequests(false);
            java.util.List<SoundEffects.Event> fight = events(fightStart + 1, fightEnd, null);
            for (SoundEffects.Event event : fight) {
                FrameCapture.note("sfx_events_fight: AC3 event " + event.line());
            }
            note("AC3 " + fight.size() + " events over sound updates " + (fightStart + 1) + "-" + fightEnd + " ("
                    + (fightEnd - fightStart) + " updates); device present = " + sounds().isDevicePresent());
            java.util.Map<String, int[]> table = new java.util.LinkedHashMap<>();
            for (SfxTable.Line line : sounds().getTable().getLines()) {
                table.put(line.eventId(), new int[3]);
            }
            java.util.Map<String, Integer> perUpdate = new java.util.HashMap<>();
            int most = 0;
            for (SoundEffects.Event event : fight) {
                int[] counts = table.computeIfAbsent(event.eventId(), id -> new int[3]);
                if (event.count() > 0) {
                    counts[0]++;
                    counts[1] += event.count();
                    most = Math.max(most, perUpdate.merge(event.update() + ";" + event.eventId(), 1, Integer::sum));
                }
                counts[2] += event.played() ? 1 : 0;
            }
            note("AC3 summary: event id | fired (merged per update) | plays asked | started");
            for (java.util.Map.Entry<String, int[]> entry : table.entrySet()) {
                note(String.format(java.util.Locale.ROOT, "AC3 summary: %-15s | %4d | %4d | %4d", entry.getKey(),
                        entry.getValue()[0], entry.getValue()[1], entry.getValue()[2]));
            }
            int swings = table.get("swing")[0];
            int hits = table.get("hit_flesh")[0];
            int steps = table.get("footstep")[0];
            int drops = table.get("item_drop_small")[0] + table.get("gem")[0];
            note(String.format(java.util.Locale.ROOT, "AC3 swing %d (at least 10 = %b), hit_flesh %d (at least 8 = %b),"
                            + " footstep %d (at least 20 = %b), item_drop_small + gem from drops %d (at least 1 = %b)", swings,
                    swings >= 10, hits, hits >= 8, steps, steps >= 20, drops, drops >= 1));
            note("AC4 the most events of one id started in one update: " + most + " (at most 1 = " + (most <= 1) + ")");
            int landed = 0;
            int missed = 0;
            int updatesWithHits = 0;
            int matched = 0;
            int missOnly = 0;
            int missOnlySilent = 0;
            int hitEvents = 0;
            int merged = 0;
            for (SoundEffects.Event event : fight) {
                if (event.eventId().startsWith("hit_") && event.count() > 0) {
                    hitEvents++;
                    merged += event.count();
                }
            }
            int strays = hitEvents;
            for (java.util.Map.Entry<Integer, int[]> entry : damageLog.entrySet()) {
                int update = entry.getKey();
                if (update <= fightStart || update > fightEnd) {
                    continue;
                }
                landed += entry.getValue()[0];
                missed += entry.getValue()[1];
                int sounded = 0;
                for (SoundEffects.Event event : fight) {
                    if (event.update() == update && event.eventId().startsWith("hit_") && event.count() > 0) {
                        sounded += event.count();
                        strays--;
                    }
                }
                if (entry.getValue()[0] > 0) {
                    updatesWithHits++;
                    matched += sounded == entry.getValue()[0] ? 1 : 0;
                } else {
                    missOnly++;
                    missOnlySilent += sounded == 0 ? 1 : 0;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC5 damage log: hits landed %d (the player's and the monsters'), attacks"
                            + " missed %d; hit_* events %d, merging %d hits (equal to the hits landed = %b); updates with a"
                            + " landed hit %d, each with a hit_* event of that many hits in the same update: %d (all = %b);"
                            + " updates with misses only %d, without a hit_* event: %d (all = %b); hit_* events in an update"
                            + " without a landed hit: %d", landed, missed, hitEvents, merged, merged == landed,
                    updatesWithHits, matched, matched == updatesWithHits, missOnly, missOnlySilent,
                    missOnlySilent == missOnly, strays));
        }

        // AC11: effects made without a sound device are asked the fight's plays in the same updates.
        private void replayWithoutDevice() {
            SoundEffects silent = new SoundEffects(sounds().getTable(), false);
            boolean noException = true;
            java.util.List<String> again = new java.util.ArrayList<>();
            try {
                int index = 0;
                for (int update = fightStart + 1; update <= fightEnd; update++) {
                    while (index < fightRequests.size() && fightRequests.get(index).update() == update) {
                        silent.ask(fightRequests.get(index).eventId(), fightRequests.get(index).factor());
                        index++;
                    }
                    silent.update();
                }
                for (SoundEffects.Event event : silent.getEvents()) {
                    again.add(event.line());
                }
            } catch (RuntimeException e) {
                noException = false;
                note("AC11 exception: " + e + "  <-- WRONG");
            }
            java.util.List<String> normal = new java.util.ArrayList<>();
            for (SoundEffects.Event event : events(fightStart + 1, fightEnd, null)) {
                normal.add(new SoundEffects.Event(event.update() - fightStart, event.eventId(), event.file(), event.gain(),
                        event.count(), event.played(), event.reason()).line());
            }
            note("AC11 no device: device present = " + silent.isDevicePresent() + " (forced absent), ended without an"
                    + " exception = " + noException + ", " + fightRequests.size() + " plays asked again, " + again.size()
                    + " events logged, the same event log as the normal run (" + normal.size() + " events, update numbers"
                    + " counted from the fight's start) = " + again.equals(normal) + "; the normal run's device present = "
                    + sounds().isDevicePresent());
            for (int i = 0; i < Math.min(5, again.size()); i++) {
                note("AC11 first events without a device: " + again.get(i) + "   normal: " + normal.get(i));
            }
            silent.stop();
        }
    }

    // AC13: 300 updates of walking with six different effects asked every 10 updates; the frame
    // times, the time of each play call on the game thread and where each clip was first loaded.
    static class SfxFrameTime extends ExitScript {
        private static final int WALK_UPDATES = 300;
        private static final String[] BURST = {"swing", "hit_flesh", "footstep", "item_drop_small", "ui_click", "gem"};
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Long> playNanos = new java.util.ArrayList<>();
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int walked;
        private boolean walking;

        @Override
        protected String name() {
            return "sfx_frame_time";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (zone == null || !walking) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            progress = MinimapExplored.followWay(zone, player, way, progress);
            walked++;
            if (walked % 10 == 0) {
                for (String event : BURST) {
                    long start = System.nanoTime();
                    SoundEffects.fire(event, player.getFeetX() + 50, player.getFeetY());
                    playNanos.add(System.nanoTime() - start);
                }
            }
            if (walked == WALK_UPDATES) {
                walking = false;
                player.stop();
                zone.walkTo(player.getFeetX(), player.getFeetY());
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
                progress = 0;
                walking = true;
                note("walk starts on the Strand; every 10 updates " + String.join(", ", BURST) + " are asked");
            });
            thenWhen(() -> !walking, 1, () -> {
                note(frameTimeSummary("AC13 frames of the 300-update walk", frames));
                note(frameLimits("AC13 walk with a burst of 6 effects every 10 updates", frames));
                java.util.List<Long> sorted = new java.util.ArrayList<>(playNanos);
                java.util.Collections.sort(sorted);
                double average = sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
                double p95 = sorted.isEmpty() ? 0 : sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1) / 1e6;
                double slowest = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1) / 1e6;
                note(String.format(java.util.Locale.ROOT, "AC13 %d play calls on the game thread: average %.4f ms (under 1"
                                + " = %b), 95th percentile %.4f ms (under 3 = %b), slowest %.4f ms", sorted.size(), average,
                        average < 1, p95, p95 < 3, slowest));
                SoundEffects sounds = game.getSoundEffects();
                java.util.List<String> loads = sounds.getAudio().getClipLoads();
                boolean allAudio = !loads.isEmpty();
                for (String load : loads) {
                    allAudio &= load.contains("thread \"audio\"");
                    note("AC13 clip load: " + load);
                }
                note("AC13 " + loads.size() + " clip loads, all on the audio thread = " + allAudio + "; events logged "
                        + sounds.getEvents().size() + ", device present = " + sounds.isDevicePresent());
                FrameCapture.request("sfx_frame_time");
            });
        }
    }
}
