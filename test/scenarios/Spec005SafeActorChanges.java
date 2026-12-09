package scenarios;

import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec004CooldownClass.CooldownInGame;
import scenarios.SpecMisc.ZoneStart;

// The capture scenarios of spec 005-safe-actor-changes:
// Monsters, projectiles and ground items are added and removed safely during an update.
public final class Spec005SafeActorChanges {
    private Spec005SafeActorChanges() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("safe_changes", Spec005SafeActorChanges::safeChangesThenOlder);
    }

    // safe_changes, then the older scenarios that use the changed lists, in the same run, so
    // the notes show they still work: zone_start, monster_packs, cooldown_in_game.
    static CaptureScenario safeChangesThenOlder() {
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new));
    }
}
