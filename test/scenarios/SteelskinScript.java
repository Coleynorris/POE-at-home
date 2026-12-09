package scenarios;

import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.setStat;

// Spec 053: skills with a cooldown, and Steelskin. A Steelskin gem (level 1) is made for each
// scenario; the testing kit's club keeps Heavy Strike in the first skill bar slot.
public abstract class SteelskinScript extends MoltenScript {
    protected Item steel;

    @Override
    protected void setUp() {
        steel = ItemGenerator.gem(GemType.STEELSKIN);
        super.setUp();
    }

    // The gem in the first of two unlinked red sockets of a Plate Vest worn by that player.
    protected static void wearSteelskin(Player who, Item gem) {
        Item vest = new Item(ItemBase.PLATE_VEST);
        vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{false, false});
        vest.getSockets().get(0).setGem(gem);
        who.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
        who.refreshSkills();
    }

    protected static Skill skillOfGem(Player who, Item gem) {
        for (Skill skill : who.getSkills()) {
            if (skill.getGem() == gem) {
                return skill;
            }
        }
        return null;
    }

    // A Marauder of level 4 made for the numbers (not the one playing), wearing a level 1
    // Steelskin, with no armour (a hit's damage is the damage after armour) and 200 more
    // life, so the guard test's 66 life lost leave him standing.
    protected static Player guardPlayer(Item gem) {
        Player who = new Player(CharacterClass.MARAUDER, 0, 0);
        // Its sprites, so its updates (and a flinch) can be played as the real player's.
        who.load();
        who.setLevel(4);
        wearSteelskin(who, gem);
        setStat(who, Stat.ARMOUR, 0);
        who.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 200, "steelskin test"));
        who.respawn(0, 0);
        return who;
    }

    protected static Player.SkillUse use(Player who, Item gem) {
        Skill skill = skillOfGem(who, gem);
        return who.useSkill(skill, skill.computeStats(who));
    }

    protected static String f1(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
