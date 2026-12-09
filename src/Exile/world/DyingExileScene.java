package Exile.world;

import Exile.actors.CharacterClass;
import Exile.items.ClassStartItems;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.HungryCorpse;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// The first scripted scene of The Twilight Strand (TODO C04): the Dying Exile lies by the
// shore. Clicked while the player has no weapon he says WoundedExileBeachNoWeapon (T:npctalk
// r174) and sets the flag TalkedToWoundedExile; clicked with a weapon in hand he starts
// WoundedExileBeachWeapon (r175, its script "FinishNPCChat(); Transition();"), cut short when a
// Hungry Corpse rises beside him (2 s after the speech opens, or when it is closed) and kills
// him (flag WoundedExileDied). Killing that corpse drops the player's class skill gem
// (T:characters StartSkillGem, ClassStartItems: Marauder Heavy Strike r101, Witch Fireball r0)
// at its feet, once.
//
// Kept in the AreaInstance, so the cache's kept copy of the Strand remembers it: no second
// corpse and no second gem on the way back.
public class DyingExileScene {
    public static final String EXILE_ID = "Metadata/NPC/Act1/WoundedExile";
    public static final String NO_WEAPON_TEXT = "WoundedExileBeachNoWeapon";
    public static final String WEAPON_TEXT = "WoundedExileBeachWeapon";
    // T:npctalk r174-r175 QuestFlag3; the second one is set when he dies.
    public static final String TALKED_FLAG = "TalkedToWoundedExile";
    public static final String DIED_FLAG = "WoundedExileDied";
    // The corpse rises this long after the weapon speech opens (2 s), unless it is closed sooner.
    public static final int RISE_AFTER_UPDATES = 120;
    // ... this far from the exile (or the nearest open ground about that far; the spec asks
    // for about 60 px, 40 to 90).
    public static final double CORPSE_DISTANCE = 70;
    private static final double CORPSE_RADIUS = 20;

    public enum State { WAITING, NO_WEAPON_TALKED, CORPSE_RISEN, EXILE_DEAD, GEM_DROPPED }

    private final int level;
    private final long seed;
    private State state = State.WAITING;
    private final List<State> history = new ArrayList<>(List.of(State.WAITING));
    private final Set<String> flags = new LinkedHashSet<>();
    // Updates the weapon speech has been open (-1: not shown yet).
    private int weaponSpeechUpdates = -1;
    private HungryCorpse corpse;
    private int gemsDropped;
    private GroundItem gem;

    // level: the area's level (the corpse's); seed: for the corpse's rolls.
    public DyingExileScene(int level, long seed) {
        this.level = level;
        this.seed = seed;
    }

    public boolean isExile(Npc npc) {
        return npc != null && npc.getId().equals(EXILE_ID);
    }

    // A zone built on this instance: the exile lies dead if he died before.
    public void attach(Npc exile) {
        if (isExileDead()) {
            exile.die();
        }
    }

    // A click on the exile reached him: the speech for the player's hands opens, with no
    // option list. Once the weapon speech has started it stays the one he says.
    public void talk(Npc exile, Player player, NpcTalkPanel panel) {
        if (isExileDead()) {
            return;
        }
        boolean armed = hasWeapon(player);
        boolean weaponSpeech = armed || weaponSpeechUpdates >= 0;
        String key = weaponSpeech ? WEAPON_TEXT : NO_WEAPON_TEXT;
        panel.openSpeech(exile, exile.getName(), speechFor(key, player.getCharacterClass()));
        setFlag(TALKED_FLAG);
        if (weaponSpeech) {
            if (weaponSpeechUpdates < 0) {
                weaponSpeechUpdates = 0;
                System.out.println("Dying Exile: weapon speech opened (" + WEAPON_TEXT + ")");
            }
        } else if (state == State.WAITING) {
            moveTo(State.NO_WEAPON_TALKED);
        }
    }

    // What he says to that class: the key's text written for the class or for every class
    // (T:npctextaudio r154-r156 name no class: every class hears them); else the text anyway, logged.
    public static String speechFor(String key, CharacterClass characterClass) {
        String text = NpcTalk.get().textFor(key, characterClass);
        if (text == null) {
            System.out.println("Dying Exile: no " + key + " text for the " + characterClass.getDisplayName()
                    + ", the Marauder's is used");
            text = NpcTalk.get().textFor(key, CharacterClass.MARAUDER);
        }
        return text;
    }

    // Any weapon in the weapon slot (the slot takes nothing else).
    public static boolean hasWeapon(Player player) {
        return player.getEquipment().get(EquipmentSlot.MAIN_HAND) != null;
    }

    // One update of the scene (ZoneScene.update): the corpse rises, the exile dies, the gem
    // drops. Changes to the monsters and ground items join at the update's end.
    // characterClass: the player's, whose start skill gem drops (ClassStartItems).
    public void update(Npc exile, NpcTalkPanel panel, AreaInstance instance, Ground ground, Color light,
                       CharacterClass characterClass) {
        if (exile == null) {
            return;
        }
        if (corpse == null && weaponSpeechUpdates >= 0) {
            weaponSpeechUpdates++;
            boolean speechShowing = panel.getNpc() == exile && panel.getSpeech() != null;
            if (weaponSpeechUpdates >= RISE_AFTER_UPDATES || !speechShowing) {
                raiseCorpse(exile, instance, ground, light);
            }
            return;
        }
        if (state == State.CORPSE_RISEN && (corpse.hasKilledVictim() || corpse.isDead())) {
            // The speech is cut short: he dies with it.
            exile.die();
            if (panel.getNpc() == exile) {
                panel.close();
            }
            setFlag(DIED_FLAG);
            moveTo(State.EXILE_DEAD);
        }
        if (state == State.EXILE_DEAD && corpse.isDead()) {
            GemType type = startGem(characterClass);
            Item item = ItemGenerator.gem(type);
            System.out.println("Dying Exile: the corpse drops the " + characterClass.getDisplayName() + "'s gem "
                    + type.getDisplayName() + " (T:skillgems r" + ClassStartItems.rowsOf(characterClass).skillGemRow() + ")");
            gem = new GroundItem(item, corpse.getFeetX(), corpse.getFeetY());
            instance.addGroundItem(gem);
            gemsDropped++;
            moveTo(State.GEM_DROPPED);
        }
    }

    // The class's start skill gem (T:characters StartSkillGem); Heavy Strike for a class whose gem
    // is not built (none can be picked yet).
    public static GemType startGem(CharacterClass characterClass) {
        GemType gem = ClassStartItems.skillGem(characterClass);
        return gem == null ? GemType.HEAVY_STRIKE : gem;
    }

    private void raiseCorpse(Npc exile, AreaInstance instance, Ground ground, Color light) {
        double[] spot = spotBeside(exile, ground);
        corpse = new HungryCorpse(spot[0], spot[1], seed, level, exile.getFeetX(), exile.getFeetY());
        corpse.load(light);
        instance.addMonster(corpse);
        moveTo(State.CORPSE_RISEN);
    }

    // Open ground CORPSE_DISTANCE from the exile: down and to the right first (on the screen:
    // by his legs, so it hides little of his body, which lies across, and none of his label
    // above), then round him.
    private static double[] spotBeside(Npc exile, Ground ground) {
        for (double distance : new double[]{CORPSE_DISTANCE, CORPSE_DISTANCE + 15, CORPSE_DISTANCE - 15}) {
            for (int step = 0; step < 16; step++) {
                double angle = Math.PI / 4 + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * Math.PI / 8;
                double x = exile.getFeetX() + Math.cos(angle) * distance;
                double y = exile.getFeetY() + Math.sin(angle) * distance;
                if (ground.canStandAt(x, y, CORPSE_RADIUS)) {
                    return new double[]{x, y};
                }
            }
        }
        return new double[]{exile.getFeetX() + CORPSE_DISTANCE, exile.getFeetY()};
    }

    private void setFlag(String flag) {
        if (flags.add(flag)) {
            System.out.println("Dying Exile: flag " + flag + " set");
        }
    }

    private void moveTo(State next) {
        System.out.println("Dying Exile: " + state + " -> " + next);
        state = next;
        history.add(next);
    }

    public State getState() {
        return state;
    }

    // Every state the scene went through, in order (WAITING first).
    public List<State> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public boolean isExileDead() {
        return flags.contains(DIED_FLAG);
    }

    // The corpse once risen, or null.
    public HungryCorpse getCorpse() {
        return corpse;
    }

    public int getGemsDropped() {
        return gemsDropped;
    }

    // The gem dropped, or null.
    public GroundItem getGem() {
        return gem;
    }

    // Updates the weapon speech has been open (-1: never opened).
    public int getWeaponSpeechUpdates() {
        return weaponSpeechUpdates;
    }
}
