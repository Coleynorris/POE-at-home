package scenarios;

import Exile.world.CollisionRules;
import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// G09b (spec 100): Burning Arrow in use. A new Ranger made through the creation screen, on the Strand with the
// beach's Crude Bow, Burning Arrow and Momentum Support (ItemGenerator.gem, level 1), shooting with the skill key at
// Drowned that only stand.
public abstract class BurningArrowScript extends RangerScript {
    protected static final int SECOND = 60;
    protected Item bow;
    protected Item arrowGem;
    protected Item momentumGem;

    protected static String f(String format, Object... values) {
        return String.format(java.util.Locale.ROOT, format, values);
    }

    protected int arrowKey() {
        return player().getSkillBar().getKey(slotOf(GemType.BURNING_ARROW));
    }

    // The bow in the weapon slot with Burning Arrow and Momentum Support in its two linked sockets.
    protected void armBow() {
        Player player = player();
        player.getInventory().remove(bow);
        bow.getSockets().get(0).setGem(arrowGem);
        bow.getSockets().get(1).setGem(momentumGem);
        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, bow);
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    // The cursor on a monster's feet: the skill's aim (ZoneScene.aim reads the cursor's world point).
    protected void aimAt(Monster target) {
        ZoneScene zone = zone();
        game.getMouse().placeAt(zone.getCamera().toScreenX(target.getFeetX()),
                zone.getCamera().toScreenY(target.getFeetY()));
    }

    // A standing Drowned (level 1, or `level`) `reach` px from the player, on open ground with nothing that stops
    // a projectile between them: the first such spot turning from her right (every 10 degrees).
    protected Monster standing(double reach, long seed, int level) {
        return standing(reach, seed, level, 0);
    }

    // The same, turning from `fromDegrees` (0: her right, 90: below her).
    protected Monster standing(double reach, long seed, int level, double fromDegrees) {
        Player player = player();
        ZoneScene zone = zone();
        ZoneMap map = zone.getInstance().getMap();
        double[] spot = null;
        for (int step = 0; step < 36 && spot == null; step++) {
            double angle = Math.toRadians(fromDegrees + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 10);
            double x = player.getFeetX() + Math.cos(angle) * reach;
            double y = player.getFeetY() + Math.sin(angle) * reach;
            boolean clear = zone.isOpenGround(x, y);
            for (double along = 0; along <= reach && clear; along += 8) {
                clear = !CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map,
                        player.getFeetX() + Math.cos(angle) * along, player.getFeetY() + Math.sin(angle) * along);
            }
            if (clear) {
                spot = new double[]{x, y};
            }
        }
        if (spot == null) {
            spot = openSpot(player.getFeetX() + reach, player.getFeetY());
        }
        Monster drowned = new StandingDrowned(spot[0], spot[1], seed, level);
        drowned.placeAt(spot[0], spot[1]);
        zone.prepare(drowned);
        zone.getInstance().addMonsterNow(drowned);
        return drowned;
    }

    protected static double distance(Creature a, Creature b) {
        return Math.hypot(a.getFeetX() - b.getFeetX(), a.getFeetY() - b.getFeetY());
    }
}
