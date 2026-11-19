# Reference: freeing a zone's art when its instance leaves the cache

An engine feature with no visible PoE 1 behaviour. No game-data table is involved, so there
is no table row to quote.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The project keeps the last 5 areas, each expiring 10 minutes after the player leaves it; towns never reset | verified (decision + code) | TODO.md D13; `src/Exile/InstanceCache.java` (`MAX_INSTANCES`, `EXPIRY_MILLIS`, `removeExpired`, `removeOldest`) |
| F2 | In PoE 1 an area instance lives for a limited time after the last player leaves; the wiki gives the length and a cap on the number of recent instances. The project's numbers (5, 10 min) are its own decision, not read from the game | **unverified** against the wiki's figures | https://www.poewiki.net/wiki/Instance |
| F3 | Things loaded once and never released today: `ActorSprite.SHEETS` (plain and `path@rgb/alpha` tinted keys), `Terrain.LOADED`, `ZoneObjects.LOADED`, `PathFinder.LOADED`, `ZoneMap.LOADED`, all keyed by map name or sheet path | verified (code) | `src/Exile/ActorSprite.java:20`, `Terrain.java:36`, `ZoneObjects.java:24`, `PathFinder.java:18`, `ZoneMap.java:20` |
| F4 | `Terrain` keeps its painted 256 px pieces in a per-object `LinkedHashMap` limited by `MAX_PIECES`, so the pieces go away with their `Terrain` object once nothing refers to it | verified (code) | `src/Exile/Terrain.java:51` |
| F5 | The `InstanceCache` constructor accepts a clock (`LongSupplier`), so expiry can be tested without waiting | verified (code) | `src/Exile/InstanceCache.java:30` |
| F6 | `Runtime.totalMemory() - freeMemory()` after `System.gc()` is the usual approximate used heap in Java; `gc()` is only a hint, so readings can be noisy | general Java knowledge | Java SE docs for `java.lang.Runtime` |

## What to look for in screenshots
Nothing new. `free_zone_resources.png` only proves the zone still draws the same after it
was dropped and entered again (ground not black, decorations present, monsters with sprites,
HUD). Compare with `zone_start.png`. The proof is in `notes.txt`: the counts line for
`before`, `inside` and `after`, and the three heap lines.

## Search queries (not needed)
- `path of exile area instance expire how long wiki`
- `java release cached resources reference counting when cache entry evicted`
