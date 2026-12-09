package scenarios;

import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.setStat;

// Spec 028: Molten Strike. The testing kit puts a Molten Strike gem in the bag
// (StartingKit.giveTesting): the scenarios take that one, then empty the bag.
public abstract class MoltenScript extends GemScript {
    static final String TEST_SOURCE = "molten strike test";
    protected Item molten;
    protected boolean kitHadGem;

    @Override
    protected boolean clearsBag() {
        return false;
    }

    @Override
    protected void setUp() {
        for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
            if (molten == null && placed.item().getBase() == ItemBase.MOLTEN_STRIKE_GEM) {
                molten = placed.item();
            }
            bag.remove(placed.item());
        }
        kitHadGem = molten != null;
        if (molten == null) {
            molten = ItemGenerator.gem(GemType.MOLTEN_STRIKE);
        }
        super.setUp();
        note("the testing kit's bag held a Molten Strike gem = " + kitHadGem
                + " (StartingKit.giveTesting; taken out, then the bag emptied)");
    }

    protected Skill skillOf(GemType type) {
        for (Skill skill : player.getSkills()) {
            if (skill.getType() == type) {
                return skill;
            }
        }
        return null;
    }

    protected int slotOf(GemType type) {
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            Skill skill = player.getSkillBar().skillIn(slot, player.getSkills());
            if (skill != null && skill.getType() == type) {
                return slot;
            }
        }
        return -1;
    }

    protected int keyOf(GemType type) {
        return player.getSkillBar().getKey(slotOf(type));
    }

    // Molten Strike in the club's first socket; the second (linked) holds this support or nothing.
    protected void socketMolten(Item support) {
        club.getSockets().get(0).setGem(molten);
        club.getSockets().get(1).setGem(support);
        player.refreshSkills();
    }

    // Every attack of the player hits (accuracy far above any evasion here), and mana
    // comes back quickly enough for a use every attack time.
    protected void hitsAndMana() {
        setStat(player, Stat.ACCURACY, 100000);
        player.getStats().removeSource(TEST_SOURCE);
        player.getStats().add(Modifier.flat(Stat.MANA_REGENERATION_PERCENT, 100, TEST_SOURCE));
    }

    // A Drowned that only stands, with this much life.
    protected Monster addDrowned(double x, double y, long seed, double life) {
        Monster monster = new StandingMonster(x, y, seed);
        monster.placeAt(x, y);
        zone.prepare(monster);
        monster.face(Engine.Facing.fromVector(player.getFeetX() - x, player.getFeetY() - y));
        zone.getInstance().addMonsterNow(monster);
        monster.setMaximumLife(life);
        monster.refillLife();
        return monster;
    }

    // A turn (radians) for a layout of points around the player (offsets, x right, y
    // down) with every point on open ground; 0 if none is found.
    protected double openTurn(double[][] offsets) {
        for (int step = 0; step < 24; step++) {
            double turn = step * Math.PI / 12;
            boolean open = true;
            for (double[] offset : offsets) {
                double[] at = turned(offset, turn);
                open &= zone.isOpenGround(at[0], at[1]);
            }
            if (open) {
                return turn;
            }
        }
        return 0;
    }

    protected double[] turned(double[] offset, double turn) {
        return new double[]{player.getFeetX() + offset[0] * Math.cos(turn) - offset[1] * Math.sin(turn),
                player.getFeetY() + offset[0] * Math.sin(turn) + offset[1] * Math.cos(turn)};
    }

    // The mouse on a monster's feet: skills aim at the mouse, so a Fireball flies at it.
    protected void pointAtMonster(Monster monster) {
        placeMouse(new java.awt.Point(zone.getCamera().toScreenX(monster.getFeetX()),
                zone.getCamera().toScreenY(monster.getFeetY())));
    }

    // The player moved onto the open sand right of the spawn (away from the Dying Exile and
    // the rock edge), or left where it is when that spot isn't open.
    protected void moveAwayFromSpawn() {
        double x = player.getFeetX() + 260;
        double y = player.getFeetY() + 120;
        if (zone.isOpenGround(x, y)) {
            player.respawn(x, y);
        }
    }

    protected static String f2(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
