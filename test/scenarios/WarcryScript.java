package scenarios;

import Exile.combat.Buff;
import Exile.combat.Damageable;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Exile.combat.Warcry;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.setStat;

// Spec 060: the warcries Enduring Cry and Intimidating Cry. Their gems, and the players and monsters
// made for the numbers.
public abstract class WarcryScript extends VitalityScript {
    protected static final int TAUNT_UPDATES = Warcry.TAUNT_MILLIS * 60 / 1000;
    protected Item enduring;
    protected Item intimidating;

    @Override
    protected void setUp() {
        enduring = ItemGenerator.gem(GemType.ENDURING_CRY);
        intimidating = ItemGenerator.gem(GemType.INTIMIDATING_CRY);
        super.setUp();
    }

    // A Marauder of that level made for the numbers, with the gem in a Plate Vest's first socket and
    // this other gem (or none) in its third, unlinked one; no armour, full life and mana.
    protected static Player cryPlayer(Item gem, Item other, int level) {
        Player who = auraPlayer(gem, other, level);
        setStat(who, Stat.ARMOUR, 0);
        who.respawn(0, 0);
        return who;
    }

    // A Drowned made for the numbers (not in the zone) at (x, y), of that rarity (a unique: a boss-like
    // Drowned whose isUnique is true).
    protected static Monster cryMonster(double x, double y, long seed, String kind) {
        Monster monster = kind.equals("unique") ? new Monster(x, y, seed) {
            @Override
            public boolean isUnique() {
                return true;
            }
        } : new Monster(x, y, seed);
        if (kind.equals("magic")) {
            MonsterModifiers.give(monster, Rarity.MAGIC, new java.util.Random(seed));
        } else if (kind.equals("rare")) {
            MonsterModifiers.give(monster, Rarity.RARE, new java.util.Random(seed));
        }
        return monster;
    }

    // Monsters right next to (0, 0) worth that much power: uniques (20), rares (10), magic (2) and
    // normal ones (1), the biggest first.
    protected static java.util.List<Monster> monstersOfPower(int power, long seed) {
        java.util.List<Monster> monsters = new java.util.ArrayList<>();
        int left = power;
        int i = 0;
        while (left > 0) {
            String kind = left >= Warcry.POWER_UNIQUE ? "unique" : left >= Warcry.POWER_RARE ? "rare"
                    : left >= Warcry.POWER_MAGIC ? "magic" : "normal";
            monsters.add(cryMonster(40 + 10 * i, 20, seed + i, kind));
            left -= kind.equals("unique") ? Warcry.POWER_UNIQUE : kind.equals("rare") ? Warcry.POWER_RARE
                    : kind.equals("magic") ? Warcry.POWER_MAGIC : Warcry.POWER_NORMAL;
            i++;
        }
        return monsters;
    }

    protected static String buffState(Buff buff) {
        return buff == null ? "none" : String.format(java.util.Locale.ROOT, "\"%s\" %d updates = %.2f s left, icon "
                + "number %d, count %d", buff.getName(), buff.getUpdatesLeft(), buff.getUpdatesLeft() / 60.0,
                buff.getSecondsShown(60), buff.getStacks());
    }

    // What the player's warcry buffs are now.
    protected static String cryState(Player who) {
        return String.format(java.util.Locale.ROOT, "endurance charges %d (%s), Enduring Cry %s, Intimidating Cry %s, "
                        + "empowered attacks %d (%d updates left), life regeneration %.2f%% a second, movement speed "
                        + "%.1f%%, mana %.2f", who.getEnduranceCharges(), buffState(who.getEnduranceBuff()),
                buffState(who.getEnduringCryBuff()), buffState(who.getIntimidatingCryBuff()),
                who.getEmpoweredAttacks(), who.getEmpowerUpdatesLeft(),
                who.getStats().get(Stat.LIFE_REGENERATION_PERCENT), who.getStats().get(Stat.MOVEMENT_SPEED),
                who.getMana());
    }

    protected static String targetName(Monster monster, Player who) {
        Damageable target = monster.getTarget();
        return target == null ? "none" : target instanceof Totem ? "totem" : target == who ? "player" : "other";
    }

    protected static String taunterName(Monster monster, Player who) {
        Damageable taunter = monster.getTaunter();
        return taunter == null ? "none" : taunter instanceof Totem ? "totem" : taunter == who ? "player" : "other";
    }
}
