package scenarios;

import Exile.items.BaseData;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.pressKey;

// Spec 050: the level and attributes an item or gem needs. The Strand with the testing kit;
// the scenarios make their own club, belt and gems, and set the level and the attributes
// through the test hooks (Player.setLevel, Player.setAttributesForTesting).
public abstract class RequirementsScript extends GemScript {
    // The spec's sample bases: name, expected level, Str, Dex, Int.
    protected static final Object[][] SAMPLES = {
            {ItemBase.DRIFTWOOD_CLUB, 1, 14, 0, 0}, {ItemBase.RUSTED_SWORD, 1, 8, 8, 0},
            {ItemBase.PLATE_VEST, 1, 12, 0, 0}, {ItemBase.CHAIN_BELT, 2, 0, 0, 0}};

    // A Driftwood Club with two linked red sockets holding these gems.
    protected static Item clubWith(Item... gems) {
        Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
        club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
        for (int i = 0; i < gems.length; i++) {
            club.getSockets().get(i).setGem(gems[i]);
        }
        return club;
    }

    // A gem at a gem level (test hook), with that level's experience total.
    protected static Item gemAt(GemType type, int level) {
        Item gem = ItemGenerator.gem(type);
        gem.setGemLevelAndExperience(level, GemLevels.experienceFor(type, level));
        return gem;
    }

    // The base of item_bases.txt with the highest ReqStr (the first one when several share it).
    protected static BaseData highestStrength() {
        BaseData best = null;
        for (BaseData data : BaseData.all()) {
            if (best == null || data.reqStr() > best.reqStr()) {
                best = data;
            }
        }
        return best;
    }

    protected Skill skillOf(Item gem) {
        for (Skill skill : player.getSkills()) {
            if (skill.getGem() == gem) {
                return skill;
            }
        }
        return null;
    }

    protected int slotOf(Item gem) {
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            Skill skill = player.getSkillBar().skillIn(slot, player.getSkills());
            if (skill != null && skill.getGem() == gem) {
                return slot;
            }
        }
        return -1;
    }

    // Takes the kit's club off and puts this one in the main hand (a normal, checked equip).
    protected void wield(Item club) {
        player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
        player.refreshSkills();
    }

    protected String character() {
        Stats stats = player.getStats();
        return "level " + player.getLevel() + ", Str " + stats.getInt(Stat.STRENGTH) + ", Dex "
                + stats.getInt(Stat.DEXTERITY) + ", Int " + stats.getInt(Stat.INTELLIGENCE);
    }

    // The tooltip lines under the header with their red flag.
    protected String redLines(Item item) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        for (ItemTooltip.ShownLine line : ItemTooltip.shownLinesOf(item, player)) {
            parts.add("\"" + line.text() + "\" red = " + line.red());
        }
        return String.join(" | ", parts);
    }

    // Press, release, press again at once: the inventory's double click.
    protected void doubleClick(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            game.getMouse().placeAt(point.x, point.y);
            game.getMouse().setLeftPressed(true);
        });
        then(2, () -> game.getMouse().setLeftPressed(false));
        then(1, () -> game.getMouse().setLeftPressed(true));
        then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
    }

    // Presses the gem's skill key for two updates with full mana; the result goes into
    // result[0] (mana spent) and result[1] (presses refused as "gem disabled").
    protected void useSkill(java.util.function.Supplier<Item> gem, double[] result) {
        then(1, () -> {
            player.respawn(player.getFeetX(), player.getFeetY());
            placeMouse(MOUSE_AWAY);
            result[0] = player.getMana();
            result[1] = zone.getCombat().getLog().getRefusedDisabled();
            int slot = slotOf(gem.get());
            pressKey(game, player.getSkillBar().getKey(Math.max(0, slot)), true);
        });
        then(2, () -> {
            result[0] -= player.getMana();
            result[1] = zone.getCombat().getLog().getRefusedDisabled() - result[1];
            pressKey(game, player.getSkillBar().getKey(Math.max(0, slotOf(gem.get()))), false);
        });
        // The swing plays out before the next press.
        then(75, () -> {
        });
    }
}
