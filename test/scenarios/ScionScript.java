package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.ActorSprite;
import Exile.actors.CharacterClass;
import Exile.world.CollisionRules;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// G13 (spec 104): the Scion, Spectral Throw and Prismatic Burst Support.
public abstract class ScionScript extends TemplarScript {
    protected static final String SCION_NAME = "Elara";
    protected Item sword;
    protected Item throwGem;
    protected Item burstGem;

    protected int throwKey() {
        return player().getSkillBar().getKey(slotOf(GemType.SPECTRAL_THROW));
    }

    // The sword in the weapon slot, Spectral Throw in its first socket and, with `support`, Prismatic Burst
    // Support in the linked second one (else that socket empty).
    protected void armSword(boolean support) {
        Player player = player();
        player.getInventory().remove(sword);
        sword.getSockets().get(0).setGem(throwGem);
        sword.getSockets().get(1).setGem(support ? burstGem : null);
        if (player.getEquipment().get(EquipmentSlot.MAIN_HAND) != sword) {
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, sword);
        }
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    // The beach's sword taken off the ground (test set-up) and the two gems made at level 1.
    protected void takeSword() {
        GroundItem ground = zone().getInstance().getGroundItems().get(0);
        zone().getInstance().removeGroundItemNow(ground);
        sword = ground.item();
        throwGem = ItemGenerator.gem(GemType.SPECTRAL_THROW);
        burstGem = ItemGenerator.gem(GemType.PRISMATIC_BURST);
    }

    // Spectral Throw's numbers without the support (a copy).
    protected SkillStats plainThrow() {
        return new ActiveSkill(throwGem).computeStats(player());
    }

    // The skill as socketed (with Prismatic Burst when it is linked).
    protected SkillStats socketedThrow() {
        return skillOf(GemType.SPECTRAL_THROW).computeStats(player());
    }

    // The first direction (every 10 degrees from `fromDegrees`) with open ground and nothing that stops a
    // projectile over `reach` px from the player, in radians.
    protected double clearAngle(double reach, double fromDegrees) {
        Player player = player();
        ZoneScene zone = zone();
        ZoneMap map = zone.getInstance().getMap();
        for (int step = 0; step < 36; step++) {
            double angle = Math.toRadians(fromDegrees + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 10);
            boolean clear = true;
            for (double along = 0; along <= reach && clear; along += 8) {
                double x = player.getFeetX() + Math.cos(angle) * along;
                double y = player.getFeetY() + Math.sin(angle) * along;
                clear = zone.isOpenGround(x, y) && !CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, x, y);
            }
            if (clear) {
                return angle;
            }
        }
        return Math.toRadians(fromDegrees);
    }

    // A standing Drowned `distance` px from the player along `angle` (life 100 000 unless changed).
    protected Monster drownedAt(double angle, double distance, long seed) {
        Player player = player();
        double x = player.getFeetX() + Math.cos(angle) * distance;
        double y = player.getFeetY() + Math.sin(angle) * distance;
        Monster drowned = new StandingDrowned(x, y, seed, 1);
        drowned.placeAt(x, y);
        zone().prepare(drowned);
        zone().getInstance().addMonsterNow(drowned);
        drowned.setMaximumLife(100000);
        drowned.refillLife();
        return drowned;
    }

    // The cursor `distance` px from the player along `angle` (kept on the screen).
    protected void aimAlong(double angle, double distance) {
        ZoneScene zone = zone();
        Player player = player();
        int x = zone.getCamera().toScreenX(player.getFeetX() + Math.cos(angle) * distance);
        int y = zone.getCamera().toScreenY(player.getFeetY() + Math.sin(angle) * distance);
        game.getMouse().placeAt(Math.max(1, Math.min(Engine.Config.GAME_WIDTH - 2, x)),
                Math.max(1, Math.min(Engine.Config.GAME_HEIGHT - 2, y)));
    }

    protected int scionSheetsLoaded() {
        int loaded = 0;
        java.awt.Color light = zone().getInstance().getMap().getAmbient();
        for (String sheet : scionSheets()) {
            loaded += ActorSprite.isLoaded(ActorSprite.sheetKey(sheet, light)) ? 1 : 0;
        }
        return loaded;
    }

    // The five sheets and the throw sheet.
    protected static String[] scionSheets() {
        String[] five = CharacterClass.SCION.getSheets();
        String[] all = java.util.Arrays.copyOf(five, five.length + 1);
        all[five.length] = CharacterClass.SCION.getThrowSheet();
        return all;
    }
}
