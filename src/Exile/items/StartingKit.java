package Exile.items;

import Exile.actors.CharacterClass;
import Exile.combat.GemType;
import Exile.world.Ground;
import Exile.actors.Player;
import Exile.world.ZoneMap;
import java.util.List;

// What a character has at the start of a game.
// - give: the real start of a PoE 1 character: 3 Scrolls of Wisdom, a Small Life Flask in
//   flask slots 1 and 2, a Small Mana Flask in slot 5, no weapon and no gem.
// - groundWeapon: the class weapon, lying on the beach next to where the character wakes
//   (T:characters StartWeapons: the Marauder's Driftwood Club, the Witch's Driftwood Wand), with two
//   linked sockets of its start gem's colour.
// - giveTesting: the old kit for trying things out (a key in game, and most capture
//   scenarios): the club with Heavy Strike linked to Added Fire Damage, three flasks, a body
//   armour with linked sockets of each colour, a Splintered Tower Shield and some gems in the
//   bag (Molten Strike, Shield Crush and Mercy Mission's Chance to Bleed, Momentum and Ancestral
//   Call supports among them, until the quest reward window offers them: ItemGenerator.gem(type)).
public final class StartingKit {
    // CurrencyItems row 2 (CurrencyIdentification) stacks to 40; a new character carries 3 (poewiki).
    private static final int STARTING_SCROLLS = 3;
    // The club lies this far from the spawn point when that spot is open ground; otherwise
    // the first open spot on a ring around it (all within 300 px of the spawn).
    private static final double[] GROUND_DISTANCES = {110, 160, 220, 280};
    private static final double ITEM_RADIUS = 16;

    private StartingKit() {
    }

    public static void give(Player player) {
        Equipment equipment = player.getEquipment();
        equipment.equip(EquipmentSlot.FLASK_1, new Item(ItemBase.SMALL_LIFE_FLASK));
        equipment.equip(EquipmentSlot.FLASK_2, new Item(ItemBase.SMALL_LIFE_FLASK));
        equipment.equip(EquipmentSlot.FLASK_5, new Item(ItemBase.SMALL_MANA_FLASK));
        player.getInventory().add(new Item(ItemBase.SCROLL_OF_WISDOM, STARTING_SCROLLS));
        player.refreshSkills();
    }

    // The class's start weapon (ClassStartItems) on open ground near the spawn point of the map,
    // sockets empty. In the game its sockets are random; here two linked sockets, the first of the
    // colour of the class's start skill gem, the second of its start support gem's (both red for the
    // Marauder, blue for the Witch, green for the Ranger; green and red for the Duelist's Double Strike
    // and Chance to Bleed; green and blue for the Scion's Spectral Throw and Prismatic Burst).
    public static GroundItem groundWeapon(CharacterClass characterClass, ZoneMap map, Ground ground) {
        Item weapon = startWeapon(characterClass);
        double spawnX = map.getSpawnX();
        double spawnY = map.getSpawnY();
        // Down and to the right first (in front of the waking character), then around.
        for (double distance : GROUND_DISTANCES) {
            for (int step = 0; step < 16; step++) {
                double angle = Math.PI / 4 + step * Math.PI / 8;
                double x = spawnX + Math.cos(angle) * distance;
                double y = spawnY + Math.sin(angle) * distance;
                if (ground.canStandAt(x, y, ITEM_RADIUS)) {
                    return new GroundItem(weapon, x, y);
                }
            }
        }
        return new GroundItem(weapon, spawnX + GROUND_DISTANCES[0], spawnY);
    }

    // The class's start weapon with its two linked sockets.
    public static Item startWeapon(CharacterClass characterClass) {
        ItemBase base = ClassStartItems.weapon(characterClass);
        GemType gem = ClassStartItems.skillGem(characterClass);
        if (base == null || gem == null) {
            throw new IllegalStateException("No start weapon or gem built for the " + characterClass.getDisplayName());
        }
        GemType support = ClassStartItems.supportGem(characterClass);
        SocketColour second = support == null ? gem.getColour() : support.getColour();
        Item weapon = new Item(base);
        weapon.setSockets(List.of(gem.getColour(), second), new boolean[]{true, false});
        return weapon;
    }

    // Adds the testing items on top of what the player has. Each piece of gear goes into its
    // slot when the slot is empty, otherwise into the bag (a second press doesn't replace the
    // club in the hand, it puts a second one in the bag).
    public static void giveTesting(Player player) {
        Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
        club.setSockets(List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
        club.getSockets().get(0).setGem(ItemGenerator.gem(GemType.HEAVY_STRIKE));
        // Added Fire Damage needs player level 8 (T:grantedeffectsperlevel r4818): the kit's
        // gem works anyway, as it always has for testing (Requirements are not enforced on it).
        Item addedFire = ItemGenerator.gem(GemType.ADDED_FIRE_DAMAGE);
        addedFire.ignoreRequirements();
        club.getSockets().get(1).setGem(addedFire);
        equipOrBag(player, EquipmentSlot.MAIN_HAND, club);
        equipOrBag(player, EquipmentSlot.FLASK_1, new Item(ItemBase.SMALL_LIFE_FLASK));
        equipOrBag(player, EquipmentSlot.FLASK_2, new Item(ItemBase.SMALL_LIFE_FLASK));
        equipOrBag(player, EquipmentSlot.FLASK_3, new Item(ItemBase.SMALL_MANA_FLASK));

        Item vest = new Item(ItemBase.PLATE_VEST);
        vest.setSockets(List.of(SocketColour.RED, SocketColour.GREEN, SocketColour.BLUE, SocketColour.BLUE),
                new boolean[]{true, true, false, false});
        Inventory bag = player.getInventory();
        bag.add(vest);
        // A shield for Shield Crush, which can't be used without one.
        bag.add(new Item(ItemBase.SPLINTERED_TOWER_SHIELD));
        for (GemType gem : List.of(GemType.GROUND_SLAM, GemType.FIREBALL, GemType.MULTIPLE_PROJECTILES,
                GemType.FASTER_ATTACKS, GemType.INCREASED_AREA_OF_EFFECT, GemType.MOLTEN_STRIKE,
                GemType.SHIELD_CRUSH, GemType.CHANCE_TO_BLEED, GemType.MOMENTUM, GemType.ANCESTRAL_CALL)) {
            Item item = ItemGenerator.gem(gem);
            // Ancestral Call needs player level 4 (gem_levels.txt, T:grantedeffectsperlevel): the
            // kit's copy works at level 1 as before (the other bag gems need level 1).
            if (gem == GemType.ANCESTRAL_CALL) {
                item.ignoreRequirements();
            }
            bag.add(item);
        }
        player.refreshSkills();
    }

    // Testing (Ctrl + J, not a game feature): one gem of every GemType, skills then supports in
    // the enum's order, requirements not enforced so each can be tried at once.
    public static List<Item> allGems() {
        List<Item> gems = new java.util.ArrayList<>();
        for (GemType type : GemType.values()) {
            Item item = ItemGenerator.gem(type);
            item.ignoreRequirements();
            gems.add(item);
        }
        return gems;
    }

    // Testing (Shift + J, not a game feature: the stash starts empty): the stash scenarios'
    // sample items put in the stash's first free spots: a body armour, a shield, a sword, a
    // ring, a stack of Scrolls of Wisdom and a Portal Scroll.
    public static void fillStash(Stash stash) {
        for (Item item : List.of(new Item(ItemBase.PLATE_VEST), new Item(ItemBase.SPLINTERED_TOWER_SHIELD),
                new Item(ItemBase.RUSTED_SWORD), new Item(ItemBase.IRON_RING), new Item(ItemBase.SCROLL_OF_WISDOM, 5),
                new Item(ItemBase.PORTAL_SCROLL))) {
            if (!stash.add(item)) {
                System.out.println("Stash full: " + item.getShownName() + " not added");
            }
        }
        System.out.println("Testing items put in the stash: " + stash.describe());
    }

    private static void equipOrBag(Player player, EquipmentSlot slot, Item item) {
        if (player.getEquipment().get(slot) == null) {
            player.getEquipment().equip(slot, item);
        } else {
            player.getInventory().add(item);
        }
    }
}
