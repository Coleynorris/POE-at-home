package Exile;

import Exile.world.InstanceCache;
import Exile.audio.MusicTable;

// A scripted run of the game used by the agent loop (tools/agent-loop) to take
// screenshots of one feature: it sets the game up (place the player, spawn a monster,
// open a panel...), asks Engine.FrameCapture for screenshots, then stops the game.
// Only used when the game is started with -Dcapture.dir (see Engine.FrameCapture).
public interface CaptureScenario {
    // Called once per update, after the game's own update.
    // updatesInZone: updates since the current zone finished loading (-1 while loading).
    void update(ExileGame game, int updatesInZone);

    // Called when the game is asked to stop. A scenario that plays several others one
    // after the other answers true to go on with the next one instead.
    default boolean takeStop() {
        return false;
    }

    // True for scenarios of the title screen (G05): the run opens on it, as the game does.
    // The others start straight in the first zone with a character made for them.
    default boolean startsOnTitleScreen() {
        return false;
    }

    // True for the scenarios of the save file (S01): the game writes the character on its own
    // triggers (town arrival, level up, exits). The others never write a save, so they leave no
    // file behind and take no time for it.
    default boolean savesCharacter() {
        return false;
    }

    // The instance cache the game should use, or null for the normal one. A scenario gives
    // its own to move the cache's clock by hand (expiry tests).
    default InstanceCache makeInstanceCache() {
        return null;
    }

    // True for scenarios written for the old starting kit (club with Heavy Strike and Added
    // Fire Damage, three flasks, Plate Vest, five gems): the game gives them
    // StartingKit.giveTesting instead of the real kit, and no weapon on the ground.
    // Scenarios of the real start answer false.
    default boolean startsWithTestingKit() {
        return true;
    }

    // NPCs a scenario adds to an area when it is built, as the map settings' "npcs" list
    // ("id@dx,dy[@lying];..." from the spawn), or "" for none. The talk scenarios written
    // before the town existed put a stand-in Tarkleigh on the Strand this way.
    default String extraNpcs(String areaId) {
        return "";
    }

    // The map an area is played on in this scenario instead of its own, or null. The portal
    // scenarios play The Coast (no map yet) on the test room, as a stand-in area.
    default String testMapFor(String areaId) {
        return null;
    }

    // The music table the game should use instead of resources/music.txt, or null. The music
    // scenarios add test-tone lines (loop and play-once checks) to the game's table (S02).
    default MusicTable musicTable() {
        return null;
    }
}
