package scenarios;

import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.FlaskCharges;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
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
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 013-flask-charges-by-rarity:
// Flasks fill by monster rarity (1, 3.5, 6, 11 charges), and the Act 1 flask list with the Quicksilver Flask.
public final class Spec013FlaskChargesByRarity {
    private Spec013FlaskChargesByRarity() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("flask_charges", FlaskChargesByRarity::new);
        registry.register("flask_list", FlaskList::new);
    }

    // Flask charges by the killed monster's rarity: one kill of each rarity (Hillock for the
    // unique) through the zone's own kill path, with flask 1 (Small Life) and flask 3
    // (Quicksilver) emptied before each; then two magic kills in a row, a rare kill on a full
    // flask, and a drink.
    static class FlaskChargesByRarity implements CaptureScenario {
        private Item life;
        private Item quicksilver;
        private long seed = 1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                life = new Item(ItemBase.SMALL_LIFE_FLASK);
                quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                player.getEquipment().equip(EquipmentSlot.FLASK_1, life);
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                // Monsters near the player are taken away so none of them dies or hits by chance.
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                FrameCapture.note("flask_charges: charges per kill in the code (FlaskCharges): normal "
                        + FlaskCharges.forRarity(Rarity.NORMAL) + ", magic " + FlaskCharges.forRarity(Rarity.MAGIC)
                        + ", rare " + FlaskCharges.forRarity(Rarity.RARE) + ", unique " + FlaskCharges.forUnique());
            } else if (updatesInZone == 31) {
                killOne(zone, player, Rarity.NORMAL, 1.0, 1);
            } else if (updatesInZone == 32) {
                killOne(zone, player, Rarity.MAGIC, 3.5, 3);
            } else if (updatesInZone == 33) {
                killOne(zone, player, Rarity.RARE, 6.0, 6);
            } else if (updatesInZone == 34) {
                killOne(zone, player, null, 11.0, 11);
            } else if (updatesInZone == 35) {
                empty();
                kill(zone, player, Rarity.MAGIC);
                kill(zone, player, Rarity.MAGIC);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: two magic kills in a row: Small Life exact %.1f shown %d (expected 7.0 / 7) -> %b; "
                                + "Quicksilver exact %.1f shown %d",
                        life.getExactCharges(), life.getCharges(), life.getExactCharges() == 7.0 && life.getCharges() == 7,
                        quicksilver.getExactCharges(), quicksilver.getCharges()));
            } else if (updatesInZone == 36) {
                life.setCharges(21);
                kill(zone, player, Rarity.RARE);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: full Small Life Flask (21) after a rare kill: exact %.1f shown %d of %d "
                                + "(expected 21, never above the maximum) -> %b",
                        life.getExactCharges(), life.getCharges(), ItemBase.SMALL_LIFE_FLASK.getMaxCharges(),
                        life.getExactCharges() == 21.0));
            } else if (updatesInZone == 37) {
                double before = life.getExactCharges();
                boolean drunk = player.useFlask(EquipmentSlot.FLASK_1);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_charges: Small Life Flask drunk = %b: exact charges %.1f -> %.1f, dropped by %.1f "
                                + "(chargesPerUse %d) -> %b; shown %d; liquid level %d/%d of the bottle",
                        drunk, before, life.getExactCharges(), before - life.getExactCharges(),
                        ItemBase.SMALL_LIFE_FLASK.getChargesPerUse(),
                        before - life.getExactCharges() == ItemBase.SMALL_LIFE_FLASK.getChargesPerUse(),
                        life.getCharges(), life.getCharges(), ItemBase.SMALL_LIFE_FLASK.getMaxCharges()));
            } else if (updatesInZone == 45) {
                FrameCapture.request("flask_charges");
                FrameCapture.note("flask_charges: shot flask_charges, the HUD with flask 1 at " + life.getCharges()
                        + " of 21 and the Quicksilver in slot 3 at " + quicksilver.getCharges() + " of 60");
            } else if (updatesInZone == 47) {
                game.stop();
            }
        }

        // Empties both flasks, kills one monster of the rarity (null: Hillock) and logs both flasks.
        private void killOne(ZoneScene zone, Player player, Rarity rarity, double expected, int expectedShown) {
            empty();
            String what = kill(zone, player, rarity);
            boolean right = life.getExactCharges() == expected && life.getCharges() == expectedShown
                    && quicksilver.getExactCharges() == expected && quicksilver.getCharges() == expectedShown;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_charges: empty flasks, one %s killed: Small Life exact %.1f shown %d, Quicksilver exact %.1f "
                            + "shown %d (expected %.1f / %d) -> %b",
                    what, life.getExactCharges(), life.getCharges(), quicksilver.getExactCharges(),
                    quicksilver.getCharges(), expected, expectedShown, right));
        }

        private void empty() {
            life.setCharges(0);
            quicksilver.setCharges(0);
        }

        // A monster of the rarity (null: the zone's Hillock) killed by one hit through the
        // zone's damage path (ZoneScene.strike -> damage), as the player's blows do.
        private String kill(ZoneScene zone, Player player, Rarity rarity) {
            Monster monster = null;
            if (rarity == null) {
                for (Monster each : zone.getInstance().getMonsters()) {
                    if (each.isUnique() && !each.isDead()) {
                        monster = each;
                    }
                }
                if (monster == null) {
                    return "unique (no living Hillock found!)";
                }
            } else {
                monster = new Monster(player.getFeetX() + 200, player.getFeetY() + 60, seed);
                if (rarity != Rarity.NORMAL) {
                    MonsterModifiers.give(monster, rarity, new java.util.Random(seed));
                }
                seed++;
                monster.setNoticeRange(0);
                zone.prepare(monster);
                zone.getInstance().addMonsterNow(monster);
            }
            boolean alive = !monster.isDead();
            zone.strike(monster, Damage.physical(1_000_000));
            return String.format(java.util.Locale.ROOT, "%s %s (rarity %s, unique %b, killed by the hit %b)",
                    rarity == null ? "unique" : rarity.name().toLowerCase(), monster.getName(), monster.getRarity(),
                    monster.isUnique(), alive && monster.isDead());
        }
    }

    // The Act 1 flasks: the seven bases' numbers next to the game's, the Quicksilver Flask
    // drunk twice, its tooltip over HUD slot 3 (with 300 frame times), then the Medium and
    // Large flasks in the inventory.
    static class FlaskList implements CaptureScenario {
        // The game's numbers (Flasks rows 0-2, 15-17, 38: LifePerUse, ManaPerUse, RecoveryTime / 10;
        // ComponentCharges MaxCharges, PerCharge; BuffStatValues of flask_utility_sprint).
        private static final Object[][] GAME = {
                {ItemBase.SMALL_LIFE_FLASK, "Small Life Flask", 70, 0, 3.0, 21, 7, 0},
                {ItemBase.MEDIUM_LIFE_FLASK, "Medium Life Flask", 150, 0, 3.5, 28, 8, 0},
                {ItemBase.LARGE_LIFE_FLASK, "Large Life Flask", 250, 0, 3.5, 30, 9, 0},
                {ItemBase.SMALL_MANA_FLASK, "Small Mana Flask", 0, 50, 3.0, 24, 6, 0},
                {ItemBase.MEDIUM_MANA_FLASK, "Medium Mana Flask", 0, 70, 3.5, 30, 7, 0},
                {ItemBase.LARGE_MANA_FLASK, "Large Mana Flask", 0, 90, 4.0, 35, 8, 0},
                {ItemBase.QUICKSILVER_FLASK, "Quicksilver Flask", 0, 0, 6.0, 60, 30, 40}};
        private static final int TOOLTIP_AT = 40;
        private static final int SAMPLE = 300;
        private Item quicksilver;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            // Frame times of the SAMPLE updates after the mouse goes on the slot.
            int sampleEnd = TOOLTIP_AT + SAMPLE;
            if (updatesInZone == 30) {
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                noteTable();
                quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                drink(player, "first");
                drink(player, "second (right after)");
            } else if (updatesInZone == 35) {
                drink(player, "third (5 updates later, recovery still running " + player.isRecovering(quicksilver) + ")");
            } else if (updatesInZone == TOOLTIP_AT) {
                java.awt.Point slot = zone.getHud().flaskSlotCentre(EquipmentSlot.FLASK_3);
                game.getMouse().placeAt(slot.x, slot.y);
                FrameCapture.note("flask_list: mouse on HUD flask slot 3 at " + slot.x + "," + slot.y
                        + ", slot under the mouse " + zone.getHud().flaskSlotAt(slot.x, slot.y));
            } else if (updatesInZone > TOOLTIP_AT && updatesInZone <= sampleEnd) {
                frameMillis.add(game.getLastFrameMillis());
                if (updatesInZone == TOOLTIP_AT + 10) {
                    FrameCapture.request("flask_list");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "flask_list: shot flask_list, tooltip of %s open: \"Lasts %.2f Seconds\", \"%d%% increased "
                                    + "Movement Speed\", \"Consumes %d of %d Charges on use\", \"Currently has %d Charges\"",
                            quicksilver.getName(), quicksilver.getBase().getRecoverySeconds(),
                            quicksilver.getBase().getMovementSpeedPercent(), quicksilver.getBase().getChargesPerUse(),
                            quicksilver.getBase().getMaxCharges(), quicksilver.getCharges()));
                    // What each HUD slot really holds in the shot, and the picture it is drawn with.
                    EquipmentSlot[] slots = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2, EquipmentSlot.FLASK_3,
                            EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
                    for (int i = 0; i < slots.length; i++) {
                        Item flask = player.getEquipment().get(slots[i]);
                        FrameCapture.note("flask_list: HUD slot " + (i + 1) + ": " + (flask == null ? "empty"
                                : flask.getBase().getDisplayName() + ", " + pictureNote(flask.getBase())));
                    }
                }
                if (updatesInZone == sampleEnd) {
                    noteFrames();
                }
            } else if (updatesInZone == sampleEnd + 1) {
                for (ItemBase base : new ItemBase[]{ItemBase.MEDIUM_LIFE_FLASK, ItemBase.LARGE_LIFE_FLASK,
                        ItemBase.MEDIUM_MANA_FLASK, ItemBase.LARGE_MANA_FLASK}) {
                    Item flask = new Item(base);
                    boolean added = player.getInventory().add(flask);
                    for (Inventory.Placed placed : player.getInventory().getItems()) {
                        if (placed.item() == flask) {
                            FrameCapture.note("flask_list: " + base.getDisplayName() + " added to the inventory = " + added
                                    + " at column " + placed.column() + ", row " + placed.row() + ", " + flask.getWidth()
                                    + "x" + flask.getHeight() + " cells, " + pictureNote(base));
                        }
                    }
                }
                // Away from the inventory and the HUD, so no tooltip covers the flasks.
                game.getMouse().placeAt(300, 300);
                game.getGamePad().press(KeyEvent.VK_I);
            } else if (updatesInZone == sampleEnd + 2) {
                game.getGamePad().release(KeyEvent.VK_I);
            } else if (updatesInZone == sampleEnd + 6) {
                FrameCapture.request("flask_list_inventory");
                FrameCapture.note("flask_list: shot flask_list_inventory, inventory open = " + zone.isInventoryOpen());
            } else if (updatesInZone == sampleEnd + 8) {
                game.stop();
            }
        }

        // Which picture a flask is drawn with (each flask has its own three, cut from the game's sheet).
        private static String pictureNote(ItemBase base) {
            return "own picture " + base.getPicture() + ".png (+ _liquid / _empty)";
        }

        // AC1: each base's numbers in the code next to the game's.
        private void noteTable() {
            FrameCapture.note("flask_list: flask | life | mana | seconds | max charges | per use | movement speed "
                    + "(code / game, equal)");
            for (Object[] row : GAME) {
                ItemBase base = (ItemBase) row[0];
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "flask_list: %s / %s equal = %b | life %d / %d equal = %b | mana %d / %d equal = %b | "
                                + "seconds %.2f / %.2f equal = %b | max %d / %d equal = %b | per use %d / %d equal = %b | "
                                + "speed %d%% / %d%% equal = %b",
                        base.getDisplayName(), row[1], base.getDisplayName().equals(row[1]),
                        base.getLifePerUse(), row[2], base.getLifePerUse() == (int) row[2],
                        base.getManaPerUse(), row[3], base.getManaPerUse() == (int) row[3],
                        base.getRecoverySeconds(), row[4], base.getRecoverySeconds() == (double) row[4],
                        base.getMaxCharges(), row[5], base.getMaxCharges() == (int) row[5],
                        base.getChargesPerUse(), row[6], base.getChargesPerUse() == (int) row[6],
                        base.getMovementSpeedPercent(), row[7], base.getMovementSpeedPercent() == (int) row[7]));
            }
        }

        // AC8: a drink as key 3 does; logs the charges, life and mana around it.
        private void drink(Player player, String which) {
            double lifeBefore = player.getLife();
            double manaBefore = player.getMana();
            double before = quicksilver.getExactCharges();
            boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_list: Quicksilver %s drink: drunk = %b, charges %.1f -> %.1f, recovering %b "
                            + "(lock %.2f s), life %.2f -> %.2f, mana %.2f -> %.2f, life and mana unchanged = %b",
                    which, drunk, before, quicksilver.getExactCharges(), player.isRecovering(quicksilver),
                    quicksilver.getBase().getRecoverySeconds(), lifeBefore, player.getLife(), manaBefore,
                    player.getMana(), lifeBefore == player.getLife() && manaBefore == player.getMana()));
        }

        // AC10: frame times while the tooltip is open.
        private void noteFrames() {
            double total = 0;
            double slowest = 0;
            for (double millis : frameMillis) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frameMillis.size());
            FrameCapture.note(frameTimeSummary("flask_list: tooltip open", frameMillis));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "flask_list: average %.2f ms under 16.7 = %b, slowest %.2f ms under 50 = %b",
                    average, average < 16.7, slowest, slowest < 50));
        }
    }
}
