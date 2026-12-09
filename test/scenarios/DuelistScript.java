package scenarios;

import Exile.actors.CharacterClass;
import Exile.world.Container;
import Exile.combat.Damage;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import Exile.items.StartingKit;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec100BurningArrowInUse.G09bBurningArrow;
import static scenarios.ScenarioSupport.kitBag;
import static scenarios.ScenarioSupport.kitEquipment;

// G10 (spec 101): the Duelist. The Ranger's helpers (WitchScript, BurningArrowScript); her beach sword with
// Double Strike and Chance to Bleed Support.
public abstract class DuelistScript extends BurningArrowScript {
    protected static final String DUELIST_NAME = "Maximus";
    protected Item sword;
    protected Item strikeGem;
    protected Item bleedGem;

    protected int strikeKey() {
        return player().getSkillBar().getKey(slotOf(GemType.DOUBLE_STRIKE));
    }

    // The sword in the weapon slot, Double Strike in its first socket and, with `support`, Chance to Bleed
    // Support in the linked second one (else that socket empty).
    protected void armSword(boolean support) {
        Player player = player();
        player.getInventory().remove(sword);
        sword.getSockets().get(0).setGem(strikeGem);
        sword.getSockets().get(1).setGem(support ? bleedGem : null);
        if (player.getEquipment().get(EquipmentSlot.MAIN_HAND) != sword) {
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sword);
        }
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    // A new character's first values and its start skill's numbers (AC11), as the earlier specs logged them.
    protected void compare(CharacterClass characterClass, String old, String source) {
        Player other = new Player(characterClass, 0, 0);
        StartingKit.give(other);
        Item weapon = StartingKit.startWeapon(characterClass);
        Stats stats = other.getStats();
        String now = "class " + characterClass.getDisplayName() + ", base life " + characterClass.getBaseLife()
                + ", base mana " + characterClass.getBaseMana() + ", maximum life " + other.getMaximumLife()
                + ", maximum mana " + other.getMaximumMana() + ", attributes " + stats.getInt(Stat.STRENGTH) + "/"
                + stats.getInt(Stat.DEXTERITY) + "/" + stats.getInt(Stat.INTELLIGENCE) + ", ground weapon "
                + weapon.getName() + " (" + sockets(weapon) + "), drop gems "
                + DyingExileScene.startGem(characterClass).getDisplayName() + " and "
                + Container.startSupportGem(characterClass).getDisplayName() + ", sheets "
                + characterClass.getSheets()[0] + "...";
        note("AC11 a new " + characterClass.getDisplayName() + " now: " + now);
        note("AC11 as " + source + " logged: " + old + "; equal = " + now.equals(old) + "; equipment "
                + kitEquipment(other) + ", bag " + kitBag(other));
    }

    // AC11: one use of the Marauder's, Witch's and Ranger's start skills with their beach weapons (seed 7 for the
    // roll), against the numbers specs 028/099 and 100 logged.
    protected void otherSkills() {
        SkillStats heavy = G09bBurningArrow.startSkill(new Player(CharacterClass.MARAUDER, 0, 0), GemType.HEAVY_STRIKE);
        Damage heavyHit = heavy.rollHit(new java.util.Random(7));
        note(f("AC11 a new Marauder's Heavy Strike: mana %.2f, damage %.3f-%.3f physical, %.3f uses/s; one hit (seed "
                        + "7) %.3f; spec 100's log: mana 7, 14.265-19.021, 1.232 uses/s, seed 7 17.740: equal = %b",
                heavy.manaCost, heavy.minPhysical, heavy.maxPhysical, heavy.usesPerSecond, heavyHit.physical(),
                heavy.manaCost == 7 && Math.abs(heavy.minPhysical - 14.265) < 0.001
                        && Math.abs(heavy.maxPhysical - 19.021) < 0.001 && Math.abs(heavy.usesPerSecond - 1.232) < 0.001
                        && Math.abs(heavyHit.physical() - 17.740) < 0.001));
        SkillStats fireball = G09bBurningArrow.startSkill(new Player(CharacterClass.WITCH, 0, 0), GemType.FIREBALL);
        Damage fireHit = fireball.rollHit(new java.util.Random(7));
        note(f("AC11 a new Witch's Fireball: mana %.2f, damage %.3f-%.3f fire, one hit (seed 7) %.3f; spec 100's "
                        + "log: mana 5, 9 to 14, seed 7 12.746: equal = %b", fireball.manaCost, fireball.minFire,
                fireball.maxFire, fireHit.fire(), fireball.manaCost == 5 && Math.abs(fireball.minFire - 9) < 0.05
                        && Math.abs(fireball.maxFire - 14) < 0.05 && Math.abs(fireHit.fire() - 12.746) < 0.001));
        SkillStats arrow = G09bBurningArrow.startSkill(new Player(CharacterClass.RANGER, 0, 0), GemType.BURNING_ARROW);
        Damage arrowHit = arrow.rollHit(new java.util.Random(7));
        note(f("AC11 a new Ranger's Burning Arrow: mana %.2f, damage %.3f-%.3f before its conversion (all fire), "
                        + "one hit (seed 7) fire %.3f; spec 100's log: mana 8, 14.0000 to 36.4000: equal = %b",
                arrow.manaCost, arrow.minPhysical, arrow.maxPhysical, arrowHit.fire(), arrow.manaCost == 8
                        && Math.abs(arrow.minPhysical - 14) < 1e-9 && Math.abs(arrow.maxPhysical - 36.4) < 1e-9));
    }
}
