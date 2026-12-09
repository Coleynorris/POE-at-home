package Exile.combat;

import Exile.actors.Player;
import java.awt.*;
import java.util.Random;

// The Prismatic Burst spell that Prismatic Burst Support triggers (spec 104; T:grantedeffects r12767 PrismaticBurst,
// T:activeskills r1827): it chooses an element at random and deals damage of that type in an area. Its numbers per
// level are the burst lines of gem_levels.txt (GemLevels.BurstRow); ZoneScene.triggerPrismaticBurst places it, keeps its
// cooldown and deals its hits. This class holds the element choice and the damage roll; its look is the game's own
// effect of the chosen element (PrismaticBurstArt, spec 107).
//
// The element: "Having higher strength makes it more likely to choose fire, higher dexterity makes it more likely to
// choose cold, and higher intelligence makes it more likely to choose lightning" (its description). The exact weights
// are not in the dumped tables (reference F6, unverified): each element's chance is its attribute's share of the
// three (Strength : Dexterity : Intelligence), a third each at the Scion's 20 / 20 / 20. Only the chosen element's
// damage is dealt (prismatic_burst_unchosen_type_damage_-100%_final).
public final class PrismaticBurst {
    public enum Element {
        FIRE("fire", new Color(255, 85, 30)),
        COLD("cold", new Color(70, 150, 255)),
        LIGHTNING("lightning", new Color(255, 225, 40));

        private final String word;
        // The element's colour (its damage numbers).
        private final Color colour;

        Element(String word, Color colour) {
            this.word = word;
            this.colour = colour;
        }

        public String getWord() {
            return word;
        }

        public Color getColour() {
            return colour;
        }
    }

    private PrismaticBurst() {
    }

    // One element drawn with chances in proportion to the attributes (fire : cold : lightning = Strength : Dexterity :
    // Intelligence); equal chances when all three are 0.
    public static Element chooseElement(Random random, double strength, double dexterity, double intelligence) {
        double s = Math.max(0, strength);
        double d = Math.max(0, dexterity);
        double i = Math.max(0, intelligence);
        double total = s + d + i;
        if (total <= 0) {
            s = d = i = 1;
            total = 3;
        }
        double roll = random.nextDouble() * total;
        return roll < s ? Element.FIRE : roll < s + d ? Element.COLD : Element.LIGHTNING;
    }

    // One hit of the burst: the chosen element's base damage at the level, rolled between its minimum and maximum and
    // multiplied by the player's spell damage modifiers for it; the other two elements deal nothing.
    public static Damage roll(GemLevels.BurstRow row, Element element, Random random, double multiplier) {
        int min = element == Element.FIRE ? row.minFire() : element == Element.COLD ? row.minCold() : row.minLightning();
        int max = element == Element.FIRE ? row.maxFire() : element == Element.COLD ? row.maxCold() : row.maxLightning();
        double amount = (min + random.nextDouble() * (max - min)) * multiplier;
        return new Damage(0, element == Element.FIRE ? amount : 0, element == Element.COLD ? amount : 0,
                element == Element.LIGHTNING ? amount : 0);
    }

    // The burst's radius at a level, px: the base (GemType.PRISMATIC_BURST_RADIUS, unverified) plus the level's extra
    // units (active_skill_base_radius_+).
    public static double radius(GemLevels.BurstRow row) {
        return GemType.PRISMATIC_BURST_RADIUS + row.extraRadiusUnits() * Player.PIXELS_PER_UNIT;
    }
}
