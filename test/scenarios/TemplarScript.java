package scenarios;

import Exile.combat.ActiveSkill;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// G12 (spec 103): the Templar, Holy Strike, its Holy Armaments and Hallow Support.
public abstract class TemplarScript extends ShadowScript {
    protected static final String TEMPLAR_NAME = "Aurelia";
    protected static final java.util.Set<SkillTag> HOLY_TAGS = GemType.HOLY_STRIKE.getTags();
    protected Item sceptre;
    protected Item holyGem;
    protected Item hallowGem;

    protected int holyKey() {
        return player().getSkillBar().getKey(slotOf(GemType.HOLY_STRIKE));
    }

    // The sceptre in the weapon slot, Holy Strike in its first socket and, with `support`, Hallow Support in the
    // linked second one (else that socket empty).
    protected void armSceptre(boolean support) {
        Player player = player();
        player.getInventory().remove(sceptre);
        sceptre.getSockets().get(0).setGem(holyGem);
        sceptre.getSockets().get(1).setGem(support ? hallowGem : null);
        if (player.getEquipment().get(EquipmentSlot.MAIN_HAND) != sceptre) {
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sceptre);
        }
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    // The beach's sceptre taken off the ground (test set-up) and the two gems made at level 1.
    protected void takeSceptre() {
        GroundItem ground = zone().getInstance().getGroundItems().get(0);
        zone().getInstance().removeGroundItemNow(ground);
        sceptre = ground.item();
        holyGem = ItemGenerator.gem(GemType.HOLY_STRIKE);
        hallowGem = ItemGenerator.gem(GemType.HALLOW);
    }

    // Holy Strike's numbers without the support and with no armament (a copy: the 1 000 simulated uses and the
    // flame tests that must not summon).
    protected SkillStats plainHoly(boolean armaments) {
        SkillStats stats = new ActiveSkill(holyGem).computeStats(player());
        if (!armaments) {
            stats.armamentLimit = 0;
        }
        return stats;
    }

    // The skill with Hallow linked (the socketed one), with or without its armaments.
    protected SkillStats hallowedHoly(boolean armaments) {
        SkillStats stats = skillOf(GemType.HOLY_STRIKE).computeStats(player());
        if (!armaments) {
            stats.armamentLimit = 0;
        }
        return stats;
    }
}
