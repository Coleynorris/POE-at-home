package Exile;

import java.awt.*;

// The places an item can be equipped, the kinds of item each one takes, and where its
// frame is in the game's inventory picture (InventoryPanelUpperBackground, picture pixels).
public enum EquipmentSlot {
    MAIN_HAND("Main Hand", new Rectangle(100, 50, 153, 308), Item.Kind.ONE_HAND_WEAPON, Item.Kind.TWO_HAND_WEAPON),
    OFF_HAND("Off Hand", new Rectangle(712, 50, 153, 308), Item.Kind.ONE_HAND_WEAPON, Item.Kind.SHIELD),
    HELMET("Helmet", new Rectangle(406, 31, 153, 152), Item.Kind.HELMET),
    BODY_ARMOUR("Body Armour", new Rectangle(406, 206, 153, 230), Item.Kind.BODY_ARMOUR),
    AMULET("Amulet", new Rectangle(598, 187, 75, 74), Item.Kind.AMULET),
    LEFT_RING("Ring", new Rectangle(292, 284, 75, 74), Item.Kind.RING),
    RIGHT_RING("Ring", new Rectangle(598, 284, 75, 74), Item.Kind.RING),
    GLOVES("Gloves", new Rectangle(214, 381, 153, 152), Item.Kind.GLOVES),
    BOOTS("Boots", new Rectangle(598, 381, 153, 152), Item.Kind.BOOTS),
    BELT("Belt", new Rectangle(406, 459, 153, 74), Item.Kind.BELT),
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
