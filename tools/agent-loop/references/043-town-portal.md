# Reference: Portal Scroll and the town portal (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified** (why). The tables are the ones dumped
from the local install (`tools/agent-loop/GAME_DATA.md`), read with `lookup.py`. **The game data wins** over the
wiki; the wiki page is W:Portal (https://www.poewiki.net/wiki/Portal) and W:Portal_Scroll
(https://www.poewiki.net/wiki/Portal_Scroll). The wiki pages were not fetched while writing this file, so every
wiki-only statement is marked unverified.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Portal Scroll is a stackable currency item, 1×1, drop level 2, id `Metadata/Items/Currency/CurrencyPortal`, description "Creates a portal to town" | verified | `currencyitems` r17; `baseitemtypes` "Portal Scroll" (class `StackableCurrency`) |
| F2 | The scroll casts the skill `Portal`: cast time **2500 ms**; its active skill `town_portal` is described "Creates a portal to the current area's town.", target type `ANYWHERE_SELF_TARGET` (cast at the caster's own spot), a spell that can also be used from a gem | verified | `grantedeffects` r773 (`Id` Portal, `CastTime` 2500); `activeskills` `Id==town_portal` (r105) |
| F3 | The town a portal leads to is the area's parent town: from The Twilight Strand `1_1_1` it would be `1_1_town` (Lioneye's Watch) | verified | `worldareas` r5 `ParentTown_WorldAreasKey`; r4 is `1_1_town` |
| F4 | The Twilight Strand forbids portals: area mod `MapNoPortals` (domain AREA). In the real game the Strand is also the start area, where the player has no way to return to the town before killing Hillock | verified (mod on the area). That portals cannot be opened **inside a town** is **unverified** (known from play; the wiki page was not read) | `worldareas` r5 `ModsKeys`; `mods` r12738 `MapNoPortals` |
| F5 | In the game a portal opened by a scroll stays open for a limited time and a limited number of uses, and a player has at most one open town portal (a new one replaces the old one); the portal in town is the "twin". When the owner walks through the town-side portal back to the area, the portals close (this is how the TODO describes it, from W:Portal). Exact lifetime (the TODO says 8 or 15 min in the game) and use counts | **unverified**. This project: one portal per player, closes on return, or when D13's 10-minute instance expiry drops the area | W:Portal (not fetched); TODO D09 |
| F6 | Arrival: the player appears beside the twin portal, not on top of it; coming back, beside the area's portal | **unverified** from play; use about 80–120 px away on walkable ground | gameplay pictures |
| F7 | Look: a tall vertical blue-white oval portal with swirling edges and a light glow on the ground; the name on hover is "Portal", and the exit-style label shows the destination | **unverified** exact text; look at pictures | gameplay pictures |
| F8 | Cast: the character stops and plays a cast animation for about the cast time; the portal appears at the end, beside the character. The scroll is used when the portal opens | **unverified** (when the scroll is spent; the TODO says "after a short cast"). The project spends it at the end of the cast and says so | gameplay video |
| F9 | UI art exists in the atlas only for map icons: `WorldPanelTownPortalIcon` 30×33 (`InGame/12.dds`), `FourIconPortal` 62×62 (`Common/3.dds`). There is no atlas piece for the portal in the world: it is a 3D effect in the game (look at `art/particles` or `metadata/effects` with the tool, or draw an oval) | verified (piece search) / the effect file **unverified** | `cut_ui_piece.py --find "(?i)portal"` (ignore the Atlas, Blight, Synthesis, Faridun and Necropolis copies) |

## What to look for in reference pictures
- The portal's shape and colour (blue, tall, oval), its size next to a character, and whether it casts light on
  the ground.
- Where the character stands compared with the portal right after the cast and right after arriving in town.
- The hover label on the portal (what text, which colour).
- The red message when portals are not allowed ("You cannot use portals here" or similar) and where it appears.
- How the inventory looks while the scroll is being used (the scroll count dropping from, for example, 7 to 6).

## Search queries for gameplay screenshots
- `path of exile town portal scroll opened screenshot`
- `path of exile portal blue oval next to character`
- `path of exile twilight strand portal not allowed`
- `poewiki Portal Scroll` and `poewiki Portal` (cast time, lifetime, limits)
- YouTube: "Path of Exile act 1 Lioneye's Watch portal" (pause on the portal and on the arrival).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
