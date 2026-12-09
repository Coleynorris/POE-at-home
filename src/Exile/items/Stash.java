package Exile.items;

// The player's stash (TODO D10): one tab of 12 x 12 cells (a normal stash tab's size, W:Stash,
// unverified), with the bag's rules. The game owns it (ExileGame.getStash), not an area
// instance: it is the same through zone changes, deaths and the instance cache dropping
// areas. One tab for now; the save file (CharacterSave) writes it from that one place.
public class Stash extends Inventory {
    public static final int COLUMNS = 12;
    public static final int ROWS = 12;

    public Stash() {
        super(COLUMNS, ROWS);
    }

    // "Name (column,row); ..." in the grid's order, for the logs.
    public String describe() {
        StringBuilder text = new StringBuilder();
        for (Placed placed : getItems()) {
            text.append(text.length() == 0 ? "" : "; ").append(placed.item().getShownName()).append(" (")
                    .append(placed.column()).append(',').append(placed.row()).append(')');
        }
        return "[" + text + "]";
    }
}
