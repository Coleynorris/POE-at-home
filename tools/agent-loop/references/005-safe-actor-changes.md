# Reference: safe add and remove of actors during an update

This is an engine feature with no visible PoE 1 behaviour. Nothing here comes from the game
tables, so there is no table row to quote.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | In PoE 1 a monster that dies drops loot, its corpse stays for a while, a projectile that hits can split or explode and spawn others, and summoners add monsters, all in the same game tick. The project needs the same without crashing | gameplay knowledge; **unverified** in writing | https://www.poewiki.net/wiki/Monster (general), https://www.poewiki.net/wiki/Projectile |
| F2 | Java's `ArrayList` iterators are fail-fast: changing the list (other than through the iterator) during a `for-each` loop makes the next step throw `ConcurrentModificationException` | verified | Java SE docs for `java.util.ConcurrentModificationException` and `ArrayList` |
| F3 | Where the project changes these lists today: `SkillEffects.update` (index loop, calls `hit` which runs `ZoneScene.damage`), `ZoneScene.update` (for-each over monsters, `think`/`update`), `ZoneScene.updatePickUp` (removes a ground item), drops in `ZoneScene` (adds ground items), `AreaInstance` (monsters built at zone creation) | verified (code) | `src/Exile/SkillEffects.java`, `src/Exile/ZoneScene.java`, `src/Exile/AreaInstance.java` |
| F4 | The project runs 60 updates per second, so 600 updates = 10 s | verified (code) | `src/Engine/GameTime.java` (`FPS_TARGET`) |
| F5 | Wanted pattern: a deferred queue that records add/remove during the update and applies them once, in order, after it. Usual game-loop answer; no PoE-specific source | design choice | project TODO A01 |

## What to look for in screenshots
This is a logic feature. The screenshot only proves the zone still draws normally after the
stress test: HUD present, player visible, ground items on the sand with labels, no monster
vanishing for a frame. The result is in `notes.txt` (`exceptions = 0`, the counts).

## Search queries (not needed)
- `path of exile many monsters dying loot drop screenshot`
- `java ConcurrentModificationException game loop deferred add remove entities`
