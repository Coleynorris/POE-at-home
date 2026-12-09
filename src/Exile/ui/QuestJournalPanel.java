package Exile.ui;

import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

// The quest journal (U): a UI kit panel with the quests that have a fitting state (Normal ones
// first, then the Optional ones), and under the list the text of the selected quest's state.
// Names are white, "(Optional)" follows an optional quest's name, a completed quest has a gold
// "Quest Complete" after it. The content is made again when the quest flags change (their
// change counter), never on other frames. Since D08 the world panel (WorldPanel) is this
// panel with the Act 1 map over the list: key U opens it, and this plain journal is only
// made by the capture scenarios that compare the two.
public class QuestJournalPanel extends UiPanel {
    public static final String TITLE = "Quest Journal";
    public static final String NO_QUESTS = "No active quests";
    public static final String COMPLETE = "Quest Complete";
    // Wide enough for the longest line on one row ("The Dweller of the Deep (Optional)" and
    // the gold suffix, about 680 px at 28 px).
    private static final int WIDTH = 900;
    private static final int MARGIN = 30;
    private static final int GAP = 22;
    private static final int LIST_LINES = 4;
    // The longest Act 1 text (T:queststates r55) takes 3 lines; a longer one scrolls.
    private static final int TEXT_LINES = 4;
    private static final int LIST_TOP = titleBarHeight(WIDTH) + GAP;
    private static final int TEXT_TOP = LIST_TOP + UiList.heightFor(LIST_LINES) + GAP;
    private static final int CONTENT_WIDTH = WIDTH - 2 * MARGIN;
    private static final int HEIGHT = TEXT_TOP + UiList.heightFor(TEXT_LINES) + MARGIN;
    // Left of the screen, like the game's world panel: under the boss life bar (Hud, from
    // y 230), and its bottom (832) above the life globe's numbers.
    private static final int LEFT = 60;
    private static final int TOP = 300;
    // The "No active quests" line: dimmer than a quest's name.
    private static final Color EMPTY = new Color(150, 146, 138);

    private final QuestFlags flags;
    private final QuestLog log = QuestLog.get();
    // The quests listed, line by line (the list's lines are these names, never wrapped).
    private final List<QuestLog.Quest> listed = new ArrayList<>();
    private UiList list;
    private UiList text;
    // The flags' change count the content was made for (-1: never made).
    private int madeFor = -1;
    private String selectedId;

    // Where the list and the text go on a panel (panel pixels), and how many lines each shows.
    // listInset false: the list has no dark inset (the panel draws its own backing under it).
    protected record Layout(int listX, int listY, int listWidth, int listLines, boolean listInset,
                            int textX, int textY, int textWidth, int textLines) {
    }

    private static final Layout JOURNAL_LAYOUT = new Layout(MARGIN, LIST_TOP, CONTENT_WIDTH, LIST_LINES, true,
            MARGIN, TEXT_TOP, CONTENT_WIDTH, TEXT_LINES);

    private final Layout layout;

    public QuestJournalPanel(QuestFlags flags) {
        // A plain body, like the stash's: no equipment slot shapes behind the quests.
        this(TITLE, WIDTH, HEIGHT, LEFT, TOP, true, flags, JOURNAL_LAYOUT);
    }

    // A panel with the journal's list and text in another place (the world panel's lower part).
    protected QuestJournalPanel(String title, int width, int height, int left, int top, boolean movable,
                                QuestFlags flags, Layout layout) {
        super(title, width, height, left, top, true, movable);
        this.flags = flags;
        this.layout = layout;
    }

    @Override
    public void toggle() {
        super.toggle();
        refresh();
    }

    @Override
    public void update(int mouseX, int mouseY, boolean held, int wheel) {
        refresh();
        super.update(mouseX, mouseY, held, wheel);
    }

    // Makes the list and the text again if the flags changed since they were made (only
    // while the panel is open: a closed journal costs nothing).
    private void refresh() {
        if (!isOpen() || madeFor == flags.getChanges()) {
            return;
        }
        madeFor = flags.getChanges();
        listed.clear();
        listed.addAll(log.active(flags));
        if (list != null) {
            remove(list);
        }
        List<String> names = new ArrayList<>();
        for (QuestLog.Quest quest : listed) {
            names.add(quest.getName() + (quest.isOptional() ? " (Optional)" : ""));
        }
        if (names.isEmpty()) {
            names.add(NO_QUESTS);
        }
        // The scrollbar only once more quests are listed than lines show.
        list = add(new UiList(this, layout.listX(), layout.listY(), layout.listWidth(), layout.listLines(), names,
                layout.listInset(), true));
        if (listed.isEmpty()) {
            list.setLineLook(0, EMPTY, null, null);
        } else {
            for (int i = 0; i < listed.size(); i++) {
                QuestLog.Quest quest = listed.get(i);
                list.setLineLook(i, Color.WHITE, quest.isComplete(flags) ? COMPLETE : null, UiText.GOLD);
            }
            list.onSelect(line -> {
                if (line < listed.size()) {
                    selectedId = listed.get(line).getId();
                    showText();
                }
            });
        }
        // The quest selected before stays selected while it is listed; else the first one.
        int keep = 0;
        for (int i = 0; i < listed.size(); i++) {
            if (listed.get(i).getId().equals(selectedId)) {
                keep = i;
            }
        }
        selectedId = listed.isEmpty() ? null : listed.get(keep).getId();
        list.select(listed.isEmpty() ? -1 : keep);
        showText();
    }

    // The selected quest's current state text in the inset under the list. With no quest
    // selected there is no text inset at all: the panel's plain body shows there.
    private void showText() {
        if (text != null) {
            remove(text);
            text = null;
        }
        QuestLog.State state = selectedState();
        if (state == null) {
            return;
        }
        List<String> paragraphs = new ArrayList<>(List.of(state.text().split("\n")));
        text = add(new UiList(this, layout.textX(), layout.textY(), layout.textWidth(), layout.textLines(),
                paragraphs, true, true));
    }

    // The selected quest, or null.
    public QuestLog.Quest getSelected() {
        for (QuestLog.Quest quest : listed) {
            if (quest.getId().equals(selectedId)) {
                return quest;
            }
        }
        return null;
    }

    // The selected quest's current state, or null.
    public QuestLog.State selectedState() {
        QuestLog.Quest quest = getSelected();
        return quest == null ? null : quest.currentState(flags);
    }

    // The lines listed now (names, or "No active quests"), for the notes.
    public List<String> getListLines() {
        return list == null ? List.of() : list.getLines();
    }

    // The text lines shown under the list, as wrapped.
    public List<String> getTextLines() {
        return text == null ? List.of() : text.getLines();
    }

    public UiList getList() {
        return list;
    }

    public UiList getTextList() {
        return text;
    }

    public List<QuestLog.Quest> getListed() {
        return List.copyOf(listed);
    }
}
