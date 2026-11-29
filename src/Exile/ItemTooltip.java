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
    // The box drawn last since forgetDrawn (null: none), so the FPS counter can keep off it.
    private static Rectangle lastDrawn;
    private static final int NAME_SIZE = 30;
    private static final int TEXT_SIZE = 26;
    private static final int LINE = 34;
    private static final int PADDING = 20;
    private static final Color BACK = new Color(0, 0, 0, 225);
    private static final Color GREY = new Color(127, 127, 127);
    private static final Color MOD = new Color(136, 136, 255);
    // A requirement the character doesn't meet is red in the game's tooltips.
    private static final Color REQUIREMENT_NOT_MET = new Color(210, 0, 0);
    // The game's last line of an item not yet identified, in the same red.
    public static final String UNIDENTIFIED = "Unidentified";
    // Gem names are this teal in the game.
    public static final Color GEM = new Color(27, 162, 155);
    // Currency names are this beige in the game.
    public static final Color CURRENCY = new Color(170, 158, 130);
    // Currency texts longer than this are wrapped onto more lines.
    private static final int WRAP_WIDTH = 520;
    // Currency tooltips at the game's 1080p scale: a name of about 20 px and text of about
    // 16 px (a third of an inventory cell), the header pieces scaled down to match.
    private static final int CURRENCY_NAME_SIZE = 20;
    private static final int CURRENCY_TEXT_SIZE = 16;
    private static final int CURRENCY_LINE = 22;
    private static final int SEPARATOR_GAP = 9;
    private static final double CURRENCY_HEADER_SCALE = 0.65;
    private static BufferedImage[] currencyHeader;
    private static BufferedImage currencySeparator;
    // Quest item names are this green in the game (poewiki "Quest item"; not in a dumped table).
    public static final Color QUEST = new Color(74, 230, 58);
    // The last line of a quest book's box (the project's wording; unverified in the game).
    public static final String USE_BOOK = "Right click to use";
    // Under the header: the effect line, a separator, the "Right click to use" line.
    private static final int QUEST_BODY_HEIGHT = PADDING / 2 + CURRENCY_LINE + SEPARATOR_GAP + CURRENCY_LINE + PADDING / 2;
    private static BufferedImage[] questHeader;
    private static BufferedImage questSeparator;

    private static final EnumMap<Rarity, BufferedImage[]> HEADERS = new EnumMap<>(Rarity.class);
    private static final EnumMap<Rarity, BufferedImage> SEPARATORS = new EnumMap<>(Rarity.class);

    private ItemTooltip() {
    }

    // Draws the box for the item near (mouseX, mouseY), kept inside the screen. The player
    // tells whether a gem's next level is in reach and whether a skill's shield is worn (a red
    // line when not).
    public static void draw(Canvas canvas, Item item, int mouseX, int mouseY, Player player) {
        draw(canvas, item, mouseX, mouseY, player, false);
    }

    // leftOfMouse: the box ends left of the point (a gem's level-up entry at the right edge).
    public static void draw(Canvas canvas, Item item, int mouseX, int mouseY, Player player, boolean leftOfMouse) {
        draw(canvas, item, mouseX, mouseY, player, leftOfMouse, null);
    }

    // A vendor's item: its box with the price line ("Cost: 36 Gold") last, under a separator,
    // in the white of the other lines.
    public static void drawForSale(Canvas canvas, Item item, int mouseX, int mouseY, Player player, int price) {
        draw(canvas, item, mouseX, mouseY, player, false, costLine(price));
    }

    // "Cost: 36 Gold" (thousands separated, as the gold count).
    public static String costLine(int price) {
        return "Cost: " + InventoryPanel.goldText(price) + " Gold";
    }

    private static void draw(Canvas canvas, Item item, int mouseX, int mouseY, Player player, boolean leftOfMouse,
                             String cost) {
        if (item.getBase().isCurrency()) {
            drawCurrency(canvas, item, mouseX, mouseY);
            return;
        }
        if (item.getBase().isQuestBook()) {
            drawQuest(canvas, item, mouseX, mouseY);
            return;
        }
        Lines text = linesOf(item, player);
        Color colour = item.getKind() == Item.Kind.GEM ? GEM : item.getRarity().getColour();
        drawBox(canvas, item.getRarity(), item.getShownName(), secondNameOf(item), colour,
                text.properties, text.augmented, text.warnings, text.mods, footerOf(item), cost, mouseX, mouseY,
                leftOfMouse, text.requiresIndex, text.requirements, text.unmet);
    }

    // An identified rare shows its base name under its generated name; an unidentified one
    // shows only the base name, on one line.
    private static String secondNameOf(Item item) {
        return item.getRarity() == Rarity.RARE && item.isIdentified() ? item.getBase().getDisplayName() : null;
    }

    // The red line that closes an unidentified item's box, or null.
    private static String footerOf(Item item) {
        return item.isIdentified() ? null : UNIDENTIFIED;
    }

    // Every line of an item's box from the top (not for currency): name (and base for a rare),
    // the kind, the properties, the requirements not met, the blue lines, then "Unidentified".
    public static List<String> textOf(Item item, Player player) {
        if (item.getBase().isQuestBook()) {
            return List.of(item.getName(), item.getBase().getQuestEffect(), USE_BOOK);
        }
        Lines text = linesOf(item, player);
        List<String> all = new java.util.ArrayList<>();
        all.add(item.getShownName());
        if (secondNameOf(item) != null) {
            all.add(secondNameOf(item));
        }
        all.addAll(text.properties);
        all.addAll(text.warnings);
        all.addAll(text.mods);
        if (footerOf(item) != null) {
            all.add(footerOf(item));
        }
        return all;
    }

    // The blue lines of an item's box (the modifiers shown), for the capture scenarios.
    public static List<String> modLinesOf(Item item, Player player) {
        return linesOf(item, player).mods;
    }

    // The height of an item's box (not currency), as drawBox makes it: a window that places
    // the box itself (the quest reward window, under its own frame) needs it.
    public static int heightOf(Item item, Player player) {
        if (item.getBase().isQuestBook()) {
            return questHeader()[0].getHeight() + QUEST_BODY_HEIGHT;
        }
        Lines text = linesOf(item, player);
        int propertyCount = text.properties.size() + text.warnings.size() - 1;
        return header(item.getRarity())[0].getHeight() + PADDING + LINE * (1 + propertyCount)
                + (text.mods.isEmpty() ? 0 : 14 + LINE * text.mods.size())
                + (footerOf(item) == null ? 0 : 14 + LINE) + PADDING / 2;
    }

    // The red lines of an item's box (requirements not met: the "Requires ..." line when a
    // part of it fails, then the other warnings), for the capture scenarios.
    public static List<String> warningsOf(Item item, Player player) {
        Lines text = linesOf(item, player);
        List<String> red = new java.util.ArrayList<>();
        if (text.requiresIndex >= 0 && !text.unmet.isEmpty()) {
            red.add(text.properties.get(text.requiresIndex));
        }
        red.addAll(text.warnings);
        return red;
    }

    // The parts of the item's "Requires ..." line the character doesn't meet (drawn red).
    public static List<Requirements.Part> unmetOf(Item item, Player player) {
        return linesOf(item, player).unmet;
    }

    // One line of an item's box and whether its number is drawn blue (a modifier line, or a
    // number the item's own modifiers or quality changed) or red (a requirement not met), for
    // the capture scenarios.
    public record ShownLine(String text, boolean blue, boolean red) {
    }

    // Every line under the header, in order, with its colour flags.
    public static List<ShownLine> shownLinesOf(Item item, Player player) {
        Lines text = linesOf(item, player);
        List<ShownLine> all = new java.util.ArrayList<>();
        for (int i = 0; i < text.properties.size(); i++) {
            all.add(new ShownLine(text.properties.get(i), text.augmented.contains(i),
                    i == text.requiresIndex && !text.unmet.isEmpty()));
        }
        for (String warning : text.warnings) {
            all.add(new ShownLine(warning, false, true));
        }
        for (String mod : text.mods) {
            all.add(new ShownLine(mod, true, false));
        }
        return all;
    }

    // The white lines (the first one, the kind, is drawn grey), the red lines, the blue lines,
    // which white lines have their number in blue (indexes into properties), and the
    // "Requires ..." line: its index in properties (-1: none), its pieces and the parts unmet.
    private record Lines(List<String> properties, List<String> warnings, List<String> mods,
                         java.util.Set<Integer> augmented, int requiresIndex, Requirements requirements,
                         List<Requirements.Part> unmet) {
    }

    private static Lines linesOf(Item item, Player player) {
        java.util.Set<Integer> augmented = new java.util.HashSet<>();
        List<String> lines = new java.util.ArrayList<>();
        ItemBase base = item.getBase();
        lines.add(base.getGem() != null ? base.getGem().tagLine() : kindName(item.getKind()));
        List<String> warnings = new java.util.ArrayList<>();
        int requiresIndex = -1;
        Requirements requirements = Requirements.of(item);
        if (base.getGem() != null) {
            lines.addAll(base.getGem().describe(item.getGemLevel()));
            // Under "Level: N": the experience toward the next level, while there is one.
            if (!item.isGemAtLastLevel()) {
                lines.add(2, String.format(java.util.Locale.ROOT, "Experience: %,d / %,d",
                        (long) Math.floor(item.getGemExperience()), item.nextGemLevelExperience()));
                // Red once the gem has the experience but the character is too low for the
                // next level (that is when the "+" is held back).
                if (item.getGemExperience() >= item.nextGemLevelExperience()
                        && player.getLevel() < item.nextGemLevelPlayerLevel()) {
                    warnings.add("Requires Level " + item.nextGemLevelPlayerLevel());
                }
            }
            // What the gem's current level needs, under its numbers.
            requiresIndex = lines.size();
            lines.add(requirements.line());
            // A skill that needs a shield while none is worn (Shield Crush), or a weapon the
            // skill doesn't allow (Ground Slam with a sword).
            String weaponLine = player == null ? null : base.getGem().unmetWeaponLine(player);
            if (weaponLine != null) {
                warnings.add(weaponLine);
            }
        }
        // The blue lines under the separator: a utility flask's effect, then the modifiers.
        List<String> mods = new java.util.ArrayList<>();
        BaseData data = base.getData();
        if (data != null) {
            requiresIndex = gearLines(item, data, lines, mods, augmented);
        }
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
        // An unidentified item hides its modifiers (its base's own lines above stay).
        if (item.isIdentified()) {
            for (Item.Affix affix : item.getAffixes()) {
                mods.addAll(affix.lines());
            }
        }
        // A testing kit gem works whatever it needs: nothing of it is drawn red.
        List<Requirements.Part> unmet = requiresIndex < 0 || player == null || item.areRequirementsIgnored()
                ? List.of() : requirements.unmet(player);
        return new Lines(lines, warnings, mods, augmented, requiresIndex, requirements, unmet);
    }

    // Gear, in the game's order (numbers from item_bases.txt through BaseData): the quality; a
    // weapon's physical and elemental damage, critical chance, attacks per second and range; a
    // shield's chance to block; the item's armour, evasion and energy shield; then the
    // requirements. The numbers are the item's final ones (its own modifiers and quality in
    // them; an unidentified item's hidden modifiers count for nothing), blue where they differ
    // from the base's. The movement speed of a base (IncreasedMovementSpeed) goes with the blue lines.
    // Returns the index of the requirements line (flasks: -1, they have none in Act 1).
    private static int gearLines(Item item, BaseData data, List<String> lines, List<String> mods,
                                 java.util.Set<Integer> augmented) {
        if (item.getQuality() > 0) {
            add(lines, augmented, "Quality: +" + item.getQuality() + "%", true);
        }
        if (data.isWeapon()) {
            double min = item.getPhysicalDamageMin();
            double max = item.getPhysicalDamageMax();
            add(lines, augmented, "Physical Damage: " + Math.round(min) + "-" + Math.round(max),
                    changed(min, data.damageMin()) || changed(max, data.damageMax()));
            List<String> elemental = new java.util.ArrayList<>();
            for (double[] added : List.of(item.getAddedFireDamage(), item.getAddedColdDamage(),
                    item.getAddedLightningDamage())) {
                if (added[1] > 0) {
                    elemental.add(Math.round(added[0]) + "-" + Math.round(added[1]));
                }
            }
            if (!elemental.isEmpty()) {
                add(lines, augmented, "Elemental Damage: " + String.join(", ", elemental), true);
            }
            double critical = item.getCriticalChance();
            add(lines, augmented, String.format(java.util.Locale.ROOT, "Critical Strike Chance: %.2f%%", critical),
                    changed(critical, data.critical() / 100.0));
            double perSecond = item.getAttacksPerSecond();
            add(lines, augmented, String.format(java.util.Locale.ROOT, "Attacks per Second: %.2f", perSecond),
                    changed(perSecond, 1000.0 / data.speed()));
            lines.add("Weapon Range: " + data.rangeMax());
        }
        if (data.block() > 0) {
            lines.add("Chance to Block: " + data.block() + "%");
        }
        if (item.getShownArmour() > 0) {
            add(lines, augmented, "Armour: " + item.getShownArmour(), changed(item.getFinalArmour(), item.getArmour()));
        }
        if (item.getShownEvasion() > 0) {
            add(lines, augmented, "Evasion Rating: " + item.getShownEvasion(),
                    changed(item.getFinalEvasion(), item.getEvasion()));
        }
        if (item.getShownEnergyShield() > 0) {
            add(lines, augmented, "Energy Shield: " + item.getShownEnergyShield(),
                    changed(item.getFinalEnergyShield(), item.getEnergyShield()));
        }
        // The level is the base's DropLevel: the dumped tables have no other level column.
        int requiresIndex = lines.size();
        lines.add(Requirements.ofBase(data).line());
        // Under the requirements, as in the game's tooltips: the level the modifiers rolled at.
        if (item.getRarity() == Rarity.MAGIC || item.getRarity() == Rarity.RARE) {
            lines.add(itemLevelLine(item));
        }
        if (data.movementSpeed() < 0) {
            mods.add(-data.movementSpeed() + "% reduced Movement Speed");
        } else if (data.movementSpeed() > 0) {
            mods.add(data.movementSpeed() + "% increased Movement Speed");
        }
        return requiresIndex;
    }

    // Adds a white line, its number blue when it was changed.
    private static void add(List<String> lines, java.util.Set<Integer> augmented, String line, boolean blue) {
        if (blue) {
            augmented.add(lines.size());
        }
        lines.add(line);
    }

    private static boolean changed(double value, double base) {
        return Math.abs(value - base) > 1e-9;
    }

    public static String itemLevelLine(Item item) {
        return "Item Level: " + item.getItemLevel();
    }

    // A skill of the skill bar, as its gem's tooltip but with the numbers of the skill as it
    // is now (its supports applied): the mana cost shown is the one a use takes.
    public static void drawSkill(Canvas canvas, Skill skill, Player player, int mouseX, int mouseY) {
        SkillLines text = skillLinesOf(skill, player);
        // Left of the mouse: the skill bar is at the right edge, by the mana globe and its text.
        drawBox(canvas, Rarity.NORMAL, skill.getType().getDisplayName(), null, GEM, text.lines, java.util.Set.of(),
                List.of(), text.mods, null, null, mouseX, mouseY, true, text.requiresIndex, text.requirements, text.unmet);
    }

    // Every line of a skill's bar tooltip from the top: the name, the white lines (the tags line
    // first), then the blue lines under the separator.
    public static List<String> skillTextOf(Skill skill, Player player) {
        SkillLines text = skillLinesOf(skill, player);
        List<String> all = new java.util.ArrayList<>();
        all.add(skill.getType().getDisplayName());
        all.addAll(text.lines);
        all.addAll(text.mods);
        return all;
    }

    // ... only the white lines (tags line first) and only the blue ones.
    public static List<String> skillWhiteLinesOf(Skill skill, Player player) {
        return skillLinesOf(skill, player).lines;
    }

    public static List<String> skillBlueLinesOf(Skill skill, Player player) {
        return skillLinesOf(skill, player).mods;
    }

    // A skill's tooltip: the white lines, the blue ones, and the "Requires ..." line (its index,
    // its pieces, the parts unmet).
    private record SkillLines(List<String> lines, List<String> mods, int requiresIndex, Requirements requirements,
                              List<Requirements.Part> unmet) {
    }

    // The lines of the skill as it is now: the numbers of Skill.computeStats (the weapon in hand,
    // each linked support applied), then the game's description, then the supports in blue.
    private static SkillLines skillLinesOf(Skill skill, Player player) {
        GemType type = skill.getType();
        SkillStats stats = skill.computeStats(player);
        List<String> lines = new java.util.ArrayList<>();
        lines.add(type.tagLine());
        lines.add("Level: " + skill.getGem().getGemLevel());
        // What the gem needs: the parts not met are red while the gem is switched off.
        Requirements requirements = Requirements.of(skill.getGem());
        int requiresIndex = lines.size();
        lines.add(requirements.line());
        List<Requirements.Part> unmet = player.isGemEnabled(skill.getGem()) ? List.of() : requirements.unmet(player);
        int gemLevel = skill.getGem().getGemLevel();
        if (type.isAura()) {
            // An aura costs nothing: it reserves mana while it is on, and is used at once.
            lines.add("Mana Reserved: " + type.getManaReservation(gemLevel));
            lines.add("Cast Time: Instant");
        } else {
            lines.add("Cost: " + stats.costText());
        }
        if (type.isAura()) {
            lines.add(String.format(java.util.Locale.ROOT, "Regenerate %.1f Life per second%s",
                    type.getLifeRegenerationPerSecond(gemLevel), player.isAuraOn(skill.getGem()) ? " (on)" : " (off)"));
        } else if (type.isWarcry()) {
            // A warcry: its cast time with the level's warcry speed, and its buff's duration.
            lines.add(String.format(java.util.Locale.ROOT, "Cast Time: %.2f sec", type.getWarcryCastMillis(gemLevel) / 1000));
            lines.add(String.format(java.util.Locale.ROOT, "Base duration is %.2f seconds",
                    type.getWarcryDurationMillis(gemLevel) / 1000.0));
        } else if (type.isInstant()) {
            // Steelskin: used at once, as its gem's tooltip says.
            lines.add("Cast Time: Instant");
        } else if (type.getTags().contains(SkillTag.SPELL)) {
            lines.add(String.format(java.util.Locale.ROOT, "Cast Time: %.2f sec", type.getCastTime()));
        } else {
            lines.add(String.format(java.util.Locale.ROOT, "Attacks per Second: %.2f", stats.usesPerSecond));
        }
        // A totem, an aura, a warcry or a guard deals no damage (base_deal_no_damage): no damage line.
        if (!type.summonsTotem() && !type.isAura() && !type.isWarcry() && !type.getTags().contains(SkillTag.GUARD)) {
            lines.add(String.format(java.util.Locale.ROOT, "Damage: %.0f-%.0f", stats.minPhysical + stats.minFire,
                    stats.maxPhysical + stats.maxFire));
        }
        // The game's text last, as in the gem's tooltip (the same lines).
        lines.addAll(type.descriptionLines());
        List<String> mods = new java.util.ArrayList<>();
        String supports = skill.describeSupportGems();
        if (!supports.isEmpty()) {
            mods.add("Supported by: " + supports);
        }
        if (skill.hasSupport(GemType.RUTHLESS)) {
            int next = GemType.RUTHLESS_EVERY - player.getRuthlessUses() % GemType.RUTHLESS_EVERY;
            mods.add("Ruthless Blow in " + next + (next == 1 ? " use" : " uses"));
        }
        if (stats.bleedChance > 0) {
            mods.add(String.format(java.util.Locale.ROOT, "%.0f%% chance to cause Bleeding on Hit, %.0f%% more Bleeding Damage",
                    stats.bleedChance, (stats.bleedMultiplier - 1) * 100));
        }
        if (stats.momentumSpeedPerStack > 0) {
            mods.add(String.format(java.util.Locale.ROOT, "%.0f%% increased Attack Speed per Momentum stack (%d now)",
                    stats.momentumSpeedPerStack, stats.momentumStacks));
        }
        if (stats.spiritStrikes > 0) {
            mods.add(String.format(java.util.Locale.ROOT, "Strikes %d additional enemies, %.0f%% less Damage",
                    stats.spiritStrikes, -stats.spiritStrikeDamage));
        }
        if (stats.splashRadius > 0) {
            mods.add(String.format(java.util.Locale.ROOT, "Splashes around each target hit, %.0f%% less Damage with splash",
                    -stats.splashDamage));
        }
        if (stats.costsLife) {
            mods.add(String.format(java.util.Locale.ROOT, "Lifetap after %d Life spent (%.0f now), %.0f%% more Damage",
                    stats.lifetapThreshold, player.getLifetapSpent(), stats.lifetapDamage));
        }
        return new SkillLines(lines, mods, requiresIndex, requirements, unmet);
    }

    // The box of the tooltip drawn last since forgetDrawn, or null (a new frame starts with none).
    public static Rectangle getLastDrawn() {
        return lastDrawn;
    }

    public static void forgetDrawn() {
        lastDrawn = null;
    }

    // A buff icon's box (Fortify): its name in the header and the game's description under it
    // (T:buffdefinitions Description), right of the mouse since the icons sit at the top left.
    public static void drawBuff(Canvas canvas, Buff buff, int mouseX, int mouseY) {
        List<String> lines = List.of(buff.getDescription() == null ? "" : buff.getDescription());
        drawBox(canvas, Rarity.NORMAL, buff.getName(), null, Color.WHITE, lines, java.util.Set.of(), List.of(),
                List.of(), null, null, mouseX, mouseY, false, -1, null, List.of());
    }

    // The box: the header with the name (two lines: name and base), the first line in grey,
    // the other lines in white, the requirements not met in red (warnings), then the
    // modifiers in blue under a separator, then the footer (or null) in red under another, then
    // a vendor's price (or null) in white under another. A property line in augmented has the
    // part after its ": " (the number) in blue. The requirements line (requiresIndex, -1: none)
    // has each number the character doesn't meet in red, the rest in white.
    private static void drawBox(Canvas canvas, Rarity rarity, String name, String secondName, Color colour,
                                List<String> properties, java.util.Set<Integer> augmented, List<String> warnings,
                                List<String> mods, String footer, String cost, int mouseX, int mouseY,
                                boolean leftOfMouse, int requiresIndex, Requirements requirements,
                                List<Requirements.Part> unmet) {
        BufferedImage[] header = header(rarity);
        boolean twoLines = secondName != null;
        List<String> lines = new java.util.ArrayList<>(properties);
        lines.addAll(warnings);
        int propertyCount = lines.size() - 1;
        lines.addAll(mods);
        canvas.setFontSize(NAME_SIZE);
        int width = canvas.getTextWidth(name);
        if (twoLines) {
            width = Math.max(width, canvas.getTextWidth(secondName));
        }
        canvas.setFontSize(TEXT_SIZE);
        for (String line : lines) {
            width = Math.max(width, canvas.getTextWidth(line));
        }
        if (footer != null) {
            width = Math.max(width, canvas.getTextWidth(footer));
        }
        if (cost != null) {
            width = Math.max(width, canvas.getTextWidth(cost));
        }
        width = Math.max(width + 2 * PADDING + header[0].getWidth(), 320);
        int headerHeight = header[0].getHeight();
        int bodyHeight = PADDING + LINE * (1 + propertyCount)
                + (mods.isEmpty() ? 0 : 14 + LINE * mods.size())
                + (footer == null ? 0 : 14 + LINE) + (cost == null ? 0 : 14 + LINE) + PADDING / 2;
        int height = headerHeight + bodyHeight;

        int x = Math.max(4, Math.min(leftOfMouse ? mouseX - width - 24 : mouseX + 24, Config.GAME_WIDTH - width - 4));
        int y = Math.max(4, Math.min(mouseY - height - 12, Config.GAME_HEIGHT - height - 4));
        lastDrawn = new Rectangle(x, y, width, height);

        // Header: left end, middle repeated, right end.
        canvas.drawImage(header[0], x, y);
        int right = x + width - header[2].getWidth();
        for (int mx = x + header[0].getWidth(); mx < right; mx += header[1].getWidth()) {
            int piece = Math.min(header[1].getWidth(), right - mx);
            canvas.drawImage(header[1], new Rectangle(0, 0, piece, header[1].getHeight()), mx, y);
        }
        canvas.drawImage(header[2], right, y);
        canvas.setFontSize(NAME_SIZE);
        if (twoLines) {
            centred(canvas, name, x, width, y + headerHeight / 2 - 6, colour);
            centred(canvas, secondName, x, width, y + headerHeight / 2 + 28, colour);
        } else {
            centred(canvas, name, x, width, y + headerHeight / 2 + 10, colour);
        }

        canvas.drawRectangle(x, y + headerHeight, width, bodyHeight, BACK);
        canvas.setFontSize(TEXT_SIZE);
        int lineY = y + headerHeight + PADDING + 22;
        centred(canvas, lines.get(0), x, width, lineY, GREY);
        for (int i = 1; i <= propertyCount; i++) {
            lineY += LINE;
            boolean red = i > propertyCount - warnings.size();
            String line = lines.get(i);
            int colon = line.indexOf(": ");
            if (i == requiresIndex && !unmet.isEmpty()) {
                int pieceX = x + (width - canvas.getTextWidth(line)) / 2;
                for (Requirements.Piece piece : requirements.pieces()) {
                    canvas.drawString(pieceX, lineY, piece.before(), Color.WHITE);
                    pieceX += canvas.getTextWidth(piece.before());
                    canvas.drawString(pieceX, lineY, piece.number(),
                            unmet.contains(piece.part()) ? REQUIREMENT_NOT_MET : Color.WHITE);
                    pieceX += canvas.getTextWidth(piece.number());
                    canvas.drawString(pieceX, lineY, piece.after(), Color.WHITE);
                    pieceX += canvas.getTextWidth(piece.after());
                }
            } else if (!red && augmented.contains(i) && colon > 0) {
                // The label in white, the changed number in the modifiers' blue, centred together.
                String label = line.substring(0, colon + 2);
                int startX = x + (width - canvas.getTextWidth(line)) / 2;
                canvas.drawString(startX, lineY, label, Color.WHITE);
                canvas.drawString(startX + canvas.getTextWidth(label), lineY, line.substring(colon + 2), MOD);
            } else {
                centred(canvas, line, x, width, lineY, red ? REQUIREMENT_NOT_MET : Color.WHITE);
            }
        }
        BufferedImage separator = SEPARATORS.get(rarity);
        int sepWidth = Math.min(separator.getWidth(), width - 20);
        if (!mods.isEmpty()) {
            canvas.drawImage(separator, x + (width - sepWidth) / 2, lineY + 12, sepWidth, separator.getHeight());
            lineY += 14;
            for (String mod : mods) {
                lineY += LINE;
                centred(canvas, mod, x, width, lineY, MOD);
            }
        }
        if (footer != null) {
            canvas.drawImage(separator, x + (width - sepWidth) / 2, lineY + 12, sepWidth, separator.getHeight());
            lineY += 14 + LINE;
            centred(canvas, footer, x, width, lineY, REQUIREMENT_NOT_MET);
        }
        if (cost != null) {
            canvas.drawImage(separator, x + (width - sepWidth) / 2, lineY + 12, sepWidth, separator.getHeight());
            lineY += 14 + LINE;
            centred(canvas, cost, x, width, lineY, Color.WHITE);
        }
    }

    // Currency, as in the game: the currency header with the name, "Stack Size: n / max", then
    // the description in blue and the directions in grey, each under a separator (texts from
    // the CurrencyItems table). Long lines are wrapped.
    private static void drawCurrency(Canvas canvas, Item item, int mouseX, int mouseY) {
        Currency currency = item.getBase().getCurrency();
        BufferedImage[] header = currencyHeader();
        String label = "Stack Size: ";
        String value = item.getStackSize() + " / " + item.getMaxStackSize();
        canvas.setFontSize(CURRENCY_TEXT_SIZE);
        List<String> description = wrap(canvas, currency.description());
        List<String> directions = wrap(canvas, currency.directions());
        int width = canvas.getTextWidth(label + value);
        for (String line : description) {
            width = Math.max(width, canvas.getTextWidth(line));
        }
        for (String line : directions) {
            width = Math.max(width, canvas.getTextWidth(line));
        }
        canvas.setFontSize(CURRENCY_NAME_SIZE);
        width = Math.max(width, canvas.getTextWidth(item.getName()) + 2 * header[0].getWidth());
        width = Math.max(width + 2 * PADDING, 240);
        int sections = (description.isEmpty() ? 0 : 1) + (directions.isEmpty() ? 0 : 1);
        int bodyHeight = PADDING / 2 + CURRENCY_LINE + sections * SEPARATOR_GAP
                + CURRENCY_LINE * (description.size() + directions.size()) + PADDING / 2;
        int height = header[0].getHeight() + bodyHeight;
        int x = Math.max(4, Math.min(mouseX + 24, Config.GAME_WIDTH - width - 4));
        int y = Math.max(4, Math.min(mouseY - height - 12, Config.GAME_HEIGHT - height - 4));

        drawHeader(canvas, header, x, y, width);
        canvas.setFontSize(CURRENCY_NAME_SIZE);
        centred(canvas, item.getName(), x, width, y + header[0].getHeight() / 2 + 7, CURRENCY);
        canvas.drawRectangle(x, y + header[0].getHeight(), width, bodyHeight, BACK);
        canvas.setFontSize(CURRENCY_TEXT_SIZE);
        int lineY = y + header[0].getHeight() + PADDING / 2 + CURRENCY_LINE - 5;
        // "Stack Size:" in grey and the count in white, centred together.
        int labelX = x + (width - canvas.getTextWidth(label + value)) / 2;
        canvas.drawString(labelX, lineY, label, GREY);
        canvas.drawString(labelX + canvas.getTextWidth(label), lineY, value, Color.WHITE);
        lineY = section(canvas, description, x, width, lineY, MOD);
        section(canvas, directions, x, width, lineY, GREY);
    }

    // A quest book, laid out like currency: the green quest header with the name, the line for
    // what the book gives in blue, then "Right click to use" in grey under the quest separator.
    private static void drawQuest(Canvas canvas, Item item, int mouseX, int mouseY) {
        BufferedImage[] header = questHeader();
        String effect = item.getBase().getQuestEffect();
        canvas.setFontSize(CURRENCY_TEXT_SIZE);
        int width = Math.max(canvas.getTextWidth(effect), canvas.getTextWidth(USE_BOOK));
        canvas.setFontSize(CURRENCY_NAME_SIZE);
        width = Math.max(width, canvas.getTextWidth(item.getName()) + 2 * header[0].getWidth());
        width = Math.max(width + 2 * PADDING, 240);
        int bodyHeight = QUEST_BODY_HEIGHT;
        int height = header[0].getHeight() + bodyHeight;
        int x = Math.max(4, Math.min(mouseX + 24, Config.GAME_WIDTH - width - 4));
        int y = Math.max(4, Math.min(mouseY - height - 12, Config.GAME_HEIGHT - height - 4));

        drawHeader(canvas, header, x, y, width);
        canvas.setFontSize(CURRENCY_NAME_SIZE);
        centred(canvas, item.getName(), x, width, y + header[0].getHeight() / 2 + 7, QUEST);
        canvas.drawRectangle(x, y + header[0].getHeight(), width, bodyHeight, BACK);
        canvas.setFontSize(CURRENCY_TEXT_SIZE);
        int lineY = y + header[0].getHeight() + PADDING / 2 + CURRENCY_LINE - 5;
        centred(canvas, effect, x, width, lineY, MOD);
        int sepWidth = Math.min(questSeparator.getWidth(), width - 20);
        canvas.drawImage(questSeparator, x + (width - sepWidth) / 2, lineY + 6, sepWidth, questSeparator.getHeight());
        centred(canvas, USE_BOOK, x, width, lineY + SEPARATOR_GAP + CURRENCY_LINE, GREY);
    }

    private static synchronized BufferedImage[] questHeader() {
        if (questHeader == null) {
            String name = ART + "ItemsHeaderQuest";
            questHeader = new BufferedImage[]{smaller(ImageLoader.load(name + "Left.png")),
                    smaller(ImageLoader.load(name + "Middle.png")), smaller(ImageLoader.load(name + "Right.png"))};
            questSeparator = ImageLoader.load(ART + "ItemsSeparatorQuest.png");
        }
        return questHeader;
    }

    // A separator, then the lines under it; returns the last line's baseline.
    private static int section(Canvas canvas, List<String> lines, int x, int width, int lineY, Color colour) {
        if (lines.isEmpty()) {
            return lineY;
        }
        BufferedImage separator = currencySeparator();
        int sepWidth = Math.min(separator.getWidth(), width - 20);
        canvas.drawImage(separator, x + (width - sepWidth) / 2, lineY + 6, sepWidth, separator.getHeight());
        lineY += SEPARATOR_GAP;
        for (String line : lines) {
            lineY += CURRENCY_LINE;
            centred(canvas, line, x, width, lineY, colour);
        }
        return lineY;
    }

    // Words put on lines no wider than WRAP_WIDTH (in the current font); none for an empty text.
    private static List<String> wrap(Canvas canvas, String text) {
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && canvas.getTextWidth(longer) > WRAP_WIDTH) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(longer);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    // Header: left end, middle repeated, right end.
    private static void drawHeader(Canvas canvas, BufferedImage[] header, int x, int y, int width) {
        canvas.drawImage(header[0], x, y);
        int right = x + width - header[2].getWidth();
        for (int mx = x + header[0].getWidth(); mx < right; mx += header[1].getWidth()) {
            int piece = Math.min(header[1].getWidth(), right - mx);
            canvas.drawImage(header[1], new Rectangle(0, 0, piece, header[1].getHeight()), mx, y);
        }
        canvas.drawImage(header[2], right, y);
        canvas.setFontSize(NAME_SIZE);
    }

    private static synchronized BufferedImage[] currencyHeader() {
        if (currencyHeader == null) {
            String name = ART + "ItemsHeaderCurrency";
            currencyHeader = new BufferedImage[]{smaller(ImageLoader.load(name + "Left.png")),
                    smaller(ImageLoader.load(name + "Middle.png")), smaller(ImageLoader.load(name + "Right.png"))};
            currencySeparator = ImageLoader.load(ART + "ItemsSeparatorCurrency.png");
        }
        return currencyHeader;
    }

    private static BufferedImage smaller(BufferedImage image) {
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * CURRENCY_HEADER_SCALE),
                (int) Math.round(image.getHeight() * CURRENCY_HEADER_SCALE));
    }

    private static synchronized BufferedImage currencySeparator() {
        currencyHeader();
        return currencySeparator;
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
            case QUEST -> "Quest Item";
        };
    }
}
