package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;

// An item's description box, drawn like the game's: a header in the rarity's picture and
// colour with the name (rare items: name and base type), the kind of item, then the
// modifiers in blue under a separator.
public final class ItemTooltip {
    private static final String ART = "poe/ui/common/";
    private static final int NAME_SIZE = 30;
    private static final int TEXT_SIZE = 26;
    private static final int LINE = 34;
    private static final int PADDING = 20;
    private static final Color BACK = new Color(0, 0, 0, 225);
    private static final Color GREY = new Color(127, 127, 127);
    private static final Color MOD = new Color(136, 136, 255);
    // Gem names are this teal in the game.
    public static final Color GEM = new Color(27, 162, 155);

    private static final EnumMap<Rarity, BufferedImage[]> HEADERS = new EnumMap<>(Rarity.class);
    private static final EnumMap<Rarity, BufferedImage> SEPARATORS = new EnumMap<>(Rarity.class);

    private ItemTooltip() {
    }

    // Draws the box for the item near (mouseX, mouseY), kept inside the screen.
    public static void draw(Canvas canvas, Item item, int mouseX, int mouseY) {
        BufferedImage[] header = header(item.getRarity());
        boolean twoLines = item.getRarity() == Rarity.RARE;
        List<String> lines = new java.util.ArrayList<>();
        ItemBase base = item.getBase();
        lines.add(base.getGem() != null ? base.getGem().tagLine() : kindName(item.getKind()));
        if (base.getGem() != null) {
            lines.addAll(base.getGem().describe());
        }
        if (base.getAttacksPerSecond() > 0) {
            lines.add("Physical Damage: " + base.getMinDamage() + "-" + base.getMaxDamage());
            lines.add(String.format("Attacks per Second: %.2f", base.getAttacksPerSecond()));
        }
        // The blue lines under the separator: a utility flask's effect, then the modifiers.
        List<String> mods = new java.util.ArrayList<>();
        if (item.getKind() == Item.Kind.FLASK) {
            String seconds = String.format(java.util.Locale.ROOT, "%.2f", base.getRecoverySeconds());
            if (base.getLifePerUse() > 0) {
                lines.add("Recovers " + base.getLifePerUse() + " Life over " + seconds + " Seconds");
            }
            if (base.getManaPerUse() > 0) {
                lines.add("Recovers " + base.getManaPerUse() + " Mana over " + seconds + " Seconds");
            }
            if (base.isUtilityFlask()) {
                lines.add("Lasts " + seconds + " Seconds");
            }
            lines.add("Consumes " + base.getChargesPerUse() + " of " + base.getMaxCharges() + " Charges on use");
            // Whole charges only: parts of a charge are kept but not shown.
            lines.add("Currently has " + item.getCharges() + " Charges");
            if (base.getMovementSpeedPercent() > 0) {
                mods.add(base.getMovementSpeedPercent() + "% increased Movement Speed");
            }
        }
        for (Item.Affix affix : item.getAffixes()) {
            mods.add(affix.text());
        }
        int properties = lines.size() - 1;
        lines.addAll(mods);
        canvas.setFontSize(NAME_SIZE);
        int width = canvas.getTextWidth(item.getName());
        if (twoLines) {
            width = Math.max(width, canvas.getTextWidth(item.getBase().getDisplayName()));
        }
        canvas.setFontSize(TEXT_SIZE);
        for (String line : lines) {
            width = Math.max(width, canvas.getTextWidth(line));
        }
        width = Math.max(width + 2 * PADDING + header[0].getWidth(), 320);
        int headerHeight = header[0].getHeight();
        int bodyHeight = PADDING + LINE * (1 + properties)
                + (mods.isEmpty() ? 0 : 14 + LINE * mods.size()) + PADDING / 2;
        int height = headerHeight + bodyHeight;

        int x = Math.max(4, Math.min(mouseX + 24, Config.GAME_WIDTH - width - 4));
        int y = Math.max(4, Math.min(mouseY - height - 12, Config.GAME_HEIGHT - height - 4));

        // Header: left end, middle repeated, right end.
        canvas.drawImage(header[0], x, y);
        int right = x + width - header[2].getWidth();
        for (int mx = x + header[0].getWidth(); mx < right; mx += header[1].getWidth()) {
            int piece = Math.min(header[1].getWidth(), right - mx);
            canvas.drawImage(header[1], new Rectangle(0, 0, piece, header[1].getHeight()), mx, y);
        }
        canvas.drawImage(header[2], right, y);
        Color colour = item.getKind() == Item.Kind.GEM ? GEM : item.getRarity().getColour();
        canvas.setFontSize(NAME_SIZE);
        if (twoLines) {
            centred(canvas, item.getName(), x, width, y + headerHeight / 2 - 6, colour);
            centred(canvas, item.getBase().getDisplayName(), x, width, y + headerHeight / 2 + 28, colour);
        } else {
            centred(canvas, item.getName(), x, width, y + headerHeight / 2 + 10, colour);
        }

        canvas.drawRectangle(x, y + headerHeight, width, bodyHeight, BACK);
        canvas.setFontSize(TEXT_SIZE);
        int lineY = y + headerHeight + PADDING + 22;
        centred(canvas, lines.get(0), x, width, lineY, GREY);
        for (int i = 1; i <= properties; i++) {
            lineY += LINE;
            centred(canvas, lines.get(i), x, width, lineY, Color.WHITE);
        }
        if (!mods.isEmpty()) {
            BufferedImage separator = SEPARATORS.get(item.getRarity());
            int sepWidth = Math.min(separator.getWidth(), width - 20);
            canvas.drawImage(separator, x + (width - sepWidth) / 2, lineY + 12, sepWidth, separator.getHeight());
            lineY += 14;
            for (String mod : mods) {
                lineY += LINE;
                centred(canvas, mod, x, width, lineY, MOD);
            }
        }
    }

    private static void centred(Canvas canvas, String text, int x, int width, int y, Color colour) {
        canvas.drawString(x + (width - canvas.getTextWidth(text)) / 2, y, text, colour);
    }

    private static synchronized BufferedImage[] header(Rarity rarity) {
        return HEADERS.computeIfAbsent(rarity, r -> {
            String name = ART + "ItemsHeader" + r.getArt();
            SEPARATORS.put(r, ImageLoader.load(ART + "ItemsSeparator" + (r == Rarity.NORMAL ? "White" : r.getArt()) + ".png"));
            return new BufferedImage[]{ImageLoader.load(name + "Left.png"), ImageLoader.load(name + "Middle.png"),
                    ImageLoader.load(name + "Right.png")};
        });
    }

    private static String kindName(Item.Kind kind) {
        return switch (kind) {
            case ONE_HAND_WEAPON -> "One Handed Weapon";
            case TWO_HAND_WEAPON -> "Two Handed Weapon";
            case SHIELD -> "Shield";
            case HELMET -> "Helmet";
            case BODY_ARMOUR -> "Body Armour";
            case GLOVES -> "Gloves";
            case BOOTS -> "Boots";
            case BELT -> "Belt";
            case AMULET -> "Amulet";
            case RING -> "Ring";
            case FLASK -> "Flask";
            case GEM -> "Gem";
            case OTHER -> "Currency";
        };
    }
}
