package Exile;

import java.util.List;

// What a new character starts with: the Marauder's Driftwood Club with Heavy Strike linked
// to Added Fire Damage, flasks, a body armour with linked sockets of each colour, and some
// gems in the bag to try sockets, links and supports.
public final class StartingKit {

    private StartingKit() {
    }

    public static void give(Player player) {
        Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
        club.setSockets(List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
        club.getSockets().get(0).setGem(ItemGenerator.gem(GemType.HEAVY_STRIKE));
        club.getSockets().get(1).setGem(ItemGenerator.gem(GemType.ADDED_FIRE_DAMAGE));
        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
        player.getEquipment().equip(EquipmentSlot.FLASK_1, new Item(ItemBase.SMALL_LIFE_FLASK));
        player.getEquipment().equip(EquipmentSlot.FLASK_2, new Item(ItemBase.SMALL_LIFE_FLASK));
        player.getEquipment().equip(EquipmentSlot.FLASK_3, new Item(ItemBase.SMALL_MANA_FLASK));

        Item vest = new Item(ItemBase.PLATE_VEST);
        vest.setSockets(List.of(SocketColour.RED, SocketColour.GREEN, SocketColour.BLUE, SocketColour.BLUE),
                new boolean[]{true, true, false, false});
        Inventory bag = player.getInventory();
        bag.add(vest);
        for (GemType gem : List.of(GemType.GROUND_SLAM, GemType.FIREBALL, GemType.MULTIPLE_PROJECTILES,
                GemType.FASTER_ATTACKS, GemType.INCREASED_AREA_OF_EFFECT)) {
            bag.add(ItemGenerator.gem(gem));
        }
        player.refreshSkills();
    }
}
