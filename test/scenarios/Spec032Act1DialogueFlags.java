package scenarios;

import Exile.actors.CharacterClass;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.ui.QuestTracker;
import Exile.ui.UiText;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;

// The capture scenarios of spec 032-act1-dialogue-flags:
// Act 1 dialogue comes from the game's table and each option shows or hides by quest flags.
public final class Spec032Act1DialogueFlags {
    private Spec032Act1DialogueFlags() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("dialogue_flags_options", DialogueFlagsOptions::new);
        registry.register("dialogue_flags_panel", DialogueFlagsPanel::new);
    }

    // Spec 032 (TODO D03), shared by the two dialogue scenarios: the NPC ids, the flag sets and
    // the table's texts (T:npctextaudio Text, copied here to check resources/npc_talk.txt).
    abstract static class DialogueScript extends NpcScript {
        protected static final String NESSA = "Metadata/NPC/Act1/Nessa";
        protected static final String BESTEL = "Metadata/NPC/Act1/Bestel";
        protected static final String FAIRGRAVES = "Metadata/NPC/Act1/Fairgraves";
        protected static final String TOWN = "Visited-1_town";
        protected static final String KILLED_HILLOCK = "a1q1-KilledHillock";
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(960, 1000);
        // T:npctextaudio r21 TarkleighIntroduction.
        protected static final String TARKLEIGH_INTRODUCTION = "Fine work with Hillock. Where'd you learn to fight like "
                + "that? No, forget I asked. We exiles have no history. Dominus took it from us when he had his "
                + "Blackguards dump us in the water out there.";
        // T:npctextaudio r1 NessaIntro2 (Characters Metadata/Characters/Str/Str: the Marauder's).
        protected static final String NESSA_MARAUDER = "Tala moana, Marauder of Ngamakanui. No need to be surprised, "
                + "Karui. My father and I were amongst those who tried to save your people from ignorance and "
                + "damnation. My father paid for his arrogance with his life. I'm still paying for mine.\n\nI'm Nessa. "
                + "And I suppose I should thank you ridding us of Hillock, that putrid giant you felled out there.\n\n"
                + "Be careful in the days to come. Karui savagery is nothing when compared to the ferocity that is "
                + "Wraeclast.";
        // T:npctextaudio r156 WoundedExileBeachNoWeapon and r154 WoundedExileBeachWeapon.
        protected static final String EXILE_NO_WEAPON = "You and I, we're the only ones that made it to shore... Alive, "
                + "anyway.\n\nThis place is crawling with criminals. Find something you can defend yourself with.";
        protected static final String EXILE_WEAPON = "You and I, we're the only ones that made it to shore... Alive, "
                + "anyway.\n\nLooks like you found something you can defend yourself with. Good, this place is crawling "
                + "with criminals. There's smoke rising just east of here. Could be worth checking if there's-";

        protected static QuestFlags flagsOf(String... set) {
            QuestFlags flags = new QuestFlags();
            for (String flag : set) {
                flags.set(flag);
            }
            return flags;
        }

        protected static NpcTalk.Option row(String npcId, int row) {
            for (NpcTalk.Option option : NpcTalk.get().rowsOf(npcId)) {
                if (option.row() == row) {
                    return option;
                }
            }
            throw new IllegalStateException("No T:npctalk r" + row + " for " + npcId);
        }

        // "Introduction (r23), Lioneye's Watch (r29), ..."
        protected static String described(java.util.List<NpcTalk.Option> options) {
            StringBuilder text = new StringBuilder();
            for (NpcTalk.Option option : options) {
                text.append(text.length() == 0 ? "" : ", ").append(option.title()).append(" (r").append(option.row())
                        .append(' ').append(option.category()).append(')');
            }
            return text.toString();
        }

        protected static java.util.List<String> titles(java.util.List<NpcTalk.Option> options) {
            java.util.List<String> titles = new java.util.ArrayList<>();
            for (NpcTalk.Option option : options) {
                titles.add(option.title());
            }
            return titles;
        }
    }

    // AC1-AC6, AC8: the dialogue data with no window: the rows loaded, the options the flag
    // sets A-D show (each on a fresh QuestFlags), the texts per class, the three introductions
    // read through NpcTalk.read (what a click on a row of the window calls) and the Dying
    // Exile's two texts.
    static class DialogueFlagsOptions extends DialogueScript {
        @Override
        protected String name() {
            return "dialogue_flags_options";
        }

        @Override
        protected void script() {
            then(1, this::noteLoad);
            then(1, this::noteSetA);
            then(1, this::noteSetB);
            then(1, this::noteSetC);
            then(1, this::noteSetD);
            then(1, this::noteTexts);
            then(1, this::noteReading);
            // Near the exile (the window closes beyond ZoneScene.TALK_CLOSE_DISTANCE), the
            // mouse off the window.
            then(4, () -> {
                standAt(exile, 150);
                placeMouse(MOUSE_AWAY);
            });
            then(4, this::noteDyingExile);
            then(2, () -> FrameCapture.request("dialogue_flags_exile"));
            then(2, () -> {
                talk.close();
                note("AC8 the zone's talk window closed again: open = " + talk.isOpen());
            });
        }

        private void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        // AC1: options per NPC and their rows against the table's ranges.
        private void noteLoad() {
            NpcTalk data = NpcTalk.get();
            Object[][] table = {{NESSA, 23, 0, 22}, {TARKLEIGH, 35, 23, 57}, {BESTEL, 22, 58, 79},
                    {FAIRGRAVES, 9, 164, 172}, {DYING_EXILE, 4, 173, 176}};
            for (Object[] npc : table) {
                String id = (String) npc[0];
                java.util.List<NpcTalk.Option> rows = data.rowsOf(id);
                int first = rows.get(0).row();
                int last = rows.get(rows.size() - 1).row();
                boolean contiguous = last - first + 1 == rows.size();
                note("AC1 " + data.nameOf(id) + " (" + id + "): " + rows.size() + " options loaded, rows r" + first + "-r"
                        + last + " (one per row: " + contiguous + "); table T:npctalk: " + npc[1] + " (r" + npc[2] + "-r"
                        + npc[3] + ") -> equal = " + (rows.size() == (int) npc[1] && first == (int) npc[2]
                        && last == (int) npc[3] && contiguous));
            }
            note("AC1 texts loaded = " + data.textCount() + " (T:npctextaudio r0-67 and r145-156 but r153, which no "
                    + "option names: 79 expected -> " + (data.textCount() == 79) + "); missing keys = "
                    + data.missingTextKeys().size() + " " + data.missingTextKeys());
        }

        private void noteTitles(String set, String npcId, QuestFlags flags, java.util.List<String> byHand) {
            java.util.List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(npcId, flags);
            note(set + " " + NpcTalk.get().nameOf(npcId) + " visible: " + described(shown) + "; worked out by hand "
                    + "from the table: " + byHand + " -> equal = " + titles(shown).equals(byHand));
        }

        private void noteRow(String set, String npcId, int number, QuestFlags flags) {
            NpcTalk.Option option = row(npcId, number);
            note(set + " r" + number + " " + option.title() + " present " + option.present() + " missing "
                    + option.missing() + " -> visible = " + option.fits(flags));
        }

        // AC2: a new character in town.
        private void noteSetA() {
            QuestFlags flags = flagsOf(TOWN);
            note("AC2 set A flags " + flags.getFlags());
            noteTitles("AC2 A", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Purchase Items",
                    "Sell Items"));
            noteTitles("AC2 A", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC2 A", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Gamble for Items",
                    "Sell Items", "Respecialisation"));
            boolean brutus = false;
            int introductions = 0;
            for (String npc : new String[]{NESSA, TARKLEIGH, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().optionsOf(npc, flags)) {
                    brutus |= option.title().equals("Brutus");
                    if (npc.equals(TARKLEIGH) && option.title().equals("Introduction")) {
                        introductions++;
                        note("AC2 A Tarkleigh's Introduction shown is r" + option.row() + " (r23 expected: "
                                + (option.row() == 23) + ")");
                    }
                }
            }
            note("AC2 A Tarkleigh shows " + introductions + " Introduction (1 expected: " + (introductions == 1)
                    + "); a Brutus option shown by any of the three = " + brutus + " (needs Visited-1_7)");
            for (String npc : new String[]{NESSA, TARKLEIGH, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().rowsOf(npc)) {
                    noteRow("AC2 A", npc, option.row(), flags);
                }
            }
        }

        // AC3: the Hillock reward, before and after it is taken; reading r23.
        private void noteSetB() {
            QuestFlags flags = flagsOf(TOWN, KILLED_HILLOCK);
            note("AC3 set B1 flags " + flags.getFlags());
            noteTitles("AC3 B1", TARKLEIGH, flags, java.util.List.of("Hillock Reward", "Introduction", "Lioneye's Watch",
                    "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            for (int number : new int[]{23, 24, 25}) {
                noteRow("AC3 B1", TARKLEIGH, number, flags);
            }
            java.util.List<NpcTalk.Option> shown = NpcTalk.get().optionsOf(TARKLEIGH, flags);
            note("AC3 B1 first option = " + shown.get(0).title() + " (r" + shown.get(0).row() + ", "
                    + shown.get(0).category() + ", offer " + shown.get(0).offer() + ") -> Hillock Reward r25 first = "
                    + (shown.get(0).row() == 25));
            boolean before = flags.has("TarkleighIntroduced");
            NpcTalk.get().read(row(TARKLEIGH, 23), flags);
            note("AC3 B1 read r23 Introduction: TarkleighIntroduced before = " + before + ", after = "
                    + flags.has("TarkleighIntroduced") + "; flags now " + flags.getFlags());
            noteTitles("AC3 B1 (Tarkleigh introduced)", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction",
                    "Tarkleigh", "Purchase Items", "Sell Items"));
            noteTitles("AC3 B1 (Tarkleigh introduced)", BESTEL, flags, java.util.List.of("Introduction", "Tarkleigh",
                    "Drowned Dead", "Gamble for Items", "Sell Items", "Respecialisation"));
            flags.set(REWARD_TAKEN);
            note("AC3 set B2 flags " + flags.getFlags());
            noteTitles("AC3 B2", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            for (int number : new int[]{23, 24, 25}) {
                noteRow("AC3 B2", TARKLEIGH, number, flags);
            }
            for (NpcTalk.Option option : NpcTalk.get().optionsOf(TARKLEIGH, flags)) {
                if (option.title().equals("Introduction")) {
                    note("AC3 B2 Introduction now resolves to r" + option.row() + " (r24 expected: " + (option.row() == 24)
                            + "), text key " + option.textKeys());
                }
            }
        }

        // AC4: the Mercy Mission received; then the prison reached and Brutus' quest, then
        // Brutus killed.
        private void noteSetC() {
            QuestFlags flags = flagsOf(TOWN, "a1q5-ReceivedQuest");
            note("AC4 set C flags " + flags.getFlags());
            noteTitles("AC4 C", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Purchase Items",
                    "Sell Items"));
            noteTitles("AC4 C", BESTEL, flags, java.util.List.of("The Medicine Chest", "Introduction", "Drowned Dead",
                    "Gamble for Items", "Sell Items", "Respecialisation"));
            noteTitles("AC4 C", TARKLEIGH, flags, java.util.List.of("Introduction", "Lioneye's Watch", "Drowned Dead",
                    "Letters of Exile", "Purchase Items", "Sell Items"));
            // Every row of Nessa and Bestel that names a Mercy Mission (a1q5) flag.
            for (String npc : new String[]{NESSA, BESTEL}) {
                for (NpcTalk.Option option : NpcTalk.get().rowsOf(npc)) {
                    if (String.join(",", option.present()).contains("a1q5-")
                            || String.join(",", option.missing()).contains("a1q5-")) {
                        noteRow("AC4 C", npc, option.row(), flags);
                    }
                }
            }
        }

        private void noteSetD() {
            QuestFlags flags = flagsOf(TOWN, "Visited-1_7", "a1q2-ReceivedQuest");
            note("AC4 set D1 flags " + flags.getFlags());
            noteTitles("AC4 D1", NESSA, flags, java.util.List.of("Lioneye's Watch", "Brutus", "Introduction",
                    "Purchase Items", "Sell Items"));
            noteTitles("AC4 D1", TARKLEIGH, flags, java.util.List.of("Brutus", "Introduction", "Lioneye's Watch",
                    "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC4 D1", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Brutus",
                    "Gamble for Items", "Sell Items", "Respecialisation"));
            noteBrutusRows("AC4 D1", flags);
            flags.set("a1q2-KilledBrutus");
            note("AC4 set D2 flags " + flags.getFlags());
            noteTitles("AC4 D2", NESSA, flags, java.util.List.of("Lioneye's Watch", "Introduction", "Brutus",
                    "Purchase Items", "Sell Items"));
            noteTitles("AC4 D2", TARKLEIGH, flags, java.util.List.of("Brutus Reward", "Brutus", "Introduction",
                    "Lioneye's Watch", "Drowned Dead", "Letters of Exile", "Purchase Items", "Sell Items"));
            noteTitles("AC4 D2", BESTEL, flags, java.util.List.of("Introduction", "Drowned Dead", "Gamble for Items",
                    "Sell Items", "Respecialisation"));
            noteBrutusRows("AC4 D2", flags);
        }

        private void noteBrutusRows(String set, QuestFlags flags) {
            noteRow(set, NESSA, 10, flags);
            noteRow(set, NESSA, 12, flags);
            noteRow(set, TARKLEIGH, 26, flags);
            noteRow(set, TARKLEIGH, 27, flags);
            noteRow(set, BESTEL, 66, flags);
        }

        // AC5: the Marauder's texts, the class pick and the fallback.
        private void noteTexts() {
            NpcTalk data = NpcTalk.get();
            NpcTalk.Option introduction = row(TARKLEIGH, 24);
            String tarkleigh = data.textFor(introduction.textKeys(), CharacterClass.MARAUDER);
            note("AC5 Tarkleigh r24 Introduction, keys " + introduction.textKeys() + ": the Marauder's text equals "
                    + "T:npctextaudio r21 word for word = " + TARKLEIGH_INTRODUCTION.equals(tarkleigh));
            for (int number : new int[]{0, 58}) {
                String npc = number == 0 ? NESSA : BESTEL;
                NpcTalk.Option option = row(npc, number);
                for (String key : option.textKeys()) {
                    note("AC5 " + data.nameOf(npc) + " r" + number + " key " + key + ": Characters " + data.classOf(key));
                }
                String picked = data.textFor(option.textKeys(), CharacterClass.MARAUDER);
                String pickedKey = null;
                int place = 0;
                for (int i = 0; i < option.textKeys().size(); i++) {
                    if (data.text(option.textKeys().get(i)).equals(picked)) {
                        pickedKey = option.textKeys().get(i);
                        place = i + 1;
                    }
                }
                note("AC5 " + data.nameOf(npc) + "'s Introduction for the Marauder: text " + place + " of "
                        + option.textKeys().size() + ", " + pickedKey + " (Characters " + data.classOf(pickedKey)
                        + ", the Marauder's = " + CharacterClass.MARAUDER.getCharactersId().equals(data.classOf(pickedKey))
                        + "): \"" + picked.replace("\n", "\\n") + "\"");
            }
            String nessa = data.textFor(row(NESSA, 0).textKeys(), CharacterClass.MARAUDER);
            note("AC5 Nessa's picked text equals the table's Marauder row (T:npctextaudio r1 NessaIntro2) = "
                    + NESSA_MARAUDER.equals(nessa));
            String town = data.textFor("TarkleighOnTown", CharacterClass.MARAUDER);
            note("AC5 key TarkleighOnTown (T:npctextaudio r24) has no class-specific text (Characters empty: "
                    + (data.classOf("TarkleighOnTown") == null) + "): fallback to the text for every class = "
                    + (town != null && town.equals(data.text("TarkleighOnTown"))));
            String witch = data.textFor("NessaIntro1", CharacterClass.MARAUDER);
            note("AC5 key NessaIntro1 alone (the Witch's text) for the Marauder: " + (witch == null ? "none fits (null)"
                    : "a text"));
            note("AC5 missing keys = " + data.missingTextKeys().size());
        }

        // AC6: the three introductions read twice each.
        private void noteReading() {
            QuestFlags flags = flagsOf(TOWN);
            Object[][] reads = {{NESSA, 0, "NessaIntroduced"}, {TARKLEIGH, 23, "TarkleighIntroduced"},
                    {BESTEL, 58, "BestelIntroduced"}};
            for (Object[] read : reads) {
                NpcTalk.Option option = row((String) read[0], (int) read[1]);
                java.util.Set<String> before = new java.util.LinkedHashSet<>(flags.getFlags());
                NpcTalk.get().read(option, flags);
                java.util.Set<String> after = new java.util.LinkedHashSet<>(flags.getFlags());
                java.util.Set<String> added = new java.util.LinkedHashSet<>(after);
                added.removeAll(before);
                note("AC6 read " + NpcTalk.get().nameOf((String) read[0]) + " r" + read[1] + " " + option.title()
                        + ": flags before " + before + " -> after " + after + "; added " + added + " (= [" + read[2]
                        + "]: " + added.equals(java.util.Set.of(read[2])) + ")");
                NpcTalk.get().read(option, flags);
                java.util.Set<String> again = new java.util.LinkedHashSet<>(flags.getFlags());
                note("AC6 read r" + read[1] + " a second time: flags " + again + " -> no flag added or lost = "
                        + again.equals(after));
            }
        }

        // AC8: the Dying Exile's speech through DyingExileScene.talk on a fresh scene (the
        // zone's scene is left as it is): unarmed in the zone's own talk window, shot as
        // dialogue_flags_exile; armed in a window of its own.
        private void noteDyingExile() {
            Player unarmed = new Player(CharacterClass.MARAUDER, exile.getFeetX(), exile.getFeetY());
            new DyingExileScene(1, 1).talk(exile, unarmed, talk);
            String first = talk.getSpeech() == null ? null : talk.getSpeech().getText();
            note("AC8 Dying Exile without a weapon: speech \"" + (talk.getSpeech() == null ? "none"
                    : talk.getSpeech().getTitle()) + "\", option list shown = " + (talk.getList() != null)
                    + ", first text equals T:npctextaudio r156 = " + EXILE_NO_WEAPON.equals(first)
                    + " (shot dialogue_flags_exile)");
            NpcTalkPanel window = new NpcTalkPanel(new QuestFlags(), CharacterClass.MARAUDER);
            Player armed = new Player(CharacterClass.MARAUDER, exile.getFeetX(), exile.getFeetY());
            armed.getEquipment().equip(EquipmentSlot.MAIN_HAND, new Item(ItemBase.DRIFTWOOD_CLUB));
            new DyingExileScene(1, 1).talk(exile, armed, window);
            String weapon = window.getSpeech() == null ? null : window.getSpeech().getText();
            note("AC8 Dying Exile with a weapon: first text equals T:npctextaudio r154 = " + EXILE_WEAPON.equals(weapon)
                    + "; his third text (r176 _have_weapon2_, WoundedExileBeachWeaponCont, T:npctextaudio r155) loaded = "
                    + (NpcTalk.get().text("WoundedExileBeachWeaponCont") != null));
            window.close();
        }
    }

    // AC7, AC9: Tarkleigh's window opened through the click path in set A, after Hillock is
    // killed and after his reward is taken ("Introduction" picked: r24's text); frame times
    // with the list open, its options checked against the flags every update.
    static class DialogueFlagsPanel extends DialogueScript {
        // Updates (60 a second) a flag's tracker banner takes to go, with a margin.
        private static final int BANNER_WAIT = (int) Math.ceil(QuestTracker.BANNER_SECONDS * 60) + 60;

        @Override
        protected String name() {
            return "dialogue_flags_panel";
        }

        @Override
        protected void script() {
            frameCriterion = "AC9";
            then(1, () -> {
                QuestFlags flags = game.getQuestFlags();
                flags.clearAll();
                flags.set(TOWN);
                standAt(tarkleigh, 100);
                FrameCapture.note(name() + ": set A: flags " + flags.getFlags() + "; Tarkleigh's options (debug hook, "
                        + "no window) " + game.visibleOptionTitles(TARKLEIGH));
            });
            then(4, () -> {
            });
            openAndShoot("dialogue_tarkleigh_1", "A");
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            // The flag starts the quest tracker's banner and message (QuestTracker.BANNER_SECONDS,
            // 4.5 s) at the top of the screen: they are let fade before the window opens again.
            then(BANNER_WAIT, () -> {
                game.getQuestFlags().set(KILLED_HILLOCK);
                FrameCapture.note(name() + ": Goodbye: window open = " + talk.isOpen() + "; set " + KILLED_HILLOCK
                        + ": flags " + game.getQuestFlags().getFlags() + "; options (debug hook) "
                        + game.visibleOptionTitles(TARKLEIGH));
            });
            openAndShoot("dialogue_tarkleigh_2", "B (Hillock killed)");
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            then(BANNER_WAIT, () -> {
                game.getQuestFlags().set(REWARD_TAKEN);
                FrameCapture.note(name() + ": Goodbye; set " + REWARD_TAKEN + ": flags " + game.getQuestFlags().getFlags()
                        + "; options (debug hook) " + game.visibleOptionTitles(TARKLEIGH));
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                noteList("B (reward taken)");
                FrameCapture.note(name() + ": TarkleighIntroduced before picking Introduction = "
                        + game.getQuestFlags().has("TarkleighIntroduced"));
            });
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("dialogue_tarkleigh_3");
                FrameCapture.note(name() + ": AC7 dialogue_tarkleigh_3: speech open = " + (speech != null) + ", title \""
                        + (speech == null ? "" : speech.getTitle()) + "\", text equals T:npctextaudio r21 "
                        + "TarkleighIntroduction (the r24 row's text) = " + (speech != null
                        && TARKLEIGH_INTRODUCTION.equals(speech.getText())) + ", equals r20 TarkleighHillockReward (r23's) = "
                        + (speech != null && speech.getText().equals(NpcTalk.get().text("TarkleighHillockReward")))
                        + "; panel " + (speech == null ? "" : speech.getLeft() + ", " + speech.getTop() + " size "
                        + speech.getWidth() + " x " + speech.getHeight()) + "; text " + UiText.TEXT_SIZE + " px");
                FrameCapture.note(name() + ": AC6 picking Introduction through the window set TarkleighIntroduced = "
                        + game.getQuestFlags().has("TarkleighIntroduced"));
            });
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                noteList("after Continue");
            });
            measureFrames("Tarkleigh's option list open, its options checked against the flags every update");
        }

        private void openAndShoot(String shot, String set) {
            click(() -> onNpc(tarkleigh));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request(shot);
                noteList(set + ", " + shot);
            });
        }

        private void noteList(String label) {
            NpcTalkPanel.OptionList list = talk.getList();
            if (list == null) {
                FrameCapture.note(name() + ": AC7 " + label + ": no option list open");
                return;
            }
            FrameCapture.note(name() + ": AC7 " + label + ": list of " + list.getName() + " at (" + list.getLeft() + ", "
                    + list.getTop() + ") size " + list.getWidth() + " x " + list.getHeight() + " (on the 1920x1080 screen: "
                    + (list.getLeft() >= 0 && list.getTop() >= 0 && list.getLeft() + list.getWidth() <= 1920
                    && list.getTop() + list.getHeight() <= 1080) + "); labels " + UiText.TEXT_SIZE + " px (font height "
                    + UiText.fontHeight() + " px, >= 28: " + (UiText.fontHeight() >= 28) + ")");
            FrameCapture.note(name() + ": AC7 " + label + ": options shown " + described(list.getOptions())
                    + "; the flags show " + titles(NpcTalk.get().optionsOf(TARKLEIGH, game.getQuestFlags()))
                    + " -> equal = " + titles(list.getOptions()).equals(game.visibleOptionTitles(TARKLEIGH)));
            int k = 1;
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                FrameCapture.note(name() + ": AC7 " + label + ": row " + k++ + " \"" + row.getLabel() + "\" category "
                        + row.getOption().category() + (row.getOption().row() >= 0 ? " r" + row.getOption().row() : "")
                        + ", gold marker = " + row.isMarked() + " at " + row.bounds());
            }
        }
    }
}
