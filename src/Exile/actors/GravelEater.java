package Exile.actors;

import Engine.Facing;

// The Gravel Eater of The Coast: the Strand's Sand Spitter that lies hidden in the sand. Its numbers are
// its own table rows (MonsterStats kind "Gravel Eater": MonsterVarieties row 531 SandSpitterEmergeStandard,
// MonsterTypes row 37 SandSpitterEmergeCoast), the same as the Strand spitter's but MaximumAttackDistance 50
// units, so it spits from further away. Its sheets were rendered from the game's sandspitter3 model (spec 137).
//
// It is made hidden (sandspitteremerge.ot: its emerge clip held on its first frame, not targetable): the
// instance keeps it apart from the monsters, so it is not drawn, hit or hovered and does not think. When the
// player comes within its wake distance it rises (rise: the emerge sheet played once, targetable from its
// first frame, the .ot's on_transition EnableTargetable) and then fights as a Sand Spitter.
public class GravelEater extends SandSpitter {
    public static final String KIND = "Gravel Eater";
    private static final String ART = "poe/graveleater/graveleater_";
    // In Creature.State order; the emerge sheet is its SPECIAL.
    private static final String[] SHEETS = {ART + "idle", ART + "walk", ART + "attack", ART + "flinch", ART + "death",
            ART + "emerge"};

    // level: the area's level.
    public GravelEater(double feetX, double feetY, long seed, int level) {
        super(feetX, feetY, seed, level, KIND, SHEETS);
    }

    // UNVERIFIED rule (no file read says what wakes it): it rises when the player's feet come within its
    // MaximumAttackDistance, 50 units = 435 px.
    public double getWakeDistance() {
        return getMaxDistance();
    }

    // Starts the rise out of the sand, facing (towardX, towardY): the emerge sheet from its first frame. It
    // does not act until the sheet ends (Creature: SPECIAL is played once, then IDLE).
    public void rise(double towardX, double towardY) {
        face(Facing.fromVector(towardX - getFeetX(), towardY - getFeetY()));
        special();
    }

    // A hit during the rise does not cut it short (as Hillock's sword pull): the rise ends when its sheet ends.
    @Override
    protected boolean canBeStunned() {
        return getState() != State.SPECIAL;
    }

    @Override
    public String getTypeName() {
        return KIND;
    }
}
