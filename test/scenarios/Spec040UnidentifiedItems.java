package scenarios;

import Exile.items.EquipmentSlot;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.items.Rarity;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 040-unidentified-items:
// Dropped magic and rare items are unidentified until a Scroll of Wisdom reveals them.
public final class Spec040UnidentifiedItems {
    private Spec040UnidentifiedItems() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("identify_before", IdentifyBefore::new);
        registry.register("identify_use", IdentifyUse::new);
    }

    // Spec 040: the bag of both identify scenarios: an unidentified rare Plate Vest at (0,0),
    // 3 Scrolls of Wisdom at (SCROLLS,0) and an unidentified magic Iron Hat with +life worn.
    // The items come from ItemGenerator.random(), the drop path, so they are unidentified by it.
    abstract static class IdentifyScript extends CurrencyScript {
        protected static final int SCROLLS = 3;
        protected Item rare;
        protected Item hat;
        protected int lifeWithoutHat;

        @Override
        protected void setUp() {
            ItemGenerator drops = new ItemGenerator(new java.util.Random(40));
            rare = randomUntil(drops, item -> item.getBase() == ItemBase.PLATE_VEST && item.getRarity() == Rarity.RARE);
            hat = randomUntil(drops, item -> item.getBase() == ItemBase.IRON_HAT && item.getRarity() == Rarity.MAGIC
                    && lifeOf(item) > 0);
            put(rare, 0, 0);
            put(new Item(ItemBase.SCROLL_OF_WISDOM, 3), SCROLLS, 0);
            Item old = player.getEquipment().unequip(EquipmentSlot.HELMET);
            if (old != null) {
                FrameCapture.note("took off " + old.getName() + " to wear the test hat");
            }
            lifeWithoutHat = player.getMaximumLife();
            player.getEquipment().equip(EquipmentSlot.HELMET, hat);
            steps();
        }

        protected abstract void steps();

        // The first item of the drop path that matches.
        protected static Item randomUntil(ItemGenerator drops, java.util.function.Predicate<Item> wanted) {
            for (int i = 0; i < 100000; i++) {
                Item item = drops.random();
                if (wanted.test(item)) {
                    return item;
                }
            }
            throw new IllegalStateException("no such drop in 100000 items");
        }

        // The +life of an item's modifiers.
        protected static int lifeOf(Item item) {
            return ItemLife.lifeOf(item);
        }

        // The modifier texts of an item (its real ones, shown or not).
        protected static java.util.List<String> modTexts(Item item) {
            java.util.List<String> texts = new java.util.ArrayList<>();
            for (Item.Affix affix : item.getAffixes()) {
                texts.add(affix.text());
            }
            return texts;
        }

        // The modifier lines the tooltip shows (its blue lines that are the item's modifiers; a
        // base's own line such as the Plate Vest's "3% reduced Movement Speed" is not one).
        protected java.util.List<String> shownMods(Item item) {
            java.util.List<String> shown = new java.util.ArrayList<>(ItemTooltip.modLinesOf(item, player));
            shown.retainAll(modTexts(item));
            return shown;
        }

        // AC2: what the tooltip shows against what the item really is.
        protected String shownAndReal(Item item) {
            return String.format(java.util.Locale.ROOT,
                    "%s %s: shown name \"%s\" (equal to the base name \"%s\" = %b), real name \"%s\", modifiers shown %d, "
                            + "real modifiers %d %s, identified = %b; tooltip lines %s",
                    item.getRarity(), item.getBase().getDisplayName(), item.getShownName(),
                    item.getBase().getDisplayName(), item.getShownName().equals(item.getBase().getDisplayName()),
                    item.getName(), shownMods(item).size(), item.getAffixes().size(),
                    modTexts(item), item.isIdentified(), ItemTooltip.textOf(item, player));
        }

        protected void hover(int column, int row) {
            then(1, () -> {
                java.awt.Point over = panel.cellCentre(column, row);
                game.getMouse().placeAt(over.x, over.y);
            });
        }
    }

    // AC1-AC4, AC8, AC9: the unidentified rare hovered in the open bag, an unidentified rare's
    // ground label, the drop path's identified state over 200 items, the worn hat's life
    // before and after identifying, then frame times with 10 items in the bag.
    static class IdentifyBefore extends IdentifyScript {
        private static final String NAME = "identify_before";
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private boolean measuring;
        private GroundItem label;

        @Override
        protected void steps() {
            hover(0, 1);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": shot " + NAME + ": hovered " + panel.itemAt(game.getMouse().getX(),
                        game.getMouse().getY()).getShownName() + "; header lines " + (ItemTooltip.textOf(rare, player)
                        .get(1).equals(rare.getBase().getDisplayName()) ? "2  <-- WRONG" : "1 (the base name)") + ", last line \""
                        + ItemTooltip.textOf(rare, player).get(ItemTooltip.textOf(rare, player).size() - 1) + "\"");
                FrameCapture.note(NAME + ": AC2: " + shownAndReal(hat));
                FrameCapture.note(NAME + ": AC2: " + shownAndReal(rare));
                FrameCapture.note(NAME + ": AC2: magic real modifiers 1-2 = " + (hat.getAffixes().size() >= 1
                        && hat.getAffixes().size() <= 2) + ", rare real modifiers 4-6 = " + (rare.getAffixes().size() >= 4
                        && rare.getAffixes().size() <= 6) + ", modifiers shown 0 and 0 = "
                        + (shownMods(hat).isEmpty() && shownMods(rare).isEmpty()));
            });
            then(1, () -> {
                game.getMouse().placeAt(300, 300);
                drops();
            });
            // AC8: an unidentified rare on the ground next to the player (inventory closed).
            then(1, () -> {
                panel.toggle();
                Item dropped = randomUntil(new ItemGenerator(new java.util.Random(41)),
                        item -> item.getRarity() == Rarity.RARE && item.getBase() == ItemBase.IRON_HAT);
                label = new GroundItem(dropped, player.getFeetX() - 120, player.getFeetY() + 40);
                zone.getInstance().addGroundItemNow(label);
            });
            then(6, () -> {
                FrameCapture.request("identify_label");
                Item dropped = label.item();
                FrameCapture.note(NAME + ": shot identify_label: ground label \"" + dropped.getShownName()
                        + "\" in " + colour(dropped.getRarity().getColour()) + " (rare yellow), real name \""
                        + dropped.getName() + "\" not shown = " + !dropped.getShownName().equals(dropped.getName())
                        + ", identified = " + dropped.isIdentified());
            });
            // The shot is drawn after this update: the label goes and the bag opens again only after.
            then(2, () -> {
                zone.getInstance().removeGroundItemNow(label);
                panel.toggle();
            });
            // AC4: the worn hat gives nothing from its +life until identified.
            then(2, () -> {
                int withHat = player.getMaximumLife();
                int value = lifeOf(hat);
                FrameCapture.note(NAME + ": AC4: worn " + hat.getShownName() + " (real \"" + hat.getName() + "\", "
                        + modTexts(hat) + ", identified = " + hat.isIdentified() + "): max life without the hat = "
                        + lifeWithoutHat + ", with it unidentified = " + withHat + " (unchanged = "
                        + (withHat == lifeWithoutHat) + ")");
                hat.identify();
                // The stats of a worn item are put in again when it changes (InventoryPanel does
                // the same after a scroll).
                player.getEquipment().refresh(hat);
                int after = player.getMaximumLife();
                FrameCapture.note(NAME + ": AC4: after Item.identify(): max life before = " + withHat + ", after = "
                        + after + " (" + withHat + " + " + value + "), equal = " + (after == withHat + value && value > 0)
                        + "; shown name now \"" + hat.getShownName() + "\"");
            });
            // AC9: 10 items in the bag, the rare hovered (its tooltip open), SAMPLE frame times.
            then(2, () -> {
                ItemGenerator more = new ItemGenerator(new java.util.Random(42));
                while (bag.getItems().size() < 10) {
                    if (!bag.add(more.random())) {
                        break;
                    }
                }
                java.awt.Point over = panel.cellCentre(0, 1);
                game.getMouse().placeAt(over.x, over.y);
                FrameCapture.note(NAME + ": items in the bag for the frame times: " + bag.getItems().size());
                measuring = true;
            });
            then(SAMPLE, () -> {
            });
            then(2, () -> {
                measuring = false;
                FrameCapture.request(NAME + "_ten");
                FrameCapture.note(frameTimeSummary(NAME + ": inventory open, " + bag.getItems().size() + " items", frameMillis));
                FrameCapture.note(frameLimits(NAME + ": AC9", frameMillis));
            });
        }

        // AC3: 200 drops, then make() and a Transmutation.
        private void drops() {
            ItemGenerator drops = new ItemGenerator(new java.util.Random(7));
            int hidden = 0;
            int magicOrRare = 0;
            int shown = 0;
            int others = 0;
            int gems = 0;
            int flasks = 0;
            for (int i = 0; i < 200; i++) {
                Item item = drops.random();
                if (item.getRarity() == Rarity.MAGIC || item.getRarity() == Rarity.RARE) {
                    magicOrRare++;
                    hidden += item.isIdentified() ? 0 : 1;
                } else {
                    others++;
                    shown += item.isIdentified() ? 1 : 0;
                    gems += item.getKind() == Item.Kind.GEM ? 1 : 0;
                    flasks += item.getKind() == Item.Kind.FLASK ? 1 : 0;
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC3: 200 items from ItemGenerator.random(): magic/rare unidentified = %d of %d (all = %b), "
                            + "others identified = %d of %d (all = %b; %d gems, %d flasks among them)",
                    NAME, hidden, magicOrRare, hidden == magicOrRare && magicOrRare > 0, shown, others, shown == others,
                    gems, flasks));
            Item made = drops.make(ItemBase.PLATE_VEST, Rarity.RARE);
            Item madeMagic = drops.make(ItemBase.IRON_HAT, Rarity.MAGIC);
            Item transmuted = new Item(ItemBase.IRON_HAT);
            boolean applied = drops.applyOrb(ItemBase.ORB_OF_TRANSMUTATION, transmuted);
            FrameCapture.note(NAME + ": AC3: make(Plate Vest, RARE) " + made.getName() + " identified = "
                    + made.isIdentified() + "; make(Iron Hat, MAGIC) " + madeMagic.getName() + " identified = "
                    + madeMagic.isIdentified() + "; Transmutation on a normal Iron Hat (applied = " + applied + ") -> "
                    + transmuted.getName() + " (" + transmuted.getRarity() + ") identified = " + transmuted.isIdentified());
        }

        private static String colour(java.awt.Color c) {
            return "rgb(" + c.getRed() + "," + c.getGreen() + "," + c.getBlue() + ")";
        }

        @Override
        protected void everyUpdate() {
            if (measuring) {
                frameMillis.add(game.getLastFrameMillis());
            }
        }
    }

    // AC5-AC7: the scroll used on the unidentified rare through the real click path, then on an
    // identified item, cancelled with Escape, and the last scroll used on the worn hat.
    static class IdentifyUse extends IdentifyScript {
        private static final String NAME = "identify_use";
        private String nameBefore;
        private java.util.List<String> modsBefore;
        private boolean identifiedBefore;
        private int countBefore;
        private int lifeBefore;

        @Override
        protected void steps() {
            then(1, () -> {
                nameBefore = rare.getName();
                modsBefore = modTexts(rare);
                identifiedBefore = rare.isIdentified();
                countBefore = stackAt(SCROLLS, 0).getStackSize();
                FrameCapture.note(NAME + ": before: rare shown \"" + rare.getShownName() + "\", real \"" + nameBefore
                        + "\", modifiers " + modsBefore + ", identified = " + identifiedBefore + "; scrolls " + countBefore);
            });
            rightClick(cell(SCROLLS, 0));
            hover(0, 1);
            then(6, () -> {
                FrameCapture.request(NAME);
                FrameCapture.note(NAME + ": shot " + NAME + ": use mode on = " + panel.isUsing() + " with "
                        + panel.getUsing().getName() + " (drawn at the cursor), cursor over the rare (\""
                        + rare.getShownName() + "\", identified = " + rare.isIdentified() + ")");
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
            then(6, () -> {
                FrameCapture.request(NAME + "_after");
                Item scrolls = stackAt(SCROLLS, 0);
                FrameCapture.note(NAME + ": shot " + NAME + "_after: tooltip " + ItemTooltip.textOf(rare, player));
                FrameCapture.note(NAME + ": AC6: scrolls " + countBefore + " -> " + count(scrolls) + " (3 -> 2 = "
                        + "2".equals(count(scrolls)) + "); identified " + identifiedBefore + " -> " + rare.isIdentified()
                        + "; name \"" + nameBefore + "\" -> \"" + rare.getShownName() + "\", modifiers " + modsBefore
                        + " -> " + shownMods(rare) + " (same list, equal = "
                        + (nameBefore.equals(rare.getShownName()) && modsBefore.equals(shownMods(rare)))
                        + "); use mode on = " + panel.isUsing());
            });
            // AC7: the scroll on the now identified rare: nothing changes, use mode stays on.
            rightClick(cell(SCROLLS, 0));
            leftClick(() -> panel.cellCentre(0, 1));
            then(1, () -> FrameCapture.note(NAME + ": AC7: scroll on the identified rare: still identified = "
                    + rare.isIdentified() + ", name \"" + rare.getShownName() + "\", scrolls " + count(stackAt(SCROLLS, 0))
                    + ", use mode still on = " + panel.isUsing() + " -> invalid target = "
                    + ("2".equals(count(stackAt(SCROLLS, 0))) && panel.isUsing() ? "no change" : "CHANGED  <-- WRONG")));
            then(1, () -> {
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> FrameCapture.note(NAME + ": AC7: Escape: use mode on = " + panel.isUsing() + ", scrolls "
                    + count(stackAt(SCROLLS, 0)) + " (unchanged = " + "2".equals(count(stackAt(SCROLLS, 0))) + ")"));
            rightClick(cell(SCROLLS, 0));
            rightClick(cell(SCROLLS, 0));
            then(1, () -> FrameCapture.note(NAME + ": AC7: right click, then a second right click: use mode on = "
                    + panel.isUsing() + ", scrolls " + count(stackAt(SCROLLS, 0)) + " (unchanged = "
                    + "2".equals(count(stackAt(SCROLLS, 0))) + ")"));
            // AC7: the last scroll, on the unidentified hat worn in the helmet slot.
            then(1, () -> {
                stackAt(SCROLLS, 0).setStackSize(1);
                lifeBefore = player.getMaximumLife();
                FrameCapture.note(NAME + ": stack set to 1 for the test; worn hat \"" + hat.getShownName()
                        + "\" identified = " + hat.isIdentified() + ", max life " + lifeBefore);
            });
            rightClick(cell(SCROLLS, 0));
            leftClick(() -> panel.slotCentre(EquipmentSlot.HELMET));
            then(1, () -> FrameCapture.note(NAME + ": AC7: last scroll on the worn hat: hat \"" + hat.getShownName()
                    + "\" identified = " + hat.isIdentified() + "; stack gone from the bag = " + (stackAt(SCROLLS, 0) == null
                    && bag.count(ItemBase.SCROLL_OF_WISDOM) == 0) + "; use mode on = " + panel.isUsing()
                    + "; max life " + lifeBefore + " -> " + player.getMaximumLife() + " (+" + lifeOf(hat) + " = "
                    + (player.getMaximumLife() == lifeBefore + lifeOf(hat)) + ")"));
            then(1, () -> game.getMouse().placeAt(panel.slotCentre(EquipmentSlot.HELMET).x,
                    panel.slotCentre(EquipmentSlot.HELMET).y));
            then(6, () -> FrameCapture.request(NAME + "_hat"));
        }
    }
}
