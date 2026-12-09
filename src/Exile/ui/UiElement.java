package Exile.ui;

// Something a click can land on in a panel of the UI kit: a control, a part of the panel
// (its title bar, its close button) or the panel itself. UiPanel.hit says which one.
public interface UiElement {
    // A short name for logs ("button Normal", "list", "title", "panel").
    String describe();
}
