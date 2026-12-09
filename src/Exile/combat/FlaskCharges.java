package Exile.combat;

import Exile.actors.Monster;
import Exile.items.Rarity;
import java.util.EnumMap;
import java.util.Map;

// Flask charges a kill gives to every equipped flask, by the killed monster's rarity
// (poewiki "Flask": normal 1, magic 3.5, rare 6, unique 11; no game table holds them).
// Parts of a charge are kept by the flask (Item.addCharges).
public final class FlaskCharges {
    private static final Map<Rarity, Double> BY_RARITY = new EnumMap<>(Map.of(
            Rarity.NORMAL, 1.0,
            Rarity.MAGIC, 3.5,
            Rarity.RARE, 6.0));
    // Unique monsters (Hillock): the monsters' Rarity has no unique entry, bosses say
    // isUnique() instead.
    private static final double UNIQUE = 11.0;

    private FlaskCharges() {
    }

    public static double forRarity(Rarity rarity) {
        return BY_RARITY.get(rarity);
    }

    public static double forUnique() {
        return UNIQUE;
    }

    // Charges for killing this monster.
    public static double forKill(Monster monster) {
        return monster.isUnique() ? UNIQUE : forRarity(monster.getRarity());
    }
}
