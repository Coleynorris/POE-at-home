package scenarios;

import Exile.items.Currency;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.items.Rarity;
import Exile.items.SocketColour;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 018-stackable-currency:
// Currency stacks in one inventory cell, Shift-click splits them, currency orbs change items, shards join into full items.
public final class Spec018StackableCurrency {
    private Spec018StackableCurrency() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("currency_stacks", CurrencyStacks::new);
        registry.register("currency_use", CurrencyUse::new);
        registry.register("currency_shards", CurrencyShards::new);
    }

    // AC1-AC3, AC9: stacks of 3 Scrolls of Wisdom, 12 Orbs of Transmutation and 1 Orb of
    // Alteration in the open bag; the Transmutation tooltip; adding, dropping and Shift + click
    // through the real click path; frame times with 10 stacks in the bag.
    static class CurrencyStacks extends CurrencyScript {
        private static final String NAME = "currency_stacks";
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private boolean measuring;

        @Override
        protected void setUp() {
            put(new Item(ItemBase.SCROLL_OF_WISDOM, 3), 0, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 12), 1, 0);
            put(new Item(ItemBase.ORB_OF_ALTERATION), 2, 0);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: shot %s, inventory open = %b; cell (0,0) %s x%s, cell (1,0) %s x%s, cell (2,0) %s x%s; "
                                + "each 1x1 = %b; count drawn white, %d px, top left of the cell; cell is %d px",
                        NAME, NAME, panel.isOpen(), stackAt(0, 0).getName(), count(stackAt(0, 0)),
                        stackAt(1, 0).getName(), count(stackAt(1, 0)), stackAt(2, 0).getName(), count(stackAt(2, 0)),
                        stackAt(0, 0).getWidth() == 1 && stackAt(1, 0).getWidth() == 1 && stackAt(2, 0).getHeight() == 1,
                        22, panel.cellCentre(1, 0).x - panel.cellCentre(0, 0).x));
            });
            then(1, () -> {
                java.awt.Point over = panel.cellCentre(1, 0);
                game.getMouse().placeAt(over.x, over.y);
            });
            then(6, () -> {
                FrameCapture.request(NAME + "_tooltip");
                Currency row = ItemBase.ORB_OF_TRANSMUTATION.getCurrency();
                FrameCapture.note(NAME + "_tooltip: hovered " + panel.itemAt(game.getMouse().getX(), game.getMouse().getY())
                        .getName() + ": \"Stack Size: " + count(stackAt(1, 0)) + " / " + stackAt(1, 0).getMaxStackSize()
                        + "\", \"" + row.description() + "\", \"" + row.directions() + "\" (CurrencyItems row 9)");
            });
            then(1, () -> game.getMouse().placeAt(300, 300));
            // Adding 5 Scrolls to a bag holding a stack of 38.
            then(2, () -> {
                stackAt(0, 0).setStackSize(38);
                Item five = new Item(ItemBase.SCROLL_OF_WISDOM, 5);
                boolean added = bag.add(five);
                java.util.List<Integer> sizes = bag.stackSizes(ItemBase.SCROLL_OF_WISDOM);
                FrameCapture.note(NAME + ": 5 Scrolls of Wisdom added to a stack of 38: added = " + added
                        + ", stack sizes after add = " + sizes + " (expected [40, 3] = " + sizes.equals(java.util.List.of(40, 3)) + ")");
                // A stack of 30 Transmutation next to the stack (now 20), to be dropped on it.
                stackAt(1, 0).setStackSize(20);
                put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 30), 4, 0);
            });
            leftClick(cell(4, 0));
            then(1, () -> FrameCapture.note(NAME + ": clicked the stack of 30: on the cursor " + count(panel.getHeld())));
            leftClick(cell(1, 0));
            then(1, () -> FrameCapture.note(NAME + ": dropped the 30 on the stack of 20 Transmutation: bag stack "
                    + count(stackAt(1, 0)) + ", left on the cursor " + count(panel.getHeld()) + " (expected 40 and 10 = "
                    + ("40".equals(count(stackAt(1, 0))) && "10".equals(count(panel.getHeld()))) + ")"));
            // The 10 left on the cursor dropped on the now full stack: nothing changes, no swap.
            leftClick(cell(1, 0));
            then(1, () -> FrameCapture.note(NAME + ": the 10 dropped on the full stack of 40: bag stack " + count(stackAt(1, 0))
                    + ", cursor " + count(panel.getHeld()) + " (unchanged, no swap = "
                    + ("40".equals(count(stackAt(1, 0))) && "10".equals(count(panel.getHeld()))) + ")"));
            leftClick(cell(5, 0));
            // Shift + click on a stack of 4.
            then(2, () -> {
                stackAt(2, 0).setStackSize(4);
                game.getGamePad().press(KeyEvent.VK_SHIFT);
            });
            leftClick(cell(2, 0));
            then(1, () -> FrameCapture.note(NAME + ": Shift + click on a stack of 4 Alteration: bag " + count(stackAt(2, 0))
                    + ", cursor " + count(panel.getHeld()) + " (expected 3 and 1 = "
                    + ("3".equals(count(stackAt(2, 0))) && "1".equals(count(panel.getHeld()))) + ")"));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            then(2, () -> game.getGamePad().press(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            then(1, () -> FrameCapture.note(NAME + ": Shift + click on a stack of 1 at (6,0): cell now " + count(stackAt(6, 0))
                    + ", cursor " + (panel.getHeld() == null ? "empty" : panel.getHeld().getName() + " x" + count(panel.getHeld()))
                    + " (picked up whole, no split = " + (stackAt(6, 0) == null && panel.getHeld() != null
                    && panel.getHeld().getStackSize() == 1) + ")"));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_SHIFT));
            leftClick(cell(6, 0));
            // AC9: 10 stacks in the bag, a stack hovered (its tooltip open), SAMPLE frame times.
            then(2, () -> {
                bag.add(new Item(ItemBase.PORTAL_SCROLL, 7));
                bag.add(new Item(ItemBase.ORB_OF_AUGMENTATION, 5));
                bag.add(new Item(ItemBase.ORB_OF_ALCHEMY, 2));
                bag.add(new Item(ItemBase.ORB_OF_SCOURING, 9));
                bag.add(new Item(ItemBase.SCROLL_FRAGMENT, 3));
                java.awt.Point over = panel.cellCentre(1, 0);
                game.getMouse().placeAt(over.x, over.y);
                FrameCapture.note(NAME + ": stacks in the bag for the frame times: " + bag.getItems().size());
                measuring = true;
            });
            then(SAMPLE, () -> {
            });
            then(2, () -> {
                measuring = false;
                FrameCapture.request(NAME + "_ten");
                FrameCapture.note(frameTimeSummary(NAME + ": inventory open, " + bag.getItems().size() + " stacks", frameMillis));
                FrameCapture.note(frameLimits(NAME + ": AC9", frameMillis));
            });
        }

        @Override
        protected void everyUpdate() {
            if (measuring) {
                frameMillis.add(game.getLastFrameMillis());
            }
        }
    }

    // AC4-AC7: a Rusted Sword with sockets and stacks of 3 of each orb; each orb used through
    // the real click path (right click the stack, left click the item).
    static class CurrencyUse extends CurrencyScript {
        private static final String NAME = "currency_use";
        // Stack cells: Transmutation, Augmentation, Alteration, Alchemy, Scouring.
        private static final int TRANS = 2;
        private static final int AUG = 3;
        private static final int ALT = 4;
        private static final int ALCH = 5;
        private static final int SCOUR = 6;
        private final ItemGenerator setup = new ItemGenerator(new java.util.Random(11));
        private Item sword;
        private Item hat;
        private Item shield;
        private String swordSockets;
        private String before;
        private int stackBefore;
        private int lifeBefore;
        private final java.util.Set<String> alterationSets = new java.util.HashSet<>();
        private boolean alterationCountsOk = true;

        @Override
        protected void setUp() {
            sword = new Item(ItemBase.RUSTED_SWORD);
            sword.setSockets(java.util.List.of(SocketColour.RED, SocketColour.GREEN, SocketColour.RED), new boolean[]{true, false, false});
            swordSockets = sockets(sword);
            put(sword, 0, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 3), TRANS, 0);
            put(new Item(ItemBase.ORB_OF_AUGMENTATION, 3), AUG, 0);
            put(new Item(ItemBase.ORB_OF_ALTERATION, 3), ALT, 0);
            put(new Item(ItemBase.ORB_OF_ALCHEMY, 3), ALCH, 0);
            put(new Item(ItemBase.ORB_OF_SCOURING, 3), SCOUR, 0);
            // Test items: a magic Iron Hat with one modifier (bag), a magic shield with one
            // suffix (worn; Augmentation adds a prefix from the game's table, which may or may not
            // be +life: the life it gives, 0 or more, must show in the maximum life).
            do {
                hat = setup.make(ItemBase.IRON_HAT, Rarity.MAGIC);
            } while (hat.getAffixes().size() != 1);
            put(hat, 8, 0);
            do {
                shield = setup.make(ItemBase.SPLINTERED_TOWER_SHIELD, Rarity.MAGIC);
            } while (shield.getAffixes().size() != 1 || shield.getAffixes().get(0).prefix());
            player.getEquipment().equip(EquipmentSlot.OFF_HAND, shield);

            // AC4: Transmutation on the normal sword.
            use(TRANS, () -> panel.cellCentre(0, 1), sword, "Transmutation on the normal sword");
            then(1, () -> FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC4: sword now %s; modifiers 1-2 = %b, prefixes %d <= 1 and suffixes %d <= 1 = %b; stack %d -> %s "
                            + "(3 -> 2 = %b); sockets %s -> %s unchanged = %b",
                    NAME, describe(sword), sword.getAffixes().size() >= 1 && sword.getAffixes().size() <= 2,
                    count(sword, true), count(sword, false), count(sword, true) <= 1 && count(sword, false) <= 1,
                    stackBefore, count(stackAt(TRANS, 0)), "2".equals(count(stackAt(TRANS, 0))), swordSockets,
                    sockets(sword), swordSockets.equals(sockets(sword)))));
            // The same orb on the now magic sword: nothing happens, the orb stays in use.
            use(TRANS, () -> panel.cellCentre(0, 1), sword, "Transmutation on the magic sword");
            then(1, () -> FrameCapture.note(NAME + ": AC4: Transmutation on a magic item: item " + describe(sword)
                    + ", unchanged = " + before.equals(describe(sword)) + ", stack " + count(stackAt(TRANS, 0))
                    + " (still 2 = " + "2".equals(count(stackAt(TRANS, 0))) + "), use mode still on = " + panel.isUsing()
                    + " -> invalid target = " + (before.equals(describe(sword)) && "2".equals(count(stackAt(TRANS, 0)))
                    ? "no change" : "CHANGED  <-- WRONG")));
            rightClick(() -> panel.cellCentre(0, 1));
            then(1, () -> FrameCapture.note(NAME + ": a second right click: use mode on = " + panel.isUsing()
                    + ", stack " + count(stackAt(TRANS, 0)) + " (nothing spent)"));
            rightClick(cell(TRANS, 0));
            then(1, () -> {
                FrameCapture.note(NAME + ": right click on Transmutation again: use mode on = " + panel.isUsing()
                        + "; Escape pressed");
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> FrameCapture.note(NAME + ": after Escape: use mode on = " + panel.isUsing() + ", stack "
                    + count(stackAt(TRANS, 0)) + ", game still running"));

            // AC5: Augmentation on the hat with one modifier, then again with two.
            use(AUG, () -> panel.cellCentre(8, 0), hat, "Augmentation on the hat with one modifier");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Augmentation: hat " + before + " -> " + describe(hat)
                    + "; 2 modifiers = " + (hat.getAffixes().size() == 2) + ", one prefix and one suffix = "
                    + (count(hat, true) == 1 && count(hat, false) == 1) + "; stack " + stackBefore + " -> "
                    + count(stackAt(AUG, 0))));
            use(AUG, () -> panel.cellCentre(8, 0), hat, "Augmentation on the hat with two modifiers");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Augmentation on a magic item with two modifiers: unchanged = "
                    + before.equals(describe(hat)) + ", stack " + stackBefore + " -> " + count(stackAt(AUG, 0))
                    + " (unchanged = " + String.valueOf(stackBefore).equals(count(stackAt(AUG, 0))) + ")"));
            // A second right click puts the orb away.
            rightClick(cell(8, 0));

            // AC6: Augmentation on the worn shield (one suffix): its new prefix is +life.
            then(1, () -> lifeBefore = player.getMaximumLife());
            use(AUG, () -> panel.slotCentre(EquipmentSlot.OFF_HAND), shield, "Augmentation on the worn shield");
            then(1, () -> {
                int value = ItemLife.lifeOf(shield);
                FrameCapture.note(NAME + ": AC6: worn shield " + before + " -> " + describe(shield));
                FrameCapture.note(NAME + ": AC6: max life before = " + lifeBefore + ", after = " + player.getMaximumLife()
                        + " (" + lifeBefore + " + " + value + " from the new modifiers), equal = "
                        + (player.getMaximumLife() == lifeBefore + value) + "; two modifiers now = "
                        + (shield.getAffixes().size() == 2));
            });

            // AC7: Alteration in use over the magic sword (shot), then applied (shot).
            rightClick(cell(ALT, 0));
            then(1, () -> {
                java.awt.Point over = panel.cellCentre(0, 1);
                game.getMouse().placeAt(over.x, over.y);
                before = describe(sword);
                stackBefore = stackAt(ALT, 0).getStackSize();
            });
            then(4, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": shot " + NAME + ": use mode on = " + panel.isUsing() + " with "
                        + panel.getUsing().getName() + " (drawn at the cursor), cursor over " + describe(sword)
                        + "; Alteration stack " + stackBefore);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
            then(4, () -> {
                FrameCapture.request(NAME + "_after");
                FrameCapture.note(NAME + ": shot " + NAME + "_after: sword " + before + " -> " + describe(sword)
                        + "; Alteration stack " + stackBefore + " -> " + count(stackAt(ALT, 0)) + "; use mode on = "
                        + panel.isUsing());
            });
            // AC5: 20 Alterations on the sword (the stack is topped up for the test).
            then(1, () -> stackAt(ALT, 0).setStackSize(20));
            for (int i = 0; i < 20; i++) {
                rightClick(cell(ALT, 0));
                leftClick(() -> panel.cellCentre(0, 1));
                then(1, () -> {
                    alterationSets.add(describe(sword));
                    int mods = sword.getAffixes().size();
                    alterationCountsOk &= mods >= 1 && mods <= 2 && count(sword, true) <= 1 && count(sword, false) <= 1;
                });
            }
            then(1, () -> FrameCapture.note(NAME + ": AC5: 20 Alterations: " + alterationSets.size()
                    + " different modifier sets (at least 3 = " + (alterationSets.size() >= 3) + "), always 1-2 modifiers = "
                    + alterationCountsOk + ", stack 20 -> " + (stackAt(ALT, 0) == null ? "0 (used up: the cell is empty)"
                    : count(stackAt(ALT, 0))) + ", sockets " + sockets(sword)));

            // AC5: Scouring, Alchemy, Scouring on the sword.
            use(SCOUR, () -> panel.cellCentre(0, 1), sword, "Scouring on the magic sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Scouring: " + before + " -> " + describe(sword)
                    + "; 0 modifiers = " + sword.getAffixes().isEmpty() + ", base name again = "
                    + sword.getName().equals("Rusted Sword") + ", normal = " + (sword.getRarity() == Rarity.NORMAL)));
            use(ALCH, () -> panel.cellCentre(0, 1), sword, "Alchemy on the normal sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Alchemy: " + describe(sword) + "; rare = "
                    + (sword.getRarity() == Rarity.RARE) + ", 4-6 modifiers = " + (sword.getAffixes().size() >= 4
                    && sword.getAffixes().size() <= 6) + ", prefixes <= 3 and suffixes <= 3 = "
                    + (count(sword, true) <= 3 && count(sword, false) <= 3) + "; stack " + stackBefore + " -> "
                    + count(stackAt(ALCH, 0))));
            use(SCOUR, () -> panel.cellCentre(0, 1), sword, "Scouring on the rare sword");
            then(1, () -> FrameCapture.note(NAME + ": AC5: Scouring on the rare: " + describe(sword) + "; 0 modifiers = "
                    + sword.getAffixes().isEmpty() + ", base name again = " + sword.getName().equals("Rusted Sword")
                    + "; stack " + stackBefore + " -> " + count(stackAt(SCOUR, 0)) + "; sockets " + swordSockets + " -> "
                    + sockets(sword) + " unchanged = " + swordSockets.equals(sockets(sword))));
            // The Scroll of Wisdom has its use now (identify_use); the Portal Scroll still has none.
            then(1, () -> FrameCapture.note(NAME + ": right click on a Portal Scroll: see the console "
                    + "(\"Portal Scroll: no use yet\")"));
            then(1, () -> put(new Item(ItemBase.PORTAL_SCROLL, 2), 7, 3));
            rightClick(cell(7, 3));
            then(1, () -> FrameCapture.note(NAME + ": after the right click on the Portal Scroll: use mode on = "
                    + panel.isUsing() + ", stack " + count(stackAt(7, 3)) + " (nothing happens)"));

            // AC9 regression: the older inventory and socketing actions still work after the change
            // (a gem into the sword's red socket and out again, then a double click equips the sword).
            then(1, () -> put(ItemGenerator.gem(GemType.GROUND_SLAM), 10, 3));
            leftClick(cell(10, 3));
            leftClick(() -> panel.cellCentre(0, 0));
            then(1, () -> FrameCapture.note(NAME + ": regression: Ground Slam clicked onto the sword's first (red) socket: "
                    + "socketed = " + (sword.getSockets().get(0).getGem() != null) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName())));
            rightClick(() -> panel.cellCentre(0, 0));
            then(1, () -> FrameCapture.note(NAME + ": regression: right click on the socketed gem: socket empty = "
                    + (sword.getSockets().get(0).getGem() == null) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName())));
            leftClick(cell(10, 3));
            then(1, () -> game.getMouse().placeAt(panel.cellCentre(0, 1).x, panel.cellCentre(0, 1).y));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> FrameCapture.note(NAME + ": regression: double click on the sword: worn in "
                    + player.getEquipment().slotOf(sword) + ", main hand now "
                    + (player.getEquipment().get(EquipmentSlot.MAIN_HAND) == null ? "empty"
                    : player.getEquipment().get(EquipmentSlot.MAIN_HAND).getName()) + ", cursor "
                    + (panel.getHeld() == null ? "empty" : panel.getHeld().getName()) + ", bag items " + bag.getItems().size()));
        }

        // Right click on the orb stack in that bag column (row 0), then a left click on the target.
        private void use(int column, java.util.function.Supplier<java.awt.Point> target, Item item, String what) {
            then(1, () -> {
                before = describe(item);
                stackBefore = stackAt(column, 0).getStackSize();
            });
            rightClick(cell(column, 0));
            then(1, () -> FrameCapture.note(NAME + ": " + what + ": right click on " + stackAt(column, 0).getName()
                    + " -> use mode on = " + panel.isUsing()));
            leftClick(target);
        }
    }

    // AC8: 4 Scroll Fragments and 19 Transmutation Shards (and a stack of 5 Transmutation);
    // one of each added.
    static class CurrencyShards extends CurrencyScript {
        private static final String NAME = "currency_shards";

        @Override
        protected void setUp() {
            put(new Item(ItemBase.SCROLL_FRAGMENT, 4), 0, 0);
            put(new Item(ItemBase.TRANSMUTATION_SHARD, 19), 1, 0);
            put(new Item(ItemBase.ORB_OF_TRANSMUTATION, 5), 3, 0);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": before: fragments = " + bag.count(ItemBase.SCROLL_FRAGMENT) + ", scrolls = "
                        + bag.count(ItemBase.SCROLL_OF_WISDOM) + ", shards = " + bag.count(ItemBase.TRANSMUTATION_SHARD)
                        + ", Transmutation stacks " + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION)
                        + " (4 fragments stay 4 = " + (bag.count(ItemBase.SCROLL_FRAGMENT) == 4)
                        + ", 19 shards stay 19 = " + (bag.count(ItemBase.TRANSMUTATION_SHARD) == 19) + ")");
            });
            then(2, () -> {
                int scrolls = bag.count(ItemBase.SCROLL_OF_WISDOM);
                bag.add(new Item(ItemBase.SCROLL_FRAGMENT));
                Inventory.Placed cell = bag.at(0, 0);
                FrameCapture.note(NAME + ": a fifth Scroll Fragment added: fragments = " + bag.count(ItemBase.SCROLL_FRAGMENT)
                        + ", scrolls +" + (bag.count(ItemBase.SCROLL_OF_WISDOM) - scrolls) + " (" + scrolls + " -> "
                        + bag.count(ItemBase.SCROLL_OF_WISDOM) + "); cell (0,0) now holds "
                        + (cell == null ? "nothing" : cell.item().getName() + " x" + cell.item().getStackSize()));
            });
            then(2, () -> {
                java.util.List<Integer> before = bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION);
                bag.add(new Item(ItemBase.TRANSMUTATION_SHARD));
                Inventory.Placed cell = bag.at(1, 0);
                FrameCapture.note(NAME + ": the 20th Transmutation Shard added: shards = "
                        + bag.count(ItemBase.TRANSMUTATION_SHARD) + ", Transmutation stacks " + before + " -> "
                        + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION) + " (merged into the existing stack, count +1 = "
                        + bag.stackSizes(ItemBase.ORB_OF_TRANSMUTATION).equals(java.util.List.of(before.get(0) + 1))
                        + "); cell (1,0) now holds " + (cell == null ? "nothing" : cell.item().getName()));
            });
            then(6, () -> FrameCapture.request(NAME + "_after"));
        }
    }
}
