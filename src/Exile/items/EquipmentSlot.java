package Exile.items;

import java.awt.*;

// The places an item can be equipped, the kinds of item each one takes, and where its
// frame is in the game's inventory picture (InventoryPanelUpperBackground, picture pixels).
// The gear slots' boxes are the frames' outer edges in that picture (a click on the frame counts,
// as in the game); the flask slots lie between the thin dividers of the flask frame.
public enum EquipmentSlot {
    MAIN_HAND("Main Hand", new Rectangle(93, 42, 167, 323), Item.Kind.ONE_HAND_WEAPON, Item.Kind.TWO_HAND_WEAPON),
    OFF_HAND("Off Hand", new Rectangle(705, 42, 167, 323), Item.Kind.ONE_HAND_WEAPON, Item.Kind.SHIELD),
    HELMET("Helmet", new Rectangle(399, 22, 168, 166), Item.Kind.HELMET),
    BODY_ARMOUR("Body Armour", new Rectangle(399, 200, 168, 242), Item.Kind.BODY_ARMOUR),
    AMULET("Amulet", new Rectangle(591, 178, 89, 89), Item.Kind.AMULET),
    LEFT_RING("Ring", new Rectangle(285, 275, 90, 90), Item.Kind.RING),
    RIGHT_RING("Ring", new Rectangle(591, 275, 89, 90), Item.Kind.RING),
    GLOVES("Gloves", new Rectangle(208, 373, 167, 167), Item.Kind.GLOVES),
    BOOTS("Boots", new Rectangle(592, 373, 166, 167), Item.Kind.BOOTS),
    BELT("Belt", new Rectangle(400, 450, 167, 90), Item.Kind.BELT),
    FLASK_1("Flask", new Rectangle(300, 556, 74, 150), Item.Kind.FLASK),
    FLASK_2("Flask", new Rectangle(378, 556, 74, 150), Item.Kind.FLASK),
    FLASK_3("Flask", new Rectangle(456, 556, 74, 150), Item.Kind.FLASK),
    FLASK_4("Flask", new Rectangle(533, 556, 74, 150), Item.Kind.FLASK),
    FLASK_5("Flask", new Rectangle(611, 556, 74, 150), Item.Kind.FLASK);

    private final String displayName;
    private final Rectangle frame;
    private final Item.Kind[] accepts;

    EquipmentSlot(String displayName, Rectangle frame, Item.Kind... accepts) {
        this.displayName = displayName;
        this.frame = frame;
        this.accepts = accepts;
    }

    public boolean accepts(Item item) {
        for (Item.Kind kind : accepts) {
            if (item.getKind() == kind) {
                return true;
            }
        }
        return false;
    }

    public String getDisplayName() {
        return displayName;
    }

    // Frame inside the inventory picture, in picture pixels.
    public Rectangle getFrame() {
        return frame;
    }
}
