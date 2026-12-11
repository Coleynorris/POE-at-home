package scenarios;

import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.world.Terrain;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Helpers shared by the capture scenarios of several features.
public final class ScenarioSupport {
    private ScenarioSupport() {
    }

    // The sheet a creature shows now: the path (no tint) of its current state's sprite.
    static String shownSheet(Exile.actors.Creature creature) {
        return creature.getSprite(creature.getState()).getPath();
    }

    // Frame count, average, 95th percentile and slowest of a list of frame times (ms),
    // as one line for the notes.
    static String frameTimeSummary(String label, java.util.List<Double> millis) {
        java.util.List<Double> sorted = new java.util.ArrayList<>(millis);
        java.util.Collections.sort(sorted);
        int count = sorted.size();
        double total = 0;
        for (double value : sorted) {
            total += value;
        }
        return String.format(java.util.Locale.ROOT,
                "%s: %d frames, average %.2f ms, p95 %.2f ms, slowest %.2f ms",
                label, count, total / Math.max(1, count), percentile(sorted, 95), count == 0 ? 0 : sorted.get(count - 1));
    }

    // After a scenario puts the player far away, the ground of the new view is painted at
    // once, as the loading screen does, so a shot a few updates later shows the real ground
    // and not the painter's flat placeholders (normal walking never jumps a screen at once).
    // The view is centred as the zone will centre it (stopped at the map's edges).
    static void paintGroundAround(ZoneScene zone, Player player) {
        Engine.Camera camera = zone.getCamera();
        camera.centerOn(player.getFeetX(), player.getFeetY());
        Terrain.load(zone.getInstance().getMap()).prepareAround(camera.getX() + Engine.Config.GAME_WIDTH / 2.0,
                camera.getY() + Engine.Config.GAME_HEIGHT / 2.0);
    }

    // The value below which the given percent of a sorted list falls (nearest rank).
    static double percentile(java.util.List<Double> sorted, int percent) {
        if (sorted.isEmpty()) {
            return 0;
        }
        int rank = (int) Math.ceil(percent / 100.0 * sorted.size());
        return sorted.get(Math.max(0, rank - 1));
    }

    // A key press or release, as the keyboard would send it to the game pad.
    static void pressKey(ExileGame game, int keyCode, boolean pressed) {
        java.awt.event.KeyEvent event = new java.awt.event.KeyEvent(new java.awt.Label(),
                pressed ? java.awt.event.KeyEvent.KEY_PRESSED : java.awt.event.KeyEvent.KEY_RELEASED,
                System.currentTimeMillis(), 0, keyCode, java.awt.event.KeyEvent.CHAR_UNDEFINED);
        if (pressed) {
            game.getGamePad().keyPressed(event);
        } else {
            game.getGamePad().keyReleased(event);
        }
    }

    static boolean isWalkable(char tile) {
        return tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
    }

    // Puts the mouse on a point and holds the left button (let it go on a later update).
    static void clickAt(ExileGame game, java.awt.Point point) {
        game.getMouse().placeAt(point.x, point.y);
        game.getMouse().setLeftPressed(true);
    }

    // Puts the mouse on a monster's body: the first point above its feet where no other
    // monster stands in front of it.
    static void pointAt(ExileGame game, ZoneScene zone, Monster monster) {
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
    static String describe(Monster monster, Player player) {
        double[] resist = monster.getResistances();
        double[] added = monster.getAddedElements();
        return String.format(java.util.Locale.ROOT,
                "rarity %s, name \"%s\", type %s, modifiers %s, maximum life %.2f (base %.2f, with modifiers %.2f), "
                        + "energy shield %.2f, experience %.1f (level %d monster) = %.1f per kill at player level %d, "
                        + "movement %.3f px/update, attack speed x%.2f, damage x%.3f (%.2f-%.2f), "
                        + "physical reduction %.0f%%, evasion %.0f (player hits %.0f%%), "
                        + "resistances fire/cold/lightning %.0f/%.0f/%.0f%%, added as fire/cold/lightning %.0f/%.0f/%.0f%%",
                monster.getRarity(), monster.getName(), monster.getTypeName(), monster.getModifierNames(),
                monster.getMaximumLife(), monster.getBaseLife(), monster.getLifeBeforeRarity(),
                monster.getMaximumEnergyShield(), monster.getExperience(), monster.getLevel(),
                Experience.forKill(monster.getExperience(), monster.getLevel(), player.getLevel()), player.getLevel(),
                monster.getSpeed(), monster.getAttackSpeed(), monster.getDamageMultiplier(),
                monster.getMinDamage() * monster.getDamageMultiplier(), monster.getMaxDamage() * monster.getDamageMultiplier(),
                monster.getPhysicalReduction(), monster.getEvasion(),
                100 * monster.chanceToBeHit(player.getStats().get(Stat.ACCURACY)),
                resist[0], resist[1], resist[2], added[0], added[1], added[2]);
    }

    static boolean close(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    // The zone's projectiles. Read from the private field, so ZoneScene keeps no method
    // that only capture runs would use.
    static SkillEffects effectsOf(ZoneScene zone) {
        try {
            java.lang.reflect.Field field = ZoneScene.class.getDeclaredField("effects");
            field.setAccessible(true);
            return (SkillEffects) field.get(zone);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ZoneScene.effects not found", e);
        }
    }

    // Average and slowest of a list of frame times against the 16.7 ms / 50 ms limits.
    static String frameLimits(String label, java.util.List<Double> millis) {
        double total = 0;
        double slowest = 0;
        for (double value : millis) {
            total += value;
            slowest = Math.max(slowest, value);
        }
        double average = total / Math.max(1, millis.size());
        return String.format(java.util.Locale.ROOT, "%s: average %.2f ms under 16.7 = %b, slowest %.2f ms under 50 = %b",
                label, average, average < 16.7, slowest, slowest < 50);
    }

    // The player's movement speed as a line for the notes: the stat (%) and px per update.
    static String speedNote(Player player) {
        return String.format(java.util.Locale.ROOT, "Movement Speed stat %.2f%%, getSpeed() %.4f px per update",
                player.getStats().get(Stat.MOVEMENT_SPEED), player.getSpeed());
    }

    // What the three combat scenarios share (Defences: hit chance, armour, stun).
    static final String COMBAT_SOURCE = "combat test";

    // The zone's normal monsters taken away and the boss calm, so only the placed ones fight.
    static void clearForCombat(ZoneScene zone) {
        zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
        for (Monster monster : zone.getInstance().getMonsters()) {
            monster.setNoticeRange(0);
        }
    }

    // Puts a monster at an open spot about this far from the player, in this direction
    // (turned a little further round until the ground is open), loaded with the zone's light.
    static <T extends Monster> T placeBeside(ZoneScene zone, Player player, T monster, double angle,
                                                     double distance) {
        for (int turn = 0; turn < 24; turn++) {
            double a = angle + turn * Math.PI / 12;
            double x = player.getFeetX() + Math.cos(a) * distance;
            double y = player.getFeetY() + Math.sin(a) * distance;
            if (zone.isOpenGround(x, y)) {
                monster.placeAt(x, y);
                break;
            }
        }
        zone.prepare(monster);
        monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                player.getFeetY() - monster.getFeetY()));
        zone.getInstance().addMonsterNow(monster);
        return monster;
    }

    // Sets a player stat to a value through one flat modifier of the combat source. The
    // stat may also have increases (the total is (flat) x (1 + increased)), so the flat
    // part needed is found from how much one more flat point adds.
    static void setStat(Player player, Stat stat, double value) {
        Stats stats = player.getStats();
        stats.removeSource(COMBAT_SOURCE);
        double without = stats.get(stat);
        stats.add(Modifier.flat(stat, 1000, COMBAT_SOURCE));
        double perPoint = (stats.get(stat) - without) / 1000;
        stats.removeSource(COMBAT_SOURCE);
        stats.add(Modifier.flat(stat, (value - without) / perPoint, COMBAT_SOURCE));
    }

    // The run of `middle` tiles (at least minLength long, at most maxLength) with floor
    // before and after, read from the map. Preferred: the run with the most columns that
    // have the same kind just above and below it (a stream or a cliff band crossed, not a
    // shore edge, so the picture shows it too); then the one nearest the player's spawn.
    // Null if the map has none.
    static TileRun findRun(ZoneMap map, char middle, int minLength, int maxLength, int floorBefore,
                                   int floorAfter) {
        TileRun best = null;
        double bestDistance = Double.MAX_VALUE;
        double bestCovered = -1;
        int size = map.getTileSize();
        for (int row = 0; row < map.getRows(); row++) {
            int column = 0;
            while (column < map.getColumns()) {
                if (map.tileAtCell(column, row) != middle) {
                    column++;
                    continue;
                }
                int start = column;
                while (column < map.getColumns() && map.tileAtCell(column, row) == middle) {
                    column++;
                }
                int length = column - start;
                if (length >= minLength && length <= maxLength
                        && floorRun(map, row, start - floorBefore, floorBefore)
                        && floorRun(map, row, column, floorAfter)) {
                    double distance = Math.hypot((start + length / 2.0) * size - map.getSpawnX(),
                            (row + 0.5) * size - map.getSpawnY());
                    double covered = 0;
                    for (int c = start; c < column; c++) {
                        if (map.tileAtCell(c, row - 1) == middle && map.tileAtCell(c, row + 1) == middle) {
                            covered++;
                        }
                    }
                    covered /= length;
                    if (covered > bestCovered || covered == bestCovered && distance < bestDistance) {
                        bestCovered = covered;
                        bestDistance = distance;
                        best = new TileRun(row, start, length);
                    }
                }
            }
        }
        return best;
    }

    static boolean floorRun(ZoneMap map, int row, int from, int count) {
        for (int column = from; column < from + count; column++) {
            if (map.tileAtCell(column, row) != ZoneMap.FLOOR) {
                return false;
            }
        }
        return true;
    }

    static String xy(double[] at) {
        return at == null ? "none" : String.format(java.util.Locale.ROOT, "%.1f,%.1f", at[0], at[1]);
    }

    // A standing Drowned this far from the player in this direction, loaded and facing it.
    static StandingMonster standingAt(ZoneScene zone, Player player, double angle, double distance,
                                              long seed) {
        StandingMonster monster = new StandingMonster(0, 0, seed);
        monster.placeAt(player.getFeetX() + Math.cos(angle) * distance, player.getFeetY() + Math.sin(angle) * distance);
        zone.prepare(monster);
        monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                player.getFeetY() - monster.getFeetY()));
        zone.getInstance().addMonsterNow(monster);
        return monster;
    }

    // The mouse over a world point (the camera as the zone centres it on the player).
    static void pointAtWorld(ExileGame game, ZoneScene zone, double x, double y) {
        zone.getCamera().centerOn(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
        game.getMouse().placeAt(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y));
    }

    static String f1(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    // --- The real starting kit (C03) ---

    static final EquipmentSlot[] KIT_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5, EquipmentSlot.MAIN_HAND};

    // "FLASK_1=Small Life Flask, ..., MAIN_HAND=empty".
    static String kitEquipment(Player player) {
        StringBuilder text = new StringBuilder();
        for (EquipmentSlot slot : KIT_SLOTS) {
            Item item = player.getEquipment().get(slot);
            text.append(text.length() == 0 ? "" : ", ").append(slot).append('=')
                    .append(item == null ? "empty" : item.getName());
        }
        return text.toString();
    }

    // "[Scroll of Wisdom x3, Plate Vest]" (stacks with their count).
    static String kitBag(Player player) {
        StringBuilder text = new StringBuilder("[");
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            Item item = placed.item();
            text.append(text.length() == 1 ? "" : ", ").append(item.getName())
                    .append(item.getBase().isCurrency() ? " x" + item.getStackSize() : "");
        }
        return text.append(']').toString();
    }

    // Gems in the bag, socketed in the bag's items and in every equipped item.
    static int gemsAnywhere(Player player) {
        int gems = 0;
        java.util.List<Item> items = new java.util.ArrayList<>();
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            items.add(placed.item());
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (player.getEquipment().get(slot) != null) {
                items.add(player.getEquipment().get(slot));
            }
        }
        for (Item item : items) {
            gems += item.getBase().getGem() != null ? 1 : 0;
            for (Item.Socket socket : item.getSockets()) {
                gems += socket.getGem() != null ? 1 : 0;
            }
        }
        return gems;
    }

    static String kitAttack(Player player) {
        return "attack damage " + player.getAttackMinDamage() + "-" + player.getAttackMaxDamage()
                + ", attack time " + player.getAttackTimeMillis() + " ms";
    }

    // "sockets = 2, colours RED RED, linked = true, gems null null".
    static String kitSockets(Item item) {
        StringBuilder colours = new StringBuilder();
        StringBuilder gems = new StringBuilder();
        for (Item.Socket socket : item.getSockets()) {
            colours.append(' ').append(socket.getColour());
            gems.append(' ').append(socket.getGem() == null ? "null" : socket.getGem().getName());
        }
        return "sockets = " + item.getSockets().size() + ", colours" + colours
                + ", linked = " + (item.getSockets().size() == 2 && item.isLinkedToNext(0)) + ", gems" + gems;
    }

    static final String MARAUDER_IDLE = "poe/marauder/marauder_idle_unarmed";

    // The nearest walkable point to (x, y), searched in growing rings.
    static double[] walkableNear(ZoneMap map, double x, double y) {
        for (int distance = 0; distance <= 2000; distance += 16) {
            int steps = Math.max(1, distance / 8);
            for (int step = 0; step < steps; step++) {
                double angle = Math.PI * 2 * step / steps;
                double px = x + Math.cos(angle) * distance;
                double py = y + Math.sin(angle) * distance;
                if (map.isWalkable(px, py) && map.isWalkable(px + 24, py) && map.isWalkable(px - 24, py)
                        && map.isWalkable(px, py + 24) && map.isWalkable(px, py - 24)) {
                    return new double[]{px, py};
                }
            }
        }
        return new double[]{x, y};
    }

    static String box(java.awt.Rectangle box) {
        return box == null ? "none" : "(" + box.x + ", " + box.y + ") " + box.width + " x " + box.height;
    }

    // The door and waypoint marks a map drew: "[n] mark; mark".
    static String describeMarks(java.util.List<Exile.ui.MapMarks.Mark> marks) {
        StringBuilder text = new StringBuilder("[" + marks.size() + "]");
        for (int i = 0; i < marks.size(); i++) {
            text.append(i == 0 ? " " : "; ").append(marks.get(i).describe());
        }
        return text.toString();
    }

    // A WAV of the resources: size, length, rate and channels read back from its header.
    static String describeWav(String resourcePath) {
        return describeWav(resourcePath, true);
    }

    // track: a game track (at least 20 s, AC1), not a test tone.
    static String describeWav(String resourcePath, boolean track) {
        java.net.URL url = ScenarioRegistry.class.getClassLoader().getResource(resourcePath);
        if (url == null) {
            return "resources/" + resourcePath + " missing";
        }
        try {
            java.io.File file = new java.io.File(url.toURI());
            javax.sound.sampled.AudioFileFormat header = javax.sound.sampled.AudioSystem.getAudioFileFormat(file);
            javax.sound.sampled.AudioFormat format = header.getFormat();
            double seconds = header.getFrameLength() / format.getFrameRate();
            return String.format(java.util.Locale.ROOT, "resources/%s, %d bytes, %.2f s%s, %.0f Hz,"
                            + " %d channel(s), %d-bit %s", resourcePath, file.length(), seconds,
                    track ? " (at least 20 s = " + (seconds >= 20) + ")" : "", format.getSampleRate(), format.getChannels(), format.getSampleSizeInBits(), format.getEncoding());
        } catch (Exception e) {
            return "resources/" + resourcePath + " unreadable: " + e;
        }
    }
}
