# The Exile

A 2D action RPG in Java that plays like **Path of Exile 1, Act 1**. It's a school project (POO 2), built on
the Doctrina engine (`src/Engine`).

![A capture from the game: Cannibals on The Twilight Strand](docs/images/gameplay.jpg)

**In the game:** click to move and attack, skill gems in linked sockets with support gems, the passive
tree, random magic and rare loot, an inventory and gear, flasks, vendors, quests, waypoints, town portals,
music. The zones are Lioneye's Watch, The Twilight Strand, The Coast and The Tidal Island, with their
monsters and Hillock.
The numbers come from the game's own data tables, and the art is rendered from the game's own models.

## Run it

You need **JDK 25 or newer**. Nothing else to install: all the art is in `resources/`.

- **IntelliJ:** open the folder and run `Exile.App`.
- **Command line:**
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/build.ps1
  java -cp "out/agent;resources" Exile.App
  ```

**F1** shows every key. Add `-Ddev=true` to the Java options for the test keys (level up, hurt, test items,
debug boxes). Characters are saved in `%USERPROFILE%\.exile`.

## How it's made: the agent loop

Most of the game is written by AI agents (Claude Code) in a loop that runs with no one watching.
`TODO.md` is the plan: one line per feature, with the real game's numbers and their sources. The loop takes
the next line, builds it, has it checked, and ticks it off.

```mermaid
flowchart LR
    T[TODO.md<br>next open item] --> P[Planner<br>writes a spec]
    P --> C[Spec check<br>a second session]
    C --> I[Implementer<br>Claude Opus<br>writes the code]
    I --> B[Build<br>+ capture screenshots<br>+ smoke tests]
    B --> R1[Engineer<br>bugs and structure]
    B --> R2[PoE expert<br>numbers vs game data]
    B --> R3[Art director<br>screenshots vs real game]
    R1 & R2 & R3 --> G{Gate script<br>all pass?<br>fidelity ≥ 7}
    G -- yes --> M[Commit on main<br>tick TODO.md]
    G -- no --> F[Feedback]
    F -- "attempt < 3" --> I
    F -- "3 failures" --> X[Blocked<br>kept on a branch]
    M --> T
```

1. **Plan:** the planner turns the next TODO item into a spec in `tools/agent-loop/specs/`: what to build,
   its acceptance criteria, and the scenarios to capture. A second session checks the spec before any code
   is written.
2. **Build:** the implementer writes the code and a *capture scenario*, a scripted play of the feature that
   saves screenshots and a `notes.txt` of the game's numbers.
3. **Prove:** the script compiles the game itself, plays the scenarios off-screen, and plays about 20 older
   scenarios (the *smoke set*), so a crash or a broken old feature fails the attempt.
4. **Review:** three read-only reviewers work at the same time. Each returns a verdict with a 0–10
   fidelity score.
5. **Gate:** a script, not an AI, decides. It needs every criterion met, no bugs, and fidelity of at least
   7. A failure goes back to the implementer (3 attempts). After that the feature is kept on an `agent/<id>`
   branch, and the loop moves on.

Every tenth feature is a refactor, accepted only if the smoke set gives exactly the same notes as before.
`run-forever.ps1` keeps the loop going through usage limits, crashes and idle hours. What only a person can
do goes into `tools/agent-loop/NEEDS-USER.md`.

### Where the art and numbers come from

```mermaid
flowchart LR
    G[Path of Exile 1<br>game files] --> D[poe_data_tools<br>extracts data]
    D --> TB[Tables<br>monsters, items, skills]
    D --> MD[3D models, textures<br>particle effects]
    MD --> BL[Blender scripts<br>render 8-direction<br>sprite sheets]
    BL --> RS[resources/poe]
    TB --> TD[TODO.md and specs<br>exact values with sources]
```

## Tools

| Tool | What it does here |
|---|---|
| Java (no build tool), IntelliJ | the game |
| Claude Code CLI (Opus implements, Sonnet reviews) | the agents |
| PowerShell | the loop (`tools/agent-loop/*.ps1`) |
| Python | the reviewers' web and video cache, read guards |
| poe_data_tools, Blender | game data and rendered sprites |
| yt-dlp, ffmpeg | frames from real gameplay videos for the art reviewer |
| poewiki.net | values the data tables don't hold |

## Folders

| Path | Holds |
|---|---|
| `src/Engine` | the engine: window, game loop, canvas, input, scenes, particles, frame capture |
| `src/Exile` | the game |
| `test/` | unit tests and capture scenarios |
| `resources/` | sprites, maps, tables, sounds, music |
| `tools/agent-loop/` | the loop, its prompts, specs, references and state ([details](tools/agent-loop/README.md)) |
| `TODO.md` | the plan, item by item |

**Checks:** `tools/agent-loop/smoke.ps1` builds, runs the unit tests and plays the smoke set (`-Full` plays
all 38).
