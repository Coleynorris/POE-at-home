package Exile.actors;

import Exile.world.Ground;
import Exile.world.PathFinder;
import Exile.items.Rarity;
import Engine.Canvas;
import Engine.Facing;

import java.util.List;

// The Hungry Corpse of The Twilight Strand's first scene (DyingExileScene): it rises next to
// the Dying Exile, kills him, then fights the player like any monster. Its numbers are its
// own table rows (MonsterStats kind "Hungry Corpse": MonsterVarieties row 1186 ZombieBite,
// MonsterTypes row 92 ZombieTutorial); its model is the Drowned's (AOFiles
// Metadata/Monsters/Zombies/Drowned/Bite.ao), so it uses the Drowned's sheets.
//
// The game's emerge animation isn't rendered here: it rises by its idle sheet fading in over
// RISE_UPDATES, then swings at the exile for KILL_UPDATES (a scripted attack: no hit is
// rolled, the scene kills him when it ends). It never drops a random item; the scene drops
// the class skill gem when it dies.
public class HungryCorpse extends Monster {
    private static final String KIND = "Hungry Corpse";
    // 0.5 s fading in, then 1 s attacking the exile (spec 022).
    public static final int RISE_UPDATES = 30;
    public static final int KILL_UPDATES = 60;

    private final double victimX;
    private final double victimY;
    private int scriptUpdates;
    private boolean victimKilled;

    // victimX, victimY: the exile's feet.
    public HungryCorpse(double feetX, double feetY, long seed, int level, double victimX, double victimY) {
        super(feetX, feetY, seed, level);
        this.victimX = victimX;
        this.victimY = victimY;
        MonsterStats stats = MonsterStats.of(KIND, level, Rarity.NORMAL);
        useStats(stats);
        evasion = stats.evasion();
        dropsNothing = true;
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        if (victimKilled || isDead()) {
            super.think(player, ground, paths, crowd);
            return;
        }
        scriptUpdates++;
        face(Facing.fromVector(victimX - getFeetX(), victimY - getFeetY()));
        if (scriptUpdates <= RISE_UPDATES) {
            stop();
        } else if (scriptUpdates < RISE_UPDATES + KILL_UPDATES) {
            playAttack(1);
        } else {
            // Done with the exile: from now on it is an ordinary monster after the player.
            victimKilled = true;
        }
    }

    // True once its attack on the exile is over (the scene kills him then).
    public boolean hasKilledVictim() {
        return victimKilled;
    }

    // Updates since it started rising (counted while it thinks).
    public int getScriptUpdates() {
        return scriptUpdates;
    }

    // 0 when it appears, 1 once risen.
    public float riseOpacity() {
        return Math.min(1f, (float) scriptUpdates / RISE_UPDATES);
    }

    @Override
    public void draw(Canvas canvas) {
        float opacity = riseOpacity();
        if (opacity >= 1f) {
            super.draw(canvas);
            return;
        }
        canvas.setOpacity(opacity);
        super.draw(canvas);
        canvas.resetOpacity();
    }

    @Override
    public String getTypeName() {
        return KIND;
    }
}
