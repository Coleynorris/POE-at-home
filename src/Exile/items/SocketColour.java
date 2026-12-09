package Exile.items;

// Socket and gem colours: red (Strength), green (Dexterity), blue (Intelligence). A gem
// fits a socket of its colour; a white socket takes any gem.
public enum SocketColour {
    RED("Red"), GREEN("Green"), BLUE("Blue"), WHITE("White");

    private final String art;

    SocketColour(String art) {
        this.art = art;
    }

    // Picture of the socket: poe/ui/sockets/ItemsSocket<art>.png
    public String getArt() {
        return art;
    }

    public boolean accepts(SocketColour gem) {
        return this == WHITE || this == gem;
    }
}
