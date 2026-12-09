package scenarios;

import Exile.combat.ActiveSkill;
import Exile.items.EquipmentSlot;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 052: Ground Slam against its rows. The gem sits alone in a body armour, so it stays
// on the skill bar when the main hand changes (club, sword, bare hands).
public abstract class GroundSlamScript extends MoltenScript {
    protected Item slam;
    protected Item sword;

    @Override
    protected void setUp() {
        slam = ItemGenerator.gem(GemType.GROUND_SLAM);
        sword = new Item(ItemBase.RUSTED_SWORD);
        super.setUp();
    }

    protected void wearSlamVest() {
        Item vest = new Item(ItemBase.PLATE_VEST);
        vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{false, false});
        vest.getSockets().get(0).setGem(slam);
        player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
        player.refreshSkills();
    }

    // The main hand: the club, the sword, or nothing (bare hands).
    protected void wield(Item weapon) {
        if (weapon == null) {
            player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
        } else {
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
        }
        player.refreshSkills();
    }

    protected void setSlamLevel(int level) {
        slam.setGemLevelAndExperience(level, GemLevels.experienceFor(GemType.GROUND_SLAM, level));
    }

    protected SkillStats slamStats() {
        return new ActiveSkill(slam).computeStats(player);
    }

    // A Drowned's own maximum life in this zone (level 1: 24).
    protected double drownedLife() {
        Monster drowned = new StandingMonster(player.getFeetX(), player.getFeetY(), 1);
        zone.prepare(drowned);
        return drowned.getMaximumLife();
    }

    // The extra mana regeneration of hitsAndMana taken off, so a refused use shows the mana as it was.
    protected void normalMana() {
        player.getStats().removeSource(MoltenScript.TEST_SOURCE);
    }
}
