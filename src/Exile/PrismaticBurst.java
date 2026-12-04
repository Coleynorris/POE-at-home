package Exile;

import Engine.Canvas;

import java.awt.*;
import java.util.Random;

// The Prismatic Burst spell that Prismatic Burst Support triggers (spec 104; T:grantedeffects r12767 PrismaticBurst,
// T:activeskills r1827): it chooses an element at random and deals damage of that type in an area. Its numbers per
// level are the burst lines of gem_levels.txt (GemLevels.BurstRow); ZoneScene.triggerPrismaticBurst places it, keeps its
// cooldown and deals its hits. This class holds the element choice, the damage roll and the flash it leaves.
//
// The element: "Having higher strength makes it more likely to choose fire, higher dexterity makes it more likely to
// choose cold, and higher intelligence makes it more likely to choose lightning" (its description). The exact weights
// are not in the dumped tables (reference F6, unverified): each element's chance is its attribute's share of the
// three (Strength : Dexterity : Intelligence), a third each at the Scion's 20 / 20 / 20. Only the chosen element's
// damage is dealt (prismatic_burst_unchosen_type_damage_-100%_final).
public final class PrismaticBurst {
    // The look (no game effect file found: the miscanimated table's PrismaticRain* rows belong to another skill,
    // reference F7): a flash in the element's colour, this many updates long (under a second, spec AC14).
    public static final int FLASH_UPDATES = 30;

    public enum Element {
        FIRE("fire", new Color(255, 85, 30), new Color(255, 200, 120)),
        COLD("cold", new Color(70, 150, 255), new Color(200, 235, 255)),
        LIGHTNING("lightning", new Color(255, 225, 40), new Color(255, 255, 200));

        private final String word;
        private final Color colour;
        // The flash's layers, made once: the ground disc, its rim, the glow over the body and its core.
        private final Color disc;
        private final Color rim;
        private final Color glow;
        private final Color core;

        Element(String word, Color colour, Color core) {
            this.word = word;
            this.colour = colour;
            this.disc = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 60);
            this.rim = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 180);
            this.glow = new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 80);
            this.core = new Color(core.getRed(), core.getGreen(), core.getBlue(), 130);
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

    // One burst's flash, centred on the monster that was hit: a disc of the element's colour on the ground filling the
    // area, its rim, and a bright glow over the monster's body; it grows a little and fades over FLASH_UPDATES.
    public static final class Flash {
        private final double x;
        private final double y;
        private final double radius;
        private final double bodyHeight;
        private final Element element;
        private int age;

        public Flash(double x, double y, double radius, double bodyHeight, Element element) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.bodyHeight = bodyHeight;
            this.element = element;
        }

        public void update() {
            age++;
        }

        public boolean isOver() {
            return age >= FLASH_UPDATES;
        }

        public Element getElement() {
            return element;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public void draw(Canvas canvas) {
            double t = Math.min(1, age / (double) FLASH_UPDATES);
            // Bright for the first third, then fading out.
            double fade = t < 0.35 ? 1 : 1 - (t - 0.35) / 0.65;
            if (fade <= 0) {
                return;
            }
            double r = radius * (0.75 + 0.25 * Math.min(1, t * 3));
            canvas.setOpacity((float) fade);
            int size = (int) Math.round(r * 2);
            canvas.drawArc((int) Math.round(x - r), (int) Math.round(y - r), size, size, 0, 360, element.disc);
            canvas.drawArcOutline(x, y, r - 3, 0, 360, 6f, element.rim);
            // The glow over the body (a third of the area's radius, see-through), its bright core inside.
            double glow = radius * 0.35 * (0.8 + 0.2 * Math.min(1, t * 3));
            double cy = y - bodyHeight;
            int glowSize = (int) Math.round(glow * 2);
            canvas.drawArc((int) Math.round(x - glow), (int) Math.round(cy - glow), glowSize, glowSize, 0, 360,
                    element.glow);
            double core = glow * 0.5;
            int coreSize = (int) Math.round(core * 2);
            canvas.drawArc((int) Math.round(x - core), (int) Math.round(cy - core), coreSize, coreSize, 0, 360,
                    element.core);
            canvas.resetOpacity();
        }
    }
}
