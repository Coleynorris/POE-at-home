package scenarios;

import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.Player;
import Exile.items.Rarity;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// G11 (spec 102): the Shadow. The Duelist's helpers (DuelistScript: compare, otherSkills); his beach dagger with
// Viper Strike and Chance to Poison Support.
public abstract class ShadowScript extends DuelistScript {
    protected static final String SHADOW_NAME = "Garrett";
    protected Item dagger;
    protected Item viperGem;
    protected Item poisonGem;

    protected int viperKey() {
        return player().getSkillBar().getKey(slotOf(GemType.VIPER_STRIKE));
    }

    // The dagger in the weapon slot, Viper Strike in its first socket and, with `support`, Chance to Poison
    // Support in the linked second one (else that socket empty).
    protected void armDagger(boolean support) {
        Player player = player();
        player.getInventory().remove(dagger);
        dagger.getSockets().get(0).setGem(viperGem);
        dagger.getSockets().get(1).setGem(support ? poisonGem : null);
        if (player.getEquipment().get(EquipmentSlot.MAIN_HAND) != dagger) {
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, dagger);
        }
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    // A rare Drowned of a level `reach` px away whose modifiers give it no energy shield and no extra life
    // (Fecund), so the life read is the damage's work: the first such modifier roll.
    protected Monster plainRare(double reach, long seed, int level, double fromDegrees) {
        int roll = 1;
        while (roll < 500) {
            Monster probe = new StandingDrowned(0, 0, seed, level);
            MonsterModifiers.give(probe, Rarity.RARE, new java.util.Random(roll));
            if (probe.getMaximumEnergyShield() == 0 && !probe.getModifierNames().contains("Fecund")) {
                break;
            }
            roll++;
        }
        Monster rare = standing(reach, seed, level, fromDegrees);
        MonsterModifiers.give(rare, Rarity.RARE, new java.util.Random(roll));
        rare.refillLife();
        note(f("a rare level %d Drowned (modifier roll seed %d: %s; no energy shield = %b), life %.1f, chaos "
                        + "resistance %.0f%%, %.0f px away", rare.getLevel(), roll, rare.getModifierNames(),
                rare.getMaximumEnergyShield() == 0, rare.getMaximumLife(), rare.getChaosResistance(),
                distance(rare, player())));
        return rare;
    }
}
